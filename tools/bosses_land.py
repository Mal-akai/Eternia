#!/usr/bin/env python3
"""Bosses of the surface of the land: models, moves, item pictures, loot and recipes. Fights: eternia.boss.LandBosses.

Run from anywhere: python3 tools/bosses_land.py [id ...]   (needs Pillow). All art here is original.
"""
import math
from boss_kit import Group, Icon, blade, cooked, ramp, rnd, shaped, shapeless
from sculpt import C, P, R, S, CLAW, IVORY, MOSS, NOSE, Sculpt, arc, beast_moves, biped_moves, clip, eyes, hump, lerp, limbs

G = Group('land'); Z = 'scale'
def soft(t, a, b): x = max(0, min(1, (t - a) / (b - a))); return x * x * (3 - 2 * x)
def hold(t, a, b, c, d): return soft(t, a, b) * (1 - soft(t, c, d))
def one(length, tracks): return clip(length, False, tracks, .05)
def grow(k): return lambda t: [max(.001, k(t))] * 3
def rise(depth, extra=None, length=2.):
    """Comes up out of the ground, shaking."""
    return one(length, {('root', P): lambda t: (0, -depth * (1 - soft(t, .1, 1.2)), 0), ('root', R): lambda t: (0, 0, 4 * S(t * 22) * (1 - soft(t, .9, 1.3))), **(extra or {})})
def gone(at=2.6): return {('root', Z): grow(lambda t: 1 - soft(t, at, at + .4))}

# ---------------------------------------------------------------- Hayfever, the Scarecrow King
def hayfever(king=True):
    """King or straw man: the same body, but only the king's lantern eyes burn."""
    a = Sculpt({'straw': ('fur', ramp('5a3a12 83591c ad7d2a d2a341 ecc763 fae394 fff5c4')), 'sack': ('fur', ramp('4a3523 6b4f34 8e6d49 ae8c62 caab80 e2c9a2')),
                'coat': ('fur', ramp('2a1226 451d38 662c48 883f55 a85a61 c77f74')), 'patch': ('plate', ramp('1d3a3c 2c5a57 43807a 66a697 94c8b2')), 'wood': ('bark', ramp('22140c 3b2415 583820 79512f 9c7245 bf9762')),
                'hat': ('bark', ramp('24160f 3e2818 5e4024 835d35 a8814d c9a86d')), 'gold': ('plate', ramp('6b3c0c 9c6114 cf9224 f0bf48 fce48c fff8cf')), 'iron': ('horn', ramp('25282f 3d434d 5d6672 848e99 b0b9c0 dde3e6')),
                'rope': ('horn', ramp('3a2a18 5f4729 88693f b08f5b d0b481')), 'dark': ('plate', ramp('0c0709 180e11 27181a 382425')), 'eye': ('glow' if king else 'plate', ramp('a33a06 dd6a10 ff9d22 ffc94f ffeb99') if king else ramp('120a0a 1d1212 2b1b19 3a2622 4a322a')),
                'crow': ('fur', ramp('0c0d14 171925 262a3b 3a4058 565f7d')), 'beak': ('horn', ramp('6b4410 a56e1c dba136 f7cf6c'))})
    a.bone('root'); a.bone('body', 'root', (0, 24, 0)); a.bone('head', 'body', (0, 46, -1)); a.bone('crown', 'head', (0, 57, -1))
    a.bone('arm_{s}', 'body', (9, 43, 0)); a.bone('arm_{s}_low', 'arm_{s}', (14, 32, 0)); a.bone('leg_{s}', 'body', (4, 23, 0)); a.bone('leg_{s}_low', 'leg_{s}', (4.5, 12, -.6))
    a.bone('fork', 'arm_r_low', (-15, 21, -1)); a.bone('crow', 'body', (11, 46, 0)); a.bone('tails', 'body', (0, 25, 4))
    # A chest stuffed too full, in a court coat that lost its court.
    a.body('body', [(0, 24, 0, 12, 10), (0, 31, 0, 13.5, 11), (0, 39, 0, 16.5, 12), (0, 44, 0, 13, 9)], 'coat')
    a.box('body', [-4, 27, -7.2], [8, 15, 3], 'straw', t=.3); a.box('body', [-5.6, 26, -6.6], [2.4, 17, 2], 'gold', both=True, t=-.2)
    for y in (30, 35, 40): a.box('body', [-1, y, -7.8], [2, 2, 1.2], 'gold', t=.8)
    a.box('body', [-8.4, 24, -6.2], [16.8, 3, 12.4], 'rope'); a.box('body', [3, 28, 4.8], [5, 6, 1.6], 'patch', [0, 0, 8]); a.box('body', [-8.2, 33, -5.6], [4, 5, 1.2], 'patch', [0, 0, -6])
    for x, z, r in ((6, -5, 20), (0, -6.4, 0), (6, 5, 160), (0, 6.2, 180)): a.lock('body', (x, 25.5, z), 7, 8, 'straw', [0, r, 0], both=x > 0)
    for x in (2.2, 6.4): a.box('tails', [x - 2, 8, 4.6], [4.2, 18, .8], 'coat', [6, -4 * x / 3, 3], (x, 26, 5), both=True, cut=1, t=-.2)
    # Epaulettes of straw, a ruff, and the post he was nailed to still runs through the sleeves.
    a.bar('body', (-15, 42.5, 1.5), (15, 42.5, 1.5), 2.6, 2.6, 'wood')
    for x in (8, 11.5): a.leaves('body', [x - 3, 41.5 - (x - 8) * .4, -4.5], [6.5, 5.5, 9], 'straw', [0, 0, -14], .4); a.leaves('body', [-x - 3.5, 41.5 - (x - 8) * .4, -4.5], [6.5, 5.5, 9], 'straw', [0, 0, 14], .4)
    for i in range(10): g = i * math.tau / 10; a.lock('body', (5.4 * S(g), 47, -1 + 5 * C(g)), 4.4, 5.4, 'straw', [-38, math.degrees(g) + 180, 0], t=.5)
    for s, m in (('l', 1), ('r', -1)):
        sh, el, ha = (9.5 * m, 42.5, 0), (14 * m, 32, .5), (15 * m, 21, -1)
        a.leg(f'arm_{s}', sh, el, 6.4, 6.4, 'coat'); a.leg(f'arm_{s}_low', el, (14.8 * m, 24, -.6), 6.8, 6.8, 'coat', t=-.2); a.box(f'arm_{s}_low', [14.6 * m - 3.8, 23.4, -4.6], [7.6, 2.6, 7.6], 'gold')
        for r in range(4): a.lock(f'arm_{s}_low', (14.8 * m + 2.6 * S(r * 1.57), 23.6, -.8 + 2.6 * C(r * 1.57)), 4, 4.6, 'straw', [0, r * 90, 0])
        for k in range(4): x = 15 * m + (k - 1.5) * 1.5; a.horn(f'arm_{s}_low', [(x, 21.6, -2.4), (x + .3 * m, 18.6, -3.6), (x, 16, -2.8)], 1.5, .9, 'wood')
        a.horn(f'arm_{s}_low', [(12.6 * m, 21.4, -1), (11.6 * m, 19, -2.2)], 1.6, 1, 'wood')
        hip, kn, ft = (4 * m, 24, 0), (4.6 * m, 12, -.8), (4.8 * m, 1, 0)
        a.leg(f'leg_{s}', hip, kn, 5.6, 6, 'sack', t=-.6); a.leg(f'leg_{s}_low', kn, ft, 2.4, 2.4, 'wood'); a.box(f'leg_{s}', [kn[0] - 3.4, 10.4, -4], [6.8, 2.2, 6.6], 'rope')
        for r in range(4): a.lock(f'leg_{s}', (kn[0] + 2.4 * S(r * 1.57), 11.2, -.8 + 2.4 * C(r * 1.57)), 4, 5, 'straw', [0, r * 90, 0])
        a.horn(f'leg_{s}_low', [(ft[0], 2, .6), (ft[0] + .8 * m, .6, -2.6), (ft[0] + 1.2 * m, .6, -5)], 2.6, 1.4, 'wood')
    # A sack for a head, a mouth sewn into a grin, and a straw hat whose crown somebody bent out of a pail.
    a.body('head', [(0, 47, -1, 9, 9), (0, 50, -1.4, 12.4, 12.4), (0, 55, -1, 11.6, 11.4)], 'sack'); a.box('head', [-3.4, 44.8, -4], [6.8, 2.2, 6.6], 'rope')
    for m in (1, -1):
        a.box('head', [3 * m - 2, 50.6, -8.5], [4, 3.6, 1.6], 'dark', [0, 0, -14 * m], both=False); a.box('head', [3 * m - 1.2, 51.2, -8.9], [2.4, 2.3, 1.6], 'eye', [0, 0, -14 * m], t=.4)
    a.box('head', [-5, 47.6, -8.2], [10, 1.2, 1.4], 'dark')
    for i in range(5): a.box('head', [-4.6 + 2 * i, 46.8, -8.5], [.8, 2.8, 1], 'rope', [0, 0, 12 - 6 * i])
    a.box('head', [3.2, 47.4, -8.1], [3, 1.1, 1.4], 'dark', [0, 0, 28], both=True)
    for i in range(8): g = i * math.tau / 8 + .2; a.lock('head', (6 * S(g), 56.2, -1 + 6 * C(g)), 4, 5.5 if C(g) > -.3 else 2.6, 'straw', [-16, math.degrees(g) + 180, 0])
    for k in range(3): a.box('crown', [-11, 55.6 + .02 * k, -12], [22, 1.6, 22], 'hat', [6, 30 * k, -5], (0, 56, -1))
    for k in range(2): a.box('crown', [-6, 57 + .05 * k, -7], [12, 5, 12], 'hat', [4, 45 * k, -5], (0, 57, -1), t=.3)
    a.box('crown', [-6.8, 57.4, -7.8], [13.6, 3, 13.6], 'gold', [4, 0, -5], (0, 57, -1))
    for i in range(8): g = i * math.tau / 8; a.horn('crown', arc((6.4 * S(g), 60, -1 + 6.4 * C(g)), (.15 * S(g), 1, .15 * C(g)), (.3 * S(g), 1, .3 * C(g)), 2, 2.6 if i % 2 else 3.4), 2.8, 1, 'gold', t=.3)
    a.horn('crown', arc((3, 61, -2), (.2, 1, .1), (1, .4, .6), 4, 2), 2.2, .8, 'straw')
    # A pitchfork for a sceptre.
    a.bar('fork', (-15, 21, 20), (-15, 21, -26), 1.9, 1.9, 'wood'); a.bar('fork', (-20, 21, -26), (-10, 21, -26), 2, 2, 'iron', t=.3); a.box('fork', [-16.6, 19.4, -27], [3.2, 3.2, 5], 'gold')
    for x in (-19.6, -15, -10.4): a.horn('fork', [(x, 21, -26), (x * 1.0 - (x + 15) * .05, 21.3, -33), (x - (x + 15) * .12, 20.6, -40)], 1.9, .8, 'iron', t=.5)
    if king:                                                     # the only crow that ever liked him
        a.body('crow', [(11.5, 49.4, 2.6, 4, 4), (11.5, 50, -1.2, 4.6, 4.8)], 'crow')
        a.box('crow', [9.6, 51, -4.4], [3.8, 3.8, 4], 'crow', t=.3); a.horn('crow', [(11.5, 52.6, -4), (11.5, 52.2, -7.4)], 1.6, .9, 'beak'); a.box('crow', [9.3, 52.6, -3.6], [4.4, 1, 1], 'eye', t=1); a.box('crow', [10, 49.4, 3], [3, 1, 6], 'crow', [-14, 0, 0])
    if not king: return a, {'idle': clip(3, True, {('fork', R): lambda t: (38, 0, 0), ('arm_r', R): lambda t: (-20, 0, 0), ('body', R): lambda t: (0, 0, .4 * S(t * math.tau / 3))})}
    grip = {('fork', R): lambda t: (38, 0, 0)}
    m = biped_moves(stride=22, pace=1.1, breath=3, arms=14, lean=6, extra={'idle': {**grip, ('arm_r', R): lambda t: (-20 + 2 * S(t * 2.1), 0, 0), ('crow', R): lambda t: (0, 20 * hump(t, 1.2, 1.4, 1.8), 0), ('tails', R): lambda t: (2 * S(t * 2.1), 0, 0)}, 'walk': {**grip, ('tails', R): lambda t: (14 + 5 * S(t * 11.4), 0, 0)}}); del m['attack']
    def act(l, tr): return one(l, {**grip, **tr})
    m['rake'] = act(1.1, {('body', R): lambda t: (6 * hold(t, .3, .55, .7, 1.1), -46 * hold(t, 0, .35, .45, .6) + 52 * hold(t, .45, .6, .8, 1.1), 0), ('arm_r', R): lambda t: (-64 * hold(t, 0, .3, .85, 1.1), -24 * hold(t, 0, .35, .45, .6) + 20 * hold(t, .45, .6, .8, 1.1), 0), ('arm_r_low', R): lambda t: (-20 * hold(t, 0, .3, .85, 1.1), 0, 0), ('fork', R): lambda t: (38 + 30 * hold(t, 0, .3, .85, 1.1), 0, 0)})
    jab = lambda t: sum(hump(t, b - .2, b, b + .25) for b in (.7, 1.3, 1.9)); up = lambda t: hold(t, 0, .35, 2.1, 2.5); back = lambda t: sum(hump(t, b - .5, b - .2, b - .02) for b in (.7, 1.3, 1.9))
    m['flurry'] = act(2.5, {('body', R): lambda t: (10 * jab(t), -18 * up(t) + 24 * jab(t), 0), ('body', P): lambda t: (0, 0, 3 * back(t) - 5 * jab(t)), ('arm_r', R): lambda t: (-58 * up(t) + 26 * back(t) - 22 * jab(t), 0, 0), ('arm_r_low', R): lambda t: (-30 * up(t) - 30 * back(t) + 26 * jab(t), 0, 0), ('fork', R): lambda t: (38 + 48 * up(t) + 4 * back(t), 0, 0), ('arm_l', R): lambda t: (20 * up(t), 0, 20 * jab(t))})
    m['crows'] = act(1.5, {('arm_l', R): lambda t: (-150 * hold(t, 0, .4, 1, 1.5), 0, 14 * S(t * 24) * hold(t, .4, .5, .9, 1)), ('head', R): lambda t: (-22 * hold(t, 0, .4, 1, 1.4), 0, 0), ('crow', P): lambda t: (0, 40 * soft(t, .5, 1), -20 * soft(t, .5, 1)), ('crow', Z): grow(lambda t: 1 - soft(t, .9, 1.1) + soft(t, 1.3, 1.5))})
    m['shuffle'] = act(1., {('root', R): lambda t: (0, 720 * soft(t, 0, 1), 0), ('arm_{s}', R): lambda t: (0, 0, 80 * soft(t, 0, .4)), ('root', Z): grow(lambda t: 1 - soft(t, .6, 1))})
    m['pose'] = clip(3, True, {**grip, ('arm_r', R): lambda t: (-20, 0, 0), ('body', R): lambda t: (1.6 * S(t * math.tau / 1.5), 0, .4 * S(t * math.tau / 3)), ('crow', Z): grow(lambda t: 0), ('head', R): lambda t: (0, 9 * hump(t, 1.6, 1.8, 2.3), 0)}, .1)
    m['boo'] = act(1.3, {('arm_{s}', R): lambda t: (-165 * hold(t, 0, .35, .5, .7), 0, 30 * hold(t, 0, .35, .5, .7)), ('body', P): lambda t: (0, 9 * hump(t, .1, .4, .6) - 4 * hump(t, .55, .7, 1.1), 0), ('body', R): lambda t: (-14 * hold(t, 0, .35, .45, .6) + 26 * hold(t, .5, .65, .8, 1.3), 0, 0), ('head', R): lambda t: (-20 * hold(t, 0, .3, .5, .7), 0, 0)})
    m['arrive'] = rise(64, grip)
    m['stunned'] = clip(2, True, {('body', P): lambda t: (0, -9, 0), ('leg_{s}', R): lambda t: (-62, 0, 14), ('leg_{s}_low', R): lambda t: (96, 0, 0), ('body', R): lambda t: (16 + 2 * S(t * math.pi), 0, 5 * S(t * math.pi * 2)), ('head', R): lambda t: (26, 0, 10 * S(t * math.pi * 2)), ('arm_{s}', R): lambda t: (-14, 0, 8 + 3 * S(t * math.pi * 2)), ('fork', R): lambda t: (74, 0, 0), ('crow', P): lambda t: (6 * S(t * math.pi) - 10, 16 + 2 * S(t * 12), 8 * C(t * math.pi)), ('crow', R): lambda t: (0, t * 180, 0)}, .1)
    m['death'] = one(3, {('body', R): lambda t: (-80 * soft(t, .5, 1.1), 0, 8 * S(t * 30) * (1 - soft(t, .3, .6))), ('body', P): lambda t: (0, -19 * soft(t, .5, 1.1), 0), ('arm_{s}', R): lambda t: (0, 0, 76 * soft(t, .5, 1.2)), ('leg_{s}', R): lambda t: (76 * soft(t, .6, 1.2), 0, 10 * soft(t, .6, 1.2)), ('crown', P): lambda t: (0, 0, 16 * soft(t, .9, 1.4)), ('crow', P): lambda t: (30 * soft(t, .8, 2), 70 * soft(t, .8, 2.2), 0), **gone()})
    return a, m

# ---------------------------------------------------------------- Hogwash, the Truffle Baron
def hogwash():
    a = Sculpt({'fur': ('fur', ramp('1c110e 32201a 4d3228 6b4838 89604a a87d60 c69c7c')), 'mane': ('fur', ramp('0f0b0e 1f171c 33272d 4a3a40 66535a')), 'skin': ('plate', ramp('5a2a2e 7f4244 a8605d c98479 e4ab9a f4cdbc')),
                'mud': ('fur', ramp('1f150d 33241a 4a3626 634a34 7d6147')), 'tusk': ('horn', IVORY), 'hoof': ('horn', CLAW), 'nose': ('plate', NOSE), 'eye': ('eye', ramp('1a0805 7a1f10 d4481c ff8a3d ffd08a')), 'moss': ('leaf', MOSS),
                'cap': ('plate', ramp('3a1a12 5e2c1c 8a452a b5653c d98d58 f3bb86')), 'stem': ('plate', ramp('8f7a5c b8a27e d9c7a2 f0e4c6')), 'truffle': ('scale', ramp('120d10 231a1c 382a2b 50403d 6c5a52')), 'spark': ('glow', ramp('7a4a08 b97a14 eab030 ffdc70 fff3b8'))})
    a.bone('root'); a.bone('body', 'root', (0, 20, 0)); a.bone('head', 'body', (0, 23, -15)); a.bone('jaw', 'head', (0, 17, -21)); a.bone('ear_{s}', 'head', (6.4, 31, -18)); a.bone('tail', 'body', (0, 25, 20)); a.bone('garden', 'body', (0, 30, 4))
    a.body('body', [(0, 20, 20, 13, 13), (0, 20.5, 12, 19, 18), (0, 21.5, 2, 21, 20), (0, 24, -9, 23, 22), (0, 23.5, -16, 18, 18)], 'fur')
    a.bar('body', (0, 12.4, 16), (0, 12.8, -12), 15, 4, 'mud', t=-.3)
    for y, z0, z1, l, f in ((17, -16, 18, 8, 6), (22, -12, 20, 7, 14), (27, -14, 8, 6, 30)): a.fringe('body', 10.6 if y < 27 else 8, y, z0, z1, l, 'fur' if y > 17 else 'mud', f, t=-.2)
    # A ridge of bristles, tallest over the shoulders.
    for i in range(11):
        z = -19 + i * 3.4; h = 6.5 + 4 * math.exp(-((i - 3) / 2.4) ** 2); y = 33.5 - .09 * (i - 3) ** 2 - (1.4 if i < 1 else 0)
        for x, r in ((-1.6, 10), (1.6, -10)): a.horn('body', arc((x, y - 1.5, z), (x * .1, 1, .35), (x * .16, .5, 1), 3, h / 3), 2.6, .8, 'mane')
    # A garden nobody asked for: moss, toadstools, and the truffles he is so proud of.
    for x, y, z, w, h, l in ((3, 29.4, 3, 7, 3.4, 9), (-10, 29, 5, 7, 3.4, 8), (4, 27.6, 12, 6, 3, 6)): a.leaves('garden', [x, y, z], [w, h, l], 'moss', t=.4)
    for x, y, z, k in ((7, 31.5, 6, 1.1), (-6.6, 31.3, 8, 1.3), (-8.4, 30.6, 3, .8), (6, 29.6, 14, .8)):
        a.box('garden', [x - 1.1 * k, y, z - 1.1 * k], [2.2 * k, 4.6 * k, 2.2 * k], 'stem'); a.box('garden', [x - 3 * k, y + 3.8 * k, z - 3 * k], [6 * k, 2 * k, 6 * k], 'cap', [0, 20, 6]); a.box('garden', [x - 2.1 * k, y + 5.6 * k, z - 2.1 * k], [4.2 * k, 1.4 * k, 4.2 * k], 'cap', [0, 60, 6], t=.8)
        for q in ((-1.6, 1.2), (1.4, -1)): a.box('garden', [x + q[0] * k, y + 5.7 * k, z + q[1] * k], [1.1, .8, 1.1], 'spark', t=1)
    for x, y, z, w in ((9.4, 25.5, 9, 4.6), (-10.4, 26, 12, 4), (-10.8, 25.4, -1, 3.4)): a.box('garden', [x - w / 2, y - w / 2, z - w / 2], [w, w, w], 'truffle', [18, 30, 12]); a.box('garden', [x - w * .32, y - w * .6, z - w * .3], [w * .64, w * 1.2, w * .6], 'truffle', [40, 10, 30], t=.5)
    limbs(a, ((8, 18, -10), (9, 9.5, -11), (9.2, 3.4, -10.6), 7.6, 5), ((7, 17, 13), (8, 9.5, 14.6), (8, 3.4, 13), 8, 5), ('fur', 'mud', 'hoof'), (5.6, 3.4, 6.4), claws=2, claw='hoof')
    # Head: a wedge that ends in a snout like a dinner plate, with one good tusk and one famous one.
    a.body('head', [(0, 24, -14, 16, 16), (0, 23, -20, 15, 14.5), (0, 20.6, -26, 10.5, 10), (0, 19, -32, 8.4, 7.6)], 'fur'); a.bar('head', (0, 22.6, -24), (0, 20.8, -33), 6, 4, 'mud', t=.5)
    a.box('head', [-5, 15, -35.4], [10, 8, 3], 'skin', t=.2); a.box('head', [-4, 16, -36.2], [8, 6, 1.6], 'skin', t=.9)
    for m in (1, -1): a.box('head', [2.1 * m - 1, 17.4, -36.6], [2, 2.8, 1], 'nose', t=-1)
    a.box('head', [-7, 27.6, -24.4], [14, 3, 8], 'mane', [16, 0, 0], t=.3); eyes(a, 'head', 6, 23.4, -23.6, 2.6, yaw=-20)
    for i in range(4): a.lock('head', (-4.5 + 3 * i, 31, -19.5), 4, 5, 'mane', [-50, 0, 0], t=.3)
    a.fringe('head', 7, 20, -24, -12, 8, 'mane', 10)
    a.box('ear_{s}', [4.8, 30, -19.4], [5, 7.4, 2], 'fur', [10, 0, -30], (6.4, 31, -18)); a.box('ear_{s}', [5.8, 30.6, -19.9], [3, 5, 1], 'skin', [10, 0, -30], (6.4, 31, -18))
    a.body('jaw', [(0, 15.4, -20, 9, 5), (0, 14, -31.4, 6.4, 3.4)], 'fur', t=-.5); a.box('jaw', [-2.8, 15.2, -31], [5.6, 1, 9], 'skin', t=-1)
    a.horn('jaw', arc((4, 15, -29), (.9, .2, -.4), (.05, 1, -.2), 5, 2.5), 2.8, .9, 'tusk'); a.horn('jaw', arc((-4, 15, -29), (-.9, .2, -.5), (.1, 1, .1), 7, 2.9), 3.4, 1, 'tusk')
    a.horn('head', arc((4.4, 18, -28), (1, .1, -.2), (.4, 1, .2), 3, 1.6), 1.8, .8, 'tusk', both=True); a.box('jaw', [-7.4, 18, -33.4], [3.6, 1.2, 3.6], 'spark', [0, 0, 14], t=-.6)      # a gold ring, won in a bet
    for i in range(4): g = i * 1.9; a.bar('tail', (1.6 * S(g), 25 + .6 * i, 20 + 1.8 * i), (1.6 * S(g + 1.9), 25.6 + .6 * i, 21.8 + 1.8 * i), 1.7, 1.7, 'skin', .3)
    a.lock('tail', (0, 28.4, 27.6), 3, 5, 'mane', [30, 0, 0])
    m = beast_moves(stride=24, pace=.8, lift=34, breath=2.6, tail=['tail'], sway=12, ears=16); del m['attack']; w = math.tau
    def tuck(k): return {('leg_f{s}', R): lambda t: (k(t), 0, 0), ('leg_f{s}_low', R): lambda t: (-k(t) * .6, 0, 0)}
    m['gore'] = one(1., {('head', R): lambda t: (26 * hold(t, 0, .3, .42, .55) - 40 * hold(t, .42, .58, .7, 1), 10 * hump(t, .4, .6, .9), 0), ('body', R): lambda t: (7 * hold(t, 0, .3, .42, .55) - 12 * hold(t, .42, .58, .7, 1), 0, 0), ('body', P): lambda t: (0, -2 * hold(t, 0, .3, .42, .5) + 2 * hump(t, .42, .6, .9), 3 * hold(t, 0, .3, .4, .5) - 5 * hump(t, .42, .6, .95)), ('jaw', R): lambda t: (12 * hump(t, .4, .6, .9), 0, 0)})
    m['paw'] = one(1.1, {('head', R): lambda t: (22 * hold(t, 0, .3, 1, 1.1), 0, 6 * S(t * 20) * hold(t, .2, .4, .9, 1.1)), ('body', R): lambda t: (6 * hold(t, 0, .3, 1, 1.1), 0, 0), ('leg_fr', R): lambda t: (34 * S(t * w * 2.4), 0, 0), ('leg_fr_low', R): lambda t: (34 * max(0, -C(t * w * 2.4)), 0, 0), ('ear_{s}', R): lambda t: (-30 * soft(t, 0, .3), 0, 0), ('tail', R): lambda t: (-40 * soft(t, 0, .3), 0, 0)})
    run = {}
    for leg, ph in (('leg_fl', 0), ('leg_fr', .6), ('leg_bl', 3.1), ('leg_br', 3.7)):
        run[leg, R] = lambda t, ph=ph: (46 * S(w * t / .4 + ph), 0, 0); run[leg + '_low', R] = lambda t, ph=ph: (48 * max(0, -C(w * t / .4 + ph)), 0, 0)
    m['charge'] = clip(.4, True, {**run, ('head', R): lambda t: (26 + 3 * S(w * t / .4), 0, 0), ('body', R): lambda t: (5 * S(w * t / .4), 0, 0), ('body', P): lambda t: (0, 2 * S(w * t / .4 + 1), 0), ('ear_{s}', R): lambda t: (-44, 0, 0)}, .04)
    m['wallow'] = one(2., {('body', R): lambda t: (0, 0, 16 * S(t * 19) * hold(t, .3, .5, 1.5, 1.9)), ('body', P): lambda t: (0, -5 * hold(t, 0, .3, 1.5, 2), 0), ('head', R): lambda t: (0, 16 * S(t * 19 + 1) * hold(t, .3, .5, 1.5, 1.9), 0), ('ear_{s}', R): lambda t: (0, 0, 30 * S(t * 19) * hold(t, .3, .5, 1.5, 1.9)), ('leg_{s}', R): lambda t: (0, 0, 0), ('tail', R): lambda t: (0, 40 * S(t * 30), 0), ('leg_f{s}', R): lambda t: (-20 * hold(t, 0, .3, 1.5, 2), 0, 0), ('leg_f{s}_low', R): lambda t: (34 * hold(t, 0, .3, 1.5, 2), 0, 0), ('leg_b{s}_low', R): lambda t: (30 * hold(t, 0, .3, 1.5, 2), 0, 0), ('leg_b{s}', R): lambda t: (-22 * hold(t, 0, .3, 1.5, 2), 0, 0)})
    m['snack'] = one(2., {('head', R): lambda t: (40 * hold(t, 0, .3, 1.5, 1.8) + 7 * S(t * 18) * hold(t, .3, .5, 1.4, 1.6), 9 * S(t * 7) * hold(t, .3, .5, 1.4, 1.6), 0), ('body', R): lambda t: (9 * hold(t, 0, .3, 1.5, 1.8), 0, 0), ('jaw', R): lambda t: (18 * abs(S(t * 13)) * hold(t, .5, .6, 1.8, 2), 0, 0), ('tail', R): lambda t: (0, 50 * S(t * 26), 0), ('garden', Z): grow(lambda t: 1 + .2 * hump(t, 1.4, 1.7, 2))})
    m['arrive'] = rise(44, {('head', R): lambda t: (-30 * hold(t, 1.1, 1.4, 1.6, 2), 0, 14 * S(t * 24) * hold(t, 1, 1.2, 1.6, 2)), ('jaw', R): lambda t: (26 * hold(t, 1.1, 1.4, 1.6, 2), 0, 0)})
    m['stunned'] = clip(2, True, {('body', P): lambda t: (0, -9, 0), ('body', R): lambda t: (-9 + S(t * w), 0, 2 * S(t * w / 2)), ('leg_f{s}', R): lambda t: (-34, 0, 12), ('leg_f{s}_low', R): lambda t: (10, 0, 0), ('leg_b{s}', R): lambda t: (-70, 0, 20), ('leg_b{s}_low', R): lambda t: (50, 0, 0), ('head', R): lambda t: (12 + 6 * S(t * w), 0, 16 * C(t * w)), ('jaw', R): lambda t: (16, 0, 6 * S(t * w)), ('ear_{s}', R): lambda t: (30, 0, 20)}, .1)
    m['death'] = one(3, {('body', R): lambda t: (0, 0, 90 * soft(t, .4, 1)), ('body', P): lambda t: (0, -9 * soft(t, .4, 1) + 4 * hump(t, 0, .3, .6), 0), ('leg_{s}', R): lambda t: (0, 0, 0), ('leg_f{s}', R): lambda t: (-24 * soft(t, .6, 1.1) + 10 * S(t * 24) * hold(t, .9, 1.1, 1.6, 2.2), 0, 0), ('leg_b{s}', R): lambda t: (26 * soft(t, .6, 1.1) + 10 * S(t * 24 + 2) * hold(t, .9, 1.1, 1.6, 2.2), 0, 0), ('head', R): lambda t: (-16 * soft(t, .5, 1), 0, 0), ('jaw', R): lambda t: (20 * soft(t, .6, 1.1), 0, 0), **gone()})
    for c in m.values(): c['bones'] = {k: v for k, v in c['bones'].items() if k in a.by}
    return a, m
