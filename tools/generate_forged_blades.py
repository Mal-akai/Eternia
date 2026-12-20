"""Original Eternia 3D forging blade models and 64px pixel atlases.
No imported art. GUI item sprites are deliberately not modified.
Run from the repository root with Pillow:
    python tools/generate_forged_blades.py [output-resource-root]
"""
from pathlib import Path
from PIL import Image, ImageDraw
import json, random, sys

ROOT=Path(sys.argv[1]) if len(sys.argv)>1 else Path("src/main/resources")
ASSET=ROOT/"assets/eternia"
TEX=ASSET/"textures/item/forging"
MODELS=ASSET/"models/item/forging"
ITEMS=ASSET/"items"
for p in (TEX,MODELS,ITEMS):p.mkdir(parents=True,exist_ok=True)

PALETTES={
    "adamantite_blade":{
        "metal":("#252336","#423a5f","#8277a3","#b4a8df"),
        "edge":("#5c4e79","#9b89cf","#d7ccfa","#fff4ff"),
        "ridge":("#261e40","#4b3d7e","#7f70b4","#c3b7f6"),
        "brass":("#3b2b26","#8c633d","#c99b61","#f6dca3"),
        "grip":("#191821","#35242b","#66433d","#a3735a"),
        "gem":("#30234e","#7553ae","#ac88f2","#e6ccff"),
        "dark":("#151521","#29243b","#504569","#7a6f9a"),
        "inlay":("#2c2344","#7668ad","#c1b1ef","#f7f0ff")},
    "hihiirokane_blade":{
        "metal":("#573124","#a75b34","#e49a47","#ffce75"),
        "edge":("#956135","#e6a357","#ffdc93","#fffae1"),
        "ridge":("#472924","#b06c3b","#f4b351","#fff0ac"),
        "brass":("#453027","#ad783b","#e5b666","#fff0b1"),
        "grip":("#201b22","#49272a","#825044","#b47c54"),
        "gem":("#863d2c","#d57937","#ffc45e","#fff4b0"),
        "dark":("#251820","#59352c","#97613e","#dcac65"),
        "inlay":("#60372a","#c47e40","#ffd071","#fff3c0")}
}
TILES=list(PALETTES["adamantite_blade"])
def make_atlas(id,pal):
    atlas=Image.new("RGBA",(64,64),(0,0,0,0))
    d=ImageDraw.Draw(atlas);rng=random.Random(id)
    for n,mat in enumerate(TILES):
        x,y=(n%4)*16,(n//4)*16;o,s,b,h=pal[mat]
        d.rectangle((x,y,x+15,y+15),fill=b)
        d.rectangle((x,y,x+15,y+1),fill=h)
        d.rectangle((x,y+14,x+15,y+15),fill=s)
        d.line((x,y+2,x,y+13),fill=s)
        d.line((x+15,y+2,x+15,y+13),fill=o)
        for _ in range(25):
            dx,dy=rng.randrange(1,15),rng.randrange(2,14)
            d.point((x+dx,y+dy),fill=rng.choice((s,b,b,b,h)))
        if mat=="grip":
            for k in (3,8,13):
                d.line((x+1,y+k,x+14,y+k-2 if k>=3 else y+k),fill=h,width=1)
                d.line((x+1,y+k+1,x+14,y+k-1),fill=o,width=1)
        if mat in ("gem","inlay"):
            d.polygon([(x+8,y+2),(x+13,y+8),(x+8,y+13),(x+3,y+8)],fill=s)
            d.polygon([(x+8,y+4),(x+11,y+8),(x+8,y+11),(x+5,y+8)],fill=h)
            d.point((x+7,y+6),fill="#fff9ed")
    atlas.save(TEX/(id+"_held.png"))
    return atlas

def uv(mat):
    i=TILES.index(mat);x,y=i%4*4,i//4*4
    return [x,y,x+4,y+4]

def block(elements,lo,hi,mat,*,face=None,rot=None,label=""):
    if not all(-16<=a<b<=32 for a,b in zip(lo,hi)):
        raise ValueError((lo,hi))
    faces={f:{"texture":"#atlas","uv":uv((face or {}).get(f,mat))}
           for f in ("north","south","east","west","up","down")}
    e={"from":lo,"to":hi,"faces":faces}
    if rot is not None:e["rotation"]={"origin":rot[0],"axis":"z","angle":rot[1]}
    elements.append(e)
    return e

def model(id,solar):
    E=[]
    # Grip centered around the item origin (8,8,8) so the palm meets the handle.
    block(E,[7.25,3.45,7.3],[8.75,9.65,8.7],"grip")
    block(E,[7,3.1,7.1],[9,4.0,8.9],"brass")
    block(E,[7.12,8.85,7.15],[8.88,9.68,8.85],"dark")
    block(E,[6.65,2.25,6.8],[9.35,3.3,9.2],"brass")
    block(E,[7.25,1.55,7.05],[8.75,2.8,8.95],"gem")
    half=4.4 if solar else 3.8
    block(E,[8-half,9.65,6.95],[8+half,10.65,9.05],"dark")
    block(E,[8-half,10.25,6.78],[8+half,10.9,9.22],"brass")
    for side in (-1,1):
        gx=8+side*(half-.7)
        block(E,[gx-.58,10.15,6.75],[gx+.58,12.6,9.25],"brass",rot=([gx,10.6,8],-side*22.5))
        block(E,[gx-.43,10.2,6.65],[gx+.43,11.2,9.35],"gem")
    block(E,[6.65,9.5,6.5],[9.35,11.8,9.5],"brass")
    block(E,[7.25,10.05,6.18],[8.75,11.55,9.82],"gem",rot=([8,10.8,8],45))
    # Layered blade: thin edge, broad polished cheeks and a raised central spine.
    # Stepped taper keeps a Minecraft-like faceted silhouette, not a flat icon.
    sections=( [(11.75,14.25,2.35),(14.25,23,2.0),(23,26.3,1.75),(26.3,28.6,1.25),(28.6,30.25,.62),(30.25,30.95,.25)]
               if solar else [(11.75,15,1.85),(15,25,1.58),(25,27.7,1.3),(27.7,29.45,.84),(29.45,30.6,.38)])
    for y0,y1,w in sections:
        block(E,[8-w,y0,7.76],[8+w,y1,8.24],"edge")
        if w>.48:
            a=w-.37
            block(E,[8-a,y0,7.48],[8+a,y1,8.52],"metal",face={"east":"edge","west":"edge"})
        if w>.75:
            block(E,[7.64,y0,7.20],[8.36,y1,8.80],"ridge")
    # Small inlaid markings on both broad faces. These are decorative, no ability claim.
    for y in ([15.2,19.8,24.0] if solar else [15.8,20.4,24.4]):
        for z in (7.12,8.80):
            block(E,[7.78,y,z],[8.22,y+.64,z+.08],"inlay")
            block(E,[7.45,y+.2,z],[8.55,y+.42,z+.08],"inlay")
    # Distinct shoulder flanges, shorter triangular tips on the Adamantite variant.
    for side in (-1,1):
        w=1.65 if solar else 1.4
        cx=8+side*w
        block(E,[cx-.43,11.2,7.35],[cx+.43,13.65,8.65],"dark",rot=([cx,11.6,8],side*22.5))
        block(E,[cx-.24,11.35,6.99],[cx+.24,13.3,9.01],"brass",rot=([cx,11.6,8],side*22.5))
    transforms={
        "thirdperson_righthand":{"rotation":[0,90,0],"translation":[0,0.5,0.75],"scale":[.75,.75,.75]},
        "thirdperson_lefthand":{"rotation":[0,-90,0],"translation":[0,0.5,0.75],"scale":[.75,.75,.75]},
        "firstperson_righthand":{"rotation":[0,90,-12],"translation":[0,0,0.5],"scale":[.72,.72,.72]},
        "firstperson_lefthand":{"rotation":[0,-90,12],"translation":[0,0,0.5],"scale":[.72,.72,.72]},
        "ground":{"rotation":[0,0,0],"translation":[0,2,0],"scale":[.45,.45,.45]},
        "fixed":{"rotation":[0,180,0],"translation":[0,-3,0],"scale":[.57,.57,.57]},
        "head":{"rotation":[0,0,0],"translation":[0,4,0],"scale":[.5,.5,.5]}
    }
    return {"ambientocclusion":True,"gui_light":"front","textures":{"atlas":f"eternia:item/forging/{id}_held","particle":f"eternia:item/forging/{id}_held"},"display":transforms,"elements":E}

for id,pal in PALETTES.items():
    make_atlas(id,pal)
    m=model(id,id.startswith("hihiirokane"))
    (MODELS/(id+"_held.json")).write_text(json.dumps(m,indent=2)+"\n")
    sprite={"type":"minecraft:model","model":f"eternia:item/{id}"}
    original={"type":"minecraft:model","model":f"eternia:item/forging/{id}_held"}
    # Preserve existing model exactly in GUI, including creative, hotbar and recipe book.
    dispatch={"model":{"type":"minecraft:select","property":"minecraft:display_context","cases":[{"when":"gui","model":sprite}],"fallback":original}}
    (ITEMS/(id+".json")).write_text(json.dumps(dispatch,indent=2)+"\n")
