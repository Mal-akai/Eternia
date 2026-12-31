"""Serevan's own building blocks: dark stone of the pass in three ages, slate, painted beams, warm windows and the gear of a refuge.
Called from generate_architecture.py, like harth_props.py. All of it is decoration: racks, shelves and boards hold nothing.
"""
import math
import random
from PIL import Image, ImageDraw

SLATE=(78,92,112);WINE=(122,42,52);AMBER=(232,168,72);PINE=(104,82,62);BONE=(226,214,188);NIGHT=(52,64,88);BRONZE=(156,118,66)

def add_props(add, B, noise, M, E, TEX, textures):
    def keep(name,im):textures[name]=im;im.save(TEX/(name+'.png'));return im
    def shade(c,n):return tuple(max(0,min(255,v+n)) for v in c)
    def mix(a,b,t):return tuple(int(x+(y-x)*t) for x,y in zip(a,b))
    # The wall has three ages: laid by nobody knows whom, laid in the first winters, and mended last year.
    def courses(name,seed,tones,mortar,rows,round_=1,lichen=0,patch=False):
        r=random.Random(seed);im=noise(name,mortar,4);d=ImageDraw.Draw(im);y=0
        for h in rows:
            x=-r.randrange(9)
            while x<32:
                w=r.choice((7,9,12,14));c=shade(r.choice(tones),r.randint(-6,6))
                if patch and 8<x+w//2<27 and 6<y+h//2<26:c=mix(c,(152,146,134),.6)
                d.rounded_rectangle((x,y,x+w-2,y+h-2),round_,fill=c);d.line((x+1,y,x+w-3,y),fill=shade(c,17));d.line((x+1,y+h-2,x+w-3,y+h-2),fill=shade(c,-18))
                for _ in range(4):d.point((x+r.randrange(1,w-1),y+r.randrange(1,h-1)),fill=shade(c,r.choice((-11,12))))
                if r.random()<.3:a=x+r.randrange(2,max(3,w-3));d.line((a,y+2,a+r.choice((-1,1,2)),y+h-3),fill=shade(c,-15))
                x+=w
            y+=h
        for _ in range(lichen):
            x,y=r.randrange(32),r.randrange(32);c=r.choice([(126,134,112),(150,148,116),(104,116,104)]);d.line((x,y,x+r.randrange(1,4),y),fill=c);d.point((x+1,(y+1)%32),fill=shade(c,-12))
        return keep(name,im)
    dark=[(84,94,110),(74,84,100),(94,100,112),(80,86,96),(88,92,98)]
    courses('pass_stone',101,dark,(54,60,70),(8,8,8,8))
    courses('pass_stone_old',102,[(76,82,90),(86,88,90),(68,74,84),(94,92,88)],(46,48,52),(10,6,9,7),3,46)
    courses('pass_stone_mended',103,dark,(138,132,120),(8,8,8,8),1,0,True)
    im=noise('pass_hewn',(90,100,116),5);d=ImageDraw.Draw(im);d.rectangle((0,0,31,31),outline=(56,64,78));d.line((1,1,30,1),fill=(122,132,148));d.rectangle((4,4,27,27),outline=(74,84,100))
    for x,y in ((8,9),(19,7),(12,18),(22,21),(7,24),(16,13)):d.line((x,y,x+4,y+3),fill=(76,86,102))
    keep('pass_hewn',im)
    im=noise('held_shield',(86,96,112),4);d=ImageDraw.Draw(im);d.rectangle((0,0,31,31),outline=(54,62,76));d.polygon([(6,4),(25,4),(25,17),(16,28),(6,17)],fill=(178,186,196),outline=(58,66,80))
    d.polygon([(7,17),(12,8),(16,16),(20,8),(24,17),(16,26)],fill=(58,68,88));d.rectangle((14,17,17,22),fill=AMBER);d.line((14,16,17,16),fill=(252,220,140));keep('held_shield',im)
    def slates(name,tones,seed,gap,snow=False):
        r=random.Random(seed);im=noise(name,gap,3);d=ImageDraw.Draw(im)
        for row,y in enumerate(range(0,32,8)):
            for x in range(-4*(row%2)-1,32,8):
                c=shade(r.choice(tones),r.randint(-7,7));k=r.randrange(2);d.rectangle((x,y,x+6,y+6-k),fill=c);d.line((x,y,x+6,y),fill=shade(c,-24));d.line((x,y+6-k,x+6,y+6-k),fill=shade(c,22));d.line((x+2,y+2,x+3,y+4),fill=shade(c,-10))
                if snow and r.random()<.75:h=r.randrange(2,5);d.rectangle((x,y,x+6,y+h),fill=(228,234,240));d.line((x,y+h,x+6,y+h),fill=(188,202,218));d.point((x+r.randrange(6),y+h+1),fill=(222,230,238))
        return keep(name,im)
    slates('night_slates',[(66,78,102),(58,70,92),(76,88,110),(62,70,88)],104,(32,38,50))
    slates('plum_slates',[(104,74,82),(92,68,78),(114,86,90),(84,66,76)],105,(46,34,40))
    slates('snowy_slates',[(66,78,102),(76,88,110),(84,90,104)],106,(38,44,56),True)
    # Wood: rough pine for the galleries, red paint for the doors of families, and the beam every family paints itself.
    def planks(name,c,seed,upright=False,worn=0.):
        r=random.Random(seed);im=noise(name,c,3);d=ImageDraw.Draw(im)
        for k in range(0,32,8):
            t=mix(shade(c,r.randint(-9,9)),(140,126,108),r.random()*worn)
            box=(k,0,k+7,31) if upright else (0,k,31,k+7);d.rectangle(box,fill=t)
            line=(lambda a,b0,b1,col:d.line((a,b0,a,b1) if upright else (b0,a,b1,a),fill=col))
            line(k,0,31,shade(t,-34));line(k+1,0,31,shade(t,14))
            for _ in range(5):b=r.randrange(24);line(k+r.randrange(2,7),b,b+r.randrange(4,11),shade(t,r.choice((-13,10))))
            for b in (3,28):d.point((k+4,b) if upright else (b,k+4),fill=(48,44,44))
        return keep(name,im)
    planks('gallery_pine',PINE,107,False,.35);planks('wine_boards',WINE,108,True,.12);planks('night_boards',(70,88,116),109,True,.12)
    im=noise('painted_beam',WINE,4);d=ImageDraw.Draw(im)
    for y in (0,1,30,31):d.line((0,y,31,y),fill=(66,48,40))
    for y in (3,28):d.line((0,y,31,y),fill=AMBER)
    for x in (0,16):
        d.polygon([(x+8,7),(x+14,16),(x+8,25),(x+2,16)],fill=(70,92,124),outline=BONE);d.polygon([(x+8,11),(x+11,16),(x+8,21),(x+5,16)],fill=AMBER);d.point((x+8,16),fill=WINE)
        for y in (7,25):d.line((x-1,y,x+1,y),fill=BONE);d.point((x,y-1),fill=BONE);d.point((x,y+1),fill=BONE)
    keep('painted_beam',im)
    im=noise('hearth_plaster',(214,176,120),5);d=ImageDraw.Draw(im);r=random.Random(110)
    for _ in range(22):x,y=r.randrange(30),r.randrange(32);d.line((x,y,x+r.randrange(1,4),y),fill=r.choice([(196,156,102),(228,194,140),(186,146,96)]))
    keep('hearth_plaster',im)
    def panel(name,kind):
        im=textures['hearth_plaster'].copy();d=ImageDraw.Draw(im);c=(82,62,48);lo,hi=(52,38,30),(116,90,68)
        if kind==1:
            for p in ((2,29,29,2),(2,2,29,29)):d.line(p,fill=lo,width=6);d.line(p,fill=c,width=4)
        if kind==2:   # stitched like a blanket: a star between two small trees
            for x,y in ((16,16),):
                for a in range(0,360,45):d.line((x,y,x+7*math.cos(math.radians(a)),y+7*math.sin(math.radians(a))),fill=WINE if a%90 else (70,92,124),width=2)
            for x in (8,24):
                for k in range(3):d.line((x-k-1,22+k*2,x+k+1,22+k*2),fill=(88,108,78))
        for b in ((0,0,31,3),(0,28,31,31),(0,0,3,31),(28,0,31,31)):d.rectangle(b,fill=c)
        for y in (1,29):d.line((0,y,31,y),fill=hi)
        for x in (1,29):d.line((x,0,x,31),fill=hi)
        for x in (3,28):d.line((x,4,x,27),fill=lo)
        for y in (3,28):d.line((4,y,27,y),fill=lo)
        return keep(name,im)
    panel('pine_panel',0);panel('pine_panel_cross',1);panel('pine_panel_stitched',2)
    # Underfoot.
    im=noise('court_flags',(76,80,86),4);d=ImageDraw.Draw(im);r=random.Random(111)
    for box in ((0,0,14,10),(16,0,31,14),(0,12,14,24),(16,16,24,31),(26,16,31,31),(0,26,14,31)):
        c=shade((118,122,128),r.randint(-12,12));d.rounded_rectangle(box,1,fill=c);d.line((box[0]+1,box[1],box[2]-1,box[1]),fill=shade(c,16))
        for _ in range(5):d.point((r.randint(box[0],box[2]),r.randint(box[1],box[3])),fill=shade(c,r.choice((-14,12))))
    keep('court_flags',im)
    im=noise('pass_cobbles',(82,78,72),5);d=ImageDraw.Draw(im);r=random.Random(112)
    for y in range(0,32,5):
        x=-r.randrange(4)
        while x<32:
            w=r.choice((4,5,6))
            if r.random()<.86:c=shade(r.choice([(112,114,118),(98,100,106),(126,120,112)]),r.randint(-7,7));d.rounded_rectangle((x,y,x+w-2,y+3),1,fill=c);d.point((x+1,y),fill=shade(c,20))
            x+=w
    keep('pass_cobbles',im)
    im=noise('hearth_brick',(70,44,38),5);d=ImageDraw.Draw(im);r=random.Random(113)
    for row,y in enumerate(range(0,32,6)):
        for x in range(-5*(row%2),32,10):c=shade(r.choice([(142,78,56),(126,66,50),(156,92,64),(106,62,52)]),r.randint(-7,7));d.rectangle((x,y,x+8,y+4),fill=c);d.line((x,y,x+8,y),fill=shade(c,16))
    keep('hearth_brick',im)
    # Warm windows: someone is home.
    im=noise('refuge_window',(240,178,82),6);d=ImageDraw.Draw(im)
    for y in range(3,29):d.line((3,y,28,y),fill=mix((255,226,150),(232,150,62),abs(y-13)/16))
    for b in ((0,0,31,3),(0,28,31,31),(0,0,3,31),(28,0,31,31),(15,3,16,28),(3,14,28,15)):d.rectangle(b,fill=(66,52,44))
    d.line((1,1,30,1),fill=(104,84,68));d.ellipse((7,20,12,27),fill=(206,122,52));d.rectangle((20,18,22,27),fill=(196,112,48));keep('refuge_window',im)
    im=noise('amber_glow',(246,186,84),8);d=ImageDraw.Draw(im);d.ellipse((6,4,25,27),fill=(255,218,130));d.ellipse((11,10,20,24),fill=(255,244,200));keep('amber_glow',im)
    def shutter(name,c,mark):
        im=noise(name,c,4);d=ImageDraw.Draw(im);d.rectangle((0,0,31,31),outline=shade(c,-34),width=2)
        for y in (6,25):d.rectangle((2,y,29,y+2),fill=shade(c,-22));d.point((5,y+1),fill=(180,178,170));d.point((26,y+1),fill=(180,178,170))
        if mark:d.polygon([(16,21),(10,14),(12,11),(16,14),(20,11),(22,14)],fill=AMBER)
        else:d.polygon([(16,10),(18,15),(23,16),(18,17),(16,22),(14,17),(9,16),(14,15)],fill=BONE)
        return keep(name,im)
    shutter('thick_shutter_wine',(126,48,56),1);shutter('thick_shutter_night',(66,86,118),0)
    def quilt(name,a,b,c):
        im=noise(name,a,3);d=ImageDraw.Draw(im)
        for x in range(0,32,8):
            for y in range(0,32,8):
                k=(x//8+y//8)%3
                if k==1:d.polygon([(x+4,y),(x+7,y+4),(x+4,y+7),(x,y+4)],fill=b)
                if k==2:d.rectangle((x+1,y+1,x+6,y+6),fill=c);d.rectangle((x+3,y+3,x+4,y+4),fill=a)
                d.line((x,y,x+7,y),fill=shade(a,-24));d.line((x,y,x,y+7),fill=shade(a,-24))
        return keep(name,im)
    quilt('quilt_wine',(134,50,58),AMBER,BONE);quilt('quilt_night',(66,86,118),BONE,(176,82,60))
    def plain(name,c,lines):
        im=noise(name,c,5);d=ImageDraw.Draw(im)
        for p,t in lines:d.line(p,fill=shade(c,t))
        return keep(name,im)
    plain('sheepskin',(222,210,184),[((x,y,x+2,y+1),-20 if (x+y)%2 else 14) for x,y in ((2,3),(9,6),(17,2),(25,7),(5,14),(13,12),(21,16),(28,13),(3,23),(11,25),(19,22),(26,27))])
    plain('pass_iron',(66,70,78),[((0,3,31,3),26),((0,28,31,28),-24)]+[((x,14,x+1,15),50) for x in range(3,32,8)])
    plain('dry_hay',(196,164,88),[((x,(x*7)%29,x+3,(x*7)%29+4),30 if x%2 else -30) for x in range(0,30,2)])
    im=noise('firewood_ends',(48,38,32),4);d=ImageDraw.Draw(im);r=random.Random(114)
    for y in range(0,32,7):
        for x in range(-3*((y//7)%2),32,7):c=shade((176,132,84),r.randint(-16,16));d.pieslice((x,y,x+7,y+7),r.randrange(360),r.randrange(360)+400,fill=c,outline=(84,60,44))
    keep('firewood_ends',im)
    def board(name,bg,draw,edge):
        im=noise(name,bg,3);d=ImageDraw.Draw(im);draw(d);d.rectangle((0,0,31,31),outline=edge,width=1);return keep(name,im)
    def pass_map(d):
        d.rectangle((3,3,28,28),fill=(224,210,178))
        for p in ((5,22,10,9,14,20),(17,21,22,7,27,22)):d.polygon([(p[0],p[1]),(p[2],p[3]),(p[4],p[5])],fill=(134,142,152),outline=(84,92,104))
        d.line([(8,27),(14,23),(16,17),(15,10),(18,4)],fill=WINE,width=2)
        for x,y in ((14,22),(16,14)):d.rectangle((x-1,y-1,x+1,y+1),fill=AMBER)
    def columns(d):
        for x,h,c in ((5,8,(176,82,60)),(11,14,(96,122,92)),(17,11,(80,104,142)),(23,18,(212,158,72))):d.rectangle((x,26-h,x+4,26),fill=c)
        d.line((3,27,29,27),fill=BONE);d.line((4,4,20,4),fill=BONE);d.line((4,7,14,7),fill=BONE)
    def rota(d):
        r=random.Random(115)
        for y in range(4,28,6):
            d.line((4,y,11,y),fill=BONE);d.line((4,y+2,9,y+2),fill=shade(BONE,-50))
            for x in range(14,28,4):d.rectangle((x,y-1,x+2,y+2),fill=r.choice([(96,122,92),(212,158,72),(80,104,142),(70,62,56)]))
    board('sign_pass_map',(72,58,48),pass_map,(46,36,30));board('sign_budget',(58,66,74),columns,(40,34,30));board('sign_rota',(66,76,86),rota,(40,34,30))
    silver=(188,196,206)
    def emblem(d):
        d.polygon([(5,3),(26,3),(26,17),(16,29),(5,17)],fill=silver,outline=(120,130,146));d.polygon([(6,17),(12,7),(16,15),(20,7),(25,17),(16,28)],fill=(50,60,82));d.rectangle((14,17,17,23),fill=AMBER)
    def watch(d):
        d.polygon([(16,4),(23,9),(9,9)],fill=BONE);d.rectangle((11,9,21,17),fill=AMBER);d.rectangle((15,9,16,17),fill=(120,78,40));d.rectangle((9,17,23,19),fill=BONE);d.rectangle((13,20,19,28),fill=silver)
    def relief(d):
        d.polygon([(16,26),(5,14),(8,8),(16,12),(24,8),(27,14)],fill=(196,76,72));d.rectangle((14,11,17,21),fill=BONE);d.rectangle((11,14,20,17),fill=BONE)
    def works(d):
        for y in (20,25):
            for x in range(4+(y%2)*3,28,8):d.rectangle((x,y,x+6,y+3),fill=silver)
        d.line((9,17,22,5),fill=(156,112,70),width=2);d.rectangle((18,2,26,7),fill=(150,158,168))
    def stores(d):
        d.polygon([(7,12),(24,12),(27,26),(4,26)],fill=(204,176,120));d.rectangle((10,7,21,12),fill=(188,158,104));d.line((9,12,22,12),fill=WINE,width=2)
        for x in (12,16,20):d.line((x,16,x-1,23),fill=(156,126,76))
    def hearth(d):
        d.polygon([(3,15),(16,3),(28,15)],fill=(96,110,134),outline=BONE);d.rectangle((7,15,24,28),fill=(94,66,52));d.ellipse((11,17,20,28),fill=(216,104,48));d.ellipse((13,21,18,28),fill=(255,214,120))
    def goat(d):
        d.ellipse((7,13,22,23),fill=BONE);d.rectangle((9,21,11,28),fill=BONE);d.rectangle((18,21,20,28),fill=BONE);d.ellipse((19,8,27,15),fill=BONE);d.arc((17,2,25,12),180,320,fill=(180,150,110),width=2);d.point((24,11),fill=(40,40,40));d.line((25,15,24,18),fill=BONE)
    signs={'pass_watch':('Pass Watch',(50,66,96),watch,'lantern'),'relief':('Relief Service',(222,212,190),relief,'red_dye'),'works':('Works Service',(66,70,76),works,'brick'),
        'stores':('Pass Stores',(88,66,50),stores,'wheat'),'refuge':('Open Refuge',(58,50,58),hearth,'campfire'),'stone_fold':('Stone Fold',(84,104,78),goat,'milk_bucket')}
    board('sign_serevan',(48,60,86),emblem,BRONZE)
    for k,(n,bg,fn,_) in signs.items():board('sign_'+k,bg,fn,(66,52,44))

    def cube(id,label,t,recipe,count=4,wood=False,light=0):add(id,label,[B(0,0,0,16,16,16,t)],recipe,count=count,wood=wood,light=light)
    def slope(id,label,t,of,wood=False):add(id,label,[B(0,0,0,16,8,16,t),B(0,8,0,16,16,8,t)],[E+of]*3,count=4,wood=wood,rotate=True)
    def ridge(id,label,t,of):add(id,label,[B(0,0,0,16,8,16,t),B(4,8,0,12,12,16,t),B(6,12,0,10,14,16,'pass_iron')],[E+of]*2,count=3,rotate=True)
    cube('pass_stone','Pass Stone','pass_stone',[M+'cobbled_deepslate',M+'cobbled_deepslate',M+'blue_dye'])
    cube('old_pass_stone','Old Pass Stone','pass_stone_old',[E+'pass_stone',M+'vine'],1)
    cube('mended_pass_stone','Mended Pass Stone','pass_stone_mended',[E+'pass_stone',E+'pass_stone',M+'clay_ball'],2)
    cube('hewn_pass_stone','Hewn Pass Stone','pass_hewn',[E+'pass_stone']*4)
    cube('shield_stone','Stone of the Held Pass','held_shield',[E+'hewn_pass_stone',M+'iron_ingot',M+'yellow_dye'],1)
    slope('pass_stone_steps','Pass Stone Steps','pass_stone','pass_stone')
    add('pass_battlement','Pass Battlement',[B(0,0,0,16,6,16,'pass_stone'),B(0,6,0,10,15,16,'pass_stone'),B(0,15,0,10,16,16,'pass_hewn')],[E+'pass_stone']*2+[M+'cobbled_deepslate_wall'],count=2,rotate=True)
    add('pass_buttress','Pass Buttress',[B(2,0,0,14,16,16,'pass_stone_old'),B(3,0,0,13,9,16,'pass_stone')],[E+'old_pass_stone',E+'pass_stone'],count=2,rotate=True)
    for k,n in (('night','Night-Blue'),('plum','Plum'),('snowy','Snow-Covered')):
        cube(k+'_slates',n+' Slates',k+'_slates',[M+'deepslate_tiles',M+'deepslate_tiles',{'night':M+'blue_dye','plum':M+'purple_dye','snowy':M+'snowball'}[k]],2);slope(k+'_slate_slope',n+' Slate Slope',k+'_slates',k+'_slates');ridge(k+'_slate_ridge',n+' Slate Ridge',k+'_slates',k+'_slates')
    cube('gallery_pine','Gallery Pine','gallery_pine',[M+'spruce_planks',M+'spruce_planks',M+'spruce_log'],2,True)
    cube('wine_boards','Wine-Red Boards','wine_boards',[M+'spruce_planks',M+'spruce_planks',M+'red_dye'],2,True)
    cube('night_boards','Night-Blue Boards','night_boards',[M+'spruce_planks',M+'spruce_planks',M+'blue_dye'],2,True)
    cube('painted_beam','Painted House Beam','painted_beam',[M+'spruce_log',M+'red_dye',M+'yellow_dye'],2,True)
    cube('hearth_plaster','Hearth Plaster','hearth_plaster',[M+'clay_ball',M+'sand',M+'orange_dye'],3)
    cube('pine_framed_plaster','Pine-Framed Plaster','pine_panel',[E+'hearth_plaster',M+'spruce_planks'],2,True)
    cube('pine_crossed_plaster','Cross-Braced Plaster','pine_panel_cross',[E+'hearth_plaster',M+'spruce_planks',M+'stick'],2,True)
    cube('stitched_plaster','Plaster with a Stitched Star','pine_panel_stitched',[E+'pine_framed_plaster',M+'red_dye',M+'blue_dye'],1,True)
    cube('court_flagstones','Court Flagstones','court_flags',[M+'stone',M+'stone',M+'gravel'])
    cube('pass_cobbles','Pass Cobbles','pass_cobbles',[M+'cobbled_deepslate',M+'gravel',M+'dirt'])
    cube('hearth_brick','Hearth Brick','hearth_brick',[M+'brick',M+'brick',M+'charcoal'],2)
    cube('refuge_window','Refuge Window','refuge_window',[M+'glass',M+'spruce_planks',M+'torch'],2,True,11)
    for k,n,c in (('wine','Wine-Red','red'),('night','Night-Blue','blue')):add(k+'_thick_shutters','Thick '+n+' Shutters',[B(0,0,12,4,16,16,'thick_shutter_'+k),B(12,0,12,16,16,16,'thick_shutter_'+k)],[M+'spruce_trapdoor',M+'spruce_trapdoor',M+c+'_dye'],count=2,wood=True,rotate=True)
    add('gate_leaf','Leaf of the Held Gate',[B(0,0,6,16,16,10,'gallery_pine'),B(0,2,5,16,4,11,'pass_iron'),B(0,11,5,16,13,11,'pass_iron')],[M+'spruce_planks',M+'spruce_planks',M+'iron_ingot'],count=3,wood=True,rotate=True)
    add('gallery_rail','Gallery Rail',[B(0,12,6,16,15,10,'painted_beam'),B(0,0,7,16,2,9,'gallery_pine')]+[B(x,2,7,x+2,12,9,'gallery_pine') for x in (1,5,9,13)],[M+'spruce_planks',M+'stick',M+'stick'],count=3,wood=True,rotate=True)
    # Light that is left on for whoever comes.
    lamp=lambda y:[B(5,y+1,5,11,y+8,11,'amber_glow')]+[B(x,y,z,x+1,y+9,z+1,'pass_iron') for x in (4,11) for z in (4,11)]+[B(4,y,4,12,y+1,12,'pass_iron'),B(4,y+9,4,12,y+10,12,'pass_iron'),B(6,y+10,6,10,y+12,10,'pass_iron')]
    add('refuge_lantern','Refuge Lantern',[B(6,0,6,10,2,10,'pass_iron')]+lamp(2),[M+'lantern',M+'iron_nugget',M+'yellow_dye'],light=15)
    add('hanging_refuge_lantern','Hanging Refuge Lantern',[B(7,13,7,9,16,9,'pass_iron')]+lamp(1),[M+'lantern',M+'iron_nugget',M+'orange_dye'],light=15)
    add('wall_refuge_lantern','Refuge Lantern on a Bracket',[B(6,2,15,10,14,16,'pass_iron'),B(7,11,7,9,13,15,'pass_iron'),B(5,3,5,11,10,11,'amber_glow'),B(4,10,4,12,11,12,'pass_iron'),B(4,2,4,12,3,12,'pass_iron')],[E+'hanging_refuge_lantern',M+'iron_nugget'],light=15,rotate=True)
    add('signal_brazier','Signal Brazier',[B(3,0,3,13,2,13,'pass_iron'),B(6,2,6,10,7,10,'pass_iron'),B(2,7,2,14,9,14,'pass_iron'),B(1,9,1,15,12,3,'pass_iron'),B(1,9,13,15,12,15,'pass_iron'),B(1,9,3,3,12,13,'pass_iron'),B(13,9,3,15,12,13,'pass_iron'),B(3,9,3,13,13,13,'embers'),B(5,13,5,11,16,11,'amber_glow')],[M+'iron_ingot',M+'iron_ingot',M+'campfire'],light=15)
    add('memory_lamp','Memory Lamp',[B(4,0,4,12,2,12,'pass_hewn'),B(6,2,6,10,6,10,'amber_glow'),B(5,6,5,11,7,11,'pass_iron')],[E+'hewn_pass_stone',M+'candle'],count=2,light=9)
    # The garden of cairns.
    add('cairn','Cairn',[B(2,0,2,14,4,14,'pass_stone_old'),B(3,4,4,13,7,13,'pass_stone'),B(5,7,4,12,10,11,'pass_stone_old'),B(6,10,6,11,13,10,'pass_hewn'),B(7,13,7,9,15,9,'pass_stone')],[M+'cobbled_deepslate',M+'cobblestone',M+'andesite'],count=2)
    add('remembrance_stone','Name Stone',[B(3,0,6,13,13,10,'pass_hewn'),B(4,13,6,12,15,10,'pass_hewn'),B(5,5,5,11,6,6,'pass_stone_old'),B(5,8,5,11,9,6,'pass_stone_old'),B(6,11,5,10,12,6,'amber_glow')],[E+'hewn_pass_stone',M+'feather'],count=2,rotate=True)
    add('winter_flower_box','Box of Winter Flowers',[B(0,0,3,16,6,13,'gallery_pine'),B(1,6,4,15,7,12,'soil')]+[p for x,z,t in ((2,5,'sheepskin'),(6,8,'quilt_night'),(10,5,'sheepskin'),(13,9,'thick_shutter_wine')) for p in (B(x,7,z,x+1,10,z+1,'greens'),B(x-1,10,z-1,x+2,12,z+2,t))],[M+'spruce_planks',M+'dirt',M+'lily_of_the_valley'],count=2,wood=True,rotate=True)
    # What carries people home.
    add('rescue_sled','Rescue Sled',[B(1,3,0,15,5,16,'gallery_pine'),B(1,0,0,3,2,16,'pass_iron'),B(13,0,0,15,2,16,'pass_iron'),B(1,2,3,15,3,5,'gallery_pine'),B(1,2,11,15,3,13,'gallery_pine'),B(3,5,1,13,8,14,'quilt_wine'),B(4,8,1,12,10,5,'sheepskin')],[M+'spruce_planks',M+'iron_nugget',M+'red_wool'],wood=True,rotate=True)
    add('stretcher_rack','Stretchers on a Wall',[B(1,0,13,3,16,15,'gallery_pine'),B(13,0,13,15,16,15,'gallery_pine'),B(3,2,13,13,14,14,'sailcloth'),B(0,12,14,16,13,16,'pass_iron')],[M+'stick',M+'stick',M+'white_wool',M+'iron_nugget'],count=2,wood=True,rotate=True)
    add('snowshoes','Snowshoes on a Wall',[B(1,3,14,7,14,15,'straw_skep'),B(9,2,14,15,13,15,'straw_skep'),B(2,5,13,6,12,14,'sheepskin'),B(10,4,13,14,11,14,'sheepskin'),B(0,14,14,16,16,16,'gallery_pine')],[M+'stick',M+'stick',M+'string',M+'leather',M+'snowball'],count=2,wood=True,rotate=True)
    add('drying_boots','Boots Put Out to Dry',[B(0,0,8,16,2,16,'gallery_pine'),B(0,8,8,16,9,16,'gallery_pine'),B(0,2,14,16,16,16,'gallery_pine')]+[p for x,y in ((1,2),(6,2),(11,2),(3,9),(9,9)) for p in (B(x,y,9,x+3,y+2,14,'leather'),B(x,y+2,12,x+3,y+5,14,'leather'))],[M+'leather',M+'leather',M+'spruce_slab'],count=2,wood=True,rotate=True)
    add('cloak_hooks','Cloaks on Hooks',[B(0,14,14,16,16,16,'painted_beam'),B(1,1,12,7,14,15,'thick_shutter_night'),B(9,2,12,15,14,15,'quilt_wine'),B(1,11,11,7,14,15,'sheepskin'),B(9,11,11,15,14,15,'sheepskin')],[M+'blue_wool',M+'red_wool',M+'stick'],count=2,wood=True,rotate=True)
    add('rope_and_hook','Rope and Hook',[B(2,2,13,14,14,16,'gallery_pine'),B(4,4,11,12,6,13,'rope_wound'),B(4,10,11,12,12,13,'rope_wound'),B(4,6,11,6,10,13,'rope_wound'),B(10,6,11,12,10,13,'rope_wound'),B(7,1,11,9,8,12,'pass_iron')],[M+'lead',M+'iron_nugget',M+'spruce_planks'],count=2,wood=True,rotate=True)
    add('shovel_rack','Snow Shovels',[B(0,13,14,16,15,16,'gallery_pine')]+[p for x in (2,7,12) for p in (B(x,6,13,x+1,16,14,'cedar'),B(x-1,0,13,x+3,6,14,'pass_iron'))],[M+'stick',M+'stick',M+'iron_ingot',M+'spruce_slab'],count=2,wood=True,rotate=True)
    add('practice_post','Practice Post',[B(7,0,7,9,14,9,'gallery_pine'),B(4,5,5,12,12,11,'straw_skep'),B(1,9,7,15,11,9,'gallery_pine'),B(5,12,6,11,16,10,'sheepskin'),B(3,0,3,13,1,13,'gallery_pine')],[M+'hay_block',M+'stick',M+'white_wool'],wood=True,rotate=True)
    # The larder and the fire.
    add('broth_kettle','Kettle of Shelter Broth',[B(1,0,1,3,14,3,'pass_iron'),B(13,0,13,15,14,15,'pass_iron'),B(13,0,1,15,14,3,'pass_iron'),B(1,0,13,3,14,15,'pass_iron'),B(1,14,1,15,15,15,'pass_iron'),B(3,3,3,13,11,13,'pass_iron'),B(4,11,4,12,12,12,'hearth_plaster'),B(5,0,5,11,2,11,'embers')],[M+'cauldron',M+'campfire',M+'carrot'],light=8)
    add('ration_shelf','Shelf of Counted Rations',[B(0,0,8,16,16,16,'gallery_pine'),B(0,1,5,16,2,8,'cedar'),B(0,8,5,16,9,8,'cedar')]+[B(x,2,4,x+4,7,8,t) for x,t in ((1,'sailcloth'),(6,'crate_boards'),(11,'sailcloth'))]+[B(x,9,4,x+4,13,8,t) for x,t in ((1,'loaves'),(6,'sailcloth'),(11,'loaves'))],[M+'bread',M+'spruce_planks',M+'white_wool'],count=2,wood=True,rotate=True)
    add('winter_parcels','Winter Parcels',[B(0,0,2,8,6,14,'quilt_night'),B(8,0,1,16,5,12,'sailcloth'),B(3,6,3,12,11,12,'quilt_wine'),B(6,11,6,9,13,9,'rope_wound'),B(11,5,3,13,6,10,'rope_wound')],[M+'red_wool',M+'bread',M+'string'],count=2,wood=True,rotate=True)
    add('grain_bin','Grain Bin',[B(0,0,0,16,11,16,'gallery_pine'),B(1,11,1,15,12,15,'dry_hay'),B(0,11,12,16,14,16,'gallery_pine'),B(6,6,15,10,9,16,'pass_iron')],[M+'spruce_planks',M+'wheat',M+'wheat',M+'iron_nugget'],count=2,wood=True,rotate=True)
    add('firewood_rack','Firewood Rack',[B(1,1,2,15,15,14,'firewood_ends'),B(0,0,1,1,16,15,'gallery_pine'),B(15,0,1,16,16,15,'gallery_pine'),B(1,0,2,15,1,14,'gallery_pine')],[M+'spruce_log',M+'spruce_log',M+'stick'],count=2,wood=True,rotate=True)
    add('cheese_rack','Goat Cheese Rack',[B(0,0,8,1,16,16,'cedar'),B(15,0,8,16,16,16,'cedar'),B(0,1,8,16,2,16,'cedar'),B(0,8,8,16,9,16,'cedar')]+[B(x,y,9,x+5,y+3,14,'sheepskin') for x,y in ((2,2),(9,2),(2,9),(9,9))]+[B(3,5,9,6,7,13,'hearth_plaster')],[M+'milk_bucket',M+'spruce_slab',M+'stick'],count=2,wood=True,rotate=True)
    add('cold_frame','Cold Frame',[B(0,0,0,16,5,16,'gallery_pine'),B(1,5,1,15,6,15,'soil')]+[B(x,6,z,x+3,9,z+3,'greens') for x,z in ((2,2),(7,4),(11,2),(3,10),(8,10),(12,9))]+[B(0,10,0,1,11,16,'cedar'),B(15,10,0,16,11,16,'cedar'),B(1,10,0,15,11,1,'cedar'),B(1,10,15,15,11,16,'cedar'),B(7,10,1,9,11,15,'cedar'),B(0,5,0,1,10,1,'cedar'),B(15,5,0,16,10,1,'cedar'),B(0,5,15,1,10,16,'cedar'),B(15,5,15,16,10,16,'cedar')],[M+'spruce_slab',M+'glass',M+'dirt'],count=2,wood=True)
    add('hay_rack','Hay Rack',[B(0,0,12,2,14,16,'cedar'),B(14,0,12,16,14,16,'cedar'),B(0,4,8,16,5,14,'cedar'),B(1,5,9,15,13,15,'dry_hay')]+[B(x,5,8,x+1,13,9,'cedar') for x in (3,7,11)],[M+'wheat',M+'wheat',M+'stick',M+'stick'],count=2,wood=True,rotate=True)
    # Rooms that people live in.
    add('quilt_stack','Stack of Quilts',[B(1,0,2,15,3,14,'quilt_night'),B(2,3,2,15,6,14,'quilt_wine'),B(1,6,3,14,9,14,'sheepskin'),B(2,9,3,14,12,13,'quilt_night')],[M+'blue_wool',M+'red_wool',M+'white_wool'],count=2,wood=True,rotate=True)
    for k,n,c in (('wine','Wine-Red','red'),('night','Night-Blue','blue')):add(k+'_wall_quilt',n+' Wall Quilt',[B(0,14,14,16,16,16,'cedar'),B(1,0,15,15,14,16,'quilt_'+k)],[M+c+'_wool',M+c+'_wool',M+'string'],count=2,wood=True,rotate=True)
    add('toy_shelf','Shelf of Wooden Toys',[B(0,0,10,16,1,16,'night_boards'),B(0,8,10,16,9,16,'night_boards'),B(0,0,15,16,16,16,'gallery_pine'),B(1,1,11,5,5,14,'wine_boards'),B(7,1,11,9,6,13,'cedar'),B(11,1,11,15,4,14,'dry_hay'),B(2,9,11,8,11,14,'cedar'),B(3,11,12,5,14,13,'sailcloth'),B(11,9,11,14,14,14,'sheepskin')],[M+'spruce_slab',M+'stick',M+'red_dye',M+'yellow_dye'],count=2,wood=True,rotate=True)
    add('key_rack','Rack of Keys',[B(1,5,14,15,13,16,'gallery_pine')]+[p for x in (2,5,8,11) for p in (B(x,9,13,x+2,11,14,'ring_bronze'),B(x,5+x%3,13,x+1,9,14,'ring_bronze'))],[M+'copper_ingot',M+'spruce_slab',M+'iron_nugget'],count=2,wood=True,rotate=True)
    add('petition_box','Petition Box',[B(3,0,4,13,9,12,'wine_boards'),B(2,9,3,14,11,13,'gallery_pine'),B(5,11,7,11,12,9,'pass_iron'),B(6,4,3,10,7,4,'cream_daub')],[M+'spruce_planks',M+'paper',M+'red_dye'],wood=True,rotate=True)
    for k,n,t,r in (('shelter_map','Map of the Shelters','sign_pass_map',[M+'map',M+'spruce_planks']),('budget_board','Board of What Things Cost','sign_budget',[M+'paper',M+'spruce_planks',M+'black_dye']),('duty_board','Duty Board','sign_rota',[M+'paper',M+'spruce_planks',M+'blue_dye'])):
        add(k,n,[B(0,0,13,16,16,16,'gallery_pine'),B(1,1,12,15,15,13,t),B(0,15,11,16,16,13,'painted_beam')],r,count=2,wood=True,rotate=True)
    add('wine_awning','Wine-Red Awning',[B(0,12,0,16,14,16,'quilt_wine'),B(0,8,0,16,12,1,'quilt_wine'),B(0,11,15,16,12,16,'cedar')],[M+'red_wool',M+'yellow_wool',M+'spruce_slab'],count=2,wood=True,rotate=True)
    add('serevan_banner','Banner of the Held Pass',[B(0,14,14,16,16,16,'pass_iron'),B(1,0,14,15,14,15,'sign_serevan')],[M+'white_wool',M+'blue_dye',M+'iron_ingot'],count=2,wood=True,rotate=True)
    for k,(n,_,_,item) in signs.items():
        add('sign_'+k,'Sign of the '+n,[B(0,14,7,16,16,9,'gallery_pine'),B(3,12,7,4,14,9,'pass_iron'),B(12,12,7,13,14,9,'pass_iron'),B(2,0,7,14,12,9,'sign_'+k)],[M+'spruce_slab',M+item],count=2,wood=True,rotate=True)
