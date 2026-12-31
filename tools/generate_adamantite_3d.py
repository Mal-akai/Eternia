"""Original Adamantite geometry, native equipment UV, inventory icons and worn model turntable.
Run from repository root. All wearable parts share one authored cuboid list and pose convention.
No third-party texture/art inputs. The preview is a software model render, not a Minecraft capture.
"""
from pathlib import Path
from PIL import Image,ImageDraw,ImageFont
import numpy as np
import math
import sys

# The original Adamantite design is the default. Every other solid metal has a distinct silhouette.
VARIANTS={"adamantite":"Adamantite","iron":"Iron","copper":"Copper","gold":"Gold","pure_mythril":"PureMythril","star_metal":"StarMetal","aetherium":"Aetherium","nth_metal":"NthMetal"}
metal=sys.argv[1] if len(sys.argv)>1 else "adamantite"
cls=VARIANTS[metal]+"Armor"

ROOT=Path('.')
ASSET=ROOT/'src/main/resources/assets/eternia'
JAVA=ROOT/'src/main/java/eternia/forging'/f'{cls}.java'
ART=ROOT/'docs/art'
boxes=[]
# Attach each cuboid to a named animated humanoid part. Minecraft units, Y down, front is -Z.
def box(slot,part,name,xyz,size,mat):
    # A tiny deterministic stagger prevents coplanar plate/trim faces from z-fighting.
    eps=(len(boxes)+1)*0.00037
    xyz=tuple(round(c+eps,5) for c in xyz)
    boxes.append(dict(slot=slot,part=part,name=name,xyz=xyz,size=size,mat=mat))
def head(name,xyz,size,mat):box('HEAD','head',name,xyz,size,mat)
def body(slot,name,xyz,size,mat):box(slot,'body',name,xyz,size,mat)

# Helmet: quilted coif, separate crown, cheek plates, visor brow, stepped spine and raised bezel.
head('coif_top',(-4.3,-8.3,-4.3),(9,2,9),'mail')
head('coif_back',(-4.3,-7,3.7),(9,7,1),'mail')
head('coif_right',(-4.7,-7,-3.7),(1,7,8),'mail')
head('coif_left',(3.7,-7,-3.7),(1,7,8),'mail')
head('crown',(-4.9,-9,-4.9),(10,3,10),'plate')
head('crown_ridge',(-2,-10,-4),(4,1,9),'bright')
head('crest',(-.5,-10.75,-3.5),(1,1,7),'trim')
head('brow',(-5,-6.8,-5.7),(10,2,2),'plate')
head('visor_edge',(-5,-6.9,-5.95),(10,1,1),'trim')
head('back_plate',(-4.7,-6,4.15),(10,5,1),'plate')
head('nape',(-4.5,-1.4,3.8),(9,2,2),'shadow')
head('nape_trim',(-4.5,.15,4.1),(9,1,1),'trim')
for side in (-1,1):
    tag='l' if side==1 else 'r'
    head('temple_'+tag,((4.0 if side==1 else -5.5),-6,-4.6),(2,3,9),'plate')
    head('cheek_'+tag,((4.0 if side==1 else -5.35),-3.8,-5.1),(2,4,4),'plate')
    head('jaw_trim_'+tag,((4.35 if side==1 else -5.35),-1,-5.35),(1,1,4),'trim')
    head('side_rail_'+tag,((5.2 if side==1 else -5.8),-5.8,-3.8),(1,4,7),'shadow')
head('brow_mount_y',(-.5,-8.75,-5.7),(1,4,1),'gold')
head('brow_mount_x',(-1.5,-7.75,-5.72),(3,2,1),'gold')
head('brow_gem',(-.5,-8.25,-6.35),(1,3,1),'gem')
head('brow_gem_x',(-1,-7.75,-6.4),(2,2,1),'gem')
head('brow_spark',(-.45,-8.0,-6.7),(1,1,1),'spark')

