#!/usr/bin/env python3
"""Mimics: models, moves, skins, spawn eggs, loot, names and field notes for Lockjaw, Crackpot and Earworm.

The box each one hides as is drawn with the game's own chest, pot and jukebox textures at run time (see SKINS and
eternia.mimic.Mimic.boneTexture), so a mimic always matches the player's resource pack and folds up without a seam.
Only the creature inside is painted here, and all of that art is original.
Edit this script, not its outputs. Run from anywhere: python3 tools/generate_mimics.py
"""
import json, math, random
from pathlib import Path
from PIL import Image
from creature_materials import material_detail, cluster

ROOT = Path(__file__).resolve().parents[1] / "src/main/resources"
A, D = ROOT / "assets/eternia", ROOT / "data/eternia"
SKIN = 128           # skin atlas size; borrowed block textures use the same 0..128 UV space, scaled
FACES = ("north", "east", "south", "west", "up", "down")

# ---- colours: dark to light, with cool shadows and warm lights -----------------------------------------------------
def ramp(*hexes): return [tuple(int(h[i:i + 2], 16) for i in (0, 2, 4)) for h in hexes]
R = {
    "flesh": ramp("2a0f22", "4a1730", "74233a", "a03a3f", "c95c4a", "e58a63"),
    "gum": ramp("3a0d26", "641934", "93293f", "c2444c", "e27264", "f3a184"),
    "throat": ramp("0b0510", "160817", "260b20", "3c102a", "561734", "74233a"),
    "ivory": ramp("5c4636", "8d7152", "bda176", "decb9c", "f3e8c4", "fffbe6"),
    "iron": ramp("1c1d27", "30333f", "4a505c", "6d757f", "98a0a4", "cdd2cc"),
    "bark": ramp("22140f", "3a2216", "563520", "76502d", "98703f", "bc9458"),
    "chitin": ramp("170f26", "2a1a42", "43275f", "63387c", "8b549a", "bd82bb"),
    "clay": ramp("3b1717", "5f2820", "8a4029", "b25d38", "d2804e", "eba974"),
    "bone": ramp("4a3c3a", "766255", "a48f73", "cbb993", "e8dcb8", "fdf6dc"),
    "worm": ramp("5a2438", "8c3d4c", "bb6260", "de8f78", "f3bb98", "ffe1c2"),
    "brass": ramp("3a2010", "6b3f15", "9c691f", "cb9930", "ecc757", "fff0a0"),
    "wine": ramp("1c0716", "3a0c26", "621437", "8f2347", "bb4058", "dd6f70"),
    "vinyl": ramp("08080d", "101018", "1a1a26", "282838", "3c3c50", "5c5c74"),
}
LIGHT = {"up": .9, "north": .2, "west": 0, "east": -.35, "south": -.7, "down": -1.5}

class Model:
    def __init__(self, seed):
        self.bones, self.cubes, self.rng = [], [], random.Random(seed)
    def bone(self, name, parent, pivot, rot=None):
        b = {"name": name, "pivot": list(pivot)}
        if parent: b["parent"] = parent
        if rot: b["rotation"] = list(rot)
        self.bones.append(b)
    def cube(self, bone, origin, size, mat, detail="", inflate=0):
        """A box of our own art. Sizes are whole pixels, so its texture is never stretched."""
        self.cubes.append(dict(bone=bone, origin=origin, size=size, mat=mat, detail=detail, inflate=inflate))
    def block(self, bone, origin, size, uv, inflate=0):
        """A box wearing one of the game's block textures: uv gives every face in 0..128 space."""
        self.cubes.append(dict(bone=bone, origin=origin, size=size, faces=uv, inflate=inflate))

# ---- the game's own boxes ------------------------------------------------------------------------------------------
def vanilla_box(u, v, x, y, z, tex):
    """Face UVs of a block-entity box as the game lays it out (texture rows run bottom to top), seen from a creature
    that faces the way the block does."""
    k = SKIN / tex
    f = {"north": (u + 2 * z + x, v + z + y, x, -y), "south": (u + z, v + z + y, x, -y),
         "east": (u + z + x, v + z + y, z, -y), "west": (u, v + z + y, z, -y),
         "up": (u + z + x, v + z, x, -z), "down": (u + z, v, x, z)}
    return {n: tuple(c * k for c in r) for n, r in f.items()}

def plain_box(side, top, bottom, tex):
    k = SKIN / tex
    out = {n: tuple(c * k for c in side) for n in FACES[:4]}
    if top: out["up"] = tuple(c * k for c in top)
    if bottom: out["down"] = tuple(c * k for c in bottom)
    return out

