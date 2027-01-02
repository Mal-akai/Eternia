#!/usr/bin/env python3
"""Eternia's painted spell effects: moving pictures of fire, explosions, smoke, lightning, water, and detailed pictures of
ice, rock, blades, shock waves and cracks. All original. Writes assets/eternia/textures/fx/art/.

In these pictures grey is HEAT (0 = cold smoke or shadow, 1 = white-hot) and alpha is how thick it is. The game turns heat
into the tones of an element (shaders/core/glow_art.fsh), so one picture serves every element.

    python3 tools/generate_fx_art.py [names]      needs numpy, scipy, pillow
"""
import os, sys
from multiprocessing import Pool
import numpy as np
from PIL import Image, ImageDraw, ImageFilter
from scipy.ndimage import map_coordinates, gaussian_filter
sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
import pixel_art as pixel

OUT = os.path.join(os.path.dirname(os.path.abspath(__file__)), '..', 'src', 'main', 'resources', 'assets', 'eternia', 'textures', 'fx', 'art')


def S(x, a, b):
    t = np.clip((x - a) / (b - a), 0, 1); return t * t * (3 - 2 * t)

def small(heat, alpha, h, w):
    """Made smaller, the heat weighed by how thick it is, so edges keep their tone."""
    f = lambda q: np.asarray(Image.fromarray(q.astype(np.float32)).resize((w, h), Image.LANCZOS if q.shape[0] < 2 * h else Image.BOX))
    a = f(alpha); return np.clip(f(heat * alpha) / np.maximum(a, 1e-3), 0, 1), np.clip(a, 0, 1)

def spread(heat, alpha):
    """Heat carried a little past the edge, so smoothing never drags in black."""
    k = (alpha > .02).astype(np.float32); s = gaussian_filter(heat * k, 2) / np.maximum(gaussian_filter(k, 2), 1e-4)
    return np.where(k > 0, heat, s)

# How much a picture is smoothed before it is saved: the game draws it in flat tones, which want large clear shapes.
CALM = {'splash': 1.6, 'slash': 2.2, 'shock': 2.2, 'swirl': 3.5, 'beam': 1.6, 'rock': 1.6, 'ice': .8}

CRISP = ('puff', 'bolt', 'zap', 'shock', 'splash', 'slash')      # thin things: a sharp edge leaves room for only a thin outline
SOOTY = ('boom_0', 'boom_1', 'rock')                     # only these hold cold, grey tones

