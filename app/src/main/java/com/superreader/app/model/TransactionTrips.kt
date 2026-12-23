package com.superreader.app.model

import kotlin.math.abs

private const val JOURNEY_TO_FARE_SECONDS = 10 * 60
private const val ENTRY_TO_TRIP_SECONDS = 6 * 60 * 60

/**
 * 卡内同一趟出行常拆成多条记录：1E 进站、1E 出站/乘车、0x18 消费。
 * 列表只保留一个行程对象，优先保留带金额的消费记录，再把进出站信息补进来。
 */
fun mergeTrips(transactions: List<TransactionInfo>): List<TransactionInfo> {
    if (transactions.size < 2) return transactions
    val working = transactions.toMutableList()

    // 先合并旅程记录与同一次乘车的消费记录；公交通常只有一条乘车记录。
    val journeys = working
        .filter {
            it.direction == TransactionDirection.EXIT ||
                it.direction == TransactionDirection.OTHER
        }
        .sortedBy { it.sortKey }
    journeys.forEach { journey ->
        val journeyIndex = working.indexOfFirst { it === journey }
        if (journeyIndex < 0) return@forEach
        val fareIndex = working.indices
            .filter { index ->
                val candidate = working[index]
                candidate.direction == TransactionDirection.SPEND &&
                    sameRide(candidate, journey) &&
                    withinSeconds(journey, candidate, JOURNEY_TO_FARE_SECONDS)
            }
            .minByOrNull { secondGap(working[it], journey) }
            ?: return@forEach
        working[fareIndex] = combineTrips(working[fareIndex], journey)
        working.removeAt(journeyIndex)
    }

    // 再把进站记录并进同一趟行程；优先并入消费记录，其次才是出站/乘车记录。
    val entries = working
        .filter { it.direction == TransactionDirection.ENTRY }
        .sortedBy { it.sortKey }
    val pairedTargetIds = mutableSetOf<String>()
    entries.forEach { entry ->
        val entryIndex = working.indexOfFirst { it === entry }
        if (entryIndex < 0) return@forEach
        val targetIndex = working.indices
            .filter { index ->
                val candidate = working[index]
                candidate.direction != TransactionDirection.ENTRY &&
                    candidate.id !in pairedTargetIds &&
                    canPairEntry(candidate, entry) &&
                    withinSeconds(entry, candidate, ENTRY_TO_TRIP_SECONDS)
            }
            .sortedWith(
                compareBy<Int> { working[it].direction != TransactionDirection.SPEND }
                    .thenBy { secondGap(working[it], entry) }
            )
            .firstOrNull()
            ?: return@forEach
        working[targetIndex] = combineTrips(working[targetIndex], entry)
        pairedTargetIds += working[targetIndex].id
        working.removeAt(entryIndex)
    }

    return working.sortedWith(
        compareByDescending<TransactionInfo> { it.date + it.time }
            .thenByDescending { it.amountCents }
    )
}

private fun secondGap(a: TransactionInfo, b: TransactionInfo): Int {
    val first = secondsOfDay(a.time) ?: return Int.MAX_VALUE
    val second = secondsOfDay(b.time) ?: return Int.MAX_VALUE
    if (a.date.isNotBlank() && b.date.isNotBlank() && a.date != b.date) return Int.MAX_VALUE
    return abs(first - second)
}

private fun withinSeconds(a: TransactionInfo, b: TransactionInfo, limit: Int): Boolean {
    val gap = secondGap(a, b)
    if (gap == Int.MAX_VALUE) return false
    // 进站必须发生在消费/出站之前；跨午夜时只有日期相同才比较先后。
    val first = secondsOfDay(a.time) ?: return false
    val second = secondsOfDay(b.time) ?: return false
    if (a.date == b.date && a.direction == TransactionDirection.ENTRY) {
        return first <= second && gap <= limit
    }
    return gap <= limit
}

private fun sameRide(a: TransactionInfo, b: TransactionInfo): Boolean {
    // 同一张双表卡的 TU 与 CU 是两套独立应用，相同行程也不能互相吞并；
    // 否则 CityUnion 的余额/流水虽然读到了，却会在合并列表里消失。
    if (a.protocol != b.protocol) return false
    if (a.date.isNotBlank() && b.date.isNotBlank() && a.date != b.date) return false
    val terminal = normalized(a.terminal)
    val line = normalized(a.line)
    val station = normalized(a.station)
    val city = normalized(a.city)
    if (terminal.isNotBlank() && terminal == normalized(b.terminal)) return true
    if (line.isNotBlank() && line == normalized(b.line)) return true
    if (station.isNotBlank() && station == normalized(b.station)) return true
    if (a.amountCents > 0 && a.amountCents == b.amountCents) return true
    return city.isNotBlank() && city == normalized(b.city) && a.mode == b.mode
}

private fun canPairEntry(candidate: TransactionInfo, entry: TransactionInfo): Boolean {
    if (candidate.protocol != entry.protocol) return false
    // 地铁进出站不要求终端/线路/站名相同：进站闸机与出站闸机天然不同，
    // 第一段进站往往没有可解析站名；同一应用内按时间先后的最近完整行程配对。
    if (entry.mode == TransactionMode.METRO && candidate.mode == TransactionMode.METRO) return true
    return sameRide(candidate, entry)
}

private fun combineTrips(base: TransactionInfo, extra: TransactionInfo): TransactionInfo {
    val entry = when {
        base.direction == TransactionDirection.ENTRY -> base
        extra.direction == TransactionDirection.ENTRY -> extra
        else -> null
    }
    val entryStation = normalized(entry?.station)
    val baseStation = normalized(base.station)
    val exitLike = base.direction == TransactionDirection.EXIT ||
        base.direction == TransactionDirection.SPEND ||
        base.title.contains("出站")
    val title = if (entry != null && exitLike) {
        val entryLabel = entryStation.ifBlank { "进站" }
        val exitLabel = baseStation.ifBlank {
            if (base.direction == TransactionDirection.EXIT || base.title.contains("出站")) "出站" else "消费"
        }
        if (entryLabel == exitLabel) base.title else "$entryLabel → $exitLabel"
    } else {
        base.title
    }
    return base.copy(
        title = title,
        subtitle = base.subtitle?.takeIf { it.isNotBlank() } ?: extra.subtitle,
        city = base.city?.takeIf { it.isNotBlank() } ?: extra.city,
        line = base.line?.takeIf { it.isNotBlank() } ?: extra.line,
        station = base.station?.takeIf { it.isNotBlank() } ?: extra.station,
        terminal = base.terminal?.takeIf { it.isNotBlank() } ?: extra.terminal,
        mode = base.mode.takeIf { it != TransactionMode.OTHER } ?: extra.mode,
        balanceAfterCents = base.balanceAfterCents ?: extra.balanceAfterCents,
        rawHex = base.rawHex ?: extra.rawHex,
        flags = (base.flags + extra.flags).distinct(),
        note = base.note?.takeIf { it.isNotBlank() } ?: extra.note,
        archived = base.archived || extra.archived,
        countDelta = base.countDelta ?: extra.countDelta
    )
}

private fun normalized(value: String?): String = value?.trim().orEmpty()

private fun secondsOfDay(time: String): Int? {
    val parts = time.split(":")
    if (parts.size < 2) return null
    val hour = parts[0].toIntOrNull() ?: return null
    val minute = parts[1].toIntOrNull() ?: return null
    if (hour !in 0..23 || minute !in 0..59) return null
    return hour * 3600 + minute * 60
}
