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
# ---- Age 3. The generator and the electromagnet have the bar magnet's poles: north (red) to -z.
def about(b,axis,angle,o=(8,8,8)):b['rotation']={'origin':list(o),'axis':axis,'angle':angle};return b
generator=[box(1,0,2,14,2,12,'stone'),box(3,3,3,10,10,10,'metal'),box(2.5,2.5,4.5,11,11,1.5,'wire'),box(2.5,2.5,7.25,11,11,1.5,'wire'),box(2.5,2.5,10,11,11,1.5,'wire'),
 box(4.5,4.5,0,7,7,3,'red'),box(4.5,4.5,13,7,7,3,'white'),box(0,6,6,16,4,4,'metal'),box(6,13,6,4,3,4,'trim'),box(6,0,6,4,3,4,'dark')]
electromagnet=[box(4.5,4.5,0,7,7,1.5,'red'),box(4.5,4.5,14.5,7,7,1.5,'white'),box(5.5,5.5,1.5,5,5,13,'metal'),box(2.5,2.5,1.5,11,11,1,'dark'),box(2.5,2.5,13.5,11,11,1,'dark')]+[box(3+.4*(i%2),3+.4*(i%2),2.5+i*1.1,10-.8*(i%2),10-.8*(i%2),1.1,'wire') for i in range(10)]
refinery=[box(0,0,0,16,3,16,'stone'),box(1,3,1,14,8,14,'glass'),box(.5,3,.5,1.5,9,1.5,'metal'),box(14,3,.5,1.5,9,1.5,'metal'),box(.5,3,14,1.5,9,1.5,'metal'),box(14,3,14,1.5,9,1.5,'metal'),
 box(0,11,0,16,2,16,'metal'),box(5,13,5,6,3,6,'trim'),box(3,4,.8,1.5,8,.4,'gold'),box(11.5,4,.8,1.5,8,.4,'trim'),box(6,4,.8,4,3,.5,'red'),box(6.5,4.5,.7,3,2,.3,'black')]+[box(x,12.9,z,1.5,1.6,1.5,'wire') for x in (2,12.5) for z in (2,12.5)]
coil=[box(1,0,1,14,2,14,'stone'),box(3,2,3,10,2,10,'dark'),box(6,4,6,4,14,4,'white')]+[box(5.4,4.6+i*1.5,5.4,5.2,.9,5.2,'wire') for i in range(9)]+[
 box(4,18.5,4,8,3,8,'metal'),box(2.5,19,5,11,2,6,'metal'),box(5,19,2.5,6,2,11,'metal'),box(7,21.5,7,2,3,2,'trim')]
def wheel(x,y,z,n,w,t='black'):   # an octagon of three slabs on an axle along x, n across the radius
    k=n*.41
    return [box(x,y-k,z-n,w,2*k,2*n,t),box(x,y-n,z-k,w,2*n,2*k,t),box(x+.01,y-n*.75,z-n*.75,w-.02,n*1.5,n*1.5,t),box(x-.12,y-n*.45,z-n*.45,w+.24,n*.9,n*.9,'metal')]
car=[box(2.5,1.6,-4,11,1,24,'dark'),box(3.5,2.6,-4,9,3.6,8,'paint'),box(3.9,6.2,-3.6,8.2,.6,7.6,'paint'),box(4,2.8,-4.6,8,3.2,.7,'metal')]+[box(4.6+i*1.4,3,-4.75,.5,2.8,.2,'black') for i in range(5)]+[
 box(2.2,4,-4.8,1.8,1.8,1.4,'metal'),box(12,4,-4.8,1.8,1.8,1.4,'metal'),box(2.5,4.3,-5,1.2,1.2,.3,'gold'),box(12.3,4.3,-5,1.2,1.2,.3,'gold'),
 box(1.6,2.6,4,1,3.2,12.5,'paint'),box(13.4,2.6,4,1,3.2,12.5,'paint'),box(2.6,2.6,3.6,10.8,3.6,.8,'paint'),box(2.6,2.6,16,10.8,3.2,3.6,'paint'),box(3.2,5.8,16.4,9.6,.5,2.9,'dark'),
 about(box(2.4,6,3.8,11.2,3.4,.35,'glass'),'x',-22.5,(8,6,4)),
 box(3,2.6,7,4.2,1,3.4,'seat'),box(8.8,2.6,7,4.2,1,3.4,'seat'),box(3,2.6,10.2,4.2,4.2,.9,'seat'),box(8.8,2.6,10.2,4.2,4.2,.9,'seat'),box(3,2.6,12.2,10,1,2.8,'seat'),box(3,2.6,14.9,10,4.2,1,'seat'),
 about(box(3.6,5.4,5.4,2.6,.3,2.6,'black'),'x',45,(4.9,5.5,6.7)),box(4.7,4.4,5,.5,1.4,1.4,'metal'),
 box(-.2,4.2,-3.4,2.8,.6,5.6,'paint'),box(13.4,4.2,-3.4,2.8,.6,5.6,'paint'),box(-.2,4.2,12.8,2.8,.6,5.6,'paint'),box(13.4,4.2,12.8,2.8,.6,5.6,'paint'),box(.2,1.8,2.2,2,.5,10.6,'dark'),box(13.8,1.8,2.2,2,.5,10.6,'dark'),
 box(4,1.4,19.6,8,1,.8,'metal'),box(11,1.2,19,1,1,2.2,'metal'),box(3,3.6,19.5,1.4,1.2,.3,'red'),box(11.6,3.6,19.5,1.4,1.2,.3,'red')]
for z in (-.6,15.6):
    for x in (.1,13.9):car+=wheel(x,2.2,z,2.2,2)
bike=wheel(7.2,3.6,-2,3.6,1.6)+wheel(7.2,3.6,17,3.6,1.6)+[about(box(7.6,3.4,-2.6,.8,9,1.2,'metal'),'x',22.5,(8,3.6,-2)),box(7,3,4,2,1.2,12,'dark'),box(6.2,3,5,3.6,4,5,'metal'),box(5.9,6.2,6,4.2,.6,3,'wire'),
 box(6.4,7.4,1.6,3.2,2.6,6,'paint'),box(6.8,10,2.4,2.4,.4,4,'gold'),box(6.4,7.4,7.8,3.2,1.2,8,'seat'),box(3.2,12,.6,9.6,.7,.7,'black'),box(7,10.4,-1.4,2,2,1.4,'metal'),box(7.3,10.7,-1.7,1.4,1.4,.4,'gold'),
 box(5,2.6,8,1,1,9,'metal'),box(6.8,7.4,13,2.4,.6,6,'paint'),box(4.6,4,12,1.8,3.4,4.4,'seat'),box(9.6,4,12,1.8,3.4,4.4,'seat'),box(7.2,5,18.6,1.6,1.4,2.2,'red')]
motorboat=[box(3,0,-1,10,1,18,'wood'),box(2,.8,0,1.1,3.6,17,'paint'),box(12.9,.8,0,1.1,3.6,17,'paint'),box(2.6,.8,16.4,10.8,3.6,1,'paint'),box(3,.8,-3,10,3.4,3.2,'paint'),box(4.4,1,-5,7.2,3,2.2,'paint'),box(6,1.4,-6.6,4,2.4,1.8,'paint'),
 box(1.8,4.3,-.2,1.5,.4,17.6,'white'),box(12.7,4.3,-.2,1.5,.4,17.6,'white'),box(3,4.1,-3,10,.3,3.4,'wood'),about(box(3.2,4.2,.4,9.6,2.8,.3,'glass'),'x',-22.5,(8,4.2,.5)),
 box(5.6,1,3.6,4.8,.9,2.6,'seat'),box(5.6,1,6,4.8,3,.7,'seat'),box(3.2,1,9.4,9.6,.9,2.6,'seat'),box(5.6,1,13,4.8,3.6,3.4,'metal'),box(6,4.6,13.4,4,.6,2.6,'trim'),box(7.3,5.2,14,1.4,2.2,1.4,'stone'),
 box(7.4,-1,17.2,1.2,4.6,1,'metal'),box(6,-1.2,18.2,4,.8,.3,'gold'),box(7.6,-2.8,18.2,.8,4,.3,'gold'),about(box(6.9,3,1.4,2.2,.3,2.2,'black'),'x',45,(8,3.1,2.5))]
tex.update(black='minecraft:block/black_concrete',stripe='minecraft:block/red_wool',sail='minecraft:block/white_wool',fire='minecraft:block/orange_concrete')
tex3=dict(tex,paint='minecraft:block/red_terracotta',seat='minecraft:block/brown_wool',wire='minecraft:block/copper_block')   # what Age 3 adds
im=Image.new('RGB',(16,16),'#a9adb2');d=ImageDraw.Draw(im)
d.rectangle([0,0,15,15],outline='#5d6268');d.line([(1,1),(14,1)],fill='#d9dcdf');d.line([(1,1),(1,14)],fill='#d9dcdf');d.line([(2,14),(14,14)],fill='#7c8288');d.line([(14,2),(14,14)],fill='#7c8288')
d.rectangle([5,5,10,10],fill='#7c8288',outline='#5d6268');d.rectangle([6,6,9,9],fill='#c8744f');d.line([(6,6),(9,6)],fill='#eda37f');d.rectangle([7,7,8,8],fill='#3f6f86')
for x,y in ((3,3),(12,3),(3,12),(12,12)):d.point((x,y),fill='#4a4f55');d.point((x-1,y-1),fill='#eef0f2')
p=r/'assets/eternia/textures/block/iron_ward.png';p.parent.mkdir(parents=True,exist_ok=True);im.save(p)
big={'gui':{'rotation':[20,60,0],'scale':[.3]*3},'ground':{'scale':[.2]*3},'fixed':{'rotation':[0,90,0],'scale':[.33]*3},'thirdperson_righthand':{'rotation':[75,45,0],'translation':[0,2.5,0],'scale':[.2]*3},'firstperson_righthand':{'rotation':[0,45,0],'scale':[.2]*3}}
for name,els in (('research_desk',desk),('bar_magnet',magnet),('drive_shaft',shaft),('gearbox',gearbox),('steam_boiler',boiler),('mana_pump',pump),('lathe',lathe),('wind_wheel',wind(0)),('water_wheel',water(0)),('iron_ward',None),('hoist',hoist),('cannon',cannon(0)),('arcana_generator',generator),('electromagnet',electromagnet),('arcane_refinery',refinery),('arc_coil',coil)):
    b='eternia:block/'+name
    if els is None: write('assets/eternia/models/block/'+name,{'parent':'minecraft:block/cube_all','textures':{'all':b}})
    else:
        base={'parent':'minecraft:block/block','textures':tex if name in ('research_desk','gearbox','wind_wheel','water_wheel') else {**(tex3 if name in ('arcana_generator','electromagnet','arcane_refinery','arc_coil') else tex),'particle':tex['metal']}}
        write('assets/eternia/models/block/'+name,{**base,**({'display':big} if 'wheel' in name else {}),'elements':els})
        if 'wheel' in name: write('assets/eternia/models/block/'+name+'_turned',{**base,'elements':wind(45) if name=='wind_wheel' else water(22.5)})
    write('assets/eternia/items/'+name,{'model':{'type':'minecraft:model','model':b}})
    write('data/eternia/loot_table/blocks/'+name,{'type':'minecraft:block','pools':[{'rolls':1,'condition':{'type':'minecraft:survives_explosion'},'entries':[{'type':'minecraft:item','name':'eternia:'+name}]}]})
