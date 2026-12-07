"""Renders the rule icons in the UNGP look (1.3.0, RBR-31): solid shapes, lighter at the top, a 2 px dark
scanline every 4 px, a soft glow, gold badges. Output: graphics/rulebook/rules/<name>.png, 128x128 RGBA,
drawn at 64 px on the tiles so the scanlines stay sharp.

Sources, per icon:
- art/ungp/<file>.png: an Unofficial New Game Plus icon (Originem, used with permission, see CREDITS.txt),
  named in UNGP_SOURCES. Its own scanlines are taken out, its brightness is mapped onto the rule's colour,
  gold highlights stay gold. The badge and markers of art/rules/<name>.svg are laid over it.
- art/rules/<name>.svg for every other icon. The drawing is read by its colours: a shape with a dark fill is
  a body (made solid), bright lines and dots inside a body become cut lines, bright parts outside any body
  stay solid, pale shapes (the up/down badge, the enemy marker) become gold.
The colour comes from the rule in rules.csv: green positive, red negative. A rule with a golden level also gets a
gold copy in graphics/rulebook/rules/golden/<name>.png, shown while the rule is at that level.

Needs resvg-py and Pillow:  python -m pip install resvg-py pillow
Usage:  python art/render_icons.py            (every icon)
        python art/render_icons.py fox seer   (only these)
"""
import colorsys
import csv
import io
import os
import re
import sys
import xml.etree.ElementTree as ET

import resvg_py
from PIL import Image, ImageChops, ImageFilter

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
SRC = os.path.join(ROOT, "art", "rules")
UNGP = os.path.join(ROOT, "art", "ungp")
DST = os.path.join(ROOT, "graphics", "rulebook", "rules")
GOLD_DST = os.path.join(DST, "golden")
ICON_SRC = os.path.join(ROOT, "art", "icons")
ICON_DST = os.path.join(ROOT, "graphics", "rulebook", "icons")
RULES_CSV = os.path.join(ROOT, "data", "config", "rulebook", "rules.csv")
SIZE = 128
SVG_NS = "http://www.w3.org/2000/svg"
ET.register_namespace("", SVG_NS)

# Our icon name -> UNGP icon file (art/ungp/<file>.png).
UNGP_SOURCES = {n: n for n in [
    "besieged", "black_in_black", "blood_lust", "bustling_fungus", "century_war", "collector", "critical_hit",
    "cruising_hunting", "dangerous_sector", "deep_space_fear", "endurance", "experimental_shunt",
    "explosive_sniper", "fragment_graveyard", "fraudulent", "full_of_company", "glados", "gravity_disruptor",
    "headhunting", "industrial_zone", "infighting_book", "inflation", "make_an_exception", "monotonous_teller",
    "more_logistics", "naval_treaty", "order66", "phasing_ghost", "sneaker", "spy", "stay_calm", "tach_labour",
    "take_highland", "tech_revolution", "thermodynamics", "wholesale_shells", "work_hard"]}
UNGP_SOURCES.update({
    "slow_learners": "amnesia", "quick_learners": "amnesia", "idle_cores": "glados",
    "deadly_foes": "edamage_increase", "dull_blades": "edamage_decrease",
    "efficient_drives": "efficient_fuel", "leaky_tanks": "efficient_fuel", "same_old_story": "galatia_underachiever",
    "lone_legend": "john_wick", "reinforced_plating": "layered_armor", "thin_plating": "layered_armor",
    "low_compatibility": "low_interchangeability", "slow_repairs": "low_repairtech", "quick_repairs": "low_repairtech",
    "free_trade": "mercantilism", "price_gouging": "mercantilism", "ironman": "no_way_back",
    "long_guns": "oppressive_distance", "short_sights": "oppressive_distance", "raging_storms": "rain_pour",
    "rich_wrecks": "salvaging", "picked_clean": "salvaging", "omega_shard": "son_of_core",
    "calm_currents": "storm_rider", "clumsy_shipwrights": "techlock", "master_shipwrights": "techlock",
    "costly_deployments": "twice_the_effort", "cheap_deployments": "twice_the_effort",
    "keen_sensors": "wide_radar", "blind_spots": "wide_radar",
})

RAMP = {  # dark, base, light
    "positive": ((14, 70, 40), (60, 235, 140), (190, 255, 220)),
    "negative": ((80, 16, 26), (255, 80, 100), (255, 200, 205)),
    "golden": ((90, 60, 8), (255, 200, 80), (255, 240, 190)),
}
GOLD = (255, 216, 74)
BODY_LUM = 0.84          # a solid body takes the base colour
SHAPES = {"path", "circle", "rect", "ellipse", "polygon", "polyline", "line"}


# ---- colour classes of the line-art SVGs ----

def _hex(value):
    if not value or not value.startswith("#") or len(value) != 7:
        return None
    return tuple(int(value[i:i + 2], 16) / 255 for i in (1, 3, 5))


