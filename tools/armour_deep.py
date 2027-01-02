"""Armour from the bosses of the deep, nine sets. Called by bosses_deep.py; shapes and paint: boss_armour.py."""
import math
from sculpt import ramp, arc
from boss_kit import Icon
from boss_armour import frame, coat, trousers, shoes
S, C = math.sin, math.cos
def M(line, kind='plate'): return (kind, ramp(line))
GOLD, IRON, BONE, WOOD = '5a300a 8a5410 c08420 e8b440 fadc80 fff6cc', '1e2028 363a46 565c6a 7e8694 aab2bc dadfe2', '4a3a2a 7c6448 b0946c dcc498 f4e6c0 fffbe8', '1e1410 38261c 5a3e2c 7e5a3e a07a54 c49c70'
def tone(mats, k): return mats[k][1]
def around(n, r, y, off=0., zr=None):
    for i in range(n): g = i * math.tau / n + off; yield g, (r * S(g), y, (zr or r) * C(g))
def skirt(a, n, y, w, l, mat, r=4.4, zr=2.8, lean=-14, t=0.):
    for g, p in around(n, r, y, .2, zr): a.lock('waist', p, w, l, mat, [lean, math.degrees(g) + 180, 0], t=t)
def cuffs(a, bone, x, y, w, l, mat, t=0.):
    for r in range(4): a.lock(bone, (x + 2.9 * S(r * 1.57), y, 2.9 * C(r * 1.57)), w, l, mat, [-14, r * 90 + 180, 0], t=t)
def dome(a, mat, t=0.): a.round(a.bar, 'head', (0, 30.6, 5), (0, 30.8, -4.8), 11, 7.4, mat, 0, t=t)
SETS = {}; HATS = {}; SPLIT = {}                                 # armour_deep_high.py adds to these
def worn(id, mats, skin, names): return lambda build: SETS.setdefault(id, [names, build, {k: v for k, v in skin.items()}, mats])

# ---------------------------------------------------------------- Motherlode
MOLE = {'fur': M('0c0a12 1e1a2a 322c44 4c4462 6c6286 948ab0', 'fur'), 'pink': M('5a1428 a43850 dc6078 f894a0 ffc4c4'), 'rock': M('14161c 2a2e36 434853 626975 878e98 b4bac0'), 'gem': M('083c48 10747e 2cb4b8 6ce0dc b4f8f0 f4ffff'), 'red': M('3c0404 800c08 c41c10 f44630 ff8c70'), 'gold': M(GOLD), 'lamp': M('a86010 f0a830 ffe088 fffbe0', 'glow'), 'claw': M(BONE, 'horn')}
@worn('motherlode', MOLE, dict(head='fur', chest='fur', sleeve='fur', glove='pink', belt='rock', leg='fur', shoe='rock'), ('Nosy Hood', 'Seam Coat', 'Burrow Breeches', 'Digging Boots'))
def motherlode():
    a = frame(MOLE); dome(a, 'fur'); a.box('head', [-2.6, 29.6, -8.6], [5.2, 4, 4], 'fur', t=.3); a.box('head', [-1.6, 30.2, -10], [3.2, 3, 2], 'pink')
    for g, p in around(8, 1.7, 31.7): a.horn('head', arc((p[0], 31.7 + 1.7 * C(g), -9.6), (S(g), C(g), -.3), (S(g), C(g), .1), 2, 1), .9, .5, 'pink', t=.6)
    a.box('head', [-1.5, 34, -5.4], [3, 2.6, 2.4], 'gold'); a.box('head', [-1, 34.4, -6], [2, 1.8, 1], 'lamp'); a.box('head', [-5.9, 33, -4.4], [11.8, 1.2, 1.4], 'gold', t=-.5)
    for i, (x, y, z, m) in enumerate(((-4, 21, 2.6, 'gem'), (0, 22.4, 3, 'red'), (3.4, 20, 2.6, 'gold'), (-1.6, 17, 2.6, 'gem'), (2.6, 15.6, 2.4, 'red'))): a.box('body', [x - 2, y - 1.6, z], [4, 3.6, 2], 'rock', [0, 0, i * 23]); a.horn('body', arc((x, y, z + 1), (0, .5, 1), (0, 1, .6), 2, 1.8), 1.9, .8, m, t=.6)
    for m in (1, -1): a.box('body', [m * 2.6 - 1, 13, -3.7], [2, 10.4, .8], 'rock')
    a.leaves('arm_{s}', [3, 21.6, -3.6], [6.8, 4.8, 7.2], 'fur', [0, 0, -12], .5); a.horn('arm_{s}', arc((7, 24.4, 0), (.5, 1, 0), (.2, 1, 0), 2, 2), 2.2, .9, 'gem', t=.4)
    for z in (-1.9, 0, 1.9): a.horn('arm_{s}', arc((8.3, 13.6, z), (.5, -1, 0), (-.3, -1, 0), 3, 1.3), 1.5, .6, 'claw')
    a.box('waist', [-5, 11.4, -3], [10, 2, 6], 'rock'); a.box('waist', [-1.4, 11, -3.6], [2.8, 2.8, 1], 'gold', t=.5); skirt(a, 8, 11.8, 3.4, 3.6, 'fur')
    for x in (.1, 1.9, 3.7): a.horn('boot_{s}', arc((x, 1.4, -3), (0, .1, -1), (0, -.7, -1), 3, 1.1), 1.5, .6, 'claw')
    cuffs(a, 'boot_{s}', 1.9, 6.6, 5, 3, 'fur', .3); return a
