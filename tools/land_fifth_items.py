"""What bosses 21 to 25 of the land leave behind: icons, loot, recipes and armour. Called by bosses_land.py; models: land_fifth.py."""
import math
from sculpt import arc, ramp
from boss_kit import Icon, shaped, shapeless
from boss_armour import frame, coat, trousers, shoes
from armour_land import GOLD, IVORY, MOSS, M, ROPE, WOOD, around, rags, ruff, studs, tone
from land_fourth_items import C, S, T as OLD, ring, w
import land_fifth as L
T = {**OLD, **{k: ramp(v) for k, v in dict(
    hat='4a0a10 7c141a ae2428 d84038 f07058 ffb090', blue='122a5a 1e4488 3064b4 5088d4 84b4ee c0dcff', terra='5a2a18 84422a ac5e3e cc7e58 e8a680 fcd0b4', lilac='3a1a6a 5c349a 8458c4 ac88e0 d4bcf4 f4ecff', hydra='0e2a14 1a4422 2c6634 448a4a 6cb068 a4d894', bloomb='1c2c7a 2c48b0 4c74dc 80a4f4 bcd4ff f0f6ff', bloomp='8a1a54 bc3878 e0649c f49cc0 ffcce0 fff2f8', bloomv='5a1a6a 84309a b054c4 d488e0 f0bcf4 fff0ff',
    sand='6a4a22 966c34 c0924c dcb46c f0d494 fff0c4', turq='0c5a5a 1c8a86 3cbcb0 84e4d4 d4fff4', fig='2a0c30 4a1c50 703478 985a9c c492c0', pump='7a2c06 aa460c dc6a14 f88c28 ffb050 ffd488', fire='7a1a04 d84a0c ff9020 ffe070 fffcd8', hide='2a1a10 4a2e1a 70462a 966440 bc885a dcb084', plate='141a22 232e3a 364656 506678 728ca0 a0b8c8', cap='08080c 14141c 242430 3a3a4c 5c5c74', brain='6a2c3a 9a4a58 c87080 e8a0a8 fcd0d0', purple='301a5a 4c2c8a 6e48ba 9a74e0 d0b4ff').items()}}
def flower(a, x, y, r, mt, n=6, turn=0.):
    """A hydrangea head: small four-leaf flowers packed into a ball."""
    a.ball(x, y, r, r * .94, T[mt], t=-.8)
    for i in range(n): g = turn + i * w / n; a.ball(x + r * .58 * S(g), y - r * .54 * C(g), r * .46, r * .42, T[mt], t=.35 + .3 * C(g), contrast=4.4)
    a.ball(x, y, r * .42, r * .4, T[mt], t=.9, contrast=4.4); return a.dots([(round(x + r * .58 * S(turn + i * w / n)), round(y - r * .54 * C(turn + i * w / n))) for i in range(n)] + [(round(x), round(y))], T['sun'], 4)

# ---- Gnorman
def spot():
    a = Icon(); a.ball(16, 27.6, 12, 3.6, T['grass'], grain=1.6); a.poly([(10.4, 17), (21.6, 17), (23.6, 27.4), (8.4, 27.4)], T['blue'], bulge=5); a.limb([(8.8, 23.6), (23.2, 23.6)], 1.8, T['wood']); a.ball(16, 23.6, 1.6, 1.6, T['gold']); a.ball(16, 14, 5, 4.4, T['skin']); a.poly([(9.6, 14), (22.4, 14), (19.4, 21), (16, 24), (12.6, 21)], T['milk'], bulge=4, contrast=4); a.ball(16, 14.4, 2, 1.7, T['terra'], t=1)
    a.poly([(8.4, 12.6), (16.8, .6), (23.6, 12.6), (16, 14)], T['hat'], bulge=5, contrast=4.4); a.limb([(8.8, 12), (16, 13.4), (23.2, 12)], 1.6, T['hat'], t=1.4); a.dots([(13, 13), (19, 13)], T['teal'], 4)
    for x in (5, 9, 23, 27): a.limb([(x, 29), (x + (x - 16) * .12, 23.6)], [2, .7], T['grass'], t=.7)
    return a
def ceramic():
    a = Icon(); a.poly([(3, 12), (11, 4), (18, 9), (14, 20), (6, 21)], T['blue'], bulge=4, contrast=4); a.poly([(17, 5), (28, 3), (30, 14), (22, 17), (18, 11)], T['hat'], bulge=4, t=.3); a.poly([(9, 21), (16, 16), (27, 18), (25, 28), (13, 30)], T['terra'], bulge=4, t=.5)
    for p in (((3, 12), (11, 4), (18, 9)), ((17, 5), (28, 3)), ((9, 21), (16, 16), (27, 18))): a.limb(p, 1.3, T['paper'], t=.8, edge=0)
    a.limb([(13, 28), (17, 23), (16, 20)], .8, T['terra'], t=-2, edge=0); return a.dots([(8, 11), (22, 8), (20, 22)], T['white'], 4)
def felt():
    a = Icon(); a.poly([(5, 27), (14, 14), (22, 2), (26, 15), (28, 26), (17, 30)], T['hat'], bulge=6, grain=1.6, contrast=4)
    for p in (((9, 24), (17, 26.4), (26, 23)), ((13, 17), (19, 18.6), (25.4, 16))): a.limb(p, 1, T['hat'], t=-1.4, edge=0)
    a.limb([(5, 27), (17, 30), (28, 26)], 2.4, T['hat'], t=1.2); a.limb([(22, 3), (17, 1.6), (13, 4)], [2.6, 1], T['hat'], t=.4); return a.limb([(8, 22.6), (10, 20), (12, 21.4)], 1, T['milk'], t=.6, edge=0)
def tinyhat():
    a = Icon(); a.ball(16, 27, 13, 3.6, T['wood'], t=.4); a.ball(16, 25.6, 10.6, 2.6, T['plum'], t=.3); a.poly([(9, 25), (16.6, 5), (23.4, 25), (16, 27)], T['hat'], bulge=5, contrast=4.6, t=.2); a.limb([(9, 24.4), (16, 26.4), (23.4, 24.4)], 2, T['hat'], t=1.4); a.limb([(16.6, 6), (18, 3)], [2, .8], T['hat'])
    for x, y, r in ((12.6, 20, 1.3), (19, 21, 1.5), (16, 14, 1.1)): a.ball(x, y, r, r, T['white'], t=.4, edge=0)
    a.poly([(3, 23), (3, 14), (16, 1.4), (29, 14), (29, 23), (27.6, 23), (27, 15), (16, 4), (5, 15), (4.4, 23)], T['glass'], bulge=1.5, t=.6); return a.limb([(7, 20), (7, 15), (11, 10.6)], 1.3, T['white'], edge=0, t=.5)
def catch():
    a = Icon(); a.limb([(3, 30), (17, 14), (27, 3)], [3.6, 2.6, 1.4], T['wood'], grain=1); a.limb([(4, 29), (9, 23)], 4, T['bark'], t=.5); a.ball(11.6, 23, 3.4, 3.4, T['gold'], contrast=4.4); a.ball(11.6, 23, 1.3, 1.3, T['iron'], t=-.6); a.limb([(27, 3), (28.6, 13)], .9, T['white'], edge=0)
    a.limb([(28.6, 13), (28.4, 21), (24.6, 24.4), (20.4, 22.4), (20, 17.6)], [2.4, 3, 3.4, 2.4, .9], T['iron'], contrast=5); a.limb([(20, 18), (22.6, 20)], [1.6, .7], T['iron'], t=.6); a.ball(28.6, 12.6, 1.8, 1.8, T['hat'], t=.5); return a.limb([(12, 20), (20, 11)], .8, T['wood'], t=2, edge=0)
def salad():
    a = Icon()
    for x, y, r, g, m in ((7, 14, 5.4, -30, 'grass'), (25, 13, 5.4, 28, 'grass'), (12, 9, 5.6, -10, 'basil'), (20, 8.6, 5.6, 14, 'grass'), (16, 13, 6, 0, 'basil')): a.ball(x, y, r, r * .76, T[m], turn=g, t=.4, grain=1.4, contrast=4)
    for x, y in ((10, 12), (21, 13), (15.6, 7.6)): a.ball(x, y, 2.4, 2.4, T['red'], t=.6)
    a.ball(25.6, 8, 3, 2, T['hat'], t=.4); a.limb([(25.6, 9), (25.6, 13)], 1.8, T['milk']); a.poly([(3, 16), (29, 16), (25, 27), (20, 30), (12, 30), (7, 27)], T['terra'], bulge=6, contrast=4); a.limb([(3, 16.6), (16, 18.4), (29, 16.6)], 2.6, T['terra'], t=1.2)
    for x in (8, 13, 18, 23): a.limb([(x, 21.6), (x + 2, 24.6)], 1.1, T['milk'], edge=0, t=-.4)
    return a

