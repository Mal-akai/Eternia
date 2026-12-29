"""Eternia's technology blocks and items. Generate resources with python tools/generate_science.py."""
import json
from pathlib import Path
from PIL import Image, ImageDraw
r=Path(__file__).resolve().parents[1]/'src/main/resources'
def write(path,v):
    p=r/(path+'.json');p.parent.mkdir(parents=True,exist_ok=True);p.write_text(json.dumps(v,separators=(',',':'))+'\n')
def box(x,y,z,w,h,d,t):
    return {'from':[x,y,z],'to':[x+w,y+h,z+d],'faces':{s:{'texture':'#'+t} for s in ('up','down','north','east','south','west')}}
tex=dict(particle='spruce_planks',wood='spruce_planks',dark='dark_oak_planks',metal='iron_block',trim='cut_copper',red='red_concrete',white='white_concrete',paper='birch_planks',glass='light_blue_concrete',gold='gold_block',stone='polished_blackstone')
tex={k:'minecraft:block/'+v for k,v in tex.items()}
desk=[box(x,0,z,2,11,2,'dark') for x in (1,13) for z in (1,13)]+[box(0,11,0,16,2,16,'wood'),box(1,8,2,14,3,12,'dark'),
 box(1.5,13,6,6,.5,8,'paper'),box(2,13.5,6.5,5,.2,3,'white'),            # open notes
 box(10,13,9,4,1,4,'stone'),box(11.5,14,10.5,1,6,1,'trim'),box(9,19.5,10,4,1,2,'trim'),box(9.5,17.5,10.25,1.5,2,1.5,'glass'),   # a microscope
 box(9,13,2,5,1,2,'red'),box(9,13,2,2.5,1.01,2,'white'),                 # a small magnet
 box(2,13,2,3,1.5,3,'trim'),box(3,14.5,3,1,1.5,1,'gold')]
# North (red, +) points to -z, as an unrotated facing=north block does.
magnet=[box(4,4,0,8,8,8,'red'),box(4,4,8,8,8,8,'white'),box(3,3,6.5,10,10,3,'metal'),
 box(7.5,6,-.05,1,4,.1,'white'),box(6,7.5,-.06,4,1,.1,'white'),box(6,7.5,15.95,4,1,.1,'stone')]
def spin(b,angle):b['rotation']={'origin':[8,8,8],'axis':'x','angle':angle};return b
def wind(turn):   # axle along x; reaches a block out on every side
    out=[box(0,6.5,6.5,16,3,3,'dark'),box(5,5,5,6,6,6,'metal')]
    for i in range(4):
        a=i*90+turn;a=a-360 if a>180 else a
        out+=[spin(box(7.2,8,7.2,1.6,23,1.6,'dark'),a),spin(box(7.6,13,8.8,.8,17,6,'sail'),a)]
    return out
def water(turn):
    out=[box(0,6,6,16,4,4,'dark'),box(3,5,5,10,6,6,'metal')]
    for i in range(8):
        a=i*45+turn;a=a-360 if a>180 else a
        out+=[spin(box(7,8,7.25,2,17,1.5,'wood'),a),spin(box(2,22,7,12,9,1.5,'dark'),a)]+[spin(box(x,23,-.6,1.5,2,17.2,'wood'),a) for x in (2.5,12)]
    return out
shaft=[box(6,0,6,4,16,4,'metal'),box(5.5,2,5.5,5,2,5,'trim'),box(5.5,12,5.5,5,2,5,'trim')]
gearbox=[box(1,1,1,14,14,14,'wood')]+[box(x,y,0,2,2,16,'dark') for x in (0,14) for y in (0,14)]+[box(x,0,z,2,16,2,'dark') for x in (0,14) for z in (0,14)]+[box(0,y,z,16,2,2,'dark') for y in (0,14) for z in (0,14)]+[
 box(5,5,-.0,6,6,16,'trim'),box(0,5,5,16,6,6,'trim'),box(5,0,5,6,16,6,'trim')]
boiler=[box(1,0,1,14,3,14,'stone'),box(2,3,2,12,10,12,'trim'),box(1.5,5,1.5,13,1,13,'metal'),box(1.5,10,1.5,13,1,13,'metal'),box(4,13,4,8,1,8,'metal'),box(9,14,9,3,2,3,'stone'),
 box(5,14,5,1,2,1,'metal'),box(4,15,5,3,.6,1,'red'),box(5,5.8,1,6,4.4,.6,'white'),box(7.6,7,.9,.8,2.4,.2,'red'),box(5,.5,.8,6,2,.4,'fire'),box(0,6,6,16,4,4,'metal')]