# ---------------------------------------------------------------- Peekaboo
STONE = {'stone': M('12131a 2a2c34 454852 666a75 8e929c c0c4c8'), 'dark': M('06070a 101218 1c1f27 2c303a'), 'moss': M('10240f 24441e 3c6a30 5e9446 88bc64 bce494', 'leaf'), 'glow': M('0c6a78 18a8b0 48e0d8 a0fff0 f0fffa', 'glow'), 'claw': M('121318 24262d 3c3f48 5c606a 868b94 b4b8be', 'horn')}
@worn('peekaboo', STONE, dict(head='stone', chest='stone', sleeve='stone', glove='dark', belt='stone', leg='dark', shoe='stone'), ('Peeking Mask', 'Watchful Plate', 'Statue Skirt', 'Plinth Boots'))
def peekaboo():
    a = frame(STONE); dome(a, 'stone'); a.box('head', [-5.8, 31, -6.6], [11.6, 2, 3], 'stone', [8, 0, 0], t=.8)
    a.horn('head', arc((4.6, 32.6, 0), (1, .6, .2), (-.3, 1, -.5), 5, 1.6), 2.6, .8, 'claw', both=True)
    for m in (1, -1):                                            # two stone hands that hold the hood open
        a.box('head', [m * 5.9 - 1, 25, -5.4], [2, 5, 4.4], 'stone', [0, 0, -6 * m], t=.3)
        for i in range(3): a.box('head', [m * (4.9 - i * 1.15) - .55, 28.6 + i * .9, -6], [1.1, 4.4, 1.3], 'stone', [0, 0, 26 * m], t=.6)
    a.box('head', [-.5, 33.6, -6.9], [1, 1, .8], 'glow')
    a.box('body', [-4.6, 18, -4], [4.2, 5, 1.4], 'stone', [4, 4, 2], t=.5); a.box('body', [.4, 18, -4], [4.2, 5, 1.4], 'stone', [4, -4, -2], t=.5); a.box('body', [-.4, 13, -3.6], [.8, 10, .8], 'glow'); a.box('body', [-4, 17, -3.6], [8, .8, .7], 'glow')
    a.bar('body', (3, 22, 3), (7.6, 27, 5.6), 1.7, 1.7, 'stone', both=True); a.box('body', [3.2, 15, 3.8], [5.4, 9, .8], 'dark', [6, -18, 14], both=True, t=1)
    for q in ((9.6, 20, 6.6), (7, 16, 6)): a.bar('body', (7.6, 26.6, 5.6), q, 1.1, 1.1, 'stone', both=True)
    a.box('arm_{s}', [3, 22, -3.6], [6.8, 3, 7.2], 'stone', [0, 0, -14], t=.5); a.leaves('arm_{s}', [3.4, 24, -3], [5.4, 1.8, 5], 'moss', [0, 0, -14], .4); a.box('arm_{s}', [3, 15.4, -3], [6, 1, 6], 'glow'); a.box('arm_{s}', [2.9, 12.8, -3.1], [6.2, 2.6, 6.2], 'stone')
    a.box('waist', [-5, 11.4, -3], [10, 1.8, 6], 'stone'); a.box('waist', [-2.4, 5.6, -3.5], [4.8, 6.4, 1], 'stone', [4, 0, 0], t=.5); a.box('waist', [-1.4, 5, -3.9], [2.8, 4.6, .8], 'moss', [4, 0, 0])
    a.box('leg_{s}', [1, 5.6, -3.1], [2.8, 3, 1], 'stone', t=.6); a.box('boot_{s}', [-1.1, 0, -3.8], [6, 2.2, 7.2], 'stone', t=-.2); a.box('boot_{s}', [-.9, 5, -3.1], [5.6, 1.6, 6.2], 'stone', t=.4); return a
# ---------------------------------------------------------------- Hothead
TOAD = {'skin': M('24100c 4a241c 744030 a0664a c89066 ecc49a', 'scale'), 'belly': M('5c2c10 944c18 d08030 f0b058 ffdc98', 'scale'), 'crust': M('100c10 262024 40383e 62585e 8a8084 b8b0b0'), 'lava': M('8c2000 e04c08 ff9020 ffd060 fff6c0', 'glow'), 'eye': M('a82c04 ff9824 ffe070 fffbe0', 'eye')}
@worn('hothead', TOAD, dict(head='skin', chest='crust', sleeve='skin', glove='crust', belt='crust', leg='skin', shoe='crust'), ('Boiler Cap', 'Crust Coat', 'Ember Trousers', 'Lava Treads'))
def hothead():
    a = frame(TOAD); dome(a, 'skin')
    for m in (1, -1): a.box('head', [m * 4 - 1.9, 32.6, -4.8], [3.8, 3.2, 3.8], 'skin', t=.3); a.box('head', [m * 4 - 1.3, 33.1, -5.2], [2.6, 2, .9], 'eye', slit=0); a.box('head', [m * 4 - 2.1, 34.7, -5.4], [4.2, 1.3, 3.8], 'crust', [4, 0, 14 * m])
    for k, (r, y) in enumerate(((3.6, 33.6), (2.8, 35), (2.1, 36.4))): a.box('head', [-r, y, 1 - r + k * .2], [2 * r, 1.8, 2 * r], 'crust', [0, 22 * k, 0], t=.3 * k)
    a.box('head', [-1.3, 37.6, .2], [2.6, 1, 2.6], 'lava'); a.horn('head', [(0, 38, 1.4), (.5, 40, 1.2), (.1, 41.6, 1.5)], 1.7, .7, 'lava')
    for p, q in (((-2, 36, -1.4), (-2.6, 33.8, -2.8)), ((1.6, 35.6, -1.4), (1.9, 33.4, -3))): a.bar('head', p, q, .8, .7, 'lava')
    a.box('body', [-4.4, 13.4, -3.8], [8.8, 9.6, 1.2], 'belly', t=.1); [a.box('body', [-4.6, 14.6 + i * 2.8, -4.1], [9.2, .7, .9], 'crust') for i in range(3)]
    for i, (x, y) in enumerate(((-2.6, 20), (2.4, 21), (0, 16.6), (-3, 14.4), (3.2, 15.2))): a.box('body', [x - 2, y - 1.7, 2.8], [4, 3.6, 2.2], 'crust', [0, 0, i * 27], t=.3); a.box('body', [x - 1, y - .8, 4.6], [2, 1.8, .8], 'lava', [0, 0, i * 27])
    a.round(a.bar, 'arm_{s}', (6.3, 24, 3.2), (6.3, 24, -3.2), 6.8, 4, 'crust', 0, t=.2); a.box('arm_{s}', [5.2, 25.6, -1.2], [2.4, 1, 2.4], 'lava'); a.box('arm_{s}', [2.9, 13.4, -3.1], [6.2, 1.8, 6.2], 'crust'); a.box('arm_{s}', [2.8, 15.2, -3.2], [6.4, .6, 6.4], 'lava')
    a.box('waist', [-5, 11.4, -3], [10, 2, 6], 'crust'); a.box('waist', [-1.5, 11.2, -3.6], [3, 2.4, 1], 'lava'); skirt(a, 8, 11.8, 3.6, 3.8, 'skin')
    for x in (-.7, 1.9, 4.5): a.box('boot_{s}', [1.9 + (x - 1.9) * .9 - 1, 0, -5.8], [2, 1.7, 3.4], 'crust', [0, (1.9 - x) * 7, 0]); a.box('boot_{s}', [1.9 + (x - 1.9) * .9 - .5, 1.3, -5.2], [1, .7, 2], 'lava')
    a.box('boot_{s}', [-1.1, 5.6, -3.2], [6, 1.5, 6.4], 'crust', t=.5); return a
