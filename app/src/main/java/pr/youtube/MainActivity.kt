package pr.youtube

import android.annotation.SuppressLint
import android.app.AlertDialog
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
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
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import pr.youtube.Net.Auth
import pr.youtube.Net.Update
import pr.youtube.Ui.Screen.BottomBar
import pr.youtube.Ui.Screen.ChannelScreen
import pr.youtube.Ui.Screen.DownloadsScreen
import pr.youtube.Ui.Screen.HomeScreen
import pr.youtube.Ui.Screen.Page1
import pr.youtube.Ui.Screen.Page2
import pr.youtube.Ui.Screen.PlaylistScreen
import pr.youtube.Ui.Screen.PlayerScreen
import pr.youtube.Ui.Screen.SearchScreen
import pr.youtube.Ui.Screen.SignInScreen
import pr.youtube.Ui.Screen.WebLoginScreen
import pr.youtube.Utils.AppRequest
import pr.youtube.Utils.AppTools


class MainActivity : ComponentActivity() {

    @SuppressLint("WrongThread")
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        AppTools.checkAppCloning(this)
        askNotificationPermission()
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

    private fun askNotificationPermission() {
        if (Build.VERSION.SDK_INT >= 33) {
            val permission = "android.permission.POST_NOTIFICATIONS"
            val granted = ContextCompat.checkSelfPermission(
                this, permission
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) {
                ActivityCompat.requestPermissions(this, arrayOf(permission), 21)
            }
        }
    }
}

@Composable
private fun NativeApp() {
    val context = LocalContext.current
    var tab by remember { mutableStateOf(0) }
    var playingId by remember { mutableStateOf<String?>(null) }
    var channelId by remember { mutableStateOf<String?>(null) }
    var channelName by remember { mutableStateOf("") }
    var playlistId by remember { mutableStateOf<String?>(null) }
    var playlistTitle by remember { mutableStateOf("") }
    var signIn by remember { mutableStateOf(false) }
    var webLogin by remember { mutableStateOf(false) }
    var reload by remember { mutableStateOf(0) }

    // Notification listener service, started once.
    LaunchedEffect(Unit) {
        // Load the saved YouTube session, if the user added one.
        Auth.load(context)
        if (!AppTools.isServiceRunning(context)) {
            ContextCompat.startForegroundService(
                context,
                Intent(context, MainService::class.java)
            )
        }
        // Update check from our GitHub repository.
        val info = withContext(Dispatchers.IO) {
            try {
                Update.check()
            } catch (e: Exception) {
                null
            }
        }
        if (info != null && Update.isNewer(info.version, BuildConfig.VERSION_NAME)) {
            AlertDialog.Builder(context)
                .setTitle("Update available")
                .setMessage("Version ${info.version} is ready. Your version is ${BuildConfig.VERSION_NAME}.")
                .setPositiveButton("Download") { _, _ ->
                    try {
                        context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(info.url)))
                    } catch (e: Exception) {
                    }
                }
                .setNegativeButton("Later", null)
                .show()
        }
    }

    Box(modifier = Modifier.fillMaxSize().background(Color(0xFF0F0F0F))) {
        val id = playingId
        if (id != null) {
            BackHandler { playingId = null }
            PlayerScreen(
                videoId = id,
                reloadKey = reload,
                onChannel = { cid, cname ->
                    channelId = cid
                    channelName = cname
                },
                onOpen = { playingId = it },
                onSignIn = { signIn = true },
                onBack = { playingId = null }
            )
        } else {
            Column(modifier = Modifier.fillMaxSize()) {
                Box(modifier = Modifier.weight(1f)) {
                    when (tab) {
                        0 -> HomeScreen({ playingId = it }, { signIn = true })
                        1 -> SearchScreen({ playingId = it }, { signIn = true })
                        else -> DownloadsScreen({ playingId = it }, { signIn = true })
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
                },
                onPlaylist = { pid, ptitle ->
                    playlistId = pid
                    playlistTitle = ptitle
                }
            )
        }

        val pid = playlistId
        if (pid != null) {
            BackHandler { playlistId = null }
            PlaylistScreen(
                playlistId = pid,
                fallbackTitle = playlistTitle,
                onBack = { playlistId = null },
                onOpen = { newId ->
                    playlistId = null
                    channelId = null
                    playingId = newId
                }
            )
        }

        if (signIn) {
            BackHandler { signIn = false }
            SignInScreen(
                onBack = { signIn = false },
                onWeb = {
                    webLogin = true
                    signIn = false
                },
                onDone = {
                    signIn = false
                    reload++
                }
            )
        }

        if (webLogin) {
            BackHandler {
                webLogin = false
                signIn = true
            }
            WebLoginScreen(
                onBack = {
                    webLogin = false
                    signIn = true
                },
                onSaved = {
                    webLogin = false
                    reload++
                }
            )
        }
    }
}