# The pump pushes to -z (north), its red end.
pump=[box(4,4,0,8,8,4,'red'),box(4,4,12,8,8,4,'white'),box(3,3,4,10,10,8,'trim'),box(2,2,7,12,12,2,'metal'),box(7,0,7,2,16,2,'dark'),box(0,7,7,16,2,2,'dark')]
lathe=[box(0,0,0,16,4,16,'stone'),box(1,4,2,4,8,12,'metal'),box(12,4,4,3,8,8,'metal'),box(5,7,7,7,2,2,'gold'),box(6,4,3,4,3,3,'trim'),box(7.5,6.5,4.5,1,1.5,3,'metal'),
 box(0,14,0,16,2,16,'stone'),box(0,4,14,1,10,2,'dark'),box(15,4,14,1,10,2,'dark'),box(0,4,0,1,10,1,'dark'),box(15,4,0,1,10,1,'dark'),box(0,7,7,1,2,2,'dark'),box(6.5,12,6.5,3,2,3,'trim')]
tex.update(sail='minecraft:block/white_wool',fire='minecraft:block/orange_concrete')
im=Image.new('RGB',(16,16),'#a9adb2');d=ImageDraw.Draw(im)
d.rectangle([0,0,15,15],outline='#5d6268');d.line([(1,1),(14,1)],fill='#d9dcdf');d.line([(1,1),(1,14)],fill='#d9dcdf');d.line([(2,14),(14,14)],fill='#7c8288');d.line([(14,2),(14,14)],fill='#7c8288')
d.rectangle([5,5,10,10],fill='#7c8288',outline='#5d6268');d.rectangle([6,6,9,9],fill='#c8744f');d.line([(6,6),(9,6)],fill='#eda37f');d.rectangle([7,7,8,8],fill='#3f6f86')
for x,y in ((3,3),(12,3),(3,12),(12,12)):d.point((x,y),fill='#4a4f55');d.point((x-1,y-1),fill='#eef0f2')
p=r/'assets/eternia/textures/block/iron_ward.png';p.parent.mkdir(parents=True,exist_ok=True);im.save(p)
big={'gui':{'rotation':[20,60,0],'scale':[.3]*3},'ground':{'scale':[.2]*3},'fixed':{'rotation':[0,90,0],'scale':[.33]*3},'thirdperson_righthand':{'rotation':[75,45,0],'translation':[0,2.5,0],'scale':[.2]*3},'firstperson_righthand':{'rotation':[0,45,0],'scale':[.2]*3}}
for name,els in (('research_desk',desk),('bar_magnet',magnet),('drive_shaft',shaft),('gearbox',gearbox),('steam_boiler',boiler),('mana_pump',pump),('lathe',lathe),('wind_wheel',wind(0)),('water_wheel',water(0)),('iron_ward',None)):
    b='eternia:block/'+name
    if els is None: write('assets/eternia/models/block/'+name,{'parent':'minecraft:block/cube_all','textures':{'all':b}})
    else:
        base={'parent':'minecraft:block/block','textures':tex if name in ('research_desk','gearbox','wind_wheel','water_wheel') else {**tex,'particle':tex['metal']}}
        write('assets/eternia/models/block/'+name,{**base,**({'display':big} if 'wheel' in name else {}),'elements':els})
        if 'wheel' in name: write('assets/eternia/models/block/'+name+'_turned',{**base,'elements':wind(45) if name=='wind_wheel' else water(22.5)})
    write('assets/eternia/items/'+name,{'model':{'type':'minecraft:model','model':b}})
    write('data/eternia/loot_table/blocks/'+name,{'type':'minecraft:block','pools':[{'rolls':1,'condition':{'type':'minecraft:survives_explosion'},'entries':[{'type':'minecraft:item','name':'eternia:'+name}]}]})
write('assets/eternia/blockstates/research_desk',{'variants':{'':{'model':'eternia:block/research_desk'}}})
turn=dict(north={},east={'y':90},south={'y':180},west={'y':270},up={'x':270},down={'x':90})
for name in ('bar_magnet','mana_pump'): write('assets/eternia/blockstates/'+name,{'variants':{'facing='+k:{'model':'eternia:block/'+name,**v} for k,v in turn.items()}})
for name in ('gearbox','steam_boiler','lathe','iron_ward'): write('assets/eternia/blockstates/'+name,{'variants':{'':{'model':'eternia:block/'+name}}})
write('assets/eternia/blockstates/drive_shaft',{'variants':{'axis='+k:{'model':'eternia:block/drive_shaft',**v} for k,v in dict(x={'x':90,'y':90},y={},z={'x':90}).items()}})
for name in ('wind_wheel','water_wheel'):
    write('assets/eternia/blockstates/'+name,{'variants':{'axis=%s,turn=%s'%(a,t):{'model':'eternia:block/'+name+('_turned' if t=='true' else ''),**({'y':90} if a=='z' else {})} for a in 'xz' for t in ('false','true')}})