# ---- Lockjaw: a chest that walks on its knuckles -------------------------------------------------------------------
def lockjaw():
    m, L = Model(1), 7
    m.bone("root", None, (0, 0, 0))
    m.bone("body", "root", (0, L, 0))
    m.bone("chest_base", "body", (0, L, 0))
    m.block("chest_base", (-7, L, -7), (14, 10, 14), vanilla_box(0, 19, 14, 10, 14, 64))
    m.bone("maw", "body", (0, L + 9, 0))
    m.cube("maw", (-6, L + 9.2, -6), (12, 1, 12), "throat", "maw")
    m.cube("maw", (-6, L + 10, 3), (12, 3, 3), "throat", "eyes")
    for x, h, w in ((-6.6, 3, 2), (-4, 2, 1), (-2.4, 2, 2), (.6, 3, 2), (3.2, 2, 1), (4.6, 3, 2)):
        m.cube("maw", (x, L + 9.7, -6.7), (w, h, 1), "ivory", "tooth_up")
    for s in (-6.7, 5.7):
        for z, h in ((-4.5, 2), (-2, 3), (.8, 2)): m.cube("maw", (s, L + 9.7, z), (1, h, 2), "ivory", "tooth_up")
    m.bone("lid", "body", (0, L + 9, 7))
    m.bone("chest_lid", "lid", (0, L + 9, 7))
    m.block("chest_lid", (-7, L + 9, -7), (14, 5, 14), vanilla_box(0, 0, 14, 5, 14, 64))
    m.block("chest_lid", (-1, L + 7, -8), (2, 4, 1), vanilla_box(0, 0, 2, 4, 1, 64))
    m.bone("palate", "lid", (0, L + 9, 0))
    m.cube("palate", (-6, L + 8.8, -6), (12, 1, 12), "gum", "palate")
    for x, h, w in ((-5.4, 2, 1), (-3.6, 3, 2), (-.8, 2, 1), (1.4, 3, 2), (4.2, 2, 1)):
        m.cube("palate", (x, L + 9 - h, -6.6), (w, h, 1), "ivory", "tooth_down")
    for s in (-6.6, 5.6):
        for z, h in ((-3.4, 3), (-.6, 2)): m.cube("palate", (s, L + 9 - h, z), (1, h, 2), "ivory", "tooth_down")
    m.bone("tongue", "body", (0, L + 10, 2), (4, 0, 0))
    m.cube("tongue", (-2.5, L + 10, -6), (5, 1, 8), "gum", "tongue")
    m.bone("tongue2", "tongue", (0, L + 10.5, -6), (30, 0, 0))
    m.cube("tongue2", (-2, L + 10, -12), (4, 1, 6), "gum", "tongue")
    m.bone("tongue3", "tongue2", (0, L + 10.5, -12), (34, 0, 0))
    m.cube("tongue3", (-1.5, L + 10, -17), (3, 1, 5), "gum", "tongue")
    for side, s in (("l", -1), ("r", 1)):
        a = f"arm_{side}"
        m.bone(a, "body", (s * 6, L + 6, -4), (-14, 0, -s * 50))
        m.cube(a, (s * 6 - 2, L - 1, -6), (4, 8, 4), "flesh", "muscle")
        m.cube(a, (s * 6 - 3, L + 3, -7), (6, 5, 6), "bark", "plank")
        m.bone(a + "2", a, (s * 6, L - .5, -4), (18, 0, s * 56))
        m.cube(a + "2", (s * 6 - 2.5, L - 8, -6.5), (5, 8, 5), "flesh", "muscle")
        m.cube(a + "2", (s * 6 - 3, L - 5, -7), (6, 3, 6), "iron", "band")
        m.bone("paw_" + side, a + "2", (s * 6, L - 8, -4), (-4, 0, -s * 6))
        m.cube("paw_" + side, (s * 6 - 3.5, L - 10.4, -9), (7, 3, 7), "flesh", "knuckle")
        for i in (-3, -.5, 2): m.cube("paw_" + side, (s * 6 + i, L - 10.4, -12), (1, 2, 3), "ivory", "claw")
        b = f"leg_{side}"
        m.bone(b, "body", (s * 5, L + 2, 5), (-24, 0, -s * 24))
        m.cube(b, (s * 5 - 2, L - 3, 3), (4, 6, 5), "flesh", "muscle")
        m.bone(b + "2", b, (s * 5, L - 2.5, 5), (24, 0, s * 24))
        m.cube(b + "2", (s * 5 - 1.5, L - 7, 3), (3, 5, 3), "flesh", "muscle")
        m.cube(b + "2", (s * 5 - 2.5, L - 7, 0), (5, 2, 6), "flesh", "knuckle")
        for i in (-2, 0, 1.5): m.cube(b + "2", (s * 5 + i - .5, L - 7, -2), (1, 1, 2), "ivory", "claw")
    return m, L, ["maw", "palate", "tongue", "arm_l", "arm_r", "leg_l", "leg_r"]