# ---------------------------------------------------------------- Loan Shark
SHARK = {'hide': M('20060c 481420 742836 a04448 c87062 eca890', 'scale'), 'belly': M('5c3a34 926a5c c49c86 e8ccb0 fcecd4', 'scale'), 'felt': M('0a0810 181422 2a2438 403852 5c5272 8078a0', 'fur'), 'band': M('34104c 5c1c78 8c34a0 bc5cc4'), 'gold': M(GOLD), 'tooth': M(BONE, 'horn'), 'chain': M(GOLD)}
@worn('loan_shark', SHARK, dict(chest='felt', sleeve='hide', glove='hide', belt='gold', leg='felt', shoe='hide'), ('Lending Hat', 'Collection Coat', 'Pinstripe Breeches', 'Sharkskin Shoes'))
def loan_shark():
    a = frame(SHARK)
    for k in range(3): a.box('head', [-6.6, 31.6 + .03 * k, -6.6], [13.2, .9, 13.2], 'felt', [-4, 30 * k, 3], (0, 32, 0))
    for k in range(2): a.box('head', [-4.2, 32.2 + .03 * k, -4.2], [8.4, 7, 8.4], 'felt', [-4, 45 * k, 3], (0, 32, 0), t=.3); a.box('head', [-4.4, 32.4 + .03 * k, -4.4], [8.8, 1.8, 8.8], 'band', [-4, 45 * k, 3], (0, 32, 0))
    a.box('head', [-1.1, 32.4, -5.4], [2.2, 2.2, .9], 'gold', [-4, 0, 3], (0, 32, 0), t=.8); a.horn('head', arc((0, 36, 4.6), (0, .8, 1), (0, 1, .5), 3, 1.8), 2.6, .9, 'hide', flat=2)
    for m in (1, -1): a.box('body', [m * 2.9 - 1.9, 15.4, -3.9], [3.8, 8.4, .9], 'felt', [0, 0, 9 * m], t=.9); a.box('body', [m * 2.2 - .6, 21.4, -4.3], [1.2, 1.2, .8], 'gold', t=.8)
    for i in range(4): a.horn('body', [(-2.7 + i * 1.8, 22.6, -3.9), (-2.7 + i * 1.8, 20.9, -4.2)], 1.4, .7, 'tooth', t=.5)
    for i in range(6): a.box('body', [-3.4 + i * 1.2, 15.6 - 1.4 * S(i * .63), -4.4], [1, 1, .7], 'chain', [0, 0, 45])
    a.horn('body', arc((0, 20, 2.6), (0, .6, 1), (0, 1, .3), 4, 2.2), 4.6, 1.2, 'hide', flat=.35); a.lock('body', (-2.4, 14, 3.6), 4.6, 6, 'felt', [8, 0, 0]); a.lock('body', (2.4, 14, 3.6), 4.6, 6, 'felt', [8, 0, 0])
    a.box('arm_{s}', [3.2, 22.6, -3.3], [6, 2.8, 6.6], 'felt', [0, 0, -12], t=.6); a.horn('arm_{s}', arc((8.6, 19, 1), (1, .2, 1), (.3, -.3, 1), 3, 1.7), 3, .8, 'hide', flat=.35); a.box('arm_{s}', [2.9, 13.4, -3.1], [6.2, 1.3, 6.2], 'gold')
    a.box('waist', [-4.9, 11.6, -2.9], [9.8, 1.5, 5.8], 'gold', t=-.5); a.box('waist', [-1.7, 11, -3.6], [3.4, 2.6, 1], 'gold', t=.9); a.box('waist', [3, 8.6, -3.6], [2.6, 3, 1.6], 'hide', t=.4); a.box('waist', [3.6, 11, -3.8], [1.4, .9, 1.9], 'gold')
    a.box('boot_{s}', [-.7, 0, -5.2], [5.2, 2.4, 4], 'hide', t=.2); [a.horn('boot_{s}', [(.3 + i * 1.6, 1, -5), (.3 + i * 1.6, .2, -5.6)], 1.2, .6, 'tooth') for i in range(3)]; a.horn('boot_{s}', arc((1.9, 3.6, 2.8), (0, .4, 1), (0, 1, .4), 2, 1.5), 2, .8, 'hide', flat=.5); a.box('boot_{s}', [-1, 5.4, -3.1], [5.8, 1.2, 6.2], 'gold', t=-.3); return a
