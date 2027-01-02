"""What bosses 16 to 20 of the land leave behind: icons, loot, recipes and armour. Called by bosses_land.py; models: land_fourth.py."""
import math
from sculpt import arc, ramp
from boss_kit import Icon, shaped, shapeless
from boss_armour import frame, coat, trousers, shoes
from armour_land import GOLD, IVORY, MOSS, M, ROPE, WOOD, around, rags, ruff, studs, tone
from land_third_items import C, S, T as OLD, ring, w
import land_fourth as L
T = {**OLD, **{k: ramp(v) for k, v in dict(
    scale='12261c 1e3e2a 30603c 4a8450 72a868 a4cc8c d4f0b8', basil='0e3012 1a5220 2a7a2e 46a040 78c85e b4ea92 e4ffc8', amber='6a2406 a8480a e8820e ffb82a ffe272 fffcd0', denim='18243c 263a5e 385684 5076a8 7c9ec8 acc6e2 dcecfa', dirt='2a1a10 442c1a 644428 88603c ae8458 d0ac80', grass='1c3a10 30581c 4a7e2a 6aa23e 94c462 c2e494', roof='5a1a14 8a2c20 b8482e dc7048 f4a07c',
    night='0c0814 181024 2a1e40 402e60 604c88 8c78bc c0b0e8', mist='5a4a9a 8a78cc bcaef0 ece6ff ffffff', teal='0c5a5a 0c8a7a 1cc4a8 62f4d4 c8fff0 ffffff', milk='a8a4b8 ccc8d8 e8e6f0 fafaff ffffff', bark='1e130c 342216 4e3624 6c4e34 8c6a48 ae8c64 d0b48c', autumn='5c1c0a 8e3010 c04e14 e07c20 f4ac3c ffdc78 fff4c0', root='2a1408 4a2410 744018 a06428 c88e44 f0c470', paper='8a744c b8a47c d8c8a0 f2e8cc fffdf0',
    mane='3a1408 64240c 963c12 c25c1e e48838 f8b468', lion='5a2e10 84481a b46c2a d4923e eab860 f8dc94', wool='6a6460 938c86 b9b2aa d8d2c8 f0ece2 fffdf6', drake='3a0c14 64141e 92202a c03a34 e06848 f4a070', frost='1c5a8c 3a90c4 74c4ec b8ecff f0ffff', venom='1c4a10 348018 5cb82c 98e854 d4ffa0').items()}}

# ---- Basil
def stare():
    a = Icon(); a.poly([(2, 16), (8, 8), (16, 5), (24, 8), (30, 16), (24, 24), (16, 27), (8, 24)], T['stone'], bulge=5, contrast=4, grain=1.4); a.poly([(5, 16), (10, 10.6), (16, 9), (22, 10.6), (27, 16), (22, 21.4), (16, 23), (10, 21.4)], T['amber'], bulge=5, t=.5); a.poly([(16, 9), (18.4, 16), (16, 23), (13.6, 16)], T['black'], bulge=2, t=-1)
    a.limb([(3, 13), (9, 6), (16, 3.4), (23, 6), (29, 13)], [2, 3.6, 2], T['scale'], t=.2); a.dots([(11, 13), (12, 12), (12, 13), (20, 19)], T['amber'], 5); return a.limb([(25, 24), (28, 28)], [1.6, .8], T['stone'], t=-.6)
def bscale():
    a = Icon()
    for x, y, r, t in ((9, 10, -14, 0), (22, 11, 16, .2), (15.6, 20, 0, .5)):
        c, s = C(math.radians(r)), S(math.radians(r)); p = [(-7, -7), (0, -9), (7, -7), (6.6, 2), (0, 10), (-6.6, 2)]; q = [(x + u * c - v * s, y + u * s + v * c) for u, v in p]; a.poly(q, T['scale'], bulge=4, t=t, contrast=4.4); a.limb([q[1], q[4]], 1, T['scale'], t=t + 1.4, edge=0); a.limb([q[0], q[1], q[2]], 2, T['stone'], t=.4)
    return a
def leaf():
    a = Icon(); a.limb([(5, 30), (12, 21), (16, 12)], [2, 1.6], T['basil'], t=-.6)
    for x, y, rx, ry, r, t in ((8, 17, 6.6, 4.6, 30, -.3), (22, 21, 7, 4.8, -32, .1), (19, 9, 10, 6.6, -42, .5)):
        a.ball(x, y, rx, ry, T['basil'], turn=r, t=t, contrast=4.4); g = math.radians(r); a.limb([(x - rx * .8 * C(g), y - rx * .8 * S(g)), (x + rx * .8 * C(g), y + rx * .8 * S(g))], .9, T['basil'], t=-1.8, edge=0)
        for k in (-.3, .2): a.limb([(x + k * rx * C(g), y + k * rx * S(g)), (x + (k + .3) * rx * C(g) + ry * .6 * S(g), y + (k + .3) * rx * S(g) - ry * .6 * C(g))], .8, T['basil'], t=-1.2, edge=0)
    return a.dots([(16, 7), (17, 6), (6, 15)], T['white'], 4)
def eyelid():
    a = Icon(); a.ball(16, 17, 12.6, 12, T['amber'], contrast=4, t=.3); a.poly([(16, 6), (19, 17), (16, 28), (13, 17)], T['black'], bulge=2.4, t=-1); a.poly([(3, 15), (5, 7), (11, 2.6), (21, 2.6), (27, 7), (29, 15), (22, 11), (16, 10), (10, 11)], T['scale'], bulge=4, t=.2)
    for k in range(4): a.limb([(7 + 6 * k, 6 - 2 * (k in (1, 2))), (5.6 + 6.8 * k, 1.6 - 1.4 * (k in (1, 2)))], [3, 1], T['stone'], t=.5)
    a.limb([(7, 18), (9.6, 23.4)], 1.5, T['white'], edge=0, t=.6); return a.dots([(21, 14), (22, 15)], T['white'], 4)
def pesto():
    a = Icon(); a.limb([(3, 29.6), (9, 23.6)], 4, T['wood'], grain=1.4); a.poly([(9, 25), (7, 21), (13, 11), (21, 4), (30, 1.6), (28.6, 11), (22, 19), (13, 26)], T['stone'], bulge=5, contrast=5, t=.5); a.poly([(13, 23.4), (11.6, 19), (17, 12), (24, 6.6), (28, 5), (26.6, 11), (20, 18)], T['basil'], bulge=3, t=.2); a.limb([(11, 23), (20, 13), (29, 3)], 1, T['basil'], t=2, edge=0)
    for k in range(3): a.limb([(15 + k * 4, 19 - k * 4.4), (17.4 + k * 3.8, 19.4 - k * 4)], 1, T['basil'], t=1.4, edge=0)
    a.limb([(6, 19.6), (13.4, 27)], 3.4, T['amber']); return a.ball(9.6, 23.2, 2.4, 2.4, T['gem'])
def pasta():
    a = Icon(); a.ball(16, 22, 14.4, 7.6, T['white'], t=-.4); a.ball(16, 19.6, 11.6, 5.4, T['basil'], t=-1)
    for g, x, y in ring(11, 6.6, 16, 17): a.limb([(16 + 9.6 * S(g), 18 - 3.6 * C(g)), (16 + 4 * S(g + 1), 14.6 - 3 * C(g + 1)), (16 + 5 * S(g + 2.2), 17 - 4 * C(g + 2.2))], 1.9, T['honey'], t=.9)
    a.ball(16, 12, 6, 3.4, T['basil'], t=.6, grain=1.6); a.ball(13, 8.6, 4.4, 2.6, T['basil'], turn=-30, t=1); a.ball(19.4, 8.4, 4.4, 2.6, T['basil'], turn=32, t=.6)
    for x, y in ((9, 15), (23, 14), (20, 19)): a.ball(x, y, 2, 2, T['red'], t=.8)
    return a

# ---- Hill Billy
def foot():
    a = Icon(); a.poly([(9, 1), (20, 1), (21, 11), (27, 15), (30, 20), (29, 25), (6, 25), (7, 14)], T['denim'], bulge=6, contrast=4); a.poly([(6.6, 13), (20.6, 11), (27, 15), (30, 20), (29, 25), (6, 25)], T['dirt'], bulge=5, t=.4, grain=1); a.limb([(7.6, 11.4), (20.6, 10)], 3, T['denim'], t=1.2)
    for x in (22, 25, 28): a.ball(x, 23, 1.8, 2.2, T['skin'], t=.6)
    for x0, x1, y in ((4, 1, 29), (11, 9, 30), (20, 22, 30), (28, 31, 29)): a.limb([(x0, 26.4), (x1, y)], [2.6, 1], T['stone'], t=.5)
    return a.limb([(3, 26.6), (30, 26.6)], 1.6, T['grass'], t=.6)
