package com.example.features.settings

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.ChatBubbleOutline
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.FormatSize
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.Mood
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Psychology
import androidx.compose.material.icons.rounded.RecordVoiceOver
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.Vibration
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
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
import com.example.features.chat.ThemeSwatchRow
import com.example.ui.theme.AccentFiqhGold
import com.example.ui.theme.AccentStudyEmerald
import com.example.ui.theme.LocalSuperAiPalette
import java.util.Locale

internal enum class CustomizationCategory {
    THEME,
    BUBBLES,
    PERSONALITY,
    IDENTITY,
    VOICE,
    DEFAULTS
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun CustomizationPopupSheet(
    title: String,
    subtitle: String,
    icon: ImageVector,
    iconTint: Color,
    testTag: String,
    onDismiss: () -> Unit,
    content: @Composable ColumnScope.() -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
        modifier = Modifier.testTag(testTag)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(iconTint.copy(alpha = 0.16f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = iconTint,
                        modifier = Modifier.size(22.dp)
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier.testTag("${testTag}_close")
                ) {
                    Icon(Icons.Rounded.Close, contentDescription = "Close")
                }
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            content()

            Spacer(Modifier.height(4.dp))
            Button(
                onClick = onDismiss,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .testTag("${testTag}_done")
            ) {
                Text("Done", fontWeight = FontWeight.SemiBold)
            }
        }
    }
}

