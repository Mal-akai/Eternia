"""Item pictures for the bosses in tools/bosses_deep_top.py. All original."""
from icon_kit import Icon, ramp, star
import math
from bosses_deep_items import GOLD, BONE, WOOD, STEEL, PAPER, WHITE
SHELL = ramp('0e0a14 1e1626 34283e 50405a 746080 a08cac'); SILK = ramp('5c6070 888c9c b4b8c4 dcdfe6 f6f8fb ffffff'); WOOL = ramp('3c1030 681c48 983060 c8507c ec84a0 ffc0cc'); MILK = ramp('3c5c70 70a8b8 a8d8e0 dcf8f8 ffffff'); JOINT = ramp('3a1420 6c2630 a04440 cc7058 f0a880'); VENOM = ramp('0c3c18 2c8c40 58d060 a8ff90 f0ffe0')
SCALE = ramp('0c2418 16402a 246440 3c8c54 68b870 a8e098'); BELLY = ramp('5c3c14 94681c c89838 ecc868 fff0b0'); BACK = ramp('08141c 102834 1c4450 2c6870 4c9898 88ccc0'); MOUTH = ramp('3c0814 74142c b03048 e06070 ffa8a8'); FIRE = ramp('8c2000 d04408 f88820 ffc850 fff0a8'); FRILL = ramp('5c1020 902030 cc4438 f48050 ffc888')
HIDE = ramp('1c0c24 34183e 542a5c 7c447e a8689c d898b8'); LID = ramp('3c1430 682448 984060 c8687c f0a098'); EYE = ramp('7c6c74 b0a0a0 dcd0c8 f6f0e4 ffffff'); IRIS = ramp('7c3c04 c87810 f8b830 ffec80 fffbd0'); INK = ramp('040206 140c1c 2c2040'); VEIN = ramp('8c2838 c04850 e87870')
S, C = math.sin, math.cos

# ---- Web Developer
def world_wide_web():
    i = Icon().oval(.8, .8, 15.2, 15.2, BACK, t=.2, grain=.6)
    for r in (2.4, 4.6, 6.8): i.path([(8 + r * S(g * math.tau / 8), 8 + r * C(g * math.tau / 8)) for g in range(9)], .75, SILK, rim=False, t=.3, cut=.35)
    for g in range(4): a = g * math.pi / 4; i.path([(8 - 7 * S(a), 8 - 7 * C(a)), (8 + 7 * S(a), 8 + 7 * C(a))], .7, SILK, rim=False, t=.5, cut=.35)
    return i.oval(5.6, 5.6, 10.4, 10.4, SHELL, t=.4).dots(MILK[3], (7, 7), (9, 7)).dots(WOOL[4], (8, 9), (6, 8)).dots(WHITE, (4, 2), (12, 12), (3, 11))
def bug_report():                                               # a sheet of paper with a squashed bug on it
    i = Icon().poly([(2.4, .8), (11, .8), (14, 3.8), (14, 15.2), (2.4, 15.2)], PAPER, grain=.3, t=.4); i.poly([(11, .8), (14, 3.8), (11, 3.8)], PAPER, t=-.8); [i.path([(4.2, y), (x, y)], .8, INK, rim=False, cut=.35, t=1) for y, x in ((3.4, 9), (5.2, 11.6), (13.4, 9))]
    for m in (1, -1): [i.path([(8.2, 9.6), (8.2 + m * 2.6, 9.6 + d), (8.2 + m * 3.6, 9.6 + d * 2)], .7, SHELL, rim=False, cut=.35) for d in (-1.3, 0, 1.3)]
    return i.oval(6, 7.4, 10.4, 12, SHELL, t=.5).oval(10.4, 11.4, 14.8, 15.6, JOINT, t=.5).dots(VENOM[2], (5, 12), (6, 13), (10, 7)).dots(MILK[3], (7, 8), (9, 8)).dots(WHITE, (12, 13))
def debugged_silk():                                            # a skein, wound round a card
    i = Icon().poly([(3, 1.4), (13, .6), (13.6, 15), (2.6, 15.4)], WOOD, grain=.7)
    for k in range(6): i.path([(1.6, 4 + k * 1.7), (14.4, 3.2 + k * 1.7)], 1.7, SILK, t=.7 - k % 2 * .8, grain=.2, rim=k in (0, 5))
    return i.path([(14, 11.4), (15.2, 13.4), (12.6, 14.6), (13.8, 15.8)], .8, SILK, t=.4).dots(WOOL[3], (5, 6), (9, 9), (7, 12)).dots(WHITE, (4, 4), (10, 5))
