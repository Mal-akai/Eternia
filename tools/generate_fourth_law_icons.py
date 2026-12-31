"""Original transparent pixel glyphs for the fourth native-law batch, with individual skill marks."""
from PIL import Image, ImageDraw
from pathlib import Path
OUT=Path(__file__).parent/'icon_glyphs/fourth_law_atlas.png'
pal=['#eac570','#94b7ca','#aa9bd9','#5af2e0','#6bdad6','#dd8fc7','#c9a677','#e8ca7d','#91d9ee','#7dd8c4','#e4768e','#c2a5e0','#86c3ff','#f0d77e','#62c5d0','#ffb054','#ade7ff','#a5b7ce','#f0dbc5','#b5c6fa']
def glyph(k):
    im=Image.new('RGBA',(16,16));d=ImageDraw.Draw(im);c=pal[k];h='#f5fbff';dark='#253349';accent='#f3c85f'
    def L(pts,fill=c,w=1):d.line(pts,fill=fill,width=w)
    def P(pts,fill=c):d.polygon(pts,fill=fill)
    def O(b,fill=c):d.ellipse(b,fill=fill)
    def R(b,fill=c):d.rectangle(b,fill=fill)
    if k==0:
        P([(1,8),(5,3),(11,3),(15,8),(11,12),(5,12)],c);P([(3,8),(6,5),(10,5),(13,8),(10,10),(6,10)],dark);O([6,5,10,10],h);O([7,6,9,9],accent);L([(1,1),(5,1)],h);L([(10,14),(14,14)],h)
    elif k==1:
        P([(2,2),(8,0),(14,2),(15,11),(8,15),(1,11)],c);P([(4,6),(12,6),(11,11),(8,13),(5,11)],dark);R([5,7,6,8],h);R([9,7,10,8],h);L([(1,13),(4,14),(7,15)],h)
    elif k==2:
        P([(1,8),(5,4),(11,4),(15,8),(11,11),(5,11)],c);L([(2,13),(13,2)],dark,3);L([(2,12),(13,1)],h,1);O([6,6,9,9],dark)
    elif k==3:
        P([(4,3),(11,3),(13,11),(15,12),(1,12),(3,10)],c);R([5,2,10,4],h);O([6,12,9,15],h);L([(1,4),(1,7)],h);L([(14,4),(14,7)],h)
    elif k==4:
        P([(2,2),(5,4),(5,12),(13,12),(13,3),(15,1),(15,13),(3,15)],c)
        for x in range(6,13,2):L([(x,4),(x,11)],h)
        L([(2,1),(13,2)],h);O([1,11,4,14],accent)
    elif k==5:
        P([(1,10),(4,6),(5,1),(7,2),(7,7),(9,1),(11,2),(10,7),(13,4),(15,5),(13,12),(8,15),(4,13)],c);L([(5,9),(9,10),(12,8)],dark,2);O([6,7,8,9],h)
    elif k==6:
        R([3,1,12,3],c);R([3,12,12,14],c);P([(4,4),(11,4),(8,7),(11,11),(4,11),(7,7)],h);P([(5,9),(10,11),(5,11)],accent);L([(8,5),(7,8)],dark)
    elif k==7:
        O([1,1,14,14],c);O([3,3,12,12],dark);P([(8,1),(10,9),(15,8),(9,11),(8,15),(6,9),(1,8),(6,6)],h);P([(8,2),(7,8),(10,7)],accent)
    elif k==8:
        L([(3,2),(1,5),(4,8),(6,6)],c,3);L([(9,10),(11,8),(14,11),(12,14),(9,13)],c,3);L([(4,6),(8,2)],h);L([(7,8),(9,6)],h);L([(6,10),(5,14)],h)
    elif k==9:
        O([4,0,12,8],c);O([6,2,10,7],dark);R([8,5,13,8],(0,0,0,0));R([2,7,13,14],c);R([7,9,8,12],dark);L([(3,8),(3,12)],h)
    elif k==10:
        P([(8,0),(15,8),(8,15),(0,8)],c);P([(8,3),(12,8),(8,12),(3,8)],dark);L([(5,8),(8,4),(11,8),(8,11),(8,7)],h,1)
    elif k==11:
        R([2,2,13,13],c);R([4,4,11,11],dark);L([(5,5),(10,5),(8,8),(10,10),(5,10)],h);O([6,12,9,15],accent);R([0,1,3,3],h);R([12,12,15,14],h)
    elif k==12:
        P([(2,2),(13,2),(13,9),(8,15),(2,9)],c);P([(4,7),(8,4),(11,7),(8,10)],dark);O([7,6,9,8],h);L([(3,3),(12,3)],h)
    elif k==13:
        for x,y in [(1,1),(10,1),(1,10),(10,10)]:O([x,y,x+4,y+4],c);O([x+1,y+1,x+3,y+3],dark)
        P([(8,2),(13,8),(8,13),(2,8)],h);O([5,5,10,10],dark);O([7,7,8,8],accent)
    elif k==14:
        for rad in [7,5,3]:d.arc((8-rad,8-rad,8+rad,8+rad),35,330,fill=c,width=1)
        O([6,6,9,9],h);L([(8,1),(13,1)],accent)
    elif k==15:
        O([4,4,11,11],c);O([5,5,10,10],h)
        for pts in [[(8,0),(8,3)],[(8,12),(8,15)],[(0,8),(3,8)],[(12,8),(15,8)],[(2,2),(4,4)],[(11,11),(13,13)],[(2,13),(4,11)],[(11,4),(13,2)]]:L(pts,c,2)
    elif k==16:
        for pt in [(8,1),(8,15),(1,8),(15,8),(3,3),(13,13),(3,13),(13,3)]:L([(8,8),pt],c,2)
        O([6,6,10,10],h);L([(4,1),(8,4),(11,1)],h);L([(4,15),(8,12),(11,15)],h)
    elif k==17:
        P([(1,3),(6,1),(10,4),(14,8),(12,14),(5,15),(2,10)],c);P([(2,6),(7,4),(10,7),(8,9),(3,9)],h);L([(5,12),(10,12),(12,9)],dark,2)
    elif k==18:
        P([(8,0),(14,4),(13,11),(8,15),(2,11),(1,4)],c);P([(8,3),(12,5),(11,10),(8,12),(4,10),(3,5)],dark);R([5,6,6,7],h);R([9,6,10,7],h);L([(6,10),(9,10)],h)
    else:
        R([6,6,9,9],h);L([(1,1),(5,5)],c,2);L([(14,1),(10,5)],c,2);L([(1,14),(5,10)],c,2);L([(14,14),(10,10)],c,2);P([(2,5),(5,5),(5,2)],h);P([(10,2),(10,5),(13,5)],h);P([(2,10),(5,10),(5,13)],h);P([(10,13),(10,10),(13,10)],h)
    return im
