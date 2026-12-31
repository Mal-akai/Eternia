#!/usr/bin/env python3
"""Original Eternia spell-effect textures (white on transparent, tinted in game). Writes assets/eternia/textures/fx/."""
import math, os, random
from PIL import Image, ImageDraw, ImageFilter

OUT = os.path.join(os.path.dirname(__file__), '..', 'src', 'main', 'resources', 'assets', 'eternia', 'textures', 'fx')
os.makedirs(OUT, exist_ok=True)
S = 512
rnd = random.Random(7)

def save(img, name):
    img.save(os.path.join(OUT, name + '.png'))

def glowify(img, radius):
    """Soft bloom under crisp lines."""
    blur = img.filter(ImageFilter.GaussianBlur(radius))
    return Image.alpha_composite(blur, img)

def ring(d, c, r, w, a=255):
    d.ellipse([c - r, c - r, c + r, c + r], outline=(255, 255, 255, a), width=w)

def glyph(d, x, y, s, angle, seed):
    """An original rune: a few strokes on a small grid, rotated to face outward."""
    g = random.Random(seed)
    pts = [(g.randint(-2, 2), g.randint(-3, 3)) for _ in range(4)]
    ca, sa = math.cos(angle), math.sin(angle)
    def tr(p): return (x + (p[0] * ca - p[1] * sa) * s, y + (p[0] * sa + p[1] * ca) * s)
    for i in range(3):
        d.line([tr(pts[i]), tr(pts[i + 1])], fill=(255, 255, 255, 235), width=3)
    if g.random() < 0.5:
        q = tr(pts[0]); d.ellipse([q[0] - 4, q[1] - 4, q[0] + 4, q[1] + 4], outline=(255, 255, 255, 235), width=2)

def magic_circle():
    img = Image.new('RGBA', (S, S), (0, 0, 0, 0)); d = ImageDraw.Draw(img); c = S // 2
    ring(d, c, 250, 6); ring(d, c, 236, 2); ring(d, c, 196, 3); ring(d, c, 120, 4); ring(d, c, 108, 2)
    n = 28
    for i in range(n):  # rune band between 200 and 232
        a = 2 * math.pi * i / n
        glyph(d, c + math.cos(a) * 216, c + math.sin(a) * 216, 3.2, a + math.pi / 2, 100 + i)
    for k in (0, 1):  # two interlocking triangles (a six-point star)
        p = [(c + 196 * math.cos(math.pi / 2 + k * math.pi + j * 2 * math.pi / 3), c + 196 * math.sin(math.pi / 2 + k * math.pi + j * 2 * math.pi / 3)) for j in range(3)]
        d.polygon(p, outline=(255, 255, 255, 230), width=3)
    for i in range(12):  # spokes
        a = 2 * math.pi * i / 12
        d.line([(c + math.cos(a) * 120, c + math.sin(a) * 120), (c + math.cos(a) * 196, c + math.sin(a) * 196)], fill=(255, 255, 255, 120), width=1)
    for i in range(6):  # small orbit circles
        a = 2 * math.pi * i / 6 + math.pi / 6
        x, y = c + math.cos(a) * 158, c + math.sin(a) * 158
        d.ellipse([x - 16, y - 16, x + 16, y + 16], outline=(255, 255, 255, 230), width=3)
        d.ellipse([x - 5, y - 5, x + 5, y + 5], fill=(255, 255, 255, 230))
    save(glowify(img, 5), 'magic_circle')

def inner_circle():
    img = Image.new('RGBA', (S, S), (0, 0, 0, 0)); d = ImageDraw.Draw(img); c = S // 2
    ring(d, c, 250, 5); ring(d, c, 200, 2)
    for k in range(8):  # square lattice rotated
        a = k * math.pi / 8
        p = [(c + 200 * math.cos(a + j * math.pi / 2), c + 200 * math.sin(a + j * math.pi / 2)) for j in range(4)]
        d.polygon(p, outline=(255, 255, 255, 150), width=2)
    for i in range(16):
        a = 2 * math.pi * i / 16
        glyph(d, c + math.cos(a) * 226, c + math.sin(a) * 226, 2.6, a + math.pi / 2, 300 + i)
    ring(d, c, 60, 4); d.ellipse([c - 22, c - 22, c + 22, c + 22], fill=(255, 255, 255, 200))
    save(glowify(img, 4), 'magic_circle_inner')

