# `tools/`

Python maintenance utilities and unit tests for versioning and launcher icon generation.

## What This Folder Holds

| File | Responsibility |
| --- | --- |
| `bump_version.py` | Validates semantic/beta version strings and increments `versionCode` + updates `versionName` in `app/build.gradle.kts` |
| `generate_app_icon.py` | Exports adaptive (`ic_launcher_artwork.png`) and legacy density (`ic_launcher*.png`) launcher icons from `docs/assets/flippy-logo.png` into `app/src/main/res/` |
| `test_bump_version.py` | Unit tests for `bump_version.py` (`python3 -m unittest tools/test_bump_version.py`) |
| `test_generate_app_icon.py` | Unit tests verifying Flippy logo source dimensions, alpha masking, and output icon sizes |
