"""Paints the forging screens (textures/gui/forge). Every piece is a height map lit by the forge, then cut down to a few tones.

Run from the repository root: python3 tools/forge_screens.py
"""
import os
import numpy as np
from PIL import Image, ImageDraw, ImageFilter

OUT = "src/main/resources/assets/eternia/textures/gui/forge/"
W, H = 302, 216
FIRE, MOON = (1.0, .56, .24), (.42, .55, .95)


def rng(seed): return np.random.default_rng(seed)


def noise(w, h, sx, sy, seed):
    """Smooth noise, 0 to 1. sx and sy are the size of its blobs."""
    r = rng(seed).random((max(2, int(h / sy) + 2), max(2, int(w / sx) + 2)))
    im = Image.fromarray((r * 255).astype("uint8")).resize((w, h), Image.BICUBIC)
    return np.asarray(im) / 255.0


def grain(w, h, seed): return .5 * noise(w, h, 26, 2, seed) + .3 * noise(w, h, 9, 1, seed + 1) + .2 * noise(w, h, 2, 1, seed + 2)
def blur(a, r):
    lo, hi = float(a.min()), float(a.max()) + 1e-6
    im = Image.fromarray(((a - lo) / (hi - lo) * 255).astype("uint8")).filter(ImageFilter.GaussianBlur(r))
    return np.asarray(im) / 255.0 * (hi - lo) + lo


def rgb(c): return np.array([(c >> 16) & 255, (c >> 8) & 255, c & 255]) / 255.0


def inside(mask, most=99):
    """How many pixels each point lies inside the shape."""
    out, m = np.zeros(mask.shape), np.pad(mask, 1)
    for i in range(most):
        if not m.any(): break
        out += m[1:-1, 1:-1]
        a = m & np.roll(m, 1, 0) & np.roll(m, -1, 0) & np.roll(m, 1, 1) & np.roll(m, -1, 1)
        if i % 2: a &= np.roll(np.roll(m, 1, 0), 1, 1) & np.roll(np.roll(m, -1, 0), -1, 1) & np.roll(np.roll(m, 1, 0), -1, 1) & np.roll(np.roll(m, -1, 0), 1, 1)
        m = a
    return out


class Relief:
    def __init__(s, w, h):
        s.w, s.h = w, h
        s.z = np.zeros((h, w)); s.a = np.zeros((h, w, 3)); s.s = np.zeros((h, w)); s.e = np.zeros((h, w, 3)); s.on = np.zeros((h, w), bool)
        s.Y, s.X = np.mgrid[0:h, 0:w]

    def poly(s, *pts):
        im = Image.new("1", (s.w, s.h)); ImageDraw.Draw(im).polygon([tuple(p) for p in pts], fill=1)
        return np.asarray(im).copy()
    def box(s, x, y, w, h): return (s.X >= x) & (s.X < x + w) & (s.Y >= y) & (s.Y < y + h)
    def disc(s, x, y, r, ry=None): return ((s.X - x) / r) ** 2 + ((s.Y - y) / (ry or r)) ** 2 <= 1

    def put(s, mask, colour, z=2.0, bevel=2, tex=None, rough=.0, shine=.0, base=None, tint=.35):
        """Adds a slab. tex (0 to 1) varies its colour, rough its surface."""
        d = np.minimum(inside(mask, bevel + 1), bevel) / max(1, bevel)
        lift = (s.z if base is None else base) + z * np.sqrt(np.clip(d, 0, 1))
        c = rgb(colour) if isinstance(colour, int) else colour
        c = np.broadcast_to(c, (s.h, s.w, 3)).copy()
        if tex is not None:
            c = c * (1 + tint * 2 * (tex - .5))[..., None]; lift = lift + rough * (tex - .5)
        s.z = np.where(mask, lift, s.z); s.a = np.where(mask[..., None], c, s.a); s.s = np.where(mask, shine, s.s); s.on |= mask
        s.e = np.where(mask[..., None], 0, s.e)

    def rivet(s, x, y, r=2.4, colour=0x8c8f96):
        m = s.disc(x, y, r); d = np.clip(1 - ((s.X - x) ** 2 + (s.Y - y) ** 2) / (r * r), 0, 1)
        s.z = np.where(m, s.z + 2.6 * np.sqrt(d), s.z); s.a[m] = rgb(colour); s.s[m] = .8; s.on |= m

    def glow(s, mask, colour, power=1.0):
        s.e = np.where(mask[..., None], rgb(colour) * (power if np.isscalar(power) else power[..., None]), s.e); s.on |= mask

    def light(s, lamps, ambient=(.20, .19, .28), shadow=True, tones=15, dark=.85):
        gy, gx = np.gradient(s.z)
        n = np.dstack([-gx, -gy, np.ones_like(s.z) * .9]); n /= np.linalg.norm(n, axis=2, keepdims=True)
        ao = np.clip(1 - np.clip(blur(s.z, 4) - s.z, 0, 9) * .10, .35, 1)
        out = s.a * np.array(ambient) * ao[..., None]
        for (lx, ly, lz, col, power, reach) in lamps:
            v = np.dstack([lx - s.X, ly - s.Y, lz - s.z]); d = np.linalg.norm(v, axis=2); v /= d[..., None]
            dif = np.clip((n * v).sum(2), 0, 1); half = v + np.array([0, 0, 1]); half /= np.linalg.norm(half, axis=2, keepdims=True)
            spec = np.clip((n * half).sum(2), 0, 1) ** 22 * s.s
            lit = np.ones_like(d)
            if shadow:
                for t in range(1, 22):
                    px = np.clip((s.X + v[..., 0] * t).round().astype(int), 0, s.w - 1); py = np.clip((s.Y + v[..., 1] * t).round().astype(int), 0, s.h - 1)
                    lit = np.minimum(lit, np.clip(1 - (s.z[py, px] - (s.z + v[..., 2] * t + .6)) * .35, .25, 1))
            fall = power / (1 + (d / reach) ** 2)
            out += (s.a * dif[..., None] + spec[..., None] * .9) * (np.array(col) * fall[..., None]) * (lit * (.5 + .5 * ao))[..., None]
        out += s.e
        return tone(out, tones, dark)


