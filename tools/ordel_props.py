"""Ordel's own building blocks: russet river brick, slate, painted timber and the tools of a river town.
Called from generate_architecture.py, like veyr_props.py. All of it is decoration: sacks, racks and scales hold nothing.
"""
import random
from PIL import Image, ImageDraw

MORTAR=(205,193,170)
FRAMES={'oak':((92,62,40),(122,86,55),(60,39,26)),'moss':((74,98,64),(102,128,84),(47,66,43)),'river':((62,92,122),(92,124,152),(38,60,84))}

def add_props(add, B, noise, M, E, TEX, textures):
    def keep(name,im):textures[name]=im;im.save(TEX/(name+'.png'));return im
    def shade(c,n):return tuple(max(0,min(255,v+n)) for v in c)
    def brick(name,tones,mortar=MORTAR,seed=1,moss=0,soot=0):
        """Courses of four rows, half a brick apart, each brick its own tone."""
        r=random.Random(seed);im=noise(name,mortar,5);d=ImageDraw.Draw(im)
        for row in range(8):
            y=row*4;off=0 if row%2 else 5
            for k in range(-1,4):
                x=k*11+off-(row%4==2)*2;w=10
                if row%3==1 and k==1:w=4
                c=shade(r.choice(tones),r.randint(-7,7))
                d.rectangle((x,y,x+w-1,y+2),fill=c);d.line((x,y,x+w-1,y),fill=shade(c,16));d.line((x,y+2,x+w-1,y+2),fill=shade(c,-18))
                if w==4:d.rectangle((x+5,y,x+9,y+2),fill=shade(c,-10))
                if r.random()<.4:d.point((x+r.randrange(1,8),y+1),fill=shade(c,24))
        for _ in range(moss):
            x,y=r.randrange(32),r.randrange(32);c=r.choice([(84,104,58),(104,124,70),(66,84,50)])
            d.line((x,y,x+r.randrange(1,5),y),fill=c);d.point((x+1,(y+1)%32),fill=shade(c,-12))
        for _ in range(soot):
            x,y=r.randrange(32),r.randrange(32);d.line((x,y,x+r.randrange(2,6),y),fill=r.choice([(44,38,36),(58,48,44),(34,30,30)]))
        return keep(name,im)
    russet=[(158,78,56),(146,68,50),(170,92,66),(134,60,46),(178,104,74)]
    brick('river_brick',russet,seed=11)
    brick('river_brick_old',[(142,74,56),(124,66,52),(150,88,68),(112,64,52),(134,92,74)],(172,164,142),seed=12,moss=46)
    brick('river_brick_scorched',[(96,56,46),(78,50,44),(116,66,50),(62,46,42)],(112,102,92),seed=13,soot=70)
    # A white band with brick teeth, for the line between two floors.
    im=brick('river_brick_band',russet,seed=14);d=ImageDraw.Draw(im)
    d.rectangle((0,8,31,16),fill=(222,214,194));d.line((0,8,31,8),fill=(240,234,218));d.line((0,17,31,17),fill=(118,98,82));d.line((0,16,31,16),fill=(188,176,152))
    for x in range(0,32,8):d.rectangle((x,18,x+3,22),fill=(214,204,182));d.line((x,22,x+3,22),fill=(150,134,112))
    keep('river_brick_band',im)
    # Slate, laid in rows of uneven tiles from blue grey to violet and green.
    def slate(name,tones,seed,moss=0):
        r=random.Random(seed);im=noise(name,(50,56,66),4);d=ImageDraw.Draw(im)
        for y in range(0,32,8):
            x=-r.randrange(5)
            while x<32:
                w=r.choice([5,6,7]);c=shade(r.choice(tones),r.randint(-6,6))
                d.rectangle((x,y,x+w-1,y+6),fill=c);d.line((x,y,x+w-1,y),fill=shade(c,-20));d.line((x,y+1,x,y+6),fill=shade(c,13))
                d.line((x+w-1,y+1,x+w-1,y+6),fill=shade(c,-24));d.line((x,y+6,x+w-2,y+6),fill=shade(c,18));d.line((x,y+7,x+w-1,y+7),fill=(34,38,46))
                if r.random()<.5:d.line((x+2,y+3,x+3,y+4),fill=shade(c,-11))
                x+=w
        for _ in range(moss):
            x,y=r.randrange(32),r.randrange(4)*8+r.randrange(4,8);c=r.choice([(92,110,64),(112,130,78),(74,92,56)])
            d.line((x,y,x+r.randrange(1,4),y),fill=c);d.point((x,y-1),fill=shade(c,10))
        return keep(name,im)
    slates=[(84,94,110),(74,84,100),(98,106,120),(88,86,104),(78,94,100)]
    slate('river_slate',slates,21);slate('river_slate_mossy',slates,22,moss=42)
    # Lime plaster between painted timbers. The frame closes at the block's edge, so panels join into one wall.
    def panel(kind,braced):
        base,hi,lo=FRAMES[kind];im=noise('panel_'+kind,(222,213,192),4);d=ImageDraw.Draw(im)
        for x,y in [(9,8),(20,13),(12,22),(23,25)]:d.line((x,y,x+2,y),fill=(206,196,172))
        def beam(p,w):
            d.line(p,fill=lo,width=w+2);d.line(p,fill=base,width=w)
        if braced==1:beam((3,28,28,3),4)
        if braced==2:beam((3,28,28,3),4);beam((3,3,28,28),4)
        for a,b in [((0,0,31,3),'h'),((0,28,31,31),'h'),((0,0,3,31),'v'),((28,0,31,31),'v')]:d.rectangle(a,fill=base)
        d.rectangle((4,4,27,27),outline=None);d.line((4,4,27,4),fill=(178,168,146));d.line((4,4,4,27),fill=(192,182,160))
        for y in (1,29):d.line((0,y,31,y),fill=hi)
        for x in (1,29):d.line((x,0,x,31),fill=hi)
        for x in (3,28):d.line((x,4,x,27),fill=lo)
        for y in (3,28):d.line((4,y,27,y),fill=lo)
        for x,y in [(1,1),(30,1),(1,30),(30,30)]:d.point((x,y),fill=lo)
        return keep('panel_'+kind+('_brace' if braced==1 else '_cross' if braced==2 else ''),im)
    for k in FRAMES:
        for b in (0,1,2):panel(k,b)
    im=noise('charred',(48,41,38),6);d=ImageDraw.Draw(im)
    for x in (0,7,15,24):d.line((x,0,x,31),fill=(26,23,23));d.line((x+1,0,x+1,31),fill=(74,64,58))
    for y,x in [(5,0),(12,8),(20,2),(27,16),(8,25),(17,24)]:d.line((x,y,x+6,y),fill=(24,21,21))
    for x,y in [(4,9),(19,22),(28,13)]:d.point((x,y),fill=(150,72,38))
    keep('charred',im)
    def painted(name,c):
        im=noise(name,c,4);d=ImageDraw.Draw(im)
        for y in range(2,32,5):d.line((2,y,29,y),fill=shade(c,-26));d.line((2,y+1,29,y+1),fill=shade(c,18))
        d.rectangle((0,0,31,31),outline=shade(c,-34),width=2)
        d.point((9,9),fill=(150,120,86));d.point((21,24),fill=(150,120,86));return keep(name,im)
    painted('shutter_moss',(84,112,72));painted('shutter_river',(66,98,132));painted('shutter_russet',(150,72,52))
    im=noise('sacking',(186,158,112),5);d=ImageDraw.Draw(im)
    for i in range(0,32,3):d.line((i,0,i,31),fill=(168,140,96));d.line((0,i,31,i),fill=(198,172,126))
    d.rectangle((9,10,22,21),outline=(64,96,126),width=1);d.line([(11,17),(14,14),(17,17),(20,14)],fill=(64,96,126),width=2)
    keep('sacking',im)
    r=random.Random(31);im=noise('blooms',(76,104,58),8);d=ImageDraw.Draw(im)
    for _ in range(26):
        x,y=r.randrange(31),r.randrange(31);c=r.choice([(214,92,84),(236,196,98),(228,222,206),(150,118,186),(206,120,150)])
        d.rectangle((x,y,x+1,y+1),fill=c)
    keep('blooms',im)
    im=noise('millstone',(150,146,136),7);d=ImageDraw.Draw(im)
    for a in range(0,32,5):d.line((16,16,a,0),fill=(112,108,100));d.line((16,16,a,31),fill=(112,108,100));d.line((16,16,0,a),fill=(112,108,100));d.line((16,16,31,a),fill=(112,108,100))
    d.ellipse((12,12,19,19),fill=(70,52,38),outline=(94,96,98),width=1);keep('millstone',im)
    im=noise('oilcloth',(70,92,108),4);d=ImageDraw.Draw(im)
    for x in (5,13,22,29):d.line((x,0,x+2,31),fill=(56,76,92));d.line((x+1,0,x+3,31),fill=(92,114,130))
    d.rectangle((19,18,26,24),fill=(98,112,90),outline=(48,62,70));keep('oilcloth',im)
    # The signs. Two green banks, a white bridge, one blue wave; and the five associations.
    def cloth(name,bg,draw,edge=(214,204,182)):
        im=noise(name,bg,3);d=ImageDraw.Draw(im)
        for x in (7,15,24):d.line((x,0,x,31),fill=shade(bg,-14));d.line((x+1,0,x+1,31),fill=shade(bg,10))
        draw(d);d.rectangle((0,0,31,31),outline=edge,width=1);return keep(name,im)
    white=(236,230,214);green=(98,132,78);blue=(66,110,152)
    def two_banks(d):
        d.polygon([(1,31),(1,17),(8,18),(13,31)],fill=green);d.polygon([(30,31),(30,17),(23,18),(18,31)],fill=green)
        d.line([(1,17),(8,18)],fill=(132,164,100),width=1);d.line([(30,17),(23,18)],fill=(132,164,100),width=1)
        d.rectangle((3,12,28,15),fill=white);d.arc((7,14,24,28),180,360,fill=white,width=3)
        for x in (4,10,16,21,27):d.line((x,9,x,12),fill=white)
        d.line([(9,25),(12,22),(16,25),(19,22),(22,25)],fill=(128,172,204),width=2)
    def sheaf(d):
        for x in (8,12,16,20,24):d.line((16,20,x,6),fill=(226,192,104),width=2);d.ellipse((x-2,4,x+2,10),fill=(238,208,124))
        d.line((16,20,10,28),fill=(206,170,88),width=2);d.line((16,20,16,28),fill=(206,170,88),width=2);d.line((16,20,22,28),fill=(206,170,88),width=2);d.rectangle((11,18,21,21),fill=(92,130,72))
    def wheel(d):
        d.ellipse((6,3,26,23),outline=(198,150,94),width=3)
        for p in [(16,3,16,23),(6,13,26,13),(9,6,23,20),(23,6,9,20)]:d.line(p,fill=(176,128,78),width=1)
        d.ellipse((14,11,18,15),fill=(222,184,120));d.line([(3,28),(8,24),(13,28),(18,24),(23,28),(28,24)],fill=(120,170,206),width=2)
    def hand(d):
        d.rectangle((10,14,21,25),fill=white)
        for x in (10,13,16,19):d.rectangle((x,7+(x in (10,19))*2,x+1,14),fill=white)
        d.line((21,18,25,13),fill=white,width=2);d.polygon([(12,22),(16,15),(20,22),(16,24)],fill=(92,146,76));d.line((16,16,16,24),fill=(58,102,52))
    def oars(d):
        for a,b in [((6,27),(24,7)),((26,27),(8,7))]:
            d.line((*a,*b),fill=(214,170,110),width=2);x,y=b;d.ellipse((x-3,y-4,x+3,y+4),fill=(196,146,88),outline=(120,82,48))
        d.rectangle((14,15,18,19),fill=(224,214,188))
    def pin(d):
        d.arc((6,7,26,31),180,360,fill=(192,98,70),width=5);d.rectangle((6,18,10,27),fill=(192,98,70));d.rectangle((22,18,26,27),fill=(192,98,70))
        for p in [(10,9,13,12),(19,12,22,9),(6,22,10,22),(22,22,26,22)]:d.line(p,fill=(226,214,190))
        d.rectangle((14,5,17,15),fill=(224,150,92));d.rectangle((13,4,18,6),fill=(244,184,120))
    cloth('two_banks',(58,86,112),two_banks)
    signs={'seed':('Field & Seed Cooperative',(70,92,58),sheaf,'wheat'),'water':('Waterwright Fellowship',(50,78,104),wheel,'blue_dye'),'quiet':('Quietbank College',(74,112,96),hand,'fern'),
        'oars':('Carriers’ Exchange',(92,62,44),oars,'oak_boat'),'repair':('Repair Mutual',(84,76,72),pin,'copper_nugget')}
    for k,(n,bg,fn,_) in signs.items():cloth('sign_'+k,bg,fn,(150,112,70))

    def rim(x,y,z,X,Y,Z,t):return [B(x,y,z,X,Y,z+1,t),B(x,y,Z-1,X,Y,Z,t),B(x,y,z+1,x+1,Y,Z-1,t),B(X-1,y,z+1,X,Y,Z-1,t)]
    def cube(id,label,t,recipe,count=4,wood=False):add(id,label,[B(0,0,0,16,16,16,t)],recipe,count=count,wood=wood)
    cube('river_brick','River Brick','river_brick',[M+'bricks',M+'calcite'],2)
    cube('old_river_brick','Old River Brick','river_brick_old',[E+'river_brick',M+'moss_block'],1)
    cube('scorched_river_brick','Scorched River Brick','river_brick_scorched',[E+'river_brick',M+'charcoal'],1)
    cube('river_brick_band','River Brick Band','river_brick_band',[E+'river_brick',E+'river_brick',M+'calcite'],2)
    add('river_brick_steps','River Brick Steps',[B(0,0,0,16,8,16,'river_brick'),B(0,8,0,16,16,8,'river_brick')],[E+'river_brick']*3,count=4,rotate=True)
    add('river_brick_parapet','River Brick Parapet',[B(0,0,4,16,10,12,'river_brick'),B(0,10,3,16,13,13,'limestone')],[E+'river_brick',M+'calcite',M+'calcite'],count=3,rotate=True)
    cube('river_slate','River Slate','river_slate',[M+'cobbled_deepslate',M+'clay_ball'],2)
    cube('mossy_river_slate','Mossy River Slate','river_slate_mossy',[E+'river_slate',M+'moss_block'],1)
    for a,b,t in [('river_slate','River Slate','river_slate'),('mossy_river_slate','Mossy River Slate','river_slate_mossy')]:
        add(a+'_slope',b+' Slope',[B(0,0,0,16,8,16,t),B(0,8,0,16,16,8,t)],[E+a]*3,count=4,rotate=True)
    add('river_slate_ridge','River Slate Ridge',[B(0,0,0,16,8,16,'river_slate'),B(4,8,0,12,12,16,'river_slate'),B(6,12,0,10,14,16,'clay')],[E+'river_slate']*2,count=3,rotate=True)
    dye={'oak':M+'dark_oak_planks','moss':M+'green_dye','river':M+'blue_dye'}
    for k,n in [('oak','Oak'),('moss','Moss Green'),('river','River Blue')]:
        cube(k+'_framed_plaster',n+' Framed Plaster','panel_'+k,[M+'calcite',M+'oak_planks',dye[k]],3,True)
        cube(k+'_braced_plaster',n+' Braced Plaster','panel_'+k+'_brace',[E+k+'_framed_plaster',M+'stick'],1,True)
        cube(k+'_crossed_plaster',n+' Crossed Plaster','panel_'+k+'_cross',[E+k+'_framed_plaster',M+'stick',M+'stick'],1,True)
    cube('charred_beam','Charred Beam','charred',[M+'charcoal',M+'oak_log'],2,True)
    # Stands in front of a window: open shutters left and right, and with a box of flowers on the sill.
    for k,n,wool in [('moss','Moss Green','green'),('river','River Blue','blue'),('russet','Russet','red')]:
        pair=[B(0,1,13,4,16,16,'shutter_'+k),B(12,1,13,16,16,16,'shutter_'+k)]
        add(k+'_shutters',n+' Shutters',pair,[M+'oak_trapdoor',M+wool+'_dye'],count=2,wood=True,rotate=True)
        add(k+'_window_box',n+' Shutters and Window Box',pair+[B(1,0,9,15,4,16,'cedar'),B(2,4,10,14,7,15,'blooms'),B(4,7,11,7,9,14,'blooms'),B(9,7,12,13,10,15,'blooms')],[E+k+'_shutters',M+'dirt',M+'poppy'],wood=True,rotate=True)
    add('oak_gable_beam','Carved Gable Beam',[B(0,10,2,16,16,14,'cedar'),B(6,4,4,10,10,14,'cedar'),B(5,2,5,11,4,11,'cedar')],[M+'dark_oak_log',M+'stick'],count=3,wood=True,rotate=True)
    add('ferry_lantern','Ferry Lantern Post',[B(6,0,6,10,2,10,'river_brick'),B(7,2,7,9,16,9,'cedar')],[M+'oak_fence',M+'brick'],count=2,wood=True)
    add('ferry_lantern_top','Ferry Lantern',[B(7,0,7,9,3,9,'cedar'),B(4,3,4,12,4,12,'cedar'),B(5,4,5,11,10,11,'embers'),B(4,4,4,5,10,5,'civic_iron'),B(11,4,4,12,10,5,'civic_iron'),B(4,4,11,5,10,12,'civic_iron'),B(11,4,11,12,10,12,'civic_iron'),B(3,10,3,13,12,13,'river_slate'),B(5,12,5,11,14,11,'river_slate')],[M+'lantern',M+'cobbled_deepslate',M+'stick'],wood=True,light=15)
    add('hanging_ferry_lantern','Hanging Ferry Lantern',[B(7,12,7,9,16,9,'civic_iron'),B(4,10,4,12,12,12,'river_slate'),B(5,3,5,11,10,11,'embers'),B(4,3,4,5,10,5,'civic_iron'),B(11,3,4,12,10,5,'civic_iron'),B(4,3,11,5,10,12,'civic_iron'),B(11,3,11,12,10,12,'civic_iron'),B(4,2,4,12,3,12,'cedar')],[M+'lantern',M+'cobbled_deepslate',M+'iron_nugget'],wood=True,light=15)
    add('grain_sacks','Stacked Grain Sacks',[B(0,0,1,8,7,15,'sacking'),B(8,0,0,16,6,14,'sacking'),B(3,6,3,13,12,13,'sacking'),B(6,12,6,10,14,10,'civic_rope')],[M+'wheat',M+'brown_wool',M+'string'],count=2,wood=True,rotate=True)
    add('open_grain_sack','Open Grain Sack',[B(3,0,3,13,9,13,'sacking'),B(4,9,4,12,10,12,'loaves')]+rim(2,8,2,14,11,14,'sacking'),[M+'wheat',M+'brown_wool'],count=2,wood=True)
    add('millstone','Millstone',[B(0,0,0,16,5,16,'millstone'),B(1,5,1,15,6,15,'loaves'),B(1,6,1,15,11,15,'millstone'),B(6,11,6,10,16,10,'cedar')],[M+'smooth_stone',M+'smooth_stone',M+'stick'])
    add('freight_scale','Freight Scale',[B(0,0,0,16,3,16,'cedar'),B(1,3,1,15,4,15,'civic_iron'),B(6,4,13,10,16,16,'cedar'),B(1,13,12,15,15,14,'civic_iron'),B(1,6,11,5,13,15,'bronze')],[M+'iron_ingot',M+'oak_planks',M+'copper_ingot'],wood=True,rotate=True)
    add('mooring_post','Mooring Post',[B(5,0,5,11,13,11,'cedar'),B(4,13,4,12,15,12,'civic_iron'),B(4,6,4,12,10,12,'civic_rope')],[M+'oak_log',M+'string'],count=2,wood=True)
    add('drying_fish_rack','Fish Drying Rack',[B(0,0,7,1,16,9,'cedar'),B(15,0,7,16,16,9,'cedar'),B(1,13,7,15,14,9,'cedar')]+[B(x,4,7,x+3,13,9,'catch') for x in (2,6,10)],[M+'stick',M+'stick',M+'cod'],count=2,wood=True,rotate=True)
    add('herb_drying_rack','Herb Drying Rack',[B(0,14,6,16,16,10,'cedar')]+[B(x,5,6,x+3,14,10,'civic_herbs') for x in (1,6,11)]+[B(x+1,2,7,x+2,5,9,'civic_rope') for x in (1,6,11)],[M+'stick',M+'stick',M+'fern'],count=2,wood=True,rotate=True)
    add('oilcloth_awning','Oilcloth Awning',[B(0,12,0,16,14,16,'oilcloth'),B(0,9,0,16,12,1,'oilcloth'),B(0,11,15,16,12,16,'cedar')],[M+'cyan_wool',M+'gray_wool',M+'stick'],count=2,wood=True,rotate=True)
    add('medicine_shelf','Dispensary Shelf',[B(0,0,8,16,16,16,'cedar'),B(1,1,7,15,2,8,'cedar'),B(1,8,7,15,9,8,'cedar')]+[B(x,9,6,x+2,13+(x%3),8,t) for x,t in [(1,'civic_porcelain'),(4,'clay'),(7,'civic_porcelain'),(10,'civic_herbs'),(13,'clay')]]+[B(x,2,6,x+3,6,8,t) for x,t in [(1,'clay'),(6,'civic_porcelain'),(11,'civic_copper')]],[M+'oak_planks',M+'glass_bottle',M+'fern'],wood=True,rotate=True)
    add('ordel_banner','Banner of the Two Banks',[B(0,14,14,16,16,16,'cedar'),B(1,0,14,15,14,15,'two_banks')],[M+'white_wool',M+'blue_dye',M+'green_dye'],count=2,wood=True,rotate=True)
    for k,(n,_,_,item) in signs.items():
        add('sign_'+k,'Sign of the '+n,[B(0,14,7,16,16,9,'cedar'),B(3,12,7,4,14,9,'civic_iron'),B(12,12,7,13,14,9,'civic_iron'),B(2,0,7,14,12,9,'sign_'+k)],[M+'oak_slab',M+item],count=2,wood=True,rotate=True)
