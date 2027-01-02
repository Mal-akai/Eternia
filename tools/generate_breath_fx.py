#!/usr/bin/env python3
"""Original cartoon dragon breath art, one 512x1024 sheet of pixel art per element (the places below are in halves of a pixel). Writes assets/eternia/textures/fx/breath/.

Everything is drawn in five tones (ink, deep, mid, bright, hot) with an ink outline, like a cartoon cel, but as finely as
a painted film background: strands, facets, cracks, bubbles and foam inside every shape.
Sheet layout (eternia.vfx.BreathDraw reads it by position):
  0 to 1280     the pattern that rushes along the breath. Five rows of 256, one for each layer of the stream from ink to
                hot; in each row four panels of 256, from solid to full of holes. They tile along the flow and around it.
  1280 to 1792  128x128 pictures: a row of flames burning out, a row of smoke breaking up, a row of flying chunks, and a
                row with plain white, a soft glow, a star, the element's own sign twice, a ring, and two orbs of power.
  1792 to 2048  four 256x256 drawings of the flare at the mouth, shown in turn.
Usage: python3 tools/generate_breath_fx.py [preview.png] [elements]      needs numpy, scipy, pillow
"""
import math, os, sys
from multiprocessing import Pool
import numpy as np
from PIL import Image, ImageDraw
from scipy.ndimage import distance_transform_edt, gaussian_filter, map_coordinates
sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
import generate_fx_art as fx, pixel_art as pixel
from generate_fx_art import S, tiled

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
P = 256                       # one panel
C, U = 256, 8.                # one small picture while it is drawn (saved half as large), and its size in the units below: 32 across

def rgb(h): return tuple(int(h[i:i + 2], 16) for i in (0, 2, 4))

def ramp(tones, t, steps=3, soft=.16):
    """Tones by number (0 ink to 4 hot), in clean bands with a thin soft seam between them."""
    t = np.clip(t, 0, 4) * steps; i = np.floor(t); t = np.clip((i + S(t - i, .5 - soft, .5 + soft)) / steps, 0, 4); i = np.minimum(t.astype(int), 3); f = (t - i)[..., None]
    q = np.array(tones, float); return q[i] * (1 - f) + q[i + 1] * f

# --- the rushing pattern -------------------------------------------------------------------------------------------
Y, X = np.mgrid[0:P, 0:P].astype(float)

def at(a, y, x): return map_coordinates(a, (y % P, x % P), order=1, mode='grid-wrap')
def rank(f): return f.ravel().argsort().argsort().reshape(f.shape) / f.size          # 0..1, so every pattern has the same coverage

def cells(n, g, stretch=1.):
    """Nearest and second nearest of n scattered points, wrapping round the panel: distances, which one, and the way to it."""
    pts = g.random((n, 2)) * P; best = np.full((P, P), 1e9); second = best.copy(); who = np.zeros((P, P), int); ox = np.zeros((P, P)); oy = ox.copy()
    for i, (px, py) in enumerate(pts):
        dx = (X - px + P / 2) % P - P / 2; dy = ((Y - py + P / 2) % P - P / 2) / stretch; d = np.hypot(dx, dy); near = d < best
        second = np.where(near, best, np.minimum(second, d)); who = np.where(near, i, who); ox = np.where(near, dx, ox); oy = np.where(near, dy, oy); best = np.where(near, d, best)
    return best, second, who, ox, oy

def bubbles(n, g, small, large):
    """Bubbles that tile: their light (-1 where there is none)."""
    out = np.full((P, P), -1.)
    for _ in range(n):
        px, py, r = g.random() * P, g.random() * P, g.uniform(small, large); dx = (X - px + P / 2) % P - P / 2; dy = (Y - py + P / 2) % P - P / 2; d = np.hypot(dx, dy) / r
        v = .15 + .85 * S(d, .72, .92) * (1 - S(d, .94, 1.02)) + .9 * (1 - S(np.hypot(dx / r + .36, dy / r + .36), .12, .22)); out = np.where(d < 1, v, out)
    return out