# ---- Hydrangea
def heads():
    a = Icon()
    for p in (((16, 31), (14, 22), (7, 16)), ((16, 31), (16, 20), (16, 10)), ((16, 31), (18, 22), (25, 16))): a.limb(p, [3.4, 3, 2.4], T['hydra'], contrast=4)
    for x, y, m, g in ((7, 13, 'bloomv', .3), (25, 13, 'bloomp', .6), (16, 7.6, 'bloomb', 0)): flower(a, x, y, 6.6, m, 6, g); a.poly([(x - 3, y + 1), (x + 3, y + 1), (x, y + 6)], T['hydra'], bulge=2, t=.3); a.dots([(round(x - 1.6), round(y + 2)), (round(x + 1.6), round(y + 2))], T['sun'], 4); a.limb([(x - 1, y + 4), (x - 1, y + 5.6)], .9, T['ivory'], edge=0); a.limb([(x + 1, y + 4), (x + 1, y + 5.6)], .9, T['ivory'], edge=0)
    return a.ball(20, 25, 4, 2, T['hydra'], turn=-30, t=.9)
def vine():
    a = Icon(); a.limb([(4, 29), (6, 18), (15, 15), (21, 20), (16, 26), (11, 21), (14, 9), (26, 4)], [5, 4.4, 4, 3.6, 3, 3, 2.6, .9], T['hydra'], contrast=4.6, grain=1)
    for x, y, g in ((5, 21, -60), (19, 15, 30), (20, 25, 60), (12, 12, -40), (21, 5.6, 10)): a.ball(x, y, 3.6, 2, T['basil'], turn=g, t=.6); 
    for x, y in ((8, 16), (16, 27.6), (17.6, 8)): a.limb([(x, y), (x + 1.4, y - 3.4)], [1.8, .6], T['drake'], t=.6)
    return a
def bud():
    a = Icon(); a.limb([(16, 31), (16, 23), (10, 16)], [3, 2.6, 2.2], T['hydra']); a.limb([(16, 24), (22, 17)], [2.4, 2.2], T['hydra'])
    for x, y, m, d in ((9, 11, 'bloomb', -1), (23, 11.6, 'bloomp', 1)): a.ball(x, y, 6, 7.4, T[m], turn=14 * d, contrast=4.6, t=.2); a.limb([(x, y - 6.6), (x - 2 * d, y), (x, y + 6)], 1, T[m], t=1.6, edge=0); a.limb([(x + 2, y - 5), (x + 2.6, y + 3)], .9, T[m], t=-1.2, edge=0); [a.poly([(x + q * 5.4, y + 1), (x + q * 2, y + 8), (x + q * 1, y + 3)], T['hydra'], bulge=2, t=.5) for q in (-1, 1)]; a.ball(x, y + 7, 3, 2, T['hydra'])
    a.ball(11.4, 26, 4, 2, T['basil'], turn=24, t=.6); return a.ball(20.8, 27.6, 4, 2, T['basil'], turn=-28, t=.4)
def pressed():
    a = Icon(); a.poly([(4, 2), (28, 2), (28, 30), (4, 30)], T['wood'], bulge=2, contrast=4, t=.3); a.poly([(7, 5), (25, 5), (25, 27), (7, 27)], T['paper'], bulge=2, t=.1); a.limb([(16, 26), (15.4, 19), (16, 13)], 1.5, T['hydra'], t=.3); flower(a, 16, 11.4, 5.6, 'bloomb', 7); a.ball(12, 21, 3.6, 2, T['hydra'], turn=30, t=.6); a.ball(20, 22.6, 3.6, 2, T['hydra'], turn=-30, t=.3); a.dots([(5, 3), (27, 3), (5, 29), (27, 29)], T['gold'], 4); return a.limb([(9, 9), (9, 7), (11, 7)], 1, T['white'], edge=0)
def clippers():
    a = Icon(); a.limb([(3, 30), (20, 12)], [3.4, 4], T['hydra'], contrast=4, grain=1); a.limb([(5, 29.4), (18, 15)], .8, T['hydra'], t=2, edge=0)
    a.poly([(15, 10), (18, 2), (27, 1), (31, 8), (29, 18), (23, 21), (20, 15)], T['iron'], bulge=5, contrast=5); a.poly([(18, 2), (27, 1), (31, 8), (29, 18), (27, 15), (27.6, 8), (25, 4)], T['iron'], bulge=2, t=1.4); flower(a, 18.6, 12.6, 4.4, 'bloomp', 6)
    for x, y in ((9, 21), (12, 24)): a.limb([(x, y), (x - 2.4, y - 2)], [1.8, .6], T['drake'], t=.5)
    return a.ball(6, 24, 3, 1.7, T['basil'], turn=40, t=.6)
def hydrate():
    a = Icon(); a.poly([(8, 9), (24, 9), (22.4, 29), (9.6, 29)], T['glass'], bulge=5, t=.4); a.poly([(9, 13.6), (23, 13.6), (21.6, 27.6), (10.4, 27.6)], T['bloomb'], bulge=5, t=.4, contrast=4); a.ball(16, 13.6, 7, 1.8, T['bloomb'], t=1.6, edge=0); flower(a, 22.4, 8.6, 4.6, 'bloomv', 6); a.limb([(12, 17), (9, 2)], 1.9, T['bloomp'], t=.7)
    for x, y in ((14, 19), (18, 23), (15, 25)): a.ball(x, y, 1.1, 1.1, T['white'], edge=0, t=.3)
    a.limb([(11, 16), (11.8, 25)], 1.2, T['white'], edge=0); return a.ball(8.6, 27.8, 2.6, 1.6, T['basil'], turn=-30, t=.6)

# ---- Cat o' Nine Tales
def curiosity():
    a = Icon(); a.poly([(16, 2), (30, 27), (2, 27)], T['sand'], bulge=5, grain=1, contrast=4)
    for y, l in ((11, 5), (17, 9), (23, 12.4)): a.limb([(16 - l, y), (16 + l, y)], .9, T['sand'], t=-1.4, edge=0)
    a.poly([(5, 17), (11, 11.6), (16, 10.4), (21, 11.6), (27, 17), (21, 22.4), (16, 23.6), (11, 22.4)], T['gold'], bulge=3, t=.4); a.poly([(8, 17), (12, 13.6), (16, 12.6), (20, 13.6), (24, 17), (20, 20.4), (16, 21.4), (12, 20.4)], T['milk'], bulge=3); a.ball(16, 17, 4, 4, T['turq'], t=.6, contrast=4.4); a.limb([(16, 14), (16, 20)], 1.7, T['black'], t=-1, edge=0); a.dots([(14, 15), (18, 19)], T['white'], 4); a.limb([(20, 22), (24, 27), (27.6, 26)], [1.6, 1.4, .7], T['cap'])
    return a.limb([(6, 15), (16, 8.6), (26, 15)], 1.6, T['cap'])
def plush():
    a = Icon(); a.poly([(4, 8), (13, 3), (26, 5), (29, 16), (25, 27), (12, 29), (3, 20)], T['sand'], bulge=6, grain=2, contrast=4)
    for x, y in ((8, 11), (14, 8), (21, 9), (9, 18), (16, 15), (23, 17), (13, 23), (20, 23)): a.limb([(x, y), (x + 1.4, y + 4)], [2.6, .8], T['sand'], t=.9)
    a.limb([(7, 24.4), (15, 21), (25, 24)], 2.6, T['blue'], t=.3); return a.limb([(6, 26.6), (15, 23.6), (24, 26.8)], 1.8, T['gold'])
def tale():
    a = Icon(); a.poly([(7, 7), (25, 7), (24, 26), (8, 26)], T['paper'], bulge=2, grain=.8)
    for y in (6, 26.6): a.limb([(4, y), (28, y)], 5, T['paper'], t=.3, contrast=4); a.ball(3.4, y, 2, 2.6, T['gold']); a.ball(28.6, y, 2, 2.6, T['gold'])
    for i, l in enumerate((11, 8, 11, 5)): a.limb([(10.6, 11.6 + 3 * i), (10.6 + l, 11.6 + 3 * i)], 1.1, T['bark'], t=-.6, edge=0)
    a.ball(21, 21, 3, 3, T['turq'], t=.6); a.limb([(19.4, 19.4), (22.6, 22.6)], .8, T['turq'], t=-1.4, edge=0); return a.limb([(21, 24), (20, 29.6)], [1.8, 1], T['red'])
def answer():
    a = Icon(); a.poly([(6, 29), (5, 9), (10, 3), (22, 3), (27, 9), (26, 29)], T['sand'], bulge=4, contrast=4, grain=1); a.limb([(5.4, 10), (26.6, 10)], 1.9, T['gold']); a.limb([(5.8, 27), (26.2, 27)], 2.2, T['gold']); a.ball(16, 6.4, 2.6, 2, T['turq'], t=.6)
    a.limb([(9.6, 18.6), (14, 23), (23, 13.4)], [3, 3.6, 3], T['venom'], contrast=5, t=.3); return a.limb([(10, 18), (14, 21.6), (22.4, 12.8)], .9, T['white'], edge=0, t=.4)
