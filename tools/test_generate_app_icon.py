"""Check generated Flippy Phone Launcher icon sizes and artwork. Requires Pillow."""

import unittest

from PIL import Image

from generate_app_icon import RES, SOURCE


class AppIconTest(unittest.TestCase):
    def test_logo_source_dimensions(self):
        with Image.open(SOURCE) as image:
            self.assertGreaterEqual(image.width, 512)
            self.assertGreaterEqual(image.height, 512)

    def test_legacy_density_sizes_and_round_transparency(self):
        for density, size in [
            ("mdpi", 48), ("hdpi", 72), ("xhdpi", 96),
            ("xxhdpi", 144), ("xxxhdpi", 192),
        ]:
            for name in ["ic_launcher", "ic_launcher_round"]:
                with self.subTest(density=density, name=name):
                    with Image.open(RES / f"mipmap-{density}" / f"{name}.png") as icon:
                        self.assertEqual(icon.size, (size, size))
                        if name.endswith("round"):
                            self.assertEqual(icon.convert("RGBA").getpixel((0, 0))[3], 0)

    def test_adaptive_foreground_exists(self):
        with Image.open(RES / "drawable-xxxhdpi/ic_launcher_artwork.png") as icon:
            self.assertEqual(icon.size, (432, 432))
            self.assertIsNotNone(icon.getbbox())


if __name__ == "__main__":
    unittest.main()
