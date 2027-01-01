#!/usr/bin/env python3
"""Bosses of oceans, rivers, beaches and frozen lands: models, textures and moves. See docs/BOSSES.md.

Run: python3 tools/bosses_sea.py [id ...]   (needs Pillow). Built with sculpt.py and boss_kit.py. All art here is original.
One model pixel is one texture pixel is 1/16 block, +y is up, a boss faces -z, +x is its left.
"""
import math
from boss_kit import DATA, Group, shaped, shapeless, write
from bosses_sea_items import icons
from sculpt import R, P, Sculpt, arc, clip, hump, lerp, limbs, ramp, CLAW, IVORY, MOSS, NOSE

S, C, TAU, Z = math.sin, math.cos, math.tau, 'scale'
BASE = {'claw': ('horn', CLAW), 'ivory': ('horn', IVORY), 'nose': ('plate', NOSE), 'moss': ('leaf', MOSS)}
GUM = ('plate', ramp('3a0f1e 66202f 983f4a c46a6c e39c94 f8cdbd'))
ICE = ('horn', ramp('1f5f94 3585bd 58abd9 8accec bce6f8 e4f8ff ffffff'))

def soft(x): x = max(0, min(1, x)); return x * x * (3 - 2 * x)
def ease(t, a, b): return soft((t - a) / (b - a))
def hold(t, a, b, c, d):
    """Rises from a to b, stays, falls from c to d."""
    return ease(t, a, b) * (1 - ease(t, c, d))
def act(length, tracks, step=.05): return clip(length, False, tracks, step)
def shard(a, b, p, d, l, w, mat='ice', t=0, both=False):
    """One spike of ice: a thick foot, a shoulder and a point."""
    n = math.hypot(*d); q = lambda k: [p[i] + d[i] / n * l * k for i in range(3)]
    a.bar(b, q(0), q(.72), w, w, mat, .1, both=both, t=t); a.bar(b, q(0), q(.8), w * .74, w * 1.2, mat, 0, both=both, t=t + .5); a.bar(b, q(.7), q(1), w * .55, w * .55, mat, 0, both=both, t=t + 1.2)
def ring(n, r, y, off=0, cx=0, cz=0): return [(cx + r * S(off + i * TAU / n), y, cz - r * C(off + i * TAU / n)) for i in range(n)]
def disc(a, b, y, h, w, mat, cz=0, **info):
    """A round slab: four crossed boxes, each a hair taller so the tops do not flicker."""
    for k in range(4): d = w * .414; e = k * .05; a.box(b, [-w / 2, y - e, cz - d / 2], [w, h + 2 * e, d], mat, [0, 45 * k, 0], [0, y, cz], **info)

# ---------------------------------------------------------------- Gulpepper: a catfish that is mostly mouth
def gulpepper():
    a = Sculpt({**BASE, 'skin': ('scale', ramp('1a2018 2b3524 414f33 5d6f45 7d8f5a a0ad77 c5cc9c')), 'pale': ('plate', ramp('6d5a3a 947d52 b9a272 d8c698 eedfba fbf3da')), 'spot': ('scale', ramp('0f1410 1a211a 283226 3a4634 505d46')),
                'gum': GUM, 'lip': ('plate', ramp('3d3526 5f5238 86754e ac996a cfbd8d eadcb2')), 'fin': ('web', ramp('3a3a20 5a5a30 7f7d45 a5a062 c9c38c e6e1b8')), 'ray': ('horn', ramp('2f2c1a 4e4a2c 767044 9e965f c6bd86 e6dfb4')),
                'wood': ('bark', ramp('24160e 3e2717 5c3c24 7d5635 9f744a c09765')), 'rope': ('horn', ramp('5a4426 7f6338 a5864f c8aa70 e5cd9a')), 'steel': ('horn', ramp('2c3238 4e5860 7c8890 aab5bb d5dde0 ffffff')), 'red': ('plate', ramp('5a1010 8e1c1a c0332a e45c48 f99a80')),
                'lamp': ('glow', ramp('b06410 e0921c ffc040 ffe080 fff6c8')), 'throat': ('plate', ramp('12040a 1e0810 2e0d18 421522 5a2030')), 'eye': ('eye', ramp('120d04 7a5c10 dcb22c fbe26a fffac4'))})
    a.bone('root'); a.bone('body', 'root', (0, 17, 0)); a.bone('belly', 'body', (0, 12, 2)); a.bone('seg1', 'body', (0, 17, 17)); a.bone('seg2', 'seg1', (0, 17, 30)); a.bone('tail', 'seg2', (0, 17, 42))
    a.bone('head', 'body', (0, 17, -11)); a.bone('jaw', 'head', (0, 12, -12)); a.bone('whisker_{s}', 'head', (14, 15, -34)); a.bone('whisker_{s}_low', 'whisker_{s}', (28, 13, -40)); a.bone('fin_{s}', 'body', (13, 10, -6)); a.bone('hook', 'head', (-13, 15, -35))
    a.body('body', [(0, 18, -14, 31, 25), (0, 19, -2, 33, 29), (0, 18.6, 10, 28, 26), (0, 18, 18, 22, 21)], 'skin'); a.body('seg1', [(0, 18, 17, 21, 20), (0, 17.6, 31, 14, 15)], 'skin'); a.body('seg2', [(0, 17.6, 30, 13.4, 14), (0, 17.6, 43, 7, 10)], 'skin')
    a.body('belly', [(0, 9, -13, 25, 14), (0, 8, 0, 28, 15), (0, 9.4, 12, 22, 13)], 'pale', t=-.3)
    for x, y, z, w, l in ((15.4, 20, -8, 7, 8), (16, 17, 3, 5, 6), (13, 25, 4, 6, 7), (11, 20, 20, 5, 7), (14.6, 24, -4, 4, 4), (7.4, 20, 33, 4, 6)): a.box('seg2' if z > 30 else 'seg1' if z > 17 else 'body', [x - 1.4, y, z], [1.8, w, l], 'spot', [0, 0, -12 if y > 22 else 0], both=True)
    # The head is nearly all mouth: a wide flat roof, thick lips, a dark throat behind.
    a.body('head', [(0, 20, -12, 32, 19), (0, 20.4, -24, 36, 15), (0, 18.4, -35, 32, 9)], 'skin', t=.2); a.box('head', [-16, 13.4, -38], [32, 4.6, 7], 'lip', [6, 0, 0]); a.bar('head', (15.4, 15.6, -35), (14.6, 14.4, -14), 4, 4.6, 'lip', .6, both=True); a.box('head', [-14, 13, -33], [28, 1.6, 22], 'gum'); a.box('head', [-13, 5, -13.4], [26, 15, 1.6], 'throat')
    for i in range(9): x = -13 + i * 3.25; a.horn('head', [(x, 13.6, -35.4), (x, 11.4 - (i % 2) * .8, -35.8)], 1.5, .8, 'ivory')
    a.box('head', [14.2, 21.6, -30], [5, 6, 7], 'skin', [0, -14, 14], both=True, t=.6); a.box('head', [17, 22.6, -29.8], [3.4, 4.2, 4.8], 'eye', [0, -14, 14], both=True); a.box('head', [14.4, 27, -30.6], [5.6, 1.8, 8], 'skin', [10, -14, -8], both=True, t=1.2); a.box('head', [3.6, 21.6, -38.4], [2.4, 2.2, 2.4], 'spot', both=True)
    a.body('jaw', [(0, 8, -11, 31, 11), (0, 7, -24, 35, 9), (0, 7.4, -35, 31, 6)], 'skin', t=-.3); a.body('jaw', [(0, 4.6, -12, 25, 8), (0, 3.8, -25, 28, 6), (0, 5.4, -35, 23, 4)], 'pale', t=-.3); a.box('jaw', [-16, 7.6, -38.6], [32, 4.4, 6.6], 'lip', [-6, 0, 0], t=-.3); a.bar('jaw', (15.4, 10.6, -35), (14.8, 11.6, -14), 4, 4, 'lip', .6, both=True, t=-.3)
    a.box('jaw', [-14, 10.6, -33], [28, 1.4, 21], 'gum', t=-.6); a.bar('jaw', (0, 13, -14), (0, 12.6, -30), 13, 2.6, 'gum', t=.9)
    for i in range(10): x = -14 + i * 3.1; a.horn('jaw', [(x, 11.4, -35.8), (x, 13.4 + (i % 2) * .8, -36.2)], 1.5, .8, 'ivory')
    a.horn('whisker_{s}', arc((15, 16, -35), (1, .3, -.5), (1, -.5, -.3), 5, 3.1), 2.8, 1.9, 'lip'); a.horn('whisker_{s}_low', arc((28.3, 14.6, -41), (1, -.5, -.1), (.4, -1, .5), 6, 3), 1.9, .8, 'lip')
    for x, z in ((4, -36), (9, -34)): a.horn('jaw', arc((x, 4, z), (.2, -1, -.3), (.2, -.8, .6), 4, 1.8), 1.5, .6, 'lip', both=True)
    # Strong front fins: it hauls itself over land on them.
    for g, l in ((-30, 15), (-6, 18), (18, 17), (42, 13)): r = math.radians(g); tip = (13 + l * C(r), .8, -4 + l * S(r)); a.horn('fin_{s}', [(13, 9, -5), lerp((13, 8, -5), tip, .55), tip], 3, 1.4, 'ray'); a.box('fin_{s}', [13, 3, -5], [l * .92, .5, 6], 'fin', [0, -g, -26], (13, 9, -5), rays=2)
    for i, (h, z) in enumerate(((13, -6), (16, -1), (14, 4), (10, 9), (6, 14))): a.horn('body', arc((0, 30.6, z), (0, 1, .3), (0, .7, .9), 4, h / 4), 2, .8, 'ray'); a.box('body', [-.3, 30, z], [.6, h * .82, 5.4], 'fin', [-22, 0, 0], (0, 31, z), rays=1)
    for g, l in ((62, 15), (36, 18), (12, 15), (-12, 15), (-36, 18), (-62, 15)): r = math.radians(g); d = (0, S(r), C(r)); a.horn('tail', arc((0, 17.6, 42), d, d, 4, l / 4), 2, .8, 'ray'); a.box('tail', [-.3, 15, 44], [.6, 6, l * .8], 'fin', [-g, 0, 0], (0, 17.6, 42), rays=2)
    # What the river left on it: half a rowing boat with a lantern, weed, and every hook that ever lost.
    a.box('body', [-16, 31, -9], [9, 1.8, 20], 'wood', [0, 12, 24], t=.3); a.box('body', [-18.6, 27.6, -8], [1.8, 6, 18], 'wood', [0, 12, 30]); a.box('body', [-12, 32.6, -2], [3, 1.6, 9], 'wood', [0, 50, 24], t=.8)
    a.bar('body', (-9, 33, 8), (-9, 46, 10), 1.8, 1.8, 'wood'); a.bar('body', (-9, 45.4, 10), (-9, 45.4, 4), 1.4, 1.4, 'wood'); a.box('body', [-10.8, 38.4, 2.4], [3.6, 4.6, 3.6], 'lamp'); a.box('body', [-11.4, 42.8, 1.8], [4.8, 1.2, 4.8], 'steel'); a.box('body', [-11.4, 37.4, 1.8], [4.8, 1.2, 4.8], 'steel')
    for p, s in (((3, 30.4, -11), (9, 3, 8)), ((6, 29.4, 6), (8, 3, 8)), ((-6, 27.6, 14), (8, 2.6, 6))): a.leaves('body', list(p), list(s), 'moss', t=.3)
    a.fringe('body', 15.6, 22, -12, 8, 8, 'moss', 8, t=-.3); a.fringe('jaw', 14, 6, -32, -14, 6, 'moss', 6, t=-.3)
    for x, y, z, m in ((-13, 14.6, -38.8, 'red'), (6, 14.4, -39, 'steel'), (12, 13.8, -38.6, 'rope')): a.horn('head', arc((x, y, z), (0, -.2, -1), (0, 1, .2), 5, 1.2), .9, .6, 'steel'); a.box('head', [x - 1.2, y - 5.4, z - 1.6], [2.4, 4, 2.4], m, [10, 20, 0]); a.box('head', [x - .3, y - 1.8, z - .8], [.6, 2, .6], 'steel')
    u = TAU / 3.2; w = TAU / 1.1; chain = ('seg1', 'seg2', 'tail')
    def alive(k=1.): return {('whisker_{s}', R): lambda t: (0, 8 * S(u * t), 6 * S(u * t + 1)), ('whisker_{s}_low', R): lambda t: (0, 12 * S(u * t - .8), 10 * S(u * t)), **{(b, R): (lambda i: lambda t: (0, k * (4 + 3 * i) * S(u * t * 1. - i * .8), 0))(i) for i, b in enumerate(chain)}, ('fin_{s}', R): lambda t: (0, 5 * S(u * t), 4 * S(u * t + .6))}
    M = {'idle': clip(3.2, True, {**alive(), ('jaw', R): lambda t: (5 + 4 * S(u * t), 0, 0), ('belly', Z): lambda t: (1 + .02 * S(u * t), 1 + .04 * S(u * t), 1), ('body', P): lambda t: (0, .6 * S(u * t), 0)}, .16)}
    M['walk'] = clip(1.1, True, {('body', R): lambda t: (1.5 * S(2 * w * t), 6 * S(w * t), 4 * S(w * t)), ('body', P): lambda t: (0, 1 + S(2 * w * t), 0), ('head', R): lambda t: (0, -6 * S(w * t + .4), 0), ('jaw', R): lambda t: (7 + 4 * S(2 * w * t), 0, 0), ('fin_{s}', R): lambda t: (0, 34 * S(w * t), 14 * max(0, C(w * t))),
        ('whisker_{s}', R): lambda t: (0, 14 + 10 * S(w * t), 8 * S(2 * w * t)), ('whisker_{s}_low', R): lambda t: (0, 16 + 12 * S(w * t - 1), 0), **{(b, R): (lambda i: lambda t: (0, (10 + 7 * i) * S(w * t - .9 * i - .6), 0))(i) for i, b in enumerate(chain)}}, .11)
    M['slap'] = act(1.3, {**alive(.3), ('body', R): lambda t: (0, 40 * hold(t, 0, .4, .5, .65) - 150 * hump(t, .5, .75, 1.3), 0), ('seg1', R): lambda t: (0, -24 * hold(t, .1, .45, .5, .65) + 30 * hump(t, .5, .72, 1.2), 0), ('seg2', R): lambda t: (0, -24 * hold(t, .1, .45, .5, .7) + 34 * hump(t, .55, .76, 1.2), 0), ('tail', R): lambda t: (0, -20 * hold(t, .1, .45, .5, .7) + 30 * hump(t, .58, .8, 1.2), 0), ('body', P): lambda t: (0, 3 * hump(t, .45, .7, 1.2), 0)})
    gape = lambda t, a_, b, c, d: hold(t, a_, b, c, d)
    M['inhale'] = act(3., {**alive(.3), ('head', R): lambda t: (-30 * gape(t, .2, .7, 2.5, 2.8), 2 * S(t * 30) * gape(t, .6, .8, 2.4, 2.6), 0), ('jaw', R): lambda t: (62 * gape(t, .2, .7, 2.5, 2.75) + 2 * S(t * 26) * gape(t, .6, .8, 2.4, 2.6), 0, 0), ('body', R): lambda t: (-4 * gape(t, .2, .7, 2.5, 2.8), 0, 0), ('belly', Z): lambda t: (1 + .16 * ease(t, .6, 2.4) * (1 - ease(t, 2.6, 3)),) * 2 + (1,), ('whisker_{s}', R): lambda t: (0, -22 * gape(t, .3, .8, 2.4, 2.7) + 6 * S(t * 20) * gape(t, .5, .8, 2.3, 2.6), 0), ('fin_{s}', R): lambda t: (0, -20 * gape(t, .2, .6, 2.5, 2.9), 0)})
    M['gulp'] = act(.9, {**alive(.2), ('body', P): lambda t: (0, 3 * hump(t, 0, .2, .5), -12 * hump(t, .08, .28, .8)), ('head', R): lambda t: (-38 * hold(t, 0, .18, .26, .38) + 8 * hump(t, .3, .45, .8), 0, 0), ('jaw', R): lambda t: (66 * hold(t, 0, .18, .26, .36), 0, 0), ('belly', Z): lambda t: (1 + .2 * hump(t, .35, .55, .9),) * 3})
    full = lambda t: 1.22 + .05 * S(t * 11)
    M['full'] = clip(2.285, True, {**alive(.5), ('belly', Z): lambda t: (full(t), full(t) + .05, 1.1), ('belly', P): lambda t: (1.6 * S(t * 11 + 1), 0, 0), ('jaw', R): lambda t: (1 + S(t * 11), 0, 0), ('head', R): lambda t: (-3 + 2 * S(t * 5.5), 0, 3 * S(t * 5.5)), ('body', R): lambda t: (0, 0, 3 * S(t * 5.5))}, .1)
    M['spit'] = act(1., {**alive(.2), ('head', R): lambda t: (14 * hold(t, 0, .25, .3, .42) - 26 * hump(t, .32, .5, 1), 0, 0), ('jaw', R): lambda t: (56 * hump(t, .32, .5, .95), 0, 0), ('belly', Z): lambda t: (1.22 - .34 * ease(t, .2, .5) + .12 * ease(t, .6, 1),) * 2 + (1,), ('body', P): lambda t: (0, 0, 5 * hold(t, 0, .25, .3, .4) - 7 * hump(t, .32, .48, 1))})
    sick = lambda t: hold(t, .1, .4, 3.5, 4)
    M['stunned'] = act(4., {('body', R): lambda t: (0, 4 * S(t * 7) * sick(t), (172 + 5 * S(t * 7)) * ease(t, .1, .55) * (1 - ease(t, 3.5, 3.95))), ('body', P): lambda t: (0, 12 * hump(t, 0, .3, .6) - 2 * sick(t) + 12 * hump(t, 3.4, 3.7, 4), 0), ('jaw', R): lambda t: ((24 + 8 * S(t * 7)) * sick(t), 0, 0), ('belly', Z): lambda t: (1 + .1 * abs(S(t * 7)) * sick(t),) * 3, ('fin_{s}', R): lambda t: (0, 20 * S(t * 9) * sick(t), 12 * sick(t)), **{(b, R): (lambda i: lambda t: (0, 14 * S(t * 7 - i) * sick(t), 0))(i) for i, b in enumerate(chain)}, ('whisker_{s}', R): lambda t: (0, 20 * S(t * 7) * sick(t), 0)})
    M['arrive'] = act(2., {**alive(.6), ('root', P): lambda t: (0, -46 + 70 * ease(t, 0, .7) - 24 * ease(t, .7, 1.1), 10 - 10 * ease(t, 0, 1)), ('root', R): lambda t: (-46 * hold(t, 0, .1, .5, 1.05), 0, 0), ('jaw', R): lambda t: (54 * hold(t, .1, .4, .8, 1.1) + 20 * hump(t, 1.2, 1.5, 1.9), 0, 0), ('head', R): lambda t: (-20 * hold(t, .1, .4, .8, 1.1), 0, 0)})
    M['death'] = act(3., {('body', R): lambda t: (0, 0, 176 * ease(t, .2, 1.)), ('body', P): lambda t: (0, 16 * hump(t, .1, .5, 1.1) - 3 * ease(t, .8, 1.1), 0), ('jaw', R): lambda t: (46 * ease(t, .9, 1.5), 0, 0), ('belly', Z): lambda t: (1 - .2 * ease(t, 1., 2.4),) * 3, **{(b, R): (lambda i: lambda t: (0, 22 * S(t * 9 - i) * (1 - ease(t, 1, 2.2)), 0))(i) for i, b in enumerate(chain)}, ('fin_{s}', R): lambda t: (0, 0, 30 * ease(t, 1, 1.6))})
    return a, M

