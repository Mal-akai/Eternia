"""Armour from the bosses of the land, ten sets. Called by bosses_land.py; shapes and paint: boss_armour.py."""
import math
from sculpt import ramp, arc
from boss_kit import Icon
from boss_armour import frame, coat, trousers, shoes
S, C = math.sin, math.cos
def M(line, kind='plate'): return (kind, ramp(line))
STRAW, GOLD, WOOD, ROPE, IVORY, MOSS = '5a3a12 83591c ad7d2a d2a341 ecc763 fae394 fff5c4', '6b3c0c 9c6114 cf9224 f0bf48 fce48c fff8cf', '22140c 3b2415 583820 79512f 9c7245 bf9762', '3a2a18 5f4729 88693f b08f5b d0b481', '6b5a40 9c8660 c9b48a ece0bb fffbe6', '16280f 25401a 3a5e25 557f34 77a34a a2c76b'
IRON = '25282f 3d434d 5d6672 848e99 b0b9c0 dde3e6'
def tone(mats, k): return mats[k][1]
def around(n, r, y, off=0., zr=None):
    for i in range(n): g = i * math.tau / n + off; yield g, (r * S(g), y, (zr or r) * C(g))

# ---------------------------------------------------------------- Scarecrow: straw hat, ruff and patches
HAY = {'straw': M(STRAW, 'fur'), 'hat': M('24160f 3e2818 5e4024 835d35 a8814d c9a86d', 'bark'), 'coat': M('2a1226 451d38 662c48 883f55 a85a61 c77f74', 'fur'), 'patch': M('1d3a3c 2c5a57 43807a 66a697 94c8b2'), 'sack': M('4a3523 6b4f34 8e6d49 ae8c62 caab80 e2c9a2', 'fur'), 'rope': M(ROPE, 'horn'), 'crow': M('0c0d14 171925 262a3b 3a4058 565f7d', 'fur'), 'gold': M(GOLD)}
def scarecrow():
    a = frame(HAY)
    for k in range(3): a.box('head', [-9, 30.4 + .03 * k, -9], [18, 1.1, 18], 'hat', [5, 30 * k, -4], (0, 31, 0))
    for k in range(2): a.box('head', [-4.8, 31.2 + .05 * k, -4.8], [9.6, 4, 9.6], 'hat', [3, 45 * k, -4], (0, 31, 0), t=.3)
    a.box('head', [-3.4, 35, -3.4], [6.8, 1.8, 6.8], 'hat', [-4, 20, -9], (0, 35, 0), t=.5); a.box('head', [-5.4, 31.6, -5.4], [10.8, 1.5, 10.8], 'patch', [3, 0, -4], (0, 31, 0))
    for g, p in around(9, 4.9, 30.8, .35): a.lock('head', p, 3.4, 4.6 if C(g) > -.5 else 1.6, 'straw', [-14, math.degrees(g) + 180, 0])
    a.horn('head', arc((5.4, 32, 1), (.4, 1, .3), (1, .5, .8), 4, 1.9), 1.7, .8, 'crow', flat=.3); a.horn('head', arc((5.4, 32, 2.4), (.2, 1, .5), (.5, .4, 1), 3, 1.7), 1.4, .7, 'crow', flat=.3)
    for g, p in around(10, 4.6, 25, 0, 3.2): a.lock('body', p, 3, 3.6, 'straw', [-34, math.degrees(g) + 180, 0], t=.4)
    a.box('body', [1, 15, -3.6], [3, 3.4, .7], 'patch', [0, 0, 9]); a.box('body', [-4, 18, 2.9], [3.4, 3.6, .7], 'patch', [0, 0, -7])
    for y in (16, 19): a.box('body', [-.7, y, -3.8], [1.4, 1.4, .8], 'gold', t=.5)
    a.leaves('arm_{s}', [3.2, 22, -3.5], [6.8, 4.4, 7], 'straw', [0, 0, -12], .4); a.box('arm_{s}', [2.9, 14.6, -3.1], [6.2, 1.4, 6.2], 'rope')
    for r in range(4): a.lock('arm_{s}', (6 + 2.9 * S(r * 1.57), 14.8, 2.9 * C(r * 1.57)), 4.6, 3.4, 'straw', [-10, r * 90 + 180, 0])
    a.box('waist', [-4.9, 11.6, -2.9], [9.8, 1.5, 5.8], 'rope')
    for g, p in around(8, 4.3, 12, .2, 2.7): a.lock('waist', p, 3, 3.6, 'straw', [-14, math.degrees(g) + 180, 0])
    a.box('leg_{s}', [.6, 6.4, -3], [3, 3, .7], 'patch', [0, 0, 7])
    a.box('boot_{s}', [-1.2, 5.4, -3.2], [6.3, 1.4, 6.4], 'rope')
    for r in range(4): a.lock('boot_{s}', (1.9 + 2.9 * S(r * 1.57), 8.2, 2.9 * C(r * 1.57)), 4.6, 3, 'straw', [-16, r * 90 + 180, 0])
    return a
def straw_hat():
    a = Icon(); a.ball(16, 20, 15.4, 5.6, tone(HAY, 'hat'), turn=-6, grain=1.4, t=-.2); a.poly([(8, 19), (9, 9), (14, 5), (22, 6), (24, 17), (16, 20)], tone(HAY, 'hat'), bulge=5, grain=1.3, t=.3); a.limb([(8.2, 17), (16, 18.8), (24, 15.6)], 2.6, tone(HAY, 'patch'))
    for x in (5, 9, 13, 18, 23, 27): a.limb([(x, 23), (x - .6, 29 - abs(x - 16) * .2)], [2.2, 1], tone(HAY, 'straw'), t=.4)
    return a.limb([(23, 15), (26, 8), (30, 4)], [3, 1], tone(HAY, 'crow'), t=.4)

