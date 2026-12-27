"""Original Sacred Relic pixel art (32x32), drawn from scratch by this script.

Every sprite is built from small hand-picked colour ramps (docs/ART_STYLE.md): dark tinted outline, light from the
top left, a few shade steps per material. The staff has a separate 3D model in hand.
Run from the repository root with Pillow installed: python3 tools/generate_sacred_relics.py
(add --sheet to redraw the review pictures in docs/art instead)
"""
import json, math, sys
from pathlib import Path
from PIL import Image

N = 'eternia_relics'
ASSETS = Path('src/main/resources/assets') / N
S = 32

# ---- materials: dark to light ----------------------------------------------------------------------------------------
def ramp(*h): return [tuple(int(c[i:i + 2], 16) for i in (0, 2, 4)) for c in h]
STEEL = ramp('2b303b', '4b5563', '768491', 'a6b3b8', 'dde5e0')
DARKSTEEL = ramp('1b1c26', '32343f', '50545e', '7a8085', 'b4b8b2')
STAR = ramp('232c4a', '3d5078', '6482a6', '9dbccd', 'e4f3ef')
BRONZE = ramp('3b2116', '6b3f20', '9c6630', 'c99548', 'f0cd80')
GOLD = ramp('49290f', '875017', 'bf8424', 'e6b542', 'fce694')
LEATHER = ramp('24140f', '422619', '654028', '8a5d3a', 'b0835a')
WOOD = ramp('2a1a10', '4a301b', '6f4b29', '95693b', 'ba8f58')
ASH = ramp('33291f', '5a4a37', '857052', 'ad9872', 'd6c69c')
RED = ramp('330c12', '641419', '9c2523', 'cf4a34', 'f28a5a')
BLOOD = ramp('1d0a10', '40101a', '75162a', 'ad2a34', 'e2604e')
BLACKIRON = ramp('100f16', '211f2b', '383543', '5b5665', '8e8892')
EMERALD = ramp('08301f', '0f5733', '1f8a4c', '4fc271', 'b4f2ae')
JADE = ramp('12332c', '24594a', '418670', '78b699', 'cbe6c8')
TURQ = ramp('0b3238', '135a5f', '218a87', '52bcae', 'b0ecd6')
FLAME = ramp('6b1a0c', 'b03a10', 'e4701a', 'f9ae38', 'fff0a4')
BONE = ramp('4b3b2d', '7f6a50', 'b09a76', 'd9c9a0', 'f5ecd0')
STONE = ramp('2b2724', '4a433c', '6e655a', '968b7a', 'c2b8a2')
SHADOW = ramp('0f1118', '1d222d', '323a47', '55606c', '93a0a5')
SKY = ramp('1c3a66', '2d6199', '4c95c7', '8ccde4', 'e6faf8')
SILK = ramp('3a1015', '6e1c20', 'a5322c', 'd05c40', 'ee9a6c')
WHITE = ramp('5a5650', '8d887c', 'bcb7a6', 'e2decc', 'fbf8ea')
VIOLET = ramp('2a1a3c', '4b2f66', '76509a', 'a983c6', 'e2ccec')

R2 = math.sqrt(.5)
LIGHT = (-R2, -R2)

class Sprite:
    def __init__(self): self.px = {}; self.edge = {}
    def put(self, x, y, c, r=None):
        if 0 <= x < S and 0 <= y < S:
            self.px[x, y] = c
            if r: self.edge[x, y] = r[0]
    def dot(self, r, *pts):
        """Explicit pixels: (x, y, shade)."""
        for x, y, i in pts: self.put(x, y, r[i], r)
    def layer(self, cells, r, sep=True):
        """cells: {(x,y): shade}. A dark seam separates it from what lies beneath."""
        if sep:
            for (x, y) in cells:
                for dx, dy in ((1, 0), (0, 1), (-1, 0), (0, -1)):
                    q = (x + dx, y + dy)
                    if q in self.px and q not in cells: self.px[q] = tuple(int(c * .45) for c in self.edge[q])  if sum(self.px[q]) > 0 else self.px[q]
        for (x, y), i in cells.items(): self.put(x, y, r[max(0, min(4, i))], r)
    def frame(self, a, b):
        """Local axes: u from a towards b, v to the lit side of it."""
        L = math.hypot(b[0] - a[0], b[1] - a[1]); d = ((b[0] - a[0]) / L, (b[1] - a[1]) / L)
        n = (d[1], -d[0])
        if n[0] * LIGHT[0] + n[1] * LIGHT[1] < 0: n = (-n[0], -n[1])
        return lambda x, y: ((x + .5 - a[0]) * d[0] + (y + .5 - a[1]) * d[1], (x + .5 - a[0]) * n[0] + (y + .5 - a[1]) * n[1]), L
    def bar(self, a, b, prof, r, shade, sep=True):
        """Straight part from a to b. prof: [(u, lit half-width, dark half-width)]; shade(u, t in -1..1) -> 0..4."""
        f, L = self.frame(a, b); cells = {}
        for y in range(S):
            for x in range(S):
                u, v = f(x, y)
                if u < prof[0][0] or u > prof[-1][0]: continue
                for p, q in zip(prof, prof[1:]):
                    if p[0] <= u <= q[0]:
                        k = (u - p[0]) / max(1e-6, q[0] - p[0]); hi = p[1] + (q[1] - p[1]) * k; lo = p[2] + (q[2] - p[2]) * k
                        if -lo <= v <= hi: cells[x, y] = shade(u, v / hi if v > 0 and hi > 0 else v / lo if lo > 0 else 0)
                        break
        self.layer(cells, r, sep)
    def curve(self, pts, width, r, shade=None, sep=True, n=140):
        """A tapering stroke along a Catmull-Rom curve. width(t); shade(t, lit in -1..1) -> 0..4."""
        P = [pts[0]] + list(pts) + [pts[-1]]; path = []
        for i in range(n + 1):
            t = i / n * (len(pts) - 1); k = min(int(t), len(pts) - 2); t -= k; p = P[k:k + 4]
            path.append(tuple(.5 * (2 * p[1][j] + (p[2][j] - p[0][j]) * t + (2 * p[0][j] - 5 * p[1][j] + 4 * p[2][j] - p[3][j]) * t * t + (3 * p[1][j] - p[0][j] - 3 * p[2][j] + p[3][j]) * t ** 3) for j in (0, 1)))
        shade = shade or (lambda t, l: 4 if l > .55 else 3 if l > .05 else 2 if l > -.5 else 1); cells = {}
        for y in range(S):
            for x in range(S):
                d, i = min((math.hypot(x + .5 - p[0], y + .5 - p[1]), i) for i, p in enumerate(path)); t = i / n; w = width(t)
                if d <= w:
                    q = path[i]; cells[x, y] = shade(t, ((x + .5 - q[0]) * LIGHT[0] + (y + .5 - q[1]) * LIGHT[1]) / max(w, .5))
        self.layer(cells, r, sep)
    def ball(self, c, rad, r, sep=True, ry=None, flat=None):
        ry = ry or rad; cells = {}
        for y in range(S):
            for x in range(S):
                dx, dy = (x + .5 - c[0]) / rad, (y + .5 - c[1]) / ry
                if dx * dx + dy * dy <= 1:
                    l = dx * LIGHT[0] + dy * LIGHT[1]; cells[x, y] = flat if flat is not None else 4 if l > .62 else 3 if l > .15 else 2 if l > -.45 else 1
        self.layer(cells, r, sep)
    def poly(self, pts, r, shade, sep=True):
        cells = {}
        for y in range(S):
            for x in range(S):
                X, Y, inside = x + .5, y + .5, False
                for (ax, ay), (bx, by) in zip(pts, pts[1:] + pts[:1]):
                    if (ay > Y) != (by > Y) and X < (bx - ax) * (Y - ay) / (by - ay) + ax: inside = not inside
                if inside: cells[x, y] = shade(X, Y) if callable(shade) else shade
        self.layer(cells, r, sep)
    def cut(self, keep):
        self.px = {k: v for k, v in self.px.items() if keep(*k)}
    def image(self):
        im = Image.new('RGBA', (S, S)); out = {}
        for (x, y) in self.px:
            for dx, dy in ((1, 0), (0, 1), (-1, 0), (0, -1)):
                q = (x + dx, y + dy)
                if q not in self.px and 0 <= q[0] < S and 0 <= q[1] < S:
                    e = self.edge[x, y]; out.setdefault(q, tuple(int(c * .55 + k) for c, k in zip(e, (6, 4, 7))))
        for q, c in out.items(): im.putpixel(q, c + (255,))
        for q, c in self.px.items(): im.putpixel(q, tuple(c) + (255,))
        return im

