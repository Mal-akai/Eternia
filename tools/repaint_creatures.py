#!/usr/bin/env python3
"""Regenerate only living creature PNGs from the original model builders.

Does not write geometry, animations, items, registry or gameplay data. Every
model's live atlas placement is compared against the builder before painting.
Run from repository root: python tools/repaint_creatures.py
Dependencies: Pillow, numpy. Optional --geometry-dir is for detached art review.
"""
import argparse,json
from pathlib import Path
from PIL import Image

A=Path(__file__).resolve().parents[1]/'src/main/resources/assets/eternia'
T=A/'textures/entity'
parser=argparse.ArgumentParser()
parser.add_argument('--geometry-dir',type=Path,default=A/'geo')
parser.add_argument('--group',choices=['all','creatures','dragons','mimics','mythical','boss','fun','death','raven'],default='all')
args=parser.parse_args()

def check_geo(name,bones,w,h):
    file=args.geometry_dir/(name+'.geo.json')
    if not file.exists(): file=args.geometry_dir/(name+'.json')
    live=json.loads(file.read_text())['minecraft:geometry'][0]
    assert (w,h)==(live['description']['texture_width'],live['description']['texture_height']),name+' texture dimensions differ'
    def signature(b):
        # UV placement + box dimensions are the important constraints. Bone pivots
        # and poses are intentionally not written, even if they have changed.
        return [(bone['name'],[(cb['size'],cb['uv']) for cb in bone.get('cubes',[])]) for bone in b if bone.get('cubes')]
    assert signature(bones)==signature(live['bones']),name+' builder no longer matches the live UV layout; do not overwrite'
def save(path,skin,glow=None):
    assert skin.mode=='RGBA' and skin.getbbox(),path+' empty'
    file=T/(path+'.png');file.parent.mkdir(parents=True,exist_ok=True);skin.save(file)
    if glow is not None:
        assert glow.size==skin.size and glow.mode=='RGBA'
        # The emissive image never extends beyond a transparent colour surface.
        assert not any(a and not b for a,b in zip(glow.getchannel('A').getdata(),skin.getchannel('A').getdata()))
        glow.save(T/(path+'_glow.png'))
def creatures():
    import generate_creatures as c
    for i,cr in enumerate(c.R):
        if not cr['art']:continue
        g=c.Geo();c.RIGS[cr['rig']](g,cr);w,h=c.pack(g.cubes)
        for b in g.bones:
            b['cubes']=[{'size':x['size'],'uv':x['uv']} for x in g.cubes if x['bone']==b['name']]
        check_geo(cr['id'],g.bones,w,h)
        save('creature/'+cr['id'],c.paint(cr,g.cubes,w,h,1000+i))
    import generate_ghoul as g
    m=g.ghoul();g.pack(m.cubes)
    for b in m.bones:
        b['cubes']=[{'size':list(c['size']),'uv':list(c['at'])} for c in m.cubes if c['bone']==b['name']]
    check_geo('ghoul',m.bones,g.SIZE,g.SIZE)
    save('creature/ghoul',g.paint(m))
def dragons():
    import generate_dragon_builds as d
    for e in d.ELEMENTS:
        for name,b in d.BUILDS.items():
            d.model(b,e);jobs,_=d.layout();skin,glow=d.sheet(jobs);d.finish()
            key='dragon_build/'+name+'_'+e
            check_geo(key,d.bones,d.TEX,d.TALL);save(key,skin,glow)
        print('dragon',e,flush=True)
def packed(m,gm,name,mimic=False):
    gm.pack(m.cubes)
    for b in m.bones:
        b['cubes']=[{'size':list(c['size']),'uv':{f:{'uv':[r[0],r[1]],'uv_size':[r[2],r[3]]} for f,r in (c['faces'] if mimic and 'faces' in c else gm.layout(c)).items()}} for c in m.cubes if c['bone']==b['name']]
    check_geo(name,m.bones,gm.SKIN,gm.SKIN)
def mimics():
    import generate_mimics as g
    for name,info in g.MIMICS.items():
        m,*_=info['build']();packed(m,g,name,True);s,l=g.paint(m);save('mimic/'+name,s,l)
def mythical():
    import generate_mythical_beasts as g
    for make in g.BEASTS:
        g.bones.clear(); g.by.clear(); g.boxes.clear()
        name,_=make();s,heat,used=g.sheets()
        tall=next(z for z in (64,128,256,512,1024) if z>=used+1)
        s,heat=s.crop((0,0,g.TEX,tall)),heat.crop((0,0,g.TEX,tall))
        key='mythical/'+name
        check_geo(key,g.bones,g.TEX,tall);save(key,s)
        for level,floor in enumerate((228,150,80,1)):
            glow=Image.new('RGBA',s.size);glow.paste(g.heated(s,level) if name=='ohmen' else s,mask=heat.point(lambda v,f=floor:255 if v>=f else 0));glow.save(T/(key+'_glow_'+str(level)+'.png'))
def boss():
    import generate_bosses as b
    g=b.g
    for make in (b.rentfree,b.vacancy):
        g.bones.clear();g.by.clear();g.boxes.clear()
        name,_=make();s,heat,used=g.sheets();tall=next(z for z in (64,128,256,512,1024) if z>=used+1)
        s,heat=s.crop((0,0,g.TEX,tall)),heat.crop((0,0,g.TEX,tall))
        key='boss/'+name;check_geo(key,g.bones,g.TEX,tall)
        glow=Image.new('RGBA',s.size);glow.paste(s,mask=heat);save(key,s,glow)
def fun():
    import generate_fun as f
    import generate_mimics as gm
    for name,make in [('goldie',f.goldie),('present',f.present)]:
        m=make();packed(m,gm,name);s,l=gm.paint(m);f.touch_up(m,s,l);save('fun/'+name,s,l)
def death():
    import generate_death as d
    import generate_mimics as gm
    m=d.reaper();packed(m,gm,'reaper');s,l=gm.paint(m);d.touch_up(m,s,l);save('death/reaper',s,l)
def raven():
    import generate_raven as r
    import generate_mimics as gm
    m=r.raven();packed(m,gm,'raven');s,l=gm.paint(m);r.gf.touch_up(m,s,l);r.touch_up(m,s,l);save('raven/raven',s,l)

# Use isolated processes because the original model builders share mutable palette
# tables and the boss module overrides the mythical painter.
if args.group=='all':
    import subprocess,sys
    for group in ('creatures','dragons','mimics','mythical','boss','fun','death','raven'):
        subprocess.run([sys.executable,__file__,'--group',group,'--geometry-dir',str(args.geometry_dir)],check=True)
else:
    globals()[args.group]()
    print('validated and painted',args.group,flush=True)
