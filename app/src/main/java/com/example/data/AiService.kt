package com.example.data

import android.graphics.Bitmap
import android.util.Log
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.Content
import com.google.firebase.ai.type.HarmBlockThreshold
import com.google.firebase.ai.type.HarmCategory
import com.google.firebase.ai.type.InlineDataPart
import com.google.firebase.ai.type.PromptBlockedException
import com.google.firebase.ai.type.PublicPreviewAPI
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.ResponseModality
import com.google.firebase.ai.type.ResponseStoppedException
import com.google.firebase.ai.type.SafetySetting
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.SpeechConfig
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.Tool
import com.google.firebase.ai.type.Voice
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.delay
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withTimeout
import org.json.JSONObject

private const val TAG = "AiService"
private const val PRIMARY_TIMEOUT_MS = 20_000L
private const val FALLBACK_TIMEOUT_MS = 30_000L
private const val GROUNDED_FIRST_CHUNK_TIMEOUT_MS = 9_500L
private const val GROUNDED_TOTAL_TIMEOUT_MS = 30_000L
private const val GROUNDING_COOLDOWN_MS = 5 * 60_000L

private val TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:429|503|504)\\b")
private val NON_TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:400|401|403)\\b")
private val TRANSIENT_SERVER_ERROR_PHRASES = listOf(
    "unavailable", "overloaded", "high demand", "resource exhausted",
    "resource_exhausted", "quota", "rate limit", "too many requests",
    "deadline exceeded", "internal error", "try again"
)

private val LIVE_SEARCH_REGEX = Regex(
    "\\b(" +
        // News & current events
        "news|breaking|headline|headlines|happened|happening|going on|what's new|whats new|" +
        "update|updates|latest|newest|recent|recently|trending|viral|today|yesterday|tonight|" +
        "this week|this month|this year|right now|currently|current|live|2025|2026|2027|" +
        "war|conflict|ceasefire|attack|strike|missile|truce|election|elections|vote|results|" +
        "president|prime minister|parliament|government|minister|cabinet|sanctions|treaty|protest|protests|" +
        // Countries, world, geography & Middle East
        "country|countries|capital|population|currency|leader|world|global|lebanon|beirut|sour|tyre|" +
        "saida|tripoli|palestine|gaza|israel|iran|syria|iraq|jordan|egypt|saudi|uae|dubai|qatar|" +
        "usa|america|ukraine|russia|china|japan|korea|turkey|europe|france|germany|uk|england|" +
        // Movies, TV, anime, characters, books, games, music, celebs
        "movie|movies|film|films|cinema|trailer|box office|oscar|oscars|netflix|disney|hbo|" +
        "series|tv show|show|season|episode|cast|actor|actress|director|release date|dropped|" +
        "anime|manga|chapter|character|characters|lore|villain|hero|comic|comics|marvel|dc|" +
        "batman|superman|spider-man|spiderman|one piece|luffy|naruto|dragon ball|goku|aot|jjk|" +
        "demon slayer|bleach|game|games|gaming|ps5|playstation|xbox|nintendo|gta|fortnite|minecraft|" +
        "valorant|patch|album|song|singer|rapper|music|concert|celebrity|streamer|youtuber|" +
        // Sports
        "match|score|scores|won|winner|standings|table|league|fifa|world cup|champions league|uefa|" +
        "premier league|la liga|nba|f1|formula 1|ufc|messi|ronaldo|mbappe|transfer|trophy|" +
        // Weather, prices, markets, tech & people
        "weather|forecast|temperature|rain|storm|exchange rate|lbp|lira|dollar|usd|euro|gold|oil|" +
        "bitcoin|btc|crypto|ethereum|stock|stocks|market|price|iphone|apple|samsung|android|google|" +
        "openai|tesla|nvidia|specs|who is|still alive|died|dead|passed away|married|net worth|" +
        // Franco-Arabic (Arabizi)
        "akhbar|shu sar|shou sar|shu 3am ysir|lyom|lyoum|mbereh|mosalsal|taqs|min faz|harb|balad|dawle" +
        ")\\b"
)

private val ARABIC_LIVE_SEARCH_TERMS = listOf(
    "أخبار", "اخبار", "خبر", "عاجل", "شو صار", "شو عم يصير", "اليوم", "امبارح", "مؤخرا", "حديثا",
    "فيلم", "أفلام", "افلام", "مسلسل", "انمي", "أنمي", "مانجا", "شخصية", "شخصيات", "ممثل", "مخرج",
    "بلد", "دولة", "دول", "عاصمة", "رئيس", "وزير", "انتخابات", "حرب", "قصف", "هدنة",
    "لبنان", "بيروت", "غزة", "فلسطين", "إسرائيل", "اسرائيل", "إيران", "ايران", "سوريا", "أمريكا", "امريكا",
    "سعر الدولار", "الدولار", "الطقس", "مباراة", "نتيجة", "مين فاز", "كرة القدم", "لعبة", "ألبوم", "اغنية", "أغنية"
)

private val FOLLOW_UP_SEARCH_REGEX = Regex(
    "^(tell me more|more details|what else|anything else|why|how|when|where|who|who plays|sources?|link|links|continue|and now|and today|what about|update|latest)\\b"
)

private val PURE_CASUAL_REGEX = Regex(
    "^(hi|hey|hello|yo|sup|hola|marhaba|salam|good morning|good evening|good night|gm|gn|thanks|thank you|ok|okay|lol|haha|cool|nice|bye|how are you|what's up|whats up|كيفك|مرحبا|سلام|اهلا|أهلا|شكرا|شكراً)[!.?😊❤️🙏😂🔥 ]*$"
)

private val REASONING_KEYWORD_REGEX = Regex(
    "\\b(prove|derive|integral|derivative|equation|solve|calculate|physics|chemistry|biology|baccalaureate|brevet|terminal|crdp|fatwa|fiqh|khamenei|wudu|ghusl|salah|sawm|khums|zakat|halal|haram|wajib|ihtiyat|marja|debug|algorithm|kotlin|python|java|step by step|essay)\\b"
)

private class FirstChunkTimeoutException : CancellationException("First chunk timed out")
private class GroundedFallbackRequiredException(message: String) : Exception(message)

private val RELAXED_CHAT_SAFETY_SETTINGS = listOf(
    SafetySetting(HarmCategory.HARASSMENT, HarmBlockThreshold.ONLY_HIGH),
    SafetySetting(HarmCategory.HATE_SPEECH, HarmBlockThreshold.ONLY_HIGH),
    SafetySetting(HarmCategory.SEXUALLY_EXPLICIT, HarmBlockThreshold.ONLY_HIGH),
    SafetySetting(HarmCategory.DANGEROUS_CONTENT, HarmBlockThreshold.ONLY_HIGH)
)

private class EmptyReplyException : IllegalStateException("Empty reply received")

data class MemoryExtractionResult(
    val shouldSave: Boolean,
    val category: MemoryCategory,
    val factText: String
)

data class PhotoFixAiResult(
    val explanation: String,
    val params: PhotoEditParams
)

