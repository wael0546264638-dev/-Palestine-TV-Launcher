package com.palestine.tvlauncher.data

import java.util.Calendar
import java.util.TimeZone
import kotlin.math.acos
import kotlin.math.asin
import kotlin.math.atan
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.sin
import kotlin.math.tan

/**
 * PrayerMath — حساب فلكي محلي دقيق لمواقيت الصلاة (الاعتماد الدائم في غياب الشبكة).
 * مبني على الخوارزمية الفلكية القياسية (PrayTimes) ويعيد الأوقات بصيغة HH:MM.
 */
object PrayerMath {

    private const val DTR = Math.PI / 180.0
    private const val RISE_SET_ANGLE = 0.833
    // تقويم أم القرى (method=4): الفجر 18.5° والعشاء 90 دقيقة بعد المغرب
    private const val FAJR_ANGLE = 18.5
    private const val ISHA_MINUTES_AFTER_MAGHRIB = 90.0
    private const val ASR_FACTOR = 1.0

    fun compute(lat: Double, lon: Double, timeZoneId: String = "Asia/Hebron"): Map<String, String> =
        computeForOffset(lat, lon, timeZoneId, 0)

    // حساب مواقيت يوم قادم (dayOffset=0 اليوم، 1 غداً، ... حتى 6) لدعم جدول الأيام السبعة القادمة
    fun computeForOffset(lat: Double, lon: Double, timeZoneId: String, dayOffset: Int): Map<String, String> {
        return try {
            val tz = TimeZone.getTimeZone(timeZoneId)
            val cal = Calendar.getInstance(tz)
            if (dayOffset != 0) cal.add(Calendar.DAY_OF_MONTH, dayOffset)
            val jd = julianDate(cal)
            val offsetHours = tz.getOffset(cal.timeInMillis) / 3_600_000.0

            val noon = midDay(jd)
            val fajr = sunAngleTime(jd, lat, FAJR_ANGLE, ccw = true)
            val sunrise = sunAngleTime(jd, lat, RISE_SET_ANGLE, ccw = true)
            val asr = asrTime(jd, lat)
            val maghrib = sunAngleTime(jd, lat, RISE_SET_ANGLE, ccw = false)
            val isha = maghrib + ISHA_MINUTES_AFTER_MAGHRIB / 60.0

            linkedMapOf(
                "Fajr" to fmt(fajr + offsetHours - lon / 15.0),
                "Sunrise" to fmt(sunrise + offsetHours - lon / 15.0),
                "Dhuhr" to fmt(noon + offsetHours - lon / 15.0),
                "Asr" to fmt(asr + offsetHours - lon / 15.0),
                "Maghrib" to fmt(maghrib + offsetHours - lon / 15.0),
                "Isha" to fmt(isha + offsetHours - lon / 15.0)
            )
        } catch (_: Exception) {
            linkedMapOf(
                "Fajr" to "05:00",
                "Sunrise" to "06:30",
                "Dhuhr" to "12:00",
                "Asr" to "15:30",
                "Maghrib" to "18:00",
                "Isha" to "19:30"
            )
        }
    }

    private fun julianDate(cal: Calendar): Double {
        var year = cal.get(Calendar.YEAR)
        var month = cal.get(Calendar.MONTH) + 1
        val day = cal.get(Calendar.DAY_OF_MONTH).toDouble()
        if (month <= 2) {
            year -= 1
            month += 12
        }
        val a = floor(year / 100.0)
        val b = 2.0 - a + floor(a / 4.0)
        return floor(365.25 * (year + 4716)) + floor(30.6001 * (month + 1)) + day + b - 1524.5
    }

    private data class SunPos(val declination: Double, val equation: Double)

    private fun sunPosition(jd: Double): SunPos {
        val d = jd - 2451545.0
        val g = fixAngle(357.529 + 0.98560028 * d)
        val q = fixAngle(280.459 + 0.98564736 * d)
        val l = fixAngle(q + 1.915 * sin(g * DTR) + 0.020 * sin(2.0 * g * DTR))
        val e = 23.439 - 0.00000036 * d
        val ra = atan2(cos(e * DTR) * sin(l * DTR), cos(l * DTR)) / DTR
        val eqt = q / 15.0 - ra / 15.0
        val decl = asin(sin(e * DTR) * sin(l * DTR)) / DTR
        return SunPos(declination = decl, equation = eqt)
    }

    private fun midDay(jd: Double): Double {
        val eqt = sunPosition(jd).equation
        return fixHour(12.0 - eqt)
    }

    private fun sunAngleTime(jd: Double, lat: Double, angle: Double, ccw: Boolean): Double {
        val decl = sunPosition(jd).declination
        val noon = midDay(jd)
        val cosArg = (sin(angle * DTR) - sin(decl * DTR) * sin(lat * DTR)) /
                (cos(decl * DTR) * cos(lat * DTR))
        val t = acos(cosArg.coerceIn(-1.0, 1.0)) / DTR / 15.0
        return noon + (if (ccw) -t else t)
    }

    private fun asrTime(jd: Double, lat: Double): Double {
        val decl = sunPosition(jd).declination
        val angle = -arccot(ASR_FACTOR + tan((lat - decl) * DTR)) / DTR
        return sunAngleTime(jd, lat, angle, ccw = false)
    }

    private fun arccot(x: Double): Double = atan(1.0 / x)

    private fun fixAngle(a: Double): Double = fix(a, 360.0)

    private fun fixHour(a: Double): Double = fix(a, 24.0)

    private fun fix(a: Double, b: Double): Double {
        var r = a - b * floor(a / b)
        if (r < 0) r += b
        return r
    }

    private fun fmt(hours: Double): String {
        var total = Math.round(hours * 60.0).toInt()
        total = ((total % 1440) + 1440) % 1440
        val h = total / 60
        val m = total % 60
        return "%02d:%02d".format(h, m)
    }
}