def gdenim():
    a = Icon(); a.poly([(3, 7), (17, 3), (29, 7), (28, 24), (16, 29), (4, 25)], T['denim'], bulge=5, grain=1.4, contrast=3.6); a.poly([(3, 7), (17, 3), (29, 7), (16, 12)], T['denim'], bulge=3, t=1, grain=1)
    for p in (((5, 11), (15.6, 15.4), (27, 11)), ((6, 22.6), (16, 26.4), (26, 22))): a.limb(p, .9, T['orange'], t=.6, edge=0)
    a.poly([(17, 15), (25, 12.6), (25, 20), (17, 23)], T['red'], bulge=2, grain=1)
    for x, y in ((16.6, 15), (20.6, 13.6), (25, 12.4), (25, 19.6), (17, 22.6)): a.ball(x, y, 1, 1, T['straw'], t=1, edge=0)
    return a.ball(7, 15, 2, 2, T['gold'], t=.6)
def sod():
    a = Icon(); a.poly([(3, 14), (29, 14), (26, 23), (20, 27), (15, 30), (10, 26), (6, 23)], T['dirt'], bulge=5, grain=2, contrast=4); a.ball(16, 12.6, 14, 6, T['grass'], grain=1.6, t=.2, contrast=4)
    for x, l in ((4, 7), (9, 5), (14, 8), (20, 5), (25, 8)): a.limb([(x, 14), (x + .6, 14 + l)], [3.4, 1], T['grass'], t=.1)
    for x, h in ((7, 7), (12, 8), (23, 8)): a.limb([(x, 11), (x + 1.4, 11 - h)], [2, .8], T['grass'], t=.8)
    a.limb([(18, 10), (18.6, 4)], 1.1, T['leaf']); [a.ball(18.6 + 2 * S(g), 3.6 - 2 * C(g), 1.5, 1.5, T['pink'], t=.6) for g, _, _ in ring(5, 1)]; a.ball(18.6, 3.6, 1, 1, T['gold'], t=1, edge=0); return a.ball(12, 21, 1.8, 1.6, T['stone'], t=.4)
def house():
    a = Icon(); a.poly([(6, 15), (26, 15), (25.4, 28), (6.6, 28)], T['milk'], bulge=3, t=-.4, grain=.8); a.limb([(22.6, 11), (22.6, 2.6)], 4, T['stone']); a.poly([(2, 16.4), (16, 4), (30, 16.4), (27, 18.6), (16, 9.6), (5, 18.6)], T['roof'], bulge=3, t=.3); a.poly([(6, 16), (16, 7.6), (26, 16)], T['roof'], bulge=3, t=-.3, grain=1.6)
    a.poly([(9, 19), (14, 19), (14, 28), (9, 28)], T['wood'], bulge=2, t=.4); a.poly([(18, 19), (23.4, 19), (23.4, 24), (18, 24)], T['lamp'], bulge=2, t=.8); a.limb([(20.7, 19), (20.7, 24)], 1, T['wood'], edge=0); a.limb([(18, 21.5), (23.4, 21.5)], 1, T['wood'], edge=0); a.ball(16, 29, 14, 2.6, T['grass'], grain=1); return a.ball(22.6, 1.8, 2.6, 1.8, T['white'])
def clubhouse():
    a = Icon(); a.limb([(3, 30), (14, 18)], [3.4, 5], T['wood'], grain=1.6); a.limb([(13, 19), (25, 7)], [8, 14], T['wood'], grain=2, contrast=4.4)
    for p, q in (((12, 12), (8, 8)), ((21, 22), (25, 26)), ((29, 13), (32, 16))): a.limb([p, q], [3.6, 1], T['wood'], t=.6)
    a.poly([(17, 8), (25, 8), (25, 16), (17, 16)], T['milk'], bulge=2); a.poly([(14.6, 9.4), (21, 2), (27.6, 9.4)], T['roof'], bulge=3, t=.3); a.poly([(19, 11.4), (22.6, 11.4), (22.6, 16), (19, 16)], T['lamp'], bulge=1.6, t=.6); a.limb([(12, 17), (17, 17.6), (27, 17)], 2.6, T['grass']); return a.limb([(4.6, 28), (7.6, 25)], 4.6, T['denim'], t=.4)
def beans():
    a = Icon(); a.ball(16, 23, 13.6, 7.6, T['wood'], grain=1, t=.2); a.ball(16, 19, 12, 5, T['red'], t=-.8)
    for k, (x, y) in enumerate(((7, 18), (12, 20), (17, 18.6), (22, 20), (25.6, 17.6), (10, 14.6), (15, 14), (20, 14.4), (13, 10.4), (18, 10.4), (15.6, 6.6))): a.ball(x, y, 3.2, 2.3, T['roof'] if k % 3 else T['basil'], turn=k * 37, t=.5, contrast=4)
    return a.limb([(25, 12), (30, 3)], [2, 3.4], T['iron'], t=.5)

# ---- Miss Placed
def bag():
    a = Icon(); a.poly([(5, 14), (27, 14), (29, 24), (25, 30), (7, 30), (3, 24)], T['lion'], bulge=6, grain=1.6, t=-.4); a.ball(16, 14, 11.6, 3.6, T['black'], t=-.6)
    for m in (-1, 1): a.poly([(16 + m * 3, 6), (16 + m * 7.6, .6), (16 + m * 8.4, 8)], T['night'], bulge=2.4, t=.3); a.poly([(16 + m * 5, 5), (16 + m * 7, 2.4), (16 + m * 7.4, 7)], T['mist'], bulge=1, t=-.6, edge=0)
    a.ball(16, 10, 8.4, 6, T['night'], contrast=4)
    for m in (-1, 1): a.ball(16 + m * 3.6, 9.6, 2.3, 2.1, T['teal'], t=.6); a.limb([(16 + m * 3.6, 8), (16 + m * 3.6, 11.4)], .9, T['black'], t=-1, edge=0); a.ball(16 + m * 6, 16, 2.8, 2.4, T['mist'], t=-.2)
    a.limb([(4, 17.6), (16, 20), (28, 17.6)], 1.7, T['straw'], t=.3); return a.ball(16, 12.6, 1, .8, T['pink'], t=.8, edge=0)
def sfur():
    a = Icon()
    for k in range(9): x = 4 + 3 * k; a.limb([(x, 10 + k % 2 * 2), (x + 1, 20), (x - 2 + k % 3 * 2, 30 - k % 2 * 3)], [5.6, 4, .8], T['night'], t=.3 * (k % 3), contrast=4.4)
    a.ball(16, 9, 13, 5.6, T['night'], grain=2, t=.4)
    for x, y in ((5, 25), (12, 28), (20, 26), (27, 27)): a.limb([(x, y), (x + .6, y + 3)], [2, .8], T['mist'])
    return a.limb([(7, 7), (14, 5), (22, 6)], 1.4, T['mist'], t=-.8, edge=0)
def key():
    a = Icon(); a.ball(9.6, 9.6, 8, 8, T['gold'], contrast=4); a.ball(9.6, 9.6, 3.8, 3.8, T['black'], t=-1); a.limb([(14, 14), (28, 28)], 3.6, T['gold']); a.limb([(22, 22), (26.4, 17.6)], 3, T['gold'], t=.2); a.limb([(26, 26), (30, 22)], 3, T['gold'], t=.2)
    a.limb([(6, 9), (3, 17), (5, 25)], [1, 1, 1], T['red'], t=.6); a.poly([(2, 23), (9, 22), (10.4, 30), (3.4, 31)], T['paper'], bulge=2, t=.3); a.limb([(4.6, 26), (8, 25.6)], 1, T['black'], edge=0); return a.ball(12, 4.6, 1.6, 1.6, T['gem'], t=.5)
def collar():
    a = Icon(); a.ball(16, 11, 13.6, 9, T['red'], contrast=4.4); a.ball(16, 9.6, 9.6, 5.4, T['black'], t=-1); a.limb([(3, 13), (9, 19), (16, 20.4), (23, 19), (29, 13)], 1, T['red'], t=2, edge=0)
    for x, y in ((6, 15.6), (11, 18.4), (21, 18.4), (26, 15.6)): a.ball(x, y, 1.5, 1.5, T['gold'], t=.8)
    a.ball(16, 20.6, 2, 2, T['gold']); a.poly([(9, 22.4), (23, 22.4), (24, 31), (8, 31)], T['paper'], bulge=2.6, t=.3)
    for y, l in ((25, 10), (27.6, 7)): a.limb([(11, y), (11 + l, y)], 1.2, T['black'], edge=0)
    return a
