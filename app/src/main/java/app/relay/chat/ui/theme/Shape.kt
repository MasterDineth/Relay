package app.relay.chat.ui.theme

import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Shapes
import androidx.compose.ui.unit.dp

val RelayShapes = Shapes(
    extraSmall = RoundedCornerShape(4.dp),
    small = RoundedCornerShape(8.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(32.dp)
)

val UserBubbleShape = RoundedCornerShape(
    topStart = 24.dp,
    topEnd = 24.dp,
    bottomStart = 24.dp,
    bottomEnd = 4.dp
)

val AssistantBubbleShape = RoundedCornerShape(24.dp)
val CardShape = RoundedCornerShape(16.dp)
val StarterCardShape = RoundedCornerShape(24.dp)
val BadgeShape = RoundedCornerShape(14.dp)
val ComposerShape = RoundedCornerShape(32.dp)
val PillShape = CircleShape
