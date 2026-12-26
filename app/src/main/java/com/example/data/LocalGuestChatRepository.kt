package com.example.data

import android.content.Context
import android.util.Log
import com.google.firebase.Timestamp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.util.Date
import java.util.UUID

private const val GUEST_TAG = "GuestLocalStore"
private const val GUEST_SESSION_FILE = "superai_guest_session.json"
private const val GUEST_DATA_FILE = "superai_guest_store.json"

/**
 * Tracks the active guest session strictly inside Android's `noBackupFilesDir`.
 * Because this directory is never backed up by Android Auto Backup or device-to-device
 * transfer, the guest session stays active while the app remains installed and is
 * automatically wiped when the app is uninstalled and reinstalled.
 */
object GuestSessionManager {
    private val lock = Any()

    private fun sessionFile(context: Context): File =
        File(context.applicationContext.noBackupFilesDir, GUEST_SESSION_FILE)

    fun isGuestActive(context: Context): Boolean = synchronized(lock) {
        val file = sessionFile(context)
        if (!file.exists()) return false
        return try {
            val json = JSONObject(file.readText())
            json.optBoolean("active", false) && json.optString("guestId", "").isNotBlank()
        } catch (e: Exception) {
            Log.w(GUEST_TAG, "Failed to read guest session file: ${e.message}")
            false
        }
    }

    fun getOrCreateGuestId(context: Context): String = synchronized(lock) {
        val file = sessionFile(context)
        val existingId = if (file.exists()) {
            runCatching { JSONObject(file.readText()).optString("guestId", "") }.getOrDefault("")
        } else ""
        val id = existingId.ifBlank { "guest_${UUID.randomUUID().toString().replace("-", "").take(16)}" }
        writeAtomic(
            file,
            JSONObject()
                .put("active", true)
                .put("guestId", id)
                .put("updatedAtMs", System.currentTimeMillis())
                .toString()
        )
        id
    }

    fun setGuestInactive(context: Context): Unit = synchronized(lock) {
        val file = sessionFile(context)
        if (!file.exists()) return
        val existingId = runCatching { JSONObject(file.readText()).optString("guestId", "") }.getOrDefault("")
        if (existingId.isBlank()) {
            file.delete()
        } else {
            writeAtomic(
                file,
                JSONObject()
                    .put("active", false)
                    .put("guestId", existingId)
                    .put("updatedAtMs", System.currentTimeMillis())
                    .toString()
            )
        }
    }

    fun wipeAllGuestData(context: Context) = synchronized(lock) {
        val dir = context.applicationContext.noBackupFilesDir
        runCatching { File(dir, GUEST_SESSION_FILE).delete() }
        runCatching { File(dir, GUEST_DATA_FILE).delete() }
        runCatching { File(dir, "$GUEST_DATA_FILE.tmp").delete() }
        runCatching { File(dir, "$GUEST_SESSION_FILE.tmp").delete() }
    }

