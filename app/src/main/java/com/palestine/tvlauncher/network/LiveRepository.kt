package com.palestine.tvlauncher.network

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.*
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.security.SecureRandom
import java.security.cert.X509Certificate
import javax.net.ssl.HttpsURLConnection
import javax.net.ssl.SSLContext
import javax.net.ssl.TrustManager
import javax.net.ssl.X509TrustManager

private val Context.liveDataStore: DataStore<Preferences> by preferencesDataStore(name = "live_cache")

internal val sslContext: SSLContext = SSLContext.getInstance("TLS").apply {
    init(null, arrayOf(TrustAllManager), SecureRandom())
}

internal object TrustAllManager : X509TrustManager {
    override fun checkClientTrusted(chain: Array<X509Certificate>?, authType: String?) {}
    override fun checkServerTrusted(chain: Array<X509Certificate>?, authType: String?) {}
    override fun getAcceptedIssuers(): Array<X509Certificate> = emptyArray()
}

object LiveRepository {

    private var appContext: Context? = null

    fun init(context: Context) {
        appContext = context.applicationContext
    }

    private fun context0LiveDataStore(): DataStore<Preferences>? = appContext?.liveDataStore

    val natureWallpapers = listOf(
        "غروب هادئ" to "https://images.unsplash.com/photo-1506905925346-21bda4d32df4?w=1920&q=80",
        "جبال الضباب" to "https://images.unsplash.com/photo-1464822759023-fed622ff2c3b?w=1920&q=80",
        "غابة خضراء" to "https://images.unsplash.com/photo-1441974231531-c6227db76b6e?w=1920&q=80",
        "شاطئ ليلي" to "https://images.unsplash.com/photo-1507525428034-b723cf961d3e?w=1920&q=80",
        "صحراء ذهبية" to "https://images.unsplash.com/photo-1509316785289-025f5b846b35?w=1920&q=80",
        "بدون خلفية (داكن)" to ""
    )

    private fun httpGet(urlStr: String): String? {
        return try {
            val url = URL(urlStr)
            val conn = url.openConnection() as HttpsURLConnection
            conn.apply {
                connectTimeout = 15000
                readTimeout = 15000
                sslSocketFactory = sslContext.socketFactory
                hostnameVerifier = javax.net.ssl.HostnameVerifier { _, _ -> true }
                setRequestProperty("User-Agent", "Mozilla/5.0 (Linux; Android TV; PalestineTVLauncher) AppleWebKit/537.36")
            }
            if (conn.responseCode in 200..299) {
                conn.inputStream.bufferedReader().use { it.readText() }
            } else {
                System.err.println("HTTP ${conn.responseCode} for $urlStr: ${conn.responseMessage}")
                null
            }
        } catch (e: Exception) {
            System.err.println("Network error for $urlStr: ${e.message}")
            null
        }
    }

    private suspend fun readSmart(context: Context, url: String, direct: suspend () -> String?): String? = withContext(Dispatchers.IO) {
        direct()
    }

    private const val LIVE_WALLPAPER_CACHE_HOURS = 6

    private fun isValidWallpaperUrl(url: String): Boolean =
        url.startsWith("https", ignoreCase = true) &&
            (url.endsWith(".jpg", ignoreCase = true) || url.endsWith(".png", ignoreCase = true))

    private val defaultLiveWallpapers = listOf(
        "https://images.unsplash.com/photo-1506905925346-21bda4d32df4?w=1920&q=80",
        "https://images.unsplash.com/photo-1464822759023-fed622ff2c3b?w=1920&q=80",
        "https://images.unsplash.com/photo-1441974231531-c6227db76b6e?w=1920&q=80"
    )

    private suspend fun appendBingWallpapers(sink: MutableList<String>) {
        try {
            val ctx = appContext ?: return
            val bingUrl = "https://www.bing.com/HPImageArchive.aspx?format=js&idx=0&n=8&mkt=en-US"
            val raw = readSmart(ctx, bingUrl) { httpGet(bingUrl) } ?: return
            val arr = JSONObject(raw).optJSONArray("images") ?: return
            for (i in 0 until arr.length()) {
                val u = arr.getJSONObject(i).optString("url")
                if (u.isNotBlank()) {
                    val full = if (u.startsWith("http")) u else "https://www.bing.com$u"
                    if (isValidWallpaperUrl(full)) sink.add(full)
                }
            }
        } catch (_: Exception) { }
    }

    private suspend fun appendCommonsWallpapers(category: LiveWallpaperCategory, sink: MutableList<String>) {
        val title = category.commonsCategory ?: return
        try {
            val ctx = appContext ?: return
            val encoded = URLEncoder.encode(title, "UTF-8")
            val api = "https://commons.wikimedia.org/w/api.php?action=query&generator=categorymembers&gcmtitle=$encoded&gcmnamespace=6&gcmlimit=50&prop=imageinfo&iiprop=url&iiurlwidth=1920&format=json"
            val raw = readSmart(ctx, api) { httpGet(api) } ?: return
            val pages = JSONObject(raw).optJSONObject("query")?.optJSONObject("pages")
            pages?.keys()?.forEach { k ->
                val ii = pages.optJSONObject(k)?.optJSONArray("imageinfo")
                val info = ii?.optJSONObject(0)
                val url = info?.optString("thumburl")?.ifBlank { info.optString("url") } ?: info?.optString("url")
                if (!url.isNullOrBlank() && isValidWallpaperUrl(url)) sink.add(url)
            }
        } catch (_: Exception) { }
    }

