package com.palestine.tvlauncher.ui
import com.palestine.tvlauncher.network.*

import android.app.ActivityManager
import android.content.Context
import android.content.Intent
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


@Composable
fun PrayerExpandedDialog(
    prayerInfo: PalestineData.PrayerDisplay,
    config: LauncherConfig,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val focusRequester = remember { FocusRequester() }
    LaunchedEffect(Unit) { focusRequester.requestFocus() }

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

    Box(
        modifier = Modifier
            .fillMaxSize()
            .focusRequester(focusRequester)
            .focusable()
            .onPreviewKeyEvent { event ->
                if (event.type == KeyEventType.KeyDown && event.key == Key.Back) {
                    onDismiss()
                    true
                } else false
            },
        contentAlignment = Alignment.TopCenter
    ) {
        Surface(
            modifier = Modifier.padding(top = 18.dp).width(IntrinsicSize.Min),
            shape = RoundedCornerShape(18.dp),
            color = Color(0xFF0F172A).copy(alpha = 0.95f),
            border = BorderStroke(1.5.dp, Color(0xFF38BDF8))
        ) {
            Column(modifier = Modifier.padding(24.dp).width(600.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("مواقيت الصلاة والإقامة والقبلة", color = Color(0xFF38BDF8), fontSize = 22.sp, fontWeight = FontWeight.Bold)
                    Text("رجوع: إغلاق", color = Color(0xFF94A3B8), fontSize = 13.sp)
                }
                Spacer(modifier = Modifier.height(16.dp))

                // Qibla Info
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    color = Color(0xFF1E293B).copy(alpha = 0.8f),
                    border = BorderStroke(1.dp, Color(0xFF38BDF8).copy(alpha = 0.5f))
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Default.Explore, contentDescription = null, tint = Color(0xFF38BDF8), modifier = Modifier.size(24.dp))
                                Column {
                                    Text("الاتجاه نحو الكعبة", color = Color(0xFF38BDF8), fontSize = 14.sp, fontWeight = FontWeight.Bold)
                                    Text("الاتجاه التقريبي: $qiblaDirection", color = Color.White, fontSize = 13.sp)
                                }
                            }
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        Text("ملاحظة: الاتجاه تقريبي، يرجى التحقق من تطبيق بوصلة دقيق", color = Color(0xFF94A3B8), fontSize = 11.sp)
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                // Prayer Times with Iqama
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    prayers.forEach { (name, time) ->
                        val isNext = prayerInfo.nextPrayerName == name
                        val iqama = iqamaOffsets[name] ?: 15
                        val parts = time.replace('٠', '0').replace('١', '1').replace('٢', '2')
                            .replace('٣', '3').replace('٤', '4').replace('٥', '5')
                            .replace('٦', '6').replace('٧', '7').replace('٨', '8').replace('٩', '9')
                            .split(":")
                        val iqamaTime = if (parts.size >= 2) {
                            val h = parts[0].toIntOrNull() ?: 0
                            val m = parts[1].toIntOrNull() ?: 0
                            val total = h * 60 + m + iqama
                            val ih = total / 60
                            val im = total % 60
                            String.format("%02d:%02d", ih, im)
                        } else "--:--"

                        Surface(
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
                                    else Modifier
                                )
                                .padding(horizontal = 16.dp, vertical = if (isNext) 12.dp else 10.dp),
                            shape = RoundedCornerShape(12.dp),
                            color = if (isNext) Color.Transparent else Color.White.copy(alpha = 0.05f)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(horizontalArrangement = Arrangement.spacedBy(16.dp), verticalAlignment = Alignment.CenterVertically) {
                                    if (isNext) {
                                        Box(
                                            modifier = Modifier.size(28.dp),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(
                                                Icons.Default.NotificationsActive,
                                                contentDescription = null,
                                                tint = Color(0xFFFBBF24),
                                                modifier = Modifier.size(22.dp)
                                            )
                                        }
                                    }
                                    Column {
                                        Text(
                                            PalestineData.toArabicDigits(name),
                                            color = if (isNext) Color(0xFFFBBF24) else Color.White,
                                            fontWeight = if (isNext) FontWeight.Bold else FontWeight.Medium,
                                            fontSize = 18.sp
                                        )
                                        if (isNext) {
                                            Text("الصلاة القادمة", color = Color(0xFFFBBF24), fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                        }
                                    }
                                }
                                Column(horizontalAlignment = Alignment.End) {
                                    Text(
                                        PalestineData.toArabicDigits("أذان: $time"),
                                        color = if (isNext) Color(0xFFFBBF24) else Color(0xFFE2E8F0),
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 18.sp
                                    )
                                    Text(
                                        PalestineData.toArabicDigits("إقامة: $iqamaTime (بعد $iqama دقيقة)"),
                                        color = Color(0xFF90CAF9),
                                        fontSize = 13.sp
                                    )
                                }
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))
                Text("المدينة: ${config.cityName}  |  المنطقة الزمنية: ${config.cityTimeZone}", color = Color(0xFF94A3B8), fontSize = 12.sp, textAlign = TextAlign.Center)
            }
        }
    }
}

