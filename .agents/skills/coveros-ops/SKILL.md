---
name: coveros-ops
description: Operational runbooks, Robolectric test suite execution, display lifecycle verification, and overlay checks for Flippy Phone Launcher.
---

# Flippy Phone Launcher Operations Skill

This skill provides fast, low-token operational workflows for testing and validating Flippy Phone Launcher (`io.github.chairielazizi.flippylauncher`).

## 1. Fast Test Execution (Robolectric & Unit Tests)

Run concise test runs to verify overlay and lifecycle behaviors:

```powershell
# Run all unit and Robolectric tests across both modules
.\gradlew.bat :app:testDebugUnitTest :keyboard-floris:testDebugUnitTest --quiet
```

Target specific subsystems to reduce log noise and token usage:

```powershell
# Test overlay lifecycle and display management
.\gradlew.bat :app:testDebugUnitTest --tests "io.github.chairielazizi.flippylauncher.overlay.*"

# Test app launch controller and display targeting
.\gradlew.bat :app:testDebugUnitTest --tests "io.github.chairielazizi.flippylauncher.ui.controllers.*"

# Test launcher UI and widgets
.\gradlew.bat :app:testDebugUnitTest --tests "io.github.chairielazizi.flippylauncher.ui.launcher.*"

# Test notification listener pipeline
.\gradlew.bat :app:testDebugUnitTest --tests "io.github.chairielazizi.flippylauncher.notifications.*"
```

## 2. Compile & Resource Verification

Check Kotlin compilation and Compose UI compilation:

```powershell
.\gradlew.bat :app:assembleDebug -x test
```

## 3. Secondary Display & Accessibility Testing Checklist
When verifying features involving secondary displays:
- Confirm `DisplayManager.getDisplays()` filtering logic (`CoverDisplayHelper`).
- Verify `ActivityOptions.setLaunchDisplayId` is set when launching external apps onto the cover display (`CoverAppLauncher`).
- Verify runtime component enabled state (`PackageManager.getComponentEnabledSetting`) is respected for dynamic-icon `<activity-alias>` apps.
- Verify overlay parameters use `FLAG_NOT_TOUCH_MODAL` or `FLAG_NOT_FOCUSABLE` where appropriate to avoid trapping touches.
