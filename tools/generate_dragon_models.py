#!/usr/bin/env python3
"""Original Eternia dragon art; compatible with the native graybox skeleton.

Run from repo: python tools/generate_dragon_models.py
Pillow required. Existing graybox animations remain the animation contract.
"""
import json, math
from pathlib import Path
from PIL import Image, ImageDraw
from dragonkind_style import BONE, lerp, palette

ROOT=Path(__file__).resolve().parents[1]
ASSETS=ROOT/'src/main/resources/assets/eternia'
RIG=json.loads((ASSETS/'geo/graybox_dragon.geo.json').read_text())['minecraft:geometry'][0]['bones']
TEX=512
FACES=('north','east','south','west','up','down')
# Which of the three bodies each element wears. Colours live in dragonkind_style.
FAMILIES={'plated':('inferno','withered','earth'),'crested':('glacial','light','lightning','thunder'),
          'streamlined':('tempest','water','acid','psychic','poison')}
BODY={name:family for family,names in FAMILIES.items() for name in names}
def mk_geometry(family):
    bones=[{k:b[k] for k in ('name','parent','pivot') if k in b} for b in RIG]
    by={b['name']:b for b in bones}; materials=[]
    def box(b,o,s,m='hide',rotation=None,pivot=None,faces=None,flip=False):
        c={'origin':o,'size':s}
        if rotation:c.update(rotation=rotation,pivot=pivot or o)
        by[b].setdefault('cubes',[]).append(c); materials.append((c,m,faces,flip,b))
    def sym(b, x,y,z,w,h,d,m='hide',rotation=None):
        box(b,[x,y,z],[w,h,d],m,rotation,[x,y,z] if rotation else None)
        box(b,[-x-w,y,z],[w,h,d],m, [rotation[0],-rotation[1],-rotation[2]] if rotation else None,[-x,y,z] if rotation else None)
    heavy=family=='plated'; crown=family=='crested'; sleek=family=='streamlined'
    # Torso and shoulders: narrower waist, shaped upper and lower rib cage.
    box('body',[-8,15,-13],[16,13,28])
    box('body',[-10 if heavy else -7.5,21,-11],[20 if heavy else 15,9 if heavy else 7,23],'plate')
    box('body',[-6.5,13,-12],[13,5,25],'belly')
    box('body',[-6,18,10],[12,9,7])
    box('chest',[-8,15,-23],[16,13,12])
    box('chest',[-6,12,-23],[12,6,11],'belly')
    sym('chest',6,19,-21,3 if heavy else 2,8,9,'plate')
    for z in (-9,-3,3,9):
        sym('body',7,19,z,3 if heavy else 1.5,6,5,'flank')
    # Sculpted articulated neck; overlapping small throat plates and dorsal crest.
    for i,(z,w,y,h) in enumerate([(-30,8,22,8),(-37,7,23,7),(-44,6,24,7),(-50,6,25,7)],1):
        b=f'neck{i}';box(b,[-w/2,y,z],[w,h,9 if i<4 else 8])
        box(b,[-w*.35,y-1,z+1],[w*.7,3,7],'belly')
        if sleek:
            box(b,[-.8,y+h-0.5,z+1],[1.6,2.5,6],'crest')
        else:
            box(b,[-1.3,y+h-1,z+2],[2.6,4 if heavy else 5,3.5],'crest',[24,0,0],[0,y+h,z+4])
    # Low sloping muzzle, distinct jaw hinge and broad cheekbone. Eyes have separate animation bone;
    # recess them between skull and overhanging brows rather than on the snout tip.
    headw=10 if heavy else 9
    box('head',[-headw/2,28,-56],[headw,7,9])
    box('head',[-3.8,28,-63],[7.6,4,8])
    box('head',[-3,28,-66],[6,3,4],'muzzle')
    box('head',[-3.2,31,-62],[6.4,2,7],'plate')
    sym('head',3.6,27,-57,2,2.6,6,'plate')
    sym('head',3.8,32.5,-58,2,2,7,'plate')
    sym('head',4,29,-51,1.8,4,2,'plate')
    # nearly flush black eye sockets front/back bounded by brow; pupil visible at head sides
    for sign in (-1,1):
        x=sign*(headw/2+0.09)
        box('eyes',[x-.08 if sign==1 else x,30,-56.4],[.16,2.55,4.2],'eye',faces=('east',) if sign==1 else ('west',),flip=sign==1)
        # nostril on side of nose, scaled as paint layer
        x=sign*3.05
        box('head',[x-.05 if sign==1 else x,29.6,-65.5],[.1,1.1,1.6],'nostril',faces=('east',) if sign==1 else ('west',))
    box('lowerjaw',[-3.4,25.3,-65],[6.8,2.2,10.7],'belly')
    box('lowerjaw',[-3,27.55,-64],[6,0.3,8],'mouth')
    # Small upper teeth and lower-jaw tusks.
    for z in (-64,-61,-58):
        sym('head',2.6,26.75,z,.85,1.4,1.05,'tooth')
    sym('lowerjaw',2.3,27.3,-60,.9,1.4,1.1,'tooth')
    for sign,b in ((1,'lefthorn'),(-1,'righthorn')):
        base=2.4 if heavy else 3
        x=sign*base
        if heavy:
            box(b,[x-1.1,33.5,-51],[2.2,2.7,7],'horn',[-20,sign*13,0],[x,34,-50])
            box(b,[x-1.2,35,-46],[1.8,2,6],'horn',[-30,sign*16,0],[x,35,-45])
            box(b,[x-1.5,37,-42],[1.3,1.5,3.8],'horn',[-40,0,0],[x,37,-42])
        elif crown:
            box(b,[x-1,33.3,-51],[2,9,2.8],'horn',[18,0,-sign*17],[x,34,-50])
            box(b,[x-1.3,40,-49],[1.6,5,2.1],'horn',[28,0,-sign*24],[x,40,-49])
            box(b,[x-1.2,34,-49],[2,3,5],'crest',[-14,sign*20,0],[x,34,-49])
        else:
            box(b,[x-.8,33.5,-50],[1.6,1.8,6.5],'horn',[-13,sign*20,0],[x,34,-50])
            box(b,[x-.75,34,-45],[1.5,1.3,6],'horn',[-7,sign*25,0],[x,34,-45])
            # Streamlined lateral fins behind eyes.
            box('head',[sign*5-(3.7 if sign<0 else 0),29,-51],[3.7,4,5],'crest',[0,sign*20,sign*20],[sign*5,31,-51])
    # Dorsal scutes have a rich family-specific silhouette.
    for z in (-18,-12,-6,0,6,12):
        b='chest' if z==-18 else 'body'; y=28.5 if z==-18 else 29
        box(b,[-1.5 if heavy else -.9,y-.3,z],[3 if heavy else 1.8,4.5 if heavy else 5 if crown else 2.8,4.8],'crest',[25,0,0],[0,y,z+1])
    # Tail remains the original four-joint structure, with a terminal blade or vane.
    for i,(z,w,y,h,L) in enumerate([(15,11,17,10,13),(26,8,18,8,13),(37,5.6,18.8,6,13),(48,3.6,19.4,4,12)],1):
        b=f'tail{i}'
        box(b,[-w/2,y,z],[w,h,L])
        box(b,[-w*.34,y-.45,z],[w*.68,2,L-1],'belly')
        for zz in (z+1,z+7):
            box(b,[-1 if i<3 else -.65,y+h-.5,zz],[2 if i<3 else 1.3,3 if heavy else 4 if crown else 2.2,4],'crest',[20,0,0],[0,y+h,zz])
    if heavy:
        box('tail4',[-2.6,19.4,55],[5.2,4.2,5.5],'plate')
        box('tail4',[-1.4,22,57],[2.8,3.4,5],'crest',[24,0,0],[0,22,57])
    else:
        box('tail4',[-.6,17,53],[1.2,10 if crown else 8,10],'crest',faces=('east','west'))
    # Four weight-bearing legs, digitigrade-looking layered ankles, three individual claws.
    for side,sign in (('left',1),('right',-1)):
        for limb,cx,z,w in [('front',7.5,-16,5),('back',8,9,6)]:
            leg=side+limb+'leg';foot=side+limb+'foot';x=sign*cx
            box(leg,[x-w/2,8,z-3],[w,11 if limb=='front' else 12,6 if limb=='front' else 8])
            box(leg,[x-w/2-.35,13,z-3.4],[w+.7,5,6.8],'plate')
            box(foot,[x-w/2+.25,2,z-2.8],[w-.5,7,5.6])
            box(foot,[x-w/2-.25,0,z-4.8],[w+.5,3,6.5],'plate')
            for j in (-1,0,1):
                box(foot,[x+j*(w/3)-.55,.1,z-6.1],[1.1,1.4,2.15],'tooth')
    # Articulated wings. Planar membrane is cut out into a scalloped profile with
    # veins, not a rectangular gray slab; physical leading spar, knuckles and claws.
    for side,sign in (('left',1),('right',-1)):
        def span(b,x,z,w,d,m,hh=0,yy=29.5,rot=None,piv=None,faces=None):
            box(b,[x if sign==1 else -x-w,yy,z],[w,hh,d],m,rot,piv,faces,sign<0)
        wing=side+'wing';tip=wing+'tip'
        # Wrist remains exactly at the existing wing-tip pivot. The leading edge bends forward
        # instead of a straight aircraft-like bar; fingers radiate from the arm and knuckle.
        def rail(b,x1,z1,x2,z2,width,height,material,yy=29.2):
            dx=sign*(x2-x1); dz=z2-z1
            start=[sign*x1,yy,z1]; angle=math.degrees(math.atan2(dx,dz))
            box(b,[start[0]-width/2,yy,z1],[width,height,math.hypot(dx,dz)],material,
                [0,angle,0],start)
        rail(wing,8,-8,19,-14,3.4,2.6,'plate',28.3)
        rail(wing,19,-14,32,-8,2.8,2.25,'plate',28.6)
        span(wing,8,-14,24,38 if crown else 34,'membrane_inner',0,29.5,faces=('up','down'))
        span(wing,29,-11,5,6,'horn',2.6,28)
        span(wing,29,-14,2.5,4,'tooth',1.5,29)
        rail(tip,32,-8,44,-10,2.35,1.9,'plate',28.6)
        rail(tip,44,-10,54,-5,1.65,1.4,'horn',28.9)
        span(tip,32,-10,22,33 if crown else 30,'membrane_outer',0,29.5,faces=('up','down'))
        span(tip,53,-6,3,3.5,'horn',1.2,29)
        # Tapering finger rails follow the membrane web and fold with each of the two joints.
        for b,x1,z1,x2,z2,w in ((wing,19,-14,12,14,1.1),(wing,24,-11,20,19,1.1),
                                 (wing,31,-8,29,21,1.2),(tip,32,-8,36,17,1.15),
                                 (tip,41,-9,44,9,.9)):
            rail(b,x1,z1,x2,z2,w,.62,'rib')
    return bones,materials

