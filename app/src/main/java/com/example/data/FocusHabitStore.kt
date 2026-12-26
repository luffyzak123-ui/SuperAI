package com.example.data

import android.content.Context
import android.util.Log
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.UUID

private const val FOCUS_TAG = "FocusHabitStore"

data class FocusState(
    val habits: List<HabitItem> = emptyList(),
    val countdown: ExamCountdown = defaultCountdown(),
    val focusMinutesPreset: Int = 25,
    val totalFocusSessions: Int = 0
)

private fun defaultCountdown(): ExamCountdown {
    val cal = Calendar.getInstance().apply {
        add(Calendar.DAY_OF_YEAR, 45)
        set(Calendar.HOUR_OF_DAY, 8)
        set(Calendar.MINUTE, 0)
        set(Calendar.SECOND, 0)
        set(Calendar.MILLISECOND, 0)
    }
    return ExamCountdown(
        title = "Lebanese Official Exams",
        targetEpochMillis = cal.timeInMillis
    )
}

private fun starterHabits(): List<HabitItem> = listOf(
    HabitItem(id = "h_news", title = "Check Daily Briefing", emoji = "📰"),
    HabitItem(id = "h_flashcards", title = "Review 10 flashcards", emoji = "📚"),
    HabitItem(id = "h_focus", title = "Complete 1 focus timer", emoji = "⏱️")
)

class FocusHabitStore(context: Context, scopeId: String) {
    private val safeScope = scopeId.filter { it.isLetterOrDigit() || it == '_' || it == '-' }.take(40).ifBlank { "default" }
    private val storeFile = File(context.applicationContext.filesDir, "superai_focus_$safeScope.json")
    private val mutex = Mutex()

    private val _state = MutableStateFlow(loadFromDisk())
    val state: StateFlow<FocusState> = _state.asStateFlow()

    private fun loadFromDisk(): FocusState {
        if (!storeFile.exists()) return FocusState(habits = starterHabits(), countdown = defaultCountdown())
        return try {
            val root = JSONObject(storeFile.readText())
            val habits = mutableListOf<HabitItem>()
            root.optJSONArray("habits")?.let { arr ->
                for (i in 0 until arr.length()) {
                    val o = arr.optJSONObject(i) ?: continue
                    val dates = mutableSetOf<String>()
                    o.optJSONArray("completedDateKeys")?.let { dArr ->
                        for (j in 0 until dArr.length()) {
                            val key = dArr.optString(j)
                            if (key.isNotBlank()) dates.add(key)
                        }
                    }
                    val title = o.optString("title").trim()
                    if (title.isNotEmpty()) {
                        habits.add(
                            HabitItem(
                                id = o.optString("id", UUID.randomUUID().toString()),
                                title = title,
                                emoji = o.optString("emoji", "✅"),
                                completedDateKeys = dates,
                                createdAtMillis = o.optLong("createdAtMillis", System.currentTimeMillis())
                            )
                        )
                    }
                }
            }
            val cdObj = root.optJSONObject("countdown")
            val countdown = if (cdObj != null) {
                ExamCountdown(
                    title = cdObj.optString("title", "Lebanese Official Exams").ifBlank { "My Target Exam" },
                    targetEpochMillis = cdObj.optLong("targetEpochMillis", defaultCountdown().targetEpochMillis)
                )
            } else {
                defaultCountdown()
            }
            FocusState(
                habits = habits,
                countdown = countdown,
                focusMinutesPreset = root.optInt("focusMinutesPreset", 25).coerceIn(5, 120),
                totalFocusSessions = root.optInt("totalFocusSessions", 0).coerceAtLeast(0)
            )
        } catch (e: Exception) {
            Log.w(FOCUS_TAG, "Failed to read focus store: ${e.message}")
            FocusState(habits = starterHabits(), countdown = defaultCountdown())
        }
    }

