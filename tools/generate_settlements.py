"""The City Banner, the City Store and the Builder's Wand. Run: python3 tools/generate_settlements.py"""
import json
from pathlib import Path
from PIL import Image, ImageDraw
r = Path(__file__).resolve().parents[1] / 'src/main/resources'
A, D = r / 'assets/eternia', r / 'data/eternia'
def write(p, v): p.parent.mkdir(parents=True, exist_ok=True); p.write_text(json.dumps(v, separators=(',', ':')) + '\n')
def box(x, y, z, X, Y, Z, t, uv=None):
    f = {}
    for s, (a, b) in dict(up=(X-x, Z-z), down=(X-x, Z-z), north=(X-x, Y-y), south=(X-x, Y-y), east=(Z-z, Y-y), west=(Z-z, Y-y)).items():
        f[s] = {'texture': '#' + t, 'uv': (uv or {}).get(s, [0, 0, min(16, a), min(16, b)])}
    return {'from': [x, y, z], 'to': [X, Y, Z], 'faces': f}
def grain(im, base, spread, seed):
    import random
    q = random.Random(seed); px = im.load()
    for y in range(im.height):
        for x in range(im.width):
            n = q.randint(-spread, spread); px[x, y] = tuple(max(0, min(255, c + n)) for c in base) + (255,)

# The cloth: deep red with a gold house under a rising sun, drawn at 32x64 so that it hangs in one piece.
cloth = Image.new('RGBA', (64, 64)); grain(cloth, (142, 38, 44), 5, 3); d = ImageDraw.Draw(cloth)
for x in range(0, 64, 8): d.line((x, 0, x, 63), fill=(126, 30, 38, 255))          # folds
for x in range(3, 64, 8): d.line((x, 0, x, 63), fill=(160, 50, 52, 255))
G, g, L = (234, 194, 100, 255), (186, 138, 58, 255), (255, 232, 160, 255)
d.rectangle((2, 0, 4, 63), fill=g); d.rectangle((59, 0, 61, 63), fill=g); d.line((2, 0, 2, 63), fill=G); d.line((59, 0, 59, 63), fill=G)
d.pieslice((17, 8, 47, 38), 180, 360, fill=G); d.pieslice((22, 13, 42, 33), 180, 360, fill=L)      # the sun
for a, b in (((32, 2), (32, 6)), ((18, 6), (20, 10)), ((46, 6), (44, 10)), ((10, 15), (14, 17)), ((54, 15), (50, 17))): d.line((*a, *b), fill=G, width=2)
d.polygon([(32, 20), (13, 36), (51, 36)], fill=g); d.polygon([(32, 22), (17, 35), (47, 35)], fill=G); d.rectangle((17, 36, 47, 51), fill=G); d.rectangle((17, 36, 47, 37), fill=g)
d.rectangle((28, 41, 36, 51), fill=(96, 24, 32, 255)); d.rectangle((20, 40, 25, 45), fill=(96, 24, 32, 255)); d.rectangle((39, 40, 44, 45), fill=(96, 24, 32, 255)); d.line((17, 51, 47, 51), fill=g)
for x in range(6, 58, 6): d.line((x, 57, x + 3, 57), fill=G); d.point((x + 1, 55), fill=G)
cloth.save(A / 'textures/block/city_banner_cloth.png')
trim = Image.new('RGBA', (16, 16)); grain(trim, (214, 170, 82), 7, 5); d = ImageDraw.Draw(trim); d.line((0, 0, 15, 0), fill=L); d.line((0, 15, 15, 15), fill=g); trim.save(A / 'textures/block/city_banner_gold.png')

