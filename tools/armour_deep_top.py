"""Armour from the bosses in tools/bosses_deep_top.py, three sets. armour_deep.py hands them out with its own."""
import math
from sculpt import arc
from boss_armour import frame
from armour_deep import M, GOLD, BONE, S, C, worn, dome, around, skirt, cuffs, HATS, LOOKS, LEGS, MADE, LEATHER
# ---------------------------------------------------------------- Web Developer: a cardigan, knitting needles and four more legs
WEB = {'shell': M('0e0a14 1e1626 34283e 50405a 746080 a08cac'), 'fur': M('140e1a 281e30 443650 66526e 8c7694 b8a4be', 'fur'), 'joint': M('3a1420 6c2630 a04440 cc7058 f0a880'), 'pale': M('4c4650 7c7480 a8a0aa d0cad0 f0ecf0 ffffff'), 'milk': M('70a8b8 a8d8e0 dcf8f8 ffffff', 'glow'), 'silk': M('5c6070 888c9c b4b8c4 dcdfe6 f6f8fb ffffff'), 'wool': M('3c1030 681c48 983060 c8507c ec84a0 ffc0cc', 'fur'), 'gold': M(GOLD), 'steel': M('3c404c 686c7c 9ca0b0 ccd0dc f4f6fc')}
@worn('web_developer', WEB, dict(head='shell', chest='wool', sleeve='wool', glove='shell', belt='silk', leg='shell', shoe='shell'), ('Blind Bun', 'Knitted Cardigan', 'Loom Leggings', 'Soft Steps'))
def web_developer():
    a = frame(WEB); dome(a, 'shell'); a.box('head', [-5, 30, -6.2], [10, 3, 1.3], 'pale', [-4, 0, 0], t=.1)
    for x, y, r in ((1.5, 30.6, 1.6), (3.6, 31, 1.2), (.8, 32.3, .9), (2.7, 32.5, .9)): a.box('head', [x - r / 2, y, -6.7], [r, r * .8, .8], 'milk', [-4, 0, 0], both=True)
    for k in range(3): a.box('head', [-2.8, 33.6, -.6], [5.6, 4.4, 5.6], 'wool', [0, 30 * k, 0], t=.3 * (k % 2))                                     # a ball of wool for a bun, two needles through it
    for m in (1, -1): a.bar('head', (-m * 3.6, 34, .6), (m * 5.6, 40, 3), .8, .8, 'steel'); a.box('head', [m * 5.9 - .8, 39.6, 2.3], [1.6, 1.6, 1.6], 'gold', t=.5)
    a.bar('head', (2.4, 35, 4.6), (3.6, 29, 6), .7, .7, 'wool', t=.9)
    a.box('body', [-.5, 12.6, -3.6], [1, 11, .9], 'silk'); [a.box('body', [.9, y, -3.9], [1.3, 1.3, .8], 'gold', t=.5) for y in (14, 17, 20)]; [a.box('body', [m * 3.2 - 1.5, 13.4, -3.7], [3, 2.8, .8], 'wool', t=.8) for m in (1, -1)]
    for g, p in around(8, 4.4, 24.8, .2, 3.4): a.lock('body', p, 3.5, 2.8, 'silk', [-32, math.degrees(g) + 180, 0], t=.3)
    for m in (1, -1):                                              # four legs of its own, folded up behind
        for k, (x, y, x2, y2) in enumerate(((9.4, 29.6, 11.6, 19), (8.6, 20, 9.6, 8.6))): a.bar('body', (m * 2.4, 21 - k * 3, 3), (m * x, y, 6.4), 1.5, 1.5, 'shell', t=.3); a.box('body', [m * x - 1.1, y - 1.1, 5.3], [2.2, 2.2, 2.2], 'joint', t=.4); a.horn('body', [(m * x, y, 6.4), (m * (x2 + .4), (y + y2) / 2, 6.4), (m * x2, y2, 5)], 1.4, .5, 'shell', t=.5)
    a.box('body', [-2.4, 15.4, 2.7], [4.8, 4.8, .8], 'silk', [0, 0, 45]); a.box('body', [-1.4, 16.4, 3.1], [2.8, 2.8, .8], 'shell', [0, 0, 45])
    a.leaves('arm_{s}', [3, 21.8, -3.6], [6.8, 4, 7.2], 'wool', [0, 0, -12], .5); cuffs(a, 'arm_{s}', 6, 15.8, 4.6, 2.6, 'wool', .7); a.box('arm_{s}', [2.9, 15.2, -3.1], [6.2, .9, 6.2], 'silk')
    a.box('waist', [-4.9, 11.4, -2.9], [9.8, 1.7, 5.8], 'silk'); a.box('waist', [2.4, 7.4, -4], [2.8, 2.8, 2.4], 'wool', [0, 20, 14], t=.6); a.bar('waist', (3.6, 10, -3), (3, 12, -3), .6, .6, 'wool'); skirt(a, 9, 11.8, 3.6, 4.4, 'wool', t=-.2)
    a.box('leg_{s}', [.7, 5.4, -3.1], [2.8, 2.6, 1], 'joint', t=.4); a.box('boot_{s}', [-.9, 0, -5], [5.6, 2.2, 7.8], 'wool', t=.3); a.box('boot_{s}', [1.1, 1.8, -5.3], [1.6, 1.6, 1.6], 'silk', t=.5); cuffs(a, 'boot_{s}', 1.9, 6.4, 5, 2.6, 'silk', .1); return a
