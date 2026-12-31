"""Sculpted creatures of deserts, badlands, snow, swamps and dark forests. See tools/creature_models.py."""
import math
from sculpt import R, P, Sculpt, arc, beast_moves, biped_moves, clip, crawl_moves, eyes, hump, legs, lerp, limbs, ramp, spider_legs, CLAW, IVORY, MOSS, NOSE
S, C, TAU = math.sin, math.cos, math.tau
BASE = {'claw': ('horn', CLAW), 'horn': ('horn', IVORY), 'nose': ('plate', NOSE), 'moss': ('leaf', MOSS)}
AMBER = ('eye', ramp('140a04 8a4b08 e89a1c ffd050 fff0a8'))

def hound(a, coat, dark, pale, y=12, long=6, ear=(3, 6), snout=6, eye='eye'):
    """The shared build of the running hunters: deep chest, tucked belly, wedge head. Leaves room for each one's own gear."""
    a.bone('root'); a.bone('body', 'root', (0, y, 0)); a.bone('neck', 'body', (0, y + 1, -long)); a.bone('head', 'neck', (0, y + 3.6, -long - 3)); a.bone('jaw', 'head', (0, y + 2, -long - 5.6)); a.bone('ear_{s}', 'head', (2, y + 6, -long - 3)); a.bone('tail', 'body', (0, y + .6, long + 1)); a.bone('tail2', 'tail', (0, y - .6, long + 6))
    a.body('body', [(0, y + .4, long + 1, 4.6, 5), (0, y + .6, long * .3, 5.4, 5.6), (0, y, -long * .6, 6.8, 8), (0, y + .6, -long, 5.6, 6.6)], coat); a.bar('body', (0, y - 3.4, long * .2), (0, y - 4, -long * .8), 3.8, 1.2, pale)
    a.body('neck', [(0, y + .6, -long, 5, 6), (0, y + 3.4, -long - 3, 4.4, 4.8)], coat); z = -long - 3
    a.body('head', [(0, y + 4, z + .6, 5.2, 4.8), (0, y + 3.8, z - 2.4, 5, 4.4)], coat); a.body('head', [(0, y + 3, z - 2, 3.2, 3), (0, y + 2.6, z - 2 - snout, 2.4, 2.2)], dark); a.box('head', [-1, y + 2.6, z - 3.4 - snout], [2, 1.6, 1.4], 'nose')
    eyes(a, 'head', 2.7, y + 4, z - 3.6, 1.2, eye); a.body('jaw', [(0, y + 1.3, z - 2, 2.8, 1.4), (0, y + 1, z - 1.6 - snout, 2, 1.1)], pale, t=-.5)
    for i in range(3): a.horn('head', [(1, y + 1.9, z - 2.6 - snout + i * 1.6), (1.05, y + .5, z - 2.7 - snout + i * 1.6)], .6, .4, 'horn', both=True)
    w, h = ear; a.box('ear_{s}', [2 - w / 2 + .3, y + 5.6, z - .4], [w, h * .62, 1.1], coat, [0, -10, 14], (2, y + 6, z)); a.box('ear_{s}', [2 - w * .3 + .3, y + 5.6 + h * .6, z - .4], [w * .6, h * .4, 1], dark, [0, -10, 14], (2, y + 6, z)); a.box('ear_{s}', [2 - w * .28 + .3, y + 6, z - .8], [w * .56, h * .56, .5], pale, [0, -10, 14], (2, y + 6, z), t=-1)
    limbs(a, ((2.3, y - .6, -long * .7), (2.6, y * .55, -long * .65), (2.6, 1.4, -long * .75), 3, 1.9), ((2.3, y - .4, long * .8), (2.8, y * .58, long * .5), (2.8, 1.4, long * 1.05), 3.8, 1.9), (coat, dark, dark), (2.4, 1.5, 3.4), 3, wide=1.5)

def thornrunner():
    a = Sculpt({**BASE, 'coat': ('fur', ramp('2c1a10 4a2e1c 6c452a 8f6240 b0845a cda880 e8cda8')), 'dark': ('fur', ramp('1c0c08 341610 52241a 74362a 965040')), 'pale': ('fur', ramp('6a5038 947656 ba9c78 dcc4a0 f4e6ca')), 'thorn': ('horn', ramp('3a0e08 6c1c10 a4341e d4603a f49c68 ffdcb0')), 'eye': AMBER})
    hound(a, 'coat', 'dark', 'pale', 11, 6, (2.4, 4.4), 5.4)
    for i in range(8): z = -8.4 + i * 2.1; h = (3.4, 5, 5.8, 5.6, 5, 4.2, 3.4, 2.6)[i]; a.horn('body' if i > 1 else 'neck', arc((0, 14.6 - .1 * i + (1.6 - i * .8 if i < 2 else 0), z), (0, 1, .3), (0, .6, 1), 3, h / 3), 1.5, .5, 'thorn'); a.horn('body', arc((1.8, 13.8, z + 1), (.6, .8, .5), (.4, .3, 1), 2, h / 3.4), 1.1, .5, 'thorn', both=True) if i > 1 else None
    a.horn('leg_f{s}', arc((3.6, 10.6, -4), (.8, .4, .6), (.3, .2, 1), 3, 1.2), 1.2, .5, 'thorn'); a.horn('head', arc((1.2, 16.6, -9), (.2, .8, .5), (.2, .3, 1), 3, 1.3), 1.1, .5, 'thorn', both=True)
    a.body('tail', [(0, 11.4, 6.6, 2.4, 2.4), (0, 10, 12, 1.8, 1.8)], 'coat'); a.body('tail2', [(0, 10, 12, 1.6, 1.6), (0, 10.4, 17, 1.2, 1.2)], 'dark'); [a.horn('tail2', arc((0, 10.6, 13 + i * 1.8), (0, 1, .5), (0, .5, 1), 2, 1.3), .9, .4, 'thorn') for i in range(3)]
    return a, beast_moves(stride=36, pace=.55, lift=50, breath=2.4, tail=['tail', 'tail2'], sway=12, ears=18, extra={'attack': {('neck', R): lambda t: (-12 * hump(t, 0, .16, .3) + 20 * hump(t, .2, .36, .6), 0, 0)}})

def dust_jackal():
    a = Sculpt({**BASE, 'coat': ('fur', ramp('463626 665038 8a7050 ab906a c8b08a e2cfae f6ead0')), 'dark': ('fur', ramp('1e1614 362a26 54433c 756056 978074')), 'pale': ('fur', ramp('8e7a5e b6a080 d8c6a4 efe2c6 fdf8e8')), 'wrap': ('fur', ramp('5a3a22 84582f ae7c44 d0a264 ecca92')), 'eye': AMBER})
    hound(a, 'coat', 'dark', 'pale', 12.4, 6.4, (3.4, 7.4), 6)
    for i in range(7): a.lock('body', (0, 17.4 - .15 * i, -6.6 + i * 1.9), 4.4 - .3 * i, 3, 'dark', [-118, 0, 0])
    for x, l in ((0, 5), (2.6, 4)): a.lock('neck', (x, 14, -8.4), 4, l, 'pale', [-16, -30 if x else 0, 0], both=x > 0)
    a.fringe('body', 2.9, 12, -6, 7, 3.4, 'coat', 6)
    a.body('tail', [(0, 12.8, 7, 3.4, 3.4), (0, 12, 13, 6.4, 6)], 'coat'); a.body('tail2', [(0, 12, 12.6, 7, 6.6), (0, 13.6, 18, 7.4, 7), (0, 16.4, 23, 4.4, 4.4)], 'coat', t=.2); a.body('tail2', [(0, 16.4, 23, 3.4, 3.4), (0, 18.6, 26.4, 1.8, 1.8)], 'dark')
    for y, z, r in ((16, 14, -110), (17.4, 18, -100), (18.8, 21.6, -80)): a.lock('tail2', (0, y, z), 6, 4.6, 'pale', [r, 0, 0]); a.lock('tail2', (2.6, y - 2.6, z), 4, 4, 'coat', [-60, 40, 0], both=True, t=.5)
    moves = beast_moves(stride=36, pace=.6, lift=50, breath=2.6, tail=['tail', 'tail2'], sway=14, ears=24, extra={'attack': {('neck', R): lambda t: (-12 * hump(t, 0, .16, .3) + 20 * hump(t, .2, .36, .6), 0, 0)}})
    up = lambda t: min(hump(t, 0, .5, 9), hump(t, -9, 2.5, 3))            # nose to the sky, held, and down again
    moves['howl'] = clip(3, False, {('neck', R): lambda t: (-26 * up(t), 0, 0), ('head', R): lambda t: (-34 * up(t), 5 * up(t) * S(2.4 * t), 0), ('jaw', R): lambda t: (24 * up(t) + 2 * up(t) * S(30 * t), 0, 0), ('body', P): lambda t: (0, -.8 * up(t), .6 * up(t)),
        ('ear_{s}', R): lambda t: (-38 * up(t), 0, 0), ('tail', R): lambda t: (-22 * up(t), 0, 0), ('tail2', R): lambda t: (-14 * up(t), 6 * S(4 * t), 0)}, .08)
    k = math.tau / .25                                                    # four "ha" a second, rocking from side to side
    moves['laugh'] = clip(2, True, {('neck', R): lambda t: (-14 + 7 * S(k * t), 0, 0), ('head', R): lambda t: (-12 + 9 * S(k * t + .8), 10 * S(math.pi * t), 9 * S(math.pi * t)), ('jaw', R): lambda t: (17 + 13 * S(k * t), 0, 0), ('body', P): lambda t: (0, .7 * S(k * t), 0),
        ('body', R): lambda t: (0, 0, 3 * S(math.pi * t)), ('ear_{s}', R): lambda t: (-20 + 10 * S(k * t), 0, 0), ('tail', R): lambda t: (10, 26 * S(math.tau * t), 0), ('tail2', R): lambda t: (6, 22 * S(math.tau * t - .8), 0)}, .05)
    return a, moves

