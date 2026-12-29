"""Eternia's technology blocks and items. Generate resources with python tools/generate_science.py."""
import json
from pathlib import Path
from PIL import Image, ImageDraw
r=Path(__file__).resolve().parents[1]/'src/main/resources'
def write(path,v):
    p=r/(path+'.json');p.parent.mkdir(parents=True,exist_ok=True);p.write_text(json.dumps(v,separators=(',',':'))+'\n')
def box(x,y,z,w,h,d,t):
    out={'from':[x,y,z],'to':[x+w,y+h,z+d],'faces':{s:{'texture':'#'+t} for s in ('up','down','north','east','south','west')}}
    if min(x,y,z)<0 or max(x+w,y+h,z+d)>16:   # past the block's edge the default picture coordinates run off the texture
        for f,(a,b) in dict(up=(w,d),down=(w,d),north=(w,h),south=(w,h),east=(d,h),west=(d,h)).items():out['faces'][f]['uv']=[0,0,min(16,a),min(16,b)]
    return out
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
# The cannon points to -z; aim 1 to 3 raise the barrel by 15 degrees each.
def cannon(aim):
    out=[box(3,0,2,10,2,12,'dark'),box(2,2,5,2,6,6,'dark'),box(12,2,5,2,6,6,'dark'),box(1,1,3,1,5,5,'wood'),box(14,1,3,1,5,5,'wood'),box(1,1,9,1,4,4,'wood'),box(14,1,9,1,4,4,'wood')]
    tube=[box(5,5,-4,6,6,18,'stone'),box(4.5,4.5,-5,7,7,2,'metal'),box(4.5,4.5,5,7,7,2,'trim'),box(4.5,4.5,12,7,7,2,'metal'),box(7,7,14,2,2,2,'metal'),box(6.5,6.5,-5.1,3,3,.2,'black')]
    for b in tube:b['rotation']={'origin':[8,8,8],'axis':'x','angle':15*aim}
    return out+tube
hoist=[box(0,13,0,16,3,16,'dark'),box(1,2,3,2,11,10,'wood'),box(13,2,3,2,11,10,'wood'),box(3,5,5,10,6,6,'metal'),box(4,4,4,2,8,8,'trim'),box(10,4,4,2,8,8,'trim'),box(0,6,6,1,4,4,'metal'),box(15,6,6,1,4,4,'metal'),box(7,0,7,2,5,2,'metal'),box(6,6,0,4,4,3,'metal'),box(6,6,13,4,4,3,'metal')]
# The airship is drawn four times this size. It flies towards -z.
airship=[box(3,0,1,10,.5,14,'wood'),box(2.6,.5,1,.5,2.2,14,'dark'),box(12.9,.5,1,.5,2.2,14,'dark'),box(3,.5,.6,10,2.2,.5,'dark'),box(3,.5,14.9,10,2.2,.5,'dark'),box(4.5,.6,-.6,7,1.7,1.3,'wood'),
 box(2.4,2.5,.8,.7,.3,14.4,'trim'),box(12.9,2.5,.8,.7,.3,14.4,'trim'),box(7.2,2.2,7.2,1.6,.9,1.6,'metal'),box(7.5,.5,7.5,1,1.8,1,'stone'),box(9.5,.5,12.2,2.6,1.8,2.4,'wood'),box(9.4,1.7,12.1,2.8,.3,2.6,'dark'),
 box(7.6,1,15.4,.8,.8,1.4,'metal'),box(7.8,-1,16.6,.4,4.8,.3,'trim'),box(5.6,1.2,16.6,4.8,.4,.3,'trim')]
airship+=[box(x,2.5,z,.25,9,.25,'dark') for x in (2.9,12.9) for z in (1.2,14.6)]
for y,h,n in ((9.5,1.2,5),(10.7,1.6,8),(12.3,2.6,11),(14.9,8,13),(22.9,2.8,11),(25.7,2,8),(27.7,1,4)):   # an octagon in layers: height, radius
    k=n*.42
    airship+=[box(8-k,y,8-n,2*k,h,2*n,'sail'),box(8-n,y,8-k,2*n,h,2*k,'sail'),box(8-n*.75,y+.01,8-n*.75,n*1.5,h-.02,n*1.5,'stripe')]
