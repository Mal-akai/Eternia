"""Statues of heroes: the marks of chisel and weather on each stone, what the heroes hold, plinths, the sheet, and their models.
Run: python3 tools/generate_statues.py. The tones of each stone are read from client/StoneSkin.java."""
import json, re
from pathlib import Path
import numpy as np
from PIL import Image
from scipy.ndimage import gaussian_filter as soft
R = Path(__file__).resolve().parents[1]; A, D = R / 'src/main/resources/assets/eternia', R / 'src/main/resources/data'
def write(p, v): p.parent.mkdir(parents=True, exist_ok=True); p.write_text(json.dumps(v, separators=(',', ':')) + '\n')
java = (R / 'src/main/java/eternia/statue/client/StoneSkin.java').read_text()
rgb = lambda h: np.array([int(h[i:i+2], 16) for i in (0, 2, 4)], float)
TONES = {m.lower(): [rgb(x) for x in re.findall(r'0x(\w{6})', v)] for m, v in re.findall(r'case (\w+) -> new int\[\] \{(.*?)\}', java)}
STAIN = {m.lower(): rgb(v) for m, v in re.findall(r'case (\w+) -> 0x(\w{6});', java)}
ACCENT = {k: [rgb(x) for x in v.split()] for k, v in dict(
    marble='3a2208 5c380c 865612 ad7a1e d09d33 e8bd55 f8dc8a fff4c8', bronze='3b1f12 5e331b 864c26 ab6933 c98745 e0a562 f2c68c ffe7bd', sandstone='16332f 1f4b44 2e675c 418476 5ca291 7fbfab a8d8c5 d6f2e4',
    iron='35130a 5b2210 863818 b05224 cf7135 e5944f f5ba7a ffe0b0', oak='2d2012 49351b 6a4e25 8b6a32 aa8743 c5a55d dcc280 f3e2b2', slate='2a3038 434c57 606b78 7f8b98 9faab5 bcc6cf d8e0e6 f6fafc', stone='23262a 383c42 50555d 6a7079 868d96 a3aab2 c2c8ce e6eaee').items()}
def noise(seed, s, shape=(64, 64)):
    g = np.random.default_rng(seed); s = s if isinstance(s, tuple) else (s, s); o = soft(g.standard_normal(shape), s, mode='wrap'); return o / o.std()
def paint(tones, v): return np.array(tones)[np.clip(np.floor(v), 0, 7).astype(int)]

# ---- marks: red how much lighter or darker (128 is neither), green how much the weather stains it ----
def marks(m, seed, shape=(64, 64)):
    """In tones of light (-1 to 1) and stain (0 to 1)."""
    n, f = lambda k, s: noise(seed + k, s, shape), noise(seed, .55, shape); light = .035 * f; stain = np.zeros(shape); Y, X = np.mgrid[:shape[0], :shape[1]]
    if m == 'marble': vein = np.abs(n(1, 3.2) + .35 * n(2, 1)); light -= np.where(vein < .10, .15, np.where(vein < .24, .06, 0)); stain = np.where((vein < .10) & (n(3, 5) > .2), .35, 0)
    elif m == 'bronze': drip = n(1, (6, .8)) + .6 * n(2, 2.2); stain = np.select([drip > 1.5, drip > 1, drip > .55], [.85, .6, .28], 0); light += np.where(n(4, .8) > 1.7, .1, 0)
    elif m == 'sandstone': light += .06 * np.sign(n(1, (.9, 7))) * (np.abs(n(1, (.9, 7))) > .7); light -= np.where(n(2, .6) > 1.9, .14, 0); stain = np.where(n(3, (1.1, 6)) > 1.1, .3, 0)
    elif m == 'iron': light += np.where(n(1, 1.3) > 1.2, .07, 0) - np.where(n(2, .7) > 1.7, .1, 0); rust = n(3, 2.4); stain = np.select([rust > 1.9, rust > 1.4], [.7, .35], 0)
    elif m == 'oak': g = n(1, (9, .7)); light += .075 * np.clip(np.round(g), -2, 2); stain = np.where(g < -1.5, .45, 0)
    elif m == 'slate': light += .05 * np.sign(n(1, (.7, 4))) * (np.abs(n(1, (.7, 4))) > .9); moss = n(3, 2.2); stain = np.select([moss > 1.9, moss > 1.45], [.55, .28], 0)
    else: light -= np.where(n(1, .7) > 1.6, .12, 0); light += np.where(n(2, 1) > 1.5, .07, 0); moss = n(3, 2); stain = np.select([moss > 1.7, moss > 1.25], [.6, .3], 0)
    return light, stain

