"""Original pixel-art foliage for the Living World plant collection."""
from pathlib import Path
from PIL import Image,ImageDraw
import json
root=Path(__file__).resolve().parents[1]/'src/main/resources'
a=root/'assets/eternia';data=root/'data/eternia'
names={'golden_sun_bush':'Golden Sun Drop Bush','tao_lotus':'Tao Lotus','magika_orchid':'Magika Orchid','vital_fern':'Vital Fern','miasma_fern':'Miasma Fern','monstera':'Monstera','parlor_palm':'Parlor Palm','trailing_ivy':'Trailing Ivy','bougainvillea':'Bougainvillea','olive_shrub':'Olive Shrub','young_cypress':'Young Cypress','lavender':'Lavender','white_jasmine':'White Jasmine','hibiscus':'Hibiscus','garden_hosta':'Garden Hosta'}
def save(p,d):
 p.parent.mkdir(parents=True,exist_ok=True);p.write_text(json.dumps(d,indent=2,ensure_ascii=False)+'\n')
def sprite():return Image.new('RGBA',(32,32))
def stem(d,pts,c='#566b32',w=2):d.line(pts,fill=c,width=w)
def leaf(d,x,y,X,Y,w=3,c='#37914c',edge='#214d36',shine='#75b85e'):
 dx=X-x;dy=Y-y;norm=max(1,(dx*dx+dy*dy)**.5);px=-dy/norm*w;py=dx/norm*w
 mx=(x+X)/2;my=(y+Y)/2
 points=[(x,y),(round(mx+px),round(my+py)),(X,Y),(round(mx-px),round(my-py))]
 d.polygon(points,fill=c,outline=edge);d.line((x,y,round(mx),round(my),X,Y),fill=shine)
def flower(d,x,y,c,light,center):
 d.polygon([(x-5,y-1),(x-3,y-4),(x,y-3),(x+3,y-4),(x+5,y-1),(x+3,y+2),(x,y+4),(x-3,y+2)],fill=c)
 d.point((x-2,y-2),fill=light);d.point((x+2,y-1),fill=light);d.rectangle((x-1,y-1,x+1,y+1),fill=center)
def berry(d,x,y):
 d.ellipse((x-3,y-3,x+3,y+3),fill='#915322',outline='#80501f')
 d.ellipse((x-2,y-3,x+2,y+2),fill='#efb33e');d.rectangle((x-1,y-2,x,y-1),fill='#ffe797')
 d.point((x+2,y+1),fill='#c97d24')