def cata():
    a = Icon(); a.limb([(3, 30), (12, 20)], 3.8, T['cloth'] if 'cloth' in T else T['blue'], contrast=4); a.limb([(4.6, 26.4), (7.6, 29)], 1.6, T['gold']); a.limb([(7.4, 22.6), (10.4, 25.6)], 1.6, T['gold'])
    for i in range(5): g = math.radians(-8 + 24 * i); p = [(12, 20), (12 + 9 * S(g + .1), 20 - 9 * C(g + .1)), (12 + 18.6 * S(g), 20 - 18.6 * C(g))]; a.limb(p, [3, 2.4, 2], T['sand'], t=.3 * (i % 2)); a.limb([p[2], (p[2][0] + 3.4 * S(g + .6), p[2][1] - 3.4 * C(g + .6))], [3.4, .7], T['ivory'], contrast=5); a.ball(p[2][0], p[2][1], 1.5, 1.5, T['gold'], t=.5)
    a.ball(12, 20, 4, 4, T['gold'], contrast=4); return a.ball(12, 20, 2, 2, T['turq'], t=.8)
def fig():
    a = Icon()
    for x, y, r, t in ((10.6, 20, 8, -.2), (21.6, 21, 7.4, .2)): a.ball(x, y, r, r, T['fig'], contrast=4.6, t=t); a.limb([(x, y - r + 1), (x + 1.4, y - r - 4)], [3.4, 1.6], T['hydra']); a.limb([(x - 3, y - 5), (x - 5, y + 1)], .9, T['fig'], t=1.4, edge=0)
    a.ball(21.6, 21.6, 5.4, 5.4, T['bloomp'], t=-.4); a.ball(21.6, 21.8, 3.2, 3.2, T['honey'], t=.6); a.dots([(20, 20), (23, 20), (21, 23), (24, 23), (19, 22)], T['white'], 3); a.poly([(3, 9), (4, 2), (18, 2), (19, 9), (11, 10.4), (8, 14), (8, 10)], T['milk'], bulge=2, t=.3)
    for i in (0, 1, 2): a.ball(7.4 + 3.8 * i, 6, 1.1, 1.1, T['cap'], t=.6, edge=0)
    return a

# ---- Headless Horace
def face(a, x, y, r, t=0.):
    for d in (-.62, .62, -.3, .3, 0): a.ball(x + r * d, y, r * (.5 if abs(d) > .5 else .46), r * .86, T['pump'], t=t + .35 - abs(d) * .6, contrast=4)
    a.limb([(x, y - r * .8), (x + r * .16, y - r * 1.16), (x + r * .44, y - r * 1.3)], [r * .34, r * .2], T['hydra'], t=.4)
    for m in (-1, 1): a.poly([(x + m * r * .18, y - r * .02), (x + m * r * .66, y - r * .38), (x + m * r * .6, y + r * .04)], T['fire'], bulge=1, t=1.4, edge=0)
    a.poly([(x - r * .7, y + r * .18), (x - r * .36, y + r * .34), (x - r * .2, y + r * .2), (x, y + r * .38), (x + r * .2, y + r * .2), (x + r * .36, y + r * .34), (x + r * .7, y + r * .18), (x + r * .4, y + r * .62), (x, y + r * .7), (x - r * .4, y + r * .62)], T['fire'], bulge=1.4, t=1.4, edge=0); return a
def roll():
    a = Icon()
    for p, q, s in (((15, 12), (5, 3), 6), ((20, 10), (16, 1), 5), ((12, 18), (1, 12), 6), ((11, 24), (2, 22), 4)): a.limb([p, ((p[0] + q[0]) / 2 + 1, (p[1] + q[1]) / 2 - 1), q], [s, s * .7, .8], T['fire'], t=.2, contrast=4)
    return face(a, 19.6, 19.6, 11.4)
def nmane():
    a = Icon()
    for k in range(8): x = 5 + 3.2 * k; a.limb([(x, 9 + k % 2 * 2), (x + 2 - k % 3, 19), (x - 1 + k % 3 * 2, 30 - k % 2 * 4)], [5, 3.6, .8], T['cap'] if k % 2 else T['fire'], t=.3 * (k % 3), contrast=4.4)
    a.ball(16, 8, 13, 4.6, T['cap'], grain=2, t=.4); return a.limb([(6, 9.4), (16, 11), (26, 9.4)], 1.8, T['red'], t=.3)
def horseshoe():
    a = Icon(); a.limb([(9, 3), (4, 12), (7, 23), (16, 28.6), (25, 23), (28, 12), (23, 3)], [4, 5, 6, 6.4, 6, 5, 4], T['iron'], contrast=4.6); a.limb([(8, 5), (6, 13), (9, 21.4), (16, 25.4), (23, 21.4), (26, 13), (24, 5)], 1, T['iron'], t=-1.6, edge=0)
    a.dots([(6, 9), (5, 14), (8, 21), (13, 26), (19, 26), (24, 21), (27, 14), (26, 9)], T['black'], 0); a.limb([(21, 17), (26, 20), (23, 24)], .9, T['black'], edge=0)
    for p in (((9, 4), (7, .6)), ((23, 4), (25.4, .6))): a.limb(p, [3, .8], T['fire'], t=.8)
    return a.limb([(12, 29), (16, 31), (20, 29)], [1, 2.6, 1], T['fire'], t=.6)
def spare():
    a = Icon(); face(a, 16, 13.6, 11.6); a.ball(16, 27.4, 11, 3.6, T['purple'], t=-.2, contrast=4); a.limb([(5, 26.6), (16, 29), (27, 26.6)], 1.3, T['gold'], t=.4); return a.limb([(24, 21), (29, 24), (27, 29)], [1, 2, .8], T['hydra'], t=.5)
def neck():
    a = Icon(); a.limb([(3, 30), (9, 23.6)], 3.6, T['bark']); a.poly([(9.4, 25), (7.4, 22), (15, 12), (25, 2.6), (30.6, 1), (29, 7), (19, 17.6)], T['cap'], bulge=4, contrast=5, t=.6); a.limb([(10.4, 22.6), (19, 13), (29, 2.6)], [2, 2, .8], T['fire'], t=.6, contrast=4, edge=0); a.limb([(5.6, 19), (14, 27)], 3.2, T['iron']); face(a, 9.8, 22.8, 4.4, .4)
    return a.limb([(5, 19), (3, 17)], [2.6, .8], T['iron'], t=.6)
def spice():
    a = Icon(); a.poly([(7, 11), (25, 11), (22.6, 30), (9.4, 30)], T['paper'], bulge=5, contrast=3.6); a.poly([(7.8, 17), (24.2, 17), (23.2, 25), (8.8, 25)], T['bark'], bulge=4, t=.3); face(a, 16, 21, 3.8)
    for x, y, r in ((10, 8.6, 4.4), (22, 8.6, 4.4), (16, 6, 5.6)): a.ball(x, y, r, r * .8, T['milk'], t=.4)
    a.limb([(6, 11), (26, 11)], 2.8, T['milk'], t=-.3); a.limb([(21, 7), (26, .6)], 2.2, T['root'], t=.5); return a.dots([(12, 7), (15, 4), (18, 6), (10, 9), (20, 9)], T['pump'], 2)

# ---- Terry Rasque
def marks():
    a = Icon(); a.poly([(5, 3), (26, 2), (28, 24), (7, 27)], T['paper'], bulge=2, grain=.8, t=.2)
    for k, l in enumerate((9, 12, 7)): a.limb([(8, 19 + 2.4 * k), (8 + l, 18.6 + 2.3 * k)], 1, T['bark'], t=-.6, edge=0)
    a.limb([(10, 15), (13.4, 5), (17, 14.4)], 2.4, T['red'], t=.5); a.limb([(11, 11.6), (16, 11)], 1.7, T['red'], t=.5, edge=0); a.limb([(20, 8.6), (25, 8.2)], 1.8, T['red'], t=.5); a.limb([(22.4, 6), (22.8, 11)], 1.8, T['red'], t=.5)
    for i in range(4): x = 18 + 3.4 * i; a.limb([(x, 30 - i * 1.4), (x + 2, 24 - i * 1.6), (x + 1, 19 - i * 1.4)], [4, 2.8, .8], T['ivory'], contrast=4.6)
    a.ball(23.4, 29.6, 8.6, 3.4, T['hide'], t=.2, grain=1); return a
