package app.relay.chat.ui

import android.app.Activity
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import app.relay.chat.data.Att
import app.relay.chat.ui.chat.MessageTimeline
import app.relay.chat.ui.composer.FloatingComposerDock
import app.relay.chat.ui.theme.Espresso50
import app.relay.chat.ui.theme.Espresso800
import app.relay.chat.ui.theme.SoftGlassTint
import app.relay.chat.ui.theme.softGlass
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.hazeSource
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.launch

/**
 * Full-bleed chat overlay container:
 * - Layer 1 (Back): Haze blur source containing MessageTimeline / HomeEmptyState with proper safe padding.
 * - Layer 2 (Top Overlay): Floating soft-glass TopChatBar; enters fullscreen (hiding status bar, header,
 *   and composer) only when scrolling in an active chat screen.
 * - Layer 3 (Bottom Overlay): Soft-glass scroll-to-bottom button + auto-hiding FloatingComposerDock.
 */
@Composable
fun ChatScreen(
    chatState: ChatUiState,
    inputText: String,
    onInputChange: (String) -> Unit,
    onSend: (String) -> Unit,
    onStop: () -> Unit,
    onPromptSelected: (String) -> Unit,
    onMenuClick: () -> Unit,
    onModelSelectorClick: () -> Unit,
    onNewChatClick: () -> Unit,
    onRegenerate: (Long) -> Unit,
    onDelete: (Long) -> Unit,
    onExportArtifact: (Long, String) -> Unit,
    onDownloadArtifact: (String, Att?, Long, String) -> Unit,
    onPreviewArtifact: (String, Att?, Long, String) -> Unit,
    onRemoveSkill: (String) -> Unit,
    onRemoveAttachment: (Att) -> Unit,
    isAttachmentSheetOpen: Boolean,
    onToggleAttachmentSheet: () -> Unit,
    onVoiceClick: () -> Unit = {},
    isModelSheetOpen: Boolean = false,
    forceShowSystemBars: Boolean = false,
    modifier: Modifier = Modifier
) {
    val coroutineScope = rememberCoroutineScope()
    val listState = rememberLazyListState()
    val hazeState = remember { HazeState() }
    val view = LocalView.current
    val density = LocalDensity.current
    val focusManager = LocalFocusManager.current
    val keyboardController = LocalSoftwareKeyboardController.current

    var isHeaderVisible by remember { mutableStateOf(true) }
    var isComposerVisible by remember { mutableStateOf(true) }
    var isComposerFocused by remember { mutableStateOf(false) }

    val isImeVisible = WindowInsets.ime.getBottom(density) > 0
    val keepChromeVisible = chatState.isEmptyHome || isComposerFocused || isImeVisible || isAttachmentSheetOpen || forceShowSystemBars

    // When the chat box is selected, back gesture exits chat typing instead of backing out of the chat
    BackHandler(enabled = isComposerFocused && !forceShowSystemBars && !isAttachmentSheetOpen) {
        keyboardController?.hide()
        focusManager.clearFocus(force = true)
    }

    // If the user dismisses the IME via back gesture while typing, also clear composer focus cleanly
    var wasImeVisible by remember { mutableStateOf(false) }
    LaunchedEffect(isImeVisible) {
        if (wasImeVisible && !isImeVisible && isComposerFocused && !isAttachmentSheetOpen && !forceShowSystemBars) {
            focusManager.clearFocus(force = true)
        }
        wasImeVisible = isImeVisible
    }

    // Nested scroll connection for fullscreen reading while scrolling in the chat screen
    val nestedScrollConnection = remember(listState, keepChromeVisible) {
        object : NestedScrollConnection {
            override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
                if (keepChromeVisible) {
                    isHeaderVisible = true
                    isComposerVisible = true
                    return Offset.Zero
                }
                val delta = available.y
                if (delta < -6f && (listState.firstVisibleItemIndex > 0 || listState.firstVisibleItemScrollOffset > 20 || listState.canScrollBackward)) {
                    isHeaderVisible = false
                    isComposerVisible = false
                } else if (delta > 6f) {
                    isHeaderVisible = true
                    isComposerVisible = true
                }
                return Offset.Zero
            }
        }
    }

    LaunchedEffect(listState) {
        snapshotFlow {
            Triple(
                listState.firstVisibleItemIndex == 0 && listState.firstVisibleItemScrollOffset == 0,
                !listState.canScrollForward,
                listState.layoutInfo.totalItemsCount
            )
        }.distinctUntilChanged().collect { (isAtTop, isAtBottom, totalItems) ->
            if (isAtTop) {
                isHeaderVisible = true
                isComposerVisible = true
            } else if (isAtBottom && totalItems > 0) {
                isComposerVisible = true
            }
        }
    }

    LaunchedEffect(chatState.chatId, chatState.isEmptyHome, keepChromeVisible) {
        if (keepChromeVisible) {
            isHeaderVisible = true
            isComposerVisible = true
        }
    }

    LaunchedEffect(chatState.chatId) {
        isHeaderVisible = true
        isComposerVisible = true
    }

    // Fullscreen status bar hiding ONLY while scrolling down in an active chat screen
    val shouldHideStatusBar = !keepChromeVisible && !isHeaderVisible
    LaunchedEffect(shouldHideStatusBar, view) {
        if (!view.isInEditMode) {
            val window = (view.context as? Activity)?.window ?: return@LaunchedEffect
            val controller = WindowCompat.getInsetsController(window, view)
            controller.systemBarsBehavior =
                WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
            if (shouldHideStatusBar) {
                controller.hide(WindowInsetsCompat.Type.statusBars())
            } else {
                controller.show(WindowInsetsCompat.Type.statusBars())
            }
        }
    }

    DisposableEffect(view) {
        onDispose {
            if (!view.isInEditMode) {
                val window = (view.context as? Activity)?.window
                if (window != null) {
                    WindowCompat.getInsetsController(window, view)
                        .show(WindowInsetsCompat.Type.statusBars())
                }
            }
        }
    }

    // Accurate scroll-to-bottom visibility even in brand-new chats with 1-2 messages
    val showScrollToBottom by remember {
        derivedStateOf {
            val layoutInfo = listState.layoutInfo
            val totalItems = layoutInfo.totalItemsCount
            if (totalItems == 0 || !listState.canScrollForward) return@derivedStateOf false
            val lastVisible = layoutInfo.visibleItemsInfo.lastOrNull() ?: return@derivedStateOf false
            if (lastVisible.index < totalItems - 1) {
                true
            } else {
                (lastVisible.offset + lastVisible.size) - layoutInfo.viewportEndOffset > 48
            }
        }
    }

    // Cache non-zero status bar inset so hiding the system status bar on scroll never causes a layout jump
    val rawStatusBarsTop = WindowInsets.statusBars.asPaddingValues().calculateTopPadding().coerceAtLeast(0.dp)
    var cachedStatusBarsTop by remember { mutableStateOf(rawStatusBarsTop) }
    if (rawStatusBarsTop > 0.dp && rawStatusBarsTop != cachedStatusBarsTop) {
        cachedStatusBarsTop = rawStatusBarsTop
    }
    val effectiveStatusBarsTop = (if (rawStatusBarsTop > 0.dp) rawStatusBarsTop else cachedStatusBarsTop).coerceAtLeast(0.dp)
    val navBarsBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding().coerceAtLeast(0.dp)

    val chatContentPadding = PaddingValues(
        top = effectiveStatusBarsTop + 72.dp,
        bottom = navBarsBottom + 104.dp,
        start = 16.dp,
        end = 16.dp
    )

    val homeContentPadding = PaddingValues(
        top = effectiveStatusBarsTop + 68.dp,
        bottom = navBarsBottom + 96.dp
    )

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .nestedScroll(nestedScrollConnection)
    ) {
        // Layer 1 (Back): Haze blur source containing the warm canvas + Timeline or Empty State
        Box(
            modifier = Modifier
                .fillMaxSize()
                .hazeSource(state = hazeState)
                .background(MaterialTheme.colorScheme.background)
        ) {
            if (chatState.isEmptyHome) {
                HomeEmptyState(
                    onPromptSelected = onPromptSelected,
                    contentPadding = homeContentPadding,
                    modifier = Modifier.fillMaxSize()
                )
            } else {
                MessageTimeline(
                    messages = chatState.messages,
                    isStreaming = chatState.isGenerating,
                    contentPadding = chatContentPadding,
                    listState = listState,
                    showScrollToBottomInternal = false,
                    onRegenerate = onRegenerate,
                    onDelete = onDelete,
                    onExportArtifact = onExportArtifact,
                    onDownloadArtifact = onDownloadArtifact,
                    onPreviewArtifact = onPreviewArtifact,
                    modifier = Modifier.fillMaxSize()
                )
            }
        }

        // Layer 2 (Top Overlay): Floating soft-glass animated TopChatBar
        AnimatedVisibility(
            visible = isHeaderVisible || keepChromeVisible,
            enter = slideInVertically(initialOffsetY = { -it }) + fadeIn(),
            exit = slideOutVertically(targetOffsetY = { -it }) + fadeOut(),
            modifier = Modifier.align(Alignment.TopCenter)
        ) {
            TopChatBar(
                modelTitle = chatState.activeModelLabel,
                isStreaming = chatState.isGenerating,
                onMenuClick = onMenuClick,
                onModelSelectorClick = onModelSelectorClick,
                onNewChatClick = onNewChatClick,
                isModelSheetOpen = isModelSheetOpen,
                hazeState = hazeState
            )
        }

        // Layer 3 (Bottom Overlay): Soft-glass scroll-to-bottom button and auto-hiding FloatingComposerDock
        Box(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .windowInsetsPadding(WindowInsets.navigationBars.union(WindowInsets.ime))
        ) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.End
            ) {
                // Floating soft-glass borderless Scroll-To-Bottom Button
                AnimatedVisibility(
                    visible = showScrollToBottom && !chatState.isEmptyHome,
                    enter = fadeIn() + scaleIn(),
                    exit = fadeOut() + scaleOut(),
                    modifier = Modifier.padding(end = 20.dp, bottom = 12.dp)
                ) {
                    val isDarkBg = (0.299f * MaterialTheme.colorScheme.background.red + 0.587f * MaterialTheme.colorScheme.background.green + 0.114f * MaterialTheme.colorScheme.background.blue) < 0.5f
                    val scrollGlassTint = if (isDarkBg) MaterialTheme.colorScheme.surfaceContainer.copy(alpha = 0.82f) else SoftGlassTint.copy(alpha = 0.76f)
                    val scrollGlassFallback = if (isDarkBg) MaterialTheme.colorScheme.surfaceContainer.copy(alpha = 0.94f) else SoftGlassTint.copy(alpha = 0.94f)
                    Surface(
                        onClick = {
                            isComposerVisible = true
                            coroutineScope.launch {
                                if (chatState.messages.isNotEmpty()) {
                                    listState.animateScrollToItem(chatState.messages.size)
                                }
                            }
                        },
                        shape = CircleShape,
                        color = Color.Transparent,
                        border = null,
                        shadowElevation = 0.dp,
                        modifier = Modifier
                            .size(40.dp)
                            .softGlass(
                                hazeState = hazeState,
                                shape = CircleShape,
                                tint = scrollGlassTint,
                                fallbackColor = scrollGlassFallback,
                                backgroundColor = MaterialTheme.colorScheme.background,
                                blurRadius = 26.dp
                            )
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier.fillMaxSize()
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.KeyboardArrowDown,
                                contentDescription = "Scroll to bottom",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }

                AnimatedVisibility(
                    visible = isComposerVisible || keepChromeVisible,
                    enter = slideInVertically(initialOffsetY = { it }) + fadeIn(),
                    exit = slideOutVertically(targetOffsetY = { it }) + fadeOut()
                ) {
                    FloatingComposerDock(
                        inputText = inputText,
                        onInputChange = onInputChange,
                        onSend = onSend,
                        onStop = onStop,
                        isGenerating = chatState.isGenerating,
                        activeSkills = chatState.activeSkills,
                        onRemoveSkill = onRemoveSkill,
                        pendingAttachments = chatState.pendingAttachments,
                        onRemoveAttachment = onRemoveAttachment,
                        isAttachmentSheetOpen = isAttachmentSheetOpen,
                        onToggleAttachmentSheet = onToggleAttachmentSheet,
                        isRecordingVoice = chatState.isRecordingVoice,
                        onVoiceClick = onVoiceClick,
                        onFocusChanged = { focused ->
                            isComposerFocused = focused
                            if (focused) {
                                isHeaderVisible = true
                                isComposerVisible = true
                            }
                        },
                        hazeState = hazeState
                    )
                }
            }
        }
    }
}
