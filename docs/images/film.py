"""Turns the frames shot by the game test class Film into the moving pictures of the README.

    NPCTRANSLATOR_FILM=<folder> ./gradlew runClientGameTest -Pmc=26.4
    python docs/images/film.py <folder>

Needs Pillow. The cursor, the pressed key and the language are drawn here: a screenshot does not show them.
"""
import sys
from pathlib import Path

from PIL import Image, ImageDraw, ImageFont

# Part of the 854x480 window, and how many times it is enlarged.
SCENES = {
    "items": ((214, 64, 694, 480), 1),
    "talk": ((0, 0, 854, 480), 1),
    "sign": ((214, 96, 641, 336), 2),
    "looks": ((0, 0, 854, 480), 1),
}
LAST_FRAME_MS = 1500
CURSOR = [(0, 0), (0, 16), (4, 12), (7, 19), (10, 18), (7, 11), (12, 11)]


def bold(size):
    # Pillow's own font has no ü, ç or ñ.
    for name in ("arialbd.ttf", "Arial Bold.ttf", "DejaVuSans-Bold.ttf"):
        try:
            return ImageFont.truetype(name, size)
        except OSError:
            pass
    sys.exit("No bold font found. Add the name of one to bold().")


def label(draw, text, x, y, size, fill, ink):
    font = bold(size)
    left, top, right, bottom = draw.textbbox((0, 0), text, font=font)
    width = max(right - left, size) + size
    height = size + size // 2 + 4
    draw.rounded_rectangle((x, y + 3, x + width, y + height + 3), 6, fill="#00000090")
    draw.rounded_rectangle((x, y, x + width, y + height), 6, fill=fill)
    draw.text((x + width / 2, y + height / 2), text, font=font, fill=ink, anchor="mm")


def picture(folder, row, box, scale):
    name, _, x, y, key, caption = row
    image = Image.open(folder / f"{name}.png").convert("RGB").crop(box)
    if scale > 1:
        image = image.resize((image.width * scale, image.height * scale), Image.NEAREST)
    draw = ImageDraw.Draw(image, "RGBA")
    if int(x) >= 0:
        at = ((int(x) - box[0]) * scale, (int(y) - box[1]) * scale)
        draw.polygon([(at[0] + px, at[1] + py) for px, py in CURSOR], fill="white", outline="black")
    if caption:
        label(draw, caption, 12, 12, 18, "#1f6feb", "white")
    if key:
        label(draw, key, 12, image.height - 62, 30, "#f4f4f4", "#222222")
    return image


def main(source):
    for scene, (box, scale) in SCENES.items():
        folder = source / scene
        rows = [line.split("\t") for line in (folder / "frames.tsv").read_text(encoding="utf-8").splitlines()]
        pictures, durations = [], []
        for row, following in zip(rows, rows[1:] + [None]):
            shown = picture(folder, row, box, scale)
            lasts = int(following[1]) - int(row[1]) if following else LAST_FRAME_MS
            if pictures and pictures[-1].tobytes() == shown.tobytes():
                durations[-1] += lasts
            else:
                pictures.append(shown)
                durations.append(lasts)
        out = Path(__file__).parent / f"{scene}.webp"
        pictures[0].save(out, save_all=True, append_images=pictures[1:], duration=durations, loop=0, quality=80, method=6)
        print(f"{out.name}: {len(pictures)} frames, {sum(durations) / 1000:.1f} s, {out.stat().st_size / 1024:.0f} KB, {pictures[0].size}")


if __name__ == "__main__":
    main(Path(sys.argv[1]))
