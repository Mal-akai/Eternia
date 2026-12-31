"""Sculpted creatures that fly or float, from flower meadows to the End. See tools/creature_models.py."""
import math
from sculpt import R, P, Sculpt, arc, eyes, feathers, fly_moves, hump, lerp, ramp, sails, CLAW, IVORY, MOSS, NOSE
S, C, TAU, Z = math.sin, math.cos, math.tau, 'scale'
BASE = {'claw': ('horn', CLAW), 'horn': ('horn', IVORY), 'nose': ('plate', NOSE)}
GOLD = ('eye', ramp('140a04 8a5b08 e8aa1c ffdc50 fff4a8'))

def bird(a, y, body, neck, head, mats, beak, tail, foot, eye=1.4):
    """body = width, half length; neck = rise, reach; head = size; beak = length, hook; tail = feathers, length, spread."""
    coat, pale, dark, bill = mats; w, l = body; up, out = neck
    a.bone('root'); a.bone('body', 'root', (0, y, 0)); a.bone('head', 'body', (0, y + up, -l - out)); a.bone('jaw', 'head', (0, y + up - head * .2, -l - out - head * .5)); a.bone('tail', 'body', (0, y, l)); a.bone('foot_{s}', 'body', (w * .28, y - w * .4, l * .3))
    a.body('body', [(0, y + .2, l, w * .5, w * .46), (0, y, 0, w, w * .9), (0, y + up * .2, -l, w * .8, w * .78)], coat); a.body('body', [(0, y - w * .22, l * .5, w * .6, w * .4), (0, y - w * .18, -l * .9, w * .66, w * .5)], pale, t=-.3); a.body('body', [(0, y + up * .2, -l, w * .66, w * .7), (0, y + up, -l - out, head * .8, head * .84)], coat, t=.2)
    hz = -l - out; hy = y + up; a.body('head', [(0, hy, hz + .4, head, head * .92), (0, hy, hz - head * .6, head * .8, head * .74)], coat, t=.4); bl, hook = beak; a.horn('head', [(0, hy - .1, hz - head * .7), (0, hy - .2, hz - head * .7 - bl * .6), (0, hy - .2 - hook, hz - head * .7 - bl)], head * .46, head * .2, bill); a.bar('jaw', (0, hy - head * .28, hz - head * .6), (0, hy - head * .3, hz - head * .6 - bl * .62), head * .34, .8, bill, t=-1)
    eyes(a, 'head', head * .5 - .1, hy + .1, hz - head * .62, eye, socket=dark); n, tl, sp = tail
    for i in range(n):
        r = sp * (i / (n - 1) * 2 - 1) if n > 1 else 0; k = tl * (1 - .22 * abs(r) / max(1, sp)); a.box('tail', [-w * .16, y + .1 * (i % 2), l - .6], [w * .32, .4, k], dark, [-4, -r, 0], (0, y, l - .6), t=.3 * (i % 2)); a.box('tail', [-w * .15, y + .35 + .1 * (i % 2), l - .6], [w * .3, .4, k * .55], coat, [-4, -r, 0], (0, y, l - .6), t=.3)
    x, fy, fz = w * .28, y - w * .4, l * .3; a.leg('foot_{s}', (x, fy + .6, fz), (x + .2, fy - foot * .6, fz + .4), w * .22, w * .26, coat); a.horn('foot_{s}', [(x + .2, fy - foot * .5, fz + .4), (x + .2, fy - foot, fz)], 1, .9, bill)
    for g in (-24, 0, 24, 180): d = (S(math.radians(g)), -math.cos(math.radians(g))); a.horn('foot_{s}', arc((x + .2, fy - foot, fz), (d[0], .1, d[1]), (d[0], -1, d[1]), 3, foot * .22), .9, .4, 'claw')

def bloomwing():
    a = Sculpt({**BASE, 'coat': ('fur', ramp('4a3a1c 6e5829 957a3c b99a55 d6bb78 ecd8a4 fcf2d4')), 'pale': ('fur', ramp('8a7056 b0947a d4baa0 eedcc8 fdf6ec')), 'dark': ('plate', ramp('3a1a22 662c3a 94445a c0687c e09aa6 f8ccd2')), 'petal': ('plate', ramp('7c2c4c b04870 dc7498 f4a2ba fccedb fff2f4')), 'leaf': ('leaf', MOSS), 'bill': ('horn', ramp('4a2c0c 805018 b87c28 e0ac4c f8d88c')), 'teal': ('plate', ramp('1c4c44 2c7466 4aa08c 7cc8b2 b8ead8')), 'eye': ('eye', ramp('08100e 14403a 3c9a84 9ce4cc f0fff8'))})
    bird(a, 11, (8, 6), (5, 2.4), 4.8, ('coat', 'pale', 'dark', 'bill'), (3.6, .8), (5, 7, 30), 5); feathers(a, (3.6, 13, -3), (13, 14.4, -4.4), (23, 13.4, -1), 10, ('coat', 'teal', 'petal', 'pale'))
    for i, (g, l) in enumerate(((-52, 9), (-28, 12), (0, 14), (28, 12), (52, 9))): r = math.radians(g); p = arc((0, 11.4, 6), (S(r), .5, C(r)), (S(r), .1, C(r)), 4, l / 4); [a.bar('tail', p[k], p[k + 1], (1.6, 3, 4.2, 2.8)[k], .6, 'petal' if i % 2 == 0 else 'dark', .3, t=.3 * k) for k in range(4)]; a.box('tail', [p[-1][0] - .8, p[-1][1] - .4, p[-1][2] - 1.6], [1.6, 1.1, 1.6], 'teal')
    [a.horn('head', arc((x, 18.2, -8), (x * .3, 1, .3), (x * .3, .4, 1), 3, 1.5), 1.2, .8, 'petal', both=x > 0) for x in (0, .9)]; [a.lock('body', (x, 11.6, -8.4), 3.4, 4, 'leaf', [-24, x * 10, 0]) for x in (-1.6, 1.6)]
    return a, fly_moves(30, .8, 1.5, ['tail'])

