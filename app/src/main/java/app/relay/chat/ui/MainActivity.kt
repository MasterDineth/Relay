package app.relay.chat.ui

import android.content.SharedPreferences
import android.os.Build
import android.os.Bundle
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.fragment.app.FragmentActivity
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDrawerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import app.relay.chat.RelayApp
import app.relay.chat.data.Att
import app.relay.chat.data.Prefs
import app.relay.chat.ui.composer.AttachmentSkillSheet
import app.relay.chat.ui.composer.rememberAttachmentLaunchers
import app.relay.chat.ui.drawer.NavigationDrawerContent
import app.relay.chat.ui.model.ModelSelectionSheet
import app.relay.chat.ui.onboarding.OnboardingScreen
import app.relay.chat.ui.security.AppLockOverlay
import app.relay.chat.ui.settings.SettingsScreen
import app.relay.chat.ui.theme.Espresso900
import app.relay.chat.ui.theme.Espresso950
import app.relay.chat.ui.theme.JetBrainsMono
import app.relay.chat.ui.theme.PlusJakartaSans
import app.relay.chat.ui.theme.RelayTheme
import kotlinx.coroutines.launch

enum class AppNavScreen {
    CHAT,
    SETTINGS
}

class MainActivity : FragmentActivity() {
    private val chatViewModel: ChatViewModel by viewModels()
    private var backgroundTimestamp: Long = 0L

    override fun onCreate(savedInstanceState: Bundle?) {
        RelaySplash.installSystemSplash(this)
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        if (RelayApp.get(this).secure.isAppLockEnabled) {
            chatViewModel.setAppLocked(true)
        }
        setContent {
            RelaySplashHost {
                RelayAppRoot(viewModel = chatViewModel)
            }
        }
    }

    override fun onStop() {
        super.onStop()
        backgroundTimestamp = System.currentTimeMillis()
    }