write('assets/eternia/blockstates/research_desk',{'variants':{'':{'model':'eternia:block/research_desk'}}})
turn=dict(north={},east={'y':90},south={'y':180},west={'y':270},up={'x':270},down={'x':90})
for name in ('bar_magnet','mana_pump','arcana_generator'): write('assets/eternia/blockstates/'+name,{'variants':{'facing='+k:{'model':'eternia:block/'+name,**v} for k,v in turn.items()}})
for name in ('gearbox','steam_boiler','lathe','iron_ward','hoist','arcane_refinery'): write('assets/eternia/blockstates/'+name,{'variants':{'':{'model':'eternia:block/'+name}}})
write('assets/eternia/blockstates/drive_shaft',{'variants':{'axis='+k:{'model':'eternia:block/drive_shaft',**v} for k,v in dict(x={'x':90,'y':90},y={},z={'x':90}).items()}})
for name in ('wind_wheel','water_wheel'):
    write('assets/eternia/blockstates/'+name,{'variants':{'axis=%s,turn=%s'%(a,t):{'model':'eternia:block/'+name+('_turned' if t=='true' else ''),**({'y':90} if a=='z' else {})} for a in 'xz' for t in ('false','true')}})
write('data/eternia/recipe/science/research_desk',{'type':'minecraft:crafting_shaped','pattern':['GBC','PPP','P P'],'key':{'G':'minecraft:glass','B':'minecraft:book','C':'minecraft:copper_ingot','P':'#minecraft:planks'},'result':{'id':'eternia:research_desk','count':1}})
write('data/eternia/advancement/recipes/science/research_desk',{'parent':'minecraft:recipes/root','criteria':{'copper':{'trigger':'minecraft:inventory_changed','conditions':{'items':[{'items':'minecraft:copper_ingot'}]}}},'requirements':[['copper']],'rewards':{'recipes':['eternia:science/research_desk']}})
for a in (1,2,3): write('assets/eternia/models/block/cannon_%d'%a,{'parent':'minecraft:block/block','textures':{**tex,'particle':tex['metal']},'elements':cannon(a)})
write('assets/eternia/blockstates/cannon',{'variants':{'aim=%d,facing=%s,powered=%s'%(a,f,p):{'model':'eternia:block/cannon'+('_%d'%a if a else ''),**turn[f]} for a in range(4) for f in ('north','east','south','west') for p in ('false','true')}})
write('assets/eternia/models/block/airship_body',{'textures':tex,'elements':airship})
write('assets/eternia/items/airship_body',{'model':{'type':'minecraft:model','model':'eternia:block/airship_body'}})
write('assets/eternia/blockstates/arc_coil',{'variants':{'powered=%s'%p:{'model':'eternia:block/arc_coil'} for p in ('false','true')}})
back=dict(north='south',south='north',east='west',west='east',up='down',down='up')
write('assets/eternia/blockstates/electromagnet',{'variants':{'facing=%s,powered=%s,strength=%d'%(f,p,n):{'model':'eternia:block/electromagnet'+('_swapped' if p=='true' else ''),**turn[f]} for f in turn for p in ('false','true') for n in range(4)}})
write('assets/eternia/models/block/electromagnet_swapped',{'parent':'eternia:block/electromagnet','textures':{'red':tex['white'],'white':tex['red']}})
# Copper cable: a bound core and an arm to each side it joins.
ends=dict(tex3,particle=tex3['wire'],wool='minecraft:block/brown_wool')
write('assets/eternia/models/block/copper_cable',{'parent':'minecraft:block/block','textures':ends,'elements':[box(6,6,6,4,4,4,'wool'),box(5.75,5.75,7.25,4.5,4.5,1.5,'wire')]})
write('assets/eternia/models/block/copper_cable_arm',{'textures':ends,'elements':[box(6.5,6.5,0,3,3,6,'wool'),box(6.25,6.25,2,3.5,3.5,1,'wire')]})
write('assets/eternia/blockstates/copper_cable',{'multipart':[{'apply':{'model':'eternia:block/copper_cable'}}]+[{'when':{k:'true'},'apply':{'model':'eternia:block/copper_cable_arm',**v}} for k,v in turn.items()]})
write('assets/eternia/models/item/copper_cable',{'parent':'minecraft:block/block','textures':ends,'elements':[box(6,6,0,4,4,16,'wool')]+[box(5.7,5.7,z,4.6,4.6,1.4,'wire') for z in (0,3.6,7.3,11,14.6)]})
write('assets/eternia/items/copper_cable',{'model':{'type':'minecraft:model','model':'eternia:item/copper_cable'}})
write('data/eternia/loot_table/blocks/copper_cable',{'type':'minecraft:block','pools':[{'rolls':1,'condition':{'type':'minecraft:survives_explosion'},'entries':[{'type':'minecraft:item','name':'eternia:copper_cable'}]}]})
for name,els in (('car',car),('motorbike',bike),('motorboat',motorboat)):
    write('assets/eternia/models/block/'+name+'_body',{'textures':tex3,'elements':els,'display':{'gui':{'rotation':[25,215,0],'scale':[.5]*3}}})
    write('assets/eternia/items/'+name+'_body',{'model':{'type':'minecraft:model','model':'eternia:block/'+name+'_body'}})
    # In the bag the vehicle is its own picture.
    write('assets/eternia/models/item/'+name,{'parent':'minecraft:block/block','textures':tex3,'elements':els,'display':{'gui':{'rotation':[25,215,0],'translation':[0,1.5 if name!='motorbike' else 0,0],'scale':[.52]*3},'ground':{'scale':[.3]*3},'fixed':{'rotation':[0,90,0],'scale':[.5]*3},'thirdperson_righthand':{'rotation':[75,45,0],'translation':[0,2.5,0],'scale':[.25]*3},'firstperson_righthand':{'rotation':[0,45,0],'scale':[.25]*3}}})
    write('assets/eternia/items/'+name,{'model':{'type':'minecraft:model','model':'eternia:item/'+name}})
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
c=canvas('arc_gauntlet');d=c[1]
# A leather cuff wound with copper, steel knuckles, and a spark between two prongs.
d.polygon([(1,11),(5,7),(10,12),(6,15),(3,15)],fill='#6e4526',outline=O)
for a,b in (((2,12),(5,15)),((4,10),(7,13)),((6,8),(9,12))):d.line([a,b],fill='#c8744f');d.point(a,fill='#f0b08d')
d.polygon([(5,7),(8,3),(12,3),(13,8),(10,12)],fill='#8b9199',outline=O);d.line([(7,6),(9,4),(11,4)],fill='#e4e8ec');d.line([(10,10),(12,8)],fill='#5d6268');d.line([(8,8),(11,5)],fill='#5d6268');d.line([(9,9),(12,6)],fill='#5d6268')
d.rectangle([8,6,9,7],fill='#6fd6ff');d.point((8,6),fill='#ffffff')
d.line([(9,2),(10,0)],fill='#c8744f');d.line([(13,5),(15,4)],fill='#c8744f')
for x,y in ((11,1),(12,2),(13,1),(14,2),(15,3)):d.point((x,y),fill='#9fe4ff')
d.point((13,2),fill='#ffffff');d.point((12,1),fill='#ffffff')
save(c)
c=canvas('mind_scanner');d=c[1]
d.arc([1,0,14,13],180,360,fill=O,width=3);d.arc([2,1,13,12],185,355,fill='#c8744f');d.line([(1,7),(1,10)],fill=O,width=2);d.line([(14,7),(14,10)],fill=O,width=2)
for x in (0,12):d.ellipse([x,8,x+3,12],fill='#a9adb2',outline=O)
d.rectangle([4,7,11,15],fill=O);d.rectangle([5,8,10,12],fill='#17303c');d.rectangle([5,13,10,14],fill='#8a5a35');d.point((6,13),fill='#ff6a55');d.point((9,13),fill='#c8744f')
for x,y in ((5,10),(6,10),(7,8),(8,12),(9,10),(10,10),(7,9),(8,11)):d.point((x,y),fill='#8dffb0')
save(c)
lang=r/'assets/eternia/lang/en_us.json';s=lang.read_text()
for k,v in {'block.eternia.research_desk':'Research Desk','block.eternia.bar_magnet':'Bar Magnet','block.eternia.drive_shaft':'Drive Shaft','block.eternia.gearbox':'Gearbox','block.eternia.wind_wheel':'Wind Wheel','block.eternia.water_wheel':'Water Wheel','block.eternia.steam_boiler':'Steam Boiler','block.eternia.mana_pump':'Mana Pump','block.eternia.lathe':'Lathe','block.eternia.iron_ward':'Iron Ward','block.eternia.hoist':'Hoist','block.eternia.cannon':'Cannon','block.eternia.fast_rail':'Fast Rail','item.eternia.repeating_crossbow':'Repeating Crossbow','item.eternia.iron_bolt':'Iron Bolt','item.eternia.rifle':'Rifle','item.eternia.iron_shot':'Iron Shot','item.eternia.copper_shot':'Copper Shot','item.eternia.cannonball':'Cannonball','item.eternia.airship':'Airship','entity.eternia.airship':'Airship','item.eternia.machine_parts':'Machine Parts','item.eternia.scholars_lens':'Scholar’s Lens','item.eternia.mana_gauge':'Mana Gauge','block.eternia.copper_cable':'Copper Cable','block.eternia.arcana_generator':'Arcana Generator','block.eternia.electromagnet':'Electromagnet','block.eternia.arcane_refinery':'Arcane Refinery','block.eternia.arc_coil':'Arc Coil','item.eternia.arc_gauntlet':'Arc Gauntlet','item.eternia.mind_scanner':'Mind Scanner','item.eternia.car':'Car','entity.eternia.car':'Car','item.eternia.motorbike':'Motorbike','entity.eternia.motorbike':'Motorbike','item.eternia.motorboat':'Motorboat','entity.eternia.motorboat':'Motorboat','itemGroup.eternia.science':'Eternia Science'}.items():
    if '"'+k+'"' not in s:s=s.replace('{\n','{\n  "'+k+'": "'+v+'",\n',1)
