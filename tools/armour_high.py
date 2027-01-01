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

def add(g):
    w, b, au, fe = (tone(CHESS, k) for k in ('white', 'black', 'gold', 'felt'))
    g.armour('checkmate', ("Knight's Helm", "Knight's Board", "Knight's Tassets", "Knight's Bases"), knight, dict(head='black', chest='felt', sleeve='black', glove='white', belt='felt', leg='felt', shoe='black'),
             [helm(), coat(fe, au, b, squares(10.8, 9, 4, 5)), trousers(fe, au, squares(8.2, 8.4, 6, 2)), shoes(b, au)], 'checkered_marble', 'captured_pawn', 'minecraft:gold_ingot')