def flintmaw():
    """A squat scavenger with a flint-lined shell cracker for a face."""
    a = Sculpt({**BASE, 'hide': ('scale', ramp('211c18 3a332c 574d43 776b5e 96897a b5a898 d4c9ba')), 'flint': ('plate', ramp('101216 22262c 393f47 565e67 7a838b a5adb1 d6dbda')), 'pale': ('plate', ramp('5c4e40 83725f a99880 cbbca3 e9dec8')), 'gum': ('plate', ramp('3a1210 64241e 94423a c06c5e e4a090')), 'eye': AMBER})
    a.bone('root'); a.bone('body', 'root', (0, 9, 0)); a.bone('head', 'body', (0, 9.4, -6)); a.bone('jaw', 'head', (0, 6.6, -7)); a.bone('tail', 'body', (0, 9, 8))
    a.body('body', [(0, 8.6, 8, 8, 7.4), (0, 9.2, 2, 11, 9.4), (0, 9.8, -5, 11.6, 10)], 'hide'); a.bar('body', (0, 4.8, 6), (0, 5, -5), 6.4, 1.6, 'pale', t=-.4)
    for y, z, w, l, up in ((14.2, -6, 9.4, 5, -4), (14, -1.8, 8.8, 5, 6), (13, 2.2, 7.6, 4.6, 14), (11.6, 6, 5.6, 4, 26)): a.box('body', [-w / 2, y, z], [w, 1.7, l], 'flint', [up, 0, 0], t=.2); a.box('body', [w / 2 - .6, y - 2.4, z + .4], [2.6, 1.6, l - .8], 'flint', [up, 0, 42], [w / 2 - .6, y - .8, z], both=True); a.horn('body', arc((0, y + 1.4, z + 1.4), (0, 1, .3), (0, .4, 1), 2, 1.3), 1.8, .8, 'flint')
    a.body('head', [(0, 9.8, -5.6, 9.4, 8), (0, 10, -11, 10.6, 7.4), (0, 9.4, -15.4, 8.4, 5.4)], 'hide', t=.2); a.box('head', [-4.8, 6.4, -16.4], [9.6, 1.2, 10], 'gum'); a.box('head', [-4.6, 13, -14.6], [9.2, 1.8, 7.6], 'flint', [8, 0, 0], t=.4); a.box('head', [-3, 11.6, -18], [6, 1.6, 5], 'flint', [18, 0, 0], t=.7); eyes(a, 'head', 5.2, 10.4, -13.4, 1.6)
    a.body('jaw', [(0, 5, -6, 9.6, 4), (0, 4.6, -12, 11.6, 4.4), (0, 4.8, -16.4, 9.4, 3.6)], 'hide', t=-.1); a.box('jaw', [-5, 6.2, -17], [10, 1, 10.4], 'gum', t=-.4)
    for i in range(5): z = -17 + i * 2.2; a.box('head', [4 + .15 * i, 4.6 + (i % 2) * .5, z], [1.4, 2.4, 1.7], 'flint', [0, 0, 6], both=True, t=.8); a.box('jaw', [4.4 + .15 * i, 6.6, z + 1], [1.4, 2.8 - (i % 2) * .8, 1.7], 'flint', both=True, t=.6)
    for x in (.9, 2.9): a.horn('jaw', [(x, 6.6, -17.4), (x, 9, -17.8), (x, 10.6, -17.2)], 1.6, .7, 'flint', both=True)
    limbs(a, ((4, 8, -4), (4.8, 4.4, -4.4), (4.8, 1.6, -4.6), 4.6, 3.6), ((3.6, 8, 6), (4.2, 4.6, 5.4), (4.2, 1.6, 6.2), 4.6, 3.4), ('hide', 'hide', 'hide'), (4.6, 2, 5), 3)
    a.body('tail', [(0, 9, 8, 4.4, 4), (0, 6.6, 14, 2, 2)], 'hide'); a.horn('tail', arc((0, 7, 13), (0, 0, 1), (0, .6, 1), 2, 1.6), 1.8, .8, 'flint')
    return a, beast_moves(stride=22, pace=.9, lift=26, breath=3.2, tail=['tail'], sway=10, extra={'idle': {('jaw', R): lambda t: (3 + 3 * S(TAU * t / 3.2), 0, 0)}})

def goat(a, coat, dark, pale, y, skirt):
    """The shared build of the big mountain grazers: shaggy barrel, hump, narrow hooves."""
    a.bone('root'); a.bone('body', 'root', (0, y, 0)); a.bone('neck', 'body', (0, y + 2, -7)); a.bone('head', 'neck', (0, y + 4.6, -11)); a.bone('jaw', 'head', (0, y + 2.4, -14)); a.bone('ear_{s}', 'head', (3, y + 6, -11)); a.bone('tail', 'body', (0, y + 3, 9))
    a.body('body', [(0, y + 1, 9, 9, 9), (0, y + .6, 2, 12, 11), (0, y + 1.6, -5, 12.6, 12.6), (0, y + 1.4, -8, 9.4, 10)], coat)
    for yy, l, f, t in ((y - 1.6, skirt, 5, -.5), (y + 2.6, 6, 8, 0), (y + 5.6, 5, 20, .5)): a.fringe('body', 6.6 - (1.6 if t > .3 else 0), yy, -8.4, 9, l, coat, f, t=t)
    a.lock('body', (0, y + 3, -10.4), 9, skirt + 4, pale, [-8, 0, 0]); a.lock('body', (0, y + 4, 10.4), 8, skirt + 2, coat, [6, 0, 0], t=-.3)
    a.body('neck', [(0, y + 2, -7, 7.6, 8.4), (0, y + 4.4, -11, 6.4, 6.6)], coat); a.body('head', [(0, y + 5, -10.6, 6.4, 6.2), (0, y + 4.4, -14, 5.6, 5.4)], coat); a.body('head', [(0, y + 3.8, -13.6, 4.8, 4.4), (0, y + 2.4, -18.6, 3.8, 3.4)], pale); a.box('head', [-1.7, y + 1.9, -20.6], [3.4, 1.7, 1.2], 'nose'); eyes(a, 'head', 3, y + 4.6, -15, 1.4)
    a.body('jaw', [(0, y + 1.6, -13, 3.8, 2), (0, y + .8, -18, 3, 1.8)], pale, t=-.5); a.lock('jaw', (0, y + .6, -17), 3, 5, pale, [-6, 0, 0]); a.lock('jaw', (0, y + .8, -15.4), 3.4, 4.4, coat, [0, 90, 0])
    a.box('ear_{s}', [2.8, y + 5, -11.4], [4.2, 1.8, 1], coat, [0, 0, -14], (3, y + 6, -11))
    limbs(a, ((3.8, y - 1.4, -5), (4.2, y * .52, -5), (4.2, 1.6, -5.2), 4.8, 3), ((3.6, y - 1.2, 6.4), (4, y * .56, 5.4), (4, 1.6, 7), 5.2, 3), (coat, pale, dark), (3.6, 2.4, 4), 0); a.lock('tail', (0, y + 4.4, 9.6), 4, 5, coat, [24, 0, 0], t=.4)

def frosthorn():
    a = Sculpt({**BASE, 'coat': ('fur', ramp('5c564c 7c766a 9e978a bcb6a8 d6d1c5 ebe8de fcfbf6')), 'pale': ('fur', ramp('7a7268 9c9488 beb6a8 dad4c8 f2efe8')), 'dark': ('plate', NOSE), 'ice': ('horn', ramp('3c5a78 5c86a6 86b4cc b0d8e4 d6f0f4 f6feff')), 'eye': ('eye', ramp('060a10 101c2a 2a4a64 78b0cc e0f8ff'))})
    goat(a, 'coat', 'dark', 'pale', 14, 6)
    a.horn('head', arc((1.8, 21.6, -11.6), (1, .7, .3), (.1, .8, -1), 7, 2), 3, .9, 'ice', both=True); a.horn('head', arc((5.4, 24.6, -10.6), (.7, 1, .4), (.1, 1, .4), 3, 1.6), 1.7, .6, 'ice', both=True); a.horn('head', arc((3.4, 23.4, -11), (.1, 1, .4), (0, 1, .6), 3, 1.4), 1.4, .6, 'ice', both=True)
    for x, y, z, h in ((0, 21, -5, 4), (2.6, 20.4, -2.6, 3), (-2.4, 20.6, -6.6, 3), (-1.6, 19.8, 0, 2.6)): a.horn('body', arc((x, y, z), (x * .12, 1, .3), (x * .1, 1, .5), 2, h / 2), 1.8, .8, 'ice')
    a.box('head', [-2.6, 20.8, -15], [5.2, 1.4, 4], 'ice', [14, 0, 0], end=.6)
    return a, beast_moves(stride=22, pace=1., lift=30, breath=3.6, tail=['tail'], sway=12, ears=14, head_low=4)

