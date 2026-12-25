"""Heavy fire dragon armour: rows of iron plates laced with red cord and trimmed in brass, and its icons.

The main sheet is 64x64 and belongs to PlatedArmor.java: vanilla layout on top, loose plates from y 32 down.
"""
from pathlib import Path
from PIL import Image

ROOT = Path(__file__).resolve().parents[1] / "src/main/resources/assets/eternia_dragonkind/textures"
COLOURS = {"0": "1b1a1d", "i": "28262c", "j": "3b3840", "k": "55515a", "2": "65302d", "3": "843f36", "m": "5a4226", "n": "8a6a3a", "o": "b8955a"}
DARKER = dict(zip("kj3on", "ji2nm"))


class Sheet:
    def __init__(self, w, h):
        self.image = Image.new("RGBA", (w, h))

    def put(self, x0, y0, rows, mirror=False):
        for y, row in enumerate(rows.split()):
            for x, c in enumerate(row + row[::-1] if mirror else row):
                if c != ".":
                    self.image.putpixel((x0 + x, y0 + y), tuple(bytes.fromhex(COLOURS[c])) + (255,))

    def plates(self, x0, y0, w, h, trim=True):
        """Rows of plates: a lit upper edge, a dark lower edge, and every third row the red lacing."""
        rows = []
        for y in range(h):
            if trim and y == h - 1:
                rows.append("n" * w)
            elif y % 3 == 2:
                rows.append("".join("2" if x % 2 else "i" for x in range(w)))
            else:
                rows.append("k" * w if y % 3 == 0 else "j" * w)
        self.put(x0, y0, " ".join(rows))

    def box(self, x, y, w, h, d, trim=True):
        """Every face of a loose plate, in the usual box layout."""
        self.put(x + d, y, " ".join(["k" * w + "i" * w] * d))
        self.plates(x, y + d, 2 * (w + d), h, trim)


def main_sheet():
    s = Sheet(64, 64)
    # Helmet: top, face with a dark mask under an open eye slit, sides, back.
    s.put(8, 0, "jjkn jkkn iiin jjkn jkkn iiin jjkn jjjn", True)
    s.put(8, 8, "jkkn iiin jjjj i... i... jkkk jn00 .jkk", True)
    side = "jkkkkkkk iiiiiiii jjjjjjjj ikkkkkki i2i2i2ii jjjjjjj. iiiiii.. ........"
    s.put(0, 8, side)
    s.put(16, 8, " ".join(r[::-1] for r in side.split()))
    s.put(24, 8, "jjkk iiii jjjj ikkk 2i2i jjjj iiii ....", True)
    # Body: collar, plates, red sash with a brass knot; back; sides; shoulders.
    s.put(20, 20, "nj.. knjj kkjj jjjj 2i2i kkkk jjjj i2i2 kkkk 3333 223n jj2m", True)
    s.put(32, 20, "nnnn kkjj jjjj 2i2i kkkk jjjj i2i2 kkkk jjjj 3333 2222 jjjj", True)
    for x in (16, 28):
        s.put(x, 20, ".... .... .jj. i2i2 kkkk jjjj i2i2 kkkk jjjj 3333 2222 jjjj")
    s.put(20, 16, "n... n... n... nn..", True)
    # Sleeves under the shoulder guards.
    s.put(44, 16, "jkkj jkkj jkkj jkkj")
    for x in (40, 44, 48, 52):
        s.put(x, 20, "kkkk jjjj i2i2 kkkk jjjj nnnn")
    # Boots.
    s.put(8, 16, "iiii iiii iiii iiii")
    for x, toe in ((0, "jjjj"), (4, "nnnn"), (8, "jjjj"), (12, "jjjj")):
        s.put(x, 27, "nnnn kkkk jjjj i2i2 " + toe)
    # Loose plates: neck guard, cheeks, brim, crest, boss, shoulder guard, skirt front and side.
    s.box(0, 32, 12, 4, 1)
    s.box(26, 32, 1, 4, 8)
    s.put(0, 37, " ".join(["..." + "k" * 11 + "i" * 11] * 3 + ["n" * 28]))
    s.put(44, 32, ".oo. onmn onmn onmn onmn")
    s.put(48, 32, ".ooonnn. onononmn n3nn3nmm mnmmnmmm")
    s.box(0, 44, 1, 8, 6)
    s.box(14, 44, 8, 6, 1)
    s.box(32, 44, 1, 6, 5)
    return s.image


def leggings_sheet():
    s = Sheet(64, 32)
    for x, w in ((16, 4), (20, 8), (28, 4), (32, 8)):
        s.put(x, 28, " ".join(("3" * w, "2" * w, "j" * w, "i" * w)))
    for x in (0, 4, 8, 12):
        front = x == 4
        s.put(x, 20, "jjjj iiii jjjj i2i2 " + ("nkkn okko nkkn" if front else "kkkk jjjj i2i2") + " jjjj iiii")
    return s.image


ICONS = {
    "helmet": "o....... on...... .on..... ..on..on ...nnjon ...jkkn3 ..jkkkkn ..iiiiin .kkkkkkk .nnnnnnn ..j20000 ..kj0000 .jk2nn00 .kj.0nn2 .nn..00n ........",
    "chestplate": "........ ........ .nkk.... kkkkn... jjjjkn.. 2i2ikkjj kkkkjjjj jjjj2i2i i2i2kkkk nnnnjjjj ....3333 ...kk23n ...jjj2m ...2i2i2 ...nnnnn ........",
    "leggings": "........ ..333333 ..22222n ..jkkjj2 ..kkkji. ..jjjj.. ..2i2i.. ..kkkk.. ..nkkn.. ..okko.. ..nkkn.. ..jjjj.. ..2i2i.. ..kkkj.. ..jjji.. ........",
    "boots": "........ ........ ........ ..nnnn.. ..kkkj.. ..jjjj.. ..2i2i.. ..kkkj.. ..jjjj.. .kkkjj.. .jjjji.. nnnnmmm. ........ ........ ........ ........",
}


def icon(rows):
    s = Sheet(16, 16)
    s.put(0, 0, " ".join(r + "".join(DARKER.get(c, c) if i > 2 else c for i, c in enumerate(r[::-1])) for r in rows.split()))
    return s.image


def main():
    for part, rows in ICONS.items():
        icon(rows).save(ROOT / f"item/icons/inferno_heavy_{part}.png")
    main_sheet().save(ROOT / "entity/equipment/humanoid/dragon_armor/inferno_heavy.png")
    leggings_sheet().save(ROOT / "entity/equipment/humanoid_leggings/dragon_armor/inferno_heavy.png")


if __name__ == "__main__":
    main()
