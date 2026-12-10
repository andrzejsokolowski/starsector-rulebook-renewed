"""Renders the rule icons. Output: graphics/rulebook/rules/<name>.png, 128x128 RGBA, drawn at 64 px on the tiles.

1.11.0 (author, 2026-12-09): every rule has its own sprite that shows its effect. No up / down arrow badges, no skull
markers ("you're banned from using the down/up arrows as well as skull icons"). Colour is real colour: a picture
taken from another mod keeps its own colours, gold stays gold, and our drawings use whatever colour the thing has
("I just told you you can use COLOR. COLOR in general. Not change every gold to silver").

Sources, per icon:
- UNGP_SOURCES names a picture of Unofficial New Game Plus (art/ungp/<file>.png; Originem, Light of Shadow, Helai,
  used with permission) or Unofficial Rule Book ("urb/<file>", art/urb/<file>.png; DemonX3, MIT), only for a rule
  whose effect is the same as that picture's rule ("I am used to those images and it's hard to find the effect I'm
  looking for"). One picture, one rule. It is shown as it is, twice the size; only the purple milestone pictures are
  turned to the rule's green or red (RECOLOUR).
- art/rules/<name>.svg for every other icon, 128 x 128. The drawing is read like this:
    * a shape with a dark fill (lightness below 0.35) is a body: solid, in the rule's colour (green positive, red
      negative);
    * a bright line or shape inside a body is cut out of it (an engraved line); outside a body it stays solid;
    * an element with data-accent="1" keeps its own fill and stroke colours and is drawn on top: flames orange, coins
      gold, glass and energy cyan, and so on;
    * (old drawings) a pale fill without a stroke is gold.
  Bodies and accents get the same finish: lighter at the top, a 2 px dark scanline every 4 px, a soft glow.
A rule with a golden level also gets a gold copy in graphics/rulebook/rules/golden/<name>.png.

Needs resvg-py and Pillow:  python -m pip install resvg-py pillow
Usage:  python art/render_icons.py              (every icon)
        python art/render_icons.py fox seer     (only these)
        python art/render_icons.py --check      (no rendering: lists icons that are the same or look alike)
"""
import colorsys
import csv
import io
import os
import sys
import xml.etree.ElementTree as ET

import resvg_py
from PIL import Image, ImageChops, ImageFilter

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
SRC = os.path.join(ROOT, "art", "rules")
UNGP = os.path.join(ROOT, "art", "ungp")
URB = os.path.join(ROOT, "art", "urb")
DST = os.path.join(ROOT, "graphics", "rulebook", "rules")
GOLD_DST = os.path.join(DST, "golden")
ICON_SRC = os.path.join(ROOT, "art", "icons")
ICON_DST = os.path.join(ROOT, "graphics", "rulebook", "icons")
RULES_CSV = os.path.join(ROOT, "data", "config", "rulebook", "rules.csv")
SIZE = 128
SVG_NS = "http://www.w3.org/2000/svg"
ET.register_namespace("", SVG_NS)

# Our icon name -> the picture of the rule with the same effect. Every picture is used once.
UNGP_SOURCES = {n: n for n in [
    "besieged", "black_in_black", "blood_lust", "bustling_fungus", "century_war", "collector", "critical_hit",
    "cruising_hunting", "dangerous_sector", "deep_space_fear", "endurance", "experimental_shunt",
    "explosive_sniper", "fragment_graveyard", "fraudulent", "full_of_company", "glados", "gravity_disruptor",
    "headhunting", "industrial_zone", "infighting_book", "inflation", "make_an_exception", "monotonous_teller",
    "more_logistics", "naval_treaty", "order66", "phasing_ghost", "sneaker", "spy", "stay_calm", "tach_labour",
    "take_highland", "tech_revolution", "thermodynamics", "wholesale_shells", "work_hard",
    "birthday_present", "entropius_mind", "still_growing_up"]}
