"""Dragon shields: for every element its own silhouette, as a raised held model and a 16x16 icon.

A held shield is a grid of 20x24 pixels, one model unit each. Its outline is a list of half widths, the rim follows the outline by
itself, and a small function fills the face. Every material has its own thickness, and the face curves back towards its sides.
Colours are the weapon ramps in dragon_themes.py: 0-5 element, i-k iron, w-y leather, a-e bone, m-o brass.
"""
import json
import math
from PIL import Image
from dragon_themes import THEMES
from dragon_weapons import NS, ROOT, paint

W, H = 20, 24
RAMPS = ("012345", "ijk", "wxy", "abcde", "mno")
RAISED = {**dict.fromkeys("012345", 1.0), **dict.fromkeys("ijk", .8), **dict.fromkeys("wxy", 1.0), **dict.fromkeys("abcde", 1.7), **dict.fromkeys("mno", 1.5)}


def tone(ramp, value):
    return ramp[max(0, min(len(ramp) - 1, round(value)))]


def lit(c, steps):
    """The same material, `steps` lighter or darker."""
    ramp = next(r for r in RAMPS if c in r)
    return tone(ramp, ramp.index(c) + steps)


def cells(widths, face, rim):
    """Pixels of a mirrored outline: the rim outside, a dark line inside it, then `face(x, y)` with x 0.5 to 9.5 from the middle."""
    out = {}
    inside = lambda x, y: 0 <= y < H and abs(x) < widths[y]
    for y in range(H):
        for i in range(W):
            x = i - 9.5
            if not inside(x, y):
                continue
            edge = min((max(abs(a), abs(b)) for a in range(-2, 3) for b in range(-2, 3) if not inside(x + a, y + b)), default=3)
            c = rim[1] if edge == 1 else rim[0] if edge == 2 and rim[0] != "." else face(x, y)
            out[i, y] = c
    return out


def stamp(grid, rows, y0, x0=None):
    """Left half of an emblem, mirrored. Its right side falls into shade."""
    for y, row in enumerate(rows.split()):
        for i, c in enumerate(row):
            if c != ".":
                x = 10 - len(row) + i
                grid[x, y0 + y] = c
                grid[W - 1 - x, y0 + y] = lit(c, -1)


def scales(x, y):
    row, part = divmod(y, 3)
    seam = (int(x + 20) + 2 * (row % 2)) % 4
    return tone("012345", 3 + (part == 0) - (part == 2) - (seam == 3) + (1 if x < -2 else -1 if x > 4 else 0) - (y > 16))


def fire():
    """A horned war shield of overlapping scales with a flame of ember in a brass claw."""
    grid = cells([0, 0, 0, 8, 9, 9, 9, 9, 9, 9, 9, 9, 8, 8, 8, 7, 7, 6, 5, 4, 3, 2, 1, 0], scales, "in")
    stamp(grid, "c......... dc........ edc....... .edc...... .cde......", 0)
    stamp(grid, "....n ...no .n.no .nno4 no4o5 no455 no555 no555 .no55 ..noo", 6)
    return grid


def light():
    """A round sun: an ivory ring with golden rays and a golden face."""
    def face(x, y):
        r, a = math.hypot(x, y - 11.5), math.atan2(y - 11.5, x)
        side = (1 if x + y - 11.5 < -3 else -1 if x + y - 11.5 > 5 else 0)
        if r > 5.6:
            return tone("abcde", 3 + side - (math.cos(a * 8) > .8))
        return tone("012345", (5 if r < 2.2 else 3.4 if math.cos(a * 8) > 0 else 2) + side * .8)
    grid = cells([math.sqrt(max(0, 72 - (y - 11.5) ** 2)) for y in range(H)], face, ".n")
    for y in range(H):
        for i in range(W):
            x, dy = i - 9.5, y - 11.5
            r, a = math.hypot(x, dy), math.degrees(math.atan2(dy, x)) % 45
            if (i, y) not in grid and r < 12.2 and min(a, 45 - a) < 26 - r * 1.9 + (r < 9.6) * 9:
                grid[i, y] = tone("012345", 4 - (r > 10.6) - (x + dy > 5))
    return grid


def glacial():
    """A cut crystal kite with shards standing on its shoulders."""
    def face(x, y):
        up, left = y < 10, x < 0
        near = abs(x) + abs(y - 10) * .62
        if near < 3.4:
            return "5" if left and up else "4"
        ridge = abs(abs(x) - abs(y - 10) * .55) < .6
        return tone("012345", {(1, 1): 4, (1, 0): 3, (0, 1): 3, (0, 0): 2}[up, left] + ridge * 1.2 + (abs(x) < 1) - (near > 9))
    grid = cells([0, 0, 0, 1, 3, 5, 7, 8, 9, 9, 9, 8, 8, 7, 7, 6, 6, 5, 4, 4, 3, 2, 2, 1], face, ".k")
    stamp(grid, ".........e ........ee ........de .d.....dec .ed....... ..ed...... e.cd...... ce........ .dc.......", 0)
    return grid


