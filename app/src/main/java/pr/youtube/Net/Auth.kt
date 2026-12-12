package pr.youtube.Net

import android.content.Context

/**
 * Sign-in state for YouTube. A signed-in session is a cookie text
 * (SID, HSID, SAPISID ...) that the user copies from their own browser.
 * YouTube asks "confirm you are not a bot" for many videos when no
 * session is sent, so this cookie makes those videos play.
 */
object Auth {

    private const val PREFS = "yt_auth"
    private const val KEY = "cookie"

    fun load(context: Context) {
        val saved = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .getString(KEY, "") ?: ""
        InnerTube.cookie = saved.trim()
    }

    fun save(context: Context, cookie: String) {
        val clean = cookie.trim()
        InnerTube.cookie = clean
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .edit().putString(KEY, clean).apply()
    }

    fun clear(context: Context) {
        InnerTube.cookie = ""
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .edit().remove(KEY).apply()
    }

    fun signedIn(): Boolean = InnerTube.cookie.isNotBlank()
}
