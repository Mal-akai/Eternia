"""Pictures of what ordinary creatures leave and what is made from it, for tools/generate_hunts.py. All original."""
import math
from icon_kit import Icon, ramp, star
INK = ramp('08070c 14121a 221f2a 353142 504b60 78728a'); WHITE = (255, 255, 250)
BRAMBLE = ramp('1e120c 3a2216 5c3a24 80563a a87a52 d0a67c'); THORN = ramp('3a2a14 5e4622 8a6c38 b49456 d8bc80 f4e2b4'); BERRY = ramp('2c0618 54102c 842044 b43c5c dc6c80 f8b0b4')
DOWN = ramp('3c4028 5c623c 848a58 b0b47c d4d6a6 f4f4d4'); REED = ramp('1c2c10 33491a 52702a 789a42 a4c268 d2e49c'); MOSS = ramp('18240e 2c3e18 486024 6c8a38 96b254 c6da88')
LINEN = ramp('5c5444 8a8068 b4aa8c d8ceb0 f0e8d0 fffcf0'); SHALE = ramp('24242a 3c3c42 5a5a5e 7e7c7c a6a29c d0ccc2'); FUR = ramp('3c3830 5a564c 7c766a a29a8c c6beae e8e2d4')
AMBER = ramp('4a1e04 84400a c0701a eca034 ffd066 fff2b4'); SILT = ramp('2a2014 463824 685638 90784e b89e70 dcc8a0'); MUD = ramp('1c140e 32241a 4e3a2a 6c523c 8c6e54 b09478')
RUST = ramp('2e0e08 561c10 86301c b44c2c d87848 f4b080'); MIRE = ramp('0e1c0a 1e3412 34541c 527c2a 7ea840 b6d870'); VENOM = ramp('10300c 1e5814 388c20 64c038 9ce860 dcffa8')
FLINT = ramp('101014 202026 36363e 54545e 7c7c88 b0b0bc'); BONE = ramp('4a3e2c 786850 a8967a d0c0a2 ece0c8 fffaec'); ASH = ramp('141214 282426 423c3e 625a5a 88807e b4aca8')
EMBER = ramp('6c1400 b43408 f06818 ffa038 ffd070 fff4c0'); ROOT = ramp('1e140c 36261a 543e2a 785a3c 9e7c56 c8a67c'); GLOW = ramp('0c4420 188038 40bc50 8cec70 ccffa0 f8ffe0')
FANG = ramp('564c42 84786a b0a494 d4cabc f0e8dc fffcf4'); LAMP = ramp('1c4438 2c7058 4ca880 80d8a4 b8f8cc f0fff0'); GLASS = ramp('24404c 3c6474 6494a4 98c4d0 c8e8ee f6ffff')
SPORE = ramp('281034 482058 70388a 9c60b4 c894d8 ecccf4'); CAP = ramp('3a1a10 64301c 94502c c07c48 e0ac74 f8dcb0'); PLUME = ramp('5a2808 944a10 cc7820 f0a840 ffd478 fff4c4')
IRON = ramp('16161c 2c2c36 4a4a56 707080 a0a0ae d8d8e0'); RED = ramp('300608 600e10 981c1c cc3c30 ec7058 ffb49c'); SUN = ramp('7c3800 b86808 f0a018 ffcc40 ffe888 fffbd8')
CLAP = ramp('1e160c 382a18 584428 7c643c a48a58 ccb484'); NAIL = ramp('28222e 443c4c 685e70 908698 b8b0bc e0dae0'); GRAVE = ramp('2c3c44 4a626c 708e98 9cb8c0 c8dee2 f4ffff')
GUM = ramp('4c0c24 841c3c bc3858 e4647c f898a0 ffd0d0'); WOOD = ramp('24140a 402612 623e20 885a32 ae7e4c d4aa78'); BREAD = ramp('4a260c 7a4416 aa6a28 d09444 ecc074 fce8b4')
PAPER = ramp('6c5c40 988460 c0ac84 dccca8 f0e6cc fffaec'); BRASS = ramp('2c1a08 543410 865a1e b48838 d8b868 f4e4a8'); CLAY = ramp('3a1c12 64321f 905034 b87650 d89e78 f0caa8')