def scree_hunter():
    a = Sculpt({**BASE, 'coat': ('fur', ramp('1e1c18 35322b 504b42 6e675a 8d8574 aea692 d2ccb8')), 'pale': ('fur', ramp('7a7260 a09882 c6beaa e4dece faf8f0')), 'dark': ('plate', ramp('16130f 2c2620 463d33 665a4c 8a7c6a b0a28e')), 'slate': ('plate', ramp('2a2622 463f38 665c50 8a7e6e aea290 d2c8b6')), 'bill': ('horn', ramp('2a1c0c 5c3e14 946824 c89a40 ecc870 fcecb4')), 'eye': GOLD})
    bird(a, 12, (9, 7), (3.6, 3), 5.6, ('coat', 'pale', 'dark', 'bill'), (5, 2), (7, 11, 26), 6, 1.6); feathers(a, (4, 14, -4), (15, 16, -6.4), (28, 14, -1), 12, ('coat', 'slate', 'dark', 'slate'), 2.4, 4, 6)
    a.box('head', [.8, 18, -14.6], [2.6, 1, 4.4], 'dark', [16, 0, 12], both=True, t=.4); [a.horn('head', arc((x, 18, -9), (x * .2, .6, 1), (x * .2, .2, 1), 3, 1.6), 1.4, .6, 'dark', both=x > 0) for x in (0, 1.6)]
    [a.box('head', [.5, 14, -15.2 - i * 1.3], [.8, .7, .8], 'horn', both=True) for i in range(3)]; [a.box('body', [-2.6 + i * .4, 16.2 - i * .3, -5 + i * 3], [5.2 - i * .8, 1.2, 3.6], 'slate', [8, 0, 0], t=.4) for i in range(4)]
    return a, fly_moves(26, 1., 1.8, ['tail'], dive=30)

def quillwing():
    a = Sculpt({**BASE, 'coat': ('fur', ramp('30201e 503633 74504b 976b64 b78a80 d4aea2 eed4ca')), 'pale': ('fur', ramp('8a705a b09478 d4ba9c ecdac0 faf2e2')), 'dark': ('plate', ramp('1c1010 38201e 58342f 7c4e45 a06e62 c49888')), 'quill': ('horn', ramp('2c1412 5a2a20 965038 cc8a5c f0c898 fff4da')), 'skin': ('plate', ramp('5c1c1a 8c302a b84e42 d87c6c f0b0a0')), 'bill': ('horn', ramp('2a201c 54443a 86705e b4a088 dccdb4 f8f0dc')), 'eye': GOLD})
    bird(a, 12, (8.6, 6.4), (2.4, 5), 4.6, ('coat', 'skin', 'dark', 'bill'), (5, 2.2), (5, 9, 24), 6); feathers(a, (4, 14, -3), (14, 18, -5), (26, 14, 1), 9, ('coat', 'pale', 'dark', None), 2.2)
    for i in range(5): a.horn('wing_{s}_tip', arc((15 + i * 2.6, 17.4 - i * .8, 2 + i * .6), (.2, .3, 1), (.3, -.1, 1), 3, 2.4), 1, .4, 'quill'); a.horn('body', arc((0, 16, -4 + i * 2.2), (0, 1, .6), (0, .4, 1), 3, 2 - i * .1), 1.2, .5, 'quill'); a.horn('body', arc((2, 15.4, -3 + i * 2.2), (.6, .8, .6), (.4, .3, 1), 3, 1.7), 1.1, .4, 'quill', both=True)
    a.horn('wing_{s}_tip', arc((14, 18.4, -5), (.2, .6, -1), (.3, -.8, -.6), 3, 1.4), 1.6, .6, 'claw'); [a.lock('body', (x, 14, -9.4), 4, 5, 'pale', [-20, x * 14, 0], t=.3) for x in (-2, 2)]; [a.horn('tail', arc((x, 12.4, 6), (x * .15, .3, 1), (x * .15, 0, 1), 4, 2.6), 1, .4, 'quill') for x in (-2.4, 0, 2.4)]
    return a, fly_moves(34, .7, 1.4, ['tail'], dive=24)

def cliff_sail():
    a = Sculpt({**BASE, 'skin': ('plate', ramp('1c2830 2e404c 465e6c 627e8c 86a0aa b0c4c6 dce6e2')), 'web': ('web', ramp('2c4250 43606e 628490 8aa8ac b6cac4 e2ece0')), 'bone': ('horn', ramp('3a3a30 625f4e 908b74 bcb698 e0dcc2 faf8ea')), 'pale': ('plate', ramp('7c7464 a49a86 cac0aa e6dfce f8f6ee')), 'eye': GOLD})
    a.bone('root'); a.bone('body', 'root', (0, 7, 0)); a.bone('head', 'body', (0, 7, -6)); a.bone('jaw', 'head', (0, 6.4, -8)); a.bone('tail', 'body', (0, 7, 7)); a.bone('tail2', 'tail', (0, 7, 13))
    a.body('body', [(0, 7, 7, 4, 2.6), (0, 7.2, 0, 8, 4), (0, 7.2, -5.6, 6.4, 3.8)], 'skin'); a.bar('body', (0, 5.4, 6), (0, 5.4, -6), 4, 1, 'pale'); [a.box('body', [-w / 2, 8.6, z], [w, .9, 3], 'skin', [8, 0, 0], t=.7) for z, w in ((-6, 4.6), (-3, 5), (0, 4.4), (3, 3))]
    sails(a, (3, 7.4, -4), (11, 8.4, -6), (20, 7.4, -1), 11, 'bone', 'web', 2)
    for x, l, r in ((19, 7, -34), (17, 6, -14)): a.box('wing_{s}_tip', [x - 1, 7.4, -1], [2, .4, l], 'web', [0, -r, 0], (x, 7.4, -1), rays=1, t=.4)
    a.body('head', [(0, 7.2, -5.6, 5, 3.4), (0, 7, -9, 3.6, 2.4)], 'skin', t=.3); a.horn('head', [(0, 7, -9.4), (0, 6.8, -13), (0, 6.2, -16)], 1.8, .6, 'bone'); a.bar('jaw', (0, 5.9, -8.4), (0, 5.7, -13.4), 1.4, .7, 'bone'); eyes(a, 'head', 2.4, 7.2, -8.8, 1.2); a.horn('head', arc((1.2, 8.8, -7), (.3, .5, 1), (.2, .1, 1), 3, 1.8), 1, .5, 'bone', both=True)
    a.horn('tail', [(0, 7, 6.6), (0, 7, 13.4)], 2, 1.4, 'skin'); a.horn('tail2', [(0, 7, 13), (0, 7, 18), (0, 7, 22)], 1.2, .5, 'skin'); a.box('tail2', [-.2, 5, 18], [.4, 4, 4.6], 'web', rays=2); a.box('tail2', [-2.4, 6.9, 18], [4.8, .3, 4], 'web', rays=3)
    return a, fly_moves(18, 1.3, 2.4, ['tail', 'tail2'])

