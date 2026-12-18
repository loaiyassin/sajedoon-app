package com.sajedoon.app.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import android.widget.RemoteViews
import com.sajedoon.app.MainActivity
import com.sajedoon.app.R
import com.sajedoon.app.data.CalculationMethod
import com.sajedoon.app.data.PrayerTimeCalculator
import com.sajedoon.app.data.PrefsManager
import java.util.Calendar
import java.util.TimeZone

class SajedoonWidgetProvider : AppWidgetProvider() {

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray
    ) {
        for (widgetId in appWidgetIds) {
            updateSingleWidget(context, appWidgetManager, widgetId)
        }
    }

    override fun onAppWidgetOptionsChanged(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetId: Int,
        newOptions: Bundle
    ) {
        super.onAppWidgetOptionsChanged(context, appWidgetManager, appWidgetId, newOptions)
        updateSingleWidget(context, appWidgetManager, appWidgetId)
    }

    companion object {
        fun updateAllWidgets(context: Context) {
            val mgr = AppWidgetManager.getInstance(context)
            val component = ComponentName(context, SajedoonWidgetProvider::class.java)
            val ids = mgr.getAppWidgetIds(component)
            if (ids != null && ids.isNotEmpty()) {
                for (id in ids) {
                    updateSingleWidget(context, mgr, id)
                }
            }
        }

        private fun updateSingleWidget(
            context: Context,
            appWidgetManager: AppWidgetManager,
            widgetId: Int
        ) {
            val prefs = PrefsManager(context)
            val isAr = prefs.language == "ar"
            val tz = TimeZone.getTimeZone(prefs.timezoneId)
            val today = Calendar.getInstance(tz)
            val method = CalculationMethod.entries[prefs.calcMethodIndex]

            val times = PrayerTimeCalculator.calculateForCalendar(
                today, prefs.latitude, prefs.longitude, prefs.timezoneId, method, prefs.hanafiAsr
            )

            val labelFajr = if (isAr) "الفجر" else "Fajr"
            val labelDhuhr = if (isAr) "الظهر" else "Dhuhr"
            val labelAsr = if (isAr) "العصر" else "Asr"
            val labelMaghrib = if (isAr) "المغرب" else "Maghrib"
            val labelIsha = if (isAr) "العشاء" else "Isha"

            val items = listOf(
                labelFajr to times.fajr,
                labelDhuhr to times.dhuhr,
                labelAsr to times.asr,
                labelMaghrib to times.maghrib,
                labelIsha to times.isha
            )

            val now = System.currentTimeMillis()
            var nextName = labelFajr
            var nextHours = times.fajr
            var nextIdx = 0
            var found = false
            for (i in items.indices) {
                val (name, hrs) = items[i]
                if (PrayerTimeCalculator.hoursToEpochMillis(today, hrs, prefs.timezoneId) > now) {
                    nextName = name
                    nextHours = hrs
                    nextIdx = i
                    found = true
                    break
                }
            }
            if (!found) {
                val tomorrow = (today.clone() as Calendar).apply { add(Calendar.DAY_OF_YEAR, 1) }
                val tomTimes = PrayerTimeCalculator.calculateForCalendar(
                    tomorrow, prefs.latitude, prefs.longitude, prefs.timezoneId, method, prefs.hanafiAsr
                )
                nextName = labelFajr
                nextHours = tomTimes.fajr
                nextIdx = 0
            }

            val views = RemoteViews(context.packageName, R.layout.widget_sajedoon)
            views.setTextViewText(R.id.tvWidgetAppName, if (isAr) "ساجدون" else "Sajedoon")
            views.setTextViewText(R.id.tvWidgetCity, prefs.displayCityName(isAr))
            views.setTextViewText(
                R.id.tvWidgetHijri,
                PrayerTimeCalculator.hijriDateString(today, isAr)
            )
            views.setTextViewText(
                R.id.tvWidgetNextLabel,
                if (isAr) "الصلاة القادمة" else "Next Prayer"
            )
            views.setTextViewText(R.id.tvWidgetNextPrayer, nextName)
            views.setTextViewText(
                R.id.tvWidgetNextTime,
                PrayerTimeCalculator.formatTime(nextHours, isAr)
            )

            val viewIds = intArrayOf(
                R.id.tvWidgetFajr,
                R.id.tvWidgetDhuhr,
                R.id.tvWidgetAsr,
                R.id.tvWidgetMaghrib,
                R.id.tvWidgetIsha
            )
            val normalColor = Color.parseColor("#D8E8E6")
            val activeColor = Color.parseColor("#F0D78C")

            items.forEachIndexed { idx, (name, hrs) ->
                views.setTextViewText(
                    viewIds[idx],
                    "$name\n${PrayerTimeCalculator.formatTime(hrs, isAr)}"
                )
                views.setTextColor(viewIds[idx], if (idx == nextIdx) activeColor else normalColor)
            }

            val launchIntent = Intent(context, MainActivity::class.java)
            val pi = PendingIntent.getActivity(
                context, 501, launchIntent, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            views.setOnClickPendingIntent(R.id.widgetRoot, pi)

            appWidgetManager.updateAppWidget(widgetId, views)
        }
    }
}
