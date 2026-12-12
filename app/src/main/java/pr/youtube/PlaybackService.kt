package pr.youtube

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.IBinder
import androidx.core.app.NotificationCompat
import com.google.android.exoplayer2.Player
import pr.youtube.Play.Playback

/**
 * Keeps the app in the foreground while a video or song plays,
 * and shows a notification with a play/pause button.
 */
class PlaybackService : Service() {

    private var listening: Player? = null

    private val listener = object : Player.Listener {
        override fun onIsPlayingChanged(isPlaying: Boolean) = update()
        override fun onPlaybackStateChanged(playbackState: Int) = update()
    }

    override fun onCreate() {
        super.onCreate()
        createChannel()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == ACTION_TOGGLE) {
            Playback.player?.let {
                it.playWhenReady = !it.playWhenReady
            }
        }
        val player = Playback.player
        if (player == null) {
            stopSelf()
            return START_NOT_STICKY
        }
        if (listening !== player) {
            listening?.removeListener(listener)
            listening = player
            player.addListener(listener)
        }
        startForeground(NOTIF_ID, build())
        return START_STICKY
    }

    private fun update() {
        try {
            val manager = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            manager.notify(NOTIF_ID, build())
        } catch (e: Exception) {
        }
    }

    private fun build(): Notification {
        val player = Playback.player
        val playing = player?.isPlaying == true

        val open = Intent(this, MainActivity::class.java)
        val openPending = PendingIntent.getActivity(
            this, 0, open,
            if (Build.VERSION.SDK_INT >= 23) PendingIntent.FLAG_IMMUTABLE else 0
        )
        val toggle = Intent(this, PlaybackService::class.java).setAction(ACTION_TOGGLE)
        val togglePending = PendingIntent.getService(
            this, 1, toggle,
            if (Build.VERSION.SDK_INT >= 23) PendingIntent.FLAG_IMMUTABLE else 0
        )

        return NotificationCompat.Builder(this, CHANNEL)
            .setSmallIcon(android.R.drawable.ic_media_play)
            .setContentTitle(Playback.title.ifBlank { "YouTube Premium" })
            .setContentText(Playback.subtitle)
            .setContentIntent(openPending)
            .setOngoing(playing)
            .setOnlyAlertOnce(true)
            .addAction(
                if (playing) android.R.drawable.ic_media_pause else android.R.drawable.ic_media_play,
                if (playing) "Pause" else "Play",
                togglePending
            )
            .build()
    }

    private fun createChannel() {
        if (Build.VERSION.SDK_INT >= 26) {
            val channel = NotificationChannel(
                CHANNEL,
                "Playback",
                NotificationManager.IMPORTANCE_LOW
            )
            val manager = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            manager.createNotificationChannel(channel)
        }
    }

    override fun onDestroy() {
        listening?.removeListener(listener)
        listening = null
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    companion object {
        private const val CHANNEL = "playback"
        private const val NOTIF_ID = 1001
        const val ACTION_TOGGLE = "pr.youtube.TOGGLE"
    }
}