@Composable
fun WeatherExpandedDialog(
    weatherDetail: WeatherDetail?,
    config: LauncherConfig,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val focusRequester = remember { FocusRequester() }
    LaunchedEffect(Unit) { focusRequester.requestFocus() }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .focusRequester(focusRequester)
            .focusable()
            .onPreviewKeyEvent { event ->
                if (event.type == KeyEventType.KeyDown && event.key == Key.Back) {
                    onDismiss()
                    true
                } else false
            },
        contentAlignment = Alignment.TopCenter
    ) {
        Surface(
            modifier = Modifier.padding(top = 18.dp).width(IntrinsicSize.Min),
            shape = RoundedCornerShape(18.dp),
            color = Color(0xFF0F172A).copy(alpha = 0.95f),
            border = BorderStroke(1.5.dp, Color(0xFF38BDF8))
        ) {
            Column(modifier = Modifier.padding(24.dp).width(700.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("تفاصيل الطقس الكاملة - ${config.cityName}", color = Color(0xFF38BDF8), fontSize = 22.sp, fontWeight = FontWeight.Bold)
                    Text("رجوع: إغلاق", color = Color(0xFF94A3B8), fontSize = 13.sp)
                }
                Spacer(modifier = Modifier.height(16.dp))

                if (weatherDetail != null) {
                    val detail = weatherDetail

                    // Current Weather
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp),
                        color = Color(0xFF1E293B).copy(alpha = 0.8f),
                        border = BorderStroke(1.dp, Color(0xFF38BDF8).copy(alpha = 0.5f))
                    ) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column {
                                    Text("الحالة الحالية", color = Color(0xFF38BDF8), fontSize = 16.sp, fontWeight = FontWeight.Bold)
                                    Text(PalestineData.toArabicDigits("درجة الحرارة: ${detail.currentTemp}"), color = Color.White, fontSize = 24.sp, fontWeight = FontWeight.Bold)
                                }
                                Column(horizontalAlignment = Alignment.End) {
                                    Text(PalestineData.toArabicDigits("العظمى: ${detail.daily.firstOrNull()?.max ?: "--"}"), color = Color(0xFFEF4444), fontSize = 16.sp)
                                    Text(PalestineData.toArabicDigits("الصغرى: ${detail.daily.firstOrNull()?.min ?: "--"}"), color = Color(0xFF34D399), fontSize = 16.sp)
                                }
                            }
                            Spacer(modifier = Modifier.height(12.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(24.dp)) {
                                WeatherInfoItem("الرطوبة", detail.humidity)
                                WeatherInfoItem("الرياح", detail.wind)
                                WeatherInfoItem("احتمالية المطر", "${detail.precipitationProbability}%")
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    // Hourly Forecast
                    Text("توقعات الساعات القادمة (24 ساعة)", color = Color(0xFF38BDF8), fontSize = 16.sp, fontWeight = FontWeight.Bold)
                    Spacer(modifier = Modifier.height(8.dp))
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(detail.hourly.take(24)) { hour ->
                            val time = hour.time.substringAfterLast("T").take(5)
                            Surface(
                                modifier = Modifier.width(80.dp).height(120.dp),
                                shape = RoundedCornerShape(12.dp),
                                color = Color(0xFF1E293B).copy(alpha = 0.8f),
                                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.1f))
                            ) {
                                Column(
                                    modifier = Modifier.fillMaxSize().padding(12.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Text(PalestineData.toArabicDigits(time), color = Color.White, fontSize = 12.sp)
                                    Text(PalestineData.toArabicDigits(hour.temp), color = Color(0xFF38BDF8), fontSize = 20.sp, fontWeight = FontWeight.Bold)
                                    Text("مطر ${hour.precipProb}%", color = Color(0xFF64B5F6), fontSize = 11.sp)
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    // 7-Day Forecast
                    Text("توقعات 7 أيام", color = Color(0xFF38BDF8), fontSize = 16.sp, fontWeight = FontWeight.Bold)
                    Spacer(modifier = Modifier.height(8.dp))
                    LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(detail.daily) { day ->
                            Surface(
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(12.dp),
                                color = Color(0xFF1E293B).copy(alpha = 0.8f),
                                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.1f))
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth().padding(16.dp, 12.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(PalestineData.toArabicDigits(day.date), color = Color.White, fontSize = 16.sp, fontWeight = FontWeight.Medium)
                                    Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                                        Text(PalestineData.toArabicDigits("العظمى ${day.max}"), color = Color(0xFFEF4444), fontSize = 16.sp)
                                        Text(PalestineData.toArabicDigits("الصغرى ${day.min}"), color = Color(0xFF34D399), fontSize = 16.sp)
                                        Text("مطر ${day.precipProb}%", color = Color(0xFF64B5F6), fontSize = 14.sp)
                                    }
                                }
                            }
                        }
                    }
                } else {
                    Box(Modifier.fillMaxWidth().height(300.dp), contentAlignment = Alignment.Center) {
                        Text("جاري تحميل تفاصيل الطقس...", color = Color(0xFF38BDF8), fontSize = 18.sp)
                    }
                }
            }
        }
    }
}

