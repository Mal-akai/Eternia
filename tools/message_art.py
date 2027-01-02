#!/usr/bin/env python3
"""Draws the frames, crests and ornaments of Eternia's messages (eternia.text.Voice).

Every frame is 64x64: corners of 16, edges and a middle of 32 that repeat. Crests are 32x32. All drawn here, pixel by
pixel: a height map lit from the top left, then put on a hand-picked ramp of 5 to 7 tones. Nothing is scaled down.
Run: python3 tools/message_art.py            -> src/main/resources/assets/eternia/textures/gui/message/*.png
"""
import math, os, random
import numpy as np
from PIL import Image

OUT = os.path.join(os.path.dirname(__file__), '../src/main/resources/assets/eternia/textures/gui/message')
N = 64

def rgb(h): return ((h >> 16) & 255, (h >> 8) & 255, h & 255)
RAMP = {   # darkest first; shadows lean cool, lights lean warm
    'brass': [0x2a1710, 0x4e2f1a, 0x7c5228, 0xa97a38, 0xd3a654, 0xf0d08a, 0xfff2c8],
    'iron': [0x0e0d12, 0x1d1b22, 0x2e2c34, 0x45424a, 0x625e63, 0x88827f, 0xb6aca0],
    'steel': [0x0a1420, 0x152a3e, 0x24475e, 0x3c6f86, 0x66a3b4, 0xa3d8dc, 0xe6fffb],
    'walnut': [0x1a0d0a, 0x301a12, 0x4a2a1a, 0x693f25, 0x8b5a35, 0xaf7c4c, 0xd2a673],
    'leather': [0x180c0c, 0x2a1614, 0x3d221b, 0x533024, 0x6d4430, 0x8c6044],
    'paper': [0x6b4a2c, 0x9a7446, 0xc2a06a, 0xd9be88, 0xe6d1a0, 0xefdfb6, 0xf8edcd],
    'page': [0x5d4630, 0x8d7350, 0xb8a078, 0xd0bc95, 0xdfceab, 0xeadcbf, 0xf5ebd4],
    'velvet': [0x1c060e, 0x310a16, 0x480f1e, 0x601827, 0x7c2732, 0x9d3f43],
    'violet': [0x0d0818, 0x190f2b, 0x281843, 0x432a68, 0x6a4a98, 0x9f80c8, 0xdcc8f4],
    'navy': [0x050b17, 0x08121f, 0x0c1a2c, 0x11253a, 0x18344c, 0x24506a],
    'ember': [0x2a0808, 0x5a100c, 0x9a2312, 0xd8481c, 0xff8a36, 0xffcf74, 0xfff4c4],
    'wax': [0x2c0509, 0x520a10, 0x7e1219, 0xa92225, 0xcf4438, 0xee7f62],
    'teal': [0x071a1c, 0x0d2e30, 0x15494a, 0x207069, 0x3aa18f, 0x7ed8b8, 0xd4ffe6],
    'slate': [0x0d1016, 0x171c25, 0x232a36, 0x333d4c, 0x4c5a6c, 0x76889a, 0xb4c4d0],
    'feather': [0x0a0a12, 0x15151f, 0x23242f, 0x363a48, 0x555c6e, 0x848da0],
    'bone': [0x3a2c26, 0x6a5444, 0x9a8266, 0xc4ae8a, 0xe2d2b0, 0xf8eed6],
    'moss': [0x0e1a14, 0x1a3022, 0x2a4a30, 0x436b3e, 0x6a9450, 0xa2c474],
}

class Art:
    def __init__(s, w, h): s.w, s.h = w, h; s.a = np.zeros((h, w, 4), np.uint8)
    def put(s, x, y, c, a=255):
        if 0 <= x < s.w and 0 <= y < s.h: s.a[y, x] = (*rgb(c), a)
    def blank(s, x, y):
        if 0 <= x < s.w and 0 <= y < s.h: s.a[y, x] = 0
    def solid(s, x, y): return 0 <= x < s.w and 0 <= y < s.h and s.a[y, x, 3] > 0
    def outline(s, c):
        spots = [(x, y) for y in range(s.h) for x in range(s.w) if not s.solid(x, y) and any(s.solid(x + i, y + j) for i, j in ((1, 0), (-1, 0), (0, 1), (0, -1)))]
        for x, y in spots: s.put(x, y, c)
    def save(s, name): Image.fromarray(s.a).save(os.path.join(OUT, name + '.png'))
    def heights(s, fn, ramp, bias=.5, gain=.55):
        """fn(x, y) -> height or None. Light comes from the top left."""
        r = RAMP[ramp]
        for y in range(s.h):
            for x in range(s.w):
                h = fn(x + .5, y + .5)
                if h is None: continue
                l, u = fn(x - .5, y + .5), fn(x + .5, y - .5)
                rr, d = fn(x + 1.5, y + .5), fn(x + .5, y + 1.5)
                l, u, rr, d = (v if v is not None else 0 for v in (l, u, rr, d))
                lit = bias + gain * ((h - l) + (h - u) + (rr - h) + (d - h)) / 2
                s.put(x, y, r[max(0, min(len(r) - 1, int(lit * len(r))))])

