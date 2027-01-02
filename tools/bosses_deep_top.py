"""Models and moves of the fourth wave of bosses of the deep: Web Developer, Head Count, Simon Glares. All original."""
import math
from deep_kit import S, C, TAU, Z, act, ease, hold, ring, shown
from sculpt import R, P, Sculpt, arc, clip, hump, ramp, spider_legs
GOLD, BONE, WOOD = '3c1c08 70380e a8641c d89834 f4c862 fff0a8', '3c3024 6c5a42 a08c68 d0bf94 f0e6c4 fffbea', '190e10 301c1c 4a2f2b 69473d 8a6452 a8836c'
deg = math.degrees

# ---------------------------------------------------------------- Web Developer: blind, patient, and always working on something
def web_developer():
    a = Sculpt({'shell': ('plate', ramp('0e0a14 1e1626 34283e 50405a 746080 a08cac')), 'fur': ('fur', ramp('140e1a 281e30 443650 66526e 8c7694 b8a4be')), 'joint': ('plate', ramp('3a1420 6c2630 a04440 cc7058 f0a880')), 'pale': ('plate', ramp('4c4650 7c7480 a8a0aa d0cad0 f0ecf0 ffffff')), 'milk': ('glow', ramp('70a8b8 a8d8e0 dcf8f8 ffffff')),
                'silk': ('web', ramp('5c6070 888c9c b4b8c4 dcdfe6 f6f8fb ffffff')), 'wool': ('fur', ramp('3c1030 681c48 983060 c8507c ec84a0 ffc0cc')), 'fang': ('horn', ramp('140810 34141c 642830 a05048 e09070')), 'wood': ('bark', ramp(WOOD)), 'gold': ('plate', ramp(GOLD)), 'venom': ('glow', ramp('2c8c40 58d060 a8ff90 f0ffe0'))})
    a.bone('root'); a.bone('body', 'root', (0, 24, 0)); a.bone('abdomen', 'body', (0, 28, 9)); a.bone('head', 'body', (0, 25, -9)); a.bone('fang_{s}', 'head', (3.6, 20, -21)); a.bone('arm_{s}', 'body', (6, 24, -12)); a.bone('arm_{s}_low', 'arm_{s}', (16, 33, -24)); a.bone('spool', 'abdomen', (0, 48, 24))
    a.body('body', [(0, 24, 10, 20, 16), (0, 25, -9, 22, 17)], 'shell', t=.1); a.box('body', [-6, 31, -8], [12, 4, 15], 'fur', t=.4); [a.horn('body', arc((x, 33, z), (x * .05, 1, .4), (x * .1, .6, 1), 3, 2.4), 2.2, .8, 'pale') for x, z in ((-4, -5), (4, -5), (0, 0), (-4, 5), (4, 5))]
    for i in range(12): g = i * TAU / 12; a.lock('body', (10.5 * S(g), 30, -8 + 6 * C(g)), 6, 9 + i % 3 * 2, 'fur', [-30, deg(g) + 180, 0], t=.3 - i % 2 * .5)
    # Her back is her workbench: a cardigan she has been knitting for a hundred years, half done.
    a.body('abdomen', [(0, 34, 42, 20, 20), (0, 34, 34, 33, 29), (0, 32, 22, 36, 31), (0, 29, 10, 18, 17)], 'shell', t=-.1)
    for z, w, h in ((14, 30, 27), (19, 36.6, 31.6), (24, 37.4, 32.2)): a.round(a.bar, 'abdomen', (0, 32.2, z + 2.6), (0, 32.2, z - 2.4), w, h, 'wool', 0, t=.3 if z % 2 else -.2)
    for i in range(9): x = -15 + i * 3.8; a.box('abdomen', [x - .9, 47.4 - abs(x) * .13, 27 + i % 2], [1.8, 2.4, 1.8], 'wool', [0, 0, 0], t=.8)
    for i in range(7): g = -1.3 + i * .43; a.lock('abdomen', (17.6 * S(g), 32 + 15 * C(g), 28.4), 4.4, 7 + i % 3 * 3, 'wool', [66, 0, -deg(g)], t=.4)
    for i in range(6): g = i * TAU / 6 + .3; a.bar('abdomen', (0, 35, 46), (11.4 * S(g), 35 + 10.6 * C(g), 41.6), .9, .9, 'silk')
    for r, z in ((4, 45.6), (8, 44.4)): ring(a, 'abdomen', (0, 35, z), r, .7, 'silk', 6, axis='z')
    for m in (1, -1): a.bar('abdomen', (m * 2, 46, 24), (m * 13, 64, 15), 1.5, 1.5, 'wood', t=.4); a.box('abdomen', [m * 13 - 1.8, 63.2, 13.2], [3.6, 3.6, 3.6], 'gold')         # needles
    a.round(a.bar, 'spool', (-6, 50, 24), (6, 50, 24), 9, 9, 'silk', 0); [a.round(a.bar, 'spool', (x - .8, 50, 24), (x + .8, 50, 24), 12.6, 12.6, 'wood', 0, t=.4) for x in (-7, 7)]
    a.bar('abdomen', (-15, 44, 30), (-20, 24, 34), .8, .8, 'silk'); a.leg('abdomen', (-20, 25, 34), (-20, 12, 34), 7.4, 7.4, 'silk', 1); a.box('abdomen', [-22.6, 20, 29.4], [1.6, 1.8, 1], 'shell'); a.box('abdomen', [-19, 20, 29.4], [1.6, 1.8, 1], 'shell')   # a colleague, resting
    a.bar('abdomen', (16, 42, 28), (20, 30, 31), .8, .8, 'silk'); a.leg('abdomen', (20, 31, 31), (20, 22, 31), 5.6, 5.6, 'silk', 1, t=-.3)
    # A long pale face. Eight eyes, all of them shut for good but for a glow under the lids.
    a.body('head', [(0, 25, -9, 17, 14), (0, 25, -19, 16, 14)], 'fur', t=.2); a.box('head', [-6.4, 19.6, -24], [12.8, 11.6, 6], 'pale', t=.1); a.box('head', [-4.6, 17.6, -23.4], [9.2, 4, 5], 'pale', t=-.5); a.box('head', [-5.4, 30.6, -23], [10.8, 2.4, 6], 'fur', [12, 0, 0], t=.5)
    for x, y, s in ((2.9, 26.4, 3.8), (1.9, 23.2, 2), (5.7, 29, 1.9), (5.8, 24.2, 1.8)):
        a.box('head', [x - s / 2, y - s * .5, -24.8], [s, s, 1.2], 'pale', t=.9, both=True); a.box('head', [x - s / 2 + .2, y - s * .16, -25.2], [s - .4, max(.6, s * .2), .8], 'milk', both=True)
    a.box('head', [1.2, 28.9, -25.4], [4.4, 1.2, 1.4], 'pale', [0, 0, -14], both=True, t=.5)
    for x in (-3.6, -1.2, 1.2, 3.6): a.lock('head', (x, 19.4, -24.3), 2.6, 5, 'pale', [-8, 0, 0], t=-.3)
    for g in range(7): x = -6 + g * 2; a.lock('head', (x, 33, -19), 4, 7 + g % 2 * 2, 'fur', [-60, 180 + x * 8, 0], t=.5)
    for m in (1, -1): a.horn('head', arc((m * 5, 32, -18), (m * .6, 1, -.3), (m * .3, 1, -1), 5, 3), 1.2, .6, 'joint'); a.box('head', [m * 9.2 - 1, 43.6, -26.6], [2, 2, 2], 'venom')    # feelers
    a.leg('fang_{s}', (3.6, 21, -21), (4, 15, -23), 5, 5, 'fur', .5); a.horn('fang_{s}', arc((4, 15.4, -23.6), (.3, -1, -.3), (-.6, -1, .5), 4, 2.6), 3.2, 1, 'fang'); a.box('fang_{s}', [1.8, 5.2, -24.4], [1.2, 1.2, 1.2], 'venom')
    a.bar('arm_{s}', (6, 24, -12), (16, 33, -24), 3.4, 3.4, 'shell', .6); a.box('arm_{s}', [13.8, 30.8, -26.2], [4.4, 4.4, 4.4], 'joint'); a.bar('arm_{s}_low', (16, 33, -24), (12, 14, -34), 2.8, 2.8, 'shell', .4, t=.3); a.horn('arm_{s}_low', [(12, 14, -34), (11, 6, -36), (11.6, 0, -35)], 2.4, .7, 'fang')
    for i in range(3): a.lock('arm_{s}', (9 + i * 3, 27.4 + i * 2.6, -15.6 - i * 3.4), 3, 5, 'fur', [0, 30, 0], t=.3)
    spots = [('leg1_{s}', 8, 25, -5, -.8, 0), ('leg2_{s}', 9, 25, -1, -.25, .5), ('leg3_{s}', 9, 25, 3, .3, 0), ('leg4_{s}', 8, 25, 7, .85, .5)]; feet = spider_legs(a, 'body', spots, 34, 44, 4, ('shell', 'shell'), 'pale')
    for n, x, y, z, aim, ph in spots: k = (x + 17, 44, z + 34 * .45 * aim); a.box(n + '_low', [k[0] - 2.6, 41.6, k[2] - 2.6], [5.2, 5.2, 5.2], 'joint', t=.1); a.box(n, [x + 4, 29, z - 2.6 + 4 * aim], [5, 5, 5.2], 'fur', [0, 0, 48], t=.2)
    u = TAU / 3; w = TAU / 1; B, H, F, A1, A2, AB = ('body', R), ('head', R), ('fang_{s}', R), ('arm_{s}', R), ('arm_{s}_low', R), ('abdomen', R)
    knit = {A1: lambda t: (-8 + 5 * S(TAU * t), 6 * S(TAU * t), 0), A2: lambda t: (-10 - 8 * S(TAU * t + 1), 0, 0)}
    step = {(b, R): (lambda ph, m: lambda t: (0, 20 * S(w * t + ph * TAU), m * 14 * max(0, -C(w * t + ph * TAU))))(ph, m) for b, ph, m in feet}
    up = lambda f, k=26, names=('leg1_{s}',): {(n, R): (lambda t: (0, 10 * f(t), k * f(t))) for n in names}
    spread = lambda f, k: {(n.format(s='{s}'), R): (lambda t, v=v: (0, v * f(t), k * f(t))) for n, v in (('leg1_{s}', 8), ('leg2_{s}', 2), ('leg3_{s}', -2), ('leg4_{s}', -8))}
    sh = lambda t: hold(t, .1, .8, 2.6, 3.1)
    m = {'idle': clip(3, True, {**knit, B: lambda t: (1.5 * S(u * t), 0, 0), ('root', P): lambda t: (0, .8 * S(u * t), 0), H: lambda t: (3 * S(u * t + 1), 12 * S(u * t), 6 * S(u * t)), F: lambda t: (4 * S(2 * u * t), 0, 0), AB: lambda t: (2 * S(u * t + .6), 0, 0), ('spool', R): lambda t: (120 * t, 0, 0)}, .1),
         'walk': clip(1, True, {**step, ('root', P): lambda t: (0, 1 * S(2 * w * t), 0), H: lambda t: (4, 14 * S(w * t), 0), A1: lambda t: (-10 + 8 * S(w * t), 0, 0), A2: lambda t: (-12, 0, 0), AB: lambda t: (3 * S(2 * w * t), 3 * S(w * t), 0)}, .1),
         'stab': act(1.2, {**up(lambda t: hold(t, .05, .4, .5, .62), 60), B: lambda t: (-20 * hold(t, .05, .4, .5, .62) + 10 * hump(t, .5, .66, 1.1), 0, 0), A1: lambda t: (-70 * hold(t, .05, .4, .5, .62) + 24 * hump(t, .5, .66, 1.1), 0, 0), H: lambda t: (10 * hump(t, .5, .66, 1.1), 0, 0), F: lambda t: (-30 * hold(t, .1, .4, .6, .8), 0, 0)}),
         'spit': act(1.5, {AB: lambda t: (64 * hold(t, .1, .5, .9, 1.3), 0, 0), B: lambda t: (18 * hold(t, .1, .5, .9, 1.3), 0, 0), H: lambda t: (-20 * hold(t, .1, .5, .9, 1.3), 0, 0), **up(lambda t: hold(t, .1, .5, .9, 1.3), -8), ('spool', R): lambda t: (900 * ease(t, .4, 1.2), 0, 0)}),
         'leap': act(1.8, {('root', P): lambda t: (0, -8 * hold(t, .05, .5, .6, .7) + 46 * hump(t, .6, .95, 1.3) - 6 * hump(t, 1.28, 1.36, 1.6), 0), **spread(lambda t: hold(t, .05, .5, .6, .72) * .8 + 1.4 * hump(t, .62, .95, 1.3), 20), B: lambda t: (-16 * hold(t, .1, .5, .9, 1.25), 0, 0), A1: lambda t: (-60 * hold(t, .5, .8, 1.1, 1.3), 0, 0), F: lambda t: (-40 * hold(t, .5, .8, 1.2, 1.4), 0, 0)}),
         'threads': act(2, {('spool', R): lambda t: (1600 * ease(t, .2, 1.8), 0, 0), B: lambda t: (0, 0, 0), **up(lambda t: hold(t, .1, .7, .95, 1.05), 40, ('leg1_{s}', 'leg4_{s}')), ('root', P): lambda t: (0, 6 * hold(t, .1, .7, .95, 1.05) - 5 * hump(t, 1, 1.1, 1.5), 0), H: lambda t: (-16 * hold(t, .1, .7, .95, 1.1), 0, 0), A1: lambda t: (-40 * hold(t, .1, .7, .95, 1.05), 20 * hold(t, .1, .7, .95, 1.05), 0)}),
         'listen': act(3.2, {H: lambda t: (-10 * sh(t), 0, 24 * sh(t) * (1 if t < 1.7 else -1) * (1 - hump(t, 1.5, 1.7, 1.9))), ('root', P): lambda t: (0, -6 * sh(t), 0), A1: lambda t: (30 * sh(t), 0, 0), A2: lambda t: (20 * sh(t), 0, 0), **{(n, R): (lambda t, i=i: (0, 0, (3 * S(18 * t + i * 1.6)) * sh(t))) for i, n in enumerate(('leg1_{s}', 'leg2_{s}', 'leg3_{s}', 'leg4_{s}'))}}),
         'stunned': act(4, {('root', P): lambda t: (0, -15 * hold(t, 0, .3, 3.4, 3.9), 0), **spread(lambda t: hold(t, 0, .3, 3.4, 3.9), 34), B: lambda t: (4 * hold(t, 0, .3, 3.4, 3.9), 0, 5 * S(t * 3) * hold(t, .3, .6, 3, 3.5)), H: lambda t: (24 * hold(t, 0, .3, 3.4, 3.9), 20 * S(t * 4) * hold(t, .3, .6, 3, 3.5), 0), A1: lambda t: (40 * hold(t, 0, .3, 3.4, 3.9), 0, 0), F: lambda t: (-20 * hold(t, 0, .3, 3.4, 3.9), 0, 0)}),
         'death': act(3, {('root', P): lambda t: (0, 30 * hump(t, 0, .4, .9) - 2 * ease(t, .8, 1), 0), B: lambda t: (0, 0, 180 * ease(t, .2, .9)), **{(n, R): (lambda t: (0, 0, 62 * ease(t, 1, 2) + 5 * S(t * 24) * hold(t, 1, 1.3, 1.8, 2.4))) for n in ('leg1_{s}', 'leg2_{s}', 'leg3_{s}', 'leg4_{s}')}, H: lambda t: (-30 * ease(t, 1, 1.6), 0, 0), A1: lambda t: (-60 * ease(t, 1, 2), 0, 0)})}
    m['arrive'] = m['leap']; return a, m

