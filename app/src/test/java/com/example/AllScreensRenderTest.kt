package com.example

import android.graphics.Bitmap
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import com.example.data.ChatMessageUi
import com.example.data.ChatMode
import com.example.data.ConversationRecord
import com.example.data.MemoryCategory
import com.example.data.MemoryRecord
import com.example.data.ModelPreset
import com.example.data.PhotoEditParams
import com.example.data.PhotoFixSession
import com.example.data.UserSettings
import com.example.features.auth.AuthScreen
import com.example.features.chat.AssistantMessageBlock
import com.example.features.chat.AttachOptionsSheet
import com.example.features.chat.ChatComposerBar
import com.example.features.chat.ChatTopBar
import com.example.features.chat.EmojiPickerSheet
import com.example.features.chat.EmptyChatHome
import com.example.features.chat.HistoryDrawerContent
import com.example.features.chat.UserMessageBubble
import com.example.features.photo.BeforeAfterPhotoCard
import com.example.features.photo.FullPhotoEditorOverlay
import com.example.features.settings.CustomizationScreen
import com.example.features.settings.ManageMemoriesScreen
import com.example.features.settings.SettingsScreen
import com.example.features.voice.VoiceChatOverlay
import com.example.features.voice.VoicePhase
import com.example.ui.theme.SuperAiTheme
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class AllScreensRenderTest {

    @get:Rule
    val rule = createComposeRule()

    private fun sampleBitmap(): Bitmap =
        Bitmap.createBitmap(64, 64, Bitmap.Config.ARGB_8888)

    @Test
    fun authScreenRenders() {
        rule.setContent {
            SuperAiTheme {
                AuthScreen(onAuthSuccess = {}, onContinueAsGuest = {})
            }
        }
        rule.waitForIdle()
    }

    @Test
    fun chatComponentsRender() {
        val bmp = sampleBitmap()
        val session = PhotoFixSession(
            id = "s1",
            originalBitmap = bmp,
            editedBitmap = bmp,
            params = PhotoEditParams(exposure = 0.2f),
            summary = "Brightened"
        )
        val userMsg = ChatMessageUi(
            id = "u1",
            role = "user",
            text = "Check this photo please",
            attachmentCount = 1,
            attachedBitmaps = listOf(bmp)
        )
        val assistantMsg = ChatMessageUi(
            id = "a1",
            role = "assistant",
            text = "# Heading\n\nHello **world** with `inline` and [Source](https://example.com)\n\n```kotlin\nval x = 1\n```\n\n| A | B |\n| --- | --- |\n| 1 | 2 |\n\n- bullet\n1. item\n> quote\n\n---",
            memoryHint = "Lives in Beirut",
            photoFixSession = session
        )
        rule.setContent {
            SuperAiTheme {
                androidx.compose.foundation.layout.Column {
                    ChatTopBar(
                        modelPreset = ModelPreset.AUTO,
                        chatMode = ChatMode.GENERAL,
                        isTemporaryMode = false,
                        onOpenDrawer = {},
                        onSelectModel = {},
                        onSelectMode = {},
                        onToggleTemporary = {},
                        onNewChat = {}
                    )
                    EmptyChatHome(
                        nickname = "Ali",
                        isTemporaryMode = false,
                        chatMode = ChatMode.STUDY,
                        trackLabel = "Terminal SV",
                        onSelectMode = {},
                        onQuickPrompt = { _, _ -> },
                        onQuickPhotoFix = {},
                        onStartVoiceChat = {}
                    )
                    UserMessageBubble(userMsg)
                    AssistantMessageBlock(
                        msg = assistantMsg,
                        isSpeaking = false,
                        isLastAssistant = true,
                        onReadAloud = {},
                        onRegenerate = {},
                        onFeedback = {},
                        onOpenMemories = {},
                        onOpenPhotoEditor = {},
                        onSaveMessage = {}
                    )
                    ChatComposerBar(
                        text = "",
                        attachments = listOf(bmp),
                        isGenerating = false,
                        isListeningDictation = false,
                        forcePhotoFixNext = true,
                        onTextChange = {},
                        onRemoveAttachment = {},
                        onClearPhotoFixFlag = {},
                        onOpenAttachSheet = {},
                        onOpenEmojiSheet = {},
                        onToggleDictation = {},
                        onStartVoiceChat = {},
                        onSend = {},
                        onStop = {}
                    )
                }
            }
        }
        rule.waitForIdle()
    }

    @Test
    fun historyDrawerRenders() {
        val convs = listOf(
            ConversationRecord(id = "c1", userId = "u", title = "Physics Exam", lastMessagePreview = "Given v=10"),
            ConversationRecord(id = "c2", userId = "u", title = "Fiqh Question", lastMessagePreview = "Wudu ruling")
        )
        rule.setContent {
            SuperAiTheme {
                HistoryDrawerContent(
                    conversations = convs,
                    activeConversationId = "c1",
                    searchQuery = "",
                    userDisplayName = "Ali",
                    userEmail = "ali@example.com",
                    userPhotoUrl = null,
                    onSearchChange = {},
                    onNewChat = {},
                    onStartTemporaryChat = {},
                    onStartModeChat = {},
                    onSelectConversation = {},
                    onRenameConversation = { _, _ -> },
                    onDeleteConversation = {},
                    onOpenSettings = {}
                )
            }
        }
        rule.waitForIdle()
    }

    @Test
    fun settingsScreenRenders() {
        rule.setContent {
            SuperAiTheme {
                SettingsScreen(
                    settings = UserSettings(instagramHandle = "test"),
                    memoriesCount = 2,
                    chatRecapsCount = 3,
                    userDisplayName = "Ali",
                    userEmail = "ali@example.com",
                    userPhotoUrl = null,
                    onBack = {},
                    onOpenCustomization = {},
                    onOpenMemories = {},
                    onSaveSocials = { _, _, _, _ -> },
                    onClearAllChats = {},
                    onSignOut = {}
                )
            }
        }
        rule.waitForIdle()
    }

    @Test
    fun customizationScreenOpensPopupSheet() {
        rule.setContent {
            SuperAiTheme {
                CustomizationScreen(
                    settings = UserSettings(),
                    onBack = {},
                    onThemeChange = {},
                    onThemePaletteChange = {},
                    onBubbleStyleChange = {},
                    onAmbientEffectsChange = {},
                    onShowTimestampsChange = {},
                    onHapticsEnabledChange = {},
                    onTextScaleChange = {},
                    onMemoryEnabledChange = {},
                    onAutoSaveChatRecapsChange = {},
                    onPersonalityChange = {},
                    onReplyLengthChange = {},
                    onDefaultModelChange = {},
                    onDefaultChatModeChange = {},
                    onAutoReadRepliesChange = {},
                    onSavePersonalization = { _, _, _, _, _ -> },
                    onSaveVoiceSettings = { _, _, _ -> },
                    onPreviewVoice = { _, _ -> },
                    onResetSettings = {}
                )
            }
        }
        rule.waitForIdle()
        rule.onNodeWithTag("custom_card_theme").performScrollTo().performClick()
        rule.waitForIdle()
        rule.onNodeWithTag("custom_sheet_theme").assertExists()
    }

    @Test
    fun manageMemoriesBothTabsRender() {
        val mems = listOf(
            MemoryRecord(id = "m1", userId = "u", category = MemoryCategory.ABOUT.id, factText = "Lives in Sour"),
            MemoryRecord(id = "m2", userId = "u", category = MemoryCategory.STUDY.id, factText = "Terminal SV"),
            MemoryRecord(id = "recap_c1", userId = "u", category = MemoryCategory.CHAT_RECAP.id, factText = "Physics (Dec 25): Reviewed kinematics")
        )
        rule.setContent {
            SuperAiTheme {
                ManageMemoriesScreen(
                    memories = mems,
                    onBack = {},
                    onAddMemory = { _, _ -> },
                    onUpdateMemory = { _, _, _ -> },
                    onDeleteMemory = {},
                    onClearPersonal = {},
                    onClearChatRecaps = {}
                )
            }
        }
        rule.waitForIdle()
        rule.onNodeWithTag("memories_tab_recaps").performClick()
        rule.waitForIdle()
        rule.onNodeWithTag("memories_tab_about").performClick()
        rule.waitForIdle()
    }

    @Test
    fun voiceOverlayRenders() {
        rule.setContent {
            SuperAiTheme {
                VoiceChatOverlay(
                    phase = VoicePhase.LISTENING,
                    partialTranscript = "Hello",
                    lastAssistantLine = "Hey friend!",
                    statusNote = null,
                    selectedVoice = UserSettings().voiceStyle,
                    onSelectVoice = {},
                    onTapOrb = {},
                    onToggleMute = {},
                    onClose = {}
                )
            }
        }
        rule.waitForIdle()
    }

    @Test
    fun photoEditorRenders() {
        val bmp = sampleBitmap()
        val session = PhotoFixSession(
            id = "s1",
            originalBitmap = bmp,
            editedBitmap = bmp,
            params = PhotoEditParams(),
            summary = "Test"
        )
        rule.setContent {
            SuperAiTheme {
                FullPhotoEditorOverlay(
                    session = session,
                    onUpdateParams = { _, _ -> },
                    onUndo = {},
                    onRedo = {},
                    onReset = {},
                    onSaveMessage = {},
                    onClose = {}
                )
            }
        }
        rule.waitForIdle()
    }

    @Test
    fun themePickerAndStreamingAndGuestSettingsRender() {
        val streamingMsg = ChatMessageUi(
            id = "s_msg",
            role = "assistant",
            text = "",
            streaming = true
        )
        rule.setContent {
            SuperAiTheme(themePalette = com.example.data.AppThemePalette.SUNSET) {
                androidx.compose.foundation.layout.Column {
                    AssistantMessageBlock(
                        msg = streamingMsg,
                        isSpeaking = false,
                        isLastAssistant = true,
                        onReadAloud = {},
                        onRegenerate = {},
                        onFeedback = {},
                        onOpenMemories = {},
                        onOpenPhotoEditor = {},
                        onSaveMessage = {}
                    )
                    SettingsScreen(
                        settings = UserSettings(themePalette = com.example.data.AppThemePalette.VIOLET),
                        memoriesCount = 1,
                        chatRecapsCount = 1,
                        userDisplayName = "Guest",
                        userEmail = "Saved on this phone only",
                        userPhotoUrl = null,
                        isGuestMode = true,
                        onBack = {},
                        onOpenCustomization = {},
                        onOpenMemories = {},
                        onSaveSocials = { _, _, _, _ -> },
                        onClearAllChats = {},
                        onSignOut = {}
                    )
                }
            }
        }
        rule.waitForIdle()
    }
}
