#!/usr/bin/env python3
"""Bosses of the caves, the volcanoes, the Nether and the End: models, paint and moves. All original.

Run: python3 tools/bosses_deep.py [id ...]   (needs Pillow). Built with the kit in tools/sculpt.py.
"""
import math
from PIL import Image
from boss_kit import ASSETS, Group, cooked, shaped, shapeless
from bosses_deep_items import ICONS
from bosses_deep_more import night_bell, escargone, florence, second_opinion, soul_mate
from bosses_deep_more_items import ICONS as MORE
from bosses_deep_high import smelvin, hot_potato, deadline, hangover, stale_bottle, checkmate, pawn
from bosses_deep_top import web_developer, head_count, simon
from bosses_deep_last import lost_train, rail_signal, piggy_bank, lucky_coin, white_dwarf
import bosses_deep_high_items as HIGH, bosses_deep_top_items as TOP, bosses_deep_last_items as LAST, bosses_deep_odd as OD, bosses_deep_odd_items as ODD
ICONS = {**ICONS, **MORE, **{k: f for m in (HIGH, TOP, LAST, ODD) for k, f in vars(m).items() if callable(f) and getattr(f, '__module__', '') == m.__name__}}
from sculpt import R, P, Sculpt, arc, beast_moves, biped_moves, clip, eyes, hump, lerp, limbs, ramp, CLAW, IVORY, MOSS, NOSE
from creatures_deep import shard
from deep_kit import S, C, TAU, Z, act, ease, hold, ring, shown
# ---------------------------------------------------------------- Motherlode: a mole as big as a cart, wearing the seam it dug through
def motherlode():
    a = Sculpt({'fur': ('fur', ramp('0f0d14 1c1924 2d2937 433d50 5c556b 7a7289 9f97ac')), 'skin': ('plate', ramp('4a1c26 74303a a04b50 c86f6c e69c90 f8c8b8')), 'pink': ('glow', ramp('a03048 d4526a f48090 ffb0b0 ffe0d8')),
                'rock': ('plate', ramp('17191f 282b33 3c404a 555a65 727883 949aa3 bcc1c6')), 'claw': ('horn', IVORY), 'nose': ('plate', NOSE), 'eye': ('eye', ramp('08060c 1c1826 c8c0e0 f4f0ff ffffff')),
                'coal': ('plate', ramp('060608 101014 1c1c22 2e2e38 4a4a58 74748a')), 'ember': ('glow', ramp('a02804 e05408 ff8a1c ffc040 ffe88c')),
                'red': ('glow', ramp('5c0404 980c08 dc1c10 ff4a30 ff8c70 ffd0c0')), 'gem': ('horn', ramp('0c6a74 1a9aa4 3cccd0 7ceae8 bcfaf4 f4ffff')), 'gold': ('plate', ramp('6a3c08 a06414 d8981c f8c83c ffe880 fffad0'))})
    a.bone('root'); a.bone('body', 'root', (0, 18, 4)); a.bone('head', 'body', (0, 17, -18)); a.bone('jaw', 'head', (0, 12, -24)); a.bone('nose', 'head', (0, 16, -42)); a.bone('tail', 'body', (0, 15, 30))
    a.body('body', [(0, 14, 32, 16, 14), (0, 17, 22, 29, 25), (0, 19, 6, 35, 31), (0, 19, -10, 33, 29), (0, 17.5, -20, 25, 23)], 'fur')
    a.bar('body', (0, 4.6, 24), (0, 5.4, -14), 22, 3, 'fur', t=1)
    for y, z0, z1, l, fl in ((16, -14, 26, 12, 6), (23, -6, 20, 9, 18)): a.fringe('body', 16.6, y, z0, z1, l, 'fur', fl, t=-.1)
    a.body('tail', [(0, 14, 30, 7, 6), (0, 12, 42, 4, 4)], 'skin'); [a.lock('tail', (0, 14, 33 + i * 3), 5, 4, 'fur') for i in range(3)]
    # The coat: three seams of broken rock across the back, each full of one thing.
    for bone, z, mats, k in (('seam_coal', -12, ('coal', 'ember'), 1), ('seam_red', 4, ('red', 'red'), 1.12), ('seam_gem', 20, ('gem', 'gem'), .92)):
        a.bone(bone, 'body', (0, 30, z)); top = 34.5 if z == 4 else 32.6 if z < 0 else 29.4
        a.box(bone, [-11 * k, top - 2, z - 7.4], [22 * k, 4.4, 14.8], 'rock', [-6 if z < 0 else 8 if z > 10 else 0, 0, 0], t=.5); a.box(bone, [-7 * k, top + 1, z - 6], [14 * k, 4, 12], 'rock', [-5 if z < 0 else 8 if z > 10 else 2, 6, 0], t=.9)
        for m in (1, -1): a.box(bone, [9 * k if m > 0 else -23 * k, top - 3.4, z - 7], [14 * k, 4, 14], 'rock', [0, 0, 40 * m], [9 * k * m, top, z], t=.2); a.box(bone, [15.6 * k if m > 0 else -19.6 * k, top - 20, z - 6.2], [4, 13, 12.4], 'rock', [0, 4 * m, -7 * m], [17 * k * m, top - 8, z], t=-.1)
        if bone == 'seam_coal':
            for x, y, zz, s in ((-4, 4.4, -2, 6), (3.6, 4, 1.6, 7), (-1, 5.6, 3.6, 5), (1, 6, -4, 4.6)): a.box(bone, [x - s / 2, top + y - s / 2, z + zz - s / 2], [s, s, s], mats[0], [18 * x, 30 + 9 * x, 12])
            for x, y, zz, s in ((11, -2, -2, 6), (14, -7, 3, 5.4), (17.6, -14, -1, 5)): a.box(bone, [x - s / 2, top + y - s / 2, z + zz - s / 2], [s, s, s], mats[0], [20, 30, 25], both=True)
            for x, y, zz in ((0, 7, -1), (-4.6, 6.6, 2), (5, 6.4, -2)): a.box(bone, [x - 1.2, top + y - 1, z + zz - 1.2], [2.4, 2.4, 2.4], 'ember', [20, 40, 0])
            [a.box(bone, [16 * k, top - 12, z - 4 + i * 4], [4.6, 2, 1.8], 'ember', [0, 0, -7], both=True) for i in range(2)]
        elif bone == 'seam_red':
            for i, (x, y, zz, w, h, l) in enumerate(((-6, 4.2, -5, 12, 2.4, 3), (-8, 4.2, 1, 9, 2, 3), (0, 4.6, 3, 8, 2.2, 2.6))): a.box(bone, [x, top + y, z + zz], [w, h, l], 'red', [2, 20 - i * 24, 0])
            for x, y, zz, s in ((12, -1.6, 2, 4), (15, -5.4, -3, 3.6), (19.4, -13, 3, 4), (19.6, -17, -3, 3.4), (3, 5.6, -2, 4), (-4, 5.4, 4, 3.6)): a.box(bone, [x - s / 2, top + y - s / 2, z + zz - s / 2], [s, s, s], 'red', [30, 20, 45], both=x > 9)
        else:
            for x, y, zz, d, l, w in ((0, 3.6, 0, (0, 1, .3), 14, 4.4), (4.4, 3, 2, (.5, 1, .4), 11, 3.6), (8, 1, -2, (.9, 1, .1), 9, 3.2), (3, 3.4, -4, (.3, 1, -.3), 9, 3), (13, -5, 2, (1, .6, .3), 8, 3), (16, -12, -2, (1, .3, .1), 6, 2.6)): shard(a, bone, (x, top + y, z + zz), d, l, w, 'gem', both=x > 0)
    # Head: a long wedge, no neck, eyes like pinheads, and a star of feelers round the nose.
    a.body('head', [(0, 17, -16, 25, 22), (0, 16.4, -26, 20, 17), (0, 15.6, -35, 12, 11), (0, 15.6, -40, 8, 8)], 'fur'); a.bar('head', (0, 10, -24), (0, 11.6, -38), 7.6, 3, 'skin', t=-.6)
    a.box('head', [6.6, 19.6, -32], [2.4, 2.4, 2.4], 'eye', [0, -20, 0], both=True, slit=0); a.box('head', [5.6, 19, -31.4], [3, 3.6, 3.4], 'nose', [0, -20, 0], both=True, t=-1)
    a.box('head', [3.6, 22, -33], [6, 2.2, 8], 'rock', [12, -18, -14], both=True, t=.6); a.box('head', [-5, 24.6, -28], [10, 2.6, 9], 'rock', [14, 0, 0], t=.9); a.horn('head', arc((0, 26.4, -24), (0, 1, -.5), (0, .8, .7), 3, 2.6), 3.6, 1.4, 'gold', t=.3)
    a.fringe('head', 9.6, 15, -32, -18, 8, 'fur', 16)
    a.leg('nose', (0, 18, -42), (0, 13, -42), 6, 5, 'skin', .4); a.box('nose', [-2.2, 13.6, -45.4], [4.4, 3.6, 3], 'skin', t=.8); a.box('nose', [.6, 14.6, -45.9], [1.1, 1.2, .8], 'nose', both=True)
    for i in range(11):
        g = (i - 5) * 2 * math.pi / 11 * .98; a.horn('nose', arc((2.6 * S(g), 15.6 + 2.6 * C(g), -43.4), (S(g), C(g), -.5), (S(g) * .9, C(g) * .9, -.9), 4, 1.9 if i % 2 else 2.3), 2, 1.2, 'pink')
    a.body('jaw', [(0, 10.4, -22, 12, 4), (0, 11, -36, 6, 3)], 'skin', t=-.3); [a.horn('jaw', [(x, 12, z), (x, 14, z - .4)], 1.4, .6, 'claw', both=True) for x, z in ((2.2, -35.6), (3, -32), (3.6, -28))]; a.horn('head', arc((2.4, 12.8, -38.4), (.2, -1, -.1), (0, -1, .3), 3, 1.7), 2, .8, 'claw', both=True)
    # Front feet like spades, hind feet small.
    a.bone('leg_f{s}', 'body', (13, 16, -14)); a.bone('leg_f{s}_low', 'leg_f{s}', (21, 11, -18)); a.bone('leg_f{s}_paw', 'leg_f{s}_low', (24, 5, -21))
    a.leg('leg_f{s}', (13, 18, -13), (21, 11, -18), 12, 13, 'fur', 1); a.leg('leg_f{s}_low', (21, 12, -18), (24, 4, -21), 10, 10, 'skin', .8)
    a.box('leg_f{s}_paw', [17, 1.2, -30], [15, 4.6, 12], 'skin', [6, -14, -8], (24, 3, -22), t=.4); a.box('leg_f{s}_paw', [18.4, 4.6, -27], [11, 2.2, 8], 'rock', [6, -14, -8], (24, 3, -22), t=.5)
    for i in range(5): g = math.radians(-118 + i * 17); a.horn('leg_f{s}_paw', arc((25 + (i - 2) * 2.9, 3.2, -30 + abs(i - 2) * 1.1), (C(g) * .5, .2, S(g)), (C(g) * .3, -.5, S(g)), 4, 2.9), 3, 1.1, 'claw', flat=.8)
    a.bone('leg_b{s}', 'body', (11, 13, 20)); a.bone('leg_b{s}_low', 'leg_b{s}', (16, 8, 18)); a.bone('leg_b{s}_paw', 'leg_b{s}_low', (17, 3, 20)); a.leg('leg_b{s}', (11, 15, 21), (16, 8, 18), 12, 13, 'fur'); a.leg('leg_b{s}_low', (16, 9, 18), (17, 2, 20), 7, 7, 'skin'); a.box('leg_b{s}_paw', [12.6, 0, 11], [9, 3.4, 11], 'skin'); [a.horn('leg_b{s}_paw', arc((14 + i * 3, 2, 11.4), (0, .1, -1), (0, -.6, -1), 3, 1.4), 1.9, .8, 'claw') for i in range(3)]
    m = beast_moves(stride=20, pace=1., lift=22, breath=3.4, tail=['tail'], sway=10); m.pop('attack')
    wig = lambda k=1: {('nose', R): lambda t: (5 * k * S(t * 17), 5 * k * S(t * 13 + 1), 9 * k * S(t * 11)), ('nose', Z): lambda t: (1 + .09 * k * S(t * 15),) * 2 + (1,)}
    for n, l in (('idle', 3.4), ('walk', 1.)): w = TAU / l * (3 if n == 'idle' else 2); m[n]['bones'].update(clip(l, True, {('nose', R): lambda t, w=w: (0, 6 * S(w * t), 10 * S(w * t + 1)), ('nose', Z): lambda t, w=w: (1 + .1 * S(2 * w * t), 1 + .1 * S(2 * w * t), 1)}, .1)['bones'])
    paw, low = ('leg_f{s}', R), ('leg_f{s}_low', R)
    m['swipe'] = act(1.2, {**wig(.4), ('leg_fr', R): lambda t: (-58 * hump(t, 0, .45, .62) + 34 * hump(t, .5, .66, 1.1), 20 * hump(t, 0, .45, .62) - 34 * hump(t, .5, .66, 1.1), 0), ('body', R): lambda t: (-8 * hump(t, 0, .45, .7), 14 * hump(t, 0, .45, .62) - 16 * hump(t, .5, .66, 1.1), 0), ('head', R): lambda t: (0, -10 * hump(t, 0, .45, .7), 0)})
    m['sneeze'] = act(2.2, {**wig(2), ('head', R): lambda t: (-30 * ease(t, .1, .9) * (1 - ease(t, .95, 1.1)) + 22 * hold(t, .95, 1.1, 1.8, 2.2) + 2 * S(t * 40) * hold(t, 1, 1.1, 1.8, 2), 0, 0), ('jaw', R): lambda t: (34 * hold(t, .9, 1.05, 1.8, 2.1), 0, 0), ('body', R): lambda t: (-6 * hold(t, .1, .9, .95, 1.1), 0, 0), ('body', P): lambda t: (0, 0, 4 * hold(t, .2, .9, .95, 1.1) - 2 * hold(t, .95, 1.1, 1.8, 2.2)), ('nose', Z): lambda t: (1 + .5 * hold(t, .2, .9, .95, 1.1),) * 3})
    m['stomp'] = act(1.7, {**wig(.5), ('body', R): lambda t: (-26 * hold(t, .05, .6, .75, .9) + 6 * hump(t, .8, .95, 1.5), 0, 0), ('body', P): lambda t: (0, 7 * hold(t, .05, .6, .75, .9) - 2 * hump(t, .8, .95, 1.5), 0), paw: lambda t: (-50 * hold(t, .05, .6, .75, .9), 0, 0), low: lambda t: (-20 * hold(t, .05, .6, .75, .9), 0, 0), ('leg_b{s}', R): lambda t: (26 * hold(t, .05, .6, .75, .9), 0, 0)})
    dig = lambda t, k: -60 * abs(S(t * 15 + k))
    m['dive'] = act(1.2, {**wig(.5), ('root', P): lambda t: (0, -66 * ease(t, .35, 1.15), -12 * ease(t, .2, 1)), ('root', R): lambda t: (34 * hold(t, .1, .5, .9, 1.2), 0, 0), ('leg_fl', R): lambda t: (dig(t, 0), 0, 0), ('leg_fr', R): lambda t: (dig(t, 1.6), 0, 0)})
    m['under'] = clip(1, True, {('root', P): lambda t: (0, -70, 0)}, .5)
    m['rise'] = act(1.5, {**wig(.5), ('root', P): lambda t: (0, -70 * (1 - ease(t, 0, .3)) + 16 * hump(t, .15, .4, .75), 0), ('root', R): lambda t: (-40 * hold(t, 0, .25, .5, .8), 0, 0), paw: lambda t: (-70 * hold(t, 0, .2, .5, .8), 0, 0), ('jaw', R): lambda t: (30 * hump(t, 0, .35, .8), 0, 0)})
    m['rush'] = clip(.4, True, {('body', R): lambda t: (4, 0, 5 * S(t * TAU / .4)), ('body', P): lambda t: (0, 1.6 * abs(S(t * TAU / .4)), 0), **{(l, R): (lambda o: lambda t: (44 * S(t * TAU / .4 + o), 0, 0))(o) for l, o in (('leg_fl', 0), ('leg_fr', math.pi), ('leg_bl', math.pi), ('leg_br', 0))}, ('head', R): lambda t: (10, 0, 0), ('nose', Z): lambda t: (.6, .6, 1)}, .05)
    m['dazed'] = act(2.4, {('root', R): lambda t: (0, 0, 64 * hold(t, .05, .4, 1.9, 2.3)), ('root', P): lambda t: (0, 8 * hump(t, 0, .2, .5) + 2 * hold(t, .1, .4, 1.9, 2.3), 0), **{(l, R): (lambda o: lambda t: (26 * S(t * 15 + o) * hold(t, .2, .5, 1.8, 2.2), 0, 0))(o) for l, o in (('leg_fl', 0), ('leg_fr', 2), ('leg_bl', 3), ('leg_br', 5))}, ('head', R): lambda t: (0, 0, 14 * S(t * 7) * hold(t, .2, .5, 1.8, 2.2)), ('nose', R): lambda t: (0, 0, 40 * S(t * 9) * hold(t, .1, .4, 1.8, 2.2))})
    m['death'] = act(3, {('root', R): lambda t: (0, 0, 180 * ease(t, .1, .8)), ('root', P): lambda t: (0, 34 * ease(t, .1, .6) + 8 * hump(t, .05, .35, .8), 0), **{(l, R): (lambda o: lambda t: (30 * S(t * 16 + o) * hold(t, .6, .9, 1.6, 2.4), 0, 0))(o) for l, o in (('leg_fl', 0), ('leg_fr', 2), ('leg_bl', 3), ('leg_br', 5))}, ('nose', Z): lambda t: (1 - .6 * ease(t, 1.5, 2.6),) * 3, ('body', Z): lambda t: (max(.02, 1 - ease(t, 2.6, 3)),) * 3})
    return a, m