def kind_of(el):
    """body (dark fill), accent (pale fill), detail (bright fill or line) or none."""
    fill, stroke = _hex(el.get("fill", "")), _hex(el.get("stroke", ""))
    if fill:
        h, l, s = colorsys.rgb_to_hls(*fill)
        if fill == (0, 0, 0):
            return "none"
        if l < 0.35:
            return "body"
        if l > 0.75 and not stroke:
            return "accent"
        return "detail"
    if stroke:
        return "detail"
    return "none"


def _leaves(root):
    out = []

    def walk(node, in_defs):
        tag = node.tag.split("}")[-1]
        if tag in ("defs", "mask", "clipPath"):
            in_defs = True
        if tag in SHAPES and not in_defs:
            out.append(node)
        for child in list(node):
            walk(child, in_defs)
    walk(root, False)
    return out


def _render(tree):
    data = ET.tostring(tree.getroot(), encoding="unicode")
    png = resvg_py.svg_to_bytes(svg_string=data, width=SIZE, height=SIZE)
    return Image.open(io.BytesIO(bytes(png))).convert("RGBA").getchannel("A")


def _layer(path, keep, thin=1.0):
    """Alpha of the SVG with only the leaves for which keep(index, kind) holds, all drawn white."""
    tree = ET.parse(path)
    for i, el in enumerate(_leaves(tree.getroot())):
        k = kind_of(el)
        if not keep(i, k):
            el.set("display", "none")
            continue
        if el.get("fill", "none") != "none":
            el.set("fill", "#ffffff")
        if el.get("stroke"):
            el.set("stroke", "#ffffff")
            if thin != 1.0 and el.get("stroke-width"):
                el.set("stroke-width", str(float(el.get("stroke-width")) * thin))
    return _render(tree)


def _count(mask, threshold=128):
    return sum(1 for v in mask.tobytes() if v >= threshold)


def from_svg(path):
    """Shade map (lum, alpha) and gold accent mask from one of our line-art SVGs."""
    leaves = _leaves(ET.parse(path).getroot())
    kinds = [kind_of(el) for el in leaves]
    body = _layer(path, lambda i, k: k == "body")
    body_core = body.filter(ImageFilter.MinFilter(5))
    solid = body.copy()
    cuts = Image.new("L", (SIZE, SIZE), 0)
    for i, k in enumerate(kinds):
        if k != "detail":
            continue
        mask = _layer(path, lambda j, kk, i=i: j == i)
        total = _count(mask)
        if total == 0:
            continue
        inside = _count(ImageChops.multiply(mask, body_core))
        if inside >= 0.6 * total:
            # Inside a body: a cut line, a little thinner than the drawn line.
            cuts = ImageChops.lighter(cuts, _layer(path, lambda j, kk, i=i: j == i, thin=0.7))
        else:
            solid = ImageChops.lighter(solid, mask)
    alpha = ImageChops.subtract(solid, cuts)
    accent = _layer(path, lambda i, k: k == "accent")
    lum = Image.new("L", (SIZE, SIZE), int(255 * BODY_LUM))
    return {"lum": lum, "alpha": ImageChops.lighter(alpha, accent)}, accent