def tone(c, tones=15, dark=.85):
    """Few brightness steps, cool shadows and warm lights, so it reads as painted pixels."""
    c = c / (1 + .18 * c)
    l = np.clip(c.max(2), 1e-4, 1.2)
    b = np.indices(l.shape).sum(0) % 2 * .30 - .15
    q = np.clip((np.round(np.sqrt(l) * tones + b * .6) / tones) ** 2, 0, 1)
    c = c * (q / l)[..., None]
    sh = np.clip(1 - q * 3, 0, 1)[..., None]
    c = c * (1 - .25 * sh) + np.array([.030, .024, .048]) * sh * dark
    return np.clip(c, 0, 1)


def save(name, c, alpha=None):
    a = np.ones(c.shape[:2]) if alpha is None else alpha
    im = np.dstack([c, a]); im[a <= 0] = 0
    Image.fromarray((np.clip(im, 0, 1) * 255).round().astype("uint8"), "RGBA").save(OUT + name + ".png", optimize=True)


# ---- materials ----
def wall(r, seed, colour=0x6d675f, bw=34, bh=15):
    g = rng(seed); y = -4; row = 0
    r.put(r.box(0, 0, r.w, r.h), 0x2b2724, 0, 1, noise(r.w, r.h, 3, 3, seed), 1)
    while y < r.h:
        x = -int(g.integers(0, bw)); h = bh + int(g.integers(-1, 2))
        while x < r.w:
            w = int(bw * g.uniform(.65, 1.3)); m = r.box(x + 1, y + 1, w - 2, h - 2)
            for cx, cy in ((x + 1, y + 1), (x + w - 2, y + 1), (x + 1, y + h - 2), (x + w - 2, y + h - 2)): m &= ~((r.X == cx) & (r.Y == cy))
            if g.random() < .3:
                cx = x + w * g.random(); m &= ~r.disc(cx, y + (h if g.random() < .5 else 0), 4, 2.5)
            c = rgb(colour) * g.uniform(.72, 1.18) * np.array([1, g.uniform(.95, 1.02), g.uniform(.9, 1.06)])
            t = .6 * noise(r.w, r.h, 6, 5, int(g.integers(1e6))) + .4 * noise(r.w, r.h, 1.6, 1.6, int(g.integers(1e6)))
            r.put(m, c, g.uniform(2, 4.2), 3, t, 2.1, base=np.zeros((r.h, r.w)))
            x += w
        y += h; row += 1


def planks(r, x, y, w, h, seed, colour=0x6b4a2e, size=22, upright=False, z=2.5, nails=True):
    g = rng(seed); at = 0; full = w if upright else h
    while at < full:
        s = min(size + int(g.integers(-2, 3)), full - at)
        if full - at - s < 7: s = full - at
        m = r.box(x + at, y, s - 1, h) if upright else r.box(x, y + at, w, s - 1)
        t = grain(r.h, r.w, int(g.integers(1e6))).T if upright else grain(r.w, r.h, int(g.integers(1e6)))
        c = rgb(colour) * g.uniform(.78, 1.15)
        r.put(m, c, z, 2, t, 2.6, .05, tint=.55, base=np.zeros((r.h, r.w)))
        for _ in range(2):   # knots
            kx, ky = (x + at + s / 2, y + g.random() * h) if upright else (x + g.random() * w, y + at + s / 2)
            k = r.disc(kx, ky, *((2.5, 5) if upright else (5, 2.5))) & m
            r.a[k] *= .6; r.z[k] -= .8
        if nails:
            for q in (5, (h if upright else w) - 6):
                r.rivet(*((x + at + s / 2, y + q) if upright else (x + q, y + at + s / 2)), 1.6, 0x55575c)
        at += s