def flow(e, g):
    """What the stream is made of: where it is thick (torn open from the thin places), its light and dark (about -1 to 1), and fine bright lines (0 to 1)."""
    big, mid, fine = tiled(P, P, 3, 4, g, 4), tiled(P, P, 6, 9, g, 4), tiled(P, P, 16, 22, g, 3)
    if e in ('fire', 'water', 'acid', 'poison', 'darkness'):
        long_ = {'fire': (3, 11), 'water': (2, 9), 'acid': (4, 7), 'poison': (4, 5), 'darkness': (3, 5)}[e]
        a = tiled(P, P, *long_, g, 4); b = tiled(P, P, long_[0] * 2, long_[1] * 2, g, 3); wx, wy = {'fire': (16, 22), 'water': (24, 14), 'acid': (18, 18), 'poison': (30, 30), 'darkness': (38, 34)}[e]
        a = at(a, Y + wy * mid, X + wx * big); b = at(b, Y + wy * mid, X + wx * big); vein = 1 - np.abs(b) * (2.4 if e == 'fire' else 1.7)      # bright seams where the noise turns over
        if e == 'fire': return a + .35 * b, .75 * a + .5 * fine * .5, S(vein, .55, 1)
        if e == 'water': foam = S(fine + .8 * a, .9, 1.4); return 1 - np.abs(a) + .3 * b, .5 * b - .6 * np.abs(a) + .25, np.maximum(S(vein, .62, .95), foam)
        if e == 'darkness': return 1 - np.abs(a) * 1.4 + .25 * b, .8 - 1.7 * np.abs(a) + .3 * b, S(vein, .72, 1) * .8
        bub = bubbles(46 if e == 'acid' else 26, g, 3, 15); return a + .3 * b + .5 * (bub > -.5), np.where(bub > -.5, bub * 1.1 - .2, .7 * a + .4 * b), np.where(bub > -.5, S(bub, .8, 1.2), S(vein, .7, 1) * .7)
    if e in ('ice', 'earth'):
        d, s, who, ox, oy = cells(46 if e == 'ice' else 60, g, 2.4 if e == 'ice' else 1.25); gap = s - d; tone = g.uniform(-1, 1, 70)[who]; tilt = g.uniform(-1, 1, (70, 2))[who]
        if e == 'ice':
            half = ox * tilt[..., 0] + oy * tilt[..., 1] * .6 > 0; scratch = 1 - S(np.abs((ox * tilt[..., 1] - oy * .4) % 11 - 5.5), 0, .8)
            return rank(gap) * .5 + .5 * rank(tone + .3 * mid), .55 * tone + np.where(half, .35, -.25) + .15 * fine, np.maximum(1 - S(gap, .8, 2.6), .45 * scratch * (tone > .1))
        lit = -(ox * .5 + oy * .8) / 16; grit = S(np.abs(fine), .9, 1.3); return rank(gap + 4 * mid) , .5 * tone + .8 * lit + .3 * fine - 1.6 * (1 - S(gap, 1.5, 5)) - .5 * grit, S(lit, .45, .8) * S(gap, 4, 6) * .8
    if e == 'light':
        a, b = tiled(P, P, 1, 14, g, 4), tiled(P, P, 1, 48, g, 2); return a + .4 * b, .6 * a + .5 * b, S(b + .4 * a, .7, 1.2)
    if e == 'air':
        turn = X + Y; a = at(tiled(P, P, 2, 9, g, 5), Y + 8 * big, turn + 14 * mid); b = at(tiled(P, P, 2, 34, g, 2), Y, turn + 10 * mid); return a + .3 * b, .5 * a + .5 * b, S(b + .5 * a, .7, 1.25)
    if e == 'lightning':
        wire = np.zeros((P, P))
        for k in range(4): n = at(tiled(P, P, 3 + k, 5 + 2 * k, g, 5), Y, X + 6 * fine); wire = np.maximum(wire, 1 - S(np.abs(n), .015, .10 + .02 * k))
        return gaussian_filter(wire, 9, mode='wrap') + .1 * big, .8 * gaussian_filter(wire, 5, mode='wrap') * 2 - .9 + .3 * mid, wire
    if e == 'thunder':
        w = np.sin((Y + 5 * big + 5 * np.sin(X / P * 4 * np.pi)) / P * 2 * np.pi * 5); w2 = np.sin((Y + 4 * mid) / P * 2 * np.pi * 25); return w + .3 * mid, .8 * w + .25 * w2, np.maximum(S(w, .9, .99), S(w2, .85, 1) * S(w, -.2, .5) * .7)
    a = np.sin(2 * np.pi * (Y / P * 4 + 1.1 * big)); b = np.sin(2 * np.pi * (Y / P * 4 + 3 * at(big, Y + 8 * mid, X)) * 2); return a + .5 * mid, .7 * a + .3 * b, S(np.abs(b), .93, 1)   # psychic: hypnotic contour lines