# ---- shared parts ----------------------------------------------------------------------------------------------------
def at(a, b, u):
    L = math.hypot(b[0] - a[0], b[1] - a[1]); return (a[0] + (b[0] - a[0]) * u / L, a[1] + (b[1] - a[1]) * u / L)
def off(a, b, u, v):
    """Point u along a-b, v to the lit (upper left) side."""
    L = math.hypot(b[0] - a[0], b[1] - a[1]); d = ((b[0] - a[0]) / L, (b[1] - a[1]) / L); p = at(a, b, u)
    return (p[0] + d[1] * v, p[1] - d[0] * v)
edge2 = lambda u, t: 4 if t > .45 else 3 if t > 0 else 2 if t > -.5 else 1          # two-faced blade
def fuller(u, t): return 4 if t > .5 else 1 if abs(t) < .22 else 3 if t > 0 else 2   # groove down the middle
rod = lambda u, t: 4 if t > .5 else 3 if t > -.1 else 1
def wrap(step=2.6): return lambda u, t: (0 if (u + t) % step < .9 else 3 if t > .1 else 2)

SPRITES = {}
def sprite(f): SPRITES[f.__name__] = f; return f

@sprite
def mjolnir(s):
    a, b = (5.5, 27), (21, 11.5)
    s.bar(a, b, [(0, 1.2, 1.2), (18, 1.2, 1.2)], LEATHER, wrap(3))
    s.ball((5, 27.5), 2.1, BRONZE); s.dot(BRONZE, (4, 26, 4), (5, 27, 0))
    # Short-handled, twin-faced head, set square across the haft.
    h0, h1 = (13.2, 3.7), (28.3, 18.8)
    s.bar(h0, h1, [(0, 4.6, 4.6), (1.6, 5.4, 5.4), (4.6, 5.4, 5.4), (5.6, 4.4, 4.4), (15.8, 4.4, 4.4), (16.8, 5.4, 5.4), (19.8, 5.4, 5.4), (21.4, 4.6, 4.6)], STEEL,
          lambda u, t: 4 if t > .72 else 3 if t > .1 else 2 if t > -.6 else 1)
    for u in (5.2, 16.2): s.bar(off(h0, h1, u, 5), off(h0, h1, u, -5), [(0, .7, .7), (10, .7, .7)], GOLD, lambda u, t: 3 if u < 5 else 1, sep=False)
    s.bar(off(h0, h1, 10.7, 2.7), off(h0, h1, 10.7, -2.7), [(0, 0, 0), (2.7, 2.5, 2.5), (5.4, 0, 0)], SKY, lambda u, t: 4 if t > .5 else 3 if u < 2.8 else 2)

@sprite
def gungnir(s):
    a, b = (2.5, 29.5), (30, 2)
    s.bar(a, b, [(0, .95, .95), (28, .95, .95)], ASH, lambda u, t: 1 if int(u) % 9 == 0 else 3 if t > 0 else 2)
    for u in (1, 13, 15.5): s.bar(at(a, b, u - .7), at(a, b, u + .9), [(0, 1.5, 1.5), (1.6, 1.5, 1.5)], GOLD, rod)
    s.bar(at(a, b, 21), at(a, b, 25), [(0, 1.6, 1.6), (4, 1.3, 1.3)], GOLD, lambda u, t: 1 if 1.4 < u < 2.3 else rod(u, t))
    s.bar(at(a, b, 24.5), at(a, b, 38.6), [(0, 1, 1), (2.4, 4, 4), (4, 3.6, 3.6), (10, 1.7, 1.7), (14.1, 0, 0)], STAR, fuller)
    for v in (1, -1): s.bar(off(a, b, 25.4, v * 2), off(a, b, 22, v * 4.4), [(0, .9, .9), (3.6, .4, .4)], STAR, lambda u, t: 3 if v > 0 else 1)
    s.dot(SKY, (20, 11, 4), (22, 9, 4), (24, 7, 4))

@sprite
def kusanagi(s):
    # Straight, leaf-waisted bronze-age blade with a jade ring pommel and a grass-green cord.
    a, b = (4, 28), (30, 2)
    s.bar(at(a, b, 11), b, [(0, 1.7, 1.7), (3, 1.3, 1.3), (10, 1.6, 1.6), (16, 2.5, 2.5), (20, 2.2, 2.2), (25.7, 0, 0)], JADE,
          lambda u, t: 4 if t > .3 else 2 if abs(t) <= .3 else 3 if t > -.75 else 1)
    s.bar(at(a, b, 3), at(a, b, 10.5), [(0, 1.3, 1.3), (7.5, 1.3, 1.3)], WHITE, wrap(2.4))
    s.bar(off(a, b, 10.9, 4), off(a, b, 10.9, -4), [(0, .6, .6), (1.5, 1.2, 1.2), (6.5, 1.2, 1.2), (8, .6, .6)], GOLD, lambda u, t: 4 if u < 3 else 3 if t > 0 else 1)
    s.ball((5.3, 26.7), 2.6, GOLD); s.px.pop((5, 26), None); s.dot(GOLD, (5, 26, 0), (4, 26, 0), (5, 27, 0))
    s.curve([(4, 29), (6.5, 30), (9, 28.6), (11.5, 30)], lambda t: .7, SILK, sep=False)

