package io.github.the37thinsight.ytadskip

object Shorts {
    private const val COOLDOWN_MS = 1500L

    /**
     * Press back only for the full-screen Shorts player, never for a Shorts row in the feed,
     * and never twice in a row (the second back would leave YouTube).
     */
    fun shouldGoBack(playerHeight: Int, screenHeight: Int, now: Long, lastBackAt: Long): Boolean =
        screenHeight > 0 && playerHeight * 2 > screenHeight && now - lastBackAt >= COOLDOWN_MS
}
