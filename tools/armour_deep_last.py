"""Armour from the bosses in tools/bosses_deep_last.py, three sets. armour_deep.py hands them out with its own."""
import math
from sculpt import arc
from boss_armour import frame
from armour_deep import M, GOLD, BONE, WOOD, S, C, worn, dome, around, skirt, cuffs, HATS, LOOKS, LEGS, MADE, LEATHER
# ---------------------------------------------------------------- Lost Train of Thought: a boiler with a face, and smoke that thinks
RAIL = {'iron': M('0c0e14 1a1e28 2c3240 444c5c 626c7e 8a94a4'), 'brass': M(GOLD), 'red': M('2c080c 581018 8c1c24 bc3434 e06450'), 'coat': M('0c1428 182444 283c68 40588c 6480b4', 'fur'), 'ghost': M('2c3c6c 4c68a8 78a0dc a8ccf4 d8f0ff ffffff', 'web'), 'eye': M('1c6c8c 38c0d8 90f4ff f0ffff', 'glow'), 'fire': M('a02c00 f06808 ffb030 fff090', 'glow'), 'coal': M('060608 121218 20202a 34343f')}
@worn('lost_train', RAIL, dict(head='iron', chest='coat', sleeve='coat', glove='iron', belt='brass', leg='coat', shoe='iron'), ('Thinking Cap', "Conductor's Coat", 'Timetable Trousers', 'Wheel Boots'))
def lost_train():
    a = frame(RAIL); dome(a, 'iron'); a.box('head', [-5.8, 30.4, -5.8], [11.6, 1.3, 11.6], 'brass', t=-.2); a.round(a.bar, 'head', (0, 32.6, -4.4), (0, 32.6, -7), 4.4, 4.4, 'brass', 0); a.round(a.bar, 'head', (0, 32.6, -6.9), (0, 32.6, -7.6), 3.2, 3.2, 'eye', 0)
    a.leg('head', (0, 39, 1), (0, 33.6, 1), 3.6, 3.6, 'iron', 0, t=.3); a.leg('head', (0, 40.6, 1), (0, 38.6, 1), 5.6, 5.6, 'iron', 0, t=.5); a.box('head', [-3, 40.2, -2], [6, .9, 6], 'brass')
    for x, y, r in ((.6, 42.2, 1.2), (2, 44.4, 1.7), (.6, 47.4, 2.9), (-2, 48.2, 2.2), (3.4, 48, 2.2)): a.box('head', [x - r, y - r * .8, 1 - r], [2 * r, 1.6 * r, 2 * r], 'ghost', [0, 30 * r, 0], t=.4)
    for m in (1, -1): a.bar('head', (m * 5.9, 33, 2), (m * 5.9, 27, 2), 1, 1, 'brass'); a.horn('head', [(m * .4, 26, -5.6), (m * 2.6, 25.5, -6), (m * 4.6, 26.6, -5.8)], 1.5, .6, 'ghost', t=.5)
    for m in (1, -1): a.box('body', [m * 2.6 - 2.2, 12.4, -3.7], [4.4, 11.2, .9], 'coat', [0, 0, 3 * m], t=.5); [a.box('body', [m * 1.7 - .6, y, -4.2], [1.2, 1.2, .7], 'brass', t=.5) for y in (14, 16.8, 19.6)]
    a.box('body', [-1.4, 21, -4], [2.8, 2.6, .9], 'red', t=.3); a.bar('body', (1.6, 17, -4.4), (4, 15, -4.3), .5, .5, 'brass'); a.box('body', [3.4, 13.6, -4.6], [2, 2, .8], 'brass', [0, 0, 45], t=.4)
    a.round(a.bar, 'body', (-3.4, 19, 4.4), (3.4, 19, 4.4), 6, 6, 'iron', 0, t=.2); [a.round(a.bar, 'body', (x - .5, 19, 4.4), (x + .5, 19, 4.4), 6.6, 6.6, 'brass', 0) for x in (-3, 3)]; a.box('body', [-1.6, 17.6, 7], [3.2, 2.8, .8], 'fire'); [a.box('body', [x - .3, 17.2, 7.3], [.6, 3.6, .8], 'iron', t=.5) for x in (-1, 0, 1)]
    a.box('arm_{s}', [3, 22.4, -3.5], [6.8, 1.6, 7], 'brass', [0, 0, -10]); [a.lock('arm_{s}', (9.4, 23, z), 1.5, 2.8, 'brass', [0, 90, -12], t=.3 * (i % 2)) for i, z in enumerate((-2.8, -1.4, 0, 1.4, 2.8))]; a.box('arm_{s}', [2.9, 13, -3.1], [6.2, 2.8, 6.2], 'iron', t=.3); [a.box('arm_{s}', [2.8, y, -3.2], [6.4, .7, 6.4], 'brass') for y in (13, 15.6)]
    a.box('waist', [-5, 11.4, -3], [10, 1.8, 6], 'brass'); a.box('waist', [-1.6, 11, -3.8], [3.2, 2.6, 1], 'iron', t=.5); a.lock('waist', (-2.6, 11.6, 3.2), 4.6, 8, 'coat', [10, 0, 4], t=.2); a.lock('waist', (2.6, 11.6, 3.2), 4.6, 8, 'coat', [10, 0, -4], t=-.1); [a.box('waist', [m * 4.9 - .6, 7, -2], [1.2, 5, 4], 'coat', [0, 0, 6 * m], t=.4) for m in (1, -1)]
    for s, m in (('l', 1), ('r', -1)):
        b = f'boot_{s}'; x = m * 1.9; a.box(b, [x - 3, 0, -4.2], [6, 2, 7.6], 'iron', t=.3); a.box(b, [x - 2.8, 5.2, -3.1], [5.6, 1.4, 6.2], 'brass')
        for k in range(3): a.box(b, [m * 5 - .6, .6, -2.4], [1.2, 4.8, 4.8], 'red', [30 * k, 0, 0], t=.3)
        a.box(b, [m * 5.3 - .6, 2, -1], [1.2, 2, 2], 'brass', t=.5)
    return a
