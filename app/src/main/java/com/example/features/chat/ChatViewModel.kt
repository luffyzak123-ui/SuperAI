package com.example.features.chat

import android.graphics.Bitmap
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.AiService
import com.example.data.ChatDataStore
import com.example.data.ChatFolder
import com.example.data.ChatMessageUi
import com.example.data.ChatMode
import com.example.data.ConversationRecord
import com.example.data.DocumentAttachment
import com.example.data.EmojiVibe
import com.example.data.FavoriteMessageItem
import com.example.data.LanguageVibe
import com.example.data.LebaneseTrack
import com.example.data.MemoryCategory
import com.example.data.MemoryRecord
import com.example.data.ModelPreset
import com.example.data.PhotoEditParams
import com.example.data.PhotoFixSession
import com.example.data.SettingsPreferences
import com.example.data.SystemPrompts
import com.example.data.AppThemePalette
import com.example.data.BubbleStyle
import com.example.data.PersonalityStyle
import com.example.data.ReplyLength
import com.example.data.TextScale
import com.example.data.ThemeMode
import com.example.data.UserSettings
import com.example.data.VoiceStyle
import com.example.features.photo.PhotoRepairEngine
import com.example.util.ChatExportFormatter
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.util.UUID

private const val TAG = "ChatViewModel"

