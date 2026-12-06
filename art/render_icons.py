"""Renders the rule icons: art/rules/<name>.svg -> graphics/rulebook/rules/<name>.png (128x128, 8-bit RGBA).

Needs resvg-py and Pillow:  python -m pip install resvg-py pillow
Usage:  python art/render_icons.py            (every SVG)
        python art/render_icons.py fox seer   (only these)
"""
import io
import os
import sys

import resvg_py
from PIL import Image

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
SRC = os.path.join(ROOT, "art", "rules")
DST = os.path.join(ROOT, "graphics", "rulebook", "rules")
# Picker icons (the cheat mode key): art/icons/<name>.svg -> graphics/rulebook/icons/<name>.png
ICON_SRC = os.path.join(ROOT, "art", "icons")
ICON_DST = os.path.join(ROOT, "graphics", "rulebook", "icons")
SIZE = 128


def render(name, src=SRC, dst=DST):
    png = resvg_py.svg_to_bytes(svg_path=os.path.join(src, name + ".svg"), width=SIZE, height=SIZE)
    img = Image.open(io.BytesIO(bytes(png))).convert("RGBA")
    if img.size != (SIZE, SIZE):
        raise ValueError(f"{name}: rendered at {img.size}")
    # A plain 8-bit RGBA PNG: no colour profile, gamma or dpi chunks.
    img.save(os.path.join(dst, name + ".png"), format="PNG", optimize=True)


def main():
    icons = sorted(f[:-4] for f in os.listdir(ICON_SRC) if f.endswith(".svg"))
    names = sys.argv[1:] or sorted(f[:-4] for f in os.listdir(SRC) if f.endswith(".svg"))
    done = 0
    for name in names:
        if name in icons:
            render(name, ICON_SRC, ICON_DST)
        else:
            render(name)
        done += 1
    if not sys.argv[1:]:
        for name in icons:
            render(name, ICON_SRC, ICON_DST)
            done += 1
    print(f"rendered {done} icons")


if __name__ == "__main__":
    main()
