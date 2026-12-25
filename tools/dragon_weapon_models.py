"""Original Dragonkind weapon models: pixel art given real depth.

Each weapon is one front view drawn at one pixel per model unit. Every letter also has a thickness, so the hilt,
gem and blade ridge stand proud of the edge. Neighbouring pixels of equal depth are merged into boxes that keep
their own pixels as texture, which gives a sculpted weapon with a single clean pixel grid.
"""
import math
from PIL import Image
from dragonkind_style import ELEMENTS, LEATHER, BONE, ramp, lerp

GOLD = ramp("4a2f14 7d5520 b3842f dab650 f7e79c")
# Blade colour from the hilt to the tip.
BLADES = {
    "inferno": "7a1420 b8252a e2512c f58f3c ffd27a fff3c4",
    "glacial": "3d6f9c 5b9cc4 86c4de b0e0ee d8f3f7 ffffff",
    "tempest": "1f6a62 2f9280 55b99a 8fd8b4 c6efd0 f5fff0",
    "earth": "4d4a22 6f7030 93a044 b8c866 dbe594 f8fbd0",
    "light": "b9802f d9a743 f2cc68 fbe59a fff5cc ffffff",
    "withered": "2c1240 4d1f6c 7634a0 a457cc d08cee f6d6ff",
}
DEPTH = {**dict.fromkeys("<>", .22), **dict.fromkeys("-_", .42), "=": .62, **dict.fromkeys("ABCDE", .95),
         **dict.fromkeys("QRS", 1.3), **dict.fromkeys("wxyz", .72), **dict.fromkeys("abcdef", .6), **dict.fromkeys("12345", .7)}
DARK = {"<": ">", "-": "_", **{b: a for s in ("ABCDE", "wxyz", "abcdef", "12345", "QRS") for a, b in zip(s, s[1:])}}


def mirror(rows):
    """Nine columns, the last one the centre line."""
    return [r + "".join(DARK.get(c, c) for c in r[-2::-1]) for r in rows]


def blade(length, widths, root=()):
    rows = []
    for y in range(length):
        half = next(w for upto, w in widths if y < upto)
        rows.append("." * (8 - half) + ("=" if half == 0 else "<" + "-" * (half - 1) + "="))
    return rows


def grip(n):
    return [".......xz" if i % 3 == 0 else ".......wy" if i % 3 == 1 else ".......CD" if i == n - 1 else ".......yz" for i in range(n)]


def crescent_sword():
    """Broad pale blade held in a gold crescent around a gem."""
    b = blade(23, ((2, 0), (5, 1), (23, 2)))
    guard = """..D...<-= .ED...<-= .EC...<-= .EDC..<-= ..EDC.<-= ..BEDCDEE ...BDEDQR ....BCERS ......DQR .......CD""".split()
    return mirror(b + guard + grip(7) + [".......DE", "......CQR", ".......DE", "........C"])


def wing_sword():
    """Slim burning blade between two swept dragon wings."""
    b = blade(23, ((3, 0), (23, 1)))
    guard = """E......<= E......<= DE.....<= DfE....<= CeDE..<-= CdeDE.<-= .cDdeD<-= .b.DedDE= ..c.DcCQR ....b.DRS .......QR .......CD""".split()
    return mirror(b + guard + grip(6) + ["......D.E", "......DQR", ".......CD", "........C"])


