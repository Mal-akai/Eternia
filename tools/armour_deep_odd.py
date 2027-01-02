"""Armour from the bosses in tools/bosses_deep_odd.py, five sets. armour_deep.py hands them out with its own."""
import math
from sculpt import arc
from boss_armour import frame
from armour_deep import M, GOLD, BONE, WOOD, S, C, worn, dome, around, skirt, cuffs, HATS, LOOKS, LEGS, MADE, LEATHER
IRON = '0c0e14 1a1e28 2c3240 444c5c 626c7e 8a94a4'
# ---------------------------------------------------------------- Minor Inconvenience: dungarees, a helmet, and ears that are not yours
KID = {'helm': M('5c3804 98600c d09418 f4c438 ffe880'), 'scale': M('2c120c 542418 843c24 b45c34 d8844c f4b478', 'scale'), 'cloth': M('0c1c34 183458 285484 4078ac 6ca0d0', 'fur'), 'strap': M('200e0a 40201a 6a3424 945034', 'bark'), 'iron': M(IRON), 'flame': M('d04408 f88820 ffc850 fff0a8', 'glow'), 'wood': M(WOOD, 'bark'), 'claw': M(BONE, 'horn'), 'dark': M('040406 0c0a10 181420')}
@worn('minor_inconvenience', KID, dict(head='strap', chest='cloth', sleeve='scale', glove='strap', belt='strap', leg='cloth', shoe='scale'), ('Borrowed Helmet', 'Torch Pack', 'Digging Dungarees', 'Tunnel Feet'))
def minor():
    a = frame(KID)
    for k in range(4): a.box('head', [-5.7 + k * .5, 30.4 + k * 1.3, -5.7 + k * .5], [11.4 - k, 1.6, 11.4 - k], 'helm', t=.1 + .25 * k)
    a.box('head', [-6.4, 29.8, -7.4], [12.8, 1, 13.8], 'helm', [3, 0, 0], t=-.3); a.box('head', [-.9, 35.2, -4.4], [1.8, 1.1, 8.8], 'helm', t=.9); a.round(a.bar, 'head', (0, 33, -5.2), (0, 33, -7.2), 4, 4, 'iron', 0); a.round(a.bar, 'head', (0, 33, -7), (0, 33, -7.8), 3, 3, 'flame', 0)
    for m in (1, -1): a.horn('head', arc((m * 5, 29, 1), (m, .3, .3), (m * .2, .9, .5), 3, 2.6), 3, .7, 'scale', t=.5); a.box('head', [m * 5 - .5, 24.6, -2.6], [1, 5.6, 1.6], 'strap')
    a.box('body', [-3.4, 14, -3.7], [6.8, 6.4, 1.1], 'cloth', t=.5); a.box('body', [-1.7, 15.2, -4.3], [3.4, 2.6, .8], 'cloth', t=-.5); [a.box('body', [m * 2.9 - .7, 19.4, -4.3], [1.4, 1.4, .8], 'helm') for m in (1, -1)]; [a.bar('body', (m * 2.9, 20, -3.6), (m * 3.4, 24.6, -2.6), 1.3, 1, 'strap', t=.4) for m in (1, -1)]
    a.box('body', [-4.4, 13.6, 2.8], [8.8, 8.4, 4], 'strap', t=.1); a.box('body', [-4.8, 20.6, 2.6], [9.6, 2, 4.8], 'strap', t=.6); a.box('body', [-2.2, 15, 6.5], [4.4, 3.6, 1], 'strap', t=.5)
    for i, (x, l, g) in enumerate(((-3, 6, 12), (0, 7.4, -3), (3, 5.4, -14))): a.box('body', [x - .5, 21, 4.4], [1, l, 1], 'wood', [-24, 0, g], (x, 21, 5)); a.box('body', [x - .8, 21 + l, 4.1], [1.6, 1.8, 1.6], 'flame' if i == 1 else 'dark', [-24, 0, g], (x, 21, 5))
    a.box('arm_{s}', [3.2, 20.6, -3.3], [6, 3.6, 6.6], 'cloth', [0, 0, -8], t=.4); a.box('arm_{s}', [2.9, 13, -3.1], [6.2, 2.4, 6.2], 'strap', t=.4); [a.horn('arm_{s}', [(4.4 + i * 1.6, 13, -2.8), (4.4 + i * 1.6, 11.4, -3.8)], 1, .4, 'claw') for i in range(3)]
    a.box('waist', [-4.9, 11.4, -2.9], [9.8, 1.6, 5.8], 'strap'); a.box('waist', [-1.2, 11.2, -3.5], [2.4, 2, .8], 'helm', t=.5); a.box('waist', [3.4, 8.6, -3.3], [2.4, 3.4, 2.4], 'strap', t=.4); a.horn('waist', [(0, 11.6, 2.8), (0, 9, 5.4), (.6, 7, 8.6), (1.4, 8, 11)], 3, .8, 'scale', t=.2)
    a.box('boot_{s}', [-1, 0, -4.4], [5.8, 2, 7.4], 'scale', t=.4); [a.horn('boot_{s}', [(.2 + i * 1.7, .9, -4.2), (.2 + i * 1.7, .6, -5.8)], 1.2, .5, 'claw') for i in range(3)]; a.box('boot_{s}', [-.8, 4.8, -3], [5.4, 1.4, 6], 'strap', t=.4); return a
