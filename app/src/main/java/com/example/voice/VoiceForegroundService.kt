package com.example.voice

import android.Manifest
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import androidx.core.app.NotificationCompat
import androidx.core.app.ServiceCompat
import androidx.core.content.ContextCompat
import com.example.MainActivity
import com.example.R
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Filters a voice transcript through the optional "Hey Saddam" / "हे सद्दाम" wake-phrase guard.
 *
 * - When [wakeWordEnabled] is false, returns the trimmed transcript directly (or null if blank).
 * - When [wakeWordEnabled] is true, returns the command following a recognized English or Hindi
 *   wake phrase, or null if the utterance did not begin with the wake phrase.
 */
fun extractWakeWordCommand(transcript: String, wakeWordEnabled: Boolean): String? {
    val cleaned = transcript.trim()
    if (cleaned.isEmpty()) return null
    if (!wakeWordEnabled) return cleaned

    val wakePrefixes = listOf(
        "hey saddam ai pro",
        "hey saddam ai",
        "hey saddam",
        "hi saddam",
        "ok saddam",
        "okay saddam",
        "हे सद्दाम एआई प्रो",
        "हे सद्दाम एआई",
        "हे सद्दाम",
        "हाय सद्दाम",
        "ओके सद्दाम",
        "सद्दाम",
    )

    val lower = cleaned.lowercase()
    for (prefix in wakePrefixes) {
        if (lower == prefix) {
            return "Hello"
        }
        if (lower.startsWith(prefix)) {
            val nextChar = cleaned.getOrNull(prefix.length)
            if (nextChar == null || !nextChar.isLetterOrDigit()) {
                val remainder = cleaned.substring(prefix.length)
                    .trimStart(' ', ',', ':', ';', '!', '-', '.', '।', '\t')
                    .trim()
                return remainder.ifEmpty { "Hello" }
            }
        }
    }
    return null
}

/**
 * Battery-efficient, Android 14-16 compliant microphone foreground service for optional
 * hands-free voice assistant sessions. Always displays an ongoing notification with a
 * one-tap Stop action and never starts without explicit user opt-in and RECORD_AUDIO permission.
 */
class VoiceForegroundService : Service() {

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == ACTION_STOP) {
            stopForegroundSession()
            return START_NOT_STICKY
        }

        val hasMicPermission = ContextCompat.checkSelfPermission(
            this,
            Manifest.permission.RECORD_AUDIO,
        ) == PackageManager.PERMISSION_GRANTED

        if (!hasMicPermission) {
            _isRunning.value = false
            stopSelf()
            return START_NOT_STICKY
        }

        ensureNotificationChannel()
        val notification = buildNotification()

        try {
            val serviceType = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                ServiceInfo.FOREGROUND_SERVICE_TYPE_MICROPHONE
            } else {
                0
            }
            ServiceCompat.startForeground(this, NOTIFICATION_ID, notification, serviceType)
            _isRunning.value = true
        } catch (_: Exception) {
            _isRunning.value = false
            stopSelf()
            return START_NOT_STICKY
        }

        return START_NOT_STICKY
    }

    override fun onDestroy() {
        _isRunning.value = false
        super.onDestroy()
    }

    private fun stopForegroundSession() {
        _isRunning.value = false
        ServiceCompat.stopForeground(this, ServiceCompat.STOP_FOREGROUND_REMOVE)
        stopSelf()
    }

    private fun ensureNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val manager = getSystemService(NotificationManager::class.java) ?: return
            if (manager.getNotificationChannel(CHANNEL_ID) == null) {
                val channel = NotificationChannel(
                    CHANNEL_ID,
                    "SADDAM AI PRO Voice Session",
                    NotificationManager.IMPORTANCE_LOW,
                ).apply {
                    description = "Active voice assistant session indicator with one-tap stop control"
                    setShowBadge(false)
                }
                manager.createNotificationChannel(channel)
            }
        }
    }

    private fun buildNotification(): Notification {
        val openAppIntent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val openAppPendingIntent = PendingIntent.getActivity(
            this,
            100,
            openAppIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

        val stopIntent = Intent(this, VoiceForegroundService::class.java).apply {
            action = ACTION_STOP
        }
        val stopPendingIntent = PendingIntent.getService(
            this,
            101,
            stopIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle("SADDAM AI PRO Voice Session Active")
            .setContentText("Voice Studio is ready. Tap Stop anytime to end background listening.")
            .setOngoing(true)
            .setSilent(true)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .setCategory(NotificationCompat.CATEGORY_SERVICE)
            .setContentIntent(openAppPendingIntent)
            .addAction(
                android.R.drawable.ic_media_pause,
                "Stop",
                stopPendingIntent,
            )
            .build()
    }

    companion object {
        private const val CHANNEL_ID = "saddam_voice_studio_channel"
        private const val NOTIFICATION_ID = 4107
        const val ACTION_START = "com.example.voice.ACTION_START_VOICE_SERVICE"
        const val ACTION_STOP = "com.example.voice.ACTION_STOP_VOICE_SERVICE"

        private val _isRunning = MutableStateFlow(false)
        val isRunning: StateFlow<Boolean> = _isRunning.asStateFlow()

        fun start(context: Context): Boolean {
            val hasMicPermission = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.RECORD_AUDIO,
            ) == PackageManager.PERMISSION_GRANTED
            if (!hasMicPermission) return false

            val intent = Intent(context.applicationContext, VoiceForegroundService::class.java).apply {
                action = ACTION_START
            }
            return try {
                ContextCompat.startForegroundService(context.applicationContext, intent)
                true
            } catch (_: Exception) {
                false
            }
        }

        fun stop(context: Context) {
            _isRunning.value = false
            val intent = Intent(context.applicationContext, VoiceForegroundService::class.java)
            context.applicationContext.stopService(intent)
        }
    }
}
