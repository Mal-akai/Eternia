"""Armour from the bosses of water and ice, fifteen sets. Called by bosses_sea.py; shapes and paint: boss_armour.py."""
import math
from sculpt import arc
from boss_kit import Icon
from boss_armour import frame, coat, trousers, shoes
from armour_land import M, GOLD, IVORY, WOOD, ROPE, IRON, tone, around, ruff, studs, rags
S, C = math.sin, math.cos
SNOW, RED, COAL = '8496b4 a8b8d2 c8d6e8 e4eef8 ffffff', '4a0e14 7c1a20 ab2c2c d14c3e ec7c62', '0c0c14 181a26 282c3c 3e4458 5c6480'
GLASS = '2c6a98 4a94c4 78bee4 aee2f8 e4faff'

def cuff(a, y, h, mat, **k): a.box('arm_{s}', [2.9, y, -3.1], [6.2, h, 6.2], mat, **k)
def sock(a, y, h, mat, **k): a.box('boot_{s}', [-1.2, y, -3.2], [6.3, h, 6.4], mat, **k)
def belt(a, mat, h=1.6, **k): a.box('waist', [-4.9, 11.6, -2.9], [9.8, h, 5.8], mat, **k)
def frill(a, bone, n, r, y, w, l, mat, tilt, off=0., zr=None, **k):
    for g, p in around(n, r, y, off, zr): a.lock(bone, p, w, l, mat, [tilt, math.degrees(g) + 180, 0], **k)
def pad(a, mat, w=6.8, h=4, y=24, **k): a.round(a.bar, 'arm_{s}', (6.2, y, 3.2), (6.2, y, -3.2), w, h, mat, 0, **k)
def hood(a, mat, w=11.6, h=7.6, y=30.4, **k): a.round(a.bar, 'head', (0, y, 5), (0, y, -5.4), w, h, mat, 0, **k)
def toes(a, mat, xs=(-.6, 1.9, 4.4), l=6.4, w=1.7, **k):
    for x in xs: a.bar('boot_{s}', (1.9, .8, -1), (1.9 + (x - 1.9) * .9, .5, -l), w, 1, mat, **k)
def flipper(a, mat, web, l=8):
    for i in (-1, 0, 1): a.box('boot_{s}', [.4, .1, -l], [3, .8, l - 1], web, [0, 13 * i, 0], (1.9, .5, -1)); a.bar('boot_{s}', (1.9, .8, -1), (1.9 - S(.24 * i) * l, .7, -C(.24 * i) * l), .9, .9, mat, t=.4)

# ---------------------------------------------------------------- Catfish: a hood that is mostly mouth
CAT = {'skin': M('161c12 28331c 3e4e2a 586c3a 788c50 a0b070 c8d09a', 'scale'), 'belly': M('6a5c3a 92804e b8a46a dcca90 f6ecc0', 'scale'), 'gum': M('5a1a26 8a2c3a b84a54 e07a78 f8b0a4'), 'whisker': M('2a2014 46361e 6a542e 967a48 c0a470', 'horn'), 'eye': M('6a3a04 b06c0c eab02c ffe070 fff8c0', 'eye'), 'float': M(RED), 'white': M(SNOW), 'rope': M(ROPE, 'horn'), 'fin': M('3a2a1a 5c4428 84643a ac8a54 d0b27c', 'web')}
def catfish():
    a = frame(CAT); hood(a, 'skin', 12.4, 7.4, 31); a.box('head', [-6.6, 27.6, -8.4], [13.2, 2, 6], 'gum', [-7, 0, 0], t=.3); a.box('head', [-6, 28, -7.8], [12, 1, 6], 'belly', [-7, 0, 0], t=-1.5)
    a.box('head', [-6.3, 23.2, -7.6], [12.6, 1.8, 5], 'gum', [10, 0, 0], t=.4); a.box('head', [5, 24, -5], [1.4, 4.4, 5], 'skin', both=True)
    for m in (1, -1):
        a.box('head', [m * 5 - 1.5, 32.4, -4.8], [3, 2.6, 2.6], 'eye', slit=0); a.box('head', [m * 5 - .6, 33, -5.1], [1.2, 1.4, .6], 'skin', t=-3)
        a.horn('head', arc((m * 5.8, 28.6, -7), (m * 1, .2, -.5), (m * .6, -1, .8), 6, 2), 1, .5, 'whisker'); a.horn('head', arc((m * 2.6, 23.6, -7.4), (m * .4, -1, -.2), (m * .5, -.6, .6), 4, 1.5), .8, .4, 'whisker')
    a.box('head', [-.4, 33.6, -2], [.8, 4.4, 8], 'fin', [-12, 0, 0], rays=5)
    a.box('body', [-3.4, 12.8, -3.9], [6.8, 9.6, 1.2], 'belly', t=.3)
    for y in (14.6, 17, 19.4): a.box('body', [-3.5, y, -4.1], [7, .6, .6], 'belly', t=-1.5)
    a.box('body', [-.4, 13, 2.6], [.8, 10, 4], 'fin', [8, 0, 0], rays=5); pad(a, 'skin', t=.2); a.box('arm_{s}', [8.6, 17, -2.6], [.7, 7, 6], 'fin', [0, 0, 34], (9, 24, 0), rays=4); cuff(a, 13.4, 1.6, 'rope')
    belt(a, 'rope'); a.bar('waist', (-3.8, 12, -3.2), (-4.4, 7.8, -4), .5, .5, 'rope'); a.box('waist', [-5.5, 6, -5.1], [2.2, 1.5, 2.2], 'white'); a.box('waist', [-5.5, 4.6, -5.1], [2.2, 1.5, 2.2], 'float'); frill(a, 'waist', 7, 4.5, 11.8, 3.8, 3.6, 'skin', -14, .3, 2.8)
    flipper(a, 'whisker', 'fin'); sock(a, 5, 1.6, 'skin', t=.5); return a
def catfish_hat():
    a = Icon(); k = tone(CAT, 'skin'); a.poly([(3, 14), (7, 6), (16, 3.6), (25, 6), (29, 14), (28, 18), (4, 18)], k, bulge=6, grain=1.4)
    a.ball(16, 20.6, 13, 5.6, tone(CAT, 'gum')); a.ball(16, 20.8, 10, 3, tone(CAT, 'gum'), t=-2.5, edge=0)
    for m in (-1, 1): a.ball(16 + m * 9.6, 9, 3, 2.8, tone(CAT, 'eye'), t=.6); a.ball(16 + m * 9.8, 9.2, 1, 1.4, k, t=-4, edge=0); a.limb([(16 + m * 10, 18), (16 + m * 15, 20), (16 + m * 14.4, 29)], [2.2, 1], tone(CAT, 'whisker')); a.limb([(16 + m * 4, 24.6), (16 + m * 6, 30)], [1.8, 1], tone(CAT, 'whisker'))
    return a

# ---------------------------------------------------------------- Jelly: a bell that shines, threads that sting
JEL = {'bell': M('2a1258 46208c 6c3ac0 9a62e4 c498f8 ead4ff'), 'rim': M('7a1c74 b03aa4 e068cc ff9ce4 ffd4f4', 'leaf'), 'thread': M('1c4a8c 2f78c0 54aae6 90d6fa d4f6ff', 'leaf'), 'spark': M('28a0d8 58d0f4 a0f0ff e8ffff', 'glow'), 'cloth': M('14183c 20285c 303c82 4858aa 6c80cc', 'fur'), 'gold': M(GOLD)}
def jelly():
    a = frame(JEL)
    for k, (y, r, h) in enumerate(((30, 6.6, 2.6), (32.4, 6, 2.4), (34.6, 4.6, 1.8), (36.2, 2.8, 1.2))):
        for q in range(2): a.box('head', [-r, y + .04 * q, -r], [2 * r, h, 2 * r], 'bell', [0, 45 * q, 0], (0, y, 0), t=.35 * k)
    frill(a, 'head', 12, 6.9, 30.6, 3.6, 2.4, 'rim', -18, .1, t=.3)
    for g, p in around(7, 6.3, 31.6, .4): a.box('head', [p[0] * 1.03 - .6, 31.2, p[2] * 1.03 - .6], [1.2, 1.2, 1.2], 'spark', [0, math.degrees(g), 0])
    for i in range(7): g = (i - 3) * .42; a.lock('head', (5.6 * S(g), 30, 5.6 * C(g)), 2.2, 9 + 2 * (i % 2), 'thread', [8, math.degrees(g), 0], t=.2)
    for g, p in around(9, 4.6, 24.6, .2, 3.3): a.lock('body', p, 3, 3.4, 'rim', [-34, math.degrees(g) + 180, 0])
    a.box('body', [-1.5, 17.6, -4], [3, 3, 1], 'gold', [0, 0, 45]); a.box('body', [-.8, 18.3, -4.5], [1.6, 1.6, .8], 'spark', [0, 0, 45])
    for m in (1, -1): a.bar('body', (m * 1.4, 20, -3.8), (m * 4, 23.6, -3.3), .8, .6, 'spark'); a.bar('body', (m * 1.4, 18, -3.8), (m * 4.2, 14, -3.3), .8, .6, 'spark')
    pad(a, 'bell', 7.2, 3.6, 24.6, t=.4)
    for z in (-2.6, 0, 2.6): a.lock('arm_{s}', (9.5, 23.4, z), 2.2, 6, 'thread', [0, 90, 0])
    cuff(a, 13.6, 1, 'spark'); cuff(a, 14.8, .8, 'gold'); belt(a, 'gold'); frill(a, 'waist', 9, 4.8, 12, 3.4, 8, 'thread', -12, .1, 3.1); frill(a, 'waist', 8, 5.1, 12.2, 3.6, 3, 'rim', -24, .3, 3.4, t=.3)
    sock(a, 6.2, 1, 'spark'); frill(a, 'boot_{s}', 0, 0, 0, 0, 0, 'thread', 0)
    for r in range(4): a.lock('boot_{s}', (1.9 + 3.3 * S(r * 1.57), 5.8, 3.3 * C(r * 1.57)), 5, 3.4, 'thread', [-12, r * 90 + 180, 0])
    return a
def jelly_hat():
    a = Icon()
    for i, x in enumerate((6, 10.6, 16, 21.4, 26)): a.limb([(x, 17), (x + (1 if i % 2 else -1), 23), (x, 30 - abs(x - 16) * .2)], [2.6, 1.2], tone(JEL, 'thread'), t=.2)
    a.poly([(2, 17), (4, 9), (10, 3.6), (16, 2), (22, 3.6), (28, 9), (30, 17), (16, 20)], tone(JEL, 'bell'), bulge=8, grain=.8); a.limb([(2.4, 17.4), (9, 19), (16, 19.8), (23, 19), (29.6, 17.4)], 3, tone(JEL, 'rim'))
    return a.dots([(10, 9), (11, 9), (17, 6), (22, 11), (22, 12), (15, 13), (7, 14)], tone(JEL, 'spark'), 3)

# ---------------------------------------------------------------- Boxer: every colour a mantis shrimp has, and gloves
BOX = {'shell': M('0c3a34 14584c 1e8068 34ac84 70d4a4 b8f0cc'), 'blue': M('14246a 2038a0 3460d4 5a92f0 9cc8ff'), 'orange': M('7a2c08 b84c10 ec7c20 ffb050 ffdc98'), 'glove': M('56081a 8c1226 c02434 e84c4c ff8c7c'), 'tape': M('8c8478 b4ac9c d8d2c2 f2eee4 ffffff', 'fur'), 'gold': M(GOLD), 'eye': M('5a2a80 9448c0 d47cf0 f6c0ff ffffff', 'eye')}
def boxer():
    a = frame(BOX); a.round(a.bar, 'head', (0, 31.4, 5), (0, 31.4, -5), 11, 5.6, 'shell', 0); a.box('head', [-5.5, 29.4, -5.6], [11, 2, 11], 'orange', t=.2); a.box('head', [4.6, 23.6, -3.4], [1.4, 6, 5], 'shell', both=True); a.box('head', [4.2, 23.4, -5.4], [1.6, 2, 2.4], 'orange', both=True)
    for m in (1, -1):
        a.bar('head', (m * 2.8, 33.4, -3.6), (m * 4.6, 36.4, -5), 1.2, 1.2, 'blue'); a.box('head', [m * 4.9 - 1.5, 36, -6.8], [3, 2.8, 3], 'eye', [0, 0, 12 * m]); a.horn('head', arc((m * 1.4, 33.4, -4.6), (m * .3, 1, -.8), (m * .9, .6, 1), 6, 1.7), .7, .4, 'orange')
        a.box('head', [m * 2.2 - 1.6, 29.8, -7], [3.2, 2.8, 1.2], 'blue', [0, 0, 14 * m], t=.3)
    for k in range(4): a.box('body', [-4.8 + .2 * k, 21 - 2.5 * k, -3.6], [9.6 - .4 * k, 2.4, 7.2], ('shell', 'blue')[k % 2], [0, 0, 0], t=.3)
    a.box('body', [-3.6, 11.8, -4.2], [7.2, 3.4, 1.4], 'gold', t=.3); a.box('body', [-1.5, 12, -4.9], [3, 3, 1], 'glove', [0, 0, 45]); pad(a, 'shell', 6.8, 3.6, t=.3); a.box('arm_{s}', [8.8, 20, -2], [.8, 4, 4], 'orange', [0, 0, 10])
    a.round(a.post, 'arm_{s}', (6, 16.4, 0), (6, 10.6, 0), 8, 8, 'glove', 0, t=.3); a.box('arm_{s}', [2, 12.4, -4.6], [3, 3.6, 3], 'glove', [0, 0, 12], t=.8); cuff(a, 16, 1.6, 'tape')
    belt(a, 'tape', 2); a.box('leg_{s}', [3.9, 5, -2.8], [.9, 7, 5.6], 'gold'); frill(a, 'waist', 8, 4.9, 12, 4.2, 5.4, 'blue', -12, .2, 3.2)
    for y in (2.4, 4.2, 6): a.box('boot_{s}', [.2, y, -3.7], [3.4, .7, .8], 'tape', [0, 0, 12])
    sock(a, 6.8, 1.4, 'tape'); a.box('boot_{s}', [-.9, 0, -3.8], [5.6, 1.2, 7], 'tape', t=-.3); return a
def boxer_hat():
    a = Icon(); k = tone(BOX, 'shell')
    for m in (-1, 1): a.limb([(16 + m * 5, 11), (16 + m * 10, 5)], 2.4, tone(BOX, 'blue')); a.ball(16 + m * 11, 4.6, 3.8, 3.6, tone(BOX, 'eye'), t=.2)
    a.poly([(3, 17), (6, 10), (16, 7), (26, 10), (29, 17), (27, 29), (21, 29), (22, 20), (10, 20), (11, 29), (5, 29)], k, bulge=5, grain=.9); a.limb([(4, 17), (16, 19), (28, 17)], 3, tone(BOX, 'orange')); a.limb([(16, 7.6), (16, 16)], 3, tone(BOX, 'blue'), t=.4)
    for m in (-1, 1): a.ball(16 + m * 9.4, 24, 2.6, 3, tone(BOX, 'glove'))
    return a

