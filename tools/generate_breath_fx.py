#!/usr/bin/env python3
"""Original cel-shaded dragon breath art, one 256x256 sheet per element. Writes assets/eternia/textures/fx/breath/.

Everything is drawn in five hard tones (ink, deep, mid, bright, hot) with an ink outline, like a cartoon cel.
Sheet layout (eternia.vfx.BreathDraw reads it by position):
  top half     four panels of 64x128, the pattern that rushes along the breath, from solid to full of holes.
               White and grey only: the game tints them with the tones. They tile along the flow and around the breath.
  bottom half  32x32 pictures: a row of flames burning out, a row of smoke puffs breaking up, a row of flying
               chunks, and a row with plain white, a stepped glow, a star, the element's own sign, and a ring.
Usage: python3 tools/generate_breath_fx.py [preview.png]
"""
import math, os, sys
import numpy as np
from PIL import Image, ImageDraw

OUT = os.path.join(os.path.dirname(os.path.abspath(__file__)), '..', 'src', 'main', 'resources', 'assets', 'eternia', 'textures', 'fx', 'breath')
# ink, deep, mid, bright, hot. Keep in step with eternia.vfx.BreathStyle. Elements follow docs/EFFECT_RULES.md.
TONES = {
    'fire':      '5a0f1c d4200f ff6a12 ffc22e fffbe0',
    'ice':       '12305e 2f8fdc 7fd8ff d2f8ff ffffff',
    'light':     'a5620f ffb52e ffe27a fff6c8 ffffff',
    'darkness':  'd6d2de 5a5566 262230 100d16 000000',      # inside out: a black heart with a pale rim
    'air':       '6f93a8 a9ccd8 d9eef2 f4ffff ffffff',
    'earth':     '2e1a10 6d4322 b07a3a e8b860 fff0c4',
    'water':     '0a1f5c 1450c8 2f93f0 8fe0ff ffffff',
    'lightning': '4a2a90 f0a000 ffd52e fff39a ffffff',
    'thunder':   '063a44 0f8a92 2cc9c9 9ffbf2 ffffff',
    'acid':      '23400a 5fae0a 9cf01a e0ff7a fbffe0',
    'psychic':   '5a1060 d42aa8 ff6fd0 ffc0ec ffffff',
    'poison':    '1c0830 4b1670 8232b4 c585ec f6e4ff',
}
W, H = 64, 128
C = 32

def rgb(h): return tuple(int(h[i:i + 2], 16) for i in (0, 2, 4))

# --- the rushing pattern -------------------------------------------------------------------------------------------
Y, X = np.mgrid[0:H, 0:W].astype(float)

def noise(cx, cy, seed, x=X, y=Y):
    """Smooth noise that repeats after one panel both ways: cx by cy cells."""
    g = np.random.default_rng(seed).random((cy, cx))
    u, v = (x / W * cx) % cx, (y / H * cy) % cy
    i, j = u.astype(int), v.astype(int); fu, fv = u - i, v - j
    fu, fv = fu * fu * (3 - 2 * fu), fv * fv * (3 - 2 * fv)
    a = lambda dj, di: g[(j + dj) % cy, (i + di) % cx]
    return (a(0, 0) * (1 - fu) + a(0, 1) * fu) * (1 - fv) + (a(1, 0) * (1 - fu) + a(1, 1) * fu) * fv

def cells(n, seed, stretch=1.):
    """Distances to the nearest and second nearest of n scattered points, wrapping round the panel."""
    p = np.random.default_rng(seed).random((n, 2)) * (W, H)
    d = []
    for px, py in p:
        dx = np.abs(X - px); dx = np.minimum(dx, W - dx)
        dy = np.abs(Y - py); dy = np.minimum(dy, H - dy)
        d.append(np.hypot(dx, dy / stretch))
    d = np.sort(np.array(d), axis=0)
    return d[0], d[1]

