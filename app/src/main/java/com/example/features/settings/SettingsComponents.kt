package com.example.features.settings

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.BubbleStyle
import com.example.data.PersonalityStyle
import com.example.data.UserSettings
import com.example.ui.theme.LocalSuperAiPalette

@Composable
internal fun SettingsSectionHeader(title: String) {
    val palette = LocalSuperAiPalette.current
    Text(
        text = title,
        style = MaterialTheme.typography.labelLarge,
        color = palette.accent,
        fontWeight = FontWeight.Bold,
        modifier = Modifier.padding(start = 8.dp, bottom = 6.dp)
    )
}

@Composable
internal fun SettingsGroupCard(content: @Composable () -> Unit) {
    val palette = LocalSuperAiPalette.current
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surfaceContainer.copy(alpha = 0.92f),
        border = BorderStroke(1.dp, palette.accent.copy(alpha = 0.14f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column { content() }
    }
}

@Composable
internal fun TintedSettingsIcon(
    icon: ImageVector,
    tint: Color,
    destructive: Boolean = false
) {
    val resolvedTint = if (destructive) MaterialTheme.colorScheme.error else tint
    Box(
        modifier = Modifier
            .size(34.dp)
            .clip(RoundedCornerShape(10.dp))
            .background(resolvedTint.copy(alpha = 0.14f)),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = resolvedTint,
            modifier = Modifier.size(19.dp)
        )
    }
}

@Composable
internal fun SettingsRow(
    icon: ImageVector,
    title: String,
    subtitle: String? = null,
    showChevron: Boolean = false,
    destructive: Boolean = false,
    iconTint: Color? = null,
    testTag: String? = null,
    onClick: () -> Unit
) {
    val palette = LocalSuperAiPalette.current
    val textColor = if (destructive) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onBackground
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .then(if (testTag != null) Modifier.testTag(testTag) else Modifier)
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        TintedSettingsIcon(icon = icon, tint = iconTint ?: palette.accent, destructive = destructive)
        Spacer(Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.bodyLarge, color = textColor)
            if (!subtitle.isNullOrBlank()) {
                Text(
                    subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        if (showChevron) {
            Icon(
                Icons.Rounded.ChevronRight,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
internal fun SettingsToggleRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    iconTint: Color? = null,
    testTag: String? = null,
    enabled: Boolean = true
) {
    val palette = LocalSuperAiPalette.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(enabled = enabled) { onCheckedChange(!checked) }
            .padding(horizontal = 14.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        TintedSettingsIcon(
            icon = icon,
            tint = (iconTint ?: palette.accent).copy(alpha = if (enabled) 1f else 0.45f)
        )
        Spacer(Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                title,
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onBackground.copy(alpha = if (enabled) 1f else 0.5f)
            )
            Text(
                subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = if (enabled) 1f else 0.5f)
            )
        }
        Spacer(Modifier.width(8.dp))
        Switch(
            checked = checked,
            enabled = enabled,
            onCheckedChange = onCheckedChange,
            modifier = if (testTag != null) Modifier.testTag(testTag) else Modifier
        )
    }
}

/**
 * Live mini chat preview inside Settings → Appearance so users immediately see
 * their Theme Vibe, Bubble Style, Brightness, Text Size, and Timestamps in action.
 */
@Composable
internal fun MiniChatPreviewCard(settings: UserSettings) {
    val palette = LocalSuperAiPalette.current
    val previewBg = if (settings.ambientEffectsEnabled) {
        Brush.linearGradient(
            colors = listOf(
                palette.auraTop.copy(alpha = (palette.auraTop.alpha * 1.15f).coerceAtMost(0.32f)),
                MaterialTheme.colorScheme.surfaceContainerLow,
                palette.auraBottom.copy(alpha = (palette.auraBottom.alpha * 1.15f).coerceAtMost(0.30f))
            )
        )
    } else {
        Brush.linearGradient(
            colors = listOf(
                MaterialTheme.colorScheme.surfaceContainerLow,
                MaterialTheme.colorScheme.surfaceContainerLow
            )
        )
    }
    val userShape = RoundedCornerShape(topStart = 16.dp, topEnd = 16.dp, bottomStart = 16.dp, bottomEnd = 5.dp)
    val assistantShape = RoundedCornerShape(topStart = 6.dp, topEnd = 16.dp, bottomStart = 16.dp, bottomEnd = 16.dp)
    val greetingName = settings.nickname.ifBlank { "friend" }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 14.dp, vertical = 12.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(previewBg)
            .border(1.dp, palette.accent.copy(alpha = 0.22f), RoundedCornerShape(16.dp))
            .padding(12.dp)
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "LIVE PREVIEW",
                    style = MaterialTheme.typography.labelSmall,
                    color = palette.accent,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "${settings.themePalette.emoji} ${settings.themePalette.label} • ${settings.bubbleStyle.label}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            // Sample user bubble
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.End
            ) {
                when (settings.bubbleStyle) {
                    BubbleStyle.GRADIENT -> Box(
                        modifier = Modifier
                            .clip(userShape)
                            .background(palette.userBubbleBrush)
                            .padding(horizontal = 12.dp, vertical = 8.dp)
                    ) {
                        Text(
                            text = "Hey! Ready to study? ✨",
                            style = MaterialTheme.typography.bodyMedium,
                            color = palette.userBubbleText
                        )
                    }
                    BubbleStyle.GLASS -> Box(
                        modifier = Modifier
                            .clip(userShape)
                            .background(palette.chipTint)
                            .border(1.dp, palette.accent.copy(alpha = 0.45f), userShape)
                            .padding(horizontal = 12.dp, vertical = 8.dp)
                    ) {
                        Text(
                            text = "Hey! Ready to study? ✨",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                    }
                    BubbleStyle.FLAT -> Box(
                        modifier = Modifier
                            .clip(userShape)
                            .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                            .padding(horizontal = 12.dp, vertical = 8.dp)
                    ) {
                        Text(
                            text = "Hey! Ready to study? ✨",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                    }
                }
                if (settings.showTimestamps) {
                    Text(
                        text = "9:41 PM",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(top = 2.dp, end = 2.dp)
                    )
                }
            }

            // Sample assistant reply bubble
            val replyPreview = when (settings.personalityStyle) {
                PersonalityStyle.PLAYFUL -> "Let's crush it, $greetingName! Zero boring mode today 😂🔥"
                PersonalityStyle.CALM -> "Take a breath $greetingName, we'll go smoothly step by step 🌿"
                PersonalityStyle.COACH -> "Game time $greetingName! Let's knock out chapter 1 fast 💪"
                PersonalityStyle.THINKER -> "Always ready, $greetingName — let's dig into the big ideas 🧠"
                PersonalityStyle.BEST_FRIEND -> "Always got you, $greetingName! Let's ace this together 😊"
            }
            Row(
                verticalAlignment = Alignment.Top,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(22.dp)
                        .clip(CircleShape)
                        .background(palette.accentBrush),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.AutoAwesome,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(13.dp)
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    val replyMod = when (settings.bubbleStyle) {
                        BubbleStyle.GRADIENT -> Modifier
                            .clip(assistantShape)
                            .background(MaterialTheme.colorScheme.surface.copy(alpha = 0.85f))
                            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, assistantShape)
                            .padding(horizontal = 11.dp, vertical = 8.dp)
                        BubbleStyle.GLASS -> Modifier
                            .clip(assistantShape)
                            .background(MaterialTheme.colorScheme.surface.copy(alpha = 0.48f))
                            .border(1.dp, palette.accent.copy(alpha = 0.28f), assistantShape)
                            .padding(horizontal = 11.dp, vertical = 8.dp)
                        BubbleStyle.FLAT -> Modifier
                            .padding(horizontal = 2.dp, vertical = 2.dp)
                    }
                    Box(modifier = replyMod) {
                        Text(
                            text = replyPreview,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                    }
                    if (settings.showTimestamps) {
                        Text(
                            text = "9:41 PM",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(top = 2.dp, start = 2.dp)
                        )
                    }
                }
            }
        }
    }
}

