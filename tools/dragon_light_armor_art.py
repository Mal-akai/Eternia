"""Light dragon armour for every element in dragon_themes.py: a hooded scout in cloth, leather and linen wraps with one scaled shoulder.

The main sheet is 64x64 and belongs to PlatedArmor.java: vanilla layout on top, loose pieces from y 32 down.
"""
from pathlib import Path
from PIL import Image
from dragon_shapes import blade, box
from dragon_themes import THEMES

ROOT = Path(__file__).resolve().parents[1] / "src/main/resources/assets/eternia_dragonkind/textures"
DARKER = dict(zip("432zyxCBD", "321yxwBDx"))


class Sheet:
    def __init__(self, w, h, colours):
        self.colours = colours
        self.image = Image.new("RGBA", (w, h))

    def put(self, x0, y0, rows, mirror=False):
        for y, row in enumerate(rows.split()):
            for x, c in enumerate(row + row[::-1] if mirror else row):
                if c != ".":
                    self.image.putpixel((x0 + x, y0 + y), tuple(bytes.fromhex(self.colours[c])) + (255,))

    def cloth(self, x, y, w, h, d, hem="h"):
        """Every face of a loose cloth piece: broad upright folds and a dark hem."""
        folds = "3433212343321233432123432"
        self.put(x + d, y, " ".join([(folds * 2)[:2 * w]] * d))
        around = 2 * (w + d)
        self.put(x, y + d, " ".join([(folds * 3)[:around]] * (h - 1) + [hem * around]))


# The cape from behind. Its lower edge is torn into strips.
CAPE = """3343321333 3433321343 3433221343 3433211343 3333211333 3332211332 3432211332 3432213332 3432213432 3332213432
3322213332 3322113322 2322113322 2321.13222 2321.1322. 22.1..322. .2.1..22. .1....1...""".split()