def glacier_ram():
    a = Sculpt({**BASE, 'coat': ('fur', ramp('3a4c5e 566c80 7a91a4 9fb5c5 c0d2dd dde9ef f6fbfd')), 'pale': ('fur', ramp('8294a2 a6b6c1 c8d5dc e4ecef fbfdfd')), 'dark': ('plate', ramp('10161e 1e2a38 324458 4c627a 6e859c')), 'ice': ('horn', ramp('1c4a86 2c74b8 4aa4dc 7cccf0 b2e8fa ecfcff')), 'core': ('glow', ramp('1c6ac0 34a0ec 70d0ff b8f0ff ffffff')), 'eye': ('eye', ramp('04121e 10507c 3cb0e8 a0e8ff f0fdff'))})
    goat(a, 'coat', 'dark', 'pale', 15, 5)
    for k in range(9):                                            # heavy horns coil right round beside the cheeks
        g0, g1 = math.radians(80 - k * 42), math.radians(80 - (k + 1) * 42); r0, r1 = 5.4 - k * .36, 5.4 - (k + 1) * .36; w = 4.2 - k * .3
        p, q = (3.6 + k * .36, 18.8 + r0 * S(g0), -10 + r0 * C(g0)), (3.96 + k * .36, 18.8 + r1 * S(g1), -10 + r1 * C(g1)); a.bar('head', p, q, w, w, 'ice', .5, both=True, end=round(.1 + k * .1, 2)); a.bar('head', p, q, w * .4, w + .5, 'core', .1, both=True) if k % 2 else None
    a.box('head', [-3.4, 21.6, -14.8], [6.8, 2.6, 6], 'ice', [16, 0, 0], end=.5); a.box('head', [-1.6, 23, -13.6], [3.2, 1.6, 4.4], 'ice', [14, 0, 0], end=.8)
    for x, y, z, h, s in ((0, 21.6, -5.6, 7, 2.6), (3, 21, -3.4, 5, 2), (-3, 21, -4.4, 5.6, 2), (1.2, 20.6, .4, 4.6, 2), (-2.2, 19.8, 2.4, 3.6, 1.6)): a.horn('body', arc((x, y, z), (x * .1, 1, .35), (x * .08, 1, .5), 3, h / 3), s, .7, 'ice')
    a.horn('leg_f{s}', arc((6, 14, -5), (1, .7, .2), (.4, 1, .3), 3, 1.5), 1.8, .7, 'ice')
    return a, beast_moves(stride=26, pace=.85, lift=32, breath=3.4, tail=['tail'], sway=12, ears=12, head_low=8, blow=1.4)

def spinner(a, shell, belly, leg, joint, spike, w, y, eye='eye', pairs=4, reach=9, knee=11):
    """The shared build of the silk spinners: a small fore body, a high abdomen on its own joint, arched legs."""
    a.bone('root'); a.bone('body', 'root', (0, y, 0)); a.bone('head', 'body', (0, y, -5)); a.bone('tail', 'body', (0, y + .6, 3)); a.bone('fang_{s}', 'head', (1.4, y - 1, -9))
    a.body('body', [(0, y, 3.4, w * .5, w * .42), (0, y, -1, w * .8, w * .56), (0, y, -5, w * .66, w * .5)], shell); a.box('body', [-w * .3, y + w * .24, -5], [w * .6, 1.5, 6.4], shell, [6, 0, 0], t=.8)
    a.body('head', [(0, y, -4.6, w * .6, w * .46), (0, y - .2, -8, w * .5, w * .4)], shell, t=.2); a.horn('fang_{s}', arc((1.4, y - 1, -9.4), (.3, -.2, -1), (-.2, -1, .2), 4, 1.2), 1.5, .5, spike); a.box('head', [.7, y - 1.6, -10.2], [1.7, 2, 1.8], leg, both=True)
    for x, dy, s in ((.6, .5, 1.5), (2, .9, 1), (1.5, 2, .8), (.4, 2.2, .7)): a.box('head', [x, y + dy, -9.7 + dy * .4], [s, s, 1], eye, both=True, slit=0)
    z = [(-3.6, -1, 0), (-1.4, -.35, .5), (.8, .35, .05), (2.8, 1, .55)] if pairs == 4 else [(-3.4, -.9, 0), (-.4, .05, .5), (2.4, .9, .1)]
    return spider_legs(a, 'body', [(f'leg_{i}' + '{s}', w * .32, y, zz, aim, ph) for i, (zz, aim, ph) in enumerate(z)], reach, knee, 1.9, (leg, joint), spike)

def loomback():
    a = Sculpt({**BASE, 'shell': ('fur', ramp('201812 392b20 584532 7a6248 9b8162 bca482 dcc9ab')), 'joint': ('horn', ramp('241a12 4a3726 78603f a88a62 d2b68e f2e0c0')), 'belly': ('fur', ramp('4a3a2c 6e5a46 947e66 b8a48a dccdb6')), 'silk': ('web', ramp('8c7c68 b0a08a d0c2ac e8dfcc faf6ea')), 'eye': ('eye', ramp('1a0c14 4a2038 9a5480 deb0cc fff0fa'))})
    feet = spinner(a, 'shell', 'belly', 'shell', 'joint', 'joint', 9, 7.4, pairs=3, reach=9, knee=10.6)
    a.body('tail', [(0, 8.4, 4, 5, 5), (0, 9.6, 8, 9.4, 8.6), (0, 9, 13, 8, 7.4), (0, 7.6, 16, 4, 4)], 'belly')
    for z, w, y in ((5, 8, 13), (8, 10.4, 14), (11, 9.6, 13.6), (14, 6.6, 12)): a.box('tail', [-w / 2, y - 2.4, z], [w, 2.4, 1.6], 'joint', [8, 0, 0], end=.6)       # loom frame with stretched silk
    for m in (1, -1): a.horn('tail', arc((4.6 * m, 11, 5), (.5 * m, 1, .2), (-.3 * m, .3, 1), 5, 2.8), 1.2, .7, 'joint')
    for z in (6.4, 9, 11.6, 14.2): a.box('tail', [-5, 14.6 - abs(z - 9) * .18, z], [10, .3, 1.8], 'silk', rays=5)
    return a, crawl_moves([], 3, 0, .7, 3., feet=feet, step=20, extra={k: {('tail', R): (lambda t, p=p: (4 * S(TAU * t / p), 0, 0))} for k, p in (('walk', .7), ('idle', 3.))})

def duskweaver():
    a = Sculpt({**BASE, 'shell': ('plate', ramp('0c0a10 1a1620 2c2634 433a4e 5e526c 80728e aa9cb8')), 'leg': ('horn', ramp('0e0a12 1e1826 342a40 50425f 746084 a490b4')), 'spike': ('horn', ramp('1c0a2c 401a62 7034a4 a45cdc d49cff f6e4ff')), 'mark': ('glow', ramp('4a1a84 7a34c8 b070ff dcb4ff fbf2ff')), 'eye': ('eye', ramp('1a0830 5c1ea8 a858f8 dcb0ff ffffff'))})
    feet = spinner(a, 'shell', 'shell', 'leg', 'leg', 'spike', 9.6, 8, pairs=4, reach=11, knee=14)
    a.body('tail', [(0, 8.6, 4, 4, 4), (0, 10.4, 8.4, 10, 9), (0, 10.4, 13.4, 9, 8.4), (0, 8.6, 17, 4.6, 5)], 'shell')
    for z, h in ((6.4, 3), (9.4, 4), (12.4, 3.4), (15, 2.4)): a.horn('tail', arc((0, 14.4 - abs(z - 10) * .25, z), (0, 1, .3), (0, .4, 1), 3, h / 2.4), 1.8, .6, 'spike'); a.horn('tail', arc((3.4, 13, z), (.8, .7, .4), (.6, .2, 1), 2, h / 2.4), 1.4, .6, 'spike', both=True)
    for y, z, h, w in ((9.6, 8.6, 3, 1.6), (9.8, 11, 2.4, 1.4), (9.4, 13.2, 1.8, 1.2)): a.box('tail', [4.5, y, z], [.8, h, w], 'mark', [24, 0, 0], both=True)
    return a, crawl_moves([], 3, 0, .8, 3., feet=feet, step=20, extra={k: {('tail', R): (lambda t, p=p: (4 * S(TAU * t / p), 0, 0))} for k, p in (('walk', .8), ('idle', 3.))})

