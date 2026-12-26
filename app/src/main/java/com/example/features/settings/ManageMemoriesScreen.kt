package com.example.features.settings

import androidx.activity.compose.BackHandler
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Forum
import androidx.compose.material.icons.rounded.Psychology
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.data.MemoryCategory
import com.example.data.MemoryRecord

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ManageMemoriesScreen(
    memories: List<MemoryRecord>,
    onBack: () -> Unit,
    onAddMemory: (MemoryCategory, String) -> Unit,
    onUpdateMemory: (String, MemoryCategory, String) -> Unit,
    onDeleteMemory: (String) -> Unit,
    onClearPersonal: () -> Unit,
    onClearChatRecaps: () -> Unit
) {
    BackHandler(onBack = onBack)

    var selectedTab by remember { mutableIntStateOf(0) } // 0 = About Me, 1 = Chat Memory
    var showEditorDialog by remember { mutableStateOf(false) }
    var editingMemory by remember { mutableStateOf<MemoryRecord?>(null) }
    var draftText by remember { mutableStateOf("") }
    var draftCategory by remember { mutableStateOf(MemoryCategory.ABOUT) }
    var showClearConfirm by remember { mutableStateOf(false) }

    val personalMemories = remember(memories) {
        memories.filter { it.category != MemoryCategory.CHAT_RECAP.id }
    }
    val chatRecaps = remember(memories) {
        memories.filter { it.category == MemoryCategory.CHAT_RECAP.id }
    }

    val groupedPersonal = remember(personalMemories) {
        MemoryCategory.personalEntries.mapNotNull { cat ->
            val items = personalMemories.filter { it.category == cat.id }
            if (items.isEmpty()) null else cat to items
        }
    }

    val activeHasItems = if (selectedTab == 0) personalMemories.isNotEmpty() else chatRecaps.isNotEmpty()

    Scaffold(
        topBar = {
            Column {
                TopAppBar(
                    title = { Text("Saved Memories", fontWeight = FontWeight.SemiBold) },
                    navigationIcon = {
                        IconButton(onClick = onBack, modifier = Modifier.testTag("memories_back_button")) {
                            Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
                        }
                    },
                    actions = {
                        if (activeHasItems) {
                            IconButton(onClick = { showClearConfirm = true }) {
                                Icon(
                                    Icons.Rounded.DeleteSweep,
                                    contentDescription = if (selectedTab == 0) "Clear personal memories" else "Clear chat memory",
                                    tint = MaterialTheme.colorScheme.error
                                )
                            }
                        }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = MaterialTheme.colorScheme.background
                    )
                )
                PrimaryTabRow(
                    selectedTabIndex = selectedTab,
                    containerColor = MaterialTheme.colorScheme.background
                ) {
                    Tab(
                        selected = selectedTab == 0,
                        onClick = { selectedTab = 0 },
                        text = { Text("About Me (${personalMemories.size})", fontWeight = FontWeight.Medium) },
                        modifier = Modifier.testTag("memories_tab_about")
                    )
                    Tab(
                        selected = selectedTab == 1,
                        onClick = { selectedTab = 1 },
                        text = { Text("Chat Memory (${chatRecaps.size})", fontWeight = FontWeight.Medium) },
                        modifier = Modifier.testTag("memories_tab_recaps")
                    )
                }
            }
        },
        floatingActionButton = {
            if (selectedTab == 0) {
                FloatingActionButton(
                    onClick = {
                        editingMemory = null
                        draftText = ""
                        draftCategory = MemoryCategory.ABOUT
                        showEditorDialog = true
                    },
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary,
                    modifier = Modifier
                        .navigationBarsPadding()
                        .testTag("add_memory_fab")
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = "Add personal memory")
                }
            }
        },
        containerColor = MaterialTheme.colorScheme.background
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            if (selectedTab == 0) {
                item {
                    MemoryInfoBanner(
                        icon = Icons.Rounded.Psychology,
                        text = "SuperAI saves personal facts you share (like your age, city, Lebanese study track, or hobbies) so it truly knows you as a friend. Edit or delete anything anytime."
                    )
                }

                if (groupedPersonal.isEmpty()) {
                    item {
                        MemoryEmptyState(
                            emoji = "🧠",
                            title = "No personal facts saved yet",
                            subtitle = "Tell SuperAI a bit about yourself in chat, or tap + to add one right now."
                        )
                    }
                } else {
                    groupedPersonal.forEach { (category, list) ->
                        item(key = "cat_${category.id}") {
                            Text(
                                text = "${category.emoji} ${category.label}",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(top = 8.dp, start = 4.dp)
                            )
                        }
                        items(list, key = { it.id }) { mem ->
                            MemoryItemCard(
                                mem = mem,
                                badgeText = if (mem.source == "manual") "Added by you" else "Learned about you",
                                onEdit = {
                                    editingMemory = mem
                                    draftText = mem.factText
                                    draftCategory = MemoryCategory.fromId(mem.category)
                                    showEditorDialog = true
                                },
                                onDelete = { onDeleteMemory(mem.id) }
                            )
                        }
                    }
                    item { Spacer(Modifier.height(72.dp)) }
                }
            } else {
                item {
                    MemoryInfoBanner(
                        icon = Icons.Rounded.Forum,
                        text = "Every normal chat is automatically summarized here so SuperAI remembers what you talked about across all chats. Deleting a summary won't delete the chat thread itself."
                    )
                }

                if (chatRecaps.isEmpty()) {
                    item {
                        MemoryEmptyState(
                            emoji = "💭",
                            title = "No chat recaps saved yet",
                            subtitle = "Start chatting (outside Temporary Chat) and SuperAI will automatically save a recap of every conversation here."
                        )
                    }
                } else {
                    items(chatRecaps, key = { it.id }) { recap ->
                        MemoryItemCard(
                            mem = recap,
                            badgeText = "Auto-saved chat recap",
                            onEdit = {
                                editingMemory = recap
                                draftText = recap.factText
                                draftCategory = MemoryCategory.CHAT_RECAP
                                showEditorDialog = true
                            },
                            onDelete = { onDeleteMemory(recap.id) }
                        )
                    }
                    item { Spacer(Modifier.height(24.dp)) }
                }
            }
        }
    }

    if (showEditorDialog) {
        val isRecap = draftCategory.isChatRecap
        AlertDialog(
            onDismissRequest = { showEditorDialog = false },
            title = {
                Text(
                    when {
                        isRecap -> "Edit chat memory"
                        editingMemory == null -> "Add personal memory"
                        else -> "Edit memory"
                    }
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    OutlinedTextField(
                        value = draftText,
                        onValueChange = { draftText = it.take(400) },
                        label = { Text(if (isRecap) "Chat summary" else "What should SuperAI remember?") },
                        placeholder = { Text("e.g., I'm 17, living in Sour, studying Terminal SV") },
                        minLines = 2,
                        maxLines = 5,
                        modifier = Modifier.fillMaxWidth()
                    )
                    if (!isRecap) {
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                MemoryCategory.personalEntries.take(2).forEach { cat ->
                                    FilterChip(
                                        selected = draftCategory == cat,
                                        onClick = { draftCategory = cat },
                                        label = { Text("${cat.emoji} ${cat.label}") }
                                    )
                                }
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                MemoryCategory.personalEntries.drop(2).forEach { cat ->
                                    FilterChip(
                                        selected = draftCategory == cat,
                                        onClick = { draftCategory = cat },
                                        label = { Text("${cat.emoji} ${cat.label}") }
                                    )
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        val cleaned = draftText.trim()
                        if (cleaned.isNotEmpty()) {
                            val existing = editingMemory
                            if (existing == null) {
                                onAddMemory(draftCategory, cleaned)
                            } else {
                                onUpdateMemory(existing.id, draftCategory, cleaned)
                            }
                        }
                        showEditorDialog = false
                    }
                ) { Text("Save") }
            },
            dismissButton = {
                TextButton(onClick = { showEditorDialog = false }) { Text("Cancel") }
            }
        )
    }

    if (showClearConfirm) {
        val isRecapTab = selectedTab == 1
        AlertDialog(
            onDismissRequest = { showClearConfirm = false },
            title = { Text(if (isRecapTab) "Clear chat memory?" else "Clear personal memories?") },
            text = {
                Text(
                    if (isRecapTab) "SuperAI will remove all saved conversation summaries. Your actual chat history won't be deleted."
                    else "SuperAI will forget all saved facts about you. Your chats and chat recaps won't be deleted."
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        if (isRecapTab) onClearChatRecaps() else onClearPersonal()
                        showClearConfirm = false
                    }
                ) { Text("Clear", color = MaterialTheme.colorScheme.error) }
            },
            dismissButton = {
                TextButton(onClick = { showClearConfirm = false }) { Text("Cancel") }
            }
        )
    }
}

@Composable
private fun MemoryInfoBanner(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    text: String
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                icon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.secondary
            )
            Text(
                text = text,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun MemoryEmptyState(emoji: String, title: String, subtitle: String) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 56.dp, horizontal = 24.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(emoji, style = MaterialTheme.typography.displaySmall)
            Spacer(Modifier.height(10.dp))
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )
        }
    }
}

@Composable
private fun MemoryItemCard(
    mem: MemoryRecord,
    badgeText: String,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable(onClick = onEdit)
                .padding(start = 16.dp, end = 4.dp, top = 12.dp, bottom = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = mem.factText,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onBackground
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    text = badgeText,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            IconButton(onClick = onEdit) {
                Icon(
                    Icons.Rounded.Edit,
                    contentDescription = "Edit memory",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(18.dp)
                )
            }
            IconButton(onClick = onDelete) {
                Icon(
                    Icons.Rounded.Delete,
                    contentDescription = "Delete memory",
                    tint = MaterialTheme.colorScheme.error,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}
