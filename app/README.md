# `:app` Module

## What This Module Does

The `:app` module (`io.github.chairielazizi.flippylauncher`) is the **complete Android application** that ships on your foldable phone (`minSdk 34`, `compileSdk 37`).

Because foldable OEMs do not allow third-party apps to replace the built-in outer cover launcher through normal Android Home intents, `:app` solves the problem in two halves working side by side:
1. **The Inner-Screen Companion App**: A Galaxy Studio (One UI 8-inspired) Compose app (`MainActivity` -> `AppShell`) where you grant permissions, customize your wallpaper, dock, categories, DPI, and widgets, and toggle the cover engine.
2. **The Outer-Screen Cover Desktop**: A background runtime (`ForegroundService` + `CoverAccessibilityService`) that detects the phone's secondary cover display, watches the hinge fold angle and lock screen, and projects an interactive Compose homescreen (`TYPE_ACCESSIBILITY_OVERLAY`) directly onto the outer display.

---

## Module Contents Guide

| Path | Role | Key Contents |
| --- | --- | --- |
| `src/main/java/io/github/chairielazizi/flippylauncher/` | Application Kotlin source | `MainActivity`, `coverwidgets/`, `datastore/`, `helpers/`, `ime/`, `keyboard/`, `mirror/`, `models/`, `notifications/`, `overlay/`, `receivers/`, `repository/`, `shizuku/`, `ui/` |
| `src/main/AndroidManifest.xml` | Component & permission wiring | Services, `BootCompletedReceiver`, `ExternalActionReceiver`, activities, `<queries>`, permissions |
| `src/main/assets/` | Bundled static assets | `english_words.bin`, `english_bigrams.bin`, `DICTIONARY_LICENSE.txt` |
| `src/main/res/` | Android resources | Strings, themes, service XML configs, icons |
| `src/test/` & `src/androidTest/` | Test suites | JUnit 4, Robolectric, MockK, and instrumented tests |
| `build.gradle.kts` | Module build script | Dependencies, Compose/Kotlin setup, release signing hooks, `guardRemovedHomeScreen` |

---

## Architecture & Data Flow

```mermaid
flowchart LR
    Inner["Inner Phone Screen (MainActivity & AppShell)"] -->|"saves settings"| Store["datastore (LauncherSettingsStore)"]
    Inner -->|"starts / stops"| Engine["overlay (ForegroundService)"]
    Receivers["receivers & helpers (Display, Fold, Lock, Boot, ExternalAction)"] -->|"lifecycle & state signals"| Engine
    Notifs["notifications (CoverNotificationListenerService)"] -->|"notifications & media"| Launcher["ui/launcher (Cover Desktop)"]
    Notifs -->|"call suppression state"| Engine
    Repo["repository (App Scanner)"] -->|"cached AppModel list"| Launcher
    Store -->|"Flow of LauncherSettings"| Engine
    Engine -->|"hosts TYPE_ACCESSIBILITY_OVERLAY"| Surface["CoverAccessibilityService + CoverComposeSurface"]
    Surface --> Launcher
    Launcher -->|"typing & predictions"| Input["overlay/input + ime + :keyboard-floris"]
    Launcher -->|"launches apps on cover display"| Controllers["ui/controllers (CoverAppLauncher)"]
    Launcher -->|"mirrors inner display"| Mirror["mirror (ProjectionService + CoverMirrorActivity)"]
```

---

## Works Hand-in-Hand With

| Module | Relationship | Link |
| --- | --- | --- |
| `:keyboard-floris` | Library module providing the Floris-inspired keyboard UI, layout parser, editor bridge, and NLP prediction engines | [keyboard-floris](../keyboard-floris/README.md) |
| `docs/ARCHITECTURE.md` | System architecture, SDK baseline, and FOSS distribution posture | [ARCHITECTURE.md](../docs/ARCHITECTURE.md) |
| `tools/` | Helper scripts that bump `versionCode`/`versionName` in `app/build.gradle.kts` and generate launcher icons into `app/src/main/res/` | [tools](../tools/README.md) |
