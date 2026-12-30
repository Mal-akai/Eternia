"""Original 32px architecture palette and game-ready models; deterministic, no external texture sources."""
from pathlib import Path
from PIL import Image, ImageDraw
import json, random, hashlib
ROOT=Path(__file__).resolve().parents[1]
AS=ROOT/'src/main/resources/assets/eternia'
DATA=ROOT/'src/main/resources/data/eternia'
TEX=AS/'textures/block/architecture'
TEX.mkdir(parents=True,exist_ok=True)
def save(p,d):
 p.parent.mkdir(parents=True,exist_ok=True)
 p.write_text(json.dumps(d,indent=2,ensure_ascii=False)+'\n')
def noise(name,base,amp=7):
 r=random.Random(int(hashlib.sha256(name.encode()).hexdigest()[:8],16))
 im=Image.new('RGB',(32,32))
 for y in range(32):
  for x in range(32):
   n=r.randint(-amp,amp)+r.randrange(-2,3)
   im.putpixel((x,y),tuple(max(0,min(255,v+n)) for v in base))
 return im
def limestone():
 im=noise('limestone',(216,204,175),7);d=ImageDraw.Draw(im)
 for x,y,w in [(2,5,5),(17,12,8),(4,22,9),(24,28,5)]:
  d.line((x,y,x+w,y+1),fill=(198,184,151))
  d.line((x+1,y+1,x+w-1,y+2),fill=(229,217,187))
 return im
def ashlar():
 im=limestone();d=ImageDraw.Draw(im)
 for y in (0,16):
  d.line((0,y,31,y),fill=(156,143,117));d.line((0,y+1,31,y+1),fill=(235,222,190))
  for x in ([0,16] if y==0 else [8,24]):
   d.line((x,y,x,y+15),fill=(158,145,119))
   d.line(((x+1)%32,y+1,(x+1)%32,y+15),fill=(232,220,190))
 return im
def plaster(name,base):
 im=noise(name,base,4);d=ImageDraw.Draw(im)
 for x,y in [(4,6),(21,3),(15,19),(27,26),(2,29)]:
  dark=tuple(max(0,v-13) for v in base);light=tuple(min(255,v+7) for v in base)
  d.line((x,y,x+2,y),fill=dark);d.point((x+2,y+1),fill=light)
 return im
def roof():
 im=noise('tile',(148,65,40),6);d=ImageDraw.Draw(im);r=random.Random(435)
 for y in range(0,32,8):
  for x in range(-8,32,8):
   xx=x+(4 if y%16 else 0);delta=r.randint(-10,10)
   def c(rgb):return tuple(max(0,min(255,v+delta)) for v in rgb)
   d.rectangle((xx,y,xx+7,y+7),fill=c((125,56,40)))
   d.rectangle((xx+1,y+1,xx+6,y+5),fill=c((169,80,48)))
   d.line((xx+2,y+1,xx+2,y+5),fill=c((198,104,62)))
   d.line((xx+3,y+1,xx+3,y+5),fill=c((211,116,72)))
   d.line((xx+6,y+1,xx+6,y+5),fill=c((145,63,39)))
   d.line((xx+1,y+6,xx+6,y+6),fill=c((103,45,32)))
   d.line((xx+2,y+7,xx+5,y+7),fill=c((137,60,38)))
   if r.random()<.35:d.point((xx+4,y+2),fill=c((225,130,80)))
 return im
def flutes():
 im=noise('flutes',(210,199,171),5);d=ImageDraw.Draw(im)
 for x in range(0,32,8):
  for i,c in enumerate([(158,142,118),(178,165,141),(202,188,159),(230,218,192),(237,225,201),(222,209,180),(196,181,153),(173,159,134)]):
   d.line((x+i,0,x+i,31),fill=c)
 return im