@Composable
fun WeatherInfoItem(label: String, value: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(label, color = Color(0xFF94A3B8), fontSize = 12.sp)
        Text(PalestineData.toArabicDigits(value), color = Color.White, fontSize = 16.sp, fontWeight = FontWeight.Bold)
    }
}

@Composable
fun MatchesExpandedDialog(
    espnMatches: List<EspnMatch>,
    espnStandings: List<EspnStanding>,
    config: LauncherConfig,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val focusRequester = remember { FocusRequester() }
    LaunchedEffect(Unit) { focusRequester.requestFocus() }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .focusRequester(focusRequester)
            .focusable()
            .onPreviewKeyEvent { event ->
                if (event.type == KeyEventType.KeyDown && event.key == Key.Back) {
                    onDismiss()
                    true
                } else false
            },
        contentAlignment = Alignment.TopCenter
    ) {
        Surface(
            modifier = Modifier.padding(top = 18.dp).width(IntrinsicSize.Min),
            shape = RoundedCornerShape(18.dp),
            color = Color(0xFF0F172A).copy(alpha = 0.95f),
            border = BorderStroke(1.5.dp, Color(0xFF38BDF8))
        ) {
            Column(modifier = Modifier.padding(24.dp).width(700.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("مباريات الفريق المفضل وجدول الترتيب", color = Color(0xFF38BDF8), fontSize = 22.sp, fontWeight = FontWeight.Bold)
                    Text("رجوع: إغلاق", color = Color(0xFF94A3B8), fontSize = 13.sp)
                }
                Spacer(modifier = Modifier.height(16.dp))

                if (config.favoriteTeam.isNotBlank()) {
                    Text("الفريق المفضل: ${config.favoriteTeam}", color = Color(0xFF38BDF8), fontSize = 14.sp)
                    Spacer(modifier = Modifier.height(12.dp))
                }

                // Today's Matches
                if (espnMatches.isNotEmpty()) {
                    Text("مباريات اليوم", color = Color(0xFF38BDF8), fontSize = 18.sp, fontWeight = FontWeight.Bold)
                    Spacer(modifier = Modifier.height(8.dp))
                    LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.height(250.dp)) {
                        items(espnMatches) { match ->
                            Surface(
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(12.dp),
                                color = Color(0xFF1E293B).copy(alpha = 0.8f),
                                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.1f))
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth().padding(16.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column {
                                        Text(match.homeTeam, color = Color.White, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                                        Text(match.awayTeam, color = Color(0xFF94A3B8), fontSize = 14.sp)
                                    }
                                    Column(horizontalAlignment = Alignment.End) {
                                        Text("${match.homeScore ?: "-"} - ${match.awayScore ?: "- "}", color = Color(0xFF38BDF8), fontWeight = FontWeight.Bold, fontSize = 18.sp)
                                        Text(match.status, color = Color(0xFF64B5F6), fontSize = 12.sp)
                                        Text(match.league, color = Color(0xFF94A3B8), fontSize = 11.sp)
                                    }
                                }
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(16.dp))
                } else {
                    Text("لا توجد مباريات في الوقت الحالي", color = Color(0xFF94A3B8), fontSize = 16.sp)
                    Spacer(modifier = Modifier.height(16.dp))
                }

                // Standings
                if (espnStandings.isNotEmpty()) {
                    Text("جدول الترتيب", color = Color(0xFF38BDF8), fontSize = 18.sp, fontWeight = FontWeight.Bold)
                    Spacer(modifier = Modifier.height(8.dp))
                    LazyColumn(verticalArrangement = Arrangement.spacedBy(4.dp), modifier = Modifier.height(300.dp)) {
                        items(espnStandings.take(20)) { standing ->
                            Surface(
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(8.dp),
                                color = if (standing.position <= 4) Color(0xFF34D399).copy(alpha = 0.15f)
                                    else if (standing.position >= espnStandings.size - 3) Color(0xFFEF4444).copy(alpha = 0.15f)
                                    else Color(0xFF1E293B).copy(alpha = 0.8f),
                                border = BorderStroke(1.dp, when {
                                    standing.position <= 4 -> Color(0xFF34D399).copy(alpha = 0.5f)
                                    standing.position >= espnStandings.size - 3 -> Color(0xFFEF4444).copy(alpha = 0.5f)
                                    else -> Color.White.copy(alpha = 0.1f)
                                })
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth().padding(12.dp, 8.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(PalestineData.toArabicDigits("${standing.position}."), color = when {
                                        standing.position <= 4 -> Color(0xFF34D399)
                                        standing.position >= espnStandings.size - 3 -> Color(0xFFEF4444)
                                        else -> Color.White
                                    }, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                                    Text(standing.team, color = Color.White, fontSize = 14.sp, modifier = Modifier.weight(1f))
                                    Text(PalestineData.toArabicDigits("لعب ${standing.played}  ف ${standing.won}  ت ${standing.drawn}  خ ${standing.lost}"), color = Color(0xFF94A3B8), fontSize = 12.sp)
                                    Text(PalestineData.toArabicDigits("${standing.points} نقطة"), color = Color(0xFFFBBF24), fontWeight = FontWeight.Bold, fontSize = 14.sp)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun NewsExpandedDialog(
    newsArticles: List<NewsArticle>,
    config: LauncherConfig,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val focusRequester = remember { FocusRequester() }
    LaunchedEffect(Unit) { focusRequester.requestFocus() }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .focusRequester(focusRequester)
            .focusable()
            .onPreviewKeyEvent { event ->
                if (event.type == KeyEventType.KeyDown && event.key == Key.Back) {
                    onDismiss()
                    true
                } else false
            },
        contentAlignment = Alignment.TopCenter
    ) {
        Surface(
            modifier = Modifier.padding(top = 18.dp).width(IntrinsicSize.Min),
            shape = RoundedCornerShape(18.dp),
            color = Color(0xFF0F172A).copy(alpha = 0.95f),
            border = BorderStroke(1.5.dp, Color(0xFF38BDF8))
        ) {
            Column(modifier = Modifier.padding(24.dp).width(800.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("أحدث الأخبار - ${when (config.countryCode) { "PS" -> "فلسطين"; "JO" -> "الأردن"; "SA" -> "السعودية"; "EG" -> "مصر"; else -> config.countryCode }}", color = Color(0xFF38BDF8), fontSize = 22.sp, fontWeight = FontWeight.Bold)
                    Text("رجوع: إغلاق", color = Color(0xFF94A3B8), fontSize = 13.sp)
                }
                Spacer(modifier = Modifier.height(16.dp))

                if (newsArticles.isNotEmpty()) {
                    LazyColumn(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        items(newsArticles.take(20)) { article ->
                            Surface(
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(12.dp),
                                color = Color(0xFF1E293B).copy(alpha = 0.8f),
                                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.1f))
                            ) {
                                Column(modifier = Modifier.padding(16.dp)) {
                                    Text("${article.source} - ${article.title}", color = Color.White, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                                    Spacer(modifier = Modifier.height(8.dp))
                                    if (article.description.isNotBlank()) {
                                        Text(article.description, color = Color(0xFFCBD5E1), fontSize = 14.sp)
                                        Spacer(modifier = Modifier.height(8.dp))
                                    }
                                    Row(horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                        Text("المصدر: ${article.source}", color = Color(0xFF38BDF8), fontSize = 12.sp)
                                        Text(PalestineData.toArabicDigits(article.pubDate.takeIf { it.isNotBlank() } ?: "تاريخ النشر غير محدد"), color = Color(0xFF94A3B8), fontSize = 12.sp)
                                    }
                                }
                            }
                        }
                    }
                } else {
                    Box(Modifier.fillMaxWidth().height(200.dp), contentAlignment = Alignment.Center) {
                        Text("جاري تحميل الأخبار...", color = Color(0xFF38BDF8), fontSize = 18.sp)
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
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val focusRequester = remember { FocusRequester() }
    LaunchedEffect(Unit) { focusRequester.requestFocus() }

    val selected: (String) -> Boolean = { key ->
        config.forexPairs.isEmpty() || config.forexPairs.contains(key)
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .focusRequester(focusRequester)
            .focusable()
            .onPreviewKeyEvent { event ->
                if (event.type == KeyEventType.KeyDown && event.key == Key.Back) {
                    onDismiss()
                    true
                } else false
            },
        contentAlignment = Alignment.TopCenter
    ) {
        Surface(
            modifier = Modifier.padding(top = 18.dp).width(IntrinsicSize.Min),
            shape = RoundedCornerShape(18.dp),
            color = Color(0xFF0F172A).copy(alpha = 0.95f),
            border = BorderStroke(1.5.dp, Color(0xFF38BDF8))
        ) {
            Column(modifier = Modifier.padding(24.dp).width(700.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("لوحة الأسواق - العملات والمعادن والعملات الرقمية", color = Color(0xFF38BDF8), fontSize = 22.sp, fontWeight = FontWeight.Bold)
                    Text("رجوع: إغلاق", color = Color(0xFF94A3B8), fontSize = 13.sp)
                }
                Spacer(modifier = Modifier.height(16.dp))

                // Forex
                val currencyPairs = listOf(
                    "USD/ILS", "EUR/USD", "GBP/USD", "USD/JPY", "USD/CHF", "AUD/USD", "USD/CAD", "NZD/USD",
                    "USD/SAR", "USD/AED", "USD/JOD", "USD/QAR", "USD/BHD", "USD/OMR"
                ).filter { selected(it) && forexRates.containsKey(it) }
                Text("أزواج العملات", color = Color(0xFF38BDF8), fontSize = 16.sp, fontWeight = FontWeight.Bold)
                Spacer(modifier = Modifier.height(8.dp))
                LazyColumn(verticalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.height(200.dp)) {
                    items(currencyPairs) { pair ->
                        forexRates[pair]?.let { (rate, isUp) ->
                            val arrow = if (isUp) "▲" else "▼"
                            val arrowColor = if (isUp) Color(0xFF34D399) else Color(0xFFEF4444)
                            Surface(
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(8.dp),
                                color = Color(0xFF1E293B).copy(alpha = 0.8f),
                                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.1f))
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth().padding(16.dp, 10.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(tickerArabicName(pair), color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.Medium)
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                                        Text(PalestineData.toArabicDigits(String.format(Locale.US, "%.4f", rate)), color = Color(0xFF38BDF8), fontSize = 16.sp, fontWeight = FontWeight.Bold)
                                        Text(arrow, color = arrowColor, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                                    }
                                }
                            }
                        }
                    }
                }
                Spacer(modifier = Modifier.height(16.dp))

                // Metals & Energy
                val metals = listOf("GOLD", "SILVER", "BRENT").filter { selected(it) && forexRates.containsKey(it) }
                Text("المعادن والطاقة", color = Color(0xFF38BDF8), fontSize = 16.sp, fontWeight = FontWeight.Bold)
                Spacer(modifier = Modifier.height(8.dp))
                LazyColumn(verticalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.height(150.dp)) {
                    items(metals) { symbol ->
                        forexRates[symbol]?.let { (rate, isUp) ->
                            val arrow = if (isUp) "▲" else "▼"
                            val arrowColor = if (isUp) Color(0xFF34D399) else Color(0xFFEF4444)
                            Surface(
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(8.dp),
                                color = Color(0xFF1E293B).copy(alpha = 0.8f),
                                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.1f))
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth().padding(16.dp, 10.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(tickerArabicName(symbol), color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.Medium)
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                                        Text(PalestineData.toArabicDigits(String.format(Locale.US, "%.2f", rate)), color = Color(0xFFFBBF24), fontSize = 16.sp, fontWeight = FontWeight.Bold)
                                        Text(arrow, color = arrowColor, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                                    }
                                }
                            }
                        }
                    }
                }
                Spacer(modifier = Modifier.height(16.dp))

                // Indices
                val indices = listOf("SPX", "NASDAQ", "DJI").filter { selected(it) && forexRates.containsKey(it) }
                Text("المؤشرات", color = Color(0xFF38BDF8), fontSize = 16.sp, fontWeight = FontWeight.Bold)
                Spacer(modifier = Modifier.height(8.dp))
                LazyColumn(verticalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.height(150.dp)) {
                    items(indices) { symbol ->
                        forexRates[symbol]?.let { (rate, isUp) ->
                            val arrow = if (isUp) "▲" else "▼"
                            val arrowColor = if (isUp) Color(0xFF34D399) else Color(0xFFEF4444)
                            Surface(
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(8.dp),
                                color = Color(0xFF1E293B).copy(alpha = 0.8f),
                                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.1f))
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth().padding(16.dp, 10.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(tickerArabicName(symbol), color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.Medium)
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                                        Text(PalestineData.toArabicDigits(String.format(Locale.US, "%.2f", rate)), color = Color(0xFFA78BFA), fontSize = 16.sp, fontWeight = FontWeight.Bold)
                                        Text(arrow, color = arrowColor, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                                    }
                                }
                            }
                        }
                    }
                }
                Spacer(modifier = Modifier.height(16.dp))

                // Crypto
                val cryptos = cryptoPrices.filter { selected(it.first) }
                Text("العملات الرقمية", color = Color(0xFF38BDF8), fontSize = 16.sp, fontWeight = FontWeight.Bold)
                Spacer(modifier = Modifier.height(8.dp))
                LazyColumn(verticalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.height(200.dp)) {
                    items(cryptos) { (symbol, price, change) ->
                        val changePercent = change.toDoubleOrNull() ?: 0.0
                        val isUp = changePercent >= 0
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(8.dp),
                            color = Color(0xFF1E293B).copy(alpha = 0.8f),
                            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.1f))
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(16.dp, 10.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
                                    Text(tickerArabicName(symbol), color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                                    Text("$price \$", color = Color(0xFF38BDF8), fontSize = 14.sp)
                                }
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                                    Text(PalestineData.toArabicDigits("${if (isUp) "+" else ""}$change%"), color = if (isUp) Color(0xFF34D399) else Color(0xFFEF4444), fontWeight = FontWeight.Bold, fontSize = 14.sp)
                                    Text(if (isUp) "▲" else "▼", color = if (isUp) Color(0xFF34D399) else Color(0xFFEF4444), fontWeight = FontWeight.Bold, fontSize = 16.sp)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun QuranRadiosExpandedDialog(
    quranRadios: List<QuranRadio>,
    config: LauncherConfig,
    prefs: LauncherPreferences,
    scope: CoroutineScope,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val focusRequester = remember { FocusRequester() }
    LaunchedEffect(Unit) { focusRequester.requestFocus() }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .focusRequester(focusRequester)
            .focusable()
            .onPreviewKeyEvent { event ->
                if (event.type == KeyEventType.KeyDown && event.key == Key.Back) {
                    onDismiss()
                    true
                } else false
            },
        contentAlignment = Alignment.TopCenter
    ) {
        Surface(
            modifier = Modifier.padding(top = 18.dp).width(IntrinsicSize.Min),
            shape = RoundedCornerShape(18.dp),
            color = Color(0xFF0F172A).copy(alpha = 0.95f),
            border = BorderStroke(1.5.dp, Color(0xFF38BDF8))
        ) {
            Column(modifier = Modifier.padding(24.dp).width(600.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("إذاعات القرآن الكريم المباشرة", color = Color(0xFF38BDF8), fontSize = 22.sp, fontWeight = FontWeight.Bold)
                    Text("رجوع: إغلاق", color = Color(0xFF94A3B8), fontSize = 13.sp)
                }
                Spacer(modifier = Modifier.height(16.dp))

                if (quranRadios.isNotEmpty()) {
                    LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(quranRadios) { radio ->
                            val isSelected = config.quranStreamUrl == radio.url
                            Surface(
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(12.dp),
                                color = if (isSelected) Color(0xFF38BDF8).copy(alpha = 0.2f) else Color(0xFF1E293B).copy(alpha = 0.8f),
                                border = BorderStroke(1.dp, if (isSelected) Color(0xFF38BDF8) else Color.White.copy(alpha = 0.1f))
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth().padding(16.dp, 12.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
                                        Icon(Icons.Default.GraphicEq, contentDescription = null, tint = if (isSelected) Color(0xFF38BDF8) else Color(0xFF94A3B8), modifier = Modifier.size(24.dp))
                                        Text(radio.name, color = if (isSelected) Color(0xFF38BDF8) else Color.White, fontSize = 16.sp, fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium)
                                    }
                                    if (isSelected) {
                                        Text("✓ نشط", color = Color(0xFF34D399), fontSize = 13.sp, fontWeight = FontWeight.Bold)
                                    }
                                }
                            }
                        }
                    }
                } else {
                    Box(Modifier.fillMaxWidth().height(100.dp), contentAlignment = Alignment.Center) {
                        Text("لا توجد إذاعات متاحة", color = Color(0xFF94A3B8), fontSize = 16.sp)
                    }
                }
            }
        }
    }
}

@Composable
private fun ExpandedScaffold(
    title: String,
    onDismiss: () -> Unit,
    content: @Composable ColumnScope.() -> Unit
) {
    val focusRequester = remember { FocusRequester() }
    LaunchedEffect(Unit) { runCatching { focusRequester.requestFocus() } }
    Box(
        modifier = Modifier
            .fillMaxSize()
            .focusRequester(focusRequester)
            .focusable()
            .onPreviewKeyEvent { event ->
                if (event.type == KeyEventType.KeyDown && event.key == Key.Back) {
                    onDismiss()
                    true
                } else false
            },
        contentAlignment = Alignment.TopCenter
    ) {
        Surface(
            modifier = Modifier.padding(top = 18.dp).width(IntrinsicSize.Min),
            shape = RoundedCornerShape(18.dp),
            color = Color(0xFF0F172A).copy(alpha = 0.95f),
            border = BorderStroke(1.5.dp, Color(0xFF38BDF8))
        ) {
            Column(modifier = Modifier.padding(24.dp).width(700.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(title, color = Color(0xFF38BDF8), fontSize = 22.sp, fontWeight = FontWeight.Bold)
                    Text("رجوع: إغلاق", color = Color(0xFF94A3B8), fontSize = 13.sp)
                }
                Spacer(modifier = Modifier.height(16.dp))
                content()
            }
        }
    }
}

@Composable
private fun ExpandedSummaryTile(title: String, value: String, accent: Color) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        color = Color.White.copy(alpha = 0.06f),
        border = BorderStroke(1.dp, accent.copy(alpha = 0.4f))
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Text(title, color = accent, fontSize = 13.sp, fontWeight = FontWeight.Bold)
            Spacer(modifier = Modifier.height(2.dp))
            Text(value, color = Color.White, fontSize = 16.sp)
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
    onDismiss: () -> Unit
) {
    ExpandedScaffold("نظرة شاملة", onDismiss) {
        LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            item { ExpandedSummaryTile("الصلاة القادمة", prayerInfo.remainingText, Color(0xFFFBBF24)) }
            item {
                val w = weatherDetail
                ExpandedSummaryTile(
                    "الطقس الآن",
                    if (w != null) PalestineData.toArabicDigits("${config.cityName}: ${w.currentTemp}  •  رطوبة ${w.humidity}") else liveFeed.currentTemp.ifBlank { "جاري تحميل الطقس..." },
                    Color(0xFF38BDF8)
                )
            }
            espnMatches.firstOrNull()?.let { m ->
                item { ExpandedSummaryTile("أهم مباراة", "${m.homeTeam} × ${m.awayTeam}  (${m.homeScore ?: "-"} - ${m.awayScore ?: "-"})", Color(0xFF34D399)) }
            }
            newsArticles.firstOrNull()?.let { a ->
                item { ExpandedSummaryTile("أهم خبر", a.title, Color(0xFFA78BFA)) }
            }
            item { ExpandedSummaryTile("التاريخ", "$hijriDate  |  $gregorianDate", Color(0xFFE2E8F0)) }
        }
    }
}

@Composable
fun OccasionsExpandedDialog(config: LauncherConfig, onDismiss: () -> Unit) {
    val daysToRamadan = PalestineData.getDaysUntilRamadan()
    ExpandedScaffold("المناسبات الإسلامية", onDismiss) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            ExpandedSummaryTile("رمضان المبارك", PalestineData.toArabicDigits("بعد $daysToRamadan يوماً"), Color(0xFFFBBF24))
            ExpandedSummaryTile("عيد الفطر", PalestineData.toArabicDigits("بعد ${daysToRamadan + 30} يوماً"), Color(0xFF34D399))
            ExpandedSummaryTile("عيد الأضحى", PalestineData.toArabicDigits("بعد ${daysToRamadan + 60} يوماً"), Color(0xFF7DD3FC))
            ExpandedSummaryTile("المدينة", config.cityName, Color(0xFF94A3B8))
        }
    }
}

@Composable
fun DeviceExpandedDialog(config: LauncherConfig, onDismiss: () -> Unit) {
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
    ExpandedScaffold("حالة جهاز TV Box", onDismiss) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            ExpandedSummaryTile("الذاكرة المتاحة", PalestineData.toArabicDigits("$avail MB من $total MB"), Color(0xFF38BDF8))
            ExpandedSummaryTile("المساحة الحرة", PalestineData.toArabicDigits("$freeGb GB"), Color(0xFF34D399))
            ExpandedSummaryTile("المدينة", config.cityName, Color(0xFF94A3B8))
        }
    }
}

@Composable
fun DateExpandedDialog(hijriDate: String, gregorianDate: String, config: LauncherConfig, onDismiss: () -> Unit) {
    ExpandedScaffold("التقويم", onDismiss) {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            ExpandedSummaryTile("التقويم الهجري", hijriDate, Color(0xFF38BDF8))
            ExpandedSummaryTile("التقويم الميلادي", gregorianDate, Color(0xFF34D399))
            ExpandedSummaryTile("المدينة", config.cityName, Color(0xFF94A3B8))
        }
    }
}

@Composable
fun VerseExpandedDialog(onDismiss: () -> Unit) {
    ExpandedScaffold("آية اليوم", onDismiss) {
        Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
            Text(
                "﴿وَلَقَدْ يَسَّرْنَا الْقُرْآنَ لِلذِّكْرِ فَهَلْ مِنْ مُدَّكِرٍ﴾",
                color = Color.White,
                fontSize = 26.sp,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth()
            )
            Text("سورة القمر - الآية 17", color = Color(0xFF94A3B8), fontSize = 14.sp, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth())
        }
    }
}