def panels(e, tones):
    """Five rows for the layers, four panels each. Holes have a drawn edge: a dark line, then a lit one."""
    out = np.zeros((5 * P, 4 * P, 4), np.uint8)
    for layer in range(5):
        g = np.random.default_rng(400 + 10 * list(TONES).index(e) + layer); thick, light, line = flow(e, g); r = rank(gaussian_filter(thick, 1, mode='wrap')); light = light / max(.4, np.abs(light).std() * 2)
        for k, cover in enumerate((.95, .76, .52, .29)):
            on = r - (1 - cover); wide = np.tile(on > 0, (3, 3)); d = distance_transform_edt(wide)[P:2 * P, P:2 * P]           # how far in from a hole
            tone = min(layer, 3.5) + .62 * np.clip(light, -1.15, 1.25) + .95 * line
            if layer == 0: tone = np.minimum(.35 * np.clip(light, 0, 1.3) + .5 * line, .9)                    # the outline stays dark, with a glint of the power inside
            if layer == 0 and e == 'darkness': tone = np.where(d < 3.2, 0, 1.7 + .6 * np.clip(light, -1, 1) - .9 * line)      # inside out: black smoke with a pale rim
            elif layer: tone = np.where(d < 2.6, max(0, layer - 1.6), np.where(d < 6, tone + .55, tone))
            if layer: tone = np.clip(tone, max(0, layer - 1.7), layer + 1.4)
            col = ramp(tones, tone); away, near = distance_transform_edt(~wide, return_indices=True); away = away[P:2 * P, P:2 * P]; near = near[:, P:2 * P, P:2 * P] % P; col = gaussian_filter(col, (.55, .55, 0), mode='wrap')
            sl = out[layer * P:(layer + 1) * P, k * P:(k + 1) * P]; sl[..., :3] = np.where((on > 0)[..., None], col, col[near[0], near[1]]); sl[..., 3] = np.clip(.1 + (d - away) * .3, 0, 1) * 255          # the game cuts at a tenth: a slope there keeps the edge smooth up close
    return out

# --- small pictures ------------------------------------------------------------------------------------------------
yy, xx = (np.mgrid[0:C, 0:C] + .5) / U
GRAIN = [tiled(C, C, 9, 9, np.random.default_rng(70 + i), 4) for i in range(8)]

def cel(mask, tones, light=None, steps=None, detail=.10, line=.85, rim=True):
    """Fills a shape with clean tones, lit from the upper left, inside an ink line that swells and thins, with a lit edge inside it."""
    if not mask.any(): return np.zeros((C, C, 4))
    d = distance_transform_edt(mask) / U; q = GRAIN[int(mask.sum()) % 8]
    if light is None: light = d / max(.1, d.max()) * .75 + (1 - (xx + yy) / 64) * .5
    inner = d > line; light = light + detail * q
    if inner.any(): lo, hi = np.percentile(light[inner], (2, 98)); light = (light - lo) / max(1e-6, hi - lo)
    if steps is None: tone = .75 + 3.3 * np.clip(light, 0, 1)
    else: tone = np.interp(np.clip(light, 0, 1), (0, *steps, 1), (.8, 1.6, 2.6, 3.5, 4))
    if rim: gy, gx = np.gradient(gaussian_filter(d, 3)); tone += .8 * S(gx * U + gy * U, .3, 1.1) * (1 - S(d, line + .5, line + 1.3))
    tone = np.where(d < line * (1 + .25 * q), .15 * S(d, 0, line), tone); return np.dstack([ramp(tones, tone), mask * 255.])