class ChatViewModel(
    private val repository: ChatDataStore,
    val aiService: AiService,
    private val prefs: SettingsPreferences
) : ViewModel() {

    val settings: StateFlow<UserSettings> = prefs.settingsFlow.stateIn(
        scope = viewModelScope,
        started = SharingStarted.Eagerly,
        initialValue = UserSettings()
    )

    val conversations: StateFlow<List<ConversationRecord>> = repository.observeConversations()
        .catch { error ->
            val fsError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (fsError == null && error is CancellationException) throw error
            Log.e(TAG, "Failed to observe conversations", fsError ?: error)
            emit(emptyList())
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000L),
            initialValue = emptyList()
        )

    val memories: StateFlow<List<MemoryRecord>> = repository.observeMemories()
        .catch { error ->
            val fsError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (fsError == null && error is CancellationException) throw error
            Log.e(TAG, "Failed to observe memories", fsError ?: error)
            emit(emptyList())
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000L),
            initialValue = emptyList()
        )

    private val _activeConversationId = MutableStateFlow<String?>(null)
    val activeConversationId: StateFlow<String?> = _activeConversationId.asStateFlow()

    private val _messages = MutableStateFlow<List<ChatMessageUi>>(emptyList())
    val messages: StateFlow<List<ChatMessageUi>> = _messages.asStateFlow()

    private val _isTemporaryMode = MutableStateFlow(false)
    val isTemporaryMode: StateFlow<Boolean> = _isTemporaryMode.asStateFlow()

    private val _chatMode = MutableStateFlow(ChatMode.GENERAL)
    val chatMode: StateFlow<ChatMode> = _chatMode.asStateFlow()

    private val _modelPreset = MutableStateFlow(ModelPreset.AUTO)
    val modelPreset: StateFlow<ModelPreset> = _modelPreset.asStateFlow()

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private val _activeFolderFilter = MutableStateFlow<String?>(null)
    val activeFolderFilter: StateFlow<String?> = _activeFolderFilter.asStateFlow()

    private val _messageSearchHits = MutableStateFlow<Map<String, String>>(emptyMap())
    val messageSearchHits: StateFlow<Map<String, String>> = _messageSearchHits.asStateFlow()

    private var messageSearchJob: Job? = null

    private val _composerText = MutableStateFlow("")
    val composerText: StateFlow<String> = _composerText.asStateFlow()

    private val _pendingAttachments = MutableStateFlow<List<Bitmap>>(emptyList())
    val pendingAttachments: StateFlow<List<Bitmap>> = _pendingAttachments.asStateFlow()

    private val _isGenerating = MutableStateFlow(false)
    val isGenerating: StateFlow<Boolean> = _isGenerating.asStateFlow()

    private val _snackbarMessage = MutableStateFlow<String?>(null)
    val snackbarMessage: StateFlow<String?> = _snackbarMessage.asStateFlow()

    private val _editingPhotoSession = MutableStateFlow<PhotoFixSession?>(null)
    val editingPhotoSession: StateFlow<PhotoFixSession?> = _editingPhotoSession.asStateFlow()

    private val _forcePhotoFixNext = MutableStateFlow(false)
    val forcePhotoFixNext: StateFlow<Boolean> = _forcePhotoFixNext.asStateFlow()

    val favorites: StateFlow<List<FavoriteMessageItem>> = repository.observeFavorites()
        .catch { error ->
            if (error is CancellationException) throw error
            Log.e(TAG, "Failed to observe favorites", error)
            emit(emptyList())
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000L),
            initialValue = emptyList()
        )

    private val _pendingDocument = MutableStateFlow<DocumentAttachment?>(null)
    val pendingDocument: StateFlow<DocumentAttachment?> = _pendingDocument.asStateFlow()

    // In-memory cache of local photo-fix sessions & user attachments (keeps cloud cost $0)
    private val localPhotoFixSessions = mutableMapOf<String, PhotoFixSession>()
    private val localUserAttachments = mutableMapOf<String, List<Bitmap>>()
    private var lastPhotoFixSession: PhotoFixSession? = null

    private var messagesObserveJob: Job? = null
    private var generationJob: Job? = null
    private var editorRenderJob: Job? = null

    init {
        viewModelScope.launch {
            settings.collect { s ->
                if (_activeConversationId.value == null && !_isGenerating.value && _messages.value.isEmpty()) {
                    _modelPreset.value = s.defaultModelPreset
                    _chatMode.value = s.defaultChatMode
                }
            }
        }
    }

    fun updateComposerText(text: String) {
        _composerText.value = text
    }

    fun appendDictatedText(spoken: String) {
        val current = _composerText.value.trimEnd()
        _composerText.value = if (current.isEmpty()) spoken else "$current $spoken"
    }

    fun addAttachment(bitmap: Bitmap) {
        if (_pendingAttachments.value.size < 4) {
            _pendingAttachments.value = _pendingAttachments.value + bitmap
        } else {
            _snackbarMessage.value = "You can attach up to 4 photos at once."
        }
    }

    fun removeAttachment(index: Int) {
        val list = _pendingAttachments.value.toMutableList()
        if (index in list.indices) {
            list.removeAt(index)
            _pendingAttachments.value = list
        }
    }

    fun setPendingDocument(doc: DocumentAttachment?) {
        _pendingDocument.value = doc
    }

    fun clearPendingDocument() {
        _pendingDocument.value = null
    }

    fun setForcePhotoFixNext(enabled: Boolean) {
        _forcePhotoFixNext.value = enabled
    }

    fun setSearchQuery(q: String) {
        _searchQuery.value = q
        runDebouncedMessageSearch(q)
    }

    fun setChatMode(mode: ChatMode) {
        _chatMode.value = mode
    }

    fun setModelPreset(preset: ModelPreset) {
        _modelPreset.value = preset
        viewModelScope.launch { prefs.updateDefaultModelPreset(preset) }
    }

    fun toggleTemporaryMode() {
        val next = !_isTemporaryMode.value
        stopGeneration()
        messagesObserveJob?.cancel()
        _isTemporaryMode.value = next
        _activeConversationId.value = null
        _messages.value = emptyList()
        _pendingAttachments.value = emptyList()
        _forcePhotoFixNext.value = false
        lastPhotoFixSession = null
    }

    fun startNewChat(mode: ChatMode? = null, temporary: Boolean = false) {
        stopGeneration()
        messagesObserveJob?.cancel()
        _isTemporaryMode.value = temporary
        _chatMode.value = mode ?: settings.value.defaultChatMode
        _activeConversationId.value = null
        _messages.value = emptyList()
        _pendingAttachments.value = emptyList()
        _forcePhotoFixNext.value = false
        lastPhotoFixSession = null
    }

    fun selectConversation(convId: String) {
        if (convId == _activeConversationId.value && !_isTemporaryMode.value) return
        stopGeneration()
        _isTemporaryMode.value = false
        _activeConversationId.value = convId
        lastPhotoFixSession = null

        val conv = conversations.value.firstOrNull { it.id == convId }
        if (conv != null) {
            _chatMode.value = ChatMode.fromId(conv.mode)
            _modelPreset.value = ModelPreset.fromId(conv.modelId)
        }

        messagesObserveJob?.cancel()
        messagesObserveJob = viewModelScope.launch {
            repository.observeMessages(convId)
                .catch { error ->
                    val fsError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (fsError == null && error is CancellationException) throw error
                    Log.e(TAG, "Failed to observe messages", fsError ?: error)
                    _snackbarMessage.value = "Couldn't load messages right now."
                }
                .collect { records ->
                    if (_isGenerating.value) return@collect
                    _messages.value = records.map { rec ->
                        val fix = localPhotoFixSessions[rec.id]
                        if (fix != null) lastPhotoFixSession = fix
                        ChatMessageUi(
                            id = rec.id,
                            role = rec.role,
                            text = rec.text,
                            attachmentCount = rec.attachmentCount.toInt(),
                            attachedBitmaps = localUserAttachments[rec.id].orEmpty(),
                            photoFixSession = fix,
                            hasPhotoFixFlag = rec.hasPhotoFix,
                            memoryHint = rec.memoryHint,
                            feedback = rec.feedback,
                            modelLabel = rec.modelLabel,
                            isBookmarked = rec.isBookmarked,
                            timestampMillis = rec.createdAt?.toDate()?.time ?: System.currentTimeMillis()
                        )
                    }
                }
        }
    }

    fun sendMessage(
        overrideText: String? = null,
        isVoiceTurn: Boolean = false,
        onVoiceReplyReady: ((String) -> Unit)? = null,
        onAutoReadReply: ((String, String) -> Unit)? = null
    ) {
        val text = (overrideText ?: _composerText.value).trim()
        val attachments = if (overrideText != null) emptyList() else _pendingAttachments.value
        val attachedDoc = if (overrideText != null) null else _pendingDocument.value
        if (text.isBlank() && attachments.isEmpty() && attachedDoc == null) return
        if (_isGenerating.value) return

        val shouldForcePhotoFix = _forcePhotoFixNext.value
        _forcePhotoFixNext.value = false
        if (overrideText == null) {
            _composerText.value = ""
            _pendingAttachments.value = emptyList()
            _pendingDocument.value = null
        }

        val isTemp = _isTemporaryMode.value
        val activeMode = _chatMode.value
        val activePreset = _modelPreset.value
        val activeSettings = settings.value
        val activeMemories = if (isTemp) emptyList() else memories.value

        val tempUserMsgId = UUID.randomUUID().toString()
        val tempAssistantMsgId = UUID.randomUUID().toString()
        val priorHistory = _messages.value.toList()

        // Detect photo fix or follow-up edit intent
        val wantsNewPhotoFix = attachments.isNotEmpty() && attachedDoc == null &&
            (shouldForcePhotoFix || looksLikePhotoFixRequest(text))
        val wantsFollowUpFix = attachments.isEmpty() && attachedDoc == null &&
            lastPhotoFixSession != null &&
            looksLikeFollowUpPhotoEdit(text)

        val resolvedUserText = text.ifBlank {
            when {
                attachedDoc != null -> "Summarize ${attachedDoc.displayName} and highlight the key points!"
                wantsNewPhotoFix -> "Fix this photo for me ✨"
                else -> "Look at this photo"
            }
        }
        val userMsgUi = ChatMessageUi(
            id = tempUserMsgId,
            role = "user",
            text = resolvedUserText,
            attachmentCount = attachments.size,
            attachedBitmaps = attachments,
            attachedDocName = attachedDoc?.displayName
        )
        val assistantPlaceholder = ChatMessageUi(
            id = tempAssistantMsgId,
            role = "assistant",
            text = "",
            modelLabel = activePreset.title,
            streaming = true
        )
        _messages.value = priorHistory + userMsgUi + assistantPlaceholder
        _isGenerating.value = true

        generationJob = viewModelScope.launch {
            try {
                val initialConvId = _activeConversationId.value
                val isFirstTurn = priorHistory.isEmpty()

                // Fire Firestore conversation creation & user message save IN PARALLEL with Gemini!
                // Zero network wait before the user's reply starts streaming.
                val convAndUserDeferred = if (!isTemp) {
                    async {
                        var resolvedConvId = initialConvId
                        if (resolvedConvId == null) {
                            val quickTitle = text.ifBlank { "Photo chat" }.take(48)
                            repository.createConversation(
                                title = quickTitle,
                                modelPreset = activePreset,
                                mode = activeMode,
                                preview = userMsgUi.text
                            ).onSuccess {
                                resolvedConvId = it
                                _activeConversationId.value = it
                            }.onFailure {
                                _snackbarMessage.value = "Sync unavailable — continuing in session."
                            }
                        }
                        resolvedConvId?.let { cId ->
                            repository.addMessage(
                                conversationId = cId,
                                role = "user",
                                text = userMsgUi.text,
                                attachmentCount = attachments.size
                            ).onSuccess { savedId ->
                                if (attachments.isNotEmpty()) {
                                    localUserAttachments[savedId] = attachments
                                }
                            }
                        }
                        resolvedConvId
                    }
                } else {
                    if (attachments.isNotEmpty()) {
                        localUserAttachments[tempUserMsgId] = attachments
                    }
                    null
                }

                var finalReplyText = ""
                var generatedPhotoFix: PhotoFixSession? = null

                if (wantsNewPhotoFix || wantsFollowUpFix) {
                    val prevSession = lastPhotoFixSession
                    val targetOriginal = if (wantsNewPhotoFix) attachments.first() else prevSession?.originalBitmap
                        ?: throw IllegalStateException("Please attach a photo first so I can fix it!")
                    val currentParams = if (wantsFollowUpFix) prevSession?.params else null

                    val aiFix = aiService.diagnoseAndFixPhoto(
                        bitmap = targetOriginal,
                        userRequest = userMsgUi.text,
                        currentParams = currentParams
                    )
                    val editedBitmap = PhotoRepairEngine.applyEdits(targetOriginal, aiFix.params)
                    val newSession = PhotoFixSession(
                        id = UUID.randomUUID().toString(),
                        originalBitmap = targetOriginal,
                        editedBitmap = editedBitmap,
                        params = aiFix.params,
                        undoStack = if (currentParams != null) listOf(currentParams) else emptyList(),
                        summary = aiFix.explanation
                    )
                    generatedPhotoFix = newSession
                    lastPhotoFixSession = newSession
                    finalReplyText = aiFix.explanation

                    _messages.value = _messages.value.map {
                        if (it.id == tempAssistantMsgId) {
                            it.copy(
                                text = finalReplyText,
                                photoFixSession = newSession,
                                hasPhotoFixFlag = true,
                                streaming = false
                            )
                        } else it
                    }
                } else {
                    val systemPrompt = SystemPrompts.buildChatSystemPrompt(
                        settings = activeSettings,
                        memories = activeMemories,
                        recentConversations = if (isTemp) emptyList() else conversations.value,
                        activeConversationId = initialConvId,
                        mode = activeMode,
                        isVoiceMode = isVoiceTurn
                    )
                    finalReplyText = aiService.streamChatReply(
                        preset = activePreset,
                        mode = activeMode,
                        systemPrompt = systemPrompt,
                        historyMessages = priorHistory,
                        userPrompt = userMsgUi.text,
                        attachedBitmaps = attachments,
                        attachedDocument = attachedDoc,
                        isVoiceMode = isVoiceTurn,
                        onStatus = { status ->
                            _messages.value = _messages.value.map {
                                if (it.id == tempAssistantMsgId) it.copy(statusLabel = status) else it
                            }
                        },
                        onChunk = { accumulated ->
                            _messages.value = _messages.value.map {
                                if (it.id == tempAssistantMsgId) it.copy(text = accumulated) else it
                            }
                        }
                    )
                    if (finalReplyText.isBlank()) {
                        throw IllegalStateException("Empty reply received. Please try again.")
                    }
                    _messages.value = _messages.value.map {
                        if (it.id == tempAssistantMsgId) it.copy(text = finalReplyText, streaming = false, statusLabel = null) else it
                    }
                }

                // Unlock composer immediately so user can send their next text with zero lag!
                _isGenerating.value = false

                // Voice callback triggers natural speech immediately
                if (isVoiceTurn && finalReplyText.isNotBlank()) {
                    onVoiceReplyReady?.invoke(finalReplyText)
                } else if (!isVoiceTurn && activeSettings.autoReadReplies && finalReplyText.isNotBlank()) {
                    onAutoReadReply?.invoke(tempAssistantMsgId, finalReplyText)
                }

                if (generatedPhotoFix != null && isTemp) {
                    localPhotoFixSessions[tempAssistantMsgId] = generatedPhotoFix
                }

                // Persist assistant reply, smart title & selective memory fully off the critical UI path
                val replySnapshot = finalReplyText
                val photoFixSnapshot = generatedPhotoFix
                viewModelScope.launch {
                    val resolvedConvId = convAndUserDeferred?.await()
                    var savedAssistantMsgId: String? = null

                    if (!isTemp && resolvedConvId != null) {
                        repository.addMessage(
                            conversationId = resolvedConvId,
                            role = "assistant",
                            text = replySnapshot,
                            hasPhotoFix = photoFixSnapshot != null,
                            modelLabel = activePreset.title
                        ).onSuccess { msgId ->
                            savedAssistantMsgId = msgId
                            if (photoFixSnapshot != null) {
                                localPhotoFixSessions[msgId] = photoFixSnapshot
                            }
                        }
                        repository.updateConversationMeta(
                            conversationId = resolvedConvId,
                            modelPreset = activePreset,
                            mode = activeMode,
                            lastPreview = replySnapshot
                        )
                        var chatTitleForRecap = conversations.value.firstOrNull { it.id == resolvedConvId }?.title
                            ?: userMsgUi.text.take(48)
                        if (isFirstTurn) {
                            launch {
                                val smartTitle = aiService.generateChatTitle(userMsgUi.text)
                                chatTitleForRecap = smartTitle
                                repository.updateConversationMeta(conversationId = resolvedConvId, title = smartTitle)
                            }
                        }

                        // Automatically save a recap of EVERYTHING talked about in this chat when enabled!
                        if (activeSettings.memoryEnabled && activeSettings.autoSaveChatRecaps) {
                            launch {
                                val fullThread = priorHistory + userMsgUi +
                                    assistantPlaceholder.copy(text = replySnapshot, streaming = false)
                                val recap = aiService.summarizeChatForMemory(chatTitleForRecap, fullThread)
                                if (!recap.isNullOrBlank()) {
                                    repository.upsertChatRecap(resolvedConvId, recap)
                                }
                            }
                        }
                    }

                    // Quiet background selective personal-fact extraction (About Me memory)
                    if (!isTemp && activeSettings.memoryEnabled && userMsgUi.text.length >= 6) {
                        val extracted = aiService.extractMemoryIfNeeded(userMsgUi.text, memories.value)
                        if (extracted != null && extracted.shouldSave) {
                            repository.addMemory(extracted.category, extracted.factText, source = "auto")
                                .onSuccess {
                                    val hint = extracted.factText
                                    val savedMsgId = savedAssistantMsgId
                                    _messages.value = _messages.value.map {
                                        if (it.id == tempAssistantMsgId || it.id == savedMsgId) {
                                            it.copy(memoryHint = hint)
                                        } else it
                                    }
                                    if (resolvedConvId != null && savedMsgId != null) {
                                        repository.updateMessage(
                                            conversationId = resolvedConvId,
                                            messageId = savedMsgId,
                                            memoryHint = hint
                                        )
                                    }
                                }
                        }
                    }
                }
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "AI generation timed out", e)
                markMessageError(tempAssistantMsgId, "That took too long — tap Retry to try again.")
            } catch (e: CancellationException) {
                _messages.value = _messages.value.map {
                    if (it.id == tempAssistantMsgId) it.copy(streaming = false, statusLabel = null) else it
                }
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Generation failed", e)
                val friendlyMsg = when {
                    e is IllegalStateException && !e.message.isNullOrBlank() -> e.message!!
                    e.message?.contains("app check", ignoreCase = true) == true ||
                        e.message?.contains("403") == true ->
                        "Verification hiccup — please reopen the app and try again."
                    e.message?.contains("network", ignoreCase = true) == true ||
                        e.message?.contains("unable to resolve host", ignoreCase = true) == true ->
                        "Looks like you're offline — check your connection and tap Retry."
                    e.message?.contains("quota", ignoreCase = true) == true ||
                        e.message?.contains("429") == true ->
                        "SuperAI is a bit busy right now — give it a second and tap Retry!"
                    else -> e.localizedMessage?.take(140) ?: "Something went wrong. Please tap Retry."
                }
                markMessageError(tempAssistantMsgId, friendlyMsg)
            } finally {
                _isGenerating.value = false
            }
        }
    }

    private fun markMessageError(msgId: String, message: String) {
        _messages.value = _messages.value.map {
            if (it.id == msgId) it.copy(streaming = false, statusLabel = null, error = message) else it
        }
    }

    fun stopGeneration() {
        generationJob?.cancel()
        generationJob = null
        _isGenerating.value = false
        _messages.value = _messages.value.map { it.copy(streaming = false, statusLabel = null) }
    }

    fun regenerateLastReply() {
        if (_isGenerating.value) return
        val list = _messages.value
        val lastUserIdx = list.indexOfLast { it.role == "user" }
        if (lastUserIdx < 0) return
        val lastUser = list[lastUserIdx]
        val trailingIds = list.drop(lastUserIdx).map { it.id }
        val convId = _activeConversationId.value
        if (!_isTemporaryMode.value && convId != null && trailingIds.isNotEmpty()) {
            viewModelScope.launch { repository.deleteMessages(convId, trailingIds) }
        }
        val trimmedHistory = list.take(lastUserIdx)
        _messages.value = trimmedHistory
        sendMessage(overrideText = lastUser.text)
    }

    /**
     * Edits any sent user message, removes the outdated AI reply (and any turns below it)
     * so conversation history stays consistent, and streams a brand-new AI reply.
     */
    fun editAndResendMessage(messageId: String, newText: String) {
        val cleaned = newText.trim()
        if (cleaned.isEmpty() || _isGenerating.value) return
        val list = _messages.value
        val idx = list.indexOfFirst { it.id == messageId && it.role == "user" }
        if (idx < 0) return

        val toDeleteIds = list.drop(idx).map { it.id }
        val convId = _activeConversationId.value
        if (!_isTemporaryMode.value && convId != null && toDeleteIds.isNotEmpty()) {
            viewModelScope.launch { repository.deleteMessages(convId, toDeleteIds) }
        }
        _messages.value = list.take(idx)
        sendMessage(overrideText = cleaned)
    }

    fun togglePinConversation(conversationId: String, pinned: Boolean) {
        viewModelScope.launch {
            repository.updateConversationMeta(conversationId = conversationId, isPinned = pinned)
                .onSuccess {
                    _snackbarMessage.value = if (pinned) "Chat pinned to top" else "Chat unpinned"
                }
        }
    }

    fun setFolderFilter(folderKey: String?) {
        _activeFolderFilter.value = folderKey
    }

    fun moveConversationToFolder(conversationId: String, folder: ChatFolder) {
        viewModelScope.launch {
            repository.updateConversationMeta(conversationId = conversationId, folder = folder.id)
                .onSuccess {
                    _snackbarMessage.value = "Moved to ${folder.emoji} ${folder.label}"
                }
        }
    }

    fun runDebouncedMessageSearch(query: String) {
        messageSearchJob?.cancel()
        val trimmed = query.trim()
        if (trimmed.length < 2) {
            _messageSearchHits.value = emptyMap()
            return
        }
        messageSearchJob = viewModelScope.launch {
            kotlinx.coroutines.delay(280L)
            val ids = conversations.value.take(20).map { it.id }
            val hits = runCatching {
                repository.searchMessagesByText(trimmed, ids)
            }.getOrDefault(emptyMap())
            _messageSearchHits.value = hits
        }
    }

    fun toggleBookmarkMessage(msg: ChatMessageUi) {
        val convId = _activeConversationId.value
        if (_isTemporaryMode.value || convId == null) {
            _snackbarMessage.value = "Favorites are saved in regular chats (not Temporary)."
            return
        }
        val nextBookmarked = !msg.isBookmarked
        _messages.value = _messages.value.map {
            if (it.id == msg.id) it.copy(isBookmarked = nextBookmarked) else it
        }
        val convTitle = conversations.value.firstOrNull { it.id == convId }?.title ?: "Saved chat"
        val fav = FavoriteMessageItem(
            id = msg.id,
            conversationId = convId,
            conversationTitle = convTitle,
            role = msg.role,
            text = msg.text
        )
        viewModelScope.launch {
            repository.updateMessage(convId, msg.id, isBookmarked = nextBookmarked)
            repository.setFavorite(fav, nextBookmarked)
            _snackbarMessage.value = if (nextBookmarked) "Saved to Favorites ⭐" else "Removed from Favorites"
        }
    }

    fun removeFavorite(item: FavoriteMessageItem) {
        _messages.value = _messages.value.map {
            if (it.id == item.id) it.copy(isBookmarked = false) else it
        }
        viewModelScope.launch {
            repository.setFavorite(item, bookmarked = false)
            repository.updateMessage(item.conversationId, item.id, isBookmarked = false)
            _snackbarMessage.value = "Removed from Favorites"
        }
    }

    fun exportConversationMarkdown(convId: String? = null): String {
        val targetId = convId ?: _activeConversationId.value
        val title = conversations.value.firstOrNull { it.id == targetId }?.title ?: "SuperAI Chat"
        return ChatExportFormatter.formatConversationAsMarkdown(title, _messages.value)
    }

    suspend fun exportConversationMarkdownAsync(convId: String): String {
        if (convId == _activeConversationId.value) {
            return exportConversationMarkdown(convId)
        }
        val title = conversations.value.firstOrNull { it.id == convId }?.title ?: "SuperAI Chat"
        val loaded = runCatching { repository.observeMessages(convId).firstOrNull().orEmpty() }
            .getOrDefault(emptyList())
            .map { rec ->
                ChatMessageUi(
                    id = rec.id,
                    role = rec.role,
                    text = rec.text,
                    timestampMillis = rec.createdAt?.toDate()?.time ?: System.currentTimeMillis()
                )
            }
        return ChatExportFormatter.formatConversationAsMarkdown(title, loaded)
    }

    fun toggleMessageFeedback(messageId: String, feedback: String) {
        _messages.value = _messages.value.map {
            if (it.id == messageId) it.copy(feedback = feedback) else it
        }
        val convId = _activeConversationId.value
        if (!_isTemporaryMode.value && convId != null) {
            viewModelScope.launch {
                repository.updateMessage(convId, messageId, feedback = feedback)
            }
        }
    }

    // --- Photo Fix Editor ---
    fun openPhotoEditor(session: PhotoFixSession) {
        _editingPhotoSession.value = session
    }

    fun closePhotoEditor() {
        _editingPhotoSession.value = null
    }

    fun updatePhotoEditParams(newParams: PhotoEditParams, pushUndo: Boolean) {
        val current = _editingPhotoSession.value ?: return
        val nextUndo = if (pushUndo) (current.undoStack + current.params).takeLast(20) else current.undoStack
        val nextRedo = if (pushUndo) emptyList() else current.redoStack
        val interim = current.copy(params = newParams, undoStack = nextUndo, redoStack = nextRedo)
        _editingPhotoSession.value = interim

        editorRenderJob?.cancel()
        editorRenderJob = viewModelScope.launch {
            val rendered = PhotoRepairEngine.applyEdits(current.originalBitmap, newParams)
            val updated = interim.copy(editedBitmap = rendered)
            _editingPhotoSession.value = updated
            syncPhotoSessionIntoMessages(updated)
        }
    }

    fun undoPhotoEdit() {
        val current = _editingPhotoSession.value ?: return
        val prev = current.undoStack.lastOrNull() ?: return
        val updatedParams = prev
        val nextUndo = current.undoStack.dropLast(1)
        val nextRedo = (current.redoStack + current.params).takeLast(20)
        reRenderEditor(current, updatedParams, nextUndo, nextRedo)
    }

    fun redoPhotoEdit() {
        val current = _editingPhotoSession.value ?: return
        val next = current.redoStack.lastOrNull() ?: return
        val nextRedo = current.redoStack.dropLast(1)
        val nextUndo = (current.undoStack + current.params).takeLast(20)
        reRenderEditor(current, next, nextUndo, nextRedo)
    }

    fun resetPhotoEdit() {
        val current = _editingPhotoSession.value ?: return
        reRenderEditor(
            current,
            PhotoEditParams(),
            (current.undoStack + current.params).takeLast(20),
            emptyList()
        )
    }

    private fun reRenderEditor(
        current: PhotoFixSession,
        params: PhotoEditParams,
        undo: List<PhotoEditParams>,
        redo: List<PhotoEditParams>
    ) {
        editorRenderJob?.cancel()
        editorRenderJob = viewModelScope.launch {
            val rendered = PhotoRepairEngine.applyEdits(current.originalBitmap, params)
            val updated = current.copy(
                params = params,
                editedBitmap = rendered,
                undoStack = undo,
                redoStack = redo
            )
            _editingPhotoSession.value = updated
            syncPhotoSessionIntoMessages(updated)
        }
    }

    private fun syncPhotoSessionIntoMessages(updated: PhotoFixSession) {
        lastPhotoFixSession = updated
        localPhotoFixSessions.entries.filter { it.value.id == updated.id }.forEach {
            localPhotoFixSessions[it.key] = updated
        }
        _messages.value = _messages.value.map { msg ->
            if (msg.photoFixSession?.id == updated.id) msg.copy(photoFixSession = updated) else msg
        }
    }

    // --- Drawer & Settings Actions ---
    fun renameConversation(convId: String, title: String) {
        viewModelScope.launch {
            repository.updateConversationMeta(convId, title = title)
                .onSuccess { _snackbarMessage.value = "Chat renamed" }
                .onFailure { _snackbarMessage.value = "Couldn't rename chat." }
        }
    }

    fun deleteConversation(convId: String) {
        viewModelScope.launch {
            repository.deleteConversation(convId)
                .onSuccess {
                    if (_activeConversationId.value == convId) {
                        startNewChat()
                    }
                    _snackbarMessage.value = "Chat deleted"
                }
                .onFailure { _snackbarMessage.value = "Couldn't delete chat." }
        }
    }

    fun clearAllChats() {
        viewModelScope.launch {
            repository.clearAllConversations()
                .onSuccess {
                    startNewChat()
                    _snackbarMessage.value = "All chats cleared"
                }
                .onFailure { _snackbarMessage.value = "Couldn't clear chats." }
        }
    }

    fun addMemory(category: MemoryCategory, factText: String) {
        viewModelScope.launch {
            repository.addMemory(category, factText, source = "manual")
                .onSuccess { _snackbarMessage.value = "Memory saved" }
                .onFailure { _snackbarMessage.value = "Couldn't save memory." }
        }
    }

    fun updateMemory(memoryId: String, category: MemoryCategory, factText: String) {
        viewModelScope.launch {
            repository.updateMemory(memoryId, category, factText)
                .onSuccess { _snackbarMessage.value = "Memory updated" }
                .onFailure { _snackbarMessage.value = "Couldn't update memory." }
        }
    }

    fun deleteMemory(memoryId: String) {
        viewModelScope.launch {
            repository.deleteMemory(memoryId)
                .onSuccess { _snackbarMessage.value = "Memory deleted" }
                .onFailure { _snackbarMessage.value = "Couldn't delete memory." }
        }
    }

    fun clearAllMemories() {
        viewModelScope.launch {
            repository.clearAllMemories()
                .onSuccess { _snackbarMessage.value = "All memories cleared" }
                .onFailure { _snackbarMessage.value = "Couldn't clear memories." }
        }
    }

    fun clearPersonalMemories() {
        viewModelScope.launch {
            repository.clearMemoriesByScope(chatRecapsOnly = false)
                .onSuccess { _snackbarMessage.value = "Personal memories cleared" }
                .onFailure { _snackbarMessage.value = "Couldn't clear personal memories." }
        }
    }

    fun clearChatRecaps() {
        viewModelScope.launch {
            repository.clearMemoriesByScope(chatRecapsOnly = true)
                .onSuccess { _snackbarMessage.value = "Chat memory cleared" }
                .onFailure { _snackbarMessage.value = "Couldn't clear chat memory." }
        }
    }

    fun updateThemeMode(mode: ThemeMode) {
        viewModelScope.launch { prefs.updateThemeMode(mode) }
    }

    fun updateThemePalette(palette: AppThemePalette) {
        viewModelScope.launch { prefs.updateThemePalette(palette) }
    }

    fun updateBubbleStyle(style: BubbleStyle) {
        viewModelScope.launch { prefs.updateBubbleStyle(style) }
    }

    fun updateAmbientEffects(enabled: Boolean) {
        viewModelScope.launch { prefs.updateAmbientEffects(enabled) }
    }

    fun updateShowTimestamps(enabled: Boolean) {
        viewModelScope.launch { prefs.updateShowTimestamps(enabled) }
    }

    fun updateHapticsEnabled(enabled: Boolean) {
        viewModelScope.launch { prefs.updateHapticsEnabled(enabled) }
    }

    fun updateTextScale(scale: TextScale) {
        viewModelScope.launch { prefs.updateTextScale(scale) }
    }

    fun updateMemoryEnabled(enabled: Boolean) {
        viewModelScope.launch { prefs.updateMemoryEnabled(enabled) }
    }

    fun updateAutoSaveChatRecaps(enabled: Boolean) {
        viewModelScope.launch { prefs.updateAutoSaveChatRecaps(enabled) }
    }

    fun updatePersonalityStyle(style: PersonalityStyle) {
        viewModelScope.launch { prefs.updatePersonalityStyle(style) }
    }

    fun updateReplyLength(length: ReplyLength) {
        viewModelScope.launch { prefs.updateReplyLength(length) }
    }

    fun updateAutoReadReplies(enabled: Boolean) {
        viewModelScope.launch { prefs.updateAutoReadReplies(enabled) }
    }

    fun updateDefaultModelPreset(preset: ModelPreset) {
        _modelPreset.value = preset
        viewModelScope.launch { prefs.updateDefaultModelPreset(preset) }
    }

    fun updateDefaultChatMode(mode: ChatMode) {
        _chatMode.value = mode
        viewModelScope.launch { prefs.updateDefaultChatMode(mode) }
    }

    fun resetSettingsToDefaults() {
        viewModelScope.launch {
            prefs.resetToDefaults()
            _snackbarMessage.value = "Settings reset to defaults"
        }
    }

    fun savePersonalization(
        nickname: String,
        customInstructions: String,
        track: LebaneseTrack,
        languageVibe: LanguageVibe,
        emojiVibe: EmojiVibe
    ) {
        viewModelScope.launch {
            prefs.updatePersonalization(nickname, customInstructions, track, languageVibe, emojiVibe)
            _snackbarMessage.value = "Preferences saved"
        }
    }

    fun saveVoiceSettings(style: VoiceStyle, speed: Float, autoListen: Boolean) {
        viewModelScope.launch { prefs.updateVoiceSettings(style, speed, autoListen) }
    }

    fun saveSocialLinks(ig: String, tiktok: String, xHandle: String, whatsapp: String) {
        viewModelScope.launch {
            prefs.updateSocialLinks(ig, tiktok, xHandle, whatsapp)
            _snackbarMessage.value = "Socials updated"
        }
    }

    fun showToast(msg: String) {
        _snackbarMessage.value = msg
    }

    fun consumeSnackbar() {
        _snackbarMessage.value = null
    }

    fun cleanupListeners() {
        stopGeneration()
        messageSearchJob?.cancel()
        messagesObserveJob?.cancel()
    }

    private fun looksLikePhotoFixRequest(prompt: String): Boolean {
        val p = prompt.lowercase()
        val keywords = listOf(
            "fix", "edit", "bright", "dark", "warm", "cool", "color", "colour", "shadow",
            "highlight", "contrast", "sharp", "blur", "smooth", "skin", "pimple", "blemish",
            "crop", "rotate", "straight", "flip", "filter", "black and white", "b&w", "bw",
            "lighting", "exposure", "yellow", "vibrant", "instagram", "portrait", "enhance",
            "clean up", "retouch", "glare", "remove spot"
        )
        return keywords.any { it in p }
    }

    private fun looksLikeFollowUpPhotoEdit(prompt: String): Boolean {
        val p = prompt.trim().lowercase()
        // Only treat short, explicit tweak requests as follow-up photo edits so normal chat isn't hijacked
        if (p.length > 60) return false
        val lastAssistantHadPhoto = _messages.value.lastOrNull { it.role == "assistant" }?.photoFixSession != null
        val mentionsPhoto = listOf("photo", "pic", "picture", "image", "edit", "crop", "filter").any { it in p }
        if (!lastAssistantHadPhoto && !mentionsPhoto) return false
        val followUps = listOf(
            "warmer", "cooler", "brighter", "darker", "sharper", "more blur", "less blur",
            "undo crop", "black and white", "more contrast", "less contrast", "vibrance",
            "saturation", "rotate", "straighten", "flip", "vignette", "fix it more",
            "make it pop", "too yellow", "too bright", "too dark", "reset photo"
        )
        return followUps.any { it in p }
    }
}
