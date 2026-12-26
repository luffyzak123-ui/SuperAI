package com.example

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.core.app.ApplicationProvider
import com.example.data.AiService
import com.example.data.ChatFolder
import com.example.data.ChatMode
import com.example.data.FocusHabitStore
import com.example.data.LocalGuestChatRepository
import com.example.data.ModelPreset
import com.example.data.NewsBriefingCache
import com.example.data.NewsBriefingStore
import com.example.data.NewsCategory
import com.example.data.NewsHeadline
import com.example.data.QuoteCardRequest
import com.example.data.QuoteCardStyle
import com.example.data.buildSearchSnippet
import com.example.features.chat.QuoteCardSheet
import com.example.features.focus.FocusHabitsScreen
import com.example.features.news.NewsBriefingScreen
import com.example.features.tools.ToolsHubScreen
import com.example.ui.theme.SuperAiTheme
import com.example.util.FollowUpSuggester
import com.example.util.QuoteCardRenderer
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.util.Calendar

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "w411dp-h915dp-xxhdpi")
class FlagshipAssistantTest {

    @get:Rule
    val rule = createComposeRule()

    private val context get() = ApplicationProvider.getApplicationContext<android.content.Context>()

    @Test
    fun parseDailyBriefingJsonHandlesValidFencedAndMalformedResponses() {
        val valid = """
            ```json
            {
              "items": [
                {
                  "title": "Beirut port talks progress",
                  "summary": "Officials announced a new timeline for modernization.",
                  "dateLabel": "Today",
                  "sourceName": "L'Orient",
                  "sourceUrl": "https://example.com/beirut"
                }
              ]
            }
            ```
        """.trimIndent()
        val parsed = AiService.parseDailyBriefingJson(valid, NewsCategory.LEBANON)
        assertEquals(1, parsed.size)
        assertEquals("Beirut port talks progress", parsed.first().title)
        assertEquals("https://example.com/beirut", parsed.first().sourceUrl)

        val missingUrl = """
            {"items":[{"title":"Global summit","summary":"Leaders met today.","dateLabel":"Dec 26","sourceName":"","sourceUrl":""}]}
        """.trimIndent()
        val withFallback = AiService.parseDailyBriefingJson(
            missingUrl,
            NewsCategory.WORLD,
            fallbackSources = listOf("https://news.example.org/summit" to "WorldNews")
        )
        assertEquals("https://news.example.org/summit", withFallback.first().sourceUrl)
        assertEquals("WorldNews", withFallback.first().sourceName)

        val markdownFallback = """
            - Tech giant launches fast phone — New chip promises better battery life.
            - AI research milestone: Open models score higher on math benchmarks.
        """.trimIndent()
        val parsedMd = AiService.parseDailyBriefingJson(markdownFallback, NewsCategory.TECH)
        assertEquals(2, parsedMd.size)
        assertTrue(parsedMd.first().title.contains("Tech giant"))

        val garbage = AiService.parseDailyBriefingJson("not json or bullets", NewsCategory.SPORTS)
        assertTrue(garbage.isEmpty())
    }

