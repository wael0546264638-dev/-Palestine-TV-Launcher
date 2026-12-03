package com.palestine.tvlauncher.ui

import kotlinx.coroutines.delay
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.animation.core.*
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.withStyle
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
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
import com.palestine.tvlauncher.network.LiveRepository
import android.icu.util.IslamicCalendar
import java.util.Calendar
import java.util.Locale
import java.util.TimeZone

// أسماء العملات العربية (TAPE_CUR_NAME من assets/saudi-tv.html)
private val tapeCurName: Map<String, String> = mapOf(
    "EGP" to "الجنيه", "SDG" to "الجنيه", "SSP" to "الجنيه", "GBP" to "الجنيه",
    "AED" to "الدرهم", "MAD" to "الدرهم", "KWD" to "الدينار", "JOD" to "الدينار",
    "BHD" to "الدينار", "IQD" to "الدينار", "LYD" to "الدينار", "TND" to "الدينار",
    "DZD" to "الدينار", "QAR" to "الريال", "OMR" to "الريال", "YER" to "الريال",
    "SAR" to "الريال", "LBP" to "الليرة", "SYP" to "الليرة", "TRY" to "الليرة",
    "ILS" to "الشيكل", "EUR" to "اليورو", "JPY" to "الين", "CNY" to "اليوان",
    "INR" to "الروبية", "RUB" to "الروبل", "KRW" to "الوون", "CAD" to "الكندي",
    "AUD" to "الأسترالي", "NZD" to "النيوزيلندي", "CHF" to "الفرنك", "USD" to "الدولار"
)

internal fun tickerArabicName(pair: String): String {
    val key = pair.trim().uppercase()
    return when (key) {
        "GOLD" -> "الذهب"
        "SILVER" -> "الفضة"
        "OIL" -> "النفط"
        "BRENT" -> "نفط برنت"
        "SPX", "GSPC" -> "إس آند بي 500"
        "NASDAQ", "IXIC" -> "ناسداك"
        "DJI" -> "داو جونز"
        "TASI", "^TASI.SR" -> "تاسي"
        "BTC", "BTCUSDT", "BTC-USD" -> "البيتكوين"
        "ETH", "ETHUSDT", "ETH-USD" -> "الإيثريوم"
        "XRP", "XRPUSDT", "XRP-USD" -> "الريبل"
        "SOL", "SOLUSDT", "SOL-USD" -> "سولانا"
        "ADA", "ADAUSDT" -> "كاردانو"
        "DOT", "DOTUSDT" -> "بولكادوت"
        "MATIC", "MATICUSDT" -> "بوليغون"
        "LINK", "LINKUSDT" -> "تشينلينك"
        else -> if (key.contains("/")) {
            val parts = key.split("/")
            val a = tapeCurName[parts.getOrNull(0)?.trim().orEmpty()]
            val b = tapeCurName[parts.getOrNull(1)?.trim().orEmpty()]
            if (a != null && b != null) "$a/$b" else key.replace("/", " / ")
        } else tapeCurName[key] ?: key
    }
}

