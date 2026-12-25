"""The dragonbone sword as a sculpted held model, in the palette of its own 16x16 icon.

A bevelled blade of dragon bone with barbed edges, an iron guard of swept claws and a plain leather grip.
One row string per pixel row; the thickness comes from a matching row of depth letters.
"""
import json
from pathlib import Path
from PIL import Image
from dragon_weapon_models import elements

NS = "eternia_dragonkind"
ROOT = Path(__file__).resolve().parents[1] / f"src/main/resources/assets/{NS}"
COLOURS = {"i": "222025", "j": "36333a", "k": "4e4a50", "w": "35271d", "x": "4d3827",
           "b": "5a4f46", "c": "7e7264", "d": "a19480", "e": "c0b49e"}
# Half thickness in model units, thin at the edge and thick along the spine.
DEPTHS = {"1": .22, "2": .45, "3": .7, "4": .95, "5": 1.25}
PX, CENTRE, GRIP_ROW = .64, 6, 31

# Half width of the blade on every row from the tip down, and the rows where a pair of hooked barbs starts.
BLADE = [0, 0, 1, 1, 1, 1, 1, 2, 2, 2, 2, 2, 2, 2, 2, 2, 2, 2, 2, 2, 2, 2, 2, 1]
BARBS = (6, 14)


def blade():
    art, depth = [], []
    for y, half in enumerate(BLADE):
        a, d = "", ""
        for s in range(-6, 7):
            m = abs(s)
            # A barb is a hook: its point rises clear of the edge and its root joins it two rows lower.
            barb = any((y - r, m - 2) in ((0, 2), (1, 2), (1, 1), (2, 1), (2, 2), (3, 1)) for r in BARBS)
            if m > half and not barb:
                a += "."
                d += "."
                continue
            if s == 0:
                a += "e"
            elif s < 0:
                a += "d" if m == 1 or barb and m == 4 else "c"
            else:
                a += "c" if m == 1 else "b"
            d += "4" if m == 0 else "3" if m == 1 and half > 1 else "2" if m <= 2 else "1"
        art.append(a)
        depth.append(d)
    # Two old cracks across the spine, so the bone does not read as steel.
    for y, x, c in ((11, 6, "c"), (11, 7, "b"), (19, 5, "c"), (19, 6, "c")):
        art[y] = art[y][:x] + c + art[y][x + 1:]
    return art, depth


def sword():
    art, depth = blade()
    art += ["k...jkjji...i", "kk..jkkji..ii", ".kkkjkjjiiii.", "..kkjjjiiii..", "....ijjii...."]
    depth += ["2...33333...2", "22..34543..22", ".233345433332"[:12] + ".", "..333454333..", "....23332...."]
    for i in range(6):
        art.append(".....xxw....." if i % 3 else ".....wwi.....")
        depth.append(".....343....." if i % 3 else ".....232.....")
    art += ["....kjjji....", "....jkjii....", ".....jii....."]
    depth += ["....24442....", "....24442....", ".....232....."]
    return art, depth


def display():
    """An upright model posed exactly as the vanilla handheld sprite sits in the fist."""
    def hand(rot, move, scale):
        return {"rotation": rot, "translation": move, "scale": [scale] * 3}
    return {"thirdperson_righthand": hand([0, -90, 10], [0, -1, .75], 1.05), "thirdperson_lefthand": hand([0, 90, -10], [0, -1, .75], 1.05),
            "firstperson_righthand": hand([0, -90, -20], [.4, -.6, -1.2], .72), "firstperson_lefthand": hand([0, 90, 20], [.4, -.6, -1.2], .72),
            "ground": hand([0, 0, -45], [-2.5, 0, 0], .5), "fixed": hand([0, 180, -45], [3.4, -3.4, 0], .62)}


def main():
    art, depth = sword()
    assert [[c == "." for c in r] for r in art] == [[c == "." for c in r] for r in depth], "colour and depth rows disagree"
    sheet = Image.new("RGBA", (64, 64))
    for y, row in enumerate(art):
        for x, c in enumerate(row):
            if c != ".":
                sheet.putpixel((x, y), tuple(bytes.fromhex(COLOURS[c])) + (255,))
    name = "item/dragon_gear/inferno_longsword_held"
    sheet.save(ROOT / f"textures/{name}.png")
    base = 8 - (len(art) - 1 - GRIP_ROW + .5) * PX
    boxes = elements(depth, base, CENTRE, PX, DEPTHS)
    for box in boxes:
        box["from"], box["to"] = ([round(v, 4) for v in box[k]] for k in ("from", "to"))
        assert -16 <= min(box["from"]) and max(box["to"]) <= 32
    (ROOT / f"models/{name}.json").write_text(json.dumps(
        {"textures": {"0": f"{NS}:{name}", "particle": f"{NS}:{name}"}, "display": display(), "elements": boxes}, separators=(",", ":")) + "\n")
    print(len(art), "rows,", len(boxes), "boxes")


if __name__ == "__main__":
    main()