    fun exportSnapshot(context: Context): GuestMigrationSnapshot? = synchronized(lock) {
        val dataFile = File(context.applicationContext.noBackupFilesDir, GUEST_DATA_FILE)
        if (!dataFile.exists()) return null
        return try {
            val root = JSONObject(dataFile.readText())
            val guestId = root.optString("guestId", "guest")
            val convs = mutableListOf<ConversationRecord>()
            root.optJSONArray("conversations")?.let { arr ->
                for (i in 0 until arr.length()) {
                    val o = arr.optJSONObject(i) ?: continue
                    convs.add(
                        ConversationRecord(
                            id = o.optString("id"),
                            userId = guestId,
                            title = o.optString("title", "New chat"),
                            modelId = o.optString("modelId", ModelPreset.AUTO.id),
                            mode = o.optString("mode", ChatMode.GENERAL.id),
                            lastMessagePreview = o.optString("lastMessagePreview", ""),
                            isPinned = o.optBoolean("isPinned", false),
                            folder = o.optString("folder", ChatFolder.GENERAL.id),
                            createdAt = Timestamp(Date(o.optLong("createdAtMs", System.currentTimeMillis()))),
                            updatedAt = Timestamp(Date(o.optLong("updatedAtMs", System.currentTimeMillis())))
                        )
                    )
                }
            }
            val msgMap = mutableMapOf<String, MutableList<MessageRecord>>()
            root.optJSONArray("messages")?.let { arr ->
                for (i in 0 until arr.length()) {
                    val o = arr.optJSONObject(i) ?: continue
                    val convId = o.optString("conversationId")
                    if (convId.isBlank()) continue
                    msgMap.getOrPut(convId) { mutableListOf() }.add(
                        MessageRecord(
                            id = o.optString("id"),
                            userId = guestId,
                            role = o.optString("role", "user"),
                            text = o.optString("text", ""),
                            attachmentCount = o.optLong("attachmentCount", 0L),
                            hasPhotoFix = o.optBoolean("hasPhotoFix", false),
                            memoryHint = o.optString("memoryHint").takeIf { it.isNotBlank() && !o.isNull("memoryHint") },
                            feedback = o.optString("feedback").takeIf { it.isNotBlank() && !o.isNull("feedback") },
                            modelLabel = o.optString("modelLabel").takeIf { it.isNotBlank() && !o.isNull("modelLabel") },
                            isBookmarked = o.optBoolean("isBookmarked", false),
                            createdAt = Timestamp(Date(o.optLong("createdAtMs", System.currentTimeMillis())))
                        )
                    )
                }
            }
            val mems = mutableListOf<MemoryRecord>()
            root.optJSONArray("memories")?.let { arr ->
                for (i in 0 until arr.length()) {
                    val o = arr.optJSONObject(i) ?: continue
                    mems.add(
                        MemoryRecord(
                            id = o.optString("id"),
                            userId = guestId,
                            category = o.optString("category", MemoryCategory.ABOUT.id),
                            factText = o.optString("factText", ""),
                            source = o.optString("source", "auto"),
                            createdAt = Timestamp(Date(o.optLong("createdAtMs", System.currentTimeMillis()))),
                            updatedAt = Timestamp(Date(o.optLong("updatedAtMs", System.currentTimeMillis())))
                        )
                    )
                }
            }
            GuestMigrationSnapshot(
                guestId = guestId,
                conversations = convs,
                messagesByConversation = msgMap.mapValues { (_, list) -> list.sortedBy { it.createdAt?.toDate()?.time ?: 0L } },
                memories = mems
            ).takeIf { it.hasData }
        } catch (e: Exception) {
            Log.w(GUEST_TAG, "Failed to read guest snapshot for migration: ${e.message}")
            null
        }
    }

    internal fun writeAtomic(target: File, content: String) {
        target.parentFile?.mkdirs()
        val tmp = File(target.parentFile, "${target.name}.tmp")
        tmp.writeText(content)
        if (!tmp.renameTo(target)) {
            target.writeText(content)
            tmp.delete()
        }
    }
}

private data class GuestConv(
    val id: String,
    val userId: String,
    val title: String,
    val modelId: String,
    val mode: String,
    val lastMessagePreview: String,
    val isPinned: Boolean = false,
    val folder: String = ChatFolder.GENERAL.id,
    val createdAtMs: Long,
    val updatedAtMs: Long
) {
    fun toRecord(): ConversationRecord = ConversationRecord(
        id = id,
        userId = userId,
        title = title,
        modelId = modelId,
        mode = mode,
        lastMessagePreview = lastMessagePreview,
        isPinned = isPinned,
        folder = folder,
        createdAt = Timestamp(Date(createdAtMs)),
        updatedAt = Timestamp(Date(updatedAtMs))
    )
}

private data class GuestMsg(
    val id: String,
    val conversationId: String,
    val userId: String,
    val role: String,
    val text: String,
    val attachmentCount: Long,
    val hasPhotoFix: Boolean,
    val memoryHint: String?,
    val feedback: String?,
    val modelLabel: String?,
    val isBookmarked: Boolean = false,
    val createdAtMs: Long
) {
    fun toRecord(): MessageRecord = MessageRecord(
        id = id,
        userId = userId,
        role = role,
        text = text,
        attachmentCount = attachmentCount,
        hasPhotoFix = hasPhotoFix,
        memoryHint = memoryHint,
        feedback = feedback,
        modelLabel = modelLabel,
        isBookmarked = isBookmarked,
        createdAt = Timestamp(Date(createdAtMs))
    )
}

private data class GuestMem(
    val id: String,
    val userId: String,
    val category: String,
    val factText: String,
    val source: String,
    val createdAtMs: Long,
    val updatedAtMs: Long
) {
    fun toRecord(): MemoryRecord = MemoryRecord(
        id = id,
        userId = userId,
        category = category,
        factText = factText,
        source = source,
        createdAt = Timestamp(Date(createdAtMs)),
        updatedAt = Timestamp(Date(updatedAtMs))
    )
}

