package com.palestine.tvlauncher.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.*
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch

val Context.dataStore by preferencesDataStore(name = "palestine_launcher_prefs")

data class TabItem(val key: String, val title: String)

val cardTabs = listOf(
    TabItem("prayer", "أوقات الصلاة"),
    TabItem("weather", "الطقس"),
    TabItem("matches", "المباريات"),
    TabItem("date", "التاريخ"),
    TabItem("verse", "آية اليوم"),
    TabItem("hadith", "حديث اليوم"),
    TabItem("adhkar", "الأذكار"),
    TabItem("news", "الأخبار"),
    TabItem("prices", "العملات والذهب"),
    TabItem("occasions", "المناسبات"),
    TabItem("device", "حالة الجهاز"),
    TabItem("tasks", "المهام"),
    TabItem("reminders", "التذكيرات"),
    TabItem("all", "الكل")
)

// ترتيب أزرار القائمة العلوية (الأدوات) — قابل لإعادة الترتيب من الإعدادات
val topBarToolKeys = listOf("wifi", "book", "quran", "screensaver", "deviceSettings", "hadith")

private fun topBarOrderFromRaw(raw: String?): List<String> {
    val valid = topBarToolKeys.toSet()
    val parsed = if (raw.isNullOrBlank()) emptyList() else raw.split("::").filter { it.isNotBlank() && it in valid }
    if (parsed.isEmpty()) return topBarToolKeys
    return parsed + topBarToolKeys.filter { it !in parsed }
}

private fun tabOrderFromRaw(raw: String?): List<String> {
    val valid = cardTabs.map { it.key }.toSet()
    return if (raw?.isBlank() == true) cardTabs.map { it.key }
    else (raw ?: "").split("::").filter { it.isNotBlank() && it in valid }
}

private fun appCustomNamesFromRaw(raw: String?): Map<String, String> {
    return if (raw?.isBlank() == true) emptyMap()
    else (raw ?: "").split("||").filter { it.isNotBlank() }.mapNotNull { item ->
        val parts = item.split("::", limit = 2)
        if (parts.size == 2) parts[0] to parts[1] else null
    }.toMap()
}

private fun customEventsFromRaw(raw: String?): List<CustomEvent> {
    return if (raw?.isBlank() == true) emptyList()
    else (raw ?: "").split("||").filter { it.isNotBlank() }.mapNotNull { item ->
        val parts: List<String> = item.split("::").toList()
        if (parts.size >= 4) {
            CustomEvent(
                id = parts[0],
                name = parts[1],
                hijriMonth = parts[2].toIntOrNull() ?: 1,
                hijriDay = parts[3].toIntOrNull() ?: 1,
                isRecurring = parts.getOrNull(4)?.toBoolean() ?: true
            )
        } else null
    }
}

private fun birthdaysFromRaw(raw: String?): List<Birthday> {
    return if (raw?.isBlank() == true) emptyList()
    else (raw ?: "").split("||").filter { it.isNotBlank() }.mapNotNull { item ->
        val parts = item.split("::")
        if (parts.size >= 3) {
            Birthday(
                id = parts[0],
                name = parts[1],
                month = parts[2].toIntOrNull() ?: 1,
                day = parts[3].toIntOrNull() ?: 1
            )
        } else null
    }
}

// خريطة الفئة -> معرفات المصادر المفعّلة (صيغة: "country:id1,id2;tech:id3")
private fun newsEnabledFromRaw(raw: String?): Map<String, Set<String>> {
    if (raw.isNullOrBlank()) return emptyMap()
    return raw.split(";").mapNotNull { group ->
        val parts = group.split(":", limit = 2)
        if (parts.size == 2 && parts[0].isNotBlank()) {
            val ids = parts[1].split(",").filter { it.isNotBlank() }.toSet()
            if (ids.isNotEmpty()) parts[0] to ids else null
        } else null
    }.toMap()
}

internal fun customNewsFromRaw(raw: String?): List<String> {
    if (raw.isNullOrBlank()) return emptyList()
    return raw.split("||").filter { it.isNotBlank() }
}

// رمز الدولة (ISO) تلقائياً حسب الدولة العربية للمدينة المختارة
private fun countryCodeFor(city: PalestinianCity): String = when (city.country) {
    "فلسطين" -> "PS"
    "الأردن" -> "JO"
    "السعودية" -> "SA"
    "مصر" -> "EG"
    "الإمارات" -> "AE"
    "قطر" -> "QA"
    "الكويت" -> "KW"
    "لبنان" -> "LB"
    "سوريا" -> "SY"
    "العراق" -> "IQ"
    "تركيا" -> "TR"
    "بريطانيا" -> "GB"
    "فرنسا" -> "FR"
    "ألمانيا" -> "DE"
    "إسبانيا" -> "ES"
    "أمريكا" -> "US"
    "اليابان" -> "JP"
    else -> "PS"
}