def glasswing():
    a = Sculpt({**BASE, 'body': ('plate', ramp('10161e 202a36 344252 4c5e72 6c8298 98aec0 cadae6')), 'glass': ('web', ramp('46647e 6a90ac 94b8d0 bcd8e8 dcf0f8 fafeff')), 'vein': ('horn', ramp('20303e 3a5266 5c7c94 8aaac0 bcd6e4 ecf8fc')), 'eye': ('eye', ramp('04101a 10506c 3cb4e0 a4ecff f4feff'))})
    a.bone('root'); a.bone('body', 'root', (0, 6, 0)); a.bone('head', 'body', (0, 6.4, -3.6)); a.bone('tail', 'body', (0, 5.8, 3)); a.bone('tail2', 'tail', (0, 5.4, 8)); a.bone('hind_{s}', 'body', (1.2, 7, 1))
    a.body('body', [(0, 6, 3, 2.8, 2.8), (0, 6.4, -1, 4, 4), (0, 6.4, -3.6, 3, 3)], 'body'); [a.box('body', [-1.4, 8 - i * .3, -3 + i * 2], [2.8, .8, 2], 'vein', [10, 0, 0], end=.6) for i in range(3)]; [a.body(b, [(0, y0, z0, w, w), (0, y1, z1, w * .8, w * .8)], 'body', t=.2) for b, y0, z0, y1, z1, w in (('tail', 5.8, 3, 5.4, 8, 2.4), ('tail2', 5.4, 8, 5.6, 13, 1.8))]; a.horn('tail2', arc((0, 5.6, 13), (0, .2, 1), (0, 1, .6), 3, 1.3), 1.2, .5, 'vein')
    sails(a, (1.4, 7.6, -2), (7.4, 9, -3.6), (13.4, 8.6, -2.4), 5, 'vein', 'glass', 2, .8); b = 'hind_{s}'; [a.box(b, [1.2 + i * 2.6, 7, 1 + i * .4], [2.8, .3, 6 - i * .7], 'glass', [0, 8 + i * 10, -4], (1.2 + i * 2.6, 7, 1), rays=2) for i in range(3)]; a.bar(b, (1.2, 7.1, 1), (9, 7.6, 2.4), .6, .6, 'vein')
    a.body('head', [(0, 6.6, -3.4, 3.4, 3), (0, 6.2, -5.4, 2.6, 2.2)], 'body', t=.2); a.box('head', [.9, 6, -6], [2, 2.2, 2.4], 'eye', [0, -16, 0], both=True, slit=0); a.horn('head', arc((.7, 8, -5), (.5, .8, -.8), (1, .2, -.8), 4, 1.3), .5, .4, 'vein', both=True); a.horn('head', arc((.6, 5, -6), (.2, -.4, -1), (-.3, -.6, -.6), 2, .9), .7, .4, 'vein', both=True)
    for i in range(3): a.horn('body', arc((1.2, 4.8, -2.6 + i * 1.8), (.8, -.4, -.2 + i * .3), (.2, -1, .4), 3, 1.3), .6, .4, 'vein', both=True)
    return a, fly_moves(34, .3, .4, ['tail', 'tail2'], bob=.3, extra={'walk': {('hind_{s}', R): lambda t: (0, 0, -30 * S(TAU * t / .3 + 1.6))}, 'idle': {('hind_{s}', R): lambda t: (0, 0, -26 * S(TAU * t / .4 + 1.6))}})

def amberwing():
    a = Sculpt({**BASE, 'body': ('fur', ramp('3a220c 5e3a14 8a5a1e b4802e d8aa4c f2d284 fff2c4')), 'dark': ('plate', ramp('1a1008 32200f 50361a 74522a 9a7440')), 'wing': ('web', ramp('b0681c d8902c f0b448 fcd478 fff0b8 fffbe8')), 'glow': ('glow', ramp('c0700c f0a420 ffd050 ffec9c fffbe0')), 'eye': ('eye', ramp('0a0604 1e120a 4a2c14 a87434 ffe6a8'))})
    a.bone('root'); a.bone('body', 'root', (0, 4, 0)); a.bone('head', 'body', (0, 4.4, -2)); a.bone('tail', 'body', (0, 4, 1.4)); a.bone('hind_{s}', 'body', (.8, 5, .6)); a.body('body', [(0, 4.2, 1.6, 2.6, 2.6), (0, 4.4, -1.8, 3, 3)], 'body'); a.bar('tail', (0, 4, 1.6), (0, 3.4, 5.4), 2.8, 2.8, 'glow'); [a.box('tail', [-1.6, 2.2 - k * .1, 2 + k * 1.5], [3.2, 3.4, .6], 'dark') for k in range(3)]
    a.box('head', [-1.4, 3.4, -4.2], [2.8, 2.6, 2.4], 'body', t=.3); a.box('head', [.6, 3.8, -4.7], [1.2, 1.5, 1.4], 'eye', both=True, slit=0); a.horn('head', arc((.6, 6, -3.6), (.4, 1, -.5), (.8, .4, -.8), 3, .9), .4, .4, 'dark', both=True); [a.box('head', [2.1, 7.6, -5.6], [.8, .8, .8], 'glow', both=True)]
    sails(a, (1, 5.8, -1.2), (4.2, 6.8, -2), (7.4, 6.6, -1), 3.2, 'dark', 'wing', 1, .5); a.box('hind_{s}', [.8, 5.2, .6], [4.2, .3, 3], 'wing', [0, 16, 0], (.8, 5, .6), rays=2); [a.horn('body', arc((.8, 3, -1.4 + i), (.6, -.6, 0), (0, -1, .3), 2, .8), .4, .3, 'dark', both=True) for i in range(3)]
    return a, fly_moves(38, .25, .3, ['tail'], bob=.3, extra={'walk': {('hind_{s}', R): lambda t: (0, 0, -34 * S(TAU * t / .25 + 1.4))}, 'idle': {('hind_{s}', R): lambda t: (0, 0, -30 * S(TAU * t / .3 + 1.4))}})

