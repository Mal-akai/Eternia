"""Armour from the bosses of dungeons, cities and the sky. Called by bosses_high.py; shapes and paint: boss_armour.py."""
import math
from sculpt import ramp, arc
from boss_kit import Icon
from boss_armour import frame, coat, trousers, shoes
from armour_land import around, ruff, studs, rags
from armour_sea import cuff, sock, belt, frill, pad, hood, toes
S, C = math.sin, math.cos
def M(line, kind='plate'): return (kind, ramp(line))
def tone(mats, k): return mats[k][1]

# ---------------------------------------------------------------- Knightmare: a horse's head for a helmet, one side white and one side black
CHESS = {'white': M('6e6250 968a72 beb294 ddd3b8 f1ead6 fbf8ec ffffff'), 'black': M('08070c 121019 1f1b2a 302a3e 463e56 665d78 958ca6'), 'felt': M('0e2a1c 164430 226046 34805e 52a27c 84c6a2', 'fur'), 'gold': M('6b3c0c 9c6114 cf9224 f0bf48 fce48c fff8cf'), 'eye': M('5a1404 a8340c f0782c ffbe60 fff0c0', 'eye')}
def knight():
    a = frame(CHESS); side = ((1, 'white', 'black'), (-1, 'black', 'white'))
    def half(bone, o, s, rot=(0, 0, 0), piv=None, **k):
        for m, mat, _ in side: a.box(bone, [0 if m > 0 else -s[0] / 2, o[0], o[1]], [s[0] / 2, s[1], s[2]], mat, rot, piv or (0, o[0] + s[1] / 2, o[1] + s[2] / 2), **k)
    half('head', (30, -5.4), (11, 3.4, 10.8)); half('head', (26.4, -1), (11.2, 4, 6.5), t=-.3); half('head', (32.6, -6.4), (8, 3.6, 10), t=.3); half('head', (31.4, -10.4), (6.4, 3.4, 5), (16, 0, 0), t=.5); half('head', (30.4, -12.4), (5.4, 3, 3), (16, 0, 0), t=.2)
    for m, mat, o in side:
        a.horn('head', [(m * 2.6, 35.6, -1), (m * 3.2, 39, -1.6), (m * 2.8, 41, -2.4)], 2.6, .9, mat, t=.5); a.box('head', [m * 3.8 - .5, 33.4, -6.2], [1, 1.7, 2], 'eye', slit=0); a.box('head', [m * 5.6 - .5, 28.6, -5.6], [1, 1.2, 9], 'gold')
    for k in range(5): half('head', (34.6 - k * 2.1, 1.2 + k * 1.1 - k * k * .06), (2.4, 3.6, 3), (-20 - 12 * k, 0, 0), t=1)
    a.box('head', [-3.4, 33.8, -10.2], [6.8, 1, 1.4], 'gold', [16, 0, 0]); a.box('head', [-5.7, 29.4, -5.8], [11.4, 1.2, 1], 'gold')
    for i in range(4):
        for j in range(4): a.box('body', [-4 + 2 * i, 14.6 + 2 * j, -3.9], [2, 2, 1.1], 'black' if (i + j) % 2 else 'white', t=.3)
    a.box('body', [-4.6, 22.4, -4.1], [9.2, 1.2, 1.4], 'gold'); a.box('body', [-4.6, 13.6, -4], [9.2, 1.1, 1.3], 'gold'); half('body', (13.4, 2.4), (8.6, 9.4, 1.3)); a.lock('body', (0, 23.4, 4.1), 8.6, 14, 'felt', [9, 0, 0])
    for m, mat, o in side:
        n = 'arm_l' if m > 0 else 'arm_r'
        for y, r, h, t in ((22.4, 4, 1.8, 0), (24.2, 3.3, 1.6, .3), (25.8, 2.6, 1.4, .6)): a.box(n, [m * 6.4 - r, y, -r], [2 * r, h, 2 * r], o, t=t); a.box(n, [m * 6.4 - r * .7, y + .05, -r * 1.2], [1.4 * r, h, 2.4 * r], o, t=t)
        a.box(n, [m * 6.4 - 4.2, 21.8, -4.2], [8.4, .8, 8.4], 'gold'); a.box(n, [m * 6 - 3.2, 13.2, -3.2], [6.4, 2.6, 6.4], mat, t=.2); a.box(n, [m * 6 - 3.3, 15.6, -3.3], [6.6, .8, 6.6], 'gold')
        q = 'leg_l' if m > 0 else 'leg_r'; a.box(q, [m * 2 - 1.9, 4.6, -3.2], [3.8, 3.2, 1.2], o, t=.3); f = 'boot_l' if m > 0 else 'boot_r'
        for y, r, h, t in ((0, 3.6, 1.6, 0), (1.6, 3.1, 1.2, .5), (5, 3, 1.4, .4)): a.box(f, [m * 2 - r, y, -r - .5 * (y < 3)], [2 * r, h, 2 * r], mat, t=t)
        a.box(f, [m * 2 - 3.2, 2.8, -3.3], [6.4, .7, 6.4], 'gold'); a.box(f, [m * 2 - 3.3, -.05, -3.9], [6.6, .5, 7], 'felt')
    a.box('waist', [-5, 11.4, -3], [10, 1.8, 6], 'gold', t=-.2)
    for k in range(4): a.box('waist', [-4.4 + 2.2 * k, 7.6, -3.3], [2.2, 4, .9], 'black' if k % 2 else 'white', [-6, 0, 0], t=.3); a.box('waist', [-4.4 + 2.2 * k, 7.6, 2.4], [2.2, 4, .9], 'white' if k % 2 else 'black', [6, 0, 0], t=.3)
    return a
def helm():
    a = Icon(); w, b = tone(CHESS, 'white'), tone(CHESS, 'black')
    a.poly([(6, 28), (5, 15), (9, 8), (16, 5), (23, 8), (27, 15), (26, 28), (20, 29), (19.6, 21), (12.4, 21), (12, 29)], w, bulge=4); a.poly([(6, 28), (5, 15), (9, 8), (16, 5), (16, 21), (12.4, 21), (12, 29)], b, bulge=4, t=.3)
    a.poly([(9, 9), (8, 1), (13, 6)], b, bulge=2, t=.4); a.poly([(23, 9), (24, 1), (19, 6)], w, bulge=2, t=.2); a.poly([(11.4, 11), (16, 9), (16, 20), (13, 19)], b, bulge=2, t=1); a.poly([(20.6, 11), (16, 9), (16, 20), (19, 19)], w, bulge=2, t=.4)
    a.limb([(6, 17.6), (12.6, 18.4)], 1.8, tone(CHESS, 'gold')); a.limb([(19.4, 18.4), (26, 17.6)], 1.8, tone(CHESS, 'gold')); [a.ball(x, 13.4, 1.5, 1.3, tone(CHESS, 'eye'), t=.4, edge=0) for x in (9, 23)]; return a
def squares(x0, y0, n, m, s=2.6):
    def deco(a):
        for i in range(n):
            for j in range(m): x, y = x0 + i * s, y0 + j * s; a.poly([(x, y), (x + s, y), (x + s, y + s), (x, y + s)], tone(CHESS, 'black' if (i + j) % 2 else 'white'), bulge=1, t=.5, edge=0)
        return a
    return deco

# ---------------------------------------------------------------- Ding Bat: a bell for a cuirass, his glasses, and ears to listen with
BELFRY = {'bronze': M('2c1408 522a10 84481a b87030 dc9c4c f4cc84 fff0c4'), 'verdi': M('0c2a28 18443e 2a6a5c 48967e 78c0a2 b0e2c6'), 'plum': M('1c0a14 341424 54243a 7a3a54 a25a72 cc8898', 'fur'), 'mane': M('5a5258 847a80 aea4a6 d2cac8 eee8e4 ffffff', 'fur'), 'skin': M('48181e 742c34 a44c50 cc7674 eaa49c fccec4', 'fur'), 'glass': M('04060a 0a1018 141e2c 24344a 4a6488 a0c0e0'), 'gold': CHESS['gold'], 'web': M('14060e 260e1a 40182a 602840 824058 a86478', 'fur')}
def belfry():
    a = frame(BELFRY); TAU = 2 * math.pi
    a.box('head', [-4.8, 27.6, -4.8], [9.6, 5.2, 9.6], 'plum'); a.box('head', [-4.9, 23.8, -.6], [9.8, 4.2, 5.5], 'plum', t=-.3); a.box('head', [-3.8, 32.4, -3.8], [7.6, 1.2, 7.6], 'plum', t=.3); [a.lock('head', (x, 33.4, -4.4), 3, 3, 'mane', [-20, x * 8, 0]) for x in (-2.4, 0, 2.4)]
    for q in (0, 45): a.box('head', [.5, 26.4, -5.4], [3.9, 3.9, .9], 'gold', [0, 0, q], (2.45, 28.35, -5), both=True); a.box('head', [.9, 26.8, -5.8], [3.1, 3.1, .8], 'glass', [0, 0, q], (2.45, 28.35, -5.4), both=True, t=.3)
    a.box('head', [3, 29, -6], [.9, .9, .5], 'mane', both=True, t=1)
    N = 6
    for k in range(N):
        u, v = k / N, (k + 1) / N; at = lambda q: (3.4 + 5 * q ** 1.2, 32 + 12 * q); (x0, y0), (x1, y1) = at(u), at(v); g = math.degrees(math.atan2(x1 - x0, y1 - y0)); l = math.hypot(x1 - x0, y1 - y0) + .6; w = 2.2 + 3.4 * S(math.pi * min(1, .15 + u * .95)) ** .8
        a.box('head', [x0 - w / 2, y0, -1], [w, l, 1.4], 'plum', [0, 0, -g], (x0, y0, -1), both=True, t=.1); a.box('head', [x0 - w * .34 - .1, y0, -1.5], [w * .68, l, .8], 'skin', [0, 0, -g], (x0, y0, -1), both=True, t=.3 - .2 * (k % 2))
    # The bell, worn: shoulder, waist and a wide lip over the hips.
    def course(b, y, h, r, mat, t=0): a.box(b, [-r, y, -r * .74], [2 * r, h, 1.48 * r], mat, t=t); a.box(b, [-r * .8, y + .02, -r * .9], [1.6 * r, h - .04, 1.8 * r], mat, t=t + .2)
    for y, h, r, m, t in ((21.4, 2.2, 4.5, 'verdi', .2), (18.4, 3, 4.8, 'bronze', .2), (17.4, 1, 5.1, 'gold', .2), (14.2, 3.2, 5, 'bronze', 0), (13.2, 1, 5.3, 'gold', .1)): course('body', y, h, r, m, t)
    for y, h, r, m, t in ((10.8, 2.4, 5.4, 'bronze', -.1), (8.8, 2, 5.9, 'bronze', .1), (7.6, 1.2, 6.4, 'bronze', .5)): course('waist', y, h, r, m, t)
    for k in range(12): g = k * TAU / 12; x, z = 4.6 * S(g), -3.6 * C(g); a.horn('body', [(x * .7, 24.6, z * .7), (x, 24, z), (x * 1.3, 21, z * 1.35)], 2.6, 1.2, 'mane', .7, t=.3 * (k % 2))
    for m, n in ((1, 'l'), (-1, 'r')):
        b = f'arm_{n}'; a.box(b, [m * 6 - 2.8, 21.6, -2.8], [5.6, 3, 5.6], 'plum'); a.box(b, [m * 6 - 3, 20.8, -3], [6, 1, 6], 'gold'); a.box(b, [m * 6 - 2.7, 12.6, -2.7], [5.4, 2.6, 5.4], 'bronze', t=.2); a.box(b, [m * 6 - 2.9, 15, -2.9], [5.8, .8, 5.8], 'gold')
        # A folded wing behind each shoulder.
        for i, (gg, l) in enumerate(((8, 15), (24, 14), (42, 11))): a.box('body', [m * 3 - 1.7, 23 - l, 3.4 + .3 * i], [3.4, l, .7], 'web', [6, 0, -m * gg], (m * 3, 23, 3.6), t=.2 * i - .1); a.box('body', [m * 3 - .4, 23 - l, 3.9 + .3 * i], [.8, l, .7], 'skin', [6, 0, -m * gg], (m * 3, 23, 3.6), t=-.4)
        q = f'leg_{n}'; a.box(q, [m * 2 - 2.3, 4.6, -2.9], [4.6, 2.8, 1], 'bronze', t=.2); f = f'boot_{n}'; a.box(f, [m * 2 - 2.6, 0, -3], [5.2, 2.6, 5.8], 'bronze'); a.box(f, [m * 2 - 2.8, 2.5, -2.8], [5.6, .9, 5.6], 'gold'); a.box(f, [m * 2 - 2.5, 3.4, -2.5], [5, 2, 5], 'plum', t=.2); [a.horn(f, [(m * 2 + z, 1, -2.8), (m * 2 + z * 1.2, .5, -4.6)], 1.2, .5, 'skin') for z in (-1.6, 0, 1.6)]
    return a
def ears():
    a = Icon(); p, sk, gl, au = (tone(BELFRY, k) for k in ('plum', 'skin', 'glass', 'gold'))
    for m in (1, -1): x = lambda v: 16 + m * v; a.poly([(x(2), 16), (x(3), 7), (x(9), 0), (x(11), 7), (x(8), 16)], p, bulge=2); a.poly([(x(4), 14), (x(5), 7), (x(8.6), 3), (x(9), 8), (x(7), 14)], sk, bulge=1, t=.2, edge=0)
    a.poly([(6, 28), (5, 18), (9, 13), (16, 11), (23, 13), (27, 18), (26, 28), (21, 29), (20, 24), (12, 24), (11, 29)], p, bulge=4)
    for x in (10.6, 21.4): a.ball(x, 20, 4.6, 4.4, au, t=.2); a.ball(x, 20, 3.2, 3, gl, t=.3, edge=0); a.dots([(int(x) + 1, 18)], gl, 5)
    return a.limb([(14, 19.6), (18, 19.6)], 1.2, au, t=.3)

# ---------------------------------------------------------------- Gustav: evening dress for a windy evening
DANDY = {'felt': M('08080c 121218 1e1e28 2e2e3c 444456 66667c', 'fur'), 'silk': M('3c0c14 641420 94242c c44440 ec8068'), 'hair': M('6e6a66 989490 c2beb8 e4e0da ffffff', 'fur'), 'shirt': M('8a8c98 b4b6c0 dadce2 f4f5f8 ffffff'), 'gust': M('5c6068 828890 a8aeb4 ccd2d4 e8ecec ffffff', 'fur'), 'dust': M('3a3430 5a5248 7e7464 a49a86 c8c0ac e6e0d2', 'fur'), 'gold': CHESS['gold'], 'hen': M('8a8478 b8b2a4 dcd8cc f6f4ec ffffff', 'fur'), 'eye': M('1a5a78 2a90b4 58c8e8 b0ecfc ffffff', 'eye')}
def dandy():
    a = frame(DANDY); TAU = 2 * math.pi
    for q, f in ((0, 1), (45, .94)):
        a.box('head', [-7.4 * f, 31, -7.4 * f], [14.8 * f, 1.1, 14.8 * f], 'felt', [0, q, 0], t=.3); a.box('head', [-5.1 * f, 32, -5.1 * f], [10.2 * f, 1.9, 10.2 * f], 'silk', [0, q, 0]); a.box('head', [-5 * f, 33.8, -5 * f], [10 * f, 3, 10 * f], 'felt', [0, q, 0]); a.box('head', [-4.2 * f, 36.6, -4.2 * f], [8.4 * f, 1.5, 8.4 * f], 'felt', [0, q, 0], t=.3); a.box('head', [-2.8 * f, 38, -2.8 * f], [5.6 * f, .9, 5.6 * f], 'felt', [0, q, 0], t=.6)
    a.horn('head', [(5, 32.6, 0), (6.6, 37, 1), (6.2, 41, 3)], 1.5, .6, 'hen')
    a.horn('head', [(.2, 26.2, -5), (2.6, 25.4, -5.5), (5, 25.9, -5.3), (6.6, 27.6, -4.8), (6.2, 29.2, -4.6)], 1.9, .7, 'hair', both=True)
    mono = [(2.1 + 1.9 * S(k * TAU / 8), 28.2 + 1.9 * C(k * TAU / 8), -5) for k in range(9)]; [a.bar('head', p, q, .6, .6, 'gold', .1, t=.3) for p, q in zip(mono, mono[1:])]; a.bar('head', (4, 28, -4.9), (4.8, 24.4, -4.4), .4, .4, 'gold', .1)
    a.box('body', [-4.7, 12.6, -2.7], [9.4, 11.6, 5.4], 'felt'); a.box('body', [-2.2, 13, -3.1], [4.4, 11, .8], 'shirt'); [a.box('body', [-.5, 14.6 + 2.6 * k, -3.5], [1, 1, .6], 'gold') for k in range(3)]
    a.box('body', [.3, 21.8, -4], [3.2, 2.4, 1.2], 'silk', [0, 0, 12], both=True); a.box('body', [-.8, 22, -4.3], [1.6, 1.8, 1.6], 'silk', t=.5); a.box('body', [1.9, 15, -3.4], [2.6, 8.4, 1], 'felt', [0, 0, 8], both=True, t=.5)
    for x in (2.5, ): a.box('body', [x - 2, 2, 2.3], [4, 11.6, .9], 'felt', [-9, 0, 3], (x, 13.6, 2.6), both=True, t=.2)
    # Bands of wind for cuffs, and a small storm round the hips and the boots.
    def band(b, c, y, r, n, mat, tilt=8, h=1.6):
        for k in range(n): g = 360 * k / n; w = TAU * r / n * 1.15; a.box(b, [c - w / 2, y - h / 2, -r - .5], [w, h, 1], mat if k % 3 else 'dust', [0, -g, tilt], (c, y, 0), t=.3 * (k % 2))
    band('waist', 0, 11.6, 5.4, 10, 'gust', 8, 1.8); band('waist', 0, 9.6, 6, 11, 'gust', -7, 1.7); band('waist', 0, 7.6, 6.7, 12, 'gust', 8, 1.5)
    for m, n in ((1, 'l'), (-1, 'r')):
        b = f'arm_{n}'; a.box(b, [m * 6 - 2.6, 19, -2.6], [5.2, 5.6, 5.2], 'felt', t=.1); a.box(b, [m * 6 - 2.5, 11.8, -2.5], [5, 2.6, 5], 'shirt'); a.box(b, [m * 6 + m * 2.3 - .5, 13, -.5], [1, 1, 1], 'gold'); band(b, m * 6, 16.6, 3.3, 7, 'gust'); band(b, m * 6, 15, 3, 7, 'gust', -8, 1.3)
        f = f'boot_{n}'; a.box(f, [m * 2 - 2.3, 0, -3.4], [4.6, 2.4, 5.8], 'felt', t=.4); a.box(f, [m * 2 - 2.2, 2.2, -2.2], [4.4, 3.6, 4.4], 'shirt', t=-.2); [a.box(f, [m * 2 + m * 2 - .3, 2.8 + 1.1 * k, -.4], [.7, .7, .7], 'gold') for k in range(3)]; band(f, m * 2, 6.2, 3, 7, 'gust'); q = f'leg_{n}'; a.box(q, [m * 2 + m * 1.9 - .4, 5, -1], [.8, 7, 2], 'silk')
    return a