def gloam_spinner():
    a = Sculpt({**BASE, 'shell': ('fur', ramp('100c1c 1e1830 322848 4a3d66 685886 8a7ba8 b4a8cc')), 'leg': ('horn', ramp('140e22 2a2040 463866 6a588e 9684b6 ccc0e0')), 'spike': ('horn', ramp('4a4060 746a90 a49cbe ccc6de eceaf6 ffffff')), 'orb': ('glow', ramp('3a1c6c 6a38b0 a468e4 d8a4ff f8e4ff ffffff')), 'silk': ('web', ramp('6e6690 968fb4 bcb6d2 dcd8ea f6f4fc')), 'eye': ('eye', ramp('1c0c2a 6a2c8a c878e8 f0c0ff ffffff'))})
    feet = spinner(a, 'shell', 'shell', 'leg', 'leg', 'spike', 9, 9, pairs=4, reach=9.6, knee=13)
    a.leg('tail', (0, 17.4, 10), (0, 7, 10), 8.4, 8.4, 'orb', 0); [a.horn('tail', [(4.4 * S(g) * .4, 18.6, 10 + 4.4 * C(g) * .4), (5.4 * S(g), 15.6, 10 + 5.4 * C(g)), (5.6 * S(g), 9.4, 10 + 5.6 * C(g)), (2 * S(g), 5.6, 10 + 2 * C(g))], 1.7, 1.4, 'leg', t=.5) for g in [i * TAU / 6 + .5 for i in range(6)]]
    a.body('tail', [(0, 9, 3, 3.6, 3.6), (0, 10.6, 6.4, 4.4, 4.4)], 'shell'); a.box('tail', [-2.6, 17.6, 7.4], [5.2, 2, 5.2], 'shell', t=.6); a.horn('tail', arc((0, 19, 10), (0, 1, .2), (0, .8, 1), 3, 1.6), 1.8, .6, 'spike')
    for x, z, l in ((3, 13, 5), (-3, 12.4, 6), (0, 15, 5), (4.4, 9, 4), (-4.4, 8, 4)): a.lock('tail', (x, 7, z), 2.4, l, 'silk', [10, x * 12, 0])
    return a, crawl_moves([], 3, 0, .8, 3., feet=feet, step=20, extra={k: {('tail', R): (lambda t, p=p: (5 * S(TAU * t / p), 0, 3 * S(TAU * t / p + 1)))} for k, p in (('walk', .8), ('idle', 3.))})

def bog_crown():
    """A raft of roots under a crown of reeds, with something watching from inside."""
    a = Sculpt({**BASE, 'root': ('bark', ramp('1c150d 332718 4f3f28 6e5a3b 8f7852 b0986f d2bf97')), 'mud': ('leaf', ramp('17140c 282314 3c351f 554c2e 71673f')), 'reed': ('leaf', ramp('26351a 3f5526 5e7736 80984a a8b86a d2d690')), 'cat': ('bark', ramp('2e180c 4c2a14 70421f 95602f b88248')), 'lily': ('plate', ramp('9a4a78 c878a4 eca8c8 fcd6e4 fff6fa')), 'pad': ('plate', ramp('1e4020 2f6230 4a8844 72ae60 a6d48c')), 'eye': AMBER})
    a.bone('root'); a.bone('body', 'root', (0, 9, 0)); a.bone('head', 'body', (0, 9, -8)); a.bone('jaw', 'head', (0, 6.4, -9)); a.bone('canopy', 'body', (0, 14, 1))
    a.body('body', [(0, 9, 10, 13, 8), (0, 10, 1, 18, 10), (0, 9.6, -8, 13, 9)], 'root'); a.leaves('body', [-9.6, 12.4, -9], [19.2, 3, 19], 'moss', t=-.2); a.fringe('body', 9.4, 13.6, -9, 10, 7, 'moss', 8); a.fringe('body', 7.4, 8, -8, 9, 5, 'root', 4, t=-.6)
    for i in range(7): g = i * .9; a.horn('body', arc((8.6 * S(g), 12 - i % 3, 9 * C(g)), (S(g), .3, C(g)), (S(g) * .3, -1, C(g) * .3), 5, 1.9), 2.2, .9, 'root', t=.3)
    a.body('head', [(0, 9.4, -7.4, 10, 8), (0, 9, -12, 9, 7)], 'root', t=.3); a.box('head', [-5.4, 11.6, -15.4], [10.8, 2.4, 7], 'root', [12, 0, 0], t=.9); a.leaves('head', [-4.4, 13.4, -14], [8.8, 2, 7], 'moss', [12, 0, 0], .4)
    for m in (1, -1): a.box('head', [m * 2.6 - 1.1, 8.9, -14.4], [2.2, 1.7, 1.2], 'eye', slit=0); a.box('head', [m * 2.6 - 1.6, 8.3, -14.1], [3.2, 2.9, 1], 'nose')
    a.body('jaw', [(0, 5.6, -8, 8.4, 3.4), (0, 5.2, -13, 7, 2.8)], 'root', t=-.3); [a.horn('jaw', arc((x, 4.6, -13.4), (x * .05, -1, -.1), (x * -.04, -1, .4), 4, 1.2), 1.1, .5, 'root') for x in (-3, -1, 1.2, 3)]
    for i in range(11):                                           # the crown
        g = i * TAU / 11; r = 5.6 + (i % 2) * 1.4; h = 9 + (i * 7 % 5) * 1.3; b = (r * S(g), 14.4, 1 + r * C(g)); p = arc(b, (S(g) * .35, 1, C(g) * .35), (S(g) * .1, 1, C(g) * .1), 4, h / 4); a.horn('canopy', p, 1, .8, 'reed'); q = p[-1]
        if i % 2 == 0: a.leg('canopy', (q[0], q[1] + 2, q[2]), (q[0], q[1] - 1.6, q[2]), 2, 2, 'cat', 0); a.horn('canopy', [(q[0], q[1] + 1.8, q[2]), (q[0], q[1] + 3.4, q[2])], .6, .5, 'reed')
        p = arc(b, (S(g) * .7, 1, C(g) * .7), (S(g), -.1, C(g)), 4, h / 5); [a.bar('canopy', p[k], p[k + 1], (1.6, 2, 1.6, 1)[k], .4, 'reed', .2, t=.3 * k) for k in range(4)]
    for x, z in ((-4, -3), (3.4, 5), (4.6, -4)): a.box('body', [x - 2.4, 15.2, z - 2.4], [4.8, .6, 4.8], 'pad'); a.box('body', [x - 1.2, 15.6, z - 1.2], [2.4, 1, 2.4], 'lily', [0, 45, 0]); a.box('body', [x - .8, 16.2, z - .8], [1.6, 1.1, 1.6], 'lily', t=1)
    limbs(a, ((6, 8, -6), (8.6, 5, -8), (9, 1.6, -8.4), 4.4, 3.8), ((6, 8, 7), (8.4, 5, 8.6), (8.8, 1.6, 9.2), 4.4, 3.8), ('root', 'root', 'root'), (5.4, 2.2, 6), 4, 'root')
    return a, beast_moves(stride=16, pace=1.2, lift=18, breath=3.6, extra={'walk': {('canopy', R): lambda t: (2 * S(TAU * t / .6), 0, 4 * S(TAU * t / 1.2 - .7))}, 'idle': {('canopy', R): lambda t: (2 * S(TAU * t / 3.6), 0, 3 * S(TAU * t / 3.6 + 1))}})

