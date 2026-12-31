#!/usr/bin/env python3
"""Instant fun: models, moves, sprites, blocks, loot, recipes and names for eternia.fun.

Draws Goldie the golden pig, the balloon present, the boing shrooms, the Gobbler prize machine, the Lucky Token, the
Party Popper and the twelve Minikins. All art is original. Boxes are painted with the painter of generate_mimics.py.
Edit this script, not its outputs. Run from anywhere: python3 tools/generate_fun.py
"""
import json, math, random
from PIL import Image
import generate_mimics as gm
from generate_mimics import A, D, SKIN, R, Model, clip, keys, layout, pack, paint, ramp, rot, wave, write

R.update({
    "gold": ramp("4a2508", "8a4d0e", "c4811a", "eab332", "ffdd63", "fff7c0"),
    "rose": ramp("5a1f28", "8f3a40", "c4625c", "e58d78", "f7b49a", "ffe0c8"),
    "red": ramp("3d0a18", "6e1322", "a52430", "d2413c", "ec6e57", "ffb08c"),
    "blue": ramp("0f1c44", "1b3672", "2a5aa6", "3f86cc", "6bb4e4", "b8e6f8"),
    "sun": ramp("5a3208", "93590f", "cc8a1c", "efb934", "ffdc6a", "fff4b8"),
    "violet": ramp("231044", "3f1f72", "6536a0", "8f56c4", "b684de", "e4c4f6"),
    "green": ramp("0e2a18", "1a4a26", "2f7434", "539e42", "88c65a", "cdea94"),
    "string": ramp("4a4038", "6e6254", "968872", "b8aa90", "d8ccb0", "f4ecd4"),
    "wood": R["bark"], "dark": ramp("0a060c", "120b14", "1c1220", "281a2c", "38263c", "4c3650"),
    "white": ramp("4a5060", "7c8494", "aab2be", "ccd4dc", "e6ecf0", "ffffff"),
    "black": R["vinyl"],
})

# ---- Goldie: a piggy bank that got up and left ---------------------------------------------------------------------
def goldie():
    m, L = Model(11), 4
    m.bone("root", None, (0, 0, 0))
    m.bone("body", "root", (0, L, 0))
    m.cube("body", (-5, L, -6), (10, 9, 13), "gold")
    m.cube("body", (-4, L + 9, -4), (8, 1, 9), "gold")
    m.cube("body", (-1, L + 9.2, -3), (2, 1, 7), "dark")              # the coin slot
    m.bone("tail", "body", (0, L + 6, 7))
    m.cube("tail", (-1, L + 5, 7), (2, 2, 2), "gold"); m.cube("tail", (0, L + 6, 9), (2, 2, 1), "gold")
    m.bone("head", "body", (0, L + 6, -6))
    m.cube("head", (-4, L + 2, -12), (8, 8, 6), "gold", "pigface")
    m.cube("head", (-2, L + 3, -14), (4, 3, 2), "rose", "snout")
    for n, s in (("ear_l", -1), ("ear_r", 1)):
        m.bone(n, "head", (s * 3, L + 10, -9), (0, 0, -s * 20))
        m.cube(n, (s * 3 - 1.5, L + 9.5, -10), (3, 3, 1), "rose")
    m.bone("hat", "head", (0, L + 10, -9), (0, 0, 8))
    m.cube("hat", (-3, L + 10, -12), (6, 1, 6), "black")
    m.cube("hat", (-2, L + 11, -11), (4, 4, 4), "black", "hatband")
    for n, x, z in (("leg_fl", -3, -4), ("leg_fr", 3, -4), ("leg_bl", -3, 5), ("leg_br", 3, 5)):
        m.bone(n, "body", (x, L, z)); m.cube(n, (x - 1.5, 0, z - 1.5), (3, 4, 3), "gold", "band")
    return m