data class LauncherConfig(
    val customCardAllTabs: Boolean = false,
    val cityName: String = "أريحا (الزبيدات)",
    val cityLat: Double = 32.1642,
    val cityLon: Double = 35.5397,
    val cityTimeZone: String = "Asia/Hebron",
    val countryCode: String = "PS",
    val favoriteTeam: String = "",
    val autoLocation: Boolean = false,
    val clockStyle: Int = 0,
    val dateDisplayMode: Int = 0,
    val quranPlayMode: Int = 0,
    val quranStreamUrl: String = "https://stream.radiojar.com/8s5u5tpdtwzuv",
    val lastSelectedQuranRadioUrl: String = "",
    val quranScheduleStartHour: Int = 6,
    val quranScheduleEndHour: Int = 9,
    val lastSurahNumber: Int = 1,
    val lastAyahNumber: Int = 1,
    val wallpaperIndex: Int = 0,
    val wallpaperIntervalMinutes: Int = 5,
    val customWallpaperUri: String = "",
    // مصدر الخلفية: 0 = الافتراضية (nature)، 1 = مكتبة الخلفيات المختارة (٢١٩ خلفية)
    val wallpaperSource: Int = 0,
    val cardBgOpacity: Float = 0.72f,
    val dockBgOpacity: Float = 0.55f,
    val tickerBgOpacity: Float = 0.65f,
    val appBaseScale: Float = 1.0f,
    val appCornerRadiusPercent: Int = 22,

    // Favorite app bar customization
    val appIconOpacity: Float = 1.0f,
    val appIconSize: Int = 1,
    val appIconShape: Int = 0,
    val appFocusGlowIntensity: Float = 0.6f,
    val appFocusGlowColor: Int = 0xFF38BDF8.toInt(),
    val appFocusScaleFactor: Float = 1.12f,
    val appDynamicColor: Boolean = true,
    val appGlowIntensity: Float = 0.6f,
    val appFocusScale: Float = 1.12f,
    val showTopWifi: Boolean = true,
    val showTopQuranRadio: Boolean = true,
    val showTopQuranBook: Boolean = true,
    val showTopScreensaver: Boolean = true,
    val showTopVpn: Boolean = true,
    val showTopHadith: Boolean = true,
    val showBottomBar: Boolean = true,
    val showDeviceGrid: Boolean = true,
    val appCustomNames: Map<String, String> = emptyMap(),
    val favoriteApps: Set<String> = emptySet(),
    val appOrder: List<String> = emptyList(),
    val autoRotateTabs: Boolean = false,
    val cardFlipMode: Int = 0,
    // وضع تقليب نوافذ التوسعة: 0 = يدوي وتلقائي (افتراضي)، 1 = يدوي فقط (إيقاف التقليب وإخفاء شريط الوقت)
    val expansionFlipMode: Int = 0,
    val clockOffsetX: Float = 0f,
    val clockOffsetY: Float = 0f,
    val clockScale: Float = 1.0f,
    val cardOffsetX: Float = 0f,
    val cardOffsetY: Float = 0f,
    val cardScale: Float = 1.0f,
    val dockOffsetX: Float = 0f,
    val dockOffsetY: Float = 0f,
    val ssClockOffsetX: Float = 0f,
    val ssClockOffsetY: Float = 0f,
    val ssClockScale: Float = 1.0f,
    val tasks: List<String> = emptyList(),
    val reminders: List<FamilyReminder> = emptyList(),

    // Adhan settings
    val adhanEnabled: Boolean = true,
    val adhanVolume: Int = 70,
    val adhanMuadhinId: String = "makkah_alimla",
    val adhanLengthMode: Int = 0,
    val adhanReminderMinutes: Int = 5,
    val adhanPlayFajrOnly: Boolean = false,

    // Ticker bar customization
    val tickerBarPosition: Int = 0,
    val tickerBarHeight: Int = 56,
    val tickerBarFontSize: Int = 13,
    val tickerBarOpacity: Float = 0.65f,
    val tickerShowNextPrayer: Boolean = true,
    val tickerShowRamadan: Boolean = true,
    val tickerShowBirthday: Boolean = true,
    val tickerShowRamadanCountdown: Boolean = true,
    val tickerShowBirthdayCountdown: Boolean = true,
    // Focus effects
    val focusScaleEnabled: Boolean = true,
    val focusScaleFactor: Float = 1.08f,
    val focusGlowEnabled: Boolean = true,
    val focusGlowColor: Int = 0xFF38BDF8.toInt(),
    val focusBorderEnabled: Boolean = true,
    val focusBorderWidth: Float = 2.5f,
    val focusBorderColor: Int = 0xFFFFFFFF.toInt(),

    // Tab auto-rotate interval in minutes
    val tabAutoRotateIntervalMinutes: Int = 1,

    // Background live wallpapers
    val liveWallpaperEnabled: Boolean = false,
    val liveWallpaperIntervalMinutes: Int = 10,
    val liveWallpaperSource: Int = 0,
    val liveWallpaperType: String = "none",
    val liveWallpaperCategory: String = "الكل المتنوع",

    // Bottom Events Bar customization
    val bottomBarEnabled: Boolean = true,
    val bottomBarHeight: Int = 56,
    val bottomBarFontSize: Int = 13,
    val bottomBarOpacity: Float = 0.65f,
    val bottomBarShowEventCounter: Boolean = true,
    val bottomBarShowBirthdayCounter: Boolean = true,
    val bottomBarShowReligiousEvents: Boolean = true,
    val bottomBarShowNationalEvents: Boolean = true,
    val bottomBarShowNextPrayer: Boolean = true,
    val bottomBarShowGlobalEvents: Boolean = true,
    val bottomBarShowTasks: Boolean = true,
    val bottomBarElementOrder: List<String> = listOf("prayer", "religious", "national", "global", "birthday", "tasks"),

    // الشريطين السفليين المستقلين (الأخبار والمناسبات)
    val showBottomTicker: Boolean = true,
    val showBottomEvents: Boolean = true,
    val bottomBarsSwapped: Boolean = false,

    // وضع عرض الشريط السفلي الموحّد: 0=الفوركس(افتراضي) 1=الأخبار 2=الأحاديث 3=الآيات 4=الأذكار 5=مخفي
    val bottomBarMode: Int = 0,
    // التبديل في المكان مع الشريط العلوي (تبادل موقع الشريطين)
    val swapTopBottomBars: Boolean = false,
    // إظهار/إخفاء زر إعدادات الجهاز في قائمة الأزرار العلوية
    val showTopDeviceSettings: Boolean = true,
    // حجم الأزرار العلوية (1.0 = افتراضي) وشكلها (0 = بيضاوي، 1 = دائري يتمدد عند التركيز)
    val topBarButtonScale: Float = 1.0f,
    val topBarButtonShape: Int = 0,
    // ترتيب أزرار القائمة العلوية (الأدوات)
    val topBarOrder: List<String> = topBarToolKeys,
    // مصادر الصور المختارة (فارغ = الافتراضية) تنطبق على الشاشة الرئيسية وشاشة التوقف
    val imageSources: Set<String> = emptySet(),

    val customEvents: List<CustomEvent> = emptyList(),
    val birthdays: List<Birthday> = emptyList(),

    // إظهار وإخفاء وترتيب التبويبات بشكل مستقل للبطاقة الرئيسية ونافذة التوسعة
    val cardTabOrder: List<String> = cardTabs.map { it.key },
    val cardTabVisible: Set<String> = cardTabs.map { it.key }.toSet(),
    val expansionTabOrder: List<String> = cardTabs.map { it.key },
    val expansionTabVisible: Set<String> = cardTabs.map { it.key }.toSet(),

    // إظهار/إخفاء البطاقة الرئيسية بالكامل
    val showMainCard: Boolean = true,

    // تبديل موضع الساعة والبطاقة: false = الساعة يساراً والبطاقة يميناً (الافتراضي)، true = الساعة يميناً والبطاقة يساراً
    val swapClockCard: Boolean = false,

    // أزواج الفوركس المختارة للعرض (فارغ = الكل)
    val forexPairs: Set<String> = emptySet(),

    // الأخبار: الفئة المختارة، المصادر المفعّلة لكل فئة، والمصادر المخصصة
    val newsCategory: String = "country",
    val newsEnabledSources: Map<String, Set<String>> = emptyMap(),
    val customNewsSources: List<String> = emptyList(),
)

