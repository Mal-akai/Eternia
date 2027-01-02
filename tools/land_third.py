"""The third five bosses of the land: models and moves. Items, loot and recipes: land_third_items.py. Called by bosses_land.py."""
import math
from boss_kit import ramp
from sculpt import C, P, R, S, IVORY, MOSS, Sculpt, arc, biped_moves, clip, crawl_moves, hump
Z = 'scale'; w = math.tau
def soft(t, a, b): x = max(0, min(1, (t - a) / (b - a))); return x * x * (3 - 2 * x)
def hold(t, a, b, c, d): return soft(t, a, b) * (1 - soft(t, c, d))
def one(length, tracks): return clip(length, False, tracks, .05)
def rise(depth, extra=None, length=2.): return one(length, {('root', P): lambda t: (0, -depth * (1 - soft(t, .1, 1.2)), 0), ('root', R): lambda t: (0, 0, 4 * S(t * 22) * (1 - soft(t, .9, 1.3))), **(extra or {})})
def gone(at=2.6): return {('root', Z): lambda t: [max(.001, 1 - soft(t, at, at + .4))] * 3}
GOLD, DARK, WOOD = '6b3c0c 9c6114 cf9224 f0bf48 fce48c fff8cf', '0c0709 180e11 27181a 382425', '22140c 3b2415 583820 79512f 9c7245 bf9762'
def mats(**k): return {n: (kind, ramp(r) if isinstance(r, str) else r) for n, (kind, r) in k.items()}

# ---------------------------------------------------------------- Rollo, the Ball Boy
BEETLE = dict(shell=('plate', '0a1420 12283a 1c4458 2a6a78 46988e 7cc8a4 c4f0c8'), rim=('plate', '1a0c2a 30164a 4e2470 74409a a06cc0'), leg=('bark', '0e0e14 1c1c26 30303c 4a4a58 6c6c7a'), horn=('horn', '14141c 26262e 42424c 6a6a72 9a9a9c ccccc4'), belly=('scale', '3a1a10 5e2e18 8a4a24 b06c38 d09458'), eye=('glow', 'a33a06 dd6a10 ff9d22 ffc94f ffeb99'), band=('fur', 'a8a8b0 d0d0d6 f0f0f4 ffffff'), red=('fur', '7c1a20 ab2c2c d14c3e ec7c62'))
def rollo():
    a = Sculpt(mats(**BEETLE)); a.bone('root'); a.bone('body', 'root', (0, 18, 2)); a.bone('head', 'body', (0, 20, -14)); a.bone('wing_{s}', 'body', (2, 33, -5))
    for n, x, y, z in (('leg_f', 11, 16, -9), ('leg_m', 13, 15, 2), ('leg_b', 11, 16, 13)): a.bone(n + '_{s}', 'body', (x, y, z)); a.bone(n + '_{s}_low', n + '_{s}', (x + 9, y + 3, z + (-7 if n == 'leg_f' else 0 if n == 'leg_m' else 8)))
    a.body('body', [(0, 18, -14, 20, 13), (0, 20, -7, 27, 18), (0, 21, 4, 30, 21), (0, 20, 15, 25, 18), (0, 17, 22, 13, 11)], 'belly')
    a.body('body', [(0, 25, -15, 21, 13), (0, 27, -8, 28, 15)], 'shell', t=.5); a.box('body', [-14.6, 22, -5.4], [29.2, 11, 1.6], 'rim')
    for s, m in (('l', 1), ('r', -1)):
        a.body(f'wing_{s}', [(6.8 * m, 27, -4, 14, 14), (7.6 * m, 28, 5, 15.4, 15), (6.8 * m, 26, 15, 13.4, 13), (4.6 * m, 21, 23, 8, 9)], 'shell')
        for x in (4, 8, 12): a.bar(f'wing_{s}', (x * m, 35.6 - x * .32, -4), (x * .9 * m, 33.6 - x * .35, 15), .9, .9, 'shell', t=1.6)
    a.box('body', [-.8, 27, -5], [1.6, 7.6, 20], 'rim')
    # A shovel for a face, one long horn, and a sweatband: he takes this seriously.
    a.body('head', [(0, 20, -13, 15, 11), (0, 19, -20, 17, 9), (0, 16.6, -25, 13, 5)], 'shell', t=-.3); a.box('head', [-9, 14, -29], [18, 1.6, 7], 'horn', [10, 0, 0])
    for i in range(6): x = -7.5 + 3 * i; a.horn('head', [(x, 14.6, -28), (x * 1.06, 13, -31.6)], 1.9, .9, 'horn')
    a.horn('head', arc((0, 23, -21), (0, .7, -1), (0, 1, .5), 6, 4), 5, 1.3, 'horn'); a.horn('head', arc((5, 24, -15), (.5, 1, -.3), (-.1, 1, .5), 3, 2.6), 2.4, .9, 'horn', both=True)
    a.box('head', [-8.6, 23, -19.6], [17.2, 2.8, 8], 'band'); a.box('head', [-8.8, 23.8, -19.8], [17.6, 1, 8.4], 'red')
    for m in (1, -1): a.box('head', [7.4 * m - 1.6, 18.6, -20.6], [3.2, 3.2, 3.2], 'eye', [0, 20 * m, 0]); a.horn('head', arc((5.6 * m, 18, -25), (m, .4, -.8), (m, 1, 0), 4, 2), 1, .7, 'leg')
    for n, x, y, z, dz in (('leg_f', 11, 16, -9, -7), ('leg_m', 13, 15, 2, 0), ('leg_b', 11, 16, 13, 8)):
        k, f = (x + 9, y + 3, z + dz), (x + 13, .6, z + dz * 1.7); a.bar(n + '_{s}', (x - 3, y, z), k, 4.6, 5, 'leg'); a.horn(n + '_{s}_low', [k, (x + 12.4, 9, z + dz * 1.5), f], 3.8, 2, 'leg')
        for q in (.25, .5, .75): a.horn(n + '_{s}_low', [(k[0] + 3.2 * q, k[1] * (1 - q), k[2] + dz * .6 * q), (k[0] + 3.2 * q + 2.6, k[1] * (1 - q) + 1, k[2] + dz * .6 * q)], 1.2, .6, 'horn')
        a.box(n + '_{s}_low', [x + 10.6, 7, z + dz * 1.45 - 2.2], [4, 2.6, 4.4], 'band')
    L = ('leg_f', 'leg_m', 'leg_b')
    def walk(t, l): return {(f'{n}_{s}', R): (lambda ph, m: lambda t: (0, 20 * S(w * t / l + ph), 12 * m * max(0, C(w * t / l + ph))))(i * 2.1 + (math.pi if s == 'r' else 0), 1 if s == 'l' else -1) for i, n in enumerate(L) for s in 'lr'}
    m = {'idle': clip(3, True, {('body', P): lambda t: (0, .6 * S(w * t / 3), 0), ('head', R): lambda t: (3 * S(w * t / 3), 7 * S(w * t / 3 + 1), 0), ('wing_{s}', R): lambda t: (0, 0, 2 + 2 * S(w * t / 1.5))}), 'walk': clip(.7, True, {**walk(0, .7), ('body', P): lambda t: (0, .7 * S(w * t / .35), 0), ('body', R): lambda t: (0, 0, 2 * S(w * t / .7))})}
    m['serve'] = one(1.6, {('body', R): lambda t: (-34 * hold(t, .1, .55, .66, .8) + 14 * hump(t, .7, .85, 1.3), 0, 0), ('body', P): lambda t: (0, 7 * hold(t, .1, .55, .66, .8), 4 * hold(t, .1, .55, .66, .8) - 8 * hump(t, .68, .84, 1.4)), ('head', R): lambda t: (-26 * hold(t, .1, .55, .66, .8) + 34 * hump(t, .68, .82, 1.3), 0, 0), ('leg_f_{s}', R): lambda t: (60 * hold(t, .1, .5, .66, .8) - 30 * hump(t, .68, .84, 1.2), 0, -20 * hold(t, .1, .5, .66, .8)), ('wing_{s}', R): lambda t: (0, 0, 12 * hold(t, .3, .55, .7, 1))})
    m['volley'] = one(.6, {('head', R): lambda t: (-30 * hump(t, 0, .1, .22) + 44 * hump(t, .1, .24, .55), 0, 0), ('body', P): lambda t: (0, 3 * hump(t, 0, .2, .5), -6 * hump(t, .08, .24, .55))})
    m['toss'] = one(1.3, {('head', R): lambda t: (34 * hold(t, .05, .4, .5, .62) - 52 * hump(t, .54, .68, 1.1), 0, 0), ('body', R): lambda t: (10 * hold(t, .05, .4, .5, .62) - 20 * hump(t, .54, .7, 1.1), 0, 0), ('body', P): lambda t: (0, -4 * hold(t, .05, .4, .5, .62) + 5 * hump(t, .54, .7, 1.1), -6 * hump(t, .5, .66, 1.1))})
    m['charge'] = clip(1.8, False, {**{k: (lambda f: lambda t: [v * hold(t, .4, .5, 1.5, 1.7) for v in f(t)])(f) for k, f in walk(0, .36).items()}, ('head', R): lambda t: (26 * hold(t, .1, .4, 1.5, 1.8), 0, 0), ('body', P): lambda t: (0, -2 * hold(t, .1, .4, 1.5, 1.8), 6 * hold(t, .1, .35, .45, .6)), ('wing_{s}', R): lambda t: (20 * hold(t, .4, .6, 1.4, 1.7), -14 * hold(t, .4, .6, 1.4, 1.7) + 5 * S(t * 60) * hold(t, .4, .6, 1.4, 1.7), 10 * hold(t, .4, .6, 1.4, 1.7))}, .05)
    m['kick'] = one(1.6, {('leg_b_{s}', R): lambda t: (50 * S(t * 26) * hold(t, .2, .35, 1.3, 1.5), 0, 10 * hold(t, .2, .35, 1.3, 1.5)), ('body', R): lambda t: (14 * hold(t, .1, .35, 1.3, 1.5), 0, 0), ('head', R): lambda t: (-10 * hold(t, .1, .35, 1.3, 1.5), 0, 0)})
    m['arrive'] = rise(44, {('head', R): lambda t: (-30 * hold(t, 1, 1.3, 1.6, 2), 0, 0), ('wing_{s}', R): lambda t: (18 * hold(t, 1.1, 1.3, 1.6, 2), -16 * hold(t, 1.1, 1.3, 1.6, 2), 0)})
    m['stunned'] = clip(1.6, True, {('root', P): lambda t: (0, 38, 0), ('root', R): lambda t: (0, 8 * S(w * t / 1.6), 180 + 6 * S(w * t / .8)), ('head', R): lambda t: (16, 12 * S(w * t / 1.6), 0), **{(f'{n}_{s}', R): (lambda ph: lambda t: (26 * S(w * t / .8 + ph), 0, 20 * C(w * t / .8 + ph)))(i * 1.9 + (2 if s == 'r' else 0)) for i, n in enumerate(L) for s in 'lr'}})
    m['death'] = one(3, {('root', P): lambda t: (0, 38 * soft(t, .3, .9), 0), ('root', R): lambda t: (0, 0, 180 * soft(t, .3, .9)), **{(f'{n}_{s}', R): (lambda ph, m_: lambda t: (24 * S(t * 12 + ph) * (1 - soft(t, .8, 1.8)), 0, -50 * m_ * soft(t, 1.2, 2)))(i * 1.9, 1 if s == 'l' else -1) for i, n in enumerate(L) for s in 'lr'}, **gone()})
    return a, m
