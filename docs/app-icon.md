# App Icon

Launcher icon assets in `app/src/main/res/` are generated using `tools/generate_app_icon.py` (with unit tests in `tools/test_generate_app_icon.py`).

> **Note**: The legacy upstream `assets/coveros-icon.jpeg` artwork was removed while designing a new original icon for **Flippy Phone Launcher**. When the new icon artwork is ready, place it in `assets/`, update `SOURCE` in `tools/generate_app_icon.py`, and run:

```sh
python3 tools/generate_app_icon.py
python3 tools/test_generate_app_icon.py
```

`drawable/ic_launcher_fallback.xml` retains the vector fallback design. Check any updated icon on circular, rounded-square, and themed launcher masks on a device.