data class FamilyReminder(
    val id: String,
    val name: String,
    val month: Int,
    val day: Int
)

data class FavoriteTeam(
    val id: String,
    val name: String,
    val league: String
)

data class CustomEvent(
    val id: String,
    val name: String,
    val hijriMonth: Int,
    val hijriDay: Int,
    val isRecurring: Boolean = true
)

data class Birthday(
    val id: String,
    val name: String,
    val month: Int,
    val day: Int
)

open class LauncherPreferences(protected open val context: Context) {

    companion object {
        val CUSTOM_CARD_ALL_TABS = booleanPreferencesKey("custom_card_all_tabs")
        val CITY_NAME = stringPreferencesKey("city_name")
        val CITY_LAT = doublePreferencesKey("city_lat")
        val CITY_LON = doublePreferencesKey("city_lon")
        val CITY_TZ = stringPreferencesKey("city_tz")
        val COUNTRY_CODE = stringPreferencesKey("country_code")
        val FAVORITE_TEAM = stringPreferencesKey("favorite_team")
        val AUTO_LOCATION = booleanPreferencesKey("auto_location")
        val CLOCK_STYLE = intPreferencesKey("clock_style")
        val DATE_MODE = intPreferencesKey("date_mode")
        val QURAN_PLAY_MODE = intPreferencesKey("quran_play_mode")
        val QURAN_URL = stringPreferencesKey("quran_url")
        val LAST_QURAN_RADIO_URL = stringPreferencesKey("last_quran_radio_url")
        val QURAN_SCHED_START = intPreferencesKey("quran_sched_start")
        val QURAN_SCHED_END = intPreferencesKey("quran_sched_end")
        val LAST_SURAH_NUMBER = intPreferencesKey("last_surah_number")
        val LAST_AYAH_NUMBER = intPreferencesKey("last_ayah_number")
        val WALLPAPER_IDX = intPreferencesKey("wallpaper_idx")
        val WALLPAPER_INTERVAL = intPreferencesKey("wallpaper_interval")
        val WALLPAPER_SOURCE = intPreferencesKey("wallpaper_source")
        val CUSTOM_WALLPAPER_URI = stringPreferencesKey("custom_wallpaper_uri")
        val CARD_OPACITY = floatPreferencesKey("card_opacity")
        val DOCK_OPACITY = floatPreferencesKey("dock_opacity")
        val TICKER_OPACITY = floatPreferencesKey("ticker_opacity")
        val APP_SCALE = floatPreferencesKey("app_scale")
        val APP_CORNER = intPreferencesKey("app_corner")

        // Favorite app bar
        val APP_ICON_OPACITY = floatPreferencesKey("app_icon_opacity")
        val APP_ICON_SIZE = intPreferencesKey("app_icon_size")
        val APP_ICON_SHAPE = intPreferencesKey("app_icon_shape")
        val APP_FOCUS_GLOW_INTENSITY = floatPreferencesKey("app_focus_glow_intensity")
        val APP_FOCUS_GLOW_COLOR = intPreferencesKey("app_focus_glow_color")
        val APP_FOCUS_SCALE_FACTOR = floatPreferencesKey("app_focus_scale_factor")
        val APP_DYNAMIC_COLOR = booleanPreferencesKey("app_dynamic_color")
        val APP_GLOW_INTENSITY = floatPreferencesKey("app_glow_intensity")
        val APP_FOCUS_SCALE = floatPreferencesKey("app_focus_scale")
        val SHOW_WIFI = booleanPreferencesKey("show_wifi")
        val SHOW_QURAN = booleanPreferencesKey("show_quran")
        val SHOW_BOOK = booleanPreferencesKey("show_book")
        val SHOW_SS = booleanPreferencesKey("show_ss")
        val SHOW_VPN = booleanPreferencesKey("show_vpn")
        val SHOW_HADITH = booleanPreferencesKey("show_hadith")
        val SHOW_BOTTOM = booleanPreferencesKey("show_bottom")
        val SHOW_DEVICE_GRID = booleanPreferencesKey("show_device_grid")
        val APP_CUSTOM_NAMES = stringPreferencesKey("app_custom_names")
        val FAVORITE_APPS_RAW = stringPreferencesKey("favorite_apps_raw")
        val APP_ORDER_RAW = stringPreferencesKey("app_order_raw")
        val AUTO_ROTATE = booleanPreferencesKey("auto_rotate")
        val CARD_FLIP_MODE = intPreferencesKey("card_flip_mode")
        val EXPANSION_FLIP_MODE = intPreferencesKey("expansion_flip_mode")
        val CLOCK_X = floatPreferencesKey("clock_x")
        val CLOCK_Y = floatPreferencesKey("clock_y")
        val CLOCK_SCALE = floatPreferencesKey("clock_scale")
        val CARD_X = floatPreferencesKey("card_x")
        val CARD_Y = floatPreferencesKey("card_y")
        val CARD_SCALE = floatPreferencesKey("card_scale")
        val DOCK_X = floatPreferencesKey("dock_x")
        val DOCK_Y = floatPreferencesKey("dock_y")
        val SS_CLOCK_X = floatPreferencesKey("ss_clock_x")
        val SS_CLOCK_Y = floatPreferencesKey("ss_clock_y")
        val SS_CLOCK_SCALE = floatPreferencesKey("ss_clock_scale")
        val TASKS_RAW = stringPreferencesKey("tasks_raw")
        val REMINDERS_RAW = stringPreferencesKey("reminders_raw")

        // Adhan
        val ADHAN_ENABLED = booleanPreferencesKey("adhan_enabled")
        val ADHAN_VOLUME = intPreferencesKey("adhan_volume")
        val ADHAN_MUADHIN_ID = stringPreferencesKey("adhan_muadhin_id")
        val ADHAN_LENGTH_MODE = intPreferencesKey("adhan_length_mode")
        val ADHAN_REMINDER_MINUTES = intPreferencesKey("adhan_reminder_minutes")
        val ADHAN_FAJR_ONLY = booleanPreferencesKey("adhan_fajr_only")

        // Ticker bar
        val TICKER_BAR_POSITION = intPreferencesKey("ticker_bar_position")
        val TICKER_BAR_HEIGHT = intPreferencesKey("ticker_bar_height")
        val TICKER_BAR_FONT_SIZE = intPreferencesKey("ticker_bar_font_size")
        val TICKER_BAR_OPACITY = floatPreferencesKey("ticker_bar_opacity")
        val TICKER_SHOW_NEXT_PRAYER = booleanPreferencesKey("ticker_show_next_prayer")
        val TICKER_SHOW_RAMADAN2 = booleanPreferencesKey("ticker_show_ramadan2")
        val TICKER_SHOW_BIRTHDAY2 = booleanPreferencesKey("ticker_show_birthday2")
        val TICKER_SHOW_RAMADAN = booleanPreferencesKey("ticker_show_ramadan")
        val TICKER_SHOW_BIRTHDAY = booleanPreferencesKey("ticker_show_birthday")
        // Focus effects
        val FOCUS_SCALE_ENABLED = booleanPreferencesKey("focus_scale_enabled")
        val FOCUS_SCALE_FACTOR = floatPreferencesKey("focus_scale_factor")
        val FOCUS_GLOW_ENABLED = booleanPreferencesKey("focus_glow_enabled")
        val FOCUS_GLOW_COLOR = intPreferencesKey("focus_glow_color")
        val FOCUS_BORDER_ENABLED = booleanPreferencesKey("focus_border_enabled")
        val FOCUS_BORDER_WIDTH = floatPreferencesKey("focus_border_width")
        val FOCUS_BORDER_COLOR = intPreferencesKey("focus_border_color")

        // Tab rotate
        val TAB_ROTATE_INTERVAL_MINUTES = intPreferencesKey("tab_rotate_interval_minutes")

        // Live wallpaper
        val LIVE_WALLPAPER_ENABLED = booleanPreferencesKey("live_wallpaper_enabled")
        val LIVE_WALLPAPER_INTERVAL = intPreferencesKey("live_wallpaper_interval")
        val LIVE_WALLPAPER_SOURCE = intPreferencesKey("live_wallpaper_source")
        val LIVE_WALLPAPER_TYPE = stringPreferencesKey("live_wallpaper_type")
        val LIVE_WALLPAPER_CATEGORY = stringPreferencesKey("live_wallpaper_category")

        // Bottom Events Bar
        val BOTTOM_BAR_ENABLED = booleanPreferencesKey("bottom_bar_enabled")
        val BOTTOM_BAR_HEIGHT = intPreferencesKey("bottom_bar_height")
        val BOTTOM_BAR_FONT_SIZE = intPreferencesKey("bottom_bar_font_size")
        val BOTTOM_BAR_OPACITY = floatPreferencesKey("bottom_bar_opacity")
        val BOTTOM_BAR_SHOW_EVENT_COUNTER = booleanPreferencesKey("bottom_bar_show_event_counter")
        val BOTTOM_BAR_SHOW_BIRTHDAY_COUNTER = booleanPreferencesKey("bottom_bar_show_birthday_counter")
        val BOTTOM_BAR_SHOW_RELIGIOUS_EVENTS = booleanPreferencesKey("bottom_bar_show_religious_events")
        val BOTTOM_BAR_SHOW_NATIONAL_EVENTS = booleanPreferencesKey("bottom_bar_show_national_events")
        val BOTTOM_BAR_SHOW_NEXT_PRAYER = booleanPreferencesKey("bottom_bar_show_next_prayer")
        val BOTTOM_BAR_SHOW_GLOBAL_EVENTS = booleanPreferencesKey("bottom_bar_show_global_events")
        val BOTTOM_BAR_SHOW_TASKS = booleanPreferencesKey("bottom_bar_show_tasks")
        val BOTTOM_BAR_ELEMENT_ORDER = stringPreferencesKey("bottom_bar_element_order")
        val SHOW_BOTTOM_TICKER = booleanPreferencesKey("show_bottom_ticker")
        val SHOW_BOTTOM_EVENTS = booleanPreferencesKey("show_bottom_events")
        val BOTTOM_BARS_SWAPPED = booleanPreferencesKey("bottom_bars_swapped")
        val BOTTOM_BAR_MODE = intPreferencesKey("bottom_bar_mode")
        val SWAP_TOP_BOTTOM_BARS = booleanPreferencesKey("swap_top_bottom_bars")
        val SHOW_TOP_DEVICE_SETTINGS = booleanPreferencesKey("show_top_device_settings")
        val TOP_BAR_BUTTON_SCALE = floatPreferencesKey("top_bar_button_scale")
        val TOP_BAR_BUTTON_SHAPE = intPreferencesKey("top_bar_button_shape")
        val TOP_BAR_ORDER = stringPreferencesKey("top_bar_order")
        val IMAGE_SOURCES = stringSetPreferencesKey("image_sources")
        val CUSTOM_EVENTS_RAW = stringPreferencesKey("custom_events_raw")
        val BIRTHDAYS_RAW = stringPreferencesKey("birthdays_raw")

        // Tab visibility & order (card vs expansion)
        val CARD_TAB_ORDER = stringPreferencesKey("card_tab_order")
        val CARD_TAB_VISIBLE = stringSetPreferencesKey("card_tab_visible")
        val EXPANSION_TAB_ORDER = stringPreferencesKey("expansion_tab_order")
        val EXPANSION_TAB_VISIBLE = stringSetPreferencesKey("expansion_tab_visible")

        // إظهار/إخفاء البطاقة الرئيسية
        val SHOW_MAIN_CARD = booleanPreferencesKey("show_main_card")

        // تبديل موضع الساعة والبطاقة
        val SWAP_CLOCK_CARD = booleanPreferencesKey("swap_clock_card")

        // أزواج الفوركس المختارة
        val FOREX_PAIRS = stringSetPreferencesKey("forex_pairs")

        // الأخبار
        val NEWS_CATEGORY = stringPreferencesKey("news_category")
        val NEWS_ENABLED_SOURCES = stringPreferencesKey("news_enabled_sources")
        val CUSTOM_NEWS_SOURCES = stringPreferencesKey("custom_news_sources")
    }