# ---------------------------------------------------------------- Voltaire: a storm that learned to drift
def voltaire():
    a = Sculpt({'dome': ('plate', ramp('2a1458 45208a 6634b8 8d55dc b382f2 d6b4ff f3e6ff')), 'deep': ('plate', ramp('140a38 22125a 361d80 4e2ea6 6c48c6 9270e0')), 'rim': ('plate', ramp('a83c8a d05ca6 ec86c0 faaed4 ffd4e8 fff2f8')), 'frill': ('web', ramp('5a2a9c 8848c4 b46ce0 d898f4 f2c6ff ffeaff')),
                'volt': ('glow', ramp('18a0e0 3cc8ff 84e8ff c8f8ff ffffff')), 'core': ('glow', ramp('e0a020 ffc83c ffe680 fff6c4 ffffff')), 'thread': ('horn', ramp('5a3aa8 7c58cc a482e8 c8acf8 e8d8ff ffffff')), 'eye': ('glow', ramp('ffd84c ffec94 fffbd8 ffffff')), 'dark': ('plate', ramp('0c0624 160c3a 241452 341f6c'))})
    a.bone('root'); a.bone('bell', 'root', (0, 44, 0)); a.bone('skirt', 'bell', (0, 46, 0)); a.bone('core', 'bell', (0, 52, 0)); a.bone('crown', 'bell', (0, 70, 0))
    # The bell: stacked round slabs, each a little smaller, with bright veins running down.
    for y, h, w, m, t in ((44, 5, 50, 'dome', -.4), (49, 6, 54, 'dome', 0), (55, 6, 51, 'dome', .3), (61, 5, 44, 'dome', .6), (66, 4, 34, 'dome', .9), (70, 3, 22, 'dome', 1.3)): disc(a, 'bell', y, h, w, m, t=t)
    disc(a, 'bell', 41.6, 3, 42, 'deep', t=-.5); disc(a, 'skirt', 43.4, 2.2, 56, 'rim')
    for i in range(8):
        g = math.degrees(i * TAU / 8 + .39); pts = ((27.3, 49), (25.9, 55.4), (22.5, 61.4), (17.5, 66.4), (11, 70.6), (5, 73.2)); q = [(r * S(math.radians(g)), y, -r * C(math.radians(g))) for r, y in pts]
        for p, n in zip(q, q[1:]): a.bar('bell', p, n, 1.6, 1.6, 'volt', .4)
        for r, y, s in ((26.8, 52, 3.4), (21, 64, 2.8)): g2 = math.radians(g + 22.5); a.box('bell', [r * S(g2) - s / 2, y - s / 2, -r * C(g2) - s / 2], [s, s, s], 'rim', [0, math.degrees(g2), 45], t=1)
    # A face in the front of the bell: two slow bright eyes under heavy lids.
    for m in (1, -1): a.box('bell', [7 * m - 3.6, 50, -27.4], [7.2, 5.6, 3], 'dark', [0, 15 * m, 0]); a.box('bell', [7 * m - 2.4, 50.6, -28.2], [4.8, 3.8, 2], 'eye', [0, 15 * m, 0]); a.box('bell', [7 * m - 4.4, 54.4, -28.6], [8.8, 2.2, 4], 'dome', [0, 15 * m, -10 * m], t=1)
    for i in range(3): g = i * TAU / 3; a.horn('crown', arc((2.4 * S(g), 72, -2.4 * C(g)), (S(g) * .5, 1, -C(g) * .5), (S(g), .5, -C(g)), 5, 2.4), 2.4, .9, 'volt')
    a.box('core', [-6, 34, -6], [12, 12, 12], 'core', [0, 45, 0]); a.box('core', [-5, 32.6, -5], [10, 15, 10], 'core', [0, 10, 0]); a.box('core', [-7.6, 37, -7.6], [15.2, 6, 15.2], 'core', [0, 22, 0], t=-.6)
    for i in range(16):
        g = i * 22.5; r = math.radians(g); a.box('skirt', [-5.6, 37.4 - (i % 2) * 1.6, -28.3], [11.2, 7 + (i % 2) * 1.6, .5], 'frill', [8, g, 0], [0, 44, 0], rays=3)
    # Four frilled arms in the middle, eight long threads round the rim.
    for i, (x, _, z) in enumerate(ring(4, 9, 0, .785)):
        a.bone(f'arm{i}', 'bell', (x, 42, z)); a.bone(f'arm{i}_low', f'arm{i}', (x * 1.1, 26, z * 1.1)); g = -(45 + 90 * i)
        for b, y0, l, w in ((f'arm{i}', 26, 17, 7), (f'arm{i}_low', 8, 19, 5)):
            a.box(b, [x - 1.4, y0, z - 1.4], [2.8, l, 2.8], 'rim', [0, g, 0]); a.box(b, [x - w, y0 - 1, z - .25], [2 * w, l + 1, .5], 'frill', [0, g, 0], rays=3); a.box(b, [x - w * .8, y0, z - .25], [1.6 * w, l, .5], 'frill', [0, g + 90, 0], rays=3, t=.6)
    for i, (x, _, z) in enumerate(ring(8, 24, 0, .39)):
        k = i % 2; n = f'thread{i}'; a.bone(n, 'bell', (x, 44, z)); a.bone(n + '_low', n, (x * 1.03, 27 - 3 * k, z * 1.03)); a.horn(n, [(x, 45, z), (x * 1.05, 36, z * 1.05), (x * 1.03, 27 - 3 * k, z * 1.03)], 3, 2.3, 'thread'); a.horn(n + '_low', [(x * 1.03, 27.3 - 3 * k, z * 1.03), (x * .99, 17 - 3 * k, z * .99), (x * 1.03, 8 - 2 * k, z * 1.03)], 2.1, 1.2, 'thread')
        for y in (33, 21): a.box(n if y > 27 else n + '_low', [x * 1.04 - 1.9, y, z * 1.04 - 1.9], [3.8, 3.8, 3.8], 'volt', [0, 45, 0])
        a.box(n + '_low', [x * 1.03 - 2.2, 4.4 - 2 * k, z * 1.03 - 2.2], [4.4, 4.4, 4.4], 'volt', [45, 0, 45])
    def sway(w, k): return {**{(f'thread{i}', R): (lambda i: lambda t: (k * S(w * t + i * .8), 0, k * C(w * t + i * .8)))(i) for i in range(8)}, **{(f'thread{i}_low', R): (lambda i: lambda t: (k * 1.5 * S(w * t + i * .8 - .9), 0, k * 1.5 * C(w * t + i * .8 - .9)))(i) for i in range(8)},
        **{(f'arm{i}', R): (lambda i: lambda t: (k * .8 * S(w * t + i * 1.6), 0, k * .8 * C(w * t + i)))(i) for i in range(4)}, **{(f'arm{i}_low', R): (lambda i: lambda t: (k * 1.3 * S(w * t + i * 1.6 - .8), 0, k * 1.3 * C(w * t + i - .8)))(i) for i in range(4)}}
    def beat(f): return {('bell', Z): lambda t: (1 - .07 * f(t), 1 + .07 * f(t), 1 - .07 * f(t)), ('core', Z): lambda t: (1 + .12 * f(t),) * 3}
    def flare(f, k): return {**{(f'thread{i}', R): (lambda x, z: lambda t: (z * k * f(t), 0, -x * k * f(t)))(S(.39 + i * TAU / 8), -C(.39 + i * TAU / 8)) for i in range(8)}}
    u, w = TAU / 3.6, TAU / 2.; M = {}
    M['idle'] = clip(3.6, True, {**sway(u, 6), **beat(lambda t: S(u * t)), ('bell', P): lambda t: (0, 2.4 * S(u * t - .6), 0)}, .18); M['walk'] = clip(2., True, {**sway(w, 9), **beat(lambda t: S(w * t) * 1.5), ('bell', R): lambda t: (10 + 3 * S(w * t), 0, 0), ('bell', P): lambda t: (0, 2.6 * S(w * t - .8), 0)}, .125)
    M['lash'] = act(1.2, {**sway(w, 3), **beat(lambda t: hump(t, 0, .4, .7)), ('bell', R): lambda t: (-16 * hold(t, 0, .35, .45, .6) + 22 * hump(t, .45, .65, 1.2), 0, 0), **{(f'thread{i}', R): (lambda i: lambda t: (-(74 if i in (0, 7) else 40) * hump(t, .1, .58, 1.1), 0, 0))(i) for i in (6, 7, 0, 1)}})
    M['charge'] = act(3., {**sway(TAU / .5, 3), **flare(lambda t: hold(t, .2, 1.8, 2.3, 2.6), 46), ('bell', P): lambda t: (0, 12 * ease(t, .1, 1.8) * (1 - ease(t, 2.1, 2.3)) - 4 * hump(t, 2.15, 2.4, 3), 0), ('bell', Z): lambda t: (1 + .14 * ease(t, .2, 2) * (1 - ease(t, 2.1, 2.25)) - .1 * hump(t, 2.15, 2.35, 2.9),) * 3, ('core', Z): lambda t: (1 + .5 * ease(t, .2, 2) * (1 - ease(t, 2.15, 2.4)),) * 3, ('bell', R): lambda t: (0, 200 * ease(t, .4, 2.3), 0)})
    M['shed'] = act(1.4, {**sway(w, 6), ('bell', P): lambda t: (0, -8 * hump(t, 0, .4, .7) + 7 * hump(t, .5, .8, 1.4), 0), ('bell', Z): lambda t: (1 + .16 * hump(t, 0, .4, .6) - .1 * hump(t, .5, .7, 1.3), 1 - .2 * hump(t, 0, .4, .6) + .14 * hump(t, .5, .7, 1.3), 1 + .16 * hump(t, 0, .4, .6) - .1 * hump(t, .5, .7, 1.3)), ('skirt', Z): lambda t: (1 + .2 * hump(t, .2, .6, 1.2), 1, 1 + .2 * hump(t, .2, .6, 1.2))})
    M['bolt'] = act(1.1, {**sway(w, 4), ('crown', Z): lambda t: (1 + .9 * hold(t, 0, .5, .6, .8),) * 3, ('bell', R): lambda t: (16 * hold(t, .1, .5, .7, 1.1), 0, 0), ('core', Z): lambda t: (1 + .3 * hold(t, 0, .5, .6, .8),) * 3})
    lim = lambda t: hold(t, 0, .5, 4.4, 5)
    M['stunned'] = act(5., {**sway(TAU / 1.6, 3), ('bell', P): lambda t: (0, -30 * lim(t) + 2 * S(t * 4) * lim(t), 0), ('bell', Z): lambda t: (1 + (.12 + .02 * S(t * 4)) * lim(t), 1 - (.22 + .03 * S(t * 4)) * lim(t), 1 + (.12 + .02 * S(t * 4)) * lim(t)), ('bell', R): lambda t: (4 * S(t * 3) * lim(t), 0, 14 * lim(t)), **flare(lim, 82), **{(f'arm{i}', Z): (lambda t: (1, 1 - .6 * lim(t), 1)) for i in range(4)}})
    M['arrive'] = act(2., {**sway(w, 8), ('root', P): lambda t: (0, -84 * (1 - ease(t, 0, 1.3)), 0), ('bell', R): lambda t: (0, 180 * (1 - ease(t, 0, 1.6)), 0), ('core', Z): lambda t: (1 + .6 * hump(t, 1.5, 1.9, 2.5),) * 3})
    M['death'] = act(3., {**sway(w, 5), ('bell', P): lambda t: (0, 8 * hump(t, 0, .4, .9) - 40 * ease(t, .6, 2), 0), ('bell', Z): lambda t: (1 + .3 * ease(t, .8, 2), 1 - .72 * ease(t, .8, 2.2), 1 + .3 * ease(t, .8, 2)), ('bell', R): lambda t: (0, 0, 12 * ease(t, .4, 1.6)), ('core', Z): lambda t: (max(.02, 1 + .6 * hump(t, 0, .4, .8) - ease(t, .8, 1.4)),) * 3, **{(f'{n}', Z): (lambda t: (1, 1 - .8 * ease(t, .8, 2), 1)) for n in ['arm%d' % i for i in range(4)] + ['thread%d' % i for i in range(8)]}})
    return a, M

def jellypad():
    """A piece Voltaire sheds: you can stand on it, and it throws you up."""
    a = Sculpt({'dome': ('plate', ramp('6634b8 8d55dc b382f2 d6b4ff f3e6ff ffffff')), 'rim': ('plate', ramp('a83c8a d05ca6 ec86c0 faaed4 ffd4e8 fff2f8')), 'volt': ('glow', ramp('18a0e0 3cc8ff 84e8ff c8f8ff ffffff')), 'frill': ('web', ramp('5a2a9c 8848c4 b46ce0 d898f4 f2c6ff ffeaff'))})
    a.bone('root'); a.bone('pad', 'root', (0, 0, 0)); disc(a, 'pad', 0, 3, 40, 'rim'); disc(a, 'pad', 2.6, 3, 37, 'dome', t=.2); disc(a, 'pad', 5.4, 2, 27, 'dome', t=1)
    for x, y, z in ring(6, 9, 6.4): a.box('pad', [x - 2, y, z - 2], [4, 1.4, 4], 'volt', [0, 30, 0])
    for i in range(12): a.box('pad', [-5, -4.6 - (i % 2), -20], [10, 5.6 + (i % 2), .5], 'frill', [10, i * 30, 0], [0, 1, 0], rays=3)
    u = TAU / 2.4; return a, {'idle': clip(2.4, True, {('pad', P): lambda t: (0, .8 * S(u * t), 0), ('pad', Z): lambda t: (1 + .02 * S(u * t), 1 - .05 * S(u * t), 1 + .02 * S(u * t))}, .2), 'bounce': act(.6, {('pad', Z): lambda t: (1 + .2 * hump(t, 0, .1, .25) - .1 * hump(t, .15, .3, .6), 1 - .6 * hump(t, 0, .1, .25) + .5 * hump(t, .15, .3, .6), 1 + .2 * hump(t, 0, .1, .25) - .1 * hump(t, .15, .3, .6))})}