# ---------------------------------------------------------------- Peekaboo: a statue that only moves while nobody looks
def peekaboo():
    a = Sculpt({'stone': ('plate', ramp('1a1b20 2c2e35 42454e 5b5f69 777c86 969ca4 babfc4')), 'dark': ('plate', ramp('0d0e12 191b20 282b32 3a3e47 50555f')), 'moss': ('leaf', ramp('12241c 1d3a2a 2c5a3c 428052 68a86e 9ccc92')),
                'glow': ('glow', ramp('0c6a78 18a8b0 48e0d8 a0fff0 f0fffa')), 'eye': ('glow', ramp('28b8b8 7cf4e4 d8fff6 ffffff')), 'mouth': ('plate', ramp('020305 06080c 0c1016 141a22')), 'tooth': ('horn', ramp('4a4c50 74777a a2a5a4 cfd0ca f0f0e6')), 'claw': ('horn', ramp('121318 24262d 3c3f48 5c606a 868b94 b4b8be'))})
    a.bone('root'); a.bone('hips', 'root', (0, 22, 0)); a.bone('body', 'hips', (0, 24, 0)); a.bone('head', 'body', (0, 48, -3)); a.bone('jaw', 'head', (0, 49, -4)); a.bone('tail', 'hips', (0, 20, 5)); a.bone('tail2', 'tail', (0, 10, 16)); a.bone('wing_{s}', 'body', (5, 44, 7)); a.bone('wing_{s}_tip', 'wing_{s}', (18, 55, 13))
    for n, par, x, y, z in (('leg_{s}', 'root', 6, 22, 0), ('leg_{s}_low', 'leg_{s}', 8.6, 13, -6), ('leg_{s}_foot', 'leg_{s}_low', 8.6, 4, 2), ('arm_{s}', 'body', 11, 43, 0), ('arm_{s}_low', 'arm_{s}', 17, 32, 1)): a.bone(n, par, (x, y, z))
    # Carved legs bent like a goat's, a plinth's worth of chips still on the feet.
    a.leg('leg_{s}', (6, 24, 1), (8.6, 12, -5), 9, 10, 'stone', .6); a.leg('leg_{s}_low', (8.6, 14, -5), (8.6, 3.4, 2.4), 6.4, 6.6, 'stone', .5, t=-.3); a.box('leg_{s}_low', [5, 11, -9.6], [7.2, 6, 5], 'stone', [-20, 0, 0], t=.6); a.box('leg_{s}_foot', [4, 0, -6], [9.2, 4, 10.6], 'stone', t=-.1)
    [a.horn('leg_{s}_foot', arc((5.6 + i * 3, 2.4, -5.6), (0, .3, -1), (0, -.7, -1), 3, 1.7), 2.5, 1, 'claw') for i in range(3)]; a.horn('leg_{s}_foot', arc((8.6, 3, 4), (0, .2, 1), (0, -.6, 1), 2, 2), 2.2, .9, 'claw')
    a.body('hips', [(0, 22, 4, 15, 9), (0, 22, -4, 15, 10)], 'stone', t=-.2); a.box('hips', [-4, 12.4, -5.4], [8, 9, 1.8], 'stone', [6, 0, 0], t=.5); a.box('hips', [-2.6, 11, -5.9], [5.2, 8, 1.4], 'moss', [6, 0, 0])
    # Chest: blocks fitted together, light in the joints.
    a.leg('body', (0, 47, 0), (0, 34, -.6), 24, 14, 'stone', .6); a.leg('body', (0, 35, -.4), (0, 23, 0), 16, 11, 'stone', .6, t=-.3); a.box('body', [-9.4, 37, -8.4], [8.8, 8.4, 3], 'stone', [5, 4, 2], t=.6); a.box('body', [.6, 37, -8.4], [8.8, 8.4, 3], 'stone', [5, -4, -2], t=.6)
    for i in range(3): a.box('body', [-6 + i * .5, 32.4 - i * 3.6, -6.6], [5.4 - i * .5, 3, 2], 'stone', t=.4, ); a.box('body', [.6, 32.4 - i * 3.6, -6.6], [5.4 - i * .5, 3, 2], 'stone', t=.4)
    a.box('body', [-.6, 24, -7], [1.2, 21, 2], 'glow'); a.box('body', [-9, 35.8, -7], [18, 1, 3], 'glow'); [a.bar('body', p, q, .8, 1, 'glow') for p, q in (((4, 44, -8.5), (7, 40, -8.5)), ((7, 40, -8.5), (5.4, 37.4, -8.5)), ((-6, 45, -8.6), (-4, 41, -8.6)))]
    for x, y, w, r in ((9, 43, 11, -14), (11, 46.4, 8, -24)): a.box('body', [x - 3, y, -6.6], [w, 4, 13.4], 'stone', [0, 0, r], [x, y, 0], both=True, t=.6)
    for x, y, z, w, h, l in ((-15, 47.6, -4, 9, 3, 9), (4, 47.6, -1, 7, 2.6, 6), (-9, 30, 4.4, 7, 9, 2.6)): a.leaves('body', [x, y, z], [w, h, l], 'moss', t=.3)
    for i in range(6): a.horn('body', arc((0, 46 - i * 4, 6), (0, .6, 1), (0, 1, .7), 2, 2 - i * .1), 2.8, 1, 'claw')
    # Wings folded small, too heavy to fly with.
    a.bar('wing_{s}', (5, 44, 7), (18, 55, 13), 4, 4, 'stone', .6, t=.2); a.horn('wing_{s}_tip', arc((18, 54, 13), (.3, 1, -.2), (.2, 1, -.5), 3, 2), 2.6, 1, 'claw')
    for i, (q, l) in enumerate((((24, 38, 20), 1), ((18, 30, 20), 1), ((11, 28, 16), 1))): a.bar('wing_{s}_tip', (18, 54.6, 13), q, 2.6 - i * .3, 2.6 - i * .3, 'stone', .4, t=.3)
    a.box('wing_{s}', [7, 31, 11.4], [9, 17, 1], 'dark', [8, -20, 12], t=.6); a.box('wing_{s}_tip', [14.6, 32, 16], [7.6, 20, 1], 'dark', [8, -24, 10], t=1)
    # Head: horned, a grin far too wide, eyes that are only holes with a light behind them.
    a.leg('head', (0, 50, -2), (0, 45, -1), 9, 9, 'stone', .5, t=-.6); a.leg('head', (0, 63, -3), (0, 52, -4), 16, 15, 'stone', .6, t=.1); a.box('head', [-6.6, 51.4, -11.4], [13.2, 5, 2.2], 'mouth'); a.box('head', [-8.6, 61, -12.6], [17.2, 3.4, 7], 'stone', [10, 0, 0], t=.9); a.box('head', [-1.8, 56, -13.4], [3.6, 5, 3], 'stone', [-8, 0, 0], t=.8)
    a.box('head', [2.2, 57, -11.9], [5, 3.6, 1.6], 'eye', [0, 0, -10], both=True); a.box('head', [1.7, 56.4, -11.6], [6, 4.8, 1.6], 'mouth', [0, 0, -10], both=True); a.box('head', [6.4, 52, -10.6], [3, 7, 6], 'stone', [0, 14, 0], both=True, t=.4)
    for i in range(6): a.horn('head', [(-5.5 + i * 2.2, 57, -11.5), (-5.5 + i * 2.2, 55, -11.9), (-5.5 + i * 2.2, 53.6 - (i % 2) * .5, -11.7)], 1.9, .7, 'tooth')
    a.box('jaw', [-7, 46.8, -12], [14, 3.4, 10], 'stone', t=.3); a.box('jaw', [-5.6, 49.8, -11.2], [11.2, 1, 8], 'mouth'); a.box('jaw', [-3, 44.6, -12.6], [6, 3.6, 4], 'stone', [10, 0, 0], t=.7)
    for i in range(5): a.horn('jaw', [(-4.6 + i * 2.3, 49.6, -11.3), (-4.6 + i * 2.3, 51.4, -11.7), (-4.6 + i * 2.3, 52.6 + (i % 2) * .5, -11.5)], 1.8, .7, 'tooth')
    a.horn('head', arc((6, 63, -4), (1, .6, .2), (-.3, 1, -.5), 6, 2.9), 5, 1.5, 'claw', both=True); a.horn('head', arc((8, 57, -2), (1, .3, .5), (.5, .8, 1), 3, 2.6), 3.6, 1, 'stone', both=True); a.leaves('head', [-5, 64, -5], [8, 2.6, 8], 'moss', t=.4)
    # Arms long enough to cover its own eyes.
    a.leg('arm_{s}', (12, 46, 0), (17, 32, 1), 9, 9.4, 'stone', .6, t=.1); a.box('arm_{s}', [13.4, 33.6, -4.4], [8.4, 3, 9], 'glow', [0, 0, 14]); a.leg('arm_{s}_low', (17, 33, 1), (18, 17, -2), 8.4, 9, 'stone', .5); a.box('arm_{s}_low', [13.6, 20, -7.4], [9, 7, 10], 'stone', [4, 0, 3], t=.6); a.box('arm_{s}_low', [14, 10.6, -6.6], [8, 7, 8], 'stone', t=.2)
    for i in range(4): a.horn('arm_{s}_low', arc((15 + i * 2.1, 11.6, -5), (0, -1, -.3), (0, -1, .5), 4, 2.5), 2.1, .9, 'claw')
    a.horn('arm_{s}_low', arc((14, 14.6, -5), (-.8, -.6, -.7), (.1, -1, -.2), 3, 2), 2, .9, 'claw')
    a.body('tail', [(0, 20, 4, 7, 7), (0, 10, 16, 5, 5)], 'stone'); a.body('tail2', [(0, 10, 15, 4.6, 4.6), (0, 6, 28, 3, 3)], 'stone'); shard(a, 'tail2', (0, 6, 27), (0, .3, 1), 9, 5, 'claw')
    # Poses. The face is hidden while it waits; the wide-open one is the last thing you see.
    u = TAU / 4; L, LL = ('arm_{s}', R), ('arm_{s}_low', R)
    H, HL = (-58, 20.5, -4.4), (-62, 0, 114); cover = {L: lambda t: H, LL: lambda t: HL, ('head', R): lambda t: (16, 0, 0), ('wing_{s}', R): lambda t: (0, -14, 0)}
    w = TAU / .7
    run = {('leg_l', R): lambda t: (44 * S(w * t), 0, 0), ('leg_r', R): lambda t: (-44 * S(w * t), 0, 0), ('leg_l_low', R): lambda t: (44 * max(0, -C(w * t)), 0, 0), ('leg_r_low', R): lambda t: (44 * max(0, C(w * t)), 0, 0), ('body', R): lambda t: (26 + 3 * S(2 * w * t), 8 * S(w * t), 0), ('hips', P): lambda t: (0, -2 + 1.6 * S(2 * w * t), 0), ('head', R): lambda t: (-20, 0, 12 * S(w * t / 1)), L: lambda t: (-70 + 8 * S(w * t), 0, 16), LL: lambda t: (-44, 0, 0), ('jaw', R): lambda t: (20, 0, 0), ('tail', R): lambda t: (30, 12 * S(w * t), 0), ('wing_{s}', R): lambda t: (0, 24, -20)}
    b = lambda t: ease(t, .25, .5)
    m = {'hide': clip(1, True, cover, .5), 'peek': act(.8, {L: lambda t: (H[0], H[1] - 26 * hold(t, .1, .2, .6, .8), H[2]), LL: lambda t: HL, ('head', R): lambda t: (16 - 8 * hold(t, .1, .2, .6, .8), 0, 14 * hold(t, .1, .2, .6, .8)), ('wing_{s}', R): lambda t: (0, -14, 0)}),
         'idle': clip(4, True, {('body', R): lambda t: (3 + S(u * t), 0, 0), ('head', R): lambda t: (6, 5 * S(u * t), 9 * S(u * t + 1)), L: lambda t: (-8 - 4 * S(u * t), 0, 6), LL: lambda t: (-24, 0, 0), ('jaw', R): lambda t: (6 + 3 * S(u * t), 0, 0), ('tail', R): lambda t: (0, 10 * S(u * t), 0), ('tail2', R): lambda t: (0, 14 * S(u * t - .7), 0)}, .2),
         'walk': clip(.7, True, run, .07),
         # cover, then BOO
         'boo': act(1.5, {L: lambda t: (H[0] - 104 * b(t) + 130 * hump(t, .66, .85, 1.45), H[1] * (1 - b(t)), H[2] + 62 * b(t) * (1 - ease(t, .68, .84))), LL: lambda t: (HL[0] + 50 * b(t), 0, HL[2] * (1 - b(t))), ('head', R): lambda t: (16 - 30 * b(t) + 26 * hump(t, .66, .85, 1.45), 0, 0), ('jaw', R): lambda t: (52 * hold(t, .25, .45, 1.1, 1.4), 0, 0), ('body', R): lambda t: (-14 * hold(t, .25, .5, .62, .8) + 30 * hump(t, .66, .85, 1.45), 0, 0), ('wing_{s}', R): lambda t: (0, -14 + 50 * b(t), -40 * b(t)), ('wing_{s}_tip', R): lambda t: (0, 0, -30 * b(t))}),
         'swipe': act(1.2, {('arm_r', R): lambda t: (-120 * hump(t, 0, .45, .7) - 20 * hump(t, .5, .7, 1.1), 40 * hump(t, .5, .68, 1.1), -30 * hump(t, 0, .45, .7)), ('arm_r_low', R): lambda t: (-40 * hump(t, 0, .4, .6), 0, 0), ('body', R): lambda t: (8 * hump(t, .5, .7, 1.1), -26 * hump(t, 0, .45, .65) + 34 * hump(t, .5, .7, 1.1), 0), ('jaw', R): lambda t: (30 * hump(t, .2, .6, 1), 0, 0)}),
         'slam': act(1.6, {L: lambda t: (-165 * hold(t, .05, .6, .8, .95) - 40 * hump(t, .8, .95, 1.5), 0, 10 * hold(t, .05, .6, .8, .95)), ('body', R): lambda t: (-16 * hold(t, .05, .6, .8, .92) + 40 * hump(t, .82, .96, 1.5), 0, 0), ('hips', P): lambda t: (0, -5 * hump(t, .82, .96, 1.5), 0), ('jaw', R): lambda t: (34 * hold(t, .3, .6, 1, 1.4), 0, 0), ('wing_{s}', R): lambda t: (0, 20 * hold(t, .05, .6, .8, 1), -30 * hold(t, .05, .6, .8, 1))}),
         # caught out: it was seen moving
         'caught': act(4, {L: lambda t: (-160 * hold(t, 0, .12, 3.4, 3.9) + 10 * S(t * 30) * hold(t, 0, .12, 3.4, 3.9), 0, 30 * hold(t, 0, .12, 3.4, 3.9)), ('head', R): lambda t: (-14 * hold(t, 0, .12, 3.4, 3.9), 16 * S(t * 12) * hold(t, 0, .2, 3.2, 3.8), 0), ('jaw', R): lambda t: (44 * hold(t, 0, .1, 3.3, 3.8), 0, 0), ('body', R): lambda t: (-12 * hold(t, 0, .12, 3.4, 3.9), 3 * S(t * 32) * hold(t, 0, .1, 3.3, 3.8), 0), ('leg_l', R): lambda t: (10 * S(t * 20) * hold(t, 0, .1, 3.3, 3.8), 0, 0), ('leg_r', R): lambda t: (-10 * S(t * 20) * hold(t, 0, .1, 3.3, 3.8), 0, 0)}),
         'death': act(3, {('body', R): lambda t: (50 * ease(t, .6, 1.4), 20 * ease(t, .6, 1.2), 30 * ease(t, .8, 1.4)), ('hips', P): lambda t: (0, -20 * ease(t, .5, 1.3), 0), ('leg_{s}', R): lambda t: (-60 * ease(t, .5, 1.3), 0, 20 * ease(t, .5, 1.3)), L: lambda t: (-30 * ease(t, .2, .8), 0, 50 * ease(t, .4, 1.2)), ('head', R): lambda t: (50 * ease(t, .9, 1.3), 0, 60 * ease(t, .9, 1.5)), ('head', P): lambda t: (0, -16 * ease(t, .9, 1.4), -12 * ease(t, .9, 1.4)), ('wing_{s}', P): lambda t: (16 * ease(t, .6, 1.3), -30 * ease(t, .6, 1.2), 6 * ease(t, .6, 1.2))})}
    return a, m

