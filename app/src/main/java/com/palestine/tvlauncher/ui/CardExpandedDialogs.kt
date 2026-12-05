package com.palestine.tvlauncher.ui
import com.palestine.tvlauncher.network.*

import android.app.ActivityManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Environment
import android.os.StatFs
import android.provider.Settings
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.*
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.key.*
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.input.OffsetMapping
import androidx.compose.ui.text.input.TransformedText
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.palestine.tvlauncher.data.PalestineData
import com.palestine.tvlauncher.data.PrayerMath
import com.palestine.tvlauncher.data.HadithRepository
import com.palestine.tvlauncher.data.AdhanManager
import com.palestine.tvlauncher.data.liveWallpapers
import com.palestine.tvlauncher.data.FamilyReminder
import com.palestine.tvlauncher.data.LauncherConfig
import com.palestine.tvlauncher.data.LauncherPreferences
import com.palestine.tvlauncher.data.PalestinianCity
import com.palestine.tvlauncher.data.TabItem
import com.palestine.tvlauncher.data.cardTabs
import com.palestine.tvlauncher.data.CustomEvent
import com.palestine.tvlauncher.data.Birthday
import com.palestine.tvlauncher.network.LiveFeedState
import com.palestine.tvlauncher.network.LiveRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import java.util.*
import java.util.UUID


@Composable
fun LiveLayoutEditorOverlay(
    config: LauncherConfig,
    onSave: (Float, Float, Float, Float, Float, Float, Float, Float, Float) -> Unit,
    onCancel: () -> Unit
) {
    var target by remember { mutableIntStateOf(0) }
    var cx by remember { mutableFloatStateOf(config.clockOffsetX) }
    var cy by remember { mutableFloatStateOf(config.clockOffsetY) }
    var cs by remember { mutableFloatStateOf(config.clockScale) }
    var kx by remember { mutableFloatStateOf(config.cardOffsetX) }
    var ky by remember { mutableFloatStateOf(config.cardOffsetY) }
    var ks by remember { mutableFloatStateOf(config.cardScale) }
    var ko by remember { mutableFloatStateOf(config.cardBgOpacity) }
    var dx by remember { mutableFloatStateOf(config.dockOffsetX) }
    var dy by remember { mutableFloatStateOf(config.dockOffsetY) }

    val focusRequester = remember { FocusRequester() }
    LaunchedEffect(Unit) { focusRequester.requestFocus() }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .focusRequester(focusRequester)
            .focusable()
            .onPreviewKeyEvent { event ->
                if (event.type == KeyEventType.KeyDown) {
                    when (event.key) {
                        Key.DirectionLeft -> { when (target) { 0 -> cx -= 12f; 1 -> kx -= 12f; 2 -> dx -= 12f }; true }
                        Key.DirectionRight -> { when (target) { 0 -> cx += 12f; 1 -> kx += 12f; 2 -> dx += 12f }; true }
                        Key.DirectionUp -> { when (target) { 0 -> cy -= 12f; 1 -> ky -= 12f; 2 -> dy -= 12f }; true }
                        Key.DirectionDown -> { when (target) { 0 -> cy += 12f; 1 -> ky += 12f; 2 -> dy += 12f }; true }
                        Key.DirectionCenter, Key.Enter -> { target = (target + 1) % 3; true }
                        Key.Back -> { onSave(cx, cy, cs, kx, ky, ks, ko, dx, dy); true }
                        else -> false
                    }
                } else false
            },
        contentAlignment = Alignment.TopCenter
    ) {
        Surface(
            modifier = Modifier.padding(top = 18.dp),
            shape = RoundedCornerShape(18.dp),
            color = Color(0xFF0F172A).copy(alpha = 0.92f),
            border = BorderStroke(1.5.dp, Color(0xFF38BDF8))
        ) {
            val names = listOf("الساعة والتاريخ", "البطاقة التفاعلية", "شريط التطبيقات")
            Row(
                modifier = Modifier.padding(horizontal = 20.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.spacedBy(14.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("العنصر المحدد: ${names[target]}", color = Color(0xFF38BDF8), fontWeight = FontWeight.Bold)
                Text("الأسهم: تحريك  |  OK: تبديل العنصر  |  رجوع: حفظ", color = Color.White, fontSize = 13.sp)
                TextButton(onClick = { onSave(cx, cy, cs, kx, ky, ks, ko, dx, dy) }) { Text("حفظ", color = Color(0xFF34D399)) }
                TextButton(onClick = onCancel) { Text("إلغاء", color = Color(0xFFF87171)) }
            }
        }
    }
}

@Composable
fun ScreensaverView(
    timeZoneId: String,
    hijri: String,
    gregorian: String,
    prayerInfo: PalestineData.PrayerDisplay,
    config: LauncherConfig,
    isEditMode: Boolean,
    onSaveOffsets: (Float, Float, Float) -> Unit,
    onExit: () -> Unit,
    weatherDetail: WeatherDetail? = null,
    matches: List<EspnMatch> = emptyList(),
    forexRates: Map<String, Pair<Double, Boolean>> = emptyMap(),
    cryptoPrices: List<Triple<String, String, String>> = emptyList()
) {
    var ox by remember { mutableFloatStateOf(config.ssClockOffsetX) }
    var oy by remember { mutableFloatStateOf(config.ssClockOffsetY) }
    var sc by remember { mutableFloatStateOf(config.ssClockScale) }
    val focusRequester = remember { FocusRequester() }
    LaunchedEffect(Unit) { focusRequester.requestFocus() }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.72f))
            .focusRequester(focusRequester)
            .focusable()
            .onPreviewKeyEvent { event ->
                if (event.type == KeyEventType.KeyDown) {
                    if (isEditMode) {
                        when (event.key) {
                            Key.DirectionLeft -> { ox -= 15f; true }
                            Key.DirectionRight -> { ox += 15f; true }
                            Key.DirectionUp -> { oy -= 15f; true }
                            Key.DirectionDown -> { oy += 15f; true }
                            Key.DirectionCenter, Key.Enter, Key.Back -> { onSaveOffsets(ox, oy, sc); true }
                            else -> false
                        }
                    } else { onExit(); true }
                } else false
            },
        contentAlignment = Alignment.Center
    ) {
        Column(modifier = Modifier.offset(x = ox.dp, y = oy.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            ArabicClockDisplay(timeZoneId = timeZoneId, clockStyle = 0)
            Spacer(modifier = Modifier.height(8.dp))
            Text("$hijri  |  $gregorian", color = Color(0xFFCBD5E1), fontSize = 20.sp)
            Spacer(modifier = Modifier.height(6.dp))
            Text(prayerInfo.remainingText, color = Color(0xFF38BDF8), fontSize = 18.sp, fontWeight = FontWeight.Bold)
            Spacer(modifier = Modifier.height(20.dp))
            if (!isEditMode) {
                Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    val w = weatherDetail
                    if (w != null) {
                        Text(
                            PalestineData.toArabicDigits("${config.cityName}: ${w.currentTemp}  •  رطوبة ${w.humidity}  •  رياح ${w.wind}"),
                            color = Color(0xFF7DD3FC),
                            fontSize = 16.sp
                        )
                    }
                    matches.firstOrNull()?.let { m ->
                        Text(
                            PalestineData.toArabicDigits("${m.homeTeam} × ${m.awayTeam}  (${m.homeScore ?: "-"} - ${m.awayScore ?: "-"})  ${m.status}"),
                            color = Color(0xFFA7F3D0),
                            fontSize = 15.sp
                        )
                    }
                    val marketParts = buildList {
                        forexRates.entries.take(3).forEach { (k, v) ->
                            add("$k ${String.format(Locale.US, "%.4f", v.first)} ${if (v.second) "▲" else "▼"}")
                        }
                        cryptoPrices.take(2).forEach { (sym, price, change) ->
                            add("$sym $price ${if ((change.toDoubleOrNull() ?: 0.0) >= 0.0) "▲" else "▼"}")
                        }
                    }
                    if (marketParts.isNotEmpty()) {
                        Text(
                            PalestineData.toArabicDigits(marketParts.joinToString("  •  ")),
                            color = Color(0xFFFDE68A),
                            fontSize = 14.sp
                        )
                    }
                }
            }
            Spacer(modifier = Modifier.height(20.dp))
            if (isEditMode) {
                Text("الأسهم: تحريك  |  OK/رجوع: حفظ", color = Color(0xFF94A3B8), fontSize = 13.sp)
            }
        }
    }
}