# ---------------------------------------------------------------- Head Count: a hydra. Count them. Count them again.
NECKS = ((0, 44, -12, 0, 1.), (11, 41, -8, 24, .9), (-11, 41, -8, -24, .9), (17, 35, 0, 46, .8), (-17, 35, 0, -46, .8))      # base x, y, z, aim, size
def head_count():
    a = Sculpt({'scale': ('scale', ramp('0c2418 16402a 246440 3c8c54 68b870 a8e098')), 'belly': ('scale', ramp('5c3c14 94681c c89838 ecc868 fff0b0')), 'back': ('scale', ramp('08141c 102834 1c4450 2c6870 4c9898 88ccc0')), 'claw': ('horn', ramp('1c1410 443424 7c6444 b89c70 ecdcb0')), 'eye': ('eye', ramp('c83000 ff8820 ffe060 ffffe0')), 'mouth': ('plate', ramp('3c0814 74142c b03048 e06070 ffa8a8')),
                'tooth': ('horn', ramp(BONE)), 'fire': ('glow', ramp('b02c00 f06808 ffb030 fff090')), 'collar': ('plate', ramp(GOLD)), 'frill': ('web', ramp('5c1020 902030 cc4438 f48050 ffc888'))})
    a.bone('root'); a.bone('body', 'root', (0, 26, 6)); a.bone('tail', 'body', (0, 26, 24)); a.bone('tail2', 'tail', (0, 18, 46))
    a.body('body', [(0, 24, 27, 24, 22), (0, 28, 16, 36, 30), (0, 31, 2, 38, 32), (0, 36, -9, 30, 26)], 'scale', t=.1); a.body('body', [(0, 20, 18, 26, 16), (0, 24, 0, 29, 20), (0, 30, -12, 22, 20)], 'belly')
    for i in range(7): z = 22 - i * 5; a.box('body', [-9 + i * .3, 38 + 7 * S((i + 1) * .42), z - 3], [18 - i * .6, 6, 6.4], 'back', [14, 0, 0], t=.2 + i % 2 * .4); a.horn('body', arc((0, 43 + 7 * S((i + 1) * .42), z), (0, 1, .5), (0, .7, 1), 3, 3), 3.6, 1, 'claw')
    for s in (1, -1):
        for i in range(8): a.box('body', [s * (16.6 + (i % 2)) - 3, 22 + i % 3 * 6, 20 - i * 4], [6, 6, 7], 'back' if i % 3 == 2 else 'scale', [0, 0, 20 * s], t=i % 2 * .5)
    for end, x, y, z in (('f', 16, 28, -6), ('b', 15, 26, 18)):
        n = 'leg_' + end + '_{s}'; a.bone(n, 'body', (x, y, z)); a.leg(n, (x, y + 2, z), (x + 6, 13, z - 2), 15, 17, 'scale', t=.1); a.leg(n, (x + 6, 14, z - 2), (x + 6, 2, z - 2), 11, 12, 'back', t=-.1); a.box(n, [x - 1, 0, z - 12], [14, 5, 17], 'back', t=.2); [a.horn(n, arc((x + 1.4 + i * 4.6, 2.6, z - 12), (0, .2, -1), (0, -.8, -1), 3, 2.2), 3, .9, 'claw') for i in range(3)]
    a.body('tail', [(0, 18, 47, 12, 11), (0, 25, 24, 20, 18)], 'scale'); a.horn('tail2', [(0, 18, 46), (0, 11, 60), (0, 7, 74), (4, 8, 88), (10, 12, 98)], 10, 3, 'scale'); [a.horn('tail2' if z > 46 else 'tail', arc((0, y, z), (0, 1, .6), (0, .5, 1), 2, 2.6), 2.6, .8, 'claw') for y, z in ((34, 30), (28, 40), (20, 52), (15, 64), (11, 76))]
    bars = []
    for i, (x, y, z, aim, k) in enumerate(NECKS):
        g = math.radians(aim); f = lambda d, h: (x + d * S(g) * k, y + h * k, z - d * C(g) * k); n1, n2, hd, jw, st = f'neck_{i}', f'neck_{i}_up', f'head_{i}', f'jaw_{i}', f'stump_{i}'
        p0, p1, p2, p3 = f(0, 0), f(9, 15), f(6, 31), f(14, 42); a.bone(n1, 'body', p0); a.bone(n2, n1, p1); a.bone(hd, n2, p3); a.bone(st, 'body', p0)
        w = 13 * k; a.body(n1, [(*p0, w * 1.15, w * 1.15), (*p1, w, w)], 'scale', t=.1); a.body(n2, [(*p1, w, w), (*p2, w * .86, w * .86), (*p3, w * .84, w * .84)], 'scale', t=.2)
        for j, (u0, u1, b) in enumerate(((p0, p1, n1), (p1, p2, n2), (p2, p3, n2))): off = lambda q: (q[0] + S(g) * w * .32, q[1] - w * .14, q[2] - C(g) * w * .32); a.bar(b, off(u0), off(u1), w * .62, w * .5, 'belly', .6)
        for q, b in ((f(5, 9), n1), (f(3.4, 22), n2), (f(3, 31), n2), (f(8, 40), n2)): a.horn(b, [(q[0] - S(g) * w * .4, q[1] + 1, q[2] + C(g) * w * .4), (q[0] - S(g) * (w * .4 + 5 * k), q[1] + 5 * k, q[2] + C(g) * (w * .4 + 5 * k))], 3 * k, 1, 'claw')
        r = [0, -aim, 0]; c = p3                                   # the head, built facing ahead and turned with its neck
        def b(bone, o, s, mat, rot=0, **kw): a.box(bone, [c[0] + o[0] * k, c[1] + o[1] * k, c[2] + o[2] * k], [v * k for v in s], mat, [rot, -aim, 0], c, **kw)
        def h(bone, pts, w0, w1, mat, **kw):
            q = [(c[0] + (px * C(g) - pz * S(g)) * k, c[1] + py * k, c[2] + (px * S(g) + pz * C(g)) * k) for px, py, pz in pts]; a.horn(bone, q, w0 * k, w1 * k, mat, **kw)
        b(hd, (-7, -3.4, -8), (14, 10, 13), 'scale', t=.2); b(hd, (-5.4, -2.6, -21), (10.8, 6, 14), 'scale', t=.3); b(hd, (-4.4, 2.6, -20.4), (8.8, 2.4, 13), 'back', 4, t=.3); b(hd, (-5.9, -2.9, -19), (11.8, 1.5, 12), 'mouth', t=-.3)
        a.bone(jw, hd, (c[0] + S(g) * 2 * k, c[1] - 3.4 * k, c[2] - C(g) * 2 * k)); b(jw, (-4.8, -6.6, -19.4), (9.6, 3.2, 15), 'scale', t=-.1); b(jw, (-3.8, -3.7, -18.4), (7.6, .8, 13), 'mouth'); b(jw, (-4, -7.4, -18), (8, 1.4, 13), 'belly')
        for s in (1, -1):
            b(hd, (s * 6.2 - 1, 2, -9), (2, 3.4, 3.8), 'eye', slit=1); b(hd, (s * 6.1 - 1.6, 5, -11), (3.2, 1.8, 7), 'back', -12, t=.4); h(hd, [(s * 4.6, 6, -1), (s * 6.4, 11, 4), (s * 7.4, 13, 10), (s * 6.6, 12, 14)], 3, .9, 'claw'); b(hd, (s * 2.6 - .8, 2.8, -21.6), (1.6, 1.2, 1), 'mouth', t=-2)
            for j in range(4): b(hd, (s * 4.9 - .6, -5, -20 + j * 3.4), (1.2, 3.2 if j == 0 else 2.2, 1.3), 'tooth'); b(jw, (s * 4.3 - .5, -3.8, -18 + j * 3.4), (1, 2, 1.1), 'tooth')
            for j in range(3): b(hd, (s * 8 - 1.5, -3 + j * 3.2, -1 + j), (3, 3, 9 - j * 1.4), 'frill', 10 + j * 14, t=j * .4)
        a.leg(st, (p0[0], p0[1] + 7, p0[2] - 3), p0, w, w, 'scale', .5); a.box(st, [p0[0] - w * .36, p0[1] + 6.6, p0[2] - 3 - w * .36], [w * .72, 2.4, w * .72], 'fire'); [a.horn(st, arc((p0[0] + w * .3 * S(v), p0[1] + 8, p0[2] - 3 + w * .3 * C(v)), (S(v) * .5, 1, C(v) * .5), (-S(v), 1, -C(v)), 3, 2.2), 2, .7, 'fire') for v in (0, 2.1, 4.2)]
    ring(a, 'neck_0', (0, 46, -13.4), 7.6, 2, 'collar', 10, t=.2)
    u = TAU / 4; w = TAU / 1.4; ups, lows = [f'neck_{i}' for i in range(5)], [f'neck_{i}_up' for i in range(5)]
    def sway(t, v, amp, k=1): return {}
    def all_(one, two=None, hd=None, jaw=None, base=None):
        out = {}
        for i in range(5):
            s = 1 if i in (0, 1, 3) else -1
            if one: out[ups[i], R] = lambda t, i=i, s=s: one(t, i, s)
            if two: out[lows[i], R] = lambda t, i=i, s=s: two(t, i, s)
            if hd: out[f'head_{i}', R] = lambda t, i=i, s=s: hd(t, i, s)
            if jaw: out[f'jaw_{i}', R] = lambda t, i=i, s=s: (jaw(t, i), 0, 0)
        return out
    rest = lambda v, a1=6: all_(lambda t, i, s: (a1 * .6 * S(v * t + i * 1.3), a1 * S(v * t + i), 0), lambda t, i, s: (a1 * S(v * t + i * 1.3 + .8), a1 * .8 * S(v * t + i + .7), 0), lambda t, i, s: (-a1 * S(v * t + i * 1.3 + 1.4), 0, 4 * S(v * t + i)), lambda t, i: 5 + 5 * S(v * t * 2 + i))
    tail = {('tail', R): lambda t: (0, 8 * S(u * t), 0), ('tail2', R): lambda t: (0, 14 * S(u * t - .8), 0)}
    gait = {(f'leg_{e}_{s}', R): (lambda ph: lambda t: (22 * S(w * t + ph), 0, 0))(ph) for e, s, ph in (('f', 'l', 0), ('b', 'r', 0), ('f', 'r', math.pi), ('b', 'l', math.pi))}
    wind = lambda t, i, a0=.05, d=.12: hold(t, a0 + i * d, a0 + .35 + i * d, a0 + .42 + i * d, a0 + .56 + i * d); snap = lambda t, i, a0=.05, d=.12: hump(t, a0 + .42 + i * d, a0 + .6 + i * d, a0 + 1 + i * d)
    m = {'idle': clip(4, True, {**rest(u), **tail, ('body', P): lambda t: (0, .6 * S(u * t), 0)}, .2), 'walk': clip(1.4, True, {**rest(w, 7), **gait, ('tail', R): lambda t: (0, 10 * S(w * t), 0), ('tail2', R): lambda t: (0, 16 * S(w * t - .8), 0), ('body', R): lambda t: (0, 0, 2 * S(w * t)), ('body', P): lambda t: (0, .8 * S(2 * w * t), 0)}, .1),
         'bites': act(2, {**all_(lambda t, i, s: (-26 * wind(t, i) + 52 * snap(t, i), 0, 0), lambda t, i, s: (-30 * wind(t, i) + 30 * snap(t, i), 0, 0), lambda t, i, s: (30 * wind(t, i) - 56 * snap(t, i), 0, 0), lambda t, i: 46 * hold(t, .1 + i * .12, .4 + i * .12, .56 + i * .12, .64 + i * .12)), ('body', R): lambda t: (-5 * hold(t, .05, .4, .5, .7) + 7 * hold(t, .5, .7, 1.2, 1.7), 0, 0)}),
         'breath': act(2.4, {**all_(lambda t, i, s: (-16 * hold(t, .05, .6, .75, .95) + 16 * hold(t, .8, 1, 1.9, 2.3), 8 * S(t * 3 + i) * hold(t, .8, 1, 1.9, 2.3), 0), lambda t, i, s: (-22 * hold(t, .05, .6, .75, .95) + 14 * hold(t, .8, 1, 1.9, 2.3), 0, 0), lambda t, i, s: (20 * hold(t, .05, .6, .75, .95) - 20 * hold(t, .8, 1, 1.9, 2.3), 0, 0), lambda t, i: 40 * hold(t, .7, .9, 1.9, 2.2))}),
         'stomp': act(1.7, {**rest(u), ('body', R): lambda t: (-22 * hold(t, .05, .6, .75, .9) + 5 * hump(t, .85, .95, 1.4), 0, 0), ('body', P): lambda t: (0, 7 * hold(t, .05, .6, .75, .9), 0), ('leg_f_{s}', R): lambda t: (-36 * hold(t, .05, .6, .75, .9), 0, 0), ('leg_b_{s}', R): lambda t: (20 * hold(t, .05, .6, .75, .9), 0, 0)}),
         'tail': act(1.5, {**rest(u), ('root', R): lambda t: (0, -50 * hold(t, .05, .4, .5, .7) + 360 * ease(t, .5, 1) + 50 * hold(t, .05, .4, .5, .7) * 0, 0), ('tail', R): lambda t: (0, 24 * hold(t, .05, .4, .5, .6) - 34 * hump(t, .5, .75, 1.1), 0), ('tail2', R): lambda t: (0, 24 * hold(t, .05, .4, .5, .6) - 40 * hump(t, .5, .8, 1.2), 0)}),
         'thrash': act(2, {**all_(lambda t, i, s: (10 * S(t * 11 + i) * hold(t, 0, .2, 1.6, 1.95), 24 * S(t * 9 + i * 2) * hold(t, 0, .2, 1.6, 1.95), 0), lambda t, i, s: (18 * S(t * 12 + i * 2) * hold(t, 0, .2, 1.6, 1.95), 22 * S(t * 10 + i) * hold(t, 0, .2, 1.6, 1.95), 0), lambda t, i, s: (-16 * S(t * 12 + i * 2) * hold(t, 0, .2, 1.6, 1.95), 0, 0), lambda t, i: 36 * hold(t, 0, .2, 1.6, 1.95)), ('body', R): lambda t: (0, 0, 5 * S(t * 10) * hold(t, 0, .2, 1.6, 1.95))}),
         'stunned': act(4, {**all_(lambda t, i, s: (50 * hold(t, 0, .5, 3.3, 3.9), 0, 0), lambda t, i, s: (46 * hold(t, .1, .6, 3.3, 3.9), 0, 8 * S(t * 3 + i) * hold(t, .5, .8, 3, 3.5)), lambda t, i, s: (-40 * hold(t, .1, .6, 3.3, 3.9), 0, 0), lambda t, i: 24 * hold(t, .2, .6, 3.3, 3.9)), ('body', P): lambda t: (0, -9 * hold(t, 0, .4, 3.4, 3.9), 0), ('leg_f_{s}', R): lambda t: (-30 * hold(t, 0, .4, 3.4, 3.9), 0, 20 * hold(t, 0, .4, 3.4, 3.9)), ('leg_b_{s}', R): lambda t: (30 * hold(t, 0, .4, 3.4, 3.9), 0, 20 * hold(t, 0, .4, 3.4, 3.9))}),
         'death': act(3, {**all_(lambda t, i, s: (-30 * hump(t, 0, .4, 1 + i * .15) + 62 * ease(t, .5 + i * .2, 1.2 + i * .2), 0, 0), lambda t, i, s: (50 * ease(t, .6 + i * .2, 1.3 + i * .2), 0, s * 14 * ease(t, 1, 1.6)), lambda t, i, s: (-60 * ease(t, .8 + i * .2, 1.3 + i * .2), 0, 0), lambda t, i: 34 * ease(t, .1, .4)), ('body', P): lambda t: (0, -13 * ease(t, 1, 1.7), 0), ('leg_f_{s}', R): lambda t: (-50 * ease(t, 1, 1.7), 0, 26 * ease(t, 1, 1.7)), ('leg_b_{s}', R): lambda t: (50 * ease(t, 1, 1.7), 0, 26 * ease(t, 1, 1.7))})}
    m['arrive'] = m['stomp']
    bones = [v for i in range(5) for v in (f'neck_{i}', f'stump_{i}')]
    for n in range(6):
        for s in (0, 1): m[f'heads_{n}_{s}'] = shown(bones, {f'neck_{i}' for i in range(n)} | ({f'stump_{n}'} if s and n < 5 else set()))
    return a, m

