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

    private suspend fun httpGet(urlStr: String): String? {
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

    // ---------- Cached fetch helpers ----------
    private const val CACHE_TTL_MS = 30 * 60 * 1000L

    private suspend fun cacheString(key: String, value: String) {
        val ctx = appContext ?: return
        try { ctx.liveDataStore.edit { it[stringPreferencesKey(key)] = value; it[longPreferencesKey("${key}_ts")] = System.currentTimeMillis() } } catch (_: Exception) {}
    }
    private suspend fun readCachedString(key: String, ttl: Long = CACHE_TTL_MS): String? {
        val ctx = appContext ?: return null
        return try {
            val prefs = ctx.liveDataStore.data.first()
            val ts = prefs[longPreferencesKey("${key}_ts")] ?: 0L
            if (System.currentTimeMillis() - ts > ttl) null else prefs[stringPreferencesKey(key)]
        } catch (_: Exception) { null }
    }

    suspend fun fetchPrayerTimings(lat: Double, lon: Double): Map<String, String>? {
        val cacheKey = "prayer_${lat}_${lon}"
        readCachedString(cacheKey)?.let { cached ->
            try { return parseTimingsJson(cached) } catch (_: Exception) {}
        }
        val url = "https://api.aladhan.com/v1/timings?latitude=$lat&longitude=$lon&method=4"
        val raw = httpGet(url) ?: return null
        cacheString(cacheKey, raw)
        return parseTimingsJson(raw)
    }
    private fun parseTimingsJson(raw: String): Map<String, String>? {
        val data = JSONObject(raw).optJSONObject("data") ?: return null
        val timings = data.optJSONObject("timings") ?: return null
        val out = linkedMapOf<String, String>()
        listOf("Fajr","Sunrise","Dhuhr","Asr","Maghrib","Isha").forEach { k -> out[k] = timings.optString(k) }
        val hijri = data.optJSONObject("date")?.optJSONObject("hijri")
        if (hijri != null) out["hijri"] = "${hijri.optString("day")} ${hijri.optJSONObject("month")?.optString("ar")} ${hijri.optString("year")} هـ"
        return out
    }

    suspend fun fetchWeather(lat: Double, lon: Double): WeatherDetail? {
        val cacheKey = "weather_${lat}_${lon}"
        readCachedString(cacheKey)?.let { cached -> try { return parseWeatherJson(cached) } catch (_: Exception) {} }
        val url = "https://api.open-meteo.com/v1/forecast?latitude=$lat&longitude=$lon&current=temperature_2m,relative_humidity_2m,weather_code,wind_speed_10m&hourly=temperature_2m,weather_code&daily=weather_code,temperature_2m_max,temperature_2m_min&timezone=auto"
        val raw = httpGet(url) ?: return null
        cacheString(cacheKey, raw)
        return parseWeatherJson(raw)
    }
    private fun parseWeatherJson(raw: String): WeatherDetail? {
        val o = JSONObject(raw)
        val cur = o.optJSONObject("current") ?: return null
        val temp = cur.optString("temperature_2m")
        val hum = cur.optString("relative_humidity_2m")
        val wind = cur.optString("wind_speed_10m")
        val hourlyArr = o.optJSONObject("hourly")?.optJSONArray("temperature_2m")
        val hourlyTimes = o.optJSONObject("hourly")?.optJSONArray("time")
        val hourly = mutableListOf<WeatherHour>()
        if (hourlyArr != null && hourlyTimes != null) {
            for (i in 0 until minOf(hourlyArr.length(), 24)) {
                hourly.add(WeatherHour(hourlyTimes.optString(i), "${hourlyArr.optDouble(i)}°", 0))
            }
        }
        val dailyArr = o.optJSONObject("daily")
        val dailyMax = dailyArr?.optJSONArray("temperature_2m_max")
        val dailyMin = dailyArr?.optJSONArray("temperature_2m_min")
        val dailyDates = dailyArr?.optJSONArray("time")
        val daily = mutableListOf<WeatherDay>()
        if (dailyMax != null && dailyMin != null && dailyDates != null) {
            for (i in 0 until minOf(7, dailyMax.length())) {
                daily.add(WeatherDay(dailyDates.optString(i), "${dailyMax.optDouble(i)}°", "${dailyMin.optDouble(i)}°", 0))
            }
        }
        val max = daily.firstOrNull()?.max ?: temp
        val min = daily.firstOrNull()?.min ?: temp
        return WeatherDetail(currentTemp = "$temp°", hourly = hourly, daily = daily, precipitationProbability = 0).copy(
            currentTemp = "$temp° (رطوبة $hum% رياح $wind)"
        )
    }

    suspend fun fetchQuranRadios(): List<QuranRadio> {
        readCachedString("quran_radios")?.let { cached -> try { return parseQuranRadios(cached) } catch (_: Exception) {} }
        val raw = httpGet("https://data-rosy.vercel.app/radio.json") ?: return emptyList()
        cacheString("quran_radios", raw)
        return parseQuranRadios(raw)
    }
    private fun parseQuranRadios(raw: String): List<QuranRadio> {
        val out = mutableListOf<QuranRadio>()
        try {
            val arr = if (raw.trim().startsWith("[")) JSONArray(raw) else JSONObject(raw).optJSONArray("radios") ?: JSONArray()
            for (i in 0 until arr.length()) {
                val o = arr.optJSONObject(i) ?: continue
                val name = o.optString("name").ifBlank { o.optString("title") }
                val url = o.optString("url").ifBlank { o.optString("stream") }
                if (name.isNotBlank() && url.isNotBlank()) out.add(QuranRadio(name, url))
            }
        } catch (_: Exception) {}
        if (out.isEmpty()) {
            out += QuranRadio("تارتيل", "https://backup.qurango.net/radio/tarateel")
            out += QuranRadio("القدس", "https://stream.radiojar.com/8s5u5tpdtwzuv")
        }
        return out
    }

    suspend fun fetchEspnScoreboard(): List<EspnMatch> {
        readCachedString("espn_scoreboard")?.let { cached -> try { return parseEspnScoreboard(cached) } catch (_: Exception) {} }
        val raw = httpGet("https://site.api.espn.com/apis/site/v2/sports/soccer/all/scoreboard") ?: return emptyList()
        cacheString("espn_scoreboard", raw)
        return parseEspnScoreboard(raw)
    }
    private fun parseEspnScoreboard(raw: String): List<EspnMatch> {
        val out = mutableListOf<EspnMatch>()
        try {
            val events = JSONObject(raw).optJSONArray("events") ?: return out
            for (i in 0 until events.length()) {
                val e = events.optJSONObject(i) ?: continue
                val comp = e.optJSONArray("competitions")?.optJSONObject(0)
                val competitors = comp?.optJSONArray("competitors")
                var home = ""; var away = ""; var hs: String? = null; var as_: String? = null
                if (competitors != null) {
                    for (j in 0 until competitors.length()) {
                        val c = competitors.optJSONObject(j) ?: continue
                        val team = c.optJSONObject("team")?.optString("displayName") ?: ""
                        if (c.optString("homeAway") == "home") { home = team; hs = c.optString("score") } else { away = team; as_ = c.optString("score") }
                    }
                }
                val status = comp?.optJSONObject("status")?.optJSONObject("type")?.optString("description") ?: ""
                out.add(EspnMatch(league = e.optString("name"), homeTeam = home, awayTeam = away, homeScore = hs, awayScore = as_, status = status, utcDate = e.optString("date")))
            }
        } catch (_: Exception) {}
        return out
    }

    suspend fun fetchEspnStandings(): List<EspnStanding> {
        readCachedString("espn_standings")?.let { cached -> try { return parseEspnStandings(cached) } catch (_: Exception) {} }
        val raw = httpGet("https://site.api.espn.com/apis/v2/sports/soccer/eng.1/standings") ?: return emptyList()
        cacheString("espn_standings", raw)
        return parseEspnStandings(raw)
    }
    private fun parseEspnStandings(raw: String): List<EspnStanding> {
        val out = mutableListOf<EspnStanding>()
        try {
            val standings = JSONObject(raw).optJSONArray("standings")?.optJSONObject(0)?.optJSONArray("entries") ?: return out
            for (i in 0 until standings.length()) {
                val e = standings.optJSONObject(i) ?: continue
                val team = e.optJSONObject("team")?.optString("displayName") ?: ""
                val stats = e.optJSONArray("stats")
                fun stat(name: String): Int = stats?.let { arr ->
                    for (k in 0 until arr.length()) { val o = arr.optJSONObject(k); if (o?.optString("name") == name) return o.optInt("value") }
                    0
                } ?: 0
                out.add(EspnStanding(position = i+1, team = team, played = stat("gamesPlayed"), won = stat("wins"), drawn = stat("ties"), lost = stat("losses"), points = stat("points"), league = "eng.1"))
            }
        } catch (_: Exception) {}
        return out
    }

    suspend fun fetchNews(country: String): List<NewsArticle> {
        val url = when (country) {
            "Jordan" -> "https://royanews.tv/rss"
            "Saudi" -> "https://www.alarabiya.net/feed/rss2/ar.xml"
            "Egypt" -> "https://www.youm7.com/rss/SectionRss"
            else -> "https://www.maannews.net/rss.aspx"
        }
        val cacheKey = "news_$country"
        readCachedString(cacheKey)?.let { cached -> try { return parseRss(cached, country) } catch (_: Exception) {} }
        val raw = httpGet(url) ?: return emptyList()
        cacheString(cacheKey, raw)
        return parseRss(raw, country)
    }
    private fun parseRss(raw: String, source: String): List<NewsArticle> {
        val out = mutableListOf<NewsArticle>()
        try {
            val doc = javax.xml.parsers.DocumentBuilderFactory.newInstance().newDocumentBuilder().parse(java.io.ByteArrayInputStream(raw.toByteArray()))
            val items = doc.getElementsByTagName("item")
            for (i in 0 until minOf(items.length, 20)) {
                val node = items.item(i) as org.w3c.dom.Element
                fun tag(t: String): String = node.getElementsByTagName(t).item(0)?.textContent ?: ""
                out.add(NewsArticle(source = source, title = tag("title"), link = tag("link"), description = tag("description"), pubDate = tag("pubDate")))
            }
        } catch (_: Exception) {}
        return out
    }

    suspend fun fetchForex(): Map<String, Double> {
        readCachedString("forex")?.let { cached -> try { return parseForex(cached) } catch (_: Exception) {} }
        val raw = httpGet("https://open.er-api.com/v6/latest/USD") ?: httpGet("https://cdn.jsdelivr.net/npm/@fawazahmed0/currency-api@latest/v1/currencies/usd.json")
        if (raw == null) return emptyMap()
        cacheString("forex", raw)
        return parseForex(raw)
    }
    private fun parseForex(raw: String): Map<String, Double> {
        val out = mutableMapOf<String, Double>()
        try {
            val rates = JSONObject(raw).optJSONObject("rates") ?: JSONObject(raw).optJSONObject("usd")
            rates?.keys()?.forEach { k -> out[k.uppercase()] = rates.optDouble(k) }
        } catch (_: Exception) {}
        return out
    }

    suspend fun fetchCrypto(): List<Triple<String, String, String>> {
        readCachedString("crypto")?.let { cached -> try { return parseCrypto(cached) } catch (_: Exception) {} }
        val raw = httpGet("https://api.binance.com/api/v3/ticker/24hr?symbols=%5B%22BTCUSDT%22,%22ETHUSDT%22,%22SOLUSDT%22%5D") ?: return emptyList()
        cacheString("crypto", raw)
        return parseCrypto(raw)
    }
    private fun parseCrypto(raw: String): List<Triple<String, String, String>> {
        val out = mutableListOf<Triple<String, String, String>>()
        try {
            val arr = JSONArray(raw)
            for (i in 0 until arr.length()) {
                val o = arr.optJSONObject(i) ?: continue
                val sym = o.optString("symbol").removeSuffix("USDT")
                out.add(Triple(sym, o.optString("lastPrice"), o.optString("priceChangePercent")))
            }
        } catch (_: Exception) {}
        return out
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