full = {s: [0, 0, 16, 16] for s in ('north', 'south')}
def strip(a, b): return {'north': [16 - b, 0, 16 - a, 16], 'south': [a, 0, b, 16]}
banner = [box(4, 0, 4, 12, 2, 12, 'stone'), box(5, 2, 5, 11, 4, 11, 'stone'), box(6, 4, 6, 10, 5, 10, 'gold'), box(7, 5, 7, 9, 30, 9, 'pole'),
    box(6.5, 16, 6.5, 9.5, 17, 9.5, 'gold'), box(-1, 28, 7.4, 17, 29.2, 8.6, 'pole'), box(-2, 27.6, 7, -1, 29.6, 9, 'gold'), box(17, 27.6, 7, 18, 29.6, 9, 'gold'), box(7, 30, 7, 9, 31, 9, 'gold'), box(7.5, 31, 7.5, 8.5, 32, 8.5, 'gold')]
# The cloth hangs in front of the pole in three folds and ends in two tails.
w = 16 / 3
for i, (zz, low) in enumerate(((9.6, 8), (9.1, 10), (9.6, 8))):
    a, b = round(i * w, 2), round((i + 1) * w, 2)
    e = box(a, low, zz, b, 28, zz + .4, 'cloth', {k: ([v[0], 0, v[2], round((28 - low) / 20 * 16, 2)]) for k, v in strip(a, b).items()}); banner.append(e)
tex = dict(particle='minecraft:block/dark_oak_planks', stone='minecraft:block/stone_bricks', pole='minecraft:block/dark_oak_planks', gold='eternia:block/city_banner_gold', cloth='eternia:block/city_banner_cloth')
show = lambda s, y: {'gui': {'rotation': [20, 25, 0], 'translation': [0, y, 0], 'scale': [s] * 3}, 'ground': {'scale': [.4] * 3}, 'fixed': {'rotation': [0, 180, 0], 'scale': [.5] * 3}, 'thirdperson_righthand': {'rotation': [60, 45, 0], 'translation': [0, 2, 0], 'scale': [.4] * 3}, 'firstperson_righthand': {'rotation': [0, 225, 0], 'translation': [0, 0, 0], 'scale': [.4] * 3}}
write(A / 'models/block/city_banner.json', {'gui_light': 'front', 'textures': tex, 'elements': banner, 'display': show(.5, -4)})

# The store: an iron-bound chest of planks, open at the top, with logs, stone and bread in it.
s = [box(0, 0, 0, 16, 2, 16, 'dark'), box(1, 2, 1, 15, 11, 15, 'wood')]
s += [box(x, 0, z, x + 2, 13, z + 2, 'dark') for x in (0, 14) for z in (0, 14)]
s += [box(2, 11, 0, 14, 13, 1, 'dark'), box(2, 11, 15, 14, 13, 16, 'dark'), box(0, 11, 2, 1, 13, 14, 'dark'), box(15, 11, 2, 16, 13, 14, 'dark'), box(1, 5, .5, 15, 7, 1, 'metal'), box(1, 5, 15, 15, 7, 15.5, 'metal'), box(.5, 5, 1, 1, 7, 15, 'metal'), box(15, 5, 1, 15.5, 7, 15, 'metal')]
s += [box(2, 11, 2, 7, 14, 14, 'log', {'north': [0, 0, 16, 16], 'south': [0, 0, 16, 16]}), box(3, 14, 3, 6, 15.5, 13, 'log'), box(8, 11, 2, 14, 14, 7, 'stone'), box(9, 14, 3, 12, 15, 6, 'stone'), box(8, 11, 8, 14, 13, 14, 'hay'), box(6.5, 3, 15.4, 9.5, 8, 16, 'gold')]
write(A / 'models/block/city_store.json', {'gui_light': 'front', 'textures': dict(particle='minecraft:block/spruce_planks', wood='minecraft:block/spruce_planks', dark='minecraft:block/dark_oak_planks', metal='minecraft:block/iron_block', log='minecraft:block/oak_log', stone='minecraft:block/stone_bricks', hay='minecraft:block/hay_block_side', gold='eternia:block/city_banner_gold'), 'elements': s, 'display': show(.62, 0)})
for k in ('city_banner', 'city_store'):
    write(A / f'blockstates/{k}.json', {'variants': {f'facing={f}': {'model': f'eternia:block/{k}', **({'y': y} if y else {})} for f, y in (('south', 0), ('west', 90), ('north', 180), ('east', 270))}})
    write(A / f'items/{k}.json', {'model': {'type': 'minecraft:model', 'model': f'eternia:block/{k}'}})

