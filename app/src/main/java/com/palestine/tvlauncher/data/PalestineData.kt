package com.palestine.tvlauncher.data

import android.icu.util.IslamicCalendar
import java.text.SimpleDateFormat
import java.util.*

data class PalestinianCity(
    val name: String,
    val country: String,
    val lat: Double,
    val lon: Double,
    val timeZoneId: String = "Asia/Hebron"
)

data class LiveWallpaperOption(val id: String, val title: String)

val liveWallpapers: List<LiveWallpaperOption> = listOf(
    LiveWallpaperOption("none", "بدون"),
    LiveWallpaperOption("smooth_motion", "تحرك ناعم"),
    LiveWallpaperOption("changing_colors", "ألوان متغيرة"),
    LiveWallpaperOption("rain_stars", "مطر ونجوم"),
    LiveWallpaperOption("renewable_waterfalls", "شلالات متجددة"),
)

object PalestineData {

    val palestineCities = listOf(
        PalestinianCity("أريحا (الزبيدات)", "فلسطين", 32.1642, 35.5397, "Asia/Hebron"),
        PalestinianCity("أريحا", "فلسطين", 31.8611, 35.4618, "Asia/Hebron"),
        PalestinianCity("القدس", "فلسطين", 31.7683, 35.2137, "Asia/Jerusalem"),
        PalestinianCity("رام الله", "فلسطين", 31.9038, 35.2034, "Asia/Hebron"),
        PalestinianCity("البيرة", "فلسطين", 31.9110, 35.2160, "Asia/Hebron"),
        PalestinianCity("نابلس", "فلسطين", 32.2211, 35.2544, "Asia/Hebron"),
        PalestinianCity("الخليل", "فلسطين", 31.5326, 35.0998, "Asia/Hebron"),
        PalestinianCity("بيت لحم", "فلسطين", 31.7054, 35.2024, "Asia/Hebron"),
        PalestinianCity("جنين", "فلسطين", 32.4573, 35.2869, "Asia/Hebron"),
        PalestinianCity("طولكرم", "فلسطين", 32.3104, 35.0286, "Asia/Hebron"),
        PalestinianCity("قلقيلية", "فلسطين", 32.1892, 34.9706, "Asia/Hebron"),
        PalestinianCity("طوباس", "فلسطين", 32.3209, 35.3699, "Asia/Hebron"),
        PalestinianCity("سلفيت", "فلسطين", 32.0852, 35.1806, "Asia/Hebron"),
        PalestinianCity("غزة", "فلسطين", 31.5017, 34.4668, "Asia/Gaza"),
        PalestinianCity("خان يونس", "فلسطين", 31.3462, 34.3063, "Asia/Gaza"),
        PalestinianCity("رفح", "فلسطين", 31.2969, 34.2435, "Asia/Gaza"),
        PalestinianCity("دير البلح", "فلسطين", 31.4171, 34.3493, "Asia/Gaza"),
        PalestinianCity("حيفا", "فلسطين", 32.7940, 34.9896, "Asia/Jerusalem"),
        PalestinianCity("يافا", "فلسطين", 32.0504, 34.7522, "Asia/Jerusalem"),
        PalestinianCity("عكا", "فلسطين", 32.9278, 35.0818, "Asia/Jerusalem"),
        PalestinianCity("الناصرة", "فلسطين", 32.6996, 35.3035, "Asia/Jerusalem"),
        PalestinianCity("صفد", "فلسطين", 32.9646, 35.4960, "Asia/Jerusalem"),
        PalestinianCity("طبريا", "فلسطين", 32.7922, 35.5312, "Asia/Jerusalem"),
        PalestinianCity("بئر السبع", "فلسطين", 31.2530, 34.7915, "Asia/Jerusalem"),
        PalestinianCity("اللد", "فلسطين", 31.9514, 34.8881, "Asia/Jerusalem"),
        PalestinianCity("الرملة", "فلسطين", 31.9275, 34.8625, "Asia/Jerusalem"),
        PalestinianCity("أم الفحم", "فلسطين", 32.5173, 35.1535, "Asia/Jerusalem")
    )

