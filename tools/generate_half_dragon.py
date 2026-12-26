#!/usr/bin/env python3
"""Draws the half-dragon player art: wings, tail and horns (96x96) skin scales and a
lizardfolk's hide (64x64, wide and slim arms).

Original Eternia art. Every pixel is placed by the rules below; nothing is read from another texture. The style follows
docs/ART_STYLE.md: one texture pixel per model pixel, small hand-picked colour ramps, muted colours, light from above.
The layout matches src/main/java/eternia/race/client/HalfDragonModel.java: change both together.

Usage: python3 tools/generate_half_dragon.py     (needs Pillow)
"""
import math
from pathlib import Path
from PIL import Image

OUT = Path(__file__).resolve().parent.parent / "src/main/resources/assets/eternia/textures/entity/half_dragon"

# Per Tao affinity: scales (dark to light, 5), wing membrane (dark to light, 5), horn and belly (dark to light, 3).
PALETTES = {
    "fire":      ("1b1415 2c1d1d 412927 593833 775046", "3a1512 5a2018 7c2f1e 9a4526 b5622f", "6b5140 9c7f5e cbb088"),
    "light":     ("5a4a35 7d6945 a18a5a c4ad78 e2d3a3", "6d5532 957440 b8965a d3b87c e8d8a8", "8f8168 bfb295 ece4cc"),
    "darkness":  ("0f0d14 1a1722 282333 3a3347 524a60", "150f1e 241733 35224a 483061 5d4479", "3d3846 645e6e 948d9c"),
    "air":       ("37474e 4e636a 6b8387 8ea6a6 b4c8c4", "4a6068 66828a 86a3a8 a7c1c2 c9dcd9", "77796f a5a798 d4d5c4"),
    "earth":     ("2b2823 423d34 5a5346 756d5c 928975", "2e2b17 454121 5f5a2e 7a743e 959055", "5d4f3b 8a785a b9a680"),
    "lightning": ("1b1f2b 2a3040 3d4557 555f73 747f92", "4a3a16 70571c 987824 bd9a35 d9bd5a", "57544c 87826f bfb795"),
    "water":     ("14282f 1e3c45 2b5560 3f737c 5f959b", "15343f 1d4d5b 296a79 3f8995 64a9b0", "60675c 929b88 c5ccb4"),
    "ice":       ("3a4d62 52687f 7189a0 96adc0 c0d2de", "42607c 5b80a0 7ba1be a0c1d6 c8dfea", "7c8791 aab6bf dbe4e8"),
    "thunder":   ("241d29 372c3d 4e3f54 69566e 88738a", "3f2436 5c334c 7b4763 986079 b4818f", "6b563c 9b8056 c9ad7a"),
    "acid":      ("23280f 363e18 4e5825 6a7635 8b974e", "3a4310 546018 728122 91a035 b1bd58", "63603f 928e60 c4be8b"),
    "psychic":   ("2c1a30 432748 5d3963 7b5180 9c719e", "4a1c48 6a2b66 8c4185 ab5fa1 c886bb", "6b5a68 9b8997 cdbcc7"),
    "poison":    ("172319 243625 354d35 4b6849 688563", "2b1c33 41294c 5a3a68 755185 916fa0", "5b5f45 898d69 babd94"),
}


def rgb(h):
    return tuple(int(h[i:i + 2], 16) for i in (0, 2, 4)) + (255,)


def noise(x, y, k=0):
    """Repeatable 0..1 value per pixel."""
    n = (x * 374761393 + y * 668265263 + k * 2147483647) & 0xffffffff
    n = ((n ^ (n >> 13)) * 1274126177) & 0xffffffff
    return ((n ^ (n >> 16)) & 0xffff) / 65535


