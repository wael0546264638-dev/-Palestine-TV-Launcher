package com.palestine.tvlauncher.ui

import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameMillis
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.Row
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.palestine.tvlauncher.data.LauncherConfig
import com.palestine.tvlauncher.data.PalestineData
import com.palestine.tvlauncher.network.LiveFeedState
import java.util.Locale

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

// أسماء عربية صريحة لأزواج الشيكل الافتراضية (مقابل العملات العالمية والعربية)
private val explicitPairName: Map<String, String> = mapOf(
    "USD/ILS" to "الدولار / الشيكل",
    "JOD/ILS" to "الدينار الأردني / الشيكل",
    "EUR/ILS" to "اليورو / الشيكل",
    "SAR/ILS" to "الريال السعودي / الشيكل",
    "EGP/ILS" to "الجنيه المصري / الشيكل",
    "GBP/ILS" to "الجنيه الإسترليني / الشيكل",
    "AED/ILS" to "الدرهم الإماراتي / الشيكل",
    "KWD/ILS" to "الدينار الكويتي / الشيكل",
    "TRY/ILS" to "الليرة التركية / الشيكل"
)

internal fun tickerArabicName(pair: String): String {
    val key = pair.trim().uppercase()
    explicitPairName[key]?.let { return it }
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
            if (a != null && b != null) "$a / $b" else key.replace("/", " / ")
        } else tapeCurName[key] ?: key
    }
}

// نصوص احتياطية لأوضاع الآيات والأذكار (مستخرجة من مصادر SaudiTV)
private val VERSES_BAR: List<String> = listOf(
    "﴿ أَلَا بِذِكْرِ اللَّهِ تَطْمَئِنُّ الْقُلُوبُ ﴾",
    "﴿ وَقُل رَّبِّ زِدْنِي عِلْمًا ﴾",
    "﴿ إِنَّ اللَّهَ وَمَلَائِكَتَهُ يُصَلُّونَ عَلَى النَّبِيِّ ﴾",
    "﴿ وَمَن يَتَوَكَّلْ عَلَى اللَّهِ فَهُوَ حَسْبُهُ ﴾"
)

private val ADHKR_BAR: List<String> = listOf(
    "أَصْبَحْنَا وَأَصْبَحَ الْمُلْكُ لِلَّهِ",
    "رَضِيتُ بِاللَّهِ رَبًّا وَبِالإِسْلَامِ دِينًا وَبِمُحَمَّدٍ نَبِيًّا",
    "حَسْبِيَ اللَّهُ لَا إِلَهَ إِلَّا هُوَ",
    "أَعُوذُ بِكَلِمَاتِ اللَّهِ التَّامَّاتِ مِنْ شَرِّ مَا خَلَقَ"
)

// ألوان شريط الفوركس المأخوذة حرفياً من SaudiTV (TAPE / palette night)
private val TAPE_NAME_COLOR = Color(0xFF98A3B8)          // --ps  (tape-n)
private val TAPE_VALUE_COLOR = Color(0xFFE6ECF7)         // --sand = --pt (tape-v)
private val TAPE_UP_COLOR = Color(0xFF4ADE80)            // .tape-c.up
private val TAPE_DOWN_COLOR = Color(0xFFF87171)          // .tape-c.down
private val TAPE_DOT_COLOR = Color(0xFF9DB8F2).copy(alpha = 0.45f) // --gold = --pa (tape-dot)

// أزواج الشيكل المختارة في الإعدادات أولاً حصرياً (بالترتيب نفسه في الإعدادات)،
// ثم المعادن والطاقة والمؤشرات، ثم العملات الرقمية.
private val TAPE_SHEKEL_ORDER = listOf(
    "USD/ILS", "JOD/ILS", "EUR/ILS", "GBP/ILS", "SAR/ILS", "AED/ILS", "EGP/ILS", "KWD/ILS", "TRY/ILS"
)
private val TAPE_MARKET_ORDER = listOf(
    "GOLD", "SILVER", "BRENT",
    "TASI", "SPX", "NASDAQ", "DJI"
)

// الحدود القصوى لعناصر الشريط: أقصى طول للعنوان الواحد وأقصى عدد عناصر.
// تمنع هذه الحدود عرض المجموعة الواحدة من تجاوز 262,143px (سبب IllegalArgumentException).
private const val TICKER_MAX_ITEM_CHARS = 42
private const val TICKER_MAX_ITEMS = 12

