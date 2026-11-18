package app.relay.chat.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.Menu
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.relay.chat.ui.theme.Espresso50
import app.relay.chat.ui.theme.Espresso100
import app.relay.chat.ui.theme.Espresso200
import app.relay.chat.ui.theme.Espresso500
import app.relay.chat.ui.theme.Espresso900
import app.relay.chat.ui.theme.Espresso950
import app.relay.chat.ui.theme.PlusJakartaSans
import app.relay.chat.ui.theme.warmShadow

@Composable
fun TopChatBar(
    modelTitle: String = "Auto · Balanced",
    isStreaming: Boolean = false,
    onMenuClick: () -> Unit,
    onModelSelectorClick: () -> Unit,
    onNewChatClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .background(
                brush = Brush.verticalGradient(
                    colors = listOf(
                        Espresso50.copy(alpha = 0.85f),
                        Color.Transparent
                    ),
                    startY = 0f,
                    endY = 72f
                )
            )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(horizontal = 16.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            // Left: fixed 44.dp circular tonal menu button opening navigation drawer
            Surface(
                onClick = onMenuClick,
                shape = CircleShape,
                color = Espresso100,
                border = BorderStroke(0.5.dp, Espresso200.copy(alpha = 0.6f)),
                shadowElevation = 0.dp,
                modifier = Modifier
                    .size(44.dp)
                    .warmShadow(elevation = 1.5.dp, shape = CircleShape)
            ) {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Menu,
                        contentDescription = "Open navigation menu",
                        tint = Espresso900,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }

            // Center: constrained model selector pill with max 220.dp width, no green dot
            Surface(
                onClick = onModelSelectorClick,
                shape = CircleShape,
                color = Espresso100,
                border = BorderStroke(0.5.dp, Espresso200.copy(alpha = 0.6f)),
                shadowElevation = 0.dp,
                modifier = Modifier
                    .weight(1f, fill = false)
                    .padding(horizontal = 12.dp)
                    .widthIn(max = 220.dp)
                    .warmShadow(elevation = 1.5.dp, shape = CircleShape)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    Text(
                        text = modelTitle,
                        fontFamily = PlusJakartaSans,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 14.sp,
                        color = Espresso950,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Icon(
                        imageVector = Icons.Rounded.KeyboardArrowDown,
                        contentDescription = "Select model",
                        tint = Espresso500,
                        modifier = Modifier.size(14.dp)
                    )
                }
            }

            // Right: fixed 44.dp circular tonal new-chat button
            Surface(
                onClick = onNewChatClick,
                shape = CircleShape,
                color = Espresso100,
                border = BorderStroke(0.5.dp, Espresso200.copy(alpha = 0.6f)),
                shadowElevation = 0.dp,
                modifier = Modifier
                    .size(44.dp)
                    .warmShadow(elevation = 1.5.dp, shape = CircleShape)
            ) {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Edit,
                        contentDescription = "Create new chat",
                        tint = Espresso900,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }
    }
}