@Composable
fun HadithExpandedDialog(config: LauncherConfig, onDismiss: () -> Unit) {
    val context = LocalContext.current
    var hadith by remember(config.cityTimeZone) { mutableStateOf<HadithItem?>(null) }
    LaunchedEffect(config.cityTimeZone) {
        hadith = withContext(Dispatchers.IO) { HadithRepository.daily(context, config.cityTimeZone) }
    }
    ExpandedScaffold("الحديث الشريف", onDismiss) {
        val h = hadith
        if (h != null) {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(h.text, color = Color.White, fontSize = 20.sp, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth())
                Text("المصدر: ${h.source}", color = Color(0xFF38BDF8), fontSize = 14.sp)
                if (h.explanation.isNotBlank()) {
                    Text("الشرح: ${h.explanation}", color = Color(0xFFCBD5E1), fontSize = 15.sp)
                }
                if (h.benefits.isNotBlank()) {
                    Text("الفوائد: ${h.benefits}", color = Color(0xFFE1BEE7), fontSize = 15.sp)
                }
            }
        } else {
            Text("جاري تحميل الحديث الشريف...", color = Color(0xFF94A3B8), fontSize = 16.sp)
        }
    }
}

@Composable
fun HadithDialog(config: LauncherConfig, onDismiss: () -> Unit) {
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
        Dialog(
            onDismissRequest = onDismiss,
            properties = DialogProperties(usePlatformDefaultWidth = false, dismissOnBackPress = true)
        ) {
            BackHandler(onBack = onDismiss)
            HadithExpandedDialog(config = config, onDismiss = onDismiss)
        }
    }
}