# ---------------------------------------------------------------- Baron: a boar's mask pushed up, a mane and a signet belt
BOAR = {'fur': M('1c110e 32201a 4d3228 6b4838 89604a a87d60 c69c7c', 'fur'), 'mane': M('0f0b0e 1f171c 33272d 4a3a40 66535a', 'fur'), 'skin': M('5a2a2e 7f4244 a8605d c98479 e4ab9a f4cdbc'), 'tusk': M(IVORY, 'horn'), 'gold': M(GOLD), 'velvet': M('2a0f1c 481628 6c2036 8f3046 b04a5a', 'fur'), 'hoof': M('120e10 241c1e 3a2e30 54464a 75656a', 'horn')}
def baron():
    a = frame(BOAR); a.round(a.bar, 'head', (0, 30.6, 5), (0, 31, -4.6), 10.6, 7.4, 'fur', 0); a.round(a.bar, 'head', (0, 30.6, -4), (0, 30, -8.6), 6.4, 4.8, 'fur', 0, t=.3); a.box('head', [-2.8, 27.8, -10.2], [5.6, 4.2, 1.8], 'skin')
    for m in (1, -1): a.box('head', [m * 1.3 - .6, 29.4, -10.5], [1.2, 1.5, .8], 'mane', t=-1); a.horn('head', arc((m * 3, 28.6, -7.4), (m * .8, -.1, -.5), (m * .1, 1, -.3), 4, 1.5), 1.7, .8, 'tusk'); a.box('head', [m * 3.2 - .8, 32.6, -5.4], [1.6, 1.3, .9], 'gold', t=1); a.box('head', [m * 4.6 - 1.4, 33, 0], [2.8, 4, 1.2], 'fur', [-10, 0, -24 * m], t=.2)
    for i in range(6): a.horn('head', arc((0, 33.6 - i * i * .12, -3.4 + i * 2.1), (0, 1, .5), (0, .5, 1), 2, 2.2), 2.2, 1, 'mane', flat=1.3)
    for g, p in around(10, 5, 25.4, .1, 3.6): a.lock('body', p, 3.4, 4.6, 'mane', [-30, math.degrees(g) + 180, 0], t=.3)
    a.box('body', [-1.7, 20.6, -4], [3.4, 3.4, 1], 'gold', [0, 0, 45], t=.4); a.box('body', [-1, 21.3, -4.5], [2, 2, 1], 'velvet', [0, 0, 45], t=1)
    a.leaves('arm_{s}', [3, 21.6, -3.8], [7, 5, 7.6], 'mane', [0, 0, -14], .6); a.horn('arm_{s}', arc((8.6, 24.4, 0), (.8, .6, 0), (.1, 1, 0), 3, 1.5), 2, .9, 'tusk'); a.box('arm_{s}', [2.9, 13.6, -3.1], [6.2, 2, 6.2], 'gold')
    a.box('waist', [-5, 11.4, -3], [10, 2, 6], 'gold', t=-.3); a.box('waist', [-1.8, 10.8, -3.6], [3.6, 3.2, 1], 'skin', t=.3); a.box('waist', [-1, 11.6, -3.9], [.8, 1.4, .6], 'mane', t=-1, both=True)
    for g, p in around(8, 4.6, 11.8, .39, 2.8): a.lock('waist', p, 3.4, 4, 'fur', [-16, math.degrees(g) + 180, 0])
    a.box('boot_{s}', [-.9, 0, -4.6], [2.6, 2.6, 3], 'hoof', [0, 6, 0]); a.box('boot_{s}', [2.1, 0, -4.6], [2.6, 2.6, 3], 'hoof', [0, -6, 0])
    for r in range(4): a.lock('boot_{s}', (1.9 + 2.9 * S(r * 1.57), 6.4, 2.9 * C(r * 1.57)), 5, 3.6, 'fur', [-14, r * 90 + 180, 0], t=.3)
    return a
def boar_mask():
    a = Icon(); f = tone(BOAR, 'fur')
    for m in (-1, 1): a.poly([(16 + m * 6, 9), (16 + m * 14, 2), (16 + m * 13, 12)], f, bulge=2.5, t=-.4)
    for x, y in ((10, 7), (13, 4), (16, 2.6), (19, 4), (22, 7)): a.limb([(16 + (x - 16) * .6, 11), (x, y)], [4, 1.4], tone(BOAR, 'mane'), t=.4)
    a.ball(16, 16, 11, 9.6, f, grain=1.5); a.ball(16, 22.6, 6.6, 5.4, tone(BOAR, 'skin'))
    for m in (-1, 1): a.ball(16 + m * 2.4, 22.6, 1.1, 1.9, tone(BOAR, 'mane'), t=-1.5, edge=0); a.limb([(16 + m * 6, 25), (16 + m * 11, 24), (16 + m * 12, 17.6)], [3, 1], tone(BOAR, 'tusk'), t=.4); a.ball(16 + m * 5.6, 13.6, 2, 1.6, tone(BOAR, 'gold'), t=.6)
    return a

# ---------------------------------------------------------------- Bog: a frog's hood with eyes of its own, moss and cattails
BOG = {'skin': M('101a12 1d2e1d 31482a 4a6638 678549 8aa563 b3c78a', 'scale'), 'belly': M('5e5a36 7f7a4a a39c62 c4bd82 dfd9a6 f2eecb', 'scale'), 'wart': M('3a2a18 5f4426 8a6434 b58a4a d9b46e'), 'moss': M(MOSS, 'leaf'), 'eye': M('5a2c04 a85a08 e8981c ffcb48 fff0a0', 'eye'), 'reed': M('2c1a10 4a2e1c 6e482c 946842', 'fur'), 'stem': M('25401a 3a5e25 557f34 77a34a', 'bark')}
def bog():
    a = frame(BOG); a.round(a.bar, 'head', (0, 30.4, 5), (0, 30.4, -5.6), 11.6, 7.6, 'skin', 0); a.box('head', [-5.6, 27.2, -6.4], [11.2, 1.4, 11], 'belly')
    for m in (1, -1): a.box('head', [m * 3.8 - 2.3, 32.6, -4.8], [4.6, 4.2, 4.6], 'skin', t=.3); a.box('head', [m * 3.8 - 1.7, 33.2, -5.3], [3.4, 2.8, 1], 'eye', slit=0); a.box('head', [m * 3.8 - 1.5, 34.3, -5.6], [3, .8, .6], 'skin', t=-2.5); a.box('head', [m * 3.8 - 2.5, 35.8, -5.5], [5, 1.3, 4.4], 'skin', [0, 0, -10 * m], t=.7)
    for x, z in ((0, 2), (-3, 3.4), (4, 1.4)): a.box('head', [x - .9, 33.6, z], [1.8, 1.1, 1.8], 'wart')
    a.leaves('head', [-4.6, 31.6, 1.4], [9.2, 3.6, 4.6], 'moss', t=.4)
    a.leaves('body', [-6, 21.4, -.6], [12, 4.2, 5], 'moss', t=.2)
    for x, l in ((-3.4, 11), (0, 13), (3.4, 10)): a.lock('body', (x, 22.6, 3.9), 4.2, l, 'moss', [7, 0, 0])
    for x, h in ((-3, 7), (-1, 9.5)): a.bar('body', (x, 20, 4.4), (x * 1.9, 20 + h, 6), .7, .7, 'stem'); a.bar('body', (x * 1.9, 20 + h, 6), (x * 2.2, 23.4 + h, 6.5), 1.7, 1.7, 'reed')
    a.box('body', [-3, 13.4, -3.7], [6, 7.4, .9], 'belly', t=.2)
    a.round(a.bar, 'arm_{s}', (6.2, 24, 3.2), (6.2, 24, -3.2), 6.8, 4, 'skin', 0, t=.2); a.box('arm_{s}', [6, 25.4, -1.2], [2, 1.2, 2], 'wart'); a.box('arm_{s}', [7.6, 23.6, 1], [1.5, 1.5, 1.5], 'wart')
    a.box('waist', [-4.9, 11.6, -2.9], [9.8, 1.6, 5.8], 'stem')
    for g, p in around(8, 4.4, 12, .2, 2.8): a.lock('waist', p, 3.4, 4.6, 'moss', [-14, math.degrees(g) + 180, 0])
    for x in (-2.2, 1.9, 6): a.bar('boot_{s}', (1.9, .7, -1), (1.9 + (x - 1.9) * .7, .5, -6.4), 1.6, 1, 'skin', t=.3); a.box('boot_{s}', [1.9 + (x - 1.9) * .75 - .9, 0, -7.6], [1.8, 1.4, 1.8], 'wart')
    a.box('boot_{s}', [-.8, .2, -5.4], [5.4, .5, 4], 'belly', t=-.5); a.leaves('boot_{s}', [-1.6, 4.6, -3.5], [7, 3, 7], 'moss', t=.3)
    return a