def from_ungp(png_path, svg_path):
    """Shade map from an UNGP icon, with the badge cut-out, badge and markers of our SVG laid over it."""
    src = Image.open(png_path).convert("RGBA").resize((SIZE, SIZE), Image.NEAREST)
    vals, hues = {}, []
    for y in range(SIZE):
        for x in range(SIZE):
            r, g, b, a = src.getpixel((x, y))
            # UNGP's own scanlines: take the brighter row of each pair.
            y2 = y - 2 if (y % 4) >= 2 else min(SIZE - 1, y + 2)
            r2, g2, b2, _ = src.getpixel((x, y2))
            v = max(r, g, b, r2, g2, b2)
            h, s, _ = colorsys.rgb_to_hsv(r / 255, g / 255, b / 255)
            vals[(x, y)] = (v, a, h, s)
            if a > 40 and s > 0.35:
                hues.append(h)
    main = sorted(hues)[len(hues) // 2] if hues else 0
    lit = sorted(v for v, a, _, _ in vals.values() if a > 40)
    top = (lit[int(len(lit) * 0.92)] if lit else 255) or 255
    lum, alpha, accent = (Image.new("L", (SIZE, SIZE), 0) for _ in range(3))
    for (x, y), (v, a, h, s) in vals.items():
        if a < 20:
            continue
        alpha.putpixel((x, y), a)
        d = min(abs(h - main), 1 - abs(h - main))
        if s > 0.45 and d > 0.12 and v > 150 and 0.08 <= h <= 0.2:   # a gold highlight
            accent.putpixel((x, y), 255)
        else:
            lum.putpixel((x, y), int(255 * min(1.0, BODY_LUM * v / top)))
    if os.path.isfile(svg_path):
        cut = _mask_of(svg_path)
        if cut is not None:
            alpha = ImageChops.multiply(alpha, cut)
            accent = ImageChops.multiply(accent, cut)
        marks = _layer(svg_path, lambda i, k: k == "accent")
        alpha = ImageChops.lighter(alpha, marks)
        accent = ImageChops.lighter(accent, marks)
    return {"lum": lum, "alpha": alpha}, accent


def _mask_of(svg_path):
    """The SVG's badge cut-out (its mask named cut) as an image: 255 keep, 0 cut. None without one."""
    text = open(svg_path, encoding="utf-8").read()
    m = re.search(r'<mask id="cut"[^>]*>(.*?)</mask>', text, re.S)
    if not m:
        return None
    svg = f'<svg xmlns="{SVG_NS}" width="128" height="128" viewBox="0 0 128 128">{m.group(1)}</svg>'
    png = resvg_py.svg_to_bytes(svg_string=svg, width=SIZE, height=SIZE)
    return Image.open(io.BytesIO(bytes(png))).convert("L")


# ---- the finish ----

def _lerp(a, b, t):
    return tuple(int(a[i] + (b[i] - a[i]) * t) for i in range(3))


def finish(shade, kind, accent):
    dark, base, light = RAMP[kind]
    lum, alpha = shade["lum"], shade["alpha"]
    out = Image.new("RGBA", (SIZE, SIZE), (0, 0, 0, 0))
    px = out.load()
    for y in range(SIZE):
        grad = 1.08 - 0.38 * y / SIZE
        scan = 0.74 if (y % 4) >= 2 else 1.0
        for x in range(SIZE):
            a = alpha.getpixel((x, y))
            if a == 0:
                continue
            if accent.getpixel((x, y)) > 127:
                c = GOLD
            else:
                l = lum.getpixel((x, y)) / 255.0
                c = _lerp(dark, base, min(1.0, l * 1.1)) if l < 0.9 else _lerp(base, light, (l - 0.9) * 4)
            px[x, y] = tuple(max(0, min(255, int(v * grad * scan))) for v in c) + (a,)
    glow = Image.new("RGBA", (SIZE, SIZE), base + (0,))
    glow.putalpha(alpha.filter(ImageFilter.GaussianBlur(5)).point(lambda v: int(v * 0.45)))
    return Image.alpha_composite(glow, out)


# ---- driver ----

def rule_kinds():
    """Icon name -> (positive / negative, has a golden level), from the live rows of rules.csv. Since 1.5.0 there
    are no golden rules, only golden levels. A rule with one gets a second, gold icon in rules/golden/<name>.png
    (1.6.0), which the picker shows while the rule is at its golden level."""
    out = {}
    with open(RULES_CSV, encoding="utf-8") as f:
        for row in csv.DictReader(f):
            if row.get("retired") == "true" or not row["icon"]:
                continue
            name = os.path.splitext(os.path.basename(row["icon"]))[0]
            kind, golden = out.get(name, (row["type"], False))
            out[name] = (kind, golden or bool(row.get("goldenUnlock")))
    return out


def render(name, kind, golden=False):
    svg = os.path.join(SRC, name + ".svg")
    if name in UNGP_SOURCES:
        shade, accent = from_ungp(os.path.join(UNGP, UNGP_SOURCES[name] + ".png"), svg)
    else:
        shade, accent = from_svg(svg)
    # A plain 8-bit RGBA PNG: no colour profile, gamma or dpi chunks.
    finish(shade, kind, accent).save(os.path.join(DST, name + ".png"), format="PNG", optimize=True)
    if golden:
        os.makedirs(GOLD_DST, exist_ok=True)
        finish(shade, "golden", accent).save(os.path.join(GOLD_DST, name + ".png"), format="PNG", optimize=True)


def render_plain(name):
    """Picker icons (the cheat mode key) stay plain white line art."""
    png = resvg_py.svg_to_bytes(svg_path=os.path.join(ICON_SRC, name + ".svg"), width=SIZE, height=SIZE)
    Image.open(io.BytesIO(bytes(png))).convert("RGBA").save(os.path.join(ICON_DST, name + ".png"), format="PNG", optimize=True)


def main():
    kinds = rule_kinds()
    icons = sorted(f[:-4] for f in os.listdir(ICON_SRC) if f.endswith(".svg"))
    names = sys.argv[1:] or sorted(kinds)
    done = 0
    for name in names:
        if name in icons:
            render_plain(name)
        elif name in kinds:
            render(name, *kinds[name])
        else:
            print("not a live rule icon:", name)
            continue
        done += 1
    if not sys.argv[1:]:
        for name in icons:
            render_plain(name)
            done += 1
    print(f"rendered {done} icons")


if __name__ == "__main__":
    main()
