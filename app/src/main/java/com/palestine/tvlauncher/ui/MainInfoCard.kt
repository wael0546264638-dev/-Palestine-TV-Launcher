package com.palestine.tvlauncher.ui
import com.palestine.tvlauncher.network.*

import android.app.ActivityManager
import android.content.Context
import android.content.Intent
import android.os.Environment
import android.os.StatFs
import android.provider.Settings
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.*
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.animation.core.animate
import androidx.compose.animation.core.tween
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.key.*
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.material3.LocalTextStyle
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
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.palestine.tvlauncher.data.PalestineData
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
import java.util.*
import java.util.UUID


// اللون الافتراضي المتكيّف مع خلفية الشاشة (مستوحى من --pa في saudi-tv.html، بدل الأزرق الباهت)
private val DefaultCardDominant = Color(0xFF9DB8F2)

@Composable
private fun RowDivider(accent: Color) {
    // خط فاصل أفقي 1dp بأعلى وضوح — alpha ثابتة لا تتأثر بسلايدر الشفافية
    HorizontalDivider(color = accent.copy(alpha = 0.85f), thickness = 1.dp)
}

// عنوان قسم صغير (Medium 14sp) أعلى اليمين لكل تبويب، مع خط تدرّج سفلي
@Composable
private fun SectionTitle(text: String, accent: Color) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Text(
            text = text,
            color = accent,
            fontSize = 14.sp,
            fontWeight = FontWeight.Medium,
            fontFamily = AppFontCache.thmanyah,
            textAlign = TextAlign.Start,
            modifier = Modifier.fillMaxWidth()
        )
        Spacer(Modifier.height(2.dp))
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(1.dp)
                .background(Brush.horizontalGradient(listOf(accent.copy(alpha = 0.6f), Color.Transparent)))
        )
    }
}

@Composable
private fun SummaryTile(title: String, value: String, accent: Color) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        color = Color.White.copy(alpha = 0.06f),
        border = BorderStroke(1.dp, accent.copy(alpha = 0.4f))
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Text(title, color = accent, fontSize = 13.sp, fontWeight = FontWeight.Bold, fontFamily = AppFontCache.thmanyah)
            Spacer(Modifier.height(2.dp))
            Text(value, color = Color.White, fontSize = 15.sp, fontFamily = AppFontCache.notoNaskh)
        }
    }
}