def truffle():
    a = Sculpt({'dirt': ('leaf', ramp('1f150d 35251a 4e3926 6a5036 866a4a')), 'truffle': ('scale', ramp('140e12 271d20 3f3031 5a4843 7b685d')), 'spark': ('glow', ramp('7a4a08 b97a14 eab030 ffdc70 fff3b8')), 'moss': ('leaf', MOSS)})
    a.bone('root'); a.bone('heart', 'root', (0, 6, 0))
    for i in range(7): g = i * .9; a.box('root', [7 * S(g) - 3, -1, 7 * C(g) - 3], [6, 3.6 + i % 3, 6], 'dirt', [10, 50 * i, 8], t=.2 * (i % 2))
    a.leaves('root', [-10, 0, -3], [6, 4, 6], 'moss'); a.box('heart', [-5, 1, -5], [10, 9, 10], 'truffle', [8, 20, 0]); a.box('heart', [-6, 3, -4], [12, 6, 8], 'truffle', [0, 60, 10], t=.4); a.box('heart', [-3.5, .8, -6], [7, 11, 12], 'truffle', [0, 40, 0], t=.3)
    for x, y, z in ((3, 9.6, 2), (-4, 8, -3), (5, 5, -4), (-5.6, 5, 3), (0, 6, -6.2)): a.box('heart', [x - .8, y - .8, z - .8], [1.8, 1.8, 1.8], 'spark', [30, 40, 0], t=.6)
    return a, {'idle': clip(1.5, True, {('heart', Z): lambda t: [1 + .06 * S(t * math.tau / 1.5)] * 3})}

# ---------------------------------------------------------------- Kermudgeon, the Grump of the Bog
def kermudgeon():
    a = Sculpt({'skin': ('scale', ramp('101a12 1d2e1d 31482a 4a6638 678549 8aa563 b3c78a')), 'belly': ('scale', ramp('5e5a36 7f7a4a a39c62 c4bd82 dfd9a6 f2eecb')), 'wart': ('plate', ramp('3a2a18 5f4426 8a6434 b58a4a d9b46e')), 'mouth': ('plate', ramp('3a0d1a 5f1a2c 8f3044 bd5563 e0888a')),
                'tongue': ('plate', ramp('7a1f3a a8345a d4567c ee84a0 ffb6c4')), 'eye': ('eye', ramp('1a0f04 8a5a08 e0a41c ffd24a fff0a6')), 'lid': ('scale', ramp('141f14 24381f 3c552d 58743e 7a9654')), 'moss': ('leaf', MOSS), 'pad': ('leaf', ramp('12301c 1f4a28 30683a 4a8a4c 74ae66')),
                'bloom': ('leaf', ramp('7a2450 b04478 dd74a2 f7a8c6 ffdcea')), 'reed': ('bark', ramp('2c2a12 4a481d 6e6a2c 95903f bcb65c')), 'cat': ('fur', ramp('2a160c 4a2916 6e4022 945b34')), 'lamp': ('glow', ramp('3a6a10 6aa018 a6d63a d8f57c f6ffc8')), 'nail': ('horn', CLAW)})
    a.bone('root'); a.bone('body', 'root', (0, 12, 4)); a.bone('head', 'body', (0, 20, -8)); a.bone('jaw', 'head', (0, 15, -6)); a.bone('tongue', 'head', (0, 15.6, -12)); a.bone('sac', 'jaw', (0, 11, -14)); a.bone('lid_{s}', 'head', (9.5, 31, -12)); a.bone('bog', 'body', (0, 28, 6))
    a.bone('arm_{s}', 'body', (15, 14, -8)); a.bone('arm_{s}_low', 'arm_{s}', (20, 8, -12)); a.bone('leg_{s}', 'body', (13, 12, 12)); a.bone('leg_{s}_low', 'leg_{s}', (22, 12, 2)); a.bone('foot_{s}', 'leg_{s}_low', (20, 2, 12))
    a.body('body', [(0, 14, 20, 18, 14), (0, 15.5, 12, 30, 24), (0, 16, 2, 36, 29), (0, 16, -8, 33, 25)], 'skin'); a.bar('body', (0, 4.4, 14), (0, 4.6, -12), 26, 7, 'belly', t=-.3)
    for x, y, z, w in ((14, 24, 4, 5), (17, 18, 8, 4), (12, 22, 14, 4.4), (16.6, 21, -3, 3.6), (9, 20, 19, 4)): a.box('body', [x - w / 2, y - w / 2, z - w / 2], [w, w, w], 'wart', [20, 35, 10], both=True); a.box('body', [x - w / 4, y + w * .2, z - w / 4], [w / 2, w * .6, w / 2], 'wart', [20, 35, 10], (x, y, z), both=True, t=1)
    # The pond he wears: moss, lilies, reeds, and two lanterns somebody lost.
    a.leaves('bog', [-13, 27, -5], [26, 4.6, 22], 'moss', t=.1); a.leaves('bog', [-9, 29.6, -2], [18, 3.4, 16], 'moss', [0, 20, 0], .6)
    for x, y, z, w, r in ((7, 32.6, 2, 9, 10), (-8, 32.4, 8, 8, 50), (-4, 33, -2, 6, 80)): a.box('bog', [x - w / 2, y, z - w / 2], [w, .8, w], 'pad', [3, r, -4]); a.box('bog', [x - w * .35, y + .1, z - w * .6], [w * .7, .8, w * 1.2], 'pad', [3, r, -4], (x, y, z), t=.3)
    for i in range(6): g = i * math.tau / 6; a.box('bog', [7 - 1.4, 33, 2], [2.8, .8, 4.4], 'bloom', [-38, math.degrees(g), 0], (7, 33.4, 2), t=.4)
    a.box('bog', [6, 33.4, 1], [2, 2.4, 2], 'lamp', t=.6)
    for x, z, h, l in ((-10, 1, 17, -5), (-7, 11, 21, 4), (3, 12, 18, 8), (10, 9, 15, -8), (-11, 7, 13, -12)): b = math.radians(l); q = (x + h * S(b), 30 + h, z + 1); a.bar('bog', (x, 30, z), q, 1.1, 1.1, 'reed'); a.bar('bog', lerp((x, 30, z), q, .68), lerp((x, 30, z), q, .95), 2.6, 2.6, 'cat')
    for x, z, r, h in ((-6, 3, 20, 10), (4, 8, -30, 11), (10, 4, 50, 8), (-9, 10, 80, 9)): a.box('bog', [x - 3, 30, z], [6, h, .3], 'reed', [8, r, 6], cut=0, t=.3, faces=('north', 'south'))
    # Head: mostly mouth. The mouth is mostly corners, and they all point down.
    a.body('head', [(0, 21, -6, 32, 15), (0, 20.6, -14, 32, 13), (0, 19.4, -21, 25, 9)], 'skin'); a.box('head', [-14, 14.4, -22.4], [28, 2, 16], 'mouth', t=-.5)
    for m in (1, -1): a.box('head', [14.4 * m - 2, 10.4, -18], [4, 6.6, 9], 'skin', [0, 0, 14 * m], t=-.2); a.box('head', [3 * m - .8, 23.6, -24.2], [1.6, 1.4, 1], 'mouth', t=-1)
    for m in (1, -1): a.box('head', [9.5 * m - 5, 25, -18], [10, 9, 11], 'skin', [0, -12 * m, 0], t=.3); a.box('head', [9.5 * m - 3.9, 26, -19.1], [7.8, 6, 3], 'eye', [0, -12 * m, 0], (9.5 * m, 29, -12), t=.2)
    a.box('lid_{s}', [3.8, 30, -20], [11.4, 3.2, 10], 'lid', [12, -12, 17], (9.5, 31, -12), t=.5); a.box('lid_{s}', [4.2, 32.2, -18], [10.4, 2, 9], 'wart', [12, -12, 17], (9.5, 31, -12))
    for x, y, z, w in ((3, 27, -12, 3), (-5, 27.2, -8, 3.6), (1, 24.6, -20, 2.6)): a.box('head', [x - w / 2, y - w / 2, z - w / 2], [w, w, w], 'wart', [25, 30, 10], t=.4)
    a.body('jaw', [(0, 10.6, -6, 30, 9), (0, 10, -15, 28, 8), (0, 10.6, -20, 21, 6)], 'belly'); a.box('jaw', [-12.4, 13.2, -21], [24.8, 1.6, 15], 'mouth'); a.body('sac', [(0, 8, -10, 18, 8), (0, 7.6, -19, 14, 7)], 'belly', t=.5)
    a.body('tongue', [(0, 15.4, -10, 7, 2.4), (0, 15.6, -19, 6, 2.2)], 'tongue'); a.box('tongue', [-4, 14.2, -23], [8, 3.6, 5], 'tongue', t=.6)
    for s, m in (('l', 1), ('r', -1)):
        a.leg(f'arm_{s}', (15 * m, 15, -8), (20 * m, 8, -12), 8, 8, 'skin'); a.leg(f'arm_{s}_low', (20 * m, 8.6, -12), (19 * m, 1.6, -15), 6, 6, 'skin', t=.2)
        for i in range(4): g = math.radians(-58 + 34 * i); d = (S(g) * 1, 0, -C(g)); p = (19 * m, 1.3, -15); a.horn(f'arm_{s}_low', [p, (p[0] + 5 * d[0], 1.5, p[2] + 5 * d[2]), (p[0] + 8 * d[0], .9, p[2] + 8 * d[2])], 2.6, 2, 'skin', t=.6); a.box(f'arm_{s}_low', [p[0] + 8.6 * d[0] - 1.5, 0, p[2] + 8.6 * d[2] - 1.5], [3, 2, 3], 'wart', t=.6)
        a.leg(f'leg_{s}', (13 * m, 13, 13), (23 * m, 13, 1), 12, 11, 'skin', 2); a.leg(f'leg_{s}_low', (23 * m, 12, 2), (20 * m, 3, 13), 7.6, 8, 'skin', t=-.2); a.body(f'foot_{s}', [(20 * m, 2.2, 14, 7, 4), (23 * m, 1.8, 2, 8, 3.4)], 'skin')
        for i in range(3): g = math.radians(-30 + 34 * i) * m; p = (23 * m, 1.3, 1); a.horn(f'foot_{s}', [p, (p[0] + 6 * S(g), 1.4, p[2] - 6 * C(g)), (p[0] + 10 * S(g), .8, p[2] - 10 * C(g))], 3, 2, 'skin', t=.6); a.box(f'foot_{s}', [p[0] + 10 * S(g) - 1.6, 0, p[2] - 10 * C(g) - 1.6], [3.2, 2, 3.2], 'wart', t=.6)
    w = math.tau; frown = {('lid_{s}', R): lambda t: (0, 0, 0)}
    m = {}
    m['idle'] = clip(3, True, {('body', P): lambda t: (0, .6 * S(w * t / 3), 0), ('sac', Z): lambda t: [1 + .5 * hump(t, .4, .9, 1.6)] * 3, ('lid_{s}', P): lambda t: (0, -4.5 * hump(t, 2.2, 2.35, 2.5), 0), ('bog', R): lambda t: (S(w * t / 3 + 1), 0, 1.2 * S(w * t / 3)), ('head', R): lambda t: (1.2 * S(w * t / 3), 0, 0)}, .1)
    def leap(t, a0, b0, c0, h): u = max(0, min(1, (t - a0) / (c0 - a0))); return h * 4 * u * (1 - u)
    def spring(t, go, land): return hold(t, go - .05, go + .12, land - .1, land)
    def frog(length, go, land, h, loop=False, crouch=6):
        k = lambda t: crouch * hold(t, 0, go * .8, go, go + .08) + crouch * .9 * hold(t, land - .02, land + .08, land + .15, min(length, land + .5)); f = lambda t: spring(t, go, land)
        return clip(length, loop, {('body', P): lambda t: (0, leap(t, go, 0, land, h) - k(t), 0), ('body', R): lambda t: (-16 * f(t) * (1 - 2 * soft(t, (go + land) / 2, land)), 0, 0), ('leg_{s}', R): lambda t: (86 * f(t), 0, 0), ('leg_{s}_low', R): lambda t: (-74 * f(t), 0, 0), ('foot_{s}', R): lambda t: (60 * f(t), 0, 0), ('arm_{s}', R): lambda t: (40 * f(t) - k(t) * 2, 0, 18 * f(t)), ('bog', R): lambda t: (8 * f(t), 0, 0)}, .05)
    m['walk'] = frog(.8, .15, .6, 11, True, 3)
    m['hop'] = frog(1.5, .5, 1., 0, crouch=8)
    m['tongue'] = one(1.7, {('jaw', R): lambda t: (26 * hold(t, .1, .4, 1.3, 1.6), 0, 0), ('head', R): lambda t: (-16 * hold(t, 0, .35, .65, .8) + 6 * hump(t, .7, .85, 1.3), 0, 0), ('tongue', Z): lambda t: (1, 1, 1 + 9 * hold(t, .7, .82, .95, 1.3)), ('sac', Z): grow(lambda t: 1 + .7 * hold(t, .1, .5, .7, .85)), ('body', P): lambda t: (0, -3 * hold(t, 0, .4, .7, .8), 4 * hold(t, 0, .5, .7, .8) - 3 * hump(t, .7, .85, 1.3))})
    m['chomp'] = one(1., {('jaw', R): lambda t: (34 * hold(t, 0, .2, .4, .5), 0, 0), ('head', R): lambda t: (-20 * hold(t, 0, .25, .4, .5) + 9 * hump(t, .42, .55, .9), 0, 0), ('body', P): lambda t: (0, 2 * hold(t, 0, .25, .4, .5), 3 * hold(t, 0, .25, .4, .5) - 7 * hump(t, .4, .52, .9)), ('tongue', Z): lambda t: (1, 1, .5)})
    m['belch'] = one(1.9, {('sac', Z): grow(lambda t: 1 + 1.6 * hold(t, .1, .8, .9, 1.1)), ('head', R): lambda t: (-12 * hold(t, .2, .8, .9, 1) + 8 * hold(t, .9, 1.05, 1.5, 1.8), 0, 0), ('jaw', R): lambda t: (32 * hold(t, .88, 1, 1.5, 1.8), 0, 2 * S(t * 60) * hold(t, .9, 1, 1.4, 1.5)), ('body', P): lambda t: (0, 3 * hold(t, .2, .8, .9, 1), 0), ('lid_{s}', P): lambda t: (0, -3 * hold(t, .8, .95, 1.5, 1.7), 0)})
    m['croak'] = one(1.5, {('sac', Z): grow(lambda t: 1 + 1.3 * (hump(t, .1, .4, .6) + hump(t, .6, .9, 1.2))), ('head', R): lambda t: (-26 * hold(t, 0, .3, 1, 1.4), 0, 0), ('jaw', R): lambda t: (20 * (hump(t, .3, .5, .65) + hump(t, .8, 1, 1.2)), 0, 0), ('body', R): lambda t: (-8 * hold(t, 0, .3, 1, 1.4), 0, 0)})
    m['arrive'] = rise(46, {('jaw', R): lambda t: (30 * hold(t, 1.1, 1.4, 1.6, 2), 0, 0)})
    m['stunned'] = clip(2, True, {('jaw', R): lambda t: (30, 0, 0), ('tongue', R): lambda t: (30, 16 * S(w * t / 2), 0), ('tongue', Z): lambda t: (1.1, 1.1, 2.2), ('body', P): lambda t: (0, -4, 0), ('head', R): lambda t: (10, 0, 7 * S(w * t / 2)), ('arm_{s}', R): lambda t: (-20, 0, 24), ('leg_{s}', R): lambda t: (0, 0, 10), ('lid_{s}', P): lambda t: (0, -3, 0), ('bog', R): lambda t: (0, 0, 4 * S(w * t))}, .1)
    m['death'] = one(3, {('body', R): lambda t: (0, 0, 180 * soft(t, .3, .9)), ('body', P): lambda t: (0, 16 * hump(t, .1, .5, .95) + 8 * soft(t, .5, .9), 0), ('bog', Z): grow(lambda t: 1 - soft(t, .5, .8)), ('leg_{s}', R): lambda t: (0, 0, -20 * soft(t, .7, 1.2) + 8 * S(t * 20) * hold(t, 1, 1.2, 1.8, 2.3)), ('jaw', R): lambda t: (24 * soft(t, .7, 1.1), 0, 0), ('tongue', Z): lambda t: (1, 1, 1 + 1.4 * soft(t, 1, 1.4)), **gone()})
    return a, m

