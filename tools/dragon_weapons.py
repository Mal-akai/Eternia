"""Slim sculpted weapons for the Dragonkind set, with their matching 16x16 icons.

Longsword: a straight dragonbone blade with bright edges and a dark groove down the middle, a claw guard and an ember.
Shortsword: a jian, the narrow double-edged Chinese sword, with a small block guard, a disc pommel and a tassel.
Greatsword, axe, scythe and pickaxe follow the longsword (bone and iron); dagger, spear and sickle follow the jian (red scale and brass).
Each pixel row has a matching row of depth letters. Blades are kept a fraction of a unit thick on purpose.
"""
import json
import math
from pathlib import Path
from PIL import Image
from dragon_themes import THEMES

NS = "eternia_dragonkind"
ROOT = Path(__file__).resolve().parents[1] / f"src/main/resources/assets/{NS}"
# Half thickness in model units: cutting edge, blade, guard and grip.
DEPTHS = {"1": .09, "2": .2, "3": .4, "4": .55, "5": .8, "6": 1.0}
PX, CENTRE = .5, 5


class Canvas:
    """Pixels placed around a haft on the column x = 0; cutting edges face left, as on the vanilla tools."""
    def __init__(self):
        self.cells = {}

    def row(self, y, art, depth, x=None):
        x = -(len(art) // 2) if x is None else x
        for i, (c, d) in enumerate(zip(art, depth, strict=True)):
            if c != ".":
                self.cells[x + i, y] = c, d

    def haft(self, top, bottom, band, bands=(), bend=lambda y: 0):
        for y in range(top, bottom):
            self.row(y, *((band, "444") if y in bands else ("yxw", "343") if y % 3 else ("xww", "333")), bend(y) - 1)

    def arc(self, ox, oy, radius, start, end, width, colours, bright_inside=True):
        """A curved blade, `start` to `end` in degrees left of straight up, narrowing from `width` to a point."""
        for y in range(64):
            for x in range(-40, 41):
                angle = math.degrees(math.atan2(ox - x, oy - y))
                t = (angle - start) / (end - start)
                if not 0 <= t <= 1:
                    continue
                w = max(1, width * (1 - t) ** .6)
                off = (math.hypot(x - ox, y - oy) - radius) / w + .5    # 0 on the inner side, 1 on the outer
                if 0 <= off < 1:
                    edge = off if bright_inside else 1 - off
                    self.cells[x, y] = colours[min(2, int(edge * 3))], "1" if edge < .34 else "2"

    def rows(self):
        xs, ys = [x for x, _ in self.cells], [y for _, y in self.cells]
        left, right, bottom = min(xs), max(xs), max(ys)
        grid = [[self.cells.get((x, y), "..") for x in range(left, right + 1)] for y in range(bottom + 1)]
        return ["".join(c[0] for c in r) for r in grid], ["".join(c[1] for c in r) for r in grid], -left


def pad(rows):
    return [r.center(11, ".") for r in rows]


def longsword():
    art, depth = [], []
    for y in range(36):
        half = 0 if y < 2 else 1 if y < 12 else 2
        # Three tones from the tip to the hilt; the step sits lower towards the middle, like a hand-drawn gradient.
        tone = [sum(y >= at + (half - abs(i - half)) * 3 for at in (13, 26)) for i in range(2 * half + 1)]
        a = "".join(ramp[t] for ramp, t in zip({0: ["eee"], 1: ["edd", "dcb", "ccb"], 2: ["eed", "edc", "cba", "dcb", "cbb"]}[half], tone))
        d = {0: "2", 1: "121", 2: "12121"}[half]
        if 12 <= y < 17:                     # one edge widens before the other, so the taper has no hard shoulder
            a, d = a[:-1] + ".", d[:-2] + "1."
        if y in (29, 30, 31):                # a pair of small parrying hooks
            a, d = (("d.", ".b"), ("dc", "bb"), (".c", "b."))[y - 29], (("1.", ".1"), ("11", "11"), (".1", "1."))[y - 29]
            a, d = a[0] + "dcabb" + a[1], d[0] + "12121" + d[1]
            a, d = "." + a + ".", "." + d + "."
        art.append(a)
        depth.append(d)
    hilt = [("k...dcbba...i", "4...33333...3"), (".kk.jkjii.ji.", ".44.44444.44."), (".jkkk343jjii.", ".444456544444"[:12] + "."), ("...jj232ii...", "...4456544..."),
            ("....jj2ii....", "....44544....")]
    hilt = [(a[1:-1], d[1:-1]) for a, d in hilt]
    hilt[0] = ("k..dcbba..i", "4..22222..4")
    grip = [("yxw", "343") if i % 3 else ("xww", "333") for i in range(10)]
    pommel = [("kjjji", "45554"), ("j3i", "565"), ("kji", "454"), ("j", "4")]
    for a, d in hilt + grip + pommel:
        art.append(a)
        depth.append(d)
    return pad(art), pad(depth), 36 + len(hilt) + 5


def jian():
    art, depth = [], []
    for y in range(34):
        if y == 0:
            a, d = "5", "2"
        elif y == 33:
            a, d = "nonnm", "33333"
        else:
            a, d = ("5" if y < 22 else "4") + ("4" if y < 9 else "3" if y < 20 else "2") + ("4" if y < 14 else "3"), "121"
        art.append(a)
        depth.append(d)
    rows = [("onnnm", "44444"), ("onm3mnm", "4445444"), ("nmmmm", "44444"), ("onm", "444")]
    rows += [("yxw", "343") if i % 2 else ("xww", "333") for i in range(4)] + [("onm", "444")]
    rows += [("yxw", "343") if i % 2 else ("xww", "333") for i in range(4)] + [("onnnm", "44544"), ("nonmm", "55555"), ("nnm", "444")]
    for a, d in rows:
        art.append(a)
        depth.append(d)
    art, depth = pad(art), pad(depth)
    # The tassel hangs from the pommel on a short cord.
    for i, (a, d) in enumerate((("......2....", "......2...."), (".......2...", ".......2..."), (".......32..", ".......32.."),
                                (".......321.", ".......232."), (".......321.", ".......232."), (".......2.1.", ".......2.2."))):
        art.append(a)
        depth.append(d)
    return art, depth, 34 + 4 + 5


def display():
    """Upright models with the grip centre and blade line of the vanilla handheld sword, which the combat poses turn around."""
    def hand(rot, move, scale):
        return {"rotation": rot, "translation": move, "scale": [scale] * 3}
    return {"thirdperson_righthand": hand([0, -90, 10], [0, -1.9, 1.55], 1.05), "thirdperson_lefthand": hand([0, 90, -10], [0, -1.9, 1.55], 1.05),
            "firstperson_righthand": hand([0, -90, -20], [.2, -.9, -1.6], .58), "firstperson_lefthand": hand([0, 90, 20], [.2, -.9, -1.6], .58),
            "ground": hand([0, 0, -45], [-2.5, 0, 0], .5), "fixed": hand([0, 180, -45], [3.4, -3.4, 0], .62)}


def icon_longsword(along, side):
    s, m = side, abs(side)
    if along <= 1 and m <= 1:
        return "k" if s < 0 else "3" if s == 0 and along == 1 else "j" if s == 0 else "i"
    if along <= 7 and m <= 1:
        return ("y" if along % 4 < 2 else "x") if s <= 0 else "w"
    if along in (8, 9) and m <= 4:
        return "3" if s == 0 else "k" if s < -1 else "j" if s < 2 else "i"
    if along == 10 and m in (4, 6) or along == 11 and m == 5:
        return "k" if s < 0 else "i"
    if 10 <= along <= 30 and m <= (0 if along == 30 else 1):
        return {-1: "e", 0: "d" if along > 22 else "c", 1: "b"}[s]
    return "."


def icon_jian(along, side):
    s, m = side, abs(side)
    if along <= 1 and m <= 1:
        return "o" if s < 0 else "n" if s == 0 else "m"
    if along <= 7 and m <= 1:
        return "n" if along == 4 else "y" if s < 0 else "x" if s == 0 else "w"
    if along in (8, 9) and m <= 3:
        return "3" if s == 0 and along == 8 else "o" if s < -1 else "n" if s < 2 else "m"
    if 10 <= along <= 30 and m <= (0 if along == 30 else 1):
        return {-1: "5", 0: "4" if along > 24 else "3" if along > 16 else "2", 1: "3" if along > 16 else "2"}[s]
    return "."


def greatsword():
    k = Canvas()
    for y in range(36):
        tone = 0 if y < 14 else 1 if y < 26 else 2
        full = [("eedcb", "ddcbb", "dcbba")[tone][i] for i in range(5)]
        art, depth = full[0] + full[1] + full[2] + ("." if y < 9 else "3" if y < 24 else "2") + full[2] + full[3] + full[4], "1221221"
        left, right = max(0, 3 - y), max(0, min(3, 6 - y // 3))   # a slanted tip, longer on the left edge
        cells = list(zip(art, depth))
        k.row(y, *("".join(v) for v in zip(*[c if left <= i <= 6 - right and c[0] != "." else ("c", "2") if left <= i <= 6 - right else (".", ".")
                                              for i, c in enumerate(cells)])))
    for y, art, depth in ((36, "k...kjjji...i", "4...44444...4"), (37, "kk.kkj3jii.ii", "44.4445444.44"), (38, ".kkkj343jiii.", ".44445654444."),
                          (39, "...kjj2jii...", "...4445444..."), (40, "....jjjii....", "....44444....")):
        k.row(y, art, depth)
    k.haft(41, 53, "kji", (47,))
    for y, art, depth in ((53, "kjjji", "45554"), (54, "j3i", "565"), (55, "kji", "454"), (56, "j", "4")):
        k.row(y, art, depth)
    return *k.rows(), 46


def dagger():
    """Straight and double-edged, wide at the guard and narrowing to a needle point, with a dark groove."""
    k = Canvas()
    for y in range(21):
        half = 0 if y < 3 else 1 if y < 10 else 2
        k.row(y, {0: "5", 1: "543" if y < 7 else "533", 2: "54" + ("2" if y < 16 else "1") + "32"}[half], {0: "2", 1: "121", 2: "12121"}[half])
    for y, art, depth in ((20, "n.nom.m", "4.444.4"), (21, "onn3nmm", "4445444"), (22, "nnm", "444")):
        k.row(y, art, depth)
    k.haft(23, 31, "onm", (27,))
    for y, art, depth in ((31, "onnnm", "44444"), (32, "n3m", "565"), (33, "n", "4")):
        k.row(y, art, depth)
    return *k.rows(), 27


def spear():
    k = Canvas()
    for y in range(18):
        half = 0 if y < 3 else 1 if y < 7 or y > 14 else 2
        pale = y < 9
        k.row(y, {0: "5", 1: "543" if pale else "432", 2: "5" + ("434" if pale else "323") + "3"}[half], {0: "2", 1: "121", 2: "12221"}[half])
    k.row(18, "onm", "444")
    k.row(19, "onnnm", "45554")
    k.row(20, "nom", "444")
    k.haft(21, 61, "onm", (30, 48))
    for y, art, depth in ((21, "33211", "34443"), (22, "3322211", "2344432"), (23, "32.2.21", "23.4.32"), (24, "3.....1", "2.....2")):
        old = {x: k.cells.get((x, y)) for x in (-1, 0, 1)}
        k.row(y, art, depth)
        if y > 22:
            k.cells.update({(x, y): v for x, v in old.items()})
    k.row(61, "onm", "444")
    k.row(62, "n", "4")
    return *k.rows(), 40


def axe():
    k = Canvas()
    k.haft(2, 42, "kji", (18, 19, 30))
    for y in range(64):
        for reach in range(2, 13):
            dy = abs(y - 9)
            if dy <= 2 + (reach / 12) ** 1.6 * 10 and reach <= 12.4 - dy * dy / 42:
                rim = 12.4 - dy * dy / 42 - reach
                k.cells[-reach, y] = ("e", "1") if rim < 1 else ("d" if y < 12 else "c", "2") if rim < 4 else ("b", "2") if rim < 6 else ("j" if y < 10 else "i", "3")
    for i, (y, w) in enumerate(((7, 2), (8, 4), (9, 5), (10, 3))):
        k.row(y, "dcccb"[:w], "33222"[:w], 2)
    for y, art, depth in ((1, "kji", "444"), (0, "j", "3"), (5, "kjjji", "44444"), (6, "kjjji", "45554"), (7, "kj3ji", "45554"), (8, "j343i", "45654"), (9, "j333i", "45654"),
                          (10, "kj2ji", "45554"), (11, "kjjii", "45554"), (12, "jjiii", "44444"), (42, "kjjji", "44544"), (43, "kji", "444"), (44, "j", "4")):
        k.row(y, art, depth)
    return *k.rows(), 34


def scythe():
    k = Canvas()
    def bend(y):                             # an S-curve that crosses the blade's line at the head and at the main grip
        return -round(3.6 * math.sin(math.pi * (y - 42) / 32)) if y > 10 else 0

    k.haft(5, 60, "kji", (16, 26, 29), bend)
    # The second hand grip: a short peg on the back of the bow, held in an iron collar.
    for i in range(8):
        x, y = 5 + i, 28 - i // 3
        for j, (c, d) in enumerate((("k", "4"), ("j", "4"), ("i", "4")) if i in (0, 7) else (("y", "3"), ("x", "4"), ("w", "3"))):
            k.cells[x, y - 1 + j] = c, d
    k.arc(-5, 31, 25, -14, 60, 6, "ecb")
    for y, art, depth in ((2, "k", "3"), (3, "kj", "44"), (4, "kjji", "4444"), (5, "kjjji", "45554"), (6, "kj3ji", "45654"), (7, "j343i", "45654"), (8, "kj2ji", "45654"),
                          (9, "jjiii", "45554"), (10, "jji", "444"), (60, "kji", "444"), (61, "j", "4")):
        k.row(y, art, depth, -1 if y in (2, 3) else -2 if y == 4 else bend(y) - len(art) // 2)
    return *k.rows(), 42


def sickle():
    k = Canvas()
    k.arc(-8, 13, 11, -131, 82, 5, "542")
    for y, art, depth in ((21, "onm", "444"), (22, "nonnm", "45554"), (23, "on3mm", "45654"), (24, "nnm", "444")):
        k.row(y, art, depth)
    k.haft(25, 37, "onm", (31,))
    for y, art, depth in ((37, "onnnm", "44544"), (38, "nom", "555"), (39, "n", "4")):
        k.row(y, art, depth)
    return *k.rows(), 31


def pickaxe():
    k = Canvas()
    k.haft(3, 34, "kji", (15, 16, 25))
    k.arc(0, 25, 20, 4, 52, 4.5, "bce")
    k.arc(0, 25, 20, -4, -52, 4.5, "abd")
    for y, art, depth in ((1, "kji", "444"), (2, "kkjji", "44444"), (3, "kkjjiii", "4555554"), (4, "kkj3jii", "4556554"), (5, "kj343ii", "4566654"), (6, "kjj2iii", "4556554"),
                          (7, "jjjii", "45554"), (8, "jji", "444"), (34, "kjjji", "44544"), (35, "kji", "444"), (36, "j", "4")):
        k.row(y, art, depth)
    return *k.rows(), 28


def icon_haft(along, side, brass=False, band=(), start=0):
    s = side
    if start <= along <= start + 1 and abs(s) <= 1 or along in band and abs(s) <= 1:
        return ("onm" if brass else "kji")[s + 1]
    return "yxw"[s + 1] if along > start and abs(s) <= 1 and (s or along % 4) else "w" if along > start and s == 0 else "."


def icon_arc(along, side, ox, oy, radius, start, end, width, colours):
    angle = math.degrees(math.atan2(oy - side, along - ox))
    t = (angle - start) / (end - start)
    if not 0 <= t <= 1:
        return "."
    off = (math.hypot(along - ox, side - oy) - radius) / max(1.5, width * (1 - t) ** .5) + .5
    return colours[min(len(colours) - 1, int(off * len(colours)))] if 0 <= off < 1 else "."


def icon_greatsword(a, s):
    m = abs(s)
    if a >= 11 and a + m <= 30 and m <= 2:
        return {-2: "e", -1: "d", 0: "3" if a < 24 else "c", 1: "c", 2: "b"}[s]
    if a in (9, 10) and m <= 6 or a in (11, 12) and m in (6, 7):
        return "3" if s == 0 or a == 9 and m == 1 and s < 0 else "k" if s < -1 else "j" if s < 2 else "i"
    return icon_haft(a, s) if a < 9 else "."


def icon_dagger(a, s):
    m = abs(s)
    if 13 <= a <= 26 and m <= (0 if a > 24 else 1 if a > 18 else 2):
        return {-2: "5", -1: "5" if a > 18 else "4", 0: "3" if a > 18 else "1", 1: "2" if a > 18 else "3", 2: "2"}[s] if a < 25 else "5"
    if a in (11, 12) and m <= 3 or a == 13 and m == 4:
        return "3" if s == 0 and a == 12 else "o" if s < -1 else "n" if s < 2 else "m"
    return icon_haft(a, s, True, start=4) if a < 11 else "."


def icon_spear(a, s):
    m = abs(s)
    if a >= 20:
        w = 0 if a == 30 else 1 if a > 26 or a < 22 else 2
        return {-2: "5", -1: "5" if w == 1 else "4", 0: "3", 1: "2" if w == 1 else "4", 2: "2"}[s] if m <= w else "."
    if a in (18, 19) and m <= 2:
        return "o" if s < 0 else "n" if s < 1 else "m"
    if a in (15, 16, 17) and m == 2:
        return "3" if s < 0 else "1"
    return icon_haft(a, s, True)


def icon_axe(a, s):
    r = -s
    if 2 <= r <= 9 and abs(a - 21) <= 1 + r * .62 and a - s <= 30:
        return "e" if r >= 8 else "d" if r >= 6 else "b" if r == 5 else "j"
    if 2 <= s <= 5 and abs(a - 21) <= 5 - s:
        return "c" if s < 4 else "b"
    if 18 <= a <= 23 and abs(s) <= 1:
        return "3" if a in (20, 21) and s <= 0 else "k" if s < 0 else "j" if s == 0 else "i"
    return icon_haft(a, s, band=(24, 25)) if a <= 25 else "."


def icon_scythe(a, s):
    c = icon_arc(a, s, 14, -1, 11, -12, 100, 4.6, "ecb")
    if 22 <= a <= 27 and abs(s) <= 2:
        return "3" if a in (24, 25) and s in (0, -1) else "k" if s < 0 else "j" if s == 0 else "i"
    if a in (15, 16) and 3 <= s <= 6:
        return "j" if s == 6 else "y" if a == 16 else "w"
    bend = round(1.6 * math.sin(math.pi * (a - 8) / 15))
    return c if c != "." else icon_haft(a, s - bend, band=(15, 16)) if a < 22 else "."


def icon_sickle(a, s):
    c = icon_arc(a, s, 15.5, -3.6, 7.2, -140, 105, 4, "542")
    if a in (8, 9) and abs(s) <= 2:
        return "3" if s == 0 else "o" if s < 0 else "m"
    return icon_haft(a, s, True) if a < 8 else c


def icon_pickaxe(a, s):
    c = icon_arc(a, -abs(s), 13, 0, 12, 0, 84, 4.2, "bce" if s < 0 else "abd")
    if 21 <= a <= 27 and abs(s) <= 2:
        return "3" if a in (24, 25) and s in (0, -1) else "k" if s < 0 else "j" if s == 0 else "i"
    return c if c != "." else icon_haft(a, s, band=(12, 13)) if a < 21 else "."


def paint(rows, size, colours):
    sheet = Image.new("RGBA", (size, size))
    for y, row in enumerate(rows):
        for x, c in enumerate(row):
            if c != ".":
                sheet.putpixel((x, y), tuple(bytes.fromhex(colours[c])) + (255,))
    return sheet


def elements(rows, base, centre):
    """Boxes for greedy rectangles of equal depth. `base` is the model height of the bottom row's lower side."""
    h, w = len(rows), len(rows[0])
    seen, out = set(), []

    def depth(x, y):
        return DEPTHS.get(rows[y][x]) if 0 <= y < h and 0 <= x < w else None

    for y in range(h):
        for x in range(w):
            d = depth(x, y)
            if d is None or (x, y) in seen:
                continue
            x2 = x
            while depth(x2 + 1, y) == d and (x2 + 1, y) not in seen:
                x2 += 1
            y2 = y
            while all(depth(i, y2 + 1) == d and (i, y2 + 1) not in seen for i in range(x, x2 + 1)):
                y2 += 1
            seen |= {(i, j) for i in range(x, x2 + 1) for j in range(y, y2 + 1)}
            uv = {"south": (x, y, x2 + 1, y2 + 1), "north": (x2 + 1, y, x, y2 + 1), "west": (x, y, x + 1, y2 + 1),
                  "east": (x2, y, x2 + 1, y2 + 1), "up": (x, y, x2 + 1, y + 1), "down": (x, y2, x2 + 1, y2 + 1)}
            out.append({"from": [8 + (x - centre - .5) * PX, base + (h - 1 - y2) * PX, 8 - d * PX], "to": [8 + (x2 - centre + .5) * PX, base + (h - y) * PX, 8 + d * PX],
                        "faces": {side: {"uv": [v / 4 for v in box], "texture": "#0"} for side, box in uv.items()}})
    return out


def main():
    for kind, build, icon in (("longsword", longsword, icon_longsword), ("shortsword", jian, icon_jian), ("greatsword", greatsword, icon_greatsword),
                              ("dagger", dagger, icon_dagger), ("spear", spear, icon_spear), ("axe", axe, icon_axe),
                              ("scythe", scythe, icon_scythe), ("sickle", sickle, icon_sickle), ("pickaxe", pickaxe, icon_pickaxe)):
        art, depth, *centre, grip = build()
        centre = centre[0] if centre else CENTRE
        assert [[c == "." for c in r] for r in art] == [[c == "." for c in r] for r in depth], f"{kind}: colour and depth rows disagree"
        boxes = elements(depth, 8 - (len(art) - 1 - grip + .5) * PX, centre)
        for box in boxes:
            box["from"], box["to"] = ([round(v, 4) for v in box[k]] for k in ("from", "to"))
            assert -16 <= min(box["from"]) and max(box["to"]) <= 32
        for element, theme in THEMES.items():
            item, colours = f"{element}_{kind}", theme["weapon"]
            name = f"item/dragon_gear/{item}_held"
            paint(art, 64, colours).save(ROOT / f"textures/{name}.png")
            paint(["".join(icon(x + 15 - y, x - 15 + y) for x in range(16)) for y in range(16)], 16, colours).save(ROOT / f"textures/item/icons/{item}.png")
            (ROOT / f"models/{name}.json").write_text(json.dumps(
                {"textures": {"0": f"{NS}:{name}", "particle": f"{NS}:{name}"}, "display": display(), "elements": boxes}, separators=(",", ":")) + "\n")
        print(kind, len(art), "rows,", len(boxes), "boxes")


if __name__ == "__main__":
    main()