def fen_lantern():
    a = Sculpt({**BASE, 'body': ('fur', ramp('20140c 382616 543a22 745232 947048 b89668')), 'fan': ('web', ramp('6a3c10 9c6018 cc8a28 ecb44c fcd888 fff4cc')), 'glow': ('glow', ramp('a85c0c e09420 ffc84c ffe898 fffbe0')), 'ray': ('horn', ramp('2c1a0c 54341a 865a2c b88a4c e0bc80')), 'eye': GOLD})
    a.bone('root'); a.bone('body', 'root', (0, 4.6, 0)); a.bone('head', 'body', (0, 4.8, -2.4)); a.bone('tail', 'body', (0, 4.4, 2)); a.bone('tail2', 'tail', (0, 3.8, 6)); a.bone('wing_{s}', 'body', (1.4, 5.2, -1)); a.bone('wing_{s}_tip', 'wing_{s}', (5, 5.6, -1.4))
    a.body('body', [(0, 4.4, 2, 2.6, 2.6), (0, 4.8, -2.2, 3.6, 3.4)], 'body'); a.horn('tail', [(0, 4.4, 1.8), (0, 3.8, 6.2)], 2, 1.6, 'body'); a.horn('tail2', arc((0, 3.8, 6), (0, -.1, 1), (0, .8, .8), 3, 1.6), 1.3, .6, 'body'); a.box('tail2', [-1, 5.2, 9], [2, 2, 2], 'glow')
    for i in range(5):                                             # each fan is five panels around a bright lamp
        g = math.radians(-58 + i * 34); d = (C(g), 0, S(g)); l = (6.4, 7.6, 8, 7.4, 6)[i]; b = 'wing_{s}_tip' if i in (1, 2, 3) else 'wing_{s}'; a.box(b, [2.4, 5.2, -2.1], [l, .3, 3.4], 'fan', [0, math.degrees(g), -6], (1.4, 5.3, -.6), rays=2); a.bar(b, (1.8, 5.4, -.6), (1.8 + l * 1.08 * d[0], 6, -.6 + l * 1.08 * d[2]), .6, .6, 'ray')
    a.box('wing_{s}_tip', [5.2, 4.6, -2], [2.6, 1.8, 2.6], 'glow', [0, 45, 0]); a.box('wing_{s}_tip', [5.6, 6.2, -1.6], [1.8, .7, 1.8], 'ray', [0, 45, 0]); a.body('head', [(0, 5, -2.2, 3.2, 2.8), (0, 4.8, -4, 2.4, 2)], 'body', t=.3); eyes(a, 'head', 1.5, 4.8, -4.6, 1.1); a.horn('head', arc((.6, 6.2, -3.4), (.4, 1, -.6), (.8, .5, -1), 3, 1.1), .5, .4, 'ray', both=True)
    return a, fly_moves(28, .5, .8, ['tail', 'tail2'], bob=.5)

def mistkite():
    a = Sculpt({**BASE, 'sheet': ('web', ramp('5a8290 7ea6b0 a6c8cc c8e0e0 e4f2f0 fcfffe')), 'spar': ('horn', ramp('3c5c6e 5a8296 86acba b4d0d6 dceced fbffff')), 'core': ('glow', ramp('5cb4c4 8cdce0 b8f4f0 e0fffa ffffff')), 'eye': ('eye', ramp('0c2c3c 2c7c94 84dce4 d8fffa ffffff'))})
    a.bone('root'); a.bone('body', 'root', (0, 6, 0)); a.bone('head', 'body', (0, 6, -4)); a.bone('tail', 'body', (0, 6, 6)); a.bone('tail2', 'tail', (0, 5.4, 11)); a.bone('wing_{s}', 'body', (.6, 6, 0)); a.bone('wing_{s}_tip', 'wing_{s}', (6, 6.6, -.6))
    a.bar('body', (0, 6, 8), (0, 6.4, -6), 1.4, 1.4, 'spar'); a.box('body', [-1.6, 5.2, -1.6], [3.2, 2.6, 3.2], 'core', [0, 45, 0])
    for i in range(4): z = -5 + i * 2.8; w = (3, 5.6, 5.6, 3.4)[i]; a.box('wing_{s}', [.4, 6.2, z], [w, .3, 3], 'sheet', [0, 0, -5], (.6, 6, z), rays=1, t=-.3 + .3 * (i % 2))
    a.bar('wing_{s}', (.6, 6.2, -.6), (6, 6.8, -.6), 1, 1, 'spar'); a.bar('wing_{s}_tip', (6, 6.8, -.6), (11, 6.6, .6), .8, .8, 'spar'); [a.box('wing_{s}_tip', [6 + i * 1.7, 6.5, -2 + i * .5], [1.9, .3, 6 - i * 1.4], 'sheet', rays=1, t=.2 * i) for i in range(3)]; [a.box('wing_{s}_tip', [9.6, 3.6, .6 + i * 1.6], [.3, 3, 1.4], 'sheet', rays=1) for i in range(2)]
    a.box('head', [-1.4, 5.4, -7.6], [2.8, 2.2, 3], 'spar', t=.3); a.box('head', [.7, 6, -8], [1, 1, .8], 'eye', both=True, slit=0); a.horn('head', arc((.8, 7.4, -6), (.4, .5, 1), (.3, .2, 1), 3, 1.4), .7, .4, 'spar', both=True)
    for b, z, y in (('tail', 6.6, 6), ('tail', 9, 5.7), ('tail2', 11.6, 5.4), ('tail2', 14, 5.6)): a.bar(b, (0, y, z - 1), (0, y - .2, z + 1.8), .5, .5, 'spar'); a.box(b, [-1.6, y - .3, z], [3.2, .4, 1.4], 'sheet', [0, 0, 24], rays=2)
    return a, fly_moves(16, .9, 1.6, ['tail', 'tail2'], bob=.8)

