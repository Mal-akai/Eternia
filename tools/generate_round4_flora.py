"""Original native plant sprites, consumable icons, recipes and foraging data."""
from pathlib import Path
from PIL import Image,ImageDraw
import json
ROOT=Path(__file__).resolve().parents[1]/'src/main/resources'
A=ROOT/'assets/eternia'; D=ROOT/'data/eternia'
PLANTS={
'bloodberry':('Bloodberry','red','#8a293d','#d75764','#ffa49a','berries'),
'mistcap':('Mistcap','gray','#3d424e','#798899','#cee0dc','mushroom'),
'swiftmint':('Swiftmint','lime','#25583c','#56ae68','#c3eda4','mint'),
'ironroot':('Ironroot','brown','#654431','#a87849','#ddbd77','root'),
'cloudthistle':('Cloudthistle','white','#667f9e','#a5c6e2','#f3fafb','thistle'),
'dawnlotus':('Dawnlotus','pink','#863a6c','#e889aa','#fff0a6','lotus'),
'bitterleaf':('Bitterleaf','green','#314e26','#79984a','#bcd573','leaves'),
'siltbulb':('Siltbulb','orange','#754c2b','#cf9844','#f4d485','bulbs'),
'azurebloom':('Azurebloom','blue','#274e91','#528ee0','#9beeff','azure'),
'soulclover':('Soulclover','cyan','#254b57','#4cb8ab','#c8fce0','clover')}
PREP={
'bloodberry_jam':('Bloodberry Jam','bloodberry','honeycomb',False),
'mistcap_stew':('Mistcap Stew','mistcap','bowl',False),
'swiftmint_tea':('Swiftmint Tea','swiftmint','honeycomb',True),
'ironroot_broth':('Ironroot Broth','ironroot','carrot',True),
'cloudthistle_tea':('Cloudthistle Tea','cloudthistle','honeycomb',True),
'dawnlotus_draught':('Dawnlotus Draught','dawnlotus','glistering_melon_slice',True),
'bitterleaf_salve':('Bitterleaf Salve','bitterleaf','honeycomb',True),
'siltbulb_roast':('Siltbulb Roast','siltbulb','baked_potato',False),
'azurebloom_essence':('Azurebloom Essence','azurebloom','amethyst_shard',True),
'soulclover_elixir':('Soulclover Elixir','soulclover','glow_berries',True),
'emberbloom_infusion':('Emberbloom Infusion','emberbloom','honeycomb',True),
'moonwort_tea':('Moonwort Tea','moonwort','honeycomb',True),
'silverfern_salve':('Silverfern Salve','silverfern','honeycomb',True)}
OLD={'emberbloom':('#78372d','#d26c36','#ffbf70'),'moonwort':('#594270','#9574b7','#ebc4f2'),'silverfern':('#335951','#78a796','#c3e0ca')}
def dump(p,d):
 p.parent.mkdir(parents=True,exist_ok=True);p.write_text(json.dumps(d,indent=2,ensure_ascii=False)+'\n')