@Composable
internal fun SheetLabel(text: String, helper: String? = null) {
    Column(modifier = Modifier.padding(top = 4.dp)) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.Bold,
            color = LocalSuperAiPalette.current.accent
        )
        if (!helper.isNullOrBlank()) {
            Text(
                text = helper,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
internal fun ThemeCustomizationSheet(
    settings: UserSettings,
    onThemePaletteChange: (AppThemePalette) -> Unit,
    onThemeChange: (ThemeMode) -> Unit,
    onAmbientEffectsChange: (Boolean) -> Unit,
    onDismiss: () -> Unit
) {
    val activePalette = LocalSuperAiPalette.current
    CustomizationPopupSheet(
        title = "Theme & Colors",
        subtitle = "Pick a color vibe, brightness & glow",
        icon = Icons.Rounded.Palette,
        iconTint = activePalette.accent,
        testTag = "custom_sheet_theme",
        onDismiss = onDismiss
    ) {
        SheetLabel(
            text = "Color vibe",
            helper = "${settings.themePalette.emoji} ${settings.themePalette.label} — ${settings.themePalette.subtitle}"
        )
        ThemeSwatchRow(
            selectedPalette = settings.themePalette,
            isDark = activePalette.isDark,
            onSelectPalette = onThemePaletteChange
        )

        SheetLabel(text = "Brightness")
        SegmentedOptionRow(
            labels = listOf("System", "Light", "Dark"),
            selectedIndex = ThemeMode.entries.indexOf(settings.themeMode),
            tagPrefix = "custom_brightness",
            onSelect = { onThemeChange(ThemeMode.entries[it]) }
        )

        SettingsGroupCard {
            SettingsToggleRow(
                icon = Icons.Rounded.AutoAwesome,
                title = "Live background glow",
                subtitle = "Soft drifting aurora behind chats",
                checked = settings.ambientEffectsEnabled,
                onCheckedChange = onAmbientEffectsChange,
                testTag = "custom_ambient_toggle"
            )
        }
    }
}

@Composable
internal fun BubblesCustomizationSheet(
    settings: UserSettings,
    onBubbleStyleChange: (BubbleStyle) -> Unit,
    onTextScaleChange: (TextScale) -> Unit,
    onShowTimestampsChange: (Boolean) -> Unit,
    onHapticsEnabledChange: (Boolean) -> Unit,
    onDismiss: () -> Unit
) {
    val activePalette = LocalSuperAiPalette.current
    CustomizationPopupSheet(
        title = "Bubbles & Layout",
        subtitle = "Tune bubble style, text size & feel",
        icon = Icons.Rounded.ChatBubbleOutline,
        iconTint = activePalette.accentSecondary,
        testTag = "custom_sheet_bubbles",
        onDismiss = onDismiss
    ) {
        SheetLabel(text = "Bubble style", helper = settings.bubbleStyle.subtitle)
        SegmentedOptionRow(
            labels = BubbleStyle.entries.map { it.label },
            selectedIndex = BubbleStyle.entries.indexOf(settings.bubbleStyle),
            tagPrefix = "custom_bubble_style",
            onSelect = { onBubbleStyleChange(BubbleStyle.entries[it]) }
        )

        SheetLabel(text = "Text size", helper = "Applies everywhere inside SuperAI")
        SegmentedOptionRow(
            labels = TextScale.entries.map { it.label },
            selectedIndex = TextScale.entries.indexOf(settings.textScale),
            tagPrefix = "custom_text_scale",
            onSelect = { onTextScaleChange(TextScale.entries[it]) }
        )

        SettingsGroupCard {
            SettingsToggleRow(
                icon = Icons.Rounded.Schedule,
                title = "Show timestamps",
                subtitle = "Display exact time on chat messages",
                checked = settings.showTimestamps,
                onCheckedChange = onShowTimestampsChange,
                testTag = "custom_timestamps_toggle"
            )
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            SettingsToggleRow(
                icon = Icons.Rounded.Vibration,
                title = "Haptic feedback",
                subtitle = "Subtle tap vibration on send, copy & voice",
                checked = settings.hapticsEnabled,
                onCheckedChange = onHapticsEnabledChange,
                testTag = "custom_haptics_toggle"
            )
        }
    }
}

@Composable
internal fun PersonalityCustomizationSheet(
    settings: UserSettings,
    onPersonalityChange: (PersonalityStyle) -> Unit,
    onReplyLengthChange: (ReplyLength) -> Unit,
    onSavePersonalization: (String, String, LebaneseTrack, LanguageVibe, EmojiVibe) -> Unit,
    onDismiss: () -> Unit
) {
    val activePalette = LocalSuperAiPalette.current
    CustomizationPopupSheet(
        title = "Personality & Tone",
        subtitle = "Shape how SuperAI talks and reacts",
        icon = Icons.Rounded.Mood,
        iconTint = AccentFiqhGold,
        testTag = "custom_sheet_personality",
        onDismiss = onDismiss
    ) {
        SheetLabel(
            text = "Friend vibe",
            helper = "${settings.personalityStyle.emoji} ${settings.personalityStyle.label} — ${settings.personalityStyle.subtitle}"
        )
        PersonalityChipRow(
            selected = settings.personalityStyle,
            onSelect = onPersonalityChange
        )

        SheetLabel(text = "Reply length", helper = settings.replyLength.subtitle)
        SegmentedOptionRow(
            labels = listOf("Short", "Balanced", "Detailed"),
            selectedIndex = ReplyLength.entries.indexOf(settings.replyLength),
            tagPrefix = "custom_reply_length",
            onSelect = { onReplyLengthChange(ReplyLength.entries[it]) }
        )

        SheetLabel(text = "Emoji expressiveness")
        SegmentedOptionRow(
            labels = listOf("Minimal", "Natural", "Rich"),
            selectedIndex = EmojiVibe.entries.indexOf(settings.emojiVibe),
            tagPrefix = "custom_emoji_vibe",
            onSelect = {
                onSavePersonalization(
                    settings.nickname,
                    settings.customInstructions,
                    settings.lebaneseTrack,
                    settings.languageVibe,
                    EmojiVibe.entries[it]
                )
            }
        )

        SheetLabel(text = "Language style")
        SettingsGroupCard {
            LanguageVibe.entries.forEachIndexed { idx, vibe ->
                val selected = vibe == settings.languageVibe
                if (idx > 0) HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable {
                            onSavePersonalization(
                                settings.nickname,
                                settings.customInstructions,
                                settings.lebaneseTrack,
                                vibe,
                                settings.emojiVibe
                            )
                        }
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Language,
                        contentDescription = null,
                        tint = if (selected) activePalette.accent else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(10.dp))
                    Text(
                        text = vibe.label,
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
                        modifier = Modifier.weight(1f)
                    )
                    if (selected) {
                        Icon(
                            imageVector = Icons.Rounded.CheckCircle,
                            contentDescription = "Selected",
                            tint = activePalette.accent,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
internal fun IdentityCustomizationSheet(
    settings: UserSettings,
    onSavePersonalization: (String, String, LebaneseTrack, LanguageVibe, EmojiVibe) -> Unit,
    onDismiss: () -> Unit
) {
    val activePalette = LocalSuperAiPalette.current
    var nick by remember(settings.nickname) { mutableStateOf(settings.nickname) }
    var extra by remember(settings.customInstructions) { mutableStateOf(settings.customInstructions) }
    var track by remember(settings.lebaneseTrack) { mutableStateOf(settings.lebaneseTrack) }

    CustomizationPopupSheet(
        title = "Nickname & Rules",
        subtitle = "Name, personal rules & study track",
        icon = Icons.Rounded.FormatSize,
        iconTint = AccentStudyEmerald,
        testTag = "custom_sheet_identity",
        onDismiss = {
            onSavePersonalization(nick, extra, track, settings.languageVibe, settings.emojiVibe)
            onDismiss()
        }
    ) {
        OutlinedTextField(
            value = nick,
            onValueChange = { nick = it.take(40) },
            label = { Text("What should I call you?") },
            placeholder = { Text("e.g., Ali, Sara, bro...") },
            singleLine = true,
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("custom_nickname_input")
        )
        OutlinedTextField(
            value = extra,
            onValueChange = { extra = it.take(500) },
            label = { Text("Custom rules for SuperAI") },
            placeholder = { Text("e.g., Joke around sometimes, explain physics simply") },
            minLines = 3,
            maxLines = 5,
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("custom_rules_input")
        )

        SheetLabel(text = "Lebanese Study Track", helper = "Tailors Study Mode explanations & exam help")
        SettingsGroupCard {
            LebaneseTrack.entries.forEachIndexed { idx, item ->
                val selected = item == track
                if (idx > 0) HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { track = item }
                        .padding(horizontal = 14.dp, vertical = 11.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = item.label,
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = item.description,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    if (selected) {
                        Icon(
                            imageVector = Icons.Rounded.CheckCircle,
                            contentDescription = "Selected",
                            tint = activePalette.accent,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
internal fun VoiceCustomizationSheet(
    settings: UserSettings,
    onSaveVoiceSettings: (VoiceStyle, Float, Boolean) -> Unit,
    onAutoReadRepliesChange: (Boolean) -> Unit,
    onPreviewVoice: (VoiceStyle, Float) -> Unit,
    onDismiss: () -> Unit
) {
    val activePalette = LocalSuperAiPalette.current
    CustomizationPopupSheet(
        title = "Voice & Sound",
        subtitle = "Pick a voice, pace & speaking habits",
        icon = Icons.Rounded.RecordVoiceOver,
        iconTint = activePalette.accent,
        testTag = "custom_sheet_voice",
        onDismiss = onDismiss
    ) {
        SheetLabel(text = "Voice style")
        SettingsGroupCard {
            VoiceStyle.entries.forEachIndexed { idx, voice ->
                val selected = voice == settings.voiceStyle
                if (idx > 0) HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable {
                            onSaveVoiceSettings(voice, settings.speechSpeed, settings.autoListenVoice)
                        }
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = voice.label,
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                        )
                        Text(
                            text = voice.description,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    if (selected) {
                        Icon(
                            imageVector = Icons.Rounded.CheckCircle,
                            contentDescription = "Selected",
                            tint = activePalette.accent,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }
        }

        Column {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                SheetLabel(text = "Speech speed")
                Text(
                    text = "${String.format(Locale.US, "%.2f", settings.speechSpeed)}x",
                    style = MaterialTheme.typography.labelLarge,
                    color = activePalette.accent,
                    fontWeight = FontWeight.Bold
                )
            }
            Slider(
                value = settings.speechSpeed,
                onValueChange = {
                    onSaveVoiceSettings(settings.voiceStyle, it, settings.autoListenVoice)
                },
                valueRange = 0.75f..1.35f
            )
            OutlinedButton(
                onClick = { onPreviewVoice(settings.voiceStyle, settings.speechSpeed) },
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.dp, activePalette.accent.copy(alpha = 0.5f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
            ) {
                Icon(Icons.Rounded.PlayArrow, contentDescription = null)
                Spacer(Modifier.width(6.dp))
                Text("Preview voice")
            }
        }

        SettingsGroupCard {
            SettingsToggleRow(
                icon = Icons.Rounded.RecordVoiceOver,
                title = "Auto-listen in voice chat",
                subtitle = "Keep listening hands-free after each reply",
                checked = settings.autoListenVoice,
                onCheckedChange = {
                    onSaveVoiceSettings(settings.voiceStyle, settings.speechSpeed, it)
                }
            )
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            SettingsToggleRow(
                icon = Icons.AutoMirrored.Rounded.VolumeUp,
                title = "Auto-read replies aloud",
                subtitle = "Speak every text reply automatically",
                checked = settings.autoReadReplies,
                onCheckedChange = onAutoReadRepliesChange,
                testTag = "custom_autoread_toggle"
            )
        }
    }
}

@Composable
internal fun DefaultsCustomizationSheet(
    settings: UserSettings,
    onDefaultChatModeChange: (ChatMode) -> Unit,
    onDefaultModelChange: (ModelPreset) -> Unit,
    onMemoryEnabledChange: (Boolean) -> Unit,
    onAutoSaveChatRecapsChange: (Boolean) -> Unit,
    onDismiss: () -> Unit
) {
    val activePalette = LocalSuperAiPalette.current
    CustomizationPopupSheet(
        title = "Chat Defaults",
        subtitle = "Starting mode, speed & memory behavior",
        icon = Icons.Rounded.Speed,
        iconTint = activePalette.accentSecondary,
        testTag = "custom_sheet_defaults",
        onDismiss = onDismiss
    ) {
        SheetLabel(text = "Default new chat mode", helper = "Selected automatically when you start fresh")
        SegmentedOptionRow(
            labels = ChatMode.entries.map { "${it.emoji} ${if (it == ChatMode.STUDY) "Study" else it.label}" },
            selectedIndex = ChatMode.entries.indexOf(settings.defaultChatMode),
            tagPrefix = "custom_default_mode",
            onSelect = { onDefaultChatModeChange(ChatMode.entries[it]) }
        )

        SheetLabel(text = "Default AI speed", helper = settings.defaultModelPreset.subtitle)
        SegmentedOptionRow(
            labels = listOf("Auto", "Fast", "Thinking"),
            selectedIndex = ModelPreset.entries.indexOf(settings.defaultModelPreset),
            tagPrefix = "custom_default_model",
            onSelect = { onDefaultModelChange(ModelPreset.entries[it]) }
        )

        SettingsGroupCard {
            SettingsToggleRow(
                icon = Icons.Rounded.Psychology,
                title = "Remember facts about me",
                subtitle = "Use saved memories across conversations",
                checked = settings.memoryEnabled,
                onCheckedChange = onMemoryEnabledChange,
                iconTint = AccentStudyEmerald,
                testTag = "custom_memory_toggle"
            )
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            SettingsToggleRow(
                icon = Icons.Rounded.History,
                title = "Auto-save chat recaps",
                subtitle = "Summarize every chat automatically for context",
                checked = settings.autoSaveChatRecaps,
                enabled = settings.memoryEnabled,
                onCheckedChange = onAutoSaveChatRecapsChange,
                testTag = "custom_recaps_toggle"
            )
        }
    }
}
