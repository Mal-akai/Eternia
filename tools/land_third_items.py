"""What the third five bosses of the land leave behind: icons, loot, recipes and armour. Called by bosses_land.py; models: land_third.py."""
import math
from sculpt import arc, ramp
from boss_kit import Icon, shaped, shapeless
from boss_armour import frame
from armour_land import GOLD, IVORY, MOSS, M, ROPE, WOOD, around, coat, rags, ruff, shoes, studs, tone, trousers
import land_third as L
S, C, w = math.sin, math.cos, math.tau
T = {k: ramp(v) for k, v in dict(
    shell='0a1420 12283a 1c4458 2a6a78 46988e 7cc8a4 c4f0c8', clay='4a2010 6e3418 964c24 bc6a38 d88e58 f0b888', straw='83591c ad7d2a d2a341 ecc763 fae394', white='8f98a8 b4bcc8 d4dbe2 ecf1f4 ffffff', red='4a0e14 7c1a20 ab2c2c d14c3e ec7c62 ffb08e', orange='8a3a08 c05c0c ee8a1c ffb44a ffd88c fff2cc',
    wood=WOOD, gold=GOLD, iron='25282f 3d434d 5d6672 848e99 b0b9c0 dde3e6 f6fbfb', petal='9a4a04 cc7808 f4a81c ffd044 ffec88 fffad0', seed='1c0e08 321a0e 4c2a16 6c4020 92602e c09058', leaf='14341a 225428 38783a 589e52 86c478 b8e4a4', pink='8a2a4a b84468 e0708c f8a4b4 ffd4da', sun='c05c0c ee9a1c ffc838 ffe884 fffbe0 ffffff',
    fuzz='8a4e08 b87410 e09a20 f6c03e ffe07c fff4c0', black='0c0a10 1c1820 302a34 4a424e 6a606c 948a98', honey='7a3c04 a85a08 dc8c18 ffb838 ffdc80 fff6d0', robe='4a1030 721c48 a03064 cc5084 ee84a8', gem='0c6a8a 1ca4c8 50d8f0 b4f8ff ffffff', glass='3a5a68 5f8a98 92bcc6 c4e2e6 f0ffff',
    troll='1c2a26 2e443c 466258 62847a 88a89a b4ccba', stone='2e3034 46494e 62666c 82878c a4a8aa c8cac8', moss=MOSS, lamp='a84c08 e0841c ffb43c ffe07c fffbe0', green='0c4a24 14783a 24b058 60e48c b8ffd0', spiral='2a1408 4a2410 744018 a06428 c88e44 e8bc74 fce6b0', plum='1a0c18 34162c 562444 7c3a60 a45a80 d08cac', slime='1c5a20 2c7a2c 50b048 8ce078 ccffb0 f4fff0', skin='3a2e3c 5a4856 80687a a68c98 ccb4b4 ecdcd0', ivory=IVORY).items()}
def ring(n, r, cx=16, cy=16, off=0.):
    for i in range(n): g = i * w / n + off; yield g, cx + r * S(g), cy - r * C(g)

# ---- Rollo
def court():
    a = Icon(); a.limb([(2, 27), (8, 22)], [1, 3], T['straw']); a.limb([(4, 30), (11, 26)], [1, 2.6], T['straw'], t=-1); a.limb([(1, 20), (7, 17)], [1, 2.4], T['straw'], t=.6); a.ball(18.6, 14, 12, 11.6, T['clay'], grain=2, contrast=4.2)
    a.limb([(9, 8), (14, 13), (22, 14), (30, 11)], 1.8, T['white'], t=.3); a.limb([(12, 23.4), (16, 19), (23, 19), (28.4, 21)], 1.6, T['clay'], t=-2, edge=0); return a.dots([(13, 18), (20, 8), (25, 17), (17, 22)], T['straw'], 4)
def polished():
    a = Icon(); a.poly([(15.6, 2), (8, 6), (3.6, 14), (4, 23), (9, 29), (15.6, 30)], T['shell'], bulge=8, contrast=5); a.poly([(16.6, 2), (24, 6), (28.4, 14), (28, 23), (23, 29), (16.6, 30)], T['shell'], bulge=8, contrast=5, t=.4)
    for m in (-1, 1):
        for x in (4.4, 8.4): a.limb([(16 + m * x, 7 + x * .3), (16 + m * x * 1.1, 26 - x * .3)], 1, T['shell'], t=-1.6, edge=0)
    return a.limb([(8, 10), (6.6, 15), (7, 19)], 1.6, T['white'], t=.6, edge=0)
def clay():
    a = Icon(); a.ball(10, 21, 8, 7, T['clay'], grain=1.6, t=-.4); a.ball(22, 22, 7.4, 6.6, T['clay'], grain=1.6); a.ball(16, 12, 8.6, 7.6, T['clay'], grain=1.6, t=.5)
    for p in (((9, 9), (13, 12)), ((18, 15), (22, 13)), ((6, 20), (10, 23)), ((20, 23), (25, 21))): a.limb(p, 1.3, T['straw'], t=.4)
    return a
def headband():
    a = Icon(); a.limb([(24, 15), (28, 21), (26, 29)], [3.4, 4, 3], T['red'], t=-.4); a.limb([(23, 16), (22, 23), (18, 28)], [3.4, 4, 3], T['red']); a.ball(14, 12, 12, 8, T['white'], contrast=3); a.ball(14, 10.4, 8.4, 4.4, T['black'], t=-.6)
    a.limb([(3, 14.4), (8, 18), (14, 19), (20, 18), (25, 14.4)], 2.2, T['red'], t=.3); a.ball(24, 14.6, 3, 3, T['red'], t=.8); a.poly([(14, 21.6), (16.4, 25), (14, 28), (11.6, 25)], T['gem'], bulge=2); return a
def backhand():
    a = Icon(); a.limb([(3, 29), (13, 19)], 4.4, T['wood'], grain=1.4)
    for k in range(3): a.limb([(3.6 + k * 2.4, 26 - k * 2.4), (6.4 + k * 2.4, 28.4 - k * 2.4)], 1.4, T['red'])
    a.ball(20.6, 11.4, 10.6, 9, T['shell'], turn=-45, contrast=4.6)
    a.ball(20.6, 11.4, 7.6, 6.2, T['black'], turn=-45, t=-.4)
    for k in range(-3, 4): a.limb([(20.6 + k * 2 - 4, 11.4 + k * 2 + 4) if abs(k) < 3 else (20.6 + k * 2 - 1.6, 11.4 + k * 2 + 1.6), (20.6 + k * 2 + 4, 11.4 + k * 2 - 4) if abs(k) < 3 else (20.6 + k * 2 + 1.6, 11.4 + k * 2 - 1.6)], .9, T['white'], edge=0)
    for k in (-2, 0, 2): a.limb([(20.6 + k * 1.7 - 5, 11.4 - k * 1.7 - 5), (20.6 + k * 1.7 + 5, 11.4 - k * 1.7 + 5)], .9, T['white'], t=-.8, edge=0)
    for x, y in ((27, 3.6), (30, 8), (22, 2)): a.limb([(x - .6, y + .6), (x + 1, y - 1)], [2.4, 1], T['ivory'])
    return a
