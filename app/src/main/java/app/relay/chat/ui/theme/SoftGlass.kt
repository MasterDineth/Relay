package app.relay.chat.ui.theme

import androidx.compose.foundation.background
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.HazeStyle
import dev.chrisbanes.haze.HazeTint
import dev.chrisbanes.haze.hazeEffect

/**
 * Applies a soft frosted-glass backdrop blur using Haze over [hazeState],
 * paired with a warm milky tint and subtle vertical glass sheen (no hard outlines).
 */
fun Modifier.softGlass(
    hazeState: HazeState?,
    shape: Shape,
    tint: Color = Espresso100.copy(alpha = 0.60f),
    fallbackColor: Color = Espresso100.copy(alpha = 0.92f),
    blurRadius: Dp = 24.dp,
    noiseFactor: Float = 0.08f
): Modifier {
    val clipped = this.clip(shape)
    val blurred = if (hazeState != null) {
        clipped.hazeEffect(
            state = hazeState,
            style = HazeStyle(
                backgroundColor = Espresso50,
                tint = HazeTint(tint),
                blurRadius = blurRadius,
                noiseFactor = noiseFactor,
                fallbackTint = HazeTint(fallbackColor)
            )
        )
    } else {
        clipped.background(fallbackColor)
    }

    return blurred.background(
        brush = Brush.verticalGradient(
            colors = listOf(
                Color.White.copy(alpha = 0.30f),
                Color.White.copy(alpha = 0.06f),
                Espresso100.copy(alpha = 0.14f)
            )
        )
    )
}
