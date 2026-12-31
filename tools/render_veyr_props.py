"""Offline catalog of generated Veyr props. Orthographic ray-box render of actual model and face textures."""
from pathlib import Path
import json, re
import numpy as np
from PIL import Image, ImageDraw, ImageFont
ROOT=Path(__file__).resolve().parents[1]
AS=ROOT/'src/main/resources/assets/eternia'
source=(ROOT/'tools/veyr_props.py').read_text()
props=re.findall(r"p\('([^']+)'",source); props=[p for p in props if p!='house_']
houses=re.findall(r"^ '([a-z]+)':",source,re.M)
ids=props+[f'house_{h}_{k}' for h in houses for k in ('banner','crest')]
labels=json.loads((AS/'lang/en_us.json').read_text())
def render(id, size=154):
    m=json.loads((AS/'models/block/architecture'/f'{id}.json').read_text())
    # View from the north/east, so fronts and the top are visible.
    view=np.array([.62,.48,-1.]);view/=np.linalg.norm(view)
    right=np.cross(np.array([0,1,0]),view);right/=np.linalg.norm(right)
    right=-right
    up=np.cross(right,view);up/=np.linalg.norm(up)
    if up[1]<0:up=-up
    n=size; sy,sx=np.mgrid[0:n,0:n]
    origin=np.array([8.,8.,8.])+view*50+(sx[...,None]-n/2)*right*(24/n)+(n/2-sy[...,None])*up*(24/n)
    ray=-view
    zbest=np.full((n,n),np.inf); rgb=np.zeros((n,n,4),dtype=np.uint8)
    sides=[('west','east'),('down','up'),('north','south')]
    for e in m['elements']:
        lo=np.array(e['from']);hi=np.array(e['to'])
        a=(lo-origin)/ray;b=(hi-origin)/ray
        tmin=np.minimum(a,b);tmax=np.maximum(a,b);axis=tmin.argmax(axis=2);t=tmin.max(axis=2)
        valid=(t<=tmax.min(axis=2))&(t<zbest)
        p=origin+t[...,None]*ray
        for i in range(3):
            side=sides[i][int(ray[i]<0)]
            f=e['faces'][side];name=m['textures'][f['texture'][1:]].split(':')[1]
            tex=np.array(Image.open(AS/'textures'/f'{name}.png').convert('RGB'))
            mask=valid&(axis==i)
            if not mask.any():continue
            if side=='north':u,v=16-p[...,0],16-p[...,1];u=16-u
            elif side=='south':u,v=p[...,0],16-p[...,1]
            elif side=='west':u,v=p[...,2],16-p[...,1]
            elif side=='east':u,v=16-p[...,2],16-p[...,1]
            elif side=='up':u,v=p[...,0],p[...,2]
            else:u,v=p[...,0],16-p[...,2]
            if 'uv' in f and side in ('north','south'):
                u=(p[...,0]-lo[0])*16/(hi[0]-lo[0]);v=(hi[1]-p[...,1])*16/(hi[1]-lo[1])
            x=np.clip(np.asarray(u*2,dtype=int),0,31);y=np.clip(np.asarray(v*2,dtype=int),0,31)
            shade={'up':1.08,'east':.71,'north':.93,'south':.93,'west':.71,'down':.55}[side]
            rgb[mask,:3]=np.clip(tex[y[mask],x[mask]]*shade,0,255).astype(np.uint8);rgb[mask,3]=255
        zbest[valid]=t[valid]
    return Image.fromarray(rgb,'RGBA')
font='/usr/share/fonts/truetype/dejavu/DejaVuSans.ttf'
def F(n):return ImageFont.truetype(font,n)
cols=8; w=210; h=205; groups=[('Homes',props[:8]),('Kitchen & exchange',props[8:18]),('Civic & professional',props[18:]),('The Eight Houses • standards and framed crests',ids[len(props):])]
height=90+sum(40+((len(g)+cols-1)//cols)*h for _,g in groups)+24
im=Image.new('RGB',(w*cols+40,height),'#e9ddc5');d=ImageDraw.Draw(im)
d.text((25,18),'VEYR  /  THE CIVIC COLLECTION',font=F(34),fill='#3d4c4a')
d.text((27,61),'45 new blocks • actual generated cuboids and pixel textures • offline model preview',font=F(18),fill='#6a5948')
y=96
for title,g in groups:
    d.text((25,y),title,font=F(23),fill='#334d4b');y+=34
    for i,id in enumerate(g):
        x=20+i%cols*w; yy=y+i//cols*h
        d.rounded_rectangle((x+3,yy+3,x+w-5,yy+h-5),radius=9,fill='#f6eddb',outline='#c9b898')
        pic=render(id);im.paste(pic,(x+(w-pic.width)//2,yy+6),pic)
        name=labels['block.eternia.'+id]
        words=name.split(); lines=['']
        for word in words:
            trial=(lines[-1]+' '+word).strip()
            if d.textlength(trial,font=F(15))>w-15:lines.append(word)
            else:lines[-1]=trial
        for j,line in enumerate(lines):d.text((x+w//2,yy+163+j*17),line,anchor='mt',font=F(15),fill='#4f4234')
    y+=((len(g)+cols-1)//cols)*h+6
out=ROOT/'docs/art/VEYR_PROPS.png';out.parent.mkdir(parents=True,exist_ok=True);im.save(out,optimize=True)
print(f'{len(ids)} models → {out}')
