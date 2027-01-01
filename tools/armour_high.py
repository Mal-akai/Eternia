"""Armour from the bosses of dungeons, cities and the sky. Called by bosses_high.py; shapes and paint: boss_armour.py."""
import math
from sculpt import ramp, arc
from boss_kit import Icon
from boss_armour import frame, coat, trousers, shoes
S, C = math.sin, math.cos
def M(line, kind='plate'): return (kind, ramp(line))
def tone(mats, k): return mats[k][1]

# ---------------------------------------------------------------- Checkmate: a horse's head for a helmet, one side white and one side black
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

def add(g):
    w, b, au, fe = (tone(CHESS, k) for k in ('white', 'black', 'gold', 'felt'))
    g.armour('checkmate', ("Knight's Helm", "Knight's Board", "Knight's Tassets", "Knight's Bases"), knight, dict(head='black', chest='felt', sleeve='black', glove='white', belt='felt', leg='felt', shoe='black'),
             [helm(), coat(fe, au, b, squares(10.8, 9, 4, 5)), trousers(fe, au, squares(8.2, 8.4, 6, 2)), shoes(b, au)], 'checkered_marble', 'captured_pawn', 'minecraft:gold_ingot')
    br, pl, ma, go = (tone(BELFRY, k) for k in ('bronze', 'plum', 'mane', 'gold'))
    def cuirass(a): a.poly([(9.6, 26), (11, 20), (11.4, 12), (13, 9), (19, 9), (20.6, 12), (21, 20), (22.4, 26)], br, bulge=4, t=.3); a.limb([(11, 20), (21, 20)], 1.3, go, t=.4); a.limb([(11.6, 13.4), (20.4, 13.4)], 1.3, go, t=.4); [a.limb([(10 + 3 * k, 6), (9.4 + 3.3 * k, 9.6)], [3, 1.2], ma, t=.2 * (k % 2)) for k in range(5)]; return a
    g.armour('dingbat', ("Ringer's Ears", "Ringer's Bell", "Ringer's Skirt", "Ringer's Claws"), belfry, dict(head='plum', chest='bronze', sleeve='plum', glove='bronze', belt='bronze', leg='plum', shoe='plum'),
             [ears(), coat(pl, go, pl, cuirass), trousers(pl, go, lambda a: a.poly([(7, 5), (25, 5), (27, 13), (5, 13)], br, bulge=3, t=.2)), shoes(br, go)], 'bell_bronze', 'belfry_fluff', 'minecraft:copper_ingot')
    fe, si, sh, gu = (tone(DANDY, k) for k in ('felt', 'silk', 'shirt', 'gust'))
    def front(a): a.poly([(12, 7), (20, 7), (18.4, 26), (13.6, 26)], sh, bulge=2, t=.2); a.poly([(16, 9.6), (11, 7), (11, 12)], si, bulge=1, t=.2); a.poly([(16, 9.6), (21, 7), (21, 12)], si, bulge=1); a.dots([(16, 14), (16, 18), (16, 22)], au, 4); return a
    def gusts(a): a.limb([(6, 7), (16, 9.4), (26, 7)], 2.6, gu, t=.3); a.limb([(5, 11.4), (16, 13.6), (27, 11.4)], 2.4, gu, t=-.1); return a
    g.armour('gustav', ("Gustav's Bowler", "Gustav's Tailcoat", "Gustav's Trousers", "Gustav's Spats"), dandy, dict(chest='felt', sleeve='felt', glove='shirt', belt='felt', leg='felt', shoe='felt'),
             [bowler(), coat(fe, au, sh, front), trousers(fe, au, gusts), shoes(fe, sh)], 'bottled_gust', 'wind_ribbon', 'minecraft:gold_ingot')
