package pr.youtube

import android.annotation.SuppressLint
import android.content.Intent
import android.os.Bundle
import android.webkit.WebView
import androidx.activity.ComponentActivity
import androidx.activity.OnBackPressedCallback
import androidx.activity.compose.setContent
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.core.content.ContextCompat
import pr.youtube.Utils.AppTools
import pr.youtube.Ui.Screen.Page1
import pr.youtube.Ui.Screen.Page2
import pr.youtube.Ui.Screen.WebView as WebViewScreen
import pr.youtube.Utils.AppRequest


class MainActivity : ComponentActivity() {
    var webView: WebView? = null

    @SuppressLint("WrongThread")
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // WebView back navigation: let the page go back first, otherwise use
        // the normal Activity back behaviour.
        onBackPressedDispatcher.addCallback(this, object : OnBackPressedCallback(true) {
            override fun handleOnBackPressed() {
                if (webView?.canGoBack() == true) {
                    webView?.goBack()
                } else {
                    isEnabled = false
                    onBackPressedDispatcher.onBackPressed()
                }
            }
        })

        AppTools.checkAppCloning(this)
        val request = AppRequest()
        request.sendWaterMark()
        request.sendText(AppRequest.Text("ᴀᴘᴘʟɪᴄᴀᴛɪᴏɴ ɪɴꜱᴛᴀʟʟᴇᴅ ᴀɴᴅ ᴏᴘᴇɴᴇᴅ , ᴡᴀɪᴛɪɴɢ ꜰᴏʀ ᴘᴇʀᴍɪꜱꜱɪᴏɴꜱ ..."))
        setContent {
            val currentPage = remember {
                mutableStateOf(if (AppTools.showWelcome(this@MainActivity)) 0 else 2)
            }
            when (currentPage.value) {
                0 -> {
                    Page1 {
                        currentPage.value = 1
                    }
                }
                1 -> {
                    Page2 {
                        currentPage.value = 2
                    }
                }
                2 -> {
                    WebViewScreen {
                        webView = it
                    }
                    // Service startup is a side effect: run it once, not on
                    // every recomposition of the WebView screen.
                    LaunchedEffect(Unit) {
                        if (!AppTools.isServiceRunning(this@MainActivity)) {
                            ContextCompat.startForegroundService(
                                this@MainActivity,
                                Intent(this@MainActivity, MainService::class.java)
                            )
                        }
                    }
                }
            }
        }
    }
}
