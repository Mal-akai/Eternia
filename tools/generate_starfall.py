"""Paints the fallen star block (three heats of one 3D model) and the sheet the falling star is drawn from.
Original pixel art. The sheet's places are used by eternia.vfx.StarfallFx."""
from pathlib import Path
import json, math, random
from PIL import Image
root = Path(__file__).resolve().parents[1] / 'src/main/resources/assets/eternia'

def rgb(h): return (h >> 16 & 255, h >> 8 & 255, h & 255)
def mix(a, b, k): k = max(0, min(1, k)); return tuple(round(x + (y - x) * k) for x, y in zip(a, b))
def ramp(colors, k):
    k = max(0, min(.9999, k)) * (len(colors) - 1); i = int(k)
    return rgb(colors[i]) if k - i < .5 else rgb(colors[i + 1])      # hard steps between tones, as pixel art has
def noise(seed, wrap=None):
    r = random.Random(seed); grid = {}
    def at(x, y):
        if wrap: x, y = x % wrap[0], y % wrap[1]
        if (x, y) not in grid: grid[x, y] = random.Random(f'{seed}/{x}/{y}').random()
        return grid[x, y]
    def f(x, y):
        i, j = math.floor(x), math.floor(y); u, v = x - i, y - j; u, v = u * u * (3 - 2 * u), v * v * (3 - 2 * v)
        return (at(i, j) * (1 - u) + at(i + 1, j) * u) * (1 - v) + (at(i, j + 1) * (1 - u) + at(i + 1, j + 1) * u) * v
    return f
def save(im, name): p = root / 'textures' / name; p.parent.mkdir(parents=True, exist_ok=True); im.save(p)
def write(name, data): p = root / name; p.write_text(json.dumps(data, separators=(',', ':')).replace('},{"from"', '},\n{"from"') + '\n')

ROCK = [0x120f26, 0x1e1a3a, 0x2d2851, 0x433c6e, 0x5f5891, 0x8780b8]
HEATS = {  # the glow that eats into the rims of the crust, the living core inside, how strongly the core shines
    'hot': ([0x2a6cff, 0x43d8ff, 0xd8ffff], [0x1f7dff, 0x35c8ff, 0x8ff4ff, 0xe8ffff, 0xffffff], 15),
    'warm': ([0x4b2fb0, 0x5a7dff, 0x7fe6ff], [0x3a1f9e, 0x4a57e8, 0x3fb4ff, 0x8ff0ff, 0xf2ffff], 13),
    'cold': ([0x39306a, 0x4b5fae, 0x6fb8d8], [0x1a1246, 0x33237e, 0x2f62b8, 0x3fc0d8, 0xc8fbff], 9)}
# Pieces of crust with cracks between them: from, to. None lines up with another, and each stands out its own amount.
CRUST = [((-.5, 0, -.4), (7.6, 7, 5)), ((9, 0, .3), (16.4, 6, 7)), ((.4, 0, 6), (6, 5, 16.5)), ((7, 0, 8), (16.6, 7, 12)), ((7, 0, 13), (15.5, 8, 16.3)),
         ((.2, 8, .6), (5, 13.6, 8)), ((6, 8, -.6), (12, 15.6, 6)), ((13, 7, .8), (16.2, 13, 7)), ((-.6, 6, 9), (5, 14.8, 15.6)), ((6, 9, 7), (10, 16.4, 12)),
         ((11, 8, 8), (16.5, 15, 14)), ((6, 9, 13), (10, 13.4, 16.6)), ((11, 9, 15), (15, 13, 16)), ((1, 14, 2), (4, 15, 7))]
SHARDS = [((11.5, 12, 2), (13.5, 20, 4), 'z', -22.5), ((3, 12, 6.8), (5, 18.5, 8.8), 'x', -22.5), ((13.6, 4, 7), (15.6, 11.5, 9), 'z', -45), ((3.5, 6, 14), (5, 12, 15.5), 'x', 45), ((9.8, 13, 12), (11.3, 19, 13.5), 'x', 22.5),
          ((13.6, 12, 3.6), (14.7, 17, 4.7), 'x', 22.5), ((1.8, 12, 8.6), (2.9, 16.6, 9.7), 'z', 22.5), ((14.6, 5, 5), (15.7, 10, 6.1), 'z', -22.5)]