# ---------------------------------------------------------------- Piggy Bankrupt: a gold snout, a coin slot, and coins on everything
BANK = {'gold': M('4c2408 885010 c8861c f0b838 ffe070 fffac8'), 'deep': M('2c1408 582c0c 8c5014 b87c20'), 'pink': M('6c2034 a84058 dc7488 f8acb4 ffdce0'), 'rune': M('a83c00 f88010 ffc848 fff4b0', 'glow'), 'dark': M('080404 180a08 2c1410'), 'tusk': M(BONE, 'horn'), 'cloth': M('1c0c34 38185c 5c2c8c 8848bc b87ce0', 'fur'), 'black': M('0c0a10 1c1822 302a38 4a4254 6c6478', 'fur')}
@worn('piggy_bank', BANK, dict(head='gold', chest='gold', sleeve='cloth', glove='gold', belt='deep', leg='cloth', shoe='deep'), ('Hog Helm', 'Solid Savings', 'Deep Pockets', 'Golden Trotters'))
def piggy_bank():
    a = frame(BANK); dome(a, 'gold'); a.box('head', [-5.3, 30.6, -6], [10.6, 2.6, 1.4], 'gold', [-6, 0, 0], t=.5); a.round(a.bar, 'head', (0, 30.6, -5.4), (0, 30.6, -8), 5.4, 4, 'gold', 0, t=.4); a.round(a.bar, 'head', (0, 30.6, -7.8), (0, 30.6, -8.8), 5.8, 4.4, 'pink', 0); [a.box('head', [m * 1.3 - .5, 29.9, -9.2], [1, 1.5, .7], 'dark') for m in (1, -1)]
    for m in (1, -1): a.horn('head', arc((m * 2.7, 28.8, -6.8), (m * .8, 0, -.6), (-m * .1, 1, 0), 4, 1.3), 1.4, .5, 'tusk'); a.leaves('head', [m * 4.4 - 1.8, 33.4, -2], [3.6, 3.4, 2], 'gold', [-14, 0, -30 * m], .3); a.box('head', [m * 4.6 - 1, 33.8, -2.5], [2, 2.2, .8], 'pink', [-14, 0, -30 * m])
    for k in range(3): a.box('head', [-4, 35 + .02 * k, -3.4], [8, .8, 8], 'black', [0, 30 * k, -5], (0, 35, .6), t=.3)
    a.leg('head', (.4, 40, .6), (0, 35, .6), 4.6, 4.6, 'black', 0, t=.5); a.box('head', [-2.6, 35.8, -2], [5.2, 1.3, 5.2], 'cloth', [0, 0, -5], (0, 35, .6), t=.5)
    a.round(a.bar, 'body', (0, 18.2, 2.7), (0, 18.2, -3), 10.4, 9, 'gold', 0, t=.1); a.box('body', [-3, 21.8, -4.2], [6, 1.8, 1.3], 'deep'); a.box('body', [-2.4, 22.3, -4.7], [4.8, .8, .8], 'dark')
    for p, q in (((-3, 20, -4.4), (-1.4, 18.4, -4.6)), ((-1.4, 18.4, -4.6), (-2.4, 16, -4.5)), ((-1.4, 18.4, -4.6), (.6, 17.4, -4.6))): a.bar('body', p, q, .7, .6, 'rune')
    for i, (x, y) in enumerate(((-2.6, 21), (1, 22), (3, 19.4), (-1, 18.6), (-3.2, 16), (1.6, 15.8))): a.round(a.bar, 'body', (x, y, 3.2), (x, y, 4.6 + i % 2 * .6), 3.2, 3.2, 'gold', 0, t=.8 - i % 3 * .3); a.box('body', [x - .6, y - .6, 4.9 + i % 2 * .6], [1.2, 1.2, .6], 'rune')
    a.round(a.bar, 'arm_{s}', (6.3, 23.8, 3.3), (6.3, 23.8, -3.3), 7, 4.4, 'gold', 0, t=.4); a.round(a.bar, 'arm_{s}', (6.6, 25.2, -.6), (6.6, 26.4, -.2), 4, 4, 'gold', 0, t=.9); a.box('arm_{s}', [2.9, 13, -3.1], [6.2, 3, 6.2], 'gold', t=.3); a.box('arm_{s}', [2.8, 15.6, -3.2], [6.4, .8, 6.4], 'deep')
    a.box('waist', [-5, 11.4, -3], [10, 1.8, 6], 'deep'); a.round(a.bar, 'waist', (0, 12.2, -2.8), (0, 12.2, -4), 3.4, 3.4, 'gold', 0, t=.7); [a.box('waist', [m * 4 - 1.7, 7.4, -3.7], [3.4, 4, 2], 'cloth', [0, 0, 5 * m], t=.5) for m in (1, -1)]; [a.round(a.bar, 'waist', (m * 4 + d, 11.4, -3), (m * 4 + d, 12.6, -3), 2, 2, 'gold', 0, t=.8) for m in (1, -1) for d in (-.5, .7)]; skirt(a, 7, 11.8, 3.6, 3.6, 'cloth')
    a.box('boot_{s}', [-1.2, 0, -4.4], [3, 2.6, 4], 'deep', t=.5); a.box('boot_{s}', [2, 0, -4.4], [3, 2.6, 4], 'deep', t=.5); a.box('boot_{s}', [-1, 0, -1.4], [5.8, 2.4, 4.6], 'deep'); a.box('boot_{s}', [-.9, 4.8, -3.1], [5.6, 2, 6.2], 'gold', t=.2); a.box('boot_{s}', [1.2, 5.2, -3.6], [1.4, 1.4, .8], 'rune', [0, 0, 45]); return a