def build(family):
    bones, mats=mk_geometry(family); x=y=1; shelf=0; regions=[]
    for c,mat,faces,flip,bone in mats:
        sx,sy,sz=c['size'];dims=((sx,sy),(sz,sy),(sx,sy),(sz,sy),(sx,sz),(sx,sz))
        c['uv']={}
        for face,(fw,fh) in zip(FACES,dims):
            if (faces is not None and face not in faces) or fw<=0 or fh<=0:continue
            precision=2 if mat=='eye' else 1
            w,h=max(1,math.ceil(fw*precision)),max(1,math.ceil(fh*precision))
            if x+w+1>TEX:x,y,shelf=1,y+shelf+2,0
            if y+h+1>TEX:raise ValueError('UV atlas overflow')
            c['uv'][face]={'uv':[x,y],'uv_size':[w,h]}
            regions.append((x,y,w,h,mat,face,flip,bone))
            x+=w+2;shelf=max(shelf,h)
    name='dragon_'+family
    geo={'format_version':'1.12.0','minecraft:geometry':[{'description':{'identifier':'geometry.eternia.'+name,'texture_width':TEX,'texture_height':TEX,'visible_bounds_width':9,'visible_bounds_height':5,'visible_bounds_offset':[0,1.5,0]},'bones':bones}]}
    return geo,regions