def goldie_moves():
    legs = lambda n, a: {k: dict(rotation=wave(0, a, n, p)) for k, p in (("leg_fl", 0), ("leg_br", 0), ("leg_fr", .5), ("leg_bl", .5))}
    ears = lambda n, a: {"ear_l": dict(rotation=wave(2, a, n)), "ear_r": dict(rotation=wave(2, -a, n))}
    return {"format_version": "1.8.0", "animations": {
        "idle": clip(1.6, True, body={"position": wave(1, .4, .8)}, head=dict(rotation=wave(2, 7, 1.6)), tail=dict(rotation=wave(2, 40, .4)), **ears(.8, 8)),
        "walk": clip(.4, True, body={"position": wave(1, 1.6, .2), "rotation": wave(2, 7, .4)}, head=dict(rotation=wave(0, 9, .4)), hat=dict(position=wave(1, 1.2, .4, .2, 1.2)), tail=dict(rotation=wave(2, 60, .2)), **legs(.4, 48), **ears(.2, 24)),
        "taunt": clip(1.2, True, body={"rotation": keys((0, (0, 0, 0)), (1.2, (0, 360, 0))), "position": wave(1, 3, .4, 0, 3)}, tail=dict(rotation=wave(2, 60, .2)), **legs(.4, 30), **ears(.4, 24))}}

# ---- the present: a box that came by balloon -----------------------------------------------------------------------
def present():
    m = Model(12)
    m.bone("root", None, (0, 0, 0))
    m.bone("body", "root", (0, 22, 0))
    m.cube("body", (-6, 0, -6), (12, 9, 12), "red", "gift")
    m.bone("lid", "body", (0, 9, 0))
    m.cube("lid", (-7, 9, -7), (14, 3, 14), "red", "gift")
    for n, s in (("bow_l", -1), ("bow_r", 1)):
        m.bone(n, "lid", (0, 12, 0), (0, 0, s * 24))
        m.cube(n, (0 if s > 0 else -5, 12, -1.5), (5, 3, 3), "sun")
    for n, mat, x, z, h, lean in (("balloon_a", "blue", -3, -1, 26, 9), ("balloon_b", "sun", 3, -2, 29, -10), ("balloon_c", "violet", 0, 3, 32, 0)):
        m.bone(n, "body", (0, 12, 0), (0, 0, lean))
        m.cube(n, (x * .5 - .5, 12, z * .5 - .5), (1, h - 12, 1), "string")
        m.cube(n, (x - 4, h, z - 4), (8, 9, 8), mat, "balloon")
        m.cube(n, (x - 3, h + 9, z - 3), (6, 1, 6), mat); m.cube(n, (x - 1, h - 1, z - 1), (2, 1, 2), mat)
    return m

def present_moves():
    sway = {f"balloon_{k}": dict(rotation=wave(2, 5, 2.4, p)) for k, p in (("a", 0), ("b", .33), ("c", .66))}
    return {"format_version": "1.8.0", "animations": {
        "idle": clip(2.4, True, body=dict(rotation=wave(2, 6, 2.4)), **sway),
        "wiggle": clip(.6, True, body=dict(rotation=keys((0, (0, 0, 0)), (.1, (0, 0, 8)), (.2, (0, 0, -8)), (.3, (0, 0, 5)), (.4, (0, 0, 0)), (.6, (0, 0, 0)))), lid=dict(position=keys((0, (0, 0, 0)), (.15, (0, 1.5, 0)), (.3, (0, 0, 0)), (.6, (0, 0, 0)))), **sway)}}

def touch_up(m, skin, glow):
    """The details that are drawings, not materials."""
    s, g = skin.load(), glow.load()
    for c in m.cubes:
        f, d = layout(c), c["detail"]
        if d == "pigface":
            u, v, w, h = f["north"]
            for x in (1, 6):
                s[u + x, v + 2] = g[u + x, v + 2] = (255, 255, 255, 255); s[u + x, v + 3] = (24, 12, 20, 255)
            for x in (0, 7): s[u + x, v + 4] = (*R["rose"][3], 255)
            for x in (2, 3, 4, 5): s[u + x, v + 7] = (*R["gold"][0], 255)
        elif d == "snout":
            u, v, w, h = f["north"]
            for x in (0, 3): s[u + x, v + 1] = (*R["rose"][0], 255)
        elif d == "hatband":
            for k in ("north", "east", "south", "west"):
                u, v, w, h = f[k]
                for x in range(w): s[u + x, v + h - 1] = (*R["red"][3 if x < 2 else 2], 255)
        elif d == "gift":
            for k, (u, v, w, h) in f.items():
                for y in range(h):
                    for x in range(w):
                        cx, cy = abs(x - (w - 1) / 2), abs(y - (h - 1) / 2)
                        if cx < 1.6 or (k in ("up", "down") and cy < 1.6): s[u + x, v + y] = (*R["sun"][4 if cx < .6 else 3], 255)
                        elif (x + y) % 5 == 0 and (x - y) % 5 == 0: s[u + x, v + y] = (*R["sun"][3], 255)
        elif d == "balloon":
            for k in ("north", "east", "south", "west"):
                u, v, w, h = f[k]
                for x, y in ((1, 1), (2, 1), (1, 2)): s[u + x, v + y] = (*R[c["mat"]][5], 255)
        if c["mat"] == "gold":
            u, v, w, h = f["north"]
            if w > 3: g[u + 1, v] = s[u + 1, v] = (*R["gold"][5], 255)