# ---------------------------------------------------------------- Southpaw: a mantis shrimp who boxes
def southpaw():
    a = Sculpt({**BASE, 'shell': ('plate', ramp('0c2f2c 145048 1f7564 349c7c 5cc294 94e2b0 d0f8d4')), 'blue': ('plate', ramp('0e1c52 183484 2454b4 3c80dc 6cb0f4 acdcff e4f6ff')), 'hot': ('plate', ramp('5a1408 922410 cc3e18 f0662c fc9850 ffcc8c fff0cc')), 'glove': ('plate', ramp('4a0814 7c0e1e b41a2c dc3440 f4686a ffa8a0 ffe0d8')),
                'belly': ('plate', ramp('8a5430 b47c48 d8a468 f0c890 fce4bc fff8e4')), 'fan': ('web', ramp('3a1478 6424ac 9440d0 c46ce8 e8a4f8 fcdcff')), 'limb': ('plate', ramp('6a3c10 9c6018 cc8c28 ecb648 fcd880 fff4c0')), 'eye': ('eye', ramp('1a0626 6a1c9c d050f0 f8a0ff fff0ff')), 'tape': ('plate', ramp('7c7464 a8a08c ccc6b2 e6e2d2 f6f4ea ffffff')), 'glow': ('glow', ramp('1a90c8 34c0ec 78e4ff c4f8ff ffffff')), 'gold': ('horn', ramp('5a3a0c 8e6014 c89024 f0c044 fee488 fffbe0'))})
    a.bone('root'); a.bone('body', 'root', (0, 15, 6)); a.bone('chest', 'body', (0, 20, 2)); a.bone('head', 'chest', (0, 42, -6)); a.bone('eye_{s}', 'head', (5, 49, -9)); a.bone('feeler_{s}', 'head', (3, 47, -11))
    for i, (y, z) in enumerate(((13, 16), (11, 27), (9, 38))): a.bone(f'seg{i + 1}', 'body' if i == 0 else f'seg{i}', (0, y, z))
    a.bone('fan', 'seg3', (0, 8, 46)); a.bone('arm_{s}', 'chest', (11, 36, -5)); a.bone('arm_{s}_low', 'arm_{s}', (18, 25, -10)); a.bone('glove_{s}', 'arm_{s}_low', (16, 30, -24))
    # Upright chest on a low body, plates lapping down the back.
    a.body('chest', [(0, 17, 4, 19, 15), (0, 28, -1, 21, 16), (0, 38, -5, 19, 15)], 'shell'); a.box('chest', [-7, 17, -10.4], [14, 23, 4], 'belly', [10, 0, 0], [0, 28, -8])
    for i in range(4): a.box('chest', [-6, 18.6 + i * 5.4, -11.6 + i * -.3], [12, 4.4, 3.4], 'belly', [10 + 3 * i, 0, 0], t=.3 + .2 * i)
    for i, (y, z, w) in enumerate(((19, 11.4, 20), (26, 8.6, 23), (33, 5, 23), (39.4, 1.4, 20))): a.box('chest', [-w / 2, y, z - 4], [w, 8, 5], 'shell' if i % 2 else 'blue', [-24, 0, 0], t=.3); a.box('chest', [-w / 2 - .6, y - .6, z - 2.6], [w + 1.2, 2, 4.4], 'hot', [-24, 0, 0], t=.2)
    a.body('body', [(0, 15, -1, 18, 13), (0, 14, 17, 19, 13)], 'shell')
    for i in range(3):
        b = f'seg{i + 1}'; (y0, z0), (y1, z1) = ((13.4, 16), (11.6, 27), (10, 38), (8.6, 47))[i:i + 2]; w = 19 - i * 1.6; a.body(b, [(0, y0, z0, w, 12 - i), (0, y1, z1, w - 1.4, 11 - i)], 'shell', t=.2 * (i % 2)); a.box(b, [-w / 2 - .8, y0 + 3.6 - i * .6, z0], [w + 1.6, 3.4, 9], 'blue' if i % 2 else 'shell', [7, 0, 0], t=.6); a.box(b, [-w / 2 - 1, y0 + 2.6 - i * .6, z0 + 8], [w + 2, 4.2, 2.4], 'hot', [7, 0, 0], t=.3)
        a.horn(b, arc((w / 2, y0 - 2, z0 + 5), (1, -.6, .4), (.3, -1, .4), 3, 2.6), 3, 1, 'limb', both=True)
        for k in range(2): a.box(b, [w / 2 - .4, y0 + .4 - i * .4, z0 + 2 + 4 * k], [1.4, 1.8, 1.8], 'glow', both=True)
    for g, l, m in ((0, 17, 'hot'), (24, 18, 'fan'), (50, 16, 'fan'), (74, 12, 'fan')):
        for s in ((1, -1) if g else (1,)): a.box('fan', [-4 if g else -5, 7.4, 46], [8 if g else 10, 1.2, l], m, [-10, -g * s, 0], [0, 8, 45], rays=3); a.box('fan', [-4.4 if g else -5.4, 7.1, 45 + l], [8.8 if g else 10.8, 1.8, 2.6], 'blue' if g else 'gold', [-10, -g * s, 0], [0, 8, 45], t=1)
    # Walking legs.
    for i, z in enumerate((0, 7, 14)):
        n = f'leg{i}' + '_{s}'; a.bone(n, 'body', (8, 13, z)); k = (19, 17 - i, z + (i - 1) * 4); f = (25, .4, z + (i - 1) * 9); a.bar(n, (8, 13, z), k, 3.6, 4, 'limb', .6); a.horn(n, [k, lerp(k, f, .5), f], 3, 1.2, 'limb')
    # Head: a short helmet, stalked eyes that look two ways at once, feather feelers.
    a.body('head', [(0, 43, 2, 15, 11), (0, 44, -8, 14, 11), (0, 42, -13, 9, 7)], 'shell', t=.3); a.box('head', [-6, 48, -11], [12, 2.4, 13], 'hot', [8, 0, 0], t=.3); a.box('head', [-4, 50, -7], [8, 2, 8], 'gold', [8, 0, 0]); a.box('head', [-4.6, 38.6, -15], [9.2, 3, 5], 'belly')
    for x in (1.2, 3.6): a.horn('head', arc((x, 39, -14.4), (.1, -1, -.4), (-.2, -1, .5), 3, 1.7), 1.5, .7, 'limb', both=True)
    a.bar('eye_{s}', (5, 48, -9), (8.4, 54, -11), 2.6, 2.6, 'limb', .3); a.box('eye_{s}', [5, 53, -14.6], [7.4, 7, 6.4], 'eye', [0, -12, -14]); a.box('eye_{s}', [4.6, 55.8, -15], [8.2, 1.4, 7.2], 'shell', [0, -12, -14], t=.4); a.box('eye_{s}', [5, 59.6, -14.8], [7.6, 1.4, 6.8], 'hot', [0, -12, -14])
    for d, e in (((.7, 1, -.6), (1, -.2, .6)), ((.3, .6, -1), (.9, .1, -.6))): a.horn('feeler_{s}', arc((3, 46.6, -12), d, e, 7, 3), 1.3, .5, 'hot')
    for m in (1, -1): a.box('head', [7 * m - 1, 44, -13 + 1], [2, 9 if m < 0 else 9, 8], 'fan', [0, 24 * m, 20 * -m], rays=3)
    # The arms: folded like a boxer's guard. The left glove (his left) is the famous one.
    for s, m, k in (('l', 1, 1.34), ('r', -1, 1.)):
        sh, el, wr = (11 * m, 36, -5), (19 * m, 25, -9), (14 * m, 32, -22); a.bone_fix = None
        a.bar(f'arm_{s}', sh, el, 7 * k ** .5, 8 * k ** .5, 'shell', 1.4); a.bar(f'arm_{s}', sh, el, 9 * k ** .5, 5, 'blue', .4, t=.4); a.box(f'arm_{s}', [sh[0] - 5.4, 35, -10], [10.8, 7.4, 10.8], 'hot', [0, 0, -18 * m], t=.4)
        a.bar(f'arm_{s}_low', el, wr, 6.4 * k ** .5, 7 * k ** .5, 'limb', 1.2); a.by[f'arm_{s}_low']['pivot'] = list(el); a.by[f'glove_{s}']['pivot'] = list(wr)
        for q in (.55, .78): c = lerp(el, wr, q); a.bar(f'arm_{s}_low', c, lerp(el, wr, q + .12), 8 * k ** .5, 8.6 * k ** .5, 'tape', .3)
        w = 12.6 * k; x, y, z = wr[0], wr[1] + 2, wr[2] - w * .35
        a.box(f'glove_{s}', [x - w / 2, y - w * .36, z - w * .6], [w, w * .78, w * 1.2], 'glove'); a.box(f'glove_{s}', [x - w * .36, y - w * .5, z - w * .6], [w * .72, w * 1.04, w * 1.2], 'glove', t=.2); a.box(f'glove_{s}', [x - w * .36, y - w * .36, z - w * .74], [w * .72, w * .78, w * 1.48], 'glove', t=.4)
        a.box(f'glove_{s}', [x - w * .3, y - w * .2, z - w * .84], [w * .6, w * .42, w * .2], 'hot', t=1.2); a.box(f'glove_{s}', [x - m * w * .62 - w * .14, y - w * .1, z - w * .3], [w * .28, w * .34, w * .6], 'glove', [0, 12 * m, 0], t=.5)
        if k > 1:
            for q in range(3): a.box(f'glove_{s}', [x - w * .33 + q * w * .24, y - w * .06, z - w * .96], [w * .18, w * .18, w * .16], 'gold', t=1); a.box(f'glove_{s}', [x + w * .44, y - w * .08, z - w * .5 + q * w * .34], [w * .12, w * .18, w * .18], 'glow')
    u = TAU / 1.2; w = TAU / .6; M = {}
    def dance(w, k=1.): return {('chest', R): lambda t: (2 * S(w * t), 5 * k * S(w * t / 1), 3 * k * S(w * t)), ('body', P): lambda t: (2.4 * k * S(w * t), 1.6 * abs(S(w * t)), 0), ('eye_l', R): lambda t: (10 * S(w * t + 1), 0, 9 * S(w * t)), ('eye_r', R): lambda t: (-9 * S(w * t + 2), 0, 9 * C(w * t)), ('feeler_{s}', R): lambda t: (8 * S(w * t), 0, 8 * S(w * t + 1)),
        ('arm_l', R): lambda t: (5 * k * S(w * t + .5), 0, 0), ('arm_r', R): lambda t: (5 * k * S(w * t + 2.2), 0, 0), **{(f'seg{i}', R): (lambda i: lambda t: (4 * S(w * t - i * .7), 3 * k * S(w * t - i), 0))(i) for i in (1, 2, 3)}, ('fan', R): lambda t: (8 * S(w * t - 2), 0, 0)}
    def gait(w, k): return {(f'leg{i}_{s}', R): (lambda i, s: lambda t: (0, (1 if s == 'l' else -1) * k * S(w * t + i * 2.1 + (0 if s == 'l' else math.pi)), (1 if s == 'l' else -1) * k * .7 * max(0, C(w * t + i * 2.1 + (0 if s == 'l' else math.pi)))))(i, s) for i in range(3) for s in 'lr'}
    M['idle'] = clip(1.2, True, {**dance(u), **gait(u, 5)}, .1); M['walk'] = clip(.6, True, {**dance(w, .7), **gait(w, 24)}, .06)
    def punch(s, t0, t1, t2, size=1.): # pull back, then straight out
        m = 1 if s == 'l' else -1; back = lambda t: hold(t, t0, t1 - .06, t1 - .02, t1 + .05); out = lambda t: hump(t, t1 - .02, t1 + .06, t2)
        return {(f'arm_{s}', R): lambda t: (34 * size * back(t) - 46 * out(t), -m * 12 * out(t), 0), (f'arm_{s}_low', R): lambda t: (-20 * back(t) + 40 * out(t), 0, 0), (f'arm_{s}', P): lambda t: (0, 0, 5 * back(t) - 16 * size * out(t)), (f'glove_{s}', P): lambda t: (0, 0, -4 * size * out(t)), (f'glove_{s}', Z): lambda t: (1 + .22 * size * back(t),) * 3}, (lambda t: m * (16 * back(t) - 20 * out(t)) * size)
    def moves(length, *ps, extra=None):
        tr = {**dance(u, .2), **gait(u, 4)}; twist = []
        for p, tw in ps:
            twist.append(tw)
            for k, f in p.items():
                if k in tr and k[0] in done: g = tr[k]; tr[k] = (lambda g, f, c: lambda t: tuple((x + y) if c != Z else max(x, y) for x, y in zip(g(t), f(t))))(g, f, k[1])
                else: tr[k] = f
                done.add(k[0])
        done.clear(); tr['chest', R] = lambda t: (0, sum(f(t) for f in twist), 0); tr.update(extra or {}); return act(length, tr)
    done = set()
    M['jab'] = moves(.9, punch('r', 0, .5, .85)); M['onetwo'] = moves(1.5, punch('r', 0, .5, .8), punch('l', .5, .95, 1.4)); M['combo'] = moves(2.5, punch('r', 0, .5, .8), punch('l', .5, .9, 1.2), punch('r', .95, 1.3, 1.6), punch('l', 1.3, 2., 2.45, 1.35))
    M['haymaker'] = moves(2., punch('l', 0, 1.4, 1.95, 1.7), extra={('root', P): lambda t: (0, 0, -6 * hump(t, 1.35, 1.5, 1.95)), ('body', R): lambda t: (-9 * hold(t, .2, 1.2, 1.36, 1.45) + 8 * hump(t, 1.38, 1.5, 1.95), 0, 0)})
    M['taunt'] = act(1.6, {**dance(u, .3), **gait(u, 4), ('arm_{s}', R): lambda t: (-50 * hold(t, .1, .4, 1.2, 1.5), 0, 46 * hold(t, .1, .4, 1.2, 1.5)), ('arm_{s}_low', R): lambda t: (18 * S(t * 16) * hold(t, .3, .5, 1.1, 1.3), 0, 0), ('head', R): lambda t: (-14 * hold(t, .1, .4, 1.2, 1.5), 0, 8 * S(t * 12) * hold(t, .2, .5, 1.1, 1.4))})
    dz = lambda t: hold(t, .05, .3, 2.6, 3)
    M['stunned'] = act(3., {**gait(u, 6), ('chest', R): lambda t: ((-16 + 8 * S(t * 5)) * dz(t), 0, 12 * C(t * 5) * dz(t)), ('head', R): lambda t: (-12 * dz(t), 0, 16 * S(t * 5) * dz(t)), ('arm_{s}', R): lambda t: ((-34 + 10 * S(t * 5)) * dz(t), 0, 44 * dz(t)), ('arm_{s}_low', R): lambda t: (20 * dz(t), 0, 0), ('eye_{s}', R): lambda t: (22 * S(t * 9) * dz(t), 0, 22 * C(t * 9) * dz(t)), ('body', P): lambda t: (3 * S(t * 5) * dz(t), -2 * dz(t), 4 * dz(t)), ('feeler_{s}', R): lambda t: (30 * dz(t), 0, 14 * S(t * 7) * dz(t))})
    M['arrive'] = act(2., {**dance(u, .3), **gait(u, 6), ('root', P): lambda t: (0, -66 * (1 - ease(t, 0, .8)) + 10 * hump(t, .5, .8, 1.1), 0), ('arm_{s}', R): lambda t: (-80 * hold(t, .9, 1.1, 1.7, 2), 0, 20 * hold(t, .9, 1.1, 1.7, 2)), ('glove_{s}', P): lambda t: (0, 0, -4 * abs(S(t * 14)) * hold(t, 1, 1.1, 1.6, 1.8))})
    M['death'] = act(3., {('root', R): lambda t: (64 * hump(t, .2, .25, .3) * 0, 0, 0), ('chest', R): lambda t: (-30 * hump(t, 0, .3, .7) - 66 * ease(t, .9, 1.5), 0, 10 * S(t * 6) * (1 - ease(t, .8, 1.4))), ('head', R): lambda t: (-26 * ease(t, 1.2, 1.6), 0, 14 * ease(t, 1.2, 1.7)), ('arm_{s}', R): lambda t: (50 * ease(t, .2, .8), 0, 64 * ease(t, .9, 1.5)), ('body', P): lambda t: (0, -8 * ease(t, .9, 1.5), 0), **{(f'leg{i}_{s}', R): (lambda m: lambda t: (0, 0, m * 34 * ease(t, .9, 1.5)))(1 if s == 'l' else -1) for i in range(3) for s in 'lr'}, ('eye_{s}', R): lambda t: (50 * ease(t, 1.4, 2), 0, 20 * ease(t, 1.4, 2))})
    return a, M

# ---------------------------------------------------------------- Brrtha: a shaggy ox in armour of ice
def brrtha():
    a = Sculpt({**BASE, 'fur': ('fur', ramp('1c1a2c 2e2c46 454566 62678a 868fae acb9d0 d6e2ee')), 'pale': ('fur', ramp('6a7c9c 8ca0bc b0c4d8 d0e0ec eaf4fa ffffff')), 'skin': ('plate', ramp('20202e 34364a 50546c 727a94 9aa4ba')), 'horn': ('horn', ramp('2a2430 4a4250 766c76 a69c9c d4ccc2 f6f0e4')), 'ice': ICE, 'hoof': ('horn', ramp('14141c 24262f 3a3e4a 585e6c')),
                'eye': ('eye', ramp('04141c 0c5c84 34b8f0 a0ecff f0ffff')), 'breath': ('glow', ramp('3cb0ec 7cd4fc b8f0ff e8fcff ffffff')), 'cloth': ('fur', ramp('5a1420 861e2c b4323c d8565a f08a84 ffc4b8'))})
    a.bone('root'); a.bone('body', 'root', (0, 30, 2)); a.bone('neck', 'body', (0, 34, -18)); a.bone('head', 'neck', (0, 32, -27)); a.bone('jaw', 'head', (0, 25, -32)); a.bone('tail', 'body', (0, 33, 27)); a.bone('ear_{s}', 'head', (10, 33, -29))
    for n in ('plate_l', 'plate_r'): a.bone(n, 'body', (17 if n.endswith('l') else -17, 40, -12))
    a.bone('brow', 'head', (0, 36, -34)); a.bone('back', 'body', (0, 46, 2))
    limbs(a, ((12, 24, -14), (13, 13, -15), (13, 4, -15), 12, 9), ((10.5, 24, 17), (11.5, 13, 16), (11.5, 4, 18), 12, 8.6), ('fur', 'fur', 'hoof'), (10.5, 5, 11), claws=2, claw='hoof')
    a.body('body', [(0, 31, 27, 25, 22), (0, 32, 14, 32, 27), (0, 34, 0, 35, 31), (0, 37, -13, 37, 34), (0, 35, -22, 29, 28)], 'fur')
    for y, z0, z1, l, fl in ((20, -22, 24, 13, 4), (28, -24, 27, 14, 8), (37, -22, 25, 13, 15)): a.fringe('body', 17.4, y, z0, z1, l, 'fur', fl, t=-.3 + (y - 20) * .03)
    a.fringe('body', 13, 48, -20, 18, 13, 'pale', 34); a.box('body', [-11, 49, -20], [22, 5, 20], 'pale', [6, 0, 0]); a.box('body', [-9, 47, -2], [18, 4, 22], 'pale', [-10, 0, 0])
    a.body('neck', [(0, 35, -17, 24, 25), (0, 32, -28, 20, 21)], 'fur'); [a.lock('neck', (x, 25, -24 - abs(x) * -.2), 6, 15, 'fur', [6, 0, 0], t=.1 * i) for i, x in enumerate((-8, -3, 3, 8))]
    a.body('head', [(0, 32, -26, 19, 18), (0, 30, -36, 16, 15), (0, 27, -45, 13, 11)], 'fur', t=.2); a.body('head', [(0, 26.4, -40, 13, 9), (0, 25.6, -49, 11.6, 8)], 'pale'); a.box('head', [-5.4, 25, -51.2], [10.8, 5, 3], 'nose'); a.box('head', [2, 26.4, -51.8], [2.4, 2, 1], 'nose', both=True, t=-2)
    a.box('head', [7.2, 30.4, -40], [2.6, 3.4, 3.8], 'eye', [0, -12, 0], both=True); a.box('head', [6.2, 33.2, -41], [5, 2.4, 6.4], 'fur', [8, -12, -12], both=True, t=.8)
    a.box('head', [-8, 37, -38], [16, 5, 14], 'pale', [10, 0, 0]); [a.lock('head', (x, 39, -40.4), 5, l, 'pale', [-10, 0, x * 1.2]) for x, l in ((-6, 9), (-2, 12), (2.4, 10), (6.4, 8))]
    a.body('jaw', [(0, 23, -31, 13, 7), (0, 21.6, -46, 10, 5)], 'pale', t=-.5); [a.lock('jaw', (x, 20.6, z), 6, l, 'pale', [-8, 0, 0], t=.1) for x, z, l in ((-3, -44, 9), (3, -43.4, 11), (0, -38, 13))]
    # Great horns: out, down and up again, capped with ice.
    pts = arc((8, 38.6, -31), (1, .2, .1), (.35, -.6, -1), 5, 4.4); pts2 = arc(pts[-1], (.35, -.5, -1), (.2, 1, -.5), 5, 3.8); a.horn('head', pts, 8.4, 6, 'horn', both=True); a.horn('head', pts2, 5.8, 2.6, 'horn', both=True); shard(a, 'head', pts2[-2], (.1, 1, -.4), 9, 4, both=True)
    a.box('ear_{s}', [10, 30, -30], [9, 4.4, 2.4], 'fur', [0, 12, -16]); a.horn('tail', arc((0, 35, 28), (0, 0, 1), (0, -1, .2), 5, 3), 4, 3, 'fur'); a.lock('tail', (0, 25, 37), 7, 13, 'pale'); a.lock('tail', (0, 25, 37), 7, 13, 'pale', [0, 90, 0])
    # A scarf. Someone knitted it. Nobody has come back to say who.
    a.body('neck', [(0, 28.6, -19, 28, 29), (0, 28, -23.4, 27, 28)], 'cloth', t=.2); a.box('neck', [6, 11, -29], [7, 19, 2.6], 'cloth', [-7, 0, 8], t=.5); a.box('neck', [5.6, 14, -29.5], [7.8, 2.4, 3.4], 'pale', [-7, 0, 8])
    # The armour: two shoulders, a brow, a ridge over the back. Each can be knocked off.
    for s, m in (('l', 1), ('r', -1)):
        n = f'plate_{s}'
        for i, (y, w, h, z) in enumerate(((44, 9, 14, 24), (35, 7, 13, 25), (26, 5.6, 12, 21))): a.box(n, [17 * m - w / 2 + 2 * m - .6 * i * m, y - h / 2, -13 - z / 2], [w, h, z], 'ice', [0, 0, (26 - 14 * i) * m], t=.5 - .4 * i); a.box(n, [17 * m - w / 2 + 3.4 * m - .6 * i * m, y - h / 2 + 2, -13 - z / 2 + 3], [w, h - 4, z - 6], 'ice', [0, 0, (26 - 14 * i) * m], t=1 - .4 * i)
        for x, y, z, d, l, w in ((19, 50, -18, (.6, 1, -.3), 17, 6.4), (20, 49, -8, (.7, 1, .3), 14, 5.6), (22, 42, -14, (1, .5, -.2), 13, 5), (22, 41, -4, (1, .4, .5), 9, 4)): shard(a, n, (x * m, y, z), (d[0] * m, d[1], d[2]), l, w)
    a.box('brow', [-9, 33.6, -45], [18, 9, 5], 'ice', [-18, 0, 0], t=.4); a.box('brow', [-6, 31, -47.4], [12, 9, 4], 'ice', [-18, 0, 0], t=.9); shard(a, 'brow', (0, 42, -42), (0, 1, -.5), 13, 5); shard(a, 'brow', (5, 41, -41), (.5, 1, -.3), 9, 4, both=True)
    for i, (z, l, w) in enumerate(((-14, 12, 6), (-6, 16, 7), (3, 14, 6.4), (12, 10, 5.4), (20, 7, 4.4))): shard(a, 'back', (0, 52 - max(0, i - 1) * 2.2, z), (.1 * (-1) ** i, 1, .35), l, w); shard(a, 'back', (5.4, 50 - max(0, i - 1) * 2.4, z + 2), (.7, 1, .3), l * .66, w * .74, both=True)
    u, w = TAU / 3.4, TAU / 1.2; M = {}
    def walkers(w, k, off=(0, .5, .58, .08)):
        out = {}
        for leg, ph in zip(('leg_fl', 'leg_fr', 'leg_bl', 'leg_br'), off): ph *= TAU; out[leg, R] = (lambda ph: lambda t: (k * S(w * t + ph), 0, 0))(ph); out[leg + '_low', R] = (lambda ph: lambda t: (k * 1.3 * max(0, -C(w * t + ph)), 0, 0))(ph); out[leg + '_paw', R] = (lambda ph: lambda t: (-k * .5 * S(w * t + ph), 0, 0))(ph)
        return out
    alive = {('tail', R): lambda t: (4 * S(u * t), 0, 12 * S(u * t)), ('ear_{s}', R): lambda t: (0, 0, 14 * hump(t, .3, .4, .55))}
    M['idle'] = clip(3.4, True, {**alive, ('body', P): lambda t: (0, .6 * S(u * t), 0), ('neck', R): lambda t: (3 + 2 * S(u * t), 0, 0), ('head', R): lambda t: (2 * S(u * t - .6), 5 * S(u * t), 0), ('jaw', R): lambda t: (4 * max(0, S(4 * u * t)), 0, 0)}, .17)
    M['walk'] = clip(1.2, True, {**walkers(w, 22), ('body', P): lambda t: (0, .8 * S(2 * w * t), 0), ('body', R): lambda t: (1 * S(2 * w * t), 0, 2.4 * S(w * t)), ('neck', R): lambda t: (6 + 3 * S(2 * w * t), 0, 0), ('tail', R): lambda t: (0, 0, 12 * S(w * t))}, .1)
    r = TAU / .6; M['charge'] = clip(.6, True, {**walkers(r, 42, (0, .15, .5, .65)), ('body', P): lambda t: (0, 2.6 * S(r * t), 0), ('body', R): lambda t: (5 * S(r * t + 1), 0, 0), ('neck', R): lambda t: (26 + 4 * S(r * t), 0, 0), ('head', R): lambda t: (12, 0, 0), ('tail', R): lambda t: (70, 0, 0)}, .06)
    M['paw'] = act(1.5, {**alive, ('neck', R): lambda t: (26 * ease(t, 0, .4), 0, 0), ('head', R): lambda t: (12 * ease(t, 0, .4), 6 * S(t * 12) * ease(t, .2, .5), 0), ('leg_fl', R): lambda t: (-26 * max(0, S(t * 9)), 0, 0), ('leg_fl_low', R): lambda t: (40 * max(0, S(t * 9)), 0, 0), ('body', P): lambda t: (0, -2 * ease(t, 0, .4), 3 * ease(t, .6, 1.4))})
    M['gore'] = act(1.3, {**alive, ('neck', R): lambda t: (28 * hold(t, 0, .4, .55, .66) - 26 * hump(t, .55, .76, 1.3), 0, 0), ('head', R): lambda t: (14 * hold(t, 0, .4, .55, .66) - 20 * hump(t, .55, .78, 1.3), 24 * hold(t, .1, .4, .5, .7) - 24 * hump(t, .55, .8, 1.3), 0), ('body', P): lambda t: (0, 0, 4 * hold(t, 0, .4, .5, .62) - 7 * hump(t, .52, .7, 1.3))})
    M['stomp'] = act(1.9, {**alive, ('body', R): lambda t: (-27 * hold(t, .1, .8, 1., 1.15) + 5 * hump(t, 1.08, 1.2, 1.7), 0, 0), ('body', P): lambda t: (0, 8 * hold(t, .1, .8, 1., 1.15) - 2 * hump(t, 1.1, 1.2, 1.6), 5 * hold(t, .1, .8, 1., 1.15)), ('leg_f{s}', R): lambda t: (-44 * hold(t, .1, .8, 1., 1.15), 0, 0), ('leg_f{s}_low', R): lambda t: (66 * hold(t, .1, .7, 1., 1.12), 0, 0), ('leg_b{s}', R): lambda t: (26 * hold(t, .1, .8, 1., 1.15), 0, 0), ('neck', R): lambda t: (-10 * hold(t, .2, .8, 1., 1.1) + 16 * hump(t, 1.05, 1.2, 1.8), 0, 0)})
    M['refreeze'] = act(3., {**alive, ('neck', R): lambda t: (30 * hold(t, 0, .6, 2.4, 2.8) + 3 * S(t * 24) * hold(t, .5, .7, 2.2, 2.5), 0, 0), ('head', R): lambda t: (10 * hold(t, 0, .6, 2.4, 2.8), 0, 0), ('body', R): lambda t: (0, 0, 1.6 * S(t * 30) * hold(t, .5, .8, 2.3, 2.6)), ('jaw', R): lambda t: (18 * hold(t, .4, .7, 2.3, 2.6), 0, 0)})
    bk = lambda t: hold(t, 0, .2, 2., 2.5)
    M['stunned'] = act(2.5, {**alive, ('body', R): lambda t: (0, 0, (5 + 3 * S(t * 6)) * bk(t)), ('body', P): lambda t: (0, -5 * bk(t), 2 * hump(t, 0, .2, .6)), ('neck', R): lambda t: (-18 * hump(t, 0, .2, .6) + 24 * hold(t, .4, .8, 2, 2.5), 0, 0), ('head', R): lambda t: (0, 20 * S(t * 7) * bk(t), 10 * S(t * 5) * bk(t)), ('leg_f{s}', R): lambda t: (-14 * bk(t), 0, 9 * bk(t)), ('leg_f{s}_low', R): lambda t: (30 * bk(t), 0, 0), ('leg_b{s}_low', R): lambda t: (16 * bk(t), 0, 0)})
    M['arrive'] = act(2., {**alive, ('root', P): lambda t: (0, -62 * (1 - ease(t, 0, 1.1)), 0), ('body', R): lambda t: (0, 0, 9 * S(t * 24) * hold(t, 1, 1.15, 1.6, 1.9)), ('neck', R): lambda t: (-24 * hold(t, .8, 1.1, 1.5, 1.9), 0, 0), ('jaw', R): lambda t: (22 * hold(t, 1, 1.2, 1.6, 1.9), 0, 0)})
    M['death'] = act(3., {('root', R): lambda t: (0, 0, 84 * ease(t, .5, 1.3)), ('root', P): lambda t: (0, 14 * ease(t, .5, 1.3), 0), ('neck', R): lambda t: (-22 * hump(t, 0, .3, .8) + 16 * ease(t, .8, 1.6), 0, 0), ('jaw', R): lambda t: (18 * ease(t, .2, .6), 0, 0), ('leg_f{s}', R): lambda t: (-22 * ease(t, .5, 1.3), 0, 0), ('leg_b{s}', R): lambda t: (18 * ease(t, .5, 1.3), 0, 0), ('tail', R): lambda t: (0, 0, 20 * S(t * 8) * (1 - ease(t, 1, 1.8)))})
    # What is left of the armour: bit 1 left shoulder, 2 right shoulder, 4 brow, 8 back.
    for k in range(16): M[f'wear_{k}'] = clip(1, True, {(b, Z): (lambda v: lambda t: (v,) * 3)(1. if k >> i & 1 else .001) for i, b in enumerate(('plate_l', 'plate_r', 'brow', 'back'))}, .5)
    return a, M

