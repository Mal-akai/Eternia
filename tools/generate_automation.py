"""The Drill Rig, the Blower, the Air Tube, the Arc Furnace and the Assembler. Run: python3 tools/generate_automation.py"""
import json
from pathlib import Path
r = Path(__file__).resolve().parents[1] / 'src/main/resources'
A, D = r / 'assets/eternia', r / 'data/eternia'
def write(p, v): p.parent.mkdir(parents=True, exist_ok=True); p.write_text(json.dumps(v, separators=(',', ':')) + '\n')
def box(x, y, z, w, h, d, t, turn=None):
    e = {'from': [x, y, z], 'to': [round(x+w, 3), round(y+h, 3), round(z+d, 3)], 'faces': {s: {'texture': '#'+t, 'uv': [0, 0, min(16, max(.5, a)), min(16, max(.5, b))]} for s, (a, b) in dict(up=(w, d), down=(w, d), north=(w, h), south=(w, h), east=(d, h), west=(d, h)).items()}}
    if turn: e['rotation'] = {'axis': turn[0], 'angle': turn[1], 'origin': turn[2]}
    return e
M = 'minecraft:block/'
tex = dict(particle=M+'polished_deepslate', dark=M+'polished_deepslate', brick=M+'deepslate_tiles', iron=M+'iron_block', brass=M+'cut_copper', copper=M+'copper_block', yellow=M+'yellow_concrete', black=M+'black_concrete', gem=M+'diamond_block',
    grey=M+'gray_concrete', lamp=M+'ochre_froglight_side', glass=M+'light_blue_stained_glass', steel=M+'smooth_stone', grate=M+'copper_grate',
    fire=M+'nether_bricks', melt=M+'blackstone', arc=M+'black_stained_glass', rod=M+'coal_block', wood=M+'crafting_table_top', eye=M+'redstone_block')
LIT = dict(melt=M+'lava_still', arc=M+'sea_lantern', eye=M+'sea_lantern')   # what changes when a machine works
def ring(x0, y, z0, w, t, h, m): return [box(x0, y, z0, w, h, t, m), box(x0, y, z0+w-t, w, h, t, m), box(x0, y, z0+t, t, h, w-2*t, m), box(x0+w-t, y, z0+t, t, h, w-2*t, m)]
# A derrick: a heavy foot with hazard stripes, four legs that lean in, a motor on its slide, the drill string down the middle.
rig = [box(0, 0, 0, 16, 2, 16, 'dark')] + ring(1, 2, 1, 14, 2.2, 1.6, 'brick') + [box(1.5+i*3.4, 2.1, z, 1.7, 1.6, .5, m) for z in (.7, 14.8) for i, m in enumerate(('yellow', 'black', 'yellow', 'black'))]
for k, (y, a) in enumerate(((3, 1), (10, 2.2), (17, 3.4), (24, 4.6))):   # each length of leg stands a little further in
    rig += [box(x, y, z, 1.5, 7.2 if k < 3 else 6, 1.5, 'yellow') for x in (a, 14.5-a) for z in (a, 14.5-a)] + ring(a, y+6.2, a, 16-2*a, .9, .8, 'steel')
for x in (1.9, 13.4): rig += [box(x, 5, 7.6, .7, 6.4, .7, 'grey', ('x', 45, [x, 8, 8])), box(x, 5, 7.6, .7, 6.4, .7, 'grey', ('x', -45, [x, 8, 8]))]
rig += [box(7.1, -.2, 7.1, 1.8, 29, 1.8, 'iron'), box(6.4, 1.8, 6.4, 3.2, 1.6, 3.2, 'gem'), box(5.4, 13, 5.4, 5.2, 4.6, 5.2, 'brass'), box(4.8, 14, 6.2, 6.4, 2.6, 3.6, 'copper'), box(6.2, 17.6, 6.2, 3.6, 1.4, 3.6, 'dark'),
    box(4.4, 29.4, 4.4, 7.2, 1.4, 7.2, 'brick'), box(7, 30.8, 7, 2, 1.2, 2, 'lamp'), box(11.4, 2, 5.4, 3.4, 4.6, 5.2, 'grey'), box(14.8, 3, 6.2, .5, 2.4, 3.6, 'lamp')]
