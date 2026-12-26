"""Heavy dragon armour for every element in dragon_themes.py: rows of plates laced with cord and trimmed in metal.

The main sheet is 64x64 and belongs to PlatedArmor.java: vanilla layout on top, loose plates from y 32 down.
"""
from pathlib import Path
from PIL import Image
from dragon_shapes import blade, box, panel
from dragon_themes import THEMES

ROOT = Path(__file__).resolve().parents[1] / "src/main/resources/assets/eternia_dragonkind/textures"

class Sheet:
    def __init__(self, w, h, colours):
        self.ramps = {name: ramp.split() for name, ramp in colours.items()}
        self.image = Image.new("RGBA", (w, h))

    def dot(self, x, y, ramp, tone):
        ramp = self.ramps[ramp]
        self.image.putpixel((x, y), tuple(bytes.fromhex(ramp[max(0, min(len(ramp) - 1, tone))])) + (255,))

    def lames(self, x0, y0, w, h, light=0, trim=True, start=0, cords=True):
        """Overlapping rows of small plates. Each row has a lit lip, a body with seams between the plates and a
        laced gap in shadow, with stitches rising out of it; the whole face turns from light in the middle to shade at its sides."""
        for y in range(h):
            row, part = divmod(y + start, 4)
            for x in range(w):
                side = abs(2 * x + 1 - w) / w                       # 0 in the middle, 1 at the sides
                turn = light + (1 if side < .4 else 0 if side < .8 else -1) - (1 if y > h * .7 else 0)
                seam = (x + 2 * row) % 4 == 3
                cord = cords and (x + 2 * row) % 4 == 1
                if trim and y == h - 1:
                    self.dot(x0 + x, y0 + y, "trim", 2 + turn + (1 if x % 4 == 1 else 0))
                elif part == 0:
                    self.dot(x0 + x, y0 + y, "plate", 4 + turn - seam)
                elif part == 3:
                    self.dot(x0 + x, y0 + y, "cord", 1 + turn)
                elif cord and part == 2:
                    self.dot(x0 + x, y0 + y, "cord", 3 + turn)
                else:
                    self.dot(x0 + x, y0 + y, "plate", (3 if part == 1 else 2) + turn - seam)

    def band(self, x0, y0, w, h, ramp, tone):
        """A bar of cloth or metal, bright above and dark below, with a glint left of the middle."""
        for y in range(h):
            for x in range(w):
                self.dot(x0 + x, y0 + y, ramp, tone - y + (1 if w // 4 <= x < w // 2 else -1 if x in (0, w - 1) else 0))

    def box(self, x, y, w, h, d, light=0, start=0):
        """Every face of a loose plate, in the usual box layout: outer faces lit, ends in shade."""
        self.band(x + d, y, w, d, "plate", 4)
        self.band(x + d + w, y, w, d, "plate", 1)
        for at, width, tone in ((x, d, light), (x + d, w, light), (x + d + w, d, light - 1), (x + 2 * d + w, w, light)):
            self.lames(at, y + d, width, h, tone if width > 1 else tone - 1, start=start)

    def paint(self, x0, y0, rows, mirror=False):
        """Hand-placed pixels: 0-5 plate, a-f cord, A-F trim, # the darkest shade."""
        for y, row in enumerate(rows.split()):
            for x, c in enumerate(row + row[::-1] if mirror else row):
                if c == "#":
                    self.dot(x0 + x, y0 + y, "dark", 0)
                elif c != ".":
                    ramp = "plate" if c.isdigit() else "cord" if c.islower() else "trim"
                    self.dot(x0 + x, y0 + y, ramp, int(c) if c.isdigit() else ord(c.lower()) - 97)

    def cut(self, x0, y0, rows, mirror=False):
        """Clears the pixels marked with a dash."""
        for y, row in enumerate(rows.split()):
            for x, c in enumerate(row + row[::-1] if mirror else row):
                if c == "-":
                    self.image.putpixel((x0 + x, y0 + y), (0, 0, 0, 0))


# Shoulder and skirt pieces of every element but fire, painted where the vanilla sheet keeps its hat layer:
# a feather or slab, a skirt panel, the front and side of the shoulder cap, a hanging or standing spike, and a chest emblem.
PIECES = {
    "light": ("343 454 4E4 5E4 4E4 3E3 .E.", "DEFED cdedc cdFdc cFFFc cdFdc cdedc EEFEE", "45554 DEFED 34543 23432", "4554 DEED 3443 2332", "D E E F",
              "3..E 34.F 3DEE 34EF 3DEF 34.E 3..E"),
    "glacial": ("454 343 454 343 .5. .4. .3.", "34543 45554 3E5E3 34543 .343. .232. ..2..", "E5F5E 45554 34543 23432", "5E5E 4554 3443 2332", "D E E F",
                "...E ..DE .DEF ..EF ..DE ...D ...."),
    "earth": ("ded cd4 343 454 343 232 121", "DEDCD 34543 45454 34343 23d32 dcbcd .c.b.", "dedcd 4d5c4 34443 23332", "edcd 4d54 3443 2332", "C D D E",
              ".edc ..ed d..e ed.c .edd ..cd ...c"),
    "tempest": ("cdc 454 545 454 343 545 .4.", "34543 45E54 34E43 45E54 34E43 .3E3. ..E..", "45454 DEFED 34343 23232", "4545 DEED 3434 2323", "C D E F",
                "E... DE.. .DE. ..DE E..D DE.. .DEE"),
    "withered": ("232 343 232 C2C 121 .2. ..1", "CDEDC 23432 1D3D1 23232 12.21 .2.1. .1...", "EFFFE E#F#E DE#ED CDCDC", "EFEE DEED CDDC BCCB", "C D E F",
                 "...E DEDE ...D EDED ...D DEDE ...C"),
}


def main_sheet(element, colours):
    s = Sheet(64, 64, colours)
    if element in PIECES:
        feather, skirt, front, side, spike, _ = PIECES[element]
        blade(s.paint, 32, 0, feather)
        panel(s.paint, 40, 0, skirt)
        box(s.paint, 40, 8, front, side)
        box(s.paint, 32, 11, spike, spike)
        box(s.paint, 52, 0, "5F 45 5F 34 23", "F5 54 45 34 23")
    # Helmet bowl: ribbed plates running to a trimmed ridge; the mask sits under an open eye slit.
    s.paint(8, 0, "123D 234E 134E 234F 235E 134E 234D 123C", True)
    s.paint(8, 8, "234E 123D 0123 1... 1... 2344 3C## 123c", True)
    side = "23434543 12323432 01212321 23434543 bcbdcdcb 1232343. 012232.. ........"
    s.paint(0, 8, side)
    s.paint(16, 8, " ".join(r[::-1] for r in side.split()))
    s.paint(24, 8, "2345 1234 0123 2345 bcdc 1234 0112 ....", True)
    # Body: laced plates under a trimmed collar, with a folded sash tied in a knot of trim.
    s.lames(20, 20, 8, 12, start=0, trim=False)
    s.lames(32, 20, 8, 12, start=0, trim=False)
    for x in (16, 28):
        s.lames(x, 20, 4, 12, light=-1, start=0, trim=False)
        s.cut(x, 20, "---- ---- -..-")
    s.cut(20, 20, "..-- ...-", True)
    s.paint(20, 20, "CE.. .CD. ..CD", True)
    s.paint(32, 20, "BCDE", True)
    for x, w in ((16, 4), (20, 8), (28, 4), (32, 8)):
        s.paint(x, 29, ("edce" * 2)[:w] + " " + ("dcbd" * 2)[:w])
    s.paint(20, 29, "edcE cbbF .2bC", True)
    if element in PIECES:
        s.paint(20, 22, PIECES[element][5], True)
    s.paint(20, 16, "D... C... D... CDCC", True)
    # Sleeves under the shoulder guards.
    s.paint(44, 16, "3454 2343 3454 2343")
    for x, tone in ((40, 0), (44, 0), (48, -1), (52, 0)):
        s.lames(x, 20, 4, 6, tone)
    # Boots: sole, then shin plates over a gold-tipped toe.
    s.paint(8, 16, "0110 0110 0110 0000")
    for x, tone in ((0, 0), (4, 1), (8, -1), (12, 0)):
        s.lames(x, 27, 4, 5, tone, trim=x == 4, start=0)
        s.band(x, 27, 4, 1, "trim", 3)
    # Loose plates: neck guard, cheeks, brim, crest, boss, shoulder guard, skirt front and side.
    s.box(0, 32, 12, 4, 1)
    s.box(26, 32, 1, 4, 8)
    s.band(3, 37, 11, 3, "plate", 5)
    s.band(14, 37, 11, 3, "plate", 1)
    s.paint(0, 40, "BCB" + "CDEFEDCDEDC" + "BCB" + "CDEDCDEDCDC")
    s.paint(44, 32, ".FE. FEDB EDCB DDCB DCBA")
    s.paint(48, 32, ".DEDCBC. CEFDDCBB DEeDCdCB BCDBBCBA")
    # The plume of the light element: upright feathers, dark at the root and ragged at the back.
    feathers = "EDFECDEBFDCEDBFECDBE"
    s.paint(52, 40, " ".join("EFFEDDCC"[i % 8] + "FEEDDCBB"[i % 8] for i in range(8)))
    for y in range(5):
        s.paint(44, 48 + y, "".join(max("A", chr(ord(c) - y // 2)) for c in feathers))
    s.box(0, 44, 1, 8, 6, light=1)
    s.box(14, 44, 8, 6, 1, light=1)
    s.box(32, 44, 1, 6, 5)
    return s.image


def leggings_sheet(colours):
    s = Sheet(64, 32, colours)
    for x, w in ((16, 4), (20, 8), (28, 4), (32, 8)):
        s.paint(x, 28, " ".join(((r * 2)[:w] for r in ("eddc", "cbcb", "2332", "1221"))))
    for x, tone in ((0, 0), (4, 0), (8, -1), (12, 0)):
        s.lames(x, 20, 4, 9, tone, trim=False)
    s.paint(4, 24, "CDDB DFEC BDCB")
    return s.image


# Left halves in the letters of Sheet.paint; the light comes from the upper left, so the right half drops a tone.
ICONS = {
    "helmet": "E....... FD...... .EC..... ..DC..CE ...DC3DF ...344dE ..2454E3 ..12343D .4445444 .CDEDCDE ..2##### ..3a#### .34b2D## .23.2CD# .DC...1C ........",
    "chestplate": "........ .344.... 4554D... 3443CE.. cdcd2DE. 45542344 23432233 dcbdcdcb 45443454 DEDC2343 ....edcd ....dcbE ...344CF ...2332D ...cdcdc ...DEDCD",
    "leggings": "........ ..eddcdc ..cbcbbE ..3442CF ..4543.. ..2332.. ..dcdb.. ..4543.. ..DEDC.. ..EFEC.. ..CDCB.. ..3432.. ..dcbc.. ..3431.. ..2321.. ........",
    "boots": "........ ........ ........ ..DEDC.. ..4543.. ..2332.. ..dcdb.. ..4543.. ..2332.. .34543.. .23432.. DEDCCBB. ........ ........ ........ ........",
}
# Helmets with something else than horns: a plume and sun rays, a ridge of ice, ram's horns, swept feathers, a crown of bone.
HELMETS = {element: " ".join(top.split() + ICONS["helmet"].split()[5:]) for element, top in {
    "light": ".......F ...E...F ....E..E .....DCE ....33DF",
    "glacial": ".......F .....E.F ...E.DDE ...D.CDE ....33DF",
    "earth": "........ .DEE.... DE.DE... E..DC.CE ED.DC3DF",
    "tempest": "F....... EF...... .EEF.... E.DEE.CE .EDDC3DF",
    "withered": ".....F.F ...F.E.E ...E.EDE ...DEDCE ...DC3DF",
}.items()}
CHESTPLATES = {
    "light": "4....... 54.4.... 45454... 3445DE.. 2344CDE. CDDC2344 4554223E 344.d3EF .3..34EF ....234E ....edcd ....dDEE ...34DEF ...23DEE ...cdDED ....CDEF",
    "glacial": ".F...... EF.F.... EE4EF... 45544E.. 34432DE. DCED2344 E.E2234E D..D34EF ...34454 ....2345 ....edcd ....dcbE ...344CF ...233.D ...D3..C ....D...",
    "earth": ".4554... .3443... 455544.. 34444DE. 23332CD. dccd2344 44542dc3 3443dc34 2332c3d4 ....2343 ....edcd ....dcbE ...3443D ...4554C ...3443D ...dcdcC",
    "tempest": "........ .454.... 45543... 3445DE.. 4534CDE. 5454234D 44343D4E 35.4343D 4..3434E ....4343 ....edcd ....dcbE ...45454 ...34543 ...4.4.4 ...3...3",
    "withered": ".E....E. .DE..E.. .DFEED.. EEFFEE.. E##E##D. DFE#EE23 .DEDED1E .C.C.EFE ..2.21DE ...2EFEE ....edcd ....dcbE ...34D21 ...23E32 ...2.D.2 .....C.1",
}
SHADE = {c: chr(ord(c) - 1) for c in "12345bcdefBCDEF"}


def icon(rows, colours):
    s = Sheet(16, 16, colours)
    s.paint(0, 0, " ".join(r + "".join(SHADE.get(c, c) if i > 0 else c for i, c in enumerate(r[::-1])) for r in rows.split()))
    return s.image


def main():
    for element, theme in THEMES.items():
        colours = theme["heavy"]
        for part, rows in ICONS.items():
            icon({"helmet": HELMETS, "chestplate": CHESTPLATES}.get(part, {}).get(element, rows), colours).save(ROOT / f"item/icons/{element}_heavy_{part}.png")
        main_sheet(element, colours).save(ROOT / f"entity/equipment/humanoid/dragon_armor/{element}_heavy.png")
        leggings_sheet(colours).save(ROOT / f"entity/equipment/humanoid_leggings/dragon_armor/{element}_heavy.png")


if __name__ == "__main__":
    main()