// ===================== تصميم نوافذ التوسعة الموحّد (مستوحى من saudi-tv.html) =====================
private val exLine = Color(0x12E6ECF7)
private val exText = Color(0xFFE6ECF7)
private val exMuted = Color(0xFF98A3B8)
private val exHot = Color(0xFFFBBF24)
private val exGood = Color(0xFF34D399)
private val exBad = Color(0xFFEF4444)
private val exBaseAccent = Color(0xFF9DB8F2)
private val exGlassBase = Color(0xFF161C2A)

// ألوان متكيّفة مع اللون السائد في الخلفية (dominantColor) — تُحقن عبر CompositionLocal
private val LocalExAccent = compositionLocalOf { exBaseAccent }
private val LocalExBorder = compositionLocalOf { Color(0xFF2E374A) }
private val LocalExGlass = compositionLocalOf { exGlassBase.copy(alpha = 0.66f) }

//مزج لوني خطّي (0f..1f) لاشتقاق الإطار المتكيّف من اللون السائد
private fun exLerp(a: Color, b: Color, t: Float): Color = Color(
    red = a.red + (b.red - a.red) * t,
    green = a.green + (b.green - a.green) * t,
    blue = a.blue + (b.blue - a.blue) * t,
    alpha = a.alpha + (b.alpha - a.alpha) * t
)

//وقت نسبي عربي (مستوحى من agoAr في saudi-tv.html)
private fun exAgo(millis: Long): String {
    val s = millis / 1000L
    val m = s / 60; val h = m / 60; val d = h / 24
    return when {
        d >= 1L -> "منذ $d يوم"
        h >= 1L -> "منذ $h ساعة"
        m >= 1L -> "منذ $m دقيقة"
        else -> "الآن"
    }
}

//محاولة تحويل تاريخ RSS إلى زمن نسبي، وإلا عرض التاريخ المختصر
private fun exPubAgo(pubDate: String): String {
    if (pubDate.isBlank()) return ""
    val pats = listOf(
        "EEE, dd MMM yyyy HH:mm:ss Z",
        "EEE, dd MMM yyyy HH:mm:ss zzz",
        "yyyy-MM-dd'T'HH:mm:ss'Z'",
        "yyyy-MM-dd'T'HH:mm:ssXXX"
    )
    for (p in pats) {
        try {
            val f = java.text.SimpleDateFormat(p, Locale.ENGLISH)
            f.isLenient = true
            val d = f.parse(pubDate) ?: continue
            return exAgo(System.currentTimeMillis() - d.time)
        } catch (_: Exception) {}
    }
    return pubDate.take(10)
}

//وصف حالة الطقس مشتقّ من احتمال المطر (لا تتوفر رموز الحالة اليومية في النموذج المخزّن)
private fun exCond(prob: Int): String = when {
    prob >= 70 -> "مطر"
    prob >= 40 -> "غائم جزئياً"
    prob >= 15 -> "غائم"
    else -> "صافي"
}

private val exNavOrder = listOf(
    "prayer", "weather", "matches", "news", "prices", "hadith", "verse",
    "all", "occasions", "date", "device", "tasks", "quran_radios"
)

private fun exTitleOf(key: String): String = when (key) {
    "prayer" -> "مواقيت الصلاة والإقامة والقبلة"
    "weather" -> "الطقس"
    "matches" -> "المباريات وجدول الترتيب"
    "news" -> "أحدث الأخبار"
    "prices" -> "لوحة الأسواق"
    "hadith" -> "الحديث الشريف"
    "verse" -> "آية اليوم"
    "all" -> "نظرة شاملة"
    "occasions" -> "المناسبات الإسلامية"
    "date" -> "التقويم"
    "device" -> "حالة جهاز TV Box"
    "tasks" -> "المهام والتذكيرات"
    "reminders" -> "المهام والتذكيرات"
    "quran_radios" -> "إذاعات القرآن الكريم"
    else -> ""
}

private fun exIconOf(key: String): ImageVector = when (key) {
    "prayer" -> Icons.Default.AccessTime
    "weather" -> Icons.Default.WbSunny
    "matches" -> Icons.Default.SportsSoccer
    "news" -> Icons.Default.Article
    "prices" -> Icons.Default.ShowChart
    "hadith" -> Icons.Default.MenuBook
    "verse" -> Icons.Default.FormatQuote
    "all" -> Icons.Default.Dashboard
    "occasions" -> Icons.Default.Event
    "date" -> Icons.Default.CalendarMonth
    "device" -> Icons.Default.Devices
    "tasks" -> Icons.Default.Checklist
    "reminders" -> Icons.Default.Notifications
    "quran_radios" -> Icons.Default.GraphicEq
    else -> Icons.Default.Info
}

// تنظيف وسوم HTML الخامة لتظهر الأخبار نظيفة ومقروءة (مستوحى من plainText في saudi-tv.html)
internal fun exStripHtml(input: String): String {
    if (input.isBlank()) return ""
    val noTags = input.replace(Regex("<[^>]*>"), " ")
    val decoded = noTags
        .replace("&nbsp;", " ")
        .replace("&amp;", "&")
        .replace("&lt;", "<")
        .replace("&gt;", ">")
        .replace("&quot;", "\"")
        .replace("&#39;", "'")
        .replace("&apos;", "'")
    return decoded.replace(Regex("\\s+"), " ").trim()
}

@Composable
private fun ExNavArrow(label: String, onClick: () -> Unit) {
    var focused by remember { mutableStateOf(false) }
    Surface(
        modifier = Modifier
            .size(30.dp)
            .focusable()
            .onFocusChanged { focused = it.isFocused }
            .clickable { onClick() },
        shape = CircleShape,
        color = if (focused) LocalExAccent.current.copy(alpha = 0.22f) else Color.Transparent,
        border = BorderStroke(1.dp, if (focused) LocalExAccent.current else LocalExBorder.current)
    ) {
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Text(label, color = if (focused) LocalExAccent.current else exMuted, fontSize = 14.sp)
        }
    }
}

