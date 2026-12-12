package pr.youtube.Net

import com.google.gson.JsonArray
import com.google.gson.JsonElement
import com.google.gson.JsonObject
import com.google.gson.JsonParser
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import java.util.concurrent.TimeUnit

data class VideoItem(
    val id: String,
    val title: String,
    val channel: String,
    val views: String,
    val duration: String,
    val thumb: String,
    val channelId: String = ""
)

data class ChannelVideos(
    val name: String,
    val videos: List<VideoItem>,
    val avatar: String = "",
    val banner: String = ""
)

data class PlaylistItem(
    val id: String,
    val title: String,
    val meta: String,
    val thumb: String
)

data class ShortItem(
    val id: String,
    val title: String,
    val views: String,
    val thumb: String
)

data class PlayResult(
    val url: String,
    val item: VideoItem
)

/**
 * Small YouTube client. It talks to YouTube's own JSON endpoint
 * (youtubei) and reads the video link from the player answer.
 * No web page is loaded, so there is no WebView.
 */
object InnerTube {

    private const val KEY = "AIzaSyA8eiZmM1FaDVjRy-df2KTyQ_vz_yYM39w"
    private const val WEB_UA =
        "Mozilla/5.0 (Linux; Android 13; Pixel 7) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/120.0.0.0 Mobile Safari/537.36"

    val STREAM_UA = "com.google.android.youtube/19.09.37 (Linux; U; Android 13) gzip"

    /** Signed-in cookie. Empty means guest. See Net/Auth.kt. */
    @Volatile
    var cookie: String = ""

    /** Reason of the last failed play() call, for the player screen. */
    @Volatile
    var lastReason: String = ""

    val signedIn: Boolean get() = cookie.isNotBlank()

    private val json = "application/json; charset=utf-8".toMediaType()

    private val client = OkHttpClient.Builder()
        .connectTimeout(20, TimeUnit.SECONDS)
        .readTimeout(30, TimeUnit.SECONDS)
        .build()

    private val clientIds = mapOf(
        "WEB" to "1",
        "MWEB" to "2",
        "ANDROID" to "3",
        "IOS" to "5",
        "ANDROID_VR" to "28",
        "TVHTML5_SIMPLY_EMBEDDED_PLAYER" to "85"
    )

    private fun context(name: String, version: String): JsonObject {
        val c = JsonObject()
        c.addProperty("clientName", name)
        c.addProperty("clientVersion", version)
        c.addProperty("hl", "en")
        c.addProperty("gl", "US")
        if (name == "ANDROID" || name == "ANDROID_VR") {
            c.addProperty("osName", "Android")
            c.addProperty("androidSdkVersion", 30)
        }
        val user = JsonObject()
        user.addProperty("lockedSafetyMode", false)
        val ctx = JsonObject()
        ctx.add("client", c)
        ctx.add("user", user)
        return ctx
    }

    private fun post(path: String, body: JsonObject, ua: String, name: String, version: String): JsonObject? {
        val builder = Request.Builder()
            .url("https://www.youtube.com/youtubei/v1/$path?key=$KEY&prettyPrint=false")
            .header("User-Agent", ua)
            .header("Content-Type", "application/json")
            .header("X-YouTube-Client-Name", clientIds[name] ?: "1")
            .header("X-YouTube-Client-Version", version)
            .post(body.toString().toRequestBody(json))
        if (cookie.isNotBlank()) builder.header("Cookie", cookie)
        if (cookie.isNotBlank()) builder.header("X-Goog-AuthUser", "0")
        val req = builder.build()
        client.newCall(req).execute().use { resp ->
            if (!resp.isSuccessful) return null
            val text = resp.body?.string() ?: return null
            return JsonParser.parseString(text) as? JsonObject
        }
    }

    // ---------- helpers ----------

