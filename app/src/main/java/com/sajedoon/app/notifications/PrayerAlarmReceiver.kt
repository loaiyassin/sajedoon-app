package com.sajedoon.app.notifications

import android.Manifest
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.sajedoon.app.MainActivity
import com.sajedoon.app.R
import com.sajedoon.app.SajedoonApp
import com.sajedoon.app.data.PrefsManager

class PrayerAlarmReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val prayerName = intent.getStringExtra("prayer_name") ?: return
        val notifId = intent.getIntExtra("notif_id", 101)
        val isPreReminder = intent.getBooleanExtra("is_pre_reminder", false)
        val preMinutes = intent.getIntExtra("pre_minutes", 10)
        val prefs = PrefsManager(context)

        if (!prefs.notificationsEnabled) return

        if (isPreReminder) {
            showSimpleNotification(
                context,
                notifId,
                context.getString(R.string.pre_reminder_notif_title, preMinutes, prayerName),
                context.getString(R.string.pre_reminder_notif_body)
            )
            return
        }

        when (prefs.adhanMode) {
            PrefsManager.ADHAN_TAKBIR, PrefsManager.ADHAN_FULL -> {
                AdhanPlayerService.startPlayback(context, prefs.adhanMode, prayerName, isTest = false)
            }
            PrefsManager.ADHAN_TONE -> {
                showSimpleNotification(
                    context,
                    notifId,
                    context.getString(R.string.prayer_notif_title, prayerName),
                    context.getString(R.string.prayer_notif_body)
                )
            }
            else -> Unit
        }

        PrayerAlarmScheduler.scheduleTodayAndTomorrow(context)
    }

    private fun showSimpleNotification(context: Context, notifId: Int, title: String, body: String) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            if (ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS)
                != PackageManager.PERMISSION_GRANTED
            ) return
        }

        val openIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val pi = PendingIntent.getActivity(
            context, notifId, openIntent, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(context, SajedoonApp.CHANNEL_PRAYERS)
            .setSmallIcon(R.drawable.ic_prayer)
            .setContentTitle(title)
            .setContentText(body)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .setContentIntent(pi)
            .build()

        NotificationManagerCompat.from(context).notify(notifId, notification)
    }
}
