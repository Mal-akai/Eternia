"""Offline playtest resource checks. Run from repo root with Pillow installed."""
from pathlib import Path
import json
from PIL import Image

root=Path(__file__).resolve().parents[1]/'src/main/resources'
a=root/'assets/eternia_dragonkind'
d=root/'data/eternia_dragonkind'
def load(p):
    return json.loads(p.read_text())

sources=[]
for file in (root/'data').glob('*/loot_table/**/*.json'):
    if 'eternia_glory:god_coin' in file.read_text():
        sources.append(file.relative_to(root).as_posix())
assert sources==['data/eternia/loot_table/satchels/legendary.json'], sources
labels=load(a/'lang/en_us.json')
slots={'boots':'foot','chestplate':'chest','helmet':'head','leggings':'leg'}
def members(p):
    return {v if isinstance(v,str) else v['id'] for v in load(p)['values']}
for element in ('psychic','lightning','thunder','acid','poison','water'):
    for weight in ('','_light','_heavy'):
        base=element+weight
        scale='eternia_dragonkind:'+element+'_scale'
        assert scale in members(d/f'tags/item/dragon_repair/{base}.json')
        layers=load(a/f'equipment/dragon_armor/{base}.json')['layers']
        for slot in ('humanoid','humanoid_leggings'):
            tex=layers[slot][0]['texture'].split(':')[1]
            assert tex=='dragon_armor/'+base
            im=Image.open(a/f'textures/entity/equipment/{slot}/{tex}.png')
            assert im.getbbox() and im.width==64 and im.height in (32,64)
        for part,slot in slots.items():
            key=f'{base}_{part}'
            item='eternia_dragonkind:'+key
            assert labels['item.eternia_dragonkind.'+key].startswith(element.title()),key
            assert item in members(root/f'data/minecraft/tags/item/{slot}_armor.json'),key
            assert item in members(root/f'data/eternia/tags/item/essence/affinity/{element}.json'),key
            recipe=load(d/f'recipe/{key}.json')
            assert recipe['result']['id']==item and scale in recipe['key'].values(),key
            assert item in load(d/f'advancement/recipes/{key}.json')['rewards']['recipes']
            path=load(a/f'items/{key}.json')['model']['model'].split(':')[1]
            tex=load(a/f'models/{path}.json')['textures']['layer0'].split(':')[1]
            im=Image.open(a/f'textures/{tex}.png')
            assert im.getbbox() and im.size==(16,16),key
assert Image.open(root/'assets/eternia/textures/entity/ornaments.png').size==(64,64)
assert load(root/'eternia/registry/enchantment_visuals.json')['enchantments']['minecraft:unbreaking']['held']=='GLINT'
print("72 armour pieces, 36 sheets, coin exclusivity, accessory sheet and Unbreaking checked")