private data class GuestSnapshot(
    val conversations: List<GuestConv> = emptyList(),
    val messages: List<GuestMsg> = emptyList(),
    val memories: List<GuestMem> = emptyList(),
    val favorites: List<FavoriteMessageItem> = emptyList()
)

/**
 * Device-local implementation of [ChatDataStore] for Guest mode.
 * Stored exclusively in `context.noBackupFilesDir` so it persists across app restarts
 * while installed, never touches Firestore, and is permanently erased on uninstall.
 */
class LocalGuestChatRepository(
    context: Context,
    private val guestId: String
) : ChatDataStore {

    private val dataFile = File(context.applicationContext.noBackupFilesDir, GUEST_DATA_FILE)
    private val writeMutex = Mutex()
    private val state = MutableStateFlow(loadFromDisk())

    private fun generateSafeDocId(): String =
        UUID.randomUUID().toString().replace("-", "").take(24)

    private fun loadFromDisk(): GuestSnapshot {
        if (!dataFile.exists()) return GuestSnapshot()
        return try {
            val root = JSONObject(dataFile.readText())
            val convs = mutableListOf<GuestConv>()
            root.optJSONArray("conversations")?.let { arr ->
                for (i in 0 until arr.length()) {
                    val o = arr.optJSONObject(i) ?: continue
                    convs.add(
                        GuestConv(
                            id = o.optString("id"),
                            userId = o.optString("userId", guestId),
                            title = o.optString("title", "New chat"),
                            modelId = o.optString("modelId", ModelPreset.AUTO.id),
                            mode = o.optString("mode", ChatMode.GENERAL.id),
                            lastMessagePreview = o.optString("lastMessagePreview", ""),
                            isPinned = o.optBoolean("isPinned", false),
                            folder = o.optString("folder", ChatFolder.GENERAL.id),
                            createdAtMs = o.optLong("createdAtMs", System.currentTimeMillis()),
                            updatedAtMs = o.optLong("updatedAtMs", System.currentTimeMillis())
                        )
                    )
                }
            }

            val msgs = mutableListOf<GuestMsg>()
            root.optJSONArray("messages")?.let { arr ->
                for (i in 0 until arr.length()) {
                    val o = arr.optJSONObject(i) ?: continue
                    msgs.add(
                        GuestMsg(
                            id = o.optString("id"),
                            conversationId = o.optString("conversationId"),
                            userId = o.optString("userId", guestId),
                            role = o.optString("role", "user"),
                            text = o.optString("text", ""),
                            attachmentCount = o.optLong("attachmentCount", 0L),
                            hasPhotoFix = o.optBoolean("hasPhotoFix", false),
                            memoryHint = o.optString("memoryHint").takeIf { it.isNotBlank() && !o.isNull("memoryHint") },
                            feedback = o.optString("feedback").takeIf { it.isNotBlank() && !o.isNull("feedback") },
                            modelLabel = o.optString("modelLabel").takeIf { it.isNotBlank() && !o.isNull("modelLabel") },
                            isBookmarked = o.optBoolean("isBookmarked", false),
                            createdAtMs = o.optLong("createdAtMs", System.currentTimeMillis())
                        )
                    )
                }
            }

            val mems = mutableListOf<GuestMem>()
            root.optJSONArray("memories")?.let { arr ->
                for (i in 0 until arr.length()) {
                    val o = arr.optJSONObject(i) ?: continue
                    mems.add(
                        GuestMem(
                            id = o.optString("id"),
                            userId = o.optString("userId", guestId),
                            category = o.optString("category", MemoryCategory.ABOUT.id),
                            factText = o.optString("factText", ""),
                            source = o.optString("source", "auto"),
                            createdAtMs = o.optLong("createdAtMs", System.currentTimeMillis()),
                            updatedAtMs = o.optLong("updatedAtMs", System.currentTimeMillis())
                        )
                    )
                }
            }

            val favs = mutableListOf<FavoriteMessageItem>()
            root.optJSONArray("favorites")?.let { arr ->
                for (i in 0 until arr.length()) {
                    val o = arr.optJSONObject(i) ?: continue
                    favs.add(
                        FavoriteMessageItem(
                            id = o.optString("id"),
                            conversationId = o.optString("conversationId"),
                            conversationTitle = o.optString("conversationTitle", "Chat"),
                            role = o.optString("role", "assistant"),
                            text = o.optString("text", ""),
                            createdAtMillis = o.optLong("createdAtMs", System.currentTimeMillis())
                        )
                    )
                }
            }

            GuestSnapshot(convs, msgs, mems, favs)
        } catch (e: Exception) {
            Log.e(GUEST_TAG, "Failed to load guest store; starting clean", e)
            GuestSnapshot()
        }
    }

    private suspend fun mutateAndPersist(transform: (GuestSnapshot) -> GuestSnapshot) {
        withContext(Dispatchers.IO) {
            writeMutex.withLock {
                val updated = transform(state.value)
                val convArr = JSONArray()
                updated.conversations.forEach { c ->
                    convArr.put(
                        JSONObject()
                            .put("id", c.id)
                            .put("userId", c.userId)
                            .put("title", c.title)
                            .put("modelId", c.modelId)
                            .put("mode", c.mode)
                            .put("lastMessagePreview", c.lastMessagePreview)
                            .put("isPinned", c.isPinned)
                            .put("folder", c.folder)
                            .put("createdAtMs", c.createdAtMs)
                            .put("updatedAtMs", c.updatedAtMs)
                    )
                }

                val msgArr = JSONArray()
                updated.messages.forEach { m ->
                    msgArr.put(
                        JSONObject()
                            .put("id", m.id)
                            .put("conversationId", m.conversationId)
                            .put("userId", m.userId)
                            .put("role", m.role)
                            .put("text", m.text)
                            .put("attachmentCount", m.attachmentCount)
                            .put("hasPhotoFix", m.hasPhotoFix)
                            .put("memoryHint", m.memoryHint ?: JSONObject.NULL)
                            .put("feedback", m.feedback ?: JSONObject.NULL)
                            .put("modelLabel", m.modelLabel ?: JSONObject.NULL)
                            .put("isBookmarked", m.isBookmarked)
                            .put("createdAtMs", m.createdAtMs)
                    )
                }

                val memArr = JSONArray()
                updated.memories.forEach { mem ->
                    memArr.put(
                        JSONObject()
                            .put("id", mem.id)
                            .put("userId", mem.userId)
                            .put("category", mem.category)
                            .put("factText", mem.factText)
                            .put("source", mem.source)
                            .put("createdAtMs", mem.createdAtMs)
                            .put("updatedAtMs", mem.updatedAtMs)
                    )
                }

                val favArr = JSONArray()
                updated.favorites.forEach { f ->
                    favArr.put(
                        JSONObject()
                            .put("id", f.id)
                            .put("conversationId", f.conversationId)
                            .put("conversationTitle", f.conversationTitle)
                            .put("role", f.role)
                            .put("text", f.text)
                            .put("createdAtMs", f.createdAtMillis)
                    )
                }

                val root = JSONObject()
                    .put("version", 2)
                    .put("guestId", guestId)
                    .put("conversations", convArr)
                    .put("messages", msgArr)
                    .put("memories", memArr)
                    .put("favorites", favArr)

                GuestSessionManager.writeAtomic(dataFile, root.toString())
                state.value = updated
            }
        }
    }

    override fun observeConversations(): Flow<List<ConversationRecord>> =
        state.map { snap ->
            snap.conversations
                .sortedByDescending { it.updatedAtMs }
                .map { it.toRecord() }
        }

    override fun observeMessages(conversationId: String): Flow<List<MessageRecord>> =
        state.map { snap ->
            snap.messages
                .filter { it.conversationId == conversationId }
                .sortedBy { it.createdAtMs }
                .map { it.toRecord() }
        }

    override fun observeMemories(): Flow<List<MemoryRecord>> =
        state.map { snap ->
            snap.memories
                .sortedByDescending { it.updatedAtMs }
                .map { it.toRecord() }
        }

    override suspend fun createConversation(
        title: String,
        modelPreset: ModelPreset,
        mode: ChatMode,
        preview: String
    ): Result<String> = runCatching {
        val convId = generateSafeDocId()
        val now = System.currentTimeMillis()
        val record = GuestConv(
            id = convId,
            userId = guestId,
            title = title.trim().ifBlank { "New chat" }.take(120),
            modelId = modelPreset.id,
            mode = mode.id,
            lastMessagePreview = preview.trim().replace("\n", " ").take(200),
            createdAtMs = now,
            updatedAtMs = now
        )
        mutateAndPersist { it.copy(conversations = it.conversations + record) }
        convId
    }

    override suspend fun updateConversationMeta(
        conversationId: String,
        title: String?,
        modelPreset: ModelPreset?,
        mode: ChatMode?,
        lastPreview: String?,
        isPinned: Boolean?,
        folder: String?
    ): Result<Unit> = runCatching {
        val now = System.currentTimeMillis()
        mutateAndPersist { snap ->
            snap.copy(
                conversations = snap.conversations.map { c ->
                    if (c.id == conversationId) {
                        c.copy(
                            title = title?.trim()?.ifBlank { "Untitled chat" }?.take(120) ?: c.title,
                            modelId = modelPreset?.id ?: c.modelId,
                            mode = mode?.id ?: c.mode,
                            lastMessagePreview = lastPreview?.trim()?.replace("\n", " ")?.take(200) ?: c.lastMessagePreview,
                            isPinned = isPinned ?: c.isPinned,
                            folder = folder?.let { ChatFolder.fromId(it).id } ?: c.folder,
                            updatedAtMs = now
                        )
                    } else c
                }
            )
        }
    }

    override suspend fun searchMessagesByText(
        query: String,
        conversationIds: List<String>
    ): Map<String, String> {
        val needle = query.trim().lowercase()
        if (needle.length < 2) return emptyMap()
        val allowed = if (conversationIds.isEmpty()) null else conversationIds.toSet()
        val hits = linkedMapOf<String, String>()
        state.value.messages
            .sortedByDescending { it.createdAtMs }
            .forEach { msg ->
                if (allowed != null && msg.conversationId !in allowed) return@forEach
                if (!hits.containsKey(msg.conversationId) && msg.text.lowercase().contains(needle)) {
                    hits[msg.conversationId] = buildSearchSnippet(msg.text, needle)
                }
            }
        return hits
    }

    override suspend fun deleteConversation(conversationId: String): Result<Unit> = runCatching {
        mutateAndPersist { snap ->
            snap.copy(
                conversations = snap.conversations.filterNot { it.id == conversationId },
                messages = snap.messages.filterNot { it.conversationId == conversationId }
            )
        }
    }

    override suspend fun clearAllConversations(): Result<Unit> = runCatching {
        mutateAndPersist { snap ->
            snap.copy(conversations = emptyList(), messages = emptyList())
        }
    }

    override suspend fun addMessage(
        conversationId: String,
        role: String,
        text: String,
        attachmentCount: Int,
        hasPhotoFix: Boolean,
        memoryHint: String?,
        modelLabel: String?
    ): Result<String> = runCatching {
        val msgId = generateSafeDocId()
        val msg = GuestMsg(
            id = msgId,
            conversationId = conversationId,
            userId = guestId,
            role = if (role == "assistant") "assistant" else "user",
            text = text.take(50000),
            attachmentCount = attachmentCount.coerceIn(0, 10).toLong(),
            hasPhotoFix = hasPhotoFix,
            memoryHint = memoryHint?.trim()?.takeIf { it.isNotEmpty() }?.take(220),
            feedback = null,
            modelLabel = modelLabel?.trim()?.takeIf { it.isNotEmpty() }?.take(40),
            createdAtMs = System.currentTimeMillis()
        )
        mutateAndPersist { it.copy(messages = it.messages + msg) }
        msgId
    }

    override suspend fun updateMessage(
        conversationId: String,
        messageId: String,
        text: String?,
        hasPhotoFix: Boolean?,
        memoryHint: String?,
        feedback: String?,
        isBookmarked: Boolean?
    ): Result<Unit> = runCatching {
        mutateAndPersist { snap ->
            snap.copy(
                messages = snap.messages.map { m ->
                    if (m.conversationId == conversationId && m.id == messageId) {
                        m.copy(
                            text = text?.take(50000) ?: m.text,
                            hasPhotoFix = hasPhotoFix ?: m.hasPhotoFix,
                            memoryHint = if (!memoryHint.isNullOrBlank()) memoryHint.trim().take(220) else m.memoryHint,
                            feedback = if (feedback == "like" || feedback == "dislike") feedback else m.feedback,
                            isBookmarked = isBookmarked ?: m.isBookmarked
                        )
                    } else m
                }
            )
        }
    }

    override suspend fun deleteMessage(conversationId: String, messageId: String): Result<Unit> = runCatching {
        mutateAndPersist { snap ->
            snap.copy(
                messages = snap.messages.filterNot { it.conversationId == conversationId && it.id == messageId }
            )
        }
    }

    override suspend fun deleteMessages(conversationId: String, messageIds: List<String>): Result<Unit> = runCatching {
        if (messageIds.isEmpty()) return@runCatching
        val idSet = messageIds.toSet()
        mutateAndPersist { snap ->
            snap.copy(
                messages = snap.messages.filterNot { it.conversationId == conversationId && it.id in idSet }
            )
        }
    }

    override fun observeFavorites(): Flow<List<FavoriteMessageItem>> =
        state.map { snap -> snap.favorites.sortedByDescending { it.createdAtMillis } }

    override suspend fun setFavorite(item: FavoriteMessageItem, bookmarked: Boolean): Result<Unit> = runCatching {
        mutateAndPersist { snap ->
            val filtered = snap.favorites.filterNot { it.id == item.id }
            snap.copy(
                favorites = if (bookmarked) filtered + item.copy(createdAtMillis = System.currentTimeMillis()) else filtered
            )
        }
    }

    override suspend fun addMemory(
        category: MemoryCategory,
        factText: String,
        source: String
    ): Result<String> = runCatching {
        val trimmed = factText.trim().take(400)
        require(trimmed.isNotEmpty()) { "Memory text cannot be empty" }
        val memId = generateSafeDocId()
        val now = System.currentTimeMillis()
        val mem = GuestMem(
            id = memId,
            userId = guestId,
            category = category.id,
            factText = trimmed,
            source = if (source == "manual") "manual" else "auto",
            createdAtMs = now,
            updatedAtMs = now
        )
        mutateAndPersist { it.copy(memories = it.memories + mem) }
        memId
    }

    override suspend fun upsertChatRecap(
        conversationId: String,
        summaryText: String
    ): Result<String> = runCatching {
        val safeConvId = conversationId.filter { it.isLetterOrDigit() || it == '_' || it == '-' }.take(100)
        val memId = "recap_${safeConvId.ifBlank { generateSafeDocId() }}"
        val trimmed = summaryText.trim().take(400)
        require(trimmed.isNotEmpty()) { "Chat recap cannot be empty" }
        val now = System.currentTimeMillis()
        mutateAndPersist { snap ->
            val exists = snap.memories.any { it.id == memId }
            val updatedList = if (exists) {
                snap.memories.map { m ->
                    if (m.id == memId) m.copy(
                        category = MemoryCategory.CHAT_RECAP.id,
                        factText = trimmed,
                        updatedAtMs = now
                    ) else m
                }
            } else {
                snap.memories + GuestMem(
                    id = memId,
                    userId = guestId,
                    category = MemoryCategory.CHAT_RECAP.id,
                    factText = trimmed,
                    source = "auto",
                    createdAtMs = now,
                    updatedAtMs = now
                )
            }
            snap.copy(memories = updatedList)
        }
        memId
    }

    override suspend fun updateMemory(
        memoryId: String,
        category: MemoryCategory,
        factText: String
    ): Result<Unit> = runCatching {
        val trimmed = factText.trim().take(400)
        require(trimmed.isNotEmpty()) { "Memory text cannot be empty" }
        val now = System.currentTimeMillis()
        mutateAndPersist { snap ->
            snap.copy(
                memories = snap.memories.map { m ->
                    if (m.id == memoryId) m.copy(
                        category = category.id,
                        factText = trimmed,
                        updatedAtMs = now
                    ) else m
                }
            )
        }
    }

    override suspend fun deleteMemory(memoryId: String): Result<Unit> = runCatching {
        mutateAndPersist { snap ->
            snap.copy(memories = snap.memories.filterNot { it.id == memoryId })
        }
    }

    override suspend fun clearAllMemories(): Result<Unit> = runCatching {
        mutateAndPersist { it.copy(memories = emptyList()) }
    }

    override suspend fun clearMemoriesByScope(chatRecapsOnly: Boolean): Result<Unit> = runCatching {
        mutateAndPersist { snap ->
            snap.copy(
                memories = snap.memories.filter { mem ->
                    if (chatRecapsOnly) mem.category != MemoryCategory.CHAT_RECAP.id
                    else mem.category == MemoryCategory.CHAT_RECAP.id
                }
            )
        }
    }
}