# ---------------------------------------------------------------- White Dwarf: a crown of light, a beard of light, a belt and a lot of weight
DWARF = {'skin': M('0c1024 1a2244 2c3a6c 445898 6c84c4 a4bce8'), 'star': M('5c9cf0 a0d4ff e0f6ff ffffff', 'glow'), 'plate': M('14101c 282234 443c54 685e7c 9890ac ccc8d8'), 'gold': M(GOLD), 'rune': M('5018a8 9040f0 c890ff f4e0ff', 'glow'), 'rock': M('0c0a14 1c1828 322c44 4c4464 6c6488'), 'cloak': M('080c24 101a44 1c3070 30509c 5480c8', 'fur')}
@worn('white_dwarf', DWARF, dict(head='plate', chest='plate', sleeve='cloak', glove='plate', belt='gold', leg='cloak', shoe='plate'), ('Crown of a Star', 'Plate of Great Mass', 'Orbit Leggings', 'Heavy Steps'))
def white_dwarf():
    a = frame(DWARF); dome(a, 'plate')
    for i, (g, p) in enumerate(around(12, 5.3, 31.6, .13)): a.box('head', [p[0] - 1.5, 30.6, p[2] - .6], [3, 2.4, 1.3], 'gold', [0, math.degrees(g), 0], t=-.2 + i % 2 * .4)
    for i, (g, p) in enumerate(around(8, 5.2, 32.8, 0)): h = 6.6 if i % 2 == 0 else 3.6; a.horn('head', [(p[0], 32.6, p[2]), (p[0] * 1.14, 32.6 + h * .6, p[2] * 1.14), (p[0] * 1.1, 32.6 + h, p[2] * 1.1)], 1.8, .5, 'star' if i % 2 == 0 else 'gold', t=.3)
    a.box('head', [-1, 31, -6.6], [2, 2, 1], 'rune', [0, 0, 45])
    for i in range(5): x = -3.6 + i * 1.8; a.horn('head', [(x, 26, -5.2), (x * .9, 22.4 - (2 - abs(i - 2)) * .6, -6.2), (x * .5, 19.6 - (2 - abs(i - 2)) * 1.3, -5.8)], 2.1, .6, 'star', t=.1 + i % 2 * .5)
    for m in (1, -1): a.horn('head', [(m * .5, 26.4, -6), (m * 3, 25.8, -6.4), (m * 5.4, 27, -6), (m * 6.4, 28.6, -5.6)], 1.5, .5, 'star', t=.7)
    for k in range(4): a.box('body', [-3, 15, -4.3 - .02 * k], [6, 6, 1], 'gold', [0, 0, 22.5 * k], t=-.1)
    for k in range(2): a.box('body', [-2, 16, -4.9 - .02 * k], [4, 4, .8], 'star', [0, 0, 45 * k])
    for m in (1, -1): a.box('body', [m * 3.7 - 1, 12.6, -3.9], [2, 11, 1], 'plate', [0, 0, 5 * m], t=.5)
    for i, x in enumerate((-3.6, 0, 3.6)): a.lock('body', (x, 23.8, 3.6), 4.2, 17 + i % 2 * 2, 'cloak', [8, 0, x], t=.3 * (i % 2)); a.box('body', [x - .6, 12 + i % 2 * 4, 5.2 - i % 2], [1.2, 1.2, .8], 'star', [0, 0, 45])
    a.box('arm_{s}', [3, 21.8, -3.7], [7.2, 3.4, 7.4], 'plate', [0, 0, -12], t=.4); a.box('arm_{s}', [3.2, 24.8, -3.1], [6, 1.4, 6.2], 'gold', [0, 0, -12]); a.horn('arm_{s}', arc((6.8, 26, 0), (.4, 1, 0), (.1, 1, 0), 2, 2), 2.4, .7, 'star', t=.3); a.box('arm_{s}', [2.8, 12.8, -3.2], [6.4, 4, 6.4], 'plate', t=.2); [a.box('arm_{s}', [2.7, y, -3.3], [6.6, .8, 6.6], c) for y, c in ((12.8, 'gold'), (14.6, 'rune'), (16.2, 'gold'))]
    a.box('waist', [-5.2, 11, -3.2], [10.4, 2.6, 6.4], 'gold', t=-.2); a.box('waist', [-2, 10.6, -4.1], [4, 3.4, 1.2], 'gold', t=.5); a.box('waist', [-1.1, 11.3, -4.6], [2.2, 2, .8], 'rune'); skirt(a, 9, 11.6, 3.9, 6, 'cloak', t=.2)
    for g, p in around(3, 7.2, 9, .6): a.box('waist', [p[0] - .9, 8 + S(g) * 1.5, p[2] - .9], [1.8, 1.8, 1.8], 'rock', [30, 40 * g, 20], t=.5)                               # three small moons
    a.box('boot_{s}', [-1.5, 0, -5], [6.8, 3, 8.6], 'plate', t=.3); a.box('boot_{s}', [-1.6, 2.6, -3.6], [7, 1.2, 7.2], 'gold'); a.box('boot_{s}', [-.9, 5.4, -3.1], [5.6, 1.4, 6.2], 'gold', t=-.2); a.box('boot_{s}', [.9, .8, -5.6], [2, 1.6, .9], 'star'); return a

