# Flippy Phone Launcher — Roadmap

## Phase 0 — Fork Setup, Rebrand & Baseline (`minSdk 34`)
- [x] Fork `tyejaedon/Cover-Screen-OS` (MIT) into `flippy-phone-launcher` with fresh Git history
- [x] Configure `local.properties` for local Android SDK & verify baseline Gradle build
- [x] Rebrand app name to **Flippy Phone Launcher** and package ID to `io.github.chairielazizi.flippylauncher`
- [x] Keep `minSdk 34` (Android 14+ baseline)
- [x] Update `README.md`, `LICENSE` attribution, and deep-link scheme (`flippylauncher://`)
- [x] Verify debug APK installs and runs on Galaxy Z Flip 5

## Phase 1 — v1 Core Polish (Z Flip 5 Verified)
- [x] Verify cover desktop pager on Z Flip 5: Notifications, Lockscreen + Dock, `AppWidgetHost` Widgets, 4×3 App Grid
- [x] Verify Quick Settings, Media Panel, App Search, and `:keyboard-floris` (QWERTY / T9 / Glide / Voice)
- [x] Verify `UnlockBridgeActivity` biometric unlock flow & `OverlayReclaimPolicy` call-first protection
- [x] Add Android Lint / unit test / instrumented test CI checks
- [x] Fix runtime-enabled `<activity-alias>` app launches on Display 1 (e.g., Morphe-patched YouTube & YouTube Music)

## Phase 2 — Power Flip Cover Feature Parity
- [x] **Screen Mirroring (`MediaProjection` + `VirtualDisplay`):**
  - `ProjectionRequestActivity`, `ProjectionService` (`FOREGROUND_SERVICE_TYPE_MEDIA_PROJECTION`), and `CoverMirrorActivity`
  - Accessibility-driven touch/swipe forwarding into the mirrored display
- [x] **Exported Public Intent API (`ExternalActionReceiver`):**
  - `TOGGLE_AUTO_ROTATE`, `SET_AUTO_ROTATE`, `SHOW_RECENTS`, `OPEN_NOTIFICATIONS`, `LAUNCH_APP`
- [x] **Floating Dock / Edge Handle:**
  - Compact floating control pill / edge sidebar handle usable over cover apps
- [x] **Optional Samsung Cover Widgets:**
  - `com.samsung.android.appwidget.provider` metadata widgets (App Grid, Media, Quick Settings) for users who also want stock Samsung cover carousel integration
- [x] **Optional Shizuku Integration:**
  - Per-display Cover DPI scaling (`wm density <dpi> -d <coverDisplayId>`) and One UI 9 cover brightness sync

## Phase 3 — Release & F-Droid / Obtainium Distribution
- [x] Design & generate new Flippy Phone Launcher app icon (Folding Origami Windmill logo across adaptive/mipmap icons, README, and Fastlane)
- [x] Add `fastlane/metadata/android/en-US/` (title, descriptions, store icon, changelog; add Z Flip 5 cover screenshots before F-Droid submission)
- [x] Configure reproducible release signing in `.github/workflows/release.yml` & strip `dependenciesInfo` in `app/build.gradle.kts`
- [x] Audit dependencies for 100% FOSS compliance & prepare F-Droid / Obtainium recipe (`docs/RELEASE.md`)
- [x] Configure GitHub signing secrets & publish first GitHub Release (`v1.0.0`) for Obtainium and F-Droid MR

## Phase 3.5 — v1.1 Cover Shades, Volume HUD & Direct Toggles
- [x] **Notifications Shade Polish (`OverlayNotificationPanel`, `CoverNotificationListenerService`):**
  - Inline expand/collapse chevron (`▾` / `▴`) on each notification row to maximize full `EXTRA_BIG_TEXT`, `InboxStyle`, and `MessagingStyle` bodies without immediately launching the app
  - Swipe app icon/provider header row to dismiss all clearable notifications from that app at once
- [x] **Customizable Quick Settings Color Scheme (`QuickSettingsColorScheme`):**
  - Follow main app theme & accent by default (`FOLLOW_APP`), or choose a custom Quick Settings palette (`Blue`, `Mint`, `Amber`, `Rose`, `Monochrome`) in **Appearance** or inline Quick Settings **Edit** mode
