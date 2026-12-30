"""Draws the marks on a demon's skin: seven patterns, five tiers, for wide and slim arms.

Each mark is white here and takes the colour of the demon's birth in the game (eternia.race.client.DemonMarks).
'#' is the line itself, '+' a fainter one. Arms are strips of 8 x 12 that run round the outside (4) and the front (4) of
the right arm; the left one mirrors them. The leg is its front only. Chest, back and face are the left half, 4 wide, and mirrored too.
Run from anywhere: python3 tools/generate_demon_marks.py
"""
from pathlib import Path
from PIL import Image

OUT = Path(__file__).parent.parent / "src/main/resources/assets/eternia/textures/entity/demon_marks"
LINE, FAINT, GLOW = 225, 120, 36

# name: (arm, chest, back, leg, face)
PATTERNS = {
    # Cambion: skin cracked by the fire inside.
    "cracks": ("""
....#...
....##..
.....#..
#....#..
.#..#...
.#..#...
.##.##..
..#...#.
..##..#.
...#.##.
...#.#..
..##.#..""", """
....
#...
.#..
..#.
..#.
...#
...#
..#.
..#.
.#..
....
....""", """
...#
..#.
.#..
#..#
...#
..#.
...#
...#
..#.
...#
...#
....""", """
....
....
..#.
..#.
.#..
.#..
..#.
...#
..#.
..#.
.#..
....""", """
....
....
...#
..#.
....
#...
##..
.#.."""),
    # Virtues: calm rings and long curves, like light on water.
    "grace": ("""
........
.######.
........
...##...
..#..#..
.#....#.
.#.##.#.
.#....#.
..#..#..
...##...
........
.######.""", """
....
....
..##
.#..
#..#
#.#.
#..#
.#..
..##
....
....
....""", """
...#
..#.
.#.#
#.#.
#.#.
.#.#
..#.
...#
...#
...#
...#
....""", """
....
....
.##.
#..#
#..#
.##.
....
####
....
####
....
....""", """
....
...#
..#.
...#
....
#...
.#..
...."""),
    # Sins: barbed, broken, never quite closed.
    "thorns": ("""
#......#
.#....#.
..#..#..
..#..#..
.#.##.#.
#..##..#
..#..#..
.#....#.
.##..##.
...##...
..#..#..
.#....#.""", """
#...
.#..
..#.
#..#
.#.#
..#.
...#
..##
...#
....
....
....""", """
....
#...
.#.#
..##
...#
#..#
.#.#
..##
...#
...#
...#
....""", """
....
....
#..#
.##.
....
....
#..#
.##.
....
....
#..#
.##.""", """
....
..#.
...#
..#.
....
##..
.#..
#..."""),
    # Djinn: smoke that curls as it rises.
    "smoke": ("""
........
..##....
.#..#...
.#.+..#.
..#....#
...##..#
.....##.
..#.....
.#...##.
.#+.#..#
..##...#
......#.""", """
....
.##.
#..#
#.+#
.#..
..#.
...#
.##.
#...
#.#.
.#..
....""", """
....
..#.
.#..
.#.#
..#.
....
..##
.#..
.#.#
..#.
...#
....""", """
....
.##.
#..#
#.+.
.#..
..##
...#
.##.
#...
.#..
..#.
....""", """
....
...#
..#.
....
....
.#..
#.#.
.#.."""),
    # Fae: a vine that buds and leaves where it likes.
    "vine": ("""
...#....
...#..#.
....##..
.#..#...
..##....
..#.....
.#..#...
.#...##.
..##.#..
....#...
.#.#....
..##....""", """
....
#...
.#..
.##.
...#
..#.
.#..
#...
....
....
....
....""", """
...#
...#
.#.#
..##
...#
...#
.#.#
..##
...#
...#
..#.
....""", """
....
..#.
..#.
.#..
##..
.#..
..#.
..##
..#.
.#..
....
....""", """
....
..#.
...#
....
....
#...
.#..
##.."""),
    # Devils: the small print, written on the one who offers it.
    "contract": ("""
########
........
........
##.##.#.
........
#.###.#.
........
##.#.##.
........
........
########
........""", """
....
####
....
#.##
....
##.#
....
.###
....
....
....
....""", """
####
....
#.##
....
##.#
....
#.##
....
.###
....
####
....""", """
####
....
#.##
....
##.#
....
####
....
....
....
....
....""", """
....
...#
...#
...#
....
##..
....
#..."""),
    # Diablo: the stripes of something that hunts.
    "stripes": ("""
........
##......
..###...
.....##.
........
##......
..###...
.....##.
........
##......
..###...
.....##.""", """
....
#...
.##.
....
....
#...
.##.
....
....
....
....
....""", """
....
##..
..##
....
....
##..
..##
....
....
##..
..##
....""", """
....
....
##..
..##
....
....
##..
..##
....
....
##..
..##""", """
....
..#.
...#
....
....
##..
....
##.."""),
}