# ---------------------------------------------------------------- Knock Knock: a doorway to wear, with a knocker on the chest
DOOR = {'door': M('240c08 4c1c10 7c3018 a84c28 cc7440 eca46c', 'bark'), 'stone': M('0c1014 1c2028 30363f 4a525c 6a747e 8e98a0', 'bark'), 'brass': M(GOLD), 'iron': M(IRON), 'fur': M('100820 241440 402468 64409c 8c64c8', 'fur'), 'eye': M('c02008 ff6820 ffc040 fff8c0', 'glow'), 'lamp': M('c06810 ffb030 ffe080 fffce0', 'glow'), 'void': M('020104 08040e 120a1c'), 'claw': M(BONE, 'horn')}
@worn('knock_knock', DOOR, dict(head='stone', chest='door', sleeve='fur', glove='fur', belt='iron', leg='fur', shoe='stone'), ('Arch Helm', 'Front Door', 'Threshold Trousers', 'Doorstops'))
def knock():
    a = frame(DOOR); dome(a, 'stone')
    for i in range(7): g = math.pi * (i + .5) / 7; a.box('head', [6.2 * C(g) - 1.6, 31.4 + 5.4 * S(g) - 1.5, -6.2], [3.2, 3, 3.6], 'stone', [0, 0, math.degrees(g) - 90], t=.6 * S(i * 1.9))
    a.box('head', [-1.4, 35.6, -6.8], [2.8, 3.4, 4.6], 'stone', t=.9); a.box('head', [-.6, 36.3, -7.2], [1.2, 2, .8], 'eye')
    for m in (1, -1): a.box('head', [m * 5.9 - 1.2, 25, -6], [2.4, 6.4, 3], 'stone', t=.2 * m)
    a.bar('head', (6.4, 31, -5), (8.8, 31, -5), .7, .7, 'iron'); a.box('head', [7.8, 27.4, -6], [2, 2.6, 2], 'lamp'); a.box('head', [7.5, 29.8, -6.3], [2.6, .8, 2.6], 'iron')
    for i in range(4): a.box('body', [-4.4 + i * 2.2, 12.6, -3.9], [2.1, 11, 1.3], 'door', t=.4 * S(i * 2.1))
    for y in (14, 21): a.box('body', [-4.6, y, -4.3], [7, 1.2, 1], 'iron', t=.3); [a.box('body', [x, y + .2, -4.6], [.8, .8, .6], 'brass') for x in (-4, -1.4, 1.2)]
    a.box('body', [-1.9, 16.8, -4.6], [3.8, 3.4, 1.2], 'brass', t=.2); [a.box('body', [m * .9 - .4, 18.8, -5], [.8, .7, .6], 'void') for m in (1, -1)]
    for i in range(8): g, h = i * math.tau / 8, (i + 1) * math.tau / 8; a.bar('body', (1.5 * S(g), 16.4 + 1.5 * C(g), -5.2), (1.5 * S(h), 16.4 + 1.5 * C(h), -5.2), .6, .6, 'brass', .1, t=.5)
    a.box('body', [3, 17, -4.8], [1.3, 1.3, 1.2], 'brass', t=.9); a.box('body', [-4.6, 12.4, 2.5], [9.2, 11.4, 1.2], 'door', t=-.3); a.box('body', [-4.8, 14.6, 3.5], [9.6, 1.2, .8], 'iron'); a.box('body', [-4.8, 20.4, 3.5], [9.6, 1.2, .8], 'iron')
    for i, (x, y) in enumerate(((-1.6, 18.6), (1.2, 19), (0, 17))): a.box('body', [x - .5, y - .5, 3.5], [1, 1, .6], 'eye', [0, 0, 45])
    a.box('arm_{s}', [3, 21, -3.6], [7, 3.8, 7.2], 'stone', [0, 0, -10], t=.4); a.box('arm_{s}', [7.6, 19.4, -2], [2.4, 2, 4], 'stone', [0, 0, -10]); cuffs(a, 'fur') if 0 else a.box('arm_{s}', [2.9, 13, -3.1], [6.2, 2.6, 6.2], 'iron', t=.2); [a.horn('arm_{s}', [(4 + i * 1.4, 13, -2.8), (4 + i * 1.4, 10.6, -3.8)], 1, .4, 'claw') for i in range(4)]
    a.box('waist', [-5, 11.2, -3], [10, 1.9, 6], 'iron'); a.box('waist', [-1.3, 10.8, -3.8], [2.6, 2.8, 1], 'brass', t=.4); a.box('waist', [-.3, 11.4, -4.1], [.7, 1.4, .6], 'void'); skirt(a, 9, 11.4, 3.7, 4.4, 'fur'); [a.box('waist', [m * 4.3 - .2, 8, -3.6], [.7, 3.4, .7], 'brass', [0, 0, 8 * m]) for m in (1, -1)]
    a.box('boot_{s}', [-1.2, 0, -4.6], [6.2, 2.6, 7.8], 'stone', t=.3); a.box('boot_{s}', [-.9, 2.4, -3.2], [5.6, 1, 6.2], 'iron'); a.box('boot_{s}', [-.8, 5, -3], [5.4, 1.5, 6], 'stone', t=-.2); return a
