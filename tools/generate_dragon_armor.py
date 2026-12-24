#!/usr/bin/env python3
"""Dragonkind equipment definitions, survival recipes and the armour preview (Pillow).
The armour itself is drawn by generate_dragonkind_art.py.
Run from repository root. Existing item IDs, item models, armor stats and gear behavior stay intact."""
from pathlib import Path
import json
from PIL import Image, ImageDraw, ImageFont
from dragonkind_style import worn, worn_leggings
ROOT=Path(__file__).resolve().parents[1]
RES=ROOT/'src/main/resources'; NS='eternia_dragonkind'
A=RES/'assets'/NS; D=RES/'data'/NS
SPECIES=('inferno','withered','glacial','tempest','earth','light')
VARIANTS=('', '_light', '_heavy')
SLOTS=['helmet','chestplate','leggings','boots']
FORMS=['shortsword','longsword','dagger','axe','spear','scythe','pickaxe','sickle','greatsword']
def dump(path,obj):
    path.parent.mkdir(parents=True,exist_ok=True);path.write_text(json.dumps(obj,ensure_ascii=False,separators=(',',':'))+'\n')
def save(im,path):
    path.parent.mkdir(parents=True,exist_ok=True);im.save(path,optimize=True)
def texture(species,variant,leggings):
    return (worn_leggings if leggings else worn)(species,variant.strip('_'))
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
    for species in SPECIES:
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
    for k,species in enumerate(SPECIES):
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