def jar(i, body, top=WOOD):
    """A round flask with a stopper, filled with something."""
    i.poly([(6, 4), (10, 4), (13.4, 8), (13.8, 12.6), (11.4, 15.4), (4.6, 15.4), (2.2, 12.6), (2.6, 8)], GLASS, t=.2); i.poly([(3.6, 9), (6, 8.4), (10, 9.2), (12.4, 8.6), (12.8, 12.4), (10.8, 14.4), (5.2, 14.4), (3.2, 12.4)], body, rim=False, t=.2, grain=.6)
    return i.poly([(6, 2), (10, 2), (10.4, 5), (5.6, 5)], GLASS, t=.9).poly([(5.8, .4), (10.2, .4), (9.8, 3), (6.2, 3)], top, t=.4).dots(GLASS[5], (4, 9), (4, 10))
def pot(i, clay, body):
    """A low open pot of paste."""
    i.poly([(1.6, 6.6), (14.4, 6.6), (13.6, 12.6), (11, 15.4), (5, 15.4), (2.4, 12.6)], clay, t=.1, grain=.5); i.oval(1.2, 4, 14.8, 9.2, clay, t=.7); return i.oval(2.8, 5, 13.2, 8.4, body, rim=False, t=.3, grain=.8)
def feather(i, x0, y0, x1, y1, tones, wide=4.4):
    dx, dy = x1 - x0, y1 - y0; n = math.hypot(dx, dy); px, py = -dy / n, dx / n; at = lambda f, s: (x0 + dx * f + px * s * wide / 2, y0 + dy * f + py * s * wide / 2)
    i.poly([at(.22, 0), at(.34, 1), at(.46, .8), at(.6, 1.2), at(.8, .9), at(1, 0), at(.86, -.9), at(.64, -1.1), at(.5, -.7), at(.36, -.9)], tones, t=.1, grain=.7); return i.path([at(0, 0), at(.9, 0)], .8, tones, t=1.6, rim=False, cut=.35)
def sack(i, cloth, tie):
    i.poly([(5, 4.6), (11, 4.6), (14.4, 9.4), (13.6, 14), (10.6, 15.6), (5.4, 15.6), (2.4, 14), (1.6, 9.4)], cloth, grain=.6, t=.2); i.poly([(4, 1.6), (6.6, 2.6), (8, 1), (9.6, 2.6), (12, 1.6), (10.8, 5), (5.2, 5)], cloth, t=.5); return i.path([(4.8, 4.8), (8, 5.6), (11.2, 4.8)], 1.3, tie, t=.5)

# ---- what they leave
def bramble_burr():
    i = Icon()
    for k in range(9): a = k * math.pi * 2 / 9 + .2; i.path([(8 + 3 * math.cos(a), 8.4 + 3 * math.sin(a)), (8 + 7.2 * math.cos(a), 8.4 + 7.2 * math.sin(a))], lambda f: 2.2 - 1.6 * f, THORN, t=.2)
    i.oval(3.4, 3.8, 12.6, 13, BRAMBLE, grain=1.2, t=.2); return i.dots(THORN[4], (6, 6), (9, 7), (7, 10), (10, 10)).dots(REED[3], (5, 8))
def reed_down(): return feather(feather(feather(Icon(), 4, 15, 1.6, 2.4, DOWN, 4), 10.6, 15.4, 14.6, 4, DOWN, 4), 7.4, 15.4, 8.6, .8, DOWN, 5.4).path([(4, 13.4), (11.4, 13.6)], 1.6, REED, t=.4)
def moss_fleece():
    i = Icon().poly([(2, 4.6), (5, 1.6), (9, 2.6), (12.6, 1.4), (15, 5), (14, 9), (15, 12.6), (11, 15), (7.6, 13.8), (4, 15.2), (1, 12), (2.2, 8.4)], MOSS, grain=1.5)
    for x, y in ((3.4, 4), (8, 3.6), (4.4, 9), (9, 8.4), (6.4, 11.4), (11, 11)): i.hoop(x, y, x + 3, y + 2.8, .8, MOSS, t=1.2, rim=False, cut=.4)
    return i.dots(WHITE, (12, 4)).dots(BERRY[4], (5, 6), (11, 9))