# ---------------------------------------------------------------- Finn: a shark that swims through ice
def finn():
    a = Sculpt({**BASE, 'hide': ('plate', ramp('0c1a2c 16304c 23496e 366a94 5a92b8 8cbcd4 c4e2ec')), 'belly': ('plate', ramp('7c98ac a0bccc c2d8e2 deecf2 f2fafc ffffff')), 'ice': ICE, 'gum': GUM, 'throat': ('plate', ramp('14040c 260a16 3c1222 561e30')), 'eye': ('eye', ramp('02060c 0a2c4c 2c9ce8 a4e8ff ffffff')), 'scar': ('plate', ramp('3c5c74 5c8098 84a8bc b4d0dc dcecf2')), 'glow': ('glow', ramp('28a4e8 60ccff a4ecff dcfcff ffffff')), 'wood': ('bark', ramp('3a2416 5c3c24 7f5836 a67a4e c8a070')), 'steel': ('horn', ramp('39424a 65717a 95a1a9 c5cfd4 f2f6f7'))})
    y = 15; a.bone('root'); a.bone('body', 'root', (0, y, 0)); a.bone('head', 'body', (0, y, -14)); a.bone('jaw', 'head', (0, 10.4, -18)); a.bone('seg1', 'body', (0, y, 12)); a.bone('seg2', 'seg1', (0, y, 26)); a.bone('tail', 'seg2', (0, y + 1, 39)); a.bone('fin_{s}', 'body', (11, 10, -6)); a.bone('hind_{s}', 'seg1', (6, 9, 20)); a.bone('sail', 'body', (0, 25, 0))
    a.body('body', [(0, y, -15, 23, 21), (0, y + .6, -2, 26, 24), (0, y + .4, 13, 21, 20)], 'hide'); a.body('seg1', [(0, y + .4, 12, 20, 19), (0, y + .8, 27, 12, 13)], 'hide'); a.body('seg2', [(0, y + .8, 26, 11.4, 12), (0, y + 1.4, 40, 5, 6.4)], 'hide')
    a.body('body', [(0, 9, -15, 19, 10), (0, 8.4, -2, 21, 11), (0, 9.4, 13, 16, 9)], 'belly', t=-.2); a.body('seg1', [(0, 9.6, 12, 15, 8), (0, 12, 27, 8, 6)], 'belly', t=-.3)
    for i in range(4): a.box('body', [10.6 - .2 * i, 10, -14 + i * 2.6], [1.8, 9 - i * .8, 1], 'throat', [0, 0, -4], both=True)
    # Head: a blunt wedge, heavy jaw, two rows of ice for teeth.
    a.body('head', [(0, y + .6, -13, 23, 20), (0, y + 1.6, -24, 21, 15), (0, y + 1.4, -35, 14, 9), (0, y + 1, -41, 8, 5)], 'hide', t=.2); a.box('head', [-8, 11.4, -35], [16, 1.6, 22], 'gum'); a.box('head', [-8.6, 6, -14.6], [17, 10, 1.6], 'throat')
    a.box('head', [8.6, 15.6, -28.6], [2.4, 5.4, 6], 'throat', [0, -12, 0], both=True); a.box('head', [9.7, 16.6, -27.6], [2.4, 3.4, 3.8], 'eye', [0, -12, 0], both=True, slit=0); a.box('head', [7.4, 20, -29], [4.6, 2, 7.4], 'hide', [10, -12, -8], both=True, t=.9); a.box('head', [3.2, 18, -38.8], [2, 1.6, 2], 'throat', both=True)
    for i in range(6): z = -35.6 + i * 3.2; x = 6 + i * .7; l = (4.6, 5.6, 4.4, 5, 3.6, 3)[i]; a.horn('head', [(x, 12.2, z), (x + .2, 12.2 - l * .6, z), (x, 12.2 - l, z + .6)], 2.4, .9, 'ice', both=True, t=1)
    for x in (1.6, 4.4): a.horn('head', [(x, 12.4, -37), (x, 9, -37.4), (x, 7, -36.8)], 2.4, .9, 'ice', both=True, t=1)
    a.body('jaw', [(0, 8.4, -15, 18, 8), (0, 8, -26, 16, 6.4), (0, 8.6, -34, 11, 4.4)], 'belly', t=-.2); a.box('jaw', [-7, 10.4, -33], [14, 1.4, 18], 'gum', t=-.4); a.bar('jaw', (0, 12, -17), (0, 11.8, -28), 7, 1.8, 'gum', t=.8)
    for i in range(6): z = -33.6 + i * 3; x = 5 + i * .6; l = (3.4, 4.6, 3.4, 4, 3, 2.4)[i]; a.horn('jaw', [(x, 10.6, z), (x + .2, 10.6 + l * .6, z), (x, 10.6 + l, z + .5)], 2, .8, 'ice', both=True, t=1)
    # The fin everyone sees first: a blade of clear ice.
    for i, (z, l, w, lean) in enumerate(((-7, 20, 5, .55), (-2, 27, 6.4, .5), (4, 22, 5.4, .55), (9, 13, 4.4, .7))): shard(a, 'sail', (0, 24, z), (0, 1, lean), l, w, t=.2 * i)
    a.box('sail', [-1.6, 24, -7], [3.2, 16, 17], 'ice', [-26, 0, 0], [0, 24, 0], t=.3); a.box('sail', [-.9, 30, -4], [1.8, 16, 12], 'ice', [-28, 0, 0], [0, 24, 0], t=1.3); a.box('sail', [-4, 24, -9], [8, 3, 22], 'ice', t=-.4)
    for x, z, l in ((5, -11, 7), (7, -3, 9), (6, 6, 7)): shard(a, 'body', (x, 24, z), (.7, 1, .5), l, 3.6, both=True)
    for i, z in enumerate((15, 20, 25)): shard(a, 'seg1', (0, 24 - i * 1.6, z), (0, 1, .8), 8 - i * 1.4, 4 - i * .5)
    for b, x, yy, z, l in (('fin_{s}', 11, 9, -8, 24), ('hind_{s}', 6, 8, 18, 11)):
        for i in range(4): a.box(b, [x + i * l * .22, yy - 1 + .15 * i, z + i * l * .16], [l * .26, 2.2 - i * .4, l * (.62 - i * .1)], 'hide' if i < 3 else 'ice', [0, 0, -16], (x, yy, z), t=.2 * i)
    for g, l in ((58, 24), (-50, 17)): r = math.radians(g); d = (0, S(r), C(r)); a.horn('tail', arc((0, y + 1.4, 38), d, (0, S(r), C(r) * .7), 5, l / 5), 6, 2.4, 'hide', flat=.4 if 0 else 1); shard(a, 'tail', (0, y + 1.4 + d[1] * l * .7, 38 + d[2] * l * .7), (0, d[1], d[2] * .8), l * .5, 3.6)
    a.box('tail', [-.8, y - 4, 40], [1.6, 12, 8], 'hide')
    for p, q in (((11.6, 21, -20), (11, 12, -15)), ((13, 20, 2), (13.2, 13, 7)), ((12.4, 21, 6), (12.8, 15, 10))): a.bar('head' if p[2] < -15 else 'body', p, q, 1.4, 1.4, 'scar', t=1)
    a.bar('body', (-9, 23, 6), (-17, 37, 13), 1.8, 1.8, 'wood'); a.bar('body', (-7.6, 20.6, 4.6), (-9.6, 24, 6.4), 2.8, 2.8, 'steel')          # somebody's harpoon
    u, w = TAU / 2.4, TAU / .8; M = {}; chain = ('seg1', 'seg2', 'tail')
    def swim(w, k): return {**{(b, R): (lambda i: lambda t: (0, k * (7 + 6 * i) * S(w * t - .8 * i), 0))(i) for i, b in enumerate(chain)}, ('head', R): lambda t: (0, -5 * k * S(w * t + .7), 0), ('fin_{s}', R): lambda t: (0, 0, 7 * S(w * t)), ('body', R): lambda t: (0, 3 * k * S(w * t + .5), 2 * S(w * t))}
    M['idle'] = clip(2.4, True, {**swim(u, .6), ('root', P): lambda t: (0, -27 + .6 * S(u * t), 0)}, .15); M['walk'] = clip(.8, True, {**swim(w, 1.1), ('root', P): lambda t: (0, -27 + .5 * S(2 * w * t), 0)}, .08)
    M['deep'] = clip(1, True, {('root', P): lambda t: (0, -74, 0)}, .5)
    M['breach'] = act(1.4, {**swim(TAU / .5, .6), ('root', P): lambda t: (0, -74 + 92 * ease(t, 0, .4) - 8 * ease(t, .6, 1.) - 10 * ease(t, .9, 1.25), 0), ('root', R): lambda t: (-72 * (1 - ease(t, .45, 1.)) + 20 * hump(t, .8, 1.05, 1.4), 0, 0), ('jaw', R): lambda t: (48 * hold(t, .02, .2, .32, .44), 0, 0), ('head', R): lambda t: (-20 * hold(t, .02, .2, .32, .44), 0, 0)})
    fl = lambda t: hold(t, 0, .2, 3.3, 3.6)
    M['stunned'] = act(4., {('root', P): lambda t: (0, 5 * abs(S(t * 7)) * fl(t) - 27 * ease(t, 3.5, 3.95), 0), ('body', R): lambda t: (6 * S(t * 7), 0, (16 + 10 * S(t * 7)) * fl(t)), ('jaw', R): lambda t: ((16 + 14 * S(t * 14)) * fl(t), 0, 0), ('head', R): lambda t: (-12 * S(t * 7) * fl(t), 8 * S(t * 7 + 1) * fl(t), 0), **{(b, R): (lambda i: lambda t: (13 * S(t * 7 - .7 * i) * fl(t), 10 * S(t * 7 + i), 0))(i) for i, b in enumerate(chain)}, ('fin_{s}', R): lambda t: (0, 0, 24 * S(t * 14) * fl(t))})
    M['bite'] = act(1., {**swim(TAU / 1, .5), ('root', P): lambda t: (0, -27 + 24 * hold(t, .1, .35, .6, .9), -9 * hump(t, .3, .5, .9)), ('root', R): lambda t: (-16 * hump(t, .1, .35, .8), 0, 0), ('jaw', R): lambda t: (44 * hold(t, .15, .36, .44, .54), 0, 0), ('head', R): lambda t: (-20 * hold(t, .15, .36, .44, .54), 0, 0)})
    M['dive'] = act(.8, {**swim(TAU / .8, .8), ('root', P): lambda t: (0, -27 + 14 * hump(t, 0, .2, .45) - 47 * ease(t, .3, .75), 0), ('root', R): lambda t: (-14 * hump(t, 0, .15, .35) + 44 * ease(t, .25, .7), 0, 0)})
    M['lunge'] = clip(.6, True, {**swim(TAU / .6, 1.3), ('root', P): lambda t: (0, -18, 0), ('root', R): lambda t: (-9, 0, 0), ('jaw', R): lambda t: (30 + 8 * S(TAU / .6 * t), 0, 0)}, .06)
    M['death'] = act(3., {('root', P): lambda t: (0, 20 * hump(t, 0, .4, .9), 0), ('root', R): lambda t: (0, 0, 168 * ease(t, .2, 1.)), ('jaw', R): lambda t: (34 * ease(t, .8, 1.4), 0, 0), ('fin_{s}', R): lambda t: (0, 0, -30 * ease(t, .8, 1.4)), **{(b, R): (lambda i: lambda t: (16 * S(t * 9 - i) * (1 - ease(t, 1, 2.2)), 0, 0))(i) for i, b in enumerate(chain)}})
    M['arrive'] = M['breach']
    return a, M