def orange():
    a = Icon(); a.ball(11, 12, 9, 9, T['orange'], grain=1, contrast=4); a.limb([(11, 4), (13, 1.6)], 2, T['wood']); a.ball(17, 3.4, 3.6, 1.8, T['leaf'], turn=-15); a.poly([(5, 21), (30, 17), (29, 24), (22, 29.6), (12, 29)], T['orange'], bulge=3, t=-.4); a.poly([(7.4, 21.4), (28, 18.4), (26.6, 23), (21, 26.8), (13, 26.4)], T['orange'], bulge=3, t=1.4, contrast=2)
    for x in (11.6, 17, 22.6): a.limb([(17.6, 20.4), (x, 26)], 1, T['white'], edge=0)
    return a

# ---- Helia
def sunplace():
    a = Icon()
    for g, x, y in ring(12, 11): a.limb([(16 + 7 * S(g), 16 - 7 * C(g)), (16 + 14.4 * S(g), 16 - 14.4 * C(g))], [4.4, 1.4] if round(g / w * 12) % 2 == 0 else [3, .8], T['petal'], t=.5)
    a.ball(16, 16, 9, 9, T['sun'], contrast=3.4); a.ball(16, 16, 5.6, 5.6, T['seed'], t=.4)
    for g, x, y in ring(6, 3): a.ball(x, y, .9, .9, T['seed'], t=3, edge=0)
    return a.limb([(10.4, 12), (13, 9.4)], 1.4, T['white'], edge=0, t=1)
def sunpetal():
    a = Icon(); a.poly([(4, 29), (5, 17), (11, 7), (20, 2), (28, 3), (29, 12), (24, 21), (15, 27)], T['petal'], bulge=7, contrast=4.4, grain=.6); a.limb([(5, 28), (13, 18), (26, 5)], [2, 1.6, .8], T['petal'], t=-1.6, edge=0); a.limb([(10, 21), (11, 13)], .9, T['petal'], t=-1, edge=0); a.limb([(15, 16), (23, 15)], .9, T['petal'], t=-1, edge=0); return a.limb([(3, 30), (7, 26)], [3, 2], T['leaf'])
def seed():
    a = Icon()
    for x, y, r, s in ((10, 20, -24, 1), (22, 18, 20, 1.05), (16, 9, 4, .8)): a.ball(x, y, 5 * s, 9 * s, T['seed'], turn=r, contrast=4); [a.limb([(x + k * 2 - S(math.radians(r)) * -5 * s, y - 6 * s), (x + k * 2.2 + S(math.radians(r)) * -5 * s, y + 6 * s)], .9, T['ivory'], edge=0, t=-.4) for k in (-1, 0, 1)]
    return a.dots([(8, 3), (26, 6), (4, 9), (28, 29)], T['lamp'], 4)
def fan():
    a = Icon()
    for i in range(7): g = math.radians(-66 + 22 * i); a.poly([(16, 28), (16 + 23 * S(g - .19), 28 - 23 * C(g - .19)), (16 + 25 * S(g), 28 - 25 * C(g)), (16 + 23 * S(g + .19), 28 - 23 * C(g + .19))], T['pink'] if i % 2 else T['petal'], bulge=3, t=.1 * i)
    for i in range(8): g = math.radians(-77 + 22 * i); a.limb([(16, 28), (16 + 24 * S(g), 28 - 24 * C(g))], [1.6, 1], T['gold'], t=.2)
    a.ball(16, 27.4, 3, 2.8, T['gold'], t=1); return a.ball(16, 27.4, 1.2, 1.2, T['gem'], t=.4, edge=0)
def sunray():
    a = Icon(); a.limb([(3, 29), (9, 23)], 3.6, T['leaf']); a.poly([(11, 24), (8, 20), (25, 5), (30, 2), (27, 7), (14, 23)], T['sun'], bulge=4, contrast=3.6); a.limb([(11, 21.4), (27, 4.6)], 1, T['petal'], t=-.6, edge=0)
    for g, x, y in ring(9, 4.6, 10.6, 21.4): a.limb([(10.6 + 2.4 * S(g), 21.4 - 2.4 * C(g)), (10.6 + 6.6 * S(g), 21.4 - 6.6 * C(g))], [3, 1.4], T['petal'], t=.3)
    a.ball(10.6, 21.4, 3.4, 3.4, T['seed'], t=.4); return a.dots([(9, 20), (11, 21), (12, 23), (10, 23)], T['seed'], 4)
def sunscreen():
    a = Icon(); a.poly([(9, 10), (23, 10), (25, 15), (25, 28), (22, 30), (10, 30), (7, 28), (7, 15)], T['honey'], bulge=5, t=.6, contrast=3); a.poly([(11, 3), (21, 3), (22, 10), (10, 10)], T['white'], bulge=3); a.poly([(8, 16), (24, 16), (24, 26), (8, 26)], T['white'], bulge=2, t=.5)
    for g, x, y in ring(8, 4, 16, 21): a.limb([(16, 21), (16 + 4.6 * S(g), 21 - 4.6 * C(g))], 1, T['petal'], edge=0)
    a.ball(16, 21, 2.4, 2.4, T['orange'], t=.4); return a.ball(25, 7, 3.4, 2.4, T['white'], turn=30)

# ---- Beatrix
def bee(a, x, y, s, r=0.):
    for m in (-1, 1): a.ball(x - 1 * s + m * 1.6 * s, y - 4.4 * s, 2 * s, 3.4 * s, T['glass'], turn=m * 24, t=.8)
    a.ball(x, y, 5.4 * s, 3.8 * s, T['fuzz'], turn=r, contrast=4)
    for k in (-.1, .5): a.limb([(x + k * 5 * s, y - 3 * s), (x + k * 5 * s + .4, y + 3 * s)], 1.7 * s, T['black'], t=-.4, edge=0)
    a.ball(x - 4.2 * s, y - .4 * s, 2.5 * s, 2.4 * s, T['black'], t=.3); a.dots([(round(x - 5 * s), round(y - 1 * s))], T['white'], 3)
def yourself():
    a = Icon(); a.poly([(16, 15), (22, 18), (22, 25), (16, 28.6), (10, 25), (10, 18)], T['honey'], bulge=4, contrast=4); a.ball(16, 22, 2.6, 3, T['honey'], t=-2); bee(a, 9, 11, 1.1, -12); bee(a, 24, 9, .9, 10); bee(a, 25, 26, .75); return a
def fuzz():
    a = Icon()
    for g, x, y in ring(18, 9, 16, 17): a.limb([(x, y), (16 + 13.6 * S(g + .2), 17 - 12.6 * C(g + .2))], [4, 1], T['fuzz'], t=-.3 + .5 * (round(g * 3) % 2))
    a.ball(16, 17, 10, 9.4, T['fuzz'], grain=2, contrast=4); a.limb([(7, 14), (14, 11), (25, 13)], 3, T['black'], t=.2); a.limb([(7, 21), (16, 19), (25, 21)], 3, T['black'], t=.2); return a
def jelly():
    a = Icon(); a.poly([(8, 9), (24, 9), (28, 15), (27, 27), (22, 30), (10, 30), (5, 27), (4, 15)], T['glass'], bulge=5); a.poly([(7, 15), (25, 15), (25, 26), (21, 28.4), (11, 28.4), (7, 26)], T['honey'], bulge=5, t=.8, contrast=4); a.poly([(7, 4), (25, 4), (25, 9.6), (7, 9.6)], T['robe'], bulge=3)
    for x in (10, 14, 18, 22): a.limb([(x, 9), (x + .4, 12)], [3, 1.6], T['robe'], t=.4)
    a.poly([(12, 23), (11.4, 18.6), (14, 20.6), (16, 17.6), (18, 20.6), (20.6, 18.6), (20, 23)], T['gold'], bulge=1.6, t=.8); return a
