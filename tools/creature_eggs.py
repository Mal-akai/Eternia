"""Shared inventory sprites for the creature and ghoul asset generators."""
from PIL import Image


def egg_texture(cr):
    """Original inventory sprites. The shell uses the creature's ramps and a family-specific crest."""
    cid, rig, look = cr["id"], cr["rig"], cr["look"]
    pattern = look.get("pattern", "")
    def rgb(h):
        return tuple(bytes.fromhex(h.lstrip("#")))
    def mix(a, b, t):
        return tuple(round(v + (w-v)*t) for v,w in zip(a,b))
    base, trim = rgb(look["base"]), rgb(look["accent"])
    ink = mix(trim, rgb("110d1c"), .74)
    ivory, gold = rgb("ffedc1"), rgb("ffba42")
    accent = rgb(look.get("glow") or look["eye"])
    if max(accent) < 125:
        accent = mix(trim, ivory, .62)
    img = Image.new("RGBA", (16,16))
    def dot(x,y,c):
        img.putpixel((x,y), (*c,255))
    # Stair-step silhouette with a warm top light and a cool reflected rim.
    widths = [2,3,4,4,5,5,6,6,6,6,5,5,4,3]
    def inside(x,y):
        return 2 <= y <= 15 and 8-widths[y-2] <= x < 8+widths[y-2]
    for y in range(2,16):
        for x in range(2,14):
            if not inside(x,y): continue
            if not all(inside(x+u,y+v) for u,v in [(1,0),(-1,0),(0,1),(0,-1)]):
                dot(x,y,ink)
                continue
            d = abs(2*x-15)//2
            band = y - d//2
            col = base
            if pattern in ("scales","feathers","shag","plates"):
                if (y+(x//2)%2)%3 == 0: col = trim
            elif pattern == "bark":
                if (x + y//5)%3 == 1: col = trim
            elif pattern in ("bands","stripes","columns"):
                if band%4 < 2: col = trim
            elif (x*17+y*31+x*y)%9 < 2: col = trim
            if band in (9,10): col = mix(trim,ink,.44)
            if band == 11: col = mix(accent,trim,.44)
            if x+y < 12: col = mix(col,ivory,.36)
            elif x+y < 16: col = mix(col,ivory,.13)
            elif x+y > 21: col = mix(col,ink,.47)
            if x >= 11 and y >= 9: col = mix(col,accent,.22)
            dot(x,y,col)
    def stamp(x,y,rows,c,mirror=False):
        palette = {"#":ink,"+":c,"*":mix(c,ivory,.7),"-":mix(c,ink,.52)}
        for j,row in enumerate(rows):
            for i,t in enumerate(row):
                if t in palette:
                    dot(x+i,y+j,palette[t])
                    if mirror: dot(15-x-i,y+j,palette[t])
    stamp(5,4,[".**","*.."],ivory)
    if cid in ("rakefox","glacier_ram","dust_jackal","stonehare","barkmaul"):
        stamp(2,1,["#...","#+#.","#*+#",".#-#"],base,True)
        stamp(4,9,["#*#",".*.",".-."],ivory,True)
    elif pattern == "bark" or cid in ("mossgrazer","brambleback"):
        stamp(1,0,["......#","##...#+","#+*##*+",".#++#+-","..#--#."],rgb("8abe43"),True)
        stamp(6,8,[".##.","#++#","#*##",".##."],rgb("bb7c39"))
    elif cid in ("delta maw","storm lattice","frosthorn","radiant_stag","eclipse_behemoth","pyre antler","sourglass","sap warden"):
        stamp(1,0,[".#...","#*...","#+.#.",".#+*#","..#-#"],ivory if cid != "storm lattice" else accent,True)
        if cid == "delta maw": stamp(6,0,[".#..","#+#.","#*+#"],rgb("8ed95e"))
    elif rig == "flyer" or pattern == "feathers":
        stamp(0,4,["#....","**#..","-++#.",".#*+#","..++#",".#-+#","...#."],gold if cid=="sky mantle" else accent,True)
    elif cid in ("gloam_spinner","duskweaver","loomback","ploughback","ironburr","ashcrawler"):
        stamp(0,6,[".##..","#.-##","..#..",".#-#.","#...#"],trim,True)
        stamp(4,6,["#+#.",".#*#"],accent,True)
    elif rig == "serpent":
        stamp(5,1,["...#..","..#+#.",".#*+-#","#*+--#"],accent)
        stamp(4,9,["#*#","#+.",".-."],ivory,True)
    elif cid in ("gem burrow","fault_knuckle","basalt_warden","dawn_colossus","flintmaw","slateback"):
        stamp(2,2,[".#..","#*#.","#+#.","#+-#",".##."],gold if cid=="gem burrow" else accent,True)
    elif pattern in ("cracks","wisp") or cid == "embermantle":
        stamp(5,0,["...+..","..++..","..*+.+","+.*++-","+***+."],accent)
    if pattern=="cracks" or cid in ("storm lattice","thundercrest","embermantle"):
        stamp(5,5,["...+..","..*...","..+...","+++*+.","...+.+","..*...","..+...","...+..","...+.."],accent)
    elif cid=="ghoul":
        stamp(4,6,["###.","#*+#",".##."],accent,True)
        stamp(5,11,["#*#*#*","#-#-#-"],ivory)
    elif cid=="cave_lung" or cid.endswith("ooze") or cid.endswith("jelly"):
        stamp(5,7,[".####.","#*+++#","#+--+#","#+--+#","#++++#",".####."],accent)
    elif cid=="dune_crown":
        stamp(4,7,[".######.","#*#**#*#","########","#*#**#*#",".######."],ivory)
    elif cid=="gem burrow" or pattern in ("stars","glowlines","columns","wisp"):
        stamp(5,6,["..##..",".#*+#.","#*++-#",".#+-#.","..##.."],accent)
    elif pattern != "bark":
        stamp(4,7,["##..","#*+#",".##."],accent,True)
    # Distinguish creatures sharing the same rig in adjacent inventory slots.
    if cid in ("sky mantle","sunspine","sunskipper","scree hunter","bloomwing","barkmaul","thundercrest"):
        stamp(6,8,["#**#",".++.",".-.."],gold)
        if cid in ("sky mantle","sunspine","thundercrest"):
            stamp(5,0,[".+..+.",".*+++.",".+**+.","..--.."],gold if cid=="sky mantle" else rgb("ed5941"))
    if cid in ("dust_jackal","rakefox","glacier_ram","sap warden","mirejaw"):
        stamp(4,10,["#*#.","#*..",".+.."],ivory,True)
    if cid=="delta maw":
        stamp(0,4,[".###.","#*++#","##+#.","..#-#","..#-#"],rgb("72bd5b"),True)
    if cid=="gem burrow":
        stamp(3,10,[".*.","*+#",".#."],rgb("52efce"))
        stamp(10,9,[".*.","*+#",".#."],rgb("ff496e"))
    if cid in ("sporebell","cinder_slug","salt_slink","amber_drifter","cave_lung"):
        stamp(1,11,["..++.",".*++#","#++-#","####."],base,True)
    if cid=="sporebell":
        stamp(2,2,["...###","..#*++",".#++*+","#*++++","######"],rgb("b458e3"),True)
    if cid=="stonehare":
        stamp(3,0,["##.","#*#","#+#",".#-",".#-"],rgb("d99890"),True)
    if cid in ("mistkite","rime_bud","kiln_tassel","grit_tick"):
        crest = {"mistkite":"dfe2ee", "rime_bud":"59baff", "kiln_tassel":"ffa134", "grit_tick":"d79551"}[cid]
        stamp(4,0,["#...","#+#.","#*+#",".#-#"],rgb(crest),True)
    if cid in ("siltfin","reedstrider","thornrunner","riftadder","current_serpent"):
        stamp(0,7,["#...","#+##",".#*+",".#+-","..#."],accent,True)
    if cid=="radiant_stag":
        stamp(0,1,["+.+.","+.+.",".++#","..#+"],gold,True)
    return img