# ---------------------------------------------------------------- Magnetic Personality: one red half, one blue, and things that stick to it
MAG = {'iron': M('10141c 222a36 3a4656 586678 7e8ea0 acbaca'), 'dark': M('08090e 14171f 232833 363d4a'), 'red': M('4c060c 8c1018 c8242c ec5048 ff9080'), 'blue': M('08164c 103490 2460d0 5094f4 98c8ff'), 'steel': M('5c6470 8c96a4 bcc6d0 e4ecf2 ffffff'), 'copper': M('34140c 6c2c18 a84c28 d87c48 f8b488'), 'plus': M('c81810 ff5838 ffb088 fff0e0', 'glow'), 'minus': M('1450d8 38a0ff 98dcff f0fcff', 'glow'), 'rust': M('200e0a 40201a 6a3424 945034', 'bark')}
@worn('magnetic_personality', MAG, dict(head='iron', chest='iron', sleeve='dark', glove='steel', belt='copper', leg='dark', shoe='iron'), ('Horseshoe Helm', 'Attractive Chestplate', 'Coiled Greaves', 'Clingy Boots'))
def magnet():
    a = frame(MAG); dome(a, 'iron')
    for m, k, e in ((1, 'blue', 'minus'), (-1, 'red', 'plus')):
        for i in range(4): g = i * .42 + .2; a.box('head', [m * 5.6 * S(g) - 1.9, 40 - 4.6 * C(g) - 1.9, -2.2], [3.8, 3.8, 4.8], k, [0, 0, m * math.degrees(g)], t=.3 - i * .15)
        a.box('head', [m * 6 - 1.9, 39, -2.3], [3.8, 4.6, 5], k, t=.4); a.box('head', [m * 6 - 2.1, 43, -2.5], [4.2, 3, 5.4], 'steel'); a.box('head', [m * 6 - 1.3, 45.8, -1.5], [2.6, .8, 3.4], e); a.box('head', [m * 5.2 - .8, 25, -4.4], [1.6, 6, 5], k, t=.2)
        a.box('body', [m * 2.4 - 2.2, 17.6, -3.9], [4.4, 5.4, 1.2], k, [0, 0, 4 * m], t=.3); a.box('body', [m * 2.2 - 1.9, 12.8, -3.6], [3.8, 4.6, 1], 'iron', t=.5)
    a.box('head', [-5.3, 29.8, -5.6], [10.6, 1.4, 1.2], 'copper'); a.box('body', [-2.7, 20, -4.4], [1.9, .7, .8], 'plus'); a.box('body', [-2.1, 19.4, -4.4], [.7, 1.9, .8], 'plus'); a.box('body', [.8, 20, -4.4], [1.9, .7, .8], 'minus')
    a.box('body', [-4.4, 14, 2.5], [8.8, 9, 1.2], 'iron', t=.1); [a.box('body', [-3.4, 14.8 + i * 1.7, 3.3], [6.8, 1, 1.1], 'copper', t=.5 - i % 2 * .6) for i in range(5)]; a.round(a.bar, 'body', (3, 21.4, 3.4), (3.4, 21.8, 4.4), 3.2, 3.2, 'steel', 0, t=-.2); a.box('body', [-4.6, 12, 3.8], [1, 9, 1], 'steel', [0, 0, 24]); a.box('body', [-5.6, 14, 3.5], [3, 1, 1.5], 'rust', [0, 0, 24])
    for s, m, k, e in (('l', 1, 'blue', 'minus'), ('r', -1, 'red', 'plus')):
        A = f'arm_{s}'; x = lambda v, w: m * v - (w if m < 0 else 0); a.box(A, [x(3, 7), 21, -3.7], [7, 3.9, 7.4], k, [0, 0, -12 * m], t=.3); a.box(A, [x(3.4, 6), 24.4, -3], [6, 1.2, 6], 'steel', [0, 0, -12 * m]); a.box(A, [x(9.4, .8), 22, -1], [.8, 1.6, 2], e, [0, 0, -12 * m]); [a.box(A, [x(2.9, 6.2), 17 + i * 1.5, -3.1], [6.2, .8, 6.2], 'copper', t=.4) for i in range(2)]; a.box(A, [x(2.8, 6.4), 13, -3.2], [6.4, 2.6, 6.4], k, t=.1); a.box(A, [x(2.7, 6.6), 12.4, -3.3], [6.6, 1, 6.6], 'steel')
    a.box('waist', [-5, 11.3, -3], [10, 1.8, 6], 'copper'); a.box('waist', [-2, 10.9, -3.9], [2, 2.6, 1.1], 'red', t=.4); a.box('waist', [0, 10.9, -3.9], [2, 2.6, 1.1], 'blue', t=.4); [a.box('waist', [m * 4.4 - 1.4, 7.6, -3.2], [2.8, 4, 6.4], 'iron', [0, 0, 9 * m], t=.4) for m in (1, -1)]
    a.box('boot_{s}', [-1.2, 0, -4.6], [6.2, 2.4, 7.8], 'iron', t=.3); a.box('boot_{s}', [-1.4, 0, -4.9], [6.6, 1, 8.4], 'steel'); a.box('boot_{s}', [-.8, 4.8, -3], [5.4, 1.6, 6], 'copper', t=.3); return a