def ball():
    a = Sculpt(mats(clay=('leaf', '4a2010 6e3418 964c24 bc6a38 d88e58 f0b888'), straw=('fur', '83591c ad7d2a d2a341 ecc763'), stone=('plate', '5a4a40 8a7a6c b8a898'))); a.bone('root'); a.bone('ball', 'root', (0, 14, 0))
    a.body('ball', [(0, 14, -13.6, 11, 11), (0, 14, -9, 21, 21), (0, 14, -3, 27, 27), (0, 14, 3, 27, 27), (0, 14, 9, 21, 21), (0, 14, 13.6, 11, 11)], 'clay')
    for i in range(16): g, e = i * 2.4, math.asin(-.94 + i * .125); c = (13.6 * C(e) * S(g), 14 + 13.6 * S(e), 13.6 * C(e) * C(g)); a.box('ball', [c[0] - 2, c[1] - 1, c[2] - 2], [4, 2, 4], ('straw', 'stone', 'clay')[i % 3], [20 * i, 47 * i, 31 * i], t=.4)
    return a, {'idle': clip(.8, True, {('ball', R): lambda t: (360 * t / .8, 0, 0)}, .1)}

# ---------------------------------------------------------------- Helia, Her Radiance
SUN = dict(stem=('bark', '1a2c10 2c4a1a 447028 62963a 8cbc5a b8dc8a'), leaf=('leaf', '14341a 225428 38783a 589e52 86c478 b8e4a4'), petal=('leaf', '9a4a04 cc7808 f4a81c ffd044 ffec88 fffad0'), face=('scale', '1c0e08 321a0e 4c2a16 6c4020 92602e'), glow=('glow', 'e08a14 ffbe38 ffe27a fff6c4 ffffff'), dark=('plate', DARK), gold=('plate', GOLD), root=('bark', '241408 3e2612 5c3c1e 82582e'), fan=('fur', '8a2a4a b84468 e0708c f8a4b4 ffd4da'))
def helia():
    a = Sculpt(mats(**SUN)); a.bone('root'); a.bone('skirt', 'root', (0, 24, 0)); a.bone('body', 'root', (0, 24, 0)); a.bone('neck', 'body', (0, 44, 0)); a.bone('head', 'neck', (0, 56, -2)); a.bone('rays', 'head', (0, 60, -2)); a.bone('arm_{s}', 'body', (7.6, 42, 0)); a.bone('arm_{s}_low', 'arm_{s}', (15, 34, -1)); a.bone('fan', 'arm_r_low', (-18, 26, -6))
    for i in range(8): g = i * w / 8 + .2; a.horn('root', arc((6 * S(g), 4, 6 * C(g)), (S(g), 0, C(g)), (S(g + .5), -.5, C(g + .5)), 4, 3.6), 3.4, 1.2, 'root')
    a.body('skirt', [(0, 2, .01, 24, 24), (0, 10, 0, 21, 21), (0, 18, 0, 14, 14), (0, 25, 0, 10, 10)], 'stem', t=-.5)
    for r, (y, l, n, t, mat) in enumerate(((13, 20, 10, -.3, 'leaf'), (18, 17, 9, .2, 'leaf'), (23, 13, 8, .7, 'leaf'), (25, 8, 8, .2, 'petal'))):
        for i in range(n): a.box('skirt', [-3.8 + .4 * r, y - l, -5.4 + r * .5], [7.6 - .8 * r, l, 1], mat, [-(34 - r * 2), 360 * i / n + 18 * r, 0], (0, y, 0), t=t + .4 * (i % 2))
    a.body('body', [(0, 24, 0, 9, 8), (0, 32, 0, 11, 9.4), (0, 40, 0, 14, 10), (0, 44, 0, 8, 7)], 'stem'); a.box('body', [-5.4, 24, -5], [10.8, 2.6, 10], 'gold'); a.box('body', [-1.8, 36.4, -6.4], [3.6, 3.6, 2], 'glow', [0, 0, 45])
    for i in range(11): g = i * w / 11; a.box('body', [-1.9, 42, 3], [3.8, 9 if C(g) < .4 else 4, .9], 'petal', [44, math.degrees(g), 0], (0, 42, 0), t=.3 * (i % 2))
    for s, m in (('l', 1), ('r', -1)):
        a.leg(f'arm_{s}', (7.6 * m, 42, 0), (15 * m, 34, -1), 4.6, 4.6, 'stem'); a.leg(f'arm_{s}_low', (15 * m, 34.4, -1), (18 * m, 27, -5), 3.8, 3.8, 'stem', t=.4); a.leaves(f'arm_{s}', [7 * m - 4.6 + m, 39, -4.6], [9.2, 6.4, 9.2], 'leaf', [0, 0, -18 * m], .5)
        for k in range(4): a.horn(f'arm_{s}_low', [(18 * m + (k - 1.5) * 1.4, 26.6, -5.4), (18 * m + (k - 1.5) * 1.9, 23, -7.4)], 1.2, .7, 'stem', t=.6)
        a.box(f'arm_{s}_low', [14 * m - .6, 22, -3], [1.2, 12, 6], 'leaf', [0, 0, 14 * m], (16 * m, 33, -2), t=.2)
    for i in range(7): g = math.radians(-66 + 22 * i); a.bar('fan', (-18, 26, -7), (-18 + 15 * S(g), 26 + 15 * C(g), -9), 4.6, .7, 'petal' if i % 2 else 'fan', roll=0, t=.2); a.bar('fan', (-18, 26, -7.5), (-18 + 16 * S(g), 26 + 16 * C(g), -9.6), .7, .9, 'gold')
    a.body('neck', [(0, 43, 0, 6, 6), (0, 50, 0, 5, 5), (0, 56, -1, 6, 6)], 'stem')
    # The face of a sunflower: seeds in spirals, a ring of fire round it, and she always looks up at herself.
    for k in range(4): a.box('head', [-9.4, 50.6, -7.4], [18.8, 18.8, 6], 'face', [0, 0, 22.5 * k], (0, 60, -4), t=.15 * k)
    for i in range(44): r, g = 1.38 * math.sqrt(i + .6), i * 2.39996; a.box('head', [r * S(g) * 1.0 - .8, 60 + r * C(g) - .8, -8.5], [1.6, 1.6, 1.6], 'face', [0, 0, math.degrees(-g)], t=1.6 if i % 3 else 2.6)
    for m in (1, -1): a.box('head', [3.6 * m - 2, 60.4, -9.6], [4, 3.2, 1.6], 'dark', [0, 0, -10 * m]); a.box('head', [3.6 * m - 1.1, 60.8, -10], [2.2, 2.2, 1.4], 'glow', [0, 0, -10 * m], t=.6); a.box('head', [3.6 * m - 2.6, 63.2, -10], [5.2, 1.2, 1.6], 'gold', [0, 0, 12 * m])
    a.box('head', [-2.6, 55.4, -9.6], [5.2, 1.6, 1.4], 'dark'); a.box('head', [-1.8, 54.6, -9.8], [3.6, 1.4, 1.4], 'fan'); a.box('head', [-8, 51, -3], [16, 18, 4], 'leaf', t=-.6)
    for n, r, l, wd, z, t, off in ((16, 9, 13, 4.6, -3, .2, 0), (16, 8.6, 10, 4.2, -5, .9, 11.25)):
        for i in range(n): a.box('rays', [-wd / 2, 60 + r, z], [wd, l, 1], 'petal', [-10, 0, 360 * i / n + off], (0, 60, z), t=t); a.box('rays', [-wd / 2 + 1, 60 + r + l - .6, z + .1], [wd - 2, 2.2, .8], 'petal', [-10, 0, 360 * i / n + off], (0, 60, z), t=t + .6)
    for i in range(7): g = -60 + 20 * i; a.horn('head', [(9.4 * S(math.radians(g)), 60 + 9.4 * C(math.radians(g)), -7), (13 * S(math.radians(g)), 60 + (16 - abs(i - 3)) * C(math.radians(g)), -8)], 2, .7, 'gold', t=.4)
    sway = {('body', R): lambda t: (2 * S(w * t / 3), 0, 3 * S(w * t / 3 + 1)), ('skirt', R): lambda t: (0, 5 * S(w * t / 3), 0), ('head', R): lambda t: (-8 + 3 * S(w * t / 3), 6 * S(w * t / 3 + 2), 0), ('rays', R): lambda t: (0, 0, 360 * t / 6 if False else 11.25 * S(w * t / 3)), ('arm_r', R): lambda t: (-34 + 4 * S(w * t / 3), 0, -6), ('arm_r_low', R): lambda t: (-30 + 10 * S(w * t / 1.5), 0, 0), ('arm_l', R): lambda t: (4 * S(w * t / 3), 0, 10 + 3 * S(w * t / 3))}
    m = {'idle': clip(3, True, sway), 'walk': clip(1.2, True, {('root', P): lambda t: (0, 1 + S(w * t / .6), 0), ('skirt', R): lambda t: (0, 12 * S(w * t / 1.2), 4 * S(w * t / 1.2)), ('body', R): lambda t: (6, -6 * S(w * t / 1.2), 0), ('arm_r', R): lambda t: (-30, 0, -6), ('arm_r_low', R): lambda t: (-20, 0, 0), ('arm_l', R): lambda t: (14 * S(w * t / 1.2), 0, 16)})}
    m['slap'] = one(1.2, {('body', R): lambda t: (0, -44 * hold(t, .05, .4, .5, .6) + 56 * hump(t, .5, .68, 1.1), 0), ('arm_r', R): lambda t: (-70 * hold(t, .05, .4, .8, 1.1), -40 * hold(t, .05, .4, .5, .6) + 60 * hump(t, .5, .66, 1.1), -40 * hold(t, .05, .4, .8, 1.1)), ('fan', Z): lambda t: [1 + .5 * hold(t, .3, .5, .8, 1)] * 3})
    m['seeds'] = one(1.8, {('head', R): lambda t: (-26 * hold(t, .1, .4, .5, .6) + 20 * hold(t, .52, .62, 1.3, 1.6) + 5 * S(t * 40) * hold(t, .55, .65, 1.2, 1.4), 0, 0), ('head', Z): lambda t: [1 + .16 * hold(t, .1, .45, .5, .6)] * 3, ('neck', R): lambda t: (-14 * hold(t, .1, .4, .5, .6) + 24 * hold(t, .52, .62, 1.3, 1.6), 0, 0), ('arm_{s}', R): lambda t: (30 * hold(t, .1, .4, 1.3, 1.6), 0, 20 * hold(t, .1, .4, 1.3, 1.6))})
    m['bloom'] = one(1.8, {('arm_{s}', R): lambda t: (-150 * hold(t, .1, .5, 1, 1.4), 0, 24 * hold(t, .1, .5, 1, 1.4)), ('skirt', Z): lambda t: [1 + .2 * hump(t, .5, .8, 1.3), 1, 1 + .2 * hump(t, .5, .8, 1.3)], ('head', R): lambda t: (-24 * hold(t, .1, .5, 1, 1.4), 0, 0)})
    m['noon'] = one(5, {('root', P): lambda t: (0, 10 * hold(t, .2, 1.2, 4.2, 4.8), 0), ('arm_{s}', R): lambda t: (-20 * hold(t, .2, 1, 4.2, 4.8), 0, 74 * hold(t, .2, 1, 4.2, 4.8) + 4 * S(t * 5)), ('head', R): lambda t: (-50 * hold(t, .2, 1, 2.3, 2.5) + 10 * hold(t, 2.3, 2.5, 4.2, 4.8), 0, 0), ('rays', R): lambda t: (0, 0, 360 * soft(t, .4, 4.6)), ('rays', Z): lambda t: [1 - .4 * hold(t, .6, 2, 2.3, 2.45) + .35 * hold(t, 2.35, 2.5, 4.1, 4.6)] * 3, ('skirt', R): lambda t: (0, 180 * soft(t, .2, 4.8), 0)})
    m['arrive'] = rise(84, {('rays', Z): lambda t: [.3 + .7 * soft(t, 1.1, 1.6)] * 3, ('arm_{s}', R): lambda t: (0, 0, 80 * hold(t, 1.1, 1.5, 1.6, 2))})
    m['stunned'] = clip(2, True, {('body', R): lambda t: (20, 0, 4 * S(w * t / 2)), ('neck', R): lambda t: (44, 0, 6 * S(w * t / 2)), ('head', R): lambda t: (24, 0, 10 * S(w * t / 2 - 1)), ('rays', R): lambda t: (30, 0, 0), ('arm_{s}', R): lambda t: (26, 0, 4)})
    m['death'] = one(3, {('body', R): lambda t: (40 * soft(t, .6, 1.8), 0, 12 * soft(t, .6, 1.8)), ('neck', R): lambda t: (60 * soft(t, .8, 2), 0, 0), ('head', R): lambda t: (-30 * hold(t, .1, .4, .6, .9) + 20 * soft(t, 1, 2), 0, 0), ('rays', Z): lambda t: [1 - .8 * soft(t, 1, 2.4)] * 3, ('arm_{s}', R): lambda t: (30 * soft(t, .8, 1.8), 0, 0), **gone()})
    return a, m
