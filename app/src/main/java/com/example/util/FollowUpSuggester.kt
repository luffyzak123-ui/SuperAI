package com.example.util

import com.example.data.ChatMode

/**
 * Generates fast, context-aware follow-up suggestion chips locally with zero network latency
 * and zero extra API quota usage.
 */
object FollowUpSuggester {

    private val NEWS_REGEX = Regex("\\b(news|headline|breaking|lebanon|beirut|war|election|president|today|yesterday|update|score|match|gaza|iran|usa)\\b")
    private val MEDIA_REGEX = Regex("\\b(movie|film|series|show|anime|manga|character|one piece|naruto|marvel|dc|game|song|album)\\b")
    private val STUDY_REGEX = Regex("\\b(formula|equation|solve|proof|exam|baccalaureate|brevet|biology|physics|chemistry|math|history|chapter|pdf)\\b")

    fun suggest(
        lastUserPrompt: String,
        lastAssistantReply: String,
        mode: ChatMode,
        hasDocument: Boolean = false
    ): List<String> {
        val combined = (lastUserPrompt + " " + lastAssistantReply.take(240)).lowercase()
        return when {
            hasDocument -> listOf("Quiz me on this", "Summarize in 5 bullets", "Explain key terms")
            mode == ChatMode.STUDY || STUDY_REGEX.containsMatchIn(combined) ->
                listOf("Quiz me on this", "Explain simpler", "Give an exam example")
            mode == ChatMode.FIQH ->
                listOf("Explain the ruling level", "Any common exceptions?", "Summarize briefly")
            NEWS_REGEX.containsMatchIn(combined) ->
                listOf("What happens next?", "Quick 3-bullet recap", "Why does this matter?")
            MEDIA_REGEX.containsMatchIn(combined) ->
                listOf("Similar recommendations", "Fun trivia about it", "Explain without spoilers")
            else ->
                listOf("Explain simpler", "Give an example", "Tell me more")
        }
    }
}