def flow(e, seed):
    warp = noise(4, 4, seed + 9) * 14
    if e == 'fire':      return noise(8, 5, seed, X + warp) * .65 + noise(16, 9, seed + 1, X + warp) * .35
    if e == 'ice':       a, b = cells(26, seed, 2.2); return b - a
    if e == 'light':     return noise(16, 2, seed) * .7 + noise(32, 3, seed + 1) * .3
    if e == 'darkness':  return noise(4, 4, seed, X + warp * 1.6, Y + warp) * .7 + noise(8, 8, seed + 1, X + warp) * .3
    if e == 'air':       return noise(7, 2, seed, X + Y / H * W + 5 * np.sin(Y / H * 2 * np.pi))
    if e == 'earth':     a, b = cells(34, seed, 1.3); return (b - a) + noise(16, 16, seed) * 2
    if e == 'water':     return 1 - np.abs(noise(6, 4, seed, X + warp + 6 * np.sin(Y / H * 4 * np.pi)) - .5) * 2 + .4 * noise(5, 3, seed + 2)
    if e == 'lightning': return -np.abs(((X + 9 * np.abs(((Y / 16) % 2) - 1) + 5 * noise(4, 16, seed) * 2) % 21.3333) - 10)
    if e == 'thunder':   return np.sin((Y + 3 * np.sin(X / W * 4 * np.pi)) / H * 2 * np.pi * 5) + .35 * noise(8, 8, seed)
    if e == 'acid':      a, b = cells(30, seed, 1.5); return -a + noise(8, 8, seed) * 3
    if e == 'psychic':   return np.sin((Y + 9 * np.sin(X / W * 6 * np.pi)) / H * 2 * np.pi * 6) + .5 * np.sin(X / W * 2 * np.pi * 4)
    if e == 'poison':    return noise(6, 6, seed, X + warp) * .6 + noise(12, 12, seed + 1) * .4

def panels(e):
    f = flow(e, 40 + list(TONES).index(e))
    rank = f.ravel().argsort().argsort().reshape(f.shape) / f.size      # 0..1, so every pattern has the same coverage
    out = np.zeros((H, 256, 4), np.uint8)
    for k, cover in enumerate((.94, .74, .5, .27)):
        on = rank > 1 - cover
        lit = rank > 1 - cover * .55
        p = out[:, k * W:(k + 1) * W]
        p[..., :3] = np.where(lit, 255, 205)[..., None]
        p[..., 3] = on * 255
    return out

# --- small pictures ------------------------------------------------------------------------------------------------
yy, xx = np.mgrid[0:C, 0:C] + .5

def shrink(m):
    p = np.pad(m, 1)
    return m & p[:-2, 1:-1] & p[2:, 1:-1] & p[1:-1, :-2] & p[1:-1, 2:]

def cel(mask, tones, light=None, steps=(.3, .58, .82)):
    """Fills a shape with hard tones, lit from the upper left, inside a one pixel ink line."""
    out = np.zeros((C, C, 4), np.uint8)
    if not mask.any(): return out
    inner = shrink(mask)
    if light is None:
        depth, m = np.zeros((C, C)), mask
        for _ in range(12): m = shrink(m); depth += m
        light = depth / max(1, depth.max()) * .75 + (1 - (xx + yy) / (2 * C)) * .5
    if inner.any():
        lo, hi = light[inner].min(), light[inner].max(); light = (light - lo) / max(1e-6, hi - lo)
    band = 1 + sum((light > s).astype(int) for s in steps)
    out[..., :3] = np.array(tones)[np.where(inner, band, 0)]
    out[..., 3] = mask * 255
    return out

def poly(*shapes):
    """A mask from polygons with points in 0..32."""
    img = Image.new('L', (C * 4, C * 4)); d = ImageDraw.Draw(img)
    for s in shapes: d.polygon([(x * 4, y * 4) for x, y in s], fill=255)
    return np.asarray(img.resize((C, C), Image.BOX)) > 110

def disc(x, y, r): return np.hypot(xx - x, yy - y) < r

