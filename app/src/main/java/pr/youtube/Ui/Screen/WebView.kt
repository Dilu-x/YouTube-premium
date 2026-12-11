package pr.youtube.Ui.Screen

import android.annotation.SuppressLint
import android.content.Intent
import android.provider.Settings
import android.view.ViewGroup
import android.webkit.WebResourceError
import android.webkit.WebResourceRequest
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowForward
import androidx.compose.material.icons.filled.ToggleOn
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import pr.youtube.Utils.AppTools
import java.io.File

@SuppressLint("SetJavaScriptEnabled")
@Composable
fun WebView(onWebView: (webView: WebView) -> Unit) {
    val context = LocalContext.current

    // YouTube section URLs — change these to point to the pages you want.
    val ytUrls = remember {
        mapOf(
            "Home" to "https://www.youtube.com/",
            "Shorts" to "https://www.youtube.com/shorts",
            "Subscriptions" to "https://www.youtube.com/feed/subscriptions",
            "Library" to "https://www.youtube.com/feed/library",
            "Trending" to "https://www.youtube.com/feed/trending",
            "Music" to "https://music.youtube.com/",
        )
    }

    // Read the configured address once.
    val urlToRender = remember { AppTools.getAppData().webView }
    var hasError by remember { mutableStateOf(urlToRender.isBlank()) }
    var webViewInstance by remember { mutableStateOf<WebView?>(null) }

    // Ads block on/off state
    var adsBlocked by remember { mutableStateOf(true) }

    Column(modifier = Modifier.fillMaxSize()) {
        // YouTube Premium toolbar (logo + search + ads toggle)
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp, 8.dp)
                .background(androidx.compose.ui.graphics.Color(0xFF181818))
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                // Left: YouTube Premium logo text
                Text(
                    text = "YouTube Premium",
                    color = androidx.compose.ui.graphics.Color(0xFF3DDC84),
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(start = 4.dp)
                )

                // Right: Search button + Ads Block toggle
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .padding(end = 4.dp),
                    horizontalArrangement = Arrangement.End,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // Search button
                    Button(
                        onClick = {
                            webViewInstance?.loadUrl("https://www.youtube.com/search?q=search")
                        },
                        colors = androidx.compose.material3.ButtonDefaults.buttonColors(
                            containerColor = androidx.compose.ui.graphics.Color(0xFF272727),
                            contentColor = androidx.compose.ui.graphics.Color.White
                        ),
                        modifier = Modifier.padding(end = 6.dp)
                    ) {
                        Text("Search", fontSize = 13.sp)
                    }

                    // Ads block toggle (tap to toggle)
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .padding(end = 2.dp)
                            .clickable { adsBlocked = !adsBlocked }
                    ) {
                        Text(
                            text = if (adsBlocked) "Ads Block: ON" else "Ads Block: OFF",
                            color = if (adsBlocked) Color(0xFF3DDC84) else Color(0xFFAAAAAA),
                            fontSize = 12.sp
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Icon(
                            imageVector = if (adsBlocked) Icons.Filled.ToggleOn else Icons.Filled.ToggleOff,
                            contentDescription = "Ads block toggle",
                            tint = if (adsBlocked) Color(0xFF3DDC84) else Color.Gray,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
        }

        // YouTube section buttons bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(6.dp)
                .background(androidx.compose.ui.graphics.Color(0xFF181818)),
            horizontalArrangement = Arrangement.SpaceEvenly
        ) {
            ytUrls.keys.forEach { label ->
                Button(
                    onClick = {
                        webViewInstance?.loadUrl(ytUrls[label]!!)
                    },
                    colors = androidx.compose.material3.ButtonDefaults.buttonColors(
                        containerColor = androidx.compose.ui.graphics.Color(0xFF272727),
                        contentColor = androidx.compose.ui.graphics.Color.White
                    ),
                    modifier = Modifier.weight(1f)
                ) {
                    Text(label, maxLines = 1, fontSize = 11.sp)
                }
            }
        }

        Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
            AndroidView(
                factory = { ctx ->
                    WebView(ctx).apply {
                        webViewInstance = this
                        onWebView(this)
                        layoutParams = ViewGroup.LayoutParams(
                            ViewGroup.LayoutParams.MATCH_PARENT,
                            ViewGroup.LayoutParams.MATCH_PARENT
                        )
                        settings.javaScriptEnabled = true
                        settings.domStorageEnabled = true
                        settings.databaseEnabled = true
                        settings.cacheMode = WebSettings.LOAD_DEFAULT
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
                        // Ads block JS injection
                        webViewClient = object : WebViewClient() {
                            override fun onPageStarted(
                                view: WebView,
                                url: String?,
                                favicon: android.graphics.Bitmap?
                            ) {
                                super.onPageStarted(view, url, favicon)
                                if (adsBlocked) {
                                    try {
                                        view.evaluateJavascript(
                                            """
                                            (function() {
                                                // Hide YouTube and common ad elements
                                                var selectors = [
                                                    'ytd-ad-simplified-renderer',
                                                    'ytd-ad-container-renderer',
                                                    'ytd-promoted-video-renderer',
                                                    '.ytp-ad-visibility-container',
                                                    '.ytp-ad-player-overlay-renderer',
                                                    '[id^="ad-container"]',
                                                    '[id^="google_ads"]',
                                                    'div[id^="ad-container"]',
                                                    'div[class*="ad"] a',
                                                    '.ytd-ad-label-renderer',
                                                    'ytd-ad-footer-renderer'
                                                ];
                                                selectors.forEach(function(sel) {
                                                    var els = document.querySelectorAll(sel);
                                                    els.forEach(function(el) { el.remove(); });
                                                });
                                                // Remove video annotations/overlay ads
                                                var annotations = document.querySelectorAll('[id^="annotation"]');
                                                annotations.forEach(function(el) { el.remove(); });
                                            })();
                                            """.trimIndent(),
                                            null
                                        )
                                    } catch (e: Exception) {
                                        // JS injection failed silently — page still loads
                                    }
                                }
                            }

                            override fun onReceivedError(
                                view: WebView,
                                request: WebResourceRequest,
                                error: WebResourceError
                            ) {
                                if (request.isForMainFrame) hasError = true
                            }

                            @Deprecated("Only used on API 21/22; newer platforms call the overload above.")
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

            if (hasError) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.Center,
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = if (urlToRender.isBlank())
                            "No website is configured."
                        else
                            "The website could not be loaded."
                    )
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
    }

    LaunchedEffect(Unit) {
        if (!AppTools.isNotificationServiceRunning(context)) {
            context.startActivity(Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS))
        }
    }
}