write('data/eternia/recipe/science/research_desk',{'type':'minecraft:crafting_shaped','pattern':['GBC','PPP','P P'],'key':{'G':'minecraft:glass','B':'minecraft:book','C':'minecraft:copper_ingot','P':'#minecraft:planks'},'result':{'id':'eternia:research_desk','count':1}})
write('data/eternia/advancement/recipes/science/research_desk',{'parent':'minecraft:recipes/root','criteria':{'copper':{'trigger':'minecraft:inventory_changed','conditions':{'items':[{'items':'minecraft:copper_ingot'}]}}},'requirements':[['copper']],'rewards':{'recipes':['eternia:science/research_desk']}})
def canvas(name):
    im=Image.new('RGBA',(16,16));return im,ImageDraw.Draw(im),name
def save(c):
    im,_,name=c;p=r/('assets/eternia/textures/item/'+name+'.png');im.save(p)
    write('assets/eternia/models/item/'+name,{'parent':'minecraft:item/generated','textures':{'layer0':'eternia:item/'+name}})
    write('assets/eternia/items/'+name,{'model':{'type':'minecraft:model','model':'eternia:item/'+name}})
O='#241c1a'
def gear(d,x,y,n,base,light,dark):   # n: radius
    for a,b in ((-n-1,0),(n+1,0),(0,-n-1),(0,n+1),(-n+1,-n+1),(n-1,n-1),(-n+1,n-1),(n-1,-n+1)):d.rectangle([x+a-1,y+b-1,x+a+1,y+b+1],fill=O)
    d.ellipse([x-n-1,y-n-1,x+n+1,y+n+1],fill=O)
    for a,b in ((-n-1,0),(n+1,0),(0,-n-1),(0,n+1)):d.point((x+a,y+b),fill=light if a+b<0 else dark)
    d.ellipse([x-n,y-n,x+n,y+n],fill=base);d.arc([x-n,y-n,x+n,y+n],150,300,fill=light);d.arc([x-n,y-n,x+n,y+n],330,120,fill=dark)
    d.rectangle([x-1,y-1,x+1,y+1],fill=dark);d.point((x,y),fill=O)
c=canvas('machine_parts');gear(c[1],10,5,3,'#b9bcc0','#e8eaec','#7d8186');gear(c[1],5,10,3,'#c8744f','#eda37f','#8d4730');save(c)
c=canvas('scholars_lens');d=c[1]
d.line([(9,9),(14,14)],fill=O,width=4);d.line([(10,10),(13,13)],fill='#8a5a35',width=2);d.point((11,10),fill='#c08a55')
d.ellipse([0,0,11,11],fill=O);d.ellipse([1,1,10,10],fill='#c8744f');d.arc([1,1,10,10],150,300,fill='#f0b08d');d.ellipse([3,3,8,8],fill='#8fd3ea')
d.line([(4,6),(6,4)],fill='#eafcff');d.point((7,7),fill='#5ba7c6');save(c)
c=canvas('mana_gauge');d=c[1]
d.rectangle([6,0,9,2],fill=O);d.rectangle([7,1,8,2],fill='#c8744f')
d.ellipse([1,2,14,15],fill=O);d.ellipse([2,3,13,14],fill='#9aa0a6');d.arc([2,3,13,14],150,300,fill='#e4e8ec');d.ellipse([4,5,11,12],fill='#17303c')
for x,y in ((5,8),(6,6),(8,5),(10,7),(10,9)):d.point((x,y),fill='#6fd6ff')
d.line([(7,9),(9,7)],fill='#ff6a55');d.point((7,9),fill='#ffffff');save(c)
lang=r/'assets/eternia/lang/en_us.json';s=lang.read_text()
for k,v in {'block.eternia.research_desk':'Research Desk','block.eternia.bar_magnet':'Bar Magnet','block.eternia.drive_shaft':'Drive Shaft','block.eternia.gearbox':'Gearbox','block.eternia.wind_wheel':'Wind Wheel','block.eternia.water_wheel':'Water Wheel','block.eternia.steam_boiler':'Steam Boiler','block.eternia.mana_pump':'Mana Pump','block.eternia.lathe':'Lathe','block.eternia.iron_ward':'Iron Ward','item.eternia.machine_parts':'Machine Parts','item.eternia.scholars_lens':'Scholar’s Lens','item.eternia.mana_gauge':'Mana Gauge','itemGroup.eternia.science':'Eternia Science'}.items():
    if '"'+k+'"' not in s:s=s.replace('{\n','{\n  "'+k+'": "'+v+'",\n',1)
lang.write_text(s);json.loads(s)
for tool,name in [('axe',n) for n in ('research_desk','gearbox','wind_wheel','water_wheel')]+[('pickaxe',n) for n in ('bar_magnet','drive_shaft','steam_boiler','mana_pump','lathe','iron_ward')]:
    p=r/('data/minecraft/tags/block/mineable/'+tool+'.json');t=json.loads(p.read_text()) if p.exists() else {'values':[]}
    if 'eternia:'+name not in t['values']:t['values'].append('eternia:'+name)
    p.write_text(json.dumps(t,indent=2)+'\n')
