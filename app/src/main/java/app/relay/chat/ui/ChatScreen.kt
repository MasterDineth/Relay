package app.relay.chat.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.unit.dp
import app.relay.chat.data.Att
import app.relay.chat.ui.chat.MessageTimeline
import app.relay.chat.ui.composer.FloatingComposerDock
import app.relay.chat.ui.theme.Espresso50
import app.relay.chat.ui.theme.Espresso200
import app.relay.chat.ui.theme.Espresso800
import app.relay.chat.ui.theme.SurfaceLowest
import app.relay.chat.ui.theme.warmShadow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.launch

/**
 * Full-bleed chat overlay container:
 * - Layer 1 (Back): MessageTimeline / HomeEmptyState filling fillMaxSize() with seamless padding.
 * - Layer 2 (Top Overlay): Floating TopChatBar with auto-hide on scroll down and transparent gradient fade.
 * - Layer 3 (Bottom Overlay): Transparent bottom dock with floating scroll-to-bottom button anchored
 *   12.dp directly above FloatingComposerDock.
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
    modifier: Modifier = Modifier
) {
    val coroutineScope = rememberCoroutineScope()
    val listState = rememberLazyListState()
    var isHeaderVisible by remember { mutableStateOf(true) }

    // Nested scroll connection for auto-hiding top header on scroll down and showing on scroll up
    val nestedScrollConnection = remember(listState, chatState.isEmptyHome) {
        object : NestedScrollConnection {
            override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
                if (chatState.isEmptyHome) {
                    isHeaderVisible = true
                    return Offset.Zero
                }
                val delta = available.y
                if (delta < -6f && (listState.firstVisibleItemIndex > 0 || listState.firstVisibleItemScrollOffset > 40)) {
                    isHeaderVisible = false
                } else if (delta > 6f) {
                    isHeaderVisible = true
                }
                return Offset.Zero
            }
        }
    }

    LaunchedEffect(listState) {
        snapshotFlow {
            listState.firstVisibleItemIndex == 0 && listState.firstVisibleItemScrollOffset == 0
        }.distinctUntilChanged().collect { isAtTop ->
            if (isAtTop) {
                isHeaderVisible = true
            }
        }
    }

    LaunchedEffect(chatState.isEmptyHome) {
        if (chatState.isEmptyHome) {
            isHeaderVisible = true
        }
    }

    val showScrollToBottom by remember {
        derivedStateOf {
            val totalItems = listState.layoutInfo.totalItemsCount
            val lastVisibleIndex = listState.layoutInfo.visibleItemsInfo.lastOrNull()?.index ?: 0
            totalItems > 0 && lastVisibleIndex < totalItems - 2
        }
    }

    val statusBarsTop = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val navBarsBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()

    val chatContentPadding = PaddingValues(
        top = statusBarsTop + 72.dp,
        bottom = navBarsBottom + 104.dp,
        start = 16.dp,
        end = 16.dp
    )

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Espresso50)
            .nestedScroll(nestedScrollConnection)
    ) {
        // Layer 1 (Back): Timeline or Empty State filling full screen
        if (chatState.isEmptyHome) {
            HomeEmptyState(
                onPromptSelected = onPromptSelected,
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

        // Layer 2 (Top Overlay): Floating animated TopChatBar with transparent background
        AnimatedVisibility(
            visible = isHeaderVisible,
            enter = slideInVertically(initialOffsetY = { -it }) + fadeIn(),
            exit = slideOutVertically(targetOffsetY = { -it }) + fadeOut(),
            modifier = Modifier.align(Alignment.TopCenter)
        ) {
            TopChatBar(
                modelTitle = chatState.activeModelLabel,
                isStreaming = chatState.isGenerating,
                onMenuClick = onMenuClick,
                onModelSelectorClick = onModelSelectorClick,
                onNewChatClick = onNewChatClick
            )
        }

        // Layer 3 (Bottom Overlay): Transparent bottom container with scroll button and floating composer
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
                // Floating Scroll-To-Bottom Button anchored 12.dp above the composer pill
                AnimatedVisibility(
                    visible = showScrollToBottom && !chatState.isEmptyHome,
                    enter = fadeIn() + scaleIn(),
                    exit = fadeOut() + scaleOut(),
                    modifier = Modifier.padding(end = 20.dp, bottom = 12.dp)
                ) {
                    Surface(
                        onClick = {
                            coroutineScope.launch {
                                if (chatState.messages.isNotEmpty()) {
                                    listState.animateScrollToItem(chatState.messages.size - 1)
                                }
                            }
                        },
                        shape = CircleShape,
                        color = SurfaceLowest,
                        border = BorderStroke(0.5.dp, Espresso200.copy(alpha = 0.7f)),
                        shadowElevation = 0.dp,
                        modifier = Modifier
                            .size(36.dp)
                            .warmShadow(elevation = 1.5.dp, shape = CircleShape)
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier.fillMaxSize()
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.KeyboardArrowDown,
                                contentDescription = "Scroll to bottom",
                                tint = Espresso800,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }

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
                    onVoiceClick = onVoiceClick
                )
            }
        }
    }
}