// اختصار النص الطويل وإضافة «…» عند تجاوز الحد الأقصى للطول
private fun shortenTicker(s: String, maxChars: Int = TICKER_MAX_ITEM_CHARS): String {
    val t = s.trim()
    return if (t.length <= maxChars) t else t.take(maxChars - 1).trimEnd() + "…"
}

private fun androidx.compose.ui.text.AnnotatedString.Builder.appendBarTexts(items: List<String>) {
    val valid = items
        .map { shortenTicker(it) }
        .filter { it.isNotBlank() }
        .take(TICKER_MAX_ITEMS)
    if (valid.isEmpty()) {
        append(" ")
        return
    }
    valid.forEach { s ->
        withStyle(SpanStyle(color = Color.White, fontWeight = FontWeight.Bold)) { append("   $s   ") }
        withStyle(SpanStyle(color = TAPE_DOT_COLOR, fontWeight = FontWeight.Bold)) { append("   •   ") }
    }
}

/**
 * شريط الفوركس السفلي — نسخة مستقلة مستنسخة حرفياً من شريط الأسواق (.tape) في saudi-tv.html.
 *
 * المواصفات:
 *  - الارتفاع: 36dp (رفيع).
 *  - الموقع: ملتصق بحافة الشاشة السفلية تماماً (0dp من الأسفل) عبر LauncherScreen.kt.
 *  - الخلفية: زجاجية داكنة عميقة متكيفة — اللون السائد بدرجة إعتام 60% مدمجاً مع طبقة تعتيم
 *    داكنة 0xE6070B12 (بلا أي لون أزرق ثابت)، وحد علوي 1dp أبيض بشفافية 6%.
 *  - الألوان: اسم العملة --ps، القيمة --sand، الصعود #4ADE80، الهبوط #F87171، مع سهمي ▲▼ دائماً.
 *  - الخط: Thmanyah للعناوين والأرقام.
 *  - الحركة: هادئة 35dp/ثانية، من اليسار إلى اليمين، في حلقة دائرية مستمرة.
 *  - المحتوى: أزواج الشيكل المختارة في الإعدادات أولاً حصرياً لتظهر من أول ثانية،
 *    ثم أوضاع التبديل (الفوركس 0، الأخبار 1، الأحاديث 2، الآيات 3، الأذكار 4، مخفي 5).
 */
