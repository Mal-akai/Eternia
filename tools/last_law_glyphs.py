"""What the 16x16 glyphs of the last Mythic and Transcendent abilities are drawn with."""
from PIL import Image, ImageDraw, ImageFilter
K='#211b2b';W='#fff8da';RED='#c8362a';HOT='#ffd45a';LAVA='#ff7a24';ROCK='#6b5560';ROCKL='#a08a92';EARTH='#9a6a3c';SAND='#d8a45a';LEAF='#9be36b';LEAFD='#4b9440'
ICE='#bfefff';BLUE='#58a6e0';NAVY='#2f4a86';AIR='#d9ecff';AIRD='#8b9ab0';STEEL='#dfe9ee';STEELD='#7f95a5';GOLD='#e8b04a';WOOD='#8a5a35';PINK='#ff9ec4';ROSE='#e4768e';VIO='#c7a8ff';VIOD='#7c5cc9';VOID='#3a2a66'
ACID='#8cff1a';ACIDD='#4f9a1c';RUST='#c9743a';RUSTD='#7c4428';SKIN='#e8b98f';TEAL='#4ff4ea';TEALD='#1f8a92';BONE='#e9e2cf'
class P:
    def __init__(s):s.im=Image.new('RGBA',(16,16));s.d=ImageDraw.Draw(s.im)
    def poly(s,c,*p):s.d.polygon(p,fill=c);return s
    def line(s,c,*p,w=1):s.d.line(p,fill=c,width=w);return s
    def box(s,c,a,b,x,y):s.d.rectangle((a,b,x,y),fill=c);return s
    def oval(s,c,a,b,x,y):s.d.ellipse((a,b,x,y),fill=c);return s
    def ring(s,c,a,b,x,y,w=1):s.d.ellipse((a,b,x,y),outline=c,width=w);return s
    def arc(s,c,a,b,x,y,f,t,w=1):s.d.arc((a,b,x,y),f,t,fill=c,width=w);return s
    def dots(s,c,*p):
        for q in p:s.d.point(q,fill=c)
        return s
    # small pictures that come back in several icons
    def man(s,x,y,c=SKIN,b=BLUE,k=1):
        """A little figure, 3k wide and 6k high, its feet at y."""
        s.box(c,x,y-6*k,x+2*k-1+(k>1),y-4*k-1);s.box(b,x-(k>1),y-4*k,x+2*k-(k==1),y-2*k);s.box(NAVY,x,y-2*k+1,x+k-1,y);s.box(NAVY,x+k+(k>1),y-2*k+1,x+2*k-1+(k>1),y);return s
    def heart(s,x,y,c=RED,h=PINK):return s.box(c,x,y+1,x+6,y+2).box(c,x+1,y,x+2,y).box(c,x+4,y,x+5,y).box(c,x+1,y+3,x+5,y+3).box(c,x+2,y+4,x+4,y+4).dots(c,(x+3,y+5)).dots(h,(x+1,y+1),(x+2,y+1))
    def star(s,x,y,r,c=HOT):return s.poly(c,(x,y-r),(x+1,y-1),(x+r,y),(x+1,y+1),(x,y+r),(x-1,y+1),(x-r,y),(x-1,y-1)).dots(W,(x,y))
    def flame(s,x,y,c=LAVA,h=HOT):return s.poly(c,(x-3,y),(x-3,y-3),(x-1,y-5),(x,y-9),(x+2,y-5),(x+3,y-3),(x+3,y)).poly(h,(x-1,y),(x-1,y-2),(x,y-5),(x+1,y-2),(x+1,y))
    def sword(s,x,y,n=8,c=STEEL,m=STEELD):return s.box(c,x,y,x,y+n).box(m,x+1,y,x+1,y+n).box(GOLD,x-1,y+n+1,x+2,y+n+1).box(WOOD,x,y+n+2,x+1,y+n+3)
    def arrow(s,a,b,c=W,head=STEEL,w=1):
        s.d.line((a,b),fill=c,width=w);dx=(b[0]>a[0])-(b[0]<a[0]);dy=(b[1]>a[1])-(b[1]<a[1])
        if dx and dy:return s.poly(head,b,(b[0]-dx*4,b[1]),(b[0],b[1]-dy*4))
        return s.poly(head,b,(b[0]-dx*3-dy*2,b[1]-dy*3-dx*2),(b[0]-dx*3+dy*2,b[1]-dy*3+dx*2))
    def shield(s,c=BLUE,m=NAVY,x=2,y=1):return s.poly(m,(x,y),(x+11,y),(x+11,y+7),(x+6,y+13),(x+5,y+13),(x,y+7)).poly(c,(x+1,y+1),(x+5,y+1),(x+5,y+11),(x+1,y+7))
    def skull(s,x,y,c=BONE):return s.oval(c,x,y,x+7,y+6).box(c,x+2,y+6,x+5,y+8).box(K,x+1,y+3,x+2,y+4).box(K,x+5,y+3,x+6,y+4).dots(K,(x+3,y+7))
    def cloud(s,x=1,y=2,c=AIR,m=AIRD):return s.oval(m,x,y+1,x+7,y+6).oval(m,x+5,y,x+13,y+6).oval(c,x+1,y,x+7,y+4).oval(c,x+5,y-1,x+11,y+4)
    def ground(s,y=12,c=EARTH,t=LEAFD):return s.box(c,1,y,14,14).box(t,1,y-1,14,y)
    def rays(s,x,y,c=HOT,r=7,q=5):
        for a,b in ((0,-1),(1,0),(0,1),(-1,0)):s.line(c,(x+a*q,y+b*q),(x+a*r,y+b*r))
        for a,b in ((1,-1),(1,1),(-1,1),(-1,-1)):s.dots(c,(x+a*(q-1),y+b*(q-1)),(x+a*q,y+b*q))
        return s
    def done(s):
        bg=Image.new('RGBA',(16,16),K);bg.putalpha(s.im.getchannel('A').filter(ImageFilter.MaxFilter(3)));bg.alpha_composite(s.im);return bg
def save(rows,out):
    """rows: id -> six glyphs, the ability first and then its skills."""
    for k,v in rows.items():assert len(v)==6,k
    atlas=Image.new('RGBA',(96,16*len(rows)));seen=set()
    for r,v in enumerate(rows.values()):
        for c,p in enumerate(v):
            t=p.done();assert t.tobytes() not in seen,(r,c);seen.add(t.tobytes());atlas.alpha_composite(t,(c*16,r*16))
    atlas.save(out,optimize=True);print(len(seen),'glyphs:',out)