def iron(r, m, seed, colour=0x5b6068, z=3, bevel=2, shine=.7):
    t = .55 * noise(r.w, r.h, 7, 6, seed) + .3 * noise(r.w, r.h, 3, 3, seed + 1) + .15 * noise(r.w, r.h, 1.3, 1.3, seed + 2)
    r.put(m, colour, z, bevel, t, .8, shine, base=blur(r.z, 3), tint=.3)


# ---- the scenes ----
def bench():
    r = Relief(W, H); planks(r, 0, 0, W, H, 11, 0x6e4c30, 25)
    g = rng(5)
    for _ in range(26):   # cuts and burns of old work
        x, y, l, a = g.random() * W, g.random() * H, g.uniform(5, 26), g.uniform(-.5, .5)
        for i in range(int(l)):
            px, py = int(x + i * np.cos(a)), int(y + i * np.sin(a))
            if 0 <= px < W and 0 <= py < H: r.z[py, px] -= 1.6; r.a[py, px] *= .65
    for (x, y, q) in ((282, 60, 15), (18, 190, 18), (150, 150, 12)):
        d = np.clip(1 - np.hypot(r.X - x, (r.Y - y) * 1.3) / q, 0, 1); r.a *= (1 - .55 * d)[..., None]
    # a file and tongs left at the edges
    iron(r, r.poly((262, 26), (300, 34), (300, 39), (261, 30)), 61, 0x70757d, 3); 
    return r.light([(40, -30, 90, (1, .72, .42), 2.1, 190), (300, 230, 60, FIRE, 1.1, 120)], (.24, .21, .28))


def parchment():
    w, h = 100, 108; r = Relief(w, h)
    edge = noise(w, h, 5, 5, 3) * 3.4
    m = (r.X > edge) & (r.X < w - 1 - edge) & (r.Y > edge * .8) & (r.Y < h - 1 - edge * .8)
    r.put(m, 0xd9bd87, 1.5, 2, .6 * noise(w, h, 14, 14, 4) + .4 * noise(w, h, 1.5, 1.5, 5), 1.4, tint=.22)
    r.a *= (1 - .45 * np.clip(1 - inside(m, 9) / 9, 0, 1))[..., None]
    ink = rgb(0x7d5a38)
    line = m & (((r.X - 8) % 12 == 0) | ((r.Y - 6) % 12 == 0)) & (inside(m, 7) > 6); r.a[line] = r.a[line] * .78 + ink * .10
    for q in (32, 38):   # compass circles
        d = np.abs(np.hypot(r.X - 50, r.Y - 46) - q) < .55; r.a[d & m & ((r.X + r.Y) % 5 > 0)] = ink
    for x, y, dx, dy in ((10, 88, 80, 0), (10, 85, 0, 6), (50, 86, 0, 4), (89, 85, 0, 6)): r.a[r.box(x, y, max(1, dx), max(1, dy)) & m] = ink
    for x, y in ((8, 7), (w - 9, 7), (8, h - 9), (w - 9, h - 9)): r.rivet(x, y, 2.6, 0xb98a3c)
    save("parchment", r.light([(20, -40, 80, (1, .82, .58), 2.0, 170)], (.33, .29, .30), tones=20), m.astype(float))


def hearth():
    """Crucible: a brick hearth with a deep arch of coals behind the pot."""
    r = Relief(W, H); wall(r, 21, 0x6f625a)
    cx, top, base = 151, 62, 134
    arch = ((r.Y >= 112) & (np.abs(r.X - cx) <= 108) | (((r.X - cx) / 108.0) ** 2 + ((r.Y - 112) / 54.0) ** 2 <= 1)) & (r.Y <= base)
    ring = ((r.Y >= 112) & (np.abs(r.X - cx) <= 121) | (((r.X - cx) / 121.0) ** 2 + ((r.Y - 112) / 67.0) ** 2 <= 1)) & (r.Y <= base) & ~arch
    ang = np.arctan2((112 - r.Y) * 1.9, r.X - cx); key = np.floor((ang + 4) * 6.4)
    seam = np.abs(((ang + 4) * 6.4) % 1 - .5) > .455
    v = rng(3).random(200)[(key % 200).astype(int)]
    r.put(ring, 0x86705f, 5.5, 2, .5 * v + .5 * noise(W, H, 3, 3, 9), 2, tint=.5, base=np.zeros((H, W)) + 2); r.z[ring & seam] -= 4; r.a[ring & seam] *= .5
    depth = np.clip((r.Y - 58) / 76.0, 0, 1)
    r.put(arch, 0x2a1a16, 0, 1, base=np.zeros((H, W)) - 6)
    r.glow(arch, 0xff5a18, .10 + .55 * depth ** 2 * (.6 + .8 * noise(W, H, 16, 12, 77)))
    # coals
    g = rng(14)
    for i in range(170):
        x, y = cx + g.uniform(-106, 106), g.uniform(114, 134); q = g.uniform(3, 6)
        m = r.disc(x, y, q, q * .75) & arch
        hot = g.random() ** 1.6
        r.put(m, 0x2c2320, 3, 2, noise(W, H, 2, 2, i), 2, base=np.zeros((H, W)) - 3)
        r.glow(m, 0xff6a1c if hot < .7 else 0xffb648, hot * .95 * np.clip(noise(W, H, 3, 3, 400 + i) * 1.3, .2, 1))
    # ledge under the hearth, dark enough for words
    r.put(r.box(0, 134, W, 7), 0x7a6a5d, 5, 2, noise(W, H, 6, 2, 31), 2, base=np.zeros((H, W)) + 3)
    iron(r, r.box(22, 134, 258, 7), 71, 0x555a62, 3)
    for x in range(34, 280, 26): r.rivet(x, 137, 2)
    r.a[142:] *= .62
    return r.light([(cx, 104, 26, FIRE, 5.2, 62), (cx, 40, 90, (1, .7, .45), .55, 150), (-10, -10, 90, MOON, .5, 130)], (.17, .16, .24))