@Composable
private fun ExpandedScaffold(
    pageKey: String,
    onNavigate: (String) -> Unit,
    onDismiss: () -> Unit,
    flipMode: Int = 0,
    intervalMinutes: Int = 1,
    dominantColor: Color = exBaseAccent,
    content: @Composable ColumnScope.() -> Unit
) {
    val focusRequester = remember { FocusRequester() }
    LaunchedEffect(Unit) { runCatching { focusRequester.requestFocus() } }
    //اشتقاق الألوان المتكيّفة من اللون السائد في الخلفية
    val exAccentC = dominantColor
    val exBorderC = exLerp(Color(0xFF2E374A), dominantColor, 0.55f)
    val exGlassC = exGlassBase.copy(alpha = 0.66f)
    val order = exNavOrder
    val index = order.indexOf(pageKey).let { if (it < 0) 0 else it }
    fun go(step: Int) {
        if (order.size < 2) return
        val next = ((index + step) % order.size + order.size) % order.size
        onNavigate(order[next])
    }
    // شريط/مؤقّت التقليب التلقائي — مستقل حتى لا يُعاد رسم المحتوى كل ثانية
    var progress by remember { mutableFloatStateOf(1f) }
    LaunchedEffect(flipMode, intervalMinutes, pageKey) {
        // «يدوي فقط» (1): إيقاف التقليب وإخفاء شريط الوقت تماماً
        if (flipMode == 1 || intervalMinutes <= 0 || order.size < 2) {
            progress = 0f
            return@LaunchedEffect
        }
        while (true) {
            progress = 1f
            val total = intervalMinutes * 60_000L
            val start = System.currentTimeMillis()
            while (System.currentTimeMillis() - start < total) {
                progress = 1f - ((System.currentTimeMillis() - start).toFloat() / total.toFloat())
                delay(1000L)
            }
            progress = 0f
            go(1)
        }
    }
    CompositionLocalProvider(
        LocalExAccent provides exAccentC,
        LocalExBorder provides exBorderC,
        LocalExGlass provides exGlassC
    ) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                //veil متدرّج شبه شفّاف يُظهر صورة الخلفية (مستوحى من html.detail .veil)
                Brush.verticalGradient(
                    listOf(
                        Color(0xB8030A07),
                        Color(0x80030A07),
                        Color(0x8F030A07),
                        Color(0xCC020604)
                    )
                )
            )
            .focusRequester(focusRequester)
            .focusable()
            .onPreviewKeyEvent { event ->
                if (event.type == KeyEventType.KeyDown) {
                    when (event.key) {
                        Key.DirectionLeft -> { go(-1); true }
                        Key.DirectionRight -> { go(1); true }
                        Key.Back -> { onDismiss(); true }
                        else -> false
                    }
                } else false
            },
        contentAlignment = Alignment.TopCenter
    ) {
        // توهّج علوي خفيف متكيّف بلون التمييز (مستوحى من .dv في saudi-tv.html)
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(220.dp)
                .background(
                    Brush.radialGradient(
                        colors = listOf(LocalExAccent.current.copy(alpha = 0.16f), Color.Transparent)
                    )
                )
        )
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(start = 48.dp, end = 48.dp, top = 36.dp, bottom = 20.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Column(horizontalAlignment = Alignment.End) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Icon(
                            exIconOf(pageKey),
                            contentDescription = null,
                            tint = LocalExAccent.current,
                            modifier = Modifier.size(30.dp)
                        )
                        Text(
                            exTitleOf(pageKey),
                            color = LocalExAccent.current,
                            fontSize = 34.sp,
                            fontWeight = FontWeight.Bold,
                            fontFamily = AppFontCache.thmanyahBold
                        )
                    }
                    Spacer(Modifier.height(8.dp))
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        ExNavArrow("◄") { go(-1) }
                        order.forEach { key ->
                            Box(
                                modifier = Modifier
                                    .size(if (key == pageKey) 12.dp else 8.dp)
                                    .clip(CircleShape)
                                    .background(if (key == pageKey) LocalExAccent.current else exMuted.copy(alpha = 0.4f))
                                    .clickable { onNavigate(key) }
                            )
                        }
                        ExNavArrow("►") { go(1) }
                    }
                }
                Text(
                    "◄ ► للتبديل  •  ▲ ▼ للتنقل  •  OK للاختيار  •  رجوع للعودة",
                    color = exMuted,
                    fontSize = 14.sp
                )
            }
            Spacer(Modifier.height(14.dp))
            Column(modifier = Modifier.weight(1f).fillMaxWidth()) {
                content()
            }
            // شريط التقدم الزمني أسفل نوافذ التوسعة — مخفي تماماً في وضع «يدوي فقط»
            if (flipMode != 1) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(3.dp)
                        .clip(RoundedCornerShape(50))
                        .background(LocalExAccent.current.copy(alpha = 0.15f))
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(progress.coerceIn(0f, 1f))
                            .height(3.dp)
                            .clip(RoundedCornerShape(50))
                            .background(LocalExAccent.current)
                    )
                }
            }
        }
    }
    }
}

@Composable
private fun ExSection(title: String, meta: String? = null) {
    Row(
        modifier = Modifier.padding(top = 8.dp, bottom = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Text(title, color = LocalExAccent.current, fontSize = 19.sp, fontWeight = FontWeight.Bold, fontFamily = AppFontCache.thmanyah)
        if (meta != null) {
            Text(meta, color = exMuted, fontSize = 14.sp, fontFamily = AppFontCache.thmanyah)
        }
    }
}

@Composable
private fun ExTable(
    header: List<String>,
    rows: List<List<String>>,
    weights: List<Float>,
    nameIndex: Int = -1,
    rowColors: List<List<Color?>?> = emptyList(),
    highlightRows: List<Boolean> = emptyList(),
    boldLastIndex: Int = -1
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        color = LocalExGlass.current
    ) {
        Column(modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp)) {
            // header
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                header.forEachIndexed { i, h ->
                    Text(
                        h,
                        color = exMuted,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Medium,
                        textAlign = TextAlign.Center,
                        fontFamily = AppFontCache.thmanyah,
                        modifier = Modifier.weight(weights.getOrElse(i) { 1f })
                    )
                }
            }
            Box(Modifier.fillMaxWidth().height(1.dp).background(exLine))
            rows.forEachIndexed { r, cells ->
                val highlight = highlightRows.getOrElse(r) { false }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .then(if (highlight) Modifier.background(LocalExAccent.current.copy(alpha = 0.12f)) else Modifier)
                        .padding(horizontal = 12.dp, vertical = 7.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    cells.forEachIndexed { i, c ->
                        val col = rowColors.getOrNull(r)?.getOrNull(i)
                            ?: if (highlight) LocalExAccent.current else exText
                        Text(
                            c,
                            color = col,
                            fontSize = 15.sp,
                            fontWeight = if (boldLastIndex == i) FontWeight.Bold else FontWeight.Normal,
                            textAlign = if (i == nameIndex) TextAlign.Right else TextAlign.Center,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            fontFamily = AppFontCache.thmanyah,
                            modifier = Modifier.weight(weights.getOrElse(i) { 1f })
                        )
                    }
                }
                Box(Modifier.fillMaxWidth().height(1.dp).background(exLine))
            }
        }
    }
}

@Composable
private fun ExSummaryTile(title: String, value: String, accent: Color) {
    Surface(
        modifier = Modifier.fillMaxWidth().padding(vertical = 3.dp),
        shape = RoundedCornerShape(12.dp),
        color = LocalExGlass.current,
        border = BorderStroke(1.dp, LocalExBorder.current)
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Text(title, color = accent, fontSize = 13.sp, fontWeight = FontWeight.Bold, fontFamily = AppFontCache.thmanyah)
            Spacer(Modifier.height(2.dp))
            Text(value, color = exText, fontSize = 16.sp, fontFamily = AppFontCache.thmanyah)
        }
    }
}