def tplate():
    a = Icon(); a.poly([(4, 9), (16, 2), (28, 9), (27, 22), (16, 30), (5, 22)], T['plate'], bulge=6, contrast=4.6); a.poly([(9, 11), (16, 7), (23, 11), (22.4, 20), (16, 25), (9.6, 20)], T['purple'], bulge=4, t=.5); a.ball(16, 16, 3.6, 3.6, T['fire'], t=.8)
    for p in ((6, 9), (26, 9), (6, 21.6), (26, 21.6)): a.limb([p, (16 + (p[0] - 16) * 1.4, 16 + (p[1] - 16) * 1.3)], [3.6, .9], T['ivory'], contrast=4.4)
    return a.limb([(12, 10), (9.8, 15)], 1, T['white'], edge=0)
def paper():
    a = Icon(); a.poly([(9, 4), (28, 6), (25, 29), (6, 26)], T['milk'], bulge=2, t=-.4); a.poly([(5, 2.6), (24, 3), (24, 27), (4, 27.6)], T['paper'], bulge=2, grain=.8, t=.4)
    for k, l in enumerate((13, 10, 14, 8, 12)): a.limb([(7.6, 8 + 3.4 * k), (7.6 + l, 8 + 3.4 * k)], 1.1, T['bark'], t=-.7, edge=0)
    for m in (0, 3.4, 6.8): a.limb([(13 + m, 29.6), (15.6 + m, 22)], [2, .7], T['black'], t=-.6, edge=0)
    a.ball(8, 4, 1.5, 1.5, T['iron']); return a.limb([(26, 28), (29.6, 15), (30.4, 12)], [2.6, 2.6, .7], T['gold'])
def gcap():
    a = Icon(); a.poly([(8, 16), (24, 16), (24, 24), (16, 28), (8, 24)], T['cap'], bulge=5, t=.5); a.poly([(1, 12), (16, 4.4), (31, 12), (16, 19.6)], T['cap'], bulge=3, t=1, contrast=3.6); a.limb([(1, 12), (16, 19.6), (31, 12)], 1.3, T['cap'], t=2.4, edge=0); a.limb([(16, 12), (26, 14.4), (26.6, 23)], 1.3, T['gold'], t=.5); a.ball(16, 12, 1.9, 1.3, T['gold'], t=.6); a.limb([(26.6, 22), (26.6, 29.6)], [2, 3.6], T['gold'], contrast=4.6)
    return a.limb([(9, 22), (16, 25.6), (23, 22)], 1.4, T['drake'], t=.3, edge=0)
def exam():
    a = Icon(); a.limb([(3, 30), (20, 11)], [3.6, 4.4], T['hide'], grain=1.4, contrast=4); a.limb([(6, 24.4), (9.6, 28)], 2, T['gold']); a.poly([(13, 11), (11, 3), (18, 5), (23, 1), (25, 7), (31, 8), (27, 13), (30, 20), (22, 19)], T['plate'], bulge=5, contrast=5, t=.3)
    for x, y, m in ((16, 7.6, 'red'), (22.4, 6.4, 'blue'), (26, 11.6, 'gold'), (24.6, 16.6, 'purple')): a.ball(x, y, 2, 2, T[m], t=.6)
    for p, q in (((12, 5), (9, 1)), ((29, 18.6), (31.4, 22))): a.limb([p, q], [3, .8], T['ivory'])
    a.ball(20, 12, 3, 3, T['fire'], t=.6); return a.limb([(5, 29), (17, 15.6)], .8, T['hide'], t=2, edge=0)
def brain():
    a = Icon(); a.ball(16, 25, 15, 5.4, T['plate'], t=.6); a.ball(16, 23.6, 12, 3.6, T['hydra'], t=.4, grain=1.4); a.ball(16, 15, 11.4, 9, T['brain'], contrast=3.6, t=.1)
    for p in (((16, 6), (16.6, 14), (16, 23)), ((8, 11), (11, 9), (13.4, 12), (11, 15)), ((6, 16), (9, 18), (12, 17.4)), ((24, 11), (21, 9), (19, 12), (21.4, 15)), ((26, 16), (23, 18.4), (20, 17.4)), ((10, 21.4), (13, 20), (14, 22))): a.limb(p, 1.1, T['brain'], t=-1.9, edge=0)
    a.poly([(10, 5), (18, 1), (26, 4), (18, 8)], T['cap'], bulge=2, t=.9); a.limb([(18, 4.4), (25, 5.4), (25.4, 10)], 1, T['gold'], t=.6); return a.dots([(11, 10), (21, 11)], T['white'], 3)

# ---------------------------------------------------------------- armour
GNOME = dict(hat=M('4a0a10 7c141a ae2428 d84038 f07058 ffb090', 'fur'), coat=M('122a5a 1e4488 3064b4 5088d4 84b4ee c0dcff', 'fur'), beard=M('8a8e98 b4b8c0 d8dce0 f2f4f6 ffffff', 'fur'), pants=M('3a2a1a 5a4228 7c603c a08258 c4a87c', 'fur'), boot=M('141014 241c22 3a2e36 54444e 78666e', 'bark'), gold=M(GOLD), belt=M('24140c 3e2618 5e3e26 82583a', 'bark'), moss=M(MOSS, 'leaf'), cap=M('7a1a14 ac2c1c d4502c f0865a', 'scale'), white=M('a8a8b0 d0d0d6 f0f0f4 ffffff'), pot=M('5a2a18 84422a ac5e3e cc7e58 e8a680'), pink=M('9a1a3a cc3454 f0607a ffa0ac', 'fur'), iron=M('3a3e46 5c626c 8a929a bcc4c8', 'horn'))
def gnome():
    a = frame(GNOME)
    for i in range(7): u = i / 6; r = 10.6 * (1 - u) ** .8 + 1.2; a.box('head', [-r / 2, 30 + 2.1 * i, -r / 2 + .5 * i * u], [r, 2.6, r], 'hat', [-3 * i, 0, 2 * i], (0, 30, 0), t=.2 * (i % 2))
    a.box('head', [-5.6, 29.4, -5.6], [11.2, 1.8, 11.2], 'hat', t=.8); a.horn('head', [(3.4, 33, -2), (4.6, 35.4, -2.6)], 1, .9, 'white'); a.box('head', [3.2, 35.2, -4], [2.8, 1.2, 2.8], 'cap')
    for i in range(5): x = -3.6 + 1.8 * i; a.lock('head', (x, 27.2, -4.5), 2.4, 7.4 - abs(i - 2) * 1.4, 'beard', [-10, 0, 0], t=.3 * (i % 2))
    for m in (1, -1): a.horn('head', [(.8 * m, 27.4, -5), (3.4 * m, 27.2, -5.4), (4.8 * m, 28.4, -4.8)], 1.6, .7, 'beard', t=.5); a.lock('head', (4.4 * m, 28, -3), 2, 4, 'beard', [0, 30 * m, 0])
    for i in range(3): a.box('body', [-.9, 21.4 - 2.9 * i, -3.5], [1.8, 1.8, .9], 'gold')
    for m in (1, -1): a.box('body', [3 * m - 1.6, 14.2, -3.3], [3.2, 3, .8], 'coat', t=.9); a.box('body', [1.9 * m - 1.4, 22.4, -3.5], [2.8, 2, 1], 'coat', [0, 0, -24 * m], t=1)
    # A flowerpot for a rucksack.
    a.box('body', [-3, 15, 3], [6, 5, 4.4], 'pot'); a.box('body', [-3.6, 19.4, 2.6], [7.2, 1.8, 5.2], 'pot', t=.6); a.leaves('body', [-3, 20.8, 3], [6, 2, 4.4], 'moss'); [a.horn('body', [(x, 21.6, 5), (x * 1.5, 25 + abs(x), 5.6)], .7, .6, 'moss') for x in (-1.8, .2, 1.8)]; [a.box('body', [x * 1.5 - 1, 25 + abs(x), 4.6], [2, 1.6, 2], mt) for x, mt in ((-1.8, 'pink'), (.2, 'gold'), (1.8, 'white'))]
    a.leaves('arm_{s}', [3.2, 22, -3.4], [6.6, 3.2, 6.8], 'coat', [0, 0, -12], .3); a.box('arm_{s}', [2.9, 14, -3.2], [6.2, 2.4, 6.4], 'beard')
    a.box('waist', [-5, 11, -3.1], [10, 2.4, 6.2], 'belt'); a.box('waist', [-1.9, 10.6, -3.8], [3.8, 3.2, 1], 'gold'); a.box('waist', [-.9, 11.5, -4.1], [1.8, 1.4, .6], 'belt')
    for g, p in around(8, 4.6, 11, .2, 3): a.lock('waist', p, 3.8, 3.4, 'coat', [-18, math.degrees(g) + 180, 0], t=.3 * (round(g * 1.3) % 2))
    a.box('boot_{s}', [-1.2, 4.6, -3.3], [6.2, 2, 6.6], 'boot', t=.9); a.box('boot_{s}', [-1.2, 0, -4.4], [6.2, 3, 7.4], 'boot'); a.horn('boot_{s}', arc((1.9, 1.6, -4), (0, .1, -1), (0, 1, .2), 4, 1.1), 2.6, 1, 'boot', t=.3); a.box('boot_{s}', [1, 4, -7], [1.8, 1.8, 1.8], 'gold'); return a
