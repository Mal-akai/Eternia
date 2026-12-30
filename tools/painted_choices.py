"""Original painted UI pieces for the Glory shop and Systemus gift cards.
Shared procedural relief materials and lights from forge_screens.py.
Run from repository root. No changes to click positions or server state.
"""
from pathlib import Path
import numpy as np
from PIL import Image, ImageDraw
from forge_screens import Relief, noise, iron, planks, MOON

OUT=Path(__file__).resolve().parents[1]/"src/main/resources/assets/eternia/textures/gui/painted"
OUT.mkdir(parents=True,exist_ok=True)
def rgb(r, ambient=(.44,.40,.37), lamps=None):
    lamps=lamps or [(10,-45,100,(1,.86,.66),1.6,180),(94,75,65,MOON,.5,160)]
    return Image.fromarray((np.clip(r.light(lamps,ambient,tones=24,dark=.8),0,1)*255).round().astype("uint8"),"RGB")
def paper(r,mask,seed,col=0xe7d4ae,z=-1):
    r.put(mask,col,z,2,.65*noise(r.w,r.h,5,5,seed)+.35*noise(r.w,r.h,2,2,seed+1),.5,tint=.12)
def metal(r,mask,seed,col=0xa5895a,z=2):
    iron(r,mask,seed,col,z,2,.65)
def frame(seed, dark=False):
    r=Relief(96,96)
    planks(r,0,0,96,96,seed,0x443029 if dark else 0x66503b,25,z=2,nails=False)
    metal(r,r.box(2,2,92,92),seed+1,0xb08c55,3)
    paper(r,r.box(5,5,86,86),seed+2,0xeeddbc if not dark else 0xede3c9,-1)
    for x in [4,91]:
        for y in [4,91]:
            r.rivet(x,y,2,0xf1ca84)
    for mx in [False,True]:
        for my in [False,True]:
            pts=[(0,0),(20,0),(15,5),(8,5),(5,8),(5,15),(0,20)]
            metal(r,r.poly(*[(95-x if mx else x,95-y if my else y) for x,y in pts]),seed+3,0xb59761,4)
    return rgb(r,ambient=(.63,.61,.57))
def rail(seed):
    r=Relief(64,64)
    planks(r,0,0,64,64,seed,0x3f342e,19,z=2,nails=False)
    metal(r,r.box(0,0,64,64),seed+1,0x866b47,2)
    r.put(r.box(2,2,60,60),0x332c2a,-1,1,noise(64,64,6,6,seed+2),.7,tint=.18)
    return rgb(r)
def card(seed,state,systemus=False):
    r=Relief(96,48)
    # selected: deep teal leather; inactive: cream paper; hovered: warm cream.
    base=[0xe7d4af,0xf1dcb0,0x274143,0x655e53][state]
    metal(r,r.box(0,0,96,48),seed,0xb09263 if state!=3 else 0x6c665b,2)
    paper(r,r.box(2,2,92,44),seed+1,base,0)
    if state==2:
        metal(r,r.box(2,2,92,44)&~r.box(4,4,88,40),seed+2,0xe4bf76,3)
        r.put(r.box(4,4,88,40),base,-2,1,noise(96,48,4,4,seed+2),.6,tint=.2)
    for x in (3,92):
        for y in (3,44): r.rivet(x,y,1.3,0xe5bd78 if state!=3 else 0x817667)
    if systemus:
        for x in (8,87):
            for y in (7,40):
                r.put(r.poly((x-3,y),(x,y-3),(x+3,y),(x,y+3)),0x90733f,1,1,shine=.6)
    return rgb(r,ambient=(.68,.65,.58) if state<2 else (.41,.43,.43))
frame(901).save(OUT/'glory_frame.png',optimize=True)
frame(911,True).save(OUT/'gift_frame.png',optimize=True)
rail(920).save(OUT/'glory_rail.png',optimize=True)
for style in ('glory','gift'):
    atlas=Image.new('RGB',(96,192))
    for state in range(4):
        atlas.paste(card(940+state*10+(50 if style=='gift' else 0),state,style=='gift'),(0,state*48))
    atlas.save(OUT/(style+'_cards.png'),optimize=True)
print("Painted cards and panels generated.")
