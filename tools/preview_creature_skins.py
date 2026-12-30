"""Offline orthographic model previews; not Minecraft screenshots."""
import json, math, sys
from pathlib import Path
import numpy as np
from PIL import Image, ImageDraw, ImageFont

FACES=('north','east','south','west','up','down')
VERT={
'north':([0,1,0],[1,1,0],[1,0,0],[0,0,0]),
'east':([0,1,1],[0,1,0],[0,0,0],[0,0,1]),
'south':([1,1,1],[0,1,1],[0,0,1],[1,0,1]),
'west':([1,1,0],[1,1,1],[1,0,1],[1,0,0]),
'up':([0,1,1],[1,1,1],[1,1,0],[0,1,0]),
'down':([0,0,0],[1,0,0],[1,0,1],[0,0,1])}
def transform(pivot,rot):
    x,y,z=np.radians(rot);cx,sx=np.cos(x),np.sin(x);cy,sy=np.cos(y),np.sin(y);cz,sz=np.cos(z),np.sin(z)
    m=np.eye(4)
    m[:3,:3]=np.array([[cz,-sz,0],[sz,cz,0],[0,0,1]])@np.array([[cy,0,sy],[0,1,0],[-sy,0,cy]])@np.array([[1,0,0],[0,cx,-sx],[0,sx,cx]])
    m[:3,3]=pivot-m[:3,:3]@pivot
    return m
def faceuv(c):
    if isinstance(c['uv'],dict):
        return {name:(*v['uv'],*v['uv_size']) for name,v in c['uv'].items()}
    u,v=c['uv'];x,y,z=c['size'];return dict(north=(u+z,v+z,x,y),east=(u,v+z,z,y),south=(u+2*z+x,v+z,x,y),west=(u+z+x,v+z,z,y),up=(u+z,v,x,z),down=(u+z+x,v,x,z))
def render(geo,skin,angle=35,size=300,hidden=()):
    tw,th=geo['description']['texture_width'],geo['description']['texture_height']
    yaw=math.radians(angle); elev=math.radians(15); ca,sa,ce,se=math.cos(yaw),math.sin(yaw),math.cos(elev),math.sin(elev)
    camera=np.array([sa*ce,se,-ca*ce]);right=np.array([ca,0,sa]);up=np.cross(right,camera)
    mat={};quads=[];skip=set(hidden)
    for b in geo['bones']:
        name=b['name'];parent=b.get('parent')
        if parent in skip:skip.add(name)
        if name in skip:continue
        m=mat.get(parent,np.eye(4))@transform(np.array(b['pivot']),b.get('rotation',[0,0,0]));mat[name]=m
        for c in b.get('cubes',[]):
            o=np.array(c['origin']);s=np.array(c['size']);inflate=c.get('inflate',0)
            o=o-inflate;s=s+2*inflate
            cm=m@transform(np.array(c.get('pivot',c['origin'])),c.get('rotation',[0,0,0]))
            for face,rect in faceuv(c).items():
                pts=np.array(VERT[face])*s+o
                pts=pts@cm[:3,:3].T+cm[:3,3]
                normal=np.cross(pts[1]-pts[0],pts[2]-pts[0])
                if normal@camera<=0:continue
                xyz=np.array([pts@right,pts@up,pts@camera]).T
                quads.append((xyz,rect))
    if not quads:return Image.new('RGBA',(size,size))
    allp=np.concatenate([q[0] for q in quads]);lo=allp[:,:2].min(axis=0);hi=allp[:,:2].max(axis=0)
    sc=(size-32)/max(1,*(hi-lo)); center=(lo+hi)/2
    depth=np.full((size,size),-np.inf);out=np.zeros((size,size,4),dtype=np.uint8);tex=np.array(skin.convert('RGBA'))
    for p,rect in quads:
        p=p.copy(); p[:,:2]=(p[:,:2]-center)*[sc,-sc]+size/2
        a,b,d=p[0],p[1],p[3];m=np.array([b[:2]-a[:2],d[:2]-a[:2]]).T
        if abs(np.linalg.det(m))<1e-5:continue
        x0=max(0,int(np.floor(p[:,0].min())));x1=min(size,int(np.ceil(p[:,0].max()))+1);y0=max(0,int(np.floor(p[:,1].min())));y1=min(size,int(np.ceil(p[:,1].max()))+1)
        yy,xx=np.mgrid[y0:y1,x0:x1];sample=(np.stack([xx+.5,yy+.5],-1)-a[:2])@np.linalg.inv(m).T
        u,v=sample[:,:,0],sample[:,:,1];z=a[2]+u*(b[2]-a[2])+v*(d[2]-a[2]); mask=(u>=0)&(u<1)&(v>=0)&(v<1)
        tx,ty,uw,vh=rect;ix=np.clip(np.floor((tx+uw*u)*skin.width/tw).astype(int),0,skin.width-1);iy=np.clip(np.floor((ty+vh*v)*skin.height/th).astype(int),0,skin.height-1)
        rgba=tex[iy,ix];mask&=(rgba[:,:,3]>0)&(z>depth[y0:y1,x0:x1]);depth[y0:y1,x0:x1][mask]=z[mask];out[y0:y1,x0:x1][mask]=rgba[mask]
    return Image.fromarray(out)
def main():
    import argparse
    parser=argparse.ArgumentParser(description=__doc__)
    parser.add_argument('names',nargs='*')
    parser.add_argument('--geometry-dir',type=Path)
    parser.add_argument('--output',type=Path,default=Path('preview_new.png'))
    args=parser.parse_args()
    ap=Path(__file__).resolve().parents[1]/'src/main/resources/assets/eternia';roots=['creature','dragon_build','mythical','boss','mimic','death','fun','raven']
    names=args.names or ['brambleback','winter_wolf','griffon','basilisk','basalt_warden','current_serpent','radiant_stag','treant','eclipse_behemoth','fire_elemental','gelatinous_cube','ghoul']
    font=ImageFont.truetype('/usr/share/fonts/truetype/dejavu/DejaVuSans.ttf',18)
    for label in ['new']:
        cols=4;cell=240;header=66;img=Image.new('RGB',(cell*cols,header+(cell+32)*math.ceil(len(names)/cols)),(28,33,40));d=ImageDraw.Draw(img);d.text((18,16),'ETERNIA   /   CREATURE TEXTURE REVIEW',font=ImageFont.truetype('/usr/share/fonts/truetype/dejavu/DejaVuSans-Bold.ttf',25),fill=(227,212,178));d.text((20,46),'Original textured geometry · offline preview',font=font,fill=(158,168,176))
        for i,name in enumerate(names):
            folder=args.geometry_dir or ap/'geo'
            path=folder/(name+'.geo.json')
            if not path.exists():path=folder/(name+'.json')
            key=name.split('/')[-1]
            candidates=[ap/'textures/entity'/r/(key+'.png') for r in roots]
            skin=next((p for p in candidates if p.exists()),None)
            if not skin or not path.exists():continue
            geo=json.loads(path.read_text())['minecraft:geometry'][0]; im=render(geo,Image.open(skin),35,cell,hidden=('scroll','parcel','wing_l','wing_r') if key=='raven' else ())
            x=i%cols*cell;y=header+i//cols*(cell+32);img.paste(im,(x,y),im);d.text((x+cell/2,y+cell+4),key.replace('_',' ').title(),anchor='mt',font=font,fill=(234,228,218))
        img.save(args.output)
if __name__=='__main__':main()
