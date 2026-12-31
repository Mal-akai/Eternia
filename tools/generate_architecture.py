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
# Royal, noble, market and street pieces for the city's quarters.
def marble():
 im=noise('marble',(232,229,222),4);d=ImageDraw.Draw(im)
 for pts in [[(0,7),(6,10),(11,9),(17,15),(25,14),(31,19)],[(4,31),(9,25),(16,26),(22,21)],[(20,0),(23,4),(31,6)]]:
  d.line(pts,fill=(219,215,207));d.line([(x,y+1) for x,y in pts],fill=(239,237,231))
 d.line([(13,10),(15,13)],fill=(219,194,140))
 for y in (0,31):d.line((0,y,31,y),fill=(223,219,211))
 return im
def gold():
 im=noise('gold',(203,158,66),6);d=ImageDraw.Draw(im)
 for y,c in [(1,(240,206,119)),(2,(222,181,88)),(14,(146,104,40)),(17,(240,206,119)),(30,(138,98,38))]:d.line((0,y,31,y),fill=c)
 return im
def azure_roof():
 im=roof();px=im.load()
 for y in range(32):
  for x in range(32):
   r,g,b=px[x,y];px[x,y]=(int(g*.62),int(g*.95+12),int(min(255,r*.78+22)))
 return im
