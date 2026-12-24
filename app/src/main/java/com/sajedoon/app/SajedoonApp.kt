package com.sajedoon.app

import android.app.Application
import android.app.NotificationChannel
import android.app.NotificationManager
import android.media.AudioAttributes
import android.net.Uri
import android.os.Build
import androidx.appcompat.app.AppCompatDelegate
import androidx.core.os.LocaleListCompat
import com.sajedoon.app.data.PrefsManager

class SajedoonApp : Application() {
    override fun onCreate() {
        super.onCreate()
        val prefs = PrefsManager(this)
        val lang = prefs.language
        val currentLocales = AppCompatDelegate.getApplicationLocales()
        if (currentLocales.isEmpty || currentLocales[0]?.language != lang) {
            AppCompatDelegate.setApplicationLocales(LocaleListCompat.forLanguageTags(lang))
        }
        createNotificationChannels()
    }

    private fun createNotificationChannels() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val nm = getSystemService(NotificationManager::class.java) ?: return

            // 1. Standard system tone channel (for Pre-Prayer reminders & System Tone mode)
            val prayersChannel = NotificationChannel(
                CHANNEL_PRAYERS,
                getString(R.string.prayer_notif_channel),
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                enableVibration(true)
            }
            nm.createNotificationChannel(prayersChannel)

            // 2. Silent high-priority channel for AdhanPlayerService foreground notification
            //    (MediaPlayer handles the audio cleanly with Stop button; prevents OEM double-sound)
            val playbackChannel = NotificationChannel(
                CHANNEL_ADHAN_PLAYBACK,
                getString(R.string.prayer_notif_channel),
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                setSound(null, null)
                enableVibration(true)
            }
            nm.createNotificationChannel(playbackChannel)

            val alarmAudioAttrs = AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_ALARM)
                .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                .build()

            // 3. Fallback Takbir channel (system-played audio if an OEM blocks background FGS)
            val takbirUri = Uri.parse("android.resource://$packageName/${R.raw.takbir_makkah}")
            val takbirChannel = NotificationChannel(
                CHANNEL_ADHAN_TAKBIR_FALLBACK,
                getString(R.string.adhan_mode_takbir),
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                setSound(takbirUri, alarmAudioAttrs)
                enableVibration(true)
                setBypassDnd(true)
            }
            nm.createNotificationChannel(takbirChannel)

            // 4. Fallback Full Makkah Adhan channel (system-played audio if an OEM blocks background FGS)
            val fullAdhanUri = Uri.parse("android.resource://$packageName/${R.raw.adhan_makkah}")
            val fullAdhanChannel = NotificationChannel(
                CHANNEL_ADHAN_FULL_FALLBACK,
                getString(R.string.adhan_mode_full),
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                setSound(fullAdhanUri, alarmAudioAttrs)
                enableVibration(true)
                setBypassDnd(true)
            }
            nm.createNotificationChannel(fullAdhanChannel)
        }
    }

    companion object {
        const val CHANNEL_PRAYERS = "sajedoon_prayers_channel"
        const val CHANNEL_ADHAN_PLAYBACK = "sajedoon_adhan_playback_v2"
        const val CHANNEL_ADHAN_TAKBIR_FALLBACK = "sajedoon_takbir_fallback_v2"
        const val CHANNEL_ADHAN_FULL_FALLBACK = "sajedoon_adhan_full_fallback_v2"
    }
}