def frieze():
 im=limestone();d=ImageDraw.Draw(im)
 for y,col in [(2,(155,134,96)),(3,(241,225,185)),(26,(155,134,96)),(28,(241,225,185))]:d.line((0,y,31,y),fill=col,width=2)
 for x in (0,16):
  p=[(x,9),(x+11,9),(x+11,21),(x+4,21),(x+4,14),(x+7,14),(x+7,18)]
  d.line(p,fill=(75,112,112),width=2)
  d.line([(a,b+1) for a,b in p],fill=(119,153,146),width=1)
 return im
def mosaic():
 im=noise('mosaic',(226,214,182),4);d=ImageDraw.Draw(im)
 for y in range(0,32,4):
  for x in range(0,32,4):
   dx=abs(x+2-16);dy=abs(y+2-16)
   c=(54,105,107) if dx+dy in (12,16) else (183,100,62) if dx+dy==4 else (217,205,174)
   if x in (0,28) or y in (0,28):c=(58,95,96)
   d.rectangle((x,y,x+3,y+3),fill=(143,133,111));d.rectangle((x+1,y+1,x+3,y+3),fill=c)
 return im
def wood():
 im=noise('cedar',(112,72,43),5);d=ImageDraw.Draw(im)
 for x in (0,8,16,24):
  d.line((x,0,x,31),fill=(70,43,28));d.line((x+1,0,x+1,31),fill=(151,101,59))
  d.line((x+4,3,x+4,21),fill=(127,83,46))
  d.line((x+6,18,x+6,29),fill=(85,52,33))
 return im
def clay():
 im=noise('clay',(163,86,55),5);d=ImageDraw.Draw(im)
 for y,c in [(3,(203,136,85)),(6,(113,55,39)),(24,(111,57,40)),(27,(192,111,67))]:d.line((0,y,31,y),fill=c,width=2)
 return im
def cloth():
 im=Image.new('RGB',(32,32));d=ImageDraw.Draw(im)
 for x in range(0,32,8):d.rectangle((x,0,x+7,31),fill=(45,101,118) if x%16==0 else (232,219,188))
 for y in range(0,32,4):d.line((0,y,31,y),fill=(124,145,137))
 return im
def embers():
 im=noise('embers',(65,35,26),11);d=ImageDraw.Draw(im);r=random.Random(825)
 for y in range(0,32,5):
  for x in range(0,32,5):
   dx=r.randint(-2,2);dy=r.randint(-2,2)
   d.rectangle((x+dx,y+dy,x+dx+3,y+dy+2),fill=r.choice([(159,53,23),(210,77,27),(241,132,44),(102,42,26)]))
   d.point((x+dx+1,y+dy),fill=(255,181,70))
 return im
textures={'embers':embers(),'limestone':limestone(),'ashlar':ashlar(),'ivory_plaster':plaster('ivory',(226,216,191)),'ochre_plaster':plaster('ochre',(206,164,94)),'rose_plaster':plaster('rose',(186,120,94)),'sage_plaster':plaster('sage',(115,153,135)),'roof_tile':roof(),'fluted':flutes(),'frieze':frieze(),'mosaic':mosaic(),'cedar':wood(),'clay':clay(),'cloth':cloth(),'bronze':noise('bronze',(111,94,55),7)}
for n,im in textures.items():im.save(TEX/(n+'.png'))
# (x1,y1,z1,x2,y2,z2,texture) – same geometry generates model and collision data.
def B(x,y,z,X,Y,Z,t):return (x,y,z,X,Y,Z,t)
def full(t):return [B(0,0,0,16,16,16,t)]
specs={}
def add(id,name,boxes,recipe,*,count=1,wood=False,rotate=False,light=0):
 specs[id]=dict(name=name,boxes=boxes,recipe=recipe,count=count,wood=wood,rotate=rotate,light=light)
