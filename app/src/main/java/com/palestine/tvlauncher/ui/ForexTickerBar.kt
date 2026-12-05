package com.palestine.tvlauncher.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameMillis
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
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

// أحجام الخطوط الحرفية (Thmanyah) — الاسم 15.2sp، القيمة 16sp، التغيّر 14.24sp
private const val TAPE_NAME_SP = 15.2f
private const val TAPE_VALUE_SP = 16f
private const val TAPE_CHANGE_SP = 14.24f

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
private const val TICKER_MAX_ITEM_CHARS = 42
private const val TICKER_MAX_ITEMS = 12

// سرعة الحركة المستمرة: 45 بكسل/ثانية من اليسار إلى اليمين (0.045 بكسل/مللي ثانية)
private const val TICKER_SPEED_PX_PER_MS = 0.045f

// اختصار النص الطويل وإضافة «…» عند تجاوز الحد الأقصى للطول
private fun shortenTicker(s: String, maxChars: Int = TICKER_MAX_ITEM_CHARS): String {
    val t = s.trim()
    return if (t.length <= maxChars) t else t.take(maxChars - 1).trimEnd() + "…"
}

// عنصر الشريط: إما زوج سوقي (اسم/قيمة/سهم) أو ملاحظة نصية (خبر/حديث/آية/ذكر)
private sealed interface TickerItem {
    data class Market(val name: String, val value: String, val isUp: Boolean) : TickerItem
    data class Note(val text: String) : TickerItem
}

// بناء عناصر الشريط من الوضع الحالي — مرتبط مباشرةً بمصدر الأخبار الحي، ولا يُنتج نصاً فارغاً أبداً
private fun buildTickerItems(
    mode: Int,
    config: LauncherConfig,
    forexRates: Map<String, Pair<Double, Boolean>>,
    cryptoPrices: List<Triple<String, String, String>>,
    prices: Map<String, Pair<String, Boolean>>,
    newsTitles: List<String>,
    hadithText: String
): List<TickerItem> {
    val items = mutableListOf<TickerItem>()
    when (mode) {
        1 -> newsTitles
            .map { shortenTicker(it) }
            .filter { it.isNotBlank() }
            .take(TICKER_MAX_ITEMS)
            .forEach { items.add(TickerItem.Note(it)) }
        2 -> if (hadithText.isNotBlank()) items.add(TickerItem.Note(shortenTicker(hadithText)))
        3 -> VERSES_BAR.take(TICKER_MAX_ITEMS).forEach { items.add(TickerItem.Note(it)) }
        4 -> ADHKR_BAR.take(TICKER_MAX_ITEMS).forEach { items.add(TickerItem.Note(it)) }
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
                        PalestineData.toArabicDigits(String.format(Locale.US, "%.4f", rate)) to isUp
                    }
                    cryptoPrices.any { it.first == pair } -> {
                        val crypto = cryptoPrices.first { it.first == pair }
                        val changePercent = crypto.third.toDoubleOrNull() ?: 0.0
                        PalestineData.toArabicDigits(crypto.second) to (changePercent >= 0)
                    }
                    prices.containsKey(pair) -> prices[pair]
                    else -> null
                }
                val name = shortenTicker(tickerArabicName(pair))
                if (info != null) {
                    items.add(TickerItem.Market(name, info.first, info.second))
                } else {
                    // زوج مختار بلا سعر لحظي: نُظهره بعلامة — بدل تجاهله
                    items.add(TickerItem.Market(name, "—", true))
                }
            }
        }
    }
    // ضمان عدم رسم نص فارغ « »: الرجوع إلى الآيات عند غياب أي عنصر
    if (items.isEmpty()) {
        VERSES_BAR.take(TICKER_MAX_ITEMS).forEach { items.add(TickerItem.Note(it)) }
    }
    return items
}

