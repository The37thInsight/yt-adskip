package io.github.the37thinsight.ytadskip

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ShortsTest {
    private val screen = 2400

    @Test fun fullScreenShortsPlayerSendsBack() {
        assertTrue(Shorts.shouldGoBack(playerHeight = 2300, screenHeight = screen, now = 10_000, lastBackAt = 0))
    }

    @Test fun shortsShelfInFeedIsLeftAlone() {
        // A small row of Shorts on the home feed must not throw the user out of YouTube.
        assertFalse(Shorts.shouldGoBack(playerHeight = 600, screenHeight = screen, now = 10_000, lastBackAt = 0))
    }

    @Test fun noDoubleBackWhileTheFirstOneIsStillAnimating() {
        // Two backs in a row would leave YouTube altogether.
        assertFalse(Shorts.shouldGoBack(playerHeight = 2300, screenHeight = screen, now = 10_500, lastBackAt = 10_000))
        assertTrue(Shorts.shouldGoBack(playerHeight = 2300, screenHeight = screen, now = 11_600, lastBackAt = 10_000))
    }
}