@sprite
def ruyi_jingu_bang(s):
    a, b = (2.6, 29.4), (29.4, 2.6)
    s.bar(a, b, [(0, 1.7, 1.7), (37.9, 1.7, 1.7)], BLOOD, lambda u, t: 4 if t > .55 else 3 if t > 0 else 2 if t > -.6 else 1)
    for lo, hi in ((0, 7), (30.9, 37.9)):
        s.bar(at(a, b, lo), at(a, b, hi), [(0, 2.3, 2.3), (7, 2.3, 2.3)], GOLD, lambda u, t: 1 if abs(u - 1.6) < .5 or abs(u - 5.4) < .5 else 4 if t > .45 else 3 if t > -.1 else 2 if t > -.6 else 1)
    # Gold cloud scroll winding round the middle.
    for k in range(5):
        u = 10.5 + k * 4
        s.bar(off(a, b, u, 1.6), off(a, b, u + 2.6, -1.6), [(0, .55, .55), (4.2, .55, .55)], GOLD, lambda u, t: 3 if u < 2 else 2, sep=False)

@sprite
def tyrfing(s):
    a, b = (3.5, 28.5), (30, 2)
    notch = lambda u: .55 if int(u) in (6, 13, 19) else 0
    s.bar(at(a, b, 10.5), b, [(0, 2.6, 2.6), (20, 2.2, 2.2), (26.9, 0, 0)], BLACKIRON, lambda u, t: 4 if t > .6 else 3 if t > .3 else 2 if t > -.3 else 1)
    # Blood that never dries runs in the groove.
    s.bar(at(a, b, 12), at(a, b, 31), [(0, .75, .75), (14, .6, .6), (19, .1, .1)], BLOOD, lambda u, t: 4 if int(u) % 5 == 0 else 3, sep=False)
    s.bar(at(a, b, 2.5), at(a, b, 9.5), [(0, 1.25, 1.25), (7, 1.25, 1.25)], LEATHER, wrap(2.2))
    s.bar(off(a, b, 9.8, 5.6), off(a, b, 9.8, -5.6), [(0, .4, .4), (2, 1.2, 1.2), (9.2, 1.2, 1.2), (11.2, .4, .4)], GOLD, lambda u, t: 4 if u < 2.6 else 3 if t > 0 else 1)
    for v in (5.2, -5.2): s.bar(off(a, b, 9.8, v), off(a, b, 12.6, v * 1.12), [(0, .9, .9), (2.9, .3, .3)], GOLD, lambda u, t: 3 if v > 0 else 2)
    s.ball(at(a, b, 1.6), 2.3, GOLD); s.ball(at(a, b, 1.6), 1.1, BLOOD, sep=False)
    s.ball(off(a, b, 9.8, 0), 1.3, BLOOD); s.dot(BLOOD, (10, 21, 4))

@sprite
def carnwennan(s):
    # White hilt (its name means "little white-hilt"); a broad leaf of smoky steel.
    a, b = (5.5, 26.5), (28, 4)
    s.bar(at(a, b, 11.5), b, [(0, 2.2, 2.2), (6, 3.3, 3.3), (12, 2.7, 2.7), (20.3, 0, 0)], SHADOW, fuller)
    s.bar(at(a, b, 2.5), at(a, b, 10.5), [(0, 1.8, 1.8), (4, 1.3, 1.3), (8, 1.8, 1.8)], WHITE, lambda u, t: 1 if int(u) in (2, 5) else 4 if t > .3 else 3 if t > -.3 else 2)
    s.bar(off(a, b, 11, 4), off(a, b, 11, -4), [(0, 1, 1), (4, 1.3, 1.3), (8, 1, 1)], DARKSTEEL, lambda u, t: 4 if t > .3 and u < 5 else 3 if t > 0 else 1)
    s.ball(at(a, b, 1.6), 2.3, DARKSTEEL); s.dot(SKY, (6, 25, 4), (6, 24, 3))
    s.dot(SHADOW, (27, 12, 2), (28, 11, 1), (24, 16, 1), (25, 15, 2), (29, 8, 1), (20, 19, 1))   # wisps of shadow

def bow(s, pull):
    # Vermilion bow of the archer Yi: gold sun disc at the grip, horn tips.
    top, bot = (26.5 - pull * .5, 3 + pull * .9), (3 + pull * .9, 26.5 - pull * .5)
    n = 12.2 + pull * 1.7
    strung = [(top[0] + .5, top[1] + 1), (n + 6.5, n + 6.5) if pull else (15.5, 15.5), (bot[0] + 1, bot[1] + .5)]
    for p, q in zip(strung, strung[1:]):
        for i in range(60): s.put(int(p[0] + (q[0] - p[0]) * i / 59), int(p[1] + (q[1] - p[1]) * i / 59), WHITE[3], WOOD)
    if pull:
        k = n + 6.5
        s.bar((k + 1, k + 1), (5.5, 5.5), [(0, .7, .7), (math.hypot(k - 4.5, k - 4.5), .7, .7)], ASH, lambda u, t: 3 if t > 0 else 2)
        s.poly([(3, 3), (8, 4.6), (6.6, 6.6), (4.6, 8)], FLAME, lambda x, y: 4 if x + y < 11 else 3)
        s.bar((k + 1.4, k + 1.4), (k - 2.4, k - 2.4), [(0, 1.7, 1.7), (3, 1.7, 1.7), (5.3, .5, .5)], RED, lambda u, t: 3 if t > 0 else 2)
    m = 8.5 + pull * .1
    s.curve([bot, (4.2 + pull * .5, 19), (m, m), (19, 4.2 + pull * .5), top], lambda t: 1.1 + 1.1 * (1 - abs(2 * t - 1)) ** .7, RED)
    for t0 in ((5.2 + pull * .4, 16.6), (16.6, 5.2 + pull * .4)): s.ball(t0, 1.5, GOLD, sep=False)
    for q in (top, bot): s.ball(q, 1.5, BONE, sep=False)
    s.ball((m, m), 2.9, GOLD); s.ball((m, m), 1.4, FLAME, sep=False)

@sprite
def houyi_bow(s): bow(s, 0)
@sprite
def houyi_bow_pulling_0(s): bow(s, 1)
@sprite
def houyi_bow_pulling_1(s): bow(s, 2)
@sprite
def houyi_bow_pulling_2(s): bow(s, 3)