def frog_hood():
    a = Icon(); k = tone(BOG, 'skin')
    for m in (-1, 1): a.ball(16 + m * 8, 9, 5.6, 5.6, k); a.ball(16 + m * 8, 9.6, 3.5, 3.3, tone(BOG, 'eye'), t=.4); a.limb([(16 + m * 10.6, 9.8), (16 + m * 5.6, 9.8)], 1.4, tone(BOG, 'skin'), t=-3, edge=0)
    a.poly([(3, 18), (6, 11), (16, 9.4), (26, 11), (29, 18), (28, 27), (23, 30), (22, 23), (10, 23), (9, 30), (4, 27)], k, bulge=5, grain=1.5); a.limb([(4, 20), (10, 21.4), (22, 21.4), (28, 20)], 2.2, tone(BOG, 'belly'))
    for x, y in ((12, 13), (19, 15), (23, 25)): a.ball(x, y, 1.6, 1.4, tone(BOG, 'wart'))
    return a.ball(16, 9.6, 4.6, 2, tone(BOG, 'moss'), t=.6, grain=1.5)

# ---------------------------------------------------------------- Gunslinger: cowboy hat, spines and spurs
PETE = {'green': M('10261a 1b3f28 2b5c38 41794a 5f9a60 88bb7e b5d9a3', 'bark'), 'spine': M('5a4630 8f7448 c4a86e e9d6a0 fff6d8', 'horn'), 'bloom': M('7a1434 b5244c e84a6e ff86a0 ffc8d2', 'leaf'), 'felt': M('2a1810 46291a 6a4028 8f5b3a b27a50 d09c70', 'fur'), 'gold': M(GOLD), 'red': M('4a0e14 7c1a20 ab2c2c d14c3e ec7c62', 'fur'), 'heart': M('b36a08 e49a1a ffc83e ffe88a')}
def gunslinger():
    a = frame(PETE)
    for k in range(2): a.box('head', [-6.4, 30.6 + .04 * k, -8], [12.8, 1.2, 16], 'felt', [2, 24 * k - 12, 0], (0, 31, 0))
    a.box('head', [5.6, 30.6, -7], [4.2, 1.2, 14], 'felt', [0, 0, 32], (5.8, 31, 0), both=True, t=.3); a.box('head', [-4.8, 31.4, -5], [9.6, 4, 10], 'felt', t=.2); a.box('head', [.4, 34.6, -4.6], [4, 2.4, 9.2], 'felt', [0, 0, -12], both=True, t=.5); a.box('head', [-5.2, 31.6, -5.4], [10.4, 1.5, 10.8], 'red'); a.box('head', [-1.2, 31.2, -6], [2.4, 2.4, .8], 'gold', [0, 0, 45], t=.6)
    for i in range(5): g = i * math.tau / 5; a.box('head', [5.2, 31.4 + 1.5 * S(g), 1 + 1.5 * C(g)], [.9, 1.9, 1.9], 'bloom', [math.degrees(g), 0, 0], t=.4)
    a.box('head', [5.5, 31.9, 1.4], [1, 1.1, 1.1], 'heart', t=.5)
    a.box('body', [-4.6, 22.6, -3.8], [9.2, 2.6, 7.6], 'red'); a.box('body', [-3, 19.6, -4.1], [6, 3.6, .7], 'red', t=.3); a.box('body', [-1.8, 17.6, -4.1], [3.6, 2.2, .7], 'red', t=-.2)
    for x in (-3.4, 0, 3.4): a.box('body', [x - .7, 12.6, 2.8], [1.4, 11, 1], 'green', t=.6)
    for x, y in ((-3.4, 21), (3.4, 18), (0, 15.6), (-3.4, 14.6), (3.4, 13)): a.horn('body', [(x, y, 3.6), (x, y + .4, 5.8)], .9, .5, 'spine')
    for y in (19, 16, 13.6): a.horn('body', [(4, y, -3), (5, y + .3, -4.6)], .8, .5, 'spine', both=True)
    for z in (-2, 0, 2): a.box('arm_{s}', [5, 24.4, z - .7], [4.6, 1.4, 1.4], 'green', t=.6); a.horn('arm_{s}', [(8.8, 24.8, z), (10.8, 26.4, z * 1.4)], 1, .5, 'spine'); a.horn('arm_{s}', [(8.8, 20, z), (10.6, 20.4, z * 1.3)], .9, .5, 'spine')
    a.box('arm_{s}', [2.9, 13.8, -3.1], [6.2, 2, 6.2], 'felt')
    a.box('waist', [-5, 11, -3], [10, 2, 6], 'felt', [0, 0, 4]); a.box('waist', [-1.6, 10.6, -3.7], [3.2, 2.8, .9], 'gold', t=.4); a.box('waist', [4.2, 7, -2], [1.4, 5, 3.6], 'felt', [0, 0, 8], t=.3); a.box('waist', [4.8, 10.6, -1.2], [1.3, 2.6, 1.6], 'spine')
    for i in range(4): a.box('waist', [-4.6 + i * .9, 11.4, -3.5], [.6, 1.4, .7], 'gold', t=1)
    a.box('boot_{s}', [-.8, 0, 2.6], [5.4, 1.8, 1.4], 'gold'); a.box('boot_{s}', [1.4, .2, 3.8], [1, 2.6, 2.6], 'gold', [45, 0, 0], t=.6); a.box('boot_{s}', [-1.1, 6.2, -3.1], [6, 1.6, 6.2], 'felt', t=.4)
    return a
def cowboy():
    a = Icon(); f = tone(PETE, 'felt'); a.poly([(1, 15), (5, 16.6), (16, 18), (27, 16.6), (31, 15), (30, 21), (23, 25.6), (9, 25.6), (2, 21)], f, bulge=3.5, grain=.8, t=-.2); a.poly([(8, 20), (9, 8), (12.6, 5), (16, 7.4), (19.4, 5), (23, 8), (24, 20), (16, 22)], f, bulge=5, grain=.8, t=.3)
    a.limb([(8, 18), (16, 20), (24, 18)], 3, tone(PETE, 'red')); a.ball(16, 19.6, 2.1, 2.1, tone(PETE, 'gold'), t=.6)
    for k in range(5): g = k * math.tau / 5; a.ball(24.4 + 2.2 * C(g), 17 + 2.2 * S(g), 1.7, 1.5, tone(PETE, 'bloom'), t=.4)
    return a.ball(24.4, 17, 1.1, 1.1, tone(PETE, 'heart'), t=1)

