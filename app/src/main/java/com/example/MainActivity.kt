package com.example

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Bundle
import android.util.Log
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.isImeVisible
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ChatBubble
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.Newspaper
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material.icons.outlined.Newspaper
import androidx.compose.material.icons.outlined.Timer
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SmallFloatingActionButton
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDrawerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import androidx.credentials.CredentialManager
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.data.AiService
import com.example.data.ChatDataStore
import com.example.data.ChatMode
import com.example.data.ChatRepository
import com.example.data.FocusHabitStore
import com.example.data.GuestMigrationService
import com.example.data.GuestMigrationState
import com.example.data.GuestSessionManager
import com.example.data.LocalGuestChatRepository
import com.example.data.NewsBriefingStore
import com.example.data.QuoteCardRequest
import com.example.data.RemindersManager
import com.example.data.SettingsPreferences
import com.example.data.StudyLabStore
import com.example.data.UserSettings
import com.example.data.configureAppCheck
import com.example.features.auth.AuthScreen
import com.example.features.auth.attemptAutoSignIn
import com.example.features.auth.onGoogleSignInClicked
import com.example.features.auth.safeCreateCredentialManager
import com.example.features.auth.signOutUser
import com.example.features.chat.AnimatedChatBackdrop
import com.example.features.chat.AssistantMessageBlock
import com.example.features.chat.AttachOptionsSheet
import com.example.features.chat.ChatComposerBar
import com.example.features.chat.ChatTopBar
import com.example.features.chat.ChatViewModel
import com.example.features.chat.EmojiPickerSheet
import com.example.features.chat.EmptyChatHome
import com.example.features.chat.HistoryDrawerContent
import com.example.features.chat.QuoteCardSheet
import com.example.features.chat.ThemePickerSheet
import com.example.features.chat.UserMessageBubble
import com.example.features.focus.FocusHabitsScreen
import com.example.features.news.NewsBriefingScreen
import com.example.features.photo.FullPhotoEditorOverlay
import com.example.features.photo.PhotoRepairEngine
import com.example.features.reminders.RemindersScreen
import com.example.features.settings.CustomizationScreen
import com.example.features.settings.FavoritesScreen
import com.example.features.settings.ManageMemoriesScreen
import com.example.features.settings.SettingsScreen
import com.example.features.study.StudyLabScreen
import com.example.features.tools.ToolsHubScreen
import com.example.features.voice.VoiceChatController
import com.example.features.voice.VoiceChatOverlay
import com.example.features.voice.VoicePhase
import com.example.ui.theme.LocalSuperAiPalette
import com.example.ui.theme.SuperAiTheme
import com.example.util.DocumentReader
import com.example.util.FollowUpSuggester
import com.example.util.ShareUtils
import androidx.compose.ui.graphics.Color
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import kotlinx.coroutines.launch
import java.io.File

private enum class AppScreen {
    CHAT,
    NEWS,
    TOOLS,
    FOCUS,
    SETTINGS,
    CUSTOMIZATION,
    MEMORIES,
    STUDY_LAB,
    FAVORITES,
    REMINDERS
}

private val PRIMARY_TAB_SCREENS = setOf(AppScreen.CHAT, AppScreen.NEWS, AppScreen.TOOLS, AppScreen.FOCUS)

private data class LaunchRequest(
    val action: String,
    val prompt: String? = null,
    val id: Long = System.nanoTime()
)

class MainActivity : ComponentActivity() {
    private val pendingLaunchRequest = mutableStateOf<LaunchRequest?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // CRITICAL: Initialize App Check with launch intent before setContent / ViewModels
        configureAppCheck(this, intent)
        enableEdgeToEdge()
        captureLaunchIntent(intent)