/**
 * شريط الفوركس السفلي — نسخة مستقلة مستنسخة حرفياً من شريط الأسواق (.tape) في saudi-tv.html.
 *
 * المواصفات:
 *  - الارتفاع: 36dp (رفيع)، حد علوي 1dp أبيض 10%.
 *  - الخلفية: Color(22, 28, 42) بشفافية 0.65 ممزوجة بنسبة 15% من اللون السائد.
 *  - الخط: Thmanyah — الاسم 15.2sp، القيمة 16sp، التغيّر 14.24sp، ونقطة فاصلة دائرية 4dp بلون التكيّف.
 *  - الحركة: 45px/ثانية من اليسار إلى اليمين، عدّاد تراكمي مستمر لا يقفز ولا يعود للصفر
 *    عند الإيقاف/الاستئناف أو تغيّر البيانات.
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

    val items = remember(mode, forexRates, cryptoPrices, liveFeed.prices, config.forexPairs, newsTitles, hadithText) {
        buildTickerItems(mode, config, forexRates, cryptoPrices, liveFeed.prices, newsTitles, hadithText)
    }

    // خلفية داكنة أصلية Color(22, 28, 42) بشفافية 0.65 ممزوجة بنسبة 15% هادئة من اللون السائد
    val adaptiveBg = remember(dominantColor) {
        val mix = 0.15f
        val base = Color(22, 28, 42)
        Color(
            (base.red * (1f - mix) + dominantColor.red * mix).coerceIn(0f, 1f),
            (base.green * (1f - mix) + dominantColor.green * mix).coerceIn(0f, 1f),
            (base.blue * (1f - mix) + dominantColor.blue * mix).coerceIn(0f, 1f),
            0.65f
        )
    }
    // حد علوي 1dp أبيض بشفافية 10%
    val adaptiveTopBorder = Color.White.copy(alpha = 0.10f)
    // لون النقطة الفاصلة = لون التكيّف (اللون السائد)
    val dotColor = remember(dominantColor) { dominantColor.copy(alpha = 0.95f) }

    ForexTickerStrip(
        items = items,
        backgroundColor = adaptiveBg,
        topBorderColor = adaptiveTopBorder,
        dotColor = dotColor,
        paused = paused
    )
}

// شريط الفوركس المتحرك — مكوّن مستقل يحوي الأنيميشن فقط (تصميم SaudiTV الحرفي).
// الحركة من اليسار إلى اليمين (العناصر تتحرك يميناً) بسرعة 45px/ثانية في حلقة دائرية مستمرة.
@Composable
private fun ForexTickerStrip(
    items: List<TickerItem>,
    backgroundColor: Color,
    topBorderColor: Color,
    dotColor: Color,
    paused: Boolean
) {
    val density = LocalDensity.current
    val screenWidthPx = with(density) {
        LocalConfiguration.current.screenWidthDp.dp.toPx()
    }.toInt()

    // عرض المجموعة الواحد يُقاس فعلياً من العناصر المرسومة (onSizeChanged) لضمان تطابق العرض مع الرسم
    var segmentWidthPx by remember { mutableIntStateOf(0) }
    val repeatCount = remember(segmentWidthPx, screenWidthPx) {
        if (segmentWidthPx <= 0) 2
        else maxOf(2, ((screenWidthPx + segmentWidthPx - 1) / segmentWidthPx) + 1)
    }

    // عدّاد تراكمي مستمر لا يُصفَّر عند الإيقاف/الاستئناف أو تغيّر البيانات.
    // offsetPx يعيش فوق شرط الإيقاف، فتجميد الحركة لا يفقد موضعه.
    var offsetPx by remember { mutableFloatStateOf(0f) }
    val pausedState = rememberUpdatedState(paused)
    LaunchedEffect(Unit) {
        var last = 0L
        while (true) {
            withFrameMillis { now ->
                val delta = if (last == 0L) 0L else now - last
                last = now
                val w = segmentWidthPx
                if (!pausedState.value && w > 0) {
                    offsetPx += delta * TICKER_SPEED_PX_PER_MS
                }
            }
        }
    }

    // translationX من -segmentWidth إلى 0 → العناصر تتحرك من اليسار إلى اليمين، والتفاف maxHeight
    val scrollPx = if (segmentWidthPx > 0) -segmentWidthPx + (offsetPx % segmentWidthPx) else 0f

    Surface(
        modifier = Modifier.fillMaxWidth().height(36.dp),
        color = backgroundColor
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            // حد علوي 1dp أبيض 10%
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
                Row(
                    modifier = Modifier.graphicsLayer { translationX = scrollPx }
                ) {
                    repeat(repeatCount) {
                        TickerSegment(items = items, dotColor = dotColor, onWidth = { segmentWidthPx = it })
                    }
                }
            }
        }
    }
}

// مقطع واحد من الشريط: عناصر متتابعة تفصلها نقطة دائرية 4dp بلون التكيّف
@Composable
private fun TickerSegment(items: List<TickerItem>, dotColor: Color, onWidth: (Int) -> Unit) {
    Row(
        modifier = Modifier.onSizeChanged { onWidth(it.width) },
        verticalAlignment = Alignment.CenterVertically
    ) {
        items.forEach { item ->
            when (item) {
                is TickerItem.Market -> {
                    Text(
                        text = "   ${item.name}",
                        color = TAPE_NAME_COLOR,
                        fontSize = TAPE_NAME_SP.sp,
                        fontFamily = AppFontCache.thmanyah,
                        fontWeight = FontWeight.Normal,
                        maxLines = 1,
                        softWrap = false
                    )
                    Text(
                        text = " ${item.value}",
                        color = TAPE_VALUE_COLOR,
                        fontSize = TAPE_VALUE_SP.sp,
                        fontFamily = AppFontCache.thmanyah,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        softWrap = false
                    )
                    Text(
                        text = if (item.isUp) " ▲" else " ▼",
                        color = if (item.isUp) TAPE_UP_COLOR else TAPE_DOWN_COLOR,
                        fontSize = TAPE_CHANGE_SP.sp,
                        fontFamily = AppFontCache.thmanyah,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        softWrap = false
                    )
                }
                is TickerItem.Note -> {
                    Text(
                        text = "   ${item.text}",
                        color = Color.White,
                        fontSize = TAPE_NAME_SP.sp,
                        fontFamily = AppFontCache.thmanyah,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        softWrap = false
                    )
                }
            }
            // نقطة فاصلة دائرية قطرها 4dp بلون التكيّف
            Box(
                modifier = Modifier
                    .padding(horizontal = 6.dp)
                    .size(4.dp)
                    .clip(CircleShape)
                    .background(dotColor)
            )
        }
    }
}