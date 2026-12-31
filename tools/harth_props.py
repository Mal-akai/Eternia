"""Harth's own building blocks: fieldstone, weathered boards, carved ash, cream daub, wooden shingles and the gear of the road.
Called from generate_architecture.py, like thessa_props.py. All of it is decoration: shelves, racks and stacks hold nothing.
"""
import math
import random
from PIL import Image, ImageDraw

FERN=(74,112,66);RUST=(158,82,48);HONEY=(190,142,82);CREAM=(228,216,188);BRONZE=(170,124,66);UMBER=(92,64,44)

def add_props(add, B, noise, M, E, TEX, textures):
    def keep(name,im):textures[name]=im;im.save(TEX/(name+'.png'));return im
    def shade(c,n):return tuple(max(0,min(255,v+n)) for v in c)
    def mix(a,b,t):return tuple(int(x+(y-x)*t) for x,y in zip(a,b))
    # Stones as they came out of the field, no two alike.
    def field(name,seed,moss=0):
        r=random.Random(seed);im=noise(name,(96,90,80),5);d=ImageDraw.Draw(im)
        tones=[(150,144,130),(134,130,122),(162,150,130),(122,122,118),(146,132,114)]
        for y,h in ((0,9),(10,11),(22,9)):
            x=-r.randrange(7)
            while x<32:
                w=r.choice((8,10,13));c=shade(r.choice(tones),r.randint(-7,7));k=r.randrange(3)
                d.rounded_rectangle((x,y+(k==1),x+w-2,y+h-1-(k==2)),3,fill=c);d.line((x+2,y+1,x+w-4,y+1),fill=shade(c,20));d.line((x+2,y+h-2,x+w-4,y+h-2),fill=shade(c,-22))
                for _ in range(5):d.point((x+r.randrange(1,w-1),y+r.randrange(2,h-1)),fill=shade(c,r.choice((-13,13))))
                x+=w
        for _ in range(moss):
            x,y=r.randrange(32),r.randrange(32);c=r.choice([(88,112,58),(108,132,72),(70,92,50)]);d.line((x,y,x+r.randrange(1,5),y),fill=c);d.point((x+1,(y+1)%32),fill=shade(c,-14))
        return keep(name,im)
    field('gathered_stone',71);field('gathered_stone_mossy',72,60)
    def upright(name,c,seed,grey,batten=False):
        """Boards that stand on end; the weather has taken the colour out of some."""
        r=random.Random(seed);im=noise(name,c,3);d=ImageDraw.Draw(im)
        for x in range(0,32,8):
            t=mix(shade(c,r.randint(-9,9)),(150,146,136),r.random()*grey);d.rectangle((x,0,x+7,31),fill=t);d.line((x,0,x,31),fill=shade(t,-38));d.line((x+1,0,x+1,31),fill=shade(t,14))
            for _ in range(5):a=x+r.randrange(2,7);y=r.randrange(28);d.line((a,y,a,y+r.randrange(3,10)),fill=shade(t,r.choice((-13,11))))
            y=r.randrange(4,28);d.ellipse((x+3,y,x+5,y+2),fill=shade(t,-28))
            if batten:d.rectangle((x-1,0,x+1,31),fill=shade(t,18));d.line((x+2,0,x+2,31),fill=shade(t,-34))
            d.point((x+4,2),fill=(70,62,56));d.point((x+4,29),fill=(70,62,56))
        return keep(name,im)
    upright('weathered_boards',(142,128,108),73,.55);upright('honey_boards',HONEY,74,.05,True);upright('umber_boards',UMBER,75,.06)
    def shingles(name,tones,seed,gap,moss=0):
        r=random.Random(seed);im=noise(name,gap,3);d=ImageDraw.Draw(im)
        for row,y in enumerate(range(0,32,8)):
            x=-r.randrange(5)
            while x<32:
                w=r.choice((4,5,7));c=shade(r.choice(tones),r.randint(-8,8));low=r.randrange(5,8)
                d.rectangle((x,y,x+w-2,y+low),fill=c);d.line((x,y,x+w-2,y),fill=shade(c,-32));d.line((x+w//2,y+1,x+w//2,y+low-1),fill=shade(c,-14));d.line((x,y+low,x+w-2,y+low),fill=shade(c,20));x+=w
        for _ in range(moss):
            x,y=r.randrange(32),r.randrange(4)*8+r.randrange(3,8);c=r.choice([(92,116,58),(114,138,70),(74,96,50)]);d.line((x,y,x+r.randrange(1,5),y),fill=c)
        return keep(name,im)
    shingles('rust_shingles',[(150,82,54),(134,70,48),(166,96,62),(122,74,56),(144,94,72)],76,(62,38,30))
    shingles('moss_shingles',[(108,104,92),(94,94,86),(120,112,94),(100,86,72)],77,(48,46,40),70)
    # Daub: lime, clay and chopped straw between frames of pale ash.
    im=noise('cream_daub',CREAM,4);d=ImageDraw.Draw(im);r=random.Random(78)
    for _ in range(26):x,y=r.randrange(30),r.randrange(32);d.line((x,y,x+r.randrange(1,4),y+r.choice((-1,0,1))),fill=r.choice([(206,186,142),(240,230,206),(196,180,150)]))
    keep('cream_daub',im)
    def panel(name,kind):
        im=textures['cream_daub'].copy();d=ImageDraw.Draw(im);lo,hi=(128,90,50),(216,172,108)
        def beam(p):d.line(p,fill=lo,width=6);d.line(p,fill=HONEY,width=4)
        if kind==1:beam((2,29,29,2))
        if kind==2:
            for box,a,b in (((-14,2,18,34),270,360),((14,2,46,34),180,270)):d.arc(box,a,b,fill=lo,width=6);d.arc((box[0]+1,box[1]+1,box[2]-1,box[3]-1),a,b,fill=HONEY,width=4)
        for b in ((0,0,31,3),(0,28,31,31),(0,0,3,31),(28,0,31,31)):d.rectangle(b,fill=HONEY)
        for y in (1,29):d.line((0,y,31,y),fill=hi)
        for x in (1,29):d.line((x,0,x,31),fill=hi)
        for x in (3,28):d.line((x,4,x,27),fill=lo)
        for y in (3,28):d.line((4,y,27,y),fill=lo)
        for x,y in ((1,1),(30,1),(1,30),(30,30)):d.point((x,y),fill=(88,62,40))
        return keep(name,im)
    panel('ash_panel',0);panel('ash_panel_brace',1);panel('ash_panel_arch',2)
    def leaf(d,x,y,s,c,dark):
        d.polygon([(x,y-s),(x+s*.7,y-s*.1),(x+s*.5,y+s*.5),(x,y+s*.8),(x-s*.5,y+s*.5),(x-s*.7,y-s*.1)],fill=c);d.line((x,y-s*.4,x,y+s),fill=dark)
        if s<8:return
        for k in (-.3,.1,.5):d.line((x,y+s*k,x+s*.4,y+s*(k-.3)),fill=dark);d.line((x,y+s*k,x-s*.4,y+s*(k-.3)),fill=dark)
    im=noise('carved_ash',HONEY,5);d=ImageDraw.Draw(im)
    for y in (0,31):d.line((0,y,31,y),fill=(118,82,46))
    for y in (1,2,29):d.line((0,y,31,y),fill=(220,178,116))
    d.line([(0,16),(8,12),(16,16),(24,20),(31,16)],fill=(126,88,48),width=2)
    for x,y in ((5,8),(13,22),(21,10),(28,24)):leaf(d,x,y,5,(214,170,106),(126,88,48))
    keep('carved_ash',im)
    # What people walk on: a road with ruts, planks over wet ground, and the ring that is never closed.
    im=noise('road_setts',(128,112,90),6);d=ImageDraw.Draw(im);r=random.Random(79)
    for y in range(0,32,6):
        x=-r.randrange(5)
        while x<32:
            w=r.choice((5,6,8))
            if r.random()<.82:c=shade(r.choice([(148,138,120),(134,126,112),(158,144,120),(122,112,98)]),r.randint(-6,6));d.rounded_rectangle((x,y,x+w-2,y+4),1,fill=c);d.line((x+1,y,x+w-3,y),fill=shade(c,16))
            x+=w
    keep('road_setts',im)
    im=noise('boardwalk',(158,132,96),4);d=ImageDraw.Draw(im);r=random.Random(80)
    for y in range(0,32,8):
        c=mix((164,132,90),(146,140,126),r.random()*.7);d.rectangle((0,y,31,y+6),fill=c);d.line((0,y,31,y),fill=shade(c,18));d.line((0,y+7,31,y+7),fill=(58,46,34))
        for _ in range(4):a=r.randrange(24);d.line((a,y+r.randrange(2,6),a+r.randrange(4,9),y+r.randrange(2,6)),fill=shade(c,-12))
        for x in (3,28):d.point((x,y+3),fill=(70,60,52))
    keep('boardwalk',im)
    im=noise('ring_stone',(142,136,122),4);d=ImageDraw.Draw(im);d.rectangle((0,0,31,31),outline=(104,98,86));d.arc((4,4,27,27),300,240,fill=BRONZE,width=3);leaf(d,16,16,7,FERN,(48,76,44));keep('ring_stone',im)
    im=noise('ring_bronze',BRONZE,6);d=ImageDraw.Draw(im)
    for y,c in [(1,(212,168,102)),(12,(128,90,48)),(16,(198,152,88)),(30,(112,80,44))]:d.line((0,y,31,y),fill=c)
    for x,y in ((6,7),(22,4),(25,21),(10,25)):d.rectangle((x,y,x+2,y+1),fill=(98,136,110))
    keep('ring_bronze',im)
    def shutter(name,c):
        im=noise(name,c,4);d=ImageDraw.Draw(im);d.rectangle((0,0,31,31),outline=shade(c,-34),width=2);d.line((3,3,28,3),fill=shade(c,24))
        for y in (10,22):leaf(d,16,y,6,shade(c,52),shade(c,-20))
        return keep(name,im)
    shutter('leaf_shutter_fern',(82,118,72));shutter('leaf_shutter_rust',(164,88,54))
    def plain(name,c,lines):
        im=noise(name,c,5);d=ImageDraw.Draw(im)
        for p,t in lines:d.line(p,fill=shade(c,t))
        return keep(name,im)
    plain('leather',(126,78,46),[((0,3,31,3),-26),((0,4,31,4),16),((0,28,31,28),-26)]+[((x,3,x+1,3),60) for x in range(0,32,4)])
    plain('bark',(96,76,56),[((x,0,x+(x%3)-1,31),-26 if x%2 else 16) for x in range(1,32,3)])
    plain('straw_skep',(204,168,96),[((0,y,31,y),-34) for y in range(3,32,4)]+[((0,y+1,31,y+1),16) for y in range(3,31,4)])
    plain('wool_fern',(94,126,82),[((0,y,31,y),34 if y%12==4 else -12) for y in range(0,32,4)]);plain('wool_rust',(172,96,62),[((x,0,x,31),40 if x%12==4 else -12) for x in range(0,32,4)])
    plain('soil',(84,62,44),[((x,y,x+2,y),24 if x%2 else -18) for x,y in ((3,4),(12,9),(22,5),(7,18),(17,22),(26,15),(4,28),(20,29))])
    im=noise('log_ends',(82,62,46),4);d=ImageDraw.Draw(im)
    for x,y in ((0,0),(11,0),(22,0),(-5,11),(6,11),(17,11),(28,11),(0,22),(11,22),(22,22)):
        d.ellipse((x,y,x+9,y+9),fill=(204,164,108),outline=(96,72,50));d.ellipse((x+2,y+2,x+7,y+7),outline=(172,130,80));d.point((x+4,y+4),fill=(136,98,58))
    keep('log_ends',im)
    im=noise('wheel_face',(74,58,44),3);d=ImageDraw.Draw(im);d.ellipse((1,1,30,30),fill=(66,54,44),outline=(120,118,114),width=2);d.ellipse((4,4,27,27),outline=HONEY,width=3)
    for a in range(0,360,45):d.line((16,16,16+11*math.cos(math.radians(a)),16+11*math.sin(math.radians(a))),fill=(176,130,76),width=2)
    d.ellipse((12,12,19,19),fill=(140,98,56),outline=(214,170,104));keep('wheel_face',im)
    def board(name,bg,draw,edge):
        im=noise(name,bg,3);d=ImageDraw.Draw(im);draw(d);d.rectangle((0,0,31,31),outline=edge,width=1);return keep(name,im)
    def slips(d):
        r=random.Random(81)
        for y in range(3,28,9):
            for x in range(3,27,9):
                c=r.choice([(236,228,206),(222,212,184),(206,218,190),(236,206,176)]);k=r.randrange(2);d.rectangle((x,y+k,x+6,y+6+k),fill=c)
                for i in (2,4):d.line((x+1,y+k+i,x+4,y+k+i),fill=(112,98,80))
                d.point((x+3,y+k),fill=(176,58,42))
    board('sign_dispatch',(130,92,56),slips,(84,58,38))
    white=(238,230,208);bronze=(214,168,98)
    def ring(d):
        d.arc((3,3,28,28),300,240,fill=bronze,width=3);leaf(d,16,13,8,(128,172,96),(70,104,56))
        for x in (6,16,26):d.line((16,19,x,29),fill=white,width=2)
    def carriers(d):
        d.arc((3,3,28,28),0,360,fill=bronze,width=3);d.rectangle((9,12,22,18),fill=(178,132,78));d.line((8,11,23,11),fill=white,width=2)
        for x in (10,18):d.ellipse((x,17,x+5,22),outline=white,width=2)
    def wheels(d):
        for x,y,s in ((3,3,10),(17,6,12),(7,17,11)):
            d.ellipse((x,y,x+s,y+s),outline=white,width=2);d.line((x+s//2,y,x+s//2,y+s),fill=white);d.line((x,y+s//2,x+s,y+s//2),fill=white)
    def mark(d):leaf(d,16,15,12,(150,196,110),(62,94,48));d.line((16,26,16,30),fill=(150,196,110),width=2)
    def bed(d):
        d.polygon([(3,14),(16,3),(29,14)],fill=(178,92,56),outline=white);d.rectangle((6,20,26,24),fill=white);d.line((6,16,6,28),fill=white,width=2);d.line((26,20,26,28),fill=white,width=2);d.rectangle((8,18,13,20),fill=(206,214,190))
    def hands(d):
        d.rectangle((8,13,23,28),fill=white);d.line((16,13,16,28),fill=(150,136,112))
        for y in (17,20,23):d.line((10,y,14,y),fill=(120,106,86));d.line((18,y,21,y),fill=(120,106,86))
        for x in (6,21):d.rounded_rectangle((x,19,x+4,27),2,fill=(206,158,112))
        d.arc((9,2,22,13),180,360,fill=bronze,width=2)
    def horn(d):
        d.arc((3,5,24,26),20,200,fill=bronze,width=4);d.polygon([(20,5),(30,2),(28,15),(22,12)],fill=(226,186,116));d.line((5,24,13,30),fill=(174,70,48),width=2)
    board('sign_harth',(62,94,58),ring,(200,160,96))
    signs={'carriers':('Independent Carriers’ Ring',(112,70,44),carriers,'lead'),'wheels':('Small Wheels Union',(68,102,66),wheels,'stick'),'green_mark':('Green Mark',(222,210,178),mark,'fern'),
        'wayhouse':('Wayhouse Circle',(84,66,86),bed,'white_wool'),'free_hands':('Free Hands Bureau',(148,78,48),hands,'feather'),'courier':('Courier Office',(58,86,92),horn,'goat_horn')}
    for k,(n,bg,fn,_) in signs.items():board('sign_'+k,bg,fn,(124,90,56))

    def cube(id,label,t,recipe,count=4,wood=False):add(id,label,[B(0,0,0,16,16,16,t)],recipe,count=count,wood=wood)
    def slope(id,label,t,of,wood=False):add(id,label,[B(0,0,0,16,8,16,t),B(0,8,0,16,16,8,t)],[E+of]*3,count=4,wood=wood,rotate=True)
    def ridge(id,label,t,of):add(id,label,[B(0,0,0,16,8,16,t),B(4,8,0,12,12,16,t),B(6,12,0,10,14,16,'carved_ash')],[E+of]*2,count=3,wood=True,rotate=True)
    cube('gathered_stone','Gathered Stone','gathered_stone',[M+'cobblestone',M+'cobblestone',M+'gravel'])
    cube('mossy_gathered_stone','Mossy Gathered Stone','gathered_stone_mossy',[E+'gathered_stone',M+'moss_block'],1)
    slope('gathered_stone_steps','Gathered Stone Steps','gathered_stone','gathered_stone')
    cube('weathered_boards','Weathered Boards','weathered_boards',[M+'birch_planks',M+'birch_planks',M+'gray_dye'],2,True)
    cube('honey_boards','Honey Boards','honey_boards',[M+'birch_planks',M+'birch_planks',M+'honeycomb'],2,True)
    cube('umber_boards','Umber Boards','umber_boards',[M+'birch_planks',M+'birch_planks',M+'brown_dye'],2,True)
    cube('carved_ash','Carved Ash','carved_ash',[M+'birch_log',M+'oak_leaves'],2,True)
    cube('cream_daub','Cream Daub','cream_daub',[M+'clay_ball',M+'wheat',M+'bone_meal'],2)
    cube('ash_framed_daub','Ash-Framed Daub','ash_panel',[E+'cream_daub',M+'birch_planks'],2,True)
    cube('ash_braced_daub','Braced Ash-Framed Daub','ash_panel_brace',[E+'cream_daub',M+'birch_planks',M+'stick'],2,True)
    cube('ash_arched_daub','Arched Ash-Framed Daub','ash_panel_arch',[E+'cream_daub',M+'birch_planks',M+'birch_slab'],2,True)
    cube('rust_shingles','Rust Wooden Shingles','rust_shingles',[M+'spruce_planks',M+'orange_dye'],2,True);slope('rust_shingle_slope','Rust Shingle Slope','rust_shingles','rust_shingles',True);ridge('rust_shingle_ridge','Rust Shingle Ridge','rust_shingles','rust_shingles')
    cube('moss_shingles','Mossy Wooden Shingles','moss_shingles',[M+'spruce_planks',M+'moss_block'],2,True);slope('moss_shingle_slope','Mossy Shingle Slope','moss_shingles','moss_shingles',True);ridge('moss_shingle_ridge','Mossy Shingle Ridge','moss_shingles','moss_shingles')
    cube('road_setts','Road Setts','road_setts',[M+'cobblestone',M+'dirt',M+'gravel'])
    cube('boardwalk','Boardwalk','boardwalk',[M+'oak_planks',M+'oak_planks',M+'gravel'],3,True)
    cube('ring_stone','Stone of the Open Ring','ring_stone',[E+'gathered_stone',M+'copper_ingot',M+'green_dye'],1)
    for k,n in (('fern','Fern'),('rust','Rust')):add(k+'_leaf_shutters',n+' Carved Shutters',[B(0,0,13,4,16,16,'leaf_shutter_'+k),B(12,0,13,16,16,16,'leaf_shutter_'+k)],[M+'birch_trapdoor',M+{'fern':'green','rust':'orange'}[k]+'_dye'],count=2,wood=True,rotate=True)
    add('leaf_gable','Carved Leaf Gable',[B(7,0,12,9,16,15,'carved_ash'),B(4,6,13,12,12,15,'carved_ash'),B(2,8,14,14,10,15,'carved_ash'),B(6,2,13,10,5,15,'leaf_shutter_fern')],[E+'carved_ash',M+'stick'],count=2,wood=True,rotate=True)
    add('palisade','Low Palisade',[B(x,0,6,x+4,h,10,'bark') for x,h in ((0,14),(4,16),(8,13),(12,15))]+[B(0,8,5,16,10,6,'rope_wound')],[M+'birch_log',M+'birch_log',M+'string'],count=4,wood=True,rotate=True)
    add('wattle_fence','Wattle Fence',[B(x,0,7,x+2,13,9,'bark') for x in (1,7,13)]+[B(0,y,6+k%2*2,16,y+2,8+k%2*2,'bark' if k%2 else 'straw_skep') for k,y in enumerate((2,5,8))],[M+'stick',M+'stick',M+'stick',M+'wheat'],count=4,wood=True,rotate=True)
    # Yards and workshops.
    add('cart_wheel','Cart Wheel',[B(1,1,12,15,15,14,'wheel_face'),B(4,0,12,12,16,14,'wheel_face'),B(6,6,10,10,10,15,'civic_iron')],[M+'stick',M+'stick',M+'oak_slab',M+'iron_nugget'],count=2,wood=True,rotate=True)
    add('wheel_stack','Stack of Wheels',[B(1+k%2,k*3,1+(k+1)%2,14+k%2,k*3+2,14+(k+1)%2,'wheel_face') for k in range(4)]+[B(6,0,6,10,13,10,'bark')],[E+'cart_wheel',E+'cart_wheel'],wood=True)
    add('wheel_bench',"Wheelwright's Bench",[B(0,9,2,16,11,14,'honey_boards'),B(1,0,3,3,9,13,'bark'),B(13,0,3,15,9,13,'bark'),B(4,11,4,12,12,12,'wheel_face'),B(7,12,7,9,15,9,'civic_iron'),B(13,11,4,15,13,10,'civic_iron')],[E+'cart_wheel',M+'oak_planks'],wood=True,rotate=True)
    add('harness_rack','Harness Rack',[B(0,13,13,16,15,16,'carved_ash')]+[B(x,3,13,x+3,13,14,'leather') for x in (1,6,12)]+[B(5,4,12,10,6,13,'civic_iron'),B(1,1,12,4,4,14,'leather')],[M+'leather',M+'stick',M+'iron_nugget'],count=2,wood=True,rotate=True)
    add('saddle_stand','Saddle on a Stand',[B(2,0,2,4,8,14,'bark'),B(12,0,2,14,8,14,'bark'),B(2,7,3,14,9,13,'bark'),B(1,9,3,15,11,13,'leather'),B(1,4,5,2,9,11,'leather'),B(14,4,5,15,9,11,'leather'),B(5,11,11,11,14,13,'leather'),B(6,11,3,10,13,5,'leather')],[M+'leather',M+'leather',M+'birch_planks'],wood=True,rotate=True)
    add('timber_stack','Stack of Timber',[B(0,0,0,16,14,16,'log_ends'),B(1,14,0,15,16,16,'bark')],[M+'birch_log',M+'oak_log',M+'spruce_log'],count=3,wood=True,rotate=True)
    add('sawn_boards','Boards Laid Out to Dry',[p for k in range(4) for p in (B(0,k*4+1,1,16,k*4+3,15,'honey_boards'),B(2,k*4,2,4,k*4+1,14,'bark'),B(12,k*4,2,14,k*4+1,14,'bark'))],[M+'birch_planks',M+'birch_planks',M+'stick'],count=3,wood=True,rotate=True)
    add('counted_stump','Counted Stump',[B(2,0,2,14,8,14,'bark'),B(3,8,3,13,9,13,'log_ends'),B(0,0,5,2,3,9,'bark'),B(13,0,8,16,3,12,'bark'),B(6,9,6,7,13,7,'cedar'),B(4,11,5,10,14,6,'cream_daub')],[M+'birch_log',M+'paper'],wood=True,rotate=True)
    add('seedling_tray','Tray of Seedlings',[B(0,0,1,16,4,15,'cedar'),B(1,4,2,15,5,14,'soil')]+[p for x in (3,8,12) for z in (4,10) for p in (B(x,5,z,x+1,9,z+1,'bark'),B(x-1,8,z-1,x+2,12+(x+z)%3,z+2,'leaf_shutter_fern'))],[M+'oak_sapling',M+'dirt',M+'stick'],count=2,wood=True,rotate=True)
    add('leaf_marker','Marker with a Name',[B(7,0,7,9,9,9,'bark'),B(3,8,6,13,14,7,'honey_boards'),B(5,10,5,11,12,6,'leaf_shutter_fern')],[M+'stick',M+'birch_slab',M+'oak_leaves'],count=2,wood=True,rotate=True)
    add('bee_skep','Bee Skep',[B(1,0,1,15,2,15,'cedar'),B(2,2,2,14,7,14,'straw_skep'),B(3,7,3,13,11,13,'straw_skep'),B(5,11,5,11,14,11,'straw_skep'),B(6,2,1,10,4,2,'bark')],[M+'wheat',M+'wheat',M+'honeycomb'],wood=True,rotate=True)
    add('candle_rack','Rack of Wax Candles',[B(0,13,6,16,15,10,'cedar'),B(0,0,6,2,13,10,'cedar'),B(14,0,6,16,13,10,'cedar')]+[B(x,4+x%3,7,x+2,13,9,'straw_skep' if x%2 else 'cream_daub') for x in (3,6,9,12)],[M+'honeycomb',M+'string',M+'stick'],count=2,wood=True,rotate=True)
    add('preserve_shelf','Shelf of Preserves',[B(0,0,8,16,16,16,'honey_boards'),B(0,1,6,16,2,8,'cedar'),B(0,8,6,16,9,8,'cedar')]+[p for y in (2,9) for k,x in enumerate((1,5,9,12)) for p in (B(x,y,5,x+3,y+4,8,('glass_amber','leaf_shutter_rust','leaf_shutter_fern','glass_amber')[(k+y)%4]),B(x,y+4,5,x+3,y+5,8,'cream_daub'))],[M+'apple',M+'glass_bottle',M+'sugar'],count=2,wood=True,rotate=True)
    add('mushroom_crate','Crate of Mushrooms',[B(0,0,2,16,7,14,'crate_boards')]+[p for x,z,t in ((1,3,'leaf_shutter_rust'),(6,8,'cream_daub'),(10,4,'leaf_shutter_rust'),(11,9,'cream_daub'),(2,9,'cream_daub'),(6,3,'cream_daub')) for p in (B(x+1,7,z+1,x+3,9,z+3,'cream_daub'),B(x,9,z,x+4,11,z+4,t))],[M+'brown_mushroom',M+'red_mushroom',M+'stick'],count=2,wood=True)
    # Records, letters and beds.
    add('dispatch_board','Dispatch Board',[B(0,0,13,16,16,16,'cedar'),B(1,1,12,15,15,13,'sign_dispatch'),B(0,15,11,16,16,13,'carved_ash')],[M+'birch_planks',M+'paper',M+'paper'],count=2,wood=True,rotate=True)
    add('letter_rack','Rack of Letters',[B(0,0,8,16,16,16,'umber_boards')]+[B(0,y,6,16,y+1,8,'honey_boards') for y in (0,5,10,15)]+[B(x,y,5,x+3,y+3,8,t) for x,y,t in ((1,1,'cream_daub'),(6,1,'sailcloth'),(11,1,'cream_daub'),(3,6,'sailcloth'),(8,6,'leaf_shutter_rust'),(12,6,'cream_daub'),(1,11,'cream_daub'),(6,11,'leaf_shutter_fern'),(10,11,'sailcloth'))],[M+'birch_planks',M+'paper',M+'string'],wood=True,rotate=True)
    add('satchel_hooks','Satchels on Hooks',[B(0,12,14,16,14,16,'carved_ash'),B(1,3,12,6,9,15,'leather'),B(2,9,14,3,12,15,'leather'),B(9,2,12,15,8,15,'wool_fern'),B(13,8,14,14,12,15,'leather'),B(3,5,11,4,7,12,'ring_bronze'),B(11,4,11,12,6,12,'ring_bronze')],[M+'leather',M+'stick',M+'string'],count=2,wood=True,rotate=True)
    add('coat_hooks','Coats Hung to Dry',[B(0,14,14,16,16,16,'carved_ash'),B(1,2,12,7,14,15,'wool_fern'),B(9,1,12,15,14,15,'wool_rust'),B(3,14,12,5,15,14,'civic_iron'),B(11,14,12,13,15,14,'civic_iron')],[M+'green_wool',M+'orange_wool',M+'stick'],count=2,wood=True,rotate=True)
    add('blanket_stack','Stack of Blankets',[B(1,0,2,15,3,14,'wool_fern'),B(2,3,2,15,6,14,'sailcloth'),B(1,6,3,14,9,14,'wool_rust'),B(2,9,3,14,11,13,'wool_fern')],[M+'green_wool',M+'white_wool',M+'orange_wool'],count=2,wood=True,rotate=True)
    add('parcel_stack','Parcels with String',[B(0,0,2,9,7,13,'sailcloth'),B(9,0,4,16,5,14,'crate_boards'),B(3,7,4,11,12,12,'leather'),B(4,0,1,5,8,14,'rope_wound'),B(6,7,3,7,13,13,'rope_wound')],[M+'paper',M+'paper',M+'string'],count=2,wood=True,rotate=True)
    # Things that show the way.
    add('finger_post','Finger Post',[B(7,0,7,9,16,9,'bark'),B(9,11,7,16,14,9,'honey_boards'),B(0,7,7,7,10,9,'honey_boards'),B(7,3,0,9,6,7,'honey_boards'),B(14,12,6,16,13,10,'leaf_shutter_rust'),B(0,8,6,2,9,10,'leaf_shutter_fern')],[M+'birch_slab',M+'birch_slab',M+'stick'],count=2,wood=True,rotate=True)
    add('distance_stone','Distance Stone',[B(4,0,5,12,11,11,'gathered_stone'),B(5,11,6,11,13,10,'gathered_stone'),B(5,4,4,11,10,5,'ring_stone')],[E+'gathered_stone',M+'stone_slab'],count=2,rotate=True)
    add('warning_stone','Warning Stone',[B(3,0,4,13,7,12,'gathered_stone_mossy'),B(5,7,5,11,14,11,'gathered_stone'),B(5,9,4,11,12,5,'leaf_shutter_rust')],[E+'gathered_stone',M+'orange_dye'],count=2,rotate=True)
    add('open_ring','The Open Ring',[B(5,0,6,11,2,10,'gathered_stone'),B(2,4,7,4,12,9,'ring_bronze'),B(12,4,7,14,12,9,'ring_bronze'),B(4,2,7,12,4,9,'ring_bronze'),B(4,12,7,6,14,9,'ring_bronze'),B(10,12,7,12,14,9,'ring_bronze'),B(7,6,7,9,11,9,'leaf_shutter_fern')],[M+'copper_ingot',M+'copper_ingot',M+'oak_leaves'],rotate=True)
    lamp=lambda y:[B(5,y+1,5,11,y+8,11,'embers')]+[B(x,y,z,x+1,y+9,z+1,'carved_ash') for x in (4,11) for z in (4,11)]+[B(4,y,4,12,y+1,12,'carved_ash'),B(3,y+8,3,13,y+10,13,'rust_shingles'),B(5,y+10,5,11,y+12,11,'rust_shingles')]
    add('way_lantern','Way Lantern',[B(7,0,7,9,2,9,'bark')]+lamp(2),[M+'lantern',M+'birch_planks',M+'stick'],light=15)
    add('hanging_way_lantern','Hanging Way Lantern',[B(7,13,7,9,16,9,'civic_iron')]+lamp(1),[M+'lantern',M+'birch_planks',M+'iron_nugget'],light=15)
    add('wall_way_lantern','Way Lantern on a Bracket',[B(6,2,15,10,14,16,'carved_ash'),B(7,11,7,9,13,15,'carved_ash'),B(5,3,5,11,9,11,'embers'),B(4,9,4,12,11,12,'rust_shingles'),B(4,2,4,12,3,12,'carved_ash')],[E+'hanging_way_lantern',M+'birch_slab'],light=15,rotate=True)
    add('fern_awning','Fern Cloth Awning',[B(0,12,0,16,14,16,'wool_fern'),B(0,8,0,16,12,1,'wool_fern'),B(0,11,15,16,12,16,'cedar')],[M+'green_wool',M+'white_wool',M+'birch_slab'],count=2,wood=True,rotate=True)
    add('route_ribbons','Line of Route Ribbons',[B(0,14,7,16,15,8,'rope_wound'),B(1,4,7,3,14,8,'leaf_shutter_fern'),B(4,7,7,6,14,8,'leaf_shutter_rust'),B(7,3,7,9,14,8,'straw_skep'),B(10,8,7,12,14,8,'sailcloth'),B(13,5,7,15,14,8,'glass_sea')],[M+'string',M+'green_dye',M+'orange_dye',M+'yellow_dye'],count=3,wood=True,rotate=True)
    add('harth_banner','Banner of the Crossroads',[B(0,14,14,16,16,16,'carved_ash'),B(1,0,14,15,14,15,'sign_harth')],[M+'white_wool',M+'green_dye',M+'copper_ingot'],count=2,wood=True,rotate=True)
    for k,(n,_,_,item) in signs.items():
        add('sign_'+k,'Sign of the '+n,[B(0,14,7,16,16,9,'carved_ash'),B(3,12,7,4,14,9,'civic_iron'),B(12,12,7,13,14,9,'civic_iron'),B(2,0,7,14,12,9,'sign_'+k)],[M+'birch_slab',M+item],count=2,wood=True,rotate=True)
