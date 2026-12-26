package com.example.data

import android.graphics.Bitmap
import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

enum class ThemeMode(val key: String, val label: String) {
    SYSTEM("system", "System default"),
    LIGHT("light", "Light"),
    DARK("dark", "Dark");

    companion object {
        fun fromKey(raw: String?): ThemeMode =
            entries.firstOrNull { it.key == raw } ?: SYSTEM
    }
}

enum class AppThemePalette(val key: String, val label: String, val subtitle: String, val emoji: String) {
    AURORA("aurora", "Aurora", "Electric teal & indigo glow", "🌌"),
    SUNSET("sunset", "Sunset", "Warm coral & amber vibes", "🌅"),
    EMERALD("emerald", "Cedar", "Fresh emerald & gold", "🌿"),
    VIOLET("violet", "Cosmic", "Vibrant orchid & berry", "🔮"),
    ROSE("rose", "Blossom", "Soft rose & peach warmth", "🌸"),
    MINIMAL("minimal", "Minimal", "Crisp calm monochrome", "⚪");

    companion object {
        fun fromKey(raw: String?): AppThemePalette =
            entries.firstOrNull { it.key == raw } ?: AURORA
    }
}

enum class TextScale(val key: String, val label: String, val factor: Float) {
    SMALL("small", "Compact", 0.92f),
    DEFAULT("default", "Default", 1.0f),
    LARGE("large", "Large", 1.12f);

    companion object {
        fun fromKey(raw: String?): TextScale =
            entries.firstOrNull { it.key == raw } ?: DEFAULT
    }
}

enum class ModelPreset(
    val id: String,
    val title: String,
    val subtitle: String,
    val modelName: String
) {
    AUTO("auto", "SuperAI Auto", "Instant & smart — picks best speed", "gemini-3.5-flash-lite"),
    FAST("fast", "SuperAI Fast", "Maximum speed quick replies", "gemini-3.5-flash-lite"),
    THINKING("thinking", "SuperAI Thinking", "Deeper math, code & fiqh reasoning", "gemini-4-hydrogen");

    companion object {
        fun fromId(raw: String?): ModelPreset =
            entries.firstOrNull { it.id == raw } ?: AUTO
    }
}

enum class ChatMode(val id: String, val label: String, val emoji: String) {
    GENERAL("general", "Friend", "😊"),
    STUDY("study", "Lebanese Study", "📚"),
    FIQH("fiqh", "Fiqh", "🕌");

    companion object {
        fun fromId(raw: String?): ChatMode =
            entries.firstOrNull { it.id == raw } ?: GENERAL
    }
}

enum class LebaneseTrack(val id: String, val label: String, val description: String) {
    BREVET("brevet", "Brevet (Grade 9)", "Lebanese Official Exam — Grade 9"),
    SECONDARY_1("sec1", "Grade 10 (Secondary 1)", "First Secondary Lebanese Curriculum"),
    SECONDARY_2("sec2", "Grade 11 (Secondary 2)", "Second Secondary Sciences / Humanities"),
    TERMINAL_SV("sv", "Terminal SV (Life Sciences)", "Baccalaureate — Life Sciences"),
    TERMINAL_SG("sg", "Terminal SG (General Sciences)", "Baccalaureate — General Sciences"),
    TERMINAL_SE("se", "Terminal SE (Economics)", "Baccalaureate — Sociology & Economics"),
    TERMINAL_LH("lh", "Terminal LH (Humanities)", "Baccalaureate — Literature & Humanities");

    companion object {
        fun fromId(raw: String?): LebaneseTrack =
            entries.firstOrNull { it.id == raw } ?: TERMINAL_SV
    }
}

enum class LanguageVibe(val id: String, val label: String) {
    AUTO("auto", "Mirror how I write"),
    ENGLISH("en", "English"),
    ARABIC("ar", "Arabic"),
    FRANCO("franco", "Lebanese Franco-Arabic");

    companion object {
        fun fromId(raw: String?): LanguageVibe =
            entries.firstOrNull { it.id == raw } ?: AUTO
    }
}

enum class EmojiVibe(val id: String, val label: String) {
    MINIMAL("minimal", "Light & subtle"),
    NATURAL("natural", "Natural like a friend"),
    RICH("rich", "Very expressive");

    companion object {
        fun fromId(raw: String?): EmojiVibe =
            entries.firstOrNull { it.id == raw } ?: NATURAL
    }
}

