"""Original Mythril geometry, native equipment UV, inventory icons and worn model turntable.
Run from repository root. All wearable parts share one authored cuboid list and pose convention.
No third-party texture/art inputs. The preview is a software model render, not a Minecraft capture.
"""
from pathlib import Path
from PIL import Image,ImageDraw,ImageFont
import numpy as np
import math

ROOT=Path('.')
ASSET=ROOT/'src/main/resources/assets/eternia'
JAVA=ROOT/'src/main/java/eternia/forging/MythrilArmor.java'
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

# UV atlas: every cube gets its own tile, no overlaps. LayerDefinition 256x256; image is 512x512 (2× detail).
UV=256; SCALE=2
def faces(w,h,d):return {'top':(d,0,w,d),'bottom':(d+w,0,w,d),'left':(0,d,d,h),'front':(d,d,w,h),'right':(d+w,d,d,h),'back':(d*2+w,d,w,h)}
def rgb(s):return tuple(int(s[i:i+2],16) for i in (0,2,4))
PAL={
 'mail':('1a2739','3c5267','8995a3','101b2b'),
 'leather':('172336','34465c','6a7785','111928'),
 'plate':('1e3c58','3978a8','86c9e8','12283e'),
 'bright':('315b83','5fa3cc','bae9f4','203f5c'),
 'shadow':('1d354e','365f82','76a8c9','10273b'),
 'trim':('6b92ae','a9d9ea','e6faff','36526c'),
 'gold':('765b37','d0ad73','ffdda3','473721'),
 'gem':('17666f','26b9b4','a7fff2','0d4053'),
 'spark':('8dede8','d4ffff','ffffff','329caa'),
 'skin':('80573e','b78964','e1bc8b','5c3d2c'),
 'hair':('182232','34475b','606b78','0d1523'),
 'eye':('25344b','394b68','b6d6e9','172437')}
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
    p=ASSET/'textures/entity/equipment'/layer/'forged_mythril.png';p.parent.mkdir(parents=True,exist_ok=True);atlas.save(p,optimize=True)

