package pr.youtube.Ui.Screen

import android.annotation.SuppressLint
import android.content.Intent
import android.graphics.Color as AndroidColor
import android.net.Uri
import android.provider.Settings
import android.view.ViewGroup
import android.webkit.WebResourceError
import android.webkit.WebResourceRequest
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material.icons.filled.AddCircle
import androidx.compose.material.icons.filled.Cast
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Subscriptions
import androidx.compose.material.icons.filled.ToggleOff
import androidx.compose.material.icons.filled.ToggleOn
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import pr.youtube.R
import pr.youtube.Utils.AppTools
import java.io.File

private val DarkBg = Color(0xFF0F0F0F)
private val IconGrey = Color(0xFFAAAAAA)
private val BadgeRed = Color(0xFFCC0000)

private const val MOBILE_UA =
    "Mozilla/5.0 (Linux; Android 13; Pixel 7) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/120.0.0.0 Mobile Safari/537.36"

private const val DARK_JS = """
(function() {
  try {
    document.documentElement.setAttribute('dark', '');
    document.documentElement.style.backgroundColor = '#0F0F0F';
    if (document.body) document.body.style.backgroundColor = '#0F0F0F';
    var s = document.createElement('style');
    s.innerHTML = 'html, body, ytm-app, #app { background: #0F0F0F !important; }';
    document.head.appendChild(s);
  } catch (e) {}
})();
"""

private const val ADS_JS = """
(function() {
  if (window.__ytAdsObserver) { return; }
  function clean() {
    var sels = [
      'ytm-promoted-sparkles-web-renderer',
      'ytm-promoted-video-renderer',
      'ytm-companion-ad-renderer',
      'ytm-display-ad-renderer',
      'ytm-in-feed-ad-layout-renderer',
      'ytd-ad-slot-renderer',
      'ad-slot-renderer',
      '.ytp-ad-module',
      '.ytp-ad-overlay-container',
      '.ytp-ad-player-overlay'
    ];
    sels.forEach(function(sel) {
      document.querySelectorAll(sel).forEach(function(el) { el.remove(); });
    });
  }
  clean();
  window.__ytAdsObserver = new MutationObserver(function() { clean(); });
  window.__ytAdsObserver.observe(document.body, { childList: true, subtree: true });
})();
"""