def claw():
    a = Icon(); a.limb([(3, 30), (11, 21)], 4, T['night']); a.ball(15, 17.6, 7, 6, T['night'], turn=-45, contrast=4, grain=1)
    for p, q, r in (((10, 14), (11, 6), (17, 1)), ((14, 12.6), (18, 5), (25, 2)), ((18, 14), (24, 8), (31, 7)), ((20, 18), (26, 15), (31, 17))): a.limb([p, q, r], [4.4, 3.2, .8], T['ivory'], contrast=4.4); a.limb([p, q], [1, .8], T['teal'], edge=0, t=.6)
    a.ball(16.6, 18.4, 3.2, 2.6, T['mist'], turn=-45, t=-.4); return a.limb([(5, 24.4), (9.6, 28.6)], 2.6, T['gold'])
def saucer():
    a = Icon(); a.ball(16, 22, 14.6, 7.6, T['teal'], t=-1.6, contrast=4); a.ball(16, 20.4, 12.4, 5.6, T['milk'], t=-.4); a.ball(16, 20.6, 10.4, 4.2, T['mist'], t=1.4); a.ball(16, 21, 6, 2.2, T['milk'], t=1, edge=0); a.ball(18.6, 20, 1.6, 1, T['lamp'], t=1, edge=0)
    for x, y, r in ((8, 9, 2), (16, 5, 2.8), (24, 10, 1.7)): a.poly([(x, y - r * 1.7), (x + r * .5, y - r * .5), (x + r * 1.7, y), (x + r * .5, y + r * .5), (x, y + r * 1.7), (x - r * .5, y + r * .5), (x - r * 1.7, y), (x - r * .5, y - r * .5)], T['mist'], bulge=1.6, t=.6)
    return a

# ---- Barkimedes
def eureka():
    a = Icon()
    for g, x, y in ring(8, 12, 16, 12): 
        if abs(g - math.pi) > .5: a.limb([(16 + 11 * S(g), 12 - 11 * C(g)), (16 + 14.6 * S(g), 12 - 14.6 * C(g))], [2.4, 1], T['lamp'], t=.8)
    a.ball(16, 12, 9, 9, T['lamp'], contrast=4, t=.6); a.limb([(13, 20), (11.6, 11), (14.4, 13), (16, 9.6), (17.6, 13), (20.4, 11), (19, 20)], 1.2, T['amber'], t=-.8, edge=0); a.poly([(11, 19.6), (21, 19.6), (20, 27), (12, 27)], T['bark'], bulge=3, grain=1.4, t=.6); a.limb([(11.6, 23), (20.4, 22)], 1, T['bark'], t=-1.6, edge=0); a.limb([(14, 27), (16, 30.4)], [3, 1], T['bark']); a.ball(23, 23, 4, 2.2, T['autumn'], turn=30, t=.6); return a.limb([(10.6, 9), (12.6, 6)], 1.5, T['white'], edge=0, t=.6)
def heartwood():
    a = Icon(); a.poly([(16, 29), (4, 18), (3, 9), (9, 4), (16, 9), (23, 4), (29, 9), (28, 18)], T['bark'], bulge=5, grain=1.8, contrast=4); a.poly([(16, 25), (7.4, 17), (6.6, 10.6), (10, 8), (16, 13), (22, 8), (25.4, 10.6), (24.6, 17)], T['root'], bulge=4, t=1)
    for r in (.72, .44): a.limb([(16 + r * x, 16 + r * y) for x, y in ((0, 9), (-8.6, 1), (-9.4, -5.4), (-6, -8), (0, -3), (6, -8), (9.4, -5.4), (8.6, 1), (0, 9))], .9, T['root'], t=-.8, edge=0)
    a.limb([(26, 8), (30, 3)], [2, 1], T['bark']); return a.ball(30, 4, 2.4, 1.6, T['basil'], turn=-50, t=.6)
def autumn():
    a = Icon(); a.limb([(16, 31), (16, 20)], [1.4, 1.8], T['autumn'], t=-1)
    a.poly([(16, 25), (11, 27), (11.4, 23), (4, 24), (6.6, 19), (1.4, 14), (6.6, 13), (6, 7), (11.6, 10.6), (12, 5), (16, 1), (20, 5), (20.4, 10.6), (26, 7), (25.4, 13), (30.6, 14), (25.4, 19), (28, 24), (20.6, 23), (21, 27)], T['autumn'], bulge=5, t=.5, contrast=4.6)
    for p in ((16, 3), (7.4, 9), (24.6, 9), (4, 14.6), (28, 14.6), (7, 22.6), (25, 22.6)): a.limb([(16, 20), p], [1.3, .7], T['autumn'], t=-1.4, edge=0)
    return a.dots([(13, 7), (9, 14), (21, 16)], T['white'], 4)
def focals():
    a = Icon()
    for m in (-1, 1): a.ball(16 + m * 7.8, 15, 7.4, 7.4, T['gold'], contrast=4); a.ball(16 + m * 7.8, 15, 5.2, 5.2, T['leaf'], t=.9, contrast=2.4); a.limb([(16 + m * 7.8 - 3, 15), (16 + m * 7.8 - .4, 11.4)], 1.5, T['white'], edge=0, t=.6); a.limb([(16 + m * 14.4, 13), (16 + m * 15.4, 8), (16 + m * 11, 4)], 1.5, T['gold'])
    a.limb([(13.6, 14), (16, 12), (18.4, 14)], 2, T['gold'], t=.4); a.limb([(6, 22.6), (5, 27), (8, 29)], 1.3, T['bark'], t=.6); return a.ball(9.6, 28.4, 3, 1.9, T['autumn'], turn=20, t=.6)
def lever():
    a = Icon(); a.limb([(2, 30.4), (23, 9)], [3.6, 4.4], T['wood'], grain=1.2, t=.5); a.limb([(3, 28.4), (21.6, 9.4)], .9, T['wood'], t=2, edge=0)
    for k in range(4): a.dots([(7 + 4 * k, 27 - 4 * k), (8 + 4 * k, 28 - 4 * k)], T['black'], 0)
    for x, y in ((5, 27.4), (14, 18.4)): a.limb([(x - 2, y - 2), (x + 2, y + 2)], 2.6, T['gold'])
    a.poly([(13, 7), (22, 1), (31, 8), (28, 18), (20, 19)], T['stone'], bulge=5, grain=1.4, contrast=4.4, t=.4); a.limb([(14, 8), (21, 3.4), (26, 4)], [2, 3.4, 2], T['moss']); return a.limb([(22, 9), (25, 12), (24, 15)], 1, T['stone'], t=-2, edge=0)
def rootbeer():
    a = Icon(); a.limb([(23, 13), (29, 14), (29, 23), (23, 24)], 2.8, T['bark'], t=.6); a.poly([(5, 10), (24, 10), (23, 29), (6, 29)], T['bark'], bulge=5, t=.4, grain=1.4)
    for x in (10, 14.6, 19): a.limb([(x, 11), (x, 28)], .9, T['bark'], t=-1.4, edge=0)
    for y in (15, 25): a.limb([(5.6, y), (23.6, y)], 1.9, T['gold'], t=.2)
    for x, y, r in ((7, 8.6, 4), (14, 6.6, 5), (21, 8.4, 4)): a.ball(x, y, r, r * .9, T['paper'], t=.8)
    return a.limb([(6.6, 10), (6.6, 15)], [3, 1.6], T['paper'], t=.6)

# ---- Three's a Crowd
def split():
    a = Icon()
    for tones, pts in (('mane', [(16, 29), (13, 20), (6, 15), (3, 7)]), ('frost', [(16, 29), (16, 19), (16, 10), (16, 2)]), ('venom', [(16, 29), (19, 20), (26, 15), (29, 7)])): a.limb(pts, [5, 6.6, 5, 1], T['lamp'] if tones == 'mane' else T[tones], contrast=4.4, t=.4)
    a.limb([(14, 21), (8, 15), (5, 9)], [2, 1.6, .8], T['sun'], t=.8, edge=0); a.limb([(16, 20), (16, 6)], [1.8, .8], T['white'], edge=0, t=.6); a.limb([(18, 21), (24, 15), (27, 9)], [2, 1.6, .8], T['white'], edge=0, t=.4)
    a.ball(16, 26, 6, 5, T['gold'], contrast=4); a.ball(16, 26, 2.8, 2.6, T['drake'], t=.8); return a
def share():
    a = Icon()
    for g, x, y in ring(15, 8, 16, 16): a.limb([(x, y), (16 + 13 * S(g + .3), 16 - 13 * C(g + .3)), (16 + 14.6 * S(g + .55), 16 - 14.4 * C(g + .55))], [5.4, 3.6, 1], T['mane'], t=.4 * (round(g * 2.4) % 3) - .3)
    a.ball(16, 16, 8, 7.6, T['lion'], grain=2, contrast=4, t=.3)
    for k in range(4): a.limb([(11 + 3.4 * k, 11.6), (10.4 + 3.8 * k, 20)], [1.4, .8], T['mane'], t=.4, edge=0)
    return a
