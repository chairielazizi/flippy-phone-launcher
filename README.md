<p align="center">
  <img src="docs/assets/flippy-logo.png" width="128" alt="Flippy Phone Launcher Logo" />
</p>

<h1 align="center">Flippy Phone Launcher</h1>

<p align="center">
  An open-source, native Android (<strong>Kotlin + Jetpack Compose</strong>) cover-screen launcher built for <strong>Samsung Galaxy Z Flip</strong> clamshell smartphones (<code>minSdk 34</code>, Android 14+).
</p>

Flippy Phone Launcher transforms the outer Flex Window into a full-featured, One UI-inspired launcher environment hosted via an accessibility overlay (`TYPE_ACCESSIBILITY_OVERLAY`) on the secondary hardware display (`DisplayManager`), paired with a modern **Galaxy Studio** companion app on the main inner screen.

---

## Screenshots

### Cover Screen (`748×720` Flex Window)

<p align="center">
  <img src="fastlane/metadata/android/en-US/images/phoneScreenshots/1.png" width="250" alt="Cover Home & Active Media" />
  <img src="fastlane/metadata/android/en-US/images/phoneScreenshots/2.png" width="250" alt="One UI Quick Settings Shade" />
  <img src="fastlane/metadata/android/en-US/images/phoneScreenshots/3.png" width="250" alt="Quick Settings Edit & Color Schemes" />
</p>
<p align="center">
  <img src="fastlane/metadata/android/en-US/images/phoneScreenshots/4.png" width="250" alt="Notifications Shade with Inline Expand" />
  <img src="fastlane/metadata/android/en-US/images/phoneScreenshots/5.png" width="250" alt="One UI-Style Cover Volume HUD" />
  <img src="fastlane/metadata/android/en-US/images/phoneScreenshots/6.png" width="250" alt="Overlay Search & Built-in Cover Keyboard" />
</p>

### Galaxy Studio Companion (`1080×2640` Inner Display)

<p align="center">
  <img src="fastlane/metadata/android/en-US/images/phoneScreenshots/7.png" width="220" alt="Galaxy Studio Dashboard" />
  <img src="fastlane/metadata/android/en-US/images/phoneScreenshots/8.png" width="220" alt="Appearance, Quick Settings Color & Shizuku Cover DPI" />
</p>

---

## Key Features

### Cover Screen Launcher & App Organization
- **Home & Lock Surface**: Live clock, date, charging icon & battery percentage, compact media widget, and a customizable 4-slot quick-launch dock (with an optional **Slot 4: All Apps** toggle).
- **App Grid & Custom Categories**:
  - 4×3 paged **All Apps** drawer with alphabetical scrub indicator.
  - **Custom Icon Categories**: Create, edit, and reorder custom app groups with 20+ vector icons. Custom categories scroll vertically for fast browsing while **All Apps** remains the final horizontal paged view.
- **Instant Overlay Search**: Search installed apps directly on the cover screen with live results and logos, with the keyboard overlaid cleanly at the bottom without distorting results, plus voice search support.

### One UI Shades, Volume HUD & Customizable Quick Settings
- **Corner Swipe Shades**: Swipe down from the **upper-left** for the **Notifications** shade and from the **upper-right** for **Quick Settings** — available both on Home and over foreground cover apps via a thin top shade bar.
- **Drag-and-Drop Quick Settings & Color Schemes**: 16 stock-style tiles (Wi-Fi, Sound Mode, Bluetooth, Auto-Rotate, Mobile Data, Flashlight, Screen Record, DND, Power Saving, Location, Airplane Mode, Hotspot, Dark Mode, Sleep, Mirror, Customize) with free-floating drag-and-drop reordering, direct 1-tap Shizuku toggling, and customizable **Quick Settings color schemes** (`Follow app`, `Blue`, `Mint`, `Amber`, `Rose`, `Monochrome`) editable both inline and in **Appearance**.
- **Cover Brightness & Auto-Brightness**: Dedicated brightness slider and auto-brightness toggle targeting Samsung's cover display settings (with Shizuku fallback on One UI 9).
- **Notifications Panel**: View active notifications, tap the inline expand chevron (`▾`/`▴`) to maximize full messages without launching the app, swipe an app header to dismiss all alerts from that app at once, hide/show ongoing notifications, or **Clear all** with a single header action.
- **One UI-Style Cover Volume HUD**: Intercepts physical volume key presses on the cover screen to display a vertical right-edge volume pill with quick mute toggle and 3-stream expansion (Media, Ringtone, Notifications).

### Media Controls & Idle Media Launcher
- **Live Media Page & Home Widget**: Automatically picks up currently playing music, podcasts, or video via `NotificationListenerService`, showing album art, track metadata, seekable progress slider, transport controls, Like/Favorite, and Shuffle.
- **Idle Media Picker & Default Media App**: When no media is playing, tapping **Open music app** or the Home media widget opens either your configured **Default media app** or an in-overlay **Choose media app** popup.

### Floating Controls, Triggers & Recent Apps
- **Floating Cover Pill**: Choose between a **movable circular floating pill** (adjustable `36dp–76dp` diameter) or a right-edge handle for one-tap Home, Back, Recents, and Quick Actions over any cover app.
- **Z Flip 5 Hardware-Aware Bottom Triggers**: Two configurable swipe-up trigger zones (e.g., **Recent Apps** + **Samsung Wallet**, **Home**, or **Off**) aligned inside the bottom-left folder tab clear of the Z Flip 5 dual camera lenses.
- **Unified Recent Apps**: Tracks recent apps across both the unfolded inner display (`Display.DEFAULT_DISPLAY`) and the cover display so switching between folded and unfolded keeps your recent apps in sync.