def gnome_hat():
    a = Icon(); a.poly([(4, 21), (18, 1), (28, 21), (16, 24)], tone(GNOME, 'hat'), bulge=6, contrast=4.4, grain=1); a.limb([(4, 20.6), (16, 23), (28, 20.6)], 3.4, tone(GNOME, 'hat'), t=1.2)
    for k in range(5): x = 8 + 4 * k; a.limb([(x, 22), (16 + (x - 16) * .7, 31 - abs(k - 2) * 2)], [5, 1.4], tone(GNOME, 'beard'), t=.3 * (k % 2))
    a.ball(22, 12, 3, 1.8, tone(GNOME, 'cap'), t=.4); return a.limb([(22, 13), (22, 16)], 1.5, tone(GNOME, 'white'))
FLOWER = dict(stem=M('0e2a14 1a4422 2c6634 448a4a 6cb068 a4d894', 'scale'), pale=M('5a7a3a 7e9e52 a6c272 cce09c f0f8cc', 'scale'), leaf=M('0e3012 1a5220 2a7a2e 46a040 78c85e b4ea92', 'leaf'), b0=M('1c2c7a 2c48b0 4c74dc 80a4f4 bcd4ff f0f6ff', 'leaf'), b1=M('5a1a6a 84309a b054c4 d488e0 f0bcf4 fff0ff', 'leaf'), b2=M('8a1a54 bc3878 e0649c f49cc0 ffcce0 fff2f8', 'leaf'), eye=M('a8480a f0a020 ffe066 fffcd8', 'glow'), tooth=M(IVORY, 'horn'), thorn=M('4a1a24 7c2c38 b04e54 e0907e', 'horn'), dark=M('0c0709 180e11 27181a'))
def hydra_suit():
    a = frame(FLOWER)
    for r in range(2):
        for i in range(11 - r): g = -2.4 + 4.8 * i / (10 - r); q = 4.9 - .5 * r; a.leaves('head', [q * 1.06 * S(g) - 1.7, 29 + q * .5 * C(g) * 1.3 + 1.4, -1.6 + 1.9 * r - 1.3], [3.4, 3.4, 2.8], f'b{(i + r) % 3}', [0, 0, math.degrees(-g)], t=.3 * (i % 2))
    a.box('head', [-4.7, 30.6, -4.8], [9.4, 2.4, 9.6], 'stem'); a.box('head', [-2.6, 30, -6.4], [5.2, 2.4, 2.4], 'stem', t=.5); [a.horn('head', [(1.7 * m, 30.2, -6), (1.7 * m, 28, -6)], .9, .3, 'tooth') for m in (1, -1)]; [a.box('head', [2.4 * m - .8, 31.8, -5.4], [1.6, 1.3, 1], 'eye') for m in (1, -1)]
    a.box('body', [-4.4, 18, -3.5], [8.8, 5.4, .9], 'stem', t=.3); [a.box('body', [-3.6 + .3 * k, 13.2 + 1.5 * k, -3.4], [7.2 - .6 * k, 1.3, .8], 'pale', t=.2 * (k % 2)) for k in range(4)]; a.leaves('body', [-1.9, 19, -4.7], [3.8, 3.8, 1.8], 'b0', t=.4)
    for i in range(4): a.horn('body', [(0, 14 + 2.6 * i, 2.6), (0, 15.6 + 2.6 * i, 5)], 1.6, .5, 'thorn')
    # Two more heads, one on each shoulder.
    for s, x, mt in (('arm_l', 6.6, 'b1'), ('arm_r', -6.6, 'b2')):
        d = 1 if x > 0 else -1; a.leaves(s, [x - 3.4, 22.2, -3.4], [6.8, 3, 6.8], 'leaf', [0, 0, -12 * d]); a.horn(s, [(x, 23.6, 1), (x + 1.4 * d, 27, 1.4), (x + 1.4 * d, 30, -1)], 3.2, 2.6, 'stem')
        for i in range(8): g = i * w / 8; a.leaves(s, [x + 1.4 * d + 2.7 * S(g) - 1.4, 30 + 2.7 * C(g) - 1.4, -1.6], [2.8, 2.8, 1.8], mt, [0, 0, math.degrees(-g)], t=.3 * (i % 2))
        a.box(s, [x + 1.4 * d - 1.7, 28.8, -5.6], [3.4, 2.4, 4.6], 'stem', t=.3); a.box(s, [x + 1.4 * d - 1.4, 27.9, -5.2], [2.8, .9, 4], 'pale', [8, 0, 0]); [a.box(s, [x + 1.4 * d + 1.5 * m - .4, 30.2, -4], [.8, 1, 1.2], 'eye') for m in (1, -1)]; [a.horn(s, [(x + 1.4 * d + m, 28.9, -5.2), (x + 1.4 * d + m, 27.6, -5.2)], .6, .2, 'tooth') for m in (1, -1)]
    a.box('arm_{s}', [2.9, 14.4, -3.1], [6.2, 2, 6.2], 'leaf', t=.4)
    a.box('waist', [-4.9, 11.6, -2.9], [9.8, 1.5, 5.8], 'pale')
    for g, p in around(10, 4.7, 11.8, .2, 3.1): a.lock('waist', p, 3.2, 5.4, ('leaf', 'b0', 'leaf', 'b1', 'leaf', 'b2')[round(g * 1.6) % 6], [-22, math.degrees(g) + 180, 0], t=.2)
    a.box('leg_{s}', [-.6, 6.2, -3.2], [5, 2.6, .9], 'stem', t=.4); a.leaves('boot_{s}', [-1.3, 4.8, -3.3], [6.4, 2.2, 6.6], 'leaf'); a.box('boot_{s}', [-1.1, 0, -4.2], [6, 2.6, 7.2], 'stem')
    for q in (-.2, 1.9, 4): a.horn('boot_{s}', [(q, 1.2, -4), (q, .5, -5.6)], 1.3, .5, 'thorn')
    return a
def hydra_hat():
    a = Icon()
    for i in range(9): g = math.radians(-112 + 28 * i); flower(a, 16 + 10.6 * S(g), 17 - 10.6 * C(g), 4.4, ('bloomb', 'bloomv', 'bloomp')[i % 3], 5)
    a.ball(16, 19, 8.6, 7.4, tone(FLOWER, 'stem'), contrast=4); a.ball(16, 23, 5.4, 3.6, tone(FLOWER, 'stem'), t=.7)
    for m in (-1, 1): a.ball(16 + 4 * m, 17, 2, 1.6, tone(FLOWER, 'eye'), t=.4); a.limb([(16 + 2.6 * m, 25), (16 + 2.6 * m, 29)], [1.7, .6], tone(FLOWER, 'tooth'))
    return a