def scape():
    a = Icon()
    for x, y, r, t in ((10, 20, 7, -.3), (22, 20, 7, 0), (16, 13, 8.4, .4), (8, 13, 5, 0), (25, 12, 5, .2), (16, 24, 6.4, 0)): a.ball(x, y, r, r * .9, T['wool'], t=t, contrast=4)
    for x, y in ((11, 12), (18, 10), (20, 19), (11, 21), (24, 13)): a.limb([(x - 2, y), (x, y - 2), (x + 2, y), (x + .4, y + 1.6)], 1, T['wool'], t=-1.4, edge=0)
    a.limb([(4, 25), (16, 29.6), (28, 25)], 2.2, T['denim'], t=.4); a.ball(16, 29, 2.8, 2.8, T['gold']); return a
def agreement():
    a = Icon(); a.poly([(7, 4), (26, 3), (25, 27), (6, 28)], T['paper'], bulge=3, t=.1, grain=.6); a.limb([(5, 4.4), (27, 3.4)], 4, T['paper'], t=.6); a.limb([(4, 28), (26, 27)], 4, T['paper'])
    for k, l in enumerate((13, 10, 12, 8)): a.limb([(9.6, 9 + 3 * k), (9.6 + l, 8.7 + 3 * k)], 1, T['black'], t=.4, edge=0)
    a.limb([(9, 23), (11, 21), (12, 24), (14, 21.6)], 1, T['drake'], edge=0); a.ball(20, 22, 4.4, 4.4, T['red'], contrast=4); a.limb([(18.6, 20), (18.6, 24)], 1, T['red'], t=-1.6, edge=0); a.limb([(20.4, 20), (20.4, 24)], 1, T['red'], t=-1.6, edge=0); a.limb([(22, 20), (22, 24)], 1, T['red'], t=-1.6, edge=0); return a.limb([(18, 26), (16, 31)], [2.4, 1.4], T['red'])
def triple():
    a = Icon(); a.limb([(3, 30), (11, 21)], 3.8, T['mane'])
    for tones, p in (('frost', [(11, 20), (9, 11), (12, 1)]), ('lamp', [(12, 20), (19, 12), (30, 2)]), ('venom', [(12, 21), (21, 22), (31, 19)])): a.limb(p, [5, 4.6, .8], T[tones], contrast=5, t=.3); a.limb(p, [1, .6], T['white'], edge=0, t=.3)
    a.limb([(6.6, 17), (15.6, 25.6)], 3.6, T['gold']); a.ball(11, 21, 3.4, 3.4, T['lion'], t=.4); a.ball(11, 21, 1.5, 1.5, T['drake'], t=1); return a.ball(3.2, 29.6, 2.2, 2.2, T['gold'])
def course():
    a = Icon(); a.ball(16, 24, 15, 6.4, T['milk'], t=-.6); a.ball(16, 23, 12, 4.4, T['milk'], t=.6)
    a.ball(8.6, 18.4, 5, 4.4, T['mane'], t=.6, contrast=4); a.limb([(10, 14), (13, 9)], [2.4, 1.6], T['ivory']); a.ball(13.4, 8, 1.8, 1.5, T['ivory'], t=.4)
    a.ball(17, 20, 4.6, 3.4, T['basil'], grain=1.6, t=.4); a.ball(15.4, 17.6, 2, 2, T['red'], t=.6); a.poly([(20, 21), (29, 20), (28, 13), (21, 13.6)], T['honey'], bulge=2.6, t=.5); a.poly([(20.4, 14), (28.6, 13.4), (27, 9.6), (22, 10)], T['milk'], bulge=2, t=.3); return a.ball(24.4, 8.4, 2, 2, T['red'], t=1)

# ---------------------------------------------------------------- armour
STATUE = dict(stone=M('2e3034 46494e 62666c 82878c a4a8aa c8cac8'), pale=M('6a6e70 8c9090 aeb2ae d0d2cc ecece4'), scale=M('12261c 1e3e2a 30603c 4a8450 72a868 a4cc8c', 'scale'), leaf=M('0e3012 1a5220 2a7a2e 46a040 78c85e b4ea92', 'leaf'), horn=M(IVORY, 'horn'), eye=M('e8820e ffb82a ffe272 fffcd0', 'glow'), belt=M(ROPE, 'horn'), dark=M('0c0709 180e11 27181a'))
def statue():
    a = frame(STATUE)
    a.box('head', [-4.9, 29.4, -4.9], [9.8, 3.2, 9.8], 'stone'); a.box('head', [-4.9, 24.2, -3], [1, 5.4, 6.4], 'stone', both=False); a.box('head', [3.9, 24.2, -3], [1, 5.4, 6.4], 'stone')
    for n, r, l, z, t, lim in ((13, 4.4, 6.4, 2, 0, 125), (12, 4.2, 4.6, 1.2, .8, 115)):
        for i in range(n): g = -lim + 2 * lim * i / (n - 1); a.box('head', [-1.4, 28 + r, z], [2.8, l, .7], 'leaf', [22, 0, g], (0, 28, z), t=t + .4 * (i % 2))
    for m in (1, -1): a.box('head', [2.8 * m - 1.5, 30, -5.8], [3, 2.6, 1.6], 'pale', [0, 0, -12 * m]); a.box('head', [2.8 * m - .9, 30.4, -6.2], [1.8, 1.7, .8], 'eye'); a.box('head', [2.8 * m - .3, 30.4, -6.5], [.6, 1.7, .6], 'dark'); a.horn('head', arc((3.6 * m, 32.6, -2), (.5 * m, .8, .6), (.1 * m, .8, 1), 4, 1.5), 1.5, .5, 'horn')
    a.box('body', [-4.2, 18, -3.9], [8.4, 5.4, 1.2], 'stone', t=.3); a.box('body', [-3.6, 13.4, -3.6], [7.2, 4, 1], 'scale'); [a.box('body', [-3.4 + 2.5 * k, 19 + .4 * (k % 2), -4.3], [2, 3, .7], 'pale', t=.3 * k) for k in range(3)]
    for i in range(5): a.horn('body', [(0, 14.5 + 2.2 * i, 2.6), (0, 15.4 + 2.2 * i, 5.4)], 2.4, .8, 'stone', t=.3); a.box('body', [-4.4, 13.6 + 2.1 * i, 2.5], [8.8, 1.7, .8], 'scale', t=.2 * (i % 2))
    for i in range(3): a.box('arm_{s}', [3 - .1 * i, 23.2 - i * 2, -3.5], [7 - i * .5, 2.2, 7], 'stone' if i != 1 else 'pale', [0, 0, -12], t=.2 * i)
    a.horn('arm_{s}', [(8, 25, 0), (10.6, 28, 0)], 2, .6, 'stone', t=.4); a.box('arm_{s}', [2.9, 14, -3.1], [6.2, 3, 6.2], 'stone'); a.box('arm_{s}', [2.8, 15, -3.2], [6.4, .8, 6.4], 'scale', t=.6)
    a.box('waist', [-4.9, 11.6, -2.9], [9.8, 1.6, 5.8], 'belt')
    for g, p in around(9, 4.6, 11.8, .2, 3): a.lock('waist', p, 3.4, 5, 'leaf', [-20, math.degrees(g) + 180, 0], t=.3 * (round(g * 1.43) % 2))
    a.box('leg_{s}', [-.8, 6, -3.3], [5.4, 2.8, 1], 'stone', t=.3); a.box('boot_{s}', [-1.2, 0, -4.2], [6.2, 2.6, 7.2], 'stone'); a.box('boot_{s}', [-1.1, 4.8, -3.1], [6, 1.8, 6.2], 'scale')
    for q in (-.2, 1.9, 4): a.horn('boot_{s}', [(q, 1.2, -4), (q, .6, -5.8)], 1.4, .6, 'dark')
    return a
def statue_hat():
    a = Icon()
    for i in range(9): g = math.radians(-100 + 25 * i); a.limb([(16 + 7 * S(g), 18 - 7 * C(g)), (16 + 15 * S(g), 17.6 - 15.4 * C(g))], [6, 3], tone(STATUE, 'leaf'), t=.5 * (i % 2))
    a.poly([(6, 29), (6, 17), (10, 11), (22, 11), (26, 17), (26, 29), (21, 29), (20, 22), (12, 22), (11, 29)], tone(STATUE, 'stone'), bulge=5, grain=1.4)
    for m in (-1, 1): a.ball(16 + m * 4.6, 17, 3, 2.6, tone(STATUE, 'eye')); a.limb([(16 + m * 4.6, 15), (16 + m * 4.6, 19)], 1, T['black'], t=-1, edge=0); a.limb([(16 + m * 6, 12), (16 + m * 9, 7)], [2.6, 1], tone(STATUE, 'horn'))
    return a