def mud_bell():
    """A toad-backed swamp beast hauling a swollen, bubbling bell of gas."""
    a = Sculpt({**BASE, 'skin': ('scale', ramp('1c1d15 303225 4a4c39 666850 85866a a5a487 c8c6a8')), 'bell': ('plate', ramp('3c3c16 5c5a22 807c34 a49e4c c8c06c e6e09c')), 'gas': ('glow', ramp('5a7a14 8cb424 c0e44c e4fa94 fbffd8')), 'pale': ('plate', ramp('5a5238 7e7450 a49a6e c6bd92 e6dfbc')), 'gum': ('plate', ramp('3a1c18 663230 965250 c47e76 e8b4a4')), 'eye': ('eye', ramp('0e1204 4a6a10 a4d22c dcf47c fcffdc'))})
    a.bone('root'); a.bone('body', 'root', (0, 8, 0)); a.bone('head', 'body', (0, 9, -7)); a.bone('jaw', 'head', (0, 6.4, -8)); a.bone('bell', 'body', (0, 13, 3))
    a.body('body', [(0, 7.6, 10, 11, 8), (0, 8.6, 2, 17, 11), (0, 9, -7, 14, 9.4)], 'skin'); a.bar('body', (0, 3.6, 8), (0, 3.8, -6), 11, 2, 'pale', t=-.4)
    a.leg('bell', (0, 14, 3), (0, 11, 3), 15, 15, 'bell', .6, t=-.4); a.leg('bell', (0, 19, 3), (0, 14, 3), 13.4, 13.4, 'bell', .4); a.leg('bell', (0, 22, 3), (0, 18.6, 3), 9, 9, 'bell', .3, t=.5); a.leg('bell', (0, 24.4, 3), (0, 21.6, 3), 5.4, 5.4, 'skin', .2, t=.4); a.box('bell', [-1.6, 24.2, 1.4], [3.2, .8, 3.2], 'gas')
    for i in range(6): g = i * TAU / 6 + .5; a.box('bell', [6.5 * S(g) - 1.4, 13.4 + (i % 2) * 2, 3 + 6.5 * C(g) - 1.4], [2.8, 3.4, 2.8], 'gas', [0, math.degrees(-g), 0]); a.horn('bell', [(3 * S(g + .5), 23, 3 + 3 * C(g + .5)), (6 * S(g + .5), 19, 3 + 6 * C(g + .5)), (7.4 * S(g + .5), 12, 3 + 7.4 * C(g + .5))], 1.5, 1.6, 'skin', t=.3)
    for x, y, z, s in ((7.4, 9, -4, 2), (8.4, 8, 0, 1.6), (7.6, 9.6, 6, 2.2), (6, 12, -6.4, 1.6)): a.box('body', [x - s / 2, y, z], [s, s, s], 'bell', both=True, t=.4)
    a.body('head', [(0, 9.4, -6.4, 13, 7.4), (0, 9, -11, 13.4, 6), (0, 8.4, -14.4, 10.4, 4.2)], 'skin', t=.2); a.box('head', [3, 11.4, -13], [4, 3.4, 4.4], 'skin', [0, -8, 4], both=True, t=.7); eyes(a, 'head', 6.8, 12, -13, 2.2); a.box('head', [1, 10, -16], [1, .8, .6], 'nose', both=True); a.box('head', [-5.8, 6.6, -15], [11.6, .8, 9], 'gum')
    a.body('jaw', [(0, 5, -6.6, 12, 3), (0, 4.8, -14, 10, 2.6)], 'skin'); a.body('jaw', [(0, 3.4, -6.6, 9, 3.6), (0, 3.4, -11.6, 7.6, 3)], 'pale'); a.box('jaw', [-4.8, 5.8, -14.6], [9.6, .8, 8], 'gum', t=-.4)
    limbs(a, ((6, 7, -5), (8, 4.4, -5.6), (8, 1.4, -6.4), 5, 4), ((6, 7, 7), (9.4, 6, 5), (8.6, 1.4, 8), 6.4, 4), ('skin', 'skin', 'skin'), (6, 1.8, 6.4), 3, wide=1.2)
    return a, beast_moves(stride=20, pace=1., lift=26, breath=3., extra={'idle': {('bell', 'scale'): lambda t: (1 + .04 * S(TAU * t / 3), 1 - .03 * S(TAU * t / 3), 1 + .04 * S(TAU * t / 3)), ('jaw', R): lambda t: (3 * hump(t % 1.5, .2, .6, 1), 0, 0)}, 'walk': {('bell', R): lambda t: (3 * S(TAU * t / .5), 0, 4 * S(TAU * t - .6))}, 'attack': {('bell', 'scale'): lambda t: (1 + .16 * hump(t, 0, .2, .4), 1 - .14 * hump(t, .2, .36, .6), 1 + .16 * hump(t, 0, .2, .4))}})

def woodman(a, h, w, wood='bark', arm=1., foot=5):
    """The shared build of walking trees: ribbed trunk, long arms, root feet. h = hip height, w = shoulder width."""
    a.bone('root'); a.bone('body', 'root', (0, h, 0)); a.bone('head', 'body', (0, h * 2.02, -1)); a.bone('arm_{s}', 'body', (w * .5, h * 1.86, 0)); a.bone('arm_{s}_low', 'arm_{s}', (w * .72, h * 1.86 - 8.4 * arm, -.4)); a.bone('leg_{s}', 'root', (w * .2, h, 0)); a.bone('leg_{s}_low', 'leg_{s}', (w * .26, h * .52, -.6))
    a.leg('body', (0, h * 1.3, 0), (0, h * .94, 0), w * .56, w * .46, wood); a.leg('body', (0, h * 1.96, -.6), (0, h * 1.2, 0), w * .82, w * .56, wood)
    for i in range(4): m = 1 if i % 2 else -1; a.horn('body', [(m * w * .1, h * .98, -w * .24), (m * w * .3, h * (1.2 + i * .06), -w * .28), (m * -w * .04, h * (1.5 + i * .05), -w * .33), (m * -w * .3, h * (1.7 + i * .08), -w * .24)], 1.7, 1.5, wood, t=.5 + .2 * i)
    a.leg('leg_{s}', (w * .2, h + .6, 0), (w * .26, h * .5, -.6), w * .28, w * .3, wood, t=-.2); a.leg('leg_{s}_low', (w * .26, h * .54, -.6), (w * .3, 1.4, 0), w * .23, w * .25, wood)
    for i in range(4): g = math.radians(-100 + i * 52); a.horn('leg_{s}_low', arc((w * .3 + S(g + 1.57) * 0, 2, 0), (C(g), .2, S(g)), (C(g), -.8, S(g)), 3, foot / 3), foot * .4, foot * .18, wood, t=.4)

def rootlurker():
    a = Sculpt({**BASE, 'bark': ('bark', ramp('170f0a 2a1d13 423020 5e4831 7c6245 9c805d c0a47e')), 'pale': ('bark', ramp('3c3018 5c4c28 80703e a69a5c cec488')), 'leaf': ('leaf', MOSS), 'eye': ('eye', ramp('0c1404 446a10 a4dc28 dcfc84 fbffe4'))})
    woodman(a, 13, 11, arm=1.2, foot=5.4); y = 25
    a.body('head', [(0, y + 1.4, 2, 6, 7), (0, y + 2, -3.4, 6.4, 7.4)], 'bark', t=.2); a.box('head', [-3.4, y + 4.2, -6], [6.8, 1.8, 5], 'bark', [16, 0, 0], t=.9); a.box('head', [-.9, y + .6, -6.2], [1.8, 4, 1.6], 'bark', t=.8)
    for m in (1, -1): a.box('head', [m * 2 - .8, y + 2.2, -5.6], [1.6, 1.3, 1], 'eye', [0, 0, m * -14], slit=0); a.box('head', [m * 2 - 1.2, y + 1.8, -5.3], [2.4, 2.2, .8], 'nose')
    a.box('head', [-2, y - 1.4, -5.2], [4, 1, .8], 'nose', t=-1); [a.horn('head', arc((x, y - 1.6, -4.4), (x * .1, -1, -.3), (x * -.05, -1, .4), 4, 1.3), 1.1, .5, 'pale') for x in (-2, -.7, .8, 2)]
    a.horn('head', arc((2.4, y + 5, -1), (.7, 1, 0), (.2, 1, .5), 4, 1.7), 1.7, .6, 'bark', both=True); a.horn('head', arc((4, y + 8, -.6), (1, .3, -.3), (.5, 1, 0), 2, 1.6), 1.1, .5, 'bark', both=True); a.leaves('head', [-3.6, y + 5, -3], [7.2, 1.8, 6], 'leaf', t=.3); a.leaves('head', [2.6, y + 9, -2], [3.6, 2.6, 3.6], 'leaf', t=.2)
    a.leaves('body', [-6.4, 23.4, -3.4], [12.8, 2.4, 7], 'leaf', t=-.1); a.fringe('body', 5, 24.6, -3, 3.4, 6, 'leaf', 10); a.lock('body', (0, 25, 3.8), 9, 9, 'leaf', [6, 0, 0], t=-.2)
    a.leg('arm_{s}', (5.6, 24.6, 0), (7.8, 14.6, -.4), 3, 3.2, 'bark'); a.leg('arm_{s}_low', (7.8, 15, -.4), (8, 5.6, -1.4), 3.4, 3.6, 'bark', t=.2); a.horn('arm_{s}', arc((6.8, 24, 0), (1, .8, .2), (.3, 1, .4), 3, 1.4), 1.6, .6, 'bark')
    for i in range(4): a.horn('arm_{s}_low', arc((6.9 + i * .8, 6, -1.8 + (i % 2) * .8), (-.3 + .2 * i, -1, -.4), (-.1 + .06 * i, -1, -.9), 4, 1.5), 1.2, .5, 'pale')
    return a, biped_moves(stride=24, pace=1.1, breath=3.6, arms=16, lean=10)