def hedge():
    a = Sculpt(mats(**SUN)); a.bone('root'); a.bone('hedge', 'root', (0, 0, 0)); a.leaves('hedge', [-15, -2, -6], [30, 22, 12], 'leaf'); a.leaves('hedge', [-13, 14, -5.4], [26, 15, 10.8], 'leaf', t=.5); a.leaves('hedge', [-16.6, -1, -4], [9, 15, 9], 'leaf', [0, 20, 0], .3); a.leaves('hedge', [8, -1, -4.6], [9, 17, 9], 'leaf', [0, -20, 0], .2)
    for i, (x, y) in enumerate(((-9, 10), (-2, 22), (6, 8), (10, 19), (-7, 25), (2, 14))):
        for z in (-6.6, 6.2): a.box('hedge', [x - 1.8, y - 1.8, z], [3.6, 3.6, .8], 'petal', [0, 0, 20 * i], t=.5); a.box('hedge', [x - .8, y - .8, z - .4], [1.6, 1.6, 1.4], 'face', t=1)
    return a, {'idle': clip(3, True, {('hedge', R): lambda t: (1.5 * S(w * t / 3), 0, 1.5 * S(w * t / 3 + 1))})}

# ---------------------------------------------------------------- Her Buzzesty, Queen Beatrix
BEE = dict(fur=('fur', '8a4e08 b87410 e09a20 f6c03e ffe07c fff4c0'), black=('fur', '0c0a10 1c1820 302a34 4a424e 6a606c'), shell=('plate', '5a3008 8a5010 bc7a1c e4a634 fccc60 ffeaa4'), wing=('web', '6a9ab0 9ac8d8 c8e8f0 eefcff'), eye=('glow', '8a1040 c42060 f0508c ffa0c4 ffe4ee'), gold=('plate', GOLD), gem=('glow', '0c6a8a 1ca4c8 50d8f0 b4f8ff'), robe=('fur', '4a1030 721c48 a03064 cc5084 ee84a8'), ermine=('fur', 'a8a0a8 d0c8d0 f0ecf0 ffffff'), sting=('horn', '241820 463040 785868 b4949c ece0dc'), honey=('glow', 'a85a08 dc8c18 ffb838 ffdc80'))
def beatrix():
    a = Sculpt(mats(**BEE)); a.bone('root'); a.bone('body', 'root', (0, 34, 0)); a.bone('belly', 'body', (0, 32, 5)); a.bone('tail', 'belly', (0, 24, 14)); a.bone('head', 'body', (0, 44, -5)); a.bone('wing_{s}', 'body', (4, 44, 5)); a.bone('wing2_{s}', 'body', (4, 40, 7)); a.bone('arm_{s}', 'body', (7, 38, -4)); a.bone('arm_{s}_low', 'arm_{s}', (13, 30, -7)); a.bone('leg_{s}', 'body', (5, 30, 0)); a.bone('sceptre', 'arm_r_low', (-14, 23, -13)); a.bone('cape', 'body', (0, 44, 6))
    a.body('body', [(0, 38, 7, 13, 13), (0, 38.6, 0, 17, 16), (0, 40, -6, 13, 12)], 'fur'); a.leaves('body', [-9, 40, -8], [18, 7, 14], 'ermine', t=-.2)
    for x in range(-2, 3): a.box('body', [x * 3.4 - .6, 41 + .4 * abs(x), -8.6], [1.2, 2.2, 1], 'black')
    a.box('body', [-2, 38.6, -9.4], [4, 4, 1.6], 'gold', [0, 0, 45]); a.box('body', [-1.1, 39.4, -10], [2.2, 2.2, 1.4], 'gem', [0, 0, 45])
    a.body('belly', [(0, 33, 4, 13, 12), (0, 30, 9, 18, 17)], 'black'); a.body('belly', [(0, 30, 9, 19, 18), (0, 26, 14, 20, 19)], 'shell', t=.4); a.body('tail', [(0, 26, 14, 18.6, 17.6), (0, 21, 18, 17, 16)], 'black'); a.body('tail', [(0, 21, 18, 15, 14.6), (0, 16, 20.6, 11, 11)], 'shell', t=.2); a.body('tail', [(0, 16, 20.6, 8.6, 8.6), (0, 12, 21.6, 5.6, 5.6)], 'black'); a.horn('tail', [(0, 11, 21.6), (0, 5, 20), (0, 0, 16)], 3, .8, 'sting')
    for i in range(6): a.box('belly', [-9.8 + 3.3 * i, 20.4 + abs(i - 2.5), 4.6 + .3 * abs(i - 2.5)], [2.6, 2.6, 1.2], 'honey', [30, 0, 45], t=.2) if 0 < i < 5 else None
    for x in (-5, 0, 5): a.box('cape', [x - 3, 20, 6], [6, 25, 1], 'robe', [24, 0, x * .9], (x * .5, 45, 6), cut=1, t=.2); a.box('cape', [x - 3, 19.4, 5.8], [6, 2.6, 1.5], 'ermine', [24, 0, x * .9], (x * .5, 45, 6))
    for s, m in (('l', 1), ('r', -1)):
        for n, l, h, y, t, z in (('wing', 30, 17, 46, 0, 5), ('wing2', 22, 13, 40, -.4, 7)):
            a.box(f'{n}_{s}', [4 if m > 0 else -4 - l, y - h * .3, z], [l, h, .6], 'wing', [0, -20 * m, 16 * m], (4 * m, y, z), t=t, rays=5)
        a.leg(f'arm_{s}', (7 * m, 38, -4), (13 * m, 30.6, -7), 3.8, 3.8, 'black'); a.leaves(f'arm_{s}', [9 * m - 3.6, 32.6, -9], [7.2, 6, 7], 'ermine', [0, 0, 30 * m]); a.leg(f'arm_{s}_low', (13 * m, 30.6, -7), (14 * m, 24, -12), 3, 3, 'black', t=.6)
        for k in (-1, 0, 1): a.horn(f'arm_{s}_low', [(14 * m + k, 24, -12), (14 * m + k * 1.5, 21.6, -14)], 1, .6, 'sting')
        a.horn(f'leg_{s}', [(5 * m, 31, 0), (8 * m, 24, -2), (7 * m, 15, 2), (7.6 * m, 10, 0)], 3.4, 1.4, 'black'); a.leaves(f'leg_{s}', [7 * m - 3, 15, -2.4], [6, 7, 6], 'fur', t=.4)
    a.bar('sceptre', (-14, 12, -12), (-14, 40, -14), 1.5, 1.5, 'gold'); a.box('sceptre', [-16.6, 39, -16.6], [5.2, 5.2, 5.2], 'honey', [0, 45, 0]); a.box('sceptre', [-17, 38, -17], [6, 1.4, 6], 'gold', [0, 45, 0]); a.box('sceptre', [-16.4, 44, -16.4], [4.8, 1.4, 4.8], 'gold', [0, 45, 0]); a.horn('sceptre', [(-14, 45, -14), (-14, 49, -14)], 2, .7, 'gold')
    a.body('head', [(0, 47, -3, 11, 11), (0, 49, -8, 15.4, 14), (0, 48, -13, 12, 10)], 'fur', t=.3); a.box('head', [-4, 43.4, -16], [8, 6, 3], 'black', t=.3)
    for m in (1, -1):
        a.box('head', [6.4 * m - 2.2, 47, -14.4], [4.4, 6.4, 5.4], 'black', [0, -18 * m, -10 * m]); a.box('head', [6.8 * m - 1.9, 47.6, -14.9], [3.8, 5, 5], 'eye', [0, -18 * m, -10 * m]); a.horn('head', arc((3 * m, 54, -12), (.5 * m, 1, -.6), (.9 * m, .3, -1), 5, 2.6), 1.5, .9, 'black'); a.box('head', [7.6 * m - 1.4, 59, -23], [2.8, 2.8, 2.8], 'fur', [20, 30, 0]); a.horn('head', [(1.6 * m, 44, -16), (1 * m, 41.4, -17.4)], 1.8, .8, 'sting')
        for k in range(3): a.horn('head', [(8.6 * m, 52 - k, -14), (11 * m, 53.6 - k * 1.2, -15.4)], .7, .4, 'black')
    for k in range(2): a.box('head', [-5.2, 54.8, -12.6], [10.4, 2.6, 10.4], 'gold', [-8, 45 * k, 0], (0, 55, -7.4))
    for i in range(8): g = i * w / 8; a.horn('head', [(5.4 * S(g), 57, -7.4 + 5.4 * C(g)), (6 * S(g), 61.6 if i % 2 else 60, -7.4 + 6 * C(g))], 2.2, .8, 'gold', t=.4)
    a.box('head', [-1.2, 55, -13.4], [2.4, 2.4, 1.2], 'gem', [0, 0, 45])
    buzz = {('wing_{s}', R): lambda t: (0, 24 * S(w * t * 8), 0), ('wing2_{s}', R): lambda t: (0, 22 * S(w * t * 8 + 1), 0)}
    def fly(l, k=1): return {**buzz, ('root', P): lambda t: (0, 5 + 2 * S(w * t / l), 0), ('belly', R): lambda t: (4 * k * S(w * t / l), 0, 0), ('tail', R): lambda t: (7 * k * S(w * t / l - .7), 0, 0), ('leg_{s}', R): lambda t: (12 + 8 * S(w * t / l - 1), 0, 0), ('cape', R): lambda t: (8 + 6 * S(w * t / l - .5), 0, 0), ('arm_r', R): lambda t: (-20 + 3 * S(w * t / l), 0, 0), ('arm_l', R): lambda t: (4 * S(w * t / l), 0, 4)}
    m = {'idle': clip(2, True, {**fly(2), ('head', R): lambda t: (3 * S(w * t / 2), 6 * S(w * t / 2 + 1), 0)}, .03125), 'walk': clip(1, True, {**fly(1), ('body', R): lambda t: (16, 0, 3 * S(w * t)), ('head', R): lambda t: (-14, 0, 0)}, .03125)}
    def act(l, tr): return clip(l, False, {**{k: v for k, v in fly(1).items() if k not in tr}, **tr}, .05)
    m['sting'] = act(1.3, {('body', R): lambda t: (-30 * hold(t, .05, .4, .5, .6) - 66 * hump(t, .5, .66, 1.1), 0, 0), ('belly', R): lambda t: (20 * hold(t, .05, .4, .5, .6) - 34 * hump(t, .5, .66, 1.1), 0, 0), ('tail', R): lambda t: (-50 * hump(t, .48, .64, 1.1), 0, 0), ('root', P): lambda t: (0, 5 + 8 * hold(t, .05, .4, .5, .62) - 5 * hump(t, .5, .66, 1.1), -14 * hump(t, .5, .66, 1.1))})
    m['decree'] = act(1.8, {('arm_r', R): lambda t: (-120 * hold(t, .1, .5, .7, .8) - 70 * hold(t, .7, .84, 1.3, 1.7), 0, 0), ('sceptre', R): lambda t: (60 * hold(t, .7, .84, 1.3, 1.7), 0, 0), ('head', R): lambda t: (-16 * hold(t, .1, .5, .7, .8) + 10 * hold(t, .7, .84, 1.3, 1.7), 0, 0), ('arm_l', R): lambda t: (30 * hold(t, .1, .5, 1.3, 1.7), 0, 30 * hold(t, .1, .5, 1.3, 1.7))})
    m['honey'] = act(1.8, {('tail', R): lambda t: (-40 * hold(t, .2, .5, 1.2, 1.6) + 12 * S(t * 30) * hold(t, .5, .6, 1.1, 1.3), 0, 0), ('belly', R): lambda t: (-30 * hold(t, .2, .5, 1.2, 1.6), 0, 0), ('belly', Z): lambda t: [1 + .14 * abs(S(t * 10)) * hold(t, .4, .6, 1.1, 1.4)] * 3, ('root', P): lambda t: (0, 5 + 7 * hold(t, .1, .5, 1.2, 1.7), 0)})
    m['waltz'] = act(2, {('root', R): lambda t: (0, 720 * soft(t, .4, 1.7), 0), ('arm_{s}', R): lambda t: (-20, 0, 60 * hold(t, .1, .4, 1.5, 1.9)), ('belly', R): lambda t: (-50 * hold(t, .2, .5, 1.5, 1.9), 0, 0), ('tail', R): lambda t: (-30 * hold(t, .2, .5, 1.5, 1.9), 0, 0), ('cape', R): lambda t: (50 * hold(t, .3, .6, 1.5, 1.9), 0, 0)})
    m['arrive'] = act(2, {('root', P): lambda t: (0, 5 + 90 * (1 - soft(t, 0, 1.3)), 0), ('root', R): lambda t: (0, 360 * (1 - soft(t, 0, 1.3)), 0), ('arm_r', R): lambda t: (-20 - 90 * hold(t, 1.2, 1.5, 1.7, 2), 0, 0)})
    m['stunned'] = clip(1.6, True, {('root', P): lambda t: (0, -8, 0), ('body', R): lambda t: (24, 0, 8 * S(w * t / 1.6)), ('belly', R): lambda t: (-50, 0, 0), ('tail', R): lambda t: (-26, 0, 6 * S(w * t / 1.6)), ('head', R): lambda t: (20, 14 * S(w * t / 1.6), 0), ('wing_{s}', R): lambda t: (10, -20, -40 + 6 * S(w * t / .8)), ('wing2_{s}', R): lambda t: (10, -20, -46), ('arm_{s}', R): lambda t: (36, 0, 0), ('leg_{s}', R): lambda t: (-60, 0, 10)})
    m['death'] = one(3, {**buzz, ('root', P): lambda t: (0, 5 + 6 * hold(t, .1, .5, .7, 1.2) - 13 * soft(t, .8, 1.5), 0), ('root', R): lambda t: (0, 500 * soft(t, 0, 1.4), 86 * soft(t, 1, 1.6)), ('belly', R): lambda t: (-50 * soft(t, .8, 1.6), 0, 0), ('arm_{s}', R): lambda t: (40 * soft(t, 1, 1.6), 0, 0), ('head', R): lambda t: (20 * soft(t, 1, 1.6), 0, 0), **gone()})
    return a, m

