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

private const val STUDY_TAG = "StudyLabStore"

class StudyLabStore(context: Context, scopeId: String) {
    private val safeScope = scopeId.filter { it.isLetterOrDigit() || it == '_' || it == '-' }.take(40).ifBlank { "default" }
    private val storeFile = File(context.applicationContext.filesDir, "superai_study_$safeScope.json")
    private val mutex = Mutex()

    private val _decks = MutableStateFlow(loadFromDisk())
    val decks: StateFlow<List<StudyDeckRecord>> = _decks.asStateFlow()

    private fun loadFromDisk(): List<StudyDeckRecord> {
        if (!storeFile.exists()) return emptyList()
        return try {
            val arr = JSONArray(storeFile.readText())
            buildList {
                for (i in 0 until arr.length()) {
                    val o = arr.optJSONObject(i) ?: continue
                    val cards = mutableListOf<FlashcardItem>()
                    o.optJSONArray("flashcards")?.let { cArr ->
                        for (j in 0 until cArr.length()) {
                            val c = cArr.optJSONObject(j) ?: continue
                            cards.add(
                                FlashcardItem(
                                    id = c.optString("id"),
                                    front = c.optString("front"),
                                    back = c.optString("back"),
                                    hint = c.optString("hint", ""),
                                    mastered = c.optBoolean("mastered", false)
                                )
                            )
                        }
                    }
                    val qs = mutableListOf<QuizQuestionItem>()
                    o.optJSONArray("questions")?.let { qArr ->
                        for (j in 0 until qArr.length()) {
                            val q = qArr.optJSONObject(j) ?: continue
                            val opts = mutableListOf<String>()
                            q.optJSONArray("options")?.let { oArr ->
                                for (k in 0 until oArr.length()) opts.add(oArr.optString(k))
                            }
                            if (opts.size >= 2) {
                                qs.add(
                                    QuizQuestionItem(
                                        id = q.optString("id"),
                                        question = q.optString("question"),
                                        options = opts,
                                        correctIndex = q.optInt("correctIndex", 0).coerceIn(0, opts.lastIndex),
                                        explanation = q.optString("explanation", "")
                                    )
                                )
                            }
                        }
                    }
                    add(
                        StudyDeckRecord(
                            id = o.optString("id"),
                            title = o.optString("title", "Study Deck"),
                            subject = o.optString("subject", "General"),
                            trackId = o.optString("trackId", LebaneseTrack.TERMINAL_SV.id),
                            type = StudyDeckType.fromId(o.optString("type")),
                            flashcards = cards,
                            questions = qs,
                            bestScore = o.optInt("bestScore", 0),
                            totalAttempts = o.optInt("totalAttempts", 0),
                            createdAtMillis = o.optLong("createdAtMillis", System.currentTimeMillis()),
                            lastStudiedAtMillis = o.optLong("lastStudiedAtMillis", System.currentTimeMillis())
                        )
                    )
                }
            }.sortedByDescending { it.lastStudiedAtMillis }
        } catch (e: Exception) {
            Log.w(STUDY_TAG, "Failed to load study decks: ${e.message}")
            emptyList()
        }
    }

    private suspend fun persist(transform: (List<StudyDeckRecord>) -> List<StudyDeckRecord>) {
        withContext(Dispatchers.IO) {
            mutex.withLock {
                val updated = transform(_decks.value).sortedByDescending { it.lastStudiedAtMillis }
                val arr = JSONArray()
                updated.forEach { d ->
                    val cArr = JSONArray()
                    d.flashcards.forEach { c ->
                        cArr.put(
                            JSONObject()
                                .put("id", c.id)
                                .put("front", c.front)
                                .put("back", c.back)
                                .put("hint", c.hint)
                                .put("mastered", c.mastered)
                        )
                    }
                    val qArr = JSONArray()
                    d.questions.forEach { q ->
                        val oArr = JSONArray()
                        q.options.forEach { oArr.put(it) }
                        qArr.put(
                            JSONObject()
                                .put("id", q.id)
                                .put("question", q.question)
                                .put("options", oArr)
                                .put("correctIndex", q.correctIndex)
                                .put("explanation", q.explanation)
                        )
                    }
                    arr.put(
                        JSONObject()
                            .put("id", d.id)
                            .put("title", d.title)
                            .put("subject", d.subject)
                            .put("trackId", d.trackId)
                            .put("type", d.type.id)
                            .put("flashcards", cArr)
                            .put("questions", qArr)
                            .put("bestScore", d.bestScore)
                            .put("totalAttempts", d.totalAttempts)
                            .put("createdAtMillis", d.createdAtMillis)
                            .put("lastStudiedAtMillis", d.lastStudiedAtMillis)
                    )
                }
                GuestSessionManager.writeAtomic(storeFile, arr.toString())
                _decks.value = updated
            }
        }
    }

    suspend fun saveDeck(deck: StudyDeckRecord) {
        persist { list -> list.filterNot { it.id == deck.id } + deck }
    }

    suspend fun setFlashcardMastered(deckId: String, cardId: String, mastered: Boolean) {
        persist { list ->
            list.map { deck ->
                if (deck.id == deckId) {
                    deck.copy(
                        flashcards = deck.flashcards.map { if (it.id == cardId) it.copy(mastered = mastered) else it },
                        lastStudiedAtMillis = System.currentTimeMillis()
                    )
                } else deck
            }
        }
    }

    suspend fun recordQuizResult(deckId: String, score: Int) {
        persist { list ->
            list.map { deck ->
                if (deck.id == deckId) {
                    deck.copy(
                        bestScore = maxOf(deck.bestScore, score),
                        totalAttempts = deck.totalAttempts + 1,
                        lastStudiedAtMillis = System.currentTimeMillis()
                    )
                } else deck
            }
        }
    }

    suspend fun deleteDeck(deckId: String) {
        persist { list -> list.filterNot { it.id == deckId } }
    }
}
