"""Generate original cuboid smithing models. Metal, fittings and wraps have independent tint channels."""
from pathlib import Path
import json
root=Path(__file__).resolve().parents[1]/'src/main/resources/assets/eternia'
def save(name,data):
    p=root/(name+'.json')
    p.parent.mkdir(parents=True,exist_ok=True)
    p.write_text(json.dumps(data,separators=(',',':')).replace('},{"from"', '},\n{"from"')+'\n')
def box(x,y,z,w,h,d,tint=-1,texture='silver'):
    faces={}
    for side in ('north','south','up','down','west','east'):
        face={'texture':'#'+texture,'uv':[6,6,9,8] if side in ('north','south') else [6,8,9,9]}
        if tint>=0:face['tintindex']=tint
        faces[side]=face
    elements.append({'from':[x,y,z],'to':[round(x+w,3),round(y+h,3),round(z+d,3)],'faces':faces})
def strip(x,y,w,h,thick,tint,texture='silver'):
    box(x,y,8-thick/2,w,h,thick,tint,texture)
tex={'silver':'minecraft:item/iron_ingot','rim':'minecraft:item/netherite_ingot','shine':'minecraft:item/quartz','particle':'minecraft:item/iron_ingot'}
display=json.loads((root/'models/item/forging/hihiirokane_blade_held.json').read_text())['display']
display['gui']={'rotation':[0,0,-40],'translation':[0,-2,0],'scale':[.77,.77,.77]}
tints=[{'type':'minecraft:custom_model_data','index':i,'default':col} for i,col in enumerate((0x6eece8,0x9676b6,0x423345))]
for tool in ('sword','axe','pickaxe'):
    elements=[]
    h=6 if tool=='sword' else 12
    strip(7.36,1,1.28,h,1.3,2)
    for i in range(h-1):
        strip(7.28,i+1.25,1.44,.25,1.45,2,'rim')
    strip(7,0,2,1.05,2,1)
    strip(7.38,.17,1.24,.43,2.05,0)
    if tool=='sword':
        strip(6.6,7,2.8,9,1.12,0)
        strip(6.51,7.8,.4,8.2,1.19,0,'shine')
        strip(8.96,7.8,.48,8.2,1.18,0,'rim')
        strip(7.6,7.1,.65,8.9,1.25,0,'rim')
        strip(7.76,8,.27,6.5,1.3,0)
        for i in range(3):strip(6.9+.32*i,16+i,2.2-.64*i,1,1.08,0)
        strip(4,6,8,1,1.8,1)
        for a in [3.6,11.2]:
            strip(a,5.5,1.2,1.3,2,1)
            strip(a+.3,5.7,.6,.64,2.06,0)
        strip(6.7,5.6,2.6,2.15,2.1,1)
        strip(7.4,6.1,1.2,1.2,2.14,0,'shine')
    else:
        strip(6.7,11.5,2.6,3.6,2.6,1)
        strip(7.3,12.3,1.4,1.7,2.7,2)
        if tool=='pickaxe':
            for i in range(6):
                height=3-i*.32
                for a in [5.7-i,9.3+i]:
                    bottom=12.3-i*i*.125
                    strip(a,bottom,1,height,2-i*.2,0)
                    strip(a,bottom+height-.32,1,.32,2.04-i*.2,0,'shine')
        else:
            strip(4.7,12,2,2.4,2,0)
            for i in range(5):
                y=11-i*.7;h=3.7+i*1.03
                strip(9.3+i,y,1,h,2-i*.28,0)
                strip(9.3+i,y,1,.37,2.02-i*.28,0,'shine')
            strip(14.3,8.9,.56,6.5,.7,0,'shine')
    name='forged_'+tool
    save('models/item/'+name,{'textures':tex,'display':display,'elements':elements})
    save('items/'+name,{'model':{'type':'minecraft:model','model':'eternia:item/'+name,'tints':tints}})
save('items/orichalcum_sword',{'model':{'type':'minecraft:model','model':'eternia:item/forged_sword','tints':tints}})
elements=[]
for a,b,w,h,t in [(1,3,14,7,1),(2,4,12,7,0),(4,5,8,7,-1),(2,3,3,2,1),(8,5,3,2,0)]:
    strip(a,b,w,h,6+(a+b)*.2,t,'silver' if t>=0 else 'shine')
save('models/item/star_ingot',{'textures':tex,'elements':elements,'display':{'gui':{'rotation':[20,28,0],'scale':[.86,.86,.86]}}})
save('items/orichalcum_ingot',{'model':{'type':'minecraft:model','model':'eternia:item/star_ingot','tints':tints}})
elements=[]
box(0,0,0,16,16,16,-1,'rock')
for i,(a,b,h) in enumerate([(3,3,6),(6,8,5),(9,6,4),(11,3,5),(2,10,4),(7,3,3)]):
    t=['vein','pale','violet'][i%3]
    box(a,b,-.05,2,h,16.1,-1,t)
    box(-.05,b,a,16.1,h,2,-1,t)
    box(a,-.05,b,2,16.1,h,-1,t)
save('models/block/star_fragment',{'parent':'minecraft:block/block','textures':{'rock':'minecraft:block/obsidian','particle':'minecraft:block/obsidian','vein':'minecraft:block/diamond_block','pale':'minecraft:block/calcite','violet':'minecraft:block/amethyst_block'},'elements':elements})