SPHINX = dict(cloth=M('123a7a 1c58aa 3080d4 64acf0 b0dcff', 'fur'), gold=M(GOLD), sand=M('6a4a22 966c34 c0924c dcb46c f0d494 fff0c4', 'fur'), turq=M('0c5a5a 1c8a86 3cbcb0 84e4d4 d4fff4'), red=M('6c1620 a0262c cc4038 ee765a', 'fur'), eye=M('0c8a8a 20ccc4 80fcec e8ffff', 'glow'), linen=M('a8997a ccc0a0 e8dec4 fbf6e6', 'fur'), paper=M('8a744c b8a47c d8c8a0 f2e8cc fffdf0'), claw=M(IVORY, 'horn'), dark=M('0c0709 180e11 27181a'), wing=M('123a7a 1c58aa 3080d4 64acf0 b0dcff', 'leaf'), wing2=M('9a6a1c c89430 ecc050 ffe48c', 'leaf'))
def sphinx():
    a = frame(SPHINX); a.box('head', [-4.9, 30.4, -4.9], [9.8, 3, 9.8], 'cloth'); a.box('head', [-5.1, 29.6, -5.1], [10.2, 1.5, 10.2], 'gold')
    for m in (1, -1):
        for i in range(6): a.box('head', [5.1 * m - 1 + .25 * i * m, 27.6 - 2 * i, -3.6 + .1 * i], [2, 2.1, 7 - .5 * i], 'gold' if i % 2 else 'cloth', [0, 0, 5 * m])
        a.box('head', [3.4 * m - 1.3, 33, -2.6], [2.6, 3.4, 1.2], 'sand', [0, 0, -12 * m]); a.box('head', [3.5 * m - .7, 33.2, -2.9], [1.4, 2.2, .7], 'red', [0, 0, -12 * m])
    for i in range(6): a.box('head', [-4.6 + .2 * i, 27.6 - 2 * i, 3.8], [9.2 - .4 * i, 2.1, 1.3], 'gold' if i % 2 else 'cloth')
    a.horn('head', arc((0, 31, -5), (0, .9, -.7), (0, .8, .7), 4, 1.3), 1.2, 1.1, 'gold'); a.box('head', [-1.3, 34, -6.4], [2.6, 2.6, .9], 'turq'); a.round(a.bar, 'head', (0, 37.4, -6.3), (0, 37.4, -5.7), 2.6, 2.6, 'red', 0)
    for r, y, n in ((5.2, 23.2, 11), (4.6, 21.6, 9)):
        for i in range(n): g = -1.9 + 3.8 * i / (n - 1); a.box('body', [r * S(g) - .9, y, -1.4 - r * .56 * C(g) - .8], [1.8, 1.7, 1.2], ('gold', 'turq', 'red')[i % 3], [0, math.degrees(-g), 0], t=.3)
    a.box('body', [-4.3, 13, -3.3], [8.6, 7.6, .7], 'linen'); a.round(a.bar, 'body', (0, 19, -3.4), (0, 19, -4.6), 3.2, 3.2, 'gold', 0); a.round(a.bar, 'body', (0, 19, -4.2), (0, 19, -4.9), 1.8, 1.8, 'eye', 0)
    for m in (1, -1):
        for i in range(5): a.box('body', [(1 + 1.5 * i) * m - .9, 14 + 1.3 * i, 3.2 + .3 * i], [1.8, 9.4 - .5 * i, .6], 'wing' if i % 2 else 'wing2', [-10, 0, 16 * m], (0, 22, 3), t=.3)
    a.box('arm_{s}', [3.1, 21.8, -3.3], [6.6, 3.2, 6.6], 'cloth', [0, 0, -12]); a.box('arm_{s}', [3, 21.4, -3.5], [6.9, 1.2, 7], 'gold', [0, 0, -12])
    for y, mt in ((16.4, 'gold'), (15.4, 'turq'), (14, 'gold')): a.box('arm_{s}', [2.9, y, -3.1], [6.2, 1.2, 6.2], mt)
    a.box('waist', [-4.9, 11.6, -2.9], [9.8, 1.7, 5.8], 'gold'); a.box('waist', [-1.9, 4.6, -3.5], [3.8, 7.4, .8], 'cloth'); a.box('waist', [-1.9, 4.4, -3.7], [3.8, 1.1, 1], 'gold'); a.box('waist', [-.8, 6, -3.8], [1.6, 4.6, .7], 'gold')
    for x in (-4.2, 3.2): a.round(a.bar, 'waist', (x - 1, 10, -3.5), (x + 2, 10, -3.5), 1.7, 1.7, 'paper', 0); a.box('waist', [x - .8, 7, -3.7], [2.6, 3, .5], 'paper')
    for g, p in around(8, 4.7, 11.6, .39, 3): a.lock('waist', p, 3.8, 5, 'linen', [-12, math.degrees(g) + 180, 0], t=.2 * (round(g * 1.3) % 2))
    a.box('boot_{s}', [-1.1, 5, -3.1], [6, 1.4, 6.2], 'gold'); a.box('boot_{s}', [-1.1, 0, -4.2], [6, 2.6, 7.2], 'sand'); [a.horn('boot_{s}', [(q, 1.1, -4), (q, .5, -5.3)], 1, .4, 'claw') for q in (-.2, 1.9, 4)]; return a
def sphinx_hat():
    a = Icon(); a.poly([(4, 30), (5, 14), (10, 5), (22, 5), (27, 14), (28, 30), (21, 30), (21, 18), (11, 18), (11, 30)], tone(SPHINX, 'cloth'), bulge=5)
    for m in (-1, 1): [a.limb([(16 + m * 5.6, 19 + 4 * k), (16 + m * 11.4, 18 + 4 * k)], 1.9, tone(SPHINX, 'gold'), t=.3, edge=0) for k in range(3)]; a.poly([(16 + m * 6, 6), (16 + m * 9.4, 0), (16 + m * 10, 8)], tone(SPHINX, 'sand'), bulge=2)
    a.limb([(9, 15.6), (16, 14), (23, 15.6)], 3, tone(SPHINX, 'gold')); a.limb([(16, 14), (16, 6), (17, 3)], [2, 3.4, 1.4], tone(SPHINX, 'gold'), t=.4); a.ball(16, 9, 1.8, 2.2, tone(SPHINX, 'turq'), t=.5); return a.ball(16, 2.6, 1.8, 1.8, tone(SPHINX, 'red'), t=.5)
RIDER = dict(coat=M('120a1a 22142e 342046 4a3062 664884 8a6aa8', 'fur'), cape=M('0a0810 15101e 221a30 322646', 'fur'), lining=M('5a0e14 86181e b02c2c d44e44', 'fur'), ruff=M('8a8a94 b8b8c0 e0e0e6 ffffff'), fire=M('7a1a04 d84a0c ff9020 ffe070', 'glow'), gold=M(GOLD), steel=M('30343c 525a64 808a94 b4bec6 e4ecf0', 'horn'), lea=M('1e120a 38221a 583826 7c5238', 'bark'), pump=M('7a2c06 aa460c dc6a14 f88c28 ffb050 ffd488'), glow=M('d8780c ffb820 ffe870 fffcd8', 'glow'), stalk=M('1e3012 34501e 50762e 76a044', 'bark'), dark=M('0c0709 180e11 27181a'))
def rider():
    a = frame(RIDER)
    # His spare head, hollowed out for yours.
    for i in range(8): g = (i + .5) * w / 8; a.box('head', [4.3 * S(g) - 2, 24.4, 4.3 * C(g) - 2], [4, 8.4, 4], 'pump', t=.3 * (i % 2)); a.box('head', [3.2 * S(g) - 1.8, 32, 3.2 * C(g) - 1.8], [3.6, 1.6, 3.6], 'pump', t=.3 * (i % 2) + .3)
    a.box('head', [-3, 32, -3], [6, 1.4, 6], 'pump'); a.horn('head', [(0, 33, 0), (.4, 35.6, .2), (2, 37, .6)], 2, 1.1, 'stalk')
    for m in (1, -1): a.box('head', [2.2 * m - 1.2, 28.4, -7.1], [2.4, 1.4, 1], 'glow'); a.box('head', [2.4 * m - .7, 29.4, -7.1], [1.4, 1, 1], 'glow'); a.box('head', [2.3 * m - 1.6, 30.4, -7.2], [3.2, .8, 1], 'dark', [0, 0, 24 * -m])
    for i in range(7): q = i - 3; a.box('head', [q * 1.15 - .6, 25.2 + .17 * q * q, -7.1 + abs(q) * .1], [1.2, 1.3 if i % 2 else .7, 1], 'glow')
    for i in range(12): g = i * w / 12; a.box('body', [4.4 * S(g) - 1.2, 22.8, 3.2 * C(g) - 1], [2.4, 1.7, 2], 'ruff', [0, math.degrees(g), 0], t=.4 * (i % 2))
    for y in (20.4, 18, 15.6): [a.box('body', [1.9 * m - .6, y, -3.4], [1.2, 1.2, .8], 'gold') for m in (1, -1)]
    for i in range(6): x = -4.6 + 1.85 * i; a.box('body', [x - 1.1, 4 + (i * 5) % 3, 3.1], [2.3, 18.6, .6], 'cape', [-9, 0, 0], (0, 23, 3), t=.3 * (i % 2)); a.box('body', [x - 1, 5, 2.7], [2.1, 17.4, .5], 'lining', [-9, 0, 0], (0, 23, 3))
    a.box('arm_{s}', [3, 22.4, -3.4], [6.8, 2.8, 6.8], 'gold', [0, 0, -12]); [a.horn('arm_{s}', [(6.8 + .8 * q, 25, 1.8 * q), (8.8 + q, 28.4, 2.2 * q)], 1.4, .4, 'steel') for q in (-1, 0, 1)]; a.box('arm_{s}', [2.9, 14.2, -3.2], [6.2, 2.8, 6.4], 'lining'); a.box('arm_{s}', [2.8, 16.4, -3.3], [6.4, .8, 6.6], 'gold')
    a.box('waist', [-4.9, 11.5, -2.9], [9.8, 1.7, 5.8], 'lea'); a.box('waist', [-1.3, 11.1, -3.5], [2.6, 2.5, 1], 'gold')
    for g, p in around(7, 4.7, 11.6, .5, 3): a.lock('waist', p, 3.8, 6, 'coat', [-12, math.degrees(g) + 180, 0], t=.3 * (round(g * 1.1) % 2)) if abs(g - math.pi) > .5 else 0
    a.box('boot_{s}', [-1.2, 5, -3.3], [6.2, 2.6, 6.6], 'lea', t=.7); a.box('boot_{s}', [-1.1, 0, -4.2], [6, 2.8, 7.2], 'lea'); a.horn('boot_{s}', [(1.9, 2.4, 3), (1.9, 2.8, 5.4)], .9, .6, 'steel'); a.round(a.bar, 'boot_{s}', (1.5, 2.8, 5.8), (2.3, 2.8, 5.8), 2, 2, 'gold', 0)
    for i in range(5): g = -1.2 + .6 * i; a.horn('boot_{s}', [(1.9 + 3.2 * S(g), 1, 3.2 * C(g)), (1.9 + 4.2 * S(g), 3.4 + i % 2, 4.2 * C(g))], 1, .3, 'fire')
    return a
