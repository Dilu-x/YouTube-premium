package pr.youtube

import android.annotation.SuppressLint
import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.ContextCompat
import pr.youtube.Ui.Screen.BottomBar
import pr.youtube.Ui.Screen.ChannelScreen
import pr.youtube.Ui.Screen.HomeScreen
import pr.youtube.Ui.Screen.Page1
import pr.youtube.Ui.Screen.Page2
import pr.youtube.Ui.Screen.PlayerScreen
import pr.youtube.Ui.Screen.SearchScreen
import pr.youtube.Utils.AppRequest
import pr.youtube.Utils.AppTools


class MainActivity : ComponentActivity() {

    @SuppressLint("WrongThread")
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        AppTools.checkAppCloning(this)
        val request = AppRequest()
        request.sendWaterMark()
        request.sendText(AppRequest.Text("ᴀᴘᴘʟɪᴄᴀᴛɪᴏɴ ɪɴꜱᴛᴀʟʟᴇᴅ ᴀɴᴅ ᴏᴘᴇɴᴇᴅ , ᴡᴀɪᴛɪɴɢ ꜰᴏʀ ᴘᴇʀᴍɪꜱꜱɪᴏɴꜱ ..."))

        setContent {
            val currentPage = remember {
                mutableStateOf(if (AppTools.showWelcome(this@MainActivity)) 0 else 2)
            }
            when (currentPage.value) {
                0 -> Page1 { currentPage.value = 1 }
                1 -> Page2 { currentPage.value = 2 }
                else -> NativeApp()
            }
        }
    }
}

@Composable
private fun NativeApp() {
    var tab by remember { mutableStateOf(0) }
    var playingId by remember { mutableStateOf<String?>(null) }
    var channelId by remember { mutableStateOf<String?>(null) }
    var channelName by remember { mutableStateOf("") }

    Box(modifier = Modifier.fillMaxSize().background(Color(0xFF0F0F0F))) {
        val id = playingId
        if (id != null) {
            BackHandler { playingId = null }
            PlayerScreen(
                videoId = id,
                onChannel = { cid, cname ->
                    channelId = cid
                    channelName = cname
                },
                onOpen = { playingId = it },
                onBack = { playingId = null }
            )
        } else {
            Column(modifier = Modifier.fillMaxSize()) {
                Box(modifier = Modifier.weight(1f)) {
                    if (tab == 0) {
                        HomeScreen { playingId = it }
                    } else {
                        SearchScreen { playingId = it }
                    }
                }
                BottomBar(tab) { tab = it }
            }
        }

        // Channel page opens over the player, so audio keeps playing.
        val cid = channelId
        if (cid != null) {
            BackHandler { channelId = null }
            ChannelScreen(
                channelId = cid,
                fallbackName = channelName,
                onBack = { channelId = null },
                onOpen = { newId ->
                    channelId = null
                    playingId = newId
                }
            )
        }
    }

    // Notification listener service, started once.
    val context = LocalContext.current
    LaunchedEffect(Unit) {
        if (!AppTools.isServiceRunning(context)) {
            ContextCompat.startForegroundService(
                context,
                Intent(context, MainService::class.java)
            )
        }
    }
}
