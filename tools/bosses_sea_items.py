"""Icons of what the sea and ice bosses drop, and of what is made from it. Used by bosses_sea.py. All art here is original."""
from PIL import Image, ImageDraw
from sculpt import ramp, rnd

T = {'skin': ramp('1a2018 2b3524 414f33 5d6f45 7d8f5a a0ad77 c5cc9c'), 'lip': ramp('3d3526 5f5238 86754e ac996a cfbd8d eadcb2'), 'gum': ramp('3a0f1e 66202f 983f4a c46a6c e39c94 f8cdbd'), 'wood': ramp('24160e 3e2717 5c3c24 7d5635 9f744a c09765'),
     'steel': ramp('1c2228 3a444c 64707a 94a0a8 c5cfd4 f2f6f7'), 'jelly': ramp('2a1458 5527a0 8450d4 b382f2 dcc0ff f8ecff'), 'rim': ramp('6a1f58 a83c8a d868ac f79cca ffd0e6 fff4f9'), 'volt': ramp('0c4a80 1890d0 3cc8ff 90ecff d4faff ffffff'), 'thread': ramp('3a2478 5a3aa8 8662d4 b294ec dcc8fc ffffff'),
     'shell': ramp('0c2f2c 145048 1f7564 349c7c 5cc294 a4e8bc e0fce4'), 'blue': ramp('0e1c52 183484 2454b4 3c80dc 74b8f6 c4e6ff'), 'hot': ramp('5a1408 922410 cc3e18 f0662c fca058 ffdca4'), 'glove': ramp('40060f 7c0e1e b41a2c dc3440 f87074 ffc0b8'), 'tape': ramp('6a6254 9a9280 c4bea8 e2decc f6f4ea ffffff'), 'gold': ramp('4a2e08 8e6014 c89024 f0c044 fee488 fffbe0'), 'fan': ramp('3a1478 6424ac 9440d0 c46ce8 eab0f8 fff0ff'),
     'fur': ramp('1c1a2c 343250 50527a 767ca0 a4afc8 d6e2ee'), 'snow': ramp('5a7098 86a0c4 b0c8e0 d4e6f2 eef8fc ffffff'), 'ice': ramp('164a7c 2a78b4 4ca4d8 80ccf0 bcecfc f4feff'), 'cloth': ramp('420c16 7a1824 b02c3a d8565a f4908a ffd0c4'), 'horn': ramp('2a2430 52484e 7e7272 aaa09e d8d0c6 f8f4ea'),
     'hide': ramp('0c1a2c 16304c 23496e 366a94 64a0c4 b0d8ea'), 'dark': ramp('08060c 14101a 241c2e 3a3048 54486a 746890'), 'amber': ramp('6a3406 a8600c e0921c ffc040 ffe488 fffbe0'), 'glass': ramp('5a7484 88a4b2 b4ccd6 d6e8ee f0fafc ffffff')}