    @Test
    fun focusHabitStreakAndDaysUntilCalculationsAreAccurate() {
        val base = Calendar.getInstance().apply {
            set(2026, Calendar.DECEMBER, 26, 12, 0, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis
        val keys = FocusHabitStore.lastNDaysKeys(3, base)
        assertEquals(3, keys.size)
        assertEquals(3, FocusHabitStore.calculateStreak(keys.toSet(), base))

        // Streak still alive if completed yesterday (not yet today)
        assertEquals(2, FocusHabitStore.calculateStreak(keys.dropLast(1).toSet(), base))

        // Streak resets if missed both today and yesterday
        assertEquals(0, FocusHabitStore.calculateStreak(setOf(keys.first()), base))

        val inFiveDays = base + 5L * 86_400_000L
        assertEquals(5, FocusHabitStore.daysUntil(inFiveDays, base))
        assertEquals(0, FocusHabitStore.daysUntil(base - 1_000L, base))
    }

    @Test
    fun followUpSuggesterAndSearchSnippetProduceCleanOutput() {
        val newsChips = FollowUpSuggester.suggest("What happened in Lebanon news today?", "Here are updates.", ChatMode.GENERAL)
        assertTrue(newsChips.isNotEmpty())
        assertTrue(newsChips.size <= 3)

        val studyChips = FollowUpSuggester.suggest("Explain projectile motion", "Here is the formula.", ChatMode.STUDY)
        assertTrue(studyChips.any { it.contains("Quiz", ignoreCase = true) || it.contains("example", ignoreCase = true) })

        val docChips = FollowUpSuggester.suggest("Summarize this", "Done.", ChatMode.GENERAL, hasDocument = true)
        assertTrue(docChips.any { it.contains("Quiz", ignoreCase = true) || it.contains("bullets", ignoreCase = true) })

        val snippet = buildSearchSnippet(
            "In biology class we reviewed meiosis and mitosis stages carefully for the Lebanese official exams.",
            "meiosis",
            maxLen = 60
        )
        assertTrue(snippet.contains("meiosis", ignoreCase = true))
        assertTrue(snippet.length <= 66)
    }

    @Test
    fun localGuestRepositoryPersistsFoldersAndSearchesMessages() = runTest {
        val repo = LocalGuestChatRepository(context, "guest_flagship_${System.nanoTime()}")
        val convId = repo.createConversation(
            title = "Physics review",
            modelPreset = ModelPreset.AUTO,
            mode = ChatMode.STUDY,
            preview = "Explain Kirchhoff voltage law"
        ).getOrThrow()
        repo.addMessage(convId, "user", "Explain Kirchhoff voltage law in circuits")
        repo.updateConversationMeta(convId, folder = ChatFolder.STUDY.id)

        val loaded = repo.observeConversations().first()
        assertEquals(ChatFolder.STUDY.id, loaded.first { it.id == convId }.folder)

        val hits = repo.searchMessagesByText("kirchhoff", listOf(convId))
        assertTrue(hits.containsKey(convId))
        assertTrue(hits[convId].orEmpty().contains("Kirchhoff", ignoreCase = true))
    }

    @Test
    fun quoteCardRendererGeneratesValid1080x1350BitmapForAllStyles() {
        QuoteCardStyle.entries.forEach { style ->
            val bmp = QuoteCardRenderer.renderCard(
                text = "Work hard in silence, let your success make the noise.",
                title = "Study Tip",
                subtitle = "SuperAI Card",
                style = style
            )
            assertNotNull(bmp)
            assertEquals(1080, bmp.width)
            assertEquals(1350, bmp.height)
            bmp.recycle()
        }
    }

    @Test
    fun newsBriefingScreenRendersCachedHeadlinesAndTriggersAskAi() = runTest {
        val store = NewsBriefingStore(context)
        store.saveBriefing(
            NewsBriefingCache(
                category = NewsCategory.LEBANON,
                items = listOf(
                    NewsHeadline(
                        id = "n1",
                        title = "Solar expansion announced in South Lebanon",
                        summary = "New local microgrid initiatives aim to improve daily power reliability.",
                        dateLabel = "Today",
                        sourceName = "TestWire"
                    )
                ),
                fetchedAtMillis = System.currentTimeMillis(),
                isLiveGrounded = true
            )
        )

        var askedPrompt = ""
        rule.setContent {
            SuperAiTheme {
                NewsBriefingScreen(
                    briefingStore = store,
                    aiService = AiService(),
                    onOpenDrawer = {},
                    onAskSuperAi = { askedPrompt = it },
                    autoFetchOnMount = false
                )
            }
        }

        rule.onNodeWithText("Solar expansion announced in South Lebanon").assertIsDisplayed()
        rule.onNodeWithTag("news_ask_ai_n1").performClick()
        assertTrue(askedPrompt.contains("Solar expansion"))
    }

    @Test
    fun toolsHubAndFocusHabitsAndQuoteSheetRenderCleanly() {
        rule.setContent {
            SuperAiTheme {
                ToolsHubScreen(
                    aiService = AiService(),
                    socialHandle = "superai",
                    onOpenDrawer = {},
                    onSendToChat = {},
                    onShareAsCard = {}
                )
            }
        }
        rule.onNodeWithText("Everyday Tools").assertIsDisplayed()
        rule.onNodeWithTag("tools_tab_rewrite").performClick()
        rule.onNodeWithTag("tools_tone_pro").assertIsDisplayed()
        rule.onNodeWithTag("tools_tab_captions").performClick()
        rule.onNodeWithTag("tools_platform_instagram").assertIsDisplayed()
    }

    @Test
    fun focusHabitsScreenDisplaysCountdownAndTimerAndHabits() {
        val focusStore = FocusHabitStore(context, "test_focus_${System.nanoTime()}")
        rule.setContent {
            SuperAiTheme {
                FocusHabitsScreen(
                    focusStore = focusStore,
                    onOpenDrawer = {},
                    onOpenStudyLab = {}
                )
            }
        }
        rule.onNodeWithText("Focus & Habits").assertIsDisplayed()
        rule.onNodeWithText("Lebanese Official Exams").assertIsDisplayed()
        rule.onNodeWithTag("focus_timer_toggle_button").assertIsDisplayed()
        rule.onNodeWithTag("focus_add_habit_button").assertExists()
    }

    @Test
    fun quoteCardSheetRendersStyleChipsAndShareButton() {
        rule.setContent {
            SuperAiTheme {
                QuoteCardSheet(
                    request = QuoteCardRequest(
                        text = "Every small step counts.",
                        title = "Daily Quote",
                        subtitle = "SuperAI"
                    ),
                    onDismiss = {}
                )
            }
        }
        rule.onNodeWithText("Share as Card").assertIsDisplayed()
        rule.onNodeWithTag("quote_card_style_emerald").performClick()
        rule.onNodeWithTag("quote_card_share_button").assertIsDisplayed()
    }
}
