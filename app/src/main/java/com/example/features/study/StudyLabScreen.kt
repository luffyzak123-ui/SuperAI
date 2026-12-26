package com.example.features.study

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Quiz
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Style
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.LebaneseTrack
import com.example.data.QuoteCardRequest
import com.example.data.StudyDeckRecord
import com.example.data.StudyDeckType
import com.example.ui.theme.AccentFiqhGold
import com.example.ui.theme.AccentStudyEmerald
import com.example.ui.theme.LocalSuperAiPalette

private val STUDY_SUBJECTS = listOf("Biology", "Physics", "Chemistry", "Math", "History", "Arabic", "English", "Philosophy")

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun StudyLabScreen(
    decks: List<StudyDeckRecord>,
    track: LebaneseTrack,
    isGenerating: Boolean,
    prefillTopic: String = "",
    onBack: () -> Unit,
    onGenerateDeck: (topic: String, subject: String, type: StudyDeckType, count: Int) -> Unit,
    onMarkCardMastered: (deckId: String, cardId: String, mastered: Boolean) -> Unit,
    onRecordQuizScore: (deckId: String, score: Int) -> Unit,
    onDeleteDeck: (String) -> Unit,
    onShareCard: (QuoteCardRequest) -> Unit = {}
) {
    var activeDeckId by remember { mutableStateOf<String?>(null) }
    var showCreateSheet by remember(prefillTopic) { mutableStateOf(prefillTopic.isNotBlank()) }
    val activeDeck = decks.firstOrNull { it.id == activeDeckId }
    val palette = LocalSuperAiPalette.current

    BackHandler {
        if (activeDeck != null) activeDeckId = null else onBack()
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(activeDeck?.title ?: "Study Lab", fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text(
                            text = if (activeDeck != null) "${activeDeck.subject} • ${activeDeck.type.label}" else track.label,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                },
                navigationIcon = {
                    IconButton(
                        onClick = { if (activeDeck != null) activeDeckId = null else onBack() },
                        modifier = Modifier.testTag("study_back_button")
                    ) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background)
            )
        },
        floatingActionButton = {
            if (activeDeck == null) {
                FloatingActionButton(
                    onClick = { showCreateSheet = true },
                    containerColor = AccentStudyEmerald,
                    contentColor = Color.White,
                    modifier = Modifier.testTag("study_create_fab")
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = "Create quiz or flashcards")
                }
            }
        },
        containerColor = MaterialTheme.colorScheme.background
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            if (activeDeck != null) {
                if (activeDeck.type == StudyDeckType.FLASHCARD) {
                    FlashcardPlayer(
                        deck = activeDeck,
                        onMarkMastered = { cardId, mastered -> onMarkCardMastered(activeDeck.id, cardId, mastered) },
                        onShareCard = onShareCard,
                        onDone = { activeDeckId = null }
                    )
                } else {
                    QuizPlayer(
                        deck = activeDeck,
                        onFinish = { score -> onRecordQuizScore(activeDeck.id, score) },
                        onDone = { activeDeckId = null }
                    )
                }
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    // Stats Header
                    item {
                        val masteredTotal = decks.sumOf { it.masteredCount }
                        val quizzesTaken = decks.sumOf { it.totalAttempts }
                        Surface(
                            shape = RoundedCornerShape(22.dp),
                            color = AccentStudyEmerald.copy(alpha = 0.13f),
                            border = BorderStroke(1.dp, AccentStudyEmerald.copy(alpha = 0.30f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(16.dp),
                                horizontalArrangement = Arrangement.SpaceEvenly
                            ) {
                                StatMiniColumn("${decks.size}", "Decks", AccentStudyEmerald)
                                StatMiniColumn("$masteredTotal", "Mastered", palette.accent)
                                StatMiniColumn("$quizzesTaken", "Quizzes", AccentFiqhGold)
                            }
                        }
                    }

                    if (isGenerating) {
                        item {
                            Surface(
                                shape = RoundedCornerShape(18.dp),
                                color = palette.chipTint,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(16.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    CircularProgressIndicator(modifier = Modifier.size(22.dp), strokeWidth = 2.5.dp)
                                    Text("Generating your study deck...", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                                }
                            }
                        }
                    }

                    if (decks.isEmpty() && !isGenerating) {
                        item {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 36.dp, horizontal = 12.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(64.dp)
                                        .clip(RoundedCornerShape(20.dp))
                                        .background(AccentStudyEmerald.copy(alpha = 0.16f)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(Icons.Rounded.School, contentDescription = null, tint = AccentStudyEmerald, modifier = Modifier.size(34.dp))
                                }
                                Text("Ace your official exams", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                Text(
                                    text = "Generate flashcards or multiple-choice quizzes aligned with ${track.label} in seconds.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    textAlign = TextAlign.Center
                                )
                                Button(
                                    onClick = { showCreateSheet = true },
                                    shape = RoundedCornerShape(16.dp),
                                    modifier = Modifier.padding(top = 6.dp).height(48.dp)
                                ) {
                                    Icon(Icons.Rounded.AutoAwesome, contentDescription = null)
                                    Spacer(Modifier.width(8.dp))
                                    Text("Create first deck")
                                }
                            }
                        }
                    } else {
                        items(decks, key = { it.id }) { deck ->
                            StudyDeckCard(
                                deck = deck,
                                onOpen = { activeDeckId = deck.id },
                                onDelete = { onDeleteDeck(deck.id) }
                            )
                        }
                    }
                    item { Spacer(Modifier.height(72.dp)) }
                }
            }
        }
    }

    if (showCreateSheet) {
        var subject by remember { mutableStateOf(STUDY_SUBJECTS.first()) }
        var topic by remember(prefillTopic) { mutableStateOf(prefillTopic) }
        var deckType by remember { mutableStateOf(StudyDeckType.QUIZ) }
        var count by remember { mutableIntStateOf(6) }

        ModalBottomSheet(
            onDismissRequest = { showCreateSheet = false },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
            shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
            modifier = Modifier.testTag("study_create_sheet")
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 28.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text("New Study Deck", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    FilterChip(
                        selected = deckType == StudyDeckType.QUIZ,
                        onClick = { deckType = StudyDeckType.QUIZ },
                        label = { Text("Quiz") },
                        leadingIcon = { Icon(Icons.Rounded.Quiz, contentDescription = null, modifier = Modifier.size(18.dp)) },
                        modifier = Modifier.weight(1f)
                    )
                    FilterChip(
                        selected = deckType == StudyDeckType.FLASHCARD,
                        onClick = { deckType = StudyDeckType.FLASHCARD },
                        label = { Text("Flashcards") },
                        leadingIcon = { Icon(Icons.Rounded.Style, contentDescription = null, modifier = Modifier.size(18.dp)) },
                        modifier = Modifier.weight(1f)
                    )
                }
                OutlinedTextField(
                    value = topic,
                    onValueChange = { topic = it.take(120) },
                    label = { Text("Topic / chapter") },
                    placeholder = { Text("e.g., Nervous system, Projectile motion...") },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth().testTag("study_topic_input")
                )
                Text("Subject", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    STUDY_SUBJECTS.forEach { s ->
                        FilterChip(selected = subject == s, onClick = { subject = s }, label = { Text(s) })
                    }
                }
                Text("Number of items", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(4, 6, 8, 10).forEach { n ->
                        FilterChip(selected = count == n, onClick = { count = n }, label = { Text("$n") })
                    }
                }
                Button(
                    onClick = {
                        val finalTopic = topic.trim().ifBlank { "$subject Official Exam Review" }
                        onGenerateDeck(finalTopic, subject, deckType, count)
                        showCreateSheet = false
                    },
                    enabled = !isGenerating,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth().height(50.dp).testTag("study_generate_button")
                ) {
                    Icon(Icons.Rounded.AutoAwesome, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text("Generate ${deckType.label}", fontWeight = FontWeight.SemiBold)
                }
            }
        }
    }
}

