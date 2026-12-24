package com.sajedoon.app.notifications

import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.media.AudioAttributes
import android.media.AudioFocusRequest
import android.media.AudioManager
import android.media.MediaPlayer
import android.os.Build
import android.os.IBinder
import android.os.PowerManager
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.sajedoon.app.MainActivity
import com.sajedoon.app.R
import com.sajedoon.app.SajedoonApp
import com.sajedoon.app.data.PrefsManager

class AdhanPlayerService : Service() {

    private var mediaPlayer: MediaPlayer? = null
    private var wakeLock: PowerManager.WakeLock? = null
    private var audioFocusRequest: AudioFocusRequest? = null

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_STOP -> {
                stopPlaybackAndSelf()
                return START_NOT_STICKY
            }
            ACTION_PLAY -> {
                val mode = intent.getIntExtra(EXTRA_MODE, PrefsManager.ADHAN_TAKBIR)
                val prayerName = intent.getStringExtra(EXTRA_PRAYER_NAME) ?: ""
                val isTest = intent.getBooleanExtra(EXTRA_IS_TEST, false)
                playAdhan(mode, prayerName, isTest)
            }
            else -> {
                stopPlaybackAndSelf()
            }
        }
        return START_NOT_STICKY
    }

    private fun playAdhan(mode: Int, prayerName: String, isTest: Boolean) {
        releasePlayer()
        acquireWakeLock()

        val rawRes = when (mode) {
            PrefsManager.ADHAN_FULL -> R.raw.adhan_makkah
            else -> R.raw.takbir_makkah
        }

        val title = if (isTest || prayerName.isBlank()) {
            getString(R.string.app_name)
        } else {
            getString(R.string.prayer_notif_title, prayerName)
        }

        val openIntent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val openPi = PendingIntent.getActivity(
            this, 401, openIntent, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val stopIntent = Intent(this, AdhanPlayerService::class.java).apply {
            action = ACTION_STOP
        }
        val stopPi = PendingIntent.getService(
            this, 402, stopIntent, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(this, SajedoonApp.CHANNEL_ADHAN_PLAYBACK)
            .setSmallIcon(R.drawable.ic_prayer)
            .setContentTitle(title)
            .setContentText(getString(R.string.adhan_playing_body))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_ALARM)
            .setSilent(true)
            .setAutoCancel(true)
            .setContentIntent(openPi)
            .setDeleteIntent(stopPi)
            .addAction(0, getString(R.string.adhan_stop_btn), stopPi)
            .build()

        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                startForeground(
                    NOTIF_ID,
                    notification,
                    ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK
                )
            } else {
                startForeground(NOTIF_ID, notification)
            }
        } catch (_: Exception) {
            try {
                NotificationManagerCompat.from(this).notify(NOTIF_ID, notification)
            } catch (_: SecurityException) {
            }
        }

        try {
            val afd = resources.openRawResourceFd(rawRes) ?: run {
                stopPlaybackAndSelf()
                return
            }

            val audioManager = getSystemService(Context.AUDIO_SERVICE) as? AudioManager
            val alarmVol = audioManager?.getStreamVolume(AudioManager.STREAM_ALARM) ?: 1
            val mediaVol = audioManager?.getStreamVolume(AudioManager.STREAM_MUSIC) ?: 0
            // Use USAGE_ALARM so Adhan plays clearly on the speaker even if Notification volume
            // is low or Bluetooth is connected; fall back to USAGE_MEDIA if Alarm volume is 0.
            val usage = if (alarmVol == 0 && mediaVol > 0) {
                AudioAttributes.USAGE_MEDIA
            } else {
                AudioAttributes.USAGE_ALARM
            }

            val audioAttrs = AudioAttributes.Builder()
                .setUsage(usage)
                .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                .build()

            requestAudioFocus(audioManager, audioAttrs)

            val mp = MediaPlayer()
            mp.setWakeMode(applicationContext, PowerManager.PARTIAL_WAKE_LOCK)
            mp.setAudioAttributes(audioAttrs)
            mp.setDataSource(afd.fileDescriptor, afd.startOffset, afd.length)
            afd.close()
            mp.setOnCompletionListener {
                stopPlaybackAndSelf()
            }
            mp.setOnErrorListener { _, _, _ ->
                stopPlaybackAndSelf()
                true
            }
            mp.prepare()
            mp.start()
            mediaPlayer = mp
        } catch (_: Exception) {
            stopPlaybackAndSelf()
        }
    }

    private fun acquireWakeLock() {
        releaseWakeLock()
        try {
            val pm = getSystemService(Context.POWER_SERVICE) as? PowerManager ?: return
            wakeLock = pm.newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "sajedoon:adhan_playback").apply {
                setReferenceCounted(false)
                // Bounded timeout (4 minutes max) so WakeLock can never leak
                acquire(4 * 60 * 1000L)
            }
        } catch (_: Exception) {
        }
    }

    private fun releaseWakeLock() {
        try {
            wakeLock?.let { if (it.isHeld) it.release() }
        } catch (_: Exception) {
        }
        wakeLock = null
    }

    private fun requestAudioFocus(audioManager: AudioManager?, attrs: AudioAttributes) {
        if (audioManager == null) return
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                val req = AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN_TRANSIENT_MAY_DUCK)
                    .setAudioAttributes(attrs)
                    .setAcceptsDelayedFocusGain(false)
                    .build()
                audioFocusRequest = req
                audioManager.requestAudioFocus(req)
            } else {
                @Suppress("DEPRECATION")
                audioManager.requestAudioFocus(
                    null,
                    AudioManager.STREAM_ALARM,
                    AudioManager.AUDIOFOCUS_GAIN_TRANSIENT_MAY_DUCK
                )
            }
        } catch (_: Exception) {
        }
    }

    private fun abandonAudioFocus() {
        val audioManager = getSystemService(Context.AUDIO_SERVICE) as? AudioManager ?: return
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                audioFocusRequest?.let { audioManager.abandonAudioFocusRequest(it) }
                audioFocusRequest = null
            } else {
                @Suppress("DEPRECATION")
                audioManager.abandonAudioFocus(null)
            }
        } catch (_: Exception) {
        }
    }

    private fun releasePlayer() {
        mediaPlayer?.let { mp ->
            try {
                if (mp.isPlaying) mp.stop()
            } catch (_: Exception) {
            }
            try {
                mp.release()
            } catch (_: Exception) {
            }
        }
        mediaPlayer = null
        abandonAudioFocus()
        releaseWakeLock()
    }

    private fun stopPlaybackAndSelf() {
        releasePlayer()
        try {
            stopForeground(STOP_FOREGROUND_REMOVE)
        } catch (_: Exception) {
        }
        try {
            NotificationManagerCompat.from(this).cancel(NOTIF_ID)
        } catch (_: Exception) {
        }
        stopSelf()
    }

    override fun onDestroy() {
        releasePlayer()
        super.onDestroy()
    }

    companion object {
        const val ACTION_PLAY = "com.sajedoon.app.action.PLAY_ADHAN"
        const val ACTION_STOP = "com.sajedoon.app.action.STOP_ADHAN"
        const val EXTRA_MODE = "extra_mode"
        const val EXTRA_PRAYER_NAME = "extra_prayer_name"
        const val EXTRA_IS_TEST = "extra_is_test"
        private const val NOTIF_ID = 909

        /**
         * Attempts to start AdhanPlayerService. Returns true if started cleanly,
         * or false if the OS/OEM blocked background service launch (caller should fall back
         * to posting a NotificationChannel sound alert).
         */
        fun startPlayback(
            context: Context,
            mode: Int,
            prayerName: String,
            isTest: Boolean = false
        ): Boolean {
            val intent = Intent(context, AdhanPlayerService::class.java).apply {
                action = ACTION_PLAY
                putExtra(EXTRA_MODE, mode)
                putExtra(EXTRA_PRAYER_NAME, prayerName)
                putExtra(EXTRA_IS_TEST, isTest)
            }
            return try {
                ContextCompat.startForegroundService(context, intent)
                true
            } catch (_: Exception) {
                try {
                    context.startService(intent)
                    true
                } catch (_: Exception) {
                    false
                }
            }
        }

        fun stopPlayback(context: Context) {
            val intent = Intent(context, AdhanPlayerService::class.java).apply {
                action = ACTION_STOP
            }
            try {
                context.startService(intent)
            } catch (_: Exception) {
            }
        }
    }
}
