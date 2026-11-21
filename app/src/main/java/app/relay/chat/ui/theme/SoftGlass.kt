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
    backgroundColor: Color = Color.Unspecified,
    blurRadius: Dp = 26.dp,
    noiseFactor: Float = 0.06f
): Modifier {
    val clipped = this.clip(shape)
    val effectiveBg = if (backgroundColor != Color.Unspecified) backgroundColor else Espresso50
    val isDark = (0.299f * effectiveBg.red + 0.587f * effectiveBg.green + 0.114f * effectiveBg.blue) < 0.5f
    val blurred = if (hazeState != null) {
        clipped.hazeEffect(
            state = hazeState,
            style = HazeStyle(
                backgroundColor = effectiveBg,
                tint = HazeTint(tint),
                blurRadius = blurRadius,
                noiseFactor = noiseFactor,
                fallbackTint = HazeTint(fallbackColor)
            )
        )
    } else {
        clipped.background(fallbackColor)
    }

    val sheenTopAlpha = if (isDark) 0.08f else 0.36f
    val sheenMidAlpha = if (isDark) 0.02f else 0.06f
    val sheenBottom = if (backgroundColor != Color.Unspecified) {
        backgroundColor.copy(alpha = 0.14f)
    } else {
        Espresso200.copy(alpha = 0.14f)
    }

    return blurred.background(
        brush = Brush.verticalGradient(
            colors = listOf(
                SoftGlassSheenTop.copy(alpha = sheenTopAlpha),
                SoftGlassSheenTop.copy(alpha = sheenMidAlpha),
                sheenBottom
            )
        )
    )
}