# ---------------------------------------------------------------- Deja Vu
CAT = {'fur': M('08060e 181226 2c2242 443762 685890 9c8cc8', 'fur'), 'ghost': M('1a0a34 34186a 5a2ea4 8a54dc b88cff e8d8ff', 'fur'), 'end': M('403c1c 7e7a46 b8b27a dcd8a4 f2f0ca'), 'pearl': M('0c6a74 1cacac 58e4d8 a8fff0 f4fffc', 'glow'), 'eye': M('1cacac 58e4d8 c8fff4 ffffff', 'eye'), 'pink': M('5a1c3c 944060 cc7090 f0a8b8')}
@worn('deja_vu', CAT, dict(head='fur', chest='fur', sleeve='fur', glove='fur', belt='ghost', leg='fur', shoe='fur'), ('Déjà Hood', 'Second Skin', 'Déjà Trousers', 'Soft Paws'))
def deja_vu():
    a = frame(CAT); dome(a, 'fur')
    for m in (1, -1):
        a.box('head', [m * 3.6 - 2, 33.4, -1.4], [4, 3.2, 1.6], 'fur', [-4, 0, -14 * m], t=.3); a.box('head', [m * 4 - 1.3, 36, -1.4], [2.6, 2, 1.5], 'fur', [-4, 0, -14 * m], t=.5); a.box('head', [m * 4.2 - .6, 37.6, -1.3], [1.3, 1.6, 1.3], 'fur', [-4, 0, -14 * m], t=.9); a.box('head', [m * 3.7 - 1.1, 33.8, -1.9], [2.2, 2.6, .8], 'pink', [-4, 0, -14 * m])
        a.box('head', [m * 3.6 - 1.4, 34.4, 1], [3.6, 3.8, .8], 'ghost', [-8, 0, -20 * m], t=.6); a.box('head', [m * 2.6 - 1, 31.8, -6.7], [2, 1.5, .9], 'eye', slit=0); [a.bar('head', (m * 4.6, 29.4 - i, -5), (m * 8.6, 30.2 - i * 1.6, -5.6), .4, .4, 'end') for i in (0, 1)]
    for g, p in around(10, 4.8, 25, .1, 3.5): a.lock('body', p, 3.4, 4.4, 'fur', [-30, math.degrees(g) + 180, 0], t=.5)
    a.box('body', [-4.8, 22.8, -4], [9.6, 1.3, 1], 'ghost', t=.5); a.box('body', [-1.4, 20, -4.6], [2.8, 2.8, 1.4], 'pearl')
    for i, x in enumerate((-.9, .9)):                              # two tails, the second a moment behind the first
        pts = arc((x, 13, 3), (x * .3, -.2, 1), (x * 1.5, 1, .4), 7, 1.9); a.horn('body', pts, 2.2, 1.5, 'fur' if i == 0 else 'ghost', t=.3)
    a.leaves('arm_{s}', [3.1, 22, -3.4], [6.4, 4, 6.8], 'fur', [0, 0, -12], .6); a.leaves('arm_{s}', [4.6, 23, -2.6], [6.4, 3.6, 5.6], 'ghost', [0, 0, -22], .4); cuffs(a, 'arm_{s}', 6, 15, 4.6, 3.6, 'fur', .6)
    a.box('waist', [-4.9, 11.6, -2.9], [9.8, 1.4, 5.8], 'ghost'); a.box('waist', [-1.1, 11.2, -3.5], [2.2, 2.2, 1], 'pearl'); skirt(a, 8, 11.8, 3.6, 4.4, 'fur', t=.3)
    a.box('boot_{s}', [-1.1, 0, -4.8], [6, 2.6, 4.2], 'fur', t=.4); [a.box('boot_{s}', [-.7 + i * 1.9, .8, -5.3], [1.4, 1.2, .8], 'pink') for i in range(3)]; cuffs(a, 'boot_{s}', 1.9, 6.6, 5, 3.4, 'ghost', .3); return a
# ---------------------------------------------------------------- Second Opinion
ETTIN = {'red': M('2a0a10 4c141a 752226 9c3a32 c05a42 dc8660 f0b488', 'fur'), 'teal': M('06222a 0c3c44 145c60 24807c 48a696 84c8b0', 'fur'), 'iron': M(IRON), 'gold': M(GOLD), 'hide': M('1c1014 32201f 4c332c 6a4b3c 8b6850 ab8a6c', 'fur'), 'horn': M('20140f 40291c 6c4a30 9c7450 c8a47c ead0a8', 'horn'), 'dark': M('0c0608 1a0e10 2c1a1a 422a28')}
@worn('second_opinion', ETTIN, dict(chest='hide', sleeve='hide', glove='iron', belt='hide', leg='hide', shoe='iron'), ('Bucket of Peace', 'Two-Sided Coat', 'Undecided Trousers', 'Left and Right'))
def second_opinion():
    a = frame(ETTIN)
    for k in range(2): a.box('head', [-5.2, 28.4 + k * .03, -5.2], [10.4, 7.4, 10.4], 'iron', [-3, 45 * k if k else 0, 2], (0, 31, 0), t=.1) if k == 0 else a.box('head', [-4.9, 30, -4.9], [9.8, 6.4, 9.8], 'iron', [-3, 45, 2], (0, 31, 0), t=.4)
    for g, p in around(10, 6.6, 28.6): a.box('head', [p[0] - 2.2, 28, p[2] - .5], [4.4, 1.3, 1], 'gold', [0, math.degrees(g), 0])
    for p, q in (((-5.6, 34, 0), (-3, 39.4, 0)), ((-3, 39.4, 0), (3, 39.4, 0)), ((3, 39.4, 0), (5.6, 34, 0))): a.bar('head', p, q, .9, .9, 'iron', .2, t=.6)
    a.horn('head', arc((5, 33, 0), (1, .6, .2), (.2, -1, -.9), 5, 1.9), 2.6, .9, 'horn'); a.horn('head', arc((-5, 33, 0), (-1, .5, 0), (-.3, 1, -.3), 3, 1.9), 2.6, 1, 'horn')
    a.box('body', [0, 13.4, -3.7], [4.7, 10.2, 1], 'red'); a.box('body', [-4.7, 13.4, -3.7], [4.7, 10.2, 1], 'teal'); a.box('body', [0, 13.4, 2.7], [4.7, 10.2, 1], 'red'); a.box('body', [-4.7, 13.4, 2.7], [4.7, 10.2, 1], 'teal')
    for i in range(4): a.bar('body', (-1.3, 14.6 + i * 2.5, -4.1), (1.3, 15.4 + i * 2.5, -4.1), .8, .8, 'gold'); a.bar('body', (-1.3, 14.6 + i * 2.5, 4), (1.3, 15.4 + i * 2.5, 4), .8, .8, 'gold')
    for s, m, f in (('l', 1, 'red'), ('r', -1, 'teal')):
        a.leaves(f'arm_{s}', [m * 6.5 - 3.5, 21.4, -3.8], [7, 5, 7.6], f, [0, 0, -13 * m], .5); a.box(f'arm_{s}', [m * 6 - 3.2, 13, -3.2], [6.4, 3.4, 6.4], 'iron', t=.2); a.box(f'arm_{s}', [m * 6 - 3.4, 13.4, -3.4], [6.8, 1, 6.8], 'gold')
        a.box(f'boot_{s}', [m * 1.9 - 3, 0, -5], [6, 2.4, 4.4], f, t=.3); [a.horn(f'boot_{s}', [(m * 1.9 - 1.8 + i * 1.8, 1, -5), (m * 1.9 - 1.8 + i * 1.8, .4, -6.4)], 1.4, .7, 'horn') for i in range(3)]; a.box(f'boot_{s}', [m * 1.9 - 3, 5, -3.1], [6, 1.5, 6.2], 'gold', t=-.3)
        for i in range(3): a.lock('waist', (m * (1.2 + i * 1.7), 11.8, -3.2 + i * .5), 2.6, 5 + i % 2, f, [-8, 0, 0], t=.3); a.lock('waist', (m * (1.2 + i * 1.7), 11.8, 3.2 - i * .5), 2.6, 5 + i % 2, f, [8, 0, 0])
    a.box('waist', [-5, 11.4, -3], [10, 1.9, 6], 'hide', t=.4); a.box('waist', [-1.8, 10.8, -3.8], [3.6, 3, 1.2], 'gold', t=.4); return a
