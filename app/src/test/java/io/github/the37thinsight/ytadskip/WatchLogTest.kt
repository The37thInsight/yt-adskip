package io.github.the37thinsight.ytadskip

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class WatchLogTest {
    private val wall0 = 1_800_000_000_000L
    // uptime t (ms) maps to wall clock wall0 + t
    private fun WatchLog.at(t: Long, title: String?, playing: Boolean, channel: String? = null) =
        onState(t, wall0 + t, title, channel, playing)

    @Test fun onlyPlayingTimeCounts() {
        val w = WatchLog()
        w.at(0, "A", playing = true, channel = "Kanal A")
        w.at(30_000, "A", playing = false)     // pause 30 s → 60 s
        w.at(60_000, "A", playing = true)
        assertEquals(WatchEntry("A", "Kanal A", wall0, 50_000), w.onLeft(80_000))
    }

    @Test fun newTitleClosesThePreviousVideoAtThatMoment() {
        val w = WatchLog()
        w.at(0, "A", playing = true)
        val done = w.at(40_000, "B", playing = true)!!
        assertEquals("A", done.title)
        assertEquals(40_000L, done.watchedMs)
        assertEquals(10_000L, w.onLeft(50_000)!!.watchedMs)
    }

    @Test fun openedButNeverPlayedIsNotLogged() {
        val w = WatchLog()
        w.at(0, "A", playing = false)
        assertNull(w.at(600_000, "B", playing = false))
    }

    @Test fun shortFlickersAreDropped() {
        val w = WatchLog()
        w.at(0, "A", playing = true)
        assertNull(w.at(2_000, "B", playing = true))
        assertNull(w.onLeft(4_000))
    }

    @Test fun channelArrivingLateIsKept() {
        val w = WatchLog()
        w.at(0, "A", playing = true)
        w.at(1_000, "A", playing = true, channel = "Kanal A")
        assertEquals("Kanal A", w.onLeft(20_000)!!.channel)
    }

    @Test fun leavingTwiceLogsOnce() {
        val w = WatchLog()
        w.at(0, "A", playing = true)
        w.onLeft(10_000)
        assertNull(w.onLeft(20_000))
    }

    @Test fun entryIsOneJsonLine() {
        val line = WatchEntry("Säg \"hej\"", null, wall0, 61_000).toJsonLine()
        assertEquals("""{"title":"Säg \"hej\"","channel":null,"start":"${java.time.Instant.ofEpochMilli(wall0)}","watchedSec":61}""", line)
    }
}
