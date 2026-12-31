"""Small lit pixel sculptures: every shape is drawn large, given a rounded height, lit from the top left,
brought down to 16 pixels and settled on six tones of its material. Layers keep a dark seam between them."""
import math
from functools import lru_cache
import numpy as np
from PIL import Image, ImageDraw, ImageFilter

N, S = 16, 12                    # icon size, fine pixels per pixel
INK = (13, 16, 27)
# Six tones from shadow to shine; the hue turns on the way up.
RAMPS = {k: [tuple(int(h[i:i + 2], 16) for i in (0, 2, 4)) for h in v.split()] for k, v in {
    'fire': '5a1526 9c2a24 d8501f f58a26 ffc445 fff3a6', 'black': '1b1026 3c1b45 6e2551 b03a4a f07a42 ffd98a',
    'ember': '45131c 7a2420 b53a22 e2652b f79a45 ffd78c', 'ice': '1f3569 2f5fa3 4b93d1 80c6ee b9ecfb f5ffff',
    'water': '12305e 1b4f8f 2378bd 39a9d9 77d8ec d8fbf8', 'bolt': '3b2470 6a3fb0 a271e0 d5a9f7 ffe98a fffbe0',
    'light': '6b4316 a8741f dba636 f7d45c ffee9c fffdea', 'dark': '1e1438 38215e 5b3490 8a56c2 bd8de6 ecd2fb',
    'leaf': '173a2c 24603a 3f8d3f 74b944 b2de62 eefbb0', 'earth': '35221b 5b3a26 8a5c36 b98549 dcb374 f8e3b4',
    'stone': '2b2d3a 474a5a 6b6e7c 9496a0 bfc0c2 ecebe2', 'wind': '24475a 3b7486 62a5ac 98d1cb ccefe2 f8fff8',
    'sound': '16394f 1f6577 2f9a9c 62c9b6 a9ebcf effff0', 'mind': '4a1c57 7e2f7d b54e9c df83b8 f7bcd2 fff0ef',
    'space': '1a1650 2f2c8a 4f51c4 7f8cf0 b3c8ff f0f8ff', 'time': '3d2a55 6b4b7e a5789a d8ab9f f5d9a8 fffbdc',
    'heal': '5c1838 97294c d04a62 f0817f fcb9a2 fff0d8', 'steel': '252c42 414d68 65768f 94a6b8 c5d3da f7fbfa',
    'gold': '54300f 8c5518 c48524 ecb63a fbde74 fff9cd', 'bone': '4d3b3a 7e6558 ab927a d2bd9c ece0c3 fffbee',
    'skin': '55282a 8a4836 bb7349 dfa06c f5cb9a ffeccb', 'wood': '32190f 55301b 80502a a9743f cf9e62 efcf98',
    'blood': '3b0a1c 6c1226 a01d2f d03a3c ee6d58 ffb396', 'tao': '0f3b45 146468 1f9488 48c7a8 95ecc6 eafff0',
    'acid': '1f3a12 3d6414 6b9418 a2c722 d9ee52 fbffc0', 'cloth': '3a1530 64203f 943048 c04c50 e07f62 f8c194',
    'ink': '10131f 1c2233 2c3550 465475 7083a3 aebfd2', 'rose': '5b1746 8f2562 c53f7d ea6f99 fba9b7 ffe6e0'}.items()}

def turn(pts, t):
    dx, dy, k, a, f = t; c, s = math.cos(math.radians(a)), math.sin(math.radians(a)); out = []
    for x, y in pts:
        x, y = (x - 8) * k * (-1 if f else 1), (y - 8) * k; out.append((8 + x * c - y * s + dx, 8 + x * s + y * c + dy))
    return out

def smooth(pts, closed=True, n=8):
    out = []; m = len(pts)
    for i in range(m if closed else m - 1):
        p = [pts[(i + j) % m] if closed else pts[min(m - 1, max(0, i + j))] for j in (-1, 0, 1, 2)]
        for q in range(n):
            u = q / n; out.append(tuple(.5 * (2 * p[1][d] + (p[2][d] - p[0][d]) * u + (2 * p[0][d] - 5 * p[1][d] + 4 * p[2][d] - p[3][d]) * u * u + (3 * p[1][d] - p[0][d] - 3 * p[2][d] + p[3][d]) * u ** 3) for d in (0, 1)))
    return out if closed else out + [pts[-1]]

# --- shapes: (kind, points, width from, width to, options) ---
def P(*pts, **o): return ('fill', list(pts), 0, 0, o)
def C(*pts, **o): return ('fill', smooth(list(pts)), 0, 0, o)
def E(x, y, rx, ry=None, **o):
    ry = ry or rx; return ('fill', [(x + rx * math.cos(i * math.pi / 18), y + ry * math.sin(i * math.pi / 18)) for i in range(36)], 0, 0, o)