lang.write_text(s);json.loads(s)
for tool,name in [('axe',n) for n in ('research_desk','gearbox','wind_wheel','water_wheel')]+[('pickaxe',n) for n in ('bar_magnet','drive_shaft','steam_boiler','mana_pump','lathe','iron_ward','hoist','cannon','fast_rail','copper_cable','arcana_generator','electromagnet','arcane_refinery','arc_coil')]:
    p=r/('data/minecraft/tags/block/mineable/'+tool+'.json');t=json.loads(p.read_text()) if p.exists() else {'values':[]}
    if 'eternia:'+name not in t['values']:t['values'].append('eternia:'+name)
    p.write_text(json.dumps(t,indent=2)+'\n')
for where in ('block','item'):
    p=r/('data/minecraft/tags/'+where+'/rails.json');t=json.loads(p.read_text()) if p.exists() else {'values':[]}
    if 'eternia:fast_rail' not in t['values']:t['values'].append('eternia:fast_rail')
    p.parent.mkdir(parents=True,exist_ok=True);p.write_text(json.dumps(t,indent=2)+'\n')

# ---- Age 4: batteries, the drill, the Coilgun, the Spell Breaker, the Exo-Suit, golems and the Rune Computer ----
tex4=dict(tex3,particle=tex3['metal'],glow='minecraft:block/sea_lantern',teal='minecraft:block/oxidized_copper',plate='minecraft:block/light_gray_concrete',deep='minecraft:block/gray_concrete',rune='minecraft:block/amethyst_block')
battery=[box(1,0,1,14,2,14,'stone'),box(3,2,3,10,11,10,'metal'),box(1,13,1,14,2,14,'stone'),box(5,15,5,6,1,6,'trim'),box(4,2.5,13,8,9,2,'white')]+[
 box(2.5,3+i*2.6,2.5,11,1.2,11,'wire') for i in range(4)]+[box(x,2,z,1.5,11,1.5,'dark') for x in (1.5,13) for z in (1.5,13)]+[box(6.5,3,2.2,3,9.5,.4,'glow'),box(6,2.6,2.3,4,10.3,.3,'black')]
computer=[box(0,0,0,16,2,16,'stone'),box(1,2,2,14,11,13,'deep'),box(0,13,1,16,2,15,'trim'),box(2,6.5,1.5,12,5.8,.6,'black'),box(2.6,7,1.3,10.8,4.8,.3,'glass'),box(1.5,2.5,1.4,13,3,.8,'metal')]+[
 box(2.2+i*1.5,3.2+.9*(j),1.1,1,.6,.4,('gold','white','red')[(i+j)%3]) for i in range(8) for j in range(2)]+[
 box(5.5,15,5.5,5,1,5,'stone'),box(6.5,16,6.5,3,3,3,'rune'),box(5.5,17,7.5,5,1,1,'gold'),box(7.5,17,5.5,1,1,5,'gold'),box(6.5,8,.4,3,3,1,'gold'),box(7,8.5,0,2,2,.6,'rune')]+[
 box(.6,3+i*2.4,4,.5,1,9,'wire') for i in range(4)]+[box(14.9,3+i*2.4,4,.5,1,9,'wire') for i in range(4)]
golem_body=[box(2.5,0,4.5,11,3,7,'deep'),box(1.5,3,3.5,13,8,9,'plate'),box(1,9,3,14,2.2,10,'trim'),box(5.5,4.2,3,5,4.6,.8,'stone'),box(6.3,5,2.7,3.4,3,.5,'glow'),box(4,3.5,12.3,8,6.5,2,'metal'),box(4.6,4.5,14.1,1.4,4.5,.6,'wire'),box(10,4.5,14.1,1.4,4.5,.6,'wire'),
 box(3.5,11.2,4,9,7.2,8,'plate'),box(3,17,3.5,10,1.6,9,'trim'),box(4.4,13.4,3.6,7.2,2.6,.6,'black'),box(5,13.9,3.3,1.8,1.6,.5,'glow'),box(9.2,13.9,3.3,1.8,1.6,.5,'glow'),box(6.8,11.6,3.5,2.4,1,.7,'stone'),box(7.5,18.6,7.5,1,3,1,'metal'),box(7,21,7,2,2,2,'rune')]
golem_arm=[box(5.8,5.6,5.6,4.4,4.8,4.8,'trim'),box(6.3,-1,6.2,3.4,7,3.6,'metal'),box(5.8,-5,5.6,4.4,4.4,4.8,'plate'),box(5.9,-6.4,5.4,1.4,1.8,2,'stone'),box(8.7,-6.4,5.4,1.4,1.8,2,'stone'),box(6.6,-6.4,8.6,2.8,1.8,1.6,'stone')]
golem_leg=[box(6,3.5,6,4,4.5,4,'metal'),box(5.6,1.6,5.6,4.8,2.4,4.8,'trim'),box(5.3,0,4.4,5.4,1.8,7.2,'deep')]
def shift(els,x,y,z=0,down=0):
    import copy
    out=copy.deepcopy(els)
    for b in out:
        for k in ('from','to'):b[k]=[b[k][0]+x,b[k][1]+y,b[k][2]+z]
    return out
def model(name,els,**more): write('assets/eternia/models/'+name,{'parent':'minecraft:block/block','textures':tex4,**more,'elements':els})
def plain(name,at): write('assets/eternia/items/'+name,{'model':{'type':'minecraft:model','model':'eternia:'+at}})
for name,els in (('mana_battery',battery),('rune_computer',computer)):
    model('block/'+name,els);plain(name,'block/'+name)
write('assets/eternia/blockstates/mana_battery',{'variants':{'':{'model':'eternia:block/mana_battery'}}})
write('assets/eternia/blockstates/rune_computer',{'variants':{'facing=%s,powered=%s'%(f,p):{'model':'eternia:block/rune_computer',**turn[f]} for f in ('north','east','south','west') for p in ('false','true')}})
write('data/eternia/loot_table/blocks/rune_computer',{'type':'minecraft:block','pools':[{'rolls':1,'condition':{'type':'minecraft:survives_explosion'},'entries':[{'type':'minecraft:item','name':'eternia:rune_computer'}]}]})
write('data/eternia/loot_table/blocks/mana_battery',{'type':'minecraft:block'})   # the block hands itself back with its charge
for name,els in (('body',golem_body),('arm',golem_arm),('leg',golem_leg)): model('block/rune_golem_'+name,els);plain('rune_golem_'+name,'block/rune_golem_'+name)
whole=shift(golem_body,0,2)+shift(golem_arm,-8.4,6)+shift(golem_arm,8.4,6)+shift(golem_leg,-3.2,-6)+shift(golem_leg,3.2,-6)
model('item/rune_golem',whole,display={'gui':{'rotation':[15,205,0],'translation':[0,-.5,0],'scale':[.52]*3},'ground':{'scale':[.3]*3},'fixed':{'scale':[.5]*3},'thirdperson_righthand':{'rotation':[75,45,0],'scale':[.3]*3},'firstperson_righthand':{'rotation':[0,205,0],'scale':[.3]*3}})
plain('rune_golem','item/rune_golem')

c=canvas('power_drill');d=c[1]
d.polygon([(1,14),(4,9),(7,12),(3,15)],fill='#3a3d42',outline=O);d.polygon([(4,8),(8,4),(12,8),(8,12)],fill='#c08a2a',outline=O);d.line([(5,8),(8,5)],fill='#efc05a');d.line([(8,10),(10,8)],fill='#8a5f18')
d.rectangle([7,7,8,8],fill='#6fd6ff');d.polygon([(9,4),(11,3),(13,5),(12,7)],fill='#7f8790',outline=O);d.polygon([(12,3),(15,0),(13,4)],fill='#dfe6ec',outline=O);d.point((13,2),fill='#ffffff');save(c,True)
c=canvas('coilgun');d=c[1]
d.line([(4,11),(14,1)],fill=O,width=5);d.line([(4,11),(14,1)],fill='#6c7278',width=3);d.line([(4,10),(13,1)],fill='#dfe3e6')
for x,y in ((6,9),(9,6),(12,3)):d.line([(x-2,y-2),(x+2,y+2)],fill='#8d4730');d.line([(x-1,y-2),(x+2,y+1)],fill='#eda37f')
d.polygon([(1,12),(4,9),(7,12),(4,15),(1,15)],fill='#3a3d42',outline=O);d.point((3,12),fill='#6fd6ff');d.point((4,13),fill='#6fd6ff');d.line([(8,11),(9,13)],fill=O,width=2);d.point((14,1),fill='#eafcff');save(c,True)
c=canvas('spell_breaker');d=c[1]
d.line([(2,14),(7,9)],fill=O,width=4);d.line([(2,14),(7,9)],fill='#8a5a35',width=2);d.polygon([(5,7),(9,11),(12,9),(7,4)],fill='#8b9199',outline=O);d.line([(6,7),(8,5)],fill='#e4e8ec')
d.arc([5,-1,17,11],100,350,fill=O,width=3);d.arc([6,0,16,10],110,340,fill='#c8744f');d.line([(9,7),(12,4)],fill='#b07cff',width=2);d.point((13,3),fill='#f0e0ff')
for x,y in ((14,5),(11,1),(15,2)):d.point((x,y),fill='#b07cff')
save(c,True)
c=canvas('order_tablet');d=c[1]
d.rectangle([2,1,13,14],fill='#6c7278',outline=O);d.line([(3,2),(12,2)],fill='#b9bfc6');d.line([(3,2),(3,13)],fill='#b9bfc6');d.rectangle([4,3,11,12],fill='#2b3138')
for x,y in ((5,4),(6,5),(5,6),(8,4),(8,5),(9,6),(5,9),(6,8),(7,9),(6,10),(9,9),(10,8),(10,10)):d.point((x,y),fill='#8fe8ff')
d.rectangle([6,13,9,13],fill='#c8744f');save(c)
# Exo-Suit icons: steel plates, copper struts, a blue lamp.
S,L,D,C,CL,B='#8b9199','#dfe3e6','#565c63','#c8744f','#f0b08d','#6fd6ff'
c=canvas('exo_helmet');d=c[1]
d.polygon([(2,13),(2,6),(5,2),(10,2),(13,6),(13,13),(10,13),(10,10),(5,10),(5,13)],fill=S,outline=O);d.line([(4,5),(6,3),(9,3)],fill=L);d.rectangle([4,6,11,8],fill=O);d.rectangle([5,7,10,7],fill=B);d.line([(3,10),(3,12)],fill=C);d.line([(12,10),(12,12)],fill=C);d.point((8,2),fill=C);save(c)
c=canvas('exo_chestplate');d=c[1]
d.polygon([(1,3),(5,1),(6,3),(9,3),(10,1),(14,3),(14,8),(12,8),(12,14),(3,14),(3,8),(1,8)],fill=S,outline=O);d.line([(2,3),(4,2)],fill=L);d.line([(4,5),(4,12)],fill=L);d.line([(11,5),(11,13)],fill=D);d.ellipse([6,5,9,8],fill=B,outline=O);d.point((7,6),fill='#ffffff')
d.line([(5,11),(10,11)],fill=C);d.line([(5,12),(10,12)],fill=CL);d.point((2,6),fill=C);d.point((13,6),fill=C);save(c)
c=canvas('exo_leggings');d=c[1]
d.polygon([(3,1),(12,1),(13,14),(9,14),(8,6),(7,6),(6,14),(2,14)],fill=S,outline=O);d.rectangle([4,2,11,3],fill=C);d.line([(4,2),(8,2)],fill=CL)
for x in (4,11):d.line([(x,5),(x,12)],fill=D);d.rectangle([x-1,8,x+1,9],fill=C);d.point((x,8),fill=CL)
d.line([(3,5),(3,7)],fill=L);save(c)
c=canvas('exo_boots');d=c[1]
for x in (1,9):
    d.polygon([(x+1,3),(x+4,3),(x+4,9),(x+5,11),(x+5,13),(x,13),(x,9)],fill=S,outline=O);d.line([(x+2,4),(x+2,8)],fill=L);d.line([(x+1,10),(x+4,10)],fill=C);d.line([(x+1,14),(x+4,14)],fill=B)