# ---------------------------------------------------------------- Yak: wool, a red scarf and horns of ice
YAK = {'wool': M('3a2e3c 584858 7a6878 9e8c9c c2b4c0 e6dce2', 'fur'), 'dark': M('1c1420 30243a 48384e 64506a', 'fur'), 'ice': M(GLASS, 'horn'), 'scarf': M(RED, 'fur'), 'skin': M('5a3e48 825c66 ac828a d4acb0 f2d6d6'), 'hoof': M(COAL, 'horn')}
def yak():
    a = frame(YAK); hood(a, 'wool', 12, 7.8, 31); frill(a, 'head', 11, 6, 31.4, 4, 5, 'wool', -8, 0, t=.3)
    for i in range(5): a.lock('head', (-4 + 2 * i, 34, -6), 3, 5 - abs(i - 2) * .6, 'dark', [-10, 0, 6 * (i - 2)], t=.3)
    for m in (1, -1): a.horn('head', arc((m * 5.4, 32.6, -.6), (m * 1, .1, -.2), (m * .1, 1, -.5), 6, 2), 2.8, .9, 'ice', t=.3)
    a.box('head', [-2.4, 34.4, -1], [4.8, 2.4, 4.8], 'wool', [0, 30, 0], t=.8)
    for k in range(2): a.box('body', [-5.4, 22.8 + k, -4.2], [10.8, 2, 8.4], 'scarf', [3 - 6 * k, 0, 4 - 8 * k], t=.3 * k)
    a.box('body', [1.2, 14.6, -4.6], [3.2, 8.6, 1], 'scarf', [0, 0, 6]); a.lock('body', (2.4, 14.8, -4.2), 3.4, 2, 'scarf', t=.6); frill(a, 'body', 8, 4.8, 21, 4, 7, 'wool', -10, .2, 3.4)
    a.leaves('arm_{s}', [2.8, 20.8, -4], [7.6, 5.4, 8], 'wool', [0, 0, -12], .2)
    for z, h in ((-2, 4), (.4, 6), (2.6, 3.4)): a.horn('arm_{s}', [(7, 24.4, z), (8.2, 24.4 + h * .6, z * 1.1), (8.8, 24.4 + h, z * 1.2)], 2, .7, 'ice', t=.3)
    cuff(a, 13.4, 2.4, 'dark'); belt(a, 'scarf'); frill(a, 'waist', 9, 4.9, 12, 4, 8.6, 'wool', -10, .2, 3.3); frill(a, 'waist', 8, 5.2, 12, 4, 4.4, 'dark', -16, 0, 3.5)
    for r in range(4): a.lock('boot_{s}', (1.9 + 3.3 * S(r * 1.57), 7.4, 3.3 * C(r * 1.57)), 6, 5, 'wool', [-10, r * 90 + 180, 0])
    a.box('boot_{s}', [-1, 0, -4.4], [2.7, 2.4, 3], 'hoof', [0, 6, 0]); a.box('boot_{s}', [2.1, 0, -4.4], [2.7, 2.4, 3], 'hoof', [0, -6, 0]); return a
def yak_hat():
    a = Icon()
    for m in (-1, 1): a.limb([(16 + m * 9, 13), (16 + m * 14, 11), (16 + m * 14, 3)], [5, 1.2], tone(YAK, 'ice'), t=.4)
    a.ball(16, 15, 11.6, 10, tone(YAK, 'wool'), grain=1.7)
    for x in (5, 9, 23, 27): a.limb([(x, 16), (x, 28 - abs(x - 16) * .2)], [4, 1.4], tone(YAK, 'wool'), t=.3)
    for x, l in ((9.6, 19), (13, 21), (16.4, 22), (20, 21), (23, 19)): a.limb([(16 + (x - 16) * .5, 8), (x, l)], [4, 1.2], tone(YAK, 'dark'), t=.7)
    return a

# ---------------------------------------------------------------- Shark: a jaw for a brim and a fin down the back
SHK = {'hide': M('122436 1e3a54 2e587a 467ca4 6ca4c8 a0cce6', 'scale'), 'belly': M('7488a0 9cb0c4 c4d4e0 e8f2f8', 'scale'), 'tooth': M(IVORY, 'horn'), 'gum': M('5a1a2a 8c3040 c05060 e88888'), 'eye': M('0a0a10 14141c 24242e ffffff', 'eye'), 'ice': M(GLASS), 'strap': M(WOOD)}
def shark():
    a = frame(SHK); hood(a, 'hide', 11.4, 7, 31.2); a.bar('head', (0, 31.8, -4), (0, 31, -10), 9, 4, 'hide', 0, t=.2); a.bar('head', (0, 31.8, -9), (0, 31.2, -12), 6, 2.8, 'hide', 0, t=.4); a.box('head', [-4.4, 28.8, -9.6], [8.8, 1, 5], 'gum')
    for i in range(7): x = -3.9 + i * 1.3; a.horn('head', [(x, 29, -9.2 + .25 * abs(i - 3)), (x, 27, -9.5 + .25 * abs(i - 3))], 1.3, .5, 'tooth')
    for m in (1, -1):
        a.box('head', [m * 4.6 - .5, 31.2, -7.4], [1, 1.5, 1.7], 'eye', slit=0); [a.horn('head', [(m * 4.6, 29, -7.4 + 1.8 * k), (m * 4.6, 27.2, -7.4 + 1.8 * k)], 1.2, .5, 'tooth') for k in range(3)]
        for k in range(3): a.box('head', [m * 5.8 - .2, 28.4, .2 + 1.5 * k], [.4, 3.4, .7], 'gum', [14, 0, 0], t=-1)
    a.horn('head', [(0, 33.6, .6), (0, 36.4, 2.2), (0, 38.6, 4.4)], 1.4, .6, 'hide', flat=3.4)
    for k, (y, l) in enumerate(((22, 7), (19, 5))): a.box('body', [-.6, y - 4, 2.6], [1.2, 5, l], 'hide', [-32, 0, 0], (0, y, 2.6), t=.3)
    a.box('body', [-3.4, 12.8, -3.8], [6.8, 10, 1], 'belly', t=.3); a.bar('body', (-4.4, 23.4, -3.9), (4.2, 14, -4.1), 1.5, .7, 'strap')
    for i in range(4): t = i / 3.4; a.horn('body', [(-3.4 + 6.6 * t, 22 - 7.4 * t, -4.3), (-3.8 + 6.6 * t, 20.2 - 7.4 * t, -4.6)], 1, .5, 'tooth')
    pad(a, 'hide', t=.2); a.box('arm_{s}', [8, 21, -2], [7, 1, 5], 'hide', [0, -24, -34], (8.4, 24, 0), t=.3); cuff(a, 13.4, 1.2, 'strap')
    belt(a, 'strap'); frill(a, 'waist', 7, 4.6, 12, 4, 5, 'hide', -14, .2, 2.9); a.horn('waist', [(0, 11, 3), (0, 7.4, 5.6), (0, 4.6, 8.6)], 3, 1.4, 'hide'); a.box('waist', [-.5, 3.4, 7.6], [1, 7, 3], 'hide', [-24, 0, 0], t=.4)
    a.box('boot_{s}', [4.4, 2, -1], [3, 1, 4], 'hide', [0, -20, 30], t=.3); sock(a, 5.6, 1.2, 'strap'); toes(a, 'tooth', l=5.2, w=1.2); return a
def shark_hat():
    a = Icon(); k = tone(SHK, 'hide'); a.poly([(15, 9), (19, 1), (22, 10)], k, bulge=2, t=.3); a.poly([(1, 17), (8, 10), (18, 7), (27, 10), (30, 18), (29, 28), (24, 29), (23, 21), (4, 21)], k, bulge=6, grain=1.1); a.limb([(3, 20.6), (22, 21)], 2.2, tone(SHK, 'gum'))
    for x in (4, 7.6, 11.2, 14.8, 18.4): a.poly([(x - 1.6, 21.4), (x + 1.6, 21.4), (x, 26)], tone(SHK, 'tooth'), bulge=1.3)
    a.ball(13, 14.4, 1.9, 1.9, tone(SHK, 'eye'), t=-1); a.dots([(12, 13)], tone(SHK, 'eye'), 3)
    for x in (24, 26.4): a.limb([(x, 13), (x - .6, 18)], 1, tone(SHK, 'gum'), t=-1, edge=0)
    return a

# ---------------------------------------------------------------- Emperor: a crown, a tuxedo and very short trousers
EMP = {'black': M(COAL, 'fur'), 'white': M(SNOW, 'fur'), 'yellow': M('8a4a08 c47c14 f4b030 ffdc74 fff4c0', 'fur'), 'gold': M(GOLD), 'orange': M('7a3208 b85a10 ee8c20 ffbc58'), 'gem': M('1a3c8c 2f6ad0 62a4f4 b4deff'), 'robe': M('3a0c2c 641648 942868 c04a88 e080b0', 'fur')}
def emperor():
    a = frame(EMP); hood(a, 'black', 11.2, 7, 30.6); a.box('head', [4.9, 26.4, -3.4], [1.1, 4.6, 5], 'yellow', both=True, t=.3); a.bar('head', (0, 30, -5), (0, 28.6, -8.6), 2.6, 1.6, 'orange')
    for r in range(2): a.box('head', [-4.2, 33.4 + .03 * r, -4.2], [8.4, 2, 8.4], 'gold', [0, 45 * r, 0], (0, 34, 0))
    for i in range(8): g = i * math.tau / 8; a.box('head', [5 * S(g) - .8, 35, 5 * C(g) - .5], [1.6, 2.6 + .8 * (i % 2), 1], 'gold', [0, math.degrees(g), 0], t=.5); a.box('head', [5.4 * S(g) - .5, 33.9, 5.4 * C(g) - .5], [1, 1, 1], 'gem' if i % 2 else 'robe', [0, math.degrees(g), 0], t=.5)
    a.box('body', [-3.2, 12.6, -3.9], [6.4, 10.6, 1.2], 'white', t=.4); a.box('body', [.4, 21.6, -4.9], [2.8, 2.2, 1.3], 'robe', [0, 0, 10], both=True, t=.4); a.box('body', [-.7, 21.9, -5.1], [1.4, 1.5, 1.2], 'gold')
    frill(a, 'body', 10, 5.2, 25.4, 4, 4, 'white', -40, .1, 3.9, t=.4); a.box('body', [-5.4, 6, 3.2], [10.8, 18, .8], 'robe', [9, 0, 0], (0, 24, 3.4), t=.2); a.box('body', [-5.7, 4.8, 3], [11.4, 2, 1.3], 'white', [9, 0, 0], (0, 24, 3.4))
    a.box('arm_{s}', [8.6, 11.4, -2.8], [1.3, 13, 5.6], 'black', [0, 0, 9], (9, 24, 0), t=.4); pad(a, 'black', 6.6, 3.2); cuff(a, 13, 1.2, 'gold'); belt(a, 'gold'); a.box('waist', [-1.3, 11, -3.6], [2.6, 2.6, 1], 'gem', [0, 0, 45]); frill(a, 'waist', 8, 4.8, 11.8, 4.2, 4, 'black', -18, .2, 3.2)
    for i in range(3): a.box('waist', [-1.6 + 1.1 * (i - 1), 6.6, 2.8], [2.4, 5, .8], 'black', [26, 0, 9 * (i - 1)], (0, 11.6, 3))
    toes(a, 'orange', l=6.8, w=2, t=.2); a.box('boot_{s}', [-.8, .1, -5.2], [5.4, .7, 4.4], 'orange', t=-.6); sock(a, 4.4, 2, 'white', t=.3); return a
def emperor_hat():
    a = Icon(); a.poly([(5, 29), (4, 18), (8, 11), (16, 9), (24, 11), (28, 18), (27, 29), (22, 29), (21, 21), (11, 21), (10, 29)], tone(EMP, 'black'), bulge=5, grain=1, t=.2)
    for m in (-1, 1): a.ball(16 + m * 9.4, 22, 2.4, 4, tone(EMP, 'yellow'))
    a.poly([(13.6, 18), (18.4, 18), (16, 24)], tone(EMP, 'orange'), bulge=2); a.poly([(6, 13), (5, 3), (9.6, 7.4), (12, 2), (16, 7), (20, 2), (22.4, 7.4), (27, 3), (26, 13), (16, 15)], tone(EMP, 'gold'), bulge=3, grain=.5)
    for x, k in ((10, 'robe'), (16, 'gem'), (22, 'robe')): a.ball(x, 11, 1.7, 1.7, tone(EMP, k), t=.7)
    return a

# ---------------------------------------------------------------- Captain: a big hat, and arms to spare
OCT = {'skin': M('3a0e2c 641a44 963062 c65482 ea88a8 ffc4d0', 'scale'), 'cup': M('8a5068 b87c90 e0acb8 fbdce0'), 'hat': M('0e1222 1a2038 2a3256 404c7a 5e6ea0', 'fur'), 'gold': M(GOLD), 'red': M(RED, 'fur'), 'shirt': M(SNOW, 'fur'), 'boot': M(WOOD)}
def arm(a, bone, p, s, e, n=5, step=2.2, w=2.4):
    pts = arc(p, s, e, n, step); a.horn(bone, pts, w, .9, 'skin')
    for q in pts[1:-1]: a.box(bone, [q[0] - .5, q[1] - w * .62, q[2] - .5], [1, .7, 1], 'cup')
def captain():
    a = frame(OCT)
    for k in range(3): a.box('head', [-3.4, 30.8, -10.4], [6.8, 4.4, 1.2], 'hat', [-20, 120 * k + 60, 0], (0, 31, 0), t=.3); a.box('head', [-7.2, 30.4 + .04 * k, -5.4], [14.4, 1.2, 10.8], 'hat', [0, 60 * k, 0], (0, 31, 0))
    a.round(a.post, 'head', (0, 35.6, 0), (0, 31, 0), 9.6, 9.6, 'hat', 0, t=.2); a.box('head', [-5.1, 31.6, -5.1], [10.2, 1.4, 10.2], 'gold')
    for m in (1, -1): a.box('head', [m * 3.6 - 3.2, 31.4, -7.6], [6.4, 4, 1], 'hat', [-14, 34 * m, 0], t=.4); a.box('head', [m * 3.6 - 3.2, 35, -7.9], [6.4, .9, 1.2], 'gold', [-14, 34 * m, 0])
    a.box('head', [-1.2, 32.4, -9], [2.4, 2.4, 1], 'shirt', t=.5); a.box('head', [-.9, 31.2, -8.9], [1.8, 1.4, .9], 'shirt')
    for m, s in ((1, .5), (-1, -.3), (1, -.9), (-1, 1)): arm(a, 'head', (m * 4, 30, 3.4 + s), (m * .6, -.9, .7), (m * .9, .5 * s, .6), 5, 1.9, 2)
    a.horn('head', arc((3.6, 34, -2), (.5, 1, .4), (.8, .1, 1), 4, 2), 2, .9, 'red', flat=.5)
    a.box('body', [-1.9, 13, -3.7], [3.8, 10.4, .8], 'shirt', t=.3); a.box('body', [1.8, 12.8, -3.9], [2.2, 11, .9], 'hat', [0, 0, 6], both=True, t=.8); frill(a, 'body', 4, 1, 23.4, 2.6, 4, 'shirt', -8, 0, 4.4, t=.6)
    for y in (15, 17.6, 20.2): a.box('body', [2.4, y, -4.3], [1.1, 1.1, .6], 'gold', both=True, t=.5)
    a.box('arm_{s}', [2.8, 23.8, -3.5], [7.2, 1.5, 7], 'gold', [0, 0, -8], t=.3)
    for z in (-2.8, -.9, 1, 2.9): a.lock('arm_{s}', (9.9, 23.4, z), 1.9, 2.8, 'gold', [0, 90, 0], t=.4)
    cuff(a, 13.2, 2.4, 'red'); cuff(a, 15.6, .6, 'gold'); belt(a, 'boot', 1.9); a.box('waist', [-1.5, 11.2, -3.6], [3, 2.7, 1], 'gold')
    for g, p in around(6, 4, 11.4, .5, 3): arm(a, 'waist', p, (S(g) * .5, -1, C(g) * .5), (S(g), .25, C(g)), 5, 2, 2.2)
    a.box('boot_{s}', [-.9, .1, -4.6], [5.6, 2.4, 3], 'boot', t=.3); a.box('boot_{s}', [.7, 1, -5], [2.4, 1.8, .7], 'gold'); sock(a, 6.4, 1.8, 'boot', t=.7); return a
def captain_hat():
    a = Icon()
    for m in (-1, 1): a.limb([(16 + m * 6, 21), (16 + m * 8, 27), (16 + m * 13, 29), (16 + m * 14, 24)], [4, 1.4], tone(OCT, 'skin')); a.limb([(16 + m * 2, 21), (16 + m * 3, 28), (16 + m * 6, 30.4)], [3.4, 1.4], tone(OCT, 'skin'), t=.3)
    a.limb([(22, 9), (26, 4), (30, 2.4)], [3, 1.2], tone(OCT, 'red'), t=.4); a.poly([(1, 18), (5, 10), (11, 9), (16, 2.6), (21, 9), (27, 10), (31, 18), (24, 22), (16, 23.4), (8, 22)], tone(OCT, 'hat'), bulge=5, grain=.9, t=.2); a.limb([(2, 18), (8, 20.8), (16, 22), (24, 20.8), (30, 18)], 2, tone(OCT, 'gold'))
    a.ball(16, 12.6, 3, 2.8, tone(OCT, 'shirt'), t=.4); a.poly([(14.4, 14), (17.6, 14), (17.4, 17), (14.6, 17)], tone(OCT, 'shirt'), bulge=1); return a.dots([(14, 12), (15, 12), (17, 12), (18, 12)], tone(OCT, 'hat'), 0)

