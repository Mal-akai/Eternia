"""Armour from the bosses in tools/bosses_deep_high.py, five sets. armour_deep.py hands them out with its own."""
import math
from sculpt import arc
from boss_kit import Icon
from boss_armour import frame
from armour_deep import M, GOLD, IRON, BONE, WOOD, S, C, worn, dome, around, skirt, cuffs, tone, HATS, LOOKS, LEGS, MADE, LEATHER, SPLIT
IVORY, EBONY = '5c5048 94857a c4b4a2 e8dcc8 fcf6e8 ffffff', '06050c 110e1c 211a32 382c50 5c4a78 8c78a8'
# ---------------------------------------------------------------- Hangover: furry, winged, and a cold cloth on top
BAT = {'fur': M('120c12 2c1c20 50302e 7c4c42 a87458 d4a880', 'fur'), 'web': M('1c0c1c 3a1a30 602c44 8a4656 b46c6c d89c90'), 'cloth': M('10304c 1c5078 347ca4 64acc8 a4d8e4 e0f8fc', 'fur'), 'ice': M('347ca0 5cb0cc 98dcea d8f8fc ffffff'), 'claw': M(BONE, 'horn'), 'pink': M('5a1c3c 944060 cc7090 f0a8b8'), 'glass': M('0c2c18 1c5430 348450 64b47c a8dcb0 e4fce0'), 'gold': M(GOLD)}
@worn('hangover', BAT, dict(head='fur', chest='fur', sleeve='fur', glove='web', belt='cloth', leg='fur', shoe='web'), ('Headache Hood', 'Wing Cloak', 'Hungover Trousers', 'Roof Claws'))
def hangover():
    a = frame(BAT); dome(a, 'fur')
    for m in (1, -1): a.box('head', [m * 5 - 2, 32.4, -1.2], [4, 4.4, 1.5], 'fur', [-4, 0, -24 * m], t=.3); a.box('head', [m * 5.9 - 1.4, 36, -1.2], [2.8, 2.6, 1.4], 'fur', [-4, 0, -24 * m], t=.5); a.box('head', [m * 6.5 - .7, 38.2, -1.1], [1.4, 1.8, 1.2], 'fur', [-4, 0, -24 * m], t=.9); a.box('head', [m * 5.1 - 1.1, 33, -1.8], [2.2, 4.2, .8], 'pink', [-4, 0, -24 * m])
    a.box('head', [-3.4, 34.2, -4], [6.8, 2, 6.6], 'cloth', [6, 0, 5]); a.box('head', [-2.5, 35.8, -3], [5, 1.8, 4.6], 'cloth', [6, 0, 5], t=.5); a.box('head', [-.9, 37.3, -1.6], [2, 1.5, 2], 'gold', [6, 0, 5]); [a.box('head', [x, 34, -4.7], [1.4, 1.3, 1], 'ice', [6, 0, 5]) for x in (-2.6, -.4, 1.8)]
    for g, p in around(10, 4.8, 25, .1, 3.5): a.lock('body', p, 3.4, 4, 'fur', [-30, math.degrees(g) + 180, 0], t=.5)
    for m in (1, -1):                                              # folded wings for a cloak
        a.bar('body', (m * 2, 23, 3.4), (m * 7.4, 27.4, 5), 1.3, 1, 'fur', t=.4); a.horn('body', arc((m * 7.4, 27.4, 5), (m * .2, 1, -.2), (-m * .6, .6, -.4), 2, 1.5), 1.2, .6, 'claw')
        for i, (x, y) in enumerate(((9.6, 15), (7, 9.4), (3.8, 7.8))): a.bar('body', (m * 7.2, 27, 5), (m * x, y, 5.6), .8, .7, 'fur', t=.6)
        for i, (x, w, y, l) in enumerate(((6.2, 3.2, 14, 12.4), (3.6, 3.4, 10, 15), (.4, 3.4, 9.4, 14.6))): a.box('body', [m * x + (0 if m > 0 else -w), y, 4.8 + i * .12], [w, l, .5], 'web', [4, 0, 4 * m], t=.4 * (i % 2), ragged=1)
    a.box('body', [-1.6, 20.6, -4.4], [3.2, 3, 1], 'glass', t=.4); a.box('body', [-.6, 23.4, -4.3], [1.2, 1.2, .8], 'gold')
    a.leaves('arm_{s}', [3, 21.8, -3.6], [6.8, 4.4, 7.2], 'fur', [0, 0, -12], .6); cuffs(a, 'arm_{s}', 6, 15, 4.6, 3.4, 'fur', .5); [a.horn('arm_{s}', arc((8.4, 13.4, z), (.5, -1, 0), (-.3, -1, 0), 3, 1.2), 1.3, .5, 'claw') for z in (-1.8, 0, 1.8)]
    a.box('waist', [-4.9, 11.5, -2.9], [9.8, 1.6, 5.8], 'cloth'); a.box('waist', [2, 8.6, -3.7], [2.4, 3.6, 1.6], 'glass'); a.box('waist', [2.6, 12, -3.5], [1.2, 1.2, 1.2], 'claw'); skirt(a, 8, 11.8, 3.6, 4.2, 'fur', t=.2)
    for x in (.1, 1.9, 3.7): a.horn('boot_{s}', arc((x, 1.6, -3), (0, .3, -1), (0, -.9, -.8), 3, 1.2), 1.4, .5, 'claw')
    cuffs(a, 'boot_{s}', 1.9, 6.6, 5, 3.2, 'fur', .3); return a
