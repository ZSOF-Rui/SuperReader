package com.superreader.app.bridge

import com.superreader.app.BuildConfig
import java.io.IOException
import java.io.InputStream
import java.net.Inet4Address
import java.net.InetAddress
import java.net.InetSocketAddress
import java.net.NetworkInterface
import java.net.ServerSocket
import java.net.Socket
import java.net.SocketException
import java.net.URLDecoder
import java.nio.charset.StandardCharsets
import java.security.SecureRandom
import java.util.concurrent.Executors
import java.util.concurrent.atomic.AtomicInteger
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

data class BridgeCard(
    val title: String,
    val category: String,
    val text: String,
    val scannedAt: Long,
    val partial: Boolean
)

data class BridgeStatus(
    val running: Boolean = false,
    val port: Int = 0,
    val token: String = "",
    val addresses: List<String> = emptyList(),
    val waiting: Boolean = false,
    val reading: Boolean = false,
    val lastTitle: String? = null,
    val lastAt: Long = 0L,
    val served: Int = 0,
    val error: String? = null
)

/**
 * 开发版专用的局域网读卡桥：只把脱敏诊断文本交给桌面端，不转发原始 APDU。
 * 仅接受局域网/本机地址，所有请求都需要配对码，且只响应 GET。
 */
class NfcBridgeServer {

    private val random = SecureRandom()
    private val served = AtomicInteger(0)
    private val executor = Executors.newFixedThreadPool(4) { runnable ->
        Thread(runnable, "superreader-bridge").apply { isDaemon = true }
    }

    private val _status = MutableStateFlow(BridgeStatus())
    val status: StateFlow<BridgeStatus> = _status.asStateFlow()

    @Volatile private var running = false
    @Volatile private var serverSocket: ServerSocket? = null
    @Volatile private var lastCard: BridgeCard? = null

    private val pendingLock = Any()
    private var pending: PendingScan? = null

    private class PendingScan {
        val lock = Object()
        var card: BridgeCard? = null
        var failure: String? = null
    }

    @Synchronized
    fun start() {
        if (running) return
        val socket = bind()
        val token = newToken()
        serverSocket = socket
        running = true
        _status.update {
            it.copy(
                running = true,
                port = socket.localPort,
                token = token,
                addresses = localAddresses(),
                error = null,
                served = served.get()
            )
        }
        Thread({ acceptLoop(socket) }, "superreader-bridge-accept").apply {
            isDaemon = true
            start()
        }
    }

    @Synchronized
    fun stop() {
        if (!running && serverSocket == null) return
        running = false
        val pendingScan = synchronized(pendingLock) {
            val current = pending
            pending = null
            current
        }
        pendingScan?.let { scan ->
            synchronized(scan.lock) {
                scan.failure = "stopped"
                scan.lock.notifyAll()
            }
        }
        runCatching { serverSocket?.close() }
        serverSocket = null
        _status.value = BridgeStatus(served = served.get())
    }

    fun isWaitingForCard(): Boolean = synchronized(pendingLock) { pending != null }

    fun markReading() {
        _status.update { it.copy(reading = true) }
    }

    fun deliver(card: BridgeCard): Boolean {
        lastCard = card
        _status.update {
            it.copy(
                waiting = false,
                reading = false,
                lastTitle = card.title,
                lastAt = card.scannedAt
            )
        }
        val scan = synchronized(pendingLock) {
            val current = pending
            pending = null
            current
        } ?: return false
        synchronized(scan.lock) {
            scan.card = card
            scan.lock.notifyAll()
        }
        return true
    }

    fun failPending(reason: String) {
        _status.update { it.copy(waiting = false, reading = false, error = reason) }
        val scan = synchronized(pendingLock) {
            val current = pending
            pending = null
            current
        } ?: return
        synchronized(scan.lock) {
            scan.failure = reason
            scan.lock.notifyAll()
        }
    }

    private fun bind(): ServerSocket {
        var lastError: IOException? = null
        for (port in PORT_RANGE) {
            try {
                return ServerSocket().apply {
                    reuseAddress = true
                    bind(InetSocketAddress(InetAddress.getByName("0.0.0.0"), port))
                }
            } catch (failure: IOException) {
                lastError = failure
            }
        }
        throw IOException("端口 8848–8857 均被占用", lastError)
    }

    private fun acceptLoop(socket: ServerSocket) {
        while (running) {
            val client = try {
                socket.accept()
            } catch (_: SocketException) {
                break
            } catch (_: IOException) {
                break
            }
            runCatching { executor.execute { handle(client) } }
                .onFailure { runCatching { client.close() } }
        }
    }