# ---------------------------------------------------------------- Waddlesworth: an emperor penguin, and he means it
def waddlesworth():
    a = Sculpt({**BASE, 'coat': ('fur', ramp('080a14 121628 1e2440 303a5c 4a587e 7484a8 a8b6d0')), 'bib': ('fur', ramp('8a93a8 b2bccc d2dae4 e8eef4 f8fbfd ffffff')), 'gold': ('fur', ramp('8a4a08 c47810 eca024 ffc848 ffe68c fff8d0')), 'beak': ('horn', ramp('14101a 2c2434 4a3c54 e07030 f89850 ffc890')), 'foot': ('horn', ramp('1a161e 2e2834 463e4e 645a6c 8a8092')), 'ice': ICE,
                'crown': ('plate', ramp('7a4c08 b4780c e0a820 fcd44c fff09c fffce0')), 'gem': ('glow', ramp('1878c8 38a8f4 7cd4ff c4f2ff ffffff')), 'robe': ('plate', ramp('3c0828 64103c 941c50 c43468 e8688c fcb0bc')), 'ermine': ('fur', ramp('a8a4a0 ccc8c4 e6e4e0 f6f6f4 ffffff ffffff')), 'eye': ('eye', ramp('08060c 3c2410 c08030 ffd890 ffffff')), 'fish': ('scale', ramp('2c4a5c 44708a 6c9cb4 9cc4d4 cce4ec f4fcff'))})
    a.bone('root'); a.bone('body', 'root', (0, 10, 2)); a.bone('chest', 'body', (0, 30, 2)); a.bone('head', 'chest', (0, 50, 0)); a.bone('jaw', 'head', (0, 56, -9)); a.bone('crown', 'head', (0, 69, 0)); a.bone('wing_{s}', 'chest', (16, 47, 1)); a.bone('wing_{s}_tip', 'wing_{s}', (21, 32, 1)); a.bone('leg_{s}', 'root', (7, 8, 2)); a.bone('tail', 'body', (0, 8, 14)); a.bone('robe', 'chest', (0, 48, 9)); a.bone('robe2', 'robe', (0, 26, 16))
    for y, w, d in ((7, 27, 23), (15, 33, 28), (24, 35, 30)): a.leg('body', (0, y + 8, 1), (0, y - 2, 1), w, d, 'coat', .5)
    for y, w, d in ((32, 34, 29), (40, 31, 26), (47, 25, 21)): a.leg('chest', (0, y + 7, 1), (0, y - 2, 1), w, d, 'coat', .5)
    for y, w, zz, b in ((4, 20, -11.6, 'body'), (12, 25, -14, 'body'), (20, 27, -15, 'body'), (28, 26, -14.8, 'chest'), (36, 23, -13.2, 'chest')): a.box(b, [-w / 2, y, zz], [w, 9, 4], 'bib'); a.box(b, [-w / 2 + 3, y, zz - 1.2], [w - 6, 9, 3], 'bib', t=.3)
    a.box('chest', [-9, 43, -11.6], [18, 7, 4], 'gold', t=.2); a.box('chest', [-11, 40, -11], [22, 5, 3], 'gold', t=-.3)
    a.leg('head', (0, 69, 0), (0, 50, 0), 19, 18, 'coat', .5); a.leg('head', (0, 64, -1), (0, 54, -1), 21, 20, 'coat', 0)
    a.box('head', [8.6, 51, -5], [3, 11, 8], 'gold', [0, 0, -4], both=True, t=.4); a.box('head', [6, 58, -11.4], [3.6, 4, 2], 'bib', both=True); a.box('head', [6.6, 58.6, -12], [2.6, 3, 1.4], 'eye', both=True, slit=0); a.box('head', [4.6, 62, -12.2], [6, 1.6, 3], 'coat', [0, 0, -14], both=True, t=1.4)
    a.horn('head', arc((0, 58, -9), (0, .1, -1), (0, -.7, -1), 4, 4), 5, 2.4, 'beak', t=1); a.horn('jaw', arc((0, 55.4, -9), (0, 0, -1), (0, -.5, -1), 3, 4), 3.6, 1.8, 'beak')
    # Crown a size too small, robe a size too long.
    disc(a, 'crown', 69, 4, 17, 'crown'); [shard(a, 'crown', (px, 72, pz), (px * .06, 1, pz * .06), 9 if i % 2 else 12, 3.4) for i, (px, _, pz) in enumerate(ring(8, 7.4, 0))]; a.box('crown', [-2, 69.6, -9.8], [4, 4, 2], 'gem', [0, 0, 45]); [a.box('crown', [8 * m - 1, 70, -2], [2, 3, 3], 'gem') for m in (1, -1)]
    for (y, zz, w, b, t) in ((40, 16, 32, 'robe', 8), (31, 17.6, 36, 'robe', 8), (22, 19.6, 40, 'robe2', 12), (12, 22, 44, 'robe2', 14), (3, 24.6, 47, 'robe2', 16)): a.box(b, [-w / 2, y, zz], [w, 11, 2.4], 'robe', [-t, 0, 0])
    a.box('robe2', [-24, 0, 25], [48, 4.6, 3.6], 'ermine', [-12, 0, 0]); a.leg('chest', (0, 50, 2), (0, 46, 2), 29, 26, 'ermine', 0); [a.box('robe2', [xx, 1, 24.8], [2, 2.6, 4.4], 'coat', [-12, 0, 0]) for xx in (-19, -11, -3, 5, 13, 20)]
    for i in range(3): a.bar('wing_{s}', (16 + i * .4, 48 - i * 2, 1), (22, 32, 1), 4.6 - i, 15 - i * 3, 'coat', .5, t=.3 * i)
    a.bar('wing_{s}_tip', (21.6, 33, 1), (25, 17, 1), 3.6, 12, 'coat', .5); a.bar('wing_{s}_tip', (24.6, 18, 1), (26, 12, 1), 3, 8, 'coat'); a.bar('wing_{s}', (18, 45, 1), (21, 34, 1), 3, 10, 'bib', t=-.6) if 0 else None
    a.bone('sceptre', 'wing_r_tip', (-25, 18, -2)); a.bar('sceptre', (-27, 2, -6), (-27, 44, -8), 2.4, 2.4, 'crown', t=.3); a.box('sceptre', [-29.6, 42, -10.6], [5.2, 4, 5.2], 'crown', t=1); a.body('sceptre', [(-27, 52, -8, 5, 8), (-27, 52, -17, 6.4, 9), (-27, 52, -24, 4, 5)], 'fish') ; a.box('sceptre', [-27.3, 47, -5], [.8, 10, 7], 'fish', [0, 0, 0], t=.6); a.box('sceptre', [-30.6, 52.6, -21], [7.2, 1.8, 1.8], 'eye', slit=0)
    a.box('leg_{s}', [3, 0, -12], [9, 4, 18], 'foot'); [a.horn('leg_{s}', arc((xx, 2.6, -11), (0, .1, -1), (0, -.7, -1), 3, 2.2), 3, 1.4, 'foot', t=.6) for xx in (4, 7.5, 11)]; a.leg('leg_{s}', (7.4, 11, 2), (7.4, 3, 2), 9, 9, 'coat', .5); a.body('tail', [(0, 8, 13, 12, 5), (0, 4, 23, 7, 3)], 'coat')
    u, w = TAU / 3, TAU / .9; M = {}
    breathe = {('chest', Z): lambda t: (1 + .012 * S(u * t), 1, 1 + .02 * S(u * t)), ('wing_{s}', R): lambda t: (0, 0, 7 + 2 * S(u * t)), ('robe', R): lambda t: (-2 + 1.6 * S(u * t), 0, 0), ('robe2', R): lambda t: (2 * S(u * t - .6), 0, 0)}
    M['idle'] = clip(3, True, {**breathe, ('head', R): lambda t: (-6 + 2 * S(u * t), 12 * S(u * t + .5), 0)}, .15)
    M['walk'] = clip(.9, True, {**breathe, ('root', R): lambda t: (0, 0, 9 * S(w * t)), ('body', R): lambda t: (0, 7 * S(w * t), 0), ('leg_l', R): lambda t: (26 * S(w * t + 1.57), 0, 0), ('leg_r', R): lambda t: (-26 * S(w * t + 1.57), 0, 0), ('leg_l', P): lambda t: (0, 3 * max(0, S(w * t)), 0), ('leg_r', P): lambda t: (0, 3 * max(0, -S(w * t)), 0), ('wing_{s}', R): lambda t: (0, 0, 22 + 5 * S(2 * w * t)), ('crown', R): lambda t: (0, 0, -7 * S(w * t - .5)), ('head', R): lambda t: (0, 0, -5 * S(w * t))}, .09)
    M['slam'] = act(1.3, {**breathe, ('wing_r', R): lambda t: (-150 * hold(t, .05, .45, .55, .68) + 30 * hump(t, .58, .72, 1.2), 0, -16 * hold(t, .05, .45, .6, 1)), ('chest', R): lambda t: (-10 * hold(t, .05, .45, .55, .66) + 24 * hump(t, .56, .72, 1.3), 0, 0), ('head', R): lambda t: (8 * hold(t, 0, .4, .6, .9), 0, 0)})
    M['decree'] = act(1.6, {**breathe, ('wing_{s}', R): lambda t: (-20 * hold(t, .1, .4, 1.2, 1.5), 0, 96 * hold(t, .1, .4, 1.2, 1.5)), ('head', R): lambda t: (-34 * hold(t, .1, .4, 1.2, 1.5), 0, 4 * S(t * 30) * hold(t, .3, .5, 1, 1.2)), ('jaw', R): lambda t: (26 * hold(t, .3, .5, 1.1, 1.3), 0, 0), ('chest', Z): lambda t: (1 + .07 * hold(t, .1, .5, 1, 1.4),) * 3})
    M['flop'] = act(.9, {('root', R): lambda t: (-12 * hump(t, 0, .25, .5) + 80 * ease(t, .25, .7), 0, 0), ('root', P): lambda t: (0, 16 * hump(t, .1, .4, .75) + 15 * ease(t, .3, .7), 10 * ease(t, .2, .7)), ('head', R): lambda t: (-62 * ease(t, .3, .7), 0, 0), ('wing_{s}', R): lambda t: (20 * ease(t, .2, .6), 0, 74 * ease(t, .1, .5))})
    M['slide'] = clip(.5, True, {('root', R): lambda t: (80, 0, 3 * S(TAU * t / .5)), ('root', P): lambda t: (0, 15 + .6 * S(TAU * t / .25), 10), ('head', R): lambda t: (-62, 0, 5 * S(TAU * t / .5)), ('wing_{s}', R): lambda t: (34, 0, 54 + 12 * S(TAU * t / .5)), ('robe', R): lambda t: (-14 + 8 * S(TAU * t / .25), 0, 0), ('robe2', R): lambda t: (-12 + 12 * S(TAU * t / .25 - 1), 0, 0), ('leg_{s}', R): lambda t: (60, 0, 0)}, .05)
    M['rise'] = act(.8, {('root', R): lambda t: (80 * (1 - ease(t, .1, .7)), 0, 0), ('root', P): lambda t: (0, 15 * (1 - ease(t, .1, .7)) + 5 * hump(t, .1, .4, .8), 10 * (1 - ease(t, .1, .7))), ('head', R): lambda t: (-62 * (1 - ease(t, .1, .6)), 0, 0), ('wing_{s}', R): lambda t: (20 * (1 - ease(t, 0, .5)), 0, 54 - 44 * ease(t, .1, .7))})
    f = lambda t: hold(t, 0, .35, 2.9, 3.5)
    M['stunned'] = act(3.5, {('root', R): lambda t: (-84 * f(t), 0, 0), ('root', P): lambda t: (0, 17 * f(t), 0), ('leg_l', R): lambda t: (34 * S(t * 11) * f(t), 0, 0), ('leg_r', R): lambda t: (-34 * S(t * 11) * f(t), 0, 0), ('wing_{s}', R): lambda t: (0, 0, (74 + 22 * S(t * 11)) * f(t)), ('head', R): lambda t: (20 * f(t), 24 * S(t * 6) * f(t), 0), ('crown', R): lambda t: (30 * f(t), 0, 10 * S(t * 6) * f(t))})
    M['arrive'] = act(2., {**breathe, ('root', P): lambda t: (0, -80 + 96 * ease(t, 0, .6) - 16 * ease(t, .6, .95), 0), ('wing_{s}', R): lambda t: (0, 0, 90 * hold(t, .1, .4, .8, 1.1) + 8), ('body', Z): lambda t: (1 + .1 * hump(t, .9, 1, 1.3), 1 - .1 * hump(t, .9, 1, 1.3), 1 + .1 * hump(t, .9, 1, 1.3)), ('head', R): lambda t: (-26 * hold(t, 1.2, 1.4, 1.7, 2), 0, 0)})
    M['death'] = act(3., {('root', R): lambda t: (0, 0, 7 * S(t * 7) * (1 - ease(t, .8, 1.2)) + 88 * ease(t, 1, 1.5)), ('root', P): lambda t: (0, 15 * ease(t, 1, 1.5), 0), ('wing_{s}', R): lambda t: (0, 0, 40 * ease(t, .2, .8)), ('crown', P): lambda t: (-20 * ease(t, 1.2, 1.9), 9 * hump(t, 1, 1.3, 1.8) - 2 * ease(t, 1.2, 1.9), 0), ('head', R): lambda t: (16 * ease(t, .2, 1), 0, 0)})
    return a, M

def penguard():
    """One of his guards: knock it, and it slides."""
    a = Sculpt({**BASE, 'coat': ('fur', ramp('080a14 121628 1e2440 303a5c 4a587e 7484a8 a8b6d0')), 'bib': ('fur', ramp('8a93a8 b2bccc d2dae4 e8eef4 f8fbfd ffffff')), 'beak': ('horn', ramp('5a3010 a85818 e88428 fcb04c ffe090')), 'foot': ('horn', ramp('8a4808 c87018 f09830 fcc068 ffe8b0')), 'hat': ('fur', ramp('05060a 0c0e16 181c28 2a2f40 444b60')), 'strap': ('plate', ramp('7a4c08 c08c14 ecc038 ffe88c')), 'eye': ('eye', ramp('05060a 14161e 2c3040 ffffff ffffff')), 'coat2': ('plate', ramp('5a0c14 8c1820 bc2a30 e45450 fc988c'))})
    a.bone('root'); a.bone('body', 'root', (0, 4, 0)); a.bone('head', 'body', (0, 17, 0)); a.bone('wing_{s}', 'body', (6.6, 15, 0)); a.bone('leg_{s}', 'root', (3, 3, 0))
    a.leg('body', (0, 16, 0), (0, 2, 0), 12.6, 11, 'coat', .6); a.box('body', [-4.4, 2, -6.4], [8.8, 8, 2], 'bib'); a.leg('body', (0, 16.4, 0), (0, 10, 0), 13.4, 11.8, 'coat2', 0); [a.box('body', [-.8, yy, -6.6], [1.6, 1.4, 1], 'strap') for yy in (10.6, 13, 15.2)]
    a.leg('head', (0, 24, 0), (0, 17, 0), 10, 9.4, 'coat', .4); a.box('head', [-3.6, 18, -5.4], [7.2, 4, 1.6], 'bib'); a.box('head', [2, 19.8, -5.9], [1.8, 2.2, 1], 'eye', both=True, slit=0); a.horn('head', [(0, 18.8, -5), (0, 18.4, -7), (0, 17.6, -8.6)], 2.6, 1.4, 'beak'); a.leg('head', (0, 34, 0), (0, 24, 0), 11.4, 11, 'hat', .6); a.box('head', [-5.8, 17.4, -4.6], [11.6, 7, .8], 'strap', faces=()) ; a.box('head', [-5.2, 23.4, -5.6], [10.4, 1.2, 1], 'strap')
    a.bar('wing_{s}', (6.6, 15.4, 0), (8.6, 5, 0), 1.8, 5.4, 'coat', .3); a.box('leg_{s}', [1, 0, -5], [4, 1.6, 7], 'foot'); u, w = TAU / 2, TAU / .5
    M = {'idle': clip(2, True, {('head', R): lambda t: (0, 10 * S(u * t), 0), ('wing_{s}', R): lambda t: (0, 0, 4 + 3 * S(u * t))}, .2), 'walk': clip(.5, True, {('root', R): lambda t: (0, 0, 12 * S(w * t)), ('leg_l', R): lambda t: (34 * S(w * t + 1.57), 0, 0), ('leg_r', R): lambda t: (-34 * S(w * t + 1.57), 0, 0), ('wing_{s}', R): lambda t: (0, 0, 22)}, .05),
         'slide': clip(.4, True, {('root', R): lambda t: (84, TAU and 360 * t / .4 * 0, 6 * S(TAU * t / .4)), ('root', P): lambda t: (0, 6.4, 6), ('head', R): lambda t: (-50, 0, 0), ('wing_{s}', R): lambda t: (0, 0, 70 + 10 * S(TAU * t / .2))}, .05), 'peck': act(.5, {('body', R): lambda t: (-14 * hump(t, 0, .15, .3) + 34 * hump(t, .15, .28, .5), 0, 0)})}
    return a, M

