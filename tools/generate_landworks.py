"""The Weather Machine, the Land Shaper, the Volcano Tap and the Rite Stone. Run: python3 tools/generate_landworks.py"""
import json, random
from pathlib import Path
from PIL import Image, ImageDraw
r = Path(__file__).resolve().parents[1] / 'src/main/resources'
A, D = r / 'assets/eternia', r / 'data/eternia'
def write(p, v): p.parent.mkdir(parents=True, exist_ok=True); p.write_text(json.dumps(v, separators=(',', ':')) + '\n')
def box(x, y, z, w, h, d, t, turn=None):
    e = {'from': [x, y, z], 'to': [round(x+w, 3), round(y+h, 3), round(z+d, 3)], 'faces': {s: {'texture': '#'+t, 'uv': [0, 0, min(16, a), min(16, b)]} for s, (a, b) in dict(up=(w, d), down=(w, d), north=(w, h), south=(w, h), east=(d, h), west=(d, h)).items()}}
    if turn: e['rotation'] = {'origin': turn[2], 'axis': turn[0], 'angle': turn[1]}
    return e
M = 'minecraft:block/'
tex = dict(particle=M+'polished_deepslate', dark=M+'polished_deepslate', brick=M+'deepslate_tiles', gold=M+'gold_block', brass=M+'cut_copper', green=M+'oxidized_cut_copper', white=M+'white_concrete', pale=M+'light_gray_concrete',
    grey=M+'gray_concrete', cyan=M+'sea_lantern', glass=M+'light_blue_stained_glass', ember=M+'magma', sun=M+'ochre_froglight_side', leaf=M+'verdant_froglight_side', moss=M+'moss_block', iron=M+'iron_block', stone='eternia:block/rite_stone', cut='eternia:block/rite_stone_runes')

# The old stone: grey-green, weathered, with a spiral of runes that glow.
q = random.Random(7)
def grain(base, spread):
    im = Image.new('RGBA', (16, 16)); px = im.load()
    for y in range(16):
        for x in range(16): n = q.randint(-spread, spread); px[x, y] = tuple(max(0, min(255, c + n)) for c in base) + (255,)
    return im
s = grain((104, 112, 108), 7); d = ImageDraw.Draw(s)
for a, b in (((1, 3), (5, 5)), ((9, 1), (12, 4)), ((3, 11), (6, 13)), ((11, 10), (14, 13))): d.line((*a, *b), fill=(84, 92, 90, 255)); d.line((a[0], a[1]+1, b[0], b[1]+1), fill=(128, 136, 130, 255))
for x, y in ((0, 14), (1, 15), (2, 14), (7, 15), (8, 14), (13, 15), (14, 14), (15, 0), (14, 1)): d.point((x, y), fill=(92, 124, 74, 255))
s.save(A / 'textures/block/rite_stone.png')
s = grain((96, 104, 102), 6); d = ImageDraw.Draw(s); G, g, L = (110, 224, 196, 255), (60, 150, 136, 255), (214, 255, 240, 255)
for line in ([(8, 8), (8, 6), (10, 6), (10, 10), (6, 10), (6, 4), (12, 4), (12, 12), (4, 12), (4, 2)],): d.line(line, fill=g, width=1); d.line(line[:6], fill=G)
for p in ((8, 8), (6, 4), (12, 12)): d.point(p, fill=L)
for x, y in ((2, 3), (2, 7), (2, 11), (14, 5), (14, 9), (14, 13)): d.line((x, y, x, y+1), fill=G)
s.save(A / 'textures/block/rite_stone_runes.png')

O = [8, 8, 8]
def ring(x0, y, z0, w, t, h, m): return [box(x0, y, z0, w, h, t, m), box(x0, y, z0+w-t, w, h, t, m), box(x0, y, z0+t, t, h, w-2*t, m), box(x0+w-t, y, z0+t, t, h, w-2*t, m)]
# A weather house: a stepped foot, a glass drum with a cloud in it, four copper horns and a cup wheel on top.
weather = [box(0, 0, 0, 16, 2, 16, 'dark'), box(1, 2, 1, 14, 1.5, 14, 'brick')] + ring(1.5, 3.5, 1.5, 13, 1.4, .8, 'brass') + [box(3.5, 3.5, 3.5, 9, 8, 9, 'glass'),
    box(5, 5, 6, 6, 2.6, 4, 'white'), box(6, 6.4, 5, 4, 2.6, 5.4, 'white'), box(4.6, 5.6, 7, 6.8, 1.6, 2.2, 'pale'), box(7.3, 3.6, 7.3, 1.4, 1.6, 1.4, 'cyan')] + ring(3, 11.4, 3, 10, 1.4, 1.2, 'brass') + [
    box(4.4, 12.4, 4.4, 7.2, .8, 7.2, 'dark'), box(7.4, 13, 7.4, 1.2, 8, 1.2, 'gold'), box(2.2, 19, 7.6, 11.6, .7, .8, 'pale'), box(7.6, 19, 2.2, .8, .7, 11.6, 'pale'), box(7, 20.8, 7, 2, 1.4, 2, 'cyan')]
