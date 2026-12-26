"""Dragon-scale armour: 16x16 icons and the worn sheets for every element in dragon_themes.py.

Overlapping chevron plates of scale with dragon bone (or the element's own accent) as the only accent. The raised spikes and horns are
drawn by BoneSpikes.java from the strip at x 56-63, y 16-25 of the main sheet, which vanilla armour leaves unused.
"""
from pathlib import Path
from PIL import Image
from dragon_themes import THEMES

ROOT = Path(__file__).resolve().parents[1] / "src/main/resources/assets/eternia_dragonkind/textures"
DARKER = dict(zip("54321C", "43211B"))

# Left halves; the right half is mirrored and its outer side falls into shade.
ICONS = {
    "helmet": "C....... CB...... .CB..333 .BCB3444 ..BB3445 ...33454 ...23444 ...12334 ...32223 ...42003 ...43004 ...34003 ...2340. ....234. .....21. ........",
    "leggings": "........ ..23333C ..12222B ..344332 ..455431 ..34432. ..2332.. ..3443.. ..1BB1.. ..BCCB.. ..2BB2.. ..3443.. ..2332.. ..3442.. ..1221.. ........",
    "boots": "........ ........ ........ ..3443.. ..2332.. ..4553.. ..3443.. ..2332.. .34543.. .45443.. 3443322. C2C2111. ........ ........ ........ ........",
}
# Helmets with something else than fire's horns: the first rows are the element's, the rest is shared.
HELMETS = {element: " ".join(top.split() + ICONS["helmet"].split()[5:]) for element, top in {
    "glacial": ".......C ....C..C ..C.B333 ..CB3444 ...B3445",
    "earth": "C..C.... CC.C.... .CCB.333 ..CB3444 ...B3445",
    "tempest": "C....... CC...... BCC..333 .BCC3444 CBBB3445",
    "withered": "C....... CB...... .CB..333 ..CB3444 CB.B3445",
}.items()}
HELMETS["light"] = ".......C .C..CCCC ..CCB333 ..CB3444 .CB.3445 .CB33454 CCB23444 .CB12334 .CB32223 ..B42003 ...43004 ...34003 ...2340. ....234. .....21. ........"
CHESTPLATE = "........ .C...... 3B543... 45543200 34432100 23321233 .1234443 ..233444 ..211334 ...44113 ...34431 ...21344 ....2113 ....3421 ......21 ........"
CHESTPLATE_SHADE = [(13,2,"3"),(12,2,"4"),(14,3,"4"),(13,3,"4"),(15,3,"3"),(12,4,"3"),(12,6,"2"),(11,6,"3"),(12,7,"2"),(12,9,"3"),(11,9,"3"),(12,10,"2"),(11,10,"3"),(10,13,"2")]


def dot(im, x, y, c, colours):
    if c != ".":
        im.putpixel((x, y), tuple(bytes.fromhex(colours[c])) + (255,))


def icon(rows, colours, shade=None):
    im = Image.new("RGBA", (16, 16))
    for y, half in enumerate(rows.split()):
        for x, c in enumerate(half + half[::-1]):
            dot(im, x, y, DARKER.get(c, c) if shade is None and x >= 11 else c, colours)
    for x, y, c in shade or ():
        dot(im, x, y, c, colours)
    return im


class Sheet:
    def __init__(self, colours):
        self.colours = colours
        self.image = Image.new("RGBA", (64, 32))

    def put(self, x0, y0, rows, mirror=False):
        for y, row in enumerate(rows.split()):
            for x, c in enumerate(row + row[::-1] if mirror else row):
                dot(self.image, x0 + x, y0 + y, c, self.colours)


def main_sheet(colours):
    s = Sheet(colours)
    # Chest: front, back, sides and shoulders, then the arms.
    s.put(20, 20, "31.. 342. 3443 2344 1234 4113 3441 2344 1123 3411 .233 ..21", True)
    s.put(32, 20, "3222 3333 2344 2334 1123 3311 2333 1223 3112 2331 .222 ..11", True)
    for x in (16, 28):
        s.put(x, 20, ".... .... .22. 2332 1221 2112 3223 2332 1221 2112 .22. ....")
    s.put(20, 16, "3... 3... 3... 32..", True)
    s.put(44, 16, "3443 4554 4554 3443")
    s.put(44, 20, "4554 3443 2332 4334 1221 .11.")
    s.put(40, 20, "3443 3443 2332 3443 1221 .11.")
    s.put(48, 20, "3443 2332 1221 2332 .11. ....")
    s.put(52, 20, "3443 2332 2332 3223 1111 .11.")
    s.put(56, 16, "..CB.... ..BB.... CCCBBBBB CCBBBBBB CBBBBBBB BBBBBBBB")
    s.put(56, 22, ".CB..CB. CCBCCCBC CCBBCCBB BCBBBCBB")
    # Helmet: top, front, both sides and back. The face stays open under a nose guard.
    s.put(8, 0, "2333 2344 1223 2334 2344 1223 2334 2333", True)
    s.put(8, 8, "3344 2344 1233 21.4 32.3 43.. 342. .31.", True)
    side = "33333333 34433443 23322332 12211221 33443344 23322333 .1122332 ...11221"
    s.put(0, 8, side)
    s.put(16, 8, " ".join(r[::-1] for r in side.split()))
    s.put(24, 8, "3333 3444 2344 1233 3112 3441 2334 .122", True)
    # Boots: outer, front with bone claws, inner and back.
    s.put(8, 16, "1111 1111 1111 1111")
    s.put(0, 27, ".33. 3443 2332 1234 1122")
    s.put(4, 27, "3443 4554 3443 2332 C2C2")
    s.put(8, 27, ".33. 2332 1221 2332 1111")
    s.put(12, 27, "2332 3443 2332 1221 1111")
    return s.image


def leggings_sheet(colours):
    s = Sheet(colours)
    s.put(20, 29, "2233 111B 334B", True)
    s.put(32, 29, "2233 1111 3343", True)
    for x in (16, 28):
        s.put(x, 29, "2332 1111 3443")
    s.put(0, 20, "2344 3443 1221 2343 3443 1221 3443 2332 .11.")
    s.put(4, 20, "3443 4554 2332 3443 1BB1 BCCB 2BB2 3443 .22.")
    s.put(8, 20, "2332 3443 1221 2332 3443 1221 2332 .11.")
    s.put(12, 20, "2332 3443 1221 2332 3443 1221 2332 .11.")
    return s.image


def main():
    for element, theme in THEMES.items():
        colours = theme["armor"]
        for part, rows in ICONS.items():
            icon(HELMETS.get(element, rows) if part == "helmet" else rows, colours).save(ROOT / f"item/icons/{element}_{part}.png")
        icon(CHESTPLATE, colours, CHESTPLATE_SHADE).save(ROOT / f"item/icons/{element}_chestplate.png")
        main_sheet(colours).save(ROOT / f"entity/equipment/humanoid/dragon_armor/{element}.png")
        leggings_sheet(colours).save(ROOT / f"entity/equipment/humanoid_leggings/dragon_armor/{element}.png")


if __name__ == "__main__":
    main()