# ---------------------------------------------------------------- Builder: a hard hat, a plaid shirt and a tail for patting mud
BLD = {'hat': M('7a5204 b07c0c e4ac1c ffd44c fff0a0'), 'fur': M('2a180e 46291a 6a4028 92603c b8865a dab086', 'fur'), 'plaid': M('4a0e10 7c1a1a ae2c26 d84c3a', 'fur'), 'dark': M('1c0a0c 30100f 4a1818 6a2420', 'fur'), 'tail': M('1c1614 322825 4c3e38 6c5a50 90796a', 'scale'), 'tooth': M(IVORY), 'leather': M(WOOD), 'steel': M(IRON), 'lamp': M('e8c040 ffe888 fffbd8', 'glow'), 'denim': M('18243e 263a60 385686 5078ac', 'fur')}
def builder():
    a = frame(BLD); a.box('head', [-5.9, 29.8, -6.8], [11.8, 1.1, 12.8], 'hat', t=-.2)
    for k, (r, y, h) in enumerate(((5.5, 30.6, 2.8), (4.7, 33.2, 1.5), (3.2, 34.6, .8))):
        for q in range(2): a.box('head', [-r, y + .03 * q, -r], [2 * r, h, 2 * r], 'hat', [0, 45 * q, 0] if k else [0, 0, 0], (0, y, 0), t=.3 * k)
    a.bar('head', (0, 34.8, 4.4), (0, 34.8, -5.4), 1.6, 1.6, 'hat', t=1); a.box('head', [-1.5, 31.4, -7], [3, 3, 1.8], 'steel'); a.box('head', [-1, 31.9, -7.4], [2, 2, .7], 'lamp')
    for m in (1, -1): a.box('head', [m * 5.6 - 1.2, 28.2, -1.4], [2.4, 2.8, 1.4], 'fur', [0, 0, -16 * m], t=.4)
    a.box('head', [-1.7, 23, -5.6], [1.6, 2.6, .7], 'tooth', t=.4); a.box('head', [.1, 23, -5.6], [1.6, 2.6, .7], 'tooth', t=.4)
    for m in (1, -1): a.box('body', [m * 2.9 - .9, 12.6, -3.7], [1.8, 11.4, .8], 'denim'); a.box('body', [m * 2.9 - .6, 18.4, -4.1], [1.2, 1.2, .6], 'steel', t=.6); a.box('body', [m * 2.9 - .9, 12.6, 2.9], [1.8, 11.4, .8], 'denim')
    a.box('body', [-3.6, 12.6, -3.9], [7.2, 5.6, .9], 'denim', t=.4); a.box('body', [-1.6, 14, -4.4], [3.2, 2.6, .7], 'denim', t=-.4); a.bar('body', (.8, 14.6, -4.6), (1.6, 19, -4.7), .7, .6, 'hat'); frill(a, 'body', 8, 4.8, 24.8, 3.4, 2.4, 'plaid', -44, 0, 3.4, t=.4)
    for y in (21, 18, 15): a.box('arm_{s}', [2.8, y, -3.2], [6.4, 1, 6.4], 'dark')
    cuff(a, 13.2, 2, 'plaid', t=.6); a.leaves('arm_{s}', [3, 22, -3.5], [6.8, 3.4, 7], 'fur', [0, 0, -10]); belt(a, 'leather', 2); a.box('waist', [-1.3, 11.4, -3.6], [2.6, 2.4, .9], 'steel')
    a.bar('waist', (5.2, 12.4, -.6), (5.6, 5.4, -1), .9, .9, 'leather', t=.8); a.box('waist', [3.8, 11.6, -1.9], [3.6, 2, 2], 'steel'); a.box('waist', [-7, 7.4, -2], [2, 4.4, 4], 'leather', t=.4)
    a.bar('waist', (0, 11.4, 2.8), (0, 9, 6), 3, 2.4, 'fur', 0); a.box('waist', [-3.4, 8.2, 5.4], [6.8, 1.3, 9.4], 'tail', [16, 0, 0], (0, 9, 5.4), t=.3); a.box('waist', [-2.4, 8.25, 14.2], [4.8, 1.2, 1.6], 'tail', [16, 0, 0], (0, 9, 5.4))
    a.box('boot_{s}', [-1, 0, -4.4], [5.8, 2.6, 7.4], 'leather', t=.4); a.box('boot_{s}', [-1.1, -.1, -4.6], [6, .8, 7.8], 'dark'); sock(a, 6, 1.6, 'fur', t=.4); return a
def builder_hat():
    a = Icon(); k = tone(BLD, 'hat'); a.poly([(4, 21), (5, 12), (10, 6), (16, 4), (22, 6), (27, 12), (28, 21)], k, bulge=8, t=.1); a.poly([(13.4, 4), (18.6, 4), (19.6, 20), (12.4, 20)], k, bulge=2, t=.7); a.limb([(1.6, 22), (9, 23.6), (16, 24), (23, 23.6), (30.4, 22)], 3.4, k, t=.1)
    a.ball(16, 14, 3.4, 3.4, tone(BLD, 'steel')); a.ball(16, 14, 2, 2, tone(BLD, 'lamp'), t=.5, edge=0)
    for x in (13.8, 18.2): a.poly([(x - 2, 25.6), (x + 2, 25.6), (x + 1.8, 31), (x - 1.8, 31)], tone(BLD, 'tooth'), bulge=1.4)
    return a

# ---------------------------------------------------------------- Snowman: whatever was lying around in the garden
SNO = {'snow': M(SNOW, 'fur'), 'hat': M(COAL, 'fur'), 'band': M(RED, 'fur'), 'carrot': M('7a2c08 b85010 f08020 ffac48 ffd488', 'horn'), 'coal': M('08080c 14141c 262632 444454'), 'green': M('123a26 1e5c38 2f8450 52ac70 88d09a', 'fur'), 'twig': M(WOOD, 'bark')}
def ball(a, bone, x, y, z, r, mat='snow', **k):
    for q in ((1, .72, .72), (.72, 1, .72), (.72, .72, 1)): a.box(bone, [x - r * q[0], y - r * q[1], z - r * q[2]], [2 * r * q[0], 2 * r * q[1], 2 * r * q[2]], mat, **k)
def snowman():
    a = frame(SNO)
    for q in range(2): a.box('head', [-6.6, 31 + .04 * q, -6.6], [13.2, 1, 13.2], 'hat', [-4, 45 * q, -6], (0, 31, 0)); a.box('head', [-4.4, 31.8, -4.4], [8.8, 6.4, 8.8], 'hat', [-4, 45 * q, -6], (0, 31, 0), t=.3)
    a.box('head', [-5.5, 32, -5.5], [11, 1.8, 11], 'band', [-4, 0, -6], (0, 31, 0)); a.leaves('head', [3.4, 32.6, -6.8], [3.4, 2.4, 1.8], 'green', [0, 0, 20]); a.box('head', [4, 33, -7.4], [1.3, 1.3, 1.2], 'band', t=1)
    a.horn('head', [(0, 27.6, -4.6), (.1, 27.4, -7), (.4, 27.1, -9.6)], 2, .8, 'carrot', t=.3)
    for i in range(5): g = (i - 2) * .36; a.box('head', [3.4 * S(g) - .5, 25.6 - 1.3 * C(g), -5.3], [1, 1, .7], 'coal')
    for k in range(2): a.box('body', [-5.2, 22.8 + k, -4], [10.4, 1.8, 8], ('green', 'band')[k], [3 - 6 * k, 0, 4 - 8 * k])
    a.box('body', [-4.4, 14.8, -4.5], [3, 8, 1], 'green', [0, 0, -6]); a.box('body', [-4.5, 17, -4.7], [3.1, 1.6, 1.2], 'band', [0, 0, -6])
    for y in (20, 17, 14): ball(a, 'body', .8, y, -4, 1, 'coal', t=.3)
    ball(a, 'arm_{s}', 6.4, 23.4, 0, 4.6, t=.2); a.horn('arm_{s}', arc((8.6, 25.4, 0), (.8, .8, 0), (.5, 1, .3), 3, 1.9), 1, .6, 'twig'); a.horn('arm_{s}', [(9.8, 27, 0), (11.6, 27.4, -.8), (12.6, 28.6, -1.2)], .7, .4, 'twig'); cuff(a, 13, 2.2, 'band'); cuff(a, 15.2, 1.1, 'snow', t=.6)
    belt(a, 'band'); frill(a, 'waist', 9, 5, 12.4, 4.2, 5.6, 'snow', -24, 0, 3.6, t=.3)
    for g, p in around(7, 5.2, 11.4, .2, 3.8): ball(a, 'waist', p[0], 11, p[2], 1.5, t=.4)
    ball(a, 'boot_{s}', 1.9, 2.4, -1, 3.6, t=.1); sock(a, 6, 1.6, 'green'); return a
def snowman_hat():
    a = Icon(); k = tone(SNO, 'hat'); a.poly([(7, 20), (6.4, 4), (16, 2.6), (24.6, 3), (25, 19)], k, bulge=5, grain=.8, t=.2); a.limb([(1.6, 22.4), (9, 21.4), (20, 20.6), (30.4, 18.4)], 3.4, k, t=.5); a.limb([(7.4, 17.4), (16, 17), (25, 15.6)], 3.2, tone(SNO, 'band'))
    a.ball(22, 14, 2.6, 2, tone(SNO, 'green'), turn=-30, t=.3); a.ball(25.4, 13, 2.4, 1.8, tone(SNO, 'green'), turn=30, t=.3); a.ball(23.6, 15.4, 1.3, 1.3, tone(SNO, 'band'), t=1)
    return a.poly([(6, 24), (10, 27.6), (21, 30), (10, 31), (5, 28)], tone(SNO, 'carrot'), bulge=2.4, t=.3, grain=.6)

# ---------------------------------------------------------------- Sleeper: pyjamas from the deep
DEEP = {'cloth': M('0c1030 161c4c 24306e 3a4c96 5c74be', 'fur'), 'star': M('8a7018 c8a830 f4dc60 fff6b0'), 'skin': M('100c1a 1c1830 2c284a 443e68 645c8a', 'scale'), 'tooth': M('8c98a8 b8c4d0 e0eaf0 ffffff', 'horn'), 'lamp': M('2cc8b0 70f4d0 c4fff0 ffffff', 'glow'), 'white': M(SNOW, 'fur'), 'eye': M('10806c 28c0a0 80f4d4 e0fff8', 'eye')}
def sleeper():
    a = frame(DEEP); a.box('head', [-5.5, 30, -5.5], [11, 2.4, 11], 'white', t=.3); pts = [(0, 32, 0, 5), (.4, 34.6, .6, 4.3), (1.4, 37, 1.8, 3.3), (3.4, 38.6, 3, 2.4), (6, 38.6, 3.8, 1.8), (8, 36.8, 3.8, 1.3)]
    for (x, y, z, r), (u, v, w, s) in zip(pts, pts[1:]): a.bar('head', (x, y, z), (u, v, w), 2 * r, 2 * r, 'cloth', .5, t=.2)
    ball(a, 'head', 8.6, 34.6, 3.8, 1.8, 'lamp'); a.bar('head', (8, 36.8, 3.8), (8.6, 35.6, 3.8), .7, .7, 'skin')
    for x, y, z in ((-2.6, 33.4, -4.6), (2.4, 34.6, -4), (4.9, 33.4, 1)): a.box('head', [x - .7, y - .7, z - .5], [1.4, 1.4, .9], 'star', [0, 0, 45])
    for g, p in around(11, 4.9, 23.6, .1, 3.7): a.horn('body', [(p[0], 23.6, p[2]), (p[0] * 1.24, 25, p[2] * 1.3), (p[0] * 1.3, 27, p[2] * 1.38)], 1.2, .5, 'tooth')
    a.box('body', [-5.2, 22.4, -3.9], [10.4, 2, 7.8], 'skin', t=.4)
    for m in (1, -1): a.box('body', [m * 2 - 1.2, 15, -3.8], [2.4, 2.2, .9], 'eye', [0, 0, -12 * m], slit=0)
    for i in range(6): a.horn('body', [(-2.8 + i * 1.1, 13.6, -3.7), (-2.8 + i * 1.1, 12.3, -4)], .9, .5, 'tooth')
    pad(a, 'skin', 6.8, 3.4); a.horn('arm_{s}', arc((6.4, 25.4, 1), (.2, 1, .2), (1, .3, -.2), 4, 1.7), .8, .5, 'skin', t=.5); ball(a, 'arm_{s}', 10, 28.6, .6, 1.1, 'lamp'); cuff(a, 13, 2, 'white', t=.3)
    belt(a, 'white'); a.bar('waist', (1, 12, -3.4), (2.2, 7, -3.8), .8, .6, 'white'); a.bar('waist', (-.6, 12, -3.4), (-1.4, 8, -3.8), .8, .6, 'white')
    for x, y in ((2.4, 9), (1, 5.6), (3.4, 4.4)): a.box('leg_{s}', [x - .6, y - .6, -3.1], [1.2, 1.2, .6], 'star', [0, 0, 45])
    a.round(a.bar, 'boot_{s}', (1.9, 1.8, 2.6), (1.9, 1.5, -5), 6.2, 3.4, 'skin', 0, t=.3)
    for x in (.2, 3.6): a.box('boot_{s}', [x - .6, 2.4, -5.3], [1.2, 1.2, .8], 'eye', slit=0)
    for x in (.4, 1.9, 3.4): a.horn('boot_{s}', [(x, 1.4, -5.2), (x, .2, -5.5)], .8, .4, 'tooth')
    a.horn('boot_{s}', [(1.9, 3, -3), (1.9, 5, -4.4), (1.9, 5, -6)], .6, .4, 'skin'); a.box('boot_{s}', [1.3, 4, -7.2], [1.2, 1.2, 1.2], 'lamp'); sock(a, 4.6, 1.4, 'white'); return a
def sleeper_hat():
    a = Icon(); a.poly([(4, 23), (7, 12), (13, 4.6), (21, 3), (28, 8), (29, 15), (25.6, 15), (23, 10.4), (22.6, 15), (26, 23)], tone(DEEP, 'cloth'), bulge=5, grain=.9, t=.2); a.limb([(3.6, 25), (15, 26.6), (26.4, 25)], 5, tone(DEEP, 'white'), t=.2); a.ball(27.2, 18.6, 3.6, 3.6, tone(DEEP, 'lamp'), t=.2)
    for x, y in ((11, 15), (17, 9), (19, 18)): a.ball(x, y, 1.7, 1.7, tone(DEEP, 'star'), t=.4)
    return a

# ---------------------------------------------------------------- Puffer: round, yellow, do not hug
PUF = {'skin': M('5e3408 92560e c98218 f2b234 ffd86c fff2b4', 'scale'), 'spot': M('0e3c44 185c60 288480 50aca0'), 'belly': M('9a8c74 c4b89c e6dec6 fffbee', 'scale'), 'spine': M('4a1420 7c2434 b04450 dc7c78 ffbcae', 'horn'), 'eye': M('08384c 127494 38b4d4 a0ecff ffffff', 'eye'), 'fin': M('7a2c10 b04c18 e07c2c ffb45c', 'web')}
def puffer():
    a = frame(PUF); ball(a, 'head', 0, 31.6, 0, 7, 'skin'); a.box('head', [-5.6, 27.6, -5.6], [11.2, 1.4, 11.2], 'belly')
    for m in (1, -1): a.box('head', [m * 3.8 - 1.6, 30.6, -7.1], [3.2, 3.2, 1.2], 'belly'); a.box('head', [m * 3.8 - 1.1, 31, -7.5], [2.2, 2.2, .8], 'eye', slit=0); a.box('head', [m * 6.6 - .3, 28.6, -.6], [.6, 4.6, 5.4], 'fin', [0, 34 * m, 0], rays=4)
    def spikes(bone, x, y, z, r, rows, l=2.6):
        for e, n, off in rows:
            for i in range(n): g = i * math.tau / n + off; d = (C(e) * S(g), S(e), C(e) * C(g)); a.horn(bone, [(x + d[0] * r, y + d[1] * r, z + d[2] * r), (x + d[0] * (r + l * .5), y + d[1] * (r + l * .5), z + d[2] * (r + l * .5)), (x + d[0] * (r + l), y + d[1] * (r + l), z + d[2] * (r + l))], 1.2, .5, 'spine')
    spikes('head', 0, 31.6, 0, 6, ((.25, 9, .35), (.8, 6, 0), (1.5, 1, 0)))
    for x, y, z in ((-3, 36.6, -2), (3.4, 36.2, 1.6), (0, 37, 3)): a.box('head', [x - 1.2, y, z - 1.2], [2.4, 1.6, 2.4], 'spot')
    ball(a, 'body', 0, 17, -1.6, 5, 'belly', t=.1); a.box('body', [-4.6, 21, 2.4], [9.2, 3, 1.4], 'skin'); spikes('body', 0, 18, 0, 3.4, ((.5, 3, -math.pi / 7),), 3)
    for y in (21, 17.6, 14.2): a.horn('body', [(0, y, 3), (0, y + .6, 4.6), (0, y + 1.6, 6)], 1.4, .5, 'spine')
    ball(a, 'arm_{s}', 6.2, 23.4, 0, 4.4, 'skin', t=.1); spikes('arm_{s}', 6.2, 23.4, 0, 3.6, ((.2, 5, .3), (.9, 4, .6))); cuff(a, 13.4, 1.6, 'belly'); belt(a, 'belly'); frill(a, 'waist', 8, 5, 12, 4.2, 4.6, 'skin', -22, .2, 3.4, t=.2)
    for g, p in around(6, 5.2, 10.4, .5, 3.6): a.horn('waist', [p, (p[0] * 1.25, 10.8, p[2] * 1.25), (p[0] * 1.45, 11.6, p[2] * 1.45)], 1.1, .5, 'spine')
    ball(a, 'boot_{s}', 1.9, 2.6, -.8, 3.7, 'skin'); spikes('boot_{s}', 1.9, 2.6, -.8, 3, ((.4, 5, math.pi),), 2); sock(a, 6, 1.4, 'belly'); return a