# ---------------------------------------------------------------- Octavian: eight arms, eight weapons, no patience
def octavian():
    a = Sculpt({**BASE, 'skin': ('scale', ramp('3c0e2a 641a3a 942c48 c44854 e87464 f8a684 ffd8b4')), 'pale': ('plate', ramp('a0606c c48884 e0b0a0 f4d2bc fceadc ffffff')), 'cup': ('ring', ramp('7c3c50 b0647 0 d89088 f4bca8 ffe4d0'.replace('b0647 0', 'b06470'))), 'spot': ('plate', ramp('1c3c70 2c64a4 44a0d4 84d4f0 d4f8ff')), 'eye': ('eye', ramp('140a04 8c5c0c e8b828 fff080 ffffe0')), 'hat': ('fur', ramp('0c0a12 1a1624 2c263a 463e58 685e7c 948aa8')), 'gold': ('plate', ramp('5a3a0c 8e6014 c89024 f0c044 fee488 fffbe0')),
                'steel': ('plate', ramp('2c3440 4c5868 7c8a98 b0bcc6 dce4ea ffffff')), 'iron': ('plate', ramp('14161c 262a32 3c424c 5a626e 808a96 a8b2bc')), 'wood': ('bark', ramp('2c1a10 4c2e1a 704628 966440 bc885c dcb084')), 'rope': ('horn', ramp('5a4426 7f6338 a5864f c8aa70 e5cd9a')), 'coral': ('bark', ramp('7c1c3c b02c50 dc4868 f87c8c ffb8b8')), 'lamp': ('glow', ramp('b06410 e0921c ffc040 ffe080 fff6c8')), 'glass': ('plate', ramp('1a5c44 2a8860 48b484 84dcac c4f8d8'))})
    a.bone('root'); a.bone('body', 'root', (0, 22, 0)); a.bone('mantle', 'body', (0, 36, 4)); a.bone('hat', 'mantle', (0, 62, 6)); a.bone('eye_{s}', 'body', (9, 34, -9)); a.bone('siphon', 'body', (11, 26, 6))
    a.leg('body', (0, 38, 0), (0, 18, 0), 27, 25, 'skin', .6); a.leg('body', (0, 24, 0), (0, 15, 0), 33, 31, 'skin', .4, t=-.3)
    a.body('mantle', [(0, 36, 0, 29, 27), (0, 47, 5, 35, 33), (0, 56, 11, 31, 30), (0, 61, 18, 20, 20)], 'skin', t=.3)
    for x, y, z, s in ((12, 46, -8, 5), (16, 52, 2, 6), (6, 58, -2, 4), (15, 40, 6, 4), (9, 62, 12, 5), (17, 54, 14, 4)): a.box('mantle', [x - s / 2, y - s / 2, z - s / 2], [s, s, s], 'spot', [20, 40, 30], both=True); a.box('mantle', [x - s / 2 + 1, y - s / 2 + .6, z - s / 2 - .6], [s - 2, s - 1.2, s], 'skin', [20, 40, 30], both=True)
    a.box('eye_{s}', [5, 30.6, -15.6], [8.6, 8.4, 7], 'skin', [0, -14, 0], t=.6); a.box('eye_{s}', [5.8, 31.6, -16.6], [6.8, 5.6, 4], 'eye', [0, -14, 0], slit=0); a.box('eye_{s}', [6.4, 33.6, -17.1], [5.6, 1.4, 4], 'hat', [0, -14, 0]); a.box('eye_{s}', [4.4, 37, -17.4], [9.6, 2.4, 8], 'skin', [6, -14, -12], t=1.3)
    a.bar('siphon', (11, 27, 6), (20, 30, 2), 7, 7, 'pale', .4); a.bar('siphon', (19, 29.8, 2.4), (23, 31, .6), 8, 8, 'skin', .2)
    # A hat won from somebody who no longer needs it.
    disc(a, 'hat', 62, 2.4, 34, 'hat', cz=4); a.box('hat', [-9, 64, -6], [18, 9, 20], 'hat', t=.4); [a.box('hat', [-18, 62, 4 + 12 * m - 2], [36, 10, 3.4], 'hat', [18 * m, 0, 0], [0, 62, 4 + 12 * m]) for m in (1, -1)]; a.box('hat', [-9.4, 64.4, -6.6], [18.8, 2.4, 21], 'gold'); a.box('hat', [-2.6, 67, -9.4], [5.2, 5.2, 2], 'gold', [0, 0, 45]); a.horn('hat', arc((8, 70, 6), (.6, 1, .6), (.3, .2, 1), 6, 4), 4, 2, 'coral')
    # Eight arms. Each is three joints that end in a hand and whatever it holds.
    AIM = (22, 68, 112, 156); tools = {}
    for i in range(8):
        m = 1 if i < 4 else -1; g = math.radians(AIM[i % 4]); d = (S(g) * m, 0, -C(g)); up = i % 4 < 3; n = f'arm{i}'
        p0 = (d[0] * 13, 18, d[2] * 12); p1 = (d[0] * 26, 21 if up else 8, d[2] * 25); p2 = (d[0] * 35, 33 if up else 3, d[2] * 34); p3 = (d[0] * 38, 44 if up else 2.6, d[2] * 39)
        a.bone(n, 'body', p0); a.bone(n + '_mid', n, p1); a.bone(n + '_tip', n + '_mid', p2); a.bone(f'tool{i}', n + '_tip', p3)
        a.body(n, [(*p0, 12, 11), (*p1, 9, 8.4)], 'skin'); a.body(n + '_mid', [(*p1, 8.4, 8), (*p2, 6, 6)], 'skin'); a.body(n + '_tip', [(*p2, 5.6, 5.6), (*p3, 4, 4)], 'skin', t=.4)
        for q in range(3): c = lerp(p0, p1, .3 + .3 * q); a.box(n, [c[0] - 1.8, c[1] - 6.8, c[2] - 1.8], [3.6, 2.4, 3.6], 'cup'); c = lerp(p1, p2, .25 + .3 * q); a.box(n + '_mid', [c[0] - d[0] * -3.4 - 1.5, c[1] - 1.5, c[2] + d[2] * 3.4 - 1.5], [3, 3, 3], 'cup', [0, 0, 0])
        tools[i] = (p3, d)
    # Four short ones with nothing to do but carry him.
    for i, g in enumerate((38, 128, 232, 322)):
        d = (S(math.radians(g)), 0, -C(math.radians(g))); q = [(d[0] * r, y, d[2] * r) for r, y in ((9, 17), (19, 8), (28, 3.2), (35, 3), (39, 6.6))]; n = f'stub{i}'; a.bone(n, 'body', q[0]); a.body(n, [(*q[0], 13, 12), (*q[1], 10, 9), (*q[2], 7.4, 6.4)], 'skin', t=-.15); a.body(n, [(*q[2], 7, 6), (*q[3], 5, 5), (*q[4], 3, 3)], 'skin', t=.3); a.box(n, [q[2][0] - 2, .2, q[2][2] - 2], [4, 1.6, 4], 'cup')
    def at(i): p, d = tools[i]; return p[0], p[1], p[2]
    x, y, z = at(0); a.bar('tool0', (x, y - 4, z), (x, y + 6, z), 2.4, 2.4, 'rope'); a.box('tool0', [x - 4.6, y + 5, z - 1.4], [9.2, 2.4, 2.8], 'gold'); [a.box('tool0', [x - 2.4 + k * .9, y + 7 + k * 8, z - .8], [5, 8.6, 1.6], 'steel', [0, 0, -5 * k], t=.3) for k in range(3)]                 # a cutlass
    x, y, z = at(1); a.bar('tool1', (x, y - 3, z), (x, y + 27, z), 2.6, 2.6, 'iron'); a.box('tool1', [x - 6, y + 2, z - 1.2], [12, 2.4, 2.4], 'iron', t=.6); [a.horn('tool1', arc((x, y + 27, z), (m, .1, 0), (m * .5, -1, 0), 4, 3.2), 3.4, 1.8, 'iron', t=.5) for m in (1, -1)]                                       # an anchor
    x, y, z = at(2); a.bar('tool2', (x, y - 3, z), (x, y + 13, z), 2, 2, 'wood'); disc2 = [a.box('tool2', [x - 7, y + 13, z - 1.4], [14, 13, 2], 'iron', [0, 0, r0], (x, y + 19.5, z)) for r0 in (0, 45)]                                                                                            # a frying pan
    x, y, z = at(4); a.bar('tool4', (x, y - 8, z), (x, y + 24, z), 2, 2, 'wood'); a.box('tool4', [x - 5.6, y + 23, z - 1], [11.2, 2, 2], 'steel'); [a.horn('tool4', [(x + k * 4.8, y + 24, z), (x + k * 4.8, y + 31, z), (x + k * 4.8, y + 36, z)], 2, 1, 'steel', t=.5) for k in (-1, 0, 1)]                            # a trident
    x, y, z = at(5); a.box('tool5', [x - 8, y - 6, z - 2], [16, 18, 3], 'wood', t=.2); a.box('tool5', [x - 9, y - 7, z - 2.4], [18, 2.4, 3.8], 'steel'); a.box('tool5', [x - 9, y + 11, z - 2.4], [18, 2.4, 3.8], 'steel'); a.box('tool5', [x - 3, y, z - 4], [6, 6, 3], 'gold', [0, 0, 45])                             # a hatch for a shield
    x, y, z = at(6); a.bar('tool6', (x, y - 2, z), (x, y + 4, z), 3, 3, 'glass'); a.leg('tool6', (x, y + 16, z), (x, y + 4, z), 8, 8, 'glass', .2); a.box('tool6', [x - 2, y + 16, z - 2], [4, 5, 4], 'glass'); a.box('tool6', [x - 3.4, y + 8, z - 4.6], [6.8, 5, 1], 'pale')                                    # a bottle
    for i in (3, 7): x, y, z = at(i); a.horn(f'tool{i}', arc((x, y, z), (tools[i][1][0], 0, tools[i][1][2]), (tools[i][1][0] * .3, 1, tools[i][1][2]), 4, 3), 3.6, 1.6, 'skin')
    u, w = TAU / 3, TAU / 1.; M = {}
    def wave(w, k): return {**{(f'stub{i}', R): (lambda i: lambda t: (0, k * .9 * S(w * t + i * 1.57), 0))(i) for i in range(4)}, **{(f'arm{i}', R): (lambda i: lambda t: (k * .5 * S(w * t + i * 1.1), k * .6 * C(w * t + i), 0))(i) for i in range(8)}, **{(f'arm{i}_mid', R): (lambda i: lambda t: (k * S(w * t + i * 1.1 - .7), 0, k * .6 * C(w * t + i)))(i) for i in range(8)}, **{(f'arm{i}_tip', R): (lambda i: lambda t: (k * 1.3 * S(w * t + i * 1.1 - 1.4), 0, k * C(w * t + i - .7)))(i) for i in range(8)}}
    face = {('mantle', Z): lambda t: (1 + .025 * S(u * t), 1 + .03 * S(u * t + .5), 1 + .025 * S(u * t)), ('hat', R): lambda t: (2 * S(u * t), 0, 3 * S(u * t + 1)), ('siphon', Z): lambda t: (1, 1 + .1 * S(2 * u * t), 1 + .1 * S(2 * u * t))}
    M['idle'] = clip(3, True, {**wave(u, 6), **face, ('body', P): lambda t: (0, .8 * S(u * t), 0)}, .15); M['walk'] = clip(1, True, {**wave(w, 13), **face, ('body', P): lambda t: (0, 1.6 * S(2 * w * t), 0), ('body', R): lambda t: (3, 0, 3 * S(w * t)), ('mantle', R): lambda t: (-4 + 2 * S(2 * w * t), 0, 0)}, .1)
    def swing(i, t0, t1, t2, k=1.):  # lift over the head, then down in front
        m = 1 if i < 4 else -1; up = lambda t: hold(t, t0, t1 - .08, t1 - .04, t1 + .06); dn = lambda t: hump(t, t1 - .04, t1 + .08, t2)
        return {(f'arm{i}', R): lambda t: (30 * up(t) - 24 * dn(t), m * 34 * dn(t), 0), (f'arm{i}_mid', R): lambda t: (26 * up(t) - 40 * k * dn(t), 0, 0), (f'arm{i}_tip', R): lambda t: (34 * up(t) - 62 * k * dn(t), 0, 0)}
    base = {**wave(u, 3), **face}
    M['cutlass'] = act(1.1, {**base, **swing(0, 0, .6, 1.05), ('body', R): lambda t: (0, -12 * hold(t, 0, .4, .5, .6) + 16 * hump(t, .55, .7, 1.1), 0)}); M['trident'] = act(1.2, {**base, **swing(4, 0, .7, 1.15, 1.2), ('body', R): lambda t: (0, 12 * hold(t, 0, .5, .6, .7) - 18 * hump(t, .62, .78, 1.2), 0)})
    M['anchor'] = act(1.7, {**base, **swing(1, 0, 1.05, 1.65, 1.3), ('body', R): lambda t: (0, -40 * hold(t, .1, .8, .95, 1.1) + 44 * hump(t, .98, 1.15, 1.7), 0), ('body', P): lambda t: (0, 4 * hold(t, .2, .8, .95, 1.1) - 3 * hump(t, 1, 1.14, 1.5), 0)})
    M['flurry'] = act(2.8, {**base, **swing(0, 0, .5, .8), **swing(4, .4, .95, 1.25), **swing(2, .9, 1.4, 1.7), **swing(6, 1.3, 1.85, 2.15), **swing(1, 1.6, 2.35, 2.75, 1.3)})
    M['ink'] = act(1.4, {**base, ('mantle', Z): lambda t: (1 + .2 * hold(t, 0, .5, .6, .7) - .14 * hump(t, .6, .75, 1.3),) * 3, ('body', R): lambda t: (12 * hold(t, .1, .5, .6, .7) - 20 * hump(t, .6, .76, 1.3), 0, 0), ('siphon', Z): lambda t: (1 + .5 * hump(t, .55, .7, 1.1),) * 3})
    d = lambda t: hold(t, 0, .3, 2.9, 3.4)
    M['stunned'] = act(3.4, {**wave(TAU / 1.2, 4), ('body', P): lambda t: (0, -9 * d(t), 0), ('mantle', R): lambda t: ((22 + 6 * S(t * 5)) * d(t), 0, 14 * C(t * 5) * d(t)), ('hat', P): lambda t: (0, 6 * hump(t, 0, .2, .5), -4 * d(t)), ('hat', R): lambda t: (26 * d(t), 0, 10 * d(t)), ('eye_{s}', R): lambda t: (0, 0, 16 * S(t * 9) * d(t)), **{(f'arm{i}', R): (lambda i: lambda t: (0, 12 * S(t * 4 + i) * d(t), 0))(i) for i in range(8)}})
    M['arrive'] = act(2., {**wave(w, 10), **face, ('root', P): lambda t: (0, -76 * (1 - ease(t, 0, 1.)), 0), ('body', R): lambda t: (0, 220 * (1 - ease(t, 0, 1.3)), 0)})
    M['death'] = act(3., {**wave(w, 4), ('body', P): lambda t: (0, 8 * hump(t, 0, .4, .9) - 14 * ease(t, .8, 1.6), 0), ('mantle', R): lambda t: (0, 0, 58 * ease(t, .8, 1.6)), ('mantle', Z): lambda t: (1 + .1 * ease(t, .8, 1.6), 1 - .35 * ease(t, .8, 1.8), 1 + .1 * ease(t, .8, 1.6)), ('hat', P): lambda t: (16 * ease(t, .9, 1.7), -6 * ease(t, 1, 1.7), 0)})
    ends = {f'tool{i}': i for i in (0, 1, 2, 4, 5, 6)}
    # Which tools it still has: one bit each for cutlass, anchor, pan, trident, hatch, bottle.
    for k in range(64): M[f'wear_{k}'] = clip(1, True, {(b, Z): (lambda v: lambda t: (v,) * 3)(1. if k >> n & 1 else .001) for n, b in enumerate(ends)}, 1)
    return a, M

# ---------------------------------------------------------------- Chip: a beaver with planning permission
def chip():
    a = Sculpt({**BASE, 'fur': ('fur', ramp('24120a 42230f 663a1a 8c5428 b0743c d0985c ecc490')), 'pale': ('fur', ramp('6a4424 926238 b88652 d8ac78 f0d0a4 fff0d4')), 'tail': ('scale', ramp('1e1614 322624 4a3a36 65524c 836e66 a89288')), 'tooth': ('plate', ramp('8a4a10 c0741c ec9c34 ffc060 ffe2a0')), 'skin': ('plate', ramp('1c1412 32241f 4c382f 6a5042 8c6e5c')),
                'hat': ('plate', ramp('7a4c04 b87c08 f0b010 ffd23c fff088 fffbd8')), 'vest': ('plate', ramp('7a2c04 b84a08 f0700c ff9434 ffc07c ffe8cc')), 'strip': ('glow', ramp('a8b0a0 d4dccc f4fcec ffffff')), 'wood': ('bark', ramp('2c1a10 4c2e1a 704628 966440 bc885c dcb084')), 'cut': ('ring', ramp('8a5c30 b4844c d8ac70 f0cc98 ffe8c4')), 'eye': ('eye', ramp('0a0604 20140c 3c2818 ffffff ffffff')), 'steel': ('plate', ramp('2c3440 4c5868 7c8a98 b0bcc6 dce4ea ffffff')), 'paper': ('plate', ramp('1c4c8c 2c6cb8 4890dc 90c4f4 e4f4ff'))})
    a.bone('root'); a.bone('body', 'root', (0, 14, 4)); a.bone('chest', 'body', (0, 24, 2)); a.bone('head', 'chest', (0, 40, -2)); a.bone('jaw', 'head', (0, 39, -12)); a.bone('hat', 'head', (0, 55, -3)); a.bone('tail', 'body', (0, 10, 16)); a.bone('tail2', 'tail', (0, 6, 28)); a.bone('arm_{s}', 'chest', (14, 33, -4)); a.bone('arm_{s}_low', 'arm_{s}', (18, 24, -9)); a.bone('leg_{s}', 'root', (10, 12, 2)); a.bone('log', 'arm_r_low', (-14, 20, -20))
    a.leg('body', (0, 24, 3), (0, 6, 3), 34, 31, 'fur', .8); a.leg('chest', (0, 38, 1), (0, 22, 2), 31, 27, 'fur', .8); a.box('body', [-10, 7, -14.6], [20, 15, 4], 'pale'); a.box('chest', [-9, 22, -13.6], [18, 12, 4], 'pale', t=.2)
    for s, m in (('l', 1), ('r', -1)): a.box('chest', [8.6 if m > 0 else -17, 20, -14.4], [8.4, 18, 30], 'vest'); a.box('chest', [8.4 if m > 0 else -17.3, 27, -14.8], [8.9, 3, 30.8], 'strip')
    a.box('chest', [-15, 20, 14], [30, 18, 2.6], 'vest'); a.box('chest', [-15.4, 27, 14.6], [30.8, 3, 2.6], 'strip')
    a.leg('head', (0, 54, -3), (0, 38, -3), 25, 23, 'fur', .6); a.body('head', [(0, 43, -12, 19, 11), (0, 42, -19, 15, 9)], 'pale'); a.box('head', [-3.6, 45, -22], [7.2, 4, 3], 'skin'); a.box('head', [6.8, 46.8, -15], [4.4, 5, 2], 'skin', both=True, t=-2); a.box('head', [7.4, 49.6, -15.6], [1.6, 1.6, 1], 'eye', both=True, slit=0); a.box('head', [6, 51.4, -15.4], [6, 2, 3], 'fur', [0, 0, -12], both=True, t=1.4); a.box('head', [11, 50, 0], [5, 6, 3], 'fur', [0, -20, 20], both=True, t=.6)
    a.box('head', [-3.9, 31, -24.4], [3.7, 8, 2], 'tooth', t=.4); a.box('head', [.2, 31, -24.4], [3.7, 8, 2], 'tooth', t=.4); a.box('jaw', [-6, 35.4, -18], [12, 4, 9], 'pale', t=-.6); [a.horn('head', arc((8, 42 + k * 1.6, -17), (1, .1 * k, -.2), (1, -.3, .1), 3, 2.6), .7, .4, 'pale', both=True) for k in (0, 1)]
    a.box('hat', [-14, 53, -17], [28, 2, 30], 'hat'); a.leg('hat', (0, 62, -3), (0, 55, -3), 24, 23, 'hat', .2); a.box('hat', [-2, 55, -15.4], [4, 9.4, 25], 'hat', t=1); a.box('hat', [-4, 57, -15.6], [8, 4, 1], 'paper', t=1); a.bar('hat', (13, 57, 0), (14.5, 58, -12), 1.6, 1.6, 'wood'); a.box('hat', [13.6, 57.2, -14], [1.8, 1.8, 2.4], 'skin')
    for w, z0, l, b in ((13, 15, 14, 'tail'), (19, 26, 9, 'tail2'), (22, 33, 10, 'tail2'), (16, 42, 5, 'tail2')): a.box(b, [-w / 2, 4, z0], [w, 4.6, l + .6], 'tail', [0, 0, 0], t=.2)
    for s, m in (('l', 1), ('r', -1)):
        a.leg(f'arm_{s}', (14 * m, 35, -3), (18 * m, 23, -9), 11, 11, 'fur', .8); a.bar(f'arm_{s}_low', (18 * m, 25, -8), (14 * m, 20, -19), 9, 9, 'fur', .8); [a.horn(f'arm_{s}_low', arc((14 * m + k, 20, -19), (0, -.1, -1), (0, -1, -.5), 3, 1.8), 2.2, 1, 'claw') for k in (-3, 0, 3)]
        a.leg(f'leg_{s}', (10 * m, 15, 2), (11 * m, 3, 1), 13, 14, 'fur', .6); a.box(f'leg_{s}', [11 * m - 6.6, 0, -13], [13.2, 4, 18], 'skin'); [a.horn(f'leg_{s}', arc((11 * m + k, 2.4, -12), (0, .1, -1), (0, -.7, -1), 3, 1.9), 2.4, 1, 'claw') for k in (-4, 0, 4)]
    a.body('log', [(-34, 20, -22, 11, 11), (10, 20, -22, 11, 11)], 'wood'); [a.box('log', [xx, 15.4, -26.6], [1, 9.2, 9.2], 'cut') for xx in (-36.3, 11.3)]; a.horn('log', arc((-22, 25, -22), (-.3, 1, 0), (.4, 1, -.3), 3, 3), 3, 2, 'wood'); a.leaves('log', [-27, 32, -26], [8, 5, 7], 'moss')
    a.bar('chest', (9, 26, 17), (-5, 42, 19), 5, 5, 'paper', .5); a.bar('body', (-17, 17, -2), (-17, 17, 6), 3, 3, 'skin'); a.bar('body', (-19, 19, 0), (-19, 5, 1), 2, 2, 'wood'); a.box('body', [-21, 16.6, -4], [4, 4, 9], 'steel')
    u, w = TAU / 3, TAU / .9; M = {}
    al = {('tail', R): lambda t: (3 * S(u * t), 6 * S(u * t), 0), ('tail2', R): lambda t: (5 * S(u * t - .7), 5 * S(u * t - .8), 0), ('head', R): lambda t: (1.5 * S(u * t), 6 * S(u * t + .6), 0), ('jaw', R): lambda t: (3 + 3 * S(4 * u * t), 0, 0), ('chest', R): lambda t: (1.4 * S(u * t), 0, 0)}
    M['idle'] = clip(3, True, {**al, ('arm_{s}', R): lambda t: (3 * S(u * t), 0, 3)}, .15)
    M['walk'] = clip(.9, True, {**al, ('root', R): lambda t: (0, 0, 7 * S(w * t)), ('leg_l', R): lambda t: (30 * S(w * t + 1.57), 0, 0), ('leg_r', R): lambda t: (-30 * S(w * t + 1.57), 0, 0), ('root', P): lambda t: (0, 1.4 * abs(S(w * t)), 0), ('tail', R): lambda t: (8 * abs(S(w * t)), -12 * S(w * t), 0), ('arm_l', R): lambda t: (-22 * S(w * t + 1.57), 0, 0)}, .09)
    M['swing'] = act(1.3, {**al, ('chest', R): lambda t: (0, -62 * hold(t, .05, .45, .55, .66) + 84 * hump(t, .55, .75, 1.3), 0), ('arm_r', R): lambda t: (26 * hold(t, .1, .5, .9, 1.2), 0, 0), ('root', P): lambda t: (0, 0, -4 * hump(t, .5, .7, 1.2))})
    M['throw'] = act(1.4, {**al, ('arm_{s}', R): lambda t: (-150 * hold(t, .05, .5, .64, .76) + 40 * hump(t, .66, .82, 1.3), 0, 0), ('chest', R): lambda t: (-18 * hold(t, .05, .5, .64, .74) + 24 * hump(t, .66, .82, 1.4), 0, 0), ('log', Z): lambda t: (1. if t < .78 or t > 1.25 else .001,) * 3})
    M['slap'] = act(1.5, {**al, ('tail', R): lambda t: (-84 * hold(t, .1, .7, .82, .92) + 8 * hump(t, .88, .98, 1.3), 0, 0), ('tail2', R): lambda t: (-30 * hold(t, .1, .7, .82, .94) + 10 * hump(t, .88, 1, 1.3), 0, 0), ('chest', R): lambda t: (18 * hold(t, .1, .6, .8, .9), 0, 0), ('root', P): lambda t: (0, 3 * hold(t, .3, .7, .8, .9), 0)})
    M['build'] = act(1.6, {**al, ('chest', R): lambda t: (34 * hold(t, .1, .4, 1.3, 1.6), 0, 0), ('head', R): lambda t: (-16 * hold(t, .1, .4, 1.3, 1.6) + 9 * S(t * 24) * hold(t, .3, .5, 1.2, 1.4), 0, 0), ('arm_l', R): lambda t: (-34 * abs(S(t * 12)) * hold(t, .2, .4, 1.2, 1.5), 0, 0), ('jaw', R): lambda t: (18 * abs(S(t * 20)) * hold(t, .3, .5, 1.2, 1.4), 0, 0)})
    M['timber'] = act(1.6, {**al, ('head', R): lambda t: (-26 * hold(t, .1, .4, 1.2, 1.5), 0, 0), ('jaw', R): lambda t: (34 * hold(t, .2, .5, 1.1, 1.3), 0, 0), ('arm_l', R): lambda t: (-120 * hold(t, .1, .4, 1.2, 1.5), 0, 34 * hold(t, .1, .4, 1.2, 1.5))})
    d = lambda t: hold(t, 0, .3, 2.9, 3.4)
    M['stunned'] = act(3.4, {**al, ('root', R): lambda t: (-20 * d(t), 0, 6 * S(t * 4) * d(t)), ('root', P): lambda t: (0, 2 * d(t), 6 * d(t)), ('head', R): lambda t: (10 * d(t), 14 * S(t * 5) * d(t), 14 * C(t * 5) * d(t)), ('hat', R): lambda t: (34 * d(t), 0, 12 * S(t * 5) * d(t)), ('hat', P): lambda t: (0, 0, -4 * d(t)), ('arm_{s}', R): lambda t: (20 * d(t), 0, 24 * d(t)), ('leg_{s}', R): lambda t: (-50 * d(t), 0, 10 * d(t)), ('jaw', R): lambda t: (22 * d(t), 0, 0)})
    M['arrive'] = act(2., {**al, ('root', P): lambda t: (0, -70 + 84 * ease(t, 0, .7) - 14 * ease(t, .7, 1), 0), ('tail', R): lambda t: (-50 * hold(t, 1, 1.2, 1.3, 1.45), 0, 0), ('arm_l', R): lambda t: (-130 * hold(t, .9, 1.2, 1.6, 1.9), 0, 0)})
    M['death'] = act(3., {('root', R): lambda t: (-88 * ease(t, .6, 1.3), 0, 0), ('root', P): lambda t: (0, 15 * ease(t, .6, 1.3), 0), ('hat', P): lambda t: (0, 12 * hump(t, .6, .9, 1.4) - 2 * ease(t, 1, 1.5), -14 * ease(t, .7, 1.4)), ('arm_{s}', R): lambda t: (-40 * hump(t, 0, .4, 1), 0, 70 * ease(t, .8, 1.4)), ('leg_{s}', R): lambda t: (10 * S(t * 12) * (1 - ease(t, 1.4, 2)), 0, 0), ('tail', R): lambda t: (80 * ease(t, .6, 1.2), 0, 0)})
    return a, M