def blind_eye():
    i = Icon().oval(1.2, 1.8, 14.8, 14.8, EYE, t=-.1, grain=.6); i.oval(4, 4.2, 12.2, 12.2, MILK, t=.1, rim=False).oval(6, 6.2, 10.2, 10.2, MILK, t=.9, rim=False); i.path([(1.8, 10), (4, 11), (4.4, 13)], .7, VEIN, rim=False, cut=.3).path([(13.6, 11), (11.8, 12), (11.4, 13.6)], .7, VEIN, rim=False, cut=.3)
    return i.dots(WHITE, (5, 5), (6, 5), (5, 6), (10, 10))
def stack_trace():                                              # a leg for a blade, each joint brighter than the last
    i = Icon().path([(1.4, 14.6), (4.6, 11.4)], 2, WOOD); i.path([(2.6, 8.6), (7.4, 13.4)], 1.9, WOOL, t=.4)
    for k, (p, q, m) in enumerate((((4.8, 11.2), (7.4, 7.6), SHELL), ((7.4, 7.6), (11.2, 5), SHELL), ((11.2, 5), (15.2, .6), STEEL))): i.path([p, q], lambda f, k=k: 3.4 - .7 * k - (2 * f if k == 2 else .3 * f), m, t=.3 + k * .3)
    return i.oval(5.9, 6.2, 8.9, 9.2, JOINT, t=.5).oval(9.9, 3.6, 12.6, 6.3, JOINT, t=.7).dots(VENOM[3], (14, 2), (15, 1)).dots(WHITE, (13, 2), (6, 9), (9, 5)).dots(GOLD[4], (1, 14))
def hyperlink():                                                # a hand that points, on a thread
    i = Icon().path([(1, 15), (2, 11), (5, 12.4)], .9, SILK); i.poly([(5, 6), (6.4, 1), (8.4, 1), (8.4, 5.8), (12.6, 6.4), (14, 8.4), (13.4, 13), (11.4, 15.2), (6.6, 15.2), (3.2, 11), (3.4, 9), (5, 9.6)], PAPER, t=.5, grain=.3)
    [i.path([(x, 7), (x, 9.8)], .7, INK, rim=False, cut=.35, t=1) for x in (9, 11)]; i.path([(6.4, 13.6), (12, 13.6)], 1.5, WOOL, rim=False, t=.3); return i.dots(MILK[2], (11, 1), (13, 3), (3, 2), (10, 3), (4, 4)).dots(WHITE, (7, 2), (7, 5))

# ---- Head Count
def _head(i, x, y, k, m, tones=SCALE, t=.2):
    i.poly([(x, y), (x + m * 3 * k, y - 1.6 * k), (x + m * 7 * k, y - .3 * k), (x + m * 7.2 * k, y + 1.4 * k), (x + m * 3.4 * k, y + 1.6 * k), (x + m * 6.4 * k, y + 2.6 * k), (x + m * 6 * k, y + 3.8 * k), (x + m * 1 * k, y + 3.6 * k)], tones, t=t); return i.dots(FIRE[3], (round(x + m * 2.8 * k), round(y + .1 * k)))
def three_heads():
    i = Icon().path([(8, 15.4), (3.4, 11), (4.6, 7)], 2.4, SCALE, t=-.2).path([(8, 15.4), (12.6, 11), (11.4, 7)], 2.4, SCALE, t=-.2).path([(8, 15.6), (8, 5)], 3, SCALE, t=.1); i.path([(8, 14.6), (8, 7)], 1.2, BELLY, rim=False, t=.3)
    _head(i, 6, 6.4, .78, -1, t=.1); _head(i, 10, 6.4, .78, 1, t=.1); i.poly([(5.4, 3.4), (6.6, .6), (9.4, .6), (10.6, 3.4), (9.6, 6.8), (6.4, 6.8)], SCALE, t=.5); i.path([(4.4, 15), (11.6, 15)], 1.9, GOLD, t=.3)
    return i.dots(FIRE[3], (6, 3), (9, 3)).dots(INK[0], (7, 6), (8, 6)).dots(BONE[4], (1, 9), (3, 9), (12, 9), (14, 9)).dots(FRILL[3], (5, 1), (10, 1)).dots(WHITE, (8, 14))
def headless_portrait():                                        # a gold frame; the neck goes out at the top
    i = Icon().poly([(1, 2.4), (15, 2.4), (15, 15.4), (1, 15.4)], GOLD, t=.2, grain=.4); i.poly([(3, 4.4), (13, 4.4), (13, 13.4), (3, 13.4)], BACK, rim=False, t=.3, grain=.7); i.poly([(4, 13.4), (5.4, 9.4), (10.6, 9.4), (12, 13.4)], SCALE, rim=False, t=.2); i.path([(8, 11), (7.4, 5.8)], 2.8, SCALE, t=.4); i.oval(5.8, 4.2, 9.2, 6.6, MOUTH, t=.6)
    return i.dots(BONE[4], (7, 5)).path([(6, 9.6), (10, 9.6)], 1, BELLY, rim=False, t=.5).path([(5.6, 2.4), (8, .4), (10.4, 2.4)], .8, WOOD).dots(GOLD[5], (1, 3), (14, 3), (2, 14), (14, 14))
