package eternia.unique;

import eternia.death.Zones;
import eternia.power.Status;
import eternia.power.Vfx.Theme;
import eternia.progress.Crafts;
import eternia.progress.Packages;
import eternia.world.Cataclysm;
import java.util.*;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.resources.Identifier;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.event.entity.living.LivingChangeTargetEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.entity.living.MobEffectEvent;

/** Twenty formerly remixed paths. Each has its own bounded native skills. All ephemeral marks and guards expire, and
 * all climate operations go through Cataclysm's existing local-weather controls. No blocks, loot or copies are spawned. */
final class FourthLaws {
    private FourthLaws(){}
    static final List<String> IDS=List.of("path_reveal_transcendent","path_hide_mythic","path_hide_transcendent",
        "path_resonate_mythic","path_resonate_transcendent","path_weaken_mythic","path_weaken_transcendent",
        "path_guide_transcendent","path_release_mythic","path_release_transcendent","path_seal_mythic","path_seal_transcendent",
        "path_sense_mythic","path_sense_transcendent","path_echo_transcendent","path_heat_mythic","path_cool_mythic",
        "path_shape_mythic","path_shape_transcendent","path_shrink_mythic");
    private static final Theme[] THEMES={Theme.LIGHT,Theme.DARK,Theme.DARK,Theme.SOUND,Theme.SOUND,Theme.DARK,Theme.EARTH,Theme.LIGHT,
        Theme.WIND,Theme.WIND,Theme.DARK,Theme.TAO,Theme.LIGHT,Theme.LIGHT,Theme.SOUND,Theme.FIRE,Theme.ICE,Theme.EARTH,Theme.PHYSICAL,Theme.TAO};
    private static final Identifier ANCHOR=Identifier.fromNamespaceAndPath("eternia","fourth_law_anchor");
    private static final Map<UUID,State> ACTIVE=new LinkedHashMap<>();
    private static class State {
        final ServerPlayer p;final ServerLevel l;final int kind,mode; final Vec3 center;final long until;
        final Map<UUID,Integer> notes=new LinkedHashMap<>();
        UUID brand;int budget;boolean anchor;
        State(ServerPlayer p,int kind,int mode){this.p=p;this.kind=kind;this.mode=mode;l=p.level();center=p.position();until=Uniques.now(l)+(mode==5?280:200);}
        boolean active(){return p.isAlive()&&!p.isRemoved()&&p.level()==l&&Uniques.holds(p,IDS.get(kind))&&Uniques.now(l)<until&&!safe(p)&&!safe(l,center);}
        boolean contains(LivingEntity e){return e.isAlive()&&e.level()==l&&!safe(e)&&e.position().distanceToSqr(center)<=Math.pow(mode==5?14:10,2);}
    }
    static void skills(Map<String,Uniques.Skill> out){
        for(int i=0;i<IDS.size();i++)for(int k=1;k<=5;k++){
            int kind=i,mode=k;out.put(IDS.get(i)+"_"+k,new Uniques.Skill(THEMES[i],(p,power)->cast(p,kind,mode,power)));
        }
    }
    private static boolean safe(ServerLevel l,Vec3 at){return eternia.city.Capital.zone(l,BlockPos.containing(at))||Zones.at(l,at)==Zones.Zone.SAFE;}
    private static boolean safe(Entity e){return !(e.level() instanceof ServerLevel l)||safe(l,e.position());}
    private static List<LivingEntity> foes(ServerPlayer p,Vec3 at,double r){
        return Laws.around(p.level(),at,r).stream().filter(e->e!=p&&!safe(e)&&!Laws.friend(p,e)).toList();
    }
    private static List<LivingEntity> foes(ServerPlayer p,double r){return foes(p,p.position(),r);}
    private static List<LivingEntity> allies(ServerPlayer p,Vec3 at,double r){
        return Laws.around(p.level(),at,r).stream().filter(e->!safe(e)&&Laws.friend(p,e)).toList();
    }
    private static List<LivingEntity> allies(ServerPlayer p,double r){return allies(p,p.position(),r);}
    private static List<LivingEntity> all(ServerPlayer p,double r){return Laws.around(p.level(),p.position(),r).stream().filter(e->!safe(e)).toList();}
    private static LivingEntity aim(ServerPlayer p,double range){
        LivingEntity t=Laws.foe(p,range);return t!=null&&!safe(t)?t:foes(p,range).stream().min(Comparator.comparingDouble(e->e.distanceToSqr(p))).orElse(null);
    }
    private static void fx(LivingEntity e,Holder<MobEffect> f,int seconds,int level){Uniques.effect(e,f,seconds*20,level-1);}
    private static void show(LivingEntity e,int seconds){fx(e,MobEffects.GLOWING,seconds,1);}
    private static void survey(ServerPlayer p,double r,int seconds,boolean strip){
        var targets=foes(p,r);for(var t:targets){if(strip)t.removeEffect(MobEffects.INVISIBILITY);show(t,seconds);}
        Uniques.say(p,targets.size()+" hostile presence"+(targets.size()==1?"":"s")+" within "+(int)r+" blocks");
    }
    private static void compass(ServerPlayer p,LivingEntity e){
        if(e==null){Uniques.say(p,"No hostile presence nearby");return;}show(e,10);var d=e.position().subtract(p.position());
        String direction=Math.abs(d.x)>Math.abs(d.z)?(d.x>0?"east":"west"):(d.z>0?"south":"north");
        Uniques.say(p,e.getName().getString()+" • "+Math.round(d.length())+" blocks "+direction);
    }
    private static void vanish(List<LivingEntity> es,int seconds){for(var e:es)fx(e,MobEffects.INVISIBILITY,seconds,1);}
    private static void forget(ServerPlayer p,double r,boolean everyone){for(var e:foes(p,r))if(e instanceof Mob m&&m.getTarget()!=null&&(everyone||Laws.friend(p,m.getTarget())))Uniques.forget(m);}
    private static void hurt(ServerPlayer p,LivingEntity e,double n){
        if(safe(p)||safe(e)||Laws.friend(p,e)||!e.isAlive())return;
        State s=ACTIVE.get(p.getUUID());
        eternia.power.Element el=s==null?eternia.power.Element.NONE:s.kind==3||s.kind==4||s.kind==14?eternia.power.Element.SOUND:s.kind==15?eternia.power.Element.FIRE:eternia.power.Element.NONE;
        var src=p.damageSources().indirectMagic(p,p);eternia.power.Hit.of(src).element(el);
        e.damageCooldownTime=0;e.hurtServer(p.level(),src,eternia.progress.Might.later(p,e,(float)n));Laws.angers(p,e);
    }
    private static void wave(ServerPlayer p,Vec3 at,double r,double n){Laws.ring(p.level(),at,r,ParticleTypes.END_ROD);for(var e:foes(p,at,r))hurt(p,e,n);}
    private static void push(LivingEntity e,Vec3 at,double strength){if(Uniques.boss(e))return;Vec3 d=e.position().subtract(at).multiply(1,0,1).normalize();e.push(d.x*strength,.1,d.z*strength);}
    private static void restraints(LivingEntity e){Laws.unhold(e);e.setTicksFrozen(0);}
    private static boolean restraint(Holder<MobEffect> f){return f.equals(MobEffects.SLOWNESS)||f.equals(Status.PARALYSIS)||f.equals(Status.WEIGHED)||f.equals(Status.BURDENED);}
    private static void guard(State s,int n){s.budget=Math.max(0,n);}
    private static void note(State s,LivingEntity t){if(t!=null&&s.notes.size()<18){s.notes.merge(t.getUUID(),1,(a,b)->Math.min(3,a+b));show(t,8);}}
    private static void chord(State s,double power){
        for(var t:foes(s.p,14)){int n=s.notes.getOrDefault(t.getUUID(),0);if(n>0){s.notes.remove(t.getUUID());hurt(s.p,t,8*n*power);Laws.puff(t,ParticleTypes.SONIC_BOOM,1);}}
    }
    private static void echo(State s,Vec3 at,double r,double harm,float heal,int pulses,int interval){
        for(int i=0;i<pulses;i++){
            int due=i*interval;
            Runnable action=()->{if(ACTIVE.get(s.p.getUUID())!=s||!s.active()||safe(s.l,at))return; if(harm>0)wave(s.p,at,r,harm);if(heal>0)for(var a:allies(s.p,at,r))a.heal(heal);};
            Laws.ring(s.l,at,r,ParticleTypes.END_ROD);
            if(due==0)action.run();else Laws.later(s.p,due,action);
        }
    }
    private static boolean climate(State s,float heat,float wet,String label){
        String no=Cataclysm.local(s.p,label,heat,wet,20,2);if(no!=null)Uniques.say(s.p,no);return no==null;
    }
    private static boolean cast(ServerPlayer p,int kind,int mode,double power){
        if(safe(p))return Uniques.refuse(p,"This law is dormant in a safe place");
        State old=ACTIVE.get(p.getUUID());State s=new State(p,kind,mode);
        if(old!=null&&old.active()&&old.kind==kind){s.notes.putAll(old.notes);s.brand=old.brand;if(kind==5)s.budget=old.budget;}
        leave(p);ACTIVE.put(p.getUUID(),s);
        var target=aim(p,24);var near=foes(p,mode==5?14:10);var friends=allies(p,mode==5?14:10);var occupants=all(p,mode==5?14:10);
        switch(kind){
            case 0 -> {switch(mode){case 1->survey(p,24,8,false);case 2->compass(p,target);case 3->survey(p,18,8,true);case 4->survey(p,14,10,false);case 5->survey(p,32,14,true);}}
            case 1 -> {switch(mode){case 1->fx(p,MobEffects.INVISIBILITY,8,1);case 2->{forget(p,12,false);fx(p,MobEffects.INVISIBILITY,5,1);}case 3->{fx(p,MobEffects.SLOW_FALLING,8,1);fx(p,MobEffects.INVISIBILITY,8,1);}case 4->vanish(allies(p,8),7);case 5->{vanish(friends,12);forget(p,14,false);}}}
            case 2 -> {switch(mode){case 1->{forget(p,10,true);vanish(occupants,4);}case 2->vanish(occupants,8);case 3->{forget(p,10,true);}case 4->{vanish(occupants,7);if(target!=null){target.removeEffect(MobEffects.INVISIBILITY);show(target,10);}}case 5->{vanish(occupants,14);forget(p,14,true);}}}
            case 3 -> {switch(mode){case 1->{note(s,target);if(target!=null)hurt(p,target,6*power);}case 2->{for(var t:near){note(s,t);fx(t,MobEffects.SLOWNESS,4,1);}}case 3->chord(s,power);case 4->{if(target!=null)note(s,target);Laws.later(p,20,()->{if(ACTIVE.get(p.getUUID())==s&&s.active())chord(s,power);});}case 5->{for(var t:foes(p,12))note(s,t);chord(s,power);}}}
            case 4 -> {switch(mode){case 1->{for(var a:friends)a.heal(6);}case 2->wave(p,s.center,10,10*power);case 3->{if(climate(s,-.03f,.5f,"Rain Hymn"))Forecast.set(s.l,Forecast.Weather.RAIN,2400);}case 4->echo(s,s.center,10,8*power,4,2,20);case 5->echo(s,s.center,12,8*power,4,3,20);}}
            case 5 -> {switch(mode){case 1->{if(target!=null)target.removeEffect(MobEffects.STRENGTH);fx(p,MobEffects.STRENGTH,8,1);}case 2->{for(var e:near)fx(e,MobEffects.WEAKNESS,6,1);}case 3->{if(target!=null){if(target.hasEffect(MobEffects.STRENGTH)){target.removeEffect(MobEffects.STRENGTH);s.budget=Math.min(3,s.budget+1);}fx(target,MobEffects.WEAKNESS,6,1);}}case 4->{guard(s,Math.max(1,s.budget));fx(p,MobEffects.RESISTANCE,8,1);}case 5->{for(var e:foes(p,10)){if(e.hasEffect(MobEffects.STRENGTH)){e.removeEffect(MobEffects.STRENGTH);s.budget=Math.min(3,s.budget+1);}fx(e,MobEffects.WEAKNESS,6,1);}fx(p,MobEffects.STRENGTH,8,2);}}}
            case 6 -> {switch(mode){case 1->{for(var e:near){fx(e,MobEffects.SLOWNESS,6,1);fx(e,MobEffects.MINING_FATIGUE,6,2);}}case 2->{for(var e:near){e.removeEffect(MobEffects.STRENGTH);fx(e,MobEffects.WEAKNESS,6,2);}}case 3->{for(var e:near){e.removeEffect(MobEffects.SPEED);e.removeEffect(MobEffects.RESISTANCE);}}case 4->Laws.ring(s.l,s.center,10,ParticleTypes.ASH);case 5->{for(var e:near){e.removeEffect(MobEffects.STRENGTH);e.removeEffect(MobEffects.SPEED);fx(e,MobEffects.MINING_FATIGUE,6,2);}Laws.ring(s.l,s.center,14,ParticleTypes.ASH);}}}
            case 7 -> {switch(mode){case 1->compass(p,target);case 2->{fx(p,MobEffects.SPEED,8,2);fx(p,MobEffects.SLOW_FALLING,8,1);}case 3->{survey(p,18,10,false);compass(p,target);}case 4->{for(var a:friends)fx(a,MobEffects.SPEED,8,2);survey(p,12,8,false);}case 5->{survey(p,32,14,false);for(var a:friends)fx(a,MobEffects.SPEED,10,2);compass(p,target);}}}
            case 8 -> {switch(mode){case 1->restraints(p);case 2->{for(var a:allies(p,8))restraints(a);}case 3->{restraints(p);fx(p,MobEffects.SPEED,8,2);for(var e:near)push(e,s.center,1.1);}case 4->restraints(p);case 5->{for(var a:friends)restraints(a);for(var e:near)push(e,s.center,1.2);}}}
            case 9 -> {switch(mode){case 1->{for(var e:occupants)restraints(e);}case 2->{for(var e:occupants){restraints(e);e.clearFire();}}case 3->{for(var e:occupants)fx(e,MobEffects.SLOW_FALLING,8,1);}case 4,5->{for(var e:occupants)restraints(e);Laws.ring(s.l,s.center,mode==5?14:10,ParticleTypes.END_ROD);}}}
            case 10 -> {if(s.brand==null||mode==1||mode==5)s.brand=target==null?null:target.getUUID();var marked=near.stream().filter(e->e.getUUID().equals(s.brand)).findFirst().orElse(target);if(marked!=null){s.brand=marked.getUUID();show(marked,12);switch(mode){case 1->fx(marked,MobEffects.SLOWNESS,4,2);case 2->marked.removeEffect(MobEffects.STRENGTH);case 3->marked.removeEffect(MobEffects.RESISTANCE);case 4->guard(s,1);case 5->{hurt(p,marked,10*power);guard(s,3);}}}}
            case 11 -> {switch(mode){case 1->{for(var e:occupants)e.removeEffect(MobEffects.STRENGTH);}case 2->{for(var e:occupants)e.removeEffect(MobEffects.SPEED);}case 3->{for(var e:occupants)e.removeEffect(MobEffects.RESISTANCE);}case 4->Laws.ring(s.l,s.center,10,ParticleTypes.END_ROD);case 5->{for(var e:occupants){e.removeEffect(MobEffects.STRENGTH);e.removeEffect(MobEffects.SPEED);e.removeEffect(MobEffects.RESISTANCE);}Laws.ring(s.l,s.center,14,ParticleTypes.END_ROD);}}}
            case 12 -> {switch(mode){case 1->{survey(p,12,8,false);guard(s,1);}case 2->{compass(p,target);guard(s,2);}case 3->{survey(p,20,8,false);fx(p,MobEffects.SPEED,8,1);}case 4->guard(s,3);case 5->{survey(p,18,14,false);guard(s,4);}}}
            case 13 -> {switch(mode){case 1->{for(var a:friends){a.removeEffect(MobEffects.BLINDNESS);a.removeEffect(MobEffects.DARKNESS);}survey(p,14,8,false);}case 2->survey(p,28,10,false);case 3->{for(var a:friends)fx(a,MobEffects.SPEED,8,2);guard(s,2);}case 4->{survey(p,18,10,false);guard(s,3);}case 5->{survey(p,32,14,false);guard(s,6);}}}
            case 14 -> {switch(mode){case 1->echo(s,s.center,8,8*power,0,2,20);case 2->echo(s,target==null?s.center:target.position(),5,9*power,0,2,20);case 3->{for(var t:near)fx(t,MobEffects.SLOWNESS,4,2);Laws.later(p,20,()->{if(ACTIVE.get(p.getUUID())==s&&s.active())for(var t:foes(p,s.center,10))fx(t,MobEffects.SLOWNESS,4,2);});}case 4->echo(s,s.center,10,0,5,2,20);case 5->echo(s,s.center,12,7*power,0,4,20);}}
            case 15 -> {switch(mode){case 1->{p.clearFire();fx(p,MobEffects.FIRE_RESISTANCE,15,1);}case 2->{boolean day=s.l.canSeeSky(p.blockPosition())&&s.l.getSkyDarken()<4;wave(p,s.center,10,(day?12:8)*power);for(var e:near)e.igniteForSeconds(3);}case 3->{for(var a:friends){a.heal(5);fx(a,MobEffects.FIRE_RESISTANCE,10,1);}}case 4->{if(climate(s,.35f,-.1f,"Warm Soil"))Cataclysm.grow(p,6,8);}case 5->{wave(p,s.center,12,14*power);for(var e:near)e.igniteForSeconds(4);climate(s,.4f,-.1f,"Heart of the Sun");}}}
            case 16 -> {switch(mode){case 1->{p.clearFire();fx(p,MobEffects.RESISTANCE,10,1);}case 2->{for(var e:near){e.setTicksFrozen(Math.max(e.getTicksFrozen(),60));fx(e,MobEffects.SLOWNESS,3,1);}}case 3->{for(var a:friends){a.clearFire();fx(a,MobEffects.FIRE_RESISTANCE,10,1);}}case 4->climate(s,-.4f,.1f,"Cool Refuge");case 5->{for(var a:friends){a.clearFire();fx(a,MobEffects.FIRE_RESISTANCE,10,1);}for(var e:near)fx(e,MobEffects.SLOWNESS,4,2);climate(s,-.5f,.1f,"Glacial Refuge");}}}
            case 17 -> {switch(mode){case 1->guard(s,2);case 2->{var a=p.getAttribute(Attributes.KNOCKBACK_RESISTANCE);if(a!=null){a.addOrUpdateTransientModifier(new AttributeModifier(ANCHOR,.65,AttributeModifier.Operation.ADD_VALUE));s.anchor=true;}}case 3->{wave(p,s.center,5,10*power);for(var e:foes(p,5))push(e,s.center,1.2);}case 4->Crafts.heat(p,5);case 5->{guard(s,5);fx(p,MobEffects.RESISTANCE,14,1);}}}
            case 18 -> {switch(mode){case 1->{fx(p,MobEffects.SPEED,10,2);fx(p,MobEffects.JUMP_BOOST,10,2);}case 2->{fx(p,MobEffects.STRENGTH,10,2);guard(s,2);}case 3->Crafts.grantInk(p);case 4->{Conjured.sweep(p,true);int slot=p.getInventory().getFreeSlot();if(slot<0)return Uniques.refuse(p,"Clear a slot for the called blade");p.getInventory().setItem(slot,Conjured.sword(p,20+Math.min(100,Packages.level(p))*.16,60));}case 5->{fx(p,MobEffects.STRENGTH,14,1);fx(p,MobEffects.SPEED,14,1);fx(p,MobEffects.RESISTANCE,14,1);guard(s,4);}}}
            case 19 -> {switch(mode){case 1->{fx(p,MobEffects.SPEED,8,2);fx(p,MobEffects.SLOW_FALLING,8,1);}case 2->{for(var e:near)fx(e,MobEffects.SLOWNESS,3,3);}case 3->wave(p,target==null?s.center:target.position(),3,12*power);case 4->{for(var shot:Laws.shots(s.l,s.center,8))if(shot.getOwner()!=p&&!(shot.getOwner() instanceof LivingEntity o&&Laws.friend(p,o)))Laws.drop(shot);guard(s,3);}case 5->{Laws.ring(s.l,s.center,10,ParticleTypes.END_ROD);Laws.later(p,15,()->{if(ACTIVE.get(p.getUUID())==s&&s.active()){for(var e:foes(p,s.center,10)){push(e,s.center,-1.1);hurt(p,e,14*power);}}});}}}
            default->throw new IllegalArgumentException();
        }
        Laws.puff(p,ParticleTypes.END_ROD,8);return true;
    }
    static boolean active(ServerPlayer p,int kind,int mode){State s=ACTIVE.get(p.getUUID());return s!=null&&s.kind==kind&&s.mode==mode&&s.active();}
    static void incoming(LivingIncomingDamageEvent e){
        var v=e.getEntity();if(safe(v)||e.getAmount()<=0)return;
        if(!(e.getSource().getEntity() instanceof LivingEntity by)||safe(by)||by==v)return;
        for(State s:List.copyOf(ACTIVE.values())){
            if(!s.active())continue;
            if(s.kind==6&&s.mode>=4&&s.contains(v)&&s.contains(by)){e.setAmount(e.getAmount()*.75f);return;}
            boolean guarded=(s.kind==5&&s.mode==4||s.kind==12||s.kind==17||s.kind==18||s.kind==19)&&v==s.p
                ||s.kind==13&&s.contains(v)&&Laws.friend(s.p,v);
            if(guarded&&s.budget>0&&!Laws.friend(s.p,by)){s.budget--;e.setAmount(e.getAmount()*.65f);return;}
        }
    }
    static boolean refuses(MobEffectEvent.Applicable e){
        var who=e.getEntity();var f=e.getEffectInstance().getEffect();if(safe(who))return false;
        for(State s:List.copyOf(ACTIVE.values())){
            if(!s.active())continue;
            if(s.kind==8&&s.mode>=4&&who==s.p&&restraint(f))return true;
            if(s.kind==9&&s.mode>=4&&s.contains(who)&&restraint(f))return true;
            if(f.value().getCategory()==MobEffectCategory.BENEFICIAL){
                if(s.kind==10&&s.mode>=4&&s.budget>0&&who.getUUID().equals(s.brand)&&s.contains(who)){s.budget--;return true;}
                if(s.kind==11&&s.mode>=4&&s.contains(who))return true;
            }
        }return false;
    }
    static void target(LivingChangeTargetEvent e){
        var t=e.getNewAboutToBeSetTarget();if(t==null||safe(t))return;
        for(State s:ACTIVE.values())if(s.active()&&s.kind==2&&s.mode>=3&&s.contains(t)&&s.contains(e.getEntity())){e.setCanceled(true);return;}
    }
    static void tick(){
        for(State s:List.copyOf(ACTIVE.values())){
            if(!s.active()){leave(s.p);continue;}
            if(s.kind==0&&s.mode>=4&&s.l.getGameTime()%20==0)for(var e:foes(s.p,s.center,s.mode==5?32:14))show(e,2);
        }
    }
    static void leave(ServerPlayer p){
        var old=ACTIVE.remove(p.getUUID());if(old!=null&&old.anchor){var a=p.getAttribute(Attributes.KNOCKBACK_RESISTANCE);if(a!=null)a.removeModifier(ANCHOR);}
    }
    static void forgetAll(){for(var s:List.copyOf(ACTIVE.values()))leave(s.p);}
}