# ---------------------------------------------------------------- Lord Byrn: a candle for a hat, a ruff and a velvet coat
POEM = {'wax': M('8c6c48 b89868 dcc090 f4e2b8 fff6dc ffffff', 'skin'), 'plum': M('1c0824 381040 5c1c64 8c3090 bc5cbc e89ce0', 'fur'), 'gold': M(GOLD), 'paper': M('8c7450 b89c6c dcc490 f4e6bc fffae0', 'skin'), 'flame': M('e04808 ff8c18 ffc848 fff4b0', 'glow'), 'ink': M('08040c 180c20 2c1838'), 'quill': M('581020 941c30 d03c48 f47868 ffc0a0', 'feather'), 'dark': M('14080c 2c141c 48242c')}
@worn('wax_poetic', POEM, dict(head='wax', chest='plum', sleeve='plum', glove='wax', belt='gold', leg='plum', shoe='dark'), ('Candle Crown', 'Velvet Coat', 'Verse Breeches', 'Buckled Shoes'))
def wax():
    a = frame(POEM); dome(a, 'wax')
    for i, (g, p) in enumerate(around(11, 5.2, 31.4, .2)): l = 1.4 + 3.4 * abs(S(i * 1.9)) * (.3 if p[2] < -3 else 1); a.horn('head', [(p[0], 33, p[2]), (p[0] * 1.05, 32 - l, p[2] * 1.05)], 2.1, 1.3, 'wax', t=.4 * S(i * 3))
    a.leg('head', (0, 40, 0), (0, 34, 0), 6.6, 6.6, 'wax', 0, t=.4); a.leg('head', (0, 35.4, 0), (0, 34, 0), 9, 9, 'gold', 0, t=.3); [a.horn('head', [(3.3 * S(g), 40, 3.3 * C(g)), (3.5 * S(g), 37.4 - i % 2, 3.5 * C(g))], 1.5, 1, 'wax', t=.6) for i, g in enumerate((.4, 1.9, 3.3, 4.8))]
    a.box('head', [-.3, 40, -.3], [.6, 1.6, .6], 'ink'); a.box('head', [-1.6, 41.2, -1.6], [3.2, 2.8, 3.2], 'flame', [0, 45, 0]); a.horn('head', [(0, 43.6, 0), (-.5, 46, .2), (.3, 48.4, 0)], 2.6, .6, 'flame', t=.5)
    for m in (1, -1): a.horn('head', [(m * .4, 26.2, -5.4), (m * 2.2, 25.8, -5.7), (m * 3.7, 27, -5.4)], .9, .4, 'ink')
    for k in range(14): g = k * math.tau / 14; a.box('body', [5.3 * S(g) - 1.6, 22.8 + (k % 2) * .5, 4.1 * C(g) - .8], [3.2, 1.7, 1.7], 'paper', [0, math.degrees(g), 0], t=.4 - (k % 2) * .8)
    for m in (1, -1): a.box('body', [m * 2.8 - 1.8, 12.2, -3.7], [3.6, 10.8, 1], 'plum', [0, 0, 5 * m], t=.6); [a.box('body', [m * 2.3 - .5, y, -4.1], [1, 1, .6], 'gold', [0, 0, 45]) for y in (13.6, 16.4, 19.2)]; a.lock('body', (m * .9, 23, -4.3), 2.2, 4.4, 'paper', [-5, 0, 10 * m], t=.5); a.lock('waist', (m * 2.5, 12, 3.1), 4.8, 9.6, 'plum', [13, 0, 4 * m], t=.2)
    a.box('body', [3.6, 15, 3], [.7, 11, .7], 'gold', [0, 0, -28]); [a.leaves('body', [1.6 + i * .9, 19.4 + i * 1.7, 2.8], [3.4, 2.6, .9], 'quill', [0, 0, -28], .3 * (i % 2)) for i in range(4)]; a.box('body', [-4, 15.4, 2.9], [5, 1.8, 1.8], 'paper', [0, 0, 18])
    a.round(a.post, 'arm_{s}', (5.8, 25, 0), (6, 21, 0), 7.4, 7.4, 'plum', 0, t=.5); a.box('arm_{s}', [2.8, 20.2, -3.3], [6.4, .9, 6.6], 'gold'); a.box('arm_{s}', [2.7, 13.2, -3.3], [6.6, 1.8, 6.6], 'paper', t=.3); a.box('arm_{s}', [2.9, 14.8, -3.1], [6.2, 2.4, 6.2], 'plum', t=.6)
    a.box('waist', [-4.9, 11.6, -2.9], [9.8, 1.4, 5.8], 'gold'); a.box('waist', [-1.3, 11.1, -3.6], [2.6, 2.4, .9], 'gold', t=.6); a.box('waist', [-.6, 11.7, -4], [1.2, 1.2, .6], 'flame')
    a.box('boot_{s}', [-.9, 0, -4], [5.6, 2.2, 7], 'dark', t=.4); a.box('boot_{s}', [.4, 1.6, -4.6], [3, 1.8, 1.2], 'gold', t=.5); a.box('boot_{s}', [-.8, 4.6, -3], [5.4, 1.4, 6], 'paper', t=.3); [a.horn('boot_{s}', [(x, 4.8, -2.9), (x, 2.8, -3.2)], 1.1, .8, 'wax', t=.4) for x in (0, 1.8, 3.6)]; return a