@sprite
def aegis(s):
    c = (16, 16)
    s.ball(c, 14.2, BRONZE); s.ball(c, 11.6, GOLD); s.ball(c, 10.4, BLOOD, flat=1)
    for k in range(16):  # rim studs
        t = k * math.pi / 8; s.put(int(16 + 13 * math.cos(t)), int(16 + 13 * math.sin(t)), GOLD[4 if math.cos(t) + math.sin(t) < 0 else 2], GOLD)
    for k in range(9):   # snakes for hair
        t = math.pi * (.93 + k * .1425); co, si = math.cos(t), math.sin(t); w = .9 if k % 2 else -.9
        P = lambda r, d: (16 + r * co - d * si, 15.5 + r * si + d * co)
        s.curve([P(4.5, 0), P(6.6, w), P(8.4, -w), P(9.6, w * .4)], lambda t: 1.0 - .2 * t, EMERALD, sep=k % 2 == 1)
        q = P(9.6, w * .4); s.put(int(q[0]), int(q[1]), EMERALD[4], EMERALD)
    s.ball((16, 16.8), 5.7, STONE, ry=6.6)
    s.dot(STONE, *[(x, 13, 0) for x in (12, 13, 18, 19)], (14, 14, 0), (17, 14, 0), (15, 15, 4), (15, 16, 4), (15, 17, 3), (16, 17, 1), (16, 16, 2), (16, 18, 0), (15, 18, 0))
    s.dot(FLAME, (12, 15, 4), (13, 15, 3), (18, 15, 4), (19, 15, 3))
    s.dot(BLOOD, (13, 20, 1), (14, 20, 1), (15, 20, 1), (16, 20, 1), (17, 20, 1), (18, 20, 1)); s.dot(WHITE, (13, 21, 3), (18, 21, 3))

@sprite
def rod_of_asclepius(s):
    a, b = (4, 28.5), (27.5, 5)
    s.bar(a, b, [(0, 1.1, 1.1), (33.2, 1.5, 1.5)], WOOD, lambda u, t: 1 if int(u * 1.3) % 7 == 0 else 3 if t > 0 else 2)
    s.ball((27, 5.4), 2.6, WOOD); s.dot(WOOD, (26, 4, 4), (27, 5, 1), (28, 6, 0))
    s.dot(EMERALD, (23, 3, 3), (24, 3, 4), (24, 2, 3), (29, 9, 3), (28, 9, 4), (29, 10, 2))   # new leaves
    L = 33.2
    wave = [off(a, b, 6 + i * 2.1, 3.4 * math.sin(i * math.pi / 2 + .4)) for i in range(9)] + [off(a, b, 25.5, 5)]
    s.curve(wave, lambda t: .75 + .95 * min(1, t * 2.4), EMERALD)
    s.bar(a, b, [(8.2, 1.2, 1.2), (11.2, 1.2, 1.2)], WOOD, rod); s.bar(a, b, [(16.6, 1.3, 1.3), (19.6, 1.3, 1.3)], WOOD, rod); s.bar(a, b, [(24.4, 1.4, 1.4), (28, 1.4, 1.4)], WOOD, rod)
    h = wave[-1]; s.ball(h, 2.3, EMERALD, ry=1.9); s.dot(FLAME, (int(h[0]), int(h[1]) - 1, 4))
    s.dot(RED, (int(h[0]) - 3, int(h[1]), 3), (int(h[0]) - 4, int(h[1]) - 1, 3), (int(h[0]) - 4, int(h[1]) + 1, 3))

@sprite
def xiuhcoatl(s):
    # The turquoise fire serpent, held by the tail; its breath is the blade.
    s.poly([(20, 9.5), (22, 3), (24, 5), (26, .8), (27.5, 4.5), (31.2, 4), (28, 8.5), (30.5, 11), (25, 12.5)], FLAME, lambda x, y: 4 if math.hypot(x - 22.5, y - 9.5) < 3.4 else 3 if math.hypot(x - 22.5, y - 9.5) < 5.8 else 2)
    body = [(4, 28.5), (8.5, 25), (9.5, 20.5), (13.5, 19.5), (16, 16.5), (16, 12.5), (20, 10.5)]
    s.curve(body, lambda t: 1.3 + 1.5 * t, TURQ, lambda t, l: 1 if int(t * 17) % 2 and l < .45 else 4 if l > .5 else 3 if l > 0 else 2)
    for i, q in enumerate(((7, 21.5), (11.2, 16.3), (13, 12))): s.poly([(q[0] - 1.8, q[1] - 1.8), (q[0] + 2.4, q[1] - .4), (q[0] + .2, q[1] + 2.2)], GOLD, 3 if i else 2)
    s.poly([(16, 10), (17.5, 5.5), (22.5, 5.5), (25.5, 7.6), (22, 9.4), (25, 11.6), (21.5, 14), (17.5, 13.6)], TURQ, lambda x, y: 4 if y < 7 else 3 if y < 10 else 2)
    s.poly([(17.8, 5.8), (16.4, 1.6), (20.2, 3.4), (21.4, 5.8)], GOLD, lambda x, y: 4 if x < 18.6 else 3)
    s.dot(BLOOD, (22, 9, 1), (23, 9, 2), (21, 10, 1), (22, 10, 2)); s.dot(WHITE, (24, 8, 4), (24, 11, 4), (22, 11, 3)); s.dot(FLAME, (20, 7, 4), (21, 7, 2)); s.dot(TURQ, (20, 6, 0), (21, 6, 0))
    s.bar((3, 29.5), (8, 25), [(0, 1.5, 1.5), (5.4, 1.7, 1.7)], RED, wrap(2.2)); s.ball((3.6, 28.6), 1.6, GOLD)

@sprite
def zomorrodnegar(s):
    # Curved shamshir set with emeralds.
    s.curve([(9.5, 22.5), (15.5, 18), (21, 12), (24.8, 6), (26.4, 1.6)], lambda t: 2.0 if t < .7 else 2.0 * (1 - t) / .3 + .1, STAR, lambda t, l: 4 if l > .35 else 3 if l > -.15 else 2 if l > -.6 else 1)
    s.curve([(3.2, 25), (5, 27), (7.2, 25.6), (9.6, 22.6)], lambda t: 1.6, LEATHER, lambda t, l: 0 if int(t * 13) % 3 == 0 else 3 if l > 0 else 2)
    s.ball((3.6, 24.4), 1.9, GOLD)
    s.bar((5.6, 18), (13.8, 26.2), [(0, .7, .7), (2, 1.2, 1.2), (9.6, 1.2, 1.2), (11.6, .7, .7)], GOLD, lambda u, t: 4 if t > .2 and u < 6 else 3 if t > 0 else 1)
    s.ball((9.8, 22.2), 2, EMERALD); s.dot(EMERALD, (9, 21, 4))
    for q in ((14, 18), (17, 15), (20, 12), (22, 9)): s.dot(EMERALD, (*q, 3), (q[0] + 1, q[1], 1))

