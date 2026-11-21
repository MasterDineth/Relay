package app.relay.chat.ui.chat

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AttachFile
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.relay.chat.data.Att
import app.relay.chat.ui.ChatMessageUiModel
import app.relay.chat.ui.theme.Espresso400
import app.relay.chat.ui.theme.Espresso50
import app.relay.chat.ui.theme.Espresso700
import app.relay.chat.ui.theme.Espresso900
import app.relay.chat.ui.theme.Inter
import app.relay.chat.ui.theme.JetBrainsMono
import app.relay.chat.ui.theme.PlusJakartaSans
import app.relay.chat.ui.theme.UserBubbleShape
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * User chat message bubble.
 * Right-aligned Espresso900 bubble (24.dp top/bottom-start corners, 4.dp bottom-end corner)
 * with #FBF8F5 text and right-aligned JetBrains Mono timestamp.
 */
@Composable
fun UserMessageBubble(
    message: ChatMessageUiModel,
    modifier: Modifier = Modifier
) {
    val formattedTime = remember(message.created) {
        if (message.created > 0L) {
            SimpleDateFormat("h:mm a", Locale.getDefault()).format(Date(message.created))
        } else {
            ""
        }
    }

    Box(
        modifier = modifier.fillMaxWidth(),
        contentAlignment = Alignment.CenterEnd
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth(0.85f)
                .widthIn(max = 560.dp),
            horizontalAlignment = Alignment.End
        ) {
            // Attachment chips / previews if present
            if (message.attachments.isNotEmpty()) {
                UserAttachmentsRow(attachments = message.attachments)
                Spacer(modifier = Modifier.height(6.dp))
            }

            // Message Bubble
            if (message.content.isNotEmpty()) {
                Surface(
                    shape = UserBubbleShape,
                    color = MaterialTheme.colorScheme.primary,
                    shadowElevation = 1.dp
                ) {
                    Text(
                        text = message.content,
                        color = MaterialTheme.colorScheme.onPrimary,
                        fontFamily = Inter,
                        fontSize = 15.sp,
                        lineHeight = 22.sp,
                        fontWeight = FontWeight.Normal,
                        modifier = Modifier.padding(horizontal = 18.dp, vertical = 12.dp)
                    )
                }
            }

            // Timestamp
            if (formattedTime.isNotEmpty()) {
                Text(
                    text = formattedTime,
                    fontFamily = JetBrainsMono,
                    fontSize = 11.sp,
                    color = MaterialTheme.colorScheme.outline,
                    textAlign = TextAlign.End,
                    modifier = Modifier.padding(end = 6.dp, top = 4.dp)
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun UserAttachmentsRow(
    attachments: List<Att>,
    modifier: Modifier = Modifier
) {
    FlowRow(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.End),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        for (att in attachments) {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.primary.copy(alpha = 0.85f)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = if (att.isImage) Icons.Rounded.Image else Icons.Rounded.AttachFile,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onPrimary,
                        modifier = Modifier.size(14.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = att.name,
                        fontFamily = PlusJakartaSans,
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.onPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}