    val configFlow: Flow<LauncherConfig> = context.dataStore.data.map { p -> buildConfig(p) }

    fun buildConfig(p: Preferences): LauncherConfig {
        val rawTasks = p[TASKS_RAW] ?: ""
        val taskList = if (rawTasks.isBlank()) emptyList() else rawTasks.split("||").filter { it.isNotBlank() }

        val rawRem = p[REMINDERS_RAW] ?: ""
        val remList = if (rawRem.isBlank()) emptyList() else rawRem.split("||").mapNotNull { item ->
            val parts = item.split("::")
            if (parts.size == 4) {
                FamilyReminder(parts[0], parts[1], parts[2].toIntOrNull() ?: 1, parts[3].toIntOrNull() ?: 1)
            } else null
        }

        return LauncherConfig(
            cityName = p[CITY_NAME] ?: "أريحا (الزبيدات)",
            cityLat = p[CITY_LAT] ?: 32.1642,
            cityLon = p[CITY_LON] ?: 35.5397,
            cityTimeZone = p[CITY_TZ] ?: "Asia/Hebron",
            countryCode = p[COUNTRY_CODE] ?: "PS",
            favoriteTeam = p[FAVORITE_TEAM] ?: "",
            autoLocation = p[AUTO_LOCATION] ?: false,
            clockStyle = p[CLOCK_STYLE] ?: 0,
            dateDisplayMode = p[DATE_MODE] ?: 0,
            quranPlayMode = p[QURAN_PLAY_MODE] ?: 0,
            quranStreamUrl = p[QURAN_URL] ?: "https://stream.radiojar.com/8s5u5tpdtwzuv",
            lastSelectedQuranRadioUrl = p[LAST_QURAN_RADIO_URL] ?: "",
            quranScheduleStartHour = p[QURAN_SCHED_START] ?: 6,
            quranScheduleEndHour = p[QURAN_SCHED_END] ?: 9,
            lastSurahNumber = p[LAST_SURAH_NUMBER] ?: 1,
            lastAyahNumber = p[LAST_AYAH_NUMBER] ?: 1,
            wallpaperIndex = p[WALLPAPER_IDX] ?: 0,
            wallpaperIntervalMinutes = p[WALLPAPER_INTERVAL] ?: 5,
            wallpaperSource = p[WALLPAPER_SOURCE] ?: 0,
            customWallpaperUri = p[CUSTOM_WALLPAPER_URI] ?: "",
            cardBgOpacity = p[CARD_OPACITY] ?: 0.72f,
            dockBgOpacity = p[DOCK_OPACITY] ?: 0.55f,
            tickerBgOpacity = p[TICKER_OPACITY] ?: 0.65f,
            appBaseScale = p[APP_SCALE] ?: 1.0f,
            appCornerRadiusPercent = p[APP_CORNER] ?: 22,
            appIconOpacity = p[APP_ICON_OPACITY] ?: 1.0f,
            appIconSize = p[APP_ICON_SIZE] ?: 1,
            appIconShape = p[APP_ICON_SHAPE] ?: 0,
            appFocusGlowIntensity = p[APP_FOCUS_GLOW_INTENSITY] ?: 0.6f,
            appFocusGlowColor = p[APP_FOCUS_GLOW_COLOR] ?: 0xFF38BDF8.toInt(),
            appFocusScaleFactor = p[APP_FOCUS_SCALE_FACTOR] ?: 1.12f,
            appDynamicColor = p[APP_DYNAMIC_COLOR] ?: true,
            appGlowIntensity = p[APP_GLOW_INTENSITY] ?: 0.6f,
            appFocusScale = p[APP_FOCUS_SCALE] ?: 1.12f,
            showTopWifi = p[SHOW_WIFI] ?: true,
            showTopQuranRadio = p[SHOW_QURAN] ?: true,
            showTopQuranBook = p[SHOW_BOOK] ?: true,
            showTopScreensaver = p[SHOW_SS] ?: true,
            showTopVpn = p[SHOW_VPN] ?: true,
            showTopHadith = p[SHOW_HADITH] ?: true,
            showBottomBar = p[SHOW_BOTTOM] ?: true,
            showDeviceGrid = p[SHOW_DEVICE_GRID] ?: true,
            appCustomNames = appCustomNamesFromRaw(p[APP_CUSTOM_NAMES]),
            favoriteApps = p[FAVORITE_APPS_RAW]?.split("||")?.filter { it.isNotBlank() }?.toSet() ?: emptySet(),
            appOrder = p[APP_ORDER_RAW]?.split("||")?.filter { it.isNotBlank() } ?: emptyList(),
            autoRotateTabs = p[AUTO_ROTATE] ?: false,
            cardFlipMode = p[CARD_FLIP_MODE] ?: 0,
            expansionFlipMode = p[EXPANSION_FLIP_MODE] ?: 0,
            clockOffsetX = p[CLOCK_X] ?: 0f,
            clockOffsetY = p[CLOCK_Y] ?: 0f,
            clockScale = p[CLOCK_SCALE] ?: 1.0f,
            cardOffsetX = p[CARD_X] ?: 0f,
            cardOffsetY = p[CARD_Y] ?: 0f,
            cardScale = p[CARD_SCALE] ?: 1.0f,
            dockOffsetX = p[DOCK_X] ?: 0f,
            dockOffsetY = p[DOCK_Y] ?: 0f,
            ssClockOffsetX = p[SS_CLOCK_X] ?: 0f,
            ssClockOffsetY = p[SS_CLOCK_Y] ?: 0f,
            ssClockScale = p[SS_CLOCK_SCALE] ?: 1.0f,
            tasks = taskList,
            reminders = remList,

            customCardAllTabs = p[CUSTOM_CARD_ALL_TABS] ?: false,

            adhanEnabled = p[ADHAN_ENABLED] ?: true,
            adhanVolume = p[ADHAN_VOLUME] ?: 70,
            adhanMuadhinId = p[ADHAN_MUADHIN_ID] ?: "makkah_alimla",
            adhanLengthMode = p[ADHAN_LENGTH_MODE] ?: 0,
            adhanReminderMinutes = p[ADHAN_REMINDER_MINUTES] ?: 5,
            adhanPlayFajrOnly = p[ADHAN_FAJR_ONLY] ?: false,

            tickerBarPosition = p[TICKER_BAR_POSITION] ?: 0,
            tickerBarHeight = p[TICKER_BAR_HEIGHT] ?: 56,
            tickerBarFontSize = p[TICKER_BAR_FONT_SIZE] ?: 13,
            tickerBarOpacity = p[TICKER_BAR_OPACITY] ?: 0.65f,
            tickerShowNextPrayer = p[TICKER_SHOW_NEXT_PRAYER] ?: true,
            tickerShowRamadan = p[TICKER_SHOW_RAMADAN] ?: true,
            tickerShowBirthday = p[TICKER_SHOW_BIRTHDAY] ?: true,
            focusScaleEnabled = p[FOCUS_SCALE_ENABLED] ?: true,
            focusScaleFactor = p[FOCUS_SCALE_FACTOR] ?: 1.08f,
            focusGlowEnabled = p[FOCUS_GLOW_ENABLED] ?: true,
            focusGlowColor = p[FOCUS_GLOW_COLOR] ?: 0xFF38BDF8.toInt(),
            focusBorderEnabled = p[FOCUS_BORDER_ENABLED] ?: true,
            focusBorderWidth = p[FOCUS_BORDER_WIDTH] ?: 2.5f,
            focusBorderColor = p[FOCUS_BORDER_COLOR] ?: 0xFFFFFFFF.toInt(),

            tabAutoRotateIntervalMinutes = p[TAB_ROTATE_INTERVAL_MINUTES] ?: 1,

            liveWallpaperEnabled = p[LIVE_WALLPAPER_ENABLED] ?: false,
            liveWallpaperIntervalMinutes = p[LIVE_WALLPAPER_INTERVAL] ?: 10,
            liveWallpaperSource = p[LIVE_WALLPAPER_SOURCE] ?: 0,
            liveWallpaperType = p[LIVE_WALLPAPER_TYPE] ?: "none",
            liveWallpaperCategory = p[LIVE_WALLPAPER_CATEGORY] ?: "الكل المتنوع",

            bottomBarEnabled = p[BOTTOM_BAR_ENABLED] ?: true,
            bottomBarHeight = p[BOTTOM_BAR_HEIGHT] ?: 56,
            bottomBarFontSize = p[BOTTOM_BAR_FONT_SIZE] ?: 13,
            bottomBarOpacity = p[BOTTOM_BAR_OPACITY] ?: 0.65f,
            bottomBarShowEventCounter = p[BOTTOM_BAR_SHOW_EVENT_COUNTER] ?: true,
            bottomBarShowBirthdayCounter = p[BOTTOM_BAR_SHOW_BIRTHDAY_COUNTER] ?: true,
            bottomBarShowReligiousEvents = p[BOTTOM_BAR_SHOW_RELIGIOUS_EVENTS] ?: true,
            bottomBarShowNationalEvents = p[BOTTOM_BAR_SHOW_NATIONAL_EVENTS] ?: true,
            bottomBarShowNextPrayer = p[BOTTOM_BAR_SHOW_NEXT_PRAYER] ?: true,
            bottomBarShowGlobalEvents = p[BOTTOM_BAR_SHOW_GLOBAL_EVENTS] ?: true,
            bottomBarShowTasks = p[BOTTOM_BAR_SHOW_TASKS] ?: true,
            bottomBarElementOrder = run {
                val stored = p[BOTTOM_BAR_ELEMENT_ORDER]?.split("::")?.filter { it.isNotBlank() }?.toMutableList()
                    ?: mutableListOf()
                listOf("prayer", "religious", "national", "global", "birthday", "tasks").forEach {
                    if (it !in stored) stored.add(it)
                }
                stored
            },
            showBottomTicker = p[SHOW_BOTTOM_TICKER] ?: true,
            showBottomEvents = p[SHOW_BOTTOM_EVENTS] ?: true,
            bottomBarsSwapped = p[BOTTOM_BARS_SWAPPED] ?: false,
            bottomBarMode = p[BOTTOM_BAR_MODE] ?: 0,
            swapTopBottomBars = p[SWAP_TOP_BOTTOM_BARS] ?: false,
            showTopDeviceSettings = p[SHOW_TOP_DEVICE_SETTINGS] ?: true,
            topBarButtonScale = p[TOP_BAR_BUTTON_SCALE] ?: 1.0f,
            topBarButtonShape = p[TOP_BAR_BUTTON_SHAPE] ?: 0,
            topBarOrder = topBarOrderFromRaw(p[TOP_BAR_ORDER]),
            imageSources = p[IMAGE_SOURCES] ?: emptySet(),
            customEvents = customEventsFromRaw(p[CUSTOM_EVENTS_RAW]),
            birthdays = birthdaysFromRaw(p[BIRTHDAYS_RAW]),

            cardTabOrder = tabOrderFromRaw(p[CARD_TAB_ORDER]),
            cardTabVisible = p[CARD_TAB_VISIBLE] ?: cardTabs.map { it.key }.toSet(),
            expansionTabOrder = tabOrderFromRaw(p[EXPANSION_TAB_ORDER]),
            expansionTabVisible = p[EXPANSION_TAB_VISIBLE] ?: cardTabs.map { it.key }.toSet(),

            showMainCard = p[SHOW_MAIN_CARD] ?: true,

            swapClockCard = p[SWAP_CLOCK_CARD] ?: false,

            forexPairs = p[FOREX_PAIRS] ?: emptySet(),

            newsCategory = p[NEWS_CATEGORY] ?: "country",
            newsEnabledSources = newsEnabledFromRaw(p[NEWS_ENABLED_SOURCES]),
            customNewsSources = customNewsFromRaw(p[CUSTOM_NEWS_SOURCES]),
        )
    }

