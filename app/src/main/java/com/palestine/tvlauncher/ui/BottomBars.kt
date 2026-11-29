package com.palestine.tvlauncher.ui

import kotlinx.coroutines.delay
import kotlin.Result.runCatching
import androidx.compose.foundation.layout.*
import androidx.compose.animation.core.*
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.unit.Constraints
import com.palestine.tvlauncher.data.LauncherConfig
import com.palestine.tvlauncher.data.PalestineData
import com.palestine.tvlauncher.data.CustomEvent
import com.palestine.tvlauncher.data.Birthday
import com.palestine.tvlauncher.network.LiveFeedState
import android.icu.util.IslamicCalendar
import java.util.Calendar

@Composable
fun BottomTickerBar(
    config: LauncherConfig,
    prayerInfo: PalestineData.PrayerDisplay,
    liveFeed: LiveFeedState
) {
    val nowMillis = remember { mutableStateOf(System.currentTimeMillis()) }
    startMinuteTicker(nowMillis)

    val prayer = remember(prayerInfo, nowMillis.value) {
        computeNextPrayerRemaining(prayerInfo, nowMillis.value)
    }
    val prayerText = prayer?.let { (name, minutes) ->
        val h = minutes / 60
        val m = minutes % 60
        PalestineData.toArabicDigits("$name • ${h}س و ${m}د")
    } ?: ""

    val nearestIslamic = remember(config.customEvents) {
        getUpcomingIslamicEvents(config.customEvents).firstOrNull()
    }
    val islamicText = nearestIslamic?.let {
        "   •   مناسبة ${it.event.name} بعد ${it.event.daysUntil} يوم"
    } ?: ""

    val nearestFamily = remember(config.reminders) {
        config.reminders.minByOrNull { calculateDaysUntilDate(it.month, it.day) }
    }
    val familyText = nearestFamily?.let {
        val d = calculateDaysUntilDate(it.month, it.day)
        "   •   مناسبة ${it.name} بعد $d يوم"
    } ?: ""

    val nearestBirthday = remember(config.birthdays) {
        getNextBirthday(config.birthdays)
    }
    val birthdayText = nearestBirthday?.let { (b, d) ->
        "   •   عيد ميلاد ${b.name} بعد $d يوم"
    } ?: ""

    val tickerLine = remember(config.activeTickerPairs, liveFeed.prices) {
        buildString {
            config.activeTickerPairs.forEach { pair ->
                val info = liveFeed.prices[pair]
                if (info != null) {
                    val arrow = if (info.second) "▲" else "▼"
                    append("   |   $pair: ${info.first} $arrow")
                }
            }
        }
    }.ifBlank { " " }

    val barHeight = config.tickerBarHeight.dp
    val barFontSize = config.tickerBarFontSize.sp
    val barOpacity = config.tickerBarOpacity

    Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = androidx.compose.foundation.shape.CircleShape,
            color = Color.Black.copy(alpha = barOpacity)
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 20.dp, vertical = 5.dp),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = prayerText,
                    color = Color(0xFF38BDF8),
                    fontSize = barFontSize,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = PalestineData.toArabicDigits(islamicText + familyText + birthdayText),
                    color = Color.White,
                    fontSize = barFontSize
                )
                Text(liveFeed.matches.firstOrNull()?.name ?: "", color = Color(0xFFFBBF24), fontSize = barFontSize)
            }
        }
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = androidx.compose.foundation.shape.CircleShape,
            color = Color.Black.copy(alpha = barOpacity)
        ) {
            Row(modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 5.dp)) {
                val tickerText = "$tickerLine      $tickerLine"
                val textMeasurer = rememberTextMeasurer()
                val segmentWidth = remember(textMeasurer, tickerLine) {
                    textMeasurer.measure(
                        text = AnnotatedString(tickerLine + "      "),
                        style = TextStyle(
                            fontSize = barFontSize,
                            fontWeight = FontWeight.Bold
                        ),
                        constraints = Constraints.fixedWidth(Int.MAX_VALUE)
                    ).size.width
                }
                val infiniteTransition = rememberInfiniteTransition()
                val scrollX by infiniteTransition.animateFloat(
                    initialValue = -segmentWidth.toFloat(),
                    targetValue = 0f,
                    animationSpec = infiniteRepeatable(
                        animation = tween(durationMillis = (8000).coerceAtLeast(2000), easing = LinearEasing),
                        repeatMode = RepeatMode.Restart
                    )
                )
                Text(
                    text = tickerText,
                    color = Color(0xFF34D399),
                    fontSize = barFontSize,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Clip,
                    modifier = Modifier.graphicsLayer { translationX = scrollX }
                )
            }
        }
    }
}