def rider_hat(): return face(Icon(), 16, 18.4, 13.4)
EXAM = dict(hide=M('2a1a10 4a2e1a 70462a 966440 bc885a dcb084', 'scale'), shell=M('141a22 232e3a 364656 506678 728ca0 a0b8c8'), spike=M(IVORY, 'horn'), horn=M('2a2018 4a3a2a 74604a a89074 dccab0', 'horn'), p0=M('5a1410 8a2018 ba3626 e05c40 ff9474'), p1=M('12405a 1c648a 3090ba 5cbce0 a0e4ff'), p2=M('5a420a 8a6814 bc9424 e4c04a fff09a'), p3=M('301a5a 4c2c8a 6e48ba 9a74e0 d0b4ff'), lava=M('a8300a f0701c ffb848 fff0b0', 'glow'), cap=M('08080c 14141c 242430 3a3a4c', 'fur'), gold=M(GOLD), eye=M('c8200c ff5a1c ffb050 fff0c0', 'glow'), pale=M('6a5230 92764a b89c68 dcc492 f6e8c4', 'scale'), claw=M('141214 2c282c 4c464a 7c7478', 'horn'))
def exam_suit():
    a = frame(EXAM); a.box('head', [-4.9, 29.2, -5], [9.8, 3.6, 10], 'hide'); a.box('head', [-3.4, 29, -7.4], [6.8, 2.6, 3], 'hide', t=.5); a.horn('head', [(0, 31, -7), (0, 33.6, -8.4)], 1.5, .4, 'horn')
    for m in (1, -1): a.box('head', [3 * m - .9, 31, -5.8], [1.8, 1.3, 1], 'eye', [0, 0, 12 * m]); a.horn('head', [(4.4 * m, 31.4, -1), (8 * m, 33.4, -1), (9.4 * m, 37, -3.4), (8.4 * m, 39.6, -6)], 2.6, .7, 'horn'); [a.horn('head', [(q * m, 29.2, -7.2), (q * m, 27.6, -7.3)], .9, .3, 'spike') for q in (1, 2.8)]; a.box('head', [4.3 * m - .7, 24.6, -3.4], [1.4, 5, 6.6], 'shell')
    a.box('head', [-3.4, 32.6, -3.4], [6.8, 2.4, 6.8], 'cap'); a.box('head', [-5.4, 35, -5.4], [10.8, .9, 10.8], 'cap', [0, 45, 5], (0, 35, 0), t=.9); a.bar('head', (0, 36.2, 0), (-5, 36.4, -4), .5, .5, 'gold'); a.bar('head', (-5, 36.4, -4), (-5.2, 32, -4.4), .5, .5, 'gold'); a.box('head', [-5.8, 30.4, -5], [1.2, 2, 1.2], 'gold')
    a.box('body', [-4, 15.6, -3.9], [8, 7.4, 1.4], 'p2'); a.box('body', [-3, 16.6, -4.3], [6, 5.4, 1], 'p2', t=.8); a.round(a.bar, 'body', (0, 19.4, -4), (0, 19.4, -4.9), 2.6, 2.6, 'lava', 0); a.box('body', [-3.8, 13, -3.3], [7.6, 2.4, .8], 'pale')
    for i in range(4):
        y = 14.4 + 2.5 * i; a.box('body', [-4.4, y - 1, 2.6], [8.8, 2.6, 1.6], 'shell', [14, 0, 0], t=.3 * (i % 2)); [a.horn('body', [(q * 2.9, y, 4), (q * 3.4, y + 2, 6.6)], 1.7, .4, 'spike') for q in (-1, 0, 1)]
    for s, d, mt in (('arm_l', 1, 'p0'), ('arm_r', -1, 'p1')): x = 6.8 * d; a.box(s, [x - 3.7, 22.2, -3.8], [7.4, 3.2, 7.6], mt, [0, 0, -14 * d]); a.box(s, [x - 2.7, 24.6, -2.8], [5.4, 1.2, 5.6], mt, [0, 0, -14 * d], t=.8); a.box(s, [x - 1.2 + .4 * d, 25.2, -1.2], [2.4, 1.2, 2.4], 'lava', [0, 0, -14 * d]); [a.horn(s, [(x + 3.2 * d, 23.6, q * 2.4), (x + 5.6 * d, 26, q * 3)], 1.5, .4, 'spike') for q in (-1, 1)]
    a.box('arm_{s}', [2.8, 13.8, -3.2], [6.4, 3.2, 6.4], 'shell'); a.horn('arm_{s}', [(8.8, 15.4, 0), (11, 17, 1)], 1.6, .4, 'spike')
    a.box('waist', [-4.9, 11.6, -2.9], [9.8, 1.7, 5.8], 'shell'); a.box('waist', [-1.9, 9.6, -3.7], [3.8, 3.8, 1.1], 'p3'); a.box('waist', [-.8, 10.7, -4.1], [1.6, 1.6, .8], 'lava')
    for g, p in around(9, 4.7, 11.6, .35, 3.1): a.lock('waist', p, 3.6, 5, 'hide' if round(g * 1.43) % 2 else 'shell', [-18, math.degrees(g) + 180, 0])
    a.box('leg_{s}', [-.8, 5.8, -3.5], [5.4, 3.2, 1.3], 'shell', t=.3); a.horn('leg_{s}', [(1.9, 7.6, -3.4), (1.9, 8.8, -5.4)], 1.5, .4, 'spike'); a.box('boot_{s}', [-1.3, 4.4, -3.3], [6.4, 2, 6.6], 'shell'); a.box('boot_{s}', [-1.3, 0, -4.4], [6.4, 3, 7.6], 'hide')
    for q in (-.3, 1.9, 4.1): a.horn('boot_{s}', [(q, 1.4, -4.2), (q, .5, -6.2)], 1.6, .5, 'claw')
    return a
def exam_hat():
    a = Icon()
    for m in (-1, 1): a.limb([(16 + m * 7, 19), (16 + m * 12, 16), (16 + m * 14, 9), (16 + m * 12, 4)], [5, 4.4, 3, .9], tone(EXAM, 'horn'), contrast=4.4)
    a.poly([(7, 29), (7, 18), (11, 13), (21, 13), (25, 18), (25, 29), (20, 29), (19, 24), (13, 24), (12, 29)], tone(EXAM, 'hide'), bulge=5, grain=1.2, contrast=4); a.ball(16, 21, 5.4, 3.4, tone(EXAM, 'hide'), t=.7)
    for m in (-1, 1): a.ball(16 + m * 5, 18, 2, 1.5, tone(EXAM, 'eye'), t=.5); a.limb([(16 + m * 2.6, 23), (16 + m * 2.6, 27)], [1.9, .6], tone(EXAM, 'spike'))
    a.poly([(5, 10), (16, 5), (27, 10), (16, 15)], tone(EXAM, 'cap'), bulge=2, t=1); a.limb([(16, 10), (23, 11.6), (23.4, 18)], 1.2, tone(EXAM, 'gold'), t=.5); return a.ball(23.4, 18.6, 1.5, 2, tone(EXAM, 'gold'), t=.5)

