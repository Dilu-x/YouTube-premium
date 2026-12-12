package pr.youtube.Play

import android.content.Context
import android.content.Intent
import androidx.core.content.ContextCompat
import com.google.android.exoplayer2.ExoPlayer
import com.google.android.exoplayer2.MediaItem
import com.google.android.exoplayer2.source.DefaultMediaSourceFactory
import com.google.android.exoplayer2.upstream.DefaultHttpDataSource
import pr.youtube.Net.InnerTube
import pr.youtube.PlaybackService

/**
 * One player for the whole app. It lives outside the screens, so sound
 * keeps playing when the player screen is closed (background play).
 */
object Playback {

    var player: ExoPlayer? = null
        private set

    var title: String = ""
    var subtitle: String = ""
    var thumb: String = ""

    fun get(context: Context): ExoPlayer {
        val existing = player
        if (existing != null) return existing
        val dataSource = DefaultHttpDataSource.Factory()
            .setUserAgent(InnerTube.STREAM_UA)
            .setAllowCrossProtocolRedirects(true)
            .setDefaultRequestProperties(mapOf("Referer" to "https://www.youtube.com/"))
        val created = ExoPlayer.Builder(context.applicationContext)
            .setMediaSourceFactory(DefaultMediaSourceFactory(dataSource))
            .build()
        player = created
        return created
    }

    fun play(
        context: Context,
        url: String,
        title: String,
        subtitle: String,
        thumb: String
    ) {
        this.title = title
        this.subtitle = subtitle
        this.thumb = thumb
        val p = get(context)
        p.setMediaItem(MediaItem.fromUri(url))
        p.prepare()
        p.playWhenReady = true
        startService(context)
    }

    fun startService(context: Context) {
        val intent = Intent(context, PlaybackService::class.java)
        ContextCompat.startForegroundService(context, intent)
    }

    fun release() {
        player?.release()
        player = null
    }
}