@Composable
fun PrayerExpandedDialog(
    prayerInfo: PalestineData.PrayerDisplay,
    config: LauncherConfig,
    onDismiss: () -> Unit,
    onNavigate: (String) -> Unit = {},
    dominantColor: Color = exBaseAccent
) {
    val prayers = listOf(
        "الفجر" to prayerInfo.fajr,
        "الشروق" to prayerInfo.sunrise,
        "الظهر" to prayerInfo.dhuhr,
        "العصر" to prayerInfo.asr,
        "المغرب" to prayerInfo.maghrib,
        "العشاء" to prayerInfo.isha
    )
    val iqamaOffsets = mapOf(
        "الفجر" to 20, "الظهر" to 15, "العصر" to 15, "المغرب" to 10, "العشاء" to 15
    )
    val qiblaDirection = when {
        config.cityLat > 21.3891 && config.cityLon < 39.8579 -> "شمال غرب"
        config.cityLat < 21.3891 && config.cityLon < 39.8579 -> "جنوب غرب"
        config.cityLat > 21.3891 && config.cityLon > 39.8579 -> "شمال شرق"
        else -> "جنوب شرق"
    }
    // منتصف الليل والثلث الأخير محسوبان من المغرب إلى الفجر (مستوحى من مواقيت saudi-tv.html)
    fun toMin(t: String): Int {
        val clean = t.replace('٠', '0').replace('١', '1').replace('٢', '2')
            .replace('٣', '3').replace('٤', '4').replace('٥', '5')
            .replace('٦', '6').replace('٧', '7').replace('٨', '8').replace('٩', '9')
        val parts = clean.split(":")
        return if (parts.size >= 2) (parts[0].toIntOrNull() ?: 0) * 60 + (parts[1].toIntOrNull() ?: 0) else 0
    }
    val maghribMin = toMin(prayerInfo.maghrib)
    var fajrMin = toMin(prayerInfo.fajr)
    if (fajrMin <= maghribMin) fajrMin += 1440
    val nightLen = (fajrMin - maghribMin).coerceAtLeast(1)
    val midnightMin = maghribMin + nightLen / 2
    val lastThirdMin = maghribMin + (nightLen * 2) / 3
    fun fmtClock(mins: Int): String {
        val m = ((mins % 1440) + 1440) % 1440
        return String.format(Locale.US, "%02d:%02d", m / 60, m % 60)
    }
    val midnightText = PalestineData.toArabicDigits(fmtClock(midnightMin))
    val lastThirdText = PalestineData.toArabicDigits(fmtClock(lastThirdMin))

    //الوقت المتبقي (ساعة/دقيقة) بصيغة مختصرة
    fun exDur(mins: Int): String {
        val h = mins / 60; val m = mins % 60
        return if (h > 0) "${h}س ${m}د" else "${m}د"
    }
    val nowCal = Calendar.getInstance(TimeZone.getTimeZone(config.cityTimeZone))
    val nowMin = nowCal.get(Calendar.HOUR_OF_DAY) * 60 + nowCal.get(Calendar.MINUTE)
    val hijriMonths = listOf(
        "محرم", "صفر", "ربيع الأول", "ربيع الآخر", "جمادى الأولى", "جمادى الآخرة",
        "رجب", "شعبان", "رمضان", "شوال", "ذو القعدة", "ذو الحجة"
    )
    fun hijriOf(c: Calendar): String {
        val ic = android.icu.util.ICUCalendar.getInstance(android.icu.util.ULocale("ar_SA@calendar=islamic"))
        ic.time = c.time
        val d = ic.get(android.icu.util.ICUCalendar.DAY_OF_MONTH)
        val mo = ic.get(android.icu.util.ICUCalendar.MONTH)
        return PalestineData.toArabicDigits("$d ${hijriMonths.getOrElse(mo) { "" }}")
    }

    ExpandedScaffold("prayer", onNavigate, onDismiss, config.expansionFlipMode, config.tabAutoRotateIntervalMinutes, dominantColor) {
        Column(modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
            ExSection("اليوم", config.cityName)
            val header = listOf("الصلاة", "الأذان", "الإقامة", "المتبقي")
            val rows = prayers.map { (name, time) ->
                val iqama = iqamaOffsets[name] ?: 15
                val parts = time.replace('٠', '0').replace('١', '1').replace('٢', '2')
                    .replace('٣', '3').replace('٤', '4').replace('٥', '5')
                    .replace('٦', '6').replace('٧', '7').replace('٨', '8').replace('٩', '9')
                    .split(":")
                val iqamaTime = if (parts.size >= 2) {
                    val h = parts[0].toIntOrNull() ?: 0
                    val m = parts[1].toIntOrNull() ?: 0
                    val total = h * 60 + m + iqama
                    String.format("%02d:%02d", total / 60, total % 60)
                } else "--:--"
                val isNext = name == prayerInfo.nextPrayerName
                val note = if (isNext) {
                    val aim = toMin(time) + iqama
                    val diff = if (aim >= nowMin) aim - nowMin else aim + 1440 - nowMin
                    "الإقامة بعد " + PalestineData.toArabicDigits(exDur(diff))
                } else ""
                listOf(
                    PalestineData.toArabicDigits(name),
                    PalestineData.toArabicDigits(time),
                    PalestineData.toArabicDigits(iqamaTime),
                    note
                )
            }
            val highlight = prayers.map { it.first == prayerInfo.nextPrayerName }
            ExTable(
                header = header,
                rows = rows,
                weights = listOf(1.1f, 1f, 1.3f, 1.7f),
                highlightRows = highlight
            )
            ExSection("منتصف الليل والثلث الأخير")
            ExSummaryTile("منتصف الليل", midnightText, LocalExAccent.current)
            ExSummaryTile("الثلث الأخير من الليل", lastThirdText, exHot)
            ExSection("الاتجاه نحو الكعبة")
            ExSummaryTile("الاتجاه التقريبي", qiblaDirection, LocalExAccent.current)
            Text(
                "ملاحظة: الاتجاه تقريبي، يرجى التحقق من تطبيق بوصلة دقيق",
                color = exMuted,
                fontSize = 12.sp,
                fontFamily = AppFontCache.thmanyah,
                modifier = Modifier.padding(top = 4.dp)
            )
            ExSection("الأيام السبعة القادمة")
            val weekDays = listOf("الأحد", "الاثنين", "الثلاثاء", "الأربعاء", "الخميس", "الجمعة", "السبت")
            val baseCal = Calendar.getInstance(TimeZone.getTimeZone(config.cityTimeZone))
            val weekRows = (0..6).map { off ->
                val c = baseCal.clone() as Calendar
                c.add(Calendar.DAY_OF_MONTH, off)
                val label = when (off) {
                    0 -> "اليوم"
                    1 -> "غداً"
                    else -> weekDays[c.get(Calendar.DAY_OF_WEEK) - 1]
                }
                val m = PrayerMath.computeForOffset(config.cityLat, config.cityLon, config.cityTimeZone, off)
                listOf(
                    PalestineData.toArabicDigits(label),
                    PalestineData.toArabicDigits(m["Fajr"] ?: "--:--"),
                    PalestineData.toArabicDigits(m["Dhuhr"] ?: "--:--"),
                    PalestineData.toArabicDigits(m["Asr"] ?: "--:--"),
                    PalestineData.toArabicDigits(m["Maghrib"] ?: "--:--"),
                    PalestineData.toArabicDigits(m["Isha"] ?: "--:--"),
                    hijriOf(c)
                )
            }
            ExTable(
                header = listOf("اليوم", "الفجر", "الظهر", "العصر", "المغرب", "العشاء", "الهجري"),
                rows = weekRows,
                weights = listOf(1.1f, 1f, 1f, 1f, 1f, 1f, 1.2f),
                nameIndex = 0
            )
            Spacer(Modifier.height(8.dp))
            Text(
                "المدينة: ${config.cityName}  |  المنطقة الزمنية: ${config.cityTimeZone}",
                color = exMuted,
                fontSize = 12.sp,
                fontFamily = AppFontCache.thmanyah
            )
        }
    }
}