def thundercrest():
    a = Sculpt({**BASE, 'coat': ('fur', ramp('141c2c 243148 384b6c 51688f 7189b0 9cb0cc cedaea')), 'pale': ('fur', ramp('6a7c98 8ea0ba b4c4d8 d6e0ec f4f8fc')), 'dark': ('plate', ramp('0c101a 1a2234 2c3850 445472 62769a 8ea2c0')), 'gold': ('horn', ramp('5c3c04 966808 d09c14 f4cc34 ffe878 fffbd4')), 'volt': ('glow', ramp('d09c10 f8d024 fff060 fffaa8 ffffee')), 'eye': GOLD})
    bird(a, 14, (11, 8), (6, 4), 6.4, ('coat', 'pale', 'dark', 'gold'), (5.4, 1.8), (7, 12, 30), 7, 1.7); feathers(a, (5, 16.4, -4.6), (17, 19, -7.4), (32, 17, -1), 14, ('coat', 'dark', 'dark', 'gold'), 2.8, 5, 6)
    for x, n, l, out in ((0, 6, 2.6, 0), (1.6, 5, 2.4, .35), (2.8, 4, 2, .7)): p = arc((x, 22.6, -12), (out, 1, -.1), (out * .6, .4, 1), n, l); a.horn('head', p, 1.9, 1, 'gold', both=x > 0); a.box('head', [p[-1][0] - .8, p[-1][1] - .8, p[-1][2] - .8], [1.6, 1.6, 1.6], 'volt', both=x > 0)
    for i, (x, y, z) in enumerate(((3.4, 20.6, 1), (8.4, 19.6, .4), (13.4, 20.6, -1))): a.bar('wing_{s}', (x, y - 1.6, z + 2), (x + 2.4, y - 1.4, z - 1), 1, .8, 'volt')      # bolts along the arm
    for y, l, k in ((16, 7, 0), (13.4, 6, .3)): a.lock('body', (0, y, -10.6), 7, l, 'pale', [-24, 0, 0], t=k); a.lock('body', (3.4, y, -9), 5, l, 'coat', [-20, -46, 0], both=True, t=k)
    [a.horn('tail', arc((x, 14.6, 8), (x * .12, .3, 1), (x * .2, .1, 1), 5, 3.2), 1.2, .6, 'gold') for x in (-3, 3)]; [a.box('tail', [x * 1.9 - .9, 15.4, 22], [1.8, 1.8, 1.8], 'volt') for x in (-2.9, 2.9)]
    return a, fly_moves(28, 1.1, 1.9, ['tail'], dive=20)

def sky_mantle():
    """A cloud-grazer as wide as a house: a whale's calm face between two mantles."""
    a = Sculpt({**BASE, 'skin': ('scale', ramp('1e2036 32365a 4a5080 676ea2 8c92bc b4b8d4 dee0ee')), 'belly': ('plate', ramp('86765c ac9a7e d0c0a4 eadec8 fbf6ea')), 'web': ('web', ramp('3c3a62 5a5686 807aa8 aaa0c4 d2c8dc f4eef6')), 'spar': ('horn', ramp('4a3e34 7a6858 a89480 ceba9e ecdec4 fdf8ea')), 'cloud': ('leaf', ramp('9ca8c4 b8c4d8 d2dce8 e8eff5 f8fbfd ffffff')), 'gold': ('glow', ramp('b88430 e4b450 fcdc88 fff2c4 fffdf0')), 'eye': GOLD})
    a.bone('root'); a.bone('body', 'root', (0, 18, 0)); a.bone('head', 'body', (0, 18, -20)); a.bone('jaw', 'head', (0, 14, -24)); a.bone('tail', 'body', (0, 18, 20)); a.bone('tail2', 'tail', (0, 18, 36)); a.bone('fin_{s}', 'body', (8, 14, 14))
    a.body('body', [(0, 18, 20, 12, 9), (0, 18.6, 6, 22, 15), (0, 18.6, -10, 24, 17), (0, 18, -20, 20, 14)], 'skin'); [a.box('body', [-w / 2, 9.4 + abs(z + 6) * .09, z], [w, 2.6, 8], 'belly', [2, 0, 0], t=-.4 + .2 * (i % 2)) for i, (z, w) in enumerate(((-20, 13), (-12.6, 15), (-5, 15), (2.6, 13), (10, 10)))]
    for i in range(6): z = -17 + i * 6; w = 11 - abs(i - 2) * 1.6; a.box('body', [-w / 2, 25.6 - abs(i - 2) * .9, z], [w, 2.2, 7], 'skin', [7, 0, 0], t=.9); a.horn('body', arc((0, 27 - abs(i - 2) * .9, z + 2), (0, 1, .4), (0, .5, 1), 3, 1.9), 2.6, .9, 'spar')
    a.leaves('body', [-9, 25.4, -12], [8, 3.4, 9], 'cloud'); a.leaves('body', [2.4, 25, -3], [8.4, 3.4, 10], 'cloud', t=.3); a.leaves('body', [-7, 23.6, 6], [7, 3, 8], 'cloud')
    sails(a, (10, 20, -14), (34, 24, -19), (62, 21, -6), 34, 'spar', 'web', 4, 3); a.bar('wing_{s}', (9, 19.6, -13), (24, 22, -17), 6, 5, 'skin', 1)
    for x, y, z in ((16, 22.6, -8), (24, 23.6, -10), (32, 24.4, -11)): a.box('wing_{s}', [x, y, z], [3, 1, 3], 'gold', [0, 45, 0])
    for x, z in ((42, -6), (50, -3)): a.box('wing_{s}_tip', [x, 22.8, z], [2.6, 1, 2.6], 'gold', [0, 45, 0])
    [a.box('wing_{s}_tip', [56, 20.8, -5], [3, .4, l], 'web', [0, r, 0], (58, 21, -5), rays=1, t=.4) for r, l in ((40, 24), (58, 20), (76, 14))]
    a.body('head', [(0, 18.6, -19, 20, 14), (0, 18.4, -28, 21, 11.6), (0, 17.6, -37, 16, 7.6)], 'skin', t=.2); a.box('head', [-8, 22.6, -36], [16, 2.6, 13], 'skin', [10, 0, 0], t=.9); eyes(a, 'head', 10.4, 18.6, -30, 2.7); a.horn('head', arc((6, 23.6, -24), (.8, .5, .6), (.4, .2, 1), 6, 3.4), 3.2, 1, 'spar', both=True); a.horn('head', arc((7.6, 17, -37), (.8, -.2, -.8), (.7, -.6, .8), 8, 2.6), 1.4, .6, 'skin', both=True, t=.8)
    a.body('jaw', [(0, 12.4, -22, 18, 6), (0, 12, -31, 18, 5), (0, 13, -37, 13, 3.6)], 'belly', t=-.3); [a.box('head', [-7 + i * 1.6, 12.8, -36.4], [1, 3, .8], 'spar', t=.6) for i in range(10)]; [a.box('head', [7.6 + i * .3, 12.8, -34.6 + i * 2], [.8, 3, 1], 'spar', both=True, t=.6) for i in range(5)]
    a.body('tail', [(0, 18, 19, 11, 8), (0, 18, 36, 6, 5)], 'skin'); a.body('tail2', [(0, 18, 35, 5.4, 4.6), (0, 18.4, 48, 2.6, 2.6)], 'skin'); [a.horn('tail2', arc((x, 18.4, 46), (x, .1, 1), (x * 1.6, 0, .6), 5, 3.6), 2, .8, 'spar') for x in (-1, 1)]; [a.box('tail2', [-1 if m < 0 else -3, 18.2, 46], [4, .4, 14], 'web', [0, m * 26, 0], (0, 18, 46), rays=2) for m in (1, -1)]
    [a.box('fin_{s}', [8 + i * 3, 13.6, 13 + i * 2], [3.4, .5, 9 - i * 2], 'web', [0, 18, 16], (8, 14, 14), rays=1) for i in range(3)]
    return a, fly_moves(16, 2.4, 3.4, ['tail', 'tail2'], bob=1.8, dive=12, extra={'walk': {('fin_{s}', R): lambda t: (0, 0, 14 * S(TAU * t / 2.4))}})

