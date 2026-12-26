#!/usr/bin/env python3
"""Draws the inventory icons (16x16) of the twelve Dragonkind wing suits.

Original Eternia art. Colours come from SETS in generate_wing_suits.py, so an icon always matches the suit that is worn.
The two wings are mirrored; the tail curls to one side below them.

Letters: a A Z hide from dark to light, p P plates, 0-5 wing skin from dark to light, g G W glow, b B belly,
c C growth (spikes, moss, ice), t T crest of the tail, m M moss, . empty.

Usage: python3 tools/generate_wing_icons.py [set ...]     (needs Pillow)
"""
import sys
from PIL import Image
from generate_wing_suits import GEAR, MOSS, SETS, tone

ICONS = GEAR.parent.parent / "item/icons"

# Left wing, from its outer edge to the middle of the back. The wrist is the high point, the fingers end in points.
SKIN = """
....Z...
...ZAc..
..ZAaA..
.ZA1a1A.
.A21a11P
ZA2a111P
A22a221W
A3a22a2p
G3a33a3p
G.a3.a3B
..G4.G.."""

FEATHER = """
....Z...
...ZAZ..
..Z5AaZ.
.Z535aA.
Z5353a4P
5353534P
5353532W
5353532p
G353532p
.G5G53.B
...G5G.."""

TAIL = """
.......aA.......
.......aAa......
........aAa.....
.........aAAa.T.
..........aaAtTT
.............tT."""

# What sets each suit apart: (column, row) -> letters written from there on, on the wing or on the tail.
WINGS = {
    "inferno": {(0, 7): "G", (1, 8): "G", (3, 9): "G", (4, 8): "4", (3, 8): "4", (6, 9): "G", (6, 7): "3", (1, 7): "4", (5, 1): "G"},
    "glacial": {(0, 7): "W", (0, 8): "WG", (0, 9): "W", (1, 7): "G", (3, 9): "W", (2, 10): "WG", (5, 10): "W", (3, 8): "G5", (6, 9): "W", (1, 6): "4", (5, 1): "W", (5, 0): "G"},
    "light": {}, "tempest": {},
    "withered": {(4, 0): "C", (3, 1): "CBc", (2, 3): "A", (1, 6): "3.", (3, 8): ".4", (1, 8): "4", (0, 9): "4", (0, 8): "G", (4, 6): ".", (6, 8): "4", (3, 10): ".", (4, 7): "3", (3, 9): "4", (0, 10): "."},
    "earth": {(4, 0): "MM", (3, 1): "mMm", (5, 2): "M", (0, 7): "M", (0, 8): "Mm", (0, 9): "M", (3, 9): "M", (2, 10): "MM", (5, 10): "M", (6, 9): "M", (3, 8): "4m", (1, 6): "3", (4, 6): "3"},
    "lightning": {(2, 4): "G", (2, 5): "G", (1, 6): "GG", (1, 7): "4", (0, 7): "G", (4, 8): "4", (5, 4): "G", (5, 5): "G", (4, 6): "GG", (4, 7): "G", (3, 8): "G", (3, 9): "G", (6, 9): "G", (5, 1): "G"},
    "water": {(0, 6): "4", (0, 7): "45", (0, 8): "545", (0, 9): "5454.4", (2, 10): "55..", (4, 9): "5", (5, 10): ".", (2, 5): "G", (4, 6): "G", (3, 7): "G", (5, 8): "3G", (5, 1): ".", (6, 9): "5", (5, 7): "2", (2, 7): "3"},
    "thunder": {(4, 0): "C", (3, 1): "CCC", (3, 2): "cCc", (2, 4): "4", (3, 5): "4", (4, 5): "4", (5, 4): "4", (1, 7): "5", (3, 7): "5", (4, 7): "5", (6, 6): "5", (2, 6): "5", (0, 8): "G4", (3, 9): "4", (6, 9): "4"},
    "acid": {(2, 5): "3", (1, 6): "G2", (4, 7): "G", (3, 8): "4", (1, 9): "G", (0, 10): "G...G", (2, 10): "g", (6, 9): "G", (5, 1): "G", (0, 9): "g", (3, 9): "G"},
    "psychic": {(2, 4): "111", (1, 5): "1GGG1", (1, 6): "1G0G1", (1, 7): "1GGG1", (0, 8): "43a11a3", (0, 9): "5.a5.a5", (2, 10): "5..5", (5, 1): "G"},
    "poison": {(2, 4): "2", (2, 5): "G", (4, 6): "G", (4, 7): "3", (6, 7): "G", (3, 8): "G", (3, 9): "G", (0, 7): "G", (3, 10): "G", (6, 9): "G", (5, 1): "C"},
}
TAILS = {
    "inferno": {(9, 1): "G", (11, 3): "G", (13, 4): "gGG", (13, 5): "gG"},
    "glacial": {(14, 3): "W", (13, 4): "GWG", (14, 5): "G"},
    "light": {(12, 3): "a5G", (12, 4): "A455", (12, 5): "45.G", (13, 2): ".5"},
    "tempest": {(13, 2): "..5", (12, 3): "a45", (12, 4): "44G5", (12, 5): "a.4.", (15, 3): "5"},
    "withered": {(8, 0): "P", (9, 2): "P", (11, 3): "P", (14, 2): "C", (13, 3): ".CC", (13, 4): "cC.", (14, 5): "CC"},
    "earth": {(14, 2): "M", (13, 3): "MmM", (13, 4): "mMM", (13, 5): "mM."},
    "lightning": {(15, 2): "G", (13, 3): ".GG", (13, 4): "GG.", (13, 5): ".G."},
    "water": {(14, 2): "45", (13, 3): "44", (13, 4): "43", (13, 5): "344", (15, 5): "5"},
    "thunder": {(13, 3): "AZA", (13, 4): "GGG", (13, 5): "aAa"},
    "acid": {(13, 3): "GWG", (13, 4): "GGG", (13, 5): "ggg"},
    "psychic": {(15, 2): "G", (13, 3): ".WG", (13, 4): "GG.", (13, 5): "..."},
    "poison": {(13, 3): "45G", (13, 4): "34.", (13, 5): "..."},
}