# Torso: dark mail, stepped projecting breastplate and tapered abdominal lames, back ridge.
body('CHEST','mail_torso',(-4.5,-.25,-2.5),(9,11,5),'mail')
body('CHEST','collar',(-4.5,-.4,-3),(9,2,6),'shadow')
body('CHEST','collar_trim',(-3.8,-.85,-3.2),(8,1,6),'trim')
for side in (-1,1):
    t='l' if side==1 else 'r'
    body('CHEST','pectoral_'+t,((.05 if side==1 else -4.7),1,-4.0),(5,4,2),'plate')
    body('CHEST','upper_edge_'+t,((.25 if side==1 else -4.45),.55,-4.35),(4,1,2),'trim')
    body('CHEST','rib_'+t,((.1 if side==1 else -4),4.9,-3.7),(4,2,2),'bright')
    body('CHEST','rib_edge_'+t,((.3 if side==1 else -3.85),6.45,-3.9),(4,1,1),'trim')
body('CHEST','keel',(-.75,1,-4.65),(2,6,2),'bright')
body('CHEST','gem_socket_v',(-.5,1.5,-5.05),(1,5,1),'gold')
body('CHEST','gem_socket_h',(-1.5,2.5,-5.1),(3,3,1),'gold')
body('CHEST','heart_gem_v',(-.5,2,-5.7),(1,4,1),'gem')
body('CHEST','heart_gem_h',(-1,3,-5.75),(2,2,1),'gem')
body('CHEST','gem_highlight',(-.45,2.35,-6),(1,1,1),'spark')
for i in range(3):
    body('CHEST','abdomen_'+str(i),(-3.75+i*.2,7+i*1.15,-3.55+i*.15),(8-i,2,2),'shadow' if i==2 else 'plate')
    body('CHEST','abdomen_trim_'+str(i),(-3.75+i*.2,7+i*1.15,-3.8+i*.15),(8-i,1,1),'trim')
body('CHEST','backplate',(-4.6,.6,2.15),(9,6,2),'plate')
body('CHEST','back_ridge',(-.8,.8,4),(2,8,1),'bright')
for i in range(3):
    body('CHEST','back_lame_'+str(i),(-3.5,6.5+i*1.35,2.25),(7,2,2),'plate')
    body('CHEST','back_trim_'+str(i),(-3.5,7.1+i*1.35,3.75),(7,1,1),'trim')

for side in (-1,1):
    part='right_arm' if side==-1 else 'left_arm'
    # vanilla arms' local box is [-3,1] on right, [-1,3] on left.
    x0=-3 if side==-1 else -1
    def arm(name,xyz,size,mat):box('CHEST',part,name,xyz,size,mat)
    arm('mail_sleeve',(x0-.35,-2.35,-2.35),(5,11,5),'mail')
    x=x0-1.1 if side==-1 else x0-.6
    arm('pauldron_base',(x,-3.1,-3.75),(6,4,8),'shadow')
    arm('pauldron_mid',(x-.15,-3.65,-3.1),(6,3,7),'plate')
    arm('pauldron_crown',(x+.35,-4.35,-2.75),(5,2,6),'bright')
    arm('pauldron_edge',(x-.15,-3.7,-4.1),(6,1,1),'trim')
    arm('pauldron_back',(x-.15,-3.7,3.1),(6,1,1),'trim')
    # articulated, overlapping outer lames
    outer=-4.8 if side==-1 else 3.3
    for j in range(3):
        a=outer+(-.2 if side==-1 else .1)*(2-j)
        arm('outer_lame_'+str(j),(a,-.7+j*1.35,-3+j*.25),(2,2,6),'plate' if j%2==0 else 'shadow')
        arm('outer_rim_'+str(j),(a-.15,-.6+j*1.35,-3+j*.25),(2,1,6),'trim')
    arm('bracer',(x0-.65,5.1,-2.9),(5,4,6),'plate')
    arm('bracer_rim',(x0-.75,5,-3.1),(6,1,6),'trim')
    arm('bracer_cuff',(x0-.65,8.6,-2.9),(5,1,6),'bright')