def stinger():
    a = Icon(); a.limb([(7, 8), (12, 17), (19, 23), (29, 29)], [9, 7, 4.4, 1], T['black'], contrast=4.4); a.limb([(8, 10), (14, 18), (21, 23)], [1.8, 1.4, .8], T['white'], edge=0, t=-.6); a.ball(7.6, 7.6, 5.6, 5, T['fuzz'], t=.4, grain=1.6); a.limb([(3, 11.6), (8, 13.6), (12.6, 10.6)], 2.4, T['gold'], t=.4); a.ball(8.2, 13, 1.7, 1.7, T['gem']); return a.limb([(28, 23), (27, 26)], [1, 2.4], T['slime'])
def knees():
    a = Icon(); a.limb([(4, 28), (10, 22)], 3.8, T['black']); a.limb([(5.6, 29), (3, 26.4)], 2, T['fuzz']); a.poly([(11, 24), (8, 21), (14, 12), (22, 6), (30, 2), (26, 10), (19, 18)], T['honey'], bulge=4, contrast=4.6); a.limb([(12, 20), (20, 12), (28, 4)], [2, 1.4, .8], T['black'], t=-.2, edge=0)
    for k in range(3): a.limb([(13.6 + k * 3.6, 21 - k * 4), (10.6 + k * 4, 17.4 - k * 3.6)], 1.3, T['black'], edge=0)
    a.limb([(6, 18), (10.6, 21.6), (14.6, 26.6)], 3.4, T['gold']); return a.ball(10.4, 21.6, 2, 2, T['gem'])
def toast():
    a = Icon(); a.poly([(4, 9), (9, 4), (22, 4), (27, 9), (26, 16), (25, 28), (7, 29), (6, 16)], T['orange'], bulge=3, t=-1, grain=1); a.poly([(7, 10), (10, 7), (21, 7), (24, 10), (23, 16), (22.4, 25.6), (9.4, 26.4), (9, 16)], T['ivory'], bulge=2, grain=1); a.poly([(9, 12), (15, 9), (22, 12), (21, 18), (20, 23), (17, 19), (14, 24), (11.6, 18)], T['honey'], bulge=3, t=.6, contrast=4)
    a.limb([(20, 21), (20, 29)], [2.6, 2], T['honey'], t=.4); bee(a, 25, 7, .62); return a

# ---- Tollbert
def walkoff():
    a = Icon(); a.poly([(9, 2), (19, 2), (19, 15), (24, 20), (30, 22), (30, 28), (7, 28), (7, 18)], T['troll'], bulge=6, grain=1.2, contrast=4); a.limb([(8.4, 8), (19, 9.6)], 4, T['white']); a.limb([(8, 13), (19, 12)], 3.4, T['white'], t=-.5); a.limb([(9, 16), (18, 8)], 2, T['white'], t=.6)
    for x in (23, 26, 29): a.ball(x, 26, 1.7, 2.2, T['ivory'])
    a.ball(25.6, 8, 5.2, 5.2, T['green']); a.limb([(25.6, 5), (25.6, 11)], 2, T['white'], edge=0, t=1); return a.limb([(22.6, 8), (28.6, 8)], 2, T['white'], edge=0, t=1)
def hide():
    a = Icon(); a.poly([(3, 5), (9, 8), (16, 5), (23, 8), (29, 4), (27, 12), (29, 21), (24, 24), (22, 30), (16, 26), (10, 30), (7, 24), (3, 22), (5, 13)], T['troll'], bulge=5, grain=2, contrast=4)
    for x, y, r in ((11, 13, 2), (20, 17, 2.4), (14, 21, 1.5), (22, 11, 1.4)): a.ball(x, y, r, r, T['moss'], t=.5)
    return a.limb([(4, 21), (9, 23.6), (11, 28)], [2, 2.6, 1.4], T['moss'])
def bridgestone():
    a = Icon(); a.poly([(3, 12), (17, 5), (30, 9), (28.4, 23), (16, 29), (5, 24)], T['stone'], bulge=5, grain=1.6, contrast=4); a.limb([(3.6, 12.6), (15.6, 16.6), (29.6, 9.8)], 1, T['stone'], t=2, edge=0); a.limb([(15.6, 16.6), (16, 28.4)], 1, T['stone'], t=-2, edge=0); a.poly([(4, 11), (16, 4.4), (21, 6), (13, 12), (9, 17), (5.6, 15)], T['moss'], bulge=3, grain=1)
    a.limb([(8, 15), (8.6, 21)], [3, 1], T['moss']); a.limb([(20, 20), (23, 17), (25, 21)], 1.2, T['stone'], t=-2.2, edge=0); return a
def tollbox():
    a = Icon(); a.poly([(4, 12), (28, 12), (28, 29), (4, 29)], T['wood'], bulge=4, grain=1.4); a.poly([(5, 6), (27, 6), (29.4, 13), (2.6, 13)], T['wood'], bulge=3, t=.6, grain=1); a.limb([(4, 20.6), (28, 20.6)], 2.4, T['iron'])
    for x in (7, 25): a.limb([(x, 6.6), (x, 28.6)], 2.6, T['iron'], t=.2)
    a.limb([(12, 9.4), (20, 9.4)], 1.8, T['black'], t=-1); a.ball(16, 4, 3.6, 3.4, T['gold'], t=.4); a.ball(16, 20.6, 3.4, 3.6, T['gold']); return a.limb([(16, 20), (16, 22.4)], 1.3, T['black'], t=-1, edge=0)
def trespass():
    a = Icon(); a.limb([(4, 30), (19, 13)], 3.4, T['wood'], grain=1.2); a.poly([(9, 3), (29, 1.6), (31, 15), (23, 17.6), (11, 16)], T['wood'], bulge=3, t=.5, grain=1.2); a.poly([(11.4, 5.2), (27.4, 4), (28.8, 13.4), (12.6, 14)], T['white'], bulge=2, t=-.2)
    for k in range(3): a.limb([(15 + k * 4, 6.6 - k * .2), (15.6 + k * 4, 12)], 1.6, T['black'], edge=0)
    a.limb([(13.4, 9.6), (27, 8.8)], 1.5, T['red'], edge=0, t=.3)
    for x, y in ((10.4, 4.4), (29, 3)): a.ball(x, y, 1.3, 1.3, T['iron'], t=1)
    a.limb([(7.4, 26), (10.4, 23)], 4.2, T['moss']); return a
def lantern():
    a = Icon(); a.limb([(11, 7), (11, 2.6), (16, 1.4), (21, 2.6), (21, 7)], 1.7, T['iron']); a.poly([(8, 7), (24, 7), (26, 11), (6, 11)], T['iron'], bulge=2.6); a.poly([(8, 11), (24, 11), (24, 26), (8, 26)], T['lamp'], bulge=6, t=.6, contrast=4); a.poly([(16, 13), (19.4, 19), (18.4, 24), (13.6, 24), (12.6, 19)], T['sun'], bulge=3, t=1)
    for x in (8, 24): a.limb([(x, 11), (x, 26)], 2, T['iron'])
    a.limb([(8.6, 18.6), (23.4, 18.6)], 1, T['iron'], edge=0); a.poly([(6, 25.6), (26, 25.6), (27, 30), (5, 30)], T['iron'], bulge=2.6); return a

