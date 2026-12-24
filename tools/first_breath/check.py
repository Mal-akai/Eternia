from pathlib import Path
from tempfile import TemporaryDirectory
from subprocess import run
import json,re
root=Path('src/main')
reg=root/'resources/eternia/registry'
data=root/'resources/data/eternia'
assets=root/'resources/assets/eternia'
java=root/'java/eternia'
tool=Path('tools/first_breath')
files=['codex/GuidePanel','creation/Creation','creation/FirstBreath','creation/WhiteRoomScreen','progress/Progress','progress/Skills','progress/SkillsPanel','progress/ScrollArt','word/SpecPowers']
run(['java',tool/'Verify.java',*[java/(f+'.java') for f in files]],check=True)
read=lambda p:json.loads(p.read_text())
arts={s['id']:s for s in read(reg/'first_breath.json')['skills']}
assert len(arts)==15
for s in arts.values():
 assert 0<s['cost']<=40 and s['cd']>0 and all(x[0] in {'damage','effect','self','push','dash','freeze'} for x in s['do'])
birth=(java/'creation/FirstBreath.java').read_text()
creation=(java/'creation/Creation.java').read_text()
assert len(set(re.findall('"field_[a-z]+"',birth)))==12
seals={}
for ids,seal in re.findall('case (.*?) -> "(.*?)";',(java/'progress/ScrollArt.java').read_text()):
 assert (assets/f'items/scroll/{seal}.json').exists()
 for id in re.findall('"([^"]+)"',ids):seals[id]=seal
assert len(set(seals.values()))==12
def test(c):
 id=c['minecraft:custom_data']['skill']
 assert c['minecraft:item_model']=='eternia:scroll/'+seals[id] and not id.startswith('birth_')
 assert 'Skill Book' not in str(c)
seen=set()
for p in (data/'recipe/skill_manual').glob('*.json'):
 o=read(p);test(o['result']['components'])
 assert o['result']['components']['minecraft:custom_data']['skill']==p.stem
 recipe=tuple(sorted(o['ingredients']))
 assert recipe not in seen and 'minecraft:book' not in recipe and len(recipe)<=9
 seen.add(recipe)
 assert read(data/'advancement/recipes/skill_manual'/p.name)['rewards']['recipes']==['eternia:skill_manual/'+p.stem]
for p in (data/'loot_table/chests').glob('skill_manual*.json'):
 for entry in read(p)['pools'][0]['entries']:test(entry['functions'][0]['components'])
for id in re.findall('"field_[a-z]+"',birth):assert id.strip('"') in arts and id.strip('"') in seals
assert 'minecraft:item/enchanted_book' not in (assets/'items/skill_book.json').read_text()
assert 'startsWith("birth_")' in (java/'progress/Skills.java').read_text()
memories=re.findall('new Background\\("([^"]+)"',creation)
assert len(set(memories))==len(memories)==9
with TemporaryDirectory() as tmp:
 p=Path(tmp)/'Test.java'
 p.write_text('''import java.util.List;
class Test {
 public static void main(String[] args) {
  int states=0, sequences=0;
  assert !FirstBreath.selfTest().contains("PROBLEMS");
  for(var k:FirstBreath.KINDS)for(int j=0;j<3;j++)for(String memory:args)for(int rolls=0;rolls<=2;rolls++){
   String wire=FirstBreath.encode(k,j,memory,rolls);
   var seal=FirstBreath.decode(wire,rolls);
   assert seal.kind()==k && seal.memory().equals(memory) && seal.answer()==k.answers().get(j);
   assert FirstBreath.decode(wire,(rolls+1)%3)==null;
   states++;
   String[] actions={k.innate(),"gift",seal.answer().scroll()};
   for(int a=0;a<3;a++)for(int b=0;b<3;b++)if(a!=b){
    int mask=0, grants=0;
    for(int i:new int[]{a,a,b,3-a-b,b,a,3-a-b}){
     int next=FirstBreath.mark(mask,k.id(),"gift",actions[2],actions[i]);
     if(next==7&&mask!=7)grants++;
     mask=next;
    }
    assert grants==1 && mask==7;
    assert FirstBreath.mark(0,k.id(),"gift","","gift")==0;
    assert FirstBreath.mark(0,k.id(),"gift",actions[2],"other")==0;
    sequences++;
   }
  }
  for(String bad:new String[]{null,"human","human|3|warden|0","demon|-1|warden|2","dragon|0||0","ghost|0|warden|0","human|0|warden|0|extra","x".repeat(100)})
   for(int r=0;r<=2;r++)assert FirstBreath.decode(bad,r)==null;
  System.out.println(states+" seals, "+sequences+" simulated lesson sequences");
 }
}
''' +birth[birth.index('/**'):].replace('public final class','final class').replace('eternia.progress.Abilities.ALL.containsKey', 'java.util.Set.of('+','.join(json.dumps(k) for k in arts)+').contains'))
 run(['java','-ea',p,*memories],check=True)
print(len(seals),'scroll mappings and',len(seen),'unique recipes')
