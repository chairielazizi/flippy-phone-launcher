# App Icon

**Flippy Phone Launcher** uses the **Folding Origami Windmill** spinner icon on a warm cream backdrop (`#FBEDD0`):

- **Master artwork (512×512)**: [`docs/assets/flippy-logo.png`](assets/flippy-logo.png)
- **Fastlane / F-Droid store icon (512×512)**: [`fastlane/metadata/android/en-US/images/icon.png`](../fastlane/metadata/android/en-US/images/icon.png)
- **Adaptive foreground**: [`app/src/main/res/drawable-xxxhdpi/ic_launcher_artwork.png`](../app/src/main/res/drawable-xxxhdpi/ic_launcher_artwork.png)
- **Adaptive background**: [`app/src/main/res/drawable/ic_launcher_background.xml`](../app/src/main/res/drawable/ic_launcher_background.xml) (`#FBEDD0`)
- **Legacy launcher densities**: `app/src/main/res/mipmap-{mdpi,hdpi,xhdpi,xxhdpi,xxxhdpi}/ic_launcher{,_round}.png`
- **Vector fallback**: [`app/src/main/res/drawable/ic_launcher_fallback.xml`](../app/src/main/res/drawable/ic_launcher_fallback.xml)

When updating the icon, regenerate all legacy densities (`mdpi` through `xxxhdpi`), update `ic_launcher_artwork.png` with safe adaptive-mask padding, and keep `docs/assets/flippy-logo.png` and `fastlane/metadata/android/en-US/images/icon.png` in sync. Check the icon on circular, squircle, rounded-square, and themed launcher masks on a device.
