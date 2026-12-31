"""Run from root after forge.cjs. Updates all existing routes for obtaining skill manuals."""
from pathlib import Path
import json,re
res=Path('src/main/resources')
reg=res/'eternia/registry'
data=res/'data/eternia'
def dump(p,o): p.write_text(json.dumps(o,ensure_ascii=False,indent=2)+'\n')
def read(p):return json.loads(p.read_text())
rows=[]
def skill(id,name,desc,cost,cd,steps,target='self',radius=0):
 rows.append(dict(id=id,name=name,desc=desc,fuel='STAMINA',stamina=cost,cost=cost,cd=cd,target=target,range=7 if target=='aimed' else 0,radius=radius,theme='PHYSICAL',do=steps))
def buff(effect,time,level=0):return ['self','minecraft:'+effect,time,level]
skill('birth_human','Make Do','Gain speed and haste for 8s to gather supplies or escape.',12,24,[buff('speed',8),buff('haste',8)])
skill('birth_demon','Borrowed Shadow','Blind targets in a short cone for 2s and mark them with a glow for 6s.',15,20,[['effect','minecraft:blindness',2,0],['effect','minecraft:glowing',6,0]],'cone',5)
skill('birth_dragon','First Downbeat','Spring forward and slow your fall for 5s. Aim across a gap.',16,18,[buff('slow_falling',5),['dash',.93,.56]])
recipes={}
def art(seal,material,id,*args):
 key='field_'+id
 skill(key,*args)
 recipes[key]=(seal,material)
art('guard','turtle_scute','tuck','Tuck and Roll','Brace for 2s and slow your descent for 4s.',16,18,[buff('resistance',2),buff('slow_falling',4)])
art('strike','brick','knock','Bell Ringer','Deal 5 damage and knock one target away within seven blocks.',17,9,[['damage',5,'NONE'],['push',.55,.15]],'aimed')
art('step','rabbit_foot','switchback','Switchback','Vault forward and gain jump boost for 5s.',14,10,[buff('jump_boost',5),['dash',.68,.52]])
art('sight','glow_ink_sac','trail','Foxfire Trail','Outline creatures ahead for 8s. See in darkness for 16s.',18,26,[['effect','minecraft:glowing',8,0],buff('night_vision',16)],'cone',8)
art('spirit','honeycomb','rally','Stand Together','Give yourself and nearby players resistance for 4s.',26,30,[['effect','minecraft:resistance',4,0]],'allies',5)
art('frost','snowball','rime','Rime Trap','Chill one target within seven blocks and slow it for 4s.',18,14,[['freeze',2],['effect','minecraft:slowness',4,0]],'aimed')
art('stone','flint','quarry','Quarry Rhythm','Gain haste II for 10s, trading away speed for the first 3s.',22,26,[buff('haste',10,1),buff('slowness',3)])
art('shade','fermented_spider_eye','veil','Smoke Screen','Blind nearby creatures for 2s and sprint for 4s.',22,20,[['effect','minecraft:blindness',2,0],buff('speed',4,1)],'area',4)
art('storm','lightning_rod','break','Thunderclap','Throw enemies ahead up and away. Gives you time to reposition.',20,15,[['push',1.1,.45]],'cone',5)
art('flame','magma_cream','kiln','Kiln Walk','Gain fire resistance for 8s. Plan your exit first.',24,34,[buff('fire_resistance',8)])
art('water','kelp','dive','Pearl Diver','Breathe underwater for 20s and swim faster for 6s.',20,35,[buff('water_breathing',20),buff('dolphins_grace',6)])
art('wind','phantom_membrane','catch','Catch the Wind','Give yourself and nearby players slow falling for 8s.',18,23,[['effect','minecraft:slow_falling',8,0]],'allies',6)
dump(reg/'first_breath.json',dict(skills=rows))
families={'frost':'ice_lance|frost|blizzard','storm':'lightning|thunder','flame':'fire|flame|heat|meteor','water':'water','wind':'wind|feather|fall|landing','stone':'stone|ground|patient|iron_body','shade':'shadow|poison|drain|intimidate|feint','sight':'sense|night','guard':'guard|shield|stance|iron_skin|barrier|stand|counter|second_skin','step':'dash|step|leap|lunge|stride|blink|haste','spirit':'holy|cure|meditate|cry|adrenaline|gravity'}
# Explicit spell seals override generic keyword matches.
spell_seals={
 'spell_wingbeat':'wind',
 'spell_verdant_bulwark':'guard',
 'spell_pocket_lighthouse':'sight',
 'spell_blessing_of_the_bold':'spirit',
 'spell_hex_of_heavy_pockets':'stone',
 'spell_a_favour_from_below':'spirit',
 'spell_borrowed_breath':'water',
 'spell_infernal_sanctuary':'guard',
 'spell_curse_of_the_squeaky_boots':'storm',
 'spell_emotional_damage':'shade',
 'spell_power_word_trip':'stone',
 'spell_infernal_itch':'flame',
 'spell_dreadful_manners':'shade',
 'spell_glimmer_sight':'sight',
 'spell_river_gills':'water',
 'spell_root_tide':'stone',
 'spell_sapbound_renewal':'spirit',
 'spell_prism_shear':'strike',
 'spell_veiled_footfall':'shade',
 'spell_favour_of_cinders':'spirit',
 'spell_debt_of_ashes':'shade',
 'spell_mutual_aid':'guard',
 'spell_glacier_stamp':'frost',
 'spell_mountain_hide':'guard',
 'spell_scaleweave':'stone',
 'spell_indoor_voice':'storm',
 'spell_overclocked_scales':'flame',
 'spell_rime_splinter':'frost',
 'spell_wayfarers_pulse':'step',
 'spell_campfire_spark':'flame',
 'spell_hammer_echo':'storm',
 'spell_aions_tactical_withdrawal':'step',
 'spell_floor_tax':'stone',
 'spell_lesser_public_humiliation':'sight',
 'spell_recreational_sneezing':'wind',
 'spell_lesser_colonoscopy':'sight', 'spell_greater_colonoscopy':'sight',
}
def family(id):
 if id in spell_seals:return spell_seals[id]
 if id in recipes:return recipes[id][0]
 return next((f for f,r in families.items() if re.search(r,id)),'strike')
