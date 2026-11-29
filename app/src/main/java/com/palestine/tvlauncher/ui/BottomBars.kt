package com.palestine.tvlauncher.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.text.basicMarquee
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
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
import com.palestine.tvlauncher.data.LauncherConfig
import com.palestine.tvlauncher.data.PalestineData
import com.palestine.tvlauncher.data.CustomEvent
import com.palestine.tvlauncher.data.Birthday
import com.palestine.tvlauncher.network.LiveFeedState
import android.icu.util.IslamicCalendar
import java.util.Calendar
import java.util.TimeZone

@Composable
fun BottomTickerBar(
    config: LauncherConfig,
    prayerInfo: PalestineData.PrayerDisplay,
    liveFeed: LiveFeedState
) {
    val daysToRamadan = remember { PalestineData.getDaysUntilRamadan() }
    val nearestFamily = remember(config.reminders) {
        config.reminders.minByOrNull { calculateDaysUntilDate(it.month, it.day) }
    }
    val familyText = nearestFamily?.let {
        val d = calculateDaysUntilDate(it.month, it.day)
        "   •   مناسبة ${it.name} بعد $d يوم"
    } ?: ""
    val nearestBirthday = remember(config.reminders) {
        config.reminders.minByOrNull { calculateDaysUntilDate(it.month, it.day) }
    }
    val birthdayText = nearestBirthday?.let {
        val d = calculateDaysUntilDate(it.month, it.day)
        "   •   عيد ميلاد ${it.name} بعد $d يوم"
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
    }

    val barHeight = config.tickerBarHeight.dp
    val barFontSize = config.tickerBarFontSize.sp
    val barOpacity = config.tickerBgOpacity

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
                Text(prayerInfo.remainingText, color = Color(0xFF38BDF8), fontSize = barFontSize, fontWeight = FontWeight.Bold)
                Text(
                    PalestineData.toArabicDigits("رمضان بعد $daysToRamadan يوم$familyText$birthdayText"),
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
                Text(
                    text = "$tickerLine      $tickerLine",
                    color = Color(0xFF34D399),
                    fontSize = barFontSize,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Clip,
                    modifier = Modifier.basicMarquee(iterations = Int.MAX_VALUE)
                )
            }
        }
    }
}