# ---------------------------------------------------------------- Tower: stones on stones, runes between them
ROCK = {'slab': M('262a30 3a4047 525a62 6d767e 8b949a aab2b5 cbd1d0'), 'warm': M('33291f 4d3f31 6b5946 8a755d a99377 c6b295 e2d2b6'), 'pale': M('3f4440 5b625b 7b837a 9ba399 bbc2b5 d9ddd0'), 'moss': M(MOSS, 'leaf'), 'rune': M('0f5a52 1c8f7c 36c9a6 7cf0cc ccffec', 'glow')}
def tower():
    a = frame(ROCK)
    def stone(b, x, y, z, r, h, mat, yaw=0, t=0, **k):
        for i, (w, q) in enumerate(((1, .7), (.8, 1))): a.box(b, [x - r * w, y - h * q / 2, z - r * w], [2 * r * w, h * q, 2 * r * w], mat, [0, yaw + 45 * i, 0], (x, y, z), t=t + .2 * i, **k)
    a.box('head', [-5.4, 29.6, -5.4], [10.8, 3.4, 10.8], 'slab'); a.box('head', [-5.5, 27, -1], [11, 3, 6.5], 'slab', t=-.3); a.box('head', [-1, 26.4, -5.7], [2, 4, 1.2], 'slab', t=.4); a.box('head', [-4, 30.6, -5.8], [8, .9, .8], 'rune')
    stone('head', .4, 34.2, 0, 4, 2.6, 'warm', 12); stone('head', -.3, 36.4, .2, 2.9, 2.2, 'pale', 40); stone('head', .3, 38.2, 0, 1.8, 1.8, 'slab', 65, .4); a.leaves('head', [-5.8, 31.6, 1], [5, 3, 5], 'moss', t=.3)
    a.box('body', [-4.4, 18, -4.1], [8.8, 5.4, 1.4], 'slab', t=.2); a.box('body', [-3.6, 13, -3.9], [7.2, 4.4, 1.2], 'warm'); a.box('body', [-.5, 19, -4.5], [1, 3.6, .8], 'rune'); a.box('body', [-1.8, 20.3, -4.5], [3.6, 1, .8], 'rune'); a.box('body', [-4, 15, 2.6], [8, 8, 1.8], 'pale')
    stone('arm_l', 7, 24.6, 0, 3.9, 3.4, 'slab', 10); stone('arm_l', 7.6, 27, .2, 2.7, 2.2, 'warm', 35); stone('arm_r', -7, 24.6, 0, 3.9, 3.4, 'pale', -14); stone('arm_r', -7.5, 27, -.2, 2.5, 2.2, 'slab', 20); a.leaves('arm_r', [-9.4, 25.4, 0], [4, 2.8, 4], 'moss', t=.3)
    a.box('arm_{s}', [2.8, 13, -3.2], [6.4, 3.6, 6.4], 'warm', [0, 0, 2]); a.box('arm_{s}', [8.9, 13.8, -1.2], [.8, 2, 2.4], 'rune')
    a.box('waist', [-5, 11, -3.1], [10, 2.4, 6.2], 'warm'); a.box('waist', [-1.6, 10.4, -3.8], [3.2, 3.4, 1], 'pale', t=.3); a.box('leg_{s}', [0, 4.8, -3.2], [3.8, 3.4, 1.2], 'pale', [0, 0, 3])
    a.box('boot_{s}', [-1.2, 0, -4.4], [6.2, 2.8, 7.4], 'slab', t=.1); a.box('boot_{s}', [-1, 4.6, -3], [5.8, 2, 6], 'warm', [0, 4, 0])
    return a
def cairn_helm():
    a = Icon(); a.poly([(4, 15), (28, 15), (29, 25), (25, 30), (21, 30), (20, 23), (17.4, 23), (17, 27), (15, 27), (14.6, 23), (12, 23), (11, 30), (7, 30), (3, 25)], tone(ROCK, 'slab'), bulge=3.4, grain=1); a.limb([(7, 18.6), (25, 18.6)], 1.6, tone(ROCK, 'rune'), t=.6, edge=0)
    a.ball(16, 12, 9.4, 3.6, tone(ROCK, 'warm'), grain=1); a.ball(15.4, 7.6, 6.4, 2.9, tone(ROCK, 'pale'), grain=1); a.ball(16.4, 3.8, 3.6, 2.3, tone(ROCK, 'slab'), t=.4); return a.ball(7.4, 13.6, 3.6, 2, tone(ROCK, 'moss'), t=.6, grain=1.6)

# ---------------------------------------------------------------- Mane: a ring of petals, golden mail and fluff
LION = {'fur': M('4a2c10 74481a 9f6a26 c89038 e2b254 f2d07e fdeab0', 'fur'), 'petal': M('8a5206 c07e0c eaa81c ffcf3c ffe97e fff8c4', 'leaf'), 'fluff': M('8f98a8 b4bcc8 d4dbe2 ecf1f4 ffffff', 'fur'), 'gold': M(GOLD), 'green': M(MOSS, 'leaf'), 'claw': M(IVORY, 'horn')}
def mane():
    a = frame(LION); a.box('head', [-5.3, 30.4, -5.3], [10.6, 2.9, 10.6], 'fur', t=.2); a.box('head', [-5.4, 29.6, -5.6], [10.8, 1.4, 1.2], 'gold', t=.3); a.box('head', [-1.2, 29.3, -6.2], [2.4, 2.4, 1], 'gold', [0, 0, 45], t=.8)
    for n, r, l, z, off in ((14, 5.4, 4.4, -2.6, 0), (14, 5, 5.8, -.8, .22)):
        for i in range(n):
            g = i * math.tau / n + off
            if C(g) > -.8: a.box('head', [-1.4, 28.6 + r, z], [2.8, l, .7], 'petal', [-14, 0, math.degrees(g)], (0, 28.6, z), t=.4 - .8 * (z > -2))
    for m in (1, -1): a.box('head', [m * 4 - 1.5, 33, -1.6], [3, 2.8, 1.4], 'fur', [0, 0, -14 * m], t=.4)
    for g, p in around(10, 4.8, 25.2, .1, 3.5): a.lock('body', p, 3.4, 4.8, 'fluff', [-32, math.degrees(g) + 180, 0])
    a.box('body', [-1.5, 17, -3.9], [3, 3, .9], 'gold', [0, 0, 45], t=.5)
    for i in range(8): g = i * math.tau / 8; a.box('body', [2.3 * S(g) - .8, 18.5 + 2.3 * C(g) - .8, -3.7], [1.6, 1.6, .7], 'petal', [0, 0, math.degrees(-g)], t=.4)
    a.leaves('arm_{s}', [3.2, 22.2, -3.5], [6.8, 4.4, 7], 'fluff', [0, 0, -12], .2); a.box('arm_{s}', [2.9, 13.4, -3.1], [6.2, 2.2, 6.2], 'gold')
    for z in (-2, 0, 2): a.horn('arm_{s}', [(7.6, 13, z), (8.6, 11, z), (8.2, 9.6, z)], 1, .5, 'claw')
    a.box('waist', [-5, 11.4, -3], [10, 1.9, 6], 'gold', t=-.2); a.horn('waist', arc((0, 12, 3), (0, -.6, .9), (.3, .5, .6), 7, 1.7), 1.7, 1.2, 'fur'); a.leaves('waist', [-.4, 8.4, 11], [4, 4, 4], 'petal', t=.4)
    a.leaves('boot_{s}', [-1.5, 5, -3.4], [6.8, 3, 6.8], 'fluff')
    for x in (.1, 1.9, 3.7): a.horn('boot_{s}', [(x, 1, -2.8), (x, .7, -4.8)], 1.2, .7, 'claw')
    return a
