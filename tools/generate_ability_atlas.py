from PIL import Image,ImageDraw,ImageFont
from pathlib import Path
import json, math
root=Path("src/main/resources/assets/eternia/textures/gui")
root.mkdir(parents=True,exist_ok=True)
entries=json.loads("[[\"dash\",\"arrow\",\"amber\"],[\"ground_slam\",\"crack\",\"amber\"],[\"iron_skin\",\"shield\",\"earth\"],[\"ember_dart\",\"flame\",\"fire\"],[\"frost_guard\",\"shield\",\"ice\"],[\"tao_pulse\",\"rings\",\"tao\"],[\"second_wind\",\"hearts\",\"tao\"],[\"technique_driving_blow\",\"fist\",\"amber\"],[\"technique_shoulder_drive\",\"shoulder\",\"amber\"],[\"technique_sweeping_step\",\"crescent\",\"amber\"],[\"technique_falling_form\",\"down\",\"amber\"],[\"technique_measured_feint\",\"eye\",\"amber\"],[\"spell_flowbind\",\"wave\",\"water\"],[\"spell_shard_rise\",\"crystal\",\"earth\"],[\"spell_wind_shear\",\"wind\",\"wind\"],[\"spell_rime_pin\",\"snow\",\"ice\"],[\"spell_arc_needle\",\"bolt\",\"electric\"],[\"spell_bitter_dart\",\"thorn\",\"jade\"],[\"spell_shadow_press\",\"moon\",\"dark\"],[\"spell_dawn_mend\",\"cross\",\"light\"],[\"technique_backstep\",\"back\",\"amber\"],[\"technique_edge_alignment\",\"blade\",\"amber\"],[\"technique_low_sweep\",\"crescent\",\"amber\"],[\"spell_current_step\",\"wave\",\"water\"],[\"spell_stone_brace\",\"stone\",\"earth\"],[\"spell_soft_landing\",\"feather\",\"wind\"],[\"spell_antidote_veil\",\"vial\",\"jade\"],[\"spell_quench\",\"droplet\",\"water\"],[\"spell_lumen_mark\",\"star\",\"light\"],[\"PUSH\",\"arrow\",\"gold\"],[\"PULL\",\"pull\",\"gold\"],[\"LIFT\",\"up\",\"gold\"],[\"SEVER\",\"blade\",\"gold\"],[\"HASTEN\",\"double\",\"gold\"],[\"GATHER\",\"cluster\",\"gold\"],[\"BIND\",\"chain\",\"gold\"],[\"GUARD\",\"shield\",\"gold\"],[\"GROW\",\"sprout\",\"gold\"],[\"ENDURE\",\"stone\",\"gold\"],[\"MEND\",\"cross\",\"gold\"],[\"PURIFY\",\"droplet\",\"gold\"],[\"KINDLE\",\"flame\",\"gold\"],[\"FREEZE\",\"snow\",\"gold\"],[\"SLOW\",\"hourglass\",\"gold\"],[\"REFLECT\",\"mirror\",\"gold\"],[\"REVEAL\",\"eye\",\"gold\"],[\"HIDE\",\"moon\",\"gold\"],[\"RESONATE\",\"rings\",\"gold\"],[\"WEAKEN\",\"crack\",\"gold\"],[\"GUIDE\",\"star\",\"gold\"],[\"RELEASE\",\"open\",\"gold\"],[\"SEAL\",\"lock\",\"gold\"],[\"SENSE\",\"radar\",\"gold\"],[\"ECHO\",\"echo\",\"gold\"],[\"HEAT\",\"sun\",\"gold\"],[\"COOL\",\"feather\",\"gold\"],[\"SHAPE\",\"cube\",\"gold\"],[\"SHRINK\",\"inward\",\"gold\"],[\"ABSORB\",\"inward\",\"tao\"],[\"EMIT\",\"outward\",\"gold\"],[\"DISPERSE\",\"scatter\",\"gold\"],[\"CORRODE\",\"vial\",\"gold\"],[\"SPLIT\",\"split\",\"gold\"],[\"MARK\",\"target\",\"gold\"],[\"DISRUPT\",\"bolt\",\"gold\"],[\"SILENCE\",\"mute\",\"gold\"],[\"WARD\",\"shield\",\"light\"],[\"TEMPER\",\"anvil\",\"gold\"],[\"FORTIFY\",\"wall\",\"gold\"],[\"RESTORE\",\"hearts\",\"gold\"]]")
colors={
"amber":("#704221","#ba7b42","#ecc176","#ffebae"),"earth":("#4a3d3b","#82726b","#bc9d7b","#f3d9b1"),
"fire":("#74282a","#cb4a24","#ff9f38","#ffe7a5"),"water":("#174563","#287dae","#58c7ed","#c5f8ff"),
"ice":("#283f70","#557fbf","#9cdbfa","#effaff"),"tao":("#1d5859","#3ca4a3","#7de8d6","#d3fff2"),
"wind":("#3a5659","#81acae","#bbe2de","#f4fffa"),"electric":("#45377c","#9271d4","#d7c8ff","#fff2b4"),
"jade":("#28532e","#53a956","#96dc77","#edffbc"),"dark":("#332649","#704e9d","#b18bdc","#ead6ff"),
"light":("#7f5e26","#c8a44c","#fae095","#fff9dc"),"gold":("#6c4828","#aa773f","#e9b969","#fff0bd")}
outline="#121624"
def icon(shape,pal):
 im=Image.new("RGBA",(16,16)); d=ImageDraw.Draw(im)
 shade,mid,base,hi=colors[pal]
 def poly(points):
  d.polygon(points,fill=base,outline=outline)
 def rect(box):
  d.rectangle(box,fill=base,outline=outline)
 def line(points,w=1,fill=base):
  d.line(points,fill=outline,width=w+2,joint="curve");d.line(points,fill=fill,width=w,joint="curve")
 def dot(x,y,c=hi): d.point((x,y),fill=c)
 def ring(box):
  d.ellipse(box,outline=outline,width=3);d.ellipse((box[0]+1,box[1]+1,box[2]-1,box[3]-1),outline=base,width=1)
 if shape in ["arrow","back","up","down","pull","double"]:
  pts=[(1,5),(8,5),(8,2),(14,7),(8,13),(8,9),(1,9)]
  if shape=="double": pts=[(1,3),(7,7),(1,11),(5,11),(10,7),(5,3)]
  poly(pts);d.line([(2,6),(8,6),(9,4),(12,7)],fill=hi,width=1)
  if shape=="double": poly([(8,3),(14,7),(8,11),(8,9),(11,7),(8,5)])
  if shape in ("back","pull"): im=im.transpose(Image.Transpose.FLIP_LEFT_RIGHT)
  elif shape=="up": im=im.rotate(90)
  elif shape=="down": im=im.rotate(-90)
 elif shape in ["shield","stone","wall"]:
  poly([(2,3),(7,1),(13,3),(13,8),(11,12),(7,14),(3,11),(2,8)])
  d.polygon([(4,4),(7,3),(7,12),(4,9)],fill=mid);d.line([(8,3),(11,4),(11,8),(8,12)],fill=hi)
  if shape=="stone": d.line([(8,4),(6,7),(9,8),(7,11)],fill=shade,width=1)
  if shape=="wall":
   for y in [5,8,11]:d.line([(4,y),(11,y)],fill=shade)
 elif shape=="blade":
  poly([(3,10),(10,2),(14,1),(13,5),(6,12)])
  d.line([(5,10),(12,3)],fill=hi,width=1);line([(2,8),(7,13)],1,mid);line([(4,11),(1,14)],2,shade);dot(1,14)
 elif shape=="flame":
  poly([(3,13),(1,8),(5,10),(4,6),(9,1),(8,6),(11,5),(14,10),(11,14),(6,14)])
  d.polygon([(5,12),(6,9),(8,7),(9,10),(11,12),(9,14),(6,14)],fill=mid);d.polygon([(6,12),(8,10),(9,13),(8,14)],fill=hi)
 elif shape in ["snow","star","sun"]:
  if shape=="snow":
   for a in range(0,360,60):
    x=round(7.5+6*math.cos(math.radians(a)));y=round(7.5+6*math.sin(math.radians(a)))
    line([(7,7),(x,y)],1,base)
   for a in range(0,360,60):
    x=round(7.5+4*math.cos(math.radians(a)));y=round(7.5+4*math.sin(math.radians(a)))
    dot(x,y)
   rect((6,6,9,9));dot(7,7)
  else:
   poly([(7,1),(9,5),(14,7),(9,9),(7,14),(5,9),(1,7),(5,5)])
   d.polygon([(7,3),(8,6),(12,7),(8,8),(7,12),(6,8),(3,7),(6,6)],fill=hi)
   if shape=="sun":
    for p in [(2,2),(12,2),(2,12),(12,12)]:d.point(p,fill=base)
 elif shape in ["rings","radar","echo","target"]:
  ring((1,1,14,14));ring((4,4,11,11));rect((6,6,9,9));dot(7,7)
  if shape=="radar":line([(7,7),(12,3)],1,hi)
  elif shape=="echo":d.line([(2,7),(13,7)],fill=hi)
  elif shape=="target":d.line([(7,1),(7,4)],fill=hi);d.line([(7,11),(7,14)],fill=hi)
 elif shape in ["cross","hearts"]:
  if shape=="cross":
   poly([(5,1),(10,1),(10,5),(14,5),(14,10),(10,10),(10,14),(5,14),(5,10),(1,10),(1,5),(5,5)])
   d.line([(6,2),(9,2),(9,6),(13,6)],fill=hi);d.line([(2,9),(6,9),(6,13)],fill=mid)
  else:
   poly([(1,5),(4,2),(7,4),(10,2),(14,5),(14,8),(7,14),(1,8)])
   d.line([(2,5),(4,3),(6,5)],fill=hi);d.polygon([(3,8),(7,12),(11,8),(7,10)],fill=mid)
 elif shape in ["wave","wind","feather"]:
  if shape=="wave":
   poly([(1,10),(3,6),(6,4),(9,5),(11,8),(14,7),(13,12),(8,13),(5,10)])
   d.line([(3,8),(6,5),(9,6),(11,9),(13,8)],fill=hi,width=1);d.line([(3,10),(8,12),(12,11)],fill=mid)
  elif shape=="wind":
   for pts in [[(1,5),(10,5),(12,3),(11,1)],[(1,8),(13,8),(14,10),(12,12)],[(3,11),(8,11)]]:line(pts,1,base)
   dot(9,5);dot(5,8)
  else:
   poly([(2,12),(5,5),(12,1),(14,2),(13,8),(7,12)])
   line([(1,14),(10,5)],1,shade);d.line([(6,8),(6,5),(9,4)],fill=hi);d.line([(8,8),(11,7)],fill=mid)
 elif shape in ["crystal","cube"]:
  poly([(7,1),(13,5),(13,11),(7,14),(2,11),(2,5)])
  d.polygon([(7,2),(12,5),(7,8),(3,5)],fill=hi)
  d.polygon([(3,6),(7,9),(7,13),(3,10)],fill=mid)
  d.polygon([(8,9),(12,6),(12,10),(8,13)],fill=base)
  if shape=="crystal":d.line([(7,2),(7,8),(7,13)],fill=shade)
 elif shape=="bolt":
  poly([(9,1),(2,9),(7,9),(5,14),(14,5),(9,5)])
  d.line([(8,3),(5,8),(8,8),(7,11)],fill=hi)
 elif shape in ["vial","droplet"]:
  if shape=="vial":
   rect((5,1,10,3));poly([(5,3),(10,3),(10,6),(13,9),(12,14),(3,14),(2,9),(5,6)])
   d.rectangle((4,9,11,12),fill=mid);d.line([(4,8),(4,11)],fill=hi);dot(8,11)
  else:
   poly([(7,1),(2,8),(2,11),(5,14),(10,14),(13,11),(13,8)])
   d.line([(6,4),(4,8),(4,10)],fill=hi);d.polygon([(7,13),(11,11),(12,8),(12,11),(10,13)],fill=mid)
 elif shape=="moon":
  poly([(10,1),(6,4),(6,8),(9,11),(14,10),(12,13),(7,14),(3,12),(1,8),(2,4),(5,2)])
  d.line([(5,3),(3,5),(3,8),(5,11),(8,12)],fill=hi);dot(12,4)
 elif shape in ["crescent","split","crack"]:
  if shape=="crescent":
   poly([(1,11),(4,11),(8,8),(10,5),(11,1),(14,3),(13,7),(9,12),(4,14)])
   d.line([(3,12),(7,11),(11,7),(12,4)],fill=hi)
  elif shape=="split":
   poly([(1,4),(6,1),(6,6),(5,10),(1,13)]);poly([(9,1),(14,4),(14,13),(10,10),(9,6)])
   d.line([(2,5),(5,3)],fill=hi);d.line([(10,3),(13,5)],fill=hi)
  else:
   poly([(1,5),(7,2),(14,5),(14,11),(8,14),(1,11)]);d.line([(7,3),(5,6),(8,8),(6,10),(8,13)],fill=shade,width=2);d.line([(2,5),(6,3)],fill=hi)
 elif shape in ["fist","shoulder"]:
  poly([(2,8),(2,4),(4,2),(6,3),(8,2),(10,3),(12,3),(14,6),(12,11),(9,14),(4,13)])
  d.rectangle((5,8,11,11),fill=mid);d.line([(3,4),(4,3),(6,4)],fill=hi);d.line([(7,3),(8,4),(11,4)],fill=hi)
  if shape=="shoulder":d.line([(3,10),(5,12),(9,12)],fill=hi)
 elif shape=="eye":
  poly([(1,7),(4,4),(7,3),(11,4),(14,7),(11,11),(7,12),(4,11)])
  d.ellipse((5,5,10,10),fill=outline);d.ellipse((6,6,9,9),fill=mid);dot(7,7)
 elif shape in ["cluster","scatter"]:
  for x,y in [(3,4),(10,3),(7,7),(3,11),(11,11)]:
   poly([(x,y-2),(x+2,y),(x,y+2),(x-2,y)]);dot(x,y-1)
  if shape=="cluster":rect((6,6,9,9))
 elif shape in ["chain","open","lock"]:
  if shape=="lock":
   ring((4,1,11,9));rect((2,6,13,14));d.rectangle((6,8,8,11),fill=shade);dot(3,7)
  else:
   ring((1,2,9,10));ring((6,6,14,14));line([(5,9),(10,5)],1,hi)
   if shape=="open":d.line([(11,2),(14,5)],fill=outline,width=2)
 elif shape in ["sprout","thorn"]:
  line([(7,14),(7,7),(9,4)],2,mid);poly([(7,9),(2,8),(1,3),(5,4),(8,7)]);poly([(8,7),(9,2),(14,1),(13,6)])
  d.line([(3,5),(6,7)],fill=hi);d.line([(10,4),(13,2)],fill=hi)
  if shape=="thorn":line([(7,11),(11,9)],1,hi)
 elif shape=="hourglass":
  rect((3,1,12,3));rect((3,12,12,14));poly([(4,3),(5,6),(7,8),(5,10),(4,12),(11,12),(10,10),(8,8),(10,6),(11,3)])
  d.line([(5,4),(10,4)],fill=hi);d.polygon([(7,9),(5,11),(10,11)],fill=mid)
 elif shape=="mirror":
  poly([(2,4),(5,1),(10,1),(13,4),(13,11),(10,14),(5,14),(2,11)]);d.rectangle((4,4,11,11),fill=mid);d.line([(5,10),(10,5)],fill=hi,width=2)
 elif shape in ["inward","outward"]:
  poly([(7,5),(10,7),(7,10),(5,7)])
  for a in range(0,360,90):
   u=math.cos(math.radians(a));v=math.sin(math.radians(a)); x=round(7.5+6*u);y=round(7.5+6*v); xx=round(7.5+3*u);yy=round(7.5+3*v)
   line([(x,y),(xx,yy)],1,base)
   if shape=="outward":dot(x,y)
   else:dot(xx,yy)
 elif shape=="mute":
  line([(3,5),(8,5),(11,2),(11,13),(8,10),(3,10)],1,base);line([(1,14),(14,1)],2,hi)
 elif shape=="anvil":
  poly([(1,3),(14,3),(13,6),(10,7),(9,10),(12,12),(12,14),(3,14),(3,12),(6,10),(5,7),(2,6)])
  d.line([(2,4),(12,4)],fill=hi);d.line([(4,12),(10,12)],fill=mid)
 else: poly([(7,1),(14,7),(7,14),(1,7)]);dot(7,7)
 return im
cols=8; rows=(len(entries)+cols-1)//cols
atlas=Image.new("RGBA",(cols*16,rows*16))
for i,(key,shape,pal) in enumerate(entries):
 atlas.alpha_composite(icon(shape,pal),(i%cols*16,i//cols*16))
atlas.save(root/"ability_atlas.png",optimize=True)
preview=Image.new("RGB",(cols*64,rows*64),"#202632")
d=ImageDraw.Draw(preview)
for i,(key,shape,pal) in enumerate(entries):
 x=i%cols*64;y=i//cols*64
 d.rectangle((x+3,y+3,x+60,y+60),fill="#121b26",outline="#856c49")
 tile=atlas.crop((i%cols*16,i//cols*16,i%cols*16+16,i//cols*16+16)).resize((48,48),Image.Resampling.NEAREST)
 preview.paste(tile,(x+8,y+8),tile)
Path(".validation").mkdir(exist_ok=True)
preview.save(Path(".validation/ability_atlas_preview.png"))
print(f"{len(entries)} icons, {atlas.size}, {len(set(entries[i][0] for i in range(len(entries))))} unique IDs")
