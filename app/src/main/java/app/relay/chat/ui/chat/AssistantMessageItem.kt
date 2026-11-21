package app.relay.chat.ui.chat

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.ThumbUp
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.relay.chat.data.Att
import app.relay.chat.data.Msg
import app.relay.chat.ui.ChatMessageUiModel
import app.relay.chat.ui.MessageSegment
import app.relay.chat.ui.theme.Espresso100
import app.relay.chat.ui.theme.Espresso200
import app.relay.chat.ui.theme.Espresso400
import app.relay.chat.ui.theme.Espresso500
import app.relay.chat.ui.theme.Espresso700
import app.relay.chat.ui.theme.Espresso900
import app.relay.chat.ui.theme.Inter
import app.relay.chat.ui.theme.JetBrainsMono
import app.relay.chat.ui.theme.PlusJakartaSans
import app.relay.chat.ui.theme.StatusOnline
import app.relay.chat.ui.theme.StatusStreaming
import java.util.Locale

/**
 * Assistant message item:
 * 1. Identity row with animated pulsing amber dot while streaming (solid emerald dot when complete).
 * 2. ThoughtProcessCard with animated shimmer and telemetry.
 * 3. Rich Markdown and Code rendering with blinking caret during streaming.
 * 4. FileArtifactCard for parsed FileBlocks with download and preview actions.
 * 5. Footer utility row with Copy, TTS, Thumbs up, More options, and duration/token telemetry.
 */
@Composable
fun AssistantMessageItem(
    message: ChatMessageUiModel,
    isStreaming: Boolean = false,
    isSpeaking: Boolean = false,
    onCopy: (String) -> Unit = {},
    onSpeak: (id: Long, text: String) -> Unit = { _, _ -> },
    onThumbUp: (id: Long) -> Unit = {},
    onRegenerate: (id: Long) -> Unit = {},
    onShare: (String) -> Unit = {},
    onDelete: (id: Long) -> Unit = {},
    onOpenArtifact: (Att) -> Unit = {},
    onExportArtifact: (id: Long, type: String) -> Unit = { _, _ -> },
    onDownloadArtifact: (fileName: String, att: Att?, msgId: Long, fileType: String) -> Unit = { _, _, _, _ -> },
    onPreviewArtifact: (fileName: String, att: Att?, msgId: Long, fileType: String) -> Unit = { _, _, _, _ -> },
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var showMoreMenu by remember { mutableStateOf(false) }
    var isLiked by remember { mutableStateOf(false) }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // 1. Identity Row
        AssistantIdentityRow(
            modelLabel = message.modelLabel ?: "Relay",
            tier = message.tier,
            route = message.route,
            isStreaming = isStreaming
        )

        // 2. Thought Process Card
        if (message.reasoning.isNotEmpty()) {
            val isReasoningActive = isStreaming && message.status != Msg.DONE && message.content.isEmpty()
            ThoughtProcessCard(
                reasoning = message.reasoning,
                isActive = isReasoningActive,
                tokenCount = message.promptTokens + message.completionTokens,
                durationMs = message.durationMs,
                tokensPerSec = message.tokensPerSec,
                initialExpanded = isReasoningActive || message.content.isEmpty()
            )
        }

        // 3. Message Content & Artifacts (Segments)
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 2.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            val segments = message.segments
            if (segments.isEmpty() && message.content.isNotEmpty()) {
                // Fallback raw text with streaming caret if segments are empty
                MarkdownContent(
                    blocks = message.parsedBlocks,
                    isStreaming = isStreaming
                )
            } else {
                segments.forEachIndexed { index, segment ->
                    val isLastSegment = index == segments.size - 1
                    when (segment) {
                        is MessageSegment.Markdown -> {
                            MarkdownContent(
                                blocks = segment.blocks,
                                isStreaming = isStreaming && isLastSegment
                            )
                        }
                        is MessageSegment.Code -> {
                            CodeBlockCard(
                                code = segment.code,
                                language = segment.lang,
                                isClosed = segment.closed
                            )
                        }
                        is MessageSegment.FileCard -> {
                            FileArtifactCard(
                                fileName = segment.fileName,
                                att = segment.att,
                                isClosed = segment.closed,
                                onDownload = {
                                    onDownloadArtifact(segment.fileName, segment.att, message.id, segment.fileType)
                                },
                                onPreview = {
                                    onPreviewArtifact(segment.fileName, segment.att, message.id, segment.fileType)
                                }
                            )
                        }
                    }
                }
            }
        }

        // 4. Live Streaming Telemetry or Footer Utilities
        if (isStreaming) {
            StreamingTelemetryRow(tokensPerSec = message.tokensPerSec)
        } else if (message.content.isNotEmpty() || message.segments.isNotEmpty()) {
            AssistantFooterRow(
                message = message,
                isLiked = isLiked,
                isSpeaking = isSpeaking,
                showMoreMenu = showMoreMenu,
                onShowMoreChange = { showMoreMenu = it },
                onCopy = {
                    val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                    clipboard?.setPrimaryClip(ClipData.newPlainText("Relay", message.content))
                    onCopy(message.content)
                },
                onSpeak = { onSpeak(message.id, message.content) },
                onThumbUp = {
                    isLiked = !isLiked
                    onThumbUp(message.id)
                },
                onRegenerate = { onRegenerate(message.id) },
                onShare = { onShare(message.content) },
                onDelete = { onDelete(message.id) }
            )
        }
    }
}

