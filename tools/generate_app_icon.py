"""Generate Android launcher assets from the Flippy Phone Launcher logo.

Requires Pillow. Run from the repository root: python3 tools/generate_app_icon.py
"""

from pathlib import Path

from PIL import Image, ImageDraw, ImageOps


ROOT = Path(__file__).resolve().parents[1]
SOURCE = ROOT / "docs/assets/flippy-logo.png"
RES = ROOT / "app/src/main/res"
BACKGROUND_HEX = "#FBEDD0"


def artwork():
    with Image.open(SOURCE) as source:
        source = ImageOps.exif_transpose(source).convert("RGBA")
        if source.size[0] < 512 or source.size[1] < 512:
            raise ValueError("Expected at least 512 x 512 Flippy Phone Launcher artwork")
        return source


def render(tile, size, fraction, circular=False):
    canvas = Image.new("RGBA", (size, size), BACKGROUND_HEX)
    edge = round(size * fraction)
    scaled = tile.resize((edge, edge), Image.Resampling.LANCZOS)
    canvas.alpha_composite(scaled, ((size - edge) // 2, (size - edge) // 2))
    if circular:
        mask = Image.new("L", (size, size), 0)
        ImageDraw.Draw(mask).ellipse((0, 0, size - 1, size - 1), fill=255)
        canvas.putalpha(mask)
    return canvas


def main():
    tile = artwork()
    for density, size in [
        ("mdpi", 48), ("hdpi", 72), ("xhdpi", 96),
        ("xxhdpi", 144), ("xxxhdpi", 192),
    ]:
        directory = RES / f"mipmap-{density}"
        render(tile, size, 0.90).save(directory / "ic_launcher.png", optimize=True)
        render(tile, size, 0.90, circular=True).save(
            directory / "ic_launcher_round.png", optimize=True
        )

    foreground = Image.new("RGBA", (432, 432))
    scaled = tile.resize((272, 272), Image.Resampling.LANCZOS)
    foreground.alpha_composite(scaled, (80, 80))
    directory = RES / "drawable-xxxhdpi"
    directory.mkdir(exist_ok=True)
    foreground.save(directory / "ic_launcher_artwork.png", optimize=True)


if __name__ == "__main__":
    main()