# ---- Escargoliath
def coil(a, cx, cy, r, main, line, turns=2.2, off=0.):
    a.ball(cx, cy, r, r * .96, T[main], contrast=4.6, grain=.6); pts = [(cx + r * .9 * (1 - u) * S(off + u * w * turns), cy - r * .9 * (1 - u) * C(off + u * w * turns)) for u in [i / 30 for i in range(30)]]; a.limb(pts, [1.9, 1.5, 1], T[line], t=-.3, edge=0); return a.limb([(cx - r * .55, cy - r * .5), (cx - r * .2, cy - r * .76)], 1.3, T['white'], edge=0, t=.4)
def slippery():
    a = Icon(); a.poly([(16, 2), (30.4, 27), (29, 29.6), (3, 29.6), (1.6, 27)], T['gold'], bulge=3, t=.4, contrast=2.6); a.poly([(16, 6.4), (26.6, 26.4), (5.4, 26.4)], T['white'], bulge=2, t=-.4); coil(a, 17.6, 18.6, 4.4, 'spiral', 'plum', 1.4); a.limb([(9.4, 24.2), (23, 24.2)], [1.6, 2.4], T['skin']); a.limb([(11, 23.6), (9.6, 18.4)], 1.5, T['skin']); a.limb([(5, 29), (10, 28.6), (19, 29)], [2, 2.6, 2], T['slime']); return a.limb([(8, 29), (8, 31)], 1.8, T['slime'])
def spiral(): return coil(Icon(), 16, 16, 13.6, 'spiral', 'plum', 2.6, 2)
def doom():
    a = Icon(); a.poly([(3, 24), (6, 13), (12, 6), (20, 5), (27, 12), (29.6, 24), (24, 29.4), (8, 29.4)], T['slime'], bulge=8, t=.2, contrast=4.4); a.ball(12, 15, 2.8, 3.4, T['slime'], t=-1.6); a.ball(21, 15, 2.8, 3.4, T['slime'], t=-1.6); a.limb([(12, 23), (16.6, 21), (21, 23)], 1.6, T['slime'], t=-2, edge=0); return a.limb([(8, 12), (11, 8.6), (15, 7.4)], 1.5, T['white'], edge=0, t=.6)
def stalk():
    a = Icon(); a.limb([(5, 30), (9, 22), (17, 17), (20, 12)], [6, 5, 4, 4.4], T['skin'], grain=1.2, contrast=4); a.ball(21, 9, 7.6, 7, T['ivory'], contrast=3); a.ball(23, 9, 4.6, 4.8, T['slime']); a.ball(23.8, 9, 1.5, 3, T['black'], t=-1, edge=0); a.limb([(13.6, 6), (18, 2.4), (25, 2), (29, 5)], [2, 3, 2.6], T['skin'], t=-.2); return a.dots([(21, 7)], T['white'], 4)
def mail():
    a = Icon(); a.limb([(3, 30), (15, 16)], 3.4, T['wood'], grain=1.2); a.limb([(4.6, 28), (8, 24)], 4.2, T['plum']); coil(a, 20, 12, 10, 'spiral', 'plum', 2.2, 1)
    for g, x, y in ring(7, 10, 20, 12, .4): a.limb([(x, y), (20 + 13 * S(g), 12 - 12.4 * C(g))], [3, 1], T['ivory'])
    return a
def butter():
    a = Icon(); a.ball(16, 23, 14.6, 6.6, T['white'], t=.2); a.ball(16, 22, 11.4, 4.4, T['honey'], t=1); coil(a, 11.6, 16.6, 5.6, 'spiral', 'plum', 1.5); coil(a, 21, 17.4, 5, 'spiral', 'plum', 1.5, 2); a.poly([(12.4, 9.6), (18, 7.6), (21, 11), (15.4, 13)], T['petal'], bulge=2, t=1.2)
    for p in ((8, 23), (14, 24), (18, 23.6), (25, 23)): a.limb([p, (p[0] + 1.4, p[1] - 1)], 1.2, T['leaf'], edge=0)
    for x in (9, 23): a.limb([(x, 9), (x + 1.4, 6), (x, 3.6), (x + 1, 1.6)], [1.5, 1.2, .8], T['glass'], edge=0, t=.6)
    return a

# ---------------------------------------------------------------- armour
COURT = dict(shell=M('0a1420 12283a 1c4458 2a6a78 46988e 7cc8a4 c4f0c8'), rim=M('1a0c2a 30164a 4e2470 74409a a06cc0'), horn=M('14141c 26262e 42424c 6a6a72 9a9a9c ccccc4', 'horn'), band=M('a8a8b0 d0d0d6 f0f0f4 ffffff', 'fur'), red=M('7c1a20 ab2c2c d14c3e ec7c62', 'fur'), leg=M('0e0e14 1c1c26 30303c 4a4a58 6c6c7a', 'bark'), clay=M('4a2010 6e3418 964c24 bc6a38 d88e58', 'leaf'))
def athlete():
    a = frame(COURT)
    a.box('head', [-4.9, 28.6, -4.9], [9.8, 2, 9.8], 'band'); a.box('head', [-5.1, 29.2, -5.1], [10.2, .8, 10.2], 'red'); a.body('head', [(0, 31.6, -4.6, 7, 3.4), (0, 31.8, -2, 9.8, 4.6), (0, 31.6, 2, 9.8, 4.6), (0, 31, 4.8, 7.4, 3.4)], 'shell'); a.box('head', [-.5, 33.6, -2], [1, .8, 6], 'rim')
    a.horn('head', arc((0, 32.6, -4.4), (0, .8, -1), (0, 1, .5), 6, 1.7), 2.4, .8, 'horn'); a.horn('head', arc((3.6, 33, -3), (.5, 1, -.3), (-.2, 1, .5), 3, 1.3), 1.2, .5, 'horn', both=True)
    for m in (1, -1): a.body('body', [(2.5 * m, 20, 3, 5, 9), (2.6 * m, 18.6, 4.6, 4.6, 11), (2 * m, 17, 5.8, 2.6, 7)], 'shell', t=.2); a.box('body', [2.4 * m - 2, 14.4, -3.6], [4, 9.4, .9], 'shell', [0, 0, 3 * m], t=.3)
    a.box('body', [-.5, 13.4, 4], [1, 10.4, 2.4], 'rim'); a.box('body', [-4.5, 23.2, -3.3], [9, 1.2, 6.6], 'rim')
    a.round(a.bar, 'arm_{s}', (6.2, 24.2, 3.3), (6.2, 24.2, -3.3), 7, 3.4, 'shell', 0, t=.4); a.box('arm_{s}', [3.4, 22.8, -3.5], [6, .8, 7], 'rim', [0, 0, -12]); a.box('arm_{s}', [2.9, 14.4, -3.1], [6.2, 2.2, 6.2], 'band'); a.box('arm_{s}', [2.8, 15.1, -3.2], [6.4, .8, 6.4], 'red')
    a.box('waist', [-4.9, 11.6, -2.9], [9.8, 1.6, 5.8], 'rim'); a.box('leg_{s}', [-.9, 5.6, -3], [5.6, 2, 6], 'band'); a.box('leg_{s}', [-1, 6.2, -3.1], [5.8, .8, 6.2], 'red'); a.box('boot_{s}', [-.8, 3, -3.4], [5.4, 3.6, 1.4], 'shell')
    for q in (-.4, 1.9, 4.2): a.horn('boot_{s}', [(q, 1, -2.6), (q, .6, -4.8)], 1.3, .6, 'horn')
    return a