    private suspend fun appendRedditWallpapers(sink: MutableList<String>) {
        try {
            val ctx = appContext ?: return
            val redditUrl = "https://www.reddit.com/r/wallpaper/.json?limit=50"
            val raw = readSmart(ctx, redditUrl) { httpGet(redditUrl) } ?: return
            val data = JSONObject(raw).optJSONObject("data") ?: return
            val children = data.optJSONArray("children") ?: return
            for (i in 0 until children.length()) {
                val child = children.getJSONObject(i).optJSONObject("data") ?: continue
                val url = child.optString("url_overridden_by_dest")
                    .ifBlank { child.optString("url") }
                    .ifBlank { child.optString("preview") }
                if (url.isNotBlank() && isValidWallpaperUrl(url)) sink.add(url)
            }
        } catch (_: Exception) { }
    }

    suspend fun fetchLiveWallpapers(context: Context, category: LiveWallpaperCategory = LiveWallpaperCategory.ALL): List<String> = withContext(Dispatchers.IO) {
        val result = mutableListOf<String>()
        if (category == LiveWallpaperCategory.BING || category == LiveWallpaperCategory.ALL) {
            appendBingWallpapers(result)
        }
        if (category == LiveWallpaperCategory.REDDIT || category == LiveWallpaperCategory.ALL) {
            appendRedditWallpapers(result)
        }
        if (category != LiveWallpaperCategory.BING && category != LiveWallpaperCategory.REDDIT) {
            appendCommonsWallpapers(category, result)
        }
        if (result.isEmpty()) {
            result += defaultLiveWallpapers
        }
        val filtered = result.distinct().shuffled()
        if (filtered.isNotEmpty()) cacheLiveWallpapers(context, category, filtered)
        filtered.ifEmpty { emptyList() }
    }

    private suspend fun getCachedLiveWallpapers(context: Context, category: LiveWallpaperCategory): List<String> = withContext(Dispatchers.IO) {
        try {
            val jsonStr = context.liveDataStore.data.first()[stringPreferencesKey("cached_live_walls_${category.key}_v3")] ?: ""
            if (jsonStr.isNotBlank()) {
                val arr = JSONArray(jsonStr)
                (0 until arr.length()).map { index -> arr.getString(index) }
            } else emptyList()
        } catch (_: Exception) { emptyList() }
    }

    private suspend fun isLiveWallpaperCacheValid(context: Context, category: LiveWallpaperCategory): Boolean = withContext(Dispatchers.IO) {
        try {
            val ts = context.liveDataStore.data.first()[longPreferencesKey("cached_live_walls_${category.key}_ts_v3")] ?: 0L
            System.currentTimeMillis() - ts < LIVE_WALLPAPER_CACHE_HOURS * 60 * 60 * 1000L
        } catch (_: Exception) { false }
    }

    private suspend fun cacheLiveWallpapers(context: Context, category: LiveWallpaperCategory, list: List<String>) = withContext(Dispatchers.IO) {
        try {
            val arr = JSONArray()
            list.forEach { arr.put(it) }
            context.liveDataStore.edit { prefs ->
                prefs[stringPreferencesKey("cached_live_walls_${category.key}_v3")] = arr.toString()
                prefs[longPreferencesKey("cached_live_walls_${category.key}_ts_v3")] = System.currentTimeMillis()
            }
        } catch (_: Exception) { }
    }
}

enum class LiveWallpaperCategory(val title: String, val commonsCategory: String?, val key: String) {
    ALL("الكل المتنوع", "Category:Featured_pictures_on_Wikimedia_Commons", "all"),
    NATURE("الطبيعة والمناظر الخلابة", "Category:Nature", "nature"),
    MOSQUES("المساجد والعمارة الإسلامية", "Category:Islamic architecture", "mosques"),
    SPACE("الفضاء والنجوم", "Category:Outer space", "space"),
    BING("صور Bing اليومية", null, "bing"),
    REDDIT("صور ريديت", null, "reddit"),
    CITIES_NIGHT("المدن والليل", "Category:Cities at night", "cities_night");

    companion object {
        fun fromTitle(title: String): LiveWallpaperCategory =
            values().firstOrNull { it.title == title } ?: ALL
    }
}

data class QuranRadio(val name: String, val url: String)

data class HadithItem(
    val id: Int,
    val text: String,
    val explanation: String,
    val benefits: String,
    val source: String
)

data class WeatherHour(val time: String, val temp: String, val precipProb: Int)

data class WeatherDay(val date: String, val max: String, val min: String, val precipProb: Int)

data class WeatherDetail(
    val currentTemp: String,
    val hourly: List<WeatherHour>,
    val daily: List<WeatherDay>,
    val precipitationProbability: Int
)

data class NewsArticle(
    val source: String,
    val title: String,
    val link: String,
    val description: String,
    val pubDate: String
)

data class EspnStanding(
    val position: Int,
    val team: String,
    val played: Int,
    val won: Int,
    val drawn: Int,
    val lost: Int,
    val points: Int,
    val league: String
)

data class EspnMatch(
    val league: String,
    val homeTeam: String,
    val awayTeam: String,
    val homeScore: String?,
    val awayScore: String?,
    val status: String,
    val utcDate: String?
)

data class MatchItem(val name: String, val status: String)

data class LiveFeedState(
    val news: List<String> = emptyList(),
    val matches: List<MatchItem> = emptyList(),
    val prices: Map<String, Pair<String, Boolean>> = emptyMap(),
    val currentTemp: String = "",
    val dailyMax: String = "",
    val dailyMin: String = ""
)

data class GitHubUpdateInfo(
    val hasUpdate: Boolean,
    val latestVersion: String,
    val apkDownloadUrl: String,
    val releaseNotes: String
)
