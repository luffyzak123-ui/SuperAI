package com.example.features.chat

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Smartphone
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.AppThemePalette
import com.example.data.ThemeMode
import com.example.ui.theme.LocalSuperAiPalette
import com.example.ui.theme.buildSuperAiPalette
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * Soft drifting aurora backdrop behind the chat and auth screens.
 * Gently speeds up and intensifies while SuperAI is actively responding.
 */
@Composable
fun AnimatedChatBackdrop(
    isActive: Boolean = false,
    modifier: Modifier = Modifier
) {
    val palette = LocalSuperAiPalette.current
    val transition = rememberInfiniteTransition(label = "chat_aurora")
    val drift by transition.animateFloat(
        initialValue = 0f,
        targetValue = (2 * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = if (isActive) 6500 else 16000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "aurora_drift"
    )
    val pulse by transition.animateFloat(
        initialValue = if (isActive) 0.88f else 0.72f,
        targetValue = if (isActive) 1.18f else 0.96f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = if (isActive) 1800 else 4800, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "aurora_pulse"
    )

    val baseBg = MaterialTheme.colorScheme.background
    Box(modifier = modifier.fillMaxSize().background(baseBg)) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            val maxDim = maxOf(w, h)

            // Top-left drifting glow orb
            val c1 = Offset(
                x = w * (0.20f + 0.14f * cos(drift)),
                y = h * (0.14f + 0.08f * sin(drift))
            )
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(palette.auraTop.copy(alpha = (palette.auraTop.alpha * pulse).coerceAtMost(0.45f)), Color.Transparent),
                    center = c1,
                    radius = maxDim * 0.56f
                ),
                center = c1,
                radius = maxDim * 0.56f
            )

            // Right-center drifting glow orb
            val c2 = Offset(
                x = w * (0.82f + 0.12f * sin(drift * 0.85f)),
                y = h * (0.42f + 0.11f * cos(drift * 0.9f))
            )
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(palette.auraMiddle.copy(alpha = (palette.auraMiddle.alpha * pulse).coerceAtMost(0.40f)), Color.Transparent),
                    center = c2,
                    radius = maxDim * 0.52f
                ),
                center = c2,
                radius = maxDim * 0.52f
            )

            // Bottom floating glow orb
            val c3 = Offset(
                x = w * (0.35f + 0.16f * sin(drift + 1.4f)),
                y = h * (0.88f + 0.07f * cos(drift + 1.2f))
            )
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(palette.auraBottom.copy(alpha = (palette.auraBottom.alpha * pulse).coerceAtMost(0.42f)), Color.Transparent),
                    center = c3,
                    radius = maxDim * 0.58f
                ),
                center = c3,
                radius = maxDim * 0.58f
            )
        }
    }
}

/**
 * Breathing luminous companion orb shown on the empty chat welcome screen.
 */
@Composable
fun BreathingCompanionOrb(
    emoji: String,
    isActive: Boolean = false,
    orbSize: Dp = 92.dp
) {
    val palette = LocalSuperAiPalette.current
    val transition = rememberInfiniteTransition(label = "companion_orb")
    val rotation by transition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = if (isActive) 3200 else 8000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "orb_rotate"
    )
    val scale by transition.animateFloat(
        initialValue = 0.94f,
        targetValue = 1.06f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2400, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "orb_scale"
    )
    val haloAlpha by transition.animateFloat(
        initialValue = 0.28f,
        targetValue = 0.55f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2400, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "halo_alpha"
    )

    Box(
        modifier = Modifier.size(orbSize + 28.dp),
        contentAlignment = Alignment.Center
    ) {
        // Soft outer halo
        Box(
            modifier = Modifier
                .size(orbSize + 22.dp)
                .scale(scale)
                .alpha(haloAlpha)
                .clip(CircleShape)
                .background(
                    Brush.radialGradient(
                        colors = listOf(palette.accent, palette.accentSecondary.copy(alpha = 0.35f), Color.Transparent)
                    )
                )
        )
        // Rotating luminous ring
        Box(
            modifier = Modifier
                .size(orbSize)
                .rotate(rotation)
                .clip(CircleShape)
                .background(
                    Brush.sweepGradient(
                        colors = listOf(
                            palette.accent,
                            palette.accentSecondary,
                            palette.accentTertiary,
                            palette.accent
                        )
                    )
                )
        )
        // Frosted inner core with expressive emoji
        Box(
            modifier = Modifier
                .size(orbSize - 10.dp)
                .clip(CircleShape)
                .background(
                    Brush.linearGradient(
                        colors = listOf(
                            MaterialTheme.colorScheme.surfaceContainerLowest.copy(alpha = 0.96f),
                            MaterialTheme.colorScheme.surfaceContainer.copy(alpha = 0.88f)
                        )
                    )
                ),
            contentAlignment = Alignment.Center
        ) {
            Text(text = emoji, fontSize = 36.sp)
        }
    }
}