def noise(seed, n=32, cells=4):
    """Repeats every n pixels."""
    rnd = random.Random(seed); g = [[rnd.random() for _ in range(cells)] for _ in range(cells)]
    def at(x, y):
        fx, fy = (x % n) / n * cells, (y % n) / n * cells
        x0, y0 = int(fx) % cells, int(fy) % cells; tx, ty = fx % 1, fy % 1
        tx, ty = tx * tx * (3 - 2 * tx), ty * ty * (3 - 2 * ty)
        a = g[y0][x0] * (1 - tx) + g[y0][(x0 + 1) % cells] * tx; b = g[(y0 + 1) % cells][x0] * (1 - tx) + g[(y0 + 1) % cells][(x0 + 1) % cells] * tx
        return a * (1 - ty) + b * ty
    return at
def tone(ramp, v): r = RAMP[ramp]; return r[max(0, min(len(r) - 1, int(v)))]

def edge(x, y): return min(x, y, N - 1 - x, N - 1 - y)
def lit(x, y):
    """+1 on the sides that face the light, -1 on the others."""
    d = {x: 1, y: 1, N - 1 - x: -1, N - 1 - y: -1}; return d[min(d)]
def side(x, y):
    """How far along its edge a pixel is."""
    return x if min(y, N - 1 - y) <= min(x, N - 1 - x) else y
def corner(x, y): return min(x, N - 1 - x), min(y, N - 1 - y)

def fill(art, ramp, seed, low, high, start, cells=8, grain=.35):
    a, b = noise(seed, 32, cells), noise(seed + 1, 32, 4); rnd = random.Random(seed + 2); speck = [[rnd.random() for _ in range(32)] for _ in range(32)]
    for y in range(N):
        for x in range(N):
            if edge(x, y) >= start: art.put(x, y, tone(ramp, low + (high - low + .999) * (.62 * a(x, y) + .38 * b(x, y)) + (speck[y % 32][x % 32] - .5) * grain))

def rail(art, ramp, tones, at):
    """A moulded rail round the frame: one tone per pixel for the lit sides, turned round for the others."""
    for y in range(N):
        for x in range(N):
            e = edge(x, y) - at
            if 0 <= e < len(tones): art.put(x, y, tone(ramp, tones[e] if lit(x, y) > 0 else tones[len(tones) - 1 - e]))

def mirror(art, pts):
    """The same pixels in all four corners; each is (x, y, ramp, tone), a little darker away from the light."""
    for x, y, ramp, t in pts:
        for fx in (0, 1):
            for fy in (0, 1):
                if t is None: art.blank(N - 1 - x if fx else x, N - 1 - y if fy else y)
                else: art.put(N - 1 - x if fx else x, N - 1 - y if fy else y, tone(ramp, max(0, t - (fx + fy) * .6)))

def gem(ramp, cx, cy, r):
    out = []
    for y in range(-r, r + 1):
        for x in range(-r, r + 1):
            d = abs(x) + abs(y)
            if d == r: out.append((cx + x, cy + y, ramp, 0))
            elif d < r: out.append((cx + x, cy + y, ramp, len(RAMP[ramp]) - 1 if x == y == -1 or (x, y) == (-1, 0) else 4 if x + y < 0 else 3 if x + y == 0 else 2))
    return out

def rows(text, ramp, ox, oy, keys='0123456'):
    return [(ox + x, oy + y, ramp, None if c == '-' else keys.index(c)) for y, line in enumerate(text.split('\n')) for x, c in enumerate(line) if c not in ' .']

# ---- frames ----
def system():
    a = Art(N, N); fill(a, 'navy', 3, 1, 3, 3, 8, .2)
    for y in range(3, N - 3):   # the glass: every other line a shade deeper, and a broad sheen
        for x in range(3, N - 3):
            if y % 4 == 0: a.put(x, y, tone('navy', 1))
            if (x + y) % 32 in (6, 7, 11): a.put(x, y, tone('navy', 4 if (x + y) % 32 != 11 else 3))
    rail(a, 'steel', [0, 3, 5, 2, 0], 1); rail(a, 'steel', [2], 8)
    for i in range(N):   # the thin inner line breaks off and has ticks
        for x, y in ((i, 8), (i, N - 9), (8, i), (N - 9, i)):
            if edge(x, y) == 8 and i % 16 in (7, 8): a.put(x, y, tone('steel', 5))
    mirror(a, rows('..0000000000\n.02355554320\n0235666543200\n0356200000\n03520\n03520\n03520\n0343\n0332\n0232\n0220\n.00', 'steel', 0, 0))
    mirror(a, gem('teal', 7, 7, 4))
    a.save('system')