@Composable
fun ForexTickerBar(
    config: LauncherConfig,
    liveFeed: LiveFeedState,
    forexRates: Map<String, Pair<Double, Boolean>> = emptyMap(),
    cryptoPrices: List<Triple<String, String, String>> = emptyList(),
    mode: Int = 0,
    newsTitles: List<String> = emptyList(),
    hadithText: String = "",
    dominantColor: Color = Color(0xFF0B0C0E),
    paused: Boolean = false
) {
    // الوضع المخفي (5): لا يُعرض الشريط
    if (mode == 5) return

    val baseFontSize = config.tickerBarFontSize.sp
    val nameSize: TextUnit = remember(baseFontSize) { baseFontSize * 1.05f }
    val valueSize: TextUnit = remember(baseFontSize) { baseFontSize * 1.15f }
    val changeSize: TextUnit = remember(baseFontSize) { baseFontSize * 1.0f }
    // أنماط النص محسوبة مرة واحدة لتقليل التخصيص أثناء حركة الشريط
    val nameStyle = remember(nameSize) { SpanStyle(color = TAPE_NAME_COLOR, fontSize = nameSize, fontFamily = AppFontCache.thmanyah, fontWeight = FontWeight.Normal) }
    val valueStyle = remember(valueSize) { SpanStyle(color = TAPE_VALUE_COLOR, fontSize = valueSize, fontFamily = AppFontCache.thmanyah, fontWeight = FontWeight.Bold) }
    val upStyle = remember(changeSize) { SpanStyle(color = TAPE_UP_COLOR, fontSize = changeSize, fontFamily = AppFontCache.thmanyah, fontWeight = FontWeight.Bold) }
    val downStyle = remember(changeSize) { SpanStyle(color = TAPE_DOWN_COLOR, fontSize = changeSize, fontFamily = AppFontCache.thmanyah, fontWeight = FontWeight.Bold) }
    val dotStyle = remember { SpanStyle(color = TAPE_DOT_COLOR, fontFamily = AppFontCache.thmanyah, fontWeight = FontWeight.Bold) }

    val tickerLine = remember(mode, forexRates, cryptoPrices, liveFeed.prices, config.forexPairs, newsTitles, hadithText) {
        val built = buildAnnotatedString {
            when (mode) {
                1 -> appendBarTexts(newsTitles)
                2 -> appendBarTexts(listOf(hadithText))
                3 -> appendBarTexts(VERSES_BAR)
                4 -> appendBarTexts(ADHKR_BAR)
                else -> {
                    val selected: (String) -> Boolean = { key ->
                        config.forexPairs.isEmpty() || config.forexPairs.contains(key)
                    }
                    // أزواج الشيكل المختارة أولاً حصرياً، ثم الأسواق والعملات الرقمية
                    val orderedKeys = mutableListOf<String>()
                    TAPE_SHEKEL_ORDER.forEach { if (selected(it)) orderedKeys.add(it) }
                    TAPE_MARKET_ORDER.forEach { if (selected(it)) orderedKeys.add(it) }
                    cryptoPrices.forEach { (symbol, _, _) -> if (selected(symbol)) orderedKeys.add(symbol) }

                    orderedKeys.take(TICKER_MAX_ITEMS).forEach { pair ->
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

                        if (info != null) {
                            val (value, isUp) = info
                            // بنية SaudiTV: tape-n (الاسم) ثم tape-v (القيمة) ثم tape-c (التغيير/السهم) ثم tape-dot
                            withStyle(nameStyle) {
                                append("   ${shortenTicker(tickerArabicName(pair))}")
                            }
                            withStyle(valueStyle) {
                                append(" $value")
                            }
                            withStyle(if (isUp) upStyle else downStyle) {
                                append(if (isUp) " ▲" else " ▼")
                            }
                            withStyle(dotStyle) {
                                append("   •   ")
                            }
                        } else {
                            // زوج مختار بلا سعر لحظي: نُظهره بعلامة — بدل تجاهله
                            withStyle(nameStyle) {
                                append("   ${shortenTicker(tickerArabicName(pair))}")
                            }
                            withStyle(valueStyle) {
                                append(" —")
                            }
                            withStyle(dotStyle) {
                                append("   •   ")
                            }
                        }
                    }
                }
            }
        }
        if (built.toString().isBlank()) buildAnnotatedString { append(" ") } else built
    }

    val textMeasurer = rememberTextMeasurer()

    // المجموعة الواحدة (tape-set) تنتهي بنقطة لتكون الحلقة سلسة
    val segmentText = remember(tickerLine) { tickerLine }
    // قياس العرض على AnnotatedString نفسه ليطابق العرض المرسوم فعلياً (بأنماط span)
    val segmentWidthPx = remember(textMeasurer, segmentText, baseFontSize) {
        textMeasurer.measure(
            text = segmentText,
            style = TextStyle(fontFamily = AppFontCache.thmanyah, fontSize = baseFontSize, fontWeight = FontWeight.Bold),
            maxLines = 1,
            softWrap = false
        ).size.width
    }

    val density = LocalDensity.current
    val screenWidthPx = with(density) {
        LocalConfiguration.current.screenWidthDp.dp.toPx()
    }.toInt()
    // نسختان فقط للالتفاف المستمر (كحد أدنى)، مع زيادة النسخ عند الحاجة لتغطية الشاشة.
    // عرض المجموعة الواحدة محدود أصلاً عبر shortenTicker/الحد الأقصى للعناصر، فلا يتجاوز 262,143px.
    val repeatCount = remember(segmentWidthPx, screenWidthPx) {
        if (segmentWidthPx <= 0) 1
        else maxOf(2, ((screenWidthPx + segmentWidthPx - 1) / segmentWidthPx) + 1)
    }

    // خلفية داكنة عميقة أصلية Base(0xFF070B12) ممزوجة بنسبة 36% هادئة من اللون السائد
    val adaptiveBg = remember(dominantColor) {
        val mix = 0.36f
        val base = Color(0xFF070B12)
        Color(
            (base.red * (1f - mix) + dominantColor.red * mix).coerceIn(0f, 1f),
            (base.green * (1f - mix) + dominantColor.green * mix).coerceIn(0f, 1f),
            (base.blue * (1f - mix) + dominantColor.blue * mix).coerceIn(0f, 1f),
            1f
        )
    }
    // حد علوي 1dp أبيض بشفافية 6% (tape::after)
    val adaptiveTopBorder = Color.White.copy(alpha = 0.06f)

    ForexTickerStrip(
        segmentText = segmentText,
        repeatCount = repeatCount,
        segmentWidthPx = segmentWidthPx,
        barFontSize = baseFontSize,
        backgroundColor = adaptiveBg,
        topBorderColor = adaptiveTopBorder,
        paused = paused
    )
}

