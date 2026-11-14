# Relay Android Application - Kotlin & Jetpack Compose Specification

## Architecture & Language Boundary
- **Application**: Relay (`app.relay.chat`), a native Android AI chat client powered by OpenRouter[cite: 1].
- **Hybrid Stack Mandate**:
  - `app.relay.chat.core`, `app.relay.chat.engine`, and `app.relay.chat.data` MUST remain in Java[cite: 1] so existing business logic and unit tests remain stable.
  - All new and migrated code in `app.relay.chat.ui` MUST be written in **Kotlin** using **Jetpack Compose** and **Material 3** (`androidx.compose.material3`).
- **No Legacy XML**: Do not create new XML layouts, XML shape drawables, or `Fragment` subclasses. Migrate existing screens (`ChatFragment`, `HistoryFragment`, `SettingsFragment`, `OnboardingFragment`, `ModelSheet`, `RouteSheet`, `AttachSheet`)[cite: 1] into `@Composable` screens and Material 3 `ModalBottomSheet` / `ModalNavigationDrawer` components.

## Java-to-Kotlin Interop Rules
- **Reuse Core Parsers**: Render Markdown and generated file cards in Compose by consuming the existing Java `app.relay.chat.core.md.Md` tokenizer and `app.relay.chat.core.docs.FileBlocks` parser[cite: 1] rather than inventing incompatible regex parsers.
- **Unidirectional Data Flow**: Expose immutable UI state via `StateFlow` in `ChatViewModel.kt`. Never perform network I/O, SQLite operations (`Db`, `ChatStore`), or file exports (`PdfExporter`, `Docs`, `FileOps`)[cite: 1] inside `@Composable` functions.
- **Cancellation & Lifecycle**: Always route stop-generation actions through the active `CancelToken`[cite: 1] in `ChatEngine`[cite: 1].

## Build & Verification Mandate
- Every task must pass `./gradlew testDebugUnitTest assembleDebug`[cite: 1] before completion.
- Never break existing Java JUnit tests (`RouterTest`, `ChatCoreTest`, `MdTest`, `OpenRouterApiTest`, `MessageSegmentsTest`, `EngineHelpersTest`, `FileBlocksTest`, `FileNamesTest`, `DocsRoundTripTest`)[cite: 1].