# ---------------------------------------------------------------- Simon Glares: an eye as big as a house, and it has opinions
LOOKS = {'jump': '1c8c30 48d050 a0ff88 f4ffe0', 'crouch': '1848b0 3888f0 90ccff f0faff', 'freeze': 'a00c18 f03838 ff9080 fff0e8', 'run': 'a86800 f0b020 ffe870 ffffe8', 'hit': '7010a0 b840f0 e8a0ff fff0ff'}
def simon():
    a = Sculpt({'hide': ('scale', ramp('1c0c24 34183e 542a5c 7c447e a8689c d898b8')), 'lid': ('scale', ramp('3c1430 682448 984060 c8687c f0a098')), 'white': ('plate', ramp('7c6c74 b0a0a0 dcd0c8 f6f0e4 ffffff')), 'iris': ('glow', ramp('7c3c04 c87810 f8b830 ffec80')), 'dark': ('plate', ramp('040206 0c0610 1c1024')), 'tooth': ('horn', ramp(BONE)), 'gum': ('plate', ramp('3c0814 74142c b03048 e06070')), 'horn': ('horn', ramp('100c18 282034 4a3e58 766884 a89cb0')), 'gold': ('plate', ramp(GOLD)), 'vein': ('plate', ramp('8c2838 c04850 e87870')), 'felt': ('fur', ramp('0c0c14 1e1e2e 34344c 50506c 74749a')), **{'look_' + k: ('glow', ramp(v)) for k, v in LOOKS.items()}})
    a.bone('root'); a.bone('body', 'root', (0, 40, 0)); a.bone('eye', 'body', (0, 44, -2)); a.bone('lid_top', 'body', (0, 44, -6)); a.bone('lid_low', 'body', (0, 44, -6)); a.bone('jaw', 'body', (0, 30, -4)); a.bone('hat', 'body', (3, 71, -3))
    # The ball, in slices, so that nothing about him is square.
    for r, z in ((13, 20), (20, 15), (24.4, 9), (26, 3), (25.4, -4), (22.6, -10)): a.round(a.bar, 'body', (0, 42, z + 3.2), (0, 42, z - 3.2), r * 2, r * 2, 'hide', 0, t=.3 if z > 10 else .1); 
    for i in range(26): g, e = i * 2.4, -.9 + (i % 13) * .15; x, y, z = 25 * C(e) * S(g), 42 + 25 * S(e), 2 + 20 * C(e) * C(g); (a.box('body', [x - 2.6, y - 2.6, z - 2.6], [5.2, 5.2, 5.2], 'hide', [i * 31, i * 47, i * 13], t=.8 - i % 3 * .5) if z > -8 else None)
    ring(a, 'body', (0, 44, -14), 19.4, 6, 'lid', 18, axis='z', t=-.3)
    for r, z in ((16.6, -12), (14.6, -16), (11, -19.4)): a.round(a.bar, 'eye', (0, 44, z + 2.4), (0, 44, z - 2), r * 2, r * 2, 'white', 0, t=.3)
    for i in range(11): g = i * TAU / 11 + .2; q = lambda r, z, d=0: (r * S(g + d), 44 + r * C(g + d), z); a.bar('eye', q(16.4, -14.4), q(13, -18.4, .07), .9, .9, 'vein'); a.bar('eye', q(13, -18.4, .07), q(9.6, -21, -.05), .7, .7, 'vein')
    for k in range(3): a.box('eye', [-7.6, 36.4, -22.4 - k * .04], [15.2, 15.2, 2], 'iris', [0, 0, 30 * k], t=-.2)
    for k in range(3): a.box('eye', [-5, 39, -22.9 - k * .04], [10, 10, 1.4], 'iris', [0, 0, 30 * k + 15], t=.9)
    a.box('eye', [-2, 37.6, -23.5], [4, 12.8, 1.4], 'dark'); a.box('eye', [-2.9, 40.4, -23.45], [5.8, 7.2, 1.3], 'dark'); a.box('eye', [2.4, 48, -24], [3, 3, 1], 'white', t=1)
    for bone, s in (('lid_top', 1), ('lid_low', -1)):              # two lids that close by turning
        for i in range(7): x = -15 + i * 5; h = 17 * math.sqrt(max(.1, 1 - (x / 19) ** 2)); a.box(bone, [x - 2.8, 44 + (h if s > 0 else -h - 5.4), -18.6 + abs(x) * .22], [5.6, 5.4, 9], 'lid', [12 * s, 0, 0], t=.2 + i % 2 * .3)
    for i in range(5): x = -12 + i * 6; h = 21 - abs(x) * .28; a.horn('lid_top', arc((x, 44 + h, -18), (x * .03, .5, -1), (x * .05, 1, -.6), 3, 2.8), 2, .6, 'felt')
    # A mouth far too small to be so loud.
    a.box('body', [-9, 19, -18], [18, 4.6, 6], 'gum', t=-.6); a.box('body', [-10.6, 22.4, -18.8], [21.2, 3, 8], 'lid', [8, 0, 0], t=.2); a.box('jaw', [-9.6, 13.6, -18], [19.2, 4.6, 9], 'lid', t=-.1); a.box('jaw', [-8, 17.6, -16.8], [16, 1.2, 7], 'gum')
    for i in range(7): x = -7.8 + i * 2.6; a.horn('body', [(x, 22.4, -18), (x, 19.4 + i % 2, -18.4)], 2, .9, 'tooth'); i % 2 and a.horn('jaw', [(x, 17.8, -17.6), (x, 20.4, -18)], 1.9, .9, 'tooth')
    for i in range(9): g = -1.9 + i * .475; a.horn('body', arc((20 * S(g), 42 - 20 * C(g) * .9, 6), (S(g), -C(g), .3), (S(g) * .2, -1, .6), 5, 3.4), 3.6, .8, 'hide' if i % 2 else 'lid', t=.2)       # what hangs under him
    for m in (1, -1): a.horn('body', arc((m * 20, 58, 4), (m, .7, 0), (-m * .3, 1, -.5), 5, 4.2), 5.6, 1.4, 'horn')
    # Five small eyes, one for each thing he likes to say.
    for i, (k, x, y, z) in enumerate((('run', -25, 76, 4), ('jump', -13, 84, 0), ('hit', 0, 90, 6), ('crouch', 13, 84, 0), ('freeze', 25, 76, 4))):
        n = f'stalk_{k}'; a.bone(n, 'body', (x * .55, 62, z)); p = [(x * .55, 60, z), (x * .8, 67, z + 2), (x * .9, y - 9, z + 1), (x, y, z - 2)]; a.horn(n, p, 5.4, 3.6, 'hide', t=.4)
        for s in (.66, 1, .86): a.box(n, [x - 4.6 * (s if s < 1 else 1), y - 4.6 * (1 if s < .7 else .66 if s == 1 else .86), z - 8], [9.2 * (s if s < 1 else 1), 9.2 * (1 if s < .7 else .66 if s == 1 else .86), 8.4], 'hide', t=.5)
        a.bone(f'shut_{k}', n, (x, y, z)); a.box(f'shut_{k}', [x - 3.6, y - 3.4, z - 9], [7.2, 6.8, 1.8], 'lid', t=.3); a.box(f'shut_{k}', [x - 3.8, y - .6, z - 9.5], [7.6, 1, 1.2], 'felt')
        a.bone(f'open_{k}', n, (x, y, z)); a.box(f'open_{k}', [x - 3.8, y - 3.8, z - 9.4], [7.6, 7.6, 2.4], 'look_' + k); a.box(f'open_{k}', [x - 1.2, y - 2.6, z - 10], [2.4, 5.2, 1.2], 'dark'); ring(a, f'open_{k}', (x, y, z - 9), 5, 1.6, 'gold', 8, axis='z')
    for k in range(3): a.box('hat', [-7, 70.4 + .03 * k, -13], [20, 1.6, 20], 'felt', [0, 30 * k, -10], (3, 71, -3), t=.6)                                       # a bowler, for authority
    a.leg('hat', (5, 81, -3), (3.2, 71, -3), 13, 13, 'felt', 0, t=.5); a.box('hat', [-4.1, 71.8, -10.1], [14.2, 2.4, 14.2], 'gold', [0, 0, -10], (3, 71, -3), t=-.3)
    u = TAU / 4; E, LT, LL, J, B, RP = ('eye', R), ('lid_top', R), ('lid_low', R), ('jaw', R), ('body', R), ('root', P)
    stalks = lambda v, amp=7: {(f'stalk_{k}', R): (lambda t, i=i: (amp * .7 * S(v * t + i), 0, amp * S(v * t + i * 1.4))) for i, k in enumerate(('run', 'jump', 'hit', 'crouch', 'freeze'))}
    fl = lambda t: 10 + 2.4 * S(u * t); blink = lambda t, k=0: 60 * hump(t, 2.6 + k, 2.75 + k, 2.9 + k)
    say = lambda t: hold(t, .05, .2, 1.9, 2.2)
    m = {'idle': clip(4, True, {**stalks(u), RP: lambda t: (0, fl(t), 0), E: lambda t: (4 * S(u * t), 12 * S(u * t + 1), 0), LT: lambda t: (4 + blink(t), 0, 0), LL: lambda t: (-3 - blink(t) * .7, 0, 0), J: lambda t: (4 + 3 * S(2 * u * t), 0, 0)}, .1), 'walk': clip(2, True, {**stalks(TAU / 2, 10), RP: lambda t: (0, 10 + 2.4 * S(TAU * t / 2), 0), B: lambda t: (8, 0, 3 * S(TAU * t / 2)), J: lambda t: (4, 0, 0)}, .1),
         'says': act(2.4, {**stalks(TAU / .6, 5), RP: lambda t: (0, 10 + 5 * say(t), 0), B: lambda t: (-8 * hump(t, 0, .12, .3) + 8 * say(t), 0, 0), J: lambda t: ((16 + 16 * S(t * 16)) * hold(t, .05, .15, 1, 1.2), 0, 0), E: lambda t: (0, 0, 0), LT: lambda t: (-9 * say(t), 0, 0), LL: lambda t: (8 * say(t), 0, 0), ('hat', P): lambda t: (0, 4 * hump(t, 0, .15, .5), 0)}),
         'ray': act(1.9, {**stalks(TAU / .3, 4), RP: lambda t: (0, 10, 0), LT: lambda t: (34 * hold(t, .05, .4, .8, .9) - 12 * hold(t, .85, .95, 1.5, 1.8), 0, 0), LL: lambda t: (-26 * hold(t, .05, .4, .8, .9) + 10 * hold(t, .85, .95, 1.5, 1.8), 0, 0), B: lambda t: (-6 * hold(t, .85, .95, 1.4, 1.7), 0, 0)}),
         'slam': act(1.6, {**stalks(u), RP: lambda t: (0, 10 + 26 * hold(t, .05, .6, .75, .9) - 9 * hold(t, .8, .92, 1.1, 1.5), 0), B: lambda t: (-20 * hold(t, .05, .6, .75, .9) + 16 * hold(t, .8, .92, 1.1, 1.5), 0, 0), J: lambda t: (30 * hold(t, .1, .5, .9, 1.2), 0, 0)}),
         'sparks': act(1.8, {(f'stalk_{k}', R): (lambda t, i=i: (-30 * hold(t, .05, .4, .5 + i * .18, .6 + i * .18) + 30 * hump(t, .5 + i * .18, .66 + i * .18, .9 + i * .18), 0, 0)) for i, k in enumerate(('run', 'jump', 'hit', 'crouch', 'freeze'))} | {RP: lambda t: (0, 10 + 2 * S(u * t), 0), J: lambda t: (10, 0, 0)}),
         'spin': act(2, {**stalks(TAU / .5, 8), RP: lambda t: (0, 10 - 4 * hold(t, .1, .5, 1.5, 1.9), 0), B: lambda t: (10 * hold(t, .1, .5, 1.5, 1.9), 1080 * ease(t, .35, 1.7), 0), LT: lambda t: (50 * hold(t, .05, .3, 1.5, 1.8), 0, 0), LL: lambda t: (-34 * hold(t, .05, .3, 1.5, 1.8), 0, 0)}),
         'stunned': act(4, {RP: lambda t: (0, 10 - 20 * hold(t, 0, .35, 3.4, 3.9) + 3 * hump(t, .34, .5, .7), 0), B: lambda t: (-14 * hold(t, 0, .35, 3.4, 3.9), 0, 8 * S(t * 2.4) * hold(t, .3, .7, 3, 3.5)), E: lambda t: (16 * S(t * 5) * hold(t, .2, .5, 3.2, 3.7), 16 * C(t * 5) * hold(t, .2, .5, 3.2, 3.7), 0), LT: lambda t: (22 * hold(t, .1, .4, 3.4, 3.9), 0, 0), J: lambda t: (26 * hold(t, .1, .4, 3.4, 3.9), 0, 0), **{(f'stalk_{k}', R): (lambda t, s=s: (40 * hold(t, 0, .5, 3.3, 3.9), 0, s * hold(t, 0, .5, 3.3, 3.9))) for k, s in (('run', 50), ('jump', 30), ('hit', 10), ('crouch', -30), ('freeze', -50))}}),
         'death': act(3, {RP: lambda t: (0, 10 + 10 * hump(t, 0, .4, .9) - 21 * ease(t, .6, 1.1) + 4 * hump(t, 1.1, 1.3, 1.5), 0), B: lambda t: (0, 400 * ease(t, 0, .9), 70 * ease(t, 1.1, 1.8)), LT: lambda t: (62 * ease(t, 1.6, 2.2), 0, 0), LL: lambda t: (-46 * ease(t, 1.6, 2.2), 0, 0), J: lambda t: (36 * ease(t, .1, .4), 0, 0), ('hat', P): lambda t: (0, 26 * hump(t, .7, 1.1, 1.7) - 4 * ease(t, 1.5, 1.8), 0)})}
    m['arrive'] = m['slam']
    ks = ('jump', 'crouch', 'freeze', 'run', 'hit'); bones = [f'{p}_{k}' for k in ks for p in ('open', 'shut')]
    for n in range(6): m[f'eye_{n}'] = shown(bones, {f'{"open" if n and ks[n - 1] == k else "shut"}_{k}' for k in ks})
    return a, m
