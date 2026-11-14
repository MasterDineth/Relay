package app.relay.chat.ui

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.Scaffold
import androidx.compose.material3.rememberDrawerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import app.relay.chat.RelayApp
import app.relay.chat.data.Att
import app.relay.chat.ui.chat.MessageTimeline
import app.relay.chat.ui.composer.AttachmentSkillSheet
import app.relay.chat.ui.composer.FloatingComposerDock
import app.relay.chat.ui.composer.rememberAttachmentLaunchers
import app.relay.chat.ui.drawer.NavigationDrawerContent
import app.relay.chat.ui.model.ModelSelectionSheet
import app.relay.chat.ui.onboarding.OnboardingScreen
import app.relay.chat.ui.settings.SettingsScreen
import app.relay.chat.ui.theme.RelayTheme
import kotlinx.coroutines.launch

enum class AppNavScreen {
    CHAT,
    SETTINGS
}

class MainActivity : ComponentActivity() {
    private val chatViewModel: ChatViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        setContent {
            RelayAppRoot(viewModel = chatViewModel)
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RelayAppRoot(
    viewModel: ChatViewModel = viewModel()
) {
    RelayTheme {
        val context = LocalContext.current
        val app = remember { RelayApp.get(context) }
        var isOnboarded by remember { mutableStateOf(!app.secure.key.isNullOrBlank()) }
        var currentScreen by remember { mutableStateOf(AppNavScreen.CHAT) }

        if (!isOnboarded) {
            OnboardingScreen(
                onComplete = { isOnboarded = true }
            )
            return@RelayTheme
        }

        if (currentScreen == AppNavScreen.SETTINGS) {
            SettingsScreen(
                onNavigateBack = { currentScreen = AppNavScreen.CHAT }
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
                    override fun onRejected(name: String, reason: String) {}
                })
            },
            onFilesPicked = { uris ->
                viewModel.addUris(uris, object : ChatViewModel.AddCallback {
                    override fun onAdded(att: Att) {}
                    override fun onRejected(name: String, reason: String) {}
                })
            }
        )

        ModalNavigationDrawer(
            drawerState = drawerState,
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
            Scaffold(
                topBar = {
                    TopChatBar(
                        modelTitle = modelSheetState.displayRouteName,
                        isStreaming = chatState.isGenerating,
                        onMenuClick = { coroutineScope.launch { drawerState.open() } },
                        onModelSelectorClick = { isModelSheetOpen = true },
                        onNewChatClick = { viewModel.startDraft() }
                    )
                },
                bottomBar = {
                    FloatingComposerDock(
                        inputText = inputText,
                        onInputChange = { inputText = it },
                        onSend = { text ->
                            if (text.isNotBlank() || chatState.pendingAttachments.isNotEmpty()) {
                                viewModel.send(text)
                                inputText = ""
                            }
                        },
                        onStop = { viewModel.stop() },
                        isGenerating = chatState.isGenerating,
                        activeSkills = chatState.activeSkills,
                        onRemoveSkill = { viewModel.toggleSkill(it) },
                        pendingAttachments = chatState.pendingAttachments,
                        onRemoveAttachment = { viewModel.removeAttachment(it) },
                        isAttachmentSheetOpen = isAttachmentSheetOpen,
                        onToggleAttachmentSheet = { isAttachmentSheetOpen = !isAttachmentSheetOpen },
                        isRecordingVoice = chatState.isRecordingVoice,
                        onVoiceClick = { /* Dictation toggle */ }
                    )
                },
                containerColor = MaterialTheme.colorScheme.background
            ) { innerPadding ->
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                ) {
                    if (chatState.isEmptyHome) {
                        HomeEmptyState(
                            onPromptSelected = { prompt ->
                                inputText = prompt
                            }
                        )
                    } else {
                        MessageTimeline(
                            messages = chatState.messages,
                            isStreaming = chatState.isGenerating,
                            onRegenerate = { viewModel.regenerate(it, false) },
                            onDelete = { viewModel.deleteFrom(it) },
                            onExportArtifact = { msgId, type ->
                                viewModel.exportMessage(msgId, type, onDone = {}, onError = {})
                            }
                        )
                    }
                }
            }

            if (isAttachmentSheetOpen) {
                AttachmentSkillSheet(
                    onDismissRequest = { isAttachmentSheetOpen = false },
                    onTakePhoto = { /* Camera action */ },
                    onChoosePhotos = { launchers.launchPhotos() },
                    onAttachFile = { launchers.launchFiles() },
                    activeSkills = chatState.activeSkills,
                    onToggleSkill = { viewModel.toggleSkill(it) }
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
                        viewModel.selectModelTab(ModelSheetTab.AUTO)
                    },
                    onSearchQueryChange = { viewModel.setModelSearchQuery(it) },
                    onSelectFilter = { viewModel.setModelFilter(it) },
                    onSelectManualModel = { viewModel.selectManualModel(it) },
                    onToggleStarModel = { viewModel.toggleStarredModel(it) },
                    onRefreshCatalog = { viewModel.refreshModels() }
                )
            }
        }
    }
}