HILL = dict(denim=M('18243c 263a5e 385684 5076a8 7c9ec8 acc6e2', 'fur'), plaid=M('4a1a14 7a2c20 a8442e c8684a e0947a', 'fur'), dark=M('2a0e0c 4a1a14 6a2418 8a3424', 'fur'), grass=M('1c3a10 30581c 4a7e2a 6aa23e 94c462 c2e494', 'leaf'), dirt=M('2a1a10 442c1a 644428 88603c ae8458', 'bark'), straw=M('5a3a12 83591c ad7d2a d2a341 ecc763 fae394', 'fur'), gold=M(GOLD), white=M('a8a8b0 d0d0d6 f0f0f4 ffffff', 'fur'), roof=M('5a1a14 8a2c20 b8482e dc7048'), stone=M('2e3034 46494e 62666c 82878c a4a8aa c8cac8'), lamp=M('d8780c ffae2c ffdc6c fff8c8', 'glow'), wood=M(WOOD, 'bark'), pink=M('9a1a3a cc3454 f0607a ffa0ac', 'fur'))
def farmer():
    a = frame(HILL)
    for k in range(3): a.box('head', [-8.4, 30.4 + .03 * k, -8.4], [16.8, 1.1, 16.8], 'straw', [6, 30 * k, -3], (0, 31, 0), t=.2 * k)
    a.box('head', [-4.8, 31.2, -4.8], [9.6, 3.8, 9.6], 'straw', [4, 0, -3], (0, 31, 0), t=.4); a.box('head', [-5.1, 31.6, -5.1], [10.2, 1.4, 10.2], 'plaid', [4, 0, -3], (0, 31, 0))
    a.leaves('head', [-4, 34.6, -3.6], [8, 2, 7], 'grass'); a.box('head', [-3, 36.4, -1.4], [3.4, 2.8, 3.2], 'white'); a.bar('head', (-1.3, 41, .2), (-1.3, 38.9, -2), 4.2, .7, 'roof'); a.bar('head', (-1.3, 41, .2), (-1.3, 38.9, 2.4), 4.2, .7, 'roof', t=-.3); a.box('head', [-2, 36.4, -1.8], [1.1, 1.8, .6], 'wood'); a.horn('head', arc((2.6, 36.4, 0), (.2, 1, 0), (.4, 1, -.2), 2, 1.6), .6, .5, 'grass'); a.box('head', [2.4, 39.2, -.9], [1.8, 1.8, 1.2], 'pink', [0, 0, 20])
    a.box('body', [-3.4, 13.6, -3.7], [6.8, 7.4, 1.2], 'denim', t=.5); a.box('body', [-1.8, 15, -4.1], [3.6, 3, .7], 'denim', t=1)
    for m in (1, -1): a.box('body', [2.7 * m - .8, 20, -3.6], [1.6, 4.4, 1], 'denim', t=.7); a.box('body', [2.7 * m - .9, 20, -4.2], [1.8, 1.6, .8], 'gold'); a.bar('body', (2.7 * m, 24.5, -3.2), (1.6 * m, 24.5, 3.2), 1.6, .8, 'denim', t=.5); a.bar('body', (1.6 * m, 24, 3.2), (-2.4 * m, 14, 3), 1.6, .8, 'denim', t=.4)
    a.leaves('body', [-4.6, 20.6, 2.6], [9.2, 4, 4], 'grass'); a.box('body', [-4, 17.6, 2.6], [8, 3.4, 3], 'dirt'); [a.lock('body', (x, 21, 6), 2.6, 4 + i % 2 * 2, 'grass', [-8, 180, 0]) for i, x in enumerate((-3.4, -1.1, 1.2, 3.5))]
    a.leaves('arm_{s}', [3.2, 21.8, -3.4], [6.6, 3.8, 6.8], 'plaid', [0, 0, -12], .3); a.box('arm_{s}', [2.9, 16.6, -3.2], [6.2, 2.4, 6.4], 'plaid', t=.7); a.box('arm_{s}', [2.85, 17.4, -3.3], [6.3, .8, 6.6], 'dark')
    a.box('waist', [-4.9, 11.6, -2.9], [9.8, 1.5, 5.8], 'dirt'); a.box('waist', [-1.3, 11.2, -3.6], [2.6, 2.2, 1], 'gold'); a.box('leg_{s}', [-.2, 6.4, -3.1], [3.6, 3.4, .8], 'plaid', [0, 0, 7], t=.4)
    a.box('boot_{s}', [-1.3, 5, -3.4], [6.4, 2, 6.8], 'denim', t=1); a.box('boot_{s}', [-1.4, 0, -5], [6.6, 3.4, 8.4], 'dirt', t=.5); a.box('boot_{s}', [-1.6, 0, -5.2], [7, 1, 8.8], 'stone'); a.leaves('boot_{s}', [-1.5, 2.6, -2], [6.8, 1.4, 5], 'grass'); return a
def farmer_hat():
    a = Icon(); a.ball(16, 23, 15, 5.4, tone(HILL, 'straw'), turn=-5, grain=1.4); a.poly([(8, 22), (8.6, 14), (23.4, 13), (24, 21), (16, 23)], tone(HILL, 'straw'), bulge=4, grain=1.2, t=.4); a.limb([(8, 20.4), (16, 21.6), (24, 19.4)], 2.6, tone(HILL, 'plaid')); a.ball(16, 13, 9, 3, tone(HILL, 'grass'), grain=1.4); a.poly([(11, 7), (19, 7), (19, 13), (11, 13)], tone(HILL, 'white'), bulge=2); a.poly([(8.6, 7.6), (15, 1.4), (21.4, 7.6)], tone(HILL, 'roof'), bulge=2.4); a.poly([(13, 9), (16, 9), (16, 13), (13, 13)], tone(HILL, 'wood'), bulge=1, t=.6); a.limb([(22, 12), (23, 7)], 1, tone(HILL, 'grass')); return a.ball(23.2, 6, 2, 2, tone(HILL, 'pink'), t=.4)
STRAY = dict(fur=M('14101e 221a34 342850 4c3c74 6a589c 9482c4', 'fur'), pale=M('4a3c6a 6e5c94 9884bc c4b4dc ece4f8', 'fur'), mist=M('5a4a9a 8a78cc bcaef0 ece6ff', 'web'), eye=M('0c8a7a 1cc4a8 62f4d4 c8fff0', 'glow'), red=M('7c1a20 ab2c2c d14c3e ec7c62', 'fur'), gold=M(GOLD), tag=M('b09a6a d4c294 f0e6c4 fffbe8'), dark=M('0c0709 180e11 27181a'), teal=M('1c5a6a 2c8a94 54bcb8 a4e8d8', 'fur'), claw=M(IVORY, 'horn'), pink=M('8a1a4a b83464 e06a8c f8b0bc', 'fur'))
def stray():
    a = frame(STRAY)
    a.box('head', [-4.8, 29, -4.8], [9.6, 3.8, 9.6], 'fur', t=.2); a.leaves('head', [-5, 24, -2.6], [10, 6, 7.8], 'fur')
    for q, mt in ((0, 'fur'), (1, 'pale')): a.box('head', [2 + q * .5, 32 + q * .2, -3 - q * .5], [3.2 - q, 4.4 - q, 1.2], mt, [0, 0, -14], (3, 32, -3), both=True)
    for m in (1, -1): a.box('head', [2.4 * m - 1.2, 30, -5.4], [2.4, 1.9, 1], 'eye', [0, 0, 10 * m]); a.box('head', [2.4 * m - .3, 30, -5.7], [.6, 1.9, .8], 'dark', [0, 0, 10 * m]); [a.horn('head', [(1.6 * m, 29.4 - .4 * k, -5), (6.4 * m, 30.2 - 1.2 * k, -5.8)], .4, .3, 'mist') for k in range(2)]
    a.box('head', [-.6, 29.4, -5.6], [1.2, .9, .9], 'pink'); a.box('body', [-4.6, 23, -3.6], [9.2, 1.8, 7.2], 'red'); a.box('body', [-1.7, 19, -4], [3.4, 3.4, .7], 'tag', [0, 0, 5]); a.box('body', [-1.1, 21, -4.3], [2.2, .5, .5], 'dark', [0, 0, 5]); a.box('body', [-1.1, 20, -4.3], [1.6, .5, .5], 'dark', [0, 0, 5]); a.box('body', [-.4, 22.2, -4.1], [.8, 1, .8], 'gold')
    for g, p in around(10, 4.7, 23.4, .3, 3.5): a.lock('body', p, 3, 4.6, 'fur', [-26, math.degrees(g) + 180, 0], t=.3 * (round(g * 1.6) % 2))
    a.horn('body', arc((0, 13, 2.8), (0, -.2, 1), (.2, 1, .7), 6, 2.6), 2.4, 2, 'fur'); a.horn('body', arc((1, 20.6, 10.2), (.1, 1, .1), (.2, .8, .9), 2, 2), 2.4, .8, 'mist')
    a.leaves('arm_{s}', [3.2, 22, -3.5], [6.8, 3.6, 7], 'fur', [0, 0, -12], .2); a.leaves('arm_{s}', [2.9, 11.6, -3.3], [6.2, 3.4, 6.4], 'pale')
    for q in (3.9, 6, 8.1): a.horn('arm_{s}', [(q, 11.8, -2.8), (q, 10, -4)], 1, .4, 'claw')
    a.box('waist', [-4.9, 11.6, -2.9], [9.8, 1.4, 5.8], 'red', t=-.4); a.box('waist', [3.6, 9, -3.4], [1.2, 2.6, .8], 'gold'); a.box('waist', [3.2, 11, -3.5], [2, 1.6, .9], 'gold', t=.4); a.lock('waist', (-4.8, 11.8, 0), 2.6, 5, 'teal', [0, -90, 0])
    for g, p in around(7, 2.9, 8.4, .2): a.lock('leg_{s}', (1.9 + p[0], p[1], p[2]), 2.8, 3, 'fur', [-20, math.degrees(g) + 180, 0], t=.3)
    a.leaves('boot_{s}', [-1.3, 4.8, -3.3], [6.4, 2.6, 6.6], 'pale'); a.box('boot_{s}', [-1.1, 0, -4.2], [6, 2.6, 7.2], 'pale')
    for q in (.1, 1.9, 3.7): a.box('boot_{s}', [q - .8, 0, -4.9], [1.6, 1.6, 1.4], 'pale', t=.6)
    return a
