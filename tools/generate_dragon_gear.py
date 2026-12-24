"""Original Eternia dragon gear, pixel atlases and interim equipment-layer art.
Usage: python tools/generate_dragon_gear.py <captured-gui-models.json> [resources]
The manifest is the unmodified upstream item-model payload: GUI models remain unchanged.
"""
from pathlib import Path
from PIL import Image, ImageDraw
import json, random, sys, math
ROOT=Path(sys.argv[2] if len(sys.argv)>2 else "src/main/resources")/"assets/eternia_dragonkind"
MANIFEST=json.loads(Path(sys.argv[1]).read_text())
NS="eternia_dragonkind"
# Bone, scale, membrane, luminous trim, deep shadow; per-affinity original pixel palettes.
PAL={
"inferno":("#5a3a2b","#a73325","#d65b2c","#ffd27b","#241c22"),
"withered":("#584766","#382d56","#703b8e","#cd9ff7","#181423"),
"glacial":("#83abc2","#33728c","#5ac4e1","#d5f9ff","#1b344c"),
"tempest":("#c4ded0","#27898d","#77d8c3","#f1ffe3","#284b56"),
"light":("#f0dab2","#d89f45","#f9dc87","#fff8dd","#74513a"),
"earth":("#a47b50","#74673e","#ab9361","#e6ca81","#382b26"),
"water":("#76b9b5","#236995","#35a1ba","#b7f6e4","#15364e"),
"acid":("#8b9960","#405e32","#8db62e","#eaff9c","#283922"),
"lightning":("#b5ad88","#987337","#d5af38","#fff9ad","#3c3640"),
"psychic":("#d6a9cf","#80468a","#be75be","#ffdbef","#352238"),
"thunder":("#8c9cb9","#405568","#7389b5","#d6efff","#242937"),
"poison":("#9b9588","#354941","#5a8c73","#b6f6a6","#222e2b")}
TILES=["bone","scale","membrane","edge","shadow","grip","gem","metal"]
def save_json(path,obj):
    path=ROOT/path;path.parent.mkdir(parents=True,exist_ok=True)
    path.write_text(json.dumps(obj,separators=(",",":"),ensure_ascii=False)+"\n")
def save_img(path,img):
    path=ROOT/path;path.parent.mkdir(parents=True,exist_ok=True);img.save(path)
