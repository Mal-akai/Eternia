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

# Premultiply: additive (glow) blending ignores alpha, so dark = invisible.
for f in os.listdir(OUT):
    if f.endswith('.png'):
        im = Image.open(os.path.join(OUT, f)).convert('RGBA'); a = im.getchannel('A')
        Image.merge('RGBA', (a, a, a, a)).save(os.path.join(OUT, f))