# A fan in a drum: grates on every side, copper hoops, a pressure dial on top.
blower = [box(1, 1, 1, 14, 14, 14, 'dark')] + [e for y in (0, 14.4) for e in ring(0, y, 0, 16, 1.6, 1.6, 'brass')] + [box(x, 1.6, z, 1.6, 12.8, 1.6, 'brass') for x in (0, 14.4) for z in (0, 14.4)] + [
    box(3, 3, .5, 10, 10, .6, 'grate'), box(3, 3, 14.9, 10, 10, .6, 'grate'), box(.5, 3, 3, .6, 10, 10, 'grate'), box(14.9, 3, 3, .6, 10, 10, 'grate'), box(3, 14.9, 3, 10, .6, 10, 'grate'), box(3, .5, 3, 10, .6, 10, 'grate'),
    box(5.6, 15.4, 5.6, 4.8, .9, 4.8, 'copper'), box(6.4, 16.2, 6.4, 3.2, .4, 3.2, 'lamp')]
core = [box(5.2, 5.2, 5.2, 5.6, 5.6, 5.6, 'glass')]
arm = [box(5.4, 5.4, 0, 5.2, 5.2, 5.2, 'glass'), box(5, 5, 0, 6, .8, 1, 'copper'), box(5, 10.2, 0, 6, .8, 1, 'copper'), box(5, 5.8, 0, .8, 4.4, 1, 'copper'), box(10.2, 5.8, 0, .8, 4.4, 1, 'copper')]
# A tub of fire brick with the melt in it, three rods of graphite hanging from an arm, and arcs between them and the melt.
arc = [box(0, 0, 0, 16, 1.6, 16, 'dark'), box(1.4, 1.6, 1.4, 13.2, 3.4, 13.2, 'fire')] + ring(1, 5, 1, 14, 2, 1.6, 'fire') + ring(.6, 6.6, .6, 14.8, 1, .8, 'steel') + [box(2.9, 5, 2.9, 10.2, 2.3, 10.2, 'melt')]
arc += [box(x, 1.6, z, 1.8, 11.4, 1.8, 'brick') for x in (0, 14.2) for z in (0, 14.2)] + [box(0, 13, 0, 16, 3, 16, 'dark')] + ring(-.2, 13.8, -.2, 16.4, .8, 1.2, 'copper') + [box(4.2, 2.3, z, 7.6, 2.6, .5, 'melt') for z in (1, 14.5)] + [box(x, 2.3, 4.2, .5, 2.6, 7.6, 'melt') for x in (1, 14.5)]
for x, z in ((4.6, 5), (9.4, 5), (7, 9.2)): arc += [box(x, 8.6, z, 2, 4.4, 2, 'rod'), box(x-.4, 11.4, z-.4, 2.8, 1.2, 2.8, 'brass'), box(x+.7, 7.2, z+.7, .6, 1.6, .6, 'arc', ('z', 22.5, [x+1, 8, z+1]))]
# A bench under a crane: two arms reach down from a rail to the thing on the bench.
bench = [box(0, 0, 0, 16, 1.4, 16, 'dark'), box(1, 1.4, 1, 14, 4.6, 14, 'steel'), box(.4, 6, .4, 15.2, 1.4, 15.2, 'brass'), box(3, 7.4, 3, 10, .4, 10, 'wood')] + [box(4+i*3, 2.4, z, 2, 2, .4, m) for z in (.7, 14.9) for i, m in enumerate(('eye', 'lamp', 'copper'))]
bench += [box(x, 7.4, z, 1.6, 5.8, 1.6, 'yellow') for x in (.4, 14) for z in (.4, 14)] + [box(0, 13.2, 0, 16, 2.8, 16, 'dark')] + ring(.2, 12.4, .2, 15.6, 1, .8, 'steel') + [box(1.4, 12, 7.2, 13.2, 1.2, 1.6, 'iron')]
for x, a, w in ((4, -22.5, 5.6), (10.4, 22.5, 8.8)): bench += [box(x-.4, 11, 6.6, 2.4, 2, 2.8, 'copper'), box(x+.2, 8.6, 7.4, 1.2, 3, 1.2, 'grey', ('z', -a, [x+.8, 11, 8])), box(w, 7.9, 7.6, 1.6, 1.2, .8, 'iron')]
def show(s, y, hand=.4): return {'gui': {'rotation': [28, 225, 0], 'translation': [0, y, 0], 'scale': [s]*3}, 'ground': {'scale': [.3]*3, 'translation': [0, 2, 0]}, 'fixed': {'scale': [.5]*3}, 'thirdperson_righthand': {'rotation': [75, 45, 0], 'translation': [0, 2.5, 0], 'scale': [.375]*3}, 'firstperson_righthand': {'rotation': [0, 45, 0], 'scale': [hand]*3}}
NAMES = dict(drill_rig='Drill Rig', blower='Blower', air_tube='Air Tube', arc_furnace='Arc Furnace', assembler='Assembler')
def model(k, els, sc, y, tex=tex): write(A / f'models/block/{k}.json', {'parent': 'minecraft:block/block', 'textures': {x: tex[x] for x in tex if x == 'particle' or any(f['texture'] == '#'+x for e in els for f in e['faces'].values())}, 'elements': els, 'display': show(sc, y, .22 if k == 'drill_rig' else .4)})
model('drill_rig', rig, .42, -3.4); model('blower', blower, .6, 0); model('air_tube', core, 1, 0); model('air_tube_arm', arm, 1, 0)
flip = [json.loads(json.dumps(e)) for e in arm]
for e in flip: e['from'][2], e['to'][2] = 16-e['to'][2], 16-e['from'][2]
model('air_tube_item', core + arm + flip, .8, 0)
for k, els in (('arc_furnace', arc), ('assembler', bench)):
    model(k, els, .6, 0); model(k + '_on', els, .6, 0, {**tex, **LIT})
    write(A / f'blockstates/{k}.json', {'variants': {'lit=false': {'model': f'eternia:block/{k}'}, 'lit=true': {'model': f'eternia:block/{k}_on'}}})