### Shizuku Cover Display Scaling (DPI)
- Built-in **Shizuku** integration (`wm density <dpi> -d <coverDisplayId>`) with one-tap presets (**Phone UI 360 DPI**, **Compact 320 DPI**, **Large 400 DPI**, **Reset Default**) plus custom DPI (`180–480`) and live DPI query.
- Solves tablet-mode UI issues on One UI 9 (such as Chromium/Brave showing a desktop tab strip on the cover screen) without affecting the inner display or requiring a PC.

### Screen Mirroring, Widgets & Cover Keyboard
- **Screen Mirroring**: `MediaProjection`-based mirroring (`mirror/`) to view and interact with inner-screen-only apps directly on the cover display.
- **Cover Widgets**: Host Android AppWidgets on the cover widget page and optional Samsung cover widgets.
- **Built-in Cover Keyboard**: Compact QWERTY/T9 accessibility keyboard with customizable height, haptics, one-handed anchoring, and per-app fallback to the Android system IME.
- **Automation API**: Exported `ExternalActionReceiver` intents for integration with Tasker, MacroDroid, or Bixby Routines.

### Galaxy Studio Companion App (Full View)
- **3-Tab Floating Navigation**: Streamlined **Studio**, **Customize**, and **System** tabs.
- **Studio Home**: Hardware-proportioned live Galaxy Z Flip cover bezel preview (`720×748` with dual-camera cutout), one-tap Start/Pause control, collapsible runtime diagnostics, Permissions & Default Media summary cards, and Quick Customize shortcuts.
- **Visual 2×2 Customize Hub**: Jump directly between **Wallpaper** (image/GIF/MP4/WebM with true cover-screen aspect-ratio cropper, zoom, dim, and blur), **Dock & Apps**, **Look & DPI**, and **Gestures**.
- **System & Health**: Live permission readiness ring, Shizuku Bridge status/grant card, Android 13+ restricted-settings unlock guidance, and About/diagnostics access.

---

## Setup & Permissions

On first launch, open the **System** tab to grant the required capabilities:

| Tier | Permission / Capability | Purpose |
|------|-------------------------|---------|
| **Required** | **Accessibility Service** (Cover Launcher) | Hosts the `TYPE_ACCESSIBILITY_OVERLAY` window on the cover display and tracks unified recent apps |
| **Required** | **Notification Access** | Powers the cover Notification shade, Clear All, and live Media Controls |
| **Required** | **Notifications (`POST_NOTIFICATIONS`)** | Keeps the cover foreground service active on Android 13+ |
| **Required** | **Battery Optimization Exemption** | Prevents One UI from putting the cover service to sleep |
| **Recommended** | **Input Accessibility Service** | Enables built-in cover keyboard text injection and fallback |
| **Optional** | **Shizuku** | Enables per-display Cover DPI scaling (`wm density`) and One UI 9 cover brightness sync |
| **Optional** | **Photos/Media, Microphone, Bluetooth** | Custom wallpaper imports, voice search, and direct Bluetooth Quick Settings control |

> **Android 13+ Sideload Note**: If Accessibility is grayed out for a sideloaded APK, open **App Info → ⋮ menu → Allow restricted settings**, then return to Accessibility settings.

---

## Architecture & Documentation

```
app/src/main/java/io/github/chairielazizi/flippylauncher/
├── datastore/       # DataStore Preferences, settings schema, wallpaper media import & JSON backup
├── helpers/         # CoverDisplayHelper, FoldPostureTracker, permissions & service helpers
├── mirror/          # MediaProjection screen mirroring & coordinate mapping
├── notifications/   # NotificationListenerService, media transport & call signals
├── overlay/         # AccessibilityService overlay hosting, ForegroundService, input & recents
├── shizuku/         # Shizuku Cover DPI presets & shell command bridge
└── ui/
    ├── appshell/    # 3-tab Galaxy Studio navigation shell & deep links
    ├── controllers/ # CoverAppLauncher (display-isolated Display 1 launches) & UnlockBridgeActivity
    ├── customize/   # 2×2 Customize hub, Wallpaper, Dock/Categories, Appearance/DPI, Input
    ├── dashboard/   # Flippy Studio home & live Z Flip cover bezel preview
    ├── launcher/    # Cover overlay UI (Home, Media, App Grid, Categories, Shades, Recents, Search)
    ├── permissions/ # System & Health onboarding screen
    ├── theme/       # Obsidian-slate & Sapphire palette + One UI 8 design system components
    └── widgets/     # Cover AppWidgetHost manager & picker
```

- [Architecture Guide](docs/ARCHITECTURE.md)
- [Roadmap](docs/ROADMAP.md)

---

## Build & Test

Requires Android Studio / Android SDK (`compileSdk 37`, `minSdk 34`) and JDK 17–21.

### Windows (PowerShell)
```powershell
# Run unit & Robolectric tests
.\gradlew.bat :app:testDebugUnitTest

# Run Android Lint
.\gradlew.bat :app:lintDebug

# Build debug APK
.\gradlew.bat :app:assembleDebug
```

### macOS / Linux
```bash
./gradlew :app:testDebugUnitTest :app:lintDebug :app:assembleDebug
```

---

## License

Released under the [MIT License](LICENSE).

---

## Fork & Attribution

This project is a fork of [`tyejaedon/Cover-Screen-OS`](https://github.com/tyejaedon/Cover-Screen-OS) (MIT License). Flippy Phone Launcher builds upon its accessibility-overlay foundation with a revamped Galaxy Studio companion UI, One UI Quick Settings & Notifications shades, custom icon app categories, unified recent apps, Shizuku cover DPI/brightness controls, `MediaProjection` screen mirroring, movable circular floating controls, hardware-aware Z Flip 5 bottom triggers, and exported automation intents.
