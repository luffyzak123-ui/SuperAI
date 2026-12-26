package com.example.features.chat

import android.graphics.Bitmap
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.VolumeOff
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.AutoFixHigh
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.EditNote
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.Menu
import androidx.compose.material.icons.automirrored.rounded.MenuBook
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.Mood
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.Psychology
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.StarBorder
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.Style
import androidx.compose.material.icons.rounded.ThumbDown
import androidx.compose.material.icons.rounded.ThumbUp
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.BubbleStyle
import com.example.data.ChatMessageUi
import com.example.data.ChatMode
import com.example.data.DocumentAttachment
import com.example.data.ModelPreset
import com.example.data.PhotoFixSession
import com.example.features.photo.BeforeAfterPhotoCard
import com.example.ui.theme.AccentFiqhGold
import com.example.ui.theme.AccentStudyEmerald
import com.example.ui.theme.AccentTempAmber
import com.example.ui.theme.LocalSuperAiPalette
import com.example.util.ChatExportFormatter
import com.example.util.ShareUtils
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private fun formatMessageTime(timestampMillis: Long): String =
    SimpleDateFormat("h:mm a", Locale.getDefault()).format(Date(timestampMillis))

@Composable
fun ChatTopBar(
    modelPreset: ModelPreset,
    chatMode: ChatMode,
    isTemporaryMode: Boolean,
    onOpenDrawer: () -> Unit,
    onSelectModel: (ModelPreset) -> Unit,
    onSelectMode: (ChatMode) -> Unit,
    onToggleTemporary: () -> Unit,
    onOpenThemePicker: () -> Unit = {},
    onNewChat: () -> Unit
) {
    val palette = LocalSuperAiPalette.current
    var modelMenuExpanded by remember { mutableStateOf(false) }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 6.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        IconButton(onClick = onOpenDrawer, modifier = Modifier.testTag("open_drawer_button")) {
            Icon(
                imageVector = Icons.Rounded.Menu,
                contentDescription = "Open menu",
                tint = MaterialTheme.colorScheme.onBackground
            )
        }

        // Centered Frosted Model & Mode Picker Pill
        Box {
            Surface(
                onClick = { modelMenuExpanded = true },
                shape = RoundedCornerShape(22.dp),
                color = if (isTemporaryMode) AccentTempAmber.copy(alpha = 0.16f)
                else MaterialTheme.colorScheme.surfaceContainer.copy(alpha = 0.88f),
                border = BorderStroke(
                    width = 1.dp,
                    color = if (isTemporaryMode) AccentTempAmber.copy(alpha = 0.55f)
                    else palette.accent.copy(alpha = 0.28f)
                ),
                modifier = Modifier.testTag("model_picker_button")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 13.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(7.dp)
                ) {
                    if (isTemporaryMode) {
                        Icon(
                            Icons.Rounded.VisibilityOff,
                            contentDescription = null,
                            tint = AccentTempAmber,
                            modifier = Modifier.size(16.dp)
                        )
                    } else {
                        Box(
                            modifier = Modifier
                                .size(9.dp)
                                .clip(CircleShape)
                                .background(palette.accentBrush)
                        )
                    }
                    Text(
                        text = if (isTemporaryMode) "Temporary" else "${chatMode.emoji} ${modelPreset.title}",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Icon(
                        Icons.Rounded.KeyboardArrowDown,
                        contentDescription = "Choose model or mode",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }

            DropdownMenu(
                expanded = modelMenuExpanded,
                onDismissRequest = { modelMenuExpanded = false }
            ) {
                ModelPreset.entries.forEach { preset ->
                    DropdownMenuItem(
                        text = {
                            Column {
                                Text(preset.title, fontWeight = FontWeight.SemiBold)
                                Text(
                                    preset.subtitle,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        },
                        trailingIcon = {
                            if (preset == modelPreset) {
                                Icon(Icons.Rounded.Check, contentDescription = null, tint = palette.accent, modifier = Modifier.size(18.dp))
                            }
                        },
                        onClick = {
                            onSelectModel(preset)
                            modelMenuExpanded = false
                        }
                    )
                }
                androidx.compose.material3.HorizontalDivider()
                ChatMode.entries.forEach { mode ->
                    DropdownMenuItem(
                        text = { Text("${mode.emoji} ${mode.label} mode") },
                        trailingIcon = {
                            if (mode == chatMode) {
                                Icon(Icons.Rounded.Check, contentDescription = null, tint = palette.accent, modifier = Modifier.size(18.dp))
                            }
                        },
                        onClick = {
                            onSelectMode(mode)
                            modelMenuExpanded = false
                        }
                    )
                }
            }
        }

        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(
                onClick = onOpenThemePicker,
                modifier = Modifier.testTag("theme_picker_button")
            ) {
                Icon(
                    imageVector = Icons.Rounded.Palette,
                    contentDescription = "Change theme",
                    tint = palette.accent
                )
            }
            IconButton(
                onClick = onToggleTemporary,
                modifier = Modifier.testTag("temporary_chat_toggle")
            ) {
                Icon(
                    imageVector = Icons.Rounded.VisibilityOff,
                    contentDescription = if (isTemporaryMode) "Exit temporary chat" else "Start temporary chat",
                    tint = if (isTemporaryMode) AccentTempAmber else MaterialTheme.colorScheme.onBackground
                )
            }
            IconButton(
                onClick = onNewChat,
                modifier = Modifier.testTag("new_chat_button")
            ) {
                Icon(
                    imageVector = Icons.Rounded.EditNote,
                    contentDescription = "New chat",
                    tint = MaterialTheme.colorScheme.onBackground
                )
            }
        }
    }
}

@Composable
fun EmptyChatHome(
    nickname: String,
    isTemporaryMode: Boolean,
    chatMode: ChatMode,
    trackLabel: String,
    onSelectMode: (ChatMode) -> Unit,
    onQuickPrompt: (String, ChatMode) -> Unit,
    onQuickPhotoFix: () -> Unit,
    onStartVoiceChat: () -> Unit
) {
    val palette = LocalSuperAiPalette.current
    val orbEmoji = when {
        isTemporaryMode -> "🤫"
        chatMode == ChatMode.STUDY -> "📚"
        chatMode == ChatMode.FIQH -> "🕌"
        else -> "✨"
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 22.dp, vertical = 16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        if (isTemporaryMode) {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = AccentTempAmber.copy(alpha = 0.16f),
                border = BorderStroke(1.dp, AccentTempAmber.copy(alpha = 0.45f))
            ) {
                Text(
                    text = "Temporary chat • not saved to history or memory",
                    style = MaterialTheme.typography.labelMedium,
                    color = AccentTempAmber,
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                )
            }
            Spacer(Modifier.height(14.dp))
        }

        BreathingCompanionOrb(emoji = orbEmoji, isActive = false, orbSize = 86.dp)

        Spacer(Modifier.height(14.dp))

        val greeting = when {
            isTemporaryMode -> "Private chat — what's up?"
            chatMode == ChatMode.STUDY -> "Let's ace $trackLabel!"
            chatMode == ChatMode.FIQH -> "Ask your fiqh question"
            nickname.isNotBlank() -> "Hey $nickname, what's up?"
            else -> "What's on your mind?"
        }

        Text(
            text = greeting,
            style = MaterialTheme.typography.headlineMedium,
            color = MaterialTheme.colorScheme.onBackground,
            textAlign = TextAlign.Center,
            fontWeight = FontWeight.Bold
        )

        Spacer(Modifier.height(8.dp))

        val subtitle = when {
            chatMode == ChatMode.FIQH -> "Answered with Sayyed Ali Khamenei's rulings"
            chatMode == ChatMode.STUDY -> "Following the Lebanese MEHE / CRDP methodology"
            else -> "Your live friend — chat, study, voice & photo fix"
        }
        val subtitleColor = when (chatMode) {
            ChatMode.FIQH -> AccentFiqhGold
            ChatMode.STUDY -> AccentStudyEmerald
            ChatMode.GENERAL -> MaterialTheme.colorScheme.onSurfaceVariant
        }
        Text(
            text = subtitle,
            style = MaterialTheme.typography.bodySmall,
            color = subtitleColor,
            textAlign = TextAlign.Center
        )

        Spacer(Modifier.height(22.dp))

        // Vibrant Mode Switcher Pills
        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.horizontalScroll(rememberScrollState())
        ) {
            ChatMode.entries.forEach { mode ->
                val selected = mode == chatMode
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(22.dp))
                        .then(
                            if (selected) Modifier.background(palette.accentBrush)
                            else Modifier
                                .background(MaterialTheme.colorScheme.surfaceContainer.copy(alpha = 0.85f))
                                .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(22.dp))
                        )
                        .clickable { onSelectMode(mode) }
                        .padding(horizontal = 16.dp, vertical = 10.dp)
                ) {
                    Text(
                        text = "${mode.emoji} ${mode.label}",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                        color = if (selected) Color.White else MaterialTheme.colorScheme.onBackground
                    )
                }
            }
        }

        Spacer(Modifier.height(20.dp))

        // Vibrant Quick Action Cards
        Column(
            verticalArrangement = Arrangement.spacedBy(10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                StarterChip(
                    emoji = "📚",
                    label = "Study $trackLabel",
                    accent = AccentStudyEmerald,
                    modifier = Modifier.weight(1f)
                ) {
                    onQuickPrompt("Help me study for my $trackLabel official exams step by step! Give me a quick warm-up question.", ChatMode.STUDY)
                }
                StarterChip(
                    emoji = "🎨",
                    label = "Fix a photo",
                    accent = palette.accent,
                    modifier = Modifier.weight(1f)
                ) { onQuickPhotoFix() }
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                StarterChip(
                    emoji = "🕌",
                    label = "Fiqh ruling",
                    accent = AccentFiqhGold,
                    modifier = Modifier.weight(1f)
                ) {
                    onQuickPrompt("Can you explain a practical daily fiqh ruling according to Sayyed Ali Khamenei?", ChatMode.FIQH)
                }
                StarterChip(
                    emoji = "🎙️",
                    label = "Voice chat",
                    accent = palette.accentSecondary,
                    modifier = Modifier.weight(1f)
                ) { onStartVoiceChat() }
            }
        }
    }
}

