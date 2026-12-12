package pr.youtube.Ui.Screen

import android.annotation.SuppressLint
import android.graphics.Bitmap
import android.webkit.CookieManager
import android.webkit.WebChromeClient
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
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
import pr.youtube.Net.Auth

private const val LOGIN_URL = "https://m.youtube.com/"
private const val MOBILE_UA =
    "Mozilla/5.0 (Linux; Android 13; Pixel 7) AppleWebKit/537.36 (KHTML, like Gecko) " +
        "Chrome/120.0.0.0 Mobile Safari/537.36"

/**
 * Sign in on YouTube's own web page. The page runs in a WebView, the
 * user types their own Google password on youtube.com, and the app only
 * copies the session cookie after the login. Cookies are sent to
 * YouTube by the player, so blocked videos can play.
 */
@SuppressLint("SetJavaScriptEnabled")
@Composable
fun WebLoginScreen(onBack: () -> Unit, onSaved: () -> Unit) {
    val context = LocalContext.current
    var progress by remember { mutableStateOf(0) }
    var status by remember { mutableStateOf("Tap Sign in on the page below.") }
    var saved by remember { mutableStateOf(false) }
    val cookies = remember { CookieManager.getInstance() }

    val web = remember {
        WebView(context).apply {
            settings.javaScriptEnabled = true
            settings.domStorageEnabled = true
            settings.databaseEnabled = true
            settings.cacheMode = WebSettings.LOAD_DEFAULT
            settings.userAgentString = MOBILE_UA
            settings.mediaPlaybackRequiresUserGesture = true
            settings.setSupportMultipleWindows(false)
            webViewClient = object : WebViewClient() {
                override fun onPageStarted(view: WebView?, url: String?, favicon: Bitmap?) {
                    progress = 10
                }

                override fun onPageFinished(view: WebView?, url: String?) {
                    progress = 100
                    val text = cookies.getCookie("https://www.youtube.com") ?: ""
                    if (text.contains("SAPISID=") || text.contains("SID=")) {
                        if (!saved) {
                            Auth.save(context, text)
                            cookies.flush()
                            saved = true
                            status = "Signed in. Press Done."
                        }
                    }
                }
            }
            webChromeClient = object : WebChromeClient() {
                override fun onProgressChanged(view: WebView?, newProgress: Int) {
                    progress = newProgress
                }
            }
            cookies.setAcceptCookie(true)
            cookies.setAcceptThirdPartyCookies(this, true)
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            cookies.flush()
            web.stopLoading()
            web.destroy()
        }
    }

    Column(modifier = Modifier.fillMaxSize().background(Color(0xFF0F0F0F))) {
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
                text = "Sign in to YouTube",
                color = Color.White,
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(start = 4.dp)
            )
        }

        AndroidView(
            factory = { web },
            modifier = Modifier.fillMaxWidth().weight(1f)
        )

        if (progress in 1..99) {
            LinearProgressIndicator(
                progress = progress / 100f,
                modifier = Modifier.fillMaxWidth().height(2.dp),
                color = Color(0xFFFF0000),
                backgroundColor = Color(0xFF272727)
            )
        } else {
            Spacer(modifier = Modifier.height(2.dp))
        }

        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(text = status, color = if (saved) Color(0xFF62D98B) else Color(0xFFAAAAAA), fontSize = 13.sp)
            Spacer(modifier = Modifier.weight(1f))
            if (!saved) {
                Text(
                    text = "Save now",
                    color = Color.White,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier
                        .background(Color(0xFF272727), RoundedCornerShape(50.dp))
                        .clickable {
                            val text = cookies.getCookie("https://www.youtube.com") ?: ""
                            if (text.contains("SAPISID=") || text.contains("SID=")) {
                                Auth.save(context, text)
                                cookies.flush()
                                saved = true
                                status = "Signed in. Press Done."
                            } else {
                                status = "Not signed in yet. Finish the YouTube login first."
                            }
                        }
                        .padding(horizontal = 14.dp, vertical = 8.dp)
                )
            }
        }

        Box(modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 6.dp)) {
            Text(
                text = "Done",
                color = Color.White,
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        if (saved) Color(0xFFFF0000) else Color(0xFF272727),
                        RoundedCornerShape(50.dp)
                    )
                    .clickable(enabled = saved) { onSaved() }
                    .padding(vertical = 12.dp)
            )
        }
        Spacer(modifier = Modifier.height(8.dp))
    }
}