def leaves():
    """Rows of overlapping leaves, every second row set in by half a leaf; the lowest ones hang free."""
    leaf = ("24542", "34543", "23432", "12421", "11211")
    rows = [((leaf[y % 5] * 3)[y // 5 % 2 * 2:])[:10] for y in range(18)]
    return rows[:16] + [rows[16].replace("2", "."), rows[17].replace("2", ".").replace("3", ".")]


# A clean cloak with a sun, one with a frozen hem, leaves, two swallow tails, and rags.
CAPES = {
    "inferno": CAPE,
    "light": """3343333433 3433333343 34h3hh3h43 343h44h343 3hh4554hh3 3hh4554hh3 343h44h343 34h3hh3h43 3433333343
2433223342 2332332332 2332332332 2322332232 2322332232 2322222232 2322222232 h22222222h hhhhhhhhhh""".split(),
    "glacial": CAPE[:11] + "33h2113h22 3hh21h3hh2 hhh2hhhhhh hhhhhhh.hh hh.hhh..h. .h..hh..h. ....h.....".split(),
    "earth": leaves(),
    "tempest": """3343333433 3433223343 3432112343 343h11h343 343h11h343 3432112343 3432112343 3432..2343 344h..h443
343h..h343 3432..2343 2443..3442 2343..3432 h343..343h h34....43h 1h4....4h1 .h4....4h. .h......h.""".split(),
    "withered": CAPE[:8] + "34322.1332 3432211332 332.213432 3322213.32 33.2113322 23221.2322 232..12.22 2.21.1...2 2..1...... 1.........".split(),
}
# Chest under the cloak where it is not the plain strap: a gold-edged tabard, a fur seam, crossed straps, ribs.
FRONTS = {
    "light": "2222 2xh3 2xh4 2xh3 2xh4 2xh3 2xhh 2xxx",
    "glacial": "2222 2xzh 2xyh 2xyh 2xzh 2xyh 2xyh 2wxh",
    "tempest": "C222 BC3x xBCz xyBC xyCB xCBy CBxy Bwwx",
    "withered": "2222 CBB0 010D CBB0 010D DBB0 010D wwww",
}
# Shoulder caps: three rows for the top, then the three rows of the sides.
CAPS = {
    "inferno": ("344344222222 233233222222 433433111111", "344344 233233 h.hh.h"),
    "light": ("343343222222 343343222222 343343222222", "343343 233232 hhhhhh"),
    "glacial": ("hChhCh222222 hhChhh222222 ChhhCh222222", "hChhhC ChhChh h.Ch.h"),
    "earth": ("345434111111 234323111111 454345111111", "345434 234323 .2.13."),
    "withered": ("122122000000 233233000000 122122000000", "233233 122122 CBCCBC"),
}

def main_sheet(element, colours):
    s = Sheet(64, 64, colours)
    cape = CAPES[element]
    # Hood: top, open front with a cloth over the mouth, sides, back.
    s.put(8, 0, "2334 2334 2334 2333 2334 2334 2234 1233", True)
    s.put(8, 8, "3322 32.. 3... 3... 2... 2011 3000 3100", True)
    side = "33433233 33433232 23433232 23323232 23323332 22323332 12223322 .1122222"
    s.put(0, 8, side)
    s.put(16, 8, " ".join(r[::-1] for r in side.split()))
    s.put(24, 8, "2334 2334 2334 2333 1233 1233 1223 .122", True)
    # Body: leather jerkin with a linen strap, over a cloth shirt.
    s.put(20, 20, "2222222C 2x33z2CB 2yzzyCBx 2yzyCBxw 2xyCBxyw 2xCBxyyw 2CBDyzyw 2BDxyyxw 33333333 wwwBCwww 23y22y32 1.2112.1")
    if element in FRONTS:
        s.put(20, 20, FRONTS[element], True)
    s.put(32, 20, "2yzz 2xyz 2xyy 2wxx 2yzz 2xyy 2xxy 2wxx 3333 wwww 2332 1.21", True)
    for x in (16, 28):
        s.put(x, 20, ".... .... .yy. xzyx xyyx wxxw xzyx xyyx 3333 wwww 2332 1.21")
    s.put(20, 16, "2... 2... 2... 22..", True)
    # Arms: short cloth sleeve, then linen wound round the forearm.
    s.put(44, 16, "3433 3433 2332 2332")
    for i, x in enumerate((40, 44, 48, 52)):
        s.put(x, 20, "3433 3433 2332 1221 xyyx " + ("CCCB BCCB DBBC CCBD BCCB" if i % 2 else "BCCC CCCB CBBD DBCC CCBB") + " DBBD")
    # Boots: soft leather with a linen band.
    s.put(8, 16, "wwww wwww wwww wwww")
    for x, front in ((0, 0), (4, 1), (8, 0), (12, 0)):
        s.put(x, 27, "xzyx BCCB xyyx " + ("yzzy wxxw" if front else "xyyx wwww"))
    # Loose pieces: hood hem and fold, scarf ring and tail, cape, pouch, scaled shoulder.
    s.cloth(0, 32, 10, 2, 2, "2")
    s.cloth(0, 37, 9, 8, 3)
    s.cloth(0, 51, 11, 3, 7)
    s.put(49, 32, "333333")
    s.put(48, 33, " ".join(["23432343"] * 6 + ["23432343", "h.h.h.h."]))
    s.put(27, 32, "2" * 10)
    s.put(38, 33, " ".join(cape))
    s.put(27, 33, " ".join("".join(DARKER.get(c, c) for c in r[::-1]) for r in cape))
    for x in (26, 37):
        s.put(x, 33, " ".join("2" * 13))
    s.put(48, 42, "..yyyxxx.. ..xxxwww.. xxyyyxxyyy xxyByxxyyy wwwwwwwwww")
    if element in CAPS:
        top, sides = CAPS[element]
        s.put(46, 52, " ".join([top] * 2))
        s.put(40, 58, " ".join(row * 4 for row in sides.split()))
    if element == "glacial":    # the scarf becomes a fur collar
        s.put(7, 51, " ".join(["hChhChhhChh" + "2" * 11, "hhhChhChhhC" + "2" * 11] * 4)[:22 * 7 + 6])
        s.put(0, 58, " ".join(("hChhCh" * 6, "hhChhC" * 6, "h.Ch.h" * 6)))
    if element in ("earth", "tempest"):    # leaves or feathers for the shoulders
        blade(s.put, 32, 0, "343 454 354 343 232 .3. .2." if element == "earth" else "343 454 545 454 h4h .h. .h.")
    if element == "withered":    # bone spikes
        box(s.put, 32, 11, "C C B D", "B C B D")
    return s.image


def leggings_sheet(colours):
    s = Sheet(64, 32, colours)
    for x, w in ((16, 4), (20, 8), (28, 4), (32, 8)):
        s.put(x, 29, " ".join(("w" * w, "2332" * (w // 4), "2332" * (w // 4))))
    for i, x in enumerate((0, 4, 8, 12)):
        s.put(x, 20, "2332 2332 2332 1221 " + ("CCCB DCCC BBDC CCBD" if i % 2 else "BCCC CCCD CDBB DBCC") + " xyyx")
    return s.image


ICONS = {
    "helmet": "........ .....233 ...23344 ..233443 ..334332 .2343211 .2341000 .3341000 .3331000 .3330000 .2330011 .2330100 ..231000 ..123100 ...12211 ........",
    "chestplate": "........ ....2333 .3342333 3443x222 3433yzzC 2332yzCB 1221yCBD CCB.CBDy BCD.xyyz DBC.xyyy BB..3333 ....wwBC ....2332 ....2322 ....1.21 ........",
    "leggings": "........ ..wwwwwB ..233323 ..233321 ..23332. ..2332.. ..1221.. ..CCBC.. ..BBCC.. ..CCxB.. ..xBCC.. ..CCBB.. ..2332.. ..2332.. ..1221.. ........",
    "boots": "........ ........ ........ ........ ..yzyx.. ..xyyx.. ..CCCB.. ..BCBD.. ..yzyx.. .yzzyx.. .xyyxx.. wwwwww.. ........ ........ ........ ........",
}

CHESTPLATES = {
    "light": "........ ....2333 .h332333 h3443222 3443xh33 hhhhxh34 1221xh33 CCB.xh34 BCD.xh33 DBC.xhhh BB..3333 ....wwBC ....2332 ....2332 ....hhhh ........",
    "glacial": "........ .ChChChC hChhhhhh Chhhh222 3hChxzyh 2332xyyh 1221xyzh CCB.xyyh BCD.xyyh DBC.xyzh BB..3333 ....wwBC ....2332 ....h2h2 ....h.h. ........",
    "earth": "........ ....2333 .4542333 45543222 34543zzC 1343yzCB 2131yCBD 1.1.CBDy BCD.xyyz DBC.xyyy BB..4343 ....wwBC ....3432 ....2321 ....1.1. ........",
    "tempest": "........ ....2333 .4542333 4543C222 5454BCzy 4343xBCz 5.4.xyBC 4...xCBy BCD.CBxy DBC.xyyy BB..3333 ....wwBC ....h332 ....h32. ....h... ........",
    "withered": ".C...... .BC.2333 .3BC2333 34433222 3432CBB0 2321010D 1221CBB0 CCB.010D BCD.DBB0 DBC.wwww BB..2332 ....wwBC ....2.32 ....2.2. ......1. ........",
}


def icon(rows, colours):
    s = Sheet(16, 16, colours)
    s.put(0, 0, " ".join(r + "".join(DARKER.get(c, c) if i > 2 else c for i, c in enumerate(r[::-1])) for r in rows.split()))
    return s.image


def main():
    for element, theme in THEMES.items():
        colours = theme["light"]
        for part, rows in ICONS.items():
            icon(CHESTPLATES.get(element, rows) if part == "chestplate" else rows, colours).save(ROOT / f"item/icons/{element}_light_{part}.png")
        main_sheet(element, colours).save(ROOT / f"entity/equipment/humanoid/dragon_armor/{element}_light.png")
        leggings_sheet(colours).save(ROOT / f"entity/equipment/humanoid_leggings/dragon_armor/{element}_light.png")


if __name__ == "__main__":
    main()
