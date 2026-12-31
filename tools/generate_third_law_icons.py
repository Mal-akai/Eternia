"""Original 16x16 pixel-art law glyphs: ability and five skill icons in registry order."""
from pathlib import Path
from PIL import Image, ImageDraw, ImageFilter
R=Path(__file__).resolve().parents[1]
OUT=R/'tools/icon_glyphs/third_law_atlas.png'
# Family motif / light / middle / mode-specific symbolic accents
ROWS=[
 ('storm','#b8f3e5','#438981',['people','bolt','arrow','heart','eye']),
 ('pillar','#d5c7a0','#93816c',['anchor','stone','arrow','burst','shield']),
 ('chain','#fdd49e','#a76a4a',['near','arrow','heart','eye','lock']),
 ('lion','#ffd285','#be7641',['fist','shield','sword','heart','burst']),
 ('thorn','#c2f5a0','#538d66',['shield','hook','heart','arrow','leaf']),
 ('tree','#a5e8a3','#397a53',['heart','people','drop','shield','leaf']),
 ('boot','#ffe9ad','#bb8262',['wind','chain','snow','anchor','burst']),
 ('heart','#fff0b1','#bb7658',['halo','sword','arrow','people','lock']),
 ('pulse','#f9a7ae','#a94e71',['drop','shield','heart','people','halo']),
 ('sun','#ffe5a5','#cd924a',['drop','eye','fist','boot','halo']),
 ('temple','#fff4c4','#b39d6e',['plus','minus','balance','cross','halo']),
 ('hearth','#ffb572','#c64f36',['heart','shield','people','sword','sun']),
 ('crown','#ffb46e','#aa493a',['fist','drop','sword','shield','flame']),
 ('helm','#c2efff','#598dbc',['shield','arrow','sword','snow','halo']),
 ('flake','#d5f8ff','#66a5cf',['boot','people','burst','arrow','snow']),
 ('blade','#9df2df','#4f849d',['hour','shield','sword','heart','halo']),
 ('moon','#e7c2ff','#77558c',['fist','sword','arrow','heart','hour']),
 ('mirror','#daebff','#7586b6',['arrow','shield','burst','drop','halo']),
 ('return','#f6d7ff','#a368a9',['sword','arrow','fist','burst','balance']),
 ('eye','#f9e89e','#8c9b77',['eye','moon','people','sword','sun']),
]
DARK='#211b2b'; WHITE='#fff8da'
def sprite(motif,hi,mid,accent,col):
    im=Image.new('RGBA',(16,16));d=ImageDraw.Draw(im)
    def line(p,c=hi,w=2):d.line(p,fill=c,width=w)
    def poly(p,c=hi):d.polygon(p,fill=c)
    def box(b,c=hi):d.rectangle(b,fill=c)
    def ring(b,c=hi):d.ellipse(b,outline=c,width=2)
    def dot(p,c=WHITE):d.point(p,fill=c)
    def heart(x,y,c=hi):poly([(x,y+1),(x+2,y),(x+4,y+2),(x+6,y),(x+8,y+1),(x+8,y+4),(x+4,y+8),(x,y+4)],c)
    if motif=='storm':
        line([(13,5),(11,2),(5,2),(2,6),(3,10),(8,12),(12,10)],mid);line([(13,8),(10,5),(6,5),(5,8),(9,8)],hi);dot((7,7))
    elif motif=='pillar':
        poly([(3,2),(12,2),(11,4),(10,4),(10,12),(13,13),(13,14),(2,14),(2,13),(5,12),(5,4),(3,4)],mid);box((6,4,7,11),hi);box((3,2,12,3),hi);box((3,13,11,13),hi)
    elif motif=='chain':
        ring((1,2,8,9),mid);ring((7,7,14,14));line([(5,6),(10,11)],hi);dot((4,3))
    elif motif=='lion':
        poly([(2,3),(7,1),(13,3),(14,7),(11,12),(8,14),(4,12),(1,7)],mid);poly([(4,4),(6,3),(8,5),(10,3),(12,4),(11,9),(8,12),(5,9)],hi);box((5,6,6,6),DARK);box((9,6,10,6),DARK);poly([(6,8),(9,8),(8,10)],DARK)
    elif motif=='thorn':
        line([(2,13),(6,8),(9,6),(13,2)],mid,3)
        for p in [[(6,8),(3,4),(7,5)],[(9,6),(13,8),(10,9)],[(4,11),(2,7),(5,8)],[(11,4),(9,1),(12,2)]]:poly(p,hi)
    elif motif=='tree':
        box((6,8,9,14),mid);poly([(8,1),(4,4),(2,7),(5,8),(1,10),(6,11),(13,10),(10,8),(14,7),(11,3)],mid);poly([(8,1),(3,7),(7,6),(5,9),(11,8),(10,4)],hi);line([(7,12),(4,14),(2,14)],hi,1)
    elif motif=='boot':
        poly([(5,1),(10,1),(10,8),(13,10),(14,13),(3,13),(2,11),(5,8)],mid);line([(5,2),(9,2),(9,7),(6,8)],hi);box((3,12,13,13),hi);dot((10,10))
    elif motif=='heart':
        heart(3,5,mid);line([(3,6),(5,5),(7,7),(9,5),(11,6)],hi);ring((4,1,11,4),hi)
    elif motif=='pulse':
        heart(3,3,mid);line([(1,8),(4,8),(6,5),(8,11),(10,7),(14,7)],hi);dot((6,5))
    elif motif=='sun':
        d.ellipse((4,4,11,11),fill=mid);d.ellipse((5,5,10,10),fill=hi)
        for a,b in [((7,1),(7,3)),((7,12),(7,14)),((1,7),(3,7)),((12,7),(14,7)),((2,2),(4,4)),((11,11),(13,13)),((11,4),(13,2)),((2,13),(4,11))]:line([a,b],hi,1)
        dot((6,6))
    elif motif=='temple':
        poly([(1,5),(8,1),(14,5)],hi);box((2,6,13,6),mid)
        for x in (3,7,11):box((x,7,x+1,12),hi)
        box((1,13,14,14),mid);dot((8,3))
    elif motif=='hearth':
        poly([(3,14),(2,9),(5,6),(5,9),(8,2),(10,6),(10,8),(12,6),(14,10),(12,14)],mid);poly([(5,13),(4,10),(7,8),(8,5),(10,10),(11,12),(9,14)],hi);dot((8,12))
    elif motif=='crown':
        poly([(2,4),(5,8),(8,2),(11,8),(14,4),(12,13),(3,13)],mid);line([(3,5),(5,8),(8,3),(11,8),(13,5)],hi);box((4,11,11,12),hi);dot((8,9))
    elif motif=='helm':
        poly([(3,6),(5,2),(10,2),(13,6),(13,12),(10,14),(10,9),(5,9),(5,14),(2,12)],mid);line([(3,6),(5,3),(9,3),(12,6)],hi);box((5,7,10,8),DARK);dot((6,7))
    elif motif=='flake':
        for a,b in [((7,1),(7,14)),((2,4),(13,11)),((2,11),(13,4))]:line([a,b],hi)
        for x,y in [(7,3),(4,5),(10,5),(4,10),(10,10),(7,12)]:ring((x-1,y-1,x+1,y+1),mid)
        dot((7,7))
    elif motif=='blade':
        poly([(12,1),(10,7),(5,12),(3,10),(8,4)],mid);line([(12,1),(4,10)],hi);line([(2,9),(6,13)],hi);box((1,13,3,14),mid)
    elif motif=='moon':
        d.ellipse((2,2,13,13),fill=mid);d.ellipse((6,0,15,10),fill=(0,0,0,0));line([(6,2),(4,5),(4,9),(7,12),(10,12)],hi);dot((12,2))
    elif motif=='mirror':
        poly([(7,1),(12,3),(13,11),(8,14),(3,12),(2,4)],mid);poly([(7,3),(10,4),(11,10),(8,12),(5,11),(4,5)],hi);line([(5,9),(9,5)],WHITE,1);dot((8,4))
    elif motif=='return':
        line([(2,6),(12,6),(9,3)],hi);line([(13,10),(3,10),(6,13)],mid);poly([(12,6),(8,2),(8,9)],hi);poly([(3,10),(7,7),(7,14)],mid)
    elif motif=='eye':
        poly([(1,7),(4,4),(7,3),(11,4),(14,7),(11,10),(7,11),(4,10)],mid);poly([(2,7),(5,5),(7,4),(10,5),(13,7),(10,9),(7,10),(5,9)],hi);d.ellipse((5,5,9,9),fill=DARK);dot((7,6))
    if col:
        # Vary the family silhouette position and add a small *semantic* glyph at right.
        # Compound pictures fit the same HUD slot at native size rather than text/number badges.
        im=im.resize((12,12),Image.Resampling.NEAREST)
        body=Image.new('RGBA',(16,16));body.alpha_composite(im,(0,0 if col in (1,3,5) else 3));im=body;d=ImageDraw.Draw(im)
        x,y=10,9 if col in (1,3,5) else 1
        glyphs={
          'people':['101','000','111','101','101'],'bolt':['011','010','110','010','100'],
          'arrow':['001','011','111','011','001'],'heart':['101','111','111','010','000'],
          'eye':['010','101','111','101','010'],'anchor':['010','111','010','101','111'],
          'stone':['010','111','111','111','000'],'burst':['101','010','111','010','101'],
          'shield':['111','101','101','111','010'],'near':['101','101','111','101','101'],
          'lock':['010','101','111','101','111'],'fist':['111','111','110','110','010'],
          'sword':['001','011','010','110','100'],'hook':['001','001','101','111','010'],
          'leaf':['011','111','110','100','100'],'drop':['010','010','111','111','010'],
          'wind':['111','001','111','100','111'],'chain':['011','010','111','010','110'],
          'snow':['101','010','111','010','101'],'halo':['111','101','111','000','010'],
          'boot':['110','110','011','111','000'],'plus':['010','010','111','010','010'],
          'minus':['000','000','111','000','000'],'balance':['010','111','101','111','010'],
          'cross':['101','101','010','101','101'],'sun':['010','111','101','111','010'],
          'flame':['010','011','101','111','010'],'hour':['111','101','010','101','111'],
          'moon':['110','100','100','110','011']}
        for j,row in enumerate(glyphs[accent]):
            for i,val in enumerate(row):
                if val=='1':d.rectangle((x+i,y+j,x+i,y+j),fill=WHITE if j<2 else hi)
        if col==5:
            d.point((14,1),fill=WHITE);d.point((13,2),fill=hi);d.point((14,3),fill=WHITE)
    mask=im.getchannel('A').filter(ImageFilter.MaxFilter(3));bg=Image.new('RGBA',(16,16),DARK);bg.putalpha(mask);bg.alpha_composite(im);return bg
atlas=Image.new('RGBA',(96,320))
for r,(mot,hi,mid,acc) in enumerate(ROWS):
    for c in range(6):atlas.alpha_composite(sprite(mot,hi,mid,acc[c-1] if c else None,c),(c*16,r*16))
assert len({atlas.crop((c*16,r*16,c*16+16,r*16+16)).tobytes() for r in range(20) for c in range(6)})==120
OUT.parent.mkdir(parents=True,exist_ok=True);atlas.save(OUT,optimize=True)
print('120 distinct original 16px sprites:',OUT)
import icon_plates; icon_plates.build('third_law_atlas')   # the game's texture: the same glyphs on their plates