save(c)
# Worn: the 64 by 32 sheet every armour uses. Plates over dark cloth, copper pistons down the limbs, a lamp in the chest.
def worn(legs):
    im=Image.new('RGBA',(64,32));d=ImageDraw.Draw(im)
    def plate(x,y,w,h,base=S,lit=L,dim=D):
        d.rectangle([x,y,x+w-1,y+h-1],fill=base)
        if w>2 and h>2:d.line([(x,y),(x+w-1,y)],fill=lit);d.line([(x,y),(x,y+h-1)],fill=lit);d.line([(x,y+h-1),(x+w-1,y+h-1)],fill=dim);d.line([(x+w-1,y),(x+w-1,y+h-1)],fill=dim)
    if not legs:
        plate(8,0,8,8);plate(0,8,8,8);plate(8,8,8,8);plate(16,8,8,8);plate(24,8,8,8);plate(16,0,8,8,D,D,O)
        d.rectangle([8,10,15,13],fill=O);d.rectangle([9,11,14,12],fill=B);d.line([(9,11),(11,11)],fill='#eafcff');d.rectangle([10,14,13,15],fill=D)
        for x in (3,19):d.rectangle([x,10,x+2,13],fill=C);d.point((x,10),fill=CL)
        d.rectangle([11,0,12,7],fill=C)
        plate(20,16,8,4);plate(16,20,4,12);plate(20,20,8,12);plate(28,20,4,12);plate(32,20,8,12)
        d.rectangle([22,22,25,25],fill=O);d.rectangle([23,23,24,24],fill=B);d.line([(21,28),(26,28)],fill=C);d.line([(21,29),(26,29)],fill=CL)
        d.rectangle([34,21,37,29],fill='#3a3d42');d.rectangle([34,22,35,28],fill=C);d.rectangle([36,22,37,28],fill=C);d.line([(34,30),(37,30)],fill=B)
        for x in (44,48):plate(x,16,4,4)
        for x in (40,44,48,52):
            plate(x,20,4,4);d.rectangle([x+1,24,x+2,28],fill=C);d.line([(x+1,24),(x+1,28)],fill=CL);plate(x,28,4,4)
        plate(4,16,4,4);plate(8,16,4,4,D,D,O)          # boots
        for x in (0,4,8,12):plate(x,26,4,6);d.line([(x,31),(x+3,31)],fill=B if x!=4 else D)
    else:
        for x,w in ((16,4),(20,8),(28,4),(32,8)):plate(x,27,w,5,D,S,O);d.line([(x,29),(x+w-1,29)],fill=C)
        for x in (0,4,8,12):
            d.rectangle([x,20,x+3,31],fill='#3a3d42');plate(x,20,4,5);d.rectangle([x+1,25,x+2,31],fill=C);d.line([(x+1,25),(x+1,31)],fill=CL)
        plate(4,16,4,4);d.rectangle([4,24,7,26],fill=S);d.point((5,25),fill=B)
    p=r/('assets/eternia/textures/entity/equipment/'+('humanoid_leggings' if legs else 'humanoid')+'/exo.png');im.save(p)
worn(False);worn(True)
write('assets/eternia/equipment/exo',{'layers':{'humanoid':[{'texture':'eternia:exo'}],'humanoid_leggings':[{'texture':'eternia:exo'}]}})
write('data/eternia/tags/item/repairs/exo',{'values':['minecraft:iron_ingot']})
write('data/eternia/tags/block/mineable/power_drill',{'values':['#minecraft:mineable/pickaxe','#minecraft:mineable/shovel']})
s=lang.read_text()
for k,v in {'block.eternia.mana_battery':'Mana Battery','block.eternia.rune_computer':'Rune Computer','item.eternia.power_drill':'Power Drill','item.eternia.coilgun':'Coilgun','item.eternia.spell_breaker':'Spell Breaker','item.eternia.exo_helmet':'Exo-Suit Helmet','item.eternia.exo_chestplate':'Exo-Suit Chestplate','item.eternia.exo_leggings':'Exo-Suit Leggings','item.eternia.exo_boots':'Exo-Suit Boots','item.eternia.rune_golem':'Rune Golem','entity.eternia.rune_golem':'Rune Golem','item.eternia.order_tablet':'Order Tablet'}.items():
    if '"'+k+'"' not in s:s=s.replace('{\n','{\n  "'+k+'": "'+v+'",\n',1)
lang.write_text(s);json.loads(s)
p=r/'data/minecraft/tags/block/mineable/pickaxe.json';t=json.loads(p.read_text())
for name in ('mana_battery','rune_computer'):
    if 'eternia:'+name not in t['values']:t['values'].append('eternia:'+name)
p.write_text(json.dumps(t,indent=2)+'\n')

# ---- Age 5: uranium, the reactor, the bomb, the Soul Reader, the Pacifying Field, the foundry and the Gene Lab ----
import random
def tile(name,paint):
    im=Image.new('RGBA',(16,16));paint(im,ImageDraw.Draw(im),random.Random(name));im.save(r/('assets/eternia/textures/block/'+name+'.png'))
    write('assets/eternia/models/block/'+name,{'parent':'minecraft:block/cube_all','textures':{'all':'eternia:block/'+name}});plain(name,'block/'+name)
    write('assets/eternia/blockstates/'+name,{'variants':{'':{'model':'eternia:block/'+name}}})
def speck(im,rng,shades):
    for x in range(16):
        for y in range(16):im.putpixel((x,y),tuple(int(rng.choice(shades)[i:i+2],16) for i in (1,3,5))+(255,))
def ore(im,d,rng):
    speck(im,rng,['#4a4a50','#505057','#55555c','#46464b','#505057'])
    for y in (3,8,12):d.line([(rng.randrange(6),y),(8+rng.randrange(7),y)],fill='#3d3d42')
    for x,y in ((3,3),(10,2),(6,8),(12,9),(2,12),(9,13)):   # pitchblende: black lumps with a yellow-green bloom
        d.rectangle([x-1,y-1,x+1,y+1],fill='#1d1f1c');d.point([(x-1,y-1),(x,y)],fill='#b7d63a');d.point([(x+1,y),(x,y-1)],fill='#6f8a22')
def graphite(im,d,rng):
    speck(im,rng,['#2f3236','#33363b','#2b2e32'])
    for y in (0,5,10,15):d.line([(0,y),(15,y)],fill='#1f2124')
    for y,x in ((0,5),(5,11),(10,3)):d.line([(x,y),(x,y+5)],fill='#1f2124');d.line([(x+1,y+1),(x+5,y+1)],fill='#565b61')
    for x,y in ((4,7),(5,8),(12,13),(13,12),(2,2),(9,3)):d.point((x,y),fill='#6c7278')
def star(im,d,rng):
    speck(im,rng,['#1b2b48','#1e3152','#182640'])
    d.rectangle([0,0,15,15],outline='#4fc9cf');d.line([(0,15),(15,15)],fill='#226b7d');d.line([(15,0),(15,15)],fill='#226b7d')
    for x,y in ((4,4),(11,6),(6,11),(12,12)):d.line([(x-1,y),(x+1,y)],fill='#50edec');d.line([(x,y-1),(x,y+1)],fill='#50edec');d.point((x,y),fill='#ffffff')
    for x,y in ((8,3),(3,8),(13,3),(9,9),(3,13)):d.point((x,y),fill='#a9f7f4')
tile('uranium_ore',ore);tile('graphite_block',graphite);tile('star_metal_block',star)
tex5=dict(tex4,hazard='minecraft:block/yellow_concrete',lamp='minecraft:block/lime_concrete',ice='minecraft:block/packed_ice',star='eternia:block/star_metal_block',graphite='eternia:block/graphite_block',olive='minecraft:block/green_terracotta')
def model5(name,els,**more): write('assets/eternia/models/'+name,{'parent':'minecraft:block/block','textures':tex5,**more,'elements':els})
# A steel vessel with a ring of bolts, windows that glow blue, and the control rods standing out of its lid.
reactor=[box(0,0,0,16,2,16,'stone'),box(1.5,2,1.5,13,10,13,'metal'),box(1,4,1,14,1.2,14,'deep'),box(1,9,1,14,1.2,14,'deep'),box(1,12,1,14,1.6,14,'trim'),box(3,13.6,3,10,.8,10,'stone')]+[
 box(x,5.6,1.1,1.8,3,.5,'glow') for x in (3.2,7.1,11)]+[box(x,5.6,14.4,1.8,3,.5,'glow') for x in (3.2,7.1,11)]+[box(1.1,5.6,z,.5,3,1.8,'glow') for z in (3.2,7.1,11)]+[box(14.4,5.6,z,.5,3,1.8,'glow') for z in (3.2,7.1,11)]+[
 box(x,14.4,z,1,1.6,1,'plate') for x in (4.5,7.5,10.5) for z in (4.5,7.5,10.5)]+[box(5,2.3,1.2,6,1.4,.4,'hazard')]
# A fat steel egg in a cradle, with tail fins and a panel.
bomb=[box(1,0,2,14,2,3,'dark'),box(1,0,11,14,2,3,'dark'),box(3,2,1.5,10,10,11,'olive'),box(4,3,.5,8,8,1,'olive'),box(5,4,-.1,6,6,.7,'deep'),box(2.5,3,3.5,11,8,6,'olive'),box(4,1.5,3.5,8,11,6,'olive'),
 box(4.5,3.5,12.5,7,7,2,'deep'),box(2.5,6.6,13,11,.8,3,'metal'),box(7.6,1.8,13,.8,10.4,3,'metal'),box(2.9,2,5.8,10.2,10.1,1,'hazard'),box(5.5,12.2,4.5,5,1,4,'stone'),box(6.2,13,5.2,1,.5,1,'red'),box(8.6,13,5.2,1,.5,1,'lamp'),box(6.2,13,6.8,3.4,.3,1,'glass')]