@Composable
fun BottomTickerBar(
    config: LauncherConfig,
    prayerInfo: PalestineData.PrayerDisplay,
    liveFeed: LiveFeedState,
    forexRates: Map<String, Pair<Double, Boolean>> = emptyMap(),
    cryptoPrices: List<Triple<String, String, String>> = emptyList()
) {
    val nowMillis = remember { mutableStateOf(System.currentTimeMillis()) }
    startMinuteTicker(nowMillis)

    val tickerLine = remember(forexRates, cryptoPrices, liveFeed.prices, config.forexPairs) {
        val pegged = setOf("USD/SAR", "USD/AED", "USD/QAR", "USD/BHD", "USD/OMR", "USD/JOD")
        val upColor = Color(0xFF4ADE80)
        val downColor = Color(0xFFF87171)
        val sepColor = Color(0xFF9DB8F2)
        val built = buildAnnotatedString {
            val selected: (String) -> Boolean = { key ->
                config.forexPairs.isEmpty() || config.forexPairs.contains(key)
            }
            // العملات والمعادن والطاقة والمؤشرات كاملة بالترتيب
            val forexOrder = listOf(
                "USD/ILS", "EUR/USD", "GBP/USD", "USD/JPY", "USD/CHF", "AUD/USD", "USD/CAD", "NZD/USD",
                "USD/SAR", "USD/AED", "USD/JOD", "USD/QAR", "USD/BHD", "USD/OMR",
                "GOLD", "SILVER", "BRENT",
                "TASI", "SPX", "NASDAQ", "DJI"
            )
            val orderedKeys = mutableListOf<String>()
            forexOrder.forEach { if (selected(it)) orderedKeys.add(it) }
            cryptoPrices.forEach { (symbol, _, _) -> if (selected(symbol)) orderedKeys.add(symbol) }

            orderedKeys.forEach { pair ->
                val info: Pair<String, Boolean>? = when {
                    forexRates.containsKey(pair) -> {
                        val (rate, isUp) = forexRates[pair]!!
                        Pair(PalestineData.toArabicDigits(String.format(Locale.US, "%.4f", rate)), isUp)
                    }
                    cryptoPrices.any { it.first == pair } -> {
                        val crypto = cryptoPrices.first { it.first == pair }
                        val changePercent = crypto.third.toDoubleOrNull() ?: 0.0
                        Pair(PalestineData.toArabicDigits(crypto.second), changePercent >= 0)
                    }
                    liveFeed.prices.containsKey(pair) -> liveFeed.prices[pair]
                    else -> null
                }

                info?.let { (value, isUp) ->
                    withStyle(SpanStyle(color = Color.White, fontWeight = FontWeight.Bold)) {
                        append("   ${tickerArabicName(pair)}: $value   ")
                    }
                    // إخفاء التغيير الوهمي (< 1%) للعملات المربوطة بالدولار
                    if (!pegged.contains(pair)) {
                        withStyle(SpanStyle(color = if (isUp) upColor else downColor, fontWeight = FontWeight.Bold)) {
                            append(if (isUp) "▲" else "▼")
                        }
                    }
                    withStyle(SpanStyle(color = sepColor, fontWeight = FontWeight.Bold)) {
                        append("   •   ")
                    }
                }
            }
        }
        if (built.toString().isBlank()) buildAnnotatedString { append(" ") } else built
    }

    val barFontSize = config.tickerBarFontSize.sp
    val textMeasurer = rememberTextMeasurer()

    val segmentText = remember(tickerLine) {
        buildAnnotatedString {
            append(tickerLine)
            withStyle(SpanStyle(color = Color(0xFF9DB8F2), fontWeight = FontWeight.Bold)) { append("   •   ") }
        }
    }
    val segmentWidthPx = remember(textMeasurer, segmentText, barFontSize) {
        textMeasurer.measure(
            text = segmentText,
            style = TextStyle(fontSize = barFontSize, fontWeight = FontWeight.Bold),
            maxLines = 1,
            softWrap = false
        ).size.width
    }

    // سرعة تمرير هادئة ومستمرة: 55.dp في الثانية على عرض المجموعة الفعلي
    val density = LocalDensity.current
    val speedPxPerMs = remember(density) { with(density) { 55.dp.toPx() } / 1000f }
    val scrollPx = remember { mutableFloatStateOf(0f) }
    val segmentWidthState = remember { mutableIntStateOf(segmentWidthPx) }
    LaunchedEffect(segmentWidthPx) { segmentWidthState.intValue = segmentWidthPx }

    // الأنيميشن مستقل عن تحديث البيانات (لا يُعاد تشغيله عند تغيّر forexRates)
    LaunchedEffect(Unit) {
        var last = withFrameNanos { it }
        while (true) {
            val frame = withFrameNanos { it }
            val dt = (frame - last) / 1_000_000f
            last = frame
            val w = segmentWidthState.intValue
            if (w > 0) scrollPx.floatValue = (scrollPx.floatValue + speedPxPerMs * dt) % w
        }
    }

    // تكرار المجموعة لملء الشاشة
    val repeatedText = remember(segmentText) {
        buildAnnotatedString { repeat(24) { append(segmentText) } }
    }

    Surface(
        modifier = Modifier.fillMaxWidth().height(52.dp),
        shape = androidx.compose.foundation.shape.RoundedCornerShape(10.dp),
        color = Color(0x99161C2A)
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            // حد علوي رفيع
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(1.dp)
                    .background(Color(0xFF9DB8F2).copy(alpha = 0.45f))
            )
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .clipToBounds(),
                contentAlignment = Alignment.CenterStart
            ) {
                Text(
                    text = repeatedText,
                    color = Color.White,
                    fontSize = barFontSize,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Clip,
                    modifier = Modifier.graphicsLayer { translationX = -scrollPx.floatValue }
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
        val next = remember(prayerInfo, nowMillis.value, config.cityTimeZone) {
            computeNextPrayerRemaining(prayerInfo, nowMillis.value, config.cityTimeZone)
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
                .height(34.dp),
            shape = androidx.compose.foundation.shape.RoundedCornerShape(16.dp),
            color = Color.Black.copy(alpha = barOpacity),
            border = androidx.compose.foundation.BorderStroke(1.dp, Color.White.copy(alpha = 0.1f))
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(20.dp),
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
                    Text(
                        text = text,
                        color = color,
                        fontSize = barFontSize,
                        fontWeight = if (text.contains("باقي") || text.contains("•") || text.contains("🎂")) FontWeight.Bold else FontWeight.Normal,
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    if (index < orderedElements.lastIndex) {
                        Text(
                            text = "•",
                            color = Color.White.copy(alpha = 0.4f),
                            fontSize = barFontSize,
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Clip
                        )
                    }
                }
                if (orderedElements.isEmpty()) {
                    Text(
                        text = PalestineData.toArabicDigits("لا توجد عناصر للعرض"),
                        color = Color(0xFF94A3B8),
                        fontSize = barFontSize,
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }
    }
}
