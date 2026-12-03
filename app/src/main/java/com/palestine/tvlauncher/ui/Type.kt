package com.palestine.tvlauncher.ui

import android.content.Context
import android.graphics.Typeface
import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight

/**
 * ذاكرة تخزين مؤقتة (Singleton Cache) للخطوط الاحترافية.
 * تُقرأ الخطوط من assets/fonts/ مرة واحدة فقط عند بدء التشغيل (قبل أول composition)
 * بدلاً من قراءتها أثناء إعادة الرسم (recomposition) التي كانت تسبب التقطيع والبطء.
 *
 * - Thmanyah: العناوين والأرقام.
 * - NotoNaskh: النصوص (مع رجوع آمن إلى Thmanyah إذا تعذر تحميل الخط).
 * - AmiriQuran: الآيات القرآنية.
 */
object AppFontCache {

    @Volatile
    private var loaded = false

    var thmanyah: FontFamily = FontFamily.Default
        private set

    var thmanyahLight: FontFamily = FontFamily.Default
        private set

    var thmanyahMedium: FontFamily = FontFamily.Default
        private set

    var thmanyahBold: FontFamily = FontFamily.Default
        private set

    var amiriQuran: FontFamily = FontFamily.Default
        private set

    var notoNaskh: FontFamily = FontFamily.Default
        private set

    fun init(context: Context) {
        if (loaded) return
        loaded = true
        val assets = context.applicationContext.assets
        thmanyah = runCatching {
            FontFamily(Typeface.createFromAsset(assets, "fonts/Thmanyah-Regular.otf"))
        }.getOrDefault(FontFamily.Default)
        thmanyahLight = runCatching {
            FontFamily(Typeface.createFromAsset(assets, "fonts/Thmanyah-Light.otf"))
        }.getOrDefault(thmanyah)
        thmanyahMedium = runCatching {
            FontFamily(Typeface.createFromAsset(assets, "fonts/Thmanyah-Medium.otf"))
        }.getOrDefault(thmanyah)
        thmanyahBold = runCatching {
            FontFamily(Typeface.createFromAsset(assets, "fonts/ThmanyahDisplay-Bold.otf"))
        }.getOrDefault(thmanyahMedium)
        amiriQuran = runCatching {
            FontFamily(Typeface.createFromAsset(assets, "fonts/AmiriQuran-Regular.ttf"))
        }.getOrDefault(thmanyah)
        notoNaskh = runCatching {
            FontFamily(Typeface.createFromAsset(assets, "fonts/NotoNaskhArabic-Marks.woff2"))
        }.getOrDefault(thmanyah)
    }
}

/**
 * بناء خطوط Material3 الاحترافية باستخدام الخطوط المخزنة في [AppFontCache].
 * يجب استدعاؤها بعد [AppFontCache.init] (أي داخل setContent بعد التهيئة).
 */
fun buildAppTypography(): Typography {
    val titles = AppFontCache.thmanyahBold
    val headings = AppFontCache.thmanyahMedium
    val body = AppFontCache.notoNaskh
    return Typography(
        displayLarge = TextStyle(fontFamily = titles, fontWeight = FontWeight.Bold),
        displayMedium = TextStyle(fontFamily = titles, fontWeight = FontWeight.Bold),
        displaySmall = TextStyle(fontFamily = titles, fontWeight = FontWeight.Bold),
        headlineLarge = TextStyle(fontFamily = titles, fontWeight = FontWeight.Bold),
        headlineMedium = TextStyle(fontFamily = headings, fontWeight = FontWeight.Bold),
        headlineSmall = TextStyle(fontFamily = headings, fontWeight = FontWeight.Bold),
        titleLarge = TextStyle(fontFamily = titles, fontWeight = FontWeight.Bold),
        titleMedium = TextStyle(fontFamily = headings, fontWeight = FontWeight.SemiBold),
        titleSmall = TextStyle(fontFamily = headings, fontWeight = FontWeight.SemiBold),
        bodyLarge = TextStyle(fontFamily = body, fontWeight = FontWeight.Normal),
        bodyMedium = TextStyle(fontFamily = body, fontWeight = FontWeight.Normal),
        bodySmall = TextStyle(fontFamily = body, fontWeight = FontWeight.Normal),
        labelLarge = TextStyle(fontFamily = headings, fontWeight = FontWeight.Medium),
        labelMedium = TextStyle(fontFamily = headings, fontWeight = FontWeight.Medium),
        labelSmall = TextStyle(fontFamily = headings, fontWeight = FontWeight.Medium)
    )
}