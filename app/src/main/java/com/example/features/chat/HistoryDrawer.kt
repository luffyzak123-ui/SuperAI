package com.example.features.chat

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Alarm
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.EditNote
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.data.ChatFolder
import com.example.data.ChatMode
import com.example.data.ConversationRecord
import com.example.ui.theme.LocalSuperAiPalette
import java.util.Calendar

private const val FILTER_PINNED = "__pinned__"

@Composable
fun HistoryDrawerContent(
    conversations: List<ConversationRecord>,
    activeConversationId: String?,
    searchQuery: String,
    activeFolderFilter: String? = null,
    messageSearchHits: Map<String, String> = emptyMap(),
    userDisplayName: String,
    userEmail: String,
    userPhotoUrl: String?,
    onSearchChange: (String) -> Unit,
    onFolderFilterChange: (String?) -> Unit = {},
    onNewChat: () -> Unit,
    onStartTemporaryChat: () -> Unit,
    onStartModeChat: (ChatMode) -> Unit,
    onSelectConversation: (String) -> Unit,
    onRenameConversation: (String, String) -> Unit,
    onDeleteConversation: (String) -> Unit,
    onTogglePinConversation: (String, Boolean) -> Unit = { _, _ -> },
    onMoveToFolder: (String, ChatFolder) -> Unit = { _, _ -> },
    onExportConversation: (String) -> Unit = {},
    onOpenStudyLab: () -> Unit = {},
    onOpenFavorites: () -> Unit = {},
    onOpenReminders: () -> Unit = {},
    onOpenSettings: () -> Unit
) {
    val palette = LocalSuperAiPalette.current
    var renameTarget by remember { mutableStateOf<ConversationRecord?>(null) }
    var renameText by remember { mutableStateOf("") }
    var deleteTarget by remember { mutableStateOf<ConversationRecord?>(null) }
    var folderTarget by remember { mutableStateOf<ConversationRecord?>(null) }

    val grouped = remember(conversations, searchQuery, activeFolderFilter, messageSearchHits) {
        val q = searchQuery.trim().lowercase()
        val byFolder = when (activeFolderFilter) {
            null -> conversations
            FILTER_PINNED -> conversations.filter { it.isPinned }
            else -> conversations.filter { it.folder == activeFolderFilter }
        }
        val filtered = if (q.isEmpty()) byFolder else byFolder.filter {
            it.title.lowercase().contains(q) ||
                it.lastMessagePreview.lowercase().contains(q) ||
                ChatFolder.fromId(it.folder).label.lowercase().contains(q) ||
                messageSearchHits.containsKey(it.id)
        }
        groupConversationsByDate(filtered)
    }

    ModalDrawerSheet(
        drawerContainerColor = MaterialTheme.colorScheme.surfaceContainerLow,
        modifier = Modifier
            .width(316.dp)
            .fillMaxHeight()
    ) {
        Column(
            modifier = Modifier
                .fillMaxHeight()
                .statusBarsPadding()
                .navigationBarsPadding()
        ) {
            // Search & New Chat row
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = onSearchChange,
                    placeholder = { Text("Search chats & messages", style = MaterialTheme.typography.bodyMedium) },
                    leadingIcon = {
                        Icon(
                            Icons.Rounded.Search,
                            contentDescription = "Search chats",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(20.dp)
                        )
                    },
                    trailingIcon = {
                        if (searchQuery.isNotEmpty()) {
                            IconButton(onClick = { onSearchChange("") }) {
                                Icon(
                                    Icons.Rounded.Close,
                                    contentDescription = "Clear search",
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(24.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = MaterialTheme.colorScheme.outline,
                        unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant,
                        focusedContainerColor = MaterialTheme.colorScheme.surfaceContainer,
                        unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainer
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("drawer_search_input")
                )

                IconButton(
                    onClick = onNewChat,
                    modifier = Modifier.testTag("drawer_new_chat_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.EditNote,
                        contentDescription = "New chat",
                        tint = MaterialTheme.colorScheme.onBackground
                    )
                }
            }

            // Quick shortcuts
            Column(
                modifier = Modifier.padding(horizontal = 10.dp),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                DrawerShortcutItem(
                    icon = Icons.Rounded.AutoAwesome,
                    label = "SuperAI Friend",
                    onClick = { onStartModeChat(ChatMode.GENERAL) }
                )
                DrawerShortcutItem(
                    icon = Icons.Rounded.School,
                    label = "Study Lab (Quizzes)",
                    onClick = onOpenStudyLab
                )
                DrawerShortcutItem(
                    icon = Icons.Rounded.Star,
                    label = "Favorites",
                    onClick = onOpenFavorites
                )
                DrawerShortcutItem(
                    icon = Icons.Rounded.Alarm,
                    label = "Reminders & Check-Ins",
                    onClick = onOpenReminders
                )
                DrawerShortcutItem(
                    icon = Icons.Rounded.VisibilityOff,
                    label = "Temporary Chat",
                    onClick = onStartTemporaryChat
                )
            }

            HorizontalDivider(
                color = MaterialTheme.colorScheme.outlineVariant,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
            )

            // Folder filter chips
            LazyRow(
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                item(key = "filter_all") {
                    val selected = activeFolderFilter == null
                    FilterChip(
                        selected = selected,
                        onClick = { onFolderFilterChange(null) },
                        label = { Text("All") },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = palette.chipTint,
                            selectedLabelColor = palette.accent
                        ),
                        modifier = Modifier.testTag("drawer_folder_all")
                    )
                }
                item(key = "filter_pinned") {
                    val selected = activeFolderFilter == FILTER_PINNED
                    FilterChip(
                        selected = selected,
                        onClick = { onFolderFilterChange(if (selected) null else FILTER_PINNED) },
                        label = { Text("📌 Pinned") },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = palette.chipTint,
                            selectedLabelColor = palette.accent
                        ),
                        modifier = Modifier.testTag("drawer_folder_pinned")
                    )
                }
                items(ChatFolder.entries, key = { it.id }) { folder ->
                    val selected = activeFolderFilter == folder.id
                    FilterChip(
                        selected = selected,
                        onClick = { onFolderFilterChange(if (selected) null else folder.id) },
                        label = { Text("${folder.emoji} ${folder.label}") },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = palette.chipTint,
                            selectedLabelColor = palette.accent
                        ),
                        modifier = Modifier.testTag("drawer_folder_${folder.id}")
                    )
                }
            }

            // Date-grouped conversations list
            LazyColumn(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                if (grouped.isEmpty()) {
                    item {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 28.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = when {
                                    searchQuery.isNotBlank() -> "No matching chats or messages."
                                    activeFolderFilter != null -> "No chats in this folder yet."
                                    else -> "No chats yet — say hi! 😊"
                                },
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                } else {
                    grouped.forEach { (sectionTitle, itemsList) ->
                        item(key = "header_$sectionTitle") {
                            Text(
                                text = sectionTitle,
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.padding(start = 12.dp, top = 12.dp, bottom = 6.dp)
                            )
                        }
                        items(itemsList, key = { it.id }) { conv ->
                            ConversationDrawerItem(
                                conv = conv,
                                selected = conv.id == activeConversationId,
                                matchSnippet = if (searchQuery.trim().length >= 2) messageSearchHits[conv.id] else null,
                                onSelect = { onSelectConversation(conv.id) },
                                onRequestPin = { onTogglePinConversation(conv.id, !conv.isPinned) },
                                onRequestMoveFolder = { folderTarget = conv },
                                onRequestExport = { onExportConversation(conv.id) },
                                onRequestRename = {
                                    renameTarget = conv
                                    renameText = conv.title
                                },
                                onRequestDelete = { deleteTarget = conv }
                            )
                        }
                    }
                }
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

            // Bottom User Profile + Settings Entry
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(onClick = onOpenSettings)
                    .padding(horizontal = 16.dp, vertical = 14.dp)
                    .testTag("drawer_settings_button"),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                if (!userPhotoUrl.isNullOrBlank()) {
                    AsyncImage(
                        model = userPhotoUrl,
                        contentDescription = "Profile photo",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .size(38.dp)
                            .clip(CircleShape)
                    )
                } else {
                    Box(
                        modifier = Modifier
                            .size(38.dp)
                            .clip(CircleShape)
                            .background(palette.accentBrush),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = userDisplayName.firstOrNull()?.uppercase() ?: "U",
                            style = MaterialTheme.typography.titleSmall,
                            color = Color.White,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = userDisplayName.ifBlank { "SuperAI User" },
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onBackground,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (userEmail.isNotBlank()) {
                        Text(
                            text = userEmail,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                Icon(
                    imageVector = Icons.Rounded.Settings,
                    contentDescription = "Open settings",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(20.dp)
                )
            }
        }
    }

    // Move to Folder dialog
    folderTarget?.let { target ->
        AlertDialog(
            onDismissRequest = { folderTarget = null },
            title = { Text("Move to folder") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    ChatFolder.entries.forEach { folder ->
                        val isCurrent = target.folder == folder.id
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(if (isCurrent) palette.chipTint else Color.Transparent)
                                .clickable {
                                    onMoveToFolder(target.id, folder)
                                    folderTarget = null
                                }
                                .padding(horizontal = 12.dp, vertical = 12.dp)
                                .testTag("drawer_move_to_${folder.id}"),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Text(folder.emoji)
                            Text(
                                text = folder.label,
                                fontWeight = if (isCurrent) FontWeight.Bold else FontWeight.Normal,
                                color = if (isCurrent) palette.accent else MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { folderTarget = null }) { Text("Close") }
            }
        )
    }

    // Rename Dialog
    renameTarget?.let { target ->
        AlertDialog(
            onDismissRequest = { renameTarget = null },
            title = { Text("Rename chat") },
            text = {
                OutlinedTextField(
                    value = renameText,
                    onValueChange = { renameText = it.take(120) },
                    singleLine = true,
                    placeholder = { Text("Chat title") },
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        if (renameText.isNotBlank()) {
                            onRenameConversation(target.id, renameText.trim())
                        }
                        renameTarget = null
                    }
                ) { Text("Save") }
            },
            dismissButton = {
                TextButton(onClick = { renameTarget = null }) { Text("Cancel") }
            }
        )
    }

    // Delete Confirmation Dialog
    deleteTarget?.let { target ->
        AlertDialog(
            onDismissRequest = { deleteTarget = null },
            title = { Text("Delete chat?") },
            text = { Text("This removes \"${target.title}\" and all its messages permanently.") },
            confirmButton = {
                TextButton(
                    onClick = {
                        onDeleteConversation(target.id)
                        deleteTarget = null
                    }
                ) {
                    Text("Delete", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { deleteTarget = null }) { Text("Cancel") }
            }
        )
    }
}

@Composable
private fun DrawerShortcutItem(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    onClick: () -> Unit
) {
    val palette = LocalSuperAiPalette.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = palette.accent,
            modifier = Modifier.size(20.dp)
        )
        Text(
            text = label,
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.onBackground
        )
    }
}

@Composable
private fun ConversationDrawerItem(
    conv: ConversationRecord,
    selected: Boolean,
    matchSnippet: String?,
    onSelect: () -> Unit,
    onRequestPin: () -> Unit,
    onRequestMoveFolder: () -> Unit,
    onRequestExport: () -> Unit,
    onRequestRename: () -> Unit,
    onRequestDelete: () -> Unit
) {
    var menuExpanded by remember { mutableStateOf(false) }

    val palette = LocalSuperAiPalette.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(
                if (selected) palette.chipTint
                else Color.Transparent
            )
            .clickable(onClick = onSelect)
            .padding(start = 12.dp, end = 2.dp, top = 4.dp, bottom = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (conv.isPinned) {
            Icon(
                imageVector = Icons.Rounded.PushPin,
                contentDescription = "Pinned",
                tint = palette.accent,
                modifier = Modifier.padding(end = 6.dp).size(14.dp)
            )
        } else if (selected) {
            Box(
                modifier = Modifier
                    .padding(end = 8.dp)
                    .size(7.dp)
                    .clip(CircleShape)
                    .background(palette.accentBrush)
            )
        }
        Column(
            modifier = Modifier
                .weight(1f)
                .padding(vertical = 6.dp)
        ) {
            Text(
                text = conv.title,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                color = if (selected) MaterialTheme.colorScheme.onBackground else MaterialTheme.colorScheme.onBackground.copy(alpha = 0.88f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (!matchSnippet.isNullOrBlank()) {
                Text(
                    text = matchSnippet,
                    style = MaterialTheme.typography.labelSmall,
                    color = palette.accent,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
        Box {
            IconButton(onClick = { menuExpanded = true }) {
                Icon(
                    imageVector = Icons.Rounded.MoreVert,
                    contentDescription = "Chat options",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(18.dp)
                )
            }
            DropdownMenu(
                expanded = menuExpanded,
                onDismissRequest = { menuExpanded = false }
            ) {
                DropdownMenuItem(
                    text = { Text(if (conv.isPinned) "Unpin" else "Pin to top") },
                    leadingIcon = { Icon(Icons.Rounded.PushPin, contentDescription = null) },
                    onClick = {
                        menuExpanded = false
                        onRequestPin()
                    }
                )
                DropdownMenuItem(
                    text = { Text("Move to folder") },
                    leadingIcon = { Icon(Icons.Rounded.Folder, contentDescription = null) },
                    onClick = {
                        menuExpanded = false
                        onRequestMoveFolder()
                    }
                )
                DropdownMenuItem(
                    text = { Text("Export chat") },
                    leadingIcon = { Icon(Icons.Rounded.Share, contentDescription = null) },
                    onClick = {
                        menuExpanded = false
                        onRequestExport()
                    }
                )
                DropdownMenuItem(
                    text = { Text("Rename") },
                    leadingIcon = { Icon(Icons.Rounded.Edit, contentDescription = null) },
                    onClick = {
                        menuExpanded = false
                        onRequestRename()
                    }
                )
                DropdownMenuItem(
                    text = { Text("Delete", color = MaterialTheme.colorScheme.error) },
                    leadingIcon = {
                        Icon(
                            Icons.Rounded.Delete,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.error
                        )
                    },
                    onClick = {
                        menuExpanded = false
                        onRequestDelete()
                    }
                )
            }
        }
    }
}

private fun groupConversationsByDate(
    list: List<ConversationRecord>
): List<Pair<String, List<ConversationRecord>>> {
    val startOfToday = Calendar.getInstance().apply {
        set(Calendar.HOUR_OF_DAY, 0)
        set(Calendar.MINUTE, 0)
        set(Calendar.SECOND, 0)
        set(Calendar.MILLISECOND, 0)
    }.timeInMillis
    val startOfYesterday = startOfToday - 24L * 60 * 60 * 1000
    val startOf7Days = startOfToday - 7L * 24 * 60 * 60 * 1000

    val pinned = mutableListOf<ConversationRecord>()
    val today = mutableListOf<ConversationRecord>()
    val yesterday = mutableListOf<ConversationRecord>()
    val week = mutableListOf<ConversationRecord>()
    val older = mutableListOf<ConversationRecord>()

    list.forEach { conv ->
        if (conv.isPinned) {
            pinned.add(conv)
            return@forEach
        }
        val ts = conv.updatedAt?.toDate()?.time ?: conv.createdAt?.toDate()?.time ?: System.currentTimeMillis()
        when {
            ts >= startOfToday -> today.add(conv)
            ts >= startOfYesterday -> yesterday.add(conv)
            ts >= startOf7Days -> week.add(conv)
            else -> older.add(conv)
        }
    }

    return buildList {
        if (pinned.isNotEmpty()) add("Pinned" to pinned)
        if (today.isNotEmpty()) add("Today" to today)
        if (yesterday.isNotEmpty()) add("Yesterday" to yesterday)
        if (week.isNotEmpty()) add("Previous 7 Days" to week)
        if (older.isNotEmpty()) add("Older" to older)
    }
}
