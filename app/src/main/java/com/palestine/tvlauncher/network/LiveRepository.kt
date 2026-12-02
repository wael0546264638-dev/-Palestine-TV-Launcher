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
import com.palestine.tvlauncher.data.PrayerMath
import java.net.URL
import java.net.URLEncoder
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import javax.net.ssl.HttpsURLConnection

private val Context.liveDataStore: DataStore<Preferences> by preferencesDataStore(name = "live_cache")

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
                setRequestProperty("User-Agent", "urtv/2 (Android TV)")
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

    // ---------- UrTV methodology: NetGate-gated fetchers ----------
    // مدد الصلاحية (TTL) وفق docs/URTV_COMPARISON.md
    private const val WEATHER_DISPLAY_TTL = 3 * 60 * 60 * 1000L     // عرض المخزن حتى 3 ساعات
    private const val WEATHER_FETCH_GAP = 30 * 60 * 1000L          // جلب كل 30 دقيقة
    private const val PRAYER_DISPLAY_TTL = 24 * 60 * 60 * 1000L    // عرض يومي
    private const val PRAYER_FETCH_GAP = 20 * 60 * 60 * 1000L      // جلب مرة يومياً
    private const val MARKETS_TTL = 48 * 3600 * 1000L             // 48 ساعة للأسواق والفوركس
    private const val MARKETS_FETCH_GAP = 6 * 60 * 60 * 1000L     // حد أدنى بين الجلبتين

    // ثوابت العملات المربوطة (عدد وحدة العملة لكل دولار أمريكي)
    private val FX_PEGS = linkedMapOf(
        "SAR" to 3.75,     // الريال السعودي
        "AED" to 3.6725,   // الدرهم الإماراتي
        "JOD" to 0.709     // الدينار الأردني
    )

    private suspend fun gateDue(cacheKey: String, minGapMs: Long): Boolean {
        val ctx = appContext ?: return false
        return try {
            val last = ctx.liveDataStore.data.first()[longPreferencesKey("${cacheKey}_ts")] ?: 0L
            NetGate.due(
                homeInFront = true,
                displayOn = true,
                lastFetchAt = last,
                minGapMs = minGapMs,
                now = System.currentTimeMillis()
            )
        } catch (_: Exception) { true }
    }

    // قراءة مخزنة حتى لو تجاوزت مدة العرض (لضمان امتلاء الشريط السفلي دائماً)
    private suspend fun readStale(cacheKey: String): String? {
        val ctx = appContext ?: return null
        return try { ctx.liveDataStore.data.first()[stringPreferencesKey(cacheKey)] }
        catch (_: Exception) { null }
    }

    // ----- الصلاة: AlAdhan method=4 يومياً + اعتماد دائم على PrayerMath -----
    suspend fun fetchPrayerTimings(
        lat: Double,
        lon: Double,
        timeZoneId: String = "Asia/Hebron"
    ): Map<String, String>? {
        val local = PrayerMath.compute(lat, lon, timeZoneId)
        val cacheKey = "prayer_${lat}_${lon}"
        readCachedString(cacheKey, PRAYER_DISPLAY_TTL)?.let { cached ->
            try { return parseTimingsJson(cached) } catch (_: Exception) {}
        }
        if (gateDue(cacheKey, PRAYER_FETCH_GAP)) {
            val url = "https://api.aladhan.com/v1/timings?latitude=$lat&longitude=$lon&method=4"
            httpGet(url)?.let { raw ->
                cacheString(cacheKey, raw)
                parseTimingsJson(raw)?.let { return it }
            }
        }
        return local
    }

    private fun parseTimingsJson(raw: String): Map<String, String>? {
        val data = JSONObject(raw).optJSONObject("data") ?: return null
        val timings = data.optJSONObject("timings") ?: return null
        val out = linkedMapOf<String, String>()
        listOf("Fajr", "Sunrise", "Dhuhr", "Asr", "Maghrib", "Isha").forEach { k ->
            out[k] = timings.optString(k).take(5)
        }
        val hijri = data.optJSONObject("date")?.optJSONObject("hijri")
        if (hijri != null) {
            out["hijri"] = "${hijri.optString("day")} ${hijri.optJSONObject("month")?.optString("ar")} ${hijri.optString("year")} هـ"
        }
        return out
    }

    // ----- الطقس: Open-Meteo (جلب 30 دقيقة / عرض 3 ساعات) -----
    suspend fun fetchWeather(lat: Double, lon: Double): WeatherDetail? {
        val cacheKey = "weather_${lat}_${lon}"
        readCachedString(cacheKey, WEATHER_DISPLAY_TTL)?.let { cached ->
            try { return parseWeatherJson(cached) } catch (_: Exception) {}
        }
        if (gateDue(cacheKey, WEATHER_FETCH_GAP)) {
            val url = "https://api.open-meteo.com/v1/forecast?latitude=$lat&longitude=$lon" +
                    "&current=temperature_2m,relative_humidity_2m,weather_code,wind_speed_10m" +
                    "&hourly=temperature_2m,precipitation_probability,weather_code" +
                    "&daily=weather_code,temperature_2m_max,temperature_2m_min,precipitation_probability_max" +
                    "&timezone=auto"
            httpGet(url)?.let { raw ->
                cacheString(cacheKey, raw)
                parseWeatherJson(raw)?.let { return it }
            }
        }
        readStale(cacheKey)?.let { cached -> try { return parseWeatherJson(cached) } catch (_: Exception) {} }
        return null
    }

    private fun parseWeatherJson(raw: String): WeatherDetail? {
        val o = JSONObject(raw)
        val cur = o.optJSONObject("current") ?: return null
        val temp = cur.optString("temperature_2m")
        val hum = cur.optString("relative_humidity_2m")
        val wind = cur.optString("wind_speed_10m")

        val hourlyObj = o.optJSONObject("hourly")
        val hourlyArr = hourlyObj?.optJSONArray("temperature_2m")
        val hourlyTimes = hourlyObj?.optJSONArray("time")
        val hourlyProb = hourlyObj?.optJSONArray("precipitation_probability")
        val hourly = mutableListOf<WeatherHour>()
        if (hourlyArr != null && hourlyTimes != null) {
            for (i in 0 until minOf(hourlyArr.length(), 24)) {
                val prob = if (hourlyProb != null && i < hourlyProb.length() && !hourlyProb.isNull(i)) hourlyProb.optInt(i) else 0
                hourly.add(WeatherHour(hourlyTimes.optString(i), "${hourlyArr.optDouble(i)}°", prob))
            }
        }

        val dailyObj = o.optJSONObject("daily")
        val dailyMax = dailyObj?.optJSONArray("temperature_2m_max")
        val dailyMin = dailyObj?.optJSONArray("temperature_2m_min")
        val dailyDates = dailyObj?.optJSONArray("time")
        val dailyProb = dailyObj?.optJSONArray("precipitation_probability_max")
        val daily = mutableListOf<WeatherDay>()
        if (dailyMax != null && dailyMin != null && dailyDates != null) {
            for (i in 0 until minOf(7, dailyMax.length())) {
                val prob = if (dailyProb != null && i < dailyProb.length() && !dailyProb.isNull(i)) dailyProb.optInt(i) else 0
                daily.add(WeatherDay(dailyDates.optString(i), "${dailyMax.optDouble(i)}°", "${dailyMin.optDouble(i)}°", prob))
            }
        }
        val currentProb = hourly.firstOrNull()?.precipProb ?: 0
        return WeatherDetail(
            currentTemp = "$temp° (رطوبة $hum% رياح $wind)",
            hourly = hourly,
            daily = daily,
            precipitationProbability = currentProb
        )
    }

    // ----- المباريات: TheSportsDB بدلاً من ESPN -----
    suspend fun fetchEspnScoreboard(): List<EspnMatch> {
        readCachedString("thesportsdb_day", CACHE_TTL_MS)?.let { cached ->
            try { return parseSportsDb(cached) } catch (_: Exception) {}
        }
        val today = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
        val url = "https://www.thesportsdb.com/api/v1/json/3/eventsday.php?d=$today&s=Soccer"
        val raw = httpGet(url) ?: return emptyList()
        cacheString("thesportsdb_day", raw)
        return parseSportsDb(raw)
    }

    private fun parseSportsDb(raw: String): List<EspnMatch> {
        val out = mutableListOf<EspnMatch>()
        try {
            val events = JSONObject(raw).optJSONArray("events") ?: return out
            for (i in 0 until events.length()) {
                val e = events.optJSONObject(i) ?: continue
                val home = e.optString("strHomeTeam")
                val away = e.optString("strAwayTeam")
                if (home.isBlank() || away.isBlank()) continue
                val hs = e.optString("intHomeScore").ifBlank { null }
                val as_ = e.optString("intAwayScore").ifBlank { null }
                val status = e.optString("strStatus").ifBlank { e.optString("strProgress") }
                out.add(
                    EspnMatch(
                        league = e.optString("strLeague"),
                        homeTeam = home,
                        awayTeam = away,
                        homeScore = hs,
                        awayScore = as_,
                        status = status.ifBlank { "Not Started" },
                        utcDate = e.optString("strTimestamp").ifBlank { e.optString("dateEvent") }
                    )
                )
            }
        } catch (_: Exception) {}
        return out
    }

    // TheSportsDB المجاني لا يوفر جدول الترتيب بسهولة؛ نعيد قائمة فارغة بأمان
    suspend fun fetchEspnStandings(): List<EspnStanding> = emptyList()

    // ----- الأخبار: خلاصات RSS عربية سريعة حسب الدولة -----
    suspend fun fetchNews(country: String): List<NewsArticle> {
        val url = when (country) {
            "JO", "Jordan" -> "https://royanews.tv/rss"
            "SA", "Saudi" -> "https://www.alarabiya.net/feed/rss2/ar.xml"
            "EG", "Egypt" -> "https://www.youm7.com/rss/SectionRss"
            else -> "https://www.maannews.net/rss.aspx"
        }
        val cacheKey = "news_$country"
        readCachedString(cacheKey)?.let { cached ->
            try { return parseRss(cached, country) } catch (_: Exception) {}
        }
        val raw = httpGet(url) ?: return emptyList()
        cacheString(cacheKey, raw)
        return parseRss(raw, country)
    }

    private fun parseRss(raw: String, source: String): List<NewsArticle> {
        val out = mutableListOf<NewsArticle>()
        try {
            val doc = javax.xml.parsers.DocumentBuilderFactory.newInstance().newDocumentBuilder()
                .parse(java.io.ByteArrayInputStream(raw.toByteArray()))
            val items = doc.getElementsByTagName("item")
            for (i in 0 until minOf(items.length, 20)) {
                val node = items.item(i) as org.w3c.dom.Element
                fun tag(t: String): String = node.getElementsByTagName(t).item(0)?.textContent ?: ""
                out.add(
                    NewsArticle(
                        source = source,
                        title = tag("title"),
                        link = tag("link"),
                        description = tag("description"),
                        pubDate = tag("pubDate")
                    )
                )
            }
        } catch (_: Exception) {}
        return out
    }

    // ----- الأسواق والفوركس: UrTV markets.json + fx.json (48 ساعة) + FX_PEGS -----
    suspend fun fetchForex(): Map<String, Double> {
        readCachedString("forex", MARKETS_TTL)?.let { cached ->
            try { return parseForex(cached) } catch (_: Exception) {}
        }
        if (gateDue("forex", MARKETS_FETCH_GAP)) {
            val fxRaw = httpGet("https://raw.githubusercontent.com/tshi-dev/UrTV/data-markets/markets/fx.json")
            val mkRaw = httpGet("https://raw.githubusercontent.com/tshi-dev/UrTV/data-markets/markets/markets.json")
            val combined = buildForexJson(fxRaw, mkRaw)
            if (combined.length() > 0) {
                cacheString("forex", combined.toString())
                return parseForex(combined.toString())
            }
        }
        readStale("forex")?.let { cached -> try { return parseForex(cached) } catch (_: Exception) {} }
        return emptyMap()
    }

    private fun buildForexJson(fxRaw: String?, mkRaw: String?): JSONObject {
        val out = JSONObject()
        val rates = JSONObject()
        // العملات من fx.json
        fxRaw?.let { raw ->
            try {
                val o = JSONObject(raw)
                val r = o.optJSONObject("rates") ?: o.optJSONObject("usd") ?: o
                r?.keys()?.forEach { k -> rates.put(k.uppercase(), r.optDouble(k)) }
            } catch (_: Exception) {}
        }
        // المعادن والطاقة والمؤشرات من markets.json
        mkRaw?.let { raw ->
            try {
                val o = JSONObject(raw)
                listOf("GOLD", "SILVER", "OIL", "BRENT", "SPX", "NASDAQ", "DAX").forEach { key ->
                    val v = o.optDouble(key, Double.NaN)
                    if (!v.isNaN()) rates.put(key, v)
                }
                val nested = o.optJSONObject("commodities") ?: o.optJSONObject("indices")
                nested?.let { n -> n.keys().forEach { k -> rates.put(k.uppercase(), n.optDouble(k)) } }
            } catch (_: Exception) {}
        }
        out.put("rates", rates)
        return out
    }

    private fun parseForex(raw: String): Map<String, Double> {
        val out = linkedMapOf<String, Double>()
        try {
            val root = JSONObject(raw)
            val rates = root.optJSONObject("rates") ?: root.optJSONObject("usd") ?: root
            val usd = rates.keys().asSequence().associate { it.uppercase() to rates.optDouble(it) }

            fun perUsd(code: String): Double? = usd[code]?.takeIf { it > 0.0 }
            fun usdPer(code: String): Double? = usd[code]?.takeIf { it > 0.0 }?.let { 1.0 / it }

            // أزواج العملات
            perUsd("ILS")?.let { out["USD/ILS"] = it }
            usdPer("EUR")?.let { out["EUR/USD"] = it }
            usdPer("GBP")?.let { out["GBP/USD"] = it }
            perUsd("JPY")?.let { out["USD/JPY"] = it }
            perUsd("CHF")?.let { out["USD/CHF"] = it }
            usdPer("AUD")?.let { out["AUD/USD"] = it }
            perUsd("CAD")?.let { out["USD/CAD"] = it }
            usdPer("NZD")?.let { out["NZD/USD"] = it }

            // العملات المربوطة (ثوابت FX_PEGS)
            FX_PEGS.forEach { (code, peg) -> out["USD/$code"] = peg }

            // المعادن والطاقة
            listOf("GOLD", "SILVER", "OIL", "BRENT").forEach { k ->
                usd[k]?.let { out[k] = it }
            }
            // المؤشرات
            listOf("SPX", "NASDAQ", "DAX").forEach { k ->
                usd[k]?.let { out[k] = it }
            }
        } catch (_: Exception) {}
        return out
    }

    // ----- العملات الرقمية: UrTV markets.json (48 ساعة) -----
    suspend fun fetchCrypto(): List<Triple<String, String, String>> {
        readCachedString("crypto", MARKETS_TTL)?.let { cached ->
            try { return parseCrypto(cached) } catch (_: Exception) {}
        }
        if (gateDue("crypto", MARKETS_FETCH_GAP)) {
            val mkRaw = httpGet("https://raw.githubusercontent.com/tshi-dev/UrTV/data-markets/markets/markets.json")
            if (mkRaw != null) {
                val arr = buildCryptoJson(mkRaw)
                if (arr.length() > 0) {
                    cacheString("crypto", arr.toString())
                    return parseCrypto(arr.toString())
                }
            }
        }
        readStale("crypto")?.let { cached -> try { return parseCrypto(cached) } catch (_: Exception) {} }
        return emptyList()
    }

    private fun buildCryptoJson(mkRaw: String): JSONArray {
        val arr = JSONArray()
        try {
            val o = JSONObject(mkRaw)
            val crypto = o.optJSONObject("crypto") ?: o
            listOf("BTC", "ETH", "SOL", "XRP", "ADA", "DOT").forEach { key ->
                val price = crypto.optDouble(key, Double.NaN)
                if (!price.isNaN()) {
                    arr.put(JSONObject().put("symbol", key).put("price", price).put("change", crypto.optDouble("${key}_change", 0.0)))
                }
            }
        } catch (_: Exception) {}
        return arr
    }

    private fun parseCrypto(raw: String): List<Triple<String, String, String>> {
        val out = mutableListOf<Triple<String, String, String>>()
        try {
            val arr = JSONArray(raw)
            for (i in 0 until arr.length()) {
                val o = arr.optJSONObject(i) ?: continue
                val sym = o.optString("symbol").removeSuffix("USDT")
                val price = o.optString("price").ifBlank { o.optString("lastPrice") }
                val change = o.optString("change").ifBlank { o.optString("priceChangePercent") }
                if (sym.isNotBlank() && price.isNotBlank()) out.add(Triple(sym, price, change))
            }
        } catch (_: Exception) {}
        return out
    }

    // ----- إذاعات القرآن: محلية من assets/quran/stations.json (بدون شبكة) -----
    suspend fun fetchQuranRadios(context: Context): List<QuranRadio> = withContext(Dispatchers.IO) {
        try {
            val text = context.assets.open("quran/stations.json").bufferedReader().use { it.readText() }
            parseQuranRadios(text)
        } catch (e: Exception) {
            System.err.println("Quran stations load error: ${e.message}")
            emptyList()
        }
    }

    private fun parseQuranRadios(raw: String): List<QuranRadio> {
        val out = mutableListOf<QuranRadio>()
        try {
            val arr = if (raw.trim().startsWith("[")) JSONArray(raw)
            else JSONObject(raw).optJSONArray("stations") ?: JSONArray()
            for (i in 0 until arr.length()) {
                val o = arr.optJSONObject(i) ?: continue
                val name = o.optString("name").ifBlank { o.optString("title") }
                val url = o.optString("url").ifBlank { o.optString("stream") }
                if (name.isNotBlank() && url.isNotBlank()) out.add(QuranRadio(name, url))
            }
        } catch (_: Exception) {}
        return out
    }

    // ----- القرآن: النص العثماني والتفسير الميسر عبر الاتصال النظيف -----
    suspend fun fetchSurahUthmani(surahNumber: Int): String? {
        val url = "https://api.alquran.cloud/v1/surah/$surahNumber/quran-uthmani"
        return httpGet(url)
    }

    suspend fun fetchSurahTafsir(surahNumber: Int): String? {
        val url = "https://api.alquran.cloud/v1/surah/$surahNumber/ar.muyassar"
        return httpGet(url)
    }
}

enum class LiveWallpaperCategory(val title: String, val key: String, val commonsCategory: String? = null) {
    ALL("الكل", "all"),
    BING("Bing", "bing"),
    REDDIT("Reddit", "reddit"),
    NATURE("طبيعة", "nature", "Category:Nature_photographs"),
    SPACE("فضاء", "space", "Category:Space_photographs"),
    ISLAMIC("إسلامي", "islamic", "Category:Islamic_art"),
    CITY("مدن", "city", "Category:Cityscapes"),
    ABSTRACT("تجريدي", "abstract", "Category:Abstract_art");

    companion object {
        fun fromTitle(title: String): LiveWallpaperCategory =
            values().firstOrNull { it.title == title } ?: NATURE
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