airship+=[box(7.6,28.7,7.6,.8,.6,.8,'gold')]
tex.update(black='minecraft:block/black_concrete',stripe='minecraft:block/red_wool',sail='minecraft:block/white_wool',fire='minecraft:block/orange_concrete')
im=Image.new('RGB',(16,16),'#a9adb2');d=ImageDraw.Draw(im)
d.rectangle([0,0,15,15],outline='#5d6268');d.line([(1,1),(14,1)],fill='#d9dcdf');d.line([(1,1),(1,14)],fill='#d9dcdf');d.line([(2,14),(14,14)],fill='#7c8288');d.line([(14,2),(14,14)],fill='#7c8288')
d.rectangle([5,5,10,10],fill='#7c8288',outline='#5d6268');d.rectangle([6,6,9,9],fill='#c8744f');d.line([(6,6),(9,6)],fill='#eda37f');d.rectangle([7,7,8,8],fill='#3f6f86')
for x,y in ((3,3),(12,3),(3,12),(12,12)):d.point((x,y),fill='#4a4f55');d.point((x-1,y-1),fill='#eef0f2')
p=r/'assets/eternia/textures/block/iron_ward.png';p.parent.mkdir(parents=True,exist_ok=True);im.save(p)
big={'gui':{'rotation':[20,60,0],'scale':[.3]*3},'ground':{'scale':[.2]*3},'fixed':{'rotation':[0,90,0],'scale':[.33]*3},'thirdperson_righthand':{'rotation':[75,45,0],'translation':[0,2.5,0],'scale':[.2]*3},'firstperson_righthand':{'rotation':[0,45,0],'scale':[.2]*3}}
for name,els in (('research_desk',desk),('bar_magnet',magnet),('drive_shaft',shaft),('gearbox',gearbox),('steam_boiler',boiler),('mana_pump',pump),('lathe',lathe),('wind_wheel',wind(0)),('water_wheel',water(0)),('iron_ward',None),('hoist',hoist),('cannon',cannon(0))):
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
for name in ('gearbox','steam_boiler','lathe','iron_ward','hoist'): write('assets/eternia/blockstates/'+name,{'variants':{'':{'model':'eternia:block/'+name}}})
write('assets/eternia/blockstates/drive_shaft',{'variants':{'axis='+k:{'model':'eternia:block/drive_shaft',**v} for k,v in dict(x={'x':90,'y':90},y={},z={'x':90}).items()}})
for name in ('wind_wheel','water_wheel'):
    write('assets/eternia/blockstates/'+name,{'variants':{'axis=%s,turn=%s'%(a,t):{'model':'eternia:block/'+name+('_turned' if t=='true' else ''),**({'y':90} if a=='z' else {})} for a in 'xz' for t in ('false','true')}})
write('data/eternia/recipe/science/research_desk',{'type':'minecraft:crafting_shaped','pattern':['GBC','PPP','P P'],'key':{'G':'minecraft:glass','B':'minecraft:book','C':'minecraft:copper_ingot','P':'#minecraft:planks'},'result':{'id':'eternia:research_desk','count':1}})
write('data/eternia/advancement/recipes/science/research_desk',{'parent':'minecraft:recipes/root','criteria':{'copper':{'trigger':'minecraft:inventory_changed','conditions':{'items':[{'items':'minecraft:copper_ingot'}]}}},'requirements':[['copper']],'rewards':{'recipes':['eternia:science/research_desk']}})
for a in (1,2,3): write('assets/eternia/models/block/cannon_%d'%a,{'parent':'minecraft:block/block','textures':{**tex,'particle':tex['metal']},'elements':cannon(a)})
write('assets/eternia/blockstates/cannon',{'variants':{'aim=%d,facing=%s,powered=%s'%(a,f,p):{'model':'eternia:block/cannon'+('_%d'%a if a else ''),**turn[f]} for a in range(4) for f in ('north','east','south','west') for p in ('false','true')}})
write('assets/eternia/models/block/airship_body',{'textures':tex,'elements':airship})
write('assets/eternia/items/airship_body',{'model':{'type':'minecraft:model','model':'eternia:block/airship_body'}})
# Fast Rail: steel rails on close dark sleepers, drawn from above.
def rail(name,bend):
    im=Image.new('RGBA',(16,16));d=ImageDraw.Draw(im)
    if not bend:
        for y in range(0,16,4):d.rectangle([1,y,14,y+1],fill='#3d2b1f');d.line([(1,y),(14,y)],fill='#5a4030')
        for x in (3,11):d.rectangle([x,0,x+1,15],fill='#7f8790');d.line([(x,0),(x,15)],fill='#dfe6ec')
        for y in range(1,16,4):
            for x in (2,5,10,13):d.point((x,y),fill='#c8744f')
    else:   # joins the south and east sides
        for a in range(0,91,18):
            import math
            c,q=math.cos(math.radians(a)),math.sin(math.radians(a));d.line([(16-2*c,16-2*q),(16-15*c,16-15*q)],fill='#3d2b1f',width=2)
        for n,k in ((4.5,'#7f8790'),(3.6,'#dfe6ec'),(12.5,'#7f8790'),(11.6,'#dfe6ec')):d.arc([16-n,16-n,16+n,16+n],180,270,fill=k)
    im.save(r/('assets/eternia/textures/block/'+name+'.png'))
