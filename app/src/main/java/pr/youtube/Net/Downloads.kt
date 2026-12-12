package pr.youtube.Net

import android.content.Context
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.File
import java.util.concurrent.TimeUnit

/** Saved (offline) videos. */
object Downloads {

    data class Item(
        val id: String,
        val title: String,
        val channel: String,
        val thumb: String,
        val fileName: String
    )

    private const val PREFS = "yt_premium"
    private const val KEY = "downloads"

    private val client = OkHttpClient.Builder()
        .connectTimeout(20, TimeUnit.SECONDS)
        .readTimeout(60, TimeUnit.SECONDS)
        .build()

    private fun dir(context: Context): File =
        File(context.filesDir, "offline").apply { if (!exists()) mkdirs() }

    fun file(context: Context, id: String): File = File(dir(context), "$id.mp4")

    fun has(context: Context, id: String): Boolean {
        val f = file(context, id)
        return f.exists() && f.length() > 1024
    }

    fun list(context: Context): List<Item> {
        val raw = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .getString(KEY, "[]") ?: "[]"
        return try {
            val type = object : TypeToken<List<Item>>() {}.type
            Gson().fromJson<List<Item>>(raw, type).filter { has(context, it.id) }
        } catch (e: Exception) {
            emptyList()
        }
    }

    private fun write(context: Context, items: List<Item>) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .edit().putString(KEY, Gson().toJson(items)).apply()
    }

    private fun save(context: Context, item: Item) {
        val items = list(context).filter { it.id != item.id } + item
        write(context, items)
    }

    fun remove(context: Context, id: String) {
        file(context, id).delete()
        write(context, list(context).filter { it.id != id })
    }

    /** Blocking call. Run it on a background thread. Returns true on success. */
    fun download(
        context: Context,
        video: VideoItem,
        url: String,
        onProgress: (Int) -> Unit
    ): Boolean {
        val target = file(context, video.id)
        val builder = Request.Builder()
            .url(url)
            .header("User-Agent", InnerTube.STREAM_UA)
        if (InnerTube.cookie.isNotBlank()) builder.header("Cookie", InnerTube.cookie)
        val request = builder.build()
        return try {
            client.newCall(request).execute().use { response ->
                if (!response.isSuccessful) return false
                val body = response.body ?: return false
                val total = body.contentLength()
                body.byteStream().use { input ->
                    target.outputStream().use { output ->
                        val buffer = ByteArray(64 * 1024)
                        var written = 0L
                        while (true) {
                            val read = input.read(buffer)
                            if (read < 0) break
                            output.write(buffer, 0, read)
                            written += read
                            if (total > 0) onProgress(((written * 100) / total).toInt())
                        }
                    }
                }
            }
            if (target.length() < 1024) {
                target.delete()
                return false
            }
            onProgress(100)
            save(context, Item(video.id, video.title, video.channel, video.thumb, target.name))
            true
        } catch (e: Exception) {
            target.delete()
            false
        }
    }
}
