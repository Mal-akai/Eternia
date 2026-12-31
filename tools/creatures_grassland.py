"""Sculpted creatures of plains, forests, savannas and riverbanks. See tools/creature_models.py."""
import math
from sculpt import R, P, Sculpt, arc, beast_moves, clip, crawl_moves, eyes, hump, legs, lerp, limbs, ramp, CLAW, IVORY, MOSS, NOSE
S, C = math.sin, math.cos
BASE = {'claw': ('horn', CLAW), 'horn': ('horn', IVORY), 'nose': ('plate', NOSE), 'moss': ('leaf', MOSS)}

def mossgrazer():
    """A gentle woolly grazer under a living blanket of moss and flowers."""
    a = Sculpt({**BASE, 'wool': ('fur', ramp('221d10 382f1b 52462a 6f603c 8d7c52 ab9a6e cbbc93')), 'face': ('fur', ramp('3a2c1c 5a4630 7d6446 a0845f c1a67e dfc9a3')), 'petal': ('plate', ramp('a8486c d0688c ec94b0 fcc4d2 fff0f2')),
                'pollen': ('plate', ramp('9a6a14 d39c26 f6cc4a ffeb94')), 'eye': ('eye', ramp('0c0906 1a130c 30241a 4a3a2a 8a7a66'))})
    a.bone('root'); a.bone('body', 'root', (0, 13, 0)); a.bone('head', 'body', (0, 14, -9)); a.bone('jaw', 'head', (0, 10.6, -13)); a.bone('ear_{s}', 'head', (3.6, 16, -12)); a.bone('tail', 'body', (0, 15, 11))
    a.body('body', [(0, 13.4, 11, 12, 11), (0, 14, 4, 15.5, 13.5), (0, 14.6, -4, 15.5, 14), (0, 14.4, -9, 12, 11.5)], 'wool')
    for y, l, fl, m, t in ((13, 7, 5, 'wool', -.3), (17, 7, 8, 'moss', -.5), (19.4, 5.6, 18, 'moss', .1)): a.fringe('body', 8, y, -9, 11, l, m, fl, t=t)
    a.leaves('body', [-7, 19.6, -9.5], [14, 3, 11], 'moss', t=.3); a.leaves('body', [-6.6, 19.2, .5], [13.2, 2.8, 11], 'moss', [4, 0, 0], .1); a.leaves('body', [-4, 21.4, -7.6], [8, 2.4, 9], 'moss', t=.9)
    a.lock('body', (0, 20, 11.8), 11, 7, 'moss', [8, 0, 0], t=.1); a.lock('body', (0, 10, -10.6), 9, 5, 'wool', [-8, 0, 0])
    for x, y, z in ((-4.6, 22.4, -3), (3.6, 23.4, -5.4), (5, 21.8, 4), (-3, 21.4, 7.4), (0, 23.6, -1)): a.box('body', [x - 1.5, y, z - .5], [3, .8, 1], 'petal'); a.box('body', [x - .5, y, z - 1.5], [1, .8, 3], 'petal'); a.box('body', [x - .5, y + .5, z - .5], [1, .7, 1], 'pollen'); a.box('body', [x - .25, y - 2, z - .25], [.5, 2, .5], 'moss')
    a.body('head', [(0, 14.6, -8, 9, 9), (0, 14, -14, 8.6, 8.4)], 'wool'); a.body('head', [(0, 12.8, -13, 6.8, 6.4), (0, 11.4, -18.6, 6, 5)], 'face')
    a.box('head', [-2.4, 11.8, -21], [4.8, 2, 1.6], 'nose'); eyes(a, 'head', 4.2, 13.8, -16.4, 1.7); a.leaves('head', [-4, 17.4, -15.6], [8, 2.6, 7], 'moss', [10, 0, 0], .4); a.lock('head', (0, 18.4, -15.8), 6, 3.6, 'moss', [-20, 0, 0], t=.6)
    a.horn('head', arc((4, 16.8, -11.6), (1, .2, 0), (.1, .9, -.7), 5, 1.4), 2, .8, 'horn', both=True); a.box('ear_{s}', [3.6, 14.4, -12.4], [4.6, 2.4, 1.2], 'face', [0, 0, 24], (3.6, 16, -12))
    a.body('jaw', [(0, 9.6, -12.4, 5, 3), (0, 9, -18, 4.6, 2.4)], 'face', t=-.5); a.lock('jaw', (0, 8.6, -16), 4, 4, 'wool')
    limbs(a, ((4.6, 11, -5.6), (5, 6, -5.6), (5, 1.8, -5.8), 5.4, 4), ((4.4, 11, 7.4), (4.8, 6.4, 6.6), (4.8, 1.8, 8), 5.8, 4), ('wool', 'face', 'nose'), (4.6, 2.4, 5), 0)
    a.body('tail', [(0, 15.4, 12, 3, 3), (0, 11, 14.6, 2.6, 2.6)], 'wool'); a.lock('tail', (0, 11.4, 14.8), 4, 4.6, 'moss')
    return a, beast_moves(stride=22, pace=1.1, lift=26, breath=3.6, tail=['tail'], sway=12, ears=16, head_low=6)

