package com.example

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextReplacement
import androidx.test.core.app.ApplicationProvider
import com.example.data.AiService
import com.example.data.ChatMessageUi
import com.example.data.ChatMode
import com.example.data.ConversationRecord
import com.example.data.FavoriteMessageItem
import com.example.data.FlashcardItem
import com.example.data.GuestMigrationService
import com.example.data.GuestMigrationSnapshot
import com.example.data.LebaneseTrack
import com.example.data.LocalGuestChatRepository
import com.example.data.MemoryCategory
import com.example.data.MemoryRecord
import com.example.data.MessageRecord
import com.example.data.ModelPreset
import com.example.data.ReminderKind
import com.example.data.ReminderRecord
import com.example.data.RemindersManager
import com.example.data.StudyDeckRecord
import com.example.data.StudyDeckType
import com.example.features.chat.AssistantMessageBlock
import com.example.features.chat.UserMessageBubble
import com.example.features.reminders.RemindersScreen
import com.example.features.settings.FavoritesScreen
import com.example.features.study.StudyLabScreen
import com.example.ui.theme.SuperAiTheme
import com.example.util.ChatExportFormatter
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.util.Calendar

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class UpgradeFeaturesTest {

    @get:Rule
    val rule = createComposeRule()

    private val context get() = ApplicationProvider.getApplicationContext<android.content.Context>()

    @Test
    fun markdownExportFormatsMessagesAndSkipsErrors() {
        val msgs = listOf(
            ChatMessageUi(id = "1", role = "user", text = "Explain meiosis", attachedDocName = "bio_ch3.pdf"),
            ChatMessageUi(id = "2", role = "assistant", text = "Meiosis splits diploid cells into haploid gametes."),
            ChatMessageUi(id = "3", role = "assistant", text = "broken", error = "Network error")
        )
        val md = ChatExportFormatter.formatConversationAsMarkdown("Biology Review", msgs)
        assertTrue(md.contains("# Biology Review"))
        assertTrue(md.contains("**You**"))
        assertTrue(md.contains("bio_ch3.pdf"))
        assertTrue(md.contains("Meiosis splits diploid cells into haploid gametes."))
        assertTrue(!md.contains("broken"))
    }

    @Test
    fun parseStudyDeckJsonHandlesFlashcardsAndQuizWithCodeFences() {
        val fcJson = """
            ```json
            {
              "title": "DNA Replication",
              "flashcards": [
                {"front": "Helicase", "back": "Unwinds the double helix", "hint": "Enzyme"},
                {"front": "Ligase", "back": "Seals Okazaki fragments", "hint": "Glue"}
              ],
              "questions": []
            }
            ```
        """.trimIndent()
        val fcDeck = AiService.parseStudyDeckJson(
            rawJson = fcJson,
            fallbackTitle = "Fallback",
            subject = "Biology",
            trackId = LebaneseTrack.TERMINAL_SV.id,
            type = StudyDeckType.FLASHCARD
        )
        assertEquals("DNA Replication", fcDeck.title)
        assertEquals(2, fcDeck.flashcards.size)
        assertEquals("Helicase", fcDeck.flashcards.first().front)

        val quizJson = """
            {
              "title": "Newton's Laws",
              "flashcards": [],
              "questions": [
                {
                  "question": "Unit of force?",
                  "options": ["Joule", "Newton", "Watt", "Pascal"],
                  "correctIndex": 99,
                  "explanation": "Force is measured in Newtons."
                }
              ]
            }
        """.trimIndent()
        val quizDeck = AiService.parseStudyDeckJson(
            rawJson = quizJson,
            fallbackTitle = "Fallback",
            subject = "Physics",
            trackId = LebaneseTrack.TERMINAL_SG.id,
            type = StudyDeckType.QUIZ
        )
        assertEquals(1, quizDeck.questions.size)
        // Clamped safely to last option index
        assertEquals(3, quizDeck.questions.first().correctIndex)
    }

    @Test
    fun nextTriggerMillisChoosesSameDayOrNextDay() {
        val baseCal = Calendar.getInstance().apply {
            set(2026, Calendar.MAY, 10, 14, 30, 0)
            set(Calendar.MILLISECOND, 0)
        }
        val futureSameDay = RemindersManager.nextTriggerMillis(18, 0, baseCal.timeInMillis)
        val sameDayCal = Calendar.getInstance().apply { timeInMillis = futureSameDay }
        assertEquals(10, sameDayCal.get(Calendar.DAY_OF_MONTH))
        assertEquals(18, sameDayCal.get(Calendar.HOUR_OF_DAY))

        val pastSameDay = RemindersManager.nextTriggerMillis(9, 15, baseCal.timeInMillis)
        val nextDayCal = Calendar.getInstance().apply { timeInMillis = pastSameDay }
        assertEquals(11, nextDayCal.get(Calendar.DAY_OF_MONTH))
        assertEquals(9, nextDayCal.get(Calendar.HOUR_OF_DAY))
    }

    @Test
    fun guestMigrationImportsChatsBookmarksPinsAndMemories() = runTest {
        val target = LocalGuestChatRepository(context, "migrate_target_test")
        target.clearAllConversations()
        target.clearAllMemories()

        val conv = ConversationRecord(
            id = "g1",
            title = "Pinned Study Chat",
            modelId = ModelPreset.AUTO.id,
            mode = ChatMode.STUDY.id,
            lastMessagePreview = "Great summary!",
            isPinned = true
        )
        val msgs = listOf(
            MessageRecord(id = "m1", role = "user", text = "Summarize chapter 2"),
            MessageRecord(id = "m2", role = "assistant", text = "Key takeaway here.", isBookmarked = true)
        )
        val mems = listOf(
            MemoryRecord(id = "mem1", category = MemoryCategory.ABOUT.id, factText = "Prefers SV biology examples", source = "manual")
        )
        val snapshot = GuestMigrationSnapshot(
            guestId = "guest_src",
            conversations = listOf(conv),
            messagesByConversation = mapOf("g1" to msgs),
            memories = mems
        )

        var lastDone = 0
        val res = GuestMigrationService.importIntoCloud(snapshot, target) { done, _ ->
            lastDone = done
        }
        assertTrue(res.isSuccess)
        assertEquals(1 to 1, res.getOrNull())
        assertEquals(4, lastDone)

        val importedConvs = target.observeConversations().first()
        assertEquals(1, importedConvs.size)
        assertTrue(importedConvs.first().isPinned)

        val favs = target.observeFavorites().first()
        assertEquals(1, favs.size)
        assertEquals("Key takeaway here.", favs.first().text)

        val importedMems = target.observeMemories().first()
        assertEquals(1, importedMems.size)
        assertEquals("Prefers SV biology examples", importedMems.first().factText)
    }

    @Test
    fun userEditDialogSendsUpdatedMessage() {
        var editedText: String? = null
        val msg = ChatMessageUi(id = "u1", role = "user", text = "Original prompt")
        rule.setContent {
            SuperAiTheme {
                UserMessageBubble(
                    msg = msg,
                    onEditMessage = { editedText = it }
                )
            }
        }
        rule.onNodeWithTag("user_edit_button_u1").performClick()
        rule.onNodeWithTag("edit_message_input").performTextReplacement("Updated prompt")
        rule.onNodeWithTag("edit_message_save_button").performClick()
        assertEquals("Updated prompt", editedText)
    }

    @Test
    fun assistantCopyAndBookmarkButtonsWork() {
        var bookmarked = false
        var toast: String? = null
        val msg = ChatMessageUi(id = "a1", role = "assistant", text = "Here is a helpful reply.")
        rule.setContent {
            SuperAiTheme {
                AssistantMessageBlock(
                    msg = msg,
                    isSpeaking = false,
                    isLastAssistant = true,
                    onReadAloud = {},
                    onRegenerate = {},
                    onFeedback = {},
                    onBookmark = { bookmarked = true },
                    onOpenMemories = {},
                    onOpenPhotoEditor = {},
                    onSaveMessage = { toast = it }
                )
            }
        }
        rule.onNodeWithTag("copy_reply_button_a1").performClick()
        rule.onNodeWithTag("bookmark_reply_button_a1").performClick()
        assertTrue(bookmarked)
        assertEquals("Copied to clipboard", toast)
    }

    @Test
    fun newScreensRenderCleanly() {
        val sampleDeck = StudyDeckRecord(
            id = "d1",
            title = "SV Genetics",
            subject = "Biology",
            trackId = LebaneseTrack.TERMINAL_SV.id,
            type = StudyDeckType.FLASHCARD,
            flashcards = listOf(FlashcardItem("c1", "Allele", "Variant form of a gene"))
        )
        val sampleFav = FavoriteMessageItem(
            id = "f1",
            conversationId = "c1",
            conversationTitle = "Chemistry",
            role = "assistant",
            text = "pH = -log[H+]"
        )
        val sampleRem = ReminderRecord(
            id = "r1",
            title = "Review Math",
            hourOfDay = 19,
            minute = 0,
            kind = ReminderKind.REMINDER,
            enabled = true
        )

        rule.setContent {
            SuperAiTheme {
                StudyLabScreen(
                    decks = listOf(sampleDeck),
                    track = LebaneseTrack.TERMINAL_SV,
                    isGenerating = false,
                    onBack = {},
                    onGenerateDeck = { _, _, _, _ -> },
                    onMarkCardMastered = { _, _, _ -> },
                    onRecordQuizScore = { _, _ -> },
                    onDeleteDeck = {}
                )
            }
        }
        rule.onNodeWithText("SV Genetics").assertIsDisplayed()
        assertTrue(sampleFav.text.isNotBlank() && sampleRem.title.isNotBlank())
    }

    @Test
    fun favoritesAndRemindersRenderCleanly() {
        val sampleFav = FavoriteMessageItem(
            id = "f1",
            conversationId = "c1",
            conversationTitle = "Chemistry",
            role = "assistant",
            text = "pH = -log[H+]"
        )
        rule.setContent {
            SuperAiTheme {
                FavoritesScreen(
                    favorites = listOf(sampleFav),
                    onBack = {},
                    onOpenConversation = {},
                    onRemoveFavorite = {},
                    onToast = {}
                )
            }
        }
        rule.onNodeWithText("pH = -log[H+]").assertIsDisplayed()
    }

    @Test
    fun remindersScreenDisplaysCheckInToggle() {
        rule.setContent {
            SuperAiTheme {
                RemindersScreen(
                    reminders = emptyList(),
                    onBack = {},
                    onSaveReminder = {},
                    onToggleReminder = { _, _ -> },
                    onDeleteReminder = {},
                    onToast = {}
                )
            }
        }
        rule.onNodeWithTag("reminders_checkin_toggle").assertIsDisplayed()
    }

    @Test
    fun liveSearchRoutingCoversNewsMediaCountriesArabicAndSkipsCasual() {
        assertTrue(AiService.shouldUseLiveWebSearch("what's the latest news today?"))
        assertTrue(AiService.shouldUseLiveWebSearch("tell me about Lebanon and its capital"))
        assertTrue(AiService.shouldUseLiveWebSearch("who is Luffy in One Piece?"))
        assertTrue(AiService.shouldUseLiveWebSearch("best movies released in 2026"))
        assertTrue(AiService.shouldUseLiveWebSearch("شو آخر الأخبار اليوم؟"))
        assertTrue(AiService.shouldUseLiveWebSearch("shu sar lyom?"))
        assertTrue(
            AiService.shouldUseLiveWebSearch(
                "tell me more",
                listOf(ChatMessageUi(id = "1", role = "user", text = "latest news in Beirut"))
            )
        )
        assertTrue(!AiService.shouldUseLiveWebSearch("hey"))
        assertTrue(!AiService.shouldUseLiveWebSearch("thanks!"))
    }

    @Test
    fun emptyFinishedAssistantBubbleShowsRetryPrompt() {
        var retried = false
        val emptyMsg = ChatMessageUi(id = "e1", role = "assistant", text = "", streaming = false, error = null)
        rule.setContent {
            SuperAiTheme {
                AssistantMessageBlock(
                    msg = emptyMsg,
                    isSpeaking = false,
                    isLastAssistant = true,
                    onReadAloud = {},
                    onRegenerate = { retried = true },
                    onFeedback = {},
                    onOpenMemories = {},
                    onOpenPhotoEditor = {},
                    onSaveMessage = {}
                )
            }
        }
        rule.onNodeWithText("No reply came through — tap Retry to try again.").assertIsDisplayed()
        rule.onNodeWithText("Retry").performClick()
        assertTrue(retried)
    }
}