@sprite
def sharur(s):
    a, b = (4.5, 27.5), (22, 10)
    s.bar(a, b, [(0, 1.3, 1.3), (24, 1.3, 1.3)], WOOD, lambda u, t: 1 if int(u) in (8, 9, 17) else rod(u, t))
    s.bar(at(a, b, 1), at(a, b, 7.5), [(0, 1.5, 1.5), (6.5, 1.5, 1.5)], RED, wrap(2.4)); s.ball(at(a, b, .4), 1.8, BRONZE)
    # Lion-headed eagle's wings spread under a stone macehead.
    for v in (1, -1):
        for k in range(3): s.bar(off(a, b, 16.5 + k * 1.3, v * 1), off(a, b, 18.6 + k * 2.6, v * (7.4 - k * 1.1)), [(0, 1.1, 1.1), (4, .95, .95), (6.6, .3, .3)], GOLD, lambda u, t: (4 if t > 0 else 3) if v > 0 else (3 if t > 0 else 1))
    s.ball((23.6, 8.4), 5.9, STONE)
    for x, y in ((20, 5), (25, 3), (23, 8), (28, 7), (20, 11), (25, 12)): s.dot(BRONZE, (x, y, 4), (x + 1, y, 3), (x, y + 1, 3), (x + 1, y + 1, 1)); s.dot(STONE, (x + 2, y + 1, 0), (x + 1, y + 2, 0))

@sprite
def engraving_core(s):
    s.poly([(16, 2), (28.5, 11), (25, 26.5), (16, 30), (7, 26.5), (3.5, 11)], BLACKIRON, lambda x, y: 3 if x + y < 24 else 2 if x + y < 40 else 1)
    s.poly([(16, 6.5), (24.5, 12.6), (22, 23.6), (16, 26), (10, 23.6), (7.5, 12.6)], STAR, lambda x, y: 4 if x < 16 and y < 13 else 3 if x < 16 and y < 19 else 2 if y < 14 or x < 16 else 1)
    s.poly([(16, 11), (20.4, 14.6), (19, 20.6), (16, 22), (13, 20.6), (11.6, 14.6)], SKY, lambda x, y: 4 if x < 16 and y < 17 else 3 if x < 16 or y < 16 else 2)
    s.dot(GOLD, (15, 3, 4), (16, 3, 3), (5, 11, 4), (26, 11, 2), (15, 28, 2), (16, 28, 1), (8, 25, 3), (23, 25, 1))
    s.dot(WHITE, (14, 14, 4), (14, 15, 4), (15, 14, 4))

@sprite
def relic_guard(s):
    for v in (-1, 1):
        s.curve([(16, 17), (16 + v * 6, 16), (16 + v * 10, 13), (16 + v * 12.6, 8)], lambda t: 2.5 - 1.2 * t, GOLD)
        s.ball((16 + v * 12.6, 7.4), 1.9, GOLD)
    s.bar((16, 9), (16, 26.5), [(0, 2, 2), (3, 3, 3), (14, 3, 3), (17.5, 2, 2)], DARKSTEEL, lambda u, t: 4 if t > .5 else 3 if t > 0 else 2 if t > -.5 else 1)
    s.ball((16, 17.2), 4.2, GOLD); s.ball((16, 17.2), 2.5, EMERALD); s.dot(EMERALD, (15, 16, 4), (14, 16, 4))

# ---- the old relics: broken, dulled, cold ------------------------------------------------------------------------------
def dull(r): return [tuple(int((c[i] * .35 + (c[0] + c[1] + c[2]) / 3 * .65) * .86) for i in range(3)) for c in r]
def broken(s, metal, trim, grip, w, g, frags, tip=17):
    a, b = (4.5, 27.5), (30, 2); m, t0 = dull(metal), dull(trim)
    s.bar(at(a, b, 10), at(a, b, tip + 6), [(0, w, w), (tip - 10, w, w), (tip - 7.4, w * .15, w), (tip - 5.6, w * .5, w * .1), (tip - 4, 0, 0)], m, fuller)
    s.bar(at(a, b, 2.5), at(a, b, 9.6), [(0, 1.25, 1.25), (7.1, 1.25, 1.25)], dull(grip), wrap(2.4))
    s.bar(off(a, b, 9.8, g), off(a, b, 9.8, -g * .55), [(0, .6, .6), (2, 1.2, 1.2), (g * 1.55, 1.1, 1.1)], t0, lambda u, t: 3 if t > 0 else 1)
    s.ball(at(a, b, 1.6), 2, t0)
    for u, v, l in frags:
        p, q = off(a, b, u, v), off(a, b, u + l, v * .55)
        s.bar(p, q, [(0, .3, 1.3), (l * .5, 1.5, 1.1), (l * .97, 0, .2)], m, lambda u, t: 4 if t > .3 else 2)

@sprite
def shattered_balmung(s): broken(s, VIOLET, VIOLET, LEATHER, 3.1, 5.4, [(24, 2.6, 4), (27, -2.6, 4.5), (32, 1, 4)])
@sprite
def shattered_durandal(s): broken(s, STAR, GOLD, LEATHER, 2.3, 4.6, [(24.5, -2.4, 4), (28, 2, 4), (33, -.6, 3.6)])
@sprite
def shattered_excalibur(s): broken(s, GOLD, GOLD, RED, 2.5, 5.2, [(23.5, 2.6, 3.8), (28, -1.6, 4.4), (33, 1, 3.6)], 18)
@sprite
def shattered_fragarach(s): broken(s, JADE, JADE, LEATHER, 1.7, 4, [(23, -2, 3.8), (28, 1.4, 4), (33, -.8, 3)], 16)
@sprite
def shattered_harpe(s):
    m = dull(BRONZE); a, b = (4.5, 27.5), (30, 2)
    s.bar(a, b, [(1, 1.2, 1.2), (15, 1.2, 1.2)], dull(LEATHER), wrap(2.6)); s.ball(at(a, b, 1), 1.9, m)
    s.bar(at(a, b, 14), at(a, b, 22), [(0, 2, 2), (5, 1.7, 1.7), (6.5, .2, 1.6), (8, 0, 0)], m, fuller)
    s.curve([(21.5, 5.5), (25, 5.2), (27.6, 7.6), (28.4, 12)], lambda t: 1.7 * (1 - t) + .4, m); s.poly([(17.4, 7), (20, 5.4), (19.4, 9)], m, 3)
@sprite
def shattered_gae_bolg(s):
    a, b = (2.5, 29.5), (30, 2); m = dull(BLOOD)
    s.bar(a, b, [(0, .95, .95), (13, .95, .95), (14.5, .1, .8)], dull(WOOD), rod)
    s.bar(off(a, b, 18, 1.6), off(a, b, 25, .2), [(0, .2, .9), (1.4, .9, .9), (7, .9, .9)], dull(WOOD), rod)
    s.bar(off(a, b, 25, .2), off(a, b, 32.5, 0), [(0, 1, 1), (2, 3, 3), (5.4, 1.9, 1.7), (7.5, .2, 0)], m, fuller)
    s.poly([(27, 2.4), (30, 1.8), (28.4, 5)], m, 3); s.poly([(24.6, 13), (27.4, 12.4), (26, 15.4)], m, 2)