# Belt and thigh armour. Layering does not overlap the breastplate's bottom.
body('LEGS','belt',(-4.7,10.4,-3),(9,2,6),'leather')
body('LEGS','belt_band',(-4.8,10.45,-3.15),(10,1,6),'trim')
body('LEGS','buckle',(-1.4,10.6,-3.5),(3,2,1),'gold')
body('LEGS','buckle_gem',(-.65,10.9,-4.1),(1,1,1),'gem')
for side in (-1,1):
    part='right_leg' if side==-1 else 'left_leg'
    def leg(slot,name,xyz,size,mat):box(slot,part,name,xyz,size,mat)
    leg('LEGS','mail_leggings',(-2.2,-.15,-2.2),(4,9,4),'mail')
    leg('LEGS','thigh_plate',(-2.2,.35,-3),(4,4,1),'plate')
    leg('LEGS','thigh_trim',(-2.25,.15,-3.2),(5,1,1),'trim')
    leg('LEGS','side_tasset',((-2.9 if side==-1 else 1.7),.35,-2.5),(1,5,5),'shadow')
    leg('LEGS','tasset_face',((-3.15 if side==-1 else 2.0),.5,-2.1),(1,4,4),'plate')
    leg('LEGS','tasset_lip',((-3.3 if side==-1 else 2.15),3.9,-2.1),(1,1,4),'trim')
    leg('LEGS','knee',(-1.8,4.5,-3.25),(4,2,2),'bright')
    leg('LEGS','back_thigh',(-2,1,2),(4,4,1),'plate')
    # Boot: leather sock + cuff, forward raised shin guard, articulated instep and proper toe/sole.
    leg('FEET','boot_sock',(-2.35,6.7,-2.4),(5,5,5),'leather')
    leg('FEET','cuff',(-2.6,6.25,-2.7),(5,2,5),'shadow')
    leg('FEET','cuff_trim',(-2.7,6.15,-2.85),(5,1,6),'trim')
    leg('FEET','shin',(-1.9,7.2,-3.05),(4,4,2),'plate')
    leg('FEET','shin_keel',(-.55,7.4,-3.4),(1,3,1),'bright')
    leg('FEET','heel',(-2.4,9.4,1.1),(5,2,2),'shadow')
    leg('FEET','toe',(-2.4,10.15,-4.1),(5,2,5),'plate')
    leg('FEET','toe_rim',(-2.4,10.0,-4.2),(5,1,1),'trim')
    leg('FEET','sole',(-2.55,11.5,-4.15),(5,1,7),'leather')
    leg('FEET','sole_edge',(-2.55,11.35,-4.25),(5,1,1),'bright')

# Adamantite has heavier rolled flanges and massive overlapping plates, a closed sallet,
# a second outer plate on each shoulder and a reinforced spine and gauntlet.
head('visor_lower',(-3.85,-3.25,-5.55),(8,2,1),'plate')
head('visor_lip',(-3.85,-3.35,-5.9),(8,1,1),'bright')
for x in (-3,-1,1,3):
    head('breathing_bar_'+str(x),(x-.4,-2.95,-6.2),(1,2,1),'shadow')
head('jaw_guard',(-3.85,-1.25,-5.55),(8,1,2),'plate')
head('jaw_edge',(-3.85,-1.15,-5.8),(8,1,1),'trim')
head('crown_central_ridge',(-1.45,-10.4,-4.3),(3,1,10),'shadow')
body('CHEST','forged_solar_crest',(-1.3,2.45,-6.05),(3,3,1),'gem')
body('CHEST','sternum_flange',(-.65,4.1,-5.15),(2,4,1),'trim')
body('CHEST','back_spine_cap',(-1.45,.2,4.55),(3,4,1),'bright')
for side in (-1,1):
    part='right_arm' if side==-1 else 'left_arm'
    x0=-3 if side==-1 else -1
    x=-6.1 if side==-1 else 4.1
    box('CHEST',part,'heavy_outer_pauldron',(x,-2.4,-3.2),(2,5,7),'plate')
    box('CHEST',part,'heavy_outer_ridge',(x-.2 if side==-1 else x+.9,-3.1,-2.8),(1,4,6),'bright')
    box('CHEST',part,'shoulder_rivet',(x-.25 if side==-1 else x+1.5,-2.1,-3.5),(1,1,1),'gold')
    box('CHEST',part,'gauntlet',(x0-.7,8.6,-2.7),(5,3,5),'shadow')
    box('CHEST',part,'gauntlet_knuckles',(x0-.8,9.5,-3.1),(5,1,1),'trim')
    part='right_leg' if side==-1 else 'left_leg'
    box('LEGS',part,'armoured_knee_ridge',(-1.6,4.35,-3.7),(3,2,1),'trim')
    box('FEET',part,'greave_face',(-1.65,6.6,-3.55),(3,4,1),'bright')
    box('FEET',part,'greave_rune',(-.5,7.05,-4.1),(1,3,1),'gem')