def petal_crown():
    a = Icon()
    for r, n, l, t in ((10.6, 12, 4.6, -.5), (8.4, 12, 4.2, .4)):
        for k in range(n): g = k * math.tau / n + (r > 9) * .26; a.ball(16 + r * C(g), 15 + r * S(g), l, 2, tone(LION, 'petal'), turn=math.degrees(g), t=t)
    a.poly([(8, 13), (11, 7), (16, 5.4), (21, 7), (24, 13), (23.6, 24), (20, 25), (19.6, 17), (12.4, 17), (12, 25), (8.4, 24)], tone(LION, 'fur'), bulge=4, grain=1.2); a.limb([(8.4, 14), (16, 15.6), (23.6, 14)], 2.4, tone(LION, 'gold')); return a.ball(16, 15, 2, 2, tone(LION, 'gold'), t=1)

# ---------------------------------------------------------------- Night owl: a hood that looks at people
OWL = {'fur': M('160f14 281c22 3e2c30 584042 745a56 947a70 b49c8c', 'fur'), 'down': M('6a5a54 928074 b8a694 d8cab4 f0e8d4', 'fur'), 'feather': M('1a1c2e 2c3048 444a68 626a8a 8a92ae b4bcd0'), 'bar': M('3a2418 5c3c26 84583a ac7e54 d0a87a'), 'beak': M('3a2c14 6a5222 a0803a d0ae5c f2dc98', 'horn'), 'eye': M('7a3c04 c87408 ffb420 ffdc5a fff6b8', 'eye')}
def owl():
    a = frame(OWL); a.round(a.bar, 'head', (0, 30.4, 5.2), (0, 30.6, -5.2), 11.4, 7.6, 'fur', 0)
    for m in (1, -1):
        for i in range(8): g = i * math.tau / 8; a.box('head', [m * 2.9 + 2.2 * S(g) - .9, 31.2 + 2.2 * C(g) - .9, -6.2], [1.8, 1.8, .9], 'down', [0, 0, -math.degrees(g)])
        a.box('head', [m * 2.9 - 1.5, 29.7, -6.7], [3, 3, 1.1], 'eye', slit=0); a.box('head', [m * 2.9 - .6, 30.6, -7], [1.2, 1.3, .6], 'feather', t=-2)
        a.horn('head', arc((m * 1, 32.6, -6), (m * .9, .5, .1), (m * .9, 1, .7), 5, 1.9), 2, .9, 'feather', flat=.6, t=.3)
    a.horn('head', [(0, 30.6, -6.2), (0, 29.2, -7.8), (0, 27.4, -7.4)], 2, .8, 'beak')
    for row, (y, l, n) in enumerate(((23.6, 6, 5), (19.4, 6.4, 4), (15, 7, 3))):
        for i in range(n): x = (i - (n - 1) / 2) * 2.7; a.lock('body', (x, y, 4.1 - .3 * row), 3, l, ('feather', 'bar', 'fur')[row], [8, 0, 3 * x / 2], t=.4)
    for g, p in around(9, 4.6, 25, .1, 3.4): a.lock('body', p, 3.4, 3.8, 'down', [-34, math.degrees(g) + 180, 0])
    for row, (y, l) in enumerate(((25.4, 5), (22.4, 5.4), (19, 5))):
        for z in (-2.4, 0, 2.4): a.box('arm_{s}', [9.1 + .1 * row, y - l, z - 1.3], [.5, l, 2.6], ('feather', 'bar', 'fur')[row], [0, 0, 10 - 2 * row], (9.2, y, z), t=.3 if z else 0, cut=1)
    a.box('arm_{s}', [3.2, 24.6, -3.2], [6.4, 1.6, 6.4], 'feather', [0, 0, -8], t=.5)
    a.box('waist', [-4.9, 11.6, -2.9], [9.8, 1.6, 5.8], 'bar')
    for g, p in around(8, 4.4, 12, .2, 2.8): a.lock('waist', p, 3.4, 4.8, 'feather' if C(g) < 0 else 'fur', [-14, math.degrees(g) + 180, 0], t=.2)
    for x in (-.4, 1.9, 4.2): a.horn('boot_{s}', [(x, 1.2, -2.6), (x + (x - 1.9) * .2, 1.4, -4.4), (x + (x - 1.9) * .3, .2, -6)], 1.5, .7, 'beak')
    for r in range(4): a.lock('boot_{s}', (1.9 + 2.9 * S(r * 1.57), 7, 2.9 * C(r * 1.57)), 5, 4, 'down', [-12, r * 90 + 180, 0])
    return a
def owl_hood():
    a = Icon(); a.poly([(3, 3), (10, 8), (22, 8), (29, 3), (28.6, 15), (28, 26), (23, 30), (21.6, 24), (10.4, 24), (9, 30), (4, 26), (3.4, 15)], tone(OWL, 'fur'), bulge=5, grain=1.5)
    for m in (-1, 1): a.ball(16 + m * 5.6, 14.6, 5, 4.8, tone(OWL, 'down'), grain=1); a.ball(16 + m * 5.6, 14.6, 3.2, 3.2, tone(OWL, 'eye'), t=.3); a.ball(16 + m * 5.6, 14.6, 1.2, 1.4, tone(OWL, 'feather'), t=-3, edge=0); a.limb([(16 + m * 13, 3), (16 + m * 6, 8), (16, 12)], [3, 1.6], tone(OWL, 'feather'), t=.4)
    return a.poly([(14, 17), (18, 17), (16, 23)], tone(OWL, 'beak'), bulge=2)