@SuppressLint("SetJavaScriptEnabled")
@Composable
fun WebView(onWebView: (webView: WebView) -> Unit) {
    val context = LocalContext.current

    val tabs = remember {
        listOf(
            Triple("Home", Icons.Filled.Home, "https://m.youtube.com/"),
            Triple("Shorts", Icons.Filled.PlayArrow, "https://m.youtube.com/shorts"),
            Triple("", Icons.Filled.AddCircle, "https://m.youtube.com/upload"),
            Triple("Subscriptions", Icons.Filled.Subscriptions, "https://m.youtube.com/feed/subscriptions"),
            Triple("You", Icons.Filled.AccountCircle, "https://m.youtube.com/feed/you"),
        )
    }

    val urlToRender = remember { AppTools.getAppData().webView }
    var hasError by remember { mutableStateOf(urlToRender.isBlank()) }
    var webViewInstance by remember { mutableStateOf<WebView?>(null) }
    var adsBlocked by remember { mutableStateOf(true) }
    var selectedTab by remember { mutableStateOf(0) }
    var searchOpen by remember { mutableStateOf(false) }
    var query by remember { mutableStateOf("") }

    fun injectAll(view: WebView?) {
        val wv = view ?: return
        try {
            wv.evaluateJavascript(DARK_JS.trimIndent(), null)
            if (adsBlocked) wv.evaluateJavascript(ADS_JS.trimIndent(), null)
        } catch (e: Exception) {
        }
    }

    Column(modifier = Modifier.fillMaxSize().background(DarkBg)) {
        if (searchOpen) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(56.dp)
                    .background(DarkBg)
                    .padding(horizontal = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                BasicTextField(
                    value = query,
                    onValueChange = { query = it },
                    singleLine = true,
                    textStyle = TextStyle(color = Color.White, fontSize = 16.sp),
                    cursorBrush = SolidColor(Color.White),
                    modifier = Modifier
                        .weight(1f)
                        .background(Color(0xFF272727), RoundedCornerShape(8.dp))
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    decorationBox = { inner ->
                        Box {
                            if (query.isEmpty()) {
                                Text("Search YouTube", color = IconGrey, fontSize = 16.sp)
                            }
                            inner()
                        }
                    }
                )
                IconButton(onClick = {
                    if (query.isNotBlank()) {
                        webViewInstance?.loadUrl(
                            "https://m.youtube.com/results?search_query=" + Uri.encode(query)
                        )
                        searchOpen = false
                    }
                }) {
                    Icon(Icons.Filled.Search, "Search", tint = Color.White, modifier = Modifier.size(24.dp))
                }
                IconButton(onClick = { searchOpen = false }) {
                    Icon(Icons.Filled.Close, "Close", tint = Color.White, modifier = Modifier.size(24.dp))
                }
            }
        } else {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(56.dp)
                    .background(DarkBg)
                    .padding(horizontal = 12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Image(
                    painter = painterResource(id = R.drawable.icon),
                    contentDescription = "YouTube",
                    modifier = Modifier.size(28.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = "YouTube",
                    color = Color.White,
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = (-0.5).sp
                )
                Spacer(modifier = Modifier.weight(1f))
                IconButton(onClick = {
                    webViewInstance?.loadUrl("https://m.youtube.com/")
                }) {
                    Icon(Icons.Filled.Cast, "Cast", tint = Color.White, modifier = Modifier.size(24.dp))
                }
                IconButton(onClick = {
                    webViewInstance?.loadUrl("https://m.youtube.com/feed/notifications")
                }) {
                    Box {
                        Icon(
                            Icons.Filled.Notifications,
                            "Notifications",
                            tint = Color.White,
                            modifier = Modifier.size(24.dp)
                        )
                        Box(
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .offset(x = 3.dp, y = (-3).dp)
                                .size(14.dp)
                                .background(BadgeRed, CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Text("1", color = Color.White, fontSize = 9.sp)
                        }
                    }
                }
                IconButton(onClick = { searchOpen = true }) {
                    Icon(Icons.Filled.Search, "Search", tint = Color.White, modifier = Modifier.size(24.dp))
                }
            }
        }

        Box(modifier = Modifier.fillMaxWidth().weight(1f)) {
            AndroidView(
                factory = { ctx ->
                    WebView(ctx).apply {
                        webViewInstance = this
                        onWebView(this)
                        layoutParams = ViewGroup.LayoutParams(
                            ViewGroup.LayoutParams.MATCH_PARENT,
                            ViewGroup.LayoutParams.MATCH_PARENT
                        )
                        setBackgroundColor(AndroidColor.parseColor("#0F0F0F"))
                        settings.javaScriptEnabled = true
                        settings.domStorageEnabled = true
                        settings.databaseEnabled = true
                        settings.cacheMode = WebSettings.LOAD_DEFAULT
                        settings.userAgentString = MOBILE_UA
                        settings.useWideViewPort = false
                        settings.loadWithOverviewMode = false
                        settings.setSupportZoom(false)
                        settings.builtInZoomControls = false
                        settings.displayZoomControls = false
                        try {
                            val cacheDir = File(ctx.cacheDir, "webview-cache")
                            if (!cacheDir.exists()) cacheDir.mkdirs()
                            @Suppress("DEPRECATION")
                            settings.setAppCachePath(cacheDir.absolutePath)
                            @Suppress("DEPRECATION")
                            settings.setAppCacheEnabled(true)
                        } catch (e: Exception) {
                            settings.cacheMode = WebSettings.LOAD_NO_CACHE
                        }
                        webViewClient = object : WebViewClient() {
                            override fun onPageFinished(view: WebView, url: String?) {
                                super.onPageFinished(view, url)
                                injectAll(view)
                            }

                            override fun onReceivedError(
                                view: WebView,
                                request: WebResourceRequest,
                                error: WebResourceError
                            ) {
                                if (request.isForMainFrame) hasError = true
                            }

                            @Deprecated("Only used on API 21/22")
                            override fun onReceivedError(
                                view: WebView,
                                errorCode: Int,
                                description: String?,
                                failingUrl: String?
                            ) {
                                hasError = true
                            }
                        }
                        if (urlToRender.isNotBlank()) {
                            try {
                                loadUrl(urlToRender)
                            } catch (e: Exception) {
                                hasError = true
                            }
                        }
                        setDownloadListener(AppTools.WebViewDownloadListener(ctx))
                    }
                },
                update = { }
            )

            // Small ads block toggle, kept out of the way.
            Box(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(12.dp)
                    .size(36.dp)
                    .background(Color(0xCC272727), CircleShape)
                    .clickable {
                        adsBlocked = !adsBlocked
                        if (adsBlocked) injectAll(webViewInstance)
                    },
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = if (adsBlocked) Icons.Filled.ToggleOn else Icons.Filled.ToggleOff,
                    contentDescription = "Ads block",
                    tint = if (adsBlocked) Color(0xFF3DDC84) else IconGrey,
                    modifier = Modifier.size(22.dp)
                )
            }

            if (hasError) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(DarkBg)
                        .padding(16.dp),
                    verticalArrangement = Arrangement.Center,
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = if (urlToRender.isBlank())
                            "No website is configured."
                        else
                            "The website could not be loaded.",
                        color = Color.White
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Button(onClick = {
                        hasError = false
                        if (urlToRender.isNotBlank()) {
                            webViewInstance?.loadUrl(urlToRender)
                        }
                    }) {
                        Text("Retry")
                    }
                }
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(56.dp)
                .background(DarkBg),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically
        ) {
            tabs.forEachIndexed { index, tab ->
                val label: String = tab.first
                val icon: ImageVector = tab.second
                val url: String = tab.third
                val active = selectedTab == index
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .clickable {
                            selectedTab = index
                            webViewInstance?.loadUrl(url)
                        },
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = label,
                        tint = if (active) Color.White else IconGrey,
                        modifier = Modifier.size(24.dp)
                    )
                    if (label.isNotEmpty()) {
                        Text(
                            text = label,
                            color = if (active) Color.White else IconGrey,
                            fontSize = 10.sp
                        )
                    }
                }
            }
        }
    }

    LaunchedEffect(Unit) {
        if (!AppTools.isNotificationServiceRunning(context)) {
            context.startActivity(Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS))
        }
    }
}