def save(name, frames, cols):
    """frames: list of (heat, alpha), all the same size, laid out in rows."""
    if name in CALM: m = 'wrap' if name in TILES + ('rock',) else 'nearest'; frames = [(gaussian_filter(e, CALM[name], mode=m), gaussian_filter(a, CALM[name] * .7, mode=m)) for e, a in frames]
    if name in CRISP: frames = [(e, np.clip((a - .46) * 4 if name in ('bolt', 'zap') else (a - .18) * 2.6, 0, 1)) for e, a in frames]
    if name not in SOOTY: frames = [(np.maximum(e, .31), a) for e, a in frames]
    if name in PIXEL: return save_pixels(name, PIXEL[name](frames), cols)
    h, w = frames[0][0].shape; rows = (len(frames) + cols - 1) // cols
    H = np.zeros((rows * h, cols * w)); A = np.zeros_like(H)
    for i, (e, a) in enumerate(frames):
        y, x = i // cols * h, i % cols * w; a = a.copy()
        if len(frames) > 1: a[0] = a[-1] = 0; a[:, 0] = a[:, -1] = 0      # neighbours never bleed into each other
        H[y:y + h, x:x + w] = spread(e, a); A[y:y + h, x:x + w] = a
    im = Image.merge('LA', [Image.fromarray((np.clip(q, 0, 1) * 255 + .5).astype(np.uint8)) for q in (H, A)])
    os.makedirs(OUT, exist_ok=True); p = os.path.join(OUT, name + '.png'); im.save(p, optimize=True)
    with open(p + '.mcmeta', 'w') as f: f.write('{ "texture": { "blur": true, "clamp": %s } }\n' % ('false' if name in TILES else 'true'))
    print(name, im.size, os.path.getsize(p) // 1024, 'KB')

TILES = ('beam', 'shock', 'surge', 'shaft', 'flow', 'gale', 'grit', 'zone', 'path')

def save_pixels(name, frames, cols):
    """frames: list of (tone, mask) in true pixels."""
    h, w = frames[0][0].shape; rows = (len(frames) + cols - 1) // cols; H = np.zeros((rows * h, cols * w), np.uint8); A = np.zeros_like(H)
    for i, (t, m) in enumerate(frames): y, x = i // cols * h, i % cols * w; H[y:y + h, x:x + w] = t * 16 + 8; A[y:y + h, x:x + w] = m * 255
    p = os.path.join(OUT, name + '.png'); Image.merge('LA', [Image.fromarray(q) for q in (H * (A > 0), A)]).save(p, optimize=True)
    with open(p + '.mcmeta', 'w') as f: f.write('{ "texture": { "blur": false, "clamp": %s } }\n' % ('false' if name in TILES else 'true'))
    print(name, (cols * w, rows * h), os.path.getsize(p) // 1024, 'KB')

def grid(h, w, cut=.5, top=7, lift=0., low=0): return lambda frames: pixel.plain(frames, h, w, cut, top=top, lift=lift, low=low)
# The pictures in pixel art and how each gets there. Glow.PIXEL names the same ones.
PIXEL = {'fire_0': pixel.fire, 'fire_1': pixel.fire, 'boom_0': pixel.blast, 'boom_1': pixel.blast, 'splash': grid(128, 128, lift=.3), 'shock': grid(48, 256, .4), 'beam': grid(128, 64, .4), 'rock': grid(128, 128, top=4), 'surge': grid(96, 192, .4),
         'dust': lambda _: pixel.dust(), 'spray': lambda _: pixel.spray(), 'wisp': lambda _: pixel.dark(), 'flare': lambda _: pixel.flare(), 'pulse': lambda _: pixel.pulse(), 'spiral': lambda _: pixel.mind(), 'orbit': lambda _: pixel.pull(), 'rift': lambda _: pixel.rift(), 'splat': lambda _: pixel.burn(),
         'petals': lambda _: pixel.mend(), 'puff': lambda _: pixel.gas(), 'hit': lambda _: pixel.knock(), 'swirl': grid(192, 192, .4), 'slash': grid(32, 192, .4),
         'frost': grid(96, 96, .4), 'static': grid(96, 96, .66, low=2), 'gust': grid(96, 96, .4, low=3), 'bolt': grid(192, 48, .3, low=2), 'zap': grid(128, 128, .25, low=2), 'ice': grid(128, 128, .5)}

# ---- fire ----
def fire(name, seed, wid):
    """A cartoon flame that burns for 32 pictures and begins again: curling tongues in nested tones, and licks that tear off and rise."""
    g = np.random.default_rng(seed); h, w = 320, 256; Y, X = np.mgrid[0:h, 0:w].astype(np.float32); y = (h - 14 - Y) / (h - 34); x = (X - w / 2) / (w / 2); T = 2 * np.pi; pics = []
    tongues = [(0, .98, .44 * wid / .16, 0)] + [(sd * g.uniform(.26, .34) * wid / .16, g.uniform(.52, .74), g.uniform(.22, .30) * wid / .16, g.uniform(0, 1)) for sd in (-1, 1)] + [(sd * g.uniform(.44, .54) * wid / .16, g.uniform(.26, .40), .17 * wid / .16, g.uniform(0, 1)) for sd in (-1, 1)]
    licks = [(g.uniform(-.24, .24), g.uniform(.45, .7), g.uniform(.05, .09), i / 4 + g.uniform(0, .1)) for i in range(4)]
    for f in range(32):
        q = f / 32; V = np.zeros((h, w), np.float32)
        bend = lambda c, p: c * (1 - .45 * np.clip(y, 0, 1)) + np.clip(y, 0, 1.2) ** 1.25 * (.20 * np.sin(T * (y * 1.05 - 2 * q + p)) + .07 * np.sin(T * (y * 2.3 - 4 * q + p * 3)))
        for c, tall, wide, p in tongues:
            top = tall * (.86 + .10 * np.sin(T * (2 * q + p)) + .05 * np.sin(T * (5 * q + p * 2))); u = np.clip(y / top, -.2, 1.2)
            half = wide * np.clip(1 - u, 0, 1) ** .72 * np.sqrt(np.clip((u + .06) / .42, 0, 1)) ; v = (1 - np.abs(x - bend(c, p)) / np.maximum(half, 1e-3)) * np.clip((1 - u) * 5, 0, 1); V = np.maximum(V, np.clip(v, 0, 1) * (1 - .35 * np.clip(u, 0, 1)))
        for c, start, r, p in licks:
            k = (2 * q + p) % 1; yy = start + .5 * k; rr = r * np.sin(np.pi * min(1, k * 1.15 + .12)) if k < .82 else 0
            if rr > .004: u = (y - yy) / (rr * 2.4); half = rr * 1.5 * np.sqrt(np.clip(1 - u * u, 0, 1)) * np.clip(1 - u * .55, 0, 2); V = np.maximum(V, np.clip(1 - np.abs(x - bend(c, p)) / np.maximum(half, 1e-3), 0, 1) * .62)
        a = np.clip(V * 5, 0, 1) * (np.abs(x) < .97); soft = gaussian_filter(V, 9) * .7 + V * .3; heat = .30 + .82 * soft - .34 * np.clip(y - .08, 0, 1) + .10 * np.exp(-((y - .16) / .16) ** 2) * S(soft, .3, .7)
        pics.append(small(gaussian_filter(np.clip(heat, .31, 1), 1.5), gaussian_filter(a, 1.2), 160, 128))
    save(name, pics, 8)

# ---- billows: explosions and smoke ----
class Cloth:
    """Billows in space: a round lump with this on it looks like a cauliflower of smoke."""
    def __init__(self, seed): self.g = np.random.default_rng(seed).random((48, 48, 48)).astype(np.float32)
    def __call__(self, x, y, z, octaves=4):
        o = 0; a = 1.; tot = 0
        for k in range(octaves):
            v = map_coordinates(self.g, ((x + k * 7.3) % 48, (y + k * 3.1) % 48, (z + k * 5.7) % 48), order=1, mode='grid-wrap')
            o = o + a * np.abs(2 * v - 1); tot += a; a *= .55; x, y, z = x * 2.03, y * 2.03, z * 2.03
        return o / tot

def lumps(n, puffs, cloth, rough=.5, scale=3.2):
    """Balls with billows on them, x y z radius age number, the picture being -1 to 1. Gives depth, height of the billow, nearness to the ball's edge."""
    Y, X = np.mgrid[0:n, 0:n].astype(np.float32); X = (X + .5) / n * 2 - 1; Y = (Y + .5) / n * 2 - 1
    Z = np.full((n, n), -9., np.float32); C = np.zeros((n, n), np.float32); Q = np.zeros_like(C)
    for x, y, z, r, age, i in puffs:
        R = r * 1.05; x0, x1 = int(max(0, (x - R + 1) / 2 * n)), int(min(n, (x + R + 1) / 2 * n + 2)); y0, y1 = int(max(0, (y - R + 1) / 2 * n)), int(min(n, (y + R + 1) / 2 * n + 2))
        if x1 <= x0 or y1 <= y0: continue
        dx, dy = (X[y0:y1, x0:x1] - x) / r, (Y[y0:y1, x0:x1] - y) / r; q = dx * dx + dy * dy; dz = np.sqrt(np.clip(1 - q, 0, 1))
        k = scale * (.55 + .45 * min(1, r * 4)); b = cloth(dx * k + i * 5.3, dy * k + i * 2.7, dz * k + i * 9.1 + age)
        rad = 1 - rough * (1 - b) * .75; q2 = q / (rad * rad); h = np.sqrt(np.clip(1 - q2, 0, 1)) * rad * r + z
        sl = (slice(y0, y1), slice(x0, x1)); up = (q2 < 1) & (h > Z[sl])
        Z[sl] = np.where(up, h, Z[sl]); C[sl] = np.where(up, b, C[sl]); Q[sl] = np.where(up, q2, Q[sl])
    return Z, C, Q

def shade(Z, n):
    """Soft light from the upper left."""
    ok = Z > -8; low = float(Z[ok].min()) if ok.any() else 0; z = gaussian_filter(np.where(ok, Z, low), n / 220)
    gy, gx = np.gradient(z * n / 2); return np.clip((gx * .5 + gy * .75 + .55) / np.sqrt(gx * gx + gy * gy + 1) / 1.05, 0, 1)

def boom(name, seed):
    """An explosion: white-hot, then a glowing crust that cracks and cools to smoke, with fingers flung out."""
    n, frames = 192, 24; ss = n * 2; g = np.random.default_rng(seed); cl = Cloth(seed); P = []
    for i in range(46):
        v = g.standard_normal(3); v /= np.linalg.norm(v); P.append((v, g.uniform(.25, 1) ** .7 * .72, g.uniform(.15, .32), 0, i))
    for s in range(17):
        th = s / 17 * 6.283 + g.uniform(-.25, .25); v = np.array([np.cos(th), np.sin(th) * .95 - .1, g.uniform(-.2, .6)]); far = g.uniform(.72, 1.0); bend = g.uniform(-.25, .25)
        for j in range(16): u = (j + 1) / 16; P.append((v + np.array([-v[1], v[0], 0]) * bend * u * u, far * u, .17 * (1 - u) ** .8 * g.uniform(.75, 1.25) + .012, .01 + u * .25, 60 + s * 16 + j))
    yy, xx = np.mgrid[0:ss, 0:ss] / ss * 2 - 1; r = np.hypot(xx, yy); pics = []
    for f in range(frames):
        t = (f + 1) / frames; e = max(1 - (1 - t) ** 4.5, .2); puffs = []
        for v, d, rad, late, i in P:
            q = d * e; puffs.append((v[0] * q, v[1] * q - .06 * t * t, v[2] * q * .8, rad * min(1, .35 + 1.1 * e) * (1.12 if late == 0 else 1 - .6 * S(t, .3, .9)), t * 1.1 + late, i))
        Z, C, Q = lumps(ss, puffs, cl, .16, 1.5); L = gaussian_filter(shade(Z, ss), 2)
        ball = 1 - S(Q, .55, 1.)                                                                  # each billow a clean round shape with a darker seam round it
        heat = 1.02 - .84 * S(t, .02, .85) + .42 * (L - .55) - (.10 + .16 * S(t, 0, .4)) * (1 - ball) - .26 * S(r, .15, .95) * S(t, 0, .3)
        heat = np.maximum(heat, .02 + .30 * L * (.5 + .5 * ball))                                 # cold smoke, lit from above
        hole = cl(xx * 3.5 + seed, yy * 3.5 + 9, np.full((ss, ss), t * 1.5 + seed, np.float32))   # and it tears apart
        gone = S(t, .45, 1.25) * 1.2; a = (Z > -8) * np.clip((gaussian_filter(hole, 5) * 1.1 + .25 * (1 - r) + .16 - gone) * (6 - 3.5 * t), 0, 1) * (1 - S(r, .93, 1.))
        heat = gaussian_filter(heat, 1.5); a = gaussian_filter(a, 3)
        pics.append(small(np.clip(heat, 0, 1), a, n, n))
    save(name, pics, 6)

def puff(name, seed):
    """A ball of smoke that swells, turns over and comes apart."""
    n, frames = 128, 16; ss = 256; g = np.random.default_rng(seed); cl = Cloth(seed); P = []
    for i in range(16):
        v = g.standard_normal(3); v /= np.linalg.norm(v); P.append((v, g.uniform(.2, 1) ** .6 * .60, g.uniform(.34, .56), i))
    yy, xx = np.mgrid[0:ss, 0:ss] / ss * 2 - 1; r = np.hypot(xx, yy); pics = []
    for f in range(frames):
        t = (f + .5) / frames; e = .6 + .4 * t ** .6
        Z, C, Q = lumps(ss, [(v[0] * d * e, v[1] * d * e - .05 * t, v[2] * d * e, q * (.75 + .3 * t), t * 1.4, i) for v, d, q, i in P], cl, .14, 1.4); L = shade(Z, ss)
        L = gaussian_filter(L, 5); heat = .36 + .62 * L * (1 - .45 * S(Q, .5, 1)) - .10 * S(Q, .6, 1)
        hole = cl(xx * 3 + 4, yy * 3 + 9, np.full((ss, ss), t * 1.6 + 2, np.float32)); a = (Z > -8) * np.clip((hole * 1.0 + .55 * (1 - r) + .16 - 1.2 * S(t, .3, 1.15)) * 2, 0, 1) * np.exp(-(r / .66) ** 4) * (1 - .6 * S(gaussian_filter(Q, 3), .5, 1.)) * (1 - S(r, .9, 1.))
        pics.append(small(gaussian_filter(heat, 3), gaussian_filter(a, 3), n, n))
    save(name, pics, 4)

# ---- what each element leaves in the air: a picture of its own for every one, never one cloud in other colours ----
class Ink:
    """A small drawing table, 32 across from the middle (-16 to 16), y down. Later shapes cover earlier ones; heat is the tone."""
    N, K = 128, 4
    def __init__(self): n = self.N * self.K; self.h, self.m = Image.new('L', (n, n), 90), Image.new('L', (n, n)); self.dh, self.dm = ImageDraw.Draw(self.h), ImageDraw.Draw(self.m); self.u = n / 32.
    def _p(self, pts): return [((x + 16) * self.u, (y + 16) * self.u) for x, y in pts]
    def poly(self, pts, heat): q = self._p(pts); self.dm.polygon(q, fill=255); self.dh.polygon(q, fill=int(255 * heat))
    def disc(self, x, y, r, heat):
        if r > .05: q = [v for pt in self._p([(x - r, y - r), (x + r, y + r)]) for v in pt]; self.dm.ellipse(q, fill=255); self.dh.ellipse(q, fill=int(255 * heat))
    def hole(self, pts): self.dm.polygon(self._p(pts), fill=0)
    def stroke(self, pts, w0, w1, heat, mark=True):
        """A brush stroke, from one width to another, or with a width for every point."""
        q = self._p(pts); n = len(q)
        for i, (x, y) in enumerate(q):
            r = (w0[i] if isinstance(w0, list) else w0 + (w1 - w0) * i / max(1, n - 1)) * self.u / 2
            if r < .6: continue
            for d, f in ((self.dm, 255), (self.dh, int(255 * heat))) if mark else ((self.dh, int(255 * heat)),):
                d.ellipse([x - r, y - r, x + r, y + r], fill=f)
                if i: d.line([q[i - 1], (x, y)], fill=f, width=max(1, round(2 * r)))
    def done(self):
        h, m = np.asarray(self.h) / 255., np.asarray(self.m) / 255.; return small(gaussian_filter(h, 1.5), gaussian_filter(m, 5.5), self.N, self.N)

def polar(r, a, x=0, y=0): return x + r * np.cos(a), y + r * np.sin(a)
def turned(pts, a, x=0, y=0, s=1.): c, d = np.cos(a) * s, np.sin(a) * s; return [(x + p * c - q * d, y + p * d + q * c) for p, q in pts]
def curl(x, y, r, turns, a, flip=1, n=40): return [polar(r * (1 - .86 * i / n), a + flip * turns * 6.283 * i / n, x, y) for i in range(n + 1)]
def leave(t, late=.55): return 1 - S(t, late, 1.)

def air(name):
    """Sixteen pictures of one of them, from its birth to its end."""
    T = 2 * np.pi; pics = []; g0 = sum(map(ord, name))
    for f in range(16):
        t = (f + .5) / 16; g = np.random.default_rng(g0); k = Ink(); grow = min(1, (t / .22)) ** .6; end = leave(t); R = lambda a, b: g.uniform(a, b)
        if name == 'frost':                                             # a frost flower: six feathered arms that break off and drift apart
            for i in range(6):
                a = T * i / 6 + .25 + .25 * t; off = 6 * S(t, .5, 1); L = 13 * grow * (.55 + .45 * end); cx, cy = polar(off, a)
                arm = [(0, 0), (L * .3, -1.5 * end - .2), (L, 0), (L * .3, 1.5 * end + .2)]
                for q, z in ((.38, .42), (.62, .32)):
                    for sd in (-1, 1): bx, by = polar(L * q, a, cx, cy); k.poly(turned([(0, -.75 * end), (L * z, 0), (0, .75 * end), (-.6, 0)], a + sd * .95, bx, by), .6)
                k.poly(turned(arm, a, cx, cy), .74); k.poly(turned([(0, 0), (L * .3, -1.5 * end), (L, 0)], a, cx, cy), .95)
            if t < .6: k.poly([polar(3.2 * grow, T * i / 6 + .25 + T / 12) for i in range(6)], .9)
        elif name == 'static':                                          # short forked sparks that jump to a new place every other picture
            h = np.random.default_rng(g0 + f // 2)
            for i in range(5):
                a = T * (i + h.uniform(-.3, .3)) / 5; r0 = 2.5 + 5 * t; p = [polar(r0 + j * (1.3 + .8 * grow), a + h.uniform(-.3, .3) * (1 if j % 2 else -1), 0, 0) for j in range(5)]
                k.stroke(p, 2.1 * end + .5, .8 * end + .5, .62); k.stroke(p, 1.1 * end, .5 * end, .98)
                b = p[2]; q = [b, polar(3, a + .9, *b), polar(4.6, a + .5, *b)]; k.stroke(q, 1.7 * end + .4, .9 * end + .4, .62); k.stroke(q, .8 * end, .4 * end, .98)
        elif name == 'spray':                                           # the crest of a wave curling over, foam on its back, drops ahead of it
            a = -.5 + 1.5 * t; r = 12 * grow; w = end
            out = [polar(r, T * (.47 + .62 * i / 40) + a) for i in range(41)]; inn = [polar(r * (.98 - .62 * np.sin(np.pi * min(1, i / 30)) ** .8 * w - .02), T * (.47 + .62 * i / 40) + a, .5, .6) for i in range(41)]
            k.poly(out + inn[::-1], .46); mid = [((x0 * .55 + x1 * .45), (y0 * .55 + y1 * .45)) for (x0, y0), (x1, y1) in zip(out, inn)]; k.poly(out + mid[::-1], .62); k.stroke(mid[6:34], .2, .9 * w, .78, False)
            for i in range(9): x, y = out[6 + i * 4]; k.disc(x, y, (1.9 - .1 * abs(i - 5)) * w * R(.8, 1.15), .96)
            for i in range(7): x, y = polar(r * R(.5, 1.0) + 5 * t, a + R(.2, 1.6)); k.disc(x, y + 7 * t * t, R(.6, 1.3) * end, .7)
        elif name == 'dust':                                            # kicked-up dust: a low rolling bank with scrolls in it, flat underneath, pebbles over it
            L = [(-10, 4.6), (-5.2, 6.6), (.5, 7.6), (6, 6.2), (10.6, 4.2)]
            for pas in range(2):
                for i, (x, r) in enumerate(L):
                    x *= .6 + .45 * grow; r = r * grow * (1 - .75 * S(t, .45 + .08 * (i % 3), 1)); y = 8 - r * .72 - 2 * t
                    if pas == 0: k.disc(x, y, r, .42)
                    else: k.disc(x - r * .12, y - r * .2, r * .74, .60); k.stroke(curl(x + .1 * r, y - .05 * r, r * .5, 1.15, 2.4 + i, 1 if i % 2 else -1), .9 * end + .1, .3, .33, False)
            k.hole([(-16, 8.6), (16, 8.6), (16, 16), (-16, 16)])
            for i in range(6): x = R(-11, 11); y = 2 - R(6, 13) * 4 * t * (1 - t) * 1.1; z = R(.7, 1.4) * end; k.poly(turned([(-z, -z * .6), (z * .3, -z), (z, .2 * z), (-.2 * z, z)], R(0, 6) + 5 * t, x, y), .5)
        elif name == 'gust':                                            # wind: long strokes that end in a curl, running on and letting go of their tails
            for i, (y, z, r, v) in enumerate(((-6, 4, 4.2, -1), (1, 8, 5, -1), (8, 2, 3.4, 1))):
                line = [(-15 + (z + 15) * j / 30, y + .8 * np.sin(j / 6 + i)) for j in range(31)]; c = [(z + np.sin(v * 0 + th) * r * (1 - .8 * th / 7.5), y + v * r - v * np.cos(th) * r * (1 - .8 * th / 7.5) - v * r * 0) for th in np.linspace(0, 7.5, 46)]
                p = line + c; lo, hi = int(len(p) * S(t, .4, 1.05)), int(len(p) * min(1, .15 + t * 2)); p = p[lo:hi]
                if len(p) > 3: k.stroke(p, .5, 2.5 * end + .4, .5); k.stroke(p, .2, 1.2 * end + .2, .9)
        elif name == 'flare':                                           # light: a fan of long and short rays round a bright heart that opens
            r0 = 6.5 * S(t, .3, 1)
            for z, e in ((1, .58), (.72, .97)):
                for i in range(12):
                    a = T * i / 12 + .3 * t; L = (15.5 if i % 3 == 0 else 9.5) * grow * (.55 + .45 * end) * (.5 + .5 * z); w = (.17 if i % 3 == 0 else .2) * z * (.25 + .75 * end); b = max(r0, 3.6 * grow)
                    if L > b: k.poly([polar(r0 if r0 > 1 else 0, a), polar(b, a - w * 1.5), polar(L, a), polar(b, a + w * 1.5)], e)
            if r0 < 3: k.disc(0, 0, 4.6 * grow, .97); k.hole([polar(r0, T * q / 20) for q in range(20)]) if r0 > .2 else None
            for i in range(5): x, y = polar(R(7, 13) * (.6 + .5 * t), R(0, T)); z = R(1.2, 2.1) * np.sin(np.pi * t); k.poly([(x, y - z * 1.6), (x + z * .6, y), (x, y + z * 1.6), (x - z * .6, y)], .98)
        elif name == 'wisp':                                            # darkness: claws of shadow, thick in the middle and sharp at both ends, that climb, hook over and tear
            for i, (x, v, h, fat) in enumerate(((-7, -1, 17, 4.6), (1.5, 1, 25, 6.2), (8, 1, 14, 4), (-2.5, -1, 11, 3.4))):
                h *= grow; n = 44; p = []; lo = S(t, .4, 1)
                for j in range(n + 1): u = j / n; th = max(0, u - .55) / .45; p.append((x + v * (2.2 * np.sin(u * 4.5 + 3.5 * t + i) * u + 6.5 * th * th), 14 - 5 * t - h * (u if u < .8 else .8 + .2 * np.sin((u - .8) / .2 * 2.6) * .5)))
                w = [max(0., fat * np.sin(np.pi * (j / n) ** .75) ** 1.7 * (1 + .22 * np.sin(j * .55 + 2 * i)) * (1 - .9 * lo) * (1 - .55 * lo * (1 + np.sin(j * .9 + i)))) for j in range(n + 1)]
                k.stroke(p, w, 0, .40); k.stroke([(a - v * .5, b) for a, b in p], [q * .42 for q in w], 0, .58, False)
        elif name == 'pulse':                                           # sound: broken rings running outward
            for i in range(3):
                u = t * 1.35 - i * .22
                if not 0 < u < 1: continue
                r = 2 + 13 * u; w = 2.6 * (1 - u) + .35
                for j in range(4): a = T * j / 4 + i * .8; p = [polar(r, a + (q / 20 - .5) * 1.12) for q in range(21)]; k.stroke(p, w, w, .55); k.stroke(p, w * .4, w * .4, .95)
        elif name == 'hit':                                             # a blow: a hard jagged star, hollow in a moment
            n = 8; far = [(1. if i % 2 else .66) * R(.8, 1.) for i in range(n)]; r = 15.5 * grow * (1 + .1 * t); lean = [R(-.14, .14) for _ in range(n)]
            star = lambda z, low: [polar(r * z * (far[j // 2] if j % 2 == 0 else low), T * (j + (2 * lean[j // 2] if j % 2 == 0 else 0)) / (2 * n)) for j in range(2 * n)]
            for z, e in ((1, .5), (.8, .74), (.6, .97)): k.poly(star(z, .36), e)
            o = S(t, .42, .95)
            if o > .05:                                                 # it splits into the tips of its rays
                k.hole([polar(15 * o ** 1.3, T * q / 24) for q in range(24)])
        elif name == 'splat':                                           # acid: a thrown splash, fat drips running down from it, eaten through by holes
            far = [R(.55, 1.) for _ in range(9)]; r = 12.5 * grow; drop = 7 * S(t, .15, 1); rim = []
            for q in range(108):
                u = q / 12; i = int(u); c = (1 - np.cos(T * (u - i))) / 2; a = T * u / 9; z = r * (.50 + (far[i] - .42) * c ** 2.2); x, y = polar(z, a); rim.append((x, y * .8 + (drop * far[i] * c ** 3 if y > 0 else 0)))
            k.poly(rim, .46); k.poly([(x * .74 - .7, y * .7 - .9) for x, y in rim], .62); k.stroke([polar(4.3 * grow, a, -.4, -.2) for a in np.linspace(3.3, 4.9, 12)], [1.5 * grow * np.sin(np.pi * (j + .5) / 12) for j in range(12)], 0, .97)
            for i in range(5): a = R(-2.9, -.2); x, y = polar(r * R(.75, 1.15), a); y += 12 * t * t; z = R(.7, 1.4) * end; k.poly([(x, y - 2.4 * z), (x + z, y), (x + .6 * z, y + z), (x - .6 * z, y + z), (x - z, y)], .7)
            for i in range(7): x, y = polar(R(1, 7), R(0, T)); z = R(1.6, 4.2) * S(t, .38 + .05 * i, 1.0) * 1.5; k.hole([polar(z, T * q / 16, x, y) for q in range(16)])
        elif name == 'petals':                                          # healing and nature: leaves carried round and up
            for i in range(7):
                a = T * i / 7 + 1.6 * t; r = (4 + 8.5 * t ** .7) * R(.75, 1.15); x, y = polar(r, a); y = y * .75 - 4 * t; z = R(3.6, 5.2) * grow * (.35 + .65 * end); b = a + 1.1 + .5 * np.sin(6 * t + i)
                leaf = [(z * (2 * q / 12 - 1), .46 * z * np.sin(np.pi * q / 12) ** .8) for q in range(13)]; k.poly(turned(leaf + [(p, -q) for p, q in leaf[::-1]], b, x, y), .5); k.poly(turned(leaf, b, x, y), .74); k.stroke(turned([(-z * .8, 0), (z * .8, 0)], b, x, y), .45, .3, .95, False)
        elif name == 'spiral':                                          # mind: a turning hypnotic spiral
            for a0, e in ((0, .52), (np.pi, .92)):
                lo = S(t, .5, 1); p = [polar(14 * grow * u, a0 + 11 * u - 7 * t) for u in np.linspace(.04 + .9 * lo, 1, 90)]; k.stroke(p, .7, 3.0 * end + .2, e)
        elif name == 'orbit':                                           # gravity: a dark heavy ball with a tilted ring and little moons
            r = 6.2 * grow * (1 - .8 * S(t, .6, 1)); ring = lambda q, s=1.: turned([(13.5 * s * np.cos(q) * grow, 4.1 * s * np.sin(q) * grow)], -.38)[0]
            w = 1.7 * end + .15; k.stroke([ring(q) for q in np.linspace(np.pi, T, 30)], w, w, .6); k.disc(0, 0, r, .40); k.disc(-r * .22, -r * .25, r * .66, .54); k.disc(-r * .4, -r * .42, r * .24, .92)
            k.stroke([ring(q) for q in np.linspace(0, np.pi, 30)], w, w, .78)
            for i in range(3): x, y = ring(T * i / 3 + 5 * t, 1.08); k.disc(x, y, (1.7 - .3 * i) * (.3 + .7 * end), .95)
        elif name == 'rift':                                            # space: a pane of the sky broken into splinters, stars between them
            cuts = [T * i / 8 + R(-.2, .2) for i in range(8)]
            for i in range(8):
                a0, a1 = cuts[i], cuts[(i + 1) % 8] + (T if i == 7 else 0); mid = (a0 + a1) / 2; off = .5 + 7.5 * t ** 1.3; r1, r2 = R(7, 11) * grow, R(7, 11) * grow; z = .3 + .7 * end; x, y = polar(off, mid); spin = R(-1, 1) * t
                p = turned([(0, 0), polar(r1, a0), polar(r2, a1)], spin, x, y, z); k.poly(p, (.42, .56, .7)[i % 3]); c = [(p[0][0] * .6 + p[1][0] * .4, p[0][1] * .6 + p[1][1] * .4), p[1], (p[1][0] * .7 + p[2][0] * .3, p[1][1] * .7 + p[2][1] * .3)]; k.poly(c, .95)
            for i in range(4): x, y = polar(R(5, 13), R(0, T)); z = R(1.4, 2.6) * np.sin(np.pi * min(1, t * 1.2)) + .01; k.poly([polar(z if j % 2 == 0 else z * .28, T * j / 8 - np.pi / 2, x, y) for j in range(8)], .98)
        elif name == 'smoke':                                           # smoke for the landing of a star (generate_starfall.py draws from it): ribbons that rise from a thin tail, swell, and roll over at the top
            for i, (x, v, h, fat) in enumerate(((3.5, 1, 15, 5), (-4, -1, 18, 5.6), (0, 1, 25, 7.5))):
                h *= grow; lo = S(t, .35, 1); body = [(x + v * 2.4 * np.sin(u * 5.2 + 2.5 * t + i) * (1 - .4 * u), 14 - 2 * t - h * u) for u in np.linspace(0, .72, 30)]; bx, by = body[-1]; r = h * .17
                roll = [(bx + v * r * (1 - np.cos(th)) * (1 - .09 * th), by - r * np.sin(th) * (1 - .09 * th)) for th in np.linspace(.1, 4.6, 26)]; p = body + roll; n = len(p)
                w = [max(0., fat * grow * ((j / 30) ** .8 if j < 30 else 1 - .62 * (j - 30) / 26) * (1 - S(t, .3 + .45 * j / n, .55 + .45 * j / n))) for j in range(n)]
                k.stroke(p, w, 0, .42); k.stroke([(a - .1 * q, b - .16 * q) for (a, b), q in zip(p, w)], [q * .6 for q in w], 0, .57, False); k.stroke([(a + .1 * q, b + .1 * q) for (a, b), q in zip(p[12:], w[12:])], [q * .12 for q in w[12:]], 0, .33, False)
        pics.append(k.done())
    save(name, pics, 4)
AIR = ('frost', 'static', 'spray', 'dust', 'gust', 'flare', 'wisp', 'pulse', 'hit', 'splat', 'petals', 'spiral', 'orbit', 'rift', 'smoke')

# ---- lightning ----
def jag(g, a, b, rough, depth=7):
    p = [np.array(a, float), np.array(b, float)]; amp = np.linalg.norm(p[1] - p[0]) * rough
    for _ in range(depth):
        q = [p[0]]
        for i in range(len(p) - 1):
            d = p[i + 1] - p[i]; m = (p[i] + p[i + 1]) / 2 + np.array([-d[1], d[0]]) / (np.linalg.norm(d) + 1e-6) * g.normal(0, amp); q += [m, p[i + 1]]
        p = q; amp *= .53
    return p

def strokes(h, w, lines, k=3):
    """Lines (points, width at the start, at the end, strength) as light: a white core in a coloured glow."""
    core = Image.new('L', (w * k, h * k)); d = ImageDraw.Draw(core)
    for pts, w0, w1, s in lines:
        for i in range(len(pts) - 1):
            u = i / max(1, len(pts) - 1); wd = (w0 + (w1 - w0) * u) * k; x, y = pts[i] * k; x2, y2 = pts[i + 1] * k; c = int(255 * s)
            d.line([x, y, x2, y2], fill=c, width=max(1, round(wd))); d.ellipse([x - wd / 2, y - wd / 2, x + wd / 2, y + wd / 2], fill=c)
    c = np.asarray(core.resize((w, h), Image.BOX)) / 255.
    near, far = gaussian_filter(c, 2.2) * 1.7, gaussian_filter(c, 8) * 2.2
    a = np.clip(np.maximum(c, np.maximum(np.clip(near, 0, .8), np.clip(far, 0, .4))), 0, 1); return np.clip(c * 1.1 + near * .55 + far * .12, .3, 1), a

def branches(g, pts, size, width, depth=0):
    out = []
    for i in range(6, len(pts) - 6):
        if g.random() < (.05 if depth == 0 else .025):
            d = pts[min(len(pts) - 1, i + 6)] - pts[i - 6]; d /= np.linalg.norm(d) + 1e-6; th = g.choice([-1, 1]) * g.uniform(.35, 1.0); long_ = size * g.uniform(.35, 1) * (1 - .5 * i / len(pts))
            e = pts[i] + np.array([d[0] * np.cos(th) - d[1] * np.sin(th), d[0] * np.sin(th) + d[1] * np.cos(th)]) * long_
            q = jag(g, pts[i], e, .13, 5); out.append((q, width * .55, .4, .85))
            if depth < 2: out += branches(g, q, size * .5, width * .55, depth + 1)
    return out

def bolt(name, seed):
    """Eight different lightning bolts, top to bottom."""
    g = np.random.default_rng(seed); pics = []; h, w = 512, 128
    for _ in range(8):
        p = jag(g, (w / 2, 0), (w / 2, h), .055); env = lambda q: np.array([w / 2 + (q[0] - w / 2) * min(1, 6 * q[1] / h, 6 * (1 - q[1] / h)), q[1]]); p = [env(q) for q in p]; most = max(abs(q[0] - w / 2) for q in p); p = [np.array([w / 2 + (q[0] - w / 2) * min(1, 40 / most), q[1]]) for q in p]
        e, a = strokes(h, w, [(p, 3.2, 3.2, 1)] + branches(g, p, 62, 2.6)); x = np.abs(np.arange(w) / (w - 1) * 2 - 1); pics.append((e, a * (1 - S(x, .82, 1.))[None, :]))
    save(name, pics, 8)

def zap(name, seed):
    """Electricity bursting from a point: eight pictures, each drawn anew."""
    g = np.random.default_rng(seed); n = 192; pics = []
    for f in range(8):
        L = []; k = 9 if f < 5 else 6; r0 = f / 8 * .45
        for i in range(k):
            th = (i + g.uniform(-.3, .3)) / k * 6.283; r1 = min(.94, (.55 + f * .1) * g.uniform(.7, 1.1)); c = np.array([np.cos(th), np.sin(th)]) * n / 2; p = jag(g, n / 2 + c * r0, n / 2 + c * r1, .11, 6)
            wd = 3 * (1 - f / 10); L.append((p, wd, .5, 1)); L += branches(g, p, 34, wd * .7)
        e, a = strokes(n, n, L); y, x = np.mgrid[0:n, 0:n] / (n - 1) * 2 - 1; pics.append((e, a * (1 - S(np.hypot(x, y), .88, 1.))))
    save(name, pics, 4)

# ---- water ----
def splash(name, seed):
    """A crown of water: thrown up, torn into drops, falling back."""
    g = np.random.default_rng(seed); h, w, frames, k = 160, 192, 16, 2; H, W = h * k, w * k; Y, X = np.mgrid[0:H, 0:W].astype(np.float32); D = []
    for i in range(34):                                             # fingers of the crown: each a string of drops
        th = i / 34 * 6.283 + g.uniform(-.1, .1); side = np.cos(th) * g.uniform(.85, 1.15); up = g.uniform(.5, 1.05) * (1 - .2 * abs(np.cos(th)))
        for j in range(12): u = j / 11; D.append((side * (.22 + 1.05 * u * u), up * u, 6.2 * (1 - u) + 2.6 + 2.6 * (j == 11), np.sin(th), u))
    for i in range(60): D.append((g.uniform(-1.3, 1.3), g.uniform(.6, 1.45), g.uniform(1.5, 4.2), 0, 1))
    sheet = tiled(H, W, 3, 26, g, 4); pics = []
    for f in range(frames):
        t = (f + 1) / frames * 1.25; F = np.zeros((H, W), np.float32)
        for vx, vy, r, dep, u in D:
            x = W / 2 + vx * W * .40 * min(1, t * 1.15) ** .8; y = H * .93 - (vy * 2.5 * t - 2.05 * t * t * (1.0 if u < 1 else .95)) * H * 1.02 + dep * 7
            r2 = r * k * .95 * (1 - .45 * t * (u < 1)); stretch = 1 + 1.6 * max(0, vy * 1.2 - 2 * t) * u
            if y > H + 8 or r2 < .6: continue
            R = int(r2 * 3.2 * stretch) + 2; y0, y1, x0, x1 = max(0, int(y) - R), min(H, int(y) + R), max(0, int(x) - R), min(W, int(x) + R)
            if y1 > y0 and x1 > x0: F[y0:y1, x0:x1] += np.exp(-(((X[y0:y1, x0:x1] - x) / r2) ** 2 + ((Y[y0:y1, x0:x1] - y) / (r2 * stretch)) ** 2))
        a = np.clip((F - .42) * 7, 0, 1); hgt = np.sqrt(np.clip(F - .42, 0, 2.2)); gy, gx = np.gradient(gaussian_filter(hgt, 1.1)); L = np.clip(gx * 4 + gy * 6, -1, 1)
        edge = 1 - np.clip((F - .42) * 1.6, 0, 1); run = sheet[(np.arange(H) + int(t * 90)) % H]; fan = map_coordinates(run, (Y, (W / 2 + (X - W / 2) / (.55 + .6 * (1 - Y / H))) % W), order=1, mode='grid-wrap')
        edge = np.maximum(edge, .75 * S(fan, .35, 1.1)); L = L + .5 * fan; heat = .34 + .3 * np.clip(L, 0, 1) - .16 * np.clip(-L, 0, 1) + .42 * edge ** 2 + .6 * S(L, .55, 1)
        a = a * (.5 + .5 * np.clip(edge + S(L, .2, .8), 0, 1)) * (1 - S(Y, H * .94, H)) * (1 - S(np.abs(X / W * 2 - 1), .93, 1)); pics.append(small(np.clip(heat, 0, 1), a, h, w))
    save(name, pics, 4)

# ---- blades, shock waves, beams: strips ----
def tiled(h, w, cells_y, cells_x, rng, octaves=5):
    """Noise that repeats from right to left, and from bottom to top."""
    out = np.zeros((h, w)); amp = 1.
    for _ in range(octaves):
        g = rng.standard_normal((cells_y, cells_x)); y, x = np.mgrid[0:h, 0:w]; out += amp * map_coordinates(g, (y / h * cells_y, x / w * cells_x), order=3, mode='grid-wrap'); cells_y *= 2; cells_x *= 2; amp *= .5
    return out / 1.2

def slash(name, seed):
    """The path of a blade, bent round an arc in the game: across it from the inner side (top) to the cutting edge; four pictures, each more torn."""
    g = np.random.default_rng(seed); h, w = 128, 512; pics = []
    long_ = tiled(h, w, 26, 3, g, 4); wide = tiled(h, w, 5, 4, g, 5); v = np.linspace(0, 1, h)[:, None]; u = np.linspace(0, 1, w)[None, :]
    body = np.sin(np.pi * np.clip(u, 0, 1)) ** .55                    # thin at both ends
    for f in range(4):
        k = f / 3; edge = .90; inner = edge - (.78 - .25 * k) * body * (1 + .12 * wide); d = (v - inner) / np.maximum(edge - inner, .02)
        fill = np.clip(d, 0, 1) ** 1.3 * (v < edge); hair = S(long_ + 1.5 * d - .9 - k * .8, 0, .7) * (d > 0) * (v < edge)
        rim = np.exp(-((v - edge + .02) / .038) ** 2) * S(body, .12, .45); back = np.exp(-((v - inner) / .012) ** 2) * S(body, .3, .7) * .55 * (1 - k)
        a = np.clip(np.maximum(np.maximum(fill ** .7 * (.72 + .28 * hair) * (1 - .35 * k), rim), back), 0, 1); a *= 1 - k * S(wide - .4 + k * .5, 0, .6) * .9
        heat = np.clip(.30 + .5 * fill * hair + .75 * rim + .25 * back + .25 * S(d, .75, 1), 0, 1); pics.append((heat, a * S(u, 0, .03) * (1 - S(u, .97, 1))))
    save(name, pics, 1)

def shock(name, seed):
    """The front of a shock wave, for rings: across it from the wispy inside (top) to the sharp front; repeats sideways."""
    g = np.random.default_rng(seed); h, w = 128, 1024; v = np.linspace(0, 1, h)[:, None]
    n = tiled(h, w, 2, 14, g, 5); m = tiled(h, w, 1, 110, g, 3); q = tiled(h, w, 2, 48, g, 4); X = np.arange(w)[None, :]
    reach = .62 + .16 * n[h // 2][None, :] + .13 * m[h // 3][None, :] + .10 * q[0][None, :]              # how far in each streak runs
    d = np.clip((v - (.9 - reach)) / np.maximum(reach, .05), 0, 1.2); wisps = S(d * 1.25 + .42 * m + .28 * q - .42, 0, .8) * d ** 1.4 * (v < .9)
    front = np.exp(-((v - .885 + .008 * q) / .022) ** 2); hair = np.exp(-((v - .955 + .006 * n) / .008) ** 2) * .5
    a = np.clip(np.maximum(wisps * .85, front) + hair, 0, 1) * (1 - S(v, .975, 1.)) * S(v, 0, .08)
    save(name, [(np.clip(.40 + .35 * wisps + .8 * front + .4 * hair, 0, 1), a)], 1)

def surge(name, seed):
    """A low wall of licking energy, foot at the bottom; repeats sideways."""
    g = np.random.default_rng(seed); h, w = 192, 1024; y = np.linspace(1, 0, h)[:, None]                # 0 at the foot
    n = tiled(h, w, 2, 22, g, 5); m = tiled(h, w, 3, 46, g, 4); Y, X = np.mgrid[0:h, 0:w]
    lick = map_coordinates(m, ((Y + 10 * n) % h, (X + 26 * n * y + 40 * y * y) % w), order=1, mode='grid-wrap')
    d = .62 + .28 * n + .3 * lick - y * 1.05; a = S(d, 0, .22) * (1 - S(y, .86, 1.)) * S(y - .05 - .035 * m, 0, .10)
    save(name, [(gaussian_filter(np.clip(.22 + d * .85 + .12 * lick, 0, 1), 5, mode=('nearest', 'wrap')), gaussian_filter(a, 3, mode=('nearest', 'wrap')))], 1)

def beam(name, seed):
    """The inside of a beam: strands of energy that run along it (top to bottom) and repeat both ways."""
    g = np.random.default_rng(seed); h, w = 512, 256; Y, X = np.mgrid[0:h, 0:w]; n = tiled(h, w, 3, 3, g, 4); q = np.zeros((h, w))
    for i in range(11):
        c = g.uniform(0, w); f1, f2 = g.integers(1, 4), g.integers(2, 6); p1, p2 = g.uniform(0, 6.283, 2); amp = g.uniform(8, 26); wd = g.uniform(1.4, 5)
        x = c + amp * np.sin(Y / h * 6.283 * f1 + p1) + amp * .4 * np.sin(Y / h * 6.283 * f2 + p2) + 5 * n; d = np.abs((X - x + w / 2) % w - w / 2)
        q = np.maximum(q, np.exp(-(d / wd) ** 2) * g.uniform(.65, 1) + .45 * np.exp(-(d / (wd * 4)) ** 2))
    base = .30 + .16 * n; a = np.full((h, w), 1.); save(name, [(np.clip(.51 + .08 * n + .5 * q, 0, 1), a)], 1)

# ---- solid things ----
def ice(name, seed):
    """Four faces of a crystal, tip at the top: planes of clear ice, trapped cracks and frost, a bright edge."""
    g = np.random.default_rng(seed); h, w = 256, 64; pics = []
    for f in range(4):
        Y, X = np.mgrid[0:h, 0:w].astype(float); u, v = X / (w - 1), Y / (h - 1); n = tiled(h, w, 8, 2, g, 4); heat = .34 + .12 * f / 3 - .10 * v
        for _ in range(7):                                          # planes, each a shade lighter or darker
            th = g.uniform(-.5, .5); c = g.uniform(.05, .95); s = (u - .5) * np.cos(th) + (v - c) * np.sin(th) * 4; heat += np.where(s > g.uniform(-.3, .3), 1, -1) * g.uniform(.02, .075)
        crack = Image.new('L', (w * 3, h * 3)); d = ImageDraw.Draw(crack)
        for _ in range(7):
            p = jag(g, (g.uniform(.1, .9) * w, g.uniform(0, 1) * h), (g.uniform(.1, .9) * w, g.uniform(0, 1) * h), .09, 4); d.line([tuple(q * 3) for q in p], fill=int(g.uniform(110, 255)), width=int(g.choice([1, 2, 3])))
        cr = np.asarray(crack.resize((w, h), Image.BOX)) / 255.; heat += .5 * cr + .13 * S(n, .5, 1.3); edge = np.minimum(u, 1 - u); heat += .6 * np.exp(-(edge / .035) ** 2) + .25 * np.exp(-(edge / .12) ** 2) + .35 * S(1 - v, .82, 1) + .22 * np.exp(-((u - .3 - .1 * f) / .06) ** 2)
        a = np.clip(.66 + .3 * cr + .34 * np.exp(-(edge / .06) ** 2) + .2 * v, 0, 1); pics.append((np.clip(heat, .05, 1), a))
    H = np.concatenate([p[0] for p in pics], 1); A = np.concatenate([p[1] for p in pics], 1); save(name, [(H, A)], 1)

def rock(name, seed):
    """Broken stone, hot in its cracks."""
    g = np.random.default_rng(seed); n = 256; pts = g.uniform(0, n, (44, 2)); Y, X = np.mgrid[0:n, 0:n]; D = []
    for dx in (-n, 0, n):
        for dy in (-n, 0, n): D += [np.hypot(X - p[0] - dx, Y - p[1] - dy) for p in pts]
    D = np.stack(D); who = D.argmin(0) % 44; s = np.sort(D, 0); gap = s[1] - s[0]; tone = g.uniform(.10, .34, 44)[who]; grain = tiled(n, n, 10, 10, g, 5)
    heat = tone + .07 * grain + .10 * S(gap, 3, 7) * (1 - S(gap, 7, 14)); heat = np.where(gap < 3.2, .40 + .3 * (1 - gap / 3.2), heat); save(name, [(np.clip(heat, .04, 1), np.ones((n, n)))], 1)

def cracks(name, seed):
    """The ground split open, seen from above."""
    g = np.random.default_rng(seed); n = 512; L = []
    for i in range(9):
        th = (i + g.uniform(-.3, .3)) / 9 * 6.283; r = n / 2 * g.uniform(.72, .95); p = jag(g, (n / 2, n / 2), (n / 2 + np.cos(th) * r, n / 2 + np.sin(th) * r), .075, 6); L.append((p, 11, .8, 1)); L += [(q, a * 1.5, b, s) for q, a, b, s in branches(g, p, 120, 5)]
    for k in range(3):                                              # broken rings between them
        r = n / 2 * (.24 + .2 * k)
        for i in range(9):
            if g.random() < .75: a0 = i / 9 * 6.283 + g.uniform(0, .3); a1 = a0 + g.uniform(.3, .62); L.append((jag(g, (n / 2 + np.cos(a0) * r, n / 2 + np.sin(a0) * r), (n / 2 + np.cos(a1) * r * 1.05, n / 2 + np.sin(a1) * r * 1.05), .1, 5), 4 - k, .8, 1))
    e, a = strokes(n, n, L); y, x = np.mgrid[0:n, 0:n] / (n - 1) * 2 - 1; r = np.hypot(x, y); e = np.clip(e * (1.08 - .55 * r), .15, 1); save(name, [(e, a * (1 - S(r, .85, 1.)))], 1)

def swirl(name, seed):
    """A whirlpool seen from above: arms of torn cloud running into a bright middle."""
    g = np.random.default_rng(seed); n = 512; y, x = np.mgrid[0:n, 0:n] / (n - 1) * 2 - 1; r = np.hypot(x, y) + 1e-4; th = np.arctan2(y, x) + 3.2 * np.log(r + .06)
    q = tiled(512, 512, 6, 5, g, 6); look = lambda k, z: map_coordinates(q, ((np.log(r + .08) * 60 * z) % 512, (th / 6.28318 * 512 * k) % 512), order=1, mode='grid-wrap')
    a1, a2 = look(1, 1), look(2, 2.3); arms = .5 + .5 * np.cos(3 * th); d = arms * .75 + .28 * a1 + .3 * a2 - .16 - .3 * r
    a = S(d, 0, .5) * (1 - S(r, .72, .98)) * S(r, .02, .1); a = np.maximum(a, (1 - S(r, .0, .2)) * .9); hair = S(a2, .55, 1.1) * a
    save(name, [(np.clip(.14 + .5 * S(d, .1, 1.) + .35 * hair + .7 * (1 - S(r, .03, .3)), 0, 1), a)], 1)

# ---- magic circles ----
def circle(name, which):
    """Magic circles, fine as engraving. 0: the great outer one with its band of runes; 1: the wheel inside it."""
    n, k = 512, 4; N = n * k; c = N / 2; R = c * .97; im = Image.new('L', (N, N)); d = ImageDraw.Draw(im); g = np.random.default_rng(40 + which)
    P = lambda r, a: (c + np.cos(a) * r * R, c + np.sin(a) * r * R); T = 2 * np.pi
    def ring(r, w, v=255, a0=0, a1=T):
        q = [P(r, a0 + (a1 - a0) * i / 720) for i in range(721)]; d.line(q, fill=v, width=max(1, round(w * k * .8)), joint='curve')
    def line(a, b, w, v=255): d.line([a, b], fill=v, width=max(1, round(w * k * .8)))
    def dot(p, r, v=255): d.ellipse([p[0] - r * k, p[1] - r * k, p[0] + r * k, p[1] + r * k], fill=v)
    def star(r, corners, skip, w, v=255, turn=-np.pi / 2):
        for i in range(corners): line(P(r, turn + T * i / corners), P(r, turn + T * (i + skip) / corners), w, v)
    def rune(r, a, size, w, v=255):
        """A letter of no real alphabet: a stave with arms, hooks and dots, standing outward."""
        x0, y0 = P(r, a); ca, sa = np.cos(a + np.pi / 2), np.sin(a + np.pi / 2); at = lambda x, y: (x0 + (x * ca - y * sa) * size * R, y0 + (x * sa + y * ca) * size * R)
        sx = g.choice([-.35, 0, .35]); line(at(sx, -1), at(sx, 1), w, v)
        for _ in range(g.integers(2, 4)):
            y = g.choice([-.9, -.45, 0, .45, .9]); sd = g.choice([-1, 1]); e = at(sx + sd * g.uniform(.45, .8), y + g.choice([-.45, 0, .45])); line(at(sx, y), e, w, v)
            if g.random() < .35: line(e, at(sx + sd * .6, y + .8 * g.choice([-1, 1])), w, v)
        if g.random() < .4: dot(at(-sx if sx else .7, g.choice([-.7, .7])), w * 1.1, v)
    if which == 0:
        ring(.985, 5); ring(.962, 1.5, 200); ring(.80, 3); ring(.785, 1.2, 180); ring(.66, 2.2)
        for i in range(180): a = T * i / 180; line(P(.962, a), P(.94 if i % 5 else .925, a), 1.2 if i % 5 else 2.4, 210)
        for i in range(44): rune(.865, T * i / 44, .036, 2.6)
        star(.785, 12, 5, 1.3, 170); star(.785, 6, 2, 3.4); star(.752, 6, 2, 1.3, 190)
        for i in range(12):
            a = T * i / 12 - np.pi / 2; p = P(.785, a); big = i % 2 == 0; r = 17 if big else 9; d.ellipse([p[0] - r * k, p[1] - r * k, p[0] + r * k, p[1] + r * k], fill=0, outline=255, width=2 * k)
            if big: d.ellipse([p[0] - 13 * k, p[1] - 13 * k, p[0] + 13 * k, p[1] + 13 * k], outline=190, width=k); rune(.785, a, .032, 2.6)
            else: dot(p, 3)
        for i in range(24): a = T * (i + .5) / 24; q = [P(.66 + .10 * np.sin(np.pi * j / 20) ** 1.0, a + (j / 20 - .5) * T / 24) for j in range(21)]; d.line(q, fill=190, width=k)
        for i in range(24): a = T * i / 24; line(P(.66, a), P(.635, a), 3, 230)
    elif which == 1:
        ring(.98, 4); ring(.94, 1.3, 190); ring(.70, 3); ring(.67, 1.3, 190); ring(.40, 2.4)
        for i in range(32): rune(.82, T * i / 32, .052, 3.4)
        for t in range(4): star(.67, 4, 1, 1.8, 215, T * t / 16)
        for i in range(16):
            a = T * i / 16; line(P(.40, a), P(.67, a), 1.2, 150); q = [P(.40 + .12 * np.sin(np.pi * j / 20), a + j / 20 * T / 16) for j in range(21)]; d.line(q, fill=230, width=round(1.3 * k)); dot(P(.545, a + T / 32), 2.5)
        for i in range(8): a = T * i / 8; q = [P(.96, a - .05), P(1.02, a), P(.96, a + .05), P(.90, a)]; d.polygon(q, fill=255)
    f = np.asarray(im.resize((n, n), Image.BOX)) / 255.; near, far = gaussian_filter(f, 1.6) * 1.1, gaussian_filter(f, 6) * 1.1
    save(name, [(np.clip(f * .92 + near * .45, .35, 1), np.clip(np.maximum(f, np.maximum(np.clip(near, 0, .6), np.clip(far, 0, .35))), 0, 1))], 1)

def seals(name):
    """The sign of each element for the heart of its magic circle, in the order of FxArt.seal."""
    n, k = 256, 4; N = n * k; c = N / 2; T = 2 * np.pi; pics = []
    for f in range(16):
        im = Image.new('L', (N, N)); d = ImageDraw.Draw(im); P = lambda r, a: (c + np.cos(a) * r * c, c + np.sin(a) * r * c); U = -np.pi / 2
        def path(q, w, v=255): d.line(q, fill=v, width=round(w * k), joint='curve'); [d.ellipse([x - w * k / 2, y - w * k / 2, x + w * k / 2, y + w * k / 2], fill=v) for x, y in (q[0], q[-1])]
        def ring(r, w, v=255, x=0, y=0): d.ellipse([c + (x - r) * c, c + (y - r) * c, c + (x + r) * c, c + (y + r) * c], outline=v, width=round(w * k))
        def disc(r, v=255, x=0, y=0): d.ellipse([c + (x - r) * c, c + (y - r) * c, c + (x + r) * c, c + (y + r) * c], fill=v)
        def poly(q, v=255): d.polygon([(c + x * c, c + y * c) for x, y in q], fill=v)
        def lines(q, w, v=255): path([(c + x * c, c + y * c) for x, y in q], w, v)
        ring(.95, 4); ring(.87, 1.5, 190)
        for i in range(24): path([P(.87, T * i / 24), P(.80 if i % 2 else .76, T * i / 24)], 1.6 if i % 2 else 3, 220)
        u = np.linspace(0, 1, 60)
        if f == 0:                                                                                      # fire
            for m, v in ((1, 255), (.68, 0), (.42, 255)):
                w = .40 * np.sin(np.pi * np.minimum(1, u * .75 + .25)) ** .9 * (1 - u) ** .55; x = .11 * np.sin(u * 5.5) * u; y = .52 - 1.12 * u
                poly([(m * (a - b), .52 - (.52 - e) * m) for a, b, e in zip(x, w, y)] + [(m * (a + b), .52 - (.52 - e) * m) for a, b, e in zip(x[::-1], w[::-1], y[::-1])], v)
        elif f == 1:                                                                                    # ice
            for i in range(6):
                a = T * i / 6 + U; path([P(0, 0), P(.66, a)], 5)
                for q, z in ((.28, .16), (.44, .15), (.56, .09)):
                    for sd in (-1, 1): b = P(q, a); path([b, (b[0] + np.cos(a + sd * .9) * z * c, b[1] + np.sin(a + sd * .9) * z * c)], 3.4)
        elif f == 2: poly([(.12, -.64), (-.30, .08), (-.04, .08), (-.14, .64), (.32, -.14), (.05, -.14)]); ring(.66, 2, 200)   # lightning
        elif f == 3:                                                                                    # water
            for j in (-.30, 0, .30): lines([(x, j + .13 * np.sin(x * 9.4 + j * 6)) for x in np.linspace(-.6 + abs(j) * .3, .6 - abs(j) * .3, 50)], 7)
        elif f == 4: poly([(-.60, .42), (-.12, -.48), (.12, -.08), (.24, -.28), (.62, .42)]); poly([(-.34, .30), (-.12, -.16), (.06, .14), (-.06, .30)], 0); lines([(-.62, .54), (.62, .54)], 4)   # earth
        elif f == 5:                                                                                    # wind
            for j, z, m in ((-.22, .40, 1), (.05, .56, 1), (.30, .34, -1)):
                q = [(-.62 + (z + .62 - .16) * a, j) for a in np.linspace(0, 1, 20)]; cx, cy = z - .16, j - .15 * m; q += [(cx + .15 * np.cos(e) * (1 - .3 * i / 30), cy + m * .15 * np.sin(e) * (1 - .3 * i / 30)) for i, e in enumerate(np.linspace(np.pi / 2, -np.pi * .9, 30))]; lines(q, 6)
        elif f == 6:                                                                                    # light
            disc(.22); ring(.31, 3)
            for i in range(16): a = T * i / 16; z = .68 if i % 2 == 0 else .52; d.polygon([P(.37, a - .10), P(z, a), P(.37, a + .10)], fill=255)
        elif f == 7: disc(.56); disc(.50, 0, .22, -.10); [disc(.045, 255, *q) for q in ((.24, -.30), (.40, .02), (.18, .22))]   # darkness
        elif f == 8:                                                                                    # sound
            disc(.10)
            for q in (.24, .40, .56):
                for sd in (0, np.pi): path([P(q, sd - .85 + 1.7 * a) for a in u], 6 - q * 4)
            for a in (U, -U): path([P(.2, a), P(.6, a)], 3)
        elif f == 9:                                                                                    # physical: crossed blades
            for sd in (-1, 1):
                at = lambda x, y: (sd * (x * .707 - y * .707), x * .707 + y * .707); poly([at(-.045, .30), at(-.045, -.52), at(0, -.66), at(.045, -.52), at(.045, .30)]); lines([at(-.16, .32), at(.16, .32)], 6); lines([at(0, .32), at(0, .54)], 6)
        elif f == 10:                                                                                   # poison
            w = np.sin(np.pi * u ** .62) * .34; poly([(-a, -.62 + 1.1 * b) for a, b in zip(w, u)] + [(a, -.62 + 1.1 * b) for a, b in zip(w[::-1], u[::-1])]); disc(.085, 0, -.12, .12); disc(.085, 0, .12, .12); poly([(-.03, .32), (0, .24), (.03, .32)], 0); [disc(q[2], 255, q[0], q[1]) for q in ((-.46, -.22, .07), (.48, -.10, .09), (.38, -.40, .05))]
        elif f == 11: [d.polygon([P(.0, 0), P(.36, T * i / 5 + U - .42), P(.64, T * i / 5 + U), P(.36, T * i / 5 + U + .42)], fill=255 if i else 255) for i in range(5)]; disc(.2, 0); disc(.12)   # healing: a flower
        elif f == 12:                                                                                   # psychic: an eye
            lid = .36 * np.sin(np.pi * u) ** .8; lines(list(zip(-.64 + 1.28 * u, -lid)), 6); lines(list(zip(-.64 + 1.28 * u, lid)), 6); disc(.24); disc(.11, 0); [path([P(.46, U + a), P(.66, U + a)], 4) for a in (-.7, -.35, 0, .35, .7)]
        elif f == 13:                                                                                   # gravity
            disc(.16); [path([P(.24 + .42 * a, T * i / 3 + 3.4 * a) for a in u], 6) for i in range(3)]; ring(.70, 2, 200)
        elif f == 14:                                                                                   # space
            q = [];
            for i in range(8): q += [P(.62 if i % 2 == 0 else .3, T * i / 8 + U), P(.10, T * (i + .5) / 8 + U)]
            d.polygon(q, fill=255); path([(c + (.66 * np.cos(T * a) * .94 - .20 * np.sin(T * a) * .34) * c, c + (.66 * np.cos(T * a) * .34 + .20 * np.sin(T * a) * .94) * c) for a in u], 3); disc(.06, 255, .60, .24)
        else:                                                                                           # acid
            for x, y, z in ((0, -.10, .34), (-.36, .30, .17), (.34, .34, .20)): ring(z, 6, 255, x, y); disc(z * .28, 255, x - z * .35, y - z * .35)
        q = np.asarray(im.resize((n, n), Image.BOX)) / 255.; e = gaussian_filter(q, 2) * 1.0; far = gaussian_filter(q, 7) * .9
        pics.append((np.clip(q * .86 + e * .3, .35, 1), np.clip(np.maximum(q, np.maximum(np.clip(e, 0, .6), np.clip(far, 0, .4))), 0, 1)))
    save(name, pics, 4)

ALL = {'seals': lambda: seals('seals'), 'swirl': lambda: swirl('swirl', 16), 'circle_0': lambda: circle('circle_0', 0), 'circle_1': lambda: circle('circle_1', 1), 
       'fire_0': lambda: fire('fire_0', 2, .18), 'fire_1': lambda: fire('fire_1', 5, .13), 'boom_0': lambda: boom('boom_0', 1), 'boom_1': lambda: boom('boom_1', 4), 'puff': lambda: puff('puff', 3),
       'bolt': lambda: bolt('bolt', 8), 'zap': lambda: zap('zap', 5), 'splash': lambda: splash('splash', 6), 'slash': lambda: slash('slash', 7), 'shock': lambda: shock('shock', 9), 'surge': lambda: surge('surge', 10),
       'beam': lambda: beam('beam', 12), 'ice': lambda: ice('ice', 13), 'rock': lambda: rock('rock', 14), 'cracks': lambda: cracks('cracks', 15)}
ALL.update({n: (lambda n=n: air(n)) for n in AIR})
ALL.update({n: (lambda n=n: save_pixels(n, getattr(pixel, n)(), 1)) for n in ('shaft', 'flow', 'gale', 'grit', 'zone', 'path')})
def things():
    """Real things, lit by the world: a twisted cord (top half), and for parties eight paper scraps and a curled ribbon. Greys, for the game to colour."""
    a = np.zeros((32, 64, 4), np.uint8); y, x = np.mgrid[0:16, 0:64]; k = (x + y * 2) % 8; v = np.choose(k, (150, 190, 225, 250, 255, 235, 200, 120)) - np.where((y % 8 == 0) | (y % 8 == 7), 45, 0); a[:16] = np.dstack([v, v, v, np.full_like(v, 255)])
    shapes = ('11111100 11111100 11111100 11111100', '00110000 01111000 11111100 01111000 00110000', '11100000 11110000 01111000 00111100', '11111111 11111111', '01111000 11001100 11001100 01111000', '11110000 11100000 11000000 10000000', '00100000 01110000 11111000 01110000 01010000', '11110000 11110000 11110000')
    for i, rows in enumerate(shapes):
        for r, line in enumerate(rows.split()):
            for c, on in enumerate(line):
                if on == '1': g = 255 - 22 * r - 6 * c; a[18 + r, i * 8 + 1 + c if c < 7 else i * 8 + 7] = (g, g, g, 255)
    v = 200 + 55 * np.sin(np.arange(64) * 2 * np.pi / 16); a[28:32] = np.dstack([np.tile(v, (4, 1))] * 3 + [np.full((4, 64), 255)])
    p = os.path.join(OUT, 'things.png'); Image.fromarray(a, 'RGBA').save(p, optimize=True); open(p + '.mcmeta', 'w').write('{ "texture": { "blur": false, "clamp": false } }\n')
ALL['things'] = things
def one(n): ALL[n]()
if __name__ == '__main__':
    with Pool(4) as p: p.map(one, sys.argv[1:] or list(ALL), chunksize=1)
    # The older soft pictures (glow, rings, barriers) are smoothed too when drawn large, instead of showing their pixels.
    old = os.path.dirname(OUT)
    for n in os.listdir(old):
        if n.endswith('.png') and (n.startswith('barrier_') or n[:-4] in ('beam', 'glow', 'ring', 'star', 'sparkle', 'streak', 'magic_circle', 'magic_circle_inner')):
            with open(os.path.join(old, n + '.mcmeta'), 'w') as f: f.write('{ "texture": { "blur": true, "clamp": %s } }\n' % ('false' if n.startswith(('barrier_', 'beam')) or n == 'glow.png' else 'true'))