def puffer_hat():
    a = Icon()
    for i in range(11): g = math.pi * (i / 10) ; a.limb([(16 + 9 * C(g), 17 - 9 * S(g)), (16 + 15 * C(g), 17 - 14.6 * S(g))], [3, .8], tone(PUF, 'spine'), t=.2)
    a.ball(16, 18, 11.6, 10.6, tone(PUF, 'skin'), grain=1); a.ball(16, 25, 9.4, 4.4, tone(PUF, 'belly'))
    for m in (-1, 1): a.ball(16 + m * 6, 16, 3.4, 3.4, tone(PUF, 'belly'), t=.6); a.ball(16 + m * 6, 16.2, 2.1, 2.1, tone(PUF, 'eye')); a.dots([(15 + m * 6, 15)], tone(PUF, 'eye'), 4)
    for x, y in ((16, 10), (11.6, 11.4), (21, 11)): a.ball(x, y, 1.5, 1.2, tone(PUF, 'spot'), edge=0)
    return a

# ---------------------------------------------------------------- Island: a holiday on your head
ISL = {'sand': M('7a5a2c a88444 d2ae68 f0d494 fff0c4', 'fur'), 'sea': M('0e4a7c 1874b0 30a8dc 78dcf4 d0fbff'), 'trunk': M(WOOD, 'bark'), 'leaf': M('0e3c1c 18602c 288c3c 4cb850 8ce078', 'leaf'), 'skin': M('0c3c34 145c4c 228468 44ac88 84d0ac', 'scale'), 'shell': M('2a180c 482c14 704a22 9c6e36 c89a56 ecca88', 'scale'), 'nut': M('1c0e08 341c10 543020 7a4a32'), 'flower': M('8c1a44 cc3464 ff6c8c ffb4c0', 'leaf'), 'rope': M(ROPE, 'horn')}
def island():
    a = frame(ISL)
    for q in range(2): a.box('head', [-6.4, 31 + .04 * q, -6.4], [12.8, 1.4, 12.8], 'sea', [0, 45 * q, 0], (0, 31, 0)); a.box('head', [-5.2, 32.2 + .04 * q, -5.2], [10.4, 1.4, 10.4], 'sand', [0, 45 * q, 0], (0, 31, 0)); a.box('head', [-3.2, 33.4 + .04 * q, -3.2], [6.4, 1, 6.4], 'sand', [0, 45 * q, 0], (0, 31, 0), t=.5)
    trunk = [(.8, 34, .6), (1, 36.6, 1), (.6, 39, .9), (-.4, 41.2, .2)]; a.horn('head', trunk, 1.9, 1.4, 'trunk')
    for i in range(7): g = i * math.tau / 7; out = lambda r, y: (-.4 + r * S(g), y, .2 + r * C(g)); a.bar('head', out(.3, 41.4), out(3.6, 42.2), 2, .6, 'leaf', t=.5); a.bar('head', out(3.4, 42.2), out(6.4, 40), 1.9, .6, 'leaf'); a.bar('head', out(6.2, 40.2), out(7.2, 37.8), 1.2, .5, 'leaf', t=-.3)
    for x, z in ((-1.6, -.8), (.7, -1)): a.box('head', [x - .8, 39.6, z - .8], [1.6, 1.6, 1.6], 'nut', t=.5)
    a.box('head', [-3.6, 34.2, -3], [1.8, 1.1, 1.4], 'flower')
    a.round(a.bar, 'body', (0, 24, 4.4), (0, 12.4, 4.4), 10.4, 5, 'shell', 0); a.box('body', [-5.9, 11.6, 2.9], [11.8, 13.2, 1], 'skin', t=.4)
    for x, y in ((0, 18), (-3, 21.4), (3, 21.4), (-3, 14.6), (3, 14.6)): a.box('body', [x - 1.2, y - 1.2, 6.4], [2.4, 2.4, .9], 'shell', [0, 0, 45], t=.9)
    for i in range(9): g = (i - 4) * .42; a.box('body', [4.6 * S(g) - 1.1, 23.2 - 2.6 * C(g), -4.2 - .2 * (i % 2)], [2.2, 2.2, 1.2], 'flower', [0, 0, 25 * i], t=.5 * (i % 2))
    a.round(a.bar, 'arm_{s}', (6.2, 24, 3.2), (6.2, 24, -3.2), 7, 3.8, 'skin', 0); a.box('arm_{s}', [8.8, 14.6, -2], [1, 9, 4.6], 'skin', [0, 0, 14], (9, 23.6, 0), t=.3); cuff(a, 13.2, 1.2, 'rope')
    belt(a, 'rope'); frill(a, 'waist', 11, 4.9, 12, 3, 8, 'leaf', -13, 0, 3.3, t=.1); frill(a, 'waist', 9, 5.1, 12.2, 3, 5, 'sand', -18, .3, 3.5)
    flipper(a, 'skin', 'skin', 7); sock(a, 4.6, 1.2, 'rope'); return a
def island_hat():
    a = Icon(); a.limb([(16, 21), (18, 14), (16, 8)], [3, 2.2], tone(ISL, 'trunk'))
    for p in (((16, 8), (9, 4), (3.4, 8.6)), ((16, 8), (23, 3.6), (28.8, 7)), ((16, 8), (10, 9.6), (7.6, 15)), ((16, 8), (22, 9), (26, 14)), ((16, 8), (15, 3), (18, 1))): a.limb(list(p), [3.4, 1.2], tone(ISL, 'leaf'), t=.2, grain=1.2)
    for x, y in ((14, 10.6), (18, 10.8)): a.ball(x, y, 1.8, 1.8, tone(ISL, 'nut'), t=.6)
    a.ball(16, 25.4, 15, 5, tone(ISL, 'sea')); a.ball(16, 23, 11, 4.4, tone(ISL, 'sand'), grain=.8); return a.dots([(8, 22), (9, 23), (23, 22)], tone(ISL, 'flower'), 2)

# ---------------------------------------------------------------- Knight: most of a suit of armour
KNI = {'steel': M(IRON), 'gold': M(GOLD), 'plume': M('0e2468 1a3c9c 2c62d0 5494f4 a0ccff', 'fur'), 'hide': M('2c1a18 4a2e28 6c463c 90645a b48a7c', 'fur'), 'tusk': M(IVORY, 'horn'), 'dark': M(COAL), 'white': M(SNOW, 'fur')}
def knight():
    a = frame(KNI); a.round(a.post, 'head', (0, 34.4, 0), (0, 25.4, 0), 11, 11, 'steel', 0); a.box('head', [-3.6, 34.2, -3.6], [7.2, 1.2, 7.2], 'steel', t=.6); a.box('head', [-5.8, 30, -5.8], [11.6, 1, 11.6], 'gold')
    a.box('head', [-4.6, 28.2, -6.2], [9.2, 1.4, .7], 'dark', t=-1); a.bar('head', (0, 28.2, -5), (0, 26, -8.4), 6, 4.4, 'steel', 0, t=.3)
    for x in (-1.6, 0, 1.6): a.box('head', [x - .3, 25, -8.9], [.6, 2, .6], 'dark')
    for m in (1, -1): a.horn('head', [(m * 2.4, 25.4, -7), (m * 2.8, 22.6, -8), (m * 2.6, 20, -7.8)], 1.5, .7, 'tusk'); a.box('head', [m * 5.8 - .8, 29.4, -1.2], [1.6, 2.4, 2.4], 'gold', t=.4)
    for i in range(7): a.horn('head', arc((0, 35 - .25 * i * i * .5, -3.6 + 1.5 * i), (0, 1, .3), (0, .1, 1), 3, 1.9), 2, 1, 'plume', flat=1.4, t=.15 * (i % 3))
    a.round(a.post, 'body', (0, 23.6, -.4), (0, 14, -.4), 10.6, 8, 'steel', 0, t=.1); a.box('body', [-.6, 14, -4.9], [1.2, 9.4, .8], 'gold'); a.box('body', [-3.6, 18.6, -4.8], [7.2, 1.2, .7], 'gold'); a.box('body', [-5.4, 23, -4], [10.8, 1.6, 8], 'gold', t=.2)
    a.box('body', [-4.6, 7.4, 3.8], [9.2, 16.6, .7], 'plume', [8, 0, 0], (0, 24, 4))
    for k in range(3): a.box('arm_{s}', [2.9 + .3 * k, 23.2 - 1.9 * k, -4.1 + .25 * k], [7.4 - .3 * k, 2.3, 8.2 - .5 * k], 'steel', [0, 0, -12 + 3 * k], t=.3)
    a.box('arm_{s}', [9.2, 24, -3.4], [1, 2.8, 6.8], 'gold', [0, 0, -8]); cuff(a, 12.6, 3.6, 'steel'); cuff(a, 16, .8, 'gold'); belt(a, 'gold')
    for m in (1, -1): [a.box('waist', [m * 2.6 - 2.2, 9 - 2.2 * k, -3.6 - .2 * k], [4.4, 2.6, 1], 'steel', [-5, 0, 3 * m], t=.3 - .2 * k) for k in range(2)]
    frill(a, 'waist', 8, 4.7, 11.8, 4, 5.4, 'hide', -12, .2, 3); a.box('waist', [-1.8, 4.6, -4.4], [3.6, 7.4, .7], 'plume'); a.box('waist', [-.9, 7.4, -4.8], [1.8, 1.8, .6], 'white', [0, 0, 45]); a.box('leg_{s}', [-.2, 4.6, -3.4], [4.2, 2.8, 1.4], 'steel', t=.6)
    for k in range(3): a.box('boot_{s}', [-.9 + .25 * k, 0, -3.6 - 1.2 * k], [5.6 - .5 * k, 2.8 - .6 * k, 2], 'steel', t=.3 * k)
    sock(a, 6, 1, 'gold'); a.horn('boot_{s}', [(1.9, 2.6, 3), (1.9, 2.8, 4.4), (1.9, 3.4, 5.4)], .9, .5, 'gold'); return a
def knight_hat():
    a = Icon()
    for x, y in ((13, 1.6), (18, .8), (23, 2), (27.4, 5.6), (29.6, 11)): a.limb([(16, 7), (x * .7 + 4.8, y + 2), (x, y + 1)], [4, 1.8], tone(KNI, 'plume'), t=.3, grain=.8)
    k = tone(KNI, 'steel'); a.poly([(4, 15), (7, 8), (15, 5), (23, 8), (26, 15), (25.6, 26), (20, 30), (10, 30), (4.4, 26)], k, bulge=6); a.limb([(4.4, 13.6), (15, 15), (25.6, 13.6)], 2, tone(KNI, 'gold')); a.limb([(6.6, 18), (15, 19), (23.4, 18)], 2, tone(KNI, 'dark'), edge=0); a.poly([(9, 20.6), (21, 20.6), (18, 29), (12, 29)], k, bulge=3, t=.5)
    for x in (12.4, 15, 17.6): a.limb([(x, 23), (x, 26)], 1, tone(KNI, 'dark'), edge=0)
    for m in (-1, 1): a.limb([(15 + m * 5, 25), (15 + m * 6, 31.4)], [2.6, 1], tone(KNI, 'tusk'), t=.4)
    return a

# ---------------------------------------------------------------- Chef: one tall hat, one claw too many
CHE = {'white': M('7c8090 a4a8b6 c8ccd6 e8eaf0 ffffff', 'fur'), 'shell': M('42080c 741218 a82220 d8442c f67848 ffb488'), 'scarf': M('103c6c 1c64a4 3c94d4 84c8f4', 'fur'), 'gold': M(GOLD), 'steel': M(IRON), 'wood': M(WOOD, 'bark'), 'dark': M(COAL, 'fur'), 'feel': M('5a1410 942818 d05030 ff9460', 'horn')}
def chef():
    a = frame(CHE)
    for q in range(2): a.box('head', [-4.9, 30.6, -4.9], [9.8, 5, 9.8], 'white', [0, 45 * q, 0], (0, 31, 0))
    for g, p in around(6, 3.4, 37.6, .2): ball(a, 'head', p[0], 37.4, p[2], 3.4, 'white', t=.2)
    ball(a, 'head', 0, 39.6, 0, 3.6, 'white', t=.6); a.box('head', [-5.5, 30.2, -5.5], [11, 1.4, 11], 'shell', t=.2)
    for m in (1, -1): a.horn('head', arc((m * 2.6, 30.8, -5.4), (m * .5, 1, -1), (m * .9, .2, 1), 8, 2), .8, .4, 'feel')
    for m in (1, -1): a.horn('head', arc((m * .8, 25.6, -5.2), (m * 1, -.1, -.4), (m * .6, 1, 0), 4, 1.1), .9, .4, 'shell')
    a.box('body', [-4.6, 22.8, -3.8], [9.2, 1.8, 7.6], 'scarf', [3, 0, 0]); a.box('body', [-.2, 19.8, -4.7], [2, 3.4, .8], 'scarf', [0, 0, 16], t=.4); a.box('body', [-1.8, 20.4, -4.6], [2, 2.8, .8], 'scarf', [0, 0, -18])
    a.box('body', [-3.8, 12.6, -3.8], [7.6, 9, .8], 'white', t=.5)
    for y in (14, 16.4, 18.8): a.box('body', [1.7, y, -4.3], [1.1, 1.1, .7], 'gold', both=True, t=.4)
    for k in range(4): a.box('body', [-4.4 + .3 * k, 20.8 - 2.5 * k, 2.6 + .1 * k], [8.8 - .6 * k, 2.4, 1.9], 'shell', [-8, 0, 0], t=.3)
    a.round(a.bar, 'arm_{s}', (6.2, 24, 3.2), (6.2, 24, -3.2), 7, 3.6, 'shell', 0, t=.3)
    a.round(a.post, 'arm_l', (6, 15.4, 0), (6, 9.6, -.4), 7.4, 7, 'shell', 0, t=.2); a.horn('arm_l', [(7.8, 10.4, -1), (8.6, 7.4, -1.6), (7, 4.6, -1.8)], 3, 1.1, 'shell', t=.5); a.horn('arm_l', [(4.2, 10.4, -1), (3.4, 8, -1.6), (4.8, 5.4, -1.8)], 2.4, 1, 'shell')
    a.box('arm_r', [-9.1, 13.2, -3.1], [6.2, 2, 6.2], 'white', t=.5)
    belt(a, 'dark'); a.box('waist', [-4.4, 2.6, -3.9], [8.8, 9.6, .8], 'white', [-5, 0, 0], (0, 12, -3.4), t=.2); a.box('waist', [-2, 5, -4.7], [4, 3.2, .8], 'white', [-5, 0, 0], t=-.5); a.bar('waist', (4.9, 12.4, 0), (5.6, 5, .6), .8, .8, 'wood'); a.box('waist', [4.4, 3, -.8], [2.4, 2.4, 2.6], 'steel')
    for k in range(3): a.box('waist', [-3 + .3 * k, 9.4 - 2 * k, 2.6 + 1.4 * k], [6 - .6 * k, 2.4, 2], 'shell', [26, 0, 0], t=.3)
    for i in (-1, 0, 1): a.box('waist', [-1.4 + 1.8 * i, 1.2, 6.2], [2.6, 3.6, .8], 'shell', [30, 0, 18 * i], (0, 5, 6.2), t=.5)
    for k in range(3): a.box('boot_{s}', [-1.1 + .2 * k, 4.4 - 1.9 * k, -3.3 - .7 * k], [6 - .4 * k, 2.2, 6.4 + .3 * k], 'shell', t=.3)
    return a