# ---------------------------------------------------------------- Smelvin: bricks, a grate with fire behind it, and a chimney
FORGE = {'brick': M('30100e 541e18 7c3226 a04c38 c27050 dc9c78'), 'iron': M('121218 2a2a34 4a4a56 74747e a4a4aa dcdcdc'), 'hide': M('1e1410 38261c 5a3e2c 7e5a3e a07a54 c49c70', 'fur'), 'fire': M('8c2000 d04408 ff8820 ffc850 fff0a8', 'glow'), 'gold': M(GOLD), 'soot': M('08080a 141418 222228 363640')}
@worn('smelvin', FORGE, dict(head='iron', chest='brick', sleeve='hide', glove='hide', belt='iron', leg='hide', shoe='iron'), ('Chimney Helm', 'Furnace Chest', "Smith's Apron", 'Anvil Shoes'))
def smelvin():
    a = frame(FORGE); dome(a, 'iron'); a.box('head', [-5.4, 29.4, -6], [10.8, 3.4, 1.4], 'iron', [-8, 0, 0], t=.5); a.box('head', [-3.9, 30.1, -6.5], [7.8, 1.5, .8], 'fire', [-8, 0, 0]); [a.box('head', [x - .35, 29.9, -6.9], [.7, 1.9, .6], 'iron', [-8, 0, 0]) for x in (-2.4, 0, 2.4)]
    a.box('head', [1, 33.6, -.6], [3.8, 5.4, 3.8], 'brick', [0, 0, -5]); a.box('head', [.5, 38.4, -1.1], [4.8, 1.5, 4.8], 'iron', [0, 0, -5], t=.4); a.box('head', [1.7, 39.5, 0], [2.4, .7, 2.4], 'fire', [0, 0, -5]); [a.box('head', [m * 5.6 - 1, 28.8, -1.6], [2, 2.6, 2.6], 'gold') for m in (1, -1)]
    a.box('body', [-4.8, 13, -4], [9.6, 10.8, 1.6], 'brick'); a.box('body', [-3.2, 14.6, -4.7], [6.4, 6.2, 1], 'soot'); a.box('body', [-2.6, 15, -5], [5.2, 3.6, .7], 'fire'); a.box('body', [-1.5, 18.4, -5], [3, 1.5, .7], 'fire'); [a.box('body', [x - .4, 14.4, -5.5], [.8, 6.6, .7], 'iron', t=.4) for x in (-2, 0, 2)]; a.box('body', [-3.8, 20.6, -5.2], [7.6, 1.2, 1.6], 'iron', t=.5); a.box('body', [-3.8, 13.6, -5.2], [7.6, 1.1, 1.6], 'iron')
    a.box('body', [-4.8, 13, 2.5], [9.6, 10.8, 1.6], 'brick', t=-.2)
    for m in (1, -1): a.bar('body', (m * 2.8, 14, 4.6), (m * 2.8, 24, 4.9), 1.9, 1.9, 'iron', .3); a.horn('body', [(m * 2.8, 24, 4.9), (m * 3.4, 26.6, 5.3), (m * 4.6, 28.6, 5.4)], 1.9, 1.7, 'iron', t=.3); a.box('body', [m * 4.7 - 1, 28.2, 4.4], [2, .9, 2], 'fire')
    a.box('arm_{s}', [3, 22.4, -3.7], [7, 3.2, 7.4], 'iron', [0, 0, -10], t=.4); a.box('arm_{s}', [3.4, 25.2, -2.8], [5, 1.4, 5.6], 'brick', [0, 0, -10], t=.4); a.box('arm_{s}', [8.8, 23, -1], [2.4, 1.8, 2], 'iron', [0, 0, -10], t=.7); a.box('arm_{s}', [2.8, 13.2, -3.2], [6.4, 3.4, 6.4], 'hide', t=.5); [a.box('arm_{s}', [2.7, y, -3.3], [6.6, .6, 6.6], 'gold') for y in (13.4, 15.8)]
    a.box('waist', [-5, 11.4, -3], [10, 1.9, 6], 'iron'); a.box('waist', [-3.3, 3.8, -4.1], [6.6, 8.2, .9], 'hide', [5, 0, 0], [0, 12, -3], t=.4); a.box('waist', [-1.7, 11, -3.9], [3.4, 2.7, 1.1], 'gold', t=.4); a.bar('waist', (4.9, 5.4, .6), (5.1, 12, .2), .8, .8, 'hide', t=.8); a.box('waist', [4, 4.2, -1], [2.2, 2.2, 3.4], 'iron', t=.5)
    a.box('boot_{s}', [-1.3, 0, -3.8], [6.4, 1.8, 7.4], 'iron', t=.1); a.box('boot_{s}', [.1, 1.4, -6], [3.6, 1.6, 3.2], 'iron', t=.7); a.box('boot_{s}', [-.9, 5.2, -3.1], [5.6, 1.5, 6.2], 'brick'); a.box('boot_{s}', [.9, 2.8, -3.4], [2, 2, .8], 'fire'); return a