# ---------------------------------------------------------------- Tollbert, the Bridge Troll
TROLL = dict(skin=('scale', '1c2a26 2e443c 466258 62847a 88a89a b4ccba'), belly=('scale', '5a6650 7c8a6c a2ae8c c6ceae e4e8cc'), wart=('plate', '2e443c 4a6a50 6e9262 9cba80'), moss=('leaf', MOSS), stone=('plate', '2e3034 46494e 62666c 82878c a4a8aa c8cac8'), brick=('plate', '3a3230 544a46 72665e 94867a b6a898'), hide=('fur', '24140c 3e2618 5e3e26 82583a a87c54'), wood=('bark', WOOD), tusk=('horn', IVORY), eye=('glow', 'a33a06 e8700e ffae2a ffe070'), lamp=('glow', 'd8780c ffae2c ffdc6c fff8c8'), iron=('horn', '1c1e24 32363e 50565e 787e84'), dark=('plate', DARK), gold=('plate', GOLD), paint=('plate', '9a9088 c8beb0 ece4d4 fffaf0'))
def tollbert():
    a = Sculpt(mats(**TROLL)); a.bone('root'); a.bone('hips', 'root', (0, 24, 2)); a.bone('body', 'hips', (0, 28, 2)); a.bone('head', 'body', (0, 48, -12)); a.bone('jaw', 'head', (0, 45, -13)); a.bone('bridge', 'body', (0, 50, 8)); a.bone('lamp', 'bridge', (16, 66, -4)); a.bone('arm_{s}', 'body', (15, 48, -4)); a.bone('arm_{s}_low', 'arm_{s}', (23, 31, -5)); a.bone('sign', 'arm_r_low', (-25, 14, -9)); a.bone('leg_{s}', 'hips', (7, 23, 2)); a.bone('leg_{s}_low', 'leg_{s}', (8.6, 12, -1))
    a.body('hips', [(0, 20, 2, 19, 15), (0, 28, 2, 23, 18)], 'hide'); a.box('hips', [-12, 25, -7.6], [24, 3.6, 19], 'iron'); a.box('hips', [-3, 24, -9.4], [6, 5.6, 2.4], 'gold', t=.3)
    for i in range(9): g = i * w / 9 + .2; a.lock('hips', (10.6 * S(g), 24, 2 + 8.6 * C(g)), 7, 11, 'hide', [-10, math.degrees(g) + 180, 0], t=.4 * (i % 2))
    a.body('body', [(0, 27, 1, 24, 19), (0, 35, -1, 29, 24), (0, 43, -2, 32, 23), (0, 50, -3, 24, 17)], 'skin'); a.round(a.bar, 'body', (0, 34, -8), (0, 34, -13.4), 20, 17, 'belly', 0); a.box('body', [-1, 32, -14.4], [2, 2, 1.4], 'dark')
    for x, y, z in ((9, 46, -12), (-11, 40, -12), (-7, 47, -12.6), (12, 36, -10)): a.box('body', [x - 1.4, y, z], [2.8, 2.8, 2.4], 'wart', [0, 0, 20])
    # An arch of his bridge, still on his back from the day it fell.
    for i in range(9): g = math.radians(-80 + 20 * i); c = (19 * S(g), 47 + 17 * C(g)); a.box('bridge', [c[0] - 4, c[1] - 3.4, 4], [8, 6.8, 13], 'stone' if i % 2 else 'brick', [0, 0, 80 - 20 * i if False else -(-80 + 20 * i)], t=.2 * (i % 3))
    for i in range(7): x = -18 + 6 * i; a.box('bridge', [x - 2.8, 66.6 - abs(i - 3) * .9, 3.4], [5.6, 2.2, 14.2], 'brick', [0, 0, -(x * .5)], t=.5); a.box('bridge', [x - 1.4, 68.4 - abs(i - 3) * .9, 15], [2.8, 6, 2.8], 'stone', t=.3)
    a.box('bridge', [-20, 72, 14.6], [40, 2.4, 3.6], 'wood', t=.4); a.leaves('bridge', [-19, 62, 2], [11, 7, 9], 'moss', t=.3); a.leaves('bridge', [5, 66, 8], [12, 5, 9], 'moss')
    for x, l in ((-17, 12), (-12, 8), (13, 10), (17, 14)): a.lock('bridge', (x, 61 - abs(x) * .5, 3.4), 4, l, 'moss')
    a.bar('bridge', (15, 62, 4), (16, 74, -5), 1.8, 1.8, 'wood'); a.box('lamp', [13.4, 60, -7.6], [5.2, 7, 5.2], 'lamp'); a.box('lamp', [12.6, 66.6, -8.4], [6.8, 1.8, 6.8], 'iron'); a.box('lamp', [12.8, 58.6, -8.2], [6.4, 1.6, 6.4], 'iron'); a.bar('lamp', (16, 68, -5), (16, 74, -5), .8, .8, 'iron')
    for x in (12.8, 18): a.box('lamp', [x, 60, -8.2], [1, 7, 1], 'iron'); a.box('lamp', [x, 60, -2.8], [1, 7, 1], 'iron')
    a.body('head', [(0, 50, -9, 15, 13), (0, 51, -16, 17, 14), (0, 49, -21, 14, 10)], 'skin', t=.2); a.box('head', [-8.6, 53.6, -22.4], [17.2, 3.6, 6], 'skin', t=.6); a.horn('head', arc((0, 51, -20), (0, .1, -1), (0, -1, -.4), 4, 3), 5.4, 3.4, 'skin', t=.6); a.box('head', [1.6, 49.4, -29], [2, 2, 2], 'wart')
    a.body('jaw', [(0, 44.6, -12, 14, 8), (0, 43.4, -20, 16, 7)], 'skin', t=-.2); a.box('jaw', [-6.4, 46.6, -22.6], [12.8, 1, 8], 'dark')
    for m in (1, -1):
        a.box('head', [4.4 * m - 2.2, 51, -22.6], [4.4, 3, 1.6], 'dark'); a.box('head', [4.4 * m - 1.3, 51.3, -23], [2.6, 2.2, 1.4], 'eye'); a.horn('jaw', [(5 * m, 46, -22), (6 * m, 50, -23.6), (5.4 * m, 53.4, -23.4)], 2.8, 1, 'tusk'); a.horn('head', arc((8 * m, 51, -13), (m, .2, .2), (m, .5, .7), 4, 2.8), 4.4, 1.2, 'skin', flat=.5); a.box('head', [12 * m - 1, 48.6, -12], [2, 2.6, 1], 'gold')
    for i in range(7): a.lock('head', (-6 + 2 * i, 57.4, -14 + abs(i - 3)), 3.4, 9, 'moss', [60, 12 * (i - 3), 0], t=.3)
    for i in range(5): a.lock('jaw', (-5 + 2.5 * i, 41.6, -22), 3, 8 - abs(i - 2), 'moss', [-8, 0, 0])
    for s, m in (('l', 1), ('r', -1)):
        a.leg(f'arm_{s}', (15 * m, 49, -4), (23 * m, 32, -5), 11, 11, 'skin'); a.leg(f'arm_{s}_low', (23 * m, 32, -5), (25 * m, 17, -8), 12, 12, 'skin', t=.1); a.box(f'arm_{s}_low', [25 * m - 6.6, 18, -14], [13.2, 4, 12.4], 'iron', [0, 0, 6 * m]); a.round(a.post, f'arm_{s}_low', (25 * m, 18, -8), (25.4 * m, 11, -9), 12, 11, 'skin', 0, t=.3); a.leaves(f'arm_{s}', [17 * m - 6, 46, -9], [12, 6, 11], 'moss', [0, 0, -24 * m])
        for k in range(4): x = 25 * m + (k - 1.5) * 3; a.horn(f'arm_{s}_low', [(x, 12, -13), (x, 8.6, -14.4), (x, 7, -12)], 3, 1.6, 'skin')
        a.leg(f'leg_{s}', (7 * m, 24, 2), (8.6 * m, 12, -1), 11, 11.6, 'skin', t=-.3); a.leg(f'leg_{s}_low', (8.6 * m, 13, -1), (9 * m, 4, 1), 10, 10, 'skin', t=-.2); a.box(f'leg_{s}_low', [9 * m - 6, 0, -9], [12, 4.6, 15], 'skin')
        for k in (-1, 0, 1): a.box(f'leg_{s}_low', [9 * m + k * 3.8 - 1.7, 0, -11], [3.4, 3.2, 3], 'tusk', t=-.8)
    a.bar('sign', (-25, 13, 16), (-25, 13, -36), 4, 4, 'wood'); a.box('sign', [-36, 5.5, -37], [22, 15, 3], 'wood', t=.6); a.box('sign', [-34.6, 7, -37.8], [19.2, 12, 1.2], 'paint')
    for x in (-33, -28.6, -24.2): a.box('sign', [x, 9.4, -38.4], [1.3, 7.4, 1], 'dark', t=.5)                                  # a fence nobody passes
    a.box('sign', [-33.6, 12.4, -38.6], [17, 1.6, 1], 'dark', t=.5); a.box('sign', [-20.4, 9.4, -38.4], [3.4, 3.4, 1], 'gold', [0, 0, 45])
    for x in (-36.4, -13.8): a.horn('sign', [(x, 19, -35.4), (x + (x + 25) * .2, 24, -35.4)], 2, .8, 'iron')
    G = {('sign', R): lambda t: (30, 0, 0)}
    m = biped_moves(stride=22, pace=1.3, breath=3, arms=14, lean=8, extra={'idle': {**G, ('lamp', R): lambda t: (6 * S(w * t / 3), 0, 8 * S(w * t / 3 + 1)), ('jaw', R): lambda t: (4 + 4 * S(w * t / 3), 0, 0)}, 'walk': {**G, ('lamp', R): lambda t: (14 * S(w * t / .65), 0, 12 * S(w * t / 1.3)), ('body', P): lambda t: (0, 1.4 * S(w * t / .65), 0), ('bridge', R): lambda t: (2 * S(w * t / .65), 0, 2 * S(w * t / 1.3))}}); del m['attack']
    def act(l, tr): return one(l, {**G, **tr})
    m['slam'] = act(1.6, {('arm_r', R): lambda t: (-150 * hold(t, .05, .6, .72, .84) + 24 * hold(t, .74, .86, 1.2, 1.5), 0, 14 * hold(t, .05, .6, 1.2, 1.5)), ('arm_l', R): lambda t: (-60 * hold(t, .05, .6, .72, .84) + 30 * hold(t, .74, .86, 1.2, 1.5), 0, 0), ('body', R): lambda t: (-20 * hold(t, .05, .6, .7, .82) + 34 * hold(t, .74, .86, 1.15, 1.5), 0, 0), ('sign', R): lambda t: (30 + 20 * hold(t, .74, .86, 1.2, 1.5), 0, 0), ('jaw', R): lambda t: (26 * hold(t, .5, .7, 1, 1.3), 0, 0)})
    m['sweep'] = act(1.5, {('body', R): lambda t: (6, 50 * hold(t, .05, .5, .6, .7) - 62 * hump(t, .6, .8, 1.3), 0), ('arm_r', R): lambda t: (-60 * hold(t, .05, .5, 1, 1.3), 0, -60 * hold(t, .05, .5, 1, 1.3)), ('sign', R): lambda t: (30 - 20 * hold(t, .05, .5, 1, 1.3), 0, 0), ('hips', R): lambda t: (0, -14 * hump(t, .6, .8, 1.3), 0)})
    m['rock'] = act(1.8, {('arm_l', R): lambda t: (70 * hold(t, .05, .35, .5, .7) - 150 * hold(t, .5, .8, .94, 1.06) - 30 * hold(t, .96, 1.08, 1.3, 1.6), 0, 10), ('body', R): lambda t: (40 * hold(t, .05, .35, .5, .7) - 16 * hold(t, .55, .8, .94, 1.06) + 20 * hold(t, .96, 1.08, 1.3, 1.6), -14 * hold(t, .55, .8, 1, 1.4), 0), ('arm_r', R): lambda t: (20, 0, 0)})
    m['toll'] = act(2, {('head', R): lambda t: (-26 * hold(t, .1, .5, .6, .74) + 18 * hold(t, .62, .76, 1.5, 1.9), 7 * S(t * 24) * hold(t, .7, .8, 1.4, 1.6), 0), ('jaw', R): lambda t: (44 * hold(t, .6, .72, 1.5, 1.8), 0, 0), ('arm_{s}', R): lambda t: (30 * hold(t, .1, .5, 1.5, 1.9), 0, 44 * hold(t, .1, .5, 1.5, 1.9)), ('body', R): lambda t: (-16 * hold(t, .1, .5, .6, .74) + 12 * hold(t, .62, .76, 1.5, 1.9), 0, 0), ('lamp', R): lambda t: (20 * S(t * 16) * hold(t, .6, .8, 1.5, 2), 0, 0)})
    m['light'] = act(1.8, {('arm_l', R): lambda t: (-150 * hold(t, .1, .45, .6, .9) - 50 * hold(t, .7, 1, 1.3, 1.6), 0, 10 * hold(t, .1, .45, .6, .9)), ('body', R): lambda t: (36 * hold(t, .7, 1, 1.3, 1.6), 20 * hold(t, .7, 1, 1.3, 1.6), 0), ('lamp', Z): lambda t: [max(.01, 1 - soft(t, .45, .55) + soft(t, 1.5, 1.75))] * 3})
    m['arrive'] = rise(80, {('jaw', R): lambda t: (40 * hold(t, 1.1, 1.3, 1.6, 2), 0, 0), ('head', R): lambda t: (-20 * hold(t, 1.1, 1.3, 1.6, 2), 0, 0), **G})
    m['stunned'] = clip(2, True, {**G, ('hips', P): lambda t: (0, -11, 0), ('leg_{s}', R): lambda t: (-64, 14, 0), ('leg_{s}_low', R): lambda t: (76, 0, 0), ('body', R): lambda t: (18, 0, 5 * S(w * t / 2)), ('head', R): lambda t: (20, 14 * S(w * t / 2), 8 * S(w * t / 2 + 1)), ('jaw', R): lambda t: (24, 0, 0), ('arm_{s}', R): lambda t: (-10, 0, 14)})
    m['death'] = act(3, {('root', R): lambda t: (84 * soft(t, .8, 1.6), 0, 0), ('root', P): lambda t: (0, 3 * soft(t, .8, 1.6), 0), ('body', R): lambda t: (-20 * hold(t, .1, .5, .7, 1.2), 0, 8 * S(t * 7) * (1 - soft(t, .6, 1.4))), ('arm_{s}', R): lambda t: (-60 * hold(t, .1, .5, .8, 1.4), 0, 40 * soft(t, .8, 1.6)), ('jaw', R): lambda t: (40 * hold(t, .1, .4, 1, 1.6), 0, 0), **gone()})
    return a, m