def radial(name, fn, size=256):
    img = Image.new('RGBA', (size, size)); px = img.load(); c = (size - 1) / 2
    for y in range(size):
        for x in range(size):
            r = math.hypot(x - c, y - c) / c
            v = max(0.0, min(1.0, fn(r)))
            px[x, y] = (255, 255, 255, int(255 * v))
    save(img, name)

def beam():
    w, h = 64, 256
    img = Image.new('RGBA', (w, h)); px = img.load()
    streaks = [(rnd.random(), rnd.random() * 0.6 + 0.4) for _ in range(10)]
    for y in range(h):
        for x in range(w):
            u = x / (w - 1)
            v = 0.55 + 0.45 * math.sin(2 * math.pi * (y / h) * 2)
            for su, sa in streaks:
                dist = abs(u - su)
                v += sa * math.exp(-(dist * 40) ** 2) * (0.6 + 0.4 * math.sin(2 * math.pi * (y / h + su)))
            px[x, y] = (255, 255, 255, int(255 * min(1, v * 0.7)))
    save(img, 'beam')

def star():
    size = 256; img = Image.new('RGBA', (size, size)); px = img.load(); c = (size - 1) / 2
    for y in range(size):
        for x in range(size):
            dx, dy = (x - c) / c, (y - c) / c
            r = math.hypot(dx, dy) + 1e-6
            a = math.atan2(dy, dx)
            rays = abs(math.cos(2 * a)) ** 40 + 0.6 * abs(math.cos(2 * a + math.pi / 4)) ** 60
            v = math.exp(-r * 6) * 1.5 + rays * max(0, 1 - r) ** 2
            px[x, y] = (255, 255, 255, int(255 * min(1, v)))
    save(img, 'star')

