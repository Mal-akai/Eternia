"""Veyr's civic decoration set. Original pixel motifs and one-block geometry.
Called from generate_architecture.py so item models, collisions, tags, loot and recipes share one source.
All props are decorative (no extra inventory, food, weapon, vote, or seat mechanics).
"""
from PIL import Image, ImageDraw

HOUSE_ART = {
 'hearth': ((129,68,34),(246,209,117),'yellow'),
 'arch': ((35,98,101),(231,221,191),'cyan'),
 'measure': ((83,60,35),(241,192,83),'orange'),
 'lantern': ((49,44,91),(224,213,183),'purple'),
 'mercy': ((126,61,77),(239,226,217),'pink'),
 'bastion': ((47,67,94),(198,218,225),'light_blue'),
 'anvil': ((111,54,37),(215,210,199),'red'),
 'horizon': ((35,99,76),(226,198,113),'lime'),
}

def add_props(add, B, noise, M, E, TEX, textures):
    def tex(name, base, fn):
        im=noise(name,base,3); d=ImageDraw.Draw(im); fn(d)
        textures[name]=im; im.save(TEX/(name+'.png'))
    def lines(d, rows, c):
        for y in rows:d.line((0,y,31,y),fill=c)
    tex('civic_copper',(153,87,55),lambda d:(lines(d,[1,15,30],(96,57,41)),lines(d,[2,16],(201,127,76))))
    tex('civic_iron',(92,94,95),lambda d:(lines(d,[1,30],(51,59,61)),lines(d,[2,29],(159,166,163))))
    tex('civic_linen',(224,210,175),lambda d:(lines(d,[2,15,29],(190,175,141)),lines(d,[3,16],(239,228,200))))
    tex('civic_porcelain',(220,224,206),lambda d:(lines(d,[2,3,28,29],(48,116,125)),d.line((0,5,31,5),fill=(128,178,175))))
    tex('civic_paper',(213,191,145),lambda d:[d.line((5,y,26-(y%4),y),fill=(112,91,64)) for y in (6,9,12,18,21,24)])
    tex('civic_blueprint',(62,91,118),lambda d:[d.line((0,i,31,i),fill=(81,122,145)) or d.line((i,0,i,31),fill=(81,122,145)) for i in range(0,32,4)])
    # Strong, simple architectural plan on top of the checked drafting paper.
    d=ImageDraw.Draw(textures['civic_blueprint']); d.rectangle((7,7,23,24),outline=(212,224,208),width=2); d.line((15,8,15,20),fill=(212,224,208)); d.line((7,16,22,16),fill=(212,224,208)); textures['civic_blueprint'].save(TEX/'civic_blueprint.png')
    tex('civic_wicker',(150,102,57),lambda d:[d.line((x,y,x+3,y),fill=(205,157,91),width=2) for y in range(0,32,4) for x in range(y%8-4,32,8)])
    tex('civic_mirror',(117,158,170),lambda d:(d.polygon([(2,0),(9,0),(31,22),(31,29)],fill=(170,204,202)),d.line((0,31,31,0),fill=(218,235,216)),d.rectangle((0,0,31,31),outline=(81,111,127),width=2)))
    tex('civic_map',(202,190,151),lambda d:(d.polygon([(0,0),(18,0),(21,8),(14,14),(24,22),(19,31),(0,31)],fill=(132,151,104)),d.line([(4,2),(12,11),(9,18),(21,26),(29,30)],fill=(77,128,150),width=2),d.line([(2,20),(9,18),(12,11),(22,5)],fill=(125,78,49),width=1),d.ellipse((9,9,13,13),fill=(187,130,47))))
    tex('civic_woodfront',(120,77,46),lambda d:(d.rectangle((2,3,29,28),outline=(74,45,29),width=2),d.rectangle((4,5,27,26),outline=(163,112,62)),d.rectangle((13,14,19,17),fill=(198,161,77))))
    tex('civic_herbs',(89,117,57),lambda d:[d.line([(x,31),(x+2,20),(x+5,10),(x+4,2)],fill=(c,c+24,50),width=2) for x,c in [(1,86),(8,109),(15,75),(22,97)]])
    tex('civic_rope',(171,130,79),lambda d:[d.line([(0,y),(8,y-3),(16,y),(24,y-3),(31,y)],fill=(102,74,45)) for y in range(0,35,4)])
    tex('civic_redcloth',(136,46,51),lambda d:lines(d,[1,4,27,30],(202,148,74)))
    tex('civic_bookcover',(97,59,50),lambda d:(d.rectangle((2,2,29,29),outline=(202,148,74),width=2),d.line((9,9,23,9),fill=(214,170,92),width=2),d.line((10,13,22,13),fill=(174,129,68))))
    def legs(x1,x2,z1,z2,h=9,t='cedar'):
        return [B(x,0,z,x+2,h,z+2,t) for x in (x1,x2) for z in (z1,z2)]
    def rim(x,y,z,X,Y,Z,t='civic_copper'):
        return [B(x,y,z,X,Y,z+1,t),B(x,y,Z-1,X,Y,Z,t),B(x,y,z+1,x+1,Y,Z-1,t),B(X-1,y,z+1,X,Y,Z-1,t)]
    def p(id,label,boxes,r,wood=False,rot=True,light=0,count=1):
        add(id,label,boxes,r,count=count,wood=wood,rotate=rot,light=light)
    # Homes: no duplicates of cedar table, bench, settee, stool, shelf, books, or rugs.
    p('cedar_wardrobe','Panelled Cedar Wardrobe',[B(1,0,3,15,15,15,'cedar'),B(2,1,1,8,14,3,'civic_woodfront'),B(8,1,1,14,14,3,'civic_woodfront'),B(0,14,2,16,16,16,'cedar'),B(6,6,0,7,9,2,'bronze'),B(9,6,0,10,9,2,'bronze')],[M+'spruce_planks']*5+[M+'copper_ingot'],True)
    p('cedar_drawer_cabinet','Cedar Drawer Cabinet',[B(2,2,3,14,12,15,'cedar'),B(1,12,2,15,14,16,'cedar'),B(2,2,1,14,6,3,'civic_woodfront'),B(2,7,1,14,11,3,'civic_woodfront')]+legs(3,11,4,12,2),[M+'spruce_planks']*3+[M+'copper_ingot',M+'spruce_slab'],True)
    p('writing_desk','Writing Desk',[B(0,10,1,16,12,15,'cedar'),B(1,5,2,5,10,14,'cedar'),B(2,6,0,5,9,2,'civic_woodfront'),B(11,10,3,15,13,9,'civic_paper'),B(6,12,8,8,14,10,'civic_iron')]+legs(1,13,2,12,10),[M+'spruce_planks']*3+[M+'paper',M+'feather'],True)
    p('porcelain_washstand','Porcelain Washstand',[B(2,0,3,14,8,13,'cedar'),B(1,8,2,15,11,14,'cedar'),B(3,11,4,13,12,12,'civic_porcelain')]+rim(2,11,3,14,14,13,'civic_porcelain'),[M+'spruce_planks']*2+[M+'brick',M+'white_dye'],True)
    p('bronze_wall_mirror','Bronze Wall Mirror',[B(2,2,13,14,14,16,'bronze'),B(3,3,12,13,13,14,'civic_mirror')],[M+'glass_pane',M+'copper_ingot',M+'iron_nugget'])
    p('folded_linen','Folded Linen',[B(2,0,3,14,2,13,'civic_linen'),B(3,2,4,13,4,12,'civic_redcloth'),B(4,4,3,12,6,13,'civic_linen')],[M+'white_wool',M+'white_carpet'],True,False, count=2)
    p('linen_privacy_screen','Linen Privacy Screen',[B(1,0,5,3,16,8,'cedar'),B(13,0,8,15,16,11,'cedar'),B(2,2,6,8,14,7,'civic_linen'),B(8,2,8,14,14,9,'civic_linen'),B(2,14,6,14,16,10,'cedar')],[M+'spruce_planks',M+'white_wool']*2+[M+'string'],True)
    p('linen_curtain','Linen Curtain',[B(0,14,13,16,16,15,'bronze'),B(1,0,13,6,14,15,'civic_linen'),B(10,0,13,15,14,15,'civic_linen'),B(1,6,12,6,7,13,'civic_redcloth'),B(10,6,12,15,7,13,'civic_redcloth')],[M+'white_wool',M+'string',M+'red_dye'],True)
    # Kitchens and market.
    p('copper_cookpot','Copper Cookpot',[B(4,0,4,12,2,12,'civic_copper'),B(3,2,3,13,8,13,'civic_copper')]+rim(2,7,2,14,10,14)+[B(0,5,5,3,7,11,'civic_iron'),B(13,5,5,16,7,11,'civic_iron')],[M+'copper_ingot']*3+[M+'iron_nugget'],False,False)
    p('copper_pan','Copper Frying Pan',[B(4,0,4,14,1,14,'civic_iron')]+rim(3,1,3,15,3,15)+[B(0,1,8,4,2,10,'cedar')],[M+'copper_ingot']*2+[M+'stick'],False)
    p('kitchen_pot_rack','Hanging Copper Utensils',[B(0,14,12,16,16,15,'cedar'),B(2,9,12,3,14,13,'civic_iron'),B(1,4,10,6,9,15,'civic_copper'),B(9,6,12,10,14,13,'civic_iron'),B(8,3,10,14,6,15,'civic_copper')],[M+'copper_ingot',M+'spruce_slab',M+'iron_nugget',M+'iron_bars'],True)
    p('ceramic_plate_stack','Stacked Ceramic Plates',[B(3,0,3,13,1,13,'civic_porcelain'),B(4,1,4,12,2,12,'civic_porcelain'),B(3,2,3,13,3,13,'civic_porcelain'),B(4,3,4,12,4,12,'civic_porcelain')],[M+'brick']*2+[M+'cyan_dye'],False,False,count=2)
    p('cutting_board','Kitchen Cutting Board',[B(2,0,3,13,1,13,'cedar'),B(13,0,7,16,1,9,'cedar'),B(5,1,6,10,2,8,'civic_iron'),B(10,1,6,13,2,8,'cedar')],[M+'spruce_slab',M+'iron_nugget'],True)
    p('hanging_herb_bundle','Hanging Kitchen Herbs',[B(4,14,8,12,16,11,'cedar'),B(7,10,9,9,14,10,'civic_rope'),B(4,4,7,12,10,12,'civic_herbs'),B(5,1,8,11,4,11,'civic_herbs')],[M+'string',M+'fern',M+'wheat'],True)
    p('wicker_basket','Empty Wicker Basket',[B(3,0,3,13,2,13,'civic_wicker')]+rim(2,2,2,14,8,14,'civic_wicker')+[B(7,8,2,9,13,4,'civic_wicker'),B(7,8,12,9,13,14,'civic_wicker'),B(7,12,3,9,14,13,'civic_wicker')],[M+'wheat',M+'string',M+'stick'],True)
    p('spice_jar_tray','Spice Jar Tray',[B(1,0,2,15,1,14,'cedar'),B(2,1,3,6,6,7,'clay'),B(2,6,3,6,7,7,'cedar'),B(9,1,3,13,5,7,'civic_porcelain'),B(9,5,3,13,6,7,'cedar'),B(6,1,9,10,7,13,'civic_porcelain'),B(6,7,9,10,8,13,'cedar')],[M+'brick',M+'glass_bottle',M+'spruce_slab'],True)
    p('merchant_balance','Merchant Balance Scales',[B(4,0,4,12,2,12,'bronze'),B(7,2,7,9,15,9,'bronze'),B(1,12,7,15,13,9,'bronze'),B(2,7,7,3,12,8,'civic_iron'),B(13,7,7,14,12,8,'civic_iron'),B(0,5,5,6,7,11,'civic_copper'),B(10,5,5,16,7,11,'civic_copper')],[M+'copper_ingot']*2+[M+'iron_bars',M+'gold_nugget'],False)
    p('harbour_rope_coil','Harbour Rope Coil',[B(2,0,2,14,2,14,'civic_rope')]+rim(3,2,3,13,4,13,'civic_rope')+rim(5,4,5,11,6,11,'civic_rope')+[B(10,0,9,16,1,11,'civic_rope')],[M+'string']*4+[M+'lead'],True,False)
    # Practical displays and institutional rooms. Existing royal throne, lamps and banners stay.
    p('charter_lectern','Charter Lectern',[B(3,0,3,13,2,13,'cedar'),B(7,2,7,9,10,9,'cedar'),B(2,10,3,14,12,13,'cedar'),B(3,12,4,13,13,8,'civic_paper'),B(3,12,8,13,15,12,'civic_bookcover')],[M+'spruce_planks']*2+[M+'paper',M+'book'],True)
    p('civic_noticeboard','Public Noticeboard',[B(1,0,12,3,16,14,'cedar'),B(13,0,12,15,16,14,'cedar'),B(0,4,13,16,15,15,'cedar'),B(2,5,12,14,14,13,'civic_paper')],[M+'spruce_planks']*2+[M+'paper']*2,True)
    p('cartographers_table','Cartographer’s Map Table',[B(0,10,0,16,12,16,'cedar'),B(1,12,1,15,13,15,'civic_map'),B(12,13,2,14,14,4,'bronze')]+legs(1,13,1,13,10),[M+'spruce_planks']*3+[M+'map'],True)
    p('architects_drafting_table','Architect’s Drafting Table',[B(0,10,1,16,12,15,'cedar'),B(1,12,2,15,13,14,'civic_blueprint'),B(5,13,8,10,16,12,'fluted'),B(4,13,3,12,14,5,'limestone')]+legs(1,13,2,12,10),[M+'spruce_planks']*3+[M+'paper',M+'blue_dye',M+'calcite'],True)
    p('physicians_tray','Physician’s Instrument Tray',[B(1,0,3,15,1,13,'cedar'),B(2,1,4,5,6,7,'civic_porcelain'),B(3,6,5,4,7,6,'bronze'),B(7,1,4,11,3,8,'civic_linen'),B(11,1,9,14,2,10,'civic_iron'),B(3,1,10,8,2,11,'civic_iron')],[M+'glass_bottle',M+'white_wool',M+'iron_nugget',M+'spruce_slab'],True)
    p('smith_tool_rack','Smith’s Tool Rack',[B(1,0,12,3,16,15,'cedar'),B(13,0,12,15,16,15,'cedar'),B(0,10,12,16,12,15,'cedar'),B(3,3,10,4,13,12,'cedar'),B(1,12,9,6,15,12,'civic_iron'),B(9,4,10,10,12,12,'cedar'),B(8,11,9,12,13,12,'civic_iron')],[M+'spruce_planks',M+'stick',M+'iron_ingot'],True)
    p('bastion_weapon_display','Bastion Weapon Display',[B(0,0,12,16,2,16,'cedar'),B(1,2,13,3,16,15,'cedar'),B(13,2,13,15,16,15,'cedar'),B(2,12,12,14,14,15,'cedar'),B(4,2,11,5,14,13,'civic_iron'),B(3,5,10,6,7,13,'bronze'),B(11,2,11,12,14,13,'civic_iron'),B(10,5,10,13,7,13,'bronze')],[M+'spruce_planks']*2+[M+'iron_sword'],True)
    p('council_chair','Carved Council Chair',[B(3,7,3,13,9,13,'cedar'),B(4,9,4,12,10,12,'civic_linen'),B(3,9,11,13,15,13,'cedar'),B(4,10,10,12,14,11,'civic_redcloth')]+legs(4,10,4,10,7),[M+'spruce_planks']*2+[M+'white_wool',M+'gold_nugget'],True)
    p('memorial_plinth','Marble Memorial Plinth',[B(0,0,0,16,3,16,'marble'),B(2,3,2,14,12,14,'limestone'),B(1,12,1,15,15,15,'marble'),B(4,5,1,12,10,2,'gold')],[E+'royal_marble',E+'veyr_limestone',M+'gold_nugget'])
    p('royal_chandelier','Bronze Branch Chandelier',[B(7,8,7,9,16,9,'bronze'),B(2,7,7,14,9,9,'bronze'),B(7,7,2,9,9,14,'bronze')]+[B(x,5,z,x+3,7,z+3,'bronze') for x,z in [(1,7),(12,7),(7,1),(7,12)]]+[B(x+1,7,z+1,x+2,10,z+2,'embers') for x,z in [(1,7),(12,7),(7,1),(7,12)]],[M+'copper_ingot']*3+[M+'lantern']*2,False,False,light=14)
    p('ceremonial_display_case','Ceremonial Display Case',[B(1,0,1,15,3,15,'marble'),B(2,3,2,14,10,14,'civic_linen'),B(4,10,5,12,12,11,'gold'),B(5,12,6,11,14,10,'civic_bookcover')],[E+'royal_marble',M+'gold_nugget',M+'book'],False)
    # Heraldry: independently painted glyphs with simple silhouettes, readable at actual scale.
    for house,(bg,fg,dye) in HOUSE_ART.items():
        im=noise('house_'+house,bg,2);d=ImageDraw.Draw(im)
        shadow=tuple(max(v-28,0) for v in bg);light=tuple(min(v+24,255) for v in bg)
        for x in (4,11,18,25):d.line((x,0,x,31),fill=shadow);d.line((x+1,0,x+1,31),fill=light)
        d.rectangle((3,2,28,29),outline=fg,width=1)
        # Dark field behind motif, matching house cloth; never generic stars.
        def line(points,w=2,c=fg):d.line(points,fill=c,width=w,joint='curve')
        if house=='hearth':
            d.arc((8,17,24,28),0,180,fill=fg,width=3);line([(8,20),(24,20)],2)
            for x,shift in [(10,-2),(16,0),(22,2)]:
                line([(x,20),(x+shift,8)],2)
                for y in (9,13):line([(x+shift,y+3),(x+shift-3,y)],2);line([(x+shift,y+3),(x+shift+3,y)],2)
        elif house=='arch':
            line([(8,24),(8,13),(10,9),(14,7),(18,7),(22,9),(24,13),(24,24)],4)
            line([(6,25),(26,25)],3);line([(16,7),(16,12)],2,bg)
        elif house=='measure':
            line([(16,7),(16,25)],2);line([(8,11),(24,11)],2);line([(10,25),(22,25)],3)
            for x in (10,22):
                line([(x,11),(x-4,19),(x+4,19),(x,11)],1);d.arc((x-4,15,x+4,23),0,180,fill=fg,width=2)
        elif house=='lantern':
            line([(7,19),(7,25),(15,23),(16,24),(17,23),(25,25),(25,19),(17,17),(16,18),(15,17),(7,19)],2)
            d.rectangle((13,9,19,15),outline=fg,width=2);line([(11,9),(16,6),(21,9)],2);line([(16,5),(16,7)],2)
        elif house=='mercy':
            d.polygon([(10,18),(12,16),(15,20),(15,11),(17,10),(18,16),(20,12),(22,13),(22,19),(25,16),(26,18),(23,24),(17,26),(12,24)],fill=fg)
            line([(9,16),(11,10),(14,7)],1);line([(11,11),(7,10)],2);line([(12,9),(16,9)],2)
            d.polygon([(20,5),(23,9),(22,11),(18,11),(17,9)],fill=(217,111,98))
        elif house=='bastion':
            line([(7,8),(25,8),(25,18),(21,23),(16,26),(11,23),(7,18),(7,8)],2)
            line([(11,20),(11,12),(14,10),(18,10),(21,12),(21,20)],3);line([(14,20),(14,15),(18,15),(18,20)],1)
        elif house=='anvil':
            d.polygon([(7,17),(24,17),(21,21),(18,21),(18,24),(23,24),(23,26),(10,26),(10,24),(14,24),(14,21),(10,21)],fill=fg)
            line([(10,9),(20,19)],3);d.polygon([(9,6),(14,11),(10,14),(5,9)],fill=fg)
            line([(22,8),(25,8)],2,(255,185,84));line([(24,5),(24,11)],1,(255,185,84))
        else:
            d.ellipse((8,8,24,24),outline=fg,width=1);d.polygon([(16,5),(19,13),(27,16),(19,19),(16,27),(13,19),(5,16),(13,13)],fill=fg)
            d.polygon([(16,9),(16,23),(14,17)],fill=bg);line([(7,27),(12,26),(17,27),(25,26)],1)
        textures['house_'+house]=im;im.save(TEX/('house_'+house+'.png'))
        # A broad hanging standard and a separate framed wooden crest use the same glyph.
        p('house_'+house+'_banner',house.title()+' House Standard',[B(0,14,14,16,16,16,'gold'),B(1,0,14,15,14,15,'house_'+house)],[M+'white_wool',M+dye+'_dye',M+'gold_nugget',M+'paper'],True,count=2)
        p('house_'+house+'_crest',house.title()+' House Crest',[B(1,1,14,15,15,16,'cedar'),B(2,2,13,14,14,14,'house_'+house)],[M+'spruce_slab',M+dye+'_dye',M+'gold_nugget',M+'paper'],True,count=2)
