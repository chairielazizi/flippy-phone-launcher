# AGENTS.md

Machine-readable operating guide and repository protocol for AI coding agents and contributors working in **Flippy Phone Launcher**.
Human contributors should also read [README.md](README.md) and [CONTRIBUTING.md](CONTRIBUTING.md).

---

## 1. Project Identity & Purpose

Flippy Phone Launcher (`io.github.chairielazizi.flippylauncher`) is an open-source native Android cover-screen launcher built for clamshell foldable smartphones (such as the Samsung Galaxy Z Flip series).

Because OEMs restrict replacing the cover screen's default Home app, Flippy Phone Launcher operates primarily via an **accessibility-service-hosted overlay** (`TYPE_ACCESSIBILITY_OVERLAY`) attached to the secondary hardware display detected via `DisplayManager`, paired with a **Galaxy Studio** companion UI on the inner screen.

| Property          | Value                                                           |
|-------------------|-----------------------------------------------------------------|
| Application ID    | `io.github.chairielazizi.flippylauncher`                        |
| Language          | Kotlin `2.4.10`                                                 |
| AGP               | `9.5.3`                                                         |
| JDK               | 17–21 (CI uses JDK 21)                                          |
| Min / Target SDK  | `34` / `37` (`compileSdk = 37`)                                 |
| UI Framework      | Jetpack Compose (BOM `2026.08.00`), Material3 `1.4.0`           |
| Visual Effects    | Haze `1.7.3`                                                    |
| Privileged Bridge | Shizuku `13.1.5` (optional Cover DPI & One UI 9 brightness)     |
| Testing           | JUnit 4, Robolectric `4.16.1`, MockK `1.14.11`                  |
| Persistence       | DataStore Preferences + `kotlinx.serialization` JSON backup     |

---

## 2. Repository & Core Subsystems

```text
flippy-phone-launcher/
├── app/src/main/java/io/github/chairielazizi/flippylauncher/
│   ├── coverwidgets/   # Optional Samsung cover carousel AppWidget providers
│   ├── datastore/      # DataStore Preferences, wallpaper media limits, JSON backup
│   ├── helpers/        # CoverDisplayHelper, FoldPostureTracker, permissions, Quick Settings
│   ├── ime/            # CoverT9InputMethodService & IME settings
│   ├── keyboard/       # On-device NLP & voice input glue
│   ├── mirror/         # MediaProjection screen mirroring & touch forwarding
│   ├── models/         # AppModel, CoverNotificationModel
│   ├── notifications/  # NotificationListenerService, media controls, call-first matching
│   ├── overlay/        # ForegroundService, CoverAccessibilityService, launch/reclaim/suppression policies, input & surface hosts
│   ├── receivers/      # BootCompletedReceiver, LockStatusReceiver, ExternalActionReceiver
│   ├── repository/     # PackageManager app scanner
│   ├── shizuku/        # Per-display Cover DPI presets & Shizuku shell bridge
│   └── ui/             # Companion Galaxy Studio (appshell, dashboard, customize, permissions, about), cover launcher UI, controllers, widgets, theme
├── keyboard-floris/    # Library module: FlorisBoard-derived cover keyboard layouts & NLP engines
├── docs/               # Active architecture, roadmap, wallpaper media, and icon docs
└── tools/              # Local Python utilities (version bumping & icon generation)
```

### Architectural Rules
1. **Secondary Display Isolation**:
   - Never assume default display (`Display.DEFAULT_DISPLAY`). All cover UI and overlays must explicitly target the cover `Display` obtained from `DisplayManager`.
   - Activities launched onto the cover display must pass `ActivityOptions.makeBasic().setLaunchDisplayId(coverDisplayId)` and use `CoverAppLauncher` / `CoverLaunchCoordinator`.
   - When checking whether a resolved launcher activity is enabled, check runtime state via `PackageManager.getComponentEnabledSetting(componentName)` (not only static `ActivityInfo.enabled`) so dynamic-icon `<activity-alias>` apps (e.g., Morphe/ReVanced) launch properly.
2. **Overlay Stability**:
   - The overlay is hosted by `CoverAccessibilityService` using `WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY`.
   - Ensure touch dispatch, overlay suppression (app launch & call-first priority), and back-gesture handling cleanly yield focus to foreground cover apps and incoming calls.
3. **Folding Posture Awareness**:
   - Use Jetpack `WindowManager` (`FoldPostureTracker`) to determine posture (Flat, Half-Folded, Closed) and transition overlay state cleanly without main-thread stalls.

---

## 3. Canonical Quality Toolchain

Run these commands from the repository root on Windows (PowerShell):

```powershell
# 1. Unit & Robolectric tests (both modules)
.\gradlew.bat :app:testDebugUnitTest :keyboard-floris:testDebugUnitTest

# 2. Android Lint check
.\gradlew.bat :app:lintDebug

# 3. Debug APK assembly check
.\gradlew.bat :app:assembleDebug
```

### Single Test Execution (Token Efficient)
```powershell
.\gradlew.bat :app:testDebugUnitTest --tests "io.github.chairielazizi.flippylauncher.*TestClassName*"
```

---

## 4. Guardrails & Best Practices

- **Resource Cleanup**: Always unregister display listeners, broadcast receivers, and fold state collectors in `onDestroy()` / `onServiceDisconnected()`.
- **Battery Optimization**: Avoid heavy computation on the main thread during display change events; keep animations hardware-accelerated and pause animated wallpapers on screen-off / battery saver.
- **OEM Compat**: Account for Samsung One UI cover display behaviors (screen off / AOD handoff, Z Flip 5 camera cutout clearance, One UI 9 DPI/brightness quirks).
- **FOSS Posture**: Keep the app 100% FOSS — no proprietary tracking, ads, billing, or closed-source SDKs.

---

## 5. GitHub & Contribution Protocol

Consolidated workflow guidelines for contributors and automated agents:

- **Issues & Branches**:
  - For planned features or PR-based work, check or open an issue first and use a short, descriptive branch name (e.g., `fix/morphe-app-launch`, `feat/cover-dpi`, `docs/cleanup`).
  - Keep edits small, focused, and consistent with existing code style; avoid unrelated renames.
- **Commits & Pull Requests**:
  - Follow **Conventional Commits** (`fix:`, `feat:`, `docs:`, `chore:`, `refactor:`, `test:`, `style:`) with a concise imperative subject line and detailed body bullets explaining **what changed**, **why it changed**, and **which tests were run**.
  - Link related issues using closing keywords (e.g., `Closes #123`) when opening a PR.
- **Writing Style**:
  - Use plain, direct language with short bullets; avoid unnecessary jargon.