UNGP_SOURCES.update({
    # Naval Arms Race: enemy damage up. Its three up triangles are erased from the copy in art/ungp (no arrows), as are
    # Voyager's down chevrons and Low Efficiency Repair's down marker. Guard Fleet (enemies take less damage) has a
    # skull, so Hardened Foes is drawn instead ("you're banned from using the down/up arrows as well as skull icons").
    "deadly_foes": "edamage_increase",
    "plated_foes": "layered_armor",               # Layered Armor: enemy armor up
    "efficient_drives": "efficient_fuel",         # Voyager: less fuel
    "garbled_orders": "galatia_underachiever",    # fewer command points
    "swift_pursuers": "john_wick",                # fleets after you are faster
    "low_compatibility": "low_interchangeability",
    "slow_repairs": "low_repairtech",
    "busy_lanes": "mercantilism",                 # accessibility up
    "remote_colonies": "trade_embargo",           # accessibility down
    "long_guns": "oppressive_distance",           # enemy weapon range up
    "rich_wrecks": "salvaging",
    "calm_currents": "storm_rider",
    "cramped_hulls": "techlock",                  # Technology Blockade: ordnance points down
    "airforce_rebuild": "twice_the_effort",
    "keen_sensors": "wide_radar",
    "swarming_wings": "striker_school",           # enemy fighters replaced faster
    "hungry_fleet": "disarmament_agreement",      # The Detente: more supplies a month
    "flagship": "hss_phoenix",
    "no_way_back": "no_way_back",                 # No Way Back (2.1.0, author: "reuse the sprite from UNGP")
    "veteran_crews": "elite_reserves",            # crews raise combat readiness
    "antagonism": "urb/prosperous_forging", "deathless": "urb/skeleton_king",
    "dazing_pilotage": "urb/dazing_pilotage", "blight": "urb/blight", "thin_insulation": "urb/thin_insulator",
    "jinxed": "urb/jinxed", "festering_damage": "urb/reapers_tax", "shattering_hulls": "urb/brittle_framing",
    "harsh_worlds": "urb/demeter", "famine": "urb/famine", "delayed_potential": "urb/dementia",
    "wish_upon_a_star": "urb/wish_upon_a_star", "drifter": "urb/hyperspatial_drifter",
    "weeping_fungus": "urb/weeping_fungus", "doomslayer": "urb/doomslayer", "last_stand": "urb/the_unyielding",
    "scarred_veterans": "urb/metalize", "phase_ghosts": "urb/mirage", "fraying_nerves": "urb/mental_warfare",
    "same_old_story": "urb/spxpdebuff", "celebrity": "urb/celebrity",
    # Picture Perfect (author: "picture perfect can be green (as we dont have purple perks) with white stars [...]
    # for the negative perk, add damage to the ship instead of stars"): both edited by hand in art/urb.
    "master_shipwrights": "urb/picture_perfect", "clumsy_shipwrights": "urb/picture_perfect_damaged",
})
assert len(set(UNGP_SOURCES.values())) == len(UNGP_SOURCES), "a picture is used twice"

# Purple milestone pictures: their main colour becomes the rule's green or red; other colours in them stay.
RECOLOUR = {"urb/doomslayer", "urb/the_unyielding", "urb/metalize", "urb/weeping_fungus", "urb/picture_perfect",
            "urb/picture_perfect_damaged", "birthday_present", "entropius_mind", "still_growing_up"}

RAMP = {  # dark, base, light
    "positive": ((14, 70, 40), (60, 235, 140), (190, 255, 220)),
    "negative": ((80, 16, 26), (255, 80, 100), (255, 200, 205)),
    "golden": ((90, 60, 8), (255, 200, 80), (255, 240, 190)),
}
RULE_HUE = {"positive": 0.41, "negative": 0.98}
GOLD = (255, 216, 74)
PALE_GOLD = (255, 244, 200)
BODY_LUM = 0.84          # a solid body takes the base colour
SHAPES = {"path", "circle", "rect", "ellipse", "polygon", "polyline", "line"}


def source_png(name):
    src = UNGP_SOURCES[name]
    if src.startswith("urb/"):
        return os.path.join(URB, src[4:] + ".png")
    return os.path.join(UNGP, src + ".png")


def _lerp(a, b, t):
    return tuple(int(a[i] + (b[i] - a[i]) * t) for i in range(3))


def _ramp(kind, lum):
    dark, base, light = RAMP[kind]
    return _lerp(dark, base, min(1.0, lum * 1.1)) if lum < 0.9 else _lerp(base, light, (lum - 0.9) * 4)


def _hue_gap(a, b):
    d = abs(a - b) % 1.0
    return min(d, 1.0 - d)


def _glow(img, colour):
    glow = Image.new("RGBA", img.size, colour + (0,))
    glow.putalpha(img.getchannel("A").filter(ImageFilter.GaussianBlur(5)).point(lambda v: int(v * 0.45)))
    return Image.alpha_composite(glow, img)


# ---- pictures from other mods ----

def _main_hue(src):
    """The hue most of the picture's saturated pixels have."""
    bins = [0] * 36
    for r, g, b, a in (src.getpixel((x, y)) for y in range(src.height) for x in range(src.width)):
        if a < 40:
            continue
        h, s, v = colorsys.rgb_to_hsv(r / 255, g / 255, b / 255)
        if s > 0.35 and v > 0.25:
            bins[int(h * 36) % 36] += 1
    return (bins.index(max(bins)) + 0.5) / 36


def from_picture(name, kind):
    """A picture of another mod at twice its size, in its own colours. kind golden: all of it in gold."""
    src = Image.open(source_png(name)).convert("RGBA")
    if src.size != (64, 64):
        src = src.resize((64, 64), Image.NEAREST)
    main = _main_hue(src)
    recolour = UNGP_SOURCES[name] in RECOLOUR and kind != "golden"
    out = Image.new("RGBA", src.size, (0, 0, 0, 0))
    px, op = src.load(), out.load()
    for y in range(64):
        for x in range(64):
            r, g, b, a = px[x, y]
            if a == 0:
                continue
            h, s, v = colorsys.rgb_to_hsv(r / 255, g / 255, b / 255)
            if kind == "golden":
                accent = s > 0.4 and _hue_gap(h, main) > 0.12
                c = _lerp(_ramp("golden", v), PALE_GOLD, 0.6) if accent else _ramp("golden", v)
            elif recolour and s > 0.15 and _hue_gap(h, main) < 0.13:
                c = tuple(int(c * 255) for c in colorsys.hsv_to_rgb((h - main + RULE_HUE[kind]) % 1.0, s, v))
            else:
                c = (r, g, b)
            op[x, y] = c + (a,)
    out = out.resize((SIZE, SIZE), Image.NEAREST)
    return _glow(out, RAMP[kind][1])


