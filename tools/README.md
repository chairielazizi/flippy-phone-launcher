# `tools/`

Python maintenance utilities and unit tests for versioning and launcher icon generation.

## What This Folder Holds

| File | Responsibility |
| --- | --- |
| `bump_version.py` | Validates semantic/beta version strings and increments `versionCode` + updates `versionName` in `app/build.gradle.kts` |
| `generate_app_icon.py` | Crops, masks, and exports adaptive and legacy density launcher icons from `assets/` into `app/src/main/res/` (update `SOURCE` once the new Flippy Phone Launcher icon artwork is added) |
| `test_bump_version.py` | Unit tests for `bump_version.py` (`python3 -m unittest tools/test_bump_version.py`) |
| `test_generate_app_icon.py` | Unit tests verifying source dimensions, alpha masking, and output icon sizes |