# ---------------------------------------------------------------- Soul Mate
BRIDE = {'veil': M('0c2a34 16485a 24708a 3c9cb4 74c8d4 b4eaec', 'web'), 'lace': M('3c4a50 627680 8ca2a8 b4c6c8 d8e4e0 f4faf4', 'fur'), 'gown': M('2a1f1c 48372f 6a5448 8e7565 b29a88 d0beac e8dccc', 'fur'), 'bone': M(BONE, 'horn'), 'rose': M('12080c 240e18 401828 64243c 8c3854 b85878', 'leaf'), 'soul': M('045060 0c94a4 2cdce0 90fff4 f0ffff', 'glow'), 'iron': M(IRON), 'gold': M(GOLD)}
@worn('soul_mate', BRIDE, dict(chest='gown', sleeve='lace', glove='lace', belt='lace', leg='gown', shoe='lace'), ('Wilted Crown', 'Something Old', 'Something Blue', 'Cold Feet'))
def soul_mate():
    a = frame(BRIDE)
    for i, (g, p) in enumerate(around(9, 4.9, 31.6)): a.leaves('head', [p[0] - 1.9, 30.6 + i % 2 * .6, p[2] - 1.9], [3.8, 3, 3.8], 'rose', [0, i * 31, 0], .5 + i % 2 * .6)
    for i in range(5): a.horn('head', arc((-4 + i * 2, 33, -4.2 + abs(i - 2) * .4), ((i - 2) * .3, 1, 0), ((i - 2) * .4, 1, .3), 2, 1.2 + (2 - abs(i - 2)) * .3), .9, .5, 'iron', t=.6)
    a.box('head', [-.8, 33, -5.6], [1.6, 1.6, .8], 'soul')
    for i, x in enumerate((-3.6, 0, 3.6)): a.box('head', [x - 2, 20, 4.6 - abs(x) * .1], [4, 12.4, .4], 'veil', [9, 0, 0], [x, 32, 5], rays=1, t=.2 + i % 2 * .5)
    a.box('head', [-.2 + 5.2, 21.6, -1.6], [.4, 11, 6], 'veil', [5, 0, 4], [5.2, 32, 1], both=True, rays=2, t=.1)
    for i in range(4): y = 21.4 - i * 2; a.bar('body', (.8, y, -3.7), (4.4, y + .7, -3.1), .9, 1, 'bone', both=True)
    a.box('body', [-.7, 14, -3.9], [1.4, 9.2, .9], 'bone', t=.3); a.box('body', [-1.1, 21.6, -4.5], [2.2, 2.2, .9], 'soul'); a.box('body', [-1.6, 21.1, -4.2], [3.2, 3.2, .7], 'gold')
    for g, p in around(8, 4.6, 24.8, .39, 3.3): a.lock('body', p, 3.6, 3, 'lace', [-36, math.degrees(g) + 180, 0], t=.3)
    a.leaves('arm_{s}', [3, 21.6, -3.6], [6.8, 4.6, 7.2], 'gown', [0, 0, -12], .7); cuffs(a, 'arm_{s}', 6, 15.4, 4.8, 4.6, 'lace', .2)
    for i in range(3): a.box('arm_l', [5.1 + .1 * i, 12 - i * 1.6, -3.9], [1.5, 1.5, .8], 'iron', [0, 0, 45 * (i % 2)], t=.5)
    a.box('waist', [-4.9, 11.6, -2.9], [9.8, 1.5, 5.8], 'lace'); a.box('waist', [-2.6, 10.6, 2.8], [5.2, 3.6, 1.6], 'lace', t=.5); a.lock('waist', (-1.2, 11, 4), 2.6, 8, 'lace', [8, 0, 6]); a.lock('waist', (1.2, 11, 4), 2.6, 7, 'lace', [8, 0, -6])
    skirt(a, 9, 11.8, 3.8, 8, 'gown', lean=-15, t=.3); skirt(a, 9, 11.9, 3.4, 4.6, 'lace', r=4.8, zr=3.1, lean=-18, t=.1)
    a.box('boot_{s}', [-.8, 0, -4.4], [5.4, 1.8, 3], 'lace', t=.5); a.box('boot_{s}', [1.1, 1.6, -4.7], [1.6, 1.6, .8], 'soul'); cuffs(a, 'boot_{s}', 1.9, 6.4, 5, 2.8, 'lace', .5); return a