fun calculateDaysUntilDate(month: Int, day: Int): Int {
    return runCatching {
        val today = Calendar.getInstance()
        val target = Calendar.getInstance().apply {
            set(Calendar.MONTH, (month - 1).coerceIn(0, 11))
            set(Calendar.DAY_OF_MONTH, day.coerceIn(1, 31))
            if (before(today)) add(Calendar.YEAR, 1)
        }
        val diff = target.timeInMillis - today.timeInMillis
        (diff / (1000 * 60 * 60 * 24)).toInt().coerceAtLeast(0)
    }.getOrElse { 0 }
}

@Composable
private fun startMinuteTicker(nowMillis: MutableState<Long>) {
    var isActive by remember { mutableStateOf(true) }
    LaunchedEffect(Unit) {
        while (isActive) {
            val now = System.currentTimeMillis()
            val delayMillis = (60_000 - (now % 60_000)).coerceAtLeast(1_000)
            delay(delayMillis)
            if (isActive) nowMillis.value = System.currentTimeMillis()
        }
    }
}

fun computeNextPrayerRemaining(prayerInfo: PalestineData.PrayerDisplay, nowMillis: Long): Pair<String, Int>? {
    return runCatching {
        val cal = Calendar.getInstance()
        cal.timeInMillis = nowMillis
        val nowMins = cal.get(Calendar.HOUR_OF_DAY) * 60 + cal.get(Calendar.MINUTE)

        val times = listOf(
            prayerInfo.fajr to "الفجر",
            prayerInfo.dhuhr to "الظهر",
            prayerInfo.asr to "العصر",
            prayerInfo.maghrib to "المغرب",
            prayerInfo.isha to "العشاء"
        )
        val minutes = times.mapNotNull { (time, name) ->
            prayerMinutes(time)?.let { it to name }
        }
        if (minutes.isEmpty()) return@runCatching null

        val next = minutes.firstOrNull { it.first > nowMins } ?: minutes.first()
        val diff = if (next.first > nowMins) next.first - nowMins else (next.first + 1440) - nowMins
        next.second to diff
    }.getOrNull()
}

private fun prayerMinutes(time: String): Int? {
    val parts = time.split(":").map { it.trim() }
    if (parts.size != 2) return null
    val h = arabicDigitsToInt(parts[0])
    val m = arabicDigitsToInt(parts[1])
    return if (h in 0..23 && m in 0..59) h * 60 + m else null
}

private fun arabicDigitsToInt(s: String): Int {
    var value = 0
    var found = false
    for (ch in s) {
        val d = when {
            ch in '0'..'9' -> ch.code - '0'.code
            ch in '٠'..'٩' -> ch.code - '٠'.code
            ch in 'ا'..'ي' -> -1
            else -> -1
        }
        if (d >= 0) {
            found = true
            value = value * 10 + d
        }
    }
    return if (found) value else -1
}

data class IslamicEvent(
    val name: String,
    val hijriMonth: Int,
    val hijriDay: Int,
    val daysUntil: Int
)

data class NextEventInfo(
    val event: IslamicEvent,
    val isCustom: Boolean
)

private data class HijriOccasion(val month: Int, val day: Int, val name: String)

private val builtInHijriOccasions: List<HijriOccasion> = listOf(
    HijriOccasion(IslamicCalendar.MUHARRAM, 1, "رأس السنة الهجرية"),
    HijriOccasion(IslamicCalendar.MUHARRAM, 10, "يوم عاشوراء"),
    HijriOccasion(3, 12, "المولد النبوي الشريف"),
    HijriOccasion(IslamicCalendar.RAJAB, 27, "الإسراء والمعراج"),
    HijriOccasion(8, 15, "ليلة النصف من شعبان"),
    HijriOccasion(IslamicCalendar.RAMADAN, 1, "أول أيام شهر رمضان المبارك"),
    HijriOccasion(IslamicCalendar.RAMADAN, 17, "ذكرى غزوة بدر الكبرى"),
    HijriOccasion(IslamicCalendar.RAMADAN, 27, "ليلة القدر"),
    HijriOccasion(IslamicCalendar.SHAWWAL, 1, "عيد الفطر المبارك"),
    HijriOccasion(IslamicCalendar.DHU_AL_HIJJAH, 9, "وقفة عرفة"),
    HijriOccasion(IslamicCalendar.DHU_AL_HIJJAH, 10, "عيد الأضحى المبارك"),
    HijriOccasion(IslamicCalendar.DHU_AL_HIJJAH, 12, "أيام التشريق")
)

