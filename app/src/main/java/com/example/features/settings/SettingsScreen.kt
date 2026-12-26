package com.example.features.settings

import androidx.activity.compose.BackHandler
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.AutoStories
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.DeleteForever
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.data.UserSettings
import com.example.ui.theme.AccentStudyEmerald
import com.example.ui.theme.LocalSuperAiPalette
import com.example.util.ShareUtils

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun SettingsScreen(
    settings: UserSettings,
    memoriesCount: Int,
    chatRecapsCount: Int = 0,
    userDisplayName: String,
    userEmail: String,
    userPhotoUrl: String?,
    isGuestMode: Boolean = false,
    onBack: () -> Unit,
    onOpenCustomization: () -> Unit = {},
    onOpenMemories: () -> Unit,
    onSaveSocials: (String, String, String, String) -> Unit,
    onClearAllChats: () -> Unit,
    onSwitchToGoogle: () -> Unit = {},
    onDeleteGuestData: () -> Unit = {},
    onSignOut: () -> Unit
) {
    BackHandler(onBack = onBack)
    val context = LocalContext.current
    val activePalette = LocalSuperAiPalette.current

    var showSocialsDialog by remember { mutableStateOf(false) }
    var showClearChatsConfirm by remember { mutableStateOf(false) }
    var showGuestExitConfirm by remember { mutableStateOf(false) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text("Settings", fontWeight = FontWeight.Bold)
                        Text(
                            text = "Account, customization & privacy",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                },
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("settings_back_button")) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background
                )
            )
        },
        containerColor = MaterialTheme.colorScheme.background
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp)
        ) {
            // 1. ACCOUNT
            item {
                SettingsSectionHeader("Account")
                SettingsGroupCard {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        if (!userPhotoUrl.isNullOrBlank()) {
                            AsyncImage(
                                model = userPhotoUrl,
                                contentDescription = "Profile avatar",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .size(48.dp)
                                    .clip(CircleShape)
                            )
                        } else {
                            Box(
                                modifier = Modifier
                                    .size(48.dp)
                                    .clip(CircleShape)
                                    .background(activePalette.accentBrush),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = userDisplayName.firstOrNull()?.uppercase() ?: "U",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = Color.White,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    text = userDisplayName.ifBlank { "SuperAI Friend" },
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = activePalette.chipTint
                                ) {
                                    Text(
                                        text = if (isGuestMode) "Guest" else "Synced",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = activePalette.accent,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                                    )
                                }
                            }
                            Text(
                                text = userEmail.ifBlank { "Signed in with Google" },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    if (isGuestMode) {
                        SettingsRow(
                            icon = Icons.Rounded.Person,
                            title = "Continue with Google",
                            subtitle = "Sign in to sync chats & memories across devices",
                            showChevron = true,
                            onClick = onSwitchToGoogle
                        )
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                        SettingsRow(
                            icon = Icons.AutoMirrored.Rounded.Logout,
                            title = "Leave guest mode",
                            subtitle = "Return to sign-in screen or reset guest data",
                            destructive = true,
                            onClick = { showGuestExitConfirm = true }
                        )
                    } else {
                        SettingsRow(
                            icon = Icons.AutoMirrored.Rounded.Logout,
                            title = "Sign out",
                            subtitle = "Disconnect from this device",
                            destructive = true,
                            onClick = onSignOut
                        )
                    }
                }
            }

            // 2. CUSTOMIZATION (DEDICATED SECTION ENTRY)
            item {
                SettingsSectionHeader("Customization")
                Surface(
                    shape = RoundedCornerShape(22.dp),
                    color = MaterialTheme.colorScheme.surfaceContainer.copy(alpha = 0.94f),
                    border = BorderStroke(1.2.dp, activePalette.accent.copy(alpha = 0.30f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("settings_open_customization")
                        .clip(RoundedCornerShape(22.dp))
                        .clickable(onClick = onOpenCustomization)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(46.dp)
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(activePalette.accentBrush),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Palette,
                                    contentDescription = null,
                                    tint = Color.White,
                                    modifier = Modifier.size(23.dp)
                                )
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Customize SuperAI",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = "Theme, bubbles, personality, voice & defaults",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Icon(
                                imageVector = Icons.Rounded.ChevronRight,
                                contentDescription = "Open customization",
                                tint = activePalette.accent
                            )
                        }

                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            SummaryPill("${settings.themePalette.emoji} ${settings.themePalette.label}")
                            SummaryPill(settings.bubbleStyle.label)
                            SummaryPill("${settings.personalityStyle.emoji} ${settings.personalityStyle.label}")
                            SummaryPill(settings.voiceStyle.label.substringBefore(" ("))
                        }
                    }
                }
            }

            // 3. MEMORY
            item {
                SettingsSectionHeader("Memory")
                SettingsGroupCard {
                    SettingsRow(
                        icon = Icons.Rounded.AutoStories,
                        title = "Manage memories",
                        subtitle = if (memoriesCount == 0 && chatRecapsCount == 0) {
                            "No memories saved yet"
                        } else {
                            "$memoriesCount about you • $chatRecapsCount chat recaps"
                        },
                        iconTint = AccentStudyEmerald,
                        showChevron = true,
                        testTag = "settings_open_memories",
                        onClick = onOpenMemories
                    )
                }
            }

            // 4. CONNECTED SOCIALS
            item {
                SettingsSectionHeader("Connected Socials")
                SettingsGroupCard {
                    val linkedCount = listOf(
                        settings.instagramHandle,
                        settings.tiktokHandle,
                        settings.xHandle,
                        settings.whatsappNumber
                    ).count { it.isNotBlank() }
                    SettingsRow(
                        icon = Icons.Rounded.Share,
                        title = "Manage social handles",
                        subtitle = if (linkedCount == 0) "Add Instagram, TikTok, X, or WhatsApp"
                        else "$linkedCount connected • tap to edit",
                        showChevron = true,
                        onClick = { showSocialsDialog = true }
                    )
                    if (settings.instagramHandle.isNotBlank()) {
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                        SettingsRow(
                            icon = Icons.AutoMirrored.Rounded.OpenInNew,
                            title = "Instagram",
                            subtitle = "@${settings.instagramHandle}",
                            onClick = { ShareUtils.openSocialProfile(context, "https://instagram.com/${settings.instagramHandle}") }
                        )
                    }
                    if (settings.tiktokHandle.isNotBlank()) {
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                        SettingsRow(
                            icon = Icons.AutoMirrored.Rounded.OpenInNew,
                            title = "TikTok",
                            subtitle = "@${settings.tiktokHandle}",
                            onClick = { ShareUtils.openSocialProfile(context, "https://tiktok.com/@${settings.tiktokHandle}") }
                        )
                    }
                    if (settings.xHandle.isNotBlank()) {
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                        SettingsRow(
                            icon = Icons.AutoMirrored.Rounded.OpenInNew,
                            title = "X",
                            subtitle = "@${settings.xHandle}",
                            onClick = { ShareUtils.openSocialProfile(context, "https://x.com/${settings.xHandle}") }
                        )
                    }
                    if (settings.whatsappNumber.isNotBlank()) {
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                        SettingsRow(
                            icon = Icons.AutoMirrored.Rounded.OpenInNew,
                            title = "WhatsApp",
                            subtitle = settings.whatsappNumber,
                            onClick = {
                                val digits = settings.whatsappNumber.filter { it.isDigit() }
                                ShareUtils.openSocialProfile(context, "https://wa.me/$digits")
                            }
                        )
                    }
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    Text(
                        text = "Tip: Share any reply or fixed photo directly to your apps anytime. Automatic background posting requires separate developer OAuth credentials.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(14.dp)
                    )
                }
            }

            // 5. DATA & PRIVACY
            item {
                SettingsSectionHeader("Data & Privacy")
                SettingsGroupCard {
                    SettingsRow(
                        icon = Icons.Rounded.DeleteForever,
                        title = "Clear all chats",
                        subtitle = if (isGuestMode) "Delete all chats saved on this phone"
                        else "Delete all synced conversation history",
                        destructive = true,
                        onClick = { showClearChatsConfirm = true }
                    )
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    Text(
                        text = "Temporary chats are never saved to history or memory. Fiqh rulings follow Grand Ayatollah Sayyed Ali Khamenei; for rare nuanced questions check leader.ir.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(14.dp)
                    )
                }
                Spacer(Modifier.height(10.dp))
                Text(
                    text = "SuperAI v1.0 • Native Android App",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(start = 8.dp, bottom = 24.dp)
                )
            }
        }
    }

    if (showSocialsDialog) {
        var ig by remember(settings.instagramHandle) { mutableStateOf(settings.instagramHandle) }
        var tt by remember(settings.tiktokHandle) { mutableStateOf(settings.tiktokHandle) }
        var xh by remember(settings.xHandle) { mutableStateOf(settings.xHandle) }
        var wa by remember(settings.whatsappNumber) { mutableStateOf(settings.whatsappNumber) }
        AlertDialog(
            onDismissRequest = { showSocialsDialog = false },
            title = { Text("Connected Socials") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = ig,
                        onValueChange = { ig = it.take(60) },
                        label = { Text("Instagram (@username)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = tt,
                        onValueChange = { tt = it.take(60) },
                        label = { Text("TikTok (@username)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = xh,
                        onValueChange = { xh = it.take(60) },
                        label = { Text("X (@username)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = wa,
                        onValueChange = { wa = it.take(30) },
                        label = { Text("WhatsApp (+961...)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        onSaveSocials(ig, tt, xh, wa)
                        showSocialsDialog = false
                    }
                ) { Text("Save") }
            },
            dismissButton = {
                TextButton(onClick = { showSocialsDialog = false }) { Text("Cancel") }
            }
        )
    }
    if (showClearChatsConfirm) {
        AlertDialog(
            onDismissRequest = { showClearChatsConfirm = false },
            title = { Text("Clear all chats?") },
            text = {
                Text(
                    if (isGuestMode) "This deletes every conversation saved on this phone. Your saved memories stay intact."
                    else "This deletes every conversation synced to your account. Your saved memories stay intact."
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        onClearAllChats()
                        showClearChatsConfirm = false
                    }
                ) { Text("Clear all", color = MaterialTheme.colorScheme.error) }
            },
            dismissButton = {
                TextButton(onClick = { showClearChatsConfirm = false }) { Text("Cancel") }
            }
        )
    }
    if (showGuestExitConfirm) {
        AlertDialog(
            onDismissRequest = { showGuestExitConfirm = false },
            title = { Text("Leave guest mode?") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        "Your guest chats and memories stay on this phone as long as SuperAI is installed, or you can delete them now. Uninstalling the app also removes guest data.",
                        style = MaterialTheme.typography.bodyMedium
                    )
                    TextButton(
                        onClick = {
                            showGuestExitConfirm = false
                            onDeleteGuestData()
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Delete guest data & exit", color = MaterialTheme.colorScheme.error)
                    }
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        showGuestExitConfirm = false
                        onSignOut()
                    }
                ) { Text("Keep & exit") }
            },
            dismissButton = {
                TextButton(onClick = { showGuestExitConfirm = false }) { Text("Cancel") }
            }
        )
    }
}

@Composable
private fun SummaryPill(label: String) {
    val activePalette = LocalSuperAiPalette.current
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = activePalette.chipTint
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = activePalette.accent,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
        )
    }
}