def paper(name, ramp, seed, torn):
    a = Art(N, N); n, m = noise(seed, 32, 8), noise(seed + 5, 32, 16)
    fill(a, ramp, seed, 4, 5.4, 0, 8, .9)
    rnd = random.Random(seed)
    for _ in range(16):   # fibres
        x, y, k = rnd.randrange(32), rnd.randrange(32), rnd.randrange(2, 5)
        for i in range(k):
            for ox in (0, 32):
                for oy in (0, 32): a.put(x + i + ox, y + oy + (i > 2), tone(ramp, 3))
    for y in range(N):
        for x in range(N):
            e = edge(x, y); w = 1.2 + torn * (n(x * 2, y * 2) * .6 + m(x, y) * .7)
            if e < w - 1: a.blank(x, y)
            elif e < w: a.put(x, y, tone(ramp, 0))
            elif e < w + 1: a.put(x, y, tone(ramp, 6 if lit(x, y) > 0 else 1))
            elif e < w + 2.2: a.put(x, y, tone(ramp, 2 + (m(x, y) > .5)))
            elif e < w + 4.5 and m(x * 1.5, y * 1.5) > .5: a.put(x, y, tone(ramp, 3))
    return a

def guild():
    a = paper('guild', 'paper', 11, 2.6)
    for y in range(N):   # a ruled double line, in faded ink
        for x in range(N):
            if edge(x, y) == 7: a.put(x, y, 0xb08a58)
            if edge(x, y) == 9 and side(x, y) % 4 != 3: a.put(x, y, 0xc8a873)
    mirror(a, [(x, y, 'paper', 1) for x, y in ((7, 7), (8, 8), (9, 9), (10, 7), (11, 7), (12, 6), (13, 6), (7, 10), (7, 11), (6, 12), (6, 13), (11, 11), (12, 10), (10, 12), (12, 12), (11, 9), (9, 11))])
    a.save('guild')

def story():
    a = paper('story', 'page', 23, 1.0)
    rail(a, 'brass', [1, 4, 2], 5)
    for y in range(N):   # a vine of ink inside the gilt line
        for x in range(N):
            if edge(x, y) in (8, 9, 10) and min(corner(x, y)) < 11:
                t = side(x, y) % 16; d = edge(x, y)
                if d == (9 if t < 8 else 10) and t not in (7, 15): a.put(x, y, 0x86714f)
                if t in (3, 4) and d == 8 or t in (11, 12) and d == 9 or t == 4 and d == 10: a.put(x, y, 0x6a7a4c)
    mirror(a, rows('..0000..\n.0246420\n024653210\n046530\n0453\n0220\n.020\n..0', 'brass', 3, 3)); mirror(a, gem('wax', 7, 7, 3))
    a.save('story')

def folk():
    a = Art(N, N); fill(a, 'paper', 31, 3.6, 5.4, 9, 8, .9); g = noise(33, 32, 16)
    for y in range(N):   # carved walnut: the grain runs along each board
        for x in range(N):
            e = edge(x, y)
            if e < 9:
                along, across = side(x, y), e
                v = 2.4 + 1.5 * g(along, across * 5) + (.9 if e in (1, 2) else -.9 if e in (6, 7) else 0) * lit(x, y)
                a.put(x, y, tone('walnut', v))
                if e in (0, 8): a.put(x, y, tone('walnut', 0))
                if e == 4: a.put(x, y, tone('walnut', 1 if lit(x, y) > 0 else 2))
                if e == 5 and lit(x, y) > 0: a.put(x, y, tone('walnut', 5))
            elif e == 9: a.put(x, y, tone('paper', 1 if lit(x, y) > 0 else 2))
            elif e == 10 and lit(x, y) > 0: a.put(x, y, tone('paper', 2))
    mirror(a, rows('00000000000.\n0345555432 0\n035443322100\n045432100\n05430\n0543.0\n05320\n0432\n0321\n0210\n020\n00', 'brass', 0, 0)); mirror(a, [(3, 3, 'brass', 6), (4, 3, 'brass', 1), (3, 4, 'brass', 1), (4, 4, 'brass', 0), (8, 2, 'brass', 0), (2, 8, 'brass', 0)])
    a.save('folk')