def athlete_hat():
    a = Icon(); a.poly([(4, 18), (6, 10), (12, 6), (20, 6), (26, 10), (28, 18), (16, 21)], tone(COURT, 'shell'), bulge=6, contrast=4.6); a.limb([(16, 8), (17, 3), (21, .8)], [4, 2.6, 1], tone(COURT, 'horn')); a.limb([(3.6, 19), (10, 21.4), (22, 21.4), (28.4, 19)], 5, tone(COURT, 'band')); a.limb([(3.6, 19.4), (10, 21.8), (22, 21.8), (28.4, 19.4)], 1.9, tone(COURT, 'red')); a.limb([(5, 23), (5.6, 29)], [3.4, 2], tone(COURT, 'shell')); return a.limb([(27, 23), (26.4, 29)], [3.4, 2], tone(COURT, 'shell'))
SUNNY = dict(petal=M('9a4a04 cc7808 f4a81c ffd044 ffec88 fffad0', 'leaf'), seed=M('1c0e08 321a0e 4c2a16 6c4020 92602e', 'scale'), leaf=M('14341a 225428 38783a 589e52 86c478 b8e4a4', 'leaf'), stem=M('1a2c10 2c4a1a 447028 62963a 8cbc5a', 'bark'), gold=M(GOLD), glow=M('e08a14 ffbe38 ffe27a fff6c4 ffffff', 'glow'))
def radiant():
    a = frame(SUNNY)
    for n, r, l, z, t, o in ((14, 4.6, 6, 1.6, 0, 0), (14, 4.4, 4.4, .8, .7, 12.9)):
        for i in range(n): a.box('head', [-1.3, 28 + r, z], [2.6, l, .7], 'petal', [14, 0, 360 * i / n + o], (0, 28, z), t=t) if abs((360 * i / n + o + 180) % 360 - 180) < 125 else None
    a.box('head', [-4.9, 30.4, -4.9], [9.8, 1.8, 9.8], 'gold')
    for i in range(5): a.horn('head', [((i - 2) * 1.9, 31.6, -4.7), ((i - 2) * 2.3, 35.6 - abs(i - 2) * .8, -5)], 1.3, .5, 'gold', t=.3)
    a.box('head', [-1, 31, -5.6], [2, 2, 1], 'glow', [0, 0, 45])
    a.round(a.bar, 'body', (0, 19.4, -2.4), (0, 19.4, -4), 6, 6, 'seed', 0)
    for i in range(12): a.box('body', [-.9, 22.2, -3.6], [1.8, 2.6, .7], 'petal', [0, 0, 30 * i], (0, 19.4, -3.6), t=.3 * (i % 2))
    for g, p in around(11, 4.9, 24.6, .3, 3.5): a.lock('body', p, 3.4, 4, 'leaf', [-40, math.degrees(g) + 180, 0], t=.3)
    for i in range(3): a.leaves('arm_{s}', [3 - .2 * i, 23.4 - i * 2.1, -3.5], [7 - i * .3, 2.8, 7], 'petal' if i == 1 else 'leaf', [0, 0, -14], .3 * i)
    a.box('arm_{s}', [2.9, 14.4, -3.1], [6.2, 1.8, 6.2], 'gold'); a.box('waist', [-4.9, 11.8, -2.9], [9.8, 1.4, 5.8], 'gold')
    for k, (r, y, l, mat) in enumerate(((5, 12, 7.4, 'leaf'), (4.6, 12.4, 5.4, 'petal'))):
        for g, p in around(10, r, y, k * .31, r * .66): a.lock('waist', p, 3.8, l, mat, [-18 + 4 * k, math.degrees(g) + 180, 0], t=.2)
    for g, p in around(6, 2.9, 7.6, .3): a.lock('boot_{s}', (1.9 + p[0], p[1], p[2]), 3.2, 3.2, 'petal', [-26, math.degrees(g) + 180, 0], t=.3)
    return a
def sun_crown():
    a = Icon()
    for i in range(11): g = math.radians(-110 + 22 * i); a.limb([(16 + 7 * S(g), 18 - 7 * C(g)), (16 + 15 * S(g), 18 - 15 * C(g))], [5, 2], tone(SUNNY, 'petal'), t=.4 * (i % 2))
    a.poly([(7, 17), (9, 11), (16, 8.6), (23, 11), (25, 17), (25, 24), (7, 24)], tone(SUNNY, 'seed'), bulge=5, grain=1.4); a.limb([(6, 22.6), (16, 25), (26, 22.6)], 3.6, tone(SUNNY, 'gold')); a.ball(16, 24.2, 2, 2, tone(SUNNY, 'glow')); return a.limb([(7, 26), (8, 30)], [3, 1.6], tone(SUNNY, 'leaf')).limb([(25, 26), (24, 30)], [3, 1.6], tone(SUNNY, 'leaf'))
HIVE = dict(fur=M('8a4e08 b87410 e09a20 f6c03e ffe07c fff4c0', 'fur'), black=M('0c0a10 1c1820 302a34 4a424e 6a606c', 'fur'), robe=M('4a1030 721c48 a03064 cc5084 ee84a8', 'fur'), ermine=M('a8a0a8 d0c8d0 f0ecf0 ffffff', 'fur'), gold=M(GOLD), gem=M('0c6a8a 1ca4c8 50d8f0 b4f8ff', 'glow'), wing=M('6a9ab0 9ac8d8 c8e8f0 eefcff', 'web'), horn=M('0c0a10 1c1820 302a34 4a424e', 'horn'))
def majesty():
    a = frame(HIVE)
    a.box('head', [-4.9, 30.6, -4.9], [9.8, 2.2, 9.8], 'gold'); a.box('head', [-4.6, 29.4, -4.6], [9.2, 3.8, 9.2], 'fur', t=-.2)
    for g, p in around(8, 4.9, 32.4): a.horn('head', [p, (p[0] * 1.1, 35.6 if round(g / .785) % 2 else 34.4, p[2] * 1.1)], 1.7, .7, 'gold', t=.4)
    a.box('head', [-1, 31, -5.7], [2, 2, 1], 'gem', [0, 0, 45]); a.horn('head', arc((2, 33, -3.6), (.5, 1, -.4), (.8, .2, -1), 4, 1.8), .9, .6, 'horn', both=True); a.box('head', [4.6, 37.4, -8.6], [1.9, 1.9, 1.9], 'fur', [20, 30, 0], both=True)
    a.leaves('body', [-5, 22.4, -3.6], [10, 3, 7.2], 'ermine')
    for x in (-3, 0, 3): a.box('body', [x - .35, 23, -3.9], [.7, 1.3, .7], 'black')
    for y in (14.2, 18): a.box('body', [-4.4, y, -3], [8.8, 2, 6], 'black')
    a.box('body', [-1.1, 20.6, -4], [2.2, 2.2, 1.2], 'gem', [0, 0, 45]); a.box('body', [-4.2, 3.6, 2.8], [8.4, 20, .8], 'robe', [7, 0, 0], (0, 23.6, 2.8)); a.box('body', [-4.3, 2.8, 2.6], [8.6, 1.6, 1.2], 'ermine', [7, 0, 0], (0, 23.6, 2.8))
    for m in (1, -1): a.box('body', [(.8 if m > 0 else -7.8), 18.6, 4], [7, 4.6, .4], 'wing', [0, -24 * m, 18 * m], (.8 * m, 20.6, 4), rays=4); a.box('body', [(.8 if m > 0 else -6), 15.6, 4.2], [5.2, 3.4, .4], 'wing', [0, -24 * m, -8 * m], (.8 * m, 17, 4.2), t=-.3, rays=3)
    a.leaves('arm_{s}', [3.2, 22, -3.5], [6.8, 3.6, 7], 'fur', [0, 0, -12], .3); a.box('arm_{s}', [2.9, 17.6, -3.1], [6.2, 1.6, 6.2], 'black'); a.leaves('arm_{s}', [2.8, 13.6, -3.3], [6.4, 2.4, 6.4], 'ermine')
    a.box('waist', [-4.9, 11.6, -2.9], [9.8, 1.6, 5.8], 'gold'); a.box('waist', [-1, 11.4, -3.6], [2, 2, 1], 'gem', [0, 0, 45])
    for g, p in around(9, 4.6, 11.8, .2, 3): a.lock('waist', p, 3.4, 4.6, 'black' if round(g / .698) % 2 else 'fur', [-20, math.degrees(g) + 180, 0])
    a.leaves('boot_{s}', [-1.5, 5, -3.4], [6.8, 2.8, 6.8], 'ermine'); a.box('boot_{s}', [-1, 2.2, -3], [5.8, 1.2, 5.9], 'black'); return a
