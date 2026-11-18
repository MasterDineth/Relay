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
 * Applies a Material 3 Expressive Standard Contrast soft frosted-glass backdrop blur using Haze.
 * Tuned with a deep 26-30.dp Gaussian blur and milky warm Espresso tint so foreground text and
 * icons maintain WCAG AA Standard Contrast (>= 4.5:1) over both dark code blocks and light canvas,
 * without any hard outlines.
 */
fun Modifier.softGlass(
    hazeState: HazeState?,
    shape: Shape,
    tint: Color = SoftGlassTint.copy(alpha = 0.74f),
    fallbackColor: Color = SoftGlassTint.copy(alpha = 0.94f),
    blurRadius: Dp = 26.dp,
    noiseFactor: Float = 0.06f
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
                SoftGlassSheenTop.copy(alpha = 0.36f),
                SoftGlassSheenTop.copy(alpha = 0.06f),
                Espresso200.copy(alpha = 0.14f)
            )
        )
    )
}
