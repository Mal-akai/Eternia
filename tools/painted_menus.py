"""Paint the enchanting table and Codex with the actual forge relief, lighting and material tools.
Run from repository root: python3 tools/painted_menus.py
"""
from pathlib import Path
import numpy as np
from PIL import Image, ImageDraw, ImageFont
from forge_screens import Relief, noise, grain, iron, planks, rgb, MOON, FIRE

OUT=Path("src/main/resources/assets/eternia/textures/gui/painted")
OUT.mkdir(parents=True,exist_ok=True)
def image(r,lamps,ambient=(.32,.28,.39)):
    c=r.light(lamps,ambient,tones=17,dark=.85)
    return Image.fromarray((np.clip(c,0,1)*255).round().astype("uint8"),"RGB")
def save(name,r,lamps,ambient=(.32,.28,.39)):
    im=image(r,lamps,ambient);im.save(OUT/(name+".png"),optimize=True);return im
def brass(r,mask,seed,z=3):iron(r,mask,seed,0xa68958,z,2,.85)
def leather(r,mask,seed,col=0x3e3029,z=1):
    r.put(mask,col,z,2,.55*noise(r.w,r.h,4,4,seed)+.45*noise(r.w,r.h,1.5,1.5,seed+1),.8,tint=.3)
def border(r,seed,kind):
    w,h=r.w,r.h
    # Small corner plates, flat in the readable region.
    if kind=="codex":leather(r,r.box(0,0,w,h),seed,0x4b392e)
    else:planks(r,0,0,w,h,seed,0x644a36,28,z=3,nails=False)
    brass(r,r.box(3,3,w-6,h-6),seed+1,2)
    leather(r,r.box(6,6,w-12,h-12),seed+2,0x261f25 if kind=="codex" else 0x202c36,-1)
    for x in (3,w-4):
        for y in (3,h-4):r.rivet(x,y,1.8,0xd4b27a)
    for flipx in (False,True):
        for flipy in (False,True):
            px=lambda x:w-1-x if flipx else x
            py=lambda y:h-1-y if flipy else y
            brass(r,r.poly(*[(px(x),py(y)) for x,y in [(0,0),(19,0),(15,4),(7,4),(4,7),(4,15),(0,19)]]),seed+5+int(flipx)*2+int(flipy),3)
            r.rivet(px(4),py(4),2.1,0xd1b380)
# Fixed enchanting surface: walnut surround, dark cloth on the left, recessed slate to trace.
r=Relief(304,220);border(r,120,"enchant")
leather(r,r.box(7,14,155,199),122,0x293641,0)
leather(r,r.box(166,6,132,208),125,0x293341,0)
brass(r,r.box(162,7,3,205),130,2)
# Quiet engraved strips, never cross any click/typing locations.
for y in (36,130):brass(r,r.box(8,y,150,1),131+y,1)
for y in (135,):brass(r,r.box(170,y,129,1),132+y,1)
enchant=save("enchanting",r,[(35,-40,110,(1,.84,.64),1.7,220),(288,70,80,MOON,1.4,150)],(.35,.35,.43))
# An obsidian/silver relief board behind a live pattern, flat enough for a 1.6px line.
r=Relief(129,129);leather(r,r.box(0,0,129,129),210,0x253e4b)
brass(r,r.box(0,0,129,129),211,2);r.put(r.box(3,3,123,123),0x1a303c,-2,3,noise(129,129,5,5,212),.6,tint=.16)
outer=r.disc(64,64,61)&~r.disc(64,64,59);iron(r,outer,213,0x5c818c,1.5,1,.5)
inner=r.disc(64,64,54)&~r.disc(64,64,53);iron(r,inner,214,0x456271,.5,1,.3)
for x,y in [(64,5),(64,123),(5,64),(123,64)]:
    r.put(r.poly((x-2,y),(x,y-2),(x+2,y),(x,y+2)),0x998360,1,1,shine=.8)
trace=save("trace",r,[(22,-30,80,(.70,.91,1),1.2,150),(120,128,60,(.38,.79,.9),.8,120)],(.35,.4,.44))
# Nine-slice leather Codex cover and dark panel sockets. Center texture remains restrained.
r=Relief(96,96);border(r,310,"codex")
# Corner embossing fits the 20px source corner.
for x,y in [(8,8),(87,8),(8,87),(87,87)]:
    brass(r,r.poly((x-3,y),(x,y-3),(x+3,y),(x,y+3)),321,1.3)