def bee_crown():
    a = Icon(); a.poly([(5, 16), (27, 16), (28, 27), (16, 30), (4, 27)], tone(HIVE, 'fur'), bulge=5, grain=1.2); a.limb([(5, 24), (16, 26.6), (27, 24)], 2.6, tone(HIVE, 'black')); a.poly([(4, 18), (3.6, 8), (9, 12), (16, 5.6), (23, 12), (28.4, 8), (28, 18), (16, 20.4)], tone(HIVE, 'gold'), bulge=4, t=.3); a.ball(16, 15, 2.4, 2.6, tone(HIVE, 'gem'))
    for m in (-1, 1): a.limb([(16 + m * 5, 9), (16 + m * 7, 4), (16 + m * 11, 2)], 1.4, tone(HIVE, 'black')); a.ball(16 + m * 12, 2.6, 2, 2, tone(HIVE, 'fur'), t=.6)
    return a
TROLL = dict(skin=M('1c2a26 2e443c 466258 62847a 88a89a b4ccba', 'scale'), moss=M(MOSS, 'leaf'), stone=M('2e3034 46494e 62666c 82878c a4a8aa c8cac8'), brick=M('3a3230 544a46 72665e 94867a b6a898'), hide=M('24140c 3e2618 5e3e26 82583a a87c54', 'fur'), wood=M(WOOD, 'bark'), tusk=M(IVORY, 'horn'), lamp=M('d8780c ffae2c ffdc6c fff8c8', 'glow'), iron=M('1c1e24 32363e 50565e 787e84', 'horn'), gold=M(GOLD))
def troll():
    a = frame(TROLL)
    for i in range(7): g = math.radians(-78 + 26 * i); a.box('head', [-1.9, 32.2, -5.2], [3.8, 2.6, 10.4], 'stone' if i % 2 else 'brick', [0, 0, -math.degrees(g)], (0, 28, 0), t=.2 * (i % 3))
    for x in (-3.4, 0, 3.4): a.box('head', [x - .7, 34.4 - abs(x) * .22, -5], [1.4, 2.4, 1.4], 'stone', t=.5); a.box('head', [x - .7, 34.4 - abs(x) * .22, 3.6], [1.4, 2.4, 1.4], 'stone', t=.5)
    for z in (-5.1, 3.5): a.box('head', [-5, 36, z], [10, 1, 1.6], 'wood', t=.4)
    a.leaves('head', [-5.6, 33, -3], [5, 2, 5], 'moss', [0, 0, 24]); a.horn('head', [(4.6, 26.4, -4.8), (5, 28.6, -5.8), (4.6, 30.4, -5.6)], 1.3, .5, 'tusk', both=True)
    for x, l in ((-5.2, 4), (5.2, 3)): a.lock('head', (x, 31, 1), 2.6, l, 'moss')
    a.box('body', [-4.6, 20.6, -3.5], [9.2, 2.4, 1], 'wood', [0, 0, -7], t=.3); a.box('body', [-4.4, 16.6, -3.4], [8.8, 2.4, 1], 'wood', [0, 0, 5]); a.box('body', [-1.4, 14, -3.9], [2.8, 9.6, .9], 'iron')
    a.box('body', [-4.6, 13.6, 2.6], [9.2, 10, 1], 'skin', t=-.2); a.bar('body', (-5, 24, 3.4), (4, 14, 3.6), 1.4, 1.4, 'wood')
    for g, p in around(8, 4.9, 24.6, .3, 3.5): a.lock('body', p, 3.2, 3.6, 'moss', [-40, math.degrees(g) + 180, 0])
    a.box('arm_{s}', [3, 22.6, -3.6], [7, 3.2, 7.2], 'stone', [0, 0, -10], t=.3); a.box('arm_{s}', [3.4, 25, -2.6], [5, 1.8, 5.2], 'brick', [0, 0, -10], t=.4); a.leaves('arm_{s}', [3.4, 24.6, -3.8], [3.6, 2, 4], 'moss', [0, 0, -10]); a.box('arm_{s}', [2.8, 14.4, -3.2], [6.4, 2.4, 6.4], 'iron')
    a.box('waist', [-4.9, 11.6, -2.9], [9.8, 1.8, 5.8], 'iron'); a.box('waist', [-1.5, 11.2, -3.8], [3, 2.6, 1.2], 'gold')
    for g, p in around(9, 4.6, 11.8, .2, 3): a.lock('waist', p, 3.6, 5.6, 'hide', [-14, math.degrees(g) + 180, 0], t=.3 * (round(g * 2) % 2))
    a.box('waist', [4.2, 7, -2.6], [2.4, 3.4, 2.4], 'lamp'); a.box('waist', [3.8, 10.2, -3], [3.2, .9, 3.2], 'iron'); a.box('waist', [3.8, 6.4, -3], [3.2, .9, 3.2], 'iron')
    a.box('boot_{s}', [-1.3, 0, -4.2], [6.4, 2.8, 7.4], 'skin'); a.box('boot_{s}', [-1.1, 5, -3.1], [6, 1.8, 6.2], 'hide')
    for q in (-.2, 1.9, 4): a.box('boot_{s}', [q - .8, 0, -5.2], [1.6, 1.6, 1.4], 'tusk', t=-.6)
    return a
def bridge_hat():
    a = Icon(); a.poly([(3, 28), (4, 17), (10, 10.4), (22, 10.4), (28, 17), (29, 28), (22.6, 28), (21.6, 21), (16, 18), (10.4, 21), (9.4, 28)], tone(TROLL, 'stone'), bulge=4, grain=1.4, contrast=4)
    for p in (((10.4, 12), (12, 18)), ((21.6, 12), (20, 18)), ((16, 10.4), (16, 17.6)), ((5, 18), (10, 21.4)), ((27, 18), (22, 21.4)), ((4, 24), (9, 25)), ((28, 24), (23, 25))): a.limb(p, 1, tone(TROLL, 'stone'), t=-2.4, edge=0)
    for x in (7, 13, 19, 25): a.limb([(x, 9.6), (x, 5)], 2.2, tone(TROLL, 'stone'), t=.6)
    a.limb([(4, 4.4), (28, 4.4)], 2.4, tone(TROLL, 'wood')); a.limb([(4, 17), (8, 12), (13, 10.6)], [3, 3.6, 2], tone(TROLL, 'moss'))
    for m in (-1, 1): a.limb([(16 + m * 5.6, 30), (16 + m * 4.6, 25.4)], [3, 1], tone(TROLL, 'tusk'))
    return a