    open suspend fun updateConfig(transform: (MutablePreferences) -> Unit) {
        context.dataStore.edit(transform)
    }

    open suspend fun setLocation(city: PalestinianCity) {
        context.dataStore.edit {
            it[CITY_NAME] = city.name
            it[CITY_LAT] = city.lat
            it[CITY_LON] = city.lon
            it[CITY_TZ] = city.timeZoneId
            // تحديث رمز الدولة تلقائياً حسب المدينة/الدولة المختارة
            it[COUNTRY_CODE] = countryCodeFor(city)
        }
    }

    suspend fun saveTasks(tasks: List<String>) {
        context.dataStore.edit { it[TASKS_RAW] = tasks.joinToString("||") }
    }

    suspend fun saveReminders(reminders: List<FamilyReminder>) {
        context.dataStore.edit {
            it[REMINDERS_RAW] = reminders.joinToString("||") { r -> "${r.id}::${r.name}::${r.month}::${r.day}" }
        }
    }

    suspend fun saveLastQuranRadioUrl(url: String) {
        context.dataStore.edit { it[LAST_QURAN_RADIO_URL] = url }
    }

    suspend fun saveLastQuranPosition(surah: Int, ayah: Int) {
        context.dataStore.edit {
            it[LAST_SURAH_NUMBER] = surah
            it[LAST_AYAH_NUMBER] = ayah
        }
    }

