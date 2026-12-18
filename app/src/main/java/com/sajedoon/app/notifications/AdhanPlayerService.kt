package com.sajedoon.app.notifications

import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.os.Build
import android.os.IBinder
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.sajedoon.app.MainActivity
import com.sajedoon.app.R
import com.sajedoon.app.SajedoonApp
import com.sajedoon.app.data.PrefsManager

class AdhanPlayerService : Service() {

    private var mediaPlayer: MediaPlayer? = null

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
        }
        return START_NOT_STICKY
    }

    private fun playAdhan(mode: Int, prayerName: String, isTest: Boolean) {
        releasePlayer()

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

        val notification = NotificationCompat.Builder(this, SajedoonApp.CHANNEL_PRAYERS)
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
            val mp = MediaPlayer()
            mp.setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_NOTIFICATION_EVENT)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                    .build()
            )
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

        fun startPlayback(context: Context, mode: Int, prayerName: String, isTest: Boolean = false) {
            val intent = Intent(context, AdhanPlayerService::class.java).apply {
                action = ACTION_PLAY
                putExtra(EXTRA_MODE, mode)
                putExtra(EXTRA_PRAYER_NAME, prayerName)
                putExtra(EXTRA_IS_TEST, isTest)
            }
            try {
                ContextCompat.startForegroundService(context, intent)
            } catch (_: Exception) {
                try {
                    context.startService(intent)
                } catch (_: Exception) {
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