def pebble_paw():
    i = Icon().poly([(3, 6), (8, 4), (13, 6), (14.4, 11), (11.6, 15), (4.4, 15), (1.6, 11)], FUR, grain=1, t=.2).oval(5, 8.6, 11, 13.6, SHALE, rim=False, t=.5, grain=.5)
    for x, y in ((1.2, 3.6), (4.8, .6), (8.4, .6), (11.8, 3.6)): i.oval(x, y, x + 3.2, y + 4.2, SHALE, t=.5, grain=.5)
    return i.dots(SHALE[5], (5, 1), (9, 1), (2, 4), (12, 4), (6, 9))
def amber_flake(): return Icon().poly([(5, 1.4), (11, 3), (14.4, 8), (11, 14.6), (5.4, 13.4), (1.8, 7.6)], AMBER, t=.3, grain=.4).poly([(5.4, 3), (10, 4), (7.6, 8), (3.6, 7.4)], AMBER, t=1.6, rim=False).path([(7.4, 8.4), (10, 10.6)], 1.4, INK, rim=False, t=.5).path([(7.6, 10.6), (9.8, 8.4)], .7, INK, rim=False, cut=.35).dots(WHITE, (6, 4), (4, 6))
def silt_scale():
    i = Icon()
    for x, y, k in ((5.4, .6, .2), (1, 5.4, 0), (8.2, 6.6, .4)): i.poly([(x + .6, y + 1.6), (x + 3.4, y), (x + 6.6, y + 1.6), (x + 7, y + 5), (x + 3.6, y + 9), (x, y + 5)], SILT, t=k, grain=.4).path([(x + 1.4, y + 4.8), (x + 3.5, y + 6.6), (x + 5.8, y + 4.8)], .8, SILT, t=-1.2, rim=False, cut=.35)
    return i.dots(SILT[5], (8, 2), (3, 7), (11, 8))
def runner_thorn(): return Icon().path([(2.6, 14), (4.6, 7.4), (13.6, 1)], lambda f: 5.4 - 4.9 * f, RUST, t=.3, grain=.5).path([(3.4, 11.4), (6, 6.8), (11, 3)], .8, RUST, t=2, rim=False, cut=.35).poly([(.6, 11.6), (5.6, 12.4), (5, 15.6), (1.4, 15.2)], FUR, grain=1, t=-.2)
def mire_gland(): return Icon().poly([(6.4, 3.8), (10.4, 3.6), (14, 8), (13.6, 13), (9.4, 15.4), (4, 14.6), (1.8, 10.4), (3.4, 6.2)], MIRE, grain=.9, t=.2).path([(8.4, 4.4), (7.8, 2.2), (10.6, .8)], 2.1, MIRE, t=.3).path([(4, 9), (7, 11), (10, 9.4), (12.6, 11)], .9, VENOM, rim=False, t=.5, cut=.35).oval(5, 6, 8, 8.6, VENOM, rim=False, t=.9).dots(VENOM[4], (11, 1), (12, 3))
def flint_fang(): return Icon().poly([(3, 1.4), (11.6, 1), (13, 5), (9.6, 10), (5, 15.4), (4.8, 9)], FLINT, t=.3, grain=.5).poly([(5.4, 4.6), (8.6, 4.2), (6.4, 11.4)], FLINT, t=1.6, rim=False).poly([(1.8, .8), (13.6, .6), (13.4, 4), (9, 4.8), (2.6, 4.4)], RUST, t=-.3, grain=.9).dots(FLINT[5], (10, 6), (8, 8))
def warm_ash(): return Icon().poly([(1, 13), (4, 8), (7, 5.4), (10.4, 7.4), (15, 13), (12, 15.4), (4, 15.4)], ASH, grain=1.4, t=.2).path([(5, 12), (7.4, 9.6), (9, 12.4), (12, 12)], 1.2, EMBER, rim=False, t=.4).dots(EMBER[4], (7, 2), (10, 4), (5, 4)).dots(EMBER[2], (9, 1), (12, 7), (3, 7))
def lurking_root():
    i = Icon().path([(8, 1), (9.4, 5), (6.8, 8.6), (8, 11)], lambda f: 4 - .6 * f, ROOT, grain=1)
    for q in ([(7.6, 9), (4.4, 11), (1.4, 10.4)], [(7.6, 10), (5.4, 13), (5, 15.4)], [(8, 10), (11, 12), (10.6, 15.4)], [(8.4, 9), (12, 9), (14.6, 11.4)]): i.path(q, lambda f: 2.4 - 1.5 * f, ROOT, grain=.6, t=.2)
    return i.dots(GLOW[4], (7, 4), (9, 4)).dots(MOSS[4], (8, 1), (6, 7))
