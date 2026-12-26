package com.example.data

import android.content.Context
import android.util.Log
import kotlinx.coroutines.CancellationException

private const val MIGRATE_TAG = "GuestMigration"

/**
 * Safely imports local Guest chats, messages, and memories into an authenticated
 * Google-backed [ChatDataStore] (Firestore) with progress callbacks.
 * Guest data on disk is NOT deleted until the caller explicitly confirms after completion.
 */
object GuestMigrationService {

    fun loadPendingSnapshot(context: Context): GuestMigrationSnapshot? =
        GuestSessionManager.exportSnapshot(context)

    suspend fun importIntoCloud(
        snapshot: GuestMigrationSnapshot,
        targetRepo: ChatDataStore,
        onProgress: (done: Int, total: Int) -> Unit
    ): Result<Pair<Int, Int>> {
        return try {
            val totalSteps = snapshot.conversations.size +
                snapshot.messagesByConversation.values.sumOf { it.size } +
                snapshot.memories.size
            var done = 0
            onProgress(0, totalSteps.coerceAtLeast(1))

            var chatsImported = 0
            for (conv in snapshot.conversations) {
                val createdConvId = targetRepo.createConversation(
                    title = conv.title,
                    modelPreset = ModelPreset.fromId(conv.modelId),
                    mode = ChatMode.fromId(conv.mode),
                    preview = conv.lastMessagePreview
                ).getOrThrow()

                if (conv.isPinned || conv.folder != ChatFolder.GENERAL.id) {
                    targetRepo.updateConversationMeta(
                        createdConvId,
                        isPinned = if (conv.isPinned) true else null,
                        folder = conv.folder.takeIf { it != ChatFolder.GENERAL.id }
                    )
                }

                done++
                onProgress(done, totalSteps.coerceAtLeast(1))
                chatsImported++

                val msgs = snapshot.messagesByConversation[conv.id].orEmpty()
                for (m in msgs) {
                    val newMsgId = targetRepo.addMessage(
                        conversationId = createdConvId,
                        role = m.role,
                        text = m.text,
                        attachmentCount = m.attachmentCount.toInt(),
                        hasPhotoFix = m.hasPhotoFix,
                        memoryHint = m.memoryHint,
                        modelLabel = m.modelLabel
                    ).getOrNull()
                    if (newMsgId != null && m.isBookmarked) {
                        targetRepo.updateMessage(createdConvId, newMsgId, isBookmarked = true)
                        targetRepo.setFavorite(
                            FavoriteMessageItem(
                                id = newMsgId,
                                conversationId = createdConvId,
                                conversationTitle = conv.title,
                                role = m.role,
                                text = m.text
                            ),
                            bookmarked = true
                        )
                    }
                    done++
                    onProgress(done, totalSteps.coerceAtLeast(1))
                }
            }

            var memoriesImported = 0
            for (mem in snapshot.memories) {
                targetRepo.addMemory(
                    category = MemoryCategory.fromId(mem.category),
                    factText = mem.factText,
                    source = mem.source
                ).onSuccess { memoriesImported++ }
                done++
                onProgress(done, totalSteps.coerceAtLeast(1))
            }

            Result.success(chatsImported to memoriesImported)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(MIGRATE_TAG, "Guest migration failed", e)
            Result.failure(e)
        }
    }
}
