package com.example.features.focus

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.RadioButtonUnchecked
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import com.example.data.FocusHabitStore
import com.example.data.HabitItem
import com.example.ui.theme.LocalSuperAiPalette
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FocusHabitsScreen(
    focusStore: FocusHabitStore,
    onOpenDrawer: () -> Unit,
    onOpenStudyLab: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalSuperAiPalette.current
    val haptic = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()
    val focusState by focusStore.state.collectAsState()

    val todayKey = remember { FocusHabitStore.todayDateKey() }
    val last7Days = remember { FocusHabitStore.lastNDaysKeys(7) }
    val daysLeft = remember(focusState.countdown.targetEpochMillis) {
        FocusHabitStore.daysUntil(focusState.countdown.targetEpochMillis)
    }

    // Pomodoro timer state (cancels cleanly on dispose via LaunchedEffect)
    var remainingSeconds by remember(focusState.focusMinutesPreset) {
        mutableIntStateOf(focusState.focusMinutesPreset * 60)
    }
    var timerRunning by remember { mutableStateOf(false) }

    LaunchedEffect(timerRunning) {
        if (!timerRunning) return@LaunchedEffect
        while (timerRunning && remainingSeconds > 0) {
            delay(1_000L)
            remainingSeconds--
        }
        if (remainingSeconds == 0 && timerRunning) {
            timerRunning = false
            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
            focusStore.recordFocusSessionCompleted()
            remainingSeconds = focusState.focusMinutesPreset * 60
        }
    }

    var showAddHabitDialog by remember { mutableStateOf(false) }
    var showEditExamDialog by remember { mutableStateOf(false) }
    var showDatePicker by remember { mutableStateOf(false) }
    var pendingExamTitle by remember { mutableStateOf(focusState.countdown.title) }
    var pendingExamEpoch by remember { mutableStateOf(focusState.countdown.targetEpochMillis) }

    val totalSeconds = (focusState.focusMinutesPreset * 60).coerceAtLeast(1)
    val progress = (remainingSeconds.toFloat() / totalSeconds.toFloat()).coerceIn(0f, 1f)
    val mins = remainingSeconds / 60
    val secs = remainingSeconds % 60
    val formattedTime = remember(mins, secs) { String.format(Locale.US, "%02d:%02d", mins, secs) }

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 680.dp)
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
                    modifier = Modifier.testTag("focus_menu_button")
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
                        imageVector = Icons.Default.Timer,
                        contentDescription = null,
                        tint = palette.userBubbleText,
                        modifier = Modifier.size(18.dp)
                    )
                }

                Spacer(Modifier.width(10.dp))

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Focus & Habits",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "${focusState.totalFocusSessions} focus sessions completed",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                TextButton(
                    onClick = onOpenStudyLab,
                    modifier = Modifier.testTag("focus_open_study_lab_button")
                ) {
                    Icon(Icons.Default.School, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Study Lab")
                }
            }

            LazyColumn(
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 28.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
                modifier = Modifier.fillMaxSize()
            ) {
                // Exam Countdown Card
                item(key = "countdown_card") {
                    val dateStr = remember(focusState.countdown.targetEpochMillis) {
                        SimpleDateFormat("EEE, MMM d, yyyy", Locale.US)
                            .format(Date(focusState.countdown.targetEpochMillis))
                    }
                    Surface(
                        shape = RoundedCornerShape(22.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        border = BorderStroke(1.dp, palette.accent.copy(alpha = 0.35f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(18.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "TARGET COUNTDOWN",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = palette.accent,
                                    fontWeight = FontWeight.Bold
                                )
                                Spacer(Modifier.height(4.dp))
                                Text(
                                    text = focusState.countdown.title,
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold
                                )
                                Spacer(Modifier.height(2.dp))
                                Text(
                                    text = dateStr,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }

                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text(
                                    text = "$daysLeft",
                                    style = MaterialTheme.typography.headlineLarge,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = palette.accent
                                )
                                Text(
                                    text = if (daysLeft == 1) "day left" else "days left",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }

                            IconButton(
                                onClick = {
                                    pendingExamTitle = focusState.countdown.title
                                    pendingExamEpoch = focusState.countdown.targetEpochMillis
                                    showEditExamDialog = true
                                },
                                modifier = Modifier.testTag("focus_edit_countdown_button")
                            ) {
                                Icon(Icons.Default.Edit, contentDescription = "Edit countdown")
                            }
                        }
                    }
                }

                // Pomodoro Study Timer Card
                item(key = "pomodoro_card") {
                    Surface(
                        shape = RoundedCornerShape(22.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(18.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(
                                text = "Focus Timer",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            Spacer(Modifier.height(14.dp))

                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier.size(164.dp)
                            ) {
                                val trackColor = MaterialTheme.colorScheme.surfaceVariant
                                val ringColor = palette.accent
                                Canvas(modifier = Modifier.fillMaxSize()) {
                                    val stroke = 12.dp.toPx()
                                    drawArc(
                                        color = trackColor,
                                        startAngle = 0f,
                                        sweepAngle = 360f,
                                        useCenter = false,
                                        style = Stroke(width = stroke, cap = StrokeCap.Round)
                                    )
                                    drawArc(
                                        color = ringColor,
                                        startAngle = -90f,
                                        sweepAngle = 360f * progress,
                                        useCenter = false,
                                        style = Stroke(width = stroke, cap = StrokeCap.Round)
                                    )
                                }
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Text(
                                        text = formattedTime,
                                        style = MaterialTheme.typography.headlineLarge,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = if (timerRunning) "Stay focused" else "Ready",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }

                            Spacer(Modifier.height(14.dp))

                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                listOf(15, 25, 50).forEach { minsPreset ->
                                    val selected = focusState.focusMinutesPreset == minsPreset
                                    FilterChip(
                                        selected = selected,
                                        onClick = {
                                            timerRunning = false
                                            remainingSeconds = minsPreset * 60
                                            scope.launch { focusStore.setFocusPreset(minsPreset) }
                                        },
                                        label = { Text("${minsPreset}m") },
                                        colors = FilterChipDefaults.filterChipColors(
                                            selectedContainerColor = palette.chipTint,
                                            selectedLabelColor = palette.accent
                                        ),
                                        modifier = Modifier.testTag("focus_preset_${minsPreset}")
                                    )
                                }
                            }

                            Spacer(Modifier.height(10.dp))

                            Row(
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Button(
                                    onClick = { timerRunning = !timerRunning },
                                    colors = ButtonDefaults.buttonColors(containerColor = palette.accent),
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier.testTag("focus_timer_toggle_button")
                                ) {
                                    Icon(
                                        imageVector = if (timerRunning) Icons.Default.Pause else Icons.Default.PlayArrow,
                                        contentDescription = null
                                    )
                                    Spacer(Modifier.width(6.dp))
                                    Text(if (timerRunning) "Pause" else "Start", fontWeight = FontWeight.SemiBold)
                                }

                                IconButton(
                                    onClick = {
                                        timerRunning = false
                                        remainingSeconds = focusState.focusMinutesPreset * 60
                                    },
                                    modifier = Modifier.testTag("focus_timer_reset_button")
                                ) {
                                    Icon(Icons.Default.Refresh, contentDescription = "Reset timer")
                                }
                            }
                        }
                    }
                }

                // Daily Habits header
                item(key = "habits_header") {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "Daily Habits",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        TextButton(
                            onClick = { showAddHabitDialog = true },
                            modifier = Modifier.testTag("focus_add_habit_button")
                        ) {
                            Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Add Habit")
                        }
                    }
                }

                items(focusState.habits, key = { it.id }) { habit ->
                    HabitStreakCard(
                        habit = habit,
                        todayKey = todayKey,
                        last7Days = last7Days,
                        onToggle = {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            scope.launch { focusStore.toggleHabitToday(habit.id, todayKey) }
                        },
                        onDelete = {
                            scope.launch { focusStore.deleteHabit(habit.id) }
                        }
                    )
                }
            }
        }
    }

    if (showAddHabitDialog) {
        var habitTitle by remember { mutableStateOf("") }
        var habitEmoji by remember { mutableStateOf("✅") }
        AlertDialog(
            onDismissRequest = { showAddHabitDialog = false },
            title = { Text("New Daily Habit") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = habitTitle,
                        onValueChange = { habitTitle = it },
                        label = { Text("Habit name") },
                        placeholder = { Text("e.g. Read 20 minutes") },
                        singleLine = true,
                        modifier = Modifier.testTag("focus_habit_title_input")
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf("✅", "📚", "💧", "🏃", "🕌", "🧠").forEach { em ->
                            FilterChip(
                                selected = habitEmoji == em,
                                onClick = { habitEmoji = em },
                                label = { Text(em) }
                            )
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (habitTitle.isNotBlank()) {
                            scope.launch { focusStore.addHabit(habitTitle, habitEmoji) }
                            showAddHabitDialog = false
                        }
                    },
                    modifier = Modifier.testTag("focus_habit_save_button")
                ) {
                    Text("Save")
                }
            },
            dismissButton = {
                TextButton(onClick = { showAddHabitDialog = false }) { Text("Cancel") }
            }
        )
    }

    if (showEditExamDialog) {
        val dateText = remember(pendingExamEpoch) {
            SimpleDateFormat("MMM d, yyyy", Locale.US).format(Date(pendingExamEpoch))
        }
        AlertDialog(
            onDismissRequest = { showEditExamDialog = false },
            title = { Text("Edit Countdown") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    OutlinedTextField(
                        value = pendingExamTitle,
                        onValueChange = { pendingExamTitle = it },
                        label = { Text("Target title") },
                        singleLine = true,
                        modifier = Modifier.testTag("focus_countdown_title_input")
                    )
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerHighest,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { showDatePicker = true }
                            .testTag("focus_countdown_date_button")
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Target Date", style = MaterialTheme.typography.labelMedium)
                            Text(dateText, fontWeight = FontWeight.Bold, color = palette.accent)
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        scope.launch { focusStore.updateCountdown(pendingExamTitle, pendingExamEpoch) }
                        showEditExamDialog = false
                    },
                    modifier = Modifier.testTag("focus_countdown_save_button")
                ) {
                    Text("Save")
                }
            },
            dismissButton = {
                TextButton(onClick = { showEditExamDialog = false }) { Text("Cancel") }
            }
        )
    }

    if (showDatePicker) {
        val pickerState = rememberDatePickerState(initialSelectedDateMillis = pendingExamEpoch)
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        pickerState.selectedDateMillis?.let { pendingExamEpoch = it }
                        showDatePicker = false
                    }
                ) { Text("OK") }
            },
            dismissButton = {
                TextButton(onClick = { showDatePicker = false }) { Text("Cancel") }
            }
        ) {
            DatePicker(state = pickerState)
        }
    }
}