enum class VoiceStyle(val id: String, val label: String, val description: String, val geminiVoiceName: String) {
    WARM_MALE("warm_male", "Adam (Warm)", "Calm, friendly guy best friend", "Charon"),
    BRIGHT_MALE("bright_male", "Ziad (Upbeat)", "Natural, energetic conversational tone", "Puck"),
    WARM_FEMALE("warm_female", "Maya (Warm)", "Kind, natural, supportive tone", "Aoede"),
    SOFT_FEMALE("soft_female", "Nour (Calm)", "Gentle, relaxed study buddy voice", "Kore");

    companion object {
        fun fromId(raw: String?): VoiceStyle =
            entries.firstOrNull { it.id == raw } ?: WARM_MALE
    }
}

enum class PersonalityStyle(val id: String, val label: String, val subtitle: String, val emoji: String) {
    BEST_FRIEND("best_friend", "Best Friend", "Warm, relaxed & real", "😊"),
    PLAYFUL("playful", "Playful", "Funny, upbeat & energetic", "😂"),
    CALM("calm", "Calm", "Gentle, soothing listener", "🌿"),
    COACH("coach", "Coach", "Motivating & goal-focused", "🔥"),
    THINKER("thinker", "Thinker", "Deep, sharp & thoughtful", "🧠");

    companion object {
        fun fromId(raw: String?): PersonalityStyle =
            entries.firstOrNull { it.id == raw } ?: BEST_FRIEND
    }
}

enum class ReplyLength(val id: String, val label: String, val subtitle: String) {
    CONCISE("concise", "Short & snappy", "Quick punchy answers (1–3 lines)"),
    BALANCED("balanced", "Balanced", "Natural detail, never bloated"),
    DETAILED("detailed", "Detailed", "Thorough step-by-step explanations");

    companion object {
        fun fromId(raw: String?): ReplyLength =
            entries.firstOrNull { it.id == raw } ?: BALANCED
    }
}

enum class BubbleStyle(val id: String, val label: String, val subtitle: String) {
    GRADIENT("gradient", "Gradient", "Vibrant theme gradient bubbles"),
    GLASS("glass", "Frosted", "Translucent soft-glow cards"),
    FLAT("flat", "Minimal", "Clean calm solid-tinted bubbles");

    companion object {
        fun fromId(raw: String?): BubbleStyle =
            entries.firstOrNull { it.id == raw } ?: GRADIENT
    }
}

enum class MemoryCategory(val id: String, val label: String, val emoji: String) {
    ABOUT("about", "About Me", "👤"),
    STUDY("study", "Study & Goals", "🎓"),
    INTERESTS("interests", "Interests", "⭐"),
    PREFERENCES("preferences", "Preferences", "💬"),
    CHAT_RECAP("chat_recap", "Chat Memory", "💭");

    val isChatRecap: Boolean get() = this == CHAT_RECAP

    companion object {
        val personalEntries: List<MemoryCategory> =
            listOf(ABOUT, STUDY, INTERESTS, PREFERENCES)

        fun fromId(raw: String?): MemoryCategory =
            entries.firstOrNull { it.id == raw } ?: ABOUT
    }
}

enum class CropAspect(val id: String, val label: String, val ratio: Float?) {
    ORIGINAL("original", "Original", null),
    SQUARE("1:1", "1:1", 1f),
    PORTRAIT("4:5", "4:5", 4f / 5f),
    STORY("9:16", "9:16", 9f / 16f),
    WIDE("16:9", "16:9", 16f / 9f);

    companion object {
        fun fromId(raw: String?): CropAspect =
            entries.firstOrNull { it.id == raw } ?: ORIGINAL
    }
}

data class SpotHealStroke(
    val xNorm: Float, // 0..1 relative to image width
    val yNorm: Float, // 0..1 relative to image height
    val radiusNorm: Float // 0.015..0.15 relative to min(width, height)
)

