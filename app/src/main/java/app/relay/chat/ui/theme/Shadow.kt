package app.relay.chat.ui.theme

import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.Dp

/**
 * Reusable modifier helper applying soft, warm Espresso-tinted shadows
 * matching Stitch's `0 2px 8px -2px rgba(62, 39, 35, 0.08)`.
 */
fun Modifier.warmShadow(
    elevation: Dp,
    shape: Shape,
    ambientColor: Color = Color(0xFF3E2723).copy(alpha = 0.06f),
    spotColor: Color = Color(0xFF3E2723).copy(alpha = 0.08f)
): Modifier = this.shadow(
    elevation = elevation,
    shape = shape,
    ambientColor = ambientColor,
    spotColor = spotColor
)