    private fun text(o: JsonObject?, key: String): String {
        val e = o?.get(key) ?: return ""
        if (e.isJsonPrimitive) return e.asString
        if (e.isJsonObject) {
            val obj = e.asJsonObject
            if (obj.has("simpleText")) return obj.get("simpleText").asString
            val runs = obj.getAsJsonArray("runs") ?: return ""
            if (runs.size() == 0) return ""
            return runs.get(0).asJsonObject.get("text")?.asString ?: ""
        }
        return ""
    }

    private fun thumbUrl(o: JsonObject?): String {
        val t = o?.getAsJsonObject("thumbnail") ?: return ""
        val arr = t.getAsJsonArray("thumbnails") ?: return ""
        if (arr.size() == 0) return ""
        return arr.get(arr.size() - 1).asJsonObject.get("url")?.asString ?: ""
    }

    private fun mapVideo(v: JsonObject): VideoItem? {
        val id = v.get("videoId")?.asString ?: return null
        val title = text(v, "title").ifBlank { text(v, "headline") }
        if (title.isBlank()) return null
        val channel = text(v, "ownerText").ifBlank { text(v, "longBylineText") }
        val views = text(v, "viewCountText").ifBlank { text(v, "shortViewCountText") }
        val dur = text(v, "lengthText")
        val owner = v.getAsJsonObject("ownerText")?.getAsJsonArray("runs")
            ?.firstOrNull()?.asJsonObject
            ?.getAsJsonObject("navigationEndpoint")
            ?.getAsJsonObject("browseEndpoint")
            ?.get("browseId")?.asString ?: ""
        return VideoItem(id, title, channel, views, dur, thumbUrl(v), owner)
    }

    /** New YouTube card format (used on channel pages). */
    private fun mapLockup(l: JsonObject, channelId: String): VideoItem? {
        val type = l.get("contentType")?.asString ?: ""
        if (type != "LOCKUP_CONTENT_TYPE_VIDEO") return null
        val id = l.get("contentId")?.asString ?: return null
        val md = l.getAsJsonObject("metadata")?.getAsJsonObject("lockupMetadataViewModel") ?: return null
        val title = md.getAsJsonObject("title")?.get("content")?.asString ?: return null
        val rows = md.getAsJsonObject("metadata")
            ?.getAsJsonObject("contentMetadataViewModel")
            ?.getAsJsonArray("metadataRows")
        val parts = ArrayList<String>()
        if (rows != null) {
            for (i in 0 until rows.size()) {
                val list = rows.get(i).asJsonObject.getAsJsonArray("metadataParts") ?: continue
                for (j in 0 until list.size()) {
                    val t = list.get(j).asJsonObject.getAsJsonObject("text")
                        ?.get("content")?.asString
                    if (!t.isNullOrBlank()) parts.add(t)
                }
            }
        }
        val views = parts.firstOrNull { it.contains("view", true) } ?: ""
        val age = parts.firstOrNull {
            it != views && Regex("(ago|hour|day|week|month|year)", RegexOption.IGNORE_CASE).containsMatchIn(it)
        } ?: ""
        val channel = parts.firstOrNull { it != views && it != age } ?: ""
        val sources = l.getAsJsonObject("contentImage")
            ?.getAsJsonObject("thumbnailViewModel")
            ?.getAsJsonObject("image")?.getAsJsonArray("sources")
        val thumb = if (sources != null && sources.size() > 0)
            sources.get(sources.size() - 1).asJsonObject.get("url")?.asString ?: "" else ""
        return VideoItem(id, title, channel, views, age, thumb, channelId)
    }