def regrowing_scale():                                          # broken, with two small ones in the crack
    i = Icon().poly([(8, .8), (14.4, 4.4), (14, 11), (8, 15.4), (2, 11), (1.6, 4.4)], SCALE, t=.1, grain=.8); i.poly([(8, 2.4), (12.4, 5), (12, 9.6), (8, 12.8), (4, 9.6), (3.6, 5)], SCALE, t=.7, rim=False, grain=.5); i.path([(9.4, 1.4), (7.4, 5), (9.6, 8), (7.2, 11.4), (8.4, 15)], 1.1, INK, rim=False, cut=.3)
    i.poly([(4, 8), (7, 6.6), (7.4, 9.8), (5, 11.4)], VENOM, t=.4).poly([(9.4, 9.4), (12.4, 9), (12, 12), (9.4, 12.8)], VENOM, t=.4); return i.dots(WHITE, (5, 4), (5, 8), (10, 10)).dots(SCALE[5], (12, 4), (11, 3))
def knotted_neck():
    i = Icon().path([(2, 15), (4, 10), (10, 9.4), (12.4, 5.6), (9, 3), (5.4, 5.4), (7, 10), (12, 12.4), (14.4, 9.4)], 3.2, SCALE, t=.2, grain=.7); i.path([(4.4, 9.8), (9.8, 9.4)], 3.2, SCALE, t=.6, rim=False); i.path([(2.6, 14), (4.4, 11), (9, 10.6)], 1, BELLY, rim=False, cut=.35).path([(11.4, 5.4), (9, 4), (6.6, 5.6)], 1, BELLY, rim=False, cut=.35)
    return i.oval(12.4, 7.4, 15.8, 10.4, MOUTH, t=.6).oval(.6, 13.2, 4, 15.8, MOUTH, t=.5).dots(BONE[4], (14, 9), (2, 14)).dots(SCALE[5], (10, 2), (7, 8), (12, 4))
def off_with_their_heads():
    i = Icon().path([(1.8, 15), (11, 3.4)], 2, WOOD); i.poly([(9.4, 1.6), (13, 4.6), (12, 8), (13.6, 12.6), (8.4, 10.4), (5.8, 6.4), (7.4, 4.6)], STEEL, t=.1); i.path([(13.2, 12), (8.6, 9.8), (6.2, 6.6)], 1, STEEL, t=1.9, rim=False, cut=.35); i.poly([(8.6, 2.4), (9.6, .4), (12.6, 1), (15.4, 3.4), (15, 6), (12.4, 5.4)], SCALE, t=.4)
    return i.dots(FIRE[3], (13, 3), (12, 2)).dots(BONE[4], (14, 5), (13, 6), (15, 5)).dots(GOLD[4], (2, 14), (4, 12), (5, 11)).dots(MOUTH[2], (8, 9), (10, 10)).dots(WHITE, (7, 8), (12, 11))
def hydra_jerky():
    i = Icon()
    for k, (x, y, t) in enumerate(((1, 3.6, -.3), (5, 1.8, .1), (9, 3, .5))): i.poly([(x + .6, y), (x + 4.4, y - .6), (x + 5.4, y + 4), (x + 4.4, y + 7), (x + 5.4, y + 11), (x + 1.4, y + 11.6), (x + 2, y + 7), (x, y + 4)], FRILL, t=t, grain=1.1); i.path([(x + 1.6, y + 1.2), (x + 2.6, y + 5), (x + 2.6, y + 10)], 1, BELLY, rim=False, cut=.4)
    return i.path([(1.4, 9.4), (14.8, 8.4)], 1.6, PAPER, t=.4).dots(SCALE[3], (3, 5), (7, 13), (12, 5), (12, 12), (6, 4)).dots(FRILL[4], (4, 4), (9, 3), (13, 6))

# ---- Simon Glares
def because_i_said_so():                                        # a finger in a glove, pointing at you from a ring of light
    i = Icon().hoop(1, 1, 15, 15, 1.7, IRIS, t=.4); i.poly([(6.2, 15.6), (5.4, 10), (3.4, 8), (5, 6.8), (6.6, 8), (6.6, 1.4), (9, 1.4), (9.2, 6.4), (12, 7), (12.4, 11), (11, 15.6)], HIDE, t=.5, grain=.5); i.path([(6, 13.8), (11.4, 13.8)], 2, GOLD, t=.3); [i.path([(x, 7.6), (x, 10)], .7, INK, rim=False, cut=.35) for x in (9.4, 11)]
    return i.dots(HIDE[5], (7, 2), (7, 3), (7, 5)).dots(WHITE, (3, 3), (8, 13)).dots(IRIS[4], (12, 2), (2, 11))