# ---------------------------------------------------------------- Loophole: a suit with a hole in it, and a halo that was argued for
LAW = {'suit': M('06080c 10141c 1c2430 2c3848 445468 687c94', 'fur'), 'shell': M('1c1028 38204c 583478 8050a4 a87ccc d4b0ec'), 'bone': M('7c7488 a8a0b4 d0cad8 f0ecf4 ffffff', 'horn'), 'gold': M(GOLD), 'void': M('000004 04040c 0a0a18'), 'blue': M('0c54d8 2c9cff 90e0ff f4ffff', 'glow'), 'orange': M('d04c00 ff8c18 ffc870 fff8e0', 'glow'), 'tie': M('4c1404 8c2c08 d05410 f88c30 ffc478', 'fur'), 'paper': M('8c8874 bcb89c e0dcc4 f8f6e8', 'skin'), 'case': M('200c08 40180c 642c14 8c4420 b86834', 'bark')}
@worn('loophole', LAW, dict(head='shell', chest='suit', sleeve='suit', glove='bone', belt='gold', leg='suit', shoe='shell'), ('Disputed Halo', 'Suit with a Hole', 'Long Legal Trousers', 'Loafers of the Law'))
def loophole():
    a = frame(LAW); dome(a, 'shell')
    def hoop(bone, c, r, w, mat, n=12, axis='z', **k):
        at = lambda g: (c[0] + r * S(g), c[1] + r * C(g), c[2]) if axis == 'z' else (c[0] + r * S(g), c[1], c[2] + r * C(g))
        for i in range(n): a.bar(bone, at(i * math.tau / n), at((i + 1) * math.tau / n), w, w, mat, w * .2, **k)
    hoop('head', (0, 39, 0), 5, 1, 'orange', axis='y'); hoop('head', (0, 39, 0), 3.8, .5, 'gold', axis='y'); a.bar('head', (0, 34, 4.6), (0, 39, 4.9), .7, .7, 'gold')
    for m, e in ((1, 'blue'), (-1, 'orange')):
        hoop('head', (m * 2.3, 28.2, -5.5), 1.9, .6, 'gold', 10, t=.5); a.box('head', [m * 2.3 - .5, 31.2, -5.7], [1, 1, .6], e, [0, 0, 45]); [a.horn('head', arc((m * 4.8, 31 + i * 1.2, 1 + i * 1.6), (m, .3 + .4 * i, .6), (m * .2, .8, .9), 3, 2), 2.2 - i * .4, .5, 'shell', t=.3 * i) for i in range(3)]
        a.box('body', [m * 3 - 1.5, 16.4, -3.9], [3, 7.4, 1.1], 'suit', [0, 0, 16 * m], t=.6); a.lock('waist', (m * 2.5, 12, 3.1), 4.6, 11, 'suit', [12, 0, 4 * m], t=.2)
    a.box('body', [-.9, 21.4, -4.3], [1.8, 1.6, 1.1], 'tie', t=.6); a.box('body', [-.7, 18.6, -4], [1.4, 3, .8], 'tie')
    for z, e in ((-3.4, 'blue'), (3.1, 'orange')): a.round(a.bar, 'body', (0, 15.6, z - .5), (0, 15.6, z + .5), 5.6, 5.6, 'void', 0); hoop('body', (0, 15.6, z + (-.5 if z < 0 else .5)), 2.9, .9, e, 14); hoop('body', (0, 15.6, z + (-.2 if z < 0 else .2)), 3.7, .7, 'gold', 14); [a.box('body', [1.3 * S(g) - .3, 15.6 + 1.3 * C(g) - .3, z + (-.9 if z < 0 else .5)], [.6, .6, .5], 'orange' if z < 0 else 'blue', [0, 0, 45]) for g in (.4, 2.4, 4.4)]
    a.box('arm_{s}', [3, 21.4, -3.5], [6.8, 3, 7], 'suit', [0, 0, -12], t=.5); a.horn('arm_{s}', arc((8.6, 24.4, 0), (1, .6, 0), (.2, 1, 0), 3, 1.8), 2.4, .5, 'bone'); a.box('arm_{s}', [2.8, 13.2, -3.2], [6.4, 1.6, 6.4], 'paper'); a.box('arm_{s}', [8.6, 13.6, -.6], [.9, .9, 1.2], 'gold')
    a.box('waist', [-4.9, 11.5, -2.9], [9.8, 1.5, 5.8], 'gold', t=-.2); a.box('waist', [-1, 11.3, -3.5], [2, 1.9, .8], 'blue'); a.box('waist', [4.6, 6.4, -2.6], [1.8, 4.6, 6], 'case', [0, 0, 5], t=.3); a.box('waist', [4.4, 8.6, -1.6], [2.3, 1.2, 1], 'gold', [0, 0, 5]); a.box('waist', [4.4, 8.6, 1.4], [2.3, 1.2, 1], 'gold', [0, 0, 5])
    a.box('boot_{s}', [-.9, 0, -4.4], [5.6, 2, 7.4], 'shell', t=.4); a.box('boot_{s}', [-.6, 1.8, -3.8], [5, .8, 3], 'gold'); a.box('boot_{s}', [-.8, 4.8, -3], [5.4, 1.2, 6], 'gold', t=-.1); return a