# Each set changes its actual geometry, not only its colour. The early metals are compact
# low-profile harnesses; higher metals have projecting motifs and individually layered plates.
if metal!='adamantite':
    heavy=('visor_lower','visor_lip','breathing_bar','jaw_guard','jaw_edge','crown_central','forged_solar','sternum_flange','back_spine_cap','heavy_outer','shoulder_rivet','gauntlet','armoured_knee','greave_face','greave_rune')
    boxes[:]=[b for b in boxes if not b['name'].startswith(heavy)]
    if metal in ('iron','copper','gold'):
        boxes[:]=[b for b in boxes if not b['name'].startswith(('brow_gem','heart_gem','gem_highlight','buckle_gem','brow_mount','gem_socket','side_rail','outer_lame_2','outer_rim_2'))]
        if metal=='iron':
            head('nasal_guard',(-.55,-6.2,-5.95),(1,5,1),'bright')
            for side in (-1,1):
                part='right_arm' if side==-1 else 'left_arm'; x=-3 if side==-1 else -1
                box('CHEST',part,'iron_rivet_strip',(x-.55,.45,-2.9),(5,1,1),'bright')
            body('CHEST','central_strap',(-.6,1.6,-4.3),(1,8,1),'leather')
        if metal=='copper':
            head('bronze_mask',(-3.1,-4.2,-5.6),(6,2,1),'bright')
            for side in (-1,1):
                part='right_arm' if side==-1 else 'left_arm'; x=-3 if side==-1 else -1
                box('CHEST',part,'patina_crest',(x+.1,-4.65,-2.2),(4,2,5),'trim')
                box('CHEST',part,'bracer_banding',(x-.7,6,-3.1),(5,2,1),'trim')
            body('CHEST','bronze_medallion',(-1.5,3,-5.1),(3,3,1),'trim')
        if metal=='gold':
            for x in (-3,-1,1,3):
                head('royal_crown_tooth_'+str(x),(x-.35,-10.1,-4.9),(1,3,1),'bright')
            body('CHEST','sun_disc',(-2.1,1.9,-5.35),(4,4,1),'bright')
            body('CHEST','sun_nucleus',(-1.1,2.9,-5.9),(2,2,1),'gem')
    elif metal=='pure_mythril':
        boxes[:]=[b for b in boxes if not b['name'].startswith(('outer_lame_2','outer_rim_2','nape_trim','crown_ridge'))]
        head('aerial_crown',(-.55,-11,-3.1),(1,3,6),'spark')
        for side in (-1,1):
            part='right_arm' if side==-1 else 'left_arm'; x=-5 if side==-1 else 3
            box('CHEST',part,'winglet',(x,-3.5,-1.9),(2,2,4),'bright')
            box('CHEST',part,'winglet_tip',(x-.65 if side==-1 else x+1.5,-4.15,-.9),(1,2,2),'gem')
    elif metal=='star_metal':
        for x in (-3,0,3):
            head('orbit_prong_'+str(x),(x-.5,-10,-4.3),(1,3,2),'gem')
        body('CHEST','star_v',(-.55,1,-6),(1,7,1),'spark');body('CHEST','star_h',(-3.05,4,-6.1),(6,1,1),'spark')
        for side in (-1,1):
            part='right_arm' if side==-1 else 'left_arm'; x=-4.9 if side==-1 else 3.0
            box('CHEST',part,'stellar_spike',(x,-4.6,-1.45),(2,3,3),'gem')
            box('CHEST',part,'stellar_tip',(x+.4,-5.15,-.45),(1,1,1),'spark')
    elif metal=='aetherium':
        head('halo_ridge',(-4.15,-10.1,3.4),(8,1,2),'trim')
        for side in (-1,1):
            part='right_arm' if side==-1 else 'left_arm'; x=-5.5 if side==-1 else 3.5
            for i in range(3):
                box('CHEST',part,'aether_fin_'+str(i),(x+(-.4 if side==-1 else .25)*i,-4.25-i*.35,-2.4+i*1.5),(2,2,1),'bright' if i%2==0 else 'gem')
        body('CHEST','floating_keel',(-.6,.4,-5.5),(1,8,1),'spark')
    elif metal=='nth_metal':
        head('dimension_crown',(-3.65,-10.1,-3.65),(7,2,7),'bright')
        for side in (-1,1):
            x=-5.2 if side==-1 else 4.2
            head('crown_horn_'+str(side),(x,-10.7,-2.1),(2,3,4),'gold')
            head('crown_horn_tip_'+str(side),(x+.55,-12,-.8),(1,2,2),'gem')
            part='right_arm' if side==-1 else 'left_arm'; x=-5.3 if side==-1 else 3.4
            box('CHEST',part,'rift_pauldron',(x,-4.5,-2.55),(3,4,5),'gold')
            box('CHEST',part,'rift_inset',(x-.1 if side==-1 else x+2.1,-3.65,-1.9),(1,3,3),'gem')
        body('CHEST','rift_seal',(-2.2,2,-6),(4,4,1),'gold')
        body('CHEST','rift_core',(-1.2,3,-6.5),(2,2,1),'gem')
        body('CHEST','rift_glint',(-.7,3.35,-7),(1,1,1),'spark')

