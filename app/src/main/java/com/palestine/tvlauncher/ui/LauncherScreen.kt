package com.palestine.tvlauncher.ui

import android.content.Context
import android.content.Intent
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.net.Uri
import android.os.PowerManager
import android.provider.Settings
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Apps
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.EventNote
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.ViewCompact
import androidx.compose.material.icons.filled.WbSunny
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.AbsoluteAlignment
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.key.*
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.unit.TextUnit
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import coil.compose.AsyncImage
import coil.compose.LocalImageLoader
import coil.request.ImageRequest
import android.graphics.Bitmap
import android.graphics.drawable.BitmapDrawable
import com.palestine.tvlauncher.R
import com.palestine.tvlauncher.data.TvAppInfo
import com.palestine.tvlauncher.data.AppManager
import com.palestine.tvlauncher.data.AdhanManager
import com.palestine.tvlauncher.data.LauncherConfig
import com.palestine.tvlauncher.data.LauncherPreferences
import com.palestine.tvlauncher.data.FamilyReminder
import com.palestine.tvlauncher.data.topBarToolKeys
import com.palestine.tvlauncher.data.PalestineData
import com.palestine.tvlauncher.data.HadithRepository
import com.palestine.tvlauncher.network.GitHubUpdateInfo
import com.palestine.tvlauncher.network.LiveFeedState
import com.palestine.tvlauncher.network.LiveRepository
import com.palestine.tvlauncher.network.WeatherDetail
import com.palestine.tvlauncher.network.NewsArticle
import com.palestine.tvlauncher.network.EspnMatch
import com.palestine.tvlauncher.network.EspnStanding
import com.palestine.tvlauncher.network.QuranRadio
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.*
import kotlin.math.cos
import kotlin.math.sin

private const val QURAN_DEFAULT_STREAM = "https://stream.radiojar.com/8s5u5tpdtwzuv"

// رابط صورة خلفية احتياطي موثوق وعالي الدقة (يُستخدم تلقائياً إذا تعذر تحميل الخلفية الحية/الخارجية)
private const val FALLBACK_WALLPAPER_URL =
    "https://images.unsplash.com/photo-1506905925346-21bda4d32df4?w=1920&q=80"

// ألوان ثابتة لرسم الساعة (خارج حلقة الرسم حتى لا يُعاد تخصيصها كل ثانية)
private val ClockFaceBg = Color(0x80000000)
private val ClockFaceRing = Color(0xFF38BDF8)
private val ClockHourHand = Color.White
private val ClockMinHand = Color(0xFFE2E8F0)
private val ClockSecHand = Color(0xFFFBBF24)

private fun toLatinDigits(input: String): String {
    val arabic = charArrayOf('٠', '١', '٢', '٣', '٤', '٥', '٦', '٧', '٨', '٩')
    val sb = StringBuilder()
    for (c in input) {
        val idx = arabic.indexOf(c)
        if (idx >= 0) sb.append(idx) else sb.append(c)
    }
    return sb.toString()
}

private fun isAnyPrayerAtTime(nowMins: Int, prayers: List<Pair<String, String>>): Boolean {
    return prayers.any { (_, timeStr) ->
        val parts = timeStr.split(":")
        parts.size >= 2 && parts[0].toIntOrNull() == null == false && parts[1].toIntOrNull() == null == false
            && parts[0].toIntOrNull()!! * 60 + parts[1].toIntOrNull()!! == nowMins
    }
}

// هل زر الأداة العلوي (بمفتاحه) ظاهر حسب الإعدادات؟
private fun isTopToolVisible(key: String, config: LauncherConfig): Boolean = when (key) {
    "wifi" -> config.showTopWifi
    "book" -> config.showTopQuranBook
    "quran" -> config.showTopQuranRadio
    "screensaver" -> config.showTopScreensaver
    "deviceSettings" -> config.showTopDeviceSettings
    "hadith" -> config.showTopHadith
    else -> false
}

@Composable
fun ArabicClockDisplay(timeZoneId: String, clockStyle: Int, modifier: Modifier = Modifier) {
    // حالة على مستوى الدقيقة فقط: الأب لا يُعاد تركيبه كل ثانية، بل كل دقيقة
    var minuteTick by remember { mutableLongStateOf(System.currentTimeMillis()) }

    LaunchedEffect(Unit) {
        while (true) {
            val now = System.currentTimeMillis()
            minuteTick = now
            delay(60_000L - (now % 60_000L))
        }
    }

    val tz = remember(timeZoneId) { TimeZone.getTimeZone(timeZoneId) }
    val cal = remember(minuteTick, tz) {
        Calendar.getInstance(tz).apply { this.timeInMillis = minuteTick }
    }

    val hhmm = remember(minuteTick / 60000L, tz) {
        val sdf = SimpleDateFormat("hh:mm", Locale.US).apply { timeZone = tz }
        PalestineData.toArabicDigits(sdf.format(Date(minuteTick)))
    }
    val amPm = remember(cal.get(Calendar.AM_PM)) {
        if (cal.get(Calendar.AM_PM) == Calendar.AM) "ص" else "م"
    }

    Box(modifier = modifier) {
        when (clockStyle) {
            1 -> Surface(
                shape = RoundedCornerShape(24.dp),
                color = Color.Black.copy(alpha = 0.55f),
                border = BorderStroke(1.5.dp, Color(0xFF38BDF8).copy(alpha = 0.45f))
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 24.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.Bottom
                ) {
                    Text(hhmm, fontSize = 66.sp, fontWeight = FontWeight.Bold, color = Color.White, fontFamily = AppFontCache.thmanyah, style = LocalTextStyle.current.copy(fontFeatureSettings = "tnum"))
                    Spacer(modifier = Modifier.width(8.dp))
                    Column(modifier = Modifier.width(44.dp).padding(bottom = 10.dp)) {
                        ClockSecondsText(timeZoneId = timeZoneId, fontSize = 22.sp, fontWeight = FontWeight.Bold, color = Color(0xFF38BDF8))
                        Text(amPm, fontSize = 16.sp, color = Color(0xFFFBBF24))
                    }
                }
            }
            2 -> {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                    ClockFaceCanvas(timeZoneId = timeZoneId)
                    Text(hhmm, fontSize = 54.sp, fontWeight = FontWeight.Bold, color = Color.White, fontFamily = AppFontCache.thmanyah, style = LocalTextStyle.current.copy(fontFeatureSettings = "tnum"))
                }
            }
            3 -> Column(horizontalAlignment = Alignment.End) {
                val parts = hhmm.split(":")
                Text(parts.getOrElse(0) { "١٢" }, fontSize = 68.sp, fontWeight = FontWeight.ExtraBold, color = Color.White, lineHeight = 66.sp, fontFamily = AppFontCache.thmanyah, style = LocalTextStyle.current.copy(fontFeatureSettings = "tnum"))
                Text(parts.getOrElse(1) { "٠٠" }, fontSize = 68.sp, fontWeight = FontWeight.ExtraBold, color = Color(0xFF38BDF8), lineHeight = 66.sp, fontFamily = AppFontCache.thmanyah, style = LocalTextStyle.current.copy(fontFeatureSettings = "tnum"))
            }
            else -> Row(verticalAlignment = Alignment.Bottom) {
                Text(hhmm, fontSize = 74.sp, fontWeight = FontWeight.Bold, color = Color.White, letterSpacing = (-1).sp, fontFamily = AppFontCache.thmanyah, style = LocalTextStyle.current.copy(fontFeatureSettings = "tnum"))
                Spacer(modifier = Modifier.width(8.dp))
                Column(modifier = Modifier.width(44.dp).padding(bottom = 12.dp)) {
                    ClockSecondsText(timeZoneId = timeZoneId, fontSize = 22.sp, fontWeight = FontWeight.Bold, color = Color(0xFF38BDF8))
                    Text(amPm, fontSize = 16.sp, fontWeight = FontWeight.SemiBold, color = Color(0xFFFBBF24))
                }
            }
        }
    }
}