    suspend fun setCountry(code: String) { context.dataStore.edit { it[COUNTRY_CODE] = code } }
    suspend fun setFavoriteTeam(team: String) { context.dataStore.edit { it[FAVORITE_TEAM] = team } }
    suspend fun setAutoLocation(enabled: Boolean) { context.dataStore.edit { it[AUTO_LOCATION] = enabled } }

    suspend fun saveLiveWallpaperCategory(category: String) {
        context.dataStore.edit { it[LIVE_WALLPAPER_CATEGORY] = category }
    }

    suspend fun saveAppCustomNames(names: Map<String, String>) {
        context.dataStore.edit { it[APP_CUSTOM_NAMES] = "" }
    }

    suspend fun toggleFavoriteApp(packageName: String, add: Boolean) {
        context.dataStore.edit { prefs ->
            val current = (prefs[FAVORITE_APPS_RAW] ?: "").split("||").filter { it.isNotBlank() }.toMutableList()
            if (add) current += packageName else current -= packageName
            prefs[FAVORITE_APPS_RAW] = current.joinToString("||")
        }
    }

    suspend fun saveAppOrder(order: List<String>) {
        context.dataStore.edit { it[APP_ORDER_RAW] = order.joinToString("||") }
    }

    open suspend fun saveCustomEvents(events: List<CustomEvent>) {
        context.dataStore.edit {
            it[CUSTOM_EVENTS_RAW] = events.joinToString("||") { e -> "${e.id}::${e.name}::${e.hijriMonth}::${e.hijriDay}::${e.isRecurring}" }
        }
    }