# UV atlas: every cube gets its own tile, no overlaps. LayerDefinition 256x256; image is 512x512 (2× detail).
UV=256; SCALE=2
def faces(w,h,d):return {'top':(d,0,w,d),'bottom':(d+w,0,w,d),'left':(0,d,d,h),'front':(d,d,w,h),'right':(d+w,d,d,h),'back':(d*2+w,d,w,h)}
def rgb(s):return tuple(int(s[i:i+2],16) for i in (0,2,4))
PAL={
 'mail':('14141c','2e303e','636270','0e0e16'),
 'leather':('211a23','39313e','645866','100d16'),
 'plate':('242535','4f5264','9a9da9','161725'),
 'bright':('38394c','74768a','c7c8d3','232433'),
 'shadow':('1c1c2b','37394d','777a91','10111c'),
 'trim':('4e465f','80718f','c7b4d8','292336'),
 'gold':('4b434e','938696','e0d2db','302a37'),
 'gem':('402568','8352b0','d7b9ff','261742'),
 'spark':('9c70ca','e5c2ff','fff0ff','53377d'),
 'skin':('80573e','b78964','e1bc8b','5c3d2c'),
 'hair':('182232','34475b','606b78','0d1523'),
 'eye':('25344b','394b68','b6d6e9','172437')}
# Four-tone palette per alloy, with material-specific shade, mid, highlight and deep edge.
# The graphics use the same paint routine as Adamantite and have no one-colour tint overlays.
sets={
 'iron':('6a625f','b0a7a0','e6e0d8','45434a','cbc6b9','4e4240','9a9690','e5dad0'),
 'copper':('9b4929','dc8650','ffcd9f','51342d','73bda3','317b70','bfedd5','ffe5b7'),
 'gold':('ac6b21','e5ae3d','fff0ab','623a19','d68f2c','753b1d','ef6945','ffe6b5'),
 'pure_mythril':('655a9c','c7b9f4','f5eeff','3a365c','addde9','4f5d9c','b8fcff','ffffff'),
 'star_metal':('1e6871','50b7c1','c0fff0','163a48','3a9c9f','193e79','8dfafa','ffffff'),
 'aetherium':('7c8aaf','d7e6fc','ffffff','45517c','c7b4ed','7b6db5','d1b9ff','ffffff'),
 'nth_metal':('b38a2d','edc658','fff3ab','472e28','9c7336','342b46','fce18c','fffad9')}
