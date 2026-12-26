package com.example.data

enum class ChatFolder(val id: String, val label: String, val emoji: String) {
    GENERAL("general", "Daily", "💬"),
    STUDY("study", "Study", "📚"),
    NEWS("news", "News", "📰"),
    MEDIA("media", "Media", "🎬"),
    FIQH("fiqh", "Fiqh", "🕌");

    companion object {
        fun fromId(raw: String?): ChatFolder =
            entries.firstOrNull { it.id == raw } ?: GENERAL
    }
}

enum class NewsCategory(val id: String, val label: String, val emoji: String, val queryHint: String) {
    LEBANON("lebanon", "Lebanon", "🇱🇧", "latest major news headlines in Lebanon and Beirut"),
    WORLD("world", "World", "🌍", "top breaking world news headlines today"),
    TECH("tech", "Tech", "📱", "top technology, AI, phone, and science news today"),
    SPORTS("sports", "Sports", "⚽", "top football, Champions League, NBA, and sports news today"),
    MEDIA("media", "Movies & Anime", "🎬", "latest movies, TV series, anime, manga, and gaming news");

    companion object {
        fun fromId(raw: String?): NewsCategory =
            entries.firstOrNull { it.id == raw } ?: LEBANON
    }
}

data class NewsHeadline(
    val id: String,
    val title: String,
    val summary: String,
    val dateLabel: String = "",
    val sourceName: String = "",
    val sourceUrl: String = ""
)

data class NewsBriefingCache(
    val category: NewsCategory,
    val items: List<NewsHeadline>,
    val fetchedAtMillis: Long,
    val isLiveGrounded: Boolean = false
)

data class HabitItem(
    val id: String,
    val title: String,
    val emoji: String = "✅",
    val completedDateKeys: Set<String> = emptySet(),
    val createdAtMillis: Long = System.currentTimeMillis()
)

data class ExamCountdown(
    val title: String = "Lebanese Official Exams",
    val targetEpochMillis: Long = 0L
)

enum class ToolKind(val id: String, val label: String, val emoji: String) {
    TRANSLATE("translate", "Translate", "🌐"),
    REWRITE("rewrite", "Rewrite", "✨"),
    CAPTIONS("captions", "Captions & Bios", "📲");

    companion object {
        fun fromId(raw: String?): ToolKind =
            entries.firstOrNull { it.id == raw } ?: TRANSLATE
    }
}

enum class TranslateTarget(val id: String, val label: String, val promptLabel: String) {
    ARABIC_LB("ar_lb", "Lebanese Arabic", "natural warm Lebanese Arabic"),
    ARABIC_MSA("ar_msa", "Modern Arabic", "clear crisp Modern Standard Arabic"),
    FRANCO("franco", "Franco (Arabizi)", "natural Lebanese Franco-Arabic (Arabizi)"),
    ENGLISH("en", "English", "warm natural English"),
    FRENCH("fr", "French", "natural fluent French")
}

enum class RewriteTone(val id: String, val label: String, val instruction: String) {
    FRIENDLY("friendly", "Friendly", "warm, natural, and friendly"),
    PROFESSIONAL("pro", "Professional", "polished, clear, and respectful"),
    SHORTER("shorter", "Shorter", "concise, punchy, and direct"),
    GRAMMAR("grammar", "Fix Grammar", "grammatically correct while keeping the user's exact voice")
}

enum class SocialPlatform(val id: String, val label: String) {
    INSTAGRAM("instagram", "Instagram"),
    TIKTOK("tiktok", "TikTok"),
    X("x", "X"),
    WHATSAPP("whatsapp", "WhatsApp Bio")
}

enum class QuoteCardStyle(val id: String, val label: String) {
    AURORA("aurora", "Aurora"),
    SUNSET("sunset", "Sunset"),
    EMERALD("emerald", "Cedar"),
    MINIMAL("minimal", "Clean Dark")
}

data class QuoteCardRequest(
    val text: String,
    val title: String = "SuperAI",
    val subtitle: String = "Saved from SuperAI"
)
