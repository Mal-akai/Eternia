"""Slim sculpted swords for the Dragonkind set, with their matching 16x16 icons.

Longsword: a straight dragonbone blade with bright edges and a dark groove down the middle, a claw guard and an ember.
Shortsword: a jian, the narrow double-edged Chinese sword, with a small block guard, a disc pommel and a tassel.
Each pixel row has a matching row of depth letters. Blades are kept a fraction of a unit thick on purpose.
"""
import json
from pathlib import Path
from PIL import Image
from dragon_weapon_models import elements

NS = "eternia_dragonkind"
ROOT = Path(__file__).resolve().parents[1] / f"src/main/resources/assets/{NS}"
COLOURS = {"i": "222025", "j": "36333a", "k": "4e4a50",               # iron
           "w": "35271d", "x": "4d3827", "y": "64492f",               # leather
           "a": "5f5449", "b": "7a6e60", "c": "968a76", "d": "b3a78f", "e": "d3c8ae",  # dragonbone
           "0": "331a1b", "1": "4b2324", "2": "65302d", "3": "843f36", "4": "a55a47", "5": "cb8a68",  # fire scale
           "m": "5a4226", "n": "8a6a3a", "o": "b8955a"}               # old brass
# Half thickness in model units: cutting edge, blade, guard and grip.
DEPTHS = {"1": .09, "2": .2, "3": .4, "4": .55, "5": .8, "6": 1.0}
PX, CENTRE = .5, 5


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


def paint(rows, size):
    sheet = Image.new("RGBA", (size, size))
    for y, row in enumerate(rows):
        for x, c in enumerate(row):
            if c != ".":
                sheet.putpixel((x, y), tuple(bytes.fromhex(COLOURS[c])) + (255,))
    return sheet


def main():
    for item, build, icon in (("inferno_longsword", longsword, icon_longsword), ("inferno_shortsword", jian, icon_jian)):
        art, depth, grip = build()
        assert [[c == "." for c in r] for r in art] == [[c == "." for c in r] for r in depth], f"{item}: colour and depth rows disagree"
        name = f"item/dragon_gear/{item}_held"
        paint(art, 64).save(ROOT / f"textures/{name}.png")
        paint(["".join(icon(x + 15 - y, x - 15 + y) for x in range(16)) for y in range(16)], 16).save(ROOT / f"textures/item/icons/{item}.png")
        boxes = elements(depth, 8 - (len(art) - 1 - grip + .5) * PX, CENTRE, PX, DEPTHS)
        for box in boxes:
            box["from"], box["to"] = ([round(v, 4) for v in box[k]] for k in ("from", "to"))
            assert -16 <= min(box["from"]) and max(box["to"]) <= 32
        (ROOT / f"models/{name}.json").write_text(json.dumps(
            {"textures": {"0": f"{NS}:{name}", "particle": f"{NS}:{name}"}, "display": display(), "elements": boxes}, separators=(",", ":")) + "\n")
        print(item, len(art), "rows,", len(boxes), "boxes")


if __name__ == "__main__":
    main()