def sap_warden():
    a = Sculpt({**BASE, 'bark': ('bark', ramp('24160e 3e281b 5d402c 7e5b40 a07858 c09a76 e0c09c')), 'plate': ('bark', ramp('1c1a10 32301c 4e4c2c 6e6c40 8f8e58 b2b178 d6d6a4')), 'sap': ('glow', ramp('8a4a08 c47a10 f0ac28 ffd45c ffefa4 fffce4')), 'ring': ('ring', ramp('6a4a28 98703e c49a5c e2c288 f8e4b8')), 'leaf': ('leaf', MOSS), 'eye': ('eye', ramp('2a1604 a86a0c f4b430 ffe078 fffbd8'))})
    woodman(a, 17, 16, arm=1.35, foot=6.4); y = 34
    for m in (1, -1): [a.bar('body', p, q, 1.3, 1.1, 'sap', .2) for p, q in (((m * 1, 18, -4.1), (m * 3, 22.4, -4.7)), ((m * 3, 22.4, -4.7), (m * 1, 27, -5.4)), ((m * 1, 27, -5.4), (m * 4, 32, -5)))]
    a.box('body', [-6.8, 27.6, -6], [5.8, 5.4, 2.2], 'plate', [-6, 0, 6], t=.4); a.box('body', [1, 27.6, -6], [5.8, 5.4, 2.2], 'plate', [-6, 0, -6], t=.4); a.box('body', [-6, 25, 3.4], [12, 8.6, 2.4], 'plate', [6, 0, 0], t=.2)
    a.body('head', [(0, y + 1.6, 2.4, 7.4, 8), (0, y + 1.8, -4, 7.6, 8)], 'bark', t=.2); a.box('head', [-4.4, y + 4.4, -7.2], [8.8, 2.4, 6.4], 'plate', [14, 0, 0], t=.8); a.box('head', [-1.1, y - .6, -7], [2.2, 5.4, 1.8], 'bark', t=1); a.box('head', [-3.2, y - 2.6, -6], [6.4, 2, 3], 'plate', t=.3)
    for m in (1, -1): a.box('head', [m * 2.3 - 1, y + 2, -6.5], [2, 1.5, 1.2], 'eye', slit=0); a.box('head', [m * 2.3 - 1.4, y + 1.5, -6.2], [2.8, 2.6, 1], 'nose')
    a.horn('head', arc((2.8, y + 5.6, -1), (.8, 1, 0), (.1, 1, .3), 4, 1.9), 2.2, 1, 'bark', both=True); a.box('head', [-2, y + 5.6, -1.4], [4, 2.4, 4], 'bark', t=.4); a.box('head', [-1.6, y + 7.8, -1], [3.2, .6, 3.2], 'ring')
    a.leg('arm_{s}', (8, 32, 0), (11.4, 20.6, -.4), 5, 5.4, 'bark'); a.leg('arm_{s}_low', (11.4, 21.4, -.4), (11.8, 10, -1.6), 6, 6.4, 'bark', t=.1); a.box('arm_{s}_low', [8.4, 5.6, -5], [7, 6, 7.4], 'bark', t=.3); [a.box('arm_{s}_low', [8.6 + i * 2.3, 5, -6.4], [2, 5, 2.6], 'plate', t=.5) for i in range(3)]; a.bar('arm_{s}_low', (12, 20, -3.8), (11.8, 12, -5), 1.3, 1, 'sap')
    a.box('arm_{s}', [6, 30, -4.4], [8, 3, 8.8], 'plate', [0, 0, 20], t=.5); a.box('arm_{s}', [7.6, 26.6, -3.8], [6.4, 3.4, 7.6], 'plate', [0, 0, 10], t=.2); a.leaves('arm_{s}', [6.4, 32.6, -3.6], [7, 2.2, 7.2], 'leaf', [0, 0, 20], .3); a.horn('arm_{s}', arc((11, 32, 2), (.8, 1, .3), (.1, 1, .6), 3, 2), 2.2, .9, 'bark')
    return a, biped_moves(stride=20, pace=1.4, breath=4., arms=14, lean=4)

def orchard_stride():
    """A slim walking orchard with fruit in its branches."""
    a = Sculpt({**BASE, 'bark': ('bark', ramp('20140e 38261b 543c2c 735742 93755c b4967a d6bd9f')), 'pale': ('bark', ramp('5a4630 806848 a88e68 ceb68e eeddba')), 'leaf': ('leaf', ramp('1a2e10 2d491a 466a26 678c36 8fae50 bcd07c')), 'fall': ('leaf', ramp('5c2c0c 8a4a14 b8701e dc9a34 f4c664')), 'fruit': ('plate', ramp('6a0e14 a01c1e d03a2c f07050 ffc09a')), 'eye': AMBER})
    a.bone('root'); a.bone('body', 'root', (0, 19, 0)); a.bone('neck', 'body', (0, 21, -7)); a.bone('head', 'neck', (0, 26, -11)); a.bone('jaw', 'head', (0, 24, -13)); a.bone('canopy', 'body', (0, 24, 1)); a.bone('tail', 'body', (0, 20, 9))
    a.body('body', [(0, 19.4, 9, 7, 7), (0, 19.6, 2, 10, 9), (0, 20.4, -6, 10, 10)], 'bark'); [a.horn('body', [(-4.6 * m, 23, z), (-5.4 * m, 18, z + 1), (0, 14.4, z + 1.6), (5 * m, 17, z + 2)], 1.6, 1.3, 'bark', t=.5) for m, z in ((1, -5), (-1, -1), (1, 3))]
    a.body('neck', [(0, 20.6, -6.6, 7, 7), (0, 26, -11, 5, 5.4)], 'bark'); a.lock('neck', (0, 23, -11.4), 5, 7, 'leaf', [-10, 0, 0]); a.body('head', [(0, 27, -10.4, 5.6, 5.6), (0, 26.2, -14, 4.8, 4.8), (0, 25, -18.4, 3.4, 3.4)], 'bark', t=.3); a.box('head', [-2.8, 28.6, -15.4], [5.6, 1.5, 5], 'bark', [12, 0, 0], t=.9); eyes(a, 'head', 2.6, 26.4, -14.8, 1.4)
    a.body('jaw', [(0, 23.6, -12.4, 3.4, 1.8), (0, 22.9, -17.4, 2.6, 1.5)], 'pale', t=-.4); a.horn('head', arc((1.8, 29.4, -11), (.9, .8, .2), (.2, 1, .1), 5, 1.8), 1.7, .7, 'bark', both=True); a.horn('head', arc((5, 32.4, -10.6), (.9, .2, -.5), (.3, 1, -.3), 3, 1.5), 1.1, .5, 'bark', both=True); a.leaves('head', [3.6, 35, -13], [5, 3.4, 5], 'leaf', t=.3); a.leaves('head', [-9, 34.6, -12.4], [5, 3.4, 5], 'fall', t=.2)
    a.leaves('body', [-5.6, 23.8, -8], [11.2, 2.2, 17], 'moss', t=.1)
    a.body('canopy', [(0, 24, 1, 3.6, 3.6), (1, 31, 0, 3, 3), (-.6, 36, 1, 2.2, 2.2)], 'bark'); [a.horn('canopy', [(0, 30, .6), (x * .5, 32.4, z * .5), (x, 36, z)], 1.7, 1, 'bark') for x, z in ((-7, -4), (7, -3), (-6, 6), (6.4, 7), (0, -7))]
    for x, y, z, w, h, l, m, t in ((-12, 34.6, -9, 13, 6, 12, 'leaf', -.5), (0, 34, -8, 12.4, 6, 12, 'fall', -.3), (-11, 34, 1, 12, 6, 11, 'fall', -.4), (0, 34.6, 1, 12, 6, 12, 'leaf', -.6), (-7, 38.4, -6.4, 14, 5.4, 13, 'leaf', .3), (-4, 42, -3.6, 8, 4, 8, 'fall', .5)): a.leaves('canopy', [x, y, z], [w, h, l], m, [3 * S(x), 7 * S(z), 0], t)
    for x, y, z in ((-9.4, 33.4, -6), (8, 32.8, -5), (-7, 32.6, 7), (9, 33.2, 8), (0, 33, -9.4), (-12.4, 36.4, 0), (12.6, 36, 2)): a.box('canopy', [x - 1.1, y - 2.2, z - 1.1], [2.2, 2.2, 2.2], 'fruit'); a.box('canopy', [x - .25, y, z - .25], [.5, 1.6, .5], 'bark')
    limbs(a, ((3.6, 17.4, -4.6), (4.2, 9.6, -4.4), (4.4, 1.6, -4.8), 4, 2.7), ((3.4, 17.4, 6.4), (4, 10, 4.8), (4.2, 1.6, 7), 4.2, 2.7), ('bark', 'bark', 'bark'), (4.2, 1.8, 5), 3, 'pale', 1.3)
    [a.horn('tail', arc((x, 20.6, 9), (x * .1, .2, 1), (x * .1, -1, .3), 5, 1.9), 1.5, .5, 'bark', t=.2 * x) for x in (-1.4, 0, 1.4)]
    return a, beast_moves(stride=20, pace=1.4, lift=32, breath=4., tail=['tail'], sway=8, extra={'walk': {('canopy', R): lambda t: (1.5 * S(TAU * t / .7), 0, 3 * S(TAU * t / 1.4 - .7))}, 'idle': {('canopy', R): lambda t: (S(TAU * t / 4), 0, 1.6 * S(TAU * t / 4 + 1)), ('neck', R): lambda t: (2 * S(TAU * t / 4), 6 * S(TAU * t / 4), 0)}, 'attack': {('neck', R): lambda t: (-16 * hump(t, 0, .18, .34) + 24 * hump(t, .2, .38, .6), 0, 0)}})