def bowler():
    a = Icon(); fe, si, ha, au = (tone(DANDY, k) for k in ('felt', 'silk', 'hair', 'gold')); a.ball(16, 15, 14, 3.4, fe); a.poly([(7.6, 14.4), (8, 6), (12, 2), (20, 2), (24, 6), (24.4, 14.4)], fe, bulge=5, contrast=4.6, t=.2); a.limb([(8, 12), (24, 12)], 3, si, t=.3)
    for m in (1, -1): a.limb([(16 + m * .6, 25), (16 + m * 6, 26.4), (16 + m * 11, 24.6), (16 + m * 13, 21)], [4.4, 1.6], ha, t=.2)
    a.ball(21, 20, 3.4, 3.2, au, t=.3); a.ball(21, 20, 2, 1.9, tone(DANDY, 'eye'), t=.4, edge=0); return a

# ---------------------------------------------------------------- what the first eleven leave behind
AU, FE, TAU_ = '6b3c0c 9c6114 cf9224 f0bf48 fce48c fff8cf', '25282f 3d434d 5d6672 848e99 b0b9c0 dde3e6', 2 * math.pi
def disc(a, bone, c, r, d, mat, **k):
    """Something round that faces forward."""
    for q in (0, 45): f = .93; a.box(bone, [c[0] - r * f, c[1] - r * f, c[2]], [2 * r * f, 2 * r * f, d], mat, [0, 0, q], (c[0], c[1], c[2]), **k)
def drum(a, bone, y, h, r, mat, c=(0, 0), **k):
    for q in (0, 45): a.box(bone, [c[0] - r * .94, y, c[1] - r * .94], [1.88 * r, h, 1.88 * r], mat, [0, q, 0], (c[0], y, c[1]), **k)
def both(a, bone, pts, w0, w1, mat, **k): a.horn(bone, pts, w0, w1, mat, both=True, **k)

# The Pallbearer: a top hat, a beetle's back and a lantern
PALL = {'shell': M('08090f 11141f 1d2233 2e364c 46526c 6c7c96 a8b6c8'), 'band': M('4a1606 7e2a0a b4480f dc6c1c f49a40 fcc884'), 'silk': M('08080c 14131a 232230 36344a 504c68', 'fur'), 'rope': M('5c3c10 84601c b08a30 d6b254 f0d68a', 'fur'), 'iron': M(FE), 'soul': M('0c5c68 1ca0a8 58dcd8 b4f8ec ffffff', 'glow'), 'rose': M('4a0c18 7c1a2a b03040 dc6468 f8a8a0')}
def undertaker():
    a = frame(PALL); drum(a, 'head', 31, 1.2, 7, 'silk', t=.3); drum(a, 'head', 32, 2, 4.9, 'band'); drum(a, 'head', 33.8, 5.4, 4.8, 'silk'); drum(a, 'head', 39, .9, 5.1, 'silk', t=.5)
    for x in (-3.6, -1.2, 1.2, 3.6): a.lock('head', (x, 31.4, 5.4), 2.8, 9 - abs(x) * .5, 'silk', [6, 180, x * 2], t=.2)
    a.box('head', [3.4, 32.4, -5.6], [2.2, 2.2, 1.2], 'rose', [0, 0, 20], t=.4)
    for m in (1, -1): a.box('body', [0 if m > 0 else -5.2, 11, 2.6], [5.2, 13.4, 2.2], 'shell', [7, 5 * m, 0], (0, 24, 3)); a.box('body', [m * 2.8 - 1.1, 14, 4.4], [2.2, 7, 1], 'band', [7, 5 * m, 0], (0, 24, 3)); a.box('body', [m * 2.9 - 2.1, 13.4, -3.6], [4.2, 9.8, 1.2], 'shell', [0, 0, -3 * m], t=.2)
    a.box('body', [-.8, 13, -3.9], [1.6, 10, 1], 'rope'); frill(a, 'body', 10, 4.2, 24.6, 3, 3.6, 'silk', -34, .2, 3.4, t=.3)
    pad(a, 'shell', 6.8, 3.6, t=.2); a.box('arm_{s}', [8.4, 21.6, -2.4], [1.2, 2.2, 4.8], 'band', [0, 0, 12]); cuff(a, 12.6, 2.4, 'shell'); cuff(a, 14.6, .9, 'band'); belt(a, 'rope')
    a.box('waist', [-6.8, 5.4, -2], [3.4, 4.6, 3.4], 'soul'); a.box('waist', [-7.1, 9.8, -2.3], [4, 1, 4], 'iron'); a.box('waist', [-7.1, 4.6, -2.3], [4, 1, 4], 'iron'); [a.box('waist', [x, 5, z], [.7, 5, .7], 'iron') for x in (-7, -3.9) for z in (-2.2, .9)]
    frill(a, 'waist', 8, 4.9, 12, 4, 5, 'silk', -12, .2, 3.2); sock(a, 5.4, 1.6, 'band'); a.box('boot_{s}', [-1, 0, -4.8], [5.8, 2.2, 7.8], 'iron', [3, 0, 0]); [a.bar('boot_{s}', (x, 1, -4.4), (x * 1.04 - .1, .4, -6.6), 1.2, .8, 'iron', t=.4) for x in (-.1, 1.9, 3.9)]; return a
def topper(mats, body, band, extra=None):
    def f():
        a = Icon(); b = tone(mats, body); a.ball(16, 25, 14, 4, b); a.poly([(8, 25), (7, 5), (16, 3), (25, 5), (24, 25), (16, 27)], b, bulge=5, contrast=4.4, t=.2); a.limb([(7.8, 21.4), (16, 23), (24.2, 21.4)], 3.4, tone(mats, band), t=.2); return extra(a) if extra else a
    return f

# Copycat: a striped cloth, cat's ears, and a mirror where the heart is
CAT_ = {'stone': M('2a2620 463f34 685e4c 8c7f66 afa083 cfc2a2 ece2c6'), 'gold': M(AU), 'blue': M('0a1634 142a5c 204588 3466b4 5c90d4 98c0ec'), 'glass': M('4c8ca4 7cc0cc b4e6e4 e0fcf4 ffffff', 'glow'), 'dark': M('0c0a0a 1a1614 2c2622 433a33 5f5348'), 'rune': M('7c3c04 c47410 f4b02c ffdc70 fff6cc', 'glow')}
def sphinx():
    a = frame(CAT_); hood(a, 'stone', 11, 6.4, 31)
    for k in range(7): m = ('gold', 'blue')[k % 2]; a.box('head', [-5.5 - .12 * k, 32 - 1.6 * k, -4.6 + .5 * k], [11 + .24 * k, 1.65, 10 - .5 * k] if k < 1 else [1.6 + .1 * k, 1.65, 9 - .5 * k], m) if k < 1 else [a.box('head', [x, 32 - 1.6 * k, -4.4 + .5 * k], [1.7, 1.65, 9 - .5 * k], m, [0, 0, 2 * k * (1 if x > 0 else -1)]) for x in (4.3 + .1 * k, -6 - .1 * k)]
    for k in range(4): a.box('head', [-4.6, 30.6 - 2.1 * k, 4.4], [9.2, 2.15, 1.6], ('blue', 'gold')[k % 2])
    for m in (1, -1): a.horn('head', [(m * 3.8, 33.6, -1), (m * 4.6, 36.8, -1.2), (m * 5, 38.6, -1.4)], 3.2, .9, 'stone', t=.3); [a.bar('head', (m * 4, 27 + .7 * k, -5.2), (m * 7.4, 26.4 + 1.5 * k, -6.2), .4, .4, 'gold', .1) for k in range(3)]
    a.box('head', [-1.2, 32.6, -6], [2.4, 3, 1.4], 'rune', [0, 0, 45]); frill(a, 'body', 12, 5.2, 24.4, 3, 4.4, 'gold', -30, .1, 3.9); frill(a, 'body', 12, 4.8, 24.8, 2.8, 2.8, 'blue', -34, .36, 3.6, t=.3)
    a.box('body', [-4.7, 12.4, -2.8], [9.4, 8.6, 5.6], 'stone'); disc(a, 'body', (0, 17, -4), 3.3, 1.2, 'gold'); disc(a, 'body', (0, 17, -4.5), 2.5, 1, 'glass', t=.2); pad(a, 'stone', 6.8, 3.6); a.box('arm_{s}', [2.6, 20.8, -3.8], [7, 1.2, 7.6], 'blue'); cuff(a, 13, 2.6, 'stone'); cuff(a, 15.4, .9, 'gold')
    belt(a, 'gold'); a.box('waist', [-1.9, 4.6, -3.9], [3.8, 7.4, 1], 'blue'); [a.box('waist', [-1.9, 10 - 2.2 * k, -4.3], [3.8, .9, .8], 'gold') for k in range(3)]; frill(a, 'waist', 7, 4.8, 12, 4, 4.6, 'stone', -14, .5, 3.2)
    sock(a, 5.2, 1.4, 'gold'); a.box('boot_{s}', [-1, 0, -4.2], [5.8, 2.8, 7.2], 'stone'); [a.box('boot_{s}', [x - .8, 0, -5.4], [1.7, 1.8, 1.8], 'stone', t=.3) for x in (0, 1.9, 3.8)]; [a.box('boot_{s}', [x - .3, .3, -6], [.7, .7, 1], 'gold') for x in (0, 1.9, 3.8)]; return a
def sphinx_hat():
    a = Icon(); st, go, bl = (tone(CAT_, k) for k in ('stone', 'gold', 'blue'))
    for m in (-1, 1): a.poly([(16 + m * 4, 9), (16 + m * 10, 1), (16 + m * 11.4, 12)], st, bulge=2)
    a.poly([(4, 30), (5, 14), (10, 7), (22, 7), (27, 14), (28, 30), (21, 30), (21, 18), (11, 18), (11, 30)], go, bulge=5)
    for k in range(4): [a.limb([(16 + m * 5.6, 18.5 + 3.4 * k), (16 + m * 11.6, 18 + 3.4 * k)], 1.7, bl, edge=0) for m in (-1, 1)]
    a.limb([(6, 14), (16, 16.4), (26, 14)], 2, bl, edge=0); a.poly([(16, 6), (19, 10), (16, 14), (13, 10)], tone(CAT_, 'rune'), bulge=1.4, t=.3); return a

# Deadbolt: a vault door to think behind
SAFE = {'brass': M('2c1a08 54340f 86581a b8842c dcae4c f4d482 fff2c0'), 'steel': M('20242c 383f4a 566070 7c8898 a6b0bc ccd4da f0f4f6'), 'hide': M('2a1c18 46322a 684c40 8c6c5a b09078', 'fur'), 'dark': M('08080a 121216 1e1e24 2e2e36 44444e'), 'red': M('3a0c0c 681616 9a2622 c84838 ec8060'), 'glow': M('a03c04 e07010 ffac30 ffdc78 fff8d0', 'glow')}
def vault():
    a = frame(SAFE); a.box('head', [-5.2, 24.6, -5], [10.4, 9, 10.2], 'steel'); a.box('head', [-5.6, 32.6, -5.4], [11.2, 1.4, 11], 'brass'); a.box('head', [-5.6, 24, -5.4], [11.2, 1.4, 11], 'brass'); a.box('head', [-4, 28.6, -5.7], [8, 1.3, 1], 'dark'); [a.box('head', [x, 28.8, -6], [1.5, .9, .8], 'glow') for x in (-3, 1.5)]
    disc(a, 'head', (0, 34.6, 0), 0.01, .01, 'dark'); drum(a, 'head', 33.8, 1.2, 3.4, 'brass'); drum(a, 'head', 35, 1.6, 1.2, 'steel')
    for k in range(3): a.box('head', [-4, 36, -.6], [8, 1.2, 1.2], 'red', [0, 60 * k, 0], (0, 36, 0)); g = k * TAU_ / 3
    for k in range(6): g = k * TAU_ / 6; a.box('head', [4 * S(g) - .9, 35.8, 4 * C(g) - .9], [1.8, 1.6, 1.8], 'red', [0, math.degrees(g), 0], t=.4)
    for m in (1, -1): [a.box('head', [m * 5.7 - .5, y, z], [1, 1.4, 1.4], 'brass', t=.5) for y in (26, 30.4) for z in (-3.4, 2.4)]
    a.box('body', [-4.9, 12.6, -3.2], [9.8, 11, 6.4], 'steel', t=.1); disc(a, 'body', (0, 18, -4.4), 3.6, 1.3, 'brass'); disc(a, 'body', (0, 18, -4.9), 2.5, 1, 'dark'); [a.box('body', [-.4, 20.2, -5.2], [.8, 1.1, .6], 'glow', [0, 0, 45 * k], (0, 18, -5)) for k in range(8)]; a.box('body', [-.6, 16.9, -5.6], [1.2, 2.2, 1], 'brass', t=.6)
    for m in (1, -1): [a.box('body', [m * 4.2 - .6, y, -3.9], [1.2, 1.2, 1], 'brass', t=.4) for y in (13.4, 21.8)]; c = m * 6.4; n = 'l' if m > 0 else 'r'; a.box(f'arm_{n}', [c - 3, 19.8, -2.6], [6, 4.8, 5.2], 'brass'); a.box(f'arm_{n}', [c - .6, 21, -3], [1.2, 2.2, .8], 'dark'); a.horn(f'arm_{n}', [(c, 24.4, -1.9), (c, 27.4, -1.7), (c, 28.2, 0), (c, 27.4, 1.7), (c, 24.4, 1.9)], 1.2, 1.2, 'steel', t=.3)
    cuff(a, 12.4, 2.8, 'steel'); cuff(a, 15, 1, 'brass'); belt(a, 'brass')
    for g, q in around(9, 5.1, 9.6, .3, 3.3): a.box('waist', [q[0] - .9, 6.8, q[2] - .4], [1.8, 2.4, .8], 'steel', [0, math.degrees(g), 0]); a.box('waist', [q[0] - .7, 9, q[2] - .5], [1.4, 2.6, 1], 'steel', [0, math.degrees(g) + 60, 0], t=-.3)
    a.box('boot_{s}', [-1.1, 0, -4], [6, 3, 7.4], 'steel'); a.box('boot_{s}', [-1.3, 2.6, -3.4], [6.4, 1, 6.8], 'brass'); [a.box('boot_{s}', [x, .8, -4.6], [1.1, 1.1, .9], 'brass', t=.5) for x in (0, 2.7)]; sock(a, 5.2, 1.6, 'steel'); return a
def vault_hat():
    a = Icon(); st, br, rd = (tone(SAFE, k) for k in ('steel', 'brass', 'red')); a.poly([(5, 10), (27, 10), (28, 29), (4, 29)], st, bulge=3); a.limb([(4, 11), (28, 11)], 2.6, br); a.limb([(4, 28.4), (28, 28.4)], 2.6, br); a.limb([(7, 19), (25, 19)], 3, tone(SAFE, 'dark'), edge=0); [a.limb([(x, 19), (x + 3, 19)], 1.6, tone(SAFE, 'glow'), edge=0) for x in (10, 19)]
    a.limb([(16, 10), (16, 5)], 2.4, st); a.limb([(7, 4.6), (25, 4.6)], 2, rd); [a.ball(x, 4.6, 2, 2, rd, t=.4) for x in (7, 16, 25)]; [a.ball(x, y, 1.2, 1.2, br, t=.6) for x in (7, 25) for y in (15, 24)]; return a

# Coo d'État: a crown on a pigeon, and ermine on both
KING = {'grey': M('2c303a 434956 5f6776 7f8898 a2abb8 c4cbd4', 'fur'), 'green': M('062a24 0e4a3a 1a7454 34a074 6cc89a b4ecc8', 'scale'), 'plum': M('240c34 42185a 6a2c86 964eb0 c080d2 e6baee', 'scale'), 'pink': M('5c1c20 8c3034 bc4c4c dc7868 f4a890'), 'beak': M('1c1a1c 322e30 4e484a 726a6a 9c9490', 'horn'), 'gold': M(AU), 'gem': M('8c0c1c c42434 f45858 ffa098 ffe4dc'), 'red': M('340610 5c0c1a 8c1826 b82c34 dc5450 f49484', 'fur'), 'fur': M('8c8478 b8b0a2 dcd6ca f4f0e8 ffffff', 'fur'), 'eye': M('2c0802 8c2408 f06418 ffa040 ffe4a8', 'eye')}
def pigeon():
    a = frame(KING); hood(a, 'grey', 11.2, 7, 30.6); a.bar('head', (0, 30.4, -5), (0, 28.8, -8.6), 2.4, 1.8, 'beak'); a.box('head', [-1.5, 30.6, -6.8], [3, 1.3, 1.6], 'fur', t=.4); a.box('head', [5.2, 30.4, -4], [.8, 1.6, 1.6], 'eye', both=True, slit=0)
    drum(a, 'head', 33.4, 2, 4.3, 'gold')
    for i in range(8): g = i * TAU_ / 8; a.box('head', [4.2 * S(g) - .8, 35, 4.2 * C(g) - .5], [1.6, 2.4 + 1 * (i % 2), 1], 'gold', [0, math.degrees(g), 0], t=.4); a.box('head', [4.5 * S(g) - .5, 33.9, 4.5 * C(g) - .5], [1, 1, 1], 'gem', [0, math.degrees(g), 0], t=.4)
    frill(a, 'body', 12, 5, 25, 3.4, 4.4, 'green', -34, .1, 3.8); frill(a, 'body', 12, 5, 22.6, 3.4, 4.4, 'plum', -22, .36, 3.6)
    a.box('body', [-5.6, 3.6, 3], [11.2, 20.4, .9], 'red', [8, 0, 0], (0, 24, 3.4)); a.box('body', [-6, 2.6, 2.8], [12, 2.4, 1.4], 'fur', [8, 0, 0], (0, 24, 3.4)); [a.box('body', [x, 3.4, 4.2], [.7, 1, .4], 'beak', [8, 0, 0], (0, 24, 3.4)) for x in (-4.4, -1.5, 1.5, 4)]; frill(a, 'body', 9, 5.8, 25.6, 4, 2.8, 'fur', -46, .2, 4.3, t=.3)
    for m, n in ((1, 'l'), (-1, 'r')):
        for k in range(4): a.box(f'arm_{n}', [m * (8.8 + .5 * k) - .5, 23 - 3 * k - 5, -2.6 + .6 * k], [1, 7, 4.6 - .5 * k], 'grey', [0, 0, m * (14 - 3 * k)], t=.3 - .25 * k)
    pad(a, 'grey', 6.4, 3.4, t=.2); cuff(a, 13, 1.3, 'gold'); belt(a, 'gold'); frill(a, 'waist', 9, 4.8, 12, 4, 5.4, 'grey', -14, .2, 3.2); [a.box('waist', [-1.5 + 1.5 * (i - 1), 3.4, 2.8], [3, 8.6, .8], 'grey', [24, 0, 9 * (i - 1)], (0, 11.6, 3), t=-.3) for i in range(3)]
    sock(a, 5.6, 1.3, 'grey', t=.2); a.box('boot_{s}', [.2, 1, -2], [3.6, 4.6, 3.8], 'pink'); toes(a, 'pink', l=5.8, w=1.6); a.bar('boot_{s}', (1.9, .8, 1), (1.9, .5, 4.2), 1.5, 1, 'pink'); return a