def build():
    out = {}
    for k, f in SPRITES.items():
        s = Sprite(); f(s); out[k] = s.image()
    return out

def sheet(path, names, cols, z=8):
    """A picture of the sprites for review."""
    from PIL import ImageDraw, ImageFont
    try: font = ImageFont.truetype('DejaVuSans.ttf', 18)
    except OSError: font = ImageFont.load_default(20)
    imgs = build(); rows = -(-len(names) // cols); w, h = 32 * z + 28, 32 * z + 58
    im = Image.new('RGB', (cols * w + 28, rows * h + 28), (43, 36, 31)); d = ImageDraw.Draw(im)
    for i, (k, label) in enumerate(names.items()):
        x, y = 28 + i % cols * w, 28 + i // cols * h
        d.rectangle((x - 5, y - 5, x + 32 * z + 4, y + 32 * z + 4), fill=(92, 72, 50)); d.rectangle((x - 2, y - 2, x + 32 * z + 1, y + 32 * z + 1), fill=(62, 53, 47))
        q = imgs[k].resize((32 * z,) * 2, Image.NEAREST); im.paste(q, (x, y), q)
        d.text((x + 16 * z, y + 32 * z + 24), label, fill=(238, 224, 194), font=font, anchor='mm')
    im.save(path)

# ---- models, names, recipes, loot and tags -----------------------------------------------------------------------------
# id: (name, grip point in the sprite, size against a vanilla sword)
HELD = {
    'mjolnir': ('Mjölnir', (9.5, 23), 1.3), 'gungnir': ('Gungnir', (10, 22), 1.9), 'kusanagi': ('Kusanagi-no-Tsurugi', (8, 24), 1.35),
    'ruyi_jingu_bang': ('Ruyi Jingu Bang', (13, 19), 1.7), 'tyrfing': ('Tyrfing', (8, 24), 1.5), 'carnwennan': ('Carnwennan', (9.5, 22.5), 1.0),
    'houyi_bow': ("Yi's Sun-Slaying Bow", None, 1), 'aegis': ('Aegis', None, 1), 'rod_of_asclepius': ('Rod of Asclepius', (13, 19.5), 1.6),
    'xiuhcoatl': ('Xiuhcoatl', (6.5, 26.5), 1.35), 'zomorrodnegar': ('Shamshir-e Zomorrodnegar', (6.5, 25.5), 1.4), 'sharur': ('Sharur', (8, 24), 1.35)}
SHATTERED = {'balmung': 'Balmung', 'durandal': 'Durandal', 'excalibur': 'Excalibur', 'fragarach': 'Fragarach', 'harpe': 'Harpe', 'gae_bolg': 'Gáe Bolg'}
PARTS = {'engraving_core': 'Engraving Core', 'relic_guard': 'Relic Guard'}
A0, H, O, L = 'eternia:adamantite_ingot', 'eternia:hihiirokane_ingot', 'eternia:orichalcum_ingot', 'eternia:relic_hilt'
C, G = N + ':engraving_core', N + ':relic_guard'
# Each relic takes the parts of any great weapon and one thing out of its own story.
RECIPES = {
    'engraving_core': ([' O ', 'AEA', ' O '], {'O': O, 'A': A0, 'E': 'minecraft:echo_shard'}, A0),
    'relic_guard': (['OAO', ' H '], {'O': O, 'A': A0, 'H': L}, L),
    'mjolnir': (['AXA', 'ACA', ' L '], {'A': A0, 'X': 'minecraft:heavy_core', 'C': C, 'L': L}, C),
    'gungnir': ([' HX', ' CH', 'L  '], {'H': H, 'X': 'minecraft:trident', 'C': C, 'L': L}, C),
    'kusanagi': (['  H', 'XH ', 'GC '], {'H': H, 'X': 'minecraft:breeze_rod', 'C': C, 'G': G}, C),
    'ruyi_jingu_bang': (['  H', ' X ', 'HC '], {'H': H, 'X': 'minecraft:heart_of_the_sea', 'C': C}, C),
    'tyrfing': ([' A ', 'XAX', 'GC '], {'A': A0, 'X': 'minecraft:wither_skeleton_skull', 'C': C, 'G': G}, C),
    'carnwennan': ([' A', 'CX', 'L '], {'A': A0, 'X': 'minecraft:phantom_membrane', 'C': C, 'L': L}, C),
    'houyi_bow': (['HX ', 'C B', 'HX '], {'H': H, 'X': 'minecraft:blaze_rod', 'C': C, 'B': 'minecraft:bow'}, C),
    'aegis': (['OAO', 'CSX', 'OAO'], {'O': O, 'A': A0, 'C': C, 'S': 'minecraft:shield', 'X': 'minecraft:goat_horn'}, C),
    'rod_of_asclepius': ([' XO', ' C ', 'L  '], {'X': 'minecraft:golden_apple', 'O': O, 'C': C, 'L': L}, C),
    'xiuhcoatl': ([' XB', 'HCX', 'L  '], {'X': 'minecraft:magma_cream', 'B': 'minecraft:blaze_rod', 'H': H, 'C': C, 'L': L}, C),
    'zomorrodnegar': (['  A', 'XA ', 'GC '], {'A': A0, 'X': 'minecraft:emerald_block', 'C': C, 'G': G}, C),
    'sharur': (['AXA', ' C ', ' L '], {'A': A0, 'X': 'minecraft:mace', 'C': C, 'L': L}, C)}
DATA = Path('src/main/resources/data')

def js(path, d): path.parent.mkdir(parents=True, exist_ok=True); path.write_text(json.dumps(d, ensure_ascii=False, indent=2) + '\n', encoding='utf-8')

def held(grip, k):
    """Vanilla's sword pose, resized about the point the hand holds."""
    out = {}
    for view, deg, T, s0, k in (('thirdperson', 55, (0, 4, .5), .85, k), ('firstperson', 25, (1.13, 3.2, 1.13), .68, 1 + min(k - 1, .5) * .25)):
        c, n = math.cos(math.radians(deg)), math.sin(math.radians(deg))
        turn = lambda x, y: (x * c - y * n, x * n + y * c)
        o, p = turn(-4.5, -4.5), turn(grip[0] / 2 - 8, 8 - grip[1] / 2); s1 = s0 * k
        t = [T[0], round(T[1] + s0 * o[1] - s1 * p[1], 2), round(T[2] + s0 * o[0] - s1 * p[0], 2)]
        for hand, sign in (('right', 1), ('left', -1)):
            out[f'{view}_{hand}hand'] = {'rotation': [0, -90 * sign, deg * sign], 'translation': t, 'scale': [round(s1, 3)] * 3}
    return out

def forged(k, img, display):
    """Fit stepped cross sections to the original silhouette. Merge equal-depth
    rectangles so a large head isn't a pile of separate one-pixel boxes."""
    def depth(x,y):
        if not img.getpixel((x,y))[3]: return 0
        u, v = x-y, abs(x+y-31)
        if k == 'mjolnir':
            if u < 4: return 1
            if (x-20)**2+(y-11)**2 < 10: return 3.25
            return 2.75 if v > 6 else 2.25
        if k == 'aegis':
            r = math.hypot(x-15.5, y-15.5)
            return 2 if r < 5 else 1.4 if r < 9 else .8 if r < 12 else 1.15
        if k.startswith('houyi_bow'):
            return .25 if x+y>26 else 1.3 if abs(u)<4 else .8
        if k == 'sharur': return 2.7 if u>8 else 1.5 if u>1 else .9
        if k == 'rod_of_asclepius':
            r,g,b,_ = img.getpixel((x,y))
            return 1.25 if g>r else .8
        if k == 'xiuhcoatl': return 1.4 if u>0 and v<4 else .8
        if k == 'gungnir': return .85 if u<5 else 1.15 if v<2 else .45
        guard = {'tyrfing':-10, 'carnwennan':-7, 'kusanagi':-10, 'zomorrodnegar':-14}[k]
        if abs(u-guard) <= 2: return 1.15
        if u < guard: return .85
        if k=='zomorrodnegar': v = abs(x+y-32-max(0, u-3)*.19)
        return .65 if v<1.5 else .32

    depths = {(x,y):depth(x,y) for y in range(32) for x in range(32)}
    pending = {p:d for p,d in depths.items() if d}
    parts = []
    while pending:
        x,y = next(iter(pending))
        d = pending[x,y]
        right, bottom = x+1, y+1
        while pending.get((right,y))==d: right += 1
        while all(pending.get((i,bottom))==d for i in range(x,right)): bottom += 1
        for j in range(y,bottom):
            for i in range(x,right): del pending[i,j]
        a,b,c,f = x/2,y/2,right/2,bottom/2
        uv = {'south':[a,b,c,f], 'north':[c,b,a,f]}
        # Only expose side walls at borders and changes of depth.
        sides = [('west', [a,b,a+.5,f], [(x-1,j) for j in range(y,bottom)]),
                 ('east', [c-.5,b,c,f], [(right,j) for j in range(y,bottom)]),
                 ('up', [a,b,c,b+.5], [(i,y-1) for i in range(x,right)]),
                 ('down', [a,f-.5,c,f], [(i,bottom) for i in range(x,right)])]
        for face,tex,adj in sides:
            if any(depths.get(p,0)<d for p in adj): uv[face]=tex
        parts.append({'from':[a,16-f,8-d], 'to':[c,16-b,8+d],
                      'faces':{side:{'texture':'#metal','uv':coords} for side,coords in uv.items()}})
    display.update(ground=dict(translation=[0,2,0],scale=[.5]*3), fixed=dict(rotation=[0,180,0]))
    return {'textures':{'metal':N+':item/'+k,'particle':'#metal'}, 'display':display,
            'gui_light':'front', 'elements':parts}

def bow_pose():
    out = {}
    for hand,sign in [('right',1),('left',-1)]:
        out[f'thirdperson_{hand}hand'] = dict(rotation=[-80,-100*sign,-40*sign],translation=[-1,-2,2.5],scale=[.9]*3)
        out[f'firstperson_{hand}hand'] = dict(rotation=[0,-90*sign,25*sign],translation=[1.13,3.2,1.13],scale=[.68]*3)
    return out

def staff_models(model, item, ref):
    """The grip at model Y=8 is the origin of the third-person stretch."""
    textures = {'shaft': 'minecraft:block/red_nether_bricks', 'gold': 'minecraft:block/gold_block',
                'silk': 'minecraft:block/red_wool', 'iron': 'minecraft:block/polished_blackstone',
                'light': 'minecraft:block/ochre_froglight_side', 'particle': '#gold'}
    parts = []
    def section(lo, hi, radius, material, turn=0):
        faces = {f: {'texture': '#' + material, 'uv': [0, 0, 8, min(16, max(2, (hi-lo)*2))]}
                 for f in ('north','east','south','west','up','down')}
        piece = {'from': [8-radius,lo,8-radius], 'to': [8+radius,hi,8+radius], 'faces': faces}
        if turn: piece['rotation'] = {'axis':'y', 'angle':turn, 'origin':[8,8,8]}
        parts.append(piece)
    section(6,32,.84,'shaft')
    section(6.95,9.35,.94,'iron')
    for y in (7.1,7.65,8.2,8.75):
        section(y,y+.22,.97,'silk')
    for y in (6.8,9.35,10,27.6,28.25):
        section(y,y+.18,1.03,'gold',45)
    section(28.5,30.5,.95,'iron')
    for y in (28.6,29.2,29.8):
        section(y,y+.28,1.07,'gold',45)
    for y in (6,30.5):
        section(y,y+.65,1.15,'gold')
        section(y+.2,y+.35,1.21,'light')
    section(31.15,31.8,1.02,'gold',45)
    section(31.8,32,.9,'light')
    def hands(grown):
        display = {}
        for side,sign in [('right',1),('left',-1)]:
            display['thirdperson_'+side+'hand'] = dict(rotation=[0,-90*sign,0],
                translation=[0,0,1.4],scale=[1.3,1.5,1.3])
            # The local view keeps a thin grip at the edge of the screen.
            display['firstperson_'+side+'hand'] = dict(rotation=[0,-90*sign,-14*sign],
                translation=[1.4,1.2,1], scale=[.87,1.32,.87] if grown else [.8,.82,.8])
        return display
    model('ruyi_staff', dict(textures=textures, elements=parts, display=hands(False)))
    model('ruyi_jingu_bang_grown', {'parent': N+':item/ruyi_staff', 'display':hands(True)})
    held = {'type':'minecraft:range_dispatch','property':'minecraft:custom_model_data','index':0,
            'entries':[{'threshold':1,'model':ref('ruyi_jingu_bang_grown')}], 'fallback':ref('ruyi_staff')}
    item('ruyi_jingu_bang', {'type':'minecraft:select','property':'minecraft:display_context',
        'cases':[{'when':['firstperson_lefthand','firstperson_righthand','thirdperson_lefthand','thirdperson_righthand'],
                  'model':held}], 'fallback':ref('ruyi_jingu_bang')})

def write(imgs):
    import shutil
    for old in ('textures/item', 'models/item', 'items'): shutil.rmtree(ASSETS / old, ignore_errors=True)
    for old in ('recipe', 'advancement/recipes'): shutil.rmtree(DATA / N / old, ignore_errors=True)
    (ASSETS / 'textures/item').mkdir(parents=True)
    tex = lambda k: {'layer0': f'{N}:item/{k}'}
    ref = lambda k: {'type': 'minecraft:model', 'model': f'{N}:item/{k}'}
    def model(k,d):
        path = ASSETS / f'models/item/{k}.json'
        if 'elements' in d and k != 'ruyi_staff':
            path.parent.mkdir(parents=True,exist_ok=True)
            path.write_text(json.dumps(d,separators=(',',':')).replace('{"from":','\n{"from":')+'\n')
        else: js(path,d)
    item = lambda k, m: js(ASSETS / f'items/{k}.json', {'model': m})
    for k, im in imgs.items(): im.save(ASSETS / f'textures/item/{k}.png')
    lang = {'itemGroup.eternia_relics.sacred_relics': 'Eternia • Sacred Relics'}
    for k, (name, grip, size) in HELD.items():
        lang[f'item.{N}.{k}'] = name
        if grip:
            if k == 'ruyi_jingu_bang': model(k, {'parent':'minecraft:item/handheld','textures':tex(k),'display':held(grip,size)})
            else: model(k, forged(k, imgs[k], held(grip,size)))
            item(k, ref(k))
    staff_models(model, item, ref)
    for k in ('houyi_bow', 'houyi_bow_pulling_0', 'houyi_bow_pulling_1', 'houyi_bow_pulling_2'): model(k, forged(k, imgs[k], bow_pose()))
    item('houyi_bow', {'type': 'minecraft:condition', 'property': 'minecraft:using_item', 'on_false': ref('houyi_bow'), 'on_true': {
        'type': 'minecraft:range_dispatch', 'property': 'minecraft:use_duration', 'scale': .05, 'fallback': ref('houyi_bow_pulling_0'),
        'entries': [{'threshold': .65, 'model': ref('houyi_bow_pulling_1')}, {'threshold': .9, 'model': ref('houyi_bow_pulling_2')}]}})
    def shield(turn, place, size):
        out = {}
        for hand, sign in (('right', 1), ('left', -1)):
            out[f'thirdperson_{hand}hand'] = {'rotation': [0, 90 * sign, 0], 'translation': [3, 0, 3], 'scale': [1.05] * 3}
            out[f'firstperson_{hand}hand'] = {'rotation': [0, turn * sign, 0], 'translation': place, 'scale': [size] * 3}
        return out
    model('aegis', forged('aegis', imgs['aegis'], shield(12, [.5, .5, 0], .6)))
    model('aegis_blocking', {'parent': N+':item/aegis', 'display': shield(0, [-4.5, 3, 0], .7)})
    item('aegis', {'type': 'minecraft:condition', 'property': 'minecraft:using_item', 'on_false': ref('aegis'), 'on_true': ref('aegis_blocking')})
    for k, name in PARTS.items(): lang[f'item.{N}.{k}'] = name; model(k, {'parent': 'minecraft:item/generated', 'textures': tex(k)}); item(k, ref(k))
    for k, name in SHATTERED.items():
        s = 'shattered_' + k; lang[f'item.{N}.{k}'] = 'Shattered ' + name
        model(s, {'parent': 'minecraft:item/handheld', 'textures': tex(s)}); item(k, ref(s))
    js(ASSETS / 'lang/en_us.json', lang)

    def unlock(k, items): js(DATA / N / f'advancement/recipes/{k}.json', {'parent': 'minecraft:recipes/root', 'criteria': {'has_material': {'trigger': 'minecraft:inventory_changed',
        'conditions': {'items': [{'items': items}]}}}, 'requirements': [['has_material']], 'rewards': {'recipes': [f'{N}:{k}']}})
    for k, (pattern, key, first) in RECIPES.items():
        assert set(''.join(pattern)) - {' '} == set(key), k
        js(DATA / N / f'recipe/{k}.json', {'type': 'minecraft:crafting_shaped', 'pattern': pattern, 'key': key, 'result': {'id': f'{N}:{k}', 'count': 1}}); unlock(k, first)
    js(DATA / N / 'tags/item/shattered.json', {'values': [f'{N}:{k}' for k in SHATTERED]})
    js(DATA / N / 'recipe/salvage_shattered_relic.json', {'type': 'minecraft:crafting_shapeless', 'ingredients': [f'#{N}:shattered'], 'result': {'id': C, 'count': 1}})
    unlock('salvage_shattered_relic', f'#{N}:shattered')

    new, old = [f'{N}:{k}' for k in HELD], {f'{N}:{k}' for k in list(SHATTERED) + list(HELD)}
    tables = DATA / 'eternia/loot_table'
    for f in ('satchels/legendary', 'satchels/mythic', 'fate/relic'):
        d = json.loads((tables / f'{f}.json').read_text())
        for pool in d['pools']:
            e = pool['entries']; at0 = next((i for i, x in enumerate(e) if x.get('name') in old), None)
            if at0 is None: continue
            rest = [x for x in e if x.get('name') not in old]
            # Twice as many relics as before in the legendary pool, so the other weights double and the odds stay the same.
            if len(e) != len(rest) + len(HELD):
                for x in rest: x['weight'] = x.get('weight', 1) * len(HELD) // len(SHATTERED)
            pool['entries'] = rest[:at0] + [{'type': 'minecraft:item', 'name': n, 'weight': 1} for n in new] + rest[at0:]
        (tables / f'{f}.json').write_text(json.dumps(d, indent=2))
    def tag(path, add):
        p = DATA / path; d = json.loads(p.read_text()) if p.exists() else {'replace': False, 'values': []}
        have = lambda v: v['id'] if isinstance(v, dict) else v
        d['values'] = [v for v in d['values'] if have(v) not in old] + [{'id': n, 'required': False} for n in add]; js(p, d)
    kind = 'eternia/tags/item/essence/kind/'
    tag(kind + 'relic.json', new); tag(kind + 'weapon.json', new)
    tag(kind + 'material.json', [f'{N}:{k}' for k in SHATTERED])
    blades = [f'{N}:{k}' for k in ('kusanagi', 'tyrfing', 'carnwennan', 'zomorrodnegar')]; bow, shield_ = f'{N}:houyi_bow', f'{N}:aegis'
    mc = 'minecraft/tags/item/'
    tag(mc + 'swords.json', blades); tag(mc + 'enchantable/bow.json', [bow]); tag(mc + 'enchantable/durability.json', [n for n in new if n not in blades])
    tag(mc + 'enchantable/sharp_weapon.json', [n for n in new if n not in blades + [bow, shield_]])
    print(len(HELD), 'relics,', len(SHATTERED), 'shattered,', len(imgs), 'sprites,', len(RECIPES) + 1, 'recipes')

if __name__ == '__main__':
    if '--sheet' in sys.argv:
        out = Path('docs/art'); sheet(out / 'sacred_relics_preview.png', {k: v[0] for k, v in HELD.items()}, 4)
        sheet(out / 'sacred_relics_remains_preview.png', {**PARTS, **{'shattered_' + k: 'Shattered ' + v for k, v in SHATTERED.items()}}, 4)
    else: write(build())