def patch(o):
 if isinstance(o,list):
  for v in o:patch(v)
 if not isinstance(o,dict):return
 if 'minecraft:custom_data' in o and 'skill' in o['minecraft:custom_data']:
  id=o['minecraft:custom_data']['skill']
  o['minecraft:item_model']='eternia:scroll/'+family(id)
  if 'minecraft:custom_name' in o:
   t=o['minecraft:custom_name']
   if isinstance(t,dict):t['text']=t['text'].replace('Skill Book','Skill Scroll')
   else:o['minecraft:custom_name']=t.replace('Skill Book','Skill Scroll')
 for v in o.values():patch(v)
folder=data/'recipe/skill_manual'
adv=data/'advancement/recipes/skill_manual'
for a in rows[3:]:
 id=a['id']
 o=read(folder/'dash.json')
 o['ingredients']=['minecraft:paper','minecraft:string','minecraft:ink_sac','minecraft:'+recipes[id][1]]
 c=o['result']['components'];c['minecraft:custom_data']['skill']=id;c['minecraft:custom_name']['text']='Skill Scroll: '+a['name']
 dump(folder/(id+'.json'),o)
 unlock=read(adv/'dash.json')
 unlock['rewards']['recipes']=['eternia:skill_manual/'+id]
 dump(adv/(id+'.json'),unlock)
for p in folder.glob('*.json'):
 o=read(p);patch(o)
 if 'minecraft:book' in o['ingredients']:
  o['ingredients'].remove('minecraft:book');o['ingredients']+=['minecraft:paper','minecraft:string']
 dump(p,o)
for p in adv.glob('*.json'):
 p.write_text(p.read_text().replace('minecraft:book','minecraft:paper').replace('has_book','has_paper'))
for i,name in enumerate(['basic','advanced']):
 p=data/('loot_table/chests/skill_manual_'+name+'.json')
 o=read(p)
 entries=o['pools'][0]['entries']
 entries[:]=[e for e in entries if 'field_' not in str(e)]
 for a in rows[3+i::2]:
  components=read(folder/(a['id']+'.json'))['result']['components']
  entries.append(dict(type='minecraft:item',name='eternia:skill_book',weight=1,modifier=[dict(type='minecraft:set_components',components=components)]))
 patch(o);dump(p,o)
ids={p.stem for p in folder.glob('*.json')}
for p in reg.glob('universal_skills*.json'):ids.update(j['id'] for j in read(p)['skills'])
code=['package eternia.progress;','','final class ScrollArt {','    static String seal(String id) {','        return switch (id) {']
for f in list(families)+['strike']:
 group=', '.join('"'+id+'"' for id in sorted(ids) if family(id)==f)
 if group:code.append('            case '+group+' -> "'+f+'";')
code+=['            default -> "spirit";','        };','    }','}']
Path('src/main/java/eternia/progress/ScrollArt.java').write_text('\n'.join(code)+'\n')
print(len(ids),'mapped skills',len(list(folder.glob('*.json'))),'recipes')