def pigeon_hat():
    a = Icon(); go = tone(KING, 'gold'); a.poly([(5, 30), (6, 18), (16, 13), (26, 18), (27, 30), (21, 30), (21, 24), (11, 24), (11, 30)], tone(KING, 'grey'), bulge=5, grain=1); [a.limb([(x, 26), (x + d, 31)], [4, 2], tone(KING, k), t=.2) for x, d, k in ((7, -1, 'green'), (10, 0, 'plum'), (22, 0, 'plum'), (25, 1, 'green'))]
    a.poly([(6, 17), (4, 4), (10, 10), (16, 1), (22, 10), (28, 4), (26, 17), (16, 19)], go, bulge=3, contrast=4.6); [a.ball(x, y, 1.7, 1.7, tone(KING, 'gem'), t=.3) for x, y in ((9, 14), (16, 15), (23, 14))]; [a.ball(x, y, 1.5, 1.5, go, t=.7) for x, y in ((4, 4), (16, 1.8), (28, 4))]; return a

# Kettledrum: a drum for a chest, and two lightning rods
DRUM = {'fur': M('0c1220 16203a 24345a 365080 4e70a6 7498c6', 'fur'), 'back': M('3c4658 5a6880 8292aa acbaca d2dce4', 'fur'), 'skin': M('14141e 22232f 343746 4c5062 6c7286'), 'bronze': M('2c1408 582c10 8c4c1c bc7630 e0a450 f8d48c'), 'drum': M('6c5438 94784e bc9e6e dcc294 f0deb8 fcf4de'), 'volt': M('1c6ce0 4ca8fc 98dcff dcf6ff ffffff', 'glow'), 'rod': M('4a2010 7c3c1c b0622c d88c48 f4bc7c ffe8c0')}
def thunder():
    a = frame(DRUM); hood(a, 'fur', 11.6, 7.4, 30.8); a.box('head', [-5, 29, -6.6], [10, 2.4, 2.4], 'skin', t=.2); a.box('head', [-4.8, 24.8, -5.2], [1.6, 4.4, 2], 'fur', both=True, t=.3); [a.lock('head', (x, 34.6, -1 + abs(x) * .4), 3, 5, 'back', [-150, x * 10, 0], t=.3) for x in (-3, 0, 3)]; frill(a, 'head', 7, 5.6, 29.4, 3.6, 4.4, 'fur', -12, .4, t=-.1)
    a.box('body', [-4.8, 12.4, -2.8], [9.6, 11.4, 5.6], 'fur'); disc(a, 'body', (0, 18, -4.6), 4.9, 2, 'bronze'); disc(a, 'body', (0, 18, -5), 4, 1, 'drum', t=.2); a.bar('body', (-1.4, 20.6, -5.3), (.8, 18.4, -5.3), 1, .6, 'volt', .2); a.bar('body', (.8, 18.4, -5.3), (-.8, 17.8, -5.3), 1, .6, 'volt', .2); a.bar('body', (-.8, 17.8, -5.3), (1.2, 15.4, -5.3), 1, .6, 'volt', .2)
    for g, q in around(8, 4.6, 0): a.box('body', [q[0] - .5, 18 + q[2] - .5, -5.4], [1, 1, 1], 'bronze', t=.6)
    pad(a, 'back', 7, 4.2); a.leaves('arm_{s}', [3, 20.6, -3.8], [7.2, 4.4, 7.6], 'fur', [0, 0, -10], .1); both(a, 'arm_{s}', [(7.4, 25, 1), (8.6, 29, 1.6), (9.4, 33, 2)], 1.1, .9, 'rod') if False else a.horn('arm_{s}', [(7.4, 25, 1), (8.4, 29, 1.6), (9, 32.6, 2)], 1.2, 1, 'rod'); a.box('arm_{s}', [7.9, 32, .9], [2.2, 2.2, 2.2], 'rod', [0, 0, 20], t=.5); a.bar('arm_{s}', (8.6, 29, 1.6), (7, 30.6, .6), .6, .6, 'volt', .1)
    cuff(a, 12.4, 1.3, 'bronze'); cuff(a, 14.8, 1.3, 'bronze'); a.box('arm_{s}', [3.1, 13.6, -2.9], [5.8, 1.4, 5.8], 'volt', t=-.4); belt(a, 'bronze'); frill(a, 'waist', 9, 4.9, 12, 4.2, 6.6, 'fur', -12, .2, 3.3)
    sock(a, 4.8, 2, 'fur', t=.2); a.box('boot_{s}', [-1.2, 0, -4.4], [6.2, 2.8, 7.6], 'skin'); [a.box('boot_{s}', [x - .9, 0, -5.8], [1.8, 1.9, 2], 'skin', t=.3) for x in (0, 1.9, 3.8)]; return a
def thunder_hat():
    a = Icon(); fu, ba = tone(DRUM, 'fur'), tone(DRUM, 'back'); a.poly([(4, 29), (4, 15), (9, 8), (16, 6), (23, 8), (28, 15), (28, 29), (21, 30), (21, 22), (11, 22), (11, 30)], fu, bulge=6, grain=1.4); [a.limb([(16 + k * 3, 9), (16 + k * 5, 1.6 + abs(k))], [4, 1], ba, t=.4) for k in (-2, -1, 0, 1, 2)]; a.limb([(7, 19), (16, 17.4), (25, 19)], 4, tone(DRUM, 'skin'), t=.2); a.limb([(18, 9), (14.6, 12), (17.6, 13), (14, 16.4)], 1.4, tone(DRUM, 'volt'), t=.5); return a

# Weathercock: a comb of copper gone green
COCK = {'copper': M('4a2010 7c3818 b05828 d87c40 f0a468 fcd0a0'), 'green': M('0c302c 18504a 2c7c6c 4ca890 84ccb0 c0ecd4'), 'gold': M(AU), 'red': M('3c0a0a 6c1614 a02a20 cc4a34 ec7c58'), 'iron': M(FE), 'volt': M('1a6a8c 3aa8c8 7cdcec c4f6fc ffffff', 'glow'), 'eye': M('3a1400 a04808 f8a020 ffd868 fff4c0', 'eye')}
def rooster():
    a = frame(COCK); a.box('head', [-5, 27.4, -4.9], [10, 6, 10], 'copper'); a.box('head', [-5.3, 26, -5.2], [10.6, 1.8, 10.6], 'green'); a.box('head', [-5, 24, 0], [10, 2.4, 5], 'copper', t=-.2)
    for k, (z, h) in enumerate(((-4.4, 3.4), (-2, 5), (.6, 4.4), (3, 3))): a.box('head', [-.7, 32.6, z - 1], [1.4, h, 2.2], 'red', [-10 + 14 * k, 0, 0], (0, 33, z), t=.3 * (k % 2))
    a.bar('head', (0, 29.6, -5), (0, 28, -9), 2.6, 2, 'gold', .2); a.box('head', [-1.4, 23.6, -5.8], [1.2, 3, 1], 'red', [0, 0, 6], both=True); a.box('head', [4.8, 29.8, -4], [.8, 1.6, 1.6], 'eye', both=True, slit=0)
    for r, (y, m) in enumerate(((24.6, 'copper'), (22.2, 'green'), (19.8, 'copper'))): frill(a, 'body', 11, 5 - .1 * r, y, 3.2, 4, m, -26 + 6 * r, .1 + .3 * r, 3.7)
    a.box('body', [-4.7, 12.6, -2.8], [9.4, 7, 5.6], 'copper', t=-.2); a.box('body', [-1.5, 14.4, -3.6], [3, 3, 1], 'gold', [0, 0, 45])
    # The arrow, worn across the back.
    a.bar('body', (-9, 13.6, 4), (9, 23, 4), 1, 1, 'iron', .4); a.horn('body', [(7.6, 22.2, 4), (10, 23.6, 4), (11.6, 24.4, 4)], 3, .6, 'gold', flat=.5); a.box('body', [-10.4, 11, 3.6], [3.4, 4.4, .8], 'volt', [0, 0, 27])
    pad(a, 'copper', 6.8, 3.4); [a.box('arm_{s}', [8.6 + .4 * k, 14.6 - .6 * k, -2.2 + .5 * k], [1, 8 - 1.6 * k, 4.4 - .6 * k], ('green', 'copper')[k % 2], [0, 0, 10 - 3 * k]) for k in range(3)]; cuff(a, 12.8, 2, 'green'); belt(a, 'gold')
    for i in range(5): u = i - 2; a.horn('waist', [(u * 1.2, 11.4, 2.8), (u * 2.2, 13.4, 6), (u * 3, 11.4 - abs(u), 8.6), (u * 3.3, 7.6 - abs(u), 9.4)], 2, 1.1, ('copper', 'green')[i % 2], flat=.6)
    frill(a, 'waist', 8, 4.8, 12, 4, 4.4, 'copper', -14, .2, 3.2); sock(a, 5.4, 1.3, 'green'); a.box('boot_{s}', [.2, 1, -2], [3.6, 4.6, 3.8], 'gold', t=-.3); toes(a, 'gold', l=6, w=1.6); a.horn('boot_{s}', [(1.9, 3.2, 2), (1.9, 3.4, 4), (1.9, 4.4, 5)], 1.2, .5, 'iron'); return a
def rooster_hat():
    a = Icon(); co, gr, rd = (tone(COCK, k) for k in ('copper', 'green', 'red')); [a.ball(x, y, 3.2, 4, rd, t=t) for x, y, t in ((11, 7, 0), (16, 4.6, .3), (21, 7, .1))]; a.poly([(5, 29), (5, 16), (10, 9), (16, 7.6), (22, 9), (27, 16), (27, 29), (21, 29), (21, 22), (11, 22), (11, 29)], co, bulge=5, contrast=4.4); a.limb([(5, 18), (16, 20.4), (27, 18)], 2.8, gr)
    a.poly([(13.4, 14), (18.6, 14), (16, 23)], tone(COCK, 'gold'), bulge=2); [a.ball(x, 14.6, 1.6, 1.6, tone(COCK, 'eye'), t=.3) for x in (9.6, 22.4)]; [a.ball(x, 26.4, 1.8, 3, rd) for x in (13.4, 18.6)]; return a

# Curfew: feathered feelers, an opera ruff, and a lit window on each wing
MOTH = {'fur': M('17101f 2a1f38 433453 614d70 857090 ac9ab2', 'fur'), 'ruff': M('6c5c58 98887c c0b09c e0d2ba f4ead6 fffcf0', 'fur'), 'dusk': M('100c20 1e1838 322a58 4a407a 6a5f9c 938abc', 'fur'), 'rust': M('34100c 5c2010 8c3a18 bc6024 e08c40 f8c07c', 'fur'), 'black': M('06050c 0e0c18 1a1828 2a283c 403e56', 'fur'), 'glow': M('a8580c d88818 fcb838 ffdc78 fff6cc', 'glow'), 'iron': M(FE)}
def moth():
    a = frame(MOTH); hood(a, 'fur', 11.4, 7.2, 30.8); [a.lock('head', (x, 34.2, -5), 3, 3.4, 'ruff', [-18, x * 9, 0], t=.2) for x in (-2.6, 0, 2.6)]; a.box('head', [3, 29, -6.2], [3.4, 3.8, 1.6], 'black', both=True, t=.4); a.box('head', [4.4, 30.6, -6.6], [1.1, 1.4, .8], 'glow', both=True)
    pts = [(2.6, 33.6, -4), (4.4, 38, -5.4), (7.6, 41, -5.6), (11, 41.6, -4)]; both(a, 'head', pts, 1, .6, 'rust')
    for i in range(8): q = .5 + i * .32; j = min(2, int(q)); f = q - j; c = [pts[j][k] + (pts[j + 1][k] - pts[j][k]) * f for k in range(3)]; l = 3.4 - abs(i - 3.4) * .5; a.bar('head', c, (c[0] + l * .5, c[1] - l, c[2]), .6, .4, 'ruff', both=True); a.bar('head', c, (c[0] - l * .5, c[1] + l * .8, c[2]), .6, .4, 'ruff', both=True, t=.4)
    for r in range(3): frill(a, 'body', 12, 5.2 - .2 * r, 25 - 1.6 * r, 3.4, 5, 'ruff', -38 + 8 * r, .1 + .25 * r, 4 - .1 * r, t=.25 - .2 * r)
    a.box('body', [-4.6, 12.4, -2.7], [9.2, 8, 5.4], 'fur'); [a.box('body', [-4.8, y, -2.9], [9.6, .9, 5.8], 'glow', t=-.2) for y in (13.4, 15.8)]
    for m in (1, -1):
        for k, (g, l, w) in enumerate(((26, 18, 4.6), (8, 20, 4.6), (-8, 17, 4))): a.box('body', [m * 2.4 - w / 2, 24 - l, 3.2 + .3 * k], [w, l, .8], ('dusk', 'fur', 'dusk')[k], [7, 0, m * g], (m * 2.4, 24, 3.4), t=.2 * k); a.box('body', [m * 2.4 - w / 2, 24 - l - .4, 3 + .3 * k], [w, 1.8, 1.2], 'rust', [7, 0, m * g], (m * 2.4, 24, 3.4))
        disc(a, 'body', (m * 5.6, 15, 5.4), 2.4, .7, 'rust'); disc(a, 'body', (m * 5.6, 15, 5.8), 1.6, .7, 'glow', t=-.2); disc(a, 'body', (m * 5.6, 15, 6.1), .7, .7, 'black')
    pad(a, 'fur', 6.4, 3.4); cuff(a, 13, 1.8, 'ruff'); belt(a, 'rust'); frill(a, 'waist', 9, 4.9, 12, 4.2, 6.4, 'dusk', -13, .2, 3.3); frill(a, 'waist', 8, 5.1, 12, 4, 3, 'rust', -20, .5, 3.5); a.box('waist', [-1.3, 8.4, -5], [2.6, 3.2, 2], 'glow'); a.box('waist', [-1.6, 11.4, -5.3], [3.2, .9, 2.6], 'iron'); a.box('waist', [-1.6, 7.8, -5.3], [3.2, .8, 2.6], 'iron')
    sock(a, 5.4, 2, 'ruff'); a.box('boot_{s}', [-1, 0, -4.2], [5.8, 2.6, 7.2], 'dusk'); a.box('boot_{s}', [.9, 2.2, -4.6], [2, 2, 1.6], 'glow', [0, 45, 0], t=.2); return a
def moth_hat():
    a = Icon(); ru, rf, fu = (tone(MOTH, k) for k in ('rust', 'ruff', 'fur'))
    for m in (-1, 1):
        a.limb([(16 + m * 3, 12), (16 + m * 7, 5), (16 + m * 14, 2)], [2, 1.2], ru)
        for k in range(5): x, y = 16 + m * (5 + 2 * k), 8.4 - 1.5 * k; a.limb([(x - m, y - 2.4), (x + m, y + 2.8)], 1, rf, edge=0)
    a.poly([(5, 29), (5, 18), (10, 12), (16, 11), (22, 12), (27, 18), (27, 29), (21, 30), (21, 24), (11, 24), (11, 30)], fu, bulge=5, grain=1.2); [a.limb([(x, 12), (x + (x - 16) * .3, 17)], [3.4, 1.4], rf, t=.3) for x in (12, 16, 20)]
    for x in (10, 22): a.ball(x, 20.4, 3.4, 3.6, tone(MOTH, 'black'), t=.3); a.ball(x + .6, 19.8, 1.4, 1.4, tone(MOTH, 'glow'), t=.4, edge=0)
    return a