// مكوّن فرعي يملك حالة الثواني وحده: يُعاد تركيبه كل ثانية فقط، دون المساس بالأب
@Composable
private fun ClockSecondsText(
    timeZoneId: String,
    fontSize: TextUnit,
    fontWeight: FontWeight,
    color: Color
) {
    var timeMillis by remember { mutableLongStateOf(System.currentTimeMillis()) }

    LaunchedEffect(Unit) {
        while (true) {
            timeMillis = System.currentTimeMillis()
            delay(1000L - (timeMillis % 1000L))
        }
    }

    val tz = remember(timeZoneId) { TimeZone.getTimeZone(timeZoneId) }
    val ss = remember(timeMillis / 1000L, tz) {
        val sdf = SimpleDateFormat("ss", Locale.US).apply { timeZone = tz }
        PalestineData.toArabicDigits(sdf.format(Date(timeMillis)))
    }
    Text(ss, fontSize = fontSize, fontWeight = fontWeight, color = color, fontFamily = AppFontCache.thmanyah, style = LocalTextStyle.current.copy(fontFeatureSettings = "tnum"))
}

// مكوّن فرعي يملك حالة الرسم كل ثانية (عقرب الثواني) دون إعادة تركيب الأب
@Composable
private fun ClockFaceCanvas(timeZoneId: String) {
    var timeMillis by remember { mutableLongStateOf(System.currentTimeMillis()) }

    LaunchedEffect(Unit) {
        while (true) {
            timeMillis = System.currentTimeMillis()
            delay(1000L - (timeMillis % 1000L))
        }
    }

    val tz = remember(timeZoneId) { TimeZone.getTimeZone(timeZoneId) }
    val cal = remember(timeMillis, tz) {
        Calendar.getInstance(tz).apply { this.timeInMillis = timeMillis }
    }
    val sec = cal.get(Calendar.SECOND)
    val min = cal.get(Calendar.MINUTE)
    val hr = cal.get(Calendar.HOUR)
    Canvas(modifier = Modifier.size(116.dp)) {
        val r = size.minDimension / 2f
        val center = Offset(r, r)
        drawCircle(ClockFaceBg, radius = r)
        drawCircle(ClockFaceRing, radius = r, style = Stroke(width = 3.dp.toPx()))
        val hrAngle = Math.toRadians(((hr + min / 60f) * 30f - 90f).toDouble())
        val minAngle = Math.toRadians((min * 6f - 90f).toDouble())
        val secAngle = Math.toRadians((sec * 6f - 90f).toDouble())
        drawLine(ClockHourHand, center, Offset(center.x + (r * 0.5f * cos(hrAngle)).toFloat(), center.y + (r * 0.5f * sin(hrAngle)).toFloat()), strokeWidth = 4.dp.toPx(), cap = StrokeCap.Round)
        drawLine(ClockMinHand, center, Offset(center.x + (r * 0.72f * cos(minAngle)).toFloat(), center.y + (r * 0.72f * sin(minAngle)).toFloat()), strokeWidth = 3.dp.toPx(), cap = StrokeCap.Round)
        drawLine(ClockSecHand, center, Offset(center.x + (r * 0.82f * cos(secAngle)).toFloat(), center.y + (r * 0.82f * sin(secAngle)).toFloat()), strokeWidth = 1.5.dp.toPx(), cap = StrokeCap.Round)
    }
}

// سطر التاريخ في مكوّن مستقل صغير حتى لا يُعاد رسم الشاشة الرئيسية عند تحديث الوقت
@Composable
private fun HomeDateLine(dateString: String) {
    if (dateString.isEmpty()) return
    Text(
        text = dateString,
        fontSize = 18.sp,
        color = Color(0xFFE2E8F0),
        fontFamily = AppFontCache.notoNaskh,
        textAlign = TextAlign.Center,
        modifier = Modifier.fillMaxWidth().padding(top = 6.dp)
    )
}

@Composable
private fun TopBarSlot(
    context: Context,
    config: LauncherConfig,
    isWifiConnected: Boolean,
    isQuranPlaying: Boolean,
    isQuranBuffering: Boolean,
    updateInfo: GitHubUpdateInfo?,
    showToolsMenu: Boolean,
    onOpenWifi: () -> Unit,
    onToggleQuran: () -> Unit,
    onOpenQuranBook: () -> Unit,
    onOpenScreensaver: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenApps: () -> Unit,
    onTriggerUpdate: () -> Unit,
    onToggleTools: () -> Unit,
    onDismissTools: () -> Unit,
    headerFocusRequester: FocusRequester,
    settingsFocusRequester: FocusRequester,
    appsFocusRequester: FocusRequester,
    toolsFocusRequester: FocusRequester,
    wifiFocusRequester: FocusRequester,
    quranFocusRequester: FocusRequester,
    bookFocusRequester: FocusRequester,
    screensaverFocusRequester: FocusRequester,
    hadithFocusRequester: FocusRequester,
    deviceSettingsFocusRequester: FocusRequester,
    dhikrFocusRequester: FocusRequester,
    toolsMenuContent: @Composable () -> Unit
) {
    Box(modifier = Modifier.onKeyEvent { event ->
        if (event.type == KeyEventType.KeyDown && event.key == Key.DirectionDown) {
            onDismissTools()
            runCatching { dhikrFocusRequester.requestFocus() }
            true
        } else false
    }) {
        TopControlBar(
            config = config,
            isWifiConnected = isWifiConnected,
            isQuranPlaying = isQuranPlaying,
            isQuranBuffering = isQuranBuffering,
            updateInfo = updateInfo,
            onOpenWifi = onOpenWifi,
            onToggleQuran = onToggleQuran,
            onOpenQuranBook = onOpenQuranBook,
            onOpenScreensaver = onOpenScreensaver,
            onOpenSettings = onOpenSettings,
            onOpenApps = onOpenApps,
            onTriggerUpdate = onTriggerUpdate,
            onToggleTools = onToggleTools,
            headerFocusRequester = headerFocusRequester,
            settingsFocusRequester = settingsFocusRequester,
            appsFocusRequester = appsFocusRequester,
            toolsFocusRequester = toolsFocusRequester,
            wifiFocusRequester = wifiFocusRequester,
            quranFocusRequester = quranFocusRequester,
            bookFocusRequester = bookFocusRequester,
            screensaverFocusRequester = screensaverFocusRequester,
            toolsMenuContent = toolsMenuContent
        )
    }
}

@Composable
private fun BottomBarSlot(
    config: LauncherConfig,
    prayerInfo: PalestineData.PrayerDisplay,
    liveFeed: LiveFeedState,
    forexRates: Map<String, Pair<Double, Boolean>>,
    cryptoPrices: List<Triple<String, String, String>>,
    newsTitles: List<String>,
    hadithText: String,
    dominantColor: Color,
    paused: Boolean
) {
    val showForex = config.showBottomTicker && config.bottomBarMode != 5
    val showEvents = config.showBottomEvents && config.bottomBarEnabled
    // شريط المعلومات والمهام والتذكيرات أولاً، مباشرةً فوق شريط الفوركس
    if (showEvents) {
        BottomEventsBar(config = config, prayerInfo = prayerInfo)
        if (showForex) Spacer(modifier = Modifier.height(8.dp))
    }
    if (showForex) {
        ForexTickerBar(
            config = config,
            liveFeed = liveFeed,
            forexRates = forexRates,
            cryptoPrices = cryptoPrices,
            mode = config.bottomBarMode,
            newsTitles = newsTitles,
            hadithText = hadithText,
            dominantColor = dominantColor,
            paused = paused
        )
    }
}

@Composable
private fun RowScope.MainCardSlot(
    config: LauncherConfig,
    prayerInfo: PalestineData.PrayerDisplay,
    liveFeed: LiveFeedState,
    hijriDate: String,
    gregorianDate: String,
    weatherDetail: WeatherDetail?,
    newsArticles: List<NewsArticle>,
    espnMatches: List<EspnMatch>,
    espnStandings: List<EspnStanding>,
    forexRates: Map<String, Pair<Double, Boolean>>,
    cryptoPrices: List<Triple<String, String, String>>,
    quranRadios: List<QuranRadio>,
    dominantColor: Color,
    cardFocusRequester: FocusRequester,
    onAddTask: (String) -> Unit,
    onRemoveTask: (String) -> Unit,
    onAddReminder: (FamilyReminder) -> Unit,
    onExpandTab: (String) -> Unit,
    onExpand: (Boolean) -> Unit,
    onOpenAthkar: () -> Unit
) {
    if (!config.showMainCard) return
    // عرض البطاقة 48% من الشاشة بحد أقصى 760dp، وتوسيط عمودي في منتصف منطقتها فوق شريط التطبيقات
    val cardWidthDp = (LocalConfiguration.current.screenWidthDp * 0.48f).coerceAtMost(760f)
    Box(
        modifier = Modifier
            .absolutePadding(right = 24.dp)
            .width(cardWidthDp.dp)
            .fillMaxHeight(),
        contentAlignment = AbsoluteAlignment.CenterRight
    ) {
        InteractiveTabsCard(
            modifier = Modifier
                .fillMaxWidth()
                .wrapContentHeight()
                .padding(horizontal = 24.dp)
                .graphicsLayer {
                    translationX = config.cardOffsetX
                    translationY = config.cardOffsetY
                    scaleX = config.cardScale
                    scaleY = config.cardScale
                },
            config = config,
            prayerInfo = prayerInfo,
            liveFeed = liveFeed,
            hijriDate = hijriDate,
            gregorianDate = gregorianDate,
            weatherDetail = weatherDetail,
            newsArticles = newsArticles,
            espnMatches = espnMatches,
            espnStandings = espnStandings,
            forexRates = forexRates,
            cryptoPrices = cryptoPrices,
            quranRadios = quranRadios,
            onAddTask = onAddTask,
            onRemoveTask = onRemoveTask,
            onAddReminder = onAddReminder,
            onExpandTab = onExpandTab,
            onExpand = onExpand,
            onOpenAthkar = onOpenAthkar,
            dominantColor = dominantColor,
            cardFocusRequester = cardFocusRequester
        )
    }
}