# ---------------------------------------------------------------- Hothead: a toad with a volcano for a back and no patience
def hothead():
    a = Sculpt({'skin': ('scale', ramp('1a0f0e 2f1a17 4a2a22 6b3f30 8f5a42 b57e5c d9aa80')), 'rock': ('plate', ramp('100d10 1f1a1e 322b30 4a4146 675c60 887c7e b0a4a2')), 'belly': ('plate', ramp('6a2c14 94481e c07030 e09a4c f4c47c ffe6b4')), 'sac': ('glow', ramp('b02c04 e05408 ff8420 ffb444 ffe080 fff8d0')), 'lava': ('glow', ramp('a02404 dc4c08 ff8418 ffc040 fff0a0')),
                'mouth': ('plate', ramp('2c0a0c 541418 882a2a b84c44 dc8070')), 'tongue': ('plate', ramp('7a1828 aa2c3c d85058 f48880 ffc0b0')), 'claw': ('horn', CLAW), 'nose': ('plate', NOSE), 'eye': ('eye', ramp('140602 c03c04 ff9a18 ffd858 fff8c0'))})
    a.bone('root'); a.bone('body', 'root', (0, 12, 6)); a.bone('head', 'body', (0, 20, -10)); a.bone('jaw', 'head', (0, 16, -8)); a.bone('tongue', 'head', (0, 17, -12)); a.bone('heat', 'body', (0, 12, -14)); a.bone('sac', 'heat', (0, 12, -14)); a.bone('crater', 'body', (0, 30, 8)); a.bone('lid_{s}', 'head', (11, 30, -14))
    a.body('body', [(0, 13, 24, 24, 16), (0, 16.6, 12, 40, 27), (0, 16.6, 0, 42, 27), (0, 15, -12, 34, 21)], 'skin'); a.box('body', [-16, 1.6, -14], [32, 5, 32], 'belly', t=-.6); a.box('body', [-19, 4, -8], [38, 4, 24], 'skin', t=-.8)
    # The mountain: rings of rock up to a crater with lava in it, and streams that found their way down.
    for i, (y, w, l, t) in enumerate(((25, 38, 34, -.1), (29, 31, 28, .1), (33.4, 24, 22, .3), (37.6, 18, 17, .5))): a.leg('crater', (0, y + 2.8, 7), (0, y - 2.6, 7), w, l, 'rock', .1, t=t)
    for i in range(9):
        g = i * TAU / 9 + .2; h = (5, 3.4, 4.4)[i % 3]; a.horn('crater', [(7.6 * S(g), 38, 7 + 7 * C(g)), (8.4 * S(g), 38 + h * .6, 7 + 7.8 * C(g)), (7.4 * S(g), 38 + h + 1, 7 + 6.8 * C(g))], 5, 3, 'rock', t=.5)
    a.box('crater', [-6, 39.6, 1.4], [12, 1.8, 11.4], 'lava', [0, 45, 0]); a.box('crater', [-6, 39.5, 1.4], [12, 1.8, 11.4], 'lava')
    for pts, w in ((((3, 41, -1), (5, 35.6, -4.6), (4, 31.6, -7.8), (8, 27, -10.6), (9, 21.6, -11.4)), 2.6), (((-5, 41, 1), (-11, 35, 1), (-14.4, 31, 3), (-18.4, 27, 4), (-21.6, 20, 6), (-21.8, 13, 7)), 3), (((7, 41, 9), (11.6, 35, 12), (15, 31, 12), (18, 26, 14), (21, 19, 12)), 2.4), (((-2, 41, 14), (-3, 35, 18), (-5, 30, 21), (-4, 25, 24.4)), 2.8)): [a.bar('crater', p, q, w, 1.8, 'lava', .5) for p, q in zip(pts, pts[1:])]
    for x, y, z, s in ((19, 20, -4, 5), (21, 15, 2, 4.4), (16, 24, -8, 4), (20, 11, 12, 4.6), (12, 18, 23, 4.6), (21, 20, 10, 4)): a.box('body', [x - s / 2, y - s / 2, z - s / 2], [s, s, s], 'skin', [20 * x, 45, 30], both=True, t=.7); a.box('body', [x - s * .1, y - s * .2, z - s * .2], [s * .6, s * .4, s * .4], 'lava', [20 * x, 45, 30], both=True)
    # Head: wider than it is long, a mouth from side to side.
    a.body('head', [(0, 21, -8, 36, 13), (0, 21, -17, 34, 12), (0, 20, -25, 24, 8)], 'skin', t=.2); a.box('head', [-15, 15.4, -25], [30, 1.6, 16], 'mouth'); a.box('head', [-9, 26, -22], [18, 2.4, 12], 'rock', [8, 0, 0], t=.6)
    a.leg('head', (11.4, 31, -14), (11.4, 24, -14), 9.6, 10, 'skin', .4, both=True, t=.4); a.box('head', [7.6, 26.6, -20.4], [7.6, 5.4, 3], 'eye', [0, -12, 0], both=True); a.box('lid_{s}', [5.8, 30.6, -20.8], [11, 3, 13], 'rock', [6, -8, 14], both=False, t=.7)
    a.horn('head', arc((11, 33, -10), (.2, 1, .2), (.1, .6, 1), 3, 2.6), 3.4, 1.2, 'rock', both=True); a.box('head', [2.4, 21.6, -29.4], [2.2, 1.6, 1.4], 'nose', both=True); a.body('head', [(0, 20, -24, 20, 7), (0, 19.4, -29, 11, 5)], 'skin', t=.5)
    a.body('jaw', [(0, 13, -8, 34, 5), (0, 12.8, -17, 32, 4.6), (0, 13, -26, 18, 3.6)], 'belly', t=-.3); a.box('jaw', [-14.6, 14.6, -25], [29.2, 1.2, 16], 'mouth', t=-.5); [a.horn('jaw', [(x, 15, z), (x + .4, 17, z), (x, 18.6, z)], 2.2, .9, 'claw', both=True, t=1.4) for x, z in ((12.6, -20), (8, -25))]
    a.bar('tongue', (0, 16.6, -12), (0, 16.6, -23), 8, 1.8, 'tongue', .2); a.box('tongue', [-5, 15.6, -25.4], [10, 2.6, 4], 'tongue', t=.6)
    for y, w, l, t in ((14, 26, 10, 0), (9.6, 29, 13, .2), (5.4, 23, 10, -.3)): a.leg('sac', (0, y + 2.6, -18), (0, y - 2.4, -18), w, l, 'sac', .1, t=t)
    [a.bar('sac', (x, 13, -25 + abs(x) * .18), (x * 1.1, 5, -24.6 + abs(x) * .18), 1.2, .8, 'belly', .2, t=-1) for x in (-9, -4.4, 0, 4.4, 9)]
    # Legs: short props in front, great folded springs behind.
    a.bone('leg_f{s}', 'body', (16, 13, -9)); a.bone('leg_f{s}_low', 'leg_f{s}', (23, 8, -11)); a.leg('leg_f{s}', (15, 15, -9), (23, 8, -11), 10, 11, 'skin'); a.leg('leg_f{s}_low', (23, 9.4, -11), (22, 1.8, -14), 7.4, 8, 'skin'); a.box('leg_f{s}_low', [17, 0, -22], [11, 2.8, 11], 'skin', [0, -12, 0], t=-.2); [a.horn('leg_f{s}_low', arc((18 + i * 3.4, 1.6, -21 + i * .5), (.1 * (i - 1), .1, -1), (.2 * (i - 1), -.3, -1), 3, 2), 2.4, 1.3, 'rock') for i in range(4)]
    a.bone('leg_b{s}', 'body', (17, 12, 14)); a.bone('leg_b{s}_low', 'leg_b{s}', (27, 18, 2)); a.bone('leg_b{s}_foot', 'leg_b{s}_low', (27, 3, 16)); a.leg('leg_b{s}', (18, 9, 17), (26, 18, 4), 13, 15, 'skin', 2); a.box('leg_b{s}', [22, 15, -1], [9, 7, 11], 'rock', [20, 0, -16], t=.5); a.leg('leg_b{s}_low', (27, 18, 2), (26, 3, 17), 8, 8, 'skin'); a.box('leg_b{s}_foot', [20, 0, 0], [12, 3, 20], 'skin', [0, -14, 0], (26, 1, 16), t=-.2); [a.horn('leg_b{s}_foot', arc((23 + i * 3.6, 1.6, .6 + i * .4), (.1 * i, .1, -1), (.15 * i, -.2, -1), 3, 2.4), 2.6, 1.3, 'rock') for i in range(4)]
    u, w = TAU / 2.6, TAU / .8; SAC, CR = ('sac', Z), ('crater', Z); gulp = lambda t, k=1: (1 + .05 * k * S(u * t), 1 + .07 * k * S(u * t), 1 + .1 * k * S(u * t))
    thump = lambda t: abs(S(w * t / 2))
    legs_up = lambda f: {('leg_b{s}', R): lambda t: (46 * f(t), 0, 0), ('leg_b{s}_low', R): lambda t: (-92 * f(t), 0, 0), ('leg_b{s}_foot', R): lambda t: (60 * f(t), 0, 0), ('leg_f{s}', R): lambda t: (34 * f(t), 0, 0)}
    air = lambda t: hold(t, .5, .62, .95, 1.1)
    m = {'idle': clip(2.6, True, {SAC: gulp, ('body', P): lambda t: (0, .5 * S(u * t), 0), ('head', R): lambda t: (1.4 * S(u * t), 0, 0), ('lid_{s}', P): lambda t: (0, -3.4 * hump(t, 1.9, 2, 2.1), 0), CR: lambda t: (1, 1 + .02 * S(u * t), 1)}, .1),
         'walk': clip(.8, True, {('root', P): lambda t: (0, 7 * max(0, S(w * t)), 0), ('body', R): lambda t: (-9 * S(w * t + .6), 0, 0), **legs_up(lambda t: .6 * max(0, S(w * t + .3))), SAC: gulp}, .08),
         'tongue': act(1.6, {('head', R): lambda t: (-14 * hump(t, 0, .6, .8), 0, 0), ('jaw', R): lambda t: (30 * hold(t, .4, .65, 1.2, 1.5), 0, 0), ('tongue', Z): lambda t: (1, 1, 1 + 11 * hump(t, .66, .84, 1.25)), ('body', P): lambda t: (0, -2 * hump(t, .1, .6, .8), 3 * hump(t, .1, .6, .8) - 3 * hump(t, .66, .84, 1.3)), SAC: gulp}),
         'hop': act(1.7, {('body', P): lambda t: (0, -6 * hump(t, 0, .42, .56) - 5 * hump(t, 1.05, 1.2, 1.6), 0), ('body', R): lambda t: (-18 * hump(t, .45, .6, .8) + 12 * hump(t, .85, 1.05, 1.5), 0, 0), **legs_up(air), ('jaw', R): lambda t: (16 * air(t), 0, 0)}),
         'spit': act(1.6, {('head', R): lambda t: (-34 * hold(t, .2, .6, 1.2, 1.5), 0, 0), ('jaw', R): lambda t: (36 * hold(t, .45, .6, 1.2, 1.5), 0, 0), SAC: lambda t: (1 + .3 * hump(t, .1, .55, .8), 1 + .3 * hump(t, .1, .55, .8), 1 + .4 * hump(t, .1, .55, .8)), CR: lambda t: (1, 1 + .06 * abs(S(t * 16)) * hold(t, .5, .6, 1.2, 1.4), 1)}),
         'vent': act(2.4, {SAC: lambda t: (1 - .3 * hold(t, .3, 1, 1.9, 2.3), 1 - .3 * hold(t, .3, 1, 1.9, 2.3), 1 - .5 * hold(t, .3, 1, 1.9, 2.3)), ('lid_{s}', P): lambda t: (0, -3.4 * hold(t, .2, .5, 1.9, 2.2), 0), ('body', P): lambda t: (0, -3 * hold(t, .2, .8, 1.9, 2.3), 0), ('head', R): lambda t: (-10 * hold(t, .2, .6, 1.9, 2.3), 0, 0), ('jaw', R): lambda t: (12 * hold(t, .3, .6, 1.9, 2.3), 0, 0)}),
         'blow': act(3, {SAC: lambda t: (1 + .55 * hold(t, 0, 1.4, 1.5, 1.7),) * 2 + (1 + .8 * hold(t, 0, 1.4, 1.5, 1.7),), ('root', R): lambda t: (0, 0, 3 * S(t * 44) * ease(t, .2, 1.3) * (1 - ease(t, 1.5, 1.7))), ('body', P): lambda t: (0, -5 * hold(t, .1, 1.3, 1.5, 1.6) + 12 * hump(t, 1.5, 1.66, 2.2), 0), CR: lambda t: (1 + .1 * hold(t, .3, 1.4, 1.5, 1.7), 1 - .25 * hold(t, .3, 1.4, 1.5, 1.6) + .4 * hump(t, 1.5, 1.64, 2.2), 1 + .1 * hold(t, .3, 1.4, 1.5, 1.7)), ('head', R): lambda t: (-20 * hold(t, 1.4, 1.6, 2.2, 2.8), 0, 0), ('jaw', R): lambda t: (40 * hold(t, 1.45, 1.6, 2.2, 2.8), 0, 0), ('lid_{s}', P): lambda t: (0, 3 * hold(t, .4, 1.2, 1.6, 2), 0)}),
         'death': act(3, {SAC: lambda t: (1 + .6 * hump(t, 0, .7, .9) - .5 * ease(t, .9, 1.4),) * 3, ('body', P): lambda t: (0, -7 * ease(t, .9, 1.4), 0), ('leg_{s}', R): lambda t: (0, 0, 0), ('leg_f{s}', R): lambda t: (0, 0, 50 * ease(t, .9, 1.5)), ('leg_b{s}', R): lambda t: (30 * ease(t, .9, 1.5), 0, 20 * ease(t, .9, 1.5)), ('tongue', Z): lambda t: (1, 1, 1 + 2 * ease(t, 1, 1.6)), ('jaw', R): lambda t: (14 * ease(t, 1, 1.5), 0, 0), ('tongue', R): lambda t: (16 * ease(t, 1, 1.6), 0, 0), ('lid_{s}', P): lambda t: (0, -4 * ease(t, 1.2, 1.6), 0), ('root', Z): lambda t: (max(.02, 1 - ease(t, 2.6, 3)),) * 3})}
    m['death']['bones'] = {b: v for b, v in m['death']['bones'].items() if b not in ('leg_l', 'leg_r')}
    return a, m