# ---- Crackpot: something with too many legs moved into a pot -------------------------------------------------------
def crackpot():
    m, L = Model(2), 5
    m.bone("root", None, (0, 0, 0))
    m.bone("body", "root", (0, L, 0))
    m.bone("pot_side", "body", (0, L, 0))
    side = plain_box((1, 0, 14, 16), None, None, 16)
    m.block("pot_side", (-7, L, -7), (14, 16, 14), side)
    m.bone("pot_base", "body", (0, L, 0))
    m.block("pot_base", (-7, L, -7), (14, 16, 14), {k: tuple(c * 4 for c in r) for k, r in {"up": (14, 13, 14, 14), "down": (0, 13, 14, 14)}.items()})
    neck = {k: (8 * i, 8, 8, 3) for i, k in enumerate(("east", "north", "west", "south"))} | {"up": (8, 0, 8, 8), "down": (16, 0, 8, 8)}
    collar = {k: (6 * i, 11, 6, 1) for i, k in enumerate(("east", "north", "west", "south"))}
    m.block("pot_base", (-4, L + 17, -4), (8, 3, 8), {k: tuple(c * 4 for c in r) for k, r in neck.items()}, -.1)
    m.block("pot_base", (-3, L + 16, -3), (6, 1, 6), {k: tuple(c * 4 for c in r) for k, r in collar.items()}, .2)
    m.bone("crack", "body", (0, L + 8, -6))
    m.cube("crack", (-5, L + 3, -7.15), (10, 9, 1), "throat", "crack")
    curve = [(-34, 5, 6), (-26, 5, 5), (22, 5, 5), (42, 5, 4), (46, 4, 4)]
    y, parent = L + 17, "body"
    for i, (rx, ln, w) in enumerate(curve):
        n = f"tail{i + 1}"
        m.bone(n, parent, (0, y, 0), (-rx, 0, 0))
        m.cube(n, (-w / 2, y - .5, -w / 2), (w, ln + 1, w), "chitin", "segment")
        m.cube(n, (-w / 2 - 1, y + .5, w / 2 - 1), (w + 2, ln - 1, 2), "clay", "shard")
        y += ln; parent = n
    m.bone("sting", parent, (0, y, 0), (-52, 0, 0))
    m.cube("sting", (-3, y - 1, -3), (6, 5, 6), "clay", "shard")
    m.cube("sting", (-1, y + 4, -1), (2, 4, 2), "ivory", "spike")
    m.bone("sting2", "sting", (0, y + 8, 0), (-32, 0, 0))
    m.cube("sting2", (-.5, y + 7.5, -.5), (1, 4, 1), "ivory", "spike")
    for side_, s in (("l", -1), ("r", 1)):
        for i, (z, yaw) in enumerate(((-3, 26), (1.5, -4), (5.5, -34))):
            n = f"leg_{side_}{i + 1}"
            m.bone(n, "body", (s * 6, L + 3, z), (0, s * yaw, -s * 26))
            m.cube(n, (s * 6 if s > 0 else -15, L + 2, z - 1), (9, 2, 2), "chitin", "limb")
            m.bone(n + "b", n, (s * 14.5, L + 3, z), (0, 0, s * 14))
            m.cube(n + "b", (s * 14.5 - 1.5, L - 4, z - 1.5), (3, 8, 3), "clay", "shard")
            m.cube(n + "b", (s * 14.5 - .5, L - 9.5, z - .5), (1, 6, 1), "bone", "spike")
        p = f"claw_{side_}"
        m.bone(p, "body", (s * 5, L + 4, -6), (0, -s * 22, 0))
        m.cube(p, (s * 5 - 1, L + 3, -12), (2, 2, 7), "chitin", "limb")
        m.bone(p + "2", p, (s * 5, L + 4, -12), (0, s * 34, 0))
        m.cube(p + "2", (s * 5 - 2.5, L + 1.5, -18), (5, 5, 6), "clay", "shard")
        for o, nm in ((-2, "a"), (1, "b")):
            m.bone(f"{p}_{nm}", p + "2", (s * 5 + o + .5, L + 4, -18), (0, 12 if o < 0 else -12, 0))
            m.cube(f"{p}_{nm}", (s * 5 + o, L + 2.5, -22), (1, 3, 5), "bone", "claw")
    limbs = [b["name"] for b in m.bones if b.get("parent") == "body" and not b["name"].startswith("pot")]
    return m, L, limbs

# ---- Earworm: a worm that wears a jukebox and sings through a horn -------------------------------------------------
def earworm():
    m, L = Model(3), 4
    m.bone("root", None, (0, 0, 0))
    m.bone("body", "root", (0, L, 0))
    m.bone("juke_side", "body", (0, L, 0))
    m.block("juke_side", (-8, L, -8), (16, 16, 16), plain_box((0, 0, 16, 16), None, (0, 0, 16, 16), 16))
    m.bone("juke_top", "body", (0, L, 0))
    m.block("juke_top", (-8, L, -8), (16, 16, 16), {"up": (0, 0, 128, 128)})
    m.bone("record", "body", (0, L + 16, 2))
    m.cube("record", (-6, L + 16.2, -4), (12, 1, 12), "vinyl", "record")
    y, parent = L + 16, "body"
    for i, (rx, ln, w) in enumerate([(-24, 5, 7), (-22, 4, 6), (12, 4, 6), (36, 4, 5), (34, 3, 5)]):
        n = f"neck{i + 1}"
        m.bone(n, parent, (0, y, 2), (-rx, 0, 0))
        m.cube(n, (-w / 2, y - 1, 2 - w / 2), (w, ln + 1, w), "worm", "rings")
        m.cube(n, (-w / 2 - .5, y + ln - 2.5, 1.5 - w / 2), (w + 1, 2, w + 1), "worm", "saddle")
        y += ln; parent = n
    m.bone("horn", parent, (0, y, 2), (38, 0, 0))
    m.cube("horn", (-2.5, y - 2, -1), (5, 5, 5), "brass", "tube")
    m.cube("horn", (-3.5, y - 3, -3), (7, 7, 2), "brass", "tube")
    m.cube("horn", (-4.5, y - 4, -5), (9, 9, 2), "wine", "throat_ring")
    c = y + .5
    for k, (dx, dy) in enumerate(((0, 1), (1, 0), (0, -1), (-1, 0))):
        n = f"petal{k + 1}"
        # Each petal hinges on the horn's rim and leans outward, like the flower of an old gramophone.
        m.bone(n, "horn", (dx * 4, c + dy * 4, -5), (-dy * 38, -dx * 38, 0))
        if dy: m.cube(n, (-5, c + dy * 4 - (0 if dy > 0 else 1), -11), (10, 1, 6), "brass", "petal_v")
        else: m.cube(n, (dx * 4 - (0 if dx > 0 else 1), c - 5, -11), (1, 10, 6), "brass", "petal_h")
    for x, y_ in ((-3, 3), (-1, 3.4), (1.6, 3), (-3, -3.6), (-.6, -4), (1.8, -3.6)):
        m.cube("horn", (x, c + y_ - (1.5 if y_ > 0 else -.5), -7), (1, 1, 2), "ivory", "claw")
    for side_, s in (("l", -1), ("r", 1)):
        m.bone(f"stalk_{side_}", "horn", (s * 2, y + 2, 1), (0, 0, s * 26))
        m.cube(f"stalk_{side_}", (s * 2 - .5, y + 2, .5), (1, 9, 1), "worm", "rings")
        m.cube(f"stalk_{side_}", (s * 2 - 1.5, y + 11, -.5), (3, 3, 3), "ivory", "eyeball")
        for i, z in enumerate((-5.5, 0, 5.5)):
            n = f"foot_{side_}{i + 1}"
            m.bone(n, "body", (s * 5.5, L + 1, z), (0, 0, s * 14))
            m.cube(n, (s * 5.5 - 2, L - 2.5, z - 2), (4, 4, 4), "worm", "rings")
            m.cube(n, (s * 5.5 - 2.5, L - 4.2, z - 3), (5, 2, 5), "worm", "saddle")
    limbs = [b["name"] for b in m.bones if b.get("parent") == "body" and not b["name"].startswith("juke")]
    return m, L, limbs