# ---------------------------------------------------------------- pictures
def hard(a, t):
    a.poly([(8, 20), (24, 20), (23, 31), (9, 31)], t('strap'), bulge=2, t=-.4); [a.poly([(16 + m * 9, 21), (16 + m * 15, 15), (16 + m * 11, 25)], t('scale'), bulge=1.4, t=.3) for m in (1, -1)]; a.ball(16, 15.4, 11, 9.4, t('helm'), t=.2); a.limb([(16, 6), (16, 15)], 2.2, t('helm'), t=.9); a.poly([(3.4, 17), (28.6, 17), (27, 21), (5, 21)], t('helm'), bulge=2, t=-.1); a.ball(16, 14, 4.6, 4.6, t('iron')); return a.ball(16, 14, 3, 3, t('flame'), t=.5)
def archway(a, t):
    a.poly([(5, 30.6), (5, 13), (9, 5.6), (16, 2.6), (23, 5.6), (27, 13), (27, 30.6)], t('stone'), bulge=3, grain=1.1); a.poly([(9.4, 31), (9.4, 15), (12, 10.4), (20, 10.4), (22.6, 15), (22.6, 31)], t('void'), bulge=1); [a.limb([(x, y), (x2, y2)], .9, t('void'), t=.6) for x, y, x2, y2 in ((6, 15, 9, 16), (6, 22, 9, 22), (23, 16, 26, 15), (23, 22, 26, 22), (10, 5.6, 12.4, 10), (22, 5.6, 19.6, 10))]
    a.poly([(13.4, 1), (18.6, 1), (18, 9), (14, 9)], t('stone'), bulge=1.4, t=.8); a.ball(16, 5.4, 1.4, 2, t('eye'), t=.4); [a.ball(x, y, 1.5, 1.5, t('eye'), t=.4) for x, y in ((13, 17), (18.6, 16.6), (16, 20.6))]; return a.ball(27.6, 18, 2.4, 3, t('lamp'), t=.5)