@Composable
private fun RowScope.ClockSlot(
    config: LauncherConfig,
    hijriDate: String,
    gregorianDate: String,
    liveFeed: LiveFeedState,
    weatherDetail: WeatherDetail?,
    dhikrFocusRequester: FocusRequester,
    cardFocusRequester: FocusRequester,
    onOpenAdhkar: () -> Unit
) {
    Column(
        modifier = Modifier
            .weight(if (config.showMainCard) 0.46f else 1f)
            .fillMaxWidth()
            .graphicsLayer {
                translationX = config.clockOffsetX
                translationY = config.clockOffsetY
                scaleX = config.clockScale
                scaleY = config.clockScale
            },
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        ArabicClockDisplay(timeZoneId = config.cityTimeZone, clockStyle = config.clockStyle)
        val dateString = when (config.dateDisplayMode) {
            0 -> "$hijriDate  |  $gregorianDate"
            1 -> hijriDate
            2 -> gregorianDate
            else -> ""
        }
        HomeDateLine(dateString = dateString)

        Spacer(modifier = Modifier.height(12.dp))

        Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(modifier = Modifier.onKeyEvent { event ->
                if (event.type == KeyEventType.KeyDown && event.key == Key.DirectionRight) {
                    runCatching { cardFocusRequester.requestFocus() }
                    true
                } else false
            }) {
                PillActionButton(
                    label = "أذكار الصباح والمساء",
                    icon = Icons.Default.AutoAwesome,
                    onClick = onOpenAdhkar,
                    focusRequester = dhikrFocusRequester
                )
            }
            Surface(
                shape = CircleShape,
                color = Color.Black.copy(alpha = 0.50f),
                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.18f))
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Default.WbSunny, contentDescription = null, tint = Color(0xFFFBBF24), modifier = Modifier.size(20.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = PalestineData.toArabicDigits("${liveFeed.currentTemp.ifBlank { weatherDetail?.currentTemp ?: "" }} ${config.cityName}"),
                        color = Color.White,
                        fontSize = 14.sp
                    )
                }
            }
        }
    }
}

@Composable
fun LauncherScreen() {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val prefs = remember { LauncherPreferences(context) }
    val scope = rememberCoroutineScope()

    LiveRepository.init(context)

    val config by prefs.configFlow.collectAsState(initial = LauncherConfig())
    var installedApps by remember { mutableStateOf<List<TvAppInfo>>(emptyList()) }
    val effectiveOrder = if (config.appOrder.isNotEmpty()) config.appOrder else installedApps.map { it.packageName }
    // خريطة سريعة بدل البحث المتكرر بـ indexOf داخل الترتيب
    val orderIndex = remember(effectiveOrder) { effectiveOrder.withIndex().associate { (i, pkg) -> pkg to i } }
    val orderedApps = remember(installedApps, orderIndex) {
        installedApps.sortedBy { orderIndex[it.packageName] ?: Int.MAX_VALUE }
    }
    var liveFeed by remember { mutableStateOf(LiveFeedState()) }
    var prayerInfo by remember { mutableStateOf(PalestineData.PrayerDisplay()) }
    var updateInfo by remember { mutableStateOf<GitHubUpdateInfo?>(null) }
    var weatherDetail by remember { mutableStateOf<WeatherDetail?>(null) }
    var newsArticles by remember { mutableStateOf<List<NewsArticle>>(emptyList()) }
    var espnMatches by remember { mutableStateOf<List<EspnMatch>>(emptyList()) }
    var espnStandings by remember { mutableStateOf<List<EspnStanding>>(emptyList()) }
    var forexRates by remember { mutableStateOf<Map<String, Pair<Double, Boolean>>>(emptyMap()) }
    var cryptoPrices by remember { mutableStateOf<List<Triple<String, String, String>>>(emptyList()) }
    var quranRadios by remember { mutableStateOf<List<QuranRadio>>(emptyList()) }

    var isWifiConnected by remember { mutableStateOf(true) }
    var isVpnActive by remember { mutableStateOf(false) }
    var isQuranPlaying by remember { mutableStateOf(false) }
    var isQuranBuffering by remember { mutableStateOf(false) }
    var manualQuranOverride by remember { mutableStateOf<Boolean?>(null) }
    var isAppInForeground by remember { mutableStateOf(true) }
    var isScreensaverMode by remember { mutableStateOf(false) }
    var isScreensaverEditMode by remember { mutableStateOf(false) }
    var isLiveEditMode by remember { mutableStateOf(false) }
var showSettingsDrawer by remember { mutableStateOf(false) }
    var showAdhkarDialog by remember { mutableStateOf(false) }
    var showQuranDialog by remember { mutableStateOf(false) }
    var showHadithDialog by remember { mutableStateOf(false) }
    var showUpdateDialog by remember { mutableStateOf(false) }
    var tabCardExpanded by remember { mutableStateOf(false) }
    var expandedDialog by remember { mutableStateOf<String?>(null) }
    var showAppMenu by remember { mutableStateOf(false) }
    var menuApp by remember { mutableStateOf<TvAppInfo?>(null) }
    var showAllAppsGrid by remember { mutableStateOf(false) }
    var showToolsMenu by remember { mutableStateOf(false) }
    val screensaverFocusRequester = remember { FocusRequester() }
    BackHandler(enabled = showToolsMenu) {
        showToolsMenu = false
    }

    // FocusRequesters للواجهة الرئيسية
    val mainFocusRequester = remember { FocusRequester() }
    val headerFocusRequester = remember { FocusRequester() }
    val settingsFocusRequester = remember { FocusRequester() }
    val toolsFocusRequester = remember { FocusRequester() }
    val wifiFocusRequester = remember { FocusRequester() }
    val quranFocusRequester = remember { FocusRequester() }
    val bookFocusRequester = remember { FocusRequester() }
    val hadithFocusRequester = remember { FocusRequester() }
    val deviceSettingsFocusRequester = remember { FocusRequester() }
    val favoritesFocusRequester = remember { FocusRequester() }
    val gridFocusRequester = remember { FocusRequester() }
    val dhikrFocusRequester = remember { FocusRequester() }
    val appsBtnFocusRequester = remember { FocusRequester() }
    val cardFocusRequester = remember { FocusRequester() }

    // عند انبثاق القائمة العلوية: انتقل التركيز مباشرةً إلى أول زر يظهر بعد زر «الأدوات»
    LaunchedEffect(
        showToolsMenu, config.topBarOrder,
        config.showTopWifi, config.showTopQuranBook, config.showTopQuranRadio,
        config.showTopScreensaver, config.showTopDeviceSettings, config.showTopHadith
    ) {
        if (showToolsMenu) {
            // انتظار اكتمال رسم الإطار قبل طلب التركيز بدلاً من أي تأخير ثابت
            withFrameNanos { }
            val order = config.topBarOrder.ifEmpty { topBarToolKeys }
            // بصرياً (RTL) أول زر ظاهر بعد زر «الأدوات» هو آخر عنصر ظاهر في الترتيب
            val firstVisible = order.lastOrNull { key -> isTopToolVisible(key, config) }
            val requester = when (firstVisible) {
                "wifi" -> wifiFocusRequester
                "book" -> bookFocusRequester
                "quran" -> quranFocusRequester
                "screensaver" -> screensaverFocusRequester
                "deviceSettings" -> deviceSettingsFocusRequester
                "hadith" -> hadithFocusRequester
                else -> null
            }
            if (requester != null) runCatching { requester.requestFocus() }
        }
    }

    LaunchedEffect(Unit) {
        delay(150)
        runCatching { mainFocusRequester.requestFocus() }
    }

    // عند تغيير وضع التقليب من الإعدادات: أغلق البطاقة الموسّعة فوراً ليظهر مؤقت التقليب وشريط التقدم يعملان
    LaunchedEffect(config.cardFlipMode) {
        tabCardExpanded = false
    }

    // تذكير الأذان المرئي قبل الوقت
    var showAdhanReminder by remember { mutableStateOf(false) }
    var adhanReminderPrayer by remember { mutableStateOf("") }
    var adhanReminderMinsLeft by remember { mutableStateOf(0) }
    var lastReminderKey by remember { mutableStateOf<String?>(null) }

    val imagePickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        if (uri != null) {
            try {
                context.contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION)
            } catch (_: Exception) {}
            scope.launch {
                prefs.updateConfig { it[LauncherPreferences.CUSTOM_WALLPAPER_URI] = uri.toString() }
            }
        }
    }