/**
 * Scrollable pill selector for Friend Personality styles.
 */
@Composable
internal fun PersonalityChipRow(
    selected: PersonalityStyle,
    onSelect: (PersonalityStyle) -> Unit
) {
    val palette = LocalSuperAiPalette.current
    LazyRow(
        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        items(PersonalityStyle.entries, key = { it.id }) { style ->
            val isSelected = style == selected
            Surface(
                onClick = { onSelect(style) },
                shape = RoundedCornerShape(16.dp),
                color = if (isSelected) palette.chipTint else MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.65f),
                border = BorderStroke(
                    width = if (isSelected) 1.6.dp else 1.dp,
                    color = if (isSelected) palette.accent else MaterialTheme.colorScheme.outlineVariant
                ),
                modifier = Modifier.testTag("settings_personality_${style.id}")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(text = style.emoji, fontSize = 15.sp)
                    Column {
                        Text(
                            text = style.label,
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                            color = if (isSelected) palette.accent else MaterialTheme.colorScheme.onBackground,
                            maxLines = 1
                        )
                        Text(
                            text = style.subtitle,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
}

/**
 * Equal-width pill selector used for Bubble Style, Reply Length, Default Mode & Speed.
 */
@Composable
internal fun SegmentedOptionRow(
    labels: List<String>,
    selectedIndex: Int,
    tagPrefix: String,
    onSelect: (Int) -> Unit
) {
    val palette = LocalSuperAiPalette.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 14.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        labels.forEachIndexed { idx, label ->
            val selected = idx == selectedIndex
            Surface(
                onClick = { onSelect(idx) },
                shape = RoundedCornerShape(14.dp),
                color = if (selected) palette.chipTint else MaterialTheme.colorScheme.surfaceContainerLow,
                border = BorderStroke(
                    width = if (selected) 1.5.dp else 1.dp,
                    color = if (selected) palette.accent else MaterialTheme.colorScheme.outlineVariant
                ),
                modifier = Modifier
                    .weight(1f)
                    .height(48.dp)
                    .testTag("${tagPrefix}_$idx")
            ) {
                Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 4.dp)) {
                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                        color = if (selected) palette.accent else MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}
