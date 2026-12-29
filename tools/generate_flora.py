#!/usr/bin/env python3
"""Original 16px flora for Eternia. Regenerate plant assets deterministically."""
from pathlib import Path
from PIL import Image, ImageDraw
import json
ROOT = Path(__file__).resolve().parents[1] / 'src/main/resources'
A = ROOT/'assets/eternia'
D = ROOT/'data/eternia'

def dump(path, data):
    path.parent.mkdir(parents=True, exist_ok=True)
    path.write_text(json.dumps(data, indent=2, ensure_ascii=False)+'\n')

# Tones chosen for the native plant silhouettes; dark outline, midtone, highlight.
PLANTS = {
 'sunpetal': ('Sunpetal', 'yellow', [(116,65,30),(232,161,45),(255,226,108)], '#f4ca62'),
 'frostbell': ('Frostbell','light_blue', [(46,76,105),(104,183,207),(218,245,250)], '#bce5ef'),
 'rainreed': ('Rainreed','green', [(34,78,52),(80,136,73),(166,195,104)], '#84b761'),
 'emberbloom': ('Emberbloom','orange', [(112,44,34),(210,83,41),(253,171,64)], '#ed844b'),
 'moonwort': ('Moonwort','purple', [(72,48,80),(142,91,161),(212,181,226)], '#c49bcf'),
 'silverfern': ('Silverfern','light_gray', [(43,78,68),(100,147,131),(188,211,187)], '#a9c5b5'),
}
def sprite(k, colors):
    im=Image.new('RGBA',(16,16)); d=ImageDraw.Draw(im)
    dark,mid,light=colors
    stem=(47,91,47); stemlit=(100,146,72)
    def line(points,c,width=1): d.line(points,fill=c,width=width)
    line([(7,15),(7,10),(8,6),(8,4)],stem,2);line([(8,14),(8,9),(9,6)],stemlit)
    d.polygon([(7,12),(4,9),(1,9),(3,12),(6,13)],fill=(40,71,43))
    line([(2,10),(4,11),(6,12)],stemlit)
    d.polygon([(8,11),(11,8),(14,7),(13,10),(10,12)],fill=(55,98,48))
    line([(9,11),(12,9)],stemlit)
    if k=='sunpetal':
        d.polygon([(5,1),(7,0),(9,1),(11,0),(13,3),(12,6),(9,7),(6,6),(3,5),(3,2)],fill=dark)
        for x,y in [(5,2),(7,1),(10,2),(11,4),(7,5),(5,4)]:
            d.rectangle((x,y,x+1,y+1),fill=mid)
        d.point((6,2),fill=light);d.point((10,3),fill=light)
        d.rectangle((7,3,9,4),fill=(131,77,37));d.point((8,3),fill=(198,126,41))
    elif k=='frostbell':
        line([(8,3),(6,3),(5,5)],stemlit);line([(8,4),(11,4),(12,6)],stem)
        for x,y in [(2,4),(9,6)]:
            d.polygon([(x+1,y),(x+3,y),(x+4,y+2),(x+4,y+4),(x,y+4),(x,y+2)],fill=dark)
            d.rectangle((x+1,y+1,x+3,y+3),fill=mid)
            line([(x+1,y+1),(x+1,y+3)],light);d.point((x+2,y+4),fill=light)
    elif k=='rainreed':
        for pts in [[(5,15),(3,8),(3,2)],[(8,15),(8,6),(7,0)],[(11,15),(12,8),(14,3)]]:
            line(pts,dark,2);line([(x+1,y) for x,y in pts],mid)
        for x,y in [(3,2),(7,1),(13,3)]:
            d.rectangle((x,y,x+1,y+3),fill=(115,96,59));d.point((x,y),fill=light)
    elif k=='emberbloom':
        for x,y in [(3,4),(7,0),(11,4)]:
            d.polygon([(x,y+4),(x-1,y+2),(x,y),(x+1,y+2),(x+3,y+1),(x+3,y+4),(x+1,y+5)],fill=dark)
            line([(x+1,y+1),(x+1,y+4),(x+2,y+3)],mid,2);d.point((x+1,y+1),fill=light)
        line([(7,7),(8,3)],stemlit)
    elif k=='moonwort':
        for x,y in [(5,1),(9,4),(3,7)]:
            d.polygon([(x,y),(x+3,y),(x+4,y+2),(x+2,y+4),(x,y+3),(x-1,y+1)],fill=dark)
            d.rectangle((x,y+1,x+2,y+2),fill=mid);d.point((x+1,y),fill=light);d.point((x+3,y+2),fill=light)
    else:
        im=Image.new('RGBA',(16,16));d=ImageDraw.Draw(im)
        line([(8,15),(7,11),(8,7),(8,2)],dark,2)
        for x,y in [(7,12),(7,9),(8,6),(8,3)]:
            for sign in [-1,1]:
                length=5 if y>5 else 3
                pts=[(x,y),(x+sign*length,y-3),(x+sign*(length-1),y),(x+sign*2,y+1)]
                d.polygon(pts,fill=mid);line([(x,y),(x+sign*(length-1),y-2)],light)
        d.point((8,1),fill=light)
    return im

for k,(name,dye,colors,glow) in PLANTS.items():
    mature=sprite(k,colors)
    for stage in range(3):
        path=A/'textures/block/flora'/f'{k}_{stage}.png';path.parent.mkdir(parents=True,exist_ok=True)
        if stage==2: image=mature
        else:
            size=(7,6) if stage==0 else (11,11)
            image=Image.new('RGBA',(16,16))
            image.alpha_composite(mature.resize(size,Image.Resampling.NEAREST),((16-size[0])//2,16-size[1]))
        image.save(path)
        dump(A/'models/block/flora'/f'{k}_{stage}.json',{'parent':'minecraft:block/cross','render_type':'minecraft:cutout','textures':{'cross':f'eternia:block/flora/{k}_{stage}'}})
    dump(A/'blockstates'/f'{k}.json',{'variants':{f'age={i}':{'model':f'eternia:block/flora/{k}_{i}'} for i in range(3)}})
    dump(A/'models/item'/f'{k}.json',{'parent':'minecraft:item/generated','textures':{'layer0':f'eternia:block/flora/{k}_2'}})
    dump(A/'items'/f'{k}.json',{'model':{'type':'minecraft:model','model':f'eternia:item/{k}'}})
    dump(D/'loot_table/blocks'/f'{k}.json',{'type':'minecraft:block','pools':[{'rolls':1,'entries':[{'type':'minecraft:item','name':f'eternia:{k}'}],'condition':{'type':'minecraft:all_of','terms':[{'type':'minecraft:block_state_property','block':f'eternia:{k}','properties':{'age':'2'}},{'type':'minecraft:survives_explosion'}]}}]})
    dump(D/'recipe/flora'/f'{k}_dye.json',{'type':'minecraft:crafting_shapeless','ingredients':[f'eternia:{k}'],'result':{'id':f'minecraft:{dye}_dye','count':2}})
    dump(D/'advancement/recipes/flora'/f'{k}_dye.json',{'parent':'minecraft:recipes/root','criteria':{'has_plant':{'trigger':'minecraft:inventory_changed','conditions':{'items':[{'items':f'eternia:{k}'}]}}},'rewards':{'recipes':[f'eternia:flora/{k}_dye']}})
    # Native plant entries must precede broad tags so stages remain meaningful.
    # update registry and language separately, preserving all previous definitions.
