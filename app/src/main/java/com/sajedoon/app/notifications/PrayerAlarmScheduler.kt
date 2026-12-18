package com.sajedoon.app.notifications

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import com.sajedoon.app.R
import com.sajedoon.app.data.CalculationMethod
import com.sajedoon.app.data.PrayerTimeCalculator
import com.sajedoon.app.data.PrefsManager
import java.util.Calendar
import java.util.TimeZone

object PrayerAlarmScheduler {
    fun scheduleTodayAndTomorrow(context: Context) {
        val prefs = PrefsManager(context)
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return

        cancelAll(context, alarmManager)
        if (!prefs.notificationsEnabled) return

        val method = CalculationMethod.entries[prefs.calcMethodIndex]
        val now = System.currentTimeMillis()
        val tz = TimeZone.getTimeZone(prefs.timezoneId)

        var reqCode = 100
        for (dayOffset in 0..1) {
            val cal = Calendar.getInstance(tz).apply { add(Calendar.DAY_OF_YEAR, dayOffset) }
            val times = PrayerTimeCalculator.calculateForCalendar(
                cal, prefs.latitude, prefs.longitude, prefs.timezoneId, method, prefs.hanafiAsr
            )
            val entries = listOf(
                context.getString(R.string.prayer_fajr) to times.fajr,
                context.getString(R.string.prayer_dhuhr) to times.dhuhr,
                context.getString(R.string.prayer_asr) to times.asr,
                context.getString(R.string.prayer_maghrib) to times.maghrib,
                context.getString(R.string.prayer_isha) to times.isha
            )
            for ((name, hours) in entries) {
                val triggerAt = PrayerTimeCalculator.hoursToEpochMillis(cal, hours, prefs.timezoneId)
                if (triggerAt > now + 5_000L) {
                    val intent = Intent(context, PrayerAlarmReceiver::class.java).apply {
                        putExtra("prayer_name", name)
                        putExtra("notif_id", reqCode)
                    }
                    val pi = PendingIntent.getBroadcast(
                        context,
                        reqCode,
                        intent,
                        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                    )
                    try {
                        alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAt, pi)
                    } catch (_: SecurityException) {
                        alarmManager.set(AlarmManager.RTC_WAKEUP, triggerAt, pi)
                    }
                }
                reqCode++
            }
        }
    }

    private fun cancelAll(context: Context, alarmManager: AlarmManager) {
        for (reqCode in 100..115) {
            val intent = Intent(context, PrayerAlarmReceiver::class.java)
            val pi = PendingIntent.getBroadcast(
                context,
                reqCode,
                intent,
                PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE
            )
            if (pi != null) alarmManager.cancel(pi)
        }
    }
}