    val worldCapitals = listOf(
        PalestinianCity("عمّان", "الأردن", 31.9454, 35.9284, "Asia/Amman"),
        PalestinianCity("القاهرة", "مصر", 30.0444, 31.2357, "Africa/Cairo"),
        PalestinianCity("مكة المكرمة", "السعودية", 21.3891, 39.8579, "Asia/Riyadh"),
        PalestinianCity("المدينة المنورة", "السعودية", 24.5247, 39.5692, "Asia/Riyadh"),
        PalestinianCity("الرياض", "السعودية", 24.7136, 46.6753, "Asia/Riyadh"),
        PalestinianCity("دبي", "الإمارات", 25.2048, 55.2708, "Asia/Dubai"),
        PalestinianCity("أبو ظبي", "الإمارات", 24.4539, 54.3773, "Asia/Dubai"),
        PalestinianCity("الدوحة", "قطر", 25.2854, 51.5310, "Asia/Qatar"),
        PalestinianCity("الكويت", "الكويت", 29.3759, 47.9774, "Asia/Kuwait"),
        PalestinianCity("بيروت", "لبنان", 33.8938, 35.5018, "Asia/Beirut"),
        PalestinianCity("دمشق", "سوريا", 33.5138, 36.2765, "Asia/Damascus"),
        PalestinianCity("بغداد", "العراق", 33.3152, 44.3661, "Asia/Baghdad"),
        PalestinianCity("إسطنبول", "تركيا", 41.0082, 28.9784, "Europe/Istanbul"),
        PalestinianCity("أنقرة", "تركيا", 39.9334, 32.8597, "Europe/Istanbul"),
        PalestinianCity("لندن", "بريطانيا", 51.5074, -0.1278, "Europe/London"),
        PalestinianCity("باريس", "فرنسا", 48.8566, 2.3522, "Europe/Paris"),
        PalestinianCity("برلين", "ألمانيا", 52.5200, 13.4050, "Europe/Berlin"),
        PalestinianCity("مدريد", "إسبانيا", 40.4168, -3.7038, "Europe/Madrid"),
        PalestinianCity("نيويورك", "أمريكا", 40.7128, -74.0060, "America/New_York"),
        PalestinianCity("طوكيو", "اليابان", 35.6762, 139.6503, "Asia/Tokyo")
    )

    val cities = palestineCities + worldCapitals

    val adhkarList = listOf(
        "أَصْبَحْنَا وَأَصْبَحَ الْمُلْكُ لِلَّهِ، وَالْحَمْدُ لِلَّهِ، لَا إِلَهَ إِلَّا اللَّهُ وَحْدَهُ لَا شَرِيكَ لَهُ.",
        "اللَّهُمَّ بِكَ أَصْبَحْنَا، وَبِكَ أَمْسَيْنَا، وَبِكَ نَحْيَا، وَبِكَ نَمُوتُ، وَإِلَيْكَ النُّشُورُ.",
        "سُبْحَانَ اللَّهِ وَبِحَمْدِهِ، عَدَدَ خَلْقِهِ، وَرِضَا نَفْسِهِ، وَزِنَةَ عَرْشِهِ، وَمِدَادَ كَلِمَاتِهِ.",
        "بِسْمِ اللَّهِ الَّذِي لَا يَضُرُّ مَعَ اسْمِهِ شَيْءٌ فِي الْأَرْضِ وَلَا فِي السَّمَاءِ وَهُوَ السَّمِيعُ الْعَلِيمُ (٣ مرات).",
        "أَعُوذُ بِكَلِمَاتِ اللَّهِ التَّامَّاتِ مِنْ شَرِّ مَا خَلَقَ (٣ مرات)."
    )

    data class DailyHadith(
        val text: String,
        val source: String,
        val explanation: String,
        val benefits: String
    )