def hollow_fang(): return Icon().path([(4, 2.4), (9.4, 5.4), (11.4, 10), (10.4, 15.2)], lambda f: 5.2 - 4.7 * f, FANG, t=.4).poly([(1, 1.6), (5.4, .6), (7.4, 3.6), (4.6, 6.6), (1.4, 5.4)], GUM, t=-.3, grain=.5).path([(7.4, 5.4), (9.6, 8), (10.2, 11.6)], .9, INK, rim=False, t=.8, cut=.35).dots(VENOM[4], (10, 15), (8, 13))
def fen_glow(): return Icon().poly([(8, .8), (11.6, 4.6), (13.4, 9.6), (11.4, 14), (8, 15.4), (4.6, 14), (2.6, 9.6), (4.4, 4.6)], LAMP, t=-.2).oval(4.6, 5.6, 11.4, 13.4, LAMP, t=1, rim=False).oval(6.2, 7.4, 9.8, 11.4, GLOW, t=1.8, rim=False).path([(8, 2), (4, 1)], .9, INK, t=.6).path([(8, 2), (12, 1)], .9, INK, t=.6).dots(GLOW[4], (1, 5), (14, 4), (13, 14))
def sleepy_spore(): return Icon().path([(8, 9), (8.6, 15)], 3, LINEN, t=-.1).poly([(1, 8.6), (3.4, 3.6), (8, 1.4), (12.6, 3.6), (15, 8.6), (11, 10.6), (5, 10.6)], SPORE, grain=.6, t=.2).path([(4, 7.4), (5.4, 8), (6.8, 7.4)], .8, INK, rim=False, cut=.35).path([(9.2, 7.4), (10.6, 8), (12, 7.4)], .8, INK, rim=False, cut=.35).dots(SPORE[5], (5, 4), (9, 3), (12, 5)).dots(SPORE[4], (2, 13), (13, 12), (4, 11))
def skipper_plume(): return feather(Icon(), 2, 15, 14, 1.4, PLUME, 6.6).path([(5.6, 9), (8.6, 11)], 1, RED, rim=False, t=.4).path([(8, 6.2), (11, 8.2)], 1, RED, rim=False, t=.4)
def iron_burr():
    i = Icon()
    for k in range(8): a = k * math.pi / 4 + .25; i.path([(8 + 2.6 * math.cos(a), 8 + 2.6 * math.sin(a)), (8 + 7 * math.cos(a), 8 + 7 * math.sin(a))], lambda f: 2.4 - 1.7 * f, IRON, t=.6)
    return i.oval(3.8, 3.8, 12.2, 12.2, IRON, t=.1, grain=.6).path([(5.4, 9.6), (8, 7), (10.8, 9)], 1, RUST, rim=False, t=.6).dots(IRON[5], (6, 5), (5, 6)).dots(RED[3], (7, 10), (9, 10))
def sun_scale(): return Icon().poly([(8, .8), (13.6, 4), (14.2, 9.6), (8, 15.4), (1.8, 9.6), (2.4, 4)], SUN, t=-.2).poly([(8, 3.4), (11.4, 5.4), (11.6, 9), (8, 12.6), (4.4, 9), (4.6, 5.4)], SUN, t=1.2, rim=False).poly(star(8, 7.6, 1.2, 3.4, 4), SUN, t=2.4, rim=False).dots(WHITE, (7, 7), (4, 4))
def mud_clapper(): return Icon().path([(8, 1), (7.4, 9)], 2.2, CLAP, grain=.8).oval(2.6, 6.6, 13, 15.6, MUD, t=.2, grain=1.1).hoop(5.6, .2, 10.4, 4.4, 1.2, BRASS, t=.2).path([(4, 11), (7, 12.4), (11.8, 10.6)], .9, MUD, t=-1.4, rim=False, cut=.35).dots(MUD[5], (5, 8), (6, 8)).dots(MOSS[3], (10, 12), (9, 13))
def ghoul_nail(): return Icon().path([(3.4, 13), (6, 7), (13.4, 1.6)], lambda f: 6 - 5.2 * f, NAIL, t=.2, grain=.6).path([(5, 10), (7.4, 6.6), (11, 3.8)], .9, NAIL, t=1.8, rim=False, cut=.35).poly([(.8, 11), (5.4, 11), (6.4, 14), (3.4, 15.6), (.8, 14.6)], GRAVE, t=-1, grain=.8).dots(RED[2], (4, 11), (6, 11))
def mimic_tongue(): return Icon().path([(2.6, 2.6), (6, 5.4), (4.6, 9), (8, 11.6), (12.6, 10)], lambda f: 4.2 + .6 * f, GUM, t=.2, grain=.5).oval(10, 7, 15.4, 12.6, GUM, t=.3).path([(3.4, 3.4), (5.6, 6), (5, 9), (8.4, 11.4), (13, 9.8)], .8, GUM, t=-1.4, rim=False, cut=.35).poly([(.4, 1), (4.4, .6), (5, 3.4), (1.4, 5)], WOOD, t=.2).dots(BRASS[4], (2, 2)).dots(GUM[5], (12, 8), (7, 10))

