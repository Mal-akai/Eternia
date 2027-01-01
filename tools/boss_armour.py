"""Armour made from a boss: what boss_kit's Group needs to draw a set of four pieces.

A set has two parts. The flat part is an ordinary armour texture, painted here with sculpt.py's materials; armour stands and
mobs show it too. On top of it, players wear sculpted shapes: hats, collars, shoulders, tails (eternia.boss.ArmourLayer).
Shapes hang on the bones head, body, arm_{s}, waist, leg_{s} and boot_{s} of a player standing at 0, 0, 0 and facing -z:
legs from y 0 to 12 (x 0 to 4 each), chest 12 to 24, arms x 4 to 8, head 24 to 32 (x and z -4 to 4). The flat part is one
pixel thicker than that. All art is original. Designs: armour_land.py.
"""
import math
from PIL import Image
from sculpt import Sculpt, clip
from boss_kit import Icon, shaped

SLOTS = ('helmet', 'chestplate', 'leggings', 'boots')
TAGS = dict(helmet='head_armor', chestplate='chest_armor', leggings='leg_armor', boots='foot_armor')

def frame(materials):
    a = Sculpt(materials)
    for b, p in (('head', (0, 24, 0)), ('body', (0, 24, 0)), ('waist', (0, 24, 0)), ('arm_{s}', (5, 22, 0)), ('leg_{s}', (1.9, 12, 0)), ('boot_{s}', (1.9, 12, 0))): a.bone(b, None, p)
    return a

def flat(a, skin):
    """The two 64x32 armour textures. skin: part -> material, parts head (None for hats that show hair), chest, sleeve, glove, belt, leg, shoe."""
    one, two = Image.new('RGBA', (64, 32)), Image.new('RGBA', (64, 32)); n = [0]
    def put(im, x, y, w, h, mat, light=0., cut=None):
        if not mat: return
        n[0] += 1; img, _ = a.paint(w, h, mat, light, {}, 70 + n[0]); im.paste(img.crop((0, cut[0], w, cut[1])) if cut else img, (x, y + (cut[0] if cut else 0)))
    def limb(im, x, y, mat, cut=None, end=True):
        for k, l in ((0, -.3), (1, .2), (2, -.3), (3, -.1)): put(im, x + 4 * k, y + 4, 4, 12, mat, l, cut)
        if end: put(im, x + 4, y, 4, 4, mat, .8)
    if skin.get('head'):
        m = skin['head']; put(one, 8, 0, 8, 8, m, .8)
        for k, l in ((0, -.2), (1, .2), (2, -.2), (3, -.1)): put(one, 8 * k, 8, 8, 8, m, l)
        for x in range(9, 15):
            for y in range(11, 16): one.putpixel((x, y), (0, 0, 0, 0))
    m = skin['chest']; put(one, 20, 16, 8, 4, m, .8)
    for x, w, l in ((16, 4, -.3), (20, 8, .2), (28, 4, -.3), (32, 8, -.1)): put(one, x, 20, w, 12, m, l)
    limb(one, 40, 16, skin['sleeve'], (0, 9)); limb(one, 40, 16, skin.get('glove'), (8, 12), False)
    limb(one, 0, 16, skin['shoe'], (7, 12), False)
    for x, w, l in ((16, 4, -.3), (20, 8, .2), (28, 4, -.3), (32, 8, -.1)): put(two, x, 20, w, 12, skin['belt'], l, (7, 12))
    limb(two, 0, 16, skin['leg'], (0, 11))
    return one, two

# ---------------------------------------------------------------- pictures of the pieces
def coat(main, trim, glove=None, deco=None):
    a = Icon(); g = glove or trim
    for m in (-1, 1):
        x = lambda v: 16 + m * v
        a.poly([(x(7), 5), (x(12), 7), (x(15), 17), (x(14.4), 21), (x(10), 21.6), (x(8), 13)], main, bulge=3.4, grain=.9, t=-.3); a.poly([(x(9.6), 20), (x(15.2), 19), (x(14.6), 24), (x(10.4), 24.6)], g, bulge=2.4)
    a.poly([(6, 5), (11, 3.4), (16, 7), (21, 3.4), (26, 5), (25, 15), (26, 29), (16, 30.6), (6, 29), (7, 15)], main, bulge=6, grain=1.1); a.limb([(6.4, 24), (16, 25), (25.6, 24)], 2.4, trim); a.ball(16, 25, 1.9, 1.9, trim, t=1)
    return deco(a) if deco else a
def trousers(main, trim, deco=None):
    a = Icon(); a.poly([(7, 4), (25, 4), (27, 29), (18.6, 30), (16, 14), (13.4, 30), (5, 29)], main, bulge=5, grain=1.1); a.limb([(7.4, 5.6), (24.6, 5.6)], 3.2, trim); a.ball(16, 5.8, 2, 1.9, trim, t=1)
    for x in (9.4, 22.6): a.limb([(x - 3.4, 18.6), (x + 3.4, 18.6)], 2, trim, t=-.2)
    return deco(a) if deco else a
def shoes(main, trim, deco=None):
    a = Icon()
    for x, y, t in ((15, 0, -.5), (2, 3, .2)): a.poly([(x + 2, y + 6), (x + 10, y + 6), (x + 10.4, y + 16), (x + 14, y + 20), (x + 14, y + 25), (x + 1, y + 25), (x + 1.6, y + 15)], main, bulge=4, t=t, grain=1); a.limb([(x + 2, y + 7), (x + 10, y + 7)], 3, trim, t=t); a.limb([(x + 1.6, y + 24.6), (x + 13.6, y + 24.6)], 2, trim, t=t - .8)
    return deco(a) if deco else a

def recipes(id, main, second, base='minecraft:iron_ingot'):
    """main is what it drops a lot of, second what it drops some of."""
    k = dict(M=main, S=second, I=base)
    return [shaped(f'{id}_helmet', ['MSM', 'I I'], **k), shaped(f'{id}_chestplate', ['M M', 'ISI', 'MMM'], **k), shaped(f'{id}_leggings', ['MSM', 'I I', 'M M'], **k), shaped(f'{id}_boots', ['S S', 'M M'], M=main, S=second)]