def brambleback():
    """A bristling little boar with a thicket for a back."""
    a = Sculpt({**BASE, 'fur': ('fur', ramp('1e130c 35241a 503727 6e4e38 8e694c ad8765 cfad8a')), 'pale': ('fur', ramp('4e3a29 745a41 9a7b5a be9f7a dfc6a2')), 'vine': ('bark', ramp('16200e 283818 3f5424 5b7334 7f9549 a7b869')), 'thorn': ('horn', ramp('2a1a12 54301c 8a5228 c08444 ecc27c fff0c0')),
                'berry': ('plate', ramp('4a0c1c 86162c c42c3e ee6a64 ffc0b0')), 'eye': ('eye', ramp('0e0806 2a140c 54301c 9a6a30 ffd68a'))})
    a.bone('root'); a.bone('body', 'root', (0, 8, 0)); a.bone('head', 'body', (0, 8.6, -6)); a.bone('jaw', 'head', (0, 6.4, -9)); a.bone('ear_{s}', 'head', (2.8, 11, -8)); a.bone('tail', 'body', (0, 9, 8))
    a.body('body', [(0, 8.4, 8, 7, 7), (0, 8.8, 2.4, 10, 9), (0, 9.4, -4, 10.4, 10), (0, 9, -6.6, 8, 8)], 'fur'); a.fringe('body', 5.2, 8.6, -7, 8, 4, 'fur', 8, t=-.3); a.bar('body', (0, 4.6, 6), (0, 4.8, -5), 5, 1.4, 'pale', t=-.5)
    for i in range(5):                                             # looping bramble stems across the back
        z = -6 + i * 3.1; k = 1 if i % 2 else -1; a.horn('body', [(-5.6 * k, 8.6, z), (-4.4 * k, 13, z + 1), (-.4 * k, 15.2 - abs(i - 1.5) * .5, z + 1.6), (3.8 * k, 13.6, z + .4), (5.4 * k, 9.4, z + 1.6)], 1.8, 1.5, 'vine', t=.2 * (i % 2))
    for i in range(6):                                             # thorns fan out, longest over the shoulders
        z = -6.4 + i * 2.7; n = 5 if i % 2 else 4
        for j in range(n): g = math.radians(-62 + 124 * j / (n - 1)); l = (5.6 - .4 * i) / 3; a.horn('body', arc((S(g) * 4.4, 9.4 + C(g) * 4.6, z), (S(g), C(g), .5), (S(g) * .7, C(g) * .6, 1), 3, l), 1.3, .5, 'thorn')
    for x, y, z in ((3.4, 14, -3.4), (-3, 14.4, 1.4), (4.8, 11.6, 3), (-4.8, 12, -5), (1, 14.6, 5)): a.box('body', [x - .9, y - .9, z - .9], [1.8, 1.8, 1.8], 'berry'); a.box('body', [x - .5, y + .8, z - .5], [1, .5, 1], 'vine')
    a.body('head', [(0, 9, -5, 7.6, 7.4), (0, 8.4, -9.4, 7, 6.6)], 'fur'); a.body('head', [(0, 7.6, -9, 4.6, 4.2), (0, 7, -13, 3.8, 3.4)], 'pale'); a.box('head', [-1.8, 5.9, -15.4], [3.6, 2.8, 1.2], 'nose', t=.6); a.box('head', [.4, 6.8, -15.7], [.8, .9, .5], 'nose', both=True, t=-2)
    eyes(a, 'head', 3.4, 9.2, -11.2, 1.4); a.horn('head', arc((0, 12.2, -9), (0, .8, .2), (0, .3, 1), 3, 1.5), 1.2, .5, 'thorn'); a.horn('head', arc((1.9, 11.8, -7.6), (.3, .8, .3), (.2, .3, 1), 3, 1.4), 1.2, .5, 'thorn', both=True)
    a.box('ear_{s}', [1.8, 10.8, -8.6], [2.6, 2.8, 1], 'fur', [0, 0, 26], (2.8, 11, -8)); a.box('ear_{s}', [2.3, 11.2, -8.8], [1.4, 1.6, .5], 'pale', [0, 0, 26], (2.8, 11, -8), t=-1)
    a.body('jaw', [(0, 5.4, -8, 4, 2), (0, 5, -12.4, 3, 1.6)], 'pale', t=-.6); a.horn('jaw', arc((1.7, 5.6, -11.4), (.8, .4, -.3), (0, 1, 0), 3, .9), 1, .5, 'horn', both=True)
    limbs(a, ((3, 7, -4), (3.3, 4, -4), (3.3, 1.2, -4.2), 4, 2.8), ((3, 7, 5), (3.2, 4.2, 4.4), (3.2, 1.2, 5.4), 4.2, 2.8), ('fur', 'fur', 'nose'), (3, 1.6, 3.4), 0)
    a.body('tail', [(0, 9.4, 8, 2.4, 2.4), (0, 10.8, 11, 1.4, 1.4)], 'fur'); a.horn('tail', arc((0, 10.8, 10.8), (0, .5, 1), (0, 1, .4), 3, 1), 1.2, .5, 'thorn')
    return a, beast_moves(stride=28, pace=.7, lift=34, breath=2.6, tail=['tail'], sway=14, ears=22)