# ---- our drawings ----

def _hex(value):
    if not value or not value.startswith("#") or len(value) != 7:
        return None
    return tuple(int(value[i:i + 2], 16) / 255 for i in (1, 3, 5))


def kind_of(el):
    """colour (data-accent: keeps its own colours), body (dark fill), accent (old drawings: pale fill, gold),
    detail (bright fill or line) or none."""
    if el.get("data-accent"):
        return "colour"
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


def _png(tree):
    data = ET.tostring(tree.getroot(), encoding="unicode")
    png = resvg_py.svg_to_bytes(svg_string=data, width=SIZE, height=SIZE)
    return Image.open(io.BytesIO(bytes(png))).convert("RGBA")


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
    return _png(tree).getchannel("A")


def _colours(path):
    """The data-accent elements alone, in their own colours."""
    tree = ET.parse(path)
    for el in _leaves(tree.getroot()):
        if kind_of(el) != "colour":
            el.set("display", "none")
    return _png(tree)


def _count(mask, threshold=128):
    return sum(1 for v in mask.tobytes() if v >= threshold)


def from_drawing(name, kind):
    path = os.path.join(SRC, name + ".svg")
    kinds = [kind_of(el) for el in _leaves(ET.parse(path).getroot())]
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
    gold = _layer(path, lambda i, k: k == "accent")
    colours = _colours(path) if "colour" in kinds else None

    out = Image.new("RGBA", (SIZE, SIZE), (0, 0, 0, 0))
    px = out.load()
    base = _ramp(kind, BODY_LUM)
    for y in range(SIZE):
        shade = (1.08 - 0.38 * y / SIZE) * (0.74 if (y % 4) >= 2 else 1.0)
        for x in range(SIZE):
            c, a = base, alpha.getpixel((x, y))
            if gold.getpixel((x, y)) > 127:
                c, a = GOLD, max(a, gold.getpixel((x, y)))
            if colours is not None:
                cr, cg, cb, ca = colours.getpixel((x, y))
                if ca > 0:
                    own = _lerp((cr, cg, cb), PALE_GOLD, 0.7) if kind == "golden" else (cr, cg, cb)
                    # An accent over a body covers it; its soft edge blends into what is under it.
                    t = ca / 255.0
                    c = _lerp(c, own, t) if a > 0 else own
                    a = max(a, ca)
            if a == 0:
                continue
            px[x, y] = tuple(max(0, min(255, int(v * shade))) for v in c) + (a,)
    return _glow(out, RAMP[kind][1])


# ---- driver ----

def rule_kinds():
    """Icon name -> (positive / negative, has a golden level), from the live rows of rules.csv. A rule with a golden
    level gets a second, gold icon in rules/golden/<name>.png, which the picker shows at that level."""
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
    make = from_picture if name in UNGP_SOURCES else from_drawing
    # A plain 8-bit RGBA PNG: no colour profile, gamma or dpi chunks.
    make(name, kind).save(os.path.join(DST, name + ".png"), format="PNG", optimize=True)
    if golden:
        os.makedirs(GOLD_DST, exist_ok=True)
        make(name, "golden").save(os.path.join(GOLD_DST, name + ".png"), format="PNG", optimize=True)


def render_plain(name):
    """Picker icons (the cheat mode key) stay plain white line art."""
    png = resvg_py.svg_to_bytes(svg_path=os.path.join(ICON_SRC, name + ".svg"), width=SIZE, height=SIZE)
    Image.open(io.BytesIO(bytes(png))).convert("RGBA").save(os.path.join(ICON_DST, name + ".png"), format="PNG", optimize=True)


def check():
    """Every rule has its own sprite: fails on two icons with the same shape, lists the pairs that look alike."""
    names = sorted(rule_kinds())
    small = {}
    for n in names:
        im = Image.open(os.path.join(DST, n + ".png")).convert("RGBA")
        a = im.getchannel("A").resize((24, 24), Image.BILINEAR)
        small[n] = [a.getpixel((x, y)) for y in range(24) for x in range(24)]
    same, close = [], []
    for i, a in enumerate(names):
        for b in names[i + 1:]:
            d = sum(abs(p - q) for p, q in zip(small[a], small[b])) / (255.0 * 576)
            if d < 0.004:
                same.append((a, b))
            elif d < 0.075:
                close.append((round(d, 3), a, b))
    for d, a, b in sorted(close):
        print("alike:", a, b, d)
    for a, b in same:
        print("SAME SHAPE:", a, b)
    print(len(names), "icons,", len(same), "the same,", len(close), "alike")
    return 1 if same else 0


def main():
    if sys.argv[1:] == ["--check"]:
        sys.exit(check())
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