def shell():
    """An energy shell: hex lattice with bright edges and soft fill (wraps horizontally)."""
    w, h = 512, 256
    img = Image.new('RGBA', (w, h), (255, 255, 255, 40)); d = ImageDraw.Draw(img)
    r = 16
    for row in range(-1, h // r + 2):
        for col in range(-1, w // int(r * 1.732) + 2):
            x = col * r * 1.732 + (row % 2) * r * 0.866; y = row * r * 1.5
            p = [(x + r * math.cos(math.pi / 6 + k * math.pi / 3), y + r * math.sin(math.pi / 6 + k * math.pi / 3)) for k in range(6)]
            d.polygon(p, outline=(255, 255, 255, 150), width=2)
    img = glowify(img, 3)
    save(img, 'shell')

magic_circle(); inner_circle(); beam(); star(); shell()
radial('glow', lambda r: max(0.0, 1 - r) ** 2.2)
radial('ring', lambda r: math.exp(-((r - 0.9) / 0.05) ** 2) + 0.35 * math.exp(-((r - 0.82) / 0.12) ** 2))
print('fx textures written to', os.path.normpath(OUT))

def streak():
    """A line of energy: a hot, solid core and a soft edge, even along its length. Segments and trails are drawn with it."""
    w, h = 64, 8
    img = Image.new('RGBA', (w, h)); px = img.load()
    for x in range(w):
        d = abs(2 * x / (w - 1) - 1)
        v = max(math.exp(-(d / .2) ** 4), .55 * math.exp(-(d / .42) ** 2)) * min(1, (1 - d) * 4)
        for y in range(h): px[x, y] = (255, 255, 255, int(255 * v))
    save(img, 'streak')

def tongue():
    """One anime flame: a hard-edged tongue with a hot heart, foot at the bottom."""
    w, h, n = 64, 128, 4
    img = Image.new('L', (w * n, h * n)); d = ImageDraw.Draw(img)
    for k, val in ((1, 120), (.74, 190), (.42, 255)):
        left, right = [], []
        for i in range(61):
            u = i / 60; wide = k * (.47 * math.sin(math.pi * min(1, u * .8 + .2)) ** .8 * (1 - u) ** .45) * w * n
            mid = (w / 2 + math.sin(u * 5.2) * 7 * u) * n; y = (h - 2 - u * (h - 6) * (.35 + .65 * k)) * n
            left.append((mid - wide, y)); right.append((mid + wide, y))
        d.polygon(left + right[::-1], fill=val)
    a = img.resize((w, h), Image.LANCZOS)
    Image.merge('RGBA', (Image.new('L', (w, h), 255),) * 3 + (a,)).save(os.path.join(OUT, 'tongue.png'))

streak(); tongue()

# The light is all in the alpha channel and the colour is plain white. (These pictures were once black at the edges, for a
# kind of blending the game no longer uses for them; that drew a dark, dirty rim round every effect.)
for n in ('magic_circle', 'magic_circle_inner', 'beam', 'star', 'glow', 'ring', 'sparkle', 'streak'):
    f = os.path.join(OUT, n + '.png')
    if os.path.exists(f):
        a = Image.open(f).convert('RGBA').getchannel('A'); w = Image.new('L', a.size, 255)
        Image.merge('RGBA', (w, w, w, a)).save(f)

# ---- Soul Sanctum sky and mirror floor (Noxys's reference: a black mirror reflecting a galaxy, with ripples) ----
import numpy as np

def fbm(h, w, octaves, seed, wrap_x=True):
    g = np.random.default_rng(seed); out = np.zeros((h, w)); amp = 1.0; tot = 0
    for o in range(octaves):
        gh, gw = 2 ** (o + 2), 2 ** (o + 3)
        grid = g.random((gh + 1, gw + 1))
        if wrap_x: grid[:, -1] = grid[:, 0]
        ys = np.linspace(0, gh, h, endpoint=False); xs = np.linspace(0, gw, w, endpoint=False)
        y0 = ys.astype(int); x0 = xs.astype(int); fy = (ys - y0)[:, None]; fx = (xs - x0)[None, :]
        fy = fy * fy * (3 - 2 * fy); fx = fx * fx * (3 - 2 * fx)
        a = grid[y0][:, x0]; b = grid[y0][:, x0 + 1]; c = grid[y0 + 1][:, x0]; d = grid[y0 + 1][:, x0 + 1]
        out += amp * ((a * (1 - fx) + b * fx) * (1 - fy) + (c * (1 - fx) + d * fx) * fy); tot += amp; amp *= 0.5
    return out / tot

def nebula():
    h, w = 512, 1024
    n = fbm(h, w, 6, 11); m = fbm(h, w, 5, 12)
    lat = np.linspace(-1, 1, h)[:, None]; lon = np.linspace(0, 2 * np.pi, w, endpoint=False)[None, :]
    band = np.exp(-((lat - 0.25 * np.sin(lon * 1.0 + 0.6)) / 0.22) ** 2)          # the galaxy band
    arc = np.exp(-((lat + 0.15 * np.sin(lon * 2 + 1.3) - 0.05) / 0.035) ** 2)       # a bright blue streak
    teal = band * np.clip(n * 1.6 - 0.45, 0, 1)
    blue = band * np.clip(m * 1.4 - 0.35, 0, 1) * 0.8 + arc * (0.5 + 0.5 * m)
    r = 0.05 * blue + 0.02; gch = 0.75 * teal + 0.25 * blue + 0.02; b = 0.55 * teal + 1.0 * blue + 0.05
    rng = np.random.default_rng(5); stars = (rng.random((h, w)) > 0.9965) * rng.random((h, w))
    img = np.stack([r + stars, gch + stars, b + stars], -1)
    img = (np.clip(img, 0, 1) * 255).astype(np.uint8)
    Image.fromarray(img, 'RGB').convert('RGBA').save(os.path.join(OUT, 'sanctum_sky.png'))

def mirror():
    s = 512; y, x = np.mgrid[0:s, 0:s] / (s - 1) * 2 - 1
    r = np.hypot(x, y); a = np.arctan2(y, x)
    swirl = 0.5 + 0.5 * np.sin(a * 3 + r * 14)                                         # a slow vortex
    rings = np.exp(-((np.mod(r * 9, 1) - 0.5) / 0.08) ** 2) * 0.35                    # still ripples
    n = fbm(s, s, 5, 21, wrap_x=False)
    teal = np.clip(n * 1.5 - 0.5, 0, 1) * (swirl ** 3)
    fade = np.clip(1 - r, 0, 1) ** 0.6
    rng = np.random.default_rng(9); stars = (rng.random((s, s)) > 0.997) * rng.random((s, s)) * 0.8
    R = (0.03 + 0.05 * rings + stars) * fade; G = (0.35 * teal + 0.25 * rings + stars) * fade; B = (0.3 * teal + 0.6 * rings + 0.12 * swirl ** 4 + stars) * fade
    img = (np.clip(np.stack([R, G, B], -1), 0, 1) * 255).astype(np.uint8)
    Image.fromarray(img, 'RGB').convert('RGBA').save(os.path.join(OUT, 'sanctum_mirror.png'))

nebula(); mirror()
print('sanctum sky and mirror written')

# ---- The White Room (The One's Soul Sanctum): a white version of the Sanctum look, drawn with normal transparency ----
def white_sky():
    h, w = 512, 1024; hh = h // 2
    n = fbm(hh, w, 6, 31); m = fbm(hh, w, 5, 32)
    lat = np.linspace(-1, 0, hh)[:, None]                       # upper half: -1 top .. 0 horizon
    lon = np.linspace(0, 2 * np.pi, w, endpoint=False)[None, :]
    band = np.exp(-((lat + 0.22 + 0.12 * np.sin(lon + 0.4)) / 0.16) ** 2)
    arc = np.exp(-((lat + 0.3 + 0.1 * np.sin(lon * 2 + 1.1)) / 0.018) ** 2)
    wisp = band * np.clip(n * 1.7 - 0.55, 0, 1)
    gold = band * np.clip(m * 1.6 - 0.6, 0, 1)
    A = np.clip(wisp * 0.85 + gold * 0.55 + arc * 0.6, 0, 0.85)
    R = 150 + 90 * gold - 20 * wisp; G = 170 + 50 * gold; B = 230 - 60 * gold
    rng = np.random.default_rng(33); st = (rng.random((hh, w)) > 0.9975)
    A = np.where(st, 0.5, A); R = np.where(st, 170, R); G = np.where(st, 185, G); B = np.where(st, 220, B)
    top = np.stack([R, G, B, A * 255], -1)
    # Lower half: the reflection, flipped, softer, wobbling like thin water.
    bot = top[::-1].copy()
    ys = np.arange(hh)[:, None]; xs = np.arange(w)[None, :]
    shift = (np.sin(ys * 0.25 + xs * 0.01) * (ys / hh) * 6).astype(int)
    bot = bot[ys, (xs + shift) % w]
    bot[..., 3] *= 0.55 * (1 - ys / hh * 0.6)
    img = np.concatenate([top, bot], 0)
    Image.fromarray(np.clip(img, 0, 255).astype(np.uint8), 'RGBA').save(os.path.join(OUT, 'white_sky.png'))

def white_mirror():
    s = 512; y, x = np.mgrid[0:s, 0:s] / (s - 1) * 2 - 1
    r = np.hypot(x, y)
    rings = np.exp(-((np.mod(r * 7, 1) - 0.5) / 0.05) ** 2) * 0.10 * np.clip(1 - r, 0, 1)
    sheen = 0.10 * np.clip(1 - r, 0, 1) ** 2
    A = np.clip(rings + sheen, 0, 1)
    img = np.stack([np.full_like(A, 175), np.full_like(A, 195), np.full_like(A, 225), A * 255], -1)
    Image.fromarray(img.astype(np.uint8), 'RGBA').save(os.path.join(OUT, 'white_mirror.png'))

def white_ring():
    s = 256; y, x = np.mgrid[0:s, 0:s] / (s - 1) * 2 - 1
    r = np.hypot(x, y)
    A = np.exp(-((r - 0.93) / 0.025) ** 2) * 0.9 + np.exp(-((r - 0.8) / 0.04) ** 2) * 0.35 + np.exp(-((r - 0.66) / 0.05) ** 2) * 0.12
    img = np.stack([np.full_like(A, 120), np.full_like(A, 150), np.full_like(A, 200), np.clip(A, 0, 1) * 255], -1)
    Image.fromarray(img.astype(np.uint8), 'RGBA').save(os.path.join(OUT, 'white_ring.png'))

white_sky(); white_mirror(); white_ring()
print('white room textures written')

# ---- White Room v2 (Noxys: the Thor: Love and Thunder lake scene): an overcast sky of soft clouds over a mirror lake,
# and The One as a vast figure whose body is a galaxy. Original designs.
def blur_h(a, k):
    """Horizontal box blur (wraps), for the reflection's streaks."""
    out = np.zeros_like(a)
    for d in range(-k, k + 1): out += np.roll(a, d, axis=1)
    return out / (2 * k + 1)

def white_sky_v2():
    h, w = 1024, 2048; hh = h // 2
    lat = np.linspace(0, 1, hh)[:, None]                         # 0 zenith .. 1 horizon
    base = np.stack([0.72 + 0.22 * lat, 0.76 + 0.19 * lat, 0.81 + 0.15 * lat], -1) * np.ones((1, w, 1))
    c1 = fbm(hh, w, 7, 41); c2 = fbm(hh, w, 6, 42)
    band = np.clip(1 - np.abs(lat - 0.55) / 0.45, 0, 1)        # clouds thickest in the middle of the sky
    cloud = np.clip((c1 - 0.45) * 2.6, 0, 1) * band
    shade = np.clip((c2 - 0.5) * 2.0, 0, 1) * cloud
    col = base * (1 - cloud[..., None]) + np.array([0.97, 0.975, 0.98]) * cloud[..., None]
    col -= 0.16 * shade[..., None] * np.array([1.0, 0.98, 0.92])
    haze = np.clip((lat - 0.82) / 0.18, 0, 1) ** 1.5             # bright mist at the horizon
    col = col * (1 - haze[..., None]) + np.array([0.95, 0.96, 0.97]) * haze[..., None]
    top = np.clip(col, 0, 1)
    # The lake: the sky mirrored, a touch darker and cooler, smeared sideways like still water.
    bot = top[::-1].copy()
    for ch in range(3): bot[..., ch] = blur_h(bot[..., ch], 3)
    depth = np.linspace(0, 1, hh)[:, None, None]                 # 0 horizon .. 1 straight down
    bot = bot * (0.97 - 0.22 * depth) + np.array([-0.02, 0.0, 0.03]) * depth
    lines = 0.006 * np.sin(np.arange(hh)[:, None, None] * (0.9 + 2.5 * depth))
    bot = np.clip(bot + lines, 0, 1)
    img = (np.concatenate([top, bot], 0) * 255).astype(np.uint8)
    Image.fromarray(img, 'RGB').convert('RGBA').save(os.path.join(OUT, 'white_sky.png'))

def the_one():
    W, H = 512, 1024
    mask = Image.new('L', (W, H), 0); d = ImageDraw.Draw(mask)
    cx = W // 2
    d.ellipse([cx - 230, 40, cx + 230, 500], outline=255, width=14)                    # a halo ring behind the head
    d.ellipse([cx - 62, 120, cx + 62, 270], fill=255)                                   # hooded head
    d.polygon([(cx - 70, 200), (cx + 70, 200), (cx + 40, 300), (cx - 40, 300)], fill=255)  # hood falling to the neck
    d.polygon([(cx - 60, 280), (cx + 60, 280), (cx + 190, 360), (cx + 215, 520), (cx + 200, 1024),
               (cx - 200, 1024), (cx - 215, 520), (cx - 190, 360)], fill=255)          # shoulders and a long robe
    d.polygon([(cx - 205, 400), (cx - 250, 640), (cx - 240, 800), (cx - 180, 780), (cx - 170, 560)], fill=255)  # left sleeve
    d.polygon([(cx + 205, 400), (cx + 250, 640), (cx + 240, 800), (cx + 180, 780), (cx + 170, 560)], fill=255)  # right sleeve
    m = np.asarray(mask.filter(ImageFilter.GaussianBlur(3)), dtype=float) / 255
    n1 = fbm(H, 2 * H, 7, 51)[:, :W]; n2 = fbm(H, 2 * H, 7, 52)[:, :W]; n3 = fbm(H, 2 * H, 6, 53)[:, :W]
    neb_purple = np.clip((n1 - 0.5) * 2.0, 0, 1) ** 1.5; neb_orange = np.clip((n2 - 0.58) * 2.6, 0, 1) ** 1.5; neb_blue = np.clip((n3 - 0.52) * 2.2, 0, 1) ** 1.5
    R = 0.02 + 0.45 * neb_purple + 0.85 * neb_orange + 0.1 * neb_blue
    G = 0.03 + 0.12 * neb_purple + 0.45 * neb_orange + 0.35 * neb_blue
    B = 0.06 + 0.65 * neb_purple + 0.15 * neb_orange + 0.75 * neb_blue
    rng = np.random.default_rng(54)
    stars = (rng.random((H, W)) > 0.985) * (0.4 + 0.6 * rng.random((H, W)) ** 3)
    core = np.exp(-(((np.arange(W)[None, :] - cx) / 70.0) ** 2 + ((np.arange(H)[:, None] - 430) / 110.0) ** 2))  # a bright heart
    R += stars + 0.7 * core; G += stars + 0.55 * core; B += stars + 0.8 * core
    eye = np.exp(-(((np.arange(W)[None, :] - cx) / 6.0) ** 2 + ((np.arange(H)[:, None] - 190) / 6.0) ** 2))      # one star for an eye
    R += 2 * eye; G += 2 * eye; B += 2 * eye
    rgb = np.clip(np.stack([R, G, B], -1), 0, 1)
    img = np.concatenate([rgb, m[..., None]], -1)
    Image.fromarray((img * 255).astype(np.uint8), 'RGBA').save(os.path.join(OUT, 'the_one.png'))

white_sky_v2()
print('white room v2 written')

# ---- The One's body: a window into deep space (equirectangular, sampled by view direction) ----
def galaxy():
    h, w = 1024, 2048
    n1 = fbm(h, w, 8, 61); n2 = fbm(h, w, 7, 62); n3 = fbm(h, w, 7, 63)
    purple = np.clip((n1 - 0.42) * 2.6, 0, 1) ** 1.2
    magenta = np.clip((n2 - 0.5) * 2.8, 0, 1) ** 1.3
    teal = np.clip((n3 - 0.5) * 2.6, 0, 1) ** 1.3
    R = 0.05 + 0.55 * purple + 0.95 * magenta + 0.08 * teal
    G = 0.03 + 0.16 * purple + 0.2 * magenta + 0.6 * teal
    B = 0.12 + 0.95 * purple + 0.55 * magenta + 0.7 * teal
    rng = np.random.default_rng(64)
    dust = (rng.random((h, w)) > 0.95) * rng.random((h, w)) * 0.5             # faint star dust
    stars = (rng.random((h, w)) > 0.996) * (0.7 + 0.3 * rng.random((h, w)))   # bright stars
    img = np.stack([R, G, B], -1) + (dust + stars)[..., None]
    big = Image.fromarray((np.clip(img, 0, 1) * 255).astype(np.uint8), 'RGB')
    d = ImageDraw.Draw(big)                                                      # a few large cross-shaped stars
    for _ in range(60):
        x, y, r = rng.integers(0, w), rng.integers(40, h - 40), int(rng.integers(2, 6))
        d.line([(x - r * 3, y), (x + r * 3, y)], fill=(255, 245, 255), width=1)
        d.line([(x, y - r * 3), (x, y + r * 3)], fill=(255, 245, 255), width=1)
        d.ellipse([x - r // 2, y - r // 2, x + r // 2, y + r // 2], fill=(255, 255, 255))
    big.convert('RGBA').save(os.path.join(OUT, 'galaxy.png'))

galaxy()
print('galaxy written')

# ---- Impact frame speed lines: white streaks bursting from a clear centre (drawn over a black frame) ----
def speed_lines():
    s = 512; img = Image.new('RGBA', (s, s), (0, 0, 0, 0)); d = ImageDraw.Draw(img); c = s / 2
    g = random.Random(77)
    for i in range(150):
        a = g.random() * 2 * math.pi; r0 = c * (0.28 + 0.25 * g.random()); r1 = c * 1.45
        wdt = g.choice([1, 1, 2, 2, 3, 5])
        d.line([(c + math.cos(a) * r0, c + math.sin(a) * r0), (c + math.cos(a) * r1, c + math.sin(a) * r1)], fill=(255, 255, 255, 230), width=wdt)
    img.save(os.path.join(OUT, 'speed_lines.png'))

speed_lines()
print('speed lines written')

# ---- Quantum Rain sparkle: a long, thin four-point anime star with a soft core (reference: GOD's charge-up clip) ----
def sparkle():
    s = 256; y, x = np.mgrid[0:s, 0:s] / (s - 1) * 2 - 1
    ax, ay = np.abs(x), np.abs(y)
    ray_h = np.exp(-(ay / (0.018 + 0.06 * (1 - ax).clip(0, 1) ** 3)) ** 2) * (1 - ax).clip(0, 1) ** 1.2
    ray_v = np.exp(-(ax / (0.018 + 0.06 * (1 - ay).clip(0, 1) ** 3)) ** 2) * (1 - ay).clip(0, 1) ** 1.2
    r = np.hypot(x, y)
    core = np.exp(-(r / 0.12) ** 2) + 0.35 * np.exp(-(r / 0.35) ** 2)
    v = np.clip(ray_h + ray_v + core, 0, 1)
    img = (np.stack([v, v, v, v], -1) * 255).astype(np.uint8)
    Image.fromarray(img, 'RGBA').save(os.path.join(OUT, 'sparkle.png'))

sparkle()
print('sparkle written')