def pocketroot():
    """A walking bulb: a wrinkled root face, a pouch of seeds and a crown of leaves."""
    a = Sculpt({**BASE, 'root': ('bark', ramp('2e1c12 4c3220 6e4d32 926b48 b58d64 d6b48a f0d9b4')), 'leaf': ('leaf', ramp('16300f 264c18 3b6e24 579234 7cb64c a8d672 d2f0a2')), 'stem': ('horn', ramp('29451a 3f6a26 5c9038 84b554 b4d884')), 'petal': ('plate', ramp('b8641a e08c2a f8b84c ffdf8e fff6d0')),
                'seed': ('plate', ramp('4a2c10 80521e b88436 e4b862 fbe6a8')), 'eye': ('eye', ramp('120a06 2c1a0e 5a3c1c c08a3c ffeab0'))})
    a.bone('root'); a.bone('body', 'root', (0, 5, 0)); a.bone('head', 'body', (0, 10.4, 0)); a.bone('ear_{s}', 'head', (1, 11.6, 0))
    a.leg('body', (0, 10.6, 0), (0, 4, 0), 7.2, 7, 'root'); a.leg('body', (0, 8.6, 0), (0, 4.6, 0), 8.8, 8.6, 'root', .6, t=.2); a.leg('body', (0, 4.6, 0), (0, 2, .4), 5, 5, 'root', .4, t=-.4)
    a.box('body', [-3.4, 8.2, -5.2], [6.8, 1.4, 2.4], 'root', [10, 0, 0], t=1)
    for m in (1, -1): a.box('body', [m * 1.9 - .9, 6.2, -5], [1.8, 1.8, 1], 'eye', slit=0); a.box('body', [m * 1.9 - 1.3, 5.8, -4.8], [2.6, 2.5, .8], 'nose')
    a.box('body', [-1.1, 4.2, -4.9], [2.2, .8, .8], 'nose', t=-1)
    a.box('body', [3.4, 3.6, -2.4], [2.4, 3.6, 4.8], 'root', [0, 0, -8], both=True, t=.6); a.box('body', [3.9, 6.8, -1.8], [1.6, 1, 3.6], 'seed', [0, 0, -8], both=True); a.box('body', [4.1, 7.5, -.6], [1.2, .8, 1.6], 'seed', [0, 14, -8], both=True, t=1)
    for i in range(6): g = i * 1.05 + .4; a.horn('body', arc((4 * S(g), 4.6 + (i % 3), 4 * C(g)), (S(g), .1, C(g)), (S(g) * .4, -1, C(g) * .4), 3, .9), .8, .4, 'root')
    a.leg('head', (0, 13, 0), (0, 10, 0), 2.4, 2.4, 'stem', .3)
    for i in range(6):                                             # drooping leaves in two rings
        g = i * math.tau / 6 + (.3 if i % 2 else 0); d = (S(g), C(g)); pts = arc((d[0] * .8, 12.2 + (i % 2), d[1] * .8), (d[0], .9, d[1]), (d[0], -.7, d[1]), 4, 1.7)
        for k in range(4): a.bar('head', pts[k], pts[k + 1], (2, 3.2, 3, 1.6)[k], .5, 'leaf', .3, t=.3 * k)
    a.horn('head', arc((0, 13, 0), (.1, 1, .1), (.5, 1, -.4), 3, 1.6), .9, .7, 'stem')
    for i in range(5): g = i * math.tau / 5; a.box('head', [1.2 + 1.3 * S(g) - .8, 17, -.6 + 1.3 * C(g) - .8], [1.6, .8, 1.6], 'petal', [0, 36 * i, 0])
    a.box('head', [.4, 17.4, -1.4], [1.6, 1, 1.6], 'seed')
    limbs(a, ((2.8, 4.6, -2.4), (4.6, 2.8, -3.6), (4.8, .9, -3.8), 2.4, 1.9), ((2.8, 4.6, 2.6), (4.6, 2.8, 3.8), (4.8, .9, 4), 2.4, 1.9), ('root', 'root', 'root'), (2.6, 1.2, 3), 2, 'root', 1)
    return a, beast_moves(stride=30, pace=.6, lift=26, breath=2.8, extra={'walk': {('head', R): lambda t: (5 * S(math.tau * t / .3), 0, 7 * S(math.tau * t / .6 - .6))}, 'idle': {('head', R): lambda t: (3 * S(math.tau * t / 2.8), 0, 4 * S(math.tau * t / 2.8 + 1))}, 'attack': {('body', R): lambda t: (-18 * hump(t, 0, .18, .34) + 26 * hump(t, .2, .36, .6), 0, 0)}})

