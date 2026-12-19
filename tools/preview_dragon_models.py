#!/usr/bin/env python3
"""Orthographic texture-mapped static preview (not Minecraft gameplay). Needs numpy, Pillow."""
import json, math
from pathlib import Path
import numpy as np
from PIL import Image,ImageDraw,ImageFont
from generate_dragon_models import PALETTES, ASSETS, FACES, ROOT
CORNERS=np.array([[[1,1,0],[0,1,0],[0,0,0],[1,0,0]],[[1,1,1],[1,1,0],[1,0,0],[1,0,1]],[[0,1,1],[1,1,1],[1,0,1],[0,0,1]],[[0,1,0],[0,1,1],[0,0,1],[0,0,0]],[[0,1,0],[1,1,0],[1,1,1],[0,1,1]],[[0,0,1],[1,0,1],[1,0,0],[0,0,0]]])
NORMALS=np.array([[0,0,-1],[-1,0,0],[0,0,1],[1,0,0],[0,1,0],[0,-1,0]])
MIRROR=np.array([-1,1,1])
def rot(a):
    x,y,z=np.radians(np.array(a)*[-1,-1,1]);cx,cy,cz=np.cos([x,y,z]);sx,sy,sz=np.sin([x,y,z])
    return np.array([[cz*cy,cz*sy*sx-sz*cx,cz*sy*cx+sz*sx],[sz*cy,sz*sy*sx+cz*cx,sz*sy*cx-cz*sx],[-sy,cy*sx,cy*cx]])
def render(species, size=(440,285),direction=(-.78,.47,-.72),zoom=2.85):
    W,H=size;palette=PALETTES[species];g=json.loads((ASSETS/'geo'/('dragon_'+palette[-1]+'.geo.json')).read_text())['minecraft:geometry'][0]
    atlas=np.asarray(Image.open(ASSETS/'textures/entity/dragonkind'/f'{species}.png'))
    toward=np.array(direction,dtype=float);toward/=np.linalg.norm(toward)
    right=np.cross([0,1,0],toward);right/=np.linalg.norm(right)
    up=np.cross(toward,right);up/=np.linalg.norm(up)
    depth=np.full((H,W),-np.inf);a=np.zeros((H,W,4),dtype=np.uint8)
    light=np.array([-.45,.86,-.4]);light/=np.linalg.norm(light)
    for b in g['bones']:
      for c in b.get('cubes',[]):
        origin=np.array(c['origin']);delta=np.array(c['size'])
        R=rot(c.get('rotation',[0,0,0]));piv=np.array(c.get('pivot',[0,0,0]))*MIRROR
        for fi,f in enumerate(FACES):
            if f not in c['uv']:continue
            normal=R@NORMALS[fi]
            if normal@toward<=1e-5:continue
            v=(origin+CORNERS[fi]*delta)*MIRROR
            v=(v-piv)@R.T+piv
            q=np.stack([W*.5+(v@right)*zoom,H*.56-((v-np.array([0,18,0]))@up)*zoom,v@toward],axis=1)
            xmin=max(0,math.floor(q[:,0].min()));xmax=min(W,math.ceil(q[:,0].max())+1)
            ymin=max(0,math.floor(q[:,1].min()));ymax=min(H,math.ceil(q[:,1].max())+1)
            if xmin>=xmax or ymin>=ymax:continue
            B=np.stack([q[1,:2]-q[0,:2],q[3,:2]-q[0,:2]],axis=1)
            if abs(np.linalg.det(B))<1e-6:continue
            xx,yy=np.meshgrid(np.arange(xmin,xmax)+.5,np.arange(ymin,ymax)+.5)
            uv=(np.stack([xx,yy],axis=-1)-q[0,:2])@np.linalg.inv(B).T
            u,vv=uv[...,0],uv[...,1];mask=(u>=0)&(u<1)&(vv>=0)&(vv<1)
            d=q[0,2]+u*(q[1,2]-q[0,2])+vv*(q[3,2]-q[0,2])
            tx,ty=c['uv'][f]['uv'];tw,th=c['uv'][f]['uv_size']
            pixels=atlas[ty+np.clip((vv*th).astype(int),0,th-1),tx+np.clip((u*tw).astype(int),0,tw-1)].copy()
            mask &= (pixels[...,3]>127)&(d>depth[ymin:ymax,xmin:xmax])
            depth[ymin:ymax,xmin:xmax][mask]=d[mask]
            shade=.75+.25*max(0,float(normal@light))
            pixels[...,:3]=(pixels[...,:3].astype(float)*shade).astype(np.uint8)
            a[ymin:ymax,xmin:xmax][mask]=pixels[mask]
    return Image.fromarray(a)
def main():
    W,H=440,285;out=Image.new('RGB',(3*W,4*(H+30)+55),(22,26,32));draw=ImageDraw.Draw(out)
    try:font=ImageFont.truetype('DejaVuSans.ttf',17);title=ImageFont.truetype('DejaVuSans-Bold.ttf',23)
    except OSError:font=title=ImageFont.load_default()
    draw.text((22,15),'ETERNIA  /  DRAGONKIND  —  ORIGINAL MODEL PREVIEW',fill='#e6e0d7',font=title)
    names=['inferno','withered','earth','light','glacial','lightning','tempest','water','thunder','acid','psychic','poison']
    for i,n in enumerate(names):
        x=i%3*W;y=i//3*(H+30)+55
        draw.rectangle((x+7,y+5,x+W-7,y+H+23),fill='#283039',outline='#414c57')
        p=render(n,(W,H));out.paste(p,(x,y),p)
        draw.text((x+18,y+H-1),n.title(),font=font,fill='#e6e0d7')
        draw.text((x+W-142,y+H-1),PALETTES[n][-1].title(),font=font,fill='#a6b6be')
    dest=ROOT/'docs/art/dragon_models_preview.png';dest.parent.mkdir(parents=True,exist_ok=True)
    out.quantize(colors=256).save(dest,optimize=True)
    print(dest)
if __name__=='__main__':main()