def rows(art):
    return art.strip("\n").split("\n")


def put(px, x, y, mark):
    if mark != ".":
        px[(x, y)] = LINE if mark == "#" else FAINT


def strip(px, art, right, left, slim, y0_right, y0_left, skip=0):
    """right: x of the outside's first pixel; left: x just past the outside's last pixel on the mirrored limb."""
    for r, row in enumerate(rows(art)):
        if r < skip:
            continue
        for c, mark in enumerate(row):
            if slim and c == 7:
                continue   # a slim arm's front is 3 wide
            if right is not None:
                put(px, right + c, y0_right + r, mark)
            if left is not None:
                put(px, left - 1 - c, y0_left + r, mark)


def half(px, art, x, y):
    for r, row in enumerate(rows(art)):
        for c, mark in enumerate(row):
            put(px, x + c, y + r, mark)
            put(px, x + 7 - c, y + r, mark)


# Every face of the body that carries marks: a glow never runs over its edge onto another part.
def faces(slim):
    w = 3 if slim else 4
    return [(8, 8, 8, 8), (20, 20, 8, 12), (32, 20, 8, 12), (40, 20, 4 + w, 12), (36, 52, 4 + w, 12), (0, 20, 8, 12), (20, 52, 8, 12)]


def draw(parts, tier, slim):
    arm, chest, back, leg, face = parts
    px = {}
    end = 43 if slim else 44
    # I: one forearm. II: both arms. III: chest and back. IV: legs and cheeks. V: the brow, and all of it burns.
    strip(px, arm, 40, end if tier >= 2 else None, slim, 20, 52, 0 if tier >= 2 else 6)
    if tier >= 3:
        half(px, chest, 20, 20)
        half(px, back, 32, 20)
    if tier >= 4:
        strip(px, leg, 4, None, False, 20, 52)
        strip(px, leg, None, 24, False, 20, 52)
        lines = rows(face)
        half(px, "\n".join(lines if tier >= 5 else ["...."] * 4 + lines[4:]), 8, 8)
    if tier >= 5:
        for x0, y0, w, h in faces(slim):
            for x in range(x0, x0 + w):
                for y in range(y0, y0 + h):
                    near = any(px.get((x + dx, y + dy), 0) >= FAINT and x0 <= x + dx < x0 + w and y0 <= y + dy < y0 + h for dx, dy in ((1, 0), (-1, 0), (0, 1), (0, -1)))
                    if (x, y) not in px and near and not (y0 == 8 and y == 12):   # the eyes stay clear
                        px[(x, y)] = GLOW
    img = Image.new("RGBA", (64, 64), (255, 255, 255, 0))
    for at, alpha in px.items():
        img.putpixel(at, (255, 255, 255, alpha))
    return img


if __name__ == "__main__":
    OUT.mkdir(parents=True, exist_ok=True)
    for name, parts in PATTERNS.items():
        for art, (w, h) in zip(parts, ((8, 12), (4, 12), (4, 12), (4, 12), (4, 8))):
            assert len(rows(art)) == h and all(len(r) == w for r in rows(art)), (name, art)
        for tier in range(1, 6):
            for slim in (False, True):
                draw(parts, tier, slim).save(OUT / f"{name}_{tier}{'_slim' if slim else ''}.png")