- [x] **Direct Quick Settings Toggles & Auto-Rotate Fix (`QuickSettingsController`):**
  - Fix Auto-Rotate fallback & clean shade dismissal when opening system Settings
  - Direct 1-tap Shizuku toggling for Wi-Fi, Bluetooth, Mobile Data, Auto-Rotate, DND, Power Saving, Location, Airplane Mode, and Dark Mode, plus graceful Sound Mode cycling
- [x] **One UI-Style Cover Volume HUD (`CoverVolumeIndicatorOverlay`):**
  - Non-consuming physical volume key observer (`CoverAccessibilityService`) + `VOLUME_CHANGED_ACTION` / `RINGER_MODE_CHANGED_ACTION` listener rendering a floating vertical right-edge volume slider with mute toggle and 3-stream expansion
- [x] **Visual Showcase:** Capture Z Flip 5 cover & Galaxy Studio screenshots for Fastlane (`phoneScreenshots/`) and `README.md`

## Phase 3.6 — v1.2 Galaxy Studio UI Polish, Grid Pickers & Onboarding
- [x] **Global One UI Button System (`OneUIButton`):**
  - Replace flat, low-contrast `OutlinedButton` / stock Material buttons globally across Studio, Customize (`Dock`, `Appearance`, `Wallpaper`, `Input`), System (`Permissions`, `Support Actions`), `About`, and dialogs with cohesive One UI pill buttons featuring distinct tonal fills, crisp hairline borders, `SemiBold` typography, subtle elevation, and single-line labels
- [x] **Grid App Picker Popup Redesign (`DockAppPickerDialog`, `CategoryAppsPickerDialog`, `PerAppKeyboardStrategyDialog`):**
  - Rebuild app picker dialogs with distinct surface hierarchy separating the **header & footer** (`cardSurfaceVariant`) from the inset **scrollable content container** (`canvasBackground` + `cardSurface` tiles) and **search input** (`OneUIDialogSearchField`)
  - Switch dock & default media app selection from a thin single-column list to a **multi-column grid** (`LazyVerticalGrid`) with larger `48.dp` rounded app icons and bold, high-contrast labels
- [x] **Bottom Swipe-Up Trigger Choice Popup (`DockScreen`):**
  - Replace the cycling toggle pill in `BottomTriggerSelectorRow` with a single-line selector pill opening a radio-choice One UI dialog for `BottomBarAction` (`Recent apps`, `Samsung Wallet`, `Home`, `Off`)
- [x] **First-Time Welcome Home Overhaul (`WelcomeHomeTour`):**
  - Redesign the first-run onboarding sheet in `OneUITheme` with the Flippy Phone Launcher logo, step progress dots, and updated **Studio / Customize / System** 3-tab guidance
- [x] **Flippy Studio Home Brand & Layout Polish (`DashboardScreen`, `GalaxyStudioComponents`, `OneUIScaffold`, `TopBarStatusChip`):**
  - Display the Flippy Phone Launcher app logo in the Studio header and polish hero/bento/shortcut copy & layout so titles and status details do not awkwardly truncate
- [x] **Selected Photos Access Permission Fix (`AndroidManifest.xml`, `AppPermissionHelper`, `PermissionsScreen`):**
  - Declare `READ_MEDIA_IMAGES` and `READ_MEDIA_VIDEO` alongside `READ_MEDIA_VISUAL_USER_SELECTED`, request the full visual-media permission array so Android 14+ shows the system photo access prompt instead of silently auto-denying, treat limited photo access (`READ_MEDIA_VISUAL_USER_SELECTED`) as granted, and fall back to App Details if permanently denied

## Phase 4 — Future Enhancements (Post-v1.2)
- [ ] Free-form editable 6×5 home grid with drag-to-folder and custom clockface layouts
- [ ] "Continue app after closing" chip (`PACKAGE_USAGE_STATS`)
- [ ] Edge lighting for incoming notifications & custom VoIP caller ID screen
- [ ] Multi-brand clamshell support (Motorola RAZR, OPPO Find N Flip, Vivo X Flip)