# ---------------------------------------------------------------- Parasol: an umbrella for a hat, petals for sleeves
PARA = {'paper': M('5a1020 8a1c30 b83044 dc4e5c f27e80 ffb4ac'), 'cream': M('8a7458 b89e7a dcc6a0 f2e4c4 fffaea'), 'rib': M('2c1a10 4a2e1c 6e482c 946842 b88c60 d8b488', 'bark'), 'gold': M(GOLD), 'cloth': M('1c2242 2c3668 44528e 6676b4 92a2d4 c0cbee', 'fur'), 'petal': M('a84070 d86a98 f79abf ffc6dc ffeaf2', 'leaf')}
def parasol():
    a = frame(PARA); n = 12
    for i in range(n):
        g = i * math.tau / n; out = lambda r, y: (r * S(g), y, r * C(g)); a.bar('head', out(1, 36.6), out(6.6, 33.2), 3.2, .7, 'paper' if i % 2 else 'cream', roll=0, t=.4); a.bar('head', out(5.6, 33.7), out(11, 30.2), 5.4, .7, 'paper' if i % 2 else 'cream', t=0); a.bar('head', out(1, 35.9), out(11.4, 29.4), .6, .6, 'rib')
        if i % 3 == 0: a.bar('head', out(11.2, 29.8), out(11.2, 27), .5, .5, 'gold'); a.box('head', [11.2 * S(g) - .9, 25.6, 11.2 * C(g) - .9], [1.8, 1.8, 1.8], 'petal', [0, math.degrees(g), 45])
    a.box('head', [-1.1, 36, -1.1], [2.2, 2.6, 2.2], 'gold'); a.box('head', [-4.9, 30, -4.9], [9.8, 1.4, 9.8], 'cloth')
    a.box('body', [-4.5, 13, -3.6], [3.4, 11.4, .8], 'cloth', [0, 0, -14], t=.5); a.box('body', [1, 13, -3.8], [3.4, 11.4, .8], 'cream', [0, 0, 14]); a.box('body', [-4.8, 12.6, -3.5], [9.6, 4.6, 7], 'paper', t=-.2); a.box('body', [-3.4, 12.6, 3.4], [6.8, 6, 2.4], 'paper', t=.3); a.box('body', [-3.4, 15, 3], [6.8, 1.2, 3.2], 'gold')
    for s in (1, -1): a.box('arm_l' if s > 0 else 'arm_r', [4.4 if s > 0 else -7.6, 8.6, -1.4], [3.2, 8, 6.6], 'cloth', [14, 0, 0], (6 * s, 16, 0)); a.box('arm_l' if s > 0 else 'arm_r', [4.2 if s > 0 else -7.8, 8.2, -1.6], [3.6, 1.4, 7], 'petal', [14, 0, 0], (6 * s, 16, 0))
    a.box('arm_{s}', [8.9, 19, -1.6], [.6, 3.2, 3.2], 'petal', [45, 0, 0], t=.4)
    for i, x in enumerate((-3.6, 0, 3.6)): a.box('waist', [x - 2, 3.4, 2.5], [4, 8.6, .7], 'cloth', [7, 0, x], (x, 12, 2.6), t=.3 * (i % 2)); a.box('waist', [x - 2, 3.2, 2.4], [4, 1.5, 1], 'petal', [7, 0, x], (x, 12, 2.6))
    for x in (-3.4, 3.4): a.box('waist', [x - 1.8, 4.4, -3.3], [3.6, 7.6, .7], 'cloth', [-7, 0, x], (x, 12, -2.8), t=.2)
    a.box('boot_{s}', [-1, .2, -3.8], [5.8, 1.2, 7.4], 'rib', t=.5); a.box('boot_{s}', [-.8, -1.4, -2.4], [5.4, 1.8, 1.3], 'rib'); a.box('boot_{s}', [-.8, -1.4, 1.2], [5.4, 1.8, 1.3], 'rib'); a.bar('boot_{s}', (1.9, 2.6, -3.4), (-.9, 3.6, 1.4), 1, .8, 'paper', t=.5); a.bar('boot_{s}', (1.9, 2.6, -3.4), (4.7, 3.6, 1.4), 1, .8, 'paper', t=.5)
    return a
def kasa():
    a = Icon(); n = 7
    for k in range(n): x0, x1 = 1 + k * 30 / n, 1 + (k + 1) * 30 / n; f = lambda x: 21 + 3.4 * (1 - ((x - 16) / 15) ** 2); a.poly([(15 + k * .3, 4), (15.6 + k * .3, 4), (x1, f(x1)), (x0, f(x0))], tone(PARA, 'paper' if k % 2 else 'cream'), bulge=2.6, t=.4 - .25 * k)
    for x in (4, 28): a.limb([(x, 21.6), (x, 25)], 1.2, tone(PARA, 'gold'), edge=0); a.ball(x, 26.6, 2.1, 2, tone(PARA, 'petal'))
    a.limb([(10, 25), (12, 29), (16, 30), (20, 29), (22, 25)], 1.6, tone(PARA, 'cloth')); return a.ball(16, 3.6, 2.4, 2.2, tone(PARA, 'gold'), t=.5)

# ---------------------------------------------------------------- Garden: a bonnet with teeth, leaves and vines
SNAP = {'stem': M('12240e 20401a 345f28 4e8038 70a450 9cc878', 'bark'), 'leaf': M('123218 1e5226 2e7436 4a984a 74bc68 a8dc96', 'leaf'), 'petal': M('5a0e3a 8e1a58 c2307a e85a9c ff92bc ffd0de', 'leaf'), 'lip': M('a84a0a d87a14 f8a82e ffd060 fff0aa', 'leaf'), 'tooth': M(IVORY, 'horn'), 'pearl': M('8a84b0 b8b2d8 e0dcf4 ffffff')}
def garden():
    a = frame(SNAP); a.round(a.bar, 'head', (0, 31.6, 5), (0, 32, -6), 11.8, 6.4, 'petal', 0); a.box('head', [-6, 29.4, -8], [12, 1.8, 5], 'lip', [-6, 0, 0], t=.2)
    for i in range(6): x = -4.5 + i * 1.8; a.horn('head', [(x, 29.4, -7.2), (x, 27.6, -7.6)], 1.3, .6, 'tooth')
    for m in (1, -1): a.box('head', [m * 3 - 1.6, 33.4, -6.3], [3.2, 1.4, 1], 'tooth', [0, 0, -10 * m], t=.4); a.box('head', [m * 3 - .6, 33.5, -6.6], [1.2, 1.2, .7], 'stem', t=-2)
    for m in (1, -1):
        for k in range(3): a.horn('head', [(m * (1.8 + k * 1.3), 34.6, -6), (m * (2.2 + k * 1.8), 36.2, -7)], .7, .5, 'stem', t=-1.5)
    for i, (x, r) in enumerate(((-4, 24), (0, 0), (4, -24))): a.box('head', [x - 2.2, 33.6, 1], [4.4, 5, 1], 'petal', [-24, 0, r], (x, 33.6, 1.4), t=.5); a.box('head', [x - 2.2, 29, 5], [4.4, 5, 1], 'leaf', [20, 0, r / 2], (x, 34, 5))
    for i in range(9): g = (i - 4) * .42; a.box('body', [4.6 * S(g) - .9, 23.4 - 2.4 * C(g), -4 - .2 * (i % 2)], [1.8, 1.8, 1.6], 'pearl', [0, 0, 20 * i])
    a.box('body', [-1.2, 18.8, -4.5], [2.4, 2.4, 1.6], 'petal', [0, 0, 45], t=.6)
    for g, p in around(8, 5, 25, .2, 3.6): a.lock('body', p, 4, 4.6, 'leaf', [-44, math.degrees(g) + 180, 0], t=.3)
    a.horn('body', arc((-4, 13, 3.3), (1, .6, 0), (.6, 1, 0), 6, 1.9), 1.3, .8, 'stem')
    a.leaves('arm_{s}', [3.2, 22.4, -3.5], [6.8, 4, 7], 'petal', [0, 0, -12], .3)
    for i in range(7): g = i * 1.1; a.bar('arm_{s}', (6 + 3.3 * S(g), 21 - i * 1.25, 3.3 * C(g)), (6 + 3.3 * S(g + 1.1), 19.75 - i * 1.25, 3.3 * C(g + 1.1)), 1, 1, 'stem', .3); a.horn('arm_{s}', [(6 + 3.5 * S(g), 21 - i * 1.25, 3.5 * C(g)), (6 + 5 * S(g), 21.6 - i * 1.25, 5 * C(g))], .9, .4, 'tooth')
    for row, (r, y, l, mat, o) in enumerate(((4.9, 12.4, 7, 'leaf', 0), (4.5, 12.8, 5, 'petal', .35))):
        for g, p in around(9, r, y, o, r * .66): a.lock('waist', p, 4, l, mat, [-22 + 6 * row, math.degrees(g) + 180, 0], t=.2)
    a.box('waist', [-4.9, 12, -2.9], [9.8, 1.4, 5.8], 'stem')
    a.leaves('boot_{s}', [-1.5, 4.8, -3.4], [6.8, 3, 6.8], 'leaf'); a.horn('boot_{s}', arc((1.9, 1, -2.6), (0, .1, -1), (0, 1, .2), 4, 1.4), 2, .9, 'petal', t=.3)
    return a