fun calculateDaysUntilDate(month: Int, day: Int): Int {
    val today = Calendar.getInstance()
    val target = Calendar.getInstance().apply {
        set(Calendar.MONTH, (month - 1).coerceIn(0, 11))
        set(Calendar.DAY_OF_MONTH, day.coerceIn(1, 31))
        if (before(today)) add(Calendar.YEAR, 1)
    }
    val diff = target.timeInMillis - today.timeInMillis
    return (diff / (1000 * 60 * 60 * 24)).toInt().coerceAtLeast(0)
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

fun getBuiltInIslamicEvents(): List<IslamicEvent> {
    val today = Calendar.getInstance()
    val hijri = IslamicCalendar().apply { timeZone = android.icu.util.TimeZone.getDefault() }
    val currentHijriYear = hijri.get(IslamicCalendar.YEAR)
    val currentHijriMonth = hijri.get(IslamicCalendar.MONTH)
    val currentHijriDay = hijri.get(IslamicCalendar.DAY_OF_MONTH)

    val builtInEvents = listOf(
        "رأس السنة الهجرية" to Pair(IslamicCalendar.MUHARRAM, 1),
        "المولد النبوي" to Pair(IslamicCalendar.RABI_AL_AWWAL, 12),
        "الإسراء والمعراج" to Pair(IslamicCalendar.RAJAB, 27),
        "رمضان المبارك" to Pair(IslamicCalendar.RAMADAN, 1),
        "عيد الفطر" to Pair(IslamicCalendar.SHAWWAL, 1),
        "وقفة عرفة" to Pair(IslamicCalendar.DHU_AL_HIJJAH, 9),
        "عيد الأضحى" to Pair(IslamicCalendar.DHU_AL_HIJJAH, 10)
    )

    return builtInEvents.map { (name, monthDay) ->
        val (month, day) = monthDay
        val eventCal = IslamicCalendar().apply {
            set(IslamicCalendar.YEAR, currentHijriYear)
            set(IslamicCalendar.MONTH, month)
            set(IslamicCalendar.DAY_OF_MONTH, day)
        }
        val currentCal = IslamicCalendar().apply { timeZone = android.icu.util.TimeZone.getDefault() }
        var daysDiff = calculateHijriDaysDiff(currentCal, eventCal)
        if (daysDiff < 0) daysDiff += 354
        IslamicEvent(name, month, day, daysDiff)
    }
}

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

fun getNextIslamicEvent(customEvents: List<CustomEvent>): NextEventInfo? {
    val builtIn = getBuiltInIslamicEvents()
    val custom = customEvents.filter { it.isRecurring }.mapNotNull { it ->
        val today = Calendar.getInstance()
        val hijri = IslamicCalendar().apply { timeZone = android.icu.util.TimeZone.getDefault() }
        val currentHijriYear = hijri.get(IslamicCalendar.YEAR)
        val eventCal = IslamicCalendar().apply {
            set(IslamicCalendar.YEAR, currentHijriYear)
            set(IslamicCalendar.MONTH, it.hijriMonth)
            set(IslamicCalendar.DAY_OF_MONTH, it.hijriDay)
        }
        val currentCal = IslamicCalendar().apply { timeZone = android.icu.util.TimeZone.getDefault() }
        val daysDiff = calculateHijriDaysDiff(currentCal, eventCal)
        if (daysDiff >= 0) IslamicEvent(it.name, it.hijriMonth, it.hijriDay, if (daysDiff < 0) daysDiff + 354 else daysDiff) else null
    }

    val allEvents = mutableListOf<Pair<IslamicEvent, Boolean>>()
    allEvents.addAll(builtIn.map { it to false })
    allEvents.addAll(custom.map { it to true })

    return allEvents
        .filter { it.first.daysUntil >= 0 }
        .minByOrNull { it.first.daysUntil }
        ?.let { NextEventInfo(it.first, it.second) }
}

fun getNextNationalEvent(): Pair<NationalEvent, Int>? {
    val events = getBuiltInNationalEvents()
    return events
        .filter { it.daysUntil >= 0 }
        .minByOrNull { it.daysUntil }
        ?.let { it to it.daysUntil }
}

fun getNextBirthday(birthdays: List<Birthday>): Pair<Birthday, Int>? {
    return birthdays
        .mapNotNull { b ->
            val days = calculateDaysUntilDate(b.month, b.day)
            if (days >= 0) b to days else null
        }
        .minByOrNull { it.second }
}

data class NationalEvent(val name: String, val month: Int, val day: Int, val daysUntil: Int)

fun getBuiltInNationalEvents(): List<NationalEvent> {
    val events = listOf(
        "رأس السنة الميلادية" to Pair(1, 1),
        "عيد العمال" to Pair(5, 1),
        "يوم الأرض (فلسطين)" to Pair(3, 30),
        "يوم النكبة" to Pair(5, 15),
        "يوم الاستقلال (فلسطين)" to Pair(11, 15),
        "عيد الميلاد" to Pair(12, 25)
    )
    return events.map { (name, monthDay) ->
        val (m, d) = monthDay
        NationalEvent(name, m, d, calculateDaysUntilDate(m, d))
    }
}

fun getNextNationalEvent(): Pair<NationalEvent, Int>? {
    return null
}

@Composable
fun BottomEventsBar(
    config: LauncherConfig,
    prayerInfo: PalestineData.PrayerDisplay
) {
    if (!config.bottomBarEnabled) return

    val nextReligious = remember(config.customEvents) {
        getNextIslamicEvent(config.customEvents)
    }
    val nextNational = remember {
        getNextNationalEvent()
    }
    val nextBirthday = remember(config.birthdays) {
        getNextBirthday(config.birthdays)
    }

    val barHeight = config.bottomBarHeight.dp
    val barFontSize = config.bottomBarFontSize.sp
    val barOpacity = config.bottomBarOpacity

    // Prayer text with countdown: "العصر • باقي 01:24"
    val prayerText = if (config.bottomBarShowNextPrayer) {
        val nextPrayer = prayerInfo.nextPrayerName
        // remainingText format: "متبقي لصلاة العصر: 1س و 24د"
        val remaining = prayerInfo.remainingText
            .replace("مواقيت فلسطين الدقيقة", "")
            .replace("متبقي لصلاة ", "")
            .replace(":", " • ")
            .replace("س و ", "س ")
            .replace("د", "")
            .trim()
        if (nextPrayer.isNotBlank() && remaining.isNotBlank()) {
            PalestineData.toArabicDigits("$nextPrayer • $remaining")
        } else if (nextPrayer.isNotBlank()) {
            PalestineData.toArabicDigits(nextPrayer)
        } else {
            PalestineData.toArabicDigits(remaining)
        }
    } else ""

    val religiousText = nextReligious?.let { info ->
        val event = info.event
        val label = if (info.isCustom) "📌 ${event.name}" else "🕌 ${event.name}"
        PalestineData.toArabicDigits("$label: بعد ${event.daysUntil} يوم")
    } ?: PalestineData.toArabicDigits("لا توجد مناسبات دينية قادمة")

    val nationalText = nextNational?.let { (e, days) ->
        PalestineData.toArabicDigits("🇵🇸 ${e.name}: بعد $days يوم")
    } ?: PalestineData.toArabicDigits("لا توجد مناسبات وطنية قادمة")

    val birthdayText = nextBirthday?.let { (b, days) ->
        PalestineData.toArabicDigits("🎂 ${b.name}: بعد $days يوم")
    } ?: PalestineData.toArabicDigits("لا توجد أعياد ميلاد قادمة")

    // Build elements map for ordering
    val elements = mapOf(
        "prayer" to Pair(config.bottomBarShowNextPrayer && prayerText.isNotBlank(), prayerText),
        "religious" to Pair(config.bottomBarShowReligiousEvents && nextReligious != null, religiousText),
        "national" to Pair(config.bottomBarShowNationalEvents && nextNational != null, nationalText),
        "birthday" to Pair(config.bottomBarShowBirthdayCounter && nextBirthday != null, birthdayText)
    )

    // Get ordered elements based on config
    val orderedElements = config.bottomBarElementOrder
        .mapNotNull { key -> elements[key]?.let { if (it.first) it.second else null } }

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
                        text.contains("باقي") || text.contains("•") -> Color(0xFF38BDF8) // Prayer
                        text.contains("🕌") || text.contains("📌") -> Color.White // Religious
                        text.contains("🇵🇸") -> Color(0xFF34D399) // National
                        text.contains("🎂") -> Color(0xFFFBBF24) // Birthday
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