/**
 * Compact glowing avatar badge paired with each SuperAI reply.
 */
@Composable
fun CompanionAvatarBadge(isStreaming: Boolean) {
    val palette = LocalSuperAiPalette.current
    val transition = rememberInfiniteTransition(label = "avatar_pulse")
    val scale by transition.animateFloat(
        initialValue = 1f,
        targetValue = if (isStreaming) 1.14f else 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(750, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "avatar_scale"
    )
    Box(
        modifier = Modifier
            .size(28.dp)
            .scale(if (isStreaming) scale else 1f)
            .clip(CircleShape)
            .background(palette.accentBrush),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = Icons.Rounded.AutoAwesome,
            contentDescription = null,
            tint = Color.White,
            modifier = Modifier.size(16.dp)
        )
    }
}

/**
 * Lively bouncing wave indicator shown while SuperAI is thinking or writing.
 */
@Composable
fun LiveThinkingIndicator(label: String = "Thinking") {
    val palette = LocalSuperAiPalette.current
    val transition = rememberInfiniteTransition(label = "thinking_wave")
    val dot1 by transition.animateFloat(
        initialValue = 0.35f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(520, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "d1"
    )
    val dot2 by transition.animateFloat(
        initialValue = 0.35f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(520, delayMillis = 160, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "d2"
    )
    val dot3 by transition.animateFloat(
        initialValue = 0.35f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(520, delayMillis = 320, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "d3"
    )

    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier.padding(vertical = 4.dp)
    ) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(5.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            WaveBar(heightScale = dot1, color = palette.accent)
            WaveBar(heightScale = dot2, color = palette.accentSecondary)
            WaveBar(heightScale = dot3, color = palette.accentTertiary)
        }
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = palette.accent,
            fontWeight = FontWeight.Medium
        )
    }
}

@Composable
private fun WaveBar(heightScale: Float, color: Color) {
    Box(
        modifier = Modifier
            .width(5.dp)
            .height((8f + 12f * heightScale).dp)
            .alpha(0.55f + 0.45f * heightScale)
            .clip(RoundedCornerShape(4.dp))
            .background(color)
    )
}

/**
 * Slim blinking gradient cursor pill displayed below actively streaming text.
 */
@Composable
fun StreamingCursorBar() {
    val palette = LocalSuperAiPalette.current
    val transition = rememberInfiniteTransition(label = "stream_cursor")
    val alpha by transition.animateFloat(
        initialValue = 0.25f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(420, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "cursor_alpha"
    )
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Box(
            modifier = Modifier
                .width(10.dp)
                .height(10.dp)
                .alpha(alpha)
                .clip(CircleShape)
                .background(palette.accentBrush)
        )
        Text(
            text = "Writing...",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.alpha(0.65f + 0.35f * alpha)
        )
    }
}

