"""Run from the repository root. Check the packaged registry and all paths to crafted scrolls."""
import json
import re
from collections import Counter
from pathlib import Path

root = Path('src/main')
res = root / 'resources'
data = res / 'data/eternia'
java = root / 'java/eternia'
registry = res / 'eternia/registry'
spec = (java / 'word/SpecPowers.java').read_text()
art = (java / 'progress/ScrollArt.java').read_text()
seals = {key: seal for ids, seal in re.findall('case (.*?) -> "(.*?)";', art)
         for key in re.findall('"([^"]+)"', ids)}

def read(path):
    return json.loads(path.read_text())

files = re.findall('"/(.*?)"', spec.split('SKILL_FILES = {')[1].split('}')[0])
ids = Counter(a['id'] for path in files for a in read(res / path)['skills'])
spells = read(registry / 'spells.json')['skills']
assert {a['magic'] for a in spells} == {'MAGIK', 'HIGH_MAGIK', 'DRACONIC', 'DEMONIC'}
recipes = list((data / 'recipe/skill_manual').glob('*.json'))
ingredients = Counter(tuple(sorted(read(p)['ingredients'])) for p in recipes)
for a in spells:
    key = a['id']
    assert key.startswith('spell_') and ids[key] == 1, key
    assert a['mana'] >= a['cost'] > 0 and a['cd'] > 0 and a['fuel'] == 'MANA', key
    if a['magic'] == 'HIGH_MAGIK':
        assert a['branch'] in {'Human', 'Elven'} and a['mana'] >= 200, key
    if a['magic'] == 'DEMONIC':
        assert a['branch'] in {'Blessing', 'Hex', 'Contract'}, key
    if a.get('branch') == 'Reinforcement':
        assert a['target'] == 'self' and a['magic'] == 'DRACONIC', key
    assert (a.get('branch') == 'Contract') == (key == 'spell_mutual_aid') == (not a['do']), key
    for op, *args in a['do']:
        assert f'case "{op}"' in spec, (key, op)
    recipe = read(data / f'recipe/skill_manual/{key}.json')
    assert ingredients[tuple(sorted(recipe['ingredients']))] == 1, key
    assert recipe['result']['id'] == 'eternia:skill_book', key
    c = recipe['result']['components']
    assert c['minecraft:custom_data']['skill'] == key, key
    assert c['minecraft:custom_name']['text'] == 'Spell Scroll: ' + a['name'], key
    assert c['minecraft:item_model'] == 'eternia:scroll/' + seals[key], key
    assert (res / f'assets/eternia/items/scroll/{seals[key]}.json').exists(), key
    unlock = read(data / f'advancement/recipes/skill_manual/{key}.json')
    assert unlock['rewards']['recipes'] == ['eternia:skill_manual/' + key], key
print(len(spells), 'spells checked against', len(recipes), 'scroll recipes')