def city():
    a = Art(N, N); fill(a, 'velvet', 41, 1, 2.4, 2, 8, .5)
    for y in range(N):   # a woven pattern of small lozenges
        for x in range(N):
            if edge(x, y) > 9:
                u, v = (x + y) % 16, (x - y) % 16
                if u == 0 or v == 0: a.put(x, y, tone('velvet', 3))
                if u == 0 and v == 0: a.put(x, y, tone('velvet', 5))
    rail(a, 'brass', [0, 3, 5, 4, 2, 0], 0)
    for y in range(N):   # gold thread: a chain between two lines
        for x in range(N):
            e, t = edge(x, y), side(x, y) % 8
            if e == 6 and t in (0, 1, 2) or e == 7 and t in (3, 7) or e == 8 and t in (4, 5, 6): a.put(x, y, tone('brass', 4 if e < 8 else 3))
            if e == 7 and t in (1, 5): a.put(x, y, tone('brass', 5))
    mirror(a, rows('..00000000000.\n.0246665543210\n024665432210000\n046543220000\n06530000\n0653010\n0542000\n043200\n04320\n03220\n0322\n0210\n0100\n.00', 'brass', 0, 0)); mirror(a, gem('wax', 7, 7, 4))
    a.save('city')

def soul():
    a = Art(N, N); n, m = noise(51, 32, 4), noise(52, 32, 8)
    for y in range(N):
        for x in range(N):
            e = edge(x, y); w = 2.5 + 3.5 * m(x, y)
            if e < w - 1.5: continue
            v = 1.05 + 1.1 * n(x, y) + .5 * (m(x * 2, y * 2) - .5)
            a.put(x, y, tone('violet', 0 if e < w else v))
    for y in range(N):   # mist that runs round it in three strands
        for x in range(N):
            e, t = edge(x, y), side(x, y) / 32 * math.tau
            for k, (off, amp, ph, c) in enumerate(((5.5, 1.6, 0, 5), (6.5, 1.9, 2.3, 4), (7, 1.2, 4.1, 3))):
                d = e - (off + amp * math.sin(t * (1 + k % 2) + ph))
                if abs(d) < .5: a.put(x, y, tone('violet', c if math.sin(t * 2 + k) > -.3 else c - 1))
    for x, y in ((20, 14), (44, 22), (25, 41), (39, 50), (16, 30), (50, 37)): a.put(x, y, tone('violet', 5)); a.put(x + 1, y, tone('violet', 3)); a.put(x, y + 1, tone('violet', 3))
    mirror(a, rows('..0000000\n.0124432 0\n0145542100\n01454321\n0254320\n0443210\n043210\n03210\n0 10\n.00', 'violet', 2, 2)); mirror(a, gem('violet', 7, 7, 4))
    a.save('soul')

def danger():
    a = Art(N, N); fill(a, 'iron', 61, .8, 1.9, 2, 8, .6)
    rail(a, 'iron', [0, 5, 4, 3, 2, 0], 0); n = noise(62, 32, 16)
    for y in range(N):
        for x in range(N):
            e, t = edge(x, y), side(x, y)
            if 1 < e < 5 and n(x, y) > .74: a.put(x, y, tone('iron', 1.5 + 2 * n(y, x)))   # pits
            c = 7.2 + 1.2 * math.sin(t / 32 * math.tau * 2) + .7 * math.sin(t / 32 * math.tau * 5)   # fire behind a crack
            if e > 5 and abs(e - c) < .6: a.put(x, y, tone('ember', 4 if t % 8 in (2, 3, 4) else 3))
            elif e > 5 and abs(e - c) < 1.6: a.put(x, y, tone('ember', 1))
            elif e > 5 and abs(e - c) < 2.6: a.put(x, y, tone('ember', 0))
    mirror(a, rows('0000000000000\n0566554432100\n0654433210\n05432210\n0543210\n0443100\n0332010\n043210\n03210\n0210\n0100\n000', 'iron', 0, 0))
    mirror(a, rows('.00.\n0650\n0420\n.00.', 'iron', 3, 3)); mirror(a, rows('.00.\n0430\n0320\n.00.', 'iron', 26, 2)); mirror(a, rows('.00.\n0430\n0320\n.00.', 'iron', 2, 26))
    a.save('danger')

def coin():
    a = Art(N, N); fill(a, 'leather', 71, 1, 2.9, 2, 16, 1.0)
    rail(a, 'leather', [0, 5, 4, 3, 2, 1], 0)
    for y in range(N):   # waxed thread
        for x in range(N):
            e, t = edge(x, y), side(x, y) % 8
            if e == 7: a.put(x, y, tone('leather', 0))
            if e == 8: a.put(x, y, tone('leather', 1 if t not in (1, 2, 3, 4, 5) else 0))
            if e == 7 and t in (1, 2, 3, 4, 5): a.put(x, y, [0, 0xa98a5c, 0xd9bd86, 0xe9d3a0, 0xd0b07a, 0x8d6f47][t])
    mirror(a, rows('00000000000000\n04666655443320\n0655444333210\n065432222100\n06430000\n0643010\n0542000\n05320\n04320\n04320\n0321\n0320\n020\n00', 'brass', 0, 0)); mirror(a, rows('.00.\n0650\n0530\n.00.', 'brass', 4, 4))
    a.save('coin')

