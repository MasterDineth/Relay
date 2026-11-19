package app.relay.chat.ui.theme

import android.app.Activity
import android.graphics.Color as AndroidColor
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat

import androidx.compose.material3.ColorScheme
import androidx.compose.ui.graphics.Color
import app.relay.chat.ui.Accents

val LightWarmEspressoScheme = lightColorScheme(
    primary = Espresso900,
    onPrimary = SurfaceLowest,
    primaryContainer = Espresso600,
    onPrimaryContainer = Espresso50,
    secondary = Espresso700,
    onSecondary = SurfaceLowest,
    secondaryContainer = SecondaryContainer,
    onSecondaryContainer = OnSecondaryContainer,
    tertiary = Espresso500,
    onTertiary = SurfaceLowest,
    background = Espresso50,
    onBackground = Espresso950,
    surface = SurfaceLowest,
    onSurface = Espresso950,
    surfaceVariant = Espresso100,
    onSurfaceVariant = Espresso700,
    surfaceContainer = Espresso100,
    surfaceContainerLow = SurfaceLow,
    surfaceContainerLowest = SurfaceLowest,
    surfaceContainerHigh = Espresso200,
    surfaceContainerHighest = Espresso300,
    outline = Espresso400,
    outlineVariant = Espresso200
)

val DarkRoastEspressoScheme = darkColorScheme(
    primary = DarkPrimary,
    onPrimary = OnDarkPrimary,
    primaryContainer = DarkTonal,
    onPrimaryContainer = DarkOnSurface,
    secondary = DarkPrimary,
    onSecondary = DarkCanvas,
    secondaryContainer = DarkTonal,
    onSecondaryContainer = DarkOnSurfaceVariant,
    tertiary = Espresso400,
    onTertiary = DarkCanvas,
    background = DarkCanvas,
    onBackground = DarkOnSurface,
    surface = DarkSurfaceLowest,
    onSurface = DarkOnSurface,
    surfaceVariant = DarkTonal,
    onSurfaceVariant = DarkOnSurfaceVariant,
    surfaceContainer = DarkTonal,
    surfaceContainerLow = DarkSurfaceLow,
    surfaceContainerLowest = DarkSurfaceLowest,
    surfaceContainerHigh = DarkBorder,
    surfaceContainerHighest = Espresso800,
    outline = DarkBorder,
    outlineVariant = DarkBorder
)

fun getSchemeForAccent(darkTheme: Boolean, accentId: String?): ColorScheme {
    val id = accentId?.lowercase() ?: Accents.ESPRESSO
    val accentColor = Color(Accents.color(id))
    return if (darkTheme) {
        val darkAccent = when (id) {
            Accents.TERRACOTTA -> Color(0xFFFFB4A1)
            Accents.CARAMEL -> Color(0xFFFFB77B)
            Accents.COCOA -> Color(0xFFD7C2B9)
            Accents.OLIVE -> Color(0xFFB8CD9D)
            Accents.INK -> Color(0xFFE6E1E5)
            else -> DarkPrimary
        }
        DarkRoastEspressoScheme.copy(
            primary = darkAccent,
            secondary = darkAccent,
            tertiary = darkAccent
        )
    } else {
        val lightPrimary = if (id == Accents.ESPRESSO) Espresso900 else accentColor
        LightWarmEspressoScheme.copy(
            primary = lightPrimary,
            secondary = lightPrimary,
            tertiary = lightPrimary
        )
    }
}

@Composable
fun RelayTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    accentId: String = Accents.ESPRESSO,
    content: @Composable () -> Unit
) {
    val colorScheme = getSchemeForAccent(darkTheme, accentId)

    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window ?: return@SideEffect
            @Suppress("DEPRECATION")
            window.statusBarColor = AndroidColor.TRANSPARENT
            @Suppress("DEPRECATION")
            window.navigationBarColor = AndroidColor.TRANSPARENT
            val insetsController = WindowCompat.getInsetsController(window, view)
            insetsController.isAppearanceLightStatusBars = !darkTheme
            insetsController.isAppearanceLightNavigationBars = !darkTheme
        }
    }

    MaterialTheme(
        colorScheme = colorScheme,
        typography = RelayTypography,
        shapes = RelayShapes,
        content = content
    )
}