if metal in sets:
    dark,mid,hi,deep,trim,shadow,gem,spark=sets[metal]
    PAL.update(plate=(dark,mid,hi,deep),bright=(mid,hi,spark,dark),shadow=(deep,dark,mid,shadow),trim=(deep,trim,hi,dark),gold=(dark,trim,hi,deep),gem=(shadow,gem,spark,deep),spark=(gem,spark,'ffffff',shadow))
def blend(a,b,t):return tuple(round(x*(1-t)+y*t) for x,y in zip(a,b))
def paint(mat,face,w,h):
    dark,mid,hi,deep=map(rgb,PAL[mat]);W=w*SCALE;H=h*SCALE
    im=Image.new('RGBA',(W,H));pix=im.load()
    faceK={'top':.38,'front':.03,'back':-.12,'left':-.25,'right':-.17,'bottom':-.55}[face]
    base=blend(mid,hi,faceK) if faceK>=0 else blend(mid,dark,-faceK)
    for y in range(H):
      for x in range(W):
        if mat=='mail':
            if (x+y)%4==0:c=hi
            elif (x-y)%4==0:c=dark
            else:c=base
        elif mat=='leather':
            c=blend(base,hi,.1 if (x+3*y)%7==0 else 0)
        elif mat=='gem':
            c=hi if x<=W//3 and y<=H//3 else deep if x+y>W*.8+H*.8 else base
        else:
            c=blend(base,hi,max(0,.2*(1-y/max(H,1))))
            if y==0 and H>2:c=hi
            if y==H-1 and H>3:c=dark
            if x==0 and W>3:c=blend(base,hi,.3)
            if x==W-1 and W>3:c=blend(base,deep,.3)
            if mat in ('plate','bright','shadow') and W>=10 and H>=6 and (x,y) in ((2,2),(W-3,2)):c=hi
        pix[x,y]=(*c,255)
    return im
atlas=Image.new('RGBA',(UV*SCALE,UV*SCALE)); u=v=row=0
for b in boxes:
    w,h,d=b['size']; tw=2*(w+d)+1;th=h+d+1
    if u+tw>UV:u=0;v+=row;row=0
    assert v+th<=UV, (b,v,th)
    b['uv']=(u,v);b['textures']={}
    for f,(fx,fy,fw,fh) in faces(w,h,d).items():
        tex=paint(b['mat'],f,fw,fh);b['textures'][f]=tex
        atlas.alpha_composite(tex,((u+fx)*SCALE,(v+fy)*SCALE))
    u+=tw;row=max(row,th)
for layer in ['humanoid','humanoid_leggings']:
    p=ASSET/'textures/entity/equipment'/layer/f'forged_{metal}.png';p.parent.mkdir(parents=True,exist_ok=True);atlas.save(p,optimize=True)

# Source from native model coordinates above. Only the exact existing visual component triggers it.
prefix='''package eternia.forging;

import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.world.entity.EquipmentSlot;

/** Adamantite's distinct heavy plate geometry, generated by tools/generate_adamantite_3d.py. */
final class AdamantiteArmor {
    private AdamantiteArmor(){}
    static LayerDefinition shape(EquipmentSlot slot) {
        var mesh=new MeshDefinition(); var root=mesh.getRoot();
        switch(slot) {
'''
def fl(x): return str(x)+'f' if isinstance(x,float) else str(x)
lines=[prefix]
for slot in ('HEAD','CHEST','LEGS','FEET'):
    lines.append('            case '+slot+' -> {')
    for part in dict.fromkeys(b['part'] for b in boxes if b['slot']==slot):
        lines.append('                var '+part+'=CubeListBuilder.create();')
        for b in boxes:
            if (b['slot'],b['part'])!=(slot,part):continue
            u,v=b['uv'];coords=', '.join(map(fl,b['xyz']+b['size']))
            lines.append(f'                {part}.texOffs({u},{v}).addBox({coords}); // {b["name"]}')
        lines.append(f'                root.addOrReplaceChild("{part}",{part},PartPose.ZERO);')
    lines.append('            }')