def texture(element,regions):
    """Paints the atlas in the shared Dragonkind style: staggered scale plates, bone horns, veined membrane."""
    p=palette(element);scale=[p[c] for c in 'abcdef'];bone=BONE
    belly=[lerp(b,s,.45) for b,s in zip(bone,scale[1:])]
    tone={'light':.9,'withered':-.7,'thunder':-.3}.get(element,0) # paler Light, near-black Darkness
    accent=lerp(scale[4],p['G'],.55)
    img=Image.new('RGBA',(TEX,TEX))
    def step(r,v):return r[max(0,min(len(r)-1,round(v)))]
    light={'up':.45,'down':-.7,'north':.15,'east':0,'south':-.3,'west':0}
    for x,y,w,h,mat,face,flip,bone_name in regions:
        for yy in range(h):
            for xx in range(w):
                fall=0 if face in ('up','down') else .55-1.3*yy/max(1,h-1)
                q=(xx+(yy//2%2)*2)%4;lip=yy%2
                plates=.75 if lip and q==1 else .3 if lip and q==2 else -.75 if not lip and q==0 else 0
                l=light[face]+fall+tone
                if mat in ('hide','muzzle'):c=step(scale,2.6+l+plates)
                elif mat in ('plate','flank'):
                    rim=1.1 if yy==0 or xx==0 else -.6 if yy==h-1 or xx==w-1 else 0
                    c=step(scale,1.0+l*.8+rim+(plates*.5 if w>3 and h>3 else 0))
                elif mat=='belly':c=step(belly,2.6+l*.7+(-1 if yy%3==2 else .35 if yy%3==0 else 0))
                elif mat in ('horn','tooth'):c=step(bone,(3 if mat=='horn' else 3.6)+l*.8+(.6 if xx==0 else -.8 if xx==w-1 and w>1 else 0)-(.7 if mat=='horn' and yy%4==3 else 0))
                elif mat=='crest':c=accent if yy==0 and face!='down' else step(scale,1.8+l+(1.6 if yy==0 else .7 if yy==1 else 0)-(.6 if xx%3==2 else 0))
                elif mat=='rib':c=step(bone,2.4+l*.5-(.8 if yy%6==5 else 0))
                elif mat=='mouth':c=(74,30,32,255) if (xx+yy)%4 else (58,23,27,255)
                elif mat=='nostril':c=scale[0]
                elif mat=='eye':c=scale[0]
                else: # membrane, cut to a scalloped trailing edge exactly as the rig expects
                    t=(w-1-xx if flip else xx)/max(1,w-1);v=yy/max(1,h-1)
                    if face=='down':v=1-v
                    inner=mat.endswith('inner')
                    leading=.17*abs(t-.46)*2 if inner else .14*max(0,(t-.53)/.47)
                    edge=.54+.39*t+.15*math.sin(math.pi*t) if inner else .99-.69*t
                    edge-=.12*abs(math.sin(t*math.pi*3))
                    if v>edge or v<leading:continue
                    vein=abs((t*6)%1-.5)<.09
                    c=step(scale,3.3-1.5*v/max(.1,edge)+(.9 if vein else 0)-(1 if edge-v<.05 else 0)-(.5 if face=='down' else 0)-(.5 if (xx*5+yy*3)%23==0 else 0))
                img.putpixel((x+xx,y+yy),tuple(c[:3])+(255,))
        if mat=='eye' and w>=4 and h>=3:
            d=ImageDraw.Draw(img);d.rectangle((x+1,y+1,x+w-2,y+h-2),fill=p['G']);d.line((x+1,y+1,x+w-2,y+1),fill=p['H'])
            cx=x+w//2;d.line((cx,y+1,cx,y+h-2),fill=(21,19,25,255))
    return img

def main():
    for family in ('plated','crested','streamlined'):
        geo,regs=build(family)
        out=ASSETS/'geo'/('dragon_'+family+'.geo.json');out.parent.mkdir(parents=True,exist_ok=True)
        out.write_text(json.dumps(geo,separators=(',',':'))+'\n')
        anim=ASSETS/'animations'/('dragon_'+family+'.animation.json')
        anim.write_bytes((ASSETS/'animations/graybox_dragon.animation.json').read_bytes())
        for name in FAMILIES[family]:
            path=ASSETS/'textures/entity/dragonkind'/f'{name}.png';path.parent.mkdir(parents=True,exist_ok=True)
            texture(name,regs).save(path,optimize=True)
        print(family,len(geo['minecraft:geometry'][0]['bones']),sum(len(b.get('cubes',[])) for b in geo['minecraft:geometry'][0]['bones']),len(regs),'faces')
if __name__=='__main__':main()
