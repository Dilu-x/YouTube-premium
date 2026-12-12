package pr.youtube.Ui.Screen

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import pr.youtube.Net.Downloads
import pr.youtube.Net.InnerTube
import pr.youtube.Net.VideoItem

private val BG = Color(0xFF0F0F0F)
private val CARD = Color(0xFF1A1A1A)
private val GREY = Color(0xFFAAAAAA)

@Composable
fun HomeScreen(onOpen: (String) -> Unit) {
    var videos by remember { mutableStateOf<List<VideoItem>>(emptyList()) }
    var loading by remember { mutableStateOf(true) }
    var error by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(Unit) {
        val result = withContext(Dispatchers.IO) {
            try {
                InnerTube.trending()
            } catch (e: Exception) {
                emptyList<VideoItem>()
            }
        }
        loading = false
        if (result.isEmpty()) error = "Could not load videos. Check your internet." else videos = result
    }

    Column(modifier = Modifier.fillMaxSize().background(BG)) {
        BrandBar()
        when {
            loading -> CenterBox { CircularProgressIndicator(color = Color(0xFFFF0000)) }
            error != null -> CenterBox {
                Text(text = error!!, color = GREY, fontSize = 15.sp)
            }
            else -> VideoList(videos, onOpen)
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SearchScreen(onOpen: (String) -> Unit) {
    var query by remember { mutableStateOf("") }
    var videos by remember { mutableStateOf<List<VideoItem>>(emptyList()) }
    var loading by remember { mutableStateOf(false) }
    var searched by remember { mutableStateOf(false) }

    Column(modifier = Modifier.fillMaxSize().background(BG)) {
        BrandBar()
        OutlinedTextField(
            value = query,
            onValueChange = { query = it },
            modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp),
            singleLine = true,
            placeholder = { Text("Search YouTube", color = GREY) },
            trailingIcon = {
                Icon(
                    imageVector = Icons.Filled.Search,
                    contentDescription = "Search",
                    tint = Color.White,
                    modifier = Modifier.clickable {
                        if (query.isNotBlank()) {
                            loading = true
                            searched = true
                        }
                    }
                )
            }
        )
        if (loading) {
            LaunchedEffect(query) {
                val q = query
                val result = withContext(Dispatchers.IO) {
                    try {
                        InnerTube.search(q)
                    } catch (e: Exception) {
                        emptyList<VideoItem>()
                    }
                }
                videos = result
                loading = false
            }
            CenterBox { CircularProgressIndicator(color = Color(0xFFFF0000)) }
        } else if (searched && videos.isEmpty()) {
            CenterBox { Text("No results.", color = GREY, fontSize = 15.sp) }
        } else {
            VideoList(videos, onOpen)
        }
    }
}

@Composable
fun ChannelScreen(
    channelId: String,
    fallbackName: String,
    onBack: () -> Unit,
    onOpen: (String) -> Unit
) {
    var name by remember { mutableStateOf(fallbackName) }
    var avatar by remember { mutableStateOf("") }
    var banner by remember { mutableStateOf("") }
    var videos by remember { mutableStateOf<List<VideoItem>>(emptyList()) }
    var loading by remember { mutableStateOf(true) }

    LaunchedEffect(channelId) {
        val result = withContext(Dispatchers.IO) {
            try {
                InnerTube.channel(channelId)
            } catch (e: Exception) {
                null
            }
        }
        loading = false
        if (result != null) {
            videos = result.videos
            avatar = result.avatar
            banner = result.banner
            if (result.name.isNotBlank()) name = result.name
        }
    }

    Column(modifier = Modifier.fillMaxSize().background(BG)) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(start = 6.dp, top = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Back",
                color = Color.White,
                fontSize = 15.sp,
                modifier = Modifier.clickable { onBack() }.padding(8.dp)
            )
            Text(
                text = name.ifBlank { "Channel" },
                color = Color.White,
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(start = 4.dp)
            )
        }

        LazyColumn(modifier = Modifier.fillMaxSize()) {
            item {
                if (banner.isNotBlank()) {
                    AsyncImage(
                        model = banner,
                        contentDescription = "Channel banner",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .fillMaxWidth()
                            .aspectRatio(6.2f)
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth().padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (avatar.isNotBlank()) {
                        AsyncImage(
                            model = avatar,
                            contentDescription = name,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.size(58.dp).clip(CircleShape)
                        )
                    } else {
                        Box(
                            modifier = Modifier.size(58.dp).background(Color(0xFF303030), CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = name.take(1).uppercase(),
                                color = Color.White,
                                fontSize = 22.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Column {
                        Text(
                            text = name.ifBlank { "Channel" },
                            color = Color.White,
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Text(text = "Videos", color = GREY, fontSize = 12.sp)
                    }
                }
                if (loading) {
                    Box(
                        modifier = Modifier.fillMaxWidth().height(160.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        CircularProgressIndicator(color = Color(0xFFFF0000))
                    }
                } else if (videos.isEmpty()) {
                    Text(
                        text = "No videos on this channel.",
                        color = GREY,
                        fontSize = 15.sp,
                        modifier = Modifier.padding(20.dp)
                    )
                }
            }
            items(videos) { video ->
                VideoRow(video) { onOpen(video.id) }
            }
        }
    }
}

@Composable
fun DownloadsScreen(onOpen: (String) -> Unit) {
    val context = LocalContext.current
    var items by remember { mutableStateOf(Downloads.list(context)) }

    LaunchedEffect(Unit) {
        items = withContext(Dispatchers.IO) { Downloads.list(context) }
    }

    Column(modifier = Modifier.fillMaxSize().background(BG)) {
        BrandBar()
        if (items.isEmpty()) {
            CenterBox {
                Text(
                    "No downloads yet. Open a video and tap Download.",
                    color = GREY,
                    fontSize = 15.sp
                )
            }
        } else {
            LazyColumn(modifier = Modifier.fillMaxSize()) {
                items(items) { saved ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onOpen(saved.id) }
                            .padding(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .width(150.dp)
                                .aspectRatio(16f / 9f)
                                .background(CARD, RoundedCornerShape(8.dp))
                        ) {
                            AsyncImage(
                                model = saved.thumb,
                                contentDescription = saved.title,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize()
                            )
                        }
                        Spacer(modifier = Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = saved.title,
                                color = Color.White,
                                fontSize = 13.sp,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = "Saved • tap to play",
                                color = Color(0xFF62D98B),
                                fontSize = 11.sp
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun BrandBar() {
    Row(
        modifier = Modifier.fillMaxWidth().padding(start = 14.dp, top = 14.dp, bottom = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(text = "YouTube", color = Color.White, fontSize = 22.sp, fontWeight = FontWeight.Bold)
        Spacer(modifier = Modifier.width(6.dp))
        Text(text = "PREMIUM", color = Color(0xFFD4AF37), fontSize = 11.sp, fontWeight = FontWeight.Bold)
    }
}

@Composable
private fun CenterBox(content: @Composable () -> Unit) {
    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        content()
    }
}

@Composable
private fun VideoList(videos: List<VideoItem>, onOpen: (String) -> Unit) {
    LazyColumn(modifier = Modifier.fillMaxSize()) {
        items(videos) { video ->
            VideoRow(video) { onOpen(video.id) }
        }
    }
}

@Composable
fun VideoRow(video: VideoItem, onClick: () -> Unit) {
    Column(modifier = Modifier.fillMaxWidth().clickable { onClick() }) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp)
                .aspectRatio(16f / 9f)
                .background(CARD, RoundedCornerShape(12.dp))
        ) {
            AsyncImage(
                model = video.thumb,
                contentDescription = video.title,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
            if (video.duration.isNotBlank()) {
                Text(
                    text = video.duration,
                    color = Color.White,
                    fontSize = 11.sp,
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(6.dp)
                        .background(Color(0xCC000000), RoundedCornerShape(4.dp))
                        .padding(horizontal = 4.dp, vertical = 1.dp)
                )
            }
        }
        Row(modifier = Modifier.fillMaxWidth().padding(8.dp)) {
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .background(Color(0xFF303030), CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = video.channel.take(1).uppercase(),
                    color = Color.White,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold
                )
            }
            Spacer(modifier = Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = video.title,
                    color = Color.White,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Medium,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = listOf(video.channel, video.views).filter { it.isNotBlank() }.joinToString(" • "),
                    color = GREY,
                    fontSize = 12.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
        Spacer(modifier = Modifier.height(6.dp))
    }
}

@Composable
fun BottomBar(tab: Int, onTab: (Int) -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth().background(Color(0xFF161616)).padding(vertical = 8.dp),
        horizontalArrangement = Arrangement.SpaceEvenly
    ) {
        BottomItem("Home", tab == 0) { onTab(0) }
        BottomItem("Search", tab == 1) { onTab(1) }
        BottomItem("Downloads", tab == 2) { onTab(2) }
    }
}

@Composable
private fun BottomItem(label: String, selected: Boolean, onClick: () -> Unit) {
    val icon = when (label) {
        "Home" -> Icons.Filled.Home
        "Search" -> Icons.Filled.Search
        else -> Icons.Filled.Download
    }
    Column(
        modifier = Modifier.clickable { onClick() }.padding(horizontal = 18.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = if (selected) Color.White else GREY
        )
        Text(
            text = label,
            color = if (selected) Color.White else GREY,
            fontSize = 11.sp
        )
    }
}