# ---- what is made from it
def prickle_paste():
    i = pot(Icon(), CLAY, REED)
    for x, y in ((4, 5.6), (7, 4.6), (10.4, 5.4)): i.path([(x, y + 1), (x + .8, y - 3)], lambda f: 1.9 - 1.3 * f, THORN, t=.5)
    return i.dots(BERRY[3], (6, 6), (9, 7)).dots(CLAY[5], (4, 11))
def reed_snorkel(): return Icon().path([(12.4, 1.4), (12.4, 10), (10, 13.4), (6, 12.6)], 2.4, REED, t=.3, grain=.4).path([(11.2, 4), (13.6, 4)], .9, REED, t=-1.2, rim=False).path([(11.2, 8), (13.6, 8)], .9, REED, t=-1.2, rim=False).oval(1.6, 9.6, 7.4, 15, LINEN, t=.1).oval(3, 11, 6, 13.6, INK, rim=False).oval(4, 2, 7, 5, GLASS, t=1).oval(7.4, .4, 9.4, 2.4, GLASS, t=1).dots(GLASS[5], (4, 2))
def moss_bandage():
    i = Icon().poly([(.8, 9.4), (9.4, .8), (15.2, 6.6), (6.6, 15.2)], LINEN, t=.3, grain=.3).poly([(4.6, 8.4), (8.4, 4.6), (11.4, 7.6), (7.6, 11.4)], MOSS, t=.4, grain=1.3)
    return i.path([(6.6, 8), (9.4, 8)], 1.1, RED, rim=False, t=.5).path([(8, 6.6), (8, 9.4)], 1.1, RED, rim=False, t=.5).dots(LINEN[1], (10, 3), (12, 5), (3, 10), (5, 12)).dots(MOSS[4], (6, 9), (9, 5))
def skipping_stone(): return Icon().poly([(2, 7), (6, 3.4), (11.6, 3), (14.8, 6), (12.6, 9.6), (6.6, 11), (2.6, 10)], SHALE, t=.5, grain=.6).path([(8, 3.2), (9.4, 10.2)], 1.5, BRAMBLE, rim=False, t=.5).path([(1, 13), (4, 12.2), (7, 13.4)], .9, GLASS, t=.6, rim=False).path([(6, 15), (10, 13.8), (14, 15)], .9, GLASS, t=.6, rim=False).dots(SHALE[5], (5, 5), (6, 4)).dots(FUR[4], (8, 2), (9, 10))
def amber_lozenge(): return Icon().poly([(.6, 4.6), (4, 6), (4, 10), (.6, 11.6), (2, 8)], PAPER, t=.3).poly([(15.4, 4.6), (12, 6), (12, 10), (15.4, 11.6), (14, 8)], PAPER, t=.1).oval(3, 3.4, 13, 12.8, AMBER, t=.5).oval(5, 5, 9.6, 8.6, AMBER, t=1.8, rim=False).dots(WHITE, (6, 5)).dots(AMBER[1], (9, 10))
def mud_mask(): return Icon().poly([(2, 3), (8, 1), (14, 3), (14, 9), (11, 14), (8, 15.4), (5, 14), (2, 9)], MUD, t=.3, grain=1).oval(3.8, 5, 7.4, 8.6, REED, t=.8).oval(8.6, 5, 12.2, 8.6, REED, t=.8).oval(5, 6, 6.4, 7.6, INK, rim=False).oval(9.8, 6, 11.2, 7.6, INK, rim=False).path([(6, 11.6), (8, 12.4), (10, 11.6)], 1, MUD, t=-1.6, rim=False).dots(SILT[4], (5, 3), (10, 3))
def thorn_caltrops():
    i = Icon()
    for x, y in ((11, 4.4), (4.6, 6), (9.4, 11.6)):
        for a in (.3, 1.9, 3.4, 4.9): i.path([(x, y), (x + 3.9 * math.cos(a), y + 3.9 * math.sin(a))], lambda f: 2.2 - 1.6 * f, RUST, t=.5)
        i.oval(x - 1.3, y - 1.3, x + 1.3, y + 1.3, IRON, t=.7)
    return i
def venom_vial(): return jar(Icon(), VENOM).dots(VENOM[5], (7, 11), (9, 12), (6, 13)).path([(6.4, 10), (6.4, 12)], .9, FANG, rim=False, t=.6, cut=.35).path([(9.6, 10), (9.6, 12)], .9, FANG, rim=False, t=.6, cut=.35)
def miners_molar(): return Icon().poly([(3, 2), (6, 1), (8, 2.2), (10, 1), (13, 2), (14, 6), (12.4, 9.4), (12, 15), (9.6, 14.4), (8, 10.4), (6.4, 14.4), (4, 15), (3.6, 9.4), (2, 6)], FLINT, t=.5, grain=.5).path([(4, 7), (12, 7)], 1.4, BRASS, rim=False, t=.5).dots(WHITE, (5, 3), (4, 4)).dots(EMBER[3], (13, 11), (14, 9), (2, 12))
def ash_blanket(): return Icon().poly([(1.4, 5), (11.4, 2.6), (14.8, 5), (14.8, 12), (5, 14.8), (1.4, 12)], ASH, t=.2, grain=.9).path([(1.8, 8.4), (5, 11), (14.4, 8.4)], 1, ASH, t=-1.3, rim=False, cut=.35).path([(2, 11.6), (5, 14), (14.4, 11.6)], 1.3, EMBER, rim=False, t=.3).path([(2, 5.4), (5, 7.6), (14.4, 5.2)], 1.3, EMBER, rim=False, t=.1).dots(EMBER[4], (4, 1), (8, 0))
def grab_root():
    i = Icon().path([(8, 15.6), (7.6, 9.6)], 4.2, ROOT, grain=.9)
    for q in ([(6.4, 10), (2.6, 8.4), (1.6, 4.6)], [(7, 9), (5.4, 5), (5.8, 1.4)], [(8.4, 9), (9.4, 4.6), (9.2, 1)], [(9, 9.6), (12.4, 7.4), (13, 3.6)], [(9, 11), (13, 11), (15, 8.6)]): i.path(q, lambda f: 2.5 - 1.3 * f, ROOT, grain=.5, t=.3)
    return i.oval(5.6, 9, 10.2, 13, MOSS, rim=False, t=.1, grain=1).dots(GLOW[4], (7, 10), (8, 11))
def numbing_needle(): return feather(Icon().path([(3.4, 12.6), (14.8, 1.2)], lambda f: 2.2 - 1.7 * f, FANG, t=.6), 6.6, 9.4, .6, 15.4, SPORE, 4.4).path([(5.4, 9), (7.4, 11)], 1.5, RED, t=.5).dots(VENOM[4], (13, 3), (14, 4))
def jar_of_glow(): return jar(Icon(), LAMP, BRASS).oval(5, 8.6, 11, 14, GLOW, rim=False, t=1.2).oval(6.8, 10, 9.4, 12.6, GLOW, rim=False, t=2.4).dots(GLOW[4], (1, 4), (14, 5), (13, 2))
def spore_puff(): return sack(Icon(), SPORE, LINEN).path([(4.6, 10), (6, 10.8), (7.2, 10)], .8, INK, rim=False, cut=.35).path([(8.8, 10), (10.2, 10.8), (11.4, 10)], .8, INK, rim=False, cut=.35).dots(SPORE[5], (2, 3), (13, 2), (14, 6), (1, 7))
def skipper_snack(): return Icon().poly([(1, 9.6), (3, 6), (8, 4.4), (13, 6), (15, 9.6), (12, 11), (4, 11)], BREAD, t=.5, grain=.5).poly([(1.4, 10), (14.6, 10), (13.6, 14.4), (2.4, 14.4)], BREAD, t=0, grain=.5).path([(1.6, 10.4), (5, 11.4), (8, 10.4), (11, 11.4), (14.4, 10.4)], 1.7, REED, t=.4).path([(3, 9.6), (13, 9.6)], .9, RED, rim=False, t=.5).path([(9.6, 5.4), (12.6, .8)], lambda f: .8 + 1.8 * f, PLUME, t=.5).dots(BREAD[5], (5, 6), (8, 5))
def burr_magnet(): return Icon().path([(3.4, 1.6), (3.4, 8.6), (8, 12.6), (12.6, 8.6), (12.6, 1.6)], 3.8, RED, t=.3).path([(3.4, 1.6), (3.4, 3.6)], 3.8, IRON, t=1.2).path([(12.6, 1.6), (12.6, 3.6)], 3.8, IRON, t=1.2).oval(5.4, 9.4, 10.6, 14.8, IRON, t=.3, grain=.5).path([(8, 14), (8, 15.8)], 1, IRON, t=.5).path([(5.6, 13.6), (4, 15)], 1, IRON, t=.5).path([(10.4, 13.6), (12, 15)], 1, IRON, t=.5).dots(SUN[4], (7, 2), (8, 4), (7, 6))
def pocket_sun():
    i = Icon().poly(star(8, 8, 4.8, 7.8, 10, .1), SUN, t=-.3); return i.oval(3.2, 3.2, 12.8, 12.8, SUN, t=.6).oval(4.8, 4.6, 10.4, 9.8, SUN, t=2, rim=False).dots(INK[1], (6, 7), (9, 7)).path([(6, 10), (8, 11), (10, 10)], .8, EMBER, rim=False, t=-1, cut=.35)
def supper_bell(): return Icon().hoop(5.8, 0, 10.2, 4.2, 1.2, BRASS, t=.2).poly([(6, 2.8), (10, 2.8), (12, 6), (12.6, 10), (14.8, 12.8), (1.2, 12.8), (3.4, 10), (4, 6)], CLAY, t=.3, grain=.5).poly([(.8, 11.4), (15.2, 11.4), (15.2, 13.4), (.8, 13.4)], CLAY, t=.9).oval(6, 12.2, 10, 15.8, MUD, t=.4).path([(4.4, 8), (11.6, 8)], 1, BRASS, rim=False, t=.6).dots(CLAY[5], (6, 4), (5, 6))
def grave_salt(): return sack(Icon(), LINEN, INK).oval(5, 7.4, 11, 12, INK, rim=False, t=.4).oval(6, 8.6, 7.6, 10.2, LINEN, rim=False, t=1).oval(8.6, 8.6, 10.2, 10.2, LINEN, rim=False, t=1).path([(7, 12.6), (9.2, 12.6)], 1.5, INK, rim=False, t=.4).dots(GRAVE[5], (2, 14), (0, 13), (14, 14), (13, 15))
def grabby_tongue(): return Icon().path([(2, 14.4), (6, 10.4)], 2.8, WOOD, t=.3).path([(5, 9), (7.6, 11.6)], 1.8, BRASS, t=.4).path([(6.6, 9.8), (9.4, 9.2), (9.2, 5.8), (12.4, 4)], lambda f: 2.8 - .2 * f, GUM, t=.4).oval(10.4, .8, 15.6, 6, GUM, t=.5).dots(VENOM[4], (12, 7), (14, 6), (9, 11)).dots(GUM[5], (12, 2))
if __name__ == '__main__':
    import sys
    from PIL import Image
    all_ = [f for n, f in list(globals().items()) if callable(f) and getattr(f, '__module__', '') == '__main__' and n not in ('jar', 'pot', 'feather', 'sack')]
    im = Image.new('RGB', (10 * 136, (len(all_) + 9) // 10 * 136), (88, 92, 104))
    for k, f in enumerate(all_): t = f().image().resize((128, 128), 0); im.paste(t, (k % 10 * 136 + 4, k // 10 * 136 + 4), t)
    im.save(sys.argv[1]); print(len(all_))
