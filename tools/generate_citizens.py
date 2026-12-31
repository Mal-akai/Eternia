#!/usr/bin/env python3
"""The people of Veyr: skin, eyes, hair, beards and clothes, each as a layer of one 128x64 texture.

The game lays them over each other and colours them (eternia.folk.client.Wardrobe), so a few files make thousands of people.
Left half: an ordinary player skin. Right half: hat brim, hat, skirt, cloak, ponytail and ears.
Layers named dye_*, hair_*, beard_*, skin and iris are grey and get their colour in the game; the others keep their own.
The layout matches src/main/java/eternia/folk/client/CitizenModel.java: change both together.
Original art. Edit this script, not its outputs. Run from anywhere: python3 tools/generate_citizens.py [sheet.png]
"""
import sys
from pathlib import Path
from PIL import Image

OUT = Path(__file__).resolve().parents[1] / "src/main/resources/assets/eternia/textures/entity/citizen"
PARTS = {  # name: (u, v, x, y, z)
    "head": (0, 0, 8, 8, 8), "hat": (32, 0, 8, 8, 8), "body": (16, 16, 8, 12, 4), "jacket": (16, 32, 8, 12, 4),
    "rarm": (40, 16, 4, 12, 4), "rsleeve": (40, 32, 4, 12, 4), "larm": (32, 48, 4, 12, 4), "lsleeve": (48, 48, 4, 12, 4),
    "rleg": (0, 16, 4, 12, 4), "rpants": (0, 32, 4, 12, 4), "lleg": (16, 48, 4, 12, 4), "lpants": (0, 48, 4, 12, 4),
    "brim": (64, 0, 14, 1, 14), "top": (64, 15, 9, 5, 9), "skirt": (64, 43, 9, 11, 6),
    "tail": (104, 15, 3, 8, 2), "ear": (104, 32, 1, 2, 5), "cloak": (96, 43, 10, 16, 1)}
LIGHT = {"up": .8, "north": .2, "east": -.1, "west": -.3, "south": -.3, "down": -1.2}
GREY = [(86, 84, 92), (118, 116, 122), (150, 148, 152), (184, 182, 184), (214, 212, 212), (238, 237, 235)]
SKIN = [(150, 128, 126), (182, 160, 156), (208, 188, 182), (230, 214, 208), (246, 234, 228), (255, 247, 242)]
def ramp(*hexes): return [tuple(int(h[i:i + 2], 16) for i in (0, 2, 4)) for h in hexes]
LEATHER = ramp("2e1e14", "45301f", "5d422b", "77583a", "916f4b", "ab8860")
DARK = ramp("1a1614", "28221e", "38302a", "4a4038", "5e5247", "746657")
LINEN = ramp("6e6454", "8e836f", "aca18a", "c8bea6", "ded6c1", "efe9d8")
GOLD = ramp("4e3410", "7a5418", "a87a24", "cfa036", "e8c45c", "f8e6a0")
STEEL = ramp("2c3036", "434a52", "5f6871", "808a93", "a6b0b7", "d2dade")
WHITE = ramp("76787e", "9a9ca2", "bcbec2", "d8d9da", "ebebe9", "faf9f5")
BROWN = ramp("2a2018", "3c2e22", "50402f", "66523d", "7c664d", "93795d")
FUR = ramp("33261c", "4c3a2a", "69523b", "876c4e", "a58a67", "c2a986")
STRAW = ramp("5e4718", "806526", "a58637", "c4a64e", "dcc26c", "eddb97")
GREEN = ramp("1e3a28", "2b5238", "3a6b48", "4d875c", "68a475", "8cc096")
NAVY = ramp("151d30", "1f2b45", "2b3c5d", "3a4f76", "4e6690", "6c84ab")

def faces(u, v, x, y, z):
    return {"up": (u + z, v, x, z), "down": (u + z + x, v, x, z), "west": (u, v + z, z, y), "north": (u + z, v + z, x, y),
            "east": (u + z + x, v + z, z, y), "south": (u + 2 * z + x, v + z, x, y)}

def noise(*n):
    h = 2166136261
    for k in n: h = (h ^ (k & 0xffff)) * 16777619 & 0xffffffff
    return ((h >> 13) % 100) / 100

class Layer:
    def __init__(self): self.img = Image.new("RGBA", (128, 64)); self.p = self.img.load()
    def paint(self, names, fn):
        """fn(face, x, y, w, h) gives (ramp, tone offset), an RGB colour, or None. x runs left to right on that face."""
        for name in names.split():
            for f, (u, v, w, h) in faces(*PARTS[name]).items():
                for y in range(h):
                    for x in range(w):
                        c = fn(f, x, y, w, h)
                        if c is None: continue
                        if len(c) == 2:
                            r, t = c
                            side = f not in ("up", "down")
                            t += 3 + LIGHT[f] + (.35 - 1.0 * y / max(1, h - 1) if side else 0) + (.3 if x == 0 and side else -.45 if x == w - 1 and side else 0)
                            t += {0: -.5, 1: .45}.get(int(noise(x, y, u, v) * 9), 0)
                            c = r[max(0, min(5, round(t)))]
                        self.p[u + x, v + y] = (*c, 255)
        return self
    def save(self, name): LAYERS[name] = self.img; self.img.save(OUT / (name + ".png"))

LAYERS = {}
side = lambda f: f not in ("up", "down")
def rows(r, a, b, t=0, caps=False): return lambda f, x, y, w, h: (r, t) if side(f) and a <= y < b or caps and (f == "up" and a <= 0 or f == "down" and b >= h) else None
def every(r, t=0): return lambda f, x, y, w, h: (r, t)

# ---- bodies ----

def people():
    s = Layer().paint("body rarm larm rleg lleg ear", every(SKIN, .8))
    def head(f, x, y, w, h):
        t = 1.2
        if f == "north":
            if y == 5 and x in (3, 4): t = .4 if x == 4 else 1.6      # nose
            if y == 6 and 3 <= x <= 4: return (196, 150, 146)           # mouth
            if y == 5 and x in (1, 6): return (250, 214, 206)           # cheeks
            if y == 7: t = .7
        return (SKIN, t)
    s.paint("head", head).save("skin")
    e = Layer().paint("head", lambda f, x, y, w, h: (245, 244, 240) if f == "north" and y == 4 and x in (1, 6) else None)
    e.save("eyes")
    Layer().paint("head", lambda f, x, y, w, h: (235, 235, 235) if f == "north" and y == 4 and x in (2, 5) else None).save("iris")
    # A pointed face for elves would hide in the pixels; their ears do the work.

