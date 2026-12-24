package com.sajedoon.app.notifications

import android.Manifest
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.PowerManager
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

        // Hold a brief WakeLock during receiver execution / service handoff so Doze doesn't interrupt playback
        val pm = context.getSystemService(Context.POWER_SERVICE) as? PowerManager
        val handoffWakeLock = try {
            pm?.newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "sajedoon:alarm_handoff")?.apply {
                setReferenceCounted(false)
                acquire(15_000L)
            }
        } catch (_: Exception) {
            null
        }

        try {
            if (isPreReminder) {
                showNotification(
                    context = context,
                    channelId = SajedoonApp.CHANNEL_PRAYERS,
                    notifId = notifId,
                    title = context.getString(R.string.pre_reminder_notif_title, preMinutes, prayerName),
                    body = context.getString(R.string.pre_reminder_notif_body)
                )
                return
            }

            when (prefs.adhanMode) {
                PrefsManager.ADHAN_TAKBIR, PrefsManager.ADHAN_FULL -> {
                    val started = AdhanPlayerService.startPlayback(
                        context,
                        prefs.adhanMode,
                        prayerName,
                        isTest = false
                    )
                    if (!started) {
                        // Bulletproof fallback: if OS/OEM blocked background FGS, post a notification
                        // on a custom-sound NotificationChannel played directly by Android SystemUI.
                        val fallbackChannel = if (prefs.adhanMode == PrefsManager.ADHAN_FULL) {
                            SajedoonApp.CHANNEL_ADHAN_FULL_FALLBACK
                        } else {
                            SajedoonApp.CHANNEL_ADHAN_TAKBIR_FALLBACK
                        }
                        val rawRes = if (prefs.adhanMode == PrefsManager.ADHAN_FULL) {
                            R.raw.adhan_makkah
                        } else {
                            R.raw.takbir_makkah
                        }
                        showNotification(
                            context = context,
                            channelId = fallbackChannel,
                            notifId = notifId,
                            title = context.getString(R.string.prayer_notif_title, prayerName),
                            body = context.getString(R.string.prayer_notif_body),
                            legacySoundUri = Uri.parse("android.resource://${context.packageName}/$rawRes")
                        )
                    }
                }
                PrefsManager.ADHAN_TONE -> {
                    showNotification(
                        context = context,
                        channelId = SajedoonApp.CHANNEL_PRAYERS,
                        notifId = notifId,
                        title = context.getString(R.string.prayer_notif_title, prayerName),
                        body = context.getString(R.string.prayer_notif_body)
                    )
                }
                else -> Unit
            }

            PrayerAlarmScheduler.scheduleTodayAndTomorrow(context)
        } finally {
            // Keep handoff wake lock alive briefly for startForegroundService if launched;
            // otherwise release immediately. For safety, release after short timeout automatically if kept,
            // or release now if not starting service.
            if (isPreReminder || prefs.adhanMode == PrefsManager.ADHAN_TONE || prefs.adhanMode == PrefsManager.ADHAN_OFF) {
                try {
                    handoffWakeLock?.let { if (it.isHeld) it.release() }
                } catch (_: Exception) {
                }
            }
        }
    }

    private fun showNotification(
        context: Context,
        channelId: String,
        notifId: Int,
        title: String,
        body: String,
        legacySoundUri: Uri? = null
    ) {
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

        val builder = NotificationCompat.Builder(context, channelId)
            .setSmallIcon(R.drawable.ic_prayer)
            .setContentTitle(title)
            .setContentText(body)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_ALARM)
            .setAutoCancel(true)
            .setContentIntent(pi)

        if (legacySoundUri != null && Build.VERSION.SDK_INT < Build.VERSION_CODES.O) {
            builder.setSound(legacySoundUri)
        }

        NotificationManagerCompat.from(context).notify(notifId, builder.build())
    }
}