def sprite(shape,dark,mid,light):
 im=Image.new('RGBA',(16,16));d=ImageDraw.Draw(im)
 stem='#315837';leaf='#547f47';lit='#93ae61'
 def line(pts,c,w=1):d.line(pts,fill=c,width=w)
 def poly(pts,c):d.polygon(pts,fill=c)
 def ball(x,y,r=2):
  d.ellipse((x-r,y-r,x+r,y+r),fill=dark);d.ellipse((x-r+1,y-r+1,x+r-1,y+r-1),fill=mid);d.point((x-1,y-1),fill=light)
 if shape=='mushroom':
  for x,y,r in [(4,9,3),(10,5,5)]:
   d.rectangle((x-1,y+1,x+1,14),fill='#ae9b88');line([(x-1,y+1),(x-1,14)],'#544f49')
   d.ellipse((x-r,y-r,x+r,y+2),fill=dark);d.ellipse((x-r+1,y-r+1,x+r-1,y+1),fill=mid);line([(x-r+2,y-1),(x,y-2),(x+r-2,y-1)],light)
  return im
 line([(7,15),(8,9),(7,3)],stem,2);line([(8,14),(9,9),(8,4)],leaf)
 for x,y,sign in [(7,13,-1),(8,10,1),(7,7,-1)]:
  poly([(x,y),(x+sign*5,y-4),(x+sign*5,y),(x+sign*2,y+1)],stem)
  line([(x,y),(x+sign*4,y-3)],lit)
 if shape=='berries':
  for x,y in [(5,5),(10,6),(7,9),(3,9),(12,10)]:ball(x,y)
 elif shape=='mint':
  for x,y,sign in [(8,3,-1),(8,6,1),(8,9,-1),(8,12,1)]:
   poly([(x,y),(x+sign*5,y-3),(x+sign*6,y),(x+sign*3,y+2)],dark)
   poly([(x,y),(x+sign*4,y-2),(x+sign*5,y),(x+sign*3,y+1)],mid)
   line([(x,y),(x+sign*4,y-1)],light)
 elif shape in ('root','bulbs'):
  for x,y in [(5,12),(10,12)]:
   poly([(x-3,y-2),(x+2,y-3),(x+3,y),(x,y+3),(x-2,y+1)],dark)
   poly([(x-2,y-1),(x+2,y-2),(x+2,y),(x,y+2)],mid);d.point((x-1,y-1),fill=light)
  for x,y,s in [(6,5,-1),(10,6,1),(8,4,1)]:
   poly([(x,10),(x+s*4,y),(x+s*3,y+4)],leaf)
 elif shape=='thistle':
  for x,y in [(7,3),(12,7)]:
   poly([(x-4,y),(x-2,y-1),(x-1,y-3),(x+1,y-3),(x+2,y-1),(x+4,y),(x+2,y+3),(x-2,y+3)],dark)
   d.ellipse((x-2,y-2,x+2,y+2),fill=mid);line([(x-2,y),(x,y-2),(x+2,y)],light)
 elif shape=='lotus':
  for pts in [[(8,10),(0,5),(4,4),(7,7)],[(8,10),(15,5),(12,4),(9,7)],[(8,10),(3,2),(7,2),(8,6)],[(8,10),(12,2),(9,2),(8,6)]]:poly(pts,dark)
  for pts in [[(8,8),(1,5),(5,5)],[(8,8),(14,5),(11,5)],[(8,8),(4,3),(7,3)],[(8,8),(11,3),(9,3)]]:poly(pts,mid)
  ball(8,6,2)
 elif shape=='leaves':
  for x,y,sign in [(8,4,1),(8,7,-1),(8,10,1),(7,13,-1)]:
   poly([(x,y),(x+sign*5,y-5),(x+sign*6,y-4),(x+sign*3,y+1)],dark)
   poly([(x,y),(x+sign*4,y-4),(x+sign*4,y-2),(x+sign*2,y+1)],mid)
   line([(x,y),(x+sign*4,y-3)],light)
 elif shape=='azure':
  for x,y in [(5,4),(11,6)]:
   for dx,dy in [(-2,0),(2,0),(0,-2),(0,2)]:ball(x+dx,y+dy,2)
   d.point((x,y),fill=light)
 elif shape=='clover':
  for x,y in [(7,4),(4,6),(10,6),(7,9)]:ball(x,y,3)
  d.rectangle((6,5,8,7),fill=mid);d.point((7,6),fill=light)
 return im
def asset_item(key,texture):
 dump(A/'models/item'/f'{key}.json',{'parent':'minecraft:item/generated','textures':{'layer0':texture}})
 dump(A/'items'/f'{key}.json',{'model':{'type':'minecraft:model','model':f'eternia:item/{key}'}})
def recipe(key,ingredients,result,count=1):
 dump(D/'recipe/flora'/f'{key}.json',{'type':'minecraft:crafting_shapeless','ingredients':ingredients,'result':{'id':result,'count':count}})
 dump(D/'advancement/recipes/flora'/f'{key}.json',{'parent':'minecraft:recipes/root','criteria':{'has_plant':{'trigger':'minecraft:inventory_changed','conditions':{'items':[{'items':ingredients[0]}]}}},'rewards':{'recipes':[f'eternia:flora/{key}']}})