M='minecraft:'; E='eternia:'
add('veyr_limestone','Veyr Limestone',full('limestone'),[M+'calcite',M+'sandstone'],count=2)
add('veyr_ashlar','Limestone Ashlar',full('ashlar'),[E+'veyr_limestone']*4,count=4)
for color,dye in [('ivory','white'),('ochre','yellow'),('rose','red'),('sage','cyan')]:
 add(color+'_plaster',color.title()+' Lime Plaster',full(color+'_plaster'),[M+'sand',M+'clay_ball',M+dye+'_dye'],count=4)
add('terracotta_roof_tile','Terracotta Roof Tiles',full('roof_tile'),[M+'terracotta',M+'brick'],count=2)
add('terracotta_roof_slope','Terracotta Roof Slope',[B(0,0,0,16,8,16,'roof_tile'),B(0,8,0,16,16,8,'roof_tile')],[E+'terracotta_roof_tile']*3,count=4,rotate=True)
add('terracotta_roof_ridge','Terracotta Roof Ridge',[B(0,0,0,16,8,16,'roof_tile'),B(4,8,0,12,12,16,'roof_tile'),B(6,12,0,10,14,16,'roof_tile')],[E+'terracotta_roof_tile']*2,count=3,rotate=True)
add('limestone_column_base','Limestone Column Base',[B(0,0,0,16,3,16,'ashlar'),B(2,3,2,14,6,14,'limestone'),B(4,6,4,12,16,12,'fluted')],[E+'veyr_limestone']*2,count=2)
add('limestone_column','Fluted Limestone Column',[B(4,0,3,12,16,13,'fluted'),B(3,0,4,4,16,12,'fluted'),B(12,0,4,13,16,12,'fluted')],[E+'veyr_limestone']*2,count=2)
add('limestone_column_capital','Limestone Column Capital',[B(4,0,4,12,9,12,'fluted'),B(2,9,2,14,12,14,'limestone'),B(0,12,0,16,16,16,'ashlar')],[E+'veyr_limestone']*2,count=2)
add('veyr_frieze','Carved Aegean Frieze',full('frieze'),[E+'veyr_limestone',M+'cyan_dye'],count=2)
add('veyr_mosaic','Geometric Mosaic',full('mosaic'),[E+'veyr_limestone',M+'terracotta',M+'cyan_dye'],count=3)
add('limestone_balustrade','Limestone Balustrade',[B(0,0,5,16,3,11,'ashlar'),B(0,12,5,16,16,11,'limestone'),B(3,3,6,6,12,10,'fluted'),B(10,3,6,13,12,10,'fluted')],[E+'veyr_limestone']*2,count=3,rotate=True)
add('cedar_table','Cedar Table',[B(0,12,0,16,15,16,'cedar')]+[B(x,0,z,x+3,12,z+3,'cedar') for x in (1,12) for z in (1,12)],[M+'spruce_planks']*3+[M+'stick'],wood=True)
add('cedar_bench','Cedar Bench',[B(0,7,3,16,10,13,'cedar'),B(2,0,4,5,7,12,'cedar'),B(11,0,4,14,7,12,'cedar'),B(0,10,11,16,16,13,'cedar')],[M+'spruce_planks']*2+[M+'stick'],wood=True,rotate=True)
add('cedar_stool','Cedar Stool',[B(3,7,3,13,10,13,'cedar')]+[B(x,0,z,x+2,7,z+2,'cedar') for x in (4,10) for z in (4,10)],[M+'spruce_planks',M+'stick'],wood=True)
add('clay_amphora','Clay Amphora',[B(5,0,5,11,2,11,'clay'),B(4,2,4,12,5,12,'clay'),B(3,5,3,13,11,13,'clay'),B(4,11,4,12,13,12,'clay'),B(6,13,6,10,15,10,'clay'),B(5,15,5,11,16,6,'clay'),B(5,15,10,11,16,11,'clay'),B(5,15,6,6,16,10,'clay'),B(10,15,6,11,16,10,'clay'),B(1,8,6,3,12,10,'clay'),B(2,12,6,5,13,10,'clay'),B(13,8,6,15,12,10,'clay'),B(11,12,6,14,13,10,'clay')],[M+'brick']*3)
add('stone_planter','Limestone Planter',[B(2,0,2,14,2,14,'ashlar'),B(1,2,1,15,7,15,'limestone'),B(2,7,2,14,9,14,'minecraft:block/dirt'),B(0,7,0,16,11,2,'ashlar'),B(0,7,14,16,11,16,'ashlar'),B(0,7,2,2,11,14,'ashlar'),B(14,7,2,16,11,14,'ashlar')],[E+'veyr_limestone',M+'dirt'],count=2)
add('striped_awning','Azure Striped Awning',[B(0,12,0,16,15,16,'cloth'),B(0,9,0,16,12,1,'cloth'),B(0,11,15,16,12,16,'cedar')],[M+'white_wool',M+'cyan_wool',M+'stick'],count=2,wood=True,rotate=True)
add('bronze_brazier','Bronze Brazier',[B(4,0,4,12,2,12,'bronze'),B(6,2,6,10,9,10,'bronze'),B(4,9,4,12,11,12,'bronze'),B(2,11,2,14,13,14,'bronze'),B(3,13,3,13,14,13,'embers'),B(2,13,2,14,15,3,'bronze'),B(2,13,13,14,15,14,'bronze'),B(2,13,3,3,15,13,'bronze'),B(13,13,3,14,15,13,'bronze')],[M+'copper_ingot',M+'charcoal',M+'stone'],light=12)
# Garden architecture: matching limestone and cedar, distinct silhouettes and recipes.
add('limestone_cornice','Limestone Cornice',[B(0,0,2,16,5,16,'ashlar'),B(0,5,1,16,10,16,'limestone'),B(0,10,0,16,14,16,'limestone')],[E+'veyr_limestone',M+'quartz'],count=3,rotate=True)
add('limestone_arch_left','Limestone Arch (Left)',[B(0,0,4,4,16,12,'ashlar'),B(4,5,4,8,16,12,'limestone'),B(8,10,4,12,16,12,'limestone'),B(12,13,4,16,16,12,'ashlar')],[E+'veyr_limestone',M+'stone_brick_stairs'],count=2,rotate=True)
add('limestone_arch_right','Limestone Arch (Right)',[B(12,0,4,16,16,12,'ashlar'),B(8,5,4,12,16,12,'limestone'),B(4,10,4,8,16,12,'limestone'),B(0,13,4,4,16,12,'ashlar')],[E+'veyr_limestone',M+'stone_brick_slab'],count=2,rotate=True)
add('cedar_trellis','Cedar Garden Trellis',[B(x,0,7,x+2,16,9,'cedar') for x in (0,7,14)]+[B(0,y,6,16,y+2,10,'cedar') for y in (0,7,14)],[M+'spruce_planks',M+'stick',M+'vine'],count=4,wood=True,rotate=True)
add('cedar_pergola','Cedar Pergola Rafters',[B(0,11,z,16,14,z+2,'cedar') for z in (0,5,10,14)]+[B(x,9,0,x+2,11,16,'cedar') for x in (1,13)],[M+'spruce_planks']*3+[M+'stick']*2,count=3,wood=True,rotate=True)
add('cedar_shutter','Cedar Window Shutter',[B(0,0,7,4,16,10,'cedar'),B(12,0,7,16,16,10,'cedar')]+[B(4,y,7,12,y+2,9,'cedar') for y in (1,5,9,13)],[M+'spruce_planks',M+'spruce_trapdoor'],count=2,wood=True,rotate=True)
add('limestone_fountain_basin','Carved Fountain Basin',[B(0,0,0,16,3,16,'ashlar'),B(0,3,0,16,10,3,'limestone'),B(0,3,13,16,10,16,'limestone'),B(0,3,3,3,10,13,'limestone'),B(13,3,3,16,10,13,'limestone')],[E+'veyr_limestone',M+'water_bucket'],count=2)
# A bucket would be consumed by the shapeless recipe; use lapis as the decorative inlay instead.
specs['limestone_fountain_basin']['recipe']=[E+'veyr_limestone',M+'lapis_lazuli']
add('ceramic_flower_box','Ceramic Flower Box',[B(1,0,3,15,3,13,'clay'),B(1,3,3,15,8,5,'clay'),B(1,3,11,15,8,13,'clay'),B(1,3,5,3,8,11,'clay'),B(13,3,5,15,8,11,'clay'),B(3,3,5,13,6,11,'minecraft:block/dirt')],[M+'brick',M+'dirt',M+'clay_ball'],count=2,rotate=True)
add('cedar_counter','Cedar Shop Counter',[B(0,0,3,16,12,13,'cedar'),B(0,12,1,16,15,15,'cedar')],[M+'spruce_planks']*4+[M+'stone_slab'],wood=True,rotate=True)
add('ivory_settee','Ivory Linen Settee',[B(0,0,2,16,3,14,'cedar'),B(1,3,3,15,8,13,'ivory_plaster'),B(0,8,2,16,15,5,'ivory_plaster'),B(0,6,4,2,12,14,'cedar'),B(14,6,4,16,12,14,'cedar')],[M+'spruce_planks']*2+[M+'white_wool']*2,wood=True,rotate=True)
add('cedar_wall_shelf','Cedar Display Shelf',[B(0,5,0,16,7,9,'cedar'),B(0,3,0,2,5,5,'cedar'),B(14,3,0,16,5,5,'cedar')],[M+'spruce_slab',M+'stick'],count=3,wood=True,rotate=True)
add('stacked_books','Stacked Books',[B(3,0,3,13,2,13,'rose_plaster'),B(4,2,4,12,4,14,'ivory_plaster'),B(2,4,3,12,6,12,'sage_plaster')],[M+'book']*2+[M+'paper'],count=2)
add('woven_rug','Aegean Woven Rug',[B(0,0,0,16,1,16,'mosaic')],[M+'white_carpet',M+'cyan_dye'],count=3)
add('bronze_pendant','Bronze Pendant Light',[B(7,10,7,9,16,9,'bronze'),B(4,8,4,12,10,12,'bronze'),B(5,3,5,11,8,11,'embers'),B(4,1,4,12,3,12,'bronze')],[M+'lantern',M+'copper_ingot'],light=14)
faces=('north','south','east','west','up','down')
def texref(t):return t if ':' in t else 'eternia:block/architecture/'+t
for id,s in specs.items():
 boxes=s['boxes']; names={b[-1] for b in boxes}; textures_map={'t'+str(i):texref(t) for i,t in enumerate(sorted(names))}; lookup={v:k for k,v in textures_map.items()}
 textures_map['particle']=texref(boxes[0][-1])
 if len(boxes)==1 and boxes[0][:6]==(0,0,0,16,16,16):
  model={'parent':'minecraft:block/cube_all','textures':{'all':texref(boxes[0][-1])}}
 else:
  model={'parent':'minecraft:block/block','textures':textures_map,'elements':[{'from':list(b[:3]),'to':list(b[3:6]),'faces':{f:{'texture':'#'+lookup[texref(b[-1])]} for f in faces}} for b in boxes]}
 save(AS/'models/block/architecture'/f'{id}.json',model)
 path='eternia:block/architecture/'+id
 variants={f'facing={d}':{'model':path,**({'y':a} if a else {})} for d,a in [('north',0),('east',90),('south',180),('west',270)]} if s['rotate'] else {'':{'model':path}}
 save(AS/'blockstates'/f'{id}.json',{'variants':variants})
 save(AS/'items'/f'{id}.json',{'model':{'type':'minecraft:model','model':path}})
 recipe={'type':'minecraft:crafting_shapeless','ingredients':s['recipe'],'result':{'id':E+id,'count':s['count']}}
 patterns={'limestone_column_base':[' L ','LLL'],'limestone_column':['L','L'],'limestone_column_capital':['LLL',' L '],'limestone_balustrade':['L L','LLL']}
 if id in patterns:
  recipe={'type':'minecraft:crafting_shaped','pattern':patterns[id],'key':{'L':E+'veyr_limestone'},'result':{'id':E+id,'count':4 if id!='limestone_balustrade' else 5}}
 save(DATA/'recipe/architecture'/f'{id}.json',recipe)
 save(DATA/'loot_table/blocks'/f'{id}.json',{'type':'minecraft:block','pools':[{'rolls':1,'condition':{'type':'minecraft:survives_explosion'},'entries':[{'type':'minecraft:item','name':E+id}]}]})