# Cumulonimbaa: a cloud to wear, with horns
WOOL = {'wool': M('545c70 7a8498 a2abbc c6cdd8 e2e6ec f6f8fa ffffff', 'fur'), 'storm': M('23283a 363e54 4e586e 6a758a 8c96a8 b0b8c6', 'fur'), 'skin': M('3a2428 5c3a3c 845856 ae7c74 d2a494', 'fur'), 'horn': M('2c2014 503c22 7c6038 a88852 d0b47c f0dcb0', 'horn'), 'volt': M('1a78b0 3ab0e0 80dcfa c8f4ff ffffff', 'glow'), 'hoof': M('0e1018 1c1f2a 30343f 4a4e58', 'horn'), 'gold': M(AU)}
def cloud():
    a = frame(WOOL); rnd = __import__('random').Random(5)
    def puff(b, c, r, n, m='wool', under='storm'):
        a.box(b, [c[0] - r[0], c[1] - r[1], c[2] - r[2]], [2 * r[0], 2 * r[1], 2 * r[2]], m, ragged=1)
        for k in range(n): g = k * TAU_ / n; q = rnd.random() * 1.6 - .8; z = 1 + rnd.random() * .9; x, y, w = c[0] + r[0] * S(g), c[1] + r[1] * q, c[2] + r[2] * C(g); a.box(b, [x - z, y - z, w - z], [2 * z, 2 * z, 2 * z], under if q < -.35 else m, [rnd.random() * 40, rnd.random() * 90, 0], t=q * .5)
    puff('head', (0, 32.6, .4), (5, 2, 5), 9); [a.box('head', [x - 1.6, 34.6, z - 1.6], [3.2, 2.6, 3.2], 'wool', [0, 30 * x, 0], t=.6) for x, z in ((-2, -1), (1.8, .6), (0, 2.4))]; a.box('head', [-5.1, 24.6, 0], [10.2, 6.6, 5.2], 'wool', t=-.2)
    both(a, 'head', [(4.6, 32, 0), (8.2, 33.6, 1.6), (10, 30.6, 3.4), (8.8, 27.2, 2.4), (7.6, 26.4, -1), (9, 27.6, -4)], 3, 1, 'horn')
    a.box('body', [-4.7, 12.4, -2.8], [9.4, 11.6, 5.6], 'storm'); puff('body', (0, 22.6, 0), (5.4, 1.8, 3.6), 10); puff('body', (0, 14, .2), (5, 1.4, 3.2), 9); a.bar('body', (1.4, 20.8, -3.9), (-.9, 18, -3.9), 1.2, .8, 'volt', .2); a.bar('body', (-.9, 18, -3.9), (1, 17.4, -3.9), 1.2, .8, 'volt', .2); a.bar('body', (1, 17.4, -3.9), (-1.2, 14.6, -4.4), 1.2, .8, 'volt', .2)
    for m, n in ((1, 'l'), (-1, 'r')): puff(f'arm_{n}', (m * 6.6, 22.8, 0), (2.6, 2, 2.8), 7); puff(f'arm_{n}', (m * 6, 14, 0), (2.6, 1, 2.6), 6); puff(f'boot_{n}', (m * 2, 6.4, 0), (2.2, 1, 2.4), 6); a.box(f'boot_{n}', [m * 2 - 2.6, 0, -4], [2.4, 3, 6.6], 'hoof'); a.box(f'boot_{n}', [m * 2 + .2, 0, -4], [2.4, 3, 6.6], 'hoof', t=.2); a.box(f'boot_{n}', [m * 2 - 2.4, 2.8, -2.6], [4.8, 2.6, 5.2], 'skin')
    belt(a, 'gold'); puff('waist', (0, 9.6, 0), (4.6, 1.6, 2.9), 10); return a
def cloud_hat():
    a = Icon(); w, h = tone(WOOL, 'wool'), tone(WOOL, 'horn')
    [a.ball(x, y, r, r * .9, w, t=t) for x, y, r, t in ((9, 13, 6, -.1), (23, 13, 6, -.2), (16, 9, 7.4, .3), (12, 19, 6, -.4), (20, 19, 6, -.5), (7, 23, 4.6, -.6), (25, 23, 4.6, -.7))]
    for m in (-1, 1): a.limb([(16 + m * 7, 12), (16 + m * 12.6, 11), (16 + m * 14, 17), (16 + m * 11, 21.4), (16 + m * 8, 18.6)], [5, 1.6], h, t=.2); a.dots([(16 + m * 12, 13), (16 + m * 13, 16), (16 + m * 11, 19)], h, 1)
    a.poly([(11, 21), (21, 21), (20, 30), (12, 30)], tone(WOOL, 'storm'), bulge=3, t=-.4); return a

# The Raccoonteur: a hat, a mask and a coat with too many pockets
ROBB = {'grey': M('1e1e24 34343c 50505a 70707a 92929a b6b6bc', 'fur'), 'black': M('08080c 12121a 20202a 30303c 444450', 'fur'), 'pale': M('7c746c a49c90 c8c0b2 e4ded0 f8f4ea', 'fur'), 'coat': M('2c1a10 442a18 5e3c22 7c5430 9c7044 be946a', 'fur'), 'lining': M('3c0a14 6c1422 9c2434 c84450 ec9088', 'fur'), 'hat': M('14180f 24301c 384a2c 50663e 6e8456 94a87a', 'fur'), 'sack': M('54442c 7a6642 a28a5c c4ae7e e0cea4', 'fur'), 'gold': M(AU), 'gem': M('0c6c3c 1ca45c 58dc94 a8f8cc ecfff4', 'glow')}
def bandit():
    a = frame(ROBB); drum(a, 'head', 31.2, 1.1, 7.2, 'hat', t=.3); drum(a, 'head', 32.2, 1.7, 4.8, 'lining'); drum(a, 'head', 33.8, 2.8, 4.6, 'hat'); a.box('head', [-2.4, 36, -3.8], [4.8, 1.2, 7.6], 'hat', t=-.3); a.box('head', [-1, 32, -5.4], [2, 2, 1], 'gold', t=.4); a.horn('head', [(-4.4, 32.8, 1), (-6, 36.6, 2), (-5.6, 41, 4)], 1.5, .6, 'pale')
    both(a, 'head', [(4.2, 32, 1.6), (5.8, 34.8, 1.8), (6.4, 36, 1.8)], 2.4, 1, 'grey'); a.box('head', [-4.6, 27, -4.9], [9.2, 2.8, 1.2], 'black', t=.2); [a.box('head', [x - 1, 27.7, -5.2], [2, 1.2, .6], 'pale') for x in (-2.1, 2.1)]
    a.box('body', [-4.7, 12.4, -2.8], [9.4, 11.6, 5.6], 'coat'); a.box('body', [-1.6, 13, -3.2], [3.2, 10.6, 1], 'pale'); a.box('body', [-1.1, 15.6, -3.9], [2.2, 7.8, 1], 'lining', t=.2); a.box('body', [1.4, 12.8, -3.7], [2.8, 10.8, 1.2], 'coat', [0, 0, 6], both=True, t=.4); [a.box('body', [x, 14, -4.2], [2.2, 2, .9], 'coat', t=.7) for x in (-4.4, 2.2)]
    a.box('body', [-4.6, 13.6, 3.4], [9.2, 9, 5], 'sack', [4, 0, 0]); a.box('body', [-3.4, 22, 4.2], [6.8, 2.4, 3.4], 'sack', t=.4); a.box('body', [-2.6, 21.6, 4], [5.2, 1, 3.8], 'lining'); a.box('body', [1.2, 23.4, 4.6], [1.8, 2.2, 1.8], 'gem', [0, 30, 20]); a.box('body', [-2.6, 23.6, 5], [2, 1.6, 1.6], 'gold', [0, 10, -16])
    frill(a, 'body', 9, 5.1, 25.2, 4, 3, 'coat', -46, .2, 4, t=.4); pad(a, 'coat', 6.4, 3.2); cuff(a, 12.6, 2.4, 'lining'); cuff(a, 14.8, .8, 'gold'); belt(a, 'black'); a.box('waist', [-1.2, 11.4, -3.5], [2.4, 2, .9], 'gold')
    for m in (1, -1): a.box('waist', [m * 2.6 - 2.3, 2.6, 1.6], [4.6, 10, 1.4], 'coat', [-8, 0, 4 * m], t=-.1); a.box('waist', [m * 4.5 - .7, 3.4, -2.4], [1.4, 9, 4.6], 'coat', [0, 0, 6 * m])
    for k in range(5): a.box('waist', [-1.6 + .1 * k, 8.4 - 1.5 * k, 4 + 1.5 * k], [3.2 - .2 * k, 3, 2.4], ('black', 'grey')[k % 2], [-30 - 8 * k, 0, 6], t=.2)
    a.box('boot_{s}', [-.8, 0, -3.8], [5.4, 2.4, 6.6], 'black', t=.3); sock(a, 4.6, 2.2, 'grey', t=.2); [a.box('boot_{s}', [x - .4, .3, -4.8], [.8, .8, 1.4], 'pale') for x in (.2, 1.9, 3.6)]; return a
def bandit_hat():
    a = Icon(); ha = tone(ROBB, 'hat'); a.limb([(9, 13), (6, 6), (8, 0)], [2.4, 1], tone(ROBB, 'pale'), t=.3); a.ball(16, 16, 14.6, 4, ha); a.poly([(8, 15), (8.6, 6), (13, 4.6), (16, 6.4), (19, 4.6), (23.4, 6), (24, 15), (16, 17)], ha, bulge=4, contrast=4.4, t=.2); a.limb([(8, 13), (16, 14.8), (24, 13)], 3, tone(ROBB, 'lining'), t=.2); a.ball(16, 14.6, 1.8, 1.8, tone(ROBB, 'gold'), t=.5)
    a.poly([(5, 21), (16, 23), (27, 21), (26, 27), (20, 28.4), (16, 26), (12, 28.4), (6, 27)], tone(ROBB, 'black'), bulge=3, t=.3); [a.ball(x, 24.6, 2.3, 1.4, tone(ROBB, 'pale'), t=.2, edge=0) for x in (10.6, 21.4)]; return a

# Moomentum: horns, a clock, and no time
COW = {'hide': M('2a100c 481c14 6c2e1e 90442a b0623c cc8a5c', 'fur'), 'cream': M('6c6074 948a98 b8b0ba d8d2d8 f0ecee ffffff', 'fur'), 'pink': M('5c2c40 8c4a60 b87088 dc9cac f6ccd4'), 'gold': M(AU), 'glass': M('1c6c8c 3ca4c4 7cd8ec c4f4fc ffffff', 'glow'), 'sand': M('a86c10 dc9c24 fccc50 ffe898 fffbe0', 'glow'), 'dial': M('a89c88 ccc2ac e8e0cc f8f4e6 ffffff'), 'ink': M('08060e 14101e 241e32 382f4a'), 'horn': M('6b5a40 9c8660 c9b48a ece0bb fffbe6', 'horn')}
def cowclock():
    a = frame(COW); hood(a, 'hide', 11.4, 7.2, 30.8); a.box('head', [-2.4, 33.4, -4], [6, 1.6, 6], 'cream', [0, 20, 0], t=.2); both(a, 'head', [(4.8, 33, 0), (8.6, 33.6, -.6), (11, 36, -1.4), (11.2, 39.4, -2)], 2.8, .8, 'horn'); a.horn('head', [(5, 30.4, 1), (8, 29.8, 1), (9.4, 28.4, 1)], 2.4, 1.2, 'pink', both=True, flat=.6)
    disc(a, 'head', (0, 32.4, -6.8), 3, 1.1, 'gold'); disc(a, 'head', (0, 32.4, -7.2), 2.2, .8, 'dial'); a.box('head', [-.3, 32.2, -7.6], [.6, 1.9, .5], 'ink'); a.box('head', [0, 32.1, -7.6], [1.5, .6, .5], 'ink')
    a.box('body', [-4.7, 12.4, -2.8], [9.4, 11.6, 5.6], 'hide'); a.box('body', [-4.9, 16, -3.1], [5, 5.6, 1], 'cream', ragged=1); a.box('body', [.6, 12.8, -3.1], [4, 3.4, 1], 'cream', ragged=1); a.box('body', [-3, 14, 2.4], [6.6, 6, 1], 'cream', ragged=1)
    a.box('body', [-4.4, 21.6, -3.9], [8.8, 1.6, 1.4], 'gold'); drum(a, 'body', 15.6, 1, 2.6, 'gold', (0, -4.6)); drum(a, 'body', 16.4, 3.4, 2.1, 'gold', (0, -4.6), t=.2); a.box('body', [-.9, 19.6, -5.4], [1.8, 2.4, 1.6], 'gold', t=.5); a.box('body', [-.7, 14.4, -5.2], [1.4, 1.4, 1.4], 'ink')
    # An hourglass on the back, for the look of it.
    a.box('body', [-3, 22.6, 3], [6, 1, 5], 'gold'); a.box('body', [-3, 13.4, 3], [6, 1, 5], 'gold'); a.box('body', [-2, 18.8, 3.8], [4, 4, 3.4], 'glass'); a.box('body', [-2, 14.2, 3.8], [4, 4, 3.4], 'glass', t=-.2); a.box('body', [-.8, 17.8, 4.8], [1.6, 1.4, 1.4], 'sand'); a.box('body', [-1.6, 14.3, 4.2], [3.2, 1.8, 3.2], 'sand', t=.2); [a.box('body', [x, 14, z], [.7, 9, .7], 'gold') for x in (-2.9, 2.2) for z in (3.1, 7.2)]
    pad(a, 'hide', 6.6, 3.6); a.box('arm_{s}', [7.2, 20.8, -2], [2.6, 3.4, 4], 'cream', [0, 0, 10], ragged=1); cuff(a, 12.8, 2, 'cream'); belt(a, 'gold'); frill(a, 'waist', 8, 4.9, 12, 4.2, 5.6, 'hide', -12, .2, 3.3); a.horn('waist', [(0, 11, 3), (0, 8, 5), (1, 3.4, 5.6)], 1.2, .8, 'hide'); a.box('waist', [0, 1.4, 4.6], [2, 3, 2], 'cream')
    sock(a, 5.2, 1.8, 'cream'); a.box('boot_{s}', [-.9, 2.4, -2.9], [5.6, 2.8, 5.8], 'hide'); a.box('boot_{s}', [-1, 0, -4], [2.7, 2.6, 6.8], 'ink', t=.4); a.box('boot_{s}', [2.1, 0, -4], [2.7, 2.6, 6.8], 'ink', t=.6); return a
def cow_hat():
    a = Icon(); hi = tone(COW, 'hide')
    for m in (-1, 1): a.limb([(16 + m * 7, 13), (16 + m * 12, 11), (16 + m * 14, 3)], [5, 1.2], tone(COW, 'horn'), t=.3); a.limb([(16 + m * 9, 17), (16 + m * 14.6, 18.6)], [4, 2], tone(COW, 'pink'))
    a.poly([(6, 29), (6, 16), (11, 10), (21, 10), (26, 16), (26, 29), (20.6, 29), (20, 24), (12, 24), (11.4, 29)], hi, bulge=5, grain=1); a.poly([(17, 10.4), (21, 10.4), (25.6, 16), (23, 20), (19, 17)], tone(COW, 'cream'), bulge=1, edge=0, t=.2)
    a.ball(16, 15, 6.4, 6.2, tone(COW, 'gold')); a.ball(16, 15, 4.6, 4.4, tone(COW, 'dial'), t=.3, edge=0); a.limb([(16, 15), (16, 11.6)], 1.2, tone(COW, 'ink'), edge=0); a.limb([(16, 15), (19, 15.8)], 1.2, tone(COW, 'ink'), edge=0); return a

# Bill: the cap, the bag and the feet
POST = {'white': M('6c7484 949cac b8c0cc d6dce4 eef2f6 ffffff', 'fur'), 'bill': M('7c3408 b05410 dc7c20 f4a040 fcc470 ffe4ac', 'horn'), 'navy': M('0a1024 141e3c 22305c 344680 4c62a4 7488c4', 'fur'), 'bag': M('2c180c 48290f 6a4018 8e5c28 b27e42 d4a66a'), 'paper': M('a89878 ccbe9c e8dfc4 f8f4e4 ffffff'), 'red': M('5c0c14 8c1a20 c03430 e86858 fcb0a0'), 'gold': M(AU), 'ink': M('08080c 14141c 24242e 3a3a48')}
def postman():
    a = frame(POST); a.box('head', [-5, 30.4, -5], [10, 2, 10.2], 'navy'); a.box('head', [-5.1, 30.2, -5.1], [10.2, .9, 10.4], 'gold'); drum(a, 'head', 32.2, 2.4, 5.8, 'navy', t=.2); drum(a, 'head', 34.4, .8, 5, 'navy', t=.5); a.box('head', [-1.3, 31.6, -6.9], [2.6, 2.4, 1.2], 'gold', t=.4); a.box('head', [-4.6, 29.6, -7.4], [9.2, .9, 3], 'ink', [14, 0, 0], t=.4)
    a.bar('head', (0, 27.2, -4.4), (0, 25.8, -10), 3.4, 1.8, 'bill'); a.bar('head', (0, 26, -4.4), (0, 24.9, -9.4), 2.8, 1, 'bill', t=-.4); a.box('head', [-.7, 25.4, -11], [1.4, 1.6, 1.4], 'red'); [a.box('head', [m * 5 - .6, 24.4, -2], [1.2, 6, 6], 'white') for m in (1, -1)]; a.box('head', [-4.8, 24.4, 3.8], [9.6, 6.2, 1.4], 'white')
    a.box('body', [-4.7, 12.4, -2.8], [9.4, 11.6, 5.6], 'navy'); [a.box('body', [x, 14 + 2.6 * k, -3.3], [1, 1, .7], 'gold') for k in range(3) for x in (-2.4, 1.4)]; frill(a, 'body', 11, 5, 25, 3.4, 4, 'white', -36, .1, 3.8); a.box('body', [-1.6, 20, -4.6], [3.2, 2, 1.1], 'red', t=.3); a.box('body', [-.7, 16.6, -4.1], [1.6, 4, .8], 'red', [0, 0, 8])
    a.bar('body', (-4.4, 23.6, -3.6), (4.8, 13, -3.6), 1.6, .8, 'bag'); a.bar('body', (-4.4, 23.6, 3.3), (4.8, 13, 3.3), 1.6, .8, 'bag'); a.box('body', [5, 7.6, -3.8], [3, 7, 7.6], 'bag'); a.box('body', [5.2, 11, -4.2], [3.2, 4, 8.4], 'bag', t=.5); a.box('body', [7.9, 11, -.8], [.8, 1.6, 1.6], 'gold'); a.box('body', [5.4, 14, -2.8], [1, 2.8, 4], 'paper', [8, 0, 0]); a.box('body', [6.8, 13.8, -.6], [.9, 2.6, 3.4], 'paper', [-8, 0, 0], t=.3)
    pad(a, 'navy', 6.4, 3.2); a.box('arm_{s}', [3, 21.2, -3.3], [6.4, .9, 6.6], 'gold'); cuff(a, 12.6, 2.4, 'white'); cuff(a, 14.8, .9, 'gold'); belt(a, 'bag'); a.box('waist', [-1.2, 11.4, -3.5], [2.4, 2, .9], 'gold'); frill(a, 'waist', 8, 4.8, 12, 4, 4.6, 'navy', -12, .2, 3.2); a.box('leg_{s}', [3.9, 5, -.6], [.8, 7, 1.4], 'red'); [a.box('waist', [-1.3 + 1.6 * k, 4.6, 2.8], [2.6, 7, .8], 'white', [24, 0, 10 * k], (0, 11.6, 3)) for k in (-1, 0, 1)]
    sock(a, 5.4, 1.4, 'white'); a.box('boot_{s}', [0, .6, -2.2], [3.8, 5, 4], 'bill', t=-.3); a.box('boot_{s}', [-1.2, 0, -6.4], [6.2, 1, 6.4], 'bill'); [a.bar('boot_{s}', (1.9, 1, -1.6), (1.9 + x, .9, -7), 1.1, .8, 'bill', t=.5) for x in (-2.8, 0, 2.8)]; return a