val mediaPlayer = remember { MediaPlayer() }
    val powerManager = remember { context.getSystemService(Context.POWER_SERVICE) as PowerManager }
    val wakeLock = remember {
        powerManager.newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "PalestineTV:QuranAudio")
    }

    fun getQuranStreamUrls(primaryUrl: String): List<String> {
        return listOf(if (primaryUrl.isBlank() || !primaryUrl.startsWith("http")) QURAN_DEFAULT_STREAM else primaryUrl)
    }

    fun stopQuranStream() {
        try {
            if (mediaPlayer.isPlaying) mediaPlayer.stop()
            mediaPlayer.reset()
        } catch (_: Exception) {}
        isQuranBuffering = false
        isQuranPlaying = false
        if (wakeLock.isHeld) wakeLock.release()
    }

    fun tryStream(urlList: List<String>, index: Int) {
        if (index >= urlList.size) {
            isQuranBuffering = false
            isQuranPlaying = false
            if (wakeLock.isHeld) wakeLock.release()
            return
        }
        val streamUrl = urlList[index]
        try {
            isQuranBuffering = true
            isQuranPlaying = false
            mediaPlayer.reset()
            mediaPlayer.setAudioAttributes(
                AudioAttributes.Builder()
                    .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                    .setUsage(AudioAttributes.USAGE_MEDIA)
                    .build()
            )
            val headers = mapOf("User-Agent" to "Mozilla/5.0 (Linux; Android TV; PalestineTVLauncher) AppleWebKit/537.36")
            mediaPlayer.setDataSource(context, Uri.parse(streamUrl), headers)
            mediaPlayer.setOnPreparedListener {
                it.start()
                isQuranBuffering = false
                isQuranPlaying = true
                if (!wakeLock.isHeld) wakeLock.acquire(12 * 60 * 60 * 1000L)
            }
            mediaPlayer.setOnErrorListener { _, what, _ ->
                isQuranBuffering = false
                isQuranPlaying = false
                if (wakeLock.isHeld) wakeLock.release()
                scope.launch {
                    delay(1000)
                    if (isQuranPlaying || isQuranBuffering) return@launch
                    tryStream(urlList, index + 1)
                }
                true
            }
            mediaPlayer.setOnCompletionListener {
                isQuranBuffering = false
                isQuranPlaying = false
                if (wakeLock.isHeld) wakeLock.release()
            }
            mediaPlayer.prepareAsync()
        } catch (_: Exception) {
            isQuranBuffering = false
            isQuranPlaying = false
            if (wakeLock.isHeld) wakeLock.release()
            scope.launch {
                delay(1000)
                if (isQuranPlaying || isQuranBuffering) return@launch
                tryStream(urlList, index + 1)
            }
        }
    }

    fun startQuranStream(urls: List<String>) {
        val urlList = if (urls.isEmpty()) listOf(QURAN_DEFAULT_STREAM) else urls
        tryStream(urlList, 0)
    }

    fun startQuranStream(url: String) {
        val streamUrl = if (url.isBlank() || !url.startsWith("http")) QURAN_DEFAULT_STREAM else url
        tryStream(listOf(streamUrl), 0)
    }
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            isAppInForeground = event == Lifecycle.Event.ON_RESUME || event == Lifecycle.Event.ON_START
            if (event == Lifecycle.Event.ON_STOP && config.quranPlayMode == 1) stopQuranStream()
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            try { mediaPlayer.release() } catch (_: Exception) {}
            if (wakeLock.isHeld) wakeLock.release()
        }
    }

    // مصادر الصور (مستخرجة من SaudiTV) — تُحمَّل مرة واحدة وتُطبّق على الشاشة الرئيسية وشاشة التوقف
    var curatedWallpapers by remember { mutableStateOf<List<String>>(emptyList()) }
    LaunchedEffect(config.imageSources) {
        // تحميل الصور المرفقة محلياً فوراً حتى لا تختفي/تتوقف عند اختيار المصادر
        curatedWallpapers = LiveRepository.loadCuratedWallpapers(context)
        // ثم دمجها مع مصادر الشبكة المختارة (Bing/ويكيميديا/لوحات) جميعها معاً، دون الكتابة فوقها بقائمة فارغة
        val merged = LiveRepository.fetchWallpapersForSources(context, config.imageSources.ifEmpty { setOf("curated") })
        if (merged.isNotEmpty()) {
            curatedWallpapers = merged
        }
    }

    // مؤقت تغيير الخلفية تلقائياً بالدقائق
    LaunchedEffect(config.wallpaperIntervalMinutes, config.customWallpaperUri, config.imageSources, curatedWallpapers.size) {
        if (config.customWallpaperUri.isEmpty() && config.wallpaperIntervalMinutes > 0) {
            val totalOnline = curatedWallpapers.size
            if (totalOnline > 1) {
                // نبدأ من الفهرس الحالي ثم نزيده محلياً في كل دورة؛ لا نقرأ config.wallpaperIndex
                // داخل الحلقة لأنه لقطة ثابتة لا تتحدث، ما كان يعلق الصور المرفقة عند فهرس واحد.
                var idx = config.wallpaperIndex % totalOnline
                while (true) {
                    delay(config.wallpaperIntervalMinutes * 60_000L)
                    idx = (idx + 1) % totalOnline
                    prefs.updateConfig { it[LauncherPreferences.WALLPAPER_IDX] = idx }
                }
            }
        }
    }

    LaunchedEffect(
        config.quranPlayMode,
        config.quranScheduleStartHour,
        config.quranScheduleEndHour,
        config.quranStreamUrl,
        isScreensaverMode,
        isAppInForeground,
        manualQuranOverride
    ) {
        val streamUrls = getQuranStreamUrls(config.quranStreamUrl)
        if (manualQuranOverride != null) {
            if (manualQuranOverride == true && !isQuranPlaying && !isQuranBuffering) startQuranStream(streamUrls)
            if (manualQuranOverride == false && (isQuranPlaying || isQuranBuffering)) stopQuranStream()
            return@LaunchedEffect
        }
        when (config.quranPlayMode) {
            0 -> {}
            1 -> {
                if (isAppInForeground && !isScreensaverMode) {
                    if (!isQuranPlaying && !isQuranBuffering) startQuranStream(streamUrls)
                } else if (isQuranPlaying || isQuranBuffering) stopQuranStream()
            }
            2 -> {
                if (isScreensaverMode) {
                    if (!isQuranPlaying && !isQuranBuffering) startQuranStream(streamUrls)
                } else if (isQuranPlaying || isQuranBuffering) stopQuranStream()
            }
            3 -> {
                while (true) {
                    val cal = Calendar.getInstance(TimeZone.getTimeZone(config.cityTimeZone))
                    val hr = cal.get(Calendar.HOUR_OF_DAY)
                    val s = config.quranScheduleStartHour
                    val e = config.quranScheduleEndHour
                    val inRange = if (s <= e) hr in s until e else (hr >= s || hr < e)
                    if (inRange && !isQuranPlaying && !isQuranBuffering) startQuranStream(streamUrls)
                    else if (!inRange && (isQuranPlaying || isQuranBuffering)) stopQuranStream()
                    delay(30_000L)
                }
            }
        }
    }

    LaunchedEffect(Unit) {
        coroutineScope {
            val apps = withContext(Dispatchers.IO) {
                try { AppManager.loadInstalledApps(context) } catch (_: Exception) { emptyList() }
            }
            installedApps = apps

            val update = withContext(Dispatchers.IO) {
                null as GitHubUpdateInfo?
            }
            updateInfo = update
            if (updateInfo?.hasUpdate == true) showUpdateDialog = true

            val cm = context.getSystemService(ConnectivityManager::class.java)
            val caps = cm?.getNetworkCapabilities(cm.activeNetwork)
            isWifiConnected = caps?.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET) == true
            isVpnActive = caps?.hasTransport(NetworkCapabilities.TRANSPORT_VPN) == true
        }
    }

    LaunchedEffect(config.cityLat, config.cityLon, config.cityTimeZone, config.countryCode, config.favoriteTeam, config.newsCategory, config.newsEnabledSources, config.customNewsSources) {
        // إطلاق مهام الجلب داخل نطاق LaunchedEffect نفسه (ليس scope.launch الخارجي)
        coroutineScope {
            // الصلاة
            launch {
                val timings = LiveRepository.fetchPrayerTimings(config.cityLat, config.cityLon, config.cityTimeZone)
                if (timings != null) {
                    val prayerDisplay = PalestineData.PrayerDisplay(
                        fajr = PalestineData.toArabicDigits(timings["Fajr"] ?: "00:00"),
                        sunrise = PalestineData.toArabicDigits(timings["Sunrise"] ?: "00:00"),
                        dhuhr = PalestineData.toArabicDigits(timings["Dhuhr"] ?: "00:00"),
                        asr = PalestineData.toArabicDigits(timings["Asr"] ?: "00:00"),
                        maghrib = PalestineData.toArabicDigits(timings["Maghrib"] ?: "00:00"),
                        isha = PalestineData.toArabicDigits(timings["Isha"] ?: "00:00"),
                    )
                    prayerInfo = PalestineData.computeNextPrayer(prayerDisplay, config.cityTimeZone)
                }
            }

            // الطقس
            launch {
                val weather = LiveRepository.fetchWeather(config.cityLat, config.cityLon)
                weatherDetail = weather
                if (weather != null) {
                    liveFeed = liveFeed.copy(
                        currentTemp = weather.currentTemp,
                        dailyMax = weather.daily.firstOrNull()?.max ?: "",
                        dailyMin = weather.daily.firstOrNull()?.min ?: ""
                    )
                }
            }

            // المباريات (دائماً حتى لو كان الفريق المفضل فارغاً) + جدول الترتيب، ثم تقديم مباريات الفريق المفضل
            launch {
                val matches = LiveRepository.fetchEspnScoreboard()
                espnMatches = if (config.favoriteTeam.isNotBlank()) {
                    matches.sortedByDescending {
                        it.homeTeam.contains(config.favoriteTeam, ignoreCase = true) ||
                            it.awayTeam.contains(config.favoriteTeam, ignoreCase = true)
                    }
                } else matches
                espnStandings = LiveRepository.fetchEspnStandings()
            }

            // الأخبار
            launch {
                newsArticles = LiveRepository.fetchNews(
                    country = config.countryCode,
                    category = config.newsCategory,
                    customSources = config.customNewsSources,
                    enabledIds = config.newsEnabledSources[config.newsCategory] ?: emptySet()
                )
            }

            // الفوركس (اتجاه التغير الحقيقي)
            launch {
                val rates = LiveRepository.fetchForex()
                forexRates = rates
                val priceMap = rates.map { (pair, quote) ->
                    pair to Pair(PalestineData.toArabicDigits(String.format(Locale.US, "%.4f", quote.first)), quote.second)
                }.toMap()
                liveFeed = liveFeed.copy(prices = liveFeed.prices + priceMap)
            }

            // العملات الرقمية
            launch {
                val crypto = LiveRepository.fetchCrypto()
                cryptoPrices = crypto
                val cryptoMap = crypto.map { (symbol, price, change) ->
                    val changePercent = change.toDoubleOrNull() ?: 0.0
                    symbol to Pair(PalestineData.toArabicDigits(price), changePercent >= 0)
                }.toMap()
                liveFeed = liveFeed.copy(prices = liveFeed.prices + cryptoMap)
            }

            // إذاعات القرآن
            launch {
                quranRadios = LiveRepository.fetchQuranRadios(context)
            }
        }
    }

    // العدّ التنازلي للصلاة (remainingText) معزول داخل بطاقة المعلومات حتى لا يُعاد رسم الشاشة كل دقيقة

    // تهيئة مدير الأذان وتحديث مواقيت الصلاة
    LaunchedEffect(Unit) {
        AdhanManager.init(context)
    }

    LaunchedEffect(prayerInfo, config.cityTimeZone) {
        AdhanManager.setPrayerTimes(
            mapOf(
                "الفجر" to toLatinDigits(prayerInfo.fajr),
                "الشروق" to toLatinDigits(prayerInfo.sunrise),
                "الظهر" to toLatinDigits(prayerInfo.dhuhr),
                "العصر" to toLatinDigits(prayerInfo.asr),
                "المغرب" to toLatinDigits(prayerInfo.maghrib),
                "العشاء" to toLatinDigits(prayerInfo.isha)
            )
        )
    }

    // مراقبة دخول وقت الصلاة لتشغيل الأذان تلقائياً وإظهار تذكير مرئي قبله
    var lastAdhanKey by remember { mutableStateOf<String?>(null) }
    LaunchedEffect(config.cityTimeZone, config.adhanEnabled, config.adhanPlayFajrOnly, config.adhanReminderMinutes, config.adhanMuadhinId, config.adhanLengthMode, config.adhanVolume) {
        while (true) {
            if (config.adhanEnabled) {
                val tz = TimeZone.getTimeZone(config.cityTimeZone)
                val now = Calendar.getInstance(tz)
                val nowMins = now.get(Calendar.HOUR_OF_DAY) * 60 + now.get(Calendar.MINUTE)
                val dayOfYear = now.get(Calendar.DAY_OF_YEAR)
                val prayers = listOf(
                    "الفجر" to toLatinDigits(prayerInfo.fajr),
                    "الظهر" to toLatinDigits(prayerInfo.dhuhr),
                    "العصر" to toLatinDigits(prayerInfo.asr),
                    "المغرب" to toLatinDigits(prayerInfo.maghrib),
                    "العشاء" to toLatinDigits(prayerInfo.isha)
                )
                var reminderActive = false
                for ((name, timeStr) in prayers) {
                    val parts = timeStr.split(":")
                    if (parts.size >= 2) {
                        val h = parts[0].toIntOrNull() ?: continue
                        val m = parts[1].toIntOrNull() ?: continue
                        val prayerMins = h * 60 + m
                        val minsUntil = (prayerMins - nowMins + 24 * 60) % (24 * 60)
                        val reminder = config.adhanReminderMinutes
                        val isAtTime = minsUntil == 0
                        val isReminder = reminder > 0 && minsUntil > 0 && minsUntil <= reminder
                        val fajrOnly = config.adhanPlayFajrOnly && name != "الفجر"
                        if (isAtTime && !fajrOnly) {
                            val key = "$dayOfYear-$name-a"
                            if (lastAdhanKey != key) {
                                lastAdhanKey = key
                                showAdhanReminder = false
                                scope.launch {
                                    AdhanManager.playAdhan(context, name, config.adhanMuadhinId, config.adhanLengthMode, config.adhanVolume)
                                }
                            }
                        } else if (isReminder && !fajrOnly) {
                            val key = "$dayOfYear-$name-r"
                            if (lastReminderKey != key) {
                                lastReminderKey = key
                                showAdhanReminder = true
                                adhanReminderPrayer = name
                                adhanReminderMinsLeft = minsUntil
                                reminderActive = true
                            }
                        }
                    }
                }
                if (!reminderActive && !isAnyPrayerAtTime(nowMins, prayers)) {
                    showAdhanReminder = false
                }
            }
            delay(20_000L)
        }
    }

    DisposableEffect(Unit) {
        onDispose { AdhanManager.release() }
    }

    val (hijriDate, gregorianDate) = remember(config.cityTimeZone) {
        PalestineData.getFormattedDates(config.cityTimeZone)
    }

    val activeWallpaperModel: Any? = remember(config.customWallpaperUri, config.wallpaperIndex, curatedWallpapers) {
        if (config.customWallpaperUri.isNotEmpty()) {
            Uri.parse(config.customWallpaperUri)
        } else if (curatedWallpapers.isNotEmpty()) {
            curatedWallpapers.getOrElse(config.wallpaperIndex % curatedWallpapers.size) { curatedWallpapers.first() }
        } else {
            // صورة محلية جاهزة تُرسم في أول إطار لمنع الشاشة السوداء قبل تحميل الخلفيات
            R.drawable.ic_banner_hd
        }
    }

    // عند تعذر تحميل الخلفية الحية/الخارجية نفعّل الرابط الاحتياطي تلقائياً، ثم صورة محلية HD مضمونة لمنع الشاشة السوداء
    var wallpaperLoadFailed by remember { mutableStateOf(false) }
    LaunchedEffect(activeWallpaperModel) { wallpaperLoadFailed = false }
    val effectiveWallpaperModel: Any? = when {
        activeWallpaperModel == null -> null
        wallpaperLoadFailed -> FALLBACK_WALLPAPER_URL
        else -> activeWallpaperModel
    }

    // استخراج اللون السائد من خلفية الشاشة الحالية لتكيّف البطاقة الزجاجية معه
    var wallpaperDominant by remember { mutableStateOf(Color(0xFF9DB8F2)) }
    val dominantImageLoader = LocalImageLoader.current
    LaunchedEffect(effectiveWallpaperModel) {
        val model = effectiveWallpaperModel ?: return@LaunchedEffect
        // فك ترميز الخلفية واستخراج اللون السائد بالكامل على خيط IO (تصغير 32x32) حتى يفتح اللانشر فوراً
        val dominant = withContext(Dispatchers.IO) {
            try {
                val request = ImageRequest.Builder(context)
                    .data(model)
                    .allowHardware(false)
                    .build()
                val result = dominantImageLoader.execute(request)
                val drawable = result.drawable
                if (drawable is BitmapDrawable) {
                    val bmp = drawable.bitmap
                    if (bmp.width > 0 && bmp.height > 0) {
                        val scaled = Bitmap.createScaledBitmap(bmp, 32, 32, true)
                        var rSum = 0L
                        var gSum = 0L
                        var bSum = 0L
                        var py = 0
                        while (py < 32) {
                            var px = 0
                            while (px < 32) {
                                val p = scaled.getPixel(px, py)
                                rSum += (p shr 16) and 0xFF
                                gSum += (p shr 8) and 0xFF
                                bSum += p and 0xFF
                                px++
                            }
                            py++
                        }
                        scaled.recycle()
                        Color((rSum / 1024L).toInt(), (gSum / 1024L).toInt(), (bSum / 1024L).toInt())
                    } else null
                } else null
            } catch (_: Exception) {
                null
            }
        }
        if (dominant != null) wallpaperDominant = dominant
    }

    val pageBgBrush = remember {
        Brush.verticalGradient(listOf(Color(0xFF070D19), Color(0xFF0F172A), Color(0xFF081226)))
    }
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(pageBgBrush)
    ) {
        // شريط التذكير المرئي قبل الأذان
        if (showAdhanReminder) {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 26.dp, vertical = 10.dp)
                    .align(Alignment.Center),
                shape = RoundedCornerShape(14.dp),
                color = Color(0xFF7C3AED).copy(alpha = 0.92f),
                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.25f))
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 18.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Default.NotificationsActive,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(26.dp)
                    )
                    Spacer(modifier = Modifier.width(14.dp))
                    Column {
                        Text(
                            text = "تذكير الأذان - $adhanReminderPrayer",
                            color = Color.White,
                            fontWeight = FontWeight.Bold,
                            fontSize = 16.sp
                        )
                        Text(
                            text = "يُرفع الأذان بعد $adhanReminderMinsLeft دقيقة${if (adhanReminderMinsLeft > 1) "ات" else ""}",
                            color = Color.White.copy(alpha = 0.9f),
                            fontSize = 14.sp
                        )
                    }
                }
            }
        }

    if (activeWallpaperModel != null) {
            val bundledWallpaperFallback = painterResource(id = R.drawable.ic_banner_hd)
            val imageRequest = remember(effectiveWallpaperModel) {
                coil.request.ImageRequest.Builder(context)
                    .data(effectiveWallpaperModel)
                    .addHeader("User-Agent", com.palestine.tvlauncher.WALLPAPER_USER_AGENT)
                    .build()
            }
            AsyncImage(
                model = imageRequest,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                error = bundledWallpaperFallback,
                fallback = bundledWallpaperFallback,
                onError = { wallpaperLoadFailed = true },
                modifier = Modifier.fillMaxSize()
            )
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.28f))
            )
        }

        if (tabCardExpanded) {
            InteractiveTabsCard(
                modifier = Modifier.fillMaxSize(),
                config = config,
                prayerInfo = prayerInfo,
                liveFeed = liveFeed,
                hijriDate = hijriDate,
                gregorianDate = gregorianDate,
                weatherDetail = weatherDetail,
                newsArticles = newsArticles,
                espnMatches = espnMatches,
                espnStandings = espnStandings,
                forexRates = forexRates,
                cryptoPrices = cryptoPrices,
                quranRadios = quranRadios,
                onAddTask = { task -> scope.launch { prefs.saveTasks(config.tasks + task) } },
                onRemoveTask = { task -> scope.launch { prefs.saveTasks(config.tasks - task) } },
                onAddReminder = { rem -> scope.launch { prefs.saveReminders(config.reminders + rem) } },
                        onExpandTab = { key -> expandedDialog = key },
                        onExpand = { tabCardExpanded = it },
                        onOpenAthkar = { showAdhkarDialog = true },
                        dominantColor = wallpaperDominant,
                        expanded = true
                    )
        } else if (isScreensaverMode) {
            ScreensaverView(
                timeZoneId = config.cityTimeZone,
                hijri = hijriDate,
                gregorian = gregorianDate,
                prayerInfo = prayerInfo,
                config = config,
                isEditMode = isScreensaverEditMode,
                weatherDetail = weatherDetail,
                matches = espnMatches,
                forexRates = forexRates,
                cryptoPrices = cryptoPrices,
                onSaveOffsets = { ox, oy, sc ->
                    scope.launch {
                        prefs.updateConfig {
                            it[LauncherPreferences.SS_CLOCK_X] = ox
                            it[LauncherPreferences.SS_CLOCK_Y] = oy
                            it[LauncherPreferences.SS_CLOCK_SCALE] = sc
                        }
                    }
                    isScreensaverEditMode = false
                },
                onExit = { isScreensaverMode = false; isScreensaverEditMode = false }
            )
        } else {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(top = 16.dp),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                val topBarContent: @Composable () -> Unit = remember(
                    config, isWifiConnected, isQuranPlaying, isQuranBuffering, updateInfo, showToolsMenu
                ) {
                    {
                    TopBarSlot(
                        context = context,
                        config = config,
                        isWifiConnected = isWifiConnected,
                        isQuranPlaying = isQuranPlaying,
                        isQuranBuffering = isQuranBuffering,
                        updateInfo = updateInfo,
                        showToolsMenu = showToolsMenu,
                        onOpenWifi = { try { context.startActivity(Intent(Settings.ACTION_WIFI_SETTINGS)) } catch (_: Exception) {} },
                        onToggleQuran = {
                            if (isQuranPlaying || isQuranBuffering) {
                                manualQuranOverride = false
                                stopQuranStream()
                            } else {
                                manualQuranOverride = true
                                startQuranStream(getQuranStreamUrls(config.quranStreamUrl))
                            }
                        },
                        onOpenQuranBook = { showQuranDialog = true },
                        onOpenScreensaver = { isScreensaverMode = true },
                        onOpenSettings = { showSettingsDrawer = true },
                        onOpenApps = {
                            if (config.showDeviceGrid) {
                                showAllAppsGrid = !showAllAppsGrid
                                if (!showAllAppsGrid) {
                                    runCatching { favoritesFocusRequester.requestFocus() }
                                }
                            }
                        },
                        onTriggerUpdate = { showUpdateDialog = true },
                        onToggleTools = { showToolsMenu = !showToolsMenu },
                        onDismissTools = { showToolsMenu = false },
                        headerFocusRequester = headerFocusRequester,
                        settingsFocusRequester = settingsFocusRequester,
                        appsFocusRequester = appsBtnFocusRequester,
                        toolsFocusRequester = toolsFocusRequester,
                        wifiFocusRequester = wifiFocusRequester,
                        quranFocusRequester = quranFocusRequester,
                        bookFocusRequester = bookFocusRequester,
                        screensaverFocusRequester = screensaverFocusRequester,
                        hadithFocusRequester = hadithFocusRequester,
                        deviceSettingsFocusRequester = deviceSettingsFocusRequester,
                        dhikrFocusRequester = dhikrFocusRequester,
                        toolsMenuContent = {
                            if (showToolsMenu) {
                                ToolsDropdownMenu(
                                    isWifiConnected = isWifiConnected,
                                    isQuranPlaying = isQuranPlaying,
                                    isQuranBuffering = isQuranBuffering,
                                    config = config,
                                    onOpenWifi = { try { context.startActivity(Intent(Settings.ACTION_WIFI_SETTINGS)) } catch (_: Exception) {} },
                                    onOpenQuranBook = { showQuranDialog = true },
                                    onToggleQuran = {
                                        if (isQuranPlaying || isQuranBuffering) {
                                            manualQuranOverride = false
                                            stopQuranStream()
                                        } else {
                                            manualQuranOverride = true
                                            startQuranStream(getQuranStreamUrls(config.quranStreamUrl))
                                        }
                                    },
                                    onOpenScreensaver = { isScreensaverMode = true },
                                    onOpenHadith = { showHadithDialog = true },
                                    onOpenDeviceSettings = {
                                        try { context.startActivity(Intent(Settings.ACTION_SETTINGS)) } catch (_: Exception) {}
                                    },
                                    headerOpacity = 0.55f,
                                    headerFontScale = 1.0f,
                                    wifiFocusRequester = wifiFocusRequester,
                                    bookFocusRequester = bookFocusRequester,
                                    quranFocusRequester = quranFocusRequester,
                                    screensaverFocusRequester = screensaverFocusRequester,
                                    hadithFocusRequester = hadithFocusRequester,
                                    deviceSettingsFocusRequester = deviceSettingsFocusRequester,
                                    onDismiss = { showToolsMenu = false }
                                )
                            }
                        }
                    )
                }
                }
                val bottomNewsTitles = remember(newsArticles) { newsArticles.map { it.title }.filter { it.isNotBlank() } }
                val bottomHadithText by produceState(initialValue = "", config.cityTimeZone) {
                    value = withContext(Dispatchers.IO) { HadithRepository.daily(context, config.cityTimeZone)?.text ?: "" }
                }
                // إيقاف حركة الشريط السفلي تماماً عندما توجد أي نافذة/إعدادات مفتوحة فوق الشاشة
                val anyOverlayOpen = showSettingsDrawer || expandedDialog != null || showAdhkarDialog ||
                    showQuranDialog || showHadithDialog || showUpdateDialog || showAllAppsGrid ||
                    tabCardExpanded || isLiveEditMode || showAppMenu || isScreensaverMode
                val bottomBarContent: @Composable () -> Unit = remember(
                    config, prayerInfo, liveFeed, forexRates, cryptoPrices, bottomNewsTitles, bottomHadithText, wallpaperDominant, anyOverlayOpen
                ) {
                    {
                    BottomBarSlot(
                        config = config,
                        prayerInfo = prayerInfo,
                        liveFeed = liveFeed,
                        forexRates = forexRates,
                        cryptoPrices = cryptoPrices,
                        newsTitles = bottomNewsTitles,
                        hadithText = bottomHadithText,
                        dominantColor = wallpaperDominant,
                        paused = anyOverlayOpen
                    )
                }
                }
                if (!config.swapTopBottomBars) topBarContent() else bottomBarContent()

                Row(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .padding(vertical = 10.dp)
                        .focusRequester(mainFocusRequester)
                        .then(if (!config.showMainCard) Modifier.focusable() else Modifier)
                        .onKeyEvent { event ->
                            if (event.type == KeyEventType.KeyDown) {
                                when (event.key) {
                                     Key.DirectionUp -> {
                                         runCatching { headerFocusRequester.requestFocus() }
                                         true
                                     }
                                     Key.DirectionDown -> {
                                         runCatching { favoritesFocusRequester.requestFocus() }
                                         true
                                    }
                                     Key.DirectionLeft -> {
                                         runCatching { dhikrFocusRequester.requestFocus() }
                                         true
                                     }
                                     Key.DirectionRight -> {
                                         runCatching { settingsFocusRequester.requestFocus() }
                                         true
                                     }
                                     else -> false
                                 }
                             } else false
                         },
                     horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Top
                ) {
                    // التبديل بين موضع الساعة والبطاقة: الافتراضي (البطاقة يميناً) أو المعكوس (البطاقة يساراً)
                    if (config.swapClockCard) {
                        ClockSlot(
                            config = config,
                            hijriDate = hijriDate,
                            gregorianDate = gregorianDate,
                            liveFeed = liveFeed,
                            weatherDetail = weatherDetail,
                            dhikrFocusRequester = dhikrFocusRequester,
                            cardFocusRequester = cardFocusRequester,
                            onOpenAdhkar = { showAdhkarDialog = true }
                        )
                        if (config.showMainCard) {
                            Spacer(modifier = Modifier.width(18.dp))
                            MainCardSlot(
                                config = config,
                                prayerInfo = prayerInfo,
                                liveFeed = liveFeed,
                                hijriDate = hijriDate,
                                gregorianDate = gregorianDate,
                                weatherDetail = weatherDetail,
                                newsArticles = newsArticles,
                                espnMatches = espnMatches,
                                espnStandings = espnStandings,
                                forexRates = forexRates,
                                cryptoPrices = cryptoPrices,
                                quranRadios = quranRadios,
                                dominantColor = wallpaperDominant,
                                cardFocusRequester = cardFocusRequester,
                                onAddTask = { task -> scope.launch { prefs.saveTasks(config.tasks + task) } },
                                onRemoveTask = { task -> scope.launch { prefs.saveTasks(config.tasks - task) } },
                                onAddReminder = { rem -> scope.launch { prefs.saveReminders(config.reminders + rem) } },
                                onExpandTab = { key -> expandedDialog = key },
                                onExpand = { tabCardExpanded = it },
                                onOpenAthkar = { showAdhkarDialog = true }
                            )
                        }
                    } else {
                        MainCardSlot(
                            config = config,
                            prayerInfo = prayerInfo,
                            liveFeed = liveFeed,
                            hijriDate = hijriDate,
                            gregorianDate = gregorianDate,
                            weatherDetail = weatherDetail,
                            newsArticles = newsArticles,
                            espnMatches = espnMatches,
                            espnStandings = espnStandings,
                            forexRates = forexRates,
                            cryptoPrices = cryptoPrices,
                            quranRadios = quranRadios,
                            dominantColor = wallpaperDominant,
                            cardFocusRequester = cardFocusRequester,
                            onAddTask = { task -> scope.launch { prefs.saveTasks(config.tasks + task) } },
                            onRemoveTask = { task -> scope.launch { prefs.saveTasks(config.tasks - task) } },
                            onAddReminder = { rem -> scope.launch { prefs.saveReminders(config.reminders + rem) } },
                            onExpandTab = { key -> expandedDialog = key },
                            onExpand = { tabCardExpanded = it },
                            onOpenAthkar = { showAdhkarDialog = true }
                        )
                        if (config.showMainCard) Spacer(modifier = Modifier.width(18.dp))
                        ClockSlot(
                            config = config,
                            hijriDate = hijriDate,
                            gregorianDate = gregorianDate,
                            liveFeed = liveFeed,
                            weatherDetail = weatherDetail,
                            dhikrFocusRequester = dhikrFocusRequester,
                            cardFocusRequester = cardFocusRequester,
                            onOpenAdhkar = { showAdhkarDialog = true }
                        )
                    }
                }

                if (!showAllAppsGrid) {
                AppDockRow(
                    apps = orderedApps,
                    config = config,
                    modifier = Modifier
                        .graphicsLayer {
                            translationX = config.dockOffsetX
                            translationY = config.dockOffsetY
                        }
                        .focusRequester(favoritesFocusRequester)
                        .onKeyEvent { event ->
                            if (event.type == KeyEventType.KeyDown) {
                                when (event.key) {
                                     Key.DirectionUp -> {
                                         runCatching { mainFocusRequester.requestFocus() }
                                         true
                                     }
                                     Key.DirectionDown -> {
                                         if (config.showDeviceGrid) {
                                             showAllAppsGrid = true
                                         }
                                         true
                                     }
                                     else -> false
                                 }
                            } else {
                                false
                            }
                        },
                    onLaunchApp = { app -> try { AppManager.launchApp(context, app.packageName) } catch (_: Exception) {} },
                    onLongPress = { app -> menuApp = app; showAppMenu = true }
                )
                }

                Spacer(modifier = Modifier.height(8.dp))

                if (!config.swapTopBottomBars) bottomBarContent() else topBarContent()
            }
        }

        if (showAllAppsGrid && installedApps.isNotEmpty()) {
            BackHandler(enabled = showAllAppsGrid) {
                showAllAppsGrid = false
            }
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(pageBgBrush)
                    .padding(16.dp)
            ) {
                DeviceAppsGrid(
                    apps = orderedApps,
                    config = config,
                    onLaunchApp = { app -> try { AppManager.launchApp(context, app.packageName) } catch (_: Exception) {} },
                    onLongPress = { app -> menuApp = app; showAppMenu = true },
                    focusRequester = gridFocusRequester,
                    onBack = { showAllAppsGrid = false }
                )
            }
        }

        var wasGridVisible by remember { mutableStateOf(false) }
        LaunchedEffect(showAllAppsGrid) {
            if (showAllAppsGrid) {
                wasGridVisible = true
                delay(100)
                runCatching { gridFocusRequester.requestFocus() }
            } else if (wasGridVisible) {
                wasGridVisible = false
                runCatching { favoritesFocusRequester.requestFocus() }
            }
        }

        if (isLiveEditMode) {
            LiveLayoutEditorOverlay(
                config = config,
                onSave = { cx, cy, cs, kx, ky, ks, ko, dx, dy ->
                    scope.launch {
                        prefs.updateConfig { p ->
                            p[LauncherPreferences.CLOCK_X] = cx
                            p[LauncherPreferences.CLOCK_Y] = cy
                            p[LauncherPreferences.CLOCK_SCALE] = cs
                            p[LauncherPreferences.CARD_X] = kx
                            p[LauncherPreferences.CARD_Y] = ky
                            p[LauncherPreferences.CARD_SCALE] = ks
                            p[LauncherPreferences.CARD_OPACITY] = ko
                            p[LauncherPreferences.DOCK_X] = dx
                            p[LauncherPreferences.DOCK_Y] = dy
                        }
                    }
                    isLiveEditMode = false
                },
                onCancel = { isLiveEditMode = false }
            )
        }

        if (showSettingsDrawer) {
            SettingsModalDrawer(
                config = config,
                prefs = prefs,
                onPickDeviceImage = { imagePickerLauncher.launch(arrayOf("image/*")) },
                onOpenLiveEditor = { showSettingsDrawer = false; isLiveEditMode = true },
                onOpenScreensaverEditor = { showSettingsDrawer = false; isScreensaverEditMode = true; isScreensaverMode = true },
                onDismiss = { showSettingsDrawer = false }
            )
        }

        if (showAdhkarDialog) {
            AthkarDialog(onDismiss = { showAdhkarDialog = false })
        }

        if (showQuranDialog) {
            FullQuranDialog(context = context, onDismiss = { showQuranDialog = false })
        }

        if (showHadithDialog) {
            HadithDialog(config = config, onDismiss = { showHadithDialog = false })
        }

        if (expandedDialog != null) {
            Dialog(
                onDismissRequest = { expandedDialog = null },
                properties = DialogProperties(usePlatformDefaultWidth = false, dismissOnBackPress = true, dismissOnClickOutside = true)
            ) {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.TopCenter
                ) {
                    when (expandedDialog) {
                        "prayer" -> PrayerExpandedDialog(
                            prayerInfo = prayerInfo, config = config,
                            onDismiss = { expandedDialog = null },
                            onNavigate = { expandedDialog = it },
                            dominantColor = wallpaperDominant
                        )
                        "weather" -> WeatherExpandedDialog(
                            weatherDetail = weatherDetail, config = config,
                            onDismiss = { expandedDialog = null },
                            onNavigate = { expandedDialog = it },
                            dominantColor = wallpaperDominant
                        )
                        "matches" -> MatchesExpandedDialog(
                            espnMatches = espnMatches, espnStandings = espnStandings,
                            config = config, onDismiss = { expandedDialog = null },
                            onNavigate = { expandedDialog = it },
                            dominantColor = wallpaperDominant
                        )
                        "news" -> NewsExpandedDialog(
                            newsArticles = newsArticles, config = config,
                            onDismiss = { expandedDialog = null },
                            onNavigate = { expandedDialog = it },
                            dominantColor = wallpaperDominant
                        )
                        "prices" -> MarketExpandedDialog(
                            forexRates = forexRates, cryptoPrices = cryptoPrices, config = config,
                            onDismiss = { expandedDialog = null },
                            onNavigate = { expandedDialog = it },
                            dominantColor = wallpaperDominant
                        )
                        "all" -> AllExpandedDialog(
                            prayerInfo = prayerInfo, weatherDetail = weatherDetail,
                            espnMatches = espnMatches, newsArticles = newsArticles,
                            liveFeed = liveFeed, hijriDate = hijriDate, gregorianDate = gregorianDate,
                            config = config, onDismiss = { expandedDialog = null },
                            onNavigate = { expandedDialog = it }
                        )
                        "occasions" -> OccasionsExpandedDialog(
                            config = config, onDismiss = { expandedDialog = null },
                            onNavigate = { expandedDialog = it }
                        )
                        "device" -> DeviceExpandedDialog(
                            config = config, onDismiss = { expandedDialog = null },
                            onNavigate = { expandedDialog = it }
                        )
                        "tasks", "reminders" -> TasksRemindersExpandedDialog(
                            config = config,
                            onAddTask = { task -> scope.launch { prefs.saveTasks(config.tasks + task) } },
                            onRemoveTask = { task -> scope.launch { prefs.saveTasks(config.tasks - task) } },
                            onAddReminder = { rem -> scope.launch { prefs.saveReminders(config.reminders + rem) } },
                            onDismiss = { expandedDialog = null },
                            onNavigate = { expandedDialog = it }
                        )
                        "date" -> DateExpandedDialog(
                            hijriDate = hijriDate, gregorianDate = gregorianDate,
                            config = config, onDismiss = { expandedDialog = null },
                            onNavigate = { expandedDialog = it }
                        )
                        "verse" -> VerseExpandedDialog(
                            config = config,
                            onDismiss = { expandedDialog = null },
                            onNavigate = { expandedDialog = it },
                            dominantColor = wallpaperDominant,
                            onOpenQuran = { surah, _ ->
                                runCatching {
                                    context.getSharedPreferences("quran_cache", 0)
                                        .edit().putInt("last_surah", surah).apply()
                                }
                                showQuranDialog = true
                            }
                        )
                        "hadith" -> HadithExpandedDialog(
                            config = config, onDismiss = { expandedDialog = null },
                            onNavigate = { expandedDialog = it },
                            dominantColor = wallpaperDominant
                        )
                        "adhkar" -> AdhkarExpandedDialog(
                            onDismiss = { expandedDialog = null }
                        )
                        "quran_radios" -> QuranRadiosExpandedDialog(
                            quranRadios = quranRadios, config = config, prefs = prefs,
                            scope = scope, onDismiss = { expandedDialog = null },
                            onNavigate = { expandedDialog = it }
                        )
                        else -> {}
                    }
                }
            }
        }

        if (showUpdateDialog && updateInfo != null) {
            AlertDialog(
                onDismissRequest = { showUpdateDialog = false },
                confirmButton = {
                    Button(onClick = {
                        val url = updateInfo?.apkDownloadUrl
                        if (url != null && url.isNotEmpty()) {
                            try {
                                context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
                            } catch (_: Exception) {}
                        }
                        showUpdateDialog = false
                    }) { Text("تحميل وتثبيت الآن") }
                },
                dismissButton = { TextButton(onClick = { showUpdateDialog = false }) { Text("لاحقاً") } },
                title = { Text("تحديث جديد متاح (${updateInfo!!.latestVersion})") },
                text = { Text(updateInfo!!.releaseNotes) }
            )
        }

        if (showAppMenu && menuApp != null) {
            AppLongPressMenu(
                app = menuApp!!,
                config = config,
                prefs = prefs,
                scope = scope,
                favoriteApps = config.favoriteApps,
                currentOrder = effectiveOrder,
                onDismiss = { showAppMenu = false; menuApp = null },
                onOrderChanged = { newOrder -> scope.launch { prefs.saveAppOrder(newOrder) } }
            )
        }
    }
}
