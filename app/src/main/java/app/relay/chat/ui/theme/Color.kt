package app.relay.chat.ui.theme

import androidx.compose.ui.graphics.Color

// Light Theme (Warm Espresso — Material 3 Expressive Standard Contrast)
val Espresso50 = Color(0xFFF7F2EC) // Main warm canvas providing crisp separation for white cards & soft glass
val Espresso100 = Color(0xFFEFE6DC) // SurfaceContainer: tonal pills, search inputs, inactive connected segments
val Espresso200 = Color(0xFFE4D5C7) // SurfaceContainerHigh: inactive switch tracks, subtle highlights
val Espresso300 = Color(0xFFD4BFA9) // SurfaceContainerHighest: shimmer highlight, unstarred tint
val Espresso400 = Color(0xFF7B5E4E) // Accessible muted text: placeholders, timestamps, hints (>= 4.5:1 Standard Contrast)
val Espresso500 = Color(0xFF6D4C3B) // Secondary accent, blinking caret, route subtitles (>= 5.5:1 Standard Contrast)
val Espresso600 = Color(0xFF5D4037) // primaryContainer
val Espresso700 = Color(0xFF4E342E) // onSurfaceVariant: secondary body text and icon tint (>= 8.5:1)
val Espresso800 = Color(0xFF3F2924) // Pressed / high-emphasis tonal icon & text state
val Espresso900 = Color(0xFF36201C) // Primary fill: user bubbles, active connected segments, primary pill CTAs
val Espresso950 = Color(0xFF1E110E) // onSurface: primary headings & high-contrast body text

val SurfaceLowest = Color(0xFFFFFFFF) // Elevated cards, combined card list items, focused glass core
val SurfaceLow = Color(0xFFFBF8F4) // SurfaceContainerLow
val SecondaryContainer = Color(0xFFF8CFC0) // Expressive warm terracotta container
val OnSecondaryContainer = Color(0xFF543326) // Accessible Standard Contrast foreground on SecondaryContainer

// Soft Glass Backdrop Tokens (calibrated for >= 4.5:1 Standard Contrast over both dark code and light canvas)
val SoftGlassTint = Color(0xFFF4EDE5)
val SoftGlassElevatedTint = Color(0xFFFCFAF7)
val SoftGlassSheenTop = Color(0xFFFFFFFF)

// Dark Theme (Dark Roast Espresso)
val DarkCanvas = Color(0xFF16100E)
val DarkSurfaceLow = Color(0xFF1C1411)
val DarkSurfaceLowest = Color(0xFF221815)
val DarkTonal = Color(0xFF2C201C)
val DarkBorder = Color(0xFF3D2D27)
val DarkPrimary = Color(0xFFD7CCC8)
val OnDarkPrimary = Color(0xFF231512)
val DarkOnSurface = Color(0xFFF5EFE8)
val DarkOnSurfaceVariant = Color(0xFFDBC0AD)

// Semantic Status & File Type Colors
val StatusOnline = Color(0xFF10B981) // Emerald active route dot
val StatusStreaming = Color(0xFFD97706) // Amber live token dot, shimmer card accent
val StatusStreamingBorder = Color(0xFFFDE68A)
val StatusStop = Color(0xFFB91C1C) // Crimson stop-streaming button fill

val BadgeDocx = Color(0xFF1D4ED8)
val BadgePptx = Color(0xFFD97706)
val BadgePdf = Color(0xFFDC2626)
val BadgeXlsx = Color(0xFF059669)
