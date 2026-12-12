package pr.youtube.Ui.Screen

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import com.google.android.exoplayer2.ExoPlayer
import com.google.android.exoplayer2.MediaItem
import com.google.android.exoplayer2.source.DefaultMediaSourceFactory
import com.google.android.exoplayer2.ui.PlayerView
import com.google.android.exoplayer2.upstream.DefaultHttpDataSource
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import pr.youtube.Net.InnerTube
import pr.youtube.Net.PlayResult
import pr.youtube.Net.VideoItem

/**
 * Native player screen. ExoPlayer plays the direct video link,
 * so no web page and no WebView are used.
 */
@Composable
fun PlayerScreen(
    videoId: String,
    onChannel: (String, String) -> Unit,
    onOpen: (String) -> Unit,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    var result by remember { mutableStateOf<PlayResult?>(null) }
    var error by remember { mutableStateOf<String?>(null) }
    var loading by remember { mutableStateOf(true) }
    var related by remember { mutableStateOf<List<VideoItem>>(emptyList()) }

    val dataSource = remember {
        DefaultHttpDataSource.Factory()
            .setUserAgent(InnerTube.STREAM_UA)
            .setAllowCrossProtocolRedirects(true)
            .setDefaultRequestProperties(mapOf("Referer" to "https://www.youtube.com/"))
    }

    val player = remember {
        ExoPlayer.Builder(context)
            .setMediaSourceFactory(DefaultMediaSourceFactory(dataSource))
            .build()
    }

    DisposableEffect(Unit) {
        onDispose { player.release() }
    }

    LaunchedEffect(videoId) {
        loading = true
        error = null
        related = emptyList()
        val r = withContext(Dispatchers.IO) {
            try {
                InnerTube.play(videoId)
            } catch (e: Exception) {
                null
            }
        }
        loading = false
        if (r == null) {
            error = "This video cannot play right now. Try another video."
        } else {
            result = r
            player.setMediaItem(MediaItem.fromUri(r.url))
            player.prepare()
            player.playWhenReady = true
        }
        related = withContext(Dispatchers.IO) {
            try {
                InnerTube.related(videoId)
            } catch (e: Exception) {
                emptyList<VideoItem>()
            }
        }
    }

    Column(modifier = Modifier.fillMaxSize().background(Color(0xFF0F0F0F))) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Back",
                color = Color.White,
                fontSize = 15.sp,
                modifier = Modifier.clickable { onBack() }.padding(6.dp)
            )
        }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(16f / 9f)
                .background(Color.Black)
        ) {
            AndroidView(
                modifier = Modifier.fillMaxSize(),
                factory = { ctx ->
                    PlayerView(ctx).apply {
                        this.player = player
                        useController = true
                    }
                }
            )
            if (loading) {
                CircularProgressIndicator(
                    color = Color(0xFFFF0000),
                    modifier = Modifier.align(Alignment.Center)
                )
            }
            if (error != null) {
                Text(
                    text = error!!,
                    color = Color(0xFFFFAAAA),
                    fontSize = 14.sp,
                    modifier = Modifier.align(Alignment.Center).padding(16.dp)
                )
            }
        }

        val item = result?.item
        LazyColumn(modifier = Modifier.fillMaxWidth()) {
            item {
                if (item != null) {
                    Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)) {
                        Text(
                            text = item.title,
                            color = Color.White,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Medium
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = listOf(item.channel, item.views)
                                .filter { it.isNotBlank() }.joinToString(" • "),
                            color = Color(0xFFAAAAAA),
                            fontSize = 13.sp,
                            modifier = Modifier.clickable(enabled = item.channelId.isNotBlank()) {
                                onChannel(item.channelId, item.channel)
                            }
                        )
                    }
                }
                Text(
                    text = "Next videos",
                    color = Color.White,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(start = 14.dp, top = 6.dp, bottom = 4.dp)
                )
            }
            items(related) { video ->
                VideoRow(video) { onOpen(video.id) }
            }
        }
    }
}
