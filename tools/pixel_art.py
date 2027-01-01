"""Detailed pixel art for spell effects: every picture is made at its true size (64x64 for most), in sixteen tones and with
hard edges, and the game shows it without smoothing. tools/generate_fx_art.py calls this.

A pixel holds the number of its tone: 0 to 7 run from the darkest line to white-hot in the colour of the element, 8 to 15
from black to pale grey in no colour at all (smoke, soot). The game finds the colours (PIXEL in shaders/core/glow_art.fsh).
"""
import numpy as np
from PIL import Image
from scipy.ndimage import gaussian_filter as soft, map_coordinates

N, M = 64, 96; Y, X = np.mgrid[0:N, 0:N].astype(float)
BAYER = np.array([[0, 8, 2, 10], [12, 4, 14, 6], [3, 11, 1, 9], [15, 7, 13, 5]]) / 16 - .47

def S(x, a, b): t = np.clip((x - a) / (b - a), 0, 1); return t * t * (3 - 2 * t)
def noise(seed, s, n=128):
    """A tile of soft grain, one in spread."""
    g = np.random.default_rng(seed); o = sum(soft(g.standard_normal((n, n)), s / 2 ** k, mode='wrap') * (s / 2 ** k) * .5 ** k for k in range(3)); return o / o.std()
def at(tile, y, x):
    y, x = np.broadcast_arrays(np.asarray(y, float), np.asarray(x, float)); v = map_coordinates(tile, [np.atleast_1d(y) % 128, np.atleast_1d(x) % 128], order=1, mode='grid-wrap'); return v if y.ndim else v[0]
