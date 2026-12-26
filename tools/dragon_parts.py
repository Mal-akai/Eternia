"""Icons (16x16) of what a dragon leaves behind: scale, claw, eye, heart and blood, for all twelve elements.

They share the colours and shell markings of the eggs in dragon_eggs.py, so a fire scale is cracked rock and an earth scale is mossy bark.
"""
import math
from PIL import Image
from dragon_eggs import BONE, NAMES, NESTS, ROOT, colours, mark, noise, shell, tone

GLASS = "4a5878 8496b4 c4d2e4 ffffff".split()
# Claws: the colours of the talon, whether its point shines, and whether it drips.
CLAWS = {
    "inferno": ("hide", True, False), "glacial": ("glow", False, False), "light": ("belly", False, False), "withered": ("bone", False, False),
    "tempest": ("belly", False, False), "earth": ("bone", False, False), "lightning": ("hide", True, False), "water": ("belly", True, False),
    "thunder": ("belly", True, False), "acid": ("bone", True, True), "psychic": ("glow", False, False), "poison": ("wing", True, True),
}
# What grows out of the top of a heart, seven pixels wide: digits are glow, letters a-g hide, A-E bone, p-u wing.
CROWNS = {
    "inferno": "...4... .4.54.. .54354. .3.2.3.", "glacial": "...5... .5.54.5 .54434. ..3.3..", "light": "4..5..4 .4.5.4. ..444.. ...3...",
    "withered": "D.....D C.D.D.C .CC.CB. ..B.B..", "tempest": "....55. ..544.. .54.45. ..3.3..", "earth": ".44.... 4334.4. ..C.44. ..CC...",
    "lightning": "....5.. ...54.. ..554.. ...4...", "water": "5.4..5. .4.4.4. .3434.. ..3.3..", "thunder": "..fgf.. .fgggf. eeffgfe .d.4.d.",
    "acid": "..4.... .454.5. ..4.454 ..3..4.", "psychic": "...5... ..545.. .3.4.3. ..3.3..", "poison": "s..5..s .s.4.s. ..rsr.. ..q.q..",
}


def ramps_of(element):
    return {**colours(element), "bone": BONE}


def spread(ramp, light):
    """Light 0 to 6 on a ramp of any length."""
    return light * (len(ramp) - 1) / 6


def marked(element, x, y, ramps, base, light):
    """Skin of another colour with the element's own markings on it."""
    found = mark(element, x, y)
    if found and found[0] != "hide":
        return tone(ramps[found[0]], (light - 3.3) * .6 + 1.5 + found[1])
    return tone(ramps[base], spread(ramps[base], light + (found[1] * .7 if found else 0)))


def outline(im, colour):
    """Darkens the lower and right rim of the shape."""
    solid = {(x, y) for x in range(16) for y in range(16) if im.getpixel((x, y))[3]}
    for x, y in solid:
        if (x + 1, y) not in solid or (x, y + 1) not in solid:
            im.putpixel((x, y), colour)


# Half widths of a scale from its root down.
SCALE = (0, 2, 3, 4, 5, 6, 7, 7, 7, 7, 7, 6, 6, 5, 3, 0)


def scale(element):
    """One broad plate: narrow at the root, a keel down the middle, and a thick rounded edge that catches the light."""
    ramps, im = ramps_of(element), Image.new("RGBA", (16, 16))
    inside = lambda x, y: 0 <= y < 16 and abs(x - 7.5) < SCALE[y]
    for y in range(16):
        for x in range(16):
            if not inside(x, y):
                continue
            c = shell(element, x, y, ramps)
            if not all(inside(x + i, y + j) for i, j in ((0, 1), (1, 0), (-1, 0))):
                c = tone(ramps["hide"], 5.4 - (x - 2) * .3 if y > 5 else 1.5 - (x > 7))
            elif y > 6 and not all(inside(x + i, y + j) for i, j in ((0, 2), (1, 1), (-1, 1), (2, 0), (-2, 0))):
                c = tone(ramps["hide"], 1 - (x > 8))
            elif x == 7 and 2 < y < 12:
                c = tuple(min(255, int(v * 1.15 + 24)) for v in c[:3]) + (255,)
            elif x == 8 and 2 < y < 12:
                c = tuple(int(v * .78) for v in c[:3]) + (255,)
            im.putpixel((x, y), c)
    return im


# A talon growing out of its knuckle, lit from the left. Letters are knuckle, digits talon, both from dark to light.
CLAW = """........dddc.... .......eeddcb... ......eeddccba.. ......eddcccba.. .....edddccbba.. .....4d4dc3cba.. ....5544333221.. ....554433321...
...554433221.... ...55443321..... ...5443321...... ...544321....... ...54432........ ....5432........ .....543........ ......54........""".split()


def claw(element):
    ramps, im = ramps_of(element), Image.new("RGBA", (16, 16))
    material, shine, drips = CLAWS[element]
    for y, row in enumerate(CLAW):
        for x, c in enumerate(row):
            if c == ".":
                continue
            if c.isalpha():
                pixel = marked(element, x - 2, y + 4, ramps, "hide", "abcde".index(c) * 1.1 + .6)
            elif shine and y > 11 - (x % 2):
                pixel = tone(ramps["glow"], int(c) - .8 + (y - 12) * .5)
            else:
                pixel = tone(ramps[material], spread(ramps[material], int(c) * 1.2 - (y == 6) * .9))
            im.putpixel((x, y), pixel)
    if drips:
        for place, step in (((10, 13), 4), ((10, 14), 3), ((11, 14), 2), ((9, 10), 3), ((9, 11), 2)):
            im.putpixel(place, tone(ramps["glow"], step))
    return im