# ---------------------------------------------------------------- Florence Nightshade
NURSE = {'white': M('4c5860 788890 a4b2b4 ccd6d2 e8eee6 fbfdf4', 'fur'), 'petal': M('220a34 421258 6a2080 963aa4 c264c4 e49cdc ffd8f0', 'fur'), 'stem': M('0c2016 163824 24543a 3c764a 5e9c5c 90c47c', 'bark'), 'leaf': M('0a2418 143c24 225a30 3c7e3c 64a64e 9ad070', 'leaf'), 'berry': M('8c3000 d86810 ffa830 ffdc78 fffbd8', 'glow'), 'root': M(WOOD, 'bark'), 'glass': M('28505c 447c88 70a8b0 a4d2d2 d8f4ee')}
@worn('florence', NURSE, dict(chest='white', sleeve='leaf', glove='white', belt='petal', leg='leaf', shoe='root'), ("Matron's Cap", 'Petal Scrubs', 'Garden Apron', 'Root Clogs'))
def florence():
    a = frame(NURSE); a.box('head', [-4.9, 30.6, -4.9], [9.8, 1.8, 9.8], 'leaf', t=.2); a.box('head', [-4.4, 31.8, -4.8], [8.8, 4.4, 1.2], 'white', [-10, 0, 0], t=.6); a.box('head', [-4.7, 31.8, -3.8], [9.4, 2.8, 7], 'white', [-3, 0, 0]); a.box('head', [-3, 34.4, -3.4], [6, 1.8, 5.4], 'white', [-5, 0, 0], t=.3)
    for k in range(5): g = k * math.tau / 5; a.box('head', [1.1 * S(g) - .6, 33.9 + 1.1 * C(g) - .6, -5.9], [1.2, 1.2, .8], 'petal', [-10, 0, 0], [0, 32, -4.4], t=1.2)
    a.box('head', [-.4, 33.5, -6.2], [.8, .8, .8], 'berry', [-10, 0, 0], [0, 32, -4.4]); a.horn('head', arc((2.4, 35.6, 0), (.5, 1, .2), (1, .1, -.7), 4, 1.5), .8, .5, 'stem', both=True, t=.5); a.box('head', [5.7, 37.6, -3.2], [1.9, 1.9, 1.9], 'berry', both=True)
    for i, (g, p) in enumerate(around(10, 3.9, 24.2, .31, 3)):
        if C(g) > -.55: a.box('body', [p[0] - 1.9, 24, p[2] - .4], [3.8, 5.6, .8], 'petal', [44, math.degrees(g), 0], [p[0], 24, p[2]], t=-.1 + i % 2 * .5)
        else: a.box('body', [p[0] - 1.9, 24, p[2] - .4], [3.8, 3, .8], 'petal', [100, math.degrees(g), 0], [p[0], 24, p[2]], t=.3)
    a.box('body', [-3.4, 13, -3.7], [6.8, 9, .9], 'white', t=.5); a.box('body', [1, 18.6, -4.2], [2, 2, .8], 'petal', [0, 0, 45], t=1); a.box('body', [-3, 14, -4.2], [2.6, 2.4, .8], 'white', t=-.6); a.bar('body', (-2, 16, -4.3), (-1.4, 18.8, -4.3), .8, .8, 'glass')
    a.leaves('arm_{s}', [3, 21.8, -3.6], [6.8, 4.4, 7.2], 'petal', [0, 0, -12], .6); a.box('arm_{s}', [2.9, 14, -3.1], [6.2, 2, 6.2], 'white', t=.4); a.horn('arm_{s}', arc((8.8, 20, -1), (.6, -.4, -1), (-.8, -.8, .6), 4, 1.5), .9, .6, 'stem', t=.5)
    a.box('waist', [-4.9, 11.5, -2.9], [9.8, 1.6, 5.8], 'petal', t=.3); skirt(a, 9, 11.8, 3.8, 6.6, 'leaf', t=.3); a.box('waist', [-3, 4.4, -4.3], [6, 7.6, .8], 'white', [5, 0, 0], [0, 12, -3], t=.3)
    for m in (1, -1): a.box('waist', [m * 4 - 1, 9, 2.6], [2, 2.4, 2], 'berry')
    a.box('boot_{s}', [-.9, 0, -5], [5.6, 2.8, 4.6], 'root', t=.3); [a.horn('boot_{s}', arc((1.9 + x, 1.4, z), (x * .4, .2, z * .3), (x * .4, -.8, z * .3), 3, 1.1), 1.2, .6, 'root', t=.4) for x, z in ((2.4, -2), (-2.4, -2), (2.4, 2.4), (-2.4, 2.4))]; a.leaves('boot_{s}', [-1.4, 5, -3.3], [6.6, 2.4, 6.6], 'leaf', t=.4); return a
# ---------------------------------------------------------------- Escargone
SNAIL = {'skin': M('2a1a3c 46305c 6a4c80 9070a4 b69ac4 dcc8e0', 'scale'), 'shell': M('1a1028 30204a 4c3672 6c529a 9478c0 c0a8e0'), 'end': M('4c4828 7e7848 aea66c d4cc90 eee8b8'), 'slime': M('205c20 48a830 90e848 d4ff90', 'glow'), 'eye': M('a020e0 e060ff ffc0ff ffffff', 'eye'), 'iron': M(IRON), 'gold': M(GOLD), 'wood': M(WOOD, 'bark'), 'chorus': M('2c1634 4c2858 74407e 9c60a2 c48cc4', 'leaf')}
@worn('escargone', SNAIL, dict(head='skin', chest='skin', sleeve='skin', glove='shell', belt='end', leg='skin', shoe='skin'), ('Eye Stalks', 'Mobile Armory', 'Slow Slacks', 'Slime Shoes'))
def escargone():
    a = frame(SNAIL); dome(a, 'skin'); a.box('head', [-4.6, 33.4, -5], [9.2, 1, 8], 'chorus', t=.3, ragged=1)
    a.horn('head', [(3, 34, -3), (4, 37.4, -3.6), (4.6, 40, -4)], 1.7, 1.3, 'skin', both=True, t=.5); a.box('head', [3, 39.6, -5.8], [3.4, 3.2, 3.2], 'skin', both=True, t=.3); a.box('head', [3.5, 40, -6.2], [2.4, 2.2, .8], 'eye', both=True, slit=0); a.box('head', [2.8, 42, -6], [3.8, 1, 3.4], 'skin', [5, 0, -10], both=True, t=-.5)
    cy, cz = 18.4, 6.4                                             # a whole shell for a backpack
    for m in (1, -1):
        for k, (r, w, x) in enumerate(((4.9, 2.9, 1.7), (2.9, 2.4, 3.1), (1.2, 2, 4.1))):
            n = (11, 8, 5)[k]; f = lambda q: (m * x, cy + r * C(q), cz + r * S(q)); [a.bar('body', f(i * math.tau / n), f((i + 1) * math.tau / n), w, w, 'shell' if k < 2 else 'end', w * .18, t=.3 * k + (.5 if i % 3 == 0 else -.1)) for i in range(n)]
    for i in range(6): g = -.9 + i * .5; a.box('body', [-1.6, cy + 5.9 * C(g) - .8, cz + 5.9 * S(g) - 1.2], [3.2, 1.6, 2.4], 'end', [-math.degrees(g), 0, 0], t=.2 + i % 2 * .5)
    for p, q, b, h in (((1, 22.6, 7), (4, 31.4, 10), 'iron', 'gold'), ((-1.6, 22.4, 8), (-6, 29.6, 11), 'gold', 'iron')): d = [q[i] - p[i] for i in range(3)]; at = lambda k: tuple(p[i] + d[i] * k for i in range(3)); a.bar('body', p, at(.55), 1.5, .7, b, t=.6); a.bar('body', at(.55), at(.63), 3.4, 1.3, h, t=.4); a.bar('body', at(.63), at(.92), .9, .9, 'wood'); a.bar('body', at(.9), q, 1.4, 1.4, h, t=.6)
    for m in (1, -1): a.box('body', [m * 3.2 - .8, 13, -3.7], [1.6, 11, .8], 'end', t=-.3)
    a.box('body', [-3, 16.4, -3.9], [6, 1.4, .8], 'end'); a.box('body', [-1.2, 16, -4.4], [2.4, 2.4, .9], 'slime')
    a.round(a.bar, 'arm_{s}', (6.3, 24, 3), (6.3, 24, -3), 6.6, 4, 'shell', 0, t=.3); a.box('arm_{s}', [5, 25.5, -1.4], [2.8, 1.1, 2.8], 'end'); a.box('arm_{s}', [2.9, 13.4, -3.1], [6.2, 1.8, 6.2], 'shell', t=.3); a.box('arm_{s}', [7.4, 10.4, -3.4], [1.2, 3.2, .8], 'slime')
    a.box('waist', [-5, 11.4, -3], [10, 1.9, 6], 'end'); a.box('waist', [-1.5, 11, -3.6], [3, 2.6, 1], 'shell', t=.8); skirt(a, 8, 11.8, 3.8, 5, 'skin', t=.4)
    a.box('boot_{s}', [-1.4, 0, -4.8], [6.6, 1.2, 9], 'slime'); a.box('boot_{s}', [-1, 1, -4.4], [5.8, 2, 7.8], 'skin', t=.4); a.box('boot_{s}', [-1, 5.4, -3.1], [5.8, 1.4, 6.2], 'end'); return a