# ---------------------------------------------------------------- Hot Potato: a jacket potato's jacket
SPUD = {'peel': M('2a160c 4a2a18 70451f 96652e b98a48 dab26e', 'scale'), 'crust': M('0e0d12 1e1d26 32303c 4c4a58 6e6c7a 9896a2'), 'lava': M('8c2000 e04c08 ff9020 ffd060 fff6c0', 'glow'), 'leaf': M('0c2c10 1c5820 3c8c34 6cc050 a8e880', 'leaf'), 'foil': M('404a54 6a7884 98a8b4 c4d2da e8f2f6 ffffff'), 'flesh': M('a87818 dca838 f8d468 fff0a8 fffbe0'), 'rope': M('4a3a2a 7c6448 b0946c dcc498 f4e6c0')}
@worn('hot_potato', SPUD, dict(head='peel', chest='peel', sleeve='peel', glove='crust', belt='rope', leg='peel', shoe='crust'), ('Potato Head', 'Jacket Jacket', 'Foil Trousers', 'Mash Boots'))
def hot_potato():
    a = frame(SPUD); dome(a, 'peel'); a.box('head', [-3.6, 33.8, -3.8], [7.2, 2, 7], 'peel', [3, 0, -4], t=.5)
    for x, y, z, w in ((-3.6, 31.4, -6.1, 2), (2.8, 33, -5.7, 1.7), (-5.9, 30.6, 1, 1.9), (5, 31.2, 2, 1.8)): a.box('head', [x - w / 2, y - .7, z - .2], [w, 1.3, 1], 'crust')
    a.bar('head', (-1, 30, -6.4), (.6, 32, -6.2), .8, .8, 'lava'); a.bar('head', (.6, 32, -6.2), (-.4, 34.4, -5), .8, .8, 'lava')
    a.horn('head', [(.4, 35.4, 0), (1, 37.8, .2), (2.6, 39.4, 0)], .9, .7, 'rope', t=.4); a.box('head', [2.1, 39, -.8], [1.7, 1.7, 1.7], 'lava', [20, 30, 10]); a.leaves('head', [-3.2, 35, -1.4], [3.4, 2.4, 3], 'leaf', [0, 20, 16], .5)
    a.round(a.bar, 'body', (0, 18.2, 2.7), (0, 18.2, -2.7), 10.6, 6, 'peel', 0, t=.1)
    a.box('body', [-1.9, 13.6, -4.2], [3.8, 9.6, 1], 'flesh', t=.2); [a.leaves('body', [m * 2.6 - 1.3, 13.2, -4.6], [2.6, 10.4, 1.2], 'peel', [0, 0, 5 * m], .6) for m in (1, -1)]; a.box('body', [-1, 18.6, -4.8], [2, 1.7, .8], 'foil', [0, 0, 14], t=1); [a.box('body', [x, y, -4.7], [.8, .8, .7], 'leaf') for x, y in ((-1.3, 21.4), (.6, 16.6), (-.8, 15), (.9, 22))]
    for p, q in (((-3.6, 20, 4.4), (-.6, 18, 4.9)), ((-.6, 18, 4.9), (2.4, 21, 4.5)), ((-.6, 18, 4.9), (.4, 14.6, 4.6))): a.bar('body', p, q, .9, .8, 'lava')
    a.round(a.bar, 'arm_{s}', (6.3, 24, 3.2), (6.3, 24, -3.2), 6.8, 4, 'peel', 0, t=.4); a.box('arm_{s}', [5.2, 25.7, -1.4], [2, .9, 1.4], 'crust'); a.bar('arm_{s}', (9.3, 24.6, -1.6), (9.4, 22.4, .6), .8, .8, 'lava'); a.box('arm_{s}', [2.9, 13.3, -3.1], [6.2, 2.4, 6.2], 'foil', t=.2)
    a.box('waist', [-4.9, 11.5, -2.9], [9.8, 1.5, 5.8], 'rope'); a.box('waist', [-1.3, 9.4, -4], [2.8, 2.8, 2], 'peel', t=.5); a.horn('waist', [(.2, 12, -3.2), (.9, 13.2, -3.5), (1.9, 13.6, -3.5)], .7, .5, 'rope'); a.box('waist', [1.5, 13.2, -4], [1, 1, 1], 'lava'); skirt(a, 8, 11.8, 3.8, 4.8, 'foil', t=.2)
    a.box('leg_{s}', [.6, 5.4, -3.1], [3, 2.6, 1], 'peel', t=.5); a.box('boot_{s}', [-1.1, 0, -4.8], [6, 2.6, 8], 'crust', t=.2); a.box('boot_{s}', [-1.2, 1, -4.9], [6.2, .7, 8.2], 'lava'); a.box('boot_{s}', [-1, 5.3, -3.2], [5.8, 1.5, 6.4], 'peel', t=.5); return a