SNAIL = dict(shell=M('2a1408 4a2410 744018 a06428 c88e44 e8bc74 fce6b0'), stripe=M('1a0c18 34162c 562444 7c3a60 a45a80'), skin=M('3a2e3c 5a4856 80687a a68c98 ccb4b4 ecdcd0', 'scale'), foot=M('5a4a3c 86705a b0987a d4c09c f0e4c4', 'scale'), eye=M('2a6a10 50a81c 90e03c d0ff88', 'glow'), dark=M('0c0709 180e11 27181a 382425'), slime=M('2c7a2c 50b048 8ce078 ccffb0', 'glow'))
def whorl(a, bone, c, r, b, n=14, turns=1.7, side=False):
    for i in range(n):
        u = i / (n - 1); g = .6 + u * w * turns; q = r * (1 - u) ** .9 * .74; d = r * (.62 * (1 - u) + .34); wd = b * (.8 + .5 * u); o = (c[0], c[1] + q * C(g), c[2] - q * S(g))
        a.box(bone, [o[0] - wd / 2, o[1] - d / 2, o[2] - d / 2], [wd, d, d], 'stripe' if i % 4 == 3 else 'shell', [-math.degrees(g), 0, 0], t=.6 - u * .5 + .3 * (i % 2))
def snail():
    a = frame(SNAIL)
    a.box('head', [-4.9, 28.6, -4.9], [9.8, 4, 9.8], 'skin', t=.2); whorl(a, 'head', (0, 34, 1.4), 5, 5)
    for m in (1, -1): a.horn('head', [(2.6 * m, 32, -4), (3.4 * m, 35, -5.4), (4 * m, 37.6, -6)], 1.6, 1.2, 'skin', t=.3); a.box('head', [4.1 * m - 1.5, 37.2, -7.8], [3, 3, 3], 'foot', t=.6); a.box('head', [4.1 * m - 1, 37.8, -8.2], [2, 1.9, .8], 'eye'); a.box('head', [4.1 * m - .4, 38, -8.5], [.8, 1.5, .6], 'dark')
    whorl(a, 'body', (0, 18.6, 5), 6.4, 5.4, 16, 1.9); a.box('body', [-3, 13.6, -3.4], [6, 9.6, .9], 'foot')
    for i in range(4): a.box('body', [-2.8, 14.4 + 2.3 * i, -3.7], [5.6, .7, .7], 'skin')
    a.box('body', [-4.6, 22.8, -3.4], [9.2, 1.8, 6.8], 'stripe')
    for m in (1, -1): whorl(a, f'arm_{"l" if m > 0 else "r"}', (6.4 * m, 23.4, 0), 4.6, 5.6, 11, 1.4)
    a.box('arm_{s}', [2.9, 14.2, -3.1], [6.2, 2, 6.2], 'stripe'); a.box('waist', [-4.9, 11.6, -2.9], [9.8, 1.6, 5.8], 'stripe')
    for g, p in around(8, 4.5, 11.8, .2, 3): a.lock('waist', p, 3.8, 4.8, 'shell', [-18, math.degrees(g) + 180, 0], t=.3 * (round(g * 1.3) % 2))
    a.box('boot_{s}', [-1.4, 0, -4.4], [6.6, 1.3, 8], 'slime'); a.box('boot_{s}', [-1.1, 1.2, -3.9], [6, 2, 7], 'foot'); a.box('boot_{s}', [-1.1, 5, -3.1], [6, 1.8, 6.2], 'stripe'); return a
def snail_hat():
    a = Icon(); a.poly([(4, 29), (4.4, 20), (9, 15), (23, 15), (27.6, 20), (28, 29), (23, 29), (22, 24), (10, 24), (9, 29)], tone(SNAIL, 'skin'), bulge=5, grain=1.2); coil(a, 17, 11, 8.6, 'spiral', 'plum', 1.9)
    for m in (-1, 1): a.limb([(16 + m * 8, 18), (16 + m * 11.4, 11)], [3.4, 2.6], tone(SNAIL, 'skin')); a.ball(16 + m * 12, 8, 3.2, 3.2, T['ivory']); a.ball(16 + m * 12, 8.2, 1.6, 1.8, tone(SNAIL, 'eye'), t=.4); a.dots([(round(16 + m * 12), 8)], T['black'], 0)
    return a