# ---------------------------------------------------------------- pictures of the hats; the rest are coats, trousers and shoes in the set's own paint
def hat(id):
    a = Icon(); m = SETS[id][3]; t = lambda k: tone(m, k)
    if id in HATS: return HATS[id](a, t)
    both = lambda f: [f(-1, lambda v: 16 - v), f(1, lambda v: 16 + v)]
    if id == 'motherlode':
        a.ball(16, 17, 12, 10.6, t('fur'), grain=1.4); a.poly([(5, 21), (27, 21), (25, 29), (16, 26), (7, 29)], t('fur'), bulge=3, t=-.6); [a.limb([(16 + 3 * S(k), 19 - 3 * C(k)), (16 + 8.4 * S(k), 19 - 8 * C(k))], [3, 1.2], t('pink'), t=.3) for k in [i * math.tau / 9 for i in range(9)]]; a.ball(16, 19, 4.2, 3.8, t('pink'), t=.6); a.dots([(14, 19), (18, 19)], t('fur'), 0); a.ball(16, 7, 4, 3.4, t('gold')); return a.ball(16, 7, 2.2, 2, t('lamp'), t=1)
    if id == 'peekaboo':
        both(lambda s, x: a.limb([(x(8), 11), (x(13), 7), (x(11), 1.6)], [5, 1.4], t('claw'))); a.ball(16, 16, 12, 11.4, t('stone'), grain=1.3); a.poly([(8, 16), (24, 16), (23, 27), (9, 27)], t('dark'), bulge=2); both(lambda s, x: [a.limb([(x(12 - i * 2.6), 27 - i * .6), (x(9.4 - i * 2.6), 15 + i * 1.6)], 2.9, t('stone'), t=.5) for i in range(3)]); return a.dots([(12, 21), (13, 21), (19, 21), (20, 21)], t('glow'), 3).ball(16, 10, 1.8, 1.4, t('glow'), t=.6)
    if id == 'hothead':
        a.ball(16, 20, 13, 9, t('skin'), grain=1.3); both(lambda s, x: (a.ball(x(8.6), 15, 4.6, 4.4, t('skin'), t=.3), a.ball(x(8.6), 15.4, 2.9, 2.6, t('eye'), t=.4, edge=0), a.limb([(x(4.4), 13.6), (x(12.6), 10.6)], 2.6, t('crust')))); a.poly([(9, 15), (12, 6), (20, 6), (23, 15)], t('crust'), bulge=4, grain=1.3); a.ball(16, 6, 4, 2, t('lava'), t=.6); a.limb([(16, 5), (17, 1)], [2.6, 1], t('lava')); return a.limb([(13, 8), (12, 13)], 1.2, t('lava'), edge=0).limb([(19, 8), (20, 12)], 1.2, t('lava'), edge=0)
    if id == 'loan_shark': a.ball(16, 24, 15, 4.8, t('felt'), turn=-4); a.poly([(7.6, 23), (7, 5), (25, 3.6), (24.4, 22), (16, 24.4)], t('felt'), bulge=6, t=.5); a.limb([(7.8, 20), (16, 21.4), (24.2, 18.8)], 3.6, t('band')); a.ball(16, 20.6, 2.6, 2.6, t('gold'), t=.6); return a.limb([(24, 12), (29, 9), (30, 3)], [4, 1], t('hide'))
    if id == 'deja_vu':
        both(lambda s, x: (a.poly([(x(3), 10), (x(12.6), 2.4), (x(13), 15)], t('ghost'), bulge=2.4, t=.4), a.poly([(x(3), 11), (x(10), 1), (x(12), 15)], t('fur'), bulge=2.6, t=.2), a.poly([(x(6), 10), (x(9.4), 5), (x(10), 12)], t('pink'), bulge=1.6))); a.ball(16, 18, 12, 10, t('fur'), grain=1.4); a.poly([(9, 21), (23, 21), (22, 29), (10, 29)], t('fur'), bulge=2, t=-2); both(lambda s, x: a.ball(x(5), 16, 2.8, 2, t('eye'), t=.4)); return a.dots([(11, 16), (20, 16)], t('fur'), 0)
    if id == 'second_opinion':
        a.limb([(7, 10), (2.6, 9), (2, 15), (5, 18)], [4.6, 1.6], t('horn')); a.limb([(25, 10), (29, 8), (29.4, 3)], [4.4, 1.6], t('horn')); a.limb([(7, 9), (10, 2), (22, 2), (25, 9)], 1.7, t('iron'), t=.4); a.poly([(6, 8), (26, 8), (27.4, 27), (4.6, 27)], t('iron'), bulge=7, grain=.9); a.limb([(4.8, 26.4), (16, 28), (27.2, 26.4)], 3, t('gold')); a.limb([(8, 16), (24, 16)], 2.4, t('dark'), t=-1, edge=0); return a.limb([(16, 11), (16, 23)], 2, t('iron'), t=1)
    if id == 'soul_mate':
        a.poly([(6, 12), (26, 12), (29, 30), (22, 28), (16, 31), (10, 28), (3, 30)], t('veil'), bulge=3, grain=1); [a.limb([(x, 13), (x + (x - 16) * .3, 28)], 1, t('veil'), t=1.4, edge=0) for x in (10, 16, 22)]; [a.limb([(x, 9), (x + (x - 16) * .2, 2 + abs(x - 16) * .3)], [2, .9], t('iron')) for x in (8, 12, 16, 20, 24)]; [a.ball(x, 11.6 + abs(x - 16) * .16, 3.7, 3.4, t('rose'), t=.4, grain=1.4) for x in (5.4, 26.6, 10.6, 21.4, 16)]; return a.ball(16, 11, 1.6, 1.6, t('soul'), t=.6)
    if id == 'florence':
        both(lambda s, x: (a.limb([(x(5), 9), (x(8), 3), (x(12), 4)], 1.4, t('stem')), a.ball(x(12.4), 5.4, 2.4, 2.4, t('berry'), t=.4))); a.poly([(4, 21), (28, 21), (27, 26), (5, 26)], t('leaf'), bulge=2.4, grain=1.3); a.poly([(5, 10), (10, 7), (22, 7), (27, 10), (28, 22), (4, 22)], t('white'), bulge=5); a.limb([(5, 20.4), (27, 20.4)], 2, t('petal')); [a.ball(16 + 2.8 * S(g), 14 - 2.8 * C(g), 2, 2, t('petal'), t=.8) for g in [k * math.tau / 5 for k in range(5)]]; return a.ball(16, 14, 1.5, 1.5, t('berry'), t=.6)
    both(lambda s, x: (a.limb([(x(5), 15), (x(8), 8)], [3.6, 2.6], t('skin')), a.ball(x(9), 6, 4.6, 4.4, t('skin'), t=.3), a.ball(x(9), 6.4, 2.8, 2.6, t('eye'), t=.4))); a.dots([(7, 5), (7, 6), (7, 7), (24, 5), (24, 6), (24, 7)], t('skin'), 0); a.ball(16, 21, 12, 9.4, t('skin'), grain=1.3); a.poly([(9, 23), (23, 23), (22, 30), (10, 30)], t('skin'), bulge=2, t=-2); a.limb([(6, 17), (16, 13.6), (26, 17)], 3, t('chorus'), grain=1); return a.limb([(5, 25), (5, 29)], 2, t('slime')).limb([(27, 24), (27, 27)], 2, t('slime'))