# ---------------------------------------------------------------- Loan Shark: swims through netherrack, lends pain, collects
def loan_shark():
    a = Sculpt({'skin': ('scale', ramp('1c0810 34101a 521a26 742a34 984444 ba6a5c dc9c84')), 'belly': ('plate', ramp('6a4a44 937066 b89888 d8bea8 f0dec8 fcf4e4')), 'fin': ('plate', ramp('14060c 280c16 421620 60242c 823c3c a45e52')), 'gum': ('plate', ramp('2e060c 560e18 842430 b04848 d87c70')),
                'gold': ('plate', ramp('6a3c08 a06414 d8981c f8c83c ffe880 fffad0')), 'tooth': ('horn', IVORY), 'felt': ('plate', ramp('08080c 121218 1e1e28 2e2e3a 444452')), 'band': ('plate', ramp('4a0c34 7a1a54 ac347a dc68a4 f8b0d0')), 'eye': ('eye', ramp('1c0c00 a86408 ffc83c ffe890 fffbd8')), 'lava': ('glow', ramp('a02404 dc4c08 ff8418 ffc040 fff0a0')), 'nose': ('plate', NOSE), 'glass': ('glow', ramp('2c8a48 58c468 98f098 d8ffd0'))})
    zs = (-20, -6, 8, 22, 34, 46); ws = (22, 27, 26, 19, 11, 6); hs = (20, 26, 25, 18, 11, 7); y = 20
    a.bone('root'); a.bone('body', 'root', (0, y, 0)); a.bone('seg1', 'body', (0, y, 8)); a.bone('seg2', 'seg1', (0, y, 22)); a.bone('tail', 'seg2', (0, y, 34)); a.bone('fluke', 'tail', (0, y, 46)); a.bone('head', 'body', (0, y, -18)); a.bone('jaw', 'head', (0, 15, -22)); a.bone('fin', 'body', (0, 32, 2)); a.bone('hat', 'head', (2, 31, -28)); a.bone('chain', 'body', (0, 20, -12))
    for i, b in enumerate(('body', 'body', 'seg1', 'seg2', 'tail')):
        p, q = (0, y, zs[i]), (0, y, zs[i + 1]); a.body(b, [(*p, ws[i], hs[i]), (*q, ws[i + 1], hs[i + 1])], 'skin'); w, h, l = (ws[i] + ws[i + 1]) / 2, (hs[i] + hs[i + 1]) / 2, zs[i + 1] - zs[i]
        a.bar(b, (0, y - h * .36, zs[i]), (0, y - h * .36, zs[i + 1]), w * .74, h * .36, 'belly', .4)
        for k in range(2): a.box(b, [-w * .22, y + h * .5 - 1, zs[i] + l * k / 2], [w * .44, 1.8, l / 2 + 1.6], 'fin', [6, 0, 0], t=.3)
    for i in range(4): a.box('body', [12.2, 15, -15 + i * 3.4], [1.6, 11, 1.4], 'lava', [-14, 0, 0], both=True)
    for x, yy, z, l, r in ((13.4, 27, 2, 9, 30), (13, 23, 12, 7, -20), (11, 28, 20, 6, 14)): a.box('body' if z < 8 else 'seg1', [x - .8, yy, z], [1.4, 1.2, l], 'belly', [r, 0, 0], both=False, t=-1)       # old scars
    # The fin that is all you see of it, notched and ringed with gold.
    a.horn('fin', [(0, 30, 3.4), (0, 38, 7), (0, 45, 11), (0, 51, 16), (0, 54, 20)], 3, 1.6, 'fin', flat=1, t=.5)
    for i, (z0, z1, y0, y1) in enumerate(((-3, 18, 31, 36), (1, 19, 35, 40), (5, 20, 39, 44), (9, 20, 43, 48), (13, 21, 47, 51.6))): a.box('fin', [-1.1 - i * .07, y0, z0], [2.2 + i * .14, y1 - y0 + .6, z1 - z0 - (3 if i == 1 else 0)], 'fin', t=.1 * i)
    ring(a, 'fin', (0, 40, 15.6), 2.4, 1, 'gold', 8, 'x')
    a.bone('pec_{s}', 'body', (12, 14, -6)); a.bone('pec_{s}_tip', 'pec_{s}', (22, 9, 1))
    for b, p, q, w, l in (('pec_{s}', (11, 14, -7), (22, 9, -1), 2.6, 12), ('pec_{s}_tip', (22, 9, -1), (33, 5, 8), 1.8, 8)):
        for k in range(3): c = lerp(p, q, k / 3); d = lerp(p, q, (k + 1) / 3); m = [(c[i] + d[i]) / 2 for i in range(3)]; a.box(b, [m[0] - 2.6, m[1] - w / 2, m[2]], [5.4, w, l - k * 1.1], 'fin', [0, 12, -24], t=.2 * (k % 2)); a.bar(b, c, d, w + .8, w + .8, 'skin', .4)
    # Tail fin, upright, upper half longer.
    a.horn('fluke', [(0, 20, 44), (0, 29, 51), (0, 38, 58), (0, 44, 64)], 5, 1.6, 'fin', flat=1); a.horn('fluke', [(0, 20, 44), (0, 12, 50), (0, 5, 55)], 4.4, 1.6, 'fin')
    for y0, h, z0, l in ((20, 6, 47, 6), (25, 6, 50, 7), (30.6, 6, 54, 7), (36, 5, 58, 6), (13, 7, 47, 6), (7, 6, 51, 5)): a.box('fluke', [-.8, y0, z0], [1.6, h, l], 'fin', t=-.2)
    # Head: blunt snout, brow like a bouncer, a mouth of ivory and gold.
    a.body('head', [(0, 20.6, -16, 23, 20), (0, 21.6, -28, 21, 16), (0, 22.4, -40, 13, 10)], 'skin', t=.1); a.body('head', [(0, 22.6, -38, 12, 9), (0, 23, -46, 7, 5)], 'skin', t=.2); a.box('head', [-8.6, 14.6, -41], [17.2, 2, 23], 'gum')
    a.box('head', [2, 20.6, -46.6], [2, 1.4, 1.2], 'nose', [0, -14, 0], both=True); a.box('head', [7.8, 23.6, -33.4], [2.6, 3.4, 4], 'eye', [0, -12, 0], both=True); a.box('head', [7.2, 26.6, -34.4], [4, 2, 7], 'fin', [14, -12, 0], both=True, t=.8); a.box('head', [7, 22.6, -32.8], [3, 5.4, 5], 'nose', [0, -12, 0], both=True, t=-1)
    for i in range(8):
        z = -40.4 + i * 2.7; x = 5.4 + i * .5; l = (3.8, 5, 4, 5, 3.6, 4.4, 3.4, 3)[i]; gold = i in (1, 5); a.horn('head', [(x, 15.6, z), (x + .3, 15.6 - l * .6, z), (x - .1, 15.6 - l, z + .3)], 2.4, .8, 'gold' if gold else 'tooth', both=True, t=.5)
    for x, m in ((1.5, 'gold'), (4, 'tooth')): a.horn('head', [(x, 16, -41), (x, 13.4, -41.6), (x, 11, -41)], 2.3, .9, m, both=True, t=.6)
    a.body('jaw', [(0, 11, -20, 19, 6), (0, 9.6, -30, 17, 5), (0, 10, -38, 11, 3.6)], 'belly', t=-.2); a.box('jaw', [-7, 12.4, -37.6], [14, 1.2, 17], 'gum', t=-.4); a.bar('jaw', (0, 13.4, -22), (0, 13.6, -34), 7, 1.8, 'gum', t=1.4)
    for i in range(7): z = -37 + i * 2.5; x = 4.8 + i * .6; l = (4.4, 3.4, 4.6, 3.2, 4, 3, 3)[i]; a.horn('jaw', [(x, 12.4, z), (x + .4, 12.4 + l * .6, z), (x + .1, 12.4 + l, z + .3)], 2.1, .7, 'gold' if i == 2 else 'tooth', both=True, t=.5)
    # Business dress: a small hat, a monocle, a heavy chain with a coin on it.
    a.leg('hat', (1.6, 32.4, -28), (1.6, 30.6, -28), 17, 17, 'felt', .2, t=.3); a.leg('hat', (1.6, 39.4, -28), (1.6, 32, -28), 11, 11, 'felt', .2, t=.6); a.leg('hat', (1.6, 34.4, -28), (1.6, 32.2, -28), 11.8, 11.8, 'band', 0); a.box('hat', [5.6, 32.6, -34.4], [1, 7, 2.2], 'gold', [-10, 0, -16])
    ring(a, 'head', (10.8, 25.2, -31.6), 3.6, 1, 'gold', 10, 'x'); a.bar('head', (11, 22, -30), (11, 15, -22), .7, .7, 'gold')
    for i in range(18):
        g = (i + .5) * TAU / 18; x, yy = 14 * S(g), 19 - 13.6 * C(g); a.box('chain', [x - 1.8, yy - 1.8, -13.6], [3.6, 3.6, 2.4], 'gold', [0, 0, math.degrees(g) + (45 if i % 2 else 0)], t=.3 * (i % 2))
    a.leg('chain', (0, 4.6, -15.4), (0, 2.4, -15.4), 8, 2.6, 'gold', 2.6); a.box('chain', [-1, .6, -17.6], [2, 6, 1], 'gold', t=-1.6)
    chain = ['seg1', 'seg2', 'tail', 'fluke']; w = TAU / .9; u = TAU / 3; B, H2, J = ('body', R), ('head', R), ('jaw', R)
    def swim(w, k): return {**{(b, R): (lambda i: lambda t: (0, (6 + 3.4 * i) * k * S(w * t - i * .8), 0))(i) for i, b in enumerate(chain)}, H2: lambda t: (0, -5 * k * S(w * t + .5), 0), ('pec_{s}', R): lambda t: (0, 0, 7 * k * S(w * t)), ('hat', R): lambda t: (2 * S(w * t), 0, 3 * S(w * t + 1)), ('chain', R): lambda t: (3 * S(w * t), 0, 0)}
    def leap(length, track): return clip(length, False, {**swim(TAU / .6, 1.1), **track}, .05)
    sink = lambda t: -30
    m = {'idle': clip(3, True, {**swim(u, .5), J: lambda t: (5 + 3 * S(u * t), 0, 0), ('root', P): lambda t: (0, 2 + 1.2 * S(u * t), 0)}, .15), 'walk': clip(.9, True, {**swim(w, 1), ('root', P): lambda t: (0, 2 + S(w * t), 0), J: lambda t: (4, 0, 0)}, .09),
         # only the fin above the ground
         'under': clip(.9, True, {**swim(w, 1), ('root', P): lambda t: (0, sink(t) - 4 + .8 * S(w * t), 0)}, .09),
         'lunge': leap(1.3, {('root', P): lambda t: (0, -34 + 44 * ease(t, 0, .28) + 6 * hump(t, .15, .4, .8) - 10 * ease(t, .8, 1.3), 0), ('root', R): lambda t: (-30 * hold(t, 0, .12, .3, .6) + 10 * hold(t, .5, .8, 1, 1.3), 0, 0), J: lambda t: (52 * hold(t, .05, .25, .45, .55), 0, 0), H2: lambda t: (-20 * hold(t, .05, .25, .45, .55), 0, 0)}),
         'breach': leap(2.2, {('root', P): lambda t: (0, -34 + 34 * ease(t, .1, .45) - 34 * ease(t, 1.75, 2.15), 0), ('root', R): lambda t: (-72 * hold(t, .05, .3, .6, 1.2) + 62 * hold(t, .9, 1.4, 1.8, 2.2), 0, 0), J: lambda t: (36 * hold(t, .2, .4, 1.3, 1.6), 0, 0), ('pec_{s}', R): lambda t: (0, 0, 34 * hold(t, .3, .5, 1.3, 1.6))}),
         'spit': act(1.5, {**swim(u, .5), ('root', P): lambda t: (0, -34 + 38 * hold(t, 0, .35, 1.1, 1.5), 0), ('root', R): lambda t: (-34 * hold(t, .05, .4, 1.1, 1.5), 0, 0), J: lambda t: (44 * hold(t, .5, .62, 1, 1.2), 0, 0), H2: lambda t: (-22 * hump(t, .2, .5, .66) + 14 * hump(t, .55, .7, 1), 0, 0)}),
         'tail': act(1.3, {('root', P): lambda t: (0, -34 + 38 * hold(t, 0, .25, 1, 1.3), 0), ('root', R): lambda t: (0, 380 * ease(t, .35, .85) - 20 * ease(t, .9, 1.2), 0), **{(b, R): (lambda i: lambda t: (0, -(8 + 5 * i) * hold(t, .3, .5, .75, 1), 0))(i) for i, b in enumerate(chain)}}),
         'beached': clip(.7, True, {('root', P): lambda t: (0, -4 + 9 * abs(S(TAU * t / 1.4)), 0), ('root', R): lambda t: (0, 0, 82 + 7 * S(TAU * t / .7)), **{(b, R): (lambda i: lambda t: (0, (14 + 4 * i) * S(TAU * t / .7), 0))(i) for i, b in enumerate(chain)}, J: lambda t: (26 + 14 * S(TAU * t / .35), 0, 0), H2: lambda t: (0, -12 * S(TAU * t / .7), 0), ('hat', P): lambda t: (0, 2 * abs(S(TAU * t / .7)), 0)}, .05),
         'death': act(3, {('root', R): lambda t: (0, 0, 176 * ease(t, .1, .9)), ('root', P): lambda t: (0, 30 * ease(t, .1, .6) + 8 * hump(t, .05, .4, .9) - 46 * ease(t, 1.8, 3), 0), J: lambda t: (24 * ease(t, .8, 1.3), 0, 0), ('hat', P): lambda t: (0, 22 * hump(t, .1, .6, 1.4), 0), **{(b, R): (lambda i: lambda t: (0, 10 * S(t * 12 - i) * (1 - ease(t, .8, 1.6)), 0))(i) for i, b in enumerate(chain)}})}
    return a, m

