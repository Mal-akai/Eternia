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

# ---------------------------------------------------------------- what they leave behind
# ---------------------------------------------------------------- item pictures
T = {k: ramp(v) for k, v in {
    'straw': '5a3a12 83591c ad7d2a d2a341 ecc763 fae394 fff5c4', 'gold': '6b3c0c 9c6114 cf9224 f0bf48 fce48c fff8cf', 'iron': '25282f 3d434d 5d6672 848e99 b0b9c0 dde3e6 f6fbfb',
    'wood': '22140c 3b2415 583820 79512f 9c7245 bf9762', 'red': '4a0e14 7c1a20 ab2c2c d14c3e ec7c62 ffb08e', 'night': '0c0d14 171925 262a3b 3a4058 565f7d 8790b4', 'blue': '141c44 24356e 3c56a0 6286c8 9ab8e8 d2e6ff',
    'hide': '1c110e 32201a 4d3228 6b4838 89604a a87d60 c69c7c', 'bristle': '0f0b0e 1f171c 33272d 4a3a40 66535a 8c767a', 'ivory': '5a4630 8f7448 c4a86e e4cf98 f8eccb fffbee', 'truffle': '140e12 271d20 3f3031 5a4843 7b685d a08c7c',
    'pink': '7a1f3a a8345a d4567c ee84a0 ffb6c4 ffe2e6', 'toad': '101a12 1d2e1d 31482a 4a6638 678549 8aa563 b3c78a', 'wart': '3a2a18 5f4426 8a6434 b58a4a d9b46e', 'pearl': '3a2a5c 5e4a8c 8c78bc bcaae0 e2d6f6 ffffff', 'lime': '3a6a10 6aa018 a6d63a d8f57c f6ffc8',
    'cactus': '10261a 1b3f28 2b5c38 41794a 5f9a60 88bb7e b5d9a3', 'bloom': '7a1434 b5244c e84a6e ff86a0 ffc8d2 fff0f0', 'glass': '3a5a68 5f8a98 92bcc6 c4e2e6 f0ffff', 'aqua': '0c3c5a 146488 2496b8 58c8dc a8f0f0 f0ffff', 'bronze': '3a2010 64381a 925a2a c08544 e4b474 ffe2ae',
    'stone': '262a30 3a4047 525a62 6d767e 8b949a aab2b5 cbd1d0', 'warm': '33291f 4d3f31 6b5946 8a755d a99377 c6b295 e2d2b6', 'moss': '1c3214 2f4f1e 4a7430 6e9a48 9cc270', 'mint': '0f5a52 1c8f7c 36c9a6 7cf0cc ccffec ffffff'}.items()}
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

if __name__ == '__main__': G.main()
