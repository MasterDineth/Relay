package app.relay.chat.ui.theme

import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Shapes
import androidx.compose.ui.unit.Dp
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
val CardShape = RoundedCornerShape(20.dp)
val StarterCardShape = RoundedCornerShape(22.dp)
val BadgeShape = RoundedCornerShape(14.dp)
val ComposerShape = RoundedCornerShape(28.dp)
val PillShape = CircleShape

/**
 * Material 3 Expressive grouped/combined vertical card list item shape:
 * large outer corners at the top/bottom of a group and tight inner corners between adjacent rows.
 */
fun expressiveGroupItemShape(
    index: Int,
    count: Int,
    outerRadius: Dp = 20.dp,
    innerRadius: Dp = 6.dp
): RoundedCornerShape = when {
    count <= 1 -> RoundedCornerShape(outerRadius)
    index == 0 -> RoundedCornerShape(
        topStart = outerRadius,
        topEnd = outerRadius,
        bottomStart = innerRadius,
        bottomEnd = innerRadius
    )
    index == count - 1 -> RoundedCornerShape(
        topStart = innerRadius,
        topEnd = innerRadius,
        bottomStart = outerRadius,
        bottomEnd = outerRadius
    )
    else -> RoundedCornerShape(innerRadius)
}

/**
 * Material 3 Expressive connected horizontal button group item shape.
 */
fun expressiveHorizontalSegmentShape(
    index: Int,
    count: Int,
    outerRadius: Dp = 20.dp,
    innerRadius: Dp = 6.dp
): RoundedCornerShape = when {
    count <= 1 -> RoundedCornerShape(outerRadius)
    index == 0 -> RoundedCornerShape(
        topStart = outerRadius,
        bottomStart = outerRadius,
        topEnd = innerRadius,
        bottomEnd = innerRadius
    )
    index == count - 1 -> RoundedCornerShape(
        topStart = innerRadius,
        bottomStart = innerRadius,
        topEnd = outerRadius,
        bottomEnd = outerRadius
    )
    else -> RoundedCornerShape(innerRadius)
}