def chef_hat():
    a = Icon(); k = tone(CHE, 'white')
    for m in (-1, 1): a.limb([(16 + m * 6, 24), (16 + m * 13, 20), (16 + m * 14.6, 28)], [1.8, .8], tone(CHE, 'feel'))
    for x, y, r in ((8, 10, 6), (24, 10, 6), (16, 6.6, 6.6), (12, 11, 5), (20, 11, 5)): a.ball(x, y, r, r - .6, k, t=.1)
    a.poly([(8, 12), (24, 12), (23.4, 25), (8.6, 25)], k, bulge=5, t=.1)
    for x in (12, 16, 20): a.limb([(x, 14), (x, 22)], 1, k, t=-1.4, edge=0)
    return a.limb([(7.4, 26), (16, 27.6), (24.6, 26)], 4, tone(CHE, 'shell'))

# ---------------------------------------------------------------- Ballerina: a tiara, a tutu and somebody else's wings
BAL = {'down': M('7c88a8 a4b0cc c8d2e6 e8eef8 ffffff', 'fur'), 'pink': M('7c2858 b0487c dc78a4 f8acc8 ffe0ec', 'fur'), 'tulle': M('b0689c d894bc f4bcd8 ffe0ee ffffff', 'leaf'), 'silver': M('5c6478 8c96aa bcc6d6 e6ecf4 ffffff'), 'gem': M('2054a8 4890e0 90ccff e8f8ff', 'glow'), 'beak': M('6a2c08 a85410 e88820 ffbc60', 'horn'), 'dark': M(COAL)}
def ballerina():
    a = frame(BAL); a.box('head', [-5.3, 30.4, -5.3], [10.6, 1.2, 10.6], 'silver')
    for i, h in enumerate((2, 3.2, 5.2, 3.2, 2)): x = (i - 2) * 2; a.horn('head', [(x, 31.4, -5), (x * 1.06, 31.4 + h * .6, -5.3), (x * 1.1, 31.4 + h, -5.2)], 1.3, .6, 'silver', t=.3); a.box('head', [x * 1.1 - .6, 31.2 + h, -5.7], [1.2, 1.2, 1.1], 'gem', [0, 0, 45])
    for m in (1, -1): [a.box('head', [m * 5.5 - .3, 28.4 - .3 * k, -1 + 1.6 * k], [.7, 2.4, 6.4 - k], 'down', [24 + 13 * k, 7 * m, 0], t=.3 * k) for k in range(3)]
    ball(a, 'head', 0, 33.2, 3.6, 2.8, 'down'); a.box('head', [-2.4, 31.2, 2.2], [4.8, 1, 4.8], 'pink', t=.3)
    a.box('body', [-4.7, 13, -3.5], [9.4, 9, 7], 'pink', t=.1)
    for y in (14.6, 16.6, 18.6): a.bar('body', (-1.4, y, -3.8), (1.4, y + 1.4, -3.8), .6, .5, 'silver'); a.bar('body', (1.4, y, -3.9), (-1.4, y + 1.4, -3.9), .6, .5, 'silver')
    frill(a, 'body', 10, 4.9, 23.4, 3.4, 3.4, 'down', -36, .1, 3.7, t=.3); a.box('body', [-.8, 20.8, -4.4], [1.6, 1.6, .9], 'gem', [0, 0, 45])
    for s in (1, -1):
        for k in range(6): a.box('body', [-.4, 9 + 1.5 * k, 3.4], [.7, 2.6, 12 - 1.1 * k], 'down', [34 - 15 * k, 34 * s, 0], (1.6 * s, 20, 3.4), t=.25 * (k % 2))
    a.leaves('arm_{s}', [3, 21.6, -3.6], [7, 4.4, 7.2], 'tulle', [0, 0, -12], .4)
    for y in (18.6, 16.6, 14.6): a.box('arm_{s}', [2.8, y, -3.2], [6.4, .7, 6.4], 'pink', [0, 0, 8], t=.4)
    belt(a, 'pink'); n = 14
    for k, (r, y) in enumerate(((10.4, 11.2), (9, 12.2), (7.4, 13))):
        for i in range(n): g = (i + .5 * k) * math.tau / n; a.bar('waist', (3 * S(g), y, 2.4 * C(g)), (r * S(g), y - 1.2, r * .9 * C(g)), 4.4, .4, 'tulle', t=.3 * k)
    a.box('waist', [-3.4, 12, 3], [3.2, 2.4, 1.2], 'pink', [0, 0, 18], both=True, t=.5)
    for y in (7.6, 5.6, 3.6): a.box('boot_{s}', [-1.1, y, -3.1], [6, .8, 6.2], 'pink', [0, 0, 14 if y != 5.6 else -14], t=.4)
    a.bar('boot_{s}', (1.9, 1.3, 2.4), (1.9, .9, -4.8), 4.6, 2.4, 'pink', t=.3); a.box('boot_{s}', [1, 1.8, -5.3], [1.8, 1.4, 1], 'silver'); return a
def ballerina_hat():
    a = Icon()
    for m in (-1, 1):
        for y, l in ((16, 20), (19, 24), (22, 28)): a.limb([(16 + m * 9, y), (16 + m * 13, y + 1), (16 + m * 14.6, l)], [3.6, 1.2], tone(BAL, 'down'), t=.2)
    k = tone(BAL, 'silver'); a.poly([(4, 24), (5, 13), (9.6, 17), (11, 8), (14, 14), (16, 3), (18, 14), (21, 8), (22.4, 17), (27, 13), (28, 24), (16, 27)], k, bulge=3, t=.2); a.limb([(4, 24.4), (16, 27), (28, 24.4)], 3, k, t=.5)
    for x, y, r in ((5, 11.6, 1.5), (11, 6.8, 1.7), (16, 3, 2.2), (21, 6.8, 1.7), (27, 11.6, 1.5), (16, 19.6, 2.6)): a.ball(x, y, r, r, tone(BAL, 'gem'), t=.5)
    for x in (10, 22): a.ball(x, 21, 1.6, 1.6, tone(BAL, 'pink'), t=.6)
    return a

# ---------------------------------------------------------------- Lighthouse: the lamp is on your head, so somebody is home
BEA = {'white': M('7c8494 a4acb8 ccd2d8 eceef0 ffffff'), 'red': M(RED), 'rock': M('1c2428 343e44 56626a 7c8a90 a8b4b6'), 'weed': M('0c2c1c 18502c 2c7c40 54a85c 94d488', 'leaf'), 'iron': M(COAL), 'lamp': M('e08c10 ffc038 fff0a0 ffffff', 'glow'), 'brass': M(GOLD), 'barn': M('7c7868 a8a48c d0ccb4 f4f0dc')}
def round8(a, bone, y, h, w, mat, cz=0, **k):
    for i in range(4): d = w * .414; e = i * .04; a.box(bone, [-w / 2, y - e, cz - d / 2], [w, h + 2 * e, d], mat, [0, 45 * i, 0], [0, y, cz], **k)
def keeper():
    a = frame(BEA); round8(a, 'head', 29.4, 2.6, 11.4, 'white'); round8(a, 'head', 31.8, 1.2, 13.2, 'iron', t=.5); round8(a, 'head', 33, 4.4, 5.4, 'lamp'); round8(a, 'head', 37.2, 1.2, 10.4, 'red'); round8(a, 'head', 38.4, 1.6, 7.4, 'red', t=.4); round8(a, 'head', 39.8, 1.4, 3.6, 'red', t=.8); a.bar('head', (0, 41, 0), (0, 44.4, 0), .7, .7, 'iron')
    for g, pt in around(8, 4.4, 33): a.bar('head', pt, (pt[0], 37.4, pt[2]), .7, .7, 'iron')
    for g, pt in around(10, 6, 33): a.bar('head', pt, (pt[0], 35, pt[2]), .5, .5, 'brass')
    [a.box('body', [-5.2, y, -3.2], [10.4, 3, 6.4], m, t=.2) for y, m in ((21, 'red'), (18, 'white'), (15, 'red'), (12.2, 'white'))]; a.box('body', [-1.7, 13, -3.6], [3.4, 5, 1], 'iron'); a.box('body', [-1.2, 13, -3.9], [2.4, 4.4, .8], 'lamp')
    pad(a, 'rock', 7.4, 4.8, 24.4); a.box('arm_{s}', [5, 25.6, -3], [5, 2.4, 5], 'rock', [0, 20, 12], t=.4); a.leaves('arm_{s}', [3.4, 25.4, -3.4], [6, 2.4, 7], 'weed'); cuff(a, 11.8, 4, 'rock'); a.box('arm_{s}', [8.4, 13, -2], [1.4, 1.4, 1.4], 'barn')
    belt(a, 'brass'); [a.bar('waist', (x, 12, -3), (x * 1.2, 6, -3.8), 1, 1, 'weed') for x in (-4, -1.4, 2.4, 4.4)]; a.leaves('waist', [-5.4, 9, -3.4], [10.8, 3, 6.8], 'weed'); a.box('boot_{s}', [-1.4, 0, -4.4], [6.6, 3, 7.4], 'rock', [0, 6, 0]); sock(a, 3, 4, 'rock', t=.4); a.box('boot_{s}', [.6, 1.4, -5], [1.6, 1.6, 1], 'barn'); return a
def keeper_hat():
    a = Icon(); a.poly([(6, 27), (26, 27), (27, 31), (5, 31)], tone(BEA, 'white'), bulge=3); a.limb([(4, 26), (28, 26)], 2.6, tone(BEA, 'iron')); a.poly([(10, 13), (22, 13), (22, 25), (10, 25)], tone(BEA, 'lamp'), bulge=5, t=1); [a.limb([(x, 13), (x, 25)], 1.4, tone(BEA, 'iron')) for x in (9, 16, 23)]; a.poly([(6, 13), (11, 6), (16, 3.6), (21, 6), (26, 13)], tone(BEA, 'red'), bulge=5); a.limb([(16, 4), (16, 0.6)], 1.4, tone(BEA, 'iron')); return a

# ---------------------------------------------------------------- Twins: one green ear, one purple ear, and an argument
TWI = {'fur': M('6084a4 8cb0c8 b8d8e4 e0f4f4 ffffff', 'fur'), 'dusk': M('1c1834 302a54 4c447c 706aa8 9c98d0', 'fur'), 'green': M('0c4c48 147c6c 24b08c 5ce0b0 b0ffd8', 'fur'), 'plum': M('3c0c5c 641890 9830cc c868f4 ecb8ff', 'fur'), 'glowg': M('18c878 48f0a0 a0ffd0 f0fff8', 'glow'), 'glowp': M('9030e8 c060ff e4a8ff fff0ff', 'glow'), 'nose': M(COAL)}
def twins():
    a = frame(TWI); hood(a, 'fur', 11.4, 6.6, 30.8); a.box('head', [-5.7, 24, 2.6], [11.4, 7, 3.4], 'dusk', t=.3); a.box('head', [-2.2, 30.6, -8.6], [4.4, 2.6, 4], 'fur', t=.6); a.box('head', [-.8, 32.2, -9.2], [1.6, 1.4, 1], 'nose')
    for m, f, g, l in ((1, 'green', 'fur', 'glowg'), (-1, 'plum', 'dusk', 'glowp')):
        a.box('head', [m * 3.9 - 2, 33, -1.6], [4, 3.6, 2], g, [0, 0, -12 * m]); a.box('head', [m * 4.5 - 1.4, 36, -1.5], [2.8, 3, 1.8], f, [0, 0, -14 * m]); a.box('head', [m * 3.9 - 1, 33.6, -2], [2, 4, .6], l, [0, 0, -12 * m]); a.box('head', [m * 3.4 - 1.1, 31.6, -6.4], [2.2, 1, .8], l, [0, 0, 18 * m]); a.lock('head', (m * 5.6, 29, -4), 3, 6, f, [8, 0, 10 * m])
        a.round(a.bar, 'arm_l' if m > 0 else 'arm_r', (m * 6.2, 24.2, 3), (m * 6.2, 24.2, -3), 6.8, 4, f, 0); [a.lock('arm_l' if m > 0 else 'arm_r', (m * (5 + 1.6 * i), 23, 3.3), 2.6, 5, f, [-16, 0, 6 * m * i]) for i in range(3)]
        for i, (p, q, w) in enumerate((((0, 11, 3), (m * 4, 8, 9), 3.2), ((m * 4, 8, 9), (m * 7, 11, 15), 5), ((m * 7, 11, 15), (m * 8, 17, 19), 3.6))): a.round(a.bar, 'waist', p, q, w, w, (g, f, l)[i], .8)
    frill(a, 'body', 10, 4.6, 23.6, 4, 5, 'fur', 26, 0, 3.6); a.round(a.bar, 'body', (0, 23.4, 3.6), (0, 23.4, -3.8), 9.4, 2.6, 'plum', 0, t=.3); a.box('body', [1, 14, -4.4], [3, 9, 1], 'plum', [4, 0, 6]); a.box('body', [-3.4, 16, -4.3], [3, 7, 1], 'green', [4, 0, -6])
    cuff(a, 13, 2.4, 'fur', t=.4); belt(a, 'dusk'); toes(a, 'glowg', w=1.3); sock(a, 4.6, 2.4, 'fur', t=.4); return a
def twins_hat():
    a = Icon(); a.poly([(3, 14), (3, 3), (10, 9)], tone(TWI, 'plum'), bulge=3); a.poly([(29, 14), (29, 3), (22, 9)], tone(TWI, 'green'), bulge=3); a.ball(16, 18, 12, 10.6, tone(TWI, 'fur')); a.poly([(4, 15), (16, 9), (16, 28), (8, 27)], tone(TWI, 'dusk'), bulge=4)
    a.limb([(6.6, 17), (12, 19)], 2.4, tone(TWI, 'glowp'), t=1); a.limb([(20, 19), (25.4, 17)], 2.4, tone(TWI, 'glowg'), t=1); a.ball(16, 23.6, 3.8, 3.2, tone(TWI, 'fur'), t=.6); a.ball(16, 22.6, 1.7, 1.3, tone(TWI, 'nose'), t=-.5); return a

# ---------------------------------------------------------------- Mammoth: tusks to the elbow
MAM = {'wool': M('38190f 5c2e1a 86482a b06c42 d49868', 'fur'), 'dark': M('20100b 38201a 543328 744c3c 98705c', 'fur'), 'skin': M('34201c 5a3c34 845c50 ac8272 d0aa98'), 'ice': M('3585bd 58abd9 8accec bce6f8 f4fcff', 'horn'), 'snow': M(SNOW), 'cloth': M(RED), 'gold': M(GOLD), 'rune': M('28a0e8 64ccff b0ecff ffffff', 'glow')}
def mammoth():
    a = frame(MAM); hood(a, 'wool', 12.6, 7.6, 31); a.round(a.bar, 'head', (0, 35.6, 3.4), (0, 35.6, -3.4), 8.4, 4, 'wool', 0, t=.5); [a.lock('head', (x, 35, -5.6), 2.6, 6, 'dark', [-14, 0, x * 4]) for x in (-3, 0, 3)]; a.box('head', [-3.4, 37.2, -3], [6.8, 1.4, 6.4], 'snow')
    for m in (1, -1): a.horn('head', arc((m * 5.4, 26.4, -5), (m * .5, -.7, -.9), (-m * .4, .9, -.45), 8, 2.1), 2.6, .8, 'ice', t=.4); a.box('head', [m * 5.4 - 1.8, 25.6, -6], [3.6, 3.4, 3], 'skin'); a.box('head', [m * 8 - 1.8, 25, -1], [3.6, 7, 1.2], 'wool', [0, -24 * m, 10 * m], t=.4)
    for i, (y, w) in enumerate(((29.4, 3.6), (27, 3.1))): a.box('head', [-w / 2, y - 2.4 * 0, -8.2 - i * .7], [w, 2.6, 2.6], 'skin', [10, 0, 0], t=.3 - .2 * i)
    a.box('body', [-4.8, 14, -3.2], [9.6, 7, 6.4], 'cloth'); a.box('body', [-4.9, 13.4, -3.3], [9.8, 1, 6.6], 'gold'); a.box('body', [-1.4, 16, -3.8], [2.8, 2.8, 1], 'rune', [0, 0, 45]); frill(a, 'body', 12, 4.8, 24, 4, 6.4, 'wool', 22, 0, 3.8); pad(a, 'wool', 7.6, 5, 24.6, t=.3); a.box('arm_{s}', [3.4, 26.8, -2.6], [5.6, 1.2, 5.2], 'snow')
    for k in range(3): a.lock('arm_{s}', (8.9, 24, -2.2 + 2.2 * k), 2.8, 7, 'dark', [0, 90, 0], t=.3)
    [a.horn('arm_{s}', [(7, 27, z), (8.4, 30, z), (9.4, 32.6, z + .4)], 1.8, .7, 'ice') for z in (-1.4, 1.6)]; cuff(a, 11.8, 3, 'dark', t=.4); belt(a, 'gold'); frill(a, 'waist', 12, 4.8, 12, 3.6, 8, 'wool', -12, 0, 3); sock(a, 1, 6, 'dark', t=.3); a.box('boot_{s}', [-1.5, 0, -4], [6.8, 2, 7.2], 'dark'); [a.box('boot_{s}', [x, 0, -4.9], [1.7, 1.6, 1.4], 'snow') for x in (-.9, 1.1, 3.1)]; return a