def post_hat():
    a = Icon(); na, bi = tone(POST, 'navy'), tone(POST, 'bill'); a.poly([(3, 9), (16, 4), (29, 9), (26, 15), (6, 15)], na, bulge=4, t=.2); a.poly([(6, 14), (26, 14), (26, 19), (16, 21), (6, 19)], na, bulge=3, t=-.2); a.limb([(6, 17.4), (16, 19), (26, 17.4)], 1.5, tone(POST, 'gold')); a.ball(16, 12, 2.8, 3, tone(POST, 'gold'), t=.5); a.poly([(7, 19), (16, 21), (25, 19), (22, 24), (10, 24)], tone(POST, 'ink'), bulge=2, t=.5)
    a.poly([(11, 23), (21, 23), (18.4, 31), (13.6, 31)], bi, bulge=3, t=.2); a.limb([(16, 24), (16, 30)], 1, bi, t=-1, edge=0); return a.ball(16, 30.4, 1.6, 1.4, tone(POST, 'red'))

ELEVEN = ('pallbearer', 'copycat', 'deadbolt', 'coo_detat', 'kettledrum', 'weathercock', 'curfew', 'cumulonimbaa', 'raccoonteur', 'moomentum', 'bill')

# ---------------------------------------------------------------- levels 60, 64 and 68
STAGE = {'linen': M('5c4a30 86704c ae966c d0ba90 eadab6 fcf4de', 'fur'), 'gold': M(AU), 'blue': M('08143a 102462 1c3c94 3062c4 5c92e4 a4c8fc'), 'glass': M('04060a 0c1020 1a2240 303e70 6c80c0 d0dcfc'), 'soul': M('0a5c60 129a98 3cdcc8 a0fce8 f0fffa', 'glow'), 'ruby': M('4c0810 8c141c cc3030 f47058 ffc4b0')}
def popstar():
    a = frame(STAGE); rnd = __import__('random').Random(3)
    for k in range(5): a.box('head', [-5.2, 24.4 + 1.9 * k, -5.1], [10.4, 2, 10.2], 'linen', [0, 0, (k % 3 - 1) * 3], t=.3 * (k % 2))
    a.box('head', [-5, 27.6, -6], [4.5, 2.9, 1.2], 'gold', both=True); a.box('head', [-4.6, 27.9, -6.4], [3.7, 2.3, 1], 'glass', both=True, t=.2); a.box('head', [-1, 29, -6.1], [2, .8, 1], 'gold')
    for k in range(5): a.box('head', [-5.6 + .2 * k, 33.4 - 1.5 * k, -4.6 + k * .2], [11.2 - .4 * k, 1.6, 10], ('gold', 'blue')[k % 2], t=.2) if k < 1 else [a.box('head', [x, 33.4 - 1.9 * k, -3.6 + .3 * k], [1.8, 1.95, 8.6 - .3 * k], ('gold', 'blue')[k % 2], [0, 0, (2.4 * k) * (1 if x > 0 else -1)]) for x in (4.6, -6.4)]
    a.box('head', [-5, 24, 4.6], [10, 9.4, 1.5], 'blue'); [a.box('head', [-5.1, 25 + 3 * k, 5], [10.2, 1.3, 1.4], 'gold') for k in range(3)]; a.horn('head', [(0, 33.6, -5.2), (0, 36, -6.8), (0, 38, -5.8), (0, 38.4, -7.4)], 1.8, 1, 'gold'); a.box('head', [-1.5, 35.4, -7], [3, 2.2, 1], 'blue', t=.3)
    a.box('body', [-4.6, 12.4, -2.7], [9.2, 11.4, 5.4], 'soul', t=-.5)
    for k in range(5): a.box('body', [-4.8 - .1 * k, 12.6 + 2.2 * k, -3], [9.6 + .2 * k, 1.9, 6], 'linen', [0, 0, (k % 3 - 1) * 3], t=.3 * (k % 2))
    frill(a, 'body', 13, 5.1, 25, 2.6, 2.4, 'gold', -40, .1, 4); frill(a, 'body', 13, 5.3, 23.8, 2.6, 2.4, 'blue', -34, .34, 4, t=.2); chain = [(-3, 21.6, -4.4), (-2.2, 18.8, -4.6), (0, 17.4, -4.7), (2.2, 18.8, -4.6), (3, 21.6, -4.4)]; [a.bar('body', p, q, .9, .8, 'gold', .2, t=.3 * (k % 2)) for k, (p, q) in enumerate(zip(chain, chain[1:]))]; a.box('body', [-1.1, 15.6, -5.2], [2.2, 2.2, .9], 'gold', [0, 0, 45]); a.box('body', [-.6, 16.1, -5.5], [1.2, 1.2, .8], 'ruby', [0, 0, 45])
    for k in range(4): x = (k - 1.5) * 2.5; a.box('body', [x - 1.4, 5 + 2 * (k % 2), 3.2], [2.8, 18.6 - 2 * (k % 2), .8], 'linen', [8, 0, 4 * (k - 1.5)], (x, 24, 3.4), ragged=1, t=.2 * (k % 2))
    pad(a, 'gold', 6.8, 2.2, t=.1); a.box('arm_{s}', [2.8, 20.6, -3.5], [6.8, 1.2, 7], 'blue'); cuff(a, 13, 1.5, 'linen'); cuff(a, 15, 1.5, 'linen'); a.box('arm_{s}', [3.2, 14.3, -2.7], [5.6, 1, 5.4], 'soul'); belt(a, 'gold'); a.box('waist', [-1.7, 4.4, -4], [3.4, 7.6, 1], 'blue'); [a.box('waist', [-1.9, 5.4 + 2.2 * k, -4.4], [3.8, .8, .9], 'gold') for k in range(3)]; frill(a, 'waist', 9, 4.8, 12, 3.8, 5, 'linen', -13, .2, 3.2)
    sock(a, 5.4, 1.2, 'gold'); a.box('boot_{s}', [-.9, 2.2, -2.9], [5.6, 2.8, 5.8], 'linen'); a.box('boot_{s}', [-1.1, 0, -4.4], [6, 2.4, 7.6], 'gold', t=.1); a.box('boot_{s}', [-.6, 2.2, -4], [5, .8, 2], 'blue'); return a
def popstar_hat():
    a = Icon(); li, go, bl = (tone(STAGE, k) for k in ('linen', 'gold', 'blue')); a.poly([(5, 30), (5, 13), (10, 6), (22, 6), (27, 13), (27, 30), (21, 30), (21, 24), (11, 24), (11, 30)], go, bulge=5); [a.limb([(16 + m * 5.6, 16 + 4 * k), (16 + m * 11, 15 + 4 * k)], 2, bl, edge=0) for k in range(4) for m in (-1, 1)]; a.limb([(7, 11), (16, 12.6), (25, 11)], 2.2, bl, edge=0); a.poly([(10.4, 13), (21.6, 13), (21, 25), (11, 25)], li, bulge=3)
    for m in (-1, 1): a.poly([(16 + m * .8, 15), (16 + m * 8, 14.4), (16 + m * 7, 19), (16 + m * 2, 19.4)], go, bulge=1); a.poly([(16 + m * 1.8, 16), (16 + m * 7, 15.4), (16 + m * 6, 18.2), (16 + m * 2.6, 18.4)], tone(STAGE, 'glass'), bulge=1, t=.5, edge=0)
    a.limb([(16, 8), (16, 4), (17, 1)], [3, 1.6], go, t=.4); return a

ART = {'skin': M('1c3420 2e5430 487c44 6ca45c 98c880 cce8b0', 'scale'), 'belly': M('8c8450 b4ac70 d8d098 f0eabc fffce4', 'scale'), 'straw': M('6a4410 9c6c1c cc9c34 ecc860 fcec9c', 'fur'), 'smock': M('142444 223c6c 365c98 5484c0 84b0e0 bcd8f4', 'fur'), 'wood': M('3c200e 643818 905628 b87c44 dca870'), 'white': M('a8a49c d0ccc0 f0ece0 ffffff'), 'beard': M('5c1c08 94340c cc5c18 f08c34 fcc070', 'fur'), 'red': M('7c0c14 b81c20 f04434 ff8c6c ffd8c4', 'glow'), 'blue': M('0c2c94 1c50d0 3c8cf8 88c4ff e0f2ff', 'glow'), 'yellow': M('a86400 e09c08 ffd230 fff088 fffce0', 'glow'), 'eye': M('3a1400 a04808 f8a020 ffd868 fff4c0', 'eye')}
def painter():
    a = frame(ART); drum(a, 'head', 31.6, 1, 7.8, 'straw', t=.1); drum(a, 'head', 32.4, 1.5, 4.9, 'smock'); drum(a, 'head', 33.6, 3, 4.7, 'straw', t=.3); [(a.box('head', [x - .7, 32.4, z - .7], [1.4, h, 1.4], 'white'), a.box('head', [x - .5, 32.4 + h, z - .5], [1, 1.5, 1], 'yellow', [0, 45, 0])) for x, z, h in ((-5.6, -3.4, 2.4), (0, -6.6, 3), (5.6, -3, 2))]
    a.box('head', [4.4, 27.6, -4.4], [2.2, 3.6, 3.6], 'skin', both=True, t=.4); a.box('head', [6.2, 28.2, -3.9], [.7, 2.4, 2.6], 'eye', both=True); [a.lock('head', (x, 25.6, -4.6), 2.6, 5.4 - abs(x) * .5, 'beard', [8, x * 6, x * 2], t=.2 * (x % 2)) for x in (-4, -2, 0, 2, 4)]; a.box('head', [-4.9, 24.4, 1], [9.8, 7, 4.2], 'skin')
    a.box('body', [-4.7, 12.4, -2.8], [9.4, 11.6, 5.6], 'smock'); frill(a, 'body', 9, 5, 13.6, 3.6, 4, 'smock', -12, .2, 3.3, t=.2); [a.box('body', [x - w / 2, y - w / 2, -3.5], [w, w, .9], c, [0, 0, 20 + 9 * x]) for x, y, w, c in ((-2.8, 19, 2.2, 'red'), (2.6, 16.4, 2, 'blue'), (.4, 21, 1.4, 'yellow'), (-1, 14.6, 1.6, 'yellow'), (3.2, 20.6, 1.3, 'red'))]; a.box('body', [.3, 22, -3.9], [3, 2, 1], 'white', [0, 0, 14], both=True); a.box('body', [-.7, 22.2, -4.2], [1.4, 1.6, 1], 'white', t=.3)
    # The unsold painting on the back, and a tail that does what it likes.
    a.box('body', [-4.6, 13.6, 3.2], [9.2, 9.6, 1], 'wood', t=.3); a.box('body', [-3.8, 14.4, 3.9], [7.6, 8, .7], 'blue', t=-.3); a.box('body', [-3.8, 14.4, 4], [7.6, 2.4, .8], 'straw'); [a.box('body', [x - 1.1, y - 1.1, 4.2], [2.2, 2.2, .8], 'yellow', [0, 0, 45 * k]) for x, y in ((-1.8, 19.4), (1.6, 20.2)) for k in (0, 1)]; [a.box('body', [x - .5, y - .5, 4.5], [1, 1, .8], 'wood') for x, y in ((-1.8, 19.4), (1.6, 20.2))]
    a.horn('waist', [(0, 10.6, 2.4), (0, 6.6, 6), (0, 5, 9.6), (0, 7, 12.6), (0, 10.4, 12.4), (0, 10.6, 9.8)], 3.4, 1.3, 'skin'); a.horn('waist', [(0, 10.6, 12.2), (0, 10.6, 9.8)], 2, 1.6, 'red')
    pad(a, 'smock', 6.6, 4); cuff(a, 12.6, 2, 'white'); belt(a, 'wood'); a.box('waist', [1.4, 8, -3.9], [3, 4, 1.4], 'wood'); [a.bar('waist', (x, 10, -3.6), (x + .3, 14, -4), .7, .7, c) for x, c in ((2.1, 'red'), (3, 'blue'), (3.8, 'yellow'))]; frill(a, 'waist', 8, 4.8, 12, 4, 3.4, 'skin', -10, .2, 3.2)
    sock(a, 5.6, 1.2, 'belly'); a.box('boot_{s}', [-.7, 1.6, -2.7], [5.2, 4, 5.4], 'skin'); a.box('boot_{s}', [-1, 0, -3], [5.8, 1.8, 5.8], 'skin'); [(a.bar('boot_{s}', (x, .9, -2.6), (1.9 + (x - 1.9) * 1.5, .7, -5.4), 1.2, 1, 'skin', t=.3), a.box('boot_{s}', [1.9 + (x - 1.9) * 1.6 - .9, 0, -6.6], [1.8, 1.4, 1.8], 'belly')) for x in (0, 1.9, 3.8)]; return a
def painter_hat():
    a = Icon(); st = tone(ART, 'straw'); a.ball(16, 18, 14.8, 4.4, st); a.poly([(7.6, 17), (8.6, 8), (16, 5.4), (23.4, 8), (24.4, 17), (16, 19)], st, bulge=5, contrast=4.2, t=.2, grain=.6); a.limb([(7.8, 15), (16, 17), (24.2, 15)], 3, tone(ART, 'smock'), t=.2); [(a.limb([(x, y), (x, y - 4)], 2.2, tone(ART, 'white')), a.ball(x, y - 6, 1.3, 1.9, tone(ART, 'yellow'), t=.3)) for x, y in ((5, 18), (16, 21), (27, 18))]; [a.limb([(x, 22), (16 + (x - 16) * .6, 30 - abs(x - 16) * .3)], [4, 1.6], tone(ART, 'beard'), t=.2 * (k % 2)) for k, x in enumerate((10, 13, 16, 19, 22))]; return a

SKY = {'night': M('0a0c24 121638 1e2454 303a78 4a58a0 7486c8', 'fur'), 'dusk': M('241440 3a2062 583488 7c50ac a47ccc ccacec', 'fur'), 'star': M('c88c20 f0c040 ffe888 fffbd8 ffffff', 'glow'), 'line': M('3050b0 5c88e8 a0c4ff e0f0ff ffffff', 'glow'), 'cap': M('3c1c50 5e2c74 8844a0 b468c4 dc9ce0 f8d4f8', 'fur'), 'down': M('8c8cb0 b4b4d0 dcdcec f8f8ff ffffff', 'fur'), 'claw': M('787894 a8a8c4 d8d8ec ffffff', 'horn'), 'nose': M('1a1418 302830 4c4450 706878'), 'muzzle': M('4a4870 706e9c 9c9cc4 c8c8e4 eeeefc', 'fur'), 'eye': M('302808 a08010 fcd840 fff4a0 ffffff', 'eye')}
def starbear():
    a = frame(SKY); hood(a, 'night', 11.8, 7.2, 30.8); a.box('head', [-2.6, 30, -8.4], [5.2, 3, 3], 'muzzle'); a.box('head', [-1.3, 31.8, -8.9], [2.6, 1.5, 1], 'nose'); a.box('head', [2.4, 32.4, -6.4], [2, 1.6, .9], 'eye', both=True, slit=0); a.box('head', [3.6, 34.2, -2.4], [3, 3, 2], 'night', both=True, t=.3); a.box('head', [4.1, 34.6, -2.8], [2, 2, .6], 'dusk', both=True, t=.4)
    drum(a, 'head', 35, 1.6, 4, 'down', (0, .4)); drum(a, 'head', 36.4, 2, 3.4, 'cap', (.4, .6)); a.horn('head', [(.6, 38, .8), (4, 40.6, 1.4), (7.6, 39, 2), (8.6, 35, 2.2)], 4, 1.8, 'cap'); [a.box('head', [7.4, 31.8, 1.1], [2.6, 2.6, 2.6], 'star', q) for q in ([0, 0, 0], [45, 0, 0], [0, 45, 0], [0, 0, 45])]
    a.box('body', [-4.8, 12.4, -2.9], [9.6, 11.6, 5.8], 'night'); frill(a, 'body', 10, 5.2, 25, 3.8, 5, 'dusk', -28, .2, 3.9, t=.2); [a.box('body', [x - 1, y, -3.7], [2, h, .9], 'line', [0, 0, q]) for x, y, h, q in ((-2.4, 15.6, 3, 30), (2.4, 15.6, 3, -30), (0, 14.9, 1.8, 90))]
    dots = [(-3.4, 20.6), (-1, 22), (1.4, 20.4), (3.4, 21.8), (2.6, 17), (-.6, 17.4)]; path = [(-3.6, 21, 3.5), (-1.4, 22.2, 3.5), (.8, 20, 3.5), (3.6, 20.6, 3.5), (3, 15.6, 3.5), (-1, 15, 3.5), (.8, 20, 3.5)]
    [a.bar('body', p, q, .5, .5, 'line', 0) for p, q in zip(path, path[1:])]; [a.box('body', [x - .9, y - .9, 3], [1.8, 1.8, 1.1], 'star', [0, 0, 45]) for x, y, z in path[:-1]]
    pad(a, 'night', 7.2, 4.4, t=.1); a.leaves('arm_{s}', [3, 20.4, -3.8], [7.2, 4.4, 7.6], 'night', [0, 0, -10], .2); a.box('arm_{s}', [9, 22, -1], [1.2, 2, 2], 'star', [45, 0, 0]); cuff(a, 12.6, 3, 'dusk'); [a.horn('arm_{s}', [(4.2 + 1.7 * k, 12.6, -2.6), (4.2 + 1.7 * k, 11, -3.6), (4.2 + 1.7 * k, 9.6, -3.2)], 1, .4, 'claw') for k in range(3)]
    belt(a, 'dusk'); a.box('waist', [-1.3, 10.2, -3.9], [2.6, 2.6, 1], 'star', [0, 0, 45]); frill(a, 'waist', 9, 5, 12, 4.2, 6.4, 'night', -12, .2, 3.4); a.box('leg_{s}', [4, 7, -.8], [.9, 1.6, 1.6], 'star', [45, 0, 0])
    sock(a, 5, 2.2, 'dusk', t=.2); a.box('boot_{s}', [-1.2, 0, -4], [6.2, 3, 7.2], 'night', t=.2); [a.horn('boot_{s}', [(x, 1.6, -3.8), (x, 1.4, -5.2), (x, .4, -6)], 1.2, .5, 'claw') for x in (-.2, 1.2, 2.6, 4)]; return a
