"""Alternative, save-compatible uses for monster parts, dragon parts, cut gems and flora."""
import json
from pathlib import Path
ROOT=Path(__file__).resolve().parents[1]
DATA=ROOT/'src/main/resources/data/eternia'
ART='eternia_artisans:'
E='eternia:'
DR='eternia_dragonkind:'
M='minecraft:'
TAGS={
 'pigments':(['emberbloom','silverfern'],['azurebloom','bloodberry']),
 'spring':(['sunpetal','silverfern'],['dawnlotus','bitterleaf']),
 'mist':(['moonwort','rainreed'],['mistcap','cloudthistle']),
 'hardy':(['silverfern','frostbell'],['ironroot','siltbulb']),
 'swift':(['rainreed','sunpetal'],['swiftmint','soulclover']),
 'cold':(['frostbell','moonwort'],['azurebloom','cloudthistle']),
}
def write(path,obj):
    path.parent.mkdir(parents=True,exist_ok=True)
    path.write_text(json.dumps(obj,indent=2,ensure_ascii=False)+'\n')
def herb(s):return '#eternia:connections/'+s
def gem(t):return {'neoforge:ingredient_type':'eternia_artisans:cut_gem','tier':t}
def recipe(name,ingredients,result):
    obj={'type':'minecraft:crafting_shapeless','category':'misc','ingredients':ingredients,'result':result}
    write(DATA/f'recipe/connections/{name}.json',obj)
    # Unlock by a thematic item, not a special recipe-specific advancement chain.
    key=next(x for x in ingredients if isinstance(x,str) and x.startswith(E) and not x.startswith('#')) if any(isinstance(x,str) and x.startswith(E) for x in ingredients) else next(x for x in ingredients if isinstance(x,str) and x.startswith(DR)) if any(isinstance(x,str) and x.startswith(DR) for x in ingredients) else M+'glass_bottle'
    write(DATA/f'advancement/recipes/connections/{name}.json',{'parent':M+'recipes/root','criteria':{'has_material':{'trigger':M+'inventory_changed','conditions':{'items':[{'items':key}]}},'has_the_recipe':{'trigger':M+'recipe_unlocked','conditions':{'recipe':E+'connections/'+name}}},'requirements':[['has_material','has_the_recipe']],'rewards':{'recipes':[E+'connections/'+name]}})
def main():
    for name,(old,new) in TAGS.items():
        write(DATA/f'tags/item/connections/{name}.json',{'replace':False,'values':[E+x for x in old]+[{'id':E+x,'required':False} for x in new]})
    inks=[
       ('common_pigment',[M+'glass_bottle',herb('pigments'),E+'cave_glaze'],'magic_ink',1),
       ('common_resin',[M+'glass_bottle',herb('spring'),E+'heartwood'],'magic_ink',1),
       ('uncommon_refined',[M+'glass_bottle',M+'glass_bottle',ART+'uncommon_mana_crystal_dust',gem(1),E+'air_mote',herb('swift')],'uncommon_magic_ink',2),
       ('rare_refined',[M+'glass_bottle',M+'glass_bottle',ART+'rare_mana_crystal_dust',gem(2),E+'warden_resin',herb('mist')],'rare_magic_ink',2),
       ('epic_refined',[M+'glass_bottle',M+'glass_bottle',ART+'epic_mana_crystal_dust',gem(3),DR+'light_scale',E+'lattice_shard',herb('cold')],'epic_magic_ink',2),
    ]
    for name,ingredients,ink,n in inks:recipe('ink_'+name,ingredients,{'id':ART+ink,'count':n})
    # The original scroll component data, including skill ID and appearance, is retained byte-for-byte in value.
    spells=[
       ('spell_campfire_spark',[E+'fire_mote',herb('pigments')]),
       ('spell_rime_splinter',[E+'ice_mote',herb('cold')]),
       ('spell_river_gills',[E+'water_mote',herb('mist')]),
       ('spell_root_tide',[E+'heartwood',E+'earth_mote',herb('hardy')]),
       ('spell_sapbound_renewal',[E+'warden_resin',herb('spring'),gem(1)]),
       ('spell_prism_shear',[E+'light_mote',gem(2),herb('pigments')]),
       ('spell_veiled_footfall',[E+'gloam_thread',E+'darkness_mote',herb('mist')]),
       ('spell_glacier_stamp',[DR+'glacial_scale',E+'ice_mote',herb('cold')]),
       ('spell_scaleweave',[DR+'earth_scale',E+'slateback_plate',herb('hardy')]),
       ('spell_wayfarers_pulse',[E+'sail_feather',herb('swift')]),
    ]
    for skill,inputs in spells:
        source=DATA/f'recipe/skill_manual/{skill}.json'
        result=json.loads(source.read_text())['result']
        recipe(skill,[M+'paper',*inputs],result)
if __name__=='__main__':main()
