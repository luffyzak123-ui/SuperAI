package com.example.features.reminders

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.example.MainActivity
import com.example.R
import com.example.data.ReminderKind
import com.example.data.RemindersManager

class ReminderReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        when (intent.action) {
            Intent.ACTION_BOOT_COMPLETED -> {
                RemindersManager.rescheduleAllEnabled(context)
            }

            ACTION_TRIGGER_REMINDER -> {
                val id = intent.getStringExtra(EXTRA_REMINDER_ID) ?: return
                val title = intent.getStringExtra(EXTRA_TITLE) ?: "SuperAI Reminder"
                val note = intent.getStringExtra(EXTRA_NOTE).orEmpty()
                val kind = ReminderKind.fromId(intent.getStringExtra(EXTRA_KIND))
                val hour = intent.getIntExtra(EXTRA_HOUR, 18)
                val minute = intent.getIntExtra(EXTRA_MINUTE, 0)
                val repeatDaily = intent.getBooleanExtra(EXTRA_REPEAT_DAILY, false)

                showNotification(context, id, title, note, kind)

                if (repeatDaily) {
                    val existing = RemindersManager.loadAll(context).firstOrNull { it.id == id }
                    if (existing != null && existing.enabled) {
                        RemindersManager.upsertReminder(context, existing.copy(hourOfDay = hour, minute = minute))
                    }
                } else {
                    RemindersManager.toggleReminder(context, id, enabled = false)
                }
            }
        }
    }

    private fun showNotification(
        context: Context,
        id: String,
        title: String,
        note: String,
        kind: ReminderKind
    ) {
        ensureChannel(context)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) {
            return
        }

        val openIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
            putExtra(MainActivity.EXTRA_LAUNCH_ACTION, if (kind == ReminderKind.CHECK_IN) "checkin" else "chat")
            putExtra(MainActivity.EXTRA_LAUNCH_PROMPT, if (kind == ReminderKind.CHECK_IN) "Hey! Checking in for today — how's my day going?" else title)
        }
        val contentPi = PendingIntent.getActivity(
            context,
            id.hashCode(),
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val bodyText = when {
            note.isNotBlank() -> note
            kind == ReminderKind.CHECK_IN -> "Hey friend! Tap to share how your day is going."
            else -> "Tap to open SuperAI and get started."
        }

        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_stat_superai)
            .setContentTitle("${kind.emoji} $title")
            .setContentText(bodyText)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .setContentIntent(contentPi)
            .build()

        runCatching {
            NotificationManagerCompat.from(context).notify(id.hashCode(), notification)
        }
    }

    companion object {
        const val CHANNEL_ID = "superai_reminders"
        const val ACTION_TRIGGER_REMINDER = "com.example.ACTION_TRIGGER_REMINDER"
        const val EXTRA_REMINDER_ID = "extra_reminder_id"
        const val EXTRA_TITLE = "extra_title"
        const val EXTRA_NOTE = "extra_note"
        const val EXTRA_KIND = "extra_kind"
        const val EXTRA_HOUR = "extra_hour"
        const val EXTRA_MINUTE = "extra_minute"
        const val EXTRA_REPEAT_DAILY = "extra_repeat_daily"

        fun ensureChannel(context: Context) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                val channel = NotificationChannel(
                    CHANNEL_ID,
                    "Reminders & Check-Ins",
                    NotificationManager.IMPORTANCE_HIGH
                ).apply {
                    description = "Study reminders and friendly daily check-ins from SuperAI"
                }
                context.getSystemService(NotificationManager::class.java)?.createNotificationChannel(channel)
            }
        }
    }
}
