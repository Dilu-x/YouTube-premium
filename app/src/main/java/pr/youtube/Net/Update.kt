package pr.youtube.Net

import com.google.gson.JsonObject
import com.google.gson.JsonParser
import okhttp3.OkHttpClient
import okhttp3.Request
import java.util.concurrent.TimeUnit

/** Reads the latest release of our own GitHub repository. */
object Update {

    private const val REPO = "Dilu-x/YouTube-premium"

    data class Info(val version: String, val url: String, val notes: String)

    private val client = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(20, TimeUnit.SECONDS)
        .build()

    fun check(): Info? {
        val request = Request.Builder()
            .url("https://api.github.com/repos/$REPO/releases/latest")
            .header("Accept", "application/vnd.github+json")
            .build()
        return try {
            client.newCall(request).execute().use { response ->
                if (!response.isSuccessful) return null
                val text = response.body?.string() ?: return null
                val root = JsonParser.parseString(text) as? JsonObject ?: return null
                val tag = root.get("tag_name")?.asString ?: return null
                val page = root.get("html_url")?.asString ?: ""
                var apk = ""
                val assets = root.getAsJsonArray("assets")
                if (assets != null) {
                    for (i in 0 until assets.size()) {
                        val url = assets.get(i).asJsonObject
                            .get("browser_download_url")?.asString ?: continue
                        if (url.endsWith(".apk")) {
                            apk = url
                            break
                        }
                    }
                }
                Info(tag, apk.ifBlank { page }, root.get("body")?.asString.orEmpty())
            }
        } catch (e: Exception) {
            null
        }
    }

    fun isNewer(latest: String, current: String): Boolean {
        val a = latest.trim().removePrefix("v").split(".", "-").mapNotNull { it.toIntOrNull() }
        val b = current.trim().removePrefix("v").split(".", "-").mapNotNull { it.toIntOrNull() }
        for (i in 0 until maxOf(a.size, b.size)) {
            val x = a.getOrElse(i) { 0 }
            val y = b.getOrElse(i) { 0 }
            if (x != y) return x > y
        }
        return false
    }
}