# ---------------------------------------------------------------- Deja Vu: a cat that walks past twice
def deja_vu():
    a = Sculpt({'fur': ('fur', ramp('08060e 120e1c 1e182e 2e2544 42365e 5e4f80 8672a8')), 'pale': ('fur', ramp('2e2544 48396a 6a5692 9078b8 b8a0dc dccbf4')), 'end': ('plate', ramp('6e6a44 989464 bfba86 dcd8a6 f0eec6 fcfbe4')), 'purpur': ('plate', ramp('4a2a50 6e4474 966499 b986bb d8aed8 f2d6f0')),
                'pearl': ('glow', ramp('1c8c8c 48c8bc 90f0dc d0fff0 ffffff')), 'ring': ('glow', ramp('7c34c0 a85cf0 d094ff ecc8ff ffffff')), 'claw': ('horn', ramp('5a5678 8480a4 b0acca d6d4e8 f6f6ff')), 'nose': ('plate', ramp('1a0a18 341630 5a2c50 8a4c78')), 'eye': ('eye', ramp('02161a 1c8c8c 7cf4dc d4fff0 ffffff')), 'tooth': ('horn', IVORY)})
    a.bone('root'); a.bone('body', 'root', (0, 32, 4)); a.bone('neck', 'body', (0, 36, -14)); a.bone('head', 'neck', (0, 42, -24)); a.bone('jaw', 'head', (0, 38, -28)); a.bone('ear_{s}', 'head', (4.6, 48, -24)); a.bone('halo', 'body', (0, 44, -8)); a.bone('halo2', 'halo', (0, 44, -8))
    a.body('body', [(0, 31, 22, 12, 13), (0, 31, 12, 14, 15), (0, 32, 2, 15, 17), (0, 33.4, -10, 17, 19), (0, 35, -17, 12, 14)], 'fur'); a.bar('body', (0, 23.6, 12), (0, 23.4, -10), 8, 3, 'pale', t=-.5); a.fringe('body', 7.6, 29, -12, 18, 6, 'fur', 6)
    for i, (y, z, w) in enumerate(((41.6, -14, 9), (41.4, -7, 9.6), (40, 0, 8.6), (38.6, 7, 7.6), (37.4, 14, 6.4))): a.box('body', [-w / 2, y, z], [w, 2, 8], 'purpur', [7, 0, 0], t=.4); a.box('body', [-1, y + 1.4, z + 1], [2, 1.2, 5], 'pearl', [7, 0, 0])
    for x, y, z, l, r in ((7.4, 30, -15, 11, 14), (8.6, 25.6, -13.6, 9, 4)): a.box('body', [x, y, z], [2.2, 9, l], 'purpur', [0, 0, r], both=True, t=.3 if y > 28 else -.1); a.box('body', [x + 1.4, y + 3, z + 2], [1.4, 3, l - 4], 'end', [0, 0, r], both=True)
    a.body('neck', [(0, 35, -12, 12, 14), (0, 41, -24, 10, 11)], 'fur'); [a.lock('neck', (x, 36 - abs(x) * .3, -20 + abs(x) * .4), 4, 9, 'pale', [14, x * 9, 0]) for x in (-4, 0, 4)]; ring(a, 'neck', (0, 38.6, -18.4), 7, 1.6, 'end', 10, 'z')
    a.leg('neck', (0, 31.4, -24.6), (0, 30, -24.6), 3.4, 3.4, 'pearl', .8); a.bar('neck', (0, 33.4, -24), (0, 32, -24.6), 1, 1, 'end', .4)
    # Head: lean, high ears with a second pair of markings, eyes with no black in them.
    a.body('head', [(0, 42.4, -20, 11, 11), (0, 43, -28, 12.6, 10.6), (0, 41.4, -33, 8.6, 7)], 'fur'); a.body('head', [(0, 40.4, -32, 7.6, 5), (0, 39.8, -37, 6, 4.2)], 'pale', t=-1); a.box('head', [-1.6, 41.4, -40.4], [3.2, 1.8, 1.6], 'nose', t=.6); a.box('head', [-3.4, 47.4, -32], [6.8, 1.6, 9], 'purpur', [12, 0, 0], t=.5); shard(a, 'head', (0, 48.2, -29), (0, 1, .5), 6, 2.6, 'pearl')
    a.box('head', [2.6, 42.6, -34.6], [3.8, 2.6, 2], 'eye', [0, -16, -10], both=True, slit=0); a.box('head', [2.2, 42, -34], [4.6, 3.8, 1.8], 'nose', [0, -16, -10], both=True, t=-1); a.box('head', [2, 45, -35], [4.8, 1.3, 4], 'fur', [6, -16, -12], both=True, t=1)
    [a.horn('head', arc((3, 39.4 - i, -38), (1, .1 - i * .2, -.3), (1, -.2, .5), 4, 2), .5, .35, 'claw', both=True, t=1) for i in range(2)]; a.horn('head', [(2, 38.6, -38.4), (2.1, 36.6, -38.8), (2, 35, -38.2)], 1.5, .6, 'tooth', both=True, t=1)
    a.body('jaw', [(0, 37.4, -26, 8, 3.4), (0, 37, -36.6, 5, 2.6)], 'pale', t=-1.2)
    a.horn('ear_{s}', [(4.4, 46, -23), (5.4, 51, -22.6), (6.2, 56, -21.6), (6.8, 60, -20)], 5.4, 1.4, 'fur', flat=.5); a.horn('ear_{s}', [(4.6, 47, -24), (5.4, 51, -23.7), (6.1, 55, -22.8)], 2.8, 1, 'pearl', flat=.3)
    for end, hip, knee, ankle, w0, w1 in (('f', (6.4, 31, -11), (7.4, 17, -9), (7.6, 3.4, -12), 8, 5), ('b', (6, 30, 15), (7.6, 17, 11), (7.6, 4, 19), 9, 5)):
        n = 'leg_' + end + '{s}'; a.bone(n, 'body', hip); a.bone(n + '_low', n, knee); a.bone(n + '_paw', n + '_low', ankle); a.leg(n, (hip[0], hip[1] + 2, hip[2]), knee, w0, w0 * (1.05 if end == 'f' else 1.3), 'fur'); a.leg(n + '_low', knee, ankle, w1, w1 * 1.15, 'fur', t=-.2); ring(a, n + '_low', (ankle[0], ankle[1] + 4.4, ankle[2] + (.8 if end == 'f' else -1.6)), 3.6, 1.3, 'end', 8)
        x, z = ankle[0], ankle[2]; a.box(n + '_paw', [x - 3.6, 0, z - 5.6], [7.2, 3.8, 8.6], 'fur', t=.3); [a.horn(n + '_paw', arc((x - 2.2 + i * 2.2, 1.9, z - 5.4), (0, .2, -1), (0, -.8, -1), 3, 1.4), 1.5, .6, 'claw') for i in range(3)]
    # Two tails, never quite in step.
    for k, (s, m) in enumerate((('a', 1), ('b', -1))):
        pts = [(1.6 * m, 34, 22), (4 * m, 35, 34), (6.4 * m, 40, 45), (8 * m, 48, 53)]
        for i in range(3): a.bone(f'tail_{s}{i}', 'body' if i == 0 else f'tail_{s}{i - 1}', pts[i]); a.body(f'tail_{s}{i}', [(*pts[i], 5.4 - i, 5.4 - i), (*pts[i + 1], 4.8 - i * .7, 4.8 - i * .7)], 'fur' if i < 2 else 'pale')
        shard(a, f'tail_{s}2', pts[3], (.2 * m, 1, .4), 8, 3.6, 'pearl')
    # Two broken rings over its shoulders, like two clocks that disagree.
    ring(a, 'halo', (0, 47, 2), 17, 1.5, 'ring', 24, 'z', gap=(0, 1, 9, 17)); ring(a, 'halo2', (0, 47, 5), 12.4, 1.2, 'pearl', 20, 'z', gap=(4, 5, 12)); by = a.by['halo']; by['pivot'] = [0, 47, 2]; a.by['halo2']['pivot'] = [0, 47, 5]
    for i in range(12):
        if i not in (0, 5, 8): g = i * TAU / 12; a.bar('halo', (18.6 * S(g), 47 + 18.6 * C(g), 2), (21 * S(g), 47 + 21 * C(g), 2), 1.2, 1.2, 'end')
    tails = [('tail_a0', 0, 1), ('tail_a1', .8, 1), ('tail_a2', 1.6, 1), ('tail_b0', 1.4, -1), ('tail_b1', 2.2, -1), ('tail_b2', 3, -1)]
    sway = lambda w, k: {(b, R): (lambda o, m: lambda t: (5 * k * S(w * t - o), 10 * k * S(w * t - o), 4 * k * m * S(w * t - o)))(o, m) for b, o, m in tails}
    spin = lambda l, k=1: {('halo', R): lambda t: (0, 0, 360 * k * t / l), ('halo2', R): lambda t: (0, 0, -720 * k * t / l)}
    m = beast_moves(stride=30, pace=.9, lift=38, breath=4., ears=14); m.pop('attack'); m['idle']['bones'].update(clip(4., True, {**sway(TAU / 4, 1), **spin(4)}, .15)['bones']); m['walk']['bones'].update(clip(.9, True, {**sway(TAU / .9, .8), ('halo', R): lambda t: (0, 0, 120 * t / .9), ('neck', R): lambda t: (8 + 2 * S(2 * TAU * t / .9), 0, 0)}, .09)['bones'])
    down = lambda f: {('body', P): lambda t: (0, -7 * f(t), 0), ('leg_f{s}', R): lambda t: (-34 * f(t), 0, 0), ('leg_f{s}_low', R): lambda t: (52 * f(t), 0, 0), ('leg_b{s}', R): lambda t: (-30 * f(t), 0, 0), ('leg_b{s}_low', R): lambda t: (46 * f(t), 0, 0)}
    c, f = (lambda t: hold(t, .02, .45, .55, .68)), (lambda t: hold(t, .55, .7, .95, 1.12))
    m['pounce'] = act(1.5, {**sway(7, .7), **spin(1.5), ('body', P): lambda t: (0, -9 * c(t) - 4 * hump(t, 1.05, 1.16, 1.45), 2 * c(t)), ('body', R): lambda t: (6 * c(t) - 16 * f(t) + 8 * hump(t, 1.05, 1.16, 1.45), 0, 0), ('leg_f{s}', R): lambda t: (-38 * c(t) - 74 * f(t), 0, 0), ('leg_f{s}_low', R): lambda t: (60 * c(t) + 14 * f(t), 0, 0), ('leg_b{s}', R): lambda t: (-34 * c(t) + 66 * f(t), 0, 0), ('leg_b{s}_low', R): lambda t: (56 * c(t) + 10 * f(t), 0, 0), ('head', R): lambda t: (10 * c(t) - 6 * f(t), 0, 0), ('jaw', R): lambda t: (34 * f(t), 0, 0)})
    m['swipe'] = act(1, {**sway(7, .7), **spin(1), ('leg_fr', R): lambda t: (-76 * hump(t, 0, .4, .6) - 30 * hump(t, .42, .56, .95), 24 * hump(t, 0, .4, .55) - 40 * hump(t, .42, .56, .95), 0), ('leg_fr_low', R): lambda t: (30 * hump(t, 0, .35, .5), 0, 0), ('body', R): lambda t: (-8 * hump(t, 0, .4, .7), 10 * hump(t, 0, .38, .54) - 12 * hump(t, .42, .56, .95), 0), ('jaw', R): lambda t: (26 * hump(t, .2, .5, .9), 0, 0)})
    m['tails'] = act(1.2, {('root', R): lambda t: (0, 360 * ease(t, .4, .95), 0), ('body', P): lambda t: (0, -5 * hump(t, 0, .35, .5), 0), **{(b, R): (lambda o, mm: lambda t: (-16 * hold(t, .3, .5, .85, 1.1), -18 * hold(t, .35, .55, .85, 1.1), 0))(o, mm) for b, o, mm in tails}, **spin(1.2, 2)})
    m['yowl'] = act(1.8, {**sway(9, .6), **spin(1.8, 2), ('neck', R): lambda t: (18 * hump(t, 0, .4, .6) - 34 * hold(t, .45, .65, 1.4, 1.75), 0, 0), ('head', R): lambda t: (-10 * hold(t, .45, .65, 1.4, 1.75), 0, 3 * S(t * 38) * hold(t, .6, .7, 1.35, 1.5)), ('jaw', R): lambda t: (46 * hold(t, .5, .64, 1.35, 1.6), 0, 0), ('halo', Z): lambda t: (1 + .3 * hold(t, .5, .7, 1.35, 1.7),) * 3})
    m['dash'] = act(1.1, {**sway(12, .5), **spin(1.1, 3), **down(lambda t: hold(t, .02, .4, .8, 1.05)), ('neck', R): lambda t: (26 * hold(t, .05, .4, .8, 1.05), 0, 0), ('ear_{s}', R): lambda t: (40 * hold(t, .05, .3, .8, 1.05), 0, 0)})
    m['dazed'] = act(3, {**sway(3, .5), **down(lambda t: hold(t, .05, .3, 2.5, 2.9)), ('head', R): lambda t: (14 * hold(t, .05, .3, 2.5, 2.9), 0, 16 * S(t * 6) * hold(t, .05, .3, 2.5, 2.9)), ('halo', R): lambda t: (30 * hold(t, .1, .4, 2.5, 2.9), 0, 80 * S(t * 2)), ('halo', P): lambda t: (0, -10 * hold(t, .1, .4, 2.5, 2.9), 0)})
    e = lambda t: ease(t, .3, 1)
    m['death'] = act(3, {**down(lambda t: 1.6 * e(t)), ('root', R): lambda t: (0, 0, 84 * ease(t, .5, 1.1)), ('root', P): lambda t: (0, 7 * ease(t, .5, 1.1), 0), ('head', R): lambda t: (20 * e(t), 0, 0), ('halo', R): lambda t: (0, 0, 900 * t * t / 3), ('halo', Z): lambda t: (1 + .6 * ease(t, 1.4, 2) - 1.59 * ease(t, 2, 2.6),) * 3, ('body', Z): lambda t: (max(.02, 1 - ease(t, 2.5, 3)),) * 3})
    return a, m

