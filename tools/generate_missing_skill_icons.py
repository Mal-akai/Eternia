"""First 100 missing skill illustrations. Transparent 16px glyphs, no plates.
Original pixel pictograms; each entry is a hand-chosen subject, accent and affinity.
Run this and then tools/icon_plates.py. The latter alone owns all backgrounds.
"""
from pathlib import Path
from PIL import Image,ImageDraw,ImageFont
import json
ROOT=Path(__file__).resolve().parents[1]
DATA=ROOT/'src/main/resources/eternia/registry'
ART=ROOT/'tools/icon_glyphs'
# ID : subject / action (unique compositions; not letter or star fallbacks).
MARKS={}
def entries(raw):
    for line in raw.strip().splitlines():
        k,subject,accent=line.strip().split()
        MARKS[k]=(subject,accent)
entries("""
art_whirlwind blade swirl
art_lunge blade thrust
art_backstep boot back
art_iron_body torso rivet
art_battle_cry horn rays
art_intimidate skull aura
art_cleave axe slash
art_rising_strike fist rise
art_skull_bash skull impact
art_adrenaline heart bolt
art_leap boot rise
art_ground_pound fist crack
art_second_skin torso shield
art_hamstring blade cut
art_last_stand shield heart
art_meditate lotus breath
spell_ember_pin flame thrust
spell_ice_lance shard thrust
spell_water_jet droplet thrust
spell_stone_bullet boulder trail
spell_wind_cutter crescent slash
spell_flame_wall flame rays
spell_frost_nova snow burst
spell_holy_light cross rays
spell_shadow_bind chain knot
spell_barrier shield ring
spell_foldstep portal back
spell_quicken_circuit bolt circuit
spell_cure vial cross
spell_gravity orb fall
spell_static_bloom bolt burst
spell_meteor boulder flame
spell_blizzard snow swirl
spell_heat_sense eye flame
spell_danger_sense eye alert
spell_night_eye eye moon
spell_water_walk boot water
spell_wind_cradle feather cradle
spell_poison_cloud cloud skull
spell_soul_drain heart pull
dragon_eye dragon_eye glint
dragon_claw claws slash
dragon_wings wings rise
dragon_tail tail swirl
dragon_breath dragon_head flame
dragons_presence dragon_head rays
dragonification dragon_head wings
demon_dematerialize ghost fade
demon_mana_sense eye orb
demon_art_hellspark flame bolt
demon_art_pickpocket hand orb
demon_art_dread skull swarm
demon_art_step boot portal
demon_magic_sight eye circuit
demon_art_grave hands rise
demon_art_nightfall moon fall
demon_exorcism ghost cross
demon_possess mask arrow
demon_command crown chain
demon_threshold portal key
demon_deal scroll flame
demon_judge scales cross
demon_soul_sight heart eye
demon_death_ward skull shield
demon_humility crown fall
demon_charity hands heart
demon_chastity hand shield
demon_kindness heart aura
demon_temperance chalice seal
demon_patience hourglass eye
demon_diligence hammer bolt
demon_pride crown rays
demon_greed hand coin
demon_lust heart chain
demon_envy mask echo
demon_gluttony jaws orb
demon_wrath fist flame
demon_sloth hourglass ice
demon_wish lamp rays
demon_prank mask spark
demon_beast claws fangs
spell_rime_splinter shard ice
spell_wayfarers_pulse boot pulse
spell_campfire_spark campfire spark
spell_hammer_echo hammer echo
spell_aions_tactical_withdrawal boot smoke
spell_floor_tax coin crack
spell_lesser_public_humiliation face rise
spell_recreational_sneezing face wind
spell_glimmer_sight eye glint
spell_river_gills gills water
spell_root_tide root wave
spell_sapbound_renewal leaf heart
spell_prism_shear prism slash
spell_veiled_footfall boot veil
spell_favour_of_cinders shield flame
spell_debt_of_ashes scroll fall
spell_mutual_aid hands cross
spell_glacier_stamp shard crack
magic_sense eye mist
""")
palettes={
 'PHYSICAL':('#463d40','#8c7775','#d9c5ac','#fff2d2'), 'EARTH':('#523c26','#927044','#d9a965','#ffedb5'),
 'TAO':('#234c51','#389c94','#73e6d0','#e2fff0'), 'WIND':('#364b5d','#7cabbf','#b4e9ee','#f5ffff'),
 'FIRE':('#692c30','#c44b2e','#ff913e','#ffe8a1'), 'ICE':('#344977','#6591d4','#a1dfff','#f0ffff'),
 'WATER':('#204d72','#3585bd','#61d3ee','#d7ffff'), 'LIGHTNING':('#423578','#846acb','#c7aeff','#fff4b5'),
 'LIGHT':('#705122','#c49b44','#f3d976','#fffad5'), 'DARK':('#332840','#7950a1','#bf92e6','#f0d8fc'),
 'NATURE':('#365b32','#659c4a','#b1dc73','#f4ffd0'), 'HEALING':('#582a45','#af6489','#f5a9b3','#fff0ce'),
 'PSYCHIC':('#552b69','#a366b6','#f0b4e8','#fff0ff'), 'SOUND':('#294958','#519aa8','#a2dfd8','#efffff'),
}
skills={}
for filename in ['universal_skills_claude','race_skills','spells']:
    skills.update((s['id'],s) for s in json.loads((DATA/(filename+'.json')).read_text())['skills'])