# Source from native model coordinates above. Only the exact existing visual component triggers it.
prefix='''package eternia.forging;

import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.Model;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.renderer.entity.state.HumanoidRenderState;
import net.minecraft.client.resources.model.EquipmentClientInfo;
import net.minecraft.core.component.DataComponents;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.extensions.common.IClientItemExtensions;
import net.neoforged.neoforge.client.extensions.common.RegisterClientExtensionsEvent;

/** Original solid Mythril plates. Generated with tools/generate_mythril_3d.py.
 * Forged pieces remain their original leather-backed ItemStacks; only matching model IDs use this geometry.
 * Geometry follows vanilla animated bones, including crouching and walking. Ordinary leather, dyes, and alloys
 * still return the original model. Baby models retain the existing flat-texture fallback.
 */
@EventBusSubscriber(modid="eternia", value=Dist.CLIENT)
public final class MythrilArmor extends Model<HumanoidRenderState> {
    @SubscribeEvent public static void register(RegisterClientExtensionsEvent event) {
        register(event, Items.LEATHER_HELMET, EquipmentSlot.HEAD, "mythril_helmet");
        register(event, Items.LEATHER_CHESTPLATE, EquipmentSlot.CHEST, "mythril_chestplate");
        register(event, Items.LEATHER_LEGGINGS, EquipmentSlot.LEGS, "mythril_leggings");
        register(event, Items.LEATHER_BOOTS, EquipmentSlot.FEET, "mythril_boots");
    }
    private static void register(RegisterClientExtensionsEvent event, Item item, EquipmentSlot slot, String path) {
        String suffix=path.substring("mythril".length());
        var caches=new java.util.HashMap<String,WeakHashMap<Model<?>, MythrilArmor>>();
        event.registerItem(new IClientItemExtensions() {
            @Override public Model getGenericArmorModel(ItemStack stack, EquipmentClientInfo.LayerType type, Model original) {
                boolean correct=slot==EquipmentSlot.LEGS ? type==EquipmentClientInfo.LayerType.HUMANOID_LEGGINGS : type==EquipmentClientInfo.LayerType.HUMANOID;
                if (!correct || !(original instanceof HumanoidModel<?> worn)) return original;
                var selected=stack.get(DataComponents.ITEM_MODEL);
                if(selected==null||!selected.getNamespace().equals("eternia")||!selected.getPath().endsWith(suffix))return original;
                String metal=selected.getPath().substring(0,selected.getPath().length()-suffix.length());
                java.util.function.Function<EquipmentSlot,LayerDefinition> geometry=switch(metal){
                    case "iron"->IronArmor::shape;case "copper"->CopperArmor::shape;case "gold"->GoldArmor::shape;
                    case "mythril"->MythrilArmor::shape;case "pure_mythril"->PureMythrilArmor::shape;
                    case "star_metal"->StarMetalArmor::shape;case "adamantite"->AdamantiteArmor::shape;
                    case "aetherium"->AetheriumArmor::shape;case "nth_metal"->NthMetalArmor::shape;
                    default->null;
                };
                if(geometry==null)return original;
                return caches.computeIfAbsent(metal,key->new WeakHashMap<>()).computeIfAbsent(worn,key->new MythrilArmor(worn,geometry.apply(slot).bakeRoot()));
            }
        },item);
    }
    private final java.lang.ref.WeakReference<HumanoidModel<?>> stand;
    private MythrilArmor(HumanoidModel<?> stand,ModelPart root) {
        super(root,stand.renderType());this.stand=new java.lang.ref.WeakReference<>(stand);
    }
    private static LayerDefinition shape(EquipmentSlot slot) {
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
    private void follow(String name,ModelPart part) {
        if(root().hasChild(name))root().getChild(name).loadPose(part.storePose());
    }
    @SuppressWarnings("unchecked")
    @Override public void setupAnim(HumanoidRenderState state) {
        var worn=(HumanoidModel<HumanoidRenderState>)stand.get();
        if(worn==null)return;
        worn.setupAnim(state);
        follow("head",worn.head);follow("body",worn.body);
        follow("right_arm",worn.rightArm);follow("left_arm",worn.leftArm);
        follow("right_leg",worn.rightLeg);follow("left_leg",worn.leftLeg);
    }
}
''']
JAVA.parent.mkdir(parents=True,exist_ok=True);JAVA.write_text('\n'.join(lines))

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
views=[render(full,yaw,7,420,630,16.5) for yaw in (0,90,180)]
for name,img in zip(('front','side','back'),views):img.save(ART/f'mythril_{name}.png',optimize=True)
# Item previews are renders of the same mesh on the pose convention used above (no invented silhouettes).
icons=[]
for slot,name in [('HEAD','helmet'),('CHEST','chestplate'),('LEGS','leggings'),('FEET','boots')]:
    obj=[b for b in boxes if b['slot']==slot];icon=render(obj,-28,16,128,128).resize((32,32),Image.Resampling.LANCZOS)
    p=ASSET/'textures/item/forging'/f'mythril_{name}.png';p.parent.mkdir(parents=True,exist_ok=True);icon.save(p,optimize=True);icons.append(icon)
# Composite for the review PR.
sheet=Image.new('RGB',(1360,890),'#111d2b');draw=ImageDraw.Draw(sheet)
try:
    title=ImageFont.truetype('/usr/share/fonts/truetype/dejavu/DejaVuSerif.ttf',37)
    font=ImageFont.truetype('/usr/share/fonts/truetype/dejavu/DejaVuSans.ttf',17)
    small=ImageFont.truetype('/usr/share/fonts/truetype/dejavu/DejaVuSans.ttf',13)
except OSError:title=font=small=ImageFont.load_default()
draw.text((36,22),'MYTHRIL  •  Layered plate',font=title,fill='#e6f7f8')
draw.text((38,72),'Worn model turntable   /   Original armour cuboids   /   Solid Mythril only',font=font,fill='#8db8c8')
for i,(name,img) in enumerate(zip(('FRONT','SIDE','BACK'),views)):
    x=26+i*443;draw.rounded_rectangle((x,112,x+420,750),radius=9,fill='#1d2d40',outline='#4e7189',width=1)
    # Subtle pedestal helps reveal the model footprint.
    draw.ellipse((x+100,680,x+320,726),fill='#142231',outline='#314e64')
    sheet.paste(img,(x,104),img);draw.text((x+14,124),name,font=font,fill='#c7e9ed')
for i,(name,icon) in enumerate(zip(('HELMET','CHESTPLATE','LEGGINGS','BOOTS'),icons)):
    x=160+i*300;ico=icon.resize((80,80),Image.Resampling.NEAREST);sheet.paste(ico,(x,774),ico);draw.text((x+88,807),name,font=small,fill='#e4f7fa')
sheet.save(ART/'mythril_armour_preview.png',optimize=True)
print(len(boxes),'independent worn cuboids; UV rows used',v+row,'/',UV)
