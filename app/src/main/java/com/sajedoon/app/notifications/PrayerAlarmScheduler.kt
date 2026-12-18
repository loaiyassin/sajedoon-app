package com.sajedoon.app.notifications

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import com.sajedoon.app.R
import com.sajedoon.app.data.CalculationMethod
import com.sajedoon.app.data.PrayerTimeCalculator
import com.sajedoon.app.data.PrefsManager
import com.sajedoon.app.widget.SajedoonWidgetProvider
import java.util.Calendar
import java.util.TimeZone

object PrayerAlarmScheduler {
    fun scheduleTodayAndTomorrow(context: Context) {
        SajedoonWidgetProvider.updateAllWidgets(context)

        val prefs = PrefsManager(context)
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return

        cancelAll(context, alarmManager)
        if (!prefs.notificationsEnabled) return

        val method = CalculationMethod.entries[prefs.calcMethodIndex]
        val now = System.currentTimeMillis()
        val tz = TimeZone.getTimeZone(prefs.timezoneId)
        val preMinutes = prefs.preReminderMinutes

        var reqCode = 100
        var preReqCode = 200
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

                // Main Prayer Alarm
                if (prefs.adhanMode != PrefsManager.ADHAN_OFF && triggerAt > now + 5_000L) {
                    scheduleSingle(context, alarmManager, reqCode, triggerAt, name, isPre = false, preMin = 0)
                }

                // Optional Pre-Prayer Reminder
                if (preMinutes > 0) {
                    val preTrigger = triggerAt - preMinutes * 60_000L
                    if (preTrigger > now + 5_000L) {
                        scheduleSingle(
                            context, alarmManager, preReqCode, preTrigger, name, isPre = true, preMin = preMinutes
                        )
                    }
                }
                reqCode++
                preReqCode++
            }
        }
    }

    private fun scheduleSingle(
        context: Context,
        alarmManager: AlarmManager,
        reqCode: Int,
        triggerAt: Long,
        prayerName: String,
        isPre: Boolean,
        preMin: Int
    ) {
        val intent = Intent(context, PrayerAlarmReceiver::class.java).apply {
            putExtra("prayer_name", prayerName)
            putExtra("notif_id", reqCode)
            putExtra("is_pre_reminder", isPre)
            putExtra("pre_minutes", preMin)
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

    private fun cancelAll(context: Context, alarmManager: AlarmManager) {
        val ranges = listOf(100..115, 200..215)
        for (range in ranges) {
            for (reqCode in range) {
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
}