def wind_chime():
    """A floating seed of sound with rings of hardened air turning about it."""
    a = Sculpt({**BASE, 'chime': ('plate', ramp('2c4c56 45707a 6a98a0 94bec0 c0e0da eafaf4')), 'ring': ('horn', ramp('4a6c64 6e988c 9ac4b4 c2e2d2 e4f6ea ffffff')), 'core': ('glow', ramp('58a8a8 88d4cc b4f0e0 dcfff0 ffffff')), 'cap': ('horn', ramp('3a3020 685434 9c8050 c8ac74 ead4a0 fff6d8')), 'eye': ('eye', ramp('0c2c30 2c8080 84e0d0 d8fff0 ffffff'))})
    a.bone('root'); a.bone('body', 'root', (0, 14, 0)); a.bone('head', 'body', (0, 14, 0)); a.bone('ring_a', 'body', (0, 14, 0)); a.bone('ring_b', 'body', (0, 14, 0)); a.bone('tail', 'body', (0, 9, 0))
    a.box('head', [-2.6, 10.6, -2.6], [5.2, 7, 5.2], 'core', [0, 45, 0]); a.box('head', [-3, 11.6, -3], [6, 4.6, 6], 'core'); [a.horn('head', [(1.6 * S(g), 19, 1.6 * C(g)), (4 * S(g), 16.6, 4 * C(g)), (4.2 * S(g), 12, 4.2 * C(g)), (1.6 * S(g), 9, 1.6 * C(g))], 1.6, 1.4, 'cap') for g in [i * TAU / 4 + .785 for i in range(4)]]; [a.box('head', [x, 13.4, -4.2], [1.4, 2, 1.2], 'eye', both=True) for x in (.8,)]; a.leg('head', (0, 21, 0), (0, 18, 0), 4, 4, 'cap', .2); a.horn('head', arc((0, 21, 0), (0, 1, 0), (0, 1, .5), 3, 1.4), 1.6, .7, 'cap')
    def ring(b, r, tilt, n, w):
        pt = lambda i: (r * S(i * TAU / n), 14 + r * tilt * C(i * TAU / n), r * C(i * TAU / n)); [a.bar(b, pt(i), pt(i + 1), w, w, 'ring', .2, t=.6 * (i % 2)) for i in range(n)]; return pt
    pa = ring('ring_a', 9, .22, 12, 1.3); pb = ring('ring_b', 11.6, -.4, 14, 1); [a.box('ring_a', [pa(i)[0] - 1, pa(i)[1] - 1, pa(i)[2] - 1], [2, 2, 2], 'core', [0, 45, 0]) for i in (0, 4, 8)]; [a.box('ring_b', [pb(i)[0] - .9, pb(i)[1] - .9, pb(i)[2] - .9], [1.8, 1.8, 1.8], 'cap') for i in (2, 7, 11)]
    for i in range(6): g = i * TAU / 6; l = (7, 5, 8, 6, 7.4, 5.4)[i]; x, z = 2.7 * S(g), 2.7 * C(g); a.box('tail', [x - .25, 7, z - .25], [.5, 3, .5], 'cap'); a.box('tail', [x - .8, 7.4 - l, z - .8], [1.6, l, 1.6], 'chime')
    spin = lambda p, d: lambda t: (0, d * 360 * t / p, 0)
    return a, fly_moves(0, 2., 4., ['tail'], bob=1, extra={'walk': {('ring_a', R): spin(2, 1), ('ring_b', R): spin(2, -1), ('body', R): lambda t: (8, 0, 0), ('head', R): lambda t: (-4, 0, 0)}, 'idle': {('ring_a', R): spin(4, 1), ('ring_b', R): spin(4, -1)}, 'attack': {('ring_a', R): lambda t: (90 * hump(t, 0, .3, .6), 300 * t, 0), ('ring_b', R): lambda t: (-70 * hump(t, 0, .3, .6), -300 * t, 0), ('ring_a', Z): lambda t: [1 + .5 * hump(t, .1, .32, .6)] * 3, ('ring_b', Z): lambda t: [1 + .35 * hump(t, .1, .36, .6)] * 3}})