def L(*pts, w=1.4, to=None, **o): return ('line', list(pts), w, w if to is None else to, o)
def W(*pts, w=1.4, to=None, **o): return ('line', smooth(list(pts), False), w, w if to is None else to, o)
def A(x, y, r, a, b, w=1.4, to=None, ry=None, **o):
    n = max(6, int(abs(b - a) / 8)); ry = ry or r
    return ('line', [(x + r * math.cos(math.radians(a + (b - a) * i / n)), y + ry * math.sin(math.radians(a + (b - a) * i / n))) for i in range(n + 1)], w, w if to is None else to, o)
def star(x, y, r, q, n=4, a=-90): return [(x + (r if i % 2 == 0 else q) * math.cos(math.radians(a + i * 180 / n)), y + (r if i % 2 == 0 else q) * math.sin(math.radians(a + i * 180 / n))) for i in range(2 * n)]

def raster(s, t):
    kind, pts, w, to, _ = s; im = Image.new('L', (N * S, N * S)); d = ImageDraw.Draw(im); pts = turn(pts, t)
    if kind == 'fill': d.polygon([(x * S, y * S) for x, y in pts], fill=255)
    else:
        run = [0.]
        for a, b in zip(pts, pts[1:]): run.append(run[-1] + math.dist(a, b))
        for (a, b, p, q) in zip(pts, pts[1:], run, run[1:]):
            n = max(1, int((q - p) * 3))
            for i in range(n + 1):
                u = i / n; r = (w + (to - w) * (p + (q - p) * u) / (run[-1] or 1)) * t[2] ** .5 * S / 2; x, y = (a[0] + (b[0] - a[0]) * u) * S, (a[1] + (b[1] - a[1]) * u) * S
                d.ellipse((x - r, y - r, x + r, y + r), fill=255)
    return im

def shade(im, o, r):
    m = np.asarray(im, float) / 255; h = np.asarray(im.filter(ImageFilter.GaussianBlur(r * S)), float) / 255 * r * 2.2
    gy, gx = np.gradient(h * S); gx, gy = gx / S * 1., gy / S * 1.
    k = 1 / np.sqrt(gx * gx * S * S + gy * gy * S * S + 1); lit = (gx * S * .62 + gy * S * .68 + .55) * k      # light from the top left
    y = np.linspace(.12, -.12, N * S)[:, None]
    return np.clip(.24 + .62 * lit + y + o.get('t', 0) * .2, 0, 1) * m, m

def down(a): return a.reshape(N, S, N, S).mean((1, 3))

@lru_cache(None)
def layer(name, mat, t):
    """One motif on its own: colours and coverage."""
    from motifs import MOTIFS
    rgb = np.zeros((N, N, 3)); cov = np.zeros((N, N), bool)
    for s in MOTIFS[name]:
        o = s[4]; im = raster(s, t); tone, m = shade(im, o, o.get('r', 1.1)); c = down(m); on = c >= o.get('min', (.42 if max(s[2:4]) * t[2] >= 1 else .3) if s[0] == 'line' else .36 if 'q' in o else .5)
        if o.get('cut'): cov &= ~on; continue
        q = np.clip(np.round(down(tone) / np.maximum(c, .01) * 5), 0, 5).astype(int)
        if 'q' in o: q[:] = o['q']
        rgb[on] = np.array(RAMPS[o.get('m') or mat], float)[q[on]]; cov |= on
    return rgb, cov

def grow(c):
    o = c.copy(); o[1:] |= c[:-1]; o[:-1] |= c[1:]; o[:, 1:] |= c[:, :-1]; o[:, :-1] |= c[:, 1:]; return o

def parse(word):
    """motif:material@dx,dy*scale<turn~ (~ mirrors it, ! leaves out the seam)"""
    seam = '!' not in word; word = word.replace('!', ''); flip = '~' in word; word = word.replace('~', '')
    turn_ = 0.; k = 1.; dx = dy = 0.
    if '<' in word: word, v = word.split('<'); turn_ = float(v)
    if '*' in word: word, v = word.split('*'); k = float(v)
    if '@' in word: word, v = word.split('@'); dx, dy = map(float, v.split(','))
    name, mat = word.split(':'); return name, mat, (dx, dy, k, turn_, flip), seam

def icon(spec):
    rgb = np.zeros((N, N, 3)); a = np.zeros((N, N), bool)
    for word in spec.split():
        name, mat, t, seam = parse(word); c, cov = layer(name, mat, t)
        if seam: rim = grow(cov) & ~cov; rgb[rim] = INK; a |= rim
        rgb[cov] = c[cov]; a |= cov
    return Image.fromarray(np.dstack([rgb, a * 255.]).astype('uint8'), 'RGBA')