private fun currentHijriCalendar(): IslamicCalendar =
    IslamicCalendar().apply { timeZone = android.icu.util.TimeZone.getDefault() }

private fun hijriDaysUntil(month: Int, day: Int, now: IslamicCalendar): Int {
    val year = now.get(IslamicCalendar.YEAR)
    fun build(targetYear: Int) = IslamicCalendar().apply {
        timeZone = android.icu.util.TimeZone.getDefault()
        set(IslamicCalendar.YEAR, targetYear)
        set(IslamicCalendar.MONTH, month)
        set(IslamicCalendar.DAY_OF_MONTH, day)
    }
    var diff = calculateHijriDaysDiff(now, build(year))
    if (diff < 0) diff = calculateHijriDaysDiff(now, build(year + 1))
    return diff.coerceAtLeast(0)
}

fun getBuiltInIslamicEvents(): List<IslamicEvent> {
    return runCatching {
        val now = currentHijriCalendar()
        builtInHijriOccasions.map { occ ->
            IslamicEvent(occ.name, occ.month, occ.day, hijriDaysUntil(occ.month, occ.day, now))
        }.sortedBy { it.daysUntil }
    }.getOrElse { emptyList() }
}

fun getUpcomingIslamicEvents(customEvents: List<CustomEvent>): List<NextEventInfo> {
    return runCatching {
        val now = currentHijriCalendar()
        val custom = customEvents.filter { it.isRecurring }.mapNotNull { ev ->
            val d = hijriDaysUntil(ev.hijriMonth, ev.hijriDay, now)
            IslamicEvent(ev.name, ev.hijriMonth, ev.hijriDay, d) to true
        }
        val all = getBuiltInIslamicEvents().map { it to false } + custom
        all.sortedBy { it.first.daysUntil }.map { NextEventInfo(it.first, it.second) }
    }.getOrElse { emptyList() }
}

fun getNextIslamicEvent(customEvents: List<CustomEvent>): NextEventInfo? =
    getUpcomingIslamicEvents(customEvents).firstOrNull()

private fun calculateHijriDaysDiff(from: IslamicCalendar, to: IslamicCalendar): Int {
    val fromCopy = from.clone() as IslamicCalendar
    var days = 0
    while (fromCopy.before(to) && days < 400) {
        fromCopy.add(IslamicCalendar.DAY_OF_MONTH, 1)
        days++
    }
    if (days >= 400) {
        fromCopy.set(IslamicCalendar.YEAR, fromCopy.get(IslamicCalendar.YEAR) + 1)
        while (fromCopy.before(to) && days < 700) {
            fromCopy.add(IslamicCalendar.DAY_OF_MONTH, 1)
            days++
        }
    }
    return days
}

data class NationalEvent(val name: String, val month: Int, val day: Int, val daysUntil: Int)

private val builtInNationalOccasions: List<Triple<String, Int, Int>> = listOf(
    Triple("رأس السنة الميلادية", 1, 1),
    Triple("عيد الأم", 3, 21),
    Triple("يوم الشهيد الفلسطيني", 3, 7),
    Triple("يوم الأرض", 3, 30),
    Triple("يوم الطفل الفلسطيني", 4, 5),
    Triple("يوم الأسير الفلسطيني", 4, 17),
    Triple("عيد العمال", 5, 1),
    Triple("يوم النكبة", 5, 15),
    Triple("يوم النكسة", 6, 5),
    Triple("يوم العلم الفلسطيني", 9, 30),
    Triple("يوم الاستقلال (فلسطين)", 11, 15),
    Triple("عيد الميلاد المجيد", 12, 25)
)

fun getBuiltInNationalEvents(): List<NationalEvent> {
    return runCatching {
        builtInNationalOccasions.map { (name, m, d) ->
            NationalEvent(name, m, d, calculateDaysUntilDate(m, d))
        }.sortedBy { it.daysUntil }
    }.getOrElse { emptyList() }
}

fun getUpcomingNationalEvents(): List<NationalEvent> = getBuiltInNationalEvents()

