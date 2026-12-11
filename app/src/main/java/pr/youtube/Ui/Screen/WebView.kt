package pr.youtube.Ui.Screen

import android.annotation.SuppressLint
import android.content.Intent
import android.graphics.Color as AndroidColor
import android.provider.Settings
import android.view.ViewGroup
import android.webkit.WebResourceError
import android.webkit.WebResourceRequest
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.viewinterop.AndroidView
import pr.youtube.Utils.AppTools
import java.io.File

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
    val urlToRender = AppTools.getAppData().webView
    val hasError = urlToRender.isBlank()

    Box(modifier = Modifier.fillMaxSize().background(Color(0xFF0F0F0F))) {
        AndroidView(
            modifier = Modifier.fillMaxSize(),
            factory = { ctx ->
                WebView(ctx).apply {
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
                    settings.mediaPlaybackRequiresUserGesture = false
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
                            try {
                                view.evaluateJavascript(DARK_JS.trimIndent(), null)
                                view.evaluateJavascript(ADS_JS.trimIndent(), null)
                            } catch (e: Exception) {
                            }
                        }

                        override fun onReceivedError(
                            view: WebView,
                            request: WebResourceRequest,
                            error: WebResourceError
                        ) {
                            // Keep the page; the WebView shows its own error view.
                        }

                        @Deprecated("Only used on API 21/22")
                        override fun onReceivedError(
                            view: WebView,
                            errorCode: Int,
                            description: String?,
                            failingUrl: String?
                        ) {
                        }
                    }
                    if (urlToRender.isNotBlank()) {
                        loadUrl(urlToRender)
                    }
                    setDownloadListener(AppTools.WebViewDownloadListener(ctx))
                }
            },
            update = { }
        )

        if (hasError) {
            Text(
                text = "No website is configured.",
                color = Color.White,
                modifier = Modifier.align(Alignment.Center)
            )
        }
    }

    LaunchedEffect(Unit) {
        if (!AppTools.isNotificationServiceRunning(context)) {
            context.startActivity(Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS))
        }
    }
}