def smithy():
    """Anvil: the wall with hanging tools, the forge glowing at the left, and the anvil itself."""
    r = Relief(W, H); wall(r, 33, 0x625d5b)
    planks(r, 0, 52, W, 7, 3, 0x5d402a, 9, z=5, nails=False)
    r.a[60:140] *= .60
    # chains
    for x in (9, 292):
        for y in range(59, 128, 8):
            o = r.disc(x, y + 4, 2.6, 4.6) & ~r.disc(x, y + 4, 1.1, 2.8); iron(r, o, y, 0x767b84, 4, 1)
    planks(r, 14, 192, 274, 24, 9, 0x5e4029, 19, upright=True, z=4, nails=False)      # the stump
    iron(r, r.box(12, 207, 278, 5), 3, 0x4c5058, 4)
    # anvil: face with a horn, waist and foot
    face = r.poly((0, 140), (10, 138), (300, 138), (300, 153), (284, 160), (40, 160), (18, 151))
    body = r.poly((44, 159), (280, 159), (256, 170), (252, 184), (274, 196), (276, 202), (26, 202), (28, 196), (50, 184), (46, 170))
    iron(r, body, 81, 0x41454e, 7, 6, .5); r.put(face, 0x33363e, 9, 3, noise(W, H, 9, 6, 84), .5, .5, base=np.zeros((H, W)) + 7, tint=.2)
    edge = r.box(6, 138, 292, 3); r.a[edge & face] = rgb(0x9aa0a8); r.z[edge] += 1.5; r.s[edge] = 1
    return r.light([(-6, 96, 46, FIRE, 5.0, 88), (308, 40, 70, MOON, 1.1, 110), (151, 60, 80, (1, .74, .5), 1.0, 120)], (.17, .16, .24))


def bath():
    """Quench: a cutaway oak trough bound with iron. The water moves in the game."""
    r = Relief(W, H); wall(r, 47, 0x5d6063); r.a[:134] *= .8
    planks(r, 0, 168, W, 48, 13, 0x4d3827, 16, nails=False)
    planks(r, 34, 60, 234, 72, 19, 0x7a5333, 17, upright=True, z=6)
    hole = r.box(56, 66, 190, 52)
    r.put(hole, 0x16222c, 0, 1, noise(W, H, 9, 4, 2), 1, base=np.zeros((H, W)) - 5)
    rim = r.box(28, 55, 246, 11); planks_m = grain(W, H, 5)
    r.put(rim, 0x8a603a, 5, 2, planks_m, 2, base=np.zeros((H, W)) + 6)
    for x in (40, 251): iron(r, r.box(x, 66, 10, 66), x, 0x565b64, 4); [r.rivet(x + 5, y, 2.2) for y in (74, 97)]
    iron(r, r.box(30, 121, 242, 9), 55, 0x565b64, 5)
    for x in range(44, 268, 24): r.rivet(x, 125, 2.2)
    return r.light([(-4, 70, 60, FIRE, 3.0, 84), (240, 10, 70, MOON, 1.7, 120), (151, 80, 60, (.55, .8, .95), .5, 70)], (.17, .18, .27))


