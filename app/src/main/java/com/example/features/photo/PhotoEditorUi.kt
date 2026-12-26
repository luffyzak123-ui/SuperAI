package com.example.features.photo

import android.graphics.Bitmap
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoFixHigh
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Compare
import androidx.compose.material.icons.rounded.Crop
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Flip
import androidx.compose.material.icons.automirrored.rounded.Redo
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.automirrored.rounded.RotateRight
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.automirrored.rounded.Undo
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import com.example.data.CropAspect
import com.example.data.PhotoEditParams
import com.example.data.PhotoFixSession
import com.example.data.SpotHealStroke
import com.example.util.ShareUtils
import kotlinx.coroutines.launch
import kotlin.math.abs

@Composable
fun BeforeAfterPhotoCard(
    session: PhotoFixSession,
    onOpenEditor: () -> Unit,
    onSaveSuccess: (String) -> Unit,
    onSaveError: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val haptic = LocalHapticFeedback.current
    var sliderFraction by remember(session.id) { mutableFloatStateOf(0.5f) }
    var snappedCenter by remember { mutableStateOf(false) }

    val aspect = (session.editedBitmap.width.toFloat() / session.editedBitmap.height.toFloat().coerceAtLeast(1f))
        .coerceIn(0.65f, 1.8f)

    Surface(
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        modifier = modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(10.dp)) {
            BeforeAfterWipeView(
                original = session.originalBitmap,
                edited = session.editedBitmap,
                fraction = sliderFraction,
                onFractionChange = { newValue ->
                    sliderFraction = newValue
                    if (abs(newValue - 0.5f) < 0.025f && !snappedCenter) {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        snappedCenter = true
                    } else if (abs(newValue - 0.5f) >= 0.04f) {
                        snappedCenter = false
                    }
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(aspect)
                    .clip(RoundedCornerShape(14.dp))
            )

            Spacer(modifier = Modifier.height(10.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedButton(
                    onClick = onOpenEditor,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("photo_open_editor_button")
                ) {
                    Icon(Icons.Rounded.Tune, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Edit")
                }

                Button(
                    onClick = {
                        scope.launch {
                            val res = PhotoRepairEngine.saveToGallery(context, session.editedBitmap)
                            res.onSuccess(onSaveSuccess)
                                .onFailure { onSaveError(it.localizedMessage ?: "Couldn't save photo.") }
                        }
                    },
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("photo_save_button")
                ) {
                    Icon(Icons.Rounded.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Save HD")
                }

                IconButton(
                    onClick = {
                        ShareUtils.shareBitmap(context, session.editedBitmap, "Fixed with SuperAI ✨")
                    },
                    modifier = Modifier.testTag("photo_share_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Share,
                        contentDescription = "Share edited photo",
                        tint = MaterialTheme.colorScheme.onBackground
                    )
                }
            }
        }
    }
}

@Composable
private fun BeforeAfterWipeView(
    original: Bitmap,
    edited: Bitmap,
    fraction: Float,
    onFractionChange: (Float) -> Unit,
    modifier: Modifier = Modifier
) {
    val origImg = remember(original) { original.asImageBitmap() }
    val editImg = remember(edited) { edited.asImageBitmap() }
    var containerSize by remember { mutableStateOf(IntSize.Zero) }

    Box(
        modifier = modifier
            .background(Color.Black)
            .onSizeChanged { containerSize = it }
            .pointerInput(Unit) {
                detectHorizontalDragGestures { change, _ ->
                    change.consume()
                    if (containerSize.width > 0) {
                        onFractionChange((change.position.x / containerSize.width.toFloat()).coerceIn(0.02f, 0.98f))
                    }
                }
            }
            .pointerInput(Unit) {
                detectTapGestures { pos ->
                    if (containerSize.width > 0) {
                        onFractionChange((pos.x / containerSize.width.toFloat()).coerceIn(0.02f, 0.98f))
                    }
                }
            }
    ) {
        // Right side: Fixed / Edited
        Image(
            bitmap = editImg,
            contentDescription = "Fixed photo",
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize()
        )
        // Left side: Original clipped by wipe fraction
        Box(
            modifier = Modifier
                .fillMaxSize()
                .drawWithContent {
                    clipRect(right = size.width * fraction) {
                        this@drawWithContent.drawContent()
                    }
                }
        ) {
            Image(
                bitmap = origImg,
                contentDescription = "Original photo",
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        }

        // Labels
        Surface(
            shape = RoundedCornerShape(10.dp),
            color = Color.Black.copy(alpha = 0.58f),
            modifier = Modifier
                .align(Alignment.TopStart)
                .padding(8.dp)
        ) {
            Text(
                text = "Before",
                style = MaterialTheme.typography.labelSmall,
                color = Color.White,
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
            )
        }
        Surface(
            shape = RoundedCornerShape(10.dp),
            color = Color.Black.copy(alpha = 0.58f),
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(8.dp)
        ) {
            Text(
                text = "After",
                style = MaterialTheme.typography.labelSmall,
                color = Color.White,
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
            )
        }

        // Vertical wipe handle
        Canvas(modifier = Modifier.fillMaxSize()) {
            val x = size.width * fraction
            drawLine(
                color = Color.White,
                start = Offset(x, 0f),
                end = Offset(x, size.height),
                strokeWidth = 3.dp.toPx()
            )
            drawCircle(
                color = Color.White,
                radius = 14.dp.toPx(),
                center = Offset(x, size.height / 2f)
            )
            drawCircle(
                color = Color(0xFF0D0D0D),
                radius = 10.dp.toPx(),
                center = Offset(x, size.height / 2f)
            )
        }
    }
}

@Composable
fun FullPhotoEditorOverlay(
    session: PhotoFixSession,
    onUpdateParams: (PhotoEditParams, Boolean) -> Unit,
    onUndo: () -> Unit,
    onRedo: () -> Unit,
    onReset: () -> Unit,
    onSaveMessage: (String) -> Unit,
    onClose: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val haptic = LocalHapticFeedback.current
    var selectedTab by remember { mutableIntStateOf(0) }
    var compareMode by remember { mutableStateOf(false) }
    var wipeFraction by remember { mutableFloatStateOf(0.5f) }
    var imgBoxSize by remember { mutableStateOf(IntSize.Zero) }
    var healBrushSize by remember { mutableFloatStateOf(0.05f) }

    val params = session.params
    val tabs = listOf("Light", "Color", "Detail", "Heal", "Crop")

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF0D0D0D))
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        // Editor Header
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onClose, modifier = Modifier.testTag("editor_close_button")) {
                    Icon(Icons.Rounded.Close, contentDescription = "Close editor", tint = Color.White)
                }
                Text(
                    text = "Photo Fix Studio",
                    style = MaterialTheme.typography.titleMedium,
                    color = Color.White,
                    fontWeight = FontWeight.SemiBold
                )
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(
                    onClick = onUndo,
                    enabled = session.undoStack.isNotEmpty()
                ) {
                    Icon(
                        Icons.AutoMirrored.Rounded.Undo,
                        contentDescription = "Undo edit",
                        tint = if (session.undoStack.isNotEmpty()) Color.White else Color.Gray
                    )
                }
                IconButton(
                    onClick = onRedo,
                    enabled = session.redoStack.isNotEmpty()
                ) {
                    Icon(
                        Icons.AutoMirrored.Rounded.Redo,
                        contentDescription = "Redo edit",
                        tint = if (session.redoStack.isNotEmpty()) Color.White else Color.Gray
                    )
                }
                IconButton(onClick = { compareMode = !compareMode }) {
                    Icon(
                        Icons.Rounded.Compare,
                        contentDescription = "Toggle before/after compare",
                        tint = if (compareMode) MaterialTheme.colorScheme.secondary else Color.White
                    )
                }
                IconButton(onClick = onReset) {
                    Icon(Icons.Rounded.Refresh, contentDescription = "Reset edits", tint = Color.White)
                }
            }
        }

        // Photo Canvas
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 8.dp),
            contentAlignment = Alignment.Center
        ) {
            val isHealTab = selectedTab == 3
            if (compareMode && !isHealTab) {
                BeforeAfterWipeView(
                    original = session.originalBitmap,
                    edited = session.editedBitmap,
                    fraction = wipeFraction,
                    onFractionChange = { wipeFraction = it },
                    modifier = Modifier
                        .fillMaxWidth()
                        .fillMaxHeight()
                        .clip(RoundedCornerShape(16.dp))
                )
            } else {
                val bmpImg = remember(session.editedBitmap) { session.editedBitmap.asImageBitmap() }
                Box(
                    modifier = Modifier
                        .onSizeChanged { imgBoxSize = it }
                        .clip(RoundedCornerShape(16.dp))
                        .pointerInput(isHealTab, healBrushSize, params) {
                            if (isHealTab) {
                                detectTapGestures { offset ->
                                    if (imgBoxSize.width > 0 && imgBoxSize.height > 0) {
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        val stroke = SpotHealStroke(
                                            xNorm = (offset.x / imgBoxSize.width).coerceIn(0f, 1f),
                                            yNorm = (offset.y / imgBoxSize.height).coerceIn(0f, 1f),
                                            radiusNorm = healBrushSize
                                        )
                                        onUpdateParams(
                                            params.copy(spotHeals = (params.spotHeals + stroke).take(40)),
                                            true
                                        )
                                    }
                                }
                            }
                        }
                ) {
                    Image(
                        bitmap = bmpImg,
                        contentDescription = "Edited photo preview",
                        contentScale = ContentScale.Fit,
                        modifier = Modifier.fillMaxSize()
                    )
                }
            }
        }

        // Controls Panel
        Surface(
            color = Color(0xFF171717),
            shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(bottom = 12.dp)) {
                PrimaryTabRow(
                    selectedTabIndex = selectedTab,
                    containerColor = Color.Transparent,
                    contentColor = Color.White
                ) {
                    tabs.forEachIndexed { idx, label ->
                        Tab(
                            selected = selectedTab == idx,
                            onClick = { selectedTab = idx },
                            text = { Text(label, color = if (selectedTab == idx) Color.White else Color.Gray) }
                        )
                    }
                }

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    when (selectedTab) {
                        0 -> {
                            EditorSlider("Exposure", params.exposure, -1f..1f) {
                                onUpdateParams(params.copy(exposure = it), false)
                            }
                            EditorSlider("Shadows", params.shadows, -1f..1f) {
                                onUpdateParams(params.copy(shadows = it), false)
                            }
                            EditorSlider("Highlights", params.highlights, -1f..1f) {
                                onUpdateParams(params.copy(highlights = it), false)
                            }
                            EditorSlider("Contrast", params.contrast, -1f..1f) {
                                onUpdateParams(params.copy(contrast = it), false)
                            }
                        }

                        1 -> {
                            EditorSlider("Warmth", params.temperature, -1f..1f) {
                                onUpdateParams(params.copy(temperature = it), false)
                            }
                            EditorSlider("Tint", params.tint, -1f..1f) {
                                onUpdateParams(params.copy(tint = it), false)
                            }
                            EditorSlider("Vibrance", params.vibrance, -1f..1f) {
                                onUpdateParams(params.copy(vibrance = it), false)
                            }
                            EditorSlider("Saturation", params.saturation, -1f..1f) {
                                onUpdateParams(params.copy(saturation = it), false)
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text("Black & White", color = Color.White, style = MaterialTheme.typography.bodyMedium)
                                Switch(
                                    checked = params.grayscale,
                                    onCheckedChange = { onUpdateParams(params.copy(grayscale = it), true) }
                                )
                            }
                        }

                        2 -> {
                            EditorSlider("Sharpen", params.sharpness, 0f..1f) {
                                onUpdateParams(params.copy(sharpness = it), false)
                            }
                            EditorSlider("Smooth / Denoise", params.smooth, 0f..1f) {
                                onUpdateParams(params.copy(smooth = it), false)
                            }
                            EditorSlider("Portrait Blur", params.portraitBlur, 0f..1f) {
                                onUpdateParams(params.copy(portraitBlur = it), false)
                            }
                            EditorSlider("Vignette", params.vignette, 0f..1f) {
                                onUpdateParams(params.copy(vignette = it), false)
                            }
                        }

                        3 -> {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(Icons.Rounded.AutoFixHigh, contentDescription = null, tint = Color.White)
                                Text(
                                    text = "Tap any blemish, glare, or spot on the photo to heal it (${params.spotHeals.size} taps).",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = Color(0xFFD4D4D4)
                                )
                            }
                            EditorSlider("Brush Size", healBrushSize, 0.02f..0.12f) {
                                healBrushSize = it
                            }
                            if (params.spotHeals.isNotEmpty()) {
                                OutlinedButton(
                                    onClick = {
                                        onUpdateParams(params.copy(spotHeals = emptyList()), true)
                                    },
                                    modifier = Modifier.height(48.dp)
                                ) {
                                    Text("Clear all heal taps", color = Color.White)
                                }
                            }
                        }

                        4 -> {
                            EditorSlider("Straighten (${params.straightenDeg.toInt()}°)", params.straightenDeg, -30f..30f) {
                                onUpdateParams(params.copy(straightenDeg = it), false)
                            }
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                CropAspect.entries.forEach { aspect ->
                                    FilterChip(
                                        selected = params.cropAspect == aspect,
                                        onClick = { onUpdateParams(params.copy(cropAspect = aspect), true) },
                                        label = { Text(aspect.label) },
                                        leadingIcon = {
                                            Icon(Icons.Rounded.Crop, contentDescription = null, modifier = Modifier.size(16.dp))
                                        },
                                        colors = FilterChipDefaults.filterChipColors(
                                            selectedContainerColor = Color.White,
                                            selectedLabelColor = Color.Black,
                                            labelColor = Color.White
                                        )
                                    )
                                }
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                OutlinedButton(
                                    onClick = {
                                        onUpdateParams(
                                            params.copy(rotate90Count = (params.rotate90Count + 1) % 4),
                                            true
                                        )
                                    },
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp)
                                ) {
                                    Icon(Icons.AutoMirrored.Rounded.RotateRight, contentDescription = null, tint = Color.White)
                                    Spacer(Modifier.width(6.dp))
                                    Text("Rotate 90°", color = Color.White)
                                }
                                OutlinedButton(
                                    onClick = {
                                        onUpdateParams(
                                            params.copy(flipHorizontal = !params.flipHorizontal),
                                            true
                                        )
                                    },
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp)
                                ) {
                                    Icon(Icons.Rounded.Flip, contentDescription = null, tint = Color.White)
                                    Spacer(Modifier.width(6.dp))
                                    Text("Flip", color = Color.White)
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(6.dp))

                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        OutlinedButton(
                            onClick = {
                                ShareUtils.shareBitmap(context, session.editedBitmap, "Fixed with SuperAI ✨")
                            },
                            modifier = Modifier
                                .weight(1f)
                                .height(50.dp)
                        ) {
                            Icon(Icons.Rounded.Share, contentDescription = null, tint = Color.White)
                            Spacer(Modifier.width(6.dp))
                            Text("Share", color = Color.White)
                        }
                        Button(
                            onClick = {
                                scope.launch {
                                    PhotoRepairEngine.saveToGallery(context, session.editedBitmap)
                                        .onSuccess { onSaveMessage(it) }
                                        .onFailure { onSaveMessage(it.localizedMessage ?: "Save failed.") }
                                }
                            },
                            modifier = Modifier
                                .weight(1f)
                                .height(50.dp)
                        ) {
                            Icon(Icons.Rounded.Download, contentDescription = null)
                            Spacer(Modifier.width(6.dp))
                            Text("Save HD")
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun EditorSlider(
    label: String,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    onChange: (Float) -> Unit
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(label, style = MaterialTheme.typography.bodySmall, color = Color(0xFFE5E5E5))
            val pct = (value * 100).toInt()
            Text(
                text = if (range.start < 0f && pct > 0) "+$pct" else "$pct",
                style = MaterialTheme.typography.labelSmall,
                color = Color(0xFFA3A3A3)
            )
        }
        Slider(
            value = value,
            onValueChange = onChange,
            valueRange = range,
            modifier = Modifier.fillMaxWidth()
        )
    }
}
