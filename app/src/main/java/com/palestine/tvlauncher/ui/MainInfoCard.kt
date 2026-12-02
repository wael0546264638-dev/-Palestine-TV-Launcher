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
import androidx.compose.ui.input.key.*
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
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


@Composable
private fun SummaryTile(title: String, value: String, accent: Color) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        color = Color.White.copy(alpha = 0.06f),
        border = BorderStroke(1.dp, accent.copy(alpha = 0.4f))
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Text(title, color = accent, fontSize = 13.sp, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(2.dp))
            Text(value, color = Color.White, fontSize = 15.sp)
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
    expanded: Boolean = false
) {
    val context = LocalContext.current
    val density = LocalDensity.current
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
    val cardFocusRequester = remember { FocusRequester() }
    var textFieldFocused by remember { mutableStateOf(false) }
    var isCardEntered by remember { mutableStateOf(false) }
    var progress by remember { mutableFloatStateOf(1f) }
    val tabFocusRequesters = remember { mutableMapOf<Int, FocusRequester>() }

    val focusBorderGold = Color(0xFFFACC15)
    val focusBorderGoldLight = Color(0xFFFFEB3B)

    val scope = rememberCoroutineScope()
    var todaysHadith by remember(config.cityTimeZone) {
        mutableStateOf<HadithItem?>(
            PalestineData.getDailyHadith(config.cityTimeZone).let {
                HadithItem(0, it.text, it.explanation, it.benefits, it.source)
            }
        )
    }

    LaunchedEffect(expanded) {
        if (expanded) {
            runCatching { cardFocusRequester.requestFocus() }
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

    LaunchedEffect(config.cardFlipMode, config.tabAutoRotateIntervalMinutes, cardHasFocus, isCardEntered) {
        val autoEnabled = config.cardFlipMode == 0 || config.cardFlipMode == 2
        if (!autoEnabled) return@LaunchedEffect
        if (config.cardFlipMode == 2 && cardHasFocus) return@LaunchedEffect
        if (isCardEntered) return@LaunchedEffect
        if (config.tabAutoRotateIntervalMinutes <= 0) return@LaunchedEffect
        while (true) {
            progress = 1f
            val total = config.tabAutoRotateIntervalMinutes * 60_000L
            val start = System.currentTimeMillis()
            while (System.currentTimeMillis() - start < total) {
                progress = 1f - ((System.currentTimeMillis() - start).toFloat() / total.toFloat())
                delay(100L)
                if (isCardEntered) return@LaunchedEffect
            }
            progress = 0f
            if (effectiveTabs.isNotEmpty()) {
                selectedTab = (selectedTab + 1) % effectiveTabs.size
            }
        }
    }

    val cardBorderWidth = if (cardHasFocus && !isCardEntered) 3.dp else 1.dp
    val cardBorderColor = when {
        cardHasFocus && !isCardEntered -> focusBorderGold
        cardHasFocus && isCardEntered -> Color(config.focusGlowColor)
        else -> Color.White.copy(alpha = 0.16f)
    }
    val cardShadowElevation = if (cardHasFocus && config.focusGlowEnabled) with(LocalDensity.current) { 12.dp.toPx() } else 0f
    val cardSpotShadowColor = if (cardHasFocus && config.focusGlowEnabled) Color(config.focusGlowColor).copy(alpha = 0.5f) else Color.Transparent

    Surface(
        modifier = modifier
            .onFocusChanged { focusChange ->
                cardHasFocus = focusChange.hasFocus
                if (!focusChange.hasFocus && isCardEntered) {
                    isCardEntered = false
                }
            }
            .focusRequester(cardFocusRequester)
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
                            runCatching { cardFocusRequester.requestFocus() }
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
            }
            .graphicsLayer {
                shadowElevation = cardShadowElevation
                spotShadowColor = cardSpotShadowColor
            },
        shape = RoundedCornerShape(24.dp),
        color = Color.Black.copy(alpha = config.cardBgOpacity),
        border = BorderStroke(
            width = cardBorderWidth,
            color = cardBorderColor
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(16.dp)
                .padding(bottom = 12.dp)
        ) {
            if (expanded) {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    color = Color.White.copy(alpha = 0.08f),
                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.18f))
                ) {
                    Text(
                        text = "▶ ◀ للتبديل  •  ▲ ▼ للتنقل  •  OK للفتح  •  رجوع للخروج",
                        color = Color(0xFFE2E8F0),
                        fontSize = 13.sp,
                        textAlign = TextAlign.Center,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 6.dp)
                    )
                }
                Spacer(modifier = Modifier.height(10.dp))
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    items(effectiveTabs.size) { idx ->
                        val active = selectedTab == idx
                        val tab = effectiveTabs[idx]
                        val interaction = remember { MutableInteractionSource() }
                        val focused by interaction.collectIsFocusedAsState()
                        val focusScale = when {
                            focused && config.focusScaleEnabled -> config.focusScaleFactor
                            focused -> 1.12f
                            else -> 1f
                        }
                        val glow = config.focusGlowEnabled && focused
                        val tabBg = when {
                            focused -> Color.White
                            active -> Color(0xFF0EA5E9)
                            else -> Color.White.copy(alpha = 0.10f)
                        }
                        val tabBorderColor = when {
                            focused && isCardEntered -> focusBorderGold
                            focused -> focusBorderGoldLight
                            active && isCardEntered -> focusBorderGold
                            active -> Color(config.focusBorderColor)
                            else -> Color.Transparent
                        }
                        val tabBorderWidth = when {
                            focused && isCardEntered -> 2f
                            focused -> 2f
                            active && config.focusBorderEnabled -> maxOf(config.focusBorderWidth, 3f)
                            else -> 0f
                        }
                        val tabFr = remember(idx) { FocusRequester() }
                        tabFocusRequesters[idx] = tabFr
                        Surface(
                            modifier = Modifier
                                .clip(CircleShape)
                                .then(
                                    if (expanded || isCardEntered) Modifier
                                        .focusRequester(tabFr)
                                        .focusable()
                                        .onPreviewKeyEvent { event ->
                                            if (event.type != KeyEventType.KeyDown) return@onPreviewKeyEvent false
                                            when (event.key) {
                                                Key.DirectionCenter, Key.Enter -> {
                                                    if (isCardEntered) {
                                                        onExpandTab(effectiveTabs.getOrElse(selectedTab) { null }?.key ?: "")
                                                        true
                                                    } else false
                                                }
                                                Key.Back -> {
                                                    if (isCardEntered) {
                                                        isCardEntered = false
                                                        runCatching { cardFocusRequester.requestFocus() }
                                                        true
                                                    } else false
                                                }
                                                Key.DirectionLeft -> {
                                                    if (isCardEntered && effectiveTabs.isNotEmpty()) {
                                                        selectedTab = (selectedTab + 1) % effectiveTabs.size
                                                        runCatching { tabFocusRequesters[selectedTab]?.requestFocus() }
                                                        true
                                                    } else false
                                                }
                                                Key.DirectionRight -> {
                                                    if (isCardEntered && effectiveTabs.isNotEmpty()) {
                                                        selectedTab = (selectedTab - 1 + effectiveTabs.size) % effectiveTabs.size
                                                        runCatching { tabFocusRequesters[selectedTab]?.requestFocus() }
                                                        true
                                                    } else false
                                                }
                                                else -> false
                                            }
                                        }
                                        .onFocusChanged { if (it.isFocused) selectedTab = idx }
                                        .clickable(interactionSource = interaction, indication = null) { selectedTab = idx }
                                    else Modifier
                                )
                                .graphicsLayer {
                                    scaleX = focusScale
                                    scaleY = focusScale
                                    if (glow) {
                                        shadowElevation = with(density) { 16.dp.toPx() }
                                        spotShadowColor = Color(config.focusGlowColor).copy(alpha = 0.6f)
                                    }
                                },
                            shape = CircleShape,
                            color = tabBg,
                            border = if (tabBorderWidth > 0f) {
                                BorderStroke(tabBorderWidth.dp, tabBorderColor)
                            } else BorderStroke(0.dp, Color.Transparent)
                        ) {
                            Text(
                                text = tab.title,
                                color = Color.White,
                                fontSize = 13.sp,
                                fontWeight = if (active || focused) FontWeight.Bold else FontWeight.Medium,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                val currentTab = effectiveTabs.getOrElse(selectedTab) { null }
                when (currentTab?.key) {
                     "prayer" -> Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                          Text(prayerInfo.remainingText, color = Color(0xFF38BDF8), fontWeight = FontWeight.Bold, fontSize = 15.sp)
                          val rows = listOf(
                              "الفجر" to prayerInfo.fajr,
                              "الشروق" to prayerInfo.sunrise,
                              "الظهر" to prayerInfo.dhuhr,
                              "العصر" to prayerInfo.asr,
                              "المغرب" to prayerInfo.maghrib,
                              "العشاء" to prayerInfo.isha
                          )
                          rows.forEach { (name, time) ->
                               val isNext = prayerInfo.nextPrayerName == name
                               Row(
                                   modifier = Modifier
                                       .fillMaxWidth()
                                       .clip(RoundedCornerShape(12.dp))
                                       .then(
                                           if (isNext) Modifier
                                               .background(
                                                   Brush.horizontalGradient(
                                                       listOf(
                                                           Color(0xFFFBBF24).copy(alpha = 0.45f),
                                                           Color(0xFFF59E0B).copy(alpha = 0.25f),
                                                           Color(0xFFEF4444).copy(alpha = 0.15f)
                                                       )
                                                   )
                                               )
                                               .border(2.5.dp, Color(0xFFFBBF24), RoundedCornerShape(12.dp))
                                             .graphicsLayer {
                                                 shadowElevation = with(density) { 8.dp.toPx() }
                                                spotShadowColor = Color(0xFFFBBF24).copy(alpha = 0.4f)
                                            }
                                           else Modifier
                                       )
                                       .padding(horizontal = 12.dp, vertical = if (isNext) 8.dp else 5.dp),
                                   horizontalArrangement = Arrangement.SpaceBetween,
                                   verticalAlignment = Alignment.CenterVertically
                               ) {
                                   Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                       if (isNext) {
                                           Box(
                                               modifier = Modifier.size(22.dp),
                                               contentAlignment = Alignment.Center
                                           ) {
                                               Icon(
                                                   Icons.Default.NotificationsActive,
                                                   contentDescription = null,
                                                   tint = Color(0xFFFBBF24),
                                                   modifier = Modifier
                                                       .size(18.dp)
                                                         .graphicsLayer {
                                                             shadowElevation = with(density) { 4.dp.toPx() }
                                                            spotShadowColor = Color(0xFFFBBF24).copy(alpha = 0.6f)
                                                        }
                                               )
                                           }
                                       }
                                       Text(
                                           name,
                                           color = if (isNext) Color(0xFFFBBF24) else Color.White,
                                           fontWeight = if (isNext) FontWeight.Bold else FontWeight.Medium,
                                           fontSize = if (isNext) 15.sp else 14.sp
                                       )
                                       if (isNext) {
                                           Text(
                                               "القادمة",
                                               color = Color(0xFF0F172A),
                                               fontSize = 11.sp,
                                               fontWeight = FontWeight.ExtraBold,
                                               modifier = Modifier
                                                   .clip(RoundedCornerShape(8.dp))
                                                   .background(
                                                       Brush.horizontalGradient(
                                                           listOf(Color(0xFFFBBF24), Color(0xFFF59E0B))
                                                       )
                                                   )
                                                   .padding(horizontal = 10.dp, vertical = 2.dp)
                                                     .graphicsLayer {
                                                         shadowElevation = with(density) { 3.dp.toPx() }
                                                        spotShadowColor = Color(0xFFF59E0B).copy(alpha = 0.5f)
                                                    }
                                           )
                                       }
                                   }
                                   Text(
                                       time,
                                       color = if (isNext) Color(0xFFFBBF24) else Color(0xFFE2E8F0),
                                       fontWeight = FontWeight.Bold,
                                       fontSize = if (isNext) 15.sp else 14.sp
                                   )
                               }
                          }
                      }
                      "weather" -> Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                          val detail = weatherDetail
                          if (detail != null) {
                              Text(
                                   PalestineData.toArabicDigits("الطقس في ${config.cityName}: ${detail.currentTemp}"),
                                  color = Color(0xFF38BDF8),
                                  fontWeight = FontWeight.Bold,
                                  fontSize = 16.sp
                              )
                              Text(
                                  PalestineData.toArabicDigits("احتمالية المطر: ${detail.precipitationProbability}%"),
                                  color = Color(0xFF90CAF9),
                                  fontSize = 14.sp
                              )
                              Spacer(modifier = Modifier.height(8.dp))
                              Text("توقعات الطقس على مدار الساعات", color = Color(0xFF38BDF8), fontSize = 14.sp, fontWeight = FontWeight.Bold)
                              LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                  items(detail.hourly.take(12)) { hour ->
                                      Column(modifier = Modifier.width(70.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                                          Text(PalestineData.toArabicDigits(hour.time.substringAfterLast("T").take(5)), color = Color.White, fontSize = 12.sp)
                                           Text(PalestineData.toArabicDigits(hour.temp), color = Color(0xFF38BDF8), fontSize = 13.sp, fontWeight = FontWeight.Bold)
                                          Text("${hour.precipProb}%", color = Color(0xFF64B5F6), fontSize = 11.sp)
                                      }
                                  }
                              }
                              Spacer(modifier = Modifier.height(10.dp))
                              Text("توقعات الأيام القادمة", color = Color(0xFF38BDF8), fontSize = 14.sp, fontWeight = FontWeight.Bold)
                              LazyColumn {
                                  items(detail.daily) { day ->
                                      Row(
                                          modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                                          horizontalArrangement = Arrangement.SpaceBetween,
                                          verticalAlignment = Alignment.CenterVertically
                                      ) {
                                          Text(day.date, color = Color.White, fontSize = 14.sp)
                                          Text(
                                               PalestineData.toArabicDigits("العظمى ${day.max} / الصغرى ${day.min}  •  مطر ${day.precipProb}%"),
                                              color = Color(0xFFFBBF24),
                                              fontSize = 14.sp
                                          )
                                      }
                                  }
                              }
                          } else {
                              Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                  Text("جاري تحميل تفاصيل الطقس من المصدر المباشر...", color = Color(0xFF38BDF8), fontSize = 16.sp)
                              }
                          }
                      }
                      "matches" -> Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                          Text("جدول ترتيب الدوري", color = Color(0xFF38BDF8), fontSize = 16.sp, fontWeight = FontWeight.Bold)
                          LazyColumn {
                              items(espnStandings) { standing ->
                                  Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                      Text(PalestineData.toArabicDigits("${standing.position}. ${standing.team}"), color = Color.White)
                                      Text(PalestineData.toArabicDigits("لعب ${standing.played} • رصيد ${standing.points} نقطة"), color = Color(0xFF34D399))
                                  }
                              }
                          }
                          Spacer(modifier = Modifier.height(12.dp))
                          Text("مباريات الفريق المفضل", color = Color(0xFF38BDF8), fontSize = 16.sp, fontWeight = FontWeight.Bold)
                          if (espnMatches.isNotEmpty()) {
                              LazyColumn {
                                  items(espnMatches) { match ->
                                      Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                          Column {
                                              Text(match.homeTeam, color = Color.White, fontSize = 14.sp)
                                              Text(match.awayTeam, color = Color(0xFF94A3B8), fontSize = 12.sp)
                                          }
                                          Column {
                                              Text("${match.homeScore ?: "-"} - ${match.awayScore ?: "- "}", color = Color(0xFF38BDF8), fontWeight = FontWeight.Bold, fontSize = 15.sp)
                                              Text(match.status, color = Color(0xFF64B5F6), fontSize = 12.sp)
                                          }
                                      }
                                  }
                              }
                          } else {
                              Text("لا توجد مباريات متاحة للفريق في الوقت الحالي", color = Color(0xFF94A3B8), fontSize = 14.sp)
                          }
                      }
                      "date" -> Column(
                          modifier = Modifier.fillMaxSize(),
                          verticalArrangement = Arrangement.Center,
                          horizontalAlignment = Alignment.CenterHorizontally
                      ) {
                          Text("التقويم الهجري", color = Color(0xFF38BDF8), fontSize = 14.sp)
                          Text(hijriDate, color = Color.White, fontSize = 22.sp)
                          Spacer(modifier = Modifier.height(12.dp))
                          Text("التقويم الميلادي", color = Color(0xFF38BDF8), fontSize = 14.sp)
                          Text(gregorianDate, color = Color.White, fontSize = 20.sp)
                      }
                      "verse" -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                          Text("﴿وَلَقَدْ يَسَّرْنَا الْقُرْآنَ لِلذِّكْرِ فَهَلْ مِنْ مُدَّكِرٍ﴾", color = Color.White, fontSize = 18.sp, textAlign = TextAlign.Center)
                      }
                      "hadith" -> Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                          val hadith = todaysHadith
                          if (hadith != null) {
                              Text("حديث اليوم", color = Color(0xFF38BDF8), fontSize = 16.sp, fontWeight = FontWeight.Bold)
                              Text(hadith.text, color = Color.White, fontSize = 17.sp, textAlign = TextAlign.Center)
                              Spacer(modifier = Modifier.height(10.dp))
                              Text("الشرح: ${hadith.explanation.ifBlank { "غير متوفر" }}", color = Color(0xFFCBD5E1), fontSize = 14.sp)
                              Text("الفوائد: ${hadith.benefits.ifBlank { "غير متوفرة" }}", color = Color(0xFFE1BEE7), fontSize = 14.sp)
                              Spacer(modifier = Modifier.height(6.dp))
                              Text("المصدر: ${hadith.source.ifBlank { "مستنبط" }}", color = Color(0xFF94A3B8), fontSize = 13.sp)
                          } else {
                              Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                  Text("جاري تحميل حديث اليوم...", color = Color(0xFF38BDF8), fontSize = 16.sp)
                              }
                          }
                      }
                      "adhkar" -> LazyColumn(verticalArrangement = Arrangement.spacedBy(6.dp)) {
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
                                      modifier = Modifier.fillMaxWidth().padding(12.dp)
                                  )
                              }
                          }
                          items(PalestineData.adhkarList) { item -> Text("• $item", color = Color.White, fontSize = 14.sp) }
                      }
                      "news" -> LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                          items(newsArticles) { article ->
                              Surface(
                                  modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)),
                                  shape = RoundedCornerShape(12.dp),
                                  color = Color.White.copy(alpha = 0.06f)
                              ) {
                                  Column(modifier = Modifier.padding(14.dp)) {
                                      Text("${article.source} - ${article.title}", color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.Bold, maxLines = 2, overflow = TextOverflow.Ellipsis)
                                      if (article.description.isNotBlank()) {
                                          Spacer(modifier = Modifier.height(8.dp))
                                          Text(article.description, color = Color(0xFFCBD5E1), fontSize = 13.sp, maxLines = 3, overflow = TextOverflow.Ellipsis)
                                      }
                                      Spacer(modifier = Modifier.height(8.dp))
                                      Row(horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                          Text("المصدر: ${article.source}", color = Color(0xFF38BDF8), fontSize = 11.sp)
                                          Text(PalestineData.toArabicDigits(article.pubDate.takeIf { it.isNotBlank() } ?: "تاريخ النشر غير محدد"), color = Color(0xFF94A3B8), fontSize = 11.sp)
                                      }
                                  }
                              }
                          }
                          if (newsArticles.isEmpty()) {
                              item { Text("جاري تحميل الأخبار من مصادر الدولة...", color = Color(0xFF94A3B8), fontSize = 14.sp) }
                          }
                      }
                      "prices" -> Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                          if (liveFeed.prices.isEmpty()) {
                              Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                  Text("جاري تحميل أسعار الأسواق من المصادر المباشرة...", color = Color(0xFF38BDF8), fontSize = 15.sp)
                              }
                          } else {
                              liveFeed.prices.forEach { (pair, info) ->
                                  Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                      Text(pair, color = Color.White)
                                      Text("${info.first} ${if (info.second) "▲" else "▼"}", color = if (info.second) Color(0xFF34D399) else Color(0xFFF87171))
                                  }
                              }
                          }
                       }
                       "occasions" -> {
                           val daysToRamadan = PalestineData.getDaysUntilRamadan()
                          Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                              Text("المناسبات الإسلامية:", color = Color(0xFF38BDF8))
                              Text(PalestineData.toArabicDigits("• رمضان المبارك: بعد $daysToRamadan يوم"), color = Color.White)
                              Text(PalestineData.toArabicDigits("• عيد الفطر: بعد ${daysToRamadan + 30} يوم"), color = Color(0xFFCBD5E1))
                          }
                       }
                       "device" -> {
                           var avail = 0L
                          var total = 0L
                          var gb = 0L
                          try {
                              val am = context.getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager
                              val mi = ActivityManager.MemoryInfo()
                              am.getMemoryInfo(mi)
                              avail = mi.availMem / (1024 * 1024)
                              total = mi.totalMem / (1024 * 1024)
                          } catch (e: Exception) {
                          }
                          try {
                              val stat = StatFs(Environment.getDataDirectory().path)
                              gb = (stat.availableBlocksLong * stat.blockSizeLong) / (1024 * 1024 * 1024)
                          } catch (e: Exception) {
                          }
                          Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                              Text("حالة جهاز TV Box:", color = Color(0xFF38BDF8))
                              Text(PalestineData.toArabicDigits("الذاكرة المتاحة: $avail MB / $total MB"), color = Color.White)
                              Text(PalestineData.toArabicDigits("المساحة المتبقية: $gb GB"), color = Color.White)
                          }
                       }
                       "tasks" -> {
                           var taskInput by remember { mutableStateOf("") }
                           var taskEditing by remember { mutableStateOf(false) }
                           val taskFocusRequester = remember { FocusRequester() }
                          Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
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
                                  }) { Text("إضافة") }
                              }
                              LazyColumn {
                                  items(config.tasks) { t ->
                                      Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                          Text("✓ $t", color = Color.White)
                                          TextButton(onClick = { onRemoveTask(t) }) { Text("حذف", color = Color(0xFFF87171)) }
                                      }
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
                          Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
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
                                  }) { Text("حفظ") }
                              }
                              LazyColumn {
                                  items(config.reminders) { r ->
                                      val left = calculateDaysUntilDate(r.month, r.day)
                                      Text(PalestineData.toArabicDigits("🎂 ${r.name} (${r.day}/${r.month}) - متبقي $left يوم"), color = Color.White, fontSize = 14.sp)
                                  }
                              }
                          }
                       }
                       "all" -> LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                           item { Text("نظرة شاملة", color = Color(0xFF38BDF8), fontSize = 16.sp, fontWeight = FontWeight.Bold) }
                           item { SummaryTile("الصلاة القادمة", prayerInfo.remainingText, Color(0xFFFBBF24)) }
                           item {
                               val w = weatherDetail
                               SummaryTile(
                                   "الطقس الآن",
                                   if (w != null) PalestineData.toArabicDigits("${w.currentTemp}  •  رطوبة ${w.humidity}  •  رياح ${w.wind}") else liveFeed.currentTemp.ifBlank { "جاري تحميل الطقس..." },
                                   Color(0xFF38BDF8)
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
            LinearProgressIndicator(
                progress = progress,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(3.dp)
                    .clip(RoundedCornerShape(50))
                    .graphicsLayer { scaleX = -1f },
                color = Color(0xFF0EA5E9),
                trackColor = Color.White.copy(alpha = 0.12f)
            )
        }
    }
}