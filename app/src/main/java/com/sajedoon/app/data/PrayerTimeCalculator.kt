package com.sajedoon.app.data

import java.util.Calendar
import java.util.TimeZone
import kotlin.math.*

enum class CalculationMethod(
    val nameAr: String,
    val nameEn: String,
    val fajrAngle: Double,
    val ishaAngle: Double,
    val ishaFixedMinutes: Int? = null
) {
    MWL("رابطة العالم الإسلامي", "Muslim World League", 18.0, 17.0),
    UMM_AL_QURA("أم القرى (مكة المكرمة)", "Umm al-Qura (Makkah)", 18.5, 0.0, 90),
    EGYPT("الهيئة المصرية العامة للمساحة", "Egyptian General Authority", 19.5, 17.5),
    DUBAI("دبي / الإمارات", "Dubai / UAE", 18.2, 18.2),
    QATAR("قطر", "Qatar", 18.0, 0.0, 90),
    KARACHI("جامعة العلوم الإسلامية (كراتشي)", "Karachi (Islamic Sciences)", 18.0, 18.0),
    ISNA("الجمعية الإسلامية لأمريكا الشمالية", "ISNA (North America)", 15.0, 15.0)
}

data class PrayerTimesDay(
    val fajr: Double,
    val sunrise: Double,
    val dhuhr: Double,
    val asr: Double,
    val maghrib: Double,
    val isha: Double
)

object PrayerTimeCalculator {
    private const val KAABA_LAT = 21.422487
    private const val KAABA_LON = 39.826206

    fun calculate(
        year: Int,
        month: Int, // 1..12
        day: Int,
        lat: Double,
        lon: Double,
        tzOffsetHours: Double,
        method: CalculationMethod,
        hanafiAsr: Boolean
    ): PrayerTimesDay {
        val jd = julianDate(year, month, day) - lon / (15.0 * 24.0)
        val (decl, eqt) = sunPosition(jd + 0.5)

        val dhuhr = fixHour(12.0 + tzOffsetHours - lon / 15.0 - eqt)
        val sunrise = dhuhr - hourAngle(0.833, lat, decl)
        val maghrib = dhuhr + hourAngle(0.833, lat, decl)

        val (declFajr, eqtFajr) = sunPosition(jd + 5.0 / 24.0)
        val dhuhrFajr = fixHour(12.0 + tzOffsetHours - lon / 15.0 - eqtFajr)
        val fajr = dhuhrFajr - hourAngle(method.fajrAngle, lat, declFajr)

        val asrFactor = if (hanafiAsr) 2.0 else 1.0
        val asrAngle = -Math.toDegrees(atan(1.0 / (asrFactor + tan(Math.toRadians(abs(lat - decl))))))
        val asr = dhuhr + hourAngle(asrAngle, lat, decl)

        val isha = if (method.ishaFixedMinutes != null) {
            maghrib + method.ishaFixedMinutes / 60.0
        } else {
            val (declIsha, eqtIsha) = sunPosition(jd + 18.0 / 24.0)
            val dhuhrIsha = fixHour(12.0 + tzOffsetHours - lon / 15.0 - eqtIsha)
            dhuhrIsha + hourAngle(method.ishaAngle, lat, declIsha)
        }

        return PrayerTimesDay(
            fajr = fixHour(fajr),
            sunrise = fixHour(sunrise),
            dhuhr = fixHour(dhuhr),
            asr = fixHour(asr),
            maghrib = fixHour(maghrib),
            isha = fixHour(isha)
        )
    }

    fun calculateForCalendar(
        cal: Calendar,
        lat: Double,
        lon: Double,
        tzId: String,
        method: CalculationMethod,
        hanafiAsr: Boolean
    ): PrayerTimesDay {
        val tz = TimeZone.getTimeZone(tzId)
        val offsetHours = tz.getOffset(cal.timeInMillis) / 3600000.0
        return calculate(
            year = cal.get(Calendar.YEAR),
            month = cal.get(Calendar.MONTH) + 1,
            day = cal.get(Calendar.DAY_OF_MONTH),
            lat = lat,
            lon = lon,
            tzOffsetHours = offsetHours,
            method = method,
            hanafiAsr = hanafiAsr
        )
    }

    fun formatTime(hours: Double, isArabic: Boolean): String {
        val totalMinutes = round(fixHour(hours) * 60.0).toInt() % (24 * 60)
        val h24 = totalMinutes / 60
        val m = totalMinutes % 60
        val isPm = h24 >= 12
        val h12 = when {
            h24 == 0 -> 12
            h24 > 12 -> h24 - 12
            else -> h24
        }
        val suffix = if (isArabic) (if (isPm) "م" else "ص") else (if (isPm) "PM" else "AM")
        return String.format(java.util.Locale.US, "%02d:%02d %s", h12, m, suffix)
    }

    fun hoursToEpochMillis(cal: Calendar, hours: Double, tzId: String): Long {
        val c = Calendar.getInstance(TimeZone.getTimeZone(tzId))
        c.set(Calendar.YEAR, cal.get(Calendar.YEAR))
        c.set(Calendar.MONTH, cal.get(Calendar.MONTH))
        c.set(Calendar.DAY_OF_MONTH, cal.get(Calendar.DAY_OF_MONTH))
        val totalSeconds = round(fixHour(hours) * 3600.0).toInt()
        c.set(Calendar.HOUR_OF_DAY, (totalSeconds / 3600) % 24)
        c.set(Calendar.MINUTE, (totalSeconds % 3600) / 60)
        c.set(Calendar.SECOND, totalSeconds % 60)
        c.set(Calendar.MILLISECOND, 0)
        return c.timeInMillis
    }

