package app.relay.chat.ui.chat

import android.content.Intent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import app.relay.chat.data.Att
import app.relay.chat.data.Msg
import app.relay.chat.ui.ChatMessageUiModel
import app.relay.chat.ui.Speaker
import app.relay.chat.ui.theme.Espresso100
import app.relay.chat.ui.theme.Espresso800
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.launch

/**
 * LazyColumn message timeline with stable item keys, smart bottom auto-scroll during streaming,
 * bottom anchor item for accurate scroll-to-bottom on long single messages, and seamless padding.
 */
@Composable
fun MessageTimeline(
    messages: List<ChatMessageUiModel>,
    modifier: Modifier = Modifier,
    isStreaming: Boolean = false,
    contentPadding: PaddingValues = PaddingValues(start = 16.dp, top = 12.dp, end = 16.dp, bottom = 24.dp),
    listState: androidx.compose.foundation.lazy.LazyListState = rememberLazyListState(),
    showScrollToBottomInternal: Boolean = false,
    onRegenerate: (id: Long) -> Unit = {},
    onDelete: (id: Long) -> Unit = {},
    onOpenArtifact: (Att) -> Unit = {},
    onExportArtifact: (id: Long, type: String) -> Unit = { _, _ -> },
    onDownloadArtifact: (fileName: String, att: Att?, msgId: Long, fileType: String) -> Unit = { _, _, _, _ -> },
    onPreviewArtifact: (fileName: String, att: Att?, msgId: Long, fileType: String) -> Unit = { _, _, _, _ -> }
) {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()

    // Read aloud state with system TTS via Speaker
    var speakingMessageId by remember { mutableStateOf<Long?>(null) }
    val speaker = remember {
        Speaker(context) { idStr, speaking ->
            val id = idStr.toLongOrNull()
            speakingMessageId = if (speaking) id else null
        }
    }

    DisposableEffect(speaker) {
        onDispose {
            speaker.shutdown()
        }
    }

    // Accurate scroll-to-bottom detection even for brand-new 1-2 message chats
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

    // Track whether the user is near the bottom so streaming auto-scroll doesn't fight manual scroll-up
    var userIsNearBottom by remember { mutableStateOf(true) }

    LaunchedEffect(listState) {
        snapshotFlow {
            val layoutInfo = listState.layoutInfo
            val total = layoutInfo.totalItemsCount
            if (total == 0 || !listState.canScrollForward) {
                true
            } else {
                val last = layoutInfo.visibleItemsInfo.lastOrNull()
                if (last == null) {
                    true
                } else if (last.index < total - 1) {
                    false
                } else {
                    (last.offset + last.size) - layoutInfo.viewportEndOffset <= 140
                }
            }
        }.distinctUntilChanged().collect { nearBottom ->
            userIsNearBottom = nearBottom
        }
    }

    // Scroll to the bottom anchor when new messages arrive
    LaunchedEffect(messages.size) {
        if (messages.isNotEmpty()) {
            listState.scrollToItem(messages.size)
        }
    }

    // Smart bottom auto-scroll while streaming tokens if user hasn't scrolled up
    val lastMessageContentLength = messages.lastOrNull()?.content?.length ?: 0
    val lastMessageReasoningLength = messages.lastOrNull()?.reasoning?.length ?: 0
    LaunchedEffect(lastMessageContentLength, lastMessageReasoningLength, isStreaming) {
        if (messages.isNotEmpty() && isStreaming && userIsNearBottom) {
            listState.scrollToItem(messages.size)
        }
    }

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            state = listState,
            contentPadding = contentPadding,
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 768.dp)
        ) {
            itemsIndexed(
                items = messages,
                key = { _, msg -> msg.id }
            ) { index, msg ->
                val isLastMessage = index == messages.size - 1

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 6.dp)
                ) {
                    if (msg.role == Msg.USER) {
                        UserMessageBubble(message = msg)
                    } else {
                        AssistantMessageItem(
                            message = msg,
                            isStreaming = isStreaming && isLastMessage,
                            isSpeaking = speakingMessageId == msg.id,
                            onCopy = {},
                            onSpeak = { id, text ->
                                speaker.toggle(id.toString(), text)
                            },
                            onThumbUp = {},
                            onRegenerate = { onRegenerate(it) },
                            onShare = { text ->
                                val sendIntent = Intent().apply {
                                    action = Intent.ACTION_SEND
                                    putExtra(Intent.EXTRA_TEXT, text)
                                    type = "text/plain"
                                }
                                val shareIntent = Intent.createChooser(sendIntent, "Share response")
                                shareIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                context.startActivity(shareIntent)
                            },
                            onDelete = { onDelete(it) },
                            onOpenArtifact = { onOpenArtifact(it) },
                            onExportArtifact = { id, type -> onExportArtifact(id, type) },
                            onDownloadArtifact = onDownloadArtifact,
                            onPreviewArtifact = onPreviewArtifact
                        )
                    }
                }
            }

            // Bottom anchor so scrollToItem(messages.size) always reaches the absolute bottom of long responses
            if (messages.isNotEmpty()) {
                item(key = "bottom_anchor") {
                    Spacer(modifier = Modifier.height(1.dp))
                }
            }
        }

        // Optional Internal Floating Scroll-To-Bottom Button
        AnimatedVisibility(
            visible = showScrollToBottomInternal && showScrollToBottom,
            enter = fadeIn() + scaleIn(),
            exit = fadeOut() + scaleOut(),
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(end = 20.dp, bottom = 12.dp)
        ) {
            Surface(
                onClick = {
                    coroutineScope.launch {
                        if (messages.isNotEmpty()) {
                            listState.animateScrollToItem(messages.size)
                        }
                    }
                },
                shape = CircleShape,
                color = MaterialTheme.colorScheme.surfaceContainer.copy(alpha = 0.85f),
                border = null,
                shadowElevation = 0.dp,
                modifier = Modifier.size(40.dp)
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier.fillMaxSize()
                ) {
                    Icon(
                        imageVector = Icons.Rounded.KeyboardArrowDown,
                        contentDescription = "Scroll to bottom",
                        tint = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }
    }
}