def stand():
    """Grindstone: a bench frame, with room for the turning wheel."""
    r = Relief(W, H); wall(r, 59, 0x67605a); r.a[:134] *= .72
    planks(r, 0, 160, W, 56, 15, 0x55402c, 18, nails=False)
    for x in (92, 199):
        t = grain(H, W, x).T
        r.put(r.poly((x, 92), (x + 11, 92), (x + 15, 168), (x - 4, 168)), 0x75502f, 7, 3, t, 2, tint=.5); iron(r, r.box(x - 1, 96, 13, 12), x, 0x575c65, 4); r.rivet(x + 5.5, 102, 3)
    r.put(r.box(84, 128, 134, 9), 0x6b4a2c, 7, 3, grain(W, H, 6), 2)
    # rack with files at the right, sharpening stones at the left
    r.put(r.box(228, 74, 62, 6), 0x6b4a2c, 6, 2, grain(W, H, 7), 2); r.put(r.box(12, 106, 58, 6), 0x6b4a2c, 6, 2, grain(W, H, 8), 2)
    for i, x in enumerate((236, 250, 264, 278)):
        iron(r, r.box(x - 2, 80, 4, 22 + i % 2 * 5), x, 0x7f858d, 4); r.put(r.box(x - 3, 66, 6, 9), 0x8a5a30, 5, 2)
    for x, c in ((18, 0x7c8791), (34, 0x9a8268), (52, 0x5d6a63)): r.put(r.box(x, 98, 13, 8), c, 5, 2, noise(W, H, 2, 2, x), 2)
    return r.light([(-8, 40, 60, FIRE, 3.6, 96), (300, 10, 80, MOON, 1.0, 120), (151, 60, 70, (1, .8, .55), 1.0, 90)], (.17, .16, .24))


def wheel():
    """Eight turns of an eighth of a spoke gap each; the light stays still while the stone moves."""
    s = 73; c = 36; frames = []
    big = noise(s * 3, s * 3, 4, 4, 91) * .5 + noise(s * 3, s * 3, 1.5, 1.5, 92) * .5
    for f in range(8):
        r = Relief(s, s); a = f / 8 * np.pi / 2; dx, dy = r.X - c, r.Y - c
        u, v = dx * np.cos(a) + dy * np.sin(a), -dx * np.sin(a) + dy * np.cos(a)
        # four-fold, so eight frames of a quarter turn loop
        q = np.maximum(np.abs(u), np.abs(v)); p = np.where(np.abs(u) > np.abs(v), np.sign(u) * v, -np.sign(v) * u)
        t = big[(q * 1.4).astype(int) % (s * 3), (p + 80).astype(int) % (s * 3)]
        r.put(r.disc(c, c, 35.6), 0x9c958b, 7, 5, t, 1.3, .1, tint=.4)
        ringed = np.abs(np.hypot(dx, dy) - 29) < .9; r.z[ringed] -= 1.6
        chip = (np.hypot(q - 34, p - 7) < 3.4) | (np.hypot(q - 22, p + 9) < 2.3); r.z[chip & r.on] -= 3; r.a[chip] *= .75
        iron(r, r.disc(c, c, 10.5), 93, 0x565b64, 4, 3); hub = np.maximum(np.abs(u), np.abs(v)) < 4.5; r.put(hub, 0x7d5530, 4, 2)
        frames.append((r.light([(-20, -26, 50, (1, .72, .45), 3.4, 66), (90, 0, 60, MOON, .9, 80)], (.24, .23, .31)), r.on))
    save("wheel", np.hstack([f[0] for f in frames]), np.hstack([f[1] for f in frames]).astype(float))


def mask_of(w, h, *shapes):
    im = Image.new("L", (w * 4, h * 4)); d = ImageDraw.Draw(im)
    for kind, fill, pts in shapes: getattr(d, kind)([(x * 4, y * 4) for x, y in pts], fill=fill)
    return np.asarray(im.resize((w, h), Image.BOX)) > 127


