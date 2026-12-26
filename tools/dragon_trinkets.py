"""Icons (16x16) of the Dragonkind brooches, talismans and lenses. Colours are the weapon ramps in dragon_themes.py:
0-5 element, i-k iron, w-y leather, a-e bone, m-o brass."""
from dragon_shields import icon, tone
from dragon_themes import THEMES
from dragon_weapons import ROOT, paint

# Left halves: an ember in a claw, a sunburst, a snow crystal, leaves round a stone, a pair of wings, an eye held by bones.
BROOCHES = {
    "inferno": "........ ........ ...m.... ..mn.m.n .mn.mnno .no.n344 .nonn445 .mnn3455 ..nn34oo ..mn23o5 .mnn234o .mn.m233 ..mn.mn2 ...m..mn .......m ........",
    "light": "........ .......4 ...3...4 ..34.344 ...4344e ...34ee4 ..33ee45 .444e455 .444e455 ..33e445 ...34ee4 ...2344e ..23.234 ...2...3 .......2 ........",
    "glacial": "........ .......e ..e..3.4 ..e3.334 .e33..34 ..333.24 ....2345 .e33345e .e33345e ....2345 ..333.24 .e33..34 ..e3.334 ..e..3.4 .......e ........",
    "earth": "........ .....34. ...3454. ..34543. .345432. .3443.34 .243.345 ..3.mnno .4.mnoob .44mno5c .344mnoo ..343mnn ...2343. ....234y .......x ........",
    "tempest": "........ 4....... 55....mn 454..mno 3455.no4 .3444n45 .4.35n45 ..444nn4 ..3.34no ...44.mn ...3.4.m ......45 ......34 .......4 .......3 ........",
    "withered": "........ c......c dc....cd .dcc.cdd ..cddcdc .bcd1122 .cd12343 cdc23440 cdc23450 .cd12340 .bcd1233 ..bcdc12 .bc.bcdd bc....cd b......c ........",
}
CORD = ".y...... ..x..... ..y..... ...x.... ....y... .....xmn "
# What hangs on the cord: a fang, a sun, an icicle, a carved stone, a hoop with feathers, a small skull.
PENDANTS = {
    "inferno": "....mnoo ....nooo ....34dd ....3dde .....dde .....cde .....cde ......cd ......bd .......c",
    "light": "....3344 ...34ee4 ..34e455 ..34e45e ..34e455 ...34ee4 ...2344e ....2233 .......3 .......2",
    "glacial": ".....jkk ....jkkk ....34e5 ...344e5 ...234e5 ...2344e ....234e ....1234 .....234 ......23",
    "earth": "....jkkk ...jk34k ..jk345k ..jk34kk ..j34kkk ..j3k34k ..ij33kk ...iijjk ....34.. .....3..",
    "tempest": "....mnoo ...mo..y ...n.yy4 ...m.y45 ....mnno ..4..m.4 .454..45 .345..45 .234..34 ..3....3",
    "withered": "....cddd ...cdeee ...deeee ...d00ee ...d04ee ...cdde0 ....cddc ....c0c0 ....b0b0 ........",
}
# The lens is a dragon's eye in a ring on a handle: what the ring is made of, the handle, and what grows on the ring.
LENSES = {
    "inferno": ("mno", "wxy", {(0, 1): "d", (1, 2): "c", (12, 1): "d", (11, 2): "c"}),
    "light": ("cde", "mno", {(6, 0): "4", (0, 6): "4", (1, 1): "3", (12, 1): "3", (1, 12): "3"}),
    "glacial": ("ijk", "ijk", {(1, 2): "4", (0, 1): "e", (3, 0): "4", (2, 1): "4", (0, 4): "3"}),
    "earth": ("wxy", "wxy", {(0, 3): "4", (1, 2): "3", (2, 1): "4", (1, 3): "2", (3, 0): "5", (10, 1): "3", (11, 1): "4", (1, 10): "3"}),
    "tempest": ("mno", "wxy", {(11, 1): "5", (12, 0): "4", (12, 2): "4", (13, 1): "3", (13, 3): "3", (12, 4): "4"}),
    "withered": ("bcd", "abc", {(1, 1): "d", (0, 0): "c", (12, 1): "c", (13, 0): "b", (1, 12): "c", (0, 13): "b"}),
}


def lens(ring, handle, growth):
    grid = [["."] * 16 for _ in range(16)]
    for y in range(13):
        for x in range(13):
            dx, dy = x - 6.5 + .5, y - 6.5 + .5
            r, shine = (dx * dx + dy * dy) ** .5, -(dx + dy)
            if r > 6.2:
                continue
            if r > 4.6:
                grid[y][x] = tone(ring, 1 + (shine > 2.5) - (shine < -2.5))
            elif abs(dx) < .6 + (abs(dy) < 2) * .2 and abs(dy) < 3.6:
                grid[y][x] = "0"
            else:
                grid[y][x] = tone("012345", 3 + (r < 2.6) + (shine > 3) - (r > 3.7) - (shine < -3))
    grid[3][4] = grid[4][3] = "5"
    for i, at in enumerate(range(11, 16)):
        for dx, dy, c in ((0, 0, 1), (1, 0, 2), (0, 1, 0)):
            if at + dx < 16 and at + dy < 16 and (dx, dy) != (0, 0) or i:
                if at + dx < 16 and at + dy < 16:
                    grid[at + dy][at + dx] = tone(handle, c) if i != 1 else tone(ring, c)
    for (x, y), c in growth.items():
        grid[y][x] = c
    return ["".join(r) for r in grid]


def main():
    for element, theme in THEMES.items():
        for kind, rows in (("brooch", icon(BROOCHES[element])), ("talisman", icon(CORD + PENDANTS[element])), ("lens", lens(*LENSES[element]))):
            paint(rows, 16, theme["weapon"]).save(ROOT / f"textures/item/icons/{element}_{kind}.png")


if __name__ == "__main__":
    main()
