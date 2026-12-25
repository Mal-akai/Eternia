#!/usr/bin/env python3
"""Draws the chest and shoulder plates worn with a craftable Dragonkind wing set (64x32).

Original Eternia art, in the plain style of the fire scale chestplate: few flat tones, big shapes, no black outline.
The layout matches src/main/java/eternia/dragonkind/WingPlates.java: change both together.

Usage: python3 tools/generate_wing_plates.py     (needs Pillow)
"""
from pathlib import Path
from PIL import Image

GEAR = Path(__file__).resolve().parent.parent / "src/main/resources/assets/eternia_dragonkind/textures/entity/dragon_gear"

WARM, PALE, DARK = "6b5f4e 857862 a99b80", "7f8280 a2a59d c6c7ba", "4c4850 69646b 8d888b"
BROWN, GREY = "33231f 503429", "26262c 3b3b44"

# set -> scales (dark to light, 5 or 6), bone (dark to light, 3), leather (dark to light, 2)
PALETTES = {
    # The fire dragon armour's own colours (tools/dragon_armor_art.py).
    "inferno":   ("1a0b16 3b1022 671a28 98282a c8452e f0793f", "76603f a5885a e6d09a", "2b1a1c 5a3328"),
    "glacial":   ("1f2f40 304860 44647f 5f8199 86a5b6", PALE, GREY),
    "earth":     ("2e2217 46331f 604a2e 7a6040 967b56", WARM, BROWN),
    "tempest":   ("1d3735 2b504b 3e6b64 57877e 7da69b", PALE, BROWN),
    "light":     ("5a4226 7a5c34 9c7b49 b99a63 d3ba85", PALE, BROWN),
    "withered":  ("1d1528 2c2040 3d2d56 523e6e 6c568a", DARK, GREY),
    "water":     ("13303a 1c4653 28606d 3b7c87 5c9ba1", PALE, BROWN),
    "lightning": ("3a2c13 55411b 735a26 927636 b3964f", DARK, GREY),
    "thunder":   ("232a3a 333d53 47536d 5f6d88 8290a8", WARM, GREY),
    "acid":      ("26300f 3a4817 516322 6b7f31 8c9e4c", WARM, BROWN),
    "psychic":   ("35182f 4f2646 6c385f 8a4f79 a97097", PALE, GREY),
    "poison":    ("162a20 22402f 325843 48735a 698f75", DARK, BROWN),
}


def rgb(h): return tuple(int(h[i:i + 2], 16) for i in (0, 2, 4)) + (255,)


def plates(name):
    scale, bone, leather = ([rgb(c) for c in part.split()] for part in PALETTES[name])
    if len(scale) == 5: scale.insert(0, tuple(round(c * .6) for c in scale[0][:3]) + (255,))
    im = Image.new("RGBA", (64, 32), (0, 0, 0, 0))

    def box(u, v, w, h, d, paint):
        """paint(face, x, y, width, height) gives the colour of each pixel of a box."""
        for face, (fx, fy, fw, fh) in {"top": (u + d, v, w, d), "bottom": (u + d + w, v, w, d), "west": (u, v + d, d, h), "north": (u + d, v + d, w, h),
                                       "east": (u + d + w, v + d, d, h), "south": (u + 2 * d + w, v + d, w, h)}.items():
            for y in range(fh):
                for x in range(fw):
                    c = paint(face, x, y, fw, fh)
                    if c: im.putpixel((fx + x, fy + y), c)

    def round_off(x, w):
        """Lit in the middle of a plate, falling away toward its sides."""
        if w < 3: return 0
        return -1 if x in (0, w - 1) else 1 if abs(x - (w - 1) / 2) <= .5 else 0

    def tone(ramp, t): return ramp[max(0, min(len(ramp) - 1, t))]

    def suit(face, x, y, w, h):
        """Wide overlapping scales, 4 across and 3 deep, each row shifted by half a scale."""
        if face in ("top", "bottom"): return scale[1]
        at, deep = (x + 2 * (y // 3 % 2) + (2 if face in ("west", "east") else 0)) % 4, y % 3
        middle = at in (1, 2)
        return scale[((2, 3), (2, 3), (0, 1))[deep][middle]]

    def slab(ramp, low, mid, high):
        """A single plate: lit along its upper edge, dark along its lower one and rounded off at the sides."""
        def paint(face, x, y, w, h):
            if face == "bottom": return tone(ramp, low)
            t = high if face == "top" or y == 0 and h > 1 else low if y == h - 1 and h > 1 else mid
            return tone(ramp, t + (round_off(x, w) if len(ramp) > 3 else -(x in (0, w - 1) and w > 2)))
        return paint

    def scales(low, mid, high, wide):
        """A plate cut into a row of rounded scales along its lower edge, `wide` pixels each."""
        def paint(face, x, y, w, h):
            if face == "bottom": return None
            gap = x % wide == wide - 1 and x < w - 1
            if face == "top": return tone(scale, high + round_off(x, w))
            if y == h - 1: return None if gap else scale[low]
            if y == h - 2 and gap: return scale[low]
            return tone(scale, (high if y == 0 else mid) + (1 if x % wide == (wide - 1) // 2 and y == 0 else 0) - (x == w - 1))
        return paint

    def breast(face, x, y, w, h):
        """Pointed toward the breastbone: the lower outer corner is cut away, and the light sits on the upper inner part."""
        if face == "bottom": return None if x == 0 else scale[1]
        if face != "north": return scale[2 if y else 3]
        return (None if (x, y) == (0, 3) else scale[int("3443 3454 2343 .122".split()[y][x])])

    def belt(face, x, y, w, h):
        if face == "north" and x in (3, 4): return bone[2 - y]
        return leather[1 if y == 0 else 0]

    box(0, 0, 8, 10, 4, suit)
    box(24, 0, 4, 4, 1, breast)                         # breast plates
    box(34, 0, 6, 2, 1, slab(bone, 0, 1, 2))                          # belly plates
    box(34, 3, 4, 2, 1, slab(bone, 0, 1, 2))
    box(0, 14, 8, 2, 4, belt)
    box(24, 6, 5, 3, 5, scales(1, 3, 4, 3))                         # shoulder plates, top to bottom
    box(44, 6, 5, 2, 5, scales(1, 2, 3, 3))
    box(24, 14, 4, 2, 5, scales(0, 2, 2, 2))
    box(48, 0, 2, 3, 2, slab(bone, 0, 1, 2))                          # spike
    box(56, 0, 1, 3, 1, slab(bone, 1, 2, 2))
    return im


if __name__ == "__main__":
    for name in PALETTES: plates(name).save(GEAR / f"{name}_plates.png")