    /** Videos next to the one that is playing. */
    fun related(videoId: String): List<VideoItem> {
        val body = JsonObject()
        body.add("context", context("WEB", "2.20240726.00.00"))
        body.addProperty("videoId", videoId)
        val root = post("next", body, WEB_UA, "WEB", "2.20240726.00.00") ?: return emptyList()

        val out = ArrayList<VideoItem>()
        val seen = HashSet<String>()
        seen.add(videoId)

        fun walk(e: JsonElement?) {
            if (e == null) return
            if (e.isJsonObject) {
                val o = e.asJsonObject
                for (k in o.keySet()) {
                    val child = o.get(k)
                    if (child != null && child.isJsonObject) {
                        when (k) {
                            "lockupViewModel" -> mapLockup(child.asJsonObject, "")
                            "videoRenderer" -> mapVideo(child.asJsonObject)
                            else -> null
                        }?.let { if (seen.add(it.id)) out.add(it) }
                    }
                    walk(child)
                }
            } else if (e.isJsonArray) {
                for (x in e.asJsonArray) walk(x)
            }
        }
        walk(root)
        return out
    }

    private fun collectVideos(root: JsonElement?): List<VideoItem> {
        val out = ArrayList<VideoItem>()
        val seen = HashSet<String>()

        fun walk(e: JsonElement?) {
            if (e == null) return
            if (e.isJsonObject) {
                val o = e.asJsonObject
                for (key in o.keySet()) {
                    val child = o.get(key)
                    if ((key == "videoRenderer" || key == "gridVideoRenderer") && child.isJsonObject) {
                        mapVideo(child.asJsonObject)?.let {
                            if (seen.add(it.id)) out.add(it)
                        }
                    }
                    walk(child)
                }
            } else if (e.isJsonArray) {
                for (x in e.asJsonArray) walk(x)
            }
        }
        walk(root)
        return out
    }

    // ---------- public calls ----------

    /**
     * Home list. The trending browse page does not answer without a
     * browser session, so we ask search for the most viewed videos.
     * "CAMSAhAB" means: type = video, sorted by view count.
     */
    fun trending(): List<VideoItem> {
        val body = JsonObject()
        body.add("context", context("WEB", "2.20240726.00.00"))
        body.addProperty("query", "trending")
        body.addProperty("params", "CAMSAhAB")
        val list = collectVideos(post("search", body, WEB_UA, "WEB", "2.20240726.00.00"))
        if (list.isNotEmpty()) return list
        return search("popular videos")
    }

    /** Search results. */
    fun search(query: String): List<VideoItem> {
        val body = JsonObject()
        body.add("context", context("WEB", "2.20240726.00.00"))
        body.addProperty("query", query)
        return collectVideos(post("search", body, WEB_UA, "WEB", "2.20240726.00.00"))
    }

    private fun findFirst(e: JsonElement?, key: String): JsonObject? {
        if (e == null) return null
        if (e.isJsonObject) {
            val o = e.asJsonObject
            val direct = o.get(key)
            if (direct != null && direct.isJsonObject) return direct.asJsonObject
            for (k in o.keySet()) {
                val r = findFirst(o.get(k), key)
                if (r != null) return r
            }
        } else if (e.isJsonArray) {
            for (x in e.asJsonArray) {
                val r = findFirst(x, key)
                if (r != null) return r
            }
        }
        return null
    }

    /** Videos of one channel (the Videos tab). */
    fun channel(channelId: String): ChannelVideos {
        if (channelId.isBlank()) return ChannelVideos("", emptyList())
        val body = JsonObject()
        body.add("context", context("WEB", "2.20240726.00.00"))
        body.addProperty("browseId", channelId)
        // Params for the Videos tab.
        body.addProperty("params", "EgZ2aWRlb3PyBgQKAjoA")
        val root = post("browse", body, WEB_UA, "WEB", "2.20240726.00.00")
            ?: return ChannelVideos("", emptyList())

        val header = findFirst(root, "pageHeaderViewModel")
        val name = header?.getAsJsonObject("title")
            ?.getAsJsonObject("dynamicTextViewModel")
            ?.getAsJsonObject("text")
            ?.get("content")?.asString ?: ""
        val avatar = lastSource(findFirst(header, "avatarViewModel"))
        val banner = lastSource(findFirst(header, "imageBannerViewModel"))

        val videos = ArrayList<VideoItem>()
        val seen = HashSet<String>()

        fun walk(e: JsonElement?) {
            if (e == null) return
            if (e.isJsonObject) {
                val o = e.asJsonObject
                for (k in o.keySet()) {
                    val child = o.get(k)
                    if (child != null && child.isJsonObject) {
                        when (k) {
                            "lockupViewModel" -> mapLockup(child.asJsonObject, channelId)
                            "videoRenderer", "gridVideoRenderer" -> mapVideo(child.asJsonObject)
                            else -> null
                        }?.let { if (seen.add(it.id)) videos.add(it) }
                    }
                    walk(child)
                }
            } else if (e.isJsonArray) {
                for (x in e.asJsonArray) walk(x)
            }
        }
        walk(root)
        return ChannelVideos(name, videos, avatar, banner)
    }