# ---------------------------------------------------------------- Head Count: a hydra's head for a hood, and one more on each shoulder
HYDRA = {'scale': M('0c2418 16402a 246440 3c8c54 68b870 a8e098', 'scale'), 'belly': M('5c3c14 94681c c89838 ecc868 fff0b0', 'scale'), 'back': M('08141c 102834 1c4450 2c6870 4c9898 88ccc0', 'scale'), 'claw': M('1c1410 443424 7c6444 b89c70 ecdcb0', 'horn'), 'eye': M('c83000 ff8820 ffe060 ffffe0', 'glow'), 'mouth': M('3c0814 74142c b03048 e06070 ffa8a8'), 'tooth': M(BONE, 'horn'), 'gold': M(GOLD), 'frill': M('5c1020 902030 cc4438 f48050 ffc888')}
@worn('head_count', HYDRA, dict(head='scale', chest='belly', sleeve='scale', glove='back', belt='gold', leg='scale', shoe='back'), ('Middle Head', 'Family Coat', 'Tail Skirt', 'Three Toe Boots'))
def head_count():
    a = frame(HYDRA); dome(a, 'scale'); a.box('head', [-3.6, 31.4, -9.6], [7.2, 2.6, 5.4], 'scale', [6, 0, 0], t=.4); a.box('head', [-2.8, 33.4, -8.4], [5.6, 1, 4.6], 'back', [6, 0, 0], t=.5)
    for i in range(4): a.horn('head', [(-2.9 + i * 1.95, 31.2, -9.5), (-2.9 + i * 1.95, 29.4, -9.7)], 1, .5, 'tooth', t=.4)
    for m in (1, -1):
        a.box('head', [m * 3.7 - .7, 32.6, -6], [1.4, 1.5, 1.6], 'eye'); a.box('head', [m * 3.6 - 1.2, 33.9, -6.6], [2.4, 1, 3], 'back', [0, 0, 16 * m]); a.horn('head', arc((m * 3, 34, .6), (m * .4, 1, .6), (m * .2, .3, 1), 4, 1.7), 1.8, .6, 'claw')
        for k, (y, l) in enumerate(((31.6, 4.4), (29.2, 3.8), (26.8, 3))): a.box('head', [m * 5.3 if m > 0 else -5.3 - l, y, 1.4], [l, 2, .7], 'frill', [0, -24 * m, (18 - k * 18) * m], [m * 5.3, y, 1.4], t=.4 - k * .2)
    for i in range(4): a.box('body', [-4.4, 13 + i * 2.6, -4 + .1 * i], [8.8, 2.2, 1.2], 'belly', t=.1 * i)
    for i in range(4): a.box('body', [-1.5 + .15 * i, 13 + i * 3, 2.7], [3 - .3 * i, 2.4, 2], 'back', [14, 0, 0], t=.4); a.horn('body', [(0, 15 + i * 3, 4), (0, 16 + i * 3, 6.4)], 1.5, .5, 'claw')
    a.box('body', [-4.6, 22.6, -4.2], [9.2, 1.7, 8.4], 'gold', t=-.1)
    for s, m in (('l', 1), ('r', -1)):                             # the other two look out to the front
        b = f'arm_{s}'; a.box(b, [m * 6.3 - 3.5, 21.8, -3.6], [7, 3.4, 7.2], 'scale', [0, 0, -10 * m], t=.2); a.bar(b, (m * 6.8, 24, 1), (m * 7.6, 28.4, -.6), 2.8, 2.8, 'scale', t=.2); a.box(b, [m * 7.6 - 1.9, 27, -5.6], [3.8, 2.4, 6], 'scale', [4, -6 * m, 0], t=.5); a.box(b, [m * 7.6 - 1.5, 25.6, -5], [3, 1, 4.4], 'mouth', [-10, -6 * m, 0]); a.box(b, [m * 7.6 - 1.6, 24.7, -5.1], [3.2, 1, 4.8], 'scale', [-10, -6 * m, 0])
        for n in (1, -1): a.box(b, [m * 7.6 + n * 1.8 - .5, 28.3, -3.2], [1, 1, 1.2], 'eye'); a.horn(b, [(m * 7.6 + n * 1.2, 29.2, -.6), (m * 7.6 + n * 1.8, 31.2, .6)], 1.1, .5, 'claw'); a.horn(b, [(m * 7.6 + n * 1.2, 27.1, -5.1), (m * 7.6 + n * 1.2, 25.9, -5.3)], .8, .4, 'tooth')
        a.box(b, [m * 7.3 - 1.9, 25.6, -.6], [3.8, 1, 3.4], 'gold', [0, 0, -10 * m]); a.box(b, [m * 6 - 3.1, 13, -3.1], [6.2, 3, 6.2], 'back', t=.3); [a.horn(b, arc((m * 8.4, 13.6, z), (.5 * m, -1, 0), (-.3 * m, -1, 0), 2, 1.3), 1.3, .5, 'claw') for z in (-1.8, 0, 1.8)]
    a.box('waist', [-5, 11.4, -3], [10, 1.9, 6], 'gold'); a.box('waist', [-1.3, 11, -3.8], [2.6, 2.6, 1], 'eye', [0, 0, 45]); skirt(a, 9, 11.8, 3.8, 5.6, 'scale', t=.2)
    a.horn('waist', [(0, 11, 3), (0, 7, 6), (.6, 3.4, 8), (1.6, 2.4, 10.6)], 3, .8, 'scale', t=.3)
    a.box('boot_{s}', [-1.1, 0, -3.8], [6, 2.2, 7.4], 'back', t=.1); a.box('boot_{s}', [-.9, 5.2, -3.1], [5.6, 1.6, 6.2], 'gold', t=-.2); [a.horn('boot_{s}', arc((x, 1.3, -3.6), (0, .1, -1), (0, -.7, -.8), 3, 1.1), 1.6, .6, 'claw') for x in (0, 1.9, 3.8)]; return a