data class PhotoEditParams(
    val exposure: Float = 0f,        // -1f..1f
    val shadows: Float = 0f,         // -1f..1f
    val highlights: Float = 0f,      // -1f..1f
    val contrast: Float = 0f,        // -1f..1f
    val temperature: Float = 0f,     // -1f..1f (negative cool, positive warm)
    val tint: Float = 0f,            // -1f..1f (negative green, positive magenta)
    val vibrance: Float = 0f,        // -1f..1f
    val saturation: Float = 0f,      // -1f..1f
    val sharpness: Float = 0f,       // 0f..1f
    val smooth: Float = 0f,          // 0f..1f
    val portraitBlur: Float = 0f,    // 0f..1f
    val vignette: Float = 0f,        // 0f..1f
    val grayscale: Boolean = false,
    val straightenDeg: Float = 0f,   // -45f..45f
    val rotate90Count: Int = 0,      // 0..3
    val flipHorizontal: Boolean = false,
    val cropAspect: CropAspect = CropAspect.ORIGINAL,
    val spotHeals: List<SpotHealStroke> = emptyList()
) {
    fun hasAnyEdit(): Boolean =
        exposure != 0f || shadows != 0f || highlights != 0f || contrast != 0f ||
            temperature != 0f || tint != 0f || vibrance != 0f || saturation != 0f ||
            sharpness != 0f || smooth != 0f || portraitBlur != 0f || vignette != 0f ||
            grayscale || straightenDeg != 0f || (rotate90Count % 4) != 0 ||
            flipHorizontal || cropAspect != CropAspect.ORIGINAL || spotHeals.isNotEmpty()
}

data class PhotoFixSession(
    val id: String,
    val originalBitmap: Bitmap,
    val editedBitmap: Bitmap,
    val params: PhotoEditParams,
    val undoStack: List<PhotoEditParams> = emptyList(),
    val redoStack: List<PhotoEditParams> = emptyList(),
    val summary: String = ""
)

data class UserSettings(
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val themePalette: AppThemePalette = AppThemePalette.AURORA,
    val bubbleStyle: BubbleStyle = BubbleStyle.GRADIENT,
    val ambientEffectsEnabled: Boolean = true,
    val showTimestamps: Boolean = false,
    val hapticsEnabled: Boolean = true,
    val textScale: TextScale = TextScale.DEFAULT,
    val memoryEnabled: Boolean = true,
    val autoSaveChatRecaps: Boolean = true,
    val nickname: String = "",
    val customInstructions: String = "",
    val personalityStyle: PersonalityStyle = PersonalityStyle.BEST_FRIEND,
    val replyLength: ReplyLength = ReplyLength.BALANCED,
    val lebaneseTrack: LebaneseTrack = LebaneseTrack.TERMINAL_SV,
    val languageVibe: LanguageVibe = LanguageVibe.AUTO,
    val emojiVibe: EmojiVibe = EmojiVibe.NATURAL,
    val voiceStyle: VoiceStyle = VoiceStyle.WARM_MALE,
    val speechSpeed: Float = 1.0f,
    val autoListenVoice: Boolean = true,
    val autoReadReplies: Boolean = false,
    val defaultModelPreset: ModelPreset = ModelPreset.AUTO,
    val defaultChatMode: ChatMode = ChatMode.GENERAL,
    val instagramHandle: String = "",
    val tiktokHandle: String = "",
    val xHandle: String = "",
    val whatsappNumber: String = ""
)

@Keep
@IgnoreExtraProperties
data class ConversationRecord(
    @DocumentId val id: String = "",
    val userId: String = "",
    val title: String = "New chat",
    val modelId: String = ModelPreset.AUTO.id,
    val mode: String = ChatMode.GENERAL.id,
    val lastMessagePreview: String = "",
    val isPinned: Boolean = false,
    val folder: String = ChatFolder.GENERAL.id,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class MessageRecord(
    @DocumentId val id: String = "",
    val userId: String = "",
    val role: String = "user",
    val text: String = "",
    val attachmentCount: Long = 0L,
    val hasPhotoFix: Boolean = false,
    val memoryHint: String? = null,
    val feedback: String? = null,
    val modelLabel: String? = null,
    val isBookmarked: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class MemoryRecord(
    @DocumentId val id: String = "",
    val userId: String = "",
    val category: String = MemoryCategory.ABOUT.id,
    val factText: String = "",
    val source: String = "auto",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

data class ChatMessageUi(
    val id: String,
    val role: String,
    val text: String,
    val attachmentCount: Int = 0,
    val attachedBitmaps: List<Bitmap> = emptyList(),
    val attachedDocName: String? = null,
    val photoFixSession: PhotoFixSession? = null,
    val hasPhotoFixFlag: Boolean = false,
    val memoryHint: String? = null,
    val feedback: String? = null,
    val modelLabel: String? = null,
    val isBookmarked: Boolean = false,
    val streaming: Boolean = false,
    val statusLabel: String? = null,
    val error: String? = null,
    val timestampMillis: Long = System.currentTimeMillis()
)

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}