def lick(e, k, tones):
    """A flame pointing up the picture, burning thinner and breaking apart from k = 0 to 7."""
    t = k / 7
    n = np.random.default_rng(7 + k // 3).random(8)
    straight = .25 if e in ('ice', 'light', 'lightning') else 1       # hard, straight tongues
    sway = np.sin(yy / 5 + k * .9) * (32 - yy) / 32 * 4 * straight
    def tongue(x, top, base, w):
        b = (yy - top) / (base - top)
        return (b > 0) & (b < 1.16) & (np.abs(xx - x - sway) < w * np.clip(b, 0, 1) ** .85 * np.sqrt(np.clip((1.16 - b) / .45, 0, 1)))
    m = tongue(16, 2 + 5 * t, 26 - 3 * t, 9.5 * (1 - .45 * t))
    m |= tongue(16 - 6 + 2 * t, 11 + 4 * n[0], 27 - 4 * t, 5 * (1 - .6 * t)) | tongue(16 + 6 - 2 * t, 8 + 5 * n[1], 27 - 4 * t, 5 * (1 - .6 * t))
    for i in range(k - 1):                                            # holes as it burns out, from the root up
        m &= ~disc(10 + n[i % 8] * 12, 31 - i * 3.6, 2 + 3 * t)
    light = 1 - np.hypot((xx - 16 - sway * .7) / 9, (yy - 23) / 17) - .35 * t
    return cel(m, tones, light, (.42, .66, .84))

def puff(e, k, tones):
    """A round cartoon cloud that opens and breaks into small balls from k = 0 to 7."""
    t = k / 7; g = np.random.default_rng(31); m = np.zeros((C, C), bool); light = np.zeros((C, C)) - 9
    for i in range(9):
        a = i * 2.4 + .5; d = (4.5 + 4.5 * t) * (0 if i == 0 else 1) * (.75 + .5 * g.random())
        r = (7.4 if i == 0 else 4.2 + 2 * g.random()) * (1 - max(0, t - .3) * 1.15) * (.72 + .28 * min(1, k / 2))
        x, y = 16 + math.cos(a) * d, 16 + math.sin(a) * d
        ball = disc(x, y, r)
        m |= ball
        light = np.where(ball, np.maximum(light, 1 - np.hypot(xx - x + r * .4, yy - y + r * .45) / max(.5, r * 1.5)), light)
    if t > .45: m &= ~disc(17, 17, 3 + 9 * (t - .45))
    return cel(m, tones, light, (.34, .6, .86))

def star(points, outer, inner, turn=0., x=16, y=16):
    return [(x + math.sin(math.pi * i / points + turn) * (outer if i % 2 == 0 else inner), y - math.cos(math.pi * i / points + turn) * (outer if i % 2 == 0 else inner)) for i in range(points * 2)]

def chunk(e, k, tones):
    g = np.random.default_rng(100 + k); s = .8 + .4 * g.random()
    turn = lambda pts, a: [(16 + (x - 16) * math.cos(a) - (y - 16) * math.sin(a), 16 + (x - 16) * math.sin(a) + (y - 16) * math.cos(a)) for x, y in pts]
    if e == 'ice':                                                    # long split crystals
        m = poly(turn([(16, 16 - 14 * s), (21, 13), (19, 16 + 12 * s), (13, 16 + 12 * s), (11, 12)], k * .3 - 1))
        return cel(m, tones, np.where((xx - 16) * math.cos(k * .3 - 1) + (yy - 16) * math.sin(k * .3 - 1) < 0, .95, .5) + (32 - yy) * .004, (.2, .6, .8))
    if e == 'earth':                                                  # boulders
        n = 7; m = poly([(16 + math.cos(i * 2 * math.pi / n + k) * (9 + 5 * g.random()), 16 + math.sin(i * 2 * math.pi / n + k) * (9 + 5 * g.random())) for i in range(n)])
        return cel(m, tones, 1 - (xx * .4 + yy * .9) / 40 + .22 * ((xx * .8 + yy * .4 + k * 3) % 9 < 2), (.3, .6, .97))
    if e == 'light': return cel(poly(star(4, 15 * s, 2.6, k * .2)), tones)
    if e == 'lightning':                                              # forked bolts
        m = poly(turn([(18, 1), (8, 17), (15, 16), (11, 31), (24, 12), (17, 13), (22, 2)], (k - 4) * .25)); return cel(m, tones)
    if e == 'air':                                                    # crescent blades
        r = 13; m = disc(16, 16, r) & ~disc(16 + 6 * math.cos(k * .8), 16 + 6 * math.sin(k * .8), r - 1.5); return cel(m, tones)
    if e == 'darkness':                                               # hollow moons
        m = disc(16, 16, 11 * s) & ~disc(16 + 5 * math.cos(k), 16 + 5 * math.sin(k), 6 * s); return cel(m, tones)
    if e in ('acid', 'poison') and k % 2:                              # bubbles with a glint
        r = 8 * s + 2; m = disc(16, 16, r); return cel(m, tones, .3 + .7 * disc(16 - r * .4, 16 - r * .4, r * .32) + .4 * ~disc(15, 15, r * .8), (.35, .7, .9))
    if e == 'thunder':                                                # pulses of sound: a ring inside a broken ring
        d = np.hypot(xx - 16, yy - 16); a = (np.arctan2(yy - 16, xx - 16) + k * .7) % (math.pi / 1.5)
        return cel((np.abs(d - 12.4) < 2.4) & (a > .55) | (np.abs(d - 5) < 2.2), tones)
    if e == 'psychic':                                                # triangles and rings
        if k % 2: d = np.hypot(xx - 16, yy - 16); return cel(np.abs(d - 9 * s) < 2.6, tones)
        a = turn([(16, 3), (28, 25), (4, 25)], k * .5); b = [(16 + (x - 16) * .42, 18 + (y - 18) * .42) for x, y in a]; return cel(poly(a) & ~poly(b), tones)
    # fire embers, water and acid drops: a tear with its point up
    r = 6.5 * s; return cel(disc(16, 20, r) | poly([(16, 20 - r * 2.5), (16 - r * .95, 20 - r * .2), (16 + r * .95, 20 - r * .2)]), tones)

def sign(e, k, tones):
    if e == 'poison':                                                 # a cartoon skull
        m = disc(16, 13, 10.5) | poly([(10, 20), (22, 20), (21, 28), (11, 28)])
        out = cel(m, tones, 1 - (xx + yy) / 60, (.2, .45, .62))
        eyes = disc(11.7, 14, 3) | disc(20.3, 14, 3) | poly([(16, 17), (14.4, 20.4), (17.6, 20.4)])
        for x in (13, 16, 19): eyes |= (np.abs(xx - x) < .6) & (yy > 24) & (yy < 28)
        out[eyes] = (*tones[0], 255); return out
    if e == 'psychic':                                                # an open eye
        m = disc(16, 26, 17) & disc(16, 6, 17); out = cel(m, tones, np.ones((C, C)) * .5 - yy * .001, (.1, .2, .3))
        out[disc(16, 16, 5.5)] = (*tones[1], 255); out[disc(16, 16, 2.7) | (disc(16, 16, 5.5) & ~disc(16, 16, 4.6))] = (*tones[0], 255); out[disc(14, 14, 1.4)] = (*tones[4], 255); return out
    if e == 'ice':                                                    # a snowflake
        m = np.zeros((C, C), bool)
        for i in range(6):
            a = i * math.pi / 3; ux, uy = math.sin(a), -math.cos(a); along = (xx - 16) * ux + (yy - 16) * uy; off = np.abs((xx - 16) * uy - (yy - 16) * ux)
            m |= (along > 0) & (along < 14) & (off < 1.7) | (along > 5) & (along < 12) & (np.abs(off - (along - 5) * .8) < 1.3) & (along < 10)
        return cel(m, tones, np.ones((C, C)) - yy * .01)
    if e == 'water':                                                  # a curling crest
        m = disc(15, 17, 13) & ~disc(19, 19, 8.5) | disc(22, 9, 4); return cel(m, tones, 1 - yy / 32 + .3 * (np.hypot(xx - 15, yy - 17) > 10))
    if e == 'darkness':
        m = disc(16, 16, 13); return cel(m, tones, np.hypot(xx - 16, yy - 16), (.3, .5, .99))
    return cel(poly(star(8 if k else 6, 15, 5.5, .2 * k)), tones)

def extras(e, tones):
    out = np.zeros((C, C * 8, 4), np.uint8)
    out[:, 0:C] = 255
    d = np.hypot(xx - 16, yy - 16) / 16
    out[:, C:2 * C, :3] = 255
    out[:, C:2 * C, 3] = np.clip(np.floor((1 - d) * 6) / 6, 0, 1) ** 1.4 * 255                    # stepped, not smooth
    out[:, 2 * C:3 * C] = np.where(poly(star(4, 15.5, 2.4))[..., None], 255, 0)
    out[:, 3 * C:4 * C] = sign(e, 0, tones); out[:, 4 * C:5 * C] = sign(e, 1, tones)
    out[:, 5 * C:6 * C] = np.where((np.abs(d - .84) < .1)[..., None], 255, 0)
    return out

def sheet(e):
    tones = [rgb(h) for h in TONES[e].split()]
    row = lambda draw: np.concatenate([draw(e, k, tones) for k in range(8)], axis=1)
    return Image.fromarray(np.concatenate([panels(e), row(lick), row(puff), row(chunk), extras(e, tones)]), 'RGBA')

def speed_lines(k, size=256):
    """Black-and-white manga lines that rush in from the edge of the screen; the middle stays clear."""
    g = np.random.default_rng(500 + k); big = size * 2
    img = Image.new('RGBA', (big, big)); d = ImageDraw.Draw(img); c = big / 2
    for i in range(64):
        a = (i + g.random() * .9) / 64 * 2 * math.pi; w = .008 + .026 * g.random() ** 2; r = c * (.62 + .42 * g.random())
        far = c * 1.6
        d.polygon([(c + math.cos(a) * r, c + math.sin(a) * r)] + [(c + math.cos(a + s * w) * far, c + math.sin(a + s * w) * far) for s in (-1, 1)], fill=(255, 255, 255, 255))
    a = np.asarray(img.resize((size, size), Image.BOX)).copy()
    a[..., :3] = 255
    return Image.fromarray(a, 'RGBA')

def edge(k, w=160, h=90):
    """Cartoon tongues licking in from the edges of the screen, hard-edged; drawn once per tone at growing sizes."""
    g = np.random.default_rng(900 + k); y, x = np.mgrid[0:h, 0:w] + .5
    a = np.arctan2((y - h / 2) / h, (x - w / 2) / w) / (2 * math.pi) + .5
    lick = np.zeros((h, w))
    for n, size in ((9, .5), (17, .32), (31, .18)):
        r = g.random(n + 1); r[-1] = r[0]; p = a * n; i = np.clip(p.astype(int), 0, n - 1); f = p - i
        lick += size * np.maximum(r[i] * (1 - f) ** 1.6, r[i + 1] * f ** 1.6)
    inward = np.maximum(np.abs(x - w / 2) / (w / 2), np.abs(y - h / 2) / (h / 2)) * .55 + np.hypot((x - w / 2) / (w / 2), (y - h / 2) / (h / 2)) * .45
    out = np.zeros((h, w, 4), np.uint8); out[..., :3] = 255; out[..., 3] = (inward > 1.04 - .5 * lick) * 255
    return Image.fromarray(out, 'RGBA')

if __name__ == '__main__':
    os.makedirs(OUT, exist_ok=True)
    made = {e: sheet(e) for e in TONES}
    for e, img in made.items(): img.save(os.path.join(OUT, e + '.png'))
    for k in range(4): speed_lines(k).save(os.path.join(OUT, f'rush_{k}.png')); edge(k).save(os.path.join(OUT, f'edge_{k}.png'))
    if len(sys.argv) > 1:
        board = Image.new('RGB', (256 * 4 + 50, 256 * 3 + 40), (96, 120, 100))
        for i, img in enumerate(made.values()): board.paste(img, (10 + i % 4 * 266, 10 + i // 4 * 266), img)
        board.resize((board.width * 3 // 2, board.height * 3 // 2), Image.NEAREST).save(sys.argv[1])