def mammoth_hat():
    a = Icon(); w = tone(MAM, 'wool'); a.poly([(5, 20), (4, 10), (10, 4), (16, 2), (22, 4), (28, 10), (27, 20), (21, 23), (11, 23)], w, bulge=6, grain=1.6); a.poly([(9, 6), (16, 1), (23, 6), (16, 9)], tone(MAM, 'snow'), bulge=3)
    a.limb([(16, 12), (16, 20), (17, 28)], [6, 4], tone(MAM, 'skin')); [a.ball(16 + m * 6.4, 13, 1.7, 1.9, tone(MAM, 'rune'), t=.6) for m in (-1, 1)]; [a.limb([(16 + m * 6, 18), (16 + m * 11, 25), (16 + m * 8, 30)], [4.4, 1.4], tone(MAM, 'ice')) for m in (-1, 1)]; return a

# ---------------------------------------------------------------- World serpent: he comes up your back and looks where you look
SRP = {'scale': M('0c4434 146c50 209870 44c494 88e8c0', 'scale'), 'belly': M('8c6414 c0942c e8c45c fce498 fffbdc', 'scale'), 'fin': M('7c1c54 b43078 e85ca0 ff9cc8 ffd8ec', 'web'), 'eye': M('440c0c a86010 f0b020 ffe060 fffad0', 'eye'), 'coral': M('a8300c e0581c ff9048 ffc890 ffeccc', 'horn'), 'ivory': M(IVORY, 'horn'), 'red': M(RED), 'white': M(SNOW), 'glass': M('38b8e0 80e4ff d0faff ffffff', 'glow')}
def serpent():
    a = frame(SRP); hood(a, 'scale', 12, 7, 31); a.box('head', [-4.6, 30, -9.4], [9.2, 3, 6], 'scale', [-6, 0, 0], t=.3); a.box('head', [-3.2, 32.4, -10], [1.4, 1, 1], 'scale', both=True, t=-2); [a.horn('head', [(x, 30.4, z), (x, 28.2, z - .3)], 1.1, .4, 'ivory', both=True) for x, z in ((4, -8.6), (4.2, -6.4), (1.4, -9))]
    a.box('head', [4.6, 32, -5.6], [1.6, 2.4, 2.8], 'eye', both=True, slit=0); a.box('head', [4, 34.2, -6], [2.6, 1.1, 3.8], 'scale', [0, 0, -14], both=True, t=.8); [a.horn('head', arc((x, 34, z), (x * .1, 1, .5), (x * .12, .5, 1), 4, 1.5), 1.5, .5, 'coral', both=x > 0) for x, z in ((0, -2), (2.6, -1))]; a.horn('head', [(2.4, 36.6, 0), (3.4, 39, -.4)], .9, .4, 'coral', both=True)
    for k in (-1, 0, 1): a.box('head', [5.6, 27 + 2 * k, -.6], [.7, 4, 7 - abs(k)], 'fin', [18 * k, 36, 0], (5.8, 29, -.6), both=True, rays=3)
    a.horn('head', arc((4, 30.6, -9), (1, -.2, -.3), (.8, -.3, 1), 6, 1.9), .7, .3, 'coral', both=True)
    a.box('body', [-3, 12.6, -3.8], [6, 10.4, 1.2], 'belly', t=.2); [a.box('body', [-3.1, y, -4], [6.2, .5, .6], 'belly', t=-1.6) for y in (14.6, 17, 19.4)]; [a.box('body', [-.4, 13 + 3.4 * i, 2.8], [.8, 4, 4 + i * .5], 'fin', [-16, 0, 0], rays=3) for i in range(3)]; pad(a, 'scale', 7.2, 4.4, t=.2); a.box('arm_{s}', [8.8, 18, -3], [.7, 8, 7], 'fin', [0, 0, 30], (9, 24, 0), rays=4); cuff(a, 12.4, 2.4, 'belly'); [a.box('arm_{s}', [8.1, 19 - 2.6 * i, -1], [.8, 1.3, 1.3], 'glass') for i in range(2)]
    # His own tail for a belt, and he is still eating it.
    n = 14; pt = lambda g: (S(g) * 6.5, 11.6, -C(g) * 5); [a.round(a.bar, 'waist', pt(.5 + i * 5.6 / n), pt(.5 + (i + 1) * 5.6 / n), 3 - i * .12, 3 - i * .12, 'scale', .6, t=.2 * (i % 2)) for i in range(n)]; a.box('waist', [1, 9.6, -7.2], [5, 3.6, 4], 'scale', [0, 20, 0], t=.5); a.box('waist', [4.4, 11.6, -7.4], [1, 1.2, 1], 'eye', [0, 20, 0], slit=0); a.box('waist', [-4, 8.4, -6.8], [5, 5, .8], 'fin', [0, 0, 20], rays=3)
    flipper(a, 'coral', 'fin', 7); sock(a, 3.6, 3, 'scale', t=.3); return a
def serpent_hat():
    a = Icon(); k = tone(SRP, 'scale'); [a.limb([(16 + x, 9), (16 + x * 1.6, 1.4)], [2.6, 1], tone(SRP, 'coral')) for x in (-5, 0, 5)]; [a.poly([(16 + m * 10, 10), (16 + m * 15.4, 6), (16 + m * 15.4, 22), (16 + m * 10, 20)], tone(SRP, 'fin'), bulge=2) for m in (-1, 1)]; a.poly([(5, 16), (8, 7), (16, 5), (24, 7), (27, 16), (23, 24), (9, 24)], k, bulge=6, grain=1.4); a.poly([(9, 19), (23, 19), (22, 26), (10, 26)], k, bulge=4, t=.6)
    [(a.ball(16 + m * 6.6, 14, 2.7, 2.4, tone(SRP, 'eye'), t=.8), a.ball(16 + m * 6.6, 14, .7, 1.9, k, t=-4, edge=0), a.ball(16 + m * 2.4, 20.6, .9, .7, k, t=-4, edge=0), a.poly([(16 + m * 5, 25), (16 + m * 3, 25), (16 + m * 4, 30)], tone(SRP, 'ivory'), bulge=1.4)) for m in (-1, 1)]; return a

# ---------------------------------------------------------------- Kraken: you wear him. He thinks it is the other way round
KRK = {'skin': M('181c50 283078 3c4ca4 5c74cc 8ca4ec'), 'cup': M('a03c10 d8641c f89440 ffc080 ffe4c0'), 'spot': M('10a8c0 30e0e0 90ffe8 e8ffff', 'glow'), 'eye': M('3c1404 a85c10 e88010 ffcc40 fff8c8', 'eye'), 'barn': M('5c6460 88928c b4beb4 dce4d8 ffffff'), 'wood': M(WOOD, 'bark'), 'sail': M('8c8068 b4a88c d8ceb4 f4ecd8 ffffff'), 'iron': M(COAL), 'gold': M(GOLD)}
def arm_of(a, bone, pts, w0, w1, side=-1, cups=True, **k):
    n = len(pts) - 1
    for i in range(n):
        w = w0 + (w1 - w0) * i / n; p, q = pts[i], pts[i + 1]; a.round(a.bar, bone, p, q, w, w, 'skin', .6, t=.25 * (i % 2), **k)
        if cups: c = [(p[j] + q[j]) / 2 for j in range(3)]; a.box(bone, [c[0] - w * .3, c[1] - w * .3, c[2] + side * w * .5 - .3], [w * .6, w * .6, .8], 'cup', **k)
def kraken():
    a = frame(KRK); hood(a, 'skin', 12.4, 7.4, 31); a.round(a.bar, 'head', (0, 35, 3), (0, 40, 7), 10, 9, 'skin', 1, t=.2); a.round(a.bar, 'head', (0, 40, 7), (0, 44, 11), 7, 6, 'skin', 1, t=.4); a.box('head', [3, 41, 9], [6, 5, .8], 'skin', [0, 0, 24], both=True, t=1)
    a.box('head', [3, 30.2, -6.6], [3.4, 3, 1.6], 'eye', both=True, slit=0); a.box('head', [2.4, 32.8, -7.2], [4.6, 1.3, 2.4], 'skin', [0, 0, -14], both=True, t=.7); [a.box('head', [x, y, z], [1.3, 1.3, .8], 'spot', [0, 0, 45]) for x, y, z in ((-3, 37, -1.6), (2, 38.4, -.6), (.4, 35.6, -2.6))]; a.box('head', [5.6, 34, 1], [1.8, 2, 2], 'barn'); a.box('head', [-7, 31, 2], [1.6, 1.6, 1.6], 'barn')
    a.bar('head', (-3, 39, 5), (-7, 49, 3), 1.3, 1.3, 'wood'); a.bar('head', (-9, 44.6, 1), (-3, 46.4, 5), .8, .8, 'wood'); a.box('head', [-8.6, 41, 2.6], [5, 4.6, .5], 'sail', [0, -24, 18], (-6, 45, 3))
    for m in (1, -1): arm_of(a, 'head', arc((m * 4.6, 26.6, -5.4), (m * .4, -1, -.3), (m * .9, .3, -.3), 5, 2), 1.9, .8)
    arm_of(a, 'body', [(-4, 23, -3.4), (-1, 19.6, -4), (2, 17, -4), (4.4, 13.6, -3.6)], 3, 2); arm_of(a, 'body', [(4, 23, 3.4), (1, 19, 4.2), (-2.4, 16, 4.2), (-3.6, 12.4, 5)], 3, 1.8, 1); pad(a, 'skin', 7.4, 4.6, 24.4); [a.box('arm_{s}', [5 + 1.9 * (i % 2), 26.2, -2.4 + 1.9 * i], [1.6, .9, 1.6], 'cup') for i in range(3)]
    arm_of(a, 'arm_{s}', [(8, 23, 1), (9.4, 19, 2), (9, 15.6, 3.6), (10.4, 13, 5.4)], 2.4, 1, 1); cuff(a, 12, 2.4, 'gold'); belt(a, 'gold')
    for i in range(7): g = i * math.tau / 7 + .3; x, z = S(g), -C(g); arm_of(a, 'waist', [(x * 4.4, 12, z * 3), (x * 6, 8.4, z * 4.4), (x * 6.6, 5, z * 5), (x * 8.6, 2.8, z * 7)], 2.6, 1.1, -1 if z < 0 else 1)
    sock(a, 0, 6, 'skin', t=.2); a.box('boot_{s}', [-.8, 0, -4.8], [5.4, 2, 2.4], 'skin'); [a.box('boot_{s}', [x, .6, -5.3], [1.4, 1.2, .8], 'cup') for x in (-.4, 1.4, 3.2)]; return a
def kraken_hat():
    a = Icon(); k = tone(KRK, 'skin'); a.limb([(9, 10), (5, 1)], 2, tone(KRK, 'wood')); a.poly([(3, 2), (9, 1), (10, 7), (5, 8)], tone(KRK, 'sail'), bulge=2); a.poly([(8, 21), (7, 11), (13, 3), (19, 1), (25, 5), (25, 14), (24, 21)], k, bulge=6); [a.ball(16 + m * 4.8, 17, 2.9, 2.5, tone(KRK, 'eye'), t=.7) for m in (-1, 1)]; [a.ball(16 + m * 4.8, 17, .8, 2, k, t=-4, edge=0) for m in (-1, 1)]
    for x, e in ((6, 1.6), (12, 9), (20, 23), (26, 30.4)): a.limb([(x, 20), (x + (e - x) * .3, 26), (e, 30)], [4.2, 1.8], k); a.ball(x + (e - x) * .25, 25, 1.2, 1.2, tone(KRK, 'cup'), edge=0)
    [a.ball(x, y, 1.2, 1.2, tone(KRK, 'spot'), t=1) for x, y in ((14, 8), (19, 6), (20, 11))]; return a

# ---------------------------------------------------------------- Clock: a crocodile to the elbows, a grandfather clock to the knees
CRO = {'skin': M('1e3218 304c22 486a2e 668a40 90ac5c c0d08c', 'scale'), 'plate': M('182a1c 284230 3c5c42 587c58 84a47c', 'scale'), 'pale': M('948250 bca870 dccc98 f4eac4', 'scale'), 'tooth': M(IVORY, 'horn'), 'eye': M('7c3c08 e08818 ffcc40 fff4b0', 'eye'), 'wood': M('38160c 5c2814 82401e a8602c cc8a48', 'bark'), 'brass': M(GOLD), 'dial': M('b0a888 d0c8a8 ece4c8 fcf8e4 ffffff'), 'glow': M('28c0d0 68ecf0 c0fff8 ffffff', 'glow'), 'black': M(COAL), 'gum': M('66202f 983f4a c46a6c e39c94')}
def clock():
    a = frame(CRO); hood(a, 'skin', 12, 6.8, 30.8); a.round(a.bar, 'head', (0, 31, -5), (0, 30.4, -14), 8.6, 4, 'skin', .6, t=.1); a.box('head', [-3.6, 28.2, -14], [7.2, .8, 9], 'gum'); a.box('head', [1.2, 32, -14.6], [2, 1.4, 2.2], 'plate', both=True); a.box('head', [2.4, 33.4, -5.4], [3.4, 3, 4], 'skin', [0, 0, -10], both=True, t=.4); a.box('head', [4, 34, -5.8], [2, 2, 3], 'eye', [0, -12, -10], both=True)
    for i in range(5): a.horn('head', [(4 - i * .12, 29, -6.4 - i * 1.8), (4.2 - i * .12, 26.8 - (i % 2) * .8, -6.6 - i * 1.8)], 1.1, .4, 'tooth', both=True)
    a.box('head', [-4.6, 23.4, -11.4], [9.2, 1.6, 8], 'skin', [7, 0, 0], t=-.1); [a.horn('head', [(3.8 - i * .1, 24.8, -6 - i * 1.7), (3.8, 26.4, -6.1 - i * 1.7)], .9, .4, 'tooth', both=True) for i in range(4)]; [a.horn('head', [(x, 34, -1 + 3 * i), (x * 1.2, 36.4, .4 + 3 * i)], 2, .6, 'plate', both=True) for i in range(3) for x in (2.4,)]
    a.box('body', [-4, 13.4, -4.4], [8, 10.4, 2], 'wood', t=.2); a.box('body', [-4.6, 23, -4.8], [9.2, 1.4, 2.6], 'wood', t=.7); a.box('body', [-3.3, 17, -4.9], [6.6, 6.4, .8], 'brass', t=.4); a.box('body', [-2.7, 17.6, -5.2], [5.4, 5.2, .6], 'dial'); a.box('body', [-.3, 20, -5.6], [.7, 2.2, .5], 'black'); a.box('body', [-.3, 19.9, -5.7], [2, .6, .5], 'glow'); a.box('body', [-1.8, 13.8, -4.7], [3.6, 2.8, .5], 'black'); a.box('body', [-.8, 13.4, -5], [1.6, 1.6, .6], 'glow', [0, 0, 45])
    for i in range(4): a.horn('body', [(1.8, 22.6 - 2.8 * i, 2.8), (2.4, 22 - 2.8 * i, 5.2)], 2.2, .7, 'plate', both=True, t=.2)
    pad(a, 'skin', 7.2, 4.4, 24.4); [a.horn('arm_{s}', [(5 + 1.8 * i, 26, 0), (5.6 + 2.2 * i, 28.4, .6)], 2, .6, 'plate') for i in range(3)]; cuff(a, 12, 3, 'plate'); [a.horn('arm_{s}', [(4.4 + 1.5 * i, 12.4, -3), (4.5 + 1.5 * i, 11, -4.4)], .9, .4, 'tooth') for i in range(3)]
    belt(a, 'brass'); a.round(a.bar, 'waist', (0, 11, 3), (0, 7, 9), 5, 4.4, 'skin', .6); a.round(a.bar, 'waist', (0, 7, 9), (0, 4.6, 16), 3.2, 3.2, 'skin', .6); [a.horn('waist', [(0, 11.6 - 1.6 * i, 5 + 3 * i), (0, 14 - 1.8 * i, 6.6 + 3 * i)], 1.8, .6, 'plate') for i in range(4)]; a.bar('waist', (-3, 11.4, -3.4), (-3, 6, -3.8), .6, .6, 'brass'); a.box('waist', [-4.3, 4, -4.3], [2.6, 2.6, 1], 'glow', [0, 0, 45]); frill(a, 'waist', 7, 4.5, 11.6, 3.6, 4, 'plate', -12, .3, 2.8)
    sock(a, 0, 6, 'skin', t=.2); toes(a, 'tooth', w=1.5); return a