def lantern():
    a = Sculpt(mats(**TROLL)); a.bone('root'); a.bone('lamp', 'root', (0, 0, 0)); a.box('lamp', [-6, 0, -6], [12, 2.4, 12], 'iron'); a.box('lamp', [-4.6, 2.4, -4.6], [9.2, 12, 9.2], 'lamp'); a.box('lamp', [-6.4, 14, -6.4], [12.8, 2.4, 12.8], 'iron'); a.box('lamp', [-4, 16.4, -4], [8, 2.6, 8], 'iron', t=.5); a.horn('lamp', arc((-3, 18.6, 0), (0, 1, 0), (1, -.6, 0), 5, 2.2), 1.3, 1.3, 'iron')
    for x in (-6, 4.6):
        for z in (-6, 4.6): a.box('lamp', [x, 2, z], [1.4, 12.4, 1.4], 'iron', t=.4)
    return a, {'idle': clip(2, True, {('lamp', R): lambda t: (0, 0, 2 * S(w * t / 2)), ('lamp', Z): lambda t: [1 + .03 * S(w * t)] * 3})}

# ---------------------------------------------------------------- Escargoliath, the Slow Doom
SNAIL = dict(skin=('scale', '3a2e3c 5a4856 80687a a68c98 ccb4b4 ecdcd0'), foot=('scale', '5a4a3c 86705a b0987a d4c09c f0e4c4'), shell=('plate', '2a1408 4a2410 744018 a06428 c88e44 e8bc74 fce6b0'), stripe=('plate', '1a0c18 34162c 562444 7c3a60 a45a80'), tip=('plate', '5a7a5a 86a87c b8d0a0 e4f0c8'), eye=('glow', '2a6a10 50a81c 90e03c d0ff88'), dark=('plate', DARK), slime=('glow', '2c7a2c 50b048 8ce078 ccffb0'), spike=('horn', IVORY), moss=('leaf', MOSS))
def escargoliath():
    a = Sculpt(mats(**SNAIL)); a.bone('root'); a.bone('foot', 'root', (0, 0, 0)); a.bone('tail', 'foot', (0, 5, 22)); a.bone('neck', 'foot', (0, 9, -16)); a.bone('head', 'neck', (0, 22, -26)); a.bone('eye_{s}', 'head', (4, 30, -28)); a.bone('feeler_{s}', 'head', (4.4, 20, -34)); a.bone('shell', 'root', (0, 30, 8))
    a.body('foot', [(0, 5, -22, 17, 10), (0, 6, -12, 24, 12), (0, 6, 2, 27, 13), (0, 5.6, 14, 24, 11), (0, 4.6, 24, 16, 9)], 'skin'); a.body('foot', [(0, 1.6, -24, 20, 3), (0, 1.6, -10, 29, 3.2), (0, 1.6, 6, 31, 3.2), (0, 1.6, 24, 20, 3)], 'foot'); a.body('tail', [(0, 4.4, 22, 16, 8), (0, 3.2, 32, 10, 6), (0, 1.8, 42, 4, 3.4)], 'skin')
    for i in range(7): a.box('foot', [13 + 1.4 * S(i), 0, -20 + 6.4 * i], [3.4, 2, 5], 'slime', [0, 0, 8], both=True)
    a.body('neck', [(0, 8, -14, 17, 13), (0, 14, -20, 15, 13), (0, 22, -25, 13, 12)], 'skin'); a.box('neck', [-4.4, 4, -25], [8.8, 15, 4], 'foot', [24, 0, 0], t=.2)
    a.body('head', [(0, 22, -22, 13, 12), (0, 24, -29, 15.6, 13.4), (0, 22, -35, 12, 10)], 'skin', t=.3); a.box('head', [-4.4, 17.4, -38.6], [8.8, 3.6, 4], 'foot'); a.box('head', [-3, 18.6, -39], [6, 1.4, 2], 'dark')
    for i in range(4): a.box('head', [-2.8 + 1.6 * i, 17.6, -39.4], [.9, 1.6, 1], 'spike')
    for s, m in (('l', 1), ('r', -1)):
        a.horn(f'eye_{s}', [(4 * m, 29, -28), (6 * m, 38, -30), (7.6 * m, 46, -32)], 4.4, 3, 'skin', t=.4); a.round(a.bar, f'eye_{s}', (7.8 * m, 49, -29.6), (7.8 * m, 49, -35.6), 7, 7, 'foot', 0, t=.8); a.box(f'eye_{s}', [7.8 * m - 2.4, 46.8, -36.6], [4.8, 4.8, 1.6], 'eye'); a.box(f'eye_{s}', [7.8 * m - 1, 47.4, -37], [2, 3.4, 1.2], 'dark'); a.box(f'eye_{s}', [7.8 * m - 4, 50.4, -37], [8, 2.6, 8], 'skin', [6, 0, -10 * m], t=-.2)
        a.horn(f'feeler_{s}', arc((4.4 * m, 20, -36), (.5 * m, .2, -1), (.3 * m, -.8, -.6), 3, 2.6), 2, 1.2, 'skin', t=.5)
    # The shell: a spiral of thirty rooms, each a little smaller, with a garden on the roof.
    n = 30
    for i in range(n):
        u = i / (n - 1); g = 2.55 + u * w * 2.1; r = 25 * (1 - u) ** .9 + 1; b = 20 + 9 * u; c = (0, 32 + r * C(g) * .92, 8 - r * S(g)); d = (12.6 * (1 - u) + 6) * 1.02
        a.box('shell', [-b / 2, c[1] - d * .62, c[2] - d * .62], [b, d * 1.24, d * 1.24], 'stripe' if i % 5 == 4 else 'shell', [-math.degrees(g), 0, 0], t=.7 - u * .4 + .3 * (i % 2)); a.box('shell', [-b / 2 - 1.3, c[1] - d * .42, c[2] - d * .42], [b + 2.6, d * .84, d * .84], 'stripe' if i % 5 == 4 else 'shell', [-math.degrees(g), 0, 0], t=.9 - u * .4)
        q = r + d * .5; a.box('shell', [-b / 2 - 1.9, 32 + q * C(g) * .92 - 1.1, 8 - q * S(g) - (1.6 + r * .2)], [b + 3.8, 2.2, 3.2 + r * .4], 'stripe', [-math.degrees(g), 0, 0], t=.3) if i > 11 else None
        if i < 15 and i % 2 == 0: k = 25 * (1 - u) ** .9 + 8; a.horn('shell', [(0, 32 + (k + 1) * C(g) * .92, 8 - (k + 1) * S(g)), (0, 32 + (k + 7 - i * .2) * C(g) * .92, 8 - (k + 7 - i * .2) * S(g))], 4.6 - i * .14, 1.2, 'spike', both=False)
    a.box('shell', [-16.5, 28, 4], [33, 7, 7], 'tip', [45, 0, 0], (0, 32, 8), t=.3); a.leaves('shell', [-9, 58, 0], [18, 6, 15], 'moss', t=.3); a.leaves('shell', [-12, 50, 16], [13, 6, 10], 'moss')
    w3 = w / 3
    crawl = lambda l, k=1: {('foot', Z): lambda t: [1 - .03 * k * S(w * t / l), 1, 1 + .06 * k * S(w * t / l)], ('neck', P): lambda t: (0, 0, -1.6 * k * S(w * t / l)), ('tail', R): lambda t: (0, 8 * k * S(w * t / l), 0), ('shell', R): lambda t: (2.4 * k * S(w * t / l - .6), 0, 1.6 * k * S(w * t / l)), ('eye_l', R): lambda t: (8 * S(w * t / l), 6 * S(w * t / l + 1), 5 * S(w * t / l)), ('eye_r', R): lambda t: (8 * S(w * t / l + 2), 6 * S(w * t / l + 2.4), 5 * S(w * t / l + 1)), ('feeler_{s}', R): lambda t: (10 * S(w * t / l * 2), 0, 0), ('head', R): lambda t: (4 * S(w * t / l + .6), 8 * S(w * t / l), 0)}
    m = {'idle': clip(3, True, crawl(3, .7)), 'walk': clip(1.6, True, crawl(1.6, 1.4))}
    def act(l, tr): return one(l, {**{k: v for k, v in crawl(1.6).items() if k not in tr}, **tr})
    m['bite'] = act(1.3, {('neck', R): lambda t: (-26 * hold(t, .05, .45, .55, .66) + 24 * hump(t, .56, .7, 1.1), 0, 0), ('head', R): lambda t: (-18 * hold(t, .05, .45, .55, .66) + 16 * hump(t, .56, .7, 1.1), 0, 0), ('neck', P): lambda t: (0, 0, 6 * hold(t, .05, .45, .55, .66) - 14 * hump(t, .56, .7, 1.1)), ('eye_{s}', R): lambda t: (-30 * hump(t, .56, .7, 1.1), 0, 0)})
    m['spit'] = act(1.8, {('neck', R): lambda t: (-22 * hold(t, .1, .5, .62, .74) + 14 * hold(t, .64, .76, 1.3, 1.6), 0, 0), ('head', R): lambda t: (-20 * hold(t, .1, .5, 1.3, 1.6), 16 * S(t * 8) * hold(t, .6, .8, 1.3, 1.5), 0), ('head', Z): lambda t: [1 + .2 * hold(t, .1, .5, .62, .74), 1, 1 + .1 * hold(t, .1, .5, .62, .74)]})
    m['flop'] = act(1.8, {('root', R): lambda t: (-26 * hold(t, .1, .6, .76, .9), 0, 0), ('root', P): lambda t: (0, 10 * hold(t, .1, .6, .76, .9), 10 * hold(t, .1, .6, .76, .9)), ('foot', Z): lambda t: [1 + .2 * hump(t, .86, .96, 1.4), 1 - .2 * hump(t, .86, .96, 1.4), 1], ('shell', P): lambda t: (0, -4 * hump(t, .86, .96, 1.4), 0)})
    hid = {('foot', Z): lambda t: [.001] * 3, ('shell', P): lambda t: (0, -10, 0)}
    m['hide'] = one(.9, {('foot', Z): lambda t: [max(.001, 1 - soft(t, .2, .7))] * 3, ('shell', P): lambda t: (0, -10 * soft(t, .4, .8), 0), ('eye_{s}', R): lambda t: (60 * soft(t, 0, .2), 0, 0)})
    m['spin'] = clip(.5, True, {**hid, ('root', R): lambda t: (0, 720 * t, 0), ('shell', R): lambda t: (6, 0, 6)}, .05)
    m['peek'] = one(1, {('foot', Z): lambda t: [max(.001, soft(t, .2, .7))] * 3, ('shell', P): lambda t: (0, -10 * (1 - soft(t, .1, .6)), 0), ('eye_{s}', R): lambda t: (60 * (1 - soft(t, .6, .9)), 0, 0)})
    m['arrive'] = rise(62, {('eye_{s}', R): lambda t: (70 * (1 - soft(t, 1.2, 1.6)), 0, 0), ('neck', R): lambda t: (30 * (1 - soft(t, 1, 1.5)), 0, 0)})
    m['stunned'] = clip(1.6, True, {('neck', R): lambda t: (34, 0, 6 * S(w * t / 1.6)), ('head', R): lambda t: (-10, 16 * S(w * t / 1.6), 0), ('eye_l', R): lambda t: (40 * S(w * t / .8), 0, 40 * C(w * t / .8)), ('eye_r', R): lambda t: (40 * C(w * t / .8), 0, 40 * S(w * t / .8)), ('shell', R): lambda t: (0, 0, 10 * S(w * t / 1.6))})
    m['death'] = one(3, {('neck', R): lambda t: (-20 * hold(t, .1, .4, .6, 1) + 40 * soft(t, .7, 1.5), 0, 0), ('eye_{s}', R): lambda t: (90 * soft(t, 1, 1.8), 0, 0), ('foot', Z): lambda t: [1 + .2 * soft(t, .8, 2), 1 - .5 * soft(t, .8, 2), 1], ('shell', R): lambda t: (0, 0, 50 * soft(t, 1.2, 2)), ('shell', P): lambda t: (0, -6 * soft(t, 1.2, 2), 0), **gone()})
    return a, m
