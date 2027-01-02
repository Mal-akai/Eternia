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

def plain(frames, h, w, cut=.5, rough=.3, top=7, lift=0., low=0):
    """A drawn picture of heat and thickness, laid out again in pixels. All frames share one scale of tones."""
    q = [(shrink(e, h, w), shrink(a, h, w) > cut) for e, a in frames]; v = np.concatenate([e[m] for e, m in q if m.any()]); lo, hi = np.percentile(v, (4, 97)); lo -= lift * (hi - lo); return [(np.clip(tones(e, m, rough, lo, hi), low, top), m) for e, m in q]

def blast(frames):
    """An explosion: hot tones above, soot where it has gone cold, grain in both."""
    Y, X = np.mgrid[0:M, 0:M] * 64. / M; nz, fine = noise(41, 4), noise(42, 1.6); out = []
    for i, (e, a) in enumerate(frames):
        h, m = shrink(e, M, M), shrink(a, M, M) > .5; h = h + .022 * at(nz, Y * 1.5 + i, X * 1.5) + .012 * at(fine, Y, X); hot = np.clip(np.floor(1 + 6.9 * (h - .25) / .68 + dither(h.shape) * .3), 1, 7); cold = np.clip(np.floor(9 + 4.5 * h / .27 + dither(h.shape) * .5), 9, 13); out.append((line(np.where(h > .27, hot, cold).astype(int), m), m))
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

# ---- things made of light: thin strokes that are brightest along their middle ----
class Light:
    """Strokes of light on a picture 64 wide, M pixels across."""
    def __init__(self): self.Y, self.X = np.mgrid[0:M, 0:M] * 64. / M; self.F = np.zeros((M, M)); self.spots = []
    def stroke(self, xs, ys, w, b):
        for x, y, r, k in zip(xs, ys, np.broadcast_to(w, len(xs)), np.broadcast_to(b, len(xs))):
            if r > .2 and k > .05: self.F = np.maximum(self.F, k * (1 - ((self.X - x) ** 2 + (self.Y - y) ** 2) / (r * r)))
    def spark(self, x, y, size, tone=7):
        """A glint: one pixel, a small cross, or a cross with long arms."""
        x, y = int(x * M / 64), int(y * M / 64); self.spots.append((x, y, tone))
        for r in range(1, size): self.spots += [(x + r, y, tone - 1 - r), (x - r, y, tone - 1 - r), (x, y + r, tone - 1 - r), (x, y - r, tone - 1 - r)]
    def done(self, cut=.1, rough=.5):
        m = self.F > cut; t = np.clip(np.floor(1 + 7 * self.F + dither(self.F.shape) * rough), 1, 7).astype(int)
        for x, y, c in self.spots:
            if 0 < x < M - 1 and 0 < y < M - 1 and c > 0: t[y, x] = max(c, t[y, x] if m[y, x] else 0); m[y, x] = True
        return t, m
ALONG = np.linspace(0, 1, 40)
def sixteen(draw): return [draw(f, (f + .5) / 16) for f in range(16)]

def flare(seed=3):
    """Light: a sheaf of fine rays of every length that lets go of its middle, glints drifting off."""
    g = np.random.default_rng(seed); R = [(g.uniform(0, 6.283), g.uniform(.35, 1) ** 1.5, g.uniform(.6, 1.5), g.uniform(0, .18)) for _ in range(38)]; D = [(g.uniform(0, 6.283), g.uniform(.3, 1), g.uniform(0, .5), int(g.choice([1, 1, 2, 2, 3]))) for _ in range(34)]
    def draw(f, t):
        L = Light()
        for a, far, w, b in R:
            k = S(t, b - .12, b + .22); gone = S(t, .3 + b, .85 + b * .6); r0, r1 = 30 * far * gone, 30 * far * k; r = r0 + (r1 - r0) * ALONG
            if r1 - r0 > 1: L.stroke(32 + np.cos(a) * r, 32 + np.sin(a) * r, w * (1 - ALONG) ** .6 * (1 - .5 * gone) + .35, (1.05 - .6 * ALONG) * (1 - .5 * gone))
        if t < .5: L.stroke([32], [32], 7 * S(t, -.1, .1) * (1 - S(t, .2, .5)) + .3, 1.3)
        for a, far, b, s in D:
            u = (t - b * .5) / .6
            if 0 < u < 1: r = 5 + 25 * far * u ** .6; L.spark(32 + np.cos(a) * r, 32 + np.sin(a) * r - 3 * u, max(1, round(s * np.sin(np.pi * u))))
        return L.done()
    return sixteen(draw)