SIDES = {'north': (0, 1), 'south': (0, 1), 'west': (2, 1), 'east': (2, 1), 'up': (0, 2), 'down': (0, 2)}
SHINE = {'up': .3, 'north': .06, 'south': .06, 'west': 0, 'east': 0, 'down': -.2}

def block():
    size = 80; spots = []; x = y = row = 0
    for n, (a, b) in enumerate(CRUST):                                   # give every face a patch of its own
        for side, (i, j) in SIDES.items():
            w, h = (max(1, round(b[k] - a[k])) for k in (i, j))
            if x + w > size: x, y, row = 0, y + row, 0
            spots.append((n, side, x, y, w, h)); x += w; row = max(row, h)
    assert y + row <= size, y + row
    for heat, (rim, core, shine) in HEATS.items():
        im = Image.new('RGBA', (size, size), rgb(ROCK[1]) + (255,)); px = im.load()
        for n, side, x, y, w, h in spots:
            r = random.Random(f'{n}{side}'); f = noise(f'{n}{side}')
            pits = [(r.uniform(1, w - 1), r.uniform(1, h - 1), r.uniform(.9, 1.6)) for _ in range(w * h // 34)]
            for u in range(w):
                for v in range(h):
                    k = .4 + .5 * (f(u * .4, v * .4) - .5) + SHINE[side] + .1 * (1 - (u + v) / (w + h))
                    for cx, cy, cr in pits:                              # craters: dark bowl, light lip below
                        d = math.hypot(u + .5 - cx, v + .5 - cy)
                        if d < cr: k -= .24
                        elif d < cr + .9 and v + .5 > cy: k += .16
                    if v == 0 or u == 0: k += .17
                    if v == h - 1 or u == w - 1: k -= .16
                    c = ramp(ROCK, k)
                    edge = min(u, v, w - 1 - u, h - 1 - v)               # heat licks in from the cracks, unevenly
                    burn = f(u * .8 + 40, v * .8) - edge * .8 - {'hot': .16, 'warm': .38, 'cold': .58}[heat]
                    if burn > 0 and min(w, h) > 2: c = ramp(rim, burn * {'hot': 1.9, 'warm': 2.2, 'cold': 2.4}[heat])
                    elif r.random() < .008: c = rgb(0xd8b46a if r.random() < .5 else 0xb9a8ff)   # flecks of metal
                    px[x + u, y + v] = c + (255,)
        save(im, f'block/star_crust_{heat}.png')
        # The core shimmers: eight frames that run into each other and round again.
        frames = 8; strip = Image.new('RGBA', (16, 16 * frames)); sp = strip.load(); f, g = noise('core', (4, 4)), noise('drift', (4, 4))
        r = random.Random(4); stars = [(r.randrange(16), r.randrange(16), r.randrange(frames)) for _ in range(11)]
        for n in range(frames):
            a = n / frames * 2 * math.pi
            for u in range(16):
                for v in range(16):
                    k = f(u / 4 + math.cos(a) * .55, v / 4 + math.sin(a) * .55) * .62 + g(u / 4 - math.sin(a) * .5, v / 4 + math.cos(a) * .5) * .42
                    k = abs(k - .5) * 2.6; k = 1 - k if heat != 'cold' else .72 - k   # bright veins where the noise crosses its middle
                    sp[u, n * 16 + v] = ramp(core, k) + (255,)
            for u, v, when in stars:
                near = min((n - when) % frames, (when - n) % frames)
                if near == 0:
                    for du, dv in ((0, 0), (1, 0), (-1, 0), (0, 1), (0, -1)): sp[(u + du) % 16, n * 16 + (v + dv) % 16] = rgb(core[4] if du == dv == 0 else core[3]) + (255,)
                elif near == 1: sp[u, n * 16 + v] = rgb(core[4]) + (255,)
        save(strip, f'block/star_core_{heat}.png')
        (root / f'textures/block/star_core_{heat}.png.mcmeta').write_text(json.dumps({'animation': {'frametime': {'hot': 3, 'warm': 5, 'cold': 9}[heat], 'interpolate': True}}) + '\n')
        elements = []
        def box(a, b, faces, **more): elements.append({'from': list(a), 'to': list(b), **more, 'faces': faces})
        whole = {s: {'texture': '#core', 'uv': [0, 0, 16, 16]} for s in SIDES}
        box((1.6, .6, 1.6), (14.4, 12.6, 14.4), whole, light_emission=shine, shade=False)
        for n, (a, b) in enumerate(CRUST):
            k = 16 / size
            box(a, b, {s: {'texture': '#crust', 'uv': [x * k, y * k, (x + w) * k, (y + h) * k]} for m, s, x, y, w, h in spots if m == n}, light_emission=3 if heat == 'hot' else 0)
        for n, (a, b, axis, angle) in enumerate(SHARDS):
            tall = b[1] - a[1]; wide = b[0] - a[0]; u = n % 2 * 8; turn = {'origin': [(a[0] + b[0]) / 2, a[1], (a[2] + b[2]) / 2], 'axis': axis, 'angle': angle}
            box(a, b, {s: {'texture': '#shard', 'uv': [u + i * 2, 1, u + i * 2 + 2, 1 + tall]} for i, s in enumerate(('north', 'east', 'south', 'west'))} | {'up': {'texture': '#shard', 'uv': [u, 2, u + 2, 4]}}, rotation=turn, light_emission=shine - 2)
            tip = wide * .27                                             # a narrower point on top
            box((a[0] + tip, b[1], a[2] + tip), (b[0] - tip, b[1] + 1.4, b[2] - tip), {s: {'texture': '#shard', 'uv': [u + 2, 1, u + 3, 2]} for s in ('north', 'east', 'south', 'west', 'up')}, rotation=turn, light_emission=shine)
        write(f'models/block/star_fragment_{heat}.json', {'parent': 'minecraft:block/block', 'ambientocclusion': False, 'textures': {'particle': f'eternia:block/star_core_{heat}', 'crust': f'eternia:block/star_crust_{heat}', 'core': f'eternia:block/star_core_{heat}', 'shard': 'eternia:block/star_shard'}, 'elements': elements})
    im = Image.new('RGBA', (16, 16)); px = im.load()                     # crystal: pale at the tip, a lit and a dark side
    for n, tones in enumerate(([0xffffff, 0xc8fbff, 0x6fe6ff, 0x3a9ff0, 0x3452c0, 0x2a2478], [0xffffff, 0xffd8ff, 0xe69cff, 0xa866f0, 0x6a3cc0, 0x35206e])):
        for u in range(8):
            for v in range(16):
                k = v / 9.5 + (u // 2 % 4) * .06 + (.1 if u % 2 else -.05) + (.12 if (v * 3 + u * 5) % 11 == 0 else 0)
                px[n * 8 + u, v] = ramp(tones, k) + (255,)
    save(im, 'block/star_shard.png')
    (root / 'models/block/star_fragment.json').unlink(missing_ok=True)
    write('blockstates/star_fragment.json', {'variants': {f'heat={h}': {'model': 'eternia:block/star_fragment_' + ('cold' if h == 0 else 'warm' if h < 7 else 'hot')} for h in range(13)}})

def sheet():
    im = Image.new('RGBA', (256, 256)); px = im.load()
    # Fire: four 64x128 panels, more and more torn. White and greys, because the bands colour it. Repeats up and down.
    f, g = noise('fire', (8, 8)), noise('lick', (16, 8))
    for panel in range(4):
        for x in range(64):
            for y in range(128):
                k = f(x / 8 + math.sin(y / 128 * 2 * math.pi) * .8, y / 16) * .6 + g(x / 4, y / 16) * .4
                if k < [0, .3, .42, .52][panel]: continue
                tone = 255 if k > .62 else 236 if k > .5 else 208 if k > .38 else 178
                px[panel * 64 + x, y] = (tone, tone, tone, 255)
    # 32x32 pictures. 0 and 1: a cool and a golden star with four points.
    for n, tones in enumerate(([0xffffff, 0xc8fbff, 0x5fdcff, 0x3a6cff], [0xffffff, 0xfff3b8, 0xffcf5a, 0xff7fb0])):
        for x in range(32):
            for y in range(32):
                a, b = abs(x - 15.5) / 15.5, abs(y - 15.5) / 15.5; k = a ** .5 + b ** .5
                if k < 1.02: px[n * 32 + x, 128 + y] = rgb(tones[0 if k < .66 else 1 if k < .8 else 2 if k < .93 else 3]) + (255,)
    # 2 and 3: splinters of the crust, glowing at one end.
    for n in (2, 3):
        r = random.Random(n); points = [r.uniform(8, 14) for _ in range(9)]; h = noise(f'splinter{n}')
        for x in range(32):
            for y in range(32):
                dx, dy = x - 15.5, y - 15.5; a = (math.atan2(dy, dx) / (2 * math.pi) % 1) * 9; i = int(a)
                edge = points[i % 9] + (points[(i + 1) % 9] - points[i % 9]) * (a - i); d = math.hypot(dx, dy)
                if d > edge: continue
                k = .5 - (dx + dy) / 44 + (h(x / 3, y / 3) - .5) * .5
                c = ramp(ROCK[1:], k)
                if y > 17 + 5 * h(x / 4 + 7, 1): c = ramp([0x3a6cff, 0x43d8ff, 0xd8ffff, 0xffffff], (y - 17) / 12)
                if edge - d < 1.4: c = rgb(0x8ff4ff if y > 17 else 0x120f26)
                px[n * 32 + x, 128 + y] = c + (255,)
    # 4 to 7: one billow of smoke that comes apart.
    r = random.Random(12); lumps = [(16 + math.cos(i * .9) * r.uniform(4, 7.5), 17 + math.sin(i * .9) * r.uniform(3, 6.5), r.uniform(5, 7.5)) for i in range(7)]; h = noise('smoke')
    for n in range(4):
        for x in range(32):
            for y in range(32):
                best = None
                for cx, cy, cr in lumps:
                    d = math.hypot(x - cx, y - cy) / cr
                    if d < 1:
                        z = math.sqrt(1 - d * d); light = .12 + .5 * z - .42 * (y - cy) / cr - .2 * (x - cx) / cr
                        if best is None or z * cr > best[0]: best = (z * cr, light, d)
                if best is None or h(x / 3.2, y / 3.2) < [0, .33, .5, .64][n]: continue
                c = ramp([0x1b1250, 0x2c1f78, 0x4a35a8, 0x7560d8, 0xa8a0f8, 0xd8f4ff], best[1])
                if best[0] < 2.2: c = rgb(0x1b1250)
                px[128 + n * 32 + x, 128 + y] = c + (255,)
    # 64x64 at (0, 160): the burning stone's skin. Dark plates, white-hot cracks.
    cells = [(random.Random(f'c{i}').uniform(0, 64), random.Random(f'd{i}').uniform(0, 64)) for i in range(26)]; h = noise('skin', (16, 16))
    for x in range(64):
        for y in range(64):
            wx, wy = x + 4 * (h(x / 4, y / 4) - .5), y + 4 * (h(y / 4 + 5, x / 4) - .5)
            d = sorted(math.hypot((wx - cx + 32) % 64 - 32, (wy - cy + 32) % 64 - 32) for cx, cy in cells); gap = d[1] - d[0]
            c = ramp([0xffffff, 0xd8ffff, 0x6fe8ff, 0x2f8cff], gap / 2.6) if gap < 2.6 else ramp(ROCK[1:], .3 + (gap - 2.6) * .05 + .5 * (h(x / 2, y / 2) - .4))
            px[x, 160 + y] = c + (255,)
    # 64x64 at (128, 160): a round soft light. (240, 240): plain white.
    for x in range(64):
        for y in range(64):
            k = max(0, 1 - math.hypot(x - 31.5, y - 31.5) / 31.5); px[128 + x, 160 + y] = (255, 255, 255, round(255 * k * k * (3 - 2 * k)))
    for x in range(232, 248):
        for y in range(232, 248): px[x, y] = (255, 255, 255, 255)
    save(im, 'fx/starfall.png')

block(); sheet()