    // أحاديث نبوية صحيحة تتجدد يومياً حسب يوم السنة
    val hadithList: List<DailyHadith> = listOf(
        DailyHadith(
            "إِنَّمَا الأَعْمَالُ بِالنِّيَّاتِ، وَإِنَّمَا لِكُلِّ امْرِئٍ مَا نَوَى.",
            "متفق عليه",
            "مدار الأعمال على النية؛ فمن نوى خيراً فله أجره، ومن نوى غير ذلك فعلى نيته.",
            "الإخلاص في العمل، والحرص على نقاء القصد."
        ),
        DailyHadith(
            "مَنْ كَانَ يُؤْمِنُ بِاللَّهِ وَالْيَوْمِ الآخِرِ فَلْيَقُلْ خَيْرًا أَوْ لِيَصْمُتْ.",
            "متفق عليه",
            "حفظ اللسان من علامات الإيمان، فمن آمن فليتقن كلامه أو يصمت.",
            "السلامة من آفات اللسان، وحفظ القلوب والأعراض."
        ),
        DailyHadith(
            "الدِّينُ النَّصِيحَةُ، قُلْنَا لِمَنْ؟ قَالَ: لِلَّهِ وَلِكِتَابِهِ وَلِرَسُولِهِ وَلأَئِمَّةِ الْمُسْلِمِينَ وَعَامَّتِهِمْ.",
            "رواه مسلم",
            "الدين يقوم على النصيحة الصادقة لله وكتابه ورسوله وولاة الأمر وعامة الناس.",
            "تنقية النية، وإصلاح المجتمع بالتواصي بالحق."
        ),
        DailyHadith(
            "الْمُسْلِمُ مَنْ سَلِمَ الْمُسْلِمُونَ مِنْ لِسَانِهِ وَيَدِهِ، وَالْمُهَاجِرُ مَنْ هَجَرَ مَا نَهَى اللَّهُ عَنْهُ.",
            "متفق عليه",
            "المسلم الحقيقي من كفّ أذاه عن الناس بقوله وعمله.",
            "كف الأذى، وتحقيق معنى الهجرة إلى الله."
        ),
        DailyHadith(
            "تَبْسِمُكَ فِي وَجْهِ أَخِيكَ لَكَ صَدَقَةٌ.",
            "رواه الترمذي وصححه",
            "الابتسامة الطيبة عمل صالح يُكتب به الأجر.",
            "نشر المحبة، وتيسير أمر الناس بلا كلفة."
        ),
        DailyHadith(
            "مَنْ سَلَكَ طَرِيقًا يَطْلُبُ فِيهِ عِلْمًا سَلَكَ اللَّهُ بِهِ طَرِيقًا مِنْ طُرُقِ الْجَنَّةِ.",
            "رواه مسلم",
            "طلب العلم الشرعي سبب لدخول الجنة ورفعة الدرجات.",
            "الترغيب في العلم النافع والعمل به."
        ),
        DailyHadith(
            "اتَّقِ اللَّهَ حَيْثُمَا كُنْتَ، وَأَتْبِعِ السَّيِّئَةَ الْحَسَنَةَ تَمْحُهَا، وَخَالِقِ النَّاسَ بِخُلُقٍ حَسَنٍ.",
            "رواه الترمذي",
            "وصية جامعة للتقوى والإحسان وحسن الخلق.",
            "محو السيئات بالحسنات، وجمال المعاملة."
        ),
        DailyHadith(
            "أَحَبُّ الأَعْمَالِ إِلَى اللَّهِ أَدْوَمُهَا وَإِنْ قَلَّ.",
            "متفق عليه",
            "القليل المستمر على العمل أعظم أجراً من الكثير المنقطع.",
            "الاستقامة على الطاعة، والبعد عن الانقطاع."
        ),
        DailyHadith(
            "مَنْ لَا يَرْحَمُ لَا يُرْحَمُ.",
            "متفق عليه",
            "الرحمة بالخلق سبب لنزول رحمة الله.",
            "التراحم بين الناس، والتحلي بالرأفة."
        ),
        DailyHadith(
            "الْكَلِمَةُ الطَّيِّبَةُ صَدَقَةٌ.",
            "متفق عليه",
            "الكلمة الطيبة مما يُتصدق به ويُؤجر عليه فاعله.",
            "التيسير على الناس، واكتساب الأجر اليسير."
        )
    )

    fun getDailyHadith(timeZoneId: String = "Asia/Hebron"): DailyHadith {
        val cal = Calendar.getInstance(TimeZone.getTimeZone(timeZoneId))
        val dayIndex = ((cal.get(Calendar.DAY_OF_YEAR) - 1) % hadithList.size).coerceAtLeast(0)
        return hadithList[dayIndex]
    }