def draw(id,age=2):
 im=sprite();d=ImageDraw.Draw(im)
 if id=='golden_sun_bush':
  stem(d,[(16,31),(16,16),(15,7)],'#665937',3)
  for x,y,X,Y in [(16,28,5,23),(16,26,27,21),(16,20,3,14),(16,20,29,13),(15,15,6,7),(15,15,25,6),(15,10,15,2)]:
   leaf(d,x,y,X,Y,5,'#4b9650','#255a38','#a0bd53')
  if age>=1:
   for p in [(9,15),(23,14),(15,7)]:
    if age==2:berry(d,*p)
    else:d.ellipse((p[0]-1,p[1]-1,p[0]+1,p[1]+1),fill='#c6d271')
  if age==2:
   for p in [(5,22),(25,22)]:berry(d,*p)
 elif id in ('vital_fern','miasma_fern','parlor_palm'):
  color,shadow,hi={'vital_fern':('#428b42','#205534','#83b85a'),'miasma_fern':('#47765a','#253e45','#9bb36a'),'parlor_palm':('#4a9a5c','#28573d','#8dbd73')}[id]
  for X,Y in [(2,15),(5,7),(13,3),(19,2),(27,7),(30,16)]:
   stem(d,[(16,31),(16+(X-16)//3,22),(X,Y)],hi)
   for i in (1,2,3,4):
    x=round(16+(X-16)*i/5);y=round(30+(Y-30)*i/5)
    leaf(d,x,y,x-4,y-3,2,color,shadow,hi)
    leaf(d,x,y,x+4,y-3,2,color,shadow,hi)
 elif id=='olive_shrub':
  stem(d,[(16,31),(16,13),(14,5)],'#796347',3)
  for X,Y in [(3,23),(28,22),(6,13),(26,10),(11,4),(20,3)]:
   stem(d,[(16,25),(X,Y)],'#8b7751')
   for i in (1,2,3):
    x=round(16+(X-16)*i/4);y=round(25+(Y-25)*i/4)
    leaf(d,x,y,x-4,y-4,2,'#769a69','#354f3c','#bed19c')
    leaf(d,x,y,x+4,y-5,2,'#769a69','#354f3c','#bed19c')
   d.ellipse((X-1,Y,X+1,Y+3),fill='#34394b')
 elif id=='young_cypress':
  stem(d,[(16,31),(16,7)],'#776045',3)
  for y in range(3,28,3):
   w=2+y//5
   for side in (-1,1):
    leaf(d,16,y+5,16+side*w,y-2,3,'#346a48','#214b37','#78a562')
  leaf(d,16,9,16,1,3,'#467f50','#214b37','#94b775')
 elif id=='garden_hosta':
  for X,Y in [(1,20),(5,10),(12,4),(20,4),(27,10),(30,20),(15,17)]:
   leaf(d,16,31,X,Y,5,'#6f9760','#315a40','#c4d29a')
 elif id=='lavender':
  for X,Y in [(4,8),(10,3),(16,6),(23,2),(29,10)]:
   stem(d,[(16,31),(X,Y)],'#85985a',1)
   leaf(d,16,26,X,20,2,'#637c48','#3e5940','#a7bb77')
   for k in range(4):
    xx=round(X+(16-X)*k/12);yy=Y+k*3
    d.ellipse((xx-2,yy-1,xx+2,yy+2),fill='#816eb3',outline='#544c82')
    d.point((xx-1,yy),fill='#c6b2e4')
 elif id=='monstera':
  for X,Y in [(4,8),(27,7),(5,19),(28,19),(16,2)]:
   stem(d,[(16,31),(X,Y)],'#568044')
   leaf(d,16+(X-16)//2,18,X,Y,6,'#2c8150','#174734','#7cb75f')
   d.line((X+1,Y+2,X+3,Y+4),fill='#174734')
 elif id=='trailing_ivy':
  for X,Y in [(4,25),(9,10),(14,2),(21,5),(27,16),(30,29)]:
   stem(d,[(16,31),(16+(X-16)//2,17),(X,Y)],'#647b38')
   for i in (1,2,3):
    x=round(16+(X-16)*i/4);y=round(30+(Y-30)*i/4);leaf(d,x,y,x+(-5 if i%2 else 5),y-4,3,'#438948','#284e35','#91ad61')
 elif id=='tao_lotus':
  for X,Y in [(3,22),(29,22),(8,15),(24,15)]:leaf(d,16,30,X,Y,5,'#4b8968','#225744','#a7c99a')
  stem(d,[(16,30),(16,14)],'#769969',3)
  flower(d,16,10,'#cfdfbc','#f7efd7','#e6ad54')
  flower(d,16,7,'#e7ead3','#fffae9','#ffe39c')
 else:
  colors={'magika_orchid':('#7f70be','#b8a6ec','#e7eaff'),'bougainvillea':('#bc4776','#ef85a4','#f5d5a7'),'white_jasmine':('#e5e7d3','#ffffff','#c8bd63'),'hibiscus':('#e06442','#ff9a63','#e7c055')}
  c,h,m=colors[id]
  for X,Y in [(5,10),(23,5),(28,17),(14,5)]:
   stem(d,[(16,31),(15+(X-16)//2,19),(X,Y)],'#527c41',2)
   leaf(d,16,25,X,19,4,'#43894f','#245a39','#91bd68');flower(d,X,Y,c,h,m)
 return im
for id,name in names.items():
 ages=[0,1,2] if id=='golden_sun_bush' else [None]
 variants={}
 for age in ages:
  n=id if age is None else id+'_'+str(age)
  tex=a/'textures/block/spirit_garden'/f'{n}.png';tex.parent.mkdir(parents=True,exist_ok=True);draw(id,age if age is not None else 2).save(tex)
  save(a/'models/block/spirit_garden'/f'{n}.json',{'parent':'minecraft:block/cross','render_type':'minecraft:cutout','textures':{'cross':'eternia:block/spirit_garden/'+n}})
  variants['' if age is None else f'age={age}']={'model':'eternia:block/spirit_garden/'+n}
 save(a/'blockstates'/f'{id}.json',{'variants':variants})
 texname=id+'_2' if id=='golden_sun_bush' else id
 save(a/'models/item'/f'{id}.json',{'parent':'minecraft:item/generated','textures':{'layer0':'eternia:block/spirit_garden/'+texname}})
 save(a/'items'/f'{id}.json',{'model':{'type':'minecraft:model','model':'eternia:item/'+id}})
 save(data/'loot_table/blocks'/f'{id}.json',{'type':'minecraft:block','pools':[{'rolls':1,'entries':[{'type':'minecraft:item','name':'eternia:'+id}],'condition':{'type':'minecraft:survives_explosion'}}]})
# Decorative plants accessible through ordinary leaves and flowers; no magical plant crafting or berry recipe.
for id,ingredients in {'monstera':['minecraft:jungle_leaves','minecraft:fern'],'parlor_palm':['minecraft:jungle_sapling','minecraft:fern'],'trailing_ivy':['minecraft:vine','minecraft:oak_leaves'],'bougainvillea':['minecraft:flowering_azalea_leaves','minecraft:pink_petals'],'olive_shrub':['minecraft:oak_leaves','minecraft:green_dye'],'young_cypress':['minecraft:spruce_sapling','minecraft:spruce_leaves'],'lavender':['minecraft:allium','minecraft:fern'],'white_jasmine':['minecraft:azure_bluet','minecraft:vine'],'hibiscus':['minecraft:poppy','minecraft:jungle_leaves'],'garden_hosta':['minecraft:fern','minecraft:azalea_leaves']}.items():
 save(data/'recipe/spirit_garden'/f'{id}.json',{'type':'minecraft:crafting_shapeless','ingredients':ingredients,'result':{'id':'eternia:'+id,'count':2}})
im=sprite();d=ImageDraw.Draw(im);stem(d,[(18,4),(16,13),(11,19)],'#52663d',2);leaf(d,18,5,27,3,4,'#57984d','#305336','#9fc56c')
for x,y in [(12,12),(20,18),(11,22)]:berry(d,x,y)
p=a/'textures/item/golden_sun_drop.png';p.parent.mkdir(parents=True,exist_ok=True);im.save(p)
save(a/'models/item/golden_sun_drop.json',{'parent':'minecraft:item/generated','textures':{'layer0':'eternia:item/golden_sun_drop'}})
save(a/'items/golden_sun_drop.json',{'model':{'type':'minecraft:model','model':'eternia:item/golden_sun_drop'}})
p=a/'lang/en_us.json';d=json.loads(p.read_text());d.update({'block.eternia.'+k:v for k,v in names.items()});d['item.eternia.golden_sun_drop']='Golden Sun Drop';d['itemGroup.eternia.spirit_garden']='Eternia Botanical Garden';save(p,d)
print(f'{len(names)} plants, 1 berry, {len(names)+3} original sprites; {len(names)-5} decorative recipes')