@Composable
fun TasksExpandedDialog(
    config: LauncherConfig,
    onAddTask: (String) -> Unit,
    onRemoveTask: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val focusRequester = remember { FocusRequester() }
    LaunchedEffect(Unit) { runCatching { focusRequester.requestFocus() } }
    var input by remember { mutableStateOf("") }
    var editing by remember { mutableStateOf(false) }
    val fieldFocus = remember { FocusRequester() }
    Box(
        modifier = Modifier
            .fillMaxSize()
            .focusRequester(focusRequester)
            .focusable()
            .onPreviewKeyEvent { event ->
                if (event.type == KeyEventType.KeyDown && event.key == Key.Back) {
                    if (editing) {
                        editing = false
                        runCatching { focusRequester.requestFocus() }
                    } else {
                        onDismiss()
                    }
                    true
                } else false
            },
        contentAlignment = Alignment.TopCenter
    ) {
        Surface(
            modifier = Modifier.padding(top = 18.dp).width(IntrinsicSize.Min),
            shape = RoundedCornerShape(18.dp),
            color = Color(0xFF0F172A).copy(alpha = 0.95f),
            border = BorderStroke(1.5.dp, Color(0xFF38BDF8))
        ) {
            Column(modifier = Modifier.padding(24.dp).width(700.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("المهام", color = Color(0xFF38BDF8), fontSize = 22.sp, fontWeight = FontWeight.Bold)
                    Text("رجوع: إغلاق", color = Color(0xFF94A3B8), fontSize = 13.sp)
                }
                Spacer(modifier = Modifier.height(16.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = input,
                        onValueChange = { input = it },
                        placeholder = { Text("أضف مهمة...", color = Color.Gray) },
                        modifier = Modifier.weight(1f).focusRequester(fieldFocus).onFocusChanged { editing = it.isFocused },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done, keyboardType = KeyboardType.Text),
                        visualTransformation = VisualTransformation { TransformedText(it, OffsetMapping.Identity) }
                    )
                    Button(onClick = {
                        if (input.isNotBlank()) {
                            onAddTask(input.trim())
                            input = ""
                        }
                    }) { Text("إضافة") }
                }
                Spacer(modifier = Modifier.height(12.dp))
                LazyColumn(verticalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.height(320.dp)) {
                    items(config.tasks) { t ->
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("✓ $t", color = Color.White, fontSize = 15.sp)
                            TextButton(onClick = { onRemoveTask(t) }) { Text("حذف", color = Color(0xFFF87171)) }
                        }
                    }
                    if (config.tasks.isEmpty()) {
                        item { Text("لا توجد مهام بعد", color = Color(0xFF94A3B8), fontSize = 14.sp) }
                    }
                }
            }
        }
    }
}