def logjam():
    """A piece of his dam: three stacked logs and the mud between them."""
    a = Sculpt({**BASE, 'wood': ('bark', ramp('2c1a10 4c2e1a 704628 966440 bc885c dcb084')), 'cut': ('ring', ramp('8a5c30 b4844c d8ac70 f0cc98 ffe8c4')), 'mud': ('plate', ramp('1e1610 32251a 4a3828 645038 806a4c'))})
    a.bone('root'); a.bone('wall', 'root', (0, 0, 0))
    for i, (y, x, l, zz) in enumerate(((6, 0, 48, 2), (6, 2, 44, -7), (16, -2, 46, -2), (25, 1, 42, -3))): a.body('wall', [(x - l / 2, y, zz, 11, 11), (x + l / 2, y, zz, 11, 11)], 'wood', t=.2 * (i % 3)); [a.box('wall', [xx - .5, y - 4.6, zz - 4.6], [1, 9.2, 9.2], 'cut') for xx in (x - l / 2 - 1.3, x + l / 2 + 1.3)]
    for x, y, w in ((-14, 10, 12), (6, 11, 14), (-4, 20, 13), (14, 20, 8)): a.box('wall', [x - w / 2, y, -7], [w, 3, 11], 'mud', [8, 0, 4])
    for x in (-18, 17): a.post('wall', (x, 33, 5), (x, 0, 7), 4.4, 4.4, 'wood', .2, t=-.5); a.post('wall', (x, 33, 5), (x * 1.02, 30, 5), 4.6, 4.6, 'cut', .3)
    for x, y, z in ((-9, 29.6, -5), (10, 29, -6)): a.leaves('wall', [x - 4, y, z], [9, 4, 7], 'moss')
    return a, {'idle': clip(1, True, {('wall', P): lambda t: (0, 0, 0)}, 1), 'rise': act(.5, {('wall', P): lambda t: (0, -36 * (1 - ease(t, 0, .4)), 0), ('wall', R): lambda t: (0, 0, 5 * S(t * 30) * (1 - t / .5))})}

# ---------------------------------------------------------------- Meltdown: a snowman who comes apart and is fine with it
def snow_mats(): return {'snow': ('fur', ramp('6c86ac 92acd0 b6cce6 d6e6f4 ecf5fb fafdff ffffff')), 'pack': ('plate', ramp('7c98bc a4bedc c8dcee e2eef8 f4fafd ffffff')), 'coal': ('plate', ramp('08080c 16161e 282834 40404e 60606e')), 'carrot': ('horn', ramp('8c3404 c85808 f48018 ffa848 ffd08c')), 'twig': ('bark', ramp('1e1410 36241a 543a28 76563c 9a7856')), 'hat': ('plate', ramp('0c0a14 1a1826 2c2a3c 444256 646278')), 'band': ('plate', ramp('3c0c4c 641c7c 9434b0 c460dc eca4fc')), 'ember': ('glow', ramp('c83804 ff7010 ffa830 ffe080 fffbd8')), 'cloth': ('fur', ramp('0c3c2c 186048 2a8c68 50b890 8ce0bc d4fce8')), 'ice': ICE}
def ball(a, b, y, r, mat='snow'):
    """A rolled snowball of radius r standing on y."""
    for k, (w, h) in enumerate(((2, 1.16), (1.84, 1.5), (1.5, 1.84), (1.16, 2))): a.leg(b, (0, y + r + h * r / 2, 0), (0, y + r - h * r / 2, 0), w * r, w * r, mat, 0, t=.1 * k)
def meltdown():
    a = Sculpt(snow_mats()); a.bone('root'); a.bone('base', 'root', (0, 0, 0)); a.bone('middle', 'base', (0, 30, 0)); a.bone('head', 'middle', (0, 54, 0)); a.bone('hat', 'head', (0, 72, 0)); a.bone('arm_{s}', 'middle', (13, 45, 0)); a.bone('arm_{s}_low', 'arm_{s}', (26, 52, -3)); a.bone('jaw', 'head', (0, 60, -9))
    ball(a, 'base', 0, 18); ball(a, 'middle', 29, 14.4); ball(a, 'head', 53, 11)
    for y, z in ((36, -14.4), (43, -15), (50, -13)): a.box('middle', [-1.8, y, z - .8], [3.6, 3.6, 2.4], 'coal', [0, 0, 20])
    for m in (1, -1): a.box('head', [4.6 * m - 2.2, 65, -11.8], [4.4, 4.6, 2.4], 'coal', [0, 0, 12 * m]); a.box('head', [4.6 * m - 1, 66, -12.4], [2, 2.2, 1.4], 'ember'); a.box('head', [4.6 * m - 3, 69.4, -12.2], [6, 1.6, 2], 'twig', [0, 0, -18 * m])
    a.horn('head', [(0, 64.4, -11), (0, 64, -15), (.4, 63.4, -19), (1, 62.4, -23)], 4, 1.2, 'carrot'); a.box('head', [-6, 57.6, -11.6], [12, 4, 2], 'coal'); [a.box('head', [x - 1, 58.8 + abs(x) * .22, -12.4], [2, 2.6, 1.6], 'ice') for x in (-4.6, -1.6, 1.6, 4.6)]; a.box('jaw', [-5.6, 55.6, -12], [11.2, 2.4, 3], 'pack')
    a.leg('middle', (0, 56, 0), (0, 52, 0), 22, 21, 'cloth', .2); a.box('middle', [5, 36, -15.6], [6, 17, 2.4], 'cloth', [-4, 0, 8]); a.box('middle', [-8, 38, 12.6], [6, 15, 2.4], 'cloth', [5, 0, 6])
    disc(a, 'hat', 72.4, 2, 29, 'hat'); a.leg('hat', (0, 90, 0), (0, 74, 0), 19, 18, 'hat', .3); a.leg('hat', (0, 78, 0), (0, 74.4, 0), 19.8, 18.8, 'band', .2); a.box('hat', [4, 75, -11], [5, 6, 1.4], 'band', [0, 0, 20], t=1.4); a.box('hat', [-9, 84, -9.8], [4, 5, 1], 'snow')
    for s, m in (('l', 1), ('r', -1)):
        a.horn(f'arm_{s}', [(13 * m, 45, 0), (20 * m, 49, -1), (26 * m, 52, -3)], 4, 3.2, 'twig'); a.horn(f'arm_{s}_low', [(26 * m, 52, -3), (31 * m, 50, -9), (35 * m, 49, -16)], 3.2, 2.2, 'twig'); [a.horn(f'arm_{s}_low', arc((35 * m, 49, -16), d, e, 3, 2.4), 1.8, 1, 'twig') for d, e in (((.8 * m, .5, -.6), (.6 * m, 1, -.5)), ((.1 * m, .1, -1), (0, -.3, -1)), ((-.7 * m, .3, -.8), (-.8 * m, -.2, -.7)))]; a.horn(f'arm_{s}', arc((20 * m, 49, -1), (.2 * m, 1, .3), (.6 * m, 1, .2), 3, 2), 1.6, .8, 'twig')
    u, w = TAU / 2.8, TAU / .8; M = {}
    al = {('head', R): lambda t: (2 * S(u * t), 10 * S(u * t + .6), 4 * S(u * t)), ('hat', R): lambda t: (0, 0, 4 * S(u * t - .6)), ('arm_{s}', R): lambda t: (4 * S(u * t), 0, 5 * S(u * t + .5)), ('middle', R): lambda t: (0, 0, 2 * S(u * t)), ('jaw', R): lambda t: (5 + 4 * S(2 * u * t), 0, 0)}
    M['idle'] = clip(2.8, True, {**al, ('base', Z): lambda t: (1 + .02 * S(u * t), 1 - .02 * S(u * t), 1 + .02 * S(u * t))}, .14)
    M['walk'] = clip(.8, True, {**al, ('root', P): lambda t: (0, 7 * abs(S(w * t / 2)), 0), ('base', Z): lambda t: (1 + .09 * abs(C(w * t / 2)), 1 - .12 * abs(C(w * t / 2)), 1 + .09 * abs(C(w * t / 2))), ('middle', P): lambda t: (0, 2 * S(w * t - 1), 0), ('head', P): lambda t: (0, 2.6 * S(w * t - 1.6), 0), ('middle', R): lambda t: (6, 0, 0), ('hat', P): lambda t: (0, 2 * max(0, S(w * t - 2)), 0)}, .05)
    M['swat'] = act(1., {**al, ('arm_l', R): lambda t: (0, 50 * hold(t, .05, .35, .45, .55) - 76 * hump(t, .42, .6, 1), 0), ('middle', R): lambda t: (0, 40 * hold(t, .05, .35, .45, .55) - 50 * hump(t, .42, .6, 1), 0)})
    M['pelt'] = act(1.6, {**al, ('arm_{s}', R): lambda t: (-110 * max(0, S(t * 12)) * hold(t, .2, .4, 1.3, 1.5), 0, 0), ('middle', R): lambda t: (-8 * S(t * 12) * hold(t, .2, .4, 1.3, 1.5), 0, 0)})
    M['stack'] = act(1.2, {('root', P): lambda t: (0, 34 * hump(t, .1, .55, .95), 0), ('base', Z): lambda t: (1 + .16 * hump(t, .9, 1, 1.2) + .12 * hump(t, 0, .15, .3),) * 1 + (1 - .2 * hump(t, .9, 1, 1.2) - .18 * hump(t, 0, .15, .3),) + (1 + .16 * hump(t, .9, 1, 1.2) + .12 * hump(t, 0, .15, .3),), ('arm_{s}', R): lambda t: (0, 0, 50 * hump(t, .1, .5, 1))})
    M['scatter'] = act(.9, {('middle', P): lambda t: (0, 9 * hump(t, 0, .3, .6), 0), ('head', P): lambda t: (0, 16 * hump(t, .05, .4, .8), 0), ('hat', P): lambda t: (0, 10 * hump(t, .1, .5, .9), 0), ('root', R): lambda t: (0, 4 * S(t * 50) * hold(t, 0, .2, .6, .9), 0)})
    d = lambda t: hold(t, 0, .4, 3.4, 4)
    M['stunned'] = act(4., {('base', Z): lambda t: (1 + .26 * d(t), 1 - .36 * d(t), 1 + .26 * d(t)), ('middle', Z): lambda t: (1 + .05 * S(t * 4) * d(t),) * 3, ('middle', R): lambda t: (9 * S(t * 3) * d(t), 0, 12 * C(t * 3) * d(t)), ('head', R): lambda t: (16 * d(t), 0, 16 * S(t * 4) * d(t)), ('arm_{s}', R): lambda t: (0, 0, -54 * d(t)), ('hat', R): lambda t: (20 * d(t), 0, -14 * d(t)), ('jaw', R): lambda t: (26 * d(t), 0, 0)})
    M['apart'] = clip(1, True, {('base', Z): lambda t: (.001,) * 3}, 1); M['arrive'] = act(2., {('base', P): lambda t: (0, -40 * (1 - ease(t, 0, .6)), 0), ('middle', P): lambda t: (0, 60 * (1 - ease(t, .5, 1.)) - 100 * (1 - ease(t, .3, .5)), 0), ('head', P): lambda t: (0, 60 * (1 - ease(t, .9, 1.4)) - 160 * (1 - ease(t, .7, .9)), 0), ('hat', P): lambda t: (0, 50 * (1 - ease(t, 1.3, 1.7)), 0), ('hat', Z): lambda t: (max(.001, ease(t, 1.2, 1.3)),) * 3, ('head', R): lambda t: (0, 360 * ease(t, .9, 1.6), 0)})
    M['death'] = act(3., {('base', Z): lambda t: (1 + .7 * ease(t, .2, 2.4), max(.05, 1 - .95 * ease(t, .2, 2.4)), 1 + .7 * ease(t, .2, 2.4)), ('middle', Z): lambda t: (1 + .2 * ease(t, .6, 2.4), max(.06, 1 - .6 * ease(t, .6, 2.4)), 1 + .2 * ease(t, .6, 2.4)), ('middle', P): lambda t: (0, -27 * ease(t, .2, 2.4), 0), ('head', P): lambda t: (0, -13 * ease(t, .6, 2.4), 0), ('arm_{s}', R): lambda t: (0, 0, -60 * ease(t, .4, 1.4)), ('jaw', R): lambda t: (34 * ease(t, .1, .5), 0, 0), ('hat', R): lambda t: (0, 0, 20 * ease(t, 1.4, 2.4))})
    return a, M
def snowball():
    """A rolling third of him, with one coal eye."""
    a = Sculpt(snow_mats()); a.bone('root'); a.bone('ball', 'root', (0, 13, 0)); ball(a, 'ball', 0, 13)
    for m in (1, -1): a.box('ball', [5 * m - 2, 15, -14], [4, 4.4, 2.4], 'coal', [0, 0, 14 * m]); a.box('ball', [5 * m - .9, 16, -14.6], [1.8, 2, 1.4], 'ember')
    a.box('ball', [-5, 8.6, -13.6], [10, 3, 2], 'coal'); [a.box('ball', [x - .8, 9.8, -14.2], [1.6, 2, 1.4], 'ice') for x in (-3, 0, 3)]; a.horn('ball', arc((9, 20, 3), (1, 1, 0), (1, .2, -.4), 4, 2.6), 2, .9, 'twig')
    return a, {'idle': clip(1, True, {('ball', Z): lambda t: (1 + .03 * S(TAU * t), 1 - .03 * S(TAU * t), 1)}, .1), 'walk': clip(.7, True, {('ball', R): lambda t: (360 * t / .7, 0, 0)}, .05)}