    open suspend fun saveBirthdays(birthdays: List<Birthday>) {
        context.dataStore.edit {
            it[BIRTHDAYS_RAW] = birthdays.joinToString("||") { b -> "${b.id}::${b.name}::${b.month}::${b.day}" }
        }
    }
}

/**
 * مسودة محلية للإعدادات: تخزّن التغييرات في الذاكرة فقط، ولا تُكتب في DataStore
 * إلا عند استدعاء persist() (عند الضغط على «حفظ التغييرات»). هذا يمنع الكتابة
 * وإعادة تركيب الشجرة مع كل نقرة داخل الإعدادات.
 */
open class DraftLauncherPreferences(
    context: Context,
    private val onSnapshot: (Preferences) -> Unit
) : LauncherPreferences(context) {

    var snapshot: Preferences = emptyPreferences()
        private set

    fun seed(initial: Preferences) {
        snapshot = initial
        onSnapshot(initial)
    }

    override suspend fun updateConfig(transform: (MutablePreferences) -> Unit) {
        val draft = snapshot.toMutablePreferences()
        transform(draft)
        snapshot = draft
        onSnapshot(draft)
    }

    override suspend fun setLocation(city: PalestinianCity) {
        updateConfig {
            it[CITY_NAME] = city.name
            it[CITY_LAT] = city.lat
            it[CITY_LON] = city.lon
            it[CITY_TZ] = city.timeZoneId
            it[COUNTRY_CODE] = countryCodeFor(city)
        }
    }

    override suspend fun saveCustomEvents(events: List<CustomEvent>) {
        updateConfig {
            it[CUSTOM_EVENTS_RAW] = events.joinToString("||") { e -> "${e.id}::${e.name}::${e.hijriMonth}::${e.hijriDay}::${e.isRecurring}" }
        }
    }

    override suspend fun saveBirthdays(birthdays: List<Birthday>) {
        updateConfig {
            it[BIRTHDAYS_RAW] = birthdays.joinToString("||") { b -> "${b.id}::${b.name}::${b.month}::${b.day}" }
        }
    }

    suspend fun persist(dataStore: DataStore<Preferences>) {
        dataStore.updateData { snapshot }
    }
}

