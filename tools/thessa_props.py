"""Thessa's own building blocks: chalkwashed and painted brick, clapboard, silver shingles, indigo tiles and the gear of a harbour.
Called from generate_architecture.py, like ordel_props.py. All of it is decoration: crates, bins and hoists hold and lift nothing.
"""
import random
from PIL import Image, ImageDraw

INDIGO=(48,62,112);SEAGLASS=(98,152,134);BRASS=(176,138,74);SALT=(230,228,218)

def add_props(add, B, noise, M, E, TEX, textures):
    def keep(name,im):textures[name]=im;im.save(TEX/(name+'.png'));return im
    def shade(c,n):return tuple(max(0,min(255,v+n)) for v in c)
    def mix(a,b,t):return tuple(int(x+(y-x)*t) for x,y in zip(a,b))
    def brick(name,tones,mortar,seed,bare=None,wear=0):
        """Paint over brick: soft joints, and here and there the paint has come off."""
        r=random.Random(seed);im=noise(name,mortar,4);d=ImageDraw.Draw(im)
        for row in range(8):
            y=row*4
            for k in range(-1,5):
                x=k*8+(4 if row%2 else 0);c=shade(r.choice(tones),r.randint(-5,5))
                if bare and r.random()<wear:c=shade(r.choice(bare),r.randint(-8,8))
                d.rectangle((x,y,x+6,y+2),fill=c);d.line((x,y,x+6,y),fill=shade(c,10));d.line((x,y+2,x+6,y+2),fill=shade(c,-13))
                if r.random()<.3:d.point((x+r.randrange(1,6),y+1),fill=shade(c,-16))
        return keep(name,im)
    red=[(156,74,58),(170,88,66),(138,62,52)]
    brick('chalk_brick',[(232,229,218),(224,221,210),(238,236,228),(218,216,206)],(206,202,190),41,red,.03)
    brick('chalk_brick_worn',[(222,217,204),(212,206,192),(230,226,214)],(188,180,164),42,red,.34)
    brick('ochre_brick',[(208,160,80),(198,148,70),(218,174,96),(188,138,66)],(176,132,72),43,[(150,96,58)],.1)
    brick('quay_red_brick',[(160,66,54),(148,58,50),(172,78,62),(136,52,48)],(122,54,48),44,[(206,190,170)],.06)
    def ashlar(name,tones,seed,weed=0):
        r=random.Random(seed);im=noise(name,(74,82,88),4);d=ImageDraw.Draw(im)
        for y,h in ((0,10),(11,9),(21,10)):
            x=-r.randrange(9)
            while x<32:
                w=r.choice((11,13,16));c=shade(r.choice(tones),r.randint(-6,6))
                d.rectangle((x,y,x+w-2,y+h-1),fill=c);d.line((x,y,x+w-2,y),fill=shade(c,20));d.line((x,y,x,y+h-1),fill=shade(c,11));d.line((x,y+h-1,x+w-2,y+h-1),fill=shade(c,-22))
                for _ in range(5):d.point((x+r.randrange(1,w-2),y+r.randrange(1,h-1)),fill=shade(c,r.choice((-14,14))))
                x+=w
        for _ in range(weed):
            x,y=r.randrange(32),r.randrange(32);c=r.choice([(60,92,74),(78,112,84),(46,74,62),(196,194,180)])
            d.line((x,y,x+r.randrange(1,4),y),fill=c)
            if c[0]<100:d.line((x,y,x,min(31,y+r.randrange(1,5))),fill=shade(c,-8))
        return keep(name,im)
    stone=[(134,144,150),(122,132,140),(146,154,156),(128,136,138)]
    ashlar('harbour_stone',stone,45);ashlar('harbour_stone_weedy',stone,46,58)
    def boards(name,c,seed,worn=0):
        """Overlapping planks, each with the shadow of the one above it."""
        r=random.Random(seed);im=noise(name,c,3);d=ImageDraw.Draw(im)
        for y in range(0,32,8):
            t=shade(c,r.randint(-7,7));d.rectangle((0,y,31,y+7),fill=t);d.line((0,y,31,y),fill=shade(t,-34));d.line((0,y+1,31,y+1),fill=shade(t,-12));d.line((0,y+7,31,y+7),fill=shade(t,17))
            x=r.randrange(32);d.line((x,y,x,y+7),fill=shade(t,-26))
            for _ in range(4):a=r.randrange(28);d.line((a,y+r.randrange(2,7),a+r.randrange(2,7),y+r.randrange(2,7)),fill=shade(t,r.choice((-9,9))))
            for _ in range(worn):a=r.randrange(30);d.line((a,y+r.randrange(3,8),a+2,y+r.randrange(3,8)),fill=mix(t,(170,160,146),.6))
        return keep(name,im)
    boards('indigo_clapboard',INDIGO,51,2);boards('seaglass_clapboard',(86,134,118),52,2);boards('chalk_clapboard',(222,222,214),53,1)
    boards('tarred_planks',(62,48,42),54)
    def shingles(name,tones,seed,gap,round_=False):
        r=random.Random(seed);im=noise(name,gap,3);d=ImageDraw.Draw(im)
        for row,y in enumerate(range(0,32,8)):
            x=-4 if row%2 else 0
            while x<32:
                w=8 if round_ else r.choice((5,6,7));c=shade(r.choice(tones),r.randint(-7,7))
                d.rectangle((x,y,x+w-2,y+6),fill=c);d.line((x,y,x+w-2,y),fill=shade(c,-28))
                if round_:d.point((x,y+6),fill=gap);d.point((x+w-2,y+6),fill=gap);d.line((x+1,y+6,x+w-3,y+6),fill=shade(c,34));d.line((x+1,y+2,x+1,y+4),fill=shade(c,26))
                else:d.line((x+r.randrange(1,w-1),y+1,x+r.randrange(1,w-1),y+5),fill=shade(c,-13));d.line((x,y+6,x+w-2,y+6),fill=shade(c,16))
                x+=w
        return keep(name,im)
    silver=[(150,146,138),(136,130,122),(162,158,150),(126,118,108),(146,134,120)]
    shingles('silver_shingles',silver,61,(78,72,66))
    shingles('indigo_tiles',[(52,70,126),(44,58,110),(62,84,142),(56,66,112),(48,84,126)],62,(26,32,58),True)
    # Paving: a compass rose of brass in dark stone.
    im=noise('compass_stone',(108,118,126),4);d=ImageDraw.Draw(im)
    d.rectangle((0,0,31,31),outline=(76,84,92));d.ellipse((3,3,28,28),outline=BRASS,width=2)
    for p in ([(16,1),(18,14),(16,16),(13,14)],[(16,30),(18,17),(15,16),(13,17)],[(1,16),(14,13),(16,16),(14,18)],[(30,16),(17,13),(15,16),(17,18)]):d.polygon(p,fill=(224,220,206),outline=(60,70,104))
    d.ellipse((14,14,17,17),fill=(214,176,100));keep('compass_stone',im)
    im=noise('sailcloth',(228,222,204),4);d=ImageDraw.Draw(im)
    for x in (0,11,22):d.line((x,0,x,31),fill=(196,186,162));d.line((x+1,0,x+1,31),fill=(244,240,226))
    for y in range(2,32,4):d.point((1,y),fill=(150,136,110));d.point((12,y),fill=(150,136,110));d.point((23,y),fill=(150,136,110))
    keep('sailcloth',im)
    im=noise('sailcloth_striped',(228,222,204),4);d=ImageDraw.Draw(im)
    for x in range(0,32,8):d.rectangle((x,0,x+3,31),fill=INDIGO);d.line((x,0,x,31),fill=shade(INDIGO,22))
    for y in range(0,32,6):d.line((0,y,31,y),fill=(158,164,178))
    keep('sailcloth_striped',im)
    im=noise('port_brass',BRASS,6);d=ImageDraw.Draw(im)
    for y,c in [(1,(220,184,112)),(13,(132,100,54)),(17,(206,168,98)),(30,(120,92,52))]:d.line((0,y,31,y),fill=c)
    for x,y in [(5,8),(21,5),(26,22),(9,25)]:d.rectangle((x,y,x+2,y+1),fill=(108,140,118))
    keep('port_brass',im)
    im=noise('netting',(118,104,78),5);d=ImageDraw.Draw(im)
    for i in range(-32,64,6):d.line((i,0,i+32,32),fill=(72,60,44));d.line((i+32,0,i,32),fill=(168,150,112))
    keep('netting',im)
    im=noise('crate_boards',(156,120,78),5);d=ImageDraw.Draw(im)
    for y in (7,15,23):d.line((0,y,31,y),fill=(96,70,44));d.line((0,y+1,31,y+1),fill=(180,144,98))
    d.rectangle((0,0,31,31),outline=(110,80,50),width=3);d.line((4,27,27,4),fill=(122,90,58),width=2)
    for x,y in ((1,1),(30,1),(1,30),(30,30)):d.point((x,y),fill=(60,52,48))
    d.rectangle((12,11,19,18),outline=INDIGO);d.line((14,16,17,13),fill=INDIGO);keep('crate_boards',im)
    im=noise('salt',(236,234,228),6);d=ImageDraw.Draw(im);r=random.Random(63)
    for _ in range(50):x,y=r.randrange(32),r.randrange(32);d.point((x,y),fill=r.choice(((255,255,252),(206,212,214))))
    keep('salt',im)
    for name,c in [('glass_cobalt',(54,92,168)),('glass_amber',(208,142,58)),('glass_sea',(120,186,164))]:
        im=noise(name,c,4);d=ImageDraw.Draw(im);d.rectangle((3,2,8,29),fill=shade(c,46));d.rectangle((24,2,30,31),fill=shade(c,-24));d.line((11,3,11,20),fill=shade(c,26));keep(name,im)
    im=noise('buoy_red',(176,58,46),4);d=ImageDraw.Draw(im);d.rectangle((0,11,31,20),fill=SALT);d.line((0,21,31,21),fill=(120,42,38));keep('buoy_red',im)
    im=noise('rope_wound',(178,150,104),4);d=ImageDraw.Draw(im)
    for y in range(0,32,4):
        d.line((0,y,31,y),fill=(118,94,60));d.line((0,y+1,31,y+1),fill=(208,182,134))
        for x in range(0,32,4):d.line((x,y+3,x+2,y+1),fill=(148,120,80))
    keep('rope_wound',im)
    def painted(name,c):
        im=noise(name,c,4);d=ImageDraw.Draw(im)
        for y in range(3,30,4):d.line((3,y,28,y),fill=shade(c,-28));d.line((3,y+1,28,y+1),fill=shade(c,20))
        d.rectangle((0,0,31,31),outline=shade(c,-36),width=2);d.rectangle((2,14,29,16),fill=shade(c,8));return keep(name,im)
    painted('louvre_indigo',INDIGO);painted('louvre_seaglass',(88,140,122));painted('louvre_chalk',(214,212,202))
    # Boards that are read: routes, tides, and the signs of the six associations.
    im=noise('sign_routes',(38,46,72),3);d=ImageDraw.Draw(im);d.rectangle((0,0,31,31),outline=BRASS,width=2)
    for y,w in ((6,18),(11,13),(16,20),(21,9),(26,15)):d.line((5,y,5+w,y),fill=(226,222,206));d.rectangle((27,y-1,28,y),fill=(120,190,150) if y!=21 else (214,96,70))
    keep('sign_routes',im)
    im=noise('sign_tide',(226,222,206),3);d=ImageDraw.Draw(im);d.ellipse((1,1,30,30),fill=(234,230,216),outline=BRASS,width=3)
    d.pieslice((5,5,26,26),20,160,fill=(74,112,158));d.line((16,16,16,7),fill=(40,44,60),width=2);d.line((16,16,22,19),fill=(168,62,48),width=2)
    for x,y in ((16,4),(27,16),(16,27),(4,16)):d.point((x,y),fill=(40,44,60))
    d.ellipse((14,14,17,17),fill=BRASS);keep('sign_tide',im)
    def cloth(name,bg,draw,edge=(214,176,100)):
        im=noise(name,bg,3);d=ImageDraw.Draw(im)
        for x in (7,15,24):d.line((x,0,x,31),fill=shade(bg,-12));d.line((x+1,0,x+1,31),fill=shade(bg,9))
        draw(d);d.rectangle((0,0,31,31),outline=edge,width=1);return keep(name,im)
    white=(238,234,222);brass=(214,176,100)
    def harbour(d):
        d.arc((4,3,27,26),300,240,fill=brass,width=3)
        for p in ((15,1,16,5),(2,14,6,15),(25,14,29,15)):d.rectangle(p,fill=brass)
        d.polygon([(16,7),(16,20),(23,20)],fill=white);d.polygon([(14,9),(14,20),(8,20)],fill=(214,212,200));d.line((8,22,23,22),fill=brass,width=2)
        d.line([(5,27),(9,24),(13,27),(17,24),(21,27),(26,24)],fill=(150,196,190),width=2);d.line([(8,30),(12,28),(16,30),(20,28),(24,30)],fill=(150,196,190),width=1)
    def needles(d):
        d.line((6,27,26,5),fill=white,width=2);d.line((26,27,6,5),fill=white,width=2);d.ellipse((4,3,8,7),outline=white);d.ellipse((24,3,28,7),outline=white);d.line((16,2,16,29),fill=(176,128,78),width=3)
    def hooks(d):
        for x in (9,21):d.line((x,4,x,17),fill=white,width=3);d.arc((x-6,13,x+2,25),0,190,fill=white,width=3)
    def flask(d):
        d.rectangle((13,4,18,13),fill=(120,170,226));d.rectangle((11,3,20,5),fill=white);d.ellipse((7,11,24,27),fill=(72,124,204),outline=(190,214,240),width=1);d.line((11,16,11,22),fill=white,width=1)
    def ledger(d):
        d.rectangle((6,14,25,28),fill=INDIGO,outline=white);d.line((16,14,16,28),fill=white);d.line((16,3,16,12),fill=brass,width=2);d.line((6,5,26,5),fill=brass,width=2)
        for x in (6,26):d.line((x,5,x,9),fill=brass);d.arc((x-4,5,x+4,12),0,180,fill=brass,width=2)
    def cart(d):
        d.ellipse((5,5,26,26),outline=brass,width=3)
        for p in ((16,5,16,26),(5,16,26,16),(9,9,23,23),(23,9,9,23)):d.line(p,fill=(186,150,96))
        d.polygon([(16,8),(19,16),(16,24),(13,16)],fill=(186,66,50));d.polygon([(16,16),(19,16),(16,24),(13,16)],fill=white)
    def shield(d):
        d.polygon([(7,3),(25,3),(25,15),(16,24),(7,15)],fill=(120,176,160),outline=white);d.line((16,5,16,20),fill=white,width=1);d.line([(4,28),(9,25),(14,28),(19,25),(24,28),(28,26)],fill=white,width=2)
    cloth('sign_open_harbour',INDIGO,harbour)
    signs={'sails':('Sail & Spar Mutual',(96,68,48),needles,'string'),'berths':('Open Berth Union',(44,84,92),hooks,'iron_nugget'),'vessels':('Vesselmakers’ Circle',(222,216,200),flask,'glass_bottle'),
        'ledger':('Blue Ledger Exchange',(214,206,184),ledger,'book'),'roads':('Far Road Brokers',(74,58,92),cart,'compass'),'wards':('Harbourward Fellowship',(52,74,120),shield,'shield')}
    for k,(n,bg,fn,_) in signs.items():cloth('sign_'+k,bg,fn,(132,98,60))

    def cube(id,label,t,recipe,count=4,wood=False):add(id,label,[B(0,0,0,16,16,16,t)],recipe,count=count,wood=wood)
    def slope(id,label,t,of,wood=False):add(id,label,[B(0,0,0,16,8,16,t),B(0,8,0,16,16,8,t)],[E+of]*3,count=4,wood=wood,rotate=True)
    def hoop(x,y,z,X,Y,Z,t):return [B(x,y,z,X,Y,z+1,t),B(x,y,Z-1,X,Y,Z,t),B(x,y,z+1,x+1,Y,Z-1,t),B(X-1,y,z+1,X,Y,Z-1,t)]
    cube('chalk_brick','Chalkwashed Brick','chalk_brick',[M+'bricks',M+'white_dye'],1)
    cube('worn_chalk_brick','Worn Chalkwashed Brick','chalk_brick_worn',[E+'chalk_brick',M+'gravel'],1)
    cube('ochre_brick','Ochre Painted Brick','ochre_brick',[M+'bricks',M+'yellow_dye'],1)
    cube('quay_red_brick','Red Painted Brick','quay_red_brick',[M+'bricks',M+'red_dye'],1)
    cube('harbour_stone','Harbour Stone','harbour_stone',[M+'stone',M+'stone',M+'prismarine_shard'],4)
    cube('weedy_harbour_stone','Weedy Harbour Stone','harbour_stone_weedy',[E+'harbour_stone',M+'kelp'],1)
    slope('harbour_steps','Harbour Steps','harbour_stone','harbour_stone')
    cube('compass_stone','Compass Paving Stone','compass_stone',[E+'harbour_stone',M+'copper_ingot',M+'quartz'],1)
    cube('indigo_clapboard','Indigo Clapboard','indigo_clapboard',[M+'oak_planks',M+'oak_planks',M+'blue_dye'],2,True)
    cube('seaglass_clapboard','Sea-Glass Clapboard','seaglass_clapboard',[M+'oak_planks',M+'oak_planks',M+'cyan_dye'],2,True)
    cube('chalk_clapboard','Chalk Clapboard','chalk_clapboard',[M+'oak_planks',M+'oak_planks',M+'white_dye'],2,True)
    cube('tarred_planks','Tarred Planks','tarred_planks',[M+'dark_oak_planks',M+'dark_oak_planks',M+'charcoal'],2,True)
    cube('silver_shingles','Silvered Shingles','silver_shingles',[M+'spruce_planks',M+'light_gray_dye'],2,True)
    slope('silver_shingle_slope','Silvered Shingle Slope','silver_shingles','silver_shingles',True)
    add('silver_shingle_ridge','Silvered Shingle Ridge',[B(0,0,0,16,8,16,'silver_shingles'),B(4,8,0,12,12,16,'silver_shingles'),B(6,12,0,10,14,16,'tarred_planks')],[E+'silver_shingles']*2,count=3,wood=True,rotate=True)
    cube('indigo_tiles','Indigo Glazed Tiles','indigo_tiles',[M+'terracotta',M+'lapis_lazuli'],2)
    slope('indigo_tile_slope','Indigo Tile Slope','indigo_tiles','indigo_tiles')
    add('indigo_tile_ridge','Indigo Tile Ridge',[B(0,0,0,16,8,16,'indigo_tiles'),B(4,8,0,12,12,16,'indigo_tiles'),B(6,12,0,10,14,16,'port_brass')],[E+'indigo_tiles']*2,count=3,rotate=True)
    cube('sailcloth','Sailcloth','sailcloth',[M+'white_wool',M+'string'],2,True)
    for k,n,dye in [('indigo','Indigo','blue'),('seaglass','Sea-Glass','cyan'),('chalk','Chalk','white')]:
        add(k+'_louvres',n+' Louvred Shutters',[B(0,0,13,4,16,16,'louvre_'+k),B(12,0,13,16,16,16,'louvre_'+k)],[M+'spruce_trapdoor',M+dye+'_dye'],count=2,wood=True,rotate=True)
    # Lifting and lashing.
    add('harbour_parapet','Harbour Parapet',[B(0,0,4,16,9,12,'harbour_stone'),B(0,9,3,16,12,13,'chalk_brick')],[E+'harbour_stone',M+'calcite',M+'calcite'],count=3,rotate=True)
    add('hoist_beam','Hoist Beam',[B(6,8,0,10,14,16,'tarred_planks'),B(5,3,6,11,9,10,'port_brass'),B(6,2,7,10,3,9,'port_brass'),B(7,0,7,9,2,9,'rope_wound')],[M+'dark_oak_log',M+'copper_ingot',M+'string'],count=2,wood=True,rotate=True)
    add('hoist_rope','Hoist Rope',[B(7,0,7,9,16,9,'rope_wound')],[M+'string']*3,count=6,wood=True)
    add('hoisted_net','Cargo in a Net',[B(7,13,7,9,16,9,'rope_wound'),B(3,1,3,13,10,13,'crate_boards'),B(2,0,2,14,4,14,'netting'),B(5,10,5,11,13,11,'netting')],[M+'barrel',M+'string',M+'string'],wood=True)
    cube('cargo_crate','Cargo Crate','crate_boards',[M+'barrel',M+'paper'],2,True)
    add('cargo_stack','Lashed Cargo',[B(0,0,1,9,9,14,'crate_boards'),B(9,0,3,16,7,13,'crate_boards'),B(2,9,3,11,15,12,'crate_boards'),B(9,7,5,14,8,11,'sailcloth'),B(4,0,0,6,9,1,'rope_wound'),B(5,9,2,7,15,3,'rope_wound')],[E+'cargo_crate',M+'string'],count=2,wood=True,rotate=True)
    add('salt_barrel','Barrel of Salt',[B(2,0,2,14,11,14,'crate_boards'),B(3,11,3,13,12,13,'salt'),B(5,12,5,11,14,11,'salt')]+hoop(1,3,1,15,5,15,'port_brass')+hoop(2,10,2,14,13,14,'crate_boards'),[M+'barrel',M+'sugar'],wood=True)
    add('rope_spool','Rope Spool',[B(2,1,0,14,15,2,'tarred_planks'),B(2,1,14,14,15,16,'tarred_planks'),B(3,2,2,13,14,14,'rope_wound'),B(1,3,0,15,13,2,'tarred_planks'),B(1,3,14,15,13,16,'tarred_planks')],[M+'oak_planks',M+'string',M+'string'],count=2,wood=True,rotate=True)
    add('ships_wheel',"Ship's Wheel",[B(6,0,9,10,9,14,'cedar'),B(7,7,6,9,9,9,'port_brass'),B(3,12,6,13,14,8,'cedar'),B(3,2,6,13,4,8,'cedar'),B(3,4,6,5,12,8,'cedar'),B(11,4,6,13,12,8,'cedar'),B(5,7,6,11,9,8,'cedar'),B(7,4,6,9,12,8,'cedar'),B(7,14,6,9,16,8,'port_brass'),B(1,7,6,3,9,8,'port_brass'),B(13,7,6,15,9,8,'port_brass')],[M+'stick',M+'stick',M+'copper_ingot',M+'oak_planks'],wood=True,rotate=True)
    add('anchor','Anchor',[B(7,2,7,9,15,9,'civic_iron'),B(3,11,7,13,13,9,'cedar'),B(2,2,7,14,4,9,'civic_iron'),B(1,3,7,3,8,9,'civic_iron'),B(13,3,7,15,8,9,'civic_iron'),B(6,14,7,10,16,9,'port_brass'),B(5,0,5,11,2,11,'harbour_stone')],[M+'iron_ingot',M+'iron_ingot',M+'stick'],rotate=True)
    add('net_frame','Net on a Frame',[B(0,0,7,1,16,9,'cedar'),B(15,0,7,16,16,9,'cedar'),B(1,14,7,15,15,9,'cedar'),B(1,2,8,15,14,9,'netting'),B(3,1,7,5,3,9,'buoy_red'),B(10,2,7,12,4,9,'glass_sea')],[M+'stick',M+'stick',M+'string'],count=2,wood=True,rotate=True)
    add('draped_net','Draped Net',[B(0,3,14,16,16,16,'netting'),B(2,1,13,6,5,16,'netting'),B(9,4,12,12,7,15,'glass_sea'),B(3,9,12,5,11,15,'buoy_red')],[M+'string',M+'string',M+'kelp'],count=2,wood=True,rotate=True)
    add('lobster_pot','Lobster Pot',[B(1,0,2,15,2,14,'cedar'),B(2,2,3,14,8,13,'netting'),B(4,8,4,12,11,12,'netting'),B(1,2,2,2,9,14,'cedar'),B(14,2,2,15,9,14,'cedar'),B(4,11,7,12,12,9,'rope_wound')],[M+'stick',M+'string',M+'string',M+'kelp'],count=2,wood=True,rotate=True)
    add('buoy','Painted Buoy',[B(3,0,3,13,9,13,'buoy_red'),B(5,9,5,11,13,11,'buoy_red'),B(7,13,7,9,16,9,'port_brass')],[M+'oak_planks',M+'red_dye',M+'copper_ingot'],count=2,wood=True)
    # Sails, glass, records.
    add('sail_bolts','Bolts of Sailcloth',[B(0,0,2,5,5,14,'sailcloth'),B(5,0,1,10,5,13,'sailcloth_striped'),B(11,0,3,16,5,15,'sailcloth'),B(3,5,2,8,10,14,'sailcloth'),B(8,5,3,13,10,13,'sailcloth_striped')],[E+'sailcloth',M+'stick'],count=2,wood=True,rotate=True)
    add('sailmakers_bench',"Sailmaker's Bench",[B(0,9,0,16,11,16,'cedar'),B(1,0,1,3,9,3,'cedar'),B(13,0,1,15,9,3,'cedar'),B(1,0,13,3,9,15,'cedar'),B(13,0,13,15,9,15,'cedar'),B(2,11,2,14,12,14,'sailcloth'),B(3,3,0,13,9,1,'sailcloth'),B(4,12,8,9,13,9,'port_brass'),B(11,12,10,13,14,12,'rope_wound')],[M+'oak_planks',E+'sailcloth',M+'iron_nugget'],wood=True,rotate=True)
    add('vessel_shelf','Shelf of Glass Vessels',[B(0,0,8,16,16,16,'cedar'),B(1,1,7,15,2,8,'cedar'),B(1,8,7,15,9,8,'cedar')]+[B(x,2,5,x+3,h,8,t) for x,h,t in [(1,7,'glass_cobalt'),(5,5,'glass_sea'),(9,7,'glass_amber'),(12,6,'glass_sea')]]+[B(x,9,5,x+w,h,8,t) for x,w,h,t in [(1,2,14,'glass_sea'),(4,3,12,'glass_amber'),(8,2,15,'glass_cobalt'),(11,4,13,'glass_cobalt')]],[M+'oak_planks',M+'glass_bottle',M+'glass_bottle'],wood=True,rotate=True)
    add('sealed_jars','Tray of Sealed Jars',[B(0,0,2,16,2,14,'cedar')]+[p for x,t in [(1,'glass_cobalt'),(6,'glass_sea'),(11,'glass_amber')] for z in (3,9) for p in (B(x,2,z,x+4,7,z+4,t),B(x+1,7,z+1,x+3,8,z+3,'clay'))],[M+'glass_bottle',M+'honeycomb',M+'stick'],count=2,wood=True,rotate=True)
    add('route_board','Route Board',[B(0,0,13,16,16,16,'cedar'),B(1,1,12,15,15,13,'sign_routes')],[M+'oak_planks',M+'paper',M+'blue_dye'],wood=True,rotate=True)
    add('tide_clock','Tide Clock',[B(1,1,13,15,15,16,'port_brass'),B(2,2,12,14,14,13,'sign_tide')],[M+'clock',M+'copper_ingot'],rotate=True)
    add('sealed_bin','Sealed Reserve Bin',[B(0,0,0,16,2,16,'tarred_planks'),B(1,2,1,15,13,15,'chalk_clapboard'),B(0,13,0,16,15,16,'tarred_planks'),B(6,9,0,10,14,1,'port_brass'),B(2,4,0,14,8,1,'sign_ledger')],[M+'barrel',M+'copper_ingot',M+'white_dye'],count=2,wood=True,rotate=True)
    add('model_boat','Model Boat',[B(6,0,5,10,1,11,'cedar'),B(5,1,2,11,4,14,'louvre_indigo'),B(6,2,1,10,4,2,'louvre_indigo'),B(7,4,7,8,15,8,'cedar'),B(7,6,8,8,14,13,'sailcloth'),B(7,6,3,8,11,7,'sailcloth')],[M+'stick',M+'paper',M+'oak_planks'],wood=True,rotate=True)
    # Light, cloth and flags.
    lamp=lambda y:[B(5,y+1,5,11,y+8,11,'embers')]+[B(x,y,z,x+1,y+9,z+1,'port_brass') for x in (4,11) for z in (4,11)]+[B(4,y,4,12,y+1,12,'port_brass'),B(3,y+8,3,13,y+10,13,'port_brass'),B(5,y+10,5,11,y+12,11,'port_brass')]
    add('harbour_lamp','Brass Harbour Lamp',[B(7,0,7,9,2,9,'port_brass')]+lamp(2),[M+'lantern',M+'copper_ingot',M+'copper_ingot'],light=15)
    add('hanging_harbour_lamp','Hanging Harbour Lamp',[B(7,13,7,9,16,9,'civic_iron')]+lamp(1),[M+'lantern',M+'copper_ingot',M+'iron_nugget'],light=15)
    add('wall_harbour_lamp','Harbour Lamp on a Bracket',[B(6,2,15,10,14,16,'port_brass'),B(7,11,7,9,13,15,'port_brass'),B(5,3,5,11,9,11,'embers'),B(4,9,4,12,11,12,'port_brass'),B(4,2,4,12,3,12,'port_brass')],[E+'hanging_harbour_lamp',M+'stick'],light=15,rotate=True)
    add('sailcloth_awning','Sailcloth Awning',[B(0,12,0,16,14,16,'sailcloth_striped'),B(0,8,0,16,12,1,'sailcloth_striped'),B(0,11,15,16,12,16,'cedar')],[M+'white_wool',M+'blue_wool',M+'stick'],count=2,wood=True,rotate=True)
    add('signal_flags','Line of Signal Flags',[B(0,14,7,16,15,8,'rope_wound'),B(1,8,7,4,14,8,'louvre_indigo'),B(5,9,7,8,14,8,'buoy_red'),B(9,8,7,12,14,8,'sailcloth'),B(13,9,7,15,14,8,'louvre_seaglass')],[M+'string',M+'white_wool',M+'red_dye',M+'blue_dye'],count=3,wood=True,rotate=True)
    add('thessa_banner','Banner of the Open Harbour',[B(0,14,14,16,16,16,'port_brass'),B(1,0,14,15,14,15,'sign_open_harbour')],[M+'white_wool',M+'blue_dye',M+'copper_ingot'],count=2,wood=True,rotate=True)
    for k,(n,_,_,item) in signs.items():
        add('sign_'+k,'Sign of the '+n,[B(0,14,7,16,16,9,'port_brass'),B(3,12,7,4,14,9,'port_brass'),B(12,12,7,13,14,9,'port_brass'),B(2,0,7,14,12,9,'sign_'+k)],[M+'oak_slab',M+item],count=2,wood=True,rotate=True)