# A frosty ring of superconductor round a floating magnet.
pacifier=[box(1,0,1,14,2,14,'stone'),box(2,2,2,12,1.5,12,'metal'),box(3,3.5,3,10,2.5,2,'ice'),box(3,3.5,11,10,2.5,2,'ice'),box(3,3.5,5,2,2.5,6,'ice'),box(11,3.5,5,2,2.5,6,'ice'),box(5,3.5,5,6,1,6,'black'),
 box(5.5,9,5.5,5,2.4,2.5,'red'),box(5.5,9,8,5,2.4,2.5,'white'),box(5,9.7,5,6,1,6,'gold')]+[box(x,2,z,1.4,11,1.4,'wire') for x in (1.4,13.2) for z in (1.4,13.2)]+[box(1.4,13,1.4,13.2,1,1.4,'trim'),box(1.4,13,13.2,13.2,1,1.4,'trim'),box(1.4,13,2.8,1.4,1,10.4,'trim'),box(13.2,13,2.8,1.4,1,10.4,'trim')]
# Two copper coils squeeze a small star between them.
foundry=[box(0,0,0,16,3,16,'stone'),box(1,3,1,14,2,14,'metal'),box(3,5,3,10,1.5,10,'wire'),box(6,6.6,6,4,3.4,4,'glow'),box(5.4,7.5,7,5.2,1.6,2,'star'),box(7,7.5,5.4,2,1.6,5.2,'star'),box(3,10.2,3,10,1.5,10,'wire'),box(1,11.7,1,14,2,14,'metal'),box(0,13.7,0,16,2.3,16,'stone')]+[
 box(x,5,z,1.6,6.8,1.6,'trim') for x in (1,13.4) for z in (1,13.4)]
# A tall ring to look into, amethyst in its rim and dark glass in the middle.
reader=[box(1,0,3,14,2,11,'stone'),box(2,2,5,12,1.5,7,'metal'),box(1,3.5,6,2.4,11,4,'plate'),box(12.6,3.5,6,2.4,11,4,'plate'),box(2.4,13,6,11.2,2.6,4,'plate'),box(2.4,3.5,6,11.2,2,4,'plate'),box(3.4,5.5,7.4,9.2,7.5,1.2,'black'),
 box(4.4,6.5,7.1,7.2,5.5,.4,'rune'),box(7,7.6,6.8,2,3.2,.4,'glow'),box(6,8.6,6.7,4,1.2,.4,'glow'),box(6.8,14.6,5.4,2.4,1.4,5.2,'gold')]+[box(x,y,5.6,1.2,1.2,.6,'rune') for x in (1.6,13.2) for y in (5,8.4,11.8)]+[box(4,2.4,4.4,8,1,.8,'trim')]
# A bench with a glass dish, a row of tubes and a coiled ladder.
lab=[box(0,0,0,16,2,16,'deep'),box(1,2,2,14,8,13,'plate'),box(0,10,0,16,1.5,16,'metal'),box(2,3.5,1.6,5,5,.6,'black'),box(2.6,4,1.4,3.8,4,.4,'glass'),box(9,3.5,1.6,5,2,.6,'trim'),box(9,6.5,1.6,5,2,.6,'trim'),
 box(1.5,11.5,2,6,.6,6,'white'),box(2.3,12,2.8,4.4,.5,4.4,'lamp'),box(9,11.5,2,6,1,2.4,'dark')]+[box(9.4+i*1.4,11.8,2.6,1,2.6,1,t) for i,t in enumerate(('glass','lamp','red','glass'))]+[
 box(9.5+[0,.7,1.6,2.5,3,2.5,1.6,.7][i%8],11.5+i*.55,10.4,1.3,.5,1.3,'red') for i in range(8)]+[box(9.5+[3,2.5,1.6,.7,0,.7,1.6,2.5][i%8],11.5+i*.55,10.4,1.3,.5,1.3,'glass') for i in range(8)]+[box(2,11.5,10,4.5,3.4,4,'metal'),box(2.6,12.1,9.8,3.2,1.6,.4,'glow')]
for name,els in (('atomic_reactor',reactor),('atom_bomb',bomb),('pacifying_field',pacifier),('star_metal_foundry',foundry),('soul_reader',reader),('gene_lab',lab)):
    model5('block/'+name,els);plain(name,'block/'+name)
for name in ('atomic_reactor','pacifying_field','star_metal_foundry','gene_lab'):write('assets/eternia/blockstates/'+name,{'variants':{'':{'model':'eternia:block/'+name}}})
write('assets/eternia/blockstates/atom_bomb',{'variants':{'':{'model':'eternia:block/atom_bomb'}}})
write('assets/eternia/blockstates/soul_reader',{'variants':{'facing='+f:{'model':'eternia:block/soul_reader',**turn[f]} for f in ('north','east','south','west')}})
AGE5=('uranium_ore','graphite_block','star_metal_block','atomic_reactor','atom_bomb','pacifying_field','star_metal_foundry','soul_reader','gene_lab')
for name in AGE5[1:]:write('data/eternia/loot_table/blocks/'+name,{'type':'minecraft:block','pools':[{'rolls':1,'condition':{'type':'minecraft:survives_explosion'},'entries':[{'type':'minecraft:item','name':'eternia:'+name}]}]})
write('data/eternia/loot_table/blocks/uranium_ore',{'type':'minecraft:block','pools':[{'rolls':1,'entries':[{'type':'minecraft:item','name':'eternia:raw_uranium'}]}]})
def lump(name,base,light,dark,bloom):
    c=canvas(name);d=c[1];d.polygon([(2,9),(4,4),(9,2),(13,5),(14,10),(10,14),(5,13)],fill=base,outline=O);d.line([(5,5),(9,3)],fill=light);d.line([(4,6),(3,9)],fill=light);d.line([(7,12),(11,12)],fill=dark);d.line([(12,7),(12,10)],fill=dark)
    for x,y in ((6,7),(9,6),(8,10),(11,9),(5,10)):d.point((x,y),fill=bloom);d.point((x+1,y),fill=dark)
    save(c)