def veilmote():
    a = Sculpt({**BASE, 'veil': ('web', ramp('1e5a6a 2f8490 52b4b8 88dcd8 c0f6f0 f2fffd')), 'mask': ('plate', ramp('8ccccc b0e4e0 d2f6f2 ecfffc ffffff')), 'core': ('glow', ramp('2c9ca4 58d0d0 98f4ec d0fff8 ffffff')), 'eye': ('eye', ramp('04161c 0c4450 40c8cc c8fff8 ffffff'))})
    a.bone('root'); a.bone('body', 'root', (0, 8, 0)); a.bone('head', 'body', (0, 9.4, 0)); a.bone('tail', 'body', (0, 7, .6)); a.bone('tail2', 'tail', (0, 3.6, 1)); a.bone('wing_{s}', 'body', (2, 8, 0))
    a.leg('head', (0, 12.4, 0), (0, 8.4, 0), 5, 5, 'veil', .3, t=.3); a.box('head', [-2, 8.2, -3.2], [4, 4, 1], 'mask', [6, 0, 0]); [a.box('head', [x, 9.6, -3.5], [1, 1.6, .5], 'eye', both=True, slit=0, t=0) for x in (.5,)]; [a.box('head', [x, 9.4, -3.4], [1.2, 2, .3], 'veil', both=True, t=-3) for x in (.4,)]; a.horn('head', arc((0, 13, 0), (0, 1, .3), (0, .2, 1), 4, 1.3), 2.4, .7, 'veil', t=.5); a.box('body', [-1.5, 5.6, -1.4], [3, 3, 3], 'core', [0, 45, 0])
    for i in range(8): g = i * TAU / 8; r = 2.3; a.box('body', [r * S(g) - 1.1, 3 + (i % 3) * .5, r * C(g) - .15], [2.2, 5.4 - (i % 3) * .5, .3], 'veil', [0, math.degrees(g), 0], rays=1, t=.2 * (i % 2)); a.box('tail', [r * .7 * S(g) - .8, .4 + (i % 2) * 1.2, .6 + r * .7 * C(g) - .15], [1.6, 4.6, .3], 'veil', [0, math.degrees(g), 0], rays=1, t=.5)
    a.box('wing_{s}', [2, 5, -.6], [3.6, 3.4, .3], 'veil', [0, -20, 14], (2, 8, 0), rays=2); [a.box('tail2', [x - .7, -1.4 + abs(x), 1], [1.4, 4, .3], 'veil', [14, x * 20, 0], rays=1, t=.8) for x in (-1, 1)]
    return a, fly_moves(20, 1.2, 2.2, ['tail', 'tail2'], bob=.9)

def kiln_tassel():
    a = Sculpt({**BASE, 'petal': ('plate', ramp('2a0c08 521810 86301a bc5424 e4843c f8bc74')), 'crust': ('bark', ramp('140c0a 281814 40281f 5e3c2e 80584a')), 'fire': ('glow', ramp('b83406 f0640e ff9c28 ffd058 fff0a8')), 'eye': ('eye', ramp('200804 a03c08 ff9c20 ffe078 fffce0'))})
    a.bone('root'); a.bone('body', 'root', (0, 7, 0)); a.bone('head', 'body', (0, 7, 0)); a.bone('tail', 'body', (0, 5, 0)); a.bone('tail2', 'tail', (0, 2.4, 0)); a.leg('head', (0, 9, 0), (0, 5.4, 0), 4.6, 4.6, 'fire', .1); [a.box('head', [x, 5.6, -3.2], [1.3, 1.6, .8], 'eye', both=True, slit=0) for x in (.6,)]; a.box('head', [-2.4, 7.4, -3.2], [4.8, 1, 1.4], 'crust')
    for ring, (n, y0, l, out, m) in enumerate(((6, 8.4, 5.4, 1, 'petal'), (6, 9, 4.4, .45, 'petal'), (5, 9.2, 3, .1, 'crust'))):
        for i in range(n):
            g = (i + ring * .5) * TAU / n; p = arc((2 * S(g), y0, 2 * C(g)), (S(g) * out, 1 - out * .6, C(g) * out), (S(g), .9, C(g)), 3, l / 3); [a.bar('body', p[k], p[k + 1], (2, 2.6, 1.6)[k], .6, m, .2, t=.4 * k) for k in range(3)]; a.box('body', [p[-1][0] - .4, p[-1][1] - .3, p[-1][2] - .4], [.9, .9, .9], 'fire') if ring < 2 else None
    for i in range(8): g = i * TAU / 8; x, z = 1.7 * S(g), 1.7 * C(g); a.box('tail', [x - .4, 2, z - .4], [.8, 3.6, .8], 'fire' if i % 2 else 'crust'); a.box('tail2', [x - .3, -.6 + (i % 3) * .6, z - .3], [.6, 3.2, .6], 'fire')
    return a, fly_moves(0, 1., 1.8, ['tail', 'tail2'], bob=.8, extra={'walk': {('head', R): lambda t: (0, 0, 6 * S(TAU * t))}, 'idle': {('body', Z): lambda t: [1 + .05 * S(TAU * t / 1.8)] * 3}, 'attack': {('body', Z): lambda t: [1 - .2 * hump(t, 0, .16, .3) + .3 * hump(t, .2, .36, .6)] * 3}})