def clock_hat():
    a = Icon(); k = tone(CRO, 'skin'); a.poly([(3, 12), (9, 6), (18, 7), (30, 15), (31, 20), (18, 19), (6, 21)], k, bulge=5, grain=1); a.poly([(6, 22), (18, 22), (30, 22), (28, 27), (14, 29), (6, 27)], k, bulge=3, t=-.6); a.poly([(8, 20), (30, 20), (30, 22.4), (8, 22.4)], tone(CRO, 'gum'), bulge=1, edge=0)
    [a.limb([(x, 19), (x, 22.6 + (i % 2))], [2, 1], tone(CRO, 'tooth')) for i, x in enumerate((12, 16, 20, 24, 28))]; a.ball(10, 8, 4, 3.6, k, t=.6); a.ball(11, 8, 2.2, 2.2, tone(CRO, 'eye'), t=.6); a.ball(11.4, 8, .7, 1.8, tone(CRO, 'black'), edge=0); [a.limb([(x, 7), (x - 1, 3)], [2.6, 1], tone(CRO, 'plate')) for x in (5, 15)]; a.ball(28, 15, 1, .8, tone(CRO, 'black'), edge=0); return a

# ---------------------------------------------------------------- Moth: fur, feelers, and a cloak with eyes on it
MOT = {'fur': M('90a8c8 b8cce2 d8e8f4 f0f8ff ffffff', 'fur'), 'ruff': M('6c58a0 9484c4 bcb0e0 e0d8f8 ffffff', 'fur'), 'dark': M('1c2444 2c3a64 445890 6480b8 90b0dc', 'fur'), 'w1': M('2c3c70 3c5898 5480c0 7cb0e0 b0dcf8', 'web'), 'w2': M('6ca0d0 98c8ec c4e8fc f0fcff', 'web'), 'ring': M('14183c 202860 303c84 4858ac'), 'spot': M('7c40d8 b070ff e0b0ff fff0ff', 'glow'), 'eye': M('3c1078 8c38e0 d890ff ffe8ff', 'eye'), 'silk': M('98b8d8 c0d8ec e0f0fa ffffff', 'leaf')}
def moth():
    a = frame(MOT); hood(a, 'fur', 11.8, 7, 31); frill(a, 'head', 12, 5.4, 26.6, 4, 4.4, 'ruff', 24, 0, 5); a.box('head', [3, 30, -6.8], [3.6, 4, 2.4], 'ring', [0, -14, 10], both=True); a.box('head', [3.6, 30.5, -7.2], [2.6, 3, 2.2], 'eye', [0, -14, 10], both=True)
    for m in (1, -1):
        pts = [(m * 2.4, 34, -4.6), (m * 5, 38.6, -6.4), (m * 9, 40.8, -6.4), (m * 13, 40, -5)]; a.horn('head', pts, .9, .6, 'dark')
        for i in range(7): u = i / 6 * 2.99; j = int(u); q = [pts[j][c] + (pts[j + 1][c] - pts[j][c]) * (u - j) for c in range(3)]; a.box('head', [q[0] - .2, q[1] - 2.4 + .15 * i, q[2] - .2], [.5, 4.8 - .3 * i, 1.9], 'w2', [30, 0, -m * (46 - 7 * i)])
    frill(a, 'body', 12, 4.9, 24.6, 4, 6, 'ruff', 26, 0, 4); a.round(a.bar, 'body', (0, 23.6, 3.6), (0, 23.6, -3.8), 10, 3, 'fur', 0); a.box('body', [-.7, 12.6, -3.7], [1.4, 10, .8], 'dark', t=.4); [a.box('body', [1.1, y, -3.8], [1.4, 1.4, .7], 'spot', [0, 0, 45], both=True) for y in (14, 17.4)]
    # The cloak is four wings, folded.
    for m in (1, -1):
        for i, (x, l, r) in enumerate(((1.4, 21, 5), (4.6, 20, 13), (7.6, 17, 22))): a.box('body', [m * x - 2, 23.6 - l, 3.8 + .3 * i], [4, l, .5], ('w1', 'w2', 'w1')[i], [7, 0, m * r], (m * x * .6, 23.6, 3.8), rays=3)
        a.box('body', [m * 7.4 - 2, 10.6, 5.4], [4, 4, .7], 'ring', [7, 0, 45 * m]); a.box('body', [m * 7.4 - 1, 11.6, 5.3], [2, 2, 1.2], 'spot', [7, 0, 45 * m])
    pad(a, 'fur', 7.4, 4.4, 24.4); frill(a, 'arm_{s}', 1, 0, 23, 6, 4.4, 'ruff', 0); a.leaves('arm_{s}', [4, 11.8, -3.4], [6, 3.4, 6.8], 'ruff'); belt(a, 'dark'); frill(a, 'waist', 10, 4.7, 11.8, 3.6, 8, 'silk', -11, .2, 3); frill(a, 'waist', 8, 4.9, 11.8, 3.2, 4, 'ruff', -18, .5, 3.2)
    a.leaves('boot_{s}', [-1.6, 4, -3.6], [7, 3.4, 7.2], 'ruff'); sock(a, 0, 4.6, 'dark', t=.3); toes(a, 'fur', w=1.6, l=5); return a
def moth_hat():
    a = Icon(); [a.limb([(16 + m * 4, 12), (16 + m * 8, 5), (16 + m * 14.6, 2.4)], [2, 1.2], tone(MOT, 'dark')) for m in (-1, 1)]; [a.limb([(16 + m * (7 + 2.4 * i), 1.2 + .4 * i), (16 + m * (6 + 2.2 * i), 9 - i)], 1.2, tone(MOT, 'w2')) for m in (-1, 1) for i in range(4)]
    a.ball(16, 18, 11.4, 10, tone(MOT, 'fur'), grain=1.2); [a.ball(16 + m * 6, 18, 3.6, 4.4, tone(MOT, 'ring')) for m in (-1, 1)]; [a.ball(16 + m * 6, 18, 2.4, 3.2, tone(MOT, 'eye'), t=.6) for m in (-1, 1)]; a.poly([(3, 23), (10, 26), (16, 24), (22, 26), (29, 23), (26, 31), (16, 30), (6, 31)], tone(MOT, 'ruff'), bulge=3, grain=1.6); return a

# ---------------------------------------------------------------- Ship: an admiral who went down with her, and came up wearing her
SHI = {'hull': M('20181c 342a2c 4c4040 685a54 887a6c', 'bark'), 'deck': M('463626 645038 847050 a8946c', 'bark'), 'red': M(RED), 'gold': M(GOLD), 'sail': M('6c7c84 90a0a4 b4c0c0 d8e0dc f4f8f4', 'web'), 'iron': M(IRON), 'ghost': M('18b080 40e8a8 98ffd0 e8fff4', 'glow'), 'weed': M('184c34 2c7450 4ca074 88d0a0', 'leaf'), 'rope': M(ROPE, 'horn'), 'barn': M('989c90 c4c8b8 eceee0'), 'coat': M('0c1434 182454 283a7c 3c54a4 5c78c8', 'fur')}
def ship():
    a = frame(SHI); hood(a, 'coat', 11, 5.6, 30.6)
    # The hat is a small ship: bow over the nose, a mast, a sail with a hole.
    a.round(a.bar, 'head', (0, 35, 6), (0, 35, -8), 10, 5.4, 'hull', 0); a.round(a.bar, 'head', (0, 36, -7), (0, 37, -12), 5, 4, 'hull', .4, t=.2); a.bar('head', (0, 38, -11), (0, 41, -16), 1, 1, 'deck'); a.box('head', [4.6, 37, -7.6], [1, 1.4, 14], 'red', both=True, t=.4); a.box('head', [-4.6, 37.4, 4], [9.2, 3, 3], 'hull', t=.3); a.box('head', [2, 34, -10.6], [2.2, 2, 1.4], 'ghost', [0, -30, 0], both=True)
    a.bar('head', (0, 37, 0), (0, 49, 0), 1.1, 1.1, 'deck'); a.bar('head', (-5.4, 46.6, 0), (5.4, 46, 0), .8, .8, 'deck'); [a.box('head', [-5 + 2.5 * i, 46.4 - l, -.6], [2.6, l, .4], 'sail', [-6, 0, 0], (0, 46, 0)) for i, l in enumerate((6, 8, 7.4, 5))]; a.box('head', [0, 47.4, 0], [.3, 2, 3.4], 'red')
    a.box('body', [-4.6, 12.6, -3.5], [3.6, 11, 1], 'coat', t=.4); a.box('body', [1, 12.6, -3.5], [3.6, 11, 1], 'coat', t=.4); [a.box('body', [-1.1, 13 + 2.2 * i, -3.5], [2.2, 2, .8], 'hull', t=.3) for i in range(5)]; [a.box('body', [1.2, 14 + 2.6 * i, -4], [1, 1, .7], 'gold', both=True) for i in range(4)]; a.box('body', [-4.8, 14, 2.4], [9.6, 9, 1], 'hull'); [a.box('body', [x, 17, 3], [2.4, 2.4, .8], 'ghost') for x in (-3.4, 1)]; [a.box('body', [x - .5, 16.4, 2.9], [3.4, 3.6, .6], 'gold') for x in (-3.4, 1)]
    pad(a, 'gold', 7.4, 3, 25); a.box('arm_{s}', [3.6, 22.4, -3.6], [7, 3, 7.2], 'hull', t=.3); a.bar('arm_{s}', (7, 27.4, 3), (7.4, 28, -6), 2.8, 2.8, 'iron'); a.bar('arm_{s}', (7.4, 28, -5), (7.4, 28.1, -6.6), 3.6, 3.6, 'iron', t=.5); a.box('arm_{s}', [6.5, 27.1, -6.9], [1.8, 1.8, .6], 'ghost'); cuff(a, 12, 3, 'coat', t=.5); cuff(a, 14.6, .9, 'gold')
    belt(a, 'rope'); a.box('waist', [-5.4, 4.4, -3.4], [3.8, 7.6, 6.8], 'coat', [0, 0, -7]); a.box('waist', [1.6, 4.4, -3.4], [3.8, 7.6, 6.8], 'coat', [0, 0, 7]); a.bar('waist', (-4.6, 11, -3.6), (-5, 5, -4.4), .9, .9, 'iron'); a.horn('waist', arc((-5, 5, -4.4), (-1, -.2, 0), (-.3, 1, 0), 5, .9), 1, .4, 'iron'); a.horn('waist', arc((-5, 5, -4.4), (1, -.2, 0), (.3, 1, 0), 5, .9), 1, .4, 'iron'); a.leaves('waist', [-5.6, 9.6, -3.6], [11.2, 2.6, 7.2], 'weed')
    sock(a, 0, 6, 'hull', t=.2); sock(a, 5.4, 1.2, 'gold'); a.box('boot_{s}', [-.8, 0, -4.8], [5.4, 2.4, 2], 'hull', t=.4); a.box('boot_{s}', [.9, .8, -5.3], [2, 1.2, .8], 'gold'); a.box('boot_{s}', [4.6, 2.4, -1], [1, 1.4, 1.4], 'barn'); return a
def ship_hat():
    a = Icon(); a.limb([(16, 18), (16, 1)], 1.6, tone(SHI, 'deck')); a.poly([(8, 4), (25, 3), (26, 15), (20, 13), (15, 17), (9, 14)], tone(SHI, 'sail'), bulge=4); a.ball(20, 9, 1.4, 1.4, tone(SHI, 'hull'), edge=0); a.limb([(27, 19), (31, 14)], 1.6, tone(SHI, 'deck')); a.poly([(2, 17), (7, 19), (25, 19), (29, 17), (25, 28), (8, 29)], tone(SHI, 'hull'), bulge=5, grain=1); a.limb([(3, 18.4), (28, 18.4)], 1.8, tone(SHI, 'red')); [a.ball(x, 23, 1.7, 1.7, tone(SHI, 'ghost'), t=.8) for x in (10, 16, 22)]; a.limb([(9, 27), (24, 26.4)], 1.2, tone(SHI, 'gold'), edge=0); return a

# ---------------------------------------------------------------- Tides: a crown, a beard, and a bit of everybody
TID = {'water': M('14487c 2070a4 3498c4 60c4dc a4e8f0', 'scale'), 'deep': M('0c2450 143c74 205c98 3480b8 60a8d8', 'scale'), 'foam': M('7cb4cc a4d0e0 c8e8f0 e8f8fc ffffff', 'fur'), 'coral': M('78182c b0304c e05c6c ff9890 ffd0c0', 'horn'), 'gold': M(GOLD), 'pearl': M('a8a0b8 c8c4d4 e4e4ec fcfcff ffffff'), 'glow': M('38e0f0 90fff8 e0ffff ffffff', 'glow'), 'zap': M('f0c020 ffe860 fffcc0 ffffff', 'glow')}
def tides():
    a = frame(TID); hood(a, 'foam', 11.2, 5, 30.8); a.box('head', [-5.6, 32.6, -5.6], [11.2, 2, 11.2], 'gold', t=.3); a.box('head', [-1.3, 32.6, -6.4], [2.6, 2.6, 1.2], 'pearl', [0, 0, 45])
    for i, (g, p) in enumerate(around(9, 5, 34)): a.horn('head', [p, (p[0] * 1.24, 37.6, p[2] * 1.24), (p[0] * 1.1 + (i % 2) * 1.2, 40.6 + i % 3, p[2] * 1.1)], 1.5, .6, 'coral')
    for x, l in ((-3.6, 6), (-1.8, 9), (0, 10.6), (1.8, 9), (3.6, 6)): a.horn('head', arc((x, 26.4, -5), (0, -1, -.25), (x * .04, -1, .2), 5, l / 5), 2.3, .8, 'foam', t=.1 * abs(x))
    a.box('head', [.4, 25.8, -5.9], [3.8, 1.4, 1.6], 'foam', [0, 0, -12], both=True, t=.4); [a.lock('head', (x, 29, 5.4), 3, 9 + i % 2 * 2, 'foam', [-8, 0, 0]) for i, x in enumerate((-4, -1.4, 1.4, 4))]
    [a.box('body', [.5, 13.4 + 3.3 * i, -3.6], [3.8, 2.8, 1], 'water', both=True, t=.4) for i in range(3)]; a.bar('body', (-4.4, 23.4, -4), (4, 13, -4.1), 1.6, .9, 'gold'); a.box('body', [-1, 18, -4.8], [2.2, 2.2, 1], 'pearl', [0, 0, 45])
    a.horn('body', [(0, 22.6, 2.4), (0, 21, 5.6), (0, 18.6, 8), (0, 15, 9.4)], 1.4, .8, 'deep', 4)  # the shark
    # The crab has one arm, the man has the other.
    a.round(a.bar, 'arm_l', (6.2, 24.4, 3.2), (6.2, 24.4, -3.2), 7.4, 4.6, 'deep', 0); a.round(a.bar, 'arm_l', (7.6, 27, 0), (9.6, 29, -6), 4.8, 4, 'water', .4); a.horn('arm_l', [(8.6, 30.4, -5), (9, 31.6, -9), (8, 30.6, -12)], 2.4, .8, 'water', t=.3); a.horn('arm_l', [(10, 27.6, -5), (10, 27, -9), (8.6, 28, -11.6)], 2.4, .8, 'deep', t=.3); [a.horn('arm_l', [(5 + 1.8 * i, 26.6, 2), (5.4 + 2 * i, 28.6, 2.6)], 1.2, .5, 'coral') for i in range(3)]
    a.round(a.bar, 'arm_r', (-6.2, 24.4, 3.2), (-6.2, 24.4, -3.2), 7.2, 4, 'gold', 0); [a.horn('arm_r', [(-5 - 1.8 * i, 26.2, -1 + i), (-5.6 - 2.2 * i, 29.6 - .6 * i, -1 + i)], 1.5, .6, 'coral') for i in range(3)]; cuff(a, 12, 3, 'gold', t=.3)
    pts = [(-4.8, 11, 2), (-5.2, 10.6, -2.4), (-2, 10, -4.4), (2, 9.6, -4.4), (5.2, 9, -2.6), (6.2, 8, 1.6), (5, 7, 4.6)]  # the eel
    for p, q in zip(pts, pts[1:]): a.bar('waist', p, q, 2.2, 2.2, 'deep', .4); a.box('waist', [(p[0] + q[0]) / 2 * 1.16 - .5, (p[1] + q[1]) / 2 - .4, (p[2] + q[2]) / 2 * 1.2 - .5], [1, 1, 1], 'zap')
    a.box('waist', [3.4, 5.6, 3.4], [3.4, 2.8, 3.6], 'deep', t=.5); frill(a, 'waist', 9, 4.6, 11.8, 3.8, 7.4, 'water', -12, 0, 3); frill(a, 'waist', 9, 5.6, 5.6, 3.6, 2, 'foam', -12, 0, 4); belt(a, 'gold')
    sock(a, 0, 5, 'water'); sock(a, 4.6, 1.8, 'foam', t=.4); a.leaves('boot_{s}', [-1.8, 0, -4.6], [7.4, 2.4, 8], 'foam'); a.box('boot_{s}', [1, 2, -5], [1.8, 1.8, 1], 'pearl', [0, 0, 45]); return a