lump('raw_uranium','#3c4038','#6a7060','#22251f','#c6e84a')
c=canvas('enriched_uranium');d=c[1];d.polygon([(2,10),(5,5),(14,5),(11,10)],fill='#c9d2bd',outline=O);d.polygon([(2,10),(11,10),(11,13),(2,13)],fill='#8f9a82',outline=O);d.polygon([(11,10),(14,5),(14,8),(11,13)],fill='#66705c',outline=O);d.line([(6,6),(12,6)],fill='#f2f7e6');d.line([(4,11),(9,11)],fill='#c6e84a');save(c)
def rod(name,core,lit,cap):
    c=canvas(name);d=c[1]
    for k in (-3,0,3):d.line([(3+max(k,0),12+min(k,0)),(12+min(k,0),3+max(k,0))],fill=O,width=3)
    for k in (-3,0,3):d.line([(3+max(k,0),12+min(k,0)),(12+min(k,0),3+max(k,0))],fill=core);d.point((8+k//2,7+k//2),fill=lit)
    d.line([(1,9),(6,14)],fill=O,width=3);d.line([(1,9),(6,14)],fill=cap);d.line([(9,1),(14,6)],fill=O,width=3);d.line([(9,1),(14,6)],fill=cap);save(c)
rod('fuel_rod','#aeb5bb','#eef2f5','#c8744f');rod('spent_fuel_rod','#5a5f55','#7be0ff','#4a4e54')
c=canvas('geiger_counter');d=c[1]
d.rectangle([1,5,11,14],fill='#d9b32c',outline=O);d.line([(2,6),(10,6)],fill='#f6dc74');d.rectangle([3,8,9,11],fill='#17303c');d.line([(6,11),(8,9)],fill='#ff6a55');d.point([(4,9),(6,8),(8,8)],fill='#eafcff');d.point((9,13),fill='#b03a2e');d.point((3,13),fill=O)
d.arc([3,1,9,8],180,360,fill=O);d.line([(12,2),(14,4)],fill=O,width=4);d.line([(12,2),(14,4)],fill='#b9bfc6',width=2);d.line([(11,8),(14,7),(13,5)],fill=O);save(c)
c=canvas('syringe');d=c[1]
d.line([(4,11),(10,5)],fill=O,width=5);d.line([(4,11),(10,5)],fill='#d7eef5',width=3);d.line([(4,11),(7,8)],fill='#c23b3b',width=3);d.line([(4,10),(9,5)],fill='#ffffff');d.line([(11,4),(15,0)],fill='#8b9199');d.line([(9,3),(12,6)],fill='#565c63');d.line([(1,14),(3,12)],fill=O,width=2);d.line([(0,12),(3,15)],fill='#565c63');save(c)
c=canvas('gene_serum');d=c[1]
d.rectangle([5,1,10,3],fill='#c8744f',outline=O);d.rectangle([4,4,11,14],fill='#d7eef5',outline=O);d.rectangle([5,7,10,13],fill='#58c26a');d.line([(5,7),(10,7)],fill='#a5f0b0');d.line([(5,5),(5,12)],fill='#ffffff')
for i in range(6):d.point((6+[0,1,2,3,2,1][i],8+i),fill='#eafcff');d.point((9-[0,1,2,3,2,1][i],8+i),fill='#1f6b34')
save(c)
write('data/eternia/worldgen/feature/uranium',{'type':'minecraft:ore','discard_chance_on_air_exposure':0.0,'size':5,'targets':[{'state':'eternia:uranium_ore','target':{'predicate_type':'minecraft:tag_match','tag':t}} for t in ('minecraft:deepslate_ore_replaceables','minecraft:stone_ore_replaceables')]})
write('data/eternia/worldgen/placed_feature/uranium',{'feature':'eternia:uranium','placement':[{'type':'minecraft:count','count':3},{'type':'minecraft:in_square'},{'type':'minecraft:height_range','height':{'type':'minecraft:trapezoid','min_inclusive':{'absolute':-64},'max_inclusive':{'absolute':24}}},{'type':'minecraft:biome'}]})
write('data/eternia/neoforge/biome_modifier/uranium',{'type':'neoforge:add_features','biomes':'#minecraft:is_overworld','features':'eternia:uranium','step':'underground_ores'})
s=lang.read_text()
for k,v in {**{'block.eternia.'+k:v for k,v in dict(uranium_ore='Uranium Ore',graphite_block='Block of Graphite',star_metal_block='Block of Star Metal',atomic_reactor='Atomic Reactor',atom_bomb='Atom Bomb',pacifying_field='Pacifying Field',star_metal_foundry='Star Metal Foundry',soul_reader='Soul Reader',gene_lab='Gene Lab').items()},
 **{'item.eternia.'+k:v for k,v in dict(raw_uranium='Raw Uranium',enriched_uranium='Enriched Uranium',fuel_rod='Fuel Rod',spent_fuel_rod='Spent Fuel Rod',geiger_counter='Geiger Counter',syringe='Syringe',gene_serum='Gene Serum').items()}}.items():
    if '"'+k+'"' not in s:s=s.replace('{\n','{\n  "'+k+'": "'+v+'",\n',1)
lang.write_text(s);json.loads(s)
for tag,names in (('mineable/pickaxe',AGE5),('needs_iron_tool',AGE5[:4]+('atom_bomb',))):
    p=r/('data/minecraft/tags/block/'+tag+'.json');t=json.loads(p.read_text()) if p.exists() else {'values':[]}
    for name in names:
        if 'eternia:'+name not in t['values']:t['values'].append('eternia:'+name)
    p.parent.mkdir(parents=True,exist_ok=True);p.write_text(json.dumps(t,indent=2)+'\n')

# ---- Age 6: the smasher and its ring, fusion, the Oversaturation Field, Teleport Pads, the Neutrino Bomb and the Soul Jar ----
tex6=dict(tex5,void='minecraft:block/obsidian',blue='minecraft:block/blue_concrete',lit='minecraft:block/pearlescent_froglight_side',sun='minecraft:block/ochre_froglight_side',end='minecraft:block/purpur_block')
def model6(name,els,**more): write('assets/eternia/models/'+name,{'parent':'minecraft:block/block','textures':tex6,**more,'elements':els})
# Barrel-shaped detector: rings of different metals round the place where the beams meet, open on all four sides.
smasher=[box(0,0,0,16,2,16,'stone'),box(1,2,1,14,2,14,'metal'),box(1,12,1,14,2,14,'metal'),box(0,14,0,16,2,16,'deep')]+[box(x,2,z,4,12,4,'blue') for x in (.5,11.5) for z in (.5,11.5)]+[
 box(x,5,z,3.4,1,3.4,'gold') for x in (.3,12.3) for z in (.3,12.3)]+[box(x,10,z,3.4,1,3.4,'gold') for x in (.3,12.3) for z in (.3,12.3)]+[box(5,5,5,6,6,6,'void'),box(6.5,6.5,4.6,3,3,6.8,'lit'),box(4.6,6.5,6.5,6.8,3,3,'lit'),
 box(4.5,4.5,0,7,7,1.5,'plate'),box(4.5,4.5,14.5,7,7,1.5,'plate'),box(0,4.5,4.5,1.5,7,7,'plate'),box(14.5,4.5,4.5,1.5,7,7,'plate'),box(6,14.6,6,4,1.5,4,'trim')]
# A doughnut of plasma inside coils that stand round it like ribs.
fusion=[box(0,0,0,16,2,16,'stone'),box(6.5,2,6.5,3,12,3,'wire'),box(3,6,3,10,4,2.5,'sun'),box(3,6,10.5,10,4,2.5,'sun'),box(3,6,5.5,2.5,4,5,'sun'),box(10.5,6,5.5,2.5,4,5,'sun'),box(0,14,0,16,2,16,'deep'),box(5,15.2,5,6,.8,6,'gold')]+[
 e for x in (1,13) for z in (1,13) for e in (box(x,2,z,2,12,2,'metal'),box(x-.3,7,z-.3,2.6,2,2.6,'red'))]+[e for a in (7,) for e in (box(a,3,1,2,10,1.6,'trim'),box(a,3,13.4,2,10,1.6,'trim'),box(1,3,a,1.6,10,2,'trim'),box(13.4,3,a,1.6,10,2,'trim'))]
# Four red poles, all turned inward, and the Mana they squeeze.
saturator=[box(0,0,0,16,3,16,'stone'),box(2,3,2,12,1,12,'metal'),box(6,5,6,4,8,4,'rune'),box(5.4,8,5.4,5.2,2,5.2,'lit')]+[e for a,b,w,d in ((1,6,2,4),(13,6,2,4),(6,1,4,2),(6,13,4,2)) for e in (box(a,4,b,w,7,d,'white'),)]+[
 box(3,5,6.5,2.4,5,3,'red'),box(10.6,5,6.5,2.4,5,3,'red'),box(6.5,5,3,3,5,2.4,'red'),box(6.5,5,10.6,3,5,2.4,'red'),box(5,13,5,6,1.2,6,'gold')]
pad=[box(0,0,0,16,3,16,'deep'),box(1,3,1,14,1.5,14,'metal'),box(2.5,4.5,2.5,11,.7,11,'void'),box(3.5,5,3.5,9,.5,9,'end'),box(5,5.3,5,6,.5,6,'lit')]+[box(x,3,z,2.4,3,2.4,'gold') for x in (0,13.6) for z in (0,13.6)]+[box(6.5,3.4,-.1,3,1.4,.6,'glow'),box(6.5,3.4,15.5,3,1.4,.6,'glow'),box(-.1,3.4,6.5,.6,1.4,3,'glow'),box(15.5,3.4,6.5,.6,1.4,3,'glow')]
# The Atom Bomb's casing, with a jacket of Star Metal that calls the Mana in.
neutrino=[box(1,0,2,14,2,3,'dark'),box(1,0,11,14,2,3,'dark'),box(3,2,1.5,10,10,11,'plate'),box(4,3,.5,8,8,1,'star'),box(5,4,-.1,6,6,.7,'lit'),box(2.5,3,3.5,11,8,2,'star'),box(2.5,3,7.5,11,8,2,'star'),box(4,1.5,3.5,8,11,2,'star'),box(4,1.5,7.5,8,11,2,'star'),
 box(4.5,3.5,12.5,7,7,2,'deep'),box(2.5,6.6,13,11,.8,3,'metal'),box(7.6,1.8,13,.8,10.4,3,'metal'),box(5.5,12.2,4.5,5,1,4,'stone'),box(6.2,13,5.2,1,.5,1,'red'),box(8.6,13,5.2,1,.5,1,'blue')]
for name,els in (('particle_smasher',smasher),('fusion_reactor',fusion),('oversaturation_field',saturator),('teleport_pad',pad),('neutrino_bomb',neutrino)):
    model6('block/'+name,els);plain(name,'block/'+name);write('assets/eternia/blockstates/'+name,{'variants':{'':{'model':'eternia:block/'+name}}})
model6('block/beam_pipe',[box(5.5,5.5,5.5,5,5,5,'plate')])
write('assets/eternia/models/block/beam_pipe_arm',{'textures':tex6,'elements':[box(6,6,0,4,4,6,'plate'),box(5,5,1.6,6,6,2.6,'blue'),box(4.7,7.2,1.9,6.6,1.6,2,'trim')]})
write('assets/eternia/blockstates/beam_pipe',{'multipart':[{'apply':{'model':'eternia:block/beam_pipe'}}]+[{'when':{k:'true'},'apply':{'model':'eternia:block/beam_pipe_arm',**v}} for k,v in turn.items()]})
model6('item/beam_pipe',[box(6,6,0,4,4,16,'plate'),box(5,5,2,6,6,4,'blue'),box(5,5,10,6,6,4,'blue'),box(4.7,7.2,3,6.6,1.6,2,'trim'),box(4.7,7.2,11,6.6,1.6,2,'trim')]);plain('beam_pipe','item/beam_pipe')
AGE6=('particle_smasher','beam_pipe','fusion_reactor','oversaturation_field','teleport_pad','neutrino_bomb')
for name in AGE6:write('data/eternia/loot_table/blocks/'+name,{'type':'minecraft:block','pools':[{'rolls':1,'condition':{'type':'minecraft:survives_explosion'},'entries':[{'type':'minecraft:item','name':'eternia:'+name}]}]})
c=canvas('heavy_hydrogen');d=c[1]
d.rectangle([5,1,10,3],fill='#b9bfc6',outline=O);d.rectangle([4,4,11,14],fill='#dfe5ea',outline=O);d.rectangle([5,6,10,12],fill='#2d7fd6');d.line([(5,6),(10,6)],fill='#8fd0ff');d.line([(5,5),(5,13)],fill='#ffffff')
for x,y in ((7,8),(8,8),(7,10),(9,10)):d.point((x,y),fill='#e6f6ff')
d.line([(4,13),(11,13)],fill='#7d858d');save(c)
c=canvas('soul_jar');d=c[1]
d.rectangle([5,1,10,3],fill='#e0b13a',outline=O);d.rectangle([3,4,12,14],fill='#163238',outline=O);d.line([(4,5),(4,13)],fill='#8fe9e2');d.ellipse([6,7,9,12],fill='#49e0d4');d.point([(7,9),(8,9)],fill='#e9ffff')
d.line([(7,6),(8,5)],fill='#49e0d4');d.line([(4,14),(11,14)],fill='#b07f22');d.rectangle([2,8,3,10],fill='#cf4038');d.rectangle([12,8,13,10],fill='#cf4038');save(c)
s=lang.read_text()
for k,v in {**{'block.eternia.'+k:v for k,v in dict(particle_smasher='Particle Smasher',beam_pipe='Beam Pipe',fusion_reactor='Fusion Reactor',oversaturation_field='Oversaturation Field',teleport_pad='Teleport Pad',neutrino_bomb='Neutrino Bomb').items()},
 **{'item.eternia.'+k:v for k,v in dict(heavy_hydrogen='Heavy Hydrogen',soul_jar='Soul Jar').items()}}.items():
    if '"'+k+'"' not in s:s=s.replace('{\n','{\n  "'+k+'": "'+v+'",\n',1)
lang.write_text(s);json.loads(s)
p=r/'data/minecraft/tags/block/mineable/pickaxe.json';t=json.loads(p.read_text())
for name in AGE6:
    if 'eternia:'+name not in t['values']:t['values'].append('eternia:'+name)
p.write_text(json.dumps(t,indent=2)+'\n')
p=r/'data/minecraft/tags/block/needs_iron_tool.json';t=json.loads(p.read_text())
for name in ('fusion_reactor','neutrino_bomb'):
    if 'eternia:'+name not in t['values']:t['values'].append('eternia:'+name)
p.write_text(json.dumps(t,indent=2)+'\n')
# ---- Age 7: the Nth Forge, the Garden Core, the two fields that end magic, the Nth Reader and the Phase Suit ----
tex7=dict(tex6,pale='minecraft:block/quartz_block_side',nth='minecraft:block/pearlescent_froglight_side',leaf='minecraft:block/flowering_azalea_leaves',moss='minecraft:block/moss_block',dead='minecraft:block/soul_soil',bone='minecraft:block/bone_block_side',spark='minecraft:block/diamond_block',ember='minecraft:block/magma')
def model7(name,els,**more): write('assets/eternia/models/'+name,{'parent':'minecraft:block/block','textures':tex7,**more,'elements':els})
# A pale crucible held by four golden claws, with a star's light in it.
nthforge=[box(0,0,0,16,3,16,'deep'),box(1,3,1,14,1,14,'gold'),box(3,4,3,10,4,10,'void'),box(3.5,8,3.5,9,.6,9,'sun'),box(2,7,2,12,2,1.5,'pale'),box(2,7,12.5,12,2,1.5,'pale'),box(2,7,3.5,1.5,2,9,'pale'),box(12.5,7,3.5,1.5,2,9,'pale'),
 box(6,10.5,6,4,2,4,'nth'),box(0,14,0,16,2,16,'pale'),box(4,13,4,8,1,8,'gold')]+[e for x in (.4,13.1) for z in (.4,13.1) for e in (box(x,4,z,2.5,10,2.5,'gold'),box(x+.5,5,z+.5,1.5,8,1.5,'nth'))]
# A light between two halves of a golden shell, with a little of the Garden growing at its foot.
gardencore=[box(0,0,0,16,2,16,'pale'),box(1,2,1,14,1.2,14,'moss'),box(4.5,5,4.5,7,7,7,'sun'),box(6.8,3,6.8,2.4,10,2.4,'nth'),box(0,14,0,16,2,16,'pale'),box(4,13,4,8,1,8,'gold'),box(7,3,7,2,2,2,'gold')]+[box(x,2,z,2,12,2,'gold') for x in (.5,13.5) for z in (.5,13.5)]+[
 box(1.5,3.2,6,2,2.4,4,'leaf'),box(12.5,3.2,6,2,3,4,'leaf'),box(6,3.2,1.5,4,1.8,2,'leaf'),box(6,3.2,12.5,4,2.8,2,'leaf')]
# Coils facing each other crosswise round a needle that can't decide.
nullifier=[box(0,0,0,16,3,16,'stone'),box(2,3,2,12,1,12,'plate'),box(7,4,7,2,10,2,'spark'),box(6,7.5,6,4,3,4,'glow'),box(5,14,5,6,1.4,6,'plate')]+[box(x,4,4,2.2,9,8,'white') for x in (1.2,12.6)]+[box(4,4,z,8,9,2.2,'deep') for z in (1.2,12.6)]+[
 box(x,6,5,.8,5,6,'spark') for x in (.7,14.5)]+[box(5,6,z,6,5,.8,'spark') for z in (.7,14.5)]
# One long south pole over soul soil, in ribs of bone.
decayer=[box(0,0,0,16,3,16,'stone'),box(2,3,2,12,1.4,12,'dead'),box(5.5,4.4,5.5,5,8,5,'white'),box(5,11,5,6,1.4,6,'void'),box(6.5,12.4,6.5,3,2.6,3,'rune'),box(7.2,15,7.2,1.6,1,1.6,'void')]+[
 e for a in (2,12.5) for b in (5,9.4) for e in (box(a,4,b,1.5,8,1.6,'bone'),box(b,4,a,1.6,8,1.5,'bone'))]+[box(2,11,5,2.8,1.4,6,'bone'),box(11.2,11,5,2.8,1.4,6,'bone'),box(5,11,2,6,1.4,2.8,'bone'),box(5,11,11.2,6,1.4,2.8,'bone')]
# The Soul Reader's arch, taller and pale, looking out of an eye of Nth Metal. It faces north.
nthreader=[box(0,0,2,16,2,14,'deep'),box(1,2,6,14,12,9,'pale'),box(0,14,3,16,2,13,'gold'),box(1,2,3,2.5,12,3,'gold'),box(12.5,2,3,2.5,12,3,'gold'),box(4,4.5,5.2,8,7,1,'void'),box(5,6,4.6,6,4,1,'nth'),box(7,7,4.2,2,2,.8,'void'),
 box(3.6,2.4,5.4,8.8,1,.8,'rune'),box(15,4,8,.7,7,4,'nth'),box(.3,4,8,.7,7,4,'nth'),box(4,4,14.8,8,7,.8,'deep')]
AGE7=('nth_forge','garden_core','nullifying_field','decaying_field','nth_reader')
for name,els in zip(AGE7,(nthforge,gardencore,nullifier,decayer,nthreader)):
    model7('block/'+name,els);plain(name,'block/'+name)
    if name!='nth_reader':write('assets/eternia/blockstates/'+name,{'variants':{'':{'model':'eternia:block/'+name}}})
    write('data/eternia/loot_table/blocks/'+name,{'type':'minecraft:block','pools':[{'rolls':1,'condition':{'type':'minecraft:survives_explosion'},'entries':[{'type':'minecraft:item','name':'eternia:'+name}]}]})
write('assets/eternia/blockstates/nth_reader',{'variants':{'facing='+f:{'model':'eternia:block/nth_reader',**turn[f]} for f in ('north','east','south','west')}})
# The Phase Suit: the Exo-Suit's plate over a frame that is not quite here.
S,L,D,C,CL,B='#6a5f86','#d9cff5','#3a3352','#e2b64a','#fbe7a6','#f2c8ff'
c=canvas('phase_chestplate');d=c[1]
d.polygon([(1,3),(5,1),(6,3),(9,3),(10,1),(14,3),(14,8),(12,8),(12,14),(3,14),(3,8),(1,8)],fill=S,outline=O);d.line([(2,3),(4,2)],fill=L);d.line([(4,5),(4,12)],fill=L);d.line([(11,5),(11,13)],fill=D)
d.polygon([(7,4),(8,4),(10,7),(8,10),(7,10),(5,7)],fill=B,outline=C);d.rectangle([7,6,8,8],fill='#ffffff');d.line([(5,12),(10,12)],fill=C);d.point((2,6),fill=C);d.point((13,6),fill=C);d.point((1,11),fill=B);d.point((14,12),fill=B);save(c)
im=Image.open(r/'assets/eternia/textures/entity/equipment/humanoid/exo.png').convert('RGBA');px=im.load()
swap={'8b9199':S,'dfe3e6':L,'565c63':D,'c8744f':C,'f0b08d':CL,'6fd6ff':B,'3a3d42':'#2a2440'}
for y in range(32):
    for x in range(64):
        k='%02x%02x%02x'%px[x,y][:3]
        if px[x,y][3] and k in swap:px[x,y]=tuple(int(swap[k][i:i+2],16) for i in (1,3,5))+(255,)
im.save(r/'assets/eternia/textures/entity/equipment/humanoid/phase.png')
write('assets/eternia/equipment/phase',{'layers':{'humanoid':[{'texture':'eternia:phase'}]}})
s=lang.read_text()
for k,v in {**{'block.eternia.'+k:v for k,v in dict(nth_forge='Nth Forge',garden_core='Garden Core',nullifying_field='Nullifying Field',decaying_field='Decaying Field',nth_reader='Nth Reader').items()},'item.eternia.phase_chestplate':'Phase Suit Chestplate'}.items():
    if '"'+k+'"' not in s:s=s.replace('{\n','{\n  "'+k+'": "'+v+'",\n',1)
lang.write_text(s);json.loads(s)
for tag,names in (('mineable/pickaxe',AGE7),('needs_iron_tool',('nth_forge',))):
    p=r/('data/minecraft/tags/block/'+tag+'.json');t=json.loads(p.read_text())
    for name in names:
        if 'eternia:'+name not in t['values']:t['values'].append('eternia:'+name)
    p.write_text(json.dumps(t,indent=2)+'\n')
# ---- Age 8: solid light, the Star Engine, the Anti-Energy Field, the Second Self, the Singularity Bomb, the Starship and the Xenari ----
r_block=r/'assets/eternia/textures/block'
def flat(name,paint):
    im=Image.new('RGBA',(16,16));paint(ImageDraw.Draw(im));im.save(r_block/(name+'.png'))
def lightpaint(d):
    d.rectangle([0,0,15,15],fill=(110,225,255,92))
    for i in range(0,16,4):d.line([(i,0),(i,15)],fill=(170,240,255,120));d.line([(0,i),(15,i)],fill=(170,240,255,120))
    d.rectangle([0,0,15,15],outline=(214,250,255,190))
flat('hard_light',lightpaint)
def skin(d):   # Xenari skin: smooth, pale lilac, with fine lines of light under it
    d.rectangle([0,0,15,15],fill='#a99bd0')
    for x,y in ((1,2),(6,5),(12,3),(3,10),(9,12),(14,8),(5,14)):d.line([(x,y),(x+1,y)],fill='#bfb3e0')
    for x,y in ((4,1),(10,7),(2,6),(13,13),(7,9)):d.point((x,y),fill='#8f80bb')
    d.line([(8,0),(8,15)],fill='#9a8cc6')
flat('xenari_skin',skin)
def cloth(d):
    d.rectangle([0,0,15,15],fill='#2b2f4a')
    for y in (3,8,13):d.line([(0,y),(15,y)],fill='#363c60')
    d.line([(7,0),(7,15)],fill='#7fe9ff');d.line([(8,0),(8,15)],fill='#3f9fc4')
flat('xenari_cloth',cloth)
def eye(d):
    d.rectangle([0,0,15,15],fill='#0c1020');d.rectangle([2,3,13,12],fill='#123048');d.rectangle([4,5,9,9],fill='#7fe9ff');d.rectangle([5,5,6,6],fill='#f2feff')
flat('xenari_eye',eye)
tex8=dict(tex7,light='eternia:block/hard_light',skin='eternia:block/xenari_skin',cloth='eternia:block/xenari_cloth',eye='eternia:block/xenari_eye',hull='minecraft:block/white_concrete',edge='minecraft:block/light_gray_concrete',cyan='minecraft:block/light_blue_concrete',crying='minecraft:block/crying_obsidian',black='minecraft:block/black_concrete',mirror='minecraft:block/light_blue_stained_glass')
def model8(name,els,**more): write('assets/eternia/models/'+name,{'parent':'minecraft:block/block','textures':tex8,**more,'elements':els})
write('assets/eternia/models/block/hard_light',{'parent':'minecraft:block/cube_all','textures':{'all':'eternia:block/hard_light'}})
write('assets/eternia/blockstates/hard_light',{'variants':{'':{'model':'eternia:block/hard_light'}}})
# Faces north: three lenses in a white shell. A lamp on top says bridge (flat) or wall (upright).
emit=[box(0,0,1,16,16,15,'hull'),box(1,1,0,14,14,1,'edge')]+[box(x,6,-.6,3,4,1,'cyan') for x in (2,6.5,11)]+[box(-.2,4,4,.4,1,10,'cyan'),box(15.8,4,4,.4,1,10,'cyan'),box(3,16,3,10,.4,10,'edge')]
model8('block/hard_light_emitter',emit+[box(4,16.4,7,8,.5,2,'cyan')]);model8('block/hard_light_emitter_wall',emit+[box(7,16.4,4,2,2,8,'cyan')])
write('assets/eternia/blockstates/hard_light_emitter',{'variants':{'facing=%s,wall=%s'%(f,w):{'model':'eternia:block/hard_light_emitter'+('_wall' if w=='true' else ''),**turn[f]} for f in ('north','east','south','west') for w in ('false','true')}})
# A dish that looks straight up, gold inside, on a white foot.
engine=[box(0,0,0,16,2,16,'edge'),box(4,2,4,8,4,8,'hull'),box(5.5,3,3.7,5,2,8.6,'cyan'),box(3.7,3,5.5,8.6,2,5,'cyan'),box(2,6,2,12,1.5,12,'gold'),box(0,7.5,0,16,2,2,'hull'),box(0,7.5,14,16,2,2,'hull'),box(0,7.5,2,2,2,12,'hull'),box(14,7.5,2,2,2,12,'hull'),
 box(2,7.5,2,12,.4,12,'sun'),box(7.4,7.5,7.4,1.2,7,1.2,'edge'),box(6.4,14,6.4,3.2,1.6,3.2,'cyan')]+[box(x,9.5,z,1.4,4,1.4,'gold') for x in (.4,14.2) for z in (.4,14.2)]
# A cage of crying obsidian that holds nothing at all.
dorm=[box(0,0,0,16,3,16,'black'),box(0,13,0,16,3,16,'black'),box(5,5,5,6,6,6,'crying'),box(6.5,3,6.5,3,2,3,'pale'),box(6.5,11,6.5,3,2,3,'pale'),box(3,16,3,10,.4,10,'rune')]+[box(x,3,z,2.4,10,2.4,'crying') for x in (.6,13) for z in (.6,13)]
# A body of white plates sits with folded arms and waits, an Aetherium spine up its back.
second=[box(1,0,1,14,2,14,'edge'),box(4,2,9,8,14,3,'hull'),box(4.5,2,4,3,4,6,'edge'),box(8.5,2,4,3,4,6,'edge'),box(4,6,5,8,7,5,'hull'),box(6.6,8.6,4.6,2.8,2.8,.6,'cyan'),box(2.4,7,5.4,1.8,5.6,3.4,'edge'),box(11.8,7,5.4,1.8,5.6,3.4,'edge'),
 box(2.8,6.6,3,2.4,1.8,4,'edge'),box(10.8,6.6,3,2.4,1.8,4,'edge'),box(5.2,13.4,4.6,5.6,5.6,5.6,'hull'),box(5.8,15.2,4.2,4.4,1.6,.6,'cyan'),box(7.2,2,12,1.6,16,1,'nth'),box(5.6,4,12,4.8,1,1.4,'gold'),box(5.6,9,12,4.8,1,1.4,'gold'),box(5.6,14,12,4.8,1,1.4,'gold')]
# Three rings round something black.
hole=[box(3,0,3,10,1.6,10,'edge'),box(5,5,5,6,6,6,'black'),box(5.8,4.2,5.8,4.4,7.6,4.4,'black')]+[box(1,7.4,a,14,1.2,1.2,'gold') for a in (1,13.8)]+[box(a,7.4,2.2,1.2,1.2,11.6,'gold') for a in (1,13.8)]+[
 box(7.4,1.4,a,1.2,13.4,1.2,'nth') for a in (2,12.8)]+[box(7.4,a,3.2,1.2,1.2,9.6,'nth') for a in (1.4,13.6)]+[box(2.6,a,7.4,10.8,1.2,1.2,'cyan') for a in (2.6,12.4)]+[box(a,3.8,7.4,1.2,8.6,1.2,'cyan') for a in (2.6,12.2)]
AGE8=('hard_light_emitter','star_engine','anti_energy_field','second_self','singularity_bomb')
for name,els in (('star_engine',engine),('anti_energy_field',dorm),('second_self',second),('singularity_bomb',hole)):
    model8('block/'+name,els)
    write('assets/eternia/blockstates/'+name,{'variants':{'':{'model':'eternia:block/'+name}}})
for name in AGE8:
    plain(name,'block/'+name)
    write('data/eternia/loot_table/blocks/'+name,{'type':'minecraft:block','pools':[{'rolls':1,'condition':{'type':'minecraft:survives_explosion'},'entries':[{'type':'minecraft:item','name':'eternia:'+name}]}]})
# The Starship points north: a white wedge with a glass nose, two stub wings and two fusion drives.
ship=[box(5,3,1,6,2,13,'hull'),box(5.6,5,5,4.8,.5,7.5,'edge'),box(6,3.4,-1.6,4,1.4,3,'hull'),box(5.7,5,1.6,4.6,1.5,3.4,'mirror'),box(5,5,1.4,.5,1,11,'hull'),box(10.5,5,1.4,.5,1,11,'hull'),box(5.4,5,12.4,5.2,2.6,1.6,'hull'),
 box(1,3.4,7,4,.8,5,'hull'),box(11,3.4,7,4,.8,5,'hull'),box(-.4,3.2,8,1.5,1.2,5,'cyan'),box(14.9,3.2,8,1.5,1.2,5,'cyan'),box(3.4,3.2,10,2,2,5,'edge'),box(10.6,3.2,10,2,2,5,'edge'),box(3.7,3.5,14.8,1.4,1.4,.6,'cyan'),box(10.9,3.5,14.8,1.4,1.4,.6,'cyan'),
 box(7.6,7.4,11.6,.8,2.4,2.6,'cyan'),box(6.2,2.6,3,3.6,.5,8,'edge'),box(4,2,4,.8,1,.8,'edge'),box(11.2,2,4,.8,1,.8,'edge'),box(7.6,2,12,.8,1,.8,'edge')]
write('assets/eternia/models/block/starship_body',{'textures':tex8,'elements':ship});plain('starship_body','block/starship_body')
model8('item/starship',ship,display={'gui':{'rotation':[30,225,0],'scale':[.62,.62,.62],'translation':[0,1.4,0]},'ground':{'scale':[.4,.4,.4]},'firstperson_righthand':{'rotation':[0,45,0],'scale':[.4,.4,.4]},'thirdperson_righthand':{'rotation':[70,45,0],'scale':[.4,.4,.4]}});plain('starship','item/starship')
# The Xenari, part by part. Every part is drawn round (8,8,8), which is the joint it turns on.
model8('block/xenari_body',[box(5.4,3,6.6,5.2,10,2.8,'cloth'),box(4.6,10.4,6.2,6.8,2.6,3.6,'cloth'),box(5.8,1,6.8,4.4,2.4,2.4,'skin'),box(5,-2.6,6.3,6,4.4,3.4,'cloth'),box(7.2,13,7.2,1.6,3,1.6,'skin'),box(6.9,9,6.2,2.2,2.2,.6,'cyan')])
model8('block/xenari_head',[box(6,8,5.8,4,2,4,'skin'),box(5.3,9.6,5.4,5.4,4,5.4,'skin'),box(5.7,13.4,6.4,4.6,1.6,5.2,'skin'),box(6.3,14,8.6,3.4,1.4,4.2,'skin'),box(5.5,10.2,5.1,1.9,1.9,.5,'eye'),box(8.6,10.2,5.1,1.9,1.9,.5,'eye'),box(7.7,12.4,5.2,.6,1,.4,'cyan')])
model8('block/xenari_arm',[box(7.2,1.4,7.2,1.6,7.2,1.6,'cloth'),box(7.3,-5.2,7.3,1.4,6.8,1.4,'skin'),box(7,-2.4,7,2,1.2,2,'cyan'),box(7.1,-7.6,7.4,.5,2.6,.6,'skin'),box(7.8,-7.9,7.4,.5,2.8,.6,'skin'),box(8.4,-7.4,7.4,.5,2.4,.6,'skin')])
model8('block/xenari_leg',[box(7,.4,7,2,8,2,'cloth'),box(7.2,-6.6,7.4,1.6,7.2,1.6,'cloth'),box(6.9,-8,6,2.2,1.6,3.6,'edge')])
for n in ('body','head','arm','leg'):plain('xenari_'+n,'block/xenari_'+n)
c=canvas('sun_mirror');d=c[1]
d.polygon([(8,0),(14,4),(14,11),(8,15),(1,11),(1,4)],fill='#f2c84b',outline=O);d.polygon([(8,2),(12,5),(12,10),(8,13),(3,10),(3,5)],fill='#ffeaa0');d.line([(4,9),(9,4)],fill='#ffffff');d.line([(6,10),(11,5)],fill='#fff8dc');d.rectangle([7,7,8,8],fill='#6f7780');save(c)
c=canvas('xenari_part');d=c[1]
d.polygon([(3,4),(8,1),(13,4),(13,11),(8,14),(3,11)],fill='#e8eaf0',outline=O);d.line([(4,5),(8,3)],fill='#ffffff');d.ellipse([5,5,10,10],fill='#123048',outline='#7fe9ff');d.rectangle([7,7,8,8],fill='#f2feff')
for x,y in ((4,10),(11,5),(8,12)):d.point((x,y),fill='#7fe9ff')
d.line([(12,12),(14,14)],fill='#a99bd0');d.point((2,13),fill='#7fe9ff');save(c)
c=canvas('light_blade');d=c[1]
d.line([(4,11),(14,1)],fill='#7fe9ff',width=3);d.line([(5,10),(14,1)],fill='#f4ffff');d.polygon([(1,12),(4,9),(7,12),(4,15)],fill='#e8eaf0',outline=O);d.line([(1,14),(3,12)],fill='#4a5262',width=2);d.point((4,12),fill='#7fe9ff');d.point((14,1),fill='#ffffff');save(c,True)
s=lang.read_text()
for k,v in {**{'block.eternia.'+k:v for k,v in dict(hard_light_emitter='Hard Light Emitter',hard_light='Hard Light',star_engine='Star Engine',anti_energy_field='Anti-Energy Field',second_self='Second Self',singularity_bomb='Singularity Bomb').items()},
 **{'item.eternia.'+k:v for k,v in dict(sun_mirror='Sun Mirror',xenari_part='Xenari Part',light_blade='Light Blade',starship='Starship').items()},'entity.eternia.xenari':'Xenari','entity.eternia.starship':'Starship','biome.eternia.xenar':'Xenar'}.items():
    if '"'+k+'"' not in s:s=s.replace('{\n','{\n  "'+k+'": "'+v+'",\n',1)
lang.write_text(s);json.loads(s)
for tag,names in (('mineable/pickaxe',AGE8),('needs_iron_tool',('star_engine','second_self','singularity_bomb'))):
    p=r/('data/minecraft/tags/block/'+tag+'.json');t=json.loads(p.read_text())
    for name in names:
        if 'eternia:'+name not in t['values']:t['values'].append('eternia:'+name)
    p.write_text(json.dumps(t,indent=2)+'\n')


# Refresh the two item-part-rendered creature skins after generating their boxes.
from science_creature_materials import main as paint_science_creatures
paint_science_creatures(r / 'assets/eternia')
