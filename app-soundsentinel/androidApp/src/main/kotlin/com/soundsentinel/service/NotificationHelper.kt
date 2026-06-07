package com.soundsentinel.service

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import androidx.core.app.NotificationCompat
import com.soundsentinel.MainActivity
import com.soundsentinel.R

object NotificationHelper {
    const val CHANNEL_ID = "sound_sentinel"
    const val NOTIFICATION_ID = 1

    const val ACTION_STOP_CLIP = "com.soundsentinel.action.STOP_CLIP"
    const val ACTION_STOP = "com.soundsentinel.action.STOP"
    const val EXTRA_RECORDING_ELAPSED = "recording_elapsed_ms"

    fun createChannel(context: Context) {
        val channel = NotificationChannel(
            CHANNEL_ID,
            "Sound Sentinel",
            NotificationManager.IMPORTANCE_LOW,
        ).apply {
            description = "Monitoring and recording status"
            setShowBadge(false)
        }
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        manager.createNotificationChannel(channel)
    }

    fun buildNotification(
        context: Context,
        title: String,
        content: String,
        isRecording: Boolean,
    ): Notification {
        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP
        }
        val pendingIntent = PendingIntent.getActivity(
            context, 0, intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

        val builder = NotificationCompat.Builder(context, CHANNEL_ID)
            .setContentTitle(title)
            .setContentText(content)
            .setSmallIcon(android.R.drawable.ic_dialog_info)
            .setContentIntent(pendingIntent)
            .setOngoing(true)
            .setSilent(true)

        if (isRecording) {
            val stopClipIntent = Intent(context, SoundSentinelService::class.java).apply {
                action = ACTION_STOP_CLIP
            }
            val stopClipPending = PendingIntent.getService(
                context, 0, stopClipIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
            )
            builder.addAction(
                android.R.drawable.ic_media_pause,
                "Stop Recording",
                stopClipPending,
            )

            val stopAllIntent = Intent(context, SoundSentinelService::class.java).apply {
                action = ACTION_STOP
            }
            val stopAllPending = PendingIntent.getService(
                context, 1, stopAllIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
            )
            builder.addAction(
                android.R.drawable.ic_menu_close_clear_cancel,
                "Stop All",
                stopAllPending,
            )
        }

        return builder.build()
    }

    fun formatElapsed(ms: Long): String {
        val totalSec = ms / 1000
        val min = totalSec / 60
        val sec = totalSec % 60
        return "%02d:%02d".format(min, sec)
    }
}