# ---------------------------------------------------------------- what each of them needs besides its body
def with_clips(build, names, more=lambda m: {}):
    """A boss borrows some of its moves for the clips every boss has; more adds still poses laid over the body."""
    def made():
        a, m = build(); m.update({k: m[v] for k, v in names.items()}); m.update(more(m)); return a, m
    return made
SEAMS = ('seam_coal', 'seam_red', 'seam_gem')
worn = lambda m: {'shards': m['stomp'], **{f'wear_{k}': shown(SEAMS, [s for i, s in enumerate(SEAMS) if k >> i & 1]) for k in range(8)}}
def heats(m): return {f'heat_{k}': clip(1, True, {('heat', Z): (lambda f: lambda t: (1 + f, 1 + f, 1 + 1.4 * f))(k * .05 - .06)}, 1) for k in range(6)}
def hollow():
    a, m = peekaboo(); return a, {'idle': m['hide']}
def ghost():
    """The cat's echo: the same coat in the End's colours, with every other pixel missing."""
    im = Image.open(ASSETS / 'textures/entity/boss/deja_vu.png').convert('RGBA'); tones = ramp('1a0a34 34186a 5a2ea4 8a54dc b88cff dcc8ff f4ecff')
    for y in range(im.height):
        for x in range(im.width):
            r, g, b, al = im.getpixel((x, y)); im.putpixel((x, y), (0, 0, 0, 0) if not al or (x + y) % 2 else tones[min(6, round((r * .3 + g * .59 + b * .11) ** .7 / 255 ** .7 * 6 + .8))])
    im.save(ASSETS / 'textures/entity/boss/deja_vu_echo.png', optimize=True)

G = Group('deep')
def items(**k): return {i: (name, ICONS[i](), kinds) for i, (name, kinds) in k.items()}
G.boss('motherlode', 'Motherlode', with_clips(motherlode, {'arrive': 'rise', 'stunned': 'dazed'}, worn),
    items(nose_that_knows=('The Nose That Knows', 'hand'), golden_molar=('Golden Molar', 'trophy'), living_ore=('Living Ore', ''), mole_velvet=('Mole Velvet', ''), seam_ripper=('Seam Ripper', 'pickaxes'), way_up=('Way Up', '')),
    [('nose_that_knows', 1, 1), ('golden_molar', 1, 1), ('living_ore', 3, 5), ('mole_velvet', 2, 4), ('minecraft:coal', 6, 14), ('minecraft:redstone', 6, 14), ('minecraft:raw_gold', 2, 6), ('minecraft:diamond', 1, 3), ('minecraft:emerald', 1, 2, .5), ('seam_ripper', 1, 1, .15)],
    [shaped('seam_ripper', ['OOO', 'VSV', ' S '], O='living_ore', V='mole_velvet', S='minecraft:stick'), shaped('way_up', ['OOO', 'VLV', ' V '], O='living_ore', V='mole_velvet', L='minecraft:leather')],
    repairs={'living_ore': ['living_ore']})
G.boss('peekaboo', 'Peekaboo', with_clips(peekaboo, {'arrive': 'peek', 'stunned': 'caught'}),
    items(peekaboo_hands=('Peekaboo Hands', 'hand'), stolen_glance=('Stolen Glance', 'trophy'), watchful_stone=('Watchful Stone', ''), borrowed_grin=('Borrowed Grin', ''), turn_around=('Turn Around', 'swords'), boo_horn=('Boo Horn', '')),
    [('peekaboo_hands', 1, 1), ('stolen_glance', 1, 1), ('watchful_stone', 3, 5), ('borrowed_grin', 1, 2), ('minecraft:cobbled_deepslate', 8, 20), ('minecraft:glow_lichen', 2, 6), ('minecraft:echo_shard', 1, 2, .5), ('minecraft:ender_eye', 1, 2, .5), ('turn_around', 1, 1, .15)],
    [shaped('turn_around', ['W', 'W', 'G'], W='watchful_stone', G='borrowed_grin'), shaped('boo_horn', ['WGW', 'WHW'], W='watchful_stone', G='borrowed_grin', H='minecraft:goat_horn')],
    props={'hollow_statue': ('Hollow Statue', hollow)}, repairs={'watchful_stone': ['watchful_stone']})
