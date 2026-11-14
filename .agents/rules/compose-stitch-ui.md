---
trigger: glob
globs: ["app/src/main/java/app/relay/chat/ui/**", "app/build.gradle"]
---

# Jetpack Compose & Stitch UI Rules

## Compose Engineering Standards
- **State Hoisting**: Keep screen composables stateless by accepting `UiState` and event lambdas (`onSend`, `onStop`, `onSelectModel`, `onToggleStar`, `onCreateSkill`, `onDownloadFile`, `onPreviewFile`).
- **Streaming Performance**:
  - In `LazyColumn`, assign stable keys (`key = { it.id }`) to every message item.
  - Isolate rapidly changing token text and blinking caret animations inside small child composables so token updates do not recompose the entire screen or top bar.
  - Auto-scroll to the bottom during active streaming only while the user is near the bottom; show a floating scroll-to-bottom button when scrolled up[cite: 2].
- **Edge-to-Edge & Keyboard Insets**: Configure `enableEdgeToEdge()` in `MainActivity.kt` and apply `WindowInsets.statusBars` to the top header and `WindowInsets.ime.union(WindowInsets.navigationBars)` to the floating composer dock.
- **No Emojis in Code**: Never include emoji characters in Kotlin source files, string constants, or comments. Use Material Icons (`Icons.Rounded.*` / `Icons.Outlined.*`) or custom Compose `Canvas` drawings.

## Functional Integration Requirements
- **Voice Input**: Wire the composer mic button to Android `SpeechRecognizer` (or existing voice capture) and animate the 4-bar amber waveform while listening[cite: 2].
- **Attachment & File Creation Sheet**:
  - Wire `Take a photo`, `Choose photos`, and `Attach a file` to `ActivityResultContracts` (`TakePicture`, `PickVisualMedia`, `OpenDocument`) feeding `AttachmentProcessor`[cite: 1, 2].
  - Wire `Word`, `Slides`, `PDF`, `Sheets`, and `Files` pills to `Skills.java` / `PromptBuilder.java` and display the active dismissible skill chip inside the composer dock[cite: 1, 2].
- **Model Routing Sheet**:
  - Bind `Auto` mode (`Speed`, `Balanced`, `Quality`, `Step up when needed`, `Allow paid models`) directly to `RoutePrefs`[cite: 1, 2].
  - Bind `Manual` mode search, capability chips (`All`, `Vision`, `Reasoning`, `Starred`), and star toggles directly to live `ModelStore` data and `Prefs`[cite: 1, 2].