# The wand: a carpenter's square of gold on a dark staff, with a plumb line.
im = Image.new('RGBA', (32, 32)); d = ImageDraw.Draw(im); O, K, M, H = (38, 22, 18, 255), (84, 52, 34, 255), (116, 74, 46, 255), (152, 104, 64, 255)
d.line((3, 28, 19, 12), fill=O, width=5); d.line((3, 28, 19, 12), fill=K, width=3); d.line((3, 27, 18, 12), fill=M); d.line((4, 26, 9, 21), fill=H); d.line((12, 18, 16, 14), fill=H)
d.rectangle((1, 27, 4, 30), fill=O); d.rectangle((2, 28, 3, 29), fill=G)
for k in (9, 14): d.line((k - 1, 31 - k - 2, k + 2, 31 - k + 1), fill=g, width=1); d.line((k, 31 - k - 2, k + 2, 31 - k), fill=G)
d.polygon([(13, 3), (28, 3), (28, 18), (23, 18), (23, 8), (13, 8)], fill=O); d.polygon([(14, 4), (27, 4), (27, 17), (24, 17), (24, 7), (14, 7)], fill=G); d.line((14, 4, 27, 4), fill=L); d.line((27, 5, 27, 17), fill=g); d.line((14, 7, 24, 7), fill=g)
for k in (16, 18, 20, 22): d.point((k, 6), fill=O)
for k in (9, 11, 13, 15): d.point((25, k), fill=O)
d.rectangle((17, 9, 21, 13), fill=O); d.rectangle((18, 10, 20, 12), fill=(111, 224, 138, 255)); d.point((18, 10), fill=(214, 255, 224, 255))
d.line((26, 18, 26, 23), fill=(220, 214, 196, 255)); d.polygon([(24, 24), (28, 24), (26, 29)], fill=O); d.point((26, 25), fill=G); d.point((26, 26), fill=G); d.point((25, 25), fill=L)
im.save(A / 'textures/item/builders_wand.png')
write(A / 'models/item/builders_wand.json', {'parent': 'minecraft:item/handheld', 'textures': {'layer0': 'eternia:item/builders_wand'}})
write(A / 'items/builders_wand.json', {'model': {'type': 'minecraft:model', 'model': 'eternia:item/builders_wand'}})

write(D / 'recipe/settlements/city_banner.json', {'type': 'minecraft:crafting_shaped', 'pattern': ['GWG', 'WBW', ' L '], 'key': {'G': 'minecraft:gold_ingot', 'W': '#minecraft:wool', 'B': 'minecraft:book', 'L': '#minecraft:logs'}, 'result': {'id': 'eternia:city_banner', 'count': 1}})
write(D / 'recipe/settlements/builders_wand.json', {'type': 'minecraft:crafting_shaped', 'pattern': [' GG', ' S ', 'S  '], 'key': {'G': 'minecraft:gold_nugget', 'S': 'minecraft:stick'}, 'result': {'id': 'eternia:builders_wand', 'count': 1}})
p = A / 'lang/en_us.json'; lang = json.loads(p.read_text())
lang.update({'block.eternia.city_banner': 'City Banner', 'block.eternia.city_store': 'City Store', 'item.eternia.builders_wand': "Builder's Wand", 'itemGroup.eternia.settlements': 'Eternia: Settlements'})
raw = p.read_text(); indent = 2 if raw.startswith('{\n  "') else None
p.write_text(json.dumps(lang, indent=indent, ensure_ascii='\\u' in raw) + ('\n' if raw.endswith('\n') else ''))