def stray_hat():
    a = Icon()
    for m in (-1, 1): a.poly([(16 + m * 4, 10), (16 + m * 12, 1), (16 + m * 12.6, 14)], tone(STRAY, 'fur'), bulge=3, t=.3); a.poly([(16 + m * 7, 9), (16 + m * 11, 4.6), (16 + m * 11.4, 12)], tone(STRAY, 'pale'), bulge=2, edge=0)
    a.poly([(4, 29), (4, 15), (9, 9), (23, 9), (28, 15), (28, 29), (23, 29), (21, 23), (11, 23), (9, 29)], tone(STRAY, 'fur'), bulge=6, grain=1.4)
    for m in (-1, 1): a.ball(16 + m * 5, 16, 3, 2.6, tone(STRAY, 'eye')); a.limb([(16 + m * 5, 14), (16 + m * 5, 18)], 1, T['black'], t=-1, edge=0); a.limb([(16 + m * 4, 20.6), (16 + m * 13, 21.6)], .9, tone(STRAY, 'mist'), edge=0)
    return a.ball(16, 19.4, 1.5, 1.2, tone(STRAY, 'pink'), t=.5)
GROVE = dict(bark=M('1e130c 342216 4e3624 6c4e34 8c6a48 ae8c64', 'bark'), deep=M('0c0806 18100a 261a10 36261a', 'bark'), moss=M(MOSS, 'leaf'), leaf=M('5c1c0a 8e3010 c04e14 e07c20 f4ac3c ffdc78', 'leaf'), green=M('1a3a10 2c5a18 468026 6aa63a 96c85c c6e696', 'leaf'), gold=M(GOLD), glass=M('1c8a3a 4cd45c a4f88c ecffd8', 'glow'), book=M('5a1620 882432 b43c44 d86a64', 'fur'), blue=M('16304e 24507a 3c78a8 74a8cc', 'fur'), page=M('b8a47c d8c8a0 f2e8cc'), cap=M('7a1a14 ac2c1c d4502c f0865a', 'scale'))
def grove():
    a = frame(GROVE)
    for i in range(8): g = i * w / 8; x, z = 4.6 * S(g), 4.6 * C(g); a.horn('head', [(x, 29, z), (x * 1.08, 32, z * 1.08), (x * 1.3, 35 + i % 3 * .8, z * 1.3)], 3.4, 1, 'bark', t=.3 * (i % 2))
    a.box('head', [-4.7, 30, -4.7], [9.4, 3, 9.4], 'bark')
    for x, y, z, s_, mt in ((-5, 35.4, 1, 5.4, 'leaf'), (5, 35.4, 1, 5.4, 'leaf'), (0, 36.4, 4, 5.6, 'leaf'), (-2.6, 37, -1.6, 4, 'green'), (3, 37.4, -1, 4.4, 'leaf')): a.leaves('head', [x - s_ / 2, y - s_ / 3, z - s_ / 2], [s_, s_ * .7, s_], mt, [0, 30 * x, 0])
    for m in (1, -1):
        x = 2.2 * m; a.box('head', [x - 1.3, 27.2, -5], [2.6, 1.9, .5], 'glass')
        for p, q in (((-1.5, 27), (1.5, 27)), ((-1.5, 29.2), (1.5, 29.2)), ((-1.5, 27), (-1.5, 29.2)), ((1.5, 27), (1.5, 29.2))): a.bar('head', (x + p[0], p[1], -5.3), (x + q[0], q[1], -5.3), .5, .5, 'gold')
    a.bar('head', (-.7, 28.2, -5.3), (.7, 28.2, -5.3), .5, .5, 'gold'); [a.lock('head', (-3 + 1.5 * k, 25.4, -4.7), 2, 5.4 - abs(k - 2), 'moss', [-6, 0, 0], t=.3 * (k % 2)) for k in range(5)]
    for i in range(7): x = -4 + 1.33 * i; a.horn('body', [(x, 24, -3.2), (x * 1.06, 18, -3.7), (x * .9, 12.6, -3.2)], 1.8, 1.4, 'bark', t=.35 * (i % 3) - .2); a.horn('body', [(x, 24, 3), (x * 1.06, 18, 3.6), (x * .9, 12.6, 3)], 1.8, 1.4, 'bark', t=.35 * (i % 3) - .2)
    a.box('body', [-2.2, 15.4, -4.4], [4.4, 5, .8], 'deep', t=-1); [a.box('body', [-1.9 + 1.25 * k, 15.6, -4.9], [1.1, 3.4 + .5 * (k % 2), .9], mt, t=.4) for k, mt in enumerate(('book', 'blue', 'moss'))]; a.box('body', [-2.6, 14.8, -5], [5.2, .8, 1.4], 'bark', t=.8)
    for k in range(2): a.box('body', [3.2, 19 - 2 * k, -4.4], [2.6 - .5 * k, .8, 2], 'cap', [8, 20 * k, 0])
    a.leaves('arm_{s}', [3.2, 24, -3.4], [6.6, 2, 6.8], 'moss', [0, 0, -10]); [a.horn('arm_{s}', [(4 + 1.7 * k, 24.6, -3.2), (4 + 1.8 * k, 21, -3.8), (4.2 + 1.5 * k, 17, -3.1)], 1.8, 1, 'bark', t=.3 * (k % 2)) for k in range(4)]; a.horn('arm_{s}', arc((8.6, 25, 0), (.7, 1, 0), (1, .6, .3), 3, 1.5), 1.3, .5, 'bark'); a.leaves('arm_{s}', [9.6, 27.6, -1], [3, 2.2, 3], 'leaf'); a.box('arm_{s}', [2.9, 14, -3.1], [6.2, 2.4, 6.2], 'bark', t=.4)
    a.box('waist', [-4.9, 11.6, -2.9], [9.8, 1.4, 5.8], 'moss')
    for g, p in around(10, 4.6, 11.8, .2, 3): a.lock('waist', p, 3.4, 5.4, 'leaf' if round(g * 1.6) % 3 else 'green', [-18, math.degrees(g) + 180, 0], t=.3 * (round(g * 1.6) % 2))
    a.box('boot_{s}', [-1.1, 4.8, -3.1], [6, 1.6, 6.2], 'moss'); a.box('boot_{s}', [-1, 0, -3.4], [5.8, 2.8, 6.2], 'bark')
    for q in range(5): g = -1.3 + .65 * q; a.horn('boot_{s}', [(1.9 + 2.4 * S(g), 1.6, -1 - 2.6 * C(g)), (1.9 + 4.8 * S(g), .6, -1.4 - 5.4 * C(g))], 1.9, .7, 'bark', t=.3 * (q % 2))
    return a
def grove_hat():
    a = Icon()
    for x, y, r, k in ((7, 9, 6, 'leaf'), (25, 9, 6, 'leaf'), (12, 5, 4.6, 'green'), (19, 5, 5.4, 'leaf')): a.ball(x, y, r, r * .85, tone(GROVE, k), grain=2, contrast=4)
    a.poly([(6, 24), (6, 14), (9, 11), (11, 8), (14, 11), (17, 7.6), (20, 11), (23, 9), (26, 14), (26, 24), (22, 24), (10, 24)], tone(GROVE, 'bark'), bulge=5, grain=2)
    for m in (-1, 1): a.ball(16 + m * 4.8, 19, 4, 3.6, tone(GROVE, 'gold')); a.ball(16 + m * 4.8, 19, 2.6, 2.3, tone(GROVE, 'glass'), t=.4)
    for x, l in ((9, 4), (12.4, 6), (16, 7), (19.6, 6), (23, 4)): a.limb([(x, 24), (x, 24 + l)], [3.6, 1], tone(GROVE, 'moss'), t=.3)
    return a