def mirejaw():
    """A flat, weed-draped ambusher that is mostly mouth."""
    a = Sculpt({**BASE, 'skin': ('scale', ramp('12160b 212816 363f24 4e5a34 6b7748 8b9562 b0b888')), 'belly': ('plate', ramp('4e4c2c 716e44 969262 bab684 dcd8ac')), 'ridge': ('plate', ramp('0e120a 1c2212 30381e 48532e 667244 8c9664')), 'gum': ('plate', ramp('2e1010 541e1c 84363a b05c58 d89084')), 'weed': ('leaf', MOSS), 'eye': ('eye', ramp('100e02 6a5c08 d0b820 f8e86a fffcd0'))})
    a.bone('root'); zs = (-9, -2, 5, 11, 17, 23); w = (11, 12.6, 9.6, 6.4, 4, 2); y = (5.4, 5.6, 5, 4.2, 3.4, 3); names = ('body', 'seg1', 'seg2', 'seg3', 'tail'); a.bone('body', 'root', (0, 5, -2)); [a.bone(b, names[i], (0, y[i + 1], zs[i + 1])) for i, b in enumerate(names[1:])]
    a.bone('head', 'body', (0, 5.6, -9)); a.bone('jaw', 'head', (0, 4, -10))
    for i, b in enumerate(names):
        a.body(b, [(0, y[i], zs[i], w[i], w[i] * .56), (0, y[i + 1], zs[i + 1], w[i + 1], w[i + 1] * .6)], 'skin'); a.bar(b, (0, y[i] - w[i] * .26, zs[i + 1]), (0, y[i] - w[i] * .26, zs[i]), w[i] * .74, 1, 'belly', t=-.4); h = y[i + 1] + w[i + 1] * .3
        for x in (.14, .34): [a.box(b, [w[i + 1] * x, h - x * 2.4, zs[i] + k * 3.2], [1.5, 1.5, 2.6], 'ridge', [16, 0, 12], both=True, t=.5) for k in range(2)]
        if i < 4: a.fringe(b, w[i + 1] * .5, y[i + 1] + 1, zs[i], zs[i + 1], 2.8, 'weed', 10, t=-.2)
    a.leaves('seg1', [-4.4, 8.6, -1.4], [6, 1.4, 5], 'weed', t=.2); a.leaves('body', [.6, 8.8, -7], [4.6, 1.4, 4.6], 'weed', t=.4)
    a.body('head', [(0, 6, -8, 11.6, 6), (0, 6.4, -13, 12.4, 4.8), (0, 6, -21, 9.6, 3.4)], 'skin', t=.2); a.box('head', [-4.8, 4, -22], [9.6, .9, 13], 'gum'); a.box('head', [2.4, 8, -14], [3.4, 2.4, 4], 'ridge', [0, 0, 4], both=True, t=.6); eyes(a, 'head', 5.8, 8.2, -13.6, 1.7); a.box('head', [1, 7.4, -23], [1.2, 1, 1.4], 'ridge', both=True, t=.5); a.leaves('head', [-3, 8.6, -19], [5, 1.2, 5], 'weed', t=.3)
    a.body('jaw', [(0, 2.8, -9, 11, 3), (0, 2.4, -14, 12, 3), (0, 2.4, -21.4, 9.6, 2.6)], 'skin'); a.bar('jaw', (0, 1.2, -9), (0, 1.2, -20), 8, 1, 'belly'); a.box('jaw', [-4.6, 3.4, -22], [9.2, .9, 12.6], 'gum', t=-.4)
    for i in range(6): z = -21.6 + i * 2; x = 4.4 + i * .22; a.horn('head', [(x, 4.6, z), (x + .2, 4.2 - (1.8, 1, 1.6, 1, 1.4, .9)[i], z)], 1, .6, 'horn', both=True, t=.6); a.horn('jaw', [(x + .1, 3.4, z + 1), (x + .4, 4 + (1, 1.8, 1, 1.6, .9, 1.2)[i], z + 1)], 1, .6, 'horn', both=True, t=.6)
    feet = []
    for n, b, x, z, ph in (('leg_f{s}', 'body', 5, -5.4, 0), ('leg_b{s}', 'seg2', 3.8, 7, .1)):
        a.bone(n, b, (x, 4.6, z)); a.bar(n, (x, 4.6, z), (x + 5, 3, z + .6), 3.4, 3, 'skin', .4); a.leg(n, (x + 5, 3.6, z + .6), (x + 5.4, .8, z), 2.8, 2.8, 'skin', .3); a.box(n, [x + 3.4, 0, z - 3], [4.2, 1, 4], 'skin'); feet += [(n.format(s='l'), ph, 1), (n.format(s='r'), ph + .5, -1)]
        [a.horn(n, arc((x + 4 + i * 1.3, .6, z - 2.6), (-.2 + .2 * i, 0, -1), (0, -.4, -1), 2, 1), .9, .5, 'claw') for i in range(3)]
    a.box('tail', [-.2, 3.6, 16], [.4, 3.4, 8], 'weed')
    return a, crawl_moves(names[1:], 6, 3, 1., 3.2, feet=feet, step=24, extra={'attack': {('jaw', R): lambda t: (44 * hump(t, .02, .24, .4), 0, 0)}})

def pyre_antler():
    """An ember stag: charcoal hide split by fire, with a burning crown."""
    a = Sculpt({**BASE, 'coat': ('fur', ramp('24100c 3e1c15 5e2d21 804232 a15c46 c27e64 e2aa90')), 'char': ('bark', ramp('0c0808 1c1312 302220 4a3633 685049 8c7068')), 'ember': ('glow', ramp('8a1c04 cc3c08 f86c14 ffa434 ffd76c fff6cc')), 'pale': ('fur', ramp('6a4630 946a48 bc9266 dcb98c f4deba')), 'ash': ('leaf', ramp('2a2624 45403c 68615a 90877e bab0a6')), 'eye': ('eye', ramp('2a0a02 b44408 ff9824 ffd970 fffbe0'))})
    a.bone('root'); a.bone('body', 'root', (0, 21, 0)); a.bone('neck', 'body', (0, 23, -9)); a.bone('head', 'neck', (0, 31, -14.4)); a.bone('jaw', 'head', (0, 28.6, -17)); a.bone('ear_{s}', 'head', (3, 33, -14)); a.bone('tail', 'body', (0, 23, 12))
    a.body('body', [(0, 21.4, 12, 9, 9.4), (0, 21, 4, 11, 10.4), (0, 21.4, -5, 12.6, 13.4), (0, 22.4, -9.6, 9.6, 11)], 'coat'); a.bar('body', (0, 15.6, 9), (0, 14.6, -7), 7, 1.8, 'pale', t=-.5)
    for z, y, h, r in ((-6, 17, 7, 14), (-2, 18, 6, -10), (3, 18, 5, 16), (8, 18.6, 5, -14)): a.box('body', [5.3, y, z], [1.2, h, 1.1], 'ember', [r, 0, 0], both=True); a.box('body', [5, y - .6, z - .7], [1.2, h + 1.2, 2.5], 'char', [r, 0, 0], both=True)
    a.body('neck', [(0, 22.4, -9, 8.4, 10.4), (0, 27, -13, 6.4, 7.6), (0, 32, -14.8, 5.4, 6)], 'coat')
    for i in range(4): a.lock('neck', (0, 28.6 - i * 2.6, -17 + i * .9), 6.4 + i, 6, 'ash', [-14 - i * 5, 0, 0], t=.6 - .3 * i); a.lock('neck', (3.2 + i * .5, 28.6 - i * 2.4, -14 + i), 4, 6, 'ash', [-10, -60, -10], both=True, t=.2 - .2 * i)
    a.body('head', [(0, 32.4, -13.6, 6.2, 6), (0, 31.8, -17.4, 5.4, 5.2), (0, 30.2, -23, 3.6, 3.6)], 'coat', t=.1); a.box('head', [-1.6, 29.2, -25.2], [3.2, 2, 1.4], 'nose'); a.bar('head', (0, 34.4, -17), (0, 32.2, -23), 2, 1, 'char', t=.6); eyes(a, 'head', 3, 32, -18.4, 1.6); a.body('jaw', [(0, 28.4, -16, 3.8, 2.2), (0, 27.6, -22, 2.8, 1.8)], 'pale', t=-.5); a.lock('jaw', (0, 27.4, -20), 3, 4.4, 'ash')
    a.box('ear_{s}', [3, 32, -14.4], [5, 2.2, 1], 'coat', [0, -14, 10], (3, 33, -14))
    beam = arc((2, 35, -14), (.9, .8, .5), (.5, 1, -.5), 7, 2.7); a.horn('head', beam, 2.6, 1.1, 'char', both=True)    # the crown: a charred beam, burning tines, ash caught between them
    for i, d, n, l in ((1, (.2, .7, -1), 3, 1.9), (2, (1, .5, .6), 3, 2.1), (3, (.1, 1, -.7), 4, 2), (4, (1, .4, .2), 4, 2), (5, (-.6, 1, .1), 3, 1.9), (6, (.9, .8, -.3), 3, 1.9)): p = arc(beam[i], d, (d[0] * .2, 1, d[2] * .2), n, l); a.horn('head', p[:-1], 1.6, 1, 'char', both=True); a.horn('head', [p[-2], p[-1], [p[-1][0], p[-1][1] + 1.3, p[-1][2]]], 1.3, .7, 'ember', both=True)
    [a.box('head', [beam[i][0] - .9, beam[i][1] - .9, beam[i][2] - .9], [2, 2, 2], 'ember', both=True) for i in (2, 4, 6)]
    limbs(a, ((4, 19, -6), (4.4, 10.6, -5.8), (4.4, 2.6, -6.2), 5, 2.9), ((3.8, 19, 8.6), (4.4, 11.6, 6.4), (4.4, 2.6, 9.6), 6.2, 2.9), ('coat', 'char', 'char'), (4, 3.2, 4.6), 0, wide=1.45)
    for n, z in (('leg_f{s}_paw', -8.6), ('leg_b{s}_paw', 7.2)): a.box(n, [2.1, .2, z], [4.6, 1, 5.2], 'ember')
    a.body('tail', [(0, 24, 12, 3, 3), (0, 20, 15, 2.4, 2.4)], 'coat'); a.lock('tail', (0, 21.6, 15.4), 4.4, 7, 'ash')
    return a, beast_moves(stride=26, pace=1., lift=44, breath=3.6, tail=['tail'], sway=10, ears=20, extra={'walk': {('neck', R): lambda t: (3 * S(TAU * t / .5), 0, 0)}, 'idle': {('neck', R): lambda t: (2 * S(TAU * t / 3.6), 5 * S(TAU * t / 3.6), 0)}, 'attack': {('neck', R): lambda t: (-12 * hump(t, 0, .18, .34) + 42 * hump(t, .2, .38, .6), 0, 0)}})