@Composable
fun InteractiveTabsCard(
    modifier: Modifier = Modifier,
    config: LauncherConfig,
    prayerInfo: PalestineData.PrayerDisplay,
    liveFeed: LiveFeedState,
    hijriDate: String,
    gregorianDate: String,
    weatherDetail: WeatherDetail? = null,
    newsArticles: List<NewsArticle> = emptyList(),
    espnMatches: List<EspnMatch> = emptyList(),
    espnStandings: List<EspnStanding> = emptyList(),
    forexRates: Map<String, Pair<Double, Boolean>> = emptyMap(),
    cryptoPrices: List<Triple<String, String, String>> = emptyList(),
    quranRadios: List<QuranRadio> = emptyList(),
    onAddTask: (String) -> Unit,
    onRemoveTask: (String) -> Unit,
    onAddReminder: (FamilyReminder) -> Unit,
    onExpand: (Boolean) -> Unit = {},
    onExpandTab: (String) -> Unit = {},
    onOpenAthkar: () -> Unit = {},
    dominantColor: Color = DefaultCardDominant,
    cardFocusRequester: FocusRequester? = null,
    expanded: Boolean = false
) {
    val context = LocalContext.current
    val tabs = cardTabs
    var selectedTab by remember { mutableIntStateOf(0) }

    val effectiveTabs = remember(
        config.cardTabOrder, config.cardTabVisible,
        config.expansionTabOrder, config.expansionTabVisible,
        expanded
    ) {
        val order = if (expanded) config.expansionTabOrder else config.cardTabOrder
        val visible = if (expanded) config.expansionTabVisible else config.cardTabVisible
        val effectiveOrder = if (order.isEmpty()) tabs.map { it.key } else order
        val effectiveVisible = if (visible.isEmpty()) tabs.map { it.key }.toSet() else visible
        effectiveOrder.filter { effectiveVisible.contains(it) }.mapNotNull { key -> tabs.firstOrNull { it.key == key } }
    }
    var isExpanded by remember { mutableStateOf(false) }
    var cardHasFocus by remember { mutableStateOf(false) }
    val internalCardFocusRequester = remember { FocusRequester() }
    val actualCardFocusRequester = cardFocusRequester ?: internalCardFocusRequester
    var textFieldFocused by remember { mutableStateOf(false) }
    var isCardEntered by remember { mutableStateOf(false) }
    val tabFocusRequesters = remember { mutableMapOf<Int, FocusRequester>() }

    // اللون المتكيّف مع خلفية الشاشة السائدة (لون العنوان والخطوط الداخلية والإطار المحدّد)
    val accent = remember(dominantColor) { dominantColor.copy(alpha = 0.85f) }
    // لون التحديد/الوهج المتكيّف: مشتق من اللون السائد عند تفعيل التوهج، وإلا يبقى لون الإعدادات
    val glow = remember(dominantColor, config.focusGlowEnabled, config.focusGlowColor) {
        if (config.focusGlowEnabled) accent else Color(config.focusGlowColor)
    }
    // ظل نصي خفيف يفصل النصوص والأرقام عن الخلفيات الفاتحة عند أقصى شفافية
    val cardTextShadow = remember { Shadow(color = Color.Black.copy(alpha = 0.9f), offset = Offset(0f, 2f), blurRadius = 4f) }
    val glassAlpha = config.cardBgOpacity.coerceIn(0.08f, 0.92f)
    val glassBase = remember(dominantColor, glassAlpha) {
        // قاعدة داكنة أكثر Color(22, 28, 42) ممزوجة بنسبة 12% فقط من اللون السائد
        val base = Color(22, 28, 42)
        val mix = 0.12f
        Color(
            red = base.red * (1f - mix) + dominantColor.red * mix,
            green = base.green * (1f - mix) + dominantColor.green * mix,
            blue = base.blue * (1f - mix) + dominantColor.blue * mix,
            alpha = glassAlpha
        )
    }
    // إطار خارجي واضح بalpha ثابتة لا تقل مع شفافية الخلفية
    val faintBorder = remember(dominantColor) { dominantColor.copy(alpha = 0.80f) }
    // خط أفقي متدرّج رفيع تحت عنوان التبويب (مستوحى من .week .hd::after في saudi-tv.html)
    val headerGradient = remember(accent) {
        Brush.horizontalGradient(listOf(accent.copy(alpha = 0.5f), Color.Transparent))
    }

    val scope = rememberCoroutineScope()
    var todaysHadith by remember(config.cityTimeZone) { mutableStateOf<HadithItem?>(null) }
    LaunchedEffect(config.cityTimeZone) {
        todaysHadith = withContext(Dispatchers.IO) { HadithRepository.daily(context, config.cityTimeZone) }
    }

    LaunchedEffect(expanded) {
        if (expanded) {
            runCatching { actualCardFocusRequester.requestFocus() }
        }
    }
    if (expanded) {
        BackHandler(onBack = { onExpand(false) })
    }

    LaunchedEffect(isCardEntered) {
        if (isCardEntered && effectiveTabs.isNotEmpty()) {
            delay(80)
            val idx = selectedTab.coerceIn(0, effectiveTabs.lastIndex)
            runCatching { tabFocusRequesters[idx]?.requestFocus() }
        }
    }

    LaunchedEffect(effectiveTabs.size, config.customCardAllTabs) {
        if (effectiveTabs.isEmpty()) {
            selectedTab = 0
        } else if (config.customCardAllTabs) {
            selectedTab = effectiveTabs.lastIndex
        } else if (selectedTab >= effectiveTabs.size) {
            selectedTab = effectiveTabs.lastIndex
        }
    }

    // عند تغيير وضع التقليب من الإعدادات: صفّر الدخول فوراً ليبدأ المؤقت وشريط التقدم في نفس اللحظة
    LaunchedEffect(config.cardFlipMode) {
        isCardEntered = false
    }

    // تمييز مزدوج: إطار خارجي 2dp عند الوقوف، ونمط مختلف (إطار أعرض + توهّج داخلي) عند الدخول
    val cardBorderWidth = when {
        isCardEntered -> 3.dp
        cardHasFocus -> 2.dp
        else -> 1.dp
    }
    val cardBorderColor = when {
        isCardEntered -> glow
        cardHasFocus -> accent
        else -> faintBorder
    }
    val cardOuterGlowColor = when {
        isCardEntered && config.focusGlowEnabled -> glow.copy(alpha = 0.35f)
        cardHasFocus && config.focusGlowEnabled -> glow.copy(alpha = 0.22f)
        else -> Color.Transparent
    }
    // إطار داخلي مزدوج (توهّج داخلي مميز) يظهر فقط عند الدخول إلى البطاقة
    val innerFrameColor = if (isCardEntered) glow.copy(alpha = 0.55f) else Color.Transparent

    Surface(
        modifier = modifier
            .border(1.dp, cardOuterGlowColor, RoundedCornerShape(14.dp))
            .onFocusChanged { focusChange ->
                cardHasFocus = focusChange.hasFocus
                if (!focusChange.hasFocus && isCardEntered) {
                    isCardEntered = false
                }
            }
            .focusRequester(actualCardFocusRequester)
            .focusable()
            .onPreviewKeyEvent { event ->
                if (event.type != KeyEventType.KeyDown || textFieldFocused) return@onPreviewKeyEvent false
                when (event.key) {
                    Key.DirectionCenter, Key.Enter -> {
                        if (!isCardEntered && !expanded && effectiveTabs.isNotEmpty()) {
                            isCardEntered = true
                            true
                        } else if (isCardEntered && !expanded && effectiveTabs.isNotEmpty()) {
                            onExpand(true)
                            true
                        } else false
                    }
                    Key.Back -> {
                        if (isCardEntered) {
                            isCardEntered = false
                            runCatching { actualCardFocusRequester.requestFocus() }
                            true
                        } else if (expanded) {
                            onExpand(false)
                            true
                        } else false
                    }
                    Key.DirectionRight -> {
                        if (isCardEntered && effectiveTabs.isNotEmpty()) {
                            selectedTab = (selectedTab - 1 + effectiveTabs.size) % effectiveTabs.size
                            runCatching { tabFocusRequesters[selectedTab]?.requestFocus() }
                            true
                        } else if (expanded && effectiveTabs.isNotEmpty()) {
                            selectedTab = (selectedTab - 1 + effectiveTabs.size) % effectiveTabs.size
                            true
                        } else false
                    }
                    Key.DirectionLeft -> {
                        if (isCardEntered && effectiveTabs.isNotEmpty()) {
                            selectedTab = (selectedTab + 1) % effectiveTabs.size
                            runCatching { tabFocusRequesters[selectedTab]?.requestFocus() }
                            true
                        } else if (expanded && effectiveTabs.isNotEmpty()) {
                            selectedTab = (selectedTab + 1) % effectiveTabs.size
                            true
                        } else false
                    }
                    else -> false
                }
            },
        shape = RoundedCornerShape(12.dp),
        color = glassBase,
        border = BorderStroke(
            width = cardBorderWidth,
            color = cardBorderColor
        )
    ) {
        CompositionLocalProvider(LocalTextStyle provides LocalTextStyle.current.copy(shadow = cardTextShadow)) {
        Column(
            modifier = Modifier
                .then(if (expanded) Modifier.fillMaxSize() else Modifier.wrapContentHeight())
                .padding(12.dp)
                .padding(bottom = 8.dp)
        ) {
            val currentTabTitle = effectiveTabs.getOrElse(selectedTab) { null }?.title ?: ""
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 1.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Start
            ) {
                if (isCardEntered && effectiveTabs.size > 1) {
                    Icon(
                        Icons.Default.KeyboardArrowLeft,
                        contentDescription = "التالي",
                        tint = accent,
                        modifier = Modifier
                            .size(18.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .clickable { selectedTab = (selectedTab + 1) % effectiveTabs.size }
                            .padding(2.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                }
                Text(
                    text = currentTabTitle,
                    color = accent,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Medium,
                    letterSpacing = 0.08.em,
                    textAlign = TextAlign.Start,
                    fontFamily = AppFontCache.thmanyah
                )
                if (isCardEntered && effectiveTabs.size > 1) {
                    Spacer(modifier = Modifier.width(6.dp))
                    Icon(
                        Icons.Default.KeyboardArrowRight,
                        contentDescription = "السابق",
                        tint = accent,
                        modifier = Modifier
                            .size(18.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .clickable { selectedTab = (selectedTab - 1 + effectiveTabs.size) % effectiveTabs.size }
                            .padding(2.dp)
                    )
                }
            }
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(1.dp)
                    .background(headerGradient)
            )

            Spacer(modifier = Modifier.height(6.dp))

            // حركة الظهور الناعمة weekIn: انزلاق رأسي لطيف 8dp عند تقليب التبويبات
            val appearDensity = LocalDensity.current
            var appearY by remember { mutableFloatStateOf(0f) }
            var appearAlpha by remember { mutableFloatStateOf(1f) }
            LaunchedEffect(selectedTab) {
                val full = with(appearDensity) { 8.dp.toPx() }
                appearAlpha = 0f
                animate(0f, 1f, animationSpec = tween(240)) { value, _ ->
                    appearY = full * (1f - value)
                    appearAlpha = value
                }
                appearY = 0f
                appearAlpha = 1f
            }

            Box(
                modifier = if (expanded)
                    Modifier.weight(1f).fillMaxWidth()
                else
                    Modifier.wrapContentHeight().fillMaxWidth()
                        .graphicsLayer {
                            translationY = appearY
                            alpha = appearAlpha
                        }
            ) {
                val currentTab = effectiveTabs.getOrElse(selectedTab) { null }
                when (currentTab?.key) {
                     "prayer" -> Column(modifier = Modifier.padding(horizontal = 12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            // العدّ التنازلي معزول هنا حتى لا يُعاد رسم الشاشة الرئيسية كل دقيقة
                            var prayerTick by remember(prayerInfo, config.cityTimeZone) { mutableStateOf(prayerInfo) }
                            LaunchedEffect(prayerInfo, config.cityTimeZone) {
                                while (true) {
                                    prayerTick = PalestineData.computeNextPrayer(prayerTick, config.cityTimeZone)
                                    val delayMillis = (60_000L - (System.currentTimeMillis() % 60_000L)).coerceAtLeast(1_000L)
                                    delay(delayMillis)
                                }
                            }
                            SectionTitle("مواقيت اليوم", accent)
                            Text(prayerTick.remainingText, color = accent, fontWeight = FontWeight.Bold, fontSize = 16.sp, fontFamily = AppFontCache.thmanyah)
                          val rows = listOf(
                              "الفجر" to prayerTick.fajr,
                              "الشروق" to prayerTick.sunrise,
                              "الظهر" to prayerTick.dhuhr,
                              "العصر" to prayerTick.asr,
                              "المغرب" to prayerTick.maghrib,
                              "العشاء" to prayerTick.isha
                          )
                          rows.forEachIndexed { index, (name, time) ->
                               val isNext = prayerTick.nextPrayerName == name
                               Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 12.dp, vertical = 2.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        name,
                                        color = if (isNext) accent else Color.White,
                                        fontWeight = if (isNext) FontWeight.Bold else FontWeight.Normal,
                                        fontSize = 16.sp,
                                        fontFamily = AppFontCache.thmanyah
                                    )
                                    Text(
                                        time,
                                        color = if (isNext) accent else Color(0xFFE2E8F0),
                                        fontWeight = if (isNext) FontWeight.Bold else FontWeight.Normal,
                                        fontSize = 16.sp,
                                        fontFamily = AppFontCache.thmanyah
                                    )
                               }
                               if (index < rows.lastIndex) RowDivider(accent)
                          }
                      }
                        "weather" -> Column(modifier = Modifier.padding(horizontal = 12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                           val detail = weatherDetail
                           if (detail != null) {
                                Text(
                                     PalestineData.toArabicDigits("الطقس في ${config.cityName}: ${detail.currentTemp}"),
                                    color = accent,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 16.sp,
                                    fontFamily = AppFontCache.thmanyah
                                )
                                Text(
                                    PalestineData.toArabicDigits("احتمالية المطر: ${detail.precipitationProbability}%"),
                                    color = Color(0xFF90CAF9),
                                    fontSize = 14.sp,
                                    fontFamily = AppFontCache.thmanyah
                                )
                                 Spacer(modifier = Modifier.height(4.dp))
                                  SectionTitle("الأيام القادمة", accent)
                                 Column {
                                     // 5 أيام فقط: اليوم + 4 أيام قادمة (بدون القائمة الساعية الطويلة)
                                     detail.daily.take(5).forEachIndexed { index, day ->
                                         Row(
                                             modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp),
                                             horizontalArrangement = Arrangement.SpaceBetween,
                                             verticalAlignment = Alignment.CenterVertically
                                         ) {
                                             Text(day.date, color = Color.White, fontSize = 16.sp, fontFamily = AppFontCache.thmanyah)
                                            Text(
                                                 PalestineData.toArabicDigits("العظمى ${day.max} / الصغرى ${day.min}  •  مطر ${day.precipProb}%"),
                                                color = accent,
                                                fontSize = 14.sp,
                                                fontFamily = AppFontCache.thmanyah
                                            )
                                        }
                                         if (index < 4) RowDivider(accent)
                                    }
                                }
                            } else {
                                Box(Modifier.fillMaxWidth().padding(vertical = 16.dp), contentAlignment = Alignment.Center) {
                                     Text("جاري تحميل تفاصيل الطقس من المصدر المباشر...", color = accent, fontSize = 16.sp, fontFamily = AppFontCache.thmanyah)
                                }
                            }
                        }
                          "matches" -> Column(modifier = Modifier.padding(horizontal = 12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                             SectionTitle("ترتيب الدوري", accent)
                            val standings = espnStandings.take(5)
                            if (standings.isNotEmpty()) {
                                Column {
                                   standings.forEachIndexed { index, standing ->
                                       val isFav = config.favoriteTeam.isNotBlank() &&
                                           standing.team.contains(config.favoriteTeam, ignoreCase = true)
                                       Row(
                                           Modifier.fillMaxWidth().padding(vertical = 2.dp),
                                           horizontalArrangement = Arrangement.SpaceBetween,
                                           verticalAlignment = Alignment.CenterVertically
                                       ) {
                                            Text(
                                                PalestineData.toArabicDigits("${standing.position}. ${standing.team}"),
                                                color = if (isFav) accent else Color.White,
                                                fontWeight = if (isFav) FontWeight.Bold else FontWeight.Normal,
                                                fontSize = 16.sp,
                                                fontFamily = AppFontCache.thmanyah
                                            )
                                            Text(
                                                PalestineData.toArabicDigits("لعب ${standing.played} • رصيد ${standing.points} نقطة"),
                                                color = if (isFav) accent else Color(0xFF34D399),
                                                fontSize = 14.sp,
                                                fontFamily = AppFontCache.thmanyah
                                            )
                                       }
                                       if (index < standings.lastIndex) RowDivider(accent)
                                   }
                                }
                            } else {
                                Text("لا يوجد جدول ترتيب متاح", color = Color(0xFF94A3B8), fontSize = 14.sp, fontFamily = AppFontCache.thmanyah)
                            }
                             Spacer(modifier = Modifier.height(6.dp))
                              SectionTitle("مباريات فرقك", accent)
                             val matches = espnMatches.take(5)
                             if (matches.isNotEmpty()) {
                                Column {
                                    matches.forEachIndexed { index, match ->
                                        Row(
                                            Modifier.fillMaxWidth().padding(vertical = 2.dp),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Column {
                                                Text(match.homeTeam, color = Color.White, fontSize = 16.sp, fontFamily = AppFontCache.thmanyah)
                                                Text(match.awayTeam, color = Color(0xFF94A3B8), fontSize = 14.sp, fontFamily = AppFontCache.thmanyah)
                                            }
                                            Column(horizontalAlignment = Alignment.End) {
                                                Text("${match.homeScore ?: "-"} - ${match.awayScore ?: "- "}", color = accent, fontWeight = FontWeight.Bold, fontSize = 16.sp, fontFamily = AppFontCache.thmanyah)
                                                Text(match.status, color = Color(0xFF64B5F6), fontSize = 12.sp, fontFamily = AppFontCache.thmanyah)
                                                match.channel?.takeIf { it.isNotBlank() }?.let {
                                                    Text("القناة: $it", color = Color(0xFFCBD5E1), fontSize = 11.sp, fontFamily = AppFontCache.thmanyah)
                                                }
                                                match.commentator?.takeIf { it.isNotBlank() }?.let {
                                                    Text("المعلّق: $it", color = Color(0xFFCBD5E1), fontSize = 11.sp, fontFamily = AppFontCache.thmanyah)
                                                }
                                            }
                                        }
                                        if (index < matches.lastIndex) RowDivider(accent)
                                    }
                                }
                            } else {
                                Text("لا توجد مباريات متاحة للفريق في الوقت الحالي", color = Color(0xFF94A3B8), fontSize = 14.sp, fontFamily = AppFontCache.thmanyah)
                            }
                        }
                        "date" -> Column(
                            modifier = Modifier.wrapContentHeight().padding(horizontal = 12.dp),
                            verticalArrangement = Arrangement.Center,
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text("التقويم الهجري", color = accent, fontSize = 14.sp, fontFamily = AppFontCache.thmanyah)
                            Text(hijriDate, color = Color.White, fontSize = 22.sp, fontFamily = AppFontCache.notoNaskh)
                            Spacer(modifier = Modifier.height(6.dp))
                            Text("التقويم الميلادي", color = accent, fontSize = 14.sp, fontFamily = AppFontCache.thmanyah)
                            Text(gregorianDate, color = Color.White, fontSize = 20.sp, fontFamily = AppFontCache.notoNaskh)
                       }
                         "verse" -> {
                             val verse = remember(config.cityTimeZone) { LiveRepository.dailyVerse(context, config.cityTimeZone) }
                             if (verse != null) {
                                 Column(
                                     modifier = Modifier.wrapContentHeight().fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp),
                                     verticalArrangement = Arrangement.spacedBy(6.dp)
                                 ) {
                                     SectionTitle("آية اليوم", accent)
                                     Text(
                                         PalestineData.toArabicDigits("سورة ${verse.surahName} : آية ${verse.ayahNumber}"),
                                         color = accent,
                                         fontSize = 14.sp,
                                         fontWeight = FontWeight.Medium,
                                         fontFamily = AppFontCache.thmanyah,
                                         textAlign = TextAlign.End,
                                         modifier = Modifier.fillMaxWidth()
                                     )
                                     Text(
                                         "﴿ ${verse.text} ﴾",
                                         color = Color.White,
                                         fontSize = 20.sp,
                                         textAlign = TextAlign.Center,
                                         fontFamily = AppFontCache.amiriQuran,
                                         modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)
                                     )
                                 }
                             } else {
                                 Box(Modifier.wrapContentHeight().fillMaxWidth().padding(vertical = 16.dp), contentAlignment = Alignment.Center) {
                                     Text("جاري تحميل آية اليوم...", color = accent, fontSize = 16.sp, fontFamily = AppFontCache.thmanyah)
                                 }
                             }
                         }
                         "hadith" -> Column(modifier = Modifier.padding(horizontal = 12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            val hadith = todaysHadith
                             if (hadith != null) {
                                  SectionTitle("حديث اليوم", accent)
                                  Text(hadith.text, color = Color.White, fontSize = 16.sp, textAlign = TextAlign.Center, fontFamily = AppFontCache.thmanyah, modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp))
                                 Text("المصدر: ${hadith.source.ifBlank { "مستنبط" }}", color = accent, fontSize = 14.sp, fontFamily = AppFontCache.thmanyah, textAlign = TextAlign.End, modifier = Modifier.fillMaxWidth())
                            } else {
                                Box(Modifier.fillMaxWidth().padding(vertical = 16.dp), contentAlignment = Alignment.Center) {
                                    Text("جاري تحميل حديث اليوم...", color = accent, fontSize = 16.sp, fontFamily = AppFontCache.thmanyah)
                               }
                           }
                       }
                       "adhkar" -> LazyColumn(modifier = Modifier.padding(horizontal = 12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                          item {
                              Surface(
                                  modifier = Modifier.fillMaxWidth().clickable { onOpenAthkar() },
                                  shape = RoundedCornerShape(12.dp),
                                  color = Color(0xFFFBBF24).copy(alpha = 0.18f),
                                  border = BorderStroke(1.dp, Color(0xFFFBBF24))
                              ) {
                                   Text(
                                       "فتح نافذة الأذكار الكاملة",
                                       color = Color(0xFFFBBF24),
                                       fontSize = 15.sp,
                                       fontWeight = FontWeight.Bold,
                                       textAlign = TextAlign.Center,
                                       fontFamily = AppFontCache.thmanyah,
                                       modifier = Modifier.fillMaxWidth().padding(12.dp)
                                   )
                              }
                          }
                           itemsIndexed(PalestineData.adhkarList) { index, item ->
                               Text("• $item", color = Color.White, fontSize = 14.sp, fontFamily = AppFontCache.notoNaskh)
                               if (index < PalestineData.adhkarList.lastIndex) RowDivider(accent)
                           }
                       }
                        "news" -> {
                            // 3 أخبار كحد أقصى (عنوان واضح وتحته المصدر والوقت) بدون تكديس 4 أقسام طويلة
                            val topNews = remember(newsArticles) { newsArticles.take(3) }
                            LazyColumn(modifier = Modifier.padding(horizontal = 12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                if (topNews.isEmpty()) {
                                    item { Text("جاري تحميل الأخبار من مصادر الدولة...", color = Color(0xFF94A3B8), fontSize = 14.sp, fontFamily = AppFontCache.thmanyah) }
                                } else {
                                    itemsIndexed(topNews) { index, article ->
                                        val cleanTitle = exStripHtml(article.title)
                                        Column(modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp)) {
                                            Text(cleanTitle, color = Color.White, fontSize = 16.sp, fontWeight = FontWeight.Bold, maxLines = 2, overflow = TextOverflow.Ellipsis, fontFamily = AppFontCache.thmanyah)
                                            Spacer(Modifier.height(2.dp))
                                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                                Text("المصدر: ${article.source}", color = accent, fontSize = 12.sp, fontFamily = AppFontCache.thmanyah)
                                                Text(PalestineData.toArabicDigits(article.pubDate.takeIf { it.isNotBlank() } ?: "تاريخ النشر غير محدد"), color = Color(0xFF94A3B8), fontSize = 12.sp, fontFamily = AppFontCache.thmanyah)
                                            }
                                        }
                                        if (index < topNews.lastIndex) RowDivider(accent)
                                    }
                                }
                            }
                        }
                        "prices" -> {
                            val rows = remember(config.forexPairs, forexRates, cryptoPrices, liveFeed.prices) {
                                val selected: (String) -> Boolean = { key ->
                                    config.forexPairs.isEmpty() || config.forexPairs.contains(key)
                                }
                                val forexOrder = listOf(
                                    "USD/ILS", "EUR/USD", "GBP/USD", "USD/JPY", "USD/CHF", "AUD/USD", "USD/CAD", "NZD/USD",
                                    "USD/SAR", "USD/AED", "USD/JOD", "USD/QAR", "USD/BHD", "USD/OMR",
                                    "GOLD", "SILVER", "BRENT",
                                    "SPX", "NASDAQ", "DJI"
                                )
                                val orderedKeys = mutableListOf<String>()
                                forexOrder.forEach { if (selected(it)) orderedKeys.add(it) }
                                cryptoPrices.forEach { (symbol, _, _) -> if (selected(symbol)) orderedKeys.add(symbol) }

                                orderedKeys.mapNotNull { pair ->
                                    val info: Pair<String, Boolean>? = when {
                                        forexRates.containsKey(pair) -> forexRates[pair]!!.let { (rate, isUp) ->
                                            PalestineData.toArabicDigits(String.format(Locale.US, "%.4f", rate)) to isUp
                                        }
                                        cryptoPrices.any { it.first == pair } -> cryptoPrices.first { it.first == pair }.let { c ->
                                            PalestineData.toArabicDigits(c.second) to ((c.third.toDoubleOrNull() ?: 0.0) >= 0)
                                        }
                                        liveFeed.prices.containsKey(pair) -> liveFeed.prices[pair]
                                        else -> null
                                    }
                                    info?.let { Triple(pair, it.first, it.second) }
                                }
                            }

                            LazyColumn(modifier = Modifier.padding(horizontal = 12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                if (rows.isEmpty()) {
                                    item {
                                        Box(Modifier.fillMaxWidth().height(120.dp), contentAlignment = Alignment.Center) {
                                            Text("جاري تحميل أسعار الأسواق من المصادر المباشرة...", color = accent, fontSize = 15.sp, fontFamily = AppFontCache.notoNaskh)
                                        }
                                    }
                                } else {
                                    itemsIndexed(rows) { index, (pair, value, isUp) ->
                                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                            Text(tickerArabicName(pair), color = Color.White, fontFamily = AppFontCache.notoNaskh)
                                            Text("$value ${if (isUp) "▲" else "▼"}", color = if (isUp) Color(0xFF34D399) else Color(0xFFF87171), fontFamily = AppFontCache.notoNaskh, textAlign = TextAlign.End, modifier = Modifier.width(120.dp))
                                        }
                                        if (index < rows.lastIndex) RowDivider(accent)
                                    }
                                }
                            }
                        }
                        "occasions" -> {
                            val daysToRamadan = remember { PalestineData.getDaysUntilRamadan() }
                          Column(modifier = Modifier.padding(horizontal = 12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                              Text("المناسبات الإسلامية:", color = accent, fontFamily = AppFontCache.thmanyah)
                              Text(PalestineData.toArabicDigits("• رمضان المبارك: بعد $daysToRamadan يوم"), color = Color.White, fontFamily = AppFontCache.notoNaskh)
                              RowDivider(accent)
                              Text(PalestineData.toArabicDigits("• عيد الفطر: بعد ${daysToRamadan + 30} يوم"), color = Color(0xFFCBD5E1), fontFamily = AppFontCache.notoNaskh)
                          }
                       }
                       "device" -> {
                           // فحص الذاكرة والتخزين على خيط IO حتى لا يجمّد التنقل
                           var avail by remember { mutableStateOf(0L) }
                           var total by remember { mutableStateOf(0L) }
                           var gb by remember { mutableStateOf(0L) }
                           LaunchedEffect(Unit) {
                               withContext(Dispatchers.IO) {
                                   try {
                                       val am = context.getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager
                                       val mi = ActivityManager.MemoryInfo()
                                       am.getMemoryInfo(mi)
                                       avail = mi.availMem / (1024 * 1024)
                                       total = mi.totalMem / (1024 * 1024)
                                   } catch (_: Exception) {
                                   }
                                   try {
                                       val stat = StatFs(Environment.getDataDirectory().path)
                                       gb = (stat.availableBlocksLong * stat.blockSizeLong) / (1024 * 1024 * 1024)
                                   } catch (_: Exception) {
                                   }
                               }
                           }
                             Column(modifier = Modifier.padding(horizontal = 12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                 Text("حالة جهاز TV Box:", color = accent, fontFamily = AppFontCache.thmanyah)
                                 Text(PalestineData.toArabicDigits("الذاكرة المتاحة: $avail MB / $total MB"), color = Color.White, fontFamily = AppFontCache.notoNaskh)
                                 RowDivider(accent)
                                 Text(PalestineData.toArabicDigits("المساحة المتبقية: $gb GB"), color = Color.White, fontFamily = AppFontCache.notoNaskh)
                             }
                        }
                       "tasks" -> {
                           var taskInput by remember { mutableStateOf("") }
                           var taskEditing by remember { mutableStateOf(false) }
                           val taskFocusRequester = remember { FocusRequester() }
                            Column(modifier = Modifier.padding(horizontal = 12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                   OutlinedTextField(
                                       value = taskInput,
                                      onValueChange = { taskInput = it },
                                      placeholder = { Text("أضف مهمة...", color = Color.Gray) },
                                      modifier = Modifier
                                          .weight(1f)
                                          .focusRequester(taskFocusRequester)
                                          .onFocusChanged { textFieldFocused = it.isFocused }
                                          .onPreviewKeyEvent { event ->
                                              if (event.type == KeyEventType.KeyDown) {
                                                  when (event.key) {
                                                      Key.DirectionCenter, Key.Enter -> {
                                                          if (!taskEditing) {
                                                              taskEditing = true
                                                              true
                                                          } else false
                                                      }
                                                      Key.Back -> {
                                                          if (taskEditing) {
                                                              taskEditing = false
                                                              true
                                                          } else false
                                                      }
                                                      else -> false
                                                  }
                                              } else false
                                          },
                                      singleLine = true,
                                      keyboardOptions = KeyboardOptions(
                                          imeAction = if (taskEditing) ImeAction.Done else ImeAction.None,
                                          keyboardType = KeyboardType.Text
                                      ),
                                      visualTransformation = VisualTransformation { TransformedText(it, OffsetMapping.Identity) }
                                  )
                                  Button(onClick = {
                                      if (taskInput.isNotBlank()) { onAddTask(taskInput.trim()); taskInput = "" }
                                   }) { Text("إضافة", fontFamily = AppFontCache.notoNaskh) }
                              }
                               LazyColumn {
                                   itemsIndexed(config.tasks) { index, t ->
                                       Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                           Text("✓ $t", color = Color.White, fontFamily = AppFontCache.notoNaskh)
                                           TextButton(onClick = { onRemoveTask(t) }) { Text("حذف", color = Color(0xFFF87171), fontFamily = AppFontCache.notoNaskh) }
                                       }
                                       if (index < config.tasks.lastIndex) RowDivider(accent)
                                   }
                               }
                          }
                       }
                       "reminders" -> {
                           var nameIn by remember { mutableStateOf("") }
                           var dayIn by remember { mutableStateOf("") }
                           var monthIn by remember { mutableStateOf("") }
                           var nameEditing by remember { mutableStateOf(false) }
                           var dayEditing by remember { mutableStateOf(false) }
                           var monthEditing by remember { mutableStateOf(false) }
                           val nameFocusRequester = remember { FocusRequester() }
                           val dayFocusRequester = remember { FocusRequester() }
                           val monthFocusRequester = remember { FocusRequester() }
                           Column(modifier = Modifier.padding(horizontal = 12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                               Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                  OutlinedTextField(value = nameIn, onValueChange = { nameIn = it }, placeholder = { Text("الاسم", color = Color.Gray) }, modifier = Modifier.weight(1.4f).focusRequester(nameFocusRequester).onFocusChanged { textFieldFocused = it.isFocused }.onPreviewKeyEvent { event ->
                                      if (event.type == KeyEventType.KeyDown) {
                                          when (event.key) {
                                              Key.DirectionCenter, Key.Enter -> { if (!nameEditing) { nameEditing = true; true } else false }
                                              Key.Back -> { if (nameEditing) { nameEditing = false; true } else false }
                                              else -> false
                                          }
                                      } else false
                                  }, singleLine = true, keyboardOptions = KeyboardOptions(imeAction = if (nameEditing) ImeAction.Next else ImeAction.None, keyboardType = KeyboardType.Text), visualTransformation = VisualTransformation { TransformedText(it, OffsetMapping.Identity) })
                                  OutlinedTextField(value = dayIn, onValueChange = { dayIn = it }, placeholder = { Text("يوم", color = Color.Gray) }, modifier = Modifier.weight(0.6f).focusRequester(dayFocusRequester).onFocusChanged { textFieldFocused = it.isFocused }.onPreviewKeyEvent { event ->
                                      if (event.type == KeyEventType.KeyDown) {
                                          when (event.key) {
                                              Key.DirectionCenter, Key.Enter -> { if (!dayEditing) { dayEditing = true; true } else false }
                                              Key.Back -> { if (dayEditing) { dayEditing = false; true } else false }
                                              else -> false
                                          }
                                      } else false
                                  }, singleLine = true, keyboardOptions = KeyboardOptions(imeAction = if (dayEditing) ImeAction.Next else ImeAction.None, keyboardType = KeyboardType.Number), visualTransformation = VisualTransformation { TransformedText(it, OffsetMapping.Identity) })
                                  OutlinedTextField(value = monthIn, onValueChange = { monthIn = it }, placeholder = { Text("شهر", color = Color.Gray) }, modifier = Modifier.weight(0.6f).focusRequester(monthFocusRequester).onFocusChanged { textFieldFocused = it.isFocused }.onPreviewKeyEvent { event ->
                                      if (event.type == KeyEventType.KeyDown) {
                                          when (event.key) {
                                              Key.DirectionCenter, Key.Enter -> { if (!monthEditing) { monthEditing = true; true } else false }
                                              Key.Back -> { if (monthEditing) { monthEditing = false; true } else false }
                                              else -> false
                                          }
                                      } else false
                                  }, singleLine = true, keyboardOptions = KeyboardOptions(imeAction = if (monthEditing) ImeAction.Done else ImeAction.None, keyboardType = KeyboardType.Number), visualTransformation = VisualTransformation { TransformedText(it, OffsetMapping.Identity) })
                                  Button(onClick = {
                                      val d = dayIn.toIntOrNull(); val m = monthIn.toIntOrNull()
                                      if (nameIn.isNotBlank() && d != null && m != null) {
                                          onAddReminder(FamilyReminder(UUID.randomUUID().toString(), nameIn.trim(), m, d))
                                          nameIn = ""; dayIn = ""; monthIn = ""
                                      }
                                   }) { Text("حفظ", fontFamily = AppFontCache.notoNaskh) }
                              }
                               LazyColumn {
                                   itemsIndexed(config.reminders) { index, r ->
                                       val left = calculateDaysUntilDate(r.month, r.day)
                                       Text(PalestineData.toArabicDigits("🎂 ${r.name} (${r.day}/${r.month}) - متبقي $left يوم"), color = Color.White, fontSize = 14.sp, fontFamily = AppFontCache.notoNaskh)
                                       if (index < config.reminders.lastIndex) RowDivider(accent)
                                   }
                               }
                          }
                       }
                       "all" -> LazyColumn(modifier = Modifier.padding(horizontal = 12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            item { Text("نظرة شاملة", color = accent, fontSize = 16.sp, fontWeight = FontWeight.Bold, fontFamily = AppFontCache.thmanyah) }
                            item {
                                var allTick by remember(prayerInfo, config.cityTimeZone) { mutableStateOf(prayerInfo) }
                                LaunchedEffect(prayerInfo, config.cityTimeZone) {
                                    while (true) {
                                        allTick = PalestineData.computeNextPrayer(allTick, config.cityTimeZone)
                                        val delayMillis = (60_000L - (System.currentTimeMillis() % 60_000L)).coerceAtLeast(1_000L)
                                        delay(delayMillis)
                                    }
                                }
                                SummaryTile("الصلاة القادمة", allTick.remainingText, accent)
                            }
                           item {
                               val w = weatherDetail
                               SummaryTile(
                                   "الطقس الآن",
                                   if (w != null) PalestineData.toArabicDigits("${w.currentTemp}  •  رطوبة ${w.humidity}  •  رياح ${w.wind}") else liveFeed.currentTemp.ifBlank { "جاري تحميل الطقس..." },
                                   accent
                               )
                           }
                           espnMatches.firstOrNull()?.let { m ->
                               item { SummaryTile("أهم مباراة", "${m.homeTeam} × ${m.awayTeam}  (${m.homeScore ?: "-"} - ${m.awayScore ?: "-"})", Color(0xFF34D399)) }
                           }
                           newsArticles.firstOrNull()?.let { a ->
                               item { SummaryTile("أهم خبر", a.title, Color(0xFFA78BFA)) }
                           }
                           item { SummaryTile("التاريخ", "$hijriDate  |  $gregorianDate", Color(0xFFE2E8F0)) }
                       }
                  }
            }

            // حاوية سفلية مستقلة ثابتة: فاصل واضح + نقاط التقليب + شريط الوقت
            HorizontalDivider(color = accent.copy(alpha = 0.85f))

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 4.dp, bottom = 2.dp),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {
                effectiveTabs.forEachIndexed { idx, _ ->
                    val active = selectedTab == idx
                    val dotFr = remember(idx) { FocusRequester() }
                    tabFocusRequesters[idx] = dotFr
                    Box(
                        modifier = Modifier
                            .then(
                                if (expanded || isCardEntered) Modifier
                                    .focusRequester(dotFr)
                                    .focusable()
                                    .onFocusChanged { if (it.isFocused) selectedTab = idx }
                                    .clickable { selectedTab = idx }
                                else Modifier
                            )
                            .size(if (active) 7.dp else 5.dp)
                            .clip(CircleShape)
                            .background(if (active) accent else accent.copy(alpha = 0.45f))
                    )
                    if (idx < effectiveTabs.lastIndex) Spacer(modifier = Modifier.width(6.dp))
                }
            }

            // شريط التقدم معزول في مكوّن مستقل حتى لا يُعاد رسم البطاقة كل 1000ms
            val onAutoFlip = remember(effectiveTabs.size) {
                {
                    if (effectiveTabs.isNotEmpty()) selectedTab = (selectedTab + 1) % effectiveTabs.size
                }
            }
            CardFlipProgress(
                accent = accent,
                flipMode = config.cardFlipMode,
                intervalMinutes = config.tabAutoRotateIntervalMinutes,
                isCardEntered = isCardEntered,
                onFlip = onAutoFlip
            )
        }
        }

        // إطار داخلي مزدوج (توهّج داخلي مميز) عند الدخول إلى البطاقة فقط
        if (isCardEntered) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(3.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .border(1.dp, innerFrameColor, RoundedCornerShape(16.dp))
            )
        }

        // حدّ وهج دخول خفيف (1–2dp) عند التركيز/الدخول دون ظلال ثقيلة
        val focusGlowOverlay = when {
            isCardEntered -> glow.copy(alpha = 0.30f)
            cardHasFocus -> glow.copy(alpha = 0.18f)
            else -> Color.Transparent
        }
        if (focusGlowOverlay != Color.Transparent) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(2.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .border(2.dp, focusGlowOverlay, RoundedCornerShape(14.dp))
            )
        }
    }
}

