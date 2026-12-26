package com.example.features.settings

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.ChatBubbleOutline
import androidx.compose.material.icons.rounded.FormatSize
import androidx.compose.material.icons.rounded.Mood
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.RecordVoiceOver
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.AppThemePalette
import com.example.data.BubbleStyle
import com.example.data.ChatMode
import com.example.data.EmojiVibe
import com.example.data.LanguageVibe
import com.example.data.LebaneseTrack
import com.example.data.ModelPreset
import com.example.data.PersonalityStyle
import com.example.data.ReplyLength
import com.example.data.TextScale
import com.example.data.ThemeMode
import com.example.data.UserSettings
import com.example.data.VoiceStyle
import com.example.ui.theme.AccentFiqhGold
import com.example.ui.theme.AccentStudyEmerald
import com.example.ui.theme.LocalSuperAiPalette
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CustomizationScreen(
    settings: UserSettings,
    onBack: () -> Unit,
    onThemeChange: (ThemeMode) -> Unit,
    onThemePaletteChange: (AppThemePalette) -> Unit,
    onBubbleStyleChange: (BubbleStyle) -> Unit,
    onAmbientEffectsChange: (Boolean) -> Unit,
    onShowTimestampsChange: (Boolean) -> Unit,
    onHapticsEnabledChange: (Boolean) -> Unit,
    onTextScaleChange: (TextScale) -> Unit,
    onMemoryEnabledChange: (Boolean) -> Unit,
    onAutoSaveChatRecapsChange: (Boolean) -> Unit,
    onPersonalityChange: (PersonalityStyle) -> Unit,
    onReplyLengthChange: (ReplyLength) -> Unit,
    onDefaultModelChange: (ModelPreset) -> Unit,
    onDefaultChatModeChange: (ChatMode) -> Unit,
    onAutoReadRepliesChange: (Boolean) -> Unit,
    onSavePersonalization: (String, String, LebaneseTrack, LanguageVibe, EmojiVibe) -> Unit,
    onSaveVoiceSettings: (VoiceStyle, Float, Boolean) -> Unit,
    onPreviewVoice: (VoiceStyle, Float) -> Unit,
    onResetSettings: () -> Unit
) {
    BackHandler(onBack = onBack)
    val activePalette = LocalSuperAiPalette.current

    var activeSheet by remember { mutableStateOf<CustomizationCategory?>(null) }
    var showResetConfirm by remember { mutableStateOf(false) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text("Customization", fontWeight = FontWeight.Bold)
                        Text(
                            text = "Tap any tile to customize",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                },
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("custom_back_button")) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background
                )
            )
        },
        containerColor = MaterialTheme.colorScheme.background
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                SettingsGroupCard {
                    MiniChatPreviewCard(settings = settings)
                }
            }

            item {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.padding(start = 6.dp, top = 2.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Tune,
                        contentDescription = null,
                        tint = activePalette.accent,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = "Choose what to customize",
                        style = MaterialTheme.typography.labelLarge,
                        color = activePalette.accent,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    CustomizationTileCard(
                        icon = Icons.Rounded.Palette,
                        iconTint = activePalette.accent,
                        title = "Theme & Colors",
                        valueSummary = "${settings.themePalette.emoji} ${settings.themePalette.label}",
                        badge = settings.themeMode.label.replace(" default", ""),
                        testTag = "custom_card_theme",
                        modifier = Modifier.weight(1f),
                        onClick = { activeSheet = CustomizationCategory.THEME }
                    )
                    CustomizationTileCard(
                        icon = Icons.Rounded.ChatBubbleOutline,
                        iconTint = activePalette.accentSecondary,
                        title = "Bubbles & Text",
                        valueSummary = settings.bubbleStyle.label,
                        badge = settings.textScale.label,
                        testTag = "custom_card_bubbles",
                        modifier = Modifier.weight(1f),
                        onClick = { activeSheet = CustomizationCategory.BUBBLES }
                    )
                }
            }

            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    CustomizationTileCard(
                        icon = Icons.Rounded.Mood,
                        iconTint = AccentFiqhGold,
                        title = "Personality",
                        valueSummary = "${settings.personalityStyle.emoji} ${settings.personalityStyle.label}",
                        badge = when (settings.replyLength) {
                            ReplyLength.CONCISE -> "Short"
                            ReplyLength.BALANCED -> "Balanced"
                            ReplyLength.DETAILED -> "Detailed"
                        },
                        testTag = "custom_card_personality",
                        modifier = Modifier.weight(1f),
                        onClick = { activeSheet = CustomizationCategory.PERSONALITY }
                    )
                    CustomizationTileCard(
                        icon = Icons.Rounded.FormatSize,
                        iconTint = AccentStudyEmerald,
                        title = "Name & Rules",
                        valueSummary = settings.nickname.ifBlank { "No nickname" },
                        badge = settings.lebaneseTrack.label.substringBefore(" ("),
                        testTag = "custom_card_identity",
                        modifier = Modifier.weight(1f),
                        onClick = { activeSheet = CustomizationCategory.IDENTITY }
                    )
                }
            }

            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    CustomizationTileCard(
                        icon = Icons.Rounded.RecordVoiceOver,
                        iconTint = activePalette.accent,
                        title = "Voice & Sound",
                        valueSummary = settings.voiceStyle.label.substringBefore(" ("),
                        badge = "${String.format(Locale.US, "%.2f", settings.speechSpeed)}x",
                        testTag = "custom_card_voice",
                        modifier = Modifier.weight(1f),
                        onClick = { activeSheet = CustomizationCategory.VOICE }
                    )
                    CustomizationTileCard(
                        icon = Icons.Rounded.Speed,
                        iconTint = activePalette.accentSecondary,
                        title = "Chat Defaults",
                        valueSummary = "${settings.defaultChatMode.emoji} ${if (settings.defaultChatMode == ChatMode.STUDY) "Study" else settings.defaultChatMode.label}",
                        badge = settings.defaultModelPreset.id.replaceFirstChar { it.uppercase() },
                        testTag = "custom_card_defaults",
                        modifier = Modifier.weight(1f),
                        onClick = { activeSheet = CustomizationCategory.DEFAULTS }
                    )
                }
            }

            item {
                Spacer(Modifier.height(2.dp))
                SettingsGroupCard {
                    SettingsRow(
                        icon = Icons.Rounded.RestartAlt,
                        title = "Reset all customizations",
                        subtitle = "Restore default theme, vibe, voice & chat options",
                        testTag = "custom_reset_button",
                        onClick = { showResetConfirm = true }
                    )
                }
                Spacer(Modifier.height(20.dp))
            }
        }
    }

    // Pop-up modal sheets when user taps a customization tile
    when (activeSheet) {
        CustomizationCategory.THEME -> ThemeCustomizationSheet(
            settings = settings,
            onThemePaletteChange = onThemePaletteChange,
            onThemeChange = onThemeChange,
            onAmbientEffectsChange = onAmbientEffectsChange,
            onDismiss = { activeSheet = null }
        )

        CustomizationCategory.BUBBLES -> BubblesCustomizationSheet(
            settings = settings,
            onBubbleStyleChange = onBubbleStyleChange,
            onTextScaleChange = onTextScaleChange,
            onShowTimestampsChange = onShowTimestampsChange,
            onHapticsEnabledChange = onHapticsEnabledChange,
            onDismiss = { activeSheet = null }
        )

        CustomizationCategory.PERSONALITY -> PersonalityCustomizationSheet(
            settings = settings,
            onPersonalityChange = onPersonalityChange,
            onReplyLengthChange = onReplyLengthChange,
            onSavePersonalization = onSavePersonalization,
            onDismiss = { activeSheet = null }
        )

        CustomizationCategory.IDENTITY -> IdentityCustomizationSheet(
            settings = settings,
            onSavePersonalization = onSavePersonalization,
            onDismiss = { activeSheet = null }
        )

        CustomizationCategory.VOICE -> VoiceCustomizationSheet(
            settings = settings,
            onSaveVoiceSettings = onSaveVoiceSettings,
            onAutoReadRepliesChange = onAutoReadRepliesChange,
            onPreviewVoice = onPreviewVoice,
            onDismiss = { activeSheet = null }
        )

        CustomizationCategory.DEFAULTS -> DefaultsCustomizationSheet(
            settings = settings,
            onDefaultChatModeChange = onDefaultChatModeChange,
            onDefaultModelChange = onDefaultModelChange,
            onMemoryEnabledChange = onMemoryEnabledChange,
            onAutoSaveChatRecapsChange = onAutoSaveChatRecapsChange,
            onDismiss = { activeSheet = null }
        )

        null -> Unit
    }

    if (showResetConfirm) {
        AlertDialog(
            onDismissRequest = { showResetConfirm = false },
            title = { Text("Reset customizations?") },
            text = {
                Text("This resets your theme, bubble style, personality, voice speed, and chat defaults back to SuperAI defaults. Your chats and memories stay safe.")
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        onResetSettings()
                        showResetConfirm = false
                    }
                ) { Text("Reset") }
            },
            dismissButton = {
                TextButton(onClick = { showResetConfirm = false }) { Text("Cancel") }
            }
        )
    }
}