# ---------------------------------------------------------------- pictures
def cap(a, t):
    a.ball(13, 4.4, 3.6, 3, t('ghost')); a.ball(18, 3.6, 4, 3.2, t('ghost'), t=.3); a.ball(15, 8, 2, 1.6, t('ghost'), t=.5); a.poly([(12.6, 10), (19.4, 10), (18.6, 15), (13.4, 15)], t('iron'), bulge=1, t=.3); a.limb([(11.6, 10), (20.4, 10)], 1.9, t('brass'), t=.4); a.ball(16, 20.4, 11.6, 8.6, t('iron')); a.poly([(8.6, 22), (23.4, 22), (22.4, 31), (9.6, 31)], t('iron'), bulge=2, t=-1.2); a.limb([(4.4, 20.4), (27.6, 20.4)], 2, t('brass'), t=.3); a.ball(16, 18.6, 4, 4, t('brass'), t=.4); return a.ball(16, 18.6, 2.6, 2.6, t('eye'), t=.4)
def hog(a, t):
    a.poly([(11, 1), (21, 1), (20.4, 8), (11.6, 8)], t('black'), bulge=2, t=.4); a.limb([(11.6, 6.8), (20.4, 6.8)], 1.8, t('cloth'), t=.4); a.limb([(7.4, 9), (24.6, 9)], 1.9, t('black'), t=.6); [a.poly([(16 + m * 5, 11), (16 + m * 13, 6.6), (16 + m * 11, 16)], t('gold'), bulge=1.6, t=.4) for m in (1, -1)]; a.ball(16, 19, 11.4, 9.8, t('gold'), grain=.8); a.poly([(8.6, 23), (23.4, 23), (22.4, 31), (9.6, 31)], t('dark'), bulge=2); a.poly([(5.4, 17), (26.6, 17), (25, 23.4), (7, 23.4)], t('gold'), bulge=2, t=.5)
    a.ball(16, 20.4, 6, 4.4, t('pink'), t=.2); [a.limb([(16 + m * 6, 24), (16 + m * 9.4, 22.6), (16 + m * 10, 18.6)], [2.2, .8], t('tusk'), t=.4) for m in (1, -1)]; return a.dots([(13, 20), (13, 21), (18, 20), (18, 21)], t('dark'), 0)