fun getNextNationalEvent(): Pair<NationalEvent, Int>? {
    return runCatching {
        getBuiltInNationalEvents().firstOrNull { it.daysUntil >= 0 }?.let { it to it.daysUntil }
    }.getOrNull()
}

fun getNextBirthday(birthdays: List<Birthday>): Pair<Birthday, Int>? {
    return runCatching {
        birthdays
            .mapNotNull { b ->
                val days = calculateDaysUntilDate(b.month, b.day)
                if (days >= 0) b to days else null
            }
            .minByOrNull { it.second }
    }.getOrNull()
}

@Composable
fun BottomEventsBar(
    config: LauncherConfig,
    prayerInfo: PalestineData.PrayerDisplay
) {
    if (!config.bottomBarEnabled) return

    val nowMillis = remember { mutableStateOf(System.currentTimeMillis()) }
    startMinuteTicker(nowMillis)

    val prayerText = if (config.bottomBarShowNextPrayer) {
        val next = remember(prayerInfo, nowMillis.value) {
            computeNextPrayerRemaining(prayerInfo, nowMillis.value)
        }
        next?.let { (name, minutes) ->
            val h = minutes / 60
            val m = minutes % 60
            PalestineData.toArabicDigits("$name • ${h}س و ${m}د")
        } ?: ""
    } else ""

    val nextReligious = remember(config.customEvents) {
        getUpcomingIslamicEvents(config.customEvents).firstOrNull()
    }
    val religiousText = nextReligious?.let { info ->
        val event = info.event
        val label = if (info.isCustom) "📌 ${event.name}" else "🕌 ${event.name}"
        PalestineData.toArabicDigits("$label: بعد ${event.daysUntil} يوم")
    } ?: PalestineData.toArabicDigits("لا توجد مناسبات دينية قادمة")

    val nextNational = remember {
        getNextNationalEvent()
    }
    val nationalText = nextNational?.let { (e, days) ->
        PalestineData.toArabicDigits("🇵🇸 ${e.name}: بعد $days يوم")
    } ?: PalestineData.toArabicDigits("لا توجد مناسبات وطنية قادمة")

    val nextBirthday = remember(config.birthdays) {
        getNextBirthday(config.birthdays)
    }
    val birthdayText = nextBirthday?.let { (b, days) ->
        PalestineData.toArabicDigits("🎂 ${b.name}: بعد $days يوم")
    } ?: PalestineData.toArabicDigits("لا توجد أعياد ميلاد قادمة")

    val elements = mapOf(
        "prayer" to Pair(config.bottomBarShowNextPrayer && prayerText.isNotBlank(), prayerText),
        "religious" to Pair(config.bottomBarShowReligiousEvents && nextReligious != null, religiousText),
        "national" to Pair(config.bottomBarShowNationalEvents && nextNational != null, nationalText),
        "birthday" to Pair(config.bottomBarShowBirthdayCounter && nextBirthday != null, birthdayText)
    )

    val orderedElements = config.bottomBarElementOrder
        .mapNotNull { key -> elements[key]?.let { if (it.first) it.second else null } }

    val barHeight = config.bottomBarHeight.dp
    val barFontSize = config.bottomBarFontSize.sp
    val barOpacity = config.bottomBarOpacity

    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .height(barHeight),
            shape = androidx.compose.foundation.shape.RoundedCornerShape(16.dp),
            color = Color.Black.copy(alpha = barOpacity),
            border = androidx.compose.foundation.BorderStroke(1.dp, Color.White.copy(alpha = 0.1f))
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                orderedElements.forEachIndexed { index, text ->
                    val color = when {
                        text.contains("باقي") || text.contains("•") -> Color(0xFF38BDF8)
                        text.contains("🕌") || text.contains("📌") -> Color.White
                        text.contains("🇵🇸") -> Color(0xFF34D399)
                        text.contains("🎂") -> Color(0xFFFBBF24)
                        else -> Color.White
                    }
                    val weight = if (index == orderedElements.lastIndex) 0f else 1f
                    Text(
                        text = text,
                        color = color,
                        fontSize = barFontSize,
                        fontWeight = if (text.contains("باقي") || text.contains("•") || text.contains("🎂")) FontWeight.Bold else FontWeight.Normal,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(weight, fill = false)
                    )
                }
                if (orderedElements.isEmpty()) {
                    Text(
                        text = PalestineData.toArabicDigits("لا توجد عناصر للعرض"),
                        color = Color(0xFF94A3B8),
                        fontSize = barFontSize,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }
    }
}
