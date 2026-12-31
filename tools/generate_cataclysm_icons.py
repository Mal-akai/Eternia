"""Original 16x16 glyphs for the six Transcendents that act on the world: the ability, then its five skills."""
from pathlib import Path
from PIL import Image, ImageDraw, ImageFilter
R=Path(__file__).resolve().parents[1]
OUT=R/'tools/icon_glyphs/cataclysm_atlas.png'   # then tools/icon_plates.py
K='#211b2b';W='#fff8da';LAVA='#ff7a24';HOT='#ffd45a';RED='#b8361f';ROCK='#6b5560';ROCKL='#957a80'
EARTH='#9a6a3c';EARTHL='#d8a45a';GRASS='#6aa344';ICE='#bfefff';ICEM='#6fb4dc';ICED='#3d74ad';CLOUD='#d5dfea';CLOUDM='#8b9ab0'
BOLT='#ffe264';WIND='#a9c3cf';WINDD='#5f7f92';STEEL='#d5f7fa';STEELM='#58b9c8';GOLD='#e8b04a';LEAF='#9be36b';LEAFD='#4b9440';WOOD='#8a5a35';PINK='#ff9ec4'
class P:
    def __init__(s):s.im=Image.new('RGBA',(16,16));s.d=ImageDraw.Draw(s.im)
    def poly(s,c,*p):s.d.polygon(p,fill=c);return s
    def line(s,c,*p,w=1):s.d.line(p,fill=c,width=w);return s
    def box(s,c,a,b,x,y):s.d.rectangle((a,b,x,y),fill=c);return s
    def oval(s,c,a,b,x,y):s.d.ellipse((a,b,x,y),fill=c);return s
    def dots(s,c,*p):
        for q in p:s.d.point(q,fill=c)
        return s
    def done(s):
        bg=Image.new('RGBA',(16,16),K);bg.putalpha(s.im.getchannel('A').filter(ImageFilter.MaxFilter(3)));bg.alpha_composite(s.im);return bg
