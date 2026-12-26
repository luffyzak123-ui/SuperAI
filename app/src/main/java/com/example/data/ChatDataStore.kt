package com.example.data

import kotlinx.coroutines.flow.Flow

interface ChatDataStore {
    fun observeConversations(): Flow<List<ConversationRecord>>
    fun observeMessages(conversationId: String): Flow<List<MessageRecord>>
    fun observeMemories(): Flow<List<MemoryRecord>>

    suspend fun createConversation(
        title: String,
        modelPreset: ModelPreset,
        mode: ChatMode,
        preview: String
    ): Result<String>

    suspend fun updateConversationMeta(
        conversationId: String,
        title: String? = null,
        modelPreset: ModelPreset? = null,
        mode: ChatMode? = null,
        lastPreview: String? = null,
        isPinned: Boolean? = null,
        folder: String? = null
    ): Result<Unit>

    suspend fun deleteConversation(conversationId: String): Result<Unit>
    suspend fun clearAllConversations(): Result<Unit>
    suspend fun searchMessagesByText(query: String, conversationIds: List<String>): Map<String, String> = emptyMap()

    suspend fun addMessage(
        conversationId: String,
        role: String,
        text: String,
        attachmentCount: Int = 0,
        hasPhotoFix: Boolean = false,
        memoryHint: String? = null,
        modelLabel: String? = null
    ): Result<String>

    suspend fun updateMessage(
        conversationId: String,
        messageId: String,
        text: String? = null,
        hasPhotoFix: Boolean? = null,
        memoryHint: String? = null,
        feedback: String? = null,
        isBookmarked: Boolean? = null
    ): Result<Unit>

    suspend fun deleteMessage(conversationId: String, messageId: String): Result<Unit>
    suspend fun deleteMessages(conversationId: String, messageIds: List<String>): Result<Unit>

    fun observeFavorites(): Flow<List<FavoriteMessageItem>>
    suspend fun setFavorite(item: FavoriteMessageItem, bookmarked: Boolean): Result<Unit>

    suspend fun addMemory(
        category: MemoryCategory,
        factText: String,
        source: String = "auto"
    ): Result<String>

    suspend fun upsertChatRecap(
        conversationId: String,
        summaryText: String
    ): Result<String>

    suspend fun updateMemory(
        memoryId: String,
        category: MemoryCategory,
        factText: String
    ): Result<Unit>

    suspend fun deleteMemory(memoryId: String): Result<Unit>
    suspend fun clearAllMemories(): Result<Unit>
    suspend fun clearMemoriesByScope(chatRecapsOnly: Boolean): Result<Unit>
}