def scale_tone(x, y):
    """Small overlapping scales, 2 by 2 and shifted every other row: lit on top, shaded where the next one covers it."""
    lit = (x + y // 2) % 2 == 0
    return (3 if lit else 2) - y % 2


class Sheet:
    def __init__(self, w, h, palette):
        self.im = Image.new("RGBA", (w, h), (0, 0, 0, 0))
        self.scale, self.skin, self.horn = ([rgb(c) for c in part.split()] for part in palette)

    def put(self, x, y, ramp, tone):
        self.im.putpixel((int(x), int(y)), ramp[max(0, min(len(ramp) - 1, int(tone)))])

    def faces(self, u, v, w, h, d):
        """Rectangles of a box's faces: name -> (x, y, w, h)."""
        return {"top": (u + d, v, w, d), "bottom": (u + d + w, v, w, d), "west": (u, v + d, d, h), "north": (u + d, v + d, w, h),
                "east": (u + d + w, v + d, d, h), "south": (u + 2 * d + w, v + d, w, h)}


# ---- wings --------------------------------------------------------------------------------------------------------

def wing_bone(s, u, v, w, h, d, joint=True):
    """A limb: lit along its top edge, darker below, with a pale knuckle at each end."""
    base = {"top": 4, "north": 3, "south": 3, "east": 2, "west": 2, "bottom": 1}
    for name, (fx, fy, fw, fh) in s.faces(u, v, w, h, d).items():
        for y in range(fh):
            for x in range(fw):
                t = base[name]
                if name in ("north", "south"):
                    t -= y                                         # round the limb
                    if (x + y) % 4 == 3: t -= 1                    # scale seams
                if name == "top" and x % 4 == 3: t -= 1
                along = x if name in ("north", "top", "bottom") else fw - 1 - x
                if joint and w > 4 and along >= w - 1: t += 1
                s.put(fx + x, fy + y, s.scale, max(0, t))


def horn(s, u, v, w, h, d):
    for name, (fx, fy, fw, fh) in s.faces(u, v, w, h, d).items():
        for y in range(fh):
            for x in range(fw):
                s.put(fx + x, fy + y, s.horn, 2 - (y * 3) // max(1, fh) if name not in ("top", "bottom") else 2)


def horn_piece(s, u, v, w, h, piece):
    """Dark and scaly at the root, ridged along its length, pale at the tip. Texture rows run from the tip side down."""
    ramp = s.scale[1:4] + s.horn
    for name, (fx, fy, fw, fh) in s.faces(u, v, w, h, w).items():
        for y in range(fh):
            for x in range(fw):
                up = piece * 4 + (h - 1 - y if name not in ("top", "bottom") else h if name == "top" else 0)
                t = up * .42 + (.8 if name in ("north", "top") else -.5 if name == "south" else 0)
                if up % 2 == 0 and piece < 2: t -= .9                # growth ridges
                s.put(fx + x, fy + y, ramp, max(0, round(t)))


def membrane(s, u, v, w, h, tone):
    """Both sides of a flat sheet. tone(x, y) gives a ramp step or None for a gap; x runs out from the bone's base."""
    for y in range(h):
        for x in range(w):
            t = tone(x, y)
            if t is None: continue
            s.put(u + x, v + y, s.skin, t)                          # front
            s.put(u + 2 * w - 1 - x, v + y, s.skin, t - (1 if t > 1 else 0))   # back, a little darker


def finger_web(length, following, spread):
    """The web between one finger (along the top) and the next, `spread` degrees further down."""
    a = math.radians(spread)

    def reach(th):
        k = th / a
        straight = length * (1 - k) + following * k
        return straight * (1 - .30 * math.sin(math.pi * min(1, max(0, k))) ** .8) + .3

    def tone(x, y):
        px, py = x + .5, y + .5
        th, r = math.atan2(py, px), math.hypot(px, py)
        if th > a + .06: return None
        edge = reach(th)
        if r > edge: return None
        k = th / a
        if r > edge - 1.15: return 1                                # dark hem
        vein = min(abs(k - q) for q in (.36, .7)) * a * r           # distance to a vein, in pixels
        t = 2 + (1 if .1 < k < .9 and r > 5 else 0)
        if vein < .55 and r > 3: return t - 1
        if .42 < k < .62 and 7 < r < edge - 2: t += 1               # light through the thin middle
        if py < 1.4 or r < 4: t -= 1                                # shade against the bones
        if noise(x, y, int(length)) > .9: t -= 1
        return t
    return tone


def sail(width, inner, outer, struts):
    """The web below an arm bone: hangs `inner` deep at the body end and `outer` deep at the far end."""
    def tone(x, y):
        k = (x + .5) / width
        depth = inner * (1 - k) + outer * k - 2.4 * math.sin(math.pi * k)
        if y + .5 > depth: return None
        if y + 1.5 > depth: return 1
        t = 3 if y > 3 else 2
        if y < 1: t = 1
        for at, slope in struts:
            if abs(x - at - y * slope) < .55 and y > 1: return t - 1
        if y > 4 and depth - y > 4 and .25 < k < .8 and (x + y // 3) % 5 < 2: t += 1
        if noise(x, y, width) > .9: t -= 1
        return t
    return tone


# ---- tail ---------------------------------------------------------------------------------------------------------

def tail_segment(s, u, v, w, h, d, index):
    for name, (fx, fy, fw, fh) in s.faces(u, v, w, h, d).items():
        for y in range(fh):
            for x in range(fw):
                if name == "bottom":                                # pale belly plates
                    s.put(fx + x, fy + y, s.horn, 0 if y % 2 else 1 + (0 < x < fw - 1 and fw > 2))
                    continue
                if name in ("east", "west"):
                    along = x if name == "east" else fw - 1 - x
                    t = scale_tone(y + index, along) if fh > 1 else 2 + along % 2
                    t += 1 if y == 0 else -1 if y == fh - 1 else 0
                elif name == "top":
                    t = scale_tone(x, fh - 1 - y)
                    if fw > 2 and 0 < x < fw - 1: t -= 1            # darker saddle under the spines
                else:
                    t = scale_tone(x, y)
                s.put(fx + x, fy + y, s.scale, max(0, min(4, t)))


def tail_spines(s, u, v, d, big):
    """A row of back-swept spines: the two sides of a sheet 2 tall."""
    for side, ox in (("west", u), ("east", u + d)):
        for z in range(d):
            for y in range(2):
                solid = y == 1 and z % 5 in (0, 1, 2, 3) or y == 0 and z % 5 in ((1, 2, 3) if big else (2,))
                if not solid: continue
                x = ox + (z if side == "east" else d - 1 - z)
                s.put(x, v + d + y, s.horn if y == 0 else s.scale, (0 if z % 5 != 3 else 1) if y == 0 else 1)


BLADE = [1, 3, 7, 7, 5, 5, 3, 1]                                      # width of each row, from the tail to the point


def tail_blade(s, u, v):
    for ox in (u + 8, u + 15):
        for row, width in enumerate(BLADE):
            y = v + 7 - row                                          # texture rows run from the far end to the near end
            for x in range(7):
                off = abs(x - 3)
                if off > width // 2: continue
                edge = off == width // 2
                if off == 0: s.put(ox + x, y, s.scale, 3)
                elif edge: s.put(ox + x, y, s.scale, 1)
                else: s.put(ox + x, y, s.skin, 3 if row < 5 else 2)
        s.put(ox + 3, v, s.horn, 2)


def wings_and_tail(palette):
    s = Sheet(96, 96, palette)
    for name, (fx, fy, fw, fh) in s.faces(60, 0, 3, 4, 2).items():
        for y in range(fh):
            for x in range(fw): s.put(fx + x, fy + y, s.scale, scale_tone(x, y))
    wing_bone(s, 0, 0, 9, 2, 2)
    wing_bone(s, 24, 0, 12, 2, 2)
    horn(s, 72, 0, 1, 3, 1)
    lengths = (19, 18, 15)
    for i, n in enumerate(lengths): wing_bone(s, 0, 42 + i * 3, n, 1, 1, False)
    for i, n in enumerate(lengths):                                  # pale claw at each fingertip
        for name, (fx, fy, fw, fh) in s.faces(0, 42 + i * 3, n, 1, 1).items():
            if name == "east": s.put(fx, fy, s.horn, 2)
            elif name != "west":
                xs = (fx, fx + 1) if name == "south" else (fx + fw - 1, fx + fw - 2)
                s.put(xs[0], fy, s.horn, 2); s.put(xs[1], fy, s.horn, 1)
    membrane(s, 0, 8, 9, 13, sail(9, 9.5, 14, ((3, .15), (7, .1))))
    membrane(s, 20, 8, 12, 16, sail(12, 14, 16, ((3, .1), (7, .22))))
    membrane(s, 0, 27, 19, 13, finger_web(18.4, 17.2, 42))
    membrane(s, 40, 27, 18, 13, finger_web(17.2, 14.5, 42))
    for i, (box, uv) in enumerate(zip(((4, 4, 5), (4, 4, 5), (3, 3, 5), (3, 3, 5), (2, 2, 5), (1, 1, 4)), (0, 18, 36, 52, 68, 82))):
        tail_segment(s, uv, 57, *box, i)
        if i < 5: tail_spines(s, i * 12, 66, 5, i < 4)
    tail_blade(s, 60, 66)
    for piece, (u, w, h) in enumerate(((0, 2, 4), (10, 2, 4), (20, 1, 5))): horn_piece(s, u, 76, w, h, piece)
    return s.im


# ---- scales on the skin -------------------------------------------------------------------------------------------

def scales(palette, slim):
    s = Sheet(64, 64, palette)

    def patch(rect, density, salt):
        """Scales wherever density(x, y) beats the pixel's own chance, so a patch breaks up into single scales."""
        fx, fy, fw, fh = rect
        def on(x, y): return 0 <= x < fw and 0 <= y < fh and density(x, y) > noise((x + y // 2) // 2, y // 2, salt)
        for y in range(fh):
            for x in range(fw):
                if not on(x, y): continue
                t = scale_tone(x, y)
                if not on(x, y + 1): t = min(t, 1)                   # each patch casts a small shadow at its lower edge
                elif not on(x, y - 1): t = max(t, 2)
                s.put(fx + x, fy + y, s.scale, t)

    aw = 3 if slim else 4
    head = s.faces(0, 0, 8, 8, 8)
    fx, fy = head["north"][:2]
    for x, y, t in ((0, 5, 3), (0, 6, 2), (1, 6, 3), (0, 7, 1)):   # cheekbones; the face stays human
        s.put(fx + x, fy + y, s.scale, t); s.put(fx + 7 - x, fy + y, s.scale, t)
    patch(head["west"], lambda x, y: .75 - (7 - x) * .28 - abs(y - 6) * .15 if y > 3 else 0, 3)   # jaw, thicker toward the face
    patch(head["east"], lambda x, y: .75 - x * .28 - abs(y - 6) * .15 if y > 3 else 0, 4)

    body = s.faces(16, 16, 8, 12, 4)
    spine = lambda x, y: 1.2 if abs(x - 3.5) < (2.6 if y < 5 else 1 if y < 8 else 2) else .35 if abs(x - 3.5) < 3 else 0
    patch(body["south"], spine, 5)
    patch(body["west"], lambda x, y: .75 - abs(y - 5) * .11, 6)
    patch(body["east"], lambda x, y: .75 - abs(y - 5) * .11, 7)
    patch(body["north"], lambda x, y: (.8 if x in (0, 7) else .35 if x in (1, 6) else 0) * (1 if 2 < y < 10 else .4), 8)

    for (u, v, outer, inner, salt) in ((40, 16, "west", "east", 10), (32, 48, "east", "west", 20)):
        arm = s.faces(u, v, aw, 12, 4)
        fore = lambda x, y: 1.2 if y > 7 else (y - 3) * .24
        shoulder = lambda x, y: 1.1 - y * .33 if y < 4 else 0
        patch(arm[outer], lambda x, y: max(fore(x, y), shoulder(x, y)), salt)
        patch(arm["south"], lambda x, y: max(fore(x, y) * .9, shoulder(x, y) * .6), salt + 1)
        patch(arm["north"], lambda x, y: fore(x, y) * .75, salt + 2)
        patch(arm[inner], lambda x, y: .55 if y > 8 else .15 if y > 6 else 0, salt + 3)
        patch(arm["top"], lambda x, y: .7, salt + 4)
        for name in ("north", outer, "south"):                       # claws
            x0, y0, w, h = arm[name]
            for x in range(w):
                if (x + (name == "south")) % 2 == 0: s.put(x0 + x, y0 + h - 1, s.horn, 2 if name == "north" else 1)

    for (u, v, outer, inner, salt) in ((0, 16, "west", "east", 30), (16, 48, "east", "west", 40)):
        leg = s.faces(u, v, 4, 12, 4)
        shin = lambda x, y: (y - 4) * .22
        patch(leg[outer], lambda x, y: max(shin(x, y), .55 - abs(y - 1) * .2), salt)
        patch(leg["north"], lambda x, y: shin(x, y) * .8, salt + 1)
        patch(leg["south"], lambda x, y: max(shin(x, y) * .8, .6 - y * .25), salt + 2)
        patch(leg[inner], lambda x, y: shin(x, y) * .4, salt + 3)
    return s.im



# ---- a lizardfolk's hide ------------------------------------------------------------------------------------------

def hide(palette, slim):
    """Scales from head to foot, with a pale throat and belly. The clothes still show on the chest and thighs."""
    s = Sheet(64, 64, palette); aw = 3 if slim else 4

    def cover(rect, where=lambda x, y: True, pale=lambda x, y: False):
        fx, fy, fw, fh = rect
        for y in range(fh):
            for x in range(fw):
                if not where(x, y): continue
                if pale(x, y): s.put(fx + x, fy + y, s.horn, 1 if y % 2 else 2)
                else: s.put(fx + x, fy + y, s.scale, scale_tone(x, y) + (y == 0) - (y == fh - 1))

    head = s.faces(0, 0, 8, 8, 8)
    for name, rect in head.items(): cover(rect, pale=lambda x, y, n=name: n == "bottom" or n == "north" and y == 7 and 0 < x < 7)
    fx, fy = head["north"][:2]
    for x in (1, 6):                                                 # slit eyes under a heavy brow
        for dx in (0, 1 if x == 1 else -1): s.put(fx + x + dx, fy + 3, s.scale, 0)
        s.put(fx + x, fy + 4, s.skin, 4); s.put(fx + x + (1 if x == 1 else -1), fy + 4, s.scale, 0)
    snout = s.faces(32, 0, 5, 3, 3)
    for name, rect in snout.items(): cover(rect, pale=lambda x, y, n=name: n == "bottom" or n != "top" and y == 2)
    for x in (1, 3): s.put(snout["north"][0] + x, snout["north"][1], s.scale, 0)                     # nostrils
    for name in ("west", "north", "east"):
        x0, y0, w, _ = snout[name]
        for x in range(w): s.put(x0 + x, y0 + 1, s.scale, 0 if x % 2 else 1)                         # the mouth
    for name, rect in s.faces(50, 0, 1, 2, 2).items():
        for y in range(rect[3]):
            for x in range(rect[2]): s.put(rect[0] + x, rect[1] + y, s.skin, 3 - y)

    body = s.faces(16, 16, 8, 12, 4)
    cover(body["south"], lambda x, y: abs(x - 3.5) < (4 if y < 3 else 3 if y < 9 else 2))
    cover(body["north"], lambda x, y: y < 3 - abs(x - 3.5) * .5 or x in (0, 7) and y < 9, lambda x, y: 1 < x < 6)
    for side in ("west", "east"): cover(body[side], lambda x, y: y > 1 and y < 9 + x % 2)
    for u, v in ((40, 16), (32, 48)):
        for name, rect in s.faces(u, v, aw, 12, 4).items():
            cover(rect, lambda x, y, n=name: n == "bottom" or n != "top" and y > 1 + (x * 3 + len(n)) % 3)
            if name in ("north", "south", "west", "east"):
                for x in range(rect[2]):
                    if x % 2 == 0: s.put(rect[0] + x, rect[1] + rect[3] - 1, s.horn, 2)              # claws
    for u, v in ((0, 16), (16, 48)):
        for name, rect in s.faces(u, v, 4, 12, 4).items():
            cover(rect, lambda x, y, n=name: n == "bottom" or n != "top" and y > 5 + (x * 3 + len(n)) % 3)
            if name == "north":
                for x in (0, 2): s.put(rect[0] + x, rect[1] + 11, s.horn, 2)
    return s.im


if __name__ == "__main__":
    OUT.mkdir(parents=True, exist_ok=True)
    for key, palette in PALETTES.items():
        wings_and_tail(palette).save(OUT / f"{key}.png")
        scales(palette, False).save(OUT / f"{key}_scales.png")
        scales(palette, True).save(OUT / f"{key}_scales_slim.png")
        hide(palette, False).save(OUT / f"{key}_hide.png")
        hide(palette, True).save(OUT / f"{key}_hide_slim.png")
    print(f"wrote {len(PALETTES) * 5} textures to {OUT}")