@Composable
private fun StatMiniColumn(value: String, label: String, color: Color) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(value, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, color = color)
        Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
private fun StudyDeckCard(
    deck: StudyDeckRecord,
    onOpen: () -> Unit,
    onDelete: () -> Unit
) {
    val accent = if (deck.type == StudyDeckType.FLASHCARD) AccentStudyEmerald else LocalSuperAiPalette.current.accent
    val progressText = if (deck.type == StudyDeckType.FLASHCARD) {
        "${deck.masteredCount}/${deck.flashcards.size} mastered"
    } else if (deck.totalAttempts > 0) {
        "Best: ${deck.bestScore}/${deck.questions.size}"
    } else {
        "${deck.questions.size} questions"
    }
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surfaceContainer.copy(alpha = 0.94f),
        border = BorderStroke(1.dp, accent.copy(alpha = 0.25f)),
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .clickable(onClick = onOpen)
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(accent.copy(alpha = 0.16f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = if (deck.type == StudyDeckType.FLASHCARD) Icons.Rounded.Style else Icons.Rounded.Quiz,
                    contentDescription = null,
                    tint = accent,
                    modifier = Modifier.size(22.dp)
                )
            }
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(deck.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text("${deck.subject} • $progressText", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            IconButton(onClick = onDelete) {
                Icon(Icons.Rounded.Delete, contentDescription = "Delete deck", tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(19.dp))
            }
        }
    }
}

