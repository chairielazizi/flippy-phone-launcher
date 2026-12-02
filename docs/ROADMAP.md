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

## Phase 4 — Future Enhancements (Post-v1)
- [ ] Free-form editable 6×5 home grid with drag-to-folder and custom clockface layouts
- [ ] "Continue app after closing" chip (`PACKAGE_USAGE_STATS`)
- [ ] Edge lighting for incoming notifications & custom VoIP caller ID screen
- [ ] Multi-brand clamshell support (Motorola RAZR, OPPO Find N Flip, Vivo X Flip)