def shoe(a, t):
    for m, k in ((-1, 'red'), (1, 'blue')): a.limb([(16, 15.4), (16 + m * 6, 13.6), (16 + m * 8.4, 9), (16 + m * 8.4, 4)], 5, t(k), t=.3); a.poly([(16 + m * 8.4 - 3, 1), (16 + m * 8.4 + 3, 1), (16 + m * 8.4 + 3, 5), (16 + m * 8.4 - 3, 5)], t('steel'), bulge=1, t=.5)
    a.ball(16, 21, 10, 8, t('iron')); a.poly([(6.6, 21), (25.4, 21), (24, 31), (8, 31)], t('iron'), bulge=2, t=-.6); a.limb([(6, 20.6), (26, 20.6)], 2, t('copper'), t=.4); return a.poly([(11, 24), (21, 24), (20, 31), (12, 31)], t('dark'), bulge=1)
def candle(a, t):
    a.ball(16, 3.6, 2.6, 3.4, t('flame'), t=.5); a.poly([(12.4, 7), (19.6, 7), (19.6, 15), (12.4, 15)], t('wax'), bulge=1.6, t=.5); a.poly([(9, 13.6), (23, 13.6), (21.6, 17), (10.4, 17)], t('gold'), bulge=1.4, t=.3); a.ball(16, 21, 10.4, 7, t('wax')); a.poly([(6, 21), (26, 21), (25, 31), (7, 31)], t('wax'), bulge=2, t=-.4); [a.limb([(x, 19), (x, y)], 2.4, t('wax'), t=.7) for x, y in ((7.6, 27), (12, 24), (20.6, 25), (24.6, 28.6))]; a.poly([(11, 25.6), (21, 25.6), (20, 31), (12, 31)], t('dark'), bulge=1); return a.limb([(10, 29), (13, 27.6), (16, 28.4), (19, 27.6), (22, 29)], 1, t('ink'), t=.2)