G.boss('hothead', 'Hothead', with_clips(hothead, {'arrive': 'hop', 'stunned': 'vent'}, heats),
    items(bottled_temper=('Bottled Temper', 'hand'), anger_issue=('Anger Issue', 'trophy'), cooled_temper=('Cooled Temper', ''), toad_bellows=('Toad Bellows', ''), boiling_point=('Boiling Point', 'axes'), hothead_chili=('Hothead Chili', '')),
    [('bottled_temper', 1, 1), ('anger_issue', 1, 1), ('cooled_temper', 3, 5), ('toad_bellows', 1, 2), ('hothead_chili', 1, 2), ('minecraft:magma_block', 4, 10), ('minecraft:obsidian', 2, 6), ('minecraft:magma_cream', 2, 5), ('minecraft:fire_charge', 2, 6), ('boiling_point', 1, 1, .15)],
    [shaped('boiling_point', ['TT', 'TB', ' S'], T='cooled_temper', B='toad_bellows', S='minecraft:blaze_rod'), shapeless('hothead_chili', 'cooled_temper', 'minecraft:magma_cream', 'minecraft:red_mushroom', 'minecraft:cooked_beef', 'minecraft:bowl', count=2)],
    repairs={'cooled_temper': ['cooled_temper']})
G.boss('loan_shark', 'Loan Shark', with_clips(loan_shark, {'arrive': 'breach', 'stunned': 'beached'}),
    items(shady_contract=('Shady Contract', 'hand'), bottomless_hat=('Bottomless Hat', 'trophy'), gold_tooth=('Gold Tooth', ''), repossessed_hide=('Repossessed Hide', ''), interest_rate=('Interest Rate', 'swords'), debt_collector=('Debt Collector', 'hand')),
    [('shady_contract', 1, 1), ('bottomless_hat', 1, 1), ('gold_tooth', 3, 6), ('repossessed_hide', 2, 4), ('minecraft:gold_ingot', 6, 16), ('minecraft:emerald', 2, 6), ('minecraft:gilded_blackstone', 2, 6), ('minecraft:netherite_scrap', 1, 1, .35), ('interest_rate', 1, 1, .15)],
    [shaped('interest_rate', ['TT', 'TT', 'HS'], T='gold_tooth', H='repossessed_hide', S='minecraft:stick'), shaped('debt_collector', ['TTT', ' C ', 'HCH'], T='gold_tooth', C='minecraft:iron_chain', H='repossessed_hide')],
    repairs={'gold_tooth': ['gold_tooth']})
G.boss('deja_vu', 'Déjà Vu', with_clips(deja_vu, {'arrive': 'yowl', 'stunned': 'dazed'}),
    items(yesterdays_collar=("Yesterday's Collar", 'hand'), tenth_life=('Tenth Life', 'trophy'), echo_fur=('Echo Fur', ''), twice_pearl=('Twice Pearl', ''), double_take=('Double Take', 'swords'), leftovers=('Leftovers', '')),
    [('yesterdays_collar', 1, 1), ('tenth_life', 1, 1), ('echo_fur', 2, 4), ('twice_pearl', 2, 4), ('leftovers', 2, 4), ('minecraft:ender_pearl', 2, 6), ('minecraft:chorus_fruit', 4, 10), ('minecraft:phantom_membrane', 1, 3), ('minecraft:shulker_shell', 1, 2, .5), ('double_take', 1, 1, .15)],
    [shaped('double_take', ['P ', 'PP', 'FS'], P='twice_pearl', F='echo_fur', S='minecraft:end_rod'), shapeless('leftovers', 'echo_fur', 'minecraft:chorus_fruit', 'minecraft:cooked_salmon', 'minecraft:cooked_cod', count=4)],
    repairs={'twice_pearl': ['twice_pearl']})
G.boss('second_opinion', 'Second Opinion', second_opinion,
    items(spare_head=('Spare Head', 'hand'), final_say=('Final Say', 'trophy'), stubborn_hide=('Stubborn Hide', ''), split_horn=('Split Horn', ''), yea_or_nay=('Yea or Nay', 'axes'), humble_pie=('Humble Pie', '')),
    [('spare_head', 1, 1), ('final_say', 1, 1), ('stubborn_hide', 2, 4), ('split_horn', 2, 4), ('humble_pie', 1, 2), ('minecraft:crimson_fungus', 2, 6), ('minecraft:warped_fungus', 2, 6), ('minecraft:gold_ingot', 3, 9), ('minecraft:shroomlight', 2, 5), ('minecraft:ancient_debris', 1, 1, .35), ('yea_or_nay', 1, 1, .15)],
    [shaped('yea_or_nay', ['HSH', 'HS ', ' S '], H='split_horn', S='minecraft:stick'), shapeless('humble_pie', 'stubborn_hide', 'minecraft:crimson_fungus', 'minecraft:warped_fungus', 'minecraft:sugar', 'minecraft:egg', count=2)],
    repairs={'split_horn': ['split_horn']})
G.boss('soul_mate', 'Soul Mate', soul_mate,
    items(till_death=('Till Death', 'hand'), cold_bouquet=('Cold Bouquet', 'trophy'), soul_lace=('Soul Lace', ''), tarnished_vow=('Tarnished Vow', ''), heartbreaker=('Heartbreaker', 'swords'), runaway_veil=('Runaway Veil', '')),
    [('till_death', 1, 1), ('cold_bouquet', 1, 1), ('soul_lace', 3, 5), ('tarnished_vow', 1, 3), ('minecraft:soul_sand', 6, 14), ('minecraft:bone_block', 3, 8), ('minecraft:ghast_tear', 1, 3), ('minecraft:iron_chain', 2, 6), ('minecraft:wither_skeleton_skull', 1, 1, .2), ('heartbreaker', 1, 1, .15)],
    [shaped('heartbreaker', ['V', 'V', 'S'], V='tarnished_vow', S='minecraft:blaze_rod'), shaped('runaway_veil', ['LLL', 'LGL', 'L L'], L='soul_lace', G='minecraft:ghast_tear')],
    repairs={'tarnished_vow': ['tarnished_vow']})
G.boss('florence', 'Florence Nightshade', florence,
    items(second_aid_kit=('Second Aid Kit', 'hand'), clean_bill=('Clean Bill of Health', 'trophy'), nightshade_petal=('Nightshade Petal', ''), bandage_vine=('Bandage Vine', ''), bedside_manner=('Bedside Manner', 'swords'), placebo=('Placebo', '')),
    [('second_aid_kit', 1, 1), ('clean_bill', 1, 1), ('nightshade_petal', 3, 5), ('bandage_vine', 2, 4), ('placebo', 2, 5), ('minecraft:glow_berries', 6, 14), ('minecraft:flowering_azalea', 1, 3), ('minecraft:spore_blossom', 1, 1, .5), ('minecraft:golden_apple', 1, 2), ('minecraft:axolotl_bucket', 1, 1, .1), ('bedside_manner', 1, 1, .15)],
    [shaped('bedside_manner', ['N', 'P', 'V'], N='minecraft:iron_ingot', P='nightshade_petal', V='bandage_vine'), shapeless('placebo', 'nightshade_petal', 'bandage_vine', 'minecraft:sugar', 'minecraft:sugar', count=6)],
    props={'night_bell': ('Night Bell', night_bell)}, repairs={'nightshade_petal': ['nightshade_petal']})
G.boss('escargone', 'Snailed It', escargone,
    items(snail_mail=('Snail Mail', 'hand'), house_key=('House Key', 'trophy'), void_slime=('Void Slime', ''), half_eaten_blade=('Half-Eaten Blade', ''), sticky_fingers=('Sticky Fingers', 'swords'), lost_and_found=('Lost and Found', '')),
    [('snail_mail', 1, 1), ('house_key', 1, 1), ('void_slime', 3, 6), ('half_eaten_blade', 2, 4), ('minecraft:slime_ball', 4, 10), ('minecraft:iron_ingot', 4, 10), ('minecraft:chorus_fruit', 4, 10), ('minecraft:diamond', 1, 3), ('minecraft:shulker_shell', 1, 2, .5), ('sticky_fingers', 1, 1, .15)],
    [shaped('sticky_fingers', ['B', 'B', 'V'], B='half_eaten_blade', V='void_slime'), shaped('lost_and_found', ['VBV', 'VCV', 'VVV'], V='void_slime', B='half_eaten_blade', C='minecraft:chest')],
    repairs={'half_eaten_blade': ['half_eaten_blade']})

G.boss('hangover', 'Hangover', hangover,
    items(hair_of_the_bat=('Hair of the Bat', 'hand'), ice_bag=('Ice Bag', 'trophy'), night_fluff=('Night Fluff', ''), sore_tooth=('Sore Tooth', ''), last_call=('Last Call', 'swords'), one_for_the_road=('One for the Road', '')),
    [('hair_of_the_bat', 1, 1), ('ice_bag', 1, 1), ('night_fluff', 3, 5), ('sore_tooth', 2, 4), ('minecraft:pointed_dripstone', 6, 14), ('minecraft:raw_copper', 8, 18), ('minecraft:glass_bottle', 3, 8), ('minecraft:honey_bottle', 1, 3), ('minecraft:diamond', 1, 3), ('last_call', 1, 1, .15)],
    [shaped('last_call', [' G', 'TG', 'S '], G='minecraft:glass', T='sore_tooth', S='minecraft:stick'), shaped('one_for_the_road', ['T', 'F', 'B'], T='sore_tooth', F='night_fluff', B='minecraft:glass_bottle')],
    props={'stale_bottle': ('Stale Bottle', stale_bottle)}, repairs={'sore_tooth': ['sore_tooth']})
G.boss('smelvin', 'Smelvin', smelvin,
    items(strike_while_hot=('Strike While Hot', 'hand'), seal_of_approval=('Seal of Approval', 'trophy'), undying_ember=('Undying Ember', ''), star_slag=('Star Slag', ''), anvil_dropper=('Anvil Dropper', 'axes'), pocket_forge=('Pocket Forge', '')),
    [('strike_while_hot', 1, 1), ('seal_of_approval', 1, 1), ('undying_ember', 2, 4), ('star_slag', 3, 5), ('minecraft:iron_ingot', 10, 24), ('minecraft:gold_ingot', 6, 14), ('minecraft:coal_block', 2, 5), ('minecraft:diamond', 2, 5), ('minecraft:netherite_scrap', 1, 2, .5), ('anvil_dropper', 1, 1, .15)],
    [shaped('anvil_dropper', ['SAS', ' W ', ' W '], S='star_slag', A='minecraft:anvil', W='minecraft:stick'), shaped('pocket_forge', ['SSS', 'SES', 'BBB'], S='star_slag', E='undying_ember', B='minecraft:bricks')],
    repairs={'star_slag': ['star_slag']})
G.boss('hot_potato', 'Hot Potato', hot_potato,
    items(pass_it_on=('Pass It On', 'hand'), last_fuse=('Last Fuse', 'trophy'), fireproof_peel=('Fireproof Peel', ''), magma_starch=('Magma Starch', ''), masher=('Masher', 'axes'), twice_baked=('Twice Baked', '')),
    [('pass_it_on', 1, 1), ('last_fuse', 1, 1), ('fireproof_peel', 3, 5), ('magma_starch', 2, 4), ('twice_baked', 2, 4), ('minecraft:baked_potato', 8, 20), ('minecraft:gunpowder', 6, 14), ('minecraft:magma_cream', 3, 8), ('minecraft:diamond', 2, 5), ('minecraft:ancient_debris', 1, 2, .5), ('masher', 1, 1, .15)],
    [shaped('masher', ['MPM', ' S ', ' S '], M='magma_starch', P='fireproof_peel', S='minecraft:blaze_rod'), shapeless('twice_baked', 'magma_starch', 'minecraft:baked_potato', 'minecraft:baked_potato', 'minecraft:magma_cream', count=2)],
    repairs={'fireproof_peel': ['fireproof_peel']})
G.boss('deadline', 'Deadline', deadline,
    items(five_more_minutes=('Five More Minutes', 'hand'), stopped_watch=('Stopped Watch', 'trophy'), grave_silk=('Grave Silk', ''), hour_sand=('Hour Sand', ''), overtime=('Overtime', 'axes'), snooze_button=('Snooze Button', '')),
    [('five_more_minutes', 1, 1), ('stopped_watch', 1, 1), ('grave_silk', 3, 5), ('hour_sand', 2, 4), ('minecraft:clock', 1, 3), ('minecraft:gold_ingot', 8, 20), ('minecraft:soul_sand', 6, 14), ('minecraft:diamond', 3, 6), ('minecraft:ancient_debris', 1, 2), ('minecraft:wither_skeleton_skull', 1, 1, .5), ('overtime', 1, 1, .15)],
    [shaped('overtime', ['DDH', '  S', ' S '], D='minecraft:diamond', H='hour_sand', S='minecraft:blaze_rod'), shaped('snooze_button', ['GRG', 'GCG', 'H H'], G='minecraft:gold_ingot', R='minecraft:redstone_block', C='minecraft:clock', H='hour_sand')],
    repairs={'hour_sand': ['hour_sand']})
G.boss('checkmate', 'Checkmate', checkmate,
    items(castling=('Castling', 'hand'), fallen_crown=('Fallen Crown', 'trophy'), chequered_ivory=('Chequered Ivory', ''), royal_void=('Royal Void', ''), queens_gambit=("Queen's Gambit", 'swords'), promotion=('Promotion', '')),
    [('castling', 1, 1), ('fallen_crown', 1, 1), ('chequered_ivory', 3, 6), ('royal_void', 2, 4), ('promotion', 2, 3), ('minecraft:ender_pearl', 6, 14), ('minecraft:shulker_shell', 2, 5), ('minecraft:diamond', 4, 9), ('minecraft:netherite_ingot', 1, 2), ('minecraft:enchanted_golden_apple', 1, 1, .5), ('queens_gambit', 1, 1, .15)],
    [shaped('queens_gambit', ['I', 'V', 'S'], I='chequered_ivory', V='royal_void', S='minecraft:end_rod'), shapeless('promotion', 'chequered_ivory', 'royal_void', 'minecraft:gold_ingot', 'minecraft:golden_apple', count=2)],
    props={'pawn': ('Pawn', pawn)}, repairs={'chequered_ivory': ['chequered_ivory']})

