# Relay UI Design Specification (Google Stitch Espresso & Material 3)

## 1. Color Tokens (`app.relay.chat.ui.theme.Color.kt`)
### Light Theme (Warm Espresso)
- `Espresso50 = Color(0xFFFBF8F5)` (Main canvas & top bar background)[cite: 2]
- `Espresso100 = Color(0xFFF5EFE8)` (Tonal circular buttons, model selector pill, inactive filter chips, search inputs, active skill tag)[cite: 2]
- `Espresso200 = Color(0xFFEBDCD0)` (1.dp hairline borders, inactive switch tracks, dividers)[cite: 2]
- `Espresso300 = Color(0xFFDBC0AD)` (Reasoning shimmer highlight, unstarred icon tint)[cite: 2]
- `Espresso400 = Color(0xFFB88E72)` (Timestamps, subtle hints, focused composer border)[cite: 2]
- `Espresso500 = Color(0xFF94664A)` (Blinking streaming caret, secondary warm accent)[cite: 2]
- `Espresso600 = Color(0xFF6D4C41)` (`primaryContainer`)[cite: 2]
- `Espresso700 = Color(0xFF5D4037)` (Secondary text and icon tint)[cite: 2]
- `Espresso800 = Color(0xFF4E342E)` (Pressed tonal states)[cite: 2]
- `Espresso900 = Color(0xFF3E2723)` (User message bubble fill, primary pill buttons, active filter chips, checked switch tracks)[cite: 2]
- `Espresso950 = Color(0xFF231512)` (Primary headings & high-contrast body text)[cite: 2]
- `SurfaceLowest = Color(0xFFFFFFFF)` (Composer pill, starter cards, completed thought cards, document cards, model modal)[cite: 2, 3]
- `SurfaceLow = Color(0xFFFDFBF9)` (Navigation drawer & attachment sheet background)[cite: 2]
- `SecondaryContainer = Color(0xFFFED7CA)`[cite: 2]
- `OnSecondaryContainer = Color(0xFF795C51)`[cite: 2]

### Dark Theme (Dark Roast Espresso)
- `DarkCanvas = Color(0xFF16100E)`
- `DarkSurfaceLow = Color(0xFF1C1411)`
- `DarkSurfaceLowest = Color(0xFF221815)`
- `DarkTonal = Color(0xFF2C201C)`
- `DarkBorder = Color(0xFF3D2D27)`
- `DarkPrimary = Color(0xFFD7CCC8)` with `OnDarkPrimary = Color(0xFF231512)`
- `DarkOnSurface = Color(0xFFF5EFE8)`

### Semantic Status & File Type Colors
- `StatusOnline = Color(0xFF10B981)` (Emerald active route dot)[cite: 2]
- `StatusStreaming = Color(0xFFD97706)` (Amber live token dot, shimmer card accent, `#FDE68A` border)[cite: 2]
- `StatusStop = Color(0xFFB91C1C)` (Crimson stop-streaming button fill)[cite: 2]
- `BadgeDocx = Color(0xFF1D4ED8)`[cite: 2]
- `BadgePptx = Color(0xFFD97706)`[cite: 2]
- `BadgePdf = Color(0xFFDC2626)`[cite: 2]
- `BadgeXlsx = Color(0xFF059669)`[cite: 2]

## 2. Typography (`app.relay.chat.ui.theme.Type.kt`)
- **Display & Headings**: `Plus Jakarta Sans` (SemiBold 600 / Bold 700, `-0.02.em` letter spacing)[cite: 2, 3].
- **Body & Chat Prose**: `Inter` (Regular 400 / Medium 500, `15.sp`–`16.sp`, `22.sp`–`24.sp` line height)[cite: 2].
- **Telemetry, Timestamps, Token Counts & Code**: `JetBrains Mono` (`11.sp`–`12.sp`)[cite: 2].

## 3. Component Shapes & Branding Rules
- **Branding**: Always use `"Relay"` (never `"MasterWork"`, `"OmniChat"`, or `"Alex Rivera"` from the HTML mockups)[cite: 2, 3].
- **Top Bar**: `44.dp` circular tonal menu button, centered `Auto · Balanced` pill (`CircleShape`, `1.dp` `Espresso200` border), `44.dp` circular tonal new-chat button[cite: 2, 3]. Omit the HTML prototype's `"Replay"` demo button[cite: 2].
- **User Bubble**: `RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp, bottomStart = 24.dp, bottomEnd = 4.dp)` filled with `Espresso900`[cite: 2].
- **Thought & File Cards**: `RoundedCornerShape(16.dp)` with `1.dp` border[cite: 2].
- **Starter Cards**: `RoundedCornerShape(24.dp)` on `SurfaceLowest` with `36.dp` `RoundedCornerShape(14.dp)` icon container[cite: 3].
- **Floating Composer**: `RoundedCornerShape(32.dp)` on `SurfaceLowest` with `1.dp` `Espresso200` border (`2.dp` `Espresso400` when focused) and `imePadding()`[cite: 2].