for k in ('drill_rig', 'blower'): write(A / f'blockstates/{k}.json', {'variants': {'': {'model': f'eternia:block/{k}'}}})
turns = dict(north={}, east={'y': 90}, south={'y': 180}, west={'y': 270}, up={'x': 270}, down={'x': 90})
write(A / 'blockstates/air_tube.json', {'multipart': [{'apply': {'model': 'eternia:block/air_tube'}}] + [{'when': {k: 'true'}, 'apply': {'model': 'eternia:block/air_tube_arm', **v}} for k, v in turns.items()]})
for k in NAMES:
    write(A / f'items/{k}.json', {'model': {'type': 'minecraft:model', 'model': f'eternia:block/{k}' + ('_item' if k == 'air_tube' else '')}})
    write(D / f'loot_table/blocks/{k}.json', {'type': 'minecraft:block', 'pools': [{'rolls': 1, 'condition': {'type': 'minecraft:survives_explosion'}, 'entries': [{'type': 'minecraft:item', 'name': f'eternia:{k}'}]}]})
p = A / 'lang/en_us.json'; s = p.read_text()
for k, v in NAMES.items():
    if f'"block.eternia.{k}"' not in s: s = s.replace('{\n', '{\n  "block.eternia.%s": "%s",\n' % (k, v), 1)
json.loads(s); p.write_text(s)
for tag, names in (('mineable/pickaxe', NAMES), ('needs_iron_tool', ('drill_rig',))):
    p = r / f'data/minecraft/tags/block/{tag}.json'; t = json.loads(p.read_text()); t['values'] += ['eternia:'+k for k in names if 'eternia:'+k not in t['values']]; p.write_text(json.dumps(t, indent=2) + '\n')
# What a Research Desk builds, on technologies that are there already.
p = r / 'eternia/registry/technologies.json'; s = p.read_text(); j = json.loads(s)
add = {'m3': (' Also the Blower and Air Tubes, which carry items between chests and machines and sort them.', [('blower', 1, {'minecraft:iron_ingot': 6, 'minecraft:copper_ingot': 4, 'eternia:machine_parts': 3}), ('air_tube', 8, {'minecraft:glass': 4, 'minecraft:copper_ingot': 2})]),
       'p4': (' Also the Drill Rig: it brings up every ore around it by itself, faster with more power, and leaves no holes.', [('drill_rig', 1, {'minecraft:iron_block': 4, 'minecraft:diamond': 3, 'minecraft:copper_block': 2, 'eternia:machine_parts': 10})]),
       'm4': (' Also the Arc Furnace, which smelts by itself without fuel, and the Assembler, which makes whatever you show it again and again.', [('arc_furnace', 1, {'minecraft:iron_block': 3, 'minecraft:copper_block': 2, 'eternia:graphite_block': 3, 'eternia:machine_parts': 8}), ('assembler', 1, {'minecraft:iron_ingot': 8, 'minecraft:gold_ingot': 2, 'minecraft:redstone': 16, 'minecraft:crafting_table': 1, 'eternia:machine_parts': 8})])}
for x in j['technologies']:
    if x['id'] in add and not any(b['makes'] == 'eternia:'+add[x['id']][1][0][0] for b in x['builds']):
        x['gives'] += add[x['id']][0]; x['builds'] += [{'makes': 'eternia:'+k, 'count': n, 'cost': c} for k, n, c in add[x['id']][1]]
J = lambda v: json.dumps(v, ensure_ascii=not any(ord(c) > 127 for c in s))
p.write_text('{\n"ages":' + J(j['ages']) + ',\n"branches":' + J(j['branches']) + ',\n"technologies":[\n' + ',\n'.join(map(J, j['technologies'])) + '\n]\n}\n')