def science():
    a = Art(N, N); fill(a, 'teal', 81, .2, 1.5, 3, 8, .3)
    for y in range(N):
        for x in range(N):
            if edge(x, y) > 9 and (x % 8 == 0 or y % 8 == 0): a.put(x, y, tone('teal', 1))   # graph paper behind glass
            if edge(x, y) > 9 and x % 8 == 0 and y % 8 == 0: a.put(x, y, tone('teal', 2))
    rail(a, 'iron', [0, 5, 4, 3, 3, 2, 1, 0], 0); brushed = noise(83, 32, 16)
    for y in range(N):
        for x in range(N):
            e = edge(x, y)
            if 2 <= e <= 5: a.put(x, y, tone('iron', 2.6 + 1.5 * brushed(side(x, y), e * 7)))
            if e == 8: a.put(x, y, tone('teal', 3 if side(x, y) % 8 else 5))
    mirror(a, rows('0000000000\n0455554320\n04554433210\n0554..3210\n05532210\n05433100\n04332010\n03321\n02210\n.0110', 'brass', 0, 0)); mirror(a, rows('.000.\n06420\n00000\n04210\n.000.', 'brass', 3, 3))
    a.save('science')

def staff():
    a = Art(N, N); fill(a, 'slate', 91, 1, 2.5, 2, 8, .5); rail(a, 'slate', [0, 5, 3, 1, 0], 0); rail(a, 'steel', [4, 3], 6)
    mirror(a, rows('0000000000\n0566654320\n065543210\n06543210\n0654210\n054320\n04320\n0320\n020\n00', 'slate', 0, 0)); mirror(a, gem('steel', 6, 6, 3))
    a.save('staff')

def small():
    a = Art(48, 16)   # a button in three states of 16: still, pointed at, pressed
    for k, (ramp, f) in enumerate((('brass', [1, 3]), ('brass', [3, 5]), ('brass', [0, 2]))):
        for y in range(16):
            for x in range(16):
                e = min(x, y, 15 - x, 15 - y); up = (x + y < 15) != (k == 2)
                if e == 0 and min(x, 15 - x) + min(y, 15 - y) == 0: continue
                a.put(k * 16 + x, y, tone(ramp, 0 if e == 0 else (f[1] + 2 if up else f[0]) if e == 1 else f[0] + (1 if y < 8 else .3)))
    a.save('button')
    a = Art(176, 15)   # the line under an omen: two long thorns that meet in an eye
    for i in range(88):
        t = i / 87; x = 87 - i
        for s, xx in ((1, x), (-1, 175 - x)):
            thick = 2.2 * (1 - t) ** .7
            for d in range(-2, 3):
                if abs(d) <= thick / 1.3: a.put(xx, 7 + d, tone('brass', (5 if d < 0 else 4 if d == 0 else 2) - (1.5 if t > .6 else 0)), 255 if t < .8 else int(255 * (1 - t) / .2))
            if 16 < i < 76:
                w = math.sin((i - 16) / 60 * math.pi * 3)
                a.put(xx, int(7 - 3.6 * w), tone('brass', 3), int(255 * (1 - t)))
                if i % 20 == 10: a.put(xx, int(7 - 3.6 * w) - 1, tone('brass', 5)); a.put(xx, int(7 - 3.6 * w) + 1, tone('brass', 3))
    for y in range(15):
        for x in range(74, 102):
            u, v = (x - 87.5) / 13, (y - 7) / 6.5; e = abs(u) ** 1.5 + abs(v) ** 1.5
            if e < 1: a.put(x, y, tone('brass', 0) if e > .8 else tone('brass', 5 if u + v < 0 else 3) if e > .5 else tone('navy', 1))
            if u * u * 4.5 + v * v < .5 and e < .6: a.put(x, y, tone('steel', 6 if (x, y) == (86, 5) else 4 if u + v < 0 else 3)) 
            if (x in (87, 88)) and 4 <= y <= 10: a.put(x, y, tone('navy', 0))
    a.save('omen')

def wing():
    """The ends of Systemus's banner, 20x32 each, left and right: a blade of steel, a gem, and brass behind them."""
    a = Art(20, 32)
    a.heights(poly([(19.5, 3), (15, 5), (9, 11), (12, 16), (9, 21), (15, 27), (19.5, 29)], 1.6), 'brass', .5, .4)
    a.heights(poly([(19.5, 8), (12, 11), (1, 16), (12, 21), (19.5, 24)], 2.4), 'steel', .5, .32)
    for x in range(4, 13): a.put(x, 16, tone('steel', 1))
    for x, y, ramp, t in gem('teal', 14, 16, 4): a.put(x, y, tone(ramp, t))
    a.outline(0x050b17); both = Art(40, 32); both.a[:, :20] = a.a; both.a[:, 20:] = a.a[:, ::-1]; both.save('wing')

