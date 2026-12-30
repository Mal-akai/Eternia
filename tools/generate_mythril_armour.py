"""Original Mythril armour prototype. Standard Minecraft 64x32 armour UVs at 2x resolution.
No vanilla art inputs: all plates, textile and runic detail are authored here.
"""
from pathlib import Path
import json
from PIL import Image, ImageDraw, ImageFont

ASSET=Path("src/main/resources/assets/eternia")
DARK="#172b42"; NAVY="#304c66"; MID="#638ba7"; BLUE="#8cbfd7"; LIGHT="#bce6ed"; EDGE="#e9f8ec"; GOLD="#ceb380"; GLOW="#9af4ea"
# Each unfolded cuboid face uses the existing armour renderer coordinates.
def boxes(u,v,w,h,d):
    return {"top":(u+d,v,w,d),"bottom":(u+d+w,v,w,d),"left":(u,v+d,d,h),"front":(u+d,v+d,w,h),"right":(u+d+w,v+d,d,h),"back":(u+2*d+w,v+d,w,h)}
PARTS={"head":boxes(0,0,8,8,8),"body":boxes(16,16,8,12,4),"arm":boxes(40,16,4,12,4),"leg":boxes(0,16,4,12,4)}
def face(part,side,w,h,inner=False):
    im=Image.new("RGBA",(w,h));d=ImageDraw.Draw(im)
    def p(points,c):d.polygon(points,fill=c)
    def l(points,c,width=1):d.line(points,fill=c,width=width)
    def r(a,c):d.rectangle(a,fill=c)
    if part=="head":
        r((0,0,w-1,h-1),NAVY)
        if side=="front":
            p([(0,0),(w-1,0),(w-1,6),(12,9),(10,5),(5,5),(3,9),(0,6)],MID)
            p([(0,1),(7,0),(15,1),(13,4),(9,5),(6,5),(2,4)],LIGHT)
            # Open face, tapered cheek guards rather than vanilla straight brow.
            p([(4,7),(11,7),(12,12),(10,15),(5,15),(3,12)],(0,0,0,0))
            l([(0,6),(3,8),(3,12),(5,15)],BLUE,2);l([(15,6),(12,8),(12,12),(10,15)],MID,2)
            p([(7,1),(10,4),(7,7),(5,4)],GOLD);d.point((7,4),fill=GLOW)
        else:
            p([(0,1),(w-1,1),(w-1,h-3),(w//2,h-1),(0,h-3)],MID)
            l([(0,1),(w-1,1)],LIGHT,2);l([(1,5),(w//2,8),(w-2,5)],BLUE,2)
            l([(1,h-3),(w//2,h-1),(w-2,h-3)],DARK,2)
            if side in ("top","back"):l([(w//2,1),(w//2,h-3)],GOLD,2)
    elif part=="body":
        if inner:
            # Rounded belt around waist; leave chest coverage to outer layer.
            r((0,h-6,w-1,h-1),NAVY);l([(0,h-6),(w-1,h-6)],GOLD,2)
            if side=="front":p([(w//2-2,h-5),(w//2+2,h-5),(w//2+3,h-2),(w//2,h-1),(w//2-3,h-2)],GLOW)
        elif side in ("front","back"):
            r((0,0,w-1,h-1),DARK)
            # Separate breastplate with V-shaped neck, winged shoulder yoke, segmented abdominal lames.
            p([(0,0),(4,0),(w//2,6),(w-5,0),(w-1,0),(w-1,11),(w-3,15),(w//2,18),(2,15),(0,11)],MID)
            p([(1,1),(4,1),(w//2,7),(w-5,1),(w-2,1),(w-2,5),(w//2,11),(1,5)],LIGHT)
            l([(1,7),(w//2,13),(w-2,7)],BLUE,2)
            for y in (15,19,23):l([(1,y-2),(w//2,y),(w-2,y-2)],BLUE,2);l([(1,y),(w//2,y+2),(w-2,y)],NAVY,1)
            if side=="front":
                p([(w//2,8),(w//2+4,12),(w//2,17),(w//2-4,12)],GOLD)
                p([(w//2,10),(w//2+2,12),(w//2,15),(w//2-2,12)],GLOW)
            else:l([(w//2,4),(w//2,17)],GOLD,2)
        else:
            r((0,0,w-1,h-1),NAVY)
            p([(0,0),(w-1,0),(w-1,min(h-1,10)),(w//2,min(h-1,15)),(0,min(h-1,10))],MID)
            l([(0,min(h-1,3)),(w-1,min(h-1,3))],LIGHT,2)
            for y in (15,19,23):
                if y<h:l([(0,y),(w-1,y)],BLUE,1)
    elif part=="arm" and not inner:
        if side in ("top","bottom"):
            r((0,0,w-1,h-1),MID);l([(0,0),(w-1,0)],LIGHT,2)
        else:
            r((0,0,w-1,h-1),DARK)
            p([(0,0),(w-1,0),(w-1,5),(w//2,11),(0,5)],MID)
            l([(0,1),(w-1,1),(w-1,4),(w//2,9),(0,4)],LIGHT,2)
            l([(0,6),(w//2,12),(w-1,6)],GOLD,1)
            r((1,14,w-2,20),MID);l([(1,14),(w-2,14)],BLUE,2);l([(1,20),(w-2,20)],LIGHT,2)
            r((1,21,w-2,23),NAVY)
    elif part=="leg":
        if inner:
            if side in ("top","bottom"):
                r((0,0,w-1,h-1),NAVY)
            else:
                r((0,0,w-1,h-3),NAVY)
                p([(0,0),(w-1,0),(w-1,7),(w//2,11),(0,7)],MID)
                l([(0,1),(w-1,1)],LIGHT,2);l([(0,7),(w//2,11),(w-1,7)],BLUE,1)
                p([(w//2,10),(w-1,14),(w//2,18),(0,14)],GOLD)
                p([(w//2,12),(w-2,14),(w//2,16),(1,14)],MID)
                l([(0,19),(w-1,19)],BLUE,2)
        elif side=="bottom":r((0,0,w-1,h-1),DARK)
        elif side!="top":
            p([(0,14),(w//2,12),(w-1,14),(w-1,h-1),(0,h-1)],MID)
            l([(0,14),(w//2,12),(w-1,14)],LIGHT,2);l([(0,19),(w-1,19)],GOLD,2)
            r((0,h-3,w-1,h-1),DARK);l([(0,h-4),(w-1,h-4)],BLUE,1)
    return im

def save(im,path):path.parent.mkdir(parents=True,exist_ok=True);im.save(path,optimize=True)
def dump(path,obj):path.parent.mkdir(parents=True,exist_ok=True);path.write_text(json.dumps(obj,indent=2)+"\n")
def armour(inner):
    im=Image.new("RGBA",(128,64))
    for part,faces in PARTS.items():
        for side,(x,y,w,h) in faces.items():
            tile=face(part,side,w*2,h*2,inner)
            im.alpha_composite(tile,(x*2,y*2))
    return im
outer=armour(False);inner=armour(True)
for typ,img in [("humanoid",outer),("humanoid_leggings",inner),("humanoid_baby",outer)]:
    save(img,ASSET/"textures/entity/equipment"/typ/"forged_mythril.png")
dump(ASSET/"equipment/forged_mythril.json",{"layers":{x:[{"texture":"eternia:forged_mythril"}] for x in ["humanoid","humanoid_leggings","humanoid_baby"]}})
# Own inventory silhouettes, shaped to match the actual armour panels.
def icon(slot):
    im=Image.new("RGBA",(32,32));d=ImageDraw.Draw(im)
    def p(a,c):d.polygon(a,fill=c)
    def l(a,c,width=1):d.line(a,fill=c,width=width)
    if slot=="helmet":
        p([(4,8),(10,3),(16,1),(23,4),(28,9),(28,24),(23,29),(19,24),(20,18),(12,18),(13,24),(9,29),(4,24)],DARK)
        p([(5,9),(11,4),(16,3),(22,5),(26,9),(26,21),(23,26),(21,23),(23,16),(9,16),(11,23),(9,26),(6,21)],MID)
        p([(7,10),(11,5),(15,4),(22,6),(25,10),(21,13),(16,12),(11,13)],LIGHT)
        p([(16,5),(20,10),(16,15),(12,10)],GOLD);p([(16,7),(18,10),(16,12),(14,10)],GLOW)
        l([(6,17),(9,20),(9,26)],BLUE,2);l([(26,17),(23,20),(23,26)],BLUE,2)
    elif slot=="chestplate":
        p([(1,4),(8,1),(13,5),(16,7),(19,5),(24,1),(30,5),(30,14),(24,15),(24,27),(16,31),(7,27),(7,15),(1,14)],DARK)
        p([(2,5),(8,3),(13,7),(16,9),(19,7),(24,3),(29,5),(28,12),(22,13),(22,26),(16,29),(9,26),(9,13),(3,12)],MID)
        p([(3,5),(8,4),(16,12),(24,4),(28,5),(26,10),(16,17),(5,10)],LIGHT)
        for y in (19,23,27):l([(9,y-3),(16,y),(22,y-3)],BLUE,2)
        p([(16,11),(21,16),(16,21),(11,16)],GOLD);p([(16,13),(19,16),(16,19),(13,16)],GLOW)
    elif slot=="leggings":
        p([(5,2),(26,2),(28,28),(21,30),(17,28),(16,15),(14,28),(7,30),(3,28)],DARK)
        p([(7,4),(24,4),(26,27),(21,28),(18,26),(17,12),(15,12),(13,26),(8,28),(5,27)],MID)
        l([(7,5),(24,5)],GOLD,3);p([(16,3),(19,6),(16,9),(13,6)],GLOW)
        for x in (10,22):
            p([(x,11),(x+4,15),(x,20),(x-4,15)],LIGHT);p([(x,14),(x+2,16),(x,18),(x-2,16)],MID);l([(x-3,23),(x+2,23)],BLUE,2)
    else:
        for x in (2,17):
            p([(x+2,3),(x+10,3),(x+12,19),(x+13,25),(x+1,29),(x,26),(x+1,17)],DARK)
            p([(x+3,5),(x+9,5),(x+10,19),(x+11,24),(x+2,26),(x+2,19)],MID)
            l([(x+2,8),(x+9,8)],LIGHT,3);l([(x+2,18),(x+10,18)],GOLD,2);l([(x+2,24),(x+10,23)],BLUE,2)
    return im
slots=("helmet","chestplate","leggings","boots");icons=[icon(slot) for slot in slots]
for slot,img in zip(slots,icons):
    name="mythril_"+slot
    save(img,ASSET/"textures/item/forging"/(name+".png"))
    dump(ASSET/"models/item/forging"/(name+".json"),{"parent":"minecraft:item/generated","textures":{"layer0":"eternia:item/forging/"+name}})
    dump(ASSET/"items"/(name+".json"),{"model":{"type":"minecraft:model","model":"eternia:item/forging/"+name}})
# Exact UV front/back inspection, not a simulated in-game screenshot.
preview=Image.new("RGB",(790,490),"#182333");d=ImageDraw.Draw(preview);font=ImageFont.load_default()
d.text((32,22),"MYTHRIL / FORGED ARMOUR PROTOTYPE",fill="#e9f8ec",font=font)
d.text((32,45),"Azure silver plate, gold inlay, open visor and diamond rune",fill="#a9c5d7",font=font)
def uv(part,side):
    x,y,w,h=PARTS[part][side];b=inner.crop((x*2,y*2,(x+w)*2,(y+h)*2));b.alpha_composite(outer.crop((x*2,y*2,(x+w)*2,(y+h)*2)));return b
for n,side in enumerate(("front","back")):
    x=105+n*200;y=100;d.text((x+25,75),side.upper(),fill="#a9c5d7",font=font)
    # 32px high standard humanoid; show armour over muted dummy.
    dummy=Image.new("RGBA",(32,64));dd=ImageDraw.Draw(dummy);dd.rectangle((8,0,23,15),fill="#796f67");dd.rectangle((8,16,23,39),fill="#38485a");dd.rectangle((0,16,7,39),fill="#38485a");dd.rectangle((24,16,31,39),fill="#38485a");dd.rectangle((8,40,23,63),fill="#38485a")
    for part,at in [("head",(8,0)),("body",(8,16)),("arm",(0,16)),("arm",(24,16)),("leg",(8,40)),("leg",(16,40))]:dummy.alpha_composite(uv(part,side),at)
    dummy=dummy.resize((144,288),Image.Resampling.NEAREST);preview.paste(dummy,(x,y),dummy)
for i,(name,img) in enumerate(zip(slots,icons)):
    x=540+(i%2)*106;y=105+(i//2)*125;d.rounded_rectangle((x,y,x+88,y+88),radius=5,fill="#26394d",outline="#557487")
    big=img.resize((64,64),Image.Resampling.NEAREST);preview.paste(big,(x+12,y+12),big);d.text((x+6,y+93),name.upper(),fill="#e9f8ec",font=font)
d.text((32,445),"Flat UV review, not an in-game render. All four icons and worn surfaces are original.",fill="#a9c5d7",font=font)
save(preview,Path("docs/art/mythril_armour_preview.png"))
assert outer.size==inner.size==(128,64) and all(i.size==(32,32) for i in icons)
