"""Eternia workshop blocks. Generate resources with python tools/smith_stations.py."""
import json
from pathlib import Path
r=Path(__file__).resolve().parents[1]/'src/main/resources'
def write(path,value):
    p=r/(path+'.json')
    p.parent.mkdir(parents=True,exist_ok=True)
    p.write_text(json.dumps(value,separators=(',',':')).replace('},{"from"', '},\n{"from"')+'\n')
def box(x,y,z,w,h,d,t):
    elements.append(dict(zip(('from','to','faces'),([x,y,z],[x+w,y+h,z+d],{side:{'texture':'#'+t} for side in ('up','down','north','east','south','west')}))))
def rim(y,t):
    for a in (0,14):
        box(a,y,0,2,2,16,t)
        box(2,y,a,12,2,2,t)
stations={
'smeltery':('Smeltery','blast_furnace','bricks'),
'alloy_crucible':('Alloy Crucible','cauldron','copper_ingot'),
'casting_table':('Casting Table','smooth_stone','gold_ingot'),
'smith_forge':('Smith’s Forge','furnace','iron_ingot'),
'smith_anvil':('Smith’s Anvil','anvil','copper_ingot'),
'quench_basin':('Quench Basin','cauldron','blue_dye'),
'finishing_wheel':('Finishing Wheel','grindstone','flint'),
'assembly_table':('Assembly Table','crafting_table','iron_ingot'),
'engraving_table':('Engraving Table','enchanting_table','amethyst_shard'),
'dismantling_table':('Dismantling Table','shears','flint'),
'power_hammer':('Power Hammer','piston','redstone_block')}
lang=r/'assets/eternia/lang/en_us.json'
s=lang.read_text()
mine=r/'data/minecraft/tags/block/mineable/pickaxe.json'
tags=json.loads(mine.read_text())
for key,(title,center,trim) in stations.items():
    name='eternia:'+key
    block='eternia:block/'+key
    if name not in tags['values']:tags['values'].append(name)
    if '"block.eternia.'+key+'"' not in s:s=s.replace('{\n','{\n  "block.eternia.'+key+'": "'+title+'",\n',1)
    write('data/eternia/recipe/workshop/'+key,{'type':'minecraft:crafting_shaped','pattern':[' A ','ICI','P P'],'key':{'A':'minecraft:'+trim,'C':'minecraft:'+center,'I':'minecraft:iron_ingot','P':'#minecraft:planks'},'result':{'id':name,'count':1}})
    write('data/eternia/advancement/recipes/workshop/'+key,{'parent':'minecraft:recipes/root','criteria':{'iron':{'trigger':'minecraft:inventory_changed','conditions':{'items':[{'items':'minecraft:iron_ingot'}]}}},'requirements':[['iron']],'rewards':{'recipes':['eternia:workshop/'+key]}})
    write('data/eternia/loot_table/blocks/'+key,{'type':'minecraft:block','pools':[{'rolls':1,'condition':{'type':'minecraft:survives_explosion'},'entries':[{'type':'minecraft:item','name':name}]}]})
    write('assets/eternia/blockstates/'+key,{'variants':{'':{'model':block}}})
    write('assets/eternia/items/'+key,{'model':{'type':'minecraft:model','model':block}})
    tex={k:'minecraft:block/'+v for k,v in dict(particle='deepslate_tiles',stone='deepslate_tiles',dark='polished_blackstone',metal='iron_block',trim='cut_copper',wood='spruce_planks',hot='magma',water='blue_ice',spark='amethyst_block',gold='gold_block',red='redstone_block',silver='smooth_stone').items()}
    elements=[]
    box(0,0,0,16,2,16,'dark')
    for a in (1,12):
        for b in (1,12):box(a,2,b,3,9,3,'wood')
    box(1,3,1,14,1,14,'trim')
    if key in ('alloy_crucible','quench_basin'):
        box(0,4,0,16,8,16,'stone' if key=='alloy_crucible' else 'wood')
        rim(12,'dark');rim(14,'trim' if key=='alloy_crucible' else 'metal')
        box(2,12,2,12,2,12,'hot' if key=='alloy_crucible' else 'water')
    elif key in ('smith_forge','smeltery'):
        box(0,2,0,16,12,16,'stone')
        for z in (-.05,15.95):
            box(3,4,z,10,8,.1,'dark');box(4,5,z-.03,8,3,.16,'hot')
            if key=='smeltery':
                for i in range(5,13,2):box(i,5,z-.08,.7,6,.25,'metal')
        rim(14,'trim');box(2,14,2,12,1,12,'dark')
        box(5,15,5,6,1,6,'hot' if key=='smith_forge' else 'metal')
    else:
        box(0,8,0,16,2,16,'wood');box(0,10,0,16,1,16,'trim')
        if key=='smith_anvil':
            box(4,11,3,8,3,10,'dark');box(0,14,2,16,2,12,'metal')
        elif key=='finishing_wheel':
            for i in range(3):box(3+i,12-i/2,5,10-i*2,3+i/2,6,'silver')
            box(7,12,2,2,2,12,'dark')
        elif key=='power_hammer':
            box(1,11,1,14,1,14,'metal');box(4,12,4,8,2,8,'dark');box(5,14,5,6,2,6,'red')
        elif key=='engraving_table':
            box(1,11,1,14,2,14,'dark');box(3,13,3,10,1,10,'gold');box(4,14,4,8,1,8,'spark')
        elif key=='casting_table':
            box(0,11,0,16,2,16,'silver');box(2,13,4,12,1,8,'dark');box(3,14,6,10,1,4,'gold')
        elif key=='dismantling_table':
            for a in (1,11):box(a,11,3,4,4,10,'dark')
            box(5,11,6,6,2,4,'metal')
        else:
            for i in range(4):box(4*i,11,0,3.9,2,16,'wood')
            box(2,13,3,12,1,2,'metal');box(3,13,7,2,1,6,'gold')
    write('assets/eternia/models/block/'+key,{'parent':'minecraft:block/block','textures':tex,'elements':elements})
lang.write_text(s)
mine.write_text(json.dumps(tags,indent=2)+'\n')