def entity(name, m, anims, folder="fun"):
    pack(m.cubes)
    for b in m.bones:
        mine = [{"origin": [round(v, 2) for v in c["origin"]], "size": list(c["size"]), "uv": {f: {"uv": [r[0], r[1]], "uv_size": [r[2], r[3]]} for f, r in layout(c).items()}} for c in m.cubes if c["bone"] == b["name"]]
        if mine: b["cubes"] = mine
    write(A / f"geo/{name}.geo.json", {"format_version": "1.12.0", "minecraft:geometry": [{"description": {"identifier": f"geometry.eternia.{name}", "texture_width": SKIN, "texture_height": SKIN}, "bones": m.bones}]})
    write(A / f"animations/{name}.animation.json", anims)
    skin, glow = paint(m); touch_up(m, skin, glow)
    folder = A / f"textures/entity/{folder}"; folder.mkdir(parents=True, exist_ok=True)
    skin.save(folder / f"{name}.png"); glow.save(folder / f"{name}_glow.png")

# ---- blocks --------------------------------------------------------------------------------------------------------
def px(im, x, y, mat, t): im.putpixel((x, y), (*R[mat][max(0, min(5, round(t)))], 255))
def save(im, path):
    p = A / "textures" / (path + ".png"); p.parent.mkdir(parents=True, exist_ok=True); im.save(p)

SPOTS = ((3, 3, 2.3), (11, 2, 1.6), (13, 9, 2.2), (6, 10, 2.8), (1, 13, 1.5), (11, 14, 1.7))
def cap(mat, top):
    im, rng = Image.new("RGBA", (16, 16)), random.Random(mat)
    for y in range(16):
        for x in range(16):
            t = 2.9 - (0 if top else (y - 5) / 7) + rng.choice((0, 0, 0, -.6, .5))
            if not top and y > 13: t -= 1.2
            px(im, x, y, mat, t)
            for sx, sy, r in SPOTS:
                d = math.hypot(x - sx, y - sy)
                if d < r and (top or y < 13): px(im, x, y, "string", 4.7 if (x - sx) + (y - sy) < 1 else 3.6)
                elif d < r + .7 and (top or y < 13): px(im, x, y, mat, 1.4)
    return im
def gills():
    im = Image.new("RGBA", (16, 16))
    for y in range(16):
        for x in range(16):
            a = math.atan2(y - 7.5, x - 7.5); px(im, x, y, "string", (4 if int((a + 4) * 4) % 2 else 2.6) - (math.hypot(x - 7.5, y - 7.5) < 3))
    return im
def stem():
    im, rng = Image.new("RGBA", (16, 16)), random.Random(5)
    for x in range(16):
        base = 3.6 - abs(x - 6) / 6 + rng.choice((0, -.8, .4))
        for y in range(16): px(im, x, y, "string", base + rng.choice((0, 0, 0, -.7)))
    return im