# preserve existing unrelated assets and order
lang=AS/'lang/en_us.json'; d=json.loads(lang.read_text());d['itemGroup.eternia.architecture']='Eternia Building & Furniture'
for id,s in specs.items():d['block.eternia.'+id]=s['name']
save(lang,d)
for path,ids in [(DATA/'tags/block/built.json',list(specs)),(ROOT/'src/main/resources/data/minecraft/tags/block/mineable/pickaxe.json',[k for k,v in specs.items() if not v['wood']]),(ROOT/'src/main/resources/data/minecraft/tags/block/mineable/axe.json',[k for k,v in specs.items() if v['wood']])]:
 d=json.loads(path.read_text());d['values']=list(dict.fromkeys(d['values']+[E+i for i in ids]));save(path,d)
# Java registration and model collisions share exactly the same dimensions.
out=['package eternia.building;','','// Generated by tools/generate_architecture.py.','final class ArchitectureData {','    record Entry(String id, boolean wood, boolean rotate, int light, int[][] boxes) {}','    static final Entry[] ALL = {']
for id,s in specs.items():
 out.append('        new Entry("'+id+'", '+str(s['wood']).lower()+', '+str(s['rotate']).lower()+', '+str(s['light'])+', new int[][]{'+','.join('{'+','.join(map(str,b[:6]))+'}' for b in s['boxes'])+'}),')