def striped(a,b):
 im=cloth();d=ImageDraw.Draw(im)
 for x in range(0,32,8):d.rectangle((x,0,x+7,31),fill=a if x%16==0 else b)
 for y in range(0,32,4):d.line((0,y,31,y),fill=tuple((i+j)//2 for i,j in zip(a,b)))
 return im
def hanging(name,base,mark):
 im=noise(name,base,4);d=ImageDraw.Draw(im);hi=tuple(min(255,v+26) for v in base);lo=tuple(max(0,v-30) for v in base)
 for x in (6,14,23):d.line((x,0,x,31),fill=lo)
 for x in (8,17,25):d.line((x,0,x,31),fill=hi)
 for x in (0,1,30,31):d.line((x,0,x,31),fill=(203,158,66))
 if mark=='tower':   # the Tower to Heaven under its star, the city's own sign
  d.rectangle((13,13,18,24),fill=(222,181,88));d.rectangle((11,24,20,26),fill=(240,206,119));d.rectangle((12,11,19,13),fill=(240,206,119))
  for x,y in [(15,4),(16,4),(15,5),(16,5),(14,6),(17,6),(15,7),(16,7),(13,5),(18,5),(15,2),(16,2)]:d.point((x,y),fill=(250,226,150))
 if mark=='wave':
  for y in (8,15,22):d.line([(5,y+2),(9,y-1),(13,y+2),(17,y-1),(21,y+2),(26,y-1)],fill=(226,222,208),width=2)
 return im
def hedge():
 r=random.Random(91);im=noise('hedge',(58,98,46),9);d=ImageDraw.Draw(im)
 for _ in range(90):
  x,y=r.randrange(32),r.randrange(32);c=r.choice([(43,78,37),(78,124,57),(94,142,66),(50,88,41)])
  d.point((x,y),fill=c);d.point(((x+1)%32,y),fill=c)
 return im
def heap(name,colors):
 r=random.Random(name);im=noise(name,tuple(v//2 for v in colors[0]),5);d=ImageDraw.Draw(im)
 for y in range(-2,32,6):
  for x in range(-2,32,6):
   c=r.choice(colors);o=3 if (y//6)%2 else 0
   d.ellipse((x+o,y,x+o+5,y+5),fill=c,outline=tuple(int(v*.62) for v in c));d.point((x+o+2,y+1),fill=tuple(min(255,v+45) for v in c))
 return im
def washing():
 im=Image.new('RGB',(32,32),(226,222,208));d=ImageDraw.Draw(im)
 for i,c in enumerate([(226,222,208),(122,150,168),(184,112,92),(207,175,108)]):
  d.rectangle((i*8,0,i*8+7,31),fill=c);d.line((i*8+5,2,i*8+5,31),fill=tuple(int(v*.88) for v in c));d.line((i*8,0,i*8+7,0),fill=(96,68,44))
 return im
textures.update({'marble':marble(),'gold':gold(),'azure_roof':azure_roof(),'cloth_crimson':striped((150,44,42),(232,219,188)),'cloth_golden':striped((204,150,58),(232,219,188)),'cloth_green':striped((82,120,74),(232,219,188)),
 'banner_royal':hanging('royal',(140,32,40),'tower'),'banner_noble':hanging('noble',(44,70,122),'tower'),'banner_harbor':hanging('harbor',(38,104,110),'wave'),'carpet_royal':hanging('carpet',(146,34,42),''),
 'hedge':hedge(),'apples':heap('apples',[(186,48,38),(206,74,44),(160,38,36)]),'greens':heap('greens',[(104,146,66),(214,128,50),(126,168,80)]),'loaves':heap('loaves',[(196,140,76),(178,118,60),(214,160,92)]),'catch':heap('catch',[(128,150,164),(152,172,180),(104,126,146)]),'washing':washing()})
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
add('royal_marble','Royal Marble',full('marble'),[M+'quartz',M+'calcite',M+'gold_nugget'],count=4)
add('gilded_marble','Gilded Marble Trim',[B(0,0,0,16,5,16,'marble'),B(0,5,0,16,11,16,'gold'),B(0,11,0,16,16,16,'marble')],[E+'royal_marble',M+'gold_ingot'],count=4)
add('azure_roof_tile','Azure Roof Tiles',full('azure_roof'),[E+'terracotta_roof_tile',M+'blue_dye'],count=1)
add('azure_roof_slope','Azure Roof Slope',[B(0,0,0,16,8,16,'azure_roof'),B(0,8,0,16,16,8,'azure_roof')],[E+'azure_roof_tile']*3,count=4,rotate=True)
for who,dye in [('royal','red'),('noble','blue'),('harbor','cyan')]:
 # The cloth hangs flat on the wall behind it; FACING is the side it is seen from.
 add(who+'_banner',who.title()+' Standard',[B(0,14,14,16,16,16,'gold'),B(1,0,14,15,14,15,'banner_'+who)],[M+'white_wool',M+dye+'_dye',M+'gold_nugget'],count=2,wood=True,rotate=True)
add('royal_carpet','Royal Carpet',[B(0,0,0,16,1,16,'carpet_royal')],[M+'red_carpet',M+'gold_nugget'],count=3,wood=True,rotate=True)
add('royal_throne','High Throne',[B(1,0,2,15,7,15,'marble'),B(2,7,2,14,9,12,'carpet_royal'),B(0,7,2,2,12,12,'gold'),B(14,7,2,16,12,12,'gold'),B(1,7,12,15,16,15,'carpet_royal'),B(0,0,15,16,16,16,'gold')],[E+'royal_marble',M+'gold_ingot',M+'red_wool'],rotate=True)
add('trimmed_hedge','Trimmed Hedge',full('hedge'),[M+'oak_leaves',M+'bone_meal'],count=2,wood=True)
add('bronze_railing','Bronze Railing',[B(x,0,7,x+1,14,9,'bronze') for x in (1,5,10,14)]+[B(0,3,7,16,4,9,'bronze'),B(0,12,7,16,13,9,'bronze')],[M+'copper_ingot',M+'iron_bars'],count=4,rotate=True)
add('bronze_lamp_post','Bronze Lamp Post',[B(5,0,5,11,3,11,'bronze'),B(7,3,7,9,16,9,'bronze')],[M+'copper_ingot',M+'stick'],count=2)
add('bronze_pole','Bronze Pole',[B(7,0,7,9,16,9,'bronze')],[M+'copper_ingot',M+'stick',M+'stick'],count=4)
add('bronze_street_lamp','Bronze Street Lamp',[B(7,0,7,9,3,9,'bronze'),B(5,3,5,11,4,11,'bronze'),B(6,4,6,10,10,10,'embers'),B(5,4,5,6,10,6,'bronze'),B(10,4,5,11,10,6,'bronze'),B(5,4,10,6,10,11,'bronze'),B(10,4,10,11,10,11,'bronze'),B(4,10,4,12,11,12,'bronze'),B(6,11,6,10,13,10,'bronze')],[M+'copper_ingot',M+'lantern',M+'stick'],light=15)
for id,name,t,food in [('apple_crate','Crate of Apples','apples','apple'),('garden_crate','Crate of Vegetables','greens','carrot'),('bread_crate','Crate of Loaves','loaves','bread'),('fish_crate','Crate of Fish','catch','cod')]:
 add(id,name,[B(0,0,0,16,2,16,'cedar'),B(0,2,0,16,10,2,'cedar'),B(0,2,14,16,10,16,'cedar'),B(0,2,2,2,10,14,'cedar'),B(14,2,2,16,10,14,'cedar'),B(2,2,2,14,9,14,t),B(4,9,4,12,11,12,t)],[M+'spruce_planks',M+food],wood=True)
for id,name,t,dye in [('crimson_awning','Crimson Striped Awning','cloth_crimson','red'),('golden_awning','Golden Striped Awning','cloth_golden','yellow'),('green_awning','Green Striped Awning','cloth_green','green')]:
 add(id,name,[B(0,12,0,16,15,16,t),B(0,9,0,16,12,1,t),B(0,11,15,16,12,16,'cedar')],[M+'white_wool',M+dye+'_wool',M+'stick'],count=2,wood=True,rotate=True)
add('washing_line','Washing Line',[B(0,14,7,16,15,8,'cedar'),B(1,4,7,6,14,8,'washing'),B(7,2,7,11,14,8,'washing'),B(12,6,7,15,14,8,'washing')],[M+'string',M+'white_wool',M+'stick'],count=2,wood=True,rotate=True)
add('marble_knight_base','Marble Knight (Lower Half)',[B(1,0,1,15,4,15,'marble'),B(4,4,5,7,16,11,'marble'),B(9,4,5,12,16,11,'marble'),B(7,4,2,9,16,4,'gold')],[E+'royal_marble',M+'iron_sword'],rotate=True)
add('marble_knight','Marble Knight (Upper Half)',[B(4,0,5,12,8,11,'marble'),B(1,1,5,4,8,10,'marble'),B(12,1,5,15,8,10,'marble'),B(3,0,2,13,2,5,'marble'),B(7,2,2,9,4,4,'gold'),B(5,9,5,11,15,11,'marble'),B(7,8,6,9,9,10,'marble'),B(7,14,3,9,16,12,'gold')],[E+'royal_marble',M+'iron_helmet'],rotate=True)
add('harbor_barrels','Stacked Cargo',[B(0,0,0,8,9,8,'cedar'),B(8,0,1,15,8,8,'clay'),B(1,0,9,12,7,16,'cedar'),B(3,7,9,11,13,16,'cedar'),B(0,9,1,6,12,7,'cloth')],[M+'barrel',M+'string'],count=2,wood=True,rotate=True)
from veyr_props import add_props
add_props(add, B, noise, M, E, TEX, textures)
import ordel_props
ordel_props.add_props(add, B, noise, M, E, TEX, textures)
import thessa_props
thessa_props.add_props(add, B, noise, M, E, TEX, textures)
import keldran_props
keldran_props.add_props(add, B, noise, M, E, TEX, textures)
import harth_props
harth_props.add_props(add, B, noise, M, E, TEX, textures)
import serevan_props
serevan_props.add_props(add, B, noise, M, E, TEX, textures)
faces=('north','south','east','west','up','down')
def texref(t):return t if ':' in t else 'eternia:block/architecture/'+t
for id,s in specs.items():
 boxes=s['boxes']; names={b[-1] for b in boxes}; textures_map={'t'+str(i):texref(t) for i,t in enumerate(sorted(names))}; lookup={v:k for k,v in textures_map.items()}
 textures_map['particle']=texref(boxes[0][-1])
 if len(boxes)==1 and boxes[0][:6]==(0,0,0,16,16,16):
  model={'parent':'minecraft:block/cube_all','textures':{'all':texref(boxes[0][-1])}}
 else:
  model={'parent':'minecraft:block/block','textures':textures_map,'elements':[{'from':list(b[:3]),'to':list(b[3:6]),'faces':{f:{'texture':'#'+lookup[texref(b[-1])],**({'uv':[0,0,16,16]} if b[-1].startswith(('house_','two_banks','sign_')) and f in ('north','south') else {})} for f in faces}} for b in boxes]}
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
rows=['new Entry("'+id+'", '+str(s['wood']).lower()+', '+str(s['rotate']).lower()+', '+str(s['light'])+', new int[][]{'+','.join('{'+','.join(map(str,b[:6]))+'}' for b in s['boxes'])+'})' for id,s in specs.items()]
parts=[rows[i:i+100] for i in range(0,len(rows),100)]  # Java allows 64 KB of code in one method, so the list comes in parts
out=['package eternia.building;','','import java.util.stream.Stream;','','// Generated by tools/generate_architecture.py.','final class ArchitectureData {','    record Entry(String id, boolean wood, boolean rotate, int light, int[][] boxes) {}','    static final Entry[] ALL = Stream.of('+', '.join(f'part{n}()' for n in range(len(parts)))+').flatMap(Stream::of).toArray(Entry[]::new);']
for n,part in enumerate(parts):out+=['    private static Entry[] part'+str(n)+'() {','        return new Entry[] {']+['            '+r+',' for r in part]+['        };','    }']
out+=['    private ArchitectureData() {}','}']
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