def gobbler():
    """A goblin's head with a glass dome full of capsules for a brain."""
    face, side, dome, brass = (Image.new("RGBA", (16, 16)) for _ in range(4))
    rng = random.Random(9)
    for y in range(16):
        for x in range(16):
            for im in (face, side): px(im, x, y, "green", 3.6 - y / 7 - (x > 12) + rng.choice((0, 0, 0, -.6)))
            px(brass, x, y, "gold", (4 if (x + y) % 8 < 2 else 3) - y / 8)
            px(dome, x, y, "dark", 1 + (y > 10))
    for y in range(2, 6):                                   # eyes, too big and very interested
        for x0 in (2, 10):
            for x in range(x0, x0 + 4):
                if (x in (x0, x0 + 3)) and y in (2, 5): continue
                face.putpixel((x, y), (255, 236, 130, 255))
        for x in (4, 5, 10, 11):
            if y in (3, 4): face.putpixel((x, y), (30, 12, 20, 255))
    for x, y in ((7, 5), (8, 5), (6, 6), (7, 6), (8, 6), (9, 6)): px(face, x, y, "green", 4.4 if y == 5 else 1.6)
    for y in range(8, 15):                                  # the mouth the prizes come out of
        for x in range(2, 14):
            if (x in (2, 13)) and y in (8, 14): continue
            px(face, x, y, "red", 1 if y in (8, 14) or x in (2, 13) else -1)
            if 9 <= y <= 13 and 3 <= x <= 12: px(face, x, y, "dark", 0)
    for x in (3, 5, 8, 10, 12): px(face, x, 9, "string", 5); px(face, x, 10, "string", 3.4)
    for x in (4, 7, 11): px(face, x, 13, "string", 4.6)
    for i, (cx, cy) in enumerate(((3, 4), (8, 3), (13, 5), (5, 9), (10, 8), (14, 11), (2, 13), (8, 13), (12, 14), (0, 8))):
        a, b = (("red", "white"), ("blue", "white"), ("sun", "white"), ("violet", "white"), ("green", "white"))[i % 5]
        for y in range(16):
            for x in range(16):
                d = math.hypot(x - cx, y - cy)
                if d < 2.5: px(dome, x, y, a if y <= cy else b, 4.6 - d * .7 - (x > cx) * .6)
    for i in range(3, 8): dome.putpixel((10 - i, i - 2), (230, 246, 250, 255))
    for n, im in (("face", face), ("side", side), ("dome", dome), ("brass", brass)): save(im, f"block/gobbler_{n}")
    t = lambda k: {"texture": k}
    def box(a, b, tex, north=None):
        return {"from": a, "to": b, "faces": {f: t(north if north and f == "north" else tex) for f in gm.FACES}}
    ear = lambda x0, x1: box([x0, 5, 6], [x1, 9, 8], "#side")
    write(A / "models/block/gobbler.json", {"parent": "minecraft:block/block", "textures": {"particle": "eternia:block/gobbler_side", **{k: f"eternia:block/gobbler_{k}" for k in ("face", "side", "dome", "brass")}},
        "elements": [box([1, 0, 1], [15, 1, 15], "#brass"), box([2, 1, 2], [14, 9, 14], "#side", "#face") | {"faces": {f: ({"texture": "#face", "uv": [0, 0, 16, 16]} if f == "north" else t("#side")) for f in gm.FACES}},
            ear(-1, 2), ear(14, 17), box([1.5, 9, 1.5], [14.5, 10, 14.5], "#brass"), box([3, 10, 3], [13, 15, 13], "#dome"), box([5, 15, 5], [11, 16, 11], "#brass")]})
    write(A / "blockstates/gobbler.json", {"variants": {f"facing={f}": {"model": "eternia:block/gobbler", **({"y": r} if r else {})} for f, r in (("north", 0), ("east", 90), ("south", 180), ("west", 270))}})

