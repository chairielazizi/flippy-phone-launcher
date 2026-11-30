# Flippy Phone Launcher — Architecture

**Package ID:** `io.github.chairielazizi.flippylauncher`
**Base:** Forked from [`tyejaedon/Cover-Screen-OS`](https://github.com/tyejaedon/Cover-Screen-OS) (MIT)
**Stack:** Pure Native Android — Kotlin + Jetpack Compose (`:app`, `:keyboard-floris`)
**Targets:** `minSdk 34` (Android 14+, Galaxy Z Flip 3–7 on One UI 6+) · Tested on Galaxy Z Flip 5
**License & Distribution:** MIT · 100% FOSS (GitHub Releases / Obtainium / F-Droid / Droid-ify)

---

## 1. High-Level Design

Flippy Phone Launcher combines the **accessibility-owned Compose cover surface** of `Cover-Screen-OS` with the **engineering and power-user features** of Power Flip Cover (`MediaProjection` screen mirroring, floating dock, exported intent API, and optional Samsung cover widgets), while keeping a strict **no-ads, no-tracking, no-billing, 100% FOSS** posture.

```mermaid
flowchart TD
    Companion["Inner Screen: MainActivity / AppShell (Compose)"] -->|"DataStore settings"| Engine["ForegroundService (specialUse)"]
    Signals["DisplayManager, FoldPostureTracker, Lock/Boot Receivers"] --> Engine
    Notifs["CoverNotificationListenerService"] -->|"Notifications, Media, Call state"| Engine
    Engine -->|"Show / Suppress / Reclaim"| A11y["CoverAccessibilityService (TYPE_ACCESSIBILITY_OVERLAY)"]
    A11y --> Surface["CoverComposeSurface (WindowManager + ComposeView)"]
    Surface --> CoverUI["Cover Desktop (Lock, Dock, Widgets, App Grid, QS, Media)"]
    CoverUI -->|"Launch app on cover display"| Launcher["CoverAppLauncher + UnlockBridgeActivity"]
    CoverUI -->|"Mirror main display (Phase 2)"| Mirror["ProjectionService (MediaProjection + VirtualDisplay)"]
    External["External Apps / Tasker / Bixby"] -->|"Public Intents"| Receiver["ExternalActionReceiver (Phase 2)"]
    Receiver --> Engine
```

---

## 2. Module Structure

* **`:app`** (`io.github.chairielazizi.flippylauncher`)
  * `datastore/` — `LauncherSettingsStore` (Preferences DataStore) + `kotlinx.serialization` JSON backup/export.
  * `helpers/` — `CoverDisplayHelper`, `FoldPostureTracker` (`androidx.window`), `QuickSettingsController`, `AppPermissionHelper`, `ForegroundServiceHelper`.
  * `notifications/` — `CoverNotificationListenerService` + `CallPackageMatchers` (feeds notification panel, media controls, and call-first overlay suppression).
  * `overlay/` — `ForegroundService`, `CoverAccessibilityService`, `LauncherOverlayHost`, `OverlayWindowController`, `CoverLaunchCoordinator`, `OverlayReclaimPolicy`, `OverlayTransientSignalPolicy`, `CoverComposeSurface`, and `overlay/input/` (`CoverInputAccessibilityService`).
  * `ime/` — `CoverT9InputMethodService` + `CoverImeSettingsActivity`.
  * `receivers/` — `BootCompletedReceiver` (`directBootAware`), `LockStatusReceiver`, and (Phase 2) exported `ExternalActionReceiver`.
  * `ui/` — Inner companion `appshell/` + `customize/` + `dashboard/`, cover desktop `launcher/`, `widgets/` (`AppWidgetHost`), `controllers/` (`CoverAppLauncher`, `UnlockBridgeActivity`), and `theme/oneui/`.
  * *(Phase 2)* `mirror/` — `ProjectionService`, `ProjectionRequestActivity`, `CoverMirrorActivity`.
* **`:keyboard-floris`** (`io.github.chairielazizi.flippylauncher.keyboard.floris`)
  * FlorisBoard-inspired Compose keyboard UI, JSON layout parser (`qwerty`, `t9`, `numeric`, `symbols`), and pure-Kotlin on-device NLP (`BinaryTrieDictionary`, `CompactTrieDictionary`, `SymSpellAutocorrect`, `DTWGlideDecoder`, `T9PredictiveEngine`).

---

## 3. SDK & Platform Baseline (`minSdk 34` / Android 14+)

Following upstream `Cover-Screen-OS`, the app targets **`minSdk 34` (Android 14+)**, which covers the Galaxy Z Flip 5/6/7 and Z Flip 3/4 on One UI 6+:

* **Typed Foreground Services:** Uses Android 14's `FOREGROUND_SERVICE_SPECIAL_USE` (launcher runtime) and `FOREGROUND_SERVICE_MEDIA_PROJECTION` (Phase 2 mirroring) directly without legacy API 30–33 `startForeground` fallbacks.
* **Runtime Permissions:** Standard `POST_NOTIFICATIONS`, `READ_MEDIA_VISUAL_USER_SELECTED`, and type-safe `Intent.getParcelableExtra(key, Class)` APIs are available unconditionally.

---

## 4. Distribution & FOSS Compliance

* **Zero proprietary SDKs:** No Google Mobile Services, no Firebase, no AdMob, no Play Billing, no PairIP.
* **GitHub Releases + Obtainium:** Signed release APKs published via GitHub Actions (`release.yml`) with semantic versioning.
* **F-Droid / Droid-ify readiness:**
  * 100% FOSS Gradle dependencies (Maven Central / Google Maven only, no non-free binaries).
  * Reproducible build configuration and `fastlane/metadata/android/en-US/` store metadata.