        setContent {
            val context = applicationContext
            val prefs = remember(context) { SettingsPreferences(context) }
            val userSettings by prefs.settingsFlow.collectAsStateWithLifecycle(initialValue = UserSettings())
            val launchRequest by pendingLaunchRequest

            SuperAiTheme(
                themeMode = userSettings.themeMode,
                themePalette = userSettings.themePalette,
                textScale = userSettings.textScale
            ) {
                Surface(modifier = Modifier.fillMaxSize()) {
                    SuperAiRoot(
                        prefs = prefs,
                        launchRequest = launchRequest,
                        onLaunchRequestHandled = { pendingLaunchRequest.value = null }
                    )
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        captureLaunchIntent(intent)
    }

    private fun captureLaunchIntent(intent: Intent?) {
        val action = intent?.getStringExtra(EXTRA_LAUNCH_ACTION) ?: return
        val prompt = intent.getStringExtra(EXTRA_LAUNCH_PROMPT)
        pendingLaunchRequest.value = LaunchRequest(action = action, prompt = prompt)
        intent.removeExtra(EXTRA_LAUNCH_ACTION)
        intent.removeExtra(EXTRA_LAUNCH_PROMPT)
    }

    companion object {
        const val EXTRA_LAUNCH_ACTION = "extra_launch_action"
        const val EXTRA_LAUNCH_PROMPT = "extra_launch_prompt"
    }
}

@Composable
private fun StartupFallbackScreen(
    message: String,
    onRetry: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(28.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Text(
            text = "SuperAI couldn't finish loading",
            style = MaterialTheme.typography.titleLarge,
            color = MaterialTheme.colorScheme.onBackground
        )
        Text(
            text = message,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(top = 8.dp, bottom = 20.dp)
        )
        Button(onClick = onRetry) {
            Text("Retry")
        }
    }
}

@Composable
private fun SuperAiRoot(
    prefs: SettingsPreferences,
    launchRequest: LaunchRequest?,
    onLaunchRequestHandled: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { safeCreateCredentialManager(context) }

    var retryTick by remember { mutableStateOf(0) }
    val firebaseAuth = remember(retryTick) {
        runCatching { Firebase.auth }
            .onFailure { Log.e("SuperAI", "FirebaseAuth init failed", it) }
            .getOrNull()
    }

    var currentUser by remember(firebaseAuth) { mutableStateOf(firebaseAuth?.currentUser) }
    var activeGuestId by remember(context) {
        mutableStateOf(
            if (firebaseAuth?.currentUser == null && GuestSessionManager.isGuestActive(context)) {
                GuestSessionManager.getOrCreateGuestId(context)
            } else null
        )
    }
    var checkedAutoSignIn by remember { mutableStateOf(false) }
    var migrationState by remember { mutableStateOf<GuestMigrationState>(GuestMigrationState.Idle) }
    var dismissedMigrationForUid by remember { mutableStateOf<String?>(null) }

    if (firebaseAuth != null) {
        DisposableEffect(firebaseAuth) {
            val listener = FirebaseAuth.AuthStateListener { auth ->
                val signedInUser = auth.currentUser
                currentUser = signedInUser
                if (signedInUser != null) {
                    activeGuestId = null
                    GuestSessionManager.setGuestInactive(context)
                }
            }
            firebaseAuth.addAuthStateListener(listener)
            onDispose { firebaseAuth.removeAuthStateListener(listener) }
        }
    }

    LaunchedEffect(firebaseAuth, activeGuestId) {
        if (!checkedAutoSignIn && activeGuestId == null && firebaseAuth != null) {
            checkedAutoSignIn = true
            attemptAutoSignIn(
                context = context,
                credentialManager = credentialManager,
                scope = scope,
                onAuthSuccess = {
                    currentUser = firebaseAuth.currentUser
                    activeGuestId = null
                    GuestSessionManager.setGuestInactive(context)
                },
                onUnauthenticated = { /* Stay on AuthScreen */ }
            )
        }
    }

    val user = currentUser
    val guestId = activeGuestId

    // Offer to merge local guest chats & memories when signing into Google
    LaunchedEffect(user?.uid) {
        val uid = user?.uid ?: return@LaunchedEffect
        if (dismissedMigrationForUid == uid) return@LaunchedEffect
        if (migrationState is GuestMigrationState.Idle) {
            val snapshot = GuestMigrationService.loadPendingSnapshot(context)
            if (snapshot != null && snapshot.hasData) {
                migrationState = GuestMigrationState.Confirming(snapshot)
            }
        }
    }

    when {
        user != null -> {
            key(user.uid, retryTick) {
                SuperAiWorkspace(
                    uid = user.uid,
                    displayName = user.displayName.orEmpty(),
                    email = user.email.orEmpty(),
                    photoUrl = user.photoUrl?.toString(),
                    isGuestMode = false,
                    prefs = prefs,
                    credentialManager = credentialManager,
                    launchRequest = launchRequest,
                    onLaunchRequestHandled = onLaunchRequestHandled,
                    onRetryInit = { retryTick++ },
                    onExitGuest = {},
                    onWipeGuestAndExit = {},
                    onSwitchToGoogleSuccess = {}
                )
            }
        }
        guestId != null -> {
            key(guestId, retryTick) {
                SuperAiWorkspace(
                    uid = guestId,
                    displayName = "Guest",
                    email = "Saved on this phone only",
                    photoUrl = null,
                    isGuestMode = true,
                    prefs = prefs,
                    credentialManager = credentialManager,
                    launchRequest = launchRequest,
                    onLaunchRequestHandled = onLaunchRequestHandled,
                    onRetryInit = { retryTick++ },
                    onExitGuest = {
                        GuestSessionManager.setGuestInactive(context)
                        activeGuestId = null
                    },
                    onWipeGuestAndExit = {
                        GuestSessionManager.wipeAllGuestData(context)
                        activeGuestId = null
                    },
                    onSwitchToGoogleSuccess = {
                        GuestSessionManager.setGuestInactive(context)
                        activeGuestId = null
                        currentUser = firebaseAuth?.currentUser
                    }
                )
            }
        }
        else -> {
            AuthScreen(
                onAuthSuccess = {
                    GuestSessionManager.setGuestInactive(context)
                    activeGuestId = null
                    currentUser = firebaseAuth?.currentUser
                },
                onContinueAsGuest = {
                    activeGuestId = GuestSessionManager.getOrCreateGuestId(context)
                }
            )
        }
    }

    if (user != null) {
        GuestMigrationDialog(
            state = migrationState,
            onImport = { snapshot ->
                scope.launch {
                    val total = (snapshot.conversations.size +
                        snapshot.messagesByConversation.values.sumOf { it.size } +
                        snapshot.memories.size).coerceAtLeast(1)
                    migrationState = GuestMigrationState.Importing(0, total)
                    val targetRepo = runCatching { ChatRepository(context.applicationContext) }.getOrNull()
                    if (targetRepo == null) {
                        migrationState = GuestMigrationState.Error(
                            "Could not connect to cloud storage right now.",
                            snapshot
                        )
                        return@launch
                    }
                    GuestMigrationService.importIntoCloud(
                        snapshot = snapshot,
                        targetRepo = targetRepo,
                        onProgress = { done, t ->
                            migrationState = GuestMigrationState.Importing(done, t)
                        }
                    ).onSuccess { (chats, mems) ->
                        GuestSessionManager.wipeAllGuestData(context)
                        dismissedMigrationForUid = user.uid
                        migrationState = GuestMigrationState.Completed(chats, mems)
                    }.onFailure { err ->
                        migrationState = GuestMigrationState.Error(
                            err.localizedMessage ?: "Import stopped before finishing. Your local guest data is still safe.",
                            snapshot
                        )
                    }
                }
            },
            onStartFresh = {
                GuestSessionManager.wipeAllGuestData(context)
                dismissedMigrationForUid = user.uid
                migrationState = GuestMigrationState.Idle
            },
            onKeepLocal = {
                dismissedMigrationForUid = user.uid
                migrationState = GuestMigrationState.Idle
            },
            onDone = {
                migrationState = GuestMigrationState.Idle
            }
        )
    }
}

@Composable
private fun GuestMigrationDialog(
    state: GuestMigrationState,
    onImport: (com.example.data.GuestMigrationSnapshot) -> Unit,
    onStartFresh: () -> Unit,
    onKeepLocal: () -> Unit,
    onDone: () -> Unit
) {
    when (state) {
        GuestMigrationState.Idle -> Unit
        is GuestMigrationState.Confirming -> {
            val chats = state.snapshot.conversations.size
            val mems = state.snapshot.memories.size
            AlertDialog(
                onDismissRequest = onKeepLocal,
                title = { Text("Import guest chats?") },
                text = {
                    Text(
                        "You have $chats saved chat${if (chats == 1) "" else "s"} and $mems memor${if (mems == 1) "y" else "ies"} on this phone. Would you like to sync them into your Google account?"
                    )
                },
                confirmButton = {
                    Button(onClick = { onImport(state.snapshot) }) {
                        Text("Import & Sync")
                    }
                },
                dismissButton = {
                    Column(horizontalAlignment = Alignment.End) {
                        TextButton(onClick = onKeepLocal) {
                            Text("Keep on device")
                        }
                        TextButton(onClick = onStartFresh) {
                            Text("Start Fresh", color = MaterialTheme.colorScheme.error)
                        }
                    }
                }
            )
        }
        is GuestMigrationState.Importing -> {
            val progress = if (state.total > 0) (state.done.toFloat() / state.total.toFloat()).coerceIn(0f, 1f) else 0f
            AlertDialog(
                onDismissRequest = {},
                title = { Text("Syncing to Google…") },
                text = {
                    Column {
                        Text("Moving your guest chats and memories safely (${state.done}/${state.total}).")
                        Spacer(Modifier.height(12.dp))
                        LinearProgressIndicator(progress = { progress }, modifier = Modifier.fillMaxWidth())
                    }
                },
                confirmButton = {}
            )
        }
        is GuestMigrationState.Completed -> {
            AlertDialog(
                onDismissRequest = onDone,
                title = { Text("All synced!") },
                text = {
                    Text(
                        "Imported ${state.chatsImported} chat${if (state.chatsImported == 1) "" else "s"} and ${state.memoriesImported} memor${if (state.memoriesImported == 1) "y" else "ies"} into your Google account."
                    )
                },
                confirmButton = {
                    Button(onClick = onDone) { Text("Done") }
                }
            )
        }
        is GuestMigrationState.Error -> {
            AlertDialog(
                onDismissRequest = onKeepLocal,
                title = { Text("Couldn't finish import") },
                text = { Text(state.message) },
                confirmButton = {
                    Button(onClick = { onImport(state.snapshot) }) { Text("Retry") }
                },
                dismissButton = {
                    TextButton(onClick = onKeepLocal) { Text("Keep on device") }
                }
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun SuperAiWorkspace(
    uid: String,
    displayName: String,
    email: String,
    photoUrl: String?,
    isGuestMode: Boolean,
    prefs: SettingsPreferences,
    credentialManager: CredentialManager?,
    launchRequest: LaunchRequest?,
    onLaunchRequestHandled: () -> Unit,
    onRetryInit: () -> Unit,
    onExitGuest: () -> Unit,
    onWipeGuestAndExit: () -> Unit,
    onSwitchToGoogleSuccess: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    val repositoryResult = remember(uid, isGuestMode) {
        runCatching<ChatDataStore> {
            if (isGuestMode) {
                LocalGuestChatRepository(context.applicationContext, uid)
            } else {
                ChatRepository(context.applicationContext)
            }
        }.onFailure { Log.e("SuperAI", "Repository init failed", it) }
    }
    val repository = repositoryResult.getOrNull()
    if (repository == null) {
        StartupFallbackScreen(
            message = repositoryResult.exceptionOrNull()?.localizedMessage
                ?: "Unable to initialize storage. Tap Retry to reload.",
            onRetry = onRetryInit
        )
        return
    }

    val viewModel: ChatViewModel = viewModel(
        key = uid,
        factory = viewModelFactory {
            initializer {
                ChatViewModel(
                    repository = repository,
                    aiService = AiService(),
                    prefs = prefs
                )
            }
        }
    )

    val voiceController = remember(uid) {
        VoiceChatController(context.applicationContext, viewModel.aiService, scope)
    }
    DisposableEffect(voiceController) {
        onDispose { voiceController.release() }
    }

    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val conversations by viewModel.conversations.collectAsStateWithLifecycle()
    val memories by viewModel.memories.collectAsStateWithLifecycle()
    val activeConvId by viewModel.activeConversationId.collectAsStateWithLifecycle()
    val messages by viewModel.messages.collectAsStateWithLifecycle()
    val isTemp by viewModel.isTemporaryMode.collectAsStateWithLifecycle()
    val chatMode by viewModel.chatMode.collectAsStateWithLifecycle()
    val modelPreset by viewModel.modelPreset.collectAsStateWithLifecycle()
    val searchQuery by viewModel.searchQuery.collectAsStateWithLifecycle()
    val composerText by viewModel.composerText.collectAsStateWithLifecycle()
    val attachments by viewModel.pendingAttachments.collectAsStateWithLifecycle()
    val isGenerating by viewModel.isGenerating.collectAsStateWithLifecycle()
    val snackbarMsg by viewModel.snackbarMessage.collectAsStateWithLifecycle()
    val editingPhotoSession by viewModel.editingPhotoSession.collectAsStateWithLifecycle()
    val forcePhotoFix by viewModel.forcePhotoFixNext.collectAsStateWithLifecycle()

    val studyLabStore = remember(uid) { StudyLabStore(context.applicationContext, uid) }
    val studyDecks by studyLabStore.decks.collectAsStateWithLifecycle()
    val newsBriefingStore = remember(context) { NewsBriefingStore(context.applicationContext) }
    val focusHabitStore = remember(uid) { FocusHabitStore(context.applicationContext, uid) }
    val activeFolderFilter by viewModel.activeFolderFilter.collectAsStateWithLifecycle()
    val messageSearchHits by viewModel.messageSearchHits.collectAsStateWithLifecycle()
    val favorites by viewModel.favorites.collectAsStateWithLifecycle()
    val pendingDocument by viewModel.pendingDocument.collectAsStateWithLifecycle()
    var reminders by remember { mutableStateOf(RemindersManager.loadAll(context)) }
    var isGeneratingStudyDeck by remember { mutableStateOf(false) }
    var prefillStudyTopic by remember { mutableStateOf("") }
    var quoteCardRequest by remember { mutableStateOf<QuoteCardRequest?>(null) }

    val voicePhase by voiceController.phase.collectAsStateWithLifecycle()
    val partialTranscript by voiceController.partialText.collectAsStateWithLifecycle()
    val speakingMsgId by voiceController.speakingMessageId.collectAsStateWithLifecycle()
    val voiceStatusNote by voiceController.statusNote.collectAsStateWithLifecycle()

    var currentScreen by remember { mutableStateOf(AppScreen.CHAT) }
    var showAttachSheet by remember { mutableStateOf(false) }
    var showEmojiSheet by remember { mutableStateOf(false) }
    var showThemeSheet by remember { mutableStateOf(false) }
    var showVoiceOverlay by remember { mutableStateOf(false) }
    var isDictationMode by remember { mutableStateOf(false) }
    var pendingCameraUri by remember { mutableStateOf<Uri?>(null) }

    val drawerState = rememberDrawerState(DrawerValue.Closed)
    val listState = rememberLazyListState()
    val showJumpToBottom by remember { derivedStateOf { listState.canScrollForward } }
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(snackbarMsg) {
        snackbarMsg?.let {
            snackbarHostState.showSnackbar(it)
            viewModel.consumeSnackbar()
        }
    }

    LaunchedEffect(messages.size, messages.lastOrNull()?.text?.length) {
        if (messages.isNotEmpty()) {
            if (messages.lastOrNull()?.streaming == true) {
                listState.scrollToItem(messages.lastIndex)
            } else {
                listState.animateScrollToItem(messages.lastIndex)
            }
        }
    }

    // Zero-permission Android Photo Picker
    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val bmp = PhotoRepairEngine.loadAndScaleBitmap(context, uri)
                if (bmp != null) viewModel.addAttachment(bmp)
                else viewModel.showToast("Couldn't open that photo.")
            }
        }
    }

    // Zero-permission SAF Document Picker (PDF & study notes)
    val docPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                DocumentReader.loadDocument(context, uri)
                    .onSuccess { doc ->
                        viewModel.setPendingDocument(doc)
                        viewModel.showToast("Attached ${doc.displayName}")
                    }
                    .onFailure { err ->
                        viewModel.showToast(err.localizedMessage ?: "Couldn't open that file.")
                    }
            }
        }
    }

