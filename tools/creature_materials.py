"""Original pixel-art material brushes for Eternia's creature skins.

The primary bestiary uses two painted pixels per logical model texel. No third-party texture inputs, resampling or random
pixel speckle. All colour ramps, markings and brush functions are original.
"""
import math
from PIL import Image

SIDES = ('north', 'east', 'south', 'west')
LIGHT = dict(north=.32, east=-.15, south=-.48, west=.08, up=.68, down=-.8)

def clamp(v, a=0, b=1): return max(a, min(b, v))
def rgb(s):
    s = s.lstrip('#')
    return tuple(int(s[i:i+2], 16) for i in (0, 2, 4))
def mix(a,b,t): return tuple(round(x+(y-x)*t) for x,y in zip(a,b))
def shade(c,t):
    # Deliberately hue-shift the shadows toward ink and the lit edges toward ivory.
    if t < 0: return mix(c, (13, 14, 25), clamp(-t*.69))
    return mix(c, (255, 239, 202), clamp(t*.56))
def ramp(c):
    return [shade(c,t) for t in (-.96,-.67,-.37,-.10,.18,.46,.77)]
def pick(r,v): return r[int(clamp(round(v),0,len(r)-1))]
def hash2(x,y,s):
    return ((x*73856093 ^ y*19349663 ^ s*83492791) & 0x7fffffff)%103/102