# ---- crests, 32x32 ----
def ball(cx, cy, rx, ry, h=1.0):
    def f(x, y):
        d = ((x - cx) / rx) ** 2 + ((y - cy) / ry) ** 2
        return h * math.sqrt(1 - d) * min(rx, ry) if d < 1 else None
    return f
def ring(cx, cy, r, w):
    def f(x, y):
        d = abs(math.hypot(x - cx, y - cy) - r)
        return math.sqrt(1 - (d / w) ** 2) * w if d < w else None
    return f
def line(x0, y0, x1, y1, w0, w1):
    def f(x, y):
        dx, dy = x1 - x0, y1 - y0; t = max(0, min(1, ((x - x0) * dx + (y - y0) * dy) / (dx * dx + dy * dy))); w = w0 + (w1 - w0) * t
        d = math.hypot(x - x0 - dx * t, y - y0 - dy * t); return math.sqrt(1 - (d / w) ** 2) * w if d < w else None
    return f
def either(*fs):
    def f(x, y):
        v = [h for h in (g(x, y) for g in fs) if h is not None]; return max(v) if v else None
    return f
def poly(pts, bevel=2.0):
    def f(x, y):
        inside, near = False, 99
        for (x0, y0), (x1, y1) in zip(pts, pts[1:] + pts[:1]):
            if (y0 > y) != (y1 > y) and x < (x1 - x0) * (y - y0) / (y1 - y0) + x0: inside = not inside
            dx, dy = x1 - x0, y1 - y0; t = max(0, min(1, ((x - x0) * dx + (y - y0) * dy) / (dx * dx + dy * dy))); near = min(near, math.hypot(x - x0 - dx * t, y - y0 - dy * t))
        return min(near, bevel) if inside else None
    return f