def halo(a, t):
    a.limb([(16 + 9 * S(i * math.tau / 18), 4.6 + 2.8 * C(i * math.tau / 18)) for i in range(19)], 1.9, t('orange'), t=.4); [a.limb([(16 + m * 9, 15), (16 + m * 13.4, 11), (16 + m * 13, 6.6)], [3.4, 1], t('shell'), t=.5) for m in (1, -1)]; a.ball(16, 19, 11, 9, t('shell'), grain=.7); a.poly([(6.4, 21), (25.6, 21), (24, 31), (8, 31)], t('shell'), bulge=2, t=-.5)
    for m, e in ((-1, 'orange'), (1, 'blue')): a.ball(16 + m * 4.8, 21.6, 4.6, 4.6, t('gold'), t=.3); a.ball(16 + m * 4.8, 21.6, 3, 3, t('void')); a.ball(16 + m * 4.8, 21.6, 1.4, 1.4, t(e), t=.5)
    return a.limb([(14.6, 21), (17.4, 21)], 1.2, t('gold'), t=.5)
HATS.update(minor_inconvenience=hard, knock_knock=archway, magnetic_personality=shoe, wax_poetic=candle, loophole=halo)
LOOKS.update(minor_inconvenience=('cloth', 'strap', 'scale', 'scale'), knock_knock=('door', 'iron', 'fur', 'stone'), magnetic_personality=('iron', 'copper', 'dark', 'iron'), wax_poetic=('plum', 'gold', 'plum', 'dark'), loophole=('suit', 'gold', 'suit', 'shell')); LEGS.update(minor_inconvenience='cloth', knock_knock='fur', magnetic_personality='dark', wax_poetic='plum', loophole='suit')
MADE.update(minor_inconvenience=('scuffed_scale', 'borrowed_wick'), knock_knock=('stubborn_oak', 'creaky_hinge'), magnetic_personality=('heart_of_lodestone', 'polar_scrap'), wax_poetic=('vintage_wax', 'velvet_wick'), loophole=('loose_ends', 'bent_glass'))
LEATHER.update(minor_inconvenience='minecraft:leather', knock_knock='minecraft:iron_ingot', magnetic_personality='minecraft:iron_ingot', wax_poetic='minecraft:gold_ingot', loophole='minecraft:diamond')
