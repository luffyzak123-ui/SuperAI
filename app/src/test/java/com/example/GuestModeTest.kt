package com.example

import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.core.app.ApplicationProvider
import com.example.data.ChatMode
import com.example.data.GuestSessionManager
import com.example.data.LocalGuestChatRepository
import com.example.data.MemoryCategory
import com.example.data.ModelPreset
import com.example.features.auth.AuthScreen
import com.example.ui.theme.SuperAiTheme
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class GuestModeTest {

    @get:Rule
    val rule = createComposeRule()

    private val context get() = ApplicationProvider.getApplicationContext<android.content.Context>()

    @Before
    fun cleanUp() {
        GuestSessionManager.wipeAllGuestData(context)
    }

    @Test
    fun authScreenGuestButtonTriggersCallback() {
        var enteredGuest = false
        rule.setContent {
            SuperAiTheme {
                AuthScreen(
                    onAuthSuccess = {},
                    onContinueAsGuest = { enteredGuest = true }
                )
            }
        }
        rule.onNodeWithTag("guest_sign_in_button")
            .performScrollTo()
            .performClick()
        rule.waitForIdle()
        assertTrue(enteredGuest)
    }

    @Test
    fun guestDataPersistsAcrossRepoReloadAndClearsOnWipe() = runTest {
        assertFalse(GuestSessionManager.isGuestActive(context))
        val guestId = GuestSessionManager.getOrCreateGuestId(context)
        assertTrue(GuestSessionManager.isGuestActive(context))

        val repo1 = LocalGuestChatRepository(context, guestId)
        val convId = repo1.createConversation(
            title = "Math Exam",
            modelPreset = ModelPreset.AUTO,
            mode = ChatMode.STUDY,
            preview = "Help with integrals"
        ).getOrThrow()
        repo1.addMessage(convId, "user", "Explain integrals", 0, false, null, null).getOrThrow()
        repo1.addMessage(convId, "assistant", "Let's break it down!", 0, false, null, "SuperAI Auto").getOrThrow()
        repo1.addMemory(MemoryCategory.ABOUT, "Lives in Beirut", "auto").getOrThrow()
        repo1.upsertChatRecap(convId, "Math Exam: Reviewed integrals").getOrThrow()

        // Simulate closing and reopening the app with a brand-new repository instance
        val repo2 = LocalGuestChatRepository(context, guestId)
        val convs = repo2.observeConversations().first()
        val msgs = repo2.observeMessages(convId).first()
        val mems = repo2.observeMemories().first()

        assertEquals(1, convs.size)
        assertEquals("Math Exam", convs.first().title)
        assertEquals(2, msgs.size)
        assertEquals(2, mems.size)
        assertTrue(mems.any { it.factText == "Lives in Beirut" })
        assertTrue(mems.any { it.category == MemoryCategory.CHAT_RECAP.id })

        // Verify scoped clear keeps personal facts while removing chat recaps
        repo2.clearMemoriesByScope(chatRecapsOnly = true).getOrThrow()
        val afterRecapClear = LocalGuestChatRepository(context, guestId).observeMemories().first()
        assertEquals(1, afterRecapClear.size)
        assertEquals("Lives in Beirut", afterRecapClear.first().factText)

        // Simulate uninstall / wipe
        GuestSessionManager.wipeAllGuestData(context)
        assertFalse(GuestSessionManager.isGuestActive(context))
        val repoAfterReinstall = LocalGuestChatRepository(context, guestId)
        assertTrue(repoAfterReinstall.observeConversations().first().isEmpty())
        assertTrue(repoAfterReinstall.observeMemories().first().isEmpty())
    }
}