def pieces():
    """The nine workpieces, grey so that the game can heat them. 150 x 44 each, one under the other."""
    w, h = 150, 44; P, E = "polygon", "ellipse"; on, off = 255, 0
    shapes = [
        [(P, on, [(2, 20), (24, 20), (24, 24), (2, 24)]), (P, on, [(23, 15), (27, 15), (27, 29), (23, 29)]), (P, on, [(27, 18), (136, 18.5), (149, 22), (136, 25.5), (27, 26)])],
        [(P, on, [(4, 30), (22, 15), (50, 8), (75, 6), (100, 8), (128, 15), (146, 30), (124, 23), (98, 18), (86, 18), (86, 24), (64, 24), (64, 18), (52, 18), (26, 23)])],
        [(P, on, [(40, 14), (62, 14), (84, 11), (100, 4), (114, 1), (108, 22), (114, 43), (100, 40), (84, 32), (62, 29), (40, 29)]), (P, off, [(48, 18), (56, 18), (56, 25), (48, 25)])],
        [(P, on, [(50, 42), (50, 16), (56, 7), (67, 2), (83, 2), (94, 7), (100, 16), (100, 42), (86, 42), (86, 26), (78, 24), (78, 36), (72, 36), (72, 24), (64, 26), (64, 42)])],
        [(P, on, [(36, 3), (62, 1), (68, 8), (82, 8), (88, 1), (114, 3), (120, 18), (106, 21), (104, 43), (46, 43), (44, 21), (30, 18)])],
        [(P, on, [(48, 1), (102, 1), (106, 43), (83, 43), (76, 16), (74, 16), (67, 43), (44, 43)])],
        [(P, on, [(28, 3), (50, 3), (51, 24), (68, 32), (70, 42), (28, 42)]), (P, on, [(82, 3), (104, 3), (105, 24), (122, 32), (124, 42), (82, 42)])],
        [(P,on,[(24,20),(49,20),(49,24),(24,24)]),(P,on,[(47,15),(51,15),(51,29),(47,29)]),(P,on,[(51,17),(107,19),(123,22),(107,25),(51,27)])],
        [(P,on,[(8,20),(99,20),(99,25),(8,25)]),(P,on,[(90,7),(133,7),(133,37),(90,37)]),(P,on,[(84,5),(91,5),(91,39),(84,39)]),(P,on,[(132,5),(139,5),(139,39),(132,39)])],
    ]
    rows = []
    for i, sh in enumerate(shapes):
        r = Relief(w, h); m = mask_of(w, h, *sh); deep = min(9, int(inside(m).max()))
        r.put(m, 0xd8d8d8, 6, max(3, deep if i == 0 else 4), .6 * noise(w, h, 8, 5, 200 + i) + .4 * noise(w, h, 2, 2, 210 + i), .5, .8, tint=.12)
        if i == 0:   # fuller, wrapped grip
            f = r.box(28, 21, 96, 1); r.z[f] -= 1.6; r.z[r.box(2, 19, 21, 7) & (r.X % 4 == 0)] -= 2
        if i in (4, 5): r.z[r.box(74, 9 if i == 4 else 2, 2, 40) & m] -= 2.5
        if i == 4: r.z[(np.abs(r.Y - 26 - np.abs(r.X - 75) * .16) < 1) & m] -= 2
        if i == 5: r.z[r.box(44, 7, 62, 2) & m] -= 2.5
        if i == 6: r.z[(np.abs(r.Y - 26) < 1) & m] -= 2
        if i == 3: r.z[r.box(74, 2, 2, 22) & m] += 2
        c = r.light([(30, -40, 60, (1, 1, 1), 2.1, 120)], (.36, .36, .36), tones=11, dark=0)
        g = c.mean(2); g = np.clip(g / np.percentile(g[m], 96), 0, 1); rows.append((np.dstack([g] * 3), m))
    save("pieces", np.vstack([q[0] for q in rows]), np.vstack([q[1] for q in rows]).astype(float))


def billet():
    """One column of hot metal, grey, for each of the seven parts under the hammer: 38 x 80, cut from the top."""
    w, h = 38 * 7, 80; r = Relief(w, h)
    t = .5 * noise(w, h, 7, 6, 301) + .3 * noise(w, h, 3, 3, 302) + .2 * noise(w, h, 1.4, 1.4, 303)
    r.put(r.box(0, 0, w, h), 0xd8d8d8, 1, 1, t, 1.1, .3, tint=.2)
    for i in range(1, 7): r.z[:, i * 38 - 1:i * 38 + 1] -= 1.2
    c = r.light([(w / 2, -90, 70, (1, 1, 1), 2.4, 160)], (.42, .42, .42), tones=10, dark=0).mean(2)
    c = np.clip(c / np.percentile(c, 97), 0, 1); c *= np.linspace(1.0, .80, h)[:, None]
    # flakes of black scale
    sc = noise(w, h, 5, 4, 310) > .80; c[sc] *= .74
    save("billet", np.dstack([np.clip(.38 + .62 * c, 0, 1)] * 3))


def pot():
    """The crucible, with a clear mouth where the molten metal shows."""
    w, h = 184, 66; r = Relief(w, h)
    body = r.poly((10, 12), (173, 12), (160, 46), (146, 60), (128, 65), (55, 65), (37, 60), (23, 46))
    bulge = np.sqrt(np.clip(1 - ((r.X - 91.5) / 86.0) ** 2, 0, 1)) * 26
    r.put(body, 0x4d4a4c, 5, 4, .6 * noise(w, h, 7, 6, 401) + .4 * noise(w, h, 1.7, 1.7, 402), 1.2, .45); r.z += bulge * body
    lip = r.disc(91.5, 11, 88, 10.5) & ~r.disc(91.5, 10.5, 79, 6.8); iron(r, lip, 405, 0x747981, 5, 2, .9); r.z += bulge * lip
    for x in (30, 153):
        o = r.disc(x, 32, 7, 10) & ~r.disc(x, 32, 3.5, 6); iron(r, o, x, 0x7b8089, 6, 2)
    band = body & (np.abs(r.Y - 40 - 4 * np.sqrt(np.clip(1 - ((r.X - 91.5) / 84.0) ** 2, 0, 1))) < 2.6); iron(r, band, 409, 0x666b74, 3, 1)
    c = r.light([(91, 90, 40, FIRE, 5.4, 60), (91, -20, 34, (1, .7, .35), 2.0, 60), (-20, 10, 60, MOON, .8, 90)], (.20, .19, .27))
    save("pot", c, r.on.astype(float))
    m = Relief(160, 15); on = m.disc(79.5, 7, 79.4, 7.2)
    t = np.clip(.86 + .5 * (noise(160, 15, 14, 3, 420) - .5) + .3 * (noise(160, 15, 4, 1.5, 421) - .5), 0, 1); d = inside(on, 5)
    t = np.where(d < 2, t * .72, t); t = np.round(t * 8) / 8
    save("melt", np.dstack([t] * 3), on.astype(float))