# ---- things in a hero's hand: u, v, and the box, as in client/StatueModel.java ----
BOX = dict(blade=(64, 0, 2, 14, 1), guard=(72, 0, 6, 1, 2), grip=(72, 4, 1, 4, 1), knob=(76, 4, 2, 1, 2), skull=(64, 20, 6, 5, 7), snout=(64, 34, 4, 3, 6), horn=(90, 20, 1, 1, 5), orb=(94, 0, 3, 3, 3), book=(94, 8, 8, 1, 6),
    staff=(124, 0, 1, 28, 1), lantern=(104, 30, 4, 5, 4), leaves=(104, 40, 5, 5, 5), shield=(64, 48, 8, 11, 1), cloth=(84, 44, 8, 14, 1), wing=(102, 50, 12, 13, 1))
def faces(u, v, w, h, d): return dict(top=(u+d, v, w, d), under=(u+d+w, v, w, d), right=(u, v+d, d, h), front=(u+d, v+d, w, h), left=(u+d+w, v+d, d, h), back=(u+2*d+w, v+d, w, h))
BASE = dict(top=5.9, front=4.6, left=3.7, right=4.1, back=3.9, under=2.2)
def thing(px, name, m, seed):
    g = np.random.default_rng(seed)
    for side, (x, y, w, h) in faces(*BOX[name]).items():
        if min(w, h) < 1: continue
        t = ACCENT[m]; Y, X = np.mgrid[:h, :w].astype(float); v = np.full((h, w), BASE[side]) + g.uniform(-.45, .45, (h, w)) + .9 * (1 - Y / max(h, 2)) - .5
        if w > 2 and h > 2: v[0] += 1.1; v[:, 0] += .7; v[-1] -= 1.3; v[:, -1] -= 1
        flat = side in ('front', 'back')
        if name == 'blade' and flat: v[:, 0] = 6.9; v[:, 1] = 4.2 + .6 * (np.arange(h) % 5 == 2); v[0] = 7
        if name in ('grip', 'staff'): v = np.where((Y.astype(int) + X.astype(int)) % 3 == 0, 2.2, 3.6) if name == 'grip' else 4 + 1.4 * np.sin(Y * 1.1 + X) + (Y.astype(int) % 7 == 0) * 1.4
        if name == 'skull':
            if side in ('left', 'right'): v[1:3, 2:5] = [[1, 0, 2], [3, 1, 5]]; v[4, ::2] = 1.5
            if side == 'front': v[1:3, 1] = v[1:3, 4] = .5; v[3, 2:4] = 1.5
            if side == 'top': v[:, 2:4] += 1; v[2::2, 2:4] -= 1.8
        if name == 'snout':
            if side == 'front': v[0, 0] = v[0, 3] = .5; v[2] = [6.5, 1, 1, 6.5]
            if side in ('left', 'right'): v[1] = 1.3; v[2] = np.where(np.arange(w) % 2, 6.8, 1)
        if name == 'horn': v = 3 + 2 * (np.arange(h * w).reshape(h, w) % 2) + X * .3
        if name == 'book' and side == 'top': v[:] = 7; v[1:-1:1, 1:3] = np.where(g.random((h-2, 2)) > .25, 4.9, 7); v[1:-1, 5:7] = np.where(g.random((h-2, 2)) > .25, 4.9, 7); v[:, 3:5] = [3.6, 5.6]; v[0, 0] = v[-1, -1] = 5.5
        if name == 'orb': v += 1.2; v[0, 0] = 7.5
        if name == 'shield' and flat:
            v[:] = 3.1 + g.uniform(-.3, .3, (h, w)); rim = (X == 0) | (X == w-1) | (Y == 0) | (Y == h-1); v[rim] = 5.8; v[:, -1] -= 1.6; v[-1] -= 1.6
            r = np.hypot(X - 3.5, Y - 5); v[(r < 1.2)] = 7; v[(r >= 1.2) & (r < 3.6) & ((np.abs(X - 3.5) < 1) | (np.abs(Y - 5) < .6))] = 5.3; v[0, 0] = v[-1, 0] = v[0, -1] = v[-1, -1] = 2
        if name == 'cloth' and flat:
            v = 3.6 + 1.5 * np.sin(X * 1.25 + Y * .22) + g.uniform(-.25, .25, (h, w)); v[0] = 6.4; v[1] = 2; r = np.abs(X - 3.5) + np.abs(Y - 6) * .8; v[(r > 1.4) & (r < 2.9)] = 6.7; v[r < .8] = 7; v[-2] = 5.9; v[-1] = np.where(X[-1] % 2 == 0, 5.2, 1.6)
        if name == 'lantern' and side not in ('top', 'under'): v[:] = 7.2; v[0] = v[-1] = 3; v[:, 0] = 4.4; v[:, -1] = 2.6; v[2:4, 1:3] = 7.9
        if name == 'leaves': k = (X.astype(int) * 2 + Y.astype(int) * 3 + g.integers(0, 2, (h, w))) % 5; v = BASE[side] + np.choose(k, [1.6, .5, -.7, .9, -1.8])
        c = paint(t, v)
        if name == 'wing':
            t = TONES[m]; v = BASE[side] + g.uniform(-.3, .3, (h, w)) - .6
            if flat:
                # Long feathers of stone, laid over each other in three rows.
                row = np.select([Y < 4, Y < 8], [0, 1], 2); k = X + row; v = 4.4 - .5 * row + np.where(k % 3 == 0, -1.7, np.where(k % 3 == 1, 1, .1)) + np.where((Y == 3) | (Y == 7), -1.1, 0); v[0] = 6.6; v[1] += .8
            c = paint(t, v)
        if name == 'lantern' and side not in ('top', 'under'): c[1:-1, 1:-1] = [255, 224, 138]; c[2:4, 1:3] = [255, 246, 210]
        px[y:y+h, x:x+w, :3] = c; px[y:y+h, x:x+w, 3] = 255
        if name == 'wing' and flat:
            for i in range(w): cut = (0, 1, 0, 2, 1, 3, 2, 4, 3, 5, 5, 7)[i if (side == 'front') else w-1-i]; px[y+h-cut:y+h, x+i, 3] = 0
        if name == 'cloth' and flat: px[y+h-1, x+1::3, 3] = 0