CROWD = dict(mane=M('3a1408 64240c 963c12 c25c1e e48838', 'fur'), lion=M('5a2e10 84481a b46c2a d4923e eab860 f8dc94', 'fur'), goat=M('6a6460 938c86 b9b2aa d8d2c8 f0ece2 fffdf6', 'fur'), scale=M('3a0c14 64141e 92202a c03a34 e06848 f4a070', 'scale'), horn=M(IVORY, 'horn'), dhorn=M('1c1a1e 34323a 54525c 7e7c86', 'horn'), eye=M('c0780c f0b020 ffe066 fffcd8', 'glow'), eyeg=M('2a7a9c 52b4d4 a4e8f8 f0ffff', 'glow'), eyed=M('3c8a18 74cc30 c0f478 f4ffd8', 'glow'), gold=M(GOLD), web=M('5a1420 8c2430 bc443e e48058', 'web'), nose=M('3a1a14 62302a 8e4c40'), belt=M('24140c 3e2618 5e3e26 82583a', 'fur'), dark=M('0c0709 180e11 27181a'))
def crowd():
    a = frame(CROWD)
    for n, r, l, z, t, o in ((14, 4.4, 4.6, .6, 0, 0), (14, 4.2, 3.4, -1.6, .7, 12.9)):
        for i in range(n):
            g = (360 * i / n + o + 180) % 360 - 180
            if abs(g) < 150: a.box('head', [-1.3, 28 + r, z], [2.6, l, 1], 'mane', [16, 0, g], (0, 28, z), t=t + .3 * (i % 2))
    a.box('head', [-4.6, 30, -5.6], [9.2, 3, 5], 'lion'); a.box('head', [-2, 29.4, -7.4], [4, 2.4, 2.4], 'lion', t=.7); a.box('head', [-.9, 30.9, -7.8], [1.8, 1, .9], 'nose'); [a.box('head', [2.5 * m - .9, 31, -6.1], [1.8, 1.2, .8], 'eye', [0, 0, -10 * m]) for m in (1, -1)]; [a.horn('head', [(1.4 * m, 29.8, -7), (1.4 * m, 27.8, -7)], .8, .3, 'horn') for m in (1, -1)]
    a.box('body', [-4.5, 17, -3.5], [9, 6, .9], 'lion', t=.2); [a.lock('body', (-3.6 + 1.8 * k, 24, -3.9), 2.8, 6.4 - abs(k - 2), 'mane', [-6, 0, 0], t=.3 * (k % 2)) for k in range(5)]; a.box('body', [-4.4, 13.4, -3.2], [8.8, 3.6, .7], 'scale')
    for m in (1, -1): a.box('body', [(.6 if m > 0 else -8.6), 17, 3.4], [8, 6, .4], 'web', [0, -28 * m, 16 * m], (.6 * m, 21, 3.4), rays=4); a.bar('body', (.8 * m, 22, 3.6), (8 * m, 25, 6.4), 1.1, 1.1, 'dhorn')
    # A goat on one shoulder, a dragon on the other. They don't talk.
    a.leaves('arm_l', [3.2, 22.4, -3.5], [6.8, 3.4, 7], 'goat', [0, 0, -10]); a.box('arm_l', [4.4, 24.6, -6], [3.8, 4, 6], 'goat', [8, 0, 0], t=.4); a.box('arm_l', [5, 24.4, -8], [2.6, 2.4, 2.6], 'goat', t=.6); a.box('arm_l', [5.3, 26, -8.3], [2, .8, .6], 'nose'); [a.box('arm_l', [6.3 + 1.9 * m - .3, 26.6, -5.4], [.6, 1, 1.2], 'eyeg') for m in (1, -1)]; [a.horn('arm_l', arc((6.3 + 1.1 * m, 28.4, -2.6), (.5 * m, 1, .5), (.8 * m, -.7, .4), 5, 1.6), 1.3, .5, 'horn') for m in (1, -1)]; a.lock('arm_l', (6.3, 24.6, -7), 1.6, 2.6, 'goat')
    a.leaves('arm_r', [-10, 22.4, -3.5], [6.8, 3.4, 7], 'scale', [0, 0, 10]); a.box('arm_r', [-8.2, 24.8, -5.6], [3.8, 3.4, 5.6], 'scale', [6, 0, 0], t=.3); a.box('arm_r', [-7.8, 25, -8.8], [3, 2, 3.6], 'scale', t=.6); a.box('arm_r', [-7.6, 23.9, -8], [2.6, .9, 3.4], 'lion', [10, 0, 0]); [a.box('arm_r', [-6.3 + 1.9 * m - .3, 26.6, -5.2], [.6, 1, 1.2], 'eyed') for m in (1, -1)]; [a.horn('arm_r', arc((-6.3 + 1.2 * m, 28, -2), (.2 * m, .8, 1), (.2 * m, 1, .6), 3, 1.5), 1.1, .4, 'dhorn') for m in (1, -1)]
    a.box('arm_l', [2.9, 14.2, -3.1], [6.2, 2.4, 6.2], 'goat'); a.box('arm_r', [-9.1, 14.2, -3.1], [6.2, 2.4, 6.2], 'scale'); a.box('waist', [-4.9, 11.6, -2.9], [9.8, 1.6, 5.8], 'belt'); [a.box('waist', [x - .8, 11.4, -3.5], [1.6, 2, .9], mt) for x, mt in ((-2, 'eyed'), (0, 'eye'), (2, 'eyeg'))]
    for g, p in around(10, 4.6, 11.8, .2, 3): a.lock('waist', p, 3.2, 5, ('mane', 'goat', 'scale')[round(g * 1.6) % 3], [-16, math.degrees(g) + 180, 0])
    a.leaves('boot_{s}', [-1.3, 4.8, -3.3], [6.4, 2.4, 6.6], 'mane'); a.box('boot_{s}', [-1.2, 0, -4.2], [6.2, 2.6, 7.2], 'lion')
    for q in (-.2, 1.9, 4): a.horn('boot_{s}', [(q, 1.2, -4), (q, .5, -5.6)], 1.3, .5, 'dhorn')
    return a
def crowd_hat():
    a = Icon()
    for i in range(12): g = math.radians(-150 + 27.3 * i); a.limb([(16 + 7 * S(g), 17 - 7 * C(g)), (16 + 14.6 * S(g), 17 - 14.4 * C(g))], [6, 2], tone(CROWD, 'mane'), t=.5 * (i % 2))
    a.ball(16, 17, 9, 8.6, tone(CROWD, 'lion'), contrast=4)
    for m in (-1, 1): a.ball(16 + m * 4, 15, 1.9, 1.5, tone(CROWD, 'eye'), t=.4); a.limb([(16 + m * 6.4, 11.6), (16 + m * 2, 13)], 1.5, tone(CROWD, 'mane'), edge=0); a.limb([(16 + m * 2.4, 22), (16 + m * 2.4, 26)], [1.6, .8], tone(CROWD, 'horn'))
    a.ball(16, 20.6, 4, 2.8, tone(CROWD, 'lion'), t=.8); return a.ball(16, 18.6, 2, 1.4, tone(CROWD, 'nose'))

