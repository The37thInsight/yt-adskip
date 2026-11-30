package io.github.the37thinsight.ytadskip

import org.json.JSONObject
import java.time.Instant

data class WatchEntry(val title: String, val channel: String?, val startWallMs: Long, val watchedMs: Long) {
    fun toJsonLine(): String =
        "{\"title\":${JSONObject.quote(title)},\"channel\":${channel?.let { JSONObject.quote(it) } ?: "null"}," +
            "\"start\":\"${Instant.ofEpochMilli(startWallMs)}\",\"watchedSec\":${watchedMs / 1000}}"
}

/**
 * Fed from YouTube's media session. One video at a time: a new title closes the previous one,
 * and only time in the PLAYING state counts. Videos played for less than MIN_MS are dropped.
 */
class WatchLog {
    companion object {
        const val MIN_MS = 5_000L
    }

    private var title: String? = null
    private var channel: String? = null
    private var startWall = 0L
    private var playedMs = 0L
    private var playingSince: Long? = null

    fun onState(nowUp: Long, nowWall: Long, newTitle: String?, newChannel: String?, playing: Boolean): WatchEntry? {
        var done: WatchEntry? = null
        if (newTitle != null && newTitle != title) {
            done = close(nowUp)
            title = newTitle
            channel = newChannel
            startWall = nowWall
            playedMs = 0
        } else if (channel == null) {
            channel = newChannel
        }
        if (title == null) return done
        val since = playingSince
        if (playing && since == null) playingSince = nowUp
        if (!playing && since != null) {
            playedMs += nowUp - since
            playingSince = null
        }
        return done
    }

    fun onLeft(nowUp: Long): WatchEntry? = close(nowUp)

    private fun close(nowUp: Long): WatchEntry? {
        val t = title ?: return null
        playingSince?.let { playedMs += nowUp - it }
        title = null
        playingSince = null
        return if (playedMs >= MIN_MS) WatchEntry(t, channel, startWall, playedMs) else null
    }
}