lines+=['''            default -> { }
        }
        return LayerDefinition.create(mesh,256,256);
    }
}
''']
JAVA.parent.mkdir(parents=True,exist_ok=True);JAVA.write_text('\n'.join(lines).replace('AdamantiteArmor',cls).replace("Adamantite's distinct heavy plate geometry",VARIANTS[metal]+' layered plate geometry'))

# Preview: software orthographic renderer of exact cuboids and atlas. No guessed 2D silhouette.
OFF={'head':(0,0,0),'body':(0,0,0),'right_arm':(-5,2,0),'left_arm':(5,2,0),'right_leg':(-1.9,12,0),'left_leg':(1.9,12,0)}
def mannequin():
    raw=[]
    def m(part,xyz,size,mat):raw.append(dict(part=part,xyz=xyz,size=size,mat=mat,textures={f:paint(mat,f,w,h) for f,(_,_,w,h) in faces(*size).items()}))
    m('head',(-4,-8,-4),(8,8,8),'skin');m('head',(-4,-8,-4),(8,1,8),'hair')
    for x in (-2.5,1.5):m('head',(x,-4.3,-4.02),(1,1,1),'eye')
    m('body',(-4,0,-2),(8,12,4),'mail')
    for part in ('right_arm','left_arm'):
        m(part,(-3 if part=='right_arm' else -1,-2,-2),(4,12,4),'skin')
    for part in ('right_leg','left_leg'):m(part,(-2,0,-2),(4,12,4),'leather')
    return raw
# Consistent outward UV orientations for preview. Vertex face maps.
FACES={'front':[0,1,3,2],'back':[5,4,6,7],'left':[4,0,2,6],'right':[1,5,7,3],'top':[4,5,1,0],'bottom':[2,3,7,6]}
def render(objects,yaw,pitch=7,W=480,H=650,scale=None):
    a=math.radians(yaw);p=math.radians(pitch)
    def proj(v):
        x,y,z=v;xx=x*math.cos(a)+z*math.sin(a);dep=-x*math.sin(a)+z*math.cos(a)
        return np.array([xx,y*math.cos(p)+dep*math.sin(p),dep*math.cos(p)-y*math.sin(p)])
    model=[]
    for b in objects:
        x,y,z=np.asarray(b['xyz'])+np.asarray(OFF[b['part']]);w,h,d=b['size']
        vs=np.array([proj(q) for q in [(x,y,z),(x+w,y,z),(x,y+h,z),(x+w,y+h,z),(x,y,z+d),(x+w,y,z+d),(x,y+h,z+d),(x+w,y+h,z+d)]])
        model.append((vs,b))
    allv=np.concatenate([v for v,b in model]);mn=allv.min(0);mx=allv.max(0)
    if scale is None:scale=min((W-28)/(mx[0]-mn[0]),(H-24)/(mx[1]-mn[1]))
    center=(mn+mx)/2
    zbuf=np.full((H,W),np.inf);img=np.zeros((H,W,4),dtype=np.uint8)
    for vs,b in model:
        co=vs.copy();co[:,0]=(co[:,0]-center[0])*scale+W/2;co[:,1]=(co[:,1]-center[1])*scale+H/2
        for f,inds in FACES.items():
            tex=np.asarray(b['textures'][f]); th,tw=tex.shape[:2];uvs=np.array([[0,0],[tw-1,0],[tw-1,th-1],[0,th-1]])
            for a1,b1,c1 in [(0,1,2),(0,2,3)]:
                v=co[np.array(inds)[[a1,b1,c1]]];t=uvs[[a1,b1,c1]]
                low=np.maximum(np.floor(v[:,:2].min(0)).astype(int),0);high=np.minimum(np.ceil(v[:,:2].max(0)).astype(int),[W-1,H-1])
                if (high<low).any():continue
                yy,xx=np.mgrid[low[1]:high[1]+1,low[0]:high[0]+1]
                A=v[1,:2]-v[0,:2];B=v[2,:2]-v[0,:2];den=A[0]*B[1]-A[1]*B[0]
                if abs(den)<1e-6:continue
                X=xx+.5-v[0,0];Y=yy+.5-v[0,1];r=(X*B[1]-Y*B[0])/den;s=(A[0]*Y-A[1]*X)/den
                z=v[0,2]+r*(v[1,2]-v[0,2])+s*(v[2,2]-v[0,2]);mask=(r>=0)&(s>=0)&(r+s<=1)&(z<zbuf[yy,xx])
                if not mask.any():continue
                u=np.clip(np.rint(t[0,0]+r*(t[1,0]-t[0,0])+s*(t[2,0]-t[0,0])).astype(int),0,tw-1)
                vt=np.clip(np.rint(t[0,1]+r*(t[1,1]-t[0,1])+s*(t[2,1]-t[0,1])).astype(int),0,th-1)
                img[yy[mask],xx[mask]]=tex[vt[mask],u[mask]]
                zbuf[yy[mask],xx[mask]]=z[mask]
    return Image.fromarray(img)
