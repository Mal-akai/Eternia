#!/usr/bin/env python3
"""Verify rig compatibility, identical clips, UV bounds and complete species coverage."""
from generate_dragon_models import ASSETS, PALETTES, RIG, TEX, FACES
from PIL import Image
import json
def skeleton(bones):
    return [(b['name'],b.get('parent'),b['pivot']) for b in bones]
expected=skeleton(RIG)
source=(ASSETS/'animations/graybox_dragon.animation.json').read_bytes()
clips=json.loads(source)['animations']
assert len(expected)==28 and len(set(n for n,_,_ in expected))==28
names=set(n for n,_,_ in expected)
for clip in clips.values():assert set(clip.get('bones',{}))<=names
for family in ('plated','crested','streamlined'):
    geo=json.loads((ASSETS/'geo'/f'dragon_{family}.geo.json').read_text())['minecraft:geometry'][0]
    assert skeleton(geo['bones'])==expected
    assert (geo['description']['texture_width'],geo['description']['texture_height'])==(TEX,TEX)
    assert (ASSETS/'animations'/f'dragon_{family}.animation.json').read_bytes()==source
    rects=[]
    for b in geo['bones']:
        for c in b.get('cubes',[]):
            assert all(v>=0 for v in c['size'])
            for face,uv in c['uv'].items():
                assert face in FACES
                x,y=uv['uv'];w,h=uv['uv_size']
                assert w>0 and h>0 and 0<=x<x+w<=TEX and 0<=y<y+h<=TEX
                rects.append((x,y,w,h,b['name'],face))
    for i,(x,y,w,h,_,_) in enumerate(rects):
        for X,Y,W,H,_,_ in rects[i+1:]:
            assert not(x<X+W and X<x+w and y<Y+H and Y<y+h),'overlapping UVs'
    for name,pal in PALETTES.items():
        if pal[-1]!=family:continue
        assert (ASSETS/'textures/entity/dragonkind'/f'{name}.png').exists()
        with Image.open(ASSETS/'textures/entity/dragonkind'/f'{name}.png') as img:
            assert img.size==(TEX,TEX) and img.mode=='RGBA'
            for x,y,w,h,b,face in rects:
                extrema=img.crop((x,y,x+w,y+h)).getchannel('A').getextrema()
                assert extrema[1]==255, f'empty face: {name} {b} {face}'
    print(f'{family}: {len(rects)} nonoverlapping in-bounds faces; rig and animation match')
assert len(PALETTES)==12
print(f'PASS: 12 species, 3 rigs, {len(clips)} unchanged animation clips')