# ---------------------------------------------------------------- Nightcap: an anglerfish who sells light by the minute
def nightcap():
    a = Sculpt({**BASE, 'hide': ('scale', ramp('08060e 120e1c 1e182e 2e2644 42385e 5c5080 8478a8')), 'belly': ('plate', ramp('1a1424 2c2238 443452 62506e 8a7490 b8a0b4')), 'web': ('web', ramp('14203c 203c64 2e6490 4494bc 78c8dc c4f4f4')), 'ray': ('horn', ramp('18142a 2c2648 48406c 6c6494 9c94bc d0ccE4'.replace('E4', 'e4'))), 'tooth': ('horn', ramp('5c7c7c 8cb0ac b8d8d0 dcf0e8 f4fffa ffffff')), 'gum': ('plate', ramp('2c0424 500c3c 7c1c58 a83c78 d470a0 f8b4cc')),
                'lure': ('glow', ramp('d87008 f89c10 ffbc24 ffd848 fff0a0')), 'dot': ('glow', ramp('107898 20b4cc 58e4ec b4fcf8 ffffff')), 'eye': ('eye', ramp('08140c 4c7c64 a4e4c0 e4fff0 ffffff')), 'throat': ('plate', ramp('08020a 140614 240a20 3c1230')), 'cloth': ('fur', ramp('141c44 24306c 3c4c9c 6478c8 9cacec dce4ff'))})
    y = 24; a.bone('root'); a.bone('body', 'root', (0, y, 0)); a.bone('head', 'body', (0, y, -4)); a.bone('jaw', 'head', (0, 16, -4)); a.bone('rod', 'head', (0, 42, -12)); a.bone('rod2', 'rod', (0, 62, -22)); a.bone('lure', 'rod2', (0, 58, -44)); a.bone('seg1', 'body', (0, y, 18)); a.bone('tail', 'seg1', (0, y, 30)); a.bone('fin_{s}', 'body', (16, 20, 6)); a.bone('cap', 'head', (0, 41, 2))
    a.body('body', [(0, y, -6, 38, 40), (0, y + .6, 8, 35, 36), (0, y, 20, 22, 23)], 'hide'); a.body('seg1', [(0, y, 18, 21, 21), (0, y, 32, 10, 13)], 'hide'); a.body('head', [(0, 32, -4, 37, 25), (0, 32, -16, 33, 19), (0, 29, -24, 26, 11)], 'hide', t=.2)
    a.box('head', [-15, 23, -24], [30, 2, 22], 'gum'); a.box('head', [-16, 8, -6], [32, 18, 2], 'throat'); a.body('jaw', [(0, 11, -4, 38, 17), (0, 8, -18, 36, 13), (0, 9, -28, 29, 8)], 'hide', t=-.2); a.box('jaw', [-15, 14, -28], [30, 1.8, 24], 'gum', t=-.4); a.body('jaw', [(0, 3.6, -6, 26, 9), (0, 3, -20, 25, 6)], 'belly', t=-.3)
    for i in range(9): x = -14 + i * 3.5; l = (7, 10, 6, 12, 8, 11, 6, 10, 7)[i]; zz = -27.4 + abs(x) * .22; a.horn('head', [(x, 25, zz), (x * 1.04, 25 - l * .6, zz - .6), (x, 25 - l, zz + .8)], 1.9, .7, 'tooth')
    for i in range(10): x = -15 + i * 3.33; l = (8, 13, 7, 11, 15, 8, 14, 7, 12, 8)[i]; zz = -30 + abs(x) * .2; a.horn('jaw', [(x, 13, zz), (x * 1.06, 13 + l * .6, zz - 1), (x, 13 + l, zz + .6)], 2, .7, 'tooth')
    a.box('head', [14.6, 32, -18], [5, 6.4, 7], 'hide', [0, -14, 0], both=True, t=.8); a.box('head', [17.2, 33, -17.4], [3.4, 4.6, 5.2], 'eye', [0, -14, 0], both=True, slit=0); a.box('head', [18.6, 34.4, -17.6], [2.4, 2, 2.2], 'throat', [0, -14, 0], both=True)
    for b, x, yy, z in (('body', 18, 26, 2), ('body', 17.4, 20, 8), ('body', 17, 30, 10), ('seg1', 10, 24, 20), ('seg1', 8, 22, 26), ('head', 14, 40, -8), ('jaw', 18, 8, -12), ('jaw', 15, 6, -22)): a.box(b, [x - .8, yy, z], [2, 2.2, 2.2], 'dot', [0, 20, 30], both=True)
    # The rod bends right over its face, with the one thing down here that looks friendly.
    p = arc((0, 42, -10), (0, 1, .1), (0, .5, -1), 6, 4.4); a.horn('rod', p, 4, 2.8, 'ray'); q = arc(p[-1], (0, .3, -1), (0, -1, -.6), 7, 4); a.by['rod2']['pivot'] = list(p[-1]); a.horn('rod2', q, 2.8, 1.6, 'ray'); x, yy, z = q[-1]; a.by['lure']['pivot'] = [x, yy, z]
    a.box('lure', [-4.4, yy - 9, z - 4.4], [8.8, 8.8, 8.8], 'lure', [0, 45, 0]); a.box('lure', [-3.6, yy - 10.2, z - 3.6], [7.2, 11.2, 7.2], 'lure'); [a.box('lure', [-3, yy - 14, z - .2], [6, 6, .4], 'web', [0, r0, 0], [0, yy, z], rays=2) for r0 in (0, 90)]; a.box('lure', [-2, yy - .6, z - 2], [4, 2.4, 4], 'ray', t=1)
    for g, h in ((-10, 15), (4, 19), (18, 15), (30, 10)): r = math.radians(g); d = (0, C(r), S(r)); o = (0, 42 - max(0, g) * .2, -2 + g * .5); a.horn('body', arc(o, d, (0, d[1], d[2] + .6), 4, h / 4), 2.2, .8, 'ray'); a.box('body', [-.2, o[1] - 1, o[2]], [.4, h * .8, 8], 'web', [-g - 10, 0, 0], o, rays=2)
    for g, l in ((64, 15), (36, 20), (10, 18), (-16, 18), (-42, 20), (-66, 14)): r = math.radians(g); d = (0, S(r), C(r)); a.horn('tail', arc((0, y, 31), d, d, 4, l / 4), 2, .8, 'ray'); a.box('tail', [-.2, y - 3, 33], [.4, 6.6, l * .8], 'web', [-g + 8, 0, 0], (0, y, 31), rays=2)
    for g, l in ((-10, 15), (16, 17), (42, 13)): r = math.radians(g); a.horn('fin_{s}', [(16, 20, 6), (16 + l * C(r) * .5, 17, 6 + l * S(r) * .5), (16 + l * C(r), 12, 6 + l * S(r))], 2.2, .9, 'ray'); a.box('fin_{s}', [16, 19, 5], [l * .9, .4, 7], 'web', [0, -g, -26], (16, 20, 6), rays=2)
    # It is dressed for bed.
    a.leg('cap', (0, 45, 3), (0, 39, 3), 24, 23, 'cloth', .4, t=.8); a.body('cap', [(0, 47, 4, 19, 11), (0, 54, 10, 14, 10), (3, 56, 18, 9, 8), (7, 50, 25, 6, 6)], 'cloth'); a.box('cap', [4.6, 43, 23], [6, 6, 6], 'cloth', [20, 30, 0], t=2)
    u, w = TAU / 3.4, TAU / 1.2; M = {}
    def al(w, k): return {('seg1', R): lambda t: (0, 8 * k * S(w * t), 0), ('tail', R): lambda t: (0, 15 * k * S(w * t - .9), 0), ('fin_{s}', R): lambda t: (0, 14 * k * S(w * t), 12 * k * S(w * t + .7)), ('rod', R): lambda t: (3 * S(w * t), 4 * S(w * t + 1), 0), ('rod2', R): lambda t: (6 * S(w * t - .8), 6 * S(w * t), 0), ('lure', R): lambda t: (14 * S(w * t - 1.5), 0, 10 * S(w * t)), ('cap', R): lambda t: (2 * S(w * t - 1), 0, 3 * S(w * t))}
    M['idle'] = clip(3.4, True, {**al(u, 1), ('jaw', R): lambda t: (7 + 6 * S(u * t), 0, 0), ('body', P): lambda t: (0, 2 * S(u * t), 0)}, .17); M['walk'] = clip(1.2, True, {**al(w, 1.2), ('jaw', R): lambda t: (10 + 4 * S(w * t), 0, 0), ('body', R): lambda t: (2 * S(w * t), 5 * S(w * t + .6), 0)}, .1)
    M['bite'] = act(1.1, {**al(u, .6), ('jaw', R): lambda t: (52 * hold(t, .05, .45, .55, .66), 0, 0), ('head', R): lambda t: (-26 * hold(t, .05, .45, .55, .66), 0, 0), ('body', P): lambda t: (0, 0, 7 * hold(t, .05, .4, .5, .58) - 15 * hump(t, .5, .68, 1.1))})
    M['snuff'] = act(1.4, {**al(u, .6), ('rod', R): lambda t: (-30 * hold(t, .1, .5, .9, 1.3), 0, 0), ('lure', Z): lambda t: (max(.02, 1 + .9 * hump(t, 0, .5, .8) - ease(t, .7, .8) * (1 - ease(t, 1.3, 1.4))),) * 3, ('jaw', R): lambda t: (30 * hold(t, .2, .5, .9, 1.3), 0, 0)})
    M['flash'] = act(1.5, {**al(u, .6), ('rod', R): lambda t: (26 * hold(t, .1, .8, 1, 1.3), 0, 0), ('lure', Z): lambda t: (1 + 1.3 * ease(t, .1, .95) * (1 - ease(t, 1, 1.2)),) * 3, ('head', R): lambda t: (12 * hold(t, .1, .7, 1, 1.3), 0, 0)})
    M['hide'] = clip(1, True, {('root', P): lambda t: (0, 0, 0), ('body', Z): lambda t: (.001,) * 3}, 1)
    d = lambda t: hold(t, 0, .3, 2.9, 3.4)
    M['stunned'] = act(3.4, {**al(TAU / .9, .8), ('root', R): lambda t: (0, 0, 64 * d(t)), ('root', P): lambda t: (0, -6 * d(t), 0), ('jaw', R): lambda t: ((34 + 8 * S(t * 7)) * d(t), 0, 0), ('lure', Z): lambda t: (1 - .5 * abs(S(t * 9)) * d(t),) * 3})
    M['arrive'] = act(2., {**al(w, 1), ('body', Z): lambda t: (max(.001, ease(t, 1, 1.5)),) * 3, ('jaw', R): lambda t: (50 * hold(t, 1.3, 1.6, 1.8, 2.1), 0, 0)})
    M['death'] = act(3., {**al(w, .6), ('root', R): lambda t: (0, 0, 166 * ease(t, .3, 1.3)), ('root', P): lambda t: (0, 10 * hump(t, .2, .8, 1.6) + 14 * ease(t, .6, 1.4), 0), ('jaw', R): lambda t: (40 * ease(t, .8, 1.4), 0, 0), ('lure', Z): lambda t: (max(.02, 1 - ease(t, 1.2, 2.2)),) * 3})
    return a, M

# One of Nightcap's small lights. The true one flickers and swings like something that hangs from a fish.
def lure(true):
    a = Sculpt({'lamp': ('glow', ramp('d87008 f89c10 ffbc24 ffd848 fff0a0')), 'halo': ('glow', ramp('7a3c08 b06410 e0921c ffc040 ffe080')), 'cord': ('horn', ramp('0c1a2c 16304c 23496e 366a94 64a0c4'))})
    a.bone('root'); a.bone('lamp', 'root', (0, 7, 0)); a.body('lamp', [(0, 2.6, 0, 6, 6), (0, 6, 0, 9.4, 9.4), (0, 10, 0, 6, 6)], 'lamp', t=-.1); [a.box('lamp', [-6, 5.4, -1], [12, 1.6, 2], 'halo', [0, r, 0], [0, 6, 0]) for r in (0, 60, 120)]; a.horn('lamp', arc((0, 10, 0), (0, 1, 0), (0, .5, 1), 6, 4), 1.6, .8, 'cord')
    flick = (lambda t: (.72 + .34 * abs(S(t * 9.4)) * abs(S(t * 3.1 + .4)) + .1 * S(t * 23),) * 3) if true else (lambda t: (1 + .05 * S(t * TAU / 2),) * 3)
    return a, {'idle': clip(2, True, {('lamp', P): lambda t: (0, 1.2 * S(t * TAU / 2), 0), ('lamp', R): lambda t: (16 * S(t * TAU) if true else 0, 30 * S(t * TAU / 2), 0), ('lamp', Z): flick}, .05)}

G, I = Group('sea'), icons()
def it(id, name, kinds=''): return {id: (name, I[id], kinds)}

G.boss('gulpepper', 'Gulpepper', gulpepper, {
    **it('spit_take', 'Spit Take', 'hand'), **it('gulpepper_whisker', 'Gulpepper Whisker'), **it('second_stomach', 'Second Stomach'), **it('lucky_lure', 'Lucky Lure', 'trophy'), **it('whisker_rod', 'Whisker Rod', 'hand'), **it('hearty_gumbo', 'Hearty Gumbo')},
    [('spit_take', 1, 1), ('lucky_lure', 1, 1), ('whisker_rod', 1, 1, .15), ('gulpepper_whisker', 2, 4), ('second_stomach', 1, 3), ('minecraft:cod', 6, 12), ('minecraft:salmon', 4, 8), ('minecraft:emerald', 3, 7), ('minecraft:nautilus_shell', 1, 2, .6)],
    [shaped('whisker_rod', ['  S', ' SW', 'S W'], S='minecraft:stick', W='gulpepper_whisker'), shapeless('hearty_gumbo', 'minecraft:bowl', 'second_stomach', 'minecraft:carrot', 'minecraft:brown_mushroom', 'minecraft:kelp', count=3)])
G.boss('voltaire', 'Voltaire', voltaire, {
    **it('live_wire', 'Live Wire', 'hand'), **it('storm_jelly', 'Storm Jelly'), **it('stinging_thread', 'Stinging Thread'), **it('pocket_storm', 'Pocket Storm', 'trophy'), **it('jelly_pad', 'Jelly Pad'), **it('bottled_bolt', 'Bottled Bolt')},
    [('live_wire', 1, 1), ('pocket_storm', 1, 1), ('bottled_bolt', 1, 1, .15), ('storm_jelly', 4, 8), ('stinging_thread', 3, 6), ('minecraft:prismarine_shard', 8, 16), ('minecraft:prismarine_crystals', 6, 12), ('minecraft:heart_of_the_sea', 1, 1, .5)],
    [shapeless('jelly_pad', 'storm_jelly', 'minecraft:slime_ball', 'minecraft:kelp', count=4), shapeless('bottled_bolt', 'stinging_thread', 'minecraft:glass_bottle', 'minecraft:copper_ingot', count=2)],
    props={'jellypad': ('Jelly Pad', jellypad)})
G.boss('southpaw', 'Southpaw', southpaw, {
    **it('left_hook', 'The Left Hook', 'swords'), **it('rainbow_chitin', 'Rainbow Chitin'), **it('champions_tape', "Champion's Tape"), **it('champions_belt', "Champion's Belt", 'trophy'), **it('chitin_knuckles', 'Chitin Knuckles', 'swords'), **it('smelling_salts', 'Smelling Salts')},
    [('left_hook', 1, 1), ('champions_belt', 1, 1), ('chitin_knuckles', 1, 1, .15), ('rainbow_chitin', 5, 9), ('champions_tape', 2, 5), ('minecraft:gold_ingot', 6, 12), ('minecraft:prismarine_crystals', 3, 8), ('minecraft:bell', 1, 1, .35)],
    [shaped('chitin_knuckles', ['CCC', 'TIT'], C='rainbow_chitin', T='champions_tape', I='minecraft:iron_ingot'), shapeless('smelling_salts', 'champions_tape', 'minecraft:glass_bottle', 'minecraft:sugar', count=3)], repairs={'chitin': ['rainbow_chitin']})
G.boss('brrtha', 'Brrtha', brrtha, {
    **it('cold_shoulder', 'Cold Shoulder', 'hand'), **it('frost_wool', 'Frost Wool'), **it('glacier_shard', 'Glacier Shard'), **it('frozen_horn', 'Frozen Horn', 'trophy'), **it('brrthas_scarf', "Brrtha's Scarf"), **it('snow_globe', 'Snow Globe')},
    [('cold_shoulder', 1, 1), ('frozen_horn', 1, 1), ('brrthas_scarf', 1, 1, .15), ('frost_wool', 4, 8), ('glacier_shard', 3, 6), ('minecraft:beef', 6, 12), ('minecraft:leather', 4, 9), ('minecraft:diamond', 1, 3)],
    [shaped('brrthas_scarf', ['WWW', 'W W'], W='frost_wool'), shaped('snow_globe', [' G ', 'GSG', 'PPP'], G='minecraft:glass', S='glacier_shard', P='minecraft:spruce_planks')])
G.boss('finn', 'Finn', finn, {
    **it('thin_ice', 'Thin Ice', 'hand'), **it('icebound_tooth', 'Icebound Tooth'), **it('shark_hide', 'Frozen Shark Hide'), **it('finn_fin', 'Fin of Finn', 'trophy'), **it('ice_breaker', 'Ice Breaker', 'swords'), **it('ice_skates', 'Ice Skates', 'foot_armor')},
    [('thin_ice', 1, 1), ('finn_fin', 1, 1), ('ice_breaker', 1, 1, .15), ('icebound_tooth', 3, 6), ('shark_hide', 3, 6), ('minecraft:blue_ice', 4, 10), ('minecraft:salmon', 4, 9), ('minecraft:diamond', 1, 3)],
    [shaped('ice_breaker', [' T ', 'TTT', ' S '], T='icebound_tooth', S='minecraft:stick'), shaped('ice_skates', ['H H', 'H H', 'T T'], H='shark_hide', T='icebound_tooth')], repairs={'icebound': ['icebound_tooth'], 'shark': ['shark_hide']})
G.boss('waddlesworth', 'Waddlesworth', waddlesworth, {
    **it('royal_decree', 'Royal Decree', 'hand'), **it('royal_down', 'Royal Down', ''), **it('crown_sardine', 'Crown Sardine', ''), **it('tiny_crown', 'Tiny Crown', 'trophy'), **it('tuxedo', 'Tuxedo', 'chest_armor'), **it('sardine_sceptre', 'Sardine Sceptre', 'swords'), **it('sardine_snack', 'Tin of Sardines', '')},
    [('royal_decree', 1, 1), ('tiny_crown', 1, 1), ('sardine_sceptre', 1, 1, 0.15), ('royal_down', 5, 9), ('crown_sardine', 3, 6), ('minecraft:salmon', 5, 10), ('minecraft:gold_ingot', 4, 9), ('minecraft:diamond', 1, 3)],
    [shaped('tuxedo', ['D D', 'DID', 'DDD'], D='royal_down', I='minecraft:iron_ingot'), shaped('sardine_sceptre', [' SS', ' GS', 'G  '], S='crown_sardine', G='minecraft:gold_ingot'), shapeless('sardine_snack', 'crown_sardine', 'minecraft:iron_nugget', 'minecraft:kelp', count=3)],
    props={'penguard': ('Penguard', penguard)}, repairs={'down': ['royal_down'], 'sardine': ['crown_sardine']})
G.boss('octavian', 'Octavian', octavian, {
    **it('extra_hands', 'Extra Hands', 'hand'), **it('grumpy_ink', 'Grumpy Ink', ''), **it('suction_cup', 'Suction Cup', ''), **it('captains_hat', "The Captain's Hat", 'trophy'), **it('pocket_anchor', 'Pocket Anchor', 'axes'), **it('ink_bomb', 'Ink Bomb', ''), **it('plunger', 'Grappling Plunger', 'hand')},
    [('extra_hands', 1, 1), ('captains_hat', 1, 1), ('pocket_anchor', 1, 1, 0.15), ('grumpy_ink', 3, 6), ('suction_cup', 4, 8), ('minecraft:gold_ingot', 5, 12), ('minecraft:emerald', 3, 8), ('minecraft:trident', 1, 1, 0.1)],
    [shaped('pocket_anchor', ['IBI', ' S ', ' C '], I='minecraft:iron_ingot', B='minecraft:iron_block', S='minecraft:stick', C='suction_cup'), shapeless('ink_bomb', 'grumpy_ink', 'minecraft:glass_bottle', 'minecraft:gunpowder', count=3), shapeless('plunger', 'suction_cup', 'minecraft:stick', 'minecraft:string', count=3)],
    repairs={'iron': ['minecraft:iron_ingot']})
G.boss('chip', 'Chip', chip, {
    **it('timber', 'Timber!', 'hand'), **it('gnawed_timber', 'Gnawed Timber', ''), **it('beaver_oil', 'Beaver Oil', ''), **it('hard_hat', 'Hard Hat', 'trophy'), **it('buck_axe', 'Buck Axe', 'axes'), **it('packed_lunch', 'Packed Lunch', '')},
    [('timber', 1, 1), ('hard_hat', 1, 1), ('buck_axe', 1, 1, 0.15), ('gnawed_timber', 5, 10), ('beaver_oil', 2, 5), ('minecraft:spruce_log', 16, 32), ('minecraft:iron_ingot', 5, 10), ('minecraft:emerald', 2, 6)],
    [shaped('buck_axe', ['GI', 'GS', ' S'], G='gnawed_timber', I='minecraft:iron_ingot', S='minecraft:stick'), shapeless('packed_lunch', 'beaver_oil', 'minecraft:bread', 'minecraft:apple', 'gnawed_timber', count=3)],
    props={'logjam': ('Log Wall', logjam)}, repairs={'gnawed': ['gnawed_timber']})
G.boss('meltdown', 'Meltdown', meltdown, {
    **it('pull_yourself_together', 'Pull Yourself Together', 'hand'), **it('stubborn_snow', 'Stubborn Snow', ''), **it('coal_eye', 'Coal Eye', ''), **it('carrot_nose', 'Carrot Nose', 'trophy'), **it('carrot_rapier', 'Carrot Rapier', 'swords'), **it('avalanche_ball', 'Avalanche Ball', ''), **it('hot_cocoa', 'Hot Cocoa', '')},
    [('pull_yourself_together', 1, 1), ('carrot_nose', 1, 1), ('carrot_rapier', 1, 1, 0.15), ('stubborn_snow', 5, 9), ('coal_eye', 2, 4), ('minecraft:coal', 8, 16), ('minecraft:carrot', 5, 10), ('minecraft:diamond', 1, 3)],
    [shaped('carrot_rapier', ['C', 'C', 'E'], C='minecraft:golden_carrot', E='coal_eye'), shapeless('avalanche_ball', 'stubborn_snow', 'minecraft:snow_block', 'minecraft:gunpowder', count=3), shapeless('hot_cocoa', 'coal_eye', 'minecraft:cocoa_beans', 'minecraft:milk_bucket', 'minecraft:glass_bottle', count=3)],
    props={'snowball': ('Runaway Snowball', snowball)}, repairs={'carrot': ['minecraft:golden_carrot']})
G.boss('nightcap', 'Nightcap', nightcap, {
    **it('night_light', 'Night Light', 'hand'), **it('lantern_gland', 'Lantern Gland', ''), **it('needle_tooth', 'Needle Tooth', ''), **it('burnt_out_bulb', 'Burnt-Out Bulb', 'trophy'), **it('headlamp', 'Headlamp', 'head_armor'), **it('toothpick', 'Toothpick', 'swords'), **it('glow_jar', 'Glow Jar', '')},
    [('night_light', 1, 1), ('burnt_out_bulb', 1, 1), ('toothpick', 1, 1, 0.15), ('lantern_gland', 2, 5), ('needle_tooth', 4, 8), ('minecraft:glow_ink_sac', 5, 10), ('minecraft:prismarine_crystals', 5, 10), ('minecraft:heart_of_the_sea', 1, 1, 0.35)],
    [shaped('headlamp', ['IGI', 'I I'], I='minecraft:iron_ingot', G='lantern_gland'), shaped('toothpick', ['T', 'T', 'S'], T='needle_tooth', S='minecraft:stick'), shapeless('glow_jar', 'lantern_gland', 'minecraft:glass_bottle', 'minecraft:glow_berries', count=3)],
    props={'lure': ('Small Light', lambda: lure(True)), 'false_lure': ('Small Light', lambda: lure(False))}, repairs={'gland': ['lantern_gland'], 'needle': ['needle_tooth']})

if __name__ == '__main__':
    G.main()
    write(DATA / 'tags/item/boss/nasty.json', {'replace': False, 'values': ['minecraft:' + i for i in 'tnt tnt_minecart pufferfish poisonous_potato spider_eye fermented_spider_eye rotten_flesh magma_block gunpowder fire_charge wither_rose lava_bucket blaze_powder'.split()]})