def earth():
    """A slice of an old trunk: bark outside, year rings within, moss over the top and a knot of brass."""
    def face(x, y):
        r = math.hypot(x * 1.04, y - 12) + .5 * math.sin(math.atan2(y - 12, x) * 5)
        side = x + y - 12 < -3
        if y < 7 + 2.2 * math.sin(x * 1.9) - abs(x) * .15:
            return tone("012345", 2.6 + math.sin(x * 2.3 + y * 2) + side)
        return "y" if int(r) % 3 == 0 or side and int(r) % 3 == 1 else "x" if int(r) % 3 == 1 else "w"
    grid = cells([math.sqrt(max(0, 100 - (y - 12) ** 2)) + (.5 * math.sin(y * 2.2) if 2 < y < 22 else 0) for y in range(H)], face, ".x")
    for (x, y), c in list(grid.items()):
        if c == "x" and y < 6:
            grid[x, y] = tone("012345", 2 + (x < 9) + (x * 3 + y) % 2)
    stamp(grid, ".mm mno nob noc .mn", 10)
    stamp(grid, "3......... 43........ .2........ .32....... .2........", 13)
    return grid


def tempest():
    """Long feathers laid over each other, fanning out from a brass brow."""
    def face(x, y):
        along = y - abs(x) * .75 + 20                       # rows of vanes hanging in a V
        row, part = divmod(along, 4)
        seam = (abs(x) + row * 1.5) % 3 < 1
        return tone("012345", 3.3 + (part < 1) - (part >= 3) * 1.4 - seam * .8 + (x < 0) * .5 - (x > 5) * .7)
    grid = cells([0, 0, 4, 7, 9, 10, 10, 10, 10, 10, 9, 9, 9, 8, 8, 7, 7, 6, 6, 5, 4, 3, 2, 1], face, ".4")
    for y, drop in ((11, 9), (14, 8), (17, 7), (20, 5)):      # feather tips stand out of the lower edge
        for side in (-1, 1):
            for k in range(3):
                x = int(9.5 + side * (drop + .5 - k * .4)); grid.setdefault((x, y + k), tone("012345", 4 - k + (side < 0)))
    stamp(grid, "......mn.o ....mnno.. ..mnoon.nn .mno..nno5 .n.....no5 ........no .........n", 1)
    return grid