(A / 'textures/entity/statue').mkdir(parents=True, exist_ok=True)
for i, m in enumerate(TONES):
    light, stain = marks(m, 100 + i * 17); px = np.zeros((64, 128, 4)); px[:, :64, 0] = np.clip(128 + 255 * light, 0, 255); px[:, :64, 1] = 255 * stain; px[:, :64, 2] = 128; px[:, :64, 3] = 255
    for j, n in enumerate(BOX): thing(px, n, m, 900 + i * 31 + j)
    Image.fromarray(px.round().astype(np.uint8)).save(A / f'textures/entity/statue/{m}.png')

# ---- plinths: 16x16, a foot, a shaft with a panel, a cap and the plate for the name ----
def block(m, kind, seed):
    light, stain = marks(m, seed, (16, 16)); Y, X = np.mgrid[:16, :16]; v = 4.3 + 8 * light
    if kind == 'side':    # the whole height of the plinth; each part of the model shows its own rows
        v += np.select([Y < 1, Y == 2, Y == 3, Y == 13, Y >= 15], [1.6, -1.6, -2.2, 1.5, -1.5], 0); v[1:3, 1::3] -= 1.1
        p = (X >= 3) & (X <= 12) & (Y >= 4) & (Y <= 12); v[p] -= .9; v[4, 3:13] -= 1.5; v[4:13, 3] -= 1.2; v[12, 3:13] += 1.5; v[4:13, 12] += 1.1; v[4:13, 2] += .5; v[14, ::4] -= 1.3
    else:
        r = np.maximum(np.abs(X - 7.5), np.abs(Y - 7.5)); v += .7; v[r > 7] += 1; v[(r > 5.9) & (r < 7)] -= 1.5; v[(Y == 15) | (X == 15)] -= 1.6
    c = paint(TONES[m], v); s = np.minimum(stain * (1.25 if kind == 'side' else .8), .9)[..., None]; c = c * (1 - s) + STAIN[m] * (.6 + v[..., None] / 14) * s; return c