# ---------------------------------------------------------------- Deadline: a hood, a clock and a lot of cloth
DEATH = {'robe': M('08070e 14121e 221f32 353149 504b68 7a7594', 'fur'), 'red': M('2c0610 540e1c 861c28 b83c38 dc7050', 'fur'), 'brass': M('2c1a08 543410 865a1e b48838 d8b868 f4e4a8'), 'face': M('6c5c3c a08c60 d4c090 f0e4bc fffbe8'), 'sand': M('a85c10 d08420 f0b840 ffe080 fff4c0', 'glow'), 'ink': M('08060c 140e1c 241a30 382c48'), 'bone': M(BONE, 'horn')}
@worn('deadline', DEATH, dict(head='robe', chest='robe', sleeve='robe', glove='ink', belt='brass', leg='robe', shoe='ink'), ('Final Hood', 'Overtime Coat', 'Last Minute Robe', 'Ticking Boots'))
def deadline():
    a = frame(DEATH); dome(a, 'robe'); a.box('head', [-5.6, 31.6, -6.8], [11.2, 2.4, 3.6], 'robe', [10, 0, 0], t=.5); [a.box('head', [m * 5.1 - .9, 24.6, -6.4], [1.8, 8, 3], 'robe', [0, 0, 4 * m], t=.3) for m in (1, -1)]
    a.horn('head', [(0, 34, 2), (0, 36, 5), (0, 35.4, 8), (0, 33, 9.6)], 5.4, 1, 'robe', t=.2); a.box('head', [-1.5, 33.6, -7.3], [3, 3, 1], 'brass', [10, 0, 45], t=.3); a.box('head', [-.6, 34.5, -7.8], [1.2, 1.2, .7], 'sand', [10, 0, 45])
    for k in range(4): a.box('body', [-3.4, 15.2, -4.3 - .02 * k], [6.8, 6.8, 1], 'brass', [0, 0, 22.5 * k])                        # the clock
    for k in range(3): a.box('body', [-2.5, 16.1, -4.9 - .02 * k], [5, 5, .7], 'face', [0, 0, 30 * k], t=.3)
    a.bar('body', (0, 18.6, -5.2), (0, 20.8, -5.2), .7, .5, 'ink'); a.bar('body', (0, 18.6, -5.2), (1.5, 17.7, -5.2), .7, .5, 'ink'); a.box('body', [-.5, 18.1, -5.6], [1, 1, .6], 'red')
    for g, p in around(9, 4.9, 25.2, .2, 3.6): a.lock('body', p, 3.8, 3.8, 'robe', [-34, math.degrees(g) + 180, 0], t=.5)
    for i, x in enumerate((-3.2, 0, 3.2)): a.lock('body', (x, 23.4, 3.7), 3.8, 15 + i % 2 * 2, 'robe' if i != 1 else 'red', [7, 0, 0], t=.3)
    a.leaves('arm_{s}', [2.9, 21.4, -3.8], [7, 4.8, 7.6], 'robe', [0, 0, -12], .8); a.box('arm_{s}', [3, 25.4, -3], [5.8, 1, 6], 'brass', [0, 0, -12], t=-.2); cuffs(a, 'arm_{s}', 6, 15.6, 5.2, 5, 'robe', .2); a.box('arm_{s}', [2.9, 15.2, -3.1], [6.2, 1, 6.2], 'brass')
    a.box('waist', [-4.9, 11.5, -2.9], [9.8, 1.6, 5.8], 'brass', t=-.3); a.box('waist', [-1.2, 6.8, -4.2], [2.4, 5.4, 1], 'red', [4, 0, 0]); skirt(a, 9, 11.8, 4, 8.6, 'robe', lean=-13, t=.3)
    a.box('waist', [3.4, 8.2, -4.2], [2, .7, 2], 'brass'); a.box('waist', [3.7, 8.8, -3.9], [1.4, 2.6, 1.4], 'sand'); a.box('waist', [3.4, 11.2, -4.2], [2, .7, 2], 'brass')
    a.box('boot_{s}', [-.8, 0, -4.8], [5.4, 2, 3.4], 'ink', t=.5); a.box('boot_{s}', [-.9, 5.2, -3.1], [5.6, 1.4, 6.2], 'brass', t=-.2); a.box('boot_{s}', [1, 2.6, -3.5], [1.8, 1.8, .9], 'face'); return a