def bonnet():
    a = Icon(); p = tone(SNAP, 'petal')
    for x, y, r in ((6, 9, -30), (16, 5.6, 0), (26, 9, 30)): a.ball(x, y, 4.4, 5.6, p, turn=r, t=.4)
    a.poly([(3, 17), (6, 9), (16, 6.6), (26, 9), (29, 17), (28, 26), (24, 29), (22.6, 22), (9.4, 22), (8, 29), (4, 26)], p, bulge=5, grain=1.2); a.limb([(3.6, 19), (10, 21), (22, 21), (28.4, 19)], 3, tone(SNAP, 'lip'))
    for x in (8, 12, 16, 20, 24): a.poly([(x - 1.7, 21.6), (x + 1.7, 21.6), (x, 26)], tone(SNAP, 'tooth'), bulge=1.4)
    for m in (-1, 1): a.ball(16 + m * 5.4, 14, 2.4, 1.6, tone(SNAP, 'tooth'), t=.6); a.ball(16 + m * 5.4, 14, 1, 1.1, tone(SNAP, 'stem'), t=-2, edge=0)
    return a

# ---------------------------------------------------------------- Maestro: a tall morel, tails and a bow tie
ORCH = {'cap': M('24140c 3e2414 5e3a20 845632 aa7a4c d0a474 eccb9e', 'scale'), 'pit': M('120a08 20120c 301c12 42281a'), 'flesh': M('6e5a44 9a8462 c4ae86 e4d4ae f8efd4', 'fur'), 'coat': M('0c0c18 16182a 242842 383e60 545c84 7c86ac', 'fur'), 'shirt': M('9a9aa4 c2c2ca e4e4ea ffffff', 'fur'), 'red': M('4a0e14 7c1a20 ab2c2c d14c3e ec7c62', 'fur'), 'gold': M(GOLD), 'spore': M('1c6a48 2c9a68 48d08c 90f4b8 d8ffe4', 'glow')}
def maestro():
    a = frame(ORCH)
    for k, (y, r, h) in enumerate(((29.6, 6.1, 3.4), (32.4, 5.8, 3.4), (35.2, 4.9, 3.2), (37.8, 3.4, 2.8), (40, 1.9, 2))):
        for q in range(2): a.box('head', [-r, y + .04 * q, -r], [2 * r, h, 2 * r], 'cap', [0, 45 * q + 11 * k, 0], (0, y, 0), t=.1 * k)
        if k < 4:
            for i in range(8 - k): g = i * math.tau / (8 - k) + k * .5; a.box('head', [(r + .25) * S(g) - .9, y + .9, (r + .25) * C(g) - .9], [1.8, 2, 1.8], 'pit', [0, math.degrees(g), 0])
    for g, p in around(3, 5.6, 36, .5): a.box('head', [p[0] * .9 - .5, 34.4 + g, p[2] * .9 - .5], [1, 1, 1], 'spore')
    a.box('body', [-1.9, 14, -3.7], [3.8, 9.4, .8], 'shirt'); a.box('body', [.4, 21.6, -4.5], [2.8, 2.2, 1.2], 'red', [0, 0, 10], both=True, t=.4); a.box('body', [-.7, 22, -4.8], [1.4, 1.5, 1.2], 'red', t=-.6)
    a.box('body', [1.6, 13.6, -3.9], [1.8, 10.4, .8], 'coat', [0, 0, 8], both=True, t=1)
    for y in (18.6, 16.4): a.box('body', [-.5, y, -4.1], [1, 1, .7], 'gold', t=.6)
    a.box('body', [-4, 23.6, 1.6], [8, 2.4, 2.4], 'coat', [-10, 0, 0], t=.8)
    a.round(a.bar, 'arm_{s}', (6.2, 24.4, 3.2), (6.2, 24.4, -3.2), 6.6, 3, 'cap', 0); a.box('arm_{s}', [2.8, 13.2, -3.2], [6.4, 1.8, 6.4], 'shirt')
    for z in (-2, 0, 2): a.box('arm_{s}', [8.8, 20.4, z - .5], [.8, 3, 1], 'gold', t=.3)
    a.box('waist', [-4.9, 11.6, -2.9], [9.8, 1.6, 5.8], 'red')
    for m in (1, -1): a.box('waist', [m * 2.5 - 2.3, 1.6, 2.6], [4.6, 11, .8], 'coat', [7, 0, 4 * m], (m * 2.4, 12, 2.8), t=.4); a.box('waist', [m * 2.5 - 1.6, .8, 2.5], [3.2, 1.6, .9], 'coat', [7, 0, 4 * m + 45 * 0], (m * 2.4, 12, 2.8), t=1)
    a.box('boot_{s}', [-1, 0, -4.4], [5.8, 2.2, 2], 'coat', t=1.4); a.box('boot_{s}', [-1.1, 4.8, -3.1], [6, 2, 6.2], 'shirt'); 
    for y in (5.2,): a.box('boot_{s}', [4.6, y, -.5], [.8, 1, 1], 'gold', t=.8)
    return a
def morel_hat():
    a = Icon(); a.poly([(4, 27), (4.6, 18), (8, 9), (13, 3), (17, 1.6), (21, 5), (25, 12), (28, 21), (27.6, 27), (16, 29)], tone(ORCH, 'cap'), bulge=7, grain=.8)
    for x, y in ((16, 7), (11.6, 12), (19, 12.6), (8.6, 18), (15, 18.4), (22.6, 18.6), (9, 24.4), (17, 24.6), (24.4, 24.4)): a.ball(x, y, 1.9, 2.3, tone(ORCH, 'pit'), t=-.4, edge=0)
    a.limb([(4, 27.4), (16, 29.6), (28, 27.4)], 2.6, tone(ORCH, 'flesh')); return a.dots([(13, 9), (21, 15), (6, 21), (19, 21)], tone(ORCH, 'spore'), 3)