    private fun handle(socket: Socket) {
        socket.use { client ->
            runCatching {
                client.soTimeout = 5_000
                val input = client.getInputStream().buffered()
                val requestLine = readLine(input) ?: return
                val parts = requestLine.split(' ')
                if (parts.size < 2) {
                    respond(client, 400, mapOf("ok" to "false", "reason" to "bad-request"))
                    return
                }
                val method = parts[0].uppercase()
                val target = parts[1]
                val headers = readHeaders(input)

                if (method != "GET") {
                    respond(client, 405, mapOf("ok" to "false", "reason" to "read-only"))
                    return
                }
                val remote = client.inetAddress
                if (!isAllowed(remote)) {
                    respond(client, 403, mapOf("ok" to "false", "reason" to "lan-only"))
                    return
                }

                val path = target.substringBefore('?')
                val query = parseQuery(target.substringAfter('?', ""))
                val token = headers["x-superreader-token"] ?: query["token"].orEmpty()
                if (!constantTimeEquals(token, _status.value.token)) {
                    respond(client, 401, mapOf("ok" to "false", "reason" to "bad-token"))
                    return
                }
                served.incrementAndGet()
                _status.update { it.copy(served = served.get()) }

                when (path) {
                    "/status" -> respond(client, 200, statusJson())
                    "/scan" -> handleScan(client, query)
                    "/last" -> handleLast(client)
                    else -> respond(client, 404, mapOf("ok" to "false", "reason" to "not-found"))
                }
            }.onFailure {
                runCatching { respond(client, 500, mapOf("ok" to "false", "reason" to "server-error")) }
            }
        }
    }

    private fun handleScan(client: Socket, query: Map<String, String>) {
        val timeout = query["timeout"]?.toIntOrNull()?.coerceIn(5, 55) ?: 30
        val scan = PendingScan()
        synchronized(pendingLock) {
            if (!running) {
                respond(client, 503, mapOf("ok" to "false", "reason" to "stopped"))
                return
            }
            if (pending != null) {
                respond(client, 409, mapOf("ok" to "false", "reason" to "busy"))
                return
            }
            pending = scan
        }
        _status.update { it.copy(waiting = true, reading = false, error = null) }

        val deadline = System.nanoTime() + timeout * 1_000_000_000L
        try {
            synchronized(scan.lock) {
                while (scan.card == null && scan.failure == null) {
                    val remainMs = (deadline - System.nanoTime()) / 1_000_000
                    if (remainMs <= 0) break
                    scan.lock.wait(remainMs.coerceAtLeast(1))
                }
            }
            val card = scan.card
            when {
                card != null -> respond(
                    client,
                    200,
                    mapOf(
                        "ok" to "true",
                        "title" to card.title,
                        "category" to card.category,
                        "partial" to card.partial.toString(),
                        "scannedAt" to card.scannedAt.toString(),
                        "text" to card.text
                    )
                )
                scan.failure != null -> respond(
                    client,
                    200,
                    mapOf("ok" to "false", "reason" to scan.failure.orEmpty())
                )
                else -> respond(
                    client,
                    200,
                    mapOf("ok" to "false", "reason" to "timeout")
                )
            }
        } finally {
            synchronized(pendingLock) {
                if (pending === scan) pending = null
            }
            _status.update { it.copy(waiting = false, reading = false) }
        }
    }

    private fun handleLast(client: Socket) {
        val card = lastCard
        if (card == null) {
            respond(client, 200, mapOf("ok" to "false", "reason" to "empty"))
            return
        }
        respond(
            client,
            200,
            mapOf(
                "ok" to "true",
                "title" to card.title,
                "category" to card.category,
                "partial" to card.partial.toString(),
                "scannedAt" to card.scannedAt.toString(),
                "text" to card.text,
                "cached" to "true"
            )
        )
    }

    private fun statusJson(): Map<String, String> {
        val status = _status.value
        return mapOf(
            "ok" to "true",
            "app" to "SuperReader",
            "version" to BuildConfig.VERSION_NAME,
            "readOnly" to "true",
            "state" to when {
                status.reading -> "reading"
                status.waiting -> "waiting"
                else -> "idle"
            },
            "lastTitle" to (status.lastTitle ?: ""),
            "lastAt" to status.lastAt.toString()
        )
    }