@Composable
private fun FlashcardPlayer(
    deck: StudyDeckRecord,
    onMarkMastered: (String, Boolean) -> Unit,
    onShareCard: (QuoteCardRequest) -> Unit = {},
    onDone: () -> Unit
) {
    var index by remember(deck.id) { mutableIntStateOf(0) }
    var flipped by remember(deck.id, index) { mutableStateOf(false) }
    val cards = deck.flashcards
    if (cards.isEmpty()) return
    val card = cards[index.coerceIn(0, cards.lastIndex)]
    val rotation by animateFloatAsState(targetValue = if (flipped) 180f else 0f, animationSpec = tween(320), label = "card_flip")

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        LinearProgressIndicator(
            progress = { (index + 1).toFloat() / cards.size.toFloat() },
            modifier = Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(4.dp)),
            color = AccentStudyEmerald
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = "Card ${index + 1} of ${cards.size} • ${deck.masteredCount} mastered",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            IconButton(
                onClick = {
                    onShareCard(
                        QuoteCardRequest(
                            text = "Q: ${card.front}\n\nA: ${card.back}",
                            title = deck.subject,
                            subtitle = deck.title
                        )
                    )
                },
                modifier = Modifier.testTag("study_share_card_button")
            ) {
                Icon(
                    imageVector = Icons.Rounded.Share,
                    contentDescription = "Share flashcard as image",
                    tint = AccentStudyEmerald,
                    modifier = Modifier.size(20.dp)
                )
            }
        }

        Surface(
            shape = RoundedCornerShape(26.dp),
            color = if (rotation <= 90f) MaterialTheme.colorScheme.surfaceContainer else AccentStudyEmerald.copy(alpha = 0.14f),
            border = BorderStroke(1.5.dp, AccentStudyEmerald.copy(alpha = 0.45f)),
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .graphicsLayer {
                    rotationY = rotation
                    cameraDistance = 12f * density
                }
                .clip(RoundedCornerShape(26.dp))
                .clickable { flipped = !flipped }
                .testTag("study_flashcard_surface")
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .fillMaxSize()
                    .padding(24.dp)
                    .graphicsLayer { if (rotation > 90f) rotationY = 180f }
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(
                        text = if (rotation <= 90f) "QUESTION" else "ANSWER",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = AccentStudyEmerald
                    )
                    Text(
                        text = if (rotation <= 90f) card.front else card.back,
                        style = MaterialTheme.typography.headlineSmall,
                        textAlign = TextAlign.Center,
                        fontWeight = FontWeight.SemiBold
                    )
                    if (rotation <= 90f && card.hint.isNotBlank()) {
                        Text(
                            text = "Hint: ${card.hint}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center
                        )
                    }
                    Text(
                        text = "Tap card to flip",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            OutlinedButton(
                onClick = {
                    onMarkMastered(card.id, false)
                    if (index < cards.lastIndex) index++ else onDone()
                },
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.weight(1f).height(50.dp)
            ) {
                Text("Review again")
            }
            Button(
                onClick = {
                    onMarkMastered(card.id, true)
                    if (index < cards.lastIndex) index++ else onDone()
                },
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.weight(1f).height(50.dp)
            ) {
                Icon(Icons.Rounded.CheckCircle, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text("Got it!")
            }
        }
    }
}

