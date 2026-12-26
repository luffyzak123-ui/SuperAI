package com.example.data

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.util.Log
import com.example.features.reminders.ReminderReceiver
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.util.Calendar

private const val REM_TAG = "RemindersManager"
private const val REM_FILE = "superai_reminders.json"

object RemindersManager {
    private val lock = Any()

    private fun storeFile(context: Context): File =
        File(context.applicationContext.filesDir, REM_FILE)

    fun loadAll(context: Context): List<ReminderRecord> = synchronized(lock) {
        val file = storeFile(context)
        if (!file.exists()) return emptyList()
        return try {
            val arr = JSONArray(file.readText())
            buildList {
                for (i in 0 until arr.length()) {
                    val o = arr.optJSONObject(i) ?: continue
                    add(
                        ReminderRecord(
                            id = o.optString("id"),
                            title = o.optString("title", "Reminder"),
                            note = o.optString("note", ""),
                            hourOfDay = o.optInt("hourOfDay", 18).coerceIn(0, 23),
                            minute = o.optInt("minute", 0).coerceIn(0, 59),
                            triggerAtMillis = o.optLong("triggerAtMillis", 0L),
                            repeatDaily = o.optBoolean("repeatDaily", true),
                            kind = ReminderKind.fromId(o.optString("kind")),
                            enabled = o.optBoolean("enabled", true)
                        )
                    )
                }
            }.sortedWith(compareBy({ it.hourOfDay }, { it.minute }))
        } catch (e: Exception) {
            Log.w(REM_TAG, "Failed to read reminders: ${e.message}")
            emptyList()
        }
    }

    private fun saveAll(context: Context, list: List<ReminderRecord>) = synchronized(lock) {
        val arr = JSONArray()
        list.forEach { r ->
            arr.put(
                JSONObject()
                    .put("id", r.id)
                    .put("title", r.title)
                    .put("note", r.note)
                    .put("hourOfDay", r.hourOfDay)
                    .put("minute", r.minute)
                    .put("triggerAtMillis", r.triggerAtMillis)
                    .put("repeatDaily", r.repeatDaily)
                    .put("kind", r.kind.id)
                    .put("enabled", r.enabled)
            )
        }
        GuestSessionManager.writeAtomic(storeFile(context), arr.toString())
    }

    fun upsertReminder(context: Context, reminder: ReminderRecord): List<ReminderRecord> {
        val trigger = nextTriggerMillis(reminder.hourOfDay, reminder.minute)
        val saved = reminder.copy(triggerAtMillis = trigger)
        val updated = (loadAll(context).filterNot { it.id == saved.id } + saved)
            .sortedWith(compareBy({ it.hourOfDay }, { it.minute }))
        saveAll(context, updated)
        if (saved.enabled) scheduleAlarm(context, saved) else cancelAlarm(context, saved.id)
        return updated
    }

    fun toggleReminder(context: Context, id: String, enabled: Boolean): List<ReminderRecord> {
        val updated = loadAll(context).map { r ->
            if (r.id == id) {
                val next = r.copy(
                    enabled = enabled,
                    triggerAtMillis = if (enabled) nextTriggerMillis(r.hourOfDay, r.minute) else r.triggerAtMillis
                )
                if (enabled) scheduleAlarm(context, next) else cancelAlarm(context, id)
                next
            } else r
        }
        saveAll(context, updated)
        return updated
    }

    fun deleteReminder(context: Context, id: String): List<ReminderRecord> {
        cancelAlarm(context, id)
        val updated = loadAll(context).filterNot { it.id == id }
        saveAll(context, updated)
        return updated
    }

    fun rescheduleAllEnabled(context: Context) {
        loadAll(context).filter { it.enabled }.forEach { reminder ->
            val refreshed = reminder.copy(triggerAtMillis = nextTriggerMillis(reminder.hourOfDay, reminder.minute))
            scheduleAlarm(context, refreshed)
        }
    }

    fun nextTriggerMillis(
        hourOfDay: Int,
        minute: Int,
        nowMillis: Long = System.currentTimeMillis()
    ): Long {
        val cal = Calendar.getInstance().apply {
            timeInMillis = nowMillis
            set(Calendar.HOUR_OF_DAY, hourOfDay.coerceIn(0, 23))
            set(Calendar.MINUTE, minute.coerceIn(0, 59))
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
            if (timeInMillis <= nowMillis + 1_000L) {
                add(Calendar.DAY_OF_YEAR, 1)
            }
        }
        return cal.timeInMillis
    }

    private fun pendingIntentFor(context: Context, reminder: ReminderRecord): PendingIntent {
        val intent = Intent(context.applicationContext, ReminderReceiver::class.java).apply {
            action = ReminderReceiver.ACTION_TRIGGER_REMINDER
            putExtra(ReminderReceiver.EXTRA_REMINDER_ID, reminder.id)
            putExtra(ReminderReceiver.EXTRA_TITLE, reminder.title)
            putExtra(ReminderReceiver.EXTRA_NOTE, reminder.note)
            putExtra(ReminderReceiver.EXTRA_KIND, reminder.kind.id)
            putExtra(ReminderReceiver.EXTRA_HOUR, reminder.hourOfDay)
            putExtra(ReminderReceiver.EXTRA_MINUTE, reminder.minute)
            putExtra(ReminderReceiver.EXTRA_REPEAT_DAILY, reminder.repeatDaily)
        }
        return PendingIntent.getBroadcast(
            context.applicationContext,
            reminder.id.hashCode(),
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    private fun scheduleAlarm(context: Context, reminder: ReminderRecord) {
        try {
            val am = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
            val pi = pendingIntentFor(context, reminder)
            am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, reminder.triggerAtMillis, pi)
        } catch (e: Exception) {
            Log.w(REM_TAG, "Unable to schedule reminder alarm: ${e.message}")
        }
    }

    private fun cancelAlarm(context: Context, id: String) {
        try {
            val am = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
            val intent = Intent(context.applicationContext, ReminderReceiver::class.java).apply {
                action = ReminderReceiver.ACTION_TRIGGER_REMINDER
            }
            val pi = PendingIntent.getBroadcast(
                context.applicationContext,
                id.hashCode(),
                intent,
                PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE
            )
            if (pi != null) am.cancel(pi)
        } catch (e: Exception) {
            Log.w(REM_TAG, "Unable to cancel reminder alarm: ${e.message}")
        }
    }
}
