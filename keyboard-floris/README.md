# `:keyboard-floris` Module

## What This Folder Does

`:keyboard-floris` is Flippy Phone Launcher's self-contained keyboard engine module. Because the outer display of a clamshell phone (like a Galaxy Z Flip) is compact and nearly square, standard phone keyboards either clip off the edges or leave almost no room to read what you are typing.

This module acts as a miniaturized keyboard engine inspired by FlorisBoard:
- Stores **key maps** (QWERTY, T9 3×4 keypad, numbers, and two symbol pages) as JSON blueprints.
- Calculates **clamshell-friendly key sizes and one-handed margins** so every key fits comfortably under a thumb on the cover screen.
- Runs **on-device smart typing** (dictionary autocomplete, proximity-aware autocorrect, swipe/glide path matching, and predictive T9).
- Hands finished edits to whichever host is showing the keyboard—the Android IME service, the accessibility input overlay, or the cover launcher's search bar—through `CoverEditorBridge`.

## Module Structure

| Path | Core Purpose |
| --- | --- |
| `build.gradle.kts` & `src/main/AndroidManifest.xml` | Library module config (`io.github.chairielazizi.flippylauncher.keyboard.floris`), Compose, Kotlinx Serialization, and SymSpellKt dependencies |
| `src/main/java/.../keyboard/core/contracts/` | Framework-light enums, key models, candidates, and input actions (`KeyboardContracts.kt`) |
| `src/main/java/.../keyboard/floris/layout/` | Key codes, key descriptors, popup models, and cached JSON layout loader (`FlorisKeyData.kt`, `FlorisLayoutParser.kt`) |
| `src/main/java/.../keyboard/floris/` | Compose keyboard rendering, smartbar, popups, clamshell sizing, and `CoverEditorBridge` |
| `src/main/java/.../keyboard/nlp/` | Binary/compact tries, SymSpell autocorrect, DTW swipe decoder, QWERTY geometry, T9 predictive engine |
| `src/main/assets/ime/keyboard/org.florisboard.layouts/` | JSON keyboard layout blueprints (`qwerty.json`, `numeric/default.json`, `symbols/western.json`, `symbols2/western.json`, `t9/default.json`) |

## Data Flow Diagram

```mermaid
flowchart LR
    Assets["Layout JSON Assets"] --> Parser["layout (FlorisLayoutParser)"]
    Parser --> FlorisUI["floris (CoverFlorisKeyboardSurface)"]
    Contracts["core/contracts (KeyModel, InputAction)"] --> FlorisUI
    Contracts --> NLP["nlp (Trie / SymSpell / DTW / T9)"]
    FlorisUI -->|"Taps & Swipes"| InputMgr["floris (FlorisTextInputManager)"]
    InputMgr <-->|"Ranked CandidateWords"| NLP
    InputMgr -->|"Text Edits"| Bridge["floris (CoverEditorBridge)"]
    Bridge -->|"InputConnection or Callbacks"| AppHost[":app Hosts (IME / Overlay Input / Search)"]
```

## Works Hand-in-Hand With

| Component | Relationship |
| --- | --- |
| `:app` (`ime/`) | Binds `CoverEditorBridge` to Android `InputConnection` inside `CoverT9InputMethodService` |
| `:app` (`overlay/input/`) | Hosts `CoverFlorisKeyboardSurface` in the accessibility input overlay via `CoverOverlayInputCallbacks` |
| `:app` (`ui/launcher/`) | Embeds `SearchFlorisKeyboardHost` for cover-screen app search |
| `:app` (`keyboard/nlp/`) | Loads dictionary assets into `BinaryTrieDictionary` and `SymSpellAutocorrect` |
