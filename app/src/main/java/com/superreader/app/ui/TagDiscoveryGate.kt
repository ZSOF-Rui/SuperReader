package com.superreader.app.ui

/**
 * ReaderMode 重新配置或双标卡切换技术后会再次回调同一张仍贴在感应区的卡。
 * 读取完成后短暂抑制同一标签签名的重复回调，避免同卡被连续重新读取。
 */
class TagDiscoveryGate(private val clock: () -> Long) {
    private val recentSignatures = ArrayDeque<String>()
    private var suppressUntil = 0L

    fun shouldAccept(signature: String, allowDuringSuppression: Boolean = false): Boolean {
        val now = clock()
        if (!allowDuringSuppression && now < suppressUntil && signature in recentSignatures) {
            return false
        }
        recentSignatures.remove(signature)
        recentSignatures.addLast(signature)
        while (recentSignatures.size > 4) recentSignatures.removeFirst()
        return true
    }

    fun onReportReady() {
        suppressUntil = clock() + SAME_TAG_COOLDOWN_MS
    }

    companion object {
        private const val SAME_TAG_COOLDOWN_MS = 600L
    }
}