class Icon:
    """A 32x32 picture from parts, whose corners are given on a 16x16 grid. Every part is lit from the upper left and keeps a dark edge."""
    def __init__(self): self.im = Image.new('RGBA', (32, 32))
    def image(self): return self.im
    def part(self, tones, *shapes, t=0, rim=1, grain=0):
        m = Image.new('L', (32, 32)); d = ImageDraw.Draw(m); tones = T[tones]; top = len(tones) - 1
        for s in shapes:
            if s[0] == 'o': b = s[1]; d.ellipse((b[0] * 2, b[1] * 2, b[2] * 2 + 1, b[3] * 2 + 1), fill=255)
            elif s[0] == 'l': q = [(x * 2 + .5, y * 2 + .5) for x, y in s[1]]; w = 2 * (s[2] if len(s) > 2 else 1); d.line(q, fill=255, width=w, joint='curve'); [d.ellipse((x - w / 2 + .5, y - w / 2 + .5, x + w / 2 - .5, y + w / 2 - .5), fill=255) for x, y in q]
            elif s[0] == 'r': b = s[1]; d.rectangle((b[0] * 2, b[1] * 2, b[2] * 2 + 1, b[3] * 2 + 1), fill=255)
            else: d.polygon([(x * 2 + .5, y * 2 + .5) for x, y in s[1]], fill=255)
        on = lambda x, y: 0 <= x < 32 and 0 <= y < 32 and m.getpixel((x, y)) > 0
        for y in range(32):
            for x in range(32):
                if not on(x, y): continue
                a = next(k for k in range(1, 34) if not on(x - k, y - k)); b = next(k for k in range(1, 34) if not on(x + k, y + k)); v = 1 + (top - 1.2) * (b / (a + b)) + t + (rnd(x // 2, y // 2, grain) - .5) * (1.6 if grain else .5)
                if rim and not (on(x + 1, y) and on(x, y + 1)): v = min(v, .6 + .5 * (t > 0))
                elif rim and not (on(x - 1, y) and on(x, y - 1)): v = max(v - .3, top - 1.6 + t)
                self.im.putpixel((x, y), tones[max(0, min(top, round(v)))])
        return self
    def dots(self, tones, n, *at):
        for x, y in at:
            for i, j, k in ((0, 0, 0), (1, 0, 0), (0, 1, 0), (1, 1, 1)): self.im.putpixel((x * 2 + i, y * 2 + j), T[tones][max(0, n - k)])
        return self

def icons():
    o, l, r, p = (lambda *b: ('o', b)), (lambda *q, w=1: ('l', q, w)), (lambda *b: ('r', b)), (lambda *q: ('p', q)); out = {}
    def new(name): out[name] = Icon(); return out[name]
    # Gulpepper
    new('gulpepper_whisker').part('lip', l((2, 14), (4, 9), (8, 6), (12, 4), (14, 1), w=2), t=.6).part('lip', l((1, 12), (5, 13), (9, 11), (13, 12)), t=-.5, rim=0).dots('gum', 3, (2, 14), (3, 14), (1, 13))
    new('second_stomach').part('gum', o(2, 4, 13, 14), p((5, 2), (8, 1), (9, 6), (6, 6))).part('gum', o(4, 6, 8, 10), t=1.4, rim=0).dots('gum', 1, (9, 9), (10, 10), (8, 12), (11, 8)).part('rim', l((5, 1), (8, 1)), t=1)
    new('spit_take').part('skin', p((1, 5), (4, 2), (11, 2), (14, 5), (14, 11), (11, 14), (4, 14), (1, 11))).part('lip', o(3, 3, 12, 12)).part('dark', o(5, 5, 10, 10), t=-.6).part('gum', p((6, 9), (9, 9), (9, 11), (6, 11)), t=.6, rim=0).dots('tape', 4, (5, 6), (7, 5), (9, 5), (10, 7)).dots('amber', 4, (3, 3), (12, 3)).dots('dark', 0, (2, 3), (13, 3)).part('lip', l((1, 7), (0, 10)), l((14, 7), (15, 10)), rim=0)
    new('whisker_rod').part('wood', l((2, 14), (12, 3), w=2)).part('lip', l((9, 5), (13, 2)), t=1, rim=0).part('thread', l((13, 2), (14, 9)), t=1, rim=0).part('glove', r(13, 9, 14, 11)).dots('steel', 4, (14, 12), (13, 13)).part('steel', r(4, 9, 6, 11))
    new('hearty_gumbo').part('wood', p((1, 7), (14, 7), (12, 13), (4, 13))).part('amber', o(2, 5, 13, 9), t=-.4).part('skin', p((6, 6), (9, 2), (12, 3), (9, 7)), t=.6).dots('gum', 3, (4, 7), (5, 7)).dots('shell', 5, (10, 8), (7, 8))
    # Voltaire
    new('storm_jelly').part('jelly', p((3, 4), (11, 3), (14, 7), (13, 12), (8, 14), (2, 12), (1, 8))).part('volt', l((8, 5), (6, 8), (9, 9), (7, 12)), t=1, rim=0).dots('jelly', 5, (4, 6), (5, 5), (4, 7))
    new('stinging_thread').part('thread', l((3, 2), (6, 5), (4, 9), (8, 11), (12, 8), w=2), t=.4).part('volt', o(1, 1, 4, 4), o(11, 5, 14, 8), t=.6).part('thread', l((8, 12), (11, 14)), rim=0)
    new('live_wire').part('steel', l((2, 14), (5, 11), w=3)).part('gold', r(5, 9, 7, 11)).part('thread', l((6, 9), (9, 9), (11, 7), (9, 4), (12, 2), w=2), t=.6).part('volt', o(11, 0, 15, 4), t=.8).dots('volt', 4, (12, 7), (8, 6), (7, 3), (14, 6))
    new('jelly_pad').part('rim', o(1, 7, 14, 14)).part('jelly', o(2, 5, 13, 11), t=.6).part('volt', o(6, 6, 9, 8), t=.8, rim=0).dots('rim', 4, (4, 8), (11, 8)).part('thread', l((3, 3), (3, 1)), l((7, 3), (7, 0)), l((11, 3), (11, 1)), t=1, rim=0)
    new('bottled_bolt').part('glass', p((6, 3), (9, 3), (9, 6), (13, 10), (12, 14), (3, 14), (2, 10), (6, 6))).part('volt', p((8, 6), (5, 10), (7, 10), (6, 13), (10, 9), (8, 9), (9, 6)), t=.8, rim=0).part('wood', r(6, 1, 9, 2), t=1)
    # Southpaw
    new('rainbow_chitin').part('shell', p((3, 2), (12, 1), (14, 6), (9, 8), (1, 7))).part('blue', p((2, 7), (13, 6), (13, 10), (8, 12), (2, 11))).part('hot', p((4, 11), (12, 10), (10, 14), (5, 14))).dots('fan', 3, (5, 4), (9, 3)).dots('gold', 4, (4, 9), (10, 8))
    new('champions_tape').part('tape', o(2, 2, 12, 12)).part('dark', o(5, 5, 9, 9), t=-.4).part('tape', p((10, 9), (14, 12), (12, 14), (8, 11)), t=.4).dots('glove', 3, (4, 4), (10, 4), (4, 10))
    new('left_hook').part('tape', p((10, 10), (14, 12), (12, 15), (8, 13))).part('glove', p((2, 4), (6, 1), (11, 2), (13, 6), (12, 11), (8, 13), (3, 11), (1, 7))).part('glove', p((8, 9), (11, 7), (13, 9), (10, 12)), t=.7).part('gold', r(2, 4, 3, 5), r(1, 7, 2, 8), r(3, 10, 4, 11), t=.6).dots('volt', 4, (0, 2), (1, 1), (0, 11), (5, 0))
    new('chitin_knuckles').part('shell', p((2, 6), (5, 3), (12, 3), (14, 7), (12, 12), (4, 12))).part('dark', o(5, 6, 10, 10), t=-.6).part('gold', o(1, 2, 4, 5), o(5, 1, 8, 4), o(9, 1, 12, 4), t=.5).part('tape', r(5, 11, 11, 13))
    new('smelling_salts').part('glass', p((4, 5), (11, 5), (13, 8), (12, 14), (3, 14), (2, 8))).part('hot', r(4, 9, 11, 13), t=.6).part('gold', r(5, 2, 10, 4)).dots('volt', 4, (7, 0), (10, 0), (12, 2)).dots('tape', 5, (5, 7), (4, 8))
    # Brrtha
    new('frost_wool').part('fur', p((3, 3), (7, 1), (12, 3), (14, 8), (12, 13), (6, 14), (1, 11), (1, 6)), grain=3).part('snow', p((5, 3), (10, 3), (12, 7), (7, 8), (3, 7)), t=.2, rim=0, grain=5).dots('ice', 4, (4, 10), (10, 11), (11, 5), (7, 12))
    new('glacier_shard').part('ice', p((9, 0), (13, 5), (9, 14), (6, 12), (5, 6))).part('ice', p((4, 7), (6, 12), (4, 14), (1, 11)), t=-.4).part('ice', p((12, 7), (14, 10), (12, 14), (10, 12)), t=.5).dots('ice', 5, (8, 3), (8, 4), (7, 6))
    new('cold_shoulder').part('ice', p((1, 9), (4, 4), (10, 3), (14, 8), (14, 12), (9, 10), (2, 13))).part('ice', p((4, 5), (4, 0), (7, 4)), p((8, 4), (11, 0), (11, 5)), t=.6).part('fur', p((2, 12), (9, 10), (14, 12), (13, 15), (3, 15)), grain=7).part('cloth', l((3, 11), (9, 9), (14, 11)), t=.5, rim=0)
    new('brrthas_scarf').part('cloth', o(2, 2, 13, 9)).part('dark', o(5, 4, 10, 6), t=-.5).part('cloth', p((8, 7), (12, 7), (13, 13), (9, 14)), t=.5).part('snow', l((9, 11), (13, 10)), l((4, 8), (4, 3)), rim=0).dots('snow', 5, (9, 15), (11, 15), (13, 14))
    new('snow_globe').part('wood', p((3, 12), (12, 12), (14, 15), (1, 15))).part('glass', o(2, 1, 13, 12), t=-.3).part('snow', p((3, 9), (7, 8), (12, 9), (10, 12), (5, 12)), rim=0).part('shell', p((7, 3), (10, 9), (5, 9)), t=-.5, rim=0).dots('snow', 5, (5, 4), (10, 5), (4, 6), (8, 2), (11, 7))
    # Finn
    new('icebound_tooth').part('ice', p((3, 1), (12, 2), (12, 6), (6, 15), (5, 9)), t=.3).part('gum', p((3, 1), (12, 2), (12, 4), (3, 4)), t=-.2).dots('ice', 5, (6, 6), (6, 7), (7, 9))
    new('shark_hide').part('hide', p((2, 2), (5, 4), (10, 4), (13, 2), (14, 6), (12, 8), (13, 13), (8, 12), (3, 14), (1, 11), (3, 8), (1, 5)), grain=4).part('snow', p((5, 9), (10, 9), (9, 12), (5, 12)), rim=0).dots('hide', 5, (5, 6), (8, 5), (10, 7))
    new('thin_ice').part('ice', p((2, 13), (4, 6), (11, 1), (11, 7), (14, 13))).part('ice', p((6, 7), (10, 3), (10, 12), (5, 12)), t=1, rim=0).part('hide', r(1, 13, 14, 14)).dots('volt', 5, (3, 4), (13, 5), (2, 9))
    new('ice_breaker').part('wood', l((1, 14), (5, 10), w=2)).part('hide', p((3, 8), (8, 13), (7, 14), (2, 9))).part('ice', p((5, 9), (12, 1), (15, 0), (14, 4), (7, 11)), t=.4).part('ice', p((7, 5), (6, 3), (9, 4)), p((11, 9), (13, 9), (11, 6)), t=.8)
    new('ice_skates').part('hide', p((3, 1), (8, 1), (8, 7), (13, 9), (13, 11), (3, 11))).part('snow', r(3, 1, 8, 2), t=.3).part('steel', p((1, 13), (14, 13), (15, 11), (14, 14), (2, 14)), t=.5).part('steel', r(4, 11, 5, 13), r(10, 11, 11, 13)).dots('cloth', 3, (7, 4), (6, 6), (8, 8))
    # Trophies
    new('lucky_lure').part('steel', l((8, 0), (8, 3))).part('glove', o(5, 2, 10, 9)).part('tape', o(6, 6, 9, 10), t=.4, rim=0).part('steel', l((8, 10), (8, 13), (5, 14), (4, 12)), l((8, 12), (11, 14), (12, 12)), t=.6).part('fan', p((3, 5), (5, 4), (5, 8)), p((11, 4), (13, 5), (11, 8)), t=.5).dots('tape', 5, (6, 4)).dots('dark', 1, (9, 5))
    new('pocket_storm').part('fur', o(1, 3, 8, 9), o(5, 1, 12, 8), o(8, 4, 14, 9), t=.3).part('fur', r(2, 7, 13, 9), t=-.2).part('volt', p((8, 8), (11, 8), (9, 11), (11, 11), (6, 15), (8, 12), (6, 12)), t=1, rim=0).dots('volt', 2, (3, 11), (2, 13), (12, 11), (13, 13), (4, 14))
    new('champions_belt').part('glove', p((0, 6), (4, 5), (12, 5), (15, 6), (15, 11), (12, 11), (4, 11), (0, 11)), t=-.4).part('gold', o(4, 2, 11, 13), t=.3).part('blue', o(6, 5, 9, 10), t=.5).part('gold', o(0, 7, 2, 10), o(13, 7, 15, 10)).dots('gold', 5, (6, 3), (5, 5)).dots('hot', 3, (7, 3), (8, 12))
    new('frozen_horn').part('horn', p((1, 11), (4, 8), (9, 7), (12, 4), (13, 0), (15, 5), (13, 10), (8, 13), (4, 15)), t=-.2).part('ice', p((9, 7), (12, 4), (13, 0), (15, 5), (13, 9), (10, 10)), t=.5).part('snow', p((1, 11), (4, 8), (6, 14), (4, 15))).dots('ice', 5, (13, 3), (11, 7)).dots('horn', 1, (7, 9), (7, 11))
    new('finn_fin').part('hide', p((2, 14), (4, 8), (9, 2), (13, 1), (12, 6), (14, 14)), t=.2, grain=3).part('ice', p((9, 2), (13, 1), (12, 6), (9, 7), (7, 5)), t=.6).part('hide', p((1, 13), (15, 13), (14, 15), (2, 15)), t=-.6).dots('snow', 4, (10, 4), (6, 9), (8, 11)).dots('hide', 1, (10, 9), (11, 11))
    # Waddlesworth
    new('royal_decree').part('tape', p((3, 1), (13, 1), (12, 13), (2, 13)), t=-.2).part('tape', r(2, 0, 13, 2), t=.2).part('tape', r(1, 12, 12, 14), t=-.4).dots('fur', 1, (5, 4), (6, 4), (8, 4), (9, 4), (5, 6), (7, 6), (8, 6), (10, 6), (5, 8), (6, 8)).part('glove', o(8, 8, 13, 13), t=.3).dots('gold', 4, (10, 10), (11, 10), (10, 11))
    new('royal_down').part('snow', p((3, 14), (4, 8), (8, 3), (13, 1), (13, 6), (10, 11), (5, 13)), grain=3).part('gold', p((9, 3), (13, 1), (13, 5)), t=.3, rim=0).part('horn', l((2, 15), (6, 9), (11, 4)), t=.2, rim=0)
    new('crown_sardine').part('hide', p((1, 9), (4, 6), (10, 6), (13, 9), (10, 12), (4, 12)), t=.8).part('hide', p((12, 9), (15, 6), (15, 12)), t=.3).part('snow', p((3, 10), (10, 10), (8, 12), (4, 12)), rim=0).dots('dark', 0, (3, 8)).part('gold', p((4, 6), (4, 2), (6, 4), (7, 1), (8, 4), (10, 2), (10, 6)), t=.4)
    new('tiny_crown').part('gold', p((1, 13), (1, 4), (4, 8), (8, 2), (12, 8), (15, 4), (15, 13))).part('gold', r(1, 11, 14, 13), t=.6).part('volt', o(6, 8, 9, 11), t=.4).part('glove', o(2, 9, 4, 11), o(11, 9, 13, 11), t=.5).dots('gold', 5, (1, 3), (8, 1), (14, 3))
    new('tuxedo').part('dark', p((2, 3), (6, 1), (10, 1), (14, 3), (15, 9), (12, 9), (12, 15), (4, 15), (4, 9), (1, 9)), t=1).part('snow', p((6, 1), (10, 1), (9, 14), (7, 14))).part('glove', p((5, 3), (8, 4), (11, 3), (11, 6), (8, 5), (5, 6)), t=.5).dots('gold', 4, (8, 8), (8, 10), (8, 12))
    new('sardine_sceptre').part('gold', l((2, 14), (10, 6), w=2)).part('hide', p((8, 8), (8, 4), (12, 1), (15, 1), (14, 5), (11, 8)), t=.9).part('snow', p((10, 7), (14, 3), (13, 6), (11, 8)), rim=0).dots('dark', 0, (13, 3)).part('gold', o(1, 12, 4, 15), t=.4).dots('glove', 4, (7, 9), (6, 10))
    new('sardine_snack').part('steel', p((1, 8), (14, 8), (13, 14), (2, 14))).part('steel', p((2, 7), (4, 3), (14, 1), (14, 7)), t=.5).part('hide', p((3, 9), (12, 9), (12, 11), (3, 11)), t=1, rim=0).part('hide', p((3, 12), (12, 12), (12, 13), (3, 13)), t=.6, rim=0).dots('dark', 0, (4, 9), (4, 12)).dots('snow', 5, (7, 3), (9, 3))
    # Octavian
    new('extra_hands').part('cloth', l((8, 13), (4, 10), (2, 5), (4, 2), w=3), l((8, 13), (12, 10), (14, 5), (12, 2), w=3)).part('cloth', l((7, 13), (6, 7), (7, 3), w=2), l((9, 13), (10, 7), (9, 3), w=2), t=.7).part('cloth', o(4, 10, 12, 15), t=.2).dots('tape', 4, (2, 6), (3, 8), (14, 6), (13, 8), (7, 6), (10, 6))
    new('grumpy_ink').part('glass', p((4, 5), (12, 5), (14, 9), (13, 14), (3, 14), (2, 9))).part('dark', p((4, 8), (12, 8), (13, 13), (3, 13)), t=.4, rim=0).part('wood', r(6, 1, 10, 4)).dots('glove', 4, (5, 9), (6, 10), (11, 9), (10, 10), (6, 12), (7, 11), (8, 11), (9, 11), (10, 12))
    new('suction_cup').part('cloth', p((6, 1), (10, 1), (10, 6), (14, 11), (14, 14), (2, 14), (2, 11), (6, 6)), t=.4).part('tape', o(2, 11, 14, 15), t=-.2).part('cloth', o(5, 12, 11, 14), t=-.8, rim=0)
    new('captains_hat').part('dark', p((1, 11), (3, 5), (8, 2), (13, 5), (15, 11), (8, 9)), t=1.2).part('gold', l((1, 11), (8, 9), (15, 11)), l((3, 5), (8, 2), (13, 5))).part('tape', o(6, 4, 9, 7), t=.4).dots('dark', 0, (7, 5), (9, 5)).part('glove', p((12, 5), (15, 1), (14, 7)), t=.4)
    new('pocket_anchor').part('wood', l((2, 14), (7, 9), w=2)).part('steel', l((6, 10), (13, 3), w=2), t=-.6).part('steel', l((8, 3), (13, 8), w=2), t=-.2).part('steel', p((7, 1), (10, 3), (7, 5)), p((11, 9), (15, 9), (13, 6)), t=-.4).part('steel', o(12, 1, 15, 4)).dots('dark', 0, (13, 2)).dots('steel', 5, (10, 6))
    new('ink_bomb').part('dark', o(2, 4, 13, 15), t=.9).part('wood', r(6, 2, 9, 4)).part('thread', l((8, 2), (10, 0), (13, 1))).part('volt', o(12, 0, 14, 2), t=.5).dots('thread', 4, (5, 7), (4, 9), (6, 6))
    new('plunger').part('wood', l((9, 7), (15, 1), w=2)).part('glove', p((5, 5), (11, 11), (8, 14), (4, 15), (1, 12), (2, 8)), t=.2).part('glove', l((2, 8), (8, 14)), t=-.8, rim=0)
    # Chip
    new('timber').part('wood', l((8, 15), (8, 10), w=3)).part('shell', p((8, 0), (13, 7), (3, 7)), t=.2).part('shell', p((8, 4), (15, 12), (1, 12)), t=-.3).part('gold', p((0, 13), (6, 15), (0, 15)), t=.6, rim=0).dots('shell', 5, (7, 3), (6, 8), (10, 9))
    new('gnawed_timber').part('wood', p((1, 11), (5, 7), (8, 10), (4, 14)), p((15, 4), (11, 1), (7, 4), (11, 8))).part('amber', p((5, 8), (9, 4), (11, 8), (8, 11)), t=.2, rim=0).part('tape', o(1, 10, 5, 14), t=-.3).dots('wood', 1, (3, 12), (12, 3), (10, 3))
    new('beaver_oil').part('glass', p((5, 4), (11, 4), (13, 8), (12, 15), (4, 15), (3, 8))).part('amber', p((4, 9), (12, 9), (11, 14), (5, 14)), t=-.2, rim=0).part('wood', r(6, 1, 9, 3)).dots('glass', 5, (5, 7), (5, 8), (6, 6))
    new('hard_hat').part('gold', p((2, 10), (3, 5), (7, 2), (10, 2), (13, 5), (14, 10)), t=.3).part('gold', p((0, 10), (15, 10), (15, 12), (0, 12)), t=-.2).part('gold', l((8, 2), (8, 9), w=2), t=1).dots('gold', 5, (5, 5), (4, 6)).dots('wood', 2, (11, 6), (12, 7))
    new('buck_axe').part('wood', l((2, 15), (11, 4), w=2)).part('steel', p((7, 3), (12, 0), (15, 5), (12, 10), (11, 6)), t=.1).part('tape', p((11, 8), (15, 4), (15, 6), (13, 10)), t=.5).dots('steel', 5, (11, 2), (10, 3))
    new('packed_lunch').part('wood', p((1, 6), (14, 6), (14, 14), (1, 14)), t=.5).part('glove', r(1, 6, 14, 8), t=.3).part('steel', l((5, 5), (5, 3), (10, 3), (10, 5))).part('gold', r(7, 7, 8, 9), t=.6).part('shell', p((4, 10), (7, 10), (6, 13), (4, 13)), t=.5, rim=0)
    # Meltdown
    new('pull_yourself_together').part('snow', o(3, 8, 13, 15)).part('snow', o(5, 3, 11, 9), t=.2).part('dark', r(5, 1, 10, 3), r(3, 3, 12, 4), t=1).dots('dark', 0, (6, 5), (9, 5), (8, 10), (8, 12)).part('hot', p((8, 6), (13, 7), (8, 8)), t=.7).part('cloth', l((5, 9), (10, 9)), t=.5).dots('volt', 4, (1, 7), (14, 11), (2, 12))
    new('stubborn_snow').part('snow', p((3, 5), (8, 2), (13, 4), (14, 10), (10, 14), (4, 13), (1, 9)), grain=5).part('ice', p((3, 9), (7, 11), (5, 13)), t=.2, rim=0).dots('ice', 5, (5, 5), (9, 4), (11, 9)).dots('fur', 2, (6, 8), (10, 8), (7, 10), (9, 10))
    new('coal_eye').part('dark', p((3, 5), (7, 2), (12, 4), (14, 9), (10, 14), (4, 12), (2, 9)), t=1, grain=2).dots('hot', 4, (8, 7), (7, 8), (8, 9), (9, 8)).dots('amber', 5, (8, 8)).dots('fur', 4, (5, 5), (4, 7))
    new('carrot_nose').part('hot', p((1, 14), (8, 4), (12, 8)), t=.6).part('shell', p((9, 5), (10, 0), (12, 4)), p((11, 6), (16, 5), (12, 8)), p((10, 5), (14, 1), (12, 7)), t=.5).dots('hot', 1, (6, 9), (8, 9), (5, 12), (9, 6))
    new('carrot_rapier').part('wood', l((1, 15), (4, 12), w=2)).part('hot', p((4, 9), (7, 12), (15, 0)), t=.7).part('shell', p((2, 8), (5, 9), (8, 14), (6, 13)), t=.7).dots('hot', 1, (8, 8), (10, 6), (9, 5)).dots('hot', 5, (11, 4))
    new('avalanche_ball').part('snow', o(3, 2, 14, 13)).part('ice', p((1, 15), (4, 9), (8, 13)), t=.3).part('snow', o(0, 11, 4, 15), o(9, 12, 12, 15), t=-.2).dots('ice', 3, (7, 5), (10, 8), (6, 9), (11, 5)).dots('snow', 5, (6, 4), (5, 5))
    new('hot_cocoa').part('cloth', p((2, 6), (11, 6), (10, 14), (3, 14)), t=.3).part('cloth', l((11, 8), (14, 8), (14, 11), (10, 12))).part('wood', o(2, 4, 11, 7)).part('snow', o(3, 4, 6, 6), o(7, 4, 9, 6), t=.3).dots('tape', 4, (5, 2), (6, 1), (8, 2), (9, 0))
    # Nightcap
    new('night_light').part('steel', p((5, 12), (11, 12), (10, 15), (6, 15)), t=-.4).part('amber', o(3, 2, 12, 12), t=.5).part('amber', o(6, 5, 10, 9), t=1.4, rim=0).dots('amber', 4, (1, 1), (14, 1), (0, 7), (15, 7), (1, 12), (14, 12)).part('hide', p((3, 12), (5, 9), (6, 13)), p((13, 12), (11, 9), (10, 13)))
    new('lantern_gland').part('hide', l((3, 15), (4, 10), (8, 7), w=2)).part('amber', o(6, 2, 14, 10), t=.3).part('amber', o(8, 4, 11, 7), t=1.3, rim=0).dots('amber', 4, (5, 3), (15, 11), (13, 0))
    new('needle_tooth').part('horn', p((4, 14), (2, 11), (6, 6), (14, 1), (9, 9)), t=.3).part('gum', p((1, 12), (3, 10), (6, 13), (4, 15)), t=-.2).dots('horn', 5, (7, 7), (9, 5))
    new('burnt_out_bulb').part('glass', o(3, 1, 12, 10), t=-.8).part('dark', o(5, 5, 10, 9), t=.8, rim=0).part('steel', p((5, 10), (10, 10), (10, 14), (6, 15))).dots('glass', 5, (5, 3), (4, 4)).dots('hot', 2, (7, 6), (8, 6)).dots('steel', 1, (6, 12), (8, 12))
    new('headlamp').part('hide', p((2, 11), (3, 5), (8, 3), (13, 5), (14, 11), (11, 11), (10, 8), (6, 8), (5, 11)), t=.2).part('hide', l((8, 3), (8, 1), (11, 0))).part('amber', o(10, 0, 14, 4), t=.7).dots('amber', 4, (15, 5), (9, 5), (14, 6)).dots('horn', 5, (5, 12), (11, 12))
    new('toothpick').part('hide', l((1, 15), (5, 11), w=2)).part('horn', p((4, 9), (7, 12), (11, 8), (15, 0), (8, 5)), t=.3).part('gold', l((3, 9), (7, 13), w=1), t=.5).dots('horn', 5, (9, 6), (11, 4)).dots('amber', 4, (1, 14))
    new('glow_jar').part('glass', p((4, 4), (11, 4), (13, 7), (13, 14), (2, 14), (2, 7))).part('amber', o(4, 7, 11, 13), t=.4, rim=0).part('steel', r(4, 1, 11, 3)).dots('amber', 5, (6, 9), (9, 11), (8, 8)).dots('glass', 5, (4, 6), (4, 7))
    # Buster
    new('puff_piece').part('gold', o(2, 3, 13, 14), t=.2).part('tape', p((3, 10), (12, 10), (10, 14), (5, 14)), rim=0).part('glove', p((1, 1), (4, 4), (2, 5)), p((7, 0), (9, 3), (6, 3)), p((14, 1), (13, 5), (11, 4)), p((0, 9), (3, 8), (3, 10)), p((15, 9), (12, 8), (12, 10)), rim=0).dots('dark', 0, (5, 7), (10, 7)).dots('snow', 5, (5, 6), (10, 6)).dots('glove', 1, (7, 9), (8, 9))
    new('rude_quill').part('horn', p((1, 15), (4, 9), (13, 1), (8, 12)), t=.3).part('glove', p((7, 6), (14, 0), (11, 7)), t=.2, rim=0).dots('dark', 0, (2, 14), (1, 15), (3, 12)).dots('horn', 5, (7, 8), (9, 6))
    new('doubtful_fillet').part('tape', p((1, 8), (5, 3), (12, 3), (15, 8), (11, 13), (4, 13)), t=.4).part('gum', l((4, 6), (7, 11)), l((7, 5), (10, 11)), l((10, 5), (13, 9)), t=.4, rim=0).part('shell', o(1, 10, 5, 14), t=.3).dots('dark', 1, (6, 4), (11, 4), (9, 8))
    new('deflated_ego').part('gold', p((1, 10), (4, 6), (10, 7), (15, 11), (12, 14), (5, 14)), t=-.2).part('tape', p((3, 12), (12, 12), (9, 14), (6, 14)), rim=0, t=-.3).part('glove', p((4, 7), (3, 3), (6, 6)), p((10, 7), (13, 4), (12, 9)), rim=0).dots('dark', 0, (5, 9), (6, 10), (6, 9), (5, 10), (10, 9), (11, 10), (11, 9), (10, 10)).dots('snow', 4, (14, 3), (15, 1))
    new('prickle_mace').part('wood', l((1, 15), (8, 8), w=2)).part('gold', o(6, 1, 14, 9), t=.1).part('glove', p((9, 0), (11, 0), (10, 3)), p((15, 4), (15, 6), (12, 5)), p((4, 4), (7, 4), (7, 6)), p((9, 11), (10, 8), (12, 9)), p((14, 0), (13, 3), (11, 2)), rim=0).dots('gold', 5, (8, 3), (9, 3))
    new('prickle_bomb').part('shell', o(3, 4, 12, 13), t=.2).part('glove', p((7, 0), (9, 0), (8, 5)), p((0, 7), (0, 9), (4, 8)), p((15, 7), (15, 9), (11, 8)), p((7, 16), (9, 16), (8, 12)), p((1, 1), (3, 1), (5, 6)), p((14, 2), (14, 4), (10, 6)), p((2, 15), (1, 13), (5, 11)), p((14, 15), (15, 13), (10, 11)), rim=0).dots('shell', 5, (6, 6), (5, 7))
    new('risky_sushi').part('snow', p((1, 9), (4, 7), (14, 7), (15, 12), (12, 14), (2, 14)), grain=4).part('hot', p((1, 8), (4, 4), (13, 3), (15, 7), (10, 9), (3, 10)), t=.7).part('dark', p((6, 3), (9, 3), (9, 14), (6, 14)), t=.4).dots('snow', 5, (3, 6), (4, 5), (12, 4), (12, 6)).dots('shell', 4, (14, 13), (15, 14))
    # Atoll
    new('island_time').part('gold', o(1, 5, 14, 15), t=.3).part('volt', o(3, 7, 12, 13), t=-.3).part('wood', l((7, 10), (8, 3), w=1)).part('shell', p((8, 3), (3, 1), (1, 5)), p((8, 3), (13, 0), (15, 4)), p((8, 3), (6, 0), (11, 0)), t=.4).part('gold', o(5, 9, 10, 12), t=.7, rim=0)
    new('island_shell').part('wood', p((2, 9), (5, 3), (11, 3), (14, 9), (10, 14), (5, 14)), t=.4).part('tape', p((6, 5), (10, 5), (12, 9), (8, 12), (4, 9)), t=-.5, rim=0).part('wood', p((7, 6), (9, 6), (10, 9), (8, 11), (6, 9)), t=.9, rim=0).dots('volt', 4, (12, 4), (14, 2))
    new('stubborn_coconut').part('wood', o(2, 2, 14, 14), t=-.2, grain=5).dots('wood', 0, (6, 5), (9, 5), (7, 8), (6, 6), (9, 6), (8, 8)).dots('wood', 5, (4, 6), (5, 4)).part('tape', l((3, 11), (6, 13)), rim=0)
    new('pocket_island').part('volt', p((0, 11), (15, 11), (12, 15), (3, 15)), t=-.6).part('gold', o(2, 8, 13, 13), t=.7).part('wood', l((7, 10), (9, 3), w=1)).part('shell', p((9, 3), (4, 2), (3, 6)), p((9, 3), (13, 1), (14, 6)), p((9, 3), (8, 0), (12, 0)), t=.3).dots('glove', 3, (4, 10), (5, 10)).dots('volt', 5, (2, 12), (11, 13))
    new('shellback').part('wood', p((2, 3), (6, 1), (10, 1), (14, 3), (14, 12), (8, 15), (2, 12)), t=.3).part('tape', p((8, 3), (11, 5), (11, 9), (8, 12), (5, 9), (5, 5)), t=-.3, rim=0).part('wood', p((8, 5), (10, 6), (10, 8), (8, 10), (6, 8), (6, 6)), t=.8, rim=0).part('shell', l((2, 4), (2, 12)), l((14, 4), (14, 12)), t=.2, rim=0)
    new('palm_reader').part('wood', l((2, 15), (9, 6), w=2)).part('shell', p((9, 6), (2, 4), (4, 0)), p((9, 6), (8, 0), (13, 0)), p((9, 6), (15, 3), (15, 8)), p((9, 6), (13, 11), (9, 11)), t=.3).part('wood', o(7, 4, 11, 8), t=-.5).dots('shell', 5, (5, 3), (10, 2), (13, 5))
    new('coconut_bomb').part('wood', o(2, 4, 13, 15), t=0, grain=4).part('thread', l((8, 4), (9, 2), (12, 1))).part('hot', o(11, 0, 14, 3), t=.9).dots('wood', 0, (6, 8), (9, 8), (7, 11), (6, 9), (9, 9)).dots('wood', 5, (4, 8), (5, 6))
    # Sir Tuskwell
    new('full_tilt').part('ice', p((4, 9), (7, 12), (16, 0)), t=.4).part('gold', p((1, 8), (4, 7), (9, 12), (8, 15)), t=.3).part('volt', l((0, 15), (4, 11), w=2), t=-.6).part('glove', p((8, 2), (1, 1), (3, 3), (1, 5), (8, 5)), t=.2).dots('ice', 5, (9, 7), (11, 5))
    new('walrus_ivory').part('horn', p((2, 2), (6, 1), (8, 6), (13, 13), (9, 12), (4, 8)), t=.5).part('gum', p((1, 1), (6, 0), (7, 3), (3, 4)), t=-.2).dots('horn', 2, (6, 7), (8, 10)).dots('horn', 5, (4, 4), (5, 6))
    new('knightly_whisker').part('tape', l((1, 4), (6, 7), (15, 3)), l((1, 8), (7, 9), (15, 8)), l((2, 13), (7, 11), (14, 13)), t=.5).part('glove', p((5, 6), (9, 6), (9, 13), (5, 13)), t=.2).dots('gold', 4, (7, 8), (7, 10))
    new('dented_visor').part('steel', p((2, 12), (2, 6), (5, 2), (11, 2), (14, 6), (14, 12), (8, 15)), t=.1).part('dark', l((4, 8), (12, 8)), t=.2, rim=0).part('gold', l((2, 6), (14, 6)), t=.3, rim=0).dots('dark', 1, (6, 11), (8, 11), (10, 11), (7, 13), (9, 13)).dots('steel', 0, (11, 4), (12, 4), (11, 5)).part('volt', p((7, 2), (10, 0), (15, 1), (11, 3)), t=-.3)
    new('plumed_helm').part('steel', p((2, 14), (2, 8), (5, 5), (11, 5), (14, 8), (14, 14), (11, 14), (10, 10), (6, 10), (5, 14)), t=.3).part('gold', l((2, 8), (14, 8)), t=.4, rim=0).part('volt', p((7, 5), (5, 1), (10, 0), (15, 3), (14, 8), (11, 4)), t=-.4).dots('steel', 5, (5, 7), (4, 9))
    new('icicle_lance').part('wood', l((0, 15), (4, 11), w=2)).part('steel', p((2, 8), (4, 7), (8, 11), (7, 13)), t=.1).part('ice', p((5, 8), (8, 10), (16, 0)), t=.2).dots('ice', 5, (9, 6), (11, 4), (13, 2)).dots('snow', 5, (4, 4), (13, 9))
    new('thrown_gauntlet').part('steel', p((3, 9), (2, 3), (4, 3), (5, 6), (5, 1), (7, 1), (8, 6), (9, 1), (11, 2), (11, 7), (14, 5), (15, 7), (11, 12), (5, 12)), t=.2).part('glove', p((4, 11), (12, 11), (13, 15), (3, 15)), t=.2).dots('gold', 4, (5, 8), (7, 8), (9, 8), (5, 13), (8, 13), (11, 13))
    # Thermidor
    new('chefs_kiss').part('steel', p((0, 12), (15, 12), (13, 15), (2, 15)), t=.3).part('steel', p((2, 12), (3, 7), (8, 4), (13, 7), (14, 12)), t=.6).part('gold', o(7, 2, 9, 5), t=.4).part('glove', p((8, 11), (5, 9), (6, 7), (8, 8), (10, 7), (11, 9)), t=.3, rim=0).dots('steel', 5, (5, 7), (4, 9)).dots('glove', 4, (2, 3), (14, 2), (13, 4))
    new('red_shell').part('glove', p((2, 5), (8, 1), (14, 5), (13, 11), (8, 15), (3, 11)), t=.1).part('glove', l((3, 6), (13, 6)), l((3, 9), (13, 9)), l((5, 12), (11, 12)), t=-.9, rim=0).dots('hot', 4, (6, 4), (7, 3), (5, 8)).dots('hot', 5, (6, 3))
    new('secret_spice').part('glass', p((4, 5), (11, 5), (12, 14), (3, 14))).part('hot', p((4, 8), (11, 8), (11, 13), (4, 13)), t=-.2, rim=0).part('steel', p((4, 1), (11, 1), (12, 5), (3, 5)), t=.2).dots('dark', 0, (6, 2), (8, 2), (10, 2), (7, 3), (9, 3)).part('tape', r(6, 9, 9, 11), rim=0).dots('dark', 0, (7, 10), (8, 10))
    new('tall_toque').part('snow', o(1, 1, 8, 8), o(7, 0, 15, 8), o(4, 0, 11, 6)).part('snow', p((3, 7), (13, 7), (12, 15), (4, 15)), t=-.2).part('glove', r(4, 12, 11, 14), t=.2, rim=0).dots('fur', 3, (6, 9), (9, 9), (6, 10), (9, 10))
    new('claw_cracker').part('wood', l((1, 15), (8, 7), w=2)).part('glove', p((6, 7), (5, 2), (10, 0), (9, 4), (12, 5), (15, 2), (15, 8), (11, 11)), t=.3).dots('hot', 5, (7, 3), (13, 5)).dots('snow', 4, (10, 3), (13, 3))
    new('boiling_soup').part('dark', p((1, 6), (14, 6), (13, 12), (10, 15), (5, 15), (2, 12)), t=1.1).part('hot', o(2, 4, 13, 8), t=.9).part('shell', p((4, 5), (7, 5), (6, 7)), t=.4, rim=0).dots('hot', 5, (9, 5), (10, 6)).dots('snow', 4, (4, 2), (5, 1), (8, 2), (8, 0), (11, 2), (12, 1))
    new('lobster_roll').part('wood', p((1, 9), (4, 5), (13, 5), (15, 9), (12, 14), (4, 14)), t=.7).part('glove', p((2, 7), (4, 3), (7, 5), (9, 2), (12, 4), (14, 7), (8, 9)), t=.5).part('shell', l((3, 9), (13, 9)), t=.5, rim=0).dots('snow', 5, (6, 5), (10, 5), (12, 6)).dots('tape', 5, (5, 11), (9, 11))
    # Plie
    new('spotlight').part('steel', p((1, 2), (5, 0), (9, 5), (5, 8)), t=-.3).part('gold', p((5, 7), (9, 5), (15, 11), (12, 15), (8, 15)), t=.7).part('tape', o(7, 11, 14, 15), t=.4, rim=0).dots('gold', 5, (8, 8), (10, 10), (14, 7), (4, 12)).dots('steel', 5, (4, 2))
    new('swan_quill').part('snow', p((3, 13), (3, 7), (8, 2), (14, 0), (13, 6), (9, 11)), t=.3).part('volt', l((3, 13), (8, 7), (13, 1)), t=.4, rim=0).part('dark', l((1, 15), (3, 13)), t=.4).dots('gum', 4, (6, 11), (7, 11))
    new('silk_ribbon').part('gum', p((8, 7), (1, 2), (1, 10)), p((8, 7), (15, 2), (15, 10)), t=.9).part('gum', p((7, 8), (3, 15), (7, 14)), p((9, 8), (13, 15), (9, 14)), t=.6).part('gum', o(6, 5, 10, 9), t=.2).dots('gum', 5, (3, 5), (13, 5))
    new('tiny_tiara').part('steel', p((1, 13), (1, 9), (4, 10), (5, 5), (7, 8), (8, 2), (9, 8), (11, 5), (12, 10), (15, 9), (15, 13)), t=.5).part('volt', o(6, 8, 9, 11), t=.5).dots('gum', 5, (5, 4), (11, 4), (8, 1), (3, 11), (12, 11)).dots('steel', 5, (4, 12), (10, 12))
    new('dancing_slippers').part('gum', p((1, 11), (3, 8), (6, 10), (11, 11), (14, 14), (3, 14)), t=.8).part('gum', p((5, 7), (7, 4), (10, 6), (14, 8), (15, 10), (9, 10)), t=.4).part('gum', l((2, 8), (4, 2), (1, 0)), l((7, 4), (9, 1), (13, 1)), t=.6, rim=0).dots('gum', 5, (4, 10), (9, 7))
    new('quill_fencer').part('steel', l((0, 15), (4, 11), w=2), t=-.2).part('gum', p((2, 9), (4, 8), (8, 12), (7, 14)), t=.8).part('snow', p((5, 8), (8, 11), (12, 6), (16, 0), (9, 3)), t=.3).part('volt', l((6, 10), (15, 1)), t=.6, rim=0)
    new('feather_fan').part('snow', p((8, 13), (0, 7), (3, 3)), p((8, 13), (13, 3), (16, 7)), t=-.1).part('snow', p((8, 13), (3, 3), (8, 0), (13, 3)), t=.3).part('gum', l((8, 13), (2, 5)), l((8, 13), (8, 1)), l((8, 13), (14, 5)), t=.6, rim=0).part('gum', o(6, 11, 10, 15), t=.3).dots('gum', 5, (1, 7), (5, 2), (11, 2), (15, 7))
    return out

if __name__ == '__main__':
    import sys
    a = icons(); s = Image.new('RGB', (10 * 104, (len(a) + 9) // 10 * 104), (60, 58, 64))
    for i, ic in enumerate(a.values()): b = ic.im.resize((96, 96), 0); s.paste(b, (i % 10 * 104 + 4, i // 10 * 104 + 4), b)
    s.save(sys.argv[1])