def starling_mote():
    a = Sculpt({**BASE, 'coat': ('fur', ramp('5a4c86 7e6fae a496cc c6bce4 e2dcf4 f8f6ff')), 'dark': ('plate', ramp('1c143c 32265e 4e4086 7462ae a092d0')), 'star': ('glow', ramp('a878f0 cca8ff e8d4ff fff4e0 ffffff')), 'wing': ('web', ramp('6858a4 8c7cc4 b0a4de d2caf0 f0ecfc ffffff')), 'eye': ('eye', ramp('0c0820 281c50 5c48a0 c0a8ff ffffff'))})
    a.bone('root'); a.bone('body', 'root', (0, 5.6, 0)); a.bone('head', 'body', (0, 6.6, -2.4)); a.bone('tail', 'body', (0, 5.4, 2.4)); a.bone('tail2', 'tail', (0, 5.4, 6)); a.body('body', [(0, 5.4, 2.4, 3.4, 3.2), (0, 5.8, -2, 5, 4.8)], 'coat'); a.body('head', [(0, 6.8, -2.2, 4.4, 4.2), (0, 6.6, -4.2, 3.8, 3.4)], 'coat', t=.4)
    [a.box('head', [x, 6, -6], [1.4, 1.8, 1], 'eye', both=True, slit=0) for x in (.8,)]; a.horn('head', [(0, 6, -5.6), (0, 5.8, -7)], 1, .5, 'dark'); a.horn('head', arc((0, 8.8, -3.6), (0, 1, -.5), (0, .1, -1), 4, 1.3), .7, .4, 'dark'); p = arc((0, 8.8, -3.6), (0, 1, -.5), (0, .1, -1), 4, 1.3)[-1]; a.box('head', [-1, p[1] - 1.2, p[2] - 1], [2, 2, 2], 'star', [45, 45, 0]); a.horn('head', arc((1.6, 8.6, -2.6), (.5, .8, .4), (.3, .3, 1), 3, 1.1), 1.2, .5, 'dark', both=True)
    sails(a, (2, 7, -1.4), (6.4, 8.4, -2.4), (11, 8, -.6), 5, 'dark', 'wing', 2, .7); [a.box('wing_{s}', [x, 8, z], [.9, .6, .9], 'star', [0, 45, 0]) for x, z in ((3.4, .6), (5.4, 1.2))]; a.box('body', [-.9, 4.4, -4.8], [1.8, 1.8, .8], 'star', [0, 0, 45])
    a.horn('tail', [(0, 5.4, 2), (0, 5.4, 6.2)], 2, 1.4, 'coat'); [a.horn('tail2', arc((0, 5.4, 6), (x, .3, 1), (x * 1.4, .1, 1), 4, 1.7), .9, .4, 'dark') for x in (-.4, 0, .4)]; [a.box('tail2', [x * 6 - .7, 6 - .3, 12], [1.4, 1.4, 1.4], 'star', [45, 45, 0]) for x in (-.5, 0, .5)]
    return a, fly_moves(30, .6, 1., ['tail', 'tail2'], bob=.7)

def hollow_ray():
    """A gliding shell with its ribs showing and light where its insides should be."""
    a = Sculpt({**BASE, 'skin': ('scale', ramp('120d1a 221a2e 382c4a 52436a 72608e 9a8ab2 c8bcd8')), 'web': ('web', ramp('1e162c 352a4c 54456e 7c6a96 a898bc d6cce2')), 'rib': ('horn', ramp('4a3e5a 746688 a292b2 cabcd4 ebe2f0 ffffff')), 'void': ('glow', ramp('5a1c8c 9444cc cc84f4 ecc0ff fff0ff')), 'eye': ('eye', ramp('1c0630 6c20a0 cc6cf8 f4c8ff ffffff'))})
    a.bone('root'); a.bone('body', 'root', (0, 7, 0)); a.bone('head', 'body', (0, 7, -9)); a.bone('jaw', 'head', (0, 5.6, -11)); a.bone('tail', 'body', (0, 7, 11)); a.bone('tail2', 'tail', (0, 7, 21)); a.box('body', [-2.6, 5.6, -8], [5.2, 2.6, 18], 'void'); a.bar('body', (0, 9.4, 12), (0, 9.8, -10), 3.4, 2, 'skin', t=.5)
    for i in range(6): z = -8 + i * 3.6; w = 7.4 - abs(i - 2) * .8; a.horn('body', [(1, 9.8, z), (w * .8, 9, z + .4), (w, 6.6, z + .8), (w * .6, 4.6, z + 1), (.6, 4.2, z + 1)], 1.5, 1, 'rib', both=True); a.horn('body', arc((0, 10.4, z), (0, 1, .6), (0, .3, 1), 2, 1.5), 1.6, .7, 'rib')
    a.body('body', [(5.6, 8.4, 10, 3, 2.4), (6.8, 8.4, 0, 4, 2.8), (5.4, 8.4, -9, 3.6, 2.8)], 'skin'); a.body('body', [(-5.6, 8.4, 10, 3, 2.4), (-6.8, 8.4, 0, 4, 2.8), (-5.4, 8.4, -9, 3.6, 2.8)], 'skin')
    sails(a, (7, 8.4, -6), (21, 10, -8), (36, 8.6, 1), 18, 'rib', 'web', 3, 1.8); [a.box('wing_{s}_tip', [33, 8.4, 1], [2.4, .4, l], 'web', [0, r, 0], (34.4, 8.6, 1), rays=1, t=.4) for r, l in ((40, 13), (64, 10))]
    a.body('head', [(0, 7.6, -8.6, 11, 5), (0, 7.4, -13.6, 9.4, 4)], 'skin', t=.3); eyes(a, 'head', 4.8, 7.6, -14, 1.7); a.horn('head', arc((4.4, 7, -14.6), (.4, .1, -1), (-.5, -.1, -1), 4, 1.8), 2.4, 1, 'rib', both=True); a.body('jaw', [(0, 4.8, -10, 7, 1.8), (0, 4.8, -14.6, 5.6, 1.4)], 'skin'); a.horn('head', arc((2.4, 9.6, -10), (.4, .8, .6), (.2, .3, 1), 4, 1.8), 1.6, .6, 'rib', both=True)
    a.horn('tail', [(0, 7.4, 11), (0, 7.2, 16), (0, 7, 21.4)], 3, 1.8, 'skin'); [a.horn('tail', arc((0, 8.4, 12.6 + i * 3), (0, 1, .6), (0, .3, 1), 2, 1.1), 1, .5, 'rib') for i in range(3)]; a.horn('tail2', arc((0, 7, 21), (0, 0, 1), (0, .4, 1), 5, 2.4), 1.7, .6, 'skin'); a.box('tail2', [-1.1, 8.2, 31], [2.2, 2.2, 2.2], 'void', [45, 45, 0]); [a.horn('tail2', arc((0, 8, 29), (x, .4, 1), (x * .4, .3, 1), 3, 1.8), .9, .4, 'rib') for x in (-1, 1)]
    return a, fly_moves(20, 1.6, 2.6, ['tail', 'tail2'], bob=1, dive=20)

ALL = (bloomwing, scree_hunter, quillwing, cliff_sail, glasswing, amberwing, fen_lantern, mistkite, thundercrest, sky_mantle, wind_chime, veilmote, kiln_tassel, starling_mote, hollow_ray)