weather += [box(a, 18.2, b, 2.2, 2.2, 2.2, 'gold') for a, b in ((.8, 7.2), (13, 6.6), (6.6, .8), (7.2, 13))] + [box(a, 3.5, b, 1.8, 9.6, 1.8, 'green') for a in (.8, 13.4) for b in (.8, 13.4)] + [box(a-.4, 13, b-.4, 2.6, 1, 2.6, 'brass') for a in (.8, 13.4) for b in (.8, 13.4)]
# The shaper: a heavy plate on four rams, over it a globe of land held by two tilted rings.
shaper = [box(0, 0, 0, 16, 1.6, 16, 'dark'), box(1.4, 1.6, 1.4, 13.2, 1.2, 13.2, 'iron')] + [box(a, 1.6, b, 2.6, 5.4, 2.6, 'grey') for a in (.4, 13) for b in (.4, 13)] + [box(a+.5, 7, b+.5, 1.6, 1.6, 1.6, 'gold') for a in (.4, 13) for b in (.4, 13)] + [
    box(4, 2.8, 4, 8, 1.6, 8, 'brick'), box(5.6, 4.4, 5.6, 4.8, 1.2, 4.8, 'cyan'), box(4.6, 7.4, 4.6, 6.8, 6.8, 6.8, 'moss'), box(3.9, 8.4, 5.6, 8.2, 4.8, 4.8, 'leaf'), box(5.6, 8.4, 3.9, 4.8, 4.8, 8.2, 'moss'), box(5.6, 6.7, 5.6, 4.8, 8.2, 4.8, 'leaf'), box(5, 9, 3.6, 3, 2.4, .6, 'cyan'), box(11.8, 9.6, 6, .6, 2.6, 3.4, 'cyan')]
for ang, m in ((22.5, 'gold'), (-22.5, 'brass')):
    t = ('z', ang, [8, 10.8, 8]); shaper += [box(.6, 10.2, .6, 14.8, 1.1, 1.2, m, t), box(.6, 10.2, 14.2, 14.8, 1.1, 1.2, m, t), box(.6, 10.2, 1.8, 1.2, 1.1, 12.4, m, t), box(14.2, 10.2, 1.8, 1.2, 1.1, 12.4, m, t)]
# The tap: a well head of dark brick with a red-hot throat, a fat pipe each side and a wheel to turn.
tap = [box(0, 0, 0, 16, 3, 16, 'brick')] + ring(1, 3, 1, 14, 3, 3, 'dark') + [box(4, 2.6, 4, 8, 1.4, 8, 'ember'), box(5.2, 4, 5.2, 5.6, 8, 5.6, 'grey')] + ring(4.6, 6, 4.6, 6.8, .8, 1, 'gold') + ring(4.6, 10, 4.6, 6.8, .8, 1, 'gold') + [
    box(5, 12, 5, 6, 1.2, 6, 'dark'), box(6.4, 13.2, 6.4, 3.2, 1.6, 3.2, 'ember'), box(0, 6.6, 6.2, 5.4, 3.4, 3.6, 'brass'), box(10.6, 6.6, 6.2, 5.4, 3.4, 3.6, 'brass'), box(-.4, 6, 5.6, 1.2, 4.6, 4.8, 'gold'), box(15.2, 6, 5.6, 1.2, 4.6, 4.8, 'gold'),
    box(7.4, 7.4, 1.6, 1.2, 1.2, 3.8, 'iron'), box(5, 7.4, 1.2, 6, 1.2, .7, 'sun'), box(7.4, 5, 1.2, 1.2, 6, .7, 'sun')] + [box(a, 3, b, 1.6, 5, 1.6, 'green') for a in (1.2, 13.2) for b in (1.2, 13.2)]