def withered():
    """A coffin of black iron plates held by ribs, with a skull that watches."""
    def face(x, y):
        return tone("012345", 1.5 + (x < -3) + (y % 5 == 0) - (x > 4) * .8) if (y // 5) % 2 or abs(x) < 3 else tone("ijk", 1 + (x < 0) - (y % 5 == 4))
    grid = cells([0, 0, 5, 7, 8, 9, 9, 9, 8, 8, 8, 7, 7, 7, 6, 6, 5, 5, 4, 4, 3, 2, 2, 1], face, ".i")
    stamp(grid, "d......... cd..d..... .cd.cd...e ..cddcccde .bcc..bbcd", 0)
    stamp(grid, "..ddee .cdeee .deeee .d00ee .d004e .cd0de ..cdd0 ...cde ...c0d ...b0c", 5)
    stamp(grid, "cdcb..... ..bccdcb. ......... .cdcb.... ...bccdd. ......... ...cdcb.. ......ccd", 14)
    return grid


# The left halves of the inventory icons; the right half is mirrored and falls into shade.
ICONS = {
    "inferno": "d....... ed...... .dc.nnnn ..cnoooo ..n34445 ..n4434o ..n343o5 ..n44no5 ..n334no ..mn343n ..mn4343 ...mn334 ....mn23 .....mn2 ......mn .......m",
    "light": ".......4 ..4..34. ..4334ee ...3eddd ..3ed344 .43de454 .3ed4544 43ed4455 .3ed4455 .3cd4544 .43cd454 ..3cd344 ...3ccdd ..43c3cc ..4..c3. .......3",
    "glacial": ".......e .e....ed .de...e4 ..dekk44 .ek44455 .ck34545 ..k34555 ..k33455 ..k43445 ..jk3344 ...k2434 ...jk234 ....k323 ....jk32 .....jk2 .......k",
    "earth": "....4434 ..344345 .3443243 .4y3yy3y 34xywwxy 3yxwxyyx xywxywwx xywxywno xywxywno xywxywwx .yxwxyyx .3yxwwxx .43wyyxx ..3xwwyy ....xxww ........",
    "tempest": "....n..o ...nnnoo ..n44no5 .n4534no .n54345n .4534534 .4543453 .3453453 .3.45345 .4.34534 ..3.4534 ..4.3453 ....4.45 .....3.4 .......3 .......2",
    "withered": "d..d.... cd.cd..d .cddcccd ..i1ccdd ..i2deee ..i1deee ..i2d00e ..i1d00d ..iccde0 ..ib.cdd ..i1cc0c ...ib1c. ...i1bcd ....i12c .....i1b .......i",
}
SHADE = {c: lit(c, -1) for ramp in RAMPS for c in ramp}


def icon(half):
    rows = [r + "".join(SHADE.get(c, c) if i > 0 else c for i, c in enumerate(r[::-1])) for r in half.split()]
    assert len(rows) == 16 and all(len(r) == 16 for r in rows), [len(r) for r in rows]
    return rows


def boxes(grid):
    """Greedy boxes of equal thickness. Front pixels lie at u 0-20 of a 64 pixel sheet, the back at u 24-44."""
    def front(x, y):
        c = grid.get((x, y))
        if c is None:
            return None
        out = abs(x - 9.5)
        return round(RAISED[c] - (.7 if out > 8 else .35 if out > 5.5 else 0), 2)
    seen, out = set(), []
    for y in range(H):
        for x in range(W):
            d = front(x, y)
            if d is None or (x, y) in seen:
                continue
            x2, y2 = x, y
            while front(x2 + 1, y) == d and (x2 + 1, y) not in seen:
                x2 += 1
            while all(front(i, y2 + 1) == d and (i, y2 + 1) not in seen for i in range(x, x2 + 1)):
                y2 += 1
            seen |= {(i, j) for i in range(x, x2 + 1) for j in range(y, y2 + 1)}
            uv = {"north": (x, y, x2 + 1, y2 + 1), "south": (x2 + 25, y, x + 24, y2 + 1), "east": (x, y, x + 1, y2 + 1),
                  "west": (x2, y, x2 + 1, y2 + 1), "up": (x, y, x2 + 1, y + 1), "down": (x, y2, x2 + 1, y2 + 1)}
            out.append({"from": [17 - x2, 23 - y2, 8 - d], "to": [18 - x, 24 - y, 8.4],
                        "faces": {side: {"uv": [v / 4 for v in at], "texture": "#0"} for side, at in uv.items()}})
    # The grip behind it, wrapped in leather.
    for x0, y0, x1, y1, z in ((6.5, 9, 9.5, 15, 10.4), (6.5, 14, 9.5, 15, 9.9), (6.5, 9, 9.5, 10, 9.9)):
        out.append({"from": [x0, y0, 8.4 if z < 10 else 9.6], "to": [x1, y1, z], "faces": {side: {"uv": [12, 0, 12.75, 1.5], "texture": "#0"} for side in ("north", "south", "east", "west", "up", "down")}})
    return out


def display(up):
    """How it is held. The game mirrors the left hand itself, so both hands share one entry and the face always points away."""
    third = ([45, 25, 0], [-2, 3, -1]) if up else ([0, -90, 0], [0, .5, .75])
    first = ([0, 8, 0], [-3.5, .5, -1], .6) if up else ([0, -90, 12], [1, -2.5, .5], .52)
    out = {}
    for hand in ("righthand", "lefthand"):
        out["thirdperson_" + hand] = {"rotation": third[0], "translation": third[1], "scale": [.66] * 3}
        out["firstperson_" + hand] = {"rotation": first[0], "translation": first[1], "scale": [first[2]] * 3}
    out["ground"] = {"rotation": [0, 0, 0], "translation": [0, 2, 0], "scale": [.44] * 3}
    out["fixed"] = {"rotation": [0, 0, 0], "translation": [0, -3.4, 0], "scale": [.85] * 3}
    return out


def sheet(grid):
    rows = [["."] * 64 for _ in range(H)]
    for (x, y), c in grid.items():
        rows[y][x] = c
        rows[y][x + 24] = tone("wxy", 1 + (x % 5 == 0) - (x % 5 == 4) - (x > 13)) if all((x + a, y + b) in grid for a, b in ((1, 0), (-1, 0), (0, 1), (0, -1))) else "i"
    for y in range(6):
        for x in range(3):
            rows[y][48 + x] = "yxw"[x] if y % 2 else "xwi"[x]
    return rows


def main():
    for element, draw in (("inferno", fire), ("light", light), ("glacial", glacial), ("earth", earth), ("tempest", tempest), ("withered", withered)):
        grid, colours = draw(), THEMES[element]["weapon"]
        name = f"item/dragon_gear/{element}_shield"
        paint(sheet(grid), 64, colours).save(ROOT / f"textures/{name}_held.png")
        model = {"gui_light": "front", "textures": {"0": f"{NS}:{name}_held", "particle": f"{NS}:{name}_held"}, "display": display(False), "elements": boxes(grid)}
        (ROOT / f"models/{name}_held.json").write_text(json.dumps(model, separators=(",", ":")) + "\n")
        raised = {"parent": f"{NS}:{name}_held", "display": display(True)}
        (ROOT / f"models/{name}_raised.json").write_text(json.dumps(raised, separators=(",", ":")) + "\n")
        for kind in ("shield", "shield_blocking"):
            paint(icon(ICONS[element]), 16, colours).save(ROOT / f"textures/item/icons/{element}_{kind}.png")
        print(element, len(model["elements"]), "boxes")


if __name__ == "__main__":
    main()
