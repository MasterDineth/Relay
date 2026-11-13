# Relay

A minimalist Android chat app for **free OpenRouter models**. Relay looks at every message, picks the model that
fits best, backs up with another model if the first one is busy, and steps up to a stronger one when a question needs
more reasoning. You can also pick any model yourself, send photos, attach documents, and have Relay create real
Word, PowerPoint, PDF and Excel files.

Java, XML views, Material 3. No Relay server: the phone talks straight to `openrouter.ai`.

## Run it

**Android Studio (easiest):** open this folder, let Gradle sync (it asks to install Android SDK 36 if missing),
connect a phone with USB debugging, press Run. JDK 17 or newer.

**Command line:** `./gradlew assembleDebug` then install `app/build/outputs/apk/debug/app-debug.apk`.

**No PC:** push the folder to GitHub. `.github/workflows/android.yml` runs the tests and builds an APK you can
download from the Actions tab (Artifacts).

First launch: paste your key from <https://openrouter.ai/keys>. It is checked, then stored encrypted
(Android Keystore). In OpenRouter's privacy settings, allow free models that may log prompts; otherwise free models
return "no endpoints found" errors.

## What it does

- **Auto routing:** local heuristics read the message (code, maths, analysis, documents, photos, length) and choose a
  tier, Fast, Balanced or Deep, then a model from the live catalog. Real benchmark numbers are used when OpenRouter
  provides them; otherwise parameter count, mixture-of-experts size, model family and recency.
- **Escalation:** a small model can reply with a hand-over marker and a stronger model takes over; **Think harder**
  re-runs an answer one tier up; failed or empty answers retry on a backup automatically (up to four attempts).
- **Manual mode:** searchable list of every model with Vision, Reasoning and Starred filters. Long-press hides a model.
- **Photos and files:** camera, gallery or file picker. PDFs, Word, PowerPoint, Excel and text files are read **on the
  device** (so no paid OCR plugin is ever triggered).
- **File creation:** ask for "a 6-slide deck on X" or "a Word report on Y". The model writes the content inside a
  `<file name="...">` block and Relay turns it into a real file with a card to open or share. Any answer can also be
  saved as Word, PDF, slides, a spreadsheet or Markdown from the `...` menu, with no extra request.
- **Chat:** streaming Markdown, code blocks with copy, collapsible reasoning, read aloud, voice input, history with
  search, pin, rename, share and swipe-to-delete with undo, light/dark/system theme, accent colours, haptics.

## Free-tier limits (as documented by OpenRouter when this was built; check openrouter.ai/docs)

About 20 requests per minute, and 50 requests per day on free models until you have bought $10 of credits, then 1000.
Relay therefore spends one request per answer: no "judge" model, no tool round-trips. Failed requests can count.

## How it is organised

```
app/src/main/java/app/relay/chat/
  core/    pure Java, no Android: markdown parser, DOCX/PPTX/XLSX writers, router, OpenRouter client, prompts
  data/    SQLite chat store, preferences, Keystore-backed key storage
  engine/  the generation pipeline, model catalog, photo/PDF/office reading, PDF export, file sharing
  ui/      screens, sheets, custom views (orb, segmented control), haptics, motion
```

The `core` package is deliberately free of Android classes so it is covered by fast JVM tests
(`./gradlew testDebugUnitTest`).

## Verification status

Checked in the build sandbox: **110 JVM unit tests pass**; every generated `.docx` and `.pptx` passes the official
schema validators and renders correctly in LibreOffice; spreadsheets recalculate with zero formula errors; the whole
app compiles against the real Android API (compile-SDK 36 classes) and against API 26 for symbol availability, with
library classes stubbed; every XML attribute, resource reference and `findViewById` id/type is cross-checked.

**Not verified:** a real Gradle/AGP build (the sandbox cannot reach Google's Maven repository) and running the app on a
device or emulator. Expect to fix a small thing or two on the very first build or run, and please report anything odd.

## Changing things

- Routing weights and heuristics: `core/route/` (`TaskProfiler`, `ModelScorer`, `ModelRouter`).
- Skills (the instructions added when you ask for files): `core/chat/Skills.java`.
- Look and feel: `res/values/colors.xml`, `themes.xml`, `styles.xml`; accents in `ui/Accents.java`.
- Versions: `build.gradle` (Android Gradle Plugin 8.13) and `app/build.gradle`. Android Studio may offer to upgrade
  to a newer Gradle plugin; that is optional.