data class TtsAudioData(
    val bytes: ByteArray,
    val mimeType: String
)

class AiService {

    private val fastModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-3.5-flash-lite",
            generationConfig = generationConfig {
                thinkingConfig = thinkingConfig {
                    thinkingLevel = ThinkingLevel.MINIMAL
                }
            },
            safetySettings = RELAXED_CHAT_SAFETY_SETTINGS
        )
    }

    private val memorySchema = Schema.obj(
        properties = mapOf(
            "shouldSave" to Schema.boolean(description = "True only if user revealed a new, durable, non-sensitive personal fact worth remembering"),
            "category" to Schema.enumeration(
                values = listOf("about", "study", "interests", "preferences"),
                description = "Best matching category"
            ),
            "factText" to Schema.string(description = "Concise third-person fact under 120 characters, e.g., 'Lives in Sour, Lebanon' or 'Studying Terminal SV'")
        )
    )

    private val memoryPrimaryModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-3.5-flash-lite",
            generationConfig = generationConfig {
                responseMimeType = "application/json"
                responseSchema = memorySchema
                maxOutputTokens = 1024
                thinkingConfig = thinkingConfig { thinkingLevel = ThinkingLevel.MINIMAL }
            },
            safetySettings = RELAXED_CHAT_SAFETY_SETTINGS
        )
    }

    private val photoFixSchema = Schema.obj(
        properties = mapOf(
            "explanation" to Schema.string(description = "Warm, friendly 1-3 sentence explanation of what you noticed in the photo and what you fixed, with a natural emoji"),
            "exposure" to Schema.double(description = "Brightness/exposure shift from -1.0 (much darker) to 1.0 (much brighter), 0.0 unchanged"),
            "shadows" to Schema.double(description = "Lift dark shadow areas from -1.0 to 1.0"),
            "highlights" to Schema.double(description = "Recover bright highlights from -1.0 to 1.0 (negative recovers blown skies/faces)"),
            "contrast" to Schema.double(description = "Contrast shift from -1.0 to 1.0"),
            "temperature" to Schema.double(description = "White balance warmth from -1.0 (cooler/removes yellow cast) to 1.0 (warmer golden)"),
            "tint" to Schema.double(description = "Green/magenta tint from -1.0 (green) to 1.0 (magenta)"),
            "vibrance" to Schema.double(description = "Smart natural color boost from -1.0 to 1.0"),
            "saturation" to Schema.double(description = "Overall saturation from -1.0 to 1.0"),
            "sharpness" to Schema.double(description = "Crisp sharpening from 0.0 to 1.0"),
            "smooth" to Schema.double(description = "Noise reduction / soft skin smoothing from 0.0 to 1.0"),
            "portraitBlur" to Schema.double(description = "Soft background bokeh blur from 0.0 to 1.0"),
            "vignette" to Schema.double(description = "Subtle edge darkening from 0.0 to 1.0"),
            "grayscale" to Schema.boolean(description = "True only if user wants black and white"),
            "straightenDeg" to Schema.double(description = "Fine tilt straighten in degrees from -45 to 45"),
            "rotate90Count" to Schema.integer(description = "Number of 90-degree clockwise rotations (0 to 3)"),
            "flipHorizontal" to Schema.boolean(description = "Mirror horizontally if requested"),
            "cropAspect" to Schema.enumeration(
                values = listOf("original", "1:1", "4:5", "9:16", "16:9"),
                description = "Aspect ratio crop"
            ),
            "spotHeals" to Schema.array(
                items = Schema.obj(
                    properties = mapOf(
                        "x" to Schema.double(description = "Normalized center X coordinate (0.0 left to 1.0 right)"),
                        "y" to Schema.double(description = "Normalized center Y coordinate (0.0 top to 1.0 bottom)"),
                        "radius" to Schema.double(description = "Normalized radius relative to shorter image side (0.02 to 0.12)")
                    )
                ),
                description = "Optional small blemish/glare/distraction spots to patch-heal (max 6). Leave empty if not requested."
            )
        )
    )

    private val photoFixPrimaryModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-4-hydrogen",
            generationConfig = generationConfig {
                responseMimeType = "application/json"
                responseSchema = photoFixSchema
                maxOutputTokens = 4096
                thinkingConfig = thinkingConfig { thinkingLevel = ThinkingLevel.LOW }
            },
            safetySettings = RELAXED_CHAT_SAFETY_SETTINGS
        )
    }

    private val photoFixFallbackModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-3.5-flash-lite",
            generationConfig = generationConfig {
                responseMimeType = "application/json"
                responseSchema = photoFixSchema
                maxOutputTokens = 4096
                thinkingConfig = thinkingConfig { thinkingLevel = ThinkingLevel.MINIMAL }
            },
            safetySettings = RELAXED_CHAT_SAFETY_SETTINGS
        )
    }

    private data class ChatModelKey(
        val modelName: String,
        val level: ThinkingLevel,
        val systemPrompt: String,
        val withGoogleSearch: Boolean
    )

    private val chatModelCache = java.util.concurrent.ConcurrentHashMap<ChatModelKey, GenerativeModel>()

    private fun buildChatModel(
        modelName: String,
        level: ThinkingLevel,
        systemPrompt: String,
        withGoogleSearch: Boolean = false
    ): GenerativeModel {
        val key = ChatModelKey(modelName, level, systemPrompt, withGoogleSearch)
        return chatModelCache.getOrPut(key) {
            if (chatModelCache.size > 16) chatModelCache.clear()
            Firebase.ai.generativeModel(
                modelName = modelName,
                systemInstruction = content { text(systemPrompt) },
                generationConfig = generationConfig {
                    maxOutputTokens = 4096
                    thinkingConfig = thinkingConfig {
                        thinkingLevel = level
                    }
                },
                safetySettings = RELAXED_CHAT_SAFETY_SETTINGS,
                tools = if (withGoogleSearch) listOf(Tool.googleSearch()) else null
            )
        }
    }

    @Volatile
    private var searchUnavailableUntilMs: Long = 0L

    private fun needsLiveWebSearch(
        prompt: String,
        historyMessages: List<ChatMessageUi> = emptyList()
    ): Boolean = shouldUseLiveWebSearch(prompt, historyMessages)

    private fun needsHeavyReasoning(
        mode: ChatMode,
        prompt: String,
        hasImages: Boolean,
        isVoiceMode: Boolean
    ): Boolean {
        if (hasImages) return true
        if (mode == ChatMode.STUDY || mode == ChatMode.FIQH) return true
        if (isVoiceMode) return false
        val p = prompt.lowercase()
        return REASONING_KEYWORD_REGEX.containsMatchIn(p)
    }

    private fun isTransientAiFailure(e: Exception): Boolean {
        if (e is RequestTimeoutException ||
            e is QuotaExceededException ||
            e is EmptyReplyException ||
            e is ResponseStoppedException
        ) return true
        if (e is ServerException) {
            val msg = e.message.orEmpty().lowercase()
            if ("app check" in msg || NON_TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(msg)) {
                return false
            }
            return TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(msg) ||
                TRANSIENT_SERVER_ERROR_PHRASES.any { it in msg }
        }
        return false
    }

    private suspend fun <T> runWithFallback(
        primary: GenerativeModel,
        fallback: GenerativeModel,
        block: suspend (GenerativeModel) -> T
    ): T {
        try {
            return withTimeout(PRIMARY_TIMEOUT_MS) { block(primary) }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary model timed out; failing over to gemini-3.5-flash-lite", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientAiFailure(e)) throw e
            Log.w(TAG, "Primary model hit transient error; failing over to gemini-3.5-flash-lite", e)
        }
        return withTimeout(FALLBACK_TIMEOUT_MS) { block(fallback) }
    }

    private suspend fun collectChatStream(
        model: GenerativeModel,
        geminiHistory: List<Content>,
        currentTurnContent: Content,
        includeSources: Boolean,
        firstChunkTimeoutMs: Long = 0L,
        onStatus: (String?) -> Unit = {},
        onChunk: (String) -> Unit
    ): String {
        val chat = model.startChat(history = geminiHistory)
        val acc = StringBuilder()
        val sources = linkedMapOf<String, String>() // uri -> title
        val gotFirstChunk = java.util.concurrent.atomic.AtomicBoolean(false)

        val streamBlock: suspend () -> Unit = {
            chat.sendMessageStream(currentTurnContent).collect { chunk ->
                val delta = chunk.text
                if (!delta.isNullOrEmpty()) {
                    if (gotFirstChunk.compareAndSet(false, true)) {
                        onStatus(null)
                    }
                    acc.append(delta)
                    onChunk(acc.toString())
                }
                if (includeSources) {
                    chunk.candidates.firstOrNull()?.groundingMetadata?.groundingChunks?.forEach { gChunk ->
                        val web = gChunk.web
                        val uri = web?.uri
                        if (!uri.isNullOrBlank() && uri.startsWith("http")) {
                            val title = web.title?.takeIf { it.isNotBlank() }
                                ?: web.domain?.takeIf { it.isNotBlank() }
                                ?: "Source"
                            if (sources.size < 4) sources.putIfAbsent(uri, title)
                        }
                    }
                }
            }
        }

        try {
            if (firstChunkTimeoutMs > 0L) {
                try {
                    coroutineScope {
                        val streamJob = async { streamBlock() }
                        val watchdog = async {
                            delay(firstChunkTimeoutMs)
                            if (!gotFirstChunk.get()) {
                                streamJob.cancel(FirstChunkTimeoutException())
                            }
                        }
                        try {
                            streamJob.await()
                        } finally {
                            watchdog.cancel()
                        }
                    }
                } catch (e: FirstChunkTimeoutException) {
                    currentCoroutineContext().ensureActive()
                    throw GroundedFallbackRequiredException("Timed out waiting for first word after ${firstChunkTimeoutMs}ms")
                }
            } else {
                streamBlock()
            }
        } catch (e: ResponseStoppedException) {
            Log.w(TAG, "Stream stopped early (len=${acc.length}): ${e.message}")
            if (acc.trim().length >= 40) {
                onStatus(null)
            } else {
                throw e
            }
        }

        if (includeSources && sources.isNotEmpty() && acc.isNotBlank()) {
            val formatted = sources.entries.joinToString(" · ") { (uri, title) -> "[$title]($uri)" }
            acc.append("\n\n**Sources:** ").append(formatted)
            onChunk(acc.toString())
        }
        return acc.toString()
    }

    suspend fun streamChatReply(
        preset: ModelPreset,
        mode: ChatMode,
        systemPrompt: String,
        historyMessages: List<ChatMessageUi>,
        userPrompt: String,
        attachedBitmaps: List<Bitmap>,
        attachedDocument: DocumentAttachment? = null,
        isVoiceMode: Boolean = false,
        onStatus: (String?) -> Unit = {},
        onChunk: (String) -> Unit
    ): String {
        val geminiHistory = normalizeGeminiHistory(historyMessages)
            .map { (role, text) -> content(role) { text(text) } }

        val currentTurnContent = content("user") {
            attachedBitmaps.take(4).forEach { bmp -> image(bmp) }
            attachedDocument?.let { doc ->
                if (doc.isPdf && doc.rawBytes != null && doc.rawBytes.isNotEmpty()) {
                    inlineData(doc.rawBytes, "application/pdf")
                } else if (!doc.extractedText.isNullOrBlank()) {
                    text("Attached study notes (${doc.displayName}):\n\"\"\"\n${doc.extractedText.take(30_000)}\n\"\"\"")
                }
            }
            if (userPrompt.isNotBlank()) {
                text(userPrompt)
            } else if (attachedDocument != null) {
                text("Summarize ${attachedDocument.displayName} clearly, highlight key points, and offer to quiz me on it!")
            } else {
                text("Take a look at this photo and help me out! 😊")
            }
        }

        val hasDoc = attachedDocument != null
        val groundingAllowed = System.currentTimeMillis() >= searchUnavailableUntilMs
        val wantWebSearch = groundingAllowed &&
            attachedBitmaps.isEmpty() &&
            !hasDoc &&
            needsLiveWebSearch(userPrompt, historyMessages)

        val useFastImmediately = preset == ModelPreset.FAST || (
            preset == ModelPreset.AUTO &&
                !needsHeavyReasoning(mode, userPrompt, attachedBitmaps.isNotEmpty() || hasDoc, isVoiceMode)
            )

        // Always use ultra-fast gemini-3.5-flash-lite + MINIMAL thinking for live Google Search
        // so news, countries, movies, characters, and world events respond quickly without 25-60s stalls.
        if (wantWebSearch) {
            onStatus("Searching live web...")
            val groundedPrompt = systemPrompt + "\n\n[LIVE WEB PRIORITY: Answer immediately using the latest Google Search results, lead with key facts/dates, and stay crisp and scannable.]"
            val groundedModel = buildChatModel(
                modelName = "gemini-3.5-flash-lite",
                level = ThinkingLevel.MINIMAL,
                systemPrompt = groundedPrompt,
                withGoogleSearch = true
            )
            try {
                val groundedText = withTimeout(GROUNDED_TOTAL_TIMEOUT_MS) {
                    collectChatStream(
                        model = groundedModel,
                        geminiHistory = geminiHistory,
                        currentTurnContent = currentTurnContent,
                        includeSources = !isVoiceMode,
                        firstChunkTimeoutMs = GROUNDED_FIRST_CHUNK_TIMEOUT_MS,
                        onStatus = onStatus,
                        onChunk = onChunk
                    )
                }
                if (groundedText.isNotBlank()) {
                    onStatus(null)
                    return groundedText
                }
                Log.w(TAG, "Grounded search returned blank reply; falling back to fast model")
            } catch (e: GroundedFallbackRequiredException) {
                currentCoroutineContext().ensureActive()
                Log.w(TAG, "Grounded search stalled before first word; falling back instantly")
            } catch (e: TimeoutCancellationException) {
                currentCoroutineContext().ensureActive()
                Log.w(TAG, "Grounded search timed out; falling back to fast model", e)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                val msg = e.message.orEmpty().lowercase()
                if ("app check" in msg || "403" in msg) throw e
                if (!isTransientAiFailure(e)) {
                    searchUnavailableUntilMs = System.currentTimeMillis() + GROUNDING_COOLDOWN_MS
                    Log.w(TAG, "Google Search grounding unavailable (${e.message}); pausing for 5m")
                } else {
                    Log.w(TAG, "Google Search grounding transient error (${e.message}); falling back")
                }
            }
            onStatus("Quick answer...")
            onChunk("")

            // Fast fallback to gemini-3.5-flash-lite, and if it stops early (e.g. ResponseStoppedException
            // on geopolitical/news wording), automatically fail over to gemini-4-hydrogen instead of throwing.
            val fastFallback = buildChatModel("gemini-3.5-flash-lite", ThinkingLevel.MINIMAL, systemPrompt)
            val hydrogenBackup = buildChatModel(
                "gemini-4-hydrogen",
                ThinkingLevel.LOW,
                "$systemPrompt\n\n[Provide a neutral, factual, concise summary of what you know. If you cannot verify a brand-new event after your knowledge date, say so briefly in one sentence and share relevant verified context.]"
            )
            return try {
                val text = runWithFallback(fastFallback, hydrogenBackup) { model ->
                    onChunk("")
                    val out = collectChatStream(
                        model = model,
                        geminiHistory = geminiHistory,
                        currentTurnContent = currentTurnContent,
                        includeSources = false,
                        firstChunkTimeoutMs = 0L,
                        onStatus = onStatus,
                        onChunk = onChunk
                    )
                    if (out.isBlank()) throw EmptyReplyException()
                    out
                }
                onStatus(null)
                text
            } catch (e: EmptyReplyException) {
                onStatus(null)
                Log.w(TAG, "News fallback returned empty reply", e)
                throw IllegalStateException("I didn't get a reply back that time, friend — tap Retry or rephrase slightly! 😊")
            } catch (e: TimeoutCancellationException) {
                currentCoroutineContext().ensureActive()
                onStatus(null)
                throw IllegalStateException("That took too long on your connection — tap Retry to try again!")
            } catch (e: PromptBlockedException) {
                onStatus(null)
                throw IllegalStateException("I can't answer that specific wording, friend — try rephrasing it slightly! 😊")
            } catch (e: ResponseStoppedException) {
                onStatus(null)
                Log.w(TAG, "Both news fallbacks stopped early: ${e.message}", e)
                throw IllegalStateException("I couldn't finish a reply on that exact wording — try rephrasing it or tap Retry!")
            }
        }

        val fastModelChat = buildChatModel("gemini-3.5-flash-lite", ThinkingLevel.MINIMAL, systemPrompt)
        val primaryLevel = if (preset == ModelPreset.THINKING) ThinkingLevel.MEDIUM else ThinkingLevel.LOW
        val hydrogenModelChat = buildChatModel("gemini-4-hydrogen", primaryLevel, systemPrompt)

        val (primary, fallback) = if (useFastImmediately) {
            fastModelChat to hydrogenModelChat
        } else {
            hydrogenModelChat to fastModelChat
        }

        return try {
            val text = runWithFallback(primary, fallback) { model ->
                onChunk("")
                val out = collectChatStream(
                    model = model,
                    geminiHistory = geminiHistory,
                    currentTurnContent = currentTurnContent,
                    includeSources = false,
                    firstChunkTimeoutMs = 0L,
                    onStatus = onStatus,
                    onChunk = onChunk
                )
                if (out.isBlank()) throw EmptyReplyException()
                out
            }
            onStatus(null)
            text
        } catch (e: EmptyReplyException) {
            onStatus(null)
            Log.w(TAG, "Both primary and fallback returned blank reply", e)
            throw IllegalStateException("I didn't get a reply back that time, friend — tap Retry or rephrase it slightly! 😊")
        } catch (e: PromptBlockedException) {
            Log.w(TAG, "Prompt blocked by safety filter", e)
            throw IllegalStateException("I can't answer that specific wording, friend — try rephrasing it slightly and I'll gladly help! 😊")
        } catch (e: ResponseStoppedException) {
            Log.w(TAG, "Response stopped early: ${e.message}", e)
            throw IllegalStateException("My reply got cut off on that topic. Try asking in a slightly different way or tap Retry!")
        }
    }

    suspend fun extractMemoryIfNeeded(
        userMessage: String,
        existingMemories: List<MemoryRecord>
    ): MemoryExtractionResult? {
        if (userMessage.trim().length < 6) return null
        return try {
            val existingPersonal = existingMemories.filter { it.category != MemoryCategory.CHAT_RECAP.id }
            val existingList = if (existingPersonal.isEmpty()) "None yet."
            else existingPersonal.take(40).joinToString("\n") { "- [${it.category}] ${it.factText}" }

            val prompt = """
                You decide whether the user shared a NEW durable personal fact worth remembering long-term as a friend.
                Save ONLY meaningful, non-sensitive facts like: name/nickname, age, city/country, school grade or Lebanese Baccalaureate track (Brevet/SV/SG/SE/LH), favorite subjects, hobbies, goals, personality/language preferences.
                Do NOT save: passwords, phone numbers, addresses, emails, temporary moods, one-off homework questions, or anything already covered by existing memories.
                
                Existing memories:
                $existingList
                
                User message:
                "$userMessage"
            """.trimIndent()

            val buffer = StringBuilder()
            withTimeout(15_000L) {
                memoryPrimaryModel.generateContentStream(prompt).collect { chunk ->
                    buffer.append(chunk.text.orEmpty())
                }
            }
            val raw = buffer.toString()
            if (raw.isBlank()) return null
            val json = JSONObject(raw)
            val shouldSave = json.optBoolean("shouldSave", false)
            val factText = json.optString("factText", "").trim().take(380)
            val cat = MemoryCategory.fromId(json.optString("category", "about"))
            if (!shouldSave || factText.isEmpty() || cat.isChatRecap) null
            else MemoryExtractionResult(true, cat, factText)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.w(TAG, "Memory extraction skipped: ${e.message}")
            null
        }
    }

    suspend fun summarizeChatForMemory(
        chatTitle: String,
        messages: List<ChatMessageUi>
    ): String? {
        val cleanMsgs = messages.filter { it.text.isNotBlank() && it.error == null }.takeLast(12)
        if (cleanMsgs.isEmpty()) return null
        return try {
            val transcript = cleanMsgs.joinToString("\n") { msg ->
                val speaker = if (msg.role == "user") "User" else "SuperAI"
                "$speaker: ${msg.text.replace("\n", " ").take(260)}"
            }
            val today = java.text.SimpleDateFormat("MMM d", java.util.Locale.ENGLISH)
                .format(java.util.Date())
            val titleHint = chatTitle.trim().take(50).ifBlank { "Chat" }
            val prompt = """
                Write a very concise memory recap (1-2 sentences, max 320 characters total, no markdown, no quotes) summarizing EVERYTHING discussed in this chat so a close friend remembers it across future chats.
                Focus on topics, questions, plans, advice, or things worked on. Start briefly with "$titleHint ($today): ".
                
                Transcript:
                $transcript
            """.trimIndent()
            val resp = withTimeout(12_000L) {
                fastModel.generateContent(prompt)
            }
            resp.text?.trim()?.replace(Regex("\\s+"), " ")?.take(380)?.ifBlank { null }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.w(TAG, "Chat recap summary skipped: ${e.message}")
            null
        }
    }

    suspend fun diagnoseAndFixPhoto(
        bitmap: Bitmap,
        userRequest: String,
        currentParams: PhotoEditParams? = null
    ): PhotoFixAiResult {
        val currentStateHint = if (currentParams != null) {
            """
            Current edit adjustments already applied:
            exposure=${currentParams.exposure}, shadows=${currentParams.shadows}, highlights=${currentParams.highlights},
            contrast=${currentParams.contrast}, temperature=${currentParams.temperature}, tint=${currentParams.tint},
            vibrance=${currentParams.vibrance}, saturation=${currentParams.saturation}, sharpness=${currentParams.sharpness},
            smooth=${currentParams.smooth}, portraitBlur=${currentParams.portraitBlur}, vignette=${currentParams.vignette},
            grayscale=${currentParams.grayscale}, straightenDeg=${currentParams.straightenDeg},
            rotate90Count=${currentParams.rotate90Count}, flipHorizontal=${currentParams.flipHorizontal},
            cropAspect=${currentParams.cropAspect.id}.
            Adjust RELATIVE to these current values so follow-up requests ("warmer", "undo crop", "sharper") feel accurate!
            """.trimIndent()
        } else {
            "Start from neutral zero values and fix every flaw the user mentioned plus subtle pro polish."
        }

        val instruction = content {
            image(bitmap)
            text(
                """
                You are a friendly photographer best friend helping edit this photo on a free on-device editor.
                Inspect the photo carefully and read the user's request:
                "$userRequest"
                $currentStateHint
                Return exact adjustment parameters that visibly improve the photo without over-processing it.
                If the user mentions a tiny blemish, pimple, lens glare, or distraction spot, include up to 6 normalized spotHeals coordinates.
                Keep your explanation warm, human, and natural (1-3 sentences, no robotic phrasing).
                """.trimIndent()
            )
        }

        val rawJson = runWithFallback(photoFixPrimaryModel, photoFixFallbackModel) { model ->
            val buf = StringBuilder()
            model.generateContentStream(instruction).collect { chunk ->
                buf.append(chunk.text.orEmpty())
            }
            buf.toString()
        }

        val cleanedJson = rawJson.trim()
            .removePrefix("```json")
            .removePrefix("```")
            .removeSuffix("```")
            .trim()
        val json = runCatching { JSONObject(cleanedJson) }.getOrElse {
            Log.w(TAG, "Photo fix returned non-JSON output; using safe balanced polish", it)
            JSONObject()
                .put("explanation", "I gave your photo a clean balanced touch-up! Slide Before & After or tap Edit to tweak anything ✨")
                .put("exposure", 0.08)
                .put("contrast", 0.08)
                .put("vibrance", 0.12)
        }
        val spotList = mutableListOf<SpotHealStroke>()
        val spotsArr = json.optJSONArray("spotHeals")
        if (spotsArr != null) {
            for (i in 0 until minOf(spotsArr.length(), 6)) {
                val obj = spotsArr.optJSONObject(i) ?: continue
                spotList.add(
                    SpotHealStroke(
                        xNorm = obj.optDouble("x", 0.5).toFloat().coerceIn(0f, 1f),
                        yNorm = obj.optDouble("y", 0.5).toFloat().coerceIn(0f, 1f),
                        radiusNorm = obj.optDouble("radius", 0.04).toFloat().coerceIn(0.02f, 0.12f)
                    )
                )
            }
        }

        val params = PhotoEditParams(
            exposure = json.optDouble("exposure", 0.0).toFloat().coerceIn(-1f, 1f),
            shadows = json.optDouble("shadows", 0.0).toFloat().coerceIn(-1f, 1f),
            highlights = json.optDouble("highlights", 0.0).toFloat().coerceIn(-1f, 1f),
            contrast = json.optDouble("contrast", 0.0).toFloat().coerceIn(-1f, 1f),
            temperature = json.optDouble("temperature", 0.0).toFloat().coerceIn(-1f, 1f),
            tint = json.optDouble("tint", 0.0).toFloat().coerceIn(-1f, 1f),
            vibrance = json.optDouble("vibrance", 0.0).toFloat().coerceIn(-1f, 1f),
            saturation = json.optDouble("saturation", 0.0).toFloat().coerceIn(-1f, 1f),
            sharpness = json.optDouble("sharpness", 0.0).toFloat().coerceIn(0f, 1f),
            smooth = json.optDouble("smooth", 0.0).toFloat().coerceIn(0f, 1f),
            portraitBlur = json.optDouble("portraitBlur", 0.0).toFloat().coerceIn(0f, 1f),
            vignette = json.optDouble("vignette", 0.0).toFloat().coerceIn(0f, 1f),
            grayscale = json.optBoolean("grayscale", false),
            straightenDeg = json.optDouble("straightenDeg", 0.0).toFloat().coerceIn(-45f, 45f),
            rotate90Count = json.optInt("rotate90Count", 0).mod(4),
            flipHorizontal = json.optBoolean("flipHorizontal", false),
            cropAspect = CropAspect.fromId(json.optString("cropAspect", "original")),
            spotHeals = (currentParams?.spotHeals.orEmpty() + spotList).take(24)
        )

        val explanation = json.optString("explanation", "I cleaned up the lighting and colors for you! Slide the bar to compare Before and After ✨").trim()
        return PhotoFixAiResult(explanation, params)
    }

    @OptIn(PublicPreviewAPI::class)
    suspend fun synthesizeSpeech(text: String, voiceStyle: VoiceStyle): TtsAudioData? {
        val cleaned = cleanMarkdownForSpeech(text).take(1200)
        if (cleaned.isBlank()) return null
        return try {
            val ttsModel = Firebase.ai.generativeModel(
                modelName = "gemini-3.1-flash-tts-preview",
                generationConfig = generationConfig {
                    responseModalities = listOf(ResponseModality.AUDIO)
                    speechConfig = SpeechConfig(voice = Voice(voiceStyle.geminiVoiceName))
                }
            )
            val response = withTimeout(18_000L) {
                ttsModel.generateContent(
                    "Read this aloud naturally, warmly, and casually like a real friend speaking:\n$cleaned"
                )
            }
            val candidateParts = response.candidates.firstOrNull()?.content?.parts.orEmpty()
            val audioPart = candidateParts.filterIsInstance<InlineDataPart>().firstOrNull()
            if (audioPart != null && audioPart.inlineData.isNotEmpty()) {
                TtsAudioData(audioPart.inlineData, audioPart.mimeType)
            } else null
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.w(TAG, "Gemini TTS unavailable, falling back to on-device TTS: ${e.message}")
            null
        }
    }

    suspend fun generateChatTitle(firstPrompt: String): String {
        val fallbackTitle = firstPrompt.trim().replace("\n", " ").take(42).ifBlank { "New chat" }
        return try {
            val resp = withTimeout(8_000L) {
                fastModel.generateContent(
                    "Give a concise 2 to 5 word chat title (no quotes, no punctuation, no emojis) for: \"$firstPrompt\""
                )
            }
            resp.text?.trim()?.removeSurrounding("\"")?.take(48)?.ifBlank { fallbackTitle } ?: fallbackTitle
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            fallbackTitle
        }
    }

    private val studyDeckSchema = Schema.obj(
        properties = mapOf(
            "title" to Schema.string(description = "Concise study deck title (3-6 words)"),
            "flashcards" to Schema.array(
                items = Schema.obj(
                    properties = mapOf(
                        "front" to Schema.string(description = "Clear question, formula, or concept prompt"),
                        "back" to Schema.string(description = "Concise, accurate answer or definition"),
                        "hint" to Schema.string(description = "Short helpful memory hint")
                    )
                ),
                description = "Flashcards if type is flashcard, otherwise empty array"
            ),
            "questions" to Schema.array(
                items = Schema.obj(
                    properties = mapOf(
                        "question" to Schema.string(description = "Exam-style multiple choice question"),
                        "options" to Schema.array(Schema.string(), description = "Exactly 4 distinct choices"),
                        "correctIndex" to Schema.integer(description = "0-based index of the right answer (0..3)"),
                        "explanation" to Schema.string(description = "Friendly 1-2 sentence explanation")
                    )
                ),
                description = "Multiple-choice questions if type is quiz, otherwise empty array"
            )
        )
    )

    private val studyPrimaryModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-4-hydrogen",
            generationConfig = generationConfig {
                responseMimeType = "application/json"
                responseSchema = studyDeckSchema
                maxOutputTokens = 4096
                thinkingConfig = thinkingConfig { thinkingLevel = ThinkingLevel.LOW }
            },
            safetySettings = RELAXED_CHAT_SAFETY_SETTINGS
        )
    }

    private val studyFallbackModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-3.5-flash-lite",
            generationConfig = generationConfig {
                responseMimeType = "application/json"
                responseSchema = studyDeckSchema
                maxOutputTokens = 4096
                thinkingConfig = thinkingConfig { thinkingLevel = ThinkingLevel.MINIMAL }
            },
            safetySettings = RELAXED_CHAT_SAFETY_SETTINGS
        )
    }

    suspend fun generateStudyDeck(
        topic: String,
        subject: String,
        track: LebaneseTrack,
        type: StudyDeckType,
        itemCount: Int = 6,
        sourceDocument: DocumentAttachment? = null
    ): StudyDeckRecord {
        val count = itemCount.coerceIn(4, 10)
        val instruction = content {
            sourceDocument?.let { doc ->
                if (doc.isPdf && doc.rawBytes != null && doc.rawBytes.isNotEmpty()) {
                    inlineData(doc.rawBytes, "application/pdf")
                } else if (!doc.extractedText.isNullOrBlank()) {
                    text("Reference notes (${doc.displayName}):\n${doc.extractedText.take(24_000)}")
                }
            }
            text(
                """
                You are an encouraging Lebanese official exam tutor (${track.label} - ${track.description}).
                Generate a high-yield ${if (type == StudyDeckType.FLASHCARD) "flashcard deck" else "multiple-choice quiz"} with EXACTLY $count items.
                Subject: $subject
                Topic: $topic
                Align accurately with the Lebanese MEHE/CRDP curriculum conventions where applicable.
                If generating flashcards, populate "flashcards" and leave "questions" empty.
                If generating a quiz, populate "questions" (each with 4 clear choices and a valid correctIndex 0..3) and leave "flashcards" empty.
                Keep wording clear, exam-focused, and student-friendly.
                """.trimIndent()
            )
        }

        val rawJson = runWithFallback(studyPrimaryModel, studyFallbackModel) { model ->
            val buf = StringBuilder()
            model.generateContentStream(instruction).collect { chunk ->
                buf.append(chunk.text.orEmpty())
            }
            val out = buf.toString()
            if (out.isBlank()) throw EmptyReplyException()
            out
        }

        return parseStudyDeckJson(
            rawJson = rawJson,
            fallbackTitle = topic.trim().ifBlank { "$subject Review" }.take(60),
            subject = subject,
            trackId = track.id,
            type = type
        )
    }

    suspend fun fetchDailyBriefing(category: NewsCategory): NewsBriefingCache {
        val todayStr = java.text.SimpleDateFormat("EEEE, MMMM d, yyyy", java.util.Locale.US)
            .format(java.util.Date())
        val systemPrompt = """
            You are SuperAI's live daily briefing desk. Today is $todayStr.
            Return ONLY a valid JSON object with NO extra commentary before or after it:
            {"items":[{"title":"Short headline","summary":"1-2 crisp friendly sentences","dateLabel":"Today / Dec 26","sourceName":"Publisher","sourceUrl":"https://..."}]}
            Include 5 fresh, accurate, high-impact items for the requested category. Keep tone objective, clear, and easy to scan.
        """.trimIndent()

        val userPrompt = "Give me 5 ${category.queryHint} as of $todayStr. Format strictly as the JSON object."
        val groundingAllowed = System.currentTimeMillis() >= searchUnavailableUntilMs

        val collectFromModel: suspend (GenerativeModel, Boolean) -> Pair<String, List<Pair<String, String>>> = { model, captureSources ->
            val acc = StringBuilder()
            val sources = mutableListOf<Pair<String, String>>() // uri to title
            val seen = mutableSetOf<String>()
            val gotFirst = java.util.concurrent.atomic.AtomicBoolean(false)
            try {
                coroutineScope {
                    val streamJob = async {
                        model.generateContentStream(content("user") { text(userPrompt) }).collect { chunk ->
                            val delta = chunk.text
                            if (!delta.isNullOrEmpty()) {
                                gotFirst.set(true)
                                acc.append(delta)
                            }
                            if (captureSources) {
                                chunk.candidates.firstOrNull()?.groundingMetadata?.groundingChunks?.forEach { gChunk ->
                                    val web = gChunk.web
                                    val uri = web?.uri
                                    if (!uri.isNullOrBlank() && uri.startsWith("http") && seen.add(uri)) {
                                        val title = web.title?.takeIf { it.isNotBlank() }
                                            ?: web.domain?.takeIf { it.isNotBlank() }
                                            ?: "Source"
                                        sources.add(uri to title)
                                    }
                                }
                            }
                        }
                    }
                    val watchdog = async {
                        delay(12_000L)
                        if (!gotFirst.get()) streamJob.cancel(FirstChunkTimeoutException())
                    }
                    try {
                        streamJob.await()
                    } finally {
                        watchdog.cancel()
                    }
                }
            } catch (e: FirstChunkTimeoutException) {
                currentCoroutineContext().ensureActive()
                throw GroundedFallbackRequiredException("Briefing timed out waiting for first chunk")
            } catch (e: ResponseStoppedException) {
                if (acc.trim().length < 60) throw e
            }
            acc.toString() to sources
        }

        if (groundingAllowed) {
            try {
                val groundedModel = buildChatModel(
                    modelName = "gemini-3.5-flash-lite",
                    level = ThinkingLevel.MINIMAL,
                    systemPrompt = systemPrompt,
                    withGoogleSearch = true
                )
                val (raw, sources) = withTimeout(25_000L) { collectFromModel(groundedModel, true) }
                val items = parseDailyBriefingJson(raw, category, sources)
                if (items.isNotEmpty()) {
                    return NewsBriefingCache(
                        category = category,
                        items = items,
                        fetchedAtMillis = System.currentTimeMillis(),
                        isLiveGrounded = true
                    )
                }
            } catch (e: CancellationException) {
                if (e !is TimeoutCancellationException) throw e
                currentCoroutineContext().ensureActive()
                Log.w(TAG, "Briefing grounded search timed out; trying backup model", e)
            } catch (e: Exception) {
                if (!isTransientAiFailure(e) && e !is GroundedFallbackRequiredException) {
                    searchUnavailableUntilMs = System.currentTimeMillis() + GROUNDING_COOLDOWN_MS
                }
                Log.w(TAG, "Briefing grounded search failed (${e.message}); trying backup model")
            }
        }

        // Backup ungrounded briefing so weak 3G/cooldown users still get fresh structured highlights
        val backupModel = buildChatModel(
            modelName = "gemini-4-hydrogen",
            level = ThinkingLevel.LOW,
            systemPrompt = systemPrompt + "\nIf real-time breaking updates aren't available, give 5 recent context/major stories and note clearly that live web search is temporarily paused.",
            withGoogleSearch = false
        )
        val (rawBackup, _) = withTimeout(25_000L) { collectFromModel(backupModel, false) }
        val backupItems = parseDailyBriefingJson(rawBackup, category, emptyList())
        if (backupItems.isEmpty()) {
            throw IllegalStateException("Couldn't load the ${category.label} briefing right now — tap Retry.")
        }
        return NewsBriefingCache(
            category = category,
            items = backupItems,
            fetchedAtMillis = System.currentTimeMillis(),
            isLiveGrounded = false
        )
    }

    suspend fun runEverydayTool(
        kind: ToolKind,
        inputText: String,
        target: TranslateTarget = TranslateTarget.ARABIC_LB,
        tone: RewriteTone = RewriteTone.FRIENDLY,
        platform: SocialPlatform = SocialPlatform.INSTAGRAM,
        socialHandle: String = "",
        onChunk: (String) -> Unit
    ): String {
        val cleanInput = inputText.trim()
        if (cleanInput.isEmpty()) throw IllegalArgumentException("Type or paste some text first.")

        val handleNote = socialHandle.trim().takeIf { it.isNotEmpty() }?.let {
            " The user's handle is @$it — weave it in naturally only if it fits."
        }.orEmpty()

        val instruction = when (kind) {
            ToolKind.TRANSLATE -> """
                Translate the text below into ${target.promptLabel}.
                Keep the exact meaning, vibe, and emotion natural (never robotic).
                Output ONLY the translation without preamble.

                Text:
                $cleanInput
            """.trimIndent()

            ToolKind.REWRITE -> """
                Rewrite the text below to be ${tone.instruction}.
                Keep the user's core message intact and match the original language (English, Arabic, Lebanese Arabic, or Franco).
                Output ONLY the rewritten version without commentary.

                Text:
                $cleanInput
            """.trimIndent()

            ToolKind.CAPTIONS -> """
                Create 4 catchy, ready-to-post ${platform.label} options (captions/bios) inspired by the topic below.
                Format as a clean numbered list (1. ... 2. ... 3. ... 4. ...). Include tasteful emojis and 2-3 relevant hashtags at the end of captions.$handleNote
                Match the language of the input naturally.

                Topic / Vibe:
                $cleanInput
            """.trimIndent()
        }

        val toolPrimary = Firebase.ai.generativeModel(
            modelName = "gemini-3.5-flash-lite",
            generationConfig = generationConfig {
                maxOutputTokens = 2048
                thinkingConfig = thinkingConfig { thinkingLevel = ThinkingLevel.MINIMAL }
            },
            safetySettings = RELAXED_CHAT_SAFETY_SETTINGS
        )
        val toolBackup = Firebase.ai.generativeModel(
            modelName = "gemini-4-hydrogen",
            generationConfig = generationConfig {
                maxOutputTokens = 2048
                thinkingConfig = thinkingConfig { thinkingLevel = ThinkingLevel.LOW }
            },
            safetySettings = RELAXED_CHAT_SAFETY_SETTINGS
        )

        val result = runWithFallback(toolPrimary, toolBackup) { model ->
            val buf = StringBuilder()
            try {
                model.generateContentStream(content("user") { text(instruction) }).collect { chunk ->
                    val delta = chunk.text
                    if (!delta.isNullOrEmpty()) {
                        buf.append(delta)
                        onChunk(buf.toString())
                    }
                }
            } catch (e: ResponseStoppedException) {
                if (buf.trim().length < 20) throw e
            }
            val out = buf.toString().trim()
            if (out.isEmpty()) throw EmptyReplyException()
            out
        }
        return result
    }

    companion object {
        fun parseDailyBriefingJson(
            raw: String,
            category: NewsCategory,
            fallbackSources: List<Pair<String, String>> = emptyList()
        ): List<NewsHeadline> {
            val trimmed = raw.trim()
            if (trimmed.isEmpty()) return emptyList()

            val stripped = trimmed
                .removePrefix("```json")
                .removePrefix("```")
                .removeSuffix("```")
                .trim()

            // Try parsing strict JSON object first (even if wrapped in brief text)
            val parsedFromJson = runCatching {
                val startIdx = stripped.indexOf('{')
                val endIdx = stripped.lastIndexOf('}')
                if (startIdx < 0 || endIdx <= startIdx) return@runCatching emptyList<NewsHeadline>()
                val obj = JSONObject(stripped.substring(startIdx, endIdx + 1))
                val arr = obj.optJSONArray("items") ?: obj.optJSONArray("headlines") ?: return@runCatching emptyList<NewsHeadline>()
                buildList {
                    for (i in 0 until arr.length()) {
                        val item = arr.optJSONObject(i) ?: continue
                        val title = item.optString("title").trim()
                        val summary = item.optString("summary").trim()
                        if (title.isNotEmpty() && summary.isNotEmpty()) {
                            val rawUrl = item.optString("sourceUrl").trim()
                            val validUrl = if (rawUrl.startsWith("http")) rawUrl
                            else fallbackSources.getOrNull(i)?.first.orEmpty()
                            val rawSrc = item.optString("sourceName").trim()
                            val finalSrc = rawSrc.ifBlank {
                                fallbackSources.getOrNull(i)?.second.orEmpty()
                            }
                            add(
                                NewsHeadline(
                                    id = "${category.id}_${i}_${title.hashCode()}",
                                    title = title.take(120),
                                    summary = summary.take(320),
                                    dateLabel = item.optString("dateLabel").trim().take(32),
                                    sourceName = finalSrc.take(40),
                                    sourceUrl = validUrl
                                )
                            )
                        }
                    }
                }
            }.getOrDefault(emptyList())

            if (parsedFromJson.isNotEmpty()) return parsedFromJson.take(7)

            // Safe markdown-bullet fallback so malformed model responses still render cleanly
            val lines = stripped.lines()
                .map { it.trim() }
                .filter { it.startsWith("-") || it.startsWith("*") || Regex("^\\d+\\.").containsMatchIn(it) }
                .map { it.replace(Regex("^([-*]|\\d+\\.)\\s*"), "").replace("**", "").trim() }
                .filter { it.length >= 16 }

            if (lines.isNotEmpty()) {
                return lines.take(5).mapIndexed { idx, line ->
                    val sep = listOf(" — ", " - ", ": ").firstOrNull { it in line }
                    val title = if (sep != null) line.substringBefore(sep).trim() else line.take(72)
                    val summary = if (sep != null) line.substringAfter(sep).trim().ifBlank { line } else line
                    NewsHeadline(
                        id = "${category.id}_md_${idx}_${title.hashCode()}",
                        title = title.take(120),
                        summary = summary.take(320),
                        dateLabel = "Recent",
                        sourceName = fallbackSources.getOrNull(idx)?.second.orEmpty(),
                        sourceUrl = fallbackSources.getOrNull(idx)?.first.orEmpty()
                    )
                }
            }

            return emptyList()
        }

        fun parseStudyDeckJson(
            rawJson: String,
            fallbackTitle: String,
            subject: String,
            trackId: String,
            type: StudyDeckType
        ): StudyDeckRecord {
            val cleaned = rawJson.trim()
                .removePrefix("```json")
                .removePrefix("```")
                .removeSuffix("```")
                .trim()
            val json = JSONObject(cleaned)
            val title = json.optString("title", fallbackTitle).trim().ifBlank { fallbackTitle }.take(70)
            val flashcards = mutableListOf<FlashcardItem>()
            json.optJSONArray("flashcards")?.let { arr ->
                for (i in 0 until arr.length()) {
                    val o = arr.optJSONObject(i) ?: continue
                    val front = o.optString("front").trim()
                    val back = o.optString("back").trim()
                    if (front.isNotEmpty() && back.isNotEmpty()) {
                        flashcards.add(
                            FlashcardItem(
                                id = "c_${i}_${front.hashCode()}",
                                front = front,
                                back = back,
                                hint = o.optString("hint", "").trim()
                            )
                        )
                    }
                }
            }
            val questions = mutableListOf<QuizQuestionItem>()
            json.optJSONArray("questions")?.let { arr ->
                for (i in 0 until arr.length()) {
                    val o = arr.optJSONObject(i) ?: continue
                    val qText = o.optString("question").trim()
                    val opts = mutableListOf<String>()
                    o.optJSONArray("options")?.let { oArr ->
                        for (k in 0 until oArr.length()) {
                            val opt = oArr.optString(k).trim()
                            if (opt.isNotEmpty()) opts.add(opt)
                        }
                    }
                    if (qText.isNotEmpty() && opts.size >= 2) {
                        val idx = o.optInt("correctIndex", 0).coerceIn(0, opts.lastIndex)
                        questions.add(
                            QuizQuestionItem(
                                id = "q_${i}_${qText.hashCode()}",
                                question = qText,
                                options = opts,
                                correctIndex = idx,
                                explanation = o.optString("explanation", "").trim()
                            )
                        )
                    }
                }
            }
            if (type == StudyDeckType.FLASHCARD && flashcards.isEmpty()) {
                throw IllegalStateException("Couldn't generate flashcards for that topic. Try a slightly clearer topic!")
            }
            if (type == StudyDeckType.QUIZ && questions.isEmpty()) {
                throw IllegalStateException("Couldn't generate quiz questions for that topic. Try again!")
            }
            val now = System.currentTimeMillis()
            return StudyDeckRecord(
                id = java.util.UUID.randomUUID().toString().replace("-", "").take(20),
                title = title,
                subject = subject,
                trackId = trackId,
                type = type,
                flashcards = flashcards,
                questions = questions,
                createdAtMillis = now,
                lastStudiedAtMillis = now
            )
        }

        /**
         * Ensures chat history strictly satisfies Gemini's multi-turn contract:
         *  - Starts with a "user" turn (drops any leading "model" turns)
         *  - Strictly alternates user -> model -> user -> model (merges consecutive same-role entries)
         *  - Ends with a "model" turn so the upcoming user prompt never creates consecutive "user" turns
         */
        fun normalizeGeminiHistory(
            historyMessages: List<ChatMessageUi>,
            maxTurns: Int = 14
        ): List<Pair<String, String>> {
            val cleaned = mutableListOf<Pair<String, String>>()
            for (msg in historyMessages) {
                val t = msg.text.trim()
                if (t.isEmpty() || msg.error != null) continue
                val role = if (msg.role == "assistant") "model" else "user"
                if (cleaned.isEmpty() && role == "model") continue
                if (cleaned.isNotEmpty() && cleaned.last().first == role) {
                    val merged = cleaned.last().second + "\n\n" + t
                    cleaned[cleaned.lastIndex] = role to merged
                } else {
                    cleaned.add(role to t)
                }
            }
            while (cleaned.isNotEmpty() && cleaned.last().first == "user") {
                cleaned.removeAt(cleaned.lastIndex)
            }
            var sliced = if (cleaned.size > maxTurns) cleaned.takeLast(maxTurns) else cleaned
            while (sliced.isNotEmpty() && sliced.first().first == "model") {
                sliced = sliced.drop(1)
            }
            return sliced
        }

        fun shouldUseLiveWebSearch(
            prompt: String,
            historyMessages: List<ChatMessageUi> = emptyList()
        ): Boolean {
            val trimmed = prompt.trim()
            if (trimmed.isEmpty()) return false
            val p = trimmed.lowercase()
            if (PURE_CASUAL_REGEX.matches(p)) return false
            if (LIVE_SEARCH_REGEX.containsMatchIn(p)) return true
            if (ARABIC_LIVE_SEARCH_TERMS.any { it in trimmed }) return true
            if (p.length <= 100 && FOLLOW_UP_SEARCH_REGEX.containsMatchIn(p)) {
                val prevUser = historyMessages.lastOrNull { it.role == "user" }?.text.orEmpty()
                if (prevUser.isNotBlank() && shouldUseLiveWebSearch(prevUser, emptyList())) {
                    return true
                }
            }
            return false
        }

        fun cleanMarkdownForSpeech(raw: String): String = raw
            .replace(Regex("```[\\s\\S]*?```"), " code snippet ")
            .replace(Regex("`([^`]*)`"), "$1")
            .replace(Regex("[*_~#>]+"), "")
            .replace(Regex("\\[([^\\]]+)]\\([^)]+\\)"), "$1")
            .replace(Regex("\\s+"), " ")
            .trim()
    }
}
