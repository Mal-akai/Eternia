package eternia.unique;

import eternia.death.Zones;
import eternia.power.Status;
import eternia.power.Vfx.Theme;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.event.entity.living.LivingChangeTargetEvent;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.entity.living.LivingHealEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.entity.living.MobEffectEvent;

/**
 * Registry-order batch three: personal exceptions for Mythics and symmetric local laws for Transcendents.
 * No persistent entities, terrain edits, flight flags or teleport loops. One transient stance/zone per caster.
 * Mode names, descriptions, costs and cooldowns live in gift_paths.json. All numbers are provisional.
 */
final class ThirdLaws {
    private ThirdLaws() {}
    static final String TEMPEST="path_gather_transcendent", HOST="path_bind_mythic", CHAINS="path_bind_transcendent",
        LION="path_guard_mythic", THORNS="path_grow_mythic", FOREST="path_grow_transcendent",
        STRIDE="path_endure_mythic", STANDING="path_endure_transcendent", PULSE="path_mend_mythic",
        DAWN="path_purify_mythic", HOLY="path_purify_transcendent", HEARTH="path_kindle_mythic",
        CINDERS="path_kindle_transcendent", RIME="path_freeze_mythic", WINTER="path_freeze_transcendent",
        STILL="path_slow_mythic", DUSK="path_slow_transcendent", HALL="path_reflect_mythic",
        RETURN="path_reflect_transcendent", BEACON="path_reveal_mythic";
    static final List<String> IDS=List.of(TEMPEST,HOST,CHAINS,LION,THORNS,FOREST,STRIDE,STANDING,PULSE,DAWN,HOLY,HEARTH,CINDERS,RIME,WINTER,STILL,DUSK,HALL,RETURN,BEACON);
    private static final Identifier ANCHOR=Identifier.fromNamespaceAndPath("eternia","third_law_anchor");
    private static final Map<UUID,State> STATES=new LinkedHashMap<>();
    private static boolean reflecting, sharing;
    private record Pair(UUID by,UUID at) {}
    private record Count(long time,int n) {}