def cluster(x,y,seed,sz=4):
    # Broad staggered patches, rather than per-pixel noise.
    return hash2((x+y//3)//sz,(y+(x//3)%2)//sz,seed)
def wave(x,y,s):
    return (math.sin(x*.43+s) + math.sin(y*.64+s*.37+math.sin(x*.32)*1.6))*.5

def material_detail(pattern,x,y,w,h,s):
    """A small set of hand-shaped motifs, in units of a 16px block."""
    q=cluster(x,y,s); down=y/max(1,h-1)
    if pattern in ('fur','shag','bristle'):
        row=y//4; a=(x+row*2+(s%3))%5; b=y%4
        # Overlapping locks: crest, diagonal tuft, recessed valley.
        return (.85 if b==0 and a in (1,2,3) else -1.15 if b==3 or a==4 and b>0 else .42 if a==1 else 0)+.7*(q-.5)
    if pattern=='feathers':
        row=y//5; a=(x+row*2)%5; b=y%5
        return -1.36 if b==4 or b==3 and a in (0,4) else 1.0 if b==0 and a in (1,2,3) else .5 if a==2 else -.12
    if pattern in ('scales','chitin'):
        row=y//4; a=(x+(row%2)*2)%5; b=y%4
        return -1.42 if b==3 or a==0 and b in (1,2) or b==0 and a==4 else .86 if b==0 else .45 if b==1 and a in (1,2) else .13*(q-.5)
    if pattern in ('plates','columns','stone'):
        hh=5 if pattern!='columns' else 8; ww=7 if pattern!='columns' else 4
        row=y//hh; a=(x+row*3)%ww; b=y%hh
        return (-1.6 if b==hh-1 or a==ww-1 else 1.05 if b==0 or a==0 else .6*(q-.5))
    if pattern=='bark':
        a=(x+int(wave(0,y,s)*1.9))%5
        return (-1.35 if a==0 else .9 if a==1 else .28 if a==2 else -.25)+(.5 if y%7==1 and a in (2,3) else 0)
    if pattern in ('cracks','magma'):
        # Cracked rock with alternating shelves and non-uniform boundaries.
        a=(x+int(wave(x,y,s)*1.5)+y//6*2)%9; b=(y+x//5)%7
        return -1.4 if a==0 or b==0 else .95 if a==1 or b==1 else .6*(q-.5)
    if pattern=='horn':
        b=y%4; return (.7,.15,-.15,-.65)[b]
    if pattern=='silk':
        return 1.0*wave(x,y,s) + .27*(q-.5)
    if pattern=='gel':
        return 1.1*wave(x,y,s) + .65*(q-.5)
    if pattern=='cloth':
        return (.8,.1,-1.2,-.35)[(x+round(wave(x,y,s)*.7))%4] + .38*(q-.5)
    if pattern=='metal':
        return (1.05 if x==1 else -.6 if x==w-1 else .25)+.65*(q-.5)
    return .7*(q-.5)

def faces(cb):
    sx,sy,sz=cb['size'];u,v=cb['uv']
    return dict(up=(u+sz,v,sx,sz),down=(u+sz+sx,v,sx,sz),
        north=(u+sz,v+sz,sx,sy),east=(u,v+sz,sz,sy),
        south=(u+2*sz+sx,v+sz,sx,sy),west=(u+sz+sx,v+sz,sz,sy))

# Species-specific anatomy, not just swapping the same set of colours.
REPTILES=set('siltfin mirejaw riftadder current_serpent basilisk hydra behir purple_worm'.split())
CHITIN=set('amberwing duskweaver rust_monster ankheg ettercap phase_spider stirge'.split())
BIRDS=set('axe_beak thundercrest cockatrice harpy hippogriff griffon roc owlbear'.split())
GEL=set('gray_ooze gelatinous_cube ochre_jelly water_elemental'.split())
CRYSTAL=set('glasswing frosthorn ice_mephit'.split())
FURRED=set('brambleback reedstrider mossgrazer stonehare thornrunner frosthorn worg death_dog winter_wolf owlbear manticore chimera radiant_stag'.split())
GLOWING=set('cinder_slug ashcrawler embermantle basalt_warden eclipse_behemoth dawn_colossus radiant_stag magmin fire_elemental xorn'.split())

def choose_material(cr,role,cb):
    id=cr['id']; L=cr['look']; pat=L.get('pattern','plain')
    if role=='horn': return 'horn'
    if role=='wing':
        if id in BIRDS: return 'feathers'
        return 'silk'
    if role=='moss': return 'fur'
    if role=='glow': return 'silk'
    if id in GEL:return 'gel'
    if id in CHITIN:return 'chitin'
    if id in REPTILES:return 'scales' if id!='purple_worm' else 'plates'
    if id in BIRDS:return 'feathers' if id!='owlbear' or role=='head' else 'fur'
    if id in FURRED:return 'fur'
    if pat in ('stars','wisp','hollow','glowlines'):return 'silk'
    if id=='violet_fungus':return 'gel'
    return {'mottle':'fur' if cr['rig']=='quadruped' else 'silk','speckle':'chitin'}.get(pat,pat)

def paint_creature(cr,cubes,tw,th,seed):
    L=cr['look']; id=cr['id']; pat=L.get('pattern','plain')
    base,acc,belly,eye=(rgb(L[k]) for k in ('base','accent','belly','eye'))
    gl=rgb(L.get('glow',L['belly'])); wing=rgb(L.get('wing',L['accent'])); horn=rgb(L.get('hornc','#dacba6'))
    ink=shade(mix(base,acc,.55),-.93)
    # 32 pixels per block: the model's logical UVs remain fixed, while the
    # renderer divides by its declared atlas dimensions (Mesh.java).
    density=2
    img=Image.new('RGBA',(tw*density,th*density)); px=img.load()
    for n,cb in enumerate(cubes):
        role=cb['role']; bone=cb['bone']; sw,sh,sd=cb['size']
        material=choose_material(cr,role,cb)
        col={'body':base,'head':base,'leg':mix(base,acc,.19),'limb':mix(base,acc,.18),
             'accent':acc,'ridge':acc,'horn':horn,'glow':gl,'wing':wing,'belly':belly,
             'snout':mix(base,belly,.40),'moss':rgb('#617742')}[role]
        if id in ('griffon','hippogriff','owlbear') and role=='head':col=mix(base,belly,.65)
        if id in ('radiant_stag','dawn_colossus') and role=='horn':col=rgb('#cfa959')
        if role=='wing' and id in CHITIN:col=mix(wing,belly,.3)
        # Corresponding legs and wings share the same motifs, avoiding a patchwork look.
        ss=seed+(n if role not in ('leg','limb','wing') else 19)
        for face,rect in faces(cb).items():
            u,v,w,h=(val*density for val in rect)
            side=face in SIDES
            r=ramp(col); rb=ramp(belly); ra=ramp(acc); rg=ramp(gl)
            for y in range(h):
                for x in range(w):
                    t=y/max(1,h-1); q=x/max(1,w-1); center=abs(q-.5)*2
                    broad=cluster(x//2,y//2,ss); f=LIGHT[face]
                    mat=material
                    k=3.5+f+(.50-1.10*t if side else 0)
                    k+=.9*(1-center) if w>=5 and side else 0
                    # Fur on a flank follows the spine, not vertical wallpaper stripes.
                    ax,ay,aw,ah=(y,x,h,w) if mat=='fur' and role=='body' and face in ('east','west') else (x,y,w,h)
                    k+=material_detail(mat,ax,ay,aw,ah,ss)
                    palette=r
                    if role in ('body','head','leg','limb','belly'):
                        # Undersides, fur bibs, dark stockings and dorsal saddles.
                        boundary=.70+.15*wave(x,0,ss)
                        if role in ('body','head') and (face=='down' or side and t>boundary and h>=4):
                            palette=rb;k-=.18
                        if role in ('leg','limb') and side and t>.72 and id in FURRED:
                            palette=ra;k-=.6
                        if pat=='stripes' and (x+int(t*2)+int(wave(0,y,ss)*1.2))%7 in (0,1):
                            palette=ra;k-=.35
                        elif pat=='bands':
                            a=(x if face in ('east','west') or face in ('up','down') else y)
                            if (a+ss%2)%13 in (0,1,2,3,4):palette=ra;k-=.35
                        elif pat in ('mottle','speckle') and broad>.72:
                            palette=ra if broad>.9 else ramp(mix(col,acc,.48));k+=.15
                        if id in ('mirejaw','basilisk','hydra') and side and t>.59 and role=='body':
                            palette=rb;k+=.65 if x%5==0 else -.7 if x%5==4 else 0
                        if id in FURRED and role in ('head','body','leg','limb'):
                            k+=.58*wave(x*.45,y*.45,ss)+.52*(broad-.5)
                        if id in ('brambleback','thornrunner','worg','winter_wolf','death_dog') and role=='body' and (face=='up' or side and t<.31):
                            palette=ramp(mix(base,acc,.58));k-=.18
                        if id in ('mossgrazer','awakened_tree','rootlurker','treant','awakened_shrub','shambling_mound') and (face=='up' or side and t<.33) and broad>.40:
                            palette=ramp(mix(rgb('#526c32'),belly,.27)); k+=.35
                        if id in GEL:
                            # Wet rim, surface tension, and small bubble clusters.
                            edge=min(x,y,w-1-x,h-1-y)
                            k+=1.15 if edge==0 and (x==0 or y==0) else -.8 if edge==0 else 0
                            if (x%13-6)**2+(y%11-4)**2 in (4,5):palette=rb;k+=.6
                        if id in GLOWING or pat=='cracks':
                            # One branched seam per broad panel; don't turn it into confetti.
                            if id=='radiant_stag':
                                line=abs(y-(h*.38+2.5*math.sin(x*.25+ss)))
                                branch=99
                            elif id=='dawn_colossus':
                                line=abs(x-(w*.5+2.5*math.sin(y*.25+ss)))
                                branch=abs(y-h*.33) if abs(q-.5)<.28 else 99
                            else:
                                line=abs(x-(w*.45+max(1,w*.17)*math.sin(y*.55+ss)))
                                branch=abs(y-(h*.55+.35*x+math.sin(x*.5))) if q>.40 else 99
                            if min(line,branch)<.85 and w>=5 and h>=5:
                                palette=rg;k=4.6 if min(line,branch)<.45 else 2.6
                            elif min(line,branch)<1.7 and w>=5 and h>=5:k-=.75
                        if pat in ('stars','hollow') and (x%9,y%7) in ((4,3),(3,3),(4,2),(4,4),(5,3)):
                            palette=rg;k=5 if (x%9,y%7)==(4,3) else 3
                        if pat=='wisp':
                            k+=1.1*wave(x,y,ss)
                            if abs(wave(x,y,ss))>.65:palette=rg
                        if id=='violet_fungus' and broad>.73:palette=rg;k+=.85
                        if id=='troll' and role=='body' and face=='north' and .23<t<.67 and center<.63:
                            palette=rb;k+=.1
                    if role=='wing':
                        if id in BIRDS and face in ('up','down'):
                            # Rows of coverts, dark feather seams and pale flight feather tips.
                            k+=.6 if t<.3 else (-.7 if t>.8 else .25)
                            if t>.80:palette=ra
                        elif face in ('up','down'):
                            # Membrane fingers fan away from the attachment, with fine veins.
                            fold=abs((x+(y*2)//3)%max(4,w//3)-2)
                            k+=-1.5 if fold<.6 else .7 if fold<1.6 else .15
                            if y==h-1:k+=.9
                            if id=='glasswing' and (fold<.6 or y==0):palette=rg;k=5.1
                            if id=='hollow_ray' and .2<q<.8 and .25<t<.75 and abs(center+t-.8)<.32:palette=rg;k+=.7
                    if role in ('horn','ridge'):
                        k+=.6 if t<.20 else -.42 if t>.82 else 0
                        if id in CRYSTAL and role=='horn':
                            k+=1 if q<.33 else -1 if q>.66 else .2
                    if role=='glow':k+=1.1
                    if role=='snout' and side:k+=.5 if t<.5 else -.8
                    if side and h>=4 and y==h-1 and role!='glow':k-=.48
                    color=pick(palette,k)
                    px[u+x,v+y]=(*color,210 if role=='wing' and L.get('wisp') else 255)
            def dot(x,y,c):
                if 0<=x<w and 0<=y<h:px[u+x,v+y]=(*c,255)
            # Distinct sockets, brows, warm irises, pupil and lower lid.
            side_eyes=id in REPTILES or id in BIRDS or id in ('brambleback','reedstrider','mossgrazer','stonehare','frosthorn','radiant_stag','glasswing','amberwing')
            if role=='head' and (face in ('east','west') if side_eyes else face=='north'):
                ey=max(0,min(h-1,round(h*.31))); front=face=='north'
                xs=([max(0,int(w*.22)),min(w-1,w-1-int(w*.22))] if w>=4 else [w//2]) if front else [max(0,min(w-1,(w*2)//3 if face=='east' else w//3))]
                if id in CHITIN and front and w>=5 and L.get('eyes',2)>2:xs+= [w//2]
                for ex in xs:
                    if h>=3:
                        for dx,dy in ((-2,0),(-1,-1),(0,-1),(1,-1),(2,0),(-1,1),(0,1),(1,1)):
                            dot(ex+dx,ey+dy,ink)
                    dot(ex,ey,eye)
                    if w>=7 and h>=5:
                        right=ex+1 if ex<w/2 else ex-1
                        dot(right,ey,shade(eye,.62));dot(ex,ey+1,shade(eye,-.50))
                        if max(eye)<65:dot(ex,ey-1,shade(belly,.48))
                        else:
                            dot(ex,ey,shade(eye,-.48))
                            dot(right,ey,eye)
                            dot(right,ey-1,shade(eye,.62))
                    elif h>=3 and max(eye)<55:dot(ex,ey-1,shade(belly,.44))
            if role=='head':
                # Mouth line and jaw shading, separate brow and cheek volumes.
                if face=='north' and h>=5 and w>=4 and not L.get('snout') and id not in BIRDS and id not in ('glasswing','amberwing'):
                    my=h-2
                    for x in range(1,w-1):dot(x,my,ink if x not in (1,w-2) else shade(base,-.57))
                    if cr['behaviour'] in ('hostile','ambusher','pack') and w>=6:
                        dot(1,my,shade(horn,.25));dot(w-2,my,shade(horn,.25))
                if face=='north' and h>=6 and w>=5:
                    dot(w//2,round(h*.57),shade(base,-.64))
                    dot(w//2-1,round(h*.57)-1,shade(base,.30))
            if role=='snout' and face=='north':
                for x in range(max(0,w//2-1),min(w,w//2+1)):dot(x,max(0,h//3),ink)
                if h>=3:
                    for x in range(w):dot(x,h-1,shade(col,-.70))
            if role=='leg' and side and h>=4 and id in FURRED:
                for x in range(w):dot(x,h-1,ink if x%3 else shade(acc,-.52))
    return img