/**
 * Quick-access Theme & Brightness sheet opened directly from the chat top bar.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ThemePickerSheet(
    currentPalette: AppThemePalette,
    currentMode: ThemeMode,
    isDarkNow: Boolean,
    onSelectPalette: (AppThemePalette) -> Unit,
    onSelectMode: (ThemeMode) -> Unit,
    onDismiss: () -> Unit
) {
    val active = LocalSuperAiPalette.current
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 6.dp)
                .navigationBarsPadding(),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(CircleShape)
                        .background(active.accentBrush),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Palette,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(19.dp)
                    )
                }
                Column {
                    Text(
                        text = "Pick your vibe",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "Changes colors, chat bubbles & live glow instantly",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            // Brightness pills
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                BrightnessPill(
                    label = "Auto",
                    icon = Icons.Rounded.Smartphone,
                    selected = currentMode == ThemeMode.SYSTEM,
                    onClick = { onSelectMode(ThemeMode.SYSTEM) },
                    modifier = Modifier.weight(1f)
                )
                BrightnessPill(
                    label = "Light",
                    icon = Icons.Rounded.LightMode,
                    selected = currentMode == ThemeMode.LIGHT,
                    onClick = { onSelectMode(ThemeMode.LIGHT) },
                    modifier = Modifier.weight(1f)
                )
                BrightnessPill(
                    label = "Dark",
                    icon = Icons.Rounded.DarkMode,
                    selected = currentMode == ThemeMode.DARK,
                    onClick = { onSelectMode(ThemeMode.DARK) },
                    modifier = Modifier.weight(1f)
                )
            }

            // 2x3 Grid of glowing theme palettes
            val rows = AppThemePalette.entries.chunked(2)
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                rows.forEach { rowItems ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        rowItems.forEach { palette ->
                            ThemePaletteCard(
                                palette = palette,
                                selected = palette == currentPalette,
                                isDark = isDarkNow,
                                onClick = { onSelectPalette(palette) },
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }

            Spacer(Modifier.height(8.dp))
        }
    }
}

@Composable
private fun BrightnessPill(
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val active = LocalSuperAiPalette.current
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(16.dp),
        color = if (selected) active.chipTint else MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(
            width = if (selected) 1.5.dp else 1.dp,
            color = if (selected) active.accent else MaterialTheme.colorScheme.outlineVariant
        ),
        modifier = modifier.height(48.dp)
    ) {
        Row(
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (selected) active.accent else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(18.dp)
            )
            Spacer(Modifier.width(6.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                color = if (selected) MaterialTheme.colorScheme.onBackground else MaterialTheme.colorScheme.onSurfaceVariant,
                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium
            )
        }
    }
}

@Composable
fun ThemePaletteCard(
    palette: AppThemePalette,
    selected: Boolean,
    isDark: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val preview = buildSuperAiPalette(palette, isDark)
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(20.dp),
        color = if (selected) preview.chipTint else MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(
            width = if (selected) 2.dp else 1.dp,
            color = if (selected) preview.accent else MaterialTheme.colorScheme.outlineVariant
        ),
        modifier = modifier
            .height(74.dp)
            .testTag("theme_palette_${palette.key}")
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(Brush.linearGradient(preview.swatchColors))
                    .border(
                        width = 1.5.dp,
                        color = Color.White.copy(alpha = 0.45f),
                        shape = CircleShape
                    ),
                contentAlignment = Alignment.Center
            ) {
                if (selected) {
                    Icon(
                        imageVector = Icons.Rounded.Check,
                        contentDescription = "Selected theme",
                        tint = Color.White,
                        modifier = Modifier.size(20.dp)
                    )
                } else {
                    Text(text = palette.emoji, fontSize = 17.sp)
                }
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = palette.label,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onBackground,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = palette.subtitle,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

/**
 * Compact horizontal row of circular gradient swatches for Settings → Appearance.
 */
@Composable
fun ThemeSwatchRow(
    selectedPalette: AppThemePalette,
    isDark: Boolean,
    onSelectPalette: (AppThemePalette) -> Unit
) {
    androidx.compose.foundation.lazy.LazyRow(
        modifier = Modifier.fillMaxWidth(),
        contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 14.dp, vertical = 12.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        items(AppThemePalette.entries.size) { index ->
            val palette = AppThemePalette.entries[index]
            val preview = buildSuperAiPalette(palette, isDark)
            val isSelected = palette == selectedPalette
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier
                    .clip(RoundedCornerShape(14.dp))
                    .clickable { onSelectPalette(palette) }
                    .padding(vertical = 4.dp, horizontal = 4.dp)
                    .testTag("settings_palette_${palette.key}")
            ) {
                Box(
                    modifier = Modifier
                        .size(46.dp)
                        .clip(CircleShape)
                        .then(
                            if (isSelected) Modifier.border(2.5.dp, preview.accent, CircleShape)
                            else Modifier
                        )
                        .padding(if (isSelected) 3.dp else 0.dp)
                        .clip(CircleShape)
                        .background(Brush.linearGradient(preview.swatchColors)),
                    contentAlignment = Alignment.Center
                ) {
                    if (isSelected) {
                        Icon(
                            imageVector = Icons.Rounded.Check,
                            contentDescription = "${palette.label} selected",
                            tint = Color.White,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
                Spacer(Modifier.height(4.dp))
                Text(
                    text = palette.label,
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                    color = if (isSelected) preview.accent else MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}