# ---- painting ------------------------------------------------------------------------------------------------------
def pack(cubes):
    x = y = row = 0
    for c in sorted((c for c in cubes if "mat" in c), key=lambda c: -(c["size"][1] + c["size"][2])):
        sx, sy, sz = c["size"]
        w, h = 2 * (sx + sz), sy + sz
        if x + w > SKIN: x, y, row = 0, y + row, 0
        assert y + h <= SKIN, "skin atlas is full"
        c["at"] = (x, y); x += w; row = max(row, h)

def layout(c):
    (u, v), (x, y, z) = c["at"], c["size"]
    return {"north": (u + z, v + z, x, y), "east": (u, v + z, z, y), "south": (u + 2 * z + x, v + z, x, y),
            "west": (u + z + x, v + z, z, y), "up": (u + z, v, x, z), "down": (u + z + x, v, x, z)}

def tone(c, face, x, y, w, h, rng):
    """How light this pixel is, 0..5, before rounding. Shape first, then the material's own detail."""
    d, side = c["detail"], face not in ("up", "down")
    t = 2.6 + LIGHT[face]
    if side and h > 2: t += .7 - 1.5 * y / (h - 1)
    if w > 3 and x == 0: t += .5
    if w > 3 and x == w - 1: t -= .7
    if d == "muscle":
        t += (.9, .1, -.9, .2)[(x * 2 + y // 3) % 4] * .8
        if side and y == h - 1: t -= .6
    elif d == "plank":
        if (y if side else x) % 3 == 2: t -= 1.7
        elif rng.random() < .18: t -= .9
        elif (y if side else x) % 3 == 0: t += .5
    elif d == "band":
        if side: t += (1.3, .1, -1.1)[min(y, 2)]
        if side and y == 1 and x % 3 == 1: t += 1.8
    elif d == "knuckle":
        t += .8 if x % 3 != 2 else -1.2
        if y == 0 and side: t += .5
    elif d in ("claw", "spike"): t += 1.2 - (2.2 * (y / max(1, h - 1)) if side and h > 2 else 0)
    elif d == "tooth_up": t += 1.4 - (2.0 * y / max(1, h - 1) if side else 0)
    elif d == "tooth_down": t += -.4 + (1.8 * y / max(1, h - 1) if side else 0)
    elif d == "tongue":
        mid = abs(x - (w - 1) / 2)
        t += .9 - mid * .5 - (1.3 if mid < .6 else 0) + (.4 if (x + y) % 3 == 0 else 0)
    elif d == "palate": t += (.7, -.3, -1.2)[(x if face in ("up", "down") else y) % 3] - .8
    elif d == "segment":
        if side: t += (.9, .4, -.2, -.6, -1.4)[y % 5]
        if side and w > 3 and x == 1 and y % 5 < 2: t += 1.1
    elif d == "limb": t += .8 if (x if w > h else y) % 4 == 0 else -.2
    elif d == "shard":
        edge = min(x, y, w - 1 - x, h - 1 - y)
        t += .6 if edge == 0 and (x == 0 or y == 0) else (-.8 if edge == 0 else 0)
        # Painted zigzag, like a decorated pot's pattern.
        if w > 3 and h > 3 and edge > 0 and (y + (x % 4 if x % 4 < 3 else 1)) % 4 == 1: t -= 1.8
        if rng.random() < .06: t -= 1.2
    elif d == "rings":
        k = y if side else x
        t += (.9, .5, -.9)[k % 3]
    elif d == "saddle": t += .9 if (side and y == 0) or face == "up" else -.4
    elif d == "tube":
        t += .9 * math.cos((x - w * .3) / max(1, w) * 6)
        if side and y == h - 1: t -= .5
    elif d in ("petal_v", "petal_h"):
        k = x if w >= h else y
        t += (1.4, .3, -.6, .1)[k % 4]
    # Material has its own relief. Broad clusters are more readable than single-pixel grit.
    material = {"flesh":"silk", "gum":"silk", "chitin":"chitin", "iron":"metal", "brass":"metal",
        "bark":"bark", "bone":"horn", "ivory":"horn", "clay":"stone", "worm":"scales",
        "gold":"metal", "raven":"feathers", "cloak":"cloth", "lining":"cloth",
        "blade":"metal", "leather":"fur", "sash":"cloth", "paper":"silk"}.get(c["mat"])
    if material and min(w,h)>=2 and d not in ("maw","eyes","crack","record","throat_ring","eyeball"):
        t += .70 * material_detail(material,x,y,w,h,len(c["mat"])+len(d))
        if side and y==0: t += .5
        if side and y==h-1 and h>3: t -= .65
    return t

def paint(m):
    skin, glow = Image.new("RGBA", (SKIN, SKIN)), Image.new("RGBA", (SKIN, SKIN))
    s, g = skin.load(), glow.load()
    def shine(px, col): s[px] = (*col, 255); g[px] = (*col, 255)
    for c in m.cubes:
        if "mat" not in c: continue
        ramp_, d = R[c["mat"]], c["detail"]
        for face, (u, v, w, h) in layout(c).items():
            for y in range(h):
                for x in range(w):
                    px = (u + x, v + y)
                    cx, cy = x - (w - 1) / 2, y - (h - 1) / 2
                    r = math.hypot(cx, cy)
                    s[px] = (*ramp_[max(0, min(5, round(tone(c, face, x, y, w, h, m.rng))))], 255)
                    if d == "maw":           # a throat going down, rimmed with wet gum
                        s[px] = (*(R["gum"][3 if (x + y) % 2 else 2] if max(abs(cx), abs(cy)) > w / 2 - 1.1 else R["throat"][max(0, min(5, int(r * .8)))]), 255)
                    elif d == "eyes":
                        s[px] = (*R["throat"][1 if (x + y) % 3 else 2], 255)
                    elif d == "crack":       # a jagged hole: everything outside it is see-through
                        jag = (0, 1, 0, 2, 1, 0, 1, 2, 0, 1)[(x + y * 3) % 10] * .55
                        if face != "north" or abs(cx) * .9 + abs(cy) * .95 > 5.2 - jag: s[px] = (0, 0, 0, 0)
                        else: s[px] = (*R["throat"][0 if abs(cx) * .9 + abs(cy) * .95 < 3.6 else 2], 255)
                    elif d == "record":
                        if r > 6.1 or face not in ("up", "down"): s[px] = (0, 0, 0, 0)
                        elif r > 3: s[px] = (*R["vinyl"][(3 if int(r * 1.4) % 2 else 1) + (1 if abs(abs(cx) - abs(cy)) < 1 and cx * cy > 0 else 0)], 255)
                        else: s[px] = (*R["wine"][4 if r < 2.2 else 3], 255)
                    elif d == "throat_ring" and face == "north":
                        s[px] = (*R["wine"][max(0, min(5, int(r * .95)))], 255)
                    elif d in ("petal_v", "petal_h") and r > max(w, h) * .5 + .3 and (w >= 6 or h >= 6) and min(w, h) > 1:
                        s[px] = (0, 0, 0, 0)
                    elif d == "eyeball":
                        if face == "north": shine(px, (28, 10, 20) if (x, y) == (1, 1) else (255, 214, 92))
            if d == "eyes" and face == "north":
                for ex, ey, big in ((2, 0, 1), (8, 0, 1), (5, 1, 0), (0, 2, 0), (11, 2, 0)):
                    for i in range(2 if big else 1):
                        for j in range(2 if big else 1): shine((u + ex + i, v + ey + j), (255, 206, 58) if j == 0 else (240, 128, 34))
            if d == "crack" and face == "north":
                for ex in (3, 6): shine((u + ex, v + 3), (190, 255, 120)); shine((u + ex, v + 4), (92, 214, 96))
                shine((u + 4, v + 6), (92, 214, 96))
    # Venom at the tip of the Crackpot's sting, and the glow down the Earworm's throat.
    for c in m.cubes:
        if c.get("bone") == "sting2":
            for u, v, w, h in list(layout(c).values())[:4]:
                for y in range(2): shine((u, v + y), (190, 255, 120) if y == 0 else (92, 214, 96))
        if c.get("detail") == "throat_ring":
            u, v, w, h = layout(c)["north"]
            for x, y in ((4, 4), (3, 4), (5, 4), (4, 3), (4, 5)): shine((u + x, v + y), (255, 150, 92))
    return skin, glow

# ---- moves ---------------------------------------------------------------------------------------------------------
def keys(*kv): return {f"{t:g}" if t else "0.0": list(v) for t, v in kv}
def wave(axis, amp, length, phase=0.0, base=0.0):
    out = []
    for i in range(9):
        v = [0, 0, 0]; v[axis] = round(base + amp * math.sin(2 * math.pi * (i / 8 + phase)), 2)
        out.append((round(length * i / 8, 3), v))
    return keys(*out)
def clip(length, loop, **bones): return {"loop": loop, "animation_length": length, "bones": bones}
def rot(*kv): return {"rotation": keys(*kv)}

def unfold(L, limbs, extra):
    """Shut box, a rattle, then everything bursts out. Folding up is the same thing backwards."""
    def shut(back):
        T = .9
        def k(*kv): return keys(*sorted(((round(T - t, 3), v) if back else (t, v)) for t, v in kv))
        b = {n: {"scale": k((0, (.01, .01, .01)), (.3, (.01, .01, .01)), (.55, (1.15, 1.15, 1.15)), (.7, (1, 1, 1)), (T, (1, 1, 1)))} for n in limbs}
        b["body"] = {"position": k((0, (0, -L, 0)), (.3, (0, -L, 0)), (.5, (0, 3, 0)), (.72, (0, -1, 0)), (T, (0, 0, 0))),
                     "rotation": k((0, (0, 0, 0)), (.08, (0, 0, 4)), (.16, (0, 0, -4)), (.24, (0, 0, 3)), (.3, (0, 0, 0)), (T, (0, 0, 0)))}
        for n, kv in extra.items(): b[n] = dict(b.get(n, {})) | {"rotation": k(*kv)}
        return clip(T, False, **b)
    return shut(False), shut(True), {n: {"scale": [.01, .01, .01]} for n in limbs} | {"body": {"position": [0, -L, 0]}}

def moves(name, L, limbs):
    a = {}
    if name == "lockjaw":
        a["idle"] = clip(2.4, True, lid=rot((0, (-20, 0, 0)), (1.2, (-27, 0, 0)), (2.4, (-20, 0, 0))), body={"position": wave(1, .5, 2.4)},
            tongue=dict(rotation=wave(1, 9, 2.4)), tongue2=dict(rotation=wave(1, 14, 2.4, .8)), tongue3=dict(rotation=wave(1, 18, 2.4, .6)))
        a["walk"] = clip(.8, True, lid=dict(rotation=wave(0, 9, .4, 0, -24)), body={"position": wave(1, 1.1, .4), "rotation": wave(2, 4, .8)},
            arm_l=dict(rotation=wave(0, 30, .8)), arm_r=dict(rotation=wave(0, 30, .8, .5)), arm_l2=dict(rotation=wave(0, 16, .8, .2)), arm_r2=dict(rotation=wave(0, 16, .8, .7)),
            leg_l=dict(rotation=wave(0, 26, .8, .5)), leg_r=dict(rotation=wave(0, 26, .8)), tongue2=dict(rotation=wave(1, 20, .8)), tongue3=dict(rotation=wave(1, 26, .8, .8)))
        a["attack"] = clip(.6, False, lid=rot((0, (-24, 0, 0)), (.2, (-82, 0, 0)), (.32, (0, 0, 0)), (.42, (-14, 0, 0)), (.6, (-24, 0, 0))),
            body={"position": keys((0, (0, 0, 0)), (.2, (0, 2, 3)), (.32, (0, 0, -6)), (.6, (0, 0, 0))), "rotation": keys((0, (0, 0, 0)), (.2, (-20, 0, 0)), (.32, (16, 0, 0)), (.6, (0, 0, 0)))},
            arm_l=rot((0, (0, 0, 0)), (.2, (-50, 0, 0)), (.32, (20, 0, 0)), (.6, (0, 0, 0))), arm_r=rot((0, (0, 0, 0)), (.2, (-50, 0, 0)), (.32, (20, 0, 0)), (.6, (0, 0, 0))))
        a["special"] = clip(.9, False, lid=rot((0, (-24, 0, 0)), (.15, (-70, 0, 0)), (.6, (-70, 0, 0)), (.7, (0, 0, 0)), (.9, (-24, 0, 0))),
            tongue={"scale": keys((0, (1, 1, 1)), (.2, (1, 1, 2.6)), (.45, (1, 1, 2.6)), (.65, (1, 1, .5)), (.9, (1, 1, 1)))},
            tongue2=rot((0, (0, 0, 0)), (.2, (-28, 0, 0)), (.45, (-28, 0, 0)), (.65, (0, 0, 0))), tongue3=rot((0, (0, 0, 0)), (.2, (-32, 0, 0)), (.45, (-32, 0, 0)), (.65, (0, 0, 0))))
        extra = {"lid": [(0, (0, 0, 0)), (.3, (0, 0, 0)), (.5, (-78, 0, 0)), (.72, (-10, 0, 0)), (.9, (-20, 0, 0))]}
    elif name == "crackpot":
        sway = {f"tail{i}": dict(rotation=wave(2, 4, 3.0, -.1 * i)) for i in range(1, 6)}
        pinch = lambda s, n: {f"claw_{s}_a": dict(rotation=wave(1, 14, n, 0, 6)), f"claw_{s}_b": dict(rotation=wave(1, -14, n, 0, -6))}
        a["idle"] = clip(3.0, True, body={"position": wave(1, .6, 3.0)}, **sway, **pinch("l", 1.5), **pinch("r", 1.5))
        legs = {}
        for s, sg in (("l", -1), ("r", 1)):
            for i in range(3):
                p = ((i + (s == "r")) % 2) * .5
                legs[f"leg_{s}{i + 1}"] = {"rotation": keys(*[(round(.5 * k / 8, 3), (0, round(24 * math.sin(2 * math.pi * (k / 8 + p)), 2), round(sg * max(0, 20 * math.cos(2 * math.pi * (k / 8 + p))), 2))) for k in range(9)])}
        a["walk"] = clip(.5, True, body={"position": wave(1, .7, .25), "rotation": wave(2, 3, .5)}, **legs, **{f"tail{i}": dict(rotation=wave(2, 7, .5, -.12 * i)) for i in range(1, 6)})
        a["attack"] = clip(.6, False, tail1=rot((0, (0, 0, 0)), (.2, (-14, 0, 0)), (.34, (44, 0, 0)), (.6, (0, 0, 0))), tail3=rot((0, (0, 0, 0)), (.2, (-24, 0, 0)), (.34, (26, 0, 0)), (.6, (0, 0, 0))),
            tail4=rot((0, (0, 0, 0)), (.2, (-20, 0, 0)), (.34, (-14, 0, 0)), (.6, (0, 0, 0))), sting=rot((0, (0, 0, 0)), (.34, (-52, 0, 0)), (.6, (0, 0, 0))), body={"rotation": keys((0, (0, 0, 0)), (.2, (-10, 0, 0)), (.34, (12, 0, 0)), (.6, (0, 0, 0)))})
        a["special"] = clip(.9, False, body={"rotation": keys((0, (0, 0, 0)), (.9, (0, 360, 0))), "position": keys((0, (0, 0, 0)), (.2, (0, 5, 0)), (.7, (0, 5, 0)), (.9, (0, 0, 0)))}, tail1=rot((0, (0, 0, 0)), (.2, (-40, 0, 0)), (.7, (-40, 0, 0)), (.9, (0, 0, 0))))
        extra = {}
    else:
        neck = lambda amp, n: {f"neck{i}": dict(rotation=wave(2, amp, n, -.12 * i)) for i in range(1, 6)}
        spin = lambda n: {"record": {"rotation": keys((0, (0, 0, 0)), (n / 2, (0, 180, 0)), (n, (0, 360, 0)))}}
        a["idle"] = clip(3.0, True, body={"position": wave(1, .4, 1.5)}, **neck(7, 3.0), **spin(3.0), stalk_l=dict(rotation=wave(0, 12, 3.0)), stalk_r=dict(rotation=wave(0, 12, 3.0, .4)))
        feet = {f"foot_{s}{i + 1}": {"rotation": wave(0, 30, .6, i / 3 + (.5 if s == "r" else 0))} for s in "lr" for i in range(3)}
        a["walk"] = clip(.6, True, body={"position": wave(1, .8, .3), "rotation": wave(2, 3, .6)}, **feet, **neck(6, .6), **spin(.6))
        a["attack"] = clip(.6, False, neck1=rot((0, (0, 0, 0)), (.2, (-24, 0, 0)), (.34, (50, 0, 0)), (.6, (0, 0, 0))), neck3=rot((0, (0, 0, 0)), (.2, (-20, 0, 0)), (.34, (22, 0, 0)), (.6, (0, 0, 0))), horn=rot((0, (0, 0, 0)), (.2, (24, 0, 0)), (.34, (-40, 0, 0)), (.6, (0, 0, 0))), **spin(.6))
        petals = {f"petal{i + 1}": rot((0, (0, 0, 0)), (.2, (-dy * 24, -dx * 24, 0)), (.75, (-dy * 24, -dx * 24, 0)), (.9, (0, 0, 0))) for i, (dx, dy) in enumerate(((0, 1), (1, 0), (0, -1), (-1, 0)))}
        a["special"] = clip(.9, False, neck1=rot((0, (0, 0, 0)), (.25, (-22, 0, 0)), (.4, (18, 0, 0)), (.75, (18, 0, 0)), (.9, (0, 0, 0))), **petals, **spin(.9),
            horn={"scale": keys((0, (1, 1, 1)), (.25, (.85, .85, .85)), (.4, (1.3, 1.3, 1.3)), (.5, (1.15, 1.15, 1.15)), (.6, (1.3, 1.3, 1.3)), (.7, (1.15, 1.15, 1.15)), (.9, (1, 1, 1)))})
        extra = {}
    a["unfold"], a["fold"], still = unfold(L, limbs, extra)
    a["folded"] = clip(1, True, **still)
    return {"format_version": "1.8.0", "animations": a}

# ---- everything else -----------------------------------------------------------------------------------------------
def egg(shell, spots, dark):
    im = Image.new("RGBA", (16, 16)); p = im.load(); rng = random.Random(shell[3][0])
    for y in range(16):
        for x in range(16):
            dx, dy = (x - 7.5) / 5.4, (y - 8.6) / (6.4 if y > 8 else 7.6)
            r = dx * dx + dy * dy
            if r > 1: continue
            t = 4.2 - (x + y) / 7.5
            p[x, y] = (*(dark if r > .74 else shell[max(1, min(5, round(t)))]), 255)
    for x, y in ((5, 4), (9, 6), (4, 9), (7, 11), (11, 10)):   # spots
        for i in range(2): p[x + i, y] = (*spots[4 - i], 255)
    for x in range(4, 12): p[x, 8] = (*R["throat"][0], 255)     # a grin, because it is a mimic
    for x in range(4, 12, 2): p[x, 9] = (*R["ivory"][4], 255)
    return im

def write(path, obj):
    path.parent.mkdir(parents=True, exist_ok=True); path.write_text(json.dumps(obj, indent=1, ensure_ascii=False) + "\n")

def item(name, lo, hi, chance=1.0, looting=False):
    mods = [{"type": "minecraft:set_count", "count": {"type": "minecraft:uniform", "min": lo, "max": hi}}]
    if looting: mods.append({"type": "minecraft:enchanted_count_increase", "enchantment": "minecraft:looting", "count": {"type": "minecraft:uniform", "min": 0, "max": 1}})
    pool = {"rolls": 1, "entries": [{"type": "minecraft:item", "name": name, "modifier": mods}]}
    if chance < 1: pool["condition"] = {"type": "minecraft:random_chance", "chance": chance}
    return pool
def one_of(chance, *names):
    return {"condition": {"type": "minecraft:all_of", "terms": [{"type": "minecraft:killed_by_player"}, {"type": "minecraft:random_chance", "chance": chance}]},
            "rolls": 1, "entries": [{"type": "minecraft:item", "name": n} for n in names]}

MIMICS = {
    "lockjaw": dict(name="Lockjaw", build=lockjaw, egg=("bark", "gum"), tao=160, loot=[item("minecraft:chest", 1, 1), item("minecraft:gold_nugget", 3, 9, looting=True), item("minecraft:slime_ball", 1, 3, looting=True), one_of(.35, "minecraft:emerald", "minecraft:diamond", "minecraft:golden_apple")],
        danger=3, note="A chest with opinions. It sits perfectly still until you reach inside, then it holds on, and it likes to swallow a snack out of your pack. Kill it and everything it ate comes back up. Watch for a lid that lifts when nobody is touching it. [SRD 5.2.1 Mimic]"),
    "crackpot": dict(name="Crackpot", build=crackpot, egg=("clay", "chitin"), tao=70, loot=[item("minecraft:brick", 1, 4, looting=True), item("minecraft:spider_eye", 0, 2, looting=True), one_of(.4, "minecraft:danger_pottery_sherd", "minecraft:skull_pottery_sherd", "minecraft:prize_pottery_sherd", "minecraft:plenty_pottery_sherd")],
        danger=2, note="Something with too many legs found a pot that fit. It is quick, its sting is venomous, and it would rather scuttle off and pretend again than fight fair. Pots do not wobble by themselves."),
    "earworm": dict(name="Earworm", build=earworm, egg=("worm", "brass"), tao=160, loot=[item("minecraft:jukebox", 1, 1, .5), item("minecraft:copper_ingot", 1, 4, looting=True), one_of(.5, "minecraft:music_disc_cat", "minecraft:music_disc_13", "minecraft:music_disc_blocks", "minecraft:music_disc_chirp", "minecraft:music_disc_mellohi", "minecraft:music_disc_stal", "minecraft:music_disc_ward", "minecraft:music_disc_wait")],
        danger=3, note="A lone jukebox, playing to nobody, in the middle of the woods. Go closer and the tune gets stuck in your head: it pulls you in and leaves you reeling. An honest jukebox needs a disc."),
}

def main():
    lang, notes = {}, []
    souls_path = ROOT / "eternia/registry/creature_souls.json"; souls = json.loads(souls_path.read_text())
    for name, info in MIMICS.items():
        m, lift, limbs = info["build"]()
        pack(m.cubes)
        for b in m.bones:
            mine = []
            for c in m.cubes:
                if c["bone"] != b["name"]: continue
                faces = c["faces"] if "faces" in c else layout(c)
                cube = {"origin": [round(v, 2) for v in c["origin"]], "size": list(c["size"]), "uv": {f: {"uv": [r[0], r[1]], "uv_size": [r[2], r[3]]} for f, r in faces.items()}}
                if c["inflate"]: cube["inflate"] = c["inflate"]
                mine.append(cube)
            if mine: b["cubes"] = mine
        write(A / f"geo/{name}.geo.json", {"format_version": "1.12.0", "minecraft:geometry": [{"description": {"identifier": f"geometry.eternia.{name}", "texture_width": SKIN, "texture_height": SKIN}, "bones": m.bones}]})
        write(A / f"animations/{name}.animation.json", moves(name, lift, limbs))
        skin, glow = paint(m)
        folder = A / "textures/entity/mimic"; folder.mkdir(parents=True, exist_ok=True)
        skin.save(folder / f"{name}.png"); glow.save(folder / f"{name}_glow.png")
        e = f"{name}_spawn_egg"; shell, spots = (R[k] for k in info["egg"])
        egg(shell, spots, shell[0]).save(A / f"textures/item/creature/{e}.png")
        write(A / f"items/{e}.json", {"model": {"type": "minecraft:model", "model": f"eternia:item/{e}"}})
        write(A / f"models/item/{e}.json", {"parent": "minecraft:item/generated", "textures": {"layer0": f"eternia:item/creature/{e}"}})
        write(D / f"loot_table/entities/{name}.json", {"type": "minecraft:entity", "pools": info["loot"]})
        lang[f"entity.eternia.{name}"] = info["name"]; lang[f"item.eternia.{e}"] = f"{info['name']} Spawn Egg"
        notes.append(f"{info['name']}|{info['note']}\\n\\nDanger: {'*' * info['danger']}{'.' * (5 - info['danger'])}  (mimic, overworld and nether)")
        souls["typical_tao"][f"eternia:{name}"] = info["tao"]
    souls_path.write_text(json.dumps(souls, indent=2) + "\n")
    (ROOT / "mimic_notes.txt").write_text("\n".join(notes) + "\n")
    p = A / "lang/en_us.json"; j = json.loads(p.read_text()); j.update(lang); p.write_text(json.dumps(j, indent=2, ensure_ascii=False) + "\n")
    print(f"{len(MIMICS)} mimics written")

if __name__ == "__main__": main()