def simons_monocle():
    i = Icon().path([(12, 9), (14.4, 11), (13, 13.4), (14.8, 15.6)], 1, GOLD, t=.3); i.oval(1.6, 1.2, 12.8, 12.4, GOLD, t=.3); i.oval(3.2, 2.8, 11.2, 10.8, MILK, t=.3, rim=False); i.oval(5.4, 4.8, 9.4, 8.8, IRIS, t=.4, rim=False).path([(7.4, 5), (7.4, 8.6)], 1.2, INK, rim=False, cut=.35); i.poly([(2.4, 3.2), (11.6, 1.8), (11.8, 4.6), (3, 5.2)], LID, t=.4)
    return i.dots(WHITE, (4, 7), (5, 9), (10, 6)).dots(GOLD[5], (2, 8), (11, 10))
def glaring_lens():
    i = Icon().poly([(.6, 8.4), (4, 3.8), (8, 2.4), (12, 3.8), (15.4, 8.4), (12, 12.8), (8, 14), (4, 12.8)], IRIS, t=.1, grain=.7); i.oval(4.2, 4.2, 11.8, 12.2, IRIS, t=.9, rim=False); i.poly([(8, 4.4), (9.3, 8.2), (8, 12), (6.7, 8.2)], INK, rim=False); [i.path([(8 + 3 * S(g), 8.2 + 3 * C(g)), (8 + 5.2 * S(g), 8.2 + 4.6 * C(g))], .7, IRIS, rim=False, t=-1.2, cut=.3) for g in (.6, 1.2, 1.9, 2.5, 3.8, 4.4, 5.1, 5.7)]
    return i.dots(WHITE, (5, 5), (6, 5), (5, 6), (10, 11)).path([(1.6, 6), (6, 2.6), (12, 3)], 1, LID, t=.4)
def bossy_nerve():                                              # a stalk with a small cross eye on the end
    i = Icon().path([(1.4, 15), (3, 10.4), (6.6, 11.4), (8.4, 7.6)], lambda f: 3 - .9 * f, HIDE, t=.2, grain=.7); i.path([(1, 11), (3, 12)], 1.1, VEIN).path([(6, 15), (5.4, 12)], 1.1, VEIN); i.oval(5.8, 1, 15.2, 10, EYE, t=.2); i.oval(8.8, 3.4, 13.4, 8, IRIS, t=.3, rim=False).oval(10.2, 4.6, 12.2, 7, INK, rim=False); i.poly([(5.8, 4), (8, .8), (13, .6), (15.4, 3.8), (11, 3.6)], LID, t=.4)
    return i.dots(WHITE, (9, 4), (7, 6)).dots(VEIN[1], (7, 8), (14, 8)).dots(HIDE[5], (3, 10), (2, 13))
def what_did_i_say():                                           # a tongue for a blade, out of a mouth for a guard
    i = Icon().path([(1.2, 14.8), (4.6, 11.4)], 2.1, WOOD); i.path([(4.8, 11.2), (8.4, 8), (9.6, 4.8), (15, 1)], lambda f: 4.2 - 2.6 * f, MOUTH, t=.4, grain=.4); i.path([(6, 10), (9.4, 7.2), (11, 4.2), (14, 1.8)], .8, MOUTH, rim=False, t=-1, cut=.35); i.poly([(1.6, 7.6), (4, 6.8), (6.4, 8.6), (7.4, 9.8), (9.2, 12), (8.4, 14.4), (6, 13), (3, 10)], HIDE, t=.5)
    return i.dots(BONE[4], (4, 8), (5, 9), (7, 11), (8, 12)).dots(IRIS[3], (3, 9), (6, 12)).dots(WHITE, (14, 1), (10, 5), (7, 8)).dots(GOLD[4], (1, 15), (3, 13))
def megaphone():
    i = Icon().poly([(5, 6), (12.4, .8), (14, 1.4), (14.6, 12.6), (13, 13.4), (5, 10.4)], IRIS, t=.1, grain=.4); i.oval(10.6, .8, 15.6, 13.4, GOLD, t=.3); i.oval(11.8, 2.4, 14.8, 11.8, INK, rim=False, t=.6); i.poly([(.8, 6.4), (5.4, 5.6), (5.4, 10.8), (.8, 10)], HIDE, t=.4); i.path([(5.4, 10), (6.4, 14.8), (8.6, 14.8), (8.4, 11.4)], 1.5, HIDE, t=.1)
    return i.path([(6.6, 7.2), (10.4, 5)], .9, IRIS, rim=False, t=1.6, cut=.4).dots(MOUTH[3], (13, 7), (13, 8), (12, 7)).dots(WHITE, (2, 7), (12, 2)).dots(GOLD[5], (15, 5))
