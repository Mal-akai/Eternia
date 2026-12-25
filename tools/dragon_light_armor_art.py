"""Light fire dragon armour: a hooded scout in dark red cloth, leather and linen wraps with one scaled shoulder.

The main sheet is 64x64 and belongs to PlatedArmor.java: vanilla layout on top, loose pieces from y 32 down.
"""
from pathlib import Path
from PIL import Image

ROOT = Path(__file__).resolve().parents[1] / "src/main/resources/assets/eternia_dragonkind/textures"
COLOURS = {"0": "1e1516", "1": "331a1b", "2": "4b2324", "3": "65302d", "4": "7f423a",
           "w": "35271d", "x": "4d3827", "y": "64492f", "B": "857862", "C": "a99b80"}
DARKER = dict(zip("432yxCB", "321xwBy"))


class Sheet:
    def __init__(self, w, h):
        self.image = Image.new("RGBA", (w, h))

    def put(self, x0, y0, rows, mirror=False):
        for y, row in enumerate(rows.split()):
            for x, c in enumerate(row + row[::-1] if mirror else row):
                if c != ".":
                    self.image.putpixel((x0 + x, y0 + y), tuple(bytes.fromhex(COLOURS[c])) + (255,))

    def cloth(self, x, y, w, h, d, hem="1"):
        """Every face of a loose cloth piece: broad upright folds and a dark hem."""
        folds = "3433212343321233432123432"
        self.put(x + d, y, " ".join([(folds * 2)[:2 * w]] * d))
        around = 2 * (w + d)
        self.put(x, y + d, " ".join([(folds * 3)[:around]] * (h - 1) + [hem * around]))


# The cape from behind. Its lower edge is torn into strips.
CAPE = """3343321333 3433321343 3433221343 3433211343 3333211333 3332211332 3432211332 3432213332 3432213432 3332213432
3322213332 3322113322 2322113322 2321.13222 2321.1322. 22.1..322. .2.1..22. .1....1...""".split()


def main_sheet():
    s = Sheet(64, 64)
    # Hood: top, open front with a cloth over the mouth, sides, back.
    s.put(8, 0, "2334 2334 2334 2333 2334 2334 2234 1233", True)
    s.put(8, 8, "3322 32.. 3... 3... 2... 2011 3000 3100", True)
    side = "33433233 33433232 23433232 23323232 23323332 22323332 12223322 .1122222"
    s.put(0, 8, side)
    s.put(16, 8, " ".join(r[::-1] for r in side.split()))
    s.put(24, 8, "2334 2334 2334 2333 1233 1233 1223 .122", True)
    # Body: leather jerkin with a linen strap, over a dark red shirt.
    s.put(20, 20, "2222222C 2x33y2CB 2xyyyCBx 2xyyCBxw 2xyCBxxw 2xCBxyxw 2CBxyyxw 2Bxxyyxw 33333333 wwwBCwww 23y22y32 1.2112.1")
    s.put(32, 20, "2xyy 2xyy 2xyy 2xxy 2xyy 2xyy 2xxy 2wxx 3333 wwww 2332 1.21", True)
    for x in (16, 28):
        s.put(x, 20, ".... .... .xx. xyyx xyyx xxxx xyyx xyyx 3333 wwww 2332 1.21")
    s.put(20, 16, "2... 2... 2... 22..", True)
    # Arms: short cloth sleeve, then linen wound round the forearm.
    s.put(44, 16, "3433 3433 2332 2332")
    for i, x in enumerate((40, 44, 48, 52)):
        s.put(x, 20, "3433 3433 2332 1221 xyyx " + ("CCBB BCCC xBBC CBBx BCCB" if i % 2 else "BBCC CCCB CBBx xBCC CCBB") + " BBBB")
    # Boots: soft leather with a linen band.
    s.put(8, 16, "wwww wwww wwww wwww")
    for x, front in ((0, 0), (4, 1), (8, 0), (12, 0)):
        s.put(x, 27, "xyyx CCBC xyyx " + ("yyyy wwww" if front else "xxyx wwww"))
    # Loose pieces: hood hem and fold, scarf ring and tail, cape, pouch, scaled shoulder.
    s.cloth(0, 32, 10, 2, 2, "2")
    s.cloth(0, 37, 9, 8, 3)
    s.cloth(0, 51, 11, 3, 7)
    s.put(49, 32, "333333")
    s.put(48, 33, " ".join(["23432343"] * 6 + ["23432343", "1.1.1.1."]))
    s.put(27, 32, "2" * 10)
    s.put(38, 33, " ".join(CAPE))
    s.put(27, 33, " ".join("".join(DARKER.get(c, c) for c in r[::-1]) for r in CAPE))
    for x in (26, 37):
        s.put(x, 33, " ".join("2" * 13))
    s.put(48, 42, "..yyyxxx.. ..xxxwww.. xxyyyxxyyy xxyByxxyyy wwwwwwwwww")
    s.put(46, 52, " ".join(("344344222222", "233233222222", "433433111111") * 2))
    s.put(40, 58, " ".join(("344344" * 4, "233233" * 4, "1.11.1" * 4)))
    return s.image


def leggings_sheet():
    s = Sheet(64, 32)
    for x, w in ((16, 4), (20, 8), (28, 4), (32, 8)):
        s.put(x, 29, " ".join(("w" * w, "2332" * (w // 4), "2332" * (w // 4))))
    for i, x in enumerate((0, 4, 8, 12)):
        s.put(x, 20, "2332 2332 2332 1221 " + ("CCBB xCCC BBxC CBBx" if i % 2 else "BBCC CCCx CxBB xBBC") + " xyyx")
    return s.image


ICONS = {
    "helmet": "........ .....233 ...23344 ..233443 ..334332 .2343211 .2341000 .3341000 .3331000 .3330000 .2330011 .2330100 ..231000 ..123100 ...12211 ........",
    "chestplate": "........ ....2333 .3342333 3443x222 3433xyyC 2332xyCB 1221yCBx CCB.CBxy BCC.xxyy CBC.xyyy BB..3333 ....wwBC ....2332 ....2322 ....1.21 ........",
    "leggings": "........ ..wwwwwB ..233323 ..233321 ..23332. ..2332.. ..1221.. ..CCBC.. ..BBCC.. ..CCxB.. ..xBCC.. ..CCBB.. ..2332.. ..2332.. ..1221.. ........",
    "boots": "........ ........ ........ ........ ..xyyx.. ..xyyx.. ..CCBC.. ..BCCB.. ..xyyx.. .xyyyx.. .xyyxx.. wwwwww.. ........ ........ ........ ........",
}


def icon(rows):
    s = Sheet(16, 16)
    s.put(0, 0, " ".join(r + "".join(DARKER.get(c, c) if i > 2 else c for i, c in enumerate(r[::-1])) for r in rows.split()))
    return s.image


def main():
    for part, rows in ICONS.items():
        icon(rows).save(ROOT / f"item/icons/inferno_light_{part}.png")
    main_sheet().save(ROOT / "entity/equipment/humanoid/dragon_armor/inferno_light.png")
    leggings_sheet().save(ROOT / "entity/equipment/humanoid_leggings/dragon_armor/inferno_light.png")


if __name__ == "__main__":
    main()