    private suspend fun persist(transform: (FocusState) -> FocusState) {
        withContext(Dispatchers.IO) {
            mutex.withLock {
                val updated = transform(_state.value)
                val habitsArr = JSONArray()
                updated.habits.forEach { h ->
                    val dArr = JSONArray()
                    h.completedDateKeys.sorted().takeLast(90).forEach { dArr.put(it) }
                    habitsArr.put(
                        JSONObject()
                            .put("id", h.id)
                            .put("title", h.title)
                            .put("emoji", h.emoji)
                            .put("completedDateKeys", dArr)
                            .put("createdAtMillis", h.createdAtMillis)
                    )
                }
                val root = JSONObject()
                    .put("habits", habitsArr)
                    .put(
                        "countdown",
                        JSONObject()
                            .put("title", updated.countdown.title)
                            .put("targetEpochMillis", updated.countdown.targetEpochMillis)
                    )
                    .put("focusMinutesPreset", updated.focusMinutesPreset)
                    .put("totalFocusSessions", updated.totalFocusSessions)

                GuestSessionManager.writeAtomic(storeFile, root.toString())
                _state.value = updated
            }
        }
    }

    suspend fun addHabit(title: String, emoji: String = "✅") {
        val cleaned = title.trim().take(60)
        if (cleaned.isEmpty()) return
        persist { s ->
            s.copy(
                habits = s.habits + HabitItem(
                    id = UUID.randomUUID().toString().replace("-", "").take(16),
                    title = cleaned,
                    emoji = emoji.ifBlank { "✅" }
                )
            )
        }
    }

    suspend fun toggleHabitToday(habitId: String, dateKey: String = todayDateKey()) {
        persist { s ->
            s.copy(
                habits = s.habits.map { h ->
                    if (h.id == habitId) {
                        val next = if (dateKey in h.completedDateKeys) h.completedDateKeys - dateKey else h.completedDateKeys + dateKey
                        h.copy(completedDateKeys = next)
                    } else h
                }
            )
        }
    }

    suspend fun deleteHabit(habitId: String) {
        persist { s -> s.copy(habits = s.habits.filterNot { it.id == habitId }) }
    }

    suspend fun updateCountdown(title: String, targetEpochMillis: Long) {
        val cleaned = title.trim().ifBlank { "Target Exam" }.take(60)
        persist { s -> s.copy(countdown = ExamCountdown(cleaned, targetEpochMillis)) }
    }

    suspend fun setFocusPreset(minutes: Int) {
        persist { s -> s.copy(focusMinutesPreset = minutes.coerceIn(5, 120)) }
    }

    suspend fun recordFocusSessionCompleted() {
        persist { s -> s.copy(totalFocusSessions = s.totalFocusSessions + 1) }
    }

    companion object {
        fun todayDateKey(nowMillis: Long = System.currentTimeMillis()): String =
            SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date(nowMillis))

        fun lastNDaysKeys(days: Int = 7, nowMillis: Long = System.currentTimeMillis()): List<String> {
            val fmt = SimpleDateFormat("yyyy-MM-dd", Locale.US)
            val cal = Calendar.getInstance().apply { timeInMillis = nowMillis }
            val result = mutableListOf<String>()
            cal.add(Calendar.DAY_OF_YEAR, -(days - 1))
            repeat(days) {
                result.add(fmt.format(cal.time))
                cal.add(Calendar.DAY_OF_YEAR, 1)
            }
            return result
        }

        fun calculateStreak(
            completedDateKeys: Set<String>,
            nowMillis: Long = System.currentTimeMillis()
        ): Int {
            if (completedDateKeys.isEmpty()) return 0
            val fmt = SimpleDateFormat("yyyy-MM-dd", Locale.US)
            val cal = Calendar.getInstance().apply { timeInMillis = nowMillis }
            val todayKey = fmt.format(cal.time)
            if (todayKey !in completedDateKeys) {
                cal.add(Calendar.DAY_OF_YEAR, -1)
                if (fmt.format(cal.time) !in completedDateKeys) return 0
            }
            var streak = 0
            while (fmt.format(cal.time) in completedDateKeys) {
                streak++
                cal.add(Calendar.DAY_OF_YEAR, -1)
            }
            return streak
        }

        fun daysUntil(targetEpochMillis: Long, nowMillis: Long = System.currentTimeMillis()): Int {
            val diff = targetEpochMillis - nowMillis
            if (diff <= 0L) return 0
            return ((diff + 86_399_999L) / 86_400_000L).toInt()
        }
    }
}