// شريط تقدم التقليب — مكوّن مستقل صغير يحوي المؤقت والأنيميشن فقط
// حتى لا يُعاد رسم البطاقة الرئيسية كل 1000ms
@Composable
private fun CardFlipProgress(
    accent: Color,
    flipMode: Int,
    intervalMinutes: Int,
    isCardEntered: Boolean,
    onFlip: () -> Unit
) {
    var progress by remember { mutableFloatStateOf(1f) }
    LaunchedEffect(flipMode, intervalMinutes, isCardEntered) {
        // «يدوي فقط» (1): إيقاف المؤقت وشريط التقدم تماماً
        if (flipMode == 1) {
            progress = 0f
            return@LaunchedEffect
        }
        // إيقاف مؤقت فقط عند الدخول إلى البطاقة بـ OK (ماعدا «التلقائي فقط» 3)
        if (isCardEntered && flipMode != 3) {
            progress = 0f
            return@LaunchedEffect
        }
        if (intervalMinutes <= 0) {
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
                if (isCardEntered && flipMode != 3) {
                    progress = 0f
                    return@LaunchedEffect
                }
            }
            progress = 0f
            onFlip()
        }
    }
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(2.dp)
            .clip(RoundedCornerShape(50))
            .background(accent.copy(alpha = 0.30f)),
        contentAlignment = Alignment.TopEnd
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth(progress.coerceIn(0f, 1f))
                .height(2.dp)
                .align(Alignment.TopEnd)
                .clip(RoundedCornerShape(50))
                .background(accent)
        )
    }
}