codex=save("codex_frame",r,[(4,-30,80,(1,.78,.48),1.6,140),(92,86,60,MOON,.6,130)])
r=Relief(32,32);iron(r,r.box(0,0,32,32),400,0x7e715e,2,2)
r.put(r.box(2,2,28,28),0x1b2933,-3,2,noise(32,32,3,3,401),.6,tint=.15)
panel=save("socket",r,[(6,-15,40,(.83,.93,1),1.7,80)],(.32,.34,.40))
# Codex side tabs: pressed, normal, hover, three frames in one strip.
tabs=[]
for i in range(3):
    r=Relief(96,26);leather(r,r.box(0,0,96,26),500+i,0x30241d if i==0 else 0x563f2b if i==1 else 0x725034)
    iron(r,r.box(0,0,96,26),510+i,0x796047 if i else 0x58483a,2,2,.5)
    leather(r,r.box(2,2,92,22),520+i,0x342823 if i==0 else 0x553b29 if i==1 else 0x644a2a,-1)
    if i==2:brass(r,r.box(2,2,2,22),530,2)
    tabs.append(image(r,[(18,-20,45,(1,.83,.56),1.8,120)],(.30,.30,.40)))
tab=Image.new("RGB",(96,78))
for i,t in enumerate(tabs):tab.paste(t,(0,26*i))
tab.save(OUT/"codex_tabs.png",optimize=True)

# Preview sheet shows actual textures with representative layout labels. Not a Minecraft client capture.
def nine(img,w,h,edge):
    out=Image.new("RGB",(w,h));sw,sh=img.size
    xs=[0,edge,sw-edge,sw];ys=[0,edge,sh-edge,sh];dx=[0,edge,w-edge,w];dy=[0,edge,h-edge,h]
    for iy in range(3):
        for ix in range(3):
            crop=img.crop((xs[ix],ys[iy],xs[ix+1],ys[iy+1])).resize((dx[ix+1]-dx[ix],dy[iy+1]-dy[iy]),Image.Resampling.NEAREST);out.paste(crop,(dx[ix],dy[iy]))
    return out
e=enchant.copy();ed=ImageDraw.Draw(e)
e.paste(nine(panel,152,86,3),(7,39));e.paste(trace,(170,6))
ed.text((8,5),"Enchanting",fill="#f0c786");ed.text((52,18),"Mystic ink",fill="#e8e3d7")
for y,txt in [(45,"Sharpness"),(57,"Protection"),(69,"Unbreaking"),(81,"Mending")]:ed.text((12,y),txt,fill="#dfddce")
for x,y in [(8,18),(30,18)]+[(8+x*18,140+y*18) for x in range(9) for y in range(3)]+[(8+x*18,198) for x in range(9)]:e.paste(nine(panel,18,18,3),(x-1,y-1))
ed.line([(204,40),(257,42),(258,95),(210,100),(204,40)],fill="#96dce9",width=2);ed.ellipse((201,37,207,43),outline="#f0bf72");ed.text((176,143),"Trace the pattern",fill="#f0c786");ed.text((176,157),"Hold left click",fill="#e8e3d7")
c=nine(codex,420,242,20);cd=ImageDraw.Draw(c);cd.text((12,10),"E T E R N I A   ·   C O D E X",fill="#eac27c")
for i,name in enumerate(["Character","Racial","Skills","Spells","Soul Tree","Soul","Science","Bestiary","Guide","World"]):
    c.paste(tabs[2 if i==4 else 0].resize((96,16),Image.Resampling.NEAREST),(10,34+i*18));cd.text((17,36+i*18),name,fill="#eac27c" if i==4 else "#eee6cd")
cd.line((111,32,111,224),fill="#a68958");cd.text((130,38),"Soul Tree",fill="#eac27c");cd.text((130,56),"Existing panels render in this area.",fill="#eee6cd")
sheet=Image.new("RGB",(800,294),"#101721");sd=ImageDraw.Draw(sheet);sd.text((12,12),"ENCHANTING / PAINTED SLATE",fill="#eee6cd");sd.text((350,12),"CODEX / GILDED LEATHER",fill="#eee6cd");sheet.paste(e,(12,38));sheet.paste(c,(350,38));sheet.save("docs/art/painted_menus_preview.png",optimize=True)
print("Painted enchanting and codex assets:",OUT)