def tie(a): a.poly([(11, 5), (16, 8), (21, 5), (21, 12), (16, 9.6), (11, 12)], tone(ORCH, 'red'), bulge=2); return a.limb([(16, 12), (16, 22)], 3, tone(ORCH, 'shirt'))
def ruff(mats, k):
    def deco(a):
        for x in (8, 12, 16, 20, 24): a.limb([(x, 3.6 + abs(x - 16) * .1), (x + (x - 16) * .14, 10.6 - abs(x - 16) * .2)], [4, 1.6], tone(mats, k), t=.4)
        return a
    return deco
def studs(mats, k, spots, r=1.6):
    def deco(a):
        for x, y in spots: a.ball(x, y, r, r, tone(mats, k), t=.4)
        return a
    return deco
def rags(mats, k, y=8):
    def deco(a):
        for x in (8, 12, 16, 20, 24): a.limb([(x, y), (x + (x - 16) * .1, y + 8)], [3.6, 1], tone(mats, k), t=.2)
        return a
    return deco

def add(g):
    def four(mats, hat, main, trim, glove=None, c=None, l=None, b=None, leg=None, shoe=None):
        t = lambda k: tone(mats, k) if k else None
        return [hat(), coat(t(main), t(trim), t(glove), c), trousers(t(leg or main), t(trim), l), shoes(t(shoe or leg or main), t(trim), b)]
    def skin(chest, sleeve, leg, shoe, belt=None, glove=None, head=None): return dict(head=head, chest=chest, sleeve=sleeve, leg=leg, shoe=shoe, belt=belt or leg, glove=glove or sleeve)
    g.armour('hayfever', ('Sunday Hat', 'Sunday Coat', 'Sunday Trousers', 'Sunday Boots'), scarecrow, skin('coat', 'coat', 'sack', 'hat', 'rope'), four(HAY, straw_hat, 'coat', 'rope', 'straw', ruff(HAY, 'straw'), rags(HAY, 'straw'), studs(HAY, 'straw', ((7, 9), (20, 6))), 'sack', 'hat'), 'royal_straw', 'midnight_feather', 'minecraft:leather')
    g.armour('hogwash', ("Baron's Mask", "Baron's Mantle", "Baron's Breeches", "Baron's Hooves"), baron, skin('velvet', 'velvet', 'fur', 'fur', 'velvet', 'fur'), four(BOAR, boar_mask, 'velvet', 'gold', 'fur', ruff(BOAR, 'mane'), None, None, 'fur'), 'bristle_hide', 'black_truffle')
    g.armour('kermudgeon', ('Grumpy Hood', 'Mossy Mantle', 'Soggy Trousers', 'Webbed Feet'), bog, skin('skin', 'skin', 'skin', 'skin', 'moss', 'belly'), four(BOG, frog_hood, 'skin', 'moss', 'belly', studs(BOG, 'wart', ((12, 14), (20, 17), (14, 20))), rags(BOG, 'moss'), studs(BOG, 'wart', ((8, 16), (21, 13)))), 'bog_hide', 'sticky_tongue', 'minecraft:leather')
    g.armour('prickly_pete', ('Twenty-Gallon Hat', 'Prickly Vest', 'Prickly Chaps', 'Spurred Boots'), gunslinger, skin('green', 'green', 'green', 'felt', 'felt', 'felt'), four(PETE, cowboy, 'green', 'red', 'felt', studs(PETE, 'spine', ((10, 14), (16, 13), (22, 14), (12, 19), (20, 19)), 1.1), studs(PETE, 'spine', ((9, 13), (22, 13), (9, 24), (23, 24)), 1.1), studs(PETE, 'gold', ((3, 24), (16, 21)), 2.2), None, 'felt'), 'desert_bloom', 'iron_spine')
    g.armour('wobbly', ('Cairn Helm', 'Cairn Cuirass', 'Cairn Greaves', 'Standing Stones'), tower, skin('slab', 'pale', 'warm', 'slab', 'warm', 'warm', 'slab'), four(ROCK, cairn_helm, 'slab', 'warm', 'pale', studs(ROCK, 'rune', ((16, 12), (16, 15), (16, 18))), studs(ROCK, 'pale', ((9.4, 13), (22.6, 13)), 2.6), None, 'warm', 'slab'), 'balanced_stone', 'lucky_pebble')
    g.armour('dandelion', ('Petal Mane', 'Fluffy Mail', 'Sunny Leggings', 'Soft Paws'), mane, skin('fur', 'fur', 'fur', 'fur', 'gold', 'gold'), four(LION, petal_crown, 'fur', 'gold', None, ruff(LION, 'fluff'), None, studs(LION, 'claw', ((12, 26), (15, 26), (25, 23), (28, 23)), 1.3)), 'sunny_pelt', 'dandelion_fluff', 'minecraft:gold_ingot')
    g.armour('hootenanny', ('Night Shift Hood', 'Feathered Cloak', 'Downy Trousers', 'Silent Talons'), owl, skin('fur', 'bar', 'fur', 'fur', 'bar', 'fur'), four(OWL, owl_hood, 'fur', 'bar', 'feather', ruff(OWL, 'down'), rags(OWL, 'feather'), studs(OWL, 'beak', ((12, 26), (15, 26), (25, 23), (28, 23)), 1.3)), 'owlbear_down', 'great_talon', 'minecraft:leather')
    g.armour('bumbershoot', ('Umbrella Hat', 'Rainy Day Robe', 'Rainy Day Skirt', 'Lonely Sandals'), parasol, skin('cloth', 'cloth', 'cloth', 'cream', 'paper', 'cream'), four(PARA, kasa, 'cloth', 'paper', 'petal', studs(PARA, 'petal', ((11, 14), (21, 18), (12, 20))), studs(PARA, 'petal', ((9, 25), (22, 24), (11, 12))), None, None, 'cream'), 'oiled_paper', 'parasol_rib', 'minecraft:leather')
    g.armour('snapdragon', ('Hungry Bonnet', 'Evergreen Bodice', 'Petal Skirt', 'Curly Slippers'), garden, skin('leaf', 'stem', 'stem', 'petal', 'leaf', 'leaf'), four(SNAP, bonnet, 'leaf', 'petal', 'stem', studs(SNAP, 'pearl', ((10, 8), (12.6, 10.6), (16, 11.6), (19.4, 10.6), (22, 8)), 1.5), rags(SNAP, 'petal'), studs(SNAP, 'lip', ((14, 23), (27, 20))), 'stem', 'petal'), 'velvet_petal', 'sticky_nectar', 'minecraft:leather')
    g.armour('morel', ('Morel Top Hat', 'Tailcoat', 'Concert Trousers', 'Polished Shoes'), maestro, skin('coat', 'coat', 'coat', 'coat', 'red', 'shirt'), four(ORCH, morel_hat, 'coat', 'gold', 'shirt', tie, None, None), 'sheet_mushroom', 'drumskin_cap', 'minecraft:leather')
