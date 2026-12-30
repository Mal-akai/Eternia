package eternia.artisans;
import java.util.*;
import net.minecraft.nbt.CompoundTag;
public class TaoTest {
 public static void main(String[] args) {
  var d=new CompoundTag();
  assert Tao.migrate(d,100);
  var m=new Pathways.Pool(d,100);
  assert m.max()==200&&m.current()==200;
  m.pay(20);m.pay(24);
  assert m.current()==156;
  assert !Tao.migrate(d,100)&&new Pathways.Pool(d.copy(),139).current()==156;
  try{m.pay(157);throw new AssertionError();}catch(IllegalArgumentException ok){}
  var old=new CompoundTag();
  old.putInt("mana",250);old.putInt("manaLeft",12);old.putLong("manaTime",100);
  old.putInt("aura",140);old.putInt("auraLeft",32);old.putLong("auraTime",80);
  Tao.migrate(old,140);
  var converted=new Pathways.Pool(old,140);
  assert converted.max()==390&&converted.current()==49;
  assert !old.contains("aura")&&!old.contains("mana");
  var stat=new Meditation.Stat(d,"tao");
  stat.grow(5);
  assert m.max()==205&&m.current()==156;
  assert Focus.allowance(205,5,50)==0&&Focus.amount(50,60000)==5;
  assert Tao.capacity(Integer.MAX_VALUE)==10000;
  for(int cap=200;cap<=400;cap+=50)
   for(int a=-1;a<=64;a++){
    boolean valid=a>=0&&a<64&&a%4<3&&(a/4)%4<3&&a/16<3&&(a%4+(a/4)%4+a/16)<=2+(cap-200)/50;
    assert Soul.valid(a,cap)==valid;
   }
  assert !Soul.allowed(Soul.MUSIC,Formula.FROST);
  assert Soul.allowed(Soul.MUSIC,Formula.CHORD);
  for(var soul:Soul.values())for(var f:Formula.values()){
    if(Soul.allowed(soul,f))assert Soul.aligned(soul,f);
    var r=new CompoundTag();
    r.putIntArray("writer",new int[]{1,2,3,4});r.putInt("paid",f.cost);
    r.putString("word",soul.name());r.putString("formula",f.name());
    assert Soul.authorises(r,f)==Soul.allowed(soul,f);
    r.putInt("paid",f.cost-1);assert !Soul.authorises(r,f);
  }
  var ledger=new CompoundTag();
  var seal=new CompoundTag();seal.putIntArray("writer",new int[]{1,2,3,4});seal.putString("word","STILLNESS");
  seal.putString("formula","FROST");seal.putInt("paid",24);
  ledger.put("id",seal);ledger=ledger.copy();
  assert Soul.authorises(ledger.getCompoundOrEmpty("id"),Formula.FROST);
  ledger.remove("id");assert !Soul.authorises(ledger.getCompoundOrEmpty("id"),Formula.FROST);
  for(int mask=1;mask<128;mask++)for(int page=0;page<7;page++){
   int i=(page+1)%7;
   while((mask&(1<<i))==0)i=(i+1)%7;
   assert Formula.next(mask,page).ordinal()==i;
  }
  int packed=0;
  for(int i=0;i<11;i++)packed|=(1+i%5)<<(3*i);
  for(int i=0;i<11;i++)assert ((packed>>>(3*i))&7)==1+i%5;
  Random rng=new Random(93);int passed=0;
  for(int i=0;i<Glyph.lines.length;i++){
    var shape=Glyph.guide(i);var exact=Glyph.pack(shape);
    for(int j=0;j<Glyph.lines.length;j++)assert Glyph.matches(j,exact)==(i==j):i+"/"+j;
    assert !Glyph.matches(i,Glyph.pack(shape.reversed())):i;
    assert !Glyph.matches(i,new int[6]);
    assert !Glyph.matches(i,Glyph.pack(shape.subList(0,shape.size()/2)));
    for(int attempt=0;attempt<100;attempt++){
      var trace=new ArrayList<Glyph.P>();
      for(int k=1;k<shape.size();k++){
        var p=shape.get(k-1);var q=shape.get(k);
        for(int j=0;j<p.dist(q)/5;j++){
          var at=p.along(q,5*j/p.dist(q));
          trace.add(new Glyph.P(at.x()+rng.nextDouble(-2,2),at.y()+rng.nextDouble(-2,2)));
        }
      }
      trace.add(shape.getLast());
      if(Glyph.matches(i,Glyph.pack(trace)))passed++;
    }
  }
  var overflow=new CompoundTag();Tao.migrate(overflow,0);
  assert Tao.kill(overflow,100)==100 && Tao.current(overflow)==300;
  int previous=Tao.current(overflow);
  for(int i=0;i<5;i++){
    assert Tao.settle(overflow);
    assert Tao.current(overflow)<previous;
    previous=Tao.current(overflow);
  }
  assert overflow.getIntOr("tao",0)==201;
  int loops=0;
  while(Tao.current(overflow)>Tao.capacity(overflow.getIntOr("tao",0)) && loops++<100){
    Tao.settle(overflow);
  }
  assert loops<100 && overflow.getIntOr("tao",0)>201;
  assert Tao.current(overflow)==overflow.getIntOr("tao",0);
  var steady=new CompoundTag();Tao.migrate(steady,0);new Pathways.Pool(steady,0).pay(40);
  assert Tao.kill(steady,40)==40 && steady.getIntOr("assimilation",0)==40;
  for(int i=0;i<10;i++)Tao.settle(steady);
  assert steady.getIntOr("tao",0)==202 && Tao.current(steady)==200;
  var r=new CompoundTag();
  assert Ambient.draw(r,0,1000)==160 && Ambient.density(r,0)==0;
  assert Ambient.draw(r,199,4)==0 && Ambient.draw(r,200,4)==1;
  assert Ambient.density(r,400)==1;
  assert Ambient.density(r.copy(),40000)==160;
  assert Body.valid(2,0,200)&&!Body.valid(0x12,0,200)&&!Body.valid(2,1,200);
  assert Body.rank(2,1)==0 && Body.used(2)==2;
  assert !Body.valid(0xb,0,10000) && !Body.valid(11<<28,0,10000);
  assert eternia.power.Scaling.health(200)==1.06;
  int all=0;
  for(int i=0;i<6;i++)all=Circuits.replace(all,i,Circuits.cap(i));
  assert Circuits.valid(all)&&Circuits.used(all)*5==200;
  assert !Circuits.valid(Circuits.replace(all,1,7));
  assert !Circuits.allocation(2,0,1,200);
  assert Circuits.allocation(1,0,1,200);
  assert Circuits.allocation(0,0,all,10000);
  assert Body.valid(10<<28,0,10000);
  assert Resistance.tier(499)==0 && Resistance.tier(500)==1;
  assert Resistance.tier(250000)==5&&Resistance.tier(Integer.MAX_VALUE)==5;
  assert Resistance.multiplier(250000,false)==.5f && Resistance.multiplier(0,true)==0f;
  assert Resistance.next(500)==2500;
  var free=new CompoundTag();Tao.migrate(free,0);Cultivation.init(free);Tao.seal(free);free.putBoolean("monarch",true); // ascending: 3 ranks and 50 unspent points of each kind
  free.putInt("naturalPP",150);free.putInt("naturalBody",2);free.putInt("body",2);free.putInt("circuits",1);free.putInt("workers",50);
  assert Cultivation.ranks(free)==5&&Cultivation.ascend(free)==200&&Tao.max(free)==200&&!Tao.sealed(free)&&Cultivation.ranks(free)==0;
  assert !Tao.seal(free)&&!Cultivation.invest(free,1,0,0)&&!Cultivation.convert(free,1)&&!Cultivation.fuse(free,0);
  var host=new CompoundTag();Tao.migrate(host,0);assert Cultivation.init(host);
  assert !Cultivation.monarch(host)&&Cultivation.manaMax(host)==160&&Cultivation.staminaMax(host)==200; // the soul's own pool: 60 + 200/2
  assert !Cultivation.convert(host,1)&&!Cultivation.invest(host,0,0,1);
  host.putInt("naturalPP",100);
  assert Cultivation.invest(host,1,1,0); // natural physical rank + Stride
  assert !Cultivation.invest(host,0,1,0)&&!Cultivation.invest(host,1,0,0);
  assert Cultivation.join(host)&&!Cultivation.join(host);
  assert Cultivation.convert(host,20);
  assert Tao.capacity(host.getIntOr("tao",0))==180&&Tao.current(host)==180;
  assert Cultivation.workers(host)==200&&Cultivation.manaMax(host)==278&&Cultivation.mana(host)==0;
  assert !Cultivation.convert(host,180);
  assert Cultivation.fuse(host,50)&&Cultivation.workers(host)==150;
  assert Cultivation.invest(host,2,1,1);
  assert Cultivation.workers(host)==100&&Cultivation.fused(host)==50;
  assert Cultivation.manaMax(host)==228; // points built into a circuit still hold Mana
  var trainee=host.copy();trainee.putInt("aptitude",2);
  int held=Cultivation.workers(trainee);
  assert Training.practise(trainee,Training.Kind.MAGIKA,1000)==3&&Cultivation.workers(trainee)==held+3;
  assert Training.practise(trainee,Training.Kind.MAGIKA,1099)==0&&Training.practise(trainee,Training.Kind.BODY,1099)==1;
  trainee.putLong("struggleUntil",1200);
  assert Training.practise(trainee,Training.Kind.MAGIKA,1100)==6;
  trainee.putBoolean("monarch",false);assert Training.practise(trainee,Training.Kind.MAGIKA,9000)==0;
  assert !Cultivation.invest(host,1,1,1)&&!Cultivation.invest(host,2,1,0);
  assert !Cultivation.fuse(host,101)&&!Cultivation.payMana(host,1);
  host.putInt("manaBalance",100);assert Cultivation.payMana(host,20)&&Cultivation.mana(host)==80;
  int oldStamina=Cultivation.stamina(host);assert Cultivation.payStamina(host,10);
  assert Cultivation.stamina(host)==oldStamina-10;
  assert Cultivation.sever(host)&&!Cultivation.monarch(host);
  assert host.getIntOr("body",0)==1&&host.getIntOr("allocation",0)==1&&host.getIntOr("circuits",0)==0;
  assert Cultivation.natural(host)==100&&Cultivation.fused(host)==0&&Cultivation.workers(host)==0;
  assert Tao.capacity(host.getIntOr("tao",0))==180; // burned capacity never refunded
  var foreign=new CompoundTag();foreign.putIntArray("writer",new int[]{1,2,3,4});
  foreign.putString("word","MUSIC");foreign.putString("formula","FROST");foreign.putInt("paid",Formula.FROST.cost);
  assert !Soul.authorises(foreign,Formula.FROST);
  foreign.putString("source","magika");assert Soul.authorises(foreign,Formula.FROST);
  var ordinary=new CompoundTag();Tao.migrate(ordinary,0);Cultivation.init(ordinary);
  assert !Cultivation.enforce(ordinary,false)&&!Cultivation.monarch(ordinary);
  assert Cultivation.enforce(ordinary,true)&&Cultivation.monarch(ordinary)&&Soul.read(ordinary)!=null;
  assert !Cultivation.enforce(ordinary,true)&&!Cultivation.shatter(ordinary); // no voluntary bypass
  assert Cultivation.convert(ordinary,10);
  assert ordinary.getIntOr("tao",0)==190&&ordinary.getIntOr("workers",0)==100;
  assert Cultivation.sever(ordinary)&&Cultivation.destroyed(ordinary);
  assert !Cultivation.enforce(ordinary,true)&&!Cultivation.join(ordinary);
  var blocked=new CompoundTag();Tao.migrate(blocked,0);Cultivation.init(blocked);
  blocked.putString("word","MUSIC");blocked.putString("monarchPolicy","BLOCKED");
  assert !Cultivation.enforce(blocked,true)&&!Cultivation.monarch(blocked)&&!Cultivation.join(blocked);
  var special=new CompoundTag();Tao.migrate(special,0);Cultivation.init(special);
  special.putString("word","MUSIC");special.putString("monarchPolicy","DESTROYABLE");
  assert Cultivation.enforce(special,true)&&Cultivation.shatter(special);
  assert !Cultivation.enforce(special,true)&&Cultivation.destroyed(special)&&!Cultivation.monarch(special);
  special.putInt("naturalPP",500);special.putInt("exposure_FIRE",700);
  var reset=AdminCore.resetData(special,false,123);
  assert reset.getIntOr("tao",0)==200&&Cultivation.natural(reset)==0&&!reset.contains("exposure_FIRE");
  assert Soul.read(reset)==Soul.MUSIC&&Cultivation.destroyed(reset)&&Cultivation.policy(reset)==Cultivation.MonarchPolicy.DESTROYABLE;
  assert !Cultivation.enforce(reset,true);
  var reroll=AdminCore.resetData(special,true,123);
  assert Soul.read(reroll)!=Soul.MUSIC&&!Cultivation.destroyed(reroll)&&Cultivation.policy(reroll)==Cultivation.MonarchPolicy.STANDARD;
  assert Cultivation.enforce(reroll,true)&&Cultivation.workers(reroll)==0&&Cultivation.natural(reroll)==0;
  var registry=WordRegistry.DATA;
  assert registry.words().size()>=107&&registry.byId().size()>=108&&registry.rollingPool().size()>=7&&registry.abilities().size()>=22;
   var legacyKeys=java.util.Map.of("BREATH","BREATHE","MOTION","PROPEL","REVELATION","UNCOVER","STILLNESS","STILL","MUSIC","RESONATE");
   for(var entry:legacyKeys.entrySet()){
     var legacyJournal=new CompoundTag();legacyJournal.putString("word",entry.getKey());legacyJournal.putString("wordStage","TRUE_SOUL");
     var canonical=Soul.byName(entry.getValue());
     assert canonical!=null&&Soul.read(legacyJournal)==canonical&&Soul.byName(entry.getKey())==canonical;
     assert Soul.assign(legacyJournal)==canonical&&Soul.stage(legacyJournal)==WordRegistry.Stage.TRUE_SOUL;
     assert Soul.uiLabel(canonical.id()).startsWith(entry.getValue());
     assert !registry.words().containsKey(entry.getKey());
   }
   assert Soul.RESONATE.id()==6&&Soul.byId(1021)==Soul.RESONATE&&registry.byId().get(1021)==registry.byId().get(6);
   assert registry.rollingPool().stream().filter(w->w.key().equals("RESONATE")).count()==1;
   assert Soul.allowed(Soul.RESONATE,Formula.CHORD)&&!Soul.allowed(Soul.RESONATE,Formula.FROST);
  assert Soul.byName("CREATE")!=null&&!Soul.byName("CREATE").definition.rollable();
  assert Soul.byName("BURN").definition.meaning().contains("not transformation");
  assert Soul.byName("TRANSFER").definition.owner().equals("Mahō");
  assert Soul.byName("PROMOTE")==null;
  for(var w:registry.words().values())if(!w.status().equals("prototype"))assert !w.rollable();
  var identity=new CompoundTag();identity.putString("word","KINDLE");
  assert Soul.stage(identity)==WordRegistry.Stage.LATENT;
  assert Soul.KINDLE.displayId(identity)<0&&Soul.uiLabel(Soul.KINDLE.displayId(identity)).equals("Hidden Word / Fire");
  identity.putString("wordStage","TRUE_SOUL");
  assert Soul.KINDLE.displayId(identity)==Soul.KINDLE.id()&&Soul.uiLabel(Soul.KINDLE.displayId(identity)).contains("KINDLE");
  assert Soul.KINDLE.canExpress(identity)&&!Soul.allowed(Soul.KINDLE,Formula.FROST);
  assert WordRegistry.spellEnabled(Formula.FROST)&&Soul.aligned(Soul.STILLNESS,Formula.FROST)&&!Soul.aligned(Soul.KINDLE,Formula.FROST);
  assert !WordRegistry.nativeAllowed(Soul.byName("CREATE").definition,registry.abilities().get("authority_create"),WordRegistry.Stage.ENLIGHTENED);
  var unresolved=new CompoundTag();unresolved.putString("word","FUTURE_WORD");
  assert Soul.assign(unresolved).name().equals("UNKNOWN")&&unresolved.getStringOr("word","").equals("FUTURE_WORD");
  assert AdminCore.resetData(unresolved,false,0).getStringOr("word","").equals("FUTURE_WORD");
  var bad=new WordRegistry.Word(99999,"BAD","prototype","","bad","Fire",List.of("fire"),true,"STANDARD",List.of("native_frost"),"native_frost");
  var ws=new ArrayList<>(registry.words().values());ws.add(bad);
  try {WordRegistry.validate(ws.toArray(WordRegistry.Word[]::new),registry.abilities().values().toArray(WordRegistry.Ability[]::new));throw new AssertionError("wrong elemental link accepted");}
  catch(IllegalStateException expected){}
  ws.removeLast();ws.add(registry.words().get("KINDLE"));
  try {WordRegistry.validate(ws.toArray(WordRegistry.Word[]::new),registry.abilities().values().toArray(WordRegistry.Ability[]::new));throw new AssertionError("duplicate identity accepted");}
  catch(IllegalStateException expected){}
  System.out.println("107 canonical Word records + reserved legacy ID, 22 ability descriptors, verb aliases, stable identity, concealed Word, affinity validation and authority isolation OK.");
  System.out.println("Forced attachment, blocked and destroyable policy, permanent loss, progression reset and different Word reroll OK.");
  System.out.println("Permanent Tao conversion, native and bound investments, separate reserves, severance, external seals OK.");
  System.out.println("200 circuits and resistance caps OK.");
  System.out.println("Overflow settles, capacity adapts, ambient reservoir conserves transfers and attributes share budget.");
  System.out.println("Tao migration, 330 allocation cases, 49 affinity pairs, seals, 889 page selections, 18 patterns OK. Jitter accepted "+passed+"/1800.");
  assert passed>=1750;
  // Anti-farm (Harvest): full value for the first kills, diminishing after, recovering over time, per type.
  var h=new CompoundTag();long now=1000;
  for(int i=0;i<Harvest.FREE_KILLS;i++)assert Harvest.reward(h,"entity.minecraft.zombie",now,100)==100;
  int fifth=Harvest.reward(h,"entity.minecraft.zombie",now,100);
  assert fifth<100:"the kill after FREE_KILLS full-value kills is the first reduced one (reported by Aristotle, PR #2)";
  int prev=fifth,drops=0;
  for(int i=0;i<30;i++){int got=Harvest.reward(h,"entity.minecraft.zombie",now,100);assert got<=prev&&got>=1;if(got<prev)drops++;prev=got;}
  assert drops>0&&prev<=(int)Math.ceil(100*Math.max(Harvest.FLOOR,1/(1+Harvest.STEP*30)))+1:"value falls with repeated kills";
  assert prev>=(int)Math.floor(100*Harvest.FLOOR):"never below the floor";
  assert Harvest.reward(h,"entity.minecraft.skeleton",now,100)==100:"other types unaffected";
  long later=now+(long)Harvest.RECOVER_TICKS_PER_KILL*40;
  assert Harvest.preview(h,"entity.minecraft.zombie",later)==1.0:"fully recovered after enough time";
  assert Harvest.reward(h,"entity.minecraft.zombie",later,100)==100;
  for(int i=1;i<Harvest.FREE_KILLS;i++)assert Harvest.reward(h,"entity.minecraft.zombie",later,100)==100:"exactly FREE_KILLS full-value kills";
  long partial=later+(long)Harvest.RECOVER_TICKS_PER_KILL*2;
  for(int i=0;i<12;i++)Harvest.reward(h,"entity.minecraft.cow",partial,100);
  double mid=Harvest.preview(h,"entity.minecraft.cow",partial+(long)Harvest.RECOVER_TICKS_PER_KILL*4);
  assert mid>Harvest.preview(h,"entity.minecraft.cow",partial)&&mid<1.0:"recovery is gradual, not a reset";
  for(int i=0;i<200;i++)Harvest.reward(h,"entity.test."+i,partial+i,10);
  assert h.getCompoundOrEmpty("harvest").keySet().size()<=Harvest.MAX_TYPES:"ledger stays small";
  assert Harvest.reward(h,"x",now,0)==0&&Harvest.reward(h,"x",now,1)==1;
  System.out.println("Anti-farm kill ledger: full first kills, diminishing repeats, per-type, gradual recovery, bounded size OK.");
  {
  // Native creature souls: reproducible individual variation, rare anomalies, constructed reserves, conserved kill split.
  var a=eternia.life.CreatureSoul.roll(100,eternia.life.CreatureSoul.Origin.NATURAL,42L);
  var b=eternia.life.CreatureSoul.roll(100,eternia.life.CreatureSoul.Origin.NATURAL,42L);
  assert a.equals(b):"same seed, same soul";
  assert a.current()==a.capacity():"natural creatures start full";
  var made=eternia.life.CreatureSoul.roll(100,eternia.life.CreatureSoul.Origin.SPAWNER,42L);
  assert made.current()<=Math.ceil(made.capacity()*eternia.life.CreatureSoul.CONSTRUCTED_RESERVE)+1:"spawner creatures start low";
  double sum=0;int anomalies=0,weak=0,strong=0;int n=20000;
  for(int i=0;i<n;i++){var s2=eternia.life.CreatureSoul.roll(1000,eternia.life.CreatureSoul.Origin.NATURAL,i*7919L+13);sum+=s2.potential();if(s2.anomaly())anomalies++;if(s2.potential()<0.75)weak++;if(s2.potential()>1.33&&!s2.anomaly())strong++;
    assert s2.capacity()>=1&&s2.potential()>=eternia.life.CreatureSoul.POTENTIAL_MIN;}
  assert sum/n>0.9&&sum/n<1.4:"typical potential near the species prior, was "+sum/n;
  assert anomalies>20&&anomalies<150:"anomalies are rare but real: "+anomalies;
  assert weak>200&&strong>200:"some are born notably weak or strong";
  for(int cur:new int[]{0,1,7,100,12345})for(var how:eternia.life.Extraction.values())for(double f:new double[]{0,0.5,1}){int[] sp=how.split(cur,f);assert sp[0]+sp[1]==cur&&sp[0]>=0&&sp[1]>=0:"extraction conserves Tao";}
  assert eternia.life.Extraction.SOUL_DEVOURING.efficiency>eternia.life.Extraction.ORDINARY_KILL.efficiency:"devouring extracts more than a kill";
  assert !a.unbounded():"unbounded capacity is never rolled, only authored";
  var json=eternia.life.CreatureSoul.CODEC.codec().encodeStart(com.mojang.serialization.JsonOps.INSTANCE,a).getOrThrow();
  assert eternia.life.CreatureSoul.CODEC.codec().parse(com.mojang.serialization.JsonOps.INSTANCE,json).getOrThrow().equals(a):"soul save round-trip";
  assert eternia.life.SoulProfiles.typical("minecraft:zombie",20)==100&&eternia.life.SoulProfiles.typical("modded:thing",30)==150;
  int gifted=0,heroes=0,people=40000;
  for(int i=0;i<people;i++){var one=eternia.life.CreatureSoul.rollPerson(100,eternia.life.CreatureSoul.Origin.NATURAL,i*7919L+13);
    if(one.potential()>=eternia.life.CreatureSoul.HERO_FROM)heroes++;else if(one.potential()>=eternia.life.CreatureSoul.GIFTED_FROM)gifted++;else assert one.capacity()>=90&&one.capacity()<=110:"commoners are all alike";}
  assert gifted>800&&gifted<1200&&heroes>60&&heroes<145:"few are born for more: "+gifted+" gifted, "+heroes+" heroes of "+people;
  // Life stories: growth slows with age, caps hold, prey adds up, time away counts once, and a clock running backwards is harmless.
  var story=new eternia.life.LifeStory(100,0,1000,0,0,1000,false,java.util.Optional.empty(),0);
  long day=eternia.life.LifeStory.DAY;
  assert story.capacity(3,true,false)==100&&story.until(1000+day).capacity(3,true,false)==125&&story.until(1000+16*day).capacity(3,true,false)==200;
  assert story.until(1000+day).until(1000+day).equals(story.until(1000+day)):"the same time is never counted twice";
  assert story.until(0).lived()==0:"a clock running backwards adds nothing";
  assert story.until(1000+500*day).capacity(3,true,false)==300&&story.until(1000+500*day).capacity(3,false,false)==100:"cap; farmed creatures do not age";
  assert story.fed(40,2000,false).capacity(3,true,false)==140&&story.fed(5000,2000,false).capacity(eternia.life.LifeStory.NO_CAP,true,false)==5100:"prey counts, dragons have no cap";
  assert story.capacity(3,true,true)==30:"the young hold less";
  assert !story.hungry(1000+day-1)&&story.hungry(1000+day);
  var lived=story.fed(40,2000,true).resenting(java.util.UUID.randomUUID(),9000);
  var lj=eternia.life.LifeStory.CODEC.codec().encodeStart(com.mojang.serialization.JsonOps.INSTANCE,lived).getOrThrow();
  assert eternia.life.LifeStory.CODEC.codec().parse(com.mojang.serialization.JsonOps.INSTANCE,lj).getOrThrow().equals(lived):"life story save round-trip";
  System.out.println("Creature souls: variation (anomalies "+anomalies+"/"+n+"), constructed reserve, conserved kill split, save round-trip, species table OK.");
  }
 }
}