out+=['    };','    private ArchitectureData() {}','}']
(ROOT/'src/main/java/eternia/building/ArchitectureData.java').write_text('\n'.join(out)+'\n')
# Verify all emitted models, block states, texture references and unique crafting inputs.
keys=set()
for id,s in specs.items():
 for box in s['boxes']:
  assert all(0<=v<=16 for v in box[:6]) and all(box[i]<box[i+3] for i in range(3)),(id,box)
  assert ':' in box[-1] or (TEX/(box[-1]+'.png')).is_file(),(id,box[-1])
 model=json.loads((AS/'models/block/architecture'/f'{id}.json').read_text())
 variants=json.loads((AS/'blockstates'/f'{id}.json').read_text())['variants']
 assert len(variants)==(4 if s['rotate'] else 1)
 assert all(v['model']=='eternia:block/architecture/'+id for v in variants.values())
 r=json.loads((DATA/'recipe/architecture'/f'{id}.json').read_text())
 k=(r['type'],tuple(sorted(r['ingredients']))) if 'ingredients' in r else (r['type'],tuple(r['pattern']),tuple(sorted(r['key'].items())))
 assert k not in keys,('duplicate recipe',id);keys.add(k)
 assert r['result']['id']==E+id and (DATA/'loot_table/blocks'/f'{id}.json').is_file()
 assert 'block.eternia.'+id in json.loads(lang.read_text())
 assert (AS/'items'/f'{id}.json').is_file()
assert all(im.size==(32,32) for im in textures.values())
print(f'{len(specs)} blocks / {len(textures)} original 32x32 textures; asset and recipe checks passed')