    fun qiblaBearing(lat: Double, lon: Double): Double {
        val phi1 = Math.toRadians(lat)
        val phi2 = Math.toRadians(KAABA_LAT)
        val dLon = Math.toRadians(KAABA_LON - lon)
        val y = sin(dLon) * cos(phi2)
        val x = cos(phi1) * sin(phi2) - sin(phi1) * cos(phi2) * cos(dLon)
        return (Math.toDegrees(atan2(y, x)) + 360.0) % 360.0
    }

    fun distanceToKaabaKm(lat: Double, lon: Double): Int {
        val r = 6371.0
        val dLat = Math.toRadians(KAABA_LAT - lat)
        val dLon = Math.toRadians(KAABA_LON - lon)
        val a = sin(dLat / 2).pow(2) +
            cos(Math.toRadians(lat)) * cos(Math.toRadians(KAABA_LAT)) * sin(dLon / 2).pow(2)
        val c = 2 * atan2(sqrt(a), sqrt(1 - a))
        return round(r * c).toInt()
    }

    fun hijriDateString(cal: Calendar, isArabic: Boolean): String {
        val y = cal.get(Calendar.YEAR)
        val m = cal.get(Calendar.MONTH) + 1
        val d = cal.get(Calendar.DAY_OF_MONTH)
        val jd = gregorianToJdInt(y, m, d)
        var l = jd - 1948440 + 10632
        val n = (l - 1) / 10631
        l = l - 10631 * n + 354
        val j = ((10985 - l) / 5316) * ((50 * l) / 17719) + (l / 5670) * ((43 * l) / 15238)
        l = l - ((30 - j) / 15) * ((17719 * j) / 50) - (j / 16) * ((15238 * j) / 43) + 29
        val hMonth = (24 * l) / 709
        val hDay = l - (709 * hMonth) / 24
        val hYear = 30 * n + j - 30

        val monthsAr = arrayOf(
            "محرم", "صفر", "ربيع الأول", "ربيع الآخر",
            "جمادى الأولى", "جمادى الآخرة", "رجب", "شعبان",
            "رمضان", "شوال", "ذو القعدة", "ذو الحجة"
        )
        val monthsEn = arrayOf(
            "Muharram", "Safar", "Rabi' al-Awwal", "Rabi' al-Thani",
            "Jumada al-Ula", "Jumada al-Akhirah", "Rajab", "Sha'ban",
            "Ramadan", "Shawwal", "Dhu al-Qi'dah", "Dhu al-Hijjah"
        )
        val mIdx = (hMonth - 1).coerceIn(0, 11)
        return if (isArabic) {
            "$hDay ${monthsAr[mIdx]} $hYear هـ"
        } else {
            "$hDay ${monthsEn[mIdx]} $hYear AH"
        }
    }

    private fun gregorianToJdInt(year: Int, month: Int, day: Int): Int {
        var y = year
        var m = month
        if (m <= 2) {
            y -= 1
            m += 12
        }
        val a = y / 100
        val b = 2 - a + a / 4
        return floor(365.25 * (y + 4716)).toInt() + floor(30.6001 * (m + 1)).toInt() + day + b - 1524
    }

    private fun julianDate(year: Int, month: Int, day: Int): Double {
        var y = year
        var m = month
        if (m <= 2) {
            y -= 1
            m += 12
        }
        val a = floor(y / 100.0)
        val b = 2.0 - a + floor(a / 4.0)
        return floor(365.25 * (y + 4716)) + floor(30.6001 * (m + 1)) + day + b - 1524.5
    }

    private fun sunPosition(jd: Double): Pair<Double, Double> {
        val d = jd - 2451545.0
        val g = fixAngle(357.529 + 0.98560028 * d)
        val q = fixAngle(280.459 + 0.98564736 * d)
        val l = fixAngle(q + 1.915 * sin(Math.toRadians(g)) + 0.020 * sin(Math.toRadians(2 * g)))
        val e = 23.439 - 0.00000036 * d
        val ra = Math.toDegrees(atan2(cos(Math.toRadians(e)) * sin(Math.toRadians(l)), cos(Math.toRadians(l)))) / 15.0
        val decl = Math.toDegrees(asin(sin(Math.toRadians(e)) * sin(Math.toRadians(l))))
        val eqt = q / 15.0 - fixHour(ra)
        return Pair(decl, eqt)
    }

    private fun hourAngle(angle: Double, lat: Double, decl: Double): Double {
        val latRad = Math.toRadians(lat)
        val declRad = Math.toRadians(decl)
        val cosH = (-sin(Math.toRadians(angle)) - sin(latRad) * sin(declRad)) /
            (cos(latRad) * cos(declRad))
        val clamped = cosH.coerceIn(-1.0, 1.0)
        return Math.toDegrees(acos(clamped)) / 15.0
    }

    private fun fixAngle(a: Double): Double {
        var x = a - 360.0 * floor(a / 360.0)
        if (x < 0) x += 360.0
        return x
    }

    private fun fixHour(h: Double): Double {
        var x = h - 24.0 * floor(h / 24.0)
        if (x < 0) x += 24.0
        return x
    }
}
