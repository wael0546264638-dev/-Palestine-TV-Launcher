package com.palestine.tvlauncher.ui

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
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
private val TAPE_NAME_COLOR = Color(0xFF98A3B8)          // --ps
private val TAPE_VALUE_COLOR = Color(0xFFE6ECF7)         // --sand = --pt
private val TAPE_UP_COLOR = Color(0xFF4ADE80)            // .tape-c.up
private val TAPE_DOWN_COLOR = Color(0xFFF87171)          // .tape-c.down
private val TAPE_DOT_COLOR = Color(0xFF9DB8F2).copy(alpha = 0.45f) // --gold = --pa

private fun androidx.compose.ui.text.AnnotatedString.Builder.appendBarTexts(items: List<String>) {
    val valid = items.filter { it.isNotBlank() }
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
 * شريط الفوركس السفلي — نسخة مستقلة مستنسخة من شريط الأسواق (.tape) في saudi-tv.html.
 *
 * المواصفات:
 *  - الارتفاع: 36dp.
 *  - الموقع: ملتصق بحافة الشاشة السفلية (0dp من الأسفل) عبر LauncherScreen.kt.
 *  - الخلفية: داكنة عميقة متكيفة (22% من سطوع اللون السائد، شفافية/إعتام 86%) + حد علوي رفيع متكيّف.
 *  - الحركة: هادئة 35dp/ثانية، من اليسار إلى اليمين، في حلقة مستمرة.
 *  - المحتوى: أزواج الشيكل المختارة في الإعدادات أولاً، مع استمرار أوضاع التبديل
 *    (الفوركس 0، الأخبار 1، الأحاديث 2، الآيات 3، الأذكار 4، مخفي 5).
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
    dominantColor: Color = Color(0xFF161C2A)
) {
    // الوضع المخفي (5): لا يُعرض الشريط
    if (mode == 5) return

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
                    // أزواج الشيكل المختارة أولاً حصرياً (بالترتيب نفسه في الإعدادات) ثم المعادن والمؤشرات
                    val forexOrder = listOf(
                        "USD/ILS", "JOD/ILS", "EUR/ILS", "GBP/ILS", "SAR/ILS", "AED/ILS", "EGP/ILS", "KWD/ILS", "TRY/ILS",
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
                            // بنية SaudiTV: الاسم (tape-n) ثم القيمة (tape-v) ثم التغيير (tape-c) ثم نقطة (tape-dot)
                            withStyle(SpanStyle(color = TAPE_NAME_COLOR, fontWeight = FontWeight.Normal)) {
                                append("   ${tickerArabicName(pair)}")
                            }
                            withStyle(SpanStyle(color = TAPE_VALUE_COLOR, fontWeight = FontWeight.Bold)) {
                                append(" $value")
                            }
                            withStyle(SpanStyle(color = if (isUp) TAPE_UP_COLOR else TAPE_DOWN_COLOR, fontWeight = FontWeight.Bold)) {
                                append(if (isUp) " ▲" else " ▼")
                            }
                            withStyle(SpanStyle(color = TAPE_DOT_COLOR, fontWeight = FontWeight.Bold)) {
                                append("   •   ")
                            }
                        }
                    }
                }
            }
        }
        if (built.toString().isBlank()) buildAnnotatedString { append(" ") } else built
    }

    val barFontSize = config.tickerBarFontSize.sp
    val textMeasurer = rememberTextMeasurer()

    val segmentText = remember(tickerLine, barFontSize) {
        buildAnnotatedString {
            append(tickerLine)
            withStyle(SpanStyle(color = TAPE_DOT_COLOR, fontWeight = FontWeight.Bold)) { append("   •   ") }
        }
    }
    val segmentWidthPx = remember(textMeasurer, segmentText, barFontSize) {
        textMeasurer.measure(
            text = segmentText,
            style = TextStyle(fontSize = barFontSize, fontFamily = AppFontCache.thmanyah, fontWeight = FontWeight.Bold),
            maxLines = 1,
            softWrap = false
        ).size.width
    }

    // تكرار المجموعة لملء الشاشة (wrap seamless loop)
    val repeatedText = remember(segmentText) {
        buildAnnotatedString { repeat(24) { append(segmentText) } }
    }

    // خلفية داكنة عميقة: الأساس 0xEB070B12 ممزوجاً بـ 15% فقط من لون الخلفية السائد (بلا أي أزرق ثابت)
    val adaptiveBg = remember(dominantColor) {
        val base = Color(0xEB070B12)
        val d = 0.15f
        Color(
            (base.red * (1f - d) + dominantColor.red * d).coerceIn(0f, 1f),
            (base.green * (1f - d) + dominantColor.green * d).coerceIn(0f, 1f),
            (base.blue * (1f - d) + dominantColor.blue * d).coerceIn(0f, 1f),
            base.alpha
        )
    }
    // حد علوي رفيع متكيّف: اللون السائد مضيّف نحو الأبيض 50% بشفافية 18%
    val adaptiveTopBorder = remember(dominantColor) {
        Color(
            (dominantColor.red + (1f - dominantColor.red) * 0.5f).coerceIn(0f, 1f),
            (dominantColor.green + (1f - dominantColor.green) * 0.5f).coerceIn(0f, 1f),
            (dominantColor.blue + (1f - dominantColor.blue) * 0.5f).coerceIn(0f, 1f),
            0.18f
        )
    }

    ForexTickerStrip(
        repeatedText = repeatedText,
        segmentWidthPx = segmentWidthPx,
        barFontSize = barFontSize,
        backgroundColor = adaptiveBg,
        topBorderColor = adaptiveTopBorder
    )
}

// شريط الفوركس المتحرك — مكوّن مستقل يحوي الأنيميشن فقط (تصميم SaudiTV الحرفي)
// الحركة من اليسار إلى اليمين (العناصر تتحرك يميناً) بسرعة 35dp/ثانية في حلقة دائرية مستمرة.
@Composable
private fun ForexTickerStrip(
    repeatedText: AnnotatedString,
    segmentWidthPx: Int,
    barFontSize: TextUnit,
    backgroundColor: Color,
    topBorderColor: Color
) {
    val density = LocalDensity.current
    val speedPxPerMs = remember(density) { with(density) { 35.dp.toPx() } / 1000f }
    val durationMs = remember(segmentWidthPx, speedPxPerMs) {
        if (segmentWidthPx <= 0 || speedPxPerMs <= 0f) 1 else (segmentWidthPx / speedPxPerMs).toInt().coerceAtLeast(1)
    }
    val transition = rememberInfiniteTransition(label = "tickerScroll")
    // من -segmentWidth إلى 0: العناصر تتحرك من اليسار إلى اليمين
    val scrollPx by transition.animateFloat(
        initialValue = segmentWidthPx.toFloat().coerceAtLeast(1f),
        targetValue = 0f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = durationMs, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "tickerScrollValue"
    )

    // شريط مسطّح بعرض كامل مطابق لـ .tape في SaudiTV (ارتفاع 36dp، حد علوي رفيع متكيّف)
    Surface(
        modifier = Modifier.fillMaxWidth().height(36.dp),
        color = backgroundColor
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            // حد علوي رفيع 1dp متكيّف مع لون الخلفية السائد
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
                Text(
                    text = repeatedText,
                    color = Color.White,
                    fontFamily = AppFontCache.thmanyah,
                    fontSize = barFontSize,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Clip,
                    modifier = Modifier.graphicsLayer { translationX = -scrollPx }
                )
            }
        }
    }
}