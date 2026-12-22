package com.superreader.app.model

enum class TransactionFlag(val display: String, val inferred: Boolean = false) {
    FREE("免费"),
    TRANSFER("换乘", inferred = true),
    FREE_TRANSFER("免费换乘", inferred = true),
    OUT_OF_CITY("异地用卡", inferred = true),
    DAWN("清晨用卡", inferred = true),
    NIGHT("夜间用卡", inferred = true)
}

private val RIDE_MODES = setOf(
    TransactionMode.METRO,
    TransactionMode.BUS,
    TransactionMode.FERRY
)

private const val TRANSFER_WINDOW_SECONDS = 90 * 60
private const val DAWN_START_SECONDS = 5 * 60 * 60
private const val DAWN_END_SECONDS = 7 * 60 * 60
private const val NIGHT_START_SECONDS = 22 * 60 * 60

/**
 * T-Union 0x18 records carry no transfer/discount field. These markers are
 * derived from the card's own time, amount and consecutive ride records; the
 * city-specific discount rules still need calibration against real cards.
 */
fun inferTransactionFlags(
    transactions: List<TransactionInfo>,
    issuingCity: String? = null
): List<TransactionInfo> {
    val spend = transactions
        .filter { it.direction == TransactionDirection.SPEND }
        .filter { it.date.isNotBlank() && secondsOfDay(it.time) != null }
        .sortedWith(compareBy({ it.date }, { it.time }))
    val rides = spend.filter { it.mode in RIDE_MODES }
    val flagsById = mutableMapOf<String, MutableList<TransactionFlag>>()
    val cardCity = issuingCity?.trim()?.takeIf { it.isNotBlank() }

    // 交易城市来自 1E 记录尾部或站点表；与发卡城市不同就是异地用卡。
    // 出租、小额消费也可能在外地发生，所以不只标公交地铁。城市读不到时不猜。
    if (cardCity != null) {
        spend.forEach { transaction ->
            val transactionCity = transaction.city?.trim()?.takeIf { it.isNotBlank() }
            if (transactionCity != null && transactionCity != cardCity) {
                flagsById.getOrPut(transaction.id) { mutableListOf() } += TransactionFlag.OUT_OF_CITY
            }
        }
    }

    rides.forEachIndexed { index, ride ->
        val flags = flagsById.getOrPut(ride.id) { mutableListOf() }
        val seconds = secondsOfDay(ride.time) ?: return@forEachIndexed

        if (seconds in DAWN_START_SECONDS until DAWN_END_SECONDS) {
            flags += TransactionFlag.DAWN
        }
        if (seconds >= NIGHT_START_SECONDS || seconds < DAWN_START_SECONDS) {
            flags += TransactionFlag.NIGHT
        }

        val previous = rides.getOrNull(index - 1)
        val transfer = previous != null &&
            previous.date == ride.date &&
            (seconds - (secondsOfDay(previous.time) ?: Int.MIN_VALUE)) in 0..TRANSFER_WINDOW_SECONDS &&
            // 公交换公交、地铁换地铁也常见；要求终端/线路不同，避免把同一趟车的重复记录算成换乘。
            (previous.mode != ride.mode || isDifferentRide(previous, ride))

        if (ride.amountCents == 0L) {
            flags += if (transfer) TransactionFlag.FREE_TRANSFER else TransactionFlag.FREE
        } else if (transfer) {
            flags += TransactionFlag.TRANSFER
        }
    }

    return transactions.map { transaction ->
        val flags = flagsById[transaction.id].orEmpty().distinct()
        if (flags.isEmpty()) transaction else transaction.copy(flags = flags)
    }
}

private fun isDifferentRide(previous: TransactionInfo, ride: TransactionInfo): Boolean {
    val previousTerminal = previous.terminal?.trim().orEmpty()
    val terminal = ride.terminal?.trim().orEmpty()
    if (previousTerminal.isNotBlank() && terminal.isNotBlank()) {
        return previousTerminal != terminal
    }
    val previousRoute = listOfNotNull(previous.line, previous.station).joinToString("|")
    val route = listOfNotNull(ride.line, ride.station).joinToString("|")
    return previousRoute.isNotBlank() && route.isNotBlank() && previousRoute != route
}

private fun secondsOfDay(time: String): Int? {
    val parts = time.split(":")
    if (parts.size < 2) return null
    val hour = parts[0].toIntOrNull() ?: return null
    val minute = parts[1].toIntOrNull() ?: return null
    if (hour !in 0..23 || minute !in 0..59) return null
    return hour * 3600 + minute * 60
}
