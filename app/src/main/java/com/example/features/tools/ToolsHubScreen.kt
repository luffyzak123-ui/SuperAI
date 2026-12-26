package com.example.features.tools

import android.content.ClipboardManager
import android.content.Context
import android.widget.Toast
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.ContentPaste
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.AiService
import com.example.data.QuoteCardRequest
import com.example.data.RewriteTone
import com.example.data.SocialPlatform
import com.example.data.ToolKind
import com.example.data.TranslateTarget
import com.example.ui.theme.LocalSuperAiPalette
import com.example.util.ChatExportFormatter
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch

@Composable
fun ToolsHubScreen(
    aiService: AiService,
    socialHandle: String,
    onOpenDrawer: () -> Unit,
    onSendToChat: (String) -> Unit,
    onShareAsCard: (QuoteCardRequest) -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalSuperAiPalette.current
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()

    var selectedTool by remember { mutableStateOf(ToolKind.TRANSLATE) }
    var inputText by remember { mutableStateOf("") }
    var translateTarget by remember { mutableStateOf(TranslateTarget.ARABIC_LB) }
    var rewriteTone by remember { mutableStateOf(RewriteTone.FRIENDLY) }
    var platform by remember { mutableStateOf(SocialPlatform.INSTAGRAM) }

    var outputText by remember { mutableStateOf("") }
    var isGenerating by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    fun runTool() {
        val clean = inputText.trim()
        if (clean.isEmpty()) {
            errorMessage = "Type or paste something above first!"
            return
        }
        if (isGenerating) return
        isGenerating = true
        errorMessage = null
        outputText = ""
        scope.launch {
            try {
                val result = aiService.runEverydayTool(
                    kind = selectedTool,
                    inputText = clean,
                    target = translateTarget,
                    tone = rewriteTone,
                    platform = platform,
                    socialHandle = socialHandle,
                    onChunk = { partial -> outputText = partial }
                )
                outputText = result
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                errorMessage = e.message?.take(120) ?: "Couldn't generate right now — tap Retry."
            } finally {
                isGenerating = false
            }
        }
    }

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 680.dp)
                .verticalScroll(rememberScrollState())
                .padding(bottom = 28.dp)
        ) {
            // Header
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = onOpenDrawer,
                    modifier = Modifier.testTag("tools_menu_button")
                ) {
                    Icon(Icons.Default.Menu, contentDescription = "Open menu")
                }

                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(CircleShape)
                        .background(palette.accentBrush),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.Tune,
                        contentDescription = null,
                        tint = palette.userBubbleText,
                        modifier = Modifier.size(18.dp)
                    )
                }

                Spacer(Modifier.width(10.dp))

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Everyday Tools",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "Translate · Rewrite · Captions & Bios",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            // 3-tab selector
            PrimaryTabRow(
                selectedTabIndex = ToolKind.entries.indexOf(selectedTool),
                containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.0f)
            ) {
                ToolKind.entries.forEach { kind ->
                    val selected = kind == selectedTool
                    Tab(
                        selected = selected,
                        onClick = {
                            selectedTool = kind
                            errorMessage = null
                        },
                        text = {
                            Text(
                                text = "${kind.emoji} ${kind.label.substringBefore(" &")}",
                                maxLines = 1,
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                            )
                        },
                        modifier = Modifier.testTag("tools_tab_${kind.id}")
                    )
                }
            }

            Spacer(Modifier.height(14.dp))

            // Option chips per tool
            when (selectedTool) {
                ToolKind.TRANSLATE -> {
                    Text(
                        text = "Translate into",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 16.dp)
                    )
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(TranslateTarget.entries, key = { it.id }) { item ->
                            val selected = item == translateTarget
                            FilterChip(
                                selected = selected,
                                onClick = { translateTarget = item },
                                label = { Text(item.label) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = palette.chipTint,
                                    selectedLabelColor = palette.accent
                                ),
                                modifier = Modifier.testTag("tools_target_${item.id}")
                            )
                        }
                    }
                }

                ToolKind.REWRITE -> {
                    Text(
                        text = "Tone",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 16.dp)
                    )
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(RewriteTone.entries, key = { it.id }) { item ->
                            val selected = item == rewriteTone
                            FilterChip(
                                selected = selected,
                                onClick = { rewriteTone = item },
                                label = { Text(item.label) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = palette.chipTint,
                                    selectedLabelColor = palette.accent
                                ),
                                modifier = Modifier.testTag("tools_tone_${item.id}")
                            )
                        }
                    }
                }

                ToolKind.CAPTIONS -> {
                    Text(
                        text = "Platform",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 16.dp)
                    )
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(SocialPlatform.entries, key = { it.id }) { item ->
                            val selected = item == platform
                            FilterChip(
                                selected = selected,
                                onClick = { platform = item },
                                label = { Text(item.label) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = palette.chipTint,
                                    selectedLabelColor = palette.accent
                                ),
                                modifier = Modifier.testTag("tools_platform_${item.id}")
                            )
                        }
                    }
                }
            }

            // Input card
            Column(modifier = Modifier.padding(horizontal = 16.dp)) {
                val placeholder = when (selectedTool) {
                    ToolKind.TRANSLATE -> "Type or paste any message in English, Arabic, Franco, or French..."
                    ToolKind.REWRITE -> "Paste a draft message, email, or paragraph to polish..."
                    ToolKind.CAPTIONS -> "Describe your photo, mood, or vibe (e.g. sunset at Sour beach)..."
                }
                OutlinedTextField(
                    value = inputText,
                    onValueChange = { inputText = it },
                    placeholder = { Text(placeholder) },
                    minLines = 4,
                    maxLines = 8,
                    shape = RoundedCornerShape(18.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("tools_input_field")
                )

                Spacer(Modifier.height(6.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row {
                        TextButton(
                            onClick = {
                                val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                                val pasted = cm?.primaryClip?.getItemAt(0)?.coerceToText(context)?.toString().orEmpty()
                                if (pasted.isNotBlank()) inputText = pasted
                            },
                            modifier = Modifier.testTag("tools_paste_button")
                        ) {
                            Icon(Icons.Default.ContentPaste, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Paste")
                        }
                        if (inputText.isNotEmpty()) {
                            TextButton(
                                onClick = {
                                    inputText = ""
                                    outputText = ""
                                    errorMessage = null
                                },
                                modifier = Modifier.testTag("tools_clear_button")
                            ) {
                                Icon(Icons.Default.Clear, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Clear")
                            }
                        }
                    }

                    Button(
                        onClick = { runTool() },
                        enabled = !isGenerating,
                        colors = ButtonDefaults.buttonColors(containerColor = palette.accent),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.testTag("tools_generate_button")
                    ) {
                        if (isGenerating) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(16.dp),
                                strokeWidth = 2.dp,
                                color = MaterialTheme.colorScheme.onPrimary
                            )
                            Spacer(Modifier.width(8.dp))
                            Text("Working...")
                        } else {
                            Icon(Icons.Default.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(
                                when (selectedTool) {
                                    ToolKind.TRANSLATE -> "Translate"
                                    ToolKind.REWRITE -> "Rewrite"
                                    ToolKind.CAPTIONS -> "Create"
                                },
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }

                // Error banner
                AnimatedVisibility(visible = errorMessage != null) {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.7f),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 8.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = errorMessage.orEmpty(),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onErrorContainer,
                                modifier = Modifier.weight(1f)
                            )
                            TextButton(
                                onClick = { runTool() },
                                modifier = Modifier.testTag("tools_retry_button")
                            ) {
                                Text("Retry", fontWeight = FontWeight.SemiBold)
                            }
                        }
                    }
                }

                // Output card
                AnimatedVisibility(visible = outputText.isNotBlank() || isGenerating) {
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        border = BorderStroke(1.dp, palette.accent.copy(alpha = 0.35f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 14.dp)
                    ) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Text(
                                text = when (selectedTool) {
                                    ToolKind.TRANSLATE -> "${translateTarget.label} result"
                                    ToolKind.REWRITE -> "${rewriteTone.label} version"
                                    ToolKind.CAPTIONS -> "${platform.label} ideas"
                                },
                                style = MaterialTheme.typography.labelMedium,
                                color = palette.accent,
                                fontWeight = FontWeight.Bold
                            )
                            Spacer(Modifier.height(8.dp))
                            Text(
                                text = outputText.ifBlank { "Writing..." },
                                style = MaterialTheme.typography.bodyLarge,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            if (outputText.isNotBlank() && !isGenerating) {
                                Spacer(Modifier.height(12.dp))
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    TextButton(
                                        onClick = {
                                            ChatExportFormatter.copyToClipboard(context, outputText, label = "Tool Result")
                                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            Toast.makeText(context, "Copied to clipboard", Toast.LENGTH_SHORT).show()
                                        },
                                        modifier = Modifier.testTag("tools_copy_button")
                                    ) {
                                        Icon(Icons.Default.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text("Copy")
                                    }
                                    TextButton(
                                        onClick = { onSendToChat(outputText) },
                                        modifier = Modifier.testTag("tools_send_chat_button")
                                    ) {
                                        Icon(Icons.AutoMirrored.Filled.Send, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text("To Chat")
                                    }
                                    TextButton(
                                        onClick = {
                                            onShareAsCard(
                                                QuoteCardRequest(
                                                    text = outputText,
                                                    title = selectedTool.label,
                                                    subtitle = "Made with SuperAI Tools"
                                                )
                                            )
                                        },
                                        modifier = Modifier.testTag("tools_share_card_button")
                                    ) {
                                        Icon(Icons.Default.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text("Card")
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