# ---- sprites -------------------------------------------------------------------------------------------------------
def sprite(rows, colours, mirror=True, size=16):
    """Letters are materials; '.' is empty; a capital letter one step lighter. Shaded from the top left, then outlined."""
    im = Image.new("RGBA", (size, size)); H = len(rows); top = size - 1 - H if H < size else 0
    for y, r in enumerate(rows):
        r = r + r[::-1] if mirror else r
        for x, ch in enumerate(r):
            if ch == ".": continue
            mat = colours[ch.lower()]
            if isinstance(mat, tuple): im.putpixel((x, y + top), (*mat, 255)); continue
            px(im, x, y + top, mat, 3.9 - x / 9 - y / 16 + (1.3 if ch.isupper() else 0))
    out = im.copy()
    for y in range(size):
        for x in range(size):
            if im.getpixel((x, y))[3]: continue
            near = [im.getpixel((a, b)) for a, b in ((x + 1, y), (x - 1, y), (x, y + 1), (x, y - 1)) if 0 <= a < size and 0 <= b < size and im.getpixel((a, b))[3]]
            if near: c = near[0]; out.putpixel((x, y), (c[0] // 5 + 8, c[1] // 5 + 4, c[2] // 5 + 8, 255))
    return out

E, P = (24, 12, 20), (250, 246, 230)                        # eyes, teeth
BASE = [".ooooooo", "ooooooOO"]                             # every Minikin stands on a painted base
MINIKINS = {
    # id: (name, tier, base colour, colours, half picture)
    "goldie": ("Tiny Goldie", 0, "gold", dict(g="gold", r="rose", b="black", e=E), ["......bb", "......bb", ".....bbb", "..rr.ggG", "..rgggGG", "..gggggg", "..ggeggg", "..gggrRR", "...ggrer", "..gggggg", "..gg..gg"]),
    "bitey": ("Bitey Box", 0, "bark", dict(w="bark", i="brass", t=P, d="dark", r="flesh"), ["..wwwwww", ".wwWWwww", ".wwwwwwi", ".iiiiiii", ".dtdtdtd", ".ddddrrr", ".tdtdrrr", ".iiiiirr", ".wwwwwir", ".wwwwwww", ".wwwwwww"]),
    "bones": ("Sir Bones", 0, "iron", dict(b="bone", e=E, i="iron"), ["...iiiii", "..iiiIii", "..bbbbbb", "..beebbb", "..beebbe", "..bbbbbb", "...bebeb", "....bbbb", "..b.bebb", "..b.bbbb", "....bb.."]),
    "shroom": ("Lil' Boing", 0, "green", dict(r="red", w="white", s="string", e=E), ["....rrrr", "..rrwwrr", ".rrrwwrr", ".wrrrrrr", ".wrrrrww", "..rrrrww", "...sssss", "...sesss", "...sesss", "...sssse", "...sssss"]),
    "barkmaul": ("Mini Barkmaul", 1, "bark", dict(f="bark", c="string", e=E, y="sun", b="sun"), ["...f....", "..ffff..", ".fffffff", ".fccccff", ".fcyecff", "..fcccbf", ".ffccbbf", "ffffcccf", "fffcffff", "fff..fff", ".ff..fff"]),
    "slime": ("Slimothy", 1, "blue", dict(g="green", e=E, w=P), ["........", "........", "....gggg", "...gGGgg", "..gGGggg", "..gggggg", "..ggeggg", "..ggeggg", "..gggggg", "..gggeww", "..gggggg"]),
    "bee": ("Buzz Lady", 1, "sun", dict(y="sun", b="black", w="white", e=E, r="rose"), ["....b...", ".....b..", "...yyyyy", "..yyyyyy", "w.yyeyyy", "wwyyeyyy", "wwryyyye", ".wbbbbbb", "..yyyyyy", "..bbbbbb", "...yyyyy"]),
    "vampire": ("Count Nibbles", 2, "wine", dict(k="black", s="white", r="red", e=(200, 30, 50), t=P, w="wine"), ["...kkkkk", "..kkkkkk", "..kksskk", "..kssssk", "..sseess", "..ssssss", ".r.sstse", ".rrssssr", ".rkkkwrw", ".rkkkkww", ".rrkkkkk"]),
    "dragon": ("Pocket Dragon", 2, "red", dict(r="red", y="sun", e=E, h="ivory"), ["...h....", "...hh.rr", "...rrrrr", "..rrrrrr", "r.rreerr", "rrrrerrr", "rrrrryyy", ".rrrryey", "..rrryyy", "..rrryyy", "...rr.yy"]),
    "baron": ("Lil' Baron", 3, "wine", dict(v="violet", h="dark", e=(255, 210, 70), t=P, k="black", g="gold"), ["..h.....", "..hh....", "..hhvvvv", "...vvvvv", "..vveevv", "..vvvevv", "..vvvvvv", "...vtvvv", ".kkkkkgg", ".vkkkkkg", "...kk.kk"]),
    "halo": ("Halo", 3, "gold", dict(y="sun", s="rose", w="white", e=E, h="gold"), ["...yyyyy", "...y....", "...hhhhh", "..hhhhhh", "..hssshs", "w.hsesss", "wwhsesss", "wwwsssss", ".wwwwwww", "..wwwwwy", "...wwwww"]),
    "one": ("The Tiny One", 4, "violet", dict(n="dark", s=(255, 255, 255), v="violet", b="blue", e=(255, 244, 190)), ["......vv", "....vvnn", "...vnnsn", "...vnnnn", "..vneenn", "..vnnnnn", "...vnnnn", "..vvnsnn", ".vsnnnnb", ".vvnnbbs", "..vvnnnn"]),
}
MINIKINS.update({
    "sprout": ("Wishing Sprout", 0, "green", dict(g="green", b="bark", y="sun", r="rose", e=E), ["....g...", "...gg...", "...ggg..", ".ggggggg", "..ggyg..", "...ggg..", "....b...", "...bebb.", "...bbbb.", "..bbbbbb", "..bbbbbb"]),
    "raven": ("Postmaster Raven", 1, "iron", dict(k="black", b="blue", y="sun", e=E, w="ivory"), ["....kk..", "...kkkkk", "...kebkk", "...kkkkk", ".kkkkkyy", ".kkkbkkk", "..kkkwww", "..kkkwww", "...kkkww", "...kkkkk", "....y..y"]),
    "stag": ("Little Ember Stag", 2, "green", dict(k="black", y="sun", b="bark", g="green", e=E, r="red"), ["..y..b..", "..yb.b..", "...byb..", "....bk..", "..kkkkyk", "..kekkkk", "..kykkkk", "...kkgkk", "..kkkkkk", "..kgk.kk", "..kk..kk"]),
    "ohmen": ("Pocket Ohmen", 3, "blue", dict(k="black", i="iron", b="blue", e=E, y="sun"), ["..b..b..", "..bb.b..", "...bib..", "...iiikk", "..kkkkkk", "..kebkkk", ".bkkkbbb", "..kkbbkk", "..kkkkkk", "..kk..kk", "..kk..kk"]),
    "aurelith": ("Pocket Hoard", 4, "gold", dict(k="black", g="gold", v="violet", e=E, y="sun"), ["....g...", "..g.gg..", "..ggvg..", "g.kgvggk", "ggkkkkkk", ".gkekkkk", "..gkkgvk", "..kggvgg", ".kkgkkgg", "..kkk.kk", "..gg..gg"]),
})
TIER = ["COMMON", "UNCOMMON", "RARE", "EPIC", "LEGENDARY"]

def token():
    im = Image.new("RGBA", (16, 16))
    for y in range(16):
        for x in range(16):
            d = math.hypot(x - 7.5, y - 7.5)
            if d < 6.9: px(im, x, y, "gold", 0 if d > 6.1 else 4.6 - (x + y) / 9 if d > 4.7 else 1.8 if d > 4 else 3.6 - (x + y) / 18)
    for i, r in enumerate((".g.g.", "ggggg", "gegeg", "ggggg", ".ttt.")):         # the Gobbler's grin
        for j, ch in enumerate(r):
            if ch != ".": im.putpixel((5 + j + (j > 2), 5 + i), (*{"g": R["green"][3], "e": E, "t": P}[ch], 255))
            if j == 2 and ch != ".": im.putpixel((8, 5 + i), (*{"g": R["green"][3], "e": E, "t": P}[ch], 255))
    return im
POPPER = ["..........r.....", "....b.......y...", ".......y..b.....", "..y..r......r...", "........yy......", "..b...yyyyy..b..", ".....yryyrry....", "....rryyrryy....", "....ryyrryy.....",
          "...yyrryyr......", "...yrryyy.......", "..rryyrr........", "..ryyr..........", ".yyr............", ".y.............."]

def item_files(name, model=None):
    write(A / f"items/{name}.json", {"model": {"type": "minecraft:model", "model": model or f"eternia:item/{name}"}})
    if not model: write(A / f"models/item/{name}.json", {"parent": "minecraft:item/generated", "textures": {"layer0": f"eternia:item/fun/{name}"}})

# ---- loot ----------------------------------------------------------------------------------------------------------
def entry(name, weight=1, lo=1, hi=1):
    e = {"type": "minecraft:item", "name": name if ":" in name else "minecraft:" + name}
    if weight != 1: e["weight"] = weight
    if hi > 1: e["modifier"] = [{"type": "minecraft:set_count", "count": {"type": "minecraft:uniform", "min": lo, "max": hi}}]
    return e
def pool(*entries, rolls=1, chance=None):
    p = {"rolls": rolls if isinstance(rolls, int) else {"type": "minecraft:uniform", "min": rolls[0], "max": rolls[1]}, "entries": list(entries)}
    if chance: p["condition"] = {"type": "minecraft:random_chance", "chance": chance}
    return p
def table(path, *pools): write(D / f"loot_table/{path}.json", {"type": "minecraft:chest", "pools": list(pools)})

def loot():
    treats = [entry("cookie", 4, 3, 8), entry("golden_carrot", 3, 2, 5), entry("golden_apple", 2), entry("cooked_beef", 3, 3, 6), entry("pumpkin_pie", 3, 1, 3)]
    toys = [entry("eternia:party_popper", 5, 2, 4), entry("firework_rocket", 4, 3, 6), entry("ender_pearl", 2, 1, 3), entry("wind_charge", 3, 3, 8), entry("name_tag", 1), entry("saddle", 1), entry("spyglass", 1), entry("goat_horn", 1)]
    riches = [entry("iron_ingot", 5, 3, 8), entry("gold_ingot", 4, 2, 5), entry("emerald", 4, 2, 5), entry("diamond", 1), entry("arrow", 3, 8, 24)]
    table("fun/goldie_hit", pool(entry("gold_nugget", 6, 2, 6), entry("emerald", 3, 1, 2), entry("cookie", 2, 1, 3), entry("gold_ingot", 2), entry("eternia:party_popper", 1)))
    table("fun/goldie_jackpot", pool(entry("eternia:lucky_token", 1, 2, 3)), pool(*riches, rolls=2), pool(entry("eternia:common_satchel", 3), entry("eternia:uncommon_satchel", 1)))
    table("fun/present", pool(entry("eternia:lucky_token", 1, 1, 2)), pool(*treats), pool(*toys, rolls=(1, 2)), pool(*riches), pool(entry("eternia:common_satchel"), chance=.5))
    table("fun/first_present", pool(entry("eternia:gobbler")), pool(entry("eternia:lucky_token", 1, 3, 4)), pool(entry("eternia:party_popper", 1, 4, 5)), pool(entry("cookie", 1, 8, 12)), pool(entry("golden_apple")))
    table("fun/boing", pool(entry("eternia:lucky_token", 1, 2, 3)), pool(*treats), pool(*toys), pool(*riches, rolls=2))
    table("fun/petals", pool(entry("eternia:lucky_token",1,2,3)), pool(entry("eternia:common_satchel",3),entry("eternia:uncommon_satchel",1)), pool(*treats), pool(*toys))
    table("fun/cairn", pool(entry("eternia:lucky_token",1,2,4)), pool(entry("eternia:uncommon_satchel",2),entry("eternia:common_satchel",4)), pool(*riches, rolls=2), pool(*toys))
    kins = lambda t: [entry(f"eternia:minikin_{k}", 3) for k, v in MINIKINS.items() if v[1] == t]
    table("fun/gobbler/common", pool(*kins(0), entry("cookie", 3, 6, 12), entry("eternia:party_popper", 4, 3, 5), entry("iron_ingot", 4, 4, 8), entry("arrow", 3, 16, 32), entry("cooked_beef", 3, 4, 8), entry("wind_charge", 3, 4, 8), entry("firework_rocket", 3, 6, 12), entry("glow_ink_sac", 2, 2, 4)))
    table("fun/gobbler/uncommon", pool(*kins(1), entry("eternia:common_satchel", 5), entry("gold_ingot", 4, 4, 8), entry("golden_carrot", 3, 6, 12), entry("ender_pearl", 3, 2, 5), entry("eternia:lucky_token", 4, 2, 2), entry("name_tag", 2), entry("lead", 3, 2, 4)))
    table("fun/gobbler/rare", pool(*kins(2), entry("eternia:uncommon_satchel", 6), entry("diamond", 4, 1, 3), entry("golden_apple", 3, 2, 3), entry("eternia:lucky_token", 3, 4, 4), entry("experience_bottle", 3, 8, 16)))
    table("fun/gobbler/epic", pool(*kins(3), entry("eternia:rare_satchel", 6), entry("diamond", 4, 4, 7), entry("totem_of_undying", 2), entry("shulker_shell", 2, 2, 2)))
    table("fun/gobbler/legendary", pool(*kins(4), entry("eternia:epic_satchel", 6), entry("enchanted_golden_apple", 2, 2, 2), entry("netherite_ingot", 2), entry("nether_star", 1)))
    for b in BLOCKS: write(D / f"loot_table/blocks/{b}.json", {"type": "minecraft:block", "pools": [{"rolls": 1, "condition": {"type": "minecraft:survives_explosion"}, "entries": [{"type": "minecraft:item", "name": f"eternia:{b}"}]}]})

CAPS = {"red": "Red", "blue": "Blue", "sun": "Golden", "violet": "Violet"}
BLOCKS = [f"boing_{c}" for c in CAPS] + ["boing_stem", "gobbler"]

def recipe(name, category, body, unlock):
    write(D / f"recipe/fun/{name}.json", body)

def main():
    lang = {"entity.eternia.goldie": "Goldie", "entity.eternia.present": "Balloon Present", "item.eternia.lucky_token": "Lucky Token", "item.eternia.party_popper": "Party Popper",
        "block.eternia.gobbler": "The Gobbler", "block.eternia.boing_stem": "Boing Shroom Stem"}
    entity("goldie", goldie(), goldie_moves()); entity("present", present(), present_moves())
    save(gills(), "block/boing_gills"); save(stem(), "block/boing_stem")
    for c, n in CAPS.items():
        b = f"boing_{c}"; lang[f"block.eternia.{b}"] = f"{n} Boing Shroom"
        save(cap(c, True), f"block/{b}_top"); save(cap(c, False), f"block/{b}_side")
        write(A / f"models/block/{b}.json", {"parent": "minecraft:block/cube_bottom_top", "textures": {"top": f"eternia:block/{b}_top", "side": f"eternia:block/{b}_side", "bottom": "eternia:block/boing_gills"}})
        write(A / f"blockstates/{b}.json", {"variants": {"": {"model": f"eternia:block/{b}"}}}); item_files(b, f"eternia:block/{b}")
    write(A / "models/block/boing_stem.json", {"parent": "minecraft:block/cube_all", "textures": {"all": "eternia:block/boing_stem"}})
    write(A / "blockstates/boing_stem.json", {"variants": {"": {"model": "eternia:block/boing_stem"}}}); item_files("boing_stem", "eternia:block/boing_stem")
    gobbler(); item_files("gobbler", "eternia:block/gobbler")
    save(token(), "item/fun/lucky_token"); item_files("lucky_token")
    save(sprite(POPPER, dict(r="red", y="sun", b="blue"), mirror=False), "item/fun/party_popper"); item_files("party_popper")
    for k, (n, tier, base, col, rows) in MINIKINS.items():
        save(sprite(rows + BASE, col | {"o": base}), f"item/fun/minikin_{k}"); item_files(f"minikin_{k}"); lang[f"item.eternia.minikin_{k}"] = n
    write(D / "tags/item/minikins.json", {"replace": False, "values": [f"eternia:minikin_{k}" for k in MINIKINS]})
    loot()
    write(D / "recipe/fun/gobbler.json", {"type": "minecraft:crafting_shaped", "pattern": ["GLG", "LSL", "III"], "key": {"G": "minecraft:gold_ingot", "L": "minecraft:glass", "S": "minecraft:slime_ball", "I": "minecraft:iron_ingot"}, "result": {"id": "eternia:gobbler", "count": 1}})
    write(D / "recipe/fun/party_popper.json", {"type": "minecraft:crafting_shapeless", "ingredients": ["minecraft:paper", "minecraft:gunpowder", "#minecraft:dyes"], "result": {"id": "eternia:party_popper", "count": 4}})
    write(D / "recipe/fun/token_from_minikins.json", {"type": "minecraft:crafting_shapeless", "ingredients": ["#eternia:minikins"] * 3, "result": {"id": "eternia:lucky_token", "count": 2}})
    axe = ROOT_AXE; j = json.loads(axe.read_text()); j["values"] = sorted(set(j["values"]) | {f"eternia:{b}" for b in BLOCKS}); write(axe, j)
    # The game's height maps go by tag: without this, rain falls through a cap and spawns land inside it.
    tag = D.parent / "minecraft/tags/block/blocks_motion_no_leaves.json"
    j = json.loads(tag.read_text()) if tag.exists() else {"replace": False, "values": []}
    j["values"] = sorted(set(j["values"]) | {f"eternia:{b}" for b in BLOCKS}); write(tag, j)
    p = A / "lang/en_us.json"; j = json.loads(p.read_text()); j.update(lang); p.write_text(json.dumps(j, indent=2, ensure_ascii=False) + "\n")
    print(f"{len(MINIKINS)} Minikins, {len(BLOCKS)} blocks written")

ROOT_AXE = D.parent / "minecraft/tags/block/mineable/axe.json"
if __name__ == "__main__": main()