def axe(kind):
    """Crescent: a moon blade with a smaller moon behind it. Wing: a dragon wing whose membrane ends in the edge."""
    W, H, hx, cy = 25, 36, 15, 11
    g = [["."] * W for _ in range(H)]

    def stamp(x0, y0, rows):
        for j, row in enumerate(rows):
            for i, c in enumerate(row):
                if c != ".":
                    g[y0 + j][x0 + i] = c
    for y in range(3, H):
        stamp(hx - 1, y, ["xwx" if y % 4 == 0 else "zyw"])
    for y in (20, 31):
        stamp(hx - 1, y, ["EDC", "DCB"])
    for y in range(H):
        for x in range(W):
            dx, dy = hx - x, y - cy
            if kind == "crescent":
                front = math.hypot(dx - 2, dy)
                bite = math.hypot(dx - 1, abs(dy) - 9.2)
                if dx > 1 and front <= 12.6 and bite > 6.6 and (abs(dy) > 2 or dx > 0):
                    rim = 12.6 - front
                    g[y][x] = "<" if rim < 1.2 else "-" if rim < 3.4 else "=" if rim < 4.2 else "E" if rim < 5.2 else "edcd"[(x + 2 * (y // 2 % 2)) % 4]
                back = math.hypot(dx + 1, dy)
                if dx < -1 and back <= 7 and math.hypot(dx + .5, abs(dy) - 5.6) > 3.9:
                    g[y][x] = "<" if back > 5.8 else "-" if back > 4.4 else "D"
            elif dx > 1:
                angle, r = math.degrees(math.atan2(-dy, dx)), math.hypot(dx, dy)
                if -62 <= angle <= 50:
                    t = (50 - angle) / 112 * 3  # three membrane bays between four fingers
                    bay = abs(math.sin(math.pi * t))
                    reach = 14.2 - 3.0 * bay + (1.2 if angle < -30 else 0)
                    if r <= reach:
                        finger = min(abs(t - k) for k in range(4)) * r * math.radians(112 / 3)
                        rim = reach - r
                        g[y][x] = "<" if rim < 1.2 else "D" if finger < .62 else "-" if rim < 3.4 else "=" if rim < 4.3 else "edcd"[(x + 2 * (y // 2 % 2)) % 4]
    if kind != "crescent":
        stamp(hx + 2, cy - 4, ["......5", ".....45", "....445", ".34444.", "33443..", "223...."])
    # Socket: gold setting around the gem, tapering into the haft
    stamp(hx - 2, cy - 5, [".EDC.", "EDDCB", "EDDCB", "DERCB", "ESRQB", "ESRQB", "DRQQB", "DDQCB", "DCCBB", ".DCB.", ".CBB."])
    stamp(hx - 1, 0, [".E.", ".E.", "ED.", "EDC", "DCB"])
    stamp(hx - 1, H - 4, ["EDC", "SRQ", "DCB", ".C."])
    return ["".join(r) for r in g]


def colours(element, rows):
    scale, glow = ELEMENTS[element]
    grad = ramp(BLADES[element])
    table = {**dict(zip("abcdef", ramp(scale))), **dict(zip("ABCDE", GOLD)), **dict(zip("wxyz", LEATHER)), **dict(zip("12345", BONE)),
             "Q": grad[0], "R": grad[2], "S": grad[5]}
    last = max(y for y, r in enumerate(rows) if set(r) & set("<>-_="))
    axe_head = len(rows[0]) > 17
    im = Image.new("RGBA", (64, 64))
    for y, row in enumerate(rows):
        for x, c in enumerate(row):
            if c == ".":
                continue
            if c in "<>-_=":
                t = (1 - y / max(1, last)) if not axe_head else (12 - x) / 10 if x < 15 else (x - 14) / 7
                step = min(5, max(0, t * 4.4 + {"<": 1.2, "-": .4, "=": -.7, "_": 0, ">": .5}[c]))
                table_c = grad[round(step)]
            else:
                table_c = table[c]
            im.putpixel((x, y), table_c[:3] + (255,))
    return im


def elements(rows, base, centre, px=1, depths=DEPTH):
    """Greedy rectangles of equal depth. `base` is the model height of the bottom row's lower side and `px` the size of one pixel."""
    h, w = len(rows), len(rows[0])
    seen, out = set(), []

    def kind(x, y):
        c = rows[y][x] if 0 <= y < h and 0 <= x < w else "."
        return None if c == "." else (depths[c], 9 if c in "<>-_=" else 12 if c in "QRS" else 0)
    for y in range(h):
        for x in range(w):
            k = kind(x, y)
            if k is None or (x, y) in seen:
                continue
            x2 = x
            while kind(x2 + 1, y) == k and (x2 + 1, y) not in seen:
                x2 += 1
            y2 = y
            while all(kind(i, y2 + 1) == k and (i, y2 + 1) not in seen for i in range(x, x2 + 1)):
                y2 += 1
            seen |= {(i, j) for i in range(x, x2 + 1) for j in range(y, y2 + 1)}
            d, glow = k
            u = lambda *a: [v / 4 for v in a]
            f = {"south": u(x, y, x2 + 1, y2 + 1), "north": u(x2 + 1, y, x, y2 + 1), "west": u(x, y, x + 1, y2 + 1),
                 "east": u(x2, y, x2 + 1, y2 + 1), "up": u(x, y, x2 + 1, y + 1), "down": u(x, y2, x2 + 1, y2 + 1)}
            el = {"from": [8 + (x - centre - .5) * px, base + (h - 1 - y2) * px, 8 - d * px], "to": [8 + (x2 - centre + .5) * px, base + (h - y) * px, 8 + d * px],
                  "faces": {n: {"uv": v, "texture": "#0"} for n, v in f.items()}}
            if glow:
                el["light_emission"] = glow
            out.append(el)
    return out


WEAPONS = {"Crescent sword": (crescent_sword, 8), "Wing sword": (wing_sword, 8),
           "Crescent axe": (lambda: axe("crescent"), 15), "Wing axe": (lambda: axe("wing"), 15)}