def cloud(p,y=2,c=CLOUD,m=CLOUDM):return p.oval(m,1,y+1,8,y+6).oval(m,6,y,14,y+6).oval(c,2,y,8,y+4).oval(c,6,y-1,12,y+4)
def cone(p,y=5):return p.poly(ROCK,(1,14),(6,y),(9,y),(14,14)).poly(ROCKL,(2,14),(6,y+1),(7,y+1),(6,14)).box(LAVA,6,y,9,y)
def sword(p,x,y,n=7,c=STEEL,m=STEELM):return p.box(c,x,y,x,y+n).box(m,x+1,y,x+1,y+n).box(GOLD,x-1,y-1,x+2,y-1).box(WOOD,x,y-3,x+1,y-2)
def flake(p,x,y,r,c=ICE):return p.line(c,(x-r,y),(x+r,y)).line(c,(x,y-r),(x,y+r)).line(c,(x-r+1,y-r+1),(x+r-1,y+r-1)).line(c,(x-r+1,y+r-1),(x+r-1,y-r+1)).dots(W,(x,y))
def ground(p,c=EARTH,t=GRASS):return p.box(c,1,9,14,14).box(t,1,8,14,9)
A=[]
# Meltdown
p=cone(P());p.line(LAVA,(7,5),(7,9),(5,12),(5,14)).line(HOT,(8,5),(8,8),(10,11)).oval(RED,5,0,11,4).oval(LAVA,6,1,10,3).dots(HOT,(7,2),(3,3),(13,4),(12,1));A.append(p)
p=P().oval(ROCK,1,10,14,14).oval(LAVA,3,11,12,13).poly(LAVA,(5,12),(6,4),(8,1),(9,5),(10,12)).poly(HOT,(6,12),(7,5),(8,4),(9,12)).dots(HOT,(3,6),(12,5),(4,3));A.append(p)
p=P().oval(GOLD,4,4,11,11).oval(HOT,5,5,10,10).dots(W,(6,6),(7,6))
for a in [((7,1),(7,2)),((7,13),(7,14)),((1,7),(2,7)),((13,7),(14,7)),((3,3),(3,3)),((12,12),(12,12)),((12,3),(12,3)),((3,12),(3,12))]:p.line(LAVA,*a)
A.append(p)
p=P().box(ROCK,1,8,14,14).box(LAVA,1,11,14,12).line(HOT,(1,8),(4,10),(6,8),(9,11),(12,8),(14,10)).line(LAVA,(1,9),(4,11),(6,9),(9,12),(12,9),(14,11)).poly(LAVA,(3,7),(4,3),(5,7)).poly(HOT,(9,7),(11,1),(12,7)).dots(HOT,(4,5),(7,5));A.append(p)
p=P().poly(STEELM,(6,1),(9,1),(10,3),(5,3)).poly(RED,(5,3),(10,3),(12,11),(3,11)).oval(LAVA,5,7,8,10).oval(HOT,7,4,9,6).dots(HOT,(9,9),(6,5)).poly(STEELM,(3,12),(12,12),(13,14),(2,14));A.append(p)
p=cone(P(),7).line(LAVA,(7,7),(6,14)).line(HOT,(8,7),(9,12)).poly(RED,(7,7),(3,1),(6,3),(7,0),(9,3),(13,1),(9,7)).poly(HOT,(7,6),(6,3),(8,2),(9,4),(8,6)).dots(LAVA,(1,4),(14,5),(2,7),(13,8));A.append(p)
# Thousand Fragments
p=P().poly(EARTHL,(1,3),(7,1),(6,6),(2,8)).poly(EARTH,(9,1),(14,4),(12,8),(8,6)).poly(EARTH,(2,10),(6,8),(7,14),(3,13)).poly(EARTHL,(9,9),(13,10),(12,14),(9,13)).dots(W,(3,4),(10,10),(7,7));A.append(p)
p=P().poly(WOOD,(5,1),(9,1),(9,6),(13,8),(13,10),(4,10)).line(EARTHL,(6,2),(6,8)).box(GOLD,4,10,13,10).line(EARTHL,(1,12),(4,13),(8,12),(11,14),(14,12)).dots(W,(2,10),(1,8),(14,6));A.append(p)
p=ground(P());p.poly(K,(6,8),(10,8),(9,11),(10,13),(7,14),(6,11)).line(HOT,(8,11),(8,14)).line(W,(2,4),(6,4)).dots(W,(5,3),(5,5)).line(W,(9,4),(13,4)).dots(W,(10,3),(10,5));A.append(p)
p=P().line(EARTHL,(1,8),(3,8),(4,3),(6,13),(8,1),(10,12),(11,6),(12,8),(14,8)).dots(W,(8,1),(8,2));A.append(p)
p=P().poly(WOOD,(2,8),(13,5),(11,11),(5,13)).line(EARTHL,(2,8),(13,5)).line(CLOUD,(7,1),(8,6)).poly(W,(8,1),(12,4),(9,5)).line(ICEM,(1,14),(4,12),(7,14),(10,12),(14,14));A.append(p)
p=ground(P());p.poly(K,(5,8),(11,8),(9,14),(7,14)).poly(LAVA,(7,11),(9,11),(8,14)).box(CLOUDM,2,3,4,7).box(CLOUD,2,3,2,7).poly(CLOUDM,(10,4),(13,2),(14,6),(12,7)).dots(HOT,(3,5),(12,4)).line(EARTHL,(6,5),(8,2),(9,5));A.append(p)
# Polar Night
p=P().oval(ICED,1,1,14,14).oval(ICE,3,2,10,9).oval(ICED,5,1,12,8).poly(W,(1,12),(5,9),(9,11),(14,9),(12,13),(8,14),(4,14)).dots(W,(11,4),(12,7),(4,4));A.append(p)
p=P().poly(ICEM,(2,6),(6,2),(11,3),(13,8),(11,14),(4,14)).poly(ICE,(3,6),(6,3),(9,4),(7,8),(6,13),(4,12)).dots(W,(5,5),(6,5)).line(ICED,(9,9),(12,7)).dots(W,(13,2),(14,4),(1,3));A.append(p)
p=P().box(WOOD,4,13,11,14).oval(ICED,2,1,13,12).oval(ICE,3,2,12,11).poly(W,(3,8),(12,8),(10,11),(5,11)).poly(LEAFD,(7,3),(5,8),(10,8)).dots(W,(4,5),(11,5),(7,4));A.append(p)
p=cloud(P());p.oval(ICE,2,9,4,11).oval(ICE,8,8,10,10).oval(ICE,5,12,7,14).oval(ICE,11,12,13,14).dots(W,(2,9),(8,8),(5,12),(11,12));A.append(p)
p=P().box(ICEM,2,2,13,13).box(ICE,3,3,12,12).oval(ICED,6,4,9,7).box(ICED,6,8,9,11).dots(W,(4,4),(5,4),(4,5),(11,11)).line(W,(3,10),(5,12));A.append(p)
p=P().oval(W,3,7,12,14).oval(W,5,2,10,7).dots(K,(6,4),(9,4),(7,10),(7,12)).line(LAVA,(7,5),(8,5)).line(RED,(4,7),(11,7)).box(ICED,5,0,10,1).line(ICED,(4,2),(11,2)).line(WOOD,(1,7),(3,9)).line(WOOD,(12,9),(14,7));A.append(p)
# Great Scattering
def funnel(p,c=WIND,m=WINDD):
    for y,a,b in [(2,1,14),(4,3,13),(6,4,11),(8,6,12),(10,6,10),(12,7,10),(14,7,8)]:p.line(m,(a,y),(b,y)).line(c,(a,y-1),(b-2,y-1))
    return p
