"""Dragon-scale armour: 16x16 icons and the worn sheets for every element in dragon_themes.py.

Overlapping chevron plates of scale with dragon bone (or the element's own accent) as the only accent. The raised spikes and horns are
drawn by BoneSpikes.java from the strip at x 56-63, y 16-25 of the main sheet, which vanilla armour leaves unused.
"""
from pathlib import Path
from PIL import Image
from dragon_shapes import blade, box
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

# Every element but fire has its own shoulders and chest: a sun, cut crystal, vines on bark, feathers, ribs.
CHESTPLATES = {
    "light": "C....... BC.C.... .BCB.... 34BCB200 34432100 2332133B .12344BC ..2334CC ..2334BC ...2344B ...BB344 ....CBBB ....33CC ....2333 ......2B ........",
    "glacial": ".C...... .CB.C... C45CB... B4543200 34432100 23321234 .1234345 ..233454 ..234543 ...45432 ...35431 ...25432 ....5432 ....3543 ......35 ........",
    "earth": "........ .3443... 34554... 44543200 33432100 11321234 .11.3143 ..134314 ..341143 ...34314 ...44311 ...34341 ....4343 ....3414 ......11 ........",
    "tempest": "........ .3443... 4554B... 35443200 4533B100 543213B3 35.2343B 4..34343 ...43434 ...34343 ...43434 ...34343 ....4343 ....3434 ......43 ........",
    "withered": ".CB..... CB...... BB43.... 34432100 23321000 .221210B ..1BCCBC ..21110B ..1BCCBC ...1110B ...BCBBC ...2110B ....BBBC ....2210 ......21 ........",
}
# The worn chest: left halves of the front and back, then the sleeve and the front of the leg.
CHESTS = {
    "inferno": ("31.. 342. 3443 2344 1234 4113 3441 2344 1123 3411 .233 ..21", "3222 3333 2344 2334 1123 3311 2333 1223 3112 2331 .222 ..11",
                "4554 3443 2332 4334 1221 .11.", "3443 4554 2332 3443 1BB1 BCCB 2BB2 3443 .22."),
    "light": ("31.. 342. 344C 3B4B 34BC 3BCC 34BC 3B4B 233C 1233 .1BB ..1C", "3222 3333 2344 23B4 234B 23BC 234B 23B4 2334 1223 .111 ..1B",
              "4554 4444 3443 1BB1 BCCB .BB.", "3443 4554 3443 1BB1 BCCB 1BB1 3443 2332 .BB."),
    "glacial": ("41.. 543. 4543 3454 2345 1235 1234 2123 3212 4321 .432 ..43", "4322 3432 2343 1234 2123 3212 4321 3432 2343 1234 .123 ..12",
                "5432 4321 3215 2154 1543 .43.", "4532 5321 3213 2134 1345 3454 4543 2432 .32."),
    "earth": ("42.. 341. 4343 4243 3143 1142 4311 4341 3243 3142 .142 ..11", "3433 4342 3243 3143 1142 4311 3431 3243 4243 3142 .142 ..11",
              "4343 4243 1243 4113 3431 .11.", "3434 4243 3243 1143 4311 3441 4343 3243 .11."),
    "tempest": ("B2.. 3B3. 43B4 343B 1433 4143 3414 2341 4234 3423 .342 ..34", "3433 4343 3434 2343 4234 3423 4342 3434 2343 4234 .423 ..42",
                "3553 4334 5445 3553 4334 .44.", "3443 4554 3443 4334 5445 3443 4334 5445 .33."),
    "withered": ("31.. 321. BCB1 021B CBBC 021B BCBC 021B BBBC 010B .22B ..21", "322B 332C 121B BB1C 021B CBBC 011B BCBC 021B BB1C .21B ..1B",
                 "3443 2332 BCCB 1221 CBBC .11.", "2332 3443 1221 2BB2 BCCB B11B 1BB1 2332 .11."),
}

PLATES = {"light": "3B3 4C4 5C4 4C3 .C.", "earth": "3B3 1B1 1B1 1B1 .1.", "tempest": "345 454 345 B3B .B."}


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


def main_sheet(element, colours):
    s = Sheet(colours)
    front, back, sleeve, _ = CHESTS[element]
    # Chest: front, back, sides and shoulders, then the arms.
    s.put(20, 20, front, True)
    s.put(32, 20, back, True)
    for x in (16, 28):
        s.put(x, 20, ".... .... .22. 2332 1221 2112 3223 2332 1221 2112 .22. ....")
    s.put(20, 16, "3... 3... 3... 32..", True)
    s.put(44, 16, "3443 4554 4554 3443")
    s.put(44, 20, sleeve)
    s.put(40, 20, "3443 3443 2332 3443 1221 .11." if element == "inferno" else sleeve)
    s.put(48, 20, "3443 2332 1221 2332 .11. ....")
    s.put(52, 20, "3443 2332 2332 3223 1111 .11.")
    s.put(56, 16, "..CB.... ..BB.... CCCBBBBB CCBBBBBB CBBBBBBB BBBBBBBB")
    s.put(56, 22, ".CB..CB. CCBCCCBC CCBBCCBB BCBBBCBB")
    # Shoulder pieces, in the corners beside the top of the helmet: a feather or leaf, and a shard.
    if element in PLATES:
        blade(s.put, 24, 0, PLATES[element])
    if element == "glacial":
        box(s.put, 0, 0, "55 45 54 34 23", "54 43 34 23 12")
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


def leggings_sheet(element, colours):
    s = Sheet(colours)
    s.put(20, 29, "2233 111B 334B", True)
    s.put(32, 29, "2233 1111 3343", True)
    for x in (16, 28):
        s.put(x, 29, "2332 1111 3443")
    s.put(0, 20, "2344 3443 1221 2343 3443 1221 3443 2332 .11.")
    s.put(4, 20, CHESTS[element][3])
    s.put(8, 20, "2332 3443 1221 2332 3443 1221 2332 .11.")
    s.put(12, 20, "2332 3443 1221 2332 3443 1221 2332 .11.")
    return s.image


def main():
    for element, theme in THEMES.items():
        colours = theme["armor"]
        for part, rows in ICONS.items():
            icon(HELMETS.get(element, rows) if part == "helmet" else rows, colours).save(ROOT / f"item/icons/{element}_{part}.png")
        (icon(CHESTPLATES[element], colours) if element in CHESTPLATES else icon(CHESTPLATE, colours, CHESTPLATE_SHADE)).save(ROOT / f"item/icons/{element}_chestplate.png")
        main_sheet(element, colours).save(ROOT / f"entity/equipment/humanoid/dragon_armor/{element}.png")
        leggings_sheet(element, colours).save(ROOT / f"entity/equipment/humanoid_leggings/dragon_armor/{element}.png")


if __name__ == "__main__":
    main()