@Composable
private fun CustomizationTileCard(
    icon: ImageVector,
    iconTint: Color,
    title: String,
    valueSummary: String,
    badge: String,
    testTag: String,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val activePalette = LocalSuperAiPalette.current
    Surface(
        shape = RoundedCornerShape(22.dp),
        color = MaterialTheme.colorScheme.surfaceContainer.copy(alpha = 0.94f),
        border = BorderStroke(1.dp, iconTint.copy(alpha = 0.24f)),
        modifier = modifier
            .testTag(testTag)
            .clip(RoundedCornerShape(22.dp))
            .clickable(onClick = onClick)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(RoundedCornerShape(13.dp))
                        .background(iconTint.copy(alpha = 0.16f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = iconTint,
                        modifier = Modifier.size(21.dp)
                    )
                }
                Icon(
                    imageVector = Icons.Rounded.AutoAwesome,
                    contentDescription = null,
                    tint = activePalette.accent.copy(alpha = 0.55f),
                    modifier = Modifier.size(16.dp)
                )
            }

            Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = valueSummary,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Surface(
                shape = RoundedCornerShape(10.dp),
                color = iconTint.copy(alpha = 0.12f)
            ) {
                Text(
                    text = badge,
                    style = MaterialTheme.typography.labelSmall,
                    color = iconTint,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                )
            }
        }
    }
}