# ---------------------------------------------------------------- Simon Glares: a hat with an eye under it, and eyes all over
GLARE = {'hide': M('1c0c24 34183e 542a5c 7c447e a8689c d898b8', 'scale'), 'lid': M('3c1430 682448 984060 c8687c f0a098', 'scale'), 'white': M('7c6c74 b0a0a0 dcd0c8 f6f0e4 ffffff'), 'iris': M('7c3c04 c87810 f8b830 ffec80', 'glow'), 'ink': M('040206 0c0610 1c1024'), 'gold': M(GOLD), 'felt': M('0c0c14 1a1a28 2c2c40 44445c 64648a', 'fur'), 'tooth': M(BONE, 'horn'), 'green': M('1c7c28 48d050 a0ff90', 'glow'), 'blue': M('14489c 3888f0 90c8ff', 'glow'), 'red': M('8c1010 f03838 ff9080', 'glow'), 'purple': M('5c1480 b840f0 e8a0ff', 'glow')}
@worn('simon', GLARE, dict(head='hide', chest='felt', sleeve='hide', glove='lid', belt='gold', leg='felt', shoe='hide'), ('Glaring Hat', 'Waistcoat of Watching', 'Striped Orders', 'Jump Boots'))
def simon():
    a = frame(GLARE); dome(a, 'hide')
    def eye(bone, x, y, z, r, c, m=1):                             # looks to the front
        a.box(bone, [x - r, y - r, z], [2 * r, 2 * r, 1.4], 'white', t=.3); a.box(bone, [x - r * .6, y - r * .6, z - .5], [1.2 * r, 1.2 * r, .8], c); a.box(bone, [x - r * .22, y - r * .5, z - .8], [r * .44, r, .7], 'ink'); a.box(bone, [x - r * 1.15, y + r * .5, z - .8], [2.3 * r, r * .7, 2], 'lid', [8, 0, 10 * m], t=.4)
    eye('head', 0, 32, -6.6, 2.3, 'iris'); a.box('head', [-3.4, 29, -6.2], [6.8, 1, 1.2], 'lid', t=.3)
    for k in range(3): a.box('head', [-5.6, 34.8 + .03 * k, -4.6], [11.2, .9, 11.2], 'felt', [-5, 30 * k, 6], (0, 35, 1))
    for k in range(2): a.box('head', [-3.4, 35.4, -2.4 + .03 * k], [6.8, 5.6, 6.8], 'felt', [-5, 45 * k, 6], (0, 35, 1), t=.3); a.box('head', [-3.6, 35.6, -2.6 + .03 * k], [7.2, 1.4, 7.2], 'gold', [-5, 45 * k, 6], (0, 35, 1))
    for m, c, d in ((1, 'green', 'blue'), (-1, 'red', 'purple')): a.horn('head', [(m * 4.6, 32, 1), (m * 7, 33.4, .6), (m * 8, 36, 0)], 1.4, 1, 'hide', t=.3); a.box('head', [m * 8.1 - 1.3, 35.8, -1.5], [2.6, 2.6, 2.6], 'white', t=.3); a.box('head', [m * 8.1 - .8, 36.3, -1.9], [1.6, 1.6, .8], c); a.box('head', [m * 8.1 - 1.5, 37.8, -1.9], [3, .9, 3], 'lid', [0, 0, 12 * m])
    a.box('body', [-4.4, 13, -3.8], [8.8, 9.6, 1], 'felt', t=.4); eye('body', 0, 18.4, -4.6, 2.2, 'iris', -1); [a.box('body', [m * 2.9 - 1.8, 17, -4.2], [3.6, 6.8, .9], 'hide', [0, 0, 11 * m], t=.6) for m in (1, -1)]; a.box('body', [-1.6, 22.6, -4.9], [3.2, 1.7, 1.2], 'gold', t=.3); [a.box('body', [-.5, y, -4.4], [1, 1, .8], 'gold', t=.6) for y in (13.4, 15)]
    for i, (x, y, c) in enumerate(((-2.4, 21, 'green'), (2.2, 19, 'red'), (-1.8, 16, 'blue'))): a.box('body', [x - 1.4, y - 1.4, 2.6], [2.8, 2.8, 1.4], 'white'); a.box('body', [x - .8, y - .8, 3.7], [1.6, 1.6, .7], c); a.box('body', [x - 1.6, y + .7, 2.7], [3.2, 1, 1.9], 'lid', [0, 0, 8 - 9 * i])
    for s, m, c in (('l', 1, 'blue'), ('r', -1, 'purple')):
        b = f'arm_{s}'; x = m * 6.4; a.box(b, [x - 3.5, 22, -3.6], [7, 3.2, 7.2], 'hide', [0, 0, -9 * m], t=.3); a.box(b, [x - 3.1, 24.8, -3.1], [6.2, 1.2, 6.2], 'lid', [0, 0, -9 * m], t=.4); eye(b, x + m * .2, 23.8, -5, 1.6, c, m); a.box(b, [m * 6 - 3.1, 13, -3.1], [6.2, 2.2, 6.2], 'gold', t=-.3); a.box(b, [m * 6 - 3.2, 15.2, -3.2], [6.4, 1.2, 6.4], 'lid', t=.4)
    a.box('waist', [-5, 11.4, -3], [10, 1.9, 6], 'gold'); eye('waist', 0, 12.2, -3.8, 1.3, 'iris'); skirt(a, 8, 11.8, 3.8, 4.2, 'hide', t=.2)
    for i in range(3): a.box('leg_{s}', [-.2 + i * 1.6, 3.4, -2.75], [.6, 8, .7], 'gold', t=-.2)
    a.box('boot_{s}', [-1.1, 0, -4.8], [6, 2.2, 8], 'hide', t=.3); a.box('boot_{s}', [-.9, 5.2, -3.1], [5.6, 1.5, 6.2], 'lid', t=.4); a.box('boot_{s}', [.7, 1.6, -5.2], [2.4, 2.2, 1.2], 'white'); a.box('boot_{s}', [1.2, 2, -5.6], [1.4, 1.3, .7], 'green'); a.box('boot_{s}', [.4, 3.3, -5.4], [3, .9, 2], 'lid', t=.5); return a