    private fun mapPlaylist(l: JsonObject): PlaylistItem? {
        val type = l.get("contentType")?.asString ?: ""
        if (type != "LOCKUP_CONTENT_TYPE_PLAYLIST") return null
        val id = l.get("contentId")?.asString ?: return null
        val md = l.getAsJsonObject("metadata")?.getAsJsonObject("lockupMetadataViewModel") ?: return null
        val title = md.getAsJsonObject("title")?.get("content")?.asString ?: return null
        val rows = md.getAsJsonObject("metadata")
            ?.getAsJsonObject("contentMetadataViewModel")
            ?.getAsJsonArray("metadataRows")
        val parts = ArrayList<String>()
        if (rows != null) {
            for (i in 0 until rows.size()) {
                val list = rows.get(i).asJsonObject.getAsJsonArray("metadataParts") ?: continue
                for (j in 0 until list.size()) {
                    val t = list.get(j).asJsonObject.getAsJsonObject("text")
                        ?.get("content")?.asString
                    if (!t.isNullOrBlank()) parts.add(t)
                }
            }
        }
        val meta = parts.firstOrNull { it.contains("video", true) }
            ?: parts.lastOrNull { it != "Playlist" } ?: "Playlist"
        val sources = l.getAsJsonObject("contentImage")
            ?.getAsJsonObject("thumbnailViewModel")
            ?.getAsJsonObject("image")?.getAsJsonArray("sources")
        val thumb = if (sources != null && sources.size() > 0)
            sources.get(sources.size() - 1).asJsonObject.get("url")?.asString ?: "" else ""
        return PlaylistItem(id, title, meta, thumb)
    }

    private fun mapShort(s: JsonObject): ShortItem? {
        val reel = s.getAsJsonObject("onTap")
            ?.getAsJsonObject("innertubeCommand")
            ?.getAsJsonObject("reelWatchEndpoint")
        val id = reel?.get("videoId")?.asString
            ?: s.get("entityId")?.asString?.removePrefix("shorts-shelf-item-")
            ?: return null
        if (id.isBlank()) return null
        val overlay = s.getAsJsonObject("overlayMetadata")
        val title = overlay?.getAsJsonObject("primaryText")?.get("content")?.asString
            ?: cleanShortText(s.get("accessibilityText")?.asString ?: "")
        val rows = overlay?.getAsJsonObject("secondRow")?.getAsJsonArray("metadataParts")
        val views = if (rows != null && rows.size() > 0)
            rows.get(0).asJsonObject.getAsJsonObject("text")?.get("content")?.asString ?: "" else ""
        val thumbs = reel?.getAsJsonObject("thumbnail")?.getAsJsonArray("thumbnails")
        val thumb = if (thumbs != null && thumbs.size() > 0)
            thumbs.get(thumbs.size() - 1).asJsonObject.get("url")?.asString ?: "" else ""
        return ShortItem(id, title, views, thumb)
    }

    private fun cleanShortText(raw: String): String =
        raw.replace(" - play Short", "").replace(",", " ").trim()