skills['magic_sense']={'name':'Magic Sense','theme':'TAO'}
assert len(MARKS)==100 and all(k in skills for k in MARKS)
outline='#161c28'
def glyph(subject,accent,theme):
    im=Image.new('RGBA',(16,16));d=ImageDraw.Draw(im)
    low,mid,base,hi=palettes[theme]
    def p(pts,fill=base):d.polygon(pts,fill=fill,outline=outline)
    def line(pts,fill=base,w=1):
        d.line(pts,fill=outline,width=w+2,joint='curve');d.line(pts,fill=fill,width=w,joint='curve')
    def ink(pts,fill=hi,w=1):d.line(pts,fill=fill,width=w,joint='curve')
    def dot(x,y,c=hi):d.point((x,y),fill=c)
    def oval(box,fill=mid):d.ellipse(box,fill=fill,outline=outline)
    def rect(box,fill=base):d.rectangle(box,fill=fill,outline=outline)
    # Pixel-sized shapes with geometric outlines and separately shaded facets.
    if subject=='blade':
        p([(2,11),(10,2),(13,1),(13,5),(5,13)]);ink([(4,11),(12,3)])
        line([(1,9),(6,14)],mid);line([(3,12),(1,14)],low,2)
    elif subject=='axe':
        line([(3,13),(10,3)],mid,2);p([(7,2),(12,1),(14,5),(12,9),(8,7)]);ink([(9,3),(12,3),(13,5)])
    elif subject=='boot':
        p([(5,2),(10,2),(10,7),(12,9),(14,9),(14,12),(12,14),(3,14),(3,11),(5,8)])
        ink([(6,3),(6,7),(4,11),(11,11)]);d.rectangle((5,12,12,13),fill=low)
    elif subject in ('torso','shield'):
        p([(2,3),(5,1),(8,3),(11,1),(14,3),(12,7),(11,7),(11,12),(8,14),(4,12),(4,7),(2,7)] if subject=='torso' else [(2,3),(8,1),(13,3),(13,8),(11,12),(8,14),(4,12),(2,8)])
        p([(4,4),(7,3),(7,12),(4,9)],mid);ink([(9,3),(11,4),(11,8),(8,12)])
    elif subject=='horn':
        p([(2,7),(5,5),(8,5),(13,2),(14,11),(9,9),(5,9),(3,11)]);ink([(4,7),(8,7),(12,4)])
    elif subject=='skull':
        oval((3,2,12,11),base);rect((5,9,10,13),mid)
        d.rectangle((5,5,6,7),fill=outline);d.rectangle((9,5,10,7),fill=outline);dot(7,9,low);ink([(6,10),(6,12)],hi)
    elif subject=='fist':
        p([(3,5),(4,3),(6,3),(7,2),(9,3),(11,3),(13,5),(13,9),(9,13),(5,13),(3,10)])
        ink([(4,5),(11,5)]);ink([(6,4),(6,7)],low);ink([(9,4),(9,7)],low);p([(3,8),(6,6),(9,8),(7,11),(4,11)],mid)
    elif subject=='heart':
        p([(1,5),(3,2),(6,2),(8,4),(10,2),(13,3),(14,6),(8,14),(2,8)])
        ink([(3,5),(4,3),(6,4)]);p([(4,8),(8,12),(12,8),(8,9)],mid)
    elif subject=='lotus':
        for pts in [[(7,12),(1,6),(2,4),(6,5)],[(8,12),(14,6),(13,4),(9,5)],[(7,11),(4,6),(8,1),(12,6),(9,11)]]:p(pts)
        ink([(3,12),(12,12)],mid);dot(8,4)
    elif subject in ('flame','campfire'):
        p([(3,13),(2,8),(5,9),(4,5),(8,1),(8,6),(11,4),(14,9),(12,13),(8,14)])
        p([(5,12),(7,7),(9,10),(11,12),(8,13)],mid);ink([(7,12),(8,10),(9,12)])
        if subject=='campfire':line([(2,14),(13,12)],low);line([(3,12),(12,14)],mid)
    elif subject in ('shard','prism'):
        p([(8,1),(12,4),(13,10),(7,14),(3,10),(4,5)]);p([(8,2),(8,8),(4,9),(5,5)],hi);p([(8,8),(12,10),(7,13)],mid)
        if subject=='prism':ink([(8,8),(14,5)],'#ef98ce');ink([(8,8),(14,10)],'#90dfff')
    elif subject=='droplet':
        p([(8,1),(11,5),(13,9),(12,12),(8,14),(4,12),(2,9),(5,5)]);ink([(5,8),(5,10),(7,12)]);dot(9,4)
    elif subject=='boulder':
        p([(4,3),(9,2),(13,5),(14,10),(10,13),(4,12),(2,7)]);p([(4,4),(9,3),(11,6),(6,8),(3,7)],hi);p([(6,8),(10,12),(13,9),(11,6)],mid)
    elif subject=='crescent':
        p([(2,9),(4,4),(9,1),(13,2),(9,4),(6,8),(8,10),(14,9),(11,13),(5,14)])
        ink([(4,8),(6,4),(10,2)])
    elif subject=='snow':
        for pts in [[(7,1),(7,14)],[(1,4),(14,11)],[(1,11),(14,4)],[(5,3),(7,5),(9,3)],[(5,12),(7,10),(9,12)]]:line(pts,base)
        dot(7,7)
    elif subject=='cross':
        p([(5,1),(10,1),(10,5),(14,5),(14,10),(10,10),(10,14),(5,14),(5,10),(1,10),(1,5),(5,5)])
        ink([(6,2),(6,6),(2,6)]);ink([(10,8),(13,8)],mid)
    elif subject in ('chain','portal'):
        if subject=='chain':
            for box in [(1,6,8,13),(7,2,14,9)]:
                d.ellipse(box,outline=outline,width=3);d.ellipse((box[0]+1,box[1]+1,box[2]-1,box[3]-1),outline=base,width=2)
            ink([(5,10),(10,5)])
        else:
            oval((2,1,13,14),low);d.ellipse((4,3,11,12),outline=hi,width=2);d.ellipse((6,5,9,10),fill=mid);ink([(3,4),(5,2)])
    elif subject=='bolt':
        p([(8,1),(3,8),(7,8),(5,14),(13,6),(9,6),(12,1)]);ink([(8,2),(5,7),(9,7),(7,11)])
    elif subject=='vial':
        p([(5,1),(10,1),(10,4),(13,8),(13,12),(11,14),(4,14),(2,12),(2,8),(5,4)])
        d.rectangle((4,9,11,12),fill=mid);ink([(5,7),(5,11)]);rect((5,1,10,3),low)
    elif subject=='orb':
        oval((2,2,13,13),mid);oval((4,4,11,11),base);oval((5,4,8,7),hi);ink([(3,10),(7,13),(11,11)],low)
    elif subject in ('eye','dragon_eye'):
        p([(1,8),(4,4),(8,2),(12,4),(14,8),(11,11),(7,13),(3,11)],base)
        oval((5,5,10,10),low)
        if subject=='dragon_eye':d.rectangle((7,4,8,11),fill=outline)
        else:oval((6,6,9,9),outline)
        dot(6,6);ink([(3,7),(5,4),(10,4)])
    elif subject=='feather':
        p([(3,12),(5,6),(11,1),(14,2),(13,7),(9,11),(5,12)]);line([(2,14),(11,4)],mid);ink([(6,9),(6,6),(10,4)])
    elif subject=='cloud':
        for b in [(1,7,7,13),(4,3,11,12),(8,5,14,13)]:oval(b,base)
        ink([(4,6),(6,4),(9,5)]);ink([(2,11),(13,11)],mid)
    elif subject=='claws':
        for i in range(3):p([(2+i*4,3+i%2),(4+i*4,2+i%2),(5+i*4,7),(2+i*4,13),(2+i*4,8)])
        ink([(3,5),(3,9)],hi)
    elif subject=='wings':
        p([(7,7),(2,1),(1,5),(2,10),(4,9),(6,13)]);p([(8,7),(13,1),(14,5),(13,10),(11,9),(9,13)])
        ink([(2,4),(5,8),(6,11)]);ink([(13,4),(10,8),(9,11)])
    elif subject=='tail':
        line([(2,3),(5,3),(9,5),(11,8),(10,11),(6,12),(4,10)],mid,3);p([(1,2),(4,2),(4,5),(1,5)]);p([(4,7),(1,10),(5,13)])
    elif subject=='dragon_head':
        p([(3,3),(7,1),(8,4),(11,4),(12,7),(14,7),(14,10),(10,11),(9,13),(4,12),(2,7)])
        p([(3,2),(4,6),(1,5)],hi);ink([(6,6),(8,6)]);dot(7,6,outline);ink([(10,10),(13,9)],low)
    elif subject=='ghost':
        p([(3,13),(3,6),(5,3),(8,1),(11,3),(13,6),(13,13),(10,11),(8,14),(5,11)])
        oval((5,6,7,8),outline);oval((9,6,11,8),outline);dot(6,4)
    elif subject in ('hand','hands'):
        p([(3,11),(2,6),(4,5),(5,8),(5,2),(7,2),(7,7),(9,3),(10,4),(9,9),(12,6),(13,8),(11,12),(7,14)])
        ink([(6,9),(7,12),(10,10)],mid)
        if subject=='hands':p([(1,3),(4,3),(4,5),(1,7)],hi);p([(10,2),(14,4),(13,6),(10,4)],mid)
    elif subject=='moon':
        p([(9,1),(5,2),(2,5),(2,10),(6,14),(11,13),(14,9),(10,10),(7,8),(6,5)])
        ink([(5,4),(3,7),(4,10)])
    elif subject=='mask':
        p([(2,2),(7,4),(13,2),(14,7),(11,12),(8,14),(4,12),(1,7)])
        d.line([(3,6),(6,7)],fill=outline,width=2);d.line([(9,7),(12,6)],fill=outline,width=2);ink([(5,10),(8,12),(11,10)],low)
    elif subject=='crown':
        p([(1,4),(4,6),(7,1),(11,6),(14,4),(13,12),(2,12)]);ink([(3,10),(12,10)]);dot(7,5)
    elif subject=='scroll':
        p([(3,2),(12,2),(13,4),(11,5),(11,12),(8,14),(2,14),(4,11),(4,5),(2,4)])
        ink([(6,5),(9,5),(6,7),(9,7),(6,9)],low);ink([(3,3),(11,3)])
    elif subject=='scales':
        line([(7,2),(7,13)],mid,2);line([(2,5),(13,5)],base);line([(2,5),(1,9)],base);line([(13,5),(14,9)],base)
        p([(1,9),(5,9),(3,12)]);p([(10,9),(14,9),(12,12)]);rect((4,12,10,14),mid)
    elif subject=='chalice':
        p([(2,2),(13,2),(12,7),(9,10),(9,12),(12,13),(12,14),(3,14),(3,13),(6,12),(6,10),(3,7)])
        ink([(4,3),(5,7),(7,8)])
    elif subject=='hourglass':
        rect((3,1,12,3),mid);rect((3,12,12,14),mid);p([(4,3),(11,3),(9,7),(11,12),(4,12),(6,7)])
        p([(5,4),(10,4),(7,7)],low);p([(5,11),(10,11),(7,8)],mid)
    elif subject=='hammer':
        line([(3,13),(10,6)],mid,3);p([(5,1),(11,1),(14,4),(11,8),(5,8),(3,5)]);ink([(5,2),(10,2),(12,4)])
    elif subject=='jaws':
        p([(2,3),(13,3),(14,6),(11,8),(4,8),(1,6)],mid);p([(2,12),(13,12),(14,9),(11,7),(4,7),(1,9)],base)
        for x in (3,7,11):p([(x,5),(x+1,8),(x+2,5)],hi);p([(x,10),(x+1,7),(x+2,10)],hi)
    elif subject=='lamp':
        p([(2,11),(5,8),(6,5),(10,5),(10,8),(14,8),(10,12),(4,13)]);line([(5,8),(2,7),(1,9)],mid);ink([(6,6),(9,6),(10,9)])
    elif subject=='coin':
        oval((3,2,12,13),base);d.ellipse((5,4,10,11),outline=mid,width=1);ink([(7,5),(9,7),(7,10),(5,7),(7,5)])
    elif subject=='face':
        oval((2,2,13,13),base);dot(5,6,outline);dot(10,6,outline);oval((6,8,10,11),low)
    elif subject=='gills':
        p([(6,1),(10,2),(13,7),(11,12),(8,14),(4,12),(2,7),(4,3)],mid)
        for y in (4,7,10):ink([(3,y),(6,y+1)],hi);ink([(9,y+1),(12,y)],hi)
    elif subject=='root':
        line([(8,2),(8,7),(3,13)],base,2);line([(8,7),(12,12)],mid,2);line([(7,8),(7,14)],base);line([(5,10),(1,10)],mid);line([(10,10),(14,7)],base)
    elif subject=='leaf':
        p([(2,12),(3,6),(7,3),(13,1),(14,6),(11,11),(5,13)]);line([(2,14),(11,4)],mid);ink([(7,9),(7,6),(10,5)])
    else:raise ValueError(subject)
    # A second small pictorial accent indicates delivery or effect. The accents are foreground pixels only.
    accents={
 'swirl':[(1,4),(2,2),(5,1),(8,1)],'thrust':[(1,4),(3,4),(4,3),(3,2)],'back':[(4,8),(1,8),(3,6),(1,8),(3,10)],
 'rivet':[(2,11),(3,11),(3,12)],'rays':[(1,3),(3,4),(1,5)],'aura':[(12,1),(14,3),(14,5)],'slash':[(1,3),(4,1),(6,1)],
 'rise':[(13,6),(13,1),(11,3),(13,1),(15,3)],'impact':[(1,1),(3,3),(1,5)],'bolt':[(12,1),(10,5),(13,5),(11,8)],
 'crack':[(1,14),(4,12),(5,14),(8,12)],'shield':[(11,2),(14,3),(14,6),(12,8),(10,6),(10,3),(11,2)],
 'cut':[(1,9),(4,8),(3,11),(6,10)],'heart':[(10,2),(12,3),(14,2),(14,5),(12,7),(10,5),(10,2)],
 'breath':[(1,3),(4,3),(5,1)],'trail':[(1,2),(4,2),(2,4)],'burst':[(1,2),(3,3),(1,4)],'knot':[(11,11),(14,14),(11,14),(14,11)],
 'ring':[(12,1),(14,3),(14,5),(12,6)],'circuit':[(1,2),(4,2),(4,4),(6,4)],'cross':[(13,1),(13,5),(11,3),(15,3)],
 'fall':[(1,1),(1,5),(3,3),(1,5),(0,3)],'flame':[(11,1),(13,0),(12,3),(14,3),(13,6),(11,5),(11,1)],
 'alert':[(13,1),(13,4)],'moon':[(13,0),(11,2),(11,5),(14,6)],'water':[(1,14),(3,12),(6,14),(9,12),(13,14)],
 'cradle':[(1,11),(3,14),(12,14),(14,11)],'skull':[(1,1),(4,1),(4,4),(3,4),(3,5),(1,5),(1,1)],'pull':[(14,10),(10,10),(12,8),(10,10),(12,12)],
 'glint':[(13,1),(13,5),(11,3),(15,3)],'wings':[(1,1),(4,3),(5,6)],'fade':[(1,10),(1,12),(3,14)],'orb':[(12,1),(14,1),(15,3),(14,5),(12,5),(11,3),(12,1)],
 'swarm':[(1,1),(1,3),(3,1),(3,3)],'portal':[(12,1),(14,3),(14,6),(12,8)],'arrow':[(10,1),(14,1),(12,3),(14,1),(12,0)],
 'chain':[(1,1),(3,1),(4,3),(2,5),(1,3),(1,1)],'key':[(11,1),(14,1),(14,4),(12,4),(12,7),(14,7)],
 'seal':[(10,11),(14,11),(14,14),(10,14),(10,11)],'eye':[(10,2),(12,1),(15,3),(12,5),(10,2)],
 'coin':[(11,1),(14,1),(15,4),(13,6),(10,4),(11,1)],'echo':[(1,3),(3,5),(3,8),(1,10)],'ice':[(12,10),(12,14),(10,12),(14,12)],
 'spark':[(1,1),(1,5),(0,3),(3,3)],'fangs':[(1,12),(3,15),(5,12),(8,15),(10,12)],
 'pulse':[(0,11),(3,11),(5,8),(7,14),(9,11),(14,11)],'smoke':[(1,2),(3,1),(5,2),(7,1)],'wind':[(1,4),(4,4),(5,2),(8,2)],
 'wave':[(1,6),(4,3),(7,6),(10,3),(14,6)],'veil':[(1,3),(3,4),(2,7),(4,8)],'mist':[(0,2),(4,2),(6,1),(10,1)]
 }
    pts=accents[accent];ink(pts,hi);dot(*pts[-1])
    if accent=='alert':dot(13,6)
    # One pixel rim glint and shadow are intrinsic to the subject, not a backing plate.
    return im
sheet=Image.new('RGBA',(160,160))
for idx,(id,(sub,accent)) in enumerate(MARKS.items()):
    g=glyph(sub,accent,skills[id]['theme']);sheet.alpha_composite(g,((idx%10)*16,(idx//10)*16))
assert len({glyph(sub,a,skills[k]['theme']).tobytes() for k,(sub,a) in MARKS.items()})==100
sheet.save(ART/'skill_batch_01.png',optimize=True)
manifest={'glyphs':[{'id':k,'name':skills[k]['name'],'subject':s,'accent':a,'theme':skills[k]['theme']} for k,(s,a) in MARKS.items()]}
(ROOT/'docs/art/skill_batch_01.json').write_text(json.dumps(manifest,indent=2)+'\n')
print('100 distinct transparent glyphs')