# ---------------------------------------------------------------- Checkmate: one half plays white, the other black
CHESS = {'white': M(IVORY), 'black': M(EBONY), 'gold': M(GOLD), 'glow': M('3c1068 6c28a8 a050e8 cc90ff ecd0ff', 'glow'), 'mix': M('2c2638 463e54 6c6278 9890a0 c8c0cc ece8ee')}
@worn('checkmate', CHESS, dict(chest='mix', sleeve='mix', glove='gold', belt='gold', leg='mix', shoe='mix'), ('Crown of Both Sides', 'Chequered Plate', 'Checked Trousers', 'Rook Boots'))
def checkmate():
    a = frame(CHESS)
    for i, (g, p) in enumerate(around(12, 5.2, 31.4, .13)): a.box('head', [p[0] - 1.5, 30.2, p[2] - .6], [3, 2.6, 1.3], 'gold', [0, math.degrees(g), 0], t=-.3 + i % 2 * .5)
    for i, (g, p) in enumerate(around(8, 5.2, 32.6, .39)): h = 6.2 if C(g) < -.5 else 4.4; a.horn('head', [(p[0], 32.2, p[2]), (p[0] * 1.14, 32.2 + h * .6, p[2] * 1.14), (p[0] * 1.24, 32.2 + h, p[2] * 1.24)], 2, .6, 'white' if p[0] > 0 else 'black', t=.3); a.box('head', [p[0] * 1.26 - .7, 32 + h, p[2] * 1.26 - .7], [1.4, 1.4, 1.4], 'gold', t=.5)
    a.box('head', [-1, 30.6, -6.5], [2, 2, 1], 'glow', [0, 0, 45])
    for i in range(4):
        for j in range(4):
            for z in (-4, 3): a.box('body', [-4.8 + i * 2.4, 14 + j * 2.45, z], [2.4, 2.45, 1], 'white' if (i + j) % 2 else 'black', t=.3)
    a.box('body', [-1.3, 20.6, -4.7], [2.6, 2.6, 1], 'gold', [0, 0, 45]); a.box('body', [-.7, 21.2, -5.1], [1.4, 1.4, .8], 'glow', [0, 0, 45])
    for s, m, c, o in (('l', 1, 'white', 'black'), ('r', -1, 'black', 'white')):
        a.box('body', [m * 2.9 - 2.1, 23.6, 1.6], [4.2, 6.4, 1.4], c, [-14, 0, -12 * m], t=.4); a.box('body', [m * 3.6 - 2.1, 29.4, .6], [4.2, 1, 1.5], 'gold', [-14, 0, -12 * m])
        x = m * 6.4; a.box(f'arm_{s}', [x - 3.5, 21.8, -3.6], [7, 2.8, 7.2], c, [0, 0, -8 * m]); a.box(f'arm_{s}', [x - 3.1, 24.4, -3.2], [6.2, 1, 6.4], 'gold', [0, 0, -8 * m])      # a tower on each shoulder
        for g, p in around(4, 2.3, 0, .785): a.box(f'arm_{s}', [x + p[0] * 1.2 - 1, 25.2, p[2] * 1.2 - 1], [2, 2, 2], c, [0, 0, -8 * m], t=.4)
        a.box(f'arm_{s}', [m * 6 - 3.2, 13.2, -3.2], [6.4, 2.8, 6.4], c, t=.2); a.box(f'arm_{s}', [m * 6 - 3.3, 15.6, -3.3], [6.6, .8, 6.6], 'gold')
        for i in range(3): a.box('waist', [m * (.9 + i * 1.6) - 1.1, 5.4 + i * .8, -3.7 + i * .35], [2.2, 6.6 - i * .8, .9], c if i % 2 == 0 else o, [7, 0, 0], t=.3); a.box('waist', [m * (.9 + i * 1.6) - 1.1, 4.8 + i * .8, 2.9 - i * .35], [2.2, 7.2 - i * .8, .9], o if i % 2 == 0 else c, [-7, 0, 0], t=.3)
        x = m * 1.9; a.box(f'boot_{s}', [x - 3.2, 0, -3.6], [6.4, 1.8, 7], c, t=-.2); a.box(f'boot_{s}', [x - 1.9, 1.2, -5.2], [3.8, 1.5, 3], c, t=.3); a.box(f'boot_{s}', [x - 2.9, 4.8, -3], [5.8, 1.1, 6], 'gold'); [a.box(f'boot_{s}', [x + u * 2.1 - .9, 5.7, v * 2.1 - .9], [1.8, 1.7, 1.8], c, t=.4) for u in (1, -1) for v in (1, -1)]
    a.box('waist', [-5, 11.4, -3], [10, 1.8, 6], 'gold'); a.box('waist', [-1.2, 11.1, -3.9], [2.4, 2.4, 1], 'glow', [0, 0, 45]); return a