@Composable
private fun AssistantIdentityRow(
    modelLabel: String,
    tier: String?,
    route: String?,
    isStreaming: Boolean,
    modifier: Modifier = Modifier
) {
    val infiniteTransition = rememberInfiniteTransition(label = "IdentityDotPulse")
    val dotScale by infiniteTransition.animateFloat(
        initialValue = 0.9f,
        targetValue = 1.4f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1000, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "DotScale"
    )
    val dotAlpha by infiniteTransition.animateFloat(
        initialValue = 0.8f,
        targetValue = 0.2f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1000, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "DotAlpha"
    )

    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        // Status Dot
        if (isStreaming) {
            Box(
                modifier = Modifier.size(12.dp),
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .size(12.dp)
                        .graphicsLayer {
                            scaleX = dotScale
                            scaleY = dotScale
                            alpha = dotAlpha
                        }
                        .background(StatusStreaming, CircleShape)
                )
                Box(
                    modifier = Modifier
                        .size(8.dp)
                        .background(StatusStreaming, CircleShape)
                )
            }
        } else {
            Box(
                modifier = Modifier
                    .size(11.dp)
                    .background(Color(0xFFD1FAE5), CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .size(7.dp)
                        .background(StatusOnline, CircleShape)
                )
            }
        }

        // Bold Model Name
        Text(
            text = modelLabel,
            fontFamily = PlusJakartaSans,
            fontWeight = FontWeight.SemiBold,
            fontSize = 13.sp,
            color = MaterialTheme.colorScheme.onSurface
        )

        Text(
            text = "·",
            color = MaterialTheme.colorScheme.outline,
            fontSize = 12.sp
        )

        // Subtitle Route / Live Token Status
        if (isStreaming) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Bolt,
                    contentDescription = null,
                    tint = StatusStreaming,
                    modifier = Modifier.size(12.dp)
                )
                Text(
                    text = "Synthesizing live tokens...",
                    fontFamily = Inter,
                    fontSize = 11.sp,
                    color = Color(0xFFB45309),
                    fontWeight = FontWeight.Medium
                )
            }
        } else {
            val routeSubtitle = when {
                !tier.isNullOrBlank() -> "System Route: ${tier.replaceFirstChar { it.uppercase() }}"
                !route.isNullOrBlank() -> "Route: $route"
                else -> "System Route: Fast"
            }
            Text(
                text = routeSubtitle,
                fontFamily = JetBrainsMono,
                fontSize = 11.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun StreamingTelemetryRow(
    tokensPerSec: Double,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(start = 2.dp, top = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Surface(
            shape = RoundedCornerShape(6.dp),
            color = MaterialTheme.colorScheme.surfaceContainer
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(6.dp)
                        .background(StatusStreaming, CircleShape)
                )
                Text(
                    text = "Streaming",
                    fontFamily = JetBrainsMono,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Medium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        if (tokensPerSec > 0.0) {
            Text(
                text = "•",
                fontFamily = JetBrainsMono,
                fontSize = 11.sp,
                color = MaterialTheme.colorScheme.outline
            )
            Text(
                text = String.format(Locale.US, "%.1f tokens/s", tokensPerSec),
                fontFamily = JetBrainsMono,
                fontSize = 11.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun AssistantFooterRow(
    message: ChatMessageUiModel,
    isLiked: Boolean,
    isSpeaking: Boolean,
    showMoreMenu: Boolean,
    onShowMoreChange: (Boolean) -> Unit,
    onCopy: () -> Unit,
    onSpeak: () -> Unit,
    onThumbUp: () -> Unit,
    onRegenerate: () -> Unit,
    onShare: () -> Unit,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(start = 2.dp, top = 2.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        // Copy Button
        IconButton(
            onClick = onCopy,
            modifier = Modifier.size(32.dp)
        ) {
            Icon(
                imageVector = Icons.Rounded.ContentCopy,
                contentDescription = "Copy response",
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(15.dp)
            )
        }

        // Read aloud (TTS via Speaker)
        IconButton(
            onClick = onSpeak,
            modifier = Modifier.size(32.dp)
        ) {
            Icon(
                imageVector = Icons.AutoMirrored.Rounded.VolumeUp,
                contentDescription = "Read aloud",
                tint = if (isSpeaking) StatusStreaming else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(16.dp)
            )
        }

        // Thumbs up
        IconButton(
            onClick = onThumbUp,
            modifier = Modifier.size(32.dp)
        ) {
            Icon(
                imageVector = Icons.Rounded.ThumbUp,
                contentDescription = "Good response",
                tint = if (isLiked) Color(0xFF059669) else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(15.dp)
            )
        }

        // More options dropdown
        Box {
            IconButton(
                onClick = { onShowMoreChange(true) },
                modifier = Modifier.size(32.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.MoreVert,
                    contentDescription = "More options",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(16.dp)
                )
            }

            DropdownMenu(
                expanded = showMoreMenu,
                onDismissRequest = { onShowMoreChange(false) }
            ) {
                DropdownMenuItem(
                    text = { Text("Regenerate", fontFamily = PlusJakartaSans) },
                    leadingIcon = { Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(16.dp)) },
                    onClick = {
                        onShowMoreChange(false)
                        onRegenerate()
                    }
                )
                DropdownMenuItem(
                    text = { Text("Share text", fontFamily = PlusJakartaSans) },
                    leadingIcon = { Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(16.dp)) },
                    onClick = {
                        onShowMoreChange(false)
                        onShare()
                    }
                )
                DropdownMenuItem(
                    text = { Text("Delete message", fontFamily = PlusJakartaSans) },
                    leadingIcon = { Icon(Icons.Rounded.Delete, contentDescription = null, modifier = Modifier.size(16.dp)) },
                    onClick = {
                        onShowMoreChange(false)
                        onDelete()
                    }
                )
            }
        }

        Spacer(modifier = Modifier.width(6.dp))

        // Telemetry: duration · tokens
        val durationStr = if (message.durationMs > 0L) {
            String.format(Locale.US, "%.1f s", message.durationMs / 1000.0)
        } else null

        val telemetryParts = mutableListOf<String>()
        if (durationStr != null) telemetryParts.add(durationStr)
        if (message.tokenCount > 0) telemetryParts.add("${message.tokenCount} tokens")

        if (telemetryParts.isNotEmpty()) {
            Text(
                text = telemetryParts.joinToString(" · "),
                fontFamily = JetBrainsMono,
                fontSize = 11.sp,
                color = MaterialTheme.colorScheme.outline
            )
        }
    }
}
