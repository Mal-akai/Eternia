"""Keldran's own building blocks: basalt and shale, honey timber, low clay roofs, copper gutters, and what stands about in a city of smiths and miners.
Called from generate_architecture.py, like thessa_props.py. All of it is decoration: racks, bins and carts hold nothing, and no forge here smelts.
"""
import random, math
from PIL import Image, ImageDraw

OXIDE=(146,56,42);HONEY=(190,136,74);IRON=(150,156,160);COPPER=(180,106,70);SOOT=(48,46,48);EMBER=(240,140,48);PATINA=(96,146,124)

def add_props(add, B, noise, M, E, TEX, textures):
    def keep(name,im):textures[name]=im;im.save(TEX/(name+'.png'));return im
    def shade(c,n):return tuple(max(0,min(255,v+n)) for v in c)
    def mix(a,b,t):return tuple(int(x+(y-x)*t) for x,y in zip(a,b))
    def moss(im,seed,n):
        r=random.Random(seed);d=ImageDraw.Draw(im)
        for _ in range(n):
            x,y=r.randrange(32),r.randrange(32);c=r.choice([(74,96,52),(92,116,60),(60,80,46),(112,130,72)]);d.line((x,y,x+r.randrange(1,5),y),fill=c)
            if r.random()<.5:d.point((x+1,min(31,y+1)),fill=shade(c,-12))
        return im
    # ---- stone ----
    def blocks(name,tones,joint,seed,rows,widths,hi=16):
        """Cut stone in courses: a light upper edge, a dark foot, a few chips."""
        r=random.Random(seed);im=noise(name,joint,3);d=ImageDraw.Draw(im);y=0
        for h in rows:
            x=-r.randrange(max(widths))
            while x<32:
                w=r.choice(widths);c=shade(r.choice(tones),r.randint(-5,5));d.rectangle((x,y,x+w-2,y+h-2),fill=c)
                d.line((x,y,x+w-2,y),fill=shade(c,hi));d.line((x,y,x,y+h-2),fill=shade(c,hi//2));d.line((x,y+h-2,x+w-2,y+h-2),fill=shade(c,-hi))
                for _ in range(w*h//14):d.point((x+r.randrange(1,max(2,w-2)),y+r.randrange(1,max(2,h-1))),fill=shade(c,r.choice((-12,-8,9,14))))
                x+=w
            y+=h
        return im
    basalt=[(72,74,82),(64,66,74),(80,82,88),(68,72,82),(76,74,78)]
    keep('basalt_ashlar',blocks('basalt_ashlar',basalt,(38,38,42),71,(11,10,11),(12,15,17)))
    keep('basalt_mossy',moss(blocks('basalt_mossy',basalt,(38,38,42),71,(11,10,11),(12,15,17)),72,44))
    shale=[(98,108,118),(86,96,108),(112,118,122),(92,98,104),(120,116,110),(80,90,104)]
    keep('shale_wall',blocks('shale_wall',shale,(52,56,62),73,(3,4,3,5,3,4,3,4,3),(9,13,17,21),13))
    def field(name,seed,tones):
        """Round stones from the river, no two alike, bedded in pale lime."""
        r=random.Random(seed);im=noise(name,(150,142,126),5);px=im.load();pts=[]
        for gy in range(4):
            for gx in range(4):pts.append((gx*8+4+r.randint(-2,2)+(4 if gy%2 else 0),gy*8+4+r.randint(-2,2),shade(r.choice(tones),r.randint(-7,7))))
        for y in range(32):
            for x in range(32):
                ds=sorted((math.hypot(min(abs(x-a),32-abs(x-a)),min(abs(y-b),32-abs(y-b))*1.12),i) for i,(a,b,_) in enumerate(pts))
                gap=ds[1][0]-ds[0][0]
                if gap>1.1:
                    a,b,c=pts[ds[0][1]];dy=(y-b+16)%32-16;dx=(x-a+16)%32-16;px[x,y]=shade(c,int(-dy*4.5-dx*2)+r.randint(-4,4)-(14 if gap<2 else 0))
        return im
    keep('fieldstone',field('fieldstone',74,[(132,122,108),(112,108,104),(148,134,112),(104,100,100),(140,116,96),(122,124,124)]))
    # Furnace lining: brick that has been red so often it stays a little red.
    im=blocks('kiln_brick',[(112,58,46),(96,50,42),(128,66,48),(82,46,42)],(44,32,32),75,(5,6,5,5,6,5),(8,9),12);d=ImageDraw.Draw(im);r=random.Random(75)
    for _ in range(16):x,y=r.randrange(32),r.randrange(32);d.point((x,y),fill=r.choice([(196,96,48),(226,130,58),(40,30,30)]))
    keep('kiln_brick',im)
    r=random.Random(76);im=noise('cinder_paving',(74,68,66),6);d=ImageDraw.Draw(im)
    for _ in range(70):x,y=r.randrange(32),r.randrange(32);c=r.choice([(98,90,86),(54,50,52),(122,74,56),(110,106,104),(44,42,44)]);d.rectangle((x,y,x+r.randrange(1,4),y+r.randrange(0,2)),fill=c);d.point((x,y),fill=shade(c,18))
    keep('cinder_paving',im)
    # ---- timber and plaster ----
    def planks(name,c,seed,sooty=0,h=8):
        r=random.Random(seed);im=noise(name,c,4);d=ImageDraw.Draw(im)
        for y in range(0,32,h):
            t=shade(c,r.randint(-10,10));d.rectangle((0,y,31,y+h-1),fill=t)
            for _ in range(7):a=r.randrange(30);yy=y+r.randrange(1,h-1);d.line((a,yy,a+r.randrange(3,10),yy),fill=shade(t,r.choice((-14,-9,10))))
            d.line((0,y,31,y),fill=shade(t,20));d.line((0,y+h-1,31,y+h-1),fill=shade(t,-34));x=r.randrange(4,28);d.line((x,y+1,x,y+h-1),fill=shade(t,-30));d.point((x-2,y+3),fill=(60,56,54));d.point((x+2,y+3),fill=(60,56,54))
            if r.random()<.6:kx=r.randrange(4,26);d.ellipse((kx,y+2,kx+3,y+4),fill=shade(t,-26))
        for _ in range(sooty):x,y=r.randrange(32),r.randrange(32);d.line((x,y,x+r.randrange(2,6),y),fill=mix(im.getpixel((x,y)),SOOT,.4))
        return im
    keep('honey_planks',planks('honey_planks',HONEY,81));keep('smoked_planks',planks('smoked_planks',(74,56,46),82,20))
    def frame(name,fill,how):
        im=noise(name,fill,5);d=ImageDraw.Draw(im);t=(150,100,54)
        r=random.Random(len(name))
        for _ in range(9):x,y=r.randrange(4,26),r.randrange(4,26);d.line((x,y,x+r.randrange(1,5),y+r.randrange(0,2)),fill=shade(fill,r.choice((-14,10))))
        def beam(p,w=5):
            d.line(p,fill=shade(t,-46),width=w+1);d.line(p,fill=t,width=w-1)
        if how=='braced':beam((3,31,29,3))
        if how=='crossed':beam((2,29,29,2));beam((2,2,29,29))
        for box in ((0,0,31,4),(0,27,31,31),(0,0,4,31),(27,0,31,31)):d.rectangle(box,fill=t)
        d.line((0,0,31,0),fill=shade(t,30));d.line((0,27,31,27),fill=shade(t,24));d.line((5,5,26,5),fill=shade(t,-52));d.line((5,5,5,26),fill=shade(t,-46));d.line((0,31,31,31),fill=shade(t,-42));d.line((26,5,26,26),fill=shade(fill,-24))
        for x,y in ((2,2),(29,2),(2,29),(29,29)):d.rectangle((x-1,y-1,x,y),fill=(66,62,62))
        return keep(name,im)
    smoke=(204,190,166);red=(158,74,56)
    for k,c in (('smoke',smoke),('oxide',red)):
        frame(k+'_framed',c,'');frame(k+'_braced',c,'braced')
    frame('smoke_crossed',smoke,'crossed')
    im=planks('strapped_timber',(104,72,46),83,8,16);d=ImageDraw.Draw(im)
    for x in (5,23):
        d.rectangle((x,0,x+4,31),fill=(76,80,86));d.line((x,0,x,31),fill=(122,128,134));d.line((x+4,0,x+4,31),fill=(44,46,50))
        for y in (4,12,20,28):d.point((x+2,y),fill=(172,178,182));d.point((x+2,y+1),fill=(40,42,46))
    keep('strapped_timber',im)
    # ---- roofs ----
    def tiles(name,tones,gap,seed):
        """Low clay tiles, each one round, every row half a tile on."""
        r=random.Random(seed);im=noise(name,gap,3);d=ImageDraw.Draw(im)
        for row,y in enumerate(range(0,32,8)):
            for x in range(-4 if row%2 else 0,32,8):
                c=shade(r.choice(tones),r.randint(-8,8));d.rectangle((x,y,x+6,y+6),fill=c);d.line((x,y,x+6,y),fill=shade(c,-34));d.line((x+1,y+1,x+1,y+5),fill=shade(c,15));d.line((x+2,y+2,x+2,y+6),fill=shade(c,26));d.line((x+6,y+1,x+6,y+5),fill=shade(c,-22));d.line((x+1,y+6,x+5,y+6),fill=shade(c,12))
                if r.random()<.25:d.point((x+4,y+3),fill=shade(c,-26))
        return im
    clay=[(162,72,48),(148,62,44),(174,84,54),(138,56,44),(156,78,56)]
    keep('clay_tiles',tiles('clay_tiles',clay,(70,32,28),91))
    im=moss(tiles('clay_tiles_mossy',[shade(c,-16) for c in clay],(58,34,28),91),92,24);d=ImageDraw.Draw(im);r=random.Random(93)
    for _ in range(5):x,y=r.randrange(32),r.randrange(32);d.line((x,y,x+r.randrange(1,3),y),fill=(150,152,146))
    keep('clay_tiles_mossy',im)
    keep('clay_tiles_sooty',tiles('clay_tiles_sooty',[(84,56,50),(74,50,48),(98,60,50),(66,48,48)],(38,28,28),94))
    im=noise('gutter_copper',COPPER,6);d=ImageDraw.Draw(im);r=random.Random(95)
    for y,c in ((0,36),(1,20),(14,-26),(15,-40),(16,30),(31,-34)):d.line((0,y,31,y),fill=shade(COPPER,c))
    for _ in range(26):x,y=r.randrange(32),r.randrange(32);d.line((x,y,x,min(31,y+r.randrange(1,6))),fill=mix(COPPER,PATINA,r.choice((.5,.8,1))))
    keep('gutter_copper',im)
    im=noise('dark_iron',(66,68,74),5);d=ImageDraw.Draw(im)
    for y,c in ((0,30),(1,14),(15,-20),(16,18),(31,-26)):d.line((0,y,31,y),fill=shade((66,68,74),c))
    r=random.Random(96)
    for _ in range(12):x,y=r.randrange(32),r.randrange(32);d.point((x,y),fill=r.choice([(112,68,50),(98,102,108)]))
    keep('dark_iron',im)
    im=noise('pale_iron',IRON,5);d=ImageDraw.Draw(im)
    for i in range(-32,32,9):d.line((i,31,i+31,0),fill=shade(IRON,18))
    d.rectangle((0,0,31,31),outline=shade(IRON,-34));keep('pale_iron',im)
    def painted(name,c):
        im=noise(name,c,4);d=ImageDraw.Draw(im)
        for x in (0,10,21):d.line((x,0,x,31),fill=shade(c,-36));d.line((x+1,0,x+1,31),fill=shade(c,18))
        for y in (5,25):d.rectangle((0,y,31,y+2),fill=(60,58,60));d.point((4,y+1),fill=(150,150,150));d.point((26,y+1),fill=(150,150,150))
        return keep(name,im)
    painted('shutter_oxide',(150,52,40));painted('shutter_amber',(206,142,54))
    # ---- what lies in things ----
    def heap(name,base,bits,seed):
        r=random.Random(seed);im=noise(name,base,7);d=ImageDraw.Draw(im)
        for _ in range(46):x,y,w=r.randrange(32),r.randrange(32),r.randrange(2,6);c=shade(r.choice(bits),r.randint(-8,8));d.rectangle((x,y,x+w,y+w-1),fill=c);d.line((x,y,x+w,y),fill=shade(c,24));d.line((x,y+w-1,x+w,y+w-1),fill=shade(c,-24))
        return keep(name,im)
    heap('heap_charcoal',(34,32,34),[(44,42,46),(30,28,30),(58,56,60)],101)
    heap('heap_iron_ore',(96,84,76),[(122,110,102),(168,122,94),(96,90,88),(188,140,108)],102)
    heap('heap_copper_ore',(92,88,82),[(112,106,98),(182,104,72),(88,140,118),(98,92,88)],103)
    heap('heap_roots',(96,66,44),[(196,112,48),(168,82,70),(206,184,140),(142,98,60)],104)
    heap('heap_rivets',(94,98,104),[(140,146,152),(110,114,120),(174,178,182)],105)
    im=noise('hot_coals',(58,34,30),8);d=ImageDraw.Draw(im);r=random.Random(106)
    for _ in range(44):x,y=r.randrange(32),r.randrange(32);c=r.choice([(255,190,86),(246,128,40),(212,74,30),(70,42,36),(44,32,32)]);d.rectangle((x,y,x+r.randrange(1,4),y+r.randrange(1,3)),fill=c)
    keep('hot_coals',im)
    im=noise('leather_worn',(128,80,50),6);d=ImageDraw.Draw(im)
    d.rectangle((1,1,30,30),outline=(84,50,32));
    for i in range(3,30,4):d.point((i,3),fill=(212,178,126));d.point((i,28),fill=(212,178,126));d.point((3,i),fill=(212,178,126));d.point((28,i),fill=(212,178,126))
    for p in ((8,12,16,14),(14,20,24,19)):d.line(p,fill=(150,100,66))
    keep('leather_worn',im)
    im=noise('slate_board',(44,50,54),4);d=ImageDraw.Draw(im);d.rectangle((0,0,31,31),outline=(140,96,54),width=2);r=random.Random(107)
    for y in (6,11,16,21,26):
        x=5
        while x<17:w=r.randrange(2,6);d.line((x,y,x+w,y),fill=(208,208,198));x+=w+2
        for k in range(r.randrange(2,5)):d.line((20+k*2,y-2,20+k*2,y+1),fill=(226,196,120))
    keep('slate_board',im)
    im=noise('pegboard',(152,110,66),5);d=ImageDraw.Draw(im);d.rectangle((0,0,31,31),outline=(92,62,38),width=2)
    d.line((6,8,6,25),fill=(78,54,36),width=2);d.rectangle((3,5,10,9),fill=(152,158,164));d.line((3,5,10,5),fill=(204,208,210))      # a hammer
    d.line((14,5,17,24),fill=(66,68,72),width=2);d.line((18,5,14,24),fill=(100,104,110),width=2);d.point((16,14),fill=(200,204,206))     # tongs
    d.polygon([(23,5),(27,5),(27,16),(25,20),(23,16)],fill=(168,174,178));d.rectangle((24,20,26,26),fill=(78,54,36));d.line((27,5,27,16),fill=(110,114,120))   # a file
    keep('pegboard',im)
    im=noise('pattern_sheet',(216,202,168),4);d=ImageDraw.Draw(im);d.rectangle((0,0,31,31),outline=(150,104,58),width=2);ink=(54,74,110)
    d.ellipse((4,4,15,15),outline=ink);d.ellipse((8,8,11,11),outline=ink)
    for a in range(0,360,45):d.line((9.5+6*math.cos(math.radians(a)),9.5+6*math.sin(math.radians(a)),9.5+8*math.cos(math.radians(a)),9.5+8*math.sin(math.radians(a))),fill=ink)
    d.rectangle((19,5,27,9),outline=ink);d.line((23,9,23,20),fill=ink);d.line((5,20,15,27),fill=(176,58,44));d.line((5,27,15,20),fill=(176,58,44))
    for y in (22,25):d.line((18,y,27,y),fill=(130,116,90))
    keep('pattern_sheet',im)
    im=noise('names_stone',(108,112,118),4);d=ImageDraw.Draw(im);d.rectangle((0,0,31,31),outline=(74,78,84),width=2);d.line((2,2,29,2),fill=(146,150,154));r=random.Random(108)
    for y in range(7,28,4):x=5+r.randrange(3);d.line((x,y,x+r.randrange(6,10),y),fill=(206,202,184));d.line((x+12,y,min(27,x+12+r.randrange(4,9)),y),fill=(206,202,184))
    keep('names_stone',im)
    im=noise('woollen_patch',(142,58,44),5);d=ImageDraw.Draw(im)
    for x in range(0,32,16):
        for y in range(0,32,16):
            c=[(150,60,46),(206,150,72),(86,84,88),(120,132,96)][(x//16+y//16*2+x*y//256)%4];d.rectangle((x,y,x+15,y+15),fill=c)
            for i in range(1,15,3):d.line((x+i,y+1,x+i,y+14),fill=shade(c,12))
            for i in range(1,15,4):d.point((x+i,y),fill=(232,220,196));d.point((x,y+i),fill=(232,220,196))
    keep('woollen_patch',im)
    # ---- cloth and signs ----
    def cloth(name,bg,draw,edge):
        im=noise(name,bg,3);d=ImageDraw.Draw(im)
        for x in (7,15,24):d.line((x,0,x,31),fill=shade(bg,-10));d.line((x+1,0,x+1,31),fill=shade(bg,8))
        draw(d);d.rectangle((0,0,31,31),outline=edge);return keep(name,im)
    silver=(214,218,220);dark=(34,32,36)
    def forge(d):
        d.polygon([(1,29),(10,13),(14,20),(14,29)],fill=dark,outline=(98,90,92));d.polygon([(30,29),(21,11),(17,20),(17,29)],fill=dark,outline=(98,90,92))
        d.ellipse((13,23,18,28),fill=EMBER);d.ellipse((14,24,17,27),fill=(255,214,120));d.line((16,3,16,19),fill=HONEY,width=2);d.rectangle((9,3,22,9),fill=silver);d.line((9,3,22,3),fill=(246,248,248));d.line((9,9,22,9),fill=(140,146,150))
    def pick(d):d.arc((4,5,27,24),200,340,fill=silver,width=3);d.line((16,6,16,28),fill=HONEY,width=2);d.ellipse((22,21,27,26),fill=EMBER)
    def flame(d):d.polygon([(16,3),(23,14),(22,24),(16,28),(9,24),(8,15),(12,17)],fill=(222,96,36));d.polygon([(16,12),(20,20),(16,27),(12,21)],fill=(252,206,98))
    def hammer(d):d.line((9,27,20,9),fill=HONEY,width=3);d.polygon([(12,5),(17,2),(28,10),(24,15)],fill=silver);d.line((5,28,14,28),fill=silver,width=2)
    def wall(d):
        for y in (6,12,18):
            for x in range(4 if y%4 else 0,28,9):d.rectangle((x+1,y,x+7,y+4),fill=(146,152,156),outline=dark)
        d.polygon([(6,28),(16,22),(26,28)],outline=silver)
    def wheel(d):
        d.ellipse((5,5,26,26),outline=HONEY,width=3)
        for a in range(0,180,45):x,y=9*math.cos(math.radians(a)),9*math.sin(math.radians(a));d.line((15.5-x,15.5-y,15.5+x,15.5+y),fill=HONEY)
        d.ellipse((13,13,18,18),fill=silver)
    def bowl(d):
        d.pieslice((5,8,26,29),0,180,fill=(196,176,140),outline=dark);d.line((21,4,14,18),fill=HONEY,width=2)
        for x in (10,15,20):d.arc((x-2,4,x+2,11),90,270,fill=(224,224,220))
    cloth('sign_living_forge',OXIDE,forge,(196,200,204))
    signs={'mining':('Mining Bench',(62,66,76),pick,'iron_nugget'),'smelting':('Smelting Bench',(58,44,42),flame,'charcoal'),'finishing':('Finishing Bench',(122,46,38),hammer,'flint'),
        'masonry':('Masonry Bench',(96,88,78),wall,'brick'),'hauling':('Hauling Bench',(66,84,60),wheel,'stick'),'household':('Household Bench',(150,102,48),bowl,'bowl')}
    for k,(n,bg,fn,_) in signs.items():cloth('sign_'+k,bg,fn,(60,58,60))

    # ==== blocks ====
    def cube(id,label,t,recipe,count=4,wood=False):add(id,label,[B(0,0,0,16,16,16,t)],recipe,count=count,wood=wood)
    def slope(id,label,t,of):add(id,label,[B(0,0,0,16,8,16,t),B(0,8,0,16,16,8,t)],[E+of]*3,count=4,rotate=True)
    cube('basalt_ashlar','Basalt Ashlar','basalt_ashlar',[M+'basalt',M+'cobblestone'],2)
    cube('mossy_basalt_ashlar','Mossy Basalt Ashlar','basalt_mossy',[E+'basalt_ashlar',M+'moss_block'],1)
    cube('shale_wall','Shale Wall','shale_wall',[M+'cobbled_deepslate',M+'clay_ball',M+'flint'],2)
    cube('fieldstone','Fieldstone','fieldstone',[M+'cobblestone',M+'gravel'],2)
    cube('kiln_brick','Kiln Brick','kiln_brick',[M+'bricks',M+'charcoal'],1)
    cube('cinder_paving','Cinder Paving','cinder_paving',[M+'gravel',M+'charcoal'],2)
    cube('honey_planks','Honey Timber Planks','honey_planks',[M+'oak_planks',M+'oak_planks',M+'honeycomb'],2,True)
    cube('smoked_planks','Smoked Planks','smoked_planks',[M+'spruce_planks',M+'spruce_planks',M+'charcoal'],2,True)
    cube('strapped_timber','Iron-Strapped Timber','strapped_timber',[M+'spruce_log',M+'iron_nugget'],2,True)
    for k,n,dye in (('smoke','Smoke-White','white'),('oxide','Oxide Red','red')):
        cube(k+'_framed_plaster',n+' Honey-Framed Plaster',k+'_framed',[M+'clay_ball',M+'stick',M+dye+'_dye'],2,True)
        cube(k+'_braced_plaster',n+' Honey-Braced Plaster',k+'_braced',[E+k+'_framed_plaster',M+'stick'],1,True)
    cube('smoke_crossed_plaster','Smoke-White Honey-Crossed Plaster','smoke_crossed',[E+'smoke_framed_plaster',M+'stick',M+'stick'],1,True)
    slope('basalt_steps','Basalt Steps','basalt_ashlar','basalt_ashlar')
    add('basalt_parapet','Basalt Parapet',[B(0,0,4,16,10,12,'basalt_ashlar'),B(0,10,3,16,13,13,'shale_wall')],[E+'basalt_ashlar',E+'shale_wall'],count=3,rotate=True)
    cube('clay_tiles','Low Clay Tiles','clay_tiles',[M+'terracotta',M+'brick',M+'flint'],2)
    slope('clay_tile_slope','Clay Tile Slope','clay_tiles','clay_tiles')
    cube('mossy_clay_tiles','Mossy Clay Tiles','clay_tiles_mossy',[E+'clay_tiles',M+'moss_carpet',M+'flint'],1)
    slope('mossy_clay_tile_slope','Mossy Clay Tile Slope','clay_tiles_mossy','mossy_clay_tiles')
    cube('sooty_clay_tiles','Sooty Clay Tiles','clay_tiles_sooty',[E+'clay_tiles',M+'charcoal',M+'flint'],1)
    slope('sooty_clay_tile_slope','Sooty Clay Tile Slope','clay_tiles_sooty','sooty_clay_tiles')
    add('clay_tile_ridge','Clay Tile Ridge',[B(0,0,0,16,8,16,'clay_tiles'),B(4,8,0,12,11,16,'clay_tiles'),B(6,11,0,10,13,16,'gutter_copper')],[E+'clay_tiles',M+'copper_ingot',M+'flint'],count=3,rotate=True)
    add('copper_gutter','Copper Gutter',[B(0,8,9,16,9,16,'gutter_copper'),B(0,9,9,16,13,10,'gutter_copper'),B(0,9,15,16,13,16,'gutter_copper')],[M+'copper_ingot']*2,count=4,rotate=True)
    add('copper_downpipe','Copper Downpipe',[B(6,0,12,10,16,16,'gutter_copper'),B(5,3,11,11,5,16,'gutter_copper'),B(5,12,11,11,14,16,'gutter_copper')],[M+'copper_ingot'],count=3,rotate=True)
    add('smoke_pot','Chimney Pot',[B(3,0,3,13,3,13,'kiln_brick'),B(4,3,4,12,10,12,'clay_tiles'),B(3,10,3,13,12,13,'clay_tiles_sooty'),B(5,12,5,11,13,11,'heap_charcoal')],[M+'flower_pot',M+'charcoal',M+'flint'],count=2)
    for k,n,dye in (('oxide','Oxide Red','red'),('amber','Amber','orange')):
        add(k+'_shutters',n+' Plank Shutters',[B(0,0,13,4,16,16,'shutter_'+k),B(12,0,13,16,16,16,'shutter_'+k)],[M+'spruce_trapdoor',M+dye+'_dye'],count=2,wood=True,rotate=True)
    add('iron_railing','Iron-Strapped Railing',[B(0,11,6,16,14,10,'strapped_timber'),B(0,5,7,16,7,9,'dark_iron'),B(1,0,6,4,11,10,'smoked_planks'),B(12,0,6,15,11,10,'smoked_planks')],[M+'oak_fence',M+'iron_nugget'],count=2,wood=True,rotate=True)
    # ---- the forge ----
    add('cold_anvil','The Common Anvil',[B(2,0,3,14,3,13,'smoked_planks'),B(3,3,4,13,5,12,'dark_iron'),B(6,5,5,11,9,11,'dark_iron'),B(4,9,4,15,14,12,'dark_iron'),B(4,14,4,15,15,12,'pale_iron'),B(1,11,6,4,14,10,'dark_iron'),B(0,12,7,1,14,9,'pale_iron')],[M+'iron_block',E+'basalt_ashlar'],rotate=True)
    add('forge_hearth','Forge Hearth',[B(0,0,1,16,11,16,'kiln_brick'),B(2,11,2,14,13,14,'hot_coals'),B(0,11,0,2,14,16,'dark_iron'),B(14,11,0,16,14,16,'dark_iron'),B(2,11,14,14,16,16,'dark_iron'),B(3,3,0,13,9,1,'hot_coals')],[E+'kiln_brick',M+'charcoal',M+'iron_ingot'],light=13,rotate=True)
    add('great_bellows','Great Bellows',[B(0,0,2,2,9,4,'smoked_planks'),B(14,0,2,16,9,4,'smoked_planks'),B(1,4,3,15,6,16,'honey_planks'),B(2,6,4,14,11,15,'leather_worn'),B(1,11,3,15,13,16,'honey_planks'),B(6,5,0,10,9,4,'dark_iron'),B(7,13,12,9,16,14,'dark_iron')],[M+'leather',M+'oak_planks',M+'iron_nugget'],wood=True,rotate=True)
    add('quench_trough','Quench Trough',[B(0,0,3,16,2,13,'strapped_timber'),B(0,2,3,16,10,5,'strapped_timber'),B(0,2,11,16,10,13,'strapped_timber'),B(0,2,5,2,10,11,'strapped_timber'),B(14,2,5,16,10,11,'strapped_timber'),B(2,2,5,14,8,11,'glass_cobalt')],[M+'oak_planks',M+'iron_nugget',M+'clay_ball'],wood=True,rotate=True)
    add('peg_board','Board of Pegged Tools',[B(0,0,14,16,16,16,'honey_planks'),B(1,1,13,15,15,14,'pegboard')],[M+'oak_planks',M+'iron_nugget'],count=2,wood=True,rotate=True)
    add('smiths_bench',"Finisher's Bench",[B(0,10,0,16,13,16,'honey_planks'),B(1,0,1,4,10,4,'smoked_planks'),B(12,0,1,15,10,4,'smoked_planks'),B(1,0,12,4,10,15,'smoked_planks'),B(12,0,12,15,10,15,'smoked_planks'),B(1,3,2,15,5,14,'smoked_planks'),B(3,5,4,8,8,10,'heap_rivets'),B(2,13,4,6,16,8,'dark_iron'),B(8,13,9,15,14,11,'pale_iron'),B(9,13,3,11,14,7,'honey_planks')],[M+'oak_planks',M+'iron_ingot',M+'stick'],wood=True,rotate=True)
    bars=lambda y,t,n=4:[B(1+i*4,y,1,3+i*4,y+2,15,t) for i in range(n)]
    add('bar_rack','Rack of Labelled Bars',[B(0,0,0,2,16,2,'smoked_planks'),B(14,0,0,16,16,2,'smoked_planks'),B(0,0,14,2,16,16,'smoked_planks'),B(14,0,14,16,16,16,'smoked_planks'),B(0,2,0,16,3,16,'dark_iron'),B(0,8,0,16,9,16,'dark_iron'),B(0,14,0,16,15,16,'dark_iron')]+[B(2+i*4,3,1,5+i*4,5,15,'pale_iron') for i in range(3)]+[B(2+i*4,9,1,5+i*4,11,15,'gutter_copper') for i in range(3)]+[B(2,3,0,14,4,1,'pattern_sheet')],[M+'iron_ingot',M+'copper_ingot',M+'stick'],count=2,wood=True,rotate=True)
    add('bar_stack','Stack of Bars',bars(0,'pale_iron')+[B(1,2,1+i*4,15,4,3+i*4,'dark_iron') for i in range(4)]+bars(4,'gutter_copper',3),[M+'iron_ingot',M+'copper_ingot'],count=2,rotate=True)
    add('rivet_keg','Keg of Rivets',[B(3,0,3,13,9,13,'honey_planks'),B(4,9,4,12,10,12,'heap_rivets'),B(6,10,6,10,11,10,'heap_rivets')]+[B(2,y,2,14,y+1,3,'dark_iron') for y in (2,7)]+[B(2,y,13,14,y+1,14,'dark_iron') for y in (2,7)]+[B(2,y,3,3,y+1,13,'dark_iron') for y in (2,7)]+[B(13,y,3,14,y+1,13,'dark_iron') for y in (2,7)],[M+'barrel',M+'iron_nugget'],count=2,wood=True)
    add('charcoal_heap','Heap of Charcoal',[B(0,0,0,16,4,16,'heap_charcoal'),B(2,4,2,14,8,14,'heap_charcoal'),B(5,8,4,12,11,11,'heap_charcoal')],[M+'charcoal']*3,count=2)
    add('tool_barrel','Barrel of Handles',[B(3,0,3,13,9,13,'honey_planks'),B(2,2,2,14,3,14,'dark_iron'),B(2,7,2,14,8,14,'dark_iron'),B(5,9,5,6,16,6,'honey_planks'),B(9,9,6,10,15,7,'smoked_planks'),B(6,9,10,7,14,11,'honey_planks'),B(10,9,10,11,16,11,'honey_planks'),B(4,14,4,7,16,7,'pale_iron')],[M+'barrel',M+'stick',M+'stick'],count=2,wood=True)
    # ---- the mine ----
    def cart(load):return [B(0,0,0,16,1,2,'dark_iron'),B(0,0,14,16,1,16,'dark_iron'),B(2,1,1,5,4,3,'dark_iron'),B(11,1,1,14,4,3,'dark_iron'),B(2,1,13,5,4,15,'dark_iron'),B(11,1,13,14,4,15,'dark_iron'),B(1,4,2,15,12,14,'strapped_timber'),B(2,12,3,14,14,13,load),B(5,14,5,11,16,11,load)]
    add('ore_cart','Cart of Iron Ore',cart('heap_iron_ore'),[M+'minecart',M+'raw_iron'],rotate=True)
    add('coal_cart','Cart of Coal',cart('heap_charcoal'),[M+'minecart',M+'coal'],rotate=True)
    def bin_(load):return [B(0,0,0,16,2,16,'smoked_planks'),B(0,2,14,16,14,16,'smoked_planks'),B(0,2,0,2,12,14,'smoked_planks'),B(14,2,0,16,12,14,'smoked_planks'),B(2,2,1,14,7,2,'smoked_planks'),B(2,2,2,14,8,14,load),B(3,8,6,13,11,14,load),B(4,3,0,12,6,1,'pattern_sheet')]
    for k,n,t,item in (('iron','Iron','heap_iron_ore','raw_iron'),('copper','Copper','heap_copper_ore','raw_copper')):add(k+'_ore_bin','Bin of '+n+' Ore',bin_(t),[M+'spruce_planks',M+item],count=2,wood=True,rotate=True)
    lampb=lambda y:[B(5,y,5,11,y+1,11,'dark_iron'),B(6,y+1,6,10,y+6,10,'embers'),B(5,y+1,5,6,y+6,6,'dark_iron'),B(10,y+1,5,11,y+6,6,'dark_iron'),B(5,y+1,10,6,y+6,11,'dark_iron'),B(10,y+1,10,11,y+6,11,'dark_iron'),B(4,y+6,4,12,y+8,12,'gutter_copper'),B(6,y+8,6,10,y+9,10,'gutter_copper')]
    add('miners_lamp',"Miner's Lamp",lampb(0)+[B(6,9,7,7,12,9,'dark_iron'),B(9,9,7,10,12,9,'dark_iron'),B(6,12,7,10,13,9,'dark_iron')],[M+'lantern',M+'copper_ingot',M+'flint'],light=14)
    add('hanging_miners_lamp',"Hanging Miner's Lamp",lampb(3)+[B(7,12,7,9,16,9,'dark_iron')],[E+'miners_lamp',M+'iron_nugget',M+'flint'],light=14)
    add('wall_miners_lamp',"Miner's Lamp on a Hook",[B(6,6,15,10,15,16,'smoked_planks'),B(7,13,6,9,15,15,'dark_iron')]+lampb(3),[E+'miners_lamp',M+'stick',M+'flint'],light=14,rotate=True)
    add('lamp_rack','Rack of Numbered Lamps',[B(0,0,12,16,16,16,'honey_planks'),B(0,1,6,16,2,12,'smoked_planks'),B(0,9,6,16,10,12,'smoked_planks')]+[p for y in (2,10) for x,on in ((1,1),(6,0),(11,1)) if not(y==10 and x==6) for p in (B(x,y,7,x+4,y+1,11,'dark_iron'),B(x+1,y+1,8,x+3,y+4,10,'embers' if on else 'glass_sea'),B(x,y+4,7,x+4,y+5,11,'gutter_copper'))],[M+'spruce_planks',E+'miners_lamp',M+'flint'],wood=True,light=8,rotate=True)
    add('mine_props','Pit Props',[B(0,0,0,5,5,16,'honey_planks'),B(6,0,0,11,5,16,'honey_planks'),B(12,0,1,16,4,15,'honey_planks'),B(2,5,1,7,10,15,'honey_planks'),B(8,5,0,13,10,16,'honey_planks'),B(5,10,1,10,15,15,'honey_planks')],[M+'oak_log',M+'stick'],count=2,wood=True,rotate=True)
    # ---- boards ----
    for k,n,t,item in (('tally','Tally Board','slate_board','charcoal'),('pattern','Pattern Board','pattern_sheet','paper')):add(k+'_board',n,[B(0,0,13,16,16,16,'honey_planks'),B(1,1,12,15,15,13,t)],[M+'oak_planks',M+item],count=2,wood=True,rotate=True)
    add('name_stone','Stone of Names',[B(0,0,9,16,2,16,'basalt_ashlar'),B(1,2,11,15,16,15,'basalt_ashlar'),B(2,3,10,14,15,11,'names_stone')],[E+'basalt_ashlar',M+'flint'],count=2,rotate=True)
    add('craft_bench','Delegate’s Bench',[B(0,6,2,16,9,14,'honey_planks'),B(1,0,3,4,6,13,'smoked_planks'),B(12,0,3,15,6,13,'smoked_planks'),B(0,9,12,16,16,14,'honey_planks'),B(1,9,3,15,10,12,'leather_worn')],[M+'oak_planks',M+'leather'],count=2,wood=True,rotate=True)
    # ---- home and road ----
    add('stew_pot','Coalpot',[B(1,0,1,15,2,15,'kiln_brick'),B(3,2,3,13,3,13,'hot_coals'),B(2,4,2,14,13,14,'dark_iron'),B(3,13,3,13,14,13,'heap_roots'),B(0,10,7,2,12,9,'dark_iron'),B(14,10,7,16,12,9,'dark_iron')],[M+'cauldron',M+'charcoal'],light=7)
    add('odd_bowls','Mismatched Bowls',[B(1,0,1,7,3,7,'clay'),B(2,3,2,6,5,6,'pale_iron'),B(9,0,3,15,3,9,'honey_planks'),B(10,3,4,14,4,8,'heap_roots'),B(4,0,9,10,3,15,'glass_sea'),B(12,0,11,13,1,16,'honey_planks')],[M+'bowl',M+'brick'],count=2,wood=True)
    add('root_crate','Crate of Roots',[B(0,0,0,16,8,16,'honey_planks'),B(1,8,1,15,10,15,'heap_roots'),B(4,10,4,12,12,12,'heap_roots')],[M+'oak_planks',M+'potato',M+'carrot'],count=2,wood=True)
    add('firewood','Stack of Firewood',[B(0,0,2,16,16,14,'cedar')]+[B(x,y,1,x+4,y+4,15,'honey_planks') for x,y in ((0,1),(6,0),(11,2),(3,6),(9,6),(1,11),(6,11),(12,10))],[M+'oak_log'],count=2,wood=True,rotate=True)
    add('wash_trough','Washing Trough',[B(0,0,2,16,8,4,'shale_wall'),B(0,0,12,16,8,14,'shale_wall'),B(0,0,4,2,8,12,'shale_wall'),B(14,0,4,16,8,12,'shale_wall'),B(2,0,4,14,6,12,'glass_sea'),B(3,6,1,8,9,15,'sailcloth')],[E+'shale_wall',M+'white_wool'],rotate=True)
    add('patchwork_rug','Patchwork Rug',[B(0,0,0,16,1,16,'woollen_patch')],[M+'red_wool',M+'yellow_wool',M+'gray_wool'],count=3,wood=True)
    add('boot_rack','Boot Rack',[B(0,0,8,16,2,16,'honey_planks'),B(0,7,8,16,8,16,'honey_planks')]+[p for x,y in ((1,2),(6,2),(11,2),(3,8),(9,8)) for p in (B(x,y,8,x+4,y+2,14,'leather_worn'),B(x,y+2,11,x+4,y+5,15,'leather_worn'))],[M+'oak_planks',M+'leather',M+'flint'],wood=True,rotate=True)
    add('hide_frame','Hide on a Frame',[B(0,0,7,2,16,9,'smoked_planks'),B(14,0,7,16,16,9,'smoked_planks'),B(2,14,7,14,16,9,'smoked_planks'),B(2,1,7,14,3,9,'smoked_planks'),B(3,4,7,13,13,8,'leather_worn')],[M+'stick',M+'stick',M+'leather'],count=2,wood=True,rotate=True)
    add('spare_wheel','Spare Wheel',[B(3,0,12,13,2,15,'honey_planks'),B(3,14,12,13,16,15,'honey_planks'),B(0,3,12,2,13,15,'honey_planks'),B(14,3,12,16,13,15,'honey_planks'),B(1,1,12,4,4,15,'honey_planks'),B(12,1,12,15,4,15,'honey_planks'),B(1,12,12,4,15,15,'honey_planks'),B(12,12,12,15,15,15,'honey_planks'),B(7,2,13,9,14,14,'smoked_planks'),B(2,7,13,14,9,14,'smoked_planks'),B(6,6,12,10,10,16,'dark_iron')],[M+'stick']*4+[M+'iron_nugget'],wood=True,rotate=True)
    add('gear_toy','Gear Toy',[B(4,0,5,12,2,11,'honey_planks'),B(5,2,7,11,8,9,'gutter_copper'),B(4,4,7,12,6,9,'gutter_copper'),B(7,4,5,9,6,11,'dark_iron'),B(11,5,6,14,10,8,'pale_iron')],[M+'stick',M+'copper_ingot',M+'flint'],rotate=True)
    add('mended_kettle','Mended Kettle',[B(4,0,4,12,7,12,'gutter_copper'),B(5,7,5,11,9,11,'gutter_copper'),B(7,9,7,9,10,9,'dark_iron'),B(1,4,7,4,6,9,'gutter_copper'),B(11,2,3,13,5,7,'pale_iron'),B(5,10,7,11,12,9,'dark_iron')],[M+'copper_ingot',M+'copper_ingot',M+'iron_nugget'],rotate=True)
    add('forge_awning','Oilcloth Forge Awning',[B(0,12,0,16,14,16,'shutter_oxide'),B(0,8,0,16,12,1,'shutter_oxide'),B(0,11,15,16,12,16,'smoked_planks')],[M+'red_wool',M+'brown_wool',M+'stick'],count=2,wood=True,rotate=True)
    add('keldran_banner','Banner of the Living Forge',[B(0,14,14,16,16,16,'dark_iron'),B(1,0,14,15,14,15,'sign_living_forge')],[M+'white_wool',M+'red_dye',M+'iron_nugget'],count=2,wood=True,rotate=True)
    for k,(n,_,_,item) in signs.items():
        add('sign_'+k,'Sign of the '+n,[B(0,14,7,16,16,9,'dark_iron'),B(3,12,7,4,14,9,'dark_iron'),B(12,12,7,13,14,9,'dark_iron'),B(2,0,7,14,12,9,'sign_'+k)],[M+'spruce_slab',M+item,M+'charcoal'],count=2,wood=True,rotate=True)