    data class PrayerDisplay(
        val fajr: String = "٠٤:٥٢",
        val sunrise: String = "٠٦:١٧",
        val dhuhr: String = "١١:٣٤",
        val asr: String = "١٤:٢٥",
        val maghrib: String = "١٦:٤٩",
        val isha: String = "١٨:٠٨",
        val nextPrayerName: String = "الفجر",
        val remainingText: String = "مواقيت فلسطين الدقيقة"
    )

    fun toArabicDigits(input: String): String {
        val arabicChars = charArrayOf('٠', '١', '٢', '٣', '٤', '٥', '٦', '٧', '٨', '٩')
        val sb = StringBuilder()
        for (c in input) {
            if (c in '0'..'9') sb.append(arabicChars[c - '0'])
            else sb.append(c)
        }
        return sb.toString()
    }

    fun computeNextPrayer(p: PrayerDisplay, timeZoneId: String = "Asia/Hebron"): PrayerDisplay {
        val now = Calendar.getInstance(TimeZone.getTimeZone(timeZoneId))
        val nowMins = now.get(Calendar.HOUR_OF_DAY) * 60 + now.get(Calendar.MINUTE)
        fun parseMins(t: String): Int {
            val clean = t.replace('٠', '0').replace('١', '1').replace('٢', '2')
                .replace('٣', '3').replace('٤', '4').replace('٥', '5')
                .replace('٦', '6').replace('٧', '7').replace('٨', '8').replace('٩', '9')
            val parts = clean.split(":")
            return if (parts.size >= 2) (parts[0].toIntOrNull() ?: 0) * 60 + (parts[1].toIntOrNull() ?: 0) else 0
        }
        val list = listOf(
            "الفجر" to parseMins(p.fajr),
            "الشروق" to parseMins(p.sunrise),
            "الظهر" to parseMins(p.dhuhr),
            "العصر" to parseMins(p.asr),
            "المغرب" to parseMins(p.maghrib),
            "العشاء" to parseMins(p.isha)
        )
        val next = list.firstOrNull { it.second > nowMins } ?: ("الفجر" to (list.first().second + 1440))
        val diff = next.second - nowMins
        val h = diff / 60
        val m = diff % 60
                val rem = toArabicDigits("متبقي لصلاة ${next.first}: ${h}س و ${m}د")
        return p.copy(
            fajr = toArabicDigits(p.fajr),
            sunrise = toArabicDigits(p.sunrise),
            dhuhr = toArabicDigits(p.dhuhr),
            asr = toArabicDigits(p.asr),
            maghrib = toArabicDigits(p.maghrib),
            isha = toArabicDigits(p.isha),
            nextPrayerName = next.first,
            remainingText = rem
        )
    }

    fun getFormattedDates(timeZoneId: String = "Asia/Hebron"): Pair<String, String> {
        val tz = TimeZone.getTimeZone(timeZoneId)
        val localeAr = Locale("ar")
        val sdf = SimpleDateFormat("EEEE، d MMMM yyyy", localeAr).apply { timeZone = tz }
        val greg = sdf.format(Date())
        val hijriCal = IslamicCalendar().apply { timeZone = android.icu.util.TimeZone.getTimeZone(timeZoneId) }

        val hijriMonths = arrayOf(
            "محرم", "صفر", "ربيع الأول", "ربيع الآخر", "جمادى الأولى", "جمادى الآخرة",
            "رجب", "شعبان", "رمضان", "شوال", "ذو القعدة", "ذو الحجة"
        )
        val d = hijriCal.get(IslamicCalendar.DAY_OF_MONTH)
        val m = hijriMonths[hijriCal.get(IslamicCalendar.MONTH).coerceIn(0, 11)]
        val y = hijriCal.get(IslamicCalendar.YEAR)
        return Pair(toArabicDigits("$d $m $y هـ"), toArabicDigits(greg))
    }

    fun getDaysUntilRamadan(): Int {
        val hijri = IslamicCalendar()
        var days = 0
        while (hijri.get(IslamicCalendar.MONTH) != IslamicCalendar.RAMADAN && days < 360) {
            hijri.add(IslamicCalendar.DAY_OF_MONTH, 1)
            days++
        }
        return days
    }
}