"""Generate the six additional Dragonkind sets with the project's armour artists."""
from pathlib import Path
from copy import deepcopy
import json
import dragon_armor_art as standard
import dragon_light_armor_art as light
import dragon_heavy_armor_art as heavy
from dragon_themes import THEMES, named

# Body cut, six scale shades, contrasting trim.
sets = {
 'psychic': ('withered','180f32 391453 60277e a047ba df7ef1 ffc5ff','672d7f 9856ae d182c7 f8a2d0 ffd5dc fff7e5'),
 'water': ('glacial','061c33 073f60 09678b 149ab6 5ddcda c5fff0','154167 237d91 47a2a8 83c8ba c2eee2 f4fffe'),
 'thunder': ('tempest','131730 232e58 3c5185 657fba a4baff e6f6ff','413568 645c95 9486b0 cdbfdf ffe1a1 fffff1'),
 'lightning': ('light','302019 654020 99711e d7a11c ffe457 fffff1','462919 785121 ad7225 ddb541 ffe585 fffff3'),
 'acid': ('inferno','17231b 374727 5f7320 96b428 d1ec35 f8ffac','55341e 936325 c89831 ffd15e fff39d fffff2'),
 'poison': ('earth','181629 27263c 254c43 34765c 70bd62 bbe884','241632 452056 792885 b8589f ea85cb ffc8fe')
}
root=Path(__file__).resolve().parents[1]/'src/main/resources'
a=root/'assets/eternia_dragonkind'
d=root/'data/eternia_dragonkind'
def clone(folder,key,name):
    (folder/(name+'.json')).write_text((folder/(key+'.json')).read_text().replace('inferno',name.split('_')[0]))

def main():
    lang=a/'lang/en_us.json'
    labels=json.loads(lang.read_text())
    tags=list((root/'data/minecraft/tags/item').glob('*_armor.json'))
    essence=root/'data/eternia/tags/item/essence'
    tags += [essence/x for x in ['kind/armor.json','kind/equipment.json','rarity/epic.json']]
    for species,(shape,ramp,trim) in sets.items():
        theme=deepcopy(THEMES[shape])
        for cut in ('light','armor'):
            theme[cut].update(named('012345',ramp))
            theme[cut].update(named('BC',' '.join(trim.split()[3:5])))
        theme['heavy'].update(plate=ramp,cord=trim,trim=trim)
        ids=[]
        for art,mode,suffix in [(standard,'armor',''),(light,'light','_light'),(heavy,'heavy','_heavy')]:
            colors=theme[mode]
            base=species+suffix
            for folder in (a/'equipment/dragon_armor', d/'tags/item/dragon_repair'):
                clone(folder,'inferno'+suffix,base)
            for layer,img in [('humanoid',art.main_sheet(shape,colors)),('humanoid_leggings',art.leggings_sheet(shape,colors) if art==standard else art.leggings_sheet(colors))]:
                img.save(a/f'textures/entity/equipment/{layer}/dragon_armor/{base}.png')
            for slot in ('helmet','chestplate','leggings','boots'):
                key='inferno'+suffix+'_'+slot
                item=base+'_'+slot
                ids.append('eternia_dragonkind:'+item)
                labels['item.eternia_dragonkind.'+item]=labels['item.eternia_dragonkind.'+key].replace('Inferno',species.title())
                for folder in (a/'items',a/'models/item/icons',d/'recipe',d/'advancement/recipes'):
                    clone(folder,key,item)
                rows=getattr(art,{'helmet':'HELMETS','chestplate':'CHESTPLATES'}.get(slot,''),{}).get(shape,art.ICONS.get(slot))
                img=art.icon(rows,colors) if rows else art.icon(art.CHESTPLATE,colors,art.CHESTPLATE_SHADE)
                img.save(a/f'textures/item/icons/{item}.png')
        for file in tags+[essence/f'affinity/{species}.json']:
            if not file.exists(): continue
            data=json.loads(file.read_text())
            for key in ids:
                if key in data['values']:continue
                if file.parent.name=='affinity' or key.replace(species,'inferno') in data['values']:data['values'].append(key)
                original=key.replace(':'+species+'_',':inferno_')
                if any(isinstance(v,dict) and v.get('id')==original for v in data['values']):
                    if not any(isinstance(v,dict) and v.get('id')==key for v in data['values']):
                        data['values'].append({'id':key,'required':False})
            file.write_text(json.dumps(data,indent=1 if file.name.endswith('_armor.json') else 2)+'\n')
    lang.write_text(json.dumps(labels,ensure_ascii=False,indent=2)+'\n')
if __name__=='__main__':main()
