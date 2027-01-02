"""Sculpted bosses of crypts, ruins, cities and the sky. Written out by tools/bosses_high.py. All art here is original.

Each function gives a Sculpt and its moves. Directions as in tools/sculpt.py: +y up, the boss faces -z, +x is its left.
"""
import math
from sculpt import R, P, Sculpt, arc, clip, eyes, hump, lerp, limbs, ramp, CLAW, IVORY, MOSS, NOSE
S, C, TAU, Z = math.sin, math.cos, math.tau, 'scale'
BASE = {'claw': ('horn', CLAW), 'horn': ('horn', IVORY), 'nose': ('plate', NOSE), 'moss': ('leaf', MOSS)}
GOLD = ('plate', ramp('3e2408 6e4410 a46c1c d29a34 f0c860 fdeaa4 fffbe0'))
IRON = ('plate', ramp('14161a 26292f 3c4149 5a616a 7e868e a8afb4 d6dadb'))

def hold(t, a, b, c, d):
    """0 before a, 1 between b and c, 0 after d."""
    return min(hump(t, a, b, 1e9), 1) if t < b else 1 if t <= c else hump(t, -1e9, c, d)
def ease(t, a, b): x = max(0, min(1, (t - a) / (b - a))); return x * x * (3 - 2 * x)
def both(**parts): return parts
def merge(*many):
    out = {}
    for m in many: out.update(m)
    return out

# ---------------------------------------------------------------- the Pallbearer: an undertaker beetle with three coffins
def pallbearer():
    a = Sculpt({**BASE, 'shell': ('plate', ramp('08090f 11141f 1d2233 2e364c 46526c 6c7c96 a8b6c8')), 'band': ('plate', ramp('4a1606 7e2a0a b4480f dc6c1c f49a40 fcc884')), 'joint': ('plate', ramp('0c0a0c 191518 2a2428 40383c 5c5256 7e7276')),
                'hair': ('fur', ramp('5c3c10 84601c b08a30 d6b254 f0d68a fbeec0')), 'wood': ('bark', ramp('1c0f0a 33190f 4e2817 6c3c22 8c5532 ae7448 cc9a6a')), 'pale': ('bark', ramp('3c3228 5c4e3e 80705a a4937a c6b79c e4dac4')), 'iron': IRON, 'gold': GOLD,
                'silk': ('fur', ramp('0a080e 15111b 231d2c 372e43 50455e 74688a')), 'hat': ('plate', ramp('06060a 0e0e15 191a24 2a2c39 434656 686c7e')), 'ribbon': ('plate', ramp('3c0a14 6c1422 9c2434 c84450 e88088')), 'bone': ('horn', IVORY),
                'eye': ('eye', ramp('1a0e02 704c08 d8a41c ffdc58 fff6b8')), 'soul': ('glow', ramp('0c6c74 1ca4a4 48d8cc 98f8e4 e0fff8'))})
    a.bone('root'); a.bone('body', 'root', (0, 20, 4)); a.bone('head', 'body', (0, 20, -18)); a.bone('hat', 'head', (0, 28, -24)); a.bone('feeler_{s}', 'head', (5, 24, -29)); a.bone('jaw_{s}', 'head', (4, 16, -32)); a.bone('load', 'body', (0, 33, 10)); a.bone('lamp', 'load', (0, 76, -12))
    for i, (b, p) in enumerate((('coffin1', 'load'), ('coffin2', 'coffin1'), ('coffin3', 'coffin2'))): a.bone(b, p, (0, 33 + 11 * i, 10))
    # Body: a deep round trunk under two wing cases, black with torn orange bands, and a fringe of gold hair.
    a.body('body', [(0, 17, 30, 14, 12), (0, 18.6, 20, 27, 19), (0, 19, 6, 32, 21), (0, 19, -8, 29, 20), (0, 19, -16, 22, 16)], 'joint')
    for z0, z1, w0, w1, h0, h1, m in ((-5, 4, 27, 34, 28, 32, 'shell'), (4, 9, 35, 36, 32, 33, 'band'), (9, 17, 36, 34, 33, 32, 'shell'), (17, 22, 34, 31, 32, 30, 'band'), (22, 30, 30, 20, 29.6, 24, 'shell')):
        for x0, w, tilt, dy in ((.5, .2, 4, 0), (.5 + .17, .18, 24, -1.2), (.5 + .33, .16, 52, -4.4)):
            ww = (w0 + w1) / 2; hh = (h0 + h1) / 2; x = (x0 - .5) * ww + .3; up = math.degrees(math.atan2(h0 - h1, z1 - z0)); q = (x, hh + dy, z0)
            a.box('body', [x, hh + dy - 2.6, z0], [ww * w + 1.4, 2.8, z1 - z0 + .8], m, [up, 0, tilt], q, both=True, t=.5 if tilt < 20 else .1 if tilt < 40 else -.4)
        a.box('body', [ww * .46, hh - 15, z0], [2.6, 9.5, z1 - z0 + .6], m, [0, 0, -6], both=True, t=-.5)
    for i, (z, w, h) in enumerate(((27, 20, 15), (30.5, 15, 12), (34, 9, 8))): a.box('body', [-w / 2, 24 - i * 2 - h, z], [w, h, 4.4], 'band' if i == 1 else 'shell', [-14, 0, 0], t=.2)
    a.box('body', [-.5, 31.6, -4], [1, 1.6, 30], 'joint', [-1, 0, 0], t=-1)
    for z, l in ((-6, 5), (2, 6), (10, 6), (18, 5)): a.lock('body', (16.4, 20, z + 4), 8, l, 'hair', [0, 84, 0], both=True); a.lock('body', (15.6, 17, z + 7), 7, l, 'hair', [0, 80, 8], both=True, t=-.7)
    # The collar: a broad dark shield with a hairy edge.
    for w, h, z, l, t in ((26, 13, -18, 12, 0), (21, 17, -18.6, 12.4, .2), (15, 20, -17.6, 11, .5)): a.box('body', [-w / 2, 22 - h / 2, z], [w, h, l], 'shell', [-6, 0, 0], (0, 22, -12), t=t)
    a.box('body', [-9, 31.3, -17.4], [18, 1.2, 1.6], 'gold'); [a.lock('body', (x, 30.6 - abs(x) * .55, -18.6), 5.4, 6, 'hair', [-18, x * 2.4, x * 2], both=x > 0) for x in (0, 5, 9.6)]
    # Head: a blunt wedge with big mournful eyes, club feelers and ice-tong jaws.
    a.body('head', [(0, 20, -16, 15, 13), (0, 20, -24, 16.6, 13), (0, 18.6, -31, 12, 9)], 'shell', t=.3); a.box('head', [-5, 13.4, -32.6], [10, 5, 6], 'joint', [14, 0, 0]); a.box('head', [-3, 20.6, -33.6], [6, 5, 4], 'band', [-18, 0, 0], t=.2)
    a.box('head', [5.4, 18.4, -30], [5, 7, 7.4], 'eye', [0, -14, 10], both=True, slit=0); a.box('head', [6.6, 19.4, -30.5], [2.6, 3.6, 2], 'joint', [0, -14, 10], (7.9, 21.9, -26.3), both=True, t=-2); a.box('head', [4.8, 24.6, -31], [6.4, 2.4, 9], 'shell', [6, -14, -14], both=True, t=.9); a.box('head', [5.2, 17, -29.6], [5.6, 2, 7.4], 'joint', [0, -14, 10], both=True)
    a.horn('feeler_{s}', arc((5, 24, -30), (.7, .9, -.8), (.8, .3, -.8), 4, 3), 1.5, 1.2, 'joint'); tip = arc((5, 24, -30), (.7, .9, -.8), (.8, .3, -.8), 4, 3)[-1]
    for i in range(3): a.box('feeler_{s}', [tip[0] - 2.4 + i * 1.5, tip[1] - 2.2 + i * .5, tip[2] - 2 - i * 1.5], [4.2 - i * .3, 3.6, 1.7], 'band', [0, 32, 0], t=.3 * i)
    a.horn('jaw_{s}', [(4, 15.4, -31), (8.6, 14.6, -37), (8, 14, -43), (2.6, 13.4, -47)], 4.2, 1.6, 'bone', t=-.3); [a.horn('jaw_{s}', [(x, 14.2, z), (x - 2.6, 14, z - .8)], 1.5, .8, 'bone') for x, z in ((7.8, -38.4), (7.4, -41.6))]
    for i in range(3): a.lock('head', (3.2 * (i - 1), 15, -33.4), 3.4, 7 - abs(i - 1) * 1.5, 'silk', [-10, 0, 0])
    # A mourner's top hat, a size too small, with a ribbon and a bone pin.
    tilt = [-6, 0, -13]; q = (0, 28, -24)
    for o, s, m, t in (([-8, 27.6, -32], [16, 1.6, 15], 'hat', .3), ([-9.4, 28, -29.6], [18.8, 1.2, 10], 'hat', 0), ([-5.2, 29, -29.6], [10.4, 13, 10.4], 'hat', 0), ([-5.8, 29.4, -30.2], [11.6, 3.2, 11.6], 'ribbon', 0), ([-5.8, 40.4, -30.2], [11.6, 2.2, 11.6], 'hat', .7)): a.box('hat', o, s, m, tilt, q, t=t)
    a.box('hat', [3.6, 29, -31.4], [2, 5, 1.4], 'bone', tilt, q); a.lock('hat', (-3, 30, -18.4), 4, 12, 'ribbon', [22, 0, -8]); a.lock('hat', (1, 30, -18.2), 4, 9, 'ribbon', [28, 0, 6], t=-.5)
    # Six legs. The front pair are spades, worn bright from the digging.
    for n, hip, knee, foot, w in (('leg_m{s}', (13, 15, 2), (29, 21, 3), (36, 0, 5), 5.4), ('leg_b{s}', (12, 15, 16), (27, 21, 24), (33, 0, 35), 5.4)):
        a.bone(n, 'body', hip); a.bone(n + '_low', n, knee); a.bar(n, hip, knee, w, w + 1.4, 'shell', 1); a.bar(n, lerp(hip, knee, .1), knee, w + 1.6, w * .7, 'shell', .4, t=.5); mid = lerp(knee, foot, .55)
        a.bar(n + '_low', knee, mid, w * .8, w * .9, 'shell', .8, t=.2); a.bar(n + '_low', mid, foot, w * .5, w * .55, 'joint', .3, t=.5); a.box(n + '_low', [knee[0] - 3, knee[1] - 1.6, knee[2] - 3], [6, 4, 6], 'band', [0, 0, -30])
        [a.horn(n + '_low', [lerp(knee, foot, k), [lerp(knee, foot, k)[0] + 3.4, lerp(knee, foot, k)[1] - .6, lerp(knee, foot, k)[2] + 1]], 1.3, .7, 'bone') for k in (.28, .46)]; [a.horn(n + '_low', [foot, (foot[0] + 3, .6, foot[2] + m * 2.6)], 1.4, .8, 'claw') for m in (-1, 1)]
    a.bone('arm_{s}', 'body', (13, 15, -13)); a.bone('spade_{s}', 'arm_{s}', (25, 17, -22)); a.bar('arm_{s}', (12, 15, -12), (25, 17, -22), 7, 8, 'shell', 1.4); a.bar('arm_{s}', (13, 16, -13), (25, 18, -22), 8.6, 5, 'shell', .8, t=.6)
    a.bar('spade_{s}', (25, 17, -22), (26, 8, -30), 7, 6.4, 'shell', 1, t=.2)
    a.box('spade_{s}', [18, .6, -33.6], [15, 12, 3], 'iron', [-24, 0, 0], (25, 10, -31), t=.4); a.box('spade_{s}', [20, 3, -34.4], [11, 8, 1.6], 'iron', [-24, 0, 0], (25, 10, -31), t=1.3); [a.horn('spade_{s}', [(19 + i * 4.4, 1, -35.6), (19 + i * 4.6, -.4 if i % 3 else .4, -41)], 3, 1.6, 'iron', t=1) for i in range(4)]
    # The load: three coffins, each worse than the one below, chained down, and a soul lamp on a crook.
    def coffin(b, y, w, l, h, mat, yaw, z0, t):
        q = (0, y, 10); r = [0, yaw, 0]
        for k, (f, z, n) in enumerate(((.66, z0, .2), (.86, z0 + l * .16, .16), (1, z0 + l * .28, .22), (.88, z0 + l * .48, .22), (.72, z0 + l * .68, .32))):
            a.box(b, [-w * f / 2, y, z], [w * f, h - 1.6, l * n + .4], mat, r, q, t=t); a.box(b, [-w * f / 2 - .9, y + h - 2, z - .2], [w * f + 1.8, 2, l * n + .8], mat, r, q, t=t + .9)
        a.box(b, [-1, y + h - .6, z0 + 4], [2, 1, l * .5], 'gold', r, q); a.box(b, [-3.6, y + h - .6, z0 + 9], [7.2, 1, 2], 'gold', r, q)
        [a.box(b, [w * .46, y + h * .4, z0 + l * k], [1.6, 2, 4], 'iron', r, q, both=True) for k in (.36, .62)]
    coffin('coffin1', 33, 25, 46, 11, 'wood', 0, -12, 0); coffin('coffin2', 44, 21, 40, 10, 'pale', 9, -9, 0); coffin('coffin3', 54, 16, 31, 9, 'wood', -12, -5, .6)
    for z in (-2, 20): [a.bar('load', p, q, 1.6, 1.6, 'iron', .3, t=.4, both=True) for p, q in (((17.6, 24, z), (14, 45, z)), ((14, 45, z), (9.6, 64, z * .7 + 2)), ((9.6, 64, z * .7 + 2), (0, 65, z * .6 + 3)))]
    a.leaves('load', [-8, 32.6, -14], [7, 4, 6], 'moss', t=.3); a.leaves('load', [6, 32, 25], [8, 4, 7], 'moss')
    a.body('load', [(-13, 34, 22, 3, 3), (-14, 60, 20, 2.6, 2.6), (-12, 74, 12, 2.4, 2.4)], 'wood'); a.horn('load', [(-12, 74, 12), (-9, 81, 4), (-4, 82, -6), (0, 78, -12)], 2.4, 1.6, 'wood', t=.4)
    a.bar('lamp', (0, 78, -12), (0, 73, -12), 1, 1, 'iron'); a.box('lamp', [-3.6, 71.6, -15.6], [7.2, 1.8, 7.2], 'iron', t=.5); a.box('lamp', [-2.6, 65, -14.6], [5.2, 6.8, 5.2], 'soul'); [a.box('lamp', [x, 64.6, z], [1, 7.4, 1], 'iron') for x in (-3.3, 2.3) for z in (-15.3, -9.7)]; a.box('lamp', [-3.6, 63.6, -15.6], [7.2, 1.6, 7.2], 'iron')
    # ---- moves
    legs = ('leg_m{s}', 'leg_b{s}')
    def alive(w): return {('feeler_{s}', R): lambda t: (8 * S(w * t * 2), 0, 5 * S(w * t + 1)), ('jaw_{s}', R): lambda t: (0, 6 + 5 * S(w * t * 2 + 1), 0), ('lamp', R): lambda t: (7 * S(w * t + .7), 0, 6 * S(w * t)), ('coffin2', R): lambda t: (0, 0, 1.4 * S(w * t)), ('coffin3', R): lambda t: (0, 2.5 * S(w * t + .5), 2 * S(w * t - .4)), ('hat', R): lambda t: (2 * S(w * t), 0, 2 * S(w * t + 1))}
    w = TAU / 3.6; A = {}
    A['idle'] = clip(3.6, True, merge(alive(w), {('body', P): lambda t: (0, .8 * S(w * t), 0), ('head', R): lambda t: (4 * S(w * t), 7 * S(w * t + .6), 0), ('spade_{s}', R): lambda t: (4 * S(w * t), 0, 0)}), .15)
    def gait(pace, reach, lift):
        v = TAU / pace; ch = merge(alive(v), {('body', P): lambda t: (0, 1 * abs(S(v * t)), 0), ('body', R): lambda t: (0, 0, 2.4 * S(v * t)), ('head', R): lambda t: (2 * S(2 * v * t), 0, 0)})
        for s, m in (('l', 1), ('r', -1)):
            for n, ph in (('leg_m', 0), ('leg_b', math.pi), ('arm_', math.pi)):
                o = ph + (0 if m > 0 else math.pi); ch[n + s, R] = lambda t, o=o, m=m: (0, -m * reach * S(v * t + o), m * lift * max(0, C(v * t + o)))
        return ch
    A['walk'] = clip(1.1, True, gait(1.1, 18, 15), .07)
    act = lambda l, ch: clip(l, False, merge(alive(TAU / 2), ch), .05)
    A['swipe'] = act(1.3, {('arm_r', R): lambda t: (-20 * hump(t, 0, .45, .7), 60 * hump(t, 0, .45, .72) - 50 * hump(t, .5, .74, 1.3), 24 * hump(t, 0, .45, .9)), ('spade_r', R): lambda t: (-30 * hump(t, .1, .5, .9), 0, 0), ('body', R): lambda t: (0, 20 * hump(t, 0, .45, .72) - 22 * hump(t, .5, .74, 1.3), 0), ('head', R): lambda t: (0, -14 * hump(t, 0, .45, .72), 0)})      # lands at .7
    A['slam'] = act(1.9, {('body', R): lambda t: (-30 * hump(t, 0, .85, 1.06) + 10 * hump(t, .95, 1.1, 1.7), 0, 0), ('body', P): lambda t: (0, 11 * hump(t, 0, .85, 1.08) - 4 * hump(t, 1, 1.12, 1.7), 0), ('arm_{s}', R): lambda t: (-62 * hump(t, 0, .8, 1.06) + 8 * hump(t, 1, 1.1, 1.5), 0, 18 * hump(t, 0, .8, 1.06)), ('load', R): lambda t: (14 * hump(t, .3, .9, 1.1) - 12 * hump(t, 1, 1.14, 1.6), 0, 0), ('leg_b{s}', R): lambda t: (0, 0, 10 * hump(t, 0, .8, 1.1))})      # 1.05
    A['toss'] = act(1.7, {('body', R): lambda t: (16 * hump(t, 0, .6, .85) - 26 * hump(t, .7, .95, 1.5), 0, 0), ('coffin3', P): lambda t: (0, 60 * hump(t, .7, 1.1, 2.6), -50 * hump(t, .7, 1.1, 2.6)), ('coffin3', Z): lambda t: [1 - .999 * hump(t, .9, 1.02, 1e9) + .999 * hump(t, 1.4, 1.66, 1e9)] * 3, ('load', R): lambda t: (12 * hump(t, 0, .6, .85) - 20 * hump(t, .72, .95, 1.4), 0, 0)})      # .95
    dig = lambda t: min(1, hump(t, .2, 1.0, 1e9)); up = lambda t: 1 - min(1, hump(t, 0, .7, 1e9)); paddle = lambda t: 34 * S(t * 22)
    A['bury'] = act(1.2, {('root', P): lambda t: (0, -92 * dig(t), 0), ('body', R): lambda t: (26 * hump(t, 0, .5, 1.4), 0, 4 * S(t * 30)), ('arm_l', R): lambda t: (paddle(t), 0, 0), ('arm_r', R): lambda t: (-paddle(t), 0, 0)})
    A['rise'] = act(1.3, {('root', P): lambda t: (0, -92 * up(t), 0), ('body', R): lambda t: (-34 * hump(t, 0, .5, 1.1), 0, 3 * S(t * 30) * up(t)), ('arm_{s}', R): lambda t: (-70 * hump(t, .1, .55, 1.1), 0, 20 * hump(t, .1, .55, 1.1))})
    A['mourn'] = act(2.6, {('body', R): lambda t: (18 * hold(t, .2, .8, 1.8, 2.4), 0, 0), ('head', R): lambda t: (24 * hold(t, .2, .8, 1.8, 2.4), 0, 0), ('hat', P): lambda t: (0, 9 * hold(t, .4, .9, 1.8, 2.4), -7 * hold(t, .4, .9, 1.8, 2.4)), ('arm_r', R): lambda t: (-54 * hold(t, .3, .9, 1.8, 2.4), 34 * hold(t, .3, .9, 1.8, 2.4), 0), ('arm_l', R): lambda t: (-20 * abs(S(t * 8)) * hold(t, .6, .9, 1.8, 2.2), 0, 0)})      # digs a grave open
    A['arrive'] = act(2.4, {('root', P): lambda t: (0, -96 * (1 - min(1, hump(t, 0, 1.3, 1e9))), 0), ('body', R): lambda t: (-22 * hump(t, .2, .9, 1.6), 0, 3 * S(t * 26) * (1 - min(1, hump(t, .6, 1.3, 1e9)))), ('head', R): lambda t: (20 * hump(t, 1.4, 1.8, 2.4), 0, 0), ('hat', P): lambda t: (0, 8 * hump(t, 1.4, 1.8, 2.4), -5 * hump(t, 1.4, 1.8, 2.4))})
    d = lambda t: 1
    A['stunned'] = clip(2, True, merge(alive(TAU / 2), {('body', P): lambda t: (0, -9, 0), ('body', R): lambda t: (6, 0, 5 * S(math.pi * t)), ('head', R): lambda t: (16, 12 * S(math.pi * t), 9 * S(math.pi * t)), ('leg_m{s}', R): lambda t: (0, 0, 24), ('leg_b{s}', R): lambda t: (0, 0, 24), ('arm_{s}', R): lambda t: (8, 24, 14), ('hat', R): lambda t: (16, 0, 18 * S(math.pi * t))}), .1)
    f = lambda t: min(1, hump(t, .2, .9, 1e9)); c = lambda t: min(1, hump(t, .8, 1.5, 1e9))
    A['death'] = clip(3, False, {('body', R): lambda t: (0, 0, 180 * f(t)), ('body', P): lambda t: (0, 16 * hump(t, .1, .5, .9) + 6 * f(t), 0), ('load', P): lambda t: (0, 30 * hump(t, .1, .45, 1), 0), ('load', Z): lambda t: [1 - .999 * min(1, hump(t, .5, .8, 1e9))] * 3, ('hat', P): lambda t: (0, 26 * hump(t, .1, .5, 1.2), -24 * f(t)), ('leg_m{s}', R): lambda t: (0, 0, 20 * f(t) + 46 * c(t) + 6 * S(t * 18) * (1 - c(t))), ('leg_b{s}', R): lambda t: (0, 0, 20 * f(t) + 46 * c(t) + 6 * S(t * 18 + 1) * (1 - c(t))), ('arm_{s}', R): lambda t: (0, 0, 60 * c(t)), ('root', Z): lambda t: [max(.02, 1 - min(1, hump(t, 2.6, 3, 1e9)))] * 3}, .07)
    return a, A

def grave():
    """What the Pallbearer leaves of a wound: a mound with a crooked stone, lit from inside."""
    a = Sculpt({**BASE, 'soil': ('leaf', ramp('120c08 231810 38271a 503927 6c4f37 8a6a4c')), 'stone': ('plate', ramp('1e2024 34373c 50545a 70757a 92979a b8bcbc dcdedb')), 'soul': ('glow', ramp('0c6c74 1ca4a4 48d8cc 98f8e4 e0fff8')), 'wood': ('bark', ramp('1c0f0a 33190f 4e2817 6c3c22 8c5532 ae7448'))})
    a.bone('root'); a.bone('mound', 'root', (0, 0, 0)); a.bone('stone', 'mound', (0, 4, 8)); a.bone('hand', 'mound', (3, 4, -6))
    for w, h, l, y, r in ((18, 4, 30, 0, 4), (14, 4, 24, 2.6, -5), (9, 3, 17, 5.4, 7)): a.box('mound', [-w / 2, y, -l / 2], [w, h, l], 'soil', [0, r, 0], t=y * .15)
    for x, z, k in ((8, -9, 3.4), (-9, 3, 4), (7, 10, 3), (-7, -12, 3), (9.6, 2, 2.4)): a.box('mound', [x - k / 2, 0, z - k / 2], [k, k * .8, k], 'stone', [10, 30 * x, 12])
    tilt = [-9, 6, 7]; q = (0, 4, 10)
    for o, z, m, t in (([-7, 2, 9], [14, 17, 4], 'stone', 0), ([-5.4, 18, 9], [10.8, 3.4, 4], 'stone', .3), ([-3, 21, 9.2], [6, 1.8, 3.6], 'stone', .8), ([-8, 1, 8], [16, 4, 6], 'stone', -.4)): a.box('stone', o, z, m, tilt, q, t=t)
    a.box('stone', [-1, 9, 8.6], [2, 8, 1], 'soul', tilt, q); a.box('stone', [-3.4, 13, 8.6], [6.8, 2, 1], 'soul', tilt, q); a.leaves('stone', [3, 16.6, 8.4], [5, 4, 5.4], 'moss', tilt)
    a.box('mound', [-.6, 7.4, -8], [1.4, 1.4, 12], 'soul', [0, 20, 0]); a.box('mound', [-1, 7, -3], [7, 1.4, 1.4], 'soul', [0, 20, 0]); a.bar('mound', (-8, 3, -13), (-8, 15, -13), 1.4, 1.4, 'wood'); a.box('mound', [-9.8, 14, -15], [3.6, 4, 3.6], 'soul', t=.5)
    for i in range(4): a.horn('hand', [(3 + i * 1.5 - 2, 5, -6), (3 + i * 1.8 - 2.4, 10 - abs(i - 1), -6.6), (3 + i * 1.7 - 2.3, 12.6 - abs(i - 1) * 1.3, -8.6)], 1.3, .8, 'horn')
    b = lambda t: 1 + .03 * S(TAU * t / 1.2)
    return a, {'idle': clip(1.2, True, {('mound', Z): lambda t: (b(t), 1 + .07 * S(TAU * t / 1.2), b(t)), ('hand', R): lambda t: (14 * S(TAU * t / 1.2), 0, 10 * S(TAU * t / 1.2 + 1))}, .1),
               'arrive': clip(.6, False, {('root', P): lambda t: (0, -24 * (1 - min(1, hump(t, 0, .5, 1e9))), 0)}, .05), 'hurt': clip(.4, False, {('stone', R): lambda t: (0, 0, 9 * S(t * 40) * (1 - t / .4))}, .04)}

# ---------------------------------------------------------------- Copycat: a stone cat that does whatever you just did
GLYPHS = ('quick', 'heavy', 'guard', 'dodge')
def copycat():
    a = Sculpt({**BASE, 'stone': ('plate', ramp('2a2620 463f34 685e4c 8c7f66 afa083 cfc2a2 ece2c6')), 'old': ('bark', ramp('211e1a 3a352d 585043 7a705c 9c9078 bcb096')), 'gold': GOLD, 'blue': ('plate', ramp('0a1634 142a5c 204588 3466b4 5c90d4 98c0ec')), 'dark': ('plate', ramp('0c0a0a 1a1614 2c2622 433a33 5f5348')),
                'rune': ('glow', ramp('7c3c04 c47410 f4b02c ffdc70 fff6cc')), 'glass': ('glow', ramp('4c8ca4 7cc0cc b4e6e4 e0fcf4 ffffff')), 'tooth': ('horn', IVORY), 'eye': ('eye', ramp('1c0c02 8c4a06 f4a81c ffe068 fffad0'))})
    a.bone('root'); a.bone('body', 'root', (0, 28, 2)); a.bone('chest', 'body', (0, 30, -8)); a.bone('head', 'chest', (0, 40, -18)); a.bone('jaw', 'head', (0, 36, -25)); a.bone('ear_{s}', 'head', (6, 48, -21)); a.bone('tail1', 'body', (0, 32, 22)); a.bone('tail2', 'tail1', (0, 34, 36)); a.bone('tail3', 'tail2', (0, 48, 44)); a.bone('mirror', 'tail3', (0, 60, 40))
    # Blocks of worn sandstone, cut to fit, with gold in the joints.
    a.body('body', [(0, 28, 24, 15, 17), (0, 28.6, 14, 19, 20), (0, 28, 2, 18, 18)], 'stone'); a.body('chest', [(0, 28.6, 2, 19, 19), (0, 30, -8, 23, 24), (0, 31, -15, 19, 20)], 'stone', t=.1)
    for z, w, y in ((20, 16, 37.4), (12, 18, 39), (4, 17, 38)): a.box('body', [-w / 2, y - 1.4, z - 3.6], [w, 2.6, 7], 'old', t=.6)
    for z, w, h, b in ((8.4, 20.6, 21, 'body'), (-2.2, 21.4, 21.6, 'chest')): a.box(b, [-w / 2, 28.6 - h / 2, z], [w, h, 1.6], 'gold', t=-.2)
    a.box('chest', [-10, 40.6, -14], [20, 2.6, 13], 'stone', [5, 0, 0], t=.9); a.leaves('chest', [3, 42, -9], [8, 3, 8], 'moss'); a.leaves('body', [-10.6, 36.4, 10], [7, 4, 9], 'moss', t=.3); a.fringe('body', 9.6, 38, 10, 19, 9, 'moss', 6)
    for i, (x, y, z) in enumerate(((9.7, 30, 14), (9.9, 25, 17), (9.6, 33, 19))): a.box('body', [x - .4, y, z], [.9, 1.4, 5], 'rune', [30 * i, 0, 0], both=True)
    # A collar of lapis and gold.
    for i, (w, y, z, m) in enumerate(((21, 33, -18.6, 'gold'), (19, 30.4, -19, 'blue'), (16.4, 28, -19, 'gold'), (13, 25.6, -18.6, 'blue'), (9, 23.4, -18, 'gold'))): a.box('chest', [-w / 2, y, z + i * .2], [w, 2.8, 5], m, [-14, 0, 0], t=.3)
    a.box('chest', [-3, 24, -20.4], [6, 7, 2], 'gold', [-14, 0, 0]); a.box('chest', [-1.8, 25.4, -21.2], [3.6, 4.4, 1.4], 'rune', [-14, 0, 0])
    # Head: a cat's wedge under a striped headcloth, with a smile carved a little too wide.
    a.body('head', [(0, 42, -15, 15, 15), (0, 42.4, -23, 17, 15.4), (0, 41, -28, 13, 12)], 'stone', t=.3); a.body('head', [(0, 39, -27, 10.6, 8), (0, 38.4, -32.6, 9, 6.6)], 'stone', t=.5); a.box('head', [-2, 40.4, -34.4], [4, 2.8, 2], 'dark'); a.bar('head', (0, 41, -33.2), (0, 48, -27.6), 3, 2.6, 'stone', t=1.2)
    for m in (1, -1):
        for i, (x, y, z, r) in enumerate(((1.7, 35.8, -36.4, 6), (4.6, 36.6, -35.4, 22), (7.4, 38.8, -32, 40), (9.6, 41.8, -28, 54))): a.box('head', [x * m - 2, y, z], [4, 2.8, 3], 'dark', [0, -30 * m * (i > 0), r * m]); [a.box('head', [x * m - 1.7 + k * 1.8, y + .7, z - .4], [1.5, 1.5, 2], 'tooth', [0, -30 * m * (i > 0), r * m], (x * m, y + 1.4, z + 1.5)) for k in (0, 1)]
    a.box('head', [2.4, 42.6, -30], [5.2, 4, 3], 'dark', [0, -18, 14], both=True); a.box('head', [2.9, 43, -30.8], [4.2, 3, 2], 'eye', [0, -18, 14], both=True); a.box('head', [2, 46.4, -31], [7, 1.8, 4], 'stone', [8, -18, 18], both=True, t=1.3); [a.horn('head', [(5, 39 - i, -31.6), (13, 40 - i * 2.6, -33), (18, 39.4 - i * 4, -31)], .9, .6, 'gold', both=True) for i in range(3)]
    for i, (w, y, z, l) in enumerate(((16, 49, -27, 12), (18, 47.4, -25, 13), (19.4, 45, -22, 12))): a.box('head', [-w / 2, y, z], [w, 2.4, l], 'blue' if i % 2 else 'gold', t=.4)
    for i in range(7): a.box('head', [7.6 + min(i, 4) * .5, 45 - i * 3.3, -21.6], [3.4, 3.4, 10 - i * .5], 'gold' if i % 2 else 'blue', [0, 0, 5], both=True, t=.2)
    a.horn('head', [(0, 50, -27), (0, 55, -30), (0, 58, -28), (0, 60, -31)], 2.4, 1.6, 'gold'); a.box('head', [-.9, 59, -33], [1.8, 1.8, 2.4], 'rune')
    e = [-6, 0, -14]; q = (6, 49, -21)
    for o, z, m, t in (([2, 48.6, -22.6], [11, 6, 4], 'stone', .2), ([3.4, 54, -22.6], [8.2, 4.6, 3.6], 'stone', .5), ([5, 58, -22.4], [5, 4, 3.2], 'old', .7), ([4.2, 50, -23.4], [6.6, 7.4, 1.2], 'dark', 0), ([11.4, 51, -23], [2.4, 2.8, 4.6], 'gold', 0)): a.box('ear_{s}', o, z, m, e, q, t=t)
    a.body('jaw', [(0, 35.6, -24, 10, 4), (0, 35, -31.6, 7.4, 3)], 'stone', t=-.2); a.box('jaw', [-3, 36.4, -31.6], [6, 1, 7], 'dark'); [a.horn('jaw', [(2.6, 36, -31.4), (2.6, 39, -31.8)], 1.2, .7, 'tooth', both=True)]; a.box('jaw', [-1.6, 27.4, -29.4], [3.2, 8, 3.2], 'gold', [-8, 0, 0], t=.2)
    # Square stone legs on broad paws.
    for n, hip, knee, ank, w, par in (('leg_f{s}', (7.6, 29, -10), (8.4, 15, -10), (8.6, 4, -12), 9, 'chest'), ('leg_b{s}', (7, 28, 18), (8.2, 15, 14), (8.2, 4, 20), 10, 'body')):
        a.bone(n, par, hip); a.bone(n + '_low', n, knee); a.bone(n + '_paw', n + '_low', ank); a.leg(n, (hip[0], hip[1] + 2, hip[2]), knee, w, w + 2.6, 'stone'); a.leg(n + '_low', (knee[0], knee[1] + 1, knee[2]), ank, w - 2, w - 1.4, 'stone', t=-.1); a.box(n + '_low', [knee[0] - w * .5, knee[1] - 5, knee[2] - w * .5], [w, 2.2, w], 'gold', t=.2); a.box(n + '_low', [knee[0] - w * .47, knee[1] - 8, knee[2] - w * .47], [w * .94, 2.2, w * .94], 'blue')
        x, _, z = ank; a.box(n + '_paw', [x - 5.6, 0, z - 8], [11.2, 5, 13], 'stone', t=.2); a.box(n + '_paw', [x - 4.6, 4, z - 5], [9.2, 2.6, 9], 'stone', t=.7)
        for i in range(4): a.box(n + '_paw', [x - 5.7 + i * 2.9, .2, z - 10], [2.6, 4, 3.4], 'stone', t=.6); a.horn(n + '_paw', arc((x - 4.4 + i * 2.9, 2, z - 10), (0, .1, -1), (0, -.8, -.6), 2, 1.4), 1.3, .7, 'gold')
    # The tail carries a polished bronze mirror.
    a.body('tail1', [(0, 32, 22, 6, 6), (0, 34, 36, 5, 5)], 'stone'); a.body('tail2', [(0, 34, 35, 5, 5), (0, 48, 44, 4.4, 4.4)], 'stone'); a.body('tail3', [(0, 47, 43.6, 4.2, 4.2), (0, 59, 41, 3.6, 3.6)], 'stone'); [a.box('tail2', [-3.2, 36 + i * 5, 34.6 + i * 3.2], [6.4, 1.8, 6], 'gold' if i % 2 else 'blue', [-32, 0, 0]) for i in range(3)]
    for r, d, m, t in ((11, 2.4, 'gold', 0), (9, 3, 'dark', 0), (8, 3.6, 'glass', 0)):
        for k in range(3): a.box('mirror', [-r, 70 - r * .42, 40 - d / 2], [2 * r, r * .84, d], m, [0, 0, 60 * k], (0, 70, 40), t=t + .2 * (k == 0))
    a.horn('mirror', [(9, 76, 40), (14, 80, 40), (13, 86, 40)], 2.4, 1, 'gold', both=True); a.box('mirror', [-2.4, 57, 38], [4.8, 4, 4], 'gold')
    # Three stones over its head show what it has learned. The game shows one sign on each.
    for i in range(3):
        x, y, z = (i - 1) * 15, 72 - abs(i - 1) * 3, -16; g = f'glyph{i}'; a.bone(g, 'root', (x, y, z)); a.box(g, [x - 5.6, y - 5.6, z], [11.2, 11.2, 2.4], 'old', t=-.6); a.box(g, [x - 4.8, y - 6.4, z + .2], [9.6, 12.8, 2], 'stone', t=-.4)
        for k in GLYPHS: a.bone(f'{g}_{k}', g, (x, y, z))
        b = f'{g}_quick'; a.box(b, [x - .9, y - 2, z - .8], [1.8, 7, 1], 'rune', [0, 0, 40], (x, y, z)); a.box(b, [x - 2.6, y - 2.6, z - .8], [5.2, 1.4, 1], 'rune', [0, 0, 40], (x, y, z)); a.box(b, [x - .7, y - 5, z - .8], [1.4, 2.6, 1], 'rune', [0, 0, 40], (x, y, z))
        b = f'{g}_heavy'; a.box(b, [x - 3.8, y + .6, z - .8], [7.6, 4, 1], 'rune', [0, 0, 20], (x, y, z)); a.box(b, [x - .8, y - 5, z - .8], [1.6, 6, 1], 'rune', [0, 0, 20], (x, y, z))
        b = f'{g}_guard'; a.box(b, [x - 3.8, y - .6, z - .8], [7.6, 4.6, 1], 'rune'); a.box(b, [x - 2.6, y - 3, z - .8], [5.2, 2.6, 1], 'rune'); a.box(b, [x - 1.2, y - 4.6, z - .8], [2.4, 1.8, 1], 'rune')
        b = f'{g}_dodge'; [a.box(b, [x - 4 + 3.4 * j, y - .7, z - .8], [4.4, 1.5, 1], 'rune', [0, 0, 45 * m], (x - .2 + 3.4 * j, y, z)) for j in (0, 1) for m in (1, -1)]
    tail = ('tail1', 'tail2', 'tail3')
    def alive(w, k=1): return merge({(b, R): (lambda i: lambda t: (3 * S(w * t - i), k * 11 * S(w * t - i * .8), 0))(i) for i, b in enumerate(tail)}, {(f'glyph{i}', P): (lambda i: lambda t: (0, 1.4 * S(TAU / 2 * t + i), 0))(i) for i in range(3)})
    w = TAU / 4; A = {}
    A['idle'] = clip(4, True, merge(alive(w), {('chest', R): lambda t: (1.2 * S(w * t), 0, 0), ('head', R): lambda t: (2 * S(w * t), 9 * S(w * t + .6), 5 * S(w * t)), ('ear_l', R): lambda t: (0, 0, -16 * hump(t, 2, 2.15, 2.4)), ('ear_r', R): lambda t: (0, 0, 16 * hump(t, 2.5, 2.65, 2.9)), ('jaw', R): lambda t: (3 + 2 * S(w * t), 0, 0)}), .1)
    def gait(pace, stride, lift):
        v = TAU / pace; ch = merge(alive(v, .7), {('body', P): lambda t: (0, .7 * S(2 * v * t), 0), ('chest', R): lambda t: (1.5 * S(2 * v * t), 3 * S(v * t), 0), ('head', R): lambda t: (4 - 2 * S(2 * v * t), -3 * S(v * t), 0)})
        for n, ph in (('leg_fl', 0), ('leg_br', .1), ('leg_fr', .5), ('leg_bl', .6)): o = ph * TAU; ch[n, R] = lambda t, o=o: (stride * S(v * t + o), 0, 0); ch[n + '_low', R] = lambda t, o=o: (lift * max(0, -C(v * t + o)), 0, 0); ch[n + '_paw', R] = lambda t, o=o: (-stride * .5 * S(v * t + o), 0, 0)
        return ch
    A['walk'] = clip(1, True, gait(1, 24, 30), .05); act = lambda l, ch: clip(l, False, merge(alive(TAU / 2), ch), .05)
    A['quick'] = act(.7, {('leg_fr', R): lambda t: (-95 * hump(t, 0, .24, .5) + 24 * hump(t, .3, .42, .7), 0, 26 * hump(t, 0, .22, .34) - 30 * hump(t, .24, .4, .7)), ('leg_fr_low', R): lambda t: (40 * hump(t, 0, .18, .32), 0, 0), ('chest', R): lambda t: (-8 * hump(t, 0, .2, .4), -12 * hump(t, 0, .2, .34) + 16 * hump(t, .26, .4, .7), 0), ('head', R): lambda t: (6 * hump(t, 0, .3, .7), 0, 0)})     # .35
    A['heavy'] = act(1.8, {('body', R): lambda t: (-34 * hump(t, 0, .9, 1.16) + 7 * hump(t, 1.06, 1.2, 1.7), 0, 0), ('body', P): lambda t: (0, 7 * hump(t, 0, .9, 1.16) - 4 * hump(t, 1.08, 1.2, 1.7), 0), ('leg_f{s}', R): lambda t: (-88 * hump(t, 0, .85, 1.14), 0, 8 * hump(t, 0, .85, 1.1)), ('leg_f{s}_low', R): lambda t: (50 * hump(t, 0, .6, 1.04), 0, 0), ('leg_b{s}', R): lambda t: (32 * hump(t, 0, .9, 1.16), 0, 0), ('jaw', R): lambda t: (26 * hump(t, .4, 1, 1.4), 0, 0), ('ear_{s}', R): lambda t: (-30 * hump(t, 0, .8, 1.3), 0, 0)})     # 1.15
    g = lambda t: hold(t, 0, .3, 2, 2.3)
    A['guard'] = act(2.3, {('mirror', P): lambda t: (0, -50 * g(t), -84 * g(t)), ('mirror', Z): lambda t: [1 + .7 * g(t)] * 3, ('mirror', R): lambda t: (0, 720 * g(t) ** .5, 0), ('tail3', R): lambda t: (-20 * g(t), 0, 0), ('body', P): lambda t: (0, -3 * g(t), 3 * g(t)), ('leg_f{s}', R): lambda t: (-26 * g(t), 0, 0), ('leg_f{s}_low', R): lambda t: (34 * g(t), 0, 0), ('leg_b{s}', R): lambda t: (-20 * g(t), 0, 0), ('leg_b{s}_low', R): lambda t: (30 * g(t), 0, 0), ('head', R): lambda t: (12 * g(t), 0, 0)})
    A['dodge'] = act(.8, {('body', P): lambda t: (0, -6 * hump(t, 0, .12, .24) + 15 * hump(t, .14, .38, .68), 0), ('body', R): lambda t: (-14 * hump(t, .1, .28, .46) + 14 * hump(t, .36, .56, .8), 0, 0), ('leg_f{s}', R): lambda t: (-60 * hump(t, .1, .34, .7), 0, 0), ('leg_b{s}', R): lambda t: (54 * hump(t, .12, .32, .6), 0, 0), ('leg_b{s}_low', R): lambda t: (20 * hump(t, .1, .3, .6), 0, 0)})
    A['laugh'] = act(1.8, {('head', R): lambda t: (-20 * hold(t, 0, .3, 1.4, 1.8) + 7 * S(t * 26) * hold(t, .2, .4, 1.4, 1.7), 0, 12 * S(t * 5)), ('jaw', R): lambda t: (22 * hold(t, 0, .3, 1.4, 1.8) + 10 * S(t * 26) * hold(t, .2, .4, 1.4, 1.7), 0, 0), ('chest', P): lambda t: (0, .8 * S(t * 26) * hold(t, .2, .4, 1.4, 1.7), 0)})
    sit = {('body', R): lambda t: (-24, 0, 0), ('body', P): lambda t: (0, -6, 2), ('leg_b{s}', R): lambda t: (-50, 0, 0), ('leg_b{s}_low', R): lambda t: (70, 0, 0), ('leg_b{s}_paw', R): lambda t: (4, 0, 0), ('leg_f{s}', R): lambda t: (24, 0, 0), ('head', R): lambda t: (24, 0, 0)}
    A['statue'] = clip(2, True, {k: v for k, v in sit.items()} | {(f'glyph{i}', Z): lambda t: [.001] * 3 for i in range(3)}, .5)
    u = lambda t: 1 - min(1, hump(t, .7, 1.5, 1e9))
    A['arrive'] = clip(2, False, merge({k: (lambda f: lambda t: tuple(v * u(t) for v in f(t)))(f) for k, f in sit.items()}, {('body', R): lambda t: (-24 * u(t), 0, 2.4 * S(t * 40) * hump(t, .1, .5, 1.1)), ('head', R): lambda t: (24 * u(t) - 20 * hump(t, 1.2, 1.5, 2), 0, 10 * S(t * 20) * hump(t, .9, 1.3, 1.8)), ('jaw', R): lambda t: (30 * hump(t, 1.2, 1.5, 2), 0, 0)}, {(f'glyph{i}', Z): (lambda i: lambda t: [max(.001, min(1, hump(t, 1.2 + i * .2, 1.5 + i * .2, 1e9)))] * 3)(i) for i in range(3)}), .05)
    A['stunned'] = clip(2, True, merge(alive(TAU / 2), {('body', P): lambda t: (0, -12, 0), ('leg_f{s}', R): lambda t: (-62, 0, 16), ('leg_f{s}_low', R): lambda t: (14, 0, 0), ('leg_b{s}', R): lambda t: (-50, 0, 16), ('leg_b{s}_low', R): lambda t: (76, 0, 0), ('head', R): lambda t: (20, 16 * S(math.pi * t), 14 * S(math.pi * t + 1)), ('jaw', R): lambda t: (16, 0, 0), ('ear_{s}', R): lambda t: (0, 0, 30)}, {(f'glyph{i}', R): lambda t: (0, 180 * t, 0) for i in range(3)}), .1)
    f = lambda t, a0: min(1, hump(t, a0, a0 + .5, 1e9)); D = {}
    for i, (b, dx, dy, r) in enumerate((('head', 9, -34, 70), ('tail1', -6, -26, 50), ('leg_fl', 6, 0, 46), ('leg_fr', -6, 0, 40), ('leg_bl', 5, 0, -40), ('leg_br', -5, 0, -46), ('mirror', 16, -52, 80))):
        D[b, R] = (lambda a0, r: lambda t: (r * f(t, a0), 0, r * .5 * f(t, a0)))(.3 + i * .12, r); D[b, P] = (lambda a0, x, y: lambda t: (x * f(t, a0), y * f(t, a0) ** 2, 0))(.3 + i * .12, dx, dy if 'leg' not in b else 0)
    A['death'] = clip(3, False, merge(D, {('body', P): lambda t: (0, -18 * f(t, .9), 0), ('body', R): lambda t: (0, 0, 3 * S(t * 40) * hump(t, 0, .5, 1) + 10 * f(t, .9), 0)[:2] + (3 * S(t * 40) * hump(t, 0, .5, 1) + 10 * f(t, .9),), ('root', Z): lambda t: [max(.02, 1 - min(1, hump(t, 2.5, 3, 1e9)))] * 3}, {(f'glyph{i}', P): (lambda i: lambda t: (0, -66 * f(t, i * .15) ** 2, 0))(i) for i in range(3)}), .07)
    return a, A

# ---------------------------------------------------------------- Deadbolt: a pangolin that is also a safe
def deadbolt():
    a = Sculpt({**BASE, 'brass': ('plate', ramp('2c1a08 54340f 86581a b8842c dcae4c f4d482 fff2c0')), 'iron': IRON, 'steel': ('plate', ramp('20242c 383f4a 566070 7c8898 a6b0bc ccd4da f0f4f6')), 'hide': ('fur', ramp('2a1c18 46322a 684c40 8c6c5a b09078 d2b69a')), 'dark': ('plate', ramp('08080a 121216 1e1e24 2e2e36 44444e')), 'red': ('plate', ramp('3a0c0c 681616 9a2622 c84838 ec8060')),
                'key': ('plate', ramp('5c3408 94600e cc9220 f0c03c fce480 fffac8')), 'glow': ('glow', ramp('a03c04 e07010 ffac30 ffdc78 fff8d0')), 'eye': ('eye', ramp('100804 503010 c88c28 ffd460 fff4c0'))})
    a.bone('root'); a.bone('body', 'root', (0, 20, 2)); a.bone('neck', 'body', (0, 20, -18)); a.bone('head', 'neck', (0, 19, -28)); a.bone('tongue', 'head', (0, 15.6, -44)); a.bone('tail1', 'body', (0, 18, 22)); a.bone('tail2', 'tail1', (0, 14, 36)); a.bone('tail3', 'tail2', (0, 11, 50)); a.bone('weight', 'tail3', (0, 11, 62)); a.bone('dial', 'body', (0, 36, 2)); a.bone('ball', 'root', (0, 21, 0))
    def scale(b, x, y, z, w, l, rot, m, t):
        """One big overlapping plate with a raised middle and a rivet."""
        q = (x, y, z); a.box(b, [x - w / 2, y - 1, z], [w, 2, l], m, rot, q, t=t); a.box(b, [x - w * .3, y - .2, z + .8], [w * .6, 1.8, l - 1], m, rot, q, t=t + .8); a.box(b, [x - .9, y + 1, z + l - 3.4], [1.8, 1.2, 1.8], 'iron', rot, q, t=1)
    # The body under it, then seven rows of plates like the roof of a bank.
    a.body('body', [(0, 18, 24, 17, 15), (0, 20, 12, 25, 23), (0, 20.6, 0, 27, 25), (0, 20, -12, 23, 22), (0, 19.6, -19, 16, 16)], 'hide', t=-.5)
    rows = ((-22, 22, 30, 9), (-15, 27, 33, 10), (-7, 29.6, 34, 10), (1, 30, 33.8, 10), (8, 29, 32.4, 10), (15, 26, 29, 10), (21, 21, 25, 9))
    for i, (z, w, h, l) in enumerate(rows):
        r0 = w / 2; cy = h - r0
        for k, g in enumerate((0, 30, 60, 90) if i % 2 == 0 else (15, 45, 75, 100)):
            q = math.radians(g); x, y = S(q) * r0, cy + C(q) * r0
            for m in ((1,) if g == 0 else (1, -1)): scale('body', x * m, y, z, w * .32, l, [9, 0, g * m], 'brass' if (i + k) % 3 else 'steel', .5 - g / 80)
    # Dial and spokes of a vault door on its back.
    for k in range(4): a.box('dial', [-8, 34.6, 2 - 3.3], [16, 2.4, 6.6], 'steel', [0, 45 * k, 0], (0, 35, 2), t=.2 * (k % 2)); a.box('dial', [-10.5, 37, .9], [21, 1.6, 2.2], 'key', [0, 45 * k, 0], (0, 35, 2))
    a.box('dial', [-2.6, 36.6, -.6], [5.2, 4, 5.2], 'red', [0, 45, 0]); [a.box('dial', [10 * C(k * TAU / 8) - 1.5, 36.4, 2 + 10 * S(k * TAU / 8) - 1.5], [3, 3, 3], 'red', [0, 45 * k, 0]) for k in range(8)]
    # Neck, and a narrow head with a keyhole between the eyes.
    a.body('neck', [(0, 20, -17, 15, 15), (0, 19.4, -28, 11.6, 11.6)], 'hide', t=-.3)
    for i, (z, w, y) in enumerate(((-28, 13, 25.4), (-22, 15, 27))): [scale('neck', x * m, y - abs(g) * .09, z, w * .46, 8, [7, 0, g * m], 'brass' if i else 'steel', .5 - g / 90) for x, g in ((0, 0), (w * .4, 42), (w * .5, 80)) for m in ((1,) if g == 0 else (1, -1))]
    a.body('head', [(0, 19, -27, 11, 11), (0, 18.4, -33, 10, 9.6), (0, 16.6, -40, 6.6, 6.4), (0, 15.6, -46, 4.6, 4.4)], 'hide', t=.3); a.box('head', [-2, 14.6, -48], [4, 3, 2], 'nose')
    for i, (z, w, y, l) in enumerate(((-41, 6.4, 20, 7), (-36, 8.6, 22.4, 8), (-31, 10.6, 24.4, 8))): a.box('head', [-w / 2, y - 1, z], [w, 2, l], 'brass', [22 - i * 7, 0, 0], t=.6); [a.box('head', [w * .36, y - 3.4, z + .6], [w * .4, 2, l - .6], 'steel', [20 - i * 6, 0, 48], both=True, t=.2)]
    a.box('head', [-1.5, 21.8, -37.4], [3, 3, 2.4], 'dark', [-44, 0, 0]); a.box('head', [-.8, 19.6, -38.6], [1.6, 3, 2.4], 'dark', [-44, 0, 0]); eyes(a, 'head', 4.9, 18.8, -35.6, 2.2, socket='dark', yaw=-22); a.box('head', [5, 20.6, -31], [3, 5, 2], 'hide', [0, -30, -20], both=True)
    # Its tongue is a key.
    a.bar('tongue', (0, 15, -41), (0, 15, -62), 1.9, 1.9, 'key', .2); a.bar('tongue', (0, 15, -45), (0, 15, -47), 3.2, 3.2, 'key'); [a.box('tongue', [-.7, 10.6 + (i % 2), z], [1.4, 4.6 - (i % 2), 2.2], 'key', t=.5) for i, z in enumerate((-61.6, -58.4, -55))]
    # Four stout legs; the front claws are long hooks.
    for n, hip, knee, ank, w, cl in (('leg_f{s}', (9, 18, -13), (12, 9, -14), (12.4, 3, -16), 8.4, 6.4), ('leg_b{s}', (9, 17, 14), (12, 9, 12), (12, 3, 14), 9.6, 2.8)):
        a.bone(n, 'body', hip); a.bone(n + '_low', n, knee); a.leg(n, hip, knee, w, w + 1.4, 'hide'); a.leg(n + '_low', (knee[0], knee[1] + 1, knee[2]), (ank[0], 1.6, ank[2]), w * .84, w * .9, 'hide', t=-.3)
        x, _, z = ank; [a.box(n, [x + 1.2 - j * .8, 11 + j * 4, z - 3 + j * .6], [2.2, 6, 7.4], 'brass' if j else 'steel', [0, 0, -12], t=.4) for j in (0, 1)]; a.box(n + '_low', [x - 4.6, 0, z - 4], [9.2, 3.4, 9], 'hide', t=-.2); a.box(n + '_low', [x - 4.4, 3.4, z - 4.4], [8.8, 4.4, 2], 'steel', [-10, 0, 0], t=.3)
        for i in range(3): a.horn(n + '_low', arc((x - 3 + i * 3, 2.4, z - 3.6), (0, .3, -1), (0, -.7, -.7), 4, cl / 3.4), 2.4, .9, 'steel', t=.3)
    # Tail: plated to the end, where it drags a padlock the size of an anvil.
    for b, p, q, w0, w1 in (('tail1', (0, 18, 21), (0, 14, 36), 17, 13), ('tail2', (0, 14, 35), (0, 11, 50), 13, 9), ('tail3', (0, 11, 49), (0, 11, 62), 9, 5)):
        a.body(b, [(*p, w0, w0 * .8), (*q, w1, w1 * .8)], 'hide', t=-.4); up = math.degrees(math.atan2(p[1] - q[1], q[2] - p[2]))
        for k in range(2):
            x, y, z = lerp(p, q, k / 2); w = w0 + (w1 - w0) * k / 2; [scale(b, sx * w * .5 * m, y + w * (.42 if g == 0 else .22 if g < 60 else -.06), z, w * .5, 9, [up + 5, 0, g * m], 'brass' if (k + (g > 0)) % 2 else 'steel', .5 - g / 90) for sx, g in ((0, 0), (.8, 44), (1.02, 82)) for m in ((1,) if g == 0 else (1, -1))]
    def padlock(b, c, k, turn=(0, 0, 0)):
        """A padlock whose middle is at c; k = size."""
        x, y, z = c; bx = lambda o, s, m, t=0: a.box(b, [c[i] + o[i] * k for i in range(3)], [v * k for v in s], m, turn, c, t=t)
        bx((-5, -6, -2.6), (10, 9, 5.2), 'key'); bx((-5.6, -6.6, -2), (11.2, 2, 4), 'iron', .4); bx((-5.6, 1.6, -2), (11.2, 2, 4), 'iron', .6); bx((-1.5, -2.2, -3.1), (3, 3, 1), 'dark'); bx((-.8, -4.4, -3.1), (1.6, 3, 1), 'dark'); bx((-.5, -3.4, -3.4), (1, 3, 1), 'glow')
        bx((-4, 3, -1.1), (2.2, 5, 2.2), 'steel', .3); bx((1.8, 3, -1.1), (2.2, 5, 2.2), 'steel', .3); bx((-3.4, 7, -1.1), (6.8, 2.2, 2.2), 'steel', .9)
    padlock('weight', (0, 9, 69), 1.5, (0, 0, 0)); a.bar('weight', (0, 17, 69), (0, 12, 61), 2, 2, 'iron', .4)
    for i, (x, y, z) in enumerate(((15.6, 20, -11), (-15.6, 20, -11), (15.6, 20, 11), (-15.6, 20, 11))): b = f'lock{i}'; a.bone(b, 'body', (x, y + 8, z)); padlock(b, (x * 1.05, y, z), .95, (0, -90 if x > 0 else 90, 0))
    for z in (-11, 11): [a.box('body', [x0, y, z - 1.4], [3, 3, 2.8], 'iron', [0, 0, 30 * m], t=.6) for m in (1, -1) for x0, y in ((15 * m - 1.5, 27), (11.6 * m - 1.5, 31.6), (6 * m - 1.5, 34.4))]; a.box('body', [-4.6, 34, z - 1.4], [9.2, 2.6, 2.8], 'iron', t=.6)
    # Rolled up: nothing but plates.
    for k in range(4): a.box('ball', [-9, 21 - 17, -7], [18, 34, 14], 'hide', [45 * k, 0, 0], (0, 21, 0), t=-1)
    for i in range(10):
        g = i * 36
        for x, w, rr, m in ((0, 13, 18, 'brass'), (10, 9, 15.6, 'steel'), (-10, 9, 15.6, 'steel')): a.box('ball', [x - w / 2, 21 + rr - 1.4, -6.4], [w, 2.8, 12.8], m if i % 3 else 'brass', [g, 0, 0], (0, 21, 0), t=.3); a.box('ball', [x - 1.4, 21 + rr + .8, -1.4], [2.8, 1.6, 2.8], 'iron', [g, 0, 0], (0, 21, 0), t=.8)
    a.box('ball', [-15.4, 11, -10], [30.8, 20, 20], 'steel', [0, 0, 0], (0, 21, 0), t=-.5); a.box('ball', [-16.2, 15, -6], [32.4, 12, 12], 'key', [0, 0, 0], (0, 21, 0))
    # ---- moves
    HIDE = {('ball', Z): lambda t: [.001] * 3}; tails = ('tail1', 'tail2', 'tail3'); A = {}; away = lambda f: {(b, Z): (lambda t: [max(.001, 1 - f(t))] * 3) for b in ('body',)}
    def alive(w, k=1): return merge(HIDE, {(b, R): (lambda i: lambda t: (0, k * 7 * S(w * t - i * .8), 0))(i) for i, b in enumerate(tails)}, {(f'lock{i}', R): (lambda i: lambda t: (0, 0, 4 * S(w * t + i)))(i) for i in range(4)}, {('tongue', Z): lambda t: (1, 1, .35 + .15 * S(2 * w * t)), ('weight', R): lambda t: (0, 0, 3 * S(w * t))})
    w = TAU / 3.4
    A['idle'] = clip(3.4, True, merge(alive(w), {('body', P): lambda t: (0, .5 * S(w * t), 0), ('neck', R): lambda t: (3 * S(w * t), 10 * S(w * t + .5), 0), ('head', R): lambda t: (5 * S(2 * w * t), 0, 0), ('dial', R): lambda t: (0, 20 * S(w * t), 0)}), .12)
    v = TAU / 1.1; W = merge(alive(v, 1.2), {('body', R): lambda t: (0, 0, 3 * S(v * t)), ('body', P): lambda t: (0, .8 * abs(S(v * t)), 0), ('neck', R): lambda t: (4, 5 * S(v * t), 0)})
    for n, ph in (('leg_fl', 0), ('leg_br', .1), ('leg_fr', .5), ('leg_bl', .6)): o = ph * TAU; W[n, R] = lambda t, o=o: (24 * S(v * t + o), 0, 0); W[n + '_low', R] = lambda t, o=o: (30 * max(0, -C(v * t + o)), 0, 0)
    A['walk'] = clip(1.1, True, W, .06); act = lambda l, ch: clip(l, False, merge(alive(TAU / 2), ch), .05)
    A['key'] = act(1.3, {('neck', R): lambda t: (-22 * hump(t, 0, .5, .72) + 10 * hump(t, .56, .72, 1.2), 0, 0), ('body', P): lambda t: (0, 0, 5 * hump(t, 0, .5, .7) - 7 * hump(t, .56, .7, 1.2)), ('tongue', Z): lambda t: (1, 1, .4 + 1.9 * hump(t, .54, .7, 1.1)), ('tongue', R): lambda t: (0, 0, 90 * hump(t, .7, .9, 1.25)), ('dial', R): lambda t: (0, 180 * min(1, hump(t, .6, .95, 1e9)), 0)})     # .7
    A['tail'] = act(1.6, {('body', R): lambda t: (0, -26 * hump(t, 0, .6, .86) + 64 * hump(t, .74, 1, 1.55), 0), ('tail1', R): lambda t: (10 * hump(t, 0, .7, 1.3), -40 * hump(t, 0, .6, .84) + 56 * hump(t, .74, 1, 1.5), 0), ('tail2', R): lambda t: (8 * hump(t, 0, .7, 1.2), -26 * hump(t, 0, .6, .86) + 40 * hump(t, .78, 1.04, 1.5), 0), ('tail3', R): lambda t: (0, -20 * hump(t, 0, .6, .88) + 30 * hump(t, .8, 1.06, 1.5), 0)})     # .95
    A['hammer'] = act(1.9, {('body', R): lambda t: (20 * hump(t, 0, .9, 1.2), 0, 0), ('tail1', R): lambda t: (50 * hump(t, 0, .9, 1.18) - 6 * hump(t, 1.1, 1.24, 1.7), 0, 0), ('tail2', R): lambda t: (52 * hump(t, .1, .95, 1.2), 0, 0), ('tail3', R): lambda t: (44 * hump(t, .1, 1, 1.22), 0, 0), ('weight', R): lambda t: (30 * hump(t, .2, 1, 1.22), 0, 0)})     # 1.2, over its own head
    f = lambda t: min(1, hump(t, .1, .45, 1e9)); b0 = {('ball', Z): lambda t: [max(.001, f(t))] * 3, ('body', Z): lambda t: [max(.001, 1 - f(t))] * 3}
    A['curl'] = act(.9, merge(b0, {('body', R): lambda t: (70 * f(t), 0, 0), ('ball', R): lambda t: (-240 * max(0, t - .4) ** 1.5, 0, 0), ('ball', P): lambda t: (0, 4 * hump(t, .3, .5, .7), 0)}))
    A['roll'] = clip(.5, True, {('ball', Z): lambda t: [1] * 3, ('body', Z): lambda t: [.001] * 3, ('ball', R): lambda t: (720 * t if t < .5 else 0, 0, 0)}, .05); A['roll']['bones']['ball'][R]['0.5'] = [360., 0., 0.]
    u = lambda t: 1 - min(1, hump(t, .1, .5, 1e9)); A['uncurl'] = act(.7, {('ball', Z): lambda t: [max(.001, u(t))] * 3, ('body', Z): lambda t: [max(.001, 1 - u(t))] * 3, ('body', R): lambda t: (50 * u(t), 0, 0)})
    h = lambda t: hold(t, .2, .6, 1.9, 2.3)
    A['lockin'] = act(2.3, {('body', R): lambda t: (-16 * h(t), 0, 0), ('body', P): lambda t: (0, 4 * h(t), 0), ('leg_f{s}', R): lambda t: (-50 * h(t), 0, 12 * h(t)), ('dial', R): lambda t: (0, 720 * min(1, hump(t, .3, 1.8, 1e9)), 0), ('dial', P): lambda t: (0, 3 * h(t), 0), ('head', R): lambda t: (-14 * h(t), 0, 0)})     # the ring closes at 1.0
    j = lambda t: min(1, hump(t, 1.2, 1.9, 1e9))
    A['relock'] = act(1.6, {**{(f'lock{i}', Z): (lambda i: lambda t: [max(.001, min(1, hump(t, .3 + .25 * i, .5 + .25 * i, 1e9)))] * 3)(i) for i in range(4)}, ('dial', R): lambda t: (0, -540 * min(1, hump(t, .2, 1.3, 1e9)), 0), ('body', R): lambda t: (0, 0, 4 * S(t * 30) * hump(t, 0, .7, 1.5))})
    k0 = lambda t: 1 - min(1, hump(t, .9, 1.3, 1e9))
    A['arrive'] = act(2, {('ball', Z): lambda t: [max(.001, k0(t))] * 3, ('body', Z): lambda t: [max(.001, 1 - k0(t))] * 3, ('ball', P): lambda t: (0, 0, 0), ('ball', R): lambda t: (6 * S(t * 30) * hump(t, 0, .5, 1), 0, 0), ('body', R): lambda t: (50 * k0(t), 0, 0), ('neck', R): lambda t: (-24 * hump(t, 1.2, 1.6, 2), 0, 0), ('tongue', Z): lambda t: (1, 1, .4 + 1.4 * hump(t, 1.3, 1.6, 1.95))})
    A['asleep'] = clip(3, True, {('ball', Z): lambda t: (1, 1 + .02 * S(TAU * t / 3), 1), ('body', Z): lambda t: [.001] * 3}, .2)
    A['stunned'] = clip(2, True, merge(alive(TAU / 2), {('body', P): lambda t: (0, -8, 0), ('leg_f{s}', R): lambda t: (-50, 0, 30), ('leg_b{s}', R): lambda t: (40, 0, 30), ('neck', R): lambda t: (16, 14 * S(math.pi * t), 0), ('head', R): lambda t: (10, 0, 14 * S(math.pi * t + 1)), ('tongue', Z): lambda t: (1, 1, 1.1), ('tongue', R): lambda t: (40, 0, 12 * S(math.pi * t)), ('dial', R): lambda t: (0, 180 * t, 0)}), .1)
    e = lambda t, a0, l=.5: min(1, hump(t, a0, a0 + l, 1e9))
    A['death'] = clip(3, False, merge(HIDE, {('body', R): lambda t: (0, 0, 176 * e(t, .6, .7)), ('body', P): lambda t: (0, 20 * hump(t, .5, .9, 1.3) + 1 * e(t, .9), 0), ('dial', P): lambda t: (0, 40 * e(t, .1, .5), 0), ('dial', R): lambda t: (0, 900 * e(t, 0, 1), 0), ('dial', Z): lambda t: [max(.001, 1 - e(t, .5, .3))] * 3, ('tongue', R): lambda t: (30 * e(t, .9), 0, 0), ('tongue', Z): lambda t: (1, 1, .4 + .8 * e(t, .9)), ('leg_f{s}', R): lambda t: (-30 * e(t, .9) + 6 * S(t * 20) * hump(t, 1, 1.4, 2), 0, 14), ('leg_b{s}', R): lambda t: (30 * e(t, .9) + 6 * S(t * 20 + 1) * hump(t, 1, 1.4, 2), 0, 14), ('root', Z): lambda t: [max(.02, 1 - e(t, 2.6, .4))] * 3}, {(f'lock{i}', Z): (lambda i: lambda t: [max(.001, 1 - e(t, .1 + i * .12, .2))] * 3)(i) for i in range(4)}), .07)
    return a, A

# ---------------------------------------------------------------- Coo d'Etat: a pigeon who took the crown, and his court
FLOCK = 8
def coo_detat():
    a = Sculpt({**BASE, 'grey': ('fur', ramp('2c303a 434956 5f6776 7f8898 a2abb8 c4cbd4 e4e8ec')), 'dark': ('fur', ramp('101218 1c2028 2e343e 444c58 606a78 848e9c')), 'pale': ('fur', ramp('6e7684 949caa b8c0ca d8dde2 f0f2f4 ffffff')), 'green': ('scale', ramp('062a24 0e4a3a 1a7454 34a074 6cc89a b4ecc8')), 'plum': ('scale', ramp('240c34 42185a 6a2c86 964eb0 c080d2 e6baee')),
                'pink': ('plate', ramp('5c1c20 8c3034 bc4c4c dc7868 f4a890 fcd4c0')), 'beak': ('horn', ramp('1c1a1c 322e30 4e484a 726a6a 9c9490')), 'white': ('plate', ramp('b8b0a4 d8d0c4 f0eae0 fffcf6')), 'gold': GOLD, 'gem': ('glow', ramp('8c0c1c c42434 f45858 ffa098 ffe4dc')), 'red': ('fur', ramp('340610 5c0c1a 8c1826 b82c34 dc5450 f49484')), 'fur': ('fur', ramp('8c8478 b8b0a2 dcd6ca f4f0e8 ffffff')), 'dot': ('fur', ramp('0c0c10 16161c 24242c 3a3a44')), 'eye': ('eye', ramp('2c0802 8c2408 f06418 ffa040 ffe4a8'))})
    a.bone('root'); a.bone('body', 'root', (0, 24, 2)); a.bone('chest', 'body', (0, 28, -6)); a.bone('neck', 'chest', (0, 38, -11)); a.bone('head', 'neck', (0, 52, -14)); a.bone('jaw', 'head', (0, 50.4, -20)); a.bone('crown', 'head', (0, 58, -14)); a.bone('tail', 'body', (0, 23, 18)); a.bone('cape', 'body', (0, 38, 0))
    # A proud round chest, carried well in front of everything else.
    a.body('body', [(0, 22, 22, 9, 8), (0, 23.6, 14, 17, 15), (0, 25, 3, 23, 22), (0, 26, -4, 24, 23)], 'grey'); a.body('chest', [(0, 26, 0, 23, 22), (0, 27.6, -9, 23, 23), (0, 29, -15, 17, 18)], 'grey', t=.3); a.body('chest', [(0, 31.6, -8, 18, 18), (0, 33.6, -14.6, 14, 14)], 'plum', t=-.2)
    for y, z, w, l, m, t in ((39, -18.6, 9, 8, 'plum', .3), (34.4, -21.4, 13, 9, 'plum', 0), (29, -22, 14, 9, 'grey', .6), (23.6, -20.6, 13, 8, 'grey', .3)): a.lock('chest', (0, y, z), w, l, m, [-16, 0, 0], t=t); a.lock('chest', (w * .55, y - .6, z + 2.4), w * .6, l, m, [-14, -38, 0], both=True, t=t - .4)
    a.body('neck', [(0, 37, -10, 15, 15), (0, 44, -13, 11.6, 12), (0, 51, -14, 9.6, 9.6)], 'green', t=.2); [a.lock('neck', (x, y, -20.4 + abs(x) * .45 - (46 - y) * .12), 6, 6.4, 'green' if y > 42 else 'plum', [-12, -x * 8, 0], both=x > 0, t=.3) for y in (49, 44.6, 40) for x in (0, 4.6)]
    # Small head, large opinion of itself.
    a.body('head', [(0, 53, -9.6, 9, 9), (0, 53.4, -14, 11, 11), (0, 52.4, -18.4, 8.6, 8.4)], 'dark', t=.9); a.horn('head', [(0, 51.6, -19), (0, 51, -24), (0, 48.6, -27.4)], 4, 2.6, 'beak', t=.3); a.body('head', [(0, 53.4, -20, 5, 3.2), (0, 52.8, -22.6, 4, 2.4)], 'white'); a.bar('jaw', (0, 49.8, -18.6), (0, 49, -24), 3, 1.5, 'beak', t=-.6)
    a.box('head', [4.5, 51.6, -17.6], [1.8, 4.4, 4.4], 'pink', [0, -8, 0], both=True); a.box('head', [5.3, 52.4, -16.8], [1.4, 2.8, 2.8], 'eye', [0, -8, 0], both=True, slit=0); a.box('head', [6, 53.2, -16], [.9, 1.2, 1.2], 'dot', [0, -8, 0], both=True); a.box('head', [3.6, 55.8, -18.6], [3.4, 1.6, 6], 'dark', [12, -10, -16], both=True, t=.3)
    # The crown is a city wall in gold.
    for k in range(4): a.box('crown', [-5.6, 57.4, -16.4], [11.2, 3.6, 4.8], 'gold', [0, 45 * k, 0], (0, 58, -14), t=.2 * (k % 2))
    for k in range(8):
        g = k * TAU / 8; x, z = 5.2 * S(g), -14 - 5.2 * C(g); a.box('crown', [x - 1.5, 60, z - 1.5], [3, 4.4 if k % 2 == 0 else 2.6, 3], 'gold', [0, 45 * k, 0], t=.3)
        if k % 2 == 0: [a.box('crown', [x - 1.9 + d * 1.5, 64, z - 1.9 + e * 1.5], [1.1, 1.2, 1.1], 'gold', t=.8) for d in (0, 2) for e in (0, 2)]; a.box('crown', [x - .6 + S(g) * 1.2, 61.4, z - .6 - C(g) * 1.2], [1.2, 1.8, 1.2], 'gem')
    a.box('crown', [-1.2, 58, -20.2], [2.4, 2.4, 1.4], 'gem', [0, 0, 45])
    # A stolen banner for a cape, with a trim of somebody else's ermine.
    for i in range(6):
        x = -13 + i * 4.5; a.box('cape', [x, 41 - abs(i - 2.5) * 1.1, -2], [4.7, 1.2, 18], 'red', [-10, 0, (2.5 - i) * -9], (x + 2.3, 41, 1), t=.3 * (i % 2)); a.box('cape', [x - .2, 38 - abs(i - 2.5) * 1.1, 15], [5, 1.3, 17], 'red', [-22, 0, (2.5 - i) * -6], (x + 2.3, 38.6, 15), t=.3 * (i % 2) - .5); a.box('cape', [x - .4, 30.6 - abs(i - 2.5), 30], [5.4, 2.4, 3.6], 'fur', [-34, 0, 0], t=.2); a.box('cape', [x + 1.4, 32.2 - abs(i - 2.5), 31.4], [1.4, 1.4, 1.4], 'dot', [-34, 0, 0])
    for k in range(7): g = math.radians(-96 + k * 32); x, z = 11.4 * S(g), -5 - 9.6 * C(g) + 3; a.box('chest', [x - 3, 37 + 1.6 * C(g), z - 3], [6, 4.6, 6], 'fur', [0, -math.degrees(g), 0], t=.2 * (k % 2)); a.box('chest', [x * 1.18 - .7, 38 + 1.6 * C(g), (z + 2) * 1.16 - 2.7], [1.4, 1.6, 1.4], 'dot', [0, -math.degrees(g), 0])
    a.box('chest', [-3, 30.4, -24.6], [6, 6, 1.6], 'gold', [-10, 0, 45]); a.box('chest', [-1.4, 32, -25.4], [2.8, 2.8, 1.4], 'gem', [-10, 0, 45]); a.bar('chest', (4, 38, -17.4), (1, 35.6, -23.4), 1.3, 1.3, 'gold', .3, both=True)
    # Wings with two black bars, folded at rest by the animation.
    a.bone('wing_{s}', 'chest', (10.6, 35, -5)); a.bone('wing_{s}_tip', 'wing_{s}', (28, 36.4, -7)); a.bar('wing_{s}', (10, 35, -5), (28, 36.4, -7), 5, 5, 'grey', .6); a.bar('wing_{s}_tip', (28, 36.4, -7), (46, 35, -2), 3.6, 3.6, 'grey', .4)
    for b, p0, q0, n, l0, l1, f0, f1 in (('wing_{s}', (11, 35, -4), (28, 36, -6), 4, 23, 25, 0, 6), ('wing_{s}_tip', (28, 36, -6), (46, 34.6, -1), 5, 26, 19, 10, 58)):
        for i in range(n):
            t = i / (n - 1); x, y, z = lerp(p0, q0, (i + .5) / n); l = l0 + (l1 - l0) * t; g = f0 + (f1 - f0) * t; w = 5.2; o = [x - w / 2, y - .5 - .2 * (i % 2), z]
            a.box(b, o, [w, .6, l], 'dark' if b.endswith('tip') else 'pale', [0, g, 0], (x, y, z), t=.3 * (i % 2)); a.box(b, [o[0], o[1] - .1, z + l * .5], [w, .8, 2.6], 'dot', [0, g, 0], (x, y, z)); a.box(b, [o[0], o[1] + .3, z], [w, .8, l * .62], 'grey', [2, g, 0], (x, y, z), t=.3 * (i % 2)); a.box(b, [o[0], o[1] + .5, z + l * .34], [w, .7, 2.4], 'dot', [2, g, 0], (x, y, z)); a.box(b, [o[0], o[1] + 1, z - 1], [w, .9, l * .32], 'grey', [3, g, 0], (x, y, z), t=.9)
    for i in range(7): g = (i - 3) * 11; a.box('tail', [-2.6, 22.4 + .2 * (i % 2), 17], [5.2, .6, 22], 'grey', [-6, g, 0], (0, 23, 16), t=.3 * (i % 2)); a.box('tail', [-2.6, 22.5 + .2 * (i % 2), 33], [5.2, .7, 4], 'dot', [-6, g, 0], (0, 23, 16))
    a.body('tail', [(0, 23, 15, 12, 9), (0, 22.6, 24, 8, 5)], 'pale', t=-.3)
    for n in ('leg_{s}',):
        a.bone(n, 'body', (6, 17, 3)); a.bone(n + '_low', n, (6.6, 10, 5)); a.leg(n, (6, 20, 2), (6.6, 10, 5), 9, 10, 'grey', t=-.3); a.leg(n + '_low', (6.6, 10.6, 5), (6.8, 1, 2), 3.2, 3.2, 'pink')
        for g, l in ((-28, 9), (4, 10.4), (34, 9), (180, 6)): q = math.radians(g); a.horn(n + '_low', [(6.8, 1.4, 2), (6.8 + S(q) * l * .6, 1.4, 2 - C(q) * l * .6), (6.8 + S(q) * l, .8, 2 - C(q) * l)], 2.4, 1.6, 'pink'); a.horn(n + '_low', [(6.8 + S(q) * l, .9, 2 - C(q) * l), (6.8 + S(q) * (l + 2.4), .2, 2 - C(q) * (l + 2.4))], 1.2, .7, 'beak')
    a.box('leg_l_low', [4.6, 5, 2], [4.6, 2, 4.6], 'gold')
    # The court, flying rings round him. Each one that takes a blow for him is hidden by the game.
    a.bone('flock', 'root', (0, 34, 0))
    for i in range(FLOCK):
        g = i * TAU / FLOCK; x, z = 38 * S(g), -38 * C(g); y = 34 + 7 * S(i * 2.4); b = f'pg{i}'; a.bone(b, 'flock', (x, y, z)); k = ('grey', 'pale', 'grey', 'dark')[i % 4]; rot = [0, -math.degrees(g) + 90, 0]
        bx = lambda o, s, m, t=0, q=rot, bb=b: a.box(bb, [x + o[0], y + o[1], z + o[2]], s, m, q, (x, y, z), t=t)
        bx([-2.5, -2.4, -4], [5, 5, 9], k); bx([-2, -1.8, -5.6], [4, 4.4, 2], 'plum' if i % 2 else 'green'); bx([-1.8, 1, -7.6], [3.6, 3.6, 3.8], 'green', .2); bx([-.6, 1.6, -9.6], [1.2, 1.2, 2.2], 'beak'); bx([-2.1, 2.6, -6.6], [4.2, 1, 1], 'eye'); bx([-2, -.6, 4.6], [4, .8, 6], 'dark')
        for m, sd in ((1, 'a'), (-1, 'b')): w = f'{b}{sd}'; a.bone(w, b, (x, y + 1.6, z)); a.box(w, [x + (2 if m > 0 else -11), y + 1.4, z - 3], [9, .7, 6.4], k, rot, (x, y, z), t=.4); a.box(w, [x + (8 if m > 0 else -15), y + 1.4, z - 1.6], [7, .6, 4.6], 'dark', rot, (x, y, z))
    # ---- moves
    A = {}; fold = {('wing_{s}', R): lambda t: (0, -74, 4), ('wing_{s}_tip', R): lambda t: (0, -18, 0), ('wing_{s}', P): lambda t: (-2.6, -3, 2)}
    def court(speed=.25, beat=3.):
        ch = {('flock', R): None}
        for i in range(FLOCK):
            ch[f'pg{i}a', R] = (lambda i: lambda t: (0, 0, 38 * S(TAU * beat * t + i)))(i); ch[f'pg{i}b', R] = (lambda i: lambda t: (0, 0, -38 * S(TAU * beat * t + i)))(i); ch[f'pg{i}', P] = (lambda i: lambda t: (0, 2 * S(TAU * t + i), 0))(i)
        del ch['flock', R]; return ch
    def alive(w): return merge(court(), fold, {('cape', R): lambda t: (2 * S(w * t - 1), 0, 1.5 * S(w * t)), ('tail', R): lambda t: (3 * S(w * t), 0, 0), ('crown', R): lambda t: (1.5 * S(w * t + 1), 0, 2 * S(w * t))})
    jerk = lambda t, per: ((t / per) % 1 < .5) * 1.0
    A['idle'] = clip(3, True, merge(alive(TAU / 3), {('chest', Z): lambda t: [1 + .035 * max(0, S(TAU * t / 1.5))] * 3, ('head', R): lambda t: (0, 26 * (hold(t, .4, .5, 1, 1.1) - hold(t, 1.6, 1.7, 2.3, 2.4)), 8 * hold(t, .4, .5, 1, 1.1)), ('neck', P): lambda t: (0, 0, -1.5 * max(0, S(TAU * t / 1.5)))}), .1)
    v = TAU / .7; A['walk'] = clip(.7, True, merge(alive(v), {('neck', P): lambda t: (0, -.8 * S(2 * v * t), -5 * S(2 * v * t)), ('neck', R): lambda t: (6 * S(2 * v * t), 0, 0), ('head', R): lambda t: (-6 * S(2 * v * t), 0, 0), ('leg_l', R): lambda t: (30 * S(v * t), 0, 0), ('leg_r', R): lambda t: (-30 * S(v * t), 0, 0), ('leg_l_low', R): lambda t: (40 * max(0, -C(v * t)), 0, 0), ('leg_r_low', R): lambda t: (40 * max(0, C(v * t)), 0, 0), ('body', R): lambda t: (0, 4 * S(v * t), 4 * S(v * t))}), .035)
    act = lambda l, ch: clip(l, False, merge(alive(TAU / 1.5), ch), .05)
    pk = lambda t, at: hump(t, at - .22, at, at + .24)
    A['peck'] = act(1.5, {('neck', R): lambda t: (-18 * hump(t, 0, .25, .4) + 72 * pk(t, .5) + 72 * pk(t, 1), 0, 0), ('head', R): lambda t: (10 * pk(t, .5) + 10 * pk(t, 1), 0, 0), ('body', R): lambda t: (16 * pk(t, .5) + 16 * pk(t, 1), 0, 0), ('neck', P): lambda t: (0, 0, -5 * pk(t, .5) - 5 * pk(t, 1))})     # .5 and 1.0
    o = lambda t, l: hold(t, .1, .4, l - .5, l - .1)
    def flap(t, l, hz, amp): return {}
    def winged(l, hz, amp, ch): return act(l, merge({('wing_{s}', R): lambda t: (0, -74 * (1 - o(t, l)), 4 - o(t, l) * (14 + amp * S(TAU * hz * t))), ('wing_{s}_tip', R): lambda t: (0, -18 * (1 - o(t, l)), -o(t, l) * amp * .7 * S(TAU * hz * t - 1)), ('wing_{s}', P): lambda t: (-2.6 * (1 - o(t, l)), -3 * (1 - o(t, l)), 2 * (1 - o(t, l)))}, ch))
    A['gust'] = winged(2.8, 2.5, 44, {('body', R): lambda t: (-20 * o(t, 2.8), 0, 0), ('neck', R): lambda t: (16 * o(t, 2.8), 0, 0), ('body', P): lambda t: (0, 3 * abs(S(TAU * 1.25 * t)) * o(t, 2.8), 0)})
    A['coo'] = act(1.6, {('chest', Z): lambda t: [1 + .3 * hump(t, .1, .8, 1.1)] * 3, ('neck', R): lambda t: (34 * hump(t, .1, .8, 1.3), 0, 0), ('head', R): lambda t: (-24 * hump(t, .7, .9, 1.4), 0, 0), ('jaw', R): lambda t: (20 * hump(t, .7, .9, 1.4), 0, 0), ('tail', R): lambda t: (-20 * hump(t, .1, .8, 1.3), 0, 0)})     # .9
    A['takeoff'] = winged(1.2, 3.4, 56, {('leg_{s}', R): lambda t: (40 * hump(t, .3, 1, 1e9), 0, 0), ('body', P): lambda t: (0, -5 * hump(t, 0, .2, .4), 0)})
    fly = {('wing_{s}', R): lambda t: (0, 0, -14 - 42 * S(TAU * t / .5)), ('wing_{s}_tip', R): lambda t: (0, 0, -30 * S(TAU * t / .5 - 1)), ('wing_{s}', P): lambda t: (0, 0, 0)}
    A['soar'] = clip(.5, True, merge(alive(TAU / .5), fly, {('body', P): lambda t: (0, 2 * S(TAU * t / .5), 0), ('body', R): lambda t: (10, 0, 0), ('leg_{s}', R): lambda t: (60, 0, 0), ('neck', R): lambda t: (26, 0, 0)}), .05)
    A['dive'] = clip(.4, True, merge(alive(TAU / .4), {('wing_{s}', R): lambda t: (0, -52, -18), ('wing_{s}_tip', R): lambda t: (0, -20, -8), ('body', R): lambda t: (64, 0, 5 * S(TAU * t / .4)), ('neck', R): lambda t: (-24, 0, 0), ('leg_{s}', R): lambda t: (30, 0, 0)}), .05)
    A['feast'] = clip(.8, True, merge(alive(TAU / .8), {('neck', R): lambda t: (64 + 16 * S(TAU * t / .4), 0, 0), ('body', R): lambda t: (20, 0, 0), ('head', R): lambda t: (10 + 10 * S(TAU * t / .4 + 1), 0, 0), ('tail', R): lambda t: (-14, 12 * S(TAU * t / .8), 0)}), .05)
    A['arrive'] = clip(1.8, False, merge(alive(TAU / 1.8), {('root', P): lambda t: (0, 200 * (1 - min(1, hump(t, 0, 1.1, 1e9))), 60 * (1 - min(1, hump(t, 0, 1.1, 1e9)))), ('wing_{s}', R): lambda t: (0, -74 * min(1, hump(t, 1.1, 1.5, 1e9)), -(14 + 44 * S(TAU * 3 * t)) * (1 - min(1, hump(t, 1, 1.4, 1e9)))), ('leg_{s}', R): lambda t: (-30 * (1 - min(1, hump(t, .9, 1.1, 1e9))), 0, 0), ('chest', Z): lambda t: [1 + .2 * hump(t, 1.2, 1.5, 1.8)] * 3}), .05)
    A['stunned'] = clip(2, True, merge(alive(math.pi), {('body', P): lambda t: (0, -9, 0), ('body', R): lambda t: (4, 0, 7 * S(math.pi * t)), ('leg_{s}', R): lambda t: (-60, 0, 20), ('leg_{s}_low', R): lambda t: (20, 0, 0), ('head', R): lambda t: (14 * S(math.pi * 2 * t), 0, 16 * S(math.pi * t)), ('crown', R): lambda t: (10, 0, 24), ('crown', P): lambda t: (-2, 0, 0), ('wing_{s}', R): lambda t: (0, -46, 22)}), .1)
    e = lambda t, a0, l=.5: min(1, hump(t, a0, a0 + l, 1e9))
    A['death'] = clip(3, False, merge(alive(TAU / 3), {('body', R): lambda t: (-88 * e(t, .4, .6), 0, 0), ('body', P): lambda t: (0, 10 * hump(t, .1, .4, .8) - 9 * e(t, .5), 8 * e(t, .4)), ('leg_{s}', R): lambda t: (-20 * e(t, .6) + 8 * S(t * 18) * hump(t, .8, 1.2, 1.8), 0, 10), ('crown', P): lambda t: (0, 30 * hump(t, .2, .7, 1.5), -22 * e(t, .3, .9)), ('crown', R): lambda t: (200 * e(t, .3, 1), 0, 0), ('wing_{s}', R): lambda t: (0, -74 + 74 * e(t, .3), 4), ('flock', P): lambda t: (0, 180 * e(t, .2, 1.6), 0), ('flock', Z): lambda t: [1 + 1.6 * e(t, .2, 1.6)] * 3, ('root', Z): lambda t: [max(.02, 1 - e(t, 2.6, .4))] * 3}), .07)
    return a, A

# ---------------------------------------------------------------- Kettledrum: an ape who plays the storm
def kettledrum():
    a = Sculpt({**BASE, 'fur': ('fur', ramp('0c1220 16203a 24345a 365080 4e70a6 7498c6 a8c4e0')), 'back': ('fur', ramp('3c4658 5a6880 8292aa acbaca d2dce4 f2f6f8')), 'skin': ('plate', ramp('14141e 22232f 343746 4c5062 6c7286 949aaa')), 'bronze': ('plate', ramp('2c1408 582c10 8c4c1c bc7630 e0a450 f8d48c fff4d0')), 'green': ('plate', ramp('0c2e2c 184c48 2c746c 4c9c90 84c6b6 c0e8dc')), 'drum': ('plate', ramp('6c5438 94784e bc9e6e dcc294 f0deb8 fcf4de')), 'rope': ('fur', ramp('4a2c14 74481e a06c30 c8954c e8c078')),
                'cloud': ('leaf', ramp('2a3040 434c60 626e86 8894aa b0bac8 d8dee6')), 'volt': ('glow', ramp('1c6ce0 4ca8fc 98dcff dcf6ff ffffff')), 'rod': ('horn', ramp('4a2010 7c3c1c b0622c d88c48 f4bc7c ffe8c0')), 'tooth': ('horn', IVORY), 'eye': ('eye', ramp('04102c 1454b8 5cc4ff d0f4ff ffffff'))})
    a.bone('root'); a.bone('body', 'root', (0, 24, 6)); a.bone('chest', 'body', (0, 34, 2)); a.bone('head', 'chest', (0, 50, -12)); a.bone('jaw', 'head', (0, 47, -18)); a.bone('storm', 'chest', (0, 60, 8)); a.bone('drum', 'chest', (0, 36, -14))
    a.body('body', [(0, 22, 10, 21, 18), (0, 25, 4, 23, 20)], 'fur'); a.body('chest', [(0, 30, 6, 25, 20), (0, 37, 1, 33, 25), (0, 44, -5, 36, 23), (0, 48, -9, 26, 16)], 'fur')
    for y, z, w, l, t in ((52, 4, 26, 15, .6), (45, 10, 24, 15, .2), (37, 13, 21, 15, 0), (29, 14.6, 17, 12, -.3)): a.box('chest', [-w / 2, y - l * .7, z], [w, l, 4], 'back', [18, 0, 0], t=t); a.lock('chest', (0, y - l * .5, z + 4.6), w, 9, 'back', [18, 0, 0], t=t); a.lock('chest', (w * .5, y - l * .4, z + 2), 8, 10, 'back', [14, 50, 0], both=True, t=t - .4)
    a.box('chest', [-9, 26, -12], [18, 12, 3], 'skin', [18, 0, 0]); [a.box('chest', [x, 28.6 + 4.4 * j, -13.4 + j * 1.2], [6.4, 3.8, 2.4], 'skin', [18, 0, 0], both=True, t=.8) for x in (.5,) for j in (0, 1)]
    # One great kettledrum, slung across the chest: a bronze bowl, green clasps and a pale skin that shines when it is struck.
    dr = lambda o, z, m, rot, t=0: a.box('drum', o, z, m, [-6, 0, rot], (0, 36, -14), t=t)
    for k in range(4): dr([-13.6, 30.4, -19], [27.2, 11.2, 9], 'bronze', 45 * k, .2 * (k % 2)); dr([-14.6, 30, -20.4], [29.2, 12, 2.6], 'bronze', 45 * k, .9 + .2 * (k % 2)); dr([-12.4, 30.8, -21.2], [24.8, 10.4, 1.6], 'drum', 45 * k, .2 * (k % 2))
    for k in range(12): g = k * TAU / 12; x, y = 14.4 * S(g), 36 + 14.4 * C(g); a.box('drum', [x - 1.1, y - 1.1, -21], [2.2, 2.2, 7.4], 'rope' if k % 3 else 'green', [0, 0, -30 * k], t=.3)
    dr([-7, 35.2, -21.8], [14, 1.6, .8], 'volt', 0); dr([-7, 35.2, -21.8], [14, 1.6, .8], 'volt', 60); dr([-7, 35.2, -21.8], [14, 1.6, .8], 'volt', 120); dr([-2.4, 33.6, -22], [4.8, 4.8, 1], 'bronze', 45, .6)
    a.bar('chest', (17, 51, -6), (11, 44, -15), 3, 2.6, 'rope', .4, both=True); a.bar('chest', (17, 30, -2), (12, 31, -14), 3, 2.6, 'rope', .4, both=True)
    # Heavy brow, flat nose, fangs, and hair that stands on end.
    a.body('head', [(0, 53, -8, 15, 15), (0, 53.6, -15, 16, 15), (0, 52, -19, 12, 11)], 'fur', t=.3); a.box('head', [-7.4, 54.6, -23], [14.8, 3.6, 7], 'skin', [10, 0, 0], t=.9); a.box('head', [-5.4, 48.6, -22.4], [10.8, 7, 5], 'skin', t=.2); a.body('head', [(0, 48.6, -19, 10, 6.6), (0, 48, -24, 8.6, 5.6)], 'skin', t=.6)
    a.box('head', [-2.8, 50.6, -26.2], [5.6, 2.8, 3], 'skin', [-12, 0, 0], t=1.2); a.box('head', [.7, 50.8, -26.9], [1.4, 1.2, .8], 'skin', both=True, t=-2); a.box('head', [2, 52.4, -23], [3.6, 2.2, 2], 'eye', [0, -12, -12], both=True, slit=0); a.box('head', [7.6, 50, -15], [2.4, 5, 4], 'skin', [0, -16, 0], both=True)
    a.body('jaw', [(0, 45.6, -17, 10.6, 4.4), (0, 45, -24, 8.6, 3.8)], 'skin', t=-.1); a.horn('jaw', arc((3, 46, -25), (.2, 1, -.2), (.1, 1, .2), 3, 1.5), 1.7, .8, 'tooth', both=True); a.horn('head', [(3.6, 46.4, -26), (3.6, 43.6, -26.2)], 1.3, .7, 'tooth', both=True); [a.lock('jaw', (x, 44, -23 + abs(x) * .7), 4.4, 6 - abs(x) * .4, 'back', [-14, -x * 9, 0], both=x > 0) for x in (0, 4)]
    for x, n, l, o in ((0, 5, 3, 0), (3, 4, 3, .4), (6, 4, 2.6, .9)): p = arc((x, 59, -15), (o, 1, -.3), (o * .8, .8, .9), n, l); a.horn('head', p, 3.4, 1.4, 'back', both=x > 0); a.horn('head', [p[-2], p[-1]], 1.2, .8, 'volt', both=x > 0)
    # It carries its weather on its shoulders: a cloud, copper rods and what jumps between them.
    for x, y, z, w, h, l, t in ((-19, 53, -2, 16, 9, 16, 0), (3, 53, -2, 16, 9, 16, -.2), (-12, 57, 4, 24, 10, 14, .4), (-22, 51, 6, 13, 9, 13, -.7), (9, 51, 7, 13, 9, 13, -.5), (-8, 63, 2, 16, 7, 12, 1)): a.leaves('storm', [x, y, z], [w, h, l], 'cloud', [4 * S(x), 8 * S(x + z), 0], t)
    for x, z, h in ((7, 9, 20), (15, 5, 15)): a.bar('storm', (x, 56, z), (x * 1.3, 62 + h * .8, z + 4), 2, 2, 'rod', .3, both=True); a.box('storm', [x * 1.3 - 2, 61 + h * .8, z + 2], [4, 4, 4], 'rod', [20, 45, 0], both=True, t=.6)
    for p, q in (((9.1, 77, 13), (4, 73, 12)), ((4, 73, 12), (1, 77.6, 13)), ((1, 77.6, 13), (-4, 73.4, 12)), ((-4, 73.4, 12), (-9.1, 77, 13)), ((9.1, 77, 13), (14, 77.6, 11)), ((14, 77.6, 11), (19.4, 74, 9)), ((-9.1, 77, 13), (-14, 72, 11)), ((-14, 72, 11), (-19.4, 74, 9))): a.bar('storm', p, q, 1.1, 1.1, 'volt', .2)
    for x, z, l in ((-14, 2, 7), (12, 3, 6), (-4, 15, 8), (16, 14, 6)): a.bar('storm', (x, 54, z), (x + 2, 54 - l * .6, z), 1, 1, 'volt'); a.bar('storm', (x + 2, 54 - l * .6, z), (x - .6, 53 - l, z), .9, .9, 'volt')
    # Arms like trunks, with mallets for fists; short bowed legs.
    a.bone('arm_{s}', 'chest', (19, 46, -4)); a.bone('arm_{s}_low', 'arm_{s}', (26, 27, -6)); a.bone('fist_{s}', 'arm_{s}_low', (25, 9, -11)); a.leg('arm_{s}', (19, 48, -4), (26, 26, -6), 15, 16, 'fur', t=.2); a.leg('arm_{s}_low', (26, 28, -6), (25, 9, -11), 14, 14, 'fur'); a.box('arm_{s}', [15, 46, -12], [14, 6, 16], 'back', [0, 0, 20], t=.3)
    [a.lock('arm_{s}_low', (x, y, z), 8, 10, 'back', [12, r, 0], t=-.3) for x, y, z, r in ((33, 27, -4, 80), (28, 27, 2, 20))]
    for y in (14, 19): a.box('arm_{s}_low', [17.4, y, -17.6], [15.6, 3, 15.6], 'bronze', [-14, 0, 0], (25, y + 1, -9.6), t=.3); a.box('arm_{s}_low', [23, y + .6, -18.6], [3.6, 1.8, 2], 'volt', [-14, 0, 0], (25, y + 1, -9.6))
    a.box('fist_{s}', [18, 0, -19], [14, 10, 13], 'skin', t=.2); [a.box('fist_{s}', [18.2 + i * 3.5, .2, -21.4], [3.2, 6, 4], 'skin', t=.7) for i in range(4)]; a.box('fist_{s}', [15.4, 2, -17.6], [4, 4.4, 7], 'skin', t=.4)
    a.bone('leg_{s}', 'body', (9, 20, 9)); a.bone('leg_{s}_low', 'leg_{s}', (13, 11, 4)); a.leg('leg_{s}', (9, 22, 9), (13, 10, 4), 13, 15, 'fur'); a.leg('leg_{s}_low', (13, 12, 4), (12.4, 3, 9), 10, 11, 'fur', t=-.3); a.box('leg_{s}_low', [7.4, 0, -2], [10.6, 4.4, 15], 'skin'); [a.box('leg_{s}_low', [7.4 + i * 2.7, 0, -5.4], [2.5, 3.6, 4], 'skin', t=.6) for i in range(4)]
    # ---- moves
    A = {}; e = lambda t, a0, l=.5: min(1, hump(t, a0, a0 + l, 1e9))
    def alive(w): return {('storm', P): lambda t: (0, 1.2 * S(w * t), 0), ('storm', R): lambda t: (0, 3 * S(w * t + 1), 2 * S(w * t)), ('jaw', R): lambda t: (3 + 3 * S(w * t), 0, 0)}
    w = TAU / 3.2
    A['idle'] = clip(3.2, True, merge(alive(w), {('chest', R): lambda t: (2 * S(w * t), 0, 0), ('head', R): lambda t: (-2 * S(w * t), 9 * S(w * t * 1 + .6), 0), ('arm_{s}', R): lambda t: (-2 * S(w * t), 0, 1.5 * S(w * t)), ('body', P): lambda t: (0, .6 * S(w * t), 0)}), .12)
    v = TAU / .9; W = merge(alive(v), {('body', P): lambda t: (0, 1.6 * S(2 * v * t), 0), ('chest', R): lambda t: (5 + 3 * S(2 * v * t), 7 * S(v * t), 0), ('head', R): lambda t: (-5, -6 * S(v * t), 0)})
    for s0, m in (('l', 1), ('r', -1)): o = 0 if m > 0 else math.pi; W['arm_' + s0, R] = lambda t, o=o: (26 * S(v * t + o), 0, 0); W[f'arm_{s0}_low', R] = lambda t, o=o: (-24 * max(0, C(v * t + o)), 0, 0); W['leg_' + s0, R] = lambda t, o=o: (26 * S(v * t + o + math.pi), 0, 0); W[f'leg_{s0}_low', R] = lambda t, o=o: (26 * max(0, -C(v * t + o + math.pi)), 0, 0)
    A['walk'] = clip(.9, True, W, .05); act = lambda l, ch: clip(l, False, merge(alive(TAU / 1.6), ch), .05)
    up = lambda t, l: hold(t, 0, .3, l - .5, l)
    def stand(l): return {('body', R): lambda t: (-10 * up(t, l), 0, 0), ('chest', R): lambda t: (-22 * up(t, l), 0, 0), ('head', R): lambda t: (16 * up(t, l), 0, 0), ('leg_{s}', R): lambda t: (10 * up(t, l), 0, 0), ('body', P): lambda t: (0, 3 * up(t, l), 0)}
    # One beat on one drum: 0.3 s. The game plays it once for every beat of the tune.
    for s0, m in (('l', 1), ('r', -1)):
        o = 'r' if s0 == 'l' else 'l'; k = lambda t: 1 - hump(t, 0, .1, .3)
        A['beat_' + s0] = clip(.3, False, merge(alive(TAU / 1.6), {('body', R): lambda t: (-10, 0, 0), ('chest', R): lambda t, m=m: (-24 + 5 * hump(t, 0, .1, .3), -m * 7 * hump(t, 0, .1, .3), 0), ('head', R): lambda t: (18 - 8 * hump(t, 0, .1, .3), 0, 0), ('leg_{s}', R): lambda t: (10, 0, 0), ('body', P): lambda t: (0, 3, 0),
            ('arm_' + s0, R): lambda t, m=m: (-52 - 8 * k(t), m * (-6 + 34 * k(t)), m * 14), (f'arm_{s0}_low', R): lambda t, m=m: (-96, m * (-30 + 20 * k(t)), 0), ('arm_' + o, R): lambda t, m=m: (-60, -m * 28, -m * 14), (f'arm_{o}_low', R): lambda t, m=m: (-96, -m * -10, 0), ('drum', Z): lambda t: (1 + .14 * hump(t, .06, .12, .3),) * 2 + (1 - .3 * hump(t, .06, .12, .3),), ('storm', P): lambda t: (0, 4 * hump(t, 0, .12, .3), 0)}), .03)
    A['ready'] = act(1, merge(stand(2), {('arm_{s}', R): lambda t: (-60 * e(t, 0, .4), 28 * e(t, 0, .4), 14 * e(t, 0, .4)), ('arm_{s}_low', R): lambda t: (-96 * e(t, 0, .4), 0, 0)}))
    A['swat'] = act(1.3, {('chest', R): lambda t: (0, -30 * hump(t, 0, .42, .66) + 34 * hump(t, .5, .7, 1.2), 0), ('arm_r', R): lambda t: (-40 * hump(t, 0, .5, 1), 46 * hump(t, 0, .42, .68) - 50 * hump(t, .52, .74, 1.2), 54 * hump(t, 0, .42, .9)), ('arm_r_low', R): lambda t: (-50 * hump(t, 0, .42, .68), 0, 0), ('head', R): lambda t: (0, 18 * hump(t, 0, .42, .66) - 16 * hump(t, .5, .7, 1.2), 0)})     # .65
    A['slam'] = act(1.7, {('body', R): lambda t: (-24 * hump(t, 0, .7, .98) + 14 * hump(t, .88, 1.04, 1.6), 0, 0), ('chest', R): lambda t: (-20 * hump(t, 0, .7, .98) + 20 * hump(t, .88, 1.04, 1.6), 0, 0), ('arm_{s}', R): lambda t: (-165 * hump(t, 0, .7, 1.02) + 4 * hump(t, 1, 1.1, 1.6), 0, 8 * hump(t, 0, .7, 1)), ('arm_{s}_low', R): lambda t: (-30 * hump(t, 0, .6, .95), 0, 0), ('head', R): lambda t: (16 * hump(t, 0, .7, .98) - 16 * hump(t, .9, 1.04, 1.6), 0, 0), ('jaw', R): lambda t: (26 * hump(t, .4, .9, 1.3), 0, 0)})     # 1.0
    A['leap'] = act(1.6, {('body', P): lambda t: (0, -9 * hump(t, 0, .35, .55) - 7 * hump(t, 1.2, 1.3, 1.6), 0), ('body', R): lambda t: (16 * hump(t, 0, .35, .6) - 26 * hump(t, .5, .9, 1.25), 0, 0), ('arm_{s}', R): lambda t: (40 * hump(t, 0, .35, .6) - 160 * hump(t, .5, .95, 1.26), 0, 16 * hump(t, .4, .9, 1.25)), ('leg_{s}', R): lambda t: (-30 * hump(t, 0, .35, .6) + 46 * hump(t, .5, .8, 1.2), 0, 0), ('leg_{s}_low', R): lambda t: (50 * hump(t, 0, .35, .55) + 20 * hump(t, .5, .8, 1.2), 0, 0)})     # off .5, down 1.25
    A['hurl'] = act(1.5, {('chest', R): lambda t: (-14 * hump(t, 0, .6, .86) + 20 * hump(t, .74, .92, 1.4), 24 * hump(t, 0, .6, .84) - 20 * hump(t, .74, .92, 1.4), 0), ('arm_l', R): lambda t: (-190 * hump(t, 0, .5, .9) - 60 * hump(t, .74, .94, 1.4), 0, 20 * hump(t, 0, .5, .9)), ('arm_l_low', R): lambda t: (-60 * hump(t, 0, .6, .84), 0, 0), ('storm', R): lambda t: (0, 0, 14 * hump(t, .2, .5, .9))})     # .85
    A['arrive'] = act(2.2, merge({k: (lambda f: lambda t: tuple(x * hump(t, .9, 1.2, 2.1) for x in f(1)))(f) for k, f in stand(2).items() if k != ('body', P)}, {('body', P): lambda t: (0, -10 * (1 - e(t, .5, .5)), 0), ('arm_{s}', R): lambda t: (-20 * (1 - e(t, .5, .5)) - 150 * hump(t, .9, 1.3, 2), 0, 40 * hump(t, .9, 1.3, 2)), ('jaw', R): lambda t: (34 * hump(t, 1, 1.3, 2), 0, 0), ('storm', Z): lambda t: [1 + .4 * hump(t, .9, 1.3, 2.1)] * 3, ('leg_{s}', R): lambda t: (-30 * (1 - e(t, .5, .5)), 0, 0), ('leg_{s}_low', R): lambda t: (50 * (1 - e(t, .5, .5)), 0, 0)}))
    A['stunned'] = clip(2, True, merge({('storm', P): lambda t: (0, 4 + 3 * S(math.pi * t), 0), ('storm', Z): lambda t: [.7] * 3}, {('body', P): lambda t: (0, -9, 2), ('body', R): lambda t: (-12, 0, 3 * S(math.pi * t)), ('leg_{s}', R): lambda t: (-64, 0, 14), ('leg_{s}_low', R): lambda t: (34, 0, 0), ('chest', R): lambda t: (26, 8 * S(math.pi * t), 0), ('head', R): lambda t: (18, 16 * S(math.pi * t + .6), 12 * S(math.pi * t)), ('jaw', R): lambda t: (18, 0, 0), ('arm_{s}', R): lambda t: (-12, 0, 16), ('arm_{s}_low', R): lambda t: (-20, 0, 0)}), .1)
    A['death'] = clip(3, False, {('body', R): lambda t: (-20 * hump(t, 0, .6, 1.1) + 84 * e(t, .9, .5), 0, 0), ('body', P): lambda t: (0, -12 * e(t, .9, .5), 0), ('chest', R): lambda t: (-16 * hump(t, 0, .6, 1.1), 0, 6 * S(t * 24) * hump(t, 0, .4, 1)), ('arm_{s}', R): lambda t: (-70 * hump(t, .1, .6, 1.1) - 100 * e(t, 1, .5), 0, 24 * e(t, 1, .5)), ('head', R): lambda t: (-40 * e(t, 1, .5), 0, 0), ('jaw', R): lambda t: (30 * hump(t, .1, .6, 1.4), 0, 0), ('storm', P): lambda t: (0, 50 * e(t, .6, 1.2), 0), ('storm', Z): lambda t: [max(.001, 1 + .5 * hump(t, .3, .8, 1.2) - e(t, 1, .8))] * 3, ('leg_{s}', R): lambda t: (16 * e(t, .9), 0, 0), ('root', Z): lambda t: [max(.02, 1 - e(t, 2.6, .4))] * 3}, .07)
    return a, A

# ---------------------------------------------------------------- Weathercock: a copper rooster who came down from a spire with half of it still on him
COPPER = ('plate', ramp('3a160c 66280f 964118 c2622c e08a50 f4b684 fcdcb8')); PATINA = ('plate', ramp('0c2e2c 18504a 2a7a6c 48a08a 78c4a8 b0e2c8 dcf6e6'))
def weathercock():
    a = Sculpt({**BASE, 'copper': COPPER, 'green': PATINA, 'iron': IRON, 'gold': GOLD, 'red': ('plate', ramp('3c0a0a 6c1614 a02a20 cc4a34 ec7c58 fbb494')), 'dark': ('plate', ramp('120e10 1e181a 302628 483a3a 665452')), 'volt': ('glow', ramp('1a6a8c 3aa8c8 7cdcec c4f6fc ffffff')), 'eye': ('eye', ramp('3a1400 a04808 f8a020 ffd868 fff4c0'))})
    a.bone('root'); a.bone('body', 'root', (0, 26, 2)); a.bone('chest', 'body', (0, 30, -6)); a.bone('neck', 'chest', (0, 38, -12)); a.bone('head', 'neck', (0, 54, -17)); a.bone('jaw', 'head', (0, 52, -23)); a.bone('comb', 'head', (0, 60, -17)); a.bone('tail', 'body', (0, 32, 16)); a.bone('vane', 'body', (0, 26, 2))
    # Beaten sheets, riveted one over the other.
    a.body('body', [(0, 28, 20, 9, 10), (0, 27, 12, 16, 17), (0, 27, 0, 20, 21)], 'copper'); a.body('chest', [(0, 28, 0, 20, 21), (0, 29.6, -9, 21, 22), (0, 32, -16, 15, 17)], 'copper', t=.3)
    for r, (y, z, w, m) in enumerate(((24, -19, 12, 'copper'), (30, -22.6, 13, 'green'), (36, -22, 11, 'copper'))):
        for k in (-1, 0, 1): a.box('chest', [k * w * .5 - 3.4, y - 4, z + abs(k) * 2.6], [6.8, 8, 1.6], m, [-10, -k * 26, 0], t=.3 * (r % 2) - .3 * abs(k)); a.box('chest', [k * w * .5 - .6, y + 1.6, z - .7 + abs(k) * 2.6], [1.2, 1.2, 1], 'gold', [-10, -k * 26, 0])
    for k in range(4): z = -10 + k * 8; a.box('body', [9.2, 24 - k * .4, z], [2, 12 - k, 8.6], 'green' if k % 2 else 'copper', [0, 4, -6], both=True, t=.3)
    # Neck of pointed hackles.
    a.body('neck', [(0, 37, -11, 13, 14), (0, 46, -15.6, 10, 11), (0, 54, -17, 8.6, 9)], 'copper', t=-.4)
    for r, (y, z, rad) in enumerate(((52, -16.6, 5.4), (47, -15.6, 6.6), (42, -13.6, 8))):
        for k in range(8): g = k * TAU / 8 + r * .4; x, zz = rad * S(g), z - rad * C(g); a.horn('neck', [(x * .8, y + 2, z - rad * C(g) * .8), (x, y - 3, zz), (x * 1.24, y - 8, z - rad * C(g) * 1.24)], 4.4, 2, 'gold' if (k + r) % 3 == 0 else 'green' if r == 1 else 'copper', .5, t=.2)
    # Head, comb and wattles cut out of red sheet.
    a.body('head', [(0, 56, -13, 8, 9), (0, 56, -18, 9.4, 10), (0, 55, -22, 7, 7.6)], 'copper', t=.4); a.horn('head', [(0, 55, -23), (0, 54.6, -29), (0, 51.4, -33)], 5, 2.2, 'gold'); a.horn('jaw', [(0, 52, -22.6), (0, 51, -28)], 3.4, 2, 'gold', t=-.5)
    a.box('head', [4, 55.4, -20.6], [1.6, 3.4, 3.4], 'eye', [0, -12, 0], both=True, slit=0); a.box('head', [3.6, 58.6, -22], [2.4, 1.6, 6.4], 'dark', [10, -12, -14], both=True); a.box('head', [4.2, 50, -20], [1.4, 5.6, 4], 'red', [0, -8, 6], both=True); a.box('jaw', [-1, 43.4, -25], [2, 8.4, 5], 'red', [8, 0, 0]); a.box('jaw', [-1, 42, -24.6], [2, 2.4, 3.6], 'red', [8, 0, 0], t=.6)
    for k in range(5): z = -25 + k * 4; h = (5, 9, 11, 9, 6)[k]; a.box('comb', [-1.1, 58.6, z], [2.2, h, 4.4], 'red', [-10 + k * 9, 0, 0], (0, 59, z + 2), t=.4 * (k % 2)); a.box('comb', [-.8, 58.6 + h - .6, z + .8], [1.6, 2, 2.6], 'red', [-10 + k * 9, 0, 0], (0, 59, z + 2), t=1)
    # The tail: nine great sickles, half of them gone green.
    for k in range(9):
        g = math.radians(-64 + k * 16); l = 30 - abs(k - 4) * 1.8; p0 = (4 * S(g), 33, 15); pts = [(p0[0] + l * S(g) * u * .8, 33 + l * (1.05 * u - .5 * u * u) * (1 - .1 * abs(k - 4)), 15 + 7 + l * .7 * u * u) for u in (0, .28, .56, .84, 1.12)]
        a.horn('tail', pts, 6.4, 3.4, ('copper', 'green', 'copper')[k % 3], .25, t=.3 * (k % 2)); a.horn('tail', [(x, y + .2, z + .9) for x, y, z in pts[1:4]], 1.4, 1, 'gold', .6)
    a.body('tail', [(0, 31, 13, 13, 12), (0, 33, 20, 8, 9)], 'copper', t=-.3)
    # What is left of the weathervane: a long arrow through him and the four letters.
    a.bar('vane', (0, 17.4, -34), (0, 17.4, 34), 2.4, 2.4, 'iron', .4); a.horn('vane', [(0, 17.4, -33), (0, 17.4, -44)], 7, 1.6, 'gold', .5); [a.box('vane', [-.7 + .1 * d, 13.4, 28 + d * 3], [1.4, 8, 2], 'gold', [-28, 0, 0]) for d in range(3)]; a.bar('vane', (22, 17.4, 2), (-22, 17.4, 2), 2, 2, 'iron'); a.bar('vane', (0, 26, 2), (0, 6, 2), 3, 3, 'iron'); a.box('vane', [-2.6, 14.8, -.6], [5.2, 5.2, 5.2], 'gold', [0, 45, 0])
    def letter(x, y, z, strokes, yaw): [a.box('vane', [x + u - .9, y + v, z - .6], [w, h, 1.2], 'volt', [0, yaw, r], (x, y + 4, z), t=.2) for u, v, w, h, r in strokes]
    letter(24, 13.6, 2, ((-2.4, 0, 1.8, 8, 0), (-.8, 0, 4, 1.7, 0), (-.8, 3.2, 3.4, 1.6, 0), (-.8, 6.3, 4, 1.7, 0)), 90); letter(-24, 13.6, 2, ((-3.4, 0, 1.6, 8, 6), (-1.2, 0, 1.6, 5, -14), (.8, 0, 1.6, 5, 14), (3, 0, 1.6, 8, -6)), 90)
    # Wings like shutters.
    a.bone('wing_{s}', 'chest', (10.6, 36, -5))
    for i in range(6): z = -6 + i * 4.4; l = 20 - i * 1.6; a.box('wing_{s}', [10.4, 35.6 - l * .86, z], [1.8, l * .9, 5], 'green' if i % 2 else 'copper', [18 + i * 6, 0, 4], (11, 36, z + 2), t=.3); a.box('wing_{s}', [11.6, 32, z + .6], [1.4, 3, 3.6], 'copper', [18 + i * 6, 0, 4], (11, 36, z + 2), t=.9)
    a.box('wing_{s}', [9.6, 32.6, -9], [3.4, 5, 24], 'copper', [6, 0, 4], t=.8); [a.box('wing_{s}', [12.6, 34.6, -6 + k * 7], [1, 1.4, 1.4], 'gold', [6, 0, 4]) for k in range(3)]
    a.bone('leg_{s}', 'body', (6, 18, 2)); a.bone('leg_{s}_low', 'leg_{s}', (6.6, 11, 4)); a.leg('leg_{s}', (6, 21, 1), (6.6, 11, 4), 8, 9, 'copper', t=-.2); a.leg('leg_{s}_low', (6.6, 11.6, 4), (6.8, 1.4, 2), 3.4, 3.4, 'iron'); a.horn('leg_{s}_low', [(6.8, 5, 4), (6.8, 6, 8), (6.8, 9, 11)], 2.8, 1, 'gold')
    for g, l in ((-30, 10), (2, 12), (34, 10), (180, 6)): q = math.radians(g); a.horn('leg_{s}_low', [(6.8, 1.6, 2), (6.8 + S(q) * l * .6, 1.8, 2 - C(q) * l * .6), (6.8 + S(q) * l, .8, 2 - C(q) * l)], 2.6, 1.3, 'iron')
    # ---- moves
    A = {}
    def alive(w): return {('tail', R): lambda t: (2.4 * S(w * t), 1.6 * S(w * t + 1), 0), ('comb', R): lambda t: (0, 0, 4 * S(2 * w * t)), ('vane', R): lambda t: (0, 3 * S(w * t), 0)}
    A['idle'] = clip(3, True, merge(alive(TAU / 3), {('head', R): lambda t: (0, 28 * (hold(t, .3, .4, 1, 1.1) - hold(t, 1.6, 1.7, 2.4, 2.5)), 6 * hold(t, .3, .4, 1, 1.1)), ('chest', Z): lambda t: [1 + .02 * S(TAU * t / 1.5)] * 3}), .1)
    v = TAU / .7; A['walk'] = clip(.7, True, merge(alive(v), {('neck', R): lambda t: (6 * S(2 * v * t), 0, 0), ('head', R): lambda t: (-6 * S(2 * v * t), 0, 0), ('leg_l', R): lambda t: (34 * S(v * t), 0, 0), ('leg_r', R): lambda t: (-34 * S(v * t), 0, 0), ('leg_l_low', R): lambda t: (46 * max(0, -C(v * t)), 0, 0), ('leg_r_low', R): lambda t: (46 * max(0, C(v * t)), 0, 0), ('body', R): lambda t: (0, 4 * S(v * t), 3 * S(v * t))}), .035)
    act = lambda l, ch: clip(l, False, merge(alive(TAU / 1.5), ch), .05)
    A['peck'] = act(1.2, {('neck', R): lambda t: (-26 * hump(t, 0, .34, .5) + 66 * hump(t, .36, .55, .95), 0, 0), ('body', R): lambda t: (-8 * hump(t, 0, .34, .5) + 16 * hump(t, .36, .55, 1), 0, 0), ('head', R): lambda t: (8 * hump(t, .36, .55, .9), 0, 0), ('tail', R): lambda t: (-22 * hump(t, .3, .55, 1.1), 0, 0)})     # .55
    A['kick'] = act(1.5, {('root', P): lambda t: (0, 20 * hump(t, .35, .7, .95), 0), ('body', R): lambda t: (10 * hump(t, 0, .3, .45) - 42 * hump(t, .35, .72, 1.1), 0, 0), ('leg_{s}', R): lambda t: (20 * hump(t, 0, .3, .45) - 70 * hump(t, .4, .76, 1.05), 0, 0), ('wing_{s}', R): lambda t: (0, 0, 62 * abs(S(t * 15)) * hold(t, .3, .45, .9, 1.1)), ('tail', R): lambda t: (30 * hump(t, .35, .72, 1.1), 0, 0)})     # .8
    A['crow'] = act(1.7, {('neck', R): lambda t: (20 * hump(t, 0, .3, .5) - 34 * hold(t, .4, .7, 1.2, 1.6), 0, 0), ('head', R): lambda t: (-20 * hold(t, .4, .7, 1.2, 1.6), 0, 0), ('jaw', R): lambda t: (34 * hold(t, .5, .7, 1.2, 1.5), 0, 0), ('chest', Z): lambda t: [1 + .12 * hump(t, .1, .6, 1.5)] * 3, ('wing_{s}', R): lambda t: (0, 0, 46 * hold(t, .4, .7, 1.2, 1.6)), ('comb', R): lambda t: (0, 0, 16 * S(40 * t) * hold(t, .5, .7, 1.2, 1.5))})     # .7
    A['feathers'] = act(1.5, {('body', R): lambda t: (26 * hold(t, .1, .5, .85, 1.3), 0, 0), ('tail', R): lambda t: (-58 * hold(t, .1, .5, .8, 1.3) - 16 * hump(t, .6, .75, .95), 0, 0), ('tail', Z): lambda t: [1 + .2 * hump(t, .2, .7, 1.1)] * 3, ('neck', R): lambda t: (-20 * hold(t, .1, .5, .85, 1.3), 0, 0)})     # .75
    u = lambda t: hold(t, .1, .35, 3, 3.4)
    A['vane'] = act(3.5, {('leg_l', R): lambda t: (-64 * u(t), 0, 0), ('leg_l_low', R): lambda t: (70 * u(t), 0, 0), ('leg_r', R): lambda t: (0, 0, -14 * u(t)), ('wing_{s}', R): lambda t: (0, 0, 78 * u(t)), ('neck', R): lambda t: (14 * u(t) + 20 * hump(t, 2.2, 2.8, 3.2), 0, 0), ('vane', Z): lambda t: [1 + .3 * hold(t, .9, 1.1, 2.9, 3.3)] * 3, ('body', P): lambda t: (0, 2 * u(t), 0), ('tail', Z): lambda t: [1 + .15 * u(t)] * 3})     # the game turns the arrow: it stops at 1.0, strikes at 2.8
    A['arrive'] = clip(2, False, merge(alive(TAU / 2), {('root', P): lambda t: (0, 190 * (1 - ease(t, 0, 1)), 0), ('root', R): lambda t: (0, 720 * (1 - ease(t, 0, 1.3)), 0), ('wing_{s}', R): lambda t: (0, 0, 70 * (1 - ease(t, 1, 1.5))), ('body', P): lambda t: (0, -7 * hump(t, .95, 1.1, 1.5), 0)}), .05)
    A['stunned'] = clip(2, True, merge(alive(math.pi), {('body', P): lambda t: (0, -10, 0), ('body', R): lambda t: (6, 0, 8 * S(math.pi * t)), ('leg_{s}', R): lambda t: (-58, 0, 16), ('leg_{s}_low', R): lambda t: (30, 0, 0), ('neck', R): lambda t: (22, 0, 18 * S(math.pi * t + .6)), ('head', R): lambda t: (10, 20 * S(math.pi * 2 * t), 0), ('vane', R): lambda t: (0, 180 * t, 10), ('wing_{s}', R): lambda t: (0, 0, 26)}), .1)
    A['death'] = clip(3, False, {('root', R): lambda t: (0, 900 * ease(t, 0, 1.6), 84 * ease(t, 1.5, 2)), ('root', P): lambda t: (0, 4 * hump(t, 1.9, 2.1, 2.3), 0), ('root', Z): lambda t: [max(.02, 1 - ease(t, 2.6, 3))] * 3, ('wing_{s}', R): lambda t: (0, 0, 80 * hold(t, 0, .4, 1.6, 2.2)), ('neck', R): lambda t: (30 * ease(t, 1.5, 2), 0, 0)}, .05)
    return a, A

# ---------------------------------------------------------------- Curfew: a moth who puts the lights out
def curfew():
    a = Sculpt({**BASE, 'fur': ('fur', ramp('17101f 2a1f38 433453 614d70 857090 ac9ab2 d4c8d4')), 'ruff': ('fur', ramp('6c5c58 98887c c0b09c e0d2ba f4ead6 fffcf0')), 'dusk': ('fur', ramp('100c20 1e1838 322a58 4a407a 6a5f9c 938abc c0badc')), 'rust': ('fur', ramp('34100c 5c2010 8c3a18 bc6024 e08c40 f8c07c')), 'black': ('fur', ramp('06050c 0e0c18 1a1828 2a283c 403e56')),
                'glow': ('glow', ramp('a8580c d88818 fcb838 ffdc78 fff6cc')), 'eye': ('eye', ramp('100808 501410 b43820 f07848 ffd0a0')), 'horn2': ('horn', ramp('1a1420 302638 4c3e54 705e74 9a889a')), 'lash': ('fur', ramp('3a2c40 5c4a60 86707f b49ca0 dcc8c0'))})
    a.bone('root'); a.bone('body', 'root', (0, 40, 0)); a.bone('chest', 'body', (0, 42, -4)); a.bone('head', 'chest', (0, 46, -15)); a.bone('abd', 'body', (0, 38, 8)); a.bone('abd2', 'abd', (0, 30, 18)); a.bone('tongue', 'head', (0, 42, -22))
    a.body('chest', [(0, 41, 6, 15, 15), (0, 42, -3, 19, 18), (0, 44, -11, 15, 15)], 'fur'); a.body('abd', [(0, 38, 7, 14, 14), (0, 32, 15, 15, 14), (0, 27, 21, 13, 13)], 'fur', t=-.3); a.body('abd2', [(0, 28, 20, 13, 12), (0, 18, 27, 9, 9), (0, 10, 31, 5, 5)], 'fur', t=-.5)
    # A lamp burns inside: every light she ate shows through the rings.
    for b, y, z, w in (('abd', 35, 12, 15.4), ('abd', 29.6, 18, 15), ('abd2', 23.4, 23.4, 12.8), ('abd2', 17, 27.2, 10)): [a.box(b, [-w / 2, y - 1.4, z - w / 2], [w, 2.4, w], 'glow', [40, 0, 0], t=-.4), a.box(b, [-w / 2 + 1.2, y - 1.2, z - w / 2 - .6], [w - 2.4, 2, w + 1.2], 'glow', [40, 0, 0], t=.2)]
    # A white ruff, as thick as an opera coat.
    for r, (rad, y, z, l, n) in enumerate(((8, 47, -11, 9, 12), (10, 45, -6, 11, 14), (11, 43, 0, 11, 14))):
        for k in range(n): g = k * TAU / n + r * .2; x, yy = rad * S(g), y + rad * .8 * C(g); a.horn('chest', [(x * .7, y + rad * .56 * C(g), z), (x, yy, z - 1.6 + r), (x * 1.34, y + rad * 1.06 * C(g) - 2, z + 3 + r)], 5.4, 2.6, 'ruff', .7, t=.25 * (k % 2) - .25 * r)
    # Head: huge lamp-black eyes that hold two small flames, and feather feelers.
    a.body('head', [(0, 46, -13, 10, 10), (0, 46, -19, 10.6, 10), (0, 44.6, -22.6, 7, 7)], 'fur', t=.3); a.box('head', [3.2, 43.2, -24], [5, 7, 7.4], 'black', [0, -22, 0], both=True); a.box('head', [3.9, 42.6, -22.8], [5, 8, 5.4], 'black', [0, -22, 0], both=True, t=.5); a.box('head', [5.2, 45.4, -24.8], [2, 2.8, 1.6], 'glow', [0, -22, 0], both=True); a.box('head', [7.4, 48, -22], [1.4, 1.4, 1.4], 'glow', [0, -22, 0], both=True, t=.8)
    a.lock('head', (0, 51.6, -21.4), 7, 5, 'ruff', [-20, 0, 0], t=.3); a.horn('tongue', arc((0, 42, -23), (0, -.5, -1), (0, -1, 1), 8, 2.4), 1.8, 1, 'horn2')
    a.bone('feel_{s}', 'head', (3.4, 51, -19))
    pts = [(3.4, 51, -19), (7, 58, -22), (12.6, 64, -23), (19, 67, -21), (25, 66.6, -17)]; a.horn('feel_{s}', pts, 1.7, .9, 'lash')
    for i in range(13):
        u = .12 + i * .068; q = u * 4; j = min(3, int(q)); p = lerp(pts[j], pts[j + 1], q - j); l = 8.4 * S(math.pi * min(1, .25 + u * .8)); a.bar('feel_{s}', p, (p[0] + l * .5, p[1] - l * .9, p[2] - 1), 1, .5, 'lash', t=.5); a.bar('feel_{s}', p, (p[0] - l * .45, p[1] + l * .7, p[2] - 1), 1, .5, 'lash', t=.9)
    # Wings like a night street: dark tiles, a rust border, and an eye on each that is a lit window.
    a.bone('wing_{s}', 'chest', (7, 47, -4)); a.bone('hind_{s}', 'chest', (7, 42, 2))
    def sheet(b, org, rays, z, mat, edge):
        for i, ((g0, l0), (g1, l1)) in enumerate(zip(rays, rays[1:])):
            g = (g0 + g1) / 2; l = (l0 + l1) / 2; w = 2 * l * math.sin(math.radians(abs(g1 - g0)) / 2) * 1.14; n = 5
            for k in range(n):
                u0, u1 = k / n, (k + 1) / n; ww = max(3.4, w * (u0 + u1) / 2 * 1.08); m = edge if k == n - 1 else 'black' if k == 3 and i % 2 else mat
                a.box(b, [org[0] + l * u0 - .3, org[1] - ww / 2, z + .12 * i + .1 * (k % 2)], [l / n + .6, ww, .9], m, [0, 0, g], org, t=.35 * ((i + k) % 2) - .1 * k)
            a.box(b, [org[0], org[1] - .6, z - .5 + .12 * i], [l * .9, 1.2, 1.6], 'horn2', [0, 0, g], org, t=.3)
    O = (7, 47, -4); sheet('wing_{s}', O, [(62, 50), (46, 58), (30, 62), (14, 58), (-2, 48), (-18, 36)], -4, 'dusk', 'rust'); H = (7, 42, 2); sheet('hind_{s}', H, [(-4, 36), (-22, 42), (-40, 44), (-58, 42), (-76, 34)], 1, 'fur', 'rust')
    for b, org, g, d, r in (('wing_{s}', O, 26, 38, 8.4), ('hind_{s}', H, -40, 27, 6)):
        c = (org[0] + d * C(math.radians(g)), org[1] + d * S(math.radians(g))); z = org[2] - 1.4 if b[0] == 'w' else org[2] - 2
        for k, (rr, m, tt) in enumerate(((r, 'rust', 0), (r * .8, 'black', 0), (r * .56, 'glow', -.3), (r * .26, 'black', 0))):
            for q in range(2): a.box(b, [c[0] - rr * .92, c[1] - rr * .92, z - .25 * k], [rr * 1.84, rr * 1.84, .6], m, [0, 0, 45 * q], (c[0], c[1], z), t=tt)
    for i, (z, reach) in enumerate(((-9, 7), (-4, 10), (1, 12))): a.horn('chest', [(6, 36, z), (6 + reach * .8, 30, z - 4), (4 + reach * .6, 21, z - 2), (5 + reach * .6, 17, z - 6)], 3, 1.2, 'horn2', both=True)
    # ---- moves. She never touches the ground.
    A = {}
    def air(per, amp=30, up=14):
        w = TAU / per; return {('wing_{s}', R): lambda t: (0, up + amp * S(w * t), 0), ('hind_{s}', R): lambda t: (0, up * .7 + amp * .8 * S(w * t - .7), 0), ('body', P): lambda t: (0, -2.4 * S(w * t), 0), ('feel_{s}', R): lambda t: (5 * S(w * t), 0, 4 * S(w * t + 1)), ('abd', R): lambda t: (4 * S(w * t - 1), 0, 0), ('abd2', R): lambda t: (6 * S(w * t - 1.6), 0, 0)}
    A['idle'] = clip(1.2, True, air(1.2), .06); A['walk'] = clip(.8, True, merge(air(.8, 36), {('body', R): lambda t: (16, 0, 0), ('head', R): lambda t: (-12, 0, 0)}), .04)
    act = lambda l, ch: clip(l, False, merge(air(l / max(1, round(l / .9))), ch), .05)
    A['lunge'] = act(1.3, {('body', R): lambda t: (-30 * hump(t, 0, .42, .62) + 44 * hold(t, .5, .66, .95, 1.2), 0, 0), ('body', P): lambda t: (0, 6 * hump(t, 0, .42, .62), 9 * hump(t, 0, .42, .62)), ('wing_{s}', R): lambda t: (0, -40 * hump(t, 0, .42, .6) + 64 * hold(t, .5, .66, .95, 1.2), 0), ('hind_{s}', R): lambda t: (0, -30 * hump(t, 0, .42, .6) + 52 * hold(t, .5, .66, .95, 1.2), 0), ('tongue', R): lambda t: (-50 * hold(t, .5, .66, .9, 1.1), 0, 0)})     # .65 to .95
    A['dust'] = act(1.8, {('body', R): lambda t: (-26 * hold(t, .1, .5, 1.3, 1.7), 0, 0), ('wing_{s}', R): lambda t: (0, 10 + 46 * S(t * 22) * hold(t, .3, .6, 1.3, 1.6), 0), ('hind_{s}', R): lambda t: (0, 8 + 38 * S(t * 22 - .8) * hold(t, .3, .6, 1.3, 1.6), 0)})     # .6 to 1.3
    op = lambda t: hold(t, .1, .7, 2, 2.4)
    A['stare'] = act(2.5, {('wing_{s}', R): lambda t: (0, (14 + 30 * S(TAU * t / .83)) * (1 - op(t)) - 6 * op(t), 8 * op(t)), ('hind_{s}', R): lambda t: (0, 10 * (1 - op(t)) - 6 * op(t), -6 * op(t)), ('body', R): lambda t: (-16 * op(t), 0, 0), ('root', Z): lambda t: [1 + .14 * op(t)] * 3, ('head', R): lambda t: (20 * op(t), 0, 0)})     # counts from 1.2 to 2.0
    A['snuff'] = act(1.9, {('body', R): lambda t: (34 * hold(t, .1, .5, 1.3, 1.7), 0, 0), ('wing_{s}', R): lambda t: (0, 14 + 58 * hold(t, .1, .6, 1.3, 1.7) + 8 * S(t * 12), 0), ('hind_{s}', R): lambda t: (0, 10 + 46 * hold(t, .1, .6, 1.3, 1.7), 0), ('tongue', R): lambda t: (-70 * hold(t, .2, .6, 1.2, 1.6), 0, 0), ('tongue', Z): lambda t: [1 + .9 * hold(t, .2, .6, 1.2, 1.6)] * 3, ('abd', Z): lambda t: [1 + .2 * hump(t, .9, 1.3, 1.9)] * 3})     # 1.2
    A['blackout'] = act(3, {('wing_{s}', R): lambda t: (0, 14 + 62 * hold(t, .1, .8, 2.1, 2.3) - 50 * hump(t, 2.1, 2.35, 2.9), 0), ('hind_{s}', R): lambda t: (0, 10 + 54 * hold(t, .1, .8, 2.1, 2.3) - 40 * hump(t, 2.1, 2.35, 2.9), 0), ('abd', Z): lambda t: [1 + .4 * hump(t, .3, 2.1, 2.4)] * 3, ('abd2', Z): lambda t: [1 + .4 * hump(t, .3, 2.1, 2.4)] * 3, ('body', P): lambda t: (0, 10 * hold(t, .1, 1.6, 2.2, 2.8), 0)})     # 2.3
    A['arrive'] = clip(2, False, merge(air(1), {('root', P): lambda t: (0, 150 * (1 - ease(t, 0, 1.6)), 0), ('root', R): lambda t: (0, 400 * (1 - ease(t, 0, 1.6)), 0)}), .05)
    A['stunned'] = clip(2, True, {('body', P): lambda t: (0, -27, 0), ('body', R): lambda t: (10, 0, 6 * S(math.pi * t)), ('wing_{s}', R): lambda t: (0, 8 + 4 * S(math.pi * 3 * t), -34), ('hind_{s}', R): lambda t: (0, 10 + 4 * S(math.pi * 3 * t + 1), 26), ('head', R): lambda t: (12, 18 * S(math.pi * t), 0), ('feel_{s}', R): lambda t: (30, 0, -20 + 8 * S(TAU * t)), ('abd', R): lambda t: (40, 0, 0), ('abd2', R): lambda t: (24, 0, 0)}, .1)
    A['death'] = clip(3, False, {('body', P): lambda t: (0, -27 * ease(t, .2, 1.4), 0), ('root', R): lambda t: (0, 500 * ease(t, 0, 1.5), 0), ('wing_{s}', R): lambda t: (0, 20 + 30 * S(t * 30) * (1 - ease(t, .8, 1.6)) + 50 * ease(t, 1.5, 2.2), -30 * ease(t, .6, 1.5)), ('hind_{s}', R): lambda t: (0, 20 + 26 * S(t * 30 - 1) * (1 - ease(t, .8, 1.6)) + 40 * ease(t, 1.5, 2.2), 26 * ease(t, .6, 1.5)), ('abd', R): lambda t: (40 * ease(t, .5, 1.5), 0, 0), ('root', Z): lambda t: [max(.02, 1 - ease(t, 2.5, 3))] * 3}, .05)
    return a, A

def lantern(lit):
    """A street lamp on a stub of post. She puts it out, a tap lights it again."""
    def build():
        a = Sculpt({'iron': IRON, 'pane': ('glow', ramp('b0600c e09420 ffc848 ffe894 fffbe0')) if lit else ('plate', ramp('14161c 20242c 30363f 464e58 626c76')), 'stone': ('plate', ramp('24262b 363a40 4c5158 686e74 888e92 aab0b2'))})
        a.bone('root'); a.bone('lamp', 'root', (0, 12, 0)); a.box('root', [-5, 0, -5], [10, 3, 10], 'stone'); a.box('root', [-3.6, 3, -3.6], [7, 2, 7], 'stone', [0, 45, 0], t=.3); a.box('root', [-1.4, 4, -1.4], [2.8, 8, 2.8], 'iron')
        a.box('lamp', [-3.4, 12, -3.4], [6.8, 1.6, 6.8], 'iron', t=.4); a.box('lamp', [-3, 13.4, -3], [6, 8, 6], 'pane'); [a.box('lamp', [x - .7, 13, z - .7], [1.4, 9, 1.4], 'iron') for x in (-3.2, 3.2) for z in (-3.2, 3.2)]
        a.box('lamp', [-4.6, 21.4, -4.6], [9.2, 1.6, 9.2], 'iron', t=.5); a.box('lamp', [-3.2, 22.8, -3.2], [6.4, 2.2, 6.4], 'iron', t=.2); a.box('lamp', [-1.2, 24.6, -1.2], [2.4, 2.6, 2.4], 'iron', t=.7)
        return a, {'idle': clip(3, True, {('lamp', R): lambda t: (0, 0, 2 * S(TAU * t / 3))}, .1)}
    return build

# ---------------------------------------------------------------- Cumulonimbaa: a ram with a thunderstorm for a fleece
WOOL = 5
def cumulonimbaa():
    a = Sculpt({**BASE, 'wool': ('fur', ramp('545c70 7a8498 a2abbc c6cdd8 e2e6ec f6f8fa ffffff')), 'storm': ('fur', ramp('23283a 363e54 4e586e 6a758a 8c96a8 b0b8c6')), 'skin': ('fur', ramp('3a2428 5c3a3c 845856 ae7c74 d2a494 eccabc')), 'face': ('fur', ramp('14141c 22232e 343643 4c4e5c 6a6c7a 8e909c')), 'horn': ('horn', ramp('2c2014 503c22 7c6038 a88852 d0b47c f0dcb0')), 'volt': ('glow', ramp('1a78b0 3ab0e0 80dcfa c8f4ff ffffff')), 'hoof': ('horn', ramp('0e1018 1c1f2a 30343f 4a4e58')), 'gold': GOLD, 'eye': ('eye', ramp('302000 9a6c08 f0c030 ffe884 fffbe0'))})
    a.bone('root'); a.bone('body', 'root', (0, 30, 0)); a.bone('head', 'body', (0, 40, -20)); a.bone('jaw', 'head', (0, 35, -30)); a.bone('tail', 'body', (0, 34, 20))
    # Under it all a thin pink sheep, which hopes nobody finds out.
    a.body('body', [(0, 32, 20, 11, 12), (0, 31, 8, 15, 16), (0, 32, -8, 16, 18), (0, 35, -18, 12, 14)], 'skin'); [a.lock('body', (x, 25, z), 4, 4, 'skin', [0, x * 9, 0], t=.3) for x in (-5, 0, 5) for z in (-6, 4, 12)]
    # Five banks of cloud, which the game takes away one by one.
    import random; rng = random.Random(7)
    banks = {0: [(0, 50, -12, 25, 17, 21), (9, 45, -16, 17, 17, 17), (-9, 45, -16, 17, 17, 17)], 1: [(0, 51, 6, 27, 18, 22), (10, 46, 12, 17, 16, 18), (-10, 46, 12, 17, 16, 18)], 2: [(14, 36, 0, 14, 20, 22), (14, 33, -12, 12, 17, 15), (14, 33, 12, 12, 17, 15)], 3: [(-14, 36, 0, 14, 20, 22), (-14, 33, -12, 12, 17, 15), (-14, 33, 12, 12, 17, 15)], 4: [(0, 39, 22, 23, 23, 15), (0, 24, 2, 21, 9, 30), (0, 34, -22, 19, 20, 11)]}
    for i, puffs in banks.items():
        b = f'wool{i}'; a.bone(b, 'body', (0, 32, 0))
        for x, y, z, w, h, l in puffs:
            a.box(b, [x - w / 2, y - h / 2, z - l / 2], [w, h, l], 'wool', ragged=1, t=(y - 38) * .07); a.box(b, [x - w * .42, y - h * .58, z - l * .42], [w * .84, h * 1.16, l * .84], 'wool', [0, 20, 0], t=(y - 38) * .07 + .3); a.box(b, [x - w * .58, y - h * .4, z - l * .4], [w * 1.16, h * .8, l * .8], 'wool', [0, -12, 0], t=(y - 38) * .07 - .2)
            for k in range(5): g = rng.random() * TAU; q = rng.random() * 1.2 - .5; r = 5 + rng.random() * 4; px, py, pz = x + w * .5 * S(g), y + h * .5 * q, z + l * .5 * C(g); a.box(b, [px - r / 2, py - r / 2, pz - r / 2], [r, r, r], 'storm' if py < 34 else 'wool', [rng.random() * 50, rng.random() * 90, 0], t=(y - 36) * .06 + .5 * rng.random())
        x, y, z, w, h, l = puffs[0]; s = 1 if x >= 0 else -1; q = (x + s * w * .6, y + 3, z - 6); [a.bar(b, (q[0], q[1] - 4 * k, q[2] + 5 * (k % 2)), (q[0] + .3 * s, q[1] - 4 * (k + 1), q[2] + 5 * ((k + 1) % 2)), 1.4, 1.4, 'volt', .3) for k in range(3)]
    # Long black face, sleepy gold eyes and horns that go round one and a half times.
    a.body('head', [(0, 42, -18, 11, 13), (0, 42, -25, 12, 13), (0, 38, -32, 9, 10), (0, 35.6, -36, 8, 7)], 'face'); a.box('head', [-3.2, 36.6, -40.4], [6.4, 3.4, 1.6], 'nose'); a.bar('jaw', (0, 34, -28), (0, 32.4, -37), 6.4, 3, 'face', t=-.4); eyes(a, 'head', 6.4, 42, -29, 3, 'eye', 'nose', -14); a.box('head', [3.6, 45.2, -30.4], [4.4, 2, 5], 'face', [12, -14, -8], both=True, t=.6)
    for x, y, z, r in ((0, 51, -22, 9), (4.6, 49.6, -24, 6.4), (-4.6, 49.6, -24, 6.4), (0, 48.4, -27, 6)): a.box('head', [x - r / 2, y - r / 2, z - r / 2], [r, r, r], 'wool', [20, 30, 10], ragged=1, t=1); a.box('head', [x - r * .4, y - r * .4, z - r * .4], [r * .8, r * .8, r * .8], 'wool', [0, 10, 40], t=1.1)
    a.horn('head', [(5, 47, -22), (11, 50, -20), (16, 47, -16), (18, 40, -14), (18, 33, -18), (19, 30, -25), (21, 33, -31), (23, 38, -31), (24, 40, -27)], 7.4, 2.4, 'horn', both=True); [a.box('head', [x - 2.9, y - 2.9, z - 2.9], [5.8, 5.8, 5.8], 'gold', r, both=True) for x, y, z, r in ((15.6, 47.4, -16.4, [0, 0, 40]), (18.2, 33.2, -18, [20, 0, 0]))]; a.box('head', [6, 40, -21], [8, 3, 4], 'face', [0, -10, -24], both=True)
    for c in a.by['head']['cubes'] + a.by['jaw']['cubes']:
        for key in ('origin', 'pivot'):
            if key in c: c[key][2] -= 7
    a.bar('body', (5, 27, -24), (-5, 27, -24), 2, 2, 'gold'); a.box('body', [-3, 21, -27], [6, 6, 5], 'gold', t=.4); a.box('body', [-1, 20, -25.6], [2, 2, 2], 'nose')
    a.body('tail', [(0, 35, 20, 6, 6), (0, 32, 27, 7, 7)], 'wool', t=.6)
    limbs(a, ((8, 26, -12), (8.6, 14, -11), (8.6, 4, -12), 6, 4.4), ((8, 26, 13), (8.6, 14, 16), (8.6, 4, 14), 6.4, 4.4), ('skin', 'face', 'hoof'), (6, 5, 6.6), 0)
    # ---- moves
    A = {}; banked = [f'wool{i}' for i in range(WOOL)]
    def alive(w, amp=1.): return merge({('tail', R): lambda t: (0, 18 * S(4 * w * t), 0)}, {(b, Z): (lambda i: lambda t: [1 + .035 * amp * S(w * t + i * 1.3)] * 3)(i) for i, b in enumerate(banked)}, {(b, P): (lambda i: lambda t: (0, .8 * amp * S(w * t + i), 0))(i) for i, b in enumerate(banked)})
    gait = lambda v, k: {(f'leg_{e}{s_}', R): (lambda ph: lambda t: (k * S(v * t + ph), 0, 0))(ph) for e, s_, ph in (('f', 'l', 0), ('f', 'r', math.pi), ('b', 'l', math.pi), ('b', 'r', 0))} | {(f'leg_{e}{s_}_low', R): (lambda ph, m: lambda t: (m * k * 1.3 * max(0, C(v * t + ph)), 0, 0))(ph, 1) for e, s_, ph in (('f', 'l', 0), ('f', 'r', math.pi), ('b', 'l', math.pi), ('b', 'r', 0))}
    A['idle'] = clip(3, True, merge(alive(TAU / 3), {('head', R): lambda t: (4 * S(TAU * t / 3), 12 * S(TAU * t / 3 + 1), 0), ('jaw', R): lambda t: (0, 10 * S(TAU * 2 * t), 0)}), .1)
    v = TAU / .8; A['walk'] = clip(.8, True, merge(alive(v), gait(v, 26), {('head', R): lambda t: (5 * S(2 * v * t), 0, 0), ('body', P): lambda t: (0, abs(S(v * t)) * 1.6, 0)}), .04)
    act = lambda l, ch: clip(l, False, merge(alive(TAU / l), ch), .05)
    A['butt'] = act(1.2, {('body', P): lambda t: (0, 0, 7 * hump(t, 0, .4, .58) - 10 * hump(t, .44, .6, 1.1)), ('head', R): lambda t: (34 * hold(t, .05, .4, .65, 1), 0, 0), ('body', R): lambda t: (-8 * hump(t, 0, .4, .58) + 8 * hump(t, .44, .6, 1.1), 0, 0), ('leg_f{s}', R): lambda t: (16 * hump(t, 0, .4, .58) - 24 * hump(t, .44, .6, 1.1), 0, 0), ('leg_b{s}', R): lambda t: (-16 * hump(t, 0, .4, .58) + 24 * hump(t, .44, .6, 1.1), 0, 0)})     # .6
    A['paw'] = act(1.2, {('leg_fl', R): lambda t: (-44 * max(0, S(TAU * t / .5)), 0, 0), ('leg_fl_low', R): lambda t: (60 * max(0, S(TAU * t / .5)), 0, 0), ('head', R): lambda t: (30 * ease(t, .1, .5), 0, 0), ('body', R): lambda t: (6 * ease(t, .1, .5), 0, 0)})
    v2 = TAU / .4; A['charge'] = clip(.4, True, merge(alive(v2, 1.6), gait(v2, 46), {('head', R): lambda t: (36, 0, 0), ('body', P): lambda t: (0, 3 * abs(S(v2 * t)), 0), ('body', R): lambda t: (5 * S(v2 * t), 0, 0)}), .04)
    A['bleat'] = act(3.2, {('head', R): lambda t: (26 * hold(t, .1, .5, 2, 2.4) - 30 * hold(t, 2.2, 2.5, 2.8, 3.1), 0, 4 * S(50 * t) * hold(t, .5, 2.2, 2.7, 3)), ('jaw', R): lambda t: (30 * hold(t, 2.2, 2.45, 2.8, 3.1) + 16 * hump(t, 0, .2, .6), 0, 0), ('body', P): lambda t: (.5 * S(70 * t) * hold(t, .4, 2.3, 2.5, 2.7), -3 * hold(t, .2, .7, 2.3, 2.6), 0), **{(b, Z): (lambda t: [1 + .2 * ease(t, .3, 2.4) * (1 - ease(t, 2.5, 2.9))] * 3) for b in banked}})     # 2.5
    A['hail'] = act(2.2, {('body', P): lambda t: (0, 3 * abs(S(TAU * t / .55)) * hold(t, .1, .4, 1.8, 2.1), 0), ('body', R): lambda t: (0, 0, 9 * S(TAU * t / .275) * hold(t, .1, .4, 1.8, 2.1)), ('head', R): lambda t: (0, 0, -9 * S(TAU * t / .275) * hold(t, .1, .4, 1.8, 2.1))})     # shakes from .4 to 1.8
    A['bounce'] = act(1.7, {('body', P): lambda t: (0, -8 * hump(t, 0, .35, .55) - 7 * hump(t, 1.2, 1.32, 1.65), 0), ('leg_f{s}', R): lambda t: (40 * hump(t, .5, .8, 1.25), 0, 0), ('leg_b{s}', R): lambda t: (-40 * hump(t, .5, .8, 1.25), 0, 0), ('head', R): lambda t: (-14 * hump(t, .5, .8, 1.25) + 16 * hump(t, 1.2, 1.3, 1.6), 0, 0), **{(b, Z): (lambda t: [1 + .1 * hump(t, 1.2, 1.35, 1.7), 1 - .16 * hump(t, 1.2, 1.3, 1.6), 1 + .1 * hump(t, 1.2, 1.35, 1.7)]) for b in banked}})     # off .5, down 1.25
    A['regrow'] = act(1.6, {('body', P): lambda t: (0, -4 * hump(t, .1, .7, 1.2), 0), ('head', R): lambda t: (-20 * hold(t, .2, .6, 1.1, 1.5), 0, 0), **{(b, Z): (lambda t: [1 + .35 * hump(t, .5, .95, 1.5)] * 3) for b in banked}})
    A['arrive'] = clip(2, False, merge(alive(TAU / 2), {('root', P): lambda t: (0, 120 * (1 - ease(t, 0, 1.2)) ** 2, 0), **{(b, Z): (lambda t: [1 + .7 * (1 - ease(t, .6, 1.6))] * 3) for b in banked}, ('body', P): lambda t: (0, -7 * hump(t, 1.1, 1.25, 1.6), 0)}), .05)
    A['stunned'] = clip(2, True, merge(alive(math.pi, .6), {('body', P): lambda t: (0, -16, 0), ('body', R): lambda t: (0, 0, 5 * S(math.pi * t)), ('leg_f{s}', R): lambda t: (-74, 0, 18), ('leg_b{s}', R): lambda t: (74, 0, 18), ('head', R): lambda t: (18, 14 * S(math.pi * 2 * t), 10 * S(math.pi * t)), ('jaw', R): lambda t: (14, 0, 0)}), .1)
    A['death'] = clip(3, False, merge(alive(TAU / 3), {('body', R): lambda t: (0, 0, 88 * ease(t, .3, 1)), ('body', P): lambda t: (0, -18 * ease(t, .4, 1), 0), ('leg_f{s}', R): lambda t: (14 * S(t * 20) * hump(t, .8, 1.2, 1.8), 0, 0), ('root', Z): lambda t: [max(.02, 1 - ease(t, 2.6, 3))] * 3, **{(b, P): (lambda i: lambda t: (0, 0, 0) if t < .9 else ((i - 2) * 8 * ease(t, .9, 2.6), 60 * ease(t, .9, 2.8), 0))(i) for i, b in enumerate(banked)}}), .07)
    return a, A

def tuft():
    a = Sculpt({'wool': ('fur', ramp('545c70 7a8498 a2abbc c6cdd8 e2e6ec f6f8fa ffffff')), 'volt': ('glow', ramp('1a78b0 3ab0e0 80dcfa c8f4ff ffffff'))}); a.bone('root'); a.bone('puff', 'root', (0, 0, 0))
    for x, y, z, r in ((0, 6, 0, 14), (7, 4.6, 3, 9), (-7, 5, -2, 10), (2, 4, -7, 9), (-3, 4.4, 7, 9), (1, 12, 1, 9)): a.box('puff', [x - r / 2, max(0, y - r * .4), z - r / 2], [r, r * .8, r], 'wool', [0, x * 7, 0], ragged=1, t=(y - 6) * .12); a.box('puff', [x - r * .42, max(.3, y - r * .46), z - r * .42], [r * .84, r * .92, r * .84], 'wool', [0, 40 + z * 5, 0], t=(y - 6) * .12 + .3)
    for p in ([(-9, 12, -6), (-4, 9, -9), (-5, 6, -10), (2, 3, -12)], [(8, 11, 5), (10, 7, 2), (8, 5, 6)]): a.horn('puff', p, 1.4, 1, 'volt')
    return a, {'idle': clip(2, True, {('puff', Z): lambda t: [1 + .05 * S(math.pi * t), 1 + .05 * S(math.pi * t + 1), 1 + .05 * S(math.pi * t)]}, .1)}

# ---------------------------------------------------------------- The Raccoonteur: a bandit in a coat full of other people's things
def raccoonteur():
    a = Sculpt({**BASE, 'grey': ('fur', ramp('1e1e24 34343c 50505a 70707a 92929a b6b6bc dadade')), 'black': ('fur', ramp('08080c 12121a 20202a 30303c 444450')), 'pale': ('fur', ramp('7c746c a49c90 c8c0b2 e4ded0 f8f4ea')), 'coat': ('fur', ramp('2c1a10 442a18 5e3c22 7c5430 9c7044 be946a')), 'lining': ('fur', ramp('3c0a14 6c1422 9c2434 c84450 ec9088')), 'hat': ('fur', ramp('14180f 24301c 384a2c 50663e 6e8456 94a87a')), 'sack': ('fur', ramp('54442c 7a6642 a28a5c c4ae7e e0cea4 f4ead0')), 'gold': GOLD, 'iron': IRON, 'gem': ('glow', ramp('0c6c3c 1ca45c 58dc94 a8f8cc ecfff4')), 'eye': ('eye', ramp('2c1a04 8c5c0c f0b428 ffe070 fffbd0'))})
    a.bone('root'); a.bone('body', 'root', (0, 18, 2)); a.bone('chest', 'body', (0, 32, 0)); a.bone('head', 'chest', (0, 43, -3)); a.bone('jaw', 'head', (0, 44, -11)); a.bone('hat', 'head', (0, 55, -3)); a.bone('tail', 'body', (0, 18, 8)); a.bone('tail2', 'tail', (0, 15, 24)); a.bone('tail3', 'tail2', (0, 21, 38)); a.bone('sack', 'chest', (-6, 38, 7))
    # A pear of a body in a coat that was made for somebody taller.
    for y, w, d, t in ((14, 21, 18, 0), (20, 22, 19, .2), (26, 20, 17, .4)): a.box('body', [-w / 2, y, 1 - d / 2], [w, 7, d], 'grey', t=t); a.box('body', [-w * .36, y, -d / 2 - 1], [w * .72, 7, d + 4], 'grey', t=t); a.box('body', [-w * .28, y + .4, -d / 2 - 2], [w * .56, 6.4, 3], 'pale', t=t - .2)
    for y, w, d in ((31, 18, 15), (36, 15, 13)): a.box('chest', [-w / 2, y, .6 - d / 2], [w, 6.6, d], 'grey', t=.4); a.box('chest', [-w * .28, y, -d / 2 - .8], [w * .56, 6.4, 3], 'pale')
    for k in range(7):
        g = math.radians(-129 + k * 43); x, z = 11.4 * S(g), 1.4 - 10 * C(g); a.box('body', [x - 4.4, 7 + .8 * (k % 2), z - .8], [8.8, 20, 1.6], 'coat', [-7 * C(g), -math.degrees(g), 7 * S(g)], (x, 27, z), t=.4 * (k % 2)) if abs(k - 3) > 0 else None; x, z = 10 * S(g), .6 - 8.6 * C(g)
        if k != 3: a.box('chest', [x - 4, 26, z - .8], [8, 16, 1.6], 'coat', [0, -math.degrees(g), 0], (x, 30, z), t=.4 * (k % 2) + .2)
    a.box('chest', [2.6, 25, -10], [4.6, 15, 1.4], 'lining', [4, -24, -7], both=True); a.box('chest', [3.4, 37, -8.6], [7, 6, 6], 'coat', [10, -20, -18], both=True, t=.9); a.box('body', [2, 8, -11], [1.2, 18, 7], 'lining', [0, 0, -6], both=True)
    for k, (x, y, m) in enumerate(((5.2, 31, 'gold'), (5.8, 27, 'iron'), (-5.2, 30, 'iron'), (-5.8, 26, 'gold'))): a.box('chest', [x - 1, y - 4, -11.6], [2, 4.4, 1.2], m, [0, 0, 8 * (-1) ** k]); a.box('chest', [x - 1.5, y - 5.6, -12], [3, 3, 1.4], m, [0, 0, 45], t=.4)
    # Head: the mask came with him.
    a.body('head', [(0, 48, 3, 13, 12), (0, 48.6, -3, 16, 14), (0, 47.6, -8, 13, 11)], 'grey'); a.body('head', [(0, 45.8, -8, 9, 7), (0, 45, -14, 6, 5)], 'pale', t=.3); a.box('head', [-1.8, 46, -18.4], [3.6, 3, 2.4], 'nose'); a.bar('jaw', (0, 42.8, -7), (0, 42.4, -14), 6, 2, 'pale', t=-.6); a.box('jaw', [1.6, 43.4, -14], [1, 1.6, 1], 'horn'); a.box('jaw', [-2.6, 43.4, -14], [1, 1.6, 1], 'gold')
    a.box('head', [1.4, 46.6, -11], [7, 5, 4], 'black', [0, -24, -14], both=True); a.box('head', [5.6, 44.6, -8], [4, 4.6, 7], 'black', [0, -10, -20], both=True); a.box('head', [3, 48, -12.2], [3, 2.8, 1.6], 'eye', [0, -18, 0], both=True, slit=1); a.box('head', [2.2, 51.4, -11], [7, 2, 3.6], 'pale', [0, -20, -16], both=True, t=.5)
    a.lock('head', (8.4, 46, -3), 6, 8, 'pale', [0, -70, 12], both=True); a.lock('head', (8, 46, 1), 6, 8, 'grey', [0, -60, 14], both=True)
    a.bone('ear_{s}', 'head', (6.4, 54, -1)); a.box('ear_{s}', [3.4, 53, -2], [6, 7, 2.4], 'grey', [0, -10, -24]); a.box('ear_{s}', [4.4, 53.6, -2.8], [4, 5, 1.2], 'pale', [0, -10, -24]); a.box('ear_{s}', [4, 59, -1.8], [4, 2, 2], 'pale', [0, -10, -24], t=.8)
    for k in range(4): a.box('hat', [-9.4, 54.4, -12.4], [18.8, 1.4, 18.8], 'hat', [3, 45 * k / 2, 0], (0, 55, -3), t=.2 * (k % 2))
    a.box('hat', [-5.6, 55.4, -8.6], [11.2, 6.6, 11.2], 'hat', [3, 0, 0]); a.box('hat', [-5, 55.4, -9.2], [10, 6, 12.4], 'hat', [3, 0, 0], t=.2); a.box('hat', [-5.9, 56, -9.4], [11.8, 2, 12.8], 'lining', [3, 0, 0]); a.horn('hat', [(5.6, 57, -2), (9, 64, 3), (8.6, 70, 9), (5, 74, 15)], 2.6, 1.6, 'pale', .4, t=.5); a.box('hat', [-2, 55.8, -10.4], [4, 2.6, 1.2], 'gold')
    # Arms with quick fingers, one of them on the sack.
    a.bone('arm_{s}', 'chest', (9, 39, -1)); a.bone('arm_{s}_low', 'arm_{s}', (14, 29, -4)); a.leg('arm_{s}', (9.4, 41, -1), (14, 29, -4), 7.4, 7.6, 'coat', t=.3); a.leg('arm_{s}_low', (14, 30, -4), (14, 20, -12), 6, 6, 'coat'); a.box('arm_{s}_low', [10.4, 19.4, -14.6], [7.2, 3, 7.2], 'lining', [30, 0, 0]); a.box('arm_{s}_low', [11.4, 15.6, -15.6], [5.2, 5, 4.6], 'black', [30, 0, 0], t=.6)
    for k in range(4): a.horn('arm_{s}_low', [(11.6 + k * 1.6, 17, -16), (11.2 + k * 1.9, 14, -19), (11.4 + k * 1.8, 11.4, -19.6)], 1.5, .8, 'black', t=.8)
    a.bone('dagger', 'arm_r_low', (-14, 15, -16)); a.bar('dagger', (-14, 15, -13), (-14, 15, -18), 1.8, 1.8, 'sack'); a.box('dagger', [-16.6, 14, -19.4], [5.2, 2, 1.4], 'gold'); a.horn('dagger', [(-14, 15, -19), (-14, 15, -26), (-14, 16.4, -32)], 3, 1, 'iron', .5, t=.6)
    for x, y, z, r in ((-10, 36, 15, 17), (-12, 30, 16, 19), (-10, 41, 13, 12)): a.box('sack', [x - r / 2, y - r * .42, z - r / 2 + 2], [r, r * .84, r * .8], 'sack', t=(y - 34) * .06); a.box('sack', [x - r * .4, y - r * .5, z - r * .4 + 2], [r * .8, r, r * .7], 'sack', [0, 20, 0], t=(y - 34) * .06)
    a.horn('sack', [(-9, 46, 12), (-6, 49, 6), (-2, 47, 1)], 5, 3, 'sack', t=.4); a.box('sack', [-20, 28, 22], [6, 6, 1.4], 'lining', [0, -10, 12]); a.box('sack', [-15, 46, 12], [3, 6, 3], 'gold', [10, 0, 30]); a.box('sack', [-10, 47, 15], [3, 3, 3], 'gem', [20, 45, 0]); a.box('sack', [-6.6, 45, 15], [4, 5, 1.4], 'gold', [0, 20, -14])
    # The tail, ring by ring.
    for b, pts, k0 in (('tail', [(0, 17, 8), (0, 15, 14), (0, 14, 20), (0, 15, 26)], 0), ('tail2', [(0, 15, 25), (0, 17, 32), (0, 21, 38)], 1), ('tail3', [(0, 21, 37), (0, 27, 42), (0, 34, 44), (0, 40, 43)], 1)):
        for k in range(len(pts) - 1): w = (9, 11, 12, 13, 12.6, 11.4, 9.4, 6)[{'tail': 0, 'tail2': 3, 'tail3': 5}[b] + k]; a.body(b, [(*pts[k], w, w), (*pts[k + 1], w, w)], 'black' if (k + k0) % 2 else 'grey', t=.3)
    a.bone('leg_{s}', 'body', (6, 15, 1)); a.leg('leg_{s}', (6, 16, 1), (6.6, 4, 1), 8, 8.4, 'black', t=.3); a.box('leg_{s}', [3, 0, -8], [7.4, 4, 12], 'black', t=.6); [a.horn('leg_{s}', [(4.4 + k * 2.3, 1.6, -8), (4.4 + k * 2.3, .8, -10.6)], 1.3, .7, 'claw') for k in range(3)]
    # ---- moves
    A = {}
    def alive(w): return {('tail', R): lambda t: (0, 10 * S(w * t), 0), ('tail2', R): lambda t: (0, 14 * S(w * t - .8), 0), ('tail3', R): lambda t: (4 * S(w * t), 16 * S(w * t - 1.6), 0), ('ear_l', R): lambda t: (0, 0, 10 * max(0, S(3 * w * t)) ** 6), ('ear_r', R): lambda t: (0, 0, -10 * max(0, S(3 * w * t + 2)) ** 6), ('chest', Z): lambda t: [1 + .015 * S(w * t)] * 3}
    lhold = {('arm_l', R): lambda t: (-30, 0, 14), ('arm_l_low', R): lambda t: (-50, 20, 0)}
    A['idle'] = clip(3, True, merge(alive(TAU / 3), lhold, {('head', R): lambda t: (2 * S(TAU * t / 3), 22 * (hold(t, .5, .7, 1.1, 1.3) - hold(t, 1.8, 2, 2.4, 2.6)), 0), ('arm_r', R): lambda t: (-20, 0, 4 * S(TAU * t / 3)), ('dagger', R): lambda t: (360 * ease(t, .4, 1), 0, 0)}), .1)
    v = TAU / .6; A['walk'] = clip(.6, True, merge(alive(v / 2), lhold, {('body', R): lambda t: (12, 0, 4 * S(v * t)), ('body', P): lambda t: (0, 1.6 * abs(S(v * t)), 0), ('leg_l', R): lambda t: (38 * S(v * t), 0, 0), ('leg_r', R): lambda t: (-38 * S(v * t), 0, 0), ('arm_r', R): lambda t: (30 * S(v * t) - 10, 0, 0), ('head', R): lambda t: (-12, 0, 0), ('sack', R): lambda t: (4 * S(2 * v * t), 0, 0)}), .03)
    act = lambda l, ch: clip(l, False, merge(alive(TAU / 1.5), lhold, ch), .05)
    A['stab'] = act(1.3, {('body', R): lambda t: (0, 30 * hump(t, 0, .35, .5) - 34 * hump(t, .4, .55, .8) + 26 * hump(t, .7, .9, 1.2), 0), ('arm_r', R): lambda t: (-50 * hump(t, 0, .35, .5) - 48 * hump(t, .4, .55, .85) - 52 * hump(t, .7, .9, 1.2), 50 * hump(t, 0, .35, .5) - 30 * hump(t, .7, .9, 1.2), 0), ('leg_r', R): lambda t: (-30 * hump(t, .4, .55, 1.2), 0, 0), ('head', R): lambda t: (0, -20 * hump(t, 0, .35, .5), 0)})     # .55 and .9
    A['sack'] = act(1.8, {('body', R): lambda t: (-22 * hump(t, 0, .6, .85) + 34 * hump(t, .75, .95, 1.5), 0, 0), ('sack', R): lambda t: (70 * hump(t, .1, .6, .8) - 170 * hold(t, .7, .95, 1.1, 1.6), 0, 0), ('sack', P): lambda t: (6 * hold(t, .7, .95, 1.1, 1.6), 10 * hump(t, .1, .7, .9) - 12 * hold(t, .8, .95, 1.1, 1.6), -14 * hold(t, .7, .95, 1.1, 1.6)), ('arm_{s}', R): lambda t: (-150 * hump(t, .1, .6, .85) - 70 * hold(t, .8, .95, 1.1, 1.6), 0, 0), ('body', P): lambda t: (0, 4 * hump(t, .5, .75, .95), 0)})     # .95
    A['throw'] = act(1.4, {('body', R): lambda t: (-10 * hump(t, 0, .4, .6) + 14 * hump(t, .5, .7, 1.1), 24 * hump(t, 0, .4, .6) - 20 * hump(t, .5, .7, 1.1), 0), ('arm_r', R): lambda t: (-170 * hump(t, 0, .4, .62) - 70 * hump(t, .55, .7, 1.1), 0, 0), ('dagger', Z): lambda t: [1 - .98 * hold(t, .66, .7, 1.1, 1.3)] * 3})     # .7
    A['vanish'] = act(1, {('root', R): lambda t: (0, 900 * ease(t, .2, .9), 0), ('root', Z): lambda t: [1 - .97 * ease(t, .5, .95)] * 3, ('hat', P): lambda t: (0, 6 * hump(t, .3, .6, 1), 0), ('arm_{s}', R): lambda t: (-160 * ease(t, .1, .4), 0, 0)})
    A['pop'] = act(1.3, {('root', Z): lambda t: [.1 + .9 * ease(t, 0, .2)] * 3, ('root', P): lambda t: (0, 14 * hump(t, 0, .25, .5), 0), ('arm_{s}', R): lambda t: (-150 * hold(t, 0, .2, .4, .6), 0, 30 * hold(t, 0, .2, .4, .6)), ('hat', P): lambda t: (0, 12 * hump(t, .1, .35, .6), 0), ('body', R): lambda t: (24 * hump(t, .35, .5, 1), 0, 0)})     # .5
    A['laugh'] = act(1.8, {('head', R): lambda t: (-24 * hold(t, .1, .3, 1.4, 1.7) + 5 * S(t * 26) * hold(t, .1, .3, 1.4, 1.7), 0, 0), ('jaw', R): lambda t: (20 * hold(t, .1, .3, 1.4, 1.7) * (.6 + .4 * S(t * 26)), 0, 0), ('body', P): lambda t: (0, abs(S(t * 13)) * hold(t, .1, .3, 1.4, 1.7), 0), ('arm_r', R): lambda t: (-70 * hold(t, .1, .3, 1.4, 1.7), 50 * hold(t, .1, .3, 1.4, 1.7), 0)})
    A['arrive'] = clip(2, False, merge(alive(math.pi), lhold, {('root', P): lambda t: (0, -60 * (1 - ease(t, .1, .7)) + 12 * hump(t, .5, .8, 1.1), 0), ('root', R): lambda t: (0, 360 * ease(t, .3, 1.1), 0), ('hat', P): lambda t: (0, 14 * hump(t, .7, 1, 1.4), 0)}), .05)
    A['stunned'] = clip(2, True, merge(alive(math.pi), {('body', P): lambda t: (0, -11, 0), ('body', R): lambda t: (-8, 0, 7 * S(math.pi * t)), ('leg_{s}', R): lambda t: (-80, 0, 16), ('head', R): lambda t: (14, 18 * S(math.pi * 2 * t), 12 * S(math.pi * t)), ('arm_{s}', R): lambda t: (-10, 0, 24), ('hat', R): lambda t: (18, 0, 20), ('hat', P): lambda t: (-2, 0, -2)}), .1)
    A['death'] = clip(3, False, merge(alive(TAU / 3), {('body', R): lambda t: (-88 * ease(t, .4, 1), 0, 0), ('body', P): lambda t: (0, 8 * hump(t, .1, .4, .8) - 10 * ease(t, .5, 1), 8 * ease(t, .4, 1)), ('sack', P): lambda t: (0, 40 * hump(t, .2, .8, 1.6), 30 * ease(t, .2, 1.4)), ('hat', P): lambda t: (0, 40 * hump(t, .2, .8, 1.8), 30 * ease(t, .2, 1.8)), ('hat', R): lambda t: (400 * ease(t, .2, 1.8), 0, 0), ('root', Z): lambda t: [max(.02, 1 - ease(t, 2.6, 3))] * 3}), .06)
    return a, A

def barrel():
    a = Sculpt({'wood': ('bark', ramp('2a190e 452b18 634224 825b34 a27848 c29a66')), 'dark': ('bark', ramp('160d08 26180e 3a2616 503722 6a4c30')), 'hoop': IRON, 'mark': ('plate', ramp('6c1422 9c2434 c84450 ec9088'))}); a.bone('root'); a.bone('keg', 'root', (0, 0, 0))
    for k in range(4):
        for y, h, w in ((0, 5, 13), (5, 10, 15.6), (15, 5, 13)): a.box('keg', [-w / 2, y, -w * .3], [w, h, w * .6], 'wood', [0, 45 * k, 0], (0, y, 0), t=.3 * (k % 2))
        for y, w in ((2, 14), (7, 16.2), (12, 16.2), (17, 14)): a.box('keg', [-w / 2, y, -w * .3], [w, 1.5, w * .6], 'hoop', [0, 45 * k, 0], (0, y, 0), t=.2 * (k % 2))
        a.box('keg', [-5.6, 19.4, -3.4], [11.2, 1.2, 6.8], 'dark', [0, 45 * k, 0], (0, 19, 0))
    a.box('keg', [-2.6, 8.4, -8.4], [5.2, 3, 1], 'mark', [0, 0, 45]); a.box('keg', [-2.6, 8.4, -8.5], [5.2, 3, 1], 'mark', [0, 0, -45])
    return a, {'idle': clip(1, True, {('keg', R): lambda t: (0, 0, 2.4 * S(TAU * t))}, .05)}

# ---------------------------------------------------------------- Moomentum: the cow who can't wait
def moomentum():
    a = Sculpt({**BASE, 'hide': ('fur', ramp('2a100c 481c14 6c2e1e 90442a b0623c cc8a5c e6bc92')), 'cream': ('fur', ramp('6c6074 948a98 b8b0ba d8d2d8 f0ecee ffffff')), 'pink': ('fur', ramp('5c2c40 8c4a60 b87088 dc9cac f6ccd4')), 'gold': GOLD, 'glass': ('glow', ramp('1c6c8c 3ca4c4 7cd8ec c4f4fc ffffff')), 'sand': ('glow', ramp('a86c10 dc9c24 fccc50 ffe898 fffbe0')), 'dial': ('plate', ramp('a89c88 ccc2ac e8e0cc f8f4e6 ffffff')), 'ink': ('plate', ramp('08060e 14101e 241e32 382f4a')), 'eye': ('eye', ramp('0c2c3c 1c6c8c 54c8e4 b0f0fc ffffff'))})
    a.bone('root'); a.bone('body', 'root', (0, 30, 0)); a.bone('head', 'body', (0, 40, -20)); a.bone('jaw', 'head', (0, 36, -32)); a.bone('bell', 'body', (0, 27, -24)); a.bone('tail', 'body', (0, 40, 22)); a.bone('tail2', 'tail', (0, 28, 27)); a.bone('hour', 'head', (0, 50, -32.4)); a.bone('minute', 'head', (0, 50, -32.6)); a.bone('glass', 'body', (0, 48, 6))
    a.body('body', [(0, 33, 22, 17, 18), (0, 32, 12, 22, 22), (0, 32, 0, 23, 22), (0, 34, -12, 22, 23), (0, 37, -19, 15, 17)], 'hide')
    for x, y, z, w, h, l, r in ((11.2, 32, 4, 1.4, 13, 12, 20), (11, 36, -11, 1.4, 9, 10, -14), (9.4, 36, 15, 1.4, 11, 8, 40), (-11.2, 34, 8, 1.4, 15, 10, -20), (-11.2, 30, -6, 1.4, 10, 13, 10), (-9.6, 38, 17, 1.4, 8, 7, 30)): a.box('body', [x - w / 2, y - h / 2, z - l / 2], [w, h, l], 'cream', [r, 0, 0]); a.box('body', [x - w / 2 - .1, y - h * .35, z - l * .36], [w + .2, h * .7, l * .72], 'cream', [r + 45, 0, 0], t=.3)
    a.body('body', [(0, 21, 14, 11, 7), (0, 20, 8, 9, 6)], 'pink'); [a.bar('body', (x, 18, z), (x, 15, z), 1.8, 1.8, 'pink', t=-.4) for x in (-3, 3) for z in (9, 14)]; [a.fringe('body', 10.6, 24 + .4 * k, -16 + k * 9, -7 + k * 9, 7, 'hide', 10, t=-.6) for k in range(4)]
    # Where other cows have a back she has an hourglass, and it runs both ways.
    for x in (-7.4, 7.4):
        for z in (-3, 15): a.horn('glass', [(x, 42, z), (x * 1.1, 52, z), (x, 65, z)], 2, 2, 'gold')
    for y in (43, 65): a.box('glass', [-9, y, -4.8], [18, 2.4, 21.6], 'gold'); a.box('glass', [-7, y - .6, -6], [14, 3.6, 24], 'gold', t=.3)
    for y, r in ((46, 12), (49.4, 9.4), (52.4, 6), (54.4, 3.6), (56.6, 6), (59.6, 9.4), (62.6, 12)): a.box('glass', [-r / 2, y - 1.6, 6 - r / 2], [r, 3.4, r], 'glass', [0, 0, 0], t=-.6); a.box('glass', [-r / 2, y - 1.5, 6 - r / 2], [r, 3.2, r], 'glass', [0, 45, 0], t=-.2)
    for y, r in ((45.6, 13), (48, 9), (62.4, 9)): a.box('glass', [-r / 2, y - 1, 6 - r / 2], [r, 2.4, r], 'sand', [0, 22, 0])
    a.box('glass', [-.8, 49, 5.2], [1.6, 12, 1.6], 'sand', t=.6)
    # Head: the forehead is a clock, and it is always a quarter past.
    a.body('head', [(0, 43, -17, 13, 14), (0, 44, -25, 14, 15), (0, 41, -31, 11, 12)], 'hide', t=.2); a.body('head', [(0, 38.6, -32, 11, 9), (0, 37.4, -37, 12, 8)], 'pink'); [a.box('head', [x - 1, 38, -41.8], [2, 2, 1.2], 'ink') for x in (-3, 3)]; a.bar('jaw', (0, 34.6, -29), (0, 33.4, -37), 8, 3.4, 'pink', t=-.6)
    for k in range(4): a.box('head', [-6.2, 47.4, -31.4], [12.4, 5.2, 2.4], 'gold', [0, 0, 45 * k], (0, 50, -30)); a.box('head', [-5, 48, -32], [10, 4, 2.4], 'dial', [0, 0, 45 * k], (0, 50, -30))
    for k in range(4): g = k * TAU / 4; a.box('head', [3.9 * S(g) - .5, 50 + 3.9 * C(g) - .5, -32.3], [1, 1, .5], 'ink')
    a.box('hour', [-.6, 49.6, -32.8], [1.2, 3, .5], 'ink'); a.box('minute', [-.4, 49.6, -33.1], [.8, 4.6, .5], 'ink'); eyes(a, 'head', 7, 43, -28, 3, 'eye', 'ink', -14); a.box('head', [4, 46.4, -29.4], [4, 1.6, 4.6], 'hide', [8, -14, -10], both=True, t=.7)
    a.bone('ear_{s}', 'head', (7, 46, -20)); a.box('ear_{s}', [7, 43.4, -22], [10, 4.4, 2.6], 'hide', [0, 20, -16], (7, 46, -20)); a.box('ear_{s}', [8, 43.8, -22.8], [8, 3, 1], 'pink', [0, 20, -16], (7, 46, -20)); a.horn('head', [(5, 50, -20), (12, 53, -20), (17, 57, -22), (18.4, 63, -25), (16, 67, -28)], 5, 1.8, 'horn', both=True); a.box('head', [10.4, 50, -22.8], [3, 5.4, 5.4], 'gold', [0, 0, 24], both=True)
    for x, t in ((-3, 0), (0, .5), (3, .2)): a.lock('head', (x, 56, -24 - .3 * abs(x)), 4.6, 6, 'cream', [-30, x * 4, 0], t=t)
    for k in range(9): g = math.radians(-120 + k * 30); a.box('body', [10.4 * S(g) - 2, 31 - 4 * C(g) - 1.4, -18 - 5 * C(g) - 1.4], [4, 2.8, 2.8], 'gold', [0, -math.degrees(g), 0])
    a.box('bell', [-4.6, 17.4, -28], [9.2, 8, 8], 'gold', t=.3); a.box('bell', [-3.4, 25, -27], [6.8, 2.4, 6], 'gold'); a.box('bell', [-5.6, 16, -29], [11.2, 2, 10], 'gold', t=.7); a.box('bell', [-1.4, 14, -25.4], [2.8, 3, 2.8], 'ink'); a.box('bell', [-2, 19.4, -28.6], [4, 4, 1], 'glass')
    a.horn('tail', [(0, 40, 22), (0, 36, 27), (0, 28, 27)], 3, 2.2, 'hide'); a.horn('tail2', [(0, 28, 27), (0, 20, 26)], 2.2, 2, 'hide'); a.body('tail2', [(0, 20, 26, 5, 5), (0, 13, 26, 4, 4)], 'cream')
    limbs(a, ((8, 27, -13), (8.8, 14, -12), (8.8, 4, -13), 7.4, 5), ((8, 28, 15), (9, 14, 18), (9, 4, 16), 8, 5), ('hide', 'cream', 'ink'), (7, 5, 7.6), 0)
    # ---- moves
    A = {}
    def alive(w): return {('tail', R): lambda t: (0, 0, 16 * S(w * t)), ('tail2', R): lambda t: (0, 0, 22 * S(w * t - .8)), ('ear_l', R): lambda t: (0, 0, 14 * max(0, S(2 * w * t)) ** 5), ('ear_r', R): lambda t: (0, 0, -14 * max(0, S(2 * w * t + 2)) ** 5), ('bell', R): lambda t: (8 * S(2 * w * t), 0, 5 * S(w * t)), ('body', Z): lambda t: [1 + .012 * S(w * t)] * 3}
    hands = lambda l, turns: {('minute', R): lambda t: (0, 0, 360 * turns * t / l), ('hour', R): lambda t: (0, 0, 360 * (1 if turns > 0 else -1) * t / l)}
    hd = (('f', 'l', 0), ('f', 'r', math.pi), ('b', 'l', math.pi), ('b', 'r', 0))
    gait = lambda v, k: {(f'leg_{e}{s_}', R): (lambda ph: lambda t: (k * S(v * t + ph), 0, 0))(ph) for e, s_, ph in hd} | {(f'leg_{e}{s_}_low', R): (lambda ph: lambda t: (k * 1.3 * max(0, C(v * t + ph)), 0, 0))(ph) for e, s_, ph in hd}
    A['idle'] = clip(3, True, merge(alive(TAU / 3), hands(3, 1), {('head', R): lambda t: (3 * S(TAU * t / 3), 12 * S(TAU * t / 3 + 1), 0), ('jaw', R): lambda t: (0, 12 * S(TAU * 2 * t), 0)}), .1)
    v = TAU / .9; A['walk'] = clip(.9, True, merge(alive(v), hands(.9, 1), gait(v, 24), {('head', R): lambda t: (5 * S(2 * v * t), 0, 0), ('body', P): lambda t: (0, abs(S(v * t)) * 1.3, 0)}), .045)
    act = lambda l, ch: clip(l, False, merge(alive(TAU / l), hands(l, 2), ch), .05)
    A['gore'] = act(1.2, {('head', R): lambda t: (38 * hump(t, 0, .4, .56) - 44 * hump(t, .46, .62, 1), 0, 0), ('body', P): lambda t: (0, 0, 6 * hump(t, 0, .4, .56) - 9 * hump(t, .46, .62, 1.1)), ('leg_f{s}', R): lambda t: (14 * hump(t, 0, .4, .56) - 20 * hump(t, .46, .62, 1.1), 0, 0)})     # .6
    A['stomp'] = act(1.7, {('body', R): lambda t: (-34 * hold(t, .1, .55, .8, 1) + 6 * hump(t, .9, 1, 1.3), 0, 0), ('body', P): lambda t: (0, 6 * hold(t, .1, .55, .8, 1), 4 * hold(t, .1, .55, .8, 1)), ('leg_b{s}', R): lambda t: (34 * hold(t, .1, .55, .8, 1), 0, 0), ('leg_f{s}', R): lambda t: (-50 * hold(t, .1, .55, .8, 1), 0, 0), ('leg_f{s}_low', R): lambda t: (80 * hold(t, .1, .55, .8, 1), 0, 0), ('head', R): lambda t: (20 * hold(t, .1, .55, .8, 1), 0, 0)})     # 1.0
    A['milk'] = act(1.5, {('head', R): lambda t: (-30 * hump(t, 0, .5, .75) + 24 * hump(t, .6, .75, 1.2), 0, 0), ('jaw', R): lambda t: (26 * hold(t, .55, .7, 1, 1.2), 0, 0), ('body', R): lambda t: (-6 * hump(t, 0, .5, .75), 0, 0)})     # .75
    A['charge'] = clip(.45, True, merge(alive(TAU / .45), hands(.45, 1), gait(TAU / .45, 44), {('head', R): lambda t: (34, 0, 0), ('body', P): lambda t: (0, 2.6 * abs(S(TAU / .45 * t)), 0), ('body', R): lambda t: (4 * S(TAU / .45 * t), 0, 0)}), .045)
    A['paw'] = act(1.1, {('leg_fr', R): lambda t: (-44 * max(0, S(TAU * t / .5)), 0, 0), ('leg_fr_low', R): lambda t: (60 * max(0, S(TAU * t / .5)), 0, 0), ('head', R): lambda t: (30 * ease(t, .1, .5), 0, 0)})
    A['hurry'] = clip(6, False, merge(alive(TAU / 1.5), {('minute', R): lambda t: (0, 0, -2880 * ease(t, .3, 5.6)), ('hour', R): lambda t: (0, 0, -720 * ease(t, .3, 5.6)), ('head', R): lambda t: (-28 * hold(t, .1, .5, 1.1, 1.5) - 8 * hold(t, 1.2, 1.6, 5.4, 5.9), 0, 6 * S(3 * t) * hold(t, .1, .5, 5.4, 5.9)), ('jaw', R): lambda t: (28 * hold(t, .3, .5, 1.1, 1.4), 0, 0), ('glass', R): lambda t: (360 * ease(t, .4, 1.4), 0, 0), ('glass', P): lambda t: (0, 12 * hump(t, .3, .9, 1.5) + 2 * S(4 * t) * hold(t, 1.4, 1.6, 5.4, 5.8), 0), ('bell', R): lambda t: (34 * S(TAU * t / .5) * hold(t, .1, .3, 5.4, 5.8), 0, 0)}), .06)
    A['arrive'] = clip(2, False, merge(alive(math.pi), {('root', Z): lambda t: [.05 + .95 * ease(t, .1, 1)] * 3, ('root', R): lambda t: (0, -540 * (1 - ease(t, .1, 1.2)), 0), ('minute', R): lambda t: (0, 0, -1440 * ease(t, 0, 1.6)), ('glass', R): lambda t: (720 * ease(t, 0, 1.6), 0, 0)}), .05)
    A['stunned'] = clip(2, True, merge(alive(math.pi), hands(2, -3), {('body', P): lambda t: (0, -16, 0), ('body', R): lambda t: (0, 0, 5 * S(math.pi * t)), ('leg_f{s}', R): lambda t: (-74, 0, 18), ('leg_b{s}', R): lambda t: (74, 0, 18), ('head', R): lambda t: (18, 14 * S(math.pi * 2 * t), 10 * S(math.pi * t)), ('jaw', R): lambda t: (14, 0, 0), ('glass', R): lambda t: (0, 0, 8 * S(math.pi * t + 1))}), .1)
    A['death'] = clip(3, False, merge(alive(TAU / 3), hands(3, -6), {('body', R): lambda t: (0, 0, 88 * ease(t, .3, 1) - 88 * ease(t, 1.5, 1.8) + 88 * ease(t, 1.9, 2.3)), ('body', P): lambda t: (0, -18 * (ease(t, .4, 1) - ease(t, 1.5, 1.8) + ease(t, 1.9, 2.3)), 0), ('root', Z): lambda t: [max(.02, 1 - ease(t, 2.6, 3))] * 3}), .06)
    return a, A

# ---------------------------------------------------------------- Bill: a pelican, and he is overdue
def bill():
    a = Sculpt({**BASE, 'white': ('fur', ramp('6c7484 949cac b8c0cc d6dce4 eef2f6 ffffff')), 'grey': ('fur', ramp('22262e 383e4a 525a68 707a88 949ea8 bcc4cc')), 'bill': ('horn', ramp('7c3408 b05410 dc7c20 f4a040 fcc470 ffe4ac')), 'pouch': ('fur', ramp('8c3414 b85424 dc7c3c f0a460 fac890')), 'navy': ('fur', ramp('0a1024 141e3c 22305c 344680 4c62a4 7488c4')), 'bag': ('fur', ramp('2c180c 48290f 6a4018 8e5c28 b27e42 d4a66a')), 'paper': ('plate', ramp('a89878 ccbe9c e8dfc4 f8f4e4 ffffff')), 'red': ('plate', ramp('5c0c14 8c1a20 c03430 e86858 fcb0a0')), 'gold': GOLD, 'glass': ('glow', ramp('6cb4c4 a0dce4 d4f4f8 ffffff')), 'eye': ('eye', ramp('0c0a10 2c1c10 f0c448 fff0a0 ffffff'))})
    a.bone('root'); a.bone('body', 'root', (0, 20, 2)); a.bone('neck', 'body', (0, 34, -8)); a.bone('neck2', 'neck', (0, 46, -5)); a.bone('head', 'neck2', (0, 56, -9)); a.bone('jaw', 'head', (0, 54, -15)); a.bone('cap', 'head', (0, 62, -10)); a.bone('bag', 'body', (11, 30, 2)); a.bone('tail', 'body', (0, 24, 18))
    a.body('body', [(0, 24, 20, 10, 9), (0, 25, 12, 18, 17), (0, 27, 2, 23, 22), (0, 29, -7, 19, 19), (0, 32, -12, 12, 13)], 'white'); [a.lock('body', (x, 24 + abs(x) * .3, -15 + abs(x) * .5), 6, 8, 'white', [-14, -x * 3, 0], t=.5 - abs(x) * .06) for x in (-7, 0, 7)]
    a.body('neck', [(0, 32, -11, 11, 12), (0, 39, -9, 9, 9), (0, 46, -5, 8, 8)], 'white', t=.2); a.body('neck2', [(0, 45, -5, 8, 8), (0, 52, -6, 7.6, 7.6), (0, 57, -9, 8.4, 8)], 'white', t=.4); a.lock('neck2', (0, 57, -3), 7, 12, 'grey', [24, 0, 0], t=.6); a.lock('neck2', (0, 52, -1), 6, 10, 'grey', [20, 0, 0], t=.3)
    # A scarf of red tape.
    for k in range(4): a.box('neck', [-6, 37, -14.6], [12, 3.4, 11], 'red', [8, 45 * k, 0], (0, 38, -9), t=.3 * (k % 2))
    a.box('neck', [2, 25, -16.4], [4, 13, 1.2], 'red', [-6, -8, 6]); a.box('neck', [-4.6, 28, -16], [4, 10, 1.2], 'red', [-6, 8, -10], t=.4)
    a.body('head', [(0, 59, -6, 9, 9), (0, 59, -12, 10.4, 10), (0, 58, -16, 8, 8)], 'white', t=.4)
    for p, q, w, h in (((0, 57.6, -15), (0, 56, -28), 6.6, 3.4), ((0, 56, -27), (0, 53, -42), 5.4, 2.8)): a.bar('head', p, q, w, h, 'bill', .5); a.bar('head', (p[0], p[1] + h * .5, p[2]), (q[0], q[1] + h * .5, q[2]), 2, 1.2, 'bill', .5, t=.9)
    a.horn('head', [(0, 53, -41), (0, 51.6, -45), (0, 48.4, -46)], 4, 2, 'red', .7); a.bar('jaw', (0, 54.4, -15), (0, 51, -41), 5, 1.4, 'bill', t=-.5)
    for z, w, h, l in ((-16, 6, 8, 7), (-21.6, 7, 11, 7), (-27.6, 6.4, 10, 7), (-33.6, 5, 6, 7)): a.box('jaw', [-w / 2, 53.4 + (z + 15) * .12 - h, z - l / 2], [w, h, l], 'pouch', [8, 0, 0], t=(z + 24) * .03); a.box('jaw', [-w * .4, 52.4 + (z + 15) * .12 - h - 1, z - l * .4], [w * .8, h, l * .8], 'pouch', [8, 0, 0], t=-.4)
    for x, y, z, r in ((-1, 54, -23, 12), (2, 53.6, -28, -16), (0, 54.6, -20, 30)): a.box('jaw', [x - 2.6, y - 3, z - .4], [5.2, 5, .8], 'paper', [0, r, r * .6])
    a.box('head', [4.2, 58.4, -15.6], [2, 3.4, 3.4], 'eye', [0, -14, 0], both=True, slit=1); a.box('head', [4, 61, -16.4], [3, 1.6, 5], 'grey', [14, -14, -14], both=True)
    for k in range(4): a.box('head', [5.9, 57.2 + (k == 1) * 5, -17] if k < 2 else [5.9, 57.2, -17 + (k - 2) * 5], [1, 1, 6] if k < 2 else [1, 6, 1], 'gold', [0, -14, 0], both=True)
    a.bar('head', (5.4, 59.8, -18.4), (-5.4, 59.8, -18.4), 1, 1, 'gold')
    # The cap of an office that no longer exists.
    for k in range(4): a.box('cap', [-6, 62, -12.4], [12, 4.4, 5], 'navy', [-4, 45 * k, 0], (0, 62, -10), t=.2 * (k % 2)); a.box('cap', [-7.4, 65.6, -13], [14.8, 3, 6], 'navy', [-4, 45 * k, 0], (0, 62, -10), t=.5); a.box('cap', [-6.3, 62, -12.6], [12.6, 1.4, 5.4], 'gold', [-4, 45 * k, 0], (0, 62, -10))
    a.box('cap', [-5, 61.4, -20.6], [10, 1, 5.4], 'grey', [14, 0, 0], t=-.8); a.box('cap', [-2, 64, -17.4], [4, 4, 1.4], 'gold', [0, 0, 45])
    # A satchel with more letters than are good for anybody.
    a.box('bag', [10, 14, -6], [7, 15, 17], 'bag'); a.box('bag', [16.4, 20, -6.6], [1.4, 10, 18.2], 'bag', [0, 0, 5], t=.6); a.box('bag', [17.2, 19, .6], [1.2, 4, 4], 'gold'); a.bar('bag', (12, 29, 2), (-9, 42, -5), 3, 1.6, 'bag', t=.4); a.bar('bag', (-9, 42, -5), (-12, 30, 4), 3, 1.6, 'bag')
    for x, y, z, r in ((11, 29, -4, 14), (13, 30, 0, -10), (12, 29.4, 4, 20), (14, 30.6, 7, -6)): a.box('bag', [x, y - 1, z - 3], [1, 6, 6], 'paper', [r, 0, r * .5]); a.box('bag', [x + .7, y + 2, z - .8], [.6, 1.8, 1.8], 'red', [r, 0, r * .5])
    a.bone('wing_{s}', 'body', (10, 36, -4))
    for i in range(7): z = -5 + i * 4.2; l = 21 - abs(i - 2) * 1.8; a.box('wing_{s}', [10, 37 - l, z], [1.8, l, 5], 'grey' if i > 3 else 'white', [14 + i * 8, 0, 5], (11, 37, z + 2), t=.3 * (i % 2)); a.box('wing_{s}', [11.2, 37 - l * .5, z - .2], [1.4, l * .5, 5], 'white', [14 + i * 8, 0, 5], (11, 37, z + 2), t=.5 + .2 * (i % 2))
    a.box('wing_{s}', [9.4, 33.6, -8], [3.6, 5, 24], 'white', [10, 0, 5], t=.8)
    for k in range(5): g = (k - 2) * 15; a.box('tail', [-2.4, 24, 17], [4.8, 1, 13], 'grey' if k % 2 else 'white', [8, g, 0], (0, 24, 16))
    a.bone('leg_{s}', 'body', (6, 16, 2)); a.bone('leg_{s}_low', 'leg_{s}', (6.4, 9, 4)); a.leg('leg_{s}', (6, 18, 1), (6.4, 9, 4), 7, 7.6, 'white', t=-.3); a.leg('leg_{s}_low', (6.4, 9.6, 4), (6.4, 1, 2), 3, 3, 'bill')
    for g in (-26, 0, 26): q = math.radians(g); a.bar('leg_{s}_low', (6.4, 1, 3), (6.4 + S(q) * 12, .8, 3 - C(q) * 12), 2, 1.4, 'bill', t=.3)
    a.box('leg_{s}_low', [3, .3, -7], [6.8, .8, 10], 'bill', t=-.5); a.box('leg_{s}_low', [1.6, .3, -8.6], [9.6, .8, 5], 'bill', t=-.5)
    # ---- moves
    A = {}
    def alive(w): return {('tail', R): lambda t: (3 * S(w * t), 5 * S(2 * w * t), 0), ('bag', R): lambda t: (3 * S(w * t), 0, 2 * S(w * t)), ('cap', R): lambda t: (1.5 * S(w * t + 1), 0, 0), ('jaw', Z): lambda t: (1 + .04 * S(w * t), 1 + .06 * S(w * t), 1)}
    A['idle'] = clip(3, True, merge(alive(TAU / 3), {('head', R): lambda t: (4 * S(TAU * t / 3), 24 * (hold(t, .4, .6, 1, 1.2) - hold(t, 1.7, 1.9, 2.3, 2.5)), 0), ('jaw', R): lambda t: (8 * max(0, S(TAU * t / .75)) * hold(t, 2.3, 2.4, 2.8, 2.9), 0, 0), ('neck', R): lambda t: (2 * S(TAU * t / 3), 0, 0)}), .1)
    v = TAU / .7; A['walk'] = clip(.7, True, merge(alive(v), {('body', R): lambda t: (0, 5 * S(v * t), 9 * S(v * t)), ('head', R): lambda t: (0, -5 * S(v * t), -9 * S(v * t)), ('leg_l', R): lambda t: (34 * S(v * t), 0, 0), ('leg_r', R): lambda t: (-34 * S(v * t), 0, 0), ('leg_l_low', R): lambda t: (40 * max(0, -C(v * t)), 0, 0), ('leg_r_low', R): lambda t: (40 * max(0, C(v * t)), 0, 0), ('neck', P): lambda t: (0, 0, -2 * S(2 * v * t))}), .035)
    act = lambda l, ch: clip(l, False, merge(alive(TAU / 1.5), ch), .05)
    A['jab'] = act(1.2, {('neck', R): lambda t: (-30 * hump(t, 0, .35, .5) + 50 * hump(t, .4, .55, .95), 0, 0), ('neck2', R): lambda t: (-14 * hump(t, 0, .35, .5) + 24 * hump(t, .4, .55, .95), 0, 0), ('head', R): lambda t: (20 * hump(t, 0, .35, .5) - 40 * hump(t, .4, .55, .95), 0, 0), ('body', R): lambda t: (14 * hump(t, .4, .55, 1), 0, 0)})     # .55
    A['scoop'] = act(1.7, {('body', R): lambda t: (10 * hold(t, .1, .5, 1, 1.5), 60 * hump(t, 0, .6, .85) - 70 * hump(t, .7, .95, 1.5), 0), ('neck', R): lambda t: (56 * hold(t, .1, .5, 1, 1.5), 0, 0), ('head', R): lambda t: (-30 * hold(t, .1, .5, 1, 1.5), 0, 0), ('jaw', R): lambda t: (40 * hold(t, .2, .6, .95, 1.1), 0, 0), ('jaw', Z): lambda t: [1 + .25 * hold(t, .2, .6, 1, 1.4)] * 3})     # .85
    A['mail'] = act(4.6, {('neck', R): lambda t: sum_(t, (.7, 1.9, 3.1), lambda u: -34 * hump(u, -.55, -.15, .05) + 30 * hump(u, -.05, .1, .5)), ('jaw', R): lambda t: sum_(t, (.7, 1.9, 3.1), lambda u: 34 * hump(u, -.1, .08, .4)), ('head', R): lambda t: sum_(t, (.7, 1.9, 3.1), lambda u: -14 * hump(u, -.55, -.15, .05)), ('body', R): lambda t: sum_(t, (.7, 1.9, 3.1), lambda u: 8 * hump(u, -.05, .1, .5))})     # spits at .7, 1.9 and 3.1
    A['stamp'] = act(1.7, {('body', P): lambda t: (0, -6 * hump(t, 0, .35, .55) - 6 * hump(t, 1.2, 1.3, 1.6), 0), ('wing_{s}', R): lambda t: (0, 0, (60 + 30 * S(t * 24)) * hold(t, .4, .55, 1.1, 1.3)), ('leg_{s}', R): lambda t: (30 * hump(t, .45, .8, 1.25), 0, 0), ('neck', R): lambda t: (-20 * hump(t, .5, .8, 1.2) + 20 * hump(t, 1.2, 1.3, 1.6), 0, 0)})     # off .5, down 1.25
    A['flap'] = act(2.2, {('wing_{s}', R): lambda t: (0, -20 * hold(t, .1, .4, 1.7, 2), (70 + 40 * S(TAU * t / .36)) * hold(t, .1, .4, 1.7, 2)), ('body', R): lambda t: (-16 * hold(t, .1, .4, 1.7, 2), 0, 0), ('neck', R): lambda t: (14 * hold(t, .1, .4, 1.7, 2), 0, 0), ('cap', P): lambda t: (0, 1.4 * abs(S(t * 16)) * hold(t, .1, .4, 1.7, 2), 0)})     # .5 to 1.7
    A['arrive'] = clip(2, False, merge(alive(math.pi), {('root', P): lambda t: (0, 170 * (1 - ease(t, 0, 1.2)), 90 * (1 - ease(t, 0, 1.2))), ('wing_{s}', R): lambda t: (0, 0, (80 + 30 * S(t * 16)) * (1 - ease(t, 1.2, 1.6))), ('leg_{s}', R): lambda t: (-30 * (1 - ease(t, 1, 1.3)), 0, 0), ('body', P): lambda t: (0, -5 * hump(t, 1.15, 1.3, 1.7), 0)}), .05)
    A['stunned'] = clip(2, True, merge(alive(math.pi), {('body', P): lambda t: (0, -11, 0), ('body', R): lambda t: (0, 0, 6 * S(math.pi * t)), ('leg_{s}', R): lambda t: (-64, 0, 18), ('neck', R): lambda t: (26, 0, 16 * S(math.pi * t)), ('head', R): lambda t: (16, 16 * S(math.pi * 2 * t), 0), ('jaw', R): lambda t: (22, 0, 0), ('wing_{s}', R): lambda t: (0, 0, 34), ('cap', R): lambda t: (10, 0, 22)}), .1)
    A['death'] = clip(3, False, merge(alive(TAU / 3), {('body', R): lambda t: (-88 * ease(t, .4, 1), 0, 0), ('body', P): lambda t: (0, 8 * hump(t, .1, .4, .8) - 10 * ease(t, .5, 1), 8 * ease(t, .4, 1)), ('cap', P): lambda t: (0, 40 * hump(t, .2, .8, 1.8), -26 * ease(t, .2, 1.8)), ('wing_{s}', R): lambda t: (0, 0, 76 * ease(t, .3, .9)), ('jaw', R): lambda t: (30 * ease(t, .5, 1), 0, 0), ('root', Z): lambda t: [max(.02, 1 - ease(t, 2.6, 3))] * 3}), .06)
    return a, A
def sum_(t, marks, f): return (sum(f(t - m) for m in marks), 0, 0)

def parcel():
    a = Sculpt({'card': ('bark', ramp('5c3c1c 7e562c a07442 c0945e dab480 eed2a8')), 'tape': ('plate', ramp('5c0c14 8c1a20 c03430 e86858 fcb0a0')), 'paper': ('plate', ramp('a89878 ccbe9c e8dfc4 f8f4e4')), 'ink': ('plate', ramp('14101e 241e32 382f4a')), 'fuse': ('glow', ramp('c84c0c f08c20 fccc54 fff4b0'))}); a.bone('root'); a.bone('box', 'root', (0, 7, 0))
    a.box('box', [-7, 0, -6], [14, 13, 12], 'card'); a.box('box', [-7.4, 5, -6.4], [14.8, 2.6, 12.8], 'tape'); a.box('box', [-1.4, -.3, -6.5], [2.8, 13.6, 13], 'tape', t=.3); a.box('box', [2, 8, -6.9], [4.4, 3.6, .8], 'paper'); a.box('box', [2.8, 9, -7.1], [2.8, .8, .6], 'ink'); [a.box('box', [x, 13, -2], [5, 2.4, 4], 'tape', [0, 0, r], t=.6) for x, r in ((-5, 20), (0, -20))]; a.bar('box', (5, 13, 3), (7, 17, 4), 1, 1, 'ink'); a.box('box', [6, 16.4, 3], [2, 2, 2], 'fuse')
    return a, {'idle': clip(.8, True, {('box', R): lambda t: (360 * t / .8, 0, 0)}, .05)}

# ---------------------------------------------------------------- Knightmare: a chess knight as tall as a house, white on one side and black on the other
def knightmare():
    a = Sculpt({**BASE, 'white': ('plate', ramp('6e6250 968a72 beb294 ddd3b8 f1ead6 fbf8ec ffffff')), 'black': ('plate', ramp('08070c 121019 1f1b2a 302a3e 463e56 665d78 958ca6')), 'felt': ('fur', ramp('0e2a1c 164430 226046 34805e 52a27c 84c6a2')), 'gold': GOLD,
                'eye': ('eye', ramp('5a1404 a8340c f0782c ffbe60 fff0c0')), 'rune': ('glow', ramp('7a2a08 c8581a ff9a3c ffd080 fff4d8'))})
    a.bone('root'); a.bone('body', 'root', (0, 4, 0)); a.bone('neck', 'body', (0, 37, 2)); a.bone('head', 'neck', (0, 66, -2)); a.bone('jaw', 'head', (0, 62, -14)); a.bone('ear_{s}', 'head', (4, 76, 0)); a.bone('crown', 'head', (0, 84, -2)); a.bone('pawn_{s}', 'root', (30, 26, -8))
    def half(bone, o, s, rot=(0, 0, 0), piv=None, **k):
        """A box that is white on his left and black on his right."""
        for m, mat in ((1, 'white'), (-1, 'black')): a.box(bone, [0 if m > 0 else -s[0] / 2, o[1], o[2]], [s[0] / 2, s[1], s[2]], mat, rot, piv or (0, o[1] + s[1] / 2, o[2] + s[2] / 2), **k)
    def disc(bone, y, h, r, mat=None, **k):
        for x, z in ((1, .42), (.92, .7), (.7, .92), (.42, 1)):
            o, s = [-r * x, y, -r * z], [2 * r * x, h, 2 * r * z]
            if mat: a.box(bone, o, s, mat, **k)
            else: half(bone, o, s, **k)
    def trunk(bone, pts, **k):
        for p, q in zip(pts, pts[1:]):
            w, h = (p[3] + q[3]) / 2, (p[4] + q[4]) / 2
            for fw, fh in ((.66, 1), (1, .62), (.86, .84)):
                for m, mat in ((1, 'white'), (-1, 'black')): a.bar(bone, (m * w * fw / 4, p[1], p[2]), (m * w * fw / 4, q[1], q[2]), w * fw / 2, h * fh, mat, 1, **k)
    # The foot of the piece: felt below, turned rings, a gold band of small squares.
    disc('body', 0, 2, 20, 'felt'); disc('body', 2, 6, 21); disc('body', 8, 2, 19, t=.8); disc('body', 10, 3, 17, 'gold'); disc('body', 13, 4, 18); disc('body', 17, 6, 14.6); disc('body', 23, 7, 12.4); disc('body', 30, 3, 15, t=.4); disc('body', 33, 2.4, 16.4, 'gold'); disc('body', 35.4, 3, 14)
    for k in range(16):
        g = k * TAU / 16; x, z = 20.6 * S(g), -20.6 * C(g); a.box('body', [x - 2, 3, z - 1], [4, 4, 2], 'black' if (k % 2) else 'white', [0, -math.degrees(g), 0], t=.5)
    for k in range(8): g = k * TAU / 8 + .2; a.box('body', [13.6 * S(g) - 1, 18.4, -13.6 * C(g) - 1.6], [2, 3, 2], 'rune', [0, -math.degrees(g), 0])
    # Neck and head of a horse, cut from two stones.
    trunk('neck', [(0, 36, 2, 24, 25), (0, 46, 4.4, 21, 24), (0, 56, 4, 18, 21), (0, 66, 0, 16, 18)]); disc('neck', 41, 2.4, 13.4, 'gold')
    for y, z, l in ((72, 9.5, 9), (66, 12.6, 10), (59, 15, 10), (52, 16, 9), (46, 15.4, 7)):
        half('neck', [0, y - l, z - 3], [5, l, 6], [-24, 0, 0], (0, y, z), t=.6); half('neck', [0, y - l + 2, z + 1.6], [3, l - 3, 3.4], [-24, 0, 0], (0, y, z), t=1.2)
    trunk('head', [(0, 69, 4, 16, 17), (0, 71, -5, 16, 16), (0, 67, -15, 13, 13), (0, 62, -23, 11.4, 10)]); half('head', [0, 58, -28.4], [10.4, 8, 6], [18, 0, 0], t=.3); [a.box('head', [x - 1, 61, -29.4], [2, 2.2, 1.4], 'eye', [18, 0, 0], t=-1.5) for x in (-3, 3)]
    half('jaw', [0, 55.6, -24], [9, 4.4, 15], [14, 0, 0], t=-.5)
    for m, mat, o in ((1, 'white', 'black'), (-1, 'black', 'white')):
        q = (m * 8, 71, -10); a.box('head', [m * 8 - 1.2, 69.4, -12.4], [2.4, 4, 4.8], 'eye', [0, 0, 0], slit=0); a.box('head', [m * 8 - 1, 68.4, -13.4], [1.6, 6, 6.8], o, t=-1); a.box('head', [m * 7.8 - 1.6, 73, -14], [3.2, 2, 8.4], mat, [-14, 0, 0], t=.9)
        a.box('head', [m * 7 - 1, 62, -4], [2, 9, 9], mat, [30, 0, 0], t=.5); n = 'ear_l' if m > 0 else 'ear_r'; a.horn(n, [(m * 4.4, 75, 0), (m * 5.6, 82, -1), (m * 4.8, 88, -3)], 5, 1.4, mat, t=.4); a.box(n, [m * 5 - 1, 77, -3.6], [2, 6, 1.2], 'gold')
    for z, y in ((-4, 79), (1, 80.4), (6, 78)): half('head', [0, y - 5, z - 2.4], [4.4, 7, 5], [-20, 0, 0], t=1)
    # Bridle of gold, with a board of nine squares on the forehead.
    a.box('head', [-8.6, 66, -5.4], [17.2, 1.8, 2], 'gold', [0, 0, 0]); [a.box('head', [m * 8.2 - .8, 62, -18 + k * 4.4], [1.6, 1.8, 4.8], 'gold', [-28, 0, 0], t=.2) for m in (1, -1) for k in range(3)]; a.box('head', [-7, 62.6, -21.4], [14, 8.6, 2], 'gold', [-22, 0, 0], t=-.2)
    a.box('head', [-4.4, 72, -14.6], [8.8, 8.8, 1.6], 'gold', [-52, 0, 0], (0, 76, -12)); [a.box('head', [-3.6 + 2.4 * i, 72.8 + 2.4 * j, -15.2], [2.4, 2.4, 1.2], 'black' if (i + j) % 2 else 'white', [-52, 0, 0], (0, 76, -12), t=.6) for i in range(3) for j in range(3)]
    # The king he took stands on his brow, and turns.
    disc('crown', 84, 1.6, 4, 'gold'); a.box('crown', [-1.6, 85.4, -3.6], [3.2, 5, 3.2], 'rune'); disc('crown', 90, 1.6, 2.8, 'gold'); a.box('crown', [-.7, 91.4, -2.7], [1.4, 5, 1.4], 'gold', t=.6); a.box('crown', [-2, 93, -2.7], [4, 1.4, 1.4], 'gold', t=.6)
    # Two pawns do his hitting. Each has the colour of the other side.
    for n, m, mat in (('pawn_l', 1, 'black'), ('pawn_r', -1, 'white')):
        def ring(y, h, r, mt, **k): [a.box(n, [m * 30 - r * x, y, -8 - r * z], [2 * r * x, h, 2 * r * z], mt, **k) for x, z in ((1, .5), (.84, .84), (.5, 1))]
        ring(12, 3, 8, mat); ring(15, 2, 6.4, 'gold'); ring(17, 9, 4.6, mat, t=.2); ring(26, 2, 6.6, mat, t=.7)
        for y, r in ((28, 4.4), (30, 6.2), (33, 6.6), (36, 5.4)): ring(y, 3, r, mat, t=.3)
        for x in (-2.4, 2.4): a.box(n, [m * 30 + x - .9, 32.4, -15.2], [1.8, 2.4, 1], 'eye', slit=0)
        a.box(n, [m * 30 - 4, 35.4, -15], [8, 1.4, 1.2], mat, t=-1.2)
    # ---- moves
    A = {}
    def alive(w): return {('crown', R): lambda t: (0, math.degrees(w * t), 0), ('crown', P): lambda t: (0, 1 + S(w * t), 0), ('pawn_l', P): lambda t: (0, 2 * S(w * t), 0), ('pawn_r', P): lambda t: (0, 2 * S(w * t + 2), 0), ('ear_l', R): lambda t: (0, 0, 14 * max(0, S(2 * w * t)) ** 5), ('ear_r', R): lambda t: (0, 0, -14 * max(0, S(2 * w * t + 2)) ** 5)}
    act = lambda l, ch: clip(l, False, merge(alive(TAU / l), ch), .05)
    A['idle'] = clip(3, True, merge(alive(TAU / 3), {('neck', R): lambda t: (2 * S(TAU * t / 3), 0, 0), ('head', R): lambda t: (3 * S(TAU * t / 3 + 1), 9 * S(TAU * t / 3), 0)}), .1)
    hop = lambda t, l: abs(S(math.pi * t / l))
    A['walk'] = clip(1, True, merge(alive(TAU), {('root', P): lambda t: (0, 5 * hop(t, .5), 0), ('body', R): lambda t: (0, 0, 7 * S(TAU * t)), ('neck', R): lambda t: (5 * C(TAU * 2 * t), 0, 0), ('head', R): lambda t: (-5 * C(TAU * 2 * t), 0, 0)}), .05)
    A['pawns'] = act(1.3, {('pawn_l', P): lambda t: (-20 * hump(t, .1, .55, .85), 10 * hump(t, .05, .35, .55), 12 * hump(t, .05, .3, .45) - 38 * hump(t, .38, .55, .85)), ('pawn_r', P): lambda t: (20 * hump(t, .55, .95, 1.25), 10 * hump(t, .45, .75, .95), 12 * hump(t, .4, .7, .85) - 38 * hump(t, .78, .95, 1.25)),
                          ('pawn_l', R): lambda t: (-70 * hump(t, .3, .55, .85), 0, 0), ('pawn_r', R): lambda t: (-70 * hump(t, .7, .95, 1.25), 0, 0), ('body', R): lambda t: (0, 12 * hump(t, .1, .55, .8) - 12 * hump(t, .55, .95, 1.25), 0), ('head', R): lambda t: (10 * hump(t, .3, .55, .8) + 10 * hump(t, .7, .95, 1.2), 0, 0)})     # .55, .95
    squash = lambda t, *at: 1 + sum(.16 * hump(t, k - .05, k + .04, k + .25) for k in at)
    A['gallop'] = act(1.8, {('root', Z): lambda t: [squash(t, .1, .7, 1.3), 2 - squash(t, .1, .7, 1.3), squash(t, .1, .7, 1.3)], ('neck', R): lambda t: (-18 * hump(t, .25, .45, .65) - 24 * hump(t, .85, 1.1, 1.28) + 20 * hump(t, 1.22, 1.32, 1.6), 0, 0), ('pawn_{s}', P): lambda t: (0, 10 * hump(t, .25, .45, .68) + 14 * hump(t, .85, 1.1, 1.3), 0)})     # lands at .7 and 1.3
    A['files'] = act(2.4, {('crown', P): lambda t: (0, 10 * hold(t, .1, .5, 1.7, 2.1), 0), ('crown', R): lambda t: (0, 1080 * ease(t, 0, 2.4), 0), ('pawn_l', P): lambda t: (-30 * hold(t, .1, .5, 1.7, 2.1), 22 * hold(t, .1, .5, 1.7, 2.1), -24 * hold(t, .1, .5, 1.7, 2.1)), ('pawn_r', P): lambda t: (30 * hold(t, .1, .5, 1.7, 2.1), 22 * hold(t, .1, .5, 1.7, 2.1), 24 * hold(t, .1, .5, 1.7, 2.1)), ('neck', R): lambda t: (-16 * hold(t, .1, .5, .75, .85) + 18 * hump(t, .75, .85, 1.1) - 16 * hold(t, 1.1, 1.3, 1.55, 1.65) + 18 * hump(t, 1.55, 1.65, 2), 0, 0)})     # .8, 1.6
    beat = (2.5, 4.0, 5.3, 6.4, 7.4)
    A['board'] = clip(8, False, merge(alive(TAU / 2), {('root', P): lambda t: (0, 14 * hold(t, .1, .7, 7.4, 7.8) - 8 * max(hump(t, k - .15, k, k + .4) for k in beat), 0), ('root', R): lambda t: (0, 90 * sum(ease(t, k + .1, k + .5) for k in beat[:-1]), 0), ('head', R): lambda t: (-20 * hold(t, .1, .5, 1, 1.4) + 24 * max(hump(t, k - .2, k, k + .3) for k in beat), 0, 0), ('jaw', R): lambda t: (20 * hold(t, .2, .5, .9, 1.2), 0, 0), ('crown', P): lambda t: (0, 8 * hold(t, .1, .7, 7.4, 7.8), 0)}), .05)
    A['arrive'] = clip(2, False, merge(alive(math.pi), {('root', P): lambda t: (0, 160 * (1 - ease(t, 0, .9)) + 8 * hump(t, .95, 1.1, 1.3), 0), ('root', R): lambda t: (0, 0, 9 * S(20 * t) * hump(t, .9, 1, 1.9)), ('neck', R): lambda t: (20 * hump(t, .85, 1, 1.5), 0, 0), ('pawn_{s}', P): lambda t: (0, 120 * (1 - ease(t, .5, 1.5)), 0)}), .05)
    A['stunned'] = clip(2, True, {('root', R): lambda t: (0, 0, 78 + 4 * S(math.pi * t)), ('root', P): lambda t: (0, 19, 0), ('head', R): lambda t: (16, 14 * S(TAU * t), 0), ('jaw', R): lambda t: (16, 0, 0), ('pawn_l', P): lambda t: (-20, 4, -14), ('pawn_r', P): lambda t: (2, -18, -18), ('pawn_{s}', R): lambda t: (86, 0, 0), ('crown', R): lambda t: (0, 180 * t, 0)}, .1)
    A['death'] = clip(3, False, {('root', R): lambda t: (0, 0, 8 * S(9 * t) * hump(t, 0, .5, 1) + 88 * ease(t, .9, 1.5) - 10 * hump(t, 1.5, 1.65, 1.85)), ('root', P): lambda t: (0, 20 * ease(t, .9, 1.5), 0), ('crown', P): lambda t: (24 * ease(t, 1.3, 2), 26 * hump(t, 1.3, 1.6, 2), 0), ('pawn_l', R): lambda t: (88 * ease(t, .2, .7), 0, 0), ('pawn_r', R): lambda t: (88 * ease(t, .4, .9), 0, 0), ('root', Z): lambda t: [max(.02, 1 - ease(t, 2.6, 3))] * 3}, .06)
    return a, A

# ---------------------------------------------------------------- Ding Bat: a blind old bat who wears his church bell
def ring8(a, bone, y, h, r, mat, c=(0, 0), **k):
    """One course of something round: a square and the same square turned by half a corner."""
    for q, f in ((0, .93), (45, .93)): a.box(bone, [c[0] - r * f, y, c[1] - r * f], [2 * r * f, h, 2 * r * f], mat, [0, q, 0], (c[0], y, c[1]), **{**k, 't': k.get('t', 0) + q * .004})
def dingbat():
    a = Sculpt({**BASE, 'bronze': ('plate', ramp('2c1408 522a10 84481a b87030 dc9c4c f4cc84 fff0c4')), 'verdi': ('plate', ramp('0c2a28 18443e 2a6a5c 48967e 78c0a2 b0e2c6')), 'fur': ('fur', ramp('1c0a14 341424 54243a 7a3a54 a25a72 cc8898')), 'mane': ('fur', ramp('5a5258 847a80 aea4a6 d2cac8 eee8e4 ffffff')), 'skin': ('fur', ramp('48181e 742c34 a44c50 cc7674 eaa49c fccec4')), 'web': ('fur', ramp('14060e 260e1a 40182a 602840 824058 a86478')), 'bone': ('horn', ramp('2a141c 48242e 6e3c46 965c62 be8a88')),
                'glass': ('plate', ramp('04060a 0a1018 141e2c 24344a 4a6488 a0c0e0')), 'gold': GOLD, 'fang': ('horn', ramp('a89878 d0c4a4 f0e8d0 ffffff')), 'sound': ('glow', ramp('a86418 e09830 ffd070 fff0c0'))})
    a.bone('root'); a.bone('body', 'root', (0, 44, 0)); a.bone('bell', 'body', (0, 44, 0)); a.bone('clap', 'bell', (0, 34, 0)); a.bone('head', 'body', (0, 48, -3)); a.bone('jaw', 'head', (0, 50, -10)); a.bone('ear_{s}', 'head', (5, 60, -3)); a.bone('wing_{s}', 'body', (9, 46, 2)); a.bone('tip_{s}', 'wing_{s}', (33, 56, 2)); a.bone('foot_{s}', 'bell', (5, 18, 0))
    # The bell: a wide lip, a waist, a shoulder. Green where the rain got to it, and a long crack down one side.
    for y, h, r, m, t in ((12, 2.6, 17.6, 'bronze', .5), (14.4, 3, 16.4, 'bronze', -.2), (17.2, 1.4, 16.2, 'gold', .2), (18.4, 5, 14.6, 'bronze', 0), (23.2, 5, 13.2, 'bronze', .1), (28, 1.4, 13.4, 'gold', .2), (29.2, 5, 12.2, 'bronze', .2), (34, 4, 11.4, 'bronze', .3), (37.8, 1.4, 11.8, 'gold', .3), (39, 3.4, 10.2, 'bronze', .4), (42.2, 2.4, 8, 'verdi', .3)): ring8(a, 'bell', y, h, r, m, t=t)
    for g, y, w, h in ((20, 30, 5, 7), (75, 19, 7, 6), (140, 33, 6, 6), (200, 21, 6, 8), (250, 31, 5, 8), (310, 18.6, 7, 5)):
        r = 13.4 + (30 - y) * .18; x, z = r * S(math.radians(g)), -r * C(math.radians(g)); a.box('bell', [x - w / 2, y, z - .8], [w, h, 1.6], 'verdi', [0, -g, 0], (x, y, z), t=.2)
    crack = [(3, 12, -17.2), (5, 17, -16.6), (2.6, 21, -15), (5, 25, -14), (3.4, 29, -13.4)]
    for p, q in zip(crack, crack[1:]): a.bar('bell', p, q, 1.1, 1.1, 'glass', .3)
    for g in (-34, 34, 146, 214): x, z = 14.2 * S(math.radians(g)), -14.2 * C(math.radians(g)); a.box('bell', [x - 2, 21, z - 1], [4, 4, 2], 'gold', [0, -g, 45], (x, 23, z), t=.4)
    ring8(a, 'clap', 10, 5, 3.6, 'bronze', t=-.3); ring8(a, 'clap', 8.8, 7.4, 2.4, 'bronze', t=.1); a.box('clap', [-1, 15, -1], [2, 20, 2], 'bronze', t=-.6)
    for z in (-2.4, 0, 2.4): a.horn('foot_{s}', [(5 + z * .5, 14, z * .4), (5.6 + z, 9, -1 + z * .2), (6 + z * 1.4, 5.6, -3)], 2, .9, 'skin')
    # A white ruff like an old canon's, and the head of a very old bat.
    for r, (rad, y, l, n) in enumerate(((7.4, 47, 6, 12), (9.4, 44.6, 7, 14))):
        for k in range(n): g = k * TAU / n + r * .22; x, z = rad * S(g), -rad * .9 * C(g); a.horn('body', [(x * .6, y + 2, z * .6), (x, y + 1, z), (x * 1.34, y - l * .6, z * 1.34)], 5, 2.4, 'mane', .7, t=.25 * (k % 2) - .2 * r)
    a.body('head', [(0, 54, 5, 12, 12), (0, 55, -2, 14.6, 14), (0, 53.6, -8, 12, 11), (0, 51.6, -12, 7.6, 6)], 'fur'); [a.lock('head', (x, 62.4, -3 + abs(x) * .3), 4, 6 - abs(x) * .4, 'mane', [-26, x * 9, 0], t=.3) for x in (-4, 0, 4)]; [a.lock('head', (x, 52, -9.6), 4, 8, 'mane', [12, x * 8, x * 2], t=.1) for x in (-5.4, 5.4)]
    a.box('head', [-2.8, 52, -16], [5.6, 4, 3.4], 'skin', t=.3); a.box('head', [-1.7, 55.4, -15.6], [3.4, 3, 2.2], 'skin', [-16, 0, 0], t=.7); a.box('head', [.6, 53, -16.4], [1.2, 1.3, 1], 'glass', both=True)
    a.box('jaw', [-3, 47.6, -14], [6, 2.2, 7], 'fur', t=-.2); a.box('jaw', [-2.2, 49.4, -13.2], [4.4, .7, 5.6], 'skin', t=-.8); a.horn('head', [(2, 50.6, -14.2), (2, 47, -14.6)], 1.3, .6, 'fang', both=True)
    # Round smoked glasses on a gold wire. He has not seen anything since the tower fell.
    for q in (0, 45): a.box('head', [1.2, 54.4, -13.2], [6.6, 6.6, 1.4], 'gold', [0, 0, q], (4.5, 57.7, -12.6), both=True); a.box('head', [1.8, 55, -13.7], [5.4, 5.4, 1.2], 'glass', [0, 0, q], (4.5, 57.7, -13), both=True, t=.3)
    a.box('head', [5, 58.6, -14], [1.4, 1.4, .8], 'mane', both=True, t=1); a.box('head', [-1.4, 58, -13.4], [2.8, 1, 1], 'gold'); a.box('head', [7.2, 57.4, -12.6], [.9, 1, 11], 'gold', both=True)
    # Ears like two sails.
    N = 9
    for k in range(N):
        u, v = k / N, (k + 1) / N; at = lambda q: (4.6 + 12 * q ** 1.25, 59 + 27 * q); (x0, y0), (x1, y1) = at(u), at(v); g = math.degrees(math.atan2(x1 - x0, y1 - y0)); l = math.hypot(x1 - x0, y1 - y0) + .9; w = 4.4 + 7.4 * S(math.pi * min(1, .12 + u * .95)) ** .8
        for o, ww, z, d, m, t in ((0, w, -2.2, 2.2, 'fur', .1), (-.2, w * .68, -2.9, 1.2, 'skin', .3), (-.2, w * .16, -3.3, .8, 'skin', -.8)): a.box('ear_{s}', [x0 + o - ww / 2, y0, z + 2 * u], [ww, l, d], m, [0, 0, -g], (x0, y0, z), t=t - .1 * (k % 2))
    a.box('ear_{s}', [13.4, 71, -3], [1.2, 4.4, 4.4], 'gold', [0, 0, -14], t=.3)
    # Wings: an arm, a wrist with a claw, and skin between long fingers.
    a.bar('wing_{s}', (8, 46, 2), (20, 51, 2), 5, 5, 'fur', 1); a.bar('wing_{s}', (20, 51, 2), (33, 56, 2), 3.4, 3.4, 'bone', 1, t=.3); a.horn('tip_{s}', [(33, 56, 2), (35, 60, 0), (34, 63, -3)], 2.2, .8, 'fang')
    def skin(b, org, rays, z, n=5):
        for i, ((g0, l0), (g1, l1)) in enumerate(zip(rays, rays[1:])):
            g = (g0 + g1) / 2; l = (l0 + l1) / 2; w = 2 * l * math.sin(math.radians(abs(g1 - g0)) / 2) * 1.16
            for k in range(n): u0, u1 = k / n, (k + 1) / n; ww = max(2.6, w * (u0 + u1) / 2 * (1.06 if k < n - 1 else .8)); a.box(b, [org[0] + l * u0 - .3, org[1] - ww / 2, z + .1 * i + .08 * (k % 2)], [l / n + .6, ww, .8], 'web', [0, 0, g], org, t=.3 * ((i + k) % 2) - .12 * k + .2)
        for i, (g, l) in enumerate(rays): a.box(b, [org[0], org[1] - .8, z - .6 + .1 * i], [l, 1.6, 1.8], 'bone', [0, 0, g], org, t=.2)
    skin('tip_{s}', (33, 56, 2), [(30, 30), (4, 36), (-24, 36), (-52, 32), (-80, 27)], 2); skin('wing_{s}', (20, 51, 2), [(18, 13), (-26, 21), (-62, 23), (-96, 19)], 3, 4)
    A = {}
    def air(per, amp=26, up=10):
        w = TAU / per; return {('wing_{s}', R): lambda t: (0, up + amp * S(w * t), 6 * S(w * t)), ('tip_{s}', R): lambda t: (0, amp * .8 * S(w * t - .8), 0), ('body', P): lambda t: (0, 3 - 2.6 * S(w * t), 0), ('clap', R): lambda t: (8 * S(w * t * .5), 0, 10 * C(w * t * .5)), ('foot_{s}', R): lambda t: (8 * S(w * t - 1), 0, 0), ('ear_{s}', R): lambda t: (4 * S(w * t - 1), 0, 3 * S(w * t))}
    def two(per): return air(per)   # the clapper swings at half the pace, so loops last two flaps
    A['idle'] = clip(2.4, True, merge(air(1.2), {('ear_l', R): lambda t: (0, 24 * hump(t, .3, .6, 1.1), 0), ('ear_r', R): lambda t: (0, -24 * hump(t, 1.3, 1.6, 2.1), 0)}), .06); A['walk'] = clip(1.6, True, merge(air(.8, 32), {('body', R): lambda t: (14, 0, 0), ('head', R): lambda t: (-10, 0, 0)}), .05)
    act = lambda l, ch: clip(l, False, merge(air(l / max(1, round(l / .9))), ch), .05)
    A['swoop'] = act(1.3, {('body', R): lambda t: (-26 * hump(t, 0, .4, .62) + 62 * hold(t, .5, .68, .95, 1.2), 0, 0), ('wing_{s}', R): lambda t: (0, -36 * hump(t, 0, .4, .6) + 58 * hold(t, .5, .66, .95, 1.2), 0), ('foot_{s}', R): lambda t: (-50 * hold(t, .5, .66, .95, 1.2), 0, 0), ('jaw', R): lambda t: (30 * hold(t, .5, .6, .95, 1.1), 0, 0)})     # .6 to .95
    A['toll'] = act(1.9, {('bell', R): lambda t: (0, 0, 30 * hump(t, .1, .5, .8) - 34 * hump(t, .7, .95, 1.25) + 30 * hump(t, 1.15, 1.45, 1.8)), ('clap', R): lambda t: (0, 0, -60 * hump(t, .1, .55, .8) + 64 * hump(t, .7, 1, 1.25) - 60 * hump(t, 1.15, 1.5, 1.8)), ('head', R): lambda t: (-14 * hold(t, .1, .4, 1.5, 1.8), 0, 0), ('ear_{s}', R): lambda t: (30 * hold(t, .1, .4, 1.5, 1.8), 0, 0)})     # .8 and 1.4
    A['screech'] = act(1.9, {('body', R): lambda t: (-22 * hump(t, .1, .6, .9) + 20 * hold(t, .7, .85, 1.4, 1.7), 0, 0), ('head', R): lambda t: (0, 26 * S(TAU * (t - .8) / .9) * hold(t, .7, .8, 1.5, 1.7), 0), ('jaw', R): lambda t: (44 * hold(t, .7, .8, 1.5, 1.7), 0, 0), ('wing_{s}', R): lambda t: (0, -24 * hold(t, .5, .8, 1.4, 1.7), 0)})     # .8, 1.1 and 1.4
    hark = lambda t: hold(t, .2, .9, 6.3, 6.8)
    A['listen'] = act(7, {('wing_{s}', R): lambda t: (0, 10 * hark(t), 0), ('ear_{s}', Z): lambda t: [1 + .45 * hark(t)] * 3, ('ear_l', R): lambda t: (0, 30 * S(t * 2.1) * hark(t), 0), ('ear_r', R): lambda t: (0, 30 * S(t * 2.7 + 1) * hark(t), 0), ('head', R): lambda t: (8 * hark(t), 34 * S(t * 1.3) * hark(t), 10 * S(t * .9) * hark(t)), ('body', R): lambda t: (sum(50 * hump(t, 1.55 + 1.4 * i, 1.95 + 1.4 * i, 2.3 + 1.4 * i) for i in range(4)), 0, 0)})     # four dives, landing at 2, 3.4, 4.8 and 6.2
    A['arrive'] = clip(2, False, merge(air(1), {('root', P): lambda t: (0, 150 * (1 - ease(t, 0, 1.5)), 0), ('bell', R): lambda t: (0, 0, 20 * S(t * 9) * (1 - ease(t, 1.2, 2)))}), .05)
    A['stunned'] = clip(2, True, {('body', P): lambda t: (0, -12, 0), ('body', R): lambda t: (0, 0, 7 * S(math.pi * t)), ('head', P): lambda t: (0, -4, 0), ('head', R): lambda t: (16, 20 * S(math.pi * t), 8 * S(TAU * t)), ('jaw', R): lambda t: (20, 0, 0), ('ear_{s}', R): lambda t: (20, 0, 46 + 6 * S(TAU * t)), ('wing_{s}', R): lambda t: (0, 20, 38 + 3 * S(math.pi * t)), ('tip_{s}', R): lambda t: (0, 20, 20), ('foot_{s}', P): lambda t: (0, 8, -6), ('clap', P): lambda t: (0, 8, 0)}, .1)
    A['death'] = clip(3, False, {('body', P): lambda t: (0, -12 * ease(t, .2, .9), 0), ('head', P): lambda t: (0, -26 * ease(t, .9, 1.7), 0), ('ear_{s}', R): lambda t: (0, 0, 60 * ease(t, .2, 1)), ('ear_{s}', Z): lambda t: [1 - .7 * ease(t, 1, 1.8)] * 3, ('wing_{s}', R): lambda t: (0, 30 * ease(t, .2, 1), 50 * ease(t, .2, 1)), ('wing_{s}', Z): lambda t: [1 - .9 * ease(t, .9, 1.8)] * 3, ('bell', R): lambda t: (0, 0, 12 * S(t * 12) * (1 - ease(t, .6, 2.4))), ('foot_{s}', P): lambda t: (0, 10 * ease(t, .2, .8), 0), ('clap', P): lambda t: (0, 8 * ease(t, .2, .8), 0), ('root', Z): lambda t: [max(.02, 1 - ease(t, 2.5, 3))] * 3}, .05)
    return a, A

def bellpost():
    """A chapel bell on a leaning frame. Ring it, and he comes for it."""
    a = Sculpt({'wood': ('fur', ramp('1e140c 36261a 543c28 755640 96765a b89a7c')), 'bronze': ('plate', ramp('2c1408 522a10 84481a b87030 dc9c4c f4cc84 fff0c4')), 'stone': ('plate', ramp('24262b 363a40 4c5158 686e74 888e92 aab0b2')), 'rope': ('fur', ramp('5a4020 86663a b49258 d8bc84 f0dcb0'))})
    a.bone('root'); a.bone('bell', 'root', (0, 27, 0))
    for s in (1, -1): a.bar('root', (s * 9, 0, 0), (s * 7.6, 29, 0), 2.6, 2.6, 'wood', .4); a.box('root', [s * 9 - 3, 0, -3], [6, 2.6, 6], 'stone', [0, 20 * s, 0]); a.bar('root', (s * 8, 20, 0), (s * 3, 27.6, 0), 1.6, 1.6, 'wood', .2, t=.3)
    a.box('root', [-11, 28, -1.7], [22, 3, 3.4], 'wood', [0, 0, 3], t=.4)
    for y, h, r, t in ((11, 1.8, 6.6, .5), (12.6, 3, 5.6, 0), (15.4, 4.4, 4.8, .1), (19.6, 3, 4.2, .3), (22.4, 1.6, 2.8, .5)): ring8(a, 'bell', y, h, r, 'bronze', t=t)
    a.box('bell', [-1, 23.6, -1], [2, 4.4, 2], 'wood'); ring8(a, 'bell', 8.8, 2.8, 1.7, 'bronze', t=-.3); a.box('bell', [-.5, 2, -.5], [1, 7, 1], 'rope'); a.box('bell', [-1, 1, -1], [2, 2, 2], 'rope', t=.4)
    return a, {'idle': clip(3, True, {('bell', R): lambda t: (3 * S(TAU * t / 3 + 1), 0, 7 * S(TAU * t / 3))}, .1)}

# ---------------------------------------------------------------- Gustav: a whirlwind of good family
def gustav():
    a = Sculpt({**BASE, 'dust': ('fur', ramp('3a3430 5a5248 7e7464 a49a86 c8c0ac e6e0d2')), 'pale': ('fur', ramp('5c6068 828890 a8aeb4 ccd2d4 e8ecec ffffff')), 'dark': ('fur', ramp('1e2026 32363e 4a5058 687078 8a9298')), 'felt': ('fur', ramp('08080c 121218 1e1e28 2e2e3c 444456 66667c')), 'band': ('plate', ramp('3c0c14 641420 94242c c44440 ec8068')), 'hair': ('fur', ramp('6e6a66 989490 c2beb8 e4e0da ffffff')), 'glove': ('plate', ramp('8a8c98 b4b6c0 dadce2 f4f5f8 ffffff')),
                'wood': ('fur', ramp('24160c 42291a 664228 8c6040 b0845c d0aa80')), 'hay': ('fur', ramp('5a3c0c 8a641c b89038 dcbc60 f4e098')), 'gold': GOLD, 'eyew': ('plate', ramp('a8b0b8 d8dce0 f6f8f8 ffffff')), 'eye': ('glow', ramp('1a5a78 2a90b4 58c8e8 b0ecfc ffffff')), 'pupil': ('plate', ramp('04060a 0c1018 1a2230 303c50')), 'hen': ('fur', ramp('8a8478 b8b2a4 dcd8cc f6f4ec ffffff')), 'red': ('plate', ramp('5a0c10 94181c cc3430 f07058'))})
    a.bone('root'); a.bone('body', 'root', (0, 4, 0)); N = 10
    lean = lambda i: (2.2 * S(i * .8), 1.6 * C(i * .9))
    for i in range(N):
        u = i / (N - 1); y = 1 + 64 * u; r = 4 + 18.5 * u ** 1.25; (cx, cz) = lean(i); b = f'ring{i}'; a.bone(b, 'body', (cx, y, cz)); n = 7 + i // 2; h = 7.4 + 2 * u; w = 2 * math.pi * r / n * 1.12
        for k in range(n):
            g = 360 * k / n; m = 'dark' if (k + i) % 5 == 0 else 'pale' if (k * 2 + i) % 3 == 0 else 'dust'; jut = .9 * ((k * 7 + i) % 3) - .8
            a.box(b, [cx - w / 2, y - h / 2, cz - r - jut], [w, h, 2.6], m, [0, -g, 9], (cx, y, cz), ragged=1, t=.3 * (k % 2) + .5 * u - .3)
            if (k + i) % 2 == 0: a.box(b, [cx - w * .2, y - h * .2, cz - r - jut - 1.6], [w * 1.1, h * .3, 1.6], 'pale', [0, -g, 14], (cx, y, cz), t=.3)
        if i > 2: a.box(b, [cx - r * .7, y - 2, cz - r * .7], [r * 1.4, 4, r * 1.4], 'dark', t=-.6)
    # What he picked up on the way: a chair, a wheel, a barrel, a hen who has stopped asking.
    a.bone('junk', 'body', (0, 36, 0)); a.bone('junk2', 'body', (0, 20, 0))
    def chair(b, x, y, z, q=(20, 0, 30)):
        p = (x, y, z); a.box(b, [x - 3, y, z - 3], [6, 1.2, 6], 'wood', q, p); a.box(b, [x - 3, y + 1, z + 2], [6, 7, 1.1], 'wood', q, p, t=.2); [a.box(b, [x + i, y - 5, z + k], [1.1, 5, 1.1], 'wood', q, p, t=-.2) for i in (-3, 1.9) for k in (-3, 1.9)]
    chair('junk', 27, 42, 0)
    for k in range(8): g = k * TAU / 8; a.box('junk', [-26.6, 30 + 5 * S(g) - 1, 5 * C(g) - 2.2], [1.6, 2, 4.4], 'wood', [math.degrees(g) + 90, 0, 0], (-25.8, 30 + 5 * S(g), 5 * C(g)))
    for k in range(4): a.box('junk', [-26.3, 29.5, -5], [1, 1, 10], 'wood', [45 * k, 0, 0], (-25.8, 30, 0), t=.2)
    a.box('junk', [-2.6, 46, 25], [5.2, 5, 7], 'hen', [0, 90, 14]); a.box('junk', [-5, 50, 26.6], [3, 5, 3], 'hen', [0, 0, 14], t=.3); a.box('junk', [-6.8, 52, 27.4], [2, 1.2, 1.4], 'hay', [0, 0, 14]); a.box('junk', [-4.8, 55, 27.5], [2.4, 1.6, 1], 'red', [0, 0, 14]); a.box('junk', [-5.3, 53.4, 26.3], [.9, .9, 3.6], 'pupil', [0, 0, 14]); a.box('junk', [-1, 48, 24], [4.6, 2.6, 1.2], 'hen', [0, 0, 40], t=.4); a.box('junk', [-1, 48, 31.8], [4.6, 2.6, 1.2], 'hen', [0, 0, 40], t=.4)
    for q in (0, 45): a.box('junk2', [14.6, 16, -2.8], [5.6, 9, 5.6], 'wood', [0, q, 0], (17.4, 20, 0)); [a.box('junk2', [14.3, y, -3.1], [6.2, 1, 6.2], 'gold', [0, q, 0], (17.4, 20, 0), t=-.4) for y in (17.4, 22.4)]
    a.box('junk2', [-20, 15, -3], [6, 6, 8], 'hay', [30, 20, 10]); a.box('junk2', [-20.2, 15, -.4], [6.4, 6.2, 1.2], 'band', [30, 20, 10], (-17, 18, 1)); [a.box('junk2', [-2 + 3.4 * k, 9 + 3 * k, 12.6], [1.6, 9, 1.4], 'wood', [0, 0, 64]) for k in (0, 1)]
    # A face that expects to be announced.
    a.bone('face', 'body', (0, 58, -4)); a.bone('hat', 'face', (0, 68, -4)); a.bone('tash', 'face', (0, 49, -25)); a.bone('lid_{s}', 'face', (7, 61, -24))
    a.box('face', [-12, 44, -23.6], [24, 21, 6], 'pale', t=-.1); a.box('face', [-9.6, 42, -22.8], [19.2, 25, 5], 'pale', t=.1)
    for z, w0, h0, m in ((-24.6, 8, 8.6, 'eyew'), (-25.2, 4.6, 5, 'eye'), (-25.7, 2.4, 3, 'pupil')): a.box('face', [6.4 - w0 / 2, 56.4 - h0 / 2, z], [w0, h0, 1.4], m, both=True)
    a.box('face', [7.2, 57.6, -26], [1.1, 1.1, .6], 'glove', both=True, t=1); a.box('lid_{s}', [1.8, 58.6, -25.9], [9.2, 2.8, 2.4], 'pale', [0, 0, 7], t=-.5); a.horn('lid_{s}', [(1.8, 62.4, -25.4), (6.4, 64.6, -26), (11.8, 62.6, -25)], 2.4, 1.2, 'hair')
    mono = [(6.4 + 5.6 * S(k * TAU / 12), 56.4 + 5.6 * C(k * TAU / 12), -26) for k in range(13)]; [a.bar('face', p, q, 1.2, 1.2, 'gold', .2, t=.3 * (k < 3 or k > 8)) for k, (p, q) in enumerate(zip(mono, mono[1:]))]
    for p, q in (((11.6, 54, -26), (14, 49, -25)), ((14, 49, -25), (13.4, 43, -24))): a.bar('face', p, q, .7, .7, 'gold', .2)
    a.box('face', [-2.6, 50.6, -27.6], [5.2, 5, 5], 'pale', t=.6)
    a.horn('tash', [(.4, 49.6, -26.6), (6, 47.6, -27.4), (12, 48.4, -27), (16.6, 52.4, -26), (16, 56.6, -25.6), (13.4, 57, -26)], 5, 1.6, 'hair', both=True, t=.2); a.box('tash', [-5, 42, -25.4], [10, 4, 2.4], 'dark', t=-.8); a.box('tash', [-3.6, 44.8, -26], [7.2, 1.2, 1.6], 'eyew')
    a.box('body', [1, 36.6, -23.4], [8, 6.4, 3], 'band', [0, 0, 12], both=True); a.box('body', [-2, 37.4, -24.4], [4, 4.6, 4], 'band', t=.5)
    for q, f in ((0, 1), (45, .94)):
        a.box('hat', [-16 * f, 66.6, -20 * f], [32 * f, 2.2, 32 * f], 'felt', [0, q, 0], (0, 67, -4), t=.3); a.box('hat', [-11 * f, 68.6, -15 * f], [22 * f, 3.6, 22 * f], 'band', [0, q, 0], (0, 67, -4)); a.box('hat', [-10.8 * f, 72, -14.8 * f], [21.6 * f, 6, 21.6 * f], 'felt', [0, q, 0], (0, 67, -4)); a.box('hat', [-9 * f, 77.6, -13 * f], [18 * f, 3.6, 18 * f], 'felt', [0, q, 0], (0, 67, -4), t=.2); a.box('hat', [-6 * f, 80.8, -10 * f], [12 * f, 1.8, 12 * f], 'felt', [0, q, 0], (0, 67, -4), t=.5)
    a.horn('hat', [(-11, 70, -6), (-15, 79, -4), (-14, 88, 1), (-17, 93, 4)], 2.6, 1, 'hen')
    # Two white gloves and a cane, and nothing in between.
    a.bone('hand_{s}', 'body', (30, 46, -10)); a.bone('cane', 'hand_l', (30, 46, -12))
    a.box('hand_{s}', [26, 42, -14], [8, 8, 7], 'glove'); a.box('hand_{s}', [26.4, 49.6, -13.4], [7.2, 2.4, 6], 'glove', t=-.5); a.box('hand_{s}', [25.4, 51.6, -14], [9.2, 2, 7.2], 'glove', t=.4); [a.box('hand_{s}', [26.2 + 2.6 * k, 38.6, -14.6], [2.4, 4.6, 5.6], 'glove', [12, 0, 0], t=.2 * (k % 2)) for k in range(3)]; a.box('hand_{s}', [24, 42.6, -14], [2.6, 5, 2.8], 'glove', [0, 0, -18], t=.3)
    a.bar('cane', (30, 60, -12), (30, 18, -16), 2, 2, 'felt', 1); a.horn('cane', [(30, 60, -12), (30, 64, -13), (30, 65, -17), (30, 61, -19)], 2.4, 2, 'gold'); a.box('cane', [28.6, 16, -17.6], [2.8, 3, 2.8], 'gold')
    A = {}
    def blow(l, wild=1., turns=1):
        """Every ring goes round a whole number of times, the thin ones faster."""
        ch = {(f'ring{i}', R): (lambda t, n=max(1, round(turns * (4 - i * .28))): (0, -360 * n * t / l, 0)) for i in range(N)}
        ch.update({(f'ring{i}', P): (lambda t, i=i: (wild * (3 - i * .2) * S(TAU * t / l * turns + i * .7), 0, wild * (3 - i * .2) * C(TAU * t / l * turns + i * .7))) for i in range(N)})
        ch.update({('junk', R): lambda t: (0, -360 * turns * t / l, 0), ('junk2', R): lambda t: (0, -360 * 2 * turns * t / l, 0), ('junk', P): lambda t: (0, 3 * S(TAU * t / l), 0), ('hat', P): lambda t: (0, 1.4 + 1.2 * S(2 * TAU * t / l), 0), ('hat', R): lambda t: (0, 0, 3 * S(TAU * t / l)), ('tash', R): lambda t: (0, 0, 2.4 * S(2 * TAU * t / l)), ('hand_l', P): lambda t: (0, 2 * S(TAU * t / l), 0), ('hand_r', P): lambda t: (0, 2 * S(TAU * t / l + 2), 0), ('body', R): lambda t: (2.4 * S(TAU * t / l), 0, 2.4 * C(TAU * t / l))}); return ch
    A['idle'] = clip(3, True, merge(blow(3), {('lid_{s}', P): lambda t: (0, -2.6 * hump(t, 1.9, 2.05, 2.2), 0)}), .05); A['walk'] = clip(2, True, merge(blow(2), {('body', R): lambda t: (9, 0, 0)}), .05)
    act = lambda l, ch, wild=1., turns=None: clip(l, False, merge(blow(l, wild, turns or max(1, round(l / 2))), ch), .05)
    A['swat'] = act(1.3, {('hand_l', R): lambda t: (-120 * hump(t, 0, .4, .62) + 60 * hold(t, .5, .66, .9, 1.2), 0, 0), ('hand_l', P): lambda t: (-8 * hold(t, .3, .6, .9, 1.2), 14 * hump(t, 0, .4, .7), -14 * hold(t, .5, .66, .9, 1.2)), ('body', R): lambda t: (-10 * hump(t, 0, .4, .6) + 18 * hold(t, .5, .66, .9, 1.2), 0, 0)})     # .65
    A['hurl'] = act(2.3, {('hand_r', P): lambda t: (0, 22 * sum(hump(t, .1 + .5 * i, .4 + .5 * i, .62 + .5 * i) for i in range(3)), -16 * sum(hump(t, .36 + .5 * i, .55 + .5 * i, .75 + .5 * i) for i in range(3))), ('junk', Z): lambda t: [1 - .5 * hold(t, 1.5, 1.7, 2, 2.3)] * 3, ('body', R): lambda t: (12 * sum(hump(t, .36 + .5 * i, .55 + .5 * i, .75 + .5 * i) for i in range(3)), 0, 0)}, 1.2, 2)     # .5, 1 and 1.5
    A['waltz'] = act(2.5, {('root', R): lambda t: (0, -1440 * ease(t, .4, 2.3), 0), ('body', R): lambda t: (20 * hold(t, .5, .7, 1.1, 1.3) + 20 * hold(t, 1.4, 1.6, 2, 2.3), 0, 0), ('hand_{s}', P): lambda t: (8 * hold(t, .3, .6, 2, 2.4), 6 * hold(t, .3, .6, 2, 2.4), 0)}, 1.4, 2)     # .6 to 1.1, 1.5 to 2
    big = lambda t: hold(t, .4, 1.8, 6.6, 7.3)
    A['eye'] = act(7.5, {('root', Z): lambda t: [1 + .18 * big(t)] * 3, ('hand_{s}', R): lambda t: (0, 0, 60 * big(t)), ('hand_{s}', P): lambda t: (4 * big(t), 16 * big(t), 0), ('hat', P): lambda t: (0, 6 * big(t) + 2 * S(t * 9) * big(t), 0), ('tash', R): lambda t: (0, 0, 10 * S(t * 14) * big(t)), ('face', R): lambda t: (-10 * big(t), 0, 0)}, 1.5, 6)
    A['arrive'] = clip(2, False, merge(blow(2, 1.2), {('root', Z): lambda t: [max(.03, ease(t, .1, 1.5)), max(.03, ease(t, 0, 1.2)), max(.03, ease(t, .1, 1.5))], ('hat', P): lambda t: (0, 90 * (1 - ease(t, 1, 1.8)), 0)}), .05)
    A['stunned'] = clip(2, True, {**{(f'ring{i}', P): (lambda t, i=i: ((5 - i * .3) * S(math.pi * t + i * .9), -1.9 * i, 3 * C(math.pi * t + i))) for i in range(N)}, **{(f'ring{i}', R): (lambda t, i=i: (0, 24 * S(math.pi * t + i), 0)) for i in range(N)}, ('face', P): lambda t: (3 * S(math.pi * t), -17, 0), ('face', R): lambda t: (8, 0, 9 * S(math.pi * t)), ('lid_{s}', P): lambda t: (0, -3, 0), ('hat', R): lambda t: (18, 0, 16), ('hat', P): lambda t: (6, -3, -4), ('junk', P): lambda t: (0, -27, 0), ('junk2', P): lambda t: (0, -13, 0), ('hand_{s}', P): lambda t: (-4, -24, 0), ('hand_{s}', R): lambda t: (20, 0, 10 * S(math.pi * t)), ('tash', R): lambda t: (0, 0, 6 * S(math.pi * t))}, .1)
    A['death'] = clip(3, False, merge(blow(3, 2, 2), {**{(f'ring{i}', Z): (lambda t, i=i: [max(.02, 1 - ease(t, .2 + .16 * i, .9 + .16 * i))] * 3) for i in range(N)}, ('face', Z): lambda t: [max(.02, 1 - ease(t, 1.3, 2))] * 3, ('hat', P): lambda t: (0, 20 * hump(t, .8, 1.4, 1.9) - 66 * ease(t, 1.5, 2.3), 0), ('hat', R): lambda t: (0, 300 * ease(t, .9, 2.3), 0), ('hand_{s}', P): lambda t: (0, 8 * hump(t, .2, .8, 1.4) - 36 * ease(t, 1.3, 2.1), 0), ('junk', P): lambda t: (0, -28 * ease(t, .7, 1.4), 0), ('junk2', P): lambda t: (0, -14 * ease(t, .6, 1.2), 0), ('junk', R): lambda t: (0, -300 * ease(t, 0, 1.3), 0), ('junk2', R): lambda t: (0, -500 * ease(t, 0, 1.2), 0), ('root', Z): lambda t: [max(.02, 1 - ease(t, 2.6, 3))] * 3}), .05)
    return a, A

# ---------------------------------------------------------------- Wrap Star: a king who sang, and has been on tour ever since
def wrapstar():
    a = Sculpt({**BASE, 'linen': ('fur', ramp('5c4a30 86704c ae966c d0ba90 eadab6 fcf4de')), 'old': ('fur', ramp('3e3020 604c32 84694a a88c64 c8ae86')), 'soul': ('glow', ramp('0a5c60 129a98 3cdcc8 a0fce8 f0fffa')), 'gold': GOLD, 'blue': ('plate', ramp('08143a 102462 1c3c94 3062c4 5c92e4 a4c8fc')), 'glass': ('plate', ramp('04060a 0c1020 1a2240 303e70 6c80c0 d0dcfc')),
                'ruby': ('plate', ramp('4c0810 8c141c cc3030 f47058 ffc4b0')), 'dark': ('plate', ramp('0c0a0c 1a1618 2c262a 463e42')), 'skin': ('fur', ramp('142420 223a34 36564c 507668 74988a'))})
    a.bone('root'); a.bone('body', 'root', (0, 31, 0)); a.bone('head', 'body', (0, 56, -2)); a.bone('jaw', 'head', (0, 58, -5)); a.bone('cape', 'body', (0, 54, 7)); a.bone('chain', 'body', (0, 52, -7))
    def wind(b, c, r0, r1, y0, y1, n, mat='linen', seed=0):
        """Turns of cloth round something upright, none of them straight."""
        for i in range(n):
            u = (i + .5) / n; y = y0 + (y1 - y0) * u; rx, rz = (r0[k] + (r1[k] - r0[k]) * u for k in (0, 1)); h = (y1 - y0) / n * 1.16; k = (i * 7 + seed) % 5
            a.box(b, [c[0] - rx, y - h / 2, c[1] - rz], [2 * rx, h, 2 * rz], 'old' if k == 3 else mat, [(k - 2) * 1.6, 0, (k - 2) * 2.6], (c[0], y, c[1]), t=.3 * (i % 2) - .1)
    wind('body', (0, 0), (9, 6.4), (11.6, 7.4), 30, 41, 5); wind('body', (0, 0), (12.6, 8), (16, 8.6), 41, 54, 5, seed=2)
    a.box('body', [-9, 33, -6.1], [18, 2, 12.2], 'soul', [0, 0, 6]); a.box('body', [-12, 43, -7.6], [22, 1.8, 15], 'soul', [0, 0, -8]); a.box('body', [4, 36.5, -7.9], [5, 1.2, 1], 'soul', [0, 0, 20])
    for r in range(3):
        for k in range(15): g = (k / 14 - .5) * 3.5; q = 12.4 - 1.5 * r; a.box('body', [q * 1.14 * S(g) - 1.9, 50.6 + 1.7 * r - 2.2, -q * .86 * C(g) - .8], [3.8, 3, 1.8], ('blue', 'gold', 'ruby')[(k + r) % 2 if r < 2 else 1], [14, -math.degrees(g), 0], t=.3 * (r % 2))
    # Three chains, because one is for pharaohs who never charted.
    for w, d, z in ((5, 7, -10.6), (7.4, 11, -10.9)):
        q = [(w * S(k * .5), 51 - d * C(k * .5) * (1 if abs(k) < 3 else .6), z) for k in range(-3, 4)]; [a.bar('chain', u, v, 1.6, 1.4, 'gold', .3, t=.3 * (k % 2)) for k, (u, v) in enumerate(zip(q, q[1:]))]
    a.box('chain', [-2.6, 33.4, -12.2], [5.2, 5.2, 1.6], 'gold', [0, 0, 45], t=.3); a.box('chain', [-1.5, 34.5, -12.8], [3, 3, 1.4], 'ruby', [0, 0, 45]); [a.box('chain', [-.8, 31, -12.7], [1.6, 10, 1.4], 'gold', [0, 0, 90 * k], (0, 36, -12), t=.5) for k in (0, 1)]
    a.box('body', [-11, 29.6, -8], [22, 3.6, 16], 'gold'); a.box('body', [-2.6, 28.6, -9.2], [5.2, 5.4, 2], 'blue', t=.3); a.box('body', [-3.4, 15, -8.6], [6.8, 14.6, 1.4], 'blue', [-3, 0, 0], (0, 29, -8)); [a.box('body', [-3.8, 16 + 3.4 * k, -9.2], [7.6, 1.3, 1.6], 'gold', [-3, 0, 0], (0, 29, -8)) for k in range(4)]
    for k in range(9): g = (k - 4) * .5; a.lock('body', (11 * S(g), 30, 7.4 * C(g)), 6, 11 + 2 * (k % 2), 'linen', [-9, math.degrees(g), 0], t=.2 * (k % 2))
    # A cape of loose ends.
    for k in range(7): x = (k - 3) * 4.2; a.box('cape', [x - 2.3, 18 + 3 * (k % 3), 8 + .4 * (k % 2)], [4.5, 36 - 3 * (k % 3), 1.1], 'old' if k % 3 == 1 else 'linen', [7, 0, (k - 3) * 2.2], (x, 54, 8), ragged=1, t=.15 * (k % 2))
    # Head: wrapped, one glowing crack, and shades. Always shades.
    a.body('head', [(0, 62, 6, 13, 13), (0, 63, -1, 15, 15), (0, 61.6, -7, 12.4, 12)], 'linen'); [a.box('head', [-7.8, y, -8.6], [15.6, 2.2, 14.6], 'old' if y == 65 else 'linen', [0, 0, q], t=.2) for y, q in ((56.6, 4), (60.4, -5), (65, 7), (68, -3))]
    a.box('head', [-7.4, 63, -9.9], [6.8, 4.6, 1.6], 'gold', [0, 0, -4], both=True); a.box('head', [-6.8, 63.5, -10.4], [5.8, 3.7, 1.4], 'glass', [0, 0, -4], both=True, t=.2); a.box('head', [-6, 65.6, -10.7], [2, .9, .8], 'linen', [0, 0, -4], both=True, t=1.2); a.box('head', [-1.4, 65, -10], [2.8, 1.1, 1.2], 'gold'); a.box('head', [7.2, 64.6, -9], [1, 1.3, 10], 'gold', both=True)
    a.box('head', [-4, 57.6, -8.8], [8, 2.6, 1.4], 'dark'); a.box('jaw', [-4.6, 54, -8.6], [9.2, 3.8, 8], 'linen', t=-.2); a.box('jaw', [-3, 57, -8.9], [1.5, 1.3, 1], 'gold'); a.box('jaw', [1.2, 57, -8.9], [1.5, 1.3, 1], 'gold'); a.bar('jaw', (0, 54.6, -8), (0, 47, -9.4), 2.6, 2, 'blue', .2); [a.box('jaw', [-1.8, 48.4 + 2 * k, -10.2], [3.6, .8, 2.8], 'gold', [-10, 0, 0]) for k in range(3)]
    for i in range(6):
        u = i / 5; w = 9.4 + 3.4 * u; y = 72 - 4.6 * i; m = ('gold', 'blue')[i % 2]
        if i < 2: a.box('head', [-w + .6, y, -8.4 + i], [2 * w - 1.2, 3.6 if i == 0 else 3, 16], m, t=.2)
        else: a.box('head', [6.9 + .5 * i, y, -5 + .5 * i], [4.4 + .4 * i, 4.8, 9.6], m, [0, 0, 3 * i], both=True, t=.1); a.box('head', [-8.6, y, 5.6], [17.2, 4.8, 4], m)
    a.box('head', [-10, 70, -9.6], [20, 2, 3], 'gold', t=.5); a.horn('head', [(0, 71, -9.6), (0, 76, -12), (0, 80, -10.6), (0, 81, -13.6)], 3, 1.6, 'gold'); a.box('head', [-2.6, 76, -12.4], [5.2, 4, 1.6], 'blue', t=.3); a.box('head', [.5, 81, -14.6], [.9, .9, .9], 'ruby', both=True)
    # Arms and legs, and the microphone on a length of his own bandage.
    a.bone('arm_{s}', 'body', (15, 51, 0)); a.bone('arm_{s}_low', 'arm_{s}', (20.6, 39, -1)); a.bone('hand_{s}', 'arm_{s}_low', (21.6, 27.6, -7)); a.bone('mic', 'hand_r', (-21.6, 25, -9)); a.bone('crook', 'hand_l', (21.6, 25, -9))
    a.body('arm_{s}', [(16, 51.6, -4.6, 9, 8.6), (16, 51.6, 4.6, 9, 8.6)], 'linen', t=.2); [a.box('arm_{s}', [11.6 + 1.1 * k, 53.4 - 2.6 * k, -5.8], [9.4 - k * .4, 2.2, 11.6], ('gold', 'blue', 'gold')[k], [0, 0, -18], t=.2) for k in range(3)]
    for b, p, q, w0, w1, n in (('arm_{s}', (16.6, 49, 0), (20.6, 39, -1), 7.4, 6.4, 4), ('arm_{s}_low', (20.6, 39, -1), (21.6, 28, -7), 6.6, 5.6, 5)):
        a.bar(b, p, q, w0 * .8, w0 * .8, 'soul', .4)
        for i in range(n): u, v = lerp(p, q, (i + .06) / n), lerp(p, q, (i + .86) / n); w = w0 + (w1 - w0) * i / n; a.bar(b, u, v, w, w, 'old' if i == 2 else 'linen', 0, t=.3 * (i % 2))
    a.bar('arm_{s}_low', (21.2, 32.4, -4.6), (21.4, 29.6, -6.1), 7.6, 7.6, 'gold', t=.3); a.box('hand_{s}', [18.8, 22.4, -11], [5.6, 6, 5.6], 'skin'); [a.box('hand_{s}', [18.6, 22 + 1.5 * k, -12], [5.4, 1.2, 3], 'skin' if k != 2 else 'gold', t=.3) for k in range(4)]; a.lock('arm_{s}_low', (22, 36, 1), 4.4, 13, 'linen', [-10, 20, 12])
    a.bar('mic', (-21.6, 20, -9.4), (-21.6, 33, -9.4), 2.6, 2.6, 'dark', t=.3); a.bar('mic', (-21.6, 32.4, -9.4), (-21.6, 34.4, -9.4), 4.4, 4.4, 'gold'); ring8(a, 'mic', 34.2, 6, 3.2, 'gold', (-21.6, -9.4), t=.1); ring8(a, 'mic', 36, 1, 3.4, 'dark', (-21.6, -9.4)); ring8(a, 'mic', 40, 1.4, 2, 'gold', (-21.6, -9.4), t=.4); [a.horn('mic', [(-21.6, 20, -9.4), (-22.6, 12, -10), (-20, 6, -6), (-23, 3, 2)], 2, 1.4, 'linen')]
    a.bar('crook', (21.6, 4, -9.4), (21.6, 52, -9.4), 2.4, 2.4, 'blue', t=.2); [a.bar('crook', (21.6, y, -9.4), (21.6, y + 2.4, -9.4), 3, 3, 'gold') for y in range(6, 50, 7)]; a.horn('crook', [(21.6, 51, -9.4), (21.6, 58, -9.4), (21.6, 62, -12), (21.6, 62, -16), (21.6, 58, -18), (21.6, 55.6, -16)], 3, 2.2, 'gold')
    a.bone('leg_{s}', 'body', (6, 30, 0)); a.bone('leg_{s}_low', 'leg_{s}', (7, 16, -1))
    for b, p, q, w0, w1, n in (('leg_{s}', (6, 30, 0), (7, 16, -1), 9.4, 8, 4), ('leg_{s}_low', (7, 16, -1), (7.4, 3, 1), 8, 6.6, 4)):
        a.bar(b, p, q, w0 * .8, w0 * .8, 'soul', .3)
        for i in range(n): u, v = lerp(p, q, (i + .06) / n), lerp(p, q, (i + .86) / n); w = w0 + (w1 - w0) * i / n; a.bar(b, u, v, w, w, 'old' if i == 1 else 'linen', 0, t=.3 * (i % 2))
    a.box('leg_{s}_low', [3.6, 0, -7.6], [7.8, 2, 12], 'gold'); a.box('leg_{s}_low', [4, 1.8, -6.4], [7, 3.4, 10], 'linen', t=.1); a.box('leg_{s}_low', [3.6, 3.4, -4.6], [7.8, 1.6, 3], 'gold', t=.3); a.lock('leg_{s}_low', (9.6, 12, 3), 4, 10, 'old', [-16, 30, 10])
    A = {}
    def sway(l, n=1, k=1.):
        """He never quite stops dancing."""
        v = TAU * n / l; return {('body', P): lambda t: (.8 * k * S(v * t), -.9 * k * abs(S(v * t)), 0), ('head', R): lambda t: (5 * k * S(2 * v * t), 7 * k * S(v * t), 4 * k * S(v * t)), ('cape', R): lambda t: (6 + 3 * S(v * t - .8), 0, 2 * S(v * t - .5)), ('chain', R): lambda t: (-3 * S(2 * v * t - .6), 0, 4 * S(v * t - .5)),
                ('arm_l', R): lambda t: (-22 + 4 * S(v * t), 0, 8), ('arm_r', R): lambda t: (-34 + 6 * S(2 * v * t), 0, -10), ('arm_r_low', R): lambda t: (-56 + 5 * S(2 * v * t), 18, 0), ('arm_l_low', R): lambda t: (-14, 0, 0), ('crook', R): lambda t: (36 - 4 * S(v * t), 0, -8), ('mic', R): lambda t: (34, 0, 0), ('jaw', R): lambda t: (3 + 3 * S(4 * v * t), 0, 0), ('leg_{s}', R): lambda t: (-2, 0, 3)}
    act = lambda l, ch, n=None: clip(l, False, merge(sway(l, n or max(1, round(l / 1.4))), ch), .05)
    A['idle'] = clip(2.8, True, sway(2.8, 1), .1); v = TAU / 1.1
    A['walk'] = clip(1.1, True, merge(sway(1.1), {('leg_l', R): lambda t: (26 * S(v * t), 0, 2), ('leg_r', R): lambda t: (-26 * S(v * t), 0, -2), ('leg_l_low', R): lambda t: (34 * max(0, C(v * t)), 0, 0), ('leg_r_low', R): lambda t: (34 * max(0, -C(v * t)), 0, 0), ('cape', R): lambda t: (18 + 4 * S(v * t), 0, 0)}), .05)
    A['mic'] = act(1.4, {('body', R): lambda t: (0, -40 * hump(t, 0, .5, .74) + 62 * hold(t, .55, .78, 1, 1.35), 0), ('arm_r', R): lambda t: (-40 - 30 * hold(t, .2, .5, 1, 1.35), 0, -14 - 64 * hold(t, .2, .5, 1, 1.3)), ('arm_r_low', R): lambda t: (-56 + 46 * hold(t, .4, .7, 1, 1.35), 18 * (1 - hold(t, .4, .7, 1, 1.3)), 0), ('mic', R): lambda t: (34 - 110 * hold(t, .5, .7, 1, 1.35), 0, 0), ('leg_r', R): lambda t: (18 * hold(t, .2, .5, 1, 1.3), 0, -6)})     # .75
    A['drop'] = act(2, {('arm_r', R): lambda t: (-34 - 92 * hold(t, .1, .5, .9, 1.02) + 20 * hold(t, 1, 1.1, 1.5, 1.9), 0, -24), ('arm_r_low', R): lambda t: (-56 + 50 * hold(t, .1, .5, 1.5, 1.9), 0, 0), ('mic', P): lambda t: (0, -44 * hold(t, .9, 1.08, 1.5, 1.9) + 8 * hump(t, .7, .85, 1), 0), ('mic', R): lambda t: (34 - 200 * hold(t, .8, 1.08, 1.5, 1.9), 0, 0), ('head', R): lambda t: (-16 * hold(t, .1, .5, .9, 1.1) + 14 * hold(t, 1, 1.2, 1.5, 1.9), 30 * hold(t, 1, 1.2, 1.5, 1.9), 0)})     # 1.05
    A['beetles'] = act(2, {('arm_{s}', R): lambda t: (-40 - 80 * hold(t, .1, .5, 1.4, 1.9), 0, 46 * hold(t, .1, .5, 1.4, 1.9)), ('arm_{s}_low', R): lambda t: (-20, 0, 0), ('jaw', R): lambda t: (34 * hold(t, .4, .6, 1.5, 1.8), 0, 0), ('head', R): lambda t: (-22 * hold(t, .3, .6, 1.5, 1.8), 6 * S(t * 14), 0), ('body', R): lambda t: (-8 * hold(t, .2, .5, 1.4, 1.9), 0, 0), ('cape', R): lambda t: (40 * hold(t, .3, .6, 1.5, 1.9), 0, 0)})
    A['encore'] = act(8, {('arm_l', R): lambda t: (-22 - 70 * hold(t, .3, .9, 7.2, 7.8), 0, 20 * hold(t, .3, .9, 7.2, 7.8)), ('arm_l_low', R): lambda t: (-14 * (1 - hold(t, .3, .9, 7.2, 7.8)), 0, 0), ('crook', R): lambda t: (36 + 54 * hold(t, .3, .9, 7.2, 7.8), 0, -8), ('arm_r', R): lambda t: (-80 * hold(t, .6, 1, 7.2, 7.8) - 34 * (1 - hold(t, .6, 1, 7.2, 7.8)), 0, -10), ('arm_r_low', R): lambda t: (-70 - 20 * hold(t, .6, 1, 7.2, 7.8), 30, 0),
                            ('jaw', R): lambda t: (16 * hold(t, .9, 1.2, 7, 7.5) * (1 + S(t * 9)), 0, 0), ('body', P): lambda t: (1.6 * S(TAU * t), -2 * abs(S(TAU * t)), 0), ('leg_{s}', R): lambda t: (-4 * abs(S(TAU * t)), 0, 6)}, 6)
    A['arrive'] = clip(2, False, merge(sway(2), {('root', P): lambda t: (0, -84 * (1 - ease(t, 0, 1.3)), 0), ('arm_{s}', R): lambda t: (-150 * (1 - ease(t, 1.1, 1.8)) - 28 * ease(t, 1.1, 1.8), 0, 10)}), .05)
    A['stunned'] = clip(2, True, {('body', P): lambda t: (0, -15, 0), ('body', R): lambda t: (14, 12 * S(math.pi * t), 5 * S(math.pi * t)), ('head', R): lambda t: (16, 24 * S(math.pi * t), 12 * S(TAU * t)), ('arm_{s}', R): lambda t: (12, 0, -20), ('arm_{s}_low', R): lambda t: (-40, 40, 0), ('leg_{s}', R): lambda t: (-84, 0, 14), ('leg_{s}_low', R): lambda t: (88, 0, 0), ('jaw', R): lambda t: (22, 0, 0), ('cape', R): lambda t: (10, 0, 5 * S(math.pi * t)), ('crook', R): lambda t: (60, 0, 0), ('mic', R): lambda t: (120, 0, 0)}, .1)
    A['death'] = clip(3, False, merge(sway(3, 2), {('body', R): lambda t: (-20 * hump(t, .1, .6, 1.2), 1080 * ease(t, .6, 2.6) ** 1.6, 0), ('arm_{s}', R): lambda t: (-120 * ease(t, .1, .6), 0, 30), ('root', Z): lambda t: [max(.02, 1 - ease(t, 1.5, 2.8))] * 3, ('head', P): lambda t: (0, 22 * hump(t, 1.2, 1.9, 2.8), 0)}), .05)
    return a, A

# ---------------------------------------------------------------- Vincent van Gecko, and his three pots
PAINT = {'red': ramp('7c0c14 b81c20 f04434 ff8c6c ffd8c4'), 'blue': ramp('0c2c94 1c50d0 3c8cf8 88c4ff e0f2ff'), 'yellow': ramp('a86400 e09c08 ffd230 fff088 fffce0')}
def gecko():
    a = Sculpt({**BASE, 'skin': ('scale', ramp('1c3420 2e5430 487c44 6ca45c 98c880 cce8b0')), 'belly': ('scale', ramp('8c8450 b4ac70 d8d098 f0eabc fffce4')), 'straw': ('fur', ramp('6a4410 9c6c1c cc9c34 ecc860 fcec9c')), 'beard': ('fur', ramp('5c1c08 94340c cc5c18 f08c34 fcc070')), 'smock': ('fur', ramp('142444 223c6c 365c98 5484c0 84b0e0 bcd8f4')), 'wood': ('fur', ramp('3c200e 643818 905628 b87c44 dca870')), 'white': ('plate', ramp('a8a49c d0ccc0 f0ece0 ffffff')), 'pupil': ('plate', ramp('060808 101818 20302c')),
                'eye': ('plate', ramp('6c3c04 b87810 f0b830 fce480 fffcd8')), 'tongue': ('fur', ramp('6c1828 a83048 dc5c70 f89ca4')), 'hair': ('fur', ramp('4c4440 8c8078 c8bcb0 f0e8dc')), 'gold': GOLD, **{k: ('glow', v) for k, v in PAINT.items()}})
    a.bone('root'); a.bone('body', 'root', (0, 26, 2)); a.bone('head', 'body', (0, 48, -4)); a.bone('jaw', 'head', (0, 50, -8)); a.bone('tongue', 'head', (0, 50.6, -5)); a.bone('hat', 'head', (0, 62, -4)); a.bone('tail', 'body', (0, 25, 8)); a.bone('tail2', 'tail', (0, 12, 26)); a.bone('tail3', 'tail2', (0, 12, 42))
    three = lambda f: [f(c) for c in PAINT]
    def wet(bone, parent, pivot, draw): [(a.bone(f'{bone}_{c}', parent, pivot), draw(f'{bone}_{c}', c)) for c in PAINT]
    # A painter's smock that has seen every one of his pictures, over a round belly.
    a.body('body', [(0, 26, 7, 17, 15), (0, 27, 0, 21, 18), (0, 27, -6, 17, 15)], 'belly'); a.body('body', [(0, 37, 6, 17, 17), (0, 38, 0, 20, 21), (0, 38.6, -6, 16, 17)], 'smock')
    for k in range(13): g = (k - 6) * .46; a.lock('body', (11 * S(g), 33, 1.4 - 9.4 * C(g)), 6.4, 12 + 2 * (k % 2), 'smock', [11, -math.degrees(g), 0], t=.2 * (k % 2) - .1)
    a.box('body', [-5, 44, -10.4], [10, 3.6, 3], 'beard', t=-.3); a.box('body', [1, 42.6, -11], [6, 4.4, 2.4], 'white', [0, 0, 16], both=True); a.box('body', [-1.6, 43, -11.8], [3.2, 3.4, 3], 'white', t=.3)
    for x, y, w, c in ((-7, 36, 4, 'red'), (-3, 31, 3, 'yellow'), (5, 34, 4.4, 'blue'), (7.6, 39, 2.6, 'yellow'), (1, 37.6, 2.4, 'red'), (-8, 29, 2.8, 'blue')): a.box('body', [x - w / 2, y - w / 2, -10.3 + abs(x) * .22], [w, w, 1], c, [0, -x * 3, 30 + x * 9], t=-.5)
    a.box('body', [-11, 24.6, -7.6], [22, 2.4, 16], 'wood', t=.3); [a.bar('body', (x, 24, -8.6), (x + q, 33, -9.8), 1.2, 1.2, 'wood', t=.5) for x, q in ((6, 1), (8, 2.4))]; a.box('body', [6, 32.6, -10.6], [2, 3, 1.6], 'hair'); a.box('body', [9.4, 32.6, -10.4], [2, 3, 1.6], 'hair')
    # Crest and cheeks take the colour of the day.
    wet('crest', 'body', (0, 36, 9), lambda b, c: [a.horn(b, [(0, 46 - 5 * i, 8 + 1.2 * i), (0, 50 - 5.4 * i, 13 + 1.4 * i), (0, 49 - 5.4 * i, 16 + 1.4 * i)], 4.4, 1.2, c, t=.2 * (i % 2)) for i in range(4)])
    a.body('head', [(0, 53, 5, 15, 13), (0, 54, -3, 18, 15), (0, 53.4, -10, 16, 12), (0, 52.4, -15, 12, 8.6)], 'skin', t=.1); a.body('jaw', [(0, 48.4, -3, 15, 5), (0, 48, -10, 13.4, 4.6), (0, 48.4, -14.6, 9, 3.6)], 'belly'); a.box('head', [-7.6, 49.8, -14.6], [15.2, 1, 12], 'tongue', t=-1); [a.box('head', [x - .5, 55, -18.3], [1, 1, 1], 'pupil') for x in (-2, 2)]
    a.body('head', [(8.6, 58, -9, 5, 7.6), (8.8, 58, -3, 5.4, 8)], 'skin', t=.4); a.body('head', [(-8.6, 58, -9, 5, 7.6), (-8.8, 58, -3, 5.4, 8)], 'skin', t=.4); a.bone('eye_{s}', 'head', (9.4, 58, -7)); a.box('eye_{s}', [9.2, 55, -10.4], [2.8, 6, 6.4], 'eye', [0, -16, 0]); a.box('eye_{s}', [11.4, 55.4, -8.6], [1, 5.2, 1.7], 'pupil', [0, -16, 0]); a.box('eye_{s}', [11.7, 58.8, -9.6], [.8, 1.3, 1.3], 'white', [0, -16, 0], t=1)
    wet('cheek', 'head', (0, 52, -12), lambda b, c: [a.box(b, [5.6, 51, -14.6], [3.6, 3, 3.4], c, [0, -24, 0], both=True)])
    for k in range(11): g = (k - 5) * .3; a.lock('jaw', (8.6 * S(g), 48.4, -2 - 11.6 * C(g)), 4, 8 - abs(k - 5) * .5 + (k % 2), 'beard', [12, -math.degrees(g), 0], t=.25 * (k % 2))
    a.box('tongue', [-1.6, 49.8, -15], [3.2, 1.6, 10], 'tongue'); a.box('tongue', [-2.2, 49.4, -17], [4.4, 2.4, 3], 'tongue', t=.3)
    # The straw hat, with three candles on it for working late.
    for q, f in ((0, .95), (45, .95)): a.box('hat', [-15 * f, 61.4, -18 * f], [30 * f, 1.8, 30 * f], 'straw', [-5, q, 0], (0, 62, -3), t=.1, ragged=1); a.box('hat', [-9 * f, 63, -12 * f], [18 * f, 6.4, 18 * f], 'straw', [-5, q, 0], (0, 62, -3), t=.3)
    a.box('hat', [-9.2, 63.2, -12.2], [18.4, 2.6, 18.4], 'smock', [-5, 0, 0], (0, 62, -3)); a.box('hat', [-6, 69, -9], [12, 1.6, 12], 'straw', [-5, 0, 0], (0, 62, -3), t=.5)
    for x, z, h in ((-10, -12, 5), (0, -15.4, 6), (10.4, -11, 4)): a.bar('hat', (x, 63.4, z), (x, 63.4 + h, z), 2.6, 2.6, 'white'); a.box('hat', [x - .8, 64 + h, z - .8], [1.6, 2.8, 1.6], 'yellow', [0, 45, 0], t=.4)
    # Limbs with round toes, a palette, and a brush as long as he is.
    a.bone('arm_{s}', 'body', (10, 42, -1)); a.bone('arm_{s}_low', 'arm_{s}', (17, 33, -4)); a.bar('arm_{s}', (9, 43, -1), (17, 33, -4), 7.6, 8, 'smock', 1); a.bar('arm_{s}_low', (17, 33, -4), (19, 27, -14), 5, 5, 'skin', 1); a.bar('arm_{s}_low', (17, 33.4, -3.6), (17.8, 31, -7.4), 8, 8, 'smock', t=.3); [a.bar('arm_{s}_low', (19, 27, -14), (19 + x, 26 + abs(x) * .3, -18), 1.7, 1.7, 'skin', t=.3) for x in (-2.6, 0, 2.6)]; [a.box('arm_{s}_low', [17.7 + x, 24.6 + abs(x) * .3, -19.6], [2.6, 2.6, 2.6], 'belly') for x in (-2.8, 0, 2.8)]
    a.bone('palette', 'arm_l_low', (19, 29, -16)); q = [(14, 0, 8), (17, 5, 7), (15, -6, 6)]
    for w, l in ((19, 11), (15, 15.6), (10, 18)): a.box('palette', [20 - w / 2, 29.4, -19 - l / 2], [w, 1.4, l], 'wood', [0, 18, 10], (20, 30, -19), t=.3)
    for (x, z), c in zip(((14.4, -22), (19.6, -25.6), (25.6, -22)), PAINT): a.box('palette', [x - 1.9, 30.4, z - 1.9], [3.8, 1.8, 3.8], c, [0, 30, 10], t=-.2)
    a.box('palette', [24, 30.3, -16], [3, 1, 2.6], 'hair', [0, 18, 10])
    a.bone('brush', 'arm_r_low', (-19, 27, -17)); a.bar('brush', (-19, 8, -11), (-19, 54, -25), 2.4, 2.4, 'wood', t=.3); a.bar('brush', (-19, 53, -24.7), (-19, 59, -26.5), 4.4, 4.4, 'gold'); [a.lock('brush', (-19 + x, 69, -29.6 + z), 3.4, 11, 'hair', [-17, 0, x * 3], t=.1 * x) for x in (-1.6, 1.6) for z in (-1, 1)]
    wet('tip', 'brush', (-19, 62, -27), lambda b, c: [a.box(b, [-22, 61.4, -31.4], [6, 7, 6.4], c, [-17, 0, 0]), a.box(b, [-21, 67.6, -32], [4, 4.6, 4.2], c, [-17, 0, 0], t=.4), a.lock(b, (-17, 62, -31), 2, 5, c, [0, 0, 0])])
    a.bone('leg_{s}', 'body', (8, 25, 2)); a.bone('leg_{s}_low', 'leg_{s}', (13, 14, -3)); a.bar('leg_{s}', (7, 26, 2), (13, 14, -3), 9, 9.6, 'skin', 1); a.bar('leg_{s}_low', (13, 14, -3), (12, 3, 3), 6, 6, 'skin', 1); a.box('leg_{s}_low', [8.4, 0, -4], [7.4, 3, 8], 'skin'); [a.bar('leg_{s}_low', (12 + x * .5, 1.6, -3), (12 + x * 1.3, 1.2, -8.4), 2, 1.8, 'skin', t=.2) for x in (-4, 0, 4)]; [a.box('leg_{s}_low', [10.3 + x * 1.3, 0, -11], [3.4, 2.4, 3.4], 'belly') for x in (-4, 0, 4)]
    a.horn('tail', [(0, 25, 6), (0, 16, 16), (0, 12, 26)], 11, 8.4, 'skin'); a.horn('tail2', [(0, 12, 26), (0, 9, 34), (0, 12, 42)], 8.4, 6, 'skin'); a.horn('tail3', [(0, 12, 42), (0, 20, 47), (0, 28, 44), (0, 29, 37), (0, 23, 35), (0, 20, 39)], 6, 2.4, 'skin'); [a.bar(b, p, q, w, w, 'belly', t=-.3) for b, p, q, w in (('tail', (0, 17.6, 14), (0, 15, 18), 11.2), ('tail2', (0, 9.8, 31), (0, 9, 34.6), 8.6))]
    wet('swirl', 'tail3', (0, 24, 42), lambda b, c: [a.horn(b, [(0, 28.6, 40.6), (0, 29, 37), (0, 23, 35), (0, 20, 39)], 5, 3.4, c)])
    A = {}
    def alive(l, n=1):
        v = TAU * n / l; return {('body', P): lambda t: (0, .7 * S(v * t), 0), ('head', R): lambda t: (2 * S(v * t), 8 * S(v * t - .4), 3 * S(v * t)), ('tail', R): lambda t: (0, 12 * S(v * t), 0), ('tail2', R): lambda t: (0, 14 * S(v * t - .7), 0), ('tail3', R): lambda t: (0, 10 * S(v * t - 1.3), 0), ('eye_l', R): lambda t: (16 * S(v * t), 0, 0), ('eye_r', R): lambda t: (16 * S(v * t + 2), 0, 0),
                ('arm_r', R): lambda t: (-20 + 3 * S(v * t), 0, 0), ('arm_l', R): lambda t: (-12 - 3 * S(v * t), 0, 0), ('tongue', Z): lambda t: (1, 1, .05), ('hat', R): lambda t: (1.5 * S(v * t - .6), 0, 0), ('leg_{s}', R): lambda t: (0, 0, 2)}
    act = lambda l, ch: clip(l, False, merge(alive(l, max(1, round(l / 1.6))), ch), .05)
    A['idle'] = clip(3, True, merge(alive(3), {('brush', R): lambda t: (0, 0, 8 * S(TAU * t / 1.5))}), .1); v = TAU / .9
    A['walk'] = clip(.9, True, merge(alive(.9), {('leg_l', R): lambda t: (32 * S(v * t), 0, 4), ('leg_r', R): lambda t: (-32 * S(v * t), 0, -4), ('leg_l_low', R): lambda t: (30 * max(0, C(v * t)), 0, 0), ('leg_r_low', R): lambda t: (30 * max(0, -C(v * t)), 0, 0), ('body', R): lambda t: (8, 7 * S(v * t), 0)}), .05)
    A['stroke'] = act(1.3, {('arm_r', R): lambda t: (-20 - 100 * hump(t, 0, .42, .66) + 30 * hold(t, .5, .68, .9, 1.25), 0, -20 * hold(t, .1, .4, .9, 1.25)), ('body', R): lambda t: (-8 * hump(t, 0, .4, .6) + 20 * hold(t, .5, .68, .9, 1.25), -24 * hump(t, 0, .4, .62) + 26 * hold(t, .5, .68, .9, 1.25), 0), ('brush', R): lambda t: (70 * hold(t, .5, .68, .9, 1.25), 0, 0)})     # .65
    A['splatter'] = act(2, {('arm_l', R): lambda t: (-12 - 78 * sum(hump(t, .05 + .45 * i, .4 + .45 * i, .7 + .45 * i) for i in range(3)), 0, 0), ('palette', R): lambda t: (-50 * sum(hump(t, .25 + .45 * i, .5 + .45 * i, .75 + .45 * i) for i in range(3)), 0, 0), ('body', R): lambda t: (10 * sum(hump(t, .25 + .45 * i, .5 + .45 * i, .75 + .45 * i) for i in range(3)), 20 * hold(t, .1, .4, 1.5, 1.9), 0)})     # .5, .95, 1.4
    A['lick'] = act(1.6, {('tongue', Z): lambda t: (1, 1, .05 + 11 * hump(t, .66, .8, 1.1)), ('jaw', R): lambda t: (30 * hold(t, .4, .66, 1, 1.3), 0, 0), ('head', R): lambda t: (-16 * hump(t, .1, .5, .72) + 6 * hold(t, .6, .75, 1, 1.4), 0, 0), ('body', R): lambda t: (-6 * hump(t, 0, .5, .7) + 10 * hold(t, .6, .75, 1, 1.4), 0, 0), ('eye_{s}', R): lambda t: (0, 30 * hold(t, .1, .5, 1, 1.4), 0)})     # .8
    A['repaint'] = act(1.8, {('arm_r', R): lambda t: (-60 - 30 * C(t * 9), 30 * S(t * 9), 0), ('body', R): lambda t: (0, 360 * ease(t, .3, 1.5), 0), ('arm_l', R): lambda t: (-60 * hold(t, .2, .5, 1.3, 1.7), 0, 40 * hold(t, .2, .5, 1.3, 1.7)), ('hat', P): lambda t: (0, 8 * hump(t, .4, .9, 1.4), 0)})
    A['arrive'] = clip(2, False, merge(alive(2), {('root', Z): lambda t: [max(.03, ease(t, 0, .9))] * 2 + [max(.03, ease(t, .8, 1.5))], ('arm_r', R): lambda t: (-120 * (1 - ease(t, 1.4, 1.9)) - 20, 0, 0)}), .05)
    A['stunned'] = clip(2, True, {('body', P): lambda t: (0, -15, 0), ('body', R): lambda t: (-10, 0, 6 * S(math.pi * t)), ('head', R): lambda t: (14, 16 * S(math.pi * t), 10 * S(TAU * t)), ('jaw', R): lambda t: (20, 0, 0), ('tongue', Z): lambda t: (1, 1, 1), ('tongue', R): lambda t: (40, 0, 0), ('leg_{s}', R): lambda t: (-70, 0, 20), ('leg_{s}_low', R): lambda t: (40, 0, 0), ('arm_{s}', R): lambda t: (30, 0, 30), ('eye_l', R): lambda t: (360 * t / 2, 0, 0), ('eye_r', R): lambda t: (-360 * t / 2, 0, 0), ('hat', R): lambda t: (0, 0, 14), ('hat', P): lambda t: (3, -2, 0), ('brush', R): lambda t: (60, 0, 0), ('tail', R): lambda t: (30, 8 * S(math.pi * t), 0)}, .1)
    A['death'] = clip(3, False, merge(alive(3), {('body', R): lambda t: (-80 * ease(t, .5, 1.2), 0, 0), ('body', P): lambda t: (0, -14 * ease(t, .5, 1.2), 0), ('arm_r', R): lambda t: (-120 * hump(t, 0, .5, 1.3), 0, 0), ('hat', P): lambda t: (0, 18 * hump(t, .5, 1, 1.6), 0), ('root', Z): lambda t: [1 + .5 * ease(t, 1.7, 2.5), max(.02, 1 - ease(t, 1.7, 2.5)), 1 + .5 * ease(t, 1.7, 2.5)]}), .05)
    for i, c in enumerate(PAINT): A[f'wear_{i}'] = clip(1, True, {(f'{b}_{o}', Z): (lambda v: lambda t: (v,) * 3)(1. if o == c else .001) for b in ('crest', 'cheek', 'tip', 'swirl') for o in PAINT}, 1)
    return a, A
def paintpot(c):
    def f():
        """A pot of paint that ran over."""
        a = Sculpt({'pot': ('plate', ramp('3c342c 64584a 90826e b8aa94 dcd0ba f4ecdc')), 'wood': ('fur', ramp('3c200e 643818 905628 b87c44')), 'hair': ('fur', ramp('4c4440 8c8078 c8bcb0 f0e8dc')), 'paint': ('glow', PAINT[c])}); a.bone('root')
        for w, l, q, t in ((38, 30, 10, -.5), (30, 40, 38, -.4), (26, 24, 70, -.2)): a.box('root', [-w / 2, 0, -l / 2], [w, .7 + .1 * t, l], 'paint', [0, q, 0], t=t)
        for g, r, w in ((.4, 21, 7), (1.7, 23, 5), (2.9, 20, 8), (4.1, 24, 5), (5.2, 21, 6)): a.box('root', [r * S(g) - w / 2, 0, r * C(g) - w / 2], [w, .5, w], 'paint', [0, 40 * g, 0], t=-.3)
        for y, h, r, t in ((0, 2, 6.4, -.2), (2, 8, 7.4, 0), (10, 2, 8, .4)): ring8(a, 'root', y, h, r, 'pot', t=t)
        ring8(a, 'root', 11, 1.6, 6.8, 'paint', t=.2); [a.lock('root', (7.8 * S(g), 12.4, 7.8 * C(g)), 3.4, l, 'paint', [-6, math.degrees(g), 0]) for g, l in ((.3, 9), (1.5, 6), (2.6, 11), (4, 7), (5.3, 8))]
        a.bar('root', (1, 9, 0), (7, 25, -3), 1.6, 1.6, 'wood'); a.bar('root', (7, 25, -3), (8.6, 29, -3.7), 2.6, 2.6, 'hair'); a.box('root', [7.6, 28, -5], [2.6, 3.4, 2.6], 'paint', [-10, 0, -20], t=.3)
        return a, {'idle': clip(3, True, {('root', Z): lambda t: (1 + .015 * S(TAU * t / 3), 1, 1 + .015 * S(TAU * t / 3))}, .2)}
    return f

# ---------------------------------------------------------------- Ursa Minor Inconvenience: a constellation who was asleep
def ursa():
    a = Sculpt({**BASE, 'night': ('fur', ramp('0a0c24 121638 1e2454 303a78 4a58a0 7486c8')), 'dusk': ('fur', ramp('241440 3a2062 583488 7c50ac a47ccc ccacec')), 'muzzle': ('fur', ramp('4a4870 706e9c 9c9cc4 c8c8e4 eeeefc')), 'star': ('glow', ramp('c88c20 f0c040 ffe888 fffbd8 ffffff')), 'line': ('glow', ramp('3050b0 5c88e8 a0c4ff e0f0ff ffffff')), 'cap': ('fur', ramp('3c1c50 5e2c74 8844a0 b468c4 dc9ce0 f8d4f8')), 'down': ('fur', ramp('8c8cb0 b4b4d0 dcdcec f8f8ff ffffff')), 'eye': ('eye', ramp('302808 a08010 fcd840 fff4a0 ffffff')), 'clawb': ('horn', ramp('787894 a8a8c4 d8d8ec ffffff')), 'moon': ('glow', ramp('8890b8 b8c0e0 e4e8fc ffffff'))})
    a.bone('root'); a.bone('body', 'root', (0, 36, 6)); a.bone('neck', 'body', (0, 44, -18)); a.bone('head', 'neck', (0, 48, -28)); a.bone('jaw', 'head', (0, 44, -34)); a.bone('cap', 'head', (0, 58, -30)); a.bone('cap2', 'cap', (9, 68, -24)); a.bone('stars', 'body', (0, 40, 2))
    a.body('body', [(0, 36, 27, 24, 24), (0, 37, 17, 33, 32), (0, 38, 3, 34, 33), (0, 42, -11, 34, 34), (0, 43, -20, 26, 26)], 'night'); a.body('body', [(0, 59, 6, 16, 8), (0, 62, -8, 20, 9), (0, 60, -16, 14, 8)], 'dusk', t=.2)
    for r, (y, x, m) in enumerate(((54, 14, 'dusk'), (44, 17.4, 'night'), (33, 16.6, 'night'))):
        for k in range(7): a.lock('body', (x, y, -16 + 7.4 * k + 2 * (r % 2)), 7.6, 10, m, [-18, 84, 8 - 3 * r], both=True, t=.3 * (k % 2) - .15 * r)
    for k in range(8): a.lock('body', ((k % 2) * 3 - 1.5, 62 - .6 * max(0, k - 3) ** 1.5, -18 + 6.2 * k), 8, 9, 'dusk', [62, 10 * (k % 2) - 5, 0], t=.3 * (k % 2) + .1)
    a.box('body', [-5, 38, 27], [10, 9, 7], 'dusk', [-20, 0, 0], t=.3); a.box('body', [-4, 41, 31], [8, 7, 5], 'muzzle', [-20, 0, 0])
    # The stars on her sides, and the lines somebody drew between them long ago.
    pts = [(46, 22), (52, 12), (47, 2), (54, -7), (44, -14), (35, -6), (37, 8)]; side = lambda y, z: 18.4 - .012 * (y - 40) ** 2 - .006 * (z - 2) ** 2
    for u, v in zip(pts, pts[1:] + [pts[2]]): a.bar('stars', (side(*u) + .6, *u), (side(*v) + .6, *v), .8, .8, 'line', both=True)
    for i, (y, z) in enumerate(pts):
        w = 3.6 if i in (0, 3, 5) else 2.6; x = side(y, z); [a.box('stars', [x, y - w / 2, z - w / 2], [1.6, w, w], 'star', [q, 0, 0], (x, y, z), both=True, t=.3) for q in (0, 45)]
    for x, y, z in ((6, 64.4, -6), (-5, 65, 2), (3, 62, 12), (-8, 62, -13), (0, 55, 24)): a.box('stars', [x - 1, y, z - 1], [2, 1.4, 2], 'star', [0, 45, 0])
    # Head: broad, kind, and woken far too early.
    a.body('neck', [(0, 45, -14, 25, 25), (0, 47, -24, 22, 22)], 'night', t=.1); [a.lock('neck', (12 * S(g), 48 + 9 * C(g), -23), 8, 13, 'dusk', [58, 0, -math.degrees(g)], t=.25 * (k % 2)) for k, g in enumerate([-2.2, -1.5, -.8, 0, .8, 1.5, 2.2])]
    a.body('head', [(0, 50, -24, 21, 19), (0, 50.6, -32, 22, 20), (0, 49, -38, 17, 15)], 'night', t=.25); a.body('head', [(0, 46, -38, 12.6, 9), (0, 45.6, -45, 10, 7.4)], 'muzzle'); a.box('head', [-3, 47, -50.4], [6, 3.8, 3], 'nose', t=.4); a.body('jaw', [(0, 41.4, -33, 11, 4.4), (0, 41.2, -43.6, 8, 3.4)], 'muzzle', t=-.3); a.box('jaw', [-3, 42.8, -44], [6, .8, 9], 'nose', t=-.4); [a.horn('head', [(x, 42.6, -46), (x, 39.6, -46.4)], 1.6, .7, 'clawb', both=x > 0) for x in (2.8,)]
    a.box('head', [4.2, 51.4, -41], [5.6, 5, 2.4], 'eye', [0, -16, 0], both=True, slit=0); a.bone('lid_{s}', 'head', (7.3, 57, -40)); a.box('lid_{s}', [3.8, 55.4, -41.8], [6.6, 3.4, 3], 'dusk', [0, -16, 8]); a.box('body', [-6, 36, -28.4], [12, 3, 2], 'moon', [0, 0, 0]); [a.box('body', [x - 2, 37.6, -28.2], [4, 4.6, 2], 'moon', [0, 0, 24 * (1 if x < 0 else -1)]) for x in (-6.6, 6.6)]; a.box('head', [4.8, 50.6, -40.2], [5, 1.4, 1.8], 'dusk', [0, -16, 0], both=True, t=-.5)
    a.bone('ear_{s}', 'head', (9, 58, -28)); a.body('ear_{s}', [(10.4, 61, -25.6, 8, 8.4), (10.4, 61, -28.6, 8, 8.4)], 'night', t=.3); a.box('ear_{s}', [7.8, 58.6, -30.9], [5.2, 5, 1], 'cap', t=-.3)
    a.box('head', [-3.2, 56.8, -43], [6.4, 6.4, 1.6], 'moon', [-14, 0, 45], (0, 58, -42)); a.box('head', [-1.4, 58, -43.6], [5, 5, 1.6], 'night', [-14, 0, 45], (0, 58, -42), t=.3)
    # A nightcap with a star where the bobble should be.
    for y, h, r, t in ((59.4, 3.6, 8, .4),): ring8(a, 'cap', y, h, r, 'down', (1, -29), t=t)
    for i in range(3): ring8(a, 'cap', 62.4 + 3 * i, 3.4, 7 - 1.5 * i, 'cap' if i % 2 == 0 else 'down', (1 + 2.4 * i, -28.6 + 1.4 * i), t=.1 * i)
    a.horn('cap2', [(7, 70, -25), (13, 73, -22), (18, 69, -20), (20, 61, -19)], 5.4, 2.8, 'cap'); [a.box('cap2', [17.8, 53.6, -21.4], [5, 5, 5], 'star', q, (20.3, 56.1, -19), t=.3) for q in ([0, 0, 0], [45, 0, 0], [0, 45, 0], [0, 0, 45])]
    limbs(a, ((12, 38, -14), (15.4, 21, -13), (15, 4, -16), 15, 11.6), ((11.6, 34, 18), (15, 19, 15), (13.6, 4, 21), 16, 11), ('night', 'night', 'dusk'), (13, 5.6, 15), 4, 'clawb')
    for n, x, y, z in (('leg_f{s}_low', 21.6, 14, -14), ('leg_b{s}_low', 20, 14, 19)): a.box(n, [x - .6, y, z], [1.4, 2.4, 2.4], 'star', [45, 0, 0])
    A = {}; nod = 'lid_{s}'
    feet = (('fl', 0), ('br', .25), ('fr', TAU / 2), ('bl', TAU / 2 + .25))
    def alive(l, n=1):
        v = TAU * n / l; return {('body', P): lambda t: (0, .8 * S(v * t), 0), ('neck', R): lambda t: (3 * S(v * t - .3), 3 * S(v * t * .5) if n % 2 == 0 else 0, 0), ('cap2', R): lambda t: (0, 0, 8 * S(v * t - .8)), ('ear_l', R): lambda t: (0, 0, -10 * hump(t, .4, .5, .6)), ('jaw', R): lambda t: (2 + 2 * S(v * t), 0, 0), ('stars', Z): lambda t: (1 + .012 * S(2 * v * t), 1, 1), (nod, P): lambda t: (0, .3, 0)}
    act = lambda l, ch: clip(l, False, merge(alive(l, max(1, round(l / 1.6))), ch), .05)
    A['idle'] = clip(3.2, True, merge(alive(3.2), {(nod, P): lambda t: (0, .3 - 2.2 * hold(t, 1.4, 2, 2.5, 2.7), 0), ('head', R): lambda t: (12 * hold(t, 1.4, 2.2, 2.5, 2.7), 0, 0)}), .08); v = TAU / 1.1
    gait = lambda v, k: {(f'leg_{e}', R): (lambda ph: lambda t: (k * S(v * t + ph), 0, 0))(ph) for e, ph in feet} | {(f'leg_{e}_low', R): (lambda ph: lambda t: (k * max(0, C(v * t + ph)), 0, 0))(ph) for e, ph in feet}
    A['walk'] = clip(1.1, True, merge(alive(1.1), gait(v, 24), {('body', R): lambda t: (0, 0, 3 * S(v * t)), ('head', R): lambda t: (4 * S(2 * v * t), 0, -3 * S(v * t))}), .05)
    A['claw'] = act(1.3, {('body', R): lambda t: (-22 * hold(t, .05, .4, .5, .7) + 4 * hump(t, .6, .7, 1), 0, 0), ('leg_fr', R): lambda t: (-80 * hold(t, .05, .4, .5, .68) - 26 * hold(t, .6, .7, .9, 1.25), 0, -26 * hold(t, .05, .4, .5, .7)), ('leg_fl', R): lambda t: (-20 * hold(t, .05, .4, .5, .7), 0, 0), ('head', R): lambda t: (12 * hold(t, .05, .4, .5, .7), 20 * hump(t, .5, .7, 1.1), 0), ('jaw', R): lambda t: (26 * hold(t, .3, .5, .8, 1.1), 0, 0), ('leg_b{s}', R): lambda t: (22 * hold(t, .05, .4, .5, .7), 0, 0)})     # .65
    A['flop'] = act(2.1, {('body', R): lambda t: (-50 * hold(t, .1, .6, 1, 1.25), 0, 0), ('body', P): lambda t: (0, 14 * hold(t, .1, .6, 1, 1.2) - 15 * hold(t, 1.15, 1.25, 1.5, 1.95), 0), ('leg_f{s}', R): lambda t: (-40 * hold(t, .1, .6, 1, 1.2) - 70 * hold(t, 1.15, 1.25, 1.5, 1.95), 0, 30 * hold(t, .2, .6, 1.5, 1.95)), ('leg_b{s}', R): lambda t: (50 * hold(t, .1, .6, 1, 1.2) + 60 * hold(t, 1.15, 1.25, 1.5, 1.95), 0, 10 * hold(t, 1.15, 1.25, 1.5, 1.95)), ('head', R): lambda t: (30 * hold(t, .1, .6, 1, 1.2) - 10 * hump(t, 1.1, 1.3, 1.7), 0, 0), ('jaw', R): lambda t: (30 * hold(t, .2, .6, 1.3, 1.7), 0, 0)})     # 1.2
    A['yawn'] = act(2.2, {('head', R): lambda t: (-34 * hold(t, .1, .7, 1.5, 2), 0, 6 * S(t * 5) * hold(t, .1, .7, 1.5, 2)), ('neck', R): lambda t: (-16 * hold(t, .1, .7, 1.5, 2), 0, 0), ('jaw', R): lambda t: (54 * hold(t, .3, .8, 1.5, 1.9), 0, 0), (nod, P): lambda t: (0, .3 - 2.6 * hold(t, .2, .6, 1.5, 1.9), 0), ('body', R): lambda t: (-6 * hold(t, .1, .7, 1.5, 2), 0, 0)})
    up = lambda t: hold(t, .2, 1, 7.4, 7.9)
    A['wish'] = act(8, {('body', R): lambda t: (-56 * up(t), 0, 4 * S(t * 2) * up(t)), ('body', P): lambda t: (0, 4 * up(t), 10 * up(t)), ('leg_b{s}', R): lambda t: (56 * up(t), 0, 8 * up(t)), ('leg_f{s}', R): lambda t: (-50 * up(t) + 14 * S(t * 4) * up(t), 0, 34 * up(t)), ('neck', R): lambda t: (26 * up(t), 0, 0), ('head', R): lambda t: (8 * up(t), 26 * S(t * 1.6) * up(t), 0), ('stars', Z): lambda t: (1 + .05 * up(t) * (1 + S(t * 8)), 1, 1), (nod, P): lambda t: (0, 1.4 * up(t), 0)})
    A['arrive'] = clip(2, False, merge(alive(2), {('root', P): lambda t: (0, 120 * (1 - ease(t, 0, .9)), 0), ('root', Z): lambda t: [max(.05, ease(t, 0, .8))] * 3, ('body', P): lambda t: (0, -12 * hump(t, .8, 1, 1.6), 0), ('leg_{s}' if False else 'leg_f{s}', R): lambda t: (-50 * hump(t, .8, 1, 1.6), 0, 20 * hump(t, .8, 1, 1.6))}), .05)
    A['stunned'] = clip(2, True, {('body', P): lambda t: (0, -19 + .8 * S(math.pi * t), 0), ('leg_f{s}', R): lambda t: (-84, 0, 20), ('leg_b{s}', R): lambda t: (80, 0, 16), ('neck', R): lambda t: (14, 0, 0), ('head', R): lambda t: (10, 0, 16 + 4 * S(math.pi * t)), (nod, P): lambda t: (0, -2.4, 0), ('jaw', R): lambda t: (8 + 8 * S(math.pi * t), 0, 0), ('cap2', R): lambda t: (0, 0, 14 * S(math.pi * t))}, .1)
    A['death'] = clip(3, False, merge(alive(3, 2), {('body', P): lambda t: (0, -19 * ease(t, .2, .9), 0), ('leg_f{s}', R): lambda t: (-84 * ease(t, .2, .9), 0, 20 * ease(t, .2, .9)), ('leg_b{s}', R): lambda t: (80 * ease(t, .2, .9), 0, 16 * ease(t, .2, .9)), (nod, P): lambda t: (0, -2.6 * ease(t, .5, 1.1), 0), ('head', R): lambda t: (16 * ease(t, .4, 1.1), 0, 0), ('root', P): lambda t: (0, 90 * ease(t, 1.5, 3) ** 1.5, 0), ('root', Z): lambda t: [max(.02, 1 - ease(t, 1.7, 3))] * 3}), .05)
    return a, A

# ---------------------------------------------------------------- Paige Turner: a dragon bound like a book, and her pages
PAPER = ('fur', ramp('8c7448 b89c68 d8c08c ecdcb0 f8efd0 fffbec')); INK = ('fur', ramp('1c1418 302430 4c3c48 6c5a62'))
def page():
    """A strip of a page as high as a house: writing, a torn top, and a gold edge."""
    a = Sculpt({'paper': PAPER, 'ink': INK, 'gold': GOLD, 'red': ('fur', ramp('5c0c14 901c20 c43830 e87058'))}); a.bone('root'); a.box('root', [-24, 0, -.7], [48, 68, 1.4], 'paper', ragged=1); a.box('root', [-23, 0, -.5], [46, 71, 1], 'paper', t=-.4, ragged=1)
    for z, m in ((-1.3, 1), (.7, -1)):
        for r in range(9):
            x = -19; y = 58 - 6.2 * r
            if r < 2: x = -6
            for k in range(6):
                w = 3.5 + (r * 7 + k * 5) % 6
                if x + w > 19 - (r == 8) * 16: break
                a.box('root', [x if m > 0 else -x - w, y, z], [w, 2, .6], 'ink', t=.2 * (k % 2)); x += w + 1.8
        a.box('root', [-19 if m > 0 else 9, 51.6, z - .1], [10, 10, .7], 'red'); a.box('root', [-16.6 if m > 0 else 11.4, 54, z - .3], [5.2, 5.2, .9], 'gold', [0, 0, 45])
    return a, {'idle': clip(2, True, {('root', R): lambda t: (1.2 * S(math.pi * t), 0, 0)}, .2)}
def paige():
    a = Sculpt({**BASE, 'hide': ('scale', ramp('3c0a10 64121a 942424 bc4034 dc6c50 f4a880')), 'cover': ('plate', ramp('300810 541018 7c1c22 a43430 c45848 e49478')), 'paper': PAPER, 'ink': INK, 'gold': GOLD, 'ribbon': ('fur', ramp('1c1440 30246c 4c3c9c 7460c4 a898e4 dcd0fc')), 'quill': ('fur', ramp('2c3450 4c5c84 7c90b8 b0c0dc e0e8f8')), 'glass': ('glow', ramp('5c98a8 98d0d8 d0f4f4 ffffff')), 'eye': ('eye', ramp('3c2404 9c6410 f0b030 ffe080 fffbd0')), 'red': ('fur', ramp('5c0c14 901c20 c43830 e87058'))})
    a.bone('root'); a.bone('body', 'root', (0, 26, 2)); a.bone('neck', 'body', (0, 44, -3)); a.bone('head', 'neck', (0, 58, -9)); a.bone('jaw', 'head', (0, 58, -13)); a.bone('tail', 'body', (0, 24, 9)); a.bone('tail2', 'tail', (0, 9, 27)); a.bone('tail3', 'tail2', (0, 8, 44))
    # Her belly is the edge of the book: all the pages, one on top of the other.
    a.body('body', [(0, 26, 9, 20, 19), (0, 27, 0, 25, 23), (0, 27, -5, 21, 19)], 'hide'); a.body('body', [(0, 38, 7, 19, 17), (0, 39, 0, 22, 20), (0, 40, -5, 18, 15)], 'hide', t=.15)
    for k in range(16): w = 15 - abs(k - 6) * .55; a.box('body', [-w / 2, 17.4 + 1.9 * k, -14.6 + .06 * (k - 5) ** 2 * (1 if k > 5 else .6)], [w, 1.5, 6], 'paper', t=.25 * (k % 2) - .1 + .02 * k)
    a.box('body', [7.2, 20, -13], [2.2, 26, 7], 'cover', [0, -18, 3], both=True, t=.2); [a.box('body', [6.4, y, -14], [3.4, 2, 4], 'gold', [0, -18, 3], both=True) for y in (23, 32, 41)]
    # Neck and head, with reading glasses that are much too small.
    a.body('neck', [(0, 43, -2, 14, 14), (0, 51, -5, 12, 12), (0, 58, -9, 11.6, 11)], 'hide', t=.1); [a.box('neck', [-3.6, 42 + 2.4 * k, -10 - .75 * k], [7.2, 1.8, 3], 'paper', [-14, 0, 0], t=.2 * (k % 2)) for k in range(6)]
    a.body('head', [(0, 62, -4, 14, 12), (0, 62.6, -11, 15.6, 13), (0, 61, -18, 12, 9.6), (0, 60, -27, 10, 7.4)], 'hide', t=.2); a.body('jaw', [(0, 56.4, -12, 12, 5), (0, 55.6, -19, 10, 4), (0, 56, -25.6, 8, 3.4)], 'cover'); a.box('jaw', [-4, 57.4, -25], [8, 1, 12], 'red', t=.5)
    [a.horn('head', [(x, 57.2, z), (x * 1.02, 54.2, z - .3)], 1.5, .7, 'horn', both=True) for x, z in ((4, -26.4), (4.6, -22.6), (5, -18.8))]; [a.box('head', [x - .6, 62.4, -28.3], [1.2, 1.2, 1], 'ink', t=-1) for x in (-2.4, 2.4)]
    a.box('head', [5.2, 63.4, -16.6], [3.4, 4.4, 5], 'eye', [0, -12, 0], both=True, slit=1); a.bone('lid_{s}', 'head', (7, 68, -14)); a.box('lid_{s}', [4.9, 67, -17.2], [4.2, 2.4, 6], 'cover', [8, -12, 6], t=.3)
    for m in (1, -1):
        for q in range(8): g = TAU * q / 8; a.box('head', [m * 4.1 + 3 * S(g) - 1.3, 65 + 3 * C(g) - .5, -22.5], [2.6, 1, 1], 'gold', [0, 0, -math.degrees(g) * 1], (m * 4.1 + 3 * S(g), 65 + 3 * C(g), -22))
        a.box('head', [m * 4.1 - 2.5, 62.5, -22.1], [5, 5, .4], 'glass', t=.2); a.bar('head', (m * 7, 65.4, -21.6), (m * 8.2, 66, -10), .9, .9, 'gold')
    a.box('head', [-1.2, 65.2, -22.6], [2.4, 1, 1], 'gold')
    # Two quills for horns, ink still on the tips, and a corner folded down for an ear.
    a.bone('horn_{s}', 'head', (5, 67, -6)); q = [(5, 67, -6), (9, 74, -2), (13, 82, 4), (15, 91, 12)]; a.horn('horn_{s}', q, 1.8, .9, 'horn')
    for k in range(9): u = k / 8; p = lerp(lerp(q[0], q[1], min(1, u * 3)), lerp(q[1], q[3], max(0, u * 1.5 - .5)), min(1, u * 1.5)); [a.box('horn_{s}', [p[0] - 2.6, p[1] - 2, p[2] - .3], [7 - abs(k - 4) * .6, 6, .6], 'quill', [-26, 30 * m, -30 + 52 * (m > 0)], p, t=.3 * (k % 2), cut=1) for m in (1, -1) if k > 1]
    a.bone('ear_{s}', 'head', (7.6, 65, -6)); a.box('ear_{s}', [7.4, 61, -6.6], [11, 9, 1], 'paper', [0, -24, 16], (7.6, 65, -6)); a.box('ear_{s}', [14, 61.4, -7.6], [5.4, 5.4, 1], 'paper', [0, -24, 16], (7.6, 65, -6), t=-.9); [a.box('ear_{s}', [8.6, 63 + 2 * k, -7.1], [5 - k, .7, .5], 'ink', [0, -24, 16], (7.6, 65, -6)) for k in range(3)]
    for k in range(6): a.horn('neck' if k < 3 else 'body', [(0, 63 - 6.4 * k, -1 + (1.9 if k < 3 else 2.7) * k), (0, 66 - 6.4 * k, 4 + 2.4 * k), (0, 65 - 6.4 * k, 7 + 2.4 * k)], 4, 1.2, 'gold', t=.1)
    # The binding, and two covers for wings with the pages between them.
    a.box('body', [-4.6, 20, 11], [9.2, 40, 6], 'cover', t=.3); [a.box('body', [-5.4, y, 10.6], [10.8, 2.6, 7.4], 'gold') for y in (24, 33, 42, 51)]
    a.bone('wing_{s}', 'body', (4, 40, 15)); a.box('wing_{s}', [4, 16, 15], [38, 50, 2], 'cover'); a.box('wing_{s}', [7, 19, 16.6], [32, 44, .9], 'hide', t=.3); [a.box('wing_{s}', [x, y, 14.4], [7, 7, 3.4], 'gold', [0, 0, 0], t=.2) for x, y in ((36, 60), (36, 15))]; a.box('wing_{s}', [4, 15.4, 14.6], [38, 1.4, 2.8], 'gold', t=-.3); a.box('wing_{s}', [4, 65.4, 14.6], [38, 1.4, 2.8], 'gold', t=-.3)
    a.box('wing_{s}', [15, 33, 17.3], [16, 16, .8], 'gold', [0, 0, 45]); a.box('wing_{s}', [18, 36, 17.8], [10, 10, .8], 'cover', [0, 0, 45])
    for i in range(3):
        b = f'leaf{i}_' + '{s}'; a.bone(b, 'wing_{s}', (4, 40, 14 - i)); a.box(b, [4, 18, 13.4 - 1.1 * i], [35 - i, 46, .8], 'paper', t=.15 * i - .2, ragged=1)
    for r in range(10): x = 9; [a.box('leaf2_{s}', [x + 4.4 * k, 57 - 3.8 * r, 10.5], [3 + (r + k) % 2, 1.3, .6], 'ink', t=.2 * (k % 2)) for k in range(6) if not (r < 3 and k < 2) and not (4 <= r <= 7 and k > 2)]
    for b, z in (('leaf1_{s}', 11.6), ('leaf2_{s}', 11.9)):
        for q in range(9): [a.box(b, [10 + 5.2 * k, 56 - 4.2 * q, z], [3.4 + (q + k) % 2, 1.4, .6], 'ink', t=.2 * (k % 2)) for k in range(5) if q != 4]
    a.box('leaf2_{s}', [8.6, 49.6, 10.3], [7.6, 8.6, .7], 'red'); a.box('leaf2_{s}', [10.4, 51.8, 10], [4, 4, .8], 'gold', [0, 0, 45]); a.box('leaf2_{s}', [22, 29, 10.4], [13, 13, .6], 'ribbon', t=.6); a.box('leaf2_{s}', [25, 31, 10.1], [7, 7, .7], 'gold', [0, 0, 45])
    # Arms, legs, and a tail that marks the page.
    a.bone('arm_{s}', 'body', (9, 42, -4)); a.bone('arm_{s}_low', 'arm_{s}', (16, 33, -8)); a.bar('arm_{s}', (8, 43, -3), (16, 33, -8), 7, 7, 'hide', 1); a.bar('arm_{s}_low', (16, 33, -8), (16, 30, -18), 5, 5, 'hide', 1, t=.2); a.bar('arm_{s}_low', (16, 32.4, -11), (16, 31.4, -14), 6.6, 6.6, 'gold'); [a.horn('arm_{s}_low', [(16 + x, 30 + y, -18), (16 + x * 1.4, 29 + y, -21.4), (16 + x * 1.3, 26.6 + y, -23)], 1.9, .8, 'claw') for x, y in ((-2, 0), (0, .6), (2, 0))]
    a.bone('leg_{s}', 'body', (9, 25, 3)); a.bone('leg_{s}_low', 'leg_{s}', (15, 13, -4)); a.body('leg_{s}', [(8, 27, 4, 11, 13), (15, 13, -4, 9, 10)], 'hide'); a.bar('leg_{s}_low', (15, 14, -4), (14, 3, 3), 7, 7, 'hide', 1, t=.1); a.box('leg_{s}_low', [9.6, 0, -5], [9, 3.6, 10], 'hide', t=.2); [a.horn('leg_{s}_low', [(14 + x, 2, -4), (14 + x * 1.3, 1.8, -8.4), (14 + x * 1.3, .6, -10.6)], 2.6, 1, 'claw') for x in (-3.4, 0, 3.4)]
    a.horn('tail', [(0, 24, 7), (0, 14, 17), (0, 9, 27)], 13, 9.6, 'hide'); a.horn('tail2', [(0, 9, 27), (0, 6, 36), (0, 8, 44)], 9, 6, 'hide'); a.horn('tail3', [(0, 8, 44), (0, 12, 50), (0, 18, 53)], 5, 3.4, 'hide'); [a.box(b, [-w / 2, y, z], [w, 2, 5], 'gold', [r, 0, 0]) for b, w, y, z, r in (('tail', 8, 19.6, 17, 40), ('tail2', 6, 12.6, 30, 16))]
    a.bar('tail3', (0, 17, 52.6), (0, 20, 54), 5, 5, 'gold'); a.box('tail3', [-4, 19, 52.6], [8, 24, .8], 'ribbon', [-8, 0, 0], t=.1); a.box('tail3', [-4, 42, 48.4], [3.6, 6, .8], 'ribbon', [-8, 0, 12]); a.box('tail3', [.4, 42, 48.4], [3.6, 6, .8], 'ribbon', [-8, 0, -12]); [a.box('tail3', [-1.6, 24 + 6 * k, 51.4 - .8 * k], [3.2, 3.2, .8], 'gold', [0, 0, 45]) for k in range(3)]
    A = {}
    def alive(l, n=1):
        v = TAU * n / l; return {('body', P): lambda t: (0, .8 * S(v * t), 0), ('neck', R): lambda t: (3 * S(v * t - .3), 5 * S(v * t * (1 if n % 2 else .5)), 0), ('head', R): lambda t: (4 - 3 * S(v * t - .6), 4 * S(v * t), 2 * S(v * t)), ('wing_{s}', R): lambda t: (0, 24 + 4 * S(v * t), 0), ('leaf0_{s}', R): lambda t: (0, 3 + 2 * S(v * t - .4), 0), ('leaf1_{s}', R): lambda t: (0, 7 + 3 * S(v * t - .8), 0), ('leaf2_{s}', R): lambda t: (0, 12 + 4 * S(v * t - 1.2), 0),
                ('tail', R): lambda t: (0, 9 * S(v * t), 0), ('tail2', R): lambda t: (0, 12 * S(v * t - .7), 0), ('tail3', R): lambda t: (0, 12 * S(v * t - 1.4), 0), ('ear_{s}', R): lambda t: (0, 0, 5 * S(v * t)), ('arm_{s}', R): lambda t: (3 * S(v * t), 0, 0), ('jaw', R): lambda t: (2 + 2 * S(v * t), 0, 0), ('lid_{s}', P): lambda t: (0, 0, 0)}
    act = lambda l, ch: clip(l, False, merge(alive(l, max(1, round(l / 1.6))), ch), .05)
    A['idle'] = clip(3.2, True, merge(alive(3.2), {('lid_{s}', P): lambda t: (0, -2.4 * hump(t, 2, 2.1, 2.25), 0), ('leaf2_{s}', R): lambda t: (0, 12 + 40 * hump(t, .6, 1.1, 1.7), 0)}), .05); v = TAU / 1
    A['walk'] = clip(1, True, merge(alive(1), {('leg_l', R): lambda t: (28 * S(v * t), 0, 0), ('leg_r', R): lambda t: (-28 * S(v * t), 0, 0), ('leg_l_low', R): lambda t: (28 * max(0, C(v * t)), 0, 0), ('leg_r_low', R): lambda t: (28 * max(0, -C(v * t)), 0, 0), ('body', R): lambda t: (10, 5 * S(v * t), 3 * S(v * t)), ('wing_{s}', R): lambda t: (0, 42 + 6 * S(2 * v * t), 0)}), .05)
    A['bite'] = act(1.2, {('neck', R): lambda t: (-30 * hump(t, 0, .4, .58) + 40 * hold(t, .5, .6, .75, 1.15), 0, 0), ('head', R): lambda t: (-20 * hump(t, 0, .4, .58) + 6 * hold(t, .5, .6, .75, 1.1), 0, 0), ('jaw', R): lambda t: (44 * hump(t, .15, .5, .62), 0, 0), ('body', R): lambda t: (-8 * hump(t, 0, .4, .58) + 20 * hold(t, .5, .6, .75, 1.15), 0, 0)})     # .6
    fl = lambda t: hump(t, .5, .9, 1.25) + hump(t, 1.4, 1.8, 2.2)
    A['planes'] = act(2.3, {('wing_{s}', R): lambda t: (0, 24 + 50 * (hump(t, .1, .6, .9) + hump(t, 1.1, 1.5, 1.8)) - 30 * fl(t), 0), ('leaf2_{s}', R): lambda t: (0, 12 + 110 * fl(t), 0), ('leaf1_{s}', R): lambda t: (0, 7 + 60 * fl(t), 0), ('arm_{s}', R): lambda t: (-60 * fl(t), 0, 30 * fl(t)), ('body', R): lambda t: (-8 * (hump(t, .1, .6, .9) + hump(t, 1.1, 1.5, 1.8)) + 12 * fl(t), 0, 0)})     # .9, 1.8
    A['snap'] = act(2.3, {('wing_{s}', R): lambda t: (0, 24 - 24 * hold(t, .3, .5, 1, 1.2) + 20 * S(t * 24) * hold(t, .4, .5, 1, 1.2) - 20 * hold(t, 1.25, 1.5, 1.68, 1.78) + 112 * hold(t, 1.68, 1.8, 1.95, 2.25), 0), ('body', R): lambda t: (18 * hump(t, .1, .4, .6) + 16 * hold(t, .5, .7, 1.1, 1.3) + 10 * hold(t, 1.7, 1.8, 1.95, 2.25), 0, 0), ('body', P): lambda t: (0, -8 * hump(t, .1, .4, .55) - 8 * hump(t, 1.15, 1.28, 1.5), 0), ('leg_{s}', R): lambda t: (50 * hold(t, .45, .6, 1.05, 1.2), 0, 0), ('tail', R): lambda t: (-24 * hold(t, .5, .7, 1.1, 1.4), 0, 0), ('leaf2_{s}', R): lambda t: (0, 12, 0)})     # 1.25, 1.8
    r = lambda t: hold(t, .2, .7, 11, 11.5); turn_ = lambda t: max(0, S(TAU * (t - .7) / 2.6)) ** 2 * r(t)
    A['read'] = act(11.6, {('body', R): lambda t: (-10 * r(t), 0, 0), ('wing_{s}', R): lambda t: (0, 24 - 18 * r(t) + 3 * S(t * 3), 0), ('leaf2_{s}', R): lambda t: (0, 12 + 130 * turn_(t), 0), ('leaf1_{s}', R): lambda t: (0, 7 + 90 * turn_(t - .15), 0), ('neck', R): lambda t: (-8 * r(t), 14 * S(t * 1.2) * r(t), 0), ('head', R): lambda t: (14 * r(t), 10 * S(t * 2.4) * r(t), 0), ('jaw', R): lambda t: (2 + 16 * abs(S(t * 7)) * r(t), 0, 0), ('arm_{s}', R): lambda t: (-50 * r(t), 20 * r(t), 20 * r(t)), ('arm_r', R): lambda t: (-70 * r(t) + 20 * S(t * 3) * r(t), 0, -14 * r(t))})
    A['arrive'] = clip(2, False, merge(alive(2), {('root', P): lambda t: (0, 90 * (1 - ease(t, 0, 1)), 0), ('wing_{s}', R): lambda t: (0, 100 * (1 - ease(t, 1, 1.6)) + 24 * ease(t, 1, 1.6), 0), ('body', P): lambda t: (0, -9 * hump(t, .9, 1.1, 1.5), 0), ('neck', R): lambda t: (40 * (1 - ease(t, 1.1, 1.7)), 0, 0)}), .05)
    A['stunned'] = clip(2, True, {('body', P): lambda t: (0, -15, 0), ('body', R): lambda t: (18, 0, 5 * S(math.pi * t)), ('neck', R): lambda t: (34, 14 * S(math.pi * t), 0), ('head', R): lambda t: (-10, 16 * S(math.pi * t - .5), 12 * S(TAU * t)), ('leg_{s}', R): lambda t: (-70, 0, 20), ('leg_{s}_low', R): lambda t: (40, 0, 0), ('wing_{s}', R): lambda t: (0, -8 + 4 * S(math.pi * t), 18), ('leaf0_{s}', R): lambda t: (0, 6, 0), ('leaf1_{s}', R): lambda t: (0, 40 + 20 * S(math.pi * t), 0), ('leaf2_{s}', R): lambda t: (0, 90 + 30 * S(math.pi * t - .6), 0), ('jaw', R): lambda t: (18, 0, 0), ('lid_{s}', P): lambda t: (0, -2.4, 0), ('tail', R): lambda t: (20, 8 * S(math.pi * t), 0)}, .05)
    A['death'] = clip(3, False, merge(alive(3, 2), {('wing_{s}', R): lambda t: (0, 24 + 64 * ease(t, .6, 1.3), 0), ('neck', R): lambda t: (-30 * hump(t, 0, .5, 1) + 80 * ease(t, .6, 1.2), 0, 0), ('body', R): lambda t: (20 * ease(t, .5, 1.1), 0, 0), ('body', P): lambda t: (0, -16 * ease(t, .5, 1.1), 0), ('leg_{s}', R): lambda t: (-70 * ease(t, .5, 1.1), 0, 16 * ease(t, .5, 1.1)), ('root', Z): lambda t: (1, 1 - .98 * ease(t, 2.3, 3), max(.03, 1 - ease(t, 1.4, 2)))}), .05)
    return a, A

# ---------------------------------------------------------------- Mary O'Nette: a governess on strings
def mary():
    a = Sculpt({**BASE, 'limb': ('fur', ramp('6c4428 94643c bc8c5c dcb484 f0d4ac fcecd0')), 'face': ('fur', ramp('b08c70 d4b498 ecd4bc f8e8d8 fffaf0')), 'dress': ('fur', ramp('1c1430 30204c 4c346c 6c5090 947cb4 c4b0d8')), 'trim': ('fur', ramp('5c2040 8c3860 bc5c84 e08cac f8c4d4')), 'apron': ('fur', ramp('9c98a4 c4c0c8 e4e0e4 f8f4f4 ffffff')), 'hair': ('fur', ramp('28140c 44240f 6c3c1c 945c2c b8844c')), 'brass': GOLD, 'line': ('plate', ramp('0c080c 1c141c 30242c')), 'red': ('fur', ramp('7c1420 b02c34 d85450 f4948c')), 'blue': ('plate', ramp('102c4c 1c4c7c 3478ac 78b0d4')), 'string': ('glow', ramp('a890a0 d4c0cc f4e8f0 ffffff')), 'tea': ('plate', ramp('3c1804 6c300c 9c5418 c88038'))})
    a.bone('root'); a.bone('body', 'root', (0, 30, 0)); a.bone('chest', 'body', (0, 42, 0)); a.bone('head', 'chest', (0, 58, 0)); a.bone('jaw', 'head', (0, 61.6, -5)); a.bone('hat', 'head', (0, 75, 0)); a.bone('skirt', 'body', (0, 40, 0)); a.bone('cross', 'root', (0, 100, 0))
    # A dress like a bell, ten courses of it, and an apron nobody has ever spilled on.
    for k in range(10): r = 7.4 + 1.02 * k + .05 * k * k; ring8(a, 'skirt', 38.6 - 3.1 * k, 3.5, r, 'trim' if k in (7, 9) else 'dress', t=.18 * (k % 2) - .02 * k)
    for k in range(16): g = TAU * k / 16; a.lock('skirt', (20.6 * S(g), 12.4, 20.6 * C(g)), 8.6, 6 + (k % 2), 'apron', [-6 * C(g), math.degrees(g), 0], t=.2 * (k % 2) - .3)
    for k in range(7): y = 38 - 3.9 * k; w = 9 + 1.7 * k; a.box('skirt', [-w / 2, y - 3.9, -9 - 1.58 * k - .05 * k * k], [w, 4.6, 1.2], 'apron', [-20, 0, 0], t=.12 * (k % 2)); a.lock('skirt', (w / 2, y, -8.6 - 1.56 * k), 3, 5, 'apron', [-20, -30, 0], both=True, t=-.3)
    a.box('skirt', [-4, 20, -18.4], [8, 6.4, 1], 'trim', [-20, 0, 0]); a.box('body', [-8, 38.6, -7], [16, 3, 14], 'trim', t=.2); a.box('body', [-4, 36, 6.6], [8, 7, 2.6], 'apron', [0, 0, 0]); a.lock('skirt', (-3.4, 37, 10.2), 5, 19, 'apron', [28, 0, -6]); a.lock('skirt', (3.4, 37, 10.2), 5, 17, 'apron', [28, 0, 6], t=-.2)
    a.body('chest', [(0, 47, 5, 13, 15), (0, 48.6, 0, 16, 17), (0, 48, -5, 13, 14)], 'dress', t=.2); [a.box('chest', [-.9, 43.4 + 2.7 * k, -9.6 - .1 * k], [1.8, 1.5, 1.2], 'brass') for k in range(4)]; [a.box('chest', [2.4, 42.4, -8.8], [2, 12, 1.2], 'trim', [0, 0, -8], both=True)]
    for k in range(13): g = TAU * k / 13; a.lock('chest', (6.4 * S(g), 58.4, -6.2 * C(g)), 4, 4.6, 'apron', [34 * C(g), -math.degrees(g), 0], t=.2 * (k % 2))
    a.box('chest', [-1.9, 54, -8.8], [3.8, 3.8, 1.4], 'brass', [0, 0, 45]); a.box('chest', [-1, 54.9, -9.3], [2, 2, 1.2], 'red', [0, 0, 45]); ring8(a, 'chest', 55, 4, 3.4, 'limb')
    # A painted face, a jaw on a hinge, and hair that has been told to stay.
    ring8(a, 'head', 62, 2.4, 7.2, 'face', (0, -.2), t=-.2); ring8(a, 'head', 64.2, 8, 8, 'face', (0, -.2)); ring8(a, 'head', 72, 2.4, 7.2, 'face', (0, 0), t=.1); a.box('jaw', [-3.2, 58.6, -8.4], [6.4, 4.4, 7.6], 'face', t=-.2); a.box('jaw', [-2.4, 61.4, -8.9], [4.8, 1.2, 1], 'red'); a.box('head', [-2, 62.8, -8.9], [4, 1, 1], 'red', t=-.3); [a.box(b, [3, y, -8.6], [.5, h, .7], 'limb', both=True, t=-.9) for b, y, h in (('head', 61.8, 2.6), ('jaw', 58.6, 4))]
    a.box('head', [-.9, 65, -9.4], [1.8, 2.8, 1.8], 'face', t=.3); a.box('head', [4, 64, -8.3], [3, 2.4, .9], 'trim', [0, -18, 0], both=True, t=.4)
    a.box('head', [1.7, 67.4, -8.8], [4.2, 4.2, 1], 'apron', [0, -12, 0], both=True, t=.4); a.box('head', [2.6, 67.6, -9.3], [2.5, 3.2, 1], 'blue', [0, -12, 0], both=True); a.box('head', [3.2, 68.2, -9.7], [1.3, 1.9, .8], 'line', [0, -12, 0], both=True); [a.box('head', [x, 71, -9], [.7, 1.9, .9], 'line', [0, -12, q], both=True) for x, q in ((1.8, 14), (3.4, -4), (5, -24))]
    a.bone('brow_{s}', 'head', (4, 73.6, -8)); a.box('brow_{s}', [1.6, 73.2, -9], [4.8, .9, 1], 'hair', [0, -10, -8]); a.bone('lid_{s}', 'head', (4, 72, -8)); a.box('lid_{s}', [1.5, 71.6, -9.7], [4.7, 4.4, 1.2], 'trim', [0, -12, 0])
    a.body('head', [(0, 73, 7, 14, 12), (0, 74.6, 0, 18, 9), (0, 75, -5, 14, 6)], 'hair'); a.box('head', [6, 62, -4], [3.4, 13, 10], 'hair', both=True, t=-.2); a.body('head', [(0, 66, 6, 15, 12), (0, 66, 9, 11, 9)], 'hair', t=-.2); ring8(a, 'head', 77, 5, 5.6, 'hair', (0, 4), t=.2); ring8(a, 'head', 81.6, 2, 3.8, 'hair', (0, 4), t=.5); [a.horn('head', [(8.6, 66 - 3 * k, -4), (10.4, 64.4 - 3 * k, -5), (9, 63 - 3 * k, -5.4)], 2.2, 1.6, 'hair', both=True, t=.3 * (k % 2)) for k in range(3)]
    for q in (0, 45): a.box('hat', [-7.4, 78, -11], [14.8, 1.2, 14.8], 'dress', [-10, q, 0], (0, 78, -3.6), t=.1)
    ring8(a, 'hat', 78.6, 5, 4.4, 'dress', (0, -3.6), t=.3); ring8(a, 'hat', 79, 1.6, 4.9, 'trim', (0, -3.6)); a.box('hat', [3, 79, -9.4], [3.4, 3.4, 2], 'red', [0, 0, 45]); a.horn('hat', [(4, 81, -6), (8, 87, -4), (13, 89, -1)], 1.4, .6, 'apron')
    # Arms on pegs: a parasol in one hand, a cup in the other.
    a.bone('arm_{s}', 'chest', (9.6, 53, 0)); a.bone('arm_{s}_low', 'arm_{s}', (15, 41, -1)); a.body('arm_{s}', [(10.4, 53, -3.6, 8, 8), (10.4, 53, 3.6, 8, 8)], 'dress', t=.4); a.bar('arm_{s}', (10.4, 52, 0), (14.6, 42.6, -1), 4.4, 4.4, 'limb'); a.box('arm_{s}', [12.6, 38.8, -3.4], [4.8, 4.8, 4.8], 'brass', [0, 0, 45], t=.1); a.bar('arm_{s}_low', (15, 40, -2), (16, 33, -12), 4, 4, 'limb'); a.bar('arm_{s}_low', (15.3, 38, -5), (15.9, 34, -10.6), 5.4, 5.4, 'apron', t=-.1); a.box('arm_{s}_low', [14, 30.4, -15.6], [4, 4.4, 4.4], 'limb', t=.3); [a.bar('arm_{s}_low', (16 + x, 32, -15), (16 + x * 1.1, 30.4, -18), 1.1, 1.3, 'limb', t=.4) for x in (-1.5, 0, 1.5)]
    a.bone('parasol', 'arm_r_low', (-16, 32, -16)); a.bar('parasol', (-16, 22, -12.4), (-16, 50, -23), 1.7, 1.7, 'limb', t=-.3); a.horn('parasol', [(-16, 22, -12.4), (-16, 18.6, -11), (-16, 17.4, -7.6), (-16, 20, -6)], 2, 1.5, 'brass'); p0, p1 = (-16, 36.6, -17.9), (-16, 64, -28.4)
    for k in range(6): u, v = lerp(p0, p1, k / 6), lerp(p0, p1, (k + 1) / 6); w = 9 - 1.35 * k; a.bar('parasol', u, v, w, w, 'trim' if k % 2 == 0 else 'apron', 0, 0, t=.1); a.bar('parasol', u, v, w * .9, w * .9, 'trim' if k % 2 == 0 else 'apron', 0, 45, t=.3)
    a.bar('parasol', (-16, 63, -28), (-16, 69, -30.3), 1.4, 1.4, 'brass')
    a.bone('cup', 'arm_l_low', (16, 33, -17)); a.box('cup', [11.4, 33.4, -23.6], [9.2, .9, 9.2], 'apron', [0, 45, 0]); ring8(a, 'cup', 34.2, 4.4, 2.9, 'apron', (16, -19), t=.2); ring8(a, 'cup', 36, 1, 3.1, 'trim', (16, -19)); ring8(a, 'cup', 38, .9, 2.4, 'tea', (16, -19), t=.4); a.box('cup', [18.6, 35, -19.8], [2.4, 2.6, 1.2], 'apron', t=-.2)
    a.bone('leg_{s}', 'body', (5, 30, 0)); a.bone('leg_{s}_low', 'leg_{s}', (5.6, 15, -1)); a.bar('leg_{s}', (5, 30, 0), (5.6, 16, -1), 4.6, 4.6, 'limb'); a.box('leg_{s}_low', [3.2, 12.6, -3.4], [4.8, 4.8, 4.8], 'brass', [45, 0, 0]); a.bar('leg_{s}_low', (5.6, 14, -1), (6, 4, 0), 4.4, 4.4, 'apron', t=-.3); a.box('leg_{s}_low', [3.4, 2, -2.6], [5.2, 7, 5.6], 'line', t=.8); a.box('leg_{s}_low', [3.4, 0, -7.4], [5.2, 3.6, 10.6], 'line', t=.5); [a.box('leg_{s}_low', [7.9, 3.6 + 2 * k, -1.8], [1.1, 1, 1], 'brass') for k in range(3)]
    # What she hangs from. Nobody has ever seen who holds it.
    a.box('cross', [-22, 99, -2], [44, 2.6, 4], 'limb', t=.1); a.box('cross', [-2, 99.4, -16], [4, 2.6, 32], 'limb', t=.3); a.box('cross', [-3, 98.4, -3], [6, 4.6, 6], 'brass'); [a.box('cross', [x - 1.4, 98.4, z - 1.4], [2.8, 3.8, 2.8], 'brass', both=x > 0) for x, z in ((20, 0), (0, -14.4), (0, 14.4))]
    for p, q, b in (((20, 99, 0), (10.4, 57, 0), 1), ((0, 99, 14.4), (0, 42, 9), 0), ((0, 99, -14.4), (0, 84, -3.6), 0)): a.bar('cross', p, q, .7, .7, 'string', both=bool(b))
    A = {}
    def alive(l, n=1):
        v = TAU * n / l; return {('body', P): lambda t: (.6 * S(v * t), 1 + 1.2 * S(v * t), 0), ('chest', R): lambda t: (2 * S(v * t), 3 * S(v * t - .4), 2 * S(v * t)), ('head', R): lambda t: (2 * S(v * t - .6), 6 * S(v * t - .8), 5 * S(v * t)), ('skirt', R): lambda t: (2 * S(v * t - .5), 0, 3 * S(v * t - .5)), ('cross', R): lambda t: (3 * S(v * t + .5), 4 * S(v * t), 4 * S(v * t + .5)), ('cross', P): lambda t: (0, 1 + 1.6 * S(v * t + .4), 0), ('arm_l', R): lambda t: (-12 + 4 * S(v * t), 0, 4), ('arm_r', R): lambda t: (-6 - 4 * S(v * t), 0, -6), ('parasol', R): lambda t: (30, 0, 0), ('cup', R): lambda t: (12 - 4 * S(v * t), 0, 0),
                ('jaw', R): lambda t: (0, 0, 0), ('jaw', P): lambda t: (0, 0, 0), ('lid_{s}', P): lambda t: (0, .6, 0), ('lid_{s}', Z): lambda t: (1, .3, 1), ('leg_{s}', R): lambda t: (3 * S(v * t), 0, 0)}
    act = lambda l, ch: clip(l, False, merge(alive(l, max(1, round(l / 1.5))), ch), .05)
    blink = lambda t, a_: 1 if a_ < t < a_ + .12 else .3
    A['idle'] = clip(3, True, merge(alive(3), {('lid_{s}', Z): lambda t: (1, blink(t, 1.9), 1), ('arm_l', R): lambda t: (-12 - 34 * hold(t, .6, 1, 1.4, 1.8), 0, 4 - 8 * hold(t, .6, 1, 1.4, 1.8))}), .05); v = TAU / .8
    A['walk'] = clip(.8, True, merge(alive(.8), {('leg_l', R): lambda t: (36 * S(v * t), 0, 0), ('leg_r', R): lambda t: (-36 * S(v * t), 0, 0), ('leg_l_low', R): lambda t: (40 * max(0, C(v * t)), 0, 0), ('leg_r_low', R): lambda t: (40 * max(0, -C(v * t)), 0, 0), ('body', P): lambda t: (0, 2 + 2.4 * abs(S(v * t)), 0), ('skirt', R): lambda t: (-4, 0, 7 * S(v * t))}), .05)
    A['poke'] = act(1.3, {('arm_r', R): lambda t: (40 * hump(t, 0, .45, .66) - 74 * hold(t, .55, .7, .9, 1.25), 0, -6), ('arm_r_low', R): lambda t: (-20 * hump(t, 0, .45, .7) + 20 * hold(t, .55, .7, .9, 1.25), 0, 0), ('parasol', R): lambda t: (30 + 52 * hold(t, .3, .6, .9, 1.25), 0, 0), ('chest', R): lambda t: (16 * hold(t, .55, .7, .9, 1.25), -24 * hump(t, 0, .45, .66) + 26 * hold(t, .55, .7, .9, 1.25), 0), ('body', P): lambda t: (0, 0, -6 * hold(t, .55, .7, .9, 1.25))})     # .7
    w = lambda t: hold(t, .3, .7, 2, 2.4)
    A['twirl'] = act(2.5, {('body', R): lambda t: (0, 1440 * ease(t, .5, 2.2), 6 * S(t * 9) * w(t)), ('arm_{s}', R): lambda t: (-20 * w(t), 0, 74 * w(t)), ('arm_r', R): lambda t: (-20 * w(t), 0, -74 * w(t)), ('arm_l', R): lambda t: (-20 * w(t), 0, 74 * w(t)), ('skirt', Z): lambda t: (1 + .24 * w(t), 1 - .1 * w(t), 1 + .24 * w(t)), ('parasol', R): lambda t: (30 + 50 * w(t), 0, 0), ('cross', R): lambda t: (0, 300 * ease(t, .5, 2.2), 0)})
    pour = lambda t: sum(hump(t, .1 + .3 * i, .36 + .3 * i, .6 + .3 * i) for i in range(5))
    A['tea'] = act(2.2, {('arm_l', R): lambda t: (-12 - 80 * pour(t), 0, 4), ('cup', R): lambda t: (12 - 70 * pour(t), 0, 0), ('head', R): lambda t: (-6 * pour(t), 10 * S(t * 3), 0), ('chest', R): lambda t: (8 * pour(t), 12 * S(t * 4), 0)})
    le = lambda t: hold(t, .2, .7, 16.5, 16.9)
    A['lesson'] = act(17, {('body', P): lambda t: (0, 1 + 4 * le(t) + 1.2 * S(t * 3), 0), ('arm_r', R): lambda t: (-116 * le(t) + 24 * S(TAU * t / .575) * le(t), 0, -10), ('parasol', R): lambda t: (30 + 30 * le(t), 0, 0), ('arm_l', R): lambda t: (-20 * le(t), 0, 4 + 40 * le(t)), ('arm_l_low', R): lambda t: (0, 0, -70 * le(t)), ('head', R): lambda t: (10 * le(t), 24 * S(t * 1.3) * le(t), 6 * S(t * 2.6) * le(t)), ('jaw', P): lambda t: (0, -2.2 * max(0, S(t * 11)) * le(t), 0), ('brow_{s}', P): lambda t: (0, 1.4 * S(t * 2.7) * le(t), 0), ('leg_{s}', R): lambda t: (10 * S(t * 3), 0, 0)})
    A['arrive'] = clip(2, False, merge(alive(2), {('root', P): lambda t: (0, 130 * (1 - ease(t, 0, 1.3)), 0), ('leg_{s}', R): lambda t: (30 * S(t * 12) * (1 - ease(t, .8, 1.5)), 0, 0), ('arm_{s}', R): lambda t: (30 * S(t * 11) * (1 - ease(t, .8, 1.5)), 0, 60 * (1 - ease(t, .9, 1.6))), ('head', R): lambda t: (40 * (1 - ease(t, 1.1, 1.5)), 0, 0)}), .05)
    A['stunned'] = clip(2, True, {('body', P): lambda t: (0, -17, 0), ('body', R): lambda t: (6, 0, 5 * S(math.pi * t)), ('chest', R): lambda t: (30, 8 * S(math.pi * t), 0), ('head', R): lambda t: (34, 14 * S(math.pi * t), 16 * S(math.pi * t)), ('skirt', Z): lambda t: (1.18, .62, 1.18), ('arm_l', R): lambda t: (-50, 0, 60 + 8 * S(TAU * t)), ('arm_r', R): lambda t: (-50, 0, -60 + 8 * S(TAU * t)), ('arm_{s}_low', R): lambda t: (50, 0, 0), ('leg_{s}', R): lambda t: (-84, 0, 16), ('cross', R): lambda t: (24, 50, 30 + 6 * S(math.pi * t)), ('cross', P): lambda t: (0, -14, 0), ('jaw', P): lambda t: (0, -2.4, 0), ('lid_{s}', Z): lambda t: (1, 1, 1), ('hat', R): lambda t: (0, 0, 20), ('hat', P): lambda t: (4, -2, 0)}, .1)
    A['death'] = clip(3, False, merge(alive(3, 2), {('cross', P): lambda t: (0, 120 * ease(t, .1, 1), 0), ('body', P): lambda t: (0, -24 * ease(t, .2, .8), 0), ('skirt', Z): lambda t: (1 + .3 * ease(t, .2, .8), 1 - .7 * ease(t, .2, .8), 1 + .3 * ease(t, .2, .8)), ('chest', R): lambda t: (74 * ease(t, .4, 1.1), 0, 0), ('head', R): lambda t: (30 * ease(t, .5, 1.2), 0, 40 * ease(t, .7, 1.4)), ('arm_{s}', R): lambda t: (-40 * ease(t, .3, 1), 0, 70 * ease(t, .3, 1)), ('leg_{s}', R): lambda t: (-84 * ease(t, .2, .8), 0, 20 * ease(t, .2, .8)), ('root', Z): lambda t: [max(.02, 1 - ease(t, 2.2, 3))] * 3}), .05)
    return a, A

# ---------------------------------------------------------------- Hare Apparent: the prince of the moon, and his moon
MOONY = ('glow', ramp('8c94b8 b0b8d4 d0d8ec ecf0fc ffffff')); SEA = ('glow', ramp('6c74a0 8890b8 a4acd0 bcc4e0'))
def moon():
    """The moon, a size smaller, with the hare's own shadow on it."""
    a = Sculpt({'moon': MOONY, 'sea': SEA, 'gold': GOLD}); a.bone('root'); a.bone('ball', 'root', (0, 21, 0)); r = 21
    for k in range(10):
        y = -r + 4.2 * k; m = math.sqrt(max(12, r * r - (y + 2.1) ** 2)); ring8(a, 'ball', 21 + y, 4.3, m, 'moon', t=.1 * (k % 2) + .05 * k - .3)
    def sea(g, y, w, h):
        k = int((y - 21 + r) // 4.2); m = math.sqrt(max(12, r * r - (-r + 4.2 * k + 2.1) ** 2)) * 1.05; x, z = m * S(g), -m * C(g); a.box('ball', [x - w / 2, y - h / 2, z - 3.4], [w, h, 6.8], 'sea', [0, -math.degrees(g), 0], (x, y, z))
    for o in (0, math.pi):   # a hare with a mallet, on both sides
        for g, y, w, h in ((-.1, 14, 11, 8), (.1, 21, 8, 7), (-.42, 12, 6, 5), (0, 29, 2.6, 9), (.24, 28.4, 2.6, 8), (.5, 20, 7, 2.6), (.74, 24, 4.6, 6.4)): sea(g + o, y, w, h)
        for g, y, w in ((1.5, 27, 7), (1.75, 14, 5), (1.2, 9, 4), (-1.1, 25, 6), (-1.3, 11, 7), (1.3, 34, 4)): sea(g + o, y, w, w)
    return a, {'idle': clip(4, True, {('ball', R): lambda t: (0, 12 * S(TAU * t / 4), 4 * S(TAU * t / 4))}, .1)}
def hare():
    a = Sculpt({**BASE, 'fur': ('fur', ramp('4c5478 747ca4 a0a8cc c8d0e8 e8ecfa ffffff')), 'down': ('fur', ramp('a8a0b8 ccc4d4 e8e4ec fcf8fc ffffff')), 'ear': ('fur', ramp('7c4868 ac6c90 d898b4 f4c4d4')), 'cloak': ('fur', ramp('0c1034 161c54 242e80 3c4cac 6478d0 a0b0f0')), 'star': ('glow', ramp('c89428 f0c448 ffe890 fffbe0')), 'crown': ('fur', ramp('7c5808 b08414 dcb030 f8d860 fff4a8')), 'gold': GOLD, 'eye': ('eye', ramp('401008 901c18 e04830 ff9868 ffe0c0')), 'wood': ('fur', ramp('4c2c18 744828 a06c40 c89860 e8c48c')), 'rice': ('fur', ramp('b8b0a8 dcd4cc f4f0e8 ffffff')), 'sash': ('fur', ramp('5c1030 8c2048 c03c64 e8708c fcb4c0')), 'glow': MOONY})
    a.bone('root'); a.bone('body', 'root', (0, 24, 2)); a.bone('chest', 'body', (0, 36, 0)); a.bone('head', 'chest', (0, 52, -4)); a.bone('crown', 'head', (0, 66, -5)); a.bone('cloak', 'chest', (0, 50, 6)); a.bone('tail', 'body', (0, 24, 11))
    a.body('body', [(0, 25, 9, 19, 19), (0, 26, 1, 23, 22), (0, 27, -5, 18, 17)], 'fur'); a.body('body', [(0, 27, -6, 13, 15), (0, 28, -9.6, 10, 11)], 'down'); a.body('chest', [(0, 41, 6, 16, 16), (0, 42, 0, 19, 19), (0, 42, -5, 15, 16)], 'fur', t=.1); [a.lock('chest', (4.4 * (k % 3 - 1), 48 - 4.4 * (k // 3), -9.6 - .5 * (k // 3)), 6, 8, 'down', [-10, 0, 9 * (k % 3 - 1)], t=.2 * (k % 2)) for k in range(9)]
    a.box('body', [-11.4, 31.6, -8.6], [22.8, 4, 18], 'sash'); a.box('body', [-3, 30.8, -11], [6, 5.6, 3], 'gold', [0, 0, 0]); a.box('body', [-1.6, 32, -11.8], [3.2, 3.2, 1.2], 'glow', [0, 0, 45]); a.lock('body', (6.4, 32, -9.4), 5, 14, 'sash', [-8, 0, 8]); a.lock('body', (9.4, 32, -8.6), 4, 11, 'sash', [-8, -20, 12], t=.3); ring8(a, 'tail', 20, 9, 5, 'down', (0, 14), t=.1); a.leaves('tail', [-5.6, 19, 9], [11.2, 11, 11], 'down', t=.2)
    # Head: round cheeks, a split lip, and ears longer than his patience.
    a.body('head', [(0, 57, 3, 14, 13), (0, 58, -4, 17, 15), (0, 56.6, -10, 14, 12)], 'fur', t=.2); a.body('head', [(3.2, 53.6, -11, 6.4, 6.4), (3.2, 53.4, -15, 5.4, 5.4)], 'down'); a.body('head', [(-3.2, 53.6, -11, 6.4, 6.4), (-3.2, 53.4, -15, 5.4, 5.4)], 'down'); a.box('head', [-1.8, 55.6, -18], [3.6, 2.4, 2], 'ear'); a.box('head', [-1.8, 48.8, -15.8], [1.7, 3, 1.2], 'horn'); a.box('head', [.1, 48.8, -15.8], [1.7, 3, 1.2], 'horn'); a.box('head', [-3, 50, -14.6], [6, 2, 5], 'fur', t=-.3)
    a.box('head', [6, 57.4, -11.6], [3.2, 5, 4.8], 'eye', [0, -20, 0], both=True, slit=0); a.bone('lid_{s}', 'head', (7.4, 63, -9)); a.box('lid_{s}', [5.6, 61.6, -12.4], [4.2, 2.6, 6], 'fur', [6, -20, 10], t=-.3); [a.bar('head', (4.6, 53.6 + .9 * k, -15.4), (12.6, 52 + 2.4 * k, -14), .4, .4, 'down', both=True) for k in range(3)]; [a.lock('head', (8 - k, 55 - 2 * k, -5 + 2 * k), 6, 7, 'down', [0, 70, 14], both=True, t=.2 * (k % 2)) for k in range(3)]
    a.bone('ear_{s}', 'head', (4, 64, -2)); a.bone('ear_{s}_tip', 'ear_{s}', (7, 79, 1))
    for b, y, h, w, x in (('ear_{s}', 63, 6, 6, 4.4), ('ear_{s}', 68, 6, 7.6, 5.4), ('ear_{s}', 73, 6.6, 8, 6.4), ('ear_{s}_tip', 79, 6, 7.4, 7.4), ('ear_{s}_tip', 84.4, 5, 5.6, 8.2), ('ear_{s}_tip', 88.6, 3.6, 3.4, 8.8)): a.box(b, [x - w / 2, y, -2], [w, h, 3], 'fur', [0, -8, -9], t=.1 + (y - 63) * .015); a.box(b, [x - w * .32, y, -2.7], [w * .64, h, 1], 'ear', [0, -8, -9])
    a.box('ear_l', [2.6, 74.6, -3.4], [8.4, 1.5, 5.6], 'gold', [0, -8, -9]); a.box('ear_l', [2.4, 70.6, -3.4], [8, 1.5, 5.6], 'gold', [0, -8, -9])
    # The crown is paper. The real one is still in use.
    for k in range(8): g = TAU * k / 8; a.box('crown', [6.2 * S(g) - 2.7, 65, -5 - 6.2 * C(g) - .4], [5.4, 4.6, .8], 'crown', [0, -math.degrees(g), 0], (6.2 * S(g), 67, -5 - 6.2 * C(g)), t=.2 * (k % 2)); a.box('crown', [6.2 * S(g) - 1.9, 67.6, -5 - 6.2 * C(g) - .4], [3.8, 3.8, .8], 'crown', [0, -math.degrees(g), 45], (6.2 * S(g), 69.5, -5 - 6.2 * C(g)), t=.3)
    a.box('crown', [-1.4, 66, -12.3], [2.8, 2.8, .9], 'sash', [0, 0, 45]); a.box('crown', [3.8, 66.4, -10.6], [1.8, 1.8, .9], 'cloak', [0, -45, 45], both=True)
    # A cloak with the night sitting on it, and white fur round the neck.
    for k in range(12): g = TAU * k / 12; a.leaves('chest', [8.4 * S(g) - 3.6, 47.4, 7.6 * C(g) - 3.6], [7.2, 5.4, 7.2], 'down', [0, math.degrees(g), 0], .2 * (k % 2))
    for k in range(7): x = (k - 3) * 4.6; l = 40 - 1.6 * abs(k - 3); a.box('cloak', [x - 2.7, 50 - l, 8.6 - abs(k - 3) * .5], [5.4, l, 1.2], 'cloak', [9, 0, (k - 3) * 3], (x * .7, 50, 7.6), t=.14 * (k % 2)); a.box('cloak', [x - 2.8, 50 - l - .4, 8.3 - abs(k - 3) * .5], [5.6, 2.8, 1.8], 'down', [9, 0, (k - 3) * 3], (x * .7, 50, 7.6))
    for x, y, w in ((-8, 36, 3), (5, 40, 2.6), (0, 28, 3.6), (9, 24, 2.4), (-5, 19, 2.4), (-11, 24, 2), (4, 15, 2)): z = 9.9 + (50 - y) * .158; a.box('cloak', [x - w / 2, y - w / 2, z], [w, w, .9], 'star', [0, 0, 45]); a.box('cloak', [x - w / 2, y - w / 2, z], [w, w, .9], 'star', t=-.2)
    a.box('chest', [-2, 46, -12.6], [4, 4, 1.6], 'gold', [0, 0, 45]); a.box('chest', [-1, 47, -13], [2, 2, 1.2], 'glow', [0, 0, 45])
    # Arms, the mallet for the rice, and feet for going home with.
    a.bone('arm_{s}', 'chest', (9, 47, -1)); a.bone('arm_{s}_low', 'arm_{s}', (14, 36, -3)); a.body('arm_{s}', [(9, 47.6, -3, 8, 8), (9, 47.6, 3, 8, 8)], 'fur', t=.2); a.bar('arm_{s}', (9.6, 47, -1), (14, 36, -3), 6.6, 7, 'fur', 1); a.bar('arm_{s}_low', (14, 36, -3), (14, 31, -13), 5.6, 6, 'fur', 1, t=.1); a.box('arm_{s}_low', [10.6, 27.6, -18], [6.6, 6, 6.4], 'down', t=.1); [a.box('arm_{s}_low', [10.9 + 2.2 * k, 27.2, -19], [1.9, 3.4, 2], 'down', t=.3) for k in range(3)]; a.bar('arm_{s}_low', (14, 34, -7), (14, 32.6, -10), 7.2, 7.4, 'gold')
    a.bone('mallet', 'arm_r_low', (-14, 30, -16)); a.bar('mallet', (-14, 12, -10), (-14, 66, -28), 3, 3, 'wood', t=-.2); h = (-14, 64, -27.4)
    for w, x in ((12, 0), (10, 45)): a.box('mallet', [h[0] - w / 2, h[1] - w / 2, h[2] - 14], [w, w, 28], 'wood', [18, 0, x], h, t=.2)
    [a.box('mallet', [h[0] - 6.8, h[1] - 6.8, h[2] + z], [13.6, 13.6, 2.2], 'gold', [18, 0, 0], h) for z in (-11, 8)]; a.box('mallet', [h[0] - 6.4, h[1] - 6.4, h[2] - 15.6], [12.8, 12.8, 2.6], 'rice', [18, 0, 0], h, ragged=1); [a.lock('mallet', (h[0] + x, h[1] - 8, h[2] - 11), 3, l, 'rice', [0, 20 * x, 0]) for x, l in ((-3, 7), (1, 10), (4, 5))]; a.box('mallet', [h[0] - 2.4, h[1] - 2.4, h[2] + 13.4], [4.8, 4.8, 1.2], 'glow', [18, 0, 45], h)
    a.bone('leg_{s}', 'body', (8, 24, 4)); a.bone('leg_{s}_low', 'leg_{s}', (12, 14, -5)); a.bone('foot_{s}', 'leg_{s}_low', (12.4, 4, 5)); a.body('leg_{s}', [(8, 25, 6, 12, 15), (12, 15, -4, 10, 11)], 'fur', t=.1); a.bar('leg_{s}_low', (12, 14, -5), (12.4, 4, 5), 6, 6.6, 'fur', 1); a.box('foot_{s}', [8.8, 0, -13], [7.2, 4, 21], 'fur', t=.2); a.box('foot_{s}', [8.6, 0, -15.4], [7.6, 3.4, 6], 'down', t=.1); [a.box('foot_{s}', [9 + 2.5 * k, 0, -16.6], [2, 2.4, 2], 'down', t=.4) for k in range(3)]
    A = {}
    def alive(l, n=1):
        v = TAU * n / l; return {('body', P): lambda t: (0, .8 * S(v * t), 0), ('chest', R): lambda t: (2 * S(v * t), 0, 0), ('head', R): lambda t: (3 * S(v * t - .4), 6 * S(v * t), 0), ('ear_l', R): lambda t: (-4 + 4 * S(v * t), 0, 4 + 3 * S(v * t - .5)), ('ear_r', R): lambda t: (-4 + 4 * S(v * t - .6), 0, -4 - 3 * S(v * t - .2)), ('ear_l_tip', R): lambda t: (-8 + 8 * S(v * t - 1), 0, 0), ('ear_r_tip', R): lambda t: (-30 + 8 * S(v * t - 1.4), 0, -14), ('cloak', R): lambda t: (4 + 3 * S(v * t - .6), 0, 2 * S(v * t)), ('tail', R): lambda t: (0, 12 * S(3 * v * t), 0),
                ('arm_l', R): lambda t: (4 * S(v * t), 0, 6), ('arm_r', R): lambda t: (-4 - 4 * S(v * t), 0, -6), ('mallet', R): lambda t: (-46 + 2 * S(v * t), 0, -16), ('lid_{s}', P): lambda t: (0, 0, 0), ('crown', R): lambda t: (-4, 0, 9), ('leg_{s}', R): lambda t: (0, 0, 2)}
    act = lambda l, ch: clip(l, False, merge(alive(l, max(1, round(l / 1.6))), ch), .05)
    A['idle'] = clip(3.2, True, merge(alive(3.2), {('ear_l', R): lambda t: (-4 - 30 * hump(t, 1, 1.15, 1.5), 0, 4 + 24 * hump(t, 1, 1.15, 1.5)), ('foot_l', R): lambda t: (-20 * sum(hump(t, 2 + .25 * i, 2.1 + .25 * i, 2.22 + .25 * i) for i in range(3)), 0, 0), ('lid_{s}', P): lambda t: (0, -2.6 * hump(t, .5, .6, .75), 0)}), .05); v = TAU / .7
    hop = lambda u: max(0, S(u)) ** .7
    A['walk'] = clip(.7, True, merge(alive(.7), {('body', P): lambda t: (0, 7 * hop(v * t), 0), ('body', R): lambda t: (12 * C(v * t), 0, 0), ('leg_{s}', R): lambda t: (-34 * C(v * t), 0, 2), ('leg_{s}_low', R): lambda t: (26 * C(v * t), 0, 0), ('foot_{s}', R): lambda t: (30 * max(0, C(v * t)), 0, 0), ('ear_{s}', R): lambda t: (-24 - 14 * S(v * t), 0, 6), ('ear_{s}_tip', R): lambda t: (-20 - 16 * S(v * t), 0, 0), ('cloak', R): lambda t: (22 + 12 * S(v * t), 0, 0)}), .05)
    A['pound'] = act(1.6, {('arm_r', R): lambda t: (-130 * hold(t, .1, .55, .64, .8) - 40 * hold(t, .7, .82, 1.1, 1.5), 0, -6), ('arm_l', R): lambda t: (-120 * hold(t, .1, .55, .64, .8) - 40 * hold(t, .7, .82, 1.1, 1.5), -30 * hold(t, .1, .5, 1.1, 1.5), 0), ('mallet', R): lambda t: (-46 + 14 * hold(t, .1, .55, .64, .8) + 150 * hold(t, .68, .82, 1.1, 1.5), 0, -16 * (1 - hold(t, .1, .5, 1.1, 1.5))), ('chest', R): lambda t: (-22 * hold(t, .1, .55, .64, .78) + 34 * hold(t, .7, .82, 1.1, 1.5), 0, 0), ('body', P): lambda t: (0, 5 * hump(t, .2, .58, .8) - 5 * hump(t, .74, .84, 1.3), 0), ('ear_{s}', R): lambda t: (30 * hump(t, .7, .9, 1.3) - 20 * hump(t, .2, .5, .8), 0, 6)})     # .8
    le = lambda t: sum(hold(t, .2 + .9 * i, .34 + .9 * i, .8 + .9 * i, .92 + .9 * i) for i in range(3)); sq = lambda t: sum(hump(t, .88 + .9 * i, .96 + .9 * i, 1.12 + .9 * i) for i in range(3)) + hump(t, 0, .18, .3)
    A['hops'] = act(3.2, {('body', P): lambda t: (0, -8 * sq(t), 0), ('body', R): lambda t: (20 * le(t), 0, 0), ('leg_{s}', R): lambda t: (60 * le(t) - 20 * sq(t), 0, 4), ('leg_{s}_low', R): lambda t: (-30 * le(t) + 20 * sq(t), 0, 0), ('foot_{s}', R): lambda t: (40 * le(t), 0, 0), ('ear_{s}', R): lambda t: (-50 * le(t) + 20 * sq(t), 0, 6), ('cloak', R): lambda t: (50 * le(t), 0, 0), ('arm_r', R): lambda t: (-70 * le(t), 0, -20 * le(t)), ('arm_l', R): lambda t: (-50 * le(t), 0, 30 * le(t))})
    to = lambda t: sum(hump(t, .2 + .35 * i, .42 + .35 * i, .68 + .35 * i) for i in range(4))
    A['cakes'] = act(2, {('arm_l', R): lambda t: (-120 * to(t), 0, 14 * to(t)), ('chest', R): lambda t: (10 * to(t), 14 * S(t * 9), 0), ('head', R): lambda t: (-8 * to(t), 0, 0), ('ear_{s}', R): lambda t: (18 * to(t), 0, 6)})     # .4, .75, 1.1, 1.45
    mo = lambda t: hold(t, .2, .9, 9.2, 9.7); be = lambda t: sum(hump(t, 2.2 * i - .7, 2.2 * i - .12, 2.2 * i + .12) for i in range(1, 5)); dn = lambda t: sum(hold(t, 2.2 * i - .08, 2.2 * i + .02, 2.2 * i + .3, 2.2 * i + .7) for i in range(1, 5))
    A['moon'] = act(11, {('arm_l', R): lambda t: (-160 * mo(t) * (1 - .5 * dn(t)), 0, 20 * mo(t)), ('arm_r', R): lambda t: (-20 * mo(t) - 110 * be(t) - 30 * dn(t), 0, -6), ('mallet', R): lambda t: (-46 + 10 * be(t) + 134 * dn(t), 0, -16), ('chest', R): lambda t: (-12 * mo(t) - 10 * be(t) + 36 * dn(t), 0, 0), ('head', R): lambda t: (-18 * mo(t) * (1 - dn(t)), 8 * S(t * 2), 0), ('ear_{s}', R): lambda t: (-16 * mo(t) + 30 * dn(t), 0, 10 + 4 * S(t * 3)), ('cloak', R): lambda t: (18 * mo(t) + 6 * S(t * 3), 0, 3 * S(t * 2)), ('body', P): lambda t: (0, 2 * S(t * 2.5) * mo(t) - 4 * dn(t), 0)})
    A['arrive'] = clip(2, False, merge(alive(2), {('root', P): lambda t: (0, 160 * (1 - ease(t, 0, .9)), 0), ('body', P): lambda t: (0, -10 * hump(t, .85, 1.02, 1.5), 0), ('leg_{s}', R): lambda t: (40 * (1 - ease(t, .7, 1)), 0, 4), ('cloak', R): lambda t: (100 * (1 - ease(t, .8, 1.6)), 0, 0), ('ear_{s}', R): lambda t: (60 * (1 - ease(t, .8, 1.3)) - 40 * hump(t, .9, 1.2, 1.7), 0, 6), ('arm_r', R): lambda t: (-100 * (1 - ease(t, 1.1, 1.7)), 0, -10)}), .05)
    A['stunned'] = clip(2, True, {('body', P): lambda t: (0, -12, 0), ('body', R): lambda t: (-8, 0, 5 * S(math.pi * t)), ('chest', R): lambda t: (18, 8 * S(math.pi * t), 0), ('head', R): lambda t: (16, 14 * S(math.pi * t), 12 * S(TAU * t)), ('leg_{s}', R): lambda t: (-62, 0, 20), ('leg_{s}_low', R): lambda t: (30, 0, 0), ('foot_{s}', R): lambda t: (-30 + 8 * S(TAU * t), 0, 0), ('ear_l', R): lambda t: (20 + 8 * S(math.pi * t), 0, 56), ('ear_r', R): lambda t: (20 + 8 * S(math.pi * t), 0, -56), ('ear_{s}_tip', R): lambda t: (0, 0, 40), ('arm_{s}', R): lambda t: (-10, 0, 30), ('mallet', R): lambda t: (70, 0, 20), ('lid_{s}', P): lambda t: (0, -2.6, 0), ('crown', P): lambda t: (3, -3, -2), ('crown', R): lambda t: (10, 0, 26), ('cloak', R): lambda t: (-4, 0, 0)}, .1)
    A['death'] = clip(3, False, merge(alive(3, 2), {('body', P): lambda t: (0, -12 * ease(t, .2, .7), 0), ('leg_{s}', R): lambda t: (-62 * ease(t, .2, .7), 0, 20 * ease(t, .2, .7)), ('head', R): lambda t: (20 * ease(t, .3, .9) - 50 * ease(t, 1.2, 1.7), 0, 0), ('crown', P): lambda t: (0, 50 * hump(t, 1.2, 1.9, 2.8), 0), ('ear_{s}', R): lambda t: (30 * ease(t, .3, .9), 0, 40 * ease(t, .3, .9)), ('root', P): lambda t: (0, 200 * ease(t, 1.5, 3) ** 1.6, 0), ('root', Z): lambda t: [max(.02, 1 - ease(t, 1.9, 3))] * 3}), .05)
    return a, A

ALL = (pallbearer, grave, copycat, deadbolt, coo_detat, kettledrum, weathercock, curfew, cumulonimbaa, raccoonteur, moomentum, bill, knightmare, dingbat, gustav, wrapstar, gecko, ursa, paige, mary, hare)

# ---------------------------------------------------------------- Wax Lyrical: a giant who is mostly candle, and his four small ones
TALLOW = ('horn', ramp('7c6440 a88c5c cdb27e e6d2a2 f6eac4 fffae4')); FIRE = ('glow', ramp('d8480c f4801c ffb838 ffe478 fffbd4')); BRASSY = ('plate', ramp('2c1c08 543810 86601c b88c34 dcb858 f4e098'))
def flame(a, bone, c, s=1.):
    """A flame: three leaning boxes, each smaller and brighter."""
    x, y, z = c
    for k, (w, h, up, t) in enumerate(((4.4, 5.4, 0, -.6), (3.4, 6, 2.6, .2), (1.9, 5.4, 6, 1))): a.box(bone, [x - w * s / 2, y + up * s, z - w * s / 2], [w * s, h * s, w * s], 'fire', [0, 45 * (k % 2) + 20, 6 * (k - 1)], (x, y + up * s, z), t=t)
def drips(a, bone, y, r, n, longest, mat='wax', c=(0, 0), phase=0.):
    """Wax that ran down and thought better of it."""
    for k in range(n):
        g = TAU * (k + phase) / n; l = longest * (.35 + .65 * abs(S(k * 2.4 + phase))); x, z = c[0] + r * S(g), c[1] + r * C(g); w = 2.6 + 1.2 * abs(S(k * 1.7)); a.box(bone, [x - w / 2, y - l, z - w / 2], [w, l, w], mat, [0, math.degrees(g), 0], (x, y, z), t=.25 * (k % 3) - .1); a.box(bone, [x - w * .66, y - l - 1.4, z - w * .66], [w * 1.32, 2.6, w * 1.32], mat, [0, math.degrees(g), 0], (x, y, z), t=.4)
def candle(lit):
    a = Sculpt({'wax': TALLOW, 'brass': BRASSY, 'fire': FIRE, 'wick': ('plate', ramp('0c0808 1c1410 302420'))}); a.bone('root'); a.bone('fire', 'root', (0, 36, 0))
    for y, h, r in ((0, 2, 7), (2, 1.6, 5), (3.6, 5, 2.2), (8.6, 1.8, 3.6), (10.4, 1.4, 6), (11.8, 1.6, 6.6)): ring8(a, 'root', y, h, r, 'brass', t=.1 * (y % 3))
    a.horn('root', [(6, 12, 0), (10, 11, 0), (11, 7, 0), (8, 5.4, 0), (5, 9, 0)], 1.8, 1.4, 'brass')
    for k in range(4): ring8(a, 'root', 13 + 5 * k, 5.1, 4.2 - .12 * k, 'wax', (.25 * S(k * 2), .25 * C(k * 2)), t=.15 * (k % 2))
    ring8(a, 'root', 32.6, 1.4, 4.4, 'wax', t=.3); drips(a, 'root', 33.6, 4, 8, 11); a.box('root', [-.6, 33.6, -.6], [1.2, 3.4, 1.2], 'wick', [6, 0, 8])
    if lit: flame(a, 'fire', (0, 35.6, 0), 1.25)
    return a, {'idle': clip(1.2, True, {('fire', Z): lambda t: (1 + .1 * S(TAU * t / .4), 1 + .16 * S(TAU * t / .6), 1 + .1 * C(TAU * t / .4)), ('fire', R): lambda t: (5 * S(TAU * t / 1.2), 0, 6 * C(TAU * t / .6))}, .05)}
def wax():
    a = Sculpt({**BASE, 'wax': TALLOW, 'old': ('horn', ramp('4c3820 78603c a4875c c8ac7c e0caa0')), 'brass': BRASSY, 'fire': FIRE, 'wick': ('plate', ramp('0c0808 1c1410 302420 4c3c34')), 'velvet': ('fur', ramp('2c0812 50101e 7c1c30 ac344c d86478')), 'glow': ('glow', ramp('e06810 ffa028 ffd860 fff8c0'))})
    a.bone('root'); a.bone('body', 'root', (0, 18, 0)); a.bone('chest', 'body', (0, 36, 0)); a.bone('head', 'chest', (0, 56, 0)); a.bone('jaw', 'head', (0, 60, -8)); a.bone('fire', 'head', (0, 86, 0)); [a.bone(f'fire{i}', 'head', (x, y, z)) for i, x, y, z in ((1, -9, 78, 2), (2, 9, 75, 1))]
    # The dish he stands in, with its own handle. It walks when he does.
    for y, h, r, m in ((9, 3, 14, 'brass'), (12, 2, 17, 'brass'), (13.8, 1.8, 18.4, 'brass')): ring8(a, 'body', y, h, r, m, t=.15 * (y % 2))
    a.horn('body', [(17, 14, 3), (25, 15, 3), (29, 20, 3), (27, 27, 3), (21, 27, 3), (18, 22, 3)], 3.4, 2.8, 'brass')
    # Trunk: courses of wax, thinner to the top, with everything he has ever cried.
    for k in range(5): ring8(a, 'body', 15 + 4.4 * k, 4.8, 15.4 - .7 * k, 'old', (.4 * S(k * 2), .4 * C(k * 2)), t=.14 * (k % 2) + .12 * k)
    for k in range(4): ring8(a, 'chest', 36.4 + 4.6 * k, 4.9, 12.8 - .5 * k, 'old', (.4 * S(k * 2 + 1), 0), t=.14 * (k % 2) + .7)
    drips(a, 'chest', 50, 12.9, 11, 19); drips(a, 'body', 35, 13.9, 11, 18, phase=.5); drips(a, 'body', 24, 15.2, 12, 9, 'old', phase=.2); ring8(a, 'chest', 53.8, 2.4, 8, 'old')
    # A singer's bow, and a chain of snuffed wicks.
    for m in (1, -1): a.box('chest', [0 if m > 0 else -8.4, 48.6, -14.8], [8.4, 6.2, 2.4], 'velvet', [0, 0, 8 * m], (0, 51.6, -14), t=.2); a.lock('chest', (m * 2.4, 49, -14.4), 4, 10, 'velvet', [-6, 0, 10 * m])
    a.box('chest', [-2, 49.6, -15.6], [4, 4, 3], 'velvet', t=.5); a.box('chest', [-1, 50.6, -16.2], [2, 2, 1], 'brass', [0, 0, 45]); a.box('body', [-3, 30, -15], [6, 6, 2.4], 'brass', [0, 0, 45]); a.box('body', [-1.8, 31.2, -15.8], [3.6, 3.6, 1.4], 'glow', [0, 0, 45])
    # Head: a fat stump with a brow like a cliff, lit from the inside.
    for k in range(5): ring8(a, 'head', 57 + 4.6 * k, 4.9, (10.2, 11, 10.8, 10, 9)[k], 'old', (.3 * S(k * 2), 0), t=.12 * (k % 2) + .9)
    ring8(a, 'head', 79.6, 2, 9.6, 'wax', t=.35); drips(a, 'head', 80.6, 9, 12, 9, phase=.3); ring8(a, 'head', 80.8, .9, 6.4, 'glow', t=-.4)
    a.box('head', [1.4, 65.4, -12.4], [7.4, 6, 2.6], 'wick', [0, -14, 0], both=True); a.box('head', [2.6, 66.2, -13.2], [5, 4, 1.6], 'glow', [0, -14, 0], both=True); a.bone('brow_{s}', 'head', (5, 72, -11)); a.box('brow_{s}', [.8, 70.6, -14], [8.4, 3, 4.6], 'wax', [0, -12, -12], t=.3); a.box('brow_{s}', [6.6, 67.6, -13.2], [2.6, 4, 2.6], 'wax', [0, -14, 0], t=.1)
    a.box('head', [-2, 62.6, -14.2], [4, 7, 4.4], 'wax', [-8, 0, 0], t=.4); a.box('head', [-2.8, 61.4, -14.8], [5.6, 2.8, 4.4], 'wax', t=.5); a.box('head', [-6, 57.6, -11.8], [12, 3.4, 2.6], 'wick'); a.box('head', [-4.8, 58.2, -12.2], [9.6, 2, 1.2], 'glow', t=-.5)
    for k in range(4): x = 1.4 + 2.5 * k; a.box('head', [x, 57.6 - .9 * k, -13.8 + .5 * k], [2.3, 4 + 1.2 * k, 2.4], 'wax', [0, -8 * k, 10 + 4 * k], (x, 61, -12.6), both=True, t=.2 + .1 * (k % 2))
    a.box('jaw', [-6.4, 53.6, -12.4], [12.8, 4.6, 5], 'wax', t=.1); [a.box('jaw', [x - 1.4, 50.4 + abs(x) * .4, -12.8], [2.8, 5 - abs(x) * .3, 3.4], 'wax', t=.3) for x in (-4, 0, 4)]
    # Three wicks: the big one, and two he grew later.
    a.box('head', [-.9, 80.6, -.9], [1.8, 6, 1.8], 'wick', [4, 0, 5]); flame(a, 'fire', (0, 84.4, 0), 1.9)
    for i, x, y, z in ((1, -10, 75, 2), (2, 10, 72, 1)): ring8(a, 'head', y - 9, 9.4, 3, 'wax', (x, z), t=.2); ring8(a, 'head', y, 1, 3.3, 'wax', (x, z), t=.4); drips(a, 'head', y + .6, 3, 5, 6, c=(x, z)); a.box('head', [x - .5, y + .6, z - .5], [1, 2.6, 1], 'wick'); flame(a, f'fire{i}', (x, y + 2.4, z), .95)
    # Arms like candle branches: brass to the elbow, wax from there on. The right one holds the snuffer.
    a.bone('arm_{s}', 'chest', (12, 49, 0)); a.bone('arm_{s}_low', 'arm_{s}', (20, 38, -2)); ring8(a, 'arm_l', 45.4, 7.6, 5, 'wax', (13, 0), t=.2); ring8(a, 'arm_r', 45.4, 7.6, 5, 'wax', (-13, 0), t=.2); drips(a, 'arm_l', 46.4, 4.8, 7, 7, c=(13, 0)); drips(a, 'arm_r', 46.4, 4.8, 7, 7, c=(-13, 0))
    a.bar('arm_{s}', (13.4, 48, 0), (20, 38, -2), 5, 5, 'brass', .6); a.bar('arm_{s}', (16, 44, -.8), (17.6, 41.6, -1.2), 7, 7, 'brass', 0, 45, t=.3); a.body('arm_{s}_low', [(20, 38, -2, 6.4, 6.4), (21, 33, -8, 7.4, 7.4), (21, 30, -14, 8.4, 8)], 'wax', t=.1); [a.box('arm_{s}_low', [18 + 3.2 * k, 23 + k % 2, -10 - 2 * k], [2.2, 8, 2.2], 'wax', t=.3) for k in range(2)]
    a.box('arm_{s}_low', [16.6, 26, -20.4], [8.8, 8, 7], 'wax', t=.2); [a.box('arm_{s}_low', [16.4 + 3 * k, 25, -22.6], [2.7, 6.4, 3.4], 'wax', t=.35 - .1 * k) for k in range(3)]
    a.bone('snuffer', 'arm_r_low', (-21, 29, -20)); a.bar('snuffer', (-21, 16, -14), (-21, 62, -35), 2.6, 2.6, 'brass', t=.2); a.bar('snuffer', (-21, 27, -19), (-21, 34, -22.2), 4, 4, 'velvet'); a.horn('snuffer', [(-21, 16, -14), (-21, 12, -12), (-21, 10, -8.6), (-21, 13, -7)], 2.4, 1.6, 'brass')
    p = lambda q: lerp((-21, 62, -35), (-21, 75.6, -41.4), q)
    for k, (u, v, w) in enumerate(((-.1, .2, 16), (.16, .42, 13.4), (.4, .66, 10.4), (.64, .88, 7), (.86, 1.1, 3.6))): a.bar('snuffer', p(u), p(v), w, w, 'brass', 0, 0, t=.1 * (k % 2)); a.bar('snuffer', p(u), p(v), w * .96, w * .96, 'brass', 0, 45, t=.25)
    a.bar('snuffer', p(-.22), p(-.06), 17.4, 17.4, 'brass', t=.5); a.bar('snuffer', p(-.24), p(-.2), 13, 13, 'wick')
    # Stub feet under the dish.
    a.bone('leg_{s}', 'root', (7, 10, 0)); ring8(a, 'leg_l', 3, 8, 5, 'old', (7, 0)); ring8(a, 'leg_r', 3, 8, 5, 'old', (-7, 0)); a.box('leg_{s}', [2.4, 0, -8], [9.4, 4.4, 12.6], 'old', t=.2); [a.box('leg_{s}', [2.4 + 3.2 * k, 0, -9.8], [2.9, 3.2, 3], 'wax', t=.2) for k in range(3)]
    A = {}
    def alive(l, n=1):
        v = TAU * n / l; f = TAU * round(l / .5) / l
        return {('body', R): lambda t: (0, 2 * S(v * t), 1.6 * S(v * t)), ('chest', R): lambda t: (2 * S(v * t), 2 * S(v * t - .4), 2 * S(v * t - .3)), ('chest', Z): lambda t: (1 + .012 * S(v * t), 1 + .02 * S(v * t), 1 + .012 * S(v * t)), ('head', R): lambda t: (2 * S(v * t - .6), 6 * S(v * t - .8), 2 * S(v * t - .5)), ('fire', Z): lambda t: (1 + .1 * S(f * t), 1 + .16 * C(f * t), 1 + .1 * S(f * t)), ('fire', R): lambda t: (6 * S(v * t), 0, 7 * C(v * t)), ('fire1', Z): lambda t: (1, 1 + .2 * S(f * t), 1), ('fire2', Z): lambda t: (1, 1 + .2 * C(f * t), 1),
                ('arm_l', R): lambda t: (3 * S(v * t), 0, 5 + 3 * S(v * t)), ('arm_r', R): lambda t: (-3 * S(v * t), 0, -5 - 3 * S(v * t)), ('jaw', R): lambda t: (3 + 3 * S(v * t), 0, 0), ('snuffer', R): lambda t: (62 + 2 * S(v * t), 0, 0), ('leg_{s}', R): lambda t: (0, 0, 0)}
    act = lambda l, ch: clip(l, False, merge(alive(l, max(1, round(l / 1.6))), ch), .05)
    A['idle'] = clip(3.2, True, alive(3.2), .1); v = TAU / 1.1
    A['walk'] = clip(1.1, True, merge(alive(1.1), {('leg_l', R): lambda t: (26 * S(v * t), 0, 0), ('leg_r', R): lambda t: (-26 * S(v * t), 0, 0), ('leg_l', P): lambda t: (0, 3 * max(0, C(v * t)), 0), ('leg_r', P): lambda t: (0, 3 * max(0, -C(v * t)), 0), ('body', R): lambda t: (3, 0, 7 * S(v * t)), ('body', P): lambda t: (0, 1.4 * abs(C(v * t)), 0), ('fire', R): lambda t: (18 + 5 * S(2 * v * t), 0, 0)}), .05)
    up = lambda t: hump(t, 0, .6, .8); dn = lambda t: hold(t, .66, .82, 1.05, 1.5)
    A['slam'] = act(1.6, {('arm_r', R): lambda t: (-128 * up(t) - 56 * dn(t), 0, -5), ('arm_r_low', R): lambda t: (-20 * up(t) + 16 * dn(t), 0, 0), ('snuffer', R): lambda t: (62 - 68 * up(t) + 38 * dn(t), 0, 0), ('chest', R): lambda t: (-16 * up(t) + 30 * dn(t), 12 * up(t) - 14 * dn(t), 0), ('head', R): lambda t: (10 * up(t) - 14 * dn(t), 0, 0), ('fire', R): lambda t: (-30 * up(t) + 30 * dn(t), 0, 0)})
    fl = lambda t: sum(hump(t, .1 + .3 * i, .34 + .3 * i, .6 + .3 * i) for i in range(5))
    A['drip'] = act(2.1, {('arm_l', R): lambda t: (-120 * hold(t, 0, .3, 1.6, 2.1) + 50 * fl(t), 0, 5), ('arm_l_low', R): lambda t: (-30 * fl(t), 0, 0), ('chest', R): lambda t: (12 * fl(t) - 4, -12 * hold(t, 0, .3, 1.6, 2.1), 0), ('head', R): lambda t: (-8 * fl(t), 0, 10 * S(t * 6))})
    fa = lambda t: hump(t, .2, .6, .85) + hump(t, .95, 1.3, 1.55)
    A['wick'] = act(1.9, {('fire', Z): lambda t: (1 + .9 * fa(t), 1 + 1.3 * fa(t), 1 + .9 * fa(t)), ('chest', R): lambda t: (-14 * fa(t), 0, 0), ('chest', P): lambda t: (0, -3 * hump(t, 0, .3, .6) - 3 * hump(t, .75, 1, 1.3), 0), ('arm_{s}', R): lambda t: (-20 * fa(t), 0, 64 * fa(t)), ('head', R): lambda t: (-22 * fa(t), 0, 0), ('jaw', R): lambda t: (34 * fa(t), 0, 0)})
    bl = lambda t: sum(hump(t, 3.5 + 3.7 * i, 4.6 + 3.7 * i, 4.95 + 3.7 * i) for i in range(4)); ou = lambda t: sum(hump(t, 4.8 + 3.7 * i, 4.98 + 3.7 * i, 5.5 + 3.7 * i) for i in range(4))
    A['vigil'] = act(16.5, {('chest', Z): lambda t: (1 + .14 * bl(t), 1 + .05 * bl(t), 1 + .14 * bl(t)), ('chest', R): lambda t: (-18 * bl(t) + 20 * ou(t), 3 * S(t * 1.6), 0), ('head', R): lambda t: (-16 * bl(t) + 14 * ou(t), 5 * S(t * 1.1), 0), ('jaw', R): lambda t: (10 * bl(t) + 30 * ou(t), 0, 0), ('head', P): lambda t: (0, 0, -4 * ou(t)), ('arm_{s}', R): lambda t: (10 * bl(t), 0, 26 * bl(t) + 8), ('fire', R): lambda t: (40 * bl(t) - 70 * ou(t), 0, 6 * S(t * 7))})
    A['arrive'] = clip(2, False, merge(alive(2), {('root', Z): lambda t: (1.5 - .5 * ease(t, 0, 1.4), .06 + .94 * ease(t, 0, 1.4), 1.5 - .5 * ease(t, 0, 1.4)), ('fire', Z): lambda t: [.02 + 1.6 * ease(t, 1.2, 1.5) - .62 * ease(t, 1.5, 1.9)] * 3}), .05)
    A['stunned'] = clip(2, True, merge(alive(2), {('body', R): lambda t: (8, 0, 5 * S(math.pi * t)), ('body', Z): lambda t: (1.14, .76, 1.14), ('body', P): lambda t: (0, -3, 0), ('chest', R): lambda t: (20, 6 * S(math.pi * t), 0), ('head', R): lambda t: (26, 10 * S(math.pi * t), 12 * S(math.pi * t)), ('arm_{s}', R): lambda t: (-18, 0, 4), ('arm_{s}_low', R): lambda t: (34, 0, 0), ('snuffer', R): lambda t: (80, 0, 0), ('jaw', R): lambda t: (26, 0, 0), ('fire', Z): lambda t: [1.5 + .2 * S(TAU * t * 2)] * 3, ('brow_{s}', P): lambda t: (0, -2, 0)}), .1)
    A['death'] = clip(3, False, merge(alive(3, 2), {('body', Z): lambda t: (1 + .7 * ease(t, .3, 2.2), 1 - .9 * ease(t, .3, 2.2), 1 + .7 * ease(t, .3, 2.2)), ('body', P): lambda t: (0, -9 * ease(t, .3, 1.6), 0), ('fire', Z): lambda t: [max(.02, 1 + .8 * hump(t, 0, .6, 1.4) - ease(t, 1.5, 2.1))] * 3, ('head', R): lambda t: (30 * ease(t, .4, 1.6), 0, 16 * ease(t, .4, 1.6)), ('arm_{s}', R): lambda t: (0, 0, 40 * ease(t, .4, 1.6)), ('root', Z): lambda t: [max(.02, 1 - ease(t, 2.4, 3))] * 3}), .05)
    return a, A

# ---------------------------------------------------------------- the Statue of Limitations: justice, in marble, off her plinth
def seal():
    """A seal as big as a cartwheel, lying on its file."""
    a = Sculpt({'gold': GOLD, 'wax': ('plate', ramp('3c0410 6c0c1c a01c2c d03c40 f07868')), 'paper': ('fur', ramp('8c7c5c b8a880 dccca4 f4e8c8 fffaec')), 'ribbon': ('fur', ramp('141c48 24347c 3c58b0 6c8cd8'))}); a.bone('root'); a.bone('disc', 'root', (0, 5, 0))
    for k in range(3): a.box('root', [-9, 1.3 * k, -8], [18, 1.2, 16], 'paper', [0, 12 * k - 10, 0], t=.2 * k)
    a.box('root', [-10, 1.6, -1.4], [20, 3, 2.8], 'ribbon', [0, 30, 0]); ring8(a, 'disc', 4, 1.8, 8.6, 'wax'); [a.box('disc', [8.6 * S(TAU * k / 9) - 1.8, 4, 8.6 * C(TAU * k / 9) - 1.8], [3.6, 1.6, 3.6], 'wax', [0, 40 * k, 0], t=.2) for k in range(9)]
    ring8(a, 'disc', 5.6, 1.4, 7, 'gold'); ring8(a, 'disc', 6.6, .9, 5.2, 'gold', t=.5); a.box('disc', [-.9, 7.3, -4], [1.8, 1, 8], 'gold', t=1); a.box('disc', [-3.8, 7.3, -3], [7.6, 1, 1.5], 'gold', t=1); [a.box('disc', [x - 1.4, 7.3, .4], [2.8, 1, 2], 'gold', t=.9) for x in (-3, 3)]
    a.bone('stamp', 'disc', (0, 9, 0)); ring8(a, 'stamp', 8.4, 2, 3, 'gold', t=-.2); ring8(a, 'stamp', 10.4, 6, 1.7, 'ribbon'); ring8(a, 'stamp', 16, 3.4, 2.8, 'gold', t=.3); ring8(a, 'stamp', 19, 1.6, 1.8, 'gold', t=.6)
    return a, {'idle': clip(2, True, {('stamp', P): lambda t: (0, 2.4 + 1.6 * S(math.pi * t), 0), ('stamp', R): lambda t: (0, 180 * t, 0)}, .1)}
def statue():
    a = Sculpt({**BASE, 'marble': ('horn', ramp('4c4c58 74747e 9c9ca4 c0c0c6 dedee2 f4f4f6 ffffff')), 'shade': ('horn', ramp('34343e 54545e 7a7a84 a0a0a8 c4c4ca')), 'vein': ('plate', ramp('3c4454 5c6880 8494ac')), 'gold': GOLD, 'moss': ('leaf', ramp('1c2c14 304c20 4c7430 74a04c a4c878')), 'eye': ('glow', ramp('c88410 ffc840 fff0a8 ffffff')), 'band': ('fur', ramp('28303c 445064 6c7c94 98a8bc')), 'dirt': ('plate', ramp('1c1814 342c24 50443a 70604e'))})
    a.bone('root'); a.bone('body', 'root', (0, 30, 0)); a.bone('chest', 'body', (0, 42, 0)); a.bone('head', 'chest', (0, 60, 0)); a.bone('skirt', 'body', (0, 34, 0))
    # A robe of folds, heavy and straight, with a chip out of the hem.
    for k in range(18):
        g = TAU * k / 18; r0, r1 = 7.6, 12.6; top, bot = (r0 * S(g), 35, r0 * .86 * C(g)), (r1 * S(g), 6 + (3 if k in (4, 5) else k % 2), r1 * .9 * C(g)); a.bar('skirt', top, bot, 4.6, 4, 'marble' if k % 2 else 'shade', .6, t=.1 if k % 2 else .9)
    for k in range(6): ring8(a, 'skirt', 7 + 4.6 * k, 4.7, 10.6 - .72 * k, 'shade', t=-.6)
    a.body('body', [(0, 33, 4, 15, 13), (0, 34, -4, 15, 12)], 'marble'); a.box('body', [-8.8, 35.4, -7.4], [17.6, 2.8, 14.8], 'gold'); a.box('body', [-2, 34.8, -8.4], [4, 4, 1.6], 'gold', [0, 0, 45], t=.5)
    a.body('chest', [(0, 46, 5, 16, 17), (0, 47.4, 0, 19, 18), (0, 46.6, -5, 16, 15)], 'marble', t=.1)
    # The toga goes over one shoulder and comes down the back.
    for k in range(6): a.bar('chest', (9.4 - .7 * k, 56.6 - .5 * k, -4.6 - .6 * k), (-7.6 - .3 * k, 40 - 1.7 * k, -8.8 + .1 * k), 3, 2.2, 'marble' if k % 2 else 'shade', t=.3 if k % 2 else .9)
    for k in range(5): x = 8.8 - 3.4 * k; a.box('chest', [x - 1.9, 20 + 2.4 * k, 7.6 + .3 * (k % 2)], [3.8, 36 - 3.4 * k, 2.4], 'marble' if k % 2 else 'shade', [7, 0, -6], (x, 56, 8), t=.1 if k % 2 else .7)
    for p, q in (((-6, 52, -8.6), (-3.4, 47, -9.4)), ((-3.4, 47, -9.4), (-5, 43.6, -9.2)), ((-3.4, 47, -9.4), (-1, 45, -9.8)), ((6, 44, 9.4), (3, 38, 10))): a.bar('chest', p, q, .7, .8, 'vein', .3)
    # Head: a judge's wig in stone, a blindfold pushed up on one side, and one eye open.
    ring8(a, 'head', 56, 5, 4.2, 'marble', t=-.2); ring8(a, 'head', 61, 3, 6.6, 'marble', (0, -.6), t=-.1); ring8(a, 'head', 63.6, 8.4, 7.8, 'marble', (0, -.2), t=.1); ring8(a, 'head', 71.6, 2.4, 6.8, 'marble', (0, 0), t=.2)
    a.box('head', [-1.2, 64, -10.2], [2.4, 5.2, 3], 'marble', [-6, 0, 0], t=.5); a.box('head', [-2.6, 61.8, -8.6], [5.2, 1, 1.4], 'vein', t=-.2); a.box('head', [-2.2, 60.2, -8.8], [4.4, 1.4, 1.6], 'marble', t=.5)
    a.box('head', [-8.6, 67, -9], [17.2, 3.4, 17], 'band', [0, 0, -9], (0, 68.6, 0)); a.box('head', [-8.8, 68, -9.2], [17.6, .9, 17.4], 'band', [0, 0, -9], (0, 68.6, 0), t=.9); a.lock('head', (4, 70, 9), 4.4, 15, 'band', [12, 0, 10]); a.lock('head', (1, 70, 9), 4, 12, 'band', [16, 0, -6], t=.3)
    a.box('head', [-6.4, 65, -8.6], [4.4, 2.6, 1.2], 'vein', [0, 12, 0], t=-.6); a.box('head', [-5.4, 65.1, -9.1], [2.6, 2.2, 1], 'eye', [0, 12, 0]); a.bone('brow', 'head', (-4, 67, -8)); a.box('brow', [-7, 67, -9.8], [5.6, 1.6, 2], 'marble', [0, 12, 10], t=.6)
    for k in range(5): ring8(a, 'head', 73.4 + .5 * (k == 2), 2.6, 7.6 - 1.3 * k, 'shade', (0, 1 - .2 * k), t=.6 + .2 * k) if k < 1 else None
    for m in (1, -1):
        for j in range(5):   # rolls of hair, each turned up at the end
            for i in range(2): z = -3.4 + 5.6 * i; a.bar('head', (m * 8.4, 74 - 3.5 * j, z), (m * 9.4, 73 - 3.5 * j, z + 4.8), 3.6, 3.4, 'shade', .2, 45 * (j % 2), t=.5 + .3 * ((i + j) % 2))
    [a.bar('head', (x, 75.4 - .12 * x * x, -5 + 4 * i), (x, 76 - .12 * x * x, -1.4 + 4 * i), 3.5, 3.2, 'shade', .2, t=.6 + .3 * ((i + j) % 2)) for i in range(4) for j, x in enumerate((-5, -1.7, 1.7, 5))]; [a.bar('head', (x, 73 - 3.5 * j, 8.4), (x + 3.2, 73 - 3.5 * j, 8.4), 3.4, 3.4, 'shade', 0, t=.5 + .3 * (j % 2)) for j in range(4) for x in (-5.4, -1.6, 2.2)]
    # A laurel in gold, and the pigeons' opinion of him.
    for m in (1, -1): [a.box('head', [m * (2.6 + 1.9 * k) - 1, 75.6 - .7 * k, -9 + 1.5 * k], [2, 3.6, 1], 'gold', [-16, -m * 24 * k / 3, -m * (20 + 8 * k)], (m * (2.6 + 1.9 * k), 75.6 - .7 * k, -8.6 + 1.5 * k), t=.2 * (k % 2)) for k in range(4)]
    a.leaves('chest', [5, 54.6, -4], [7, 3.6, 8], 'moss', [0, 0, -14], .2); a.leaves('skirt', [-12, 8, 3], [7, 7, 6], 'moss', t=.1); a.leaves('skirt', [6, 5, -11], [7, 4.6, 5], 'moss', t=.3)
    # Arms: the scales in the left, the gavel in the right.
    a.bone('arm_{s}', 'chest', (10.6, 55, 0)); a.bone('arm_{s}_low', 'arm_{s}', (16, 43, -1)); a.body('arm_{s}', [(11, 54.6, -3.6, 9, 9), (11, 54.6, 3.6, 9, 9)], 'marble', t=.2); a.bar('arm_{s}', (11.6, 54, 0), (16, 43, -1), 7, 7.4, 'marble', .8); a.bar('arm_{s}_low', (16, 43, -1), (16.6, 36, -11), 6, 6.2, 'marble', .8, t=.1); a.bar('arm_{s}_low', (16.2, 41, -4), (16.4, 38.6, -7.4), 7.6, 7.8, 'gold'); a.box('arm_{s}_low', [13.4, 32.4, -16.4], [6.4, 6.6, 6.2], 'marble', t=.3); [a.box('arm_{s}_low', [13.2 + 2.3 * k, 31.8, -17.8], [2, 5, 3], 'marble', t=.5 - .2 * (k % 2)) for k in range(3)]
    a.bone('gavel', 'arm_r_low', (-16.6, 35, -14)); a.bar('gavel', (-16.6, 22, -9), (-16.6, 62, -24), 3, 3, 'dirt', t=.6); [a.bar('gavel', (-16.6, y, z), (-16.6, y + 2, z - .8), 4, 4, 'gold') for y, z in ((24, -9.8), (38, -15), (54, -21))]
    for x0, x1, w, m, t in ((-27.6, -5.6, 11, 'marble', 0), (-29.4, -26, 13, 'gold', .1), (-7.2, -3.8, 13, 'gold', .1), (-18.6, -14.6, 12.4, 'gold', .3)): [a.bar('gavel', (x0, 64, -25), (x1, 64, -25), w, w, m, 0, q, t=t + q * .004) for q in (20, 65)]
    a.bone('scales', 'arm_l_low', (16.6, 35, -15)); a.bar('scales', (16.6, 33, -15), (16.6, 50, -15), 2, 2, 'gold'); ring8(a, 'scales', 49.6, 2.6, 2, 'gold', (16.6, -15), t=.4); a.bone('beam', 'scales', (16.6, 48, -15)); a.bar('beam', (5.6, 48, -15), (27.6, 48, -15), 1.8, 1.8, 'gold', t=.2)
    for n, x in (('pan_a', 6), ('pan_b', 27.2)): a.bone(n, 'beam', (x, 48, -15)); [a.bar(n, (x, 48, -15), (x + 4 * S(g), 37, -15 + 4 * C(g)), .6, .6, 'gold') for g in (0, TAU / 3, 2 * TAU / 3)]; ring8(a, n, 35.6, 1.4, 5, 'gold', (x, -15)); ring8(a, n, 34.6, 1.2, 3, 'gold', (x, -15), t=-.3)
    ring8(a, 'pan_a', 37, 2.6, 2.4, 'eye', (6, -15), t=-.3); [a.box('pan_b', [x - 1.2, 36.8, z - 1.2], [2.4, 2.6, 2.4], 'dirt', [0, 20 * x, 0], t=.6) for x, z in ((26, -14), (28.6, -15.8), (27.4, -12.8))]
    a.bone('leg_{s}', 'body', (5, 28, 0)); a.bar('leg_{s}', (5, 28, 0), (5.6, 3, 0), 7, 7, 'shade', t=-.2); a.box('leg_{s}', [2, 0, -11], [7.2, 3.6, 14.6], 'marble', t=.2); [a.box('leg_{s}', [2.1 + 2.3 * k, 0, -12.6], [2.1, 2.6, 2.4], 'marble', t=.4) for k in range(3)]; [a.box('leg_{s}', [1.8, 2, z], [7.6, 2, 1.5], 'gold') for z in (-8, -3)]
    a.box('root', [-8, -.2, -3], [4, 1.2, 4], 'dirt', [0, 30, 0]); 
    A = {}
    def alive(l, n=1):
        v = TAU * n / l
        return {('chest', R): lambda t: (1.4 * S(v * t), 3 * S(v * t - .4), 0), ('head', R): lambda t: (2 * S(v * t - .6), 8 * S(v * t - .8), 2 * S(v * t)), ('arm_l', R): lambda t: (-34 + 3 * S(v * t), 0, 10), ('arm_r', R): lambda t: (-4 - 3 * S(v * t), 0, -5), ('scales', R): lambda t: (38 - 3 * S(v * t), 0, -10), ('beam', R): lambda t: (0, 0, 9 * S(v * t)), ('pan_a', R): lambda t: (0, 0, -9 * S(v * t)), ('pan_b', R): lambda t: (0, 0, -9 * S(v * t)), ('gavel', R): lambda t: (56, 0, 0), ('brow', P): lambda t: (0, .5 * S(v * t), 0), ('leg_{s}', R): lambda t: (0, 0, 0), ('body', P): lambda t: (0, 0, 0), ('body', R): lambda t: (0, 0, 0)}
    act = lambda l, ch: clip(l, False, merge(alive(l, max(1, round(l / 1.8))), ch), .05)
    A['idle'] = clip(3.6, True, alive(3.6), .1); v = TAU / 1.3
    A['walk'] = clip(1.3, True, merge(alive(1.3), {('leg_l', R): lambda t: (24 * S(v * t), 0, 0), ('leg_r', R): lambda t: (-24 * S(v * t), 0, 0), ('body', R): lambda t: (0, 8 * S(v * t), 5 * S(v * t)), ('body', P): lambda t: (0, 1.6 * abs(C(v * t)), 0), ('skirt', R): lambda t: (3 * S(v * t), 0, 0), ('beam', R): lambda t: (0, 0, 18 * S(v * t))}), .05)
    up = lambda t: hump(t, 0, .6, .8); dn = lambda t: hold(t, .66, .8, 1.1, 1.5)
    A['gavel'] = act(1.6, {('arm_r', R): lambda t: (-140 * up(t) - 48 * dn(t), 0, -5), ('arm_r_low', R): lambda t: (-24 * up(t) + 10 * dn(t), 0, 0), ('gavel', R): lambda t: (56 - 70 * up(t) + 34 * dn(t), 0, 0), ('chest', R): lambda t: (-14 * up(t) + 32 * dn(t), 16 * up(t) - 16 * dn(t), 0), ('head', R): lambda t: (8 * up(t) - 16 * dn(t), 0, 0)})
    a1 = lambda t: hold(t, .2, .8, .85, 1); a2 = lambda t: hump(t, .9, 1.02, 1.5); b1 = lambda t: hold(t, 1, 1.6, 1.65, 1.8); b2 = lambda t: hump(t, 1.7, 1.82, 2.25)
    A['scales'] = act(2.3, {('beam', R): lambda t: (0, 0, 24 * (a1(t) - b1(t))), ('pan_a', R): lambda t: (0, 0, -24 * (a1(t) - b1(t))), ('pan_b', R): lambda t: (0, 0, -24 * (a1(t) - b1(t))), ('arm_l', R): lambda t: (-34 - 60 * max(a1(t), b1(t)) + 20 * (a2(t) + b2(t)), 0, 10), ('scales', R): lambda t: (38 + 60 * max(a1(t), b1(t)) - 20 * (a2(t) + b2(t)), 0, -10), ('body', R): lambda t: (0, 0, -10 * a1(t) + 10 * b1(t) + 16 * a2(t) - 16 * b2(t)), ('leg_r', R): lambda t: (-50 * a1(t), 0, 0), ('leg_l', R): lambda t: (-50 * b1(t), 0, 0), ('chest', R): lambda t: (4 * a2(t) + 4 * b2(t), 24 * a1(t) - 24 * b1(t), 0)})
    fl = lambda t: hold(t, .5, .62, 1.2, 1.32)
    A['leap'] = act(2, {('body', P): lambda t: (0, -7 * hump(t, 0, .4, .55) - 8 * hump(t, 1.26, 1.38, 1.8), 0), ('leg_{s}', R): lambda t: (-44 * fl(t), 0, 0), ('arm_r', R): lambda t: (-150 * hold(t, .4, .7, 1.1, 1.34) - 40 * hold(t, 1.25, 1.36, 1.6, 1.95), 0, -5), ('arm_l', R): lambda t: (-34 - 50 * fl(t), 0, 10 + 30 * fl(t)), ('chest', R): lambda t: (-16 * hold(t, .4, .7, 1.1, 1.3) + 30 * hump(t, 1.24, 1.38, 1.9), 0, 0), ('gavel', R): lambda t: (56 + 20 * hold(t, 1.25, 1.36, 1.6, 1.95), 0, 0)})
    st = lambda t: hold(t, .2, .8, 12, 12.4); kn = lambda t: sum(hump(t, 2 + 2.6 * i, 2.4 + 2.6 * i, 2.62 + 2.6 * i) for i in range(4)); kd = lambda t: sum(hold(t, 2.44 + 2.6 * i, 2.54 + 2.6 * i, 2.7 + 2.6 * i, 3.1 + 2.6 * i) for i in range(4))
    A['trial'] = act(12.5, {('arm_l', R): lambda t: (-34 - 76 * st(t), 0, 10 + 10 * st(t)), ('scales', R): lambda t: (38 + 76 * st(t), 0, -10 - 10 * st(t)), ('beam', R): lambda t: (0, 0, 20 * S(t * 2.2) * st(t)), ('pan_a', R): lambda t: (0, 0, -20 * S(t * 2.2) * st(t)), ('pan_b', R): lambda t: (0, 0, -20 * S(t * 2.2) * st(t)), ('arm_r', R): lambda t: (-4 - 130 * kn(t) - 50 * kd(t), 0, -5), ('gavel', R): lambda t: (56 - 64 * kn(t) + 34 * kd(t), 0, 0), ('chest', R): lambda t: (-8 * kn(t) + 18 * kd(t) - 4 * st(t), 0, 0), ('head', R): lambda t: (-8 * st(t) + 10 * kd(t), 14 * S(t * .9) * st(t), 0)})
    A['arrive'] = clip(2, False, merge(alive(2), {('root', P): lambda t: (0, -90 * (1 - ease(t, 0, 1.2)), 0), ('head', R): lambda t: (30 * (1 - ease(t, 1.2, 1.7)), 0, 0), ('arm_{s}', R): lambda t: (0, 0, 0)}), .05)
    A['stunned'] = clip(2, True, merge(alive(2), {('body', P): lambda t: (0, -12, 0), ('leg_{s}', R): lambda t: (-70, 0, 12), ('skirt', Z): lambda t: (1.16, .68, 1.16), ('chest', R): lambda t: (26, 6 * S(math.pi * t), 4 * S(math.pi * t)), ('head', R): lambda t: (26, 16 * S(math.pi * t), 14 * S(math.pi * t)), ('arm_l', R): lambda t: (-20, 0, 24), ('scales', R): lambda t: (60, 0, 0), ('beam', R): lambda t: (0, 0, 34), ('pan_a', R): lambda t: (0, 0, -34 + 10 * S(TAU * t)), ('pan_b', R): lambda t: (0, 0, -34 - 10 * S(TAU * t)), ('gavel', R): lambda t: (70, 0, 0)}), .1)
    A['death'] = clip(3, False, merge(alive(3), {('head', P): lambda t: (0, -36 * ease(t, .6, 1.3), -16 * ease(t, .5, 1.3)), ('head', R): lambda t: (150 * ease(t, .5, 1.3), 30 * ease(t, .5, 1.3), 0), ('arm_l', P): lambda t: (10 * ease(t, .2, 1), -44 * ease(t, .2, 1) ** 2, 0), ('arm_r', P): lambda t: (-10 * ease(t, .4, 1.2), -44 * ease(t, .4, 1.2) ** 2, 0), ('chest', R): lambda t: (80 * ease(t, 1.1, 1.9), 0, 20 * ease(t, 1.1, 1.9)), ('chest', P): lambda t: (0, -24 * ease(t, 1.1, 1.9), -8 * ease(t, 1.1, 1.9)), ('root', Z): lambda t: [max(.02, 1 - ease(t, 2.4, 3))] * 3}), .05)
    return a, A

# ---------------------------------------------------------------- the Hot Air Buffoon: a balloon in motley, and the anchor it forgot about
MOTLEY = {'red': ('fur', ramp('3c0814 6c1020 a42030 d04440 ec7c60 fcb894')), 'teal': ('fur', ramp('06282c 0c4448 146c6c 2c9c94 60c8b8 a8ecd8')), 'cream': ('fur', ramp('8c7048 b89c6c dcc494 f4e4bc fff8e0')), 'gold': GOLD, 'rope': ('bark', ramp('3c2814 60441e 8c6830 b48c4c d8b478'))}
def anchor():
    a = Sculpt({'iron': ('plate', ramp('101418 1c242c 303c48 4c5c6c 70849a a4b8c8')), 'rust': ('plate', ramp('2c1008 501e0c 803414 b05424 d88048')), **{k: MOTLEY[k] for k in ('red', 'gold', 'rope')}}); a.bone('root'); a.bone('hook', 'root', (0, 2, 0))
    a.bar('hook', (0, 2, 0), (0, 22, 0), 3.6, 3.6, 'iron'); a.bar('hook', (-7, 18.6, 0), (7, 18.6, 0), 2.8, 2.8, 'iron', t=.2); [a.box('hook', [x - 1.9, 16.7, -1.9], [3.8, 3.8, 3.8], 'rust', both=x > 0) for x in (7, )]
    for m in (1, -1): a.horn('hook', [(0, 2.4, 0), (m * 5, 2.4, 0), (m * 9.4, 5, 0), (m * 11.6, 10, 0)], 4.2, 2.8, 'iron', t=.1); a.box('hook', [m * 10.6 - 3, 8.6, -1.4], [6, 4.4, 2.8], 'rust', [0, 0, m * 32], t=.2); a.horn('hook', [(m * 11, 11, 0), (m * 13, 15.4, 0)], 2.6, 1.2, 'iron', t=.6)
    for k in range(8): g, h = TAU * k / 8, TAU * (k + 1) / 8; a.bar('hook', (3.2 * S(g), 25 + 3.2 * C(g), 0), (3.2 * S(h), 25 + 3.2 * C(h), 0), 1.6, 1.6, 'iron', .2, t=.4)
    a.bar('hook', (0, 25, 0), (3, 31, 2), 2, 2, 'rope'); [a.lock('hook', (x, 20, -2.2), 3, 7, 'red', [0, 0, x * 8]) for x in (-1.6, 1.6)]; a.box('hook', [-1.2, 18.6, -3], [2.4, 2.4, 1.6], 'gold', [0, 0, 45]); a.box('root', [-6, 0, -4], [12, 1.6, 8], 'rust', [0, 20, 0], t=-.8)
    return a, {'idle': clip(1, True, {('hook', R): lambda t: (8 + 4 * S(TAU * t), 0, 9 * S(TAU * t + 1))}, .05)}
def buffoon():
    a = Sculpt({**BASE, **MOTLEY, 'wicker': ('bark', ramp('2c1a0c 4c3016 745024 a07438 c89c58 e8c88c')), 'dark': ('plate', ramp('100c10 1c161c 2c242c 443844')), 'white': ('fur', ramp('a8a098 d0c8c0 f0ece4 ffffff')), 'eye': ('glow', ramp('a06c08 f0b420 ffe880 fffbe0')), 'fire': FIRE, 'iron': IRON, 'sand': ('fur', ramp('6c5430 94784c bc9c68 dcc090 f4e0b8')), 'nose': ('plate', ramp('7c0c14 b81c24 e84440 ff8c78 ffd0c0'))})
    a.bone('root'); a.bone('body', 'root', (0, 12, 0)); a.bone('bag', 'body', (0, 30, 0)); a.bone('jaw', 'bag', (0, 48, -14)); a.bone('fire', 'body', (0, 24, 0)); a.bone('cap', 'bag', (0, 84, 0))
    # The basket, with a skirt of pennants.
    for k in range(4): a.box('body', [-9.4 - .4 * k, 2 + 3.2 * k, -9.4 - .4 * k], [18.8 + .8 * k, 3.3, 18.8 + .8 * k], 'wicker', t=.25 * (k % 2))
    a.box('body', [-11.4, 14.6, -11.4], [22.8, 2.4, 22.8], 'rope', t=.3); a.box('body', [-9, 15.4, -9], [18, 1.8, 18], 'dark'); a.box('body', [-8.4, 0, -8.4], [16.8, 2.2, 16.8], 'wicker', t=-.6)
    for z, f in ((-11.9, 1), (11.9, -1)): [a.lock('body', (x, 15, z), 4.6, 6.6, c, [0, 0, 0], t=.1) for x, c in ((-9, 'red'), (-4.5, 'teal'), (0, 'cream'), (4.5, 'teal'), (9, 'red'))]
    for k, c in enumerate(('teal', 'red', 'cream', 'red', 'teal')): a.box('body', [11.8, 8.8, -11 + 4.4 * k], [.5, 6.2, 4.4], c, both=True)
    [a.box('body', [x - 2.3, 4, z - 2.3], [4.6, 7.4, 4.6], 'sand', [0, 0, 6], (x, 12, z), both=True, t=.2 * (z > 0)) for x, z in ((13.8, -6), (13.8, 6))]; [a.box('body', [x - 1, 11, z - 1], [2, 4.4, 2], 'rope', both=True) for x, z in ((13.6, -6), (13.6, 6))]
    # The burner, and the ropes up.
    a.box('body', [-4, 17, -4], [8, 4, 8], 'iron', t=.3); ring8(a, 'body', 21, 2, 3, 'gold'); flame(a, 'fire', (0, 22.6, 0), 1.2)
    [a.bar('body', (x, 16, z), (x * .84, 33, z * .84), 1.3, 1.3, 'rope', both=True) for x, z in ((10, -10), (10, 10))]
    # The bag: twelve gores in red, teal and cream, widest over the middle.
    P_ = [(29, 9.6), (34, 13.6), (40, 17.6), (47, 20.8), (54, 22.4), (61, 22.4), (68, 20.4), (74, 16.6), (79.4, 11), (83, 5)]; cs = ('red', 'cream', 'teal', 'cream')
    for k in range(12):
        g = TAU * (k + .5) / 12; w = 2 * math.tan(math.pi / 12)
        for (y0, r0), (y1, r1) in zip(P_, P_[1:]): a.bar('bag', (r0 * S(g), y0, -r0 * C(g)), (r1 * S(g), y1, -r1 * C(g)), (r0 + r1) / 2 * w + 1, 3.2, cs[k % 4], .8, 0, t=.2 * ((k // 2) % 2)) if False else a.box('bag', [-(r0 + r1) / 2 * w / 2 - .5, y0 - .5, -max(r0, r1)], [(r0 + r1) / 2 * w + 1, y1 - y0 + 1, max(5, abs(r1 - r0) + 3)], cs[k % 4], [0, -math.degrees(g), 0], (0, y0, 0), t=.012 * (y0 - 50))
    ring8(a, 'bag', 28.2, 2.4, 9, 'gold'); [a.box('bag', [(22.9 * S(TAU * k / 12)) - 1.6, 56, -22.9 * C(TAU * k / 12) - 1.6], [3.2, 3.2, 3.2], 'gold', [0, -30 * k, 45]) for k in range(12) if k not in (0,)]
    # His face takes up the front: eyes like lamps, a red nose, and far too much smile.
    for m in (1, -1):
        a.box('bag', [m * 8.4 - 5, 57, -23.8], [10, 9.6, 3], 'white', [0, -m * 20, 0]); a.box('bag', [m * 8.2 - 2.6, 58, -24.8], [5.2, 6.4, 2], 'eye', [0, -m * 20, 0]); a.box('bag', [m * 8 - 1.2, 58.6, -25.4], [2.4, 4, 1.4], 'dark', [0, -m * 20, 0]); a.box('bag', [m * 8.4 - 1.4, 52, -24.4], [2.8, 5.4, 2], 'teal', [0, -m * 20, 45], t=.4)
        a.horn('bag', [(m * 2, 49.4, -24), (m * 7, 48.6, -23.4), (m * 11.4, 51, -21.4), (m * 13.4, 54.6, -19.4)], 3, 2.2, 'nose', t=-.3)
    a.bone('brow_{s}', 'bag', (8, 67, -22)); a.box('brow_{s}', [3, 67, -24.6], [10.4, 2.6, 3], 'dark', [0, -20, 14], t=.6); ring8(a, 'bag', 53, 5.8, 3.4, 'nose', (0, -26), t=.1); a.box('bag', [-1.8, 57, -29.4], [1.8, 1.6, 1], 'white')
    a.box('bag', [-9.6, 45.2, -22.6], [19.2, 4.4, 3], 'dark', [6, 0, 0]); [a.box('bag', [x - 1.6, 46.2, -23.8], [3.1, 3, 1.8], 'white', t=.2 * (k % 2)) for k, x in enumerate((-6.6, -3.3, 0, 3.3, 6.6))]; a.box('jaw', [-9, 41, -22.4], [18, 4.2, 5.4], 'cream', t=.2); [a.box('jaw', [x - 1.6, 44.4, -22.9], [3.1, 2.6, 1.8], 'white', t=.1 * (k % 2)) for k, x in enumerate((-5, -1.7, 1.7, 5))]
    # A cap with three horns, each with a bell, and a ruff where a neck would be.
    for k in range(14): g = TAU * k / 14; a.lock('bag', (10.6 * S(g), 34, -10.6 * C(g)), 6.4, 6, ('red', 'cream', 'teal')[k % 3], [44 * C(g), -math.degrees(g), 0], t=.2 * (k % 2)); a.box('bag', [13.8 * S(g) - 1, 27.6, -13.8 * C(g) - 1], [2, 2, 2], 'gold', [0, 45, 0])
    ring8(a, 'cap', 80, 3.4, 12.6, 'gold'); ring8(a, 'cap', 82.6, 4.6, 10.4, 'teal', t=.1)
    for n, c, pts in (('horn_l', 'red', [(6, 84, 0), (13, 92, 0), (21, 93, -1), (27, 87, -2), (29, 79, -3)]), ('horn_r', 'teal', [(-6, 84, 0), (-13, 92, 0), (-21, 93, -1), (-27, 87, -2), (-29, 79, -3)]), ('horn_b', 'cream', [(0, 84, 3), (0, 94, 8), (0, 97, 16), (0, 92, 23), (0, 84, 27)])):
        a.bone(n, 'cap', pts[0]); a.horn(n, pts, 10, 4, c); x, y, z = pts[-1]; ring8(a, n, y - 5.4, 4.6, 2.7, 'gold', (x, z), t=.2); a.box(n, [x - 2.9, y - 4, z - .5], [5.8, .9, 1], 'dark', t=.4)
    # Two small cloth arms with very large gloves, and feet under the basket.
    a.bone('arm_{s}', 'bag', (16, 42, -6)); a.bone('arm_{s}_low', 'arm_{s}', (26, 34, -10)); a.bar('arm_{s}', (16, 42, -6), (26, 34, -10), 6, 6, 'red', 1); a.bar('arm_{s}_low', (26, 34, -10), (27, 31, -19), 6, 6, 'teal', 1); a.bar('arm_{s}_low', (26.8, 32, -16), (27, 31, -19), 9, 9, 'gold', 0, 45); a.box('arm_{s}_low', [22.4, 26.4, -28], [9.6, 9, 9], 'white', t=.1); [a.box('arm_{s}_low', [22.4 + 3.3 * k, 26, -32], [3, 8, 4.6], 'white', t=.3 - .1 * k) for k in range(3)]; a.box('arm_{s}_low', [20, 31, -27], [3.6, 6, 4], 'white', [0, 0, 20], t=.2)
    a.bone('leg_{s}', 'body', (5, 2, 0)); a.box('leg_{s}', [2, 0, -12.4], [7, 4, 15], 'red', t=.2); a.horn('leg_{s}', [(5.5, 2.4, -11.6), (5.5, 4, -16), (5.5, 8, -17.4)], 4.6, 2.4, 'red', t=.3); a.box('leg_{s}', [4, 7.4, -19], [3, 3, 3], 'gold', [45, 0, 0])
    A = {}
    def alive(l, n=1):
        v = TAU * n / l; f = TAU * round(l / .45) / l
        return {('body', P): lambda t: (0, 2 + 1.6 * S(v * t), 0), ('body', R): lambda t: (2 * S(v * t + 1), 0, 3 * S(v * t)), ('bag', R): lambda t: (2 * S(v * t - .6), 0, 4 * S(v * t - .6)), ('bag', Z): lambda t: (1 + .02 * S(v * t), 1 + .025 * C(v * t), 1 + .02 * S(v * t)), ('cap', R): lambda t: (0, 0, 4 * S(v * t - 1)), ('horn_l', R): lambda t: (0, 0, 9 * S(v * t - 1.3)), ('horn_r', R): lambda t: (0, 0, 9 * S(v * t - 1.3)), ('horn_b', R): lambda t: (9 * S(v * t - 1.3), 0, 0), ('fire', Z): lambda t: (1 + .1 * S(f * t), 1 + .2 * C(f * t), 1 + .1 * S(f * t)), ('arm_l', R): lambda t: (5 * S(v * t), 0, 8 + 7 * S(v * t)), ('arm_r', R): lambda t: (-5 * S(v * t), 0, -8 - 7 * S(v * t)), ('jaw', P): lambda t: (0, -1 - 1 * S(v * t), 0), ('leg_{s}', R): lambda t: (0, 0, 0), ('brow_{s}', P): lambda t: (0, .8 * S(v * t), 0)}
    act = lambda l, ch: clip(l, False, merge(alive(l, max(1, round(l / 1.5))), ch), .05)
    A['idle'] = clip(3, True, alive(3), .1); v = TAU / .9
    A['walk'] = clip(.9, True, merge(alive(.9), {('body', P): lambda t: (0, 8 * abs(S(v * t / 2)), 0), ('body', Z): lambda t: (1 + .08 * (abs(C(v * t / 2)) > .9), 1, 1 + .08 * (abs(C(v * t / 2)) > .9)), ('leg_{s}', R): lambda t: (24 * S(v * t), 0, 0), ('bag', R): lambda t: (10 + 6 * S(v * t), 0, 0)}), .05)
    up = lambda t: hump(t, 0, .6, .85); dn = lambda t: hold(t, .74, .9, 1.1, 1.6)
    A['bump'] = act(1.7, {('bag', R): lambda t: (-34 * up(t) + 62 * dn(t), 0, 0), ('bag', Z): lambda t: (1 + .16 * up(t) + .22 * hump(t, .84, .94, 1.3), 1 - .1 * up(t) - .24 * hump(t, .84, .94, 1.3), 1 + .16 * up(t)), ('arm_{s}', R): lambda t: (-60 * up(t) - 40 * dn(t), 0, 40 * up(t)), ('jaw', P): lambda t: (0, -4 * dn(t), 0), ('cap', R): lambda t: (-20 * up(t) + 24 * dn(t), 0, 0)})
    fb = lambda t: hold(t, .5, .9, 2.25, 2.55)
    A['burn'] = act(2.6, {('bag', R): lambda t: (-40 * fb(t), 0, 0), ('body', R): lambda t: (26 * fb(t), (62 - 124 * ease(t, .9, 2.3)) * fb(t), 0), ('fire', R): lambda t: (74 * fb(t), 0, 0), ('fire', Z): lambda t: (1 + .8 * fb(t), 1 + 2 * fb(t) + .2 * S(t * 40), 1 + .8 * fb(t)), ('arm_{s}', R): lambda t: (-70 * fb(t), 0, 20), ('jaw', P): lambda t: (0, -3 * fb(t), 0)})
    th = lambda t: sum(hump(t, .1 + .3 * i, .36 + .3 * i, .6 + .3 * i) for i in range(5)); ha = lambda t: max(0, S(t * 14))
    A['bags'] = act(2.2, {('arm_l', R): lambda t: (-150 * th(t), 0, 10), ('arm_r', R): lambda t: (-150 * sum(hump(t, .25 + .3 * i, .5 + .3 * i, .75 + .3 * i) for i in range(4)), 0, -10), ('bag', R): lambda t: (8 * th(t), 8 * S(t * 5), 0), ('jaw', P): lambda t: (0, -3 * ha(t), 0)})
    fl = lambda t: hold(t, .1, .8, 14, 14.4)
    A['aloft'] = act(14.5, {('fire', Z): lambda t: (1 + .7 * fl(t), 1 + 1.4 * fl(t) + .3 * S(t * 30), 1 + .7 * fl(t)), ('bag', Z): lambda t: (1 + .1 * fl(t), 1 + .08 * fl(t) + .02 * S(t * 3), 1 + .1 * fl(t)), ('leg_{s}', R): lambda t: (30 * S(t * 7) * fl(t), 0, 0), ('bag', R): lambda t: (26 * fl(t) + 5 * S(t * 2), 0, 10 * S(t * 1.7) * fl(t)), ('arm_l', R): lambda t: (-50 * fl(t) + 30 * S(t * 6), 0, 50 * fl(t)), ('arm_r', R): lambda t: (-50 * fl(t) - 30 * S(t * 6), 0, -50 * fl(t)), ('jaw', P): lambda t: (0, -4 * ha(t) * fl(t), 0), ('body', R): lambda t: (0, 0, 7 * S(t * 1.7 + 1) * fl(t))})
    A['arrive'] = clip(2, False, merge(alive(2), {('root', P): lambda t: (0, 150 * (1 - ease(t, 0, 1.5)), 0), ('body', R): lambda t: (0, 0, 16 * S(t * 5) * (1 - ease(t, 1, 1.8))), ('bag', Z): lambda t: (1 + .24 * hump(t, 1.4, 1.55, 1.9), 1 - .24 * hump(t, 1.4, 1.55, 1.9), 1 + .24 * hump(t, 1.4, 1.55, 1.9))}), .05)
    A['stunned'] = clip(2, True, merge(alive(2), {('bag', Z): lambda t: (1.14 + .03 * S(math.pi * t), .62, 1.14), ('bag', R): lambda t: (30, 0, 16 + 5 * S(math.pi * t)), ('body', R): lambda t: (0, 0, -7), ('body', P): lambda t: (0, 0, 0), ('fire', Z): lambda t: (.5, .4, .5), ('arm_{s}', R): lambda t: (30, 0, -26), ('cap', R): lambda t: (30, 0, 16 * S(math.pi * t)), ('jaw', P): lambda t: (0, -4, 0), ('brow_{s}', P): lambda t: (0, -3, 0)}), .1)
    A['death'] = clip(3, False, merge(alive(3, 3), {('root', R): lambda t: (0, 1080 * ease(t, 0, 2.6), 0), ('bag', R): lambda t: (30 * S(t * 13) * (1 - ease(t, 2, 2.6)), 0, 30 * C(t * 11) * (1 - ease(t, 2, 2.6))), ('bag', Z): lambda t: (1 - .8 * ease(t, .3, 2.6), 1 - .7 * ease(t, .3, 2.6), 1 - .8 * ease(t, .3, 2.6)), ('root', P): lambda t: (18 * S(t * 7) * ease(t, 0, .6), 60 * hump(t, 0, 1.2, 2.6), 18 * C(t * 5) * ease(t, 0, .6)), ('root', Z): lambda t: [max(.02, 1 - ease(t, 2.5, 3))] * 3}), .05)
    return a, A

# ---------------------------------------------------------------- the Pyramid Schemer: four tiers, one tie, and his recruits
STONES = ('horn', ramp('6c4c28 946c3c b88c54 d4ac70 ecca90 f8e4b4 fff6d8')); SUIT = ('fur', ramp('0c1024 161c3c 242c58 384478 54649c 8090c0')); CASHRED = ('fur', ramp('4c0810 7c141c b02830 dc4c48 f48870'))
def courses(a, bone, y, h, w, d, mat, n, t=0., seed=0):
    """One tier: a core, and a course of blocks round it that do not quite line up."""
    a.box(bone, [-w / 2 + .6, y, -d / 2 + .6], [w - 1.2, h, d - 1.2], mat, t=t - .5); l = w / n
    for r in range(2):
        for k in range(n + r):
            o = -w / 2 + (k - r * .5) * l; x0, x1 = max(-w / 2, o), min(w / 2, o + l)
            if x1 - x0 < 1: continue
            j = .28 * abs(S(k * 2.3 + r * 1.7 + seed)); q = .3 * S(k * 1.9 + r * 2.1 + seed)
            for m in (-1, 1): a.box(bone, [x0 + .12, y + r * h / 2 + .1, m * (d / 2 - .7) - .9 - j / 2], [x1 - x0 - .24, h / 2 - .2, 1.8 + j], mat, t=t + q); a.box(bone, [m * (w / 2 - .7) - .9 - j / 2, y + r * h / 2 + .1, x0 * d / w + .12], [1.8 + j, h / 2 - .2, (x1 - x0) * d / w - .24], mat, t=t - q)
def recruit(n):
    """A small pyramid with n steps and the same smile."""
    a = Sculpt({'stone': STONES, 'gold': GOLD, 'dark': ('plate', ramp('140c08 2c1c10 48301c')), 'tie': CASHRED, 'white': ('fur', ramp('c8b89c ece0c8 fffaf0'))}); a.bone('root'); a.bone('all', 'root', (0, 0, 0)); w = 11 + 4.6 * n
    for k in range(n): courses(a, 'all', 6 * k, 6, w - 5 * k, w - 5 * k, 'stone', 3 if n - k > 1 else 2, .15 * k, k)
    for k, (r, h) in enumerate(((3.4, 2.6), (2.1, 2.4), (.9, 2))): a.box('all', [-r, 6 * n + 2.4 * k, -r], [2 * r, h, 2 * r], 'gold', t=.3 * k)
    y = 6 * (n - 1); z = -(w - 5 * (n - 1)) / 2 - .6; a.box('all', [1.1, y + 2.6, z - .3], [1.7, 2, .9], 'dark', both=True); a.box('all', [-2.4, y + .8, z - .3], [4.8, 1, .9], 'white')
    if n > 1: a.box('all', [-.9, y - 4.4, z - 2.9], [1.8, 4.6, .9], 'tie'); a.box('all', [-1.3, y - .9, z - 3.1], [2.6, 1.5, 1.2], 'tie', t=.5)
    return a, {'idle': clip(1, True, {('all', Z): lambda t: (1 + .02 * n * S(TAU * t), 1 - .03 * n * S(TAU * t), 1 + .02 * n * S(TAU * t)), ('all', R): lambda t: (0, 0, 1.2 * n * S(TAU * t))}, .1)}
def schemer():
    a = Sculpt({**BASE, 'stone': STONES, 'suit': SUIT, 'stripe': ('fur', ramp('6878a8 98a8d0 c8d4ec')), 'gold': GOLD, 'shirt': ('fur', ramp('a89c88 d0c8b4 ece6d8 fffaf0')), 'tie': CASHRED, 'dark': ('plate', ramp('0c0a10 1c1820 302a38 544c60')), 'glint': ('glow', ramp('78b0d8 b8e0f4 ffffff')), 'case': ('plate', ramp('28120a 4c2414 78401f a0602f c88850 e8b47c')), 'glow': ('glow', ramp('d89018 ffcc40 fff0a0 ffffff')), 'teeth': ('horn', ramp('b8b0a0 e4dccc fffcf4'))})
    a.bone('root'); a.bone('t0', 'root', (0, 9, 0)); a.bone('t1', 't0', (0, 23, 0)); a.bone('t2', 't1', (0, 36, 0)); a.bone('t3', 't2', (0, 48, 0)); a.bone('cap', 't3', (0, 60, 0)); a.bone('jaw', 't2', (0, 39, -11))
    # Two tiers of pinstripe, cut by a tailor who was told not to ask.
    for b, y, h, w, n in (('t0', 9, 14, 41, 9), ('t1', 23, 13, 33, 7)):
        a.box(b, [-w / 2, y, -w / 2], [w, h, w], 'suit'); a.box(b, [-w / 2 - .5, y, -w / 2 - .5], [w + 1, 1.8, w + 1], 'suit', t=-.8); a.box(b, [-w / 2 - .5, y + h - 1.7, -w / 2 - .5], [w + 1, 1.7, w + 1], 'suit', t=.7)
        for k in range(n):
            x = -w / 2 + w * (k + .5) / n
            for m in (-1, 1):
                if abs(x) > 5 or m > 0: a.box(b, [x - .35, y + 1.6, m * w / 2 - .5], [.7, h - 3, 1], 'stripe', t=-.5)
                a.box(b, [m * w / 2 - .5, y + 1.6, x - .35], [1, h - 3, .7], 'stripe', t=-.5)
    a.box('t1', [-5.4, 23, -17.3], [10.8, 13, 1.4], 'shirt'); [a.box('t1', [3.4, 22.4, -18.4], [4.6, 14.4, 2], 'suit', [0, 0, -15], (5, 23, -17), both=True, t=.5), a.box('t1', [7, 30.6, -18.2], [4, 3.4, 1.8], 'suit', [0, 0, -40], both=True, t=.9)]
    a.box('t1', [-2.4, 32.4, -19.2], [4.8, 3.8, 2.6], 'tie', t=.5); a.bone('tie', 't1', (0, 33, -18.4)); [a.box('tie', [-w / 2, 33 - 5 * (k + 1), -19 - .3 * k], [w, 5.2, 1.2], 'tie', t=.25 * (k % 2)) for k, w in enumerate((3.2, 4, 4.8, 5.6))]; a.box('tie', [-2.4, 11, -20.2], [4.8, 3, 1.2], 'tie', [0, 0, 45], (0, 13, -19)); a.box('tie', [-3.4, 24, -20.6], [6.8, 1.3, 1.2], 'gold')
    a.box('t0', [-.6, 9, -21.3], [1.2, 14, 1], 'suit', t=-1.4); [a.box('t0', [-1.2 + 3.4, y, -22], [2.4, 2.4, 1.6], 'gold', t=.2) for y in (12, 17)]; a.box('t0', [9, 16, -21.6], [8, 1.5, 1.5], 'suit', both=True, t=.9); a.lock('t1', (11.4, 33.4, -17.3), 5, 5, 'tie', [-8, 0, 160], t=.4); a.lock('t1', (13.2, 33, -17.3), 4, 4.4, 'tie', [-8, 0, 190], t=.1)
    # His face: two tiers of sandstone, dark glasses, and a smile with one gold tooth.
    courses(a, 't2', 36, 12, 25, 25, 'stone', 4, 0, 1); courses(a, 't3', 48, 11, 17.4, 17.4, 'stone', 3, .25, 2)
    a.box('t2', [-8.4, 38.6, -13.5], [16.8, 6.6, 1.6], 'dark'); [a.box('t2', [-8 + 2.3 * k, 42.2, -14.1], [2.1, 2.8, 1.5], 'gold' if k == 5 else 'teeth', t=.2 * (k % 2)) for k in range(7)]; a.box('jaw', [-9.4, 36.2, -14.6], [18.8, 3.2, 3.6], 'stone', t=.5); [a.box('jaw', [-7.8 + 2.3 * k, 38.6, -14], [2, 2, 1.4], 'teeth', t=-.2 * (k % 2)) for k in range(7)]; [a.box('t2', [8, 43.6, -14.3], [3.6, 2, 2.2], 'stone', [0, 0, 32], both=True, t=.8)]
    a.box('t3', [-2, 47, -12.6], [4, 7, 4.6], 'stone', [-8, 0, 0], t=.6); a.box('t3', [1.2, 52, -10.8], [7.6, 4.6, 2.2], 'dark', [0, 0, 4], both=True, t=.3); a.box('t3', [-1.6, 54.4, -10.8], [3.2, 1.2, 1.6], 'dark'); a.box('t3', [8.3, 54.2, -10], [1.2, 1.4, 11], 'dark', both=True); [a.box('t3', [x, 52.9, -11.2], [1.1, 3, .8], 'glint', [0, 0, -28]) for x in (-6.4, 3)]; a.box('t3', [-7.8, 52.9, -11.2], [.7, 2, .8], 'glint', [0, 0, -28])
    a.bone('brow_{s}', 't3', (5, 58, -9)); a.box('brow_{s}', [1.6, 57.2, -10.6], [6.8, 1.7, 2.4], 'case', [0, 0, 8], both=True, t=-.5)
    # The capstone is solid gold, never quite touches him, and is worn like a hat.
    for k, r in enumerate((8.2, 6.5, 4.8, 3.1, 1.4)): a.box('cap', [-r, 61 + 3.1 * k, -r], [2 * r, 3.2, 2 * r], 'gold', t=.22 * k - .2)
    a.box('cap', [-8.8, 60.4, -8.8], [17.6, 1.2, 17.6], 'gold', t=.7); a.box('cap', [-1.8, 64, -7.6], [3.6, 3.6, 1.4], 'glow', [0, 0, 45]); a.box('cap', [-1, 75.8, -1], [2, 2.4, 2], 'glow', [0, 45, 0])
    # Arms in sleeves, cuffs, rings, and a case nobody has seen him open.
    a.bone('arm_{s}', 't1', (16, 33, 0)); a.bone('arm_{s}_low', 'arm_{s}', (23, 22, -2)); a.round(a.bar, 'arm_{s}', (16, 32, 0), (23, 22, -2), 9, 9.4, 'suit', 1); a.round(a.bar, 'arm_{s}_low', (23, 22, -2), (23.4, 14, -9), 7.6, 8, 'suit', 1, t=.2); a.bar('arm_{s}_low', (23.3, 15, -8), (23.5, 12.6, -10.2), 8.4, 8.8, 'shirt'); a.box('arm_{s}_low', [26.4, 13, -10.6], [1.6, 2, 2], 'gold')
    a.box('arm_{s}_low', [19.6, 6.8, -15], [8, 6.6, 7.6], 'stone', [20, 0, 0], t=.3); [a.box('arm_{s}_low', [19.5 + 2.1 * k, 4, -16], [1.9, 5, 3.4], 'stone', [16, 0, 0], t=.5 - .25 * (k % 2)) for k in range(4)]; a.box('arm_{s}_low', [21.4, 6, -16.5], [2.3, 1.4, 4], 'gold', [16, 0, 0]); a.box('arm_{s}_low', [18, 8, -14.6], [2.4, 5, 3], 'stone', [0, 0, 20], t=.6)
    a.bone('case', 'arm_r_low', (-23.4, 6, -12)); a.box('case', [-27.4, -9, -23], [8, 14, 22], 'case'); [a.box('case', [-27.9, y, -23.5], [9, 1.3, 23], 'case', t=-.8) for y in (-9.2, 3.9)]; [a.box('case', [-28, y, z], [9.2, 3, 3], 'gold') for y in (-9.4, 2.4) for z in (-23.8, -3.2)]; a.box('case', [-28.2, -3, -14], [1.2, 3, 4], 'gold', t=.4); [a.box('case', [-24.4, 5, z], [2, 2.6, 1.6], 'gold') for z in (-17, -8)]; a.box('case', [-24.4, 6.8, -17], [2, 1.5, 10.6], 'dark'); [a.box('case', [-25 + 1.1 * k, -6 + 3 * k, .4 - 2 * (k % 2)], [3, 4, 3], 'shirt', [0, 20 * k, 20 * k], t=.3) for k in range(2)]
    a.bone('leg_{s}', 't0', (9, 10, 0)); a.bar('leg_{s}', (9, 11, 0), (9, 3, 0), 10, 10.6, 'suit', t=-.5); a.box('leg_{s}', [4, 0, -11], [10, 4, 16], 'dark', t=.4); a.box('leg_{s}', [4.4, 3, -5], [9.2, 2, 9.4], 'dark', t=.9); a.box('leg_{s}', [5, 1.4, -12], [8, 2.2, 2], 'dark', t=1.1)
    A = {}
    def alive(l, n=1):
        v = TAU * n / l
        return {('t0', P): lambda t: (0, .5 * S(v * t), 0), ('t1', R): lambda t: (0, 3 * S(v * t), 0), ('t2', R): lambda t: (1.5 * S(v * t), 5 * S(v * t - .5), 0), ('t3', R): lambda t: (1.5 * S(v * t - .4), 5 * S(v * t - 1), 0), ('cap', P): lambda t: (0, 1.4 + 1.2 * S(v * t - .8), 0), ('cap', R): lambda t: (0, 10 * S(v * t), 7), ('tie', R): lambda t: (-3 - 3 * S(v * t), 0, 2 * S(v * t - .3)), ('arm_l', R): lambda t: (-20 + 6 * S(v * t), 0, 6), ('arm_r', R): lambda t: (6 + 2 * S(v * t), 0, -4), ('arm_r_low', R): lambda t: (-46, 0, 0), ('case', R): lambda t: (40 - 3 * S(v * t), 0, 2 * S(v * t)), ('jaw', P): lambda t: (0, -.5 - .5 * S(v * t), 0), ('leg_{s}', R): lambda t: (0, 0, 0), ('brow_{s}', P): lambda t: (0, .5 * S(v * t), 0)}
    act = lambda l, ch: clip(l, False, merge(alive(l, max(1, round(l / 1.7))), ch), .05)
    A['idle'] = clip(3.2, True, merge(alive(3.2), {('brow_l', P): lambda t: (0, 2.4 * hump(t, 1, 1.15, 1.9), 0), ('arm_l', R): lambda t: (-20 - 70 * hold(t, .8, 1.2, 2, 2.5), 0, 6 + 14 * hold(t, .8, 1.2, 2, 2.5)), ('jaw', P): lambda t: (0, -.6 - 1.4 * abs(S(9 * t)) * hold(t, .8, 1, 2, 2.3), 0)}), .05); v = TAU / .9
    A['walk'] = clip(.9, True, merge(alive(.9), {('leg_l', R): lambda t: (34 * S(v * t), 0, 0), ('leg_r', R): lambda t: (-34 * S(v * t), 0, 0), ('t0', R): lambda t: (0, 0, 6 * S(v * t)), ('t0', P): lambda t: (0, 2.2 * abs(C(v * t)), 0), ('t2', R): lambda t: (0, 0, -5 * S(v * t - .5)), ('t3', R): lambda t: (0, 0, -6 * S(v * t - 1)), ('arm_l', R): lambda t: (-26 * S(v * t), 0, 8), ('case', R): lambda t: (40 + 16 * S(v * t), 0, 0)}), .05)
    fl = lambda t: hold(t, .5, .62, 1.3, 1.4); ld = lambda t: hump(t, 1.38, 1.48, 2)
    A['stomp'] = act(2.2, {('t0', P): lambda t: (0, -5 * hump(t, 0, .42, .56) - 6 * ld(t), 0), ('t1', P): lambda t: (0, -3 * hump(t, 0, .42, .56) + 5 * fl(t) - 4 * ld(t), 0), ('t2', P): lambda t: (0, -2 * hump(t, 0, .42, .56) + 5 * fl(t) - 4 * ld(t), 0), ('t3', P): lambda t: (0, 5 * fl(t) - 3 * ld(t), 0), ('cap', P): lambda t: (0, 1.4 + 9 * fl(t) + 12 * hump(t, 1.4, 1.65, 2.1), 0), ('leg_{s}', R): lambda t: (-40 * fl(t), 0, 14 * fl(t)), ('arm_{s}', R): lambda t: (-40 * fl(t), 0, 70 * fl(t) + 20 * ld(t))})
    sp = lambda t: ease(t, .6, 1.3) + ease(t, 1.8, 2.5); wd = lambda t: hump(t, 0, .5, .7) + hump(t, 1.3, 1.7, 1.9)
    A['spin'] = act(2.8, {('t0', R): lambda t: (0, 20 * wd(t) - 720 * sp(t), 0), ('t1', R): lambda t: (0, -50 * wd(t) + 1440 * sp(t), 0), ('t2', R): lambda t: (0, 30 * wd(t) - 1440 * sp(t), 0), ('t3', R): lambda t: (0, -30 * wd(t) + 1440 * sp(t), 0), ('cap', R): lambda t: (0, 720 * sp(t), 7), ('arm_{s}', R): lambda t: (0, 0, 10 + 62 * (hold(t, .55, .75, 1.2, 1.4) + hold(t, 1.75, 1.95, 2.4, 2.6))), ('arm_r_low', R): lambda t: (-46, 0, 0)})
    to = lambda t: sum(hump(t, .2 + .3 * i, .4 + .3 * i, .62 + .3 * i) for i in range(5))
    A['coins'] = act(2.2, {('arm_l', R): lambda t: (-20 - 125 * to(t), 0, 6 + 16 * to(t)), ('t1', R): lambda t: (0, 16 * to(t), 0), ('t2', R): lambda t: (-8 * to(t), 10 * to(t), 0), ('jaw', P): lambda t: (0, -.5 - 2.4 * to(t), 0)})
    up = lambda t: hold(t, .2, .8, 15.9, 16.4); tk = lambda t: abs(S(7 * t)) * up(t)
    A['pitch'] = act(17, {('arm_l', R): lambda t: (-20 - (95 + 22 * S(2.4 * t)) * up(t), 0, 6 + (26 + 20 * S(1.7 * t)) * up(t)), ('arm_r', R): lambda t: (6 - (70 + 12 * S(1.9 * t)) * up(t), 0, -4 - 24 * up(t)), ('case', R): lambda t: (40 + 66 * up(t), 0, 6 * S(2 * t) * up(t)), ('jaw', P): lambda t: (0, -.5 - 2.6 * tk(t), 0), ('t2', R): lambda t: (-4 * up(t) + 3 * tk(t), 16 * S(1.1 * t) * up(t), 0), ('t3', R): lambda t: (-4 * up(t), 12 * S(1.1 * t - .4) * up(t), 0), ('cap', P): lambda t: (0, 1.4 + 6 * up(t) + 2 * S(3 * t) * up(t), 0), ('cap', R): lambda t: (0, 130 * t * (1 - ease(t, 15.5, 16.5)), 7 * (1 - up(t))), ('brow_{s}', P): lambda t: (0, 2 * abs(S(1.9 * t)) * up(t), 0)})
    A['arrive'] = clip(2, False, merge(alive(2), {('root', P): lambda t: (0, -78 * (1 - ease(t, 0, 1)), 0), ('t2', P): lambda t: (0, 16 * hump(t, .7, 1.05, 1.4), 0), ('t3', P): lambda t: (0, 20 * hump(t, .7, 1.1, 1.5), 0), ('cap', P): lambda t: (0, 1.4 + 40 * hump(t, .7, 1.15, 1.7), 0), ('t1', R): lambda t: (0, 180 * (1 - ease(t, .4, 1.4)), 0)}), .05)
    A['stunned'] = clip(2, True, {('t0', P): lambda t: (0, -6, 0), ('leg_{s}', R): lambda t: (-70, 0, 16), ('t1', P): lambda t: (7, 0, 0), ('t1', R): lambda t: (0, 24, 4 * S(math.pi * t)), ('t2', P): lambda t: (-9, 0, -2), ('t2', R): lambda t: (6, -32, 5 * S(math.pi * t)), ('t3', P): lambda t: (8, 0, -3), ('t3', R): lambda t: (10, 30, 8 * S(math.pi * t)), ('cap', P): lambda t: (10, -4 + S(TAU * t), -4), ('cap', R): lambda t: (16, 0, -34 + 5 * S(TAU * t)), ('arm_l', R): lambda t: (10, 0, 30 + 5 * S(math.pi * t)), ('arm_r', R): lambda t: (-30, 0, -34), ('arm_r_low', R): lambda t: (-50, 0, 0), ('case', R): lambda t: (60, 0, 20), ('jaw', P): lambda t: (0, -3.4, 0), ('tie', R): lambda t: (0, 0, 24), ('brow_{s}', P): lambda t: (0, 2, 0)}, .1)
    A['death'] = clip(3, False, merge(alive(3, 2), {('t3', P): lambda t: (34 * ease(t, .2, .9), -44 * ease(t, .3, 1) ** 2, -8 * ease(t, .2, .9)), ('t3', R): lambda t: (40 * ease(t, .2, 1), 90 * ease(t, .2, 1), 0), ('t2', P): lambda t: (-34 * ease(t, .6, 1.3), -26 * ease(t, .7, 1.4) ** 2, 0), ('t2', R): lambda t: (0, -80 * ease(t, .6, 1.4), 30 * ease(t, .6, 1.4)), ('t1', P): lambda t: (0, -10 * ease(t, 1.1, 1.7) ** 2, -26 * ease(t, 1, 1.7)), ('t1', R): lambda t: (40 * ease(t, 1, 1.7), 0, 0), ('cap', P): lambda t: (0, 1.4 + 30 * hump(t, .1, .6, 1.4), 0), ('leg_{s}', R): lambda t: (-80 * ease(t, 1.3, 1.8), 0, 20 * ease(t, 1.3, 1.8)), ('root', Z): lambda t: [max(.02, 1 - ease(t, 2.3, 3))] * 3}), .05)
    return a, A

# ---------------------------------------------------------------- Rain Supreme: the king of the storm, and the rods he forgot were there
VOLTS = ('glow', ramp('2c8cd8 5cc4f8 a8ecff e8fcff ffffff')); THUNDER = ('fur', ramp('141828 222840 343e5c 4c5a7c 6c7ca0 94a4c4 c0cce0'))
def puff(a, bone, c, r, mat, t=0., k=0, flat=.8):
    """A knot of cloud: two boxes turned against each other, with ragged edges."""
    x, y, z = c; [a.leaves(bone, [x - r * q, y - r * flat * p, z - r * q], [2 * r * q, 2 * r * flat * p, 2 * r * q], mat, [8 * S(k + i), 45 * i + 23 * k, 6 * C(k + i)], t + .25 * i) for i, (q, p) in enumerate(((1, .8), (.82, 1)))]
def zig(a, bone, pts, w, mat='volt', t=.4): [a.bar(bone, p, q, w * (1 - .1 * i), w * (1 - .1 * i), mat, .3, t=t) for i, (p, q) in enumerate(zip(pts, pts[1:]))]
def rod(lit):
    a = Sculpt({'copper': COPPER if not lit else ('plate', ramp('3c4c64 5c7c9c 88b4d0 b8e4f4 ecfcff')), 'stone': ('plate', ramp('1c2028 30363f 4c545e 6c7680 949ea6')), 'volt': VOLTS, 'gold': GOLD}); a.bone('root'); a.bone('spark', 'root', (0, 44, 0))
    ring8(a, 'root', 0, 4, 8, 'stone'); ring8(a, 'root', 4, 3, 5.6, 'stone', t=.4); ring8(a, 'root', 7, 1.6, 4.2, 'gold'); ring8(a, 'root', 8.4, 30, 1.8, 'copper')
    for y, r in ((14, 3.4), (21, 3.1), (28, 2.8)): ring8(a, 'root', y, 2, r, 'copper', t=.5)
    ring8(a, 'root', 36, 3, 3.4, 'gold', t=.2); ring8(a, 'root', 39, 5, 3.8, 'copper', t=.6); ring8(a, 'root', 44, 3, 2.4, 'copper', t=.8); a.horn('root', [(0, 46, 0), (0, 54, 0)], 2, .7, 'gold')
    if lit:
        for k in range(4): g = TAU * k / 4; zig(a, 'spark', [(3 * S(g), 42, 3 * C(g)), (7 * S(g + .3), 46, 7 * C(g + .3)), (6 * S(g - .1), 50, 6 * C(g - .1)), (11 * S(g + .1), 54, 11 * C(g + .1))], 1.2)
    return a, {'idle': clip(.8, True, {('spark', R): lambda t: (0, 90 * int(t / .2), 0), ('spark', Z): lambda t: (1, .8 + .4 * (int(t / .1) % 2), 1)}, .1)}
def supreme():
    a = Sculpt({**BASE, 'storm': THUNDER, 'dark': ('fur', ramp('0a0c18 12162a 1c223e 2a3456 3e4c74 5c6e98')), 'ermine': ('fur', ramp('8c9ab4 b4c0d4 d8e0ec f0f4fa ffffff')), 'robe': ('fur', ramp('140c3c 20145c 30207c 46349c 6450bc 8c7cd8 bcb0f0')), 'skin': ('horn', ramp('3c5474 54749c 7498bc 98bcd8 c0dcec e4f4fa')), 'rain': ('fur', ramp('3c6c9c 5c94c4 84b8dc b0d8f0 d8f0fc ffffff')), 'gold': GOLD, 'volt': VOLTS, 'eye': ('glow', ramp('78d8ff c8f4ff ffffff')), 'gem': ('glow', ramp('5c1ca0 9c48e0 d090ff f4dcff'))})
    a.bone('root'); a.bone('body', 'root', (0, 30, 0)); a.bone('cloud', 'body', (0, 20, 0)); a.bone('chest', 'body', (0, 46, 0)); a.bone('head', 'chest', (0, 72, -2)); a.bone('crown', 'head', (0, 90, -2)); a.bone('beard', 'head', (0, 75, -9)); a.bone('cape', 'chest', (0, 70, 8)); a.bone('jaw', 'head', (0, 77, -9))
    # He has no feet. He has weather.
    for lay, (y, r, n, s, m, t) in enumerate(((7, 13, 7, 7.4, 'dark', .2), (13, 17, 9, 8.4, 'storm', -.5), (20, 15.6, 9, 8, 'storm', .1), (27, 11.6, 8, 7, 'storm', .6))):
        for k in range(n): g = TAU * (k + .5 * (lay % 2)) / n; puff(a, 'cloud', (r * S(g), y + 1.6 * S(k * 2.1 + lay), r * .92 * C(g)), s * (.86 + .2 * abs(S(k * 1.7 + lay))), m, t, k)
    puff(a, 'cloud', (0, 18, 0), 13, 'dark', 0, 2); [zig(a, 'cloud', [(x, 21, z), (x + 3, 15, z * 1.08), (x - 1, 13, z * 1.1), (x + 2.6, 4, z * 1.02)], 1.5) for x, z in ((-11, -20), (7, -21.6), (2, 22))]; zig(a, 'cloud', [(21, 20, 3), (22.6, 14, 1), (21, 12, 5), (20, 4, 2)], 1.4)
    # A robe of midnight, laced with lightning, under a collar of the best white cloud.
    for k in range(5): ring8(a, 'body', 28 + 4.2 * k, 4.4, 13.4 - .9 * k, 'robe', t=.12 * (k % 2) - .1)
    a.body('chest', [(0, 54, 6, 21, 22), (0, 57, 0, 27, 24), (0, 55, -6, 21, 21)], 'robe'); a.box('body', [-12, 43.4, -10.6], [24, 4, 21.2], 'gold'); a.box('body', [-3.6, 42, -13], [7.2, 7.2, 2.6], 'gold', [0, 0, 45], t=.3); a.box('body', [-1.9, 43.7, -14], [3.8, 3.8, 1.6], 'gem', [0, 0, 45])
    a.box('chest', [-3, 47, -12.7], [6, 21, 1.8], 'dark', t=.5); [zig(a, 'chest', [(m * 9.5, 65, -10.6), (m * 6, 59, -12.4), (m * 8.6, 57, -11.8), (m * 5, 49, -12)], 1.3, 'gold') for m in (1, -1)]; [a.box('chest', [-1.5, 50 + 5.4 * k, -13.4], [3, 3, 1.4], 'gold', [0, 0, 45], t=.3) for k in range(3)]; [zig(a, 'body', [(m * 4.4, 43, -12), (m * 7, 37, -12.6), (m * 4.6, 35, -13.6), (m * 7.6, 28, -13.4)], 1.2, 'gold') for m in (1, -1)]
    for k in range(13): g = TAU * k / 13; puff(a, 'chest', (12.4 * S(g), 68.6 - 2.2 * C(g) * (C(g) < 0) * -1, 9 * C(g) - .6), 5 + .7 * (k % 2), 'ermine', .1 * (k % 3), k, .74)
    for k in range(9): g = TAU * (k + .5) / 9; a.lock('chest', (14 * S(g), 65, 11 * C(g) - .8), 2, 4.4, 'dark', [0, math.degrees(g), 0], t=-.4)
    for m in (1, -1):   # shoulders like two thunderheads
        for k, (x, y, z, r) in enumerate(((16, 67, 0, 8), (21, 65, -3, 6), (19, 64.4, 5, 6), (15, 72, 1, 5.6), (22.4, 69, 1, 4.6))): puff(a, 'chest', (m * x, y, z), r, 'storm', .15 * k - .1, k + (m > 0), .8)
    # The cape: dark, wide, with the hem still raining.
    for k in range(9):
        x = (k - 4) * 6.6; l = 56 - 1.4 * abs(k - 4); z = 12 - .7 * abs(k - 4); r = [10, 0, (k - 4) * 4.6]; q = (x * .66, 70, 9); a.box('cape', [x * .84 - 2.9, 70 - l, z], [7, l, 1.5], 'robe' if k % 2 else 'dark', r, q, t=.1 if k % 2 else .7); a.box('cape', [x * .84 - 3, 70 - l - .6, z - .4], [7.2, 3, 2.4], 'ermine', r, q, t=.1 * (k % 2)); [a.box('cape', [x * .84 - 2 + 2.6 * j, 61.6 - l - 2.6 * ((k + j) % 3), z + .3], [.9, 8, .9], 'rain', r, q, t=.3 * j) for j in range(2)]
    [zig(a, 'cape', [(x, y, 14 + (70 - y) * .18), (x + 4, y - 8, 15.4 + (70 - y) * .18), (x - 1, y - 11, 15.8 + (70 - y) * .18), (x + 3, y - 21, 17.4 + (70 - y) * .18)], 1.3, 'gold') for x, y in ((-2, 62), (-13, 50), (9, 47))]
    # Head: a heavy blue face, brows of cloud, eyes with the light on, and a beard that has not stopped since spring.
    ring8(a, 'head', 73, 5, 6.4, 'skin', (0, -1.4), t=-.3); ring8(a, 'head', 77.6, 9.6, 8.6, 'skin', (0, -2)); ring8(a, 'head', 87, 3, 7.6, 'skin', (0, -1.6), t=.2); a.box('head', [-1.9, 78.4, -14.6], [3.8, 6, 5], 'skin', [-10, 0, 0], t=.6); a.box('head', [-2.8, 77.8, -13.4], [5.6, 2.6, 3.6], 'skin', t=.4); a.box('head', [2.4, 81.6, -11.7], [5.4, 4, 2], 'dark', [0, -14, -6], both=True, t=-.8); a.box('head', [3.3, 82.3, -12.3], [3.5, 2.5, 1.7], 'eye', [0, -14, -6], both=True); a.box('head', [7, 78.4, -8], [2.4, 4, 4], 'skin', [0, 0, 8], both=True, t=.4)
    a.bone('brow_{s}', 'head', (5, 86, -10)); [a.leaves('brow_{s}', [2.2 + 2.4 * k, 84.8 + .5 * k, -13 + .9 * k], [3.6, 3.2, 3.6], 'ermine', [0, 0, 14], .1 * k) for k in range(3)]
    for m in (1, -1): [a.lock('head', (m * (2.6 + 2.4 * k), 78.6 - .3 * k, -11.8 + .8 * k), 3.6, 9 + 1.4 * k, 'ermine', [-6, 0, m * (38 + 11 * k)], t=.2 * (k % 2)) for k in range(4)]; [a.leaves('head', [m * 8.4 - 2.6, 73 + 4 * k, -4 + 2.6 * (k % 2)], [5.2, 5, 6], 'ermine', [0, 0, m * 8], .15 * k) for k in range(4)]
    for k in range(6): a.leaves('head', [-7.6 + 2.8 * k - 1, 74 + 2 * (k % 2), 4], [5, 14, 4.6], 'ermine', [6, 0, (k - 2.5) * 4], .15 * (k % 2))
    a.box('jaw', [-3.4, 75.4, -11.6], [6.8, 2, 3], 'dark', t=-.6)
    for row, (y, z, n, l) in enumerate(((77, -10.2, 7, 26), (75.6, -11.8, 6, 21), (74.6, -12.8, 4, 15))):
        for k in range(n): x = (k - (n - 1) / 2) * 2.9; ll = l - 1.5 * abs(x); a.box('beard', [x - 1.5, y - ll, z], [3, ll, 2], 'rain' if (k + row) % 3 else 'ermine', [-5, 0, x * 1.1], (x, y, z), t=.2 * ((k + row) % 2) - .1); a.box('beard', [x - .6, y - ll - 3.4 - (k % 2), z + .4], [1.2, 3, 1.2], 'rain', [-5, 0, x * 1.1], (x, y, z), t=.7)
    # The crown: a gold band, and seven bolts that are still going off.
    for k in range(3): ring8(a, 'crown', 88.6 + 1.5 * k, 1.6, 8.8 + .3 * (k != 1), 'gold', (0, -1.6), t=(.1, .6, -.1)[k]);
    a.box('crown', [-2, 88.6, -12.4], [4, 4, 1.8], 'gem', [0, 0, 45]); [a.box('crown', [9 * S(g) - 1.1, 89.4, -1.6 - 9 * C(g) - 1.1], [2.2, 2.2, 2.2], 'gem', [0, -math.degrees(g), 45]) for g in (1.1, -1.1, 2.2, -2.2)]
    for k in range(7): g = TAU * k / 7; h = 17 - 5 * (1 - C(g)) / 2; x, z = 8.7 * S(g), -1.6 - 8.7 * C(g); u = 1.16; zig(a, 'crown', [(x, 92.6, z), (x * u + 2 * C(g), 92.6 + h * .36, z - .1 * 8.7 * C(g) + 2 * S(g)), (x * u - 1.4 * C(g), 92.6 + h * .5, z * 1.05 - 1.4 * S(g)), (x * 1.3, 92.6 + h, z * 1.2)], 2.6, 'volt' if k % 2 == 0 else 'gold', .1)
    # Arms, gauntlets, and a sceptre with a storm in it.
    a.bone('arm_{s}', 'chest', (18, 65, 0)); a.bone('arm_{s}_low', 'arm_{s}', (26, 50, -2)); a.round(a.bar, 'arm_{s}', (18, 64, 0), (26, 50, -2), 10, 11, 'robe', 1); a.round(a.bar, 'arm_{s}_low', (26, 50, -2), (26, 40, -13), 9, 9.6, 'robe', 1, t=.3); [a.leaves('arm_{s}_low', [19.6, 38 + 2 * k, -16 + 4 * k], [12.8, 5, 6], 'ermine', [44, 0, 0], .2 * k) for k in range(2)]; a.bar('arm_{s}_low', (26, 46, -7), (26, 43.6, -9.6), 11, 11.6, 'gold')
    a.box('arm_{s}_low', [21, 31, -22], [10, 9, 9], 'skin', [14, 0, 0], t=.2); [a.box('arm_{s}_low', [20.8 + 2.7 * k, 29, -24.4], [2.4, 7, 4], 'skin', [10, 0, 0], t=.4 - .25 * (k % 2)) for k in range(4)]; a.box('arm_{s}_low', [18.6, 32, -21], [3, 6, 4], 'skin', [0, 0, 16], t=.5); a.box('arm_{s}_low', [23.4, 31.6, -25], [2.9, 1.7, 5], 'gold', [10, 0, 0]); a.box('arm_{s}_low', [23.8, 32, -26], [2, 1.6, 1.4], 'gem', [10, 0, 0])
    a.bone('sceptre', 'arm_r_low', (-26, 34, -20)); q = (-26, 34, -20); a.bar('sceptre', (-26, 2, -8), (-26, 70, -33.5), 3.6, 3.6, 'gold', t=-.3)
    along_ = lambda u: (-26, 34 + .936 * u, -20 - .352 * u); [a.bar('sceptre', along_(u), along_(u + 2.4), 5.6, 5.6, 'gold', t=.3) for u in (-33, -12, 8, 28)]; a.bar('sceptre', along_(33), along_(37), 9, 9, 'gold', t=.1); [a.bar('sceptre', along_(41.6), along_(41.7 + .01 * r), 9.4 - r * .03, 9.4, 'gem', 4, r) for r in (0, 45)]
    c = along_(42)
    for k in range(4): g = TAU * k / 4 + .4; d = lambda r, u: (c[0] + r * S(g), 34 + .936 * u + .352 * r * C(g), -20 - .352 * u + .936 * r * C(g)); a.horn('sceptre', [d(4.5, 36), d(9, 41), d(7.6, 48), d(2, 53)], 2.4, 1.2, 'gold', t=.2)
    zig(a, 'sceptre', [along_(50), (-23.6, *along_(55)[1:]), (-28, *along_(57)[1:]), (-26, *along_(66)[1:])], 2.6, 'volt', .2)
    A = {}
    def alive(l, n=1):
        v = TAU * n / l
        return {('root', P): lambda t: (0, 2 + 1.6 * S(v * t), 0), ('cloud', R): lambda t: (0, 8 * S(v * t), 0), ('cloud', Z): lambda t: (1 + .03 * S(v * t), 1 - .04 * S(v * t), 1 + .03 * S(v * t)), ('chest', R): lambda t: (1.5 * S(v * t), 2 * S(v * t - .5), 0), ('head', R): lambda t: (4 + 2 * S(v * t - .7), 7 * S(v * t - .6), 0), ('beard', R): lambda t: (-2 + 4 * S(v * t - 1), 0, 2 * S(v * t - .4)), ('cape', R): lambda t: (5 + 4 * S(v * t - .8), 0, 1.5 * S(v * t)), ('arm_l', R): lambda t: (-8 + 4 * S(v * t), 0, 9), ('arm_r', R): lambda t: (-6 - 3 * S(v * t), 0, -7), ('sceptre', R): lambda t: (16 + 2 * S(v * t), 0, 13), ('brow_{s}', P): lambda t: (0, .4 * S(v * t), 0), ('crown', R): lambda t: (0, 0, 0), ('jaw', P): lambda t: (0, 0, 0), ('body', P): lambda t: (0, 0, 0)}
    act = lambda l, ch: clip(l, False, merge(alive(l, max(1, round(l / 2))), ch), .05)
    A['idle'] = clip(4, True, alive(4), .1); v = TAU / 1.6
    A['walk'] = clip(1.6, True, merge(alive(1.6), {('body', R): lambda t: (8, 0, 3 * S(v * t)), ('cape', R): lambda t: (20 + 5 * S(v * t), 0, 2 * S(v * t)), ('beard', R): lambda t: (10 + 4 * S(v * t), 0, 3 * S(v * t))}), .1)
    up = lambda t: hump(t, 0, .62, .82); dn = lambda t: hold(t, .68, .82, 1.15, 1.6)
    A['sceptre'] = act(1.7, {('arm_r', R): lambda t: (-6 - 150 * up(t) - 52 * dn(t), 0, -7), ('sceptre', R): lambda t: (18 - 40 * up(t) + 56 * dn(t), 0, 0), ('chest', R): lambda t: (-14 * up(t) + 30 * dn(t), 18 * up(t) - 14 * dn(t), 0), ('head', R): lambda t: (10 * up(t) - 14 * dn(t), 0, 0), ('cape', R): lambda t: (5 - 4 * up(t) + 26 * dn(t), 0, 0), ('beard', R): lambda t: (-20 * dn(t), 0, 0), ('root', P): lambda t: (0, 2 + 6 * up(t) - 2 * dn(t), 0)})
    hi = lambda t: hold(t, .1, .5, 2, 2.4)
    A['hail'] = act(2.5, {('arm_{s}', R): lambda t: (-150 * hi(t), 0, 9 + 22 * hi(t) + 6 * S(14 * t) * hi(t)), ('sceptre', R): lambda t: (18 + 30 * hi(t), 0, 0), ('head', R): lambda t: (4 - 26 * hi(t), 0, 0), ('jaw', P): lambda t: (0, -2.6 * hi(t), 0), ('beard', R): lambda t: (14 * hi(t), 0, 3 * S(9 * t)), ('chest', R): lambda t: (-10 * hi(t), 0, 0), ('cape', R): lambda t: (5 + 22 * hi(t) + 4 * S(12 * t) * hi(t), 0, 0)})
    zp = lambda t: sum(hump(t, a0, a0 + .7, a0 + .85) for a0 in (.3, 1.3, 2.3)); zd = lambda t: sum(hold(t, a0 + .78, a0 + .9, a0 + 1, a0 + 1.15) for a0 in (.3, 1.3, 2.3))
    A['volts'] = act(3.6, {('arm_r', R): lambda t: (-6 - 70 * zp(t) - 20 * zd(t), 0, -7 - 10 * zp(t)), ('sceptre', R): lambda t: (18 + 52 * zp(t) + 8 * zd(t), 0, 0), ('arm_l', R): lambda t: (-8 - 30 * zp(t), 0, 9 + 50 * zd(t)), ('root', P): lambda t: (0, 2 + 7 * zp(t) - 2 * zd(t), 0), ('chest', R): lambda t: (-8 * zp(t) + 12 * zd(t), 0, 0), ('cape', R): lambda t: (5 + 30 * zd(t), 0, 0)})
    st = lambda t: hold(t, .2, 1, 18.6, 19.2)
    A['reign'] = act(19.5, {('root', P): lambda t: (0, 2 + 14 * st(t) + 2 * S(1.6 * t) * st(t), 0), ('arm_r', R): lambda t: (-6 - 138 * st(t), 0, -7 - 14 * st(t)), ('sceptre', R): lambda t: (18 + 40 * st(t), 0, 6 * S(1.3 * t) * st(t)), ('arm_l', R): lambda t: (-8 - 40 * st(t), 0, 9 + 44 * st(t) + 8 * S(1.7 * t) * st(t)), ('head', R): lambda t: (4 + 10 * st(t), 22 * S(.9 * t) * st(t), 0), ('cape', R): lambda t: (5 + 28 * st(t) + 7 * S(2.3 * t) * st(t), 0, 4 * S(1.5 * t) * st(t)), ('cloud', R): lambda t: (0, 24 * S(.8 * t) * st(t), 0), ('beard', R): lambda t: (6 * S(2 * t) * st(t), 0, 6 * S(1.4 * t) * st(t))})
    A['arrive'] = clip(2, False, merge(alive(2), {('root', P): lambda t: (0, 2 + 150 * (1 - ease(t, 0, 1.3)), 0), ('cloud', Z): lambda t: [1 + .5 * (1 - ease(t, .6, 1.6)), 1 - .4 * (1 - ease(t, .6, 1.6)), 1 + .5 * (1 - ease(t, .6, 1.6))], ('cape', R): lambda t: (5 - 20 * (1 - ease(t, .8, 1.6)) + 40 * hump(t, 1.1, 1.35, 1.9), 0, 0), ('arm_r', R): lambda t: (-6 - 140 * hold(t, 0, .1, 1.2, 1.7), 0, -7)}), .05)
    A['stunned'] = clip(2, True, {('root', P): lambda t: (0, 0, 0), ('body', P): lambda t: (0, -12, 0), ('cloud', P): lambda t: (0, 8, 0), ('cloud', Z): lambda t: (1.2, .6, 1.2), ('chest', R): lambda t: (26, 7 * S(math.pi * t), 5 * S(math.pi * t)), ('head', R): lambda t: (22, 14 * S(math.pi * t), 12 * S(math.pi * t)), ('arm_l', R): lambda t: (-30, 0, 20), ('arm_r', R): lambda t: (-34, 0, -14), ('sceptre', R): lambda t: (40, 0, 0), ('crown', P): lambda t: (4, -1, -3), ('crown', R): lambda t: (10, 0, 22 + 3 * S(TAU * t)), ('cape', R): lambda t: (-12, 0, 0), ('beard', R): lambda t: (-38 + 4 * S(TAU * t), 0, 0), ('jaw', P): lambda t: (0, -2.4, 0), ('brow_{s}', P): lambda t: (0, 1.6, 0)}, .1)
    A['death'] = clip(3, False, merge(alive(3, 2), {('crown', P): lambda t: (0, 26 * hump(t, .3, .9, 1.7) - 50 * ease(t, 1.2, 2), -26 * ease(t, .6, 2)), ('crown', R): lambda t: (200 * ease(t, .5, 2), 0, 40 * ease(t, .5, 2)), ('chest', R): lambda t: (-20 * hump(t, .1, .5, 1) + 60 * ease(t, .8, 1.6), 0, 0), ('head', R): lambda t: (30 * ease(t, .9, 1.7), 0, 0), ('arm_{s}', R): lambda t: (-50 * ease(t, .6, 1.5), 0, 30 * ease(t, .6, 1.5)), ('cloud', Z): lambda t: [1 + .8 * ease(t, .6, 2), 1 - .8 * ease(t, .6, 2), 1 + .8 * ease(t, .6, 2)], ('body', P): lambda t: (0, -26 * ease(t, .7, 1.9), 0), ('root', Z): lambda t: [max(.02, 1 - ease(t, 2.1, 3))] * 3}), .05)
    return a, A
