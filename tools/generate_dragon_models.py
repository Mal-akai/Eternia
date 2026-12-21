#!/usr/bin/env python3
"""Original Eternia dragon art; compatible with the native graybox skeleton.

Run from repo: python tools/generate_dragon_models.py
Pillow required. Existing graybox animations remain the animation contract.
"""
import json, math, random
from pathlib import Path
from PIL import Image, ImageDraw

ROOT=Path(__file__).resolve().parents[1]
ASSETS=ROOT/'src/main/resources/assets/eternia'
RIG=json.loads((ASSETS/'geo/graybox_dragon.geo.json').read_text())['minecraft:geometry'][0]['bones']
TEX=512
FACES=('north','east','south','west','up','down')
# hide, belly, plate, horn, membrane, eye, markings, family
PALETTES={
 'inferno': ('642e27','b97a4d','382a35','d2a06b','8e382e','ffd066','f07b39','plated'),
 'withered':('35273f','65556f','201b2c','85708f','4a264e','e5a7ff','9b4ac9','plated'),
 'earth':   ('6d654d','a3956e','495444','b6a37a','79704c','e2d178','8fa65b','plated'),
 'glacial': ('6386a2','c1dee5','375f83','bceafa','7198ba','defdff','8dd8ef','crested'),
 'light':   ('e3d8bb','f7ecce','b89e69','f4db94','e9d3a5','e3ac3e','fff4bd','crested'),
 'lightning':('65667b','b4a989','353b5d','d9c685','625d83','fff08e','f6d34f','crested'),
 'thunder': ('455568','9eabbb','2b394b','a0b4c5','657b93','c9eaff','a8cfe9','crested'),
 'tempest': ('416d68','a6c4ad','304c52','b4d5be','6caaa2','b9fcdf','80d7c3','streamlined'),
 'water':   ('315d82','91bdcf','1f405d','94c7d0','3d94ba','a6f1ef','63c6da','streamlined'),
 'acid':    ('617043','c4ce79','344d34','c6d17c','8f9c48','e9ff88','b5e851','streamlined'),
 'psychic': ('69507d','d2acd2','382a55','b7a4db','946ba4','ffe1f6','e6a4f1','streamlined'),
 'poison':  ('4c6851','9fae78','294639','a9b579','606f55','dbf383','97c448','streamlined'),
}
def rgb(h):return tuple(int(h[i:i+2],16) for i in (0,2,4))
def tint(c,k=1,n=0): return tuple(max(0,min(255,round(v*k+n))) for v in c)
def mix(a,b,k):return tuple(round(x*(1-k)+y*k) for x,y in zip(a,b))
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

def texture(palette,regions):
    hide,belly,plate,horn,mem,eye,mark=map(rgb,palette[:7])
    img=Image.new('RGBA',(TEX,TEX));rng=random.Random(4401)
    for x,y,w,h,mat,face,flip,bone in regions:
        patch=Image.new('RGBA',(w,h)); d=ImageDraw.Draw(patch)
        shade={'up':1.10,'down':.89,'north':1.00,'east':.97,'south':.91,'west':.97}[face]
        base={'hide':hide,'belly':belly,'plate':plate,'horn':horn,'crest':mix(plate,mark,.43),'flank':mix(hide,plate,.6),'muzzle':mix(hide,plate,.45),'tooth':mix(horn,(244,235,209),.55),'mouth':(58,25,29),'nostril':tint(plate,.42),'rib':mix(horn,plate,.7),'membrane_inner':mem,'membrane_outer':mem,'eye':tint(plate,.38)}[mat]
        # Directional pixel facets, varied but consistent scale pattern.
        for yy in range(h):
            for xx in range(w):
                n=rng.randint(-3,3)
                if mat in ('hide','flank','plate','muzzle'):
                    row=yy//3; q=(xx+(row%2)*2)%4; edge=yy%3
                    n+=(-14 if edge==2 and (q==1 or q==2) else 7 if edge==0 and q!=0 else 0)
                    if mat in ('plate','flank') and (xx==0 or yy==0):n+=8
                    if mat=='flank' and yy==h//2:n+=11
                elif mat in ('belly','horn','crest','rib'):
                    n+=(-12 if yy%3==2 else 5) if mat=='belly' else (-10 if xx==0 else 6 if xx==w-1 else 0)
                    if mat=='crest' and yy<2:n+=12
                elif mat.startswith('membrane'):
                    # World-space root is on left for unflipped up faces; reverse on mirrored sides.
                    reverse=flip
                    t=(w-1-xx if reverse else xx)/max(1,w-1)
                    v=yy/max(1,h-1)
                    if face=='down':v=1-v
                    leading=(.17*abs(t-.46)*2 if mat.endswith('inner') else .14*max(0,(t-.53)/.47))
                    edge=(.54+.39*t+.15*math.sin(math.pi*t) if mat.endswith('inner') else .99-.69*t)
                    edge-=.12*abs(math.sin(t*math.pi*3))
                    if v>edge or v<leading:continue
                    n+=int(14*(1-v)-8*math.sin(t*math.pi*5)**2)
                    if abs(v-edge)<.075:n-=15
                    if int(t*6)%2==0:n+=4
                patch.putpixel((xx,yy),tint(base,shade,n)+(255,))
        if mat=='eye':
            d.rectangle((0,0,w-1,h-1),fill=tint(plate,.29)+(255,))
            if w>=4 and h>=3:
                d.rectangle((1,1,w-2,h-2),fill=eye+(255,))
                cx=w//2;d.line((cx,1,cx,h-2),fill=(21,19,25,255),width=1)
                d.point((max(1,cx-1),1),fill=(255,249,227,255))
        img.paste(patch,(x,y))
    return img

def main():
    for family in ('plated','crested','streamlined'):
        geo,regs=build(family)
        out=ASSETS/'geo'/('dragon_'+family+'.geo.json');out.parent.mkdir(parents=True,exist_ok=True)
        out.write_text(json.dumps(geo,separators=(',',':'))+'\n')
        anim=ASSETS/'animations'/('dragon_'+family+'.animation.json')
        anim.write_bytes((ASSETS/'animations/graybox_dragon.animation.json').read_bytes())
        for name,pal in PALETTES.items():
            if pal[-1]==family:
                path=ASSETS/'textures/entity/dragonkind'/f'{name}.png';path.parent.mkdir(parents=True,exist_ok=True)
                texture(pal,regs).save(path,optimize=True)
        print(family,len(geo['minecraft:geometry'][0]['bones']),sum(len(b.get('cubes',[])) for b in geo['minecraft:geometry'][0]['bones']),len(regs),'faces')
if __name__=='__main__':main()
