"""Writes everything a boss needs besides its Java: model, paint, moves, item pictures, names, loot, recipes and tags.

Each group of bosses has a script of its own (bosses_land.py, bosses_sea.py, bosses_deep.py, bosses_high.py) that makes a
Group, gives it bosses, and ends with G.main(). Every boss writes files with its own name only, so two groups never touch the
same one. Models are built with sculpt.py, icons with Icon below. All art is original. How to: docs/BOSSES.md.
"""
import json, math, sys
from pathlib import Path
from PIL import Image
from sculpt import rnd, ramp

ROOT = Path(__file__).resolve().parents[1]; RES = ROOT / 'src/main/resources'; ASSETS = RES / 'assets/eternia'; DATA = RES / 'data/eternia'
NEEDED = ('idle', 'walk', 'arrive', 'stunned', 'death')
WORN = ('swords', 'axes', 'pickaxes', 'head_armor', 'chest_armor', 'leg_armor', 'foot_armor')

def write(path, obj, small=False): path.parent.mkdir(parents=True, exist_ok=True); path.write_text(json.dumps(obj, **({'separators': (',', ':')} if small else {'indent': 2}), ensure_ascii=False) + '\n')
def full(i): return i if ':' in i else 'eternia:' + i

# ---------------------------------------------------------------- recipes: made by the three functions, written by the group
def shaped(result, pattern, count=1, **key): return {'type': 'minecraft:crafting_shaped', 'pattern': pattern, 'key': {k: full(v) if v[0] != '#' else v for k, v in key.items()}, 'result': {'id': full(result), 'count': count}}
def shapeless(result, *parts, count=1): return {'type': 'minecraft:crafting_shapeless', 'ingredients': [full(p) if p[0] != '#' else p for p in parts], 'result': {'id': full(result), 'count': count}}
def cooked(result, part, xp=.5, time=200): return {'type': 'minecraft:smelting', 'ingredient': full(part), 'result': {'id': full(result)}, 'experience': xp, 'cookingtime': time}

class Group:
    def __init__(self, name): self.name, self.bosses = name, {}

    def boss(self, id, name, build, items, loot, recipes=(), props=(), repairs=None):
        """build() -> (Sculpt, moves). items: id -> (name, Icon or None, kinds), kinds among WORN, 'trophy', 'hand' (held like a
        tool), or 'tag:<path>' for any tag of eternia's own. loot: (item, least, most[, chance]), its special item first.
        props: id -> (name, build). repairs: tag name -> items."""
        self.bosses[id] = dict(name=name, build=build, items=items, loot=loot, recipes=recipes, props=dict(props), repairs=repairs or {})

    def armour(self, id, names, build, skin, icons, main, second, base='minecraft:iron_ingot'):
        """Four pieces made from a boss that is already in the group: <id>_helmet, _chestplate, _leggings and _boots.
        names and icons: in that order. build() -> Sculpt on boss_armour.frame. skin: see boss_armour.flat."""
        import boss_armour as ba
        b = self.bosses[id]; b['armour'] = (build, skin); b['recipes'] = list(b['recipes']) + ba.recipes(id, main, second, base)
        for slot, name, icon in zip(ba.SLOTS, names, icons): b['items'][f'{id}_{slot}'] = (name, icon, ba.TAGS[slot])

    def worn(self, id):
        import boss_armour as ba
        build, skin = self.bosses[id]['armour']; a = build(); tex, shine = a.sheet(); name = f'armour/{id}'
        for p, im in ((f'textures/entity/{name}.png', tex), (f'textures/entity/{name}_glow.png', shine), *zip((f'textures/entity/equipment/humanoid/boss_{id}.png', f'textures/entity/equipment/humanoid_leggings/boss_{id}.png'), ba.flat(a, skin))):
            if im: (ASSETS / p).parent.mkdir(parents=True, exist_ok=True); im.save(ASSETS / p, optimize=True)
            else: (ASSETS / p).unlink(missing_ok=True)
        write(ASSETS / f'geo/{name}.geo.json', {'format_version': '1.12.0', 'minecraft:geometry': [{'description': {'identifier': f'geometry.eternia.armour_{id}', 'texture_width': tex.width, 'texture_height': tex.height}, 'bones': a.bones}]}, True)
        write(ASSETS / f'equipment/boss_{id}.json', {'layers': {k: [{'texture': f'eternia:boss_{id}'}] for k in ('humanoid', 'humanoid_leggings')}}); print(f'{id} armour: {len(a.boxes)} boxes, texture {tex.width}x{tex.height}')

    def model(self, id, build, needed):
        a, moves = build(); tex, shine = a.sheet(); names = set(a.by)
        missing = [m for m in needed if m not in moves]; assert not missing, f'{id} has no clip {missing}'
        for clip, m in moves.items():
            lost = set(m['bones']) - names
            if lost: print(f'  {id}: clip {clip} moves bones that are not there: {sorted(lost)}')
            m['bones'] = {b: v for b, v in m['bones'].items() if b in names}
        (ASSETS / 'textures/entity/boss').mkdir(parents=True, exist_ok=True); tex.save(ASSETS / f'textures/entity/boss/{id}.png', optimize=True)
        glow = ASSETS / f'textures/entity/boss/{id}_glow.png'
        if shine: shine.save(glow, optimize=True)
        else: glow.unlink(missing_ok=True); print(f'  {id}: nothing shines, so its spec needs .dull() (a prop: glows = false)')
        write(ASSETS / f'geo/boss/{id}.geo.json', {'format_version': '1.12.0', 'minecraft:geometry': [{'description': {'identifier': f'geometry.eternia.{id}', 'texture_width': tex.width, 'texture_height': tex.height}, 'bones': a.bones}]}, True)
        write(ASSETS / f'animations/boss/{id}.animation.json', {'format_version': '1.8.0', 'animations': moves}, True)
        print(f'{id}: {len(a.boxes)} boxes, {len(moves)} clips, texture {tex.width}x{tex.height}')

    def draw(self, id):
        b = self.bosses[id]; words = {f'entity.eternia.{id}': b['name']}
        self.model(id, b['build'], NEEDED)
        for p, (name, build) in b['props'].items(): words[f'entity.eternia.{p}'] = name; self.model(p, build, ('idle',))
        if 'armour' in b: self.worn(id)
        for item, (name, icon, kinds) in b['items'].items():
            words[f'item.eternia.{item}'] = name; kinds = kinds.split() if isinstance(kinds, str) else kinds
            if icon is None: continue                            # it has a model of its own
            out = ASSETS / f'textures/item/boss/{item}.png'; out.parent.mkdir(parents=True, exist_ok=True); icon.image().save(out, optimize=True)
            held = 'handheld' if {'swords', 'axes', 'pickaxes', 'hand'} & set(kinds) else 'generated'
            write(ASSETS / f'models/item/{item}.json', {'parent': f'minecraft:item/{held}', 'textures': {'layer0': f'eternia:item/boss/{item}'}})
            write(ASSETS / f'items/{item}.json', {'model': {'type': 'minecraft:model', 'model': f'eternia:item/{item}'}})
        write(RES / f'assets/eternia_boss_{id}/lang/en_us.json', words)
        pools = []
        for item, low, high, *chance in b['loot']:
            e = {'type': 'minecraft:item', 'name': full(item)}
            if not low == high == 1: e['modifier'] = [{'type': 'minecraft:set_count', 'count': {'type': 'minecraft:uniform', 'min': low, 'max': high}}]
            pools.append({'rolls': 1, 'entries': [e], **({'condition': {'type': 'minecraft:random_chance', 'chance': chance[0]}} if chance else {})})
        write(DATA / f'loot_table/entities/{id}.json', {'type': 'minecraft:entity', 'pools': pools})
        for r in b['recipes']:
            out = r['result']['id'].split(':')[1]; write(DATA / f'recipe/boss/{out}.json', r)
            uses = list(r.get('key', {}).values()) + r.get('ingredients', []) + ([r['ingredient']] if 'ingredient' in r else [])
            on = next((u for u in uses if u.startswith('eternia:')), uses[0])
            write(DATA / f'advancement/recipes/boss/{out}.json', {'parent': 'minecraft:recipes/root', 'criteria': {'has_material': {'trigger': 'minecraft:inventory_changed', 'conditions': {'items': [{'items': on}]}}}, 'requirements': [['has_material']], 'rewards': {'recipes': [f'eternia:boss/{out}']}})
        for tag, values in b['repairs'].items(): write(DATA / f'tags/item/repairs/{tag}.json', {'replace': False, 'values': [full(v) for v in values]})

    def tags(self):
        g = self.name; write(DATA / f'tags/entity_type/bosses/{g}.json', {'replace': False, 'values': [f'eternia:{b}' for b in self.bosses]})
        kinds = {}
        for b in self.bosses.values():
            for item, (_, _, k) in b['items'].items():
                for x in (k.split() if isinstance(k, str) else k): kinds.setdefault(x, []).append(f'eternia:{item}')
        for k in (*WORN, 'trophy'):
            path = DATA / f"tags/item/bosses/{g}_{'trophies' if k == 'trophy' else k}.json"
            if k in kinds: write(path, {'replace': False, 'values': kinds[k]})
            else: path.unlink(missing_ok=True)
        for k, v in kinds.items():
            if k.startswith('tag:'): write(DATA / f'tags/item/{k[4:]}.json', {'replace': False, 'values': v})

    def main(self):
        """python3 tools/bosses_<group>.py [id ...]: those bosses, or all. The tags always list the whole group."""
        for id in sys.argv[1:] or self.bosses: self.draw(id)
        self.tags()

# ---------------------------------------------------------------- icons
class Icon:
    """A 32x32 item picture built from parts, back to front. Each part is a flat outline that is shaded as if it bulged toward
    you, lit from the upper left, in the tones of its ramp (dark to light). Grain and glints go on top, and the outline of the
    whole thing is drawn in its own darkest tones, never black."""
    def __init__(self, size=32): self.size, self.px, self.seed = size, {}, 0

    def _fill(self, mask, tones, bulge, t, grain, contrast, edge):
        self.seed += 1; top = len(tones) - 1
        def deep(i, j):
            best = bulge + 1.
            for dy in range(-math.ceil(bulge), math.ceil(bulge) + 1):
                for dx in range(-math.ceil(bulge), math.ceil(bulge) + 1):
                    d = math.hypot(dx, dy)
                    if d < best and (i + dx, j + dy) not in mask: best = d
            return best
        h = {}
        for p in mask: k = min(1, (deep(*p) - .5) / max(.5, bulge)); h[p] = math.sqrt(max(0, 1 - (1 - k) ** 2)) * bulge
        for (i, j) in mask:
            g = lambda a, b: h.get((i + a, j + b), 0); nx, ny = (g(-1, 0) - g(1, 0)) / 2, (g(0, -1) - g(0, 1)) / 2; l = math.sqrt(nx * nx + ny * ny + 1)
            lit = (-.55 * nx - .68 * ny + .48) / l; v = top / 2 + t + (lit - .42) * contrast
            if grain: v += grain(i, j) if callable(grain) else (rnd(i // 2, j // 2, self.seed) - .5) * grain
            if edge and ((i + 1, j) not in mask or (i, j + 1) not in mask): v -= edge
            self.px[i, j] = (tones, max(0, min(top, round(v))))
        return self

    def poly(self, points, tones, bulge=4, t=0., grain=0, contrast=3.4, edge=1.):
        """An outline of (x, y) corners; x to the right, y down, 0 to 32."""
        mask = set()
        for j in range(self.size):
            for i in range(self.size):
                x, y, inside = i + .5, j + .5, False
                for (x1, y1), (x2, y2) in zip(points, points[1:] + points[:1]):
                    if (y1 > y) != (y2 > y) and x < (x2 - x1) * (y - y1) / (y2 - y1) + x1: inside = not inside
                if inside: mask.add((i, j))
        return self._fill(mask, tones, bulge, t, grain, contrast, edge)
    def ball(self, x, y, rx, ry, tones, turn=0, **k):
        """An oval, turned by so many degrees."""
        a = math.radians(turn); c, s = math.cos(a), math.sin(a); k.setdefault('bulge', min(rx, ry))
        mask = {(i, j) for i in range(self.size) for j in range(self.size) if (((i + .5 - x) * c + (j + .5 - y) * s) / rx) ** 2 + ((-(i + .5 - x) * s + (j + .5 - y) * c) / ry) ** 2 < 1}
        return self._fill(mask, tones, k.pop('bulge'), k.pop('t', 0.), k.pop('grain', 0), k.pop('contrast', 3.4), k.pop('edge', 1.))
    def limb(self, points, widths, tones, **k):
        """A bent stroke through points, its width running from the first of widths to the last: horns, handles, claws, cords."""
        mask = set(); n = len(points) - 1; widths = widths if isinstance(widths, (list, tuple)) else [widths]
        def width(u): x = u * (len(widths) - 1); i = min(len(widths) - 2, int(x)); return widths[0] if len(widths) == 1 else widths[i] + (widths[i + 1] - widths[i]) * (x - i)
        for q, ((x1, y1), (x2, y2)) in enumerate(zip(points, points[1:])):
            l = (x2 - x1) ** 2 + (y2 - y1) ** 2 or 1e-6
            for i in range(self.size):
                for j in range(self.size):
                    u = max(0, min(1, ((i + .5 - x1) * (x2 - x1) + (j + .5 - y1) * (y2 - y1)) / l))
                    if math.hypot(i + .5 - x1 - u * (x2 - x1), j + .5 - y1 - u * (y2 - y1)) <= width((q + u) / n) / 2: mask.add((i, j))
        k.setdefault('bulge', max(1, max(widths) / 2))
        return self._fill(mask, tones, k.pop('bulge'), k.pop('t', 0.), k.pop('grain', 0), k.pop('contrast', 3.4), k.pop('edge', 1.))
    def dots(self, spots, tones, tone):
        """Single pixels in one tone of a ramp: glints, seams, eyes."""
        for p in spots: self.px[p] = (tones, tone)
        return self
    def image(self):
        im = Image.new('RGBA', (self.size, self.size))
        for (i, j), (tones, v) in self.px.items():
            if not (0 <= i < self.size and 0 <= j < self.size): continue
            rim = any((i + a, j + b) not in self.px for a, b in ((1, 0), (0, 1), (-1, 0), (0, -1))); low = (i + 1, j) not in self.px or (i, j + 1) not in self.px
            im.putpixel((i, j), tones[max(0, min(v, 1) if low else v - 1 if rim else v)])
        return im

def blade(tones, edge, guard, grip, wide=5, shape=()):
    """A sword from lower left to upper right; shape adds (along 0..1, out to the side) corners to the blade."""
    a = Icon(); p = lambda u, s: (8 + 21 * u + s * .7, 24 - 21 * u + s * .7); w = wide / 2
    left = [(0, -w), *[(u, -s) for u, s in shape if s > 0], (.86, -w)]; right = [(.86, w), *[(u, -s) for u, s in reversed(shape) if s < 0], (0, w)]
    a.limb([(2.5, 29.5), (8, 24)], 3.2, grip, grain=lambda i, j: -1 if (i + j) % 3 == 0 else .4)
    a.poly([p(*q) for q in left] + [p(1, 0)] + [p(*q) for q in right], tones, bulge=w, contrast=4)
    a.limb([p(.05, 0), p(.9, 0)], 1, edge, edge=0); a.limb([p(0, -5), p(0, 5)], 3, guard); a.ball(2.8, 29.2, 2.2, 2.2, guard)
    return a
