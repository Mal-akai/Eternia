#!/usr/bin/env python3
"""Draws the twelve craftable Dragonkind wing suits: wings (64x64), tail (96x64) and chest and shoulder plates (64x32).

Original Eternia art. Every suit takes after the dragon of its element: the same colours, the same kind of wing (feathers,
torn skin, false eyes...), the same growths and the same glowing marks. The colours are those of the dragon bodies
(ELEMENTS in tools/generate_dragon_builds.py): change both together. Glowing pixels are saved again in <sheet>_glow.png.
The layouts match WingRig.java, WingTail.java and WingPlates.java in src/main/java/eternia/dragonkind.

Usage: python3 tools/generate_wing_suits.py [set ...]     (needs Pillow)
"""
import math
import sys
from pathlib import Path
from PIL import Image

GEAR = Path(__file__).resolve().parent.parent / "src/main/resources/assets/eternia_dragonkind/textures/entity/dragon_gear"


def rgb(h): return tuple(int(h[i:i + 2], 16) for i in (0, 2, 4)) + (255,)


def ramp(three, n):
    """n steps through a dark, a middle and a light colour."""
    a, b, c = (rgb(h) for h in three.split())
    out = []
    for i in range(n):
        t = i / (n - 1) * 2
        p, q, f = (a, b, t) if t <= 1 else (b, c, t - 1)
        out.append(tuple(round(u + (v - u) * f) for u, v in zip(p, q)))
    return out


def listed(line): return [rgb(h) for h in line.split()]


BONE, MOSS, CLOUD = listed("5f4a3c 8d7354 b99d74 dcc698 f6ebcb"), listed("26361a 3b5420 567329 7c9738 abc05a"), listed("5d6b8c 8e9dba b9c6da dde6f0 ffffff")


class Look:
    """hide, glow, belly, wing: the dragon's colours. web: the kind of wing. mark: the glowing sign on its plates.
    plate, growth, crest: which ramp paints the plates, what grows on the arms and spikes, and the crest of the tail. blade: tail tip."""
    def __init__(self, hide, glow, belly, wing, web, mark, plate="hide", growth="bone", crest=None, blade="spade"):
        self.hide, self.glow = (ramp(hide, 7), ramp(glow, 6)) if len(hide) < 30 else (listed(hide), listed(glow))
        self.belly, self.wing = (ramp(belly, 6), ramp(wing, 6)) if len(belly) < 30 else (listed(belly), listed(wing))
        self.bone, self.moss, self.cloud = BONE, MOSS, CLOUD
        self.web, self.mark, self.blade = web, mark, blade
        self.plate, self.growth = getattr(self, plate), getattr(self, growth)
        self.crest = getattr(self, crest) if crest else self.growth