# ---------------------------------------------------------------- pictures
def bun(a, t):
    a.limb([(3, 3), (27, 15)], 1.5, t('steel'), t=.4); a.limb([(29, 3), (5, 15)], 1.5, t('steel'), t=.4); a.ball(3, 3, 1.9, 1.9, t('gold'), t=.5); a.ball(29, 3, 1.9, 1.9, t('gold'), t=.5); a.ball(16, 8.4, 7.4, 6.8, t('wool'), grain=1.2); [a.limb([(10.4, 9 + k), (16, 3.6 + k * 2), (21.6, 9 + k)], .9, t('wool'), edge=0, t=1.3) for k in (0, 2.4)]
    a.ball(16, 20, 11.4, 9.6, t('shell')); a.poly([(8.6, 21), (23.4, 21), (22.4, 31), (9.6, 31)], t('shell'), bulge=2, t=-1.6); a.poly([(5.4, 16.6), (26.6, 16.6), (25.6, 23), (6.4, 23)], t('pale'), bulge=2); return a.dots([(x + d, y) for x, y in ((9, 18), (20, 18), (12, 21), (18, 21)) for d in (0, 1, 2)], t('milk'), 2)
def middle(a, t):
    for m in (1, -1): a.limb([(16 + m * 5, 9), (16 + m * 9, 4), (16 + m * 14, 2.6)], [3.4, 1], t('claw')); [a.poly([(16 + m * 9, y), (16 + m * 15.4, y - 2 + k), (16 + m * 9.6, y + 4)], t('frill'), bulge=1.4, t=.3) for k, y in enumerate((13, 17, 21))]
    a.ball(16, 17, 10.6, 10.6, t('scale'), grain=1.2); a.poly([(8.4, 20), (23.6, 20), (22.6, 30), (9.4, 30)], t('mouth'), bulge=2, t=-1.4); a.poly([(9, 11), (23, 11), (25.4, 21), (21, 24), (11, 24), (6.6, 21)], t('scale'), bulge=5, t=.5); a.poly([(12, 9), (20, 9), (18, 18), (14, 18)], t('back'), bulge=2, t=.5)
    [a.poly([(x - 1.3, 22.8), (x + 1.3, 22.8), (x, 27)], t('tooth'), bulge=1, t=.4) for x in (9.4, 13.6, 18.4, 22.6)]; return a.dots([(9, 15), (10, 15), (10, 16), (21, 15), (22, 15), (21, 16)], t('eye'), 2).dots([(13, 21), (18, 21)], t('mouth'), 0)