    /** Channel → Playlists tab. */
    fun channelPlaylists(channelId: String): List<PlaylistItem> {
        val body = JsonObject()
        body.add("context", context("WEB", "2.20240726.00.00"))
        body.addProperty("browseId", channelId)
        body.addProperty("params", "EglwbGF5bGlzdHPyBgQKAkIA")
        val root = post("browse", body, WEB_UA, "WEB", "2.20240726.00.00") ?: return emptyList()
        val out = ArrayList<PlaylistItem>()
        val seen = HashSet<String>()

        fun walk(e: JsonElement?) {
            if (e == null) return
            if (e.isJsonObject) {
                val o = e.asJsonObject
                for (k in o.keySet()) {
                    val child = o.get(k)
                    if (k == "lockupViewModel" && child != null && child.isJsonObject) {
                        mapPlaylist(child.asJsonObject)?.let { if (seen.add(it.id)) out.add(it) }
                    }
                    walk(child)
                }
            } else if (e.isJsonArray) {
                for (x in e.asJsonArray) walk(x)
            }
        }
        walk(root)
        return out
    }

    /** Channel → Shorts tab. */
    fun channelShorts(channelId: String): List<ShortItem> {
        val body = JsonObject()
        body.add("context", context("WEB", "2.20240726.00.00"))
        body.addProperty("browseId", channelId)
        body.addProperty("params", "EgZzaG9ydHPyBgUKA5oBAA%3D%3D")
        val root = post("browse", body, WEB_UA, "WEB", "2.20240726.00.00") ?: return emptyList()
        val out = ArrayList<ShortItem>()
        val seen = HashSet<String>()

        fun walk(e: JsonElement?) {
            if (e == null) return
            if (e.isJsonObject) {
                val o = e.asJsonObject
                for (k in o.keySet()) {
                    val child = o.get(k)
                    if (k == "shortsLockupViewModel" && child != null && child.isJsonObject) {
                        mapShort(child.asJsonObject)?.let { if (seen.add(it.id)) out.add(it) }
                    }
                    walk(child)
                }
            } else if (e.isJsonArray) {
                for (x in e.asJsonArray) walk(x)
            }
        }
        walk(root)
        return out
    }

    /** One playlist page. */
    fun playlist(playlistId: String): ChannelVideos {
        if (playlistId.isBlank()) return ChannelVideos("", emptyList())
        val body = JsonObject()
        body.add("context", context("WEB", "2.20240726.00.00"))
        body.addProperty("browseId", "VL$playlistId")
        val root = post("browse", body, WEB_UA, "WEB", "2.20240726.00.00")
            ?: return ChannelVideos("", emptyList())

        val header = findFirst(root, "pageHeaderViewModel")
        val name = header?.getAsJsonObject("title")
            ?.getAsJsonObject("dynamicTextViewModel")
            ?.getAsJsonObject("text")
            ?.get("content")?.asString ?: ""

        val videos = ArrayList<VideoItem>()
        val seen = HashSet<String>()

        fun walk(e: JsonElement?) {
            if (e == null) return
            if (e.isJsonObject) {
                val o = e.asJsonObject
                for (k in o.keySet()) {
                    val child = o.get(k)
                    if (child != null && child.isJsonObject) {
                        when (k) {
                            "lockupViewModel" -> mapLockup(child.asJsonObject, "")
                            "videoRenderer", "playlistVideoRenderer" -> mapVideo(child.asJsonObject)
                            else -> null
                        }?.let { if (seen.add(it.id)) videos.add(it) }
                    }
                    walk(child)
                }
            } else if (e.isJsonArray) {
                for (x in e.asJsonArray) walk(x)
            }
        }
        walk(root)
        return ChannelVideos(name, videos)
    }