SETS = {
    "inferno":   Look("1b1420 2b2131 3e3143 554557 70606e 8b7a82 a6959a", "7a1512 c9301a f4661c ff9c2a ffd257 fff3b4", "4a1220 741f22 a53622 d05c26 ea8a35 f8b655",
                      "320d1c 521220 7a1a23 a62923 cf4322 ee6d24", "skin", "crack", growth="glow", crest="hide"),
    "glacial":   Look("16233f 4f7196 d3e6ee", "1d5f9c 4fd0f2 f2ffff", "3f6a92 8fc0d8 eef9fb", "17305e 2f79b5 9fe3f5", "frost", "frost", growth="glow", blade="shard"),
    "light":     Look("7d6a6c dccdb8 fffdf2", "c07a1c ffd34f fffbe0", "7a4614 d9942a ffe07a", "9a5c1c f0c060 fffbea", "feather", "sun", plate="belly", growth="belly", crest="wing", blade="fan"),
    "withered":  Look("0d0a14 2f2740 7d6f94", "4a1280 b13df0 f5cfff", "1d1030 4b2a6b 9562b8", "12081f 47166e a63ad6", "tatter", "crack", plate="bone", blade="bone"),
    "tempest":   Look("28566e 74c0c4 f4fff6", "148f9c 5cf2dc f6fff6", "6f9fa6 c4e8da ffffff", "1d6c8a 4fc9c8 e2fff0", "feather", "swirl", growth="wing", blade="streamers"),
    "earth":     Look("2c1f18 75583c c4a878", "3f6b1c 9ccc3a eeffa8", "4d3a22 947345 d8bd84", "3a2417 7a4d28 bd8f45", "leaf", None, growth="moss", blade="leaf"),
    "lightning": Look("15132f 3d3a72 9a93c4", "b8780c ffdc2e fffcd0", "43356f 8a68a8 e8c86a", "1e1450 5a35a8 f0c23c", "bolt", "bolt", growth="glow", blade="bolt"),
    "water":     Look("0b2338 1f6080 7fc4cc", "0c6ea8 2fd4e8 e6ffff", "2b6f86 6fbfc0 daf5e2", "0a2f5c 1379a8 4fe0d8", "manta", "spots", growth="wing", blade="fluke"),
    "thunder":   Look("1a2036 4a587c a9bbd8", "3563c9 8fc4ff ffffff", "4d5a70 93a3b8 e2eaf2", "1d2450 4660b0 a6d0fa", "storm", "rings", growth="cloud"),
    "acid":      Look("1c2a1c 48602c a9b45c", "6d8a0a d4f21e fdffc0", "5b5e16 a5ab2e eef08a", "2f3a0a 7d9414 d8ea3c", "slime", "spots", growth="glow"),
    "psychic":   Look("2a1238 74407f d9a3cf", "9c1f8c ff6fd0 fff0fb", "6a2f6c b86aa8 f6cbe2", "3c1056 a13a9c ff94cf", "eye", "swirl", growth="glow"),
    "poison":    Look("12241c 2f5f42 8fb887", "3c8a18 86f03c f0ffc4", "3a2350 75489a c593dc", "241038 663093 b05fd6", "spots", "spots"),
}


def tone(ramp, t): return ramp[max(0, min(len(ramp) - 1, round(t)))]


