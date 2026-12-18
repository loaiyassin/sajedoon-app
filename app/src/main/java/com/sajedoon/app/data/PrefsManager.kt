package com.sajedoon.app.data

import android.content.Context
import android.content.SharedPreferences
import com.sajedoon.app.R

class PrefsManager(context: Context) {
    private val prefs: SharedPreferences =
        context.getSharedPreferences("sajedoon_prefs", Context.MODE_PRIVATE)

    var language: String
        get() = prefs.getString("language", "ar") ?: "ar"
        set(value) = prefs.edit().putString("language", value).apply()

    var backgroundIndex: Int
        get() = prefs.getInt("bg_index", 0).coerceIn(0, BACKGROUNDS.lastIndex)
        set(value) = prefs.edit().putInt("bg_index", value.coerceIn(0, BACKGROUNDS.lastIndex)).apply()

    var cityId: String
        get() = prefs.getString("city_id", "khartoum") ?: "khartoum"
        set(value) = prefs.edit().putString("city_id", value).apply()

    var customCityNameAr: String
        get() = prefs.getString("custom_city_ar", "الخرطوم، السودان") ?: "الخرطوم، السودان"
        set(value) = prefs.edit().putString("custom_city_ar", value).apply()

    var customCityNameEn: String
        get() = prefs.getString("custom_city_en", "Khartoum, Sudan") ?: "Khartoum, Sudan"
        set(value) = prefs.edit().putString("custom_city_en", value).apply()

    var latitude: Double
        get() = java.lang.Double.longBitsToDouble(
            prefs.getLong("lat_bits", java.lang.Double.doubleToRawLongBits(15.5007))
        )
        set(value) = prefs.edit().putLong("lat_bits", java.lang.Double.doubleToRawLongBits(value)).apply()

    var longitude: Double
        get() = java.lang.Double.longBitsToDouble(
            prefs.getLong("lon_bits", java.lang.Double.doubleToRawLongBits(32.5599))
        )
        set(value) = prefs.edit().putLong("lon_bits", java.lang.Double.doubleToRawLongBits(value)).apply()

    var timezoneId: String
        get() = prefs.getString("tz_id", "Africa/Khartoum") ?: "Africa/Khartoum"
        set(value) = prefs.edit().putString("tz_id", value).apply()

    var calcMethodIndex: Int
        get() = prefs.getInt("calc_method", 0).coerceIn(0, CalculationMethod.entries.lastIndex)
        set(value) = prefs.edit().putInt("calc_method", value).apply()

    var hasManuallySetCalcMethod: Boolean
        get() = prefs.getBoolean("manual_calc_method", false)
        set(value) = prefs.edit().putBoolean("manual_calc_method", value).apply()

    var hanafiAsr: Boolean
        get() = prefs.getBoolean("hanafi_asr", false)
        set(value) = prefs.edit().putBoolean("hanafi_asr", value).apply()

    var notificationsEnabled: Boolean
        get() = prefs.getBoolean("notifications_enabled", true)
        set(value) = prefs.edit().putBoolean("notifications_enabled", value).apply()

    /**
     * 0 = Takbir only (default, recommended)
     * 1 = Full Makkah Adhan
     * 2 = System notification tone
     * 3 = Silent / Off
     */
    var adhanMode: Int
        get() = prefs.getInt("adhan_mode", ADHAN_TAKBIR).coerceIn(0, 3)
        set(value) = prefs.edit().putInt("adhan_mode", value.coerceIn(0, 3)).apply()

    /** 0 = off, 10 = 10 min before, 15 = 15 min before */
    var preReminderMinutes: Int
        get() = prefs.getInt("pre_reminder_min", 0)
        set(value) = prefs.edit().putInt("pre_reminder_min", value).apply()

    var hasAttemptedAutoGps: Boolean
        get() = prefs.getBoolean("attempted_auto_gps", false)
        set(value) = prefs.edit().putBoolean("attempted_auto_gps", value).apply()

    var dhikrFontSizeSp: Int
        get() = prefs.getInt("dhikr_font_sp", 20).coerceIn(15, 28)
        set(value) = prefs.edit().putInt("dhikr_font_sp", value.coerceIn(15, 28)).apply()

    var lastQuranPage: Int
        get() = prefs.getInt("quran_last_page", 3) // Default: Al-Fatiha (index 3 = page 4)
        set(value) = prefs.edit().putInt("quran_last_page", value).apply()

    var quranBookmarkPage: Int
        get() = prefs.getInt("quran_bookmark_page", -1)
        set(value) = prefs.edit().putInt("quran_bookmark_page", value).apply()

    var quranNightMode: Boolean
        get() = prefs.getBoolean("quran_night_mode", false)
        set(value) = prefs.edit().putBoolean("quran_night_mode", value).apply()

    var tasbihCount: Int
        get() = prefs.getInt("tasbih_count", 0)
        set(value) = prefs.edit().putInt("tasbih_count", value).apply()

    var tasbihTotal: Int
        get() = prefs.getInt("tasbih_total", 0)
        set(value) = prefs.edit().putInt("tasbih_total", value).apply()

    var tasbihPhraseIndex: Int
        get() = prefs.getInt("tasbih_phrase_idx", 0)
        set(value) = prefs.edit().putInt("tasbih_phrase_idx", value).apply()

    fun currentBackgroundDrawable(): Int = BACKGROUNDS[backgroundIndex]

    fun displayCityName(isArabic: Boolean): String =
        if (isArabic) customCityNameAr else customCityNameEn

    fun selectCity(city: CityInfo) {
        cityId = city.id
        customCityNameAr = city.nameAr
        customCityNameEn = city.nameEn
        latitude = city.lat
        longitude = city.lon
        timezoneId = city.tzId
    }

    companion object {
        const val ADHAN_TAKBIR = 0
        const val ADHAN_FULL = 1
        const val ADHAN_TONE = 2
        const val ADHAN_OFF = 3

        val BACKGROUNDS = listOf(
            R.drawable.bg_mosque_1,
            R.drawable.bg_mosque_2,
            R.drawable.bg_mosque_3,
            R.drawable.bg_mosque_4,
            R.drawable.bg_mosque_5
        )
    }
}