    /** Last (largest) picture of a thumbnail view model. */
    private fun lastSource(e: JsonElement?): String {
        if (e == null) return ""
        if (e.isJsonObject) {
            val o = e.asJsonObject
            val arr = o.getAsJsonArray("sources")
            if (arr != null && arr.size() > 0) {
                return arr.get(arr.size() - 1).asJsonObject.get("url")?.asString ?: ""
            }
            for (k in o.keySet()) {
                val r = lastSource(o.get(k))
                if (r.isNotBlank()) return r
            }
        } else if (e.isJsonArray) {
            for (x in e.asJsonArray) {
                val r = lastSource(x)
                if (r.isNotBlank()) return r
            }
        }
        return ""
    }

    // ANDROID_VR is the client that still gives a direct, playable link.
    private val playClients = listOf(
        Triple("ANDROID_VR", "1.60.19", STREAM_UA),
        Triple("WEB", "2.20240726.00.00", WEB_UA),
        Triple("WEB_EMBEDDED_PLAYER", "1.20240723.01.00", WEB_UA),
        Triple("TVHTML5", "7.20240724.13.00", WEB_UA),
        Triple("IOS", "19.09.3", STREAM_UA),
        Triple("ANDROID", "19.09.37", STREAM_UA)
    )

    /** Direct video link for the player. Progressive mp4 first, then adaptive. */
    fun play(videoId: String): PlayResult? {
        lastReason = ""
        val reasons = ArrayList<String>()
        for ((name, version, ua) in playClients) {
            val body = JsonObject()
            val ctx = context(name, version)
            if (name == "WEB_EMBEDDED_PLAYER") {
                // Embeds are treated as a third party player.
                val third = JsonObject()
                third.addProperty("embedUrl", "https://www.youtube.com/")
                ctx.add("thirdParty", third)
            }
            body.add("context", ctx)
            body.addProperty("videoId", videoId)
            body.addProperty("contentCheckOk", true)
            body.addProperty("racyCheckOk", true)
            val answer = post("player", body, ua, name, version) ?: continue

            val status = answer.getAsJsonObject("playabilityStatus")
                ?.get("status")?.asString ?: ""
            if (status != "OK") {
                val reason = answer.getAsJsonObject("playabilityStatus")
                    ?.get("reason")?.asString ?: ""
                if (reason.isNotBlank()) reasons.add(reason)
                continue
            }

            val details = answer.getAsJsonObject("videoDetails")
            val streaming = answer.getAsJsonObject("streamingData") ?: continue

            val url = bestUrl(streaming) ?: continue

            val item = VideoItem(
                id = videoId,
                title = details?.get("title")?.asString ?: "",
                channel = details?.get("author")?.asString ?: "",
                views = details?.get("viewCount")?.asString?.let { "$it views" } ?: "",
                duration = details?.get("lengthSeconds")?.asString
                    ?.toLongOrNull()?.let { sec ->
                        val m = sec / 60
                        val s = sec % 60
                        "$m:${if (s < 10) "0$s" else "$s"}"
                    } ?: "",
                thumb = details?.getAsJsonObject("thumbnail")?.let { thumbUrl(details) } ?: "",
                channelId = details?.get("channelId")?.asString ?: ""
            )
            lastReason = ""
            return PlayResult(url, item)
        }
        lastReason = reasons.firstOrNull() ?: ""
        return null
    }

    private fun bestUrl(streaming: JsonObject): String? {
        // Muxed (video + sound) formats first, highest quality up to 720p.
        val muxed = streaming.getAsJsonArray("formats") ?: JsonArray()
        var bestUrl: String? = null
        var bestHeight = -1
        for (i in 0 until muxed.size()) {
            val f = muxed.get(i).asJsonObject
            val url = f.get("url")?.asString ?: continue
            val h = f.get("height")?.asInt ?: 0
            if (h > 720) continue
            if (h > bestHeight) {
                bestHeight = h
                bestUrl = url
            }
        }
        if (bestUrl != null) return bestUrl

        // Fallback: adaptive video-only is not playable with sound, so skip it.
        return null
    }
}