def patch(i, j, seed):
    """-1..1 in ragged clusters of a few pixels, so tone changes read as texture and not as noise."""
    def cell(a, b, k): return ((a * 73856093 ^ b * 19349663 ^ (seed + k) * 83492791) >> 5) % 101 / 50 - 1
    j2 = j + (i // 2) % 2
    return .65 * cell((i + j // 2) // 4, j2 // 3, 1) + .35 * cell(i // 2, j // 2, 2)


# ---- Wings: x 0-47, y 0-35 is the spread membrane seen flat, shifted by (1, 14); feathers below it; arms and claws at x 48-63. ----
ROOT, ELBOW, WRIST, FLANK = (2.35, 3.25), (10, 2), (18, -10), (1.9, 10.7)
TIPS = ((38, -10), (32, 2), (24, 11), (14, 13), (6, 11))


def away(p, a, b):
    """Distance from p to the line between a and b."""
    dx, dy = b[0] - a[0], b[1] - a[1]
    t = max(0, min(1, ((p[0] - a[0]) * dx + (p[1] - a[1]) * dy) / (dx * dx + dy * dy)))
    return math.hypot(p[0] - a[0] - dx * t, p[1] - a[1] - dy * t)


def left(p):
    """How far p is inside the scalloped back edge, and which hollow it belongs to."""
    best = (99, 0)
    hem = TIPS + (FLANK,)
    for i, (a, b) in enumerate(zip(hem, hem[1:])):
        dx, dy = b[0] - a[0], b[1] - a[1]
        long = math.hypot(dx, dy)
        t = ((p[0] - a[0]) * dx + (p[1] - a[1]) * dy) / long ** 2
        if not -.12 <= t <= 1.12: continue
        inside = (dx * (p[1] - a[1]) - dy * (p[0] - a[0])) / long * -1
        inside = -inside if (dx * (WRIST[1] - a[1]) - dy * (WRIST[0] - a[0])) > 0 else inside
        depth = inside - .2 * long * math.sin(math.pi * max(0, min(1, t)))
        if depth < best[0]: best = (depth, i)
    return best


def membrane(put, s):
    web, wing, glow = s.web, s.wing, s.glow
    for v in range(36):
        for u in range(48):
            x, y = u - .5, v - 13.5
            hem, hollow = left((x, y))
            arm = min(away((x, y), ROOT, ELBOW), away((x, y), ELBOW, WRIST), away((x, y), WRIST, TIPS[0]))
            near = min(away((x, y), WRIST, t) for t in TIPS[1:])
            hole = patch(int(x * .8) + 40, int(y * .8) + 40, 9)
            if web == "tatter":
                hem -= 1.2 + 1.7 * patch(u, 0, 3) + 1.4 * patch(u * 2, v // 6, 6)
                if arm > 4 and near > 1.2 and hole > .62: continue
            if web == "slime" and hem > -2.6 and u % 5 == 2: hem += 2.4                 # drips
            if web == "manta": hem += 1.4
            if hem < 0: continue
            # Dark in the folds by the arm and the fingers, bright where the skin stretches, brightest at the edge.
            t = .5 + min(1, arm / 16) * 2.6 + min(near, 4) * .32 - (1 if near < 1 else 0) + .5 * patch(u, v // 3, 5)
            if hem < 4: t += (4 - hem) * .4
            c = tone(glow, 3) if hem < 1 else tone(glow, 2) if hem < 1.8 + patch(u, 0, 8) * .8 else None
            if web == "manta":                                                          # pale spots on a dark back, like a ray
                c = tone(wing, 5) if hem < 1.4 else None
                if arm > 3 and hem > 2 and (u % 6 - 3) ** 2 + ((v + u // 6 * 3) % 7 - 3) ** 2 < 2: c = tone(glow, 4 if (u // 6) % 2 else 3)
            elif web == "tatter": c = tone(wing, 4) if hem < 1 else tone(glow, 2) if c and hole > .2 else None
            elif web == "frost":                                                        # ice creeping in from the edge
                if hem < 5 + 3 * patch(u, v // 2, 4) and ((u + v) % 4 == 0 or (u - v) % 5 == 0): c = tone(glow, 4)
            elif web == "leaf":                                                         # veins, a mossy hem and autumn blotches
                if near < 5 and int(y + near + 40) % 4 == 0: t -= 1.4
                c = tone(MOSS, 4 if hem < 1 else 3) if hem < 2.2 + patch(u, 0, 8) else tone(MOSS, 2) if hole > .55 else None
            elif web == "bolt":
                bend = abs((x * 1.5 + y + 40) % 14 - 5 - 2.6 * ((int(y + 40) // 4) % 2))
                if bend < .9 and arm > 1.5: c = tone(glow, 4)
            elif web == "eye":                                                          # a great false eye on each wing
                d = math.hypot((x - 24.3) * .95, (y - .6) * 1.1)
                if d < 6.4: c = tone(glow, 1) if d > 5.3 else tone(wing, 0) if d > 4 else tone(glow, 3) if d > 2.2 else tone(wing, 0) if d > .9 else tone(glow, 5)
            elif web in ("spots", "slime"):
                if hole > (.55 if web == "spots" else .45) and arm > 2 and hem > 1: c = tone(glow, 3 if hole > .75 else 2)
            elif web == "storm":                                                        # sound rolling out from the wrist
                ring = math.hypot(x - WRIST[0], y - WRIST[1]) % 7
                if ring < 1 and arm > 2: c = tone(glow, 2)
            put(u, v, c or tone(wing, t))


def feathers(put, s):
    """Two flight feathers, the middle row and the short row. Each is 4 wide with its root at the top."""
    for n, long in enumerate((26, 26, 16, 9)):
        for j in range(long):
            for i in range(4):
                end = long - 1 - j
                if end < 2 and i in ((0, 3) if end else (0, 2, 3)): continue
                if n < 2 and j > 8 and (j * 3 + n * 5) % 11 == 0 and i == 3: continue    # a split in the vane
                t = (2.6 if s.belly is s.plate else 1.6) + 3.2 * j / long + (.7 if i == 1 else 0) - (1.3 if i == 3 else 0) - n % 2 * .5 + (n > 1) * .4
                c = tone(s.wing, t)
                if n < 2 and end in (3, 4): c = tone(s.glow, 2 if end == 4 else 3)       # a bright bar near the tip
                put(n * 4 + i, 36 + j, c)


def rig(put, s):
    feathers(put, s) if s.web == "feather" else membrane(put, s)
    for u, v, w, h in ((48, 0, 3, 10), (51, 0, 3, 16)):                                  # arm: overlapping plates
        for j in range(h):
            for i in range(w):
                t = (4.4, 3.4, 2.4, 1)[j % 4] - (i != 1) * .9
                c = tone(s.plate, t - (len(s.plate) == 5) * .6)
                if s.mark == "crack" and j % 8 in (3, 4) and i != (j + u) % 3: c = tone(s.glow, 3 if i == 1 else 2)
                elif s.mark and s.mark != "crack" and j % 8 == 5 and i == 1: c = tone(s.glow, 3)
                put(u + i, v + j, c)
    for j in range(3):
        for i in range(3): put(54 + i, j, tone(s.plate, 4 - j - (i != 1)))
    for j in range(28):                                                                  # fingers, paler toward the tip
        for i in range(2): put(58 + i, j, tone(s.hide, 1.2 + j / 28 * 2.4 + (i == 0) * .8 - (j % 5 == 4)))
    for j in range(4):
        for i in range(2):
            put(60 + i, j, tone(s.glow if s.growth is s.glow else BONE, 1.4 + j - i * .7))  # claws
            put(62 + i, j, tone(s.growth, 1.2 + j * 1.1 - i * .8))                          # what grows on the arm


# ---- Tail ----
SEGMENTS = ((6, 5, 6), (5, 5, 6), (5, 4, 6), (4, 4, 5), (3, 3, 5), (3, 3, 5), (2, 2, 5), (1, 1, 4))
SEGMENT_UV = ((0, 0), (24, 0), (46, 0), (68, 0), (0, 11), (16, 11), (32, 11), (46, 11))
CREST = (3, 3, 3, 3, 2, 2, 1)
# Half-width of the flat blade in each row, from the tail to the point; -1 leaves a gap in the middle.
BLADES = {"spade": [0, 1, 3, 5, 5, 4, 3, 3, 2, 1, 0, 0], "bone": [0, 1, 2, 5, 3, 1, 4, 2, 1, 2, 1, 0], "shard": [1, 2, 4, 5, 4, 4, 3, 3, 2, 2, 1, 0],
          "fluke": [0, 1, 1, 2, 3, 4, 5, 5, 5, 4, 5, 5], "leaf": [0, 2, 4, 5, 5, 5, 4, 4, 3, 2, 1, 0], "bolt": [0, 2, 5, 3, 1, 2, 4, 2, 1, 1, 0, 0],
          "fan": [0, 1, 2, 3, 4, 4, 5, 5, 5, 5, 5, 4], "streamers": [0, 1, 2, 3, 4, 5, 5, 5, 5, 5, 5, 5]}


def faces(u, v, w, h, d):
    return {"top": (u + d, v, w, d), "bottom": (u + d + w, v, w, d), "west": (u, v + d, d, h), "north": (u + d, v + d, w, h),
            "east": (u + d + w, v + d, d, h), "south": (u + 2 * d + w, v + d, w, h)}


def box(put, u, v, w, h, d, paint):
    """paint(face, x, y, width, height) gives the colour of each pixel of a box, or None for a gap."""
    for face, (fx, fy, fw, fh) in faces(u, v, w, h, d).items():
        for y in range(fh):
            for x in range(fw):
                c = paint(face, x, y, fw, fh)
                if c: put(fx + x, fy + y, c)


def block(ramp, top=4, low=1):
    """A plain lump, lit from above and darker at its rims."""
    def paint(face, x, y, w, h):
        if face == "bottom": return tone(ramp, low)
        t = top if face == "top" else top - .8 - (top - low - .8) * y / max(1, h - 1)
        return tone(ramp, t - (.8 if w > 2 and x in (0, w - 1) else 0))
    return paint


def tail(put, s):
    box(put, 0, 20, 7, 6, 2, block(s.plate, 4, 1))                                        # joins it to the wings
    for n, ((w, h, d), (u, v)) in enumerate(zip(SEGMENTS, SEGMENT_UV)):
        def ring(face, x, y, fw, fh):
            if face == "bottom": return tone(s.belly, 3 - y % 2)
            if face in ("north", "south"): return tone(s.hide, 1)
            # Runs from the body toward the tip: a lit rim, plates, then the shadow of the next ring.
            along = {"top": fh - 1 - y, "east": x, "west": fw - 1 - x}[face]
            t = 4.6 if along == 0 else 1 if along == d - 1 else 3.4 - along * .25
            if face != "top": t -= .7 + (y == fh - 1) * .8
            elif x in (0, fw - 1): t -= .6
            if s.mark and face != "top" and along == 2 and y == min(1, fh - 1) and n < 6: return tone(s.glow, 3 if s.mark != "crack" else 2)
            if s.mark == "crack" and face == "top" and along in (2, 3) and x == (along + n) % fw and n < 6: return tone(s.glow, 3)
            return tone(s.plate if along < 2 else s.hide, t - (len(s.plate) == 5 and along < 2) * .6)
        box(put, u, v, w, h, d, ring)
    for i, tall in enumerate(CREST):                                                      # on a thin upright sheet
        for side, ox in (("west", i * 13), ("east", i * 13 + 6)):
            for z in range(6):
                for y in range(tall):
                    height = tall - 1 - y
                    if s.growth in (MOSS, CLOUD):                                         # clumps instead of spikes
                        if not (height == 0 or 1 <= z <= 4 and height == 1): continue
                    elif not height * 2 <= z <= 4 + (height > 0): continue
                    put(ox + (z if side == "east" else 5 - z), 35 + y, tone(s.crest, 4.4 if y == 0 else 1.6 if z == height * 2 else 3))
    rows = BLADES[s.blade]
    ink = s.crest if s.blade in ("bone", "shard", "bolt") else s.wing
    for ox in (12, 23):                                                                   # the same on both sides
        for row, half in enumerate(rows):
            for off in range(-half, half + 1):
                a = abs(off)
                if s.blade == "fluke" and a < (row - 7) * 1.3: continue
                if s.blade == "fan" and row > 7 and (off + 5) % 3 == 2: continue            # separate feathers
                if s.blade == "streamers" and row > 3 and a not in (0, 1, 4, 5): continue
                if s.blade == "streamers" and row == 11 and a in (1, 4): continue
                t = 1.6 + row * .26 + (a == 0) * .8 - (a == half and half > 1) * 1 
                if s.blade in ("fan", "streamers"): t = 2 + row * .28 - (off + 5) % 3 * .7
                c = tone(ink, t)
                if s.blade == "spade" and (row > 8 or a == half and row in (3, 4)): c = tone(s.glow, 3)
                if s.blade == "leaf": c = tone(MOSS, 3.4) if a == half or a == 0 else tone(s.wing, 2.6 + (a + row) % 3 * .6)
                put(ox + 5 + off, 51 - row, c)
    hard, bright = block(s.hide, 5, 1), block(s.glow, 4, 1.6)
    if s.web == "storm":
        box(put, 36, 56, 2, 2, 6, hard)
        for u, w, ramp in ((36, 6, hard), (52, 5, bright), (66, 4, hard)): box(put, u, 40, w, w, 2, ramp)
    elif s.web == "slime":
        box(put, 36, 40, 5, 5, 6, lambda f, x, y, w, h: tone(s.glow, 5) if f != "bottom" and (x, y) in ((1, 1), (3, 2)) else block(s.glow, 3.4, 1)(f, x, y, w, h))
        box(put, 58, 40, 2, 2, 3, block(BONE)); box(put, 68, 40, 1, 3, 1, bright)
    elif s.web == "eye":
        for u, w, d in ((36, 3, 4), (50, 2, 3), (60, 1, 2)): box(put, u, 40, w, w, d, bright)
    elif s.web == "spots":
        box(put, 36, 40, 3, 3, 4, hard); box(put, 50, 40, 4, 4, 4, block(s.wing, 5, 1)); box(put, 66, 40, 1, 1, 5, bright)


# ---- Chest and shoulder plates ----
# Glowing sign across the two breast plates: the outer half on the left, the breastbone on the right.
MARKS = {"crack": "..4. .3.4 ...3 ....", "sun": ".3.3 ..34 .345 ..34", "frost": "..3. .3.4 ..45 .3.4", "swirl": ".344 3... 3.44 ..3.", "bolt": "...4 ..44 ...4 ..4.",
         "spots": "..3. .343 ..3. ....", "rings": ".333 3... 3.44 3.45"}


def plates(put, s):
    five = (len(s.plate) == 5) * .6

    def suit(face, x, y, w, h):
        """What the dragon's own hide looks like: overlapping scales, or rows of feathers, or bark."""
        if face in ("top", "bottom"): return tone(s.hide, 1)
        if s.web == "leaf": return tone(s.hide, 2.4 - (x + y // 4) % 3 * .8 + patch(x, y // 3, 4) * .8)
        if s.web == "feather": return tone(s.hide, (4.6, 4, 3.2)[y % 3] - (x + y // 3 * 2) % 4 // 3 * 1.4)
        at, deep = (x + 2 * (y // 3 % 2) + 2 * (face in ("west", "east"))) % 4, y % 3
        return tone(s.hide, ((1.6, 2.6), (1.4, 2.2), (.4, 1))[deep][at in (1, 2)])

    def slab(ramp, low, high):
        return block(ramp, high, low)

    def breast(face, x, y, w, h):
        if face == "bottom": return None if x == 0 else tone(s.plate, 1)
        if face != "north": return tone(s.plate, 2 if y else 3)
        if (x, y) == (0, 3): return None                                                 # pointed toward the breastbone
        if s.mark and MARKS[s.mark].split()[y][x] != ".": return tone(s.glow, int(MARKS[s.mark].split()[y][x]) - 1)
        return tone(s.plate, 4.4 - y * .8 - (x == 0) * .8 - five)

    def shoulder(low, high, wide):
        """A plate cut into a row of rounded scales along its lower edge."""
        def paint(face, x, y, w, h):
            if face == "bottom": return None
            gap = x % wide == wide - 1 and x < w - 1
            if face == "top":
                mossy = s.web == "leaf" and patch(x, y, 2) > -.35
                return tone(MOSS, 3 + patch(x, y, 7)) if mossy else tone(s.plate, high + .4 - abs(x - (w - 1) / 2) * .5 - five)
            if y == h - 1: return None if gap else tone(s.plate, low)
            if y == h - 2 and gap: return tone(s.plate, low)
            if s.mark and h == 3 and y == 1 and x % wide == 0: return tone(s.glow, 3)
            return tone(s.plate, high - y * 1.1 - (x == w - 1) - five)
        return paint

    def belt(face, x, y, w, h):
        if face == "north" and x in (3, 4): return tone(s.growth, 4 - y)
        return tone(s.hide, 1 if y == 0 else 0)

    box(put, 0, 0, 8, 10, 4, suit)
    box(put, 24, 0, 4, 4, 1, breast)
    box(put, 34, 0, 6, 2, 1, slab(s.belly, 1, 5)); box(put, 34, 3, 4, 2, 1, slab(s.belly, 1, 4))
    box(put, 0, 14, 8, 2, 4, belt)
    box(put, 24, 6, 5, 3, 5, shoulder(1, 5, 3)); box(put, 44, 6, 5, 2, 5, shoulder(1, 3.6, 3)); box(put, 24, 14, 4, 2, 5, shoulder(.6, 3, 2))
    box(put, 48, 0, 2, 3, 2, slab(s.growth, .6, 3)); box(put, 56, 0, 1, 3, 1, slab(s.growth, 2.4, 4.6))


def save(name, part, size, draw):
    s, im = SETS[name], Image.new("RGBA", size)
    draw(lambda x, y, c: im.putpixel((x, y), c), s)
    im.save(GEAR / f"{name}_{part}.png")
    lit = set(s.glow[1:]) - {c for r in (s.hide, s.belly, s.wing) for c in r}
    glow = Image.new("RGBA", size)
    glow.putdata([c if c in lit else (0, 0, 0, 0) for c in im.getdata()])
    glow.save(GEAR / f"{name}_{part}_glow.png")


if __name__ == "__main__":
    for name in sys.argv[1:] or SETS:
        save(name, "rig", (64, 64), rig)
        save(name, "tail", (96, 64), tail)
        save(name, "plates", (64, 32), plates)