def starbear_hat():
    a = Icon(); ni, ca = tone(SKY, 'night'), tone(SKY, 'cap'); [(a.ball(16 + m * 9.4, 13, 3.8, 3.8, ni, t=.2), a.ball(16 + m * 9.4, 13, 2, 2, tone(SKY, 'dusk'), t=.3, edge=0)) for m in (-1, 1)]; a.poly([(5, 30), (5, 18), (9, 12), (23, 12), (27, 18), (27, 30), (21, 30), (21, 24), (11, 24), (11, 30)], ni, bulge=5, grain=1); a.ball(16, 20.6, 4.4, 3.4, tone(SKY, 'muzzle')); a.ball(16, 19.2, 1.9, 1.3, tone(SKY, 'nose'), edge=0); [a.ball(x, 16.6, 1.5, 1.4, tone(SKY, 'eye'), edge=0, t=.3) for x in (10.8, 21.2)]
    a.poly([(8.6, 12), (11, 5), (17, 1), (25, 2), (29, 8), (25, 6.4), (22, 7), (23.4, 12)], ca, bulge=4, t=.1); a.limb([(8, 12), (24, 12)], 3.6, tone(SKY, 'down')); return a.ball(29, 10, 2.5, 2.5, tone(SKY, 'star'), t=.2)

BOOK = {'hide': M('3c0a10 64121a 942424 bc4034 dc6c50 f4a880', 'scale'), 'cover': M('300810 541018 7c1c22 a43430 c45848 e49478'), 'paper': M('8c7448 b89c68 d8c08c ecdcb0 f8efd0 fffbec', 'fur'), 'ink': M('1c1418 302430 4c3c48 6c5a62', 'fur'), 'gold': M('3e2408 6e4410 a46c1c d29a34 f0c860 fdeaa4'), 'ribbon': M('1c1440 30246c 4c3c9c 7460c4 a898e4 dcd0fc', 'fur'), 'quill': M('2c3450 4c5c84 7c90b8 b0c0dc e0e8f8', 'fur'), 'glass': M('5c98a8 98d0d8 d0f4f4 ffffff', 'glow')}
def reader():
    a = frame(BOOK); hood(a, 'hide', 11.4, 7, 30.6); a.box('head', [-3, 29.6, -8.2], [6, 3, 3.6], 'hide', t=.2); a.box('head', [-2.4, 32.2, -8], [4.8, .8, 3], 'cover'); [a.horn('head', [(4 + k, 33 + 2.6 * k, -.6 + k), (4.9 + k, 35.8 + 2.6 * k, .5 + k)], 1, .8, 'gold', both=True) for k in range(3)]; [a.box('head', [3.2 + k, 33.6 + 2.6 * k, -.9 + k], [3.4 - .3 * k, 2.8, .7], 'quill', [-20, 0, -18], both=True, t=.3 * (k % 2)) for k in range(4)]
    for m in (1, -1): a.box('head', [m * 2.5 - 1.7, 27.3, -5.9], [3.4, 2.9, .8], 'gold'); a.box('head', [m * 2.5 - 1.1, 27.8, -6.2], [2.2, 1.9, .7], 'glass'); a.box('head', [m * 5 - .3, 28.8, -5.4], [.6, .7, 5], 'gold')
    a.box('head', [-.8, 28.8, -5.9], [1.6, .6, .7], 'gold'); a.box('head', [5, 29.6, -1], [3.6, 3.2, .8], 'paper', [0, -24, 18], both=True)
    # The pages down the front, and the whole book open on the back.
    a.box('body', [-4.8, 12.4, -2.8], [9.6, 11.6, 5.6], 'cover'); [a.box('body', [-3.3 + .1 * (k % 3), 13 + 1.5 * k, -3.9], [6.6, 1.2, 1.5], 'paper', t=.25 * (k % 2)) for k in range(7)]; [a.box('body', [3.2, y, -4.1], [1.6, 1.1, 1.4], 'gold', both=True) for y in (14, 18, 22)]
    a.box('body', [-1, 11.6, 3], [2, 14, 1.8], 'cover', t=.3); [a.box('body', [-1.3, y, 3], [2.6, 1, 2.2], 'gold') for y in (13, 18, 23)]; q = (.8, 18, 3.8); w = [0, 24, 0]
    a.box('body', [.8, 11.6, 3.8], [9.6, 14, .8], 'cover', w, q, both=True); a.box('body', [.8, 12.4, 3.2], [8.8, 12.4, .8], 'paper', w, q, both=True); [a.box('body', [9, y, 3.5], [1.9, 1.9, 1.4], 'gold', w, q, both=True) for y in (11.4, 23.9)]; a.box('body', [4, 17, 4.3], [3, 3, .7], 'gold', w, q, both=True); [a.box('body', [2, 22.6 - 1.9 * k, 2.9], [5.6 - 1.4 * (k % 2), .8, .5], 'ink', w, q, both=True) for k in range(5)]
    pad(a, 'hide', 6.8, 3.6); a.box('arm_{s}', [2.9, 24.4, -2.9], [6.6, 1, 5.8], 'gold'); cuff(a, 12.6, 1.4, 'gold'); cuff(a, 14, 2, 'paper'); belt(a, 'gold'); a.box('waist', [-4, 3.6, -3.7], [2.4, 8.4, .7], 'ribbon', [-4, 0, 3]); a.box('waist', [-3.4, 9, -4.1], [1.2, 1.2, .7], 'gold', [0, 0, 45]); frill(a, 'waist', 9, 4.9, 12, 4, 4.6, 'paper', -13, .2, 3.3)
    a.horn('waist', [(0, 11, 2.4), (0, 7, 5.6), (0, 5, 9), (0, 6, 12)], 3.2, 1.4, 'hide'); a.box('waist', [-1.5, 5.6, 11.4], [3, 7, .6], 'ribbon', [-20, 0, 0]); sock(a, 5.4, 1.2, 'gold'); a.box('boot_{s}', [-.8, 1.4, -2.8], [5.4, 4, 5.6], 'hide'); a.box('boot_{s}', [-1, 0, -4], [5.8, 1.9, 6.8], 'hide', t=.2); [a.horn('boot_{s}', [(x, 1.1, -3.8), (x, .9, -5.2), (x, .2, -6)], 1.2, .5, 'gold') for x in (0, 1.9, 3.8)]; return a
def reader_hat():
    a = Icon(); hi, go = tone(BOOK, 'hide'), tone(BOOK, 'gold'); [(a.limb([(16 + m * 6, 11), (16 + m * 9, 5), (16 + m * 13, 1)], 1, go), [a.limb([(16 + m * (6 + 1.8 * k), 9.6 - 2.4 * k), (16 + m * (10.6 + 1.2 * k), 9.6 - 2 * k)], 2, tone(BOOK, 'quill'), edge=0) for k in range(4)]) for m in (-1, 1)]; a.poly([(5, 30), (5, 16), (10, 9), (22, 9), (27, 16), (27, 30), (21, 30), (21, 24), (11, 24), (11, 30)], hi, bulge=5, contrast=4.2)
    [(a.ball(16 + m * 4.8, 18.6, 4, 3.6, go), a.ball(16 + m * 4.8, 18.6, 2.6, 2.3, tone(BOOK, 'glass'), edge=0, t=.1)) for m in (-1, 1)]; a.limb([(15, 18), (17, 18)], 1.4, go, edge=0); a.poly([(11, 10), (21, 10), (19, 14), (13, 14)], tone(BOOK, 'cover'), bulge=2, t=.4); return a

TOY = {'limb': M('6c4428 94643c bc8c5c dcb484 f0d4ac fcecd0', 'fur'), 'dress': M('1c1430 30204c 4c346c 6c5090 947cb4 c4b0d8', 'fur'), 'trim': M('5c2040 8c3860 bc5c84 e08cac f8c4d4', 'fur'), 'apron': M('9c98a4 c4c0c8 e4e0e4 f8f4f4 ffffff', 'fur'), 'hair': M('28140c 44240f 6c3c1c 945c2c b8844c', 'fur'), 'brass': M('3e2408 6e4410 a46c1c d29a34 f0c860 fdeaa4'), 'line': M('0c080c 1c141c 30242c 4c3c48'), 'red': M('7c1420 b02c34 d85450 f4948c', 'fur'), 'string': M('a890a0 d4c0cc f4e8f0 ffffff', 'glow')}
def puppet():
    a = frame(TOY); drum(a, 'head', 31.8, 1, 7, 'dress', (0, -.6), t=.1); drum(a, 'head', 32.6, 3, 4.3, 'dress', (0, -.6), t=.3); drum(a, 'head', 32.8, 1, 4.6, 'trim', (0, -.6)); a.box('head', [2.6, 33, -5.6], [2, 2, 1.4], 'red', [0, 0, 45]); a.horn('head', [(3.6, 34, -3), (6, 37, -1.6), (8, 37.6, 0)], .9, .5, 'apron'); a.box('head', [4.1, 24.4, -2.6], [1.8, 7.6, 6.8], 'hair', both=True); a.box('head', [-4.9, 25, 2.4], [9.8, 6.8, 2.8], 'hair'); drum(a, 'head', 29, 3.4, 2.2, 'hair', (0, 5.6), t=.3); [a.box('head', [4.6, 24 - 1.6 * k, -2.4], [1.8, 1.8, 1.8], 'hair', [0, 45 * (k % 2), 0], both=True, t=.3 * (k % 2)) for k in range(3)]
    # The little cross she hangs from, and four strings.
    a.box('head', [-6, 42.4, -.8], [12, 1.1, 1.6], 'limb'); a.box('head', [-.8, 42.6, -5], [1.6, 1.1, 10], 'limb', t=.3); a.box('head', [-1.1, 42.2, -1.1], [2.2, 1.9, 2.2], 'brass'); [a.bar('head', p, q, .35, .35, 'string', both=b) for p, q, b in (((5.4, 42.4, 0), (4.6, 32, 0), True), ((0, 42.4, -4.4), (0, 35, -2), False), ((0, 42.4, 4.4), (0, 32, 5.4), False))]
    a.box('body', [-4.7, 12.4, -2.8], [9.4, 11.6, 5.6], 'dress'); a.box('body', [-1.9, 12.6, -3.5], [3.8, 9.6, .9], 'apron'); [a.box('body', [-.5, 14 + 2.2 * k, -4], [1, 1, .8], 'brass') for k in range(4)]; a.box('body', [1.9, 13, -3.6], [1.2, 9, 1], 'trim', [0, 0, -6], both=True); frill(a, 'body', 10, 4.8, 25, 3.2, 3, 'apron', -36, .2, 3.6); a.box('body', [-1, 21.4, -4.6], [2, 2, .9], 'red', [0, 0, 45]); [a.box('body', [x, 13.6, 2.8], [3.6, 3, 1.6], 'apron', [0, 0, q]) for x, q in ((-4, 20), (.4, -20))]
    pad(a, 'dress', 7.2, 4.6, t=.3); cuff(a, 16.4, 1, 'brass'); a.box('arm_{s}', [3.3, 12.4, -2.7], [5.4, 4, 5.4], 'limb'); cuff(a, 12, 1.2, 'apron'); belt(a, 'trim'); frill(a, 'waist', 10, 5, 12.4, 4.4, 6.6, 'dress', -22, .1, 3.6); frill(a, 'waist', 10, 6.4, 7.4, 4.4, 2, 'apron', -22, .4, 5.2); a.box('waist', [-2.2, 5.6, -4.9], [4.4, 6.4, .7], 'apron', [-14, 0, 0]); a.box('leg_{s}', [-.5, 6.4, -2.5], [4.8, 2, 5], 'brass')
    a.box('boot_{s}', [-.7, 1.4, -2.7], [5.2, 5, 5.4], 'line', t=.4); a.box('boot_{s}', [-.9, 0, -4.4], [5.6, 2.2, 7], 'line', t=.2); [a.box('boot_{s}', [4.3, 2 + 1.6 * k, -1.4], [.7, .8, .8], 'brass') for k in range(3)]; sock(a, 6.2, 1, 'apron'); return a
def puppet_hat():
    a = Icon(); dr, tr, ha, li = (tone(TOY, k) for k in ('dress', 'trim', 'hair', 'limb')); a.limb([(5, 2.6), (27, 2.6)], 2.4, li); a.limb([(16, 1), (16, 5)], 2.4, li, t=.3); [a.limb([(x, 3), (y, 13)], .8, tone(TOY, 'string'), edge=0) for x, y in ((6, 9), (26, 23), (16, 16))]; a.poly([(6, 29), (6, 18), (26, 18), (26, 29), (22, 30), (21, 22), (11, 22), (10, 30)], ha, bulge=4); a.ball(16, 18, 14, 3.4, dr, t=.1); a.poly([(9, 17), (10, 10), (22, 10), (23, 17), (16, 18.6)], dr, bulge=4, t=.4); a.limb([(9.4, 16), (16, 17.4), (22.6, 16)], 2.2, tr); a.ball(22, 14, 2.2, 2.2, tone(TOY, 'red'), t=.2); return a