def rgb(c):return tuple(int(c[i:i+2],16) for i in (1,3,5))
def blend(c,d,t):return tuple(round(x+(y-x)*t) for x,y in zip(rgb(c),rgb(d)))
def tile_uv(mat):
    i=TILES.index(mat);return [i%4*4,i//4*4,i%4*4+4,i//4*4+4]
def atlas(id,pal):
    bone,scale,sail,edge,shadow=pal
    metal="#%02x%02x%02x" % blend(scale,edge,.36)
    colors=[bone,scale,sail,edge,shadow,"#705248",edge,metal]
    im=Image.new("RGBA",(64,64));d=ImageDraw.Draw(im);r=random.Random(id)
    for i,c in enumerate(colors):
        x,y=i%4*16,i//4*16
        for j in range(16):
            for k in range(16):
                n=r.choice([.05,.12,.18,.24])
                col=blend(c,edge,n) if j<8 else blend(c,shadow,n)
                d.point((x+k,y+j),fill=col)
        d.line((x,y,x+15,y),fill=blend(c,edge,.65))
        d.line((x,y+15,x+15,y+15),fill=blend(c,shadow,.65))
        if i==1:
            for yy in range(2,16,4):
                off=2 if yy%8 else 0
                for xx in range(-4,16,6):
                    a=max(x,x+xx+off);b=min(x+15,x+xx+off+4)
                    if a<b:d.line((a,y+yy,b,y+yy),fill=blend(c,shadow,.5))
        if i==5:
            for yy in range(3,16,4):d.line((x,y+yy,x+15,y+yy-2),fill="#30272a",width=2)
        if i==6:
            d.polygon([(x+8,y+1),(x+14,y+8),(x+8,y+14),(x+1,y+8)],fill=shadow)
            d.polygon([(x+8,y+3),(x+12,y+8),(x+8,y+12),(x+3,y+8)],fill=sail)
            d.line((x+8,y+3,x+4,y+8),fill=edge,width=2)
    save_img(f"textures/item/dragon_gear/{id}.png",im)
    return im
def add(E,lo,hi,t,angle=0,pivot=None):
    assert all(-16<=a<b<=32 for a,b in zip(lo,hi)),(lo,hi)
    el={"from":lo,"to":hi,"faces":{f:{"texture":"#atlas","uv":tile_uv(t)} for f in ("north","south","east","west","up","down")}}
    if angle:el["rotation"]={"origin":pivot or [8,8,8],"axis":"z","angle":angle}
    E.append(el)
def cub(E,x0,y0,z0,x1,y1,z1,mat,angle=0,pivot=None):add(E,[x0,y0,z0],[x1,y1,z1],mat,angle,pivot)
def knob(E,y,wide=1):cub(E,8-wide,y,7,8+wide,y+1.1,9,"bone")
def handle(E,y0,y1,width=.75):
    cub(E,8-width,y0,7.35,8+width,y1,8.65,"grip")
    knob(E,y0-.8,width+.35);knob(E,y1-.4,width+.35)
    for y in range(math.ceil(y0)+1,math.floor(y1),3):
        cub(E,8-width-.08,y,7.27,8+width+.08,y+.33,8.73,"shadow")
def blade(E,sections):
    for a,b,w in sections:
        cub(E,8-w,a,7.81,8+w,b,8.19,"edge")
        if w>.42:cub(E,8-w+.28,a,7.49,8+w-.28,b,8.51,"metal")
        if w>.8:cub(E,7.7,a,7.23,8.3,b,8.77,"scale")
def guard(E,y,r=3.5,slanted=True):
    cub(E,8-r,y,7.1,8+r,y+.85,8.9,"bone")
    cub(E,6.8,y-.35,6.7,9.2,y+1.65,9.3,"shadow")
    cub(E,7.25,y-.05,6.45,8.75,y+1.25,9.55,"gem")
    if slanted:
        for s in (-1,1):
            x=8+s*(r-.45)
            cub(E,x-.45,y-.35,7,x+.45,y+2.3,9,"bone",s*-22.5,[x,y+.45,8])
def sword(E,form,style=""):
    if form=="dagger":a,b,w,top=3.5,9.8,1.45,19
    elif form=="shortsword":a,b,w,top=2.6,10.2,1.75,24
    elif form=="longsword":a,b,w,top=0.6,10.3,1.6,30
    else:a,b,w,top=-.8,11,2.6,31
    handle(E,a,b);guard(E,b,2.3 if form=="dagger" else 3.7 if form=="greatsword" else 3.1)
    w=w*(1.15 if style in ("earth","inferno") else .9 if style=="tempest" else 1)
    blade(E,[(b+1,top-6,w),(top-6,top-3,w*.82),(top-3,top-1.3,w*.5),(top-1.3,top,w*.22)])
    for s in (-1,1):
        if style=="earth":cub(E,8+s*(w-.35)-.35,b+1,7.3,8+s*(w-.35)+.35,b+5,8.7,"scale")
        if style in ("inferno","withered"):
            x=8+s*(w-.3);cub(E,x-.4,b+1,7.5,x+.4,b+5.5,8.5,"bone",-s*22.5,[x,b+1,8])
        if style=="light":
            x=8+s*2.2;cub(E,x-.32,b-.25,7,x+.32,b+3,9,"edge",s*22.5,[x,b,8])
        if style=="glacial":
            x=8+s*(w-.22);cub(E,x-.35,top-9,7.45,x+.35,top-5,8.55,"edge",-s*22.5,[x,top-9,8])
        if style=="tempest":
            x=8+s*2.8;cub(E,x-.3,b,7,x+.3,b+3.7,9,"edge",-s*45,[x,b,8])
    for y in (b+4, min(b+9,top-7)):
        cub(E,7.75,y,7.13,8.25,y+.8,8.87,"gem")
def tool(E,form):
    handle(E,-3,23 if form in ("spear","scythe") else 18,.68)
    if form=="spear":
        guard(E,20,2.4);blade(E,[(22,25,1.95),(25,29,1.4),(29,31,.55)])
    elif form=="axe":
        cub(E,6,17,7,10,22,9,"bone")
        for i,(x,y,h) in enumerate([(10,17,6),(12,16,8),(14,15,9),(16,16,7)]):
            cub(E,x,y,7.65,x+2,y+h,8.35,"edge" if i==3 else "scale")
        cub(E,2,18,7.5,6,21,8.5,"bone")
    elif form=="pickaxe":
        cub(E,1,19,7.25,15,21,8.75,"bone")
        for s in (-1,1):
            x=8+s*7
            cub(E,x-1,13,7.6,x+1,21,8.4,"edge",s*22.5,[x,20,8])
    else:
        y=23 if form=="scythe" else 19
        # segmented curved cutter and raised inset, no invented combat behaviors
        points=[(8,y,13,y+2),(13,y-1,18,y+1.5),(18,y-3,22,y),(22,y-6,24,y-2),(24,y-9,25,y-5)]
        if form=="sickle":points=[(8,y,12,y+2),(12,y-1,15,y+1),(15,y-3,17,y),(17,y-5,18,y-3)]
        for a,b,c,d in points:
            cub(E,a,b,7.65,c,d,8.35,"edge");cub(E,a,b+.5,7.43,c,d-.25,8.57,"scale")
def wing(E):
    # Folded wearable artefact: vertebral spine, rib cage and layered membranes.
    cub(E,6.6,2.5,6.6,9.4,22.2,9.4,"shadow")
    for y in (4,7.3,10.6,13.9,17.2,20.5):
        cub(E,6.15,y,6.15,9.85,y+1.25,9.85,"bone")
        cub(E,7.3,y-.1,5.75,8.7,y+1.35,10.25,"gem" if y==13.9 else "scale")
    for s in (-1,1):
        def xpair(a,b):return sorted([8+s*a,8+s*b])
        # Feathered membrane steps and bone struts; folded model small enough for the hand.
        for j,(x0,x1,y0,y1) in enumerate([(1.7,4.5,8,22),(4.5,7.4,6,23.5),(7.4,10.2,8.5,22),(10.2,12.3,12.2,20.5)]):
            a,b=xpair(x0,x1);cub(E,a,y0,7.5,b,y1,8.5,"membrane")
            xc=(a+b)/2;cub(E,xc-.33,y0+.5,7.05,xc+.33,y1-.4,8.95,"bone",s*-22.5,[xc,y1-1,8])
            cub(E,a,y1-.9,6.95,b,y1,9.05,"scale")
        a,b=xpair(1.4,12);cub(E,a,21.3,7.1,b,22.15,8.9,"bone",s*-22.5,[8+s*1.6,21.5,8])
        for y in (8,12,16,20):
            a,b=xpair(1,4.3);cub(E,a,y,6.7,b,y+.8,9.3,"bone")
def shield(E):
    for y0,y1,r in [(0,4,2),(4,8,4),(8,19,6),(19,22,5),(22,24,3.5)]:
        cub(E,8-r,y0,7,8+r,y1,9,"bone")
        cub(E,8-r+.65,y0+.35,6.65,8+r-.65,y1-.35,7,"scale")
    cub(E,7.2,3,6.35,8.8,23,6.95,"shadow");cub(E,5.8,11,6.1,10.2,15,7.1,"gem")
    cub(E,6.5,9,9,9.5,16,10,"grip")
def displays(form):
    scale=.66 if form in ("wings","shield") else .78
    g=.44
    return {"thirdperson_righthand":{"rotation":[0,90,0],"translation":[0,.5,.75],"scale":[scale]*3},"thirdperson_lefthand":{"rotation":[0,-90,0],"translation":[0,.5,.75],"scale":[scale]*3},"firstperson_righthand":{"rotation":[0,90,-12],"translation":[0,0,.5],"scale":[scale]*3},"firstperson_lefthand":{"rotation":[0,-90,12],"translation":[0,0,.5],"scale":[scale]*3},"ground":{"rotation":[0,0,0],"translation":[0,2,0],"scale":[g]*3},"fixed":{"rotation":[0,180,0],"translation":[0,-2,0],"scale":[.48]*3}}
def raised():
    # Held up in front: the face turned away from the bearer, across the view in first person and across the body in third.
    d=displays("shield")
    d["firstperson_righthand"]={"rotation":[0,-8,0],"translation":[-3.5,.5,-1],"scale":[.6]*3}
    d["firstperson_lefthand"]={"rotation":[0,8,0],"translation":[-3.5,.5,-1],"scale":[.6]*3}
    d["thirdperson_righthand"]={"rotation":[45,-25,0],"translation":[-2,3,-1],"scale":[.66]*3}
    d["thirdperson_lefthand"]={"rotation":[45,25,0],"translation":[-2,3,-1],"scale":[.66]*3}
    return d
def geometry(form,style=""):
    E=[]
    if form in ("greatsword","longsword","shortsword","dagger"):sword(E,form,style)
    elif form=="wings":wing(E)
    elif form=="shield":shield(E)
    else:tool(E,form)
    return {"gui_light":"front","ambientocclusion":True,"display":displays(form),"elements":E}
def worn(id,pal):
    # Standard 10x20x2 vanilla glider cube UV at (22,0); use ORIGINAL pixel artwork only.
    # 2x resolution: 128x64. Pixel faces intentionally transparent at membrane recesses.
    bone,scale,sail,edge,shadow=pal;im=Image.new("RGBA",(128,64));r=random.Random(id);face=Image.new("RGBA",(20,40));d=ImageDraw.Draw(face)
    silhouette=[(0,0),(18,0),(19,8),(18,14),(16,20),(14,27),(10,33),(7,39),(4,35),(2,27),(0,18)]
    d.polygon(silhouette,fill=sail)
    for y in range(40):
        for x in range(20):
            if face.getpixel((x,y))[3]:
                c=blend(sail,shadow,(y/40)*.42+x/20*.14)
                c=tuple(max(0,min(255,k+r.choice([-7,-4,0,0,5,8]))) for k in c)
                d.point((x,y),fill=c)
    d.line(silhouette+[silhouette[0]],fill=shadow,width=2)
    d.line([(2,1),(17,1),(17,8),(14,16),(8,26),(6,36)],fill=bone,width=3)
    for path in [[(3,3),(5,12),(5,23),(6,36)],[(9,2),(10,10),(10,17),(7,29)],[(15,2),(14,10),(13,20),(10,27)],[(5,13),(14,10)]]:
        d.line(path,fill=shadow,width=3);d.line(path,fill=scale,width=1)
    d.line([(3,1),(2,7),(3,16),(4,27)],fill=edge,width=2)
    # Front and rear faces of glider. UV sides/top/bottom fill bone, not a copied asset.
    im.paste(face,(48,4))
    im.paste(face.transpose(Image.Transpose.FLIP_LEFT_RIGHT),(72,4))
    dd=ImageDraw.Draw(im);dd.rectangle((44,4,47,43),fill=bone);dd.rectangle((68,4,71,43),fill=bone)
    dd.rectangle((48,0,67,3),fill=scale);dd.rectangle((68,0,87,3),fill=shadow)
    save_img(f"textures/entity/equipment/wings/dragon_gear/{id}.png",im)
    save_json(f"equipment/dragon_gear/{id}.json",{"layers":{"wings":[{"texture":f"{NS}:dragon_gear/{id}","use_player_texture":False}]}})
def rig_atlas(id,pal):
    """Original 64x64 atlas for the ported WingRig.Sink coordinate contract.
    Its four membrane fans occupy (16*i,0)..(16*i+16,22); inner web y22..31.
    Bone beams occupy the documented y32..54 strips. Each is opaque.
    """
    bone,scale,sail,edge,shadow=pal;im=Image.new("RGBA",(64,64));d=ImageDraw.Draw(im);r=random.Random("rig"+id)
    for i in range(4):
        for y in range(22):
            for x in range(16):
                t=.23*(y/21)+.24*abs(x-7.5)/7.5
                c=blend(sail,shadow,t+ r.random()*.12)
                d.point((i*16+x,y),fill=c)
        d.line((i*16,0,i*16,21),fill=scale,width=1)
        d.line((i*16+15,0,i*16+15,21),fill=scale,width=1)
        d.line((i*16+8,2,i*16+8,18),fill=blend(sail,edge,.32),width=1)
        d.line((i*16,21,i*16+15,21),fill=shadow)
    for y in range(22,32):
        for x in range(26):d.point((x,y),fill=blend(sail,shadow,.21+r.random()*.15))
    def beam(x,y,w,h):
        for j in range(h):
            for k in range(w):
                c=blend(bone,edge,.22) if k==0 else blend(bone,shadow,.48 if k==w-1 else .12+r.random()*.12)
                if (j+1)%6==0:c=blend(bone,shadow,.45)
                d.point((x+k,y+j),fill=c)
    for rect in [(0,32,4,22),(5,32,5,10),(11,32,4,17),(16,32,4,4),(21,32,6,6),(28,32,3,5)]:beam(*rect)
    d.point((0,0),fill=edge)
    save_img(f"textures/entity/dragon_gear/{id}_rig.png",im)
for aff,pal in PAL.items():atlas(aff,pal);worn(aff,pal);rig_atlas(aff,pal)
for form in ("longsword","shortsword","dagger","axe","spear","scythe","pickaxe","sickle","wings","shield"):
    save_json(f"models/item/dragon_gear/form_{form}.json",geometry(form))
for aff in list(PAL)[:6]:save_json(f"models/item/dragon_gear/form_greatsword_{aff}.json",geometry("greatsword",aff))
save_json("models/item/dragon_gear/form_shield_raised.json",{"parent":f"{NS}:item/dragon_gear/form_shield","display":raised()})
for id,old in MANIFEST.items():
    aff,form=id.split("_",1)
    if aff=="dragon":aff="inferno"
    base=f"form_{form}"+(f"_{aff}" if form=="greatsword" else "")
    child=f"{NS}:item/dragon_gear/{id}_held"
    save_json(f"models/item/dragon_gear/{id}_held.json",{"parent":f"{NS}:item/dragon_gear/{base}","textures":{"atlas":f"{NS}:item/dragon_gear/{aff}","particle":f"{NS}:item/dragon_gear/{aff}"}})
    held={"type":"minecraft:model","model":child}
    if form=="shield":
        save_json(f"models/item/dragon_gear/{id}_raised.json",{"parent":f"{NS}:item/dragon_gear/form_shield_raised","textures":{"atlas":f"{NS}:item/dragon_gear/{aff}","particle":f"{NS}:item/dragon_gear/{aff}"}})
        held={"type":"minecraft:condition","property":"minecraft:using_item","on_false":held,"on_true":{"type":"minecraft:model","model":f"{NS}:item/dragon_gear/{id}_raised"}}
    save_json(f"items/{id}.json",{"model":{"type":"minecraft:select","property":"minecraft:display_context","cases":[{"when":"gui","model":old}],"fallback":held}})
# Validate every preserved inventory model and local dependency.
for id,old in MANIFEST.items():
    d=json.loads((ROOT/f"items/{id}.json").read_text())["model"]
    assert d["cases"][0]["model"]==old
    held=d["fallback"].get("on_false",d["fallback"])
    child=json.loads((ROOT/f"models/{held['model'].split(':')[1]}.json").read_text())
    geom=json.loads((ROOT/f"models/{child['parent'].split(':')[1]}.json").read_text())
    assert geom["elements"] and (ROOT/f"textures/{child['textures']['atlas'].split(':')[1]}.png").is_file()
print(f"{len(MANIFEST)} item models; {len(PAL)} original worn textures and equipment definitions; all GUI model payloads preserved.")