# ---------------------------------------------------------------- pictures
def both(f): return [f(-1, lambda v: 16 - v), f(1, lambda v: 16 + v)]
def hood(a, t):
    both(lambda s, x: (a.poly([(x(3), 13), (x(13.4), 1), (x(13.6), 16)], t('fur'), bulge=2.6), a.poly([(x(6.4), 12), (x(12), 4.6), (x(11.6), 14)], t('pink'), bulge=1.6))); a.ball(16, 19, 11.6, 10, t('fur'), grain=1.4); a.poly([(9, 21), (23, 21), (22, 30), (10, 30)], t('fur'), bulge=2, t=-2)
    a.poly([(7, 12), (10, 7), (22, 6), (25.4, 11), (22, 14.4), (10, 15)], t('cloth'), bulge=4); a.ball(16.4, 5.4, 2.8, 2.2, t('gold')); return a.dots([(11, 9), (12, 9), (18, 10), (21, 8), (14, 12)], t('ice'), 3)
def chimney(a, t):
    a.poly([(17, 11), (17.4, 3), (24, 2), (25, 11)], t('brick'), bulge=2, grain=1); a.limb([(16, 3.4), (25.4, 2.2)], 2.6, t('iron'), t=.5); a.ball(16, 18, 12, 10.4, t('iron')); a.poly([(5, 17), (27, 17), (26, 28), (6, 28)], t('iron'), bulge=4, t=.3); a.poly([(8, 19), (24, 19), (23, 24.6), (9, 24.6)], t('fire'), bulge=2)
    [a.limb([(x, 18.6), (x, 25)], 1.5, t('iron'), t=.6) for x in (11, 16, 21)]; return both(lambda s, x: a.ball(x(12), 20, 2.4, 3, t('gold'))) and a