def plate(m, seed):
    g = np.random.default_rng(seed); t = ACCENT[m]; dark = m not in ('marble', 'sandstone'); v = np.full((16, 16), 1.5 if dark else 5.2) + g.uniform(-.35, .35, (16, 16)); v[0] = v[:, 0] = 6.4; v[6] = v[:, 11] = 3 if dark else 3.4
    for y, x in ((1, 1), (1, 10), (5, 1), (5, 10)): v[y, x] = 7
    return paint(t, v)
save = lambda c, n: Image.fromarray(np.clip(c, 0, 255).round().astype(np.uint8)).save(A / f'textures/block/{n}.png')
for i, m in enumerate(TONES):
    for j, k in enumerate(('side', 'top')): save(block(m, k, 300 + 13 * i + j), f'statue_{m}_{k}')
    save(plate(m, 500 + i), f'statue_{m}_plate')
# Unbleached linen in deep folds, a rope round it.
Y, X = np.mgrid[:32, :16]; linen = [rgb(x) for x in '4f4638 6d614e 8c7f67 a89a7e c1b394 d5c9aa e6dcc1 f5eeda'.split()]
v = 4.3 + 1.7 * np.sin(X * 1.18 + .9 * np.sin(Y * .16)) + .6 * np.sin(X * 2.9 + Y * .1) + .35 * noise(7, (2, .8), (32, 16)) - .02 * Y; v[-1] -= 1.4; c = paint(linen, v)
rope = [rgb(x) for x in '4a3015 7a5426 a87a3c cfa25a'.split()]
for x in range(16): c[21, x] = rope[3 - (x + 1) % 3]; c[22, x] = rope[(2, 1, 0)[x % 3]]; c[23, x] *= .72
save(c[:16], 'statue_sheet_top'); save(c[16:], 'statue_sheet'); v = 5.4 + .9 * np.sin(X[:16] * .9 + Y[:16] * .5) + .3 * noise(8, 1, (16, 16)); save(paint(linen, v), 'statue_sheet_over')

def box(a, b, side, top, **uv):
    (x0, y0, z0), (x1, y1, z1) = a, b; r = [x0, 16-y1, x1, 16-y0]; q = [z0, 16-y1, z1, 16-y0]; clip = lambda z: [max(0, min(16, k)) for k in z]
    return {'from': list(a), 'to': list(b), 'faces': {**{s: {'texture': side, 'uv': uv.get(s, clip(r if s in ('north', 'south') else q))} for s in ('north', 'south', 'east', 'west')}, 'up': {'texture': top, 'uv': clip([x0, z0, x1, z1])}, 'down': {'texture': top, 'uv': clip([x0, z0, x1, z1])}}}
for m in TONES:
    e = [box((0, 0, 0), (16, 2, 16), '#side', '#top'), box((1, 2, 1), (15, 3, 15), '#side', '#top'), box((2, 3, 2), (14, 13, 14), '#side', '#top'), box((1, 13, 1), (15, 14, 15), '#side', '#top'), box((.5, 14, .5), (15.5, 16, 15.5), '#side', '#top')]
    p = {'from': [2, 4.5, 1], 'to': [14, 11.5, 2], 'faces': {'north': {'texture': '#plate', 'uv': [0, 0, 12, 7]}, **{s: {'texture': '#plate', 'uv': [0, 0, 1, 7]} for s in ('east', 'west')}, **{s: {'texture': '#plate', 'uv': [0, 0, 12, 1]} for s in ('up', 'down')}}}
    write(A / f'models/block/hero_statue_{m}.json', {'parent': 'minecraft:block/block', 'textures': {'particle': '#side', 'side': f'eternia:block/statue_{m}_side', 'top': f'eternia:block/statue_{m}_top', 'plate': f'eternia:block/statue_{m}_plate'}, 'elements': e + [p]})