// شريط الفوركس المتحرك — مكوّن مستقل يحوي الأنيميشن فقط (تصميم SaudiTV الحرفي).
// الحركة من اليسار إلى اليمين (العناصر تتحرك يميناً) بسرعة هادئة في حلقة دائرية مستمرة.
@Composable
private fun ForexTickerStrip(
    segmentText: AnnotatedString,
    repeatCount: Int,
    segmentWidthPx: Int,
    barFontSize: TextUnit,
    backgroundColor: Color,
    topBorderColor: Color,
    paused: Boolean
) {
    // عند فتح أي نافذة/إعدادات فوق الشاشة: نوقف الأنيميشن تماماً (لا انتقال ولا إعادة رسم)
    if (paused) {
        TickerFrame(
            segmentText = segmentText,
            repeatCount = repeatCount,
            segmentWidthPx = segmentWidthPx,
            barFontSize = barFontSize,
            backgroundColor = backgroundColor,
            topBorderColor = topBorderColor,
            scrollPx = 0f
        )
        return
    }

    // إزاحة تراكمية مستمرة (offset % عرض ثابت) عبر withFrameMillis — حركة ناعمة بلا قفزات
    // ولا تتوقف عند تغيّر عرض المجموعة مع تحديث البيانات.
    var offsetPx by remember { mutableFloatStateOf(0f) }
    LaunchedEffect(segmentWidthPx) {
        var last = 0L
        while (true) {
            withFrameMillis { now ->
                val w = segmentWidthPx
                if (w > 0) {
                    val delta = if (last == 0L) 0L else now - last
                    offsetPx = (offsetPx + delta * TICKER_SPEED_PX_PER_MS) % w
                }
                last = now
            }
        }
    }
    // translationX = offset - segmentWidthPx: من -segmentWidth إلى 0 → العناصر تتحرك من اليسار إلى اليمين
    val scrollPx = offsetPx

    TickerFrame(
        segmentText = segmentText,
        repeatCount = repeatCount,
        segmentWidthPx = segmentWidthPx,
        barFontSize = barFontSize,
        backgroundColor = backgroundColor,
        topBorderColor = topBorderColor,
        scrollPx = scrollPx
    )
}

// سرعة ثابتة (بكسل/مللي ثانية) — حركة هادئة مستمرة لا تتأثر بتغيّر عرض المجموعة
private const val TICKER_SPEED_PX_PER_MS = 0.03f

// إطار الشريط الثابت (مشترك بين الحالة المتحركة والمتوقفة)
@Composable
private fun TickerFrame(
    segmentText: AnnotatedString,
    repeatCount: Int,
    segmentWidthPx: Int,
    barFontSize: TextUnit,
    backgroundColor: Color,
    topBorderColor: Color,
    scrollPx: Float
) {
    // شريط مسطّح بعرض كامل مطابق لـ .tape في SaudiTV (ارتفاع 36dp، حد علوي 1dp أبيض 6%)
    Surface(
        modifier = Modifier.fillMaxWidth().height(36.dp),
        color = backgroundColor
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            // حد علوي 1dp أبيض بشفافية 6%
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(1.dp)
                    .background(topBorderColor)
            )
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .clipToBounds(),
                contentAlignment = Alignment.CenterStart
            ) {
                // عناصر المجموعة داخل Row مستقل، بنسختين (repeatCount) للالتفاف المستمر
                Row(
                    modifier = Modifier.graphicsLayer { translationX = scrollPx - segmentWidthPx }
                ) {
                    repeat(repeatCount) {
                        Text(
                            text = segmentText,
                            color = Color.White,
                            fontFamily = AppFontCache.thmanyah,
                            fontSize = barFontSize,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Clip
                        )
                    }
                }
            }
        }
    }
}