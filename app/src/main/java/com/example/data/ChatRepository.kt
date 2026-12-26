package com.example.data

import android.content.Context
import com.example.R
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import java.util.UUID

class ChatRepository(private val db: FirebaseFirestore) : ChatDataStore {

    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private val auth = Firebase.auth

    private fun requireUserId(): String {
        val uid = auth.currentUser?.uid
        if (uid.isNullOrBlank()) {
            throw IllegalStateException("Please sign in with Google to sync your chats.")
        }
        return uid
    }

    private fun generateSafeDocId(): String =
        UUID.randomUUID().toString().replace("-", "").take(24)

    override fun observeConversations(): Flow<List<ConversationRecord>> = flow {
        val uid = requireUserId()
        val path = "users/$uid/conversations"
        emitAll(
            db.collection("users").document(uid).collection("conversations")
                .orderBy("updatedAt", Query.Direction.DESCENDING)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        ConversationRecord::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    if (auth.currentUser?.uid == uid) {
                        handleFirestoreError(firestoreError ?: error, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    override fun observeMessages(conversationId: String): Flow<List<MessageRecord>> = flow {
        val uid = requireUserId()
        require(conversationId.isNotBlank()) { "Conversation ID cannot be blank" }
        val path = "users/$uid/conversations/$conversationId/messages"
        emitAll(
            db.collection("users").document(uid)
                .collection("conversations").document(conversationId)
                .collection("messages")
                .orderBy("createdAt", Query.Direction.ASCENDING)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        MessageRecord::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    if (auth.currentUser?.uid == uid) {
                        handleFirestoreError(firestoreError ?: error, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    override fun observeMemories(): Flow<List<MemoryRecord>> = flow {
        val uid = requireUserId()
        val path = "users/$uid/memories"
        emitAll(
            db.collection("users").document(uid).collection("memories")
                .orderBy("updatedAt", Query.Direction.DESCENDING)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        MemoryRecord::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    if (auth.currentUser?.uid == uid) {
                        handleFirestoreError(firestoreError ?: error, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    override suspend fun createConversation(
        title: String,
        modelPreset: ModelPreset,
        mode: ChatMode,
        preview: String
    ): Result<String> {
        var path = "users/${auth.currentUser?.uid ?: "unauthenticated"}/conversations"
        return try {
            val uid = requireUserId()
            val convId = generateSafeDocId()
            val docRef = db.collection("users").document(uid)
                .collection("conversations").document(convId)
            path = docRef.path
            val safeTitle = title.trim().ifBlank { "New chat" }.take(120)
            val safePreview = preview.trim().replace("\n", " ").take(200)
            val payload = mapOf(
                "userId" to uid,
                "title" to safeTitle,
                "modelId" to modelPreset.id,
                "mode" to mode.id,
                "lastMessagePreview" to safePreview,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            docRef.set(payload).await()
            Result.success(convId)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    override suspend fun updateConversationMeta(
        conversationId: String,
        title: String?,
        modelPreset: ModelPreset?,
        mode: ChatMode?,
        lastPreview: String?,
        isPinned: Boolean?,
        folder: String?
    ): Result<Unit> {
        var path = "users/${auth.currentUser?.uid ?: "unauthenticated"}/conversations/$conversationId"
        return try {
            val uid = requireUserId()
            val docRef = db.collection("users").document(uid)
                .collection("conversations").document(conversationId)
            path = docRef.path
            val updates = mutableMapOf<String, Any>(
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (title != null) updates["title"] = title.trim().ifBlank { "Untitled chat" }.take(120)
            if (modelPreset != null) updates["modelId"] = modelPreset.id
            if (mode != null) updates["mode"] = mode.id
            if (lastPreview != null) updates["lastMessagePreview"] = lastPreview.trim().replace("\n", " ").take(200)
            if (isPinned != null) updates["isPinned"] = isPinned
            if (folder != null) updates["folder"] = ChatFolder.fromId(folder).id
            docRef.update(updates).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    override suspend fun searchMessagesByText(
        query: String,
        conversationIds: List<String>
    ): Map<String, String> {
        val needle = query.trim().lowercase()
        if (needle.length < 2 || conversationIds.isEmpty()) return emptyMap()
        val uid = auth.currentUser?.uid ?: return emptyMap()
        return coroutineScope {
            conversationIds.take(20).map { convId ->
                async {
                    try {
                        val snap = db.collection("users").document(uid)
                            .collection("conversations").document(convId)
                            .collection("messages")
                            .orderBy("createdAt", Query.Direction.DESCENDING)
                            .limit(30)
                            .get()
                            .await()
                        val hit = snap.documents.firstOrNull { doc ->
                            doc.getString("text").orEmpty().lowercase().contains(needle)
                        }?.getString("text")
                        if (!hit.isNullOrBlank()) {
                            convId to buildSearchSnippet(hit, needle)
                        } else null
                    } catch (e: CancellationException) {
                        throw e
                    } catch (_: Exception) {
                        null
                    }
                }
            }.awaitAll().filterNotNull().toMap()
        }
    }

    override suspend fun deleteConversation(conversationId: String): Result<Unit> {
        var path = "users/${auth.currentUser?.uid ?: "unauthenticated"}/conversations/$conversationId"
        return try {
            val uid = requireUserId()
            val convRef = db.collection("users").document(uid)
                .collection("conversations").document(conversationId)
            path = convRef.path
            val messagesSnap = convRef.collection("messages").get().await()
            val batch = db.batch()
            for (doc in messagesSnap.documents) {
                batch.delete(doc.reference)
            }
            batch.delete(convRef)
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    override suspend fun clearAllConversations(): Result<Unit> {
        var path = "users/${auth.currentUser?.uid ?: "unauthenticated"}/conversations"
        return try {
            val uid = requireUserId()
            val convCol = db.collection("users").document(uid).collection("conversations")
            path = convCol.path
            val convDocs = convCol.get().await().documents
            for (conv in convDocs) {
                deleteConversation(conv.id).getOrThrow()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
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
    ): Result<String> {
        var path = "users/${auth.currentUser?.uid ?: "unauthenticated"}/conversations/$conversationId/messages"
        return try {
            val uid = requireUserId()
            val msgId = generateSafeDocId()
            val docRef = db.collection("users").document(uid)
                .collection("conversations").document(conversationId)
                .collection("messages").document(msgId)
            path = docRef.path
            val safeRole = if (role == "assistant") "assistant" else "user"
            val payload = mapOf<String, Any?>(
                "userId" to uid,
                "role" to safeRole,
                "text" to text.take(50000),
                "attachmentCount" to attachmentCount.coerceIn(0, 10).toLong(),
                "hasPhotoFix" to hasPhotoFix,
                "memoryHint" to memoryHint?.trim()?.takeIf { it.isNotEmpty() }?.take(220),
                "modelLabel" to modelLabel?.trim()?.takeIf { it.isNotEmpty() }?.take(40),
                "createdAt" to FieldValue.serverTimestamp()
            ).filterValues { it != null }
            docRef.set(payload).await()
            Result.success(msgId)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    override suspend fun updateMessage(
        conversationId: String,
        messageId: String,
        text: String?,
        hasPhotoFix: Boolean?,
        memoryHint: String?,
        feedback: String?,
        isBookmarked: Boolean?
    ): Result<Unit> {
        var path = "users/${auth.currentUser?.uid ?: "unauthenticated"}/conversations/$conversationId/messages/$messageId"
        return try {
            val uid = requireUserId()
            val docRef = db.collection("users").document(uid)
                .collection("conversations").document(conversationId)
                .collection("messages").document(messageId)
            path = docRef.path
            val updates = mutableMapOf<String, Any>()
            if (text != null) updates["text"] = text.take(50000)
            if (hasPhotoFix != null) updates["hasPhotoFix"] = hasPhotoFix
            if (memoryHint != null && memoryHint.isNotBlank()) updates["memoryHint"] = memoryHint.trim().take(220)
            if (feedback == "like" || feedback == "dislike") updates["feedback"] = feedback
            if (isBookmarked != null) updates["isBookmarked"] = isBookmarked
            if (updates.isNotEmpty()) {
                docRef.update(updates).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    override suspend fun deleteMessage(conversationId: String, messageId: String): Result<Unit> {
        var path = "users/${auth.currentUser?.uid ?: "unauthenticated"}/conversations/$conversationId/messages/$messageId"
        return try {
            val uid = requireUserId()
            val docRef = db.collection("users").document(uid)
                .collection("conversations").document(conversationId)
                .collection("messages").document(messageId)
            path = docRef.path
            docRef.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    override suspend fun deleteMessages(conversationId: String, messageIds: List<String>): Result<Unit> {
        if (messageIds.isEmpty()) return Result.success(Unit)
        var path = "users/${auth.currentUser?.uid ?: "unauthenticated"}/conversations/$conversationId/messages"
        return try {
            val uid = requireUserId()
            val msgCol = db.collection("users").document(uid)
                .collection("conversations").document(conversationId)
                .collection("messages")
            path = msgCol.path
            messageIds.chunked(400).forEach { chunk ->
                val batch = db.batch()
                chunk.forEach { id -> batch.delete(msgCol.document(id)) }
                batch.commit().await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    override fun observeFavorites(): Flow<List<FavoriteMessageItem>> = flow {
        val uid = requireUserId()
        val path = "users/$uid/favorites"
        emitAll(
            db.collection("users").document(uid).collection("favorites")
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        FirestoreFavoriteDoc::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).map { doc ->
                        FavoriteMessageItem(
                            id = doc.id,
                            conversationId = doc.conversationId,
                            conversationTitle = doc.conversationTitle,
                            role = doc.role,
                            text = doc.text,
                            createdAtMillis = doc.createdAt?.toDate()?.time ?: System.currentTimeMillis()
                        )
                    }
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    if (auth.currentUser?.uid == uid) {
                        handleFirestoreError(firestoreError ?: error, OperationType.LIST, path)
                    }
                    emit(emptyList())
                }
        )
    }

    override suspend fun setFavorite(item: FavoriteMessageItem, bookmarked: Boolean): Result<Unit> {
        var path = "users/${auth.currentUser?.uid ?: "unauthenticated"}/favorites/${item.id}"
        return try {
            val uid = requireUserId()
            val safeId = item.id.filter { it.isLetterOrDigit() || it == '_' || it == '-' }.take(100)
                .ifBlank { generateSafeDocId() }
            val favRef = db.collection("users").document(uid).collection("favorites").document(safeId)
            path = favRef.path
            if (bookmarked) {
                val payload = mapOf(
                    "userId" to uid,
                    "conversationId" to item.conversationId.take(128),
                    "conversationTitle" to item.conversationTitle.take(120),
                    "role" to if (item.role == "user") "user" else "assistant",
                    "text" to item.text.take(50000),
                    "createdAt" to FieldValue.serverTimestamp()
                )
                favRef.set(payload).await()
            } else {
                favRef.delete().await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, if (bookmarked) OperationType.CREATE else OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    override suspend fun addMemory(
        category: MemoryCategory,
        factText: String,
        source: String
    ): Result<String> {
        var path = "users/${auth.currentUser?.uid ?: "unauthenticated"}/memories"
        return try {
            val uid = requireUserId()
            val trimmed = factText.trim().take(400)
            require(trimmed.isNotEmpty()) { "Memory text cannot be empty" }
            val memId = generateSafeDocId()
            val docRef = db.collection("users").document(uid)
                .collection("memories").document(memId)
            path = docRef.path
            val safeSource = if (source == "manual") "manual" else "auto"
            val payload = mapOf(
                "userId" to uid,
                "category" to category.id,
                "factText" to trimmed,
                "source" to safeSource,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            docRef.set(payload).await()
            Result.success(memId)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    override suspend fun upsertChatRecap(
        conversationId: String,
        summaryText: String
    ): Result<String> {
        val safeConvId = conversationId.filter { it.isLetterOrDigit() || it == '_' || it == '-' }.take(100)
        val memId = "recap_${safeConvId.ifBlank { generateSafeDocId() }}"
        var path = "users/${auth.currentUser?.uid ?: "unauthenticated"}/memories/$memId"
        return try {
            val uid = requireUserId()
            val trimmed = summaryText.trim().take(400)
            require(trimmed.isNotEmpty()) { "Chat recap cannot be empty" }
            val docRef = db.collection("users").document(uid)
                .collection("memories").document(memId)
            path = docRef.path
            val exists = docRef.get().await().exists()
            if (exists) {
                docRef.update(
                    mapOf(
                        "category" to MemoryCategory.CHAT_RECAP.id,
                        "factText" to trimmed,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                docRef.set(
                    mapOf(
                        "userId" to uid,
                        "category" to MemoryCategory.CHAT_RECAP.id,
                        "factText" to trimmed,
                        "source" to "auto",
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(memId)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    override suspend fun updateMemory(
        memoryId: String,
        category: MemoryCategory,
        factText: String
    ): Result<Unit> {
        var path = "users/${auth.currentUser?.uid ?: "unauthenticated"}/memories/$memoryId"
        return try {
            val uid = requireUserId()
            val trimmed = factText.trim().take(400)
            require(trimmed.isNotEmpty()) { "Memory text cannot be empty" }
            val docRef = db.collection("users").document(uid)
                .collection("memories").document(memoryId)
            path = docRef.path
            val updates = mapOf(
                "category" to category.id,
                "factText" to trimmed,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            docRef.update(updates).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    override suspend fun deleteMemory(memoryId: String): Result<Unit> {
        var path = "users/${auth.currentUser?.uid ?: "unauthenticated"}/memories/$memoryId"
        return try {
            val uid = requireUserId()
            val docRef = db.collection("users").document(uid)
                .collection("memories").document(memoryId)
            path = docRef.path
            docRef.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    override suspend fun clearAllMemories(): Result<Unit> {
        var path = "users/${auth.currentUser?.uid ?: "unauthenticated"}/memories"
        return try {
            val uid = requireUserId()
            val col = db.collection("users").document(uid).collection("memories")
            path = col.path
            val docs = col.get().await().documents
            val batch = db.batch()
            for (doc in docs) batch.delete(doc.reference)
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    override suspend fun clearMemoriesByScope(chatRecapsOnly: Boolean): Result<Unit> {
        var path = "users/${auth.currentUser?.uid ?: "unauthenticated"}/memories"
        return try {
            val uid = requireUserId()
            val col = db.collection("users").document(uid).collection("memories")
            path = col.path
            val docs = col.get().await().documents.filter { doc ->
                val cat = doc.getString("category")
                if (chatRecapsOnly) cat == MemoryCategory.CHAT_RECAP.id
                else cat != MemoryCategory.CHAT_RECAP.id
            }
            if (docs.isNotEmpty()) {
                val batch = db.batch()
                for (doc in docs) batch.delete(doc.reference)
                batch.commit().await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }
}
