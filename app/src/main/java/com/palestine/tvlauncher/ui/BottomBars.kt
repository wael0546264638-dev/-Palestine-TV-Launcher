package com.palestine.tvlauncher.ui

import kotlinx.coroutines.delay
import androidx.compose.foundation.layout.*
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
import com.palestine.tvlauncher.data.LauncherConfig
import com.palestine.tvlauncher.data.PalestineData
import com.palestine.tvlauncher.data.CustomEvent
import com.palestine.tvlauncher.data.Birthday
import com.palestine.tvlauncher.data.FamilyReminder
import android.icu.util.IslamicCalendar
import java.util.Calendar
import java.util.TimeZone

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

fun computeNextPrayerRemaining(prayerInfo: PalestineData.PrayerDisplay, nowMillis: Long, timeZoneId: String = "Asia/Hebron"): Pair<String, Int>? {
    return runCatching {
        val cal = Calendar.getInstance(TimeZone.getTimeZone(timeZoneId))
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
    if (diff <= 0) diff = calculateHijriDaysDiff(now, build(year + 1))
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

// المناسبات الوطنية حسب الدولة المختارة (افتراضياً فلسطين)
private val nationalOccasionsByCountry: Map<String, List<Triple<String, Int, Int>>> = mapOf(
    "PS" to builtInNationalOccasions,
    "SA" to listOf(
        Triple("رأس السنة الميلادية", 1, 1),
        Triple("يوم التأسيس السعودي", 2, 22),
        Triple("اليوم الوطني السعودي", 9, 23)
    ),
    "JO" to listOf(
        Triple("رأس السنة الميلادية", 1, 1),
        Triple("عيد العمال", 5, 1),
        Triple("اليوم الوطني الأردني", 5, 25)
    ),
    "EG" to listOf(
        Triple("رأس السنة الميلادية", 1, 1),
        Triple("عيد الشرطة", 1, 25),
        Triple("عيد العمال", 5, 1),
        Triple("ثورة 30 يونيو", 6, 30),
        Triple("اليوم الوطني المصري", 7, 23)
    )
)

fun nationalOccasionsFor(countryCode: String): List<Triple<String, Int, Int>> =
    nationalOccasionsByCountry[countryCode] ?: builtInNationalOccasions

fun getBuiltInNationalEvents(countryCode: String = "PS"): List<NationalEvent> {
    return runCatching {
        nationalOccasionsFor(countryCode).map { (name, m, d) ->
            NationalEvent(name, m, d, calculateDaysUntilDate(m, d))
        }.sortedBy { it.daysUntil }
    }.getOrElse { emptyList() }
}

fun getUpcomingNationalEvents(countryCode: String = "PS"): List<NationalEvent> = getBuiltInNationalEvents(countryCode)

fun getNextNationalEvent(countryCode: String = "PS"): Pair<NationalEvent, Int>? {
    return runCatching {
        getBuiltInNationalEvents(countryCode).firstOrNull { it.daysUntil >= 0 }?.let { it to it.daysUntil }
    }.getOrNull()
}

data class GlobalEvent(val name: String, val month: Int, val day: Int, val daysUntil: Int)

// قاعدة عامة للمناسبات العالمية المعتمدة (تُحسب تلقائياً حسب التاريخ الميلادي)
private val builtInGlobalOccasions: List<Triple<String, Int, Int>> = listOf(
    Triple("رأس السنة الميلادية", 1, 1),
    Triple("عيد الحب", 2, 14),
    Triple("يوم المرأة العالمي", 3, 8),
    Triple("يوم الصحة العالمي", 4, 7),
    Triple("يوم الأرض العالمي", 4, 22),
    Triple("يوم العمل العالمي", 5, 1),
    Triple("يوم البيئة العالمي", 6, 5),
    Triple("اليوم العالمي للسلام", 9, 21),
    Triple("اليوم العالمي للغذاء", 10, 16),
    Triple("اليوم العالمي لحقوق الإنسان", 12, 10),
    Triple("ليلة رأس السنة", 12, 31)
)

fun getBuiltInGlobalEvents(): List<GlobalEvent> {
    return runCatching {
        builtInGlobalOccasions.map { (name, m, d) ->
            GlobalEvent(name, m, d, calculateDaysUntilDate(m, d))
        }.sortedBy { it.daysUntil }
    }.getOrElse { emptyList() }
}

fun getNextGlobalEvent(): Pair<GlobalEvent, Int>? {
    return runCatching {
        getBuiltInGlobalEvents().firstOrNull { it.daysUntil >= 0 }?.let { it to it.daysUntil }
    }.getOrNull()
}

fun getNextReminder(reminders: List<FamilyReminder>): Pair<FamilyReminder, Int>? {
    return runCatching {
        reminders
            .mapNotNull { r ->
                val days = calculateDaysUntilDate(r.month, r.day)
                if (days >= 0) r to days else null
            }
            .minByOrNull { it.second }
    }.getOrElse { null }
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

    // 1) الصلاة القادمة
    val prayerDetail = if (config.bottomBarShowNextPrayer) {
        val next = remember(prayerInfo, nowMillis.value, config.cityTimeZone) {
            computeNextPrayerRemaining(prayerInfo, nowMillis.value, config.cityTimeZone)
        }
        next?.let { (name, minutes) ->
            val h = minutes / 60
            val m = minutes % 60
            PalestineData.toArabicDigits("$name • ${h}س و ${m}د")
        } ?: PalestineData.toArabicDigits("لا توجد مواقيت")
    } else ""

    // 2) المناسبات الدينية الهجرية
    val nextReligious = remember(config.customEvents) {
        getUpcomingIslamicEvents(config.customEvents).firstOrNull()
    }
    val religiousDetail = nextReligious?.let { info ->
        val event = info.event
        val label = if (info.isCustom) "📌 ${event.name}" else "🕌 ${event.name}"
        PalestineData.toArabicDigits("$label: بعد ${event.daysUntil} يوم")
    } ?: PalestineData.toArabicDigits("لا توجد مناسبات دينية قادمة")

    // 3) المناسبات الوطنية (تابعة للدولة المختارة)
    val nextNational = remember(config.countryCode) {
        getNextNationalEvent(config.countryCode)
    }
    val nationalDetail = nextNational?.let { (e, days) ->
        PalestineData.toArabicDigits("${e.name}: بعد $days يوم")
    } ?: PalestineData.toArabicDigits("لا توجد مناسبات وطنية قادمة")

    // 4) المناسبات العالمية المعتمدة
    val nextGlobal = remember {
        getNextGlobalEvent()
    }
    val globalDetail = nextGlobal?.let { (e, days) ->
        PalestineData.toArabicDigits("${e.name}: بعد $days يوم")
    } ?: PalestineData.toArabicDigits("لا توجد مناسبات عالمية قادمة")

    // 5) أعياد الميلاد المضافة يدوياً
    val nextBirthday = remember(config.birthdays) {
        getNextBirthday(config.birthdays)
    }
    val birthdayDetail = nextBirthday?.let { (b, days) ->
        PalestineData.toArabicDigits("${b.name}: بعد $days يوم")
    } ?: PalestineData.toArabicDigits("لا توجد أعياد ميلاد قادمة")

    // 6) المهام والتذكيرات المضافة يدوياً
    val nextReminder = remember(config.reminders) {
        getNextReminder(config.reminders)
    }
    val tasksDetail = when {
        nextReminder != null -> PalestineData.toArabicDigits("🗓 ${nextReminder.first.name}: بعد ${nextReminder.second} يوم")
        config.tasks.isNotEmpty() -> PalestineData.toArabicDigits("📝 ${config.tasks.size} مهمة")
        else -> PalestineData.toArabicDigits("لا توجد مهام أو تذكيرات")
    }

    // (مفتاح) -> (مُفعّل، العنوان، التفصيل)
    val elements: Map<String, Triple<Boolean, String, String>> = linkedMapOf(
        "prayer" to Triple(config.bottomBarShowNextPrayer && prayerDetail.isNotBlank(), "الصلاة القادمة", prayerDetail),
        "religious" to Triple(config.bottomBarShowReligiousEvents, "المناسبة الدينية", religiousDetail),
        "national" to Triple(config.bottomBarShowNationalEvents, "المناسبة الوطنية", nationalDetail),
        "global" to Triple(config.bottomBarShowGlobalEvents, "المناسبة العالمية", globalDetail),
        "birthday" to Triple(config.bottomBarShowBirthdayCounter, "عيد الميلاد", birthdayDetail),
        "tasks" to Triple(config.bottomBarShowTasks, "المهام والتذكيرات", tasksDetail)
    )

    val orderedElements = config.bottomBarElementOrder
        .mapNotNull { key -> elements[key]?.takeIf { it.first } }

    val barFontSize = config.bottomBarFontSize.sp
    val titleFontSize = (barFontSize.value * 0.85f).sp
    val barOpacity = config.bottomBarOpacity

    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .height(46.dp),
            shape = androidx.compose.foundation.shape.RoundedCornerShape(16.dp),
            color = Color.Black.copy(alpha = barOpacity),
            border = androidx.compose.foundation.BorderStroke(1.dp, Color.White.copy(alpha = 0.1f))
        ) {
            if (orderedElements.isEmpty()) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Text(
                        text = PalestineData.toArabicDigits("لا توجد عناصر للعرض"),
                        color = Color(0xFF94A3B8),
                        fontSize = barFontSize,
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            } else {
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 12.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    orderedElements.forEach { (_, title, detail) ->
                        Column(
                            modifier = Modifier.weight(1f),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center
                        ) {
                            Text(
                                text = title,
                                color = Color(0xFF38BDF8),
                                fontSize = titleFontSize,
                                fontFamily = AppFontCache.notoNaskh,
                                fontWeight = FontWeight.Bold,
                                lineHeight = (barFontSize.value * 0.95f).sp,
                                maxLines = 1,
                                softWrap = false,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = detail,
                                color = Color.White,
                                fontSize = barFontSize,
                                fontFamily = AppFontCache.notoNaskh,
                                fontWeight = FontWeight.Bold,
                                lineHeight = (barFontSize.value * 1.05f).sp,
                                maxLines = 1,
                                softWrap = false,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }
    }
}