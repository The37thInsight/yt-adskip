package io.github.the37thinsight.ytadskip

import android.content.ComponentName
import android.media.MediaMetadata
import android.media.session.MediaController
import android.media.session.MediaSessionManager
import android.media.session.PlaybackState
import android.os.SystemClock
import android.service.notification.NotificationListenerService
import android.util.Log
import java.io.File
import java.io.IOException

/**
 * Watch log. Notification access is only needed to read media sessions; notifications themselves are
 * never read (onNotificationPosted is not overridden). Only YouTube's session is followed, and each
 * finished video becomes one line in watchlog.jsonl in the app's own folder. Nothing is sent anywhere.
 */
class WatchListener : NotificationListenerService() {
    private val log = WatchLog()
    private var yt: MediaController? = null
    private var sessions: MediaSessionManager? = null

    private val callback = object : MediaController.Callback() {
        override fun onPlaybackStateChanged(state: PlaybackState?) = update()
        override fun onMetadataChanged(metadata: MediaMetadata?) = update()
        override fun onSessionDestroyed() = follow(null)
    }

    private val sessionsChanged = MediaSessionManager.OnActiveSessionsChangedListener { list ->
        follow(list?.firstOrNull { it.packageName == AdSkipService.YT })
    }

    override fun onListenerConnected() {
        val m = getSystemService(MediaSessionManager::class.java)
        val me = ComponentName(this, WatchListener::class.java)
        sessions = m
        m.addOnActiveSessionsChangedListener(sessionsChanged, me)
        follow(m.getActiveSessions(me).firstOrNull { it.packageName == AdSkipService.YT })
    }

    override fun onListenerDisconnected() {
        sessions?.removeOnActiveSessionsChangedListener(sessionsChanged)
        follow(null)
    }

    private fun follow(c: MediaController?) {
        if (c?.sessionToken == yt?.sessionToken) return
        yt?.unregisterCallback(callback)
        write(log.onLeft(SystemClock.uptimeMillis()))
        yt = c
        c?.registerCallback(callback)
        update()
    }

    private fun update() {
        val c = yt ?: return
        val md = c.metadata
        val title = md?.getString(MediaMetadata.METADATA_KEY_TITLE)?.trim()?.takeIf(String::isNotEmpty)
        val channel = md?.getString(MediaMetadata.METADATA_KEY_ARTIST)?.trim()?.takeIf(String::isNotEmpty)
        val playing = c.playbackState?.state == PlaybackState.STATE_PLAYING
        write(log.onState(SystemClock.uptimeMillis(), System.currentTimeMillis(), title, channel, playing))
    }

    private fun write(e: WatchEntry?) {
        e ?: return
        try {
            val dir = getExternalFilesDir(null) ?: return
            File(dir, "watchlog.jsonl").appendText(e.toJsonLine() + "\n")
        } catch (x: IOException) {
            Log.w("YtAdSkip", "watch log write failed: ${x.message}")
        }
    }
}