rail('fast_rail',False);rail('fast_rail_corner',True)
R='eternia:block/fast_rail'
for suffix,parent,t in (('','rail_flat',R),('_corner','rail_curved',R+'_corner'),('_raised_ne','template_rail_raised_ne',R),('_raised_sw','template_rail_raised_sw',R)):
    write('assets/eternia/models/block/fast_rail'+suffix,{'parent':'minecraft:block/'+parent,'textures':{'rail':t}})
shapes=dict(north_south=('',0),east_west=('',90),ascending_east=('_raised_ne',90),ascending_west=('_raised_sw',90),ascending_north=('_raised_ne',0),ascending_south=('_raised_sw',0),south_east=('_corner',0),south_west=('_corner',90),north_west=('_corner',180),north_east=('_corner',270))
write('assets/eternia/blockstates/fast_rail',{'variants':{'shape='+k:{'model':R+m,**({'y':y} if y else {})} for k,(m,y) in shapes.items()}})
write('assets/eternia/models/item/fast_rail',{'parent':'minecraft:item/generated','textures':{'layer0':R}})
write('assets/eternia/items/fast_rail',{'model':{'type':'minecraft:model','model':'eternia:item/fast_rail'}})
write('data/eternia/loot_table/blocks/fast_rail',{'type':'minecraft:block','pools':[{'rolls':1,'condition':{'type':'minecraft:survives_explosion'},'entries':[{'type':'minecraft:item','name':'eternia:fast_rail'}]}]})
def canvas(name):
    im=Image.new('RGBA',(16,16));return im,ImageDraw.Draw(im),name
def save(c,held=False):
    im,_,name=c;p=r/('assets/eternia/textures/item/'+name+'.png');im.save(p)
    write('assets/eternia/models/item/'+name,{'parent':'minecraft:item/'+('handheld' if held else 'generated'),'textures':{'layer0':'eternia:item/'+name}})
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
def shot(name,base,light,dark,spots):
    c=canvas(name);d=c[1]
    for x,y,n in spots:d.ellipse([x-n,y-n,x+n,y+n],fill=base,outline=O);d.arc([x-n+1,y-n+1,x+n-1,y+n-1],160,290,fill=light);d.arc([x-n+1,y-n+1,x+n-1,y+n-1],340,110,fill=dark)
    save(c)
