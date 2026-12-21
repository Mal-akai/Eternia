"""Generate original relic model geometry, pixel materials, recipes and unlocks.
Run with Pillow from project root, importing only the original stdlib/Pillow generator
included here. Every recipe uses native Eternia forging or vanilla resources."""
from pathlib import Path
from PIL import Image,ImageDraw
import json,random,math,sys
R=Path(sys.argv[1] if len(sys.argv)>1 else "src/main/resources")
A=R/"assets/eternia_relics"
D=R/"data/eternia_relics"
N="eternia_relics"
# Gold, edge, dark, grip, gem, metal. Original art direction; mythological names only.
S={
"balmung":("Balmung","#85699e","#c6c7ec","#35243a","#49382f","#db9eff","#8b739f","greatsword"),
"durandal":("Durandal","#a6bfd2","#edf6ff","#334d63","#49332a","#90d7fb","#7c9ca8","longsword"),
"excalibur":("Excalibur","#d5ad56","#ffe8aa","#77502c","#5a352e","#fff1b8","#e8cc8f","royal"),
"fragarach":("Fragarach","#86b7a1","#e8fff0","#2d5c54","#403a32","#79f0d6","#609a91","duel"),
"harpe":("Harpe","#c89765","#f9dfb7","#64434d","#513332","#ffa97e","#b47e66","hook"),
"gae_bolg":("Gáe Bolg","#a45242","#f8cab2","#512c33","#583c35","#ff8867","#b26b5d","spear")
}
TILES=["metal","edge","dark","gold","grip","gem"]
def js(path,d):path.parent.mkdir(parents=True,exist_ok=True);path.write_text(json.dumps(d,ensure_ascii=False,separators=(",",":"))+"\n")
def img(path,im):path.parent.mkdir(parents=True,exist_ok=True);im.save(path)
def uv(k):
    i=TILES.index(k);return [i%4*4,i//4*4,i%4*4+4,i//4*4+4]
def cube(E,x,y,z,X,Y,Z,mat,ang=0,org=None):
    assert all(-16<=a<b<=32 for a,b in zip((x,y,z),(X,Y,Z)))
    q={"from":[x,y,z],"to":[X,Y,Z],"faces":{f:{"texture":"#atlas","uv":uv(mat)} for f in ["north","south","east","west","up","down"]}}
    if ang:q["rotation"]={"axis":"z","origin":org or [8,8,8],"angle":ang}
    E.append(q)
def color(h):return tuple(int(h[i:i+2],16) for i in (1,3,5))
def mix(a,b,t):return tuple(round(x+(y-x)*t) for x,y in zip(color(a),color(b)))
def atlas(id,p):
    label,gold,edge,dark,grip,gem,metal,form=p
    ims=Image.new("RGBA",(64,64));d=ImageDraw.Draw(ims);r=random.Random(id)
    for i,col in enumerate([metal,edge,dark,gold,grip,gem]):
        x,y=i%4*16,i//4*16
        for j in range(16):
            for k in range(16):
                d.point((x+k,y+j),fill=mix(col,edge,r.random()*.15) if j<7 else mix(col,dark,r.random()*.21))
        d.line((x,y,x+15,y),fill=mix(col,edge,.65));d.line((x,y+15,x+15,y+15),fill=mix(col,dark,.6))
        if i==4:
            for j in [3,7,11,15]:d.line((x,y+j,x+15,y+j-2),fill=dark,width=2)
        if i==5:
            d.polygon([(x+8,y+1),(x+14,y+8),(x+8,y+14),(x+1,y+8)],fill=dark)
            d.polygon([(x+8,y+3),(x+12,y+8),(x+8,y+12),(x+3,y+8)],fill=gem)
            d.line((x+8,y+3,x+4,y+8),fill=edge,width=2)
    img(A/f"textures/item/arms/{id}.png",ims)
def grip(E,start,end,w=.78):
    cube(E,8-w,start,7.3,8+w,end,8.7,"grip");cube(E,6.9,start-.7,6.95,9.1,start+.4,9.05,"gold");cube(E,6.9,end-.5,6.85,9.1,end+.5,9.15,"gold")
    for y in range(math.ceil(start)+1,math.floor(end),3):cube(E,8-w-.1,y,7.2,8+w+.1,y+.35,8.8,"dark")
def guard(E,y,w,sweep=0):
    cube(E,8-w,y,7.2,8+w,y+.85,8.8,"gold");cube(E,6.6,y-.3,6.6,9.4,y+1.8,9.4,"dark");cube(E,7.2,y+.15,6.4,8.8,y+1.45,9.6,"gem")
    for s in [-1,1]:
        x=8+s*(w-.4);cube(E,x-.43,y-.3,6.9,x+.43,y+2.3,9.1,"gold",s*sweep,[x,y+.5,8])
def blade(E,sections,ridge=True):
    for a,b,w in sections:
        cube(E,8-w,a,7.8,8+w,b,8.2,"edge")
        if w>.45:cube(E,8-w+.35,a,7.45,8+w-.35,b,8.55,"metal")
        if w>.8 and ridge:cube(E,7.67,a,7.19,8.33,b,8.81,"gold")
def model(id,p):
    form=p[-1];E=[]
    if form=="spear":
        grip(E,-10,20,.65);guard(E,20,1.8);blade(E,[(21,25,2.2),(25,28,1.6),(28,30.2,.65),(30.2,31,.26)])
        for s in [-1,1]:
            x=8+s*1.5;cube(E,x-.35,19,7.2,x+.35,25,8.8,"dark",-s*22.5,[x,21,8])
    elif form=="hook":
        grip(E,-3,16);guard(E,16,2.5,22.5)
        blade(E,[(17,23,1.3),(23,27,1.0)])
        for x,y,w,h in [(8,25,3,3.2),(11,24,3,3),(14,22,2.8,3),(16.8,19.7,1.3,3)]:
            cube(E,x,y,7.6,x+w,y+h,8.4,"edge");cube(E,x,y+.45,7.35,x+w,y+h-.35,8.65,"metal")
    else:
        vals={"greatsword":(-1,10.5,2.5,31,4.1,-22.5),"longsword":(1,10.5,1.9,30,3.1,22.5),"royal":(1.4,10.8,2,31,4.0,-45),"duel":(3,10.5,1.2,26,2.9,45)}
        a,b,w,top,g,sweep=vals[form];grip(E,a,b);guard(E,b,g,sweep)
        blade(E,[(b+1,top-5,w),(top-5,top-2.3,w*.75),(top-2.3,top-.7,w*.38),(top-.7,top,w*.12)])
        if form=="greatsword":
            for s in [-1,1]:
                x=8+s*(w-.1);cube(E,x-.38,b+.8,7.45,x+.38,b+5.4,8.55,"dark",s*-22.5,[x,b+.8,8])
        elif form=="royal":
            for y in (13,17,21,25):cube(E,7.65,y,7.1,8.35,y+.55,8.9,"gem")
        elif form=="duel":
            cube(E,4.9,5,7.25,5.7,11.5,8.75,"gold",-22.5,[5.3,10.7,8])
    disp={"gui":{"rotation":[0,0,-26],"translation":[0,-2,0],"scale":[.46]*3},"thirdperson_righthand":{"rotation":[0,90,0],"translation":[0,.5,.75],"scale":[.75]*3},"thirdperson_lefthand":{"rotation":[0,-90,0],"translation":[0,.5,.75],"scale":[.75]*3},"firstperson_righthand":{"rotation":[0,90,-12],"translation":[0,0,.5],"scale":[.71]*3},"firstperson_lefthand":{"rotation":[0,-90,12],"translation":[0,0,.5],"scale":[.71]*3},"ground":{"translation":[0,2,0],"scale":[.43]*3},"fixed":{"rotation":[0,180,0],"translation":[0,-2,0],"scale":[.48]*3}}
    js(A/f"models/item/arms/{id}.json",{"gui_light":"front","textures":{"atlas":f"{N}:item/arms/{id}","particle":f"{N}:item/arms/{id}"},"display":disp,"elements":E})
    # Original sprite used only in GUI for clarity; 3D model when held, dropped or framed.
    label,gold,edge,dark,gripcol,gem,metal,form=p
    icon=Image.new("RGBA",(32,32));d=ImageDraw.Draw(icon)
    if form=="spear":
        d.line((5,27,23,9),fill=dark,width=5);d.line((5,27,23,9),fill=gold,width=2);d.polygon([(20,14),(22,4),(30,2),(27,10)],fill=edge);d.polygon([(22,11),(24,5),(28,4)],fill=metal)
    elif form=="hook":
        d.line((6,26,19,13),fill=dark,width=6);d.line((6,26,19,13),fill=gold,width=3);d.polygon([(15,15),(19,5),(27,3),(30,6),(29,14),(26,18),(26,10),(22,8),(21,17)],fill=edge)
    else:
        w=4 if form=="greatsword" else 3 if form!="duel" else 2
        d.line((5,27,13,19),fill=dark,width=6);d.line((5,27,13,19),fill=gripcol,width=3);d.line((8,14,18,24),fill=gold,width=4)
        d.polygon([(12-w,19-w),(24-w,7-w),(30,2),(27+w,5+w),(16+w,16+w)],fill=dark)
        d.polygon([(13-w,18-w),(24-w,7-w),(29,3),(27+w,5+w),(15+w,16+w)],fill=edge)
        d.line((14,17,27,4),fill=metal,width=3);d.rectangle((12,17,15,20),fill=gem)
    img(A/f"textures/item/icons/{id}.png",icon)
    js(A/f"models/item/icons/{id}.json",{"parent":"minecraft:item/generated","textures":{"layer0":f"{N}:item/icons/{id}"}})
    js(A/f"items/{id}.json",{"model":{"type":"minecraft:select","property":"minecraft:display_context","cases":[{"when":"gui","model":{"type":"minecraft:model","model":f"{N}:item/icons/{id}"}}],"fallback":{"type":"minecraft:model","model":f"{N}:item/arms/{id}"}}})
def component(id,shape):
    im=Image.new("RGBA",(32,32));d=ImageDraw.Draw(im)
    if shape=="core":
        d.polygon([(16,2),(29,15),(16,29),(3,15)],fill="#3e2e4f");d.polygon([(16,5),(26,15),(16,26),(6,15)],fill="#b694cf");d.polygon([(16,7),(24,15),(16,24),(8,15)],fill="#7962a6");d.line((16,7,8,15,16,24),fill="#e7dcff",width=2);d.rectangle((14,13,18,17),fill="#fff1c1")
    else:
        d.polygon([(3,18),(5,9),(12,13),(16,9),(20,13),(27,9),(29,18),(21,21),(16,24),(11,21)],fill="#4b3534");d.polygon([(5,17),(7,12),(12,16),(16,12),(20,16),(25,12),(27,17),(20,19),(16,21),(12,19)],fill="#dfb85e");d.rectangle((14,15,18,19),fill="#7a699b")
    img(A/f"textures/item/icons/{id}.png",im);js(A/f"models/item/icons/{id}.json",{"parent":"minecraft:item/generated","textures":{"layer0":f"{N}:item/icons/{id}"}});js(A/f"items/{id}.json",{"model":{"type":"minecraft:model","model":f"{N}:item/icons/{id}"}})
names={"itemGroup.eternia_relics.sacred_relics":"Eternia • Sacred Relics"}
for id,p in S.items():
    atlas(id,p);model(id,p);names[f"item.{N}.{id}"]=p[0]
for id,label in {"engraving_core":"Engraving Core","relic_guard":"Relic Guard"}.items():
    component(id,"core" if id=="engraving_core" else "guard");names[f"item.{N}.{id}"]=label
js(A/"lang/en_us.json",names)
A0="eternia:adamantite_ingot";H="eternia:hihiirokane_ingot";O="eternia:orichalcum_ingot";L="eternia:relic_hilt";C=N+":engraving_core";G=N+":relic_guard"
recipes={
"engraving_core":([" O ","AEA"," O "],{"O":O,"A":A0,"E":"minecraft:echo_shard"},A0),
"relic_guard":(["OAO"," H "],{"O":O,"A":A0,"H":L},L),
"balmung":([" A "," A ","GCG"],{"A":A0,"G":G,"C":C},C),
"durandal":([" A ","HAH"," G "],{"A":A0,"H":H,"G":G},G),
"excalibur":([" H "," H ","GCG"],{"H":H,"G":G,"C":C},C),
"fragarach":([" H "," C "," G "],{"H":H,"C":C,"G":G},G),
"harpe":([" AH","ACA"," G "],{"A":A0,"H":H,"C":C,"G":G},C),
"gae_bolg":([" H "," C "," L "],{"H":H,"C":C,"L":L},C)}
for id,(pattern,key,unlock) in recipes.items():
    assert set("".join(pattern).replace(" ",""))==set(key)
    js(D/f"recipe/{id}.json",{"type":"minecraft:crafting_shaped","pattern":pattern,"key":key,"result":{"id":f"{N}:{id}","count":1}})
    js(D/f"advancement/recipes/{id}.json",{"parent":"minecraft:recipes/root","criteria":{"has_material":{"trigger":"minecraft:inventory_changed","conditions":{"items":[{"items":unlock}]}}},"requirements":[["has_material"]],"rewards":{"recipes":[f"{N}:{id}"]}})
assert set(recipes)==set(S)|{"engraving_core","relic_guard"}
for p in R.rglob("*.json"):json.loads(p.read_text())
print("6 original relic weapon models + GUI sprites, 2 components, 8 crafting recipes and 8 inventory_changed unlocks")
