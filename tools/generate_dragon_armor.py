#!/usr/bin/env python3
"""Original Dragonkind humanoid equipment art and survival recipes (Pillow).
Run from repository root. Existing item IDs, item models, armor stats and gear behavior stay intact."""
from pathlib import Path
import json, math, random
from PIL import Image, ImageDraw, ImageFont
ROOT=Path(__file__).resolve().parents[1]
RES=ROOT/'src/main/resources'; NS='eternia_dragonkind'
A=RES/'assets'/NS; D=RES/'data'/NS
# Main scales, dark plate, edge, trim, accent; coordinated with original dragon skins.
PALETTES={
 'inferno':('813c32','382a35','ba6745','b9915d','f58a3b'),
 'withered':('4c345b','241b32','76568c','917c9c','bf77e4'),
 'glacial':('547d9c','304d70','9dc8de','c5ecf4','9ee7fb'),
 'tempest':('447f75','263f45','82b5a4','bfd9bf','94f0cb'),
 'earth':('77704e','42483b','a39466','b7a175','9ec066'),
 'light':('c8b98e','89704d','f0e4c4','e3b969','fff1b6')
}
VARIANTS=('', '_light', '_heavy')
SLOTS=['helmet','chestplate','leggings','boots']
FORMS=['shortsword','longsword','dagger','axe','spear','scythe','pickaxe','sickle','greatsword']
def rgb(h):return tuple(int(h[i:i+2],16) for i in (0,2,4))
def mix(a,b,t):return tuple(round(x*(1-t)+y*t) for x,y in zip(a,b))
def shift(c,k):return tuple(max(0,min(255,v+k)) for v in c)
def dump(path,obj):
    path.parent.mkdir(parents=True,exist_ok=True);path.write_text(json.dumps(obj,ensure_ascii=False,separators=(',',':'))+'\n')
def save(im,path):
    path.parent.mkdir(parents=True,exist_ok=True);im.save(path,optimize=True)
# Standard humanoid unfolded cube coordinates; model uses the same faces on mirrored limbs.
def boxes(u,v,w,h,d):
    return {'up':(u+d,v,w,d),'down':(u+d+w,v,w,d),'east':(u,v+d,d,h),'north':(u+d,v+d,w,h),'west':(u+d+w,v+d,d,h),'south':(u+2*d+w,v+d,w,h)}
def tile(im,rect,pal,part,face,variant,seed,species):
    X,Y,W,H=rect;main,dark,edge,trim,accent=pal
    rng=random.Random(seed);t=Image.new('RGBA',(W,H));d=ImageDraw.Draw(t);light=variant=='_light';heavy=variant=='_heavy'
    for y in range(H):
      for x in range(W):
        # Horizontal rows of overlapping, staggered scales. Pale edge on each scale; deep joint lines.
        base=mix(main,dark,.20 if light else .09 if heavy else .13)
        row=y//3;col=(x+(row%2)*2)%4
        shade=8 if y%3==0 and col in (1,2) else -13 if y%3==2 and col in (0,3) else 0
        if face=='up':shade+=10
        if face=='down':shade-=9
        t.putpixel((x,y),shift(base,shade+rng.randint(-3,3))+(255,))
    # Edged, purposeful plate shapes rather than noisy full-body recolors.
    if face in ('up','down'):
        im.paste(t,(X,Y));return
    if part=='head':
        if face=='north':
            d.rectangle((0,0,W-1,1),fill=dark);d.line((1,1,W-2,1),fill=edge)
            d.polygon([(0,2),(2,2),(3,3),(4,3),(5,2),(7,2),(7,4),(0,4)],fill=dark)
            d.line((1,2,2,2),fill=trim);d.line((5,2,6,2),fill=trim)
            # Actual transparent eye opening shows the underlying player's face.
            d.rectangle((1,3,2,4),fill=(0,0,0,0));d.rectangle((5,3,6,4),fill=(0,0,0,0))
            if light:d.rectangle((1,5,6,7),fill=(0,0,0,0))
            elif not heavy:d.rectangle((2,5,5,7),fill=(0,0,0,0));d.point((0,6),fill=trim);d.point((7,6),fill=trim)
            else:d.rectangle((3,5,4,7),fill=dark);d.line((2,6,2,7),fill=edge);d.line((5,6,5,7),fill=edge)
            d.rectangle((3,0,4,1),fill=accent)
        elif face in ('east','west','south'):
            if light:d.rectangle((2,6,W-3,7),fill=(0,0,0,0))
            d.line((0,0,W-1,0),fill=edge);d.line((0,7,W-1,7),fill=dark)
            if heavy:d.line((0,2,W-1,2),fill=trim)
    elif part=='body':
        if face in ('north','south'):
            if light:
                # Light mantle and crossed scale straps, leaving underlayer exposed.
                d.rectangle((1,6,W-2,H-3),fill=(0,0,0,0))
                for j in range(5,9):
                    i=min(W-1,j-4);d.point((i,j),fill=trim);d.point((W-1-i,j),fill=trim)
            else:
                d.polygon([(0,0),(W-1,0),(W-1,4),(W//2,7),(0,4)],fill=main)
                d.line([(0,3),(W//2,6),(W-1,3)],fill=edge,width=1)
                if heavy:d.line([(0,6),(W//2,9),(W-1,6)],fill=trim,width=1)
            d.line((0,0,W-1,0),fill=trim);d.line((0,H-2,W-1,H-2),fill=dark)
            if face=='north':
                d.polygon([(3,2),(4,1),(5,3),(4,4),(3,3)],fill=accent)
                d.point((4,2),fill=edge)
                # Affinity-specific metalwork in the chestplate, not merely a palette swap.
                marks={
                  'inferno':[(3,1),(3,2),(4,3),(5,1),(5,2)],
                  'withered':[(2,1),(3,2),(4,3),(3,4),(5,4)],
                  'glacial':[(4,0),(3,2),(5,2),(4,4)],
                  'tempest':[(2,2),(3,3),(5,3),(6,2),(4,4)],
                  'earth':[(2,2),(2,3),(3,4),(5,4),(6,3),(6,2)],
                  'light':[(4,0),(4,1),(2,3),(6,3),(4,4)]}
                for q in marks[species]:d.point(q,fill=accent)
            elif face=='south':
                # Distinct dorsal sigil, resolved at the native 8x12 scale.
                for q in {'inferno':[(3,2),(4,3),(3,4),(4,5)],'withered':[(2,2),(3,3),(4,4),(3,5)],
                          'glacial':[(4,2),(3,3),(5,3),(4,4)],'tempest':[(2,3),(3,2),(4,3),(5,2)],
                          'earth':[(2,2),(2,3),(5,2),(5,3)],'light':[(4,2),(3,3),(4,3),(5,3),(4,4)]}[species]:
                    d.point(q,fill=trim)
        elif light:d.rectangle((1,7,W-2,H-3),fill=(0,0,0,0))
    elif part=='arms':
        if light:d.rectangle((0,4,W-1,7),fill=(0,0,0,0))
        d.rectangle((0,0,W-1,1),fill=dark);d.line((0,1,W-1,1),fill=trim)
        d.line((0,H-3,W-1,H-3),fill=edge);d.line((0,H-1,W-1,H-1),fill=dark)
        if heavy:d.line((0,3,W-1,3),fill=trim);d.line((0,6,W-1,6),fill=dark)
    elif part=='boots':
        if face not in ('up','down'):
            # Trim high shaft: hide upper portion for a low light boot, then thick articulated guards.
            cutoff=5 if light else 3 if not heavy else 1
            d.rectangle((0,0,W-1,cutoff-1),fill=(0,0,0,0)) if cutoff else None
            d.line((0,cutoff,W-1,cutoff),fill=trim)
            d.line((0,H-3,W-1,H-3),fill=edge);d.line((0,H-1,W-1,H-1),fill=dark)
    elif part=='leggings':
        if face not in ('up','down'):
            d.line((0,0,W-1,0),fill=trim)
            if light:d.rectangle((1,5,W-2,H-1),fill=(0,0,0,0))
            else:d.line((0,6,W-1,6),fill=edge)
            # No leggings over feet; worn boots remain independently visible.
            if H>=9:d.rectangle((0,H-2,W-1,H-1),fill=(0,0,0,0))
    im.paste(t,(X,Y))
def texture(species,variant,leggings):
    im=Image.new('RGBA',(64,32));pal=tuple(map(rgb,PALETTES[species]))
    parts=[('body',16,16,8,12,4),('leggings',0,16,4,12,4)] if leggings else [('head',0,0,8,8,8),('body',16,16,8,12,4),('arms',40,16,4,12,4),('boots',0,16,4,12,4)]
    for part,u,v,w,h,d in parts:
        for face,rect in boxes(u,v,w,h,d).items():tile(im,rect,pal,part,face,variant,f'{species}:{variant}:{leggings}:{part}:{face}',species)
    return im
def unlock(item,criterion):
    recipe=f'{NS}:{item}'
    return {'parent':'minecraft:recipes/root','criteria':{'has_material':{'trigger':'minecraft:inventory_changed','conditions':{'items':[{'items':criterion}]}}},'requirements':[['has_material']],'rewards':{'recipes':[recipe]}}
def recipe(item,pattern,key,scale):
    assert all(len(row)==len(pattern[0]) for row in pattern) and 1<=len(pattern)<=3 and 1<=len(pattern[0])<=3
    assert set(''.join(pattern).replace(' ',''))==set(key)
    dump(D/'recipe'/f'{item}.json',{'type':'minecraft:crafting_shaped','pattern':pattern,'key':key,'result':{'id':f'{NS}:{item}','count':1}})
    dump(D/'advancement/recipes'/f'{item}.json',unlock(item,scale))
ARMOR={'helmet':['SSS','SXS'],'chestplate':['S S','SXS','SSS'],'leggings':['SSS','SXS','S S'],'boots':['S S','SXS']}
WEAPON={
 'shortsword':[' C ',' S ',' R '],
 'longsword':[' C ','CSC',' R '],
 'dagger':['C','R'],
 'axe':['CC ','CR ',' R '],
 'spear':['C','R','R'],
 'scythe':[' CC',' R ',' R '],
 'pickaxe':['CSC',' R ',' R '],
 'sickle':[' CC',' R '],
 'greatsword':['CSC','CHC',' R ']}
def main():
    textures={}
    for species in PALETTES:
        scale=f'{NS}:{species}_scale';claw=f'{NS}:{species}_claw';heart=f'{NS}:{species}_heart';blood=f'{NS}:{species}_blood';eye=f'{NS}:{species}_eye'
        for variant in VARIANTS:
            id=species+variant;asset=f'dragon_armor/{id}'
            dump(A/'equipment'/f'{asset}.json',{'layers':{'humanoid':[{'texture':f'{NS}:{asset}'}],'humanoid_leggings':[{'texture':f'{NS}:{asset}'}]}})
            for leg,layer in [(False,'humanoid'),(True,'humanoid_leggings')]:
                im=texture(species,variant,leg);textures[(species,variant,leg)]=im
                save(im,A/'textures/entity/equipment'/layer/f'{asset}.png')
            dump(D/'tags/item/dragon_repair'/f'{id}.json',{'replace':False,'values':[scale]})
            material={'':'minecraft:iron_ingot','_light':'minecraft:leather','_heavy':'minecraft:netherite_ingot'}[variant]
            for slot,pattern in ARMOR.items():recipe(f'{id}_{slot}',pattern,{'S':scale,'X':material},scale)
        for form,pattern in WEAPON.items():
            materials={'S':scale,'C':claw,'R':'minecraft:stick','H':heart}
            chars=set(''.join(pattern).replace(' ',''));recipe(f'{species}_{form}',pattern,{c:materials[c] for c in sorted(chars)},claw)
        recipe(f'{species}_shield',['SIS','SBS',' S '],{'S':scale,'I':'minecraft:iron_ingot','B':'minecraft:shield'},scale)
        recipe(f'{species}_talisman',[' G ','BHB',' G '],{'G':'minecraft:gold_ingot','B':blood,'H':heart},heart)
        recipe(f'{species}_lens',[' G ','GEG',' G '],{'G':'minecraft:gold_ingot','E':eye},eye)
        recipe(f'{species}_brooch',[' S ','GBG',' S '],{'S':scale,'G':'minecraft:gold_ingot','B':blood},blood)
    # Front-facing offline preview from the actual UV front faces; not a gameplay screenshot.
    W,H=780,930;im=Image.new('RGB',(W,H),'#20232a');dr=ImageDraw.Draw(im)
    try:f=ImageFont.truetype('DejaVuSans.ttf',14);title=ImageFont.truetype('DejaVuSans-Bold.ttf',21)
    except OSError:f=title=ImageFont.load_default()
    dr.text((18,12),'DRAGONKIND  /  FORGED ARMOR',fill='#e7e0d2',font=title)
    for j,label in enumerate(('Standard','Light','Heavy')):dr.text((153+j*210,45),label,fill='#e4d5b6',font=f)
    def part(dest,src,uv,x,y,scale=4):
        U,V,w,h=uv;crop=src.crop((U,V,U+w,V+h)).resize((w*scale,h*scale),Image.Resampling.NEAREST);dest.alpha_composite(crop,(x,y))
    for k,species in enumerate(PALETTES):
        y=70+k*140;dr.text((15,y+56),({'withered':'Darkness','glacial':'Glacial','tempest':'Tempest'}.get(species,species.title())),fill='#e7e0d2',font=f)
        for j,variant in enumerate(VARIANTS):
            base=textures[(species,variant,False)];leg=textures[(species,variant,True)]
            doll=Image.new('RGBA',(64,132));dd=ImageDraw.Draw(doll)
            # neutral silhouette behind openings; exact same underlying figure for comparison
            dd.rectangle((16,0,47,31),fill='#ad9584');dd.rectangle((16,32,47,79),fill='#4b505a')
            dd.rectangle((0,32,15,79),fill='#ad9584');dd.rectangle((48,32,63,79),fill='#ad9584')
            dd.rectangle((16,80,31,127),fill='#4b505a');dd.rectangle((32,80,47,127),fill='#4b505a')
            part(doll,leg,(20,20,8,12),16,32)
            for x in (16,32):part(doll,leg,(4,20,4,12),x,80)
            part(doll,base,(8,8,8,8),16,0);part(doll,base,(20,20,8,12),16,32)
            for x in (0,48):part(doll,base,(44,20,4,12),x,32)
            for x in (16,32):part(doll,base,(4,20,4,12),x,80)
            x=150+j*210; dr.rectangle((x-28,y-3,x+105,y+124),fill='#292f39',outline='#48505a')
            doll=doll.resize((56,115),Image.Resampling.NEAREST);im.paste(doll,(x+8,y+2),doll)
    save(im.quantize(colors=256),ROOT/'docs/art/dragon_armor_preview.png')
    print('18 original equipment sets, 36 textures, 150 crafting recipes and 150 recipe unlocks, 18 repair tags')
if __name__=='__main__':main()