three=((5,10,3),(11,11,3),(8,5,3))
shot('iron_shot','#a9adb2','#eef0f2','#6c7278',three);shot('copper_shot','#c8744f','#f0b08d','#8d4730',three);shot('cannonball','#4a4e54','#9aa0a6','#2c2f33',((8,8,6),))
c=canvas('iron_bolt');d=c[1];d.line([(4,12),(11,5)],fill=O,width=3);d.line([(4,12),(11,5)],fill='#8a5a35');d.polygon([(10,2),(14,1),(13,6)],fill='#c9ced3',outline=O);d.line([(2,10),(4,12)],fill='#b03a2e');d.line([(4,12),(6,14)],fill='#b03a2e');save(c)
c=canvas('repeating_crossbow');d=c[1]
d.line([(3,13),(11,5)],fill=O,width=5);d.line([(3,13),(11,5)],fill='#8a5a35',width=3);d.line([(3,12),(10,5)],fill='#b98250')
d.line([(4,3),(9,2),(14,7),(13,12)],fill=O,width=3);d.line([(4,3),(9,2),(14,7),(13,12)],fill='#a9adb2');d.line([(4,3),(13,12)],fill='#e8e4d8')
d.rectangle([4,5,8,9],fill='#c8744f',outline=O);d.line([(5,6),(7,6)],fill='#f0b08d');d.line([(8,11),(11,14)],fill=O,width=2);d.point((11,14),fill='#c8744f');save(c,True)
c=canvas('rifle');d=c[1]
d.line([(5,10),(14,1)],fill=O,width=4);d.line([(5,10),(14,1)],fill='#7f8790',width=2);d.line([(5,9),(13,1)],fill='#dfe3e6')
d.polygon([(1,12),(5,8),(8,9),(4,15),(1,15)],fill='#8a5a35',outline=O);d.line([(3,12),(5,10)],fill='#b98250');d.line([(8,9),(10,7)],fill='#8a5a35');d.rectangle([6,7,7,8],fill='#c8744f');d.point((8,11),fill=O);d.point((7,11),fill='#c8744f');save(c,True)
c=canvas('airship');d=c[1]
d.ellipse([1,0,14,10],fill='#efe9dc',outline=O);d.rectangle([6,1,9,9],fill='#b03a2e');d.arc([2,1,13,9],150,280,fill='#ffffff');d.line([(4,9),(5,12)],fill=O);d.line([(11,9),(10,12)],fill=O)
d.rectangle([4,12,11,15],fill=O);d.rectangle([5,12,10,14],fill='#8a5a35');d.line([(5,12),(10,12)],fill='#b98250');save(c)
lang=r/'assets/eternia/lang/en_us.json';s=lang.read_text()
for k,v in {'block.eternia.research_desk':'Research Desk','block.eternia.bar_magnet':'Bar Magnet','block.eternia.drive_shaft':'Drive Shaft','block.eternia.gearbox':'Gearbox','block.eternia.wind_wheel':'Wind Wheel','block.eternia.water_wheel':'Water Wheel','block.eternia.steam_boiler':'Steam Boiler','block.eternia.mana_pump':'Mana Pump','block.eternia.lathe':'Lathe','block.eternia.iron_ward':'Iron Ward','block.eternia.hoist':'Hoist','block.eternia.cannon':'Cannon','block.eternia.fast_rail':'Fast Rail','item.eternia.repeating_crossbow':'Repeating Crossbow','item.eternia.iron_bolt':'Iron Bolt','item.eternia.rifle':'Rifle','item.eternia.iron_shot':'Iron Shot','item.eternia.copper_shot':'Copper Shot','item.eternia.cannonball':'Cannonball','item.eternia.airship':'Airship','entity.eternia.airship':'Airship','item.eternia.machine_parts':'Machine Parts','item.eternia.scholars_lens':'Scholar’s Lens','item.eternia.mana_gauge':'Mana Gauge','itemGroup.eternia.science':'Eternia Science'}.items():
    if '"'+k+'"' not in s:s=s.replace('{\n','{\n  "'+k+'": "'+v+'",\n',1)
lang.write_text(s);json.loads(s)
for tool,name in [('axe',n) for n in ('research_desk','gearbox','wind_wheel','water_wheel')]+[('pickaxe',n) for n in ('bar_magnet','drive_shaft','steam_boiler','mana_pump','lathe','iron_ward','hoist','cannon','fast_rail')]:
    p=r/('data/minecraft/tags/block/mineable/'+tool+'.json');t=json.loads(p.read_text()) if p.exists() else {'values':[]}
    if 'eternia:'+name not in t['values']:t['values'].append('eternia:'+name)
    p.write_text(json.dumps(t,indent=2)+'\n')
for where in ('block','item'):
    p=r/('data/minecraft/tags/'+where+'/rails.json');t=json.loads(p.read_text()) if p.exists() else {'values':[]}
    if 'eternia:fast_rail' not in t['values']:t['values'].append('eternia:fast_rail')
    p.parent.mkdir(parents=True,exist_ok=True);p.write_text(json.dumps(t,indent=2)+'\n')