def add(G):
    G.boss('gnorman', 'Gnorman, the Lawn Ornament', L.gnorman, {
        'no_place_like_gnome': ('No Place Like Gnome', spot(), 'hand'), 'gnome_ceramic': ('Gnome Ceramic', ceramic(), ''), 'pointy_felt': ('Pointy Felt', felt(), ''), 'second_smallest_hat': ("Gnorman's Hat's Hat", tinyhat(), 'trophy'), 'catch_of_the_day': ('Catch of the Day', catch(), 'swords'), 'gnome_grown_salad': ('Gnome-Grown Salad', salad(), '')},
        [('no_place_like_gnome', 1, 1), ('second_smallest_hat', 1, 1), ('gnome_ceramic', 5, 9), ('pointy_felt', 3, 6), ('minecraft:emerald', 12, 22), ('minecraft:diamond', 4, 9), ('minecraft:flower_pot', 2, 4), ('minecraft:golden_carrot', 4, 9), ('catch_of_the_day', 1, 1, .15)],
        [shaped('catch_of_the_day', [' CC', ' SH', 'F  '], C='gnome_ceramic', S='minecraft:diamond_sword', H='second_smallest_hat', F='minecraft:fishing_rod'), shapeless('gnome_grown_salad', 'minecraft:bowl', 'pointy_felt', 'minecraft:carrot', 'minecraft:beetroot', count=3)], {'garden_gnome': ('Garden Gnome', L.garden_gnome)}, {'gnorman': ['gnome_ceramic']})
    G.boss('hydrangea', 'Hydrangea, the Cutting Garden', L.hydrangea, {
        'heads_up': ('Heads Up', heads(), 'hand'), 'hydra_vine': ('Hydra Vine', vine(), ''), 'two_for_one_bud': ('Two-for-One Bud', bud(), ''), 'pressed_hydrangea': ('Pressed Hydrangea', pressed(), 'trophy'), 'off_with_their_heads': ('Off with Their Heads', clippers(), 'axes'), 'hydration': ('Hydra-tion', hydrate(), '')},
        [('heads_up', 1, 1), ('pressed_hydrangea', 1, 1), ('hydra_vine', 5, 9), ('two_for_one_bud', 3, 6), ('minecraft:emerald', 12, 22), ('minecraft:diamond', 4, 9), ('minecraft:bone_meal', 12, 24), ('minecraft:golden_apple', 1, 3), ('off_with_their_heads', 1, 1, .15)],
        [shaped('off_with_their_heads', ['VPV', 'VA ', ' B '], V='hydra_vine', P='pressed_hydrangea', A='minecraft:diamond_axe', B='two_for_one_bud'), shapeless('hydration', 'minecraft:glass_bottle', 'two_for_one_bud', 'minecraft:sugar', 'minecraft:glistering_melon_slice', count=3)], repairs={'hydrangea': ['hydra_vine']})
    G.boss('ninetales', "Cat o' Nine Tales, the Sphinx", L.ninetales, {
        'curiosity': ('Curiosity', curiosity(), 'hand'), 'sphinx_plush': ('Sphinx Plush', plush(), ''), 'ancient_tale': ('Ancient Tale', tale(), ''), 'the_right_answer': ('The Right Answer', answer(), 'trophy'), 'catastrophe': ('Catastrophe', cata(), 'swords'), 'fig_of_speech': ('Fig of Speech', fig(), '')},
        [('curiosity', 1, 1), ('the_right_answer', 1, 1), ('sphinx_plush', 5, 9), ('ancient_tale', 4, 9), ('minecraft:emerald', 12, 24), ('minecraft:diamond', 5, 10), ('minecraft:gold_ingot', 12, 24), ('minecraft:lapis_lazuli', 12, 24), ('catastrophe', 1, 1, .15)],
        [shaped('catastrophe', ['PPP', 'TST', ' A '], P='sphinx_plush', T='ancient_tale', S='minecraft:diamond_sword', A='the_right_answer'), shapeless('fig_of_speech', 'minecraft:bowl', 'ancient_tale', 'minecraft:sweet_berries', 'minecraft:honey_bottle', count=3)], {'riddle_tablet': ('Riddle Stone', L.tablet)}, {'ninetales': ['sphinx_plush']})
    G.boss('horace', 'Headless Horace, the Night Rider', L.horace, {
        'heads_will_roll': ('Heads Will Roll', roll(), 'hand'), 'night_mane': ('Night Mare Mane', nmane(), ''), 'unlucky_horseshoe': ('Unlucky Horseshoe', horseshoe(), ''), 'head_of_the_household': ('Head of the Household', spare(), 'trophy'), 'neckromancer': ('Neckromancer', neck(), 'swords'), 'pumpkin_spice': ('Pumpkin Spice', spice(), '')},
        [('heads_will_roll', 1, 1), ('head_of_the_household', 1, 1), ('night_mane', 5, 9), ('unlucky_horseshoe', 3, 6), ('minecraft:emerald', 14, 26), ('minecraft:diamond', 5, 11), ('minecraft:netherite_scrap', 1, 2), ('minecraft:golden_apple', 2, 4), ('neckromancer', 1, 1, .15)],
        [shaped('neckromancer', [' MM', ' SM', 'HU '], M='night_mane', S='minecraft:diamond_sword', H='head_of_the_household', U='unlucky_horseshoe'), shapeless('pumpkin_spice', 'minecraft:glass_bottle', 'night_mane', 'minecraft:pumpkin', 'minecraft:sugar', count=3)], {'horace_head': ("Horace's Head", L.horace_head)}, {'horace': ['night_mane']})
    G.boss('terry', 'Terry Rasque, the Final Exam', L.terry, {
        'top_marks': ('Top Marks', marks(), 'hand'), 'tarrasque_plate': ('Tarrasque Plate', tplate(), ''), 'ungraded_paper': ('Ungraded Paper', paper(), ''), 'graduation_cap': ('Graduation Cap', gcap(), 'trophy'), 'the_final_exam': ('The Final Exam', exam(), 'axes'), 'brain_food': ('Brain Food', brain(), '')},
        [('top_marks', 1, 1), ('graduation_cap', 1, 1), ('tarrasque_plate', 6, 10), ('ungraded_paper', 5, 10), ('minecraft:emerald', 18, 32), ('minecraft:diamond', 8, 14), ('minecraft:netherite_scrap', 2, 4), ('minecraft:enchanted_golden_apple', 1, 1), ('the_final_exam', 1, 1, .2)],
        [shaped('the_final_exam', ['PCP', 'PAP', ' U '], P='tarrasque_plate', C='graduation_cap', A='minecraft:diamond_axe', U='ungraded_paper'), shapeless('brain_food', 'minecraft:bowl', 'ungraded_paper', 'minecraft:cooked_beef', 'minecraft:golden_carrot', count=3)], repairs={'terry': ['tarrasque_plate']})
    def four(mats, hat, main, trim, glove=None, c=None, l=None, b=None, leg=None, shoe=None):
        t = lambda k: tone(mats, k) if k else None
        return [hat(), coat(t(main), t(trim), t(glove), c), trousers(t(leg or main), t(trim), l), shoes(t(shoe or leg or main), t(trim), b)]
    def skin(chest, sleeve, leg, shoe, belt=None, glove=None, head=None): return dict(head=head, chest=chest, sleeve=sleeve, leg=leg, shoe=shoe, belt=belt or leg, glove=glove or sleeve)
    G.armour('gnorman', ('Gnome Hat and Beard', 'Gnome Coat', 'Gnome Breeches', 'Gnome Boots'), gnome, skin('coat', 'coat', 'pants', 'boot', 'belt', 'beard'), four(GNOME, gnome_hat, 'coat', 'gold', 'beard', studs(GNOME, 'gold', ((16, 13), (16, 18), (16, 23)), 1.6), studs(GNOME, 'gold', ((16, 7),), 2.4), studs(GNOME, 'gold', ((4, 23), (20, 20)), 1.8), 'pants', 'boot'), 'gnome_ceramic', 'pointy_felt', 'minecraft:diamond')
    G.armour('hydrangea', ('Head of Hydrangeas', 'Three-Headed Bodice', 'Petal Skirt', 'Vine Boots'), hydra_suit, skin('stem', 'stem', 'stem', 'stem', 'pale', 'leaf'), four(FLOWER, hydra_hat, 'stem', 'pale', 'leaf', studs(FLOWER, 'b0', ((9, 7), (16, 15), (23, 7)), 3), rags(FLOWER, 'b1'), studs(FLOWER, 'b2', ((7, 9), (20, 6)), 2.4)), 'hydra_vine', 'two_for_one_bud', 'minecraft:diamond')
    G.armour('ninetales', ('Nine-Tale Nemes', 'Collar of Questions', 'Kilt of Chapters', 'Sphinx Paws'), sphinx, skin('linen', 'linen', 'linen', 'sand', 'gold', 'gold'), four(SPHINX, sphinx_hat, 'linen', 'gold', 'cloth', ruff(SPHINX, 'turq'), rags(SPHINX, 'cloth'), studs(SPHINX, 'claw', ((12, 26), (15, 26), (25, 23), (28, 23)), 1.3), 'linen', 'sand'), 'sphinx_plush', 'ancient_tale', 'minecraft:diamond')
    G.armour('horace', ('Somebody Else\'s Head', 'Night Rider Coat', 'Riding Tails', 'Spurred Boots'), rider, skin('coat', 'coat', 'coat', 'lea', 'lea', 'lining'), four(RIDER, rider_hat, 'coat', 'gold', 'lining', ruff(RIDER, 'ruff'), rags(RIDER, 'lining'), studs(RIDER, 'fire', ((7, 9), (20, 6)), 2.2), 'coat', 'lea'), 'night_mane', 'unlucky_horseshoe', 'minecraft:diamond')
    G.armour('terry', ('Cap and Horns', 'Examined Carapace', 'Graded Tassets', 'Tarrasque Feet'), exam_suit, skin('hide', 'hide', 'hide', 'hide', 'shell', 'shell'), four(EXAM, exam_hat, 'hide', 'shell', 'shell', studs(EXAM, 'p2', ((16, 15),), 4), studs(EXAM, 'p3', ((16, 8),), 2.6), studs(EXAM, 'claw', ((12, 26), (15, 26), (25, 23), (28, 23)), 1.3)), 'tarrasque_plate', 'ungraded_paper', 'minecraft:netherite_scrap')