def eye(element):
    """A slit eye between two scaled lids; what sits on the lids tells the element's kind."""
    ramps, im = ramps_of(element), Image.new("RGBA", (16, 16))
    kind = NESTS[element][0]
    for x in range(16):
        out = abs(x - 7.5)
        lid, ball = 6.6 * math.sqrt(max(0, 1 - (out / 8.3) ** 2)), 4.6 * math.sqrt(max(0, 1 - (out / 6.9) ** 2))
        for y in range(16):
            up = abs(y - 8)
            if up > lid:
                continue
            r = math.hypot(x - 7.5, y - 8)
            if up > ball or out > 6.8:
                c = marked(element, x, y + (0 if y < 8 else 2), ramps, "hide", 4.4 - x * .16 - (y > 8) * 1.3)
            elif abs(x - 7.5) < (1 if up < 3 else .6) and up < 4.2:
                c = tone(ramps["hide"], 0)
            elif r < 4.7:
                c = tone(ramps["glow"], 3 + (r < 2.4) - (r > 3.8) * 1.3 - (x + y - 15) * .17)
            else:
                c = tone(ramps["glow"], .2 - (y > 8))
            if up <= ball and up > ball - 1 and y < 8 and r >= 1:      # shadow of the upper lid
                c = tuple(int(v * .6) for v in c[:3]) + (255,)
            im.putpixel((x, y), c)
    im.putpixel((5, 6), (255, 255, 255, 255))
    im.putpixel((6, 6), tone(ramps["glow"], 5))
    growth = {"spike": (((2, 2), 3), ((1, 1), 4), ((13, 2), 2), ((14, 1), 3), ((7, 0), 4), ((8, 1), 3)),
              "twig": (((3, 1), 3), ((5, 0), 4), ((10, 0), 3), ((12, 1), 2), ((1, 3), 3), ((14, 3), 2)),
              "puff": (((1, 4), 4), ((2, 3), 4), ((0, 6), 3), ((14, 4), 3), ((13, 3), 3), ((15, 6), 2))}[kind]
    nest = NESTS[element][1].split()
    for place, step in growth:
        im.putpixel(place, tone(nest, step - 1))
    return im


def heart(element):
    """A heart with the element's markings as veins, and what the element grows on top."""
    ramps, im = ramps_of(element), Image.new("RGBA", (16, 16))
    for y in range(3, 16):
        for x in range(1, 15):
            lobe = math.hypot(abs(x - 7.5) - 3, y - 6.6) < 3.7
            if not lobe and not (y > 6 and abs(x - 7.5) < (15.6 - y) * .84):
                continue
            light = 3.4 - (x - 7.5) * .24 - (y - 8) * .24 + noise(x // 2, y // 2) * .3 + (1.5 if math.hypot(x - 4.5, y - 6) < 1.3 else 0)
            im.putpixel((x, y), marked(element, x, y, ramps, "wing", light))
    outline(im, tone(ramps["wing"], 0))
    for y, row in enumerate(CROWNS[element].split()):
        for x, c in enumerate(row):
            if c != ".":
                name, step = ("glow", int(c)) if c.isdigit() else ("bone", ord(c) - 65) if c.isupper() else ("hide", ord(c) - 97) if c < "h" else ("wing", ord(c) - 112)
                im.putpixel((4 + x + (x > 3), y), tone(ramps[name], step - (x > 4)))
                if x == 3:
                    im.putpixel((8, y), tone(ramps[name], step - 1))
    return im


# Half outlines of the three flasks, from the neck down: round, faceted and tall.
FLASKS = {"puff": (2, 2, 3, 5, 6, 7, 7, 7, 7, 6, 5), "spike": (2, 2, 4, 5, 6, 7, 6, 5, 4, 3, 2), "twig": (2, 2, 4, 5, 5, 5, 5, 5, 5, 5, 4)}


def blood(element):
    """A stoppered flask of blood that glows in the element's colours."""
    ramps, im = ramps_of(element), Image.new("RGBA", (16, 16))
    halves = FLASKS[NESTS[element][0]]
    for i, w in enumerate(halves):
        y = 5 + i
        for x in range(8 - w, 8 + w):
            rim = x in (8 - w, 7 + w) or i == len(halves) - 1 or i > 1 and abs(x - 7.5) > (halves + (0,))[i + 1]
            if rim:
                c = tone(GLASS, 2 - (x > 7) - (i > 7))
            elif i < 4:
                c = tone(GLASS, 1.2 if x < 8 else .6) if i < 3 or (x + int(noise(x, 1) > 0)) % 3 else tone(ramps["glow"], 4)
            else:
                swirl = math.sin(x * .9 + y * 1.3 + len(element)) > .55
                c = tone(ramps["glow"], 1.9 - (x - 7.5) * .16 - (i - 6) * .22 + swirl * .9 + (i == 4) * 1.6)
                if noise(x, y, 11) > .92:
                    c = tone(ramps["glow"], 5)
            im.putpixel((x, y), c)
    im.putpixel((8 - halves[5] + 2, 9), tone(GLASS, 3))
    im.putpixel((8 - halves[5] + 2, 10), tone(GLASS, 3))
    for x in range(5, 11):          # a cord round the neck, a bone stopper above it
        im.putpixel((x, 4), tone(ramps["wing"], 4 - (x - 5) * .5))
    for y in range(1, 4):
        for x in range(6, 10):
            im.putpixel((x, y), tone(BONE, 4 - (x - 6) * .7 - (y == 3)))
    im.putpixel((11, 5), tone(ramps["wing"], 3))
    im.putpixel((12, 6), tone(ramps["wing"], 2))
    return im


def main():
    for element in NAMES:
        for draw in (scale, claw, eye, heart, blood):
            draw(element).save(ROOT / f"textures/item/icons/{element}_{draw.__name__}.png")


if __name__ == "__main__":
    main()