def add(G):
    G.boss('rollo', 'Rollo, the Ball Boy', L.rollo, {
        'ball_in_your_court': ('The Ball Is in Your Court', court(), 'hand'), 'polished_shell': ('Polished Shell', polished(), ''), 'well_rolled_clay': ('Well-Rolled Clay', clay(), ''), 'lucky_headband': ('Lucky Headband', headband(), 'trophy'), 'the_backhand': ('The Backhand', backhand(), 'swords'), 'half_time_orange': ('Half-Time Orange', orange(), '')},
        [('ball_in_your_court', 1, 1), ('lucky_headband', 1, 1), ('polished_shell', 4, 8), ('well_rolled_clay', 3, 6), ('minecraft:terracotta', 8, 16), ('minecraft:gold_nugget', 9, 18), ('minecraft:cactus', 2, 5), ('minecraft:emerald', 3, 7), ('the_backhand', 1, 1, .15)],
        [shaped('the_backhand', ['PSP', 'PLP', ' H '], P='polished_shell', S='minecraft:string', L='lucky_headband', H='minecraft:stick'), shapeless('half_time_orange', 'minecraft:golden_carrot', 'minecraft:sugar', 'well_rolled_clay', count=3)], {'clay_ball': ('Ball of Clay', L.ball)}, {'rollo': ['polished_shell']})
    G.boss('helia', 'Helia, Her Radiance', L.helia, {
        'place_in_the_sun': ('A Place in the Sun', sunplace(), 'hand'), 'sun_petal': ('Sun Petal', sunpetal(), ''), 'toasted_seed': ('Toasted Seed', seed(), ''), 'golden_fan': ('Her Golden Fan', fan(), 'trophy'), 'ray_of_sunshine': ('Ray of Sunshine', sunray(), 'swords'), 'sunscreen': ('Sunscreen', sunscreen(), '')},
        [('place_in_the_sun', 1, 1), ('golden_fan', 1, 1), ('sun_petal', 4, 8), ('toasted_seed', 4, 8), ('minecraft:sunflower', 3, 6), ('minecraft:glowstone_dust', 6, 12), ('minecraft:blaze_powder', 2, 4), ('minecraft:emerald', 3, 7), ('ray_of_sunshine', 1, 1, .15)],
        [shaped('ray_of_sunshine', ['P', 'F', 'S'], P='sun_petal', F='golden_fan', S='minecraft:stick'), shapeless('sunscreen', 'minecraft:glass_bottle', 'sun_petal', 'toasted_seed', 'minecraft:honeycomb', count=2)], {'sun_hedge': ('Sunflower Hedge', L.hedge)}, {'helia': ['sun_petal']})
    G.boss('beatrix', 'Queen Beatrix, Her Buzzesty', L.beatrix, {
        'bee_yourself': ('Bee Yourself', yourself(), 'hand'), 'royal_fuzz': ('Royal Fuzz', fuzz(), ''), 'royal_jelly': ('Royal Jelly', jelly(), ''), 'queens_stinger': ("The Queen's Stinger", stinger(), 'trophy'), 'the_bees_knees': ("The Bee's Knees", knees(), 'swords'), 'royal_toast': ('Royal Toast', toast(), '')},
        [('bee_yourself', 1, 1), ('queens_stinger', 1, 1), ('royal_fuzz', 4, 8), ('royal_jelly', 2, 5), ('minecraft:honeycomb', 6, 12), ('minecraft:honey_bottle', 2, 4), ('minecraft:gold_ingot', 3, 6), ('minecraft:emerald', 3, 7), ('the_bees_knees', 1, 1, .15)],
        [shaped('the_bees_knees', [' G ', ' Q ', 'FSF'], G='minecraft:gold_ingot', Q='queens_stinger', F='royal_fuzz', S='minecraft:stick'), shapeless('royal_toast', 'minecraft:bread', 'royal_jelly', 'minecraft:honeycomb', count=3)], {'royal_swarm': ('Royal Swarm', L.swarm)}, {'beatrix': ['royal_fuzz']})
    G.boss('tollbert', 'Tollbert, the Bridge Troll', L.tollbert, {
        'walk_it_off': ('Walk It Off', walkoff(), 'hand'), 'troll_hide': ('Troll Hide', hide(), ''), 'old_bridge_stone': ('Old Bridge Stone', bridgestone(), ''), 'toll_box': ('Toll Box', tollbox(), 'trophy'), 'no_trespassing': ('No Trespassing', trespass(), 'axes'), 'lantern_toss': ("Troll's Lantern", lantern(), '')},
        [('walk_it_off', 1, 1), ('toll_box', 1, 1), ('troll_hide', 4, 8), ('old_bridge_stone', 3, 6), ('minecraft:emerald', 6, 14), ('minecraft:gold_nugget', 9, 18), ('minecraft:mossy_cobblestone', 6, 12), ('minecraft:lantern', 1, 3), ('no_trespassing', 1, 1, .15)],
        [shaped('no_trespassing', ['BBB', 'BTB', ' S '], B='old_bridge_stone', T='toll_box', S='minecraft:stick'), shapeless('lantern_toss', 'minecraft:lantern', 'minecraft:gunpowder', 'troll_hide', count=3)], {'troll_lantern': ("Tollbert's Lantern", L.lantern)}, {'tollbert': ['old_bridge_stone']})
    G.boss('escargoliath', 'Escargoliath, the Slow Doom', L.escargoliath, {
        'slippery_when_wet': ('Slippery When Wet', slippery(), 'hand'), 'spiral_shell': ('Spiral Shell', spiral(), ''), 'doom_slime': ('Doom Slime', doom(), ''), 'eye_on_a_stalk': ('Eye on a Stalk', stalk(), 'trophy'), 'shell_shock': ('Shell Shock', mail(), 'axes'), 'garlic_butter': ('Garlic Butter', butter(), '')},
        [('slippery_when_wet', 1, 1), ('eye_on_a_stalk', 1, 1), ('spiral_shell', 4, 8), ('doom_slime', 3, 6), ('minecraft:slime_ball', 5, 10), ('minecraft:moss_block', 3, 6), ('minecraft:brown_mushroom', 3, 6), ('minecraft:emerald', 3, 7), ('shell_shock', 1, 1, .15)],
        [shaped('shell_shock', ['PPP', 'PEP', ' S '], P='spiral_shell', E='eye_on_a_stalk', S='minecraft:stick'), shapeless('garlic_butter', 'minecraft:bowl', 'doom_slime', 'minecraft:milk_bucket', 'minecraft:bread', count=3)], repairs={'escargoliath': ['spiral_shell']})
    def four(mats, hat, main, trim, glove=None, c=None, l=None, b=None, leg=None, shoe=None):
        t = lambda k: tone(mats, k) if k else None
        return [hat(), coat(t(main), t(trim), t(glove), c), trousers(t(leg or main), t(trim), l), shoes(t(shoe or leg or main), t(trim), b)]
    def skin(chest, sleeve, leg, shoe, belt=None, glove=None, head=None): return dict(head=head, chest=chest, sleeve=sleeve, leg=leg, shoe=shoe, belt=belt or leg, glove=glove or sleeve)
    G.armour('rollo', ("Champion's Headband", "Champion's Shell", "Champion's Shorts", "Champion's Cleats"), athlete, skin('shell', 'leg', 'leg', 'shell', 'rim', 'band'), four(COURT, athlete_hat, 'shell', 'rim', 'band', None, studs(COURT, 'band', ((10, 12), (22, 12))), studs(COURT, 'horn', ((12, 26), (15, 26), (25, 23), (28, 23)), 1.3), 'leg', 'shell'), 'polished_shell', 'well_rolled_clay')
    G.armour('helia', ('Radiant Crown', 'Radiant Bodice', 'Radiant Skirt', 'Radiant Slippers'), radiant, skin('leaf', 'stem', 'stem', 'leaf', 'gold', 'leaf'), four(SUNNY, sun_crown, 'leaf', 'gold', 'stem', ruff(SUNNY, 'petal'), rags(SUNNY, 'petal'), studs(SUNNY, 'petal', ((7, 9), (20, 6)), 2.2), 'stem', 'leaf'), 'sun_petal', 'toasted_seed', 'minecraft:gold_ingot')
    G.armour('beatrix', ('Buzzing Crown', 'Ermine Robe', 'Striped Leggings', 'Fuzzy Boots'), majesty, skin('fur', 'fur', 'fur', 'black', 'black', 'black'), four(HIVE, bee_crown, 'fur', 'black', 'black', ruff(HIVE, 'ermine'), None, studs(HIVE, 'ermine', ((6, 9), (10, 9), (19, 6), (23, 6)), 2)), 'royal_fuzz', 'royal_jelly', 'minecraft:gold_ingot')
    G.armour('tollbert', ('Bridge Helm', 'Plank Cuirass', 'Hide Kilt', 'Big Feet'), troll, skin('skin', 'skin', 'skin', 'skin', 'iron', 'iron'), four(TROLL, bridge_hat, 'wood', 'iron', 'skin', studs(TROLL, 'moss', ((9, 9), (23, 9), (12, 24))), rags(TROLL, 'hide'), studs(TROLL, 'tusk', ((12, 26), (15, 26), (25, 23), (28, 23)), 1.3), 'skin', 'skin'), 'troll_hide', 'old_bridge_stone')
    G.armour('escargoliath', ('Stalk Eyes', 'Spiral Carapace', 'Shell Skirt', 'Sticky Soles'), snail, skin('skin', 'skin', 'skin', 'skin', 'stripe', 'foot', 'skin'), four(SNAIL, snail_hat, 'shell', 'stripe', 'skin', lambda a: coil(a, 16, 17, 5.6, 'spiral', 'plum', 1.6), rags(SNAIL, 'shell'), studs(SNAIL, 'slime', ((6, 27), (12, 28), (20, 24), (27, 25)), 1.6), 'skin'), 'spiral_shell', 'doom_slime', 'minecraft:leather')
