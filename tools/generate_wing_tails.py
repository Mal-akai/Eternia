#!/usr/bin/env python3
"""Draws the tails of the twelve craftable Dragonkind wing sets (96x64 each).

Original Eternia art in the style of the half-dragon tail, whose scale painting it shares (generate_half_dragon.py).
The scales use the set's palette in dragonkind_style.py and the tip its wing membrane, so run this again after
repainting <set>_rig.png.
The layout matches src/main/java/eternia/dragonkind/WingTail.java: change both together.

Usage: python3 tools/generate_wing_tails.py     (needs Pillow)
"""
from pathlib import Path
from PIL import Image
from dragonkind_style import palette
from generate_half_dragon import PALETTES, Sheet, scale_tone, tail_segment

GEAR = Path(__file__).resolve().parent.parent / "src/main/resources/assets/eternia_dragonkind/textures/entity/dragon_gear"

# set -> (half-dragon palette for the horn colour, outline of the blade at the tip)
SETS = {"inferno": ("fire", "spade"), "glacial": ("ice", "fluke"), "earth": ("earth", "axe"), "tempest": ("air", "fan"),
        "light": ("light", "fan"), "withered": ("darkness", "spade"), "water": ("water", "fluke"), "lightning": ("lightning", "bolt"),
        "thunder": ("thunder", "axe"), "acid": ("acid", "barb"), "psychic": ("psychic", "bolt"), "poison": ("poison", "barb")}

# Half-width of the blade in each row, from the tail to the point; 0 is the middle line alone.
TIPS = {"spade": [0, 1, 3, 5, 5, 4, 3, 3, 2, 1, 0, 0],
        "fluke": [0, 1, 1, 2, 3, 4, 5, 5, 5, 4, -1, -1],
        "axe":   [1, 3, 5, 5, 5, 4, 5, 5, 4, 2, 1, 0],
        "fan":   [0, 1, 2, 3, 3, 4, 4, 5, 5, 4, 2, 0],
        "bolt":  [0, 2, 5, 3, 1, 2, 4, 2, 1, 1, 0, 0],
        "barb":  [0, 1, 2, 2, 1, 1, 3, 4, 3, 2, 1, 0]}
NOTCH = {"fluke": 3, "fan": 1}                                         # how deep the end is cut in the middle

SEGMENTS = ((6, 5, 6), (5, 5, 6), (5, 4, 6), (4, 4, 5), (3, 3, 5), (3, 3, 5), (2, 2, 5), (1, 1, 4))
SEGMENT_UV = ((0, 0), (24, 0), (46, 0), (68, 0), (0, 11), (16, 11), (32, 11), (46, 11))
SPINES = (3, 3, 3, 3, 2, 2, 1)                                         # height of the crest on each segment


def ramp(image, box, steps):
    """Evenly spaced colours of a region, dark to light, by how much of it they cover."""
    pixels = sorted((c for n, c in image.crop(box).getcolors(65536) for _ in range(n) if c[3]), key=lambda p: p[0] * 3 + p[1] * 6 + p[2])
    return [pixels[min(len(pixels) - 1, int(len(pixels) * s))] for s in steps]


def shade(c, k):
    return tuple(max(0, min(255, round(v * k))) for v in c[:3]) + (255,)


def crest(s, u, v, d, tall):
    """Back-swept spikes in bone colour, on a thin upright sheet: one big one to a segment."""
    for side, ox in (("west", u), ("east", u + d)):
        for z in range(d):
            for y in range(tall):
                height = tall - 1 - y
                if not height * 2 <= z <= 4 + (height > 0): continue
                x = ox + (z if side == "east" else d - 1 - z)
                s.put(x, v + d + y, s.horn, 2 if y == 0 else 0 if z == height * 2 else 1)


def blade(s, u, v, shape):
    rows = TIPS[shape]
    for ox, back in ((u + 12, 0), (u + 23, 1)):
        for row, half in enumerate(rows):
            y = v + 11 - row                                          # rows run from the far end to the near end
            for off in range(-half, half + 1) if half >= 0 else ():
                a = abs(off)
                if row > 8 - (NOTCH.get(shape, 0) - 1) and NOTCH.get(shape, 0) > a: continue
                beyond = rows[row + 1] if row < 11 else -1
                if a == half and half or a > beyond: s.put(ox + 5 + off, y, s.skin, 0)
                elif a == 0: s.put(ox + 5, y, s.scale, 3 - back)
                elif (a * 2 + row) % 5 == 0: s.put(ox + 5 + off, y, s.skin, 1)
                else: s.put(ox + 5 + off, y, s.skin, (3 if a < half - 1 else 2) - back)


def tail(name):
    key, shape = SETS[name]
    s = Sheet(96, 64, PALETTES[key])
    rig = Image.open(GEAR / f"{name}_rig.png").convert("RGBA")
    colours = palette(name)
    s.scale = [colours[c] for c in "abcde"]                              # the set's own scales, as on its armour and dragon
    hem, web, shine = ramp(rig, (0, 0, 64, 31), (.12, .5, .93))
    s.skin = [shade(web, .66), shade(web, .82), shade(web, .96), shade(shine, 1.02), shade(shine, 1.12)]

    # The plate that joins the tail to the wings' spine.
    for face, (fx, fy, fw, fh) in s.faces(0, 20, 7, 6, 2).items():
        for y in range(fh):
            for x in range(fw):
                rim = face not in ("top", "bottom") and y in (0, fh - 1) or face == "south" and x in (0, fw - 1)
                s.put(fx + x, fy + y, s.horn if rim else s.scale, (1 if y else 2) if rim else scale_tone(x, y))
    for i, ((w, h, d), (u, v)) in enumerate(zip(SEGMENTS, SEGMENT_UV)):
        tail_segment(s, u, v, w, h, d, i)
        if w > 2:                                                     # each ring overlaps the next: bright rim, then shadow
            for face, (fx, fy, fw, fh) in s.faces(u, v, w, h, d).items():
                if face in ("east", "west"):
                    for y in range(fh):
                        s.put(fx + (fw - 1 if face == "east" else 0), fy + y, s.scale, 4 if y < fh - 1 else 2)
                        s.put(fx + (0 if face == "east" else fw - 1), fy + y, s.scale, 0)
                elif face == "top":
                    for x in range(fw): s.put(fx + x, fy, s.scale, 4); s.put(fx + x, fy + fh - 1, s.scale, 0)
    for i, tall in enumerate(SPINES): crest(s, i * 13, 29, 6, tall)
    blade(s, 0, 40, shape)
    return s.im


if __name__ == "__main__":
    for name in SETS: tail(name).save(GEAR / f"{name}_tail.png")
    print(f"wrote {len(SETS)} textures to {GEAR}")