def pulse():
    """Sound: a loud note made visible, hundreds of short strokes round a ring that jump with the noise and run outward."""
    g = np.random.default_rng(5); n = 58; loud = soft(g.random((16, n)), (.7, 1.1), mode='wrap'); loud = (loud - loud.min()) / (loud.max() - loud.min())
    def draw(f, t):
        L = Light(); a = np.arange(n) * 6.283 / n
        for late, size, dim in ((0, 1.08, 1.),):
            u = (t - late) / (.95 - late)
            if u <= 0: continue
            r = 3 + 21 * size * u ** .5; high = (loud[(f + int(late * 50)) % 16] ** 3.2 * 15 + .7) * max(0, 1 - u) ** .7 * S(u, -.1, .1)
            for k in range(n):
                if high[k] < .5 or (u > .55 and loud[(f // 2 + 7) % 16, k] < S(u, .55, 1.05)): continue
                q = np.linspace(-.3, 1, 10); L.stroke(32 + np.cos(a[k]) * (r + high[k] * q), 32 + np.sin(a[k]) * (r + high[k] * q), .55, dim * (1.15 - .8 * np.abs(q)) * (1 - .5 * u))
            b = np.linspace(0, 6.283, 260); tremble = np.interp(b, np.append(a, 6.283), np.append(high, high[0])) * .12; on = np.sin(b * 3 + 2 * late * 9) + .5 * np.sin(b * 8) > -1.7 + 2.2 * S(u, .4, 1.); L.stroke(32 + np.cos(b) * (r - 1.5 - tremble), 32 + np.sin(b) * (r - 1.5 - tremble), .6 * on, .55 * dim * (1 - u) + .15)
        return L.done()
    return sixteen(draw)

def mind():
    """Psychic: veils of light that wind into each other, thin threads over a dim haze."""
    nz, fine = noise(61, 9), noise(62, 3.5); Y, X = np.mgrid[0:M, 0:M] * 64. / M; r = np.hypot(X - 32, Y - 32) / 30 + 1e-3; th = np.arctan2(Y - 32, X - 32)
    def draw(f, t):
        turn = th + 2.6 * np.log(r + .25) - 2.4 * t; px, py = np.cos(turn) * (20 + 26 * r), np.sin(turn) * (20 + 26 * r); warp = at(nz, py + 64 + 8 * t, px + 64); v = np.sin(turn * 2 + 1.5 * warp + 5 * r) ; thread = 1 - np.abs(np.sin(turn * 3 + 2.3 * warp + .6 * at(fine, py + 64, px + 64 + 20 * t) + 3 * r))
        edge = (1 - S(r, .42 + .34 * S(t, 0, .25) + .07 * warp, .62 + .34 * S(t, 0, .25) + .07 * warp)) * (r < .98); hole = S(r, 1.1 * S(t, .45, 1.05) - .15, 1.1 * S(t, .45, 1.05) + .12 + .1 * warp); k = edge * hole * S(t, -.1, .12)
        F = k * (.20 + .26 * (v > .1) + .16 * (v > .65) + .75 * S(thread, .72, 1.) * (.5 + .5 * v)) ; m = (k * (.45 + .4 * v + .5 * S(thread, .72, 1.)) > .40) ; L = Light(); g = np.random.default_rng(9)
        for i in range(16): a, d, b = g.uniform(0, 6.283) + 3 * t, g.uniform(.5, 1.05), g.uniform(0, .6); u = (t - b) / .4; L.spark(32 + np.cos(a) * 30 * d, 32 + np.sin(a) * 30 * d, 2 if .25 < u < .7 else 1, 7 if 0 < u < 1 else 0)
        L.F = np.where(m, np.clip(F, .11, 1), 0); return L.done(rough=.6)
    return sixteen(draw)

def pull():
    """Gravity: matter drawn round and into a hole that no light leaves, its near edge burning."""
    g = np.random.default_rng(7); R = [(g.uniform(0, 6.283), g.uniform(.42, 1) , g.uniform(.5, 1.25), g.uniform(.5, 1.4), g.uniform(.35, 1)) for _ in range(64)]
    def draw(f, t):
        L = Light(); size = S(t, -.05, .2) * (1 - S(t, .72, 1.02)); tilt = .36; core = 7.2 * size
        for a, d, w, long, b in R:
            fall = d * (1 - .72 * S(t, .1, .95)) * 29; fall = max(fall, core * 1.15); a0 = a + 6.5 * t / max(.35, d); th = a0 - ALONG * long; r = fall * (1 + .16 * ALONG) * S(t, -.1, .15); x, y = np.cos(th) * r, np.sin(th) * r * tilt; front = np.sin(th) > 0; hide = (~front) & (np.hypot(x, y) < core)
            L.stroke(32 + x * .96 + y * .28, 32 + y * .96 - x * .28, w * (1 - ALONG) ** .5 * ~hide * (.5 + .5 * size), (1.1 - .85 * ALONG) * b * (.65 + .35 * front))
        a = np.linspace(0, 6.283, 90)
        if core > 1: L.stroke(32 + np.cos(a) * (core + .5), 32 + np.sin(a) * (core + .5), 1.1, .72 + .4 * np.sin(a + 3.9))
        tt, m = L.done(); d = np.hypot(L.X - 32, L.Y - 32); hole = (d < core - .3) & ~((L.F > .5) & (L.Y > 33)); tt[hole] = np.where(d[hole] > core - 1.6, 0, 8); m |= hole; return tt, m
    return sixteen(draw)

def rift():
    """Space: the air tears open on a black sky with stars in it; the edge burns, splinters fly, and it closes."""
    g = np.random.default_rng(23); n = 46; u = np.linspace(-1, 1, n); left, right = (np.cumsum(g.standard_normal(n)) * .0 + g.uniform(.45, 1.25, n) for _ in range(2)); bend = np.interp(u, np.linspace(-1, 1, 9), g.uniform(-4, 4, 9)); stars = [(g.uniform(-9, 9), g.uniform(-22, 22), int(g.choice([1, 1, 1, 2]))) for _ in range(40)]; bits = [(g.uniform(0, 6.283), g.uniform(.5, 1), g.uniform(1, 2.6), g.uniform(0, 6)) for _ in range(20)]; neb = noise(71, 7)
    def draw(f, t):
        L = Light(); Y, X = L.Y, L.X; long = 29 * S(t, -.12, .16) * (1 - .5 * S(t, .7, 1)); wide = 10.5 * S(t, .04, .32) * (1 - S(t, .6, 1.)); v = (Y - 32) / max(long, 1); prof = np.sqrt(np.clip(1 - np.abs(v) ** 1.5, 0, 1)); mid = 32 + np.interp(v, u, bend) + 2.5 * v; x0, x1 = mid - wide * prof * np.interp(v, u, left), mid + wide * prof * np.interp(v, u, right)
        inside = (X > x0) & (X < x1) & (np.abs(v) < 1); near = np.minimum(np.abs(X - x0), np.abs(X - x1)); on = np.abs(v) < 1; flick = 1 + .35 * np.sin(Y * 2.1 + f * 2.7); L.F = np.where(on & (near < 1.5 * flick), 1.05 - .5 * near / flick, np.where(on & ~inside & (near < 3.2 * prof * flick), .36 - .07 * near, 0))
        for a, far, s, turn in bits:
            q = S(t, .06, .8); k = s * (1 - S(t, .55, .95)); x, y = 32 + np.cos(a) * (4 + 25 * far * q), 32 + np.sin(a) * (4 + 26 * far * q); d = turn + 4 * t; L.stroke(x + np.cos(d) * k * (ALONG[::5] - .5) * 3, y + np.sin(d) * k * (ALONG[::5] - .5) * 3, k * .55 * (1 - ALONG[::5] * .8), .9 - .5 * ALONG[::5])
        tt, m = L.done(); void = inside & (near >= 1.1); cloud = at(neb, Y * 2, X * 2 + 3 * t); tt = np.where(void, np.where(cloud > 1.1, 2, np.where(cloud > .35, 1, 8)), tt); m |= void
        for x, y, s in stars:
            x, y = int((32 + x) * M / 64), int((32 + y) * M / 64)
            if void[y, x] and (x + y + f // 2) % 5: tt[y, x] = 7
            if s == 2 and void[y, x]:
                for dx, dy in ((1, 0), (-1, 0), (0, 1), (0, -1)):
                    if void[y + dy, x + dx]: tt[y + dy, x + dx] = 4
        return tt, m
    return sixteen(draw)

def burn():
    """Acid: a heavy, low splash that clings, runs down in strings and eats itself away while fumes rise from it."""
    g = np.random.default_rng(31); R = [(g.uniform(-1, 1), g.uniform(.35, 1), g.uniform(0, .1), g.uniform(1.1, 2.9)) for _ in range(34)]; pool = [(g.uniform(-22, 22), g.uniform(0, 5), g.uniform(2, 4.2), g.uniform(0, 6.3)) for _ in range(26)]; D = [(g.uniform(-1.1, 1.1), g.uniform(.3, 1.1), int(g.choice([1, 1, 2, 2, 3]))) for _ in range(46)]; fumes = [(g.uniform(-20, 20), g.uniform(0, .7), g.uniform(-3, 3)) for _ in range(26)]; nz, hol = noise(33, 2.4), noise(34, 4.5); Y, X = np.mgrid[0:M, 0:M] * 64. / M
    pos = lambda a, v, u: (32 + a * 9 + a * 24 * u ** .7, 51 - v * (1.25 - abs(a) * .6) * 118 * u * (1 - u * 1.25))
    def draw(f, t):
        Z = np.zeros((M, M)); eat = S(t, .4, 1.02)
        wy, wx = Y + 1.1 * at(nz, Y * 1.4 + f * 2, X * 1.4), X + 1.5 * at(nz, Y * 1.4 + 60, X * 1.4 + f)
        for x, y, r, p in pool: q = r * S(t, -.05 + abs(x) * .008, .18 + abs(x) * .01) * (1 + .25 * np.sin(p + f * 1.1)) * (1 - .4 * eat) + .01; Z = np.maximum(Z, np.sqrt(np.clip(q * q - (wx - 32 - x * S(t, -.2, .25)) ** 2 * .6 - ((wy - 53 - y * .6) * 1.5) ** 2, 0, None)))
        for a, v, b, w in R:
            u1 = min((t - b) * 1.15, .8)
            for j in range(40):
                u = u1 - .27 * j / 40
                if u < 0: break
                x, y = pos(a, v, u); ww = w * (1 - j / 44) ** .7 * (1 - .5 * eat) * np.clip(.9 + .5 * at(nz, u * 110 + a * 40, a * 70), .3, 1.3); Z = np.maximum(Z, np.sqrt(np.clip(ww * ww - (wx - x) ** 2 - (wy - y) ** 2, 0, None)))
        m = Z > .25; z = soft(Z, .7); gy, gx = np.gradient(z); h = .40 + .42 * (.6 * gx + .62 * gy) + .05 * z + .03 * at(nz, Y * 2, X * 2); bite = at(hol, Y * 1.5 + 20, X * 1.5) - (2.6 - 4.4 * eat); m &= bite < 0; tt = tones(h, m, .25, .10, .74); tt = np.where(m & (bite > -.3) & (eat > .05), 7, tt)
        DROP = {1: [(0, 0, 5)], 2: [(0, 0, 7), (0, 1, 5), (1, 0, 4), (1, 1, 2)], 3: [(0, 1, 5), (1, 0, 7), (1, 1, 5), (1, 2, 3), (2, 0, 5), (2, 1, 3), (2, 2, 2), (3, 1, 1)]}
        for a, v, s in D:
            x, y = pos(a, v, t * .9); x, y = int(x * M / 64), int(y * M / 64)
            for dy, dx, c in DROP[s if t < .6 else 1]:
                if 0 < y + dy < M - 14 - 10 * v and 0 < x + dx < M - 1 and t < .93: m[y + dy, x + dx] = True; tt[y + dy, x + dx] = c
        for x, b, s in fumes:
            u = (t - .15 - b * .7) / .4
            if 0 < u < 1:
                for j in range(4): q, w = int((46 - 30 * u - j * 1.1) * M / 64), int((32 + x + s * np.sin(u * 5 + j * .5)) * M / 64); m[q, w] = True; tt[q, w] = (5, 4, 3, 2)[j]
        return tt, m
    return sixteen(draw)

def mend():
    """Healing: soft ribbons of light that sway as they climb, small leaves and glints carried up with them."""
    g = np.random.default_rng(43); T = [(-22 + 44 * i / 7 + g.uniform(-2, 2), g.uniform(0, 6.283), g.uniform(.8, 1.25), g.uniform(0, .3), g.uniform(.6, 1.35)) for i in range(8)]; B = [(g.uniform(0, 6.283), g.uniform(7, 25), g.uniform(0, .55), int(g.integers(0, 4)), g.uniform(.7, 1.2)) for _ in range(80)]
    LEAF = ([(0, 0, 3), (0, 1, 5), (1, 1, 6), (1, 2, 4), (2, 2, 2)], [(0, 1, 6), (1, 0, 5), (1, 1, 4), (2, 0, 2)], [(1, 0, 3), (0, 1, 6), (1, 1, 5), (0, 2, 5), (0, 3, 2)], [(0, 0, 5), (0, 1, 6), (1, 1, 4), (1, 2, 5), (1, 3, 2)])
    def draw(f, t):
        L = Light()
        for x0, ph, v, b, w in T:
            u = np.linspace(0, 1, 70); head = (t - b) * 1.7 * v; y = 60 - 62 * head + 30 * v * u; on = (y > 3) & (y < 60); x = 32 + x0 * (1 - .25 * (60 - y) / 60) + 3.2 * np.sin(y * .16 + ph); L.stroke(x, y, w * np.sin(np.pi * (u * .93 + .05)) ** .8 * on, (1.05 - .85 * u) * (.8 + .25 * np.sin(y * .16 + ph + 1.2)))
        tt, m = L.done()
        for a, r, b, k, v in B:
            u = (t - b) / .5 * v
            if not 0 < u < 1: continue
            th = a + 4 * u; x, y = int((32 + np.cos(th) * r) * M / 64), int((56 - 46 * u + np.sin(th) * r * .2) * M / 64); shape = LEAF[(k + int(u * 5)) % 4] if k else [(1, 1, 7), (0, 1, 5), (2, 1, 5), (1, 0, 5), (1, 2, 5)]
            for dy, dx, c in shape:
                if 0 < y + dy < M - 1 and 0 < x + dx < M - 1: m[y + dy, x + dx] = True; tt[y + dy, x + dx] = c
        return tt, m
    return sixteen(draw)

def gas():
    """Poison: a thick cloud that boils, lit at its rim, with bubbles that swell in it and burst."""
    g = np.random.default_rng(17); L = [(g.uniform(0, 6.283), g.uniform(0, 1) ** .6, g.uniform(.65, 1.3), g.uniform(0, 6.283)) for _ in range(64)]; nz, big = noise(19, 2.6), noise(20, 8); B = [(g.uniform(-22, 22), g.uniform(-14, 18), g.uniform(1.6, 3.4), g.uniform(0, .75)) for _ in range(20)]; Y, X = np.mgrid[0:M, 0:M] * 64. / M
    def draw(f, t):
        Z = np.full((M, M), -9.); ex = S(t, -.3, .5); wy, wx = Y + .7 * at(nz, Y * 1.5, X * 1.5 + f * 1.4), X + .7 * at(nz, Y * 1.5 + 50, X * 1.5)
        for a, d, r, p in L: x, y = 32 + np.cos(a + .5 * t) * d * 21 * ex, 33 + np.sin(a + .5 * t) * d * 17 * ex; rr = (7.5 - 3.6 * d) * r * (.55 + .45 * ex) * (1 + .12 * np.sin(p + f * .8)) * (1 - .3 * S(t, .5, 1)); k = 1 - ((wx - x) ** 2 + (wy - y) ** 2) / rr ** 2; Z = np.maximum(Z, np.where(k > 0, np.sqrt(np.maximum(k, 0)) * rr + 5 * (1 - d) + 2.5 * np.sin(p), -9))
        m = Z > -9; z = soft(np.where(m, Z, 0), .6); gy, gx = np.gradient(z); h = .5 + .34 * (.62 * gx + .68 * gy + .5) / np.sqrt(gx * gx + gy * gy + 1) + .04 * (z - soft(z, 3)) - .005 * (Y - 32); m &= at(big, Y * 1.4 - f, X * 1.4 + f) + .3 * at(nz, Y * 1.4, X * 1.4) > -3.1 + 4.9 * S(t, .42, 1.04); m &= soft(m * 1., 1) > .3; tt = np.minimum(tones(h, m, .5, .36, 1.02), 6)
        for x, y, r, b in B:
            u = (t - b) / .22
            if not 0 < u < 1.25: continue
            d = np.hypot(X - 32 - x, Y - 32 - y + 7 * u); q = r * min(1, u * 1.3)
            if u < 1: ring = np.abs(d - q) < .5; body = d < q; tt = np.where(body, np.maximum(tt - 1, 1), tt); tt = np.where(ring, 5, tt); m = m | ring; gl = np.hypot(X - 32 - x + q * .4, Y - 32 - y + 7 * u + q * .4) < .55; tt = np.where(gl, 7, tt); m |= gl
            else: ring = (np.abs(d - q * 1.5) < .5) & (((X * 1.5).astype(int) + (Y * 1.5).astype(int)) % 3 == 0); tt = np.where(ring, 6, tt); m = m | ring
        return tt, m
    return sixteen(draw)

def knock():
    """A blow: hard slivers of light thrown out from one point, grit among them, over in a moment."""
    g = np.random.default_rng(53); R = [(q + g.normal(0, s), far * g.uniform(.45, 1), g.uniform(.5, w), g.uniform(0, .12)) for q, s, far, w, n in ((.45, .13, 1.04, 2.3, 9), (3.75, .16, 1.04, 2.1, 9), (2.2, .2, .7, 1.4, 5), (5.4, .2, .7, 1.4, 5), (0, 3, .5, 1, 10)) for _ in range(n)]; D = [(g.uniform(0, 6.283), g.uniform(.4, 1), g.uniform(-.2, 1), int(g.integers(1, 3))) for _ in range(40)]
    def draw(f, t):
        L = Light()
        for a, far, w, b in R:
            head, tail = 30 * far * S(t, b - .18, b + .3) , 30 * far * S(t, b + .08, b + .72); r = tail + (head - tail) * ALONG; L.stroke(32 + np.cos(a) * r, 32 + np.sin(a) * r, w * np.sin(np.pi * (.12 + .88 * ALONG)) ** .7 * (1 - .6 * S(t, .3, .9)) + .15, 1.1 - .35 * ALONG - .35 * S(t, .3, .9)) if head - tail > 1 else None
        if t < .3: L.stroke([32], [32], 8 * (1 - S(t, .05, .32)) + .3, 1.25)
        tt, m = L.done()
        for a, far, w, s in D:
            r = 31 * far * S(t, -.05, .75); x, y = int((32 + np.cos(a) * r) * M / 64), int((32 + np.sin(a) * r + 14 * t * t * w) * M / 64)
            if t < .85 and 1 < x < M - 3 and 1 < y < M - 3:
                for dx, dy, c in ((0, 0, 13), (1, 0, 12), (0, 1, 11), (1, 1, 10))[:s * s]: m[y + dy, x + dx] = True; tt[y + dy, x + dx] = c
        return tt, m
    return sixteen(draw)


# ---- pillars and beams, one surface for each kind of power; they repeat up and down and round ----
def _weave(seed, h, w, cy, cx, octaves=4):
    """Noise of unit strength that repeats both ways."""
    from generate_fx_art import tiled
    n = tiled(h, w, cy, cx, np.random.default_rng(seed), octaves); return n / n.std()
def _level(v, lo, hi, a, b): return np.clip(np.floor(a + (b - a + .99) * np.clip((v - lo) / (hi - lo), 0, 1) + dither(v.shape) * .5), a, b).astype(int)
def shaft(h=128, w=64):
    """A shaft of light: straight fine rays side by side, open between them, with slow brighter stretches."""
    rays = _weave(1, h, w, 1, 20, 2); rays = np.repeat(rays[:1], h, 0); slow = _weave(2, h, w, 3, 10, 2); v = rays + .45 * slow; return [(_level(v, -1.2, 1.9, 3, 7), v > -.75)]
def flow(h=128, w=64):
    """Running liquid: strands that swing and join, foam on their crests."""
    y, x = np.mgrid[0:h, 0:w]; bend = np.round(3 * np.sin(2 * np.pi * (y / h * 2)) + 2 * np.sin(2 * np.pi * (y / h * 3 + .3))).astype(int); n = _weave(3, h, w, 4, 9, 4)[y, (x + bend) % w]; foam = _weave(4, h, w, 16, 16, 2)[y, (x + bend) % w]
    t = _level(n, -1.6, 1.5, 2, 5); return [(np.where((n > .75) & (foam > .2), 7, np.where((n > .55) & (foam > -.3), 6, t)), n > -1.9)]
def gale(h=128, w=64):
    """Fast air: long thin streaks with nothing between them."""
    y, x = np.mgrid[0:h, 0:w]; lean = np.round(y / h * w * .5).astype(int); n = _weave(5, h, w, 4, 20, 2)[y, (x + 2 * lean) % w]; return [(_level(n, .55, 2, 4, 7), n > .55)]
def grit(h=128, w=64):
    """A spout of earth or smoke: lumps that roll over each other, lit from above."""
    n = _weave(6, h, w, 10, 6, 4); lit = n - np.roll(n, 3, 0); return [(_level(lit + .25 * n, -1.1, 1.1, 2, 6), n > -.85)]
def zone():
    """The rim of a marked place, bent round it: a clear line outside, short dashes inside."""
    h, w = 8, 48; y, x = np.mgrid[0:h, 0:w]; t = np.zeros((h, w), int); m = (y > 4) | ((y > 0) & (y < 4) & (x % 12 < 5)); t[:] = 5; t[y == 7] = 1; t[y == 5] = 6; t[(y < 4) & (x % 12 == 4)] = 2; return [(t, m)]
def path():
    """Arrow heads one after the other along a marked way, and its two edges."""
    h, w = 24, 32; y, x = np.mgrid[0:h, 0:w]; d = np.abs(x - 15.5); k = (y - np.floor(d * .8)) % 24; head = (k >= 6) & (k < 12) & (d < 11); rim = d > 13; t = np.where(rim, np.where(d > 15, 1, 5), np.where(k >= 11, 2, 5)); return [(t.astype(int), head | rim)]