def add(G):
    G.boss('basil', 'Basil, the Stone Stare', L.basil, {
        'stone_cold_stare': ('Stone Cold Stare', stare(), 'hand'), 'basilisk_scale': ('Basilisk Scale', bscale(), ''), 'giant_basil_leaf': ('Giant Basil Leaf', leaf(), ''), 'lidded_eye': ("Basil's Spare Eye", eyelid(), 'trophy'), 'pesto_mortem': ('Pesto Mortem', pesto(), 'swords'), 'pesto_change_o': ('Pesto Change-o', pasta(), '')},
        [('stone_cold_stare', 1, 1), ('lidded_eye', 1, 1), ('basilisk_scale', 5, 9), ('giant_basil_leaf', 3, 6), ('minecraft:emerald', 8, 16), ('minecraft:diamond', 2, 5), ('minecraft:amethyst_shard', 6, 12), ('minecraft:gold_ingot', 4, 9), ('pesto_mortem', 1, 1, .15)],
        [shaped('pesto_mortem', [' BE', 'BSB', 'DB '], B='basilisk_scale', E='lidded_eye', S='minecraft:diamond_sword', D='giant_basil_leaf'), shapeless('pesto_change_o', 'minecraft:bowl', 'giant_basil_leaf', 'minecraft:wheat', 'minecraft:wheat', count=3)], repairs={'basil': ['basilisk_scale']})
    G.boss('billy', 'Hill Billy, the Hill Giant', L.billy, {
        'put_your_foot_down': ('Put Your Foot Down', foot(), 'hand'), 'giant_denim': ('Giant Denim', gdenim(), ''), 'piece_of_the_hill': ('Piece of the Hill', sod(), ''), 'somebodys_house': ("Somebody's House", house(), 'trophy'), 'clubhouse': ('The Clubhouse', clubhouse(), 'axes'), 'hill_of_beans': ('Hill of Beans', beans(), '')},
        [('put_your_foot_down', 1, 1), ('somebodys_house', 1, 1), ('giant_denim', 5, 9), ('piece_of_the_hill', 3, 6), ('minecraft:emerald', 8, 16), ('minecraft:diamond', 2, 5), ('minecraft:white_wool', 4, 8), ('minecraft:iron_ingot', 8, 16), ('clubhouse', 1, 1, .15)],
        [shaped('clubhouse', ['LHL', 'LAL', ' D '], L='minecraft:oak_log', H='somebodys_house', A='minecraft:diamond_axe', D='giant_denim'), shapeless('hill_of_beans', 'minecraft:bowl', 'piece_of_the_hill', 'minecraft:cocoa_beans', 'minecraft:beetroot', count=3)], repairs={'billy': ['giant_denim']})
    G.boss('missplaced', 'Miss Placed, the Lost Cat', L.missplaced, {
        'cat_out_of_the_bag': ('Cat out of the Bag', bag(), 'hand'), 'shadow_fur': ('Shadow Fur', sfur(), ''), 'somebodys_key': ("Somebody's Lost Key", key(), ''), 'if_found_collar': ('If Found, Please Return', collar(), 'trophy'), 'claw_and_order': ('Claw and Order', claw(), 'swords'), 'saucer_of_moonmilk': ('Saucer of Moonmilk', saucer(), '')},
        [('cat_out_of_the_bag', 1, 1), ('if_found_collar', 1, 1), ('shadow_fur', 5, 9), ('somebodys_key', 2, 5), ('minecraft:emerald', 8, 16), ('minecraft:diamond', 3, 6), ('minecraft:ender_pearl', 3, 7), ('minecraft:string', 6, 12), ('claw_and_order', 1, 1, .15)],
        [shaped('claw_and_order', ['FFF', 'KSK', ' C '], F='shadow_fur', K='somebodys_key', S='minecraft:diamond_sword', C='if_found_collar'), shapeless('saucer_of_moonmilk', 'minecraft:bowl', 'minecraft:milk_bucket', 'shadow_fur', 'minecraft:glowstone_dust', count=3)], repairs={'missplaced': ['shadow_fur']})
    G.boss('barkimedes', 'Barkimedes, the Old Wood', L.barkimedes, {
        'eureka': ('Eureka!', eureka(), 'hand'), 'old_heartwood': ('Old Heartwood', heartwood(), ''), 'autumn_of_his_life': ('Autumn of His Life', autumn(), ''), 'tree_focals': ('Tree-focals', focals(), 'trophy'), 'long_enough_lever': ('A Long Enough Lever', lever(), 'axes'), 'root_beer': ('Root Beer', rootbeer(), '')},
        [('eureka', 1, 1), ('tree_focals', 1, 1), ('old_heartwood', 5, 9), ('autumn_of_his_life', 3, 6), ('minecraft:emerald', 10, 18), ('minecraft:diamond', 3, 7), ('minecraft:book', 3, 7), ('minecraft:golden_apple', 1, 3), ('long_enough_lever', 1, 1, .15)],
        [shaped('long_enough_lever', ['HTH', ' AH', 'G  '], H='old_heartwood', T='tree_focals', A='minecraft:diamond_axe', G='minecraft:gold_ingot'), shapeless('root_beer', 'minecraft:glass_bottle', 'old_heartwood', 'minecraft:sugar', 'minecraft:honey_bottle', count=3)], {'briar_ring': ('Ring of Briars', L.briar)}, {'barkimedes': ['old_heartwood']})
    G.boss('crowd', "Three's a Crowd, the Chimera", L.chimera, {
        'three_way_split': ('Three-Way Split', split(), 'hand'), 'lions_share': ("The Lion's Share", share(), ''), 'scapegoat_wool': ('Scapegoat Wool', scape(), ''), 'joint_agreement': ('Joint Body Agreement', agreement(), 'trophy'), 'triple_threat': ('Triple Threat', triple(), 'swords'), 'three_course_meal': ('Three-Course Meal', course(), '')},
        [('three_way_split', 1, 1), ('joint_agreement', 1, 1), ('lions_share', 5, 9), ('scapegoat_wool', 4, 8), ('minecraft:emerald', 10, 20), ('minecraft:diamond', 4, 8), ('minecraft:blaze_powder', 3, 7), ('minecraft:golden_apple', 1, 3), ('triple_threat', 1, 1, .15)],
        [shaped('triple_threat', ['LJL', ' S ', ' W '], L='lions_share', J='joint_agreement', S='minecraft:diamond_sword', W='scapegoat_wool'), shapeless('three_course_meal', 'minecraft:bowl', 'minecraft:cooked_mutton', 'lions_share', 'minecraft:honey_bottle', count=3)], repairs={'crowd': ['lions_share']})
    def four(mats, hat, main, trim, glove=None, c=None, l=None, b=None, leg=None, shoe=None):
        t = lambda k: tone(mats, k) if k else None
        return [hat(), coat(t(main), t(trim), t(glove), c), trousers(t(leg or main), t(trim), l), shoes(t(shoe or leg or main), t(trim), b)]
    def skin(chest, sleeve, leg, shoe, belt=None, glove=None, head=None): return dict(head=head, chest=chest, sleeve=sleeve, leg=leg, shoe=shoe, belt=belt or leg, glove=glove or sleeve)
    G.armour('basil', ('Statuesque Helm', 'Statuesque Chest', 'Statuesque Legs', 'Statuesque Feet'), statue, skin('scale', 'scale', 'scale', 'stone', 'belt', 'stone'), four(STATUE, statue_hat, 'scale', 'stone', 'stone', studs(STATUE, 'pale', ((11, 12), (16, 12), (21, 12)), 2), rags(STATUE, 'leaf'), studs(STATUE, 'horn', ((12, 26), (15, 26), (25, 23), (28, 23)), 1.3), 'scale', 'stone'), 'basilisk_scale', 'giant_basil_leaf', 'minecraft:diamond')
    G.armour('billy', ('Hat with a View', 'Hillside Flannel', 'Roomy Overalls', 'Hill Stompers'), farmer, skin('plaid', 'plaid', 'denim', 'dirt', 'dirt', 'plaid'), four(HILL, farmer_hat, 'plaid', 'denim', 'plaid', studs(HILL, 'gold', ((11, 12), (21, 12)), 1.8), studs(HILL, 'plaid', ((11, 18),), 2.6), studs(HILL, 'grass', ((6, 24), (11, 24), (20, 21), (26, 21)), 2), 'denim', 'dirt'), 'giant_denim', 'piece_of_the_hill', 'minecraft:diamond')
    G.armour('missplaced', ('Stray Ears', 'Stray Coat', 'Stray Breeches', 'Stray Paws'), stray, skin('fur', 'fur', 'fur', 'pale', 'red', 'pale', 'fur'), four(STRAY, stray_hat, 'fur', 'red', 'pale', studs(STRAY, 'tag', ((16, 16),), 2.8), studs(STRAY, 'gold', ((20, 11),), 1.8), studs(STRAY, 'mist', ((7, 9), (20, 6)), 2.2), 'fur', 'pale'), 'shadow_fur', 'somebodys_key', 'minecraft:diamond')
    G.armour('barkimedes', ('Thinking Canopy', 'Study of Oak', 'Leaf Kilt', 'Root Boots'), grove, skin('bark', 'bark', 'bark', 'bark', 'moss', 'moss'), four(GROVE, grove_hat, 'bark', 'moss', 'moss', studs(GROVE, 'book', ((13, 17), (16, 17), (19, 17)), 1.8), rags(GROVE, 'leaf'), studs(GROVE, 'moss', ((7, 9), (20, 6)), 2.2)), 'old_heartwood', 'autumn_of_his_life', 'minecraft:diamond')
    G.armour('crowd', ("Lion's Share Helm", 'Three-Headed Mantle', 'Patchwork Tassets', 'Lion Paws'), crowd, skin('lion', 'lion', 'belt', 'lion', 'belt', 'lion'), four(CROWD, crowd_hat, 'lion', 'mane', 'scale', ruff(CROWD, 'mane'), rags(CROWD, 'goat'), studs(CROWD, 'dhorn', ((12, 26), (15, 26), (25, 23), (28, 23)), 1.3), 'belt', 'lion'), 'lions_share', 'scapegoat_wool', 'minecraft:diamond')