    // Camera capture via FileProvider
    val cameraLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicture()
    ) { success ->
        val uri = pendingCameraUri
        if (success && uri != null) {
            scope.launch {
                val bmp = PhotoRepairEngine.loadAndScaleBitmap(context, uri)
                if (bmp != null) viewModel.addAttachment(bmp)
            }
        }
    }

    fun launchCameraCapture() {
        try {
            val dir = File(context.cacheDir, "captures").apply { mkdirs() }
            val file = File(dir, "capture_${System.currentTimeMillis()}.jpg")
            val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
            pendingCameraUri = uri
            cameraLauncher.launch(uri)
        } catch (e: Exception) {
            Log.e("SuperAI", "Unable to launch camera", e)
            viewModel.showToast("Couldn't open the camera right now.")
        }
    }

    val cameraPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) launchCameraCapture()
        else viewModel.showToast("Camera permission denied. You can still pick from Photos!")
    }

    fun startVoiceTurn() {
        voiceController.startVoiceChatTurn(
            autoLoop = settings.autoListenVoice,
            onUserFinishedSpeaking = { spoken ->
                voiceController.setThinking()
                viewModel.sendMessage(
                    overrideText = spoken,
                    isVoiceTurn = true,
                    onVoiceReplyReady = { reply ->
                        if (showVoiceOverlay) {
                            voiceController.speakReply(
                                text = reply,
                                voiceStyle = settings.voiceStyle,
                                speechSpeed = settings.speechSpeed,
                                continueVoiceLoop = settings.autoListenVoice,
                                onLoopNextTurn = {
                                    if (showVoiceOverlay) startVoiceTurn()
                                }
                            )
                        }
                    }
                )
            }
        )
    }

    val micPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (!granted) {
            viewModel.showToast("Microphone permission is needed for voice.")
            return@rememberLauncherForActivityResult
        }
        if (isDictationMode) {
            voiceController.startDictation(
                onResult = { viewModel.appendDictatedText(it) },
                onError = { viewModel.showToast(it) }
            )
        } else {
            showVoiceOverlay = true
            startVoiceTurn()
        }
    }

    fun requestCamera() {
        if (ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED) {
            launchCameraCapture()
        } else {
            cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
        }
    }

    fun requestDictation() {
        isDictationMode = true
        if (voicePhase == VoicePhase.LISTENING) {
            voiceController.stopListening()
            return
        }
        if (ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED) {
            voiceController.startDictation(
                onResult = { viewModel.appendDictatedText(it) },
                onError = { viewModel.showToast(it) }
            )
        } else {
            micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
        }
    }

    fun openVoiceChat() {
        isDictationMode = false
        if (ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED) {
            showVoiceOverlay = true
            startVoiceTurn()
        } else {
            micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
        }
    }

    // Handle widget & reminder deep-links
    LaunchedEffect(launchRequest?.id) {
        val req = launchRequest ?: return@LaunchedEffect
        onLaunchRequestHandled()
        when (req.action) {
            "voice" -> {
                currentScreen = AppScreen.CHAT
                openVoiceChat()
            }
            "photo_fix" -> {
                currentScreen = AppScreen.CHAT
                viewModel.setForcePhotoFixNext(true)
                photoPickerLauncher.launch(
                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                )
            }
            "study" -> {
                currentScreen = AppScreen.STUDY_LAB
            }
            "checkin", "chat" -> {
                currentScreen = AppScreen.CHAT
                if (!req.prompt.isNullOrBlank()) {
                    viewModel.updateComposerText(req.prompt)
                }
            }
        }
    }

    when (currentScreen) {
        AppScreen.SETTINGS -> {
            val personalCount = remember(memories) {
                memories.count { it.category != com.example.data.MemoryCategory.CHAT_RECAP.id }
            }
            val recapsCount = remember(memories) {
                memories.count { it.category == com.example.data.MemoryCategory.CHAT_RECAP.id }
            }
            SettingsScreen(
                settings = settings,
                memoriesCount = personalCount,
                chatRecapsCount = recapsCount,
                userDisplayName = displayName,
                userEmail = email,
                userPhotoUrl = photoUrl,
                isGuestMode = isGuestMode,
                onBack = { currentScreen = AppScreen.CHAT },
                onOpenCustomization = { currentScreen = AppScreen.CUSTOMIZATION },
                onOpenMemories = { currentScreen = AppScreen.MEMORIES },
                onSaveSocials = { ig, tt, xh, wa ->
                    viewModel.saveSocialLinks(ig, tt, xh, wa)
                },
                onClearAllChats = { viewModel.clearAllChats() },
                onSwitchToGoogle = {
                    onGoogleSignInClicked(
                        context = context,
                        credentialManager = credentialManager,
                        scope = scope,
                        onAuthSuccess = {
                            voiceController.release()
                            viewModel.cleanupListeners()
                            onSwitchToGoogleSuccess()
                        },
                        onAuthError = { msg -> viewModel.showToast(msg) }
                    )
                },
                onDeleteGuestData = {
                    voiceController.release()
                    viewModel.cleanupListeners()
                    onWipeGuestAndExit()
                },
                onSignOut = {
                    voiceController.release()
                    viewModel.cleanupListeners()
                    if (isGuestMode) {
                        onExitGuest()
                    } else {
                        signOutUser(credentialManager, scope)
                    }
                }
            )
        }

        AppScreen.CUSTOMIZATION -> {
            CustomizationScreen(
                settings = settings,
                onBack = { currentScreen = AppScreen.SETTINGS },
                onThemeChange = { viewModel.updateThemeMode(it) },
                onThemePaletteChange = { viewModel.updateThemePalette(it) },
                onBubbleStyleChange = { viewModel.updateBubbleStyle(it) },
                onAmbientEffectsChange = { viewModel.updateAmbientEffects(it) },
                onShowTimestampsChange = { viewModel.updateShowTimestamps(it) },
                onHapticsEnabledChange = { viewModel.updateHapticsEnabled(it) },
                onTextScaleChange = { viewModel.updateTextScale(it) },
                onMemoryEnabledChange = { viewModel.updateMemoryEnabled(it) },
                onAutoSaveChatRecapsChange = { viewModel.updateAutoSaveChatRecaps(it) },
                onPersonalityChange = { viewModel.updatePersonalityStyle(it) },
                onReplyLengthChange = { viewModel.updateReplyLength(it) },
                onDefaultModelChange = { viewModel.updateDefaultModelPreset(it) },
                onDefaultChatModeChange = { viewModel.updateDefaultChatMode(it) },
                onAutoReadRepliesChange = { viewModel.updateAutoReadReplies(it) },
                onSavePersonalization = { nick, extra, track, lang, emoji ->
                    viewModel.savePersonalization(nick, extra, track, lang, emoji)
                },
                onSaveVoiceSettings = { style, speed, auto ->
                    viewModel.saveVoiceSettings(style, speed, auto)
                },
                onPreviewVoice = { style, speed ->
                    voiceController.speakReply(
                        text = "Hey! I'm ready to hang out, study with you, or fix your photos anytime!",
                        voiceStyle = style,
                        speechSpeed = speed,
                        messageId = "preview"
                    )
                },
                onResetSettings = { viewModel.resetSettingsToDefaults() }
            )
        }

        AppScreen.MEMORIES -> {
            ManageMemoriesScreen(
                memories = memories,
                onBack = { currentScreen = AppScreen.SETTINGS },
                onAddMemory = { cat, fact -> viewModel.addMemory(cat, fact) },
                onUpdateMemory = { id, cat, fact -> viewModel.updateMemory(id, cat, fact) },
                onDeleteMemory = { id -> viewModel.deleteMemory(id) },
                onClearPersonal = { viewModel.clearPersonalMemories() },
                onClearChatRecaps = { viewModel.clearChatRecaps() }
            )
        }

        AppScreen.STUDY_LAB -> {
            StudyLabScreen(
                decks = studyDecks,
                track = settings.lebaneseTrack,
                isGenerating = isGeneratingStudyDeck,
                prefillTopic = prefillStudyTopic,
                onBack = {
                    prefillStudyTopic = ""
                    currentScreen = AppScreen.CHAT
                },
                onGenerateDeck = { topic, subject, type, count ->
                    if (!isGeneratingStudyDeck) {
                        isGeneratingStudyDeck = true
                        scope.launch {
                            runCatching {
                                viewModel.aiService.generateStudyDeck(
                                    topic = topic,
                                    subject = subject,
                                    track = settings.lebaneseTrack,
                                    type = type,
                                    itemCount = count,
                                    sourceDocument = pendingDocument
                                )
                            }.onSuccess { deck ->
                                studyLabStore.saveDeck(deck)
                                prefillStudyTopic = ""
                                viewModel.showToast("Ready! Created \"${deck.title}\"")
                            }.onFailure { err ->
                                viewModel.showToast(err.localizedMessage ?: "Couldn't generate that deck right now.")
                            }
                            isGeneratingStudyDeck = false
                        }
                    }
                },
                onMarkCardMastered = { deckId, cardId, mastered ->
                    scope.launch { studyLabStore.setFlashcardMastered(deckId, cardId, mastered) }
                },
                onRecordQuizScore = { deckId, score ->
                    scope.launch { studyLabStore.recordQuizResult(deckId, score) }
                },
                onDeleteDeck = { deckId ->
                    scope.launch { studyLabStore.deleteDeck(deckId) }
                },
                onShareCard = { req -> quoteCardRequest = req }
            )
        }

        AppScreen.FAVORITES -> {
            FavoritesScreen(
                favorites = favorites,
                onBack = { currentScreen = AppScreen.CHAT },
                onOpenConversation = { convId ->
                    viewModel.selectConversation(convId)
                    currentScreen = AppScreen.CHAT
                },
                onRemoveFavorite = { item -> viewModel.removeFavorite(item) },
                onToast = { msg -> viewModel.showToast(msg) }
            )
        }

        AppScreen.REMINDERS -> {
            RemindersScreen(
                reminders = reminders,
                onBack = { currentScreen = AppScreen.CHAT },
                onSaveReminder = { rec ->
                    reminders = RemindersManager.upsertReminder(context, rec)
                },
                onToggleReminder = { id, enabled ->
                    reminders = RemindersManager.toggleReminder(context, id, enabled)
                },
                onDeleteReminder = { id ->
                    reminders = RemindersManager.deleteReminder(context, id)
                },
                onToast = { msg -> viewModel.showToast(msg) }
            )
        }

        AppScreen.CHAT, AppScreen.NEWS, AppScreen.TOOLS, AppScreen.FOCUS -> {
            val isImeOpen = WindowInsets.isImeVisible
            val showPrimaryNav = currentScreen in PRIMARY_TAB_SCREENS &&
                !isImeOpen &&
                !showVoiceOverlay &&
                editingPhotoSession == null

            BackHandler(enabled = drawerState.isOpen && !showVoiceOverlay && editingPhotoSession == null) {
                scope.launch { drawerState.close() }
            }
            BackHandler(enabled = !drawerState.isOpen && currentScreen != AppScreen.CHAT && !showVoiceOverlay && editingPhotoSession == null) {
                currentScreen = AppScreen.CHAT
            }

            ModalNavigationDrawer(
                drawerState = drawerState,
                drawerContent = {
                    HistoryDrawerContent(
                        conversations = conversations,
                        activeConversationId = activeConvId,
                        searchQuery = searchQuery,
                        activeFolderFilter = activeFolderFilter,
                        messageSearchHits = messageSearchHits,
                        userDisplayName = displayName,
                        userEmail = email,
                        userPhotoUrl = photoUrl,
                        onSearchChange = { viewModel.setSearchQuery(it) },
                        onFolderFilterChange = { viewModel.setFolderFilter(it) },
                        onNewChat = {
                            currentScreen = AppScreen.CHAT
                            viewModel.startNewChat()
                            scope.launch { drawerState.close() }
                        },
                        onStartTemporaryChat = {
                            currentScreen = AppScreen.CHAT
                            viewModel.startNewChat(temporary = true)
                            scope.launch { drawerState.close() }
                        },
                        onStartModeChat = { mode ->
                            currentScreen = AppScreen.CHAT
                            viewModel.startNewChat(mode = mode)
                            scope.launch { drawerState.close() }
                        },
                        onSelectConversation = { id ->
                            currentScreen = AppScreen.CHAT
                            viewModel.selectConversation(id)
                            scope.launch { drawerState.close() }
                        },
                        onRenameConversation = { id, title -> viewModel.renameConversation(id, title) },
                        onDeleteConversation = { id -> viewModel.deleteConversation(id) },
                        onTogglePinConversation = { id, pinned -> viewModel.togglePinConversation(id, pinned) },
                        onMoveToFolder = { id, folder -> viewModel.moveConversationToFolder(id, folder) },
                        onExportConversation = { id ->
                            scope.launch {
                                val md = viewModel.exportConversationMarkdownAsync(id)
                                ShareUtils.shareText(context, md)
                            }
                        },
                        onOpenStudyLab = {
                            scope.launch { drawerState.close() }
                            currentScreen = AppScreen.STUDY_LAB
                        },
                        onOpenFavorites = {
                            scope.launch { drawerState.close() }
                            currentScreen = AppScreen.FAVORITES
                        },
                        onOpenReminders = {
                            scope.launch { drawerState.close() }
                            currentScreen = AppScreen.REMINDERS
                        },
                        onOpenSettings = {
                            scope.launch { drawerState.close() }
                            currentScreen = AppScreen.SETTINGS
                        }
                    )
                }
            ) {
                BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                    val useRail = maxWidth >= 600.dp

                    Row(modifier = Modifier.fillMaxSize()) {
                        if (useRail && showPrimaryNav) {
                            SuperAiNavRail(
                                currentScreen = currentScreen,
                                onSelectScreen = { currentScreen = it }
                            )
                        }

                        Column(modifier = Modifier.weight(1f).fillMaxHeight()) {
                            Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                                if (settings.ambientEffectsEnabled) {
                                    AnimatedChatBackdrop(
                                        isActive = isGenerating || voicePhase != VoicePhase.IDLE
                                    )
                                }
                                when (currentScreen) {
                                    AppScreen.NEWS -> {
                                        Box(modifier = Modifier.fillMaxSize().statusBarsPadding()) {
                                            NewsBriefingScreen(
                                                briefingStore = newsBriefingStore,
                                                aiService = viewModel.aiService,
                                                onOpenDrawer = { scope.launch { drawerState.open() } },
                                                onAskSuperAi = { headlinePrompt ->
                                                    currentScreen = AppScreen.CHAT
                                                    viewModel.startNewChat(mode = ChatMode.GENERAL)
                                                    viewModel.sendMessage(overrideText = headlinePrompt)
                                                }
                                            )
                                        }
                                    }
                                    AppScreen.TOOLS -> {
                                        Box(modifier = Modifier.fillMaxSize().statusBarsPadding()) {
                                            ToolsHubScreen(
                                                aiService = viewModel.aiService,
                                                socialHandle = settings.instagramHandle,
                                                onOpenDrawer = { scope.launch { drawerState.open() } },
                                                onSendToChat = { generated ->
                                                    viewModel.updateComposerText(generated)
                                                    currentScreen = AppScreen.CHAT
                                                },
                                                onShareAsCard = { req -> quoteCardRequest = req }
                                            )
                                        }
                                    }
                                    AppScreen.FOCUS -> {
                                        Box(modifier = Modifier.fillMaxSize().statusBarsPadding()) {
                                            FocusHabitsScreen(
                                                focusStore = focusHabitStore,
                                                onOpenDrawer = { scope.launch { drawerState.open() } },
                                                onOpenStudyLab = { currentScreen = AppScreen.STUDY_LAB }
                                            )
                                        }
                                    }
                                    else -> {
                                        Scaffold(
                                            containerColor = if (settings.ambientEffectsEnabled) Color.Transparent else MaterialTheme.colorScheme.background,
                                            snackbarHost = { SnackbarHost(snackbarHostState) },
                                            topBar = {
                                                Box(modifier = Modifier.statusBarsPadding()) {
                                                    ChatTopBar(
                                                        modelPreset = modelPreset,
                                                        chatMode = chatMode,
                                                        isTemporaryMode = isTemp,
                                                        onOpenDrawer = { scope.launch { drawerState.open() } },
                                                        onSelectModel = { viewModel.setModelPreset(it) },
                                                        onSelectMode = { viewModel.setChatMode(it) },
                                                        onToggleTemporary = { viewModel.toggleTemporaryMode() },
                                                        onOpenThemePicker = { showThemeSheet = true },
                                                        onNewChat = { viewModel.startNewChat() }
                                                    )
                                                }
                                            },
                                            bottomBar = {
                                                ChatComposerBar(
                                                    text = composerText,
                                                    attachments = attachments,
                                                    pendingDocument = pendingDocument,
                                                    isGenerating = isGenerating,
                                                    isListeningDictation = isDictationMode && voicePhase == VoicePhase.LISTENING,
                                                    forcePhotoFixNext = forcePhotoFix,
                                                    hapticsEnabled = settings.hapticsEnabled,
                                                    applyNavBarPadding = useRail || !showPrimaryNav,
                                                    onTextChange = { viewModel.updateComposerText(it) },
                                                    onRemoveAttachment = { viewModel.removeAttachment(it) },
                                                    onRemoveDocument = { viewModel.clearPendingDocument() },
                                                    onQuickDocAction = { prompt -> viewModel.sendMessage(overrideText = prompt) },
                                                    onClearPhotoFixFlag = { viewModel.setForcePhotoFixNext(false) },
                                                    onOpenAttachSheet = { showAttachSheet = true },
                                                    onOpenEmojiSheet = { showEmojiSheet = true },
                                                    onToggleDictation = { requestDictation() },
                                                    onStartVoiceChat = { openVoiceChat() },
                                                    onSend = {
                                                        viewModel.sendMessage(
                                                            onAutoReadReply = { msgId, replyText ->
                                                                voiceController.speakReply(
                                                                    text = replyText,
                                                                    voiceStyle = settings.voiceStyle,
                                                                    speechSpeed = settings.speechSpeed,
                                                                    messageId = msgId
                                                                )
                                                            }
                                                        )
                                                    },
                                                    onStop = { viewModel.stopGeneration() }
                                                )
                                            }
                                        ) { innerPadding ->
                                            Box(
                                                modifier = Modifier
                                                    .fillMaxSize()
                                                    .padding(innerPadding),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Column(
                                                    modifier = Modifier
                                                        .widthIn(max = 720.dp)
                                                        .fillMaxSize()
                                                ) {
                                                    if (messages.isEmpty()) {
                                                        Box(
                                                            modifier = Modifier
                                                                .weight(1f)
                                                                .fillMaxWidth(),
                                                            contentAlignment = Alignment.Center
                                                        ) {
                                                            EmptyChatHome(
                                                                nickname = settings.nickname.ifBlank { displayName.substringBefore(" ") },
                                                                isTemporaryMode = isTemp,
                                                                chatMode = chatMode,
                                                                trackLabel = settings.lebaneseTrack.label,
                                                                onSelectMode = { viewModel.setChatMode(it) },
                                                                onQuickPrompt = { prompt, mode ->
                                                                    viewModel.setChatMode(mode)
                                                                    viewModel.sendMessage(overrideText = prompt)
                                                                },
                                                                onQuickPhotoFix = {
                                                                    viewModel.setForcePhotoFixNext(true)
                                                                    photoPickerLauncher.launch(
                                                                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                                                    )
                                                                },
                                                                onStartVoiceChat = { openVoiceChat() }
                                                            )
                                                        }
                                                    } else {
                                                        val lastUserPrompt = remember(messages) {
                                                            messages.lastOrNull { it.role == "user" }?.text.orEmpty()
                                                        }
                                                        Box(
                                                            modifier = Modifier
                                                                .weight(1f)
                                                                .fillMaxWidth()
                                                        ) {
                                                            LazyColumn(
                                                                state = listState,
                                                                contentPadding = PaddingValues(top = 10.dp, bottom = 20.dp),
                                                                modifier = Modifier.fillMaxSize()
                                                            ) {
                                                                itemsIndexed(messages, key = { _, m -> m.id }) { idx, msg ->
                                                                    if (msg.role == "user") {
                                                                        UserMessageBubble(
                                                                            msg = msg,
                                                                            bubbleStyle = settings.bubbleStyle,
                                                                            showTimestamp = settings.showTimestamps,
                                                                            onEditMessage = { edited -> viewModel.editAndResendMessage(msg.id, edited) }
                                                                        )
                                                                    } else {
                                                                        val isLastAssistant = idx == messages.indexOfLast { it.role == "assistant" }
                                                                        val followUps = if (isLastAssistant && !msg.streaming && msg.error == null && msg.text.isNotBlank()) {
                                                                            remember(msg.id, msg.text.length, lastUserPrompt) {
                                                                                FollowUpSuggester.suggest(
                                                                                    lastUserPrompt = lastUserPrompt,
                                                                                    lastAssistantReply = msg.text,
                                                                                    mode = chatMode,
                                                                                    hasDocument = pendingDocument != null
                                                                                )
                                                                            }
                                                                        } else emptyList()
                                                                        AssistantMessageBlock(
                                                                            msg = msg,
                                                                            isSpeaking = speakingMsgId == msg.id,
                                                                            isLastAssistant = isLastAssistant,
                                                                            bubbleStyle = settings.bubbleStyle,
                                                                            showTimestamp = settings.showTimestamps,
                                                                            hapticsEnabled = settings.hapticsEnabled,
                                                                            onReadAloud = {
                                                                                voiceController.speakReply(
                                                                                    text = msg.text,
                                                                                    voiceStyle = settings.voiceStyle,
                                                                                    speechSpeed = settings.speechSpeed,
                                                                                    messageId = msg.id
                                                                                )
                                                                            },
                                                                            onRegenerate = { viewModel.regenerateLastReply() },
                                                                            onFeedback = { fb -> viewModel.toggleMessageFeedback(msg.id, fb) },
                                                                            onBookmark = { viewModel.toggleBookmarkMessage(msg) },
                                                                            onOpenMemories = { currentScreen = AppScreen.MEMORIES },
                                                                            onOpenPhotoEditor = { session -> viewModel.openPhotoEditor(session) },
                                                                            onSaveMessage = { m -> viewModel.showToast(m) },
                                                                            onCreateQuoteCard = {
                                                                                quoteCardRequest = QuoteCardRequest(
                                                                                    text = msg.text,
                                                                                    title = chatMode.label,
                                                                                    subtitle = "Saved from SuperAI"
                                                                                )
                                                                            },
                                                                            followUpSuggestions = followUps,
                                                                            onSelectFollowUp = { chip -> viewModel.sendMessage(overrideText = chip) }
                                                                        )
                                                                    }
                                                                }
                                                            }

                                                            // Jump-to-bottom button when scrolled up
                                                            androidx.compose.animation.AnimatedVisibility(
                                                                visible = showJumpToBottom,
                                                                enter = fadeIn(),
                                                                exit = fadeOut(),
                                                                modifier = Modifier
                                                                    .align(Alignment.BottomCenter)
                                                                    .padding(bottom = 12.dp)
                                                            ) {
                                                                val palette = LocalSuperAiPalette.current
                                                                SmallFloatingActionButton(
                                                                    onClick = {
                                                                        scope.launch {
                                                                            if (messages.isNotEmpty()) {
                                                                                listState.animateScrollToItem(messages.lastIndex)
                                                                            }
                                                                        }
                                                                    },
                                                                    shape = CircleShape,
                                                                    containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                                                                    contentColor = palette.accent,
                                                                    modifier = Modifier.testTag("chat_jump_bottom_button")
                                                                ) {
                                                                    Icon(
                                                                        imageVector = Icons.Default.KeyboardArrowDown,
                                                                        contentDescription = "Jump to latest message"
                                                                    )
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

                            if (!useRail && showPrimaryNav) {
                                SuperAiBottomBar(
                                    currentScreen = currentScreen,
                                    onSelectScreen = { currentScreen = it }
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    quoteCardRequest?.let { req ->
        QuoteCardSheet(
            request = req,
            onDismiss = { quoteCardRequest = null }
        )
    }

    if (showAttachSheet) {
        AttachOptionsSheet(
            onDismiss = { showAttachSheet = false },
            onPickCamera = { requestCamera() },
            onPickGallery = {
                photoPickerLauncher.launch(
                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                )
            },
            onFixPhotoPick = {
                viewModel.setForcePhotoFixNext(true)
                photoPickerLauncher.launch(
                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                )
            },
            onStudyPhotoPick = {
                viewModel.setChatMode(ChatMode.STUDY)
                photoPickerLauncher.launch(
                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                )
            },
            onPickDocument = {
                docPickerLauncher.launch(arrayOf("application/pdf", "text/plain", "text/markdown"))
            }
        )
    }

    if (showEmojiSheet) {
        EmojiPickerSheet(
            onSelectEmoji = { emoji -> viewModel.updateComposerText(composerText + emoji) },
            onDismiss = { showEmojiSheet = false }
        )
    }

    if (showThemeSheet) {
        val activePalette = LocalSuperAiPalette.current
        ThemePickerSheet(
            currentPalette = settings.themePalette,
            currentMode = settings.themeMode,
            isDarkNow = activePalette.isDark,
            onSelectPalette = { viewModel.updateThemePalette(it) },
            onSelectMode = { viewModel.updateThemeMode(it) },
            onDismiss = { showThemeSheet = false }
        )
    }

    AnimatedVisibility(visible = showVoiceOverlay, enter = fadeIn(), exit = fadeOut()) {
        BackHandler {
            showVoiceOverlay = false
            voiceController.stopListening()
            voiceController.stopSpeaking()
        }
        val lastReply = messages.lastOrNull { it.role == "assistant" }?.text.orEmpty()
        VoiceChatOverlay(
            phase = voicePhase,
            partialTranscript = partialTranscript,
            lastAssistantLine = lastReply,
            statusNote = voiceStatusNote,
            selectedVoice = settings.voiceStyle,
            onSelectVoice = { style ->
                viewModel.saveVoiceSettings(style, settings.speechSpeed, settings.autoListenVoice)
            },
            onTapOrb = {
                if (voicePhase == VoicePhase.SPEAKING) {
                    voiceController.stopSpeaking()
                    startVoiceTurn()
                } else {
                    startVoiceTurn()
                }
            },
            onToggleMute = {
                voiceController.setMuted(voicePhase != VoicePhase.MUTED)
            },
            onClose = {
                showVoiceOverlay = false
                voiceController.stopListening()
                voiceController.stopSpeaking()
            }
        )
    }

    editingPhotoSession?.let { session ->
        AnimatedVisibility(visible = true, enter = fadeIn(), exit = fadeOut()) {
            BackHandler { viewModel.closePhotoEditor() }
            FullPhotoEditorOverlay(
                session = session,
                onUpdateParams = { params, pushUndo -> viewModel.updatePhotoEditParams(params, pushUndo) },
                onUndo = { viewModel.undoPhotoEdit() },
                onRedo = { viewModel.redoPhotoEdit() },
                onReset = { viewModel.resetPhotoEdit() },
                onSaveMessage = { msg -> viewModel.showToast(msg) },
                onClose = { viewModel.closePhotoEditor() }
            )
        }
    }
}

private data class NavTabSpec(
    val screen: AppScreen,
    val label: String,
    val selectedIcon: androidx.compose.ui.graphics.vector.ImageVector,
    val unselectedIcon: androidx.compose.ui.graphics.vector.ImageVector
)

private val NAV_TABS = listOf(
    NavTabSpec(AppScreen.CHAT, "Chat", Icons.Filled.ChatBubble, Icons.Outlined.ChatBubbleOutline),
    NavTabSpec(AppScreen.NEWS, "News", Icons.Filled.Newspaper, Icons.Outlined.Newspaper),
    NavTabSpec(AppScreen.TOOLS, "Tools", Icons.Filled.Tune, Icons.Outlined.Tune),
    NavTabSpec(AppScreen.FOCUS, "Focus", Icons.Filled.Timer, Icons.Outlined.Timer)
)

@Composable
private fun SuperAiBottomBar(
    currentScreen: AppScreen,
    onSelectScreen: (AppScreen) -> Unit
) {
    val palette = LocalSuperAiPalette.current
    NavigationBar(
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
        tonalElevation = 0.dp,
        modifier = Modifier
            .navigationBarsPadding()
            .testTag("primary_bottom_bar")
    ) {
        NAV_TABS.forEach { tab ->
            val selected = currentScreen == tab.screen
            NavigationBarItem(
                selected = selected,
                onClick = { onSelectScreen(tab.screen) },
                icon = {
                    Icon(
                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                        contentDescription = tab.label,
                        modifier = Modifier.size(22.dp)
                    )
                },
                label = { Text(tab.label, maxLines = 1) },
                colors = NavigationBarItemDefaults.colors(
                    selectedIconColor = palette.accent,
                    selectedTextColor = palette.accent,
                    indicatorColor = palette.chipTint
                ),
                modifier = Modifier.testTag("bottom_tab_${tab.screen.name.lowercase()}")
            )
        }
    }
}

@Composable
private fun SuperAiNavRail(
    currentScreen: AppScreen,
    onSelectScreen: (AppScreen) -> Unit
) {
    val palette = LocalSuperAiPalette.current
    NavigationRail(
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
        modifier = Modifier
            .statusBarsPadding()
            .navigationBarsPadding()
            .testTag("primary_nav_rail")
    ) {
        Spacer(Modifier.height(12.dp))
        NAV_TABS.forEach { tab ->
            val selected = currentScreen == tab.screen
            NavigationRailItem(
                selected = selected,
                onClick = { onSelectScreen(tab.screen) },
                icon = {
                    Icon(
                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                        contentDescription = tab.label
                    )
                },
                label = { Text(tab.label, maxLines = 1) },
                colors = NavigationRailItemDefaults.colors(
                    selectedIconColor = palette.accent,
                    selectedTextColor = palette.accent,
                    indicatorColor = palette.chipTint
                ),
                modifier = Modifier.testTag("rail_tab_${tab.screen.name.lowercase()}")
            )
        }
    }
}