# 5 motifs per path reflect skill meaning: eye, compass, target, ward, spark, pulse, cloud, wing, blade, chain, book, heart, shield, hammer, rain, leaf.
motifs=[
 ['eye','compass','target','shield','spark'],['eye','foot','wing','chain','cloud'],['eye','wing','target','spark','cloud'],
 ['note','note2','shatter','pulse','spark'],['heart','note','rain','pulse','spark'],['blade','down','heart','shield','spark'],
 ['clock','blade','wing','shield','shatter'],['compass','foot','eye','target','spark'],['chain','chain2','foot','shield','spark'],
 ['chain','wing','feather','shield','spark'],['target','blade','shield','book','spark'],['blade','foot','shield','book','spark'],
 ['eye','target','wing','shield','spark'],['eye','compass','foot','shield','spark'],['note','target','clock','heart','pulse'],
 ['shield','spark','heart','leaf','sun'],['shield','snow','heart','snow2','spark'],['shield','foot','hammer','anvil','spark'],
 ['foot','blade','book','sword','spark'],['foot','down','target','shield','shatter']]
def mark(kind,c):
    im=Image.new('RGBA',(7,7));d=ImageDraw.Draw(im);w='#fff8df'
    # dark edge is part of the pictogram, not a tile background.
    if kind in ('eye','target','compass'):d.ellipse((0,1,6,5),fill=c,outline='#1b2940');d.point((3,3),fill=w);d.line([(3,0),(3,2)],fill=w)
    elif kind in ('shield','heart'):d.polygon([(0,1),(3,2),(6,1),(6,4),(3,6),(0,4)],fill=c,outline='#1b2940');d.line([(1,2),(3,3)],fill=w)
    elif kind in ('blade','sword','hammer','anvil'):
        d.line([(5,1),(1,5)],fill='#1b2940',width=3);d.line([(5,1),(1,5)],fill=w,width=1)
        if kind in ('hammer','anvil'):d.rectangle((3,0,6,2),fill=c)
        else:d.line([(1,3),(4,6)],fill=c,width=2)
    elif kind in ('book','chain','chain2'):d.rectangle((0,1,2,5),fill=c,outline='#1b2940');d.rectangle((4,1,6,5),fill=c,outline='#1b2940');d.line([(2,3),(4,3)],fill=w)
    elif kind in ('note','note2','pulse'):d.line([(2,5),(2,1),(5,0),(5,4)],fill=c,width=2);d.ellipse((0,4,3,6),fill=w);d.ellipse((4,3,6,5),fill=c)
    elif kind in ('rain','cloud','wing','feather','foot'):d.polygon([(0,4),(1,1),(3,0),(6,2),(5,4),(3,5),(1,6)],fill=c,outline='#1b2940');d.line([(1,3),(5,2)],fill=w)
    elif kind in ('leaf','sun','snow','snow2','clock'):d.ellipse((0,0,6,6),fill=c,outline='#1b2940');d.line([(3,1),(3,4),(5,5)],fill=w)
    elif kind in ('down','shatter'):d.polygon([(0,1),(3,3),(6,1),(3,6)],fill=c,outline='#1b2940');d.point((3,3),fill=w)
    else:d.polygon([(3,0),(4,2),(6,3),(4,4),(3,6),(2,4),(0,3),(2,2)],fill=w,outline=c)
    return im
atlas=Image.new('RGBA',(6*16,20*16));icons=[]
for k in range(20):
    main=glyph(k);atlas.alpha_composite(main,(0,k*16));icons.append(main.tobytes())
    for j,kind in enumerate(motifs[k],1):
        tile=Image.new('RGBA',(16,16));tile.alpha_composite(main.resize((12,12),Image.Resampling.NEAREST),(0 if j%2 else 4,0))
        tile.alpha_composite(mark(kind,pal[k]),(9 if j%2 else 0,9));d=ImageDraw.Draw(tile)
        # Individual positioning makes repeated concepts visually identifiable, without a letter or rank number.
        d.point((j+4,14),fill=pal[k]);d.point((j+5,13),fill='#fff8df')
        atlas.alpha_composite(tile,(j*16,k*16));icons.append(tile.tobytes())
assert len(set(icons))==120
atlas.save(OUT,optimize=True)
print('120 transparent ability and skill pictures:',OUT)