    private static final class State {
        final ServerPlayer p; final ServerLevel l; final String id; final int mode; final boolean field;
        final Vec3 at; final long start,until; final double radius;
        long lastHit,lastGift; float charge; UUID attacker;
        final Map<Pair,Count> repeats=new HashMap<>();
        final Map<UUID,Long> heals=new HashMap<>();
        final Map<UUID,Vec3> steps=new HashMap<>();
        final HashSet<UUID> saves=new HashSet<>();
        State(ServerPlayer p,String id,int n,double power){
            this.p=p; l=p.level();this.id=id;mode=n;field=id.endsWith("_transcendent");at=p.position();
            start=Uniques.now(l); until=start+Uniques.ticks(n==5?14:10,power); radius=n==5?14:n==1?8:11;
            lastHit=start;lastGift=start-20;
        }
        boolean active(){return p.isAlive()&&!p.isRemoved()&&p.level()==l&&Uniques.holds(p,id)&&Uniques.now(l)<until&&!safe(p)&&(!field||!safe(l,at));}
        boolean within(Entity e){return e.level()==l&&!e.isRemoved()&&!safe(e)&&e.position().distanceToSqr(at)<=radius*radius;}
        boolean contains(Entity e){return within(e)&&e.isAlive();}
        List<LivingEntity> all(){return Laws.around(l,at,radius).stream().filter(this::contains).toList();}
        boolean mode(int n){return mode==n||mode==5;}
    }
    static void skills(Map<String,Uniques.Skill> out){
        for(String id:IDS) for(int n=1;n<=5;n++){
            int mode=n; Theme theme=switch(id){
                case TEMPEST,STRIDE->Theme.WIND; case HOST,CHAINS,LION,STANDING,HALL,RETURN->Theme.PHYSICAL;
                case THORNS,FOREST->Theme.EARTH;case PULSE,DAWN,HOLY,BEACON->Theme.LIGHT;
                case HEARTH,CINDERS->Theme.FIRE;case RIME,WINTER,STILL,DUSK->Theme.ICE;default->Theme.TAO;};
            out.put(id+"_"+n,new Uniques.Skill(theme,(p,power)->cast(p,id,mode,power)));
        }
    }
    private static boolean safe(ServerLevel l,Vec3 at){return eternia.city.Capital.zone(l,BlockPos.containing(at))||Zones.at(l,at)==Zones.Zone.SAFE;}
    private static boolean safe(Entity e){return !(e.level() instanceof ServerLevel l)||safe(l,e.position());}
    private static State state(ServerPlayer p){var a=STATES.get(p.getUUID());return a!=null&&a.active()?a:null;}
    private static State personal(LivingEntity e){return e instanceof ServerPlayer p?state(p):null;}
    private static List<State> fields(ServerLevel l){return STATES.values().stream().filter(s->s.field&&s.l==l&&s.active()).toList();}
    private static boolean hostile(State s,LivingEntity e){return e!=s.p&&e.isAlive()&&e.level()==s.l&&!safe(e)&&!Laws.friend(s.p,e)&&!Doubles.is(e);}
    private static boolean still(LivingEntity e){return (e instanceof ServerPlayer p?p.getKnownMovement():e.getDeltaMovement()).horizontalDistance()<.06;}
    private static boolean shot(LivingIncomingDamageEvent e){return e.getSource().getDirectEntity() instanceof Projectile||e.getSource().is(DamageTypeTags.IS_PROJECTILE);}
    private static boolean melee(LivingIncomingDamageEvent e){return e.getSource().getEntity() instanceof LivingEntity a&&e.getSource().getDirectEntity()==a;}
    private static boolean cast(ServerPlayer p,String id,int mode,double power){
        if(safe(p))return Uniques.refuse(p,"Nothing works in a safe place");
        State old=state(p);float reserve=old!=null&&old.id.equals(id)?old.charge:0;
        leave(p);State s=new State(p,id,mode,power);s.charge=reserve;if(old!=null&&old.id.equals(id))s.attacker=old.attacker;STATES.put(p.getUUID(),s);
        if(s.field){
            Laws.ring(s.l,s.at,s.radius,ParticleTypes.END_ROD);
            Laws.tell(s.l,s.at,s.radius,name(id,mode)+": "+rule(id,mode));
        }else{
            if(id.equals(HOST)||id.equals(STRIDE)&&s.mode(4)) anchor(p,1);
            if(id.equals(STRIDE)) cleanseStride(s);
            if(id.equals(DAWN)||id.equals(BEACON)) cleanseSight(s);
            if(id.equals(BEACON)){Uniques.effect(p,MobEffects.NIGHT_VISION,220,0);survey(s);}
            if(id.equals(PULSE)&&mode==3&&s.charge>0){float spend=Math.min(8,s.charge);s.charge-=spend;p.heal(spend);}
            Uniques.say(p,name(id,mode));
        }
        return true;
    }
    private static String name(String id,int n){
        return switch(id){
            case TEMPEST->new String[]{"Crowd Shelter","Lone Thunder","Crosswind Screen","Shared Breath","Eye of the Tempest"}[n-1];
            case HOST->new String[]{"Unmoved","Stone Stance","Arrow Post","Blast Footing","Immovable Host"}[n-1];
            case CHAINS->new String[]{"Near Chain","Bowstring Bond","Shared Lifeline","Oath of Distance","Chains of Heaven"}[n-1];
            case LION->new String[]{"Courage","Brace the Heart","Lion's Answer","Second Roar","Lionheart Counter"}[n-1];
            case THORNS->new String[]{"Briar Skin","Barbed Embrace","Bloodroot","Long Briar","Forest of Thorns"}[n-1];
            case FOREST->new String[]{"Graft","Root Kinship","Shared Sap","Shelter of the Weak","First Forest"}[n-1];
            case STRIDE->new String[]{"Shake Off","Unbound Joints","Winter March","Sure Footing","Unbroken Stride"}[n-1];
            case STANDING->new String[]{"Stay the End","Sword's Mercy","Arrow's Mercy","Not Alone","Last One Standing"}[n-1];
            case PULSE->new String[]{"Overflow","Reservoir Skin","Pulse Back","Giver's Heart","Pulse of Life"}[n-1];
            case DAWN->new String[]{"Pure Blood","Morning Sight","Steady Spirit","Dawn Step","Blessed Dawn"}[n-1];
            case HOLY->new String[]{"One Blessing","One Burden","One of Each","Clean Slate","Holy Ground"}[n-1];
            case HEARTH->new String[]{"Warmth","Ember Skin","Shared Hearth","Cinder Strike","Solar Hearth"}[n-1];
            case CINDERS->new String[]{"Hot Hands","Flammable Wounds","Fevered Strength","Ash Limit","Crown of Cinders"}[n-1];
            case RIME->new String[]{"Rime Layers","Arrow Rime","Blade Rime","Cold Rebuke","Rime Knight"}[n-1];
            case WINTER->new String[]{"Keep Moving","Huddled Warmth","Brittle Ice","Frost Exchange","Absolute Winter"}[n-1];
            case STILL->new String[]{"Patience","Quiet Guard","Stillwater Cut","Measured Recovery","Stillwater Blade"}[n-1];
            case DUSK->new String[]{"Fading Blows","Fading Blades","Fading Arrows","Fading Recovery","Endless Dusk"}[n-1];
            case HALL->new String[]{"Arrow Mirror","Glass Guard","Blast Mirror","Stored Reflection","Hall of Mirrors"}[n-1];
            case RETURN->new String[]{"Blade Return","Arrow Return","Any Return","Heavy Price","Perfect Return"}[n-1];
            default->new String[]{"Clear Eye","Invisible Watch","Nearest Lantern","Truth Strike","All-Seeing Beacon"}[n-1];};
    }
    /** What it means for whoever stands in it. The others never saw the skill's description. */
    private static String rule(String id,int n){
        return switch(id){
            case TEMPEST->new String[]{"company softens blows","whoever stands alone hits harder","company softens shots","whoever stands alone heals half","stay together or suffer"}[n-1];
            case CHAINS->new String[]{"no blow from more than 6 blocks away","no shot from more than 3 blocks away","whoever stands alone can't heal","monsters can't hunt from afar","come close to fight or heal"}[n-1];
            case FOREST->new String[]{"half your healing goes to the nearest one hurt","whoever stands alone can't heal","half your healing is shared","half your healing goes to whoever is worst off","healing is shared, alone you can't heal"}[n-1];
            case STANDING->new String[]{"everyone survives one killing blow","everyone survives one killing blow from close combat","everyone survives one killing shot","with company you survive one killing blow","everyone survives one killing blow, then can't heal"}[n-1];
            case HOLY->new String[]{"one good effect each","one bad effect each","one good and one bad effect each","good effects keep bad ones out, and the other way round","one effect at a time"}[n-1];
            case CINDERS->new String[]{"whoever deals damage catches fire","whoever gets hurt catches fire","whoever burns hits harder","fire does 4 damage at most","every fight here burns"}[n-1];
            case WINTER->new String[]{"whoever stands still freezes","whoever stands alone freezes","whoever is very cold takes more damage","every blow chills both","keep moving, stay together"}[n-1];
            case DUSK->new String[]{"hitting the same target again does less","the same close blow again does less","the same shot again does less","healing again too soon does half","everything you repeat does less"}[n-1];
            case RETURN->new String[]{"close blows hurt whoever deals them","shots hurt whoever fires them","damage hurts whoever deals it","damage badly hurts whoever deals it","damage hurts whoever deals it"}[n-1];
            default->"it counts for everyone here";};
    }
    private static void anchor(ServerPlayer p,double strength){
        var a=p.getAttribute(Attributes.KNOCKBACK_RESISTANCE);
        if(a!=null)a.addOrUpdateTransientModifier(new AttributeModifier(ANCHOR,strength,AttributeModifier.Operation.ADD_VALUE));
    }
    private static float scale(float amount,double multiplier){return (float)Math.max(0,amount*multiplier);}
    private static void absorb(ServerPlayer p,float points){if(points<=0)return;float old=p.getAbsorptionAmount();Uniques.effect(p,MobEffects.ABSORPTION,100,points>=6?1:0);p.setAbsorptionAmount(Math.max(old,Math.min(8,points)));}
    private static int neighbors(State s,LivingEntity e,double radius){
        return (int)s.all().stream().filter(o->o!=e&&o.distanceToSqr(e)<=radius*radius).count();
    }
    private static void returnHarm(LivingEntity from, LivingEntity victim,float amount){
        if(reflecting||amount<=0||from==victim||safe(from)||safe(victim)||!victim.isAlive())return;
        reflecting=true;
        try{victim.damageCooldownTime=0;victim.hurtServer((ServerLevel)victim.level(),victim.damageSources().magic(),amount);}
        finally{reflecting=false;}
    }
    private static void burn(LivingEntity who,int ticks){who.setRemainingFireTicks(Math.max(who.getRemainingFireTicks(),ticks));}
    private static void chill(LivingEntity e,int ticks){e.setTicksFrozen(Math.min(e.getTicksRequiredToFreeze()+40,e.getTicksFrozen()+ticks));}
    private static void record(State s,LivingEntity by,float amount){
        if(by==s.p||!hostile(s,by)||s.p.damageCooldownTime>10)return;
        s.charge=Math.min(20,s.charge+Math.min(8,amount));s.attacker=by.getUUID();
    }
    private static float spend(State s,float max){float n=Math.min(s.charge,max);s.charge-=n;return n;}

