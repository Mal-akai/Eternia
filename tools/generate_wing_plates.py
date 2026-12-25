#!/usr/bin/env python3
"""Draws the chest and shoulder plates worn with a craftable Dragonkind wing set (64x32). Fire only so far: a sample.

Original Eternia art, in the plain style of the fire scale chestplate: few flat tones, big shapes, no black outline.
The layout matches src/main/java/eternia/dragonkind/WingPlates.java: change both together.

Usage: python3 tools/generate_wing_plates.py     (needs Pillow)
"""
from pathlib import Path
from PIL import Image

GEAR = Path(__file__).resolve().parent.parent / "src/main/resources/assets/eternia_dragonkind/textures/entity/dragon_gear"

# scales (dark to light, 5), bone (dark to light, 3), leather (dark to light, 2)
PALETTES = {"inferno": ("331a1b 4b2324 65302d 7f423a 995c4c", "6b5f4e 857862 a99b80", "33231f 503429")}


def rgb(h): return tuple(int(h[i:i + 2], 16) for i in (0, 2, 4)) + (255,)


def plates(name):
    scale, bone, leather = ([rgb(c) for c in part.split()] for part in PALETTES[name])
    im = Image.new("RGBA", (64, 32), (0, 0, 0, 0))

    def box(u, v, w, h, d, paint):
        """paint(face, x, y, width, height) gives the colour of each pixel of a box."""
        for face, (fx, fy, fw, fh) in {"top": (u + d, v, w, d), "bottom": (u + d + w, v, w, d), "west": (u, v + d, d, h), "north": (u + d, v + d, w, h),
                                       "east": (u + d + w, v + d, d, h), "south": (u + 2 * d + w, v + d, w, h)}.items():
            for y in range(fh):
                for x in range(fw):
                    c = paint(face, x, y, fw, fh)
                    if c: im.putpixel((fx + x, fy + y), c)

    def suit(face, x, y, w, h):
        """Wide overlapping scales, 4 across and 3 deep, each row shifted by half a scale."""
        if face in ("top", "bottom"): return scale[1]
        row = y // 3
        at, deep = (x + 2 * (row % 2) + (2 if face in ("west", "east") else 0)) % 4, y % 3
        if deep == 2: return scale[0] if at in (0, 3) else scale[1]
        return scale[2] if deep == 0 and at in (1, 2) else scale[1]

    def slab(ramp, low, mid, high):
        """A single plate: a light upper edge, a flat middle and a dark lower edge."""
        def paint(face, x, y, w, h):
            if face == "top": return ramp[high]
            if face == "bottom": return ramp[low]
            if h == 1: return ramp[mid]
            return ramp[high if y == 0 else low if y == h - 1 else mid]
        return paint

    def scales(low, mid, high, wide):
        """A plate cut into a row of rounded scales along its lower edge, `wide` pixels each."""
        flat = slab(scale, low, mid, high)
        def paint(face, x, y, w, h):
            if face == "bottom": return None
            if face == "top" or y < h - 1:
                seam = face != "top" and y == h - 2 and x % wide == wide - 1 and x < w - 1
                return scale[low] if seam else flat(face, x, y, w, h + 1)
            return None if x % wide == wide - 1 and x < w - 1 else scale[low]
        return paint

    def breast(face, x, y, w, h):
        """Pointed toward the breastbone: the lower outer corner is cut away."""
        if face == "north" and y == h - 1 and x == 0: return None
        if face == "bottom" and x == 0: return None
        if face == "north" and y == 1 and x in (1, 2): return scale[4]
        return slab(scale, 1, 3, 4)(face, x, y, w, h)

    def belt(face, x, y, w, h):
        if face == "north" and x in (3, 4): return bone[2 - y]
        return leather[1 if y == 0 else 0]

    box(0, 0, 8, 10, 4, suit)
    box(24, 0, 4, 4, 1, breast)                         # breast plates
    box(34, 0, 6, 2, 1, slab(bone, 0, 1, 2))                          # belly plates
    box(34, 3, 4, 2, 1, slab(bone, 0, 1, 2))
    box(0, 14, 8, 2, 4, belt)
    box(24, 6, 5, 3, 5, scales(1, 3, 4, 3))                         # shoulder plates, top to bottom
    box(44, 6, 5, 2, 5, scales(0, 2, 3, 3))
    box(24, 14, 4, 2, 5, scales(0, 1, 2, 2))
    box(48, 0, 2, 3, 2, slab(bone, 0, 1, 2))                          # spike
    box(56, 0, 1, 3, 1, slab(bone, 1, 2, 2))
    return im


if __name__ == "__main__":
    for name in PALETTES: plates(name).save(GEAR / f"{name}_plates.png")