def flames():
    """Eight frames that loop, 212 x 64 each, stacked."""
    w, h = 212, 64; n = 8; rows, al = [], []
    lap = h * 4
    def loop(sx, sy, seed):   # noise that meets itself after one lap
        q = rng(seed).random((lap // sy, w // sx + 2)); q = np.vstack([q, q, q])
        im = Image.fromarray((q * 255).astype("uint8")).resize((w, lap * 3), Image.BICUBIC); return np.asarray(im)[lap:] / 255.0
    field = loop(7, 16, 501) * .6 + loop(3, 8, 502) * .4
    X = np.arange(w); env = np.clip(1 - ((X - w / 2) / (w / 2.0)) ** 2, 0, 1) ** .5
    for f in range(n):
        off = f * lap // n; part = field[off:off + h]
        y = np.linspace(1, 0, h)[:, None]   # 1 at the top
        heat = part * 1.35 + .36 - y * (1.35 / np.maximum(.25, env))[None, :]
        lv = np.clip(np.floor(heat * 7), 0, 6).astype(int)
        ramp = np.array([[0, 0, 0], [.42, .08, .05], [.72, .17, .05], [.93, .36, .07], [1, .60, .14], [1, .82, .33], [1, .95, .70]]); a = np.array([0, .55, .75, .85, .92, .96, 1])
        rows.append(ramp[lv]); al.append(a[lv])
    save("flames", np.vstack(rows), np.vstack(al))


def small():
    # soft light, in rings
    s = 128; y, x = np.mgrid[0:s, 0:s]; d = np.clip(1 - np.hypot(x - 63.5, y - 63.5) / 64, 0, 1) ** 1.7
    save("glow", np.ones((s, s, 3)), np.round(d * 26) / 26 * .85)
    # steam: four puffs of 24
    fr = []
    for i in range(4):
        r = Relief(24, 24); g = rng(600 + i); m = np.zeros((24, 24), bool)
        for _ in range(6): m |= r.disc(12 + g.uniform(-4.5, 4.5), 12 + g.uniform(-4, 4), g.uniform(3.2, 6))
        r.put(m, 0xe6edf2, 6, 5); fr.append((r.light([(4, -10, 30, (1, .95, .88), 1.5, 60)], (.5, .53, .62), False, 7, 0), m))
    save("steam", np.hstack([f[0] for f in fr]), np.hstack([f[1] for f in fr]) * .8)
    # hammer, striking face down
    r = Relief(60, 40)
    r.put(r.poly((22, 14), (58, 2), (59, 7), (23, 20)), 0x80552f, 5, 3, noise(60, 40, 8, 2, 9), 2, tint=.5)
    iron(r, r.poly((6, 4), (24, 4), (26, 8), (26, 26), (24, 32), (6, 32), (4, 26), (4, 8)), 621, 0x7a808a, 7, 4, 1)
    iron(r, r.box(4, 27, 23, 5), 622, 0xa8aeb6, 2, 2, 1)
    save("hammer", r.light([(14, 60, 40, FIRE, 1.3, 50), (0, -20, 50, (.85, .9, 1), 1.2, 70)], (.26, .25, .32)), r.on.astype(float))
    # pointer of the gauges
    r = Relief(9, 18); m = r.poly((0, 0), (8, 0), (8, 5), (5, 9), (5, 17), (3, 17), (3, 9), (0, 5)); r.put(m, 0xf3e2b8, 3, 2, shine=1)
    save("pointer", r.light([(0, -12, 24, (1, .95, .85), 2.4, 60)], (.40, .36, .38), False, 9, .4), m.astype(float))


def furniture():
    # buttons: plain, hovered; 210 x 18 each. An iron plate on a wooden bar.
    fr = []
    for hot in (0, 1):
        r = Relief(210, 18); m = r.box(0, 0, 210, 18)
        for cx, cy in ((0, 0), (209, 0), (0, 17), (209, 17)): m[cy, cx] = False
        iron(r, m, 700, 0x7d6a4c if hot else 0x5c5b5e, 3, 2, .8)
        inner = r.box(3, 3, 204, 12); r.put(inner, 0x8a5226 if hot else 0x3a2b20, -2, 1, grain(210, 18, 703), 1.6, tint=.4)
        for x in (5, 204):
            for y in (9,): r.rivet(x, y, 2.2, 0xd9a85a if hot else 0x9a958c)
        if hot: r.glow(inner & (r.Y > 10), 0xff7a28, .10)
        fr.append((r.light([(105, -900, 700, (1, .84, .62), 1.7, 9000)], (.30, .28, .34)), m))
    save("button", np.vstack([f[0] for f in fr]), np.vstack([f[1] for f in fr]).astype(float))
    # sockets for ingots: plain, hovered; 90 x 26
    fr = []
    for hot in (0, 1):
        r = Relief(90, 26); m = r.box(0, 0, 90, 26); iron(r, m, 710, 0x8a744e if hot else 0x5f5e62, 3, 2, .8)
        r.put(r.box(3, 3, 22, 20), 0x1d1a1e, -4, 2, noise(90, 26, 3, 3, 4), 1); r.put(r.box(25, 3, 62, 20), 0x4a3525 if not hot else 0x6a4426, -2, 1, grain(90, 26, 712), 1.5, tint=.4)
        fr.append((r.light([(20, -40, 60, (1, .84, .62), 2.3, 150)], (.30, .28, .34)), m))
    save("socket", np.vstack([f[0] for f in fr]), np.vstack([f[1] for f in fr]).astype(float))
    # the channel a pointer runs in, 282 x 14
    r = Relief(282, 14); m = r.box(0, 0, 282, 14); iron(r, m, 720, 0x5a5e66, 3, 2, .9); r.put(r.box(9, 3, 264, 8), 0x17151a, -4, 1, noise(282, 14, 4, 2, 3), .8)
    for x in (4, 277): r.rivet(x, 7, 2.6, 0xc99a4c)
    save("channel", r.light([(80, -40, 60, (1, .84, .62), 2.3, 190)], (.28, .27, .33)))
    # a dark plate behind words, 210 x 14
    r = Relief(290, 34); m = r.box(0, 0, 290, 34); iron(r, m, 730, 0x4a4a50, 2.5, 2, .5); r.put(r.box(2, 2, 286, 30), 0x211d21, -1.5, 1, noise(290, 34, 5, 3, 8), .5, tint=.12)
    for x in (5, 284): r.rivet(x, 17, 2, 0xa9874d)
    save("plate", r.light([(145, -900, 700, (1, .84, .62), 2.6, 9000)], (.28, .27, .33)))
    # the frame: oak beams, iron corners, a title board
    w, h = W + 16, H + 16; r = Relief(w, h); hole = r.box(8, 31, W, H - 23)
    planks(r, 0, 0, w, 9, 800, 0x6a4529, 9, z=5, nails=False); planks(r, 0, h - 9, w, 9, 801, 0x6a4529, 9, z=5, nails=False)
    planks(r, 0, 0, 9, h, 802, 0x6a4529, 9, True, 5, False); planks(r, w - 9, 0, 9, h, 803, 0x6a4529, 9, True, 5, False)
    planks(r, 8, 8, W, 23, 804, 0x523622, 24, z=3, nails=False)
    iron(r, r.box(8, 28, W, 3), 806, 0xa27c42, 3, 1, 1)
    iron(r, r.box(7, 8, 2, h - 16), 807, 0x8a6a3a, 2, 1, 1); iron(r, r.box(w - 9, 8, 2, h - 16), 808, 0x8a6a3a, 2, 1, 1); iron(r, r.box(8, h - 9, W, 2), 809, 0x8a6a3a, 2, 1, 1)
    for fx in (0, 1):
        for fy in (0, 1):
            px = lambda q: w - 1 - q if fx else q
            py = lambda q: h - 1 - q if fy else q
            m = r.poly(*[(px(a), py(b)) for a, b in ((0, 0), (30, 0), (26, 9), (12, 9), (9, 12), (9, 26), (0, 30))]); iron(r, m, 820 + fx * 2 + fy, 0x585d66, 4, 2, .9)
            for a, b in ((5, 5), (20, 4), (4, 20)): r.rivet(px(a), py(b), 2.5, 0xb08a4a)
    for x in (w // 2 - 70, w // 2 + 70): iron(r, r.box(x - 5, 0, 10, 9), x, 0x585d66, 3); r.rivet(x, 4, 2.2, 0xb08a4a)
    c = r.light([(60, -50, 80, (1, .82, .58), 2.5, 260), (w, h, 60, FIRE, 1.0, 140)], (.26, .24, .31))
    save("frame", c, (~hole).astype(float))


if __name__ == "__main__":
    os.makedirs(OUT, exist_ok=True)
    for name, f in dict(bench=bench, hearth=hearth, smithy=smithy, bath=bath, stand=stand).items(): save(name, f())
    for f in (parchment, wheel, pieces, billet, pot, flames, small, furniture): f()