# A leaning slab on a ring of small stones.
t = ('x', -7.5, [8, 2, 8])
rite = [box(1, 0, 1, 14, 1.4, 14, 'moss'), box(2.4, 1, 2.4, 11.2, 1.4, 11.2, 'stone'), box(4, 2, 5.6, 8, 15, 4.6, 'stone', t), box(4.6, 17, 6, 6.6, 2.6, 3.8, 'stone', t), box(5.4, 19.6, 6.4, 4, 1.2, 3, 'stone', t), box(4.6, 4.6, 5.2, 6.8, 11.4, .5, 'cut', t), box(4.6, 4.6, 10.1, 6.8, 11.4, .5, 'cut', t)]
rite += [box(x, 1, z, a, h, b, 'stone') for x, z, a, h, b in ((.4, 3, 2, 3, 2.4), (.8, 10, 2.2, 2.2, 2.2), (13.4, 2.4, 2.2, 2.4, 2.2), (13.6, 9.6, 2, 3.4, 2.4), (4, 13.4, 2.4, 2.2, 2.2), (9.6, 13.2, 2.6, 3, 2.2), (6.8, .4, 2.6, 1.8, 2))] + [box(5, 16.6, 5.4, 2.4, .8, 5, 'moss', t), box(4, 2.2, 5.2, 3, 1.6, 5.4, 'moss', t)]
show = lambda s, y: {'gui': {'rotation': [28, 225, 0], 'translation': [0, y, 0], 'scale': [s]*3}, 'ground': {'scale': [.3]*3, 'translation': [0, 2, 0]}, 'fixed': {'scale': [.5]*3}, 'thirdperson_righthand': {'rotation': [75, 45, 0], 'translation': [0, 2.5, 0], 'scale': [.36]*3}, 'firstperson_righthand': {'rotation': [0, 45, 0], 'scale': [.36]*3}}
NAMES = dict(weather_machine='Weather Machine', land_shaper='Land Shaper', volcano_tap='Volcano Tap', rite_stone='Rite Stone')
for k, els, sc, y in (('weather_machine', weather, .5, -1.5), ('land_shaper', shaper, .58, 0), ('volcano_tap', tap, .6, 0), ('rite_stone', rite, .54, -1.2)):
    els = [json.loads(json.dumps(e)) for e in els]
    write(A / f'models/block/{k}.json', {'parent': 'minecraft:block/block', 'textures': {**{x: tex[x] for x in tex if x == 'particle' or any(f['texture'] == '#'+x for e in els for f in e['faces'].values())}, **({'particle': tex['stone']} if k == 'rite_stone' else {})}, 'elements': els, 'display': show(sc, y)})
    write(A / f'blockstates/{k}.json', {'variants': {'': {'model': f'eternia:block/{k}'}}}); write(A / f'items/{k}.json', {'model': {'type': 'minecraft:model', 'model': f'eternia:block/{k}'}})
    write(D / f'loot_table/blocks/{k}.json', {'type': 'minecraft:block', 'pools': [{'rolls': 1, 'condition': {'type': 'minecraft:survives_explosion'}, 'entries': [{'type': 'minecraft:item', 'name': f'eternia:{k}'}]}]})
write(D / 'recipe/rite_stone.json', {'type': 'minecraft:crafting_shaped', 'pattern': ['ADA', 'EME', 'SSS'], 'key': {'A': 'minecraft:amethyst_shard', 'D': 'minecraft:diamond', 'E': 'minecraft:emerald', 'M': 'minecraft:mossy_cobblestone', 'S': 'minecraft:chiseled_stone_bricks'}, 'result': {'id': 'eternia:rite_stone', 'count': 1}})
p = A / 'lang/en_us.json'; s = p.read_text()
for k, v in NAMES.items():
    if f'"block.eternia.{k}"' not in s: s = s.replace('{\n', '{\n  "block.eternia.%s": "%s",\n' % (k, v), 1)
json.loads(s); p.write_text(s)
for tag, names in (('mineable/pickaxe', NAMES), ('needs_iron_tool', ('weather_machine', 'land_shaper', 'volcano_tap'))):
    p = r / f'data/minecraft/tags/block/{tag}.json'; t = json.loads(p.read_text()); t['values'] += ['eternia:'+k for k in names if 'eternia:'+k not in t['values']]; p.write_text(json.dumps(t, indent=2) + '\n')

# What a Research Desk builds, on technologies that are there already.
p = r / 'eternia/registry/technologies.json'; s = p.read_text(); j = json.loads(s)
add = {'p5': (' Also the Volcano Tap: up to 1.5 MW from a volcano, and it keeps the volcano asleep.', 'volcano_tap', {'minecraft:iron_block': 8, 'minecraft:copper_block': 6, 'minecraft:magma_block': 8, 'eternia:orichalcum_ingot': 2, 'eternia:machine_parts': 24}),
       'p6': (' Also the Weather Machine: with 300 kW it makes the land around your city warmer, colder, wetter or drier.', 'weather_machine', {'minecraft:copper_block': 8, 'minecraft:glass': 16, 'minecraft:gold_block': 1, 'eternia:orichalcum_ingot': 3, 'eternia:machine_parts': 24}),
       'p7': (' Also the Land Shaper: with up to 800 kW it turns desert into forest, raises hills, digs lakes and heals what bombs left.', 'land_shaper', {'minecraft:iron_block': 8, 'minecraft:gold_block': 2, 'minecraft:moss_block': 16, 'eternia:aetherium_ingot': 1, 'eternia:machine_parts': 32})}
for x in j['technologies']:
    if x['id'] in add and not any(b['makes'] == 'eternia:'+add[x['id']][1] for b in x['builds']): x['gives'] += add[x['id']][0]; x['builds'].append({'makes': 'eternia:'+add[x['id']][1], 'count': 1, 'cost': add[x['id']][2]})
J = lambda v: json.dumps(v, ensure_ascii=not any(ord(c) > 127 for c in s))
p.write_text('{\n"ages":' + J(j['ages']) + ',\n"branches":' + J(j['branches']) + ',\n"technologies":[\n' + ',\n'.join(map(J, j['technologies'])) + '\n]\n}\n')