    private fun respond(client: Socket, code: Int, body: Map<String, String>) {
        val json = buildString {
            append('{')
            body.entries.forEachIndexed { index, (key, value) ->
                if (index > 0) append(',')
                append('"').append(escape(key)).append("\":")
                if (key in RAW_KEYS) append(value) else append('"').append(escape(value)).append('"')
            }
            append('}')
        }
        val bytes = json.toByteArray(StandardCharsets.UTF_8)
        val reason = when (code) {
            200 -> "OK"
            400 -> "Bad Request"
            401 -> "Unauthorized"
            403 -> "Forbidden"
            404 -> "Not Found"
            405 -> "Method Not Allowed"
            409 -> "Conflict"
            503 -> "Service Unavailable"
            else -> "Error"
        }
        val header = buildString {
            append("HTTP/1.1 ").append(code).append(' ').append(reason).append("\r\n")
            append("Content-Type: application/json; charset=utf-8\r\n")
            append("Content-Length: ").append(bytes.size).append("\r\n")
            append("Cache-Control: no-store\r\n")
            append("Connection: close\r\n")
            append("\r\n")
        }.toByteArray(StandardCharsets.US_ASCII)
        val output = client.getOutputStream()
        output.write(header)
        output.write(bytes)
        output.flush()
    }

    private fun readHeaders(input: InputStream): Map<String, String> {
        val headers = mutableMapOf<String, String>()
        var total = 0
        while (total < MAX_HEADER_BYTES) {
            val line = readLine(input) ?: break
            if (line.isEmpty()) break
            total += line.length
            val index = line.indexOf(':')
            if (index > 0) {
                headers[line.substring(0, index).trim().lowercase()] =
                    line.substring(index + 1).trim()
            }
        }
        return headers
    }

    private fun readLine(input: InputStream): String? {
        val buffer = StringBuilder()
        while (buffer.length <= MAX_LINE_CHARS) {
            val value = input.read()
            if (value < 0) return if (buffer.isEmpty()) null else buffer.toString()
            if (value == '\n'.code) return buffer.toString().trimEnd('\r')
            buffer.append(value.toChar())
        }
        return null
    }

    private fun parseQuery(raw: String): Map<String, String> {
        if (raw.isBlank()) return emptyMap()
        return raw.split('&').mapNotNull { pair ->
            val index = pair.indexOf('=')
            if (index <= 0) return@mapNotNull null
            val key = runCatching { URLDecoder.decode(pair.substring(0, index), "UTF-8") }
                .getOrDefault("")
            val value = runCatching { URLDecoder.decode(pair.substring(index + 1), "UTF-8") }
                .getOrDefault("")
            key.takeIf { it.isNotBlank() }?.let { it to value }
        }.toMap()
    }

    private fun isAllowed(address: InetAddress): Boolean =
        address.isLoopbackAddress || address.isSiteLocalAddress

    private fun constantTimeEquals(left: String?, right: String): Boolean {
        val a = left.orEmpty().toByteArray(StandardCharsets.UTF_8)
        val b = right.toByteArray(StandardCharsets.UTF_8)
        if (a.size != b.size) return false
        var diff = 0
        for (index in a.indices) diff = diff or (a[index].toInt() xor b[index].toInt())
        return diff == 0
    }

    private fun newToken(): String {
        val allowed = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789"
        return buildString {
            repeat(8) { append(allowed[random.nextInt(allowed.length)]) }
        }
    }

    private fun localAddresses(): List<String> = runCatching {
        NetworkInterface.getNetworkInterfaces().toList()
            .filter { it.isUp && !it.isLoopback }
            .flatMap { it.inetAddresses.toList() }
            .filterIsInstance<Inet4Address>()
            .filter { it.isSiteLocalAddress }
            .mapNotNull { it.hostAddress }
            .distinct()
    }.getOrDefault(emptyList())

    private fun escape(value: String): String = buildString {
        value.forEach { character ->
            when (character) {
                '"' -> append("\\\"")
                '\\' -> append("\\\\")
                '\n' -> append("\\n")
                '\r' -> append("\\r")
                '\t' -> append("\\t")
                else -> if (character.code < 0x20) {
                    append("\\u").append(character.code.toString(16).padStart(4, '0'))
                } else {
                    append(character)
                }
            }
        }
    }

    private companion object {
        val PORT_RANGE = 8848..8857
        val RAW_KEYS = setOf("ok", "partial", "scannedAt", "cached", "readOnly", "lastAt")
        const val MAX_HEADER_BYTES = 8_192
        const val MAX_LINE_CHARS = 4_096
    }
}
