"""Original material tiles for the item-part-rendered Xenari and Rune Golem.

The golem's three existing model objects retain every box and face UV;
only their material references change. Ordinary blocks and the inventory
model are deliberately not recoloured.
"""
import json
from pathlib import Path
from PIL import Image
from creature_materials import rgb,ramp,pick,material_detail,wave

ASSETS=Path(__file__).resolve().parents[1]/'src/main/resources/assets/eternia'
GOLEM={
 'plate':('#747b80','metal'),'deep':('#2f3747','metal'),'trim':('#ad7946','metal'),
 'metal':('#778b9a','metal'),'stone':('#404948','stone'),'wire':('#be6e3d','metal'),
 'black':('#1e202b','metal'),'glow':('#4dc5ba','silk'),'rune':('#9366cc','silk'),
}
def tile(color,mat,key):
    r=ramp(rgb(color)); im=Image.new('RGBA',(32,32));p=im.load()
    for y in range(32):
        for x in range(32):
            u=x/31;v=y/31
            k=3.2+.7*wave(x*.24,y*.14,7)+.85*material_detail(mat,x,y,32,32,5)
            if key in ('plate','deep','trim','metal','wire','stone','black'):
                # Beveled metal facets and rivets on the edge of each tile.
                lx,ly=x%8,y%8
                if lx==0 or ly==0:k+=.65
                if lx==7 or ly==7:k-=1.05
                if (lx,ly) in ((1,1),(6,1),(1,6),(6,6)):k+=.9
                if key=='wire':k+=(.8 if x%4==1 else -.75 if x%4==3 else 0)
            if key in ('glow','rune'):
                d=abs(u-.5)+abs(v-.5);k=5.5-5*d+(.4 if (x+y)%8<2 else 0)
                if key=='rune' and (x==y or x+y==31):k=5.6
            p[x,y]=(*pick(r,k),255)
    return im

def xenari_tile(key):
    im=Image.new('RGBA',(32,32));p=im.load()
    r=ramp(rgb({'skin':'#a99bd0','cloth':'#2b3559','eye':'#43cbe7'}[key]))
    r2=ramp(rgb('#5cc8e3'))
    for y in range(32):
        for x in range(32):
            if key=='skin':
                k=3.3+.95*wave(x*.4,y*.28,4)+.6*material_detail('silk',x,y,32,32,6)
                # Subdermal bioluminescent lilac veins.
                if abs(x-(15+3*wave(0,y*.4,3)))<.65 and 4<y<28:c=pick(r2,3.1)
                else:c=pick(r,k)
            elif key=='cloth':
                k=3.4+material_detail('cloth',x,y,32,32,13)+.3*wave(x*.3,y*.6,5)
                if x in (14,15,16,17):c=pick(r2,5 if x==15 else 3 if x in (14,16) else 1)
                else:c=pick(r,k)
            else:
                # Dark socket, saturated iris, thin reflected surface.
                d=((x-15.5)/13)**2+((y-15.5)/9)**2
                c=(12,17,30) if d>1 else pick(r,1.4+3.5*(1-d))
                if 10<x<14 and 11<y<14:c=(231,252,255)
            p[x,y]=(*c,255)
    return im
def main(assets=ASSETS):
    tex=assets/'textures/block'; tex.mkdir(parents=True,exist_ok=True)
    for key,(color,material) in GOLEM.items():tile(color,material,key).save(tex/f'rune_golem_{key}.png')
    for key in ('skin','cloth','eye'):xenari_tile(key).save(tex/f'xenari_{key}.png')
    for part in ('body','arm','leg'):
        p=assets/f'models/block/rune_golem_{part}.json';model=json.loads(p.read_text())
        # Copy only used material names; never replace shared block textures.
        keys={f['texture'][1:] for e in model['elements'] for f in e['faces'].values()}
        for key in keys & GOLEM.keys():model['textures'][key]=f'eternia:block/rune_golem_{key}'
        model['textures']['particle']='eternia:block/rune_golem_plate'
        p.write_text(json.dumps(model,separators=(',',':'))+'\n')
if __name__=='__main__':main()