@Composable
private fun StarterChip(
    emoji: String,
    label: String,
    accent: Color,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow.copy(alpha = 0.88f),
        border = BorderStroke(1.dp, accent.copy(alpha = 0.28f)),
        modifier = modifier
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(30.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(accent.copy(alpha = 0.16f)),
                contentAlignment = Alignment.Center
            ) {
                Text(text = emoji, fontSize = 15.sp)
            }
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onBackground,
                maxLines = 1
            )
        }
    }
}

@Composable
fun UserMessageBubble(
    msg: ChatMessageUi,
    bubbleStyle: BubbleStyle = BubbleStyle.GRADIENT,
    showTimestamp: Boolean = false,
    onEditMessage: ((String) -> Unit)? = null
) {
    val palette = LocalSuperAiPalette.current
    var visible by remember(msg.id) { mutableStateOf(false) }
    var showEditDialog by remember(msg.id) { mutableStateOf(false) }
    LaunchedEffect(msg.id) { visible = true }

    AnimatedVisibility(
        visible = visible,
        enter = fadeIn(tween(220)) + slideInVertically(
            animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
            initialOffsetY = { it / 4 }
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 6.dp),
            horizontalAlignment = Alignment.End
        ) {
            if (msg.attachedBitmaps.isNotEmpty()) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.padding(bottom = 6.dp)
                ) {
                    msg.attachedBitmaps.forEach { bmp ->
                        val img = remember(bmp) { bmp.asImageBitmap() }
                        Image(
                            bitmap = img,
                            contentDescription = "Attached photo",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .size(92.dp)
                                .clip(RoundedCornerShape(16.dp))
                                .border(1.dp, palette.accent.copy(alpha = 0.35f), RoundedCornerShape(16.dp))
                        )
                    }
                }
            } else if (msg.attachmentCount > 0) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = palette.chipTint,
                    modifier = Modifier.padding(bottom = 4.dp)
                ) {
                    Text(
                        text = "📷 ${msg.attachmentCount} photo${if (msg.attachmentCount > 1) "s" else ""} attached",
                        style = MaterialTheme.typography.labelSmall,
                        color = palette.accent,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
            }

            if (!msg.attachedDocName.isNullOrBlank()) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = AccentStudyEmerald.copy(alpha = 0.14f),
                    border = BorderStroke(1.dp, AccentStudyEmerald.copy(alpha = 0.3f)),
                    modifier = Modifier.padding(bottom = 4.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Icon(Icons.Rounded.Description, null, tint = AccentStudyEmerald, modifier = Modifier.size(14.dp))
                        Text(
                            text = msg.attachedDocName,
                            style = MaterialTheme.typography.labelSmall,
                            color = AccentStudyEmerald,
                            maxLines = 1
                        )
                    }
                }
            }

            val bubbleShape = RoundedCornerShape(topStart = 22.dp, topEnd = 22.dp, bottomStart = 22.dp, bottomEnd = 6.dp)
            when (bubbleStyle) {
                BubbleStyle.GRADIENT -> Box(
                    modifier = Modifier
                        .fillMaxWidth(0.84f)
                        .clip(bubbleShape)
                        .background(palette.userBubbleBrush)
                        .padding(horizontal = 16.dp, vertical = 12.dp)
                ) {
                    Text(
                        text = msg.text,
                        style = MaterialTheme.typography.bodyLarge,
                        color = palette.userBubbleText
                    )
                }
                BubbleStyle.GLASS -> Box(
                    modifier = Modifier
                        .fillMaxWidth(0.84f)
                        .clip(bubbleShape)
                        .background(palette.chipTint)
                        .border(1.2.dp, palette.accent.copy(alpha = 0.45f), bubbleShape)
                        .padding(horizontal = 16.dp, vertical = 12.dp)
                ) {
                    Text(
                        text = msg.text,
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                }
                BubbleStyle.FLAT -> Box(
                    modifier = Modifier
                        .fillMaxWidth(0.84f)
                        .clip(bubbleShape)
                        .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                        .padding(horizontal = 16.dp, vertical = 12.dp)
                ) {
                    Text(
                        text = msg.text,
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                }
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.End
            ) {
                if (showTimestamp) {
                    Text(
                        text = formatMessageTime(msg.timestampMillis),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(end = 2.dp)
                    )
                }
                if (onEditMessage != null) {
                    IconButton(
                        onClick = { showEditDialog = true },
                        modifier = Modifier.testTag("user_edit_button_${msg.id}")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Edit,
                            contentDescription = "Edit message",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.78f),
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            }
        }
    }

    if (showEditDialog && onEditMessage != null) {
        var editedText by remember(msg.id) { mutableStateOf(msg.text) }
        AlertDialog(
            onDismissRequest = { showEditDialog = false },
            title = { Text("Edit message") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "Saving updates your message and regenerates SuperAI's reply below it.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    OutlinedTextField(
                        value = editedText,
                        onValueChange = { editedText = it },
                        minLines = 2,
                        maxLines = 6,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("edit_message_input")
                    )
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        val cleaned = editedText.trim()
                        if (cleaned.isNotEmpty()) {
                            onEditMessage(cleaned)
                        }
                        showEditDialog = false
                    },
                    modifier = Modifier.testTag("edit_message_save_button")
                ) {
                    Text("Save & update reply")
                }
            },
            dismissButton = {
                TextButton(onClick = { showEditDialog = false }) { Text("Cancel") }
            }
        )
    }
}