# ---------------------------------------------------------------- Prickly Pete, the Desert Gunslinger
def prickly_pete():
    a = Sculpt({'green': ('bark', ramp('10261a 1b3f28 2b5c38 41794a 5f9a60 88bb7e b5d9a3')), 'spine': ('horn', ramp('5a4630 8f7448 c4a86e e9d6a0 fff6d8')), 'bloom': ('leaf', ramp('7a1434 b5244c e84a6e ff86a0 ffc8d2')), 'heart': ('glow', ramp('b36a08 e49a1a ffc83e ffe88a fffbdc')),
                'hat': ('bark', ramp('1a100c 332017 503325 6f4a35 90664a b2876a')), 'band': ('plate', ramp('4a0f12 7a1d1c a8332a cf5840 ea8a68')), 'scarf': ('fur', ramp('4a0e14 7c1a20 ab2c2c d14c3e ec7c62')), 'leather': ('plate', ramp('21130d 3f2618 603c26 845637 a8764e')),
                'gold': ('plate', ramp('6b3c0c 9c6114 cf9224 f0bf48 fce48c fff8cf')), 'dark': ('plate', ramp('08120c 0f2016 183024 244234')), 'eye': ('glow', ramp('a33a06 dd6a10 ff9d22 ffc94f ffeb99')), 'straw': ('horn', ramp('6b5426 97793a c4a354 e6cc82'))})
    a.bone('root'); a.bone('body', 'root', (0, 16, 0)); a.bone('head', 'body', (0, 44, 0)); a.bone('hat', 'head', (0, 57, 0)); a.bone('blooms', 'body', (0, 34, 0)); a.bone('spines', 'body', (0, 32, 0)); a.bone('crest', 'head', (0, 50, 0)); a.bone('scarf', 'body', (0, 44, 0))
    a.bone('arm_{s}', 'body', (10, 36, 0)); a.bone('arm_{s}_low', 'arm_{s}', (19, 34, 0)); a.bone('leg_{s}', 'body', (4.6, 17, 0)); a.bone('leg_{s}_low', 'leg_{s}', (5.4, 9, -1))
    def ribs(b, x, y0, y1, r, z=0, n=8, **k):
        """A ribbed column: that is what makes it a cactus and not a cucumber."""
        for i in range(n // 2): a.box(b, [x - r, y0 - .04 * i, z - r * .42], [2 * r, y1 - y0 + .08 * i, r * .84], 'green', [0, i * 360 / n, 0], (x, 0, z), t=.35 * (i % 2), **k)
    ribs('body', 0, 15, 45, 9.4); ribs('body', 0, 19, 41, 10.6); ribs('head', 0, 44, 57, 8.6); ribs('head', 0, 46, 55, 9.6); ribs('head', 0, 56, 59, 6.6)
    for s, m in (('l', 1), ('r', -1)):                            # arms out and up, as cactuses do; hands that are quicker than they look
        a.bar(f'arm_{s}', (7 * m, 35.5, 0), (20 * m, 34, 0), 8.4, 8.4, 'green', 1); a.bar(f'arm_{s}', (7 * m, 35.5, 0), (20 * m, 34, 0), 6.4, 10, 'green', .6, t=.4); ribs(f'arm_{s}_low', 19.4 * m, 30.6, 44, 4.6); ribs(f'arm_{s}_low', 19.4 * m, 32, 42, 5.3); a.box(f'arm_{s}_low', [19.4 * m - 5.6, 39, -5.6], [11.2, 2.6, 11.2], 'leather')
        for k in range(3): x = 19.4 * m + (k - 1) * 3.2; a.horn(f'arm_{s}_low', [(x, 43, 0), (x + .5 * (k - 1), 47, -.6), (x + .6 * (k - 1), 50, -1.4)], 3, 2.2, 'green', t=.6)
        a.horn(f'arm_{s}_low', [(15.6 * m, 41.6, -1), (13 * m, 45, -2.4)], 2.8, 2.2, 'green', t=.6)
        ribs(f'leg_{s}', 4.8 * m, 8, 18, 4.6); ribs(f'leg_{s}_low', 5.4 * m, 2, 10, 4.2, -.8); a.box(f'leg_{s}_low', [5.4 * m - 4.6, 0, -8], [9.2, 5, 12], 'leather'); a.box(f'leg_{s}_low', [5.4 * m - 5, 5, -5.6], [10, 4.6, 9.6], 'leather', t=.3); a.box(f'leg_{s}_low', [5.4 * m - 1, 2.4, 3.6], [2, 1.4, 4], 'gold')
        a.box(f'leg_{s}_low', [5.4 * m - .5, 1, 6.6], [1, 4, 4], 'gold', [45, 0, 0])
    # Spines in rows; they leave all at once.
    for i in range(8):
        g = i * math.tau / 8 + .39
        for j in range(5): y = 19 + 5.4 * j + (i % 2) * 2.4; d = (S(g), .12, C(g)); p = (10 * d[0], y, 10 * d[2]); a.horn('spines', [p, tuple(p[k] + d[k] * (4.6 + (i + j) % 3) for k in range(3))], 1, .6, 'spine', t=.5)
        for y in (47.6, 53): d = (S(g), .2, C(g)); a.horn('crest', [(9 * d[0], y, 9 * d[2]), (13 * d[0], y + 1, 13 * d[2])], 1, .6, 'spine', t=.5) if C(g) > -.9 and not (C(g) < -.5) else None
    for s, m in (('l', 1), ('r', -1)):
        for i in range(6): g = i * 1.05; a.horn(f'arm_{s}_low', [(19.4 * m + 5 * S(g), 33 + 3 * (i % 3), 5 * C(g)), (19.4 * m + 8.6 * S(g), 33.6 + 3 * (i % 3), 8.6 * C(g))], .9, .6, 'spine', t=.5)
    # Flowers that only open when he has nothing left to shoot.
    for x, y, z, yaw, tilt, k in ((0, 31, -9.6, 0, -84, 1.3), (7.6, 24, -6.6, -46, -80, .9), (-7.6, 37, -6.4, 46, -80, .95), (9.4, 31, 3, -110, -76, .9), (-9.2, 24, 3, 110, -76, .9), (0, 33, 10, 180, -80, 1)):
        r = math.radians(yaw)
        for i in range(6): g = math.radians(60 * i); u, v = S(g) * 3.4 * k, C(g) * 3.4 * k; c = (x + u * C(r), y + v, z + u * S(r)); a.box('blooms', [c[0] - 1.6 * k, c[1] - 1.6 * k, c[2] - 1.1], [3.2 * k, 3.2 * k, 2], 'bloom', [0, yaw, 45], t=.3 * (i % 2))
        a.box('blooms', [x - 1.7 * k, y - 1.7 * k, z - 1.7], [3.4 * k, 3.4 * k, 3.2], 'heart', [0, yaw, 0], t=.6)
    # Face: two narrow eyes, a moustache of spines and a stalk of straw in the corner of the mouth.
    for m in (1, -1): a.box('head', [4 * m - 2.4, 50, -10.2], [4.8, 2.4, 1.6], 'dark', [0, 0, 9 * m]); a.box('head', [4 * m - 1.3, 50.2, -10.6], [2.6, 1.5, 1.4], 'eye', [0, 0, 9 * m], t=.4); a.box('head', [4 * m - 3, 52.2, -10.9], [6, 1.7, 2.4], 'green', [0, 0, 14 * m], t=1)
    a.box('head', [-2.6, 46, -10.1], [5.2, 1, 1.2], 'dark')
    for i in range(4): a.horn('head', arc((.6 + 1.5 * i, 48.2 - .2 * i, -9.8), (.5, -.3, -.5), (1, -.4 + .3 * i, .1), 3, 1.5), 1.2, .7, 'spine', both=True)
    a.bar('head', (2, 46.4, -10), (5.4, 45.4, -16), .9, .9, 'straw'); a.box('head', [4.6, 44.8, -18], [1.8, 1.8, 2.4], 'straw', t=1)
    for k in range(3): a.box('hat', [-13, 56.6 + .03 * k, -13], [26, 1.5, 26], 'hat', [-4, 30 * k, 4], (0, 57, 0))
    a.box('hat', [-17, 57.4, -6], [6, 1.6, 12], 'hat', [0, 0, -34], (-12, 57, 0), t=.4); a.box('hat', [11, 57.4, -6], [6, 1.6, 12], 'hat', [0, 0, 34], (12, 57, 0), t=.4)
    for k in range(2): a.box('hat', [-7, 58, -7], [14, 7.6, 14], 'hat', [-4, 45 * k, 4], (0, 58, 0), t=.3)
    a.box('hat', [-7.6, 58, -7.6], [15.2, 2.6, 15.2], 'band', [-4, 0, 4], (0, 58, 0)); a.box('hat', [-7, 65, -6], [14, 2.2, 4.4], 'hat', [-4, 0, 10], (0, 58, 0), t=.6); a.box('hat', [-2, 58.4, -9], [4, 3.6, 1.6], 'gold', [-4, 0, 4], (0, 58, 0), t=.5)
    for k in range(4): a.box('scarf', [-10.6, 41.6 - .05 * k, -4.6], [21.2, 4.4, 9.2], 'scarf', [0, 45 * k, 0], t=.25 * (k % 2))
    a.lock('scarf', (0, 43, -11.2), 13, 9, 'scarf', [-8, 0, 0], t=.4); a.lock('scarf', (-4, 43.5, 10.6), 5, 15, 'scarf', [12, 0, 8]); a.lock('scarf', (2, 43.5, 10.6), 5, 12, 'scarf', [16, 0, -8], t=-.3)
    a.box('body', [-11, 17.4, -11], [22, 3, 22], 'leather'); a.box('body', [-10.6, 17.6, -10.6], [21.2, 2.8, 21.2], 'leather', [0, 45, 0], t=.4); a.box('body', [-3, 16.6, -12.4], [6, 4.6, 2], 'gold', t=.4)
    w = math.tau; BARE = {('blooms', Z): grow(lambda t: 0)}
    m = biped_moves(stride=26, pace=1., breath=3, arms=10, lean=3); del m['attack']
    m['quills_on'] = clip(1, True, BARE); m['quills_off'] = clip(1, True, {('spines', Z): grow(lambda t: 0), ('crest', Z): grow(lambda t: 0), ('blooms', Z): grow(lambda t: 1 + .05 * S(w * t))})
    out = lambda t: hold(t, .1, .4, .9, 1.1)
    m['hug'] = one(1.2, {('arm_{s}', R): lambda t: (0, 34 * hold(t, 0, .35, .5, .6) - 92 * hold(t, .5, .66, .8, 1.1), 0), ('arm_{s}_low', R): lambda t: (-50 * hold(t, .1, .4, .9, 1.2), 0, 0), ('body', R): lambda t: (-9 * hold(t, 0, .35, .5, .6) + 14 * hump(t, .5, .68, 1.1), 0, 0), ('body', P): lambda t: (0, 0, -5 * hump(t, .5, .68, 1.1))})
    m['volley'] = one(1.9, {('body', P): lambda t: (0, -4 * hold(t, 0, .4, .9, 1), 0), ('leg_{s}_low', R): lambda t: (24 * hold(t, 0, .4, .9, 1), 0, 0), ('leg_{s}', R): lambda t: (-18 * hold(t, 0, .4, .9, 1), 0, 0), ('spines', Z): lambda t: [1 + .6 * hold(t, .4, .9, 1.7, 1.9), 1, 1 + .6 * hold(t, .4, .9, 1.7, 1.9)], ('arm_{s}', R): lambda t: (0, 0, 24 * hold(t, .9, 1, 1.5, 1.8)), ('body', R): lambda t: (0, 2.4 * S(t * 50) * hold(t, .3, .5, .9, 1) + 360 * soft(t, .95, 1.7), 0)})
    low = lambda t: 1
    m['duel'] = clip(4, False, {('arm_{s}', R): lambda t: (0, -16 * soft(t, 0, .3), -32 * soft(t, 0, .3)), ('arm_{s}_low', R): lambda t: (150 * soft(t, 0, .4), 0, 0), ('leg_{s}', R): lambda t: (0, 0, 12 * soft(t, 0, .3)), ('head', R): lambda t: (10 * soft(t, .1, .5), 0, 0), ('hat', R): lambda t: (7 * hump(t, .6, .8, 1.2), 0, 0), ('body', R): lambda t: (S(t * 3), 0, 0), ('scarf', R): lambda t: (0, 3 * S(t * 2), 0)}, .05)
    m['draw'] = one(.9, {('arm_r', R): lambda t: (0, 76 * hold(t, 0, .07, .5, .9), 8 * hump(t, .05, .14, .4)), ('arm_r_low', R): lambda t: (90 * hold(t, 0, .05, .5, .9), 0, 0), ('arm_l', R): lambda t: (0, 12, 26), ('body', R): lambda t: (-9 * hump(t, .04, .14, .5), -14 * hold(t, 0, .07, .5, .9), 0), ('hat', P): lambda t: (0, 2.4 * hump(t, .04, .14, .4), 0)})
    m['tumble'] = one(1.3, {('leg_r', R): lambda t: (42 * hold(t, 0, .35, .45, .55) - 76 * hump(t, .45, .6, 1), 0, 0), ('leg_r_low', R): lambda t: (40 * hold(t, 0, .35, .45, .55), 0, 0), ('body', R): lambda t: (8 * hold(t, 0, .35, .45, .55) - 12 * hump(t, .45, .6, 1.1), 0, 0), ('arm_{s}', R): lambda t: (0, 0, 20 * hump(t, .2, .5, 1))})
    m['arrive'] = rise(68, {('hat', P): lambda t: (0, 8 * hump(t, 1.2, 1.5, 1.9), 0)})
    m['stunned'] = clip(2, True, {('body', P): lambda t: (0, -8, 0), ('leg_{s}', R): lambda t: (-74, 0, 14), ('leg_{s}_low', R): lambda t: (40, 0, 0), ('body', R): lambda t: (8, 0, 4 * S(w * t / 2)), ('head', R): lambda t: (14, 0, 12 * S(w * t / 2)), ('hat', P): lambda t: (0, -3, -5), ('hat', R): lambda t: (22, 0, 12), ('arm_{s}', R): lambda t: (0, 0, -40), ('arm_{s}_low', R): lambda t: (130, 0, 0)}, .1)
    m['death'] = one(3, {('body', R): lambda t: (88 * soft(t, 1, 1.6), 34 * hold(t, .1, .4, .8, 1.1), 0), ('body', P): lambda t: (0, -8 * soft(t, 1, 1.6), 0), ('head', R): lambda t: (-18 * hold(t, .2, .5, .9, 1.2), 0, 0), ('hat', P): lambda t: (0, 24 * hump(t, .9, 1.3, 1.9), -34 * soft(t, .9, 1.9)), ('hat', R): lambda t: (0, 400 * soft(t, .9, 1.9), 0), ('leg_{s}', R): lambda t: (-88 * soft(t, 1, 1.6) * 0, 0, 0), ('blooms', Z): grow(lambda t: soft(t, 1.6, 2.2)), **gone()})
    return a, m

# ---------------------------------------------------------------- Old Wobbly, the Tower of Stones
STONES = ((15, 11, 'slab'), (13.4, 10.4, 'warm'), (12, 9.6, 'slab'), (10.6, 9, 'pale'), (9, 8, 'warm'))         # half width, height, colour: bottom up
def wobbly():
    a = Sculpt({'slab': ('plate', ramp('262a30 3a4047 525a62 6d767e 8b949a aab2b5 cbd1d0')), 'warm': ('plate', ramp('33291f 4d3f31 6b5946 8a755d a99377 c6b295 e2d2b6')), 'pale': ('plate', ramp('3f4440 5b625b 7b837a 9ba399 bbc2b5 d9ddd0')), 'moss': ('leaf', MOSS), 'rune': ('glow', ramp('0f5a52 1c8f7c 36c9a6 7cf0cc ccffec')),
                'dark': ('plate', ramp('0d1013 171c20 232a2f')), 'eye': ('glow', ramp('0f5a52 1c8f7c 36c9a6 7cf0cc ccffec')), 'grass': ('leaf', ramp('28401a 3f6224 5e8a34 87b04e b4d47a')), 'petal': ('leaf', ramp('9a7ab8 c4a4dc e6d0f2 ffffff'))})
    a.bone('root'); a.bone('foot_{s}', 'root', (8, 3, 0)); y = 5.; prev = 'root'; a.bone('arms', 'root', (0, 30, 0))
    def boulder(b, x, y, z, r, h, mat, yaw=0, t=0):
        """A river stone: wide in the middle, rounded off above and below."""
        for k, (f, y0, y1) in enumerate(((.74, 0, 1), (1, .2, .8), (.9, .08, .92))):
            for q in (0, 45): a.box(b, [x - r * f, y + h * y0 - .03 * k, z - r * f * (.8 if q == 0 else .72)], [2 * r * f, h * (y1 - y0), 2 * r * f * (.8 if q == 0 else .72)], mat, [0, yaw + q + 9 * k, 0], (x, 0, z), t=t + (.3 if q else 0))
    for i, (r, h, mat) in enumerate(STONES):
        prev2 = f'stone{i}'; b = f'rock{i}'; a.bone(prev2, prev, (0, y, 0)); a.bone(b, prev2, (0, y, 0)); boulder(b, 0, y, 0, r, h, mat, 24 * i); prev = prev2
        for k in range(3): g = math.radians(-35 + 35 * k + 15 * (i % 2)); a.box(b, [r * .93 * S(g) - .7, y + h * .36, -r * .86 * C(g) - .9], [1.4, h * .3, 1.4], 'rune', [0, -math.degrees(g), 20 * (k - 1)], t=.3) if i % 2 == 0 else None
        if i in (0, 2): a.leaves(b, [-r * .9, y + h * .78, -r * .2], [r * .9, 3, r * .9], 'moss', t=.3)
        if i in (1, 3): a.leaves(b, [r * .1, y + h * .78, 0], [r * .8, 2.8, r * .7], 'moss', t=.4)
        y += h - .6
    a.bone('neck', prev, (0, y, 0)); a.bone('head', 'neck', (0, y, 0)); top = y
    boulder('head', 0, top, 0, 9.4, 12, 'pale', 10); a.box('head', [-8.4, top + 8, -9], [16.8, 3.6, 6], 'pale', [10, 0, 0], t=.7)           # a brow like a doorstep
    for m in (1, -1): a.box('head', [3.8 * m - 2.4, top + 4.8, -8.8], [4.8, 3.6, 2], 'dark'); a.box('head', [3.8 * m - 1.3, top + 5.4, -9.2], [2.6, 2.4, 2], 'eye', t=.5)
    a.box('head', [-1.6, top + 2.6, -10], [3.2, 4.6, 3], 'warm', t=.5); a.box('head', [-4.6, top + 1, -8.8], [9.2, 1.1, 1.6], 'dark'); a.leaves('head', [-7, top + 11, -5], [14, 3, 12], 'grass', t=.4)
    for x, z, h in ((-3, 0, 6), (2, 3, 7.6), (4, -2, 5), (-5, 4, 5)): a.horn('head', arc((x, top + 12.6, z), (0, 1, 0), (x * .1, 1, .3), 3, h / 3), .8, .5, 'grass', t=.6)
    a.box('head', [1, top + 19.6, 3], [3, 1.4, 3], 'petal', [20, 30, 0], t=.5); a.box('head', [1.8, top + 20.4, 3.8], [1.4, 1.2, 1.4], 'rune', [20, 30, 0], t=1)
    for s, m in (('l', 1), ('r', -1)):                            # hands that are not attached to anything and do not see why they should be
        a.bone(f'hand_{s}', 'arms', (25 * m, 30, -4)); boulder(f'hand_{s}', 25 * m, 24, -4, 6.4, 9, 'slab', 30 * m, .2)
        for k in range(3): a.box(f'hand_{s}', [25 * m - 5.4 + 3.8 * k, 21.4, -11.4], [3.2, 6, 5], 'warm', [-16, 0, 0], t=.3)
        a.box(f'hand_{s}', [25 * m - 6.6 * m - 1.6, 25, -9], [3.4, 5, 4], 'warm', [-10, 20 * m, 0], t=.3); a.box(f'hand_{s}', [25 * m - 1, 28.4, 2.2], [2, 3, 1.4], 'rune', t=.4); boulder(f'foot_{s}', 8 * m, 0, -1, 6.4, 6.4, 'slab', 20 * m, -.3)
        for k in range(3): a.box(f'foot_{s}', [8 * m - 5 + 3.4 * k, 0, -8.4], [3, 3.4, 4], 'warm')
    w = math.tau; chain = [f'stone{i}' for i in range(5)] + ['head']
    def sway(amp, sp, lag=.5, ph=0): return {(b, R): (lambda i: lambda t: (amp * .5 * S(sp * t * 2 - i * lag + ph), 0, amp * S(sp * t - i * lag + ph)))(i) for i, b in enumerate(chain)}
    def drift(sp, k=1): return {('hand_{s}', P): lambda t: (S(sp * t) * k, 2 * S(sp * t + 1) * k, C(sp * t) * k)}
    m = {'idle': clip(4, True, {**sway(1.7, w / 4), **drift(w / 4)}, .1), 'walk': clip(1, True, {**sway(3.2, w, .6), **drift(w, 1.4), ('foot_l', P): lambda t: (0, 5 * max(0, C(w * t)), -6 * S(w * t)), ('foot_r', P): lambda t: (0, 5 * max(0, -C(w * t)), 6 * S(w * t)), ('root', P): lambda t: (0, .8 * abs(S(w * t)), 0)}, .05)}
    # What stands at n stones: the upper ones are gone, and the head sits that much lower.
    for n in range(1, 6):
        down = sum(h - .6 for _, h, _ in STONES[n:])
        m[f'stack{n}'] = clip(1, True, {**{(f'rock{i}', Z): (lambda v: lambda t: [v] * 3)(1 if i < n else .001) for i in range(5)}, ('neck', P): (lambda d: lambda t: (0, -d, 0))(down), ('arms', P): (lambda d: lambda t: (0, -d * .5, 0))(down)}, .5)
    def bow(f): return {(b, R): (lambda i: lambda t: (f(t) * (.9 + .12 * i), 0, 0))(i) for i, b in enumerate(chain)}
    fall = lambda t: 15 * soft(t, .95, 1.15) + 1.2 * hump(t, 1.15, 1.25, 1.4) - 15 * soft(t, 2.3, 2.9) - 5 * hold(t, 0, .6, .8, 1)
    m['topple'] = one(3., {**bow(fall), ('hand_{s}', P): lambda t: (0, 16 * hold(t, 0, .5, .9, 1.1) - 18 * hold(t, .95, 1.15, 2.3, 2.9), -14 * hold(t, .95, 1.15, 2.3, 2.9)), ('root', R): lambda t: (0, 0, 3 * S(t * 26) * hold(t, .2, .4, .8, .9))})
    m['toss'] = one(1.5, {('hand_r', P): lambda t: (10 * hold(t, .1, .5, .6, .8), 26 * hold(t, 0, .5, .65, .85), 10 * hold(t, 0, .5, .6, .75) - 22 * hump(t, .6, .8, 1.2)), ('hand_r', R): lambda t: (-60 * hold(t, 0, .5, .6, .75) + 50 * hump(t, .6, .8, 1.2), 0, 0), **bow(lambda t: -3 * hold(t, 0, .5, .6, .75) + 4 * hump(t, .6, .8, 1.3))})
    m['spin'] = one(2.2, {**{(b, R): (lambda i: lambda t: (0, (720 if i % 2 == 0 else -720) * soft(t, .35, 2) * (1 if i == 0 else 2), 5 * S(t * 14 - i) * hold(t, .2, .5, 1.8, 2.1)))(i) for i, b in enumerate(chain[:-1])}, ('arms', R): lambda t: (0, 1440 * soft(t, .35, 2), 0), ('hand_{s}', P): lambda t: (10 * hold(t, .2, .5, 1.8, 2.1), -12 * hold(t, .2, .5, 1.8, 2.1), 0)})
    m['stomp'] = one(1.4, {('root', P): lambda t: (0, 20 * hump(t, .25, .55, .72), 0), **{(b, P): (lambda i: lambda t: (0, 2.2 * hump(t, .5, .72, .8) - 1.2 * hump(t, .74, .82, 1.1), 0))(i) for i, b in enumerate(chain)}, ('hand_{s}', P): lambda t: (0, 12 * hump(t, .2, .55, .74) - 20 * hump(t, .7, .8, 1.3), 0), ('foot_{s}', P): lambda t: (0, -4 * hump(t, .25, .5, .72), 0)})
    m['restack'] = one(3., {**bow(lambda t: 7 * hold(t, .2, .6, 2.2, 2.8)), ('hand_{s}', P): lambda t: (-10 * hold(t, .2, .6, 2.4, 2.9), -14 * hold(t, .2, .6, 2.4, 2.9) + 9 * max(0, S(t * 9)) * hold(t, .6, .8, 2.2, 2.4), -12 * hold(t, .2, .6, 2.4, 2.9))})
    m['arrive'] = one(2, {**{(b, P): (lambda i: lambda t: (0, -40 * (1 - soft(t, .12 * i, .5 + .22 * i)) + 3 * hump(t, .5 + .22 * i, .6 + .22 * i, .75 + .22 * i), 0))(i) for i, b in enumerate(chain)}, ('arms', P): lambda t: (0, -60 * (1 - soft(t, .8, 1.6)), 0), ('foot_{s}', P): lambda t: (0, -9 * (1 - soft(t, 0, .4)), 0)})
    m['stunned'] = clip(2, True, {**{(b, R): (lambda i: lambda t: (4 * S(w * t / 2 + i), 0, 7 * (1 if i % 2 else -1) + 3 * S(w * t - i)))(i) for i, b in enumerate(chain)}, ('hand_{s}', P): lambda t: (-2, -24, 2), ('hand_{s}', R): lambda t: (40, 0, 30)}, .1)
    m['death'] = one(3, {**{(b, R): (lambda i: lambda t: (16 * soft(t, .7, 1.3) * (1 if i % 2 == 0 else .7), 0, 11 * S(t * 11 - i) * (1 - soft(t, .5, .9)) + (14 if i % 2 else -9) * soft(t, .7, 1.3)))(i) for i, b in enumerate(chain)}, ('hand_{s}', P): lambda t: (6 * soft(t, .8, 1.3), -24 * soft(t, .8, 1.3) ** 2, 0), **gone()})
    return a, m

def petals(a, x, y, r, n, tones, l=4., w=2.2, t=0., off=0.):
    for k in range(n): g = k * math.tau / n + off; a.ball(x + r * C(g), y + r * S(g), l, w, tones, turn=math.degrees(g), t=t + .5 * (k % 2))
    return a
def make_a_wish():
    a = Icon(); a.limb([(15, 31), (14, 22), (16, 14)], 2.2, T['cactus'])
    for k in range(13): g = k * math.tau / 13; a.limb([(16, 12), (16 + 8 * C(g), 12 + 8 * S(g))], .9, T['hide'], edge=0); a.ball(16 + 9 * C(g), 12 + 9 * S(g), 2.2, 2.2, T['fluff'], t=.4)
    for k in range(7): g = k * math.tau / 7 + .3; a.ball(16 + 4.6 * C(g), 12 + 4.6 * S(g), 1.9, 1.9, T['fluff'], t=-.4)
    a.ball(16, 12, 2.4, 2.4, T['gold'], t=.3)
    for x, y in ((27, 3), (30, 8)): a.ball(x, y, 1.4, 1.4, T['fluff'], t=.6)
    return a.ball(10, 27, 4.4, 1.7, T['cactus'], turn=24)
def dandelion_fluff():
    a = Icon()
    for x, y, s in ((10, 11, 1), (22, 9, .8), (17, 20, 1.1)):
        a.limb([(x, y), (x + 2 * s, y + 9 * s)], 1, T['hide'], edge=0); a.ball(x + 2.2 * s, y + 10 * s, 1.2, 1.9, T['hide'])
        for k in range(7): g = math.pi + k * math.pi / 6; a.limb([(x, y + 1), (x + 6.4 * s * C(g), y + 5.4 * s * S(g))], [1, 2.4], T['fluff'], t=.3 * (k % 2))
    return a
def sunny_pelt():
    a = Icon(); a.poly([(6, 4), (12, 7), (20, 7), (26, 4), (28, 9), (24, 13), (25, 20), (29, 26), (24, 28), (19, 25), (13, 25), (8, 28), (3, 26), (7, 20), (8, 13), (4, 9)], T['sun'], bulge=4.5, grain=1.7); a.poly([(13, 9), (19, 9), (20, 16), (18, 23), (14, 23), (12, 16)], T['ivory'], bulge=3, grain=1, t=.2)
    return petals(a, 16, 5, 2.6, 7, T['gold'], 2, 1.2, .5)
def dent_de_lion():
    a = Icon(); a.limb([(9, 6), (15, 9), (21, 18), (22, 30)], [10, 9, 6, 1], T['ivory'], contrast=4.2, grain=.6); petals(a, 9, 7, 5, 11, T['gold'], 3.4, 1.7, .2); a.ball(9, 7, 3, 3, T['gold'], t=1, grain=1.4); return a.limb([(4, 11), (3, 17), (6, 22)], [1.8, 1.2], T['cactus'])
def the_pride():
    a = blade(T['sun'], T['gold'], T['gold'], T['hide'], 5.4, ((.3, 3.6), (.55, 3.4), (.7, 3.2))); petals(a, 9.6, 22.4, 3.6, 9, T['gold'], 2.6, 1.4, .6); return a.ball(9.6, 22.4, 2.2, 2.2, T['hide'], t=-.6)
def dandelion_tea():
    a = Icon(); a.limb([(24, 15), (29, 17), (28, 23), (23, 24)], 2.6, T['china']); a.poly([(4, 12), (26, 12), (24, 24), (19, 28), (11, 28), (6, 24)], T['china'], bulge=6, contrast=3.6); a.ball(15, 12, 11, 3.6, T['china'], t=.8); a.ball(15, 12, 9, 2.6, T['gold'], t=-.5, contrast=1); petals(a, 13, 12, 1.6, 6, T['gold'], 1.5, 1, 1)
    a.ball(15, 29.4, 10, 1.9, T['china'], t=-.6); petals(a, 15, 20, 2.4, 7, T['gold'], 2, 1.2, .3); a.ball(15, 20, 1.3, 1.3, T['hide'])
    for x in (11, 18): a.limb([(x, 8), (x + 2, 5.4), (x, 3), (x + 1.4, 1)], [1.6, .8], T['glass'], t=.6, edge=0)
    return a

def hoos_there():
    a = Icon(); a.poly([(4, 3), (11, 7), (21, 7), (28, 3), (28.6, 14), (26, 25), (20, 30), (12, 30), (6, 25), (3.4, 14)], T['owl'], bulge=5, grain=1.4)
    for m in (-1, 1): petals(a, 16 + 6 * m, 14, 4.6, 10, T['ivory'], 2.4, 1.7, -.2); a.ball(16 + 6 * m, 14, 4.4, 4.4, T['night'], t=-1.6); a.ball(16 + 6 * m, 14, 3.3, 3.3, T['gold'], t=.8); a.ball(16 + 6 * m, 14, 1.3, 1.7, T['night'], t=-2)
    a.poly([(14, 15), (18, 15), (16, 22)], T['gold'], bulge=2); a.limb([(4, 4), (12, 8), (16, 11)], [2.4, 1.6], T['blue'], t=-.6); return a.limb([(28, 4), (20, 8), (16, 11)], [2.4, 1.6], T['blue'], t=-.6)
def owlbear_down():
    a = Icon(); bar = lambda i, j: -1.4 if (i + j) % 6 < 2 else .3
    a.poly([(26, 2), (28.5, 8), (25, 17), (17, 24), (9, 26), (6.5, 21), (10, 12), (18, 5)], T['ivory'], bulge=5, grain=bar, t=-.4); a.limb([(3, 30), (9, 22), (17, 13), (25, 5)], [1.7, .9], T['hide'], edge=0)
    for x, y in ((7, 24), (10, 27), (14, 26), (6, 20)): a.ball(x, y, 2.4, 2, T['fluff'], t=.2)
    return a
def great_talon():
    a = Icon(); a.limb([(7, 7), (17, 7), (25, 14), (24, 28)], [11, 9, 6, 1], T['bristle'], t=.9, contrast=4.4); a.ball(7, 8, 5.6, 6.4, T['owl'], grain=1.6)
    for x, y in ((3, 13), (6.4, 15.4), (10, 14)): a.limb([(x + 1, y - 4), (x, y + 3)], [2.6, 1], T['ivory'], t=-.4)
    return a
def sleepless_eye():
    a = Icon(); petals(a, 16, 16, 10.4, 14, T['ivory'], 4.2, 2.3, -.2); a.ball(16, 16, 9.6, 9.6, T['night'], t=-1.2); a.ball(16, 16, 8, 8, T['gold'], t=.3, grain=lambda i, j: .7 if (i * 3 + j * 5) % 7 == 0 else 0, contrast=3); a.ball(16, 16, 3, 4.4, T['night'], t=-2, contrast=1); return a.ball(12.6, 12, 1.5, 1.5, T['fluff'], t=2, edge=0)
def bear_arms():
    a = Icon(); a.limb([(3, 29), (20, 12)], 3.6, T['wood'], grain=1.2); a.limb([(4.4, 27.6), (9, 23)], 4.6, T['owl'], grain=1.4); a.ball(20, 11, 6.6, 6, T['owl'], turn=-45, grain=1.5)
    for p in ([(15, 7), (11, 5), (8, 9)], [(18, 4.6), (16.6, 1.4), (11.6, 2)], [(23.6, 6), (27, 2.6), (30, 5)], [(26, 11), (30.4, 11.4), (30, 17)]): a.limb(p, [4, 3, .9], T['ivory'], contrast=4)
    a.ball(20, 11.6, 2.8, 2.6, T['truffle'], t=.4); return a.limb([(24, 15), (27, 20)], [3, 1.4], T['ivory'], t=-.8)
def warm_milk():
    a = Icon(); a.limb([(22, 14), (28, 15), (28, 23), (22, 24)], 2.8, T['wood']); a.poly([(5, 10), (23, 10), (23.6, 27), (20, 30), (8, 30), (4.4, 27)], T['wood'], bulge=6, grain=1.2); a.limb([(4.6, 15), (23.4, 15)], 1.8, T['gold'], edge=0); a.limb([(4.6, 25), (23.4, 25)], 1.8, T['gold'], edge=0)
    a.ball(14, 10, 9.4, 3.4, T['wood'], t=1); a.ball(14, 9.6, 8, 2.8, T['fluff'], t=.4, contrast=2); a.ball(11, 9, 2, 1, T['gold'], t=1, edge=0); a.limb([(17, 9), (22, 2)], [2.6, 1.4], T['owl'], t=1); a.ball(14, 20, 3, 2.8, T['ivory'])
    for x in (9, 14): a.limb([(x, 6), (x + 1.6, 4), (x, 1.6)], [1.4, .8], T['glass'], t=.6, edge=0)
    return a

def roof(a, x, y, r, h, n=5):
    w = 2 * r / n
    for k in range(n): x0, x1 = x - r + k * w, x - r + (k + 1) * w; a.poly([(x + (x0 - x) * .12, y - h), (x + (x1 - x) * .12 + .6, y - h), (x1 + .2, y), ((x0 + x1) / 2, y - 1.6), (x0, y)], T['paper'] if k % 2 == 0 else T['ivory'], bulge=2.6, t=.5 - .35 * k)
    return a
def rain_check():
    a = Icon(); a.limb([(16, 6), (16, 27), (19, 30), (22, 27)], 2, T['wood']); roof(a, 16, 17, 14, 13); a.limb([(16, 5), (16, 1)], [2.4, 1], T['gold'])
    for x, y in ((3, 22), (9, 26), (25, 22), (29, 27), (5, 30)): a.ball(x, y, 1, 1.7, T['aqua'], t=.8)
    return a.ball(9.6, 11.6, 1.6, 1.4, T['bloom'], t=1)
def oiled_paper():
    a = Icon(); a.poly([(6, 5), (25, 3), (27, 24), (8, 27)], T['ivory'], bulge=3, t=.1, grain=.8); a.poly([(4, 9), (22, 7), (24, 27), (6, 30)], T['paper'], bulge=3, grain=.7); petals(a, 14, 18, 3, 5, T['bloom'], 2.6, 1.9, 1); a.ball(14, 18, 1.2, 1.2, T['gold'], t=1); return a.poly([(18, 7.4), (22, 7), (22.6, 12)], T['ivory'], bulge=1.5, t=.6)
def parasol_rib():
    a = Icon()
    for k, d in enumerate((0, 5, 10)): a.limb([(4 + d, 27 + k * .6), (14 + d * .7, 15), (27 + d * .1, 4 + d * .6)], [2.8, 2.2, 1.4], T['bamboo'], t=.5 - k * .5, grain=lambda i, j: -1.8 if (i - j) % 9 == 0 else 0)
    a.limb([(8, 20), (17, 26)], 2.8, T['paper'], t=.4); a.ball(27.6, 4, 2, 2, T['gold']); return a.limb([(17, 26), (21, 30)], [2.4, 1.2], T['paper'])
def wooden_sandal():
    a = Icon(); a.poly([(5, 20), (11, 23), (10, 30), (5, 27)], T['wood'], bulge=2, t=-.6); a.poly([(17, 24), (23, 21), (23, 28), (17, 31)], T['wood'], bulge=2, t=-.6); a.poly([(3, 16), (17, 6), (28, 10), (29, 14), (14, 25), (4, 20)], T['bamboo'], bulge=4, grain=lambda i, j: -.9 if (i + j * 2) % 7 == 0 else 0)
    a.limb([(21, 11), (14, 11), (8, 16)], 2.6, T['paper'], t=.4); a.limb([(21, 11), (18, 17), (13, 21)], 2.6, T['paper'], t=.4); return a.ball(21.4, 10.8, 1.8, 1.8, T['gold'])
def parasol_blade():
    a = Icon(); a.limb([(2.6, 29.4), (9, 23)], 3, T['bamboo'], grain=1); a.limb([(1.4, 27), (3, 30.6)], 2, T['wood']); a.limb([(8, 24), (24, 8)], [7.4, 3], T['paper'], grain=lambda i, j: 1.2 if (i - j) % 5 == 0 else -.4, contrast=4); a.limb([(9, 27), (11, 21), (5.6, 23)], 1.6, T['gold']); a.limb([(20, 9.4), (23, 12)], 2, T['gold'])
    a.limb([(22, 10), (30.4, 1.6)], [3, .9], T['iron'], t=1, contrast=4); return a.ball(5, 30, 1.6, 1.6, T['bloom'], t=.6)
def petal_storm():
    a = Icon()
    for k in range(22): g = k * .62; r = 2.4 + k * .56; a.ball(16 + r * C(g), 16 + r * S(g) * .86, 1.5 + k * .1, 1.1 + k * .05, T['bloom'], turn=math.degrees(g) + 70, t=.9 - k * .05)
    return petals(a, 16, 16, 2.2, 5, T['bloom'], 2, 1.5, 1.4).ball(16, 16, 1.2, 1.2, T['gold'], t=1)

def big_bite():
    a = Icon(); a.limb([(4, 31), (7, 25), (12, 22)], 3.4, T['cactus']); a.poly([(9, 21), (4, 13), (7, 5), (16, 1.6), (27, 5), (30, 12), (22, 13)], T['bloom'], bulge=5, t=-.3, contrast=4); a.poly([(9, 21), (20, 17), (30, 18.6), (27, 26), (18, 29), (10, 26)], T['gold'], bulge=4.5, contrast=3.6); a.poly([(10, 20.6), (20, 13.4), (29, 12.4), (29.4, 18.4), (20, 18)], T['pink'], bulge=2, t=-1.8)
    for x, y in ((14, 17.6), (18.6, 14.6), (23, 13.2), (27.4, 12.6)): a.poly([(x - 1.6, y - .8), (x + 1.6, y - 1), (x + .2, y + 4)], T['ivory'], bulge=1.5, t=.4)
    for x, y in ((18, 18.4), (22.4, 18), (26.6, 18.4)): a.poly([(x - 1.4, y + .8), (x + 1.4, y + .8), (x, y - 3)], T['ivory'], bulge=1.5)
    a.ball(13, 7.4, 2.4, 2.2, T['mint'], t=.8); return a.limb([(9.6, 5.2), (16, 4.6)], 1.3, T['night'], edge=0)
def velvet_petal():
    a = Icon(); a.poly([(16, 30), (7, 24), (3.4, 14), (7, 6), (13, 7), (16, 3), (20, 7), (26, 5), (29, 13), (25, 24)], T['bloom'], bulge=6, t=-.4, contrast=4, grain=lambda i, j: -.9 if abs(i - 16) > 1 and (i * 2 + j * (1 if i > 16 else -1)) % 9 == 0 else 0); a.limb([(16, 29), (16, 9)], [2, 1], T['bloom'], t=1.4, edge=0); return a.ball(10, 12, 1.6, 2, T['aqua'], t=1)
def sticky_nectar():
    a = Icon(); a.poly([(9, 4), (23, 4), (23, 9), (27, 14), (27, 26), (22, 30), (10, 30), (5, 26), (5, 14), (9, 9)], T['glass'], bulge=5, contrast=2.6); a.poly([(7, 15), (25, 14), (25, 25.6), (21, 28), (11, 28), (7, 25.6)], T['gold'], bulge=5, t=.1, contrast=4); a.ball(16, 4, 7.6, 2.4, T['wood'], t=.4)
    a.limb([(21, 5), (23.6, 10), (23.4, 17)], [3, 3.4, 2], T['gold'], t=.4); petals(a, 13.6, 21.4, 2.4, 5, T['bloom'], 2, 1.5, .5); return a.dots([(8, 16), (8, 17), (11, 9)], T['glass'], 4)
def madames_pearls():
    a = Icon()
    for k in range(13): x, y = 16 + 11.4 * C(math.pi / 2 + (k - 6) * .44), 12 + 12 * S(math.pi / 2 + (k - 6) * .44); r = 2.9 - abs(k - 6) * .14; a.ball(x, y, r, r, T['pearl'], t=.9, contrast=4)
    a.ball(16, 26.4, 4.2, 4, T['bloom'], contrast=4); return a.ball(14.6, 25, 1.1, 1.1, T['bloom'], t=3, edge=0)
def garden_shears():
    a = Icon(); a.limb([(4, 22), (6, 29), (12, 27), (14, 19)], 3.2, T['cactus'], t=.2)
    a.limb([(10, 9), (3, 10), (4, 17), (12, 18)], 3.2, T['cactus'], t=.4); a.poly([(12, 21), (27, 1.6), (29, 7), (16, 20)], T['iron'], bulge=2.6, contrast=4); a.poly([(11, 16), (30, 8), (30, 13), (14, 20)], T['iron'], bulge=2.4, t=-.5, contrast=4); a.ball(13.6, 18.6, 2.5, 2.5, T['gold'], t=.5); return petals(a, 5, 29, 1.8, 5, T['bloom'], 1.7, 1.2, .5)
def nectar_bomb():
    a = Icon(); a.ball(15, 19, 11, 10.6, T['gold'], contrast=4.2); a.poly([(4.6, 15), (9, 9), (20, 9), (25.4, 15), (23, 21), (20, 17), (16.6, 24), (13, 17), (9.6, 21)], T['bloom'], bulge=3, contrast=3.6); a.ball(15, 9, 4, 2.4, T['cactus'], t=.4); a.limb([(15, 8), (18, 3), (24, 3.4)], [2.2, 1.4], T['wood']); petals(a, 25.6, 4, 2, 6, T['gold'], 1.6, 1, 1.2); return a.ball(9.6, 23.4, 1.4, 1.8, T['gold'], t=3, edge=0)

def earworm():
    a = Icon(); a.limb([(5, 27), (12, 29), (17, 23), (12, 17), (14, 9), (21, 8)], [5.4, 6, 6, 5.4, 5.4], T['pink'], grain=lambda i, j: -1.4 if (i + j) % 4 == 0 else .3, contrast=4); a.ball(23, 8.6, 5, 4.6, T['pink'], t=.5); a.dots([(21, 7), (25, 7), (21, 8), (25, 8)], T['night'], 0); a.limb([(21, 11), (23, 12), (25, 11)], 1, T['night'], edge=0)
    a.ball(4, 12, 2.2, 1.7, T['night'], turn=-20); a.limb([(5.6, 12), (5.6, 4), (9, 5.6)], 1.3, T['night'], t=.4, edge=0); a.ball(25, 27, 2.2, 1.7, T['night'], turn=-20); return a.limb([(26.6, 27), (26.6, 19), (30, 20.6)], 1.3, T['night'], t=.4, edge=0)
def sheet_mushroom():
    a = Icon(); a.poly([(5, 4), (26, 3), (27, 25), (24, 29), (6, 29)], T['ivory'], bulge=3, grain=.9, t=.1)
    for y in (9, 11.4, 13.8, 19, 21.4, 23.8): a.limb([(7.4, y), (24.4, y - .4)], .8, T['hide'], edge=0, t=.4)
    for x, y in ((10, 12), (15, 9.4), (20, 13), (12, 23), (18, 20)): a.ball(x, y, 1.9, 1.4, T['red'], t=-.2); a.limb([(x + 1.5, y), (x + 1.5, y - 5)], .9, T['night'], edge=0)
    a.ball(25, 26.4, 4.6, 3, T['red'], t=.4); a.limb([(25, 28), (25, 31)], 2.6, T['ivory']); return a.dots([(23, 25), (26, 26), (25, 24)], T['ivory'], 5)
def drumskin_cap():
    a = Icon(); a.limb([(16, 20), (16, 29)], [6, 8], T['ivory'], grain=.8); a.poly([(3, 18), (5, 9), (11, 3.6), (21, 3.6), (27, 9), (29, 18), (23, 22), (9, 22)], T['drum'], bulge=7, contrast=4); a.ball(16, 10, 8.4, 4.6, T['ivory'], t=.6, contrast=2.4)
    for k in range(6): x = 5 + k * 4.4; a.limb([(x, 15), (x + 2.2, 20), (x + 4.4, 15)], 1, T['gold'], edge=0, t=.4)
    return a
def first_baton():
    a = Icon(); a.limb([(9, 23), (28, 4)], [2.6, 1.4], T['ivory'], t=.8, contrast=4); a.ball(28.4, 3.6, 1.9, 1.9, T['mint'], t=1); a.limb([(4, 28), (10, 22)], [6, 4], T['gold'], contrast=4); a.ball(4, 28, 3, 3, T['red'], t=.3)
    a.ball(21, 22, 2.4, 1.8, T['night'], turn=-20); a.limb([(23, 22), (23, 13.6), (28, 12.4), (28, 20)], 1.4, T['night'], t=.5, edge=0); return a.ball(26, 20.4, 2.4, 1.8, T['night'], turn=-20)
def tuning_fork():
    a = Icon(); a.limb([(3, 29), (12, 20)], 3.6, T['drum'], grain=1); a.limb([(11, 21), (15, 17)], 4.6, T['gold']); a.limb([(15, 17), (13.4, 11), (23.4, 1.6)], [3.6, 3.4, 3], T['iron'], t=.6, contrast=4.4); a.limb([(15, 17), (21, 18.6), (30.4, 8.6)], [3.6, 3.4, 3], T['iron'], contrast=4.4)
    for d in (0, 3): a.limb([(20 + d, 7 - d), (22.4 + d, 9.6 - d)], 1, T['mint'], t=1, edge=0)
    return a.ball(3.6, 28.6, 2.4, 2.4, T['gold'])
def mushroom_march():
    a = Icon(); a.poly([(4, 17), (28, 17), (26, 28), (20, 31), (12, 31), (6, 28)], T['drum'], bulge=6); a.ball(16, 17, 12.4, 4, T['gold']); a.ball(16, 16.6, 10.6, 3, T['ivory'], t=.5, contrast=2)
    for k in range(5): x = 5.6 + k * 4.2; a.limb([(x, 20), (x + 2, 27.6), (x + 4, 20)], 1, T['gold'], edge=0, t=.4)
    a.limb([(6, 3), (17, 15)], [2, 1.6], T['wood'], t=1); a.ball(17.4, 15.4, 1.9, 1.7, T['ivory']); a.limb([(27, 2), (15, 14)], [2, 1.6], T['wood'], t=1); a.ball(14, 14.8, 1.9, 1.7, T['ivory']); a.ball(6, 3, 3.6, 2.4, T['red'], t=.4); return a.ball(27, 2.8, 3.6, 2.4, T['red'], t=.4)

# ---------------------------------------------------------------- what they leave behind
# ---------------------------------------------------------------- Dandelion, the Mane Event
def dandelion():
    a = Sculpt({'fur': ('fur', ramp('4a2c10 74481a 9f6a26 c89038 e2b254 f2d07e fdeab0')), 'pale': ('fur', ramp('8a6a3c b89258 dcbc84 f2dcae fff4d6')), 'petal': ('leaf', ramp('8a5206 c07e0c eaa81c ffcf3c ffe97e fff8c4')), 'fluff': ('fur', ramp('8f98a8 b4bcc8 d4dbe2 ecf1f4 ffffff')),
                'stem': ('bark', ramp('1f3a14 33561e 4e7a2c 6e9e40 98c262')), 'leaf': ('leaf', MOSS), 'seed': ('horn', ramp('3a2410 5c3c1c 84592c a87a42')), 'nose': ('plate', NOSE), 'pink': ('plate', ramp('6a2a34 a04a54 cc7078 eaa0a0')), 'claw': ('horn', IVORY), 'eye': ('eye', ramp('123a0a 2f7a14 62c02a a4ec58 e2ffae')), 'glow': ('glow', ramp('c07e0c eaa81c ffcf3c ffe97e fff8c4'))})
    a.bone('root'); a.bone('body', 'root', (0, 24, 0)); a.bone('head', 'body', (0, 32, -17)); a.bone('jaw', 'head', (0, 28, -24)); a.bone('fluff', 'head', (0, 33, -18)); a.bone('bald', 'head', (0, 33, -18)); a.bone('ear_{s}', 'head', (5.6, 41, -20))
    a.bone('tail', 'body', (0, 29, 19)); a.bone('tail2', 'tail', (0, 24, 29)); a.bone('tail3', 'tail2', (0, 27, 38))
    a.body('body', [(0, 26, 19, 12, 13), (0, 25.5, 10, 14, 14), (0, 25, 0, 16, 17), (0, 27, -11, 19, 20), (0, 29, -17, 14, 15)], 'fur'); a.bar('body', (0, 17.4, 12), (0, 17.6, -12), 11, 3.4, 'pale', t=-.3)
    for z0, z1, l in ((-15, -2, 7), (-4, 14, 5)): a.fringe('body', 7.6, 20, z0, z1, l, 'pale', 10)
    for i in range(6): z = -8 + i * 5; a.horn('body', arc((0, 34.4 - .35 * i, z), (0, 1, .4), (.4 * (-1) ** i, 1, 1), 2, 2), 1.6, .8, 'stem'); a.box('body', [-2.4, 34.6 - .35 * i, z - 1], [4.8, .5, 2.6], 'leaf', [-20, 0, 24 * (-1) ** i])
    limbs(a, ((7.4, 24, -11), (8, 13, -12.5), (8, 4, -11.5), 8, 5.6), ((6, 25, 14), (7, 14, 17.5), (7, 4, 15), 9, 5.2), ('fur', 'fur', 'pale'), (7, 4.4, 8), claws=3)
    # A face in the middle of a flower. Two rows of petals, then a globe of seeds that leaves when he shouts.
    a.body('head', [(0, 33, -15, 13, 13), (0, 33, -21, 12.4, 12), (0, 31, -25.6, 9, 8)], 'fur'); a.body('head', [(0, 29.8, -23, 7.6, 6), (0, 29.6, -29, 6.4, 5)], 'pale'); a.box('head', [-2.4, 31, -30.4], [4.8, 2.6, 2.4], 'nose', t=-.4); a.box('head', [-1.6, 32.4, -30.8], [3.2, 1.2, 1.4], 'pink')
    a.body('jaw', [(0, 27, -20, 7, 3.4), (0, 26.8, -28, 5, 2.6)], 'pale', t=-.4); a.box('jaw', [-2, 27.8, -28], [4, .8, 7], 'pink')
    for m in (1, -1): a.horn('head', [(2.2 * m, 28.4, -29), (2.3 * m, 25.6, -29.4)], 1.3, .7, 'claw'); a.box('head', [3.6 * m - 2, 36.6, -26.4], [4, 1.5, 2.6], 'petal', [0, 0, 16 * m], t=-.8)
    eyes(a, 'head', 5.2, 33.4, -27.4, 3, yaw=-40)
    a.box('ear_{s}', [3.8, 39.4, -21], [4.6, 5, 2], 'fur', [0, 0, -20], (5.6, 41, -20)); a.box('ear_{s}', [4.7, 40, -21.5], [2.8, 3.4, 1], 'pink', [0, 0, -20], (5.6, 41, -20))
    for r, l, z, n, t in ((7, 11, -17, 14, 0), (6.6, 8, -19, 12, .9)):
        for i in range(n): g = i * math.tau / n + (.2 if n == 12 else 0); a.box('head', [-1.9, 33 + r, z], [3.8, l, 1.2], 'petal', [-14, 0, math.degrees(g)], (0, 33, z), t=t * .8 + .3 * (i % 2))
    for i in range(64):                                          # a globe of seeds, each a stalk with a parasol
        y = 1 - 2 * (i + .5) / 64; q = math.sqrt(1 - y * y); g = i * 2.39996; d = (q * C(g), y, -q * S(g) * .9)
        if d[2] < -.6: continue
        c = (0, 33, -16); at = lambda r: tuple(c[k] + r * d[k] for k in range(3)); a.bar('fluff', at(9), at(19), .4, .4, 'seed')
        for r in (0, 90): a.bar('fluff', at(16.4), at(21), 6.4, .3, 'fluff', t=.2 + .5 * (i % 2), roll=i * 31 + r, ragged=1)
        a.bar('fluff', at(19.4), at(19.8), 4.8, 4.8, 'fluff', t=1, roll=i * 31 + 45, ragged=1)
    for i in range(9): g = -1.9 + i * .47; a.horn('bald', arc((7.4 * S(g), 33 + 7.4 * C(g), -15), (S(g), C(g), .2), (S(g), C(g) - .7, .6), 3, 2.4), .9, .5, 'seed')
    a.bar('tail', (0, 29, 18), (0, 24, 29), 2.6, 2.6, 'stem', .5); a.bar('tail2', (0, 24, 29), (0, 27, 38), 2.2, 2.2, 'stem', .5); a.box('tail2', [-4, 25, 32], [8, .5, 3.6], 'leaf', [20, 20, 0])
    for i in range(8): a.box('tail3', [-1.4, 27, 38], [2.8, 7, 1], 'petal', [52, 45 * i, 0], (0, 27, 38.4), t=.3 * (i % 2))
    a.box('tail3', [-1.6, 26, 36.8], [3.2, 3.2, 3.2], 'glow')
    w = math.tau; m = beast_moves(stride=25, pace=.9, lift=34, breath=3, tail=['tail', 'tail2'], sway=12, ears=10); del m['attack']; crouch = lambda t, k, b, e: k * hold(t, 0, .35, b, e)
    m['full'] = clip(1, True, {('bald', Z): grow(lambda t: 0), ('fluff', Z): grow(lambda t: 1 + .015 * S(w * t))}); m['bare'] = clip(1, True, {('fluff', Z): grow(lambda t: 0)})
    m['swipe'] = one(1.1, {('leg_fr', R): lambda t: (-70 * hold(t, 0, .3, .5, .6) + 30 * hump(t, .5, .62, 1), 0, -34 * hold(t, 0, .3, .45, .55) + 30 * hump(t, .48, .6, 1)), ('leg_fr_low', R): lambda t: (40 * hold(t, 0, .3, .45, .55), 0, 0), ('body', R): lambda t: (-10 * hold(t, 0, .3, .45, .6), 14 * hold(t, 0, .3, .45, .55) - 18 * hump(t, .46, .6, 1), 0), ('head', R): lambda t: (6 * hold(t, 0, .3, .5, 1), -10 * hump(t, .46, .6, 1), 0), ('jaw', R): lambda t: (18 * hump(t, .3, .55, .9), 0, 0)})
    air = lambda t: hold(t, .45, .55, .85, .95)
    m['pounce'] = one(1.5, {('body', P): lambda t: (0, -6 * hold(t, 0, .35, .42, .5) - 4 * hump(t, .9, 1, 1.3), 0), ('body', R): lambda t: (8 * hold(t, 0, .35, .42, .5) - 16 * hold(t, .46, .56, .66, .8) + 14 * hump(t, .7, .88, 1.1), 0, 0), ('leg_f{s}', R): lambda t: (26 * hold(t, 0, .35, .42, .5) - 62 * air(t), 0, 0), ('leg_b{s}', R): lambda t: (-20 * hold(t, 0, .35, .42, .5) + 54 * air(t), 0, 0), ('leg_f{s}_low', R): lambda t: (-20 * hold(t, 0, .35, .42, .5), 0, 0), ('jaw', R): lambda t: (26 * air(t), 0, 0), ('tail', R): lambda t: (-30 * air(t), 0, 0)})
    m['roar'] = one(2.2, {('head', R): lambda t: (-26 * hold(t, .1, .6, .7, .85) + 10 * hold(t, .8, .9, 1.7, 2), 0, 4 * S(t * 60) * hold(t, .85, .95, 1.6, 1.8)), ('head', P): lambda t: (0, 3 * hold(t, .1, .6, .7, .85), 3 * hold(t, .1, .6, .7, .85) - 4 * hold(t, .8, .95, 1.6, 2)), ('jaw', R): lambda t: (14 * hold(t, .1, .5, .7, .8) + 42 * hold(t, .82, .92, 1.6, 1.9), 0, 0), ('body', Z): lambda t: [1 + .07 * hold(t, .1, .6, .75, .9)] * 2 + [1], ('body', R): lambda t: (-8 * hold(t, .1, .6, .7, .85), 0, 0), ('fluff', Z): grow(lambda t: 1 + .18 * hold(t, .2, .7, .8, .9)), ('tail', R): lambda t: (-50 * hold(t, .2, .6, 1.6, 2), 0, 0)})
    m['preen'] = clip(1.5, True, {('head', R): lambda t: (12, 34 + 5 * S(w * t / 1.5), 12 * S(w * t / .75)), ('leg_fl', R): lambda t: (-62, 0, 14 + 10 * S(w * t / .75)), ('leg_fl_low', R): lambda t: (-30, 0, 0)})
    m['arrive'] = rise(56, {('head', R): lambda t: (-20 * hold(t, 1.1, 1.4, 1.6, 2), 0, 12 * S(t * 24) * hold(t, 1.1, 1.3, 1.6, 2))})
    m['stunned'] = clip(2, True, {('body', P): lambda t: (0, -11, 0), ('leg_f{s}', R): lambda t: (-78, 0, 8), ('leg_b{s}', R): lambda t: (-70, 0, 14), ('leg_b{s}_low', R): lambda t: (60, 0, 0), ('head', R): lambda t: (26 + 2 * S(w * t / 2), 0, 6 * S(w * t / 2)), ('leg_f{s}_low', R): lambda t: (-20, 0, 0), ('ear_{s}', R): lambda t: (0, 0, -40)})
    m['death'] = one(3, {('body', R): lambda t: (0, 0, 88 * soft(t, .6, 1.3)), ('body', P): lambda t: (0, -15 * soft(t, .6, 1.3), 0), ('head', R): lambda t: (-20 * hold(t, .1, .4, .7, 1), 0, 0), ('fluff', Z): grow(lambda t: 1 + 1.6 * soft(t, 1.2, 1.9) if t < 1.9 else 0), **gone()})
    return a, m
def sprout():
    a = Sculpt({'stem': ('bark', ramp('1f3a14 33561e 4e7a2c 6e9e40 98c262')), 'leaf': ('leaf', MOSS), 'petal': ('leaf', ramp('c07e0c eaa81c ffcf3c ffe97e fff8c4')), 'glow': ('glow', ramp('c07e0c eaa81c ffcf3c ffe97e fff8c4'))}); a.bone('root'); a.bone('flower', 'root', (0, 0, 0))
    for i in range(6): a.box('root', [-1.6, .2, 1], [3.2, .6, 8], 'leaf', [-18, 60 * i + 10, 0], (0, .4, 0), t=.3 * (i % 2))
    a.horn('flower', [(0, 0, 0), (.6, 6, 0), (0, 12, 0)], 1.8, 1.5, 'stem')
    for r, l, t in ((70, 6.5, 0), (40, 5.6, .8)):
        for i in range(9): a.box('flower', [-1.3, 12, -.4], [2.6, l, .9], 'petal', [r, 40 * i + r, 0], (0, 12, 0), t=t)
    a.box('flower', [-1.6, 11, -1.6], [3.2, 3, 3.2], 'glow'); return a, {'idle': clip(2, True, {('flower', R): lambda t: (6 * S(t * math.pi), 0, 6 * C(t * math.pi)), ('flower', Z): lambda t: [1 + .05 * S(t * math.tau)] * 3})}

# ---------------------------------------------------------------- Hootenanny, the Night Owlbear
def hootenanny():
    a = Sculpt({'fur': ('fur', ramp('160f14 281c22 3e2c30 584042 745a56 947a70 b49c8c')), 'down': ('fur', ramp('6a5a54 928074 b8a694 d8cab4 f0e8d4')), 'feather': ('plate', ramp('1a1c2e 2c3048 444a68 626a8a 8a92ae b4bcd0')), 'bar': ('plate', ramp('3a2418 5c3c26 84583a ac7e54 d0a87a')), 'beak': ('horn', ramp('3a2c14 6a5222 a0803a d0ae5c f2dc98')),
                'claw': ('horn', CLAW), 'disc': ('fur', ramp('8a7660 b49c80 d6c2a2 eee2c8 fffaea')), 'dark': ('plate', ramp('08060a 120d14 1e161e 2c202a')), 'eye': ('glow', ramp('a35a06 dd9010 ffc022 ffe04f ffffc0')), 'moss': ('leaf', MOSS)})
    a.bone('root'); a.bone('body', 'root', (0, 20, 2)); a.bone('chest', 'body', (0, 34, 2)); a.bone('head', 'chest', (0, 50, -3)); a.bone('jaw', 'head', (0, 50, -12)); a.bone('lid_{s}', 'head', (5, 56, -12)); a.bone('tuft_{s}', 'head', (7, 63, -6))
    a.bone('arm_{s}', 'chest', (15, 45, 0)); a.bone('arm_{s}_low', 'arm_{s}', (20, 30, -1)); a.bone('leg_{s}', 'body', (8, 20, 1)); a.bone('leg_{s}_low', 'leg_{s}', (9.5, 10, -2)); a.bone('tail', 'body', (0, 20, 12))
    a.body('body', [(0, 17, 2, 22, 20), (0, 26, 2, 29, 25), (0, 36, 2, 30, 24)], 'fur'); a.body('chest', [(0, 36, 2, 30, 23), (0, 45, 1, 27, 19), (0, 50, 0, 18, 15)], 'fur')
    for row in range(6):                                         # a bib of down in scalloped rows
        y = 45 - row * 4.6; n = 5 + row % 2
        for i in range(n): x = (i - (n - 1) / 2) * 4; a.lock('chest' if row < 3 else 'body', (x, y, -9.2 - 1.6 * S(min(3.14, row * .7)) + abs(x) * .16), 4.8, 6.4, 'down', [-10, -x * 2, 0], t=.5 * (row % 2))
    for row in range(5):                                         # and a mantle of feathers down the back
        y = 51 - row * 6; n = 6 + row % 2
        for i in range(n): x = (i - (n - 1) / 2) * 4.6; a.lock('chest' if row < 3 else 'body', (x, y, 10 + row * .9 - abs(x) * .22), 5.4, 9, 'feather' if (row + i) % 3 else 'bar', [14, x * 3, 0], t=.4 * (i % 2))
    for s, m in (('l', 1), ('r', -1)):
        a.leg(f'arm_{s}', (14 * m, 46, 0), (20 * m, 30, -1), 12, 13, 'fur'); a.leg(f'arm_{s}_low', (20 * m, 31, -1), (20 * m, 15, -5), 11, 12, 'fur', t=.2)
        for k in range(5): a.lock(f'arm_{s}', (15 * m + k * 1.2 * m, 47 - k * 3.4, 6.4), 6, 11, 'feather' if k % 2 else 'bar', [16, 30 * m, -14 * m], t=.3); a.lock(f'arm_{s}_low', (20 * m + 6 * m, 32 - k * 2.6, 3 - k), 6, 10, 'feather' if k % 2 else 'bar', [10, 80 * m, 0], t=.3)
        a.box(f'arm_{s}_low', [20 * m - 5, 10, -11], [10, 7, 11], 'fur', t=-.4)
        for k in range(4): x = 20 * m + (k - 1.5) * 2.7; a.horn(f'arm_{s}_low', arc((x, 12, -10.6), (0, -.1, -1), (0, -1, -.25), 3, 2.6), 2.2, .7, 'claw')
        a.leg(f'leg_{s}', (8 * m, 22, 1), (10 * m, 10, -2), 13, 14, 'fur', 2); a.leg(f'leg_{s}_low', (10 * m, 11, -2), (10 * m, 4, 1), 10, 10, 'fur', t=-.2); a.box(f'leg_{s}_low', [10 * m - 5, 0, -8], [10, 4.6, 13], 'bar', t=-.4)
        for k in range(3): x = 10 * m + (k - 1) * 3.2; a.horn(f'leg_{s}_low', [(x, 2.6, -7.6), (x, 1.8, -10.6), (x, .3, -12)], 2.2, .9, 'claw')
    for k in range(5): a.lock('tail', ((k - 2) * 3, 22, 13 - abs(k - 2)), 5, 13, 'feather' if k % 2 else 'bar', [26, 0, (k - 2) * 9])
    # A head like a lantern: two big discs, two bigger eyes, and eyebrows that disapprove.
    a.body('head', [(0, 56, 5, 20, 18), (0, 56, -4, 25, 21), (0, 55.6, -8.4, 22, 18)], 'fur')
    for m in (1, -1):
        c = (5.4 * m, 56, -11.4)
        for i in range(10): g = i * math.tau / 10; a.box('head', [c[0] - 1.9, c[1] + 3, c[2]], [3.8, 4.8, 1], 'disc', [-12, 0, math.degrees(g)], c, t=.4 * (i % 2))
        for k in range(2): a.box('head', [c[0] - 4, c[1] - 4, c[2] - 1.2], [8, 8, 2], 'dark', [0, 0, 45 * k])
        for k in range(2): a.box('head', [c[0] - 3, c[1] - 3, c[2] - 1.9], [6, 6, 2], 'eye', [0, 0, 45 * k], t=.2)
        a.box('head', [c[0] - 1.1, c[1] - 1.5, c[2] - 2.4], [2.2, 3, 1.4], 'dark')
    a.box('lid_{s}', [1.2, 52, -14.1], [8.4, 8.4, 1.2], 'down', t=-.8); a.box('lid_{s}', [1, 51.8, -14.4], [8.8, 1.3, 1.6], 'dark')
    for m in (1, -1): a.horn('tuft_' + ('l' if m > 0 else 'r'), arc((2 * m, 60.6, -13), (.9 * m, .45, -.1), (.5 * m, 1, .6), 5, 3.4), 3.6, 1.2, 'feather', t=.4)
    a.horn('head', arc((0, 54.6, -11.6), (0, -.1, -1), (0, -1, -.1), 4, 2.2), 4.4, 1.3, 'beak'); a.horn('jaw', [(0, 49.6, -10), (0, 48.6, -13.6)], 3, 1.6, 'beak', t=-.6)
    for i in range(7): a.lock('head', ((i - 3) * 3.2, 49.6, -8.6 + abs(i - 3) * 1.1), 4, 6, 'down', [-14, 0, (i - 3) * 6], t=.3 * (i % 2))
    a.leaves('chest', [-17, 47, -3], [9, 3.4, 8], 'moss', [0, 20, 20]); a.leaves('chest', [9, 48, 2], [8, 3, 7], 'moss', [0, -20, -20], .3)
    w = math.tau; OPEN = {('lid_{s}', Z): lambda t: (1, .02, 1), ('lid_{s}', P): lambda t: (0, 4.4, 0)}
    m = biped_moves(stride=22, pace=1.2, breath=3.4, arms=16, lean=10, extra={'idle': {('head', R): lambda t: (0, 70 * hump(t, .6, 1, 1.5) - 70 * hump(t, 1.9, 2.3, 2.8), 0), ('lid_{s}', P): lambda t: (0, 4.4 * (1 - hump(t, 3, 3.15, 3.3)), 0), ('lid_{s}', Z): lambda t: (1, .02 + .98 * hump(t, 3, 3.15, 3.3), 1)}, 'walk': dict(OPEN)}); del m['attack']
    def act(l, tr): return one(l, {**OPEN, **tr})
    m['claw'] = act(1.2, {('arm_r', R): lambda t: (-120 * hold(t, 0, .35, .48, .62) + 20 * hump(t, .5, .66, 1), 0, -40 * hold(t, 0, .35, .48, .6) + 30 * hump(t, .5, .64, 1)), ('arm_r_low', R): lambda t: (-50 * hold(t, 0, .35, .48, .6), 0, 0), ('chest', R): lambda t: (-8 * hold(t, 0, .35, .48, .6) + 16 * hump(t, .5, .64, 1.1), 26 * hold(t, 0, .35, .48, .6) - 30 * hump(t, .5, .64, 1.1), 0), ('arm_l', R): lambda t: (-20 * hold(t, 0, .3, .8, 1.2), 0, 10), ('jaw', R): lambda t: (16 * hump(t, .4, .6, .9), 0, 0)})
    m['crash'] = act(1.5, {('arm_{s}', R): lambda t: (-160 * hold(t, 0, .45, .62, .76) - 40 * hold(t, .68, .78, 1, 1.4), 0, 20 * hold(t, 0, .45, .62, .76)), ('body', R): lambda t: (-12 * hold(t, 0, .45, .62, .72) + 30 * hold(t, .66, .78, 1, 1.4), 0, 0), ('body', P): lambda t: (0, 5 * hold(t, .1, .45, .62, .72) - 6 * hold(t, .68, .78, 1, 1.4), 0), ('head', R): lambda t: (-20 * hold(t, .1, .45, .62, .74), 0, 0), ('jaw', R): lambda t: (18 * hold(t, .1, .4, .9, 1.2), 0, 0)})
    m['stare'] = one(4.5, {('lid_{s}', P): lambda t: (0, 4.4 * soft(t, .9, 1), 0), ('lid_{s}', Z): lambda t: (1, 1 - .98 * soft(t, .9, 1), 1), ('head', R): lambda t: (8 * (1 - soft(t, .85, 1)), 360 * soft(t, 1, 2.6) - 24 * hump(t, 3, 3.3, 3.7) + 24 * hump(t, 3.6, 3.9, 4.3), 10 * hump(t, 3.2, 3.6, 4)), ('head', Z): lambda t: [1 + .12 * hold(t, .9, 1.02, 4.2, 4.5)] * 3, ('arm_{s}', R): lambda t: (-14, 0, 12), ('tuft_{s}', R): lambda t: (0, 0, 20 * soft(t, .9, 1)), ('body', P): lambda t: (0, -3 * hold(t, 0, .5, .9, 1), 0)})
    m['moult'] = act(1.6, {('arm_{s}', R): lambda t: (-30 * hold(t, 0, .3, 1.2, 1.5), 0, 96 * hold(t, 0, .3, .5, .7) + 60 * hump(t, .7, .9, 1.1) + 60 * hump(t, 1, 1.2, 1.5)), ('chest', R): lambda t: (-10 * hold(t, 0, .3, 1.2, 1.5), 12 * S(t * 26) * hold(t, .4, .5, 1.1, 1.3), 0), ('head', R): lambda t: (-14 * hold(t, 0, .3, 1.2, 1.5), 0, 0), ('jaw', R): lambda t: (22 * hold(t, .3, .5, 1.2, 1.4), 0, 0)})
    fly = lambda t: hold(t, .4, .52, .85, .95)
    m['swoop'] = act(1.5, {('body', R): lambda t: (16 * hold(t, 0, .35, .4, .5) + 46 * fly(t), 0, 0), ('head', R): lambda t: (-36 * fly(t), 0, 0), ('arm_{s}', R): lambda t: (30 * hold(t, 0, .35, .4, .5) - 130 * hold(t, .6, .8, .95, 1.3), 0, 80 * fly(t)), ('leg_{s}', R): lambda t: (40 * fly(t), 0, 0), ('body', P): lambda t: (0, -5 * hold(t, 0, .35, .4, .5) - 5 * hump(t, .9, 1, 1.4), 0), ('jaw', R): lambda t: (22 * fly(t), 0, 0)})
    m['arrive'] = rise(74, OPEN)
    m['stunned'] = clip(2.4, True, {('body', P): lambda t: (0, -12, 0), ('leg_{s}', R): lambda t: (-80, 0, 18), ('leg_{s}_low', R): lambda t: (20, 0, 0), ('chest', R): lambda t: (10 + 2 * S(w * t / 2.4), 0, 0), ('chest', Z): lambda t: [1 + .03 * S(w * t / 2.4)] * 3, ('head', R): lambda t: (22 + 3 * S(w * t / 2.4), 0, 12), ('arm_{s}', R): lambda t: (-16, 0, 6), ('tuft_{s}', R): lambda t: (0, 0, -30)})
    m['death'] = one(3, {('body', R): lambda t: (-84 * soft(t, .6, 1.3), 0, 0), ('body', P): lambda t: (0, -8 * soft(t, .6, 1.3), 6 * soft(t, .6, 1.3)), ('head', R): lambda t: (0, 720 * soft(t, 0, 1.2), 0), ('arm_{s}', R): lambda t: (0, 0, 70 * soft(t, .7, 1.4)), ('leg_{s}', R): lambda t: (30 * soft(t, 1, 1.5), 0, 10 * soft(t, 1, 1.5)), ('lid_{s}', P): lambda t: (0, 4.4 * (1 - soft(t, 1.4, 1.7)), 0), ('lid_{s}', Z): lambda t: (1, .02 + .98 * soft(t, 1.4, 1.7), 1), **gone()})
    return a, m

# ---------------------------------------------------------------- Bumbershoot, the Lonely Parasol
def bumbershoot():
    a = Sculpt({'paper': ('plate', ramp('5a1020 8a1c30 b83044 dc4e5c f27e80 ffb4ac')), 'cream': ('plate', ramp('8a7458 b89e7a dcc6a0 f2e4c4 fffaea')), 'rib': ('bark', ramp('2c1a10 4a2e1c 6e482c 946842 b88c60 d8b488')), 'pole': ('bark', ramp('1c0f10 321a1a 4e2a26 703e34 925848')), 'gold': ('plate', ramp('6b3c0c 9c6114 cf9224 f0bf48 fce48c fff8cf')),
                'cord': ('fur', ramp('3a1440 5e2466 88408e b066b2 d498d0')), 'petal': ('leaf', ramp('b0567a d880a0 f4aac0 ffcfdc fff0f4')), 'white': ('plate', ramp('a8a8b0 ccccd2 e8e8ee ffffff')), 'iris': ('glow', ramp('5a1a6a 9a34a8 d45ad8 f498f0 ffdcff')), 'dark': ('plate', ramp('0c060c 180c18 261426 361e36')), 'tongue': ('plate', ramp('7a1f3a a8345a d4567c ee84a0')), 'cloth': ('fur', ramp('1a2440 2c3c62 445a88 6480ac 90aace'))})
    a.bone('root'); a.bone('body', 'root', (0, 10, 0)); a.bone('leg', 'body', (0, 22, 0)); a.bone('foot', 'leg', (0, 4, 0)); a.bone('face', 'body', (0, 40, 0)); a.bone('lid', 'face', (0, 45, -6)); a.bone('tongue', 'face', (0, 35, -5)); a.bone('canopy', 'body', (0, 64, 0)); a.bone('closed', 'body', (0, 64, 0)); a.bone('arm_{s}', 'body', (4, 34, 0)); a.bone('arm_{s}_low', 'arm_{s}', (13, 29, 0))
    a.bar('body', (0, 70, .01), (0, 22, 0), 3.2, 3.2, 'pole', 0); a.leg('leg', (0, 24, 0), (0, 6, 0), 5, 5, 'rib'); a.box('leg', [-4, 20, -4], [8, 3, 8], 'cord'); a.box('leg', [-3.6, 9, -3.6], [7.2, 5, 7.2], 'cloth')
    a.box('foot', [-5, 2.6, -8], [10, 2, 15], 'rib', t=.4); a.box('foot', [-4.4, 0, -5], [8.8, 2.8, 2.6], 'rib'); a.box('foot', [-4.4, 0, 2.6], [8.8, 2.8, 2.6], 'rib'); a.box('foot', [-3, 4, -5.6], [6, 3, 9], 'cream'); a.bar('foot', (0, 6.6, -5.6), (3.8, 4.8, 1), 1, 1, 'cord'); a.bar('foot', (0, 6.6, -5.6), (-3.8, 4.8, 1), 1, 1, 'cord')
    # A paper lantern of a face under the roof: one eye, which has seen a lot of rain.
    a.body('face', [(0, 31, 0, 9, 9), (0, 36, 0, 13, 13), (0, 46, 0, 14, 14), (0, 52, 0, 9, 9)], 'cream')
    for y in (33, 38.6, 44, 49.4): a.box('face', [-7.4, y, -7.4], [14.8, .8, 14.8], 'rib'); a.box('face', [-7, y, -7], [14, .8, 14], 'rib', [0, 45, 0])
    for k in range(2): a.box('face', [-4.4, 40, -8.6], [8.8, 8.8, 2.4], 'white', [0, 0, 45 * k]); a.box('face', [-2.4, 42, -9.3], [4.8, 4.8, 2], 'iris', [0, 0, 45 * k])
    a.box('face', [-1, 42.6, -9.8], [2, 3.6, 1.6], 'dark'); a.box('lid', [-5.4, 44.6, -9.7], [10.8, 5.2, 3.4], 'paper'); a.box('face', [-4, 35, -8], [8, 2, 1.8], 'dark'); a.body('tongue', [(0, 35.4, -6, 3.4, 1.4), (1, 33, -10, 3.6, 1.4), (1.4, 28.6, -11, 3, 1.2)], 'tongue')
    for s, m in (('l', 1), ('r', -1)):
        a.horn(f'arm_{s}', [(4 * m, 35, 0), (13 * m, 29, 0)], 2.4, 2.2, 'rib'); a.horn(f'arm_{s}_low', [(13 * m, 29, 0), (16 * m, 20, -4)], 2.2, 2, 'rib'); a.leg(f'arm_{s}', (9 * m, 32, 0), (15 * m, 26, 0), 7, 7, 'cloth')
        for r in range(3): a.lock(f'arm_{s}', (13 * m + 1.6 * (r - 1), 28.6, 1 + r), 6, 11, 'cloth', [8, r * 60, 0], t=.3 * r)
        for k in range(3): a.horn(f'arm_{s}_low', [(16 * m, 20.4, -4), (16 * m + (k - 1) * 1.8, 17, -6), (16 * m + (k - 1) * 2, 15, -5.4)], 1.5, .9, 'rib')
    # The roof, twelve panels of oiled paper, and the same roof folded away.
    n = 12
    for i in range(n):
        g = math.degrees(i * math.tau / n)
        for (r0, y0, r1, y1, w1, mat) in ((1, 69, 9, 65.6, 5.4, 'paper'), (8, 66, 18, 59.6, 10, 'paper' if i % 3 else 'cream'), (17, 60.2, 27, 50.4, 14.6, 'paper')):
            a.bar('canopy', (-r0 * S(math.radians(g)), y0, -r0 * C(math.radians(g))), (-r1 * S(math.radians(g)), y1, -r1 * C(math.radians(g))), w1, .8, mat, .3, t=.3 * (i % 2))
        h = math.radians(g + 15); a.bar('canopy', (-2 * S(h), 69.4, -2 * C(h)), (-27.6 * S(h), 50.6, -27.6 * C(h)), 1, 1.2, 'rib')
        a.bar('canopy', (-27.4 * S(h), 51.6, -27.4 * C(h)), (-27.4 * S(h) - .01, 46.4, -27.4 * C(h)), .9, .9, 'gold' if i % 2 else 'cord'); a.box('canopy', [-27.4 * S(h) - 1.3, 44.4, -27.4 * C(h) - 1.3], [2.6, 2.6, 2.6], 'petal', [20, 40 * i, 0])
    for i in range(5): g = i * math.tau / 5; q = (13 * S(.5), 64.6, 13 * C(.5)); a.box('canopy', [q[0] + 2.4 * S(g) - 1.5, 64.9 - 2 * C(.5) * C(g) * .9, q[2] + 2.4 * C(g) - 1.5], [3, .8, 3], 'petal', [32, math.degrees(g), 0], t=.5)
    for k in range(2): a.box('canopy', [-3, 68, -3], [6, 3.4, 6], 'gold', [0, 45 * k, 0]); a.box('closed', [-2.4, 68, -2.4], [4.8, 3.4, 4.8], 'gold', [0, 45 * k, 0])
    a.horn('body', [(0, 70, 0), (0, 74, 0), (0, 80, 0)], 2.4, .8, 'gold')
    for i in range(8): h = i * math.tau / 8; a.bar('closed', (-1.6 * S(h), 70, -1.6 * C(h)), (-10.4 * S(h), 30 if i % 2 else 27, -10.4 * C(h)), 8.4, 2.4, 'paper' if i % 4 else 'cream', .2, t=.4 * (i % 2)); a.bar('closed', (-2 * S(h + .39), 70, -2 * C(h + .39)), (-12 * S(h + .39), 26, -12 * C(h + .39)), .9, .9, 'rib')
    a.box('closed', [-10, 34, -10], [20, 2, 20], 'cord'); a.box('closed', [-10, 34, -10], [20, 2, 20], 'cord', [0, 45, 0])
    w = math.tau; UP = {('closed', Z): grow(lambda t: 0)}
    def fold(a0, b0, c0, d0): return {('canopy', Z): lambda t: [max(.001, 1 - soft(t, a0, b0) + soft(t, c0, d0))] * 3, ('closed', Z): lambda t: [max(.001, soft(t, a0, b0) - soft(t, c0, d0))] * 3}
    hop = lambda t, l: abs(S(w * t / l / 2 * 2))
    m = {'idle': clip(3, True, {**UP, ('body', R): lambda t: (2 * S(w * t / 3), 0, 3 * S(w * t / 1.5)), ('canopy', R): lambda t: (0, 8 * S(w * t / 3), 0), ('lid', P): lambda t: (0, 2.6 - 3.2 * hump(t, 2, 2.12, 2.3), 0), ('tongue', R): lambda t: (6 * S(w * t / 1.5), 0, 6 * S(w * t / 3)), ('arm_{s}', R): lambda t: (0, 0, 6 * S(w * t / 3))})}
    m['walk'] = clip(.6, True, {**UP, ('body', P): lambda t: (0, 7 * abs(S(w * t / 1.2)), 0), ('body', R): lambda t: (8 + 5 * C(w * t / .6), 0, 0), ('leg', R): lambda t: (-18 * C(w * t / .6), 0, 0), ('foot', R): lambda t: (16 * abs(S(w * t / 1.2)), 0, 0), ('canopy', P): lambda t: (0, -1.6 * C(w * t / .6), 0), ('tongue', R): lambda t: (30 * abs(S(w * t / 1.2)), 0, 0), ('arm_{s}', R): lambda t: (0, 0, 24 * abs(S(w * t / 1.2))), ('lid', P): lambda t: (0, 2.6, 0)}, .05)
    m['poke'] = one(1.6, {**fold(0, .25, 1.35, 1.6), ('body', R): lambda t: (-24 * hold(t, .1, .45, .6, .7) + 92 * hold(t, .6, .72, 1.1, 1.5), 0, 0), ('body', P): lambda t: (0, -2 * hold(t, .1, .45, .6, .7) + 8 * hold(t, .6, .72, 1.1, 1.5), 6 * hold(t, .1, .45, .6, .7) - 22 * hold(t, .6, .72, 1.1, 1.5)), ('leg', R): lambda t: (-50 * hold(t, .6, .72, 1.1, 1.5), 0, 0), ('arm_{s}', R): lambda t: (0, 0, 20 * hold(t, .1, .4, 1, 1.3))})
    m['whirl'] = one(1.9, {**UP, ('body', R): lambda t: (34 * hold(t, .1, .5, 1.5, 1.8), -1080 * soft(t, .3, 1.6), 0), ('canopy', P): lambda t: (0, -3 * hold(t, .2, .5, 1.5, 1.8), 0), ('arm_{s}', R): lambda t: (0, 0, 60 * hold(t, .3, .6, 1.4, 1.7))}, )
    m['drift'] = clip(3.2, False, {**UP, ('body', R): lambda t: (0, 0, 10 * S(w * t / 1.6)), ('canopy', Z): lambda t: [1 + .08 * hold(t, .1, .4, 2.8, 3), 1, 1 + .08 * hold(t, .1, .4, 2.8, 3)], ('leg', R): lambda t: (18 * S(w * t / 1.2), 0, 0), ('arm_{s}', R): lambda t: (0, 0, 70 * hold(t, .1, .4, 2.6, 2.9)), ('tongue', R): lambda t: (40, 0, 0)}, .08)
    m['flap'] = one(1.6, {('closed', Z): grow(lambda t: 0), ('canopy', Z): lambda t: [1 - .55 * hold(t, .2, .5, .62, .72) - .45 * hold(t, .9, 1, 1.06, 1.16), 1 + .2 * hold(t, .2, .5, .62, .72), 1 - .55 * hold(t, .2, .5, .62, .72) - .45 * hold(t, .9, 1, 1.06, 1.16)], ('body', R): lambda t: (-20 * hold(t, .1, .5, .62, .72) + 46 * hold(t, .64, .76, 1.3, 1.6), 0, 0), ('arm_{s}', R): lambda t: (-20 * hold(t, 0, .4, 1.2, 1.5), 0, 30 * hump(t, .5, .75, 1.3))})
    m['arrive'] = rise(84, UP)
    m['stunned'] = clip(2, True, {**UP, ('canopy', R): lambda t: (180, 20 * S(w * t / 2), 0), ('body', R): lambda t: (12 * S(w * t / 2), 0, 12 * C(w * t / 2)), ('lid', P): lambda t: (0, 0, 0), ('tongue', R): lambda t: (10, 0, 14 * S(w * t / 2)), ('arm_{s}', R): lambda t: (0, 0, -24), ('leg', R): lambda t: (-8 * S(w * t / 2), 0, -8 * C(w * t / 2))})
    m['death'] = one(3, {**fold(.3, .7, 4, 5), ('body', R): lambda t: (0, 200 * soft(t, 0, .8), 86 * soft(t, .9, 1.5)), ('body', P): lambda t: (0, -4 * soft(t, .9, 1.5), 0), ('arm_{s}', R): lambda t: (0, 0, -30 * soft(t, .5, 1)), **gone()})
    return a, m

# ---------------------------------------------------------------- Madame Snapdragon, the Hungry Garden
def snapdragon():
    a = Sculpt({'stem': ('bark', ramp('12240e 20401a 345f28 4e8038 70a450 9cc878')), 'leaf': ('leaf', ramp('123218 1e5226 2e7436 4a984a 74bc68 a8dc96')), 'petal': ('leaf', ramp('5a0e3a 8e1a58 c2307a e85a9c ff92bc ffd0de')), 'lip': ('leaf', ramp('a84a0a d87a14 f8a82e ffd060 fff0aa')), 'maw': ('plate', ramp('2a0618 4a0e2a 721c40 9c3458 c45a74')), 'tooth': ('horn', IVORY),
                'root': ('bark', ramp('1a100a 30200f 4a3419 6a4c28 8c6a3e')), 'dew': ('glow', ramp('0f6a5a 1ca48a 42d8b4 94f6dc e0fff6')), 'lash': ('horn', ramp('1c0a1e 341438 52225a 74387e')), 'pearl': ('plate', ramp('9a8a98 c4b6c0 e6dce2 ffffff'))})
    a.bone('root'); a.bone('bulb', 'root', (0, 0, 0)); a.bone('stem', 'bulb', (0, 16, 0)); a.bone('stem2', 'stem', (0, 34, 6)); a.bone('stem3', 'stem2', (0, 50, 2)); a.bone('head', 'stem3', (0, 62, -4)); a.bone('jaw', 'head', (0, 59, -2)); a.bone('vine_{s}', 'bulb', (11, 10, -2)); a.bone('vine_{s}_low', 'vine_{s}', (26, 24, -6)); a.bone('vine_{s}_tip', 'vine_{s}_low', (34, 12, -16))
    for i in range(9): g = i * math.tau / 9 + .2; a.horn('root', arc((8 * S(g), 5, 8 * C(g)), (S(g), .1, C(g)), (S(g + .8), -.6, C(g + .8)), 5, 5), 4.6, 1.6, 'root', t=.3 * (i % 2))
    a.body('bulb', [(0, 0, .01, 22, 22), (0, 8, 0, 27, 27), (0, 15, 0, 17, 17), (0, 20, 0, 9, 9)], 'stem')
    for r, l, y, t, n in ((62, 23, 8, 0, 8), (34, 20, 12, .6, 7)):
        for i in range(n): q = 360 * i / n + y * 3; a.box('bulb', [-5, y, -l - 7], [10, .9, l], 'leaf', [r - 62 + 14, q, 0], (0, y, 0), t=t + .3 * (i % 2)); a.box('bulb', [-3.2, y + .2, -l - 11], [6.4, .9, 5], 'leaf', [r - 62 + 14, q, 0], (0, y, 0), t=t + .5)
    a.body('stem', [(0, 15, 0, 9, 9), (0, 26, 5, 8, 8), (0, 35, 6, 7.4, 7.4)], 'stem'); a.body('stem2', [(0, 34, 6, 7.4, 7.4), (0, 44, 5, 7, 7), (0, 51, 2, 6.6, 6.6)], 'stem'); a.body('stem3', [(0, 50, 2, 6.6, 6.6), (0, 57, -1, 7, 7), (0, 62, -4, 9, 9)], 'stem')
    for b, x, y, z, r in (('stem', 4, 26, 5, 40), ('stem', -4, 32, 7, 200), ('stem2', 4, 42, 6, 320), ('stem2', -3, 47, 4, 150)): a.box(b, [x - 4, y, z - 13], [8, .8, 13], 'leaf', [-16, r, 8], (x * .4, y, z), t=.4)
    for b, y, z in (('stem', 22, 3), ('stem', 30, 6), ('stem2', 38, 6), ('stem2', 46, 4), ('stem3', 54, 1)):
        for m in (1, -1): a.horn(b, [(3 * m, y, z), (6.6 * m, y + 2, z + 1)], 1.5, .6, 'tooth')
    for i in range(7): g = -2.1 + i * .7; a.box('stem3', [5.6 * S(g) - 1.6, 56, -2 + 5.6 * C(g) * -1 - 1.6], [3.2, 3.2, 3.2], 'pearl', [20, 30 * i, 0], t=.3)    # pearls, because a lady is a lady
    # Two lips like a snapdragon flower, with more teeth than a flower should have.
    a.body('head', [(0, 64, 4, 16, 13), (0, 67, -6, 24, 14), (0, 66.4, -16, 23, 10), (0, 65, -24, 15, 7)], 'petal'); a.box('head', [-10, 60.6, -24], [20, 1.4, 24], 'maw')
    a.body('jaw', [(0, 57, 2, 14, 8), (0, 54.6, -8, 21, 9), (0, 54.6, -18, 19, 8), (0, 56, -23, 12, 5)], 'lip'); a.box('jaw', [-8.6, 58.2, -22], [17.2, 1.4, 22], 'maw', t=.4); a.box('jaw', [-3, 59, -18], [6, 1.6, 14], 'maw', t=1.3)
    for x, z, l in ((-9.6, -8, 5), (-9, -14, 6), (-7, -20, 7), (-3, -24, 5.4), (3, -24, 5.4), (7, -20, 7), (9, -14, 6), (9.6, -8, 5)): a.horn('head', [(x, 62, z), (x * .96, 62 - l * .6, z - .8), (x * .9, 62 - l, z)], 2, .7, 'tooth')
    for x, z, l in ((-8, -11, 5), (-7, -17, 5.4), (-2, -21.6, 4.4), (2, -21.6, 4.4), (7, -17, 5.4), (8, -11, 5)): a.horn('jaw', [(x, 58, z), (x * .96, 58 + l * .6, z - .6), (x * .92, 58 + l, z)], 1.9, .7, 'tooth')
    for i in range(9): g = -1.5 + i * .375; a.box('head', [-3.8, 66, 0], [7.6, 17 - abs(i - 4) * 1.2, 1], 'petal', [-28 - 6 * (i % 2), 0, math.degrees(g)], (0, 66, 1), t=.5 * (i % 2)); a.box('head', [-2, 66, -.8], [4, 9, 1], 'lip', [-20, 0, math.degrees(g)], (0, 66, 1), t=.3)
    for m in (1, -1):                                            # drops of dew for eyes, and lashes
        a.box('head', [7.6 * m - 2, 70.4, -15], [4, 4, 4], 'dew', [20, 30, 10]); a.box('head', [7.6 * m - 2.6, 73.4, -16], [5.2, 1.4, 5.4], 'petal', [0, 0, -16 * m], t=-1)
        for k in range(3): a.horn('head', arc((7.6 * m + (k - 1) * 1.8 * m, 73.6, -16), (.2 * (k - 1) * m, .4, -1), (.4 * (k - 1) * m, 1, -.4), 2, 2), .8, .5, 'lash')
    for s, m in (('l', 1), ('r', -1)):
        a.horn(f'vine_{s}', [(10 * m, 9, -2), (17 * m, 20, -3), (26 * m, 24, -6)], 4.4, 3.6, 'stem'); a.horn(f'vine_{s}_low', [(26 * m, 24, -6), (32 * m, 20, -11), (34 * m, 12, -16)], 3.6, 3, 'stem'); a.body(f'vine_{s}_tip', [(34 * m, 13, -16, 6, 6), (34 * m, 10, -22, 8, 7), (34 * m, 9, -27, 5, 5)], 'petal')
        for k in range(4): a.horn(f'vine_{s}_tip', [(34 * m + (k - 1.5) * 2, 8, -26 + abs(k - 1.5)), (34 * m + (k - 1.5) * 2.2, 5, -27)], 1.2, .6, 'tooth')
        for k in range(3): a.box(f'vine_{s}', [m * (13 + 5 * k) - 2.4, 15 + 4 * k, -12], [4.8, .7, 9], 'leaf', [-20, 30 * k * m, 0], t=.3 * k)
    w = math.tau; sway = lambda t, l, k=1: {('stem', R): lambda t: (3 * k * S(w * t / l), 0, 4 * k * S(w * t / l + 1)), ('stem2', R): lambda t: (4 * k * S(w * t / l - .8), 0, 5 * k * S(w * t / l)), ('stem3', R): lambda t: (4 * k * S(w * t / l - 1.6), 0, 5 * k * S(w * t / l - 1))}
    V = {('vine_{s}', R): lambda t: (4 * S(w * t / 3), 6 * C(w * t / 3), 6 * S(w * t / 3)), ('vine_{s}_low', R): lambda t: (8 * S(w * t / 3 - 1), 0, 8 * S(w * t / 3 - 1)), ('vine_{s}_tip', R): lambda t: (12 * S(w * t / 3 - 2), 0, 0)}
    m = {'idle': clip(3, True, {**sway(0, 3), **V, ('jaw', R): lambda t: (6 + 5 * S(w * t / 3), 0, 0)}), 'walk': clip(1.5, True, {**sway(0, 1.5, 1.6), ('bulb', R): lambda t: (0, 10 * S(w * t / 1.5), 0)})}
    lunge = lambda t, a0, b0, c0, d0: hold(t, a0, b0, c0, d0); wind = lambda t: hold(t, 0, .4, .5, .62)
    def strike(l, hit, out): return {('stem', R): lambda t: (-22 * hold(t, 0, hit - .2, hit - .1, hit) + 44 * hold(t, hit - .08, hit + .04, out, out + .4), 0, 0), ('stem2', R): lambda t: (-26 * hold(t, 0, hit - .2, hit - .1, hit) + 40 * hold(t, hit - .08, hit + .04, out, out + .4), 0, 0), ('stem3', R): lambda t: (20 * hold(t, 0, hit - .2, hit - .1, hit) - 14 * hold(t, hit - .08, hit + .04, out, out + .4), 0, 0), ('head', R): lambda t: (10 * hold(t, 0, hit - .2, hit - .1, hit) - 40 * hold(t, hit - .08, hit + .04, out, out + .4), 0, 0), ('jaw', R): lambda t: (46 * hold(t, .1, hit - .2, hit, hit + .06), 0, 0)}
    m['snap'] = one(1.3, strike(1.3, .65, .8)); m['gulp'] = one(1.9, {**strike(1.9, .95, 1.1), ('head', Z): lambda t: [1 + .2 * hold(t, .3, .8, 1, 1.2)] * 3})
    m['chew'] = clip(.8, True, {('stem', R): lambda t: (-8, 0, 4 * S(w * t / .8)), ('stem2', R): lambda t: (-10, 0, 5 * S(w * t / .8)), ('stem3', R): lambda t: (10, 0, 0), ('head', R): lambda t: (-20 + 4 * S(w * t / .4), 0, 7 * S(w * t / .8)), ('jaw', R): lambda t: (6 + 6 * S(w * t / .4), 0, 0), ('stem3', Z): lambda t: [1.3 + .15 * S(w * t / .4), 1, 1.3 + .15 * S(w * t / .4)], **V}, .05)
    m['whip'] = one(1.5, {('vine_{s}', R): lambda t: (-60 * hold(t, 0, .4, .5, .65), 30 * hold(t, 0, .4, .5, .6) - 70 * hump(t, .52, .7, 1.2), 30 * hold(t, 0, .4, .5, .7)), ('vine_{s}_low', R): lambda t: (-30 * hold(t, 0, .4, .5, .7), 0, 20 * hold(t, 0, .4, .5, .7)), ('bulb', R): lambda t: (0, 24 * S(t * 9) * hold(t, .3, .5, 1, 1.4), 0), ('head', R): lambda t: (-14 * hold(t, 0, .4, 1, 1.4), 0, 0)})
    m['bloom'] = one(2, {('bulb', Z): lambda t: [1 + .12 * hump(t, .2, .6, .9) + .1 * hump(t, .9, 1.2, 1.6), 1 - .1 * hump(t, .2, .6, .9), 1 + .12 * hump(t, .2, .6, .9) + .1 * hump(t, .9, 1.2, 1.6)], ('vine_{s}', R): lambda t: (40 * hold(t, .1, .5, 1.5, 1.9), 0, -30 * hold(t, .1, .5, 1.5, 1.9)), ('stem', R): lambda t: (10 * hold(t, .1, .5, 1.5, 1.9), 0, 0), ('head', R): lambda t: (24 * hold(t, .1, .5, 1.5, 1.9), 0, 5 * S(t * 20) * hold(t, .4, .6, 1.4, 1.6))})
    m['dig'] = one(1.2, {('root', P): lambda t: (0, -92 * soft(t, .2, 1.2), 0), ('root', R): lambda t: (0, 200 * soft(t, 0, 1.2), 0), ('vine_{s}', R): lambda t: (0, 0, 50 * soft(t, 0, .4))})
    m['arrive'] = rise(92, {('jaw', R): lambda t: (40 * hold(t, 1.1, 1.4, 1.6, 2), 0, 0), ('head', R): lambda t: (-24 * hold(t, 1.1, 1.4, 1.6, 2), 0, 0)})
    m['stunned'] = clip(2, True, {('stem', R): lambda t: (26, 0, 6 * S(w * t / 2)), ('stem2', R): lambda t: (40, 0, 8 * S(w * t / 2 - .7)), ('stem3', R): lambda t: (34, 0, 0), ('head', R): lambda t: (-20, 0, 12 * S(w * t / 2 - 1)), ('jaw', R): lambda t: (34, 0, 0), ('vine_{s}', R): lambda t: (30, 0, -26), ('vine_{s}_low', R): lambda t: (20, 0, 0)})
    m['death'] = one(3, {('stem', R): lambda t: (-20 * hold(t, .1, .4, .6, .9) + 50 * soft(t, .8, 1.6), 0, 20 * soft(t, .8, 1.6)), ('stem2', R): lambda t: (48 * soft(t, .8, 1.6), 0, 10 * soft(t, 1, 1.6)), ('stem3', R): lambda t: (40 * soft(t, .9, 1.7), 0, 0), ('head', R): lambda t: (-40 * hold(t, .1, .4, .6, .9), 0, 30 * soft(t, 1, 1.8)), ('jaw', R): lambda t: (40 * hold(t, .1, .3, 1.4, 2), 0, 0), ('vine_{s}', R): lambda t: (30 * soft(t, 1, 1.6), 0, -40 * soft(t, 1, 1.6)), **gone()})
    return a, m

# ---------------------------------------------------------------- Maestro Morel, the Fungus Symphony
def morel():
    a = Sculpt({'cap': ('scale', ramp('24140c 3e2414 5e3a20 845632 aa7a4c d0a474 eccb9e')), 'pit': ('plate', ramp('120a08 20120c 301c12 42281a')), 'flesh': ('fur', ramp('6e5a44 9a8462 c4ae86 e4d4ae f8efd4')), 'coat': ('fur', ramp('0c0c18 16182a 242842 383e60 545c84 7c86ac')), 'shirt': ('fur', ramp('9a9aa4 c2c2ca e4e4ea ffffff')), 'red': ('fur', ramp('4a0e14 7c1a20 ab2c2c d14c3e ec7c62')),
                'gold': ('plate', ramp('6b3c0c 9c6114 cf9224 f0bf48 fce48c fff8cf')), 'eye': ('glow', ramp('0f5a7a 1c8fb4 36c9e6 8cf0ff e0ffff')), 'dark': ('plate', ramp('0c0709 180e11 27181a 382425')), 'baton': ('horn', ramp('8a7a60 b8a888 e0d4b8 fffaf0')), 'drum': ('plate', ramp('3a1a20 5e2a32 8a4248 b46264 d88c86')), 'puff': ('plate', ramp('8a8070 b4aa98 d8d0c0 f4eee2 ffffff')), 'spore': ('glow', ramp('1c6a4a 2ea468 58e090 a4ffc0 ecfff2'))})
    a.bone('root'); a.bone('body', 'root', (0, 20, 0)); a.bone('head', 'body', (0, 42, 0)); a.bone('cap', 'head', (0, 50, 0)); a.bone('arm_{s}', 'body', (8.6, 39, 0)); a.bone('arm_{s}_low', 'arm_{s}', (14, 30, 0)); a.bone('baton', 'arm_r_low', (-16, 21, -2)); a.bone('leg_{s}', 'body', (4, 20, 0)); a.bone('leg_{s}_low', 'leg_{s}', (4.4, 11, -.6)); a.bone('tails', 'body', (0, 23, 5)); a.bone('drum', 'body', (0, 30, 8)); a.bone('band', 'root', (0, 0, 0))
    a.body('body', [(0, 20, 0, 12, 10), (0, 27, 0, 15, 12.6), (0, 36, 0, 16, 12), (0, 41, 0, 11, 9)], 'coat'); a.box('body', [-4, 22, -7.2], [8, 18, 2.6], 'shirt'); a.box('body', [-6, 21, -7], [3.4, 19, 2.8], 'coat', [0, 0, -7], both=True, t=.8)
    for y in (24, 28, 32): a.box('body', [-.8, y, -7.7], [1.6, 1.6, 1], 'gold', t=.6)
    for m in (1, -1): a.box('body', [2.6 * m - 2.4, 37, -8.2], [4.8, 3.8, 2], 'red', [0, 0, 18 * m], t=.3)
    a.box('body', [-1.2, 37.6, -8.8], [2.4, 2.6, 2], 'red', t=1); a.box('body', [3.4, 33, -7.4], [3.6, 1.2, 1.2], 'shirt', [0, 0, 8])
    for x in (2.4, 6): a.box('tails', [x - 2.2, 5, 4.4], [4.6, 18, .9], 'coat', [8, -6, 5], (x, 23, 5), both=True, cut=1)
    for k in range(2): a.box('drum', [-8, 23, 6.6], [16, 16, 9], 'drum', [0, 0, 45 * k]); a.box('drum', [-7.2, 23.8, 15.2], [14.4, 14.4, .9], 'puff', [0, 0, 45 * k], t=.4); a.box('drum', [-8.4, 22.6, 13.6], [16.8, 16.8, 1.4], 'gold', [0, 0, 45 * k]); a.box('drum', [-8.4, 22.6, 7.4], [16.8, 16.8, 1.4], 'gold', [0, 0, 45 * k])
    for s, m in (('l', 1), ('r', -1)):
        a.leg(f'arm_{s}', (8 * m, 39, 0), (14 * m, 30, 0), 6.4, 6.6, 'coat'); a.leg(f'arm_{s}_low', (14 * m, 30.4, 0), (16 * m, 23, -1.6), 5.4, 5.6, 'coat', t=.3); a.box(f'arm_{s}_low', [16 * m - 3.2, 21.6, -5], [6.4, 2.6, 6.4], 'shirt'); a.box(f'arm_{s}_low', [16 * m - 2.6, 18, -4.6], [5.2, 4.4, 5.4], 'flesh')
        for k in range(3): a.horn(f'arm_{s}_low', [(16 * m + (k - 1) * 1.7, 18.6, -4), (16 * m + (k - 1) * 1.9, 15.6, -4.6)], 1.5, 1.1, 'flesh')
        a.box(f'body', [8.6 * m - 4, 39.4, -4], [8, 1.6, 8], 'gold', [0, 0, -14 * m])
        for k in range(5): a.lock('body', (8.6 * m + (k - 2) * 1.4, 39.8 - abs(k - 2) * .1, -4.2), 1.2, 3.4, 'gold', [-10, 0, 0], t=.4)
        a.leg(f'leg_{s}', (4 * m, 21, 0), (4.4 * m, 11, -.6), 6.2, 6.4, 'coat', t=-.5); a.leg(f'leg_{s}_low', (4.4 * m, 11, -.6), (4.6 * m, 4, 0), 5.2, 5.4, 'coat', t=-.5); a.box(f'leg_{s}_low', [4.6 * m - 2.8, 0, -7], [5.6, 4, 10], 'dark', t=.8); a.box(f'leg_{s}_low', [4.6 * m - 3.2, 3.4, -3.4], [6.4, 3, 6.4], 'shirt')
    a.horn('baton', [(-16, 19, 2), (-16, 20, -8), (-16, 21.4, -24)], 1.7, .8, 'baton', t=.4); a.box('baton', [-17.6, 17.6, 1], [3.2, 3.2, 3.2], 'gold'); a.box('baton', [-17, 20.4, -25.6], [2, 2, 2], 'spore')
    a.body('head', [(0, 41, 0, 9, 9), (0, 46, 0, 13, 12.4), (0, 51, 0, 13, 12.4)], 'flesh')
    for i in range(10): g = i * math.tau / 10; a.lock('head', (6 * S(g), 43, 5.6 * C(g)), 3.6, 4.6, 'flesh', [-30, math.degrees(g) + 180, 0], t=.5)
    for m in (1, -1): a.box('head', [3.2 * m - 1.6, 46.2, -7], [3.2, 3.2, 1.4], 'dark'); a.box('head', [3.2 * m - .9, 46.8, -7.4], [1.8, 1.8, 1.4], 'eye'); a.box('head', [3.4 * m - 2.4, 49.4, -7.4], [4.8, 1.2, 1.4], 'cap', [0, 0, 18 * m])
    a.horn('head', arc((0, 46.6, -6.6), (0, .2, -1), (0, -.2, -1), 2, 1.8), 2.4, 1.6, 'flesh', t=.4); a.horn('head', arc((.6, 44, -6.6), (1, -.1, -.3), (1, 1.2, 0), 4, 1.5), 1.6, .6, 'cap', both=True); a.box('head', [-1.4, 42, -6.8], [2.8, .9, 1], 'dark')
    # The cap of a morel: a honeycomb, and every pit hums its own note.
    a.body('cap', [(0, 50, .01, 20, 20), (0, 58, 0, 21, 21), (0, 67, 1, 17, 17), (0, 75, 2, 9, 9)], 'cap', t=-.6)
    for row, (y, r, n) in enumerate(((51, 10.2, 10), (57, 11, 10), (63, 10, 9), (69, 8, 7), (74, 5, 5))):
        for i in range(n):
            g = (i + .5 * (row % 2)) * math.tau / n; d = math.degrees(g); c = (r * S(g), y, r * C(g)); up = (0, 0, 0, 14, 26)[row]
            a.box('cap', [c[0] - 2.2, y - 2.2, c[2] - .6], [4.4, 4.6, 1.2], 'pit', [-up, d, 0]); a.box('cap', [c[0] - 3.2, y + 2.2, c[2] - 1], [6.4, 1.3, 2.4], 'cap', [-up, d, 8 * (-1) ** i], t=1); a.box('cap', [c[0] - 3.3, y - 2.6, c[2] - 1], [1.3, 5.2, 2.4], 'cap', [-up, d, -8], c, t=.7)
            if (i + row * 2) % 4 == 0: a.box('cap', [c[0] - 1, y - 1, c[2] - 1], [2, 2, 2], 'spore', [20, d, 0])
    for i in range(4):                                           # the brass section
        x, z, h = ((-20, -6, 9), (20, -4, 11), (-15, 12, 13), (16, 13, 8))[i]; a.leg('band', (x, h, z), (x, 0, z), 4, 4, 'flesh'); a.box('band', [x - 5, h - 1, z - 5], [10, 4, 10], 'drum', [0, 30 * i, 0]); a.box('band', [x - 3.4, h + 2.4, z - 3.4], [6.8, 2, 6.8], 'drum', [0, 45 + 30 * i, 0], t=.7)
        for m in (1, -1): a.box('band', [x + 1.1 * m - .5, h - 4, z - 2.5], [1, 1.6, .8], 'eye')
    w = math.tau; BAND = {('band', P): lambda t: (0, -18, 0)}; beat = lambda t: abs(S(w * t / 2))
    def out(a0, b0, c0, d0): return {('band', P): lambda t: (0, -18 + 18 * hold(t, a0, b0, c0, d0) + 2.4 * abs(S(w * t / 1)) * hold(t, a0, b0, c0, d0), 0)}
    m = biped_moves(stride=26, pace=1., breath=2., arms=16, lean=-2, extra={'idle': {**BAND, ('arm_r', R): lambda t: (-50 - 16 * S(w * t), 0, -16 * C(w * t)), ('arm_r_low', R): lambda t: (-24 - 14 * S(w * t), 0, 0), ('cap', R): lambda t: (3 * S(w * t), 0, 3 * S(w * t / 2)), ('body', P): lambda t: (0, -1.2 * beat(t * 2), 0), ('drum', Z): lambda t: [1 + .05 * beat(t * 2)] * 3}, 'walk': {**BAND, ('arm_r', R): lambda t: (-50 - 20 * S(w * t), 0, -12), ('cap', R): lambda t: (5 * S(w * t * 2), 0, 0), ('tails', R): lambda t: (16 + 8 * S(w * t * 2), 0, 0)}}); del m['attack']
    def act(l, tr): return one(l, {**BAND, **tr})
    m['lunge'] = act(1.6, {('arm_r', R): lambda t: (-86 * hold(t, .1, .4, 1.3, 1.6) + 30 * hold(t, .1, .35, .45, .52) + 30 * hold(t, .75, .9, .96, 1.02), 0, 0), ('arm_r_low', R): lambda t: (-70 * hold(t, .1, .35, .45, .52) - 70 * hold(t, .75, .9, .96, 1.02), 0, 0), ('baton', R): lambda t: (74 * hold(t, .1, .4, 1.3, 1.6), 0, 0), ('body', R): lambda t: (8 * hump(t, .45, .55, .8) + 12 * hump(t, .95, 1.05, 1.5), -24 * hold(t, .1, .4, 1.3, 1.6), 0), ('body', P): lambda t: (0, 0, -5 * hump(t, .45, .55, .8) - 7 * hump(t, .95, 1.05, 1.5)), ('leg_l', R): lambda t: (-30 * hold(t, .1, .5, 1.3, 1.6), 0, 0), ('leg_r', R): lambda t: (26 * hold(t, .1, .5, 1.3, 1.6), 0, 0), ('arm_l', R): lambda t: (40 * hold(t, .1, .4, 1.3, 1.6), 0, 30)})
    m['cue'] = one(3.6, {**out(.1, .5, 3, 3.5), ('arm_{s}', R): lambda t: (-110 - 40 * S(w * t) * hold(t, 0, .3, 3.2, 3.6) if .1 < t < 3.5 else 0, 0, 26 * C(w * t) * hold(t, 0, .3, 3.2, 3.6)), ('arm_{s}_low', R): lambda t: (-20 - 20 * S(w * t), 0, 0), ('cap', R): lambda t: (8 * S(w * t), 0, 6 * S(w * t / 2)), ('head', R): lambda t: (-8, 14 * S(w * t / 2), 0), ('body', P): lambda t: (0, -2 * beat(t * 2), 0)})
    m['drumroll'] = act(3.2, {('drum', Z): lambda t: [1 + .2 * abs(S(w * t / 2)) * hold(t, .4, .6, 2.8, 3.1)] * 3, ('body', R): lambda t: (26 * hold(t, .1, .4, 2.8, 3.1) + 3 * S(t * 50) * hold(t, .4, .6, 2.8, 3.1), 0, 0), ('head', R): lambda t: (-22 * hold(t, .1, .4, 2.8, 3.1), 0, 0), ('arm_{s}', R): lambda t: (60 * hold(t, .1, .4, 2.8, 3.1) + 22 * S(t * 40) * hold(t, .4, .6, 2.8, 3.1), 0, 20), ('arm_{s}_low', R): lambda t: (40 * hold(t, .1, .4, 2.8, 3.1), 0, 0)})
    m['encore'] = act(1.8, {('cap', Z): lambda t: [1 + .25 * hold(t, .2, .8, .9, 1.02), 1 - .25 * hold(t, .2, .8, .9, 1.02) + .2 * hump(t, .95, 1.1, 1.5), 1 + .25 * hold(t, .2, .8, .9, 1.02)], ('head', R): lambda t: (22 * hold(t, .2, .8, .9, 1.05), 0, 0), ('arm_{s}', R): lambda t: (-30 * hold(t, .2, .8, .9, 1.05) - 140 * hold(t, .92, 1.06, 1.4, 1.7), 0, 40 * hold(t, .92, 1.06, 1.4, 1.7))})
    m['arrive'] = rise(80, {**BAND, ('arm_r', R): lambda t: (-150 * hold(t, 1.1, 1.4, 1.6, 2), 0, 0), ('body', R): lambda t: (34 * hump(t, 1.5, 1.75, 2), 0, 0)})
    m['stunned'] = clip(2, True, {**BAND, ('body', R): lambda t: (30, 0, 4 * S(w * t / 2)), ('head', R): lambda t: (20, 0, 10 * S(w * t / 2)), ('cap', R): lambda t: (14, 0, 12 * S(w * t / 2 - .6)), ('leg_{s}', R): lambda t: (-26, 0, 6), ('leg_{s}_low', R): lambda t: (30, 0, 0), ('arm_{s}', R): lambda t: (-34, 0, 0), ('body', P): lambda t: (0, -2, 0)})
    m['death'] = one(3, {**BAND, ('body', R): lambda t: (40 * hold(t, .2, .6, 1, 1.3) - 86 * soft(t, 1.3, 1.9), 0, 0), ('body', P): lambda t: (0, -16 * soft(t, 1.3, 1.9), 0), ('arm_r', R): lambda t: (-60 * hold(t, .2, .6, 1, 1.3), 0, 60 * soft(t, 1.4, 2)), ('arm_l', R): lambda t: (30 * hold(t, .2, .6, 1, 1.3), 0, 60 * soft(t, 1.4, 2)), ('leg_{s}', R): lambda t: (80 * soft(t, 1.3, 1.9), 0, 0), ('cap', P): lambda t: (0, 0, 10 * soft(t, 1.8, 2.3)), **gone()})
    return a, m

# ---------------------------------------------------------------- item pictures
T = {k: ramp(v) for k, v in {
    'straw': '5a3a12 83591c ad7d2a d2a341 ecc763 fae394 fff5c4', 'gold': '6b3c0c 9c6114 cf9224 f0bf48 fce48c fff8cf', 'iron': '25282f 3d434d 5d6672 848e99 b0b9c0 dde3e6 f6fbfb',
    'wood': '22140c 3b2415 583820 79512f 9c7245 bf9762', 'red': '4a0e14 7c1a20 ab2c2c d14c3e ec7c62 ffb08e', 'night': '0c0d14 171925 262a3b 3a4058 565f7d 8790b4', 'blue': '141c44 24356e 3c56a0 6286c8 9ab8e8 d2e6ff',
    'hide': '1c110e 32201a 4d3228 6b4838 89604a a87d60 c69c7c', 'bristle': '0f0b0e 1f171c 33272d 4a3a40 66535a 8c767a', 'ivory': '5a4630 8f7448 c4a86e e4cf98 f8eccb fffbee', 'truffle': '140e12 271d20 3f3031 5a4843 7b685d a08c7c',
    'pink': '7a1f3a a8345a d4567c ee84a0 ffb6c4 ffe2e6', 'toad': '101a12 1d2e1d 31482a 4a6638 678549 8aa563 b3c78a', 'wart': '3a2a18 5f4426 8a6434 b58a4a d9b46e', 'pearl': '3a2a5c 5e4a8c 8c78bc bcaae0 e2d6f6 ffffff', 'lime': '3a6a10 6aa018 a6d63a d8f57c f6ffc8',
    'cactus': '10261a 1b3f28 2b5c38 41794a 5f9a60 88bb7e b5d9a3', 'bloom': '7a1434 b5244c e84a6e ff86a0 ffc8d2 fff0f0', 'glass': '3a5a68 5f8a98 92bcc6 c4e2e6 f0ffff', 'aqua': '0c3c5a 146488 2496b8 58c8dc a8f0f0 f0ffff', 'bronze': '3a2010 64381a 925a2a c08544 e4b474 ffe2ae',
    'stone': '262a30 3a4047 525a62 6d767e 8b949a aab2b5 cbd1d0', 'warm': '33291f 4d3f31 6b5946 8a755d a99377 c6b295 e2d2b6', 'moss': '1c3214 2f4f1e 4a7430 6e9a48 9cc270', 'fluff': '8f98a8 b4bcc8 d4dbe2 ecf1f4 ffffff', 'sun': '4a2c10 74481a 9f6a26 c89038 e2b254 f2d07e fdeab0', 'china': '8a8fa4 b4b9c8 d6dae2 f0f2f4 ffffff', 'owl': '281c22 3e2c30 584042 745a56 947a70 b49c8c', 'paper': '5a1020 8a1c30 b83044 dc4e5c f27e80 ffb4ac',
    'bamboo': '4a3212 74541e a07a30 c8a24a e6c874 f8e8ae', 'drum': '3a1a20 5e2a32 8a4248 b46264 d88c86 f4b8ac', 'mint': '0f5a52 1c8f7c 36c9a6 7cf0cc ccffec ffffff'}.items()}
def speck(i, j): return 1.3 if rnd(i, j, 5) > .86 else -1.1 if rnd(i, j, 9) > .8 else 0

def last_straw():
    a = Icon()
    for k, (x, y) in enumerate(((7, 5), (11, 2.5), (16, 2), (21, 3), (25.5, 6))): a.limb([(15.6 + (k - 2) * .6, 18), ((x + 16) / 2 + (k - 2) * .8, 10), (x, y)], [1.8, 1.8, 3.2, 1.2], T['straw'], t=(k % 2) * .9)
    for k, (x, y) in enumerate(((9, 29), (13, 30.5), (18, 30.5), (23, 28.5))): a.limb([(15.8, 16), (x, y)], [2, 2.4], T['straw'], t=-.6 + (k % 2))
    a.poly([(11.5, 14), (20.5, 14), (21.5, 19.5), (10.5, 19.5)], T['red'], bulge=3); a.limb([(20, 17.5), (25, 20.5), (26, 25)], [3, 3.4, 2], T['red'])
    return a.dots([(12, 16), (14, 18), (17, 16), (19, 18)], T['gold'], 4)
def royal_straw():
    a = Icon()
    for k in range(6): a.limb([(5 + k * 1.5, 29 - k * .2), (11 + k * 1.5, 17 + k * .5), (15 + k * 2.6, 4 + abs(k - 2.5) * 1.8)], [1.6, 1.8, 2.4], T['straw'], t=(k % 3) * .6 - .4)
    for k in range(6):
        x, y = 15 + k * 2.6, 4 + abs(k - 2.5) * 1.8
        for q in range(3): a.ball(x - .8 + (q % 2) * 1.8 - q * .4, y + q * 2.1, 1.5, 1.7, T['gold'], t=.5)
    return a.limb([(8.4, 18.6), (18, 21.6)], 3.4, T['red'], t=.3)
def midnight_feather():
    a = Icon(); a.poly([(28, 3), (29, 9), (25, 17), (18, 23), (11, 26), (8, 23), (10, 15), (16, 8), (23, 4)], T['night'], bulge=5, t=.5, grain=lambda i, j: -1 if (i * 2 + j) % 5 == 0 else 0, contrast=4)
    a.poly([(28, 3), (29, 9), (25, 17), (19.5, 17), (22, 9)], T['blue'], bulge=3, t=-.6, grain=lambda i, j: -1 if (i * 2 + j) % 5 == 0 else 0)
    return a.limb([(4, 29), (11, 22), (19, 13.5), (26, 5)], [1.7, 1.4, .9], T['ivory'], edge=0)
def dented_crown():
    a = Icon(); a.ball(16, 11, 11, 4, T['wood'], t=-2, contrast=1)
    a.poly([(4, 9), (7, 14), (10, 5), (13.5, 13), (16.5, 3.5), (19, 12), (23, 5.5), (25, 13), (28.5, 8), (26.5, 26), (16, 28.5), (5.5, 26)], T['iron'], bulge=6, grain=1.2, contrast=3.8)
    a.poly([(5, 21.5), (16, 24), (27, 21.5), (26.5, 26), (16, 28.5), (5.5, 26)], T['gold'], bulge=2.4); a.ball(12, 18, 3, 2.4, T['iron'], turn=30, t=-1.4, contrast=-3)
    for x, y in ((10, 5.5), (16.5, 4), (23, 6)): a.ball(x, y, 1.7, 1.7, T['gold'], t=.6)
    return a.ball(16, 25.6, 2, 1.8, T['red'], t=.8)
def royal_hayfork():
    a = Icon(); a.limb([(2.5, 29.5), (19, 13)], 3, T['wood'], grain=1.2)
    for p in ([(18, 14), (13.5, 11), (16.5, 5), (22, 2)], [(18, 14), (24, 8), (30, 2)], [(18, 14), (21, 18.5), (27, 15.5), (30, 10)]): a.limb(p, [2.8, 2.4, 1], T['iron'], t=.5, contrast=4)
    a.limb([(14.8, 17.2), (18.6, 13.4)], 4.6, T['gold']); a.limb([(12, 17), (9.5, 21), (12, 24.5)], [2.4, 2.8, 1.4], T['red']); return a.limb([(4.6, 27.4), (7.2, 24.8)], 3.6, T['straw'])
def crow_call():
    a = Icon(); a.limb([(5, 26), (20, 11)], [5, 7.5], T['wood'], grain=1.2); a.limb([(20, 11), (25.5, 5.5)], [8.5, 10.5], T['gold'], contrast=4); a.ball(26, 5.4, 3.4, 3.4, T['night'], t=-1.6)
    a.limb([(9.5, 21.5), (11.6, 19.4)], 7, T['red']); a.poly([(12, 21), (20, 22.5), (23, 29.5), (16, 28)], T['night'], bulge=2.5, t=1, grain=lambda i, j: -1 if (i + j) % 4 == 0 else 0)
    return a.dots([(14, 16), (16, 14), (18, 12)], T['wood'], 0)

def hog_wild():
    a = Icon(); a.ball(15, 17, 11.5, 11, T['hide'], grain=1.3); a.poly([(5, 11), (3, 2), (11, 6.5)], T['hide'], bulge=2.5); a.poly([(25, 11), (28, 2.5), (19.5, 6.5)], T['hide'], bulge=2.5)
    a.poly([(9, 9), (11, 3), (13.5, 6.5), (15.5, 1.5), (17.5, 6.5), (20.5, 3), (21.5, 9)], T['bristle'], bulge=2.5, t=.6)
    a.ball(15, 21, 6.6, 4.8, T['pink'], t=-.5, contrast=2.6); a.ball(12.6, 21, 1.2, 1.7, T['bristle'], t=-2); a.ball(17.6, 21, 1.2, 1.7, T['bristle'], t=-2)
    for m in (-1, 1): a.limb([(15 + 7 * m, 25), (15 + 11.5 * m, 23.5), (15 + 12 * m, 17.5)], [3.4, 3, 1], T['ivory'], t=.5); a.ball(15 + 5.4 * m, 13.4, 1.7, 1.5, T['gold'], t=1.4)
    return a.limb([(8, 11), (12, 12)], 1.5, T['bristle'], edge=0).limb([(22, 11), (18, 12)], 1.5, T['bristle'], edge=0)
def bristle_hide():
    a = Icon(); a.poly([(4, 5), (10, 7), (16, 4.5), (22, 7), (28, 4), (26.5, 13), (28, 21), (25, 28), (19, 25.5), (14, 28.5), (8, 26), (3, 28), (5, 18), (3.5, 11)], T['hide'], bulge=4, grain=1.8)
    for k in range(5): a.limb([(9 + k * 3.4, 25 - k * .4), (8.6 + k * 3.5, 18 - (k % 2) * 2), (10 + k * 3.3, 9 + (k % 2) * 2)], [3, 3, 1], T['bristle'], t=.8 - (k % 2) * .8)
    return a
def black_truffle():
    a = Icon(); a.ball(16, 18, 12, 10.5, T['truffle'], grain=speck, contrast=3.8)
    for x, y, r in ((9, 13, 3.4), (17, 10, 3.8), (23, 15, 3.4), (12, 21, 3.6), (20, 22, 3.6), (26, 21, 2.2), (6, 20, 2.4)): a.ball(x, y, r, r * .9, T['truffle'], t=.9, contrast=3)
    return a.dots([(13, 15), (21, 12), (16, 18), (9, 18), (24, 19)], T['gold'], 4).dots([(14, 15), (17, 18), (21, 13)], T['gold'], 3)
def baron_tusk():
    a = Icon(); a.limb([(8, 27), (19, 25), (26, 17), (26, 5)], [9.5, 8, 5.4, 1], T['ivory'], grain=.8, contrast=4); a.limb([(5.5, 23.2), (8.5, 31)], 4, T['gold']); a.limb([(11.8, 21.6), (14.4, 29.6)], 2.6, T['gold'])
    return a.ball(7.4, 27, 1.8, 1.8, T['red'], t=.8).dots([(18, 24), (19, 23), (20, 22)], T['ivory'], 1)
def tusk_cleaver():
    a = Icon(); a.limb([(3, 29), (19, 13)], 3.2, T['wood'], grain=1); a.limb([(4, 28), (9, 23)], 3.8, T['bristle'], t=.6)
    a.poly([(13, 12), (17, 5), (25, 2), (30, 5), (29, 12), (24, 19), (19, 18)], T['iron'], bulge=5, t=.2, contrast=4); a.limb([(17, 4.6), (25, 2.4), (29.6, 5.4), (28.6, 12), (24, 18.6)], 1.3, T['iron'], t=3, edge=0)
    a.limb([(15, 17), (18, 14), (21, 11)], 4.4, T['gold']); a.limb([(14, 12), (9, 11.5), (6, 7), (7.5, 2.5)], [3.6, 3, 1], T['ivory'], t=.5); return a
def truffle_stew():
    a = Icon(); a.ball(16, 14, 12.5, 5, T['wood'], t=1); a.ball(16, 14, 10.5, 3.8, T['hide'], t=-.4, grain=1, contrast=1)
    for x, y, t in ((11, 13, 'truffle'), (19, 12.5, 'truffle'), (15, 15.4, 'truffle'), (23, 14.6, 'gold'), (8.6, 15, 'moss')): a.ball(x, y, 2.6, 1.9, T[t], t=.6)
    a.poly([(3.5, 15), (8, 18), (16, 19.4), (24, 18), (28.5, 15), (26, 24), (20, 28.5), (12, 28.5), (6, 24)], T['wood'], bulge=6, grain=1)
    for x in (11, 20): a.limb([(x, 9), (x + 2, 6), (x, 3.4), (x + 1.4, 1.4)], [1.6, 1.4, .8], T['glass'], t=.6, edge=0)
    return a

def frog_in_my_throat():
    a = Icon(); a.ball(13, 18, 11, 10.5, T['toad'], grain=1.1); a.ball(13, 22.6, 8.4, 4.4, T['bristle'], t=-2, contrast=1)
    for x in (6.5, 19): a.ball(x, 8, 4, 4, T['toad'], t=.8); a.ball(x, 8, 2.3, 2.3, T['gold'], t=1); a.dots([(int(x) - 1, 8), (int(x), 8), (int(x) + 1, 8)], T['night'], 0)
    a.limb([(12, 23), (20, 25), (26, 19), (27, 10)], [5, 4, 3.4, 3], T['pink'], t=.6); a.ball(27, 8, 3.6, 3.2, T['pink'], t=1); return a.dots([(8, 14), (17, 13), (10, 12), (4, 18)], T['wart'], 4)
def bog_hide():
    a = Icon(); a.poly([(5, 4), (12, 7), (20, 5), (28, 7), (27, 14), (29, 24), (22, 27), (15, 25), (9, 28.5), (3, 25), (5, 15)], T['toad'], bulge=4.5, grain=1.2)
    for x, y, r in ((10, 12, 2.6), (18, 10, 2), (23, 15, 2.8), (14, 19, 3), (22, 22, 2), (8, 22, 1.8)): a.ball(x, y, r, r, T['wart'], t=.3)
    return a.limb([(26, 24), (26.4, 29)], [2.4, 1.6], T['lime'])
def sticky_tongue():
    a = Icon(); a.limb([(5, 26), (12, 28), (17, 22), (12, 15), (15, 8), (22, 7)], [5.6, 5, 4.4, 4.4, 5], T['pink'], contrast=4); a.ball(24.5, 8.6, 5.2, 4.4, T['pink'], turn=20, t=.9)
    a.limb([(24, 12), (24.4, 18)], [2.2, 1.6], T['lime']); a.limb([(13.6, 17), (13, 21)], [1.8, 1.2], T['lime']); return a.dots([(22, 7), (23, 6), (10, 26), (14, 11)], T['pink'], 5)
def grump_pearl():
    a = Icon(); a.ball(16, 21.5, 13.5, 8.5, T['toad'], grain=1); a.ball(16, 19.5, 10.6, 5.6, T['pink'], t=-1); a.ball(16, 14, 8.6, 8.6, T['pearl'], contrast=4.2)
    a.limb([(10.6, 12), (14, 13.6)], 1.5, T['pearl'], t=-3, edge=0); a.limb([(21.4, 12), (18, 13.6)], 1.5, T['pearl'], t=-3, edge=0); a.limb([(12.6, 18.4), (16, 16.8), (19.4, 18.4)], 1.4, T['pearl'], t=-3, edge=0)
    return a.dots([(12, 8), (13, 8), (12, 9)], T['pearl'], 5)
def tongue_lash():
    a = Icon(); a.limb([(3, 29), (10, 22)], 4.4, T['wood'], grain=1); a.limb([(9, 23), (11.6, 20.4)], 5.6, T['gold']); a.limb([(11, 21), (19, 20), (25, 24), (29, 18), (24, 12), (16, 11), (12, 6), (18, 2.5)], [4.4, 4, 3.4, 3, 2.6], T['pink'], t=.3, contrast=4)
    a.ball(19.6, 3.4, 3, 2.3, T['pink'], t=1); return a.ball(4, 28.4, 2.5, 2.5, T['toad'])
def leap_cream():
    a = Icon(); a.poly([(5, 14), (27, 14), (26, 27), (21, 29.5), (11, 29.5), (6, 27)], T['toad'], bulge=6, contrast=4); a.ball(16, 14, 11.4, 4, T['toad'], t=1.4)
    a.ball(16, 12.6, 9.4, 3.6, T['lime'], t=.3); a.poly([(9, 12), (12, 6), (17, 7), (15, 2.5), (21, 6), (23, 12), (16, 14.5)], T['lime'], bulge=3.5, t=.3); a.ball(16, 22, 4.6, 4, T['ivory'], t=.2, contrast=2)
    return a.limb([(13.4, 23.6), (16, 20), (18.6, 23.6)], 1.3, T['toad'], edge=0)

def high_noon():
    a = Icon(); a.ball(19, 9, 8, 8, T['gold'], t=.4)
    for k in range(8): g = k * math.tau / 8; a.limb([(19 + 9.5 * C(g), 9 + 9.5 * S(g)), (19 + 11.6 * C(g), 9 + 11.6 * S(g))], [2.2, 1], T['gold'], t=.6)
    a.limb([(8, 28), (11, 19)], [6.4, 5], T['cactus'], grain=1); a.limb([(9.6, 18), (28, 15)], [6.2, 4.6], T['cactus'], grain=lambda i, j: -1 if j % 3 == 0 else 0); a.limb([(26, 15.3), (29, 14.9)], 5.4, T['gold']); a.limb([(14, 20.6), (17, 24), (19.4, 20)], 1.6, T['gold'])
    return a.dots([(13, 15), (18, 14), (22, 14), (7, 25), (11, 23), (16, 19)], T['ivory'], 5)
def iron_spine():
    a = Icon()
    for q, t in (([(4, 20), (20, 3)], 0), ([(7, 28), (28, 7)], .6), ([(15, 30), (29, 18)], 0)): a.limb(q, [4.4, 3, .9], T['ivory'], t=t, contrast=4.4)
    for x, y in ((5, 19.5), (8.4, 26.6), (16.4, 28.8)): a.ball(x, y, 3, 2.6, T['cactus'], turn=-45)
    return a
def desert_bloom():
    a = Icon(); a.limb([(16, 30), (16, 18)], 3.4, T['cactus']); a.ball(10.6, 27, 4, 2, T['cactus'], turn=20); a.ball(21.6, 27, 4, 2, T['cactus'], turn=-20, t=.5)
    for r, l, t in ((7.4, 5.4, -.6), (4.4, 4.2, .7)):
        for k in range(8): g = k * math.tau / 8 + (.4 if r > 6 else 0); a.ball(16 + r * C(g), 12.5 + r * .9 * S(g), l, 2.5, T['bloom'], turn=math.degrees(g), t=t)
    return a.ball(16, 12.5, 3.2, 3, T['gold'], t=.5, grain=1.4)
def cactus_heart():
    a = Icon(); a.poly([(16, 29.5), (6, 20), (3, 12), (6, 6), (11, 5), (16, 9), (21, 5), (26, 6), (29, 12), (26, 20)], T['cactus'], bulge=5, contrast=4, grain=lambda i, j: -1 if (i - 16) % 4 == 0 else 0)
    a.poly([(16, 24.5), (9.6, 17.6), (8, 13), (10, 10), (12.6, 10), (16, 13.4), (19.4, 10), (22, 10), (24, 13), (22.4, 17.6)], T['gold'], bulge=4, t=.5); a.ball(22, 6, 3.4, 3, T['bloom'], t=.5)
    return a.dots([(5, 10), (4, 14), (8, 21), (12, 25), (20, 25), (24, 21), (27, 15), (8, 6)], T['ivory'], 5)
def spine_saber():
    a = blade(T['ivory'], T['ivory'], T['bloom'], T['cactus'], 5.4, ((.2, 4.4), (.3, 2.8), (.45, 4.4), (.55, 2.6), (.68, 4), (.76, 2.4))); return a.ball(9, 23, 2.4, 2.4, T['gold'], t=.6)
def bloom_water():
    a = Icon(); a.poly([(12.5, 5), (19.5, 5), (19.5, 12), (26, 19), (25, 26.5), (20, 29.5), (12, 29.5), (7, 26.5), (6, 19), (12.5, 12)], T['glass'], bulge=5, contrast=3); a.poly([(8, 19), (24, 19), (24, 25.6), (19.6, 28), (12.4, 28), (8, 25.6)], T['aqua'], bulge=4.5, t=.4)
    a.limb([(16, 6), (16, 2)], 5.4, T['wood'], grain=1)
    for k in range(5): g = k * math.tau / 5 - 1.57; a.ball(16 + 3.2 * C(g), 23 + 2.8 * S(g), 2.3, 1.7, T['bloom'], turn=math.degrees(g), t=.6)
    return a.ball(16, 23, 1.3, 1.3, T['gold'], t=1).dots([(10, 20), (10, 21), (14, 10), (14, 11)], T['glass'], 4)

def tipping_point():
    a = Icon(); a.poly([(3, 27), (16, 22), (29, 27), (26, 30.5), (6, 30.5)], T['warm'], bulge=3); a.limb([(4, 15), (28, 21)], 3.8, T['stone'], grain=1); a.poly([(13, 27.5), (16, 18), (19.4, 27.5)], T['stone'], bulge=3, t=-.6)
    a.ball(23.4, 14.6, 5.2, 4.6, T['stone'], t=.4, grain=1); a.ball(23, 8, 3.8, 3, T['warm'], t=.4); a.ball(23.6, 4, 2.4, 1.9, T['stone'], t=.8); a.ball(7, 11.6, 2.6, 2.4, T['mint'], t=.5)
    return a.dots([(20, 12), (26, 17), (10, 16), (21, 7)], T['moss'], 3)
def balanced_stone():
    a = Icon(); a.ball(16, 25, 11.5, 5.2, T['stone'], grain=1.2); a.ball(14.6, 16.4, 8.4, 4.4, T['warm'], turn=-6, grain=1.2); a.ball(17, 9.6, 6, 3.3, T['stone'], turn=8, t=.5, grain=1); a.ball(16, 4.6, 3.3, 2.2, T['warm'], t=.8)
    return a.limb([(6, 24), (11, 21.4), (15, 22)], [2, 2.6, 1.4], T['moss'])
def lucky_pebble():
    a = Icon(); a.ball(16, 17, 12, 9.6, T['warm'], turn=-18, grain=speck, contrast=3.8); a.ball(16, 17, 4.2, 3.6, T['bristle'], turn=-18, t=-1, contrast=-3)
    a.limb([(5, 15), (10.5, 15)], 1.5, T['ivory'], t=.6, edge=0); a.limb([(21.4, 15), (27, 13)], 1.5, T['ivory'], t=.6, edge=0); return a.limb([(16, 13), (17, 3)], 1.9, T['red']).limb([(17, 3), (22, 2), (25, 6)], [1.9, 1.3], T['red'])
def humming_core():
    a = Icon(); a.poly([(6, 9), (14, 3), (24, 5), (29, 14), (26, 25), (16, 30), (6, 26), (3, 17)], T['stone'], bulge=6, grain=1.3, contrast=3.8); a.poly([(13, 7), (19, 9), (23, 15), (20, 23), (13, 25), (9, 19), (9, 12)], T['mint'], bulge=5, t=.2, contrast=4)
    a.limb([(3.6, 17), (9, 15), (14, 19), (16, 29)], 1.7, T['stone'], t=-1.6, edge=0); a.limb([(14, 4), (16, 9), (24, 13), (28, 13)], 1.7, T['stone'], t=-1.6, edge=0); return a.ball(16, 15, 2.6, 2.6, T['mint'], t=3, edge=0)
def cairn_hammer():
    a = Icon(); a.limb([(3, 29), (17, 15)], 3.4, T['wood'], grain=1.2); a.limb([(4, 28), (8, 24)], 4.2, T['moss'])
    a.limb([(11, 5), (26, 20)], 9.6, T['stone'], grain=1.3, contrast=4); a.limb([(9.6, 3.6), (12.6, 6.6)], 11, T['warm'], grain=1); a.limb([(24.4, 18.4), (27.4, 21.4)], 11, T['warm'], grain=1); a.ball(18.6, 12.4, 3, 3, T['mint'], t=.6)
    return a.limb([(12, 11), (15, 14)], [2, 1.4], T['moss'])
def stone_soup():
    a = Icon(); a.ball(16, 14, 12.5, 5, T['stone'], t=1); a.ball(16, 14, 10.5, 3.8, T['mint'], t=-1.4, contrast=1); a.ball(13, 12.6, 4.2, 3, T['warm'], t=.4); a.ball(20.6, 14, 2.8, 2, T['stone'], t=.6); a.ball(23.6, 12.6, 1.5, 1.1, T['moss'], t=1)
    a.poly([(3.5, 15), (8, 18), (16, 19.4), (24, 18), (28.5, 15), (26, 24), (20, 28.5), (12, 28.5), (6, 24)], T['stone'], bulge=6, grain=1.4); a.limb([(6, 20), (11, 23), (20, 22.6), (26, 19.6)], [2, 2.4, 1.6], T['moss'])
    for x in (11, 20): a.limb([(x, 8.6), (x + 2, 6), (x, 3.4), (x + 1.4, 1.4)], [1.6, 1.4, .8], T['glass'], t=.6, edge=0)
    return a

# ---------------------------------------------------------------- what they leave behind
G.boss('hayfever', 'Hayfever, the Scarecrow King', hayfever, {
    'last_straw': ('The Last Straw', last_straw(), 'hand'), 'royal_straw': ('Royal Straw', royal_straw(), ''), 'midnight_feather': ('Midnight Feather', midnight_feather(), ''), 'dented_crown': ('Dented Crown', dented_crown(), 'trophy'),
    'royal_hayfork': ('Royal Hayfork', royal_hayfork(), 'swords'), 'crow_call': ('Crow Call', crow_call(), 'hand')},
    [('last_straw', 1, 1), ('dented_crown', 1, 1), ('royal_straw', 4, 8), ('midnight_feather', 3, 6), ('minecraft:hay_block', 3, 6), ('minecraft:pumpkin_pie', 2, 4), ('minecraft:golden_carrot', 4, 8), ('minecraft:emerald', 3, 7), ('royal_hayfork', 1, 1, .15)],
    [shaped('royal_hayfork', ['FCF', ' S ', ' S '], F='minecraft:iron_ingot', C='dented_crown', S='royal_straw'), shaped('crow_call', ['F', 'S', 'B'], 2, F='midnight_feather', S='royal_straw', B='minecraft:bamboo')],
    {'straw_man': ('Straw Man', lambda: hayfever(False))}, {'hayfever': ['royal_straw']})
G.boss('hogwash', 'Hogwash, the Truffle Baron', hogwash, {
    'hog_wild': ('Hog Wild', hog_wild(), 'hand'), 'bristle_hide': ('Bristle Hide', bristle_hide(), ''), 'black_truffle': ('Black Truffle', black_truffle(), ''), 'baron_tusk': ("The Baron's Tusk", baron_tusk(), 'trophy'),
    'tusk_cleaver': ('Tusk Cleaver', tusk_cleaver(), 'axes'), 'truffle_stew': ('Truffle Stew', truffle_stew(), '')},
    [('hog_wild', 1, 1), ('baron_tusk', 1, 1), ('bristle_hide', 3, 6), ('black_truffle', 3, 7), ('minecraft:cooked_porkchop', 6, 12), ('minecraft:leather', 3, 6), ('minecraft:brown_mushroom', 3, 6), ('minecraft:gold_ingot', 3, 6), ('tusk_cleaver', 1, 1, .15)],
    [shaped('tusk_cleaver', ['IT', 'IH', ' H'], I='minecraft:iron_ingot', T='baron_tusk', H='bristle_hide'), shapeless('truffle_stew', 'minecraft:bowl', 'black_truffle', 'minecraft:brown_mushroom', 'minecraft:carrot')],
    {'giant_truffle': ('Giant Truffle', truffle)}, {'hogwash': ['bristle_hide']})
G.boss('kermudgeon', 'Kermudgeon, the Grump of the Bog', kermudgeon, {
    'frog_in_my_throat': ('Frog in My Throat', frog_in_my_throat(), 'hand'), 'bog_hide': ('Bog Hide', bog_hide(), ''), 'sticky_tongue': ('Sticky Tongue', sticky_tongue(), ''), 'grump_pearl': ('Grump Pearl', grump_pearl(), 'trophy'),
    'tongue_lash': ('Tongue Lash', tongue_lash(), 'swords'), 'leap_cream': ('Leap Cream', leap_cream(), '')},
    [('frog_in_my_throat', 1, 1), ('grump_pearl', 1, 1), ('bog_hide', 3, 6), ('sticky_tongue', 2, 4), ('minecraft:slime_ball', 5, 10), ('minecraft:lily_pad', 2, 5), ('minecraft:emerald', 3, 7), ('tongue_lash', 1, 1, .15)],
    [shaped('tongue_lash', ['  T', ' PT', 'H  '], T='sticky_tongue', P='grump_pearl', H='bog_hide'), shapeless('leap_cream', 'minecraft:glass_bottle', 'minecraft:slime_ball', 'minecraft:slime_ball', 'bog_hide', count=2)], repairs={'kermudgeon': ['bog_hide']})
G.boss('prickly_pete', 'Prickly Pete, the Desert Gunslinger', prickly_pete, {
    'high_noon': ('High Noon', high_noon(), 'hand'), 'iron_spine': ('Iron Spine', iron_spine(), ''), 'desert_bloom': ('Desert Bloom', desert_bloom(), ''), 'cactus_heart': ('Cactus Heart', cactus_heart(), 'trophy'),
    'spine_saber': ('Spine Saber', spine_saber(), 'swords'), 'bloom_water': ('Bloom Water', bloom_water(), '')},
    [('high_noon', 1, 1), ('cactus_heart', 1, 1), ('iron_spine', 4, 8), ('desert_bloom', 2, 5), ('minecraft:cactus', 4, 8), ('minecraft:gold_ingot', 3, 7), ('minecraft:dead_bush', 1, 3), ('spine_saber', 1, 1, .15)],
    [shaped('spine_saber', [' S ', ' S ', 'SHS'], S='iron_spine', H='cactus_heart'), shapeless('bloom_water', 'minecraft:glass_bottle', 'desert_bloom', 'minecraft:cactus', count=2)], repairs={'prickly_pete': ['iron_spine']})
G.boss('wobbly', 'Old Wobbly, the Tower of Stones', wobbly, {
    'tipping_point': ('The Tipping Point', tipping_point(), 'hand'), 'balanced_stone': ('Balanced Stone', balanced_stone(), ''), 'lucky_pebble': ('Lucky Pebble', lucky_pebble(), ''), 'humming_core': ('Humming Core', humming_core(), 'trophy'),
    'cairn_hammer': ('Cairn Hammer', cairn_hammer(), 'axes'), 'stone_soup': ('Stone Soup', stone_soup(), '')},
    [('tipping_point', 1, 1), ('humming_core', 1, 1), ('balanced_stone', 4, 8), ('lucky_pebble', 2, 4), ('minecraft:raw_iron', 5, 10), ('minecraft:emerald', 3, 7), ('minecraft:amethyst_shard', 3, 6), ('minecraft:moss_block', 2, 4), ('cairn_hammer', 1, 1, .15)],
    [shaped('cairn_hammer', ['BCB', 'BSB', ' S '], B='balanced_stone', C='humming_core', S='minecraft:stick'), shapeless('stone_soup', 'minecraft:bowl', 'lucky_pebble', 'minecraft:carrot', 'minecraft:potato', count=2)], repairs={'wobbly': ['balanced_stone']})

G.boss('dandelion', 'Dandelion, the Mane Event', dandelion, {
    'make_a_wish': ('Make a Wish', make_a_wish(), 'hand'), 'dandelion_fluff': ('Dandelion Fluff', dandelion_fluff(), ''), 'sunny_pelt': ('Sunny Pelt', sunny_pelt(), ''), 'dent_de_lion': ('Dent de Lion', dent_de_lion(), 'trophy'),
    'the_pride': ('The Pride', the_pride(), 'swords'), 'dandelion_tea': ('Dandelion Tea', dandelion_tea(), '')},
    [('make_a_wish', 1, 1), ('dent_de_lion', 1, 1), ('dandelion_fluff', 4, 8), ('sunny_pelt', 3, 6), ('minecraft:dandelion', 4, 8), ('minecraft:leather', 3, 6), ('minecraft:honeycomb', 3, 6), ('minecraft:gold_ingot', 3, 6), ('the_pride', 1, 1, .15)],
    [shaped('the_pride', [' G ', ' T ', 'PSP'], G='minecraft:gold_ingot', T='dent_de_lion', P='sunny_pelt', S='minecraft:stick'), shapeless('dandelion_tea', 'minecraft:glass_bottle', 'dandelion_fluff', 'minecraft:dandelion', 'minecraft:sugar', count=2)],
    {'dandelion_sprout': ('Dandelion Sprout', sprout)}, {'dandelion': ['sunny_pelt']})
G.boss('hootenanny', 'Hootenanny, the Night Owlbear', hootenanny, {
    'hoos_there': ("Hoo's There?", hoos_there(), 'hand'), 'owlbear_down': ('Owlbear Down', owlbear_down(), ''), 'great_talon': ('Great Talon', great_talon(), ''), 'sleepless_eye': ('Sleepless Eye', sleepless_eye(), 'trophy'),
    'bear_arms': ('Bear Arms', bear_arms(), 'axes'), 'warm_milk': ('Warm Milk', warm_milk(), '')},
    [('hoos_there', 1, 1), ('sleepless_eye', 1, 1), ('owlbear_down', 4, 8), ('great_talon', 2, 4), ('minecraft:feather', 4, 8), ('minecraft:sweet_berries', 5, 10), ('minecraft:salmon', 2, 5), ('minecraft:emerald', 3, 7), ('bear_arms', 1, 1, .15)],
    [shaped('bear_arms', ['TE', 'TS', ' S'], T='great_talon', E='sleepless_eye', S='minecraft:stick'), shapeless('warm_milk', 'minecraft:milk_bucket', 'minecraft:honey_bottle', 'owlbear_down', count=3)], repairs={'hootenanny': ['great_talon']})
G.boss('bumbershoot', 'Bumbershoot, the Lonely Parasol', bumbershoot, {
    'rain_check': ('Rain Check', rain_check(), 'hand'), 'oiled_paper': ('Oiled Paper', oiled_paper(), ''), 'parasol_rib': ('Parasol Rib', parasol_rib(), ''), 'wooden_sandal': ('Wooden Sandal', wooden_sandal(), 'trophy'),
    'parasol_blade': ('Parasol Blade', parasol_blade(), 'swords'), 'petal_storm': ('Petal Storm', petal_storm(), '')},
    [('rain_check', 1, 1), ('wooden_sandal', 1, 1), ('oiled_paper', 4, 8), ('parasol_rib', 3, 6), ('minecraft:bamboo', 6, 12), ('minecraft:pink_petals', 4, 8), ('minecraft:cherry_sapling', 1, 3), ('minecraft:emerald', 3, 7), ('parasol_blade', 1, 1, .15)],
    [shaped('parasol_blade', ['  I', 'PI ', 'WP '], I='minecraft:iron_ingot', P='oiled_paper', W='wooden_sandal'), shapeless('petal_storm', 'oiled_paper', 'minecraft:pink_petals', 'minecraft:pink_petals', 'minecraft:gunpowder', count=3)], repairs={'bumbershoot': ['parasol_rib']})
G.boss('snapdragon', 'Madame Snapdragon, the Hungry Garden', snapdragon, {
    'big_bite': ('Big Bite', big_bite(), 'hand'), 'velvet_petal': ('Velvet Petal', velvet_petal(), ''), 'sticky_nectar': ('Sticky Nectar', sticky_nectar(), ''), 'madames_pearls': ("Madame's Pearls", madames_pearls(), 'trophy'),
    'garden_shears': ('Garden Shears', garden_shears(), 'swords'), 'nectar_bomb': ('Nectar Bomb', nectar_bomb(), '')},
    [('big_bite', 1, 1), ('madames_pearls', 1, 1), ('velvet_petal', 4, 8), ('sticky_nectar', 2, 5), ('minecraft:melon_slice', 6, 12), ('minecraft:cocoa_beans', 4, 8), ('minecraft:vine', 3, 6), ('minecraft:emerald', 3, 7), ('garden_shears', 1, 1, .15)],
    [shaped('garden_shears', ['I I', ' M ', 'V V'], I='minecraft:iron_ingot', M='madames_pearls', V='velvet_petal'), shapeless('nectar_bomb', 'sticky_nectar', 'velvet_petal', 'minecraft:gunpowder', count=3)], repairs={'snapdragon': ['velvet_petal']})
G.boss('morel', 'Maestro Morel, the Fungus Symphony', morel, {
    'earworm': ('Earworm', earworm(), 'hand'), 'sheet_mushroom': ('Sheet Mushroom', sheet_mushroom(), ''), 'drumskin_cap': ('Drumskin Cap', drumskin_cap(), ''), 'first_baton': ('First Baton', first_baton(), 'trophy'),
    'tuning_fork': ('Tuning Fork', tuning_fork(), 'swords'), 'mushroom_march': ('Mushroom March', mushroom_march(), '')},
    [('earworm', 1, 1), ('first_baton', 1, 1), ('sheet_mushroom', 4, 8), ('drumskin_cap', 2, 4), ('minecraft:red_mushroom', 4, 8), ('minecraft:brown_mushroom', 4, 8), ('minecraft:note_block', 1, 3), ('minecraft:emerald', 3, 7), ('tuning_fork', 1, 1, .15)],
    [shaped('tuning_fork', ['I I', 'IBI', ' C '], I='minecraft:iron_ingot', B='first_baton', C='drumskin_cap'), shapeless('mushroom_march', 'sheet_mushroom', 'drumskin_cap', 'minecraft:sugar', count=3)], repairs={'morel': ['drumskin_cap']})
import armour_land; armour_land.add(G)
import land_third_items; land_third_items.add(G)
import land_fourth_items; land_fourth_items.add(G)
import land_fifth_items; land_fifth_items.add(G)

if __name__ == '__main__': G.main()