@Composable
fun WeatherExpandedDialog(
    weatherDetail: WeatherDetail?,
    config: LauncherConfig,
    onDismiss: () -> Unit,
    onNavigate: (String) -> Unit = {},
    dominantColor: Color = exBaseAccent
) {
    ExpandedScaffold("weather", onNavigate, onDismiss, config.expansionFlipMode, config.tabAutoRotateIntervalMinutes, dominantColor) {
        if (weatherDetail == null) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text("جاري تحميل تفاصيل الطقس...", color = LocalExAccent.current, fontSize = 18.sp, fontFamily = AppFontCache.thmanyah)
            }
        } else {
            val detail = weatherDetail
            val sunTimes = PrayerMath.compute(config.cityLat, config.cityLon, config.cityTimeZone)
            val sunriseText = sunTimes["Sunrise"] ?: "--:--"
            val sunsetText = sunTimes["Maghrib"] ?: "--:--"
            Column(modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
                //رأس درجة الحرارة الكبير (مستوحى من dv-now)
                Row(
                    modifier = Modifier.fillMaxWidth().padding(top = 4.dp, bottom = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(24.dp)) {
                        Text(
                            PalestineData.toArabicDigits("${detail.currentTemp}°"),
                            color = exText,
                            fontSize = 64.sp,
                            fontWeight = FontWeight.Bold,
                            fontFamily = AppFontCache.thmanyahBold
                        )
                        Column {
                            Text(
                                PalestineData.toArabicDigits(exCond(detail.precipitationProbability)),
                                color = LocalExAccent.current,
                                fontSize = 20.sp,
                                fontWeight = FontWeight.Bold,
                                fontFamily = AppFontCache.thmanyah
                            )
                            Spacer(Modifier.height(4.dp))
                            val meta = buildList {
                                if (detail.feelsLike.isNotBlank()) add("الإحساس ${detail.feelsLike}")
                                add("الرطوبة ${detail.humidity}")
                                add("الرياح ${detail.wind}")
                            }
                            Text(
                                PalestineData.toArabicDigits(meta.joinToString("  •  ")),
                                color = exMuted,
                                fontSize = 14.sp,
                                fontFamily = AppFontCache.thmanyah
                            )
                        }
                    }
                    Column(horizontalAlignment = Alignment.End) {
                        Text(PalestineData.toArabicDigits("العظمى ${detail.daily.firstOrNull()?.max ?: "--"}°"), color = exBad, fontSize = 16.sp, fontFamily = AppFontCache.thmanyah)
                        Text(PalestineData.toArabicDigits("الصغرى ${detail.daily.firstOrNull()?.min ?: "--"}°"), color = exGood, fontSize = 16.sp, fontFamily = AppFontCache.thmanyah)
                    }
                }

                ExSection("الساعات القادمة")
                //شبكة 12 ساعة (مستوحى من dv-hours)
                Row(modifier = Modifier.fillMaxWidth()) {
                    detail.hourly.take(12).forEach { hour ->
                        val time = hour.time.substringAfterLast("T").take(5)
                        Column(
                            modifier = Modifier.weight(1f).padding(horizontal = 2.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(PalestineData.toArabicDigits(time), color = exMuted, fontSize = 12.sp, fontFamily = AppFontCache.thmanyah, maxLines = 1)
                            Text(PalestineData.toArabicDigits("${hour.temp}°"), color = LocalExAccent.current, fontSize = 18.sp, fontWeight = FontWeight.Bold, fontFamily = AppFontCache.thmanyah, maxLines = 1)
                            Text(PalestineData.toArabicDigits("${hour.precipProb}%"), color = Color(0xFF64B5F6), fontSize = 11.sp, fontFamily = AppFontCache.thmanyah, maxLines = 1)
                        }
                    }
                }

                ExSection("الأيام القادمة")
                //5 أعمدة: اليوم / الحالة / العظمى-الصغرى / المطر / الشروق-الغروب
                ExTable(
                    header = listOf("اليوم", "الحالة", "العظمى / الصغرى", "المطر", "الشروق / الغروب"),
                    rows = detail.daily.mapIndexed { i, day ->
                        val st = PrayerMath.computeForOffset(config.cityLat, config.cityLon, config.cityTimeZone, i)
                        listOf(
                            PalestineData.toArabicDigits(day.date),
                            PalestineData.toArabicDigits(exCond(day.precipProb)),
                            PalestineData.toArabicDigits("${day.max}° / ${day.min}°"),
                            PalestineData.toArabicDigits("${day.precipProb}%"),
                            PalestineData.toArabicDigits("${st["Sunrise"] ?: "--:--"} / ${st["Maghrib"] ?: "--:--"}")
                        )
                    },
                    weights = listOf(1.2f, 1.2f, 1.4f, 0.8f, 1.6f)
                )
                Spacer(Modifier.height(6.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(28.dp)) {
                    WeatherInfoItem("الشروق", sunriseText)
                    WeatherInfoItem("الغروب", sunsetText)
                }
            }
        }
    }
}

@Composable
fun WeatherInfoItem(label: String, value: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(label, color = exMuted, fontSize = 12.sp, fontFamily = AppFontCache.thmanyah)
        Text(PalestineData.toArabicDigits(value), color = exText, fontSize = 16.sp, fontWeight = FontWeight.Bold, fontFamily = AppFontCache.thmanyah)
    }
}