def swarm():
    a = Sculpt(mats(**BEE)); a.bone('root'); m = {}
    for i in range(14):
        g, e = i * 2.4, math.asin(-.9 + i * .138); r = 10.5; x, y, z = r * C(e) * S(g), 13 + r * S(e), r * C(e) * C(g); b = f'bee{i}'; a.bone(b, 'root', (0, 13, 0)); t = [0, math.degrees(g) + 90, 0]; o = (x, y, z)
        a.box(b, [x - 1.6, y - 1.4, z - 2.4], [3.2, 2.8, 4.8], 'fur', t, o); a.box(b, [x - 1.75, y - 1.55, z - 1], [3.5, 3.1, 1.1], 'black', t, o); a.box(b, [x - 1.75, y - 1.55, z + 1], [3.5, 3.1, 1.1], 'black', t, o); a.box(b, [x - 1, y - .8, z - 3], [2, 1.6, .8], 'black', t, o); a.box(b, [x - 3.4, y + 1.4, z - .8], [6.8, .4, 2.2], 'wing', t, o, t=.4); a.box(b, [x - .5, y - .5, z + 2.2], [1, 1, 1.6], 'sting', t, o)
        m[(b, R)] = (lambda k, f: lambda t: (14 * S(w * t * 2 + f), k * 360 * t / 1.5, 0))(1 if i % 2 else -1, i); m[(b, P)] = (lambda f: lambda t: (0, 1.8 * S(w * t / .5 + f), 0))(i * 1.7)
    return a, {'idle': clip(1.5, True, m, .05)}
