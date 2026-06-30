package com.example.notification

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.media.RingtoneManager
import android.os.Build
import androidx.core.app.NotificationCompat
import com.example.MainActivity
import com.example.R
import java.text.SimpleDateFormat
import java.util.Locale

class EventAlarmReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        val eventId = intent.getStringExtra("EVENT_ID") ?: return
        val title = intent.getStringExtra("EVENT_TITLE") ?: "Compromisso importante"
        val desc = intent.getStringExtra("EVENT_DESC") ?: ""
        val location = intent.getStringExtra("EVENT_LOC") ?: ""
        val startTime = intent.getLongExtra("EVENT_TIME", 0L)
        val reminderMinutes = intent.getIntExtra("REMINDER_MINUTES", -1)

        val notificationManager = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return

        val channelId = "multisync_calendar_reminders"
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                channelId,
                "Lembretes de Compromissos",
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "Notificações e alertas de lembretes personalizados para compromissos"
                enableLights(true)
                enableVibration(true)
            }
            notificationManager.createNotificationChannel(channel)
        }

        // Tap action: Launch main activity
        val mainIntentReal = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
            putExtra("NOTIFICATION_EVENT_ID", eventId)
        }

        val flags = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        } else {
            PendingIntent.FLAG_UPDATE_CURRENT
        }

        val pendingIntent = PendingIntent.getActivity(context, eventId.hashCode(), mainIntentReal, flags)

        // Custom time string
        val timeString = if (startTime > 0) {
            val sdf = SimpleDateFormat("HH:mm", Locale.getDefault())
            sdf.format(java.util.Date(startTime))
        } else ""

        val reminderText = when (reminderMinutes) {
            0 -> "Começando agora ($timeString)!"
            else -> "Começa em $reminderMinutes minutos ($timeString)!"
        }

        val fullBody = buildString {
            append(reminderText)
            if (location.isNotEmpty()) {
                append("\n📍 $location")
            }
            if (desc.isNotEmpty() && desc != "Sem descrição") {
                append("\n📝 $desc")
            }
        }

        val defaultSoundUri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)

        // Use standard ic_menu_today or custom app launcher icon for the notification
        // Let's use android.R.drawable.ic_menu_my_calendar as fallback or application icon
        val notificationBuilder = NotificationCompat.Builder(context, channelId)
            .setSmallIcon(android.R.drawable.ic_dialog_info)
            .setContentTitle(title)
            .setContentText(reminderText)
            .setStyle(NotificationCompat.BigTextStyle().bigText(fullBody))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_EVENT)
            .setSound(defaultSoundUri)
            .setAutoCancel(true)
            .setContentIntent(pendingIntent)

        notificationManager.notify(eventId.hashCode(), notificationBuilder.build())
    }
}
