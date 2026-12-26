package com.example.data

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

data class DocumentAttachment(
    val id: String,
    val displayName: String,
    val mimeType: String,
    val rawBytes: ByteArray? = null,
    val extractedText: String? = null,
    val pageCount: Int = 0,
    val sizeBytes: Long = 0L
) {
    val isPdf: Boolean get() = mimeType.contains("pdf", ignoreCase = true) || displayName.endsWith(".pdf", ignoreCase = true)
    val shortSizeLabel: String
        get() = when {
            sizeBytes >= 1024 * 1024 -> String.format(java.util.Locale.US, "%.1f MB", sizeBytes / (1024f * 1024f))
            sizeBytes >= 1024 -> "${sizeBytes / 1024} KB"
            else -> "$sizeBytes B"
        }

    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (other !is DocumentAttachment) return false
        return id == other.id && displayName == other.displayName
    }

    override fun hashCode(): Int = 31 * id.hashCode() + displayName.hashCode()
}

data class FavoriteMessageItem(
    val id: String,
    val conversationId: String,
    val conversationTitle: String,
    val role: String,
    val text: String,
    val createdAtMillis: Long = System.currentTimeMillis()
)

enum class StudyDeckType(val id: String, val label: String) {
    FLASHCARD("flashcard", "Flashcards"),
    QUIZ("quiz", "Quiz");

    companion object {
        fun fromId(raw: String?): StudyDeckType =
            entries.firstOrNull { it.id == raw } ?: FLASHCARD
    }
}

data class FlashcardItem(
    val id: String,
    val front: String,
    val back: String,
    val hint: String = "",
    val mastered: Boolean = false
)

data class QuizQuestionItem(
    val id: String,
    val question: String,
    val options: List<String>,
    val correctIndex: Int,
    val explanation: String
)

data class StudyDeckRecord(
    val id: String,
    val title: String,
    val subject: String,
    val trackId: String,
    val type: StudyDeckType,
    val flashcards: List<FlashcardItem> = emptyList(),
    val questions: List<QuizQuestionItem> = emptyList(),
    val bestScore: Int = 0,
    val totalAttempts: Int = 0,
    val createdAtMillis: Long = System.currentTimeMillis(),
    val lastStudiedAtMillis: Long = System.currentTimeMillis()
) {
    val masteredCount: Int get() = flashcards.count { it.mastered }
}

enum class ReminderKind(val id: String, val label: String, val emoji: String) {
    REMINDER("reminder", "Reminder", "⏰"),
    CHECK_IN("checkin", "Daily Check-In", "💬");

    companion object {
        fun fromId(raw: String?): ReminderKind =
            entries.firstOrNull { it.id == raw } ?: REMINDER
    }
}

data class ReminderRecord(
    val id: String,
    val title: String,
    val note: String = "",
    val hourOfDay: Int = 18,
    val minute: Int = 0,
    val triggerAtMillis: Long = 0L,
    val repeatDaily: Boolean = true,
    val kind: ReminderKind = ReminderKind.REMINDER,
    val enabled: Boolean = true
)

data class GuestMigrationSnapshot(
    val guestId: String,
    val conversations: List<ConversationRecord>,
    val messagesByConversation: Map<String, List<MessageRecord>>,
    val memories: List<MemoryRecord>
) {
    val hasData: Boolean get() = conversations.isNotEmpty() || memories.isNotEmpty()
}

sealed interface GuestMigrationState {
    data object Idle : GuestMigrationState
    data class Confirming(val snapshot: GuestMigrationSnapshot) : GuestMigrationState
    data class Importing(val done: Int, val total: Int) : GuestMigrationState
    data class Completed(val chatsImported: Int, val memoriesImported: Int) : GuestMigrationState
    data class Error(val message: String, val snapshot: GuestMigrationSnapshot) : GuestMigrationState
}

@Keep
@IgnoreExtraProperties
data class FirestoreFavoriteDoc(
    @DocumentId val id: String = "",
    val userId: String = "",
    val conversationId: String = "",
    val conversationTitle: String = "",
    val role: String = "assistant",
    val text: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)