def cut(a):
    """Half as large, with clean edges and colour carried past them."""
    m = a[..., 3] > 127; near = distance_transform_edt(~m, return_indices=True)[1] if m.any() else None; c = a[..., :3][near[0], near[1]] if m.any() else a[..., :3]; q = np.dstack([c, a[..., 3]])
    q = q.reshape(C // 2, 2, C // 2, 2, 4).mean((1, 3)); q[[0, -1], :, 3] = 0; q[:, [0, -1], 3] = 0; return np.clip(q + .5, 0, 255).astype(np.uint8)

def poly(*shapes):
    """A mask from polygons with points in 0..32."""
    img = Image.new('L', (C, C)); d = ImageDraw.Draw(img)
    for s in shapes: d.polygon([(x * U, y * U) for x, y in s], fill=255)
    return np.asarray(img) > 110

def disc(x, y, r): return np.hypot(xx - x, yy - y) < r

_art = {}
def painted(name):
    """The pictures of a spell effect in tones (tools/pixel_art.py), made 64 pixels wide for this sheet."""
    if name not in _art:
        own = {'spray': pixel.spray, 'dust': pixel.dust, 'wisp': pixel.dark, 'flare': pixel.flare, 'pulse': pixel.pulse, 'spiral': pixel.mind, 'splat': pixel.burn, 'puff': pixel.gas}; was, pixel.M = pixel.M, 64
        if name in own: _art[name] = own[name]()
        else:
            got, save_ = [], fx.save; fx.save = lambda n, frames, cols: got.extend(frames); fx.ALL[name](); fx.save = save_
            _art[name] = pixel.fire(got) if name.startswith('fire') else pixel.blast(got) if name.startswith('boom') else pixel.plain(got, 64, 64, .6 if name == 'static' else .4)
        pixel.M = was
    return _art[name]
def coloured(t, m, tones, e):
    """Tones of a spell picture in the five colours of a breath. Smoke is the darkest two, and for darkness, which is inside out, the other way round."""
    k = np.where(t > 7, (t - 8) / 7 * 4, t / 7 * 4); k = 4 - k if e == 'darkness' else np.where(t > 7, k * .33, k); return np.dstack([shades(tones)[np.clip(np.round(k * 2), 0, 8).astype(int)], m * 255]).astype(np.uint8)
def shades(tones):
    """The five colours and four between them. Two that would mix to mud (the purple and gold of lightning) keep the darker one instead."""
    q = np.array(tones, float); wide = lambda c: c.max() - c.min(); out = [q[0]]
    for a, b in zip(q, q[1:]): mid = (a + b) / 2; out += [a if wide(mid) < .97 * min(wide(a), wide(b)) else mid, b]
    return np.array(out)
def crisp(a, tones, cut=.5):
    """A drawing at half its size in true pixels: nine colours, a little dither where two meet, hard edges."""
    h, w = a.shape[0] // 2, a.shape[1] // 2; q = a.astype(float).reshape(h, 2, w, 2, 4); k = q[..., 3:] + 1e-3; c = (q[..., :3] * k).sum((1, 3)) / k.sum((1, 3)); al = q[..., 3].mean((1, 3)) / 255; m = al > cut; pal = shades(tones)
    d = ((c[:, :, None] - pal) ** 2).sum(-1); two = np.argsort(d, -1)[..., :2]; near = np.take_along_axis(d, two, -1); share = near[..., 0] / np.maximum(near.sum(-1), 1e-6); pick = np.where(share > .5 - .22 * (pixel.dither((h, w)) + .5), two[..., 1], two[..., 0])
    return np.dstack([pal[pick], m * 255]).astype(np.uint8)

def inked(heat, alpha, tones, cover=.35, line=.55, gain=1.):
    """A painted picture turned into a cartoon drawing: clean tones, an ink line round it."""
    m = gaussian_filter(alpha, 1.5) > cover; d = distance_transform_edt(m) / U; tone = .7 + 3.6 * np.clip(heat * gain, 0, 1); tone = np.where(d < line, .1, np.where(d < line * 2.1, np.minimum(tone, 1.6), tone)); return np.dstack([ramp(tones, tone, 4), m * 255.])

def lick(e, k, tones):
    """A flame pointing up the picture, burning thinner and breaking apart from k = 0 to 7."""
    t = k / 7
    if e == 'darkness': return coloured(*painted('wisp')[3 + int(k * 1.5)], tones, e)
    if e not in ('ice', 'light', 'lightning', 'earth'):
        q, m = painted('fire_0' if e in ('fire', 'psychic') else 'fire_1')[(k * 3 + 2) % 32]; return coloured(q, m & (pixel.at(pixel.noise(77, 4), pixel.Y * 1.5, pixel.X * 1.5) > -2.6 + 3.4 * t), tones, e)
    n = np.random.default_rng(7).random(8)                               # hard, straight tongues
    def tongue(x, top, base, w): b = (yy - top) / (base - top); return (b > 0) & (b < 1.1) & (np.abs(xx - x) < w * np.clip(b, 0, 1) ** .85 * np.sqrt(np.clip((1.1 - b) / .4, 0, 1)))
    m = tongue(16, 1 + 5 * t, 27 - 3 * t, 7.5 * (1 - .5 * t))
    for i in range(5): m |= tongue(6 + 5 * i, 9 + 9 * n[i] + 4 * t, 29 - 4 * t, 3.6 * (1 - .6 * t))
    if t > .4: m &= GRAIN[5] < 1.5 - 1.5 * t
    return crisp(cut(cel(m, tones, 1 - np.hypot((xx - 16) / 9, (yy - 23) / 20) + .12 * np.sign(np.sin(xx * 1.4 + yy * .15)), (.36, .6, .8), .05, .5)), tones)

AIR = {'ice': 'frost', 'light': 'flare', 'darkness': 'wisp', 'air': 'gust', 'earth': 'dust', 'water': 'spray', 'lightning': 'static', 'thunder': 'pulse', 'acid': 'splat', 'psychic': 'spiral', 'poison': 'puff'}
def puff(e, k, tones):
    """What this breath leaves in the air, from k = 0 to 7: bubbles for poison, something else for every other one."""
    q, m = painted('boom_1')[3 + int(k * 2)] if e == 'fire' else painted(AIR[e])[2 + int(k * 1.7)]; return coloured(q, m, tones, e)

def orb(k, tones):
    """A ball of gathered power: a white heart, currents that wind round it, a drawn edge."""
    r = np.hypot(xx - 16, yy - 16) / 15; th = np.arctan2(yy - 16, xx - 16); w = np.sin(3 * th + 9 * r + k * 2.1 + 1.2 * GRAIN[k]); w2 = np.sin(5 * th - 13 * r + k + GRAIN[k + 3]); m = r < 1
    tone = 4.6 - 3.3 * r ** 1.5 + .55 * w * S(r, .1, .5) + .8 * S(w2, .8, 1) * S(r, .2, .6); tone = np.where(r > .94, .1, np.where(r > .88, 1., tone)); return np.dstack([ramp(tones, tone), m * 255.])

def flare(e, k, tones):
    """The flare at the mouth: long and short tongues round a white heart, split and streaked."""
    g = np.random.default_rng(300 + k); n = 13; a = np.arctan2(yy - 16, xx - 16) / (2 * np.pi) % 1; r = np.hypot(xx - 16, yy - 16) / 15.4; reach = np.zeros((C, C)); hard = e in ('ice', 'light', 'lightning', 'earth', 'thunder')
    bend = 0 if hard else .035 * np.sin(r * 5 + k * 1.7)
    for many, size, low in ((n, 1., .38), (29, .62, .3)):
        turn = g.random(); far = g.uniform(.55, 1, many); u = ((a + bend + turn) % 1) * many; i = u.astype(int) % many; s = 1 - np.abs(u % 1 * 2 - 1); reach = np.maximum(reach, low * size + (far[i] * size - low * size) * s ** (1.7 if hard else 1.35))
    m = r + .05 * GRAIN[k + 1] * S(r, .25, .6) + .035 * np.sin(r * 60 + 5 * GRAIN[k]) < reach; q = r / np.maximum(reach, .01); streak = np.sin((a + bend) * 2 * np.pi * 47 + 3 * GRAIN[k]) * S(r, .2, .5); tone = 4.7 - 3.6 * q ** 1.25 + .35 * streak + .2 * GRAIN[k + 2]; d = distance_transform_edt(m) / U
    return np.dstack([ramp(tones, np.maximum(tone, .7)), m * 255.])

def star(points, outer, inner, turn=0., x=16, y=16):
    return [(x + math.sin(math.pi * i / points + turn) * (outer if i % 2 == 0 else inner), y - math.cos(math.pi * i / points + turn) * (outer if i % 2 == 0 else inner)) for i in range(points * 2)]

def chunk(e, k, tones):
    if e in ('fire', 'darkness', 'psychic', 'light', 'air', 'poison', 'thunder'):   # a scrap torn from the stream, every one another shape
        g = np.random.default_rng(600 + k); a = g.uniform(0, 6.283); u = (pixel.X - 32) * np.cos(a) + (pixel.Y - 32) * np.sin(a); v = (pixel.Y - 32) * np.cos(a) - (pixel.X - 32) * np.sin(a); n1, n2 = pixel.at(pixel.noise(610 + k, 6), pixel.Y * 1.3, pixel.X * 1.3), pixel.at(pixel.noise(620 + k, 2.2), pixel.Y, pixel.X)
        thin = {'light': .30, 'air': .34, 'thunder': .42}.get(e, .58); f = 1 - np.hypot(u / 25, (v + 5 * np.sin(u / 8 + k)) / (25 * thin)) + .26 * n1 + .10 * n2; m = (f > .12) & (np.hypot(pixel.X - 32, pixel.Y - 32) < 30); return coloured(pixel.tones(f + .1 * n2 - .008 * v, m, .4), m, tones, e)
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
    return coloured(*painted({'fire': 'flare'}.get(e, AIR.get(e)))[5 + 2 * k], tones, e)

def extras(e, tones):
    d = np.hypot(xx - 16, yy - 16) / 16; white = np.full((C, C, 4), 255.); glow = white.copy(); glow[..., 3] = np.clip(1 - d, 0, 1) ** 2 * 255
    spark = white.copy(); spark[..., 3] = poly(star(4, 15.5, 2.4)) * 255; ring = white.copy(); ring[..., 3] = (np.abs(d - .84) < .08) * 255
    out = [q if q.shape[0] == 64 else cut(q) for q in (white, glow, spark, sign(e, 0, tones), sign(e, 1, tones), ring, orb(0, tones), orb(1, tones))]; out[0][..., 3] = 255
    q = glow.reshape(C // 2, 2, C // 2, 2, 4).mean((1, 3)); out[1] = q.astype(np.uint8); half = lambda a: a.reshape(64, 2, 64, 2, 4).mean((1, 3)).astype(np.uint8)
    for i in range(8): out[i] = crisp(out[i], tones) if i in (6, 7) else out[i] if i in (3, 4) else half(out[i]) if i == 1 else np.dstack([half(out[i])[..., :3] * 0 + 255, (half(out[i])[..., 3] > 127) * 255]).astype(np.uint8)
    return np.concatenate(out, 1)

def sheet(e):
    tones = [rgb(h) for h in TONES[e].split()]; row = lambda draw: np.concatenate([q if q.shape[0] == 64 else crisp(cut(q), tones) for q in (draw(e, k, tones) for k in range(8))], axis=1)
    flares = []
    for k in range(4):
        if e in ('ice', 'light', 'lightning', 'earth', 'thunder'):
            pixel.M = 128; q, m = pixel.flare(k + 2)[5]; pixel.M = 96; m[[0, -1]] = False; m[:, [0, -1]] = False; flares.append(coloured(q, m, tones, e)); continue
        f = flare(e, k, tones); m = f[..., 3] > 0; near = distance_transform_edt(~m, return_indices=True)[1]; f[..., :3] = f[..., :3][near[0], near[1]]; f[[0, -1], :, 3] = 0; f[:, [0, -1], 3] = 0; flares.append(crisp(np.clip(f + .5, 0, 255).astype(np.uint8), tones))
    return Image.fromarray(np.concatenate([crisp(panels(e, tones), tones, .3), row(lick), row(puff), row(chunk), extras(e, tones), np.concatenate(flares, 1)]), 'RGBA')

def speed_lines(k, size=1024):
    """Black-and-white manga lines that rush in from the edge of the screen; the middle stays clear."""
    g = np.random.default_rng(500 + k); big = size
    img = Image.new('RGBA', (big, big)); d = ImageDraw.Draw(img); c = big / 2
    for i in range(64):
        a = (i + g.random() * .9) / 64 * 2 * math.pi; w = .008 + .026 * g.random() ** 2; r = c * (.62 + .42 * g.random())
        far = c * 1.6
        d.polygon([(c + math.cos(a) * r, c + math.sin(a) * r)] + [(c + math.cos(a + s * w) * far, c + math.sin(a + s * w) * far) for s in (-1, 1)], fill=(255, 255, 255, 255))
    a = np.asarray(img.resize((320, 320), Image.BOX)).copy()   # pixels, like everything else
    a[..., :3] = 255; a[..., 3] = (a[..., 3] > 110) * 255
    return Image.fromarray(a, 'RGBA')

def edge(k, w=320, h=180):
    """Pixel tongues licking in from the edges of the screen; drawn once per tone at growing sizes. Light and dark strands inside."""
    g = np.random.default_rng(900 + k); y, x = np.mgrid[0:h, 0:w] + .5
    u, v = (x - w / 2) / (w / 2), (y - h / 2) / (h / 2); inward = np.maximum(np.abs(u), np.abs(v)) * .55 + np.hypot(u, v) * .45
    a = (np.arctan2(v, u) / (2 * math.pi) + .5 + .012 * np.sin(inward * 11 + k * 1.6)) % 1; lick = np.zeros((h, w))
    for n, size in ((9, .44), (17, .29), (31, .18), (67, .10)):
        r = g.random(n + 1); r[-1] = r[0]; p = a * n; i = np.clip(p.astype(int), 0, n - 1); f = p - i
        lick += size * np.maximum(r[i] * (1 - f) ** 1.6, r[i + 1] * f ** 1.6)
    d = inward - 1.04 + .5 * lick + .03 * np.tile(tiled(P, P, 20, 20, g, 3), (1, 2))[:h, :w]; strand = map_coordinates(tiled(P, P, 3, 60, g, 4), (inward * 160 % P, a * P), order=1, mode='grid-wrap')
    shade = .90 + .10 * S(strand, -.15, .05) - .16 * S(strand, .6, .75) - .14 * (1 - S(d, .012, .02))
    out = np.zeros((h, w, 4), np.uint8); out[..., :3] = (np.clip(np.round(shade * 12 + pixel.dither((h, w)) * .8) / 12, 0, 1) * 255)[..., None]; out[..., 3] = (d > 0) * 255
    return Image.fromarray(out, 'RGBA')

def save(img, name):
    p = os.path.join(OUT, name + '.png')
    if name in TONES: img = img.quantize(256, Image.Quantize.FASTOCTREE, dither=Image.Dither.NONE)      # few tones, so a palette costs nothing but saves most of the size
    img.save(p, optimize=True)
    with open(p + '.mcmeta', 'w') as f: f.write('{ "texture": { "blur": false, "clamp": true } }\n')

def make(e): img = sheet(e); save(img, e); return img

if __name__ == '__main__':
    os.makedirs(OUT, exist_ok=True); names = sys.argv[2:] or list(TONES)
    with Pool(4) as p: made = p.map(make, names, chunksize=1)
    for k in range(4): save(speed_lines(k), f'rush_{k}'); save(edge(k), f'edge_{k}')
    if len(sys.argv) > 1:
        board = Image.new('RGB', (522 * len(made), 1024), (96, 120, 100))
        for i, img in enumerate(made): board.paste(img, (i * 522, 0), img)
        board.save(sys.argv[1])