@Composable
fun AssistantMessageBlock(
    msg: ChatMessageUi,
    isSpeaking: Boolean,
    isLastAssistant: Boolean,
    bubbleStyle: BubbleStyle = BubbleStyle.GRADIENT,
    showTimestamp: Boolean = false,
    hapticsEnabled: Boolean = true,
    onReadAloud: () -> Unit,
    onRegenerate: () -> Unit,
    onFeedback: (String) -> Unit,
    onBookmark: (() -> Unit)? = null,
    onOpenMemories: () -> Unit,
    onOpenPhotoEditor: (PhotoFixSession) -> Unit,
    onSaveMessage: (String) -> Unit,
    onCreateQuoteCard: (() -> Unit)? = null,
    followUpSuggestions: List<String> = emptyList(),
    onSelectFollowUp: (String) -> Unit = {}
) {
    val palette = LocalSuperAiPalette.current
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    var copied by remember(msg.id) { mutableStateOf(false) }

    LaunchedEffect(copied) {
        if (copied) {
            delay(2200L)
            copied = false
        }
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 8.dp),
        horizontalAlignment = Alignment.Start
    ) {
        // Companion Header with glowing avatar & live status
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.padding(bottom = 6.dp)
        ) {
            CompanionAvatarBadge(isStreaming = msg.streaming)
            Text(
                text = "SuperAI",
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onBackground
            )
            val statusBadge = when {
                msg.streaming && msg.text.isBlank() -> msg.statusLabel ?: "Thinking..."
                msg.streaming -> "Live"
                isSpeaking -> "Speaking"
                !msg.modelLabel.isNullOrBlank() -> msg.modelLabel
                else -> null
            }
            if (!statusBadge.isNullOrBlank()) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = palette.chipTint
                ) {
                    Text(
                        text = statusBadge,
                        style = MaterialTheme.typography.labelSmall,
                        color = palette.accent,
                        fontWeight = FontWeight.Medium,
                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                    )
                }
            }
        }

        if (!msg.memoryHint.isNullOrBlank()) {
            Surface(
                onClick = onOpenMemories,
                shape = RoundedCornerShape(14.dp),
                color = AccentStudyEmerald.copy(alpha = 0.14f),
                border = BorderStroke(1.dp, AccentStudyEmerald.copy(alpha = 0.35f)),
                modifier = Modifier.padding(bottom = 8.dp)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        Icons.Rounded.Psychology,
                        contentDescription = null,
                        tint = AccentStudyEmerald,
                        modifier = Modifier.size(15.dp)
                    )
                    Text(
                        text = "Memory updated • ${msg.memoryHint}",
                        style = MaterialTheme.typography.labelSmall,
                        color = AccentStudyEmerald,
                        maxLines = 1
                    )
                }
            }
        }

        // Assistant reply container styled per user's BubbleStyle preference
        val assistantShape = RoundedCornerShape(topStart = 8.dp, topEnd = 20.dp, bottomStart = 20.dp, bottomEnd = 20.dp)
        val assistantMod = when (bubbleStyle) {
            BubbleStyle.GRADIENT -> Modifier
                .fillMaxWidth()
                .clip(assistantShape)
                .background(MaterialTheme.colorScheme.surfaceContainerLow.copy(alpha = 0.78f))
                .border(
                    width = 1.dp,
                    color = if (msg.streaming) palette.accent.copy(alpha = 0.45f)
                    else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f),
                    shape = assistantShape
                )
                .padding(horizontal = 14.dp, vertical = 12.dp)
            BubbleStyle.GLASS -> Modifier
                .fillMaxWidth()
                .clip(assistantShape)
                .background(MaterialTheme.colorScheme.surfaceContainer.copy(alpha = 0.48f))
                .border(
                    width = 1.dp,
                    color = if (msg.streaming) palette.accent.copy(alpha = 0.6f)
                    else palette.accent.copy(alpha = 0.22f),
                    shape = assistantShape
                )
                .padding(horizontal = 14.dp, vertical = 12.dp)
            BubbleStyle.FLAT -> Modifier
                .fillMaxWidth()
                .padding(horizontal = 2.dp, vertical = 4.dp)
        }
        Column(modifier = assistantMod) {
            if (msg.streaming && msg.text.isBlank()) {
                LiveThinkingIndicator(label = msg.statusLabel?.removeSuffix("...") ?: "Thinking")
            } else if (msg.text.isNotBlank()) {
                MarkdownText(markdown = msg.text)
                if (msg.streaming) {
                    Spacer(Modifier.height(8.dp))
                    StreamingCursorBar()
                }
            } else if (msg.error == null && msg.photoFixSession == null) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "No reply came through — tap Retry to try again.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.weight(1f)
                    )
                    TextButton(onClick = onRegenerate) {
                        Text("Retry")
                    }
                }
            }
        }

        // Inline free Before / After photo repair card
        msg.photoFixSession?.let { session ->
            Spacer(Modifier.height(10.dp))
            BeforeAfterPhotoCard(
                session = session,
                onOpenEditor = { onOpenPhotoEditor(session) },
                onSaveSuccess = onSaveMessage,
                onSaveError = onSaveMessage
            )
        }

        // Inline Error + Retry
        if (msg.error != null) {
            Spacer(Modifier.height(8.dp))
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.error.copy(alpha = 0.12f),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = msg.error,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error,
                        modifier = Modifier.weight(1f)
                    )
                    TextButton(onClick = onRegenerate) {
                        Text("Retry")
                    }
                }
            }
        }

        // Per-message action bar (hidden while actively streaming)
        if (!msg.streaming && msg.error == null && msg.text.isNotBlank()) {
            Spacer(Modifier.height(2.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(
                    onClick = {
                        if (hapticsEnabled) haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        ChatExportFormatter.copyToClipboard(context, msg.text)
                        copied = true
                        onSaveMessage("Copied to clipboard")
                    },
                    modifier = Modifier.testTag("copy_reply_button_${msg.id}")
                ) {
                    Icon(
                        imageVector = if (copied) Icons.Rounded.Check else Icons.Rounded.ContentCopy,
                        contentDescription = if (copied) "Copied" else "Copy reply",
                        tint = if (copied) palette.accent else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(18.dp)
                    )
                }

                if (onBookmark != null) {
                    IconButton(
                        onClick = {
                            if (hapticsEnabled) haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onBookmark()
                        },
                        modifier = Modifier.testTag("bookmark_reply_button_${msg.id}")
                    ) {
                        Icon(
                            imageVector = if (msg.isBookmarked) Icons.Rounded.Star else Icons.Rounded.StarBorder,
                            contentDescription = if (msg.isBookmarked) "Remove favorite" else "Save to favorites",
                            tint = if (msg.isBookmarked) AccentFiqhGold else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(19.dp)
                        )
                    }
                }

                IconButton(onClick = onReadAloud) {
                    Icon(
                        imageVector = if (isSpeaking) Icons.AutoMirrored.Rounded.VolumeOff else Icons.AutoMirrored.Rounded.VolumeUp,
                        contentDescription = if (isSpeaking) "Stop speaking" else "Read aloud",
                        tint = if (isSpeaking) palette.accent else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(19.dp)
                    )
                }

                IconButton(onClick = { onFeedback("like") }) {
                    Icon(
                        Icons.Rounded.ThumbUp,
                        contentDescription = "Good reply",
                        tint = if (msg.feedback == "like") AccentStudyEmerald else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(17.dp)
                    )
                }

                IconButton(onClick = { onFeedback("dislike") }) {
                    Icon(
                        Icons.Rounded.ThumbDown,
                        contentDescription = "Needs improvement",
                        tint = if (msg.feedback == "dislike") MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(17.dp)
                    )
                }

                IconButton(onClick = { ShareUtils.shareText(context, msg.text) }) {
                    Icon(
                        Icons.Rounded.Share,
                        contentDescription = "Share reply",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(17.dp)
                    )
                }

                if (onCreateQuoteCard != null) {
                    IconButton(
                        onClick = onCreateQuoteCard,
                        modifier = Modifier.testTag("quote_card_button_${msg.id}")
                    ) {
                        Icon(
                            Icons.Rounded.Style,
                            contentDescription = "Share as photo card",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }

                if (isLastAssistant) {
                    IconButton(onClick = onRegenerate) {
                        Icon(
                            Icons.Rounded.Refresh,
                            contentDescription = "Regenerate reply",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }

                if (showTimestamp) {
                    Spacer(Modifier.weight(1f))
                    Text(
                        text = formatMessageTime(msg.timestampMillis),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(end = 6.dp)
                    )
                }
            }

            // Suggested follow-up chips under the latest finished reply
            if (isLastAssistant && followUpSuggestions.isNotEmpty()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 6.dp)
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    followUpSuggestions.forEachIndexed { idx, suggestion ->
                        Surface(
                            shape = RoundedCornerShape(99.dp),
                            color = palette.chipTint,
                            border = BorderStroke(1.dp, palette.accent.copy(alpha = 0.35f)),
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .clip(RoundedCornerShape(99.dp))
                                .clickable { onSelectFollowUp(suggestion) }
                                .testTag("followup_chip_$idx")
                        ) {
                            Text(
                                text = suggestion,
                                style = MaterialTheme.typography.labelMedium,
                                color = palette.accent,
                                fontWeight = FontWeight.Medium,
                                maxLines = 1,
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun ChatComposerBar(
    text: String,
    attachments: List<Bitmap>,
    pendingDocument: DocumentAttachment? = null,
    isGenerating: Boolean,
    isListeningDictation: Boolean,
    forcePhotoFixNext: Boolean,
    hapticsEnabled: Boolean = true,
    applyNavBarPadding: Boolean = true,
    onTextChange: (String) -> Unit,
    onRemoveAttachment: (Int) -> Unit,
    onRemoveDocument: () -> Unit = {},
    onQuickDocAction: (String) -> Unit = {},
    onClearPhotoFixFlag: () -> Unit,
    onOpenAttachSheet: () -> Unit,
    onOpenEmojiSheet: () -> Unit,
    onToggleDictation: () -> Unit,
    onStartVoiceChat: () -> Unit,
    onSend: () -> Unit,
    onStop: () -> Unit
) {
    val palette = LocalSuperAiPalette.current
    val haptic = LocalHapticFeedback.current
    val hasInput = text.isNotBlank() || attachments.isNotEmpty() || pendingDocument != null
    val isLive = hasInput || isListeningDictation || isGenerating

    val glowTransition = rememberInfiniteTransition(label = "composer_glow")
    val glowAlpha by glowTransition.animateFloat(
        initialValue = 0.45f,
        targetValue = 0.95f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = if (isGenerating) 950 else 1800, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "border_glow"
    )

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(Color.Transparent)
            .imePadding()
            .then(if (applyNavBarPadding) Modifier.navigationBarsPadding() else Modifier)
            .padding(horizontal = 12.dp, vertical = 8.dp)
    ) {
        // Pending attachment thumbnails, PDF/Notes chip + Photo Fix pill
        if (attachments.isNotEmpty() || pendingDocument != null || forcePhotoFixNext) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(bottom = 8.dp, start = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                pendingDocument?.let { doc ->
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = AccentStudyEmerald.copy(alpha = 0.16f),
                        border = BorderStroke(1.dp, AccentStudyEmerald.copy(alpha = 0.4f))
                    ) {
                        Row(
                            modifier = Modifier.padding(start = 10.dp, end = 4.dp, top = 4.dp, bottom = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(Icons.Rounded.Description, null, tint = AccentStudyEmerald, modifier = Modifier.size(16.dp))
                            Text(
                                text = "${doc.displayName} (${doc.shortSizeLabel})",
                                style = MaterialTheme.typography.labelSmall,
                                color = AccentStudyEmerald,
                                maxLines = 1
                            )
                            IconButton(
                                onClick = onRemoveDocument,
                                modifier = Modifier.minimumInteractiveComponentSize().size(28.dp)
                            ) {
                                Icon(Icons.Rounded.Close, contentDescription = "Remove document", tint = AccentStudyEmerald, modifier = Modifier.size(14.dp))
                            }
                        }
                    }
                    Surface(
                        onClick = { onQuickDocAction("Summarize ${doc.displayName} in clear bullet points!") },
                        shape = RoundedCornerShape(14.dp),
                        color = palette.chipTint
                    ) {
                        Text(
                            text = "Summarize",
                            style = MaterialTheme.typography.labelSmall,
                            color = palette.accent,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)
                        )
                    }
                    Surface(
                        onClick = { onQuickDocAction("Make 5 exam-style practice questions from ${doc.displayName}!") },
                        shape = RoundedCornerShape(14.dp),
                        color = palette.chipTint
                    ) {
                        Text(
                            text = "Quiz me",
                            style = MaterialTheme.typography.labelSmall,
                            color = palette.accent,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)
                        )
                    }
                }
                attachments.forEachIndexed { idx, bmp ->
                    val img = remember(bmp) { bmp.asImageBitmap() }
                    Box(modifier = Modifier.size(66.dp)) {
                        Image(
                            bitmap = img,
                            contentDescription = "Pending attachment",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .matchParentSize()
                                .clip(RoundedCornerShape(14.dp))
                        )
                        Surface(
                            onClick = { onRemoveAttachment(idx) },
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.85f),
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .minimumInteractiveComponentSize()
                                .padding(2.dp)
                                .size(24.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    Icons.Rounded.Close,
                                    contentDescription = "Remove photo",
                                    tint = MaterialTheme.colorScheme.background,
                                    modifier = Modifier.size(14.dp)
                                )
                            }
                        }
                    }
                }
                if (forcePhotoFixNext) {
                    Surface(
                        onClick = onClearPhotoFixFlag,
                        shape = RoundedCornerShape(14.dp),
                        color = AccentStudyEmerald.copy(alpha = 0.16f)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(Icons.Rounded.AutoFixHigh, null, tint = AccentStudyEmerald, modifier = Modifier.size(16.dp))
                            Text("Photo Fix Mode", style = MaterialTheme.typography.labelSmall, color = AccentStudyEmerald)
                            Icon(Icons.Rounded.Close, null, tint = AccentStudyEmerald, modifier = Modifier.size(14.dp))
                        }
                    }
                }
            }
        }

        // Luminous Floating Pill Composer
        Surface(
            shape = RoundedCornerShape(28.dp),
            color = MaterialTheme.colorScheme.surfaceContainer.copy(alpha = 0.90f),
            border = if (isLive) {
                BorderStroke(
                    width = 1.6.dp,
                    brush = Brush.linearGradient(
                        colors = listOf(
                            palette.accent.copy(alpha = glowAlpha),
                            palette.accentSecondary.copy(alpha = glowAlpha),
                            palette.accentTertiary.copy(alpha = glowAlpha)
                        )
                    )
                )
            } else {
                BorderStroke(1.dp, palette.accent.copy(alpha = 0.22f))
            },
            shadowElevation = if (isLive) 6.dp else 2.dp,
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 4.dp, vertical = 4.dp),
                verticalAlignment = Alignment.Bottom
            ) {
                IconButton(
                    onClick = onOpenAttachSheet,
                    modifier = Modifier.testTag("attach_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Add,
                        contentDescription = "Attach photo or tools",
                        tint = palette.accent
                    )
                }

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .padding(vertical = 12.dp, horizontal = 4.dp),
                    contentAlignment = Alignment.CenterStart
                ) {
                    if (text.isEmpty()) {
                        Text(
                            text = if (isListeningDictation) "Listening..." else "Message SuperAI",
                            style = MaterialTheme.typography.bodyLarge,
                            color = if (isListeningDictation) palette.accent
                            else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    BasicTextField(
                        value = text,
                        onValueChange = onTextChange,
                        textStyle = TextStyle(
                            color = MaterialTheme.colorScheme.onBackground,
                            fontSize = 16.sp,
                            lineHeight = 22.sp
                        ),
                        cursorBrush = SolidColor(palette.accent),
                        maxLines = 5,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("composer_input")
                    )
                }

                if (!hasInput && !isGenerating) {
                    IconButton(
                        onClick = onOpenEmojiSheet,
                        modifier = Modifier.testTag("emoji_button")
                    ) {
                        Icon(
                            Icons.Rounded.Mood,
                            contentDescription = "Insert emoji",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                IconButton(
                    onClick = onToggleDictation,
                    modifier = Modifier.testTag("dictation_mic_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Mic,
                        contentDescription = "Voice dictation",
                        tint = if (isListeningDictation) AccentStudyEmerald else MaterialTheme.colorScheme.onBackground
                    )
                }

                // Morphing Vibrant Gradient Action Orb: Voice Chat <-> Send <-> Stop
                AnimatedContent(
                    targetState = when {
                        isGenerating -> "stop"
                        hasInput -> "send"
                        else -> "voice"
                    },
                    label = "composer_action"
                ) { state ->
                    Box(
                        modifier = Modifier
                            .padding(end = 2.dp, bottom = 2.dp)
                            .size(48.dp)
                            .clip(CircleShape)
                            .background(palette.accentBrush)
                            .clickable {
                                if (hapticsEnabled) haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                when (state) {
                                    "stop" -> onStop()
                                    "send" -> onSend()
                                    else -> onStartVoiceChat()
                                }
                            }
                            .testTag("composer_primary_action"),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = when (state) {
                                "stop" -> Icons.Rounded.Stop
                                "send" -> Icons.Rounded.ArrowUpward
                                else -> Icons.Rounded.GraphicEq
                            },
                            contentDescription = when (state) {
                                "stop" -> "Stop generating"
                                "send" -> "Send message"
                                else -> "Open voice chat"
                            },
                            tint = Color.White,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AttachOptionsSheet(
    onDismiss: () -> Unit,
    onPickCamera: () -> Unit,
    onPickGallery: () -> Unit,
    onFixPhotoPick: () -> Unit,
    onStudyPhotoPick: () -> Unit,
    onPickDocument: () -> Unit = {}
) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 8.dp)
                .navigationBarsPadding(),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = "Add to chat",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                AttachTile(Icons.Rounded.CameraAlt, "Camera", Modifier.weight(1f)) {
                    onDismiss()
                    onPickCamera()
                }
                AttachTile(Icons.Rounded.PhotoLibrary, "Photos", Modifier.weight(1f)) {
                    onDismiss()
                    onPickGallery()
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                AttachTile(Icons.Rounded.AutoFixHigh, "Fix a photo", Modifier.weight(1f)) {
                    onDismiss()
                    onFixPhotoPick()
                }
                AttachTile(Icons.AutoMirrored.Rounded.MenuBook, "Solve exam", Modifier.weight(1f)) {
                    onDismiss()
                    onStudyPhotoPick()
                }
            }
            Surface(
                onClick = {
                    onDismiss()
                    onPickDocument()
                },
                shape = RoundedCornerShape(18.dp),
                color = AccentStudyEmerald.copy(alpha = 0.14f),
                border = BorderStroke(1.dp, AccentStudyEmerald.copy(alpha = 0.35f)),
                modifier = Modifier.fillMaxWidth().height(56.dp).testTag("attach_pdf_button")
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center,
                    modifier = Modifier.padding(horizontal = 16.dp)
                ) {
                    Icon(Icons.Rounded.Description, contentDescription = null, tint = AccentStudyEmerald, modifier = Modifier.size(22.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("PDF or Study Notes", style = MaterialTheme.typography.labelLarge, color = AccentStudyEmerald, fontWeight = FontWeight.SemiBold)
                }
            }
            Spacer(Modifier.height(10.dp))
        }
    }
}

@Composable
private fun AttachTile(
    icon: ImageVector,
    label: String,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        modifier = modifier.height(84.dp)
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.onBackground, modifier = Modifier.size(26.dp))
            Spacer(Modifier.height(6.dp))
            Text(label, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onBackground)
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EmojiPickerSheet(
    onSelectEmoji: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val emojis = remember {
        listOf(
            "😊", "😂", "🤣", "❤️", "🥰", "😍", "😘", "😎",
            "🤔", "🥺", "😢", "😭", "🙏", "🔥", "✨", "💯",
            "👏", "🙌", "💪", "👍", "🎉", "🌟", "📚", "🧠",
            "🕌", "🌙", "☕", "⚽", "🎮", "📸", "🎨", "💡",
            "🤝", "🫶", "😅", "😴", "🤯", "🤩", "🤗", "🇱🇧"
        )
    }
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .navigationBarsPadding()
        ) {
            Text(
                text = "Quick Emojis",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.padding(horizontal = 6.dp, vertical = 6.dp)
            )
            LazyVerticalGrid(
                columns = GridCells.Fixed(8),
                contentPadding = PaddingValues(vertical = 8.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(220.dp)
            ) {
                items(emojis) { emoji ->
                    Box(
                        modifier = Modifier
                            .size(48.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .clickable {
                                onSelectEmoji(emoji)
                                onDismiss()
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Text(text = emoji, fontSize = 24.sp)
                    }
                }
            }
            Spacer(Modifier.height(8.dp))
        }
    }
}