entries=[]
for k,(name,dye,dark,mid,light,shape) in PLANTS.items():
 mature=sprite(shape,dark,mid,light)
 for stage in range(3):
  p=A/'textures/block/flora'/f'{k}_{stage}.png';p.parent.mkdir(parents=True,exist_ok=True)
  im=Image.new('RGBA',(16,16));size=(7,6) if stage==0 else (11,11) if stage==1 else (16,16)
  im.alpha_composite(mature.resize(size,Image.Resampling.NEAREST),((16-size[0])//2,16-size[1]));im.save(p)
  dump(A/'models/block/flora'/f'{k}_{stage}.json',{'parent':'minecraft:block/cross','render_type':'minecraft:cutout','textures':{'cross':f'eternia:block/flora/{k}_{stage}'}})
 dump(A/'blockstates'/f'{k}.json',{'variants':{f'age={i}':{'model':f'eternia:block/flora/{k}_{i}'} for i in range(3)}})
 asset_item(k,f'eternia:block/flora/{k}_2')
 dump(D/'loot_table/blocks'/f'{k}.json',{'type':'minecraft:block','pools':[{'rolls':1,'entries':[{'type':'minecraft:item','name':f'eternia:{k}'}],'condition':{'type':'minecraft:survives_explosion'}}]})
 recipe(k+'_dye',[f'eternia:{k}'],f'minecraft:{dye}_dye',2)
 entries.append({'id':k,'blocks':[f'eternia:{k}'],'ready':'age=2','spots':2,'glow':light,'yield':[{'item':f'eternia:{k}','min':1,'max':1}],'after':'age=0'})
for k,(name,herb,catalyst,drink) in PREP.items():
 colors=PLANTS[herb][2:5] if herb in PLANTS else OLD[herb]
 dark,mid,light=colors
 im=Image.new('RGBA',(16,16));d=ImageDraw.Draw(im)
 if drink:
  d.polygon([(6,1),(9,1),(9,4),(12,6),(13,12),(11,15),(4,15),(2,12),(3,6),(6,4)],fill='#364a56')
  d.polygon([(6,4),(9,4),(11,7),(12,12),(10,14),(5,14),(3,12),(4,7)],fill=mid)
  d.line([(5,7),(4,11),(5,13)],fill=light);d.line([(10,9),(11,12),(10,13)],fill=dark)
  d.rectangle((5,0,10,2),fill='#825f43');d.line((6,0,9,0),fill='#d5ae70')
 else:
  if k.endswith('jam'):
   d.rounded_rectangle((3,3,12,14),radius=2,fill='#4e4036');d.rounded_rectangle((4,5,11,13),radius=2,fill=mid);d.rectangle((2,2,13,4),fill='#bc9860');d.line((5,6,5,12),fill=light)
  else:
   d.polygon([(1,7),(14,7),(12,13),(10,15),(5,15),(3,13)],fill='#6c4530')
   d.ellipse((1,3,14,10),fill=dark);d.ellipse((2,4,13,9),fill=mid)
   d.line((4,5,9,5),fill=light);d.point((11,7),fill=light)
 p=A/'textures/item'/f'{k}.png';im.save(p)
 asset_item(k,f'eternia:item/{k}')
 ingredients=[f'eternia:{herb}',f'minecraft:{catalyst}'] 
 if drink:ingredients+=['minecraft:glass_bottle',f'eternia:{herb}']
 recipe(k,ingredients,f'eternia:{k}')
# Insert only new data, preserve the old registry and its formatting.
p=ROOT/'eternia/registry/forage.json';s=p.read_text()
marker='    {"id": "sweet_berries",'
if '"id": "bloodberry"' not in s:s=s.replace(marker,''.join('    '+json.dumps(e,separators=(',',': '))+',\n' for e in entries)+marker)
p.write_text(s)
p=A/'lang/en_us.json';s=p.read_text()
keys={}
for k,(name,*_) in PLANTS.items():keys['block.eternia.'+k]=name
for k,(name,*_) in PREP.items():keys['item.eternia.'+k]=name
if '"block.eternia.bloodberry"' not in s:s=s.rstrip()[:-1].rstrip()+',\n'+',\n'.join('  '+json.dumps(k)+': '+json.dumps(v) for k,v in keys.items())+'\n}\n'
p.write_text(s);json.loads(s)