A.append(funnel(P()).dots(BOLT,(13,9),(2,8),(12,12)))
A.append(P().poly(PINK,(1,2),(9,1),(9,7),(1,6)).box(RED,3,7,5,12).box(WINDD,9,2,10,6).line(WIND,(12,2),(14,1)).line(WIND,(12,4),(14,4)).line(WIND,(12,6),(14,7)).dots(W,(3,3),(4,3)))
p=P().oval(HOT,7,0,14,7).dots(W,(9,2));cloud(p,4);p.line(ICEM,(3,12),(2,14)).line(ICEM,(6,12),(5,14)).line(BOLT,(11,11),(9,13)).line(BOLT,(10,13),(9,14));A.append(p)
A.append(funnel(P(),W,WIND).poly(LEAFD,(12,6),(14,9),(11,9)).box(WOOD,12,10,12,11).box(EARTH,2,10,4,12).dots(EARTHL,(2,10)))
p=P().oval(CLOUDM,1,1,14,14).oval(ICED,2,2,13,13).poly(BOLT,(9,2),(4,8),(7,8),(6,13),(11,7),(8,7)).dots(W,(8,4),(7,5));A.append(p)
p=cloud(P(),1,CLOUDM,WINDD);p.poly(BOLT,(4,7),(2,11),(4,11),(3,14),(6,10),(5,10),(6,7)).poly(BOLT,(11,7),(9,11),(11,11),(10,14),(13,10),(12,10),(13,7)).line(WIND,(7,8),(8,8)).line(WIND,(7,10),(8,10)).dots(WIND,(7,12));A.append(p)
# Starforged Body
def star(p,x,y,r,c=HOT):return p.poly(c,(x,y-r),(x+1,y-1),(x+r,y),(x+1,y+1),(x,y+r),(x-1,y+1),(x-r,y),(x-1,y-1)).dots(W,(x,y))
p=P().poly(STEELM,(1,7),(12,7),(14,8),(10,10),(9,12),(11,14),(4,14),(6,12),(5,10)).line(STEEL,(1,7),(12,7));star(p,8,3,3);A.append(p)
p=P().line(STEELM,(13,2),(6,9),w=3).line(STEEL,(13,1),(5,9)).line(GOLD,(3,7),(8,12),w=2).line(WOOD,(4,11),(2,13),w=2);star(p,3,3,2);A.append(p)
p=P().poly(LAVA,(2,14),(3,10),(5,12),(7,8),(9,12),(12,10),(13,14)).line(HOT,(3,13),(12,13)).line(WOOD,(5,9),(10,4),w=2).poly(STEELM,(7,2),(9,0),(14,5),(12,7)).line(STEEL,(8,1),(13,6));A.append(p)
p=sword(P(),2,5,7);sword(p,12,5,7);sword(p,7,4,9);A.append(p)
p=P().poly(STEELM,(1,3),(5,1),(7,3),(10,1),(14,3),(13,7),(11,7),(11,14),(4,14),(4,7),(2,7)).poly(STEEL,(2,3),(5,2),(7,4),(7,13),(5,13),(5,6),(2,6)).box(GOLD,4,11,11,11);A.append(p)
p=P().line(LAVA,(14,1),(7,8),w=3).line(HOT,(13,2),(6,9)).oval(LAVA,1,8,7,14).oval(HOT,2,9,6,13).dots(W,(3,10),(3,11),(4,10));star(p,4,3,2);star(p,12,11,2);A.append(p)
# Tree of Life
p=P().box(WOOD,7,8,8,14).line(WOOD,(4,14),(11,14)).oval(LEAFD,1,1,14,9).oval(LEAF,2,1,9,6).oval(LEAF,8,3,12,7).dots(PINK,(4,3),(10,5),(7,7),(12,4)).dots(W,(6,2));A.append(p)
p=P().poly(WOOD,(1,8),(14,8),(12,14),(3,14)).line(EARTHL,(2,9),(13,9)).oval(RED,2,3,7,8).oval(LAVA,3,4,5,6).oval(LEAFD,8,2,13,7).oval(LEAF,9,3,11,5).dots(LEAF,(5,2),(4,1));A.append(p)
p=P().box(LEAFD,6,5,9,14).box(LEAF,6,5,7,14).box(LEAFD,2,7,4,8).box(LEAFD,10,8,12,9).line(LEAF,(2,4),(2,7)).line(LEAF,(4,4),(4,6)).poly(LEAF,(7,0),(9,2),(8,5),(6,3)).dots(W,(12,3),(13,5),(11,5),(3,2));A.append(p)
p=P().line(LEAFD,(7,8),(7,14),w=2).poly(LEAF,(8,12),(12,9),(13,12)).poly(LEAF,(6,13),(2,10),(1,13))
for x,y in [(7,1),(3,3),(11,3),(5,7),(9,7)]:p.oval(PINK,x-1,y-1 if y>1 else 0,x+2,y+2)
p.oval(HOT,6,4,9,6);A.append(p)
p=P().line(WOOD,(1,14),(4,10),(3,6),(6,2),w=2).line(WOOD,(14,14),(11,10),(12,6),(9,2),w=2).line(LEAFD,(4,10),(8,8),(11,10)).line(LEAFD,(4,6),(8,5),(12,6)).box(EARTH,2,14,13,14).dots(LEAF,(2,4),(6,1),(13,4),(8,8),(8,5));A.append(p)
p=P().oval(HOT,4,1,11,8).oval(W,5,2,8,5).poly(LEAFD,(1,9),(5,7),(10,8),(14,7),(14,14),(1,14)).line(LEAF,(1,9),(5,7),(10,8),(14,7)).dots(PINK,(3,11),(8,10),(12,12),(6,13)).dots(W,(5,11),(11,10));A.append(p)
assert len(A)==36
atlas=Image.new('RGBA',(96,96))
for i,p in enumerate(A):atlas.alpha_composite(p.done(),(i%6*16,i//6*16))
assert len({atlas.crop((c*16,r*16,c*16+16,r*16+16)).tobytes() for r in range(6) for c in range(6)})==36
atlas.save(OUT,optimize=True);print('36 sprites:',OUT)