G.boss('web_developer', 'Web Developer', web_developer,
    items(world_wide_web=('World Wide Web', 'hand'), bug_report=('Bug Report', 'trophy'), debugged_silk=('Debugged Silk', ''), blind_eye=('Blind Eye', ''), stack_trace=('Stack Trace', 'swords'), hyperlink=('Hyperlink', '')),
    [('world_wide_web', 1, 1), ('bug_report', 1, 1), ('debugged_silk', 3, 6), ('blind_eye', 2, 4), ('minecraft:string', 12, 30), ('minecraft:cobweb', 4, 10), ('minecraft:spider_eye', 3, 8), ('minecraft:pink_wool', 2, 6), ('minecraft:diamond', 3, 6), ('minecraft:echo_shard', 1, 2, .5), ('stack_trace', 1, 1, .15)],
    [shaped('stack_trace', [' E', 'D ', 'S '], E='blind_eye', D='minecraft:diamond_block', S='debugged_silk'), shaped('hyperlink', ['SSS', 'SES', 'SHS'], S='debugged_silk', E='blind_eye', H='minecraft:tripwire_hook')],
    repairs={'debugged_silk': ['debugged_silk']})
G.boss('head_count', 'Head Count', head_count,
    items(three_heads=('Three Heads Are Better', 'hand'), headless_portrait=('Headless Portrait', 'trophy'), regrowing_scale=('Regrowing Scale', ''), knotted_neck=('Knotted Neck', ''), severance_package=('Severance Package', 'axes'), hydra_jerky=('Hydra Jerky', '')),
    [('three_heads', 1, 1), ('headless_portrait', 1, 1), ('regrowing_scale', 3, 6), ('knotted_neck', 2, 4), ('hydra_jerky', 2, 4), ('minecraft:magma_cream', 4, 10), ('minecraft:blaze_rod', 2, 6), ('minecraft:gold_ingot', 8, 18), ('minecraft:diamond', 3, 7), ('minecraft:ancient_debris', 1, 2), ('severance_package', 1, 1, .15)],
    [shaped('severance_package', ['RRK', 'RS ', ' S '], R='regrowing_scale', K='knotted_neck', S='minecraft:blaze_rod'), shapeless('hydra_jerky', 'knotted_neck', 'minecraft:cooked_beef', 'minecraft:cooked_beef', 'minecraft:blaze_powder', count=3)],
    repairs={'regrowing_scale': ['regrowing_scale']})
G.boss('simon', 'Simon Glares', simon,
    items(because_i_said_so=('Because I Said So', 'hand'), simons_monocle=("Simon's Monocle", 'trophy'), glaring_lens=('Glaring Lens', ''), bossy_nerve=('Bossy Nerve', ''), what_did_i_say=('What Did I Say', 'swords'), megaphone=('Megaphone', '')),
    [('because_i_said_so', 1, 1), ('simons_monocle', 1, 1), ('glaring_lens', 2, 5), ('bossy_nerve', 2, 4), ('minecraft:ender_eye', 4, 10), ('minecraft:ender_pearl', 4, 12), ('minecraft:chorus_fruit', 6, 14), ('minecraft:shulker_shell', 2, 4), ('minecraft:diamond', 4, 8), ('minecraft:netherite_ingot', 1, 1), ('what_did_i_say', 1, 1, .15)],
    [shaped('what_did_i_say', ['G', 'N', 'S'], G='glaring_lens', N='bossy_nerve', S='minecraft:end_rod'), shaped('megaphone', ['GG ', 'GNL', 'GG '], G='minecraft:gold_ingot', N='bossy_nerve', L='glaring_lens')],
    repairs={'glaring_lens': ['glaring_lens']})

G.boss('lost_train', 'Lost Train of Thought', lost_train,
    items(one_track_mind=('One-Track Mind', 'hand'), lost_ticket=('Lost Ticket', 'trophy'), ghost_coal=('Ghost Coal', ''), whistling_brass=('Whistling Brass', ''), derailer=('Derailer', 'axes'), all_aboard=('All Aboard', '')),
    [('one_track_mind', 1, 1), ('lost_ticket', 1, 1), ('ghost_coal', 3, 6), ('whistling_brass', 2, 4), ('minecraft:coal', 10, 24), ('minecraft:iron_ingot', 8, 18), ('minecraft:rail', 12, 32), ('minecraft:powered_rail', 3, 8), ('minecraft:redstone', 6, 14), ('minecraft:diamond', 1, 4), ('derailer', 1, 1, .15)],
    [shaped('derailer', ['BRB', 'BSB', ' S '], B='whistling_brass', R='minecraft:powered_rail', S='minecraft:stick'), shaped('all_aboard', ['WWS', 'WWS', ' BS'], W='minecraft:red_wool', B='whistling_brass', S='minecraft:stick')],
    props={'rail_signal': ('Rail Signal', rail_signal)}, repairs={'whistling_brass': ['whistling_brass']})
G.boss('piggy_bank', 'Piggy Bankrupt', piggy_bank,
    items(savings_account=('Savings Account', 'hand'), last_penny=('Last Penny', 'trophy'), cold_cash=('Cold Hard Cash', ''), golden_crackling=('Golden Crackling', ''), jackpot=('Jackpot', 'swords'), pork_futures=('Pork Futures', '')),
    [('savings_account', 1, 1), ('last_penny', 1, 1), ('cold_cash', 3, 6), ('golden_crackling', 2, 4), ('pork_futures', 1, 3), ('minecraft:gold_ingot', 14, 32), ('minecraft:gold_nugget', 20, 48), ('minecraft:cooked_porkchop', 4, 10), ('minecraft:gilded_blackstone', 3, 8), ('minecraft:netherite_scrap', 1, 2, .5), ('jackpot', 1, 1, .15)],
    [shaped('jackpot', ['C', 'C', 'S'], C='cold_cash', S='minecraft:blaze_rod'), shapeless('pork_futures', 'golden_crackling', 'minecraft:cooked_porkchop', 'minecraft:wheat', 'minecraft:gold_nugget', count=2)],
    props={'lucky_coin': ('Lucky Coin', lucky_coin)}, repairs={'cold_cash': ['cold_cash']})
G.boss('white_dwarf', 'White Dwarf', white_dwarf,
    items(centre_of_attention=('Centre of Attention', 'hand'), burnt_out_crown=('Burnt-Out Crown', 'trophy'), beard_of_light=('Beard of Light', ''), dense_matter=('Dense Matter', ''), heavy_metal=('Heavy Metal', 'axes'), pocket_moon=('Pocket Moon', '')),
    [('centre_of_attention', 1, 1), ('burnt_out_crown', 1, 1), ('beard_of_light', 2, 5), ('dense_matter', 2, 4), ('minecraft:end_stone_bricks', 8, 20), ('minecraft:ender_pearl', 6, 14), ('minecraft:glowstone', 6, 14), ('minecraft:diamond', 4, 9), ('minecraft:netherite_ingot', 1, 2), ('minecraft:nether_star', 1, 1, .5), ('heavy_metal', 1, 1, .15)],
    [shaped('heavy_metal', ['DDD', 'DSD', ' S '], D='dense_matter', S='minecraft:end_rod'), shaped('pocket_moon', ['EBE', 'BDB', 'EBE'], E='minecraft:end_stone', B='beard_of_light', D='dense_matter')],
    repairs={'dense_matter': ['dense_matter']})

G.boss('minor_inconvenience', 'Minor Inconvenience', OD.minor,
    items(lights_off=('Who Turned Off the Lights', 'hand'), employee_badge=('Employee of the Month', 'trophy'), scuffed_scale=('Scuffed Scale', ''), borrowed_wick=('Borrowed Wick', ''), small_claims=('Small Claims', 'swords'), lightbulb_moment=('Lightbulb Moment', '')),
    [('lights_off', 1, 1), ('employee_badge', 1, 1), ('scuffed_scale', 3, 6), ('borrowed_wick', 2, 4), ('minecraft:torch', 12, 32), ('minecraft:coal', 4, 12), ('minecraft:raw_iron', 3, 8), ('minecraft:lantern', 1, 2), ('small_claims', 1, 1, .15)],
    [shaped('small_claims', ['C', 'C', 'S'], C='scuffed_scale', S='minecraft:stick'), shaped('lightbulb_moment', [' W ', 'WGW', ' I '], W='borrowed_wick', G='minecraft:glass', I='minecraft:iron_ingot')], repairs={'scuffed_scale': ['scuffed_scale']})
G.boss('knock_knock', 'Knock Knock', OD.knock,
    items(not_today=('Not Today', 'hand'), brass_knocker=('Brass Knocker', 'trophy'), stubborn_oak=('Stubborn Oak', ''), creaky_hinge=('Creaky Hinge', ''), door_prize=('Door Prize', 'axes'), back_door=('Back Door', '')),
    [('not_today', 1, 1), ('brass_knocker', 1, 1), ('stubborn_oak', 3, 6), ('creaky_hinge', 2, 4), ('minecraft:iron_ingot', 4, 10), ('minecraft:oak_door', 2, 5), ('minecraft:lantern', 1, 3), ('minecraft:book', 2, 5), ('door_prize', 1, 1, .15)],
    [shaped('door_prize', ['OO', 'OS', ' S'], O='stubborn_oak', S='minecraft:stick'), shaped('back_door', ['OH', 'OO', 'OH'], O='stubborn_oak', H='creaky_hinge')], repairs={'stubborn_oak': ['stubborn_oak']})
G.boss('magnetic_personality', 'Magnetic Personality', OD.magnet,
    items(animal_magnetism=('Animal Magnetism', 'hand'), moral_compass=('Moral Compass', 'trophy'), heart_of_lodestone=('Heart of Lodestone', ''), polar_scrap=('Polar Scrap', ''), pole_position=('Pole Position', 'axes'), iron_rations=('Iron Rations', '')),
    [('animal_magnetism', 1, 1), ('moral_compass', 1, 1), ('heart_of_lodestone', 2, 4), ('polar_scrap', 3, 6), ('minecraft:iron_ingot', 10, 24), ('minecraft:copper_ingot', 8, 20), ('minecraft:redstone', 6, 14), ('minecraft:minecart', 1, 1), ('minecraft:diamond', 1, 2), ('pole_position', 1, 1, .15)],
    [shaped('pole_position', ['P P', 'PLP', ' S '], P='polar_scrap', L='heart_of_lodestone', S='minecraft:iron_ingot'), shapeless('iron_rations', 'polar_scrap', 'minecraft:cooked_beef', 'minecraft:iron_nugget', 'minecraft:iron_nugget', count=2)], props={'pole': ('Switch', OD.pole)}, repairs={'polar_scrap': ['polar_scrap']})
G.boss('wax_poetic', 'Wax Poetic', OD.wax,
    items(wax_on_wax_off=('Wax On, Wax Off', 'hand'), rejected_poem=('Rejected Poem', 'trophy'), vintage_wax=('Vintage Wax', ''), velvet_wick=('Velvet Wick', ''), purple_prose=('Purple Prose', 'swords'), midnight_oil=('Midnight Oil', '')),
    [('wax_on_wax_off', 1, 1), ('rejected_poem', 1, 1), ('vintage_wax', 3, 6), ('velvet_wick', 2, 4), ('minecraft:candle', 6, 16), ('minecraft:honeycomb', 4, 10), ('minecraft:gold_ingot', 6, 14), ('minecraft:blaze_rod', 2, 5), ('minecraft:writable_book', 1, 2), ('minecraft:diamond', 1, 3), ('purple_prose', 1, 1, .15)],
    [shaped('purple_prose', ['W', 'W', 'S'], W='vintage_wax', S='minecraft:blaze_rod'), shaped('midnight_oil', [' V ', 'GWG', ' G '], V='velvet_wick', G='minecraft:glass', W='vintage_wax')], props={'wax_puddle': ('Wax', OD.puddle)}, repairs={'vintage_wax': ['vintage_wax']})
G.boss('loophole', 'Loophole', OD.loophole,
    items(technicality=('On a Technicality', 'hand'), exhibit_a=('Exhibit A', 'trophy'), loose_ends=('Loose Ends', ''), bent_glass=('Bent Glass', ''), cross_examination=('Cross-Examination', 'swords'), escape_clause=('Escape Clause', '')),
    [('technicality', 1, 1), ('exhibit_a', 1, 1), ('loose_ends', 2, 5), ('bent_glass', 2, 4), ('minecraft:ender_pearl', 6, 14), ('minecraft:chorus_fruit', 4, 10), ('minecraft:paper', 10, 24), ('minecraft:diamond', 2, 6), ('minecraft:ender_eye', 2, 5), ('minecraft:netherite_scrap', 1, 2, .5), ('cross_examination', 1, 1, .15)],
    [shaped('cross_examination', ['G', 'G', 'S'], G='bent_glass', S='minecraft:end_rod'), shaped('escape_clause', ['TTT', 'LPL', 'LLL'], T='loose_ends', L='minecraft:leather', P='minecraft:ender_pearl')], props={'way_in': ('Way In', OD.way_in), 'way_out': ('Way Out', OD.way_out)}, repairs={'bent_glass': ['bent_glass']})

import armour_deep, armour_deep_high, armour_deep_top, armour_deep_last, armour_deep_odd; armour_deep.wardrobe(G)

if __name__ == '__main__': G.main(); ghost()
