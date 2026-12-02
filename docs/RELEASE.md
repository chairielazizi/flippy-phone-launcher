# Release, FOSS Audit & Distribution Guide

This guide covers reproducible release signing, the 100% FOSS dependency audit, Obtainium setup, and F-Droid / Droid-ify submission for **Flippy Phone Launcher** (`io.github.chairielazizi.flippylauncher`).

---

## 1. FOSS & Reproducibility Audit

Verified against [`gradle/libs.versions.toml`](../gradle/libs.versions.toml), [`app/build.gradle.kts`](../app/build.gradle.kts), [`keyboard-floris/build.gradle.kts`](../keyboard-floris/build.gradle.kts), [`settings.gradle.kts`](../settings.gradle.kts), and [`app/src/main/AndroidManifest.xml`](../app/src/main/AndroidManifest.xml):

- **Zero `INTERNET` permission**: Fully offline; zero telemetry, analytics, crash reporting, ads, or billing SDKs.
- **Zero proprietary SDKs**: No Google Play Services (`com.google.android.gms`), Firebase, or Play Billing artifacts.
- **Zero vendored binary blobs**: No `.aar` or third-party `.jar` libraries committed to the repository (only `gradle/wrapper/gradle-wrapper.jar`).
- **Google `DEPENDENCY_INFO_BLOCK` stripped**: `app/build.gradle.kts` sets `dependenciesInfo { includeInApk = false; includeInBundle = false }`, and `.github/workflows/release.yml` fails the release if `DEPENDENCY_INFO_BLOCK` appears in the built APK.
- **Debug-only LeakCanary**: `com.squareup.leakcanary:leakcanary-android` is declared via `debugImplementation` only and excluded from release APKs.
- **Repositories**: Strictly `google()` and `mavenCentral()` (plus `gradlePluginPortal()` for Gradle plugins).

### Runtime Dependencies (Release APK)

| Dependency | Version | Repository | License |
| --- | --- | --- | --- |
| `androidx.*` (Compose BOM `2026.08.00`, Material3 `1.4.0`, Activity, AppCompat, Core KTX, DataStore, Lifecycle, Navigation, Window) | Managed via `libs.versions.toml` | Google Maven | Apache-2.0 |
| `dev.chrisbanes.haze:haze` & `haze-materials` | `1.7.3` | Maven Central | Apache-2.0 |
| `com.darkrockstudios:symspellkt` | `3.4.0` | Maven Central | MIT |
| `org.k3lp:k3lp-core` | `0.1.0` | Maven Central | Apache-2.0 |
| `io.github.reactivecircus.cache4k:cache4k` | `0.14.0` | Maven Central | Apache-2.0 |
| `org.jetbrains.kotlinx:kotlinx-serialization-json` | `1.7.3` | Maven Central | Apache-2.0 |
| `dev.rikka.shizuku:api` & `provider` | `13.1.5` | Maven Central | MIT |

---

## 2. Reproducible Release Signing Setup (GitHub Actions)

[`.github/workflows/release.yml`](../.github/workflows/release.yml) runs on any pushed `v*` tag (or manual `workflow_dispatch`), verifies that the tag matches `versionName` in `app/build.gradle.kts`, runs the full unit test suite, builds a signed R8-optimized release APK, verifies the signature and absence of `DEPENDENCY_INFO_BLOCK`, computes `SHA-256`, and uploads both:

- `FlippyPhoneLauncher-<version>.apk`
- `FlippyPhoneLauncher-<version>.apk.sha256`

### One-Time Keystore & GitHub Secrets Setup

1. Generate a dedicated release keystore (keep this file backed up safely offline — never commit it to Git):
   ```powershell
   keytool -genkeypair -v -keystore flippy-release.jks -alias flippy -keyalg RSA -keysize 4096 -validity 10000
   ```
2. Base64-encode the keystore:
   ```powershell
   [Convert]::ToBase64String([IO.File]::ReadAllBytes("flippy-release.jks")) | Set-Clipboard
   ```
3. In GitHub **Repository Settings → Secrets and variables → Actions**, add:
   - `RELEASE_KEYSTORE_BASE64` — base64 string from step 2
   - `RELEASE_KEYSTORE_PASSWORD` — keystore password
   - `RELEASE_KEY_ALIAS` — `flippy`
   - `RELEASE_KEY_PASSWORD` — key password

### Cutting a Release (e.g. `v1.0.0`)

1. Update `versionCode` and `versionName` in [`app/build.gradle.kts`](../app/build.gradle.kts) (e.g., `versionCode = 1`, `versionName = "1.0.0"`), and add matching changelog text at `fastlane/metadata/android/en-US/changelogs/<versionCode>.txt`.
2. Commit and push to `main`:
   ```powershell
   git commit -m "chore: prepare v1.0.0 release"
   git push origin main
   ```
3. Tag and push:
   ```powershell
   git tag -a v1.0.0 -m "Flippy Phone Launcher v1.0.0"
   git push origin v1.0.0
   ```

---

## 3. Obtainium Setup

Users can track and auto-update Flippy Phone Launcher directly from GitHub Releases via [Obtainium](https://github.com/ImranR98/Obtainium):

- **App Source URL**: `https://github.com/chairielazizi/flippy-phone-launcher`
- **Filter APKs by Regular Expression**: `FlippyPhoneLauncher-.*\.apk$`
- **Include prereleases**: Off for stable (`v1.0.0`), On for beta tags (`v1.0.0-beta.1`)

---

## 4. F-Droid / Droid-ify Submission Recipe

Fastlane metadata is maintained in [`fastlane/metadata/android/en-US/`](../fastlane/metadata/android/en-US/) (`title.txt`, `short_description.txt`, `full_description.txt`, `changelogs/`, `images/icon.png`). Before opening the F-Droid merge request, add Z Flip 5 cover & companion screenshots to `fastlane/metadata/android/en-US/images/phoneScreenshots/`.

Submit the following metadata file as `metadata/io.github.chairielazizi.flippylauncher.yml` to [`fdroid/fdroiddata`](https://gitlab.com/fdroid/fdroiddata) after publishing the `v1.0.0` GitHub Release:

```yaml
Categories:
  - System
  - Theming
License: MIT
AuthorName: chairielazizi
SourceCode: https://github.com/chairielazizi/flippy-phone-launcher
IssueTracker: https://github.com/chairielazizi/flippy-phone-launcher/issues
Changelog: https://github.com/chairielazizi/flippy-phone-launcher/releases

AutoName: Flippy Phone Launcher

RepoType: git
Repo: https://github.com/chairielazizi/flippy-phone-launcher.git
Binaries: https://github.com/chairielazizi/flippy-phone-launcher/releases/download/v%v/FlippyPhoneLauncher-%v.apk

Builds:
  - versionName: 1.0.0
    versionCode: 1
    commit: v1.0.0
    subdir: app
    gradle:
      - yes
    output: build/outputs/apk/release/app-release-unsigned.apk

AutoUpdateMode: Version v%v
UpdateCheckMode: Tags ^v[0-9]+\.[0-9]+\.[0-9]+$
CurrentVersion: 1.0.0
CurrentVersionCode: 1
```

> **Reproducible Builds Note**: Because `Binaries` points to the signed GitHub Release APK, F-Droid will compile the unsigned APK from tag `v1.0.0`, compare every entry byte-for-byte against the GitHub Release APK (using `fdroid verify`), and distribute the developer-signed APK if reproducible — allowing seamless cross-updates between GitHub / Obtainium and F-Droid.