def crests():
    c = Art(32, 32)   # Systemus: an eye inside two turning rings
    c.heights(ring(16, 16, 13.2, 1.8), 'steel'); 
    for k in range(12):
        t = k / 12 * math.tau; x, y = 16 + 13.2 * math.cos(t), 16 + 13.2 * math.sin(t); c.put(int(x), int(y), tone('steel', 6 if k % 3 == 0 else 1))
    c.heights(lambda x, y: ring(16, 16, 9.6, 1.1)(x, y) if math.atan2(y - 16, x - 16) % 2.09 > .5 else None, 'brass')
    lid = lambda x, y: (1 - abs((x - 16) / 8.4) ** 1.7 - abs((y - 16) / 5) ** 1.5) * 3 if abs((x - 16) / 8.4) ** 1.7 + abs((y - 16) / 5) ** 1.5 < 1 else None
    c.heights(lid, 'bone', .78, .2); c.heights(ball(16, 16, 3.6, 3.9), 'teal', .55, .35)
    for y in range(13, 19): c.put(15, y, 0x04080c); c.put(16, y, 0x04080c)
    c.put(14, 14, 0xffffff); c.outline(0x050b17); c.save('crest_system')

    c = Art(32, 32)   # the Guild: a raven's feather across red wax
    def wax(x, y):
        a = math.atan2(y - 17, x - 16); r = 12 + 1.1 * math.sin(a * 3 + 1) + .8 * math.sin(a * 5); d = math.hypot(x - 16, y - 17)
        return (2.4 if d > r - 4 and d < r - 1 else 1.4 if d <= r - 4 else 1) if d < r else None
    c.heights(wax, 'wax', .5, .22); c.heights(ring(16, 17, 7.4, .9), 'wax', .62, .3)
    vane = lambda x, y: (lambda t, d: 1.6 - abs(d) * .3 if 0 < t < 1 and abs(d) < 4.6 * math.sin(math.pi * min(1, t * .9 + .1)) ** .8 and not (int(t * 26 + abs(d) * .9) % 7 == 0 and abs(d) > 2) else None)(((x - 25) * -18 + (y - 3) * 23) / 853, ((x - 25) * 23 + (y - 3) * 18) / 29.2)
    c.heights(vane, 'feather', .45, .5); c.heights(line(24, 4.5, 6.5, 27, .5, 1.1), 'bone', .7, .3)
    c.outline(0x1e0508); c.save('crest_guild')

    c = Art(32, 32)   # a city: three towers in a gate
    def stone(x, y):
        for x0, x1, top in ((4, 10, 12), (22, 28, 12), (12, 20, 5), (8, 24, 17)):
            if x0 <= x < x1 and top <= y < 28: return 1.5 + .5 * (min(x - x0, x1 - x, 1.5)) - (.8 if (int(y) % 4 == 0 or (int(x) + (int(y) // 4 % 2) * 2) % 5 == 0) else 0)
        return None
    c.heights(stone, 'bone', .5, .28)
    for cx, top, w, h in ((7, 4, 4.6, 8.5), (25, 4, 4.6, 8.5), (16, -3, 5.6, 9)): c.heights(poly([(cx - w, top + h), (cx, max(.5, top)), (cx + w, top + h)], 3), 'velvet', .6, .4)
    for y in range(20, 28):
        for x in range(13, 19):
            if (x - 15.5) ** 2 + (min(y, 22.5) - 22.5) ** 2 < 8: c.put(x, y, 0x1a0d0a if (x + y) % 3 else 0x4a2a1a)
    for x, y in ((15, 9), (16, 9), (15, 10), (16, 10), (7, 15), (7, 16), (24, 15), (24, 16)): c.put(x, y, 0xffcf74 if y % 2 else 0xff8a36)
    c.outline(0x1c060e); c.save('crest_city')

    c = Art(32, 32)   # the soul: a flame that holds a smaller, paler one
    def flame(cx, base, w, h, lean):
        def f(x, y):
            t = (base - y) / h
            if not 0 < t < 1: return None
            mid = cx + lean * math.sin(t * 3.4); half = w * math.sin(math.pi * (1 - t) ** 1.0 * .5 + .0) * (1 - t) ** .25 * min(1, (t + .06) * 5) ** .5
            d = abs(x - mid); return math.sqrt(1 - (d / half) ** 2) * half if half > 0 and d < half else None
        return f
    c.heights(either(flame(16, 30, 9.5, 29, 2.4), flame(9, 27, 4.5, 17, -2), flame(24, 27, 4, 15, 1.6)), 'violet', .5, .3)
    c.heights(flame(16, 28, 5.6, 17, 1.3), 'violet', .78, .2); c.heights(flame(16, 27, 2.6, 9, .5), 'steel', .9, .15)
    c.outline(0x0d0818); c.save('crest_soul')

    c = Art(32, 32)   # danger: a horned skull
    c.heights(either(line(9, 12, 3, 8, 2.6, 2), line(3, 8, 3, 1.5, 2, .6), line(23, 12, 29, 8, 2.6, 2), line(29, 8, 29, 1.5, 2, .6)), 'iron', .55, .45)
    c.heights(either(ball(16, 13, 9.4, 9.6), poly([(10, 18), (22, 18), (21, 27), (18, 29), (14, 29), (11, 27)], 2.5)), 'bone', .55, .2)
    for ex, s in ((11.7, 1), (20.3, -1)):
        for y in range(10, 18):
            for x in range(7, 25):
                d = ((x + .5 - ex) / 3.3) ** 2 + ((y + .5 - 14 - (x + .5 - ex) * .25 * s) / 2.7) ** 2
                if d < 1: c.put(x, y, 0x140606)
                if d < .28: c.put(x, y, tone('ember', 5 if d < .08 else 3))
    for x, y in ((15, 18), (16, 18), (15, 19), (16, 19), (14, 20), (17, 20)): c.put(x, y, 0x2a1510)
    for x in (13, 15, 17, 19):
        for y in range(23, 28): c.put(x, y, 0x3a2c26)
    for x in range(12, 21): c.put(x, 23, 0x6a5444)
    for x, y in ((18, 4), (18, 5), (19, 6), (18, 7), (19, 8), (20, 8)): c.put(x, y, 0x6a5444)
    c.outline(0x0e0d12); c.save('crest_danger')

    c = Art(32, 32)   # coins: one standing before a stack
    for k in range(5): 
        y = 27 - k * 3.4; cx = 11 + (k % 2)
        c.heights(ball(cx, y, 9, 3.6), 'brass', .3, .2); c.heights(ball(cx, y - 1.6, 9, 3.4, .5), 'brass', .58, .35)
        for x in range(3, 21, 2): c.put(x, int(y + 1 + 1.5 * math.sqrt(max(0, 1 - ((x - cx) / 9) ** 2))), tone('brass', 1))
    c.heights(ball(22, 20, 8.6, 9.6, .25), 'brass', .6, .4); c.heights(ring(22, 20, 8, 1.3), 'brass', .55, .5); c.heights(poly([(22, 13), (26, 20), (22, 27), (18, 20)], 2), 'brass', .55, .5)
    c.outline(0x2a1710); c.save('crest_coin')

    c = Art(32, 32)   # a story: an open book with a ribbon
    c.heights(poly([(2, 8), (30, 8), (30, 27), (2, 27)], 2), 'velvet', .55, .3)
    for s in (-1, 1):
        for y in range(4, 27):
            for x in range(3, 29):
                u = (x + .5 - 16) * s
                if 0 < u < 12.5:
                    top = 6.5 - 2.2 * math.sin(min(1, u / 9) * math.pi * .8); 
                    if top < y < top + 19: c.put(x, y, tone('page', 5.6 - (3.4 - u) * .9 if u < 3.4 else 5.9 - (u > 11) * 2 - (y > top + 17.5) * 2))
                    if top + 3 < y < top + 16 and int(y - top) % 3 == 0 and 3 < u < (10.5 if int(y) % 2 else 8.5): c.put(x, y, 0x7c6444)
    for x, y, k in [(21, 9, 'wax'), (22, 9, 'wax'), (21, 10, 'wax')]: pass
    for y in range(5, 31): c.put(16 + (y > 27), y, tone('wax', 4 if y % 5 else 3)); c.put(17 + (y > 27), y, tone('wax', 2))
    c.outline(0x1c0c0a); c.save('crest_story')

    c = Art(32, 32)   # science: a brass wheel round a glowing tube
    gear = lambda x, y: (1.5 + min(1.5, r - math.hypot(x - 16, y - 16)) if (d := math.hypot(x - 16, y - 16)) < (r := 14.4 if math.cos(math.atan2(y - 16, x - 16) * 10) > .1 else 11.8) and d > 8 else None)
    c.heights(gear, 'brass', .5, .4); c.heights(ring(16, 16, 8.4, 1.4), 'iron', .5, .5); c.heights(ball(16, 16, 7.2, 7.2, .5), 'teal', .42, .4)
    for a0 in (0, 1.05, 2.1):
        for k in range(60):
            t = k / 60 * math.tau; u, v = 6.2 * math.cos(t), 2.2 * math.sin(t); c.put(int(16 + u * math.cos(a0) - v * math.sin(a0)), int(16 + u * math.sin(a0) + v * math.cos(a0)), tone('teal', 5 if k % 20 else 6))
    for x, y in ((15, 15), (16, 15), (15, 16), (16, 16)): c.put(x, y, 0xfff4c4)
    for x, y in ((16, 3), (28, 16), (16, 28), (3, 16)): c.put(x, y, tone('brass', 0))
    c.outline(0x120c0a); c.save('crest_science')

    c = Art(32, 32)   # staff: a shield with a key
    sh = [(4, 4), (16, 2), (28, 4), (27, 18), (22, 25), (16, 30), (10, 25), (5, 18)]
    c.heights(poly(sh, 2.6), 'steel', .5, .4); c.heights(poly([(7, 7), (16, 5.5), (25, 7), (24, 17), (20, 23), (16, 26.5), (12, 23), (8, 17)], 1), 'slate', .42, .3)
    c.heights(either(ring(16, 11, 3, 1.3), line(16, 14, 16, 23, 1.2, 1.2), line(16, 19, 19, 19, 1, 1), line(16, 22, 19, 22, 1, 1)), 'brass', .6, .45)
    c.outline(0x0a1420); c.save('crest_staff')

    c = Art(32, 32)   # somebody who is not there to be seen: a hood with two embers
    c.heights(lambda x, y: 4 * (1 - ((x - 16) / 13) ** 2) - .25 * abs(math.sin(x * .9 + y * .12)) * 2 if abs(x - 16) < (4 + (y - 2) * .8 if y < 13 else 12.6 + (y - 13) * .1) and 2 < y < 30 else None, 'feather', .48, .5)
    for y in range(8, 28):
        for x in range(6, 26):
            if ((x + .5 - 16) / 7) ** 2 + ((y + .5 - 17) / 9) ** 2 < 1: c.put(x, y, 0x0a0508 if ((x + .5 - 16) / 6) ** 2 + ((y + .5 - 18) / 8) ** 2 < 1 else 0x1d0c10)
    for x in (12, 19):
        for i, j, k in ((0, 0, 5), (1, 0, 6), (0, 1, 3), (1, 1, 4), (-1, 0, 2), (2, 0, 2), (0, -1, 1), (1, 2, 1)): c.put(x + i, 16 + j, tone('ember', k))
    c.outline(0x060408); c.save('crest_voice')

    c = Art(32, 32)   # the world: the sun behind two peaks
    for k in range(12):
        t = k / 12 * math.tau; c.heights(line(16 + 9.5 * math.cos(t), 12 + 9.5 * math.sin(t), 16 + 11.6 * math.cos(t), 12 + 11.6 * math.sin(t), 1.0, .5), 'brass', .7, .3)
    c.heights(ball(16, 12, 8, 8), 'brass', .62, .16)
    c.heights(poly([(10, 29), (21, 12), (31, 29)], 3.0), 'slate', .5, .3); c.heights(poly([(1, 29), (11, 15), (21, 29)], 3.0), 'slate', .62, .3)
    for top, x0, n in ((12, 21, 5), (15, 11, 4)):   # snow
        for y in range(n):
            for x in range(-y * 2 // 3 - 1, y * 2 // 3 + 2):
                if c.solid(x0 + x, top + y) and not (y == n - 1 and x % 2): c.put(x0 + x, top + y, tone('steel', 6 if x < 1 else 5))
    c.outline(0x0a0a12); c.save('crest_omen')

if __name__ == '__main__':
    os.makedirs(OUT, exist_ok=True)
    for f in (system, guild, story, folk, city, soul, danger, coin, science, staff, small, wing, crests): f()