LOOKS = {'motherlode': ('fur', 'rock', 'pink', 'rock'), 'peekaboo': ('stone', 'glow', 'dark', 'stone'), 'hothead': ('crust', 'lava', 'skin', 'crust'), 'loan_shark': ('felt', 'gold', 'hide', 'hide'), 'deja_vu': ('fur', 'ghost', 'ghost', 'fur'), 'second_opinion': ('hide', 'gold', 'iron', 'iron'), 'soul_mate': ('gown', 'lace', 'lace', 'lace'), 'florence': ('white', 'petal', 'leaf', 'root'), 'escargone': ('skin', 'end', 'shell', 'skin')}
LEGS = {'peekaboo': 'dark', 'hothead': 'skin', 'florence': 'leaf'}
def halves(a):
    """The ettin's coat: one sleeve and one half of the chest in each colour."""
    for (i, j), (tones, v) in list(a.px.items()):
        if tones is tone(ETTIN, 'hide'): c = tone(ETTIN, 'teal' if i < 16 else 'red'); a.px[i, j] = (c, min(len(c) - 1, v))
    for y in (10, 14, 18, 22): a.limb([(14.4, y), (17.6, y + 1)], 1, tone(ETTIN, 'gold'), t=1, edge=0)
    return a
SPLIT['second_opinion'] = halves
def icons(id):
    m = SETS[id][3]; main, trim, glove, shoe = (tone(m, k) for k in LOOKS[id]); split = SPLIT.get(id)
    return [hat(id), coat(main, trim, glove, split), trousers(tone(m, LEGS.get(id, LOOKS[id][0])), trim, split), shoes(shoe, trim)]
MADE = {'motherlode': ('mole_velvet', 'living_ore'), 'peekaboo': ('watchful_stone', 'borrowed_grin'), 'hothead': ('cooled_temper', 'toad_bellows'), 'loan_shark': ('repossessed_hide', 'gold_tooth'), 'deja_vu': ('echo_fur', 'twice_pearl'), 'second_opinion': ('stubborn_hide', 'split_horn'), 'soul_mate': ('soul_lace', 'tarnished_vow'), 'florence': ('nightshade_petal', 'bandage_vine'), 'escargone': ('void_slime', 'half_eaten_blade')}
LEATHER = {k: 'minecraft:leather' for k in ('motherlode', 'deja_vu', 'soul_mate', 'florence', 'escargone')} | {'loan_shark': 'minecraft:gold_ingot', 'second_opinion': 'minecraft:gold_ingot'}
def wardrobe(group):
    for id, (names, build, skin, _) in SETS.items(): group.armour(id, names, build, skin, icons(id), *MADE[id], LEATHER.get(id, 'minecraft:iron_ingot')); group.bosses[id]['repairs'][id] = list(MADE[id][:1])