@Composable
fun RemindersExpandedDialog(
    config: LauncherConfig,
    onAddReminder: (FamilyReminder) -> Unit,
    onDismiss: () -> Unit
) {
    val focusRequester = remember { FocusRequester() }
    LaunchedEffect(Unit) { runCatching { focusRequester.requestFocus() } }
    var nameIn by remember { mutableStateOf("") }
    var dayIn by remember { mutableStateOf("") }
    var monthIn by remember { mutableStateOf("") }
    var editing by remember { mutableStateOf(false) }
    val nameFocus = remember { FocusRequester() }
    Box(
        modifier = Modifier
            .fillMaxSize()
            .focusRequester(focusRequester)
            .focusable()
            .onPreviewKeyEvent { event ->
                if (event.type == KeyEventType.KeyDown && event.key == Key.Back) {
                    if (editing) {
                        editing = false
                        runCatching { focusRequester.requestFocus() }
                    } else {
                        onDismiss()
                    }
                    true
                } else false
            },
        contentAlignment = Alignment.TopCenter
    ) {
        Surface(
            modifier = Modifier.padding(top = 18.dp).width(IntrinsicSize.Min),
            shape = RoundedCornerShape(18.dp),
            color = Color(0xFF0F172A).copy(alpha = 0.95f),
            border = BorderStroke(1.5.dp, Color(0xFF38BDF8))
        ) {
            Column(modifier = Modifier.padding(24.dp).width(700.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("التذكيرات", color = Color(0xFF38BDF8), fontSize = 22.sp, fontWeight = FontWeight.Bold)
                    Text("رجوع: إغلاق", color = Color(0xFF94A3B8), fontSize = 13.sp)
                }
                Spacer(modifier = Modifier.height(16.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    OutlinedTextField(value = nameIn, onValueChange = { nameIn = it }, placeholder = { Text("الاسم", color = Color.Gray) }, modifier = Modifier.weight(1.4f).focusRequester(nameFocus).onFocusChanged { editing = it.isFocused }, singleLine = true)
                    OutlinedTextField(value = dayIn, onValueChange = { dayIn = it }, placeholder = { Text("يوم", color = Color.Gray) }, modifier = Modifier.weight(0.6f).onFocusChanged { editing = it.isFocused }, singleLine = true, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number))
                    OutlinedTextField(value = monthIn, onValueChange = { monthIn = it }, placeholder = { Text("شهر", color = Color.Gray) }, modifier = Modifier.weight(0.6f).onFocusChanged { editing = it.isFocused }, singleLine = true, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number))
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
                Spacer(modifier = Modifier.height(12.dp))
                LazyColumn(verticalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.height(320.dp)) {
                    items(config.reminders) { r ->
                        val left = calculateDaysUntilDate(r.month, r.day)
                        Text(PalestineData.toArabicDigits("🎂 ${r.name} (${r.day}/${r.month}) - متبقي $left يوم"), color = Color.White, fontSize = 15.sp)
                    }
                    if (config.reminders.isEmpty()) {
                        item { Text("لا توجد تذكيرات بعد", color = Color(0xFF94A3B8), fontSize = 14.sp) }
                    }
                }
            }
        }
    }
}