    static void incoming(LivingIncomingDamageEvent e){
        if(reflecting||e.getAmount()<=0||!(e.getEntity().level() instanceof ServerLevel l)||safe(e.getEntity()))return;
        LivingEntity victim=e.getEntity(); LivingEntity by=e.getSource().getEntity() instanceof LivingEntity living?living:null;
        if(by!=null&&safe(by))return;
        boolean projectile=shot(e),melee=melee(e),fire=e.getSource().is(DamageTypeTags.IS_FIRE);
        State v=personal(victim),a=by==null?null:personal(by);
        if(v!=null&&!v.field){
            switch(v.id){
                case HOST->{
                    if(v.mode(2)&&still(victim)&&victim.onGround()||v.mode(3)&&projectile||v.mode(4)&&e.getSource().is(DamageTypeTags.IS_EXPLOSION))
                        e.setAmount(scale(e.getAmount(),.65));
                }
                case LION->{if(by!=null&&hostile(v,by)){record(v,by,e.getAmount());if(v.mode==2||v.mode==5)e.setAmount(scale(e.getAmount(),.7));}}
                case PULSE->{if(v.mode(2)&&v.charge>0)e.setAmount(Math.max(0,e.getAmount()-spend(v,Math.min(8,e.getAmount()*.5f))));}
                case HEARTH->{
                    if(fire){v.charge=Math.min(20,v.charge+Math.min(8,e.getAmount()));e.setCanceled(true);
                        if(v.mode(1)){float heal=spend(v,3);v.p.heal(heal);}
                        if(v.mode(2))absorb(v.p,spend(v,6));
                        if(v.mode(3))for(var friend:Laws.company(v.p,8))if(!safe(friend))Uniques.effect(friend,MobEffects.FIRE_RESISTANCE,100,0);
                        return;
                    }
                }
                case RIME->{
                    if(by!=null&&hostile(v,by)&&(v.mode==1||v.mode==5||v.mode==2&&projectile||v.mode==3&&melee||v.mode==4)){
                        var now=Uniques.now(l);boolean same=by.getUUID().equals(v.attacker)&&now-v.lastHit<100;
                        v.charge=same?Math.min(3,v.charge+1):0;v.attacker=by.getUUID();v.lastHit=now;
                        if(v.charge>0){e.setAmount(scale(e.getAmount(),1-.18*v.charge));if(v.mode(4))chill(by,30);}
                    }
                }
                case STILL->{if(v.mode(2)&&Uniques.now(l)-v.lastHit>=60)e.setAmount(scale(e.getAmount(),.65));}
                case HALL->{
                    if(by!=null&&hostile(v,by)&&((v.mode==1||v.mode==5)&&projectile||v.mode(2)&&melee||v.mode(3)&&e.getSource().is(DamageTypeTags.IS_EXPLOSION))){
                        float amount=Math.min(10,e.getAmount()*.55f);e.setAmount(e.getAmount()-amount);returnHarm(victim,by,amount);
                    }
                    if(v.mode(4)&&by!=null&&hostile(v,by))record(v,by,e.getAmount());
                }
                default->{}
            }
        }
        if(a!=null&&!a.field&&by!=victim&&hostile(a,victim)){
            switch(a.id){
                case LION->{if(a.mode(3)&&a.charge>0&&victim.getUUID().equals(a.attacker))e.setAmount(e.getAmount()+spend(a,10));}
                case HEARTH->{if(a.mode(4)&&a.charge>0){burn(victim,40+(int)(spend(a,10)*4));}}
                case STILL->{
                    long waited=Uniques.now(l)-a.lastHit;
                    if(waited>=60&&(a.mode(1)||a.mode(3))){e.setAmount(scale(e.getAmount(),waited>=100?1.75:1.35));if(a.mode(3))Uniques.effect(victim,MobEffects.SLOWNESS,60,1);}
                    a.lastHit=Uniques.now(l);
                }
                case HALL->{if(a.mode(4)&&a.charge>0)e.setAmount(e.getAmount()+spend(a,8));}
                case BEACON->{if(a.mode(4)&&(victim.isInvisible()||victim.hasEffect(MobEffects.INVISIBILITY)))e.setAmount(scale(e.getAmount(),1.5));}
                default->{}
            }
        }
        for(State f:fields(l)){
            if(!f.contains(victim))continue;
            boolean inside=by!=null&&f.contains(by);
            switch(f.id){
                case TEMPEST->{
                    if(f.mode(1)){int n=neighbors(f,victim,4);e.setAmount(scale(e.getAmount(),1-.15*Math.min(4,n)));}
                    if(f.mode(2)&&inside&&neighbors(f,by,5)==0)e.setAmount(scale(e.getAmount(),1.25));
                    if(f.mode(3)&&projectile&&neighbors(f,victim,4)>0)e.setAmount(scale(e.getAmount(),.5));
                }
                case CHAINS->{if(inside&&((f.mode(1)&&victim.distanceToSqr(by)>36)||(f.mode(2)&&projectile&&victim.distanceToSqr(by)>9))){e.setCanceled(true);return;}}
                case CINDERS->{
                    if(f.mode(3)&&inside&&by.isOnFire())e.setAmount(scale(e.getAmount(),1.25));
                    if(f.mode(4)&&fire)e.setAmount(Math.min(4,e.getAmount()));
                }
                case WINTER->{if(f.mode(3)&&victim.getTicksFrozen()>40)e.setAmount(scale(e.getAmount(),1.25));}
                case DUSK->{
                    if(inside&&by!=victim&&(f.mode(1)||f.mode==2&&melee||f.mode==3&&projectile)){
                        long now=Uniques.now(l);Pair key=new Pair(by.getUUID(),victim.getUUID());
                        f.repeats.entrySet().removeIf(k->now-k.getValue().time>100);
                        Count old=f.repeats.get(key);int n=old==null?0:Math.min(3,old.n+1);
                        if(f.repeats.size()<256||old!=null)f.repeats.put(key,new Count(now,n));
                        e.setAmount(scale(e.getAmount(),1-.2*n));
                    }
                }
                default->{}
            }
        }
    }
    static void dies(LivingDeathEvent e){
        if(e.isCanceled()||e.getSource().is(DamageTypeTags.BYPASSES_INVULNERABILITY)||!(e.getEntity().level() instanceof ServerLevel l))return;
        LivingEntity victim=e.getEntity();
        if(safe(victim)||Uniques.boss(victim)||e.getSource().getEntity() instanceof LivingEntity a&&safe(a))return;
        boolean melee=e.getSource().getEntity() instanceof LivingEntity a&&e.getSource().getDirectEntity()==a;
        boolean projectile=e.getSource().is(DamageTypeTags.IS_PROJECTILE);
        for(State f:List.copyOf(STATES.values())){
            if(!f.id.equals(STANDING)||f.l!=l||!f.within(victim)||!(f.p==victim?Uniques.now(l)<f.until&&Uniques.holds(f.p,f.id):f.active()))continue;
            boolean eligible=f.mode==1||f.mode==5||f.mode==2&&melee||f.mode==3&&projectile||f.mode==4&&neighbors(f,victim,5)>0;
            if(eligible&&f.saves.size()<128&&f.saves.add(victim.getUUID())){
                e.setCanceled(true);victim.setHealth(1);Laws.puff(victim,ParticleTypes.END_ROD,8);return;
            }
        }
    }
    static void dealt(LivingDamageEvent.Post e){
        if(reflecting||!(e.getEntity().level() instanceof ServerLevel l)||safe(e.getEntity())||!(e.getSource().getEntity() instanceof LivingEntity by)||by==e.getEntity()||safe(by))return;
        LivingEntity victim=e.getEntity();float actual=e.getHealthDamage();
        if(actual<=0)return;
        State v=personal(victim);
        if(v!=null&&!v.field&&hostile(v,by)){
            if(v.id.equals(THORNS)){
                boolean close=by.distanceToSqr(victim)<=25;
                if(close||v.mode(4)){
                    if(v.mode(1)||v.mode(4))returnHarm(victim,by,Math.min(6,actual*.35f));
                    if(v.mode(2))Uniques.effect(by,MobEffects.SLOWNESS,60,1);
                    if(v.mode(3))v.p.heal(Math.min(4,actual*.2f));
                }
            }
            if(v.id.equals(LION)&&v.mode(4)&&v.charge>=4){v.p.heal(spend(v,4));}
        }
        for(State f:fields(l))if(f.contains(victim)&&f.contains(by)){
            if(f.id.equals(CINDERS)){
                if(f.mode(1))burn(by,40);
                if(f.mode(2))burn(victim,40);
            }
            if(f.id.equals(WINTER)&&f.mode(4)){chill(by,30);chill(victim,30);}
            if(f.id.equals(RETURN)){
                boolean projectile=e.getSource().getDirectEntity() instanceof Projectile;
                boolean applies=f.mode==1&&!projectile&&e.getSource().getDirectEntity()==by||f.mode==2&&projectile||f.mode>=3;
                if(applies)returnHarm(victim,by,Math.min(f.mode==4?12:8,actual*(f.mode==4?.8f:.4f)));
            }
        }
    }
    static void heal(LivingHealEvent e){
        if(sharing||e.isCanceled()||e.getAmount()<=0||!(e.getEntity().level() instanceof ServerLevel l)||safe(e.getEntity()))return;
        LivingEntity who=e.getEntity();State s=personal(who);
        if(s!=null&&!s.field&&s.id.equals(PULSE)){
            float excess=Math.max(0,e.getAmount()-(who.getMaxHealth()-who.getHealth()));
            s.charge=Math.min(20,s.charge+excess);
            if(s.mode(4)&&s.charge>0){
                var need=Laws.company(s.p,8).stream().filter(t->t!=who&&!safe(t)&&t.getHealth()<t.getMaxHealth()).min(Comparator.comparingDouble(t->t.getHealth()/t.getMaxHealth())).orElse(null);
                if(need!=null){float used=spend(s,Math.min(8,need.getMaxHealth()-need.getHealth()));sharing=true;try{need.heal(used);}finally{sharing=false;}}
            }
            if(s.mode==5&&s.charge>0)absorb(s.p,spend(s,6));
        }
        for(State f:fields(l))if(f.contains(who)){
            if(f.id.equals(TEMPEST)&&f.mode(4)&&neighbors(f,who,4)==0)e.setAmount(scale(e.getAmount(),.5));
            if(f.id.equals(CHAINS)&&f.mode(3)&&neighbors(f,who,5)==0){e.setCanceled(true);return;}
            if(f.id.equals(DUSK)&&f.mode(4)){
                long now=Uniques.now(l); long before=f.heals.getOrDefault(who.getUUID(),now-100);
                if(now-before<80)e.setAmount(scale(e.getAmount(),.5));
                f.heals.entrySet().removeIf(v->now-v.getValue()>100);
                if(f.heals.size()<256)f.heals.put(who.getUUID(),now);
            }
            if(f.id.equals(HOLY)&&f.mode==5){
                for(var fx:List.copyOf(who.getActiveEffects()))if(fx.getEffect().value().getCategory()==MobEffectCategory.HARMFUL){who.removeEffect(fx.getEffect());break;}
            }
            if(f.id.equals(STANDING)&&f.mode==5&&f.saves.contains(who.getUUID())){e.setCanceled(true);return;}
            if(f.id.equals(FOREST)){
                var recipients=f.all().stream().filter(t->t!=who&&t.getHealth()<t.getMaxHealth()).sorted(Comparator.comparingDouble(t->f.mode==4?t.getHealth()/t.getMaxHealth():t.distanceToSqr(who))).toList();
                if(f.mode==2||f.mode==5){if(neighbors(f,who,5)==0){e.setCanceled(true);return;}if(f.mode==2)continue;}
                if(recipients.isEmpty())continue;
                if(f.mode==1||f.mode==4)recipients=recipients.subList(0,1);
                float amount=Math.min(e.getAmount(),who.getMaxHealth()-who.getHealth());
                float part=amount*.5f/recipients.size();
                if(part<=0)continue;
                e.setAmount(Math.max(0,e.getAmount()-amount*.5f));
                sharing=true;try{for(var t:recipients)t.heal(part);}finally{sharing=false;}
            }
        }
    }
    private static boolean dawnReject(State s,Holder<MobEffect> effect){
        if(effect.value().getCategory()!=MobEffectCategory.HARMFUL)return false;
        if(s.id.equals(BEACON))return effect.equals(MobEffects.BLINDNESS)||effect.equals(MobEffects.DARKNESS);
        if(!s.id.equals(DAWN))return false;
        return s.mode==5||s.mode==1&&(effect.equals(MobEffects.POISON)||effect.equals(MobEffects.WITHER)||effect.equals(Status.FATAL_POISON))||
            s.mode==2&&(effect.equals(MobEffects.BLINDNESS)||effect.equals(MobEffects.DARKNESS))||
            s.mode==3&&effect.equals(MobEffects.WEAKNESS)||s.mode==4&&effect.equals(MobEffects.SLOWNESS);
    }
    private static boolean strideReject(State s,Holder<MobEffect> e){
        return s.id.equals(STRIDE)&&(s.mode(1)&&e.equals(MobEffects.SLOWNESS)||s.mode(2)&&(e.equals(Status.PARALYSIS)||e.equals(Status.WEIGHED)||e.equals(Status.BURDENED)));
    }
    private static void cleanseSight(State s){
        for(var f:List.copyOf(s.p.getActiveEffects()))if(dawnReject(s,f.getEffect()))s.p.removeEffect(f.getEffect());
    }
    private static void cleanseStride(State s){
        for(var f:List.copyOf(s.p.getActiveEffects()))if(strideReject(s,f.getEffect()))s.p.removeEffect(f.getEffect());
        if(s.mode(3))s.p.setTicksFrozen(0);
    }
    static boolean refuses(MobEffectEvent.Applicable e){
        LivingEntity who=e.getEntity();if(!(who.level() instanceof ServerLevel l)||safe(who))return false;
        Holder<MobEffect> fx=e.getEffectInstance().getEffect();
        State s=personal(who);
        if(s!=null&&(dawnReject(s,fx)||strideReject(s,fx))){
            if(s.id.equals(DAWN)&&Uniques.now(l)-s.lastGift>=20){s.lastGift=Uniques.now(l);Uniques.effect(s.p,MobEffects.ABSORPTION,80,0);}
            return true;
        }
        for(State f:fields(l))if(f.id.equals(HOLY)&&f.contains(who)){
            var kind=fx.value().getCategory();
            if(kind==MobEffectCategory.NEUTRAL||who.hasEffect(fx))continue;
            for(var old:who.getActiveEffects()){
                var previous=old.getEffect().value().getCategory();
                if((f.mode(1)&&kind==MobEffectCategory.BENEFICIAL||f.mode(2)&&kind==MobEffectCategory.HARMFUL||f.mode==3)&&previous==kind)return true;
                if(f.mode(4)&&previous!=MobEffectCategory.NEUTRAL&&previous!=kind)return true;
            }
        }
        return false;
    }
    static void target(LivingChangeTargetEvent e){
        var t=e.getNewAboutToBeSetTarget();
        if(t==null||!(t.level() instanceof ServerLevel l)||safe(t)||safe(e.getEntity()))return;
        for(State f:fields(l))if(f.id.equals(CHAINS)&&f.mode(4)&&f.contains(t)&&f.contains(e.getEntity())&&t.distanceToSqr(e.getEntity())>36){e.setCanceled(true);return;}
    }
    private static void survey(State s){
        if(!(s.mode(2)||s.mode(3)))return;
        var target=Laws.around(s.l,s.p.position(),22).stream().filter(t->hostile(s,t)&&(s.mode(3)||t.isInvisible())).min(Comparator.comparingDouble(t->t.distanceToSqr(s.p))).orElse(null);
        if(target!=null){
            Vec3 d=target.position().subtract(s.p.position());
            String way=(Math.abs(d.x)>Math.abs(d.z)?d.x>0?"east":"west":d.z>0?"south":"north");
            Uniques.say(s.p,"Beacon • "+Laws.name(target)+" "+(int)Math.sqrt(d.lengthSqr())+" blocks "+way);
        }
    }
    private static void tickField(State s){
        long now=Uniques.now(s.l);if(now%20==0)Laws.ring(s.l,s.at,s.radius,ParticleTypes.END_ROD);
        if(!s.id.equals(WINTER)||now%10!=0)return;
        var all=s.all();var present=new HashSet<UUID>();
        for(LivingEntity e:all){
            present.add(e.getUUID());Vec3 before=s.steps.put(e.getUUID(),e.position());
            boolean stationary=before!=null&&before.distanceToSqr(e.position())<.16;
            boolean isolated=neighbors(s,e,4)==0;
            if(s.mode(1)&&stationary||s.mode(2)&&isolated){chill(e,15);if(e.getTicksFrozen()>40)Uniques.effect(e,MobEffects.SLOWNESS,18,0);}
            else e.setTicksFrozen(Math.max(0,e.getTicksFrozen()-10));
        }
        s.steps.keySet().retainAll(present);
    }
    static void tick(){
        for(State s:List.copyOf(STATES.values()))if(!s.active())leave(s.p);else if(s.field)tickField(s);
    }
    static void tick(ServerPlayer p){
        State s=state(p);if(s==null){if(STATES.containsKey(p.getUUID()))leave(p);return;}
        long now=Uniques.now(s.l);if(s.field||now%10!=0)return;
        if(s.id.equals(STRIDE))cleanseStride(s);
        if(s.id.equals(DAWN)||s.id.equals(BEACON))cleanseSight(s);
        if(s.id.equals(BEACON)&&now%20==0)survey(s);
        if(s.id.equals(STILL)&&s.mode(4)&&now-s.lastHit>=80&&now-s.lastGift>=40){s.lastGift=now;p.heal(2);}
    }
    static void leave(ServerPlayer p){
        STATES.remove(p.getUUID());
        var a=p.getAttribute(Attributes.KNOCKBACK_RESISTANCE);if(a!=null)a.removeModifier(ANCHOR);
    }
    static void forgetAll(){for(State s:List.copyOf(STATES.values()))leave(s.p);STATES.clear();}
    static boolean active(ServerPlayer p,String id,int mode){State s=state(p);return s!=null&&s.id.equals(id)&&s.mode==mode;}
    static boolean covers(ServerPlayer p,LivingEntity e){var s=state(p);return s!=null&&s.field&&s.contains(e);}
}