def tides_hat():
    a = Icon(); [a.limb([(x, 11), (x + d, 5), (x + d * 2.4, 1 + i % 2)], [2.6, 1.2], tone(TID, 'coral')) for i, (x, d) in enumerate(((6, -1.4), (11, -.6), (16, 0), (21, .6), (26, 1.4)))]; a.poly([(4, 10), (28, 10), (27, 15), (5, 15)], tone(TID, 'gold'), bulge=2.4); a.ball(16, 12, 2.4, 2.4, tone(TID, 'pearl'), t=.5)
    a.poly([(4, 15), (28, 15), (29, 24), (25, 27), (22, 20), (10, 20), (7, 27), (3, 24)], tone(TID, 'foam'), bulge=3, grain=1.2); a.poly([(8, 20), (16, 18), (24, 20), (22, 27), (16, 32), (10, 27)], tone(TID, 'foam'), bulge=4, t=.3, grain=1.6); [a.ball(16 + m * 4, 17.4, 1.6, 1.1, tone(TID, 'glow'), t=.8, edge=0) for m in (-1, 1)]; return a

def add(g):
    def four(mats, hat, main, trim, glove=None, c=None, l=None, b=None, leg=None, shoe=None):
        t = lambda k: tone(mats, k) if k else None
        return [hat(), coat(t(main), t(trim), t(glove), c), trousers(t(leg or main), t(trim), l), shoes(t(shoe or leg or main), t(trim), b)]
    def skin(chest, sleeve, leg, shoe, belt=None, glove=None, head=None): return dict(head=head, chest=chest, sleeve=sleeve, leg=leg, shoe=shoe, belt=belt or leg, glove=glove or sleeve)
    chest3 = ((16, 12), (16, 16), (16, 20)); knees = ((9.4, 13), (22.6, 13)); tips = ((3.4, 24), (16, 21))
    leather, gold = 'minecraft:leather', 'minecraft:gold_ingot'
    g.armour('gulpepper', ('Big Mouth', 'Bottomless Waistcoat', 'Muddy Waders', 'Splashy Flippers'), catfish, skin('skin', 'skin', 'skin', 'skin', 'rope', 'belly'), four(CAT, catfish_hat, 'skin', 'rope', 'belly', studs(CAT, 'belly', chest3, 3), rags(CAT, 'skin'), studs(CAT, 'fin', tips, 2.6)), 'gulpepper_whisker', 'second_stomach', leather)
    g.armour('voltaire', ('Thinking Bell', 'Charged Waistcoat', 'Trailing Threads', 'Ground Wires'), jelly, skin('cloth', 'cloth', 'cloth', 'cloth', 'gold', 'bell'), four(JEL, jelly_hat, 'cloth', 'bell', 'rim', studs(JEL, 'spark', ((16, 12), (13, 16), (19, 16), (10, 21), (22, 21)), 1.5), rags(JEL, 'thread'), studs(JEL, 'spark', ((8, 9), (21, 6)), 1.7)), 'storm_jelly', 'stinging_thread', gold)
    g.armour('southpaw', ('Sparring Guard', 'Gloves and Glory', 'Fighting Shorts', 'Quick Feet'), boxer, skin('shell', 'shell', 'blue', 'blue', 'tape', 'glove', 'shell'), four(BOX, boxer_hat, 'shell', 'orange', 'glove', studs(BOX, 'gold', ((12.6, 22), (16, 22), (19.4, 22)), 2.4), None, studs(BOX, 'tape', ((7, 12), (7, 16), (20, 9), (20, 13)), 1.2), 'blue'), 'rainbow_chitin', 'champions_tape')
    g.armour('brrtha', ('Frosty Fringe', 'Auntie\'s Knitwear', 'Woolly Skirts', 'Cold Hooves'), yak, skin('wool', 'wool', 'dark', 'dark', 'scarf', 'dark'), four(YAK, yak_hat, 'wool', 'scarf', 'dark', ruff(YAK, 'scarf'), rags(YAK, 'wool'), studs(YAK, 'wool', ((7, 9), (20, 6)), 3.4), 'dark'), 'frost_wool', 'glacier_shard', leather)
    g.armour('finn', ('Toothy Hood', 'Fin Jacket', 'Tail Trousers', 'Nippy Boots'), shark, skin('hide', 'hide', 'hide', 'hide', 'strap', 'belly'), four(SHK, shark_hat, 'hide', 'strap', 'belly', studs(SHK, 'tooth', ((11, 10), (13, 13), (15, 16), (17, 19), (19, 22)), 1.3), None, studs(SHK, 'tooth', ((12, 26), (15, 26), (25, 23), (28, 23)), 1.3)), 'shark_hide', 'icebound_tooth', leather)
    g.armour('waddlesworth', ('Imperial Crown', 'Imperial Tails', 'Imperial Trousers', 'Imperial Feet'), emperor, skin('black', 'black', 'black', 'black', 'gold', 'black'), four(EMP, emperor_hat, 'black', 'gold', 'robe', studs(EMP, 'white', ((16, 11), (16, 15), (16, 19), (16, 22)), 3.4), None, studs(EMP, 'orange', tips, 2.8)), 'royal_down', 'crown_sardine', gold)
    g.armour('octavian', ("Captain's Other Hat", "Captain's Coat", 'Spare Arms', "Captain's Boots"), captain, skin('hat', 'hat', 'hat', 'boot', 'boot', 'skin'), four(OCT, captain_hat, 'hat', 'gold', 'skin', studs(OCT, 'gold', ((12.6, 11), (19.4, 11), (12.6, 15), (19.4, 15), (12.6, 19), (19.4, 19)), 1.3), rags(OCT, 'skin', 12), studs(OCT, 'gold', ((12, 23), (25, 20)), 1.8), None, 'boot'), 'suction_cup', 'grumpy_ink', leather)
    g.armour('chip', ('Site Helmet', 'Lumber Shirt', 'Tail and Toolbelt', 'Steel Toes'), builder, skin('plaid', 'plaid', 'denim', 'leather', 'leather', 'fur'), four(BLD, builder_hat, 'plaid', 'denim', 'fur', studs(BLD, 'denim', ((11, 12), (11, 17), (21, 12), (21, 17), (16, 20)), 2.4), studs(BLD, 'steel', knees, 2), studs(BLD, 'steel', tips, 2.6), 'denim', 'leather'), 'gnawed_timber', 'beaver_oil', leather)
    g.armour('meltdown', ('Found Top Hat', 'Found Scarf', 'Snow Trousers', 'Rolled Boots'), snowman, skin('snow', 'snow', 'snow', 'snow', 'band', 'green'), four(SNO, snowman_hat, 'snow', 'band', 'green', studs(SNO, 'coal', chest3, 1.7), None, studs(SNO, 'snow', ((7, 23), (20, 20)), 3.6)), 'stubborn_snow', 'coal_eye', leather)
    g.armour('nightcap', ('Actual Nightcap', 'Deep Pyjama Top', 'Deep Pyjama Bottoms', 'Monster Slippers'), sleeper, skin('cloth', 'cloth', 'cloth', 'skin', 'white', 'skin'), four(DEEP, sleeper_hat, 'cloth', 'white', 'skin', studs(DEEP, 'star', ((12, 13), (20, 17), (13, 21)), 1.6), studs(DEEP, 'star', ((10, 12), (22, 15), (9, 23), (24, 25)), 1.5), studs(DEEP, 'eye', ((12, 23), (25, 20)), 1.9), None, 'skin'), 'needle_tooth', 'lantern_gland', leather)
    g.armour('buster', ('Big Head', 'Barrel Chest', 'Puffy Trousers', 'Pumped-Up Kicks'), puffer, skin('skin', 'skin', 'skin', 'skin', 'belly', 'belly'), four(PUF, puffer_hat, 'skin', 'belly', None, studs(PUF, 'spine', ((10, 9), (22, 9), (9.6, 15), (22.4, 15), (16, 12)), 1.5), studs(PUF, 'spine', ((9, 13), (22, 13), (9, 24), (23, 24)), 1.3), studs(PUF, 'spine', ((6, 10), (19, 7), (11, 20), (24, 17)), 1.5)), 'rude_quill', 'doubtful_fillet', leather)
    g.armour('atoll', ('Holiday Hat', 'Island Back', 'Grass Skirt', 'Turtle Flippers'), island, skin('sand', 'skin', 'skin', 'skin', 'rope', 'skin'), four(ISL, island_hat, 'shell', 'rope', 'skin', studs(ISL, 'flower', ((10, 8), (12.6, 10.6), (16, 11.6), (19.4, 10.6), (22, 8)), 1.8), rags(ISL, 'leaf'), studs(ISL, 'skin', tips, 2.8), 'skin'), 'island_shell', 'stubborn_coconut', leather)
    g.armour('tuskwell', ('Walrus Helm', 'Walrus Plate', 'Walrus Tassets', 'Walrus Sabatons'), knight, skin('steel', 'steel', 'hide', 'steel', 'gold', 'steel', 'steel'), four(KNI, knight_hat, 'steel', 'gold', None, lambda a: a.limb([(16, 9), (16, 23)], 2, tone(KNI, 'gold')).limb([(10.6, 14), (21.4, 14)], 2, tone(KNI, 'gold')), studs(KNI, 'steel', knees, 2.8), None, 'hide', 'steel'), 'walrus_ivory', 'knightly_whisker')
    g.armour('thermidor', ('Very Tall Toque', 'Chef\'s Whites', 'Apron and Tail', 'Shell Clogs'), chef, skin('white', 'white', 'dark', 'shell', 'dark', 'shell'), four(CHE, chef_hat, 'white', 'shell', 'shell', studs(CHE, 'gold', ((13, 12), (19, 12), (13, 16), (19, 16), (13, 20), (19, 20)), 1.3), None, None, 'dark', 'shell'), 'red_shell', 'secret_spice', leather)
    g.armour('plie', ('Opening Night Tiara', 'Borrowed Wings', 'Tutu', 'Pointe Shoes'), ballerina, skin('pink', 'down', 'down', 'pink', 'pink', 'down'), four(BAL, ballerina_hat, 'pink', 'silver', 'down', ruff(BAL, 'down'), rags(BAL, 'tulle', 6), studs(BAL, 'silver', ((8, 12), (21, 9)), 1.5), 'down', 'pink'), 'silk_ribbon', 'swan_quill', gold)
    dia = 'minecraft:diamond'
    g.armour('beamer', ('Light on Top', 'Tower Coat', 'Low Tide Trousers', 'Rocks for Shoes'), keeper, skin('red', 'white', 'rock', 'rock', 'brass', 'rock', 'white'), four(BEA, keeper_hat, 'red', 'white', 'rock', studs(BEA, 'lamp', ((16, 12), (16, 15), (16, 18)), 2), None, studs(BEA, 'barn', tips, 2), 'rock'), 'stubborn_brick', 'lens_shard', dia)
    g.armour('aurora', ('Two Left Ears', 'Both Their Coats', 'Twin Tails', 'Quick Quiet Paws'), twins, skin('fur', 'dusk', 'dusk', 'fur', 'plum', 'green'), four(TWI, twins_hat, 'fur', 'plum', 'green', ruff(TWI, 'plum'), rags(TWI, 'green'), studs(TWI, 'glowg', tips, 1.5), 'dusk', 'fur'), 'aurora_fur', 'boris_fur', dia)
    g.armour('woolworth', ('Tusks Out', 'Coat of Ages', 'Shaggy Breeches', 'Stompers'), mammoth, skin('wool', 'wool', 'dark', 'dark', 'gold', 'dark'), four(MAM, mammoth_hat, 'wool', 'gold', 'dark', ruff(MAM, 'dark'), rags(MAM, 'wool'), studs(MAM, 'snow', tips, 2.4), 'dark'), 'mammoth_wool', 'ice_tusk', dia)
    g.armour('jormungarry', ('Serpent Crown', 'Serpent Mail', 'Snake Eating Belt', 'World Steppers'), serpent, skin('scale', 'scale', 'scale', 'scale', 'belly', 'belly'), four(SRP, serpent_hat, 'scale', 'belly', 'fin', studs(SRP, 'belly', chest3, 3), rags(SRP, 'fin'), studs(SRP, 'fin', tips, 2.6)), 'world_scale', 'rude_fin', dia)
    g.armour('kraig', ('Head of Hands', 'Hug of the Deep', 'Seven More Legs', 'Sucker Steps'), kraken, skin('skin', 'skin', 'skin', 'skin', 'gold', 'cup'), four(KRK, kraken_hat, 'skin', 'gold', 'cup', studs(KRK, 'cup', ((11, 11), (14, 14), (17, 17), (20, 20)), 1.8), rags(KRK, 'skin', 12), studs(KRK, 'cup', tips, 2)), 'clingy_sucker', 'deep_ink', dia)
    g.armour('crocodial', ('Snap Back', 'Twelve O\'Clock Coat', 'Long Tails', 'Early Steps'), clock, skin('wood', 'skin', 'skin', 'skin', 'brass', 'pale'), four(CRO, clock_hat, 'wood', 'brass', 'skin', studs(CRO, 'dial', ((16, 15),), 4.4), rags(CRO, 'plate'), studs(CRO, 'tooth', tips, 1.8), 'skin'), 'handbag_leather', 'stopped_cog', dia)
    g.armour('mothership', ('Fuzzy Feelers', 'Cloak with a View', 'Silk Skirts', 'Soft Landings'), moth, skin('fur', 'fur', 'dark', 'dark', 'ruff', 'dark'), four(MOT, moth_hat, 'fur', 'ruff', 'dark', ruff(MOT, 'ruff'), rags(MOT, 'silk'), studs(MOT, 'spot', tips, 1.6), 'dark'), 'frost_silk', 'moth_dust', dia)
    g.armour('unsinkable', ('Small Ship, Worn as a Hat', 'Gunner\'s Greatcoat', 'Anchored Trousers', 'Sea Legs'), ship, skin('coat', 'coat', 'hull', 'hull', 'rope', 'coat'), four(SHI, ship_hat, 'coat', 'gold', 'hull', studs(SHI, 'gold', ((13, 12), (19, 12), (13, 16), (19, 16), (13, 20), (19, 20)), 1.4), rags(SHI, 'coat', 12), studs(SHI, 'gold', tips, 1.8), 'hull', 'hull'), 'haunted_plank', 'cannon_brass', dia)
    g.armour('proteus', ('Crown and Beard', 'Crab, Shark and Man', 'Eel Belt', 'Breaking Waves'), tides, skin('water', 'water', 'deep', 'water', 'gold', 'water'), four(TID, tides_hat, 'water', 'gold', 'deep', studs(TID, 'pearl', chest3, 1.8), rags(TID, 'foam'), studs(TID, 'foam', tips, 2.8), 'deep', 'water'), 'living_water', 'old_pearl', dia)
    for id, b in g.bosses.items():
        if 'armour' in b: b['repairs'][id] = [next(v for k, v in b['recipes'][-1]['key'].items() if k == 'M')]
