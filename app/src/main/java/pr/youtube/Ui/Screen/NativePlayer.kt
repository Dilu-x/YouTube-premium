package pr.youtube.Ui.Screen

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import com.google.android.exoplayer2.ui.PlayerView
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import pr.youtube.Net.Downloads
import pr.youtube.Net.InnerTube
import pr.youtube.Net.VideoItem
import pr.youtube.Play.Playback

/**
 * Native player screen. ExoPlayer plays the direct video link,
 * so no web page and no WebView are used. Sound keeps playing
 * after this screen is closed.
 */
@Composable
fun PlayerScreen(
    videoId: String,
    reloadKey: Int = 0,
    onChannel: (String, String) -> Unit,
    onOpen: (String) -> Unit,
    onSignIn: () -> Unit,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val player = remember { Playback.get(context) }

    var item by remember { mutableStateOf<VideoItem?>(null) }
    var streamUrl by remember { mutableStateOf<String?>(null) }
    var error by remember { mutableStateOf<String?>(null) }
    var loading by remember { mutableStateOf(true) }
    var related by remember { mutableStateOf<List<VideoItem>>(emptyList()) }
    var saved by remember { mutableStateOf(Downloads.has(context, videoId)) }
    var downloadText by remember { mutableStateOf("") }

    LaunchedEffect(videoId, reloadKey) {
        loading = true
        error = null
        related = emptyList()
        downloadText = ""
        saved = Downloads.has(context, videoId)

        if (saved) {
            val store = withContext(Dispatchers.IO) { Downloads.list(context) }
            val entry = store.firstOrNull { it.id == videoId }
            val video = VideoItem(
                videoId,
                entry?.title ?: "Saved video",
                entry?.channel ?: "",
                "",
                "",
                entry?.thumb ?: ""
            )
            item = video
            val path = withContext(Dispatchers.IO) { Downloads.file(context, videoId).absolutePath }
            streamUrl = "file://$path"
            Playback.play(context, "file://$path", video.title, video.channel, video.thumb)
            loading = false
        } else {
            val result = withContext(Dispatchers.IO) {
                try {
                    InnerTube.play(videoId)
                } catch (e: Exception) {
                    null
                }
            }
            loading = false
            if (result == null) {
                error = "This video cannot play right now."
            } else {
                item = result.item
                streamUrl = result.url
                Playback.play(context, result.url, result.item.title, result.item.channel, result.item.thumb)
            }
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
                Column(
                    modifier = Modifier.align(Alignment.Center).padding(16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = error!!,
                        color = Color(0xFFFFAAAA),
                        fontSize = 14.sp
                    )
                    val reason = InnerTube.lastReason
                    if (reason.isNotBlank()) {
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = "YouTube says: $reason",
                            color = Color(0xFFAAAAAA),
                            fontSize = 12.sp
                        )
                    }
                    Spacer(modifier = Modifier.height(12.dp))
                    Text(
                        text = if (InnerTube.signedIn) "Sign in again" else "Sign in to play",
                        color = Color.White,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier
                            .background(Color(0xFF272727), RoundedCornerShape(50.dp))
                            .clickable { onSignIn() }
                            .padding(horizontal = 16.dp, vertical = 8.dp)
                    )
                }
            }
        }

        LazyColumn(modifier = Modifier.fillMaxWidth()) {
            item {
                val video = item
                if (video != null) {
                    Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)) {
                        Text(
                            text = video.title,
                            color = Color.White,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Medium
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = listOf(video.channel, video.views)
                                .filter { it.isNotBlank() }.joinToString(" • "),
                            color = Color(0xFFAAAAAA),
                            fontSize = 13.sp,
                            modifier = Modifier.clickable(enabled = video.channelId.isNotBlank()) {
                                onChannel(video.channelId, video.channel)
                            }
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            if (saved) {
                                Text(
                                    text = "Saved offline",
                                    color = Color(0xFF62D98B),
                                    fontSize = 13.sp
                                )
                            } else {
                                Text(
                                    text = "Download",
                                    color = Color.White,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier
                                        .background(Color(0xFF272727))
                                        .clickable {
                                            val url = streamUrl
                                            if (url != null && downloadText.isEmpty()) {
                                                downloadText = "Starting..."
                                                scope.launch {
                                                    val ok = withContext(Dispatchers.IO) {
                                                        Downloads.download(context, video, url) { p ->
                                                            downloadText = "Downloading $p%"
                                                        }
                                                    }
                                                    downloadText = if (ok) "Saved offline" else "Download failed"
                                                    saved = ok
                                                }
                                            }
                                        }
                                        .padding(horizontal = 14.dp, vertical = 8.dp)
                                )
                            }
                            if (downloadText.isNotEmpty() && !saved) {
                                Spacer(modifier = Modifier.padding(horizontal = 6.dp))
                                Text(text = downloadText, color = Color(0xFFAAAAAA), fontSize = 12.sp)
                            }
                        }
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