def dune_crown():
    """A colossal scarab whose brow has grown into a crown of mineral horns."""
    a = Sculpt({**BASE, 'shell': ('plate', ramp('26180f 432c1c 66462d 8b6543 b0875f d2ac82 f0d4ac')), 'trim': ('horn', ramp('4a3412 7c5a1e b08430 d8b050 f4d888 fff4cc')), 'under': ('plate', ramp('120d0a 241a14 3a2b21 54402f 725a43')), 'gem': ('glow', ramp('0c5a5e 149296 38ccc4 8cf0e0 dcfff6')), 'sand': ('leaf', ramp('7a5c34 a07c4a c49e66 e2c48c f6e2b6')), 'eye': AMBER})
    a.bone('root'); a.bone('body', 'root', (0, 19, 0)); a.bone('head', 'body', (0, 18, -20)); a.bone('jaw', 'head', (0, 13, -27))
    a.body('body', [(0, 17, 28, 26, 16), (0, 19, 12, 40, 23), (0, 19, -14, 38, 22)], 'under')
    for x, dy, rz, w, t in ((0, 32.4, 12, 15, .5), (13.6, 29.2, 40, 10, .1), (19.6, 22.6, 68, 9, -.2)):
        for z, l, d, up in ((-6, 13, 0, 2), (5, 13, -.6, 8), (15.4, 12, -2.6, 18), (25, 9, -6.6, 34)): f = 1 - .2 * (z > 20); a.box('body', [x + .3, dy + d - 3, z], [w * f, 3, l + 2], 'shell', [up, 0, rz], [x, dy + d, z], both=True, t=t); a.box('body', [x + w * f * .3, dy + d - .5, z + 2], [w * f * .4, 1.2, l - 4], 'trim', [up, 0, rz], [x, dy + d, z], both=True, end=.4)
    a.box('body', [-17, 26, -20], [34, 6, 15], 'shell', [-8, 0, 0], t=.6); a.box('body', [-12, 31, -18.6], [24, 3.4, 11.6], 'shell', [-8, 0, 0], t=1); a.box('body', [15, 17, -19], [5, 11, 14], 'shell', [0, 0, -14], both=True); a.box('body', [-2.6, 33.6, -16], [5.2, 2.6, 5.2], 'gem', [-8, 45, 0]); [a.box('body', [x - 1.6, 33, -14.6], [3.2, 2, 3.2], 'gem', [-8, 45, 0], both=True) for x in (7.4,)]
    a.leaves('body', [-9, 33, 2], [9, 1.8, 10], 'sand'); a.leaves('body', [3, 32, 14], [8, 1.8, 8], 'sand', [12, 0, 0])
    a.body('head', [(0, 18, -19, 24, 16), (0, 17, -28, 20, 13)], 'under', t=.4); a.box('head', [-11, 22, -30], [22, 4.4, 12], 'shell', [14, 0, 0], t=.5); a.box('head', [-9, 11, -34], [18, 3, 9], 'shell', [-22, 0, 0], t=.6); eyes(a, 'head', 10.4, 17.4, -28.6, 3.4, socket='under')
    a.horn('head', arc((0, 25, -26), (0, .7, -1), (0, 1, -.2), 8, 2.8), 5.4, 1.6, 'trim'); a.horn('head', arc((0, 33, -34), (0, .1, -1), (0, 1, -.4), 3, 2), 2.4, 1, 'trim')     # the crown
    for x, n, l, w, out in ((5.6, 7, 2.5, 4, .5), (9.6, 6, 2.2, 3.2, 1)): a.horn('head', arc((x, 24.6, -24), (out, 1, -.6), (-.15, 1, .1), n, l), w, 1.2, 'trim', both=True)
    a.box('head', [-2, 26, -28.4], [4, 3, 3], 'gem', [10, 45, 0]); a.horn('jaw', arc((5, 12, -29), (.8, -.1, -1), (-.9, .1, -.6), 6, 2.4), 3.6, 1.4, 'trim', both=True); [a.horn('jaw', arc((7.6, 12, -33 - i * 2), (-1, 0, -.2), (-1, .1, 0), 2, 1.3), 1.4, .7, 'trim', both=True) for i in range(2)]; a.horn('head', arc((8, 20, -30), (.7, .5, -1), (1, -.4, -.4), 7, 2.3), 1.7, .8, 'under', both=True, t=.8)
    feet = []
    for n, x, z, d, ph in (('leg_f{s}', 15, -11, -.6, 0), ('leg_m{s}', 17, 3, .08, .5), ('leg_b{s}', 15, 17, .6, .1)):
        k = (x + 11, 20, z + 11 * d); a.bone(n, 'body', (x, 15, z)); a.bone(n + '_low', n, k); a.bar(n, (x, 15, z), k, 6.4, 7, 'under', 1, t=.7); a.bar(n, (x + 3, 18.4, z + 3 * d), (k[0], k[1] + 3, k[2]), 5, 2, 'shell', .8, t=.4); a.horn(n + '_low', [k, (x + 15, 10, z + 14 * d), (x + 16, 4, z + 16 * d), (x + 16.6, .6, z + 18 * d)], 6, 3, 'shell'); [a.horn(n + '_low', arc((x + 14.6 + i * .5, 13 - i * 4.4, z + (13 + i) * d), (1, .3, 0), (1, -.6, 0), 2, 1.8), 2, .9, 'trim') for i in range(3)]; feet += [(n.format(s='l'), ph, 1), (n.format(s='r'), ph + .5, -1)]
    return a, crawl_moves([], 1.5, 0, 1.3, 4., feet=feet, step=16, extra={'attack': {('head', R): lambda t: (18 * hump(t, 0, .18, .32) - 28 * hump(t, .2, .38, .6), 0, 0), ('jaw', R): lambda t: (0, 0, 0), ('body', R): lambda t: (3 * hump(t, 0, .18, .32) - 5 * hump(t, .2, .38, .6), 0, 0)}, 'walk': {('body', P): lambda t: (0, .7 * S(TAU * t / .65), 0)}})

def grit_tick():
    """A knot of grit on six stubby stones."""
    a = Sculpt({**BASE, 'grit': ('leaf', ramp('3e3018 5e4a28 806840 a48a5a c6ac7c e4d0a6')), 'stone': ('plate', ramp('3a2e1e 5a4830 7e6846 a48c64 c8b28a ead8b6')), 'dark': ('plate', ramp('1a140c 30261a 4a3c2a 685640')), 'eye': AMBER})
    a.bone('root'); a.bone('body', 'root', (0, 4, 0)); a.bone('head', 'body', (0, 4, -3)); a.leg('body', (0, 7.4, .6), (0, 2.4, .6), 7.6, 8, 'grit', .2); a.leg('body', (0, 5.8, .6), (0, 3.2, .6), 9.4, 9.6, 'grit', .1, t=-.4)
    for x, y, z, w, h, l, r in ((-3.4, 6.6, -2.4, 4, 2.4, 4, 14), (.4, 7, -1, 3.4, 2.6, 4, -16), (-2.6, 6.8, 2, 4.4, 2, 3.2, 30), (2.8, 4.8, 1.4, 2.6, 3, 3.2, 10), (-5, 4.4, .6, 2.4, 3, 3.4, -8)): a.box('body', [x, y, z], [w, h, l], 'stone', [r * .5, r, r * .4], t=.4)
    a.horn('body', arc((0, 8.6, 0), (.2, 1, 0), (.2, .8, .6), 2, 1.6), 1.6, .7, 'stone'); a.box('head', [-2.8, 2.8, -5.6], [5.6, 3.6, 2.4], 'dark'); a.box('head', [-3.2, 5.8, -6], [6.4, 1.6, 3], 'stone', [10, 0, 0], t=.6); [a.box('head', [x, 3.9, -6.1], [1.4, 1.3, .8], 'eye', both=True, slit=0) for x in (.7,)]; a.horn('head', arc((1.2, 2.8, -5.4), (.3, -.2, -1), (-.5, -.4, -1), 2, 1), 1, .5, 'stone', both=True)
    feet = spider_legs(a, 'body', [('leg_f{s}', 3, 3.4, -2, -.7, 0), ('leg_m{s}', 3.6, 3.4, .8, .05, .5), ('leg_b{s}', 3, 3.4, 3.4, .75, .1)], 3.4, 4, 1.8, ('stone', 'stone'))
    return a, crawl_moves([], 4, 0, .4, 2.4, feet=feet, step=26)

ALL = (thornrunner, dust_jackal, flintmaw, frosthorn, glacier_ram, loomback, duskweaver, gloam_spinner, bog_crown, mud_bell, rootlurker, sap_warden, orchard_stride, mirejaw, pyre_antler, dune_crown, grit_tick)