def crown(a, t):
    for x, y, k in ((4, 9, 'star'), (10, 6, 'gold'), (16, 1, 'star'), (22, 6, 'gold'), (28, 9, 'star')): a.poly([(x - 2.4, 17), (x, y), (x + 2.4, 17)], t(k), bulge=1.6, t=.3)
    a.ball(16, 19, 11.4, 6, t('plate')); a.poly([(3.6, 14.6), (28.4, 14.6), (27, 19.6), (5, 19.6)], t('gold'), bulge=3); a.poly([(16, 13.6), (18.8, 17), (16, 20.4), (13.2, 17)], t('rune'), bulge=1, t=.3); a.poly([(6.6, 19.6), (25.4, 19.6), (24, 25), (8, 25)], t('plate'), bulge=2, t=-.8); a.poly([(7, 22), (16, 23.6), (25, 22), (22, 27.4), (16, 31.6), (10, 27.4)], t('star'), bulge=3, grain=1.2); return a.limb([(4.8, 20.6), (9, 23.6), (16, 22.4), (23, 23.6), (27.2, 20.6)], 1.9, t('star'), t=.8)
HATS.update(lost_train=cap, piggy_bank=hog, white_dwarf=crown)
LOOKS.update(lost_train=('coat', 'brass', 'iron', 'iron'), piggy_bank=('gold', 'rune', 'cloth', 'deep'), white_dwarf=('plate', 'gold', 'cloak', 'plate')); LEGS.update(piggy_bank='cloth', white_dwarf='cloak')
MADE.update(lost_train=('ghost_coal', 'whistling_brass'), piggy_bank=('cold_cash', 'golden_crackling'), white_dwarf=('beard_of_light', 'dense_matter'))
LEATHER.update(lost_train='minecraft:iron_ingot', piggy_bank='minecraft:gold_ingot', white_dwarf='minecraft:diamond')