    override fun onStart() {
        super.onStart()
        val app = RelayApp.get(this)
        if (app.secure.isAppLockEnabled) {
            val elapsed = System.currentTimeMillis() - backgroundTimestamp
            val timeoutMs = when (app.secure.lockTimeout) {
                "IMMEDIATE" -> 0L
                "1M" -> 60_000L
                "5M" -> 300_000L
                "15M" -> 900_000L
                else -> 0L
            }
            if (backgroundTimestamp > 0L && elapsed >= timeoutMs) {
                chatViewModel.setAppLocked(true)
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RelayAppRoot(
    viewModel: ChatViewModel = viewModel()
) {
    val context = LocalContext.current
    val app = remember { RelayApp.get(context) }
    var themeModePref by remember { mutableStateOf(app.prefs.themeMode()) }
    var accentPref by remember { mutableStateOf(app.prefs.accent()) }

    DisposableEffect(app.prefs) {
        val listener = SharedPreferences.OnSharedPreferenceChangeListener { _, key ->
            if (key == "theme") {
                themeModePref = app.prefs.themeMode()
            } else if (key == "accent") {
                accentPref = app.prefs.accent()
            }
        }
        app.prefs.raw().registerOnSharedPreferenceChangeListener(listener)
        onDispose {
            app.prefs.raw().unregisterOnSharedPreferenceChangeListener(listener)
        }
    }

    val isDarkTheme = when (themeModePref) {
        Prefs.THEME_DARK -> true
        Prefs.THEME_LIGHT -> false
        else -> isSystemInDarkTheme()
    }

    RelayTheme(darkTheme = isDarkTheme, accentId = accentPref) {
        val isAppLocked by viewModel.isAppLocked.collectAsStateWithLifecycle()
        if (isAppLocked) {
            AppLockOverlay(
                isBiometricEnabled = app.secure.isBiometricUnlockEnabled,
                onVerifyPin = { pin -> app.secure.verifyMasterPin(pin) },
                onUnlockSuccess = { viewModel.setAppLocked(false) }
            )
            return@RelayTheme
        }

        var isOnboarded by remember { mutableStateOf(!app.secure.key.isNullOrBlank()) }
        var currentScreen by remember { mutableStateOf(AppNavScreen.CHAT) }
        var previewDialogData by remember { mutableStateOf<Pair<String, String>?>(null) }

        if (!isOnboarded) {
            OnboardingScreen(
                onComplete = { isOnboarded = true }
            )
            return@RelayTheme
        }

        if (currentScreen == AppNavScreen.SETTINGS) {
            SettingsScreen(
                onNavigateBack = { currentScreen = AppNavScreen.CHAT },
                chatViewModel = viewModel
            )
            return@RelayTheme
        }

        val chatState by viewModel.chatUiState.collectAsStateWithLifecycle()
        val modelSheetState by viewModel.modelSheetUiState.collectAsStateWithLifecycle()

        val drawerState = rememberDrawerState(initialValue = DrawerValue.Closed)
        val coroutineScope = rememberCoroutineScope()

        var inputText by remember { mutableStateOf("") }
        var isAttachmentSheetOpen by remember { mutableStateOf(false) }
        var isModelSheetOpen by remember { mutableStateOf(false) }

        val launchers = rememberAttachmentLaunchers(
            onPhotosPicked = { uris ->
                viewModel.addUris(uris, object : ChatViewModel.AddCallback {
                    override fun onAdded(att: Att) {}
                    override fun onRejected(name: String, reason: String) {
                        Toast.makeText(context, reason, Toast.LENGTH_SHORT).show()
                    }
                })
            },
            onFilesPicked = { uris ->
                viewModel.addUris(uris, object : ChatViewModel.AddCallback {
                    override fun onAdded(att: Att) {}
                    override fun onRejected(name: String, reason: String) {
                        Toast.makeText(context, reason, Toast.LENGTH_SHORT).show()
                    }
                })
            }
        )

        // Predictive back gesture hooks
        val hasActiveConversation = !chatState.isEmptyHome && chatState.messages.isNotEmpty()
        val isSheetOpen = isModelSheetOpen || isAttachmentSheetOpen
        val isDrawerOpen = drawerState.isOpen
        val isPreviewOpen = previewDialogData != null

        BackHandler(
            enabled = isSheetOpen || isDrawerOpen || currentScreen != AppNavScreen.CHAT || isPreviewOpen || hasActiveConversation || chatState.activeSkills.isNotEmpty() || inputText.isNotEmpty()
        ) {
            when {
                isPreviewOpen -> {
                    previewDialogData = null
                }
                isModelSheetOpen -> {
                    isModelSheetOpen = false
                }
                isAttachmentSheetOpen -> {
                    isAttachmentSheetOpen = false
                }
                isDrawerOpen -> {
                    coroutineScope.launch { drawerState.close() }
                }
                currentScreen != AppNavScreen.CHAT -> {
                    currentScreen = AppNavScreen.CHAT
                }
                chatState.activeSkills.isNotEmpty() -> {
                    viewModel.clearSkills()
                }
                inputText.isNotEmpty() -> {
                    inputText = ""
                }
                hasActiveConversation -> {
                    viewModel.startDraft()
                }
            }
        }

        // Animated backdrop blur
        val drawerOpenFraction by animateFloatAsState(
            targetValue = if (drawerState.isOpen || drawerState.targetValue == DrawerValue.Open) 1f else 0f,
            label = "drawerBlur"
        )
        val sheetBlurRadius by animateDpAsState(
            targetValue = if (isSheetOpen) 10.dp else 0.dp,
            label = "sheetBlur"
        )
        val totalBlurRadius = ((drawerOpenFraction.coerceAtLeast(0f) * 12).dp + sheetBlurRadius.coerceAtLeast(0.dp)).coerceAtLeast(0.dp)
        val blurModifier = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && totalBlurRadius > 0.dp) {
            Modifier.blur(totalBlurRadius)
        } else {
            Modifier
        }

        ModalNavigationDrawer(
            drawerState = drawerState,
            scrimColor = Espresso950.copy(alpha = 0.4f),
            drawerContent = {
                NavigationDrawerContent(
                    chatState = chatState,
                    onNewChat = { viewModel.startDraft() },
                    onSelectChat = { id -> viewModel.openChat(id) },
                    onCloseDrawer = { coroutineScope.launch { drawerState.close() } },
                    onOpenSettings = { currentScreen = AppNavScreen.SETTINGS },
                    onSearchQueryChange = { viewModel.searchChats(it) },
                    onTogglePinChat = { id, pinned -> viewModel.setPinned(id, pinned) },
                    onRenameChat = { id, title -> viewModel.renameChat(id, title) },
                    onDeleteChat = { id -> viewModel.deleteChat(id) }
                )
            }
        ) {
            ChatScreen(
                chatState = chatState,
                inputText = inputText,
                onInputChange = { inputText = it },
                onSend = { text ->
                    if (text.isNotBlank() || chatState.pendingAttachments.isNotEmpty()) {
                        viewModel.send(text)
                        inputText = ""
                    }
                },
                onStop = { viewModel.stop() },
                onPromptSelected = { prompt ->
                    inputText = prompt
                },
                onMenuClick = { coroutineScope.launch { drawerState.open() } },
                onModelSelectorClick = { isModelSheetOpen = true },
                onNewChatClick = { viewModel.startDraft() },
                onRegenerate = { viewModel.regenerate(it, false) },
                onDelete = { viewModel.deleteFrom(it) },
                onExportArtifact = { msgId, type ->
                    viewModel.exportMessage(msgId, type, onDone = {}, onError = {})
                },
                onDownloadArtifact = { fileName, att, msgId, fileType ->
                    viewModel.downloadArtifact(fileName, att, msgId, fileType)
                },
                onPreviewArtifact = { fileName, att, msgId, fileType ->
                    viewModel.previewArtifact(
                        fileName = fileName,
                        att = att,
                        msgId = msgId,
                        fileType = fileType,
                        onFallbackPreview = { title, content ->
                            previewDialogData = Pair(title, content)
                        }
                    )
                },
                onRemoveSkill = { viewModel.toggleSkill(it) },
                onRemoveAttachment = { viewModel.removeAttachment(it) },
                isAttachmentSheetOpen = isAttachmentSheetOpen,
                onToggleAttachmentSheet = { isAttachmentSheetOpen = !isAttachmentSheetOpen },
                onVoiceClick = { /* Dictation toggle */ },
                isModelSheetOpen = isModelSheetOpen,
                forceShowSystemBars = isDrawerOpen || isSheetOpen || isPreviewOpen,
                modifier = blurModifier
            )

            if (isAttachmentSheetOpen) {
                AttachmentSkillSheet(
                    onDismissRequest = { isAttachmentSheetOpen = false },
                    onTakePhoto = { /* Camera action */ },
                    onChoosePhotos = { launchers.launchPhotos() },
                    onAttachFile = { launchers.launchFiles() },
                    activeSkills = chatState.activeSkills,
                    onToggleSkill = { viewModel.toggleSkill(it) },
                    pendingAttachmentCount = chatState.pendingAttachments.size
                )
            }

            if (isModelSheetOpen) {
                ModelSelectionSheet(
                    state = modelSheetState,
                    onDismissRequest = { isModelSheetOpen = false },
                    onSelectTab = { viewModel.selectModelTab(it) },
                    onSelectBias = { viewModel.setRouteBias(it) },
                    onToggleStepUp = { viewModel.setStepUpWhenNeeded(it) },
                    onToggleAllowPaid = { viewModel.setAllowPaidModels(it) },
                    onApplyAutoRouting = {
                        viewModel.applyAutoRouting()
                    },
                    onSearchQueryChange = { viewModel.setModelSearchQuery(it) },
                    onSelectFilter = { viewModel.setModelFilter(it) },
                    onSelectManualModel = { viewModel.selectManualModel(it) },
                    onToggleStarModel = { viewModel.toggleStarredModel(it) },
                    onRefreshCatalog = { viewModel.refreshModels() }
                )
            }

            if (previewDialogData != null) {
                val (title, content) = previewDialogData!!
                AlertDialog(
                    onDismissRequest = { previewDialogData = null },
                    title = {
                        Text(
                            text = title,
                            fontFamily = PlusJakartaSans,
                            fontWeight = FontWeight.Bold,
                            fontSize = 16.sp
                        )
                    },
                    text = {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(max = 400.dp)
                                .verticalScroll(rememberScrollState())
                        ) {
                            Text(
                                text = content,
                                fontFamily = JetBrainsMono,
                                fontSize = 12.sp,
                                lineHeight = 18.sp,
                                color = Espresso950
                            )
                        }
                    },
                    confirmButton = {
                        TextButton(onClick = { previewDialogData = null }) {
                            Text("Close", color = Espresso900, fontWeight = FontWeight.Bold)
                        }
                    }
                )
            }
        }
    }
}