LUNE = {'fur': M('4c5478 747ca4 a0a8cc c8d0e8 e8ecfa ffffff', 'fur'), 'down': M('a8a0b8 ccc4d4 e8e4ec fcf8fc ffffff', 'fur'), 'ear': M('7c4868 ac6c90 d898b4 f4c4d4', 'fur'), 'cloak': M('0c1034 161c54 242e80 3c4cac 6478d0 a0b0f0', 'fur'), 'star': M('c89428 f0c448 ffe890 fffbe0', 'glow'), 'crown': M('7c5808 b08414 dcb030 f8d860 fff4a8', 'fur'), 'gold': M('3e2408 6e4410 a46c1c d29a34 f0c860 fdeaa4'), 'sash': M('5c1030 8c2048 c03c64 e8708c fcb4c0', 'fur'), 'glow': M('8c94b8 b0b8d4 d0d8ec ecf0fc ffffff', 'glow')}
def prince():
    a = frame(LUNE); hood(a, 'fur', 11.4, 6.6, 30.6, t=.1); [(a.box('head', [2.9 + .4 * k, 33.2 + 3.4 * k, .8 + .3 * k], [w, 3.6, 1.5], 'fur', [0, 0, -7], both=True, t=.1 * k), a.box('head', [2.9 + .4 * k + w * .2, 33.4 + 3.4 * k, .3 + .3 * k], [w * .6, 3.2, .8], 'ear', [0, 0, -7], both=True)) for k, w in enumerate((3, 3.6, 2.6))]
    for g, (x, y, z) in around(8, 4.4, 33.4): a.box('head', [x - 1.8, y, z - .3], [3.6, 2.2, .7], 'crown', [0, math.degrees(g), 0], t=.2); a.box('head', [x - 1.1, y + 1.2, z - .3], [2.2, 2.2, .7], 'crown', [0, math.degrees(g), 45], (x, y + 2.3, z), t=.4)
    a.box('head', [-.9, 33.8, -5.4], [1.8, 1.8, .8], 'sash', [0, 0, 45]); [a.leaves('head', [x - 1.5, 24, -3], [3, 4.6, 5], 'down', t=.1) for x in (-5, 5)]
    a.box('body', [-4.7, 12.4, -2.8], [9.4, 11.6, 5.6], 'fur'); [a.lock('body', (2.6 * (k % 3 - 1), 23 - 3 * (k // 3), -3.3 - .3 * (k // 3)), 3.4, 4.6, 'down', [-8, 0, 6 * (k % 3 - 1)], t=.2 * (k % 2)) for k in range(9)]; [a.leaves('body', [x - 2, y, z - 2], [4, 3.4, 4], 'down', [0, math.degrees(g), 0], .2) for g, (x, y, z) in around(8, 5, 22.6, .2, 3.6)]; a.box('body', [-1, 21, -6], [2, 2, 1], 'gold', [0, 0, 45]); a.box('body', [-.5, 21.5, -6.3], [1, 1, .8], 'glow', [0, 0, 45])
    for k in range(5): x = (k - 2) * 2.3; l = 20 - .6 * abs(k - 2); r = [9, 0, (k - 2) * 2.6]; a.box('body', [x - 1.3, 23.4 - l, 3.6], [2.6, l, .8], 'cloak', r, (x, 23.6, 3.6), t=.15 * (k % 2)); a.box('body', [x - 1.4, 23 - l, 3.4], [2.8, 1.6, 1.3], 'down', r, (x, 23.6, 3.6))
    [a.box('body', [x - .8, y - .8, 4.1 + (23.6 - y) * .157], [1.6, 1.6, .7], 'star', [0, 0, 45]) for x, y in ((-3, 18), (2, 20), (.4, 14), (4, 11), (-3.6, 9))]
    pad(a, 'fur', 6.8, 3.8, t=.1); a.leaves('arm_{s}', [3.2, 23.2, -3.4], [6.8, 3, 6.8], 'down', t=.2); cuff(a, 15, 1.1, 'gold'); cuff(a, 12.4, 2.4, 'down'); belt(a, 'sash', 2); a.box('waist', [-1.4, 11.4, -3.9], [2.8, 2.6, 1.2], 'gold'); a.lock('waist', (3, 11.8, -3.6), 2.6, 7, 'sash', [-6, 0, 6]); a.leaves('waist', [-2.4, 8.4, 2.4], [4.8, 4.8, 4.6], 'down', t=.3); frill(a, 'waist', 9, 4.9, 11.6, 4, 4.4, 'fur', -12, .2, 3.3)
    sock(a, 5.4, 1.2, 'gold'); a.box('boot_{s}', [-.7, 1.4, -2.7], [5.2, 4.2, 5.4], 'fur'); a.box('boot_{s}', [-.9, 0, -6.4], [5.6, 2.3, 9], 'fur', t=.2); [a.box('boot_{s}', [-.8 + 1.9 * k, 0, -7.2], [1.6, 1.7, 1.6], 'down', t=.3) for k in range(3)]; return a
def prince_hat():
    a = Icon(); fu, cr = tone(LUNE, 'fur'), tone(LUNE, 'crown'); [(a.limb([(16 + m * 4.6, 14), (16 + m * 6, 7), (16 + m * 7, 1)], [5, 3], fu, t=.2), a.limb([(16 + m * 5, 12), (16 + m * 6, 7), (16 + m * 6.8, 3)], [2.2, 1.2], tone(LUNE, 'ear'), edge=0)) for m in (-1, 1)]; a.poly([(5, 30), (5, 19), (10, 13), (22, 13), (27, 19), (27, 30), (21, 30), (21, 24), (11, 24), (11, 30)], fu, bulge=5, grain=.8); [a.ball(x, 27, 3, 3.6, tone(LUNE, 'down'), t=.1) for x in (7, 25)]
    a.poly([(8, 20), (8, 12), (11.6, 15.4), (16, 10), (20.4, 15.4), (24, 12), (24, 20)], cr, bulge=2, t=.2); return a.ball(16, 17, 1.5, 1.6, tone(LUNE, 'sash'), t=.3, edge=0)

DRIP = {'wax': M('7c6440 a88c5c cdb27e e6d2a2 f6eac4 fffae4', 'horn'), 'old': M('4c3820 78603c a4875c c8ac7c e0caa0', 'horn'), 'brass': M('2c1c08 543810 86601c b88c34 dcb858 f4e098'), 'fire': M('d8480c f4801c ffb838 ffe478 fffbd4', 'glow'), 'wick': M('0c0808 1c1410 302420 4c3c34'), 'velvet': M('2c0812 50101e 7c1c30 ac344c d86478', 'fur')}
def runs(a, bone, n, r, y, l, mat, c=(0, 0), zr=None, t=.3):
    """Wax that ran down the outside."""
    for k in range(n): g = math.tau * (k + .3) / n; h = l * (.4 + .6 * abs(math.sin(k * 2.4))); x, z = c[0] + r * math.sin(g), c[1] + (zr or r) * math.cos(g); a.box(bone, [x - .9, y - h, z - .9], [1.8, h, 1.8], mat, [0, math.degrees(g), 0], (x, y, z), t=t + .2 * (k % 2))
def candlestick():
    a = frame(DRIP); drum(a, 'head', 31.6, 1, 6.6, 'brass'); drum(a, 'head', 32.4, .8, 7.2, 'brass', t=.4); drum(a, 'head', 33, 5.6, 3.7, 'wax'); drum(a, 'head', 38.2, .8, 4, 'wax', t=.4); runs(a, 'head', 8, 3.5, 38.8, 5, 'wax'); a.box('head', [-.4, 38.8, -.4], [.8, 1.6, .8], 'wick'); [a.box('head', [-w / 2, 40 + u, -w / 2], [w, h, w], 'fire', [0, 45 * i, 0], t=q) for i, (w, h, u, q) in enumerate(((2.4, 2.6, 0, -.4), (1.7, 2.6, 1.6, .3), (.9, 2.2, 3.4, 1)))]
    runs(a, 'head', 11, 4.7, 32, 5.4, 'wax'); a.horn('head', [(6, 32.4, 1), (9, 32.4, 1), (10.2, 30, 1), (8.4, 28.4, 1), (6, 30.4, 1)], 1.2, .9, 'brass')
    a.box('body', [-4.8, 12.4, -2.8], [9.6, 11.6, 5.6], 'old', t=.5); runs(a, 'body', 13, 5, 24.4, 8, 'wax', zr=3); runs(a, 'body', 10, 5, 17, 4, 'wax', zr=3, t=.1); [(a.box('body', [0 if m > 0 else -2.8, 20.8, -4.8], [2.8, 2.2, 1], 'velvet', [0, 0, 8 * m], (0, 21.8, -4.4), t=.2)) for m in (1, -1)]; a.box('body', [-.7, 21.2, -5.1], [1.4, 1.5, 1], 'velvet', t=.6); a.box('body', [-1.6, 14.6, -4.6], [3.2, 3.2, 1], 'brass', [0, 0, 45]); a.box('body', [-.9, 15.3, -4.9], [1.8, 1.8, .8], 'fire', [0, 0, 45])
    pad(a, 'brass', 6.8, 2, t=.1); a.round(a.bar, 'arm_l', (6.6, 25, 0), (6.6, 27.6, 0), 3.2, 3.2, 'wax', 0); a.round(a.bar, 'arm_r', (-6.6, 25, 0), (-6.6, 27.6, 0), 3.2, 3.2, 'wax', 0); [a.box('arm_{s}', [6.6 - w / 2, 27.8 + u, -w / 2], [w, 1.8, w], 'fire', [0, 45 * i, 0], t=.6 * i) for i, (w, u) in enumerate(((1.7, 0), (1, 1.4)))]; cuff(a, 12.8, 2.4, 'brass'); [a.box('arm_{s}', [3.2 + 1.9 * k, 17 - k % 2, -3.4], [1.5, 6, 6.8], 'wax', t=.2 * (k % 2)) for k in range(3)]
    belt(a, 'brass', 2); frill(a, 'waist', 11, 5, 12, 2.6, 5, 'wax', -10, .2, 3.3); sock(a, 5.2, 1.2, 'brass'); a.box('boot_{s}', [-.8, 1.8, -2.8], [5.4, 3.6, 5.6], 'old', t=.4); a.box('boot_{s}', [-1.4, 0, -4.4], [6.6, 1.6, 7.8], 'brass'); a.box('boot_{s}', [-.9, 1.2, -3.9], [5.6, 1.4, 6.6], 'wax'); return a
def candle_hat():
    a = Icon(); wa, br, fi = (tone(DRIP, k) for k in ('wax', 'brass', 'fire')); a.poly([(6, 30), (6, 19), (26, 19), (26, 30), (21, 30), (21, 24), (11, 24), (11, 30)], tone(DRIP, 'old'), bulge=4, t=.3); [a.limb([(x, 19), (x, y)], 2.6, wa, t=.2) for x, y in ((7.4, 26), (12, 22), (17, 24), (21, 22), (25, 27))]; a.ball(16, 18.6, 13, 2.6, br); a.poly([(11.6, 18), (11.6, 9.4), (20.4, 9.4), (20.4, 18)], wa, bulge=3); a.limb([(13, 10), (13, 14)], 2, wa, t=.5); a.poly([(16, .6), (19.6, 5.6), (18.4, 9), (16, 10), (13.6, 9), (12.4, 5.8)], fi, bulge=2, edge=.5); return a.ball(16, 7, 1.5, 2, fi, t=1, edge=0)

LAW = {'marble': M('4c4c58 74747e 9c9ca4 c0c0c6 dedee2 f4f4f6 ffffff', 'horn'), 'shade': M('34343e 54545e 7a7a84 a0a0a8 c4c4ca', 'horn'), 'gold': M('3e2408 6e4410 a46c1c d29a34 f0c860 fdeaa4'), 'band': M('28303c 445064 6c7c94 98a8bc', 'fur'), 'glow': M('c88410 ffc840 fff0a8 ffffff', 'glow'), 'vein': M('3c4454 5c6880 8494ac')}
def judge():
    a = frame(LAW); a.box('head', [-4.9, 30.4, -4.6], [9.8, 2.4, 9.8], 'shade', t=.4); [a.bar('head', (x, 33 - .06 * x * x, -3.6 + 3 * i), (x, 33.2 - .06 * x * x, -.9 + 3 * i), 2.5, 1.9, 'shade', .1, t=.5 + .35 * ((i + j) % 2)) for i in range(3) for j, x in enumerate((-3.6, -1.2, 1.2, 3.6))]
    [a.bar('head', (4.9, 30.6 - 2.1 * k, z), (5.3, 30.4 - 2.1 * k, z + 3), 2.1, 2, 'shade', .1, 45 * (k % 2), both=True, t=.4 + .35 * ((k + i) % 2)) for k in range(4) for i, z in enumerate((-2.6, 1))]; [a.bar('head', (x, 30.6 - 2.1 * k, 5.2), (x + 2.6, 30.6 - 2.1 * k, 5.2), 2, 2, 'shade', 0, t=.4 + .35 * (k % 2)) for k in range(4) for x in (-4.4, -1.3, 1.8)]
    a.box('head', [-5, 28.6, -5], [10, 1.7, 10.2], 'band', [0, 0, -6], (0, 29.4, 0)); a.box('head', [1, 28.1, -5.5], [2.4, 1.5, .8], 'glow'); [a.box('head', [m * (1.3 + 1.2 * k) - .6, 33 - .5 * k, -5.3 + .5 * k], [1.2, 2.2, .7], 'gold', [-14, 0, -m * (20 + 9 * k)], t=.2 * (k % 2)) for m in (1, -1) for k in range(3)]
    a.box('body', [-4.8, 12.4, -2.8], [9.6, 11.6, 5.6], 'marble'); [a.bar('body', (4.6 - .5 * k, 24 - .4 * k, -3.1 - .3 * k), (-4.2, 14.6 - .9 * k, -3.6), 1.7, 1.2, 'marble' if k % 2 else 'shade', t=.3 if k % 2 else .9) for k in range(4)]; [a.box('body', [4 - 1.9 * k - 1, 3.6 + 1.4 * k, 3.1 + .2 * (k % 2)], [2.1, 20.4 - 1.5 * k, 1], 'marble' if k % 2 else 'shade', [6, 0, -4], (4 - 1.9 * k, 24, 3.2), t=.1 if k % 2 else .7) for k in range(5)]; [a.bar('body', p, q, .4, .5, 'vein', .1) for p, q in (((-3.6, 22, -3.1), (-2, 19.4, -3.2)), ((-2, 19.4, -3.2), (-3, 17.4, -3.1)))]
    # Small scales for a brooch.
    a.box('body', [-.3, 16.4, -5.1], [.7, 4.4, .6], 'gold'); a.box('body', [-2.4, 20.2, -5.2], [5, .7, .7], 'gold', [0, 0, 5]); [a.box('body', [x - .9, 17.6, -5.6], [1.8, .6, 1.4], 'gold', t=.3) for x in (-2.1, 2.3)]
    pad(a, 'marble', 7, 4.4, t=.2); a.box('arm_{s}', [2.8, 21.4, -3.5], [6.8, 1, 7], 'gold'); cuff(a, 14.6, 1.1, 'gold'); cuff(a, 12.2, 2.4, 'marble'); belt(a, 'gold', 2); a.box('waist', [-1.3, 11.3, -3.9], [2.6, 2.6, 1], 'gold', [0, 0, 45], t=.4); frill(a, 'waist', 14, 4.9, 12, 2.7, 7.4, 'marble', -8, .2, 3.3)
    sock(a, 5.2, 1, 'gold'); a.box('boot_{s}', [-.7, 1.4, -2.7], [5.2, 4, 5.4], 'shade', t=.4); a.box('boot_{s}', [-.9, 0, -4.6], [5.6, 1.9, 7.4], 'marble', t=.2); [a.box('boot_{s}', [-1, 1, z], [5.8, 1.2, .9], 'gold') for z in (-3.6, -1)]; return a
def judge_hat():
    a = Icon(); sh = tone(LAW, 'shade'); a.ball(16, 11, 10.6, 8.6, sh, t=.5); [a.limb([(x, 5 + abs(x - 16) * .35), (x, 11 + abs(x - 16) * .3)], 3.4, sh, t=.5 + .4 * (k % 2)) for k, x in enumerate((8, 12, 16, 20, 24))]; [a.ball(16 + m * 10, 14 + 4.6 * k, 3.4, 2.6, sh, t=.6 + .3 * (k % 2)) for m in (-1, 1) for k in range(4)]; a.limb([(6, 18), (26, 15.6)], 3, tone(LAW, 'band')); a.ball(20, 19.6, 2, 1.2, tone(LAW, 'glow'), edge=0, t=.3); return [a.limb([(16 + m * (2 + 3 * k), 7 + 1.2 * k), (16 + m * (3.4 + 3 * k), 3.4 + 1.2 * k)], 1.7, tone(LAW, 'gold'), t=.3) for m in (-1, 1) for k in range(3)] and a

FAIR = {'red': M('3c0814 6c1020 a42030 d04440 ec7c60 fcb894', 'fur'), 'teal': M('06282c 0c4448 146c6c 2c9c94 60c8b8 a8ecd8', 'fur'), 'cream': M('8c7048 b89c6c dcc494 f4e4bc fff8e0', 'fur'), 'gold': M('3e2408 6e4410 a46c1c d29a34 f0c860 fdeaa4'), 'rope': M('3c2814 60441e 8c6830 b48c4c d8b478', 'bark'), 'wicker': M('2c1a0c 4c3016 745024 a07438 c89c58 e8c88c', 'bark'), 'fire': M('d8480c f4801c ffb838 ffe478 fffbd4', 'glow'), 'dark': M('100c10 1c161c 2c242c 443844')}
def jester():
    a = frame(FAIR); cs = ('red', 'cream', 'teal'); drum(a, 'head', 31, 1.4, 5.5, 'gold'); drum(a, 'head', 32.2, 2, 4.7, 'teal', t=.1); drum(a, 'head', 34, 1.2, 3.4, 'cream')
    for c, pts in (('red', [(2, 33, 0), (6, 36.6, 0), (9.6, 36, -.4), (11, 32, -.8)]), ('teal', [(-2, 33, 0), (-6, 36.6, 0), (-9.6, 36, -.4), (-11, 32, -.8)]), ('cream', [(0, 33, 1), (0, 37.4, 4), (0, 37, 7.6), (0, 33, 9)])): a.horn('head', pts, 3.8, 1.7, c); x, y, z = pts[-1]; [a.box('head', [x - 1.1, y - 2.2, z - 1.1], [2.2, 2.2, 2.2], 'gold', [0, q, 0], (x, y, z), t=.2 + q * .004) for q in (0, 45)]
    [a.box('head', [x, 24, -3.4], [1, 7.4, 7.6], 'cream', t=-.2) for x in (-5.3, 4.3)]; a.box('head', [-4.6, 24.4, 3.8], [9.2, 7, 1.2], 'red')
    # The bag of a balloon, worn: four panels, a ruff with bells, and the face on the back.
    for k in range(4): x = -4.8 + 2.4 * k; [a.box('body', [x, 12.4, z], [2.4, 11.6, 2.9], ('red', 'cream', 'teal', 'cream')[k if z < 0 else 3 - k], t=.1 * (k % 2)) for z in (-3, .1)]
    for k, (g, (x, y, z)) in enumerate(around(12, 5.2, 24.4, .2, 4)): a.lock('body', (x, y, z), 3, 3.4, cs[k % 3], [38 * math.cos(g), math.degrees(g), 0], t=.2 * (k % 2)); a.box('body', [x * 1.3 - .6, 20.9, z * 1.35 - .6], [1.2, 1.2, 1.2], 'gold', [0, 45, 0])
    [a.box('body', [m * 1.9 - 1.1, 17.6, 2.9], [2.2, 2.4, .8], 'cream', t=.6) for m in (1, -1)]; [a.box('body', [m * 1.8 - .5, 17.9, 3.3], [1, 1.5, .8], 'dark') for m in (1, -1)]; a.box('body', [-.8, 16, 3.2], [1.6, 1.6, 1.4], 'red', t=.5); [a.bar('body', (m * .2, 14.6, 3.2), (m * 2.8, 15.8, 3.2), 1, .9, 'red', .1) for m in (1, -1)]; [a.box('body', [-.6, 14 + 2.4 * k, -4], [1.2, 1.2, 1.2], 'gold', [0, 0, 45]) for k in range(4)]
    a.round(a.bar, 'arm_l', (6.2, 23, 3.2), (6.2, 23, -3.2), 7.6, 5.4, 'red', 0, t=.1); a.round(a.bar, 'arm_r', (-6.2, 23, 3.2), (-6.2, 23, -3.2), 7.6, 5.4, 'teal', 0, t=.1); cuff(a, 15.4, 1, 'gold'); cuff(a, 12, 3, 'cream', t=.3)
    belt(a, 'rope', 2); [a.box('waist', [x - 1.3, 7.2, z - 1.3], [2.6, 3.8, 2.6], 'wicker', both=True, t=.3) for x, z in ((5.6, 0), )]; frill(a, 'waist', 5, 5, 12, 4.4, 4.6, 'red', -14, .1, 3.5); frill(a, 'waist', 5, 5, 12, 4.4, 4, 'teal', -14, .74, 3.5, t=.2)
    a.box('boot_l', [-.7, 1.4, -2.7], [5.2, 4.2, 5.4], 'red'); a.box('boot_r', [-4.5, 1.4, -2.7], [5.2, 4.2, 5.4], 'teal'); sock(a, 5.2, 1.3, 'gold'); a.box('boot_{s}', [-.8, 0, -4.4], [5.4, 2, 7.2], 'cream'); a.horn('boot_{s}', [(1.9, 1.2, -4), (1.9, 1.6, -6.6), (1.9, 4, -7.4)], 2.6, 1.3, 'cream', t=.2); a.box('boot_{s}', [1.1, 4, -8.2], [1.6, 1.6, 1.6], 'gold', [0, 45, 0]); return a
def jester_hat():
    a = Icon(); re, te, cr, go = (tone(FAIR, k) for k in ('red', 'teal', 'cream', 'gold')); a.limb([(16, 16), (16, 8), (19, 2.6)], [6, 3], cr); a.limb([(20, 17), (24, 7), (29, 9), (29, 16)], [7, 3], re, t=.1); a.limb([(12, 17), (8, 7), (3, 9), (3, 16)], [7, 3], te, t=.1); [a.ball(x, y, 2.5, 2.5, go, t=.3) for x, y in ((29, 18), (3, 18), (20, 3))]; a.poly([(6, 30), (6, 20), (26, 20), (26, 30), (21, 30), (21, 25), (11, 25), (11, 30)], cr, bulge=3, t=-.2); [a.limb([(x, 21), (x, 29)], 2.4, c) for x, c in ((8, te), (24, re))]; a.limb([(5.6, 20), (26.4, 20)], 3.6, go); return a

def add(g):
    w, b, au, fe = (tone(CHESS, k) for k in ('white', 'black', 'gold', 'felt'))
    g.armour('knightmare', ("Knight's Helm", "Knight's Board", "Knight's Tassets", "Knight's Bases"), knight, dict(head='black', chest='felt', sleeve='black', glove='white', belt='felt', leg='felt', shoe='black'),
             [helm(), coat(fe, au, b, squares(10.8, 9, 4, 5)), trousers(fe, au, squares(8.2, 8.4, 6, 2)), shoes(b, au)], 'castle_marble', 'captured_pawn', 'minecraft:gold_ingot')
    br, pl, ma, go = (tone(BELFRY, k) for k in ('bronze', 'plum', 'mane', 'gold'))
    def cuirass(a): a.poly([(9.6, 26), (11, 20), (11.4, 12), (13, 9), (19, 9), (20.6, 12), (21, 20), (22.4, 26)], br, bulge=4, t=.3); a.limb([(11, 20), (21, 20)], 1.3, go, t=.4); a.limb([(11.6, 13.4), (20.4, 13.4)], 1.3, go, t=.4); [a.limb([(10 + 3 * k, 6), (9.4 + 3.3 * k, 9.6)], [3, 1.2], ma, t=.2 * (k % 2)) for k in range(5)]; return a
    g.armour('dingbat', ("Ringer's Ears", "Ringer's Bell", "Ringer's Skirt", "Ringer's Claws"), belfry, dict(head='plum', chest='bronze', sleeve='plum', glove='bronze', belt='bronze', leg='plum', shoe='plum'),
             [ears(), coat(pl, go, pl, cuirass), trousers(pl, go, lambda a: a.poly([(7, 5), (25, 5), (27, 13), (5, 13)], br, bulge=3, t=.2)), shoes(br, go)], 'bell_bronze', 'belfry_fluff', 'minecraft:copper_ingot')
    fe, si, sh, gu = (tone(DANDY, k) for k in ('felt', 'silk', 'shirt', 'gust'))
    def front(a): a.poly([(12, 7), (20, 7), (18.4, 26), (13.6, 26)], sh, bulge=2, t=.2); a.poly([(16, 9.6), (11, 7), (11, 12)], si, bulge=1, t=.2); a.poly([(16, 9.6), (21, 7), (21, 12)], si, bulge=1); a.dots([(16, 14), (16, 18), (16, 22)], au, 4); return a
    def gusts(a): a.limb([(6, 7), (16, 9.4), (26, 7)], 2.6, gu, t=.3); a.limb([(5, 11.4), (16, 13.6), (27, 11.4)], 2.4, gu, t=-.1); return a
    g.armour('gustav', ("Gustav's Bowler", "Gustav's Tailcoat", "Gustav's Trousers", "Gustav's Spats"), dandy, dict(chest='felt', sleeve='felt', glove='shirt', belt='felt', leg='felt', shoe='felt'),
             [bowler(), coat(fe, au, sh, front), trousers(fe, au, gusts), shoes(fe, sh)], 'bottled_gust', 'wind_ribbon', 'minecraft:gold_ingot')
    def four(mats, hat, main, trim, glove=None, c=None, l=None, b=None, leg=None, shoe=None):
        t = lambda k: tone(mats, k) if k else None
        return [hat(), coat(t(main), t(trim), t(glove), c), trousers(t(leg or main), t(trim), l), shoes(t(shoe or leg or main), t(trim), b)]
    def skin(chest, sleeve, leg, shoe, belt=None, glove=None, head=None): return dict(head=head, chest=chest, sleeve=sleeve, leg=leg, shoe=shoe, belt=belt or leg, glove=glove or sleeve)
    def drumhead(rim, face, sign=None):
        def deco(a):
            a.ball(16, 15, 7, 7, rim); a.ball(16, 15, 5.2, 5.2, face, t=.3, edge=0)
            return a if sign is None else a.limb([(17.6, 11), (14.4, 15), (17.4, 15.4), (14.6, 19)], 1.5, sign, t=.5, edge=0)
        return deco
    def tails(mats, k): return lambda a: [a.limb([(16, 9), (16, 23)], 5, tone(mats, k), t=.2), a][1]
    chest3 = ((16, 12), (16, 16), (16, 20)); knees = ((9.4, 13), (22.6, 13)); tips = ((3.4, 24), (16, 21)); claws = ((12, 26), (15, 26), (25, 23), (28, 23)); leather, gold, iron = 'minecraft:leather', 'minecraft:gold_ingot', 'minecraft:iron_ingot'
    rose = lambda a: a.ball(23, 21, 2.8, 2.6, tone(PALL, 'rose'), t=.3)
    g.armour('pallbearer', ('Mourning Hat', "Beetle's Coat", 'Funeral Trousers', 'Digging Boots'), undertaker, skin('silk', 'silk', 'silk', 'shell', 'silk', 'shell'), four(PALL, topper(PALL, 'silk', 'band', rose), 'shell', 'band', 'silk', tails(PALL, 'rope'), studs(PALL, 'soul', ((7, 12),), 2.4), studs(PALL, 'iron', claws, 1.5), 'silk', 'shell'), 'grave_chitin', 'coffin_nail', leather)
    g.armour('copycat', ('Riddle Crown', 'Mirror Mail', 'Temple Kilt', 'Stone Paws'), sphinx, skin('stone', 'stone', 'dark', 'stone', 'gold', 'dark'), four(CAT_, sphinx_hat, 'stone', 'gold', 'blue', drumhead(tone(CAT_, 'gold'), tone(CAT_, 'glass')), lambda a: a.limb([(16, 7), (16, 20)], 4, tone(CAT_, 'blue')), studs(CAT_, 'gold', claws, 1.3)), 'riddle_stone', 'stone_whisker', gold)
    g.armour('deadbolt', ('Vault Door', 'Strongbox', 'Chained Trousers', 'Bolted Boots'), vault, skin('steel', 'hide', 'hide', 'steel', 'brass', 'steel', 'steel'), four(SAFE, vault_hat, 'steel', 'brass', 'hide', drumhead(tone(SAFE, 'brass'), tone(SAFE, 'dark')), studs(SAFE, 'steel', ((8, 11), (12, 13), (16, 11), (20, 13), (24, 11)), 1.9), studs(SAFE, 'brass', tips, 1.9), 'hide', 'steel'), 'vault_plate', 'vault_spring', iron)
    g.armour('coo_detat', ('Pigeon Crown', 'Coronation Cloak', 'Feathered Breeches', 'Royal Pink Feet'), pigeon, skin('grey', 'grey', 'grey', 'pink', 'gold', 'grey'), four(KING, pigeon_hat, 'red', 'fur', 'gold', ruff(KING, 'fur'), rags(KING, 'plum'), None, 'grey', 'pink'), 'royal_feather', 'pigeon_post', gold)
    g.armour('kettledrum', ('Thunder Brow', 'Drum Chest', 'Storm Trousers', 'Heavy Feet'), thunder, skin('fur', 'fur', 'fur', 'skin', 'bronze', 'skin'), four(DRUM, thunder_hat, 'fur', 'bronze', 'skin', drumhead(tone(DRUM, 'bronze'), tone(DRUM, 'drum'), tone(DRUM, 'volt')), rags(DRUM, 'back'), None, None, 'skin'), 'storm_hide', 'drum_cord', 'minecraft:copper_ingot')
    g.armour('weathercock', ('Copper Comb', 'Weathered Mail', 'Tail Feathers', 'Rooftop Talons'), rooster, skin('copper', 'copper', 'copper', 'gold', 'green', 'green', 'copper'), four(COCK, rooster_hat, 'copper', 'green', None, ruff(COCK, 'green'), rags(COCK, 'green'), studs(COCK, 'iron', claws, 1.3), None, 'gold'), 'copper_plume', 'verdigris_flake', 'minecraft:copper_ingot')
    g.armour('curfew', ('Feathered Feelers', 'Evening Cloak', 'Dusky Trousers', 'Lamplit Slippers'), moth, skin('fur', 'fur', 'dusk', 'dusk', 'rust', 'black'), four(MOTH, moth_hat, 'fur', 'rust', 'dusk', ruff(MOTH, 'ruff'), studs(MOTH, 'glow', ((16, 11),), 2.4), studs(MOTH, 'glow', tips, 1.8), 'dusk'), 'dusk_scale', 'evening_velvet', gold)
    g.armour('cumulonimbaa', ('Curly Horns', 'Cloud Coat', 'Fluffy Trousers', 'Storm Hooves'), cloud, skin('storm', 'storm', 'skin', 'skin', 'gold', 'skin'), four(WOOL, cloud_hat, 'wool', 'storm', None, lambda a: a.limb([(18, 9), (13.6, 15), (18, 15.6), (14, 22)], 2, tone(WOOL, 'volt'), t=.4), rags(WOOL, 'storm'), None, None, 'hoof'), 'storm_wool', 'sky_lanolin', gold)
    g.armour('raccoonteur', ('Bandit Hat', 'Long Coat', 'Deep Pockets', 'Quiet Boots'), bandit, skin('coat', 'coat', 'coat', 'black', 'black', 'black'), four(ROBB, bandit_hat, 'coat', 'black', 'lining', tails(ROBB, 'lining'), studs(ROBB, 'gem', knees, 1.8), None, None, 'black'), 'bandit_fur', 'hot_goods', leather)
    g.armour('moomentum', ('Horns O\'Clock', 'Hurried Coat', 'Patchy Trousers', 'Fast Hooves'), cowclock, skin('hide', 'hide', 'hide', 'cream', 'gold', 'cream'), four(COW, cow_hat, 'hide', 'gold', 'cream', lambda a: [a.ball(11, 12, 3.4, 4, tone(COW, 'cream'), edge=0), a.ball(20.6, 18, 3, 2.6, tone(COW, 'cream'), edge=0), a][2], studs(COW, 'cream', ((9, 12), (23, 22)), 3), None, None, 'ink'), 'hurried_hide', 'curdled_time', gold)
    g.armour('bill', ("Postman's Cap", 'Delivery Coat', 'Rainy Trousers', 'Webbed Boots'), postman, skin('navy', 'navy', 'navy', 'bill', 'bag', 'white'), four(POST, post_hat, 'navy', 'gold', 'white', lambda a: [a.limb([(8, 7), (22, 23)], 2.4, tone(POST, 'bag')), a.poly([(17, 18), (26, 18), (26, 25), (17, 25)], tone(POST, 'paper'), bulge=1, t=.2), a.limb([(17, 18), (21.5, 22), (26, 18)], 1, tone(POST, 'red'), edge=0), a][3], None, None, None, 'bill'), 'postage_feather', 'red_tape', leather)
    g.armour('wrapstar', ('Stage Shades', 'Wrapped Hits', 'Tour Trousers', 'Golden Soles'), popstar, skin('linen', 'linen', 'linen', 'gold', 'gold', 'linen', 'linen'), four(STAGE, popstar_hat, 'linen', 'gold', 'blue', lambda a: [a.limb([(11, 8), (13, 14), (16, 16), (19, 14), (21, 8)], 1.7, tone(STAGE, 'gold'), t=.3), a.ball(16, 18, 2.2, 2.4, tone(STAGE, 'ruby'), t=.2), a][2], lambda a: a.limb([(16, 7), (16, 20)], 4, tone(STAGE, 'blue')), None, None, 'gold'), 'royal_linen', 'golden_record', gold)
    g.armour('vangecko', ('Candle Hat', 'Painted Smock', 'Curly Tail', 'Sticky Feet'), painter, skin('smock', 'smock', 'skin', 'skin', 'wood', 'skin'), four(ART, painter_hat, 'smock', 'white', 'skin', lambda a: [[a.ball(x, y, r, r * .9, tone(ART, c), edge=0, t=.1) for x, y, r, c in ((11.6, 12, 2.4, 'red'), (20, 15, 2.2, 'blue'), (14.6, 19, 2, 'yellow'), (19.4, 9.4, 1.5, 'yellow'))], a][1], studs(ART, 'red', knees, 1.8), studs(ART, 'belly', claws, 1.5), 'skin'), 'gecko_skin', 'unsold_painting', leather)
    g.armour('ursa', ('Sleepy Head', 'Constellation Coat', 'Starry Trousers', 'Paws of the Night'), starbear, skin('night', 'night', 'night', 'dusk', 'dusk', 'night'), four(SKY, starbear_hat, 'night', 'dusk', None, lambda a: [[a.limb([p, q], .9, tone(SKY, 'line'), edge=0) for p, q in zip(((11, 11), (15, 14), (20, 11), (21, 17)), ((15, 14), (20, 11), (21, 17), (14, 20)))], [a.ball(x, y, 1.5, 1.5, tone(SKY, 'star'), edge=0, t=.2) for x, y in ((11, 11), (15, 14), (20, 11), (21, 17), (14, 20))], a][2], studs(SKY, 'star', ((9, 13), (23, 16), (16, 10)), 1.5), studs(SKY, 'claw', claws, 1.4)), 'night_pelt', 'lost_nightcap', iron)
    g.armour('paige', ('Reading Glasses', 'Hardcover', 'Loose Leaves', 'Footnotes'), reader, skin('cover', 'hide', 'hide', 'hide', 'gold', 'hide', 'hide'), four(BOOK, reader_hat, 'hide', 'gold', 'cover', lambda a: [[a.limb([(12 + .3 * (k % 2), 9 + 2.1 * k), (20 - .3 * (k % 2), 9 + 2.1 * k)], 1.7, tone(BOOK, 'paper'), t=.3 * (k % 2), edge=0) for k in range(8)], a][1], lambda a: [a.limb([(9, 7), (8, 21)], 3, tone(BOOK, 'ribbon')), a.ball(8.6, 13, 1.5, 1.5, tone(BOOK, 'gold')), a][2], studs(BOOK, 'gold', claws, 1.4)), 'wyrm_binding', 'dog_ear', leather)
    g.armour('mary', ('Proper Hat', 'Sunday Best', 'Frilly Skirt', 'Buttoned Boots'), puppet, skin('dress', 'dress', 'apron', 'line', 'trim', 'limb', 'hair'), four(TOY, puppet_hat, 'dress', 'trim', 'limb', lambda a: [a.poly([(12.6, 8), (19.4, 8), (20, 25), (12, 25)], tone(TOY, 'apron'), bulge=1, t=.1, edge=0), a.dots([(16, 11), (16, 15), (16, 19)], tone(TOY, 'brass'), 3), a][2], rags(TOY, 'apron'), studs(TOY, 'brass', tips, 1.4), 'dress', 'line'), 'polished_limb', 'loose_thread', gold)
    g.armour('hare', ('Borrowed Crown', 'Cloak of the Moon', 'Princely Breeches', 'Lucky Feet'), prince, skin('fur', 'fur', 'fur', 'fur', 'sash', 'down', 'fur'), four(LUNE, prince_hat, 'cloak', 'down', 'fur', lambda a: [[a.ball(x, y, 1.4, 1.4, tone(LUNE, 'star'), t=.2, edge=0) for x, y in ((11.6, 20), (20, 17), (13, 13), (20.6, 23))], a.ball(16, 9, 2.2, 2.2, tone(LUNE, 'glow'), t=.2), a][2], lambda a: a.limb([(7, 7), (25, 7)], 3, tone(LUNE, 'sash')), studs(LUNE, 'down', claws, 1.5), 'fur'), 'moon_fur', 'moon_rice', gold)
    g.armour('wax', ('Candlestick', 'Dripping Coat', 'Melted Trousers', 'Saucer Shoes'), candlestick, skin('old', 'old', 'old', 'brass', 'brass', 'wax', 'old'), four(DRIP, candle_hat, 'wax', 'brass', 'old', lambda a: [[a.limb([(x, 9), (x, y)], 2.6, tone(DRIP, 'wax'), t=.5) for x, y in ((11.6, 17), (15, 22), (19, 15), (21, 20))], a.ball(16, 9.6, 3, 2, tone(DRIP, 'velvet'), t=.3), a][2], lambda a: [[a.limb([(x, 8), (x, y)], 2.6, tone(DRIP, 'wax'), t=.5) for x, y in ((8, 15), (13, 12), (20, 13), (25, 17))], a][1], studs(DRIP, 'wax', claws, 1.6), 'old', 'brass'), 'crypt_tallow', 'spent_match', gold)
    g.armour('statue', ("Judge's Wig", 'Marble Toga', 'Folded Robe', 'Firm Stance'), judge, skin('marble', 'marble', 'shade', 'shade', 'gold', 'marble'), four(LAW, judge_hat, 'marble', 'gold', 'marble', lambda a: [[a.limb([(21 - k, 8 + k), (11, 17 + 2.4 * k)], 1.8, tone(LAW, 'shade'), t=.5 * (k % 2)) for k in range(4)], a.ball(20, 9, 1.9, 1.9, tone(LAW, 'gold'), t=.3), a][2], lambda a: [[a.limb([(x, 8), (x, 24)], 1, tone(LAW, 'shade'), t=-.2, edge=0) for x in (8, 11, 21, 24)], a][1], studs(LAW, 'gold', tips, 1.6)), 'verdict_marble', 'fine_print', gold)
    g.armour('buffoon', ('Three-Bell Cap', 'Balloon Bodice', 'Basket Breeches', 'Curly Toes'), jester, skin('cream', 'cream', 'teal', 'cream', 'rope', 'cream', 'cream'), four(FAIR, jester_hat, 'cream', 'gold', 'cream', lambda a: [a.poly([(10.4, 8), (14, 9), (13.6, 25), (10.6, 25)], tone(FAIR, 'red'), bulge=1, t=.1, edge=0), a.poly([(18, 9), (21.6, 8), (21.4, 25), (18.4, 25)], tone(FAIR, 'teal'), bulge=1, t=.1, edge=0), a.dots([(16, 11), (16, 15), (16, 19), (16, 23)], tone(FAIR, 'gold'), 4), a][3], lambda a: [a.poly([(6.6, 9), (14, 9), (12, 26), (7, 26)], tone(FAIR, 'red'), bulge=2, t=.1), a][1], studs(FAIR, 'gold', tips, 1.8)), 'motley_silk', 'loose_ballast', leather)