def icon(name):
    s = SETS[name]
    wing, tail = ([list(r) for r in part.split()] for part in (FEATHER if s.web == "feather" else SKIN, TAIL))
    for rows, changes in ((wing, WINGS), (tail, TAILS)):
        for (x, y), new in changes[name].items(): rows[y][x:x + len(new)] = new
    low = (len(s.plate) == 5) * .8
    ink = {"a": tone(s.hide, 1), "A": tone(s.hide, 3), "Z": tone(s.hide, 4.6), "p": tone(s.plate, 2.6 - low), "P": tone(s.plate, 4.2 - low),
           "g": tone(s.glow, 2), "G": tone(s.glow, 3), "W": tone(s.glow, 5), "b": tone(s.belly, 2), "B": tone(s.belly, 4),
           "c": tone(s.growth, 2), "C": tone(s.growth, 4), "t": tone(s.crest, 2), "T": tone(s.crest, 4), "m": MOSS[2], "M": MOSS[3]}
    ink.update({str(i): tone(s.wing, i) for i in range(6)})
    im = Image.new("RGBA", (16, 16))
    for y, row in enumerate(tail):
        for x, ch in enumerate(row):
            if ch != ".": im.putpixel((x, y + 10), ink[ch])
    for y, row in enumerate(wing):
        assert len(row) == 8, (name, y, row)
        for x, ch in enumerate(row):
            if ch != ".":
                im.putpixel((x, y), ink[ch]); im.putpixel((15 - x, y), ink[ch])
    return im


if __name__ == "__main__":
    for name in sys.argv[1:] or SETS:
        icon(name).save(ICONS / f"{name}_wings.png")
        if name == "inferno": icon(name).save(ICONS / "dragon_wings.png")     # the oldest item, which wears the fire suit