def dither(shape): return np.tile(BAYER, (shape[0] // 4 + 1, shape[1] // 4 + 1))[:shape[0], :shape[1]]
def shrink(q, h, w): return np.asarray(Image.fromarray(q.astype(np.float32)).resize((w, h), Image.BOX))

def line(t, m, drop=2):
    """The side away from the light is drawn darker by a pixel; the lit side has no line."""
    p = np.pad(m, 1); return np.where(m & ~(p[2:, 1:-1] & p[1:-1, 2:]), np.where(t > 7, np.maximum(8, t - drop), np.maximum(0, t - drop)), t)
def tones(h, m, rough=.3, lo=None, hi=None, edge=True):
    """Heat into seven tones, with a little dither where two meet."""
    if lo is None: lo, hi = np.percentile(h[m], (4, 97)) if m.any() else (0, 1)
    t = np.clip(np.floor(1 + 6.9 * (h - lo) / max(hi - lo, .05) + dither(h.shape) * rough), 1, 7).astype(int); return line(t, m) if edge else t

def plain(frames, h, w, cut=.5, rough=.3, top=7, lift=0.):
    """A drawn picture of heat and thickness, laid out again in pixels. All frames share one scale of tones."""
    q = [(shrink(e, h, w), shrink(a, h, w) > cut) for e, a in frames]; v = np.concatenate([e[m] for e, m in q if m.any()]); lo, hi = np.percentile(v, (4, 97)); lo -= lift * (hi - lo); return [(np.minimum(tones(e, m, rough, lo, hi), top), m) for e, m in q]

def blast(frames):
    """An explosion: hot tones above, soot where it has gone cold, grain in both."""
    nz, fine = noise(41, 4), noise(42, 1.6); out = []
    for i, (e, a) in enumerate(frames):
        h, m = shrink(e, N, N), shrink(a, N, N) > .5; h = h + .022 * at(nz, Y * 1.5 + i, X * 1.5) + .012 * at(fine, Y, X); hot = np.clip(np.floor(1 + 6.9 * (h - .25) / .68 + dither(h.shape) * .3), 1, 7); cold = np.clip(np.floor(9 + 4.5 * h / .27 + dither(h.shape) * .5), 9, 13); out.append((line(np.where(h > .27, hot, cold).astype(int), m), m))
    return out

def fire(frames):
    """Flames with streaks that run up through them and ragged tips."""
    nz, fine = noise(5, 5), noise(6, 2.4); out = []
    for i, (e, a) in enumerate(frames):
        h, a = shrink(e, N, N), shrink(a, N, N); up = i * 8; s, q = at(nz, Y * .9 + up, X * 2.6 + 3 * np.sin(Y / 9)), at(fine, Y * .8 + up, X * 2); tip = 1 - Y / N; edge = soft(a, 1.5)
        m = (a > .45) & (edge + .16 * q * (.35 + tip) > .34) & ~((Y > N - 9) & (edge + .2 * s < .62)); m[:2] = False
        out.append((tones(h + .085 * s * (a > .4) + .03 * q - .05 * (1 - edge), m, .15, .33, 1.), m))
    return out

def dust():
    """Kicked-up earth: many small billows lit from the upper left, worn through by the wind, grit flying over them."""
    Y, X = np.mgrid[0:M, 0:M] * 64. / M
    g = np.random.default_rng(4); L = [(g.uniform(-1, 1), g.uniform(0, 1), g.uniform(.6, 1.2), g.uniform(0, .25)) for _ in range(60)]; nz, big = noise(9, 3.2), noise(3, 8); grit = [(g.uniform(-1, 1), g.uniform(.5, 1), g.uniform(0, 1)) for _ in range(20)]; out = []
    for f in range(16):
        t = (f + .5) / 16; Z = np.full((M, M), -9.); ex = S(t, -.25, .6); wy, wx = Y + .7 * at(nz, Y * 1.5, X * 1.5 + f * 1.5), X + .7 * at(nz, Y * 1.5 + 40, X * 1.5)
        for cx, cy, r, b in L:
            rr = (3 + 4 * (1 - abs(cx)) * (1 - .5 * cy)) * r * S(t, b * .4 - .1, b * .4 + .2) * (1 - .25 * t) + .01; d = 1 - ((wx - 32 - cx * (9 + 20 * ex)) ** 2 + (wy - 57 + cy * (7 + 20 * ex) * (1 - cx * cx * .75) + 3 * t) ** 2) / rr ** 2; Z = np.maximum(Z, np.where(d > 0, np.sqrt(np.maximum(d, 0)) * rr + 3 * (1 - cy) + r * 2, -9))
        m = Z > -9; z = soft(np.where(m, Z, 0), .6); gy, gx = np.gradient(z); h = .5 + .36 * (.62 * gx + .66 * gy + .55) / np.sqrt(gx * gx + gy * gy + 1) + .035 * (z - soft(z, 3)) + .03 * at(nz, Y * 2, X * 2) - .006 * (Y - 38)
        wear = at(big, Y * 1.3 + f * 1.1, X * 1.3 - f * 1.7) + .25 * at(nz, Y * 1.4, X * 1.4 + f); m &= (wear > -3.2 + 4.9 * S(t, .3, 1.02)) & (Y < 60); m &= soft(m * 1., 1) > .3; tt = np.minimum(tones(h, m, .5, .33, 1.02), 6)
        for a, v, s in grit:
            x, y = int((32 + a * (6 + 34 * t)) * M / 64), int((56 - v * 110 * t * (1 - t * .95)) * M / 64); r = 1 if s < .6 else 2
            for j in range(r * r):
                q, w = y + j // r, x + j % r
                if 0 < q < M - 9 and 0 < w < M - 1 and t < .9: m[q, w] = True; tt[q, w] = (5, 3, 2, 1)[j] if r == 2 else 2
        out.append((tt, m))
    return out

def spray():
    """Water thrown up and out: strands that stretch and break into drops, foam where they are thin."""
    Y, X = np.mgrid[0:M, 0:M] * 64. / M
    g = np.random.default_rng(12); R = [(g.uniform(-1, 1), g.uniform(.4, 1), g.uniform(0, .1), g.uniform(1.2, 2.6)) for _ in range(24)]; D = [(g.uniform(-1.1, 1.1), g.uniform(.3, 1.05), g.uniform(0, .2), int(g.choice([1, 1, 1, 2, 2, 3]))) for _ in range(90)]; nz = noise(21, 2.2); out = []
    pos = lambda a, v, u: (32 + a * 36 * u ** .85, 59 - v * 205 * u * (1 - u))
    DROP = {1: [(0, 0, 5)], 2: [(0, 0, 7), (0, 1, 5), (1, 0, 4), (1, 1, 2)], 3: [(0, 1, 5), (1, 0, 7), (1, 1, 5), (1, 2, 3), (2, 0, 5), (2, 1, 3), (2, 2, 2), (3, 1, 1)]}
    for f in range(16):
        t = (f + .8) / 16 * .97; Z = np.zeros((M, M))
        for a, v, b, w in R:
            for j in range(60):
                u = t - b - .24 * j / 60
                if u < 0: break
                x, y = pos(a, v, u); ww = w * (1 - j / 66) ** .5 * (1 - S(t, .4, .95)) * np.clip(.9 - (1.6 * t - .5) + .55 * at(nz, u * 90 + a * 50, a * 90), 0, 1.15)
                if ww < .4: continue
                Z = np.maximum(Z, np.sqrt(np.clip(ww * ww - (X - x) ** 2 - (Y - y) ** 2, 0, None)))
        m = Z > .25; z = soft(Z, .55); gy, gx = np.gradient(z); h = .42 + .5 * (.75 * gx + .4 * gy) + .05 * z + .1 * at(nz, Y * 1.1 + f * 5, X * 2.4); h = np.where(m & (soft(m * 1., 1.2) < .55) & (at(nz, Y * 2.3 + f * 3, X * 2.3) > .2), 1, h); tt = tones(h, m, .2, .12, .86)
        for a, v, b, s in D:
            u = t - b * .6
            if u < .02: continue
            x, y = (int(q * M / 64) for q in pos(a, v, u))
            for dy, dx, c in DROP[s if t < .7 else max(1, s - 1)]:
                if 0 < y + dy < M - 4 and 0 < x + dx < M - 1: m[y + dy, x + dx] = True; tt[y + dy, x + dx] = c
        out.append((tt, m))
    return out

def dark():
    """Black fire: tongues of smoke torn into strips, nearly black inside, a thin pale rim where the light catches."""
    Y, X = np.mgrid[0:M, 0:M] * 64. / M
    nz, fine = noise(31, 5), noise(32, 2); out = []; B = [(-.74, .42, .13), (-.5, .66, .17), (-.22, .84, .19), (.07, 1., .23), (.34, .76, .18), (.57, .56, .15), (.78, .36, .11)]
    for f in range(16):
        t = (f + .5) / 16; y = (60 - Y) / 56; up = f * 7; V = np.zeros((M, M)); wx = (X - 32) / 32 + .17 * y * at(nz, Y * .9 + up * .8, X * .5) + .05 * at(fine, Y + up, X)
        for c, h, w in B: u = y / (h * S(t, -.05, .25) * (1 + .12 * np.sin(f * .9 + c * 9))); half = w * np.clip(1 - u, 0, 1) ** .75 * np.sqrt(np.clip((u + .1) / .35, 0, 1)); V = np.maximum(V, np.where(half > 0, 1 - np.abs(wx - c * (1 - .15 * y)) / np.maximum(half, 1e-3), 0))
        tear = at(nz, Y * 1.1 + up, X * 2.1); m = (V + .22 * tear * (.3 + y) - 1.25 * S(t, .45, 1.05) * (.5 + .5 * y + .35 * tear) > .16 + .3 * np.clip(.08 - y, 0, 1) * 5 * (at(fine, 9., X * 2) > 0)) & (y > -.02) & (V > 0) & ~((at(nz, Y * 1.3 + up + 50, X * 2.6) > 1.25 - .6 * t) & (y > .15)); m &= soft(m * 1., .9) > .3
        k = at(fine, Y * .55 + up, X * 1.3) + .6 * tear; k = k - 1.5 * np.clip(V - .35, 0, 1) + .8 * y; tt = np.clip(np.floor(9.1 + .95 * k + dither(k.shape) * .4), 8, 12).astype(int); p = np.pad(m, 1); rim = m & ~(p[1:-1, :-2] & p[:-2, 1:-1]) & (y > .12); tt = np.where(m & ~rim & (soft(m * 1., 1.3) < .6) & (tt < 11), 11, tt); out.append((np.where(rim, np.where(at(fine, Y * 2, X * 2 + f) > .3, 14, 12), tt), m))
    return out