@Composable
private fun QuizPlayer(
    deck: StudyDeckRecord,
    onFinish: (Int) -> Unit,
    onDone: () -> Unit
) {
    val palette = LocalSuperAiPalette.current
    val questions = deck.questions
    if (questions.isEmpty()) return

    var index by remember(deck.id) { mutableIntStateOf(0) }
    var selectedOpt by remember(deck.id, index) { mutableStateOf<Int?>(null) }
    var score by remember(deck.id) { mutableIntStateOf(0) }
    var finished by remember(deck.id) { mutableStateOf(false) }

    if (finished) {
        Column(
            modifier = Modifier.fillMaxSize().padding(28.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Text(
                text = if (score >= (questions.size * 0.75)) "Awesome work! 🎉" else "Good practice! 💪",
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold
            )
            Spacer(Modifier.height(8.dp))
            Text(
                text = "You scored $score / ${questions.size}",
                style = MaterialTheme.typography.titleLarge,
                color = AccentStudyEmerald,
                fontWeight = FontWeight.Bold
            )
            Spacer(Modifier.height(24.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedButton(
                    onClick = {
                        index = 0; score = 0; selectedOpt = null; finished = false
                    },
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.height(48.dp)
                ) {
                    Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Retake")
                }
                Button(onClick = onDone, shape = RoundedCornerShape(16.dp), modifier = Modifier.height(48.dp)) {
                    Text("Back to Lab")
                }
            }
        }
        return
    }

    val q = questions[index.coerceIn(0, questions.lastIndex)]
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        LinearProgressIndicator(
            progress = { (index + 1).toFloat() / questions.size.toFloat() },
            modifier = Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(4.dp)),
            color = palette.accent
        )
        Text("Question ${index + 1} of ${questions.size} • Score $score", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(q.question, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.SemiBold)

        Spacer(Modifier.height(4.dp))
        q.options.forEachIndexed { idx, optText ->
            val answered = selectedOpt != null
            val isCorrect = idx == q.correctIndex
            val isChosen = idx == selectedOpt
            val borderColor = when {
                !answered -> MaterialTheme.colorScheme.outlineVariant
                isCorrect -> AccentStudyEmerald
                isChosen -> MaterialTheme.colorScheme.error
                else -> MaterialTheme.colorScheme.outlineVariant
            }
            val bgColor = when {
                !answered -> MaterialTheme.colorScheme.surfaceContainer
                isCorrect -> AccentStudyEmerald.copy(alpha = 0.16f)
                isChosen -> MaterialTheme.colorScheme.error.copy(alpha = 0.14f)
                else -> MaterialTheme.colorScheme.surfaceContainerLow
            }
            Surface(
                onClick = {
                    if (!answered) {
                        selectedOpt = idx
                        if (idx == q.correctIndex) score++
                    }
                },
                shape = RoundedCornerShape(16.dp),
                color = bgColor,
                border = BorderStroke(if (answered && (isCorrect || isChosen)) 1.6.dp else 1.dp, borderColor),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = optText,
                    style = MaterialTheme.typography.bodyLarge,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp)
                )
            }
        }

        if (selectedOpt != null && q.explanation.isNotBlank()) {
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = palette.chipTint,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = q.explanation,
                    style = MaterialTheme.typography.bodySmall,
                    modifier = Modifier.padding(12.dp)
                )
            }
        }

        Spacer(Modifier.weight(1f))
        Button(
            onClick = {
                if (index < questions.lastIndex) {
                    index++
                    selectedOpt = null
                } else {
                    onFinish(score)
                    finished = true
                }
            },
            enabled = selectedOpt != null,
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier.fillMaxWidth().height(50.dp)
        ) {
            Text(if (index < questions.lastIndex) "Next question" else "Finish quiz")
        }
    }
}