/**
 * تفضيلات تُحدّث الذاكرة فوراً (لاستجابة فورية داخل القسم الفرعي) ثم تكتب في DataStore
 * تلقائياً في الخلفية بعد تأخير [debounceMs] (افتراضياً 400ms). هذا يضمن وصول
 * config.imageSources فوراً إلى الواجهة وتشغيل الصور المرفقة والمصادر الخارجية مباشرةً،
 * دون إعادة رسم بقية الشاشة أو انتظار زر «حفظ».
 */
open class AutoSaveLauncherPreferences(
    context: Context,
    private val debounceMs: Long = 400L,
    private val onSnapshot: (Preferences) -> Unit = {}
) : LauncherPreferences(context) {

    // نطاق مستقل عن دورة حياة التركيب حتى تكتمل الكتابة المؤجلة حتى لو أُغلق القسم
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    @Volatile
    var snapshot: Preferences = emptyPreferences()
        private set

    private var persistJob: Job? = null

    fun seed(initial: Preferences) {
        snapshot = initial
        onSnapshot(initial)
    }

    override suspend fun updateConfig(transform: (MutablePreferences) -> Unit) {
        val draft = snapshot.toMutablePreferences()
        transform(draft)
        snapshot = draft
        onSnapshot(draft)
        schedulePersist()
    }

    override suspend fun setLocation(city: PalestinianCity) {
        updateConfig {
            it[CITY_NAME] = city.name
            it[CITY_LAT] = city.lat
            it[CITY_LON] = city.lon
            it[CITY_TZ] = city.timeZoneId
            it[COUNTRY_CODE] = countryCodeFor(city)
        }
    }

    override suspend fun saveCustomEvents(events: List<CustomEvent>) {
        updateConfig {
            it[CUSTOM_EVENTS_RAW] = events.joinToString("||") { e -> "${e.id}::${e.name}::${e.hijriMonth}::${e.hijriDay}::${e.isRecurring}" }
        }
    }

    override suspend fun saveBirthdays(birthdays: List<Birthday>) {
        updateConfig {
            it[BIRTHDAYS_RAW] = birthdays.joinToString("||") { b -> "${b.id}::${b.name}::${b.month}::${b.day}" }
        }
    }

    private fun schedulePersist() {
        persistJob?.cancel()
        persistJob = scope.launch {
            delay(debounceMs)
            val s = snapshot
            runCatching { context.dataStore.updateData { s } }
        }
    }
}