def sunspine():
    """A basking lizard whose tall fins drink in the daylight."""
    a = Sculpt({**BASE, 'skin': ('scale', ramp('3c1e10 5e3218 854b23 ab6a34 cc8d4e e6b478 f8dcae')), 'belly': ('plate', ramp('8a6a44 b08c60 d2b184 ebd3aa fbeccd')), 'band': ('scale', ramp('2a120c 47200f 6a3216 8c4a24 ac6838')), 'fin': ('web', ramp('8a3410 bc5414 e88220 ffb13c ffd970 fff6c0')), 'ray': ('glow', ramp('b86414 e8921c ffc43c ffe88a fffbd8')),
                'eye': ('eye', ramp('140a04 8a5a10 e8b42c ffe46a fffcc8'))})
    a.bone('root'); a.bone('body', 'root', (0, 4.4, 0)); a.bone('head', 'body', (0, 4.8, -6)); a.bone('jaw', 'head', (0, 4, -7.4))
    zs = (-6, 0, 6, 12, 18, 23); w = (6, 7.4, 5.8, 3.8, 2.4, 1.2); y = (4.8, 4.6, 4.2, 3.4, 2.6, 2.4); names = ('body', 'body', 'seg1', 'seg2', 'seg3')
    for i, b in enumerate(('seg1', 'seg2', 'seg3')): a.bone(b, ('body', 'seg1', 'seg2')[i], (0, y[i + 2], zs[i + 2]))
    for i, b in enumerate(names):
        a.body(b, [(0, y[i], zs[i], w[i], w[i] * .8), (0, y[i + 1], zs[i + 1], w[i + 1], w[i + 1] * .8)], 'skin', t=.1); a.bar(b, (0, y[i] - w[i] * .36, zs[i + 1]), (0, y[i] - w[i] * .38, zs[i]), w[i] * .7, 1, 'belly', t=-.4)
        a.box(b, [-w[i + 1] * .53, y[i + 1] - w[i + 1] * .2, zs[i] + 2.4], [w[i + 1] * 1.06, w[i + 1] * .66, 1.8], 'band')
    for k in range(9):                                             # one sail, taller and brighter to the middle
        z = -5 + k * 2.6; i = min(4, max(0, int((z + 6) // 6))); h = (3.4, 5.4, 7, 7.8, 7.2, 5.8, 4.4, 3, 1.8)[k]; yy = lerp((y[i],), (y[i + 1],), (z - zs[i]) / 6)[0] + w[i + 1] * .3
        a.horn(names[i], arc((0, yy, z), (0, 1, .1), (0, 1, .6), 3, (h + 1) / 3), .9, .5, 'ray'); a.box(names[i], [-.2, yy - .4, z], [.4, h * .84, 2.6], 'fin', [-14, 0, 0], [0, yy, z], rays=1)
    a.body('head', [(0, 5, -5.4, 5.8, 4.8), (0, 5.2, -9, 6.2, 4.6), (0, 4.8, -12.6, 4, 2.8)], 'skin', t=.3); eyes(a, 'head', 3.4, 5.8, -10, 1.5, socket='band'); a.box('head', [1.5, 7.4, -11], [2.2, .8, 4], 'band', [8, 0, 8], both=True)
    for x, l, out in ((2.8, 3, .7), (2.2, 2.4, .2)): a.horn('head', arc((x, 6.6 - out, -5.6), (out, .3, 1), (out, .6, .8), 3, l / 2.4), 1.1, .5, 'horn', both=True)
    a.box('head', [.6, 5.5, -14.2], [.7, .6, .4], 'nose', both=True); a.body('jaw', [(0, 3, -7, 5, 1.8), (0, 3, -12.4, 3.4, 1.4)], 'belly', t=-.2)
    for n, x, z in (('leg_f{s}', 3, -3.6), ('leg_b{s}', 2.8, 4.6)):
        b = 'body'; a.bone(n, b, (x, 4, z)); a.bone(n + '_low', n, (x + 3.4, 3.6, z)); a.bar(n, (x, 4.2, z), (x + 3.4, 3.8, z + .4), 2.4, 2.4, 'skin', .4); a.leg(n + '_low', (x + 3.4, 4, z + .4), (x + 3.8, .8, z - .4), 1.8, 1.9, 'band', .3); a.box(n + '_low', [x + 2.4, 0, z - 2.4], [2.8, .9, 2.8], 'skin')
        for i in range(3): a.horn(n + '_low', arc((x + 2.9 + i * .9, .5, z - 2.2), (-.3 + .3 * i, 0, -1), (-.3 + .3 * i, -.3, -1), 2, .8), .7, .4, 'claw')
    return a, crawl_moves(['seg1', 'seg2', 'seg3'], 9, 4, .7, 3., feet=(('leg_fl', 0, 1), ('leg_br', .08, -1), ('leg_fr', .5, -1), ('leg_bl', .58, 1)), step=30)

def sunskipper():
    """A springing antelope with a sun-striped coat and backswept horns."""
    a = Sculpt({**BASE, 'coat': ('fur', ramp('4c2a14 703f1c 965b2a b97b3e d59d5a ecc084 fae0b4')), 'dark': ('fur', ramp('1c100c 301c14 4a2c20 684032 8a5a48')), 'cream': ('fur', ramp('a08058 c4a478 e2c89c f4e2c0 fdf6e2')), 'ridge': ('horn', ramp('1c1512 352a22 574638 7c6850 a59072 d0bd9a')), 'eye': ('eye', ramp('0c0705 1e120a 48301a a8782c ffdc8a'))})
    a.bone('root'); a.bone('body', 'root', (0, 14, 0)); a.bone('neck', 'body', (0, 16, -5.6)); a.bone('head', 'neck', (0, 23, -9.4)); a.bone('jaw', 'head', (0, 21.4, -11)); a.bone('ear_{s}', 'head', (2, 24.6, -9)); a.bone('tail', 'body', (0, 16, 7.6))
    a.body('body', [(0, 14.8, 7.4, 5.6, 6.4), (0, 14.6, 2, 6.4, 6.6), (0, 14.8, -4, 7, 8), (0, 15.4, -6.4, 5.4, 6.6)], 'coat'); a.bar('body', (0, 11.4, 6), (0, 10.8, -5), 4.6, 1.4, 'cream')
    for z in (-3.4, -.4, 2.6, 5.6): a.box('body', [2.5, 13, z], [1.1, 4.4, 1.2], 'dark', [12, 0, 6], both=True)
    a.body('neck', [(0, 15.6, -5.4, 4.8, 6), (0, 19.6, -7.8, 3.8, 4.4), (0, 23.4, -9.6, 3.4, 3.6)], 'coat'); a.bar('neck', (0, 14.6, -8.4), (0, 21.4, -11), 2.4, 1, 'cream'); a.lock('neck', (0, 16.4, -9.8), 3.6, 4.4, 'cream', [-10, 0, 0])
    for i in range(6): a.horn('neck', arc((0, 18 + i * 1.3, -5.2 - i * .75), (0, .5, 1), (0, .9, .8), 2, 1.1), 1.1, .5, 'dark')
    a.body('head', [(0, 23.8, -8.6, 4.4, 4.2), (0, 23.4, -11.6, 4, 3.8), (0, 22.2, -15.6, 2.4, 2.4)], 'coat'); a.bar('head', (0, 24.6, -11.4), (0, 23, -15.8), 1.4, .8, 'dark'); a.box('head', [-1, 21.6, -17.4], [2, 1.4, 1], 'nose'); eyes(a, 'head', 2.2, 23.6, -12.6, 1.3)
    a.horn('head', arc((1.2, 25.4, -9.8), (.25, 1, .2), (.05, .35, 1), 7, 1.35), 1.5, .5, 'ridge', both=True); a.bar('jaw', (0, 21.2, -10.6), (0, 20.8, -15.4), 2, 1, 'cream')
    a.box('ear_{s}', [2, 24.2, -9.4], [4.6, 2, .8], 'coat', [0, -18, 20], (2, 24.6, -9)); a.box('ear_{s}', [2.6, 24.6, -9.7], [3, 1, .4], 'cream', [0, -18, 20], (2, 24.6, -9), t=-.6)
    limbs(a, ((2.4, 13, -4.4), (2.6, 7, -4), (2.6, 1.4, -4.4), 3, 1.7), ((2.4, 13.6, 5.4), (3, 8, 3.4), (3, 1.4, 6.6), 4, 1.8), ('coat', 'dark', 'nose'), (2, 1.8, 2.6), 0, wide=1.5)
    a.body('tail', [(0, 16.6, 7.6, 1.8, 1.8), (0, 13.4, 9.6, 1.2, 1.2)], 'coat'); a.lock('tail', (0, 13.6, 9.8), 3, 4.6, 'dark')
    return a, beast_moves(stride=34, pace=.6, lift=52, breath=2.8, tail=['tail'], sway=16, ears=24, extra={'walk': {('body', P): lambda t: (0, 1.3 * abs(S(math.tau * t / .6)), 0), ('neck', R): lambda t: (4 * S(math.tau * t / .3), 0, 0)}, 'idle': {('neck', R): lambda t: (2 * S(math.tau * t / 2.8), 5 * S(math.tau * t / 2.8), 0)},
        'attack': {('neck', R): lambda t: (-14 * hump(t, 0, .16, .3) + 40 * hump(t, .18, .36, .6), 0, 0)}})

def ploughback():
    """A burrowing beetle that ploughs with its face."""
    a = Sculpt({**BASE, 'shell': ('plate', ramp('2c1a10 4a2d1a 6e4628 946239 b98350 dba872 f5d3a2')), 'under': ('plate', ramp('140e0a 261b13 3c2c1f 57412e 755a42')), 'shovel': ('horn', ramp('4a3622 71552f a07c46 cba465 eccb8e fbeac2')), 'soil': ('leaf', ramp('24160e 3a2516 553821 745030 936c46')), 'grass': ('leaf', MOSS), 'eye': ('eye', ramp('1a0d05 7a4410 d8902c ffc65c ffeeb0'))})
    a.bone('root'); a.bone('body', 'root', (0, 8, 0)); a.bone('head', 'body', (0, 8, -8)); a.bone('jaw', 'head', (0, 5.6, -11))
    a.body('body', [(0, 7.4, 12, 11, 8), (0, 8, 5, 17, 10), (0, 8, -7, 16, 10)], 'under')
    for x, rz, w, t in ((0, 14, 8.6, .4), (6.6, 44, 5.6, 0)):                       # wing cases: two halves, each of two bent plates, in three laps
        for z, l, dy, up in ((-1.4, 7, 13.8, 3), (4.4, 6.4, 13.2, 10), (9.6, 6, 11.4, 24)): a.box('body', [x + .2, dy - x * .32, z], [w, 1.8, l + 1.4], 'shell', [up, 0, rz], [x, dy - x * .32, z], both=True, t=t)
    a.box('body', [-7.4, 11.4, -9], [14.8, 3, 8.4], 'shell', [-6, 0, 0], t=.7); a.box('body', [-5, 13.4, -8.4], [10, 1.8, 6.6], 'shell', [-6, 0, 0], t=1.2); a.box('body', [6.4, 7.4, -8.6], [2.6, 5.4, 7.8], 'shell', [0, 0, -16], both=True)
    a.horn('body', arc((0, 14.6, -6), (0, 1, -.2), (0, .4, -1), 3, 1.5), 2.4, 1, 'shovel'); a.leaves('body', [-4.6, 14.4, -.6], [7, 1.8, 6], 'soil', t=.2); a.leaves('body', [1, 13.6, 5], [5.4, 1.6, 5], 'soil'); a.leaves('body', [-3.4, 15.4, .4], [3.4, 1.8, 3.4], 'grass', t=.5)
    a.body('head', [(0, 7.6, -7.4, 11, 8), (0, 7, -11, 9.6, 6.6)], 'under'); eyes(a, 'head', 5, 8.6, -12, 1.8, socket='under')
    a.box('head', [-6.4, 5, -16], [12.8, 2, 8], 'shovel', [-30, 0, 0], [0, 7, -10], t=.4, end=.5); a.box('head', [-5, 3, -18.2], [10, 1.6, 5], 'shovel', [-12, 0, 0], t=.7, end=.7); a.box('head', [4.8, 3.2, -17], [2, 4, 6.4], 'shovel', [-16, 14, -14], both=True, end=.4)
    for x in (-3.6, 0, 3.6): a.horn('head', arc((x, 3.6, -17.8), (x * .04, 0, -1), (x * .04, .5, -1), 2, 1.3), 1.8, 1, 'shovel')
    a.horn('head', arc((3.4, 10.4, -10.4), (.4, .8, -.6), (.9, .1, -1), 5, 1.5), .9, .5, 'under', both=True); a.horn('jaw', arc((2.6, 5, -11.4), (.5, -.2, -1), (-.6, 0, -.8), 3, 1.3), 1.3, .6, 'shovel', both=True)
    feet = []
    for n, x, z, d, ph in (('leg_f{s}', 6, -5, -.55, 0), ('leg_m{s}', 7, 1.6, .1, .5), ('leg_b{s}', 6, 7.6, .65, .1)):
        a.bone(n, 'body', (x, 6, z)); a.bone(n + '_low', n, (x + 5, 7.4, z + 5 * d)); a.bar(n, (x, 6, z), (x + 5, 7.4, z + 5 * d), 3, 3, 'under', .4, t=.6); a.horn(n + '_low', [(x + 5, 7.6, z + 5 * d), (x + 7, 4, z + 6.6 * d), (x + 7.4, .4, z + 8 * d)], 2.6, 1.5, 'shell'); a.horn(n + '_low', arc((x + 6.6, 4.4, z + 6.4 * d), (1, .2, 0), (1, -.4, 0), 2, .9), 1, .5, 'shovel')
        feet += [(n.format(s='l'), ph, 1), (n.format(s='r'), ph + .5, -1)]
    return a, crawl_moves([], 2, 0, .7, 3., feet=feet, step=22, extra={'attack': {('head', R): lambda t: (18 * hump(t, 0, .18, .32) - 32 * hump(t, .2, .36, .6), 0, 0)}, 'walk': {('body', P): lambda t: (0, .35 * S(math.tau * t / .35), 0)}})

def slateback():
    """A tortoise that wears its quarry: slab upon slab of slate."""
    a = Sculpt({**BASE, 'skin': ('scale', ramp('141f20 22312f 344843 4c645a 688373 8aa48f b2c7ae')), 'slate': ('plate', ramp('182226 28363c 3c4e55 556a71 728990 95aaae bfcfce')), 'pale': ('plate', ramp('4a5a58 6b7d78 8f9f97 b4c1b5 d8e0d2')), 'rust': ('plate', ramp('4e2a18 7c4524 a96636 cf8c52 ecbc84')),
                'beak': ('horn', ramp('2a2a24 4a4a3e 706f5c 9a977e c4c0a2 e8e4c8')), 'eye': ('eye', ramp('180e04 8a5614 e0a03a ffd078 fff2c4'))})
    a.bone('root'); a.bone('body', 'root', (0, 12, 0)); a.bone('head', 'body', (0, 11, -14)); a.bone('jaw', 'head', (0, 9, -20)); a.bone('tail', 'body', (0, 8, 14))
    a.body('body', [(0, 10.4, 14, 17, 9), (0, 11, 0, 24, 11), (0, 10.6, -13, 17, 9.4)], 'skin'); a.box('body', [-10, 5, -12.4], [20, 2.4, 25], 'pale', t=-.6)
    for i in range(7):                                             # skirt of tilted slabs
        z = -14.4 + i * 4.2; x = 11.4 - abs(i - 3) * .75; a.box('body', [x - 1, 8.6, z], [6.4, 2.2, 4.8], 'slate', [0, (i - 3) * -6, 22], [x - 1, 11.4, z], both=True, t=.3 * (i % 2))
    tiers = ((-10.6, 12.4, -13, 21.2, 3.6, 27, 0, 0), (-9, 15.2, -11.4, 17.6, 3, 22.6, 2, .3), (-7.6, 17.6, -8.6, 14.4, 2.8, 17.4, -4, .1), (-5.2, 19.8, -7, 11, 2.6, 13, 6, .6), (-4, 22, -4, 7.4, 2.2, 8, -9, .9))
    for i, (x, y, z, w, h, l, r, t) in enumerate(tiers): a.box('body', [x, y, z], [w, h, l], 'slate', [(-3, 2, -2, 3, -4)[i], r, (2, -2, 3, -3, 5)[i]], t=t)
    for x, y, z, w, h, l, r in ((8.6, 14, -8, 4, 5, 7, 18), (-12, 14, -3, 4, 5, 8, -14), (7.6, 14.6, 3, 4.6, 4, 7, -12), (-10, 15, 6, 4, 4, 6, 16), (-7, 18.8, -10, 5, 3, 6, 24), (4, 20.4, 3, 5, 3, 5, 30)): a.box('body', [x, y, z], [w, h, l], 'slate', [6, r, r * .4], t=.4)
    for x, y, z, w, l in ((-10.8, 14, -9, 21.6, 1.2), (-9.2, 16.6, 2, 18, 1.2)): a.box('body', [x, y, z], [w, .9, l], 'rust')
    a.leaves('body', [-8, 18, -7.6], [7, 1.8, 7], 'moss', t=.4); a.leaves('body', [1.4, 22, 0], [6, 1.8, 6], 'moss', t=.6); a.leaves('body', [4, 15.6, 6], [6, 2, 6], 'moss')
    a.body('head', [(0, 10.6, -12, 8, 7), (0, 11, -17, 8, 7)], 'skin'); a.body('head', [(0, 11.4, -17, 10, 8.4), (0, 10.8, -21, 8.4, 7)], 'skin', t=.3); a.box('head', [-3.4, 8.4, -25], [6.8, 4.4, 3.4], 'beak', end=.5); a.box('head', [-1.4, 6.8, -25.6], [2.8, 5.6, 1.6], 'beak', end=.8)
    a.box('head', [-5.4, 14.6, -22.6], [10.8, 2, 7.4], 'slate', [8, 0, 0], t=.6); a.box('head', [-3.4, 16, -20.4], [6.8, 1.6, 6], 'slate', [6, 0, 0], t=1); eyes(a, 'head', 4.7, 11.8, -22.4, 1.9)
    a.body('jaw', [(0, 7.4, -17, 7, 2.8), (0, 7.4, -22.6, 5.4, 2.4)], 'pale', t=-.3)
    limbs(a, ((9.6, 10, -9), (11.4, 6, -10), (11.4, 2, -10.4), 7.6, 6.6), ((9, 10, 9.4), (10.4, 6, 9.6), (10.4, 2, 10), 7.6, 6.2), ('skin', 'skin', 'skin'), (8, 3.2, 8.4), 3, wide=1.1)
    for x0, z0 in ((12.4, -13.4),): a.box('leg_f{s}_low', [x0, 3.6, z0], [3, 5.4, 6.4], 'slate', [0, 0, -8], t=.5); a.box('leg_f{s}_low', [8, 4, z0 - 1.2], [6.6, 4.4, 2], 'slate', [-8, 0, 0], t=.7)
    a.body('tail', [(0, 8.4, 13, 5, 4.4), (0, 6.4, 19, 2.4, 2.2)], 'skin'); a.box('tail', [-2, 9.8, 13.6], [4, 1.4, 4], 'slate', [18, 0, 0])
    return a, beast_moves(stride=15, pace=1.4, lift=18, breath=4.2, tail=['tail'], sway=10)

def reedstrider():
    """A stilt-legged browser that hides among reeds by carrying its own."""
    a = Sculpt({**BASE, 'coat': ('fur', ramp('2c3020 434831 5e6446 7d825f 9c9f7c bcbc9b dcdac0')), 'pale': ('fur', ramp('8a8464 aea682 cdc5a2 e6dfc2 f8f4e0')), 'leg': ('scale', ramp('231d14 3a3022 564936 74654c 968668')), 'reed': ('leaf', ramp('27381a 3d5526 5a7735 7e9a4a a7bb6a d0d894')), 'cat': ('bark', ramp('2e180c 4c2a14 70421f 95602f b88248')),
                'bill': ('horn', ramp('3a2c14 624a20 93732f c39f48 e6ca78 faebb4')), 'eye': ('eye', ramp('0a0804 1c160c 44381c a89038 fff0a0'))})
    a.bone('root'); a.bone('body', 'root', (0, 15, 0)); a.bone('neck', 'body', (0, 16, -5)); a.bone('head', 'neck', (0, 23, -7.6)); a.bone('jaw', 'head', (0, 21.8, -9.6)); a.bone('ear_{s}', 'head', (1.6, 24.4, -7)); a.bone('tail', 'body', (0, 16, 6))
    a.body('body', [(0, 15.4, 6.4, 5, 5.4), (0, 15.2, 1, 6.6, 7), (0, 15.6, -4.6, 5.8, 6.4)], 'coat'); a.bar('body', (0, 12, 5), (0, 12, -4), 4, 1.2, 'pale'); a.fringe('body', 3.4, 15, -4, 6, 4, 'coat', 6, t=.2)
    a.body('neck', [(0, 16, -4.6, 4, 4.6), (0, 19, -7.8, 3, 3.4), (0, 23, -7.8, 2.8, 3)], 'coat'); a.bar('neck', (0, 15, -7), (0, 22.4, -9.4), 1.8, .9, 'pale'); a.lock('neck', (0, 18, -9.6), 3.2, 4.6, 'reed', [-8, 0, 0], t=.3)
    a.body('head', [(0, 23.8, -7, 3.8, 3.6), (0, 23.6, -9.6, 3.4, 3.2)], 'coat'); a.horn('head', [(0, 23.6, -10), (0, 23, -13.4), (0, 22, -17)], 2.4, 1.4, 'bill', .8); a.bar('jaw', (0, 22, -9.6), (0, 21.2, -16), 1.5, .8, 'bill', end=.5); eyes(a, 'head', 1.9, 23.6, -10.4, 1.2)
    for x, l in ((0, 5), (1, 4)): a.horn('head', arc((x, 25.2, -7.4), (x * .3, .6, .8), (x * .3, .1, 1), 3, l / 3), .8, .4, 'reed', both=x > 0)
    a.box('ear_{s}', [1.4, 24, -7.4], [3.2, 1.4, .7], 'coat', [0, 0, 18], (1.6, 24.4, -7))
    for i, (x, z, h) in enumerate(((-2, 4.6, 8), (1.8, 2.6, 10), (-.4, -.6, 7), (2.4, 6, 7), (-2.4, 1, 9))):   # its own patch of reeds
        lean = (x * .06, 1, .16); p = arc((x, 18, z), lean, (x * .1, 1, .4), 4, h / 4); a.horn('body', p, .7, .6, 'reed'); q = p[-1]; a.leg('body', (q[0], q[1] + 1.6, q[2] + .3), (q[0], q[1] - 1.4, q[2]), 1.6, 1.6, 'cat', 0) if i != 2 else None
        b = arc((x + .4, 17.6, z + .6), (.5 if x > 0 else -.5, 1, .5), (1 if x > 0 else -1, -.2, 1), 4, h / 5); [a.bar('body', b[k], b[k + 1], (1.4, 1.6, 1.2, .8)[k], .4, 'reed', .2, t=.3 * k) for k in range(4)]
    limbs(a, ((2, 14, -3.4), (2.3, 7.6, -3), (2.3, 1, -3.4), 2.4, 1.3), ((2, 14, 4.4), (2.4, 8, 3), (2.4, 1, 4.6), 2.8, 1.3), ('coat', 'leg', 'leg'), (2.8, .8, 3.8), 3, wide=1.5, long=.75)
    for i in (-1, 0, 1): p = arc((i * .8, 16.6, 6.4), (i * .3, .2, 1), (i * .4, -.8, 1), 4, 2); [a.bar('tail', p[k], p[k + 1], (1.4, 1.8, 1.6, 1)[k], .5, 'reed', .2, t=.2 * k) for k in range(4)]
    return a, beast_moves(stride=26, pace=1., lift=48, breath=3.4, tail=['tail'], sway=8, ears=22, extra={'walk': {('neck', R): lambda t: (5 * S(math.tau * t / .5), 0, 0)}, 'idle': {('neck', R): lambda t: (3 * S(math.tau * t / 3.4), 6 * S(math.tau * t / 3.4), 0)}})

def stonehare():
    """A hare in shale plates that sits still and becomes a rock."""
    a = Sculpt({**BASE, 'fur': ('fur', ramp('201e1c 35322f 504c47 6d6861 8b857d aba59c cdc8be')), 'pale': ('fur', ramp('7a746a 9c968a bdb7aa dad5ca f2efe8')), 'shale': ('plate', ramp('1a1c20 2b2e34 41464d 5c626a 7b8289 a1a7aa cacdcb')), 'skin': ('plate', ramp('5a3a38 80544f a8766e cc9d92 e8c6bb')), 'eye': ('eye', ramp('080606 14100e 2a2018 6a4a2a f0c890'))})
    a.bone('root'); a.bone('body', 'root', (0, 4, 0)); a.bone('head', 'body', (0, 5.6, -3.6)); a.bone('jaw', 'head', (0, 4.4, -5)); a.bone('ear_{s}', 'head', (1.2, 8, -4)); a.bone('tail', 'body', (0, 4.6, 4.6))
    a.body('body', [(0, 4.4, 4, 4.6, 5), (0, 4.6, .6, 5.4, 5.6), (0, 4.6, -3, 4, 4.4)], 'fur'); a.box('body', [-1.6, 1.6, -3.4], [3.2, 1, 6.6], 'pale')
    for y, z, w, l, up in ((7, -3.4, 3.6, 3.4, -8), (7.3, -.8, 4.6, 3.4, 6), (6.6, 1.8, 4.4, 3.4, 22)): a.box('body', [-w / 2, y, z], [w, 1, l], 'shale', [up, 0, 0], t=.5); a.box('body', [w / 2 - .4, y - 1.2, z + .3], [2, .9, l - .6], 'shale', [up, 0, 40], [w / 2 - .4, y - .2, z], both=True)
    a.body('head', [(0, 6.4, -4, 3.8, 3.8), (0, 5.9, -6.4, 3, 2.8)], 'fur'); a.box('head', [-1, 4.8, -8.6], [2, 1.5, 1], 'pale'); a.box('head', [-.5, 6, -8.8], [1, .7, .8], 'skin'); eyes(a, 'head', 1.9, 6.2, -6.8, 1.1)
    a.box('head', [-1.4, 8, -6.6], [2.8, .8, 3], 'shale', [8, 0, 0], t=.6)
    a.box('ear_{s}', [.4, 8, -4.4], [1.7, 5.4, .8], 'fur', [-22, 0, 14], (1.2, 8, -4)); a.box('ear_{s}', [.8, 8.6, -4.7], [.9, 3.8, .4], 'skin', [-22, 0, 14], (1.2, 8, -4)); a.box('ear_{s}', [.7, 12.8, -4.4], [1.1, 1.4, .8], 'shale', [-22, 0, 14], (1.2, 8, -4))
    limbs(a, ((1.5, 3.6, -2.6), (1.6, 2, -2.6), (1.6, .8, -2.8), 1.6, 1.2), ((2.2, 4, 2), (2.6, 2, 1.2), (2.6, .7, 2.4), 2.6, 1.6), ('fur', 'fur', 'pale'), (1.6, .9, 3), 0, wide=1.6)
    a.box('tail', [-1.2, 4.2, 5], [2.4, 2.4, 2], 'pale', [16, 0, 0], t=.6)
    hop = lambda t, k=0: S(math.tau * t / .5 + k)
    return a, beast_moves(stride=30, pace=.5, lift=20, breath=2.4, tail=['tail'], sway=4, ears=26, extra={'walk': {('body', P): lambda t: (0, 1.5 * max(0, hop(t)), 0), ('body', R): lambda t: (-9 * hop(t, .8), 0, 0), **{(n, R): (lambda t, k=k: (34 * hop(t, k), 0, 0)) for n, k in (('leg_fl', 0), ('leg_fr', .4), ('leg_bl', 3), ('leg_br', 3.2))}}})

def siltfin():
    """A mud-coloured ribbon of a fish with trailing fins."""
    a = Sculpt({**BASE, 'skin': ('scale', ramp('2a2216 40361f 5c4f30 7b6c45 9b8b5f bbad82 dcd2ae')), 'belly': ('plate', ramp('8c8060 b0a47e d0c69e e8e0c0 f8f4e0')), 'fin': ('web', ramp('4a3818 70562a 9a7c40 c4a45e e4cb8c f8eac0')), 'ray': ('horn', ramp('3a2a14 5e4622 8c6c36 b89652 e0c480')), 'eye': ('eye', ramp('080604 14100a a08030 e8d070 fff6c0'))})
    zs = (-3, 1, 5, 9, 12); w = (3, 3.2, 2.6, 1.8, 1); h = (4.4, 5, 4.2, 3, 2)
    a.bone('root'); a.bone('body', 'root', (0, 4, -1)); a.bone('head', 'body', (0, 4, -3)); a.bone('jaw', 'head', (0, 3.4, -4)); a.bone('seg1', 'body', (0, 4, 1)); a.bone('seg2', 'seg1', (0, 4, 5)); a.bone('seg3', 'seg2', (0, 4, 9)); a.bone('tail', 'seg3', (0, 4, 12)); a.bone('fin_{s}', 'body', (1.4, 3, -1.6))
    for i, b in enumerate(('body', 'seg1', 'seg2', 'seg3')):
        a.body(b, [(0, 4, zs[i], w[i], h[i]), (0, 4, zs[i + 1], w[i + 1], h[i + 1])], 'skin'); a.bar(b, (0, 4 - h[i] * .42, zs[i + 1]), (0, 4 - h[i] * .42, zs[i]), w[i] * .7, 1, 'belly')
        a.box(b, [-.15, 4 + h[i + 1] / 2 - .4, zs[i]], [.3, 3.6 - i * .5, zs[i + 1] - zs[i]], 'fin', rays=2); a.horn(b, arc((0, 5.6, zs[i] + .4), (0, 1, .2), (0, 1, .7), 2, 2.2 - i * .3), .6, .4, 'ray')
        if i: a.box(b, [-.15, 4 - h[i + 1] / 2 - 1.8, zs[i]], [.3, 2.2, zs[i + 1] - zs[i]], 'fin', rays=2)
    a.body('head', [(0, 4.2, -2.6, 3.2, 4.4), (0, 4, -5.4, 2.6, 3.2)], 'skin', t=.2); eyes(a, 'head', 1.6, 4.4, -6, 1.3); a.box('jaw', [-1, 2, -6.8], [2, 1, 3.8], 'belly'); a.horn('head', arc((1, 3, -6.8), (.8, -.2, -.6), (.5, -.8, .6), 4, .9), .5, .3, 'ray', both=True)
    a.box('fin_{s}', [1.4, 2.9, -2], [4, .3, 2.8], 'fin', [0, -26, -18], (1.4, 3, -1.6), rays=3)
    for g, l in ((50, 5), (18, 3.6), (-18, 3.6), (-50, 5)): r = math.radians(g); a.horn('tail', arc((0, 4, 12), (0, S(r), C(r)), (0, S(r) * .8, 1), 3, l / 3), .7, .4, 'ray'); a.box('tail', [-.15, 2.8, 12.4], [.3, 2.4, l * .85], 'fin', [-g, 0, 0], (0, 4, 12), rays=1)
    return a, crawl_moves(['seg1', 'seg2', 'seg3', 'tail'], 8, 4, .6, 2.4, .9, extra={k: {('fin_{s}', R): (lambda t, p=p: (0, 0, 16 * S(math.tau * t / p)))} for k, p in (('walk', .6), ('idle', 1.2))})

ALL = (mossgrazer, brambleback, pocketroot, sunspine, sunskipper, ploughback, slateback, reedstrider, stonehare, siltfin)