def hair():
    def cap(fringe, back, sides, over=None):
        """fringe: how far down each of the 8 front columns goes; back and sides: rows covered there."""
        def fn(f, x, y, w, h):
            if f == "up": return (GREY, .2 - (.8 if (x + y // 3) % 3 == 0 else 0))
            if f == "down": return None
            if f == "north": n = fringe[x]
            elif f == "south": n = back - (x % 3 == 1)
            else:
                rear = x if f == "west" else 7 - x                      # 0 at the back of the head
                n = sides[rear]
            return (GREY, .1 - (.7 if (x * 2 + y) % 5 == 0 else 0)) if y < n else None
        return fn
    styles = {
        "short": ([2, 2, 1, 1, 1, 1, 2, 2], 5, [5, 5, 5, 4, 4, 4, 3, 3]),
        "parted": ([3, 2, 2, 1, 1, 1, 2, 3], 6, [6, 6, 5, 5, 5, 5, 4, 4]),
        "long": ([8, 3, 1, 1, 1, 1, 3, 8], 8, [8, 8, 8, 8, 8, 8, 8, 8]),
        "tied": ([2, 1, 1, 1, 1, 1, 1, 2], 6, [6, 6, 5, 4, 3, 3, 2, 2]),
        "shaggy": ([4, 3, 3, 2, 3, 2, 3, 4], 7, [7, 7, 6, 7, 5, 6, 5, 5]),
        "bob": ([5, 3, 2, 2, 2, 2, 3, 5], 7, [7, 7, 7, 7, 7, 7, 7, 7]),
        "balding": ([0, 0, 0, 0, 0, 0, 0, 0], 5, [5, 5, 5, 4, 3, 0, 0, 0])}
    for name, (a, b, c) in styles.items():
        l = Layer()
        fn = cap(a, b, c)
        if name == "balding":
            l.paint("head", lambda f, x, y, w, h: None if f == "up" or y < 2 else fn(f, x, y, w, h))
        else:
            l.paint("head", fn)
            # The outer layer is a little shorter, so the hair has two depths.
            l.paint("hat", lambda f, x, y, w, h: (fn(f, x, y, w, h) and (GREY, .7) if f == "up" else fn(f, x, y + (name not in ("long", "bob")), w, h)) if noise(x, y, 7, len(name)) > .12 else None)
        if name == "long":   # down over the shoulders
            l.paint("jacket", lambda f, x, y, w, h: (GREY, -.2 - (x % 3 == 0) * .6) if f == "south" and 0 < x < 7 and y < 5 - (x % 2) else (GREY, .2) if f == "up" and y > 1 else None)
        l.paint("tail", lambda f, x, y, w, h: (GREY, .1 - (x % 2) * .6))
        l.save("hair_" + name)
    brow = lambda f, x, y, w, h: (GREY, -.6) if f == "north" and y == 3 and x in (1, 2, 5, 6) else None
    Layer().paint("head", brow).save("brows")
    full = lambda f, x, y, w, h: (GREY, -.1 - (x + y) % 2 * .5) if f == "north" and (y == 7 or y == 6 and x not in (3, 4) or y == 5 and x in (0, 7)) or f in ("east", "west") and y >= 5 and (x if f == "west" else 7 - x) > 4 else (GREY, -.5) if f == "down" and y < 4 else None
    Layer().paint("head", full).save("beard_full")
    Layer().paint("head", full).paint("hat", lambda f, x, y, w, h: (GREY, .3 - x % 2 * .5) if f == "north" and y == 7 and x < 8 else None)\
        .paint("jacket", lambda f, x, y, w, h: (GREY, .3 - x % 2 * .6) if f == "north" and (y < 3 and 2 <= x <= 5 or y == 3 and 3 <= x <= 4) else None).save("beard_long")
    Layer().paint("head", lambda f, x, y, w, h: (GREY, -.3) if f == "north" and (y == 6 and x in (2, 5) or y == 5 and x in (2, 3, 4, 5)) else None).save("beard_whiskers")

# ---- clothes ----

class Suit:
    """What keeps its colour, and what is dyed."""
    def __init__(self, name): self.name, self.own, self.dye = name, Layer(), Layer()
    def d(self, parts, fn): self.dye.paint(parts, fn); return self
    def o(self, parts, fn): self.own.paint(parts, fn); return self
    def boots(self, r=LEATHER, top=9): return self.o("rleg lleg", rows(r, top, 12, 0, True)).o("rpants lpants", rows(r, top, top + 1, .6))
    def trousers(self, r=BROWN): return self.o("rleg lleg", rows(r, 0, 12, 0, True))
    def belt(self, r=LEATHER, y=9):
        self.o("body", rows(r, y, y + 1, -.2))
        return self.o("body", lambda f, x, yy, w, h: GOLD[4] if f == "north" and yy == y and x in (3, 4) else None)
    def done(self): self.own.save("cloth_" + self.name); self.dye.save("dye_" + self.name)

def neck(r, t=0): return lambda f, x, y, w, h: (r, t) if f == "north" and (y == 0 and 2 <= x <= 5 or y == 1 and 3 <= x <= 4) else None
def middle(r, a, b, t=0, top=0, end=12): return lambda f, x, y, w, h: (r, t) if f in ("north", "south") and a <= x < b and top <= y < end else None

def clothes():
    sleeves, arms, legs, over = "rsleeve lsleeve", "rarm larm", "rleg lleg", "rpants lpants"
    hands = lambda n: rows(GREY, 0, n, .5, False)
    def shoulders(r, t=.5): return lambda f, x, y, w, h: (r, t) if f == "up" else None

    s = Suit("tunic").trousers().boots().d("body", every(GREY, .4)).d(arms, hands(8)).d(arms, shoulders(GREY)).o("body", neck(LINEN)).belt()
    s.d("jacket", lambda f, x, y, w, h: (GREY, .2) if side(f) and y >= 10 else None).d(over, rows(GREY, 0, 2, .1)).o(arms, rows(LINEN, 7, 8, .3)).done()

    s = Suit("patched").trousers(DARK).boots(BROWN, 10).d("body", every(GREY, -.3)).d(arms, hands(6)).d(arms, shoulders(GREY, 0)).belt(BROWN)
    s.o("body", lambda f, x, y, w, h: (LEATHER, .8) if f == "north" and 5 <= x <= 6 and 4 <= y <= 6 or f == "south" and 1 <= x <= 2 and 6 <= y <= 8 else None)
    s.o(legs, lambda f, x, y, w, h: (LINEN, -1) if f == "north" and 1 <= x <= 2 and 4 <= y <= 5 else None).done()

    s = Suit("gown").o(legs, rows(LEATHER, 8, 12, 0, True)).d("body", every(GREY, .4)).d(arms, hands(9)).d(arms, shoulders(GREY)).o("body", neck(LINEN, .4))
    s.d("skirt", lambda f, x, y, w, h: (GREY, .5 - (.8 if x % 3 == 2 and side(f) else 0))).o("skirt", rows(LINEN, 10, 11, 0)).belt()
    s.o("body", lambda f, x, y, w, h: LINEN[2] if f == "north" and x in (3, 4) and y in (3, 5, 7) else None).done()

    s = Suit("aproned").trousers().boots().d("body", every(GREY, .3)).d(arms, hands(6)).d(arms, shoulders(GREY))
    s.o("jacket", lambda f, x, y, w, h: (WHITE, .3) if f == "north" and 1 <= x <= 6 and y >= 2 or f == "south" and y == 8 or f in ("east", "west") and y == 8 else None)
    s.o(over, lambda f, x, y, w, h: (WHITE, .2) if f == "north" and y < 5 else None)
    s.o("jacket", lambda f, x, y, w, h: (LINEN, -.6) if f == "north" and y == 7 and 2 <= x <= 5 else None).done()

    s = Suit("smith").trousers(DARK).boots(DARK, 8).d("body", every(GREY, -.4)).o("body", neck(DARK))
    s.o("jacket", lambda f, x, y, w, h: (LEATHER, .2 - (.9 if y == 8 else 0)) if f == "north" and (1 <= x <= 6 and y >= 2 or x in (1, 6)) else (LEATHER, -.2) if f == "south" and (y == 8 or x in (1, 6) and y < 8) else None)
    s.o(over, lambda f, x, y, w, h: (LEATHER, 0) if f == "north" and y < 6 else None).o(sleeves, rows(LEATHER, 8, 12, .2, True))
    s.o("jacket", lambda f, x, y, w, h: (STEEL, .6) if f == "north" and (x, y) in ((2, 9), (2, 10), (5, 9)) else None).done()

    s = Suit("healer").o(legs, rows(LEATHER, 9, 12, 0, True)).o("body", every(WHITE, .1)).o(arms, rows(WHITE, 0, 10, .1)).o(arms, shoulders(WHITE)).o("skirt", every(WHITE, 0))
    s.d("jacket", lambda f, x, y, w, h: (GREY, .4) if f in ("north", "south") and (x in (1, 6) and y < 12) else (GREY, .6) if f == "up" else None)
    s.d("skirt", rows(GREY, 9, 11, .2)).d(arms, rows(GREY, 8, 10, .2))
    s.o("jacket", lambda f, x, y, w, h: GREEN[4] if f == "north" and ((x in (3, 4) and 2 <= y <= 5) or (2 <= x <= 5 and 3 <= y <= 4)) else None).belt(GOLD).done()

    s = Suit("scholar").o(legs, rows(DARK, 9, 12, 0, True)).d("body", every(GREY, -.2)).d(arms, hands(11)).d(arms, shoulders(GREY)).d("skirt", every(GREY, -.2))
    s.d(sleeves, rows(GREY, 7, 11, 0)).o(sleeves, rows(GOLD, 10, 11, 0)).o("body", middle(GOLD, 3, 5, -.6)).o("skirt", lambda f, x, y, w, h: (GOLD, -.6) if f == "north" and 3 <= x <= 5 or side(f) and y == 10 else None)
    s.o("jacket", lambda f, x, y, w, h: (LINEN, .3) if f in ("north", "south") and y == 0 or f == "up" and (x in (0, 7)) else None).done()

    def tower(r, t=.6): return lambda f, x, y, w, h: (r, t) if f in ("north", "south") and ((x in (3, 4) and 2 <= y <= 7) or (y == 7 and 2 <= x <= 5) or (y == 2 and 2 <= x <= 5 and x not in (3, 4))) else None
    mail = lambda f, x, y, w, h: (STEEL, -.6 if (x + y) % 2 else .3)
    helm = lambda f, x, y, w, h: (STEEL, .6 if x in (0, w - 1) else .2) if f in ("up", "south") or f in ("east", "west") and (y < 6) or f == "north" and (y < 3 or x in (0, 7) and y < 6 or x in (3, 4) and y == 3) else None
    s = Suit("guard").o("body rarm larm", mail).trousers(DARK).boots(STEEL, 7).o(sleeves, rows(STEEL, 8, 12, 0, True)).o(sleeves, rows(STEEL, 0, 3, .6, False)).o("rsleeve lsleeve", shoulders(STEEL, .4))
    s.d("jacket", lambda f, x, y, w, h: (GREY, .3) if f in ("north", "south") and 1 <= x <= 6 or f == "up" and 1 <= x <= 6 else None).o("jacket", tower(LINEN)).belt()
    s.d(over, lambda f, x, y, w, h: (GREY, 0) if f in ("north", "south") and y < 5 and 0 < x < 4 else None).o("hat", helm).done()

    plate = lambda f, x, y, w, h: (WHITE, .3 if y % 4 else -.8)
    s = Suit("royalguard").o("body", plate).o(arms, plate).o(legs, plate).trousers(WHITE).boots(GOLD, 9).o(sleeves, rows(WHITE, 0, 4, .4, False)).o(sleeves, rows(GOLD, 3, 4, .2)).o(sleeves, rows(WHITE, 8, 12, .2, True)).o(sleeves, shoulders(GOLD, .2))
    s.o("jacket", tower(GOLD)).d("cloak", every(GREY, .3)).o("cloak", lambda f, x, y, w, h: (GOLD, 0) if side(f) and y >= 15 else None).d(over, rows(GREY, 0, 4, .1)).belt(GOLD)
    s.o("hat", lambda f, x, y, w, h: (helm(f, x, y, w, h) and ((GOLD, .3) if (f == "north" and y == 2) or x in (3, 4) and f in ("up", "south") else (WHITE, .2)))).d("tail", every(GREY, .5)).done()

    s = Suit("doublet").o(legs, every(DARK, .2)).boots(DARK, 7).d("body", every(GREY, .4)).d(arms, hands(9)).d(sleeves, rows(GREY, 0, 5, .5)).d(sleeves, shoulders(GREY)).o(sleeves, rows(GOLD, 4, 5, 0)).o(arms, rows(LINEN, 8, 9, .5))
    s.o("body", middle(GOLD, 3, 5, -.2)).o("body", lambda f, x, y, w, h: GOLD[5] if f == "north" and x == 3 and y % 2 else None).o("jacket", lambda f, x, y, w, h: (LINEN, .8) if side(f) and y == 0 else (GOLD, .2) if side(f) and y == 11 else None)
    s.d(over, rows(GREY, 0, 3, .2)).d("cloak", every(GREY, -.3)).o("cloak", lambda f, x, y, w, h: (GOLD, -.3) if side(f) and (y >= 15 or x in (0, 9)) else (FUR, .8) if y < 2 or f == "up" else None).belt(GOLD).done()

    s = Suit("ballgown").o(legs, rows(WHITE, 9, 12, 0, True)).d("body", every(GREY, .5)).d(sleeves, rows(GREY, 0, 4, .7)).d(sleeves, shoulders(GREY, .8)).o(arms, rows(WHITE, 5, 12, .4, True)).o(sleeves, rows(GOLD, 3, 4, .3))
    s.d("skirt", lambda f, x, y, w, h: (GREY, .6 - (.9 if x % 4 == 3 and side(f) else 0))).o("skirt", lambda f, x, y, w, h: (GOLD, .2) if side(f) and (y == 10 or y == 9 and x % 3 == 0) or f == "north" and x in (3, 5) else (LINEN, .8) if f == "north" and x == 4 else None)
    s.o("body", lambda f, x, y, w, h: (GOLD, .5) if f == "north" and (y == 1 and x in (2, 5) or y == 2 and x in (3, 4)) else None).belt(GOLD).done()

    s = Suit("merchant").trousers(BROWN).boots().o("body", every(LINEN, .5)).o(arms, rows(LINEN, 0, 9, .5)).o(arms, shoulders(LINEN)).d("jacket", lambda f, x, y, w, h: (GREY, .3) if f == "up" or side(f) and not (f == "north" and x in (3, 4)) and y < 11 else None)
    s.o("jacket", lambda f, x, y, w, h: GOLD[4] if f == "north" and x == 2 and y in (3, 5, 7) else None).belt().d("brim top", every(GREY, -.1)).o("top", rows(GOLD, 4, 5, 0))
    s.o("jacket", lambda f, x, y, w, h: (LEATHER, .4) if f == "west" and 7 <= y <= 11 and x < 3 else None).done()

    s = Suit("farmer").d("body", every(GREY, .5)).d(arms, hands(5)).d(arms, shoulders(GREY)).o(legs, every(NAVY, .1)).boots(BROWN, 8)
    s.o("jacket", lambda f, x, y, w, h: (NAVY, .2) if f == "north" and 1 <= x <= 6 and y >= 3 or side(f) and y >= 7 or f in ("north", "south", "up") and x in (1, 6) else None)
    s.o("brim top", lambda f, x, y, w, h: (STRAW, .3 - (x + y) % 2 * .8)).o("top", rows(LEATHER, 4, 5, 0)).done()

    s = Suit("sailor").o("body", lambda f, x, y, w, h: (WHITE, .2) if not side(f) or y % 3 else (NAVY, .3)).o(arms, lambda f, x, y, w, h: (WHITE, .2) if (f == "up" or side(f) and y < 7 and y % 3) else (NAVY, .3) if side(f) and y < 7 else None)
    s.trousers(NAVY).boots(DARK, 10).belt().d("hat", lambda f, x, y, w, h: (GREY, .3) if f == "up" or side(f) and y < 2 else None).d("jacket", lambda f, x, y, w, h: (GREY, .4) if f == "north" and (y == 0 or y == 1 and 1 <= x <= 6 or y == 2 and 3 <= x <= 4) or f in ("south", "east", "west") and y < 2 or f == "up" else None).done()

    s = Suit("hunter").trousers(DARK).boots(LEATHER, 6).o("body", every(LEATHER, 0)).o(arms, rows(LEATHER, 0, 9, 0)).o(arms, shoulders(LEATHER)).o(sleeves, rows(DARK, 7, 11, .4)).belt(DARK)
    s.o("jacket", lambda f, x, y, w, h: (FUR, .6 - noise(x, y, 3) * 1.6) if f == "up" or side(f) and y < 3 + (x % 2) else (DARK, .6) if f in ("north", "south") and (x + y == 9) else None).o(sleeves, lambda f, x, y, w, h: (FUR, .3 - noise(x, y, 5)) if f == "up" or side(f) and y < 3 else None)
    s.d("cloak", every(GREY, -.4)).d("body", lambda f, x, y, w, h: (GREY, 0) if f == "north" and y > 9 else None).done()

    s = Suit("regal").o(legs, rows(GOLD, 8, 12, -.4, True)).d("body", every(GREY, .3)).d(arms, hands(10)).d(sleeves, rows(GREY, 0, 9, .4)).d(sleeves, shoulders(GREY)).d("skirt", every(GREY, .2)).d("cloak", every(GREY, 0))
    s.o("body", middle(GOLD, 3, 5, .2)).o("skirt", lambda f, x, y, w, h: (GOLD, .2) if f == "north" and x in (4,) or side(f) and y == 10 else None).o(sleeves, rows(WHITE, 8, 10, .3))
    spots = lambda f, x, y, w, h: DARK[1] if (x * 3 + y * 2) % 7 == 0 else (WHITE, .5)
    s.o("jacket", lambda f, x, y, w, h: spots(f, x, y, w, h) if f == "up" or side(f) and y < 3 else None).o("cloak", lambda f, x, y, w, h: spots(f, x, y, w, h) if side(f) and (y >= 14 or x in (0, 9)) else None).belt(GOLD).done()
    s = Suit("clerk").trousers(DARK).boots(DARK, 10).o("body", every(LINEN, .7)).o(arms, rows(LINEN, 0, 10, .6)).o(arms, shoulders(LINEN)).d("jacket", lambda f, x, y, w, h: (GREY, .2) if f != "down" and not (f == "north" and x in (3, 4) and y < 6) and y < 11 else None)
    s.o("jacket", lambda f, x, y, w, h: GOLD[4] if f == "north" and (x, y) in ((1, 3), (2, 3), (1, 4), (2, 4), (3, 7), (3, 9)) else None).o("body", lambda f, x, y, w, h: (150, 44, 44) if f == "north" and x in (3, 4) and 0 < y < 5 else None).o(sleeves, rows(DARK, 5, 6, .4)).done()

def court():
    """The King's mantle, a long officer's coat and a plain long robe, for the people with a story."""
    arms, sleeves, legs, over = "rarm larm", "rsleeve lsleeve", "rleg lleg", "rpants lpants"
    hands = lambda n: rows(GREY, 0, n, .5, False)
    def shoulders(r, t=.5): return lambda f, x, y, w, h: (r, t) if f == "up" else None

    # Ivory with the dye over it, gold only at the edges, ink on one cuff, and a circlet no thicker than a finger.
    s = Suit("king").o(legs, rows(LEATHER, 8, 12, 0, True)).o("body", every(LINEN, .7)).o(arms, rows(LINEN, 0, 10, .7)).o(arms, shoulders(LINEN, .8)).o("skirt", lambda f, x, y, w, h: (LINEN, .8 - (.8 if x % 4 == 3 and side(f) else 0)))
    s.d("jacket", lambda f, x, y, w, h: (GREY, .3) if f == "up" or f in ("north", "south") and (x < 2 or x > 5) or f in ("east", "west") else None)
    s.o("jacket", lambda f, x, y, w, h: (GOLD, .1) if f in ("north", "south") and x in (2, 5) and y < 11 else None).d(sleeves, rows(GREY, 0, 5, .3)).d(sleeves, shoulders(GREY, .4)).o(sleeves, rows(GOLD, 5, 6, .1))
    s.d("skirt", lambda f, x, y, w, h: (GREY, .1) if side(f) and (f in ("east", "west") or x < 2 or x > w - 3) else None).o("skirt", lambda f, x, y, w, h: (GOLD, 0) if side(f) and y == 10 or f in ("north", "south") and x in (2, w - 3) else None)
    s.d("cloak", every(GREY, 0)).o("cloak", lambda f, x, y, w, h: (GOLD, -.2) if side(f) and (y >= 15 or x in (0, 9)) else (LINEN, .8) if f == "up" or y < 2 else None).belt(GOLD)
    s.o("rarm", lambda f, x, y, w, h: NAVY[1] if f in ("north", "west") and y == 9 and x in (1, 2) or f == "north" and (x, y) == (2, 8) else None)
    s.o("hat", lambda f, x, y, w, h: (GOLD, .6) if side(f) and y == 2 or f == "north" and y == 1 and x in (3, 4) else None).o("head", lambda f, x, y, w, h: TEAL if f == "north" and y == 2 and x == 3 else None).done()

    s = Suit("coat").trousers(DARK).boots(LEATHER, 5).o("body", lambda f, x, y, w, h: (LINEN, .4) if f == "north" and x in (3, 4) and y < 3 else None).d("body", lambda f, x, y, w, h: (GREY, .1) if not (f == "north" and x in (3, 4) and y < 3) else None).d(arms, hands(9)).d(arms, shoulders(GREY, .4))
    s.d("jacket", lambda f, x, y, w, h: (GREY, .4) if f == "up" or side(f) and y == 0 or f in ("north", "south") and y >= 9 and x not in (3, 4) or f in ("east", "west") and y >= 9 else None).d(over, lambda f, x, y, w, h: (GREY, .1) if side(f) and y < 6 and not (f == "north" and x == 0) else None)
    s.o("jacket", lambda f, x, y, w, h: STEEL[5] if f == "north" and x == 5 and y in (4, 6) else None).o(sleeves, rows(LEATHER, 8, 11, .2)).belt(LEATHER, 8).done()

    s = Suit("robe").o(legs, rows(LEATHER, 9, 12, 0, True)).d("body", every(GREY, .2)).d(arms, hands(10)).d(arms, shoulders(GREY, .5)).d("skirt", lambda f, x, y, w, h: (GREY, .2 - (.7 if x % 3 == 1 and side(f) else 0)))
    s.d(sleeves, rows(GREY, 6, 10, .4)).o(sleeves, rows(LINEN, 9, 10, .4)).o("body", neck(LINEN, .6)).o("jacket", lambda f, x, y, w, h: (LINEN, .5) if f in ("north", "south") and x in (0, 7) and y < 12 or f == "up" and x in (0, 7) else None)
    s.o("skirt", lambda f, x, y, w, h: (LINEN, .3) if side(f) and y == 10 else None).belt(BROWN).done()

OILCLOTH = ramp("2a2a22", "3f3f31", "5a5842", "777355", "938e6c", "b0aa86")
def river():
    """Ordel dresses for the weather: a dyed oilcloth coat and hat, the brown coat and sash of an office, and a watch that can swim."""
    arms, sleeves, legs, over = "rarm larm", "rsleeve lsleeve", "rleg lleg", "rpants lpants"
    def shoulders(r, t=.5): return lambda f, x, y, w, h: (r, t) if f == "up" else None
    # A long coat with a cape over the shoulders, wooden toggles, high boots and a hat that lets the rain run off.
    s = Suit("oilcoat").trousers(BROWN).boots(LEATHER, 6).d("body", every(GREY, 0)).d(arms, rows(GREY, 0, 10, .2, False)).d(arms, shoulders(GREY, .5)).o("body", neck(LINEN, .3))
    s.d("jacket", lambda f, x, y, w, h: (GREY, .6) if f == "up" or side(f) and y < 4 and not (f == "north" and x in (3, 4) and y < 2) else (GREY, .1) if side(f) and y >= 5 and not (f == "north" and x == 4) else None)
    s.d(over, lambda f, x, y, w, h: (GREY, .1 - (.6 if x == 1 else 0)) if side(f) and y < 5 else None).o("jacket", lambda f, x, y, w, h: LEATHER[4] if f == "north" and x in (3, 4) and y in (5, 7) else (OILCLOTH, -.4) if side(f) and y == 4 else None)
    s.d(sleeves, rows(GREY, 7, 10, .5)).d("brim", every(GREY, .2)).d("top", lambda f, x, y, w, h: (GREY, .4) if f == "up" or y > 0 else None).o("top", rows(OILCLOTH, 4, 5, 0)).belt(LEATHER, 9).done()
    # The working coat of someone who was elected: cuffs rolled up, a narrow sash across, a pen in the pocket.
    s = Suit("sash").trousers(DARK).boots(LEATHER, 7).o("body", lambda f, x, y, w, h: (LINEN, .4) if f == "north" and x in (3, 4) and y < 7 else (BROWN, .4 - (.6 if y in (6, 9) else 0))).o(arms, rows(BROWN, 0, 6, .3, False)).o(arms, shoulders(BROWN, .6)).o(arms, rows(LINEN, 6, 8, .5))
    s.o(over, lambda f, x, y, w, h: (BROWN, .1) if side(f) and y < 4 and not (f == "north" and x in (0, 3)) else None)
    s.o(sleeves, rows(BROWN, 5, 7, .9)).d("jacket", lambda f, x, y, w, h: (GREY, .9) if f == "north" and abs((x * 1.4 + 1) - y) < 1.3 or f == "south" and abs(((7 - x) * 1.4 + 1) - y) < 1.3 else None)
    s.o("jacket", lambda f, x, y, w, h: WHITE[5] if f == "north" and (x, y) in ((6, 3), (6, 4)) else GOLD[4] if f == "north" and (x, y) == (6, 2) else None).belt(LEATHER, 10).done()
    # Quilted cloth, a cork vest and a flat steel hat; on the chest a white bridge over a wave.
    s = Suit("riverwatch").trousers(DARK).boots(LEATHER, 5).d("body", lambda f, x, y, w, h: (GREY, .1 - ((x + y) % 3 == 0) * .7)).d(arms, lambda f, x, y, w, h: (GREY, .2 - ((x + y) % 3 == 0) * .7) if f == "up" or side(f) and y < 9 else None)
    s.o(sleeves, rows(LEATHER, 7, 11, .2, False)).o("jacket", lambda f, x, y, w, h: (FUR, .7 - (y % 3 == 2) * .8) if f == "up" or f in ("north", "south") and 0 < x < 7 and y < 9 or f in ("east", "west") and 1 < y < 9 else None)
    s.o("jacket", lambda f, x, y, w, h: WHITE[5] if f == "north" and (y == 3 and 2 <= x <= 5 or y == 4 and x in (1, 2, 5, 6)) else (86, 132, 190) if f == "north" and y == 6 and 1 <= x <= 6 and x % 3 else None)
    s.d(over, lambda f, x, y, w, h: (GREY, 0) if side(f) and y < 3 else None).o("brim", every(STEEL, .1)).o("top", lambda f, x, y, w, h: (STEEL, .5) if f == "up" or y > 1 else None).belt().done()

SALT = ramp("8f8c80", "b4b0a2", "d2cebf", "e6e2d4", "f2efe4", "fbf9f2")
def sea():
    """Thessa dresses for the quay: a striped shirt with braces, and the Signal Watch in a short coat and a yellow storm hat."""
    arms, sleeves, legs, over = "rarm larm", "rsleeve lsleeve", "rleg lleg", "rpants lpants"
    stripe = lambda f, x, y, w, h: (GREY, .1) if side(f) and y % 2 == 1 else None
    # Stripes in the wearer's colour, trousers rolled up over bare feet in short boots, a knotted scarf and a rope belt.
    s = Suit("deckhand").trousers(NAVY).o(legs, rows(LINEN, 8, 9, .2)).boots(LEATHER, 10).o("body", lambda f, x, y, w, h: None if side(f) and y % 2 else (SALT, .1)).o(arms, lambda f, x, y, w, h: (SALT, .1) if side(f) and y < 7 and y % 2 == 0 else None).o(arms, lambda f, x, y, w, h: (SALT, .6) if f == "up" else None).d("body", stripe).d(arms, lambda f, x, y, w, h: stripe(f, x, y, w, h) if y < 7 else None)
    s.o("jacket", lambda f, x, y, w, h: (LEATHER, .3) if f in ("north", "south") and x in (1, 6) and y < 9 or f == "up" and x in (1, 6) else None)
    s.d("jacket", lambda f, x, y, w, h: (GREY, .8) if f == "north" and (y == 0 and 1 < x < 6 or y == 1 and x in (3, 4) or y == 2 and x == 3) or f == "south" and y == 0 and 1 < x < 6 else None).belt(FUR, 9).done()
    # A short double-breasted coat, two rows of brass, a white cross belt for the rope, and a hat that turns the rain.
    s = Suit("signal").trousers(DARK).boots(LEATHER, 5).d("body", every(GREY, 0)).d(arms, rows(GREY, 0, 9, .1, False)).d(arms, lambda f, x, y, w, h: (GREY, .6) if f == "up" else None).o(sleeves, rows(SALT, 8, 9, .4)).o(sleeves, rows(LEATHER, 9, 11, .1, False))
    s.d("jacket", lambda f, x, y, w, h: (GREY, .5) if f == "up" or side(f) and (y < 2 or y >= 9) and not (f == "north" and x in (3, 4) and y < 2) else None).o("body", neck(SALT, .5))
    s.o("jacket", lambda f, x, y, w, h: GOLD[4] if f == "north" and x in (2, 5) and y in (3, 5, 7) else (SALT, .5) if f == "south" and abs(x - y * .8) < .9 and y < 9 else None)
    s.o("brim", every(GOLD, -.1)).o("top", lambda f, x, y, w, h: (GOLD, .3) if f == "up" or y > 1 else None).o("top", rows(NAVY, 4, 5, .3)).belt(LEATHER, 8).done()

HEMP = ramp("5a4426", "7c6036", "a07e4a", "c09c62", "d8b87e", "ecd4a0")
def hills():
    """Keldran dresses for sparks: a long leather apron over a dyed shirt, and the rescue watch with its rope and lamp."""
    arms, sleeves, legs, over = "rarm larm", "rsleeve lsleeve", "rleg lleg", "rpants lpants"
    # A dyed shirt with the sleeves rolled up, an apron of thick leather down to the knees with rivets, burn marks and a patch in the wearer's colour, long gloves and a headband.
    s = Suit("forgecoat").trousers(DARK).boots(LEATHER, 8).d("body", every(GREY, 0)).d(arms, lambda f, x, y, w, h: (GREY, .6) if f == "up" else (GREY, .1) if side(f) and y < 6 else None).d(sleeves, rows(GREY, 4, 6, .7, False))
    s.o(sleeves, rows(LEATHER, 8, 12, -.3)).o(sleeves, rows(LEATHER, 8, 9, .8, False))
    scorch = {(2, 7), (5, 10), (1, 9)}
    s.o("jacket", lambda f, x, y, w, h: GOLD[3] if f == "north" and (x, y) in ((1, 2), (6, 2)) else (LEATHER, -1.2) if f == "north" and (x, y) in scorch else (LEATHER, .5 - (.5 if x in (1, 6) else 0)) if f == "north" and 1 <= x <= 6 and y >= 2 else (LEATHER, .1) if side(f) and y >= 7 and f != "south" else (LEATHER, .3) if f == "up" and x in (1, 6) or f == "south" and (x in (1, 6) and y < 7 or y == 7) or f == "north" and x in (1, 6) else None)
    s.d("jacket", lambda f, x, y, w, h: (GREY, .7) if f == "north" and 3 <= x <= 5 and 8 <= y <= 9 else None)
    s.o(over, lambda f, x, y, w, h: (LEATHER, .3 - (.7 if y == 6 else 0)) if f == "north" and y < 7 or f in ("east", "west") and y < 5 else None)
    s.d("hat", lambda f, x, y, w, h: (GREY, .4 - (.6 if y == 2 else 0)) if side(f) and 1 <= y <= 2 else None).done()
    # Quilted cloth under a hard leather vest, a coil of rope from the shoulder, a red sash that is seen in the smoke, and a cap with a lamp.
    s = Suit("rescue").trousers(DARK).boots(LEATHER, 5).d("body", lambda f, x, y, w, h: (GREY, .1 - ((x + y) % 4 == 0) * .6)).d(arms, lambda f, x, y, w, h: (GREY, .2 - ((x + y) % 4 == 0) * .6) if f == "up" or side(f) and y < 9 else None)
    s.o(sleeves, rows(LEATHER, 7, 11, .1, False)).o("jacket", lambda f, x, y, w, h: (BROWN, .8 - (y in (3, 6)) * .7) if f == "up" or f in ("north", "south") and 0 < x < 7 and y < 9 or f in ("east", "west") and 1 < y < 9 else None)
    s.o("jacket", lambda f, x, y, w, h: (HEMP, .8 - ((x + y) % 2) * .9) if f == "north" and abs(x - (7 - y * .75)) < 1.1 or f == "south" and abs(x - y * .75) < 1.1 else None)
    s.o("jacket", lambda f, x, y, w, h: ((176, 58, 48) if (x + y) % 5 else (138, 42, 38)) if side(f) and y == 9 else None)
    s.d(over, lambda f, x, y, w, h: (GREY, 0) if side(f) and y < 3 else None).o("brim", every(LEATHER, .1)).o("top", lambda f, x, y, w, h: (255, 226, 132) if f == "north" and w // 2 - 1 <= x <= w // 2 and h // 2 - 1 <= y <= h // 2 else (LEATHER, .7) if f == "up" or y > 0 else None).belt().done()

OLIVE = ramp("23261a", "343a26", "4a5234", "636d45", "808a5a", "a0a877")
def road():
    """Harth dresses for three roads: a waxed travel coat with a short cape and a satchel, and the Waykeepers in olive with a brass marker."""
    arms, sleeves, legs, over = "rarm larm", "rsleeve lsleeve", "rleg lleg", "rpants lpants"
    # The coat is dyed, open below the belt; the cape is a tone lighter with a leather hem, the satchel hangs on the left.
    s = Suit("roadcoat").trousers(BROWN).boots(LEATHER, 7).d("body", every(GREY, -.1)).d(arms, rows(GREY, 0, 10, 0, False)).o("body", neck(LINEN, .4))
    s.d("jacket", lambda f, x, y, w, h: (GREY, .7 - (.5 if x % 3 == 2 and side(f) else 0)) if f == "up" or side(f) and y < 5 and not (f == "north" and x in (3, 4) and y < 3) else (GREY, .1) if side(f) and y >= 9 and not (f == "north" and x in (3, 4)) else None)
    s.d(sleeves, lambda f, x, y, w, h: (GREY, .7) if f == "up" or side(f) and y < 4 else None).o(sleeves, lambda f, x, y, w, h: (LEATHER, .5) if side(f) and y == 4 else None).o(arms, rows(LEATHER, 8, 10, .4, False))
    s.d(over, lambda f, x, y, w, h: (GREY, 0 - (.6 if x == 2 else 0)) if side(f) and y < 7 and not (f == "north" and x in (1, 2)) else None)
    s.o("jacket", lambda f, x, y, w, h: (LEATHER, .5) if side(f) and y == 5 else GOLD[4] if f == "north" and (x, y) == (4, 3) else (LEATHER, .9) if f == "north" and 5 <= y <= 8 and x == 8 - y + 2 or f == "south" and 5 < y < 9 and x == y - 3 else None)
    s.o("jacket", lambda f, x, y, w, h: (LEATHER, .2 + (.7 if y == 9 else 0)) if f == "north" and x <= 1 and 8 <= y <= 11 or f in ("east", "west") and 9 <= y <= 11 and f == "east" else None).belt(LEATHER, 8).done()
    # Olive wool, a dyed short cape, and the open ring in brass on the chest. A flat hat with a leather band.
    s = Suit("waykeeper").trousers(DARK).boots(LEATHER, 5).o("body", every(OLIVE, .2)).o(arms, rows(OLIVE, 0, 10, .3, False)).o(arms, lambda f, x, y, w, h: (OLIVE, .7) if f == "up" else None).o(over, lambda f, x, y, w, h: (OLIVE, 0) if side(f) and y < 4 and not (f == "north" and x in (1, 2)) else None)
    s.d("jacket", lambda f, x, y, w, h: (GREY, .5 - (.5 if (x + y) % 4 == 0 else 0)) if f == "up" or f in ("east", "west") and y < 5 or f == "south" and y < 8 or f == "north" and y < 4 and (x < 2 or x > 5) else None).d(sleeves, lambda f, x, y, w, h: (GREY, .5) if f == "up" or side(f) and y < 3 else None)
    s.o(sleeves, rows(LEATHER, 8, 11, .2, False)).o("jacket", lambda f, x, y, w, h: GOLD[4] if f == "north" and (x, y) in ((3, 3), (4, 3), (2, 4), (2, 5), (5, 5), (3, 6), (4, 6)) else GREEN[4] if f == "north" and (x, y) in ((3, 4), (3, 5), (4, 5)) else None)
    s.o("brim", every(OLIVE, -.2)).o("top", lambda f, x, y, w, h: (OLIVE, .4) if f == "up" or y > 1 else None).o("top", rows(LEATHER, 4, 5, .4)).belt(LEATHER, 9).done()

def snow():
    """Serevan dresses for the wall: a heavy wool coat with a knitted shawl and sheepskin at the cuffs, and the Pass Watch in slate blue with a small silver shield."""
    arms, sleeves, legs, over = "rarm larm", "rsleeve lsleeve", "rleg lleg", "rpants lpants"
    knit = lambda x, y: .5 if (x + y) % 2 else -.1
    fleece = lambda x, y: (LINEN, .5 - ((x * 3 + y * 5) % 4 == 0) * .7)
    # The coat is dyed and reaches the knees, with a stitched border in the shawl's cream; every shawl is tied to the left.
    s = Suit("winterwool").trousers(BROWN).boots(LEATHER, 6).d("body", every(GREY, -.2)).d(arms, rows(GREY, 0, 9, -.1, False))
    s.d(sleeves, rows(GREY, 3, 8, .1, False)).o(sleeves, lambda f, x, y, w, h: fleece(x, y) if side(f) and 8 <= y <= 9 else None).o(arms, rows(LEATHER, 10, 11, .3, False))
    s.d("jacket", lambda f, x, y, w, h: (GREY, .1 - (.5 if x == 3 and f == "north" else 0)) if side(f) and y >= 5 else None).o("jacket", lambda f, x, y, w, h: (LINEN, knit(x, y)) if f == "up" or side(f) and y < 3 + (f == "north" and x > 4) + (f == "south" and 2 <= x <= 5) else None)
    s.o("jacket", lambda f, x, y, w, h: ((150, 58, 56) if x % 2 else (70, 92, 124)) if side(f) and y == 10 else (LINEN, .6) if f == "north" and x in (5, 6) and 4 <= y <= 6 and (x + y) % 3 else GOLD[3] if f == "north" and x == 4 and y in (6, 8) else None)
    s.d(over, lambda f, x, y, w, h: (GREY, -.1) if side(f) and y < 5 and not (f == "north" and x in (1, 2)) else None).o(over, lambda f, x, y, w, h: fleece(x, y) if side(f) and y == 5 and not (f == "north" and x in (1, 2)) else None).belt(LEATHER, 7).done()
    # Slate blue from shoulder to knee whatever else is dyed, a hood of sheepskin, a scarf in the wearer's own colour, and the lit window on the chest.
    slate = ramp("1c2430", "2b3646", "3c4b60", "50627c", "6b7f9a", "93a6bd")
    s = Suit("passwatch").trousers(DARK).boots(LEATHER, 5).o("body", every(slate, .1)).o(arms, rows(slate, 0, 10, .2, False)).o(arms, lambda f, x, y, w, h: (slate, .7) if f == "up" else None)
    s.o("jacket", lambda f, x, y, w, h: (slate, .4 - (.6 if x in (0, 7) else 0)) if side(f) and y >= 3 else None).o(over, lambda f, x, y, w, h: (slate, .1) if side(f) and y < 6 and not (f == "north" and x in (1, 2)) else None)
    s.d("jacket", lambda f, x, y, w, h: (GREY, .6 - (.7 if x % 2 else 0)) if f == "up" or side(f) and y < 2 or f == "south" and x in (5, 6) and y < 7 else None)
    s.o("jacket", lambda f, x, y, w, h: ((255, 206, 104) if (x, y) in ((3, 6), (3, 5)) else (196, 204, 214)) if f == "north" and 2 <= x <= 4 and 4 <= y <= 7 and not (y == 7 and x != 3) else GOLD[3] if f == "north" and x == 6 and y in (4, 7) else None)
    s.o(sleeves, lambda f, x, y, w, h: fleece(x, y) if side(f) and 8 <= y <= 9 else None).o("hat", lambda f, x, y, w, h: (slate, .2) if f == "up" or f == "south" or side(f) and y < 2 else fleece(x, y) if f == "north" and y == 2 or f in ("east", "west") and (y == 2 or x in (0, 7)) and y < 7 else None).belt(LEATHER, 8).done()

TEAL = (92, 206, 196)
def badges():
    """The eight Great Houses, six by six on the chest: told apart by shape first and colour second."""
    ink = {".": None, "g": (232, 196, 92), "c": (196, 112, 60), "w": (246, 240, 224), "t": (64, 150, 148), "s": (176, 188, 198), "b": (52, 62, 84), "r": (200, 74, 74), "o": (240, 128, 48), "k": (44, 38, 36), "l": (150, 120, 190), "e": (120, 160, 104), "u": (112, 206, 214), "n": (120, 86, 56)}
    art = {
        "bastion": "bssssb bsbbsb bsbbsb bsbbsb .bssb. ..bb..", "lantern": "..gg.. .gwwg. .gwwg. wwggww wlwwlw wwwwww", "mercy": "e.w.w. ew.w.w .wwwww .wwrww ..wwww ..www.",
        "hearth": "g.g.g. g.g.g. .ggg.. cccccc cccccc .cccc.", "measure": "gggggg g.gg.g gggggg cc.gcc ...g.. .gggg.", "arch": ".wwww. ww..ww w....w w....w w....w tttttt",
        "anvil": "...o.. .ssss. ...n.. kkkkk. ..kkk. .kkkkk", "horizon": "..gg.. .g..g. g.gg.g uuuuuu eennee ennnne"}
    for name, rows_ in art.items():
        grid = rows_.split()
        Layer().paint("jacket", lambda f, x, y, w, h: ink[grid[y - 2][x - 1]] if f == "north" and 1 <= x <= 6 and 2 <= y <= 7 else None).save("badge_" + name)

def sheet(path):
    """A flat look at whole people: front and back, straight from the layers."""
    def tint(img, c):
        out = img.copy(); p = out.load()
        for y in range(64):
            for x in range(128):
                r, g, b, a = p[x, y]; p[x, y] = (r * c[0] // 255, g * c[1] // 255, b * c[2] // 255, a)
        return out
    skins = [(255, 224, 196), (240, 196, 160), (205, 150, 110), (150, 100, 70), (104, 68, 48)]
    hairs = [(70, 48, 34), (190, 140, 70), (40, 36, 40), (150, 70, 36), (200, 200, 205)]
    dyes = [(190, 96, 66), (110, 138, 90), (86, 112, 160), (150, 82, 120), (200, 160, 84), (104, 74, 130)]
    suits = [n[6:] for n in LAYERS if n.startswith("cloth_")]; styles = [n for n in LAYERS if n.startswith("hair_")]
    out = Image.new("RGBA", (len(suits) * 20 + 4, 76), (120, 130, 120, 255))
    for i, name in enumerate(suits):
        t = tint(LAYERS["skin"], skins[i % 5])
        for l in (LAYERS["eyes"], tint(LAYERS["iris"], (70, 110, 80)), tint(LAYERS["brows"], hairs[i % 5]), tint(LAYERS[styles[i % len(styles)]], hairs[i % 5])): t.alpha_composite(l)
        if i % 3 == 0: t.alpha_composite(tint(LAYERS["beard_" + ("full", "long", "whiskers")[i // 3 % 3]], hairs[i % 5]))
        t.alpha_composite(tint(LAYERS["dye_" + name], dyes[i % 6])); t.alpha_composite(LAYERS["cloth_" + name])
        for k, face in enumerate(("north", "south")):
            def put(part, x, y):
                u, v, w, h = faces(*PARTS[part])[face]; piece = t.crop((u, v, u + w, v + h)); out.alpha_composite(piece, (4 + i * 20 + x, 2 + k * 37 + y))
            for part, x, y in (("rleg", 4, 20), ("lleg", 8, 20), ("body", 4, 8), ("rarm", 0, 8), ("larm", 12, 8), ("rpants", 4, 20), ("lpants", 8, 20), ("skirt", 4, 20), ("jacket", 4, 8), ("rsleeve", 0, 8), ("lsleeve", 12, 8), ("head", 4, 0), ("hat", 4, 0)):
                if face == "south" and part[0] in "rl" and part != "jacket": x = {4: 8, 8: 4, 0: 12, 12: 0}[x]
                put(part, x, y)
    out.resize((out.width * 5, out.height * 5), Image.NEAREST).save(path)

OUT.mkdir(parents=True, exist_ok=True)
people(); hair(); clothes(); court(); river(); sea(); hills(); road(); snow(); badges()
print(len(LAYERS), "layers")
if len(sys.argv) > 1: sheet(sys.argv[1])
