"""Paints the fallen star block (three heats of one 3D model) and the sheet the falling star is drawn from.
Original art. The sheet's places are used by eternia.vfx.StarfallFx."""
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
    """1024x1024. The places below are in quarters of a pixel's count: 256 across, as eternia.vfx.StarfallFx reads them."""
    import numpy as np
    from scipy.ndimage import distance_transform_edt, gaussian_filter
    import generate_breath_fx as cartoon
    from generate_breath_fx import S, xx, yy, C, cel, cut, poly, star, flare, inked, art, ramp as tone_ramp
    out = np.zeros((1024, 1024, 4), np.uint8)
    def put(x, y, pic): out[y * 4:y * 4 + pic.shape[0], x * 4:x * 4 + pic.shape[1]] = pic
    glow = [rgb(c) for c in (0x1b1250, 0x2f5bff, 0x2fd0ff, 0xa8f7ff, 0xffffff)]; gold = [rgb(c) for c in (0x7a2a78, 0xff7fb0, 0xffcf5a, 0xfff3b8, 0xffffff)]
    # Fire: four panels of 64x128, more and more torn. White and greys, because the bands colour it. Repeats up and down.
    g = np.random.default_rng(77); thick, light, line = cartoon.flow('fire', g); light = light / (np.abs(light).std() * 2); r = cartoon.rank(gaussian_filter(thick, 1, mode='wrap')); q = cartoon.P
    for k, cover in enumerate((1, .82, .64, .44)):
        on = np.tile(r > 1 - cover, (3, 3)); d = distance_transform_edt(on)[q:2 * q, q:2 * q] if cover < 1 else np.full((q, q), 99.); away = distance_transform_edt(~on)[q:2 * q, q:2 * q]
        v = .90 + .09 * np.round(np.clip(light, -1.2, 1.2) * 3) / 3 + .3 * line; v = np.where(d < 3, .62, np.where(d < 7, 1, v)); v = np.clip(gaussian_filter(v, .6, mode='wrap'), .4, 1)
        pic = np.dstack([v * 255] * 3 + [np.clip(.1 + (d - away) * .3, 0, 1) * 255]).astype(np.uint8); put(k * 64, 0, np.concatenate([pic, pic]))
    # 32x32 pictures. 0 and 1: a cool and a golden star, four long rays and four short ones.
    for n, tones in enumerate((glow, gold)):
        a, b = np.abs(xx - 16) / 15.4, np.abs(yy - 16) / 15.4; c, e = np.abs(xx + yy - 32) / 15, np.abs(xx - yy) / 15; k = np.minimum(a ** .5 + b ** .5, c ** .55 + e ** .55 + .22)
        put(n * 32, 128, cut(np.dstack([tone_ramp(tones, np.interp(k, (0, .55, .8, .93, 1.02), (4.4, 4, 3, 2, .8))), (k < 1.02) * 255.])))
    # 2 and 3: splinters of the crust, faceted, glowing at one end.
    crust = [rgb(c) for c in (0x120f26, 0x2d2851, 0x433c6e, 0x6f66a6, 0xb9b0f0)]
    for n in (2, 3):
        g = np.random.default_rng(n); m = poly([(16 + math.cos(i * .7) * g.uniform(8, 14), 16 + math.sin(i * .7) * g.uniform(10, 15)) for i in range(9)]); d, s, who, ox, oy = cartoon.cells(16, g); facet = g.uniform(0, 1, 16)[who] * .6 + .4 - .02 * (s - d < 3) * 20
        cold, hot = cel(m, crust, facet - (xx + yy) / 90, None, .12), cel(m, glow, .3 + facet * .3 + yy / 40, None, .1); k = S(yy + 3 * cartoon.GRAIN[n], 17, 21)[..., None]; put(n * 32, 128, cut(cold * (1 - k) + hot * k))
    # 4 to 7: one billow of smoke that comes apart.
    night = [rgb(c) for c in (0x1b1250, 0x33248a, 0x5a45c0, 0x9a90f4, 0xd8f4ff)]
    for n in range(4): heat, a = art('puff', (2, 6, 9, 11)[n], 4, 4, .2); lo, hi = np.percentile(heat[a > .3], (3, 98)); put(128 + n * 32, 128, cut(inked(np.clip((heat - lo) / (hi - lo), 0, 1), a, night, .3, .6)))
    # 64x64 at (0, 160): the burning stone's skin. Dark pitted plates, white-hot cracks with fire creeping out of them.
    g = np.random.default_rng(5); d, s, who, ox, oy = cartoon.cells(26, g); gap = s - d + 3 * cartoon.tiled(q, q, 8, 8, g, 4); lit = -(ox + oy) / 40 + .3 * cartoon.tiled(q, q, 14, 14, g, 4)
    skin = np.where((gap < 9)[..., None], tone_ramp(glow, np.interp(gap, (0, 3, 6, 9), (4, 4, 2.6, 1.2))), tone_ramp(crust, 1.6 + 1.3 * lit + g.uniform(-.5, .5, 26)[who])); put(0, 160, np.dstack([skin, np.full((q, q), 255)]).astype(np.uint8))
    # 64x64 at (64, 160) and (192, 160): the flash of the landing, drawn twice. At (128, 160): a round soft light. (240, 240): plain white.
    for n, x in enumerate((64, 192)):
        f = flare('light', n, glow); near = distance_transform_edt(f[..., 3] == 0, return_indices=True)[1]; f[..., :3] = f[..., :3][near[0], near[1]]; put(x, 160, np.clip(f, 0, 255).astype(np.uint8))
    k = np.clip(1 - np.hypot(xx - 16, yy - 16) / 16, 0, 1); put(128, 160, np.dstack([np.full((C, C, 3), 255), 255 * k * k * (3 - 2 * k)]).astype(np.uint8))
    out[224 * 4:, 224 * 4:] = 255; save(Image.fromarray(out, 'RGBA'), 'fx/starfall.png')
    (root / 'textures/fx/starfall.png.mcmeta').write_text('{ "texture": { "blur": true, "clamp": true } }\n')

block(); sheet()