def spud(a, t):
    a.limb([(16, 8), (17.4, 4), (21, 2.6)], 1.4, t('rope')); a.ball(22.4, 2.6, 2.3, 2.1, t('lava'), t=.7); a.poly([(5, 18), (7, 10), (14, 6), (22, 7), (27, 13), (27.4, 21), (24, 28), (8, 28.6)], t('peel'), bulge=6, grain=1.5); a.poly([(9, 21), (23, 21), (22, 30), (10, 30)], t('peel'), bulge=2, t=-2)
    a.limb([(13, 10), (16, 14), (14.6, 18.4)], 1.5, t('lava'), edge=0).limb([(16, 14), (20, 12.4)], 1.3, t('lava'), edge=0); a.ball(8.4, 15, 1.7, 1.2, t('crust')); a.ball(23, 17, 1.7, 1.2, t('crust')); return a.limb([(13.6, 7), (9.6, 4)], [3, 1.2], t('leaf'))
def final(a, t):
    a.poly([(16, .6), (25, 7), (28, 18), (27, 30), (21, 27), (11, 27), (5, 30), (4, 18), (7, 7)], t('robe'), bulge=6, grain=1.1, t=.4); a.poly([(16, 10), (22, 14), (22.6, 24), (16, 28), (9.4, 24), (10, 14)], t('ink'), bulge=3); a.dots([(13, 18), (13, 19), (18, 18), (18, 19)], t('sand'), 3)
    a.ball(16, 7.4, 3.4, 3.4, t('brass'), t=.3); return a.ball(16, 7.4, 1.5, 1.5, t('sand'), t=.6)
def crown(a, t):
    for k, (x0, x1, x2, y) in enumerate(((4, 3, 9, 8), (9, 11, 15, 4), (17, 21, 23, 4), (23, 29, 28, 8))): a.poly([(x0, 22), (x1, y), (x2, 22)], t('black' if k < 2 else 'white'), bulge=2, t=.4); a.ball(x1, y - 1, 2, 2, t('gold'), t=.5)
    a.poly([(13, 22), (16, 1.6), (19, 22)], t('gold'), bulge=2, t=.3); a.poly([(4, 19), (16, 22), (28, 19), (27, 27), (16, 30), (5, 27)], t('gold'), bulge=3); [a.poly([(x, 22.4 + abs(x - 14) * -.1), (x + 3.4, 22.6 + abs(x - 14) * -.1), (x + 3.4, 26), (x, 26)], t('white' if i % 2 else 'black'), bulge=1, edge=0) for i, x in enumerate((7, 10.6, 18, 21.6))]; return a.ball(16, 25, 2.3, 2.3, t('glow'), t=.5)
def board(a):
    """Its sides play against each other."""
    for (i, j), (tones, v) in list(a.px.items()):
        if tones is tone(CHESS, 'mix'): c = tone(CHESS, 'black' if (i < 16) ^ (10 < i < 22 and (i // 3 + j // 3) % 2 == 0) else 'white'); a.px[i, j] = (c, min(len(c) - 1, v))
    return a
HATS.update(hangover=hood, smelvin=chimney, hot_potato=spud, deadline=final, checkmate=crown); SPLIT['checkmate'] = board
LOOKS.update(hangover=('fur', 'cloth', 'web', 'web'), smelvin=('brick', 'iron', 'hide', 'iron'), hot_potato=('peel', 'lava', 'foil', 'crust'), deadline=('robe', 'brass', 'red', 'ink'), checkmate=('mix', 'gold', 'gold', 'mix')); LEGS.update(smelvin='hide', hot_potato='foil')
MADE.update(hangover=('night_fluff', 'sore_tooth'), smelvin=('undying_ember', 'star_slag'), hot_potato=('fireproof_peel', 'magma_starch'), deadline=('grave_silk', 'hour_sand'), checkmate=('chequered_ivory', 'royal_void'))
LEATHER.update(hangover='minecraft:leather', deadline='minecraft:gold_ingot', checkmate='minecraft:diamond')
