package com.example.features.voice

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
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
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.MicOff
import androidx.compose.material.icons.rounded.Subtitles
import androidx.compose.material.icons.rounded.SubtitlesOff
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.data.VoiceStyle
import com.example.ui.theme.AccentStudyEmerald
import com.example.ui.theme.AccentVoiceIndigo
import com.example.ui.theme.AccentVoiceSky

@Composable
fun VoiceChatOverlay(
    phase: VoicePhase,
    partialTranscript: String,
    lastAssistantLine: String,
    statusNote: String?,
    selectedVoice: VoiceStyle,
    onSelectVoice: (VoiceStyle) -> Unit,
    onTapOrb: () -> Unit,
    onToggleMute: () -> Unit,
    onClose: () -> Unit
) {
    val haptic = LocalHapticFeedback.current
    var showCaptions by remember { mutableStateOf(true) }

    val transition = rememberInfiniteTransition(label = "voice_orb")
    val pulse by transition.animateFloat(
        initialValue = 0.92f,
        targetValue = 1.1f,
        animationSpec = infiniteRepeatable(
            animation = tween(
                durationMillis = when (phase) {
                    VoicePhase.SPEAKING -> 720
                    VoicePhase.THINKING -> 950
                    VoicePhase.LISTENING -> 1300
                    else -> 2200
                },
                easing = FastOutSlowInEasing
            ),
            repeatMode = RepeatMode.Reverse
        ),
        label = "orb_pulse"
    )

    val phaseScale by animateFloatAsState(
        targetValue = when (phase) {
            VoicePhase.SPEAKING -> 1.12f
            VoicePhase.LISTENING -> 1.04f
            VoicePhase.THINKING -> 0.94f
            VoicePhase.MUTED -> 0.85f
            else -> 0.98f
        },
        animationSpec = spring(dampingRatio = 0.6f, stiffness = 240f),
        label = "phase_scale"
    )

    val orbColors = when (phase) {
        VoicePhase.LISTENING -> listOf(AccentVoiceSky, Color(0xFF38BDF8), AccentVoiceIndigo)
        VoicePhase.THINKING -> listOf(AccentVoiceIndigo, Color(0xFFA855F7), AccentVoiceSky)
        VoicePhase.SPEAKING -> listOf(AccentStudyEmerald, AccentVoiceSky, Color(0xFF60A5FA))
        VoicePhase.MUTED -> listOf(Color(0xFF525252), Color(0xFF3F3F46), Color(0xFF27272A))
        VoicePhase.ERROR -> listOf(Color(0xFFEF4444), Color(0xFFF97316), Color(0xFFDC2626))
        VoicePhase.IDLE -> listOf(AccentVoiceSky.copy(alpha = 0.8f), AccentVoiceIndigo.copy(alpha = 0.8f))
    }

    val statusLabel = when (phase) {
        VoicePhase.LISTENING -> "Listening..."
        VoicePhase.THINKING -> "Thinking..."
        VoicePhase.SPEAKING -> "Speaking — tap to interrupt"
        VoicePhase.MUTED -> "Muted"
        VoicePhase.ERROR -> "Tap the orb to try again"
        VoicePhase.IDLE -> "Tap the orb to talk"
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    listOf(
                        MaterialTheme.colorScheme.background,
                        MaterialTheme.colorScheme.surfaceContainerLow,
                        MaterialTheme.colorScheme.background
                    )
                )
            )
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        // Top Header: Captions toggle & Voice selector
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .align(Alignment.TopCenter)
                .padding(top = 12.dp, start = 16.dp, end = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Voice Chat",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onBackground,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.padding(start = 8.dp)
                )
                IconButton(
                    onClick = { showCaptions = !showCaptions },
                    modifier = Modifier.testTag("voice_captions_toggle")
                ) {
                    Icon(
                        imageVector = if (showCaptions) Icons.Rounded.Subtitles else Icons.Rounded.SubtitlesOff,
                        contentDescription = if (showCaptions) "Hide captions" else "Show captions",
                        tint = MaterialTheme.colorScheme.onBackground
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            Row(
                modifier = Modifier
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                VoiceStyle.entries.forEach { voice ->
                    val selected = voice == selectedVoice
                    FilterChip(
                        selected = selected,
                        onClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onSelectVoice(voice)
                        },
                        label = { Text(voice.label) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = MaterialTheme.colorScheme.primary,
                            selectedLabelColor = MaterialTheme.colorScheme.onPrimary
                        ),
                        shape = RoundedCornerShape(20.dp)
                    )
                }
            }
        }

        // Center Reactive Breathing Orb
        Column(
            modifier = Modifier
                .align(Alignment.Center)
                .padding(horizontal = 28.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                modifier = Modifier
                    .size(230.dp)
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null
                    ) {
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        onTapOrb()
                    }
                    .testTag("voice_orb_button"),
                contentAlignment = Alignment.Center
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val baseRadius = (size.minDimension / 2f) * 0.62f * phaseScale
                    val glowRadius = baseRadius * 1.48f * pulse
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                orbColors.first().copy(alpha = 0.28f),
                                orbColors.last().copy(alpha = 0.06f),
                                Color.Transparent
                            ),
                            radius = glowRadius
                        ),
                        radius = glowRadius
                    )
                    drawCircle(
                        brush = Brush.sweepGradient(
                            colors = orbColors + orbColors.first()
                        ),
                        radius = baseRadius * (0.94f + (pulse - 0.92f) * 0.45f),
                        alpha = 0.92f
                    )
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                Color.White.copy(alpha = 0.45f),
                                Color.Transparent
                            ),
                            center = center.copy(
                                x = center.x - baseRadius * 0.22f,
                                y = center.y - baseRadius * 0.25f
                            ),
                            radius = baseRadius * 0.72f
                        ),
                        radius = baseRadius * 0.94f
                    )
                }
            }

            Spacer(modifier = Modifier.height(28.dp))

            Text(
                text = statusLabel,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onBackground,
                fontWeight = FontWeight.Medium
            )

            AnimatedVisibility(visible = showCaptions) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Spacer(modifier = Modifier.height(14.dp))
                    val caption = when {
                        partialTranscript.isNotBlank() -> "\"$partialTranscript\""
                        statusNote != null && phase != VoicePhase.LISTENING -> statusNote
                        lastAssistantLine.isNotBlank() && (phase == VoicePhase.SPEAKING || phase == VoicePhase.IDLE) -> lastAssistantLine
                        else -> ""
                    }
                    if (caption.isNotBlank()) {
                        Surface(
                            shape = RoundedCornerShape(18.dp),
                            color = MaterialTheme.colorScheme.surfaceContainer.copy(alpha = 0.9f),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = caption,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onBackground,
                                textAlign = TextAlign.Center,
                                maxLines = 5,
                                modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)
                            )
                        }
                    }
                }
            }
        }

        // Bottom Controls: Mute & End Voice Session
        Row(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .padding(horizontal = 44.dp, vertical = 32.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                onClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onToggleMute()
                },
                shape = CircleShape,
                color = if (phase == VoicePhase.MUTED) MaterialTheme.colorScheme.error
                else MaterialTheme.colorScheme.surfaceContainerHigh,
                modifier = Modifier
                    .size(64.dp)
                    .testTag("voice_mute_button")
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = if (phase == VoicePhase.MUTED) Icons.Rounded.MicOff else Icons.Rounded.Mic,
                        contentDescription = if (phase == VoicePhase.MUTED) "Unmute microphone" else "Mute microphone",
                        tint = if (phase == VoicePhase.MUTED) Color.White else MaterialTheme.colorScheme.onBackground,
                        modifier = Modifier.size(28.dp)
                    )
                }
            }

            Surface(
                onClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                    onClose()
                },
                shape = CircleShape,
                color = MaterialTheme.colorScheme.error,
                modifier = Modifier
                    .size(64.dp)
                    .testTag("voice_close_button")
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = "End voice chat",
                        tint = Color.White,
                        modifier = Modifier.size(28.dp)
                    )
                }
            }
        }
    }
}