@Composable
fun MatchesExpandedDialog(
    espnMatches: List<EspnMatch>,
    espnStandings: List<EspnStanding>,
    config: LauncherConfig,
    onDismiss: () -> Unit,
    onNavigate: (String) -> Unit = {},
    dominantColor: Color = exBaseAccent
) {
    ExpandedScaffold("matches", onNavigate, onDismiss, config.expansionFlipMode, config.tabAutoRotateIntervalMinutes, dominantColor) {
        Column(modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
            if (config.favoriteTeam.isNotBlank()) {
                ExSection("الفريق المفضل", config.favoriteTeam)
            }
            ExSection("مباريات اليوم")
            if (espnMatches.isNotEmpty()) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    espnMatches.forEach { m ->
                        val whenText = m.utcDate?.substringAfterLast("T")?.take(5) ?: m.status
                        val st = m.status ?: ""
                        val isLive = st.contains("live", true) || st.contains("progress", true)
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(12.dp),
                            color = LocalExGlass.current,
                            border = BorderStroke(1.dp, LocalExBorder.current)
                        ) {
                            Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(PalestineData.toArabicDigits(whenText), color = exMuted, fontSize = 14.sp, fontFamily = AppFontCache.thmanyah, maxLines = 1)
                                    Text(
                                        "${m.homeTeam} × ${m.awayTeam}  (${m.homeScore ?: "-"} - ${m.awayScore ?: "-"})",
                                        color = exText,
                                        fontSize = 16.sp,
                                        fontWeight = FontWeight.Medium,
                                        fontFamily = AppFontCache.thmanyah,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        textAlign = TextAlign.Center,
                                        modifier = Modifier.weight(1f).padding(horizontal = 8.dp)
                                    )
                                    Text(m.league, color = exMuted, fontSize = 13.sp, fontFamily = AppFontCache.thmanyah, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                }
                                val hasExtra = isLive || !m.channel.isNullOrBlank() || !m.commentator.isNullOrBlank()
                                if (hasExtra) {
                                    Spacer(Modifier.height(6.dp))
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(14.dp)
                                    ) {
                                        if (isLive) {
                                            Text("● مباشر", color = exBad, fontSize = 13.sp, fontWeight = FontWeight.Bold, fontFamily = AppFontCache.thmanyah)
                                        }
                                        if (!m.channel.isNullOrBlank()) {
                                            Text("القناة: ${m.channel}", color = LocalExAccent.current, fontSize = 13.sp, fontFamily = AppFontCache.thmanyah, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        }
                                        if (!m.commentator.isNullOrBlank()) {
                                            Text("المعلّق: ${m.commentator}", color = exMuted, fontSize = 13.sp, fontFamily = AppFontCache.thmanyah, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            } else {
                Text("لا توجد مباريات في الوقت الحالي", color = exMuted, fontSize = 15.sp, fontFamily = AppFontCache.thmanyah)
            }

            ExSection("جدول الترتيب")
            if (espnStandings.isNotEmpty()) {
                val header = listOf("#", "النادي", "لعب", "فاز", "تعادل", "خسر", "له", "عليه", "الفارق", "النقاط")
                val weights = listOf(0.5f, 2.4f, 0.7f, 0.7f, 0.8f, 0.7f, 0.7f, 0.8f, 0.9f, 0.9f)
                val rows = espnStandings.take(20).map { s ->
                    val gdText = when {
                        s.gd > 0 -> "+${PalestineData.toArabicDigits(s.gd.toString())}"
                        s.gd < 0 -> PalestineData.toArabicDigits(s.gd.toString())
                        else -> PalestineData.toArabicDigits("0")
                    }
                    listOf(
                        PalestineData.toArabicDigits("${s.position}"),
                        s.team,
                        PalestineData.toArabicDigits("${s.played}"),
                        PalestineData.toArabicDigits("${s.won}"),
                        PalestineData.toArabicDigits("${s.drawn}"),
                        PalestineData.toArabicDigits("${s.lost}"),
                        PalestineData.toArabicDigits("${s.gf}"),
                        PalestineData.toArabicDigits("${s.ga}"),
                        gdText,
                        PalestineData.toArabicDigits("${s.points}")
                    )
                }
                //تمييز الفرق المتابعة (الفريق المفضل) باللون السائد المتكيّف، وإلا أعلى 4
                val highlights = espnStandings.take(20).map { s ->
                    if (config.favoriteTeam.isNotBlank()) s.team.contains(config.favoriteTeam, ignoreCase = true)
                    else s.position <= 4
                }
                ExTable(
                    header = header,
                    rows = rows,
                    weights = weights,
                    nameIndex = 1,
                    highlightRows = highlights,
                    boldLastIndex = 9
                )
            } else {
                Text("لا يوجد جدول ترتيب متاح", color = exMuted, fontSize = 15.sp, fontFamily = AppFontCache.thmanyah)
            }
        }
    }
}

@Composable
fun NewsExpandedDialog(
    newsArticles: List<NewsArticle>,
    config: LauncherConfig,
    onDismiss: () -> Unit,
    onNavigate: (String) -> Unit = {},
    dominantColor: Color = exBaseAccent
) {
    val countryName = when (config.countryCode) {
        "PS" -> "فلسطين"; "JO" -> "الأردن"; "SA" -> "السعودية"; "EG" -> "مصر"; else -> config.countryCode
    }
    val context = LocalContext.current
    var selected by remember(newsArticles) { mutableIntStateOf(0) }
    fun openLink(link: String) {
        if (link.isNotBlank()) runCatching {
            context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(link)))
        }
    }
    ExpandedScaffold("news", onNavigate, onDismiss, config.expansionFlipMode, config.tabAutoRotateIntervalMinutes, dominantColor) {
        if (newsArticles.isEmpty()) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("تعذّر تحميل الأخبار من RSS", color = LocalExAccent.current, fontSize = 18.sp, fontFamily = AppFontCache.thmanyahBold)
                    Spacer(Modifier.height(6.dp))
                    Text("تتم تجربة مصدر Bing News تلقائياً...", color = exMuted, fontSize = 14.sp, fontFamily = AppFontCache.thmanyah)
                }
            }
        } else {
            val list = newsArticles.take(20)
            val sel = selected.coerceIn(0, list.size - 1)
            val current = list[sel]
            Row(
                modifier = Modifier.fillMaxSize(),
                horizontalArrangement = Arrangement.spacedBy(28.dp)
            ) {
                // قائمة العناوين — يميناً بنسبة 55%
                Column(
                    modifier = Modifier
                        .weight(0.55f)
                        .fillMaxHeight()
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    list.forEachIndexed { i, article ->
                        val focused = i == sel
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .focusable()
                                .onFocusChanged { if (it.isFocused) selected = i }
                                .clickable { selected = i },
                            shape = RoundedCornerShape(10.dp),
                            color = if (focused) LocalExAccent.current.copy(alpha = 0.16f) else LocalExGlass.current,
                            border = BorderStroke(2.dp, if (focused) LocalExAccent.current else LocalExBorder.current)
                        ) {
                            Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)) {
                                Text(
                                    exStripHtml(article.title),
                                    color = if (focused) LocalExAccent.current else exText,
                                    fontSize = 16.sp,
                                    fontWeight = FontWeight.Bold,
                                    fontFamily = AppFontCache.thmanyah,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Spacer(Modifier.height(2.dp))
                                Text(
                                    "${article.source}  •  ${exPubAgo(article.pubDate)}",
                                    color = exMuted,
                                    fontSize = 12.sp,
                                    fontFamily = AppFontCache.thmanyah,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
                // لوحة المعاينة الجانبية — يساراً بنسبة 45%
                Surface(
                    modifier = Modifier
                        .weight(0.45f)
                        .fillMaxHeight(),
                    shape = RoundedCornerShape(12.dp),
                    color = LocalExGlass.current,
                    border = BorderStroke(1.dp, LocalExBorder.current)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 26.dp, vertical = 22.dp)
                    ) {
                        Column(modifier = Modifier.weight(1f).verticalScroll(rememberScrollState())) {
                            Text(
                                exStripHtml(current.title),
                                color = LocalExAccent.current,
                                fontSize = 24.sp,
                                fontWeight = FontWeight.Bold,
                                fontFamily = AppFontCache.thmanyahBold,
                                maxLines = 3,
                                overflow = TextOverflow.Ellipsis
                            )
                            Spacer(Modifier.height(10.dp))
                            Text(
                                "${current.source}  •  ${exPubAgo(current.pubDate)}  •  $countryName",
                                color = exMuted,
                                fontSize = 14.sp,
                                fontFamily = AppFontCache.thmanyah,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Spacer(Modifier.height(10.dp))
                            val cleanDesc = exStripHtml(current.description)
                            Text(
                                if (cleanDesc.isNotBlank()) cleanDesc else "لا يوجد ملخّص متاح لهذا الخبر.",
                                color = if (cleanDesc.isNotBlank()) exText else exMuted,
                                fontSize = 17.sp,
                                fontFamily = AppFontCache.thmanyah,
                                maxLines = 8,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Spacer(Modifier.height(6.dp))
                        //تلميح نصي واضح — الضغط على OK يفتح الخبر كاملاً
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .focusable()
                                .clickable { openLink(current.link) },
                            shape = RoundedCornerShape(10.dp),
                            color = LocalExAccent.current.copy(alpha = 0.14f),
                            border = BorderStroke(1.dp, LocalExAccent.current.copy(alpha = 0.5f))
                        ) {
                            Text(
                                "OK لقراءة الخبر كاملاً",
                                color = LocalExAccent.current,
                                fontSize = 16.sp,
                                fontWeight = FontWeight.Bold,
                                fontFamily = AppFontCache.thmanyah,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.fillMaxWidth().padding(vertical = 10.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun MarketExpandedDialog(
    forexRates: Map<String, Pair<Double, Boolean>>,
    cryptoPrices: List<Triple<String, String, String>>,
    config: LauncherConfig,
    onDismiss: () -> Unit,
    onNavigate: (String) -> Unit = {},
    dominantColor: Color = exBaseAccent
) {
    val selected: (String) -> Boolean = { key ->
        config.forexPairs.isEmpty() || config.forexPairs.contains(key)
    }
    ExpandedScaffold("prices", onNavigate, onDismiss, config.expansionFlipMode, config.tabAutoRotateIntervalMinutes, dominantColor) {
        Column(modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
            val currencyPairs = listOf(
                "USD/ILS", "EUR/USD", "GBP/USD", "USD/JPY", "USD/CHF", "AUD/USD", "USD/CAD", "NZD/USD",
                "USD/SAR", "USD/AED", "USD/JOD", "USD/QAR", "USD/BHD", "USD/OMR"
            ).filter { selected(it) && forexRates.containsKey(it) }
            ExSection("أزواج العملات")
            ExTable(
                header = listOf("الزوج", "السعر", "التغيّر"),
                rows = currencyPairs.map { pair ->
                    val (rate, isUp) = forexRates[pair]!!
                    listOf(
                        tickerArabicName(pair),
                        PalestineData.toArabicDigits(String.format(Locale.US, "%.4f", rate)),
                        if (isUp) "▲" else "▼"
                    )
                },
                weights = listOf(1.6f, 1.2f, 0.6f),
                nameIndex = 0,
                rowColors = currencyPairs.map { pair ->
                    val up = forexRates[pair]?.second ?: true
                    listOf(null, null, if (up) exGood else exBad)
                }
            )

            val metals = listOf("GOLD", "SILVER", "BRENT").filter { selected(it) && forexRates.containsKey(it) }
            ExSection("المعادن والطاقة")
            ExTable(
                header = listOf("الرمز", "السعر", "التغيّر"),
                rows = metals.map { symbol ->
                    val (rate, isUp) = forexRates[symbol]!!
                    listOf(
                        tickerArabicName(symbol),
                        PalestineData.toArabicDigits(String.format(Locale.US, "%.2f", rate)),
                        if (isUp) "▲" else "▼"
                    )
                },
                weights = listOf(1.6f, 1.2f, 0.6f),
                nameIndex = 0,
                rowColors = metals.map { symbol ->
                    val up = forexRates[symbol]?.second ?: true
                    listOf(null, null, if (up) exGood else exBad)
                }
            )

            val indices = listOf("SPX", "NASDAQ", "DJI").filter { selected(it) && forexRates.containsKey(it) }
            ExSection("المؤشرات")
            ExTable(
                header = listOf("المؤشر", "القيمة", "التغيّر"),
                rows = indices.map { symbol ->
                    val (rate, isUp) = forexRates[symbol]!!
                    listOf(
                        tickerArabicName(symbol),
                        PalestineData.toArabicDigits(String.format(Locale.US, "%.2f", rate)),
                        if (isUp) "▲" else "▼"
                    )
                },
                weights = listOf(1.6f, 1.2f, 0.6f),
                nameIndex = 0,
                rowColors = indices.map { symbol ->
                    val up = forexRates[symbol]?.second ?: true
                    listOf(null, null, if (up) exGood else exBad)
                }
            )

            val cryptos = cryptoPrices.filter { selected(it.first) }
            ExSection("العملات الرقمية")
            ExTable(
                header = listOf("العملة", "السعر", "التغيّر"),
                rows = cryptos.map { (symbol, price, change) ->
                    listOf(
                        tickerArabicName(symbol),
                        PalestineData.toArabicDigits("$price \$"),
                        PalestineData.toArabicDigits(change)
                    )
                },
                weights = listOf(1.4f, 1.2f, 0.9f),
                nameIndex = 0,
                rowColors = cryptos.map { (_, _, change) ->
                    val up = (change.toDoubleOrNull() ?: 0.0) >= 0.0
                    listOf(null, null, if (up) exGood else exBad)
                }
            )
        }
    }
}

@Composable
fun QuranRadiosExpandedDialog(
    quranRadios: List<QuranRadio>,
    config: LauncherConfig,
    prefs: LauncherPreferences,
    scope: CoroutineScope,
    onDismiss: () -> Unit,
    onNavigate: (String) -> Unit = {}
) {
    ExpandedScaffold("quran_radios", onNavigate, onDismiss, config.expansionFlipMode, config.tabAutoRotateIntervalMinutes) {
        if (quranRadios.isEmpty()) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text("لا توجد إذاعات متاحة", color = exMuted, fontSize = 16.sp, fontFamily = AppFontCache.thmanyah)
            }
        } else {
            Column(modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
                ExSection("البث المباشر")
                quranRadios.forEach { radio ->
                    val isSelected = config.quranStreamUrl == radio.url
                    Surface(
                        modifier = Modifier.fillMaxWidth().padding(vertical = 3.dp),
                        shape = RoundedCornerShape(12.dp),
                        color = if (isSelected) LocalExAccent.current.copy(alpha = 0.18f) else LocalExGlass.current,
                        border = BorderStroke(1.dp, if (isSelected) LocalExAccent.current else LocalExBorder.current)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(16.dp, 12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Default.GraphicEq, contentDescription = null, tint = if (isSelected) LocalExAccent.current else exMuted, modifier = Modifier.size(24.dp))
                                Text(radio.name, color = if (isSelected) LocalExAccent.current else exText, fontSize = 16.sp, fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium, fontFamily = AppFontCache.thmanyah)
                            }
                            if (isSelected) {
                                Text("✓ نشط", color = exGood, fontSize = 13.sp, fontWeight = FontWeight.Bold, fontFamily = AppFontCache.thmanyah)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun AllExpandedDialog(
    prayerInfo: PalestineData.PrayerDisplay,
    weatherDetail: WeatherDetail?,
    espnMatches: List<EspnMatch>,
    newsArticles: List<NewsArticle>,
    liveFeed: LiveFeedState,
    hijriDate: String,
    gregorianDate: String,
    config: LauncherConfig,
    onDismiss: () -> Unit,
    onNavigate: (String) -> Unit = {}
) {
    ExpandedScaffold("all", onNavigate, onDismiss, config.expansionFlipMode, config.tabAutoRotateIntervalMinutes) {
        Column(modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
            ExSummaryTile("الصلاة القادمة", prayerInfo.remainingText, exHot)
            val w = weatherDetail
            ExSummaryTile(
                "الطقس الآن",
                if (w != null) PalestineData.toArabicDigits("${config.cityName}: ${w.currentTemp}  •  رطوبة ${w.humidity}") else liveFeed.currentTemp.ifBlank { "جاري تحميل الطقس..." },
                LocalExAccent.current
            )
            espnMatches.firstOrNull()?.let { m ->
                ExSummaryTile("أهم مباراة", "${m.homeTeam} × ${m.awayTeam}  (${m.homeScore ?: "-"} - ${m.awayScore ?: "-"})", exGood)
            }
            newsArticles.firstOrNull()?.let { a ->
                ExSummaryTile("أهم خبر", a.title, LocalExAccent.current)
            }
            ExSummaryTile("التاريخ", "$hijriDate  |  $gregorianDate", exText)
        }
    }
}

@Composable
fun OccasionsExpandedDialog(config: LauncherConfig, onDismiss: () -> Unit, onNavigate: (String) -> Unit = {}) {
    val daysToRamadan = PalestineData.getDaysUntilRamadan()
    ExpandedScaffold("occasions", onNavigate, onDismiss, config.expansionFlipMode, config.tabAutoRotateIntervalMinutes) {
        Column(modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
            ExSummaryTile("رمضان المبارك", PalestineData.toArabicDigits("بعد $daysToRamadan يوماً"), exHot)
            ExSummaryTile("عيد الفطر", PalestineData.toArabicDigits("بعد ${daysToRamadan + 30} يوماً"), exGood)
            ExSummaryTile("عيد الأضحى", PalestineData.toArabicDigits("بعد ${daysToRamadan + 60} يوماً"), Color(0xFF7DD3FC))
            ExSummaryTile("المدينة", config.cityName, exMuted)
        }
    }
}

@Composable
fun DeviceExpandedDialog(config: LauncherConfig, onDismiss: () -> Unit, onNavigate: (String) -> Unit = {}) {
    val context = LocalContext.current
    var avail = 0L
    var total = 0L
    var freeGb = 0L
    try {
        val am = context.getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager
        val mi = ActivityManager.MemoryInfo()
        am.getMemoryInfo(mi)
        avail = mi.availMem / (1024 * 1024)
        total = mi.totalMem / (1024 * 1024)
    } catch (_: Exception) {}
    try {
        val stat = StatFs(Environment.getDataDirectory().path)
        freeGb = (stat.availableBlocksLong * stat.blockSizeLong) / (1024 * 1024 * 1024)
    } catch (_: Exception) {}
    ExpandedScaffold("device", onNavigate, onDismiss, config.expansionFlipMode, config.tabAutoRotateIntervalMinutes) {
        Column(modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
            ExSummaryTile("الذاكرة المتاحة", PalestineData.toArabicDigits("$avail MB من $total MB"), LocalExAccent.current)
            ExSummaryTile("المساحة الحرة", PalestineData.toArabicDigits("$freeGb GB"), exGood)
            ExSummaryTile("المدينة", config.cityName, exMuted)
        }
    }
}

@Composable
fun DateExpandedDialog(hijriDate: String, gregorianDate: String, config: LauncherConfig, onDismiss: () -> Unit, onNavigate: (String) -> Unit = {}) {
    ExpandedScaffold("date", onNavigate, onDismiss, config.expansionFlipMode, config.tabAutoRotateIntervalMinutes) {
        Column(modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
            ExSummaryTile("التقويم الهجري", hijriDate, LocalExAccent.current)
            ExSummaryTile("التقويم الميلادي", gregorianDate, exGood)
            ExSummaryTile("المدينة", config.cityName, exMuted)
        }
    }
}

@Composable
private fun ExBigQuote(text: String, source: String?, quran: Boolean) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = LocalExGlass.current,
        border = BorderStroke(1.dp, LocalExBorder.current)
    ) {
        Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 40.dp, vertical = 28.dp)) {
            Text(
                text,
                color = exText,
                fontSize = if (quran) 38.sp else 30.sp,
                lineHeight = if (quran) 68.sp else 52.sp,
                textAlign = TextAlign.Center,
                fontFamily = if (quran) AppFontCache.amiriQuran else AppFontCache.thmanyah,
                modifier = Modifier.fillMaxWidth()
            )
            if (!source.isNullOrBlank()) {
                Spacer(Modifier.height(14.dp))
                Text(
                    source,
                    color = LocalExAccent.current,
                    fontSize = 22.sp,
                    textAlign = TextAlign.Center,
                    fontFamily = AppFontCache.thmanyah,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    }
}

@Composable
private fun ExExplainCard(sections: List<Pair<String, String>>) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = LocalExGlass.current,
        border = BorderStroke(1.dp, LocalExBorder.current)
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 40.dp, vertical = 22.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            sections.forEach { (title, body) ->
                Text(title, color = LocalExAccent.current, fontSize = 22.sp, fontWeight = FontWeight.Bold, fontFamily = AppFontCache.thmanyah)
                Text(body, color = exText, fontSize = 26.sp, fontFamily = AppFontCache.thmanyah)
            }
        }
    }
}

@Composable
fun VerseExpandedDialog(
    config: LauncherConfig,
    onDismiss: () -> Unit,
    onNavigate: (String) -> Unit = {},
    dominantColor: Color = exBaseAccent,
    onOpenQuran: (Int, Int) -> Unit = { _, _ -> }
) {
    val context = LocalContext.current
    var verse by remember(config.cityTimeZone) { mutableStateOf<DailyVerse?>(null) }
    LaunchedEffect(config.cityTimeZone) {
        verse = withContext(Dispatchers.IO) { LiveRepository.dailyVerse(context, config.cityTimeZone) }
    }
    //فتح المصحف الداخلي المدمج على السورة والآية المعروضة
    fun openQuran() {
        val v = verse ?: return
        onOpenQuran(v.surahNumber, v.ayahNumber)
    }
    ExpandedScaffold("verse", onNavigate, onDismiss, config.expansionFlipMode, config.tabAutoRotateIntervalMinutes, dominantColor) {
        val v = verse
        if (v == null) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text("جاري تحميل آية اليوم...", color = exMuted, fontSize = 16.sp, fontFamily = AppFontCache.thmanyah)
            }
        } else {
            Column(
                modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                ExBigQuote("﴿${v.text}﴾", "سورة ${v.surahName} - الآية ${v.ayahNumber}", quran = true)
                //تلميح فتح المصحف — الضغط على OK يفتح الآية في المصحف
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .focusable()
                        .clickable { openQuran() },
                    shape = RoundedCornerShape(10.dp),
                    color = LocalExAccent.current.copy(alpha = 0.14f),
                    border = BorderStroke(1.dp, LocalExAccent.current.copy(alpha = 0.5f))
                ) {
                    Text(
                        "OK للفتح في المصحف",
                        color = LocalExAccent.current,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = AppFontCache.thmanyah,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth().padding(vertical = 10.dp)
                    )
                }
                ExExplainCard(
                    listOf(
                        "التفسير الميسر" to "لقراءة التفسير الميسر الكامل للآية، اضغط OK لفتحها في المصحف."
                    )
                )
            }
        }
    }
}

@Composable
fun HadithExpandedDialog(
    config: LauncherConfig,
    onDismiss: () -> Unit,
    onNavigate: (String) -> Unit = {},
    dominantColor: Color = exBaseAccent
) {
    val context = LocalContext.current
    var hadith by remember(config.cityTimeZone) { mutableStateOf<HadithItem?>(null) }
    LaunchedEffect(config.cityTimeZone) {
        hadith = withContext(Dispatchers.IO) { HadithRepository.daily(context, config.cityTimeZone) }
    }
    ExpandedScaffold("hadith", onNavigate, onDismiss, config.expansionFlipMode, config.tabAutoRotateIntervalMinutes, dominantColor) {
        val h = hadith
        if (h != null) {
            val sections = buildList {
                if (h.explanation.isNotBlank()) add("الشرح" to h.explanation)
                if (h.benefits.isNotBlank()) add("من فوائد الحديث" to h.benefits)
            }
            Column(
                modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                ExBigQuote(h.text, "المصدر: ${h.source}", quran = false)
                if (sections.isNotEmpty()) ExExplainCard(sections)
            }
        } else {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text("جاري تحميل الحديث الشريف...", color = exMuted, fontSize = 16.sp, fontFamily = AppFontCache.thmanyah)
            }
        }
    }
}

@Composable
fun TasksRemindersExpandedDialog(
    config: LauncherConfig,
    onAddTask: (String) -> Unit,
    onRemoveTask: (String) -> Unit,
    onAddReminder: (FamilyReminder) -> Unit,
    onDismiss: () -> Unit,
    onNavigate: (String) -> Unit = {}
) {
    val focusRequester = remember { FocusRequester() }
    LaunchedEffect(Unit) { runCatching { focusRequester.requestFocus() } }
    var input by remember { mutableStateOf("") }
    val fieldFocus = remember { FocusRequester() }
    var nameIn by remember { mutableStateOf("") }
    var dayIn by remember { mutableStateOf("") }
    var monthIn by remember { mutableStateOf("") }
    val daysToRamadan = PalestineData.getDaysUntilRamadan()
    ExpandedScaffold("tasks", onNavigate, onDismiss, config.expansionFlipMode, config.tabAutoRotateIntervalMinutes) {
        Column(modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
            ExSection("المهام")
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = input,
                    onValueChange = { input = it },
                    placeholder = { Text("أضف مهمة...", color = Color.Gray) },
                    modifier = Modifier.weight(1f).focusRequester(fieldFocus),
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done, keyboardType = KeyboardType.Text),
                    visualTransformation = VisualTransformation { TransformedText(it, OffsetMapping.Identity) }
                )
                Button(onClick = {
                    if (input.isNotBlank()) {
                        onAddTask(input.trim())
                        input = ""
                        runCatching { focusRequester.requestFocus() }
                    }
                }) { Text("إضافة") }
            }
            Spacer(Modifier.height(8.dp))
            config.tasks.forEach { t ->
                Row(
                    Modifier.fillMaxWidth().padding(vertical = 4.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("✓ $t", color = exText, fontSize = 15.sp, fontFamily = AppFontCache.thmanyah)
                    TextButton(onClick = { onRemoveTask(t) }) { Text("حذف", color = exBad) }
                }
                Box(Modifier.fillMaxWidth().height(1.dp).background(exLine))
            }
            if (config.tasks.isEmpty()) {
                Text("لا توجد مهام بعد", color = exMuted, fontSize = 14.sp, fontFamily = AppFontCache.thmanyah)
            }

            ExSection("التذكيرات العائلية")
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                OutlinedTextField(value = nameIn, onValueChange = { nameIn = it }, placeholder = { Text("الاسم", color = Color.Gray) }, modifier = Modifier.weight(1.4f), singleLine = true)
                OutlinedTextField(value = dayIn, onValueChange = { dayIn = it }, placeholder = { Text("يوم", color = Color.Gray) }, modifier = Modifier.weight(0.6f), singleLine = true, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number))
                OutlinedTextField(value = monthIn, onValueChange = { monthIn = it }, placeholder = { Text("شهر", color = Color.Gray) }, modifier = Modifier.weight(0.6f), singleLine = true, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number))
                Button(onClick = {
                    val d = dayIn.toIntOrNull()
                    val m = monthIn.toIntOrNull()
                    if (nameIn.isNotBlank() && d != null && m != null) {
                        onAddReminder(FamilyReminder(UUID.randomUUID().toString(), nameIn.trim(), m, d))
                        nameIn = ""
                        dayIn = ""
                        monthIn = ""
                    }
                }) { Text("حفظ") }
            }
            Spacer(Modifier.height(8.dp))
            config.reminders.forEach { r ->
                val left = calculateDaysUntilDate(r.month, r.day)
                Text(PalestineData.toArabicDigits("🎂 ${r.name} (${r.day}/${r.month}) - متبقي $left يوم"), color = exText, fontSize = 15.sp, fontFamily = AppFontCache.thmanyah)
                Box(Modifier.fillMaxWidth().height(1.dp).background(exLine))
            }
            if (config.reminders.isEmpty()) {
                Text("لا توجد تذكيرات بعد", color = exMuted, fontSize = 14.sp, fontFamily = AppFontCache.thmanyah)
            }

            ExSection("العدّ التنازلي")
            ExSummaryTile("رمضان المبارك", PalestineData.toArabicDigits("بعد $daysToRamadan يوماً"), exHot)
        }
    }
}