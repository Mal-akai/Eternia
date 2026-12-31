"""Original 16px sigils for the eight rule-changing paths. Run from repository root.
The six columns are ability, then its five skills; row order matches AbilityIcons.LAW_ROWS.
"""
from pathlib import Path
from PIL import Image, ImageDraw, ImageFont, ImageFilter

OUT = Path("tools/icon_glyphs/law_atlas.png")
# Each family has its own visual vocabulary and accent, each skill has its own silhouette.
ROWS = [
    ("Don't Mind If I Do", "#eab15c", "#996138", ["hand", "fist", "armour", "catch", "bite", "take_all"]),
    ("Encore", "#e9a5f5", "#865cb3", ["note", "replay", "duet", "echo", "repeat", "curtain"]),
    ("Simon Says", "#9fe3a7", "#4b986b", ["command", "freeze", "come", "hands", "fight", "forbid"]),
    ("Snip Snip", "#e7eee7", "#859aab", ["scissors", "cut", "loose", "strings", "break", "ties"]),
    ("Absolutely Not", "#f69b8d", "#b64e56", ["no", "deny", "drop", "undo", "mute", "stasis"]),
    ("Even Stevens", "#f8d28a", "#a88a53", ["scale", "split", "potluck", "swap", "link", "equal"]),
    ("The Floor Is Water", "#85e3f7", "#297caa", ["sea", "drown", "swim", "undertow", "pressure", "flood"]),
    ("Red Light, Green Light", "#e8d5a5", "#9d7054", ["lights", "tag", "statue", "green", "caught", "signal"]),
]
DARK="#251c2a"; WHITE="#fff6da"; RED="#f26c72"; GREEN="#78d994"; BLUE="#63cde8"
def sprite(kind, hi, mid):
    im=Image.new("RGBA",(16,16)); d=ImageDraw.Draw(im)
    def line(points, color=hi, width=2): d.line(points, fill=color, width=width)
    def poly(points, color=hi): d.polygon(points,fill=color)
    def rect(box,color=hi): d.rectangle(box,fill=color)
    def ring(box,color=hi): d.ellipse(box, outline=color, width=2)
    def dot(x,y,color=WHITE): d.point((x,y),fill=color)
    def arrow(x,y,X,Y,color=hi):
        line([(x,y),(X,Y)],color)
        vx,vy=X-x,Y-y
        if abs(vx)>=abs(vy): q=1 if vx>0 else -1; poly([(X,Y),(X-3*q,Y-3),(X-3*q,Y+3)],color)
        else: q=1 if vy>0 else -1; poly([(X,Y),(X-3,Y-3*q),(X+3,Y-3*q)],color)
    def heart(x,y,c=hi):
        poly([(x,y+1),(x+2,y),(x+4,y+2),(x+6,y),(x+8,y+1),(x+8,y+4),(x+4,y+8),(x,y+4)],c)
    def note(x,y,c=hi):
        d.ellipse((x,y+6,x+4,y+9),fill=c);rect((x+3,y,x+4,y+7),c);line([(x+4,y),(x+8,y+2),(x+8,y+4)],c,2)
    def person(x,y,c=hi):
        rect((x+2,y,x+4,y+2),c);line([(x+3,y+3),(x+3,y+7)],c);line([(x+3,y+4),(x,y+6)],c);line([(x+3,y+4),(x+6,y+6)],c);line([(x+3,y+7),(x+1,y+10)],c);line([(x+3,y+7),(x+5,y+10)],c)
    def wave(y,c=hi):
        line([(1,y+1),(4,y-1),(7,y+1),(10,y-1),(14,y+1)],c)
    def scissor():
        ring((1,9,6,14),mid);ring((9,9,14,14),mid)
        poly([(4,10),(6,10),(13,1),(9,2)],hi);poly([(10,10),(8,10),(2,1),(6,3)],hi);dot(7,8)
    def cross(x,y,c=hi): line([(x-2,y-2),(x+2,y+2)],c);line([(x+2,y-2),(x-2,y+2)],c)
    if kind=="hand":
        poly([(2,9),(5,9),(5,4),(6,3),(7,4),(7,2),(8,1),(9,3),(10,2),(11,4),(12,4),(13,6),(12,10),(9,14),(5,14)],mid)
        line([(2,9),(6,11),(10,9),(12,6)],hi);line([(6,4),(6,8),(10,8),(10,4)],hi);dot(8,2)
    elif kind=="fist":
        poly([(2,6),(3,3),(6,2),(10,2),(13,5),(13,9),(10,12),(10,14),(5,14),(5,10),(2,9)],hi);rect((5,7,12,8),mid);line([(6,3),(6,6)],mid,1);line([(9,3),(9,6)],mid,1)
    elif kind=="armour":
        poly([(2,3),(5,2),(7,5),(9,5),(11,2),(14,3),(13,8),(11,8),(11,14),(5,14),(5,8),(2,8)],mid);line([(3,4),(6,6),(10,6),(13,4)],hi);line([(6,12),(10,12)],hi)
    elif kind=="catch":
        ring((2,2,13,13),mid);poly([(6,2),(10,2),(8,6),(11,6),(5,14),(7,8),(4,8)],hi)
    elif kind=="bite":
        heart(3,3,RED);poly([(10,2),(14,2),(14,10),(10,10),(12,8),(9,6),(12,4)],mid);dot(4,5)
    elif kind=="take_all":
        for x,y in [(2,2),(12,2),(2,12),(12,12)]: arrow(x,y,7 if x==2 else 8,7 if y==2 else 8,mid)
        ring((5,5,10,10),hi);dot(7,7)
    elif kind=="note": note(3,2);line([(1,14),(14,14)],mid,1)
    elif kind=="replay": note(2,3,mid);note(7,1,hi);arrow(12,13,4,13,hi)
    elif kind=="duet": note(1,2,hi);note(7,4,mid);line([(3,3),(11,5)],hi)
    elif kind=="echo":
        for b in [(1,2,14,14),(4,5,11,11)]: ring(b,mid if b[0]==1 else hi)
        rect((7,7,8,9),WHITE)
    elif kind=="repeat":
        for x,y in [(2,2),(6,2),(10,2),(2,10),(6,10),(10,10)]: rect((x,y,x+2,y+2),hi if y==2 else mid)
        arrow(2,7,13,7)
    elif kind=="curtain":
        poly([(1,1),(7,1),(5,6),(3,12),(1,14)],mid);poly([(14,1),(8,1),(10,6),(12,12),(14,14)],mid);line([(1,1),(14,1)],hi);note(4,4)
    elif kind=="command":
        poly([(2,2),(13,2),(13,9),(8,9),(4,13),(4,9),(2,9)],mid);rect((4,4,11,5),hi);rect((4,7,9,7),hi);dot(11,7)
    elif kind=="freeze":
        person(5,3,mid);line([(1,2),(1,13)],hi);line([(14,2),(14,13)],hi);line([(1,2),(4,2)],hi);line([(11,13),(14,13)],hi)
    elif kind=="come": person(8,3,mid);arrow(10,8,2,8,hi)
    elif kind=="hands":
        rect((7,3,9,5),hi);line([(8,6),(8,10)],mid);line([(8,7),(3,3),(2,1)],hi);line([(8,7),(13,3),(14,1)],hi);line([(8,10),(6,14)],mid);line([(8,10),(10,14)],mid)
    elif kind=="fight":
        poly([(1,2),(5,3),(12,12),(10,14),(2,6)],hi);poly([(14,2),(10,3),(3,12),(5,14),(13,6)],mid);cross(8,8,WHITE)
    elif kind=="forbid": person(5,3,mid);ring((1,1,14,14),hi);line([(2,12),(13,3)],RED)
    elif kind=="scissors": scissor()
    elif kind=="cut": scissor();line([(1,5),(4,5)],RED,1);line([(10,5),(14,5)],RED,1)
    elif kind=="loose":
        for x,y in [(2,2),(11,9)]: ring((x,y,x+3,y+4),mid)
        line([(5,6),(6,7)],hi);line([(9,8),(10,9)],hi);cross(8,7,WHITE)
    elif kind=="strings": heart(4,7,mid);line([(2,1),(5,5)],hi);line([(13,1),(10,5)],hi);cross(7,5,RED)
    elif kind=="break":
        poly([(2,2),(7,2),(6,7),(2,10)],mid);poly([(9,6),(14,4),(12,14),(7,14)],hi);line([(8,1),(7,5),(10,5),(6,10),(7,13)],WHITE)
    elif kind=="ties":
        for x,y in [(1,2),(11,2),(1,10),(11,10)]: ring((x,y,x+3,y+3),mid)
        scissor()
    elif kind=="no": ring((1,1,14,14),hi);line([(3,12),(12,3)],RED,3)
    elif kind=="deny": poly([(2,4),(7,1),(13,4),(12,10),(7,14),(3,10)],mid);cross(7,7,hi)
    elif kind=="drop": arrow(2,3,13,3,mid);arrow(4,5,4,13,hi);arrow(11,5,11,13,hi)
    elif kind=="undo": heart(4,4,hi);arrow(13,2,3,2,mid);line([(13,2),(14,7),(12,11)],mid)
    elif kind=="mute": person(5,2,mid);cross(8,7,RED);line([(1,14),(14,14)],hi)
    elif kind=="stasis": ring((1,1,14,14),hi);rect((5,4,6,11),mid);rect((9,4,10,11),mid);dot(7,2)
    elif kind=="scale":
        line([(8,2),(8,13)],hi);line([(3,4),(13,4)],hi);line([(3,4),(1,10),(5,10),(3,4)],mid,1);line([(13,4),(11,10),(15,10),(13,4)],mid,1);rect((4,13,11,14),mid)
    elif kind=="split": heart(1,4,RED);heart(7,4,mid);line([(7,3),(7,13)],hi,1);rect((2,13,5,13),hi);rect((10,13,13,13),hi)
    elif kind=="potluck":
        for x,y in [(1,1),(9,1),(5,9)]: poly([(x,y),(x+2,y-1),(x+4,y),(x+4,y+3),(x+2,y+5),(x,y+3)],hi)
        line([(4,6),(7,9),(11,6)],mid,1)
    elif kind=="swap": arrow(2,5,13,5,hi);arrow(13,10,2,10,mid)
    elif kind=="link":
        ring((1,4,8,11),hi);ring((7,4,14,11),mid);rect((6,7,9,8),WHITE)
    elif kind=="equal": ring((1,1,14,14),mid);rect((4,5,11,6),hi);rect((4,9,11,10),hi)
    elif kind=="sea": wave(4,hi);wave(8,mid);wave(12,hi)
    elif kind=="drown": person(5,2,mid);wave(7,hi);wave(11,BLUE);dot(11,3);dot(13,5)
    elif kind=="swim": person(5,3,hi);wave(12,mid);arrow(2,7,2,1,hi)
    elif kind=="undertow":
        arrow(1,2,7,7,hi);arrow(14,2,9,7,hi);wave(10,mid);wave(14,hi)
    elif kind=="pressure":
        arrow(3,1,3,8,hi);arrow(8,1,8,8,mid);arrow(12,1,12,8,hi);wave(10,mid);rect((2,13,13,14),hi)
    elif kind=="flood": ring((1,1,14,14),mid);wave(6,hi);wave(10,BLUE);dot(8,3)
    elif kind in ("lights","signal"):
        rect((4,1,11,14),mid);rect((5,2,10,13),DARK);d.ellipse((6,3,9,6),fill=RED);d.ellipse((6,9,9,12),fill=GREEN)
        if kind=="signal": line([(1,4),(3,4)],RED);line([(12,11),(14,11)],GREEN)
    elif kind=="tag": person(5,2,hi);cross(4,10,RED);line([(1,14),(14,14)],mid)
    elif kind=="statue": person(5,2,hi);rect((2,13,13,14),mid);rect((4,11,11,12),mid)
    elif kind=="green": arrow(2,8,13,8,GREEN);line([(2,3),(7,3)],hi,1);line([(2,13),(7,13)],hi,1)
    elif kind=="caught": person(5,3,mid);line([(1,2),(1,13),(4,13)],RED);line([(14,2),(14,13),(11,13)],RED);cross(8,5,hi)
    else: raise ValueError(kind)
    # Dark one-pixel stroke on all filled pixels; accents remain full brightness.
    mask=im.getchannel("A").filter(ImageFilter.MaxFilter(3))
    base=Image.new("RGBA",im.size,DARK);base.putalpha(mask);base.alpha_composite(im);return base

atlas=Image.new("RGBA",(96,128))
for row,(_,hi,mid,kinds) in enumerate(ROWS):
    for col,kind in enumerate(kinds): atlas.alpha_composite(sprite(kind,hi,mid),(col*16,row*16))
assert atlas.size==(96,128)
assert len({atlas.crop((c*16,r*16,c*16+16,r*16+16)).tobytes() for r in range(8) for c in range(6)})==48
OUT.parent.mkdir(parents=True,exist_ok=True);atlas.save(OUT,optimize=True)
# A labeled review sheet, intentionally enlarged with nearest-neighbour pixel scaling.
preview=Image.new("RGB",(700,8*76+48),"#161d2b");d=ImageDraw.Draw(preview);font=ImageFont.load_default()
for i,lbl in enumerate(["ABILITY","SKILL 1","SKILL 2","SKILL 3","SKILL 4","SKILL 5"]):d.text((225+i*77,20),lbl,fill="#d5c2a2",font=font)
for r,(name,_,_,_) in enumerate(ROWS):
    y=40+r*76;d.text((14,y+28),name,fill="#f5e6ce",font=font)
    for c in range(6):
        x=216+c*77;d.rounded_rectangle((x,y,x+66,y+66),radius=4,fill="#263244",outline="#665744")
        tile=atlas.crop((c*16,r*16,c*16+16,r*16+16)).resize((48,48),Image.Resampling.NEAREST);preview.paste(tile,(x+9,y+9),tile)
path=Path("docs/art/law_icons_preview.png");path.parent.mkdir(parents=True,exist_ok=True);preview.save(path,optimize=True)
print("48 unique original icons generated:",OUT)
import icon_plates; icon_plates.build('law_atlas')   # the game's texture: the same glyphs on their plates