@Composable
private fun HabitStreakCard(
    habit: HabitItem,
    todayKey: String,
    last7Days: List<String>,
    onToggle: () -> Unit,
    onDelete: () -> Unit
) {
    val palette = LocalSuperAiPalette.current
    val doneToday = todayKey in habit.completedDateKeys
    val streak = remember(habit.completedDateKeys, todayKey) {
        FocusHabitStore.calculateStreak(habit.completedDateKeys)
    }

    Surface(
        shape = RoundedCornerShape(18.dp),
        color = if (doneToday) palette.chipTint else MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(
            1.dp,
            if (doneToday) palette.accent.copy(alpha = 0.45f) else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
        ),
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onToggle)
            .testTag("focus_habit_card_${habit.id}")
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(
                onClick = onToggle,
                modifier = Modifier.testTag("focus_habit_toggle_${habit.id}")
            ) {
                Icon(
                    imageVector = if (doneToday) Icons.Default.CheckCircle else Icons.Default.RadioButtonUnchecked,
                    contentDescription = if (doneToday) "Mark habit incomplete" else "Mark habit complete",
                    tint = if (doneToday) palette.accent else MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "${habit.emoji} ${habit.title}",
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = FontWeight.SemiBold,
                    textDecoration = if (doneToday) TextDecoration.LineThrough else TextDecoration.None
                )
                Spacer(Modifier.height(6.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    last7Days.forEach { dayKey ->
                        val checked = dayKey in habit.completedDateKeys
                        Box(
                            modifier = Modifier
                                .size(10.dp)
                                .clip(CircleShape)
                                .background(
                                    if (checked) palette.accent
                                    else MaterialTheme.colorScheme.surfaceVariant
                                )
                        )
                    }
                    if (streak > 0) {
                        Spacer(Modifier.width(6.dp))
                        Icon(
                            imageVector = Icons.Default.LocalFireDepartment,
                            contentDescription = null,
                            tint = palette.accentSecondary,
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                            text = "${streak}d",
                            style = MaterialTheme.typography.labelSmall,
                            color = palette.accentSecondary,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }

            IconButton(
                onClick = onDelete,
                modifier = Modifier.testTag("focus_habit_delete_${habit.id}")
            ) {
                Icon(
                    imageVector = Icons.Default.DeleteOutline,
                    contentDescription = "Delete habit",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}