T = {'particle': '#s', 's': 'eternia:block/statue_sheet', 't': 'eternia:block/statue_sheet_top', 'o': 'eternia:block/statue_sheet_over'}
write(A / 'models/block/hero_statue_sheet_low.json', {'parent': 'minecraft:block/block', 'textures': T, 'elements': [box((1.5, 0, 2.5), (14.5, 5, 13.5), '#s', '#o'), box((2, 5, 3), (14, 16, 13), '#s', '#o')]})
write(A / 'models/block/hero_statue_sheet_high.json', {'parent': 'minecraft:block/block', 'textures': {**T, 'particle': '#t'}, 'elements': [box((2, 0, 3), (14, 5, 13), '#t', '#o'), box((3, 5, 3.6), (13, 7.5, 12.4), '#t', '#o'), box((3.7, 7.5, 3.9), (12.3, 16, 12.1), '#t', '#o'), box((4.6, 16, 4.8), (11.4, 17, 11.2), '#o', '#o')]})
write(A / 'models/block/hero_statue_air.json', {'textures': {'particle': 'eternia:block/statue_stone_side'}})
turn = dict(north=0, east=90, south=180, west=270); V = {}
for f, y in turn.items():
    for m in TONES:
        for part in range(3):
            for v in ('true', 'false'):
                model = f'hero_statue_{m}' if part == 0 else ('hero_statue_sheet_' + ('low', 'high')[part-1]) if v == 'true' else 'hero_statue_air'
                V[f'facing={f},material={m},part={part},veiled={v}'] = {'model': f'eternia:block/{model}', **({'y': y} if y else {})}
write(A / 'blockstates/hero_statue.json', {'variants': V})

# The item: a small stone hero on a plinth, sword in the air.
S, G = TONES['stone'], ACCENT['marble']; rows = '''
...........g....
...........G....
.....556..gG....
....56654.g.....
....5325..G.....
....4543.56.....
...456654465....
..45656543......
..5.46543.......
..4.35543.......
....54.43.......
....54.43.......
...6666665......
...54GG443......
..665555554.....
..433333332.....'''.strip('\n').split('\n'); im = np.zeros((16, 16, 4))
for y, r in enumerate(rows):
    for x, k in enumerate(r):
        if k != '.': im[y, x] = [*(G[5] if k == 'G' else G[7] if k == 'g' else S[int(k)]), 255]
(A / 'textures/item/statue').mkdir(exist_ok=True); Image.fromarray(im.astype(np.uint8)).save(A / 'textures/item/statue/hero_statue.png')
write(A / 'models/item/hero_statue.json', {'parent': 'minecraft:item/generated', 'textures': {'layer0': 'eternia:item/statue/hero_statue'}}); write(A / 'items/hero_statue.json', {'model': {'type': 'minecraft:model', 'model': 'eternia:item/hero_statue'}})
p = A / 'lang/en_us.json'; t = p.read_text()
if 'block.eternia.hero_statue' not in t: t = t.rstrip(); assert t.endswith('}'); body = t[:-1].rstrip(); p.write_text(body + ',' + ('\n  ' if '\n' in body else '') + '"block.eternia.hero_statue": "Hero\'s Statue"' + ('\n' if '\n' in body else '') + '}\n')
json.loads(p.read_text())
p = D / 'minecraft/tags/block/mineable/pickaxe.json'; v = json.loads(p.read_text())
if 'eternia:hero_statue' not in v['values']: v['values'].append('eternia:hero_statue'); p.write_text(json.dumps(v, indent=2) + '\n')