def hat(a, t):
    a.ball(16, 21, 10.4, 9.4, t('hide'), grain=1.1); a.poly([(8.6, 23), (23.4, 23), (22.6, 31), (9.4, 31)], t('hide'), bulge=2, t=-1.8)
    for m, c in ((1, 'green'), (-1, 'red')): a.limb([(16 + m * 9, 18), (16 + m * 13, 14)], 1.8, t('hide')); a.ball(16 + m * 13, 12, 2.8, 2.8, t('white')); a.ball(16 + m * 13, 12.2, 1.3, 1.3, t(c), t=.4)
    a.poly([(10, 11), (11, .8), (22, 1.4), (21.6, 11)], t('felt'), bulge=4); a.limb([(10.2, 9.6), (21.8, 9.6)], 2.4, t('gold'), t=.3); a.limb([(4.4, 12.6), (27.6, 12)], 2.8, t('felt'), t=.5); a.ball(16, 20.4, 6.6, 5.4, t('white')); a.ball(16, 20.6, 3.5, 3.9, t('iris'), t=.3); a.ball(16, 20.6, 1.1, 2.9, t('ink')); return a.poly([(8, 18), (16, 14), (24, 18), (22, 18.8), (10, 18.8)], t('lid'), bulge=2, t=.4)
HATS.update(web_developer=bun, head_count=middle, simon=hat)
LOOKS.update(web_developer=('wool', 'silk', 'shell', 'wool'), head_count=('scale', 'gold', 'belly', 'back'), simon=('felt', 'gold', 'hide', 'hide')); LEGS.update(simon='felt')
MADE.update(web_developer=('debugged_silk', 'blind_eye'), head_count=('regrowing_scale', 'knotted_neck'), simon=('glaring_lens', 'bossy_nerve'))
LEATHER.update(web_developer='minecraft:string', head_count='minecraft:gold_ingot', simon='minecraft:diamond')