ART.mkdir(parents=True,exist_ok=True)
full=mannequin()+boxes
views=[render(full,yaw,7,420,630,16.5) for yaw in (0,45,180)]
for name,img in zip(('front','three_quarter','back'),views):img.save(ART/f'{metal}_{name}.png',optimize=True)
# Item previews are renders of the same mesh on the pose convention used above (no invented silhouettes).
icons=[]
for slot,name in [('HEAD','helmet'),('CHEST','chestplate'),('LEGS','leggings'),('FEET','boots')]:
    obj=[b for b in boxes if b['slot']==slot];icon=render(obj,-28,16,128,128).resize((32,32),Image.Resampling.LANCZOS)
    p=ASSET/'textures/item/forging'/f'{metal}_{name}.png';p.parent.mkdir(parents=True,exist_ok=True);icon.save(p,optimize=True);icons.append(icon)
# Composite for the review PR.
sheet=Image.new('RGB',(1360,890),'#17151e');draw=ImageDraw.Draw(sheet)
try:
    title=ImageFont.truetype('/usr/share/fonts/truetype/dejavu/DejaVuSerif.ttf',37)
    font=ImageFont.truetype('/usr/share/fonts/truetype/dejavu/DejaVuSans.ttf',17)
    small=ImageFont.truetype('/usr/share/fonts/truetype/dejavu/DejaVuSans.ttf',13)
except OSError:title=font=small=ImageFont.load_default()
draw.text((36,22),metal.replace('_',' ').upper()+'  •  Forged plate',font=title,fill='#e6f7f8')
draw.text((38,72),'Worn model turntable   /   Original armour cuboids   /   Original heavy forge geometry',font=font,fill='#aea2c3')
for i,(name,img) in enumerate(zip(('FRONT','THREE QUARTER','BACK'),views)):
    x=26+i*443;draw.rounded_rectangle((x,112,x+420,750),radius=9,fill='#27242f',outline='#50485d',width=1)
    # Subtle pedestal helps reveal the model footprint.
    draw.ellipse((x+100,680,x+320,726),fill='#191721',outline='#453b52')
    sheet.paste(img,(x,104),img);draw.text((x+14,124),name,font=font,fill='#d6c9e8')
for i,(name,icon) in enumerate(zip(('HELMET','CHESTPLATE','LEGGINGS','BOOTS'),icons)):
    x=160+i*300;ico=icon.resize((80,80),Image.Resampling.NEAREST);sheet.paste(ico,(x,774),ico);draw.text((x+88,807),name,font=small,fill='#e4f7fa')
sheet.save(ART/f'{metal}_armour_preview.png',optimize=True)
print(len(boxes),'independent worn cuboids; UV rows used',v+row,'/',UV)
