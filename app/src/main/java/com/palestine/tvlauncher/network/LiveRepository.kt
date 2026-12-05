package com.palestine.tvlauncher.network

import android.content.Context
import android.os.PowerManager
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.*
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import org.json.JSONArray
import org.json.JSONObject
import com.palestine.tvlauncher.data.PrayerMath
import com.palestine.tvlauncher.data.PalestinianCity
import java.net.URL
import java.net.URLEncoder
import java.text.SimpleDateFormat
import java.util.Calendar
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

    private suspend fun httpGet(urlStr: String): String? = withContext(Dispatchers.IO) {
        var current = urlStr
        var redirects = 0
        while (redirects < 6) {
            try {
                val url = URL(current)
                val conn = url.openConnection() as HttpsURLConnection
                conn.apply {
                    connectTimeout = 15000
                    readTimeout = 15000
                    instanceFollowRedirects = true
                    setRequestProperty("User-Agent", "PalestineTVLauncher/1.0 (Android TV wallpaper/news fetch; +https://github.com/Palestine-TV/Launcher)")
                    setRequestProperty("Accept", "text/html,application/xhtml+xml,application/xml;q=0.9,image/avif,image/webp,*/*;q=0.8")
                    setRequestProperty("Accept-Language", "en-US,en;q=0.9,ar;q=0.8")
                }
                val code = conn.responseCode
                when {
                    code in 200..299 -> {
                        return@withContext conn.inputStream.bufferedReader().use { it.readText() }
                    }
                    code in 300..399 -> {
                        val loc = conn.getHeaderField("Location")
                        if (loc.isNullOrBlank()) return@withContext null
                        current = if (loc.startsWith("http")) loc
                        else runCatching { URL(url, loc).toString() }.getOrNull() ?: return@withContext null
                        redirects++
                    }
                    else -> {
                        System.err.println("HTTP $code for $current: ${conn.responseMessage}")
                        return@withContext null
                    }
                }
            } catch (e: Exception) {
                System.err.println("Network error for $current: ${e.message}")
                return@withContext null
            }
        }
        null
    }

    // ================= جلب الخلفيات: المصادر الثلاثة معاً =================
    // curated (صورنا المرفقة) + wikimedia/art (بحث Commons مباشر) + bing (يومية)
    // تُوزَّع بالتناوب العادل (Round-Robin) مع إزالة التكرار.

    private fun isValidWallpaperUrl(url: String): Boolean {
        if (!url.startsWith("https", ignoreCase = true)) return false
        // Bing يضع الامتداد داخل معامل id=...jpg، وCommons في المسار؛ لذا افحص الامتداد في كامل الرابط
        val lower = url.lowercase(Locale.US)
        return lower.contains(".jpg") || lower.contains(".jpeg") ||
            lower.contains(".png") || lower.contains(".webp")
    }

    // جلب نصي لطلبات الخلفيات مع ترويسة User-Agent صريحة (مطلوبة من Wikimedia وBing)
    private suspend fun httpGetWallpaper(urlStr: String): String? = withContext(Dispatchers.IO) {
        try {
            val conn = URL(urlStr).openConnection() as HttpsURLConnection
            conn.apply {
                connectTimeout = 15000
                readTimeout = 15000
                instanceFollowRedirects = true
                setRequestProperty("User-Agent", "PalestineTVLauncher/1.0 (Android TV wallpaper fetch; +https://github.com/Palestine-TV/Launcher)")
                setRequestProperty("Accept", "application/json,image/avif,image/webp,image/*,*/*;q=0.8")
            }
            val code = conn.responseCode
            if (code in 200..299) {
                return@withContext conn.inputStream.bufferedReader().use { it.readText() }
            }
            System.err.println("HTTP $code for $urlStr")
            null
        } catch (e: Exception) {
            System.err.println("Wallpaper fetch error for $urlStr: ${e.message}")
            null
        }
    }

    // بحث مباشر في Wikimedia Commons عبر generator=search (gsrnamespace=6)
    // بديلاً عن التصنيفات الأب الفارغة؛ يجلب صوراً حقيقية للطبيعة واللوحات بترويسة User-Agent صريحة.
    private suspend fun appendCommonsSearch(query: String, sink: MutableList<String>) {
        try {
            val q = URLEncoder.encode(query, "UTF-8")
            val api = "https://commons.wikimedia.org/w/api.php?action=query&generator=search" +
                "&gsrnamespace=6&gsrsearch=$q&gsrlimit=40&prop=imageinfo&iiprop=url&iiurlwidth=1920&format=json"
            val raw = httpGetWallpaper(api) ?: return
            val pages = JSONObject(raw).optJSONObject("query")?.optJSONObject("pages") ?: return
            pages.keys().forEach { k ->
                val info = pages.optJSONObject(k)?.optJSONArray("imageinfo")?.optJSONObject(0) ?: return@forEach
                val url = info.optString("thumburl").ifBlank { info.optString("url") }
                if (url.isNotBlank() && isValidWallpaperUrl(url)) sink.add(url)
            }
        } catch (_: Exception) { }
    }

    // صور Bing اليومية (HPImageArchive)
    private suspend fun appendBingWallpapers(sink: MutableList<String>) {
        try {
            val bingUrl = "https://www.bing.com/HPImageArchive.aspx?format=js&idx=0&n=8&mkt=en-US"
            val raw = httpGetWallpaper(bingUrl) ?: return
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

    // ---------- مكتبة الخلفيات المختارة (curated) ----------
    // تُحمَّل محلياً من assets/backgrounds/curated_wallpapers.json (روابط فقط، دون أسماء خارجية)
    @Volatile
    private var curatedWallpaperCache: List<String>? = null

    suspend fun loadCuratedWallpapers(context: Context): List<String> = withContext(Dispatchers.IO) {
        curatedWallpaperCache?.let { return@withContext it }
        val list = try {
            val raw = context.assets.open("backgrounds/curated_wallpapers.json").bufferedReader().use { it.readText() }
            val arr = JSONArray(raw)
            val out = ArrayList<String>(arr.length())
            for (i in 0 until arr.length()) {
                var u = arr.optString(i).trim()
                    .replace("https://thumb.wikimedia.org/", "https://upload.wikimedia.org/")
                val qIdx = u.indexOf('?')
                if (qIdx >= 0) u = u.substring(0, qIdx)
                if (u.isNotEmpty()) out.add(u)
            }
            out.toList()
        } catch (_: Exception) {
            emptyList()
        }
        curatedWallpaperCache = list
        list
    }

    // ---------- مصادر الصور (مستخرجة من SaudiTV) ----------
    // بدون اختيار = الافتراضية (صورنا المرفقة). تنطبق على الشاشة الرئيسية وشاشة التوقف.
    data class ImageSource(val id: String, val title: String)

    val IMAGE_SOURCES: List<ImageSource> = listOf(
        ImageSource("curated", "صورنا المرفقة"),
        ImageSource("bing", "صورة Bing اليومية"),
        ImageSource("wikimedia", "صور عالمية من ويكيميديا"),
        ImageSource("art", "لوحات فنية"),
        ImageSource("device", "صوري")
    )

    fun imageSourceTitle(id: String): String = IMAGE_SOURCES.firstOrNull { it.id == id }?.title ?: id

    // تجميع روابط الصور من المصادر المختارة (فارغ = الافتراضية: صورنا المرفقة)
    // المصادر المفعّلة تعمل معاً وتُوزَّع بالتناوب العادل (Round-Robin) مع إزالة التكرار.
    suspend fun fetchWallpapersForSources(context: Context, sources: Set<String>): List<String> = withContext(Dispatchers.IO) {
        val effective = if (sources.isEmpty()) setOf("curated") else sources + "curated"
        // ترتيب ثابت للمصادر يضمن التوزيع بالتناوب: المرفقة، ثم ويكيميديا، ثم اللوحات، ثم Bing
        val buckets = linkedMapOf<String, MutableList<String>>()
        if ("curated" in effective) {
            buckets["curated"] = loadCuratedWallpapers(context).toMutableList()
        }
        if ("wikimedia" in effective) {
            val list = mutableListOf<String>()
            runCatching { withTimeoutOrNull(12_000L) { appendCommonsSearch("nature landscape scenery", list) } }
            buckets["wikimedia"] = list
        }
        if ("art" in effective) {
            val list = mutableListOf<String>()
            runCatching { withTimeoutOrNull(12_000L) { appendCommonsSearch("landscape painting", list) } }
            buckets["art"] = list
        }
        if ("bing" in effective) {
            val list = mutableListOf<String>()
            runCatching { withTimeoutOrNull(12_000L) { appendBingWallpapers(list) } }
            buckets["bing"] = list
        }
        // "device" (صوري) يُ handled عبر customWallpaperUri في الواجهة

        // التناوب العادل: صورة من كل مصدر بالتساوي مع إزالة التكرار
        val active = buckets.values.filter { it.isNotEmpty() }
        val result = mutableListOf<String>()
        val seen = linkedSetOf<String>()
        val maxSize = active.maxOfOrNull { it.size } ?: 0
        for (i in 0 until maxSize) {
            for (list in active) {
                if (i < list.size) {
                    val url = list[i]
                    if (seen.add(url)) result.add(url)
                }
            }
        }

        if (result.isNotEmpty()) {
            saveLastWallpapers(result)
            result
        } else {
            // لم ينجح أي مصدر محاول: استخدم آخر قائمة ناجحة أو الصور المرفقة محلياً حتى لا تبقى الخلفية سوداء
            loadLastWallpapers() ?: loadCuratedWallpapers(context)
        }
    }

    // ---------- آخر قائمة خلفيات ناجحة (منع الشاشة السوداء) ----------
    private const val LAST_WALLPAPERS_KEY = "last_wallpapers"

    private suspend fun saveLastWallpapers(list: List<String>) {
        val ctx = appContext ?: return
        try {
            ctx.liveDataStore.edit { it[stringPreferencesKey(LAST_WALLPAPERS_KEY)] = list.joinToString("\n") }
        } catch (_: Exception) {}
    }

    private suspend fun loadLastWallpapers(): List<String>? {
        val ctx = appContext ?: return null
        return try {
            val prefs = ctx.liveDataStore.data.first()
            val raw = prefs[stringPreferencesKey(LAST_WALLPAPERS_KEY)] ?: return null
            raw.split('\n').map { it.trim() }.filter { it.isNotEmpty() }.ifEmpty { null }
        } catch (_: Exception) { null }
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

    // ---------- NetGate-gated fetchers ----------
    // مدد الصلاحية (TTL) وفق docs/URTV_COMPARISON.md
    private const val WEATHER_DISPLAY_TTL = 3 * 60 * 60 * 1000L     // عرض المخزن حتى 3 ساعات
    private const val WEATHER_FETCH_GAP = 30 * 60 * 1000L          // جلب كل 30 دقيقة
    private const val PRAYER_DISPLAY_TTL = 24 * 60 * 60 * 1000L    // عرض يومي
    private const val PRAYER_FETCH_GAP = 20 * 60 * 60 * 1000L      // جلب مرة يومياً
    private const val MARKETS_TTL = 48 * 3600 * 1000L             // 48 ساعة للأسواق والفوركس
    private const val MARKETS_FETCH_GAP = 6 * 60 * 60 * 1000L     // حد أدنى بين الجلبتين
    private const val MATCHES_FETCH_GAP = 30 * 60 * 1000L         // المباريات كل 30 دقيقة
    private const val NEWS_FETCH_GAP = 30 * 60 * 1000L            // الأخبار كل 30 دقيقة

    // ثوابت العملات المربوطة (عدد وحدة العملة لكل دولار أمريكي)
    private val FX_PEGS = linkedMapOf(
        "SAR" to 3.75,     // الريال السعودي
        "AED" to 3.6725,   // الدرهم الإماراتي
        "JOD" to 0.709,    // الدينار الأردني
        "QAR" to 3.64,     // الريال القطري
        "BHD" to 0.376,    // الدينار البحريني
        "OMR" to 0.3845    // الريال العماني
    )

    // حالة الشاشة الحقيقية عبر PowerManager.isInteractive()
    private fun isDisplayOn(context: Context): Boolean {
        return try {
            val pm = context.getSystemService(Context.POWER_SERVICE) as? PowerManager
            pm?.isInteractive ?: true
        } catch (_: Exception) { true }
    }

    private suspend fun gateDue(cacheKey: String, minGapMs: Long): Boolean {
        val ctx = appContext ?: return false
        return try {
            val last = ctx.liveDataStore.data.first()[longPreferencesKey("${cacheKey}_ts")] ?: 0L
            NetGate.due(
                homeInFront = true,
                displayOn = isDisplayOn(ctx),
                lastFetchAt = last,
                minGapMs = minGapMs,
                now = System.currentTimeMillis()
            )
        } catch (_: Exception) { true }
    }

    // ملاحظة: لا نكتب _ts عند الفشل؛ يُسجَّل وقت الجلب عند النجاح فقط داخل cacheString
    // حتى لا يُحجب الجلب لبقية المهلة عند أول محاولة فاشلة.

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
    ): Map<String, String>? = withContext(Dispatchers.IO) {
        val local = PrayerMath.compute(lat, lon, timeZoneId)
        // مفتاح التخزين يتضمن التاريخ والمنطقة الزمنية لإعادة الحساب يومياً
        val dateKey = SimpleDateFormat("yyyy-MM-dd", Locale.US).apply {
            timeZone = TimeZone.getTimeZone(timeZoneId)
        }.format(Date())
        val cacheKey = "prayer_${lat}_${lon}_${dateKey}_${timeZoneId}"
        readCachedString(cacheKey, PRAYER_DISPLAY_TTL)?.let { cached ->
            try { return@withContext parseTimingsJson(cached) } catch (_: Exception) {}
        }
        if (gateDue(cacheKey, PRAYER_FETCH_GAP)) {
            val url = "https://api.aladhan.com/v1/timings?latitude=$lat&longitude=$lon&method=4"
            val raw = httpGet(url)
            if (raw != null) {
                cacheString(cacheKey, raw)
                parseTimingsJson(raw)?.let { return@withContext it }
            }
        }
        local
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
    suspend fun fetchWeather(lat: Double, lon: Double): WeatherDetail? = withContext(Dispatchers.IO) {
        val cacheKey = "weather_${lat}_${lon}"
        readCachedString(cacheKey, WEATHER_DISPLAY_TTL)?.let { cached ->
            try { return@withContext parseWeatherJson(cached) } catch (_: Exception) {}
        }
        if (gateDue(cacheKey, WEATHER_FETCH_GAP)) {
            val url = "https://api.open-meteo.com/v1/forecast?latitude=$lat&longitude=$lon" +
                    "&current=temperature_2m,relative_humidity_2m,apparent_temperature,weather_code,wind_speed_10m" +
                    "&hourly=temperature_2m,precipitation_probability,weather_code" +
                    "&daily=weather_code,temperature_2m_max,temperature_2m_min,precipitation_probability_max" +
                    "&timezone=auto"
            val raw = httpGet(url)
            if (raw != null) {
                cacheString(cacheKey, raw)
                parseWeatherJson(raw)?.let { return@withContext it }
            }
        }
        readStale(cacheKey)?.let { cached -> try { return@withContext parseWeatherJson(cached) } catch (_: Exception) {} }
        null
    }

    private fun parseWeatherJson(raw: String): WeatherDetail? {
        val o = JSONObject(raw)
        val cur = o.optJSONObject("current") ?: return null
        val temp = cur.optString("temperature_2m")
        val hum = cur.optString("relative_humidity_2m")
        val wind = cur.optString("wind_speed_10m")
        val feels = cur.optString("apparent_temperature")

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
            currentTemp = "$temp°",
            feelsLike = "$feels°",
            humidity = "$hum%",
            wind = "$wind",
            hourly = hourly,
            daily = daily,
            precipitationProbability = currentProb
        )
    }

    // ================= المباريات الحية (ESPN + TheSportsDB) =================
    // الروابط مأخوذة من assets/saudi-tv.html (CONFIG.sportsKey=123، ESPN_SITE، espnStandingsUrl)
    private const val ESPN_SITE = "https://site.api.espn.com/apis/site/v2/sports/soccer/"
    private const val ESPN_STANDINGS = "https://site.api.espn.com/apis/v2/sports/soccer/"
    private const val TSDB_API = "https://www.thesportsdb.com/api/v1/json/123/"

    // الدوريات التي تُجلب مبارياتها الحية
    private val LIVE_LEAGUES = listOf("ksa.1", "eng.1", "esp.1", "ita.1", "ger.1", "fra.1")

    suspend fun fetchEspnScoreboard(): List<EspnMatch> = withContext(Dispatchers.IO) {
        readCachedString("espn_scoreboard", CACHE_TTL_MS)?.let { cached ->
            try { return@withContext parseEspnMatchArray(cached) } catch (_: Exception) {}
        }
        if (gateDue("espn_scoreboard", MATCHES_FETCH_GAP)) {
            val matches = mutableListOf<EspnMatch>()
            for (league in LIVE_LEAGUES) {
                val raw = httpGet(ESPN_SITE + league + "/scoreboard") ?: continue
                matches += parseEspnScoreboard(raw, league)
            }
            if (matches.isNotEmpty()) {
                val arr = JSONArray()
                matches.forEach { m -> arr.put(espnMatchToJson(m)) }
                cacheString("espn_scoreboard", arr.toString())
                return@withContext matches
            }
        }
        readStale("espn_scoreboard")?.let { cached -> try { return@withContext parseEspnMatchArray(cached) } catch (_: Exception) {} }
        emptyList()
    }

    private fun espnMatchToJson(m: EspnMatch): JSONObject = JSONObject()
        .put("league", m.league)
        .put("homeTeam", m.homeTeam)
        .put("awayTeam", m.awayTeam)
        .put("homeScore", m.homeScore ?: JSONObject.NULL)
        .put("awayScore", m.awayScore ?: JSONObject.NULL)
        .put("status", m.status)
        .put("utcDate", m.utcDate ?: JSONObject.NULL)
        .put("channel", m.channel ?: JSONObject.NULL)
        .put("commentator", m.commentator ?: JSONObject.NULL)

    private fun parseEspnMatchArray(raw: String): List<EspnMatch> {
        val out = mutableListOf<EspnMatch>()
        try {
            val arr = JSONArray(raw)
            for (i in 0 until arr.length()) {
                val o = arr.optJSONObject(i) ?: continue
                out.add(
                    EspnMatch(
                        league = o.optString("league"),
                        homeTeam = o.optString("homeTeam"),
                        awayTeam = o.optString("awayTeam"),
                        homeScore = o.optString("homeScore").ifBlank { null },
                        awayScore = o.optString("awayScore").ifBlank { null },
                        status = o.optString("status").ifBlank { "Not Started" },
                        utcDate = o.optString("utcDate").ifBlank { null },
                        channel = o.optString("channel").ifBlank { null },
                        commentator = o.optString("commentator").ifBlank { null }
                    )
                )
            }
        } catch (_: Exception) {}
        return out
    }

    private fun parseEspnScoreboard(raw: String, league: String): List<EspnMatch> {
        val out = mutableListOf<EspnMatch>()
        try {
            val events = JSONObject(raw).optJSONArray("events") ?: return out
            for (i in 0 until events.length()) {
                val ev = events.optJSONObject(i) ?: continue
                val comp = ev.optJSONObject("competitions")?.optJSONObject("0") ?: continue
                val competitors = comp.optJSONArray("competitors") ?: continue
                var home: JSONObject? = null
                var away: JSONObject? = null
                for (j in 0 until competitors.length()) {
                    val c = competitors.optJSONObject(j) ?: continue
                    when (c.optString("homeAway")) {
                        "home" -> home = c
                        "away" -> away = c
                    }
                }
                val h = home ?: continue
                val a = away ?: continue
                val homeName = h.optJSONObject("team")?.optString("displayName") ?: ""
                val awayName = a.optJSONObject("team")?.optString("displayName") ?: ""
                if (homeName.isBlank() || awayName.isBlank()) continue
                val hs = h.optString("score").ifBlank { null }
                val as_ = a.optString("score").ifBlank { null }
                val typeObj = ev.optJSONObject("status")?.optJSONObject("type")
                val status = typeObj?.optString("name")?.ifBlank { typeObj.optString("detail") } ?: "Not Started"
                // القناة الناقلة والمعلّق (إن توفرا في بيانات ESPN)
                var channel: String? = null
                runCatching {
                    val broadcasts = comp.optJSONArray("broadcasts")
                    if (broadcasts != null && broadcasts.length() > 0) {
                        val names = broadcasts.optJSONObject(0)?.optJSONArray("names")
                        if (names != null && names.length() > 0) {
                            channel = names.optString(0).ifBlank { null }
                        }
                    }
                }
                var commentator: String? = null
                runCatching {
                    val commentary = comp.optJSONObject("commentary")
                    commentator = commentary?.optString("displayName")?.ifBlank { null }
                        ?: ev.optJSONObject("commentary")?.optString("displayName")?.ifBlank { null }
                }
                out.add(
                    EspnMatch(
                        league = league,
                        homeTeam = arabicTeamName(homeName),
                        awayTeam = arabicTeamName(awayName),
                        homeScore = hs,
                        awayScore = as_,
                        status = status.ifBlank { "Not Started" },
                        utcDate = ev.optString("date").ifBlank { null },
                        channel = channel,
                        commentator = commentator
                    )
                )
            }
        } catch (_: Exception) {}
        return out
    }

    // ----- جدول الترتيب: ESPN standings (مع بديل TheSportsDB lookuptable) -----
    suspend fun fetchEspnStandings(): List<EspnStanding> = withContext(Dispatchers.IO) {
        readCachedString("espn_standings", CACHE_TTL_MS)?.let { cached ->
            try { return@withContext parseStandingArray(cached) } catch (_: Exception) {}
        }
        if (gateDue("espn_standings", MATCHES_FETCH_GAP)) {
            val rows = loadStandingsForLeague("ksa.1")
            if (rows.isNotEmpty()) {
                val arr = JSONArray()
                rows.forEach { r -> arr.put(standingToJson(r)) }
                cacheString("espn_standings", arr.toString())
                return@withContext rows
            }
        }
        readStale("espn_standings")?.let { cached -> try { return@withContext parseStandingArray(cached) } catch (_: Exception) {} }
        emptyList()
    }

    private suspend fun loadStandingsForLeague(league: String): List<EspnStanding> {
        val raw = httpGet(ESPN_STANDINGS + league + "/standings")
        val rows = if (raw != null) parseEspnStandings(raw) else emptyList()
        if (rows.isNotEmpty()) return rows
        // بديل TheSportsDB: 4335 = دوري روشن السعودي، 4328 = الدوري الإنجليزي
        val tsdbId = if (league == "ksa.1") "4335" else "4328"
        val raw2 = httpGet(TSDB_API + "lookuptable.php?l=$tsdbId&s=${currentSeason()}")
        return if (raw2 != null) parseTsdbStandings(raw2) else emptyList()
    }

    private fun standingToJson(s: EspnStanding): JSONObject = JSONObject()
        .put("position", s.position)
        .put("team", s.team)
        .put("played", s.played)
        .put("won", s.won)
        .put("drawn", s.drawn)
        .put("lost", s.lost)
        .put("points", s.points)
        .put("league", s.league)
        .put("gf", s.gf)
        .put("ga", s.ga)
        .put("gd", s.gd)

    private fun parseStandingArray(raw: String): List<EspnStanding> {
        val out = mutableListOf<EspnStanding>()
        try {
            val arr = JSONArray(raw)
            for (i in 0 until arr.length()) {
                val o = arr.optJSONObject(i) ?: continue
                out.add(
                    EspnStanding(
                        position = o.optInt("position", i + 1),
                        team = o.optString("team"),
                        played = o.optInt("played"),
                        won = o.optInt("won"),
                        drawn = o.optInt("drawn"),
                        lost = o.optInt("lost"),
                        points = o.optInt("points"),
                        league = o.optString("league"),
                        gf = o.optInt("gf"),
                        ga = o.optInt("ga"),
                        gd = o.optInt("gd")
                    )
                )
            }
        } catch (_: Exception) {}
        return out
    }

    private fun parseEspnStandings(raw: String): List<EspnStanding> {
        val out = mutableListOf<EspnStanding>()
        try {
            val root = JSONObject(raw)
            val groups = mutableListOf<JSONArray>()
            val children = root.optJSONArray("children")
            if (children != null) {
                for (i in 0 until children.length()) {
                    val entries = children.optJSONObject(i)?.optJSONObject("standings")?.optJSONArray("entries")
                    if (entries != null && entries.length() > 0) groups.add(entries)
                }
            }
            val own = root.optJSONObject("standings")?.optJSONArray("entries")
            if (groups.isEmpty() && own != null && own.length() > 0) groups.add(own)
            for (entries in groups) {
                for (i in 0 until entries.length()) {
                    val e = entries.optJSONObject(i) ?: continue
                    val team = e.optJSONObject("team")
                    val name = team?.optString("displayName")?.ifBlank { team?.optString("name") } ?: ""
                    if (name.isBlank()) continue
                    val st = mutableMapOf<String, Double>()
                    val stats = e.optJSONArray("stats")
                    if (stats != null) {
                        for (k in 0 until stats.length()) {
                            val s = stats.optJSONObject(k) ?: continue
                            val key = s.optString("name")
                            val v = if (!s.isNull("value")) s.optDouble("value")
                            else s.optString("displayValue").toDoubleOrNull() ?: Double.NaN
                            st[key] = v
                        }
                    }
                    fun num(k: String): Int {
                        val d = st[k]
                        return if (d == null || d.isNaN()) 0 else d.toInt()
                    }
                    val rank = num("rank")
                    if (rank <= 0) continue
                    out.add(
                        EspnStanding(
                            position = rank,
                            team = arabicTeamName(name),
                            played = num("gamesPlayed"),
                            won = num("wins"),
                            drawn = num("ties"),
                            lost = num("losses"),
                            points = num("points"),
                            league = "",
                            gf = num("pointsFor"),
                            ga = num("pointsAgainst"),
                            gd = num("pointDifferential")
                        )
                    )
                }
            }
        } catch (_: Exception) {}
        return out
    }

    private fun parseTsdbStandings(raw: String): List<EspnStanding> {
        val out = mutableListOf<EspnStanding>()
        try {
            val arr = JSONObject(raw).optJSONArray("table") ?: return out
            for (i in 0 until arr.length()) {
                val e = arr.optJSONObject(i) ?: continue
                val name = e.optString("strTeam")
                if (name.isBlank()) continue
                out.add(
                    EspnStanding(
                        position = e.optInt("intRank", i + 1),
                        team = arabicTeamName(name),
                        played = e.optInt("intPlayed"),
                        won = e.optInt("intWin"),
                        drawn = e.optInt("intDraw"),
                        lost = e.optInt("intLoss"),
                        points = e.optInt("intPoints"),
                        league = e.optString("strLeague"),
                        gf = e.optInt("intGoalsFor"),
                        ga = e.optInt("intGoalsAgainst"),
                        gd = e.optInt("intGoalDiff")
                    )
                )
            }
        } catch (_: Exception) {}
        return out
    }

    private fun currentSeason(): String {
        val cal = Calendar.getInstance()
        val year = cal.get(Calendar.YEAR)
        val month = cal.get(Calendar.MONTH) // 0-based
        val startYear = if (month >= 6) year else year - 1
        return "$startYear-${startYear + 1}"
    }

    // ---------- تعريب أسماء الأندية والمنتخبات (assets/sports/*.json) ----------
    private val teamArMap: Map<String, String> by lazy { loadTeamArMap() }
    private val nationalTeamIdMap: Map<String, String> by lazy { loadNationalTeams() }

    private fun loadTeamArMap(): Map<String, String> {
        val out = linkedMapOf<String, String>()
        val ctx = appContext ?: return out
        try {
            val txt = ctx.assets.open("sports/teams-ar.json").bufferedReader().use { it.readText() }
            val o = JSONObject(txt)
            o.keys().forEach { k -> out[k] = o.optString(k) }
        } catch (_: Exception) {}
        try {
            val txt2 = ctx.assets.open("sports/teams-ar-europe.json").bufferedReader().use { it.readText() }
            val root = JSONObject(txt2)
            root.keys().forEach { cc ->
                val m = root.optJSONObject(cc) ?: return@forEach
                m.keys().forEach { k -> if (!out.containsKey(k)) out[k] = m.optString(k) }
            }
        } catch (_: Exception) {}
        return out
    }

    private fun loadNationalTeams(): Map<String, String> {
        val out = linkedMapOf<String, String>()
        val ctx = appContext ?: return out
        try {
            val txt = ctx.assets.open("sports/national-teams.json").bufferedReader().use { it.readText() }
            val arr = JSONArray(txt)
            for (i in 0 until arr.length()) {
                val pair = arr.optJSONArray(i) ?: continue
                val id = pair.optString(0)
                val name = pair.optString(1)
                if (id.isNotBlank() && name.isNotBlank()) out[id] = name
            }
        } catch (_: Exception) {}
        return out
    }

    fun arabicTeamName(en: String): String {
        val name = en.trim()
        if (name.isBlank()) return name
        // معرّف رقمي (TheSportsDB) -> اسم إنجليزي -> عربي
        if (name.all { it.isDigit() }) {
            nationalTeamIdMap[name]?.let { en2 -> teamArMap[en2]?.let { return it } }
        }
        teamArMap[name]?.let { return it }
        val norm = name.lowercase().replace(Regex("[^a-z0-9]"), "")
        if (norm.isNotBlank()) {
            teamArMap.entries.firstOrNull { it.key.lowercase().replace(Regex("[^a-z0-9]"), "") == norm }?.let { return it.value }
        }
        return name
    }

    // ================= الأخبار (3 فئات + مصادر مخصصة) =================
    data class NewsSource(val id: String, val name: String, val url: String)

    private fun gnSearch(q: String, days: Int = 2): String =
        "https://news.google.com/rss/search?q=" + URLEncoder.encode("$q when:${days}d", "UTF-8") + "&hl=ar&gl=SA&ceid=SA:ar"

    private fun gnCC(q: String, cc: String, days: Int = 2): String =
        "https://news.google.com/rss/search?q=" + URLEncoder.encode("$q when:${days}d", "UTF-8") + "&hl=ar&gl=$cc&ceid=$cc:ar"

    // أخبار الدولة المختارة (COUNTRY_NEWS من assets/saudi-tv.html)
    fun countryNewsSources(cc: String): List<NewsSource> = when (cc.uppercase()) {
        "SA" -> listOf(
            NewsSource("aawsat", "الشرق الأوسط", "https://aawsat.com/feed"),
            NewsSource("okaz", "عكاظ", "https://www.okaz.com.sa/rssFeed/1"),
            NewsSource("sabq", "سبق", gnSearch("site:sabq.org")),
            NewsSource("spa", "واس", gnSearch("site:spa.gov.sa")),
            NewsSource("alarabiya", "العربية", gnSearch("site:alarabiya.net")),
            NewsSource("alriyadh", "الرياض", gnSearch("site:alriyadh.com")),
            NewsSource("alwatan", "الوطن", "https://www.alwatan.com.sa/rssFeed/1"),
            NewsSource("bbc", "بي بي سي عربي", "https://feeds.bbci.co.uk/arabic/rss.xml"),
            NewsSource("google", "أخبار السعودية", "https://news.google.com/rss?hl=ar&gl=SA&ceid=SA:ar")
        )
        "EG" -> listOf(
            NewsSource("ahram", "الأهرام", gnCC("site:ahram.org.eg", "EG")),
            NewsSource("youm7", "اليوم السابع", gnCC("site:youm7.com", "EG")),
            NewsSource("almasryalyoum", "المصري اليوم", "https://www.almasryalyoum.com/rss/rssfeed"),
            NewsSource("masrawy", "مصراوي", gnCC("site:masrawy.com", "EG")),
            NewsSource("shorouk", "الشروق", gnCC("site:shorouknews.com", "EG"))
        )
        "AE" -> listOf(
            NewsSource("albayan", "البيان", gnCC("site:albayan.ae", "AE")),
            NewsSource("emaratalyoum", "الإمارات اليوم", gnCC("site:emaratalyoum.com", "AE")),
            NewsSource("alkhaleej", "الخليج", gnCC("site:alkhaleej.ae", "AE")),
            NewsSource("wam", "وام", gnCC("site:wam.ae", "AE"))
        )
        "KW" -> listOf(
            NewsSource("alrai", "الراي", "https://www.alraimedia.com/rssFeed/0"),
            NewsSource("alanba", "الأنباء", gnCC("site:alanba.com.kw", "KW")),
            NewsSource("kuna", "كونا", gnCC("site:kuna.net.kw", "KW")),
            NewsSource("aljarida", "الجريدة", "https://www.aljarida.com/rssFeed/1"),
            NewsSource("alqabas", "القبس", gnCC("site:alqabas.com", "KW"))
        )
        "QA" -> listOf(
            NewsSource("alsharq", "الشرق", "https://al-sharq.com/rss/latestNews"),
            NewsSource("alraya", "الراية", "https://www.raya.com/rssFeed/0"),
            NewsSource("alwatan", "الوطن", "https://www.al-watan.com/rssFeed/0"),
            NewsSource("qna", "قنا", gnCC("site:qna.org.qa", "QA"))
        )
        "BH" -> listOf(
            NewsSource("alayam", "الأيام", gnCC("site:alayam.com", "BH")),
            NewsSource("alwatan", "الوطن", gnCC("site:alwatannews.net", "BH")),
            NewsSource("akhbaralkhaleej", "أخبار الخليج", gnCC("site:akhbar-alkhaleej.com", "BH"))
        )
        "OM" -> listOf(
            NewsSource("omandaily", "جريدة عمان", "https://www.omandaily.om/rssFeed/0"),
            NewsSource("alroya", "الرؤية", "https://alroya.om/rss"),
            NewsSource("atheer", "أثير", gnCC("site:atheer.om", "OM", 3))
        )
        "JO" -> listOf(
            NewsSource("alrai", "الرأي", gnCC("site:alrai.com", "JO")),
            NewsSource("alghad", "الغد", gnCC("site:alghad.com", "JO")),
            NewsSource("ammon", "عمون", gnCC("site:ammonnews.net", "JO")),
            NewsSource("roya", "رؤيا", gnCC("site:royanews.tv", "JO")),
            NewsSource("petra", "بترا", gnCC("site:petra.gov.jo", "JO"))
        )
        "IQ" -> listOf(
            NewsSource("alsumaria", "السومرية", gnCC("site:alsumaria.tv", "IQ")),
            NewsSource("shafaq", "شفق نيوز", "https://shafaq.com/ar?rss=1"),
            NewsSource("baghdadtoday", "بغداد اليوم", "https://baghdadtoday.news/rss"),
            NewsSource("alsabaah", "الصباح", gnCC("site:alsabaah.iq", "IQ"))
        )
        "LB" -> listOf(
            NewsSource("annahar", "النهار", gnCC("site:annahar.com", "LB")),
            NewsSource("almodon", "المدن", "https://www.almodon.com/rss"),
            NewsSource("lbci", "LBCI", "https://www.lbcgroup.tv/Rss/News/ar"),
            NewsSource("alakhbar", "الأخبار", gnCC("site:al-akhbar.com", "LB"))
        )
        "SY" -> listOf(
            NewsSource("sana", "سانا", "https://sana.sy/feed/"),
            NewsSource("enabbaladi", "عنب بلدي", gnCC("site:enabbaladi.net", "SY", 3)),
            NewsSource("syriatv", "تلفزيون سوريا", gnCC("site:syria.tv", "SY")),
            NewsSource("alwatan", "الوطن", "https://alwatan.sy/feed")
        )
        "PS" -> listOf(
            NewsSource("wafa", "وفا", gnCC("site:wafa.ps", "PS")),
            NewsSource("maan", "معا", gnCC("site:maannews.net", "PS")),
            NewsSource("alquds", "القدس", "https://www.alquds.com/feed"),
            NewsSource("arab48", "عرب 48", gnCC("site:arab48.com", "PS")),
            NewsSource("palinfo", "المركز الفلسطيني للإعلام", "https://palinfo.com/feed/")
        )
        "YE" -> listOf(
            NewsSource("almasdar", "المصدر أونلاين", gnCC("site:almasdaronline.com", "YE", 3)),
            NewsSource("yemenmonitor", "يمن مونيتور", "https://www.yemenmonitor.com/feed")
        )
        "SD" -> listOf(
            NewsSource("altaghyeer", "التغيير", "https://www.altaghyeer.info/ar/feed/"),
            NewsSource("sudantribune", "سودان تربيون", gnCC("site:sudantribune.net", "SD", 3))
        )
        "LY" -> listOf(
            NewsSource("alwasat", "بوابة الوسط", gnCC("site:alwasat.ly", "LY")),
            NewsSource("eanlibya", "عين ليبيا", "https://www.eanlibya.com/feed/"),
            NewsSource("almarsad", "المرصد", "https://almarsad.co/feed/")
        )
        "TN" -> listOf(
            NewsSource("mosaique", "موزاييك", "https://www.mosaiquefm.net/ar/rss"),
            NewsSource("assabah", "الصباح نيوز", gnCC("site:assabahnews.tn", "TN")),
            NewsSource("alchourouk", "الشروق", "https://www.alchourouk.com/rss"),
            NewsSource("tap", "وات", gnCC("site:tap.info.tn", "TN"))
        )
        "DZ" -> listOf(
            NewsSource("echorouk", "الشروق", "https://www.echoroukonline.com/feed"),
            NewsSource("ennahar", "النهار", "https://www.ennaharonline.com/feed/"),
            NewsSource("elkhabar", "الخبر", gnCC("site:elkhabar.com", "DZ")),
            NewsSource("aps", "واج", gnCC("site:aps.dz", "DZ"))
        )
        "MA" -> listOf(
            NewsSource("hespress", "هسبريس", "https://www.hespress.com/feed"),
            NewsSource("alyaoum24", "اليوم 24", "https://alyaoum24.com/feed"),
            NewsSource("hibapress", "هبة بريس", gnCC("site:hibapress.com", "MA")),
            NewsSource("le360", "لو360", gnCC("site:ar.le360.ma", "MA"))
        )
        else -> listOf(
            NewsSource("google", "أخبار $cc", gnCC("\"$cc\"", cc.ifBlank { "PS" }, 1)),
            NewsSource("bing", "بينج", "https://www.bing.com/news/search?q=" + URLEncoder.encode(cc.ifBlank { "PS" }, "UTF-8") + "&format=rss&mkt=ar-" + cc.ifBlank { "PS" })
        )
    }

    // أخبار التقنية والذكاء الاصطناعي
    val TECH_NEWS_SOURCES: List<NewsSource> = listOf(
        NewsSource("techwd", "عالم التقنية", "https://www.tech-wd.com/wd/feed/"),
        NewsSource("aitnews", "البوابة العربية للأخبار التقنية", gnSearch("site:aitnews.com", 3)),
        NewsSource("aawsat", "الشرق الأوسط", gnSearch("site:aawsat.com الذكاء الاصطناعي OR تقنية OR التقنية", 3)),
        NewsSource("bbc", "بي بي سي عربي", gnSearch("site:bbc.com/arabic", 7)),
        NewsSource("argaam", "أرقام", gnSearch("site:argaam.com الذكاء الاصطناعي OR تقنية OR التقنية", 7)),
        NewsSource("google", "أخبار التقنية", gnSearch("الذكاء الاصطناعي OR التقنية"))
    )

    // أخبار العالم
    val WORLD_NEWS_SOURCES: List<NewsSource> = listOf(
        NewsSource("alarabiya", "العربية", gnSearch("site:alarabiya.net")),
        NewsSource("skynews", "سكاي نيوز عربية", "https://www.skynewsarabia.com/rss"),
        NewsSource("bbc", "بي بي سي عربي", "https://feeds.bbci.co.uk/arabic/rss.xml"),
        NewsSource("aawsat", "الشرق الأوسط", "https://aawsat.com/feed"),
        NewsSource("aljazeera", "الجزيرة", "https://www.aljazeera.net/aljazeerarss/a7c186be-1baa-4bd4-9d80-a84db769f779/73d0e1b4-532f-45ef-b135-bfdff8b8cab9"),
        NewsSource("france24", "فرانس 24", "https://www.france24.com/ar/rss"),
        NewsSource("google", "أخبار العالم", "https://news.google.com/rss/headlines/section/topic/WORLD?hl=ar&gl=SA&ceid=SA:ar")
    )

    fun newsSourcesFor(country: String, category: String): List<NewsSource> = when (category) {
        "tech" -> TECH_NEWS_SOURCES
        "world" -> WORLD_NEWS_SOURCES
        else -> countryNewsSources(country)
    }

    private fun buildNewsSources(country: String, category: String, customSources: List<String>, enabledIds: Set<String>): List<NewsSource> {
        val base = newsSourcesFor(country, category)
        val filtered = if (enabledIds.isEmpty()) base else base.filter { it.id in enabledIds }
        val customs = customSources.mapIndexed { i, u -> NewsSource("custom$i", "مصدر مخصص", u) }
        return filtered + customs
    }

    suspend fun fetchNews(
        country: String,
        category: String = "country",
        customSources: List<String> = emptyList(),
        enabledIds: Set<String> = emptySet()
    ): List<NewsArticle> = withContext(Dispatchers.IO) {
        val sources = buildNewsSources(country, category, customSources, enabledIds)
        val cacheKey = "news_${category}_$country"
        readCachedString(cacheKey)?.let { cached ->
            try { return@withContext parseArticleArray(cached) } catch (_: Exception) {}
        }
        if (gateDue(cacheKey, NEWS_FETCH_GAP)) {
            val articles = mutableListOf<NewsArticle>()
            for (s in sources) {
                val raw = httpGet(s.url) ?: continue
                articles += parseRss(raw, s.name)
            }
            if (articles.isNotEmpty()) {
                val arr = JSONArray()
                articles.forEach { a -> arr.put(articleToJson(a)) }
                cacheString(cacheKey, arr.toString())
                return@withContext articles
            }
        }
        readStale(cacheKey)?.let { cached -> try { return@withContext parseArticleArray(cached) } catch (_: Exception) {} }
        emptyList()
    }

    private fun articleToJson(a: NewsArticle): JSONObject = JSONObject()
        .put("source", a.source)
        .put("title", a.title)
        .put("link", a.link)
        .put("description", a.description)
        .put("pubDate", a.pubDate)

    private fun parseArticleArray(raw: String): List<NewsArticle> {
        val out = mutableListOf<NewsArticle>()
        try {
            val arr = JSONArray(raw)
            for (i in 0 until arr.length()) {
                val o = arr.optJSONObject(i) ?: continue
                out.add(
                    NewsArticle(
                        source = o.optString("source"),
                        title = o.optString("title"),
                        link = o.optString("link"),
                        description = o.optString("description"),
                        pubDate = o.optString("pubDate")
                    )
                )
            }
        } catch (_: Exception) {}
        return out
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

    // ----- الأسواق والفوركس: Yahoo Finance + open.er-api.com (48 ساعة) + FX_PEGS -----

    // ----- Yahoo Finance chart (مع بديلي فك الحجب) -----
    private data class YahooQuote(val price: Double, val prev: Double)

    private fun parseYahooChart(raw: String?): YahooQuote? {
        if (raw.isNullOrBlank()) return null
        return try {
            val root = JSONObject(raw)
            val result = root.optJSONObject("chart")?.optJSONArray("result") ?: return null
            if (result.length() == 0) return null
            val node = result.optJSONObject(0) ?: return null
            val meta = node.optJSONObject("meta")
            var price = meta?.optDouble("regularMarketPrice", Double.NaN) ?: Double.NaN
            var prev = meta?.optDouble("chartPreviousClose", Double.NaN) ?: Double.NaN
            val closes = node.optJSONObject("indicators")
                ?.optJSONArray("quote")?.optJSONObject(0)?.optJSONArray("close")
            if (closes != null && closes.length() > 0) {
                if (price.isNaN()) price = closes.optDouble(closes.length() - 1, Double.NaN)
                if (prev.isNaN() && closes.length() > 1) prev = closes.optDouble(closes.length() - 2, Double.NaN)
            }
            if (price.isNaN() || price <= 0.0) null else YahooQuote(price, if (prev.isNaN()) price else prev)
        } catch (_: Exception) {
            null
        }
    }

    private suspend fun fetchYahooChart(sym: String): YahooQuote? = withContext(Dispatchers.IO) {
        val target = "https://query1.finance.yahoo.com/v8/finance/chart/$sym?interval=1d&range=5d"
        val encoded = URLEncoder.encode(target, "UTF-8")
        // المصدر الأساسي ثم بديلي فك الحجب عند الفشل
        val sources = listOf(
            target to false,
            "https://api.allorigins.win/get?url=$encoded" to true,
            "https://corsproxy.io/?url=$encoded" to false
        )
        for ((src, wrapped) in sources) {
            val raw = httpGet(src) ?: continue
            val payload = if (wrapped) {
                runCatching { JSONObject(raw).optString("contents") }.getOrNull()
            } else raw
            val quote = parseYahooChart(payload)
            if (quote != null) return@withContext quote
        }
        null
    }

    // بناء بيانات الفوركس الحية: er-api للعملات + Yahoo للمعادن/الطاقة/المؤشرات/الأزواج
    private suspend fun buildForexJsonLive(): JSONObject {
        val rates = JSONObject()
        val prev = JSONObject()

        // العملات (عدد الوحدة لكل دولار أمريكي) من open.er-api.com
        httpGet("https://open.er-api.com/v6/latest/USD")?.let { raw ->
            try {
                val r = JSONObject(raw).optJSONObject("rates") ?: return@let
                r.keys().forEach { k -> rates.put(k.uppercase(), r.optDouble(k)) }
            } catch (_: Exception) {}
        }

        // المعادن والطاقة والمؤشرات
        listOf(
            "GC=F" to "GC=F", "SI=F" to "SI=F", "BZ=F" to "BZ=F",
            "^TASI.SR" to "^TASI.SR", "^GSPC" to "^GSPC",
            "^IXIC" to "^IXIC", "^DJI" to "^DJI"
        ).forEach { (sym, key) ->
            fetchYahooChart(sym)?.let { q ->
                rates.put(key, q.price)
                prev.put(key, q.prev)
            }
        }

        // أزواج العملات عبر Yahoo (EURUSD=X = دولار لكل يورو، SAR=X/ILS=X = وحدة لكل دولار)
        fetchYahooChart("EURUSD=X")?.let { if (it.price > 0.0) rates.put("EUR", 1.0 / it.price) }
        fetchYahooChart("SAR=X")?.let { if (it.price > 0.0) rates.put("SAR", it.price) }
        fetchYahooChart("ILS=X")?.let { if (it.price > 0.0) rates.put("ILS", it.price) }
        // العملات الناقصة لإكمال جميع أزواج الشيكل (ILS) — XXX=X = وحدة لكل دولار
        fetchYahooChart("JOD=X")?.let { if (it.price > 0.0) rates.put("JOD", it.price) }
        fetchYahooChart("GBPUSD=X")?.let { if (it.price > 0.0) rates.put("GBP", 1.0 / it.price) }
        fetchYahooChart("AED=X")?.let { if (it.price > 0.0) rates.put("AED", it.price) }
        fetchYahooChart("EGP=X")?.let { if (it.price > 0.0) rates.put("EGP", it.price) }
        fetchYahooChart("KWD=X")?.let { if (it.price > 0.0) rates.put("KWD", it.price) }
        fetchYahooChart("TRY=X")?.let { if (it.price > 0.0) rates.put("TRY", it.price) }

        val out = JSONObject()
        out.put("rates", rates)
        out.put("prev", prev)
        return out
    }

    suspend fun fetchForex(): Map<String, Pair<Double, Boolean>> = withContext(Dispatchers.IO) {
        readCachedString("forex_v2", MARKETS_TTL)?.let { cached ->
            try { return@withContext parseForex(cached) } catch (_: Exception) {}
        }
        // تهيئة forex_v2 من البيانات المخزّنة سابقاً تحت المفتاح القديم forex (لإظهار أزواج ILS فوراً)
        readStale("forex")?.let { legacy ->
            cacheString("forex_v2", legacy)
            try { return@withContext parseForex(legacy) } catch (_: Exception) {}
        }
        if (gateDue("forex_v2", MARKETS_FETCH_GAP)) {
            val combined = buildForexJsonLive()
            val ratesObj = combined.optJSONObject("rates")
            if (ratesObj != null && ratesObj.length() > 0) {
                cacheString("forex_v2", combined.toString())
                return@withContext parseForex(combined.toString())
            }
        }
        readStale("forex_v2")?.let { cached -> try { return@withContext parseForex(cached) } catch (_: Exception) {} }
        emptyMap()
    }

    private fun parseForex(raw: String): Map<String, Pair<Double, Boolean>> {
        val out = linkedMapOf<String, Pair<Double, Boolean>>()
        try {
            val root = JSONObject(raw)
            val rates = root.optJSONObject("rates") ?: root.optJSONObject("usd") ?: root
            val prev = root.optJSONObject("prev")
            val usd = rates.keys().asSequence().associate { it.uppercase() to rates.optDouble(it) }

            fun perUsd(code: String): Double? = usd[code]?.takeIf { it > 0.0 }
            fun usdPer(code: String): Double? = usd[code]?.takeIf { it > 0.0 }?.let { 1.0 / it }
            fun isUpOf(sym: String, price: Double): Boolean {
                val p = prev?.optDouble(sym, Double.NaN) ?: Double.NaN
                return if (p.isNaN()) true else price >= p
            }

            // أزواج العملات (لا بيانات تغيّر متاحة → افتراضياً للأعلى)
            usdPer("EUR")?.let { out["EUR/USD"] = it to true }
            usdPer("GBP")?.let { out["GBP/USD"] = it to true }
            perUsd("JPY")?.let { out["USD/JPY"] = it to true }
            perUsd("CHF")?.let { out["USD/CHF"] = it to true }
            usdPer("AUD")?.let { out["AUD/USD"] = it to true }
            perUsd("CAD")?.let { out["USD/CAD"] = it to true }
            usdPer("NZD")?.let { out["NZD/USD"] = it to true }

            // أزواج الشيكل (ILS) مقابل العملات العالمية والعربية — الافتراضي للشريط السفلي
            // (عدد الشيكلات لكل وحدة من العملة = rate[ILS] / rate[X])
            val ilsPerUsd = usd["ILS"]
            if (ilsPerUsd != null && ilsPerUsd > 0.0) {
                out["USD/ILS"] = ilsPerUsd to true
                listOf("JOD", "EUR", "GBP", "SAR", "AED", "EGP", "KWD", "TRY").forEach { code ->
                    val perUsdCode = usd[code]
                    if (perUsdCode != null && perUsdCode > 0.0) {
                        out["$code/ILS"] = (ilsPerUsd / perUsdCode) to true
                    }
                }
            }

            // العملات المربوطة (ثوابت FX_PEGS)
            FX_PEGS.forEach { (code, peg) -> out["USD/$code"] = peg to true }

            // المعادن والطاقة (اتجاه التغير الحقيقي من p مقابل v)
            usd["GC=F"]?.let { out["GOLD"] = it to isUpOf("GC=F", it) }
            usd["SI=F"]?.let { out["SILVER"] = it to isUpOf("SI=F", it) }
            usd["BZ=F"]?.let { out["BRENT"] = it to isUpOf("BZ=F", it) }
            // المؤشرات
            usd["^TASI.SR"]?.let { out["TASI"] = it to isUpOf("^TASI.SR", it) }
            usd["^GSPC"]?.let { out["SPX"] = it to isUpOf("^GSPC", it) }
            usd["^IXIC"]?.let { out["NASDAQ"] = it to isUpOf("^IXIC", it) }
            usd["^DJI"]?.let { out["DJI"] = it to isUpOf("^DJI", it) }
        } catch (_: Exception) {}
        return out
    }

    // ----- العملات الرقمية: CoinGecko -----
    suspend fun fetchCrypto(): List<Triple<String, String, String>> = withContext(Dispatchers.IO) {
        readCachedString("crypto", MARKETS_TTL)?.let { cached ->
            try { return@withContext parseCrypto(cached) } catch (_: Exception) {}
        }
        if (gateDue("crypto", MARKETS_FETCH_GAP)) {
            val url = "https://api.coingecko.com/api/v3/simple/price" +
                "?ids=bitcoin,ethereum,ripple,solana&vs_currencies=usd&include_24hr_change=true"
            val raw = httpGet(url)
            val arr = if (raw != null) buildCryptoJsonCoingecko(raw) else JSONArray()
            if (arr.length() > 0) {
                cacheString("crypto", arr.toString())
                return@withContext parseCrypto(arr.toString())
            }
        }
        readStale("crypto")?.let { cached -> try { return@withContext parseCrypto(cached) } catch (_: Exception) {} }
        emptyList()
    }

    private fun buildCryptoJsonCoingecko(raw: String): JSONArray {
        val arr = JSONArray()
        try {
            val root = JSONObject(raw)
            linkedMapOf(
                "BTC" to "bitcoin",
                "ETH" to "ethereum",
                "XRP" to "ripple",
                "SOL" to "solana"
            ).forEach { (display, id) ->
                val o = root.optJSONObject(id) ?: return@forEach
                val price = o.optDouble("usd", Double.NaN)
                if (price.isNaN()) return@forEach
                val change = o.optDouble("usd_24h_change", 0.0)
                arr.put(
                    JSONObject()
                        .put("symbol", display)
                        .put("price", price)
                        .put("change", String.format(Locale.US, "%.2f", change))
                )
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

    // ----- إذاعات/قرّاء القرآن: mp3quran API (أساسي) + 17 احتياطياً (qurango/mp3quran) -----
    suspend fun fetchQuranRadios(context: Context): List<QuranRadio> = withContext(Dispatchers.IO) {
        // 1) المصدر الحي: قائمة القرّاء من mp3quran
        val net = try {
            val raw = httpGet("https://www.mp3quran.net/api/v3/reciters?language=ar")
            if (raw != null) parseQuranReciters(raw) else emptyList()
        } catch (_: Exception) { emptyList() }
        if (net.isNotEmpty()) return@withContext net

        // 2) احتياطي محلي: stations.json
        try {
            val text = context.assets.open("quran/stations.json").bufferedReader().use { it.readText() }
            val local = parseQuranRadios(text)
            if (local.isNotEmpty()) return@withContext local
        } catch (e: Exception) {
            System.err.println("Quran stations load error: ${e.message}")
        }

        // 3) احتياطي صلب: 17 قارئاً من qurango.net وmp3quran.net
        fallbackQuranRadios()
    }

    private fun parseQuranReciters(raw: String): List<QuranRadio> {
        val out = mutableListOf<QuranRadio>()
        try {
            val data = JSONObject(raw).optJSONArray("data") ?: return out
            for (i in 0 until data.length()) {
                val o = data.optJSONObject(i) ?: continue
                val name = o.optString("name").ifBlank { o.optString("title") }
                val moshaf = o.optJSONArray("moshaf")
                var url = ""
                if (moshaf != null && moshaf.length() > 0) {
                    url = moshaf.optJSONObject(0)?.optString("server")?.trim().orEmpty()
                }
                if (name.isNotBlank() && url.isNotBlank()) out.add(QuranRadio(name, url))
            }
        } catch (_: Exception) {}
        return out
    }

    // 17 قارئاً احتياطياً (qurango.net + mp3quran.net) عند انقطاع الشبكة
    private fun fallbackQuranRadios(): List<QuranRadio> = listOf(
        QuranRadio("القرآن الكريم - مكة المكرمة", "https://backup.qurango.net/radio/quran"),
        QuranRadio("تلاوات خاشعة", "https://backup.qurango.net/radio/tarateel"),
        QuranRadio("إذاعة القرآن الكريم - القاهرة", "https://backup.qurango.net/radio/cairo"),
        QuranRadio("المسجد الأقصى - القدس", "https://stream.radiojar.com/8s5u5tpdtwzuv"),
        QuranRadio("عبد الباسط عبد الصمد", "https://backup.qurango.net/radio/abdulbasit"),
        QuranRadio("محمد صديق المنشاوي", "https://backup.qurango.net/radio/minshawi"),
        QuranRadio("محمود خليل الحصري", "https://backup.qurango.net/radio/husary"),
        QuranRadio("عبد الرحمن السديس", "https://backup.qurango.net/radio/sudais"),
        QuranRadio("سعود الشريم", "https://backup.qurango.net/radio/shuraim"),
        QuranRadio("مشاري العفاسي", "https://backup.qurango.net/radio/mishary"),
        QuranRadio("ماهر المعيقلي", "https://backup.qurango.net/radio/mahri"),
        QuranRadio("أبو بكر الشاطري", "https://backup.qurango.net/radio/shatri"),
        QuranRadio("أحمد العجمي", "https://backup.qurango.net/radio/ahmadajamy"),
        QuranRadio("علي الحذيفي", "https://backup.qurango.net/radio/hudhaify"),
        QuranRadio("عبد الله المنيف", "https://backup.qurango.net/radio/almunif"),
        QuranRadio("ياسر الدوسري", "https://mp3quran.net/radio/yasser"),
        QuranRadio("ناصر القطامي", "https://mp3quran.net/radio/nasser")
    )

    // توقيت الآيات (للتحريك والتظليل الآلي) — mp3quran ayat_timing
    suspend fun fetchAyatTiming(surah: Int, reciter: Int): String? = withContext(Dispatchers.IO) {
        httpGet("https://www.mp3quran.net/api/v3/ayat_timing?surah=$surah&read=$reciter")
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

    // ----- التحديد التلقائي للموقع: الإحداثيات أولاً ثم ثلاثة مصادر عكسية بالتتابع -----
    // المصادر المستخرجة من assets/saudi-tv.html: bigdatacloud ثم openstreetmap(nominatim) ثم komoot(photon)
    suspend fun fetchAutoLocation(): PalestinianCity? = withContext(Dispatchers.IO) {
        // (0) الإحداثيات والمنطقة الزمنية من ipwho.is (نقطة الانطلاق للتحديد العكسي)
        var lat = Double.NaN
        var lon = Double.NaN
        var tz = "Asia/Hebron"
        runCatching {
            val raw = httpGet("https://ipwho.is/")
            if (raw != null) {
                val o = JSONObject(raw)
                if (o.optBoolean("success", true)) {
                    lat = o.optDouble("latitude", Double.NaN)
                    lon = o.optDouble("longitude", Double.NaN)
                    tz = o.optJSONObject("timezone")?.optString("id")?.ifBlank { null } ?: "Asia/Hebron"
                }
            }
        }
        if (lat.isNaN() || lon.isNaN()) return@withContext null

        // (1) bigdatacloud
        runCatching {
            val url = "https://api.bigdatacloud.net/data/reverse-geocode-client" +
                "?latitude=$lat&longitude=$lon&localityLanguage=ar"
            val o = JSONObject(httpGet(url) ?: "")
            val city = o.optString("city").ifBlank { o.optString("locality") }
            val country = o.optString("countryName").ifBlank { o.optString("countryCode") }
            if (city.isNotBlank()) return@withContext PalestinianCity(city, country, lat, lon, tz)
        }

        // (2) openstreetmap (nominatim)
        runCatching {
            val url = "https://nominatim.openstreetmap.org/reverse?lat=$lat&lon=$lon" +
                "&format=jsonv2&zoom=10&accept-language=ar"
            val o = JSONObject(httpGet(url) ?: "")
            val a = o.optJSONObject("address")
            val city = a?.optString("city")?.ifBlank { a.optString("town") }
                ?.ifBlank { a.optString("village") }?.ifBlank { a.optString("municipality") } ?: ""
            val country = a?.optString("country") ?: ""
            if (city.isNotBlank()) return@withContext PalestinianCity(city, country, lat, lon, tz)
        }

        // (3) komoot (photon)
        runCatching {
            val url = "https://photon.komoot.io/reverse?lat=$lat&lon=$lon&lang=ar"
            val o = JSONObject(httpGet(url) ?: "")
            val feats = o.optJSONArray("features")
            val q = if (feats != null && feats.length() > 0) {
                feats.optJSONObject(0)?.optJSONObject("properties")
            } else null
            val city = q?.optString("city")?.ifBlank { q.optString("town") }
                ?.ifBlank { q.optString("village") } ?: ""
            val country = q?.optString("country") ?: ""
            if (city.isNotBlank()) return@withContext PalestinianCity(city, country, lat, lon, tz)
        }

        null
    }

    // ================= آية اليوم المتجددة =================
    // تُقرأ من assets/quran/quran-uthmani.txt (متن عثماني بصيغة سورة|آية|نص)،
    // وتُختار آية ثابتة لكل يوم (متجددة يومياً) مع اسم السورة ورقم الآية.
    @Volatile
    private var quranLinesCache: List<String>? = null

    private fun quranLines(context: Context): List<String> {
        quranLinesCache?.let { return it }
        val lines = try {
            context.assets.open("quran/quran-uthmani.txt").bufferedReader().use { it.readLines() }
        } catch (_: Exception) {
            emptyList()
        }
        quranLinesCache = lines
        return lines
    }

    fun dailyVerse(context: Context, timeZoneId: String = "Asia/Hebron"): DailyVerse? {
        val lines = quranLines(context)
        if (lines.isEmpty()) return null
        val cal = Calendar.getInstance(TimeZone.getTimeZone(timeZoneId))
        val dayIdx = (cal.get(Calendar.DAY_OF_YEAR) - 1).coerceAtLeast(0)
        // اختيار منتشر وثابت لكل يوم عبر بذرة يوم السنة (يضمن اختلاف الآية وتجددها)
        val seed = (dayIdx + 1).toLong() * 7919L + 104729L
        val idx = (Math.floorMod(seed, lines.size.toLong())).toInt()
        val line = lines[idx]
        val p = line.split("|")
        if (p.size < 3) return null
        val surahNum = p[0].toIntOrNull() ?: return null
        val ayahNum = p[1].toIntOrNull() ?: return null
        val text = p[2].trim()
        if (text.isBlank()) return null
        val surahName = surahNamesAr.getOrElse(surahNum - 1) { "سورة" }
        return DailyVerse(surahName, surahNum, ayahNum, text)
    }

    // أسماء السور الـ114 بالترتيب (للعرض: «سورة ... : آية ...»)
    private val surahNamesAr: List<String> = listOf(
        "الفاتحة", "البقرة", "آل عمران", "النساء", "المائدة", "الأنعام", "الأعراف", "الأنفال",
        "التوبة", "يونس", "هود", "يوسف", "الرعد", "إبراهيم", "الحجر", "النحل", "الإسراء", "الكهف",
        "مريم", "طه", "الأنبياء", "الحج", "المؤمنون", "النور", "الفرقان", "الشعراء", "النمل",
        "القصص", "العنكبوت", "الروم", "لقمان", "السجدة", "الأحزاب", "سبأ", "فاطر", "يس",
        "الصافات", "ص", "الزمر", "غافر", "فصلت", "الشورى", "الزخرف", "الدخان", "الجاثية",
        "الأحقاف", "محمد", "الفتح", "الحجرات", "ق", "الذاريات", "الطور", "النجم", "القمر",
        "الرحمن", "الواقعة", "الحديد", "المجادلة", "الحشر", "الممتحنة", "الصف", "الجمعة",
        "المنافقون", "التغابن", "الطلاق", "التحريم", "الملك", "القلم", "الحاقة", "المعارج",
        "نوح", "الجن", "المزمل", "المدثر", "القيامة", "الإنسان", "المرسلات", "النبأ",
        "النازعات", "عبس", "التكوير", "الانفطار", "المطففين", "الانشقاق", "البروج", "الطارق",
        "الأعلى", "الغاشية", "الفجر", "البلد", "الشمس", "الليل", "الضحى", "الشرح",
        "التين", "العلق", "القدر", "البينة", "الزلزلة", "العاديات", "القارعة", "التكاثر",
        "العصر", "الهمزة", "الفيل", "قريش", "الماعون", "الكوثر", "الكافرون", "النصر",
        "المسد", "الإخلاص", "الفلق", "الناس"
    )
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
    val feelsLike: String = "",
    val humidity: String,
    val wind: String,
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
    val league: String,
    val gf: Int = 0,
    val ga: Int = 0,
    val gd: Int = 0
)

data class EspnMatch(
    val league: String,
    val homeTeam: String,
    val awayTeam: String,
    val homeScore: String?,
    val awayScore: String?,
    val status: String,
    val utcDate: String?,
    val channel: String? = null,
    val commentator: String? = null
)

// آية اليوم المتجددة (اسم السورة + رقم الآية + النص العثماني)
data class DailyVerse(
    val surahName: String,
    val surahNumber: Int,
    val ayahNumber: Int,
    val text: String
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