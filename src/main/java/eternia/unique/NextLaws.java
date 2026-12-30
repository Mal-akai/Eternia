package eternia.unique;

import eternia.death.Zones;
import eternia.power.Vfx.Theme;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.event.entity.living.LivingChangeTargetEvent;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;

/** Registry-order batch two: five personal exceptions and five shared laws.
 * Effects are bounded, server-side and transient. No terrain, entity ownership, or player save formats change.
 * Every duration, radius, charge value and threshold is a provisional balance number. */
final class NextLaws {
    private NextLaws(){}
    static final String RAMPART="path_push_mythic", STAR="path_pull_mythic", SKY="path_lift_mythic",
        FLEET="path_hasten_mythic", SWARM="path_gather_mythic";
    static final String WORLD="path_push_transcendent", SINGULARITY="path_pull_transcendent",
        SOVEREIGN="path_lift_transcendent", SEPARATION="path_sever_transcendent", MOTION="path_hasten_transcendent";
    private static final Identifier ANCHOR=Identifier.fromNamespaceAndPath("eternia","unseen_rampart"),WEIGHTLESS=Identifier.fromNamespaceAndPath("eternia","sky_reaver");
    private static final Map<UUID,Personal> PERSONAL=new LinkedHashMap<>();
    private static final Map<UUID,Field> FIELDS=new LinkedHashMap<>();
    private static final class Personal {
        final ServerPlayer owner; final String id;
        long until; int mode; double charge; boolean airborne;
        LivingEntity anchor; Vec3 home,last;
        final List<LivingEntity> links=new ArrayList<>();
        Personal(ServerPlayer p,String id,long until){owner=p;this.id=id;this.until=until;home=last=p.position();}
    }
    private static final class Field {
        final ServerPlayer owner; final ServerLevel level; final String id; final int mode; final Vec3 at; final double radius;
        final long start,until; final Map<UUID,Long> attacked=new LinkedHashMap<>(),hurt=new LinkedHashMap<>();
        Field(ServerPlayer p,String id,int mode,Vec3 at,double radius,int ticks){owner=p;level=p.level();this.id=id;this.mode=mode;this.at=at;this.radius=radius;start=Uniques.now(level);until=start+ticks;}
        boolean active(){return !owner.isRemoved()&&owner.isAlive()&&owner.level()==level&&Uniques.holds(owner,id)&&Uniques.now(level)<until&&!safe(owner)&&!safe(level,at);}
        boolean contains(Entity e){return e.level()==level&&e.position().distanceToSqr(at)<=radius*radius&&!safe(e);}
        boolean beat(){return (Uniques.now(level)-start)%20<7;}
    }
    static void skills(Map<String,Uniques.Skill> out){
        for(String id:List.of(RAMPART,STAR,SKY,FLEET,SWARM,WORLD,SINGULARITY,SOVEREIGN,SEPARATION,MOTION)){
            Theme theme=switch(id){case RAMPART,WORLD,SKY,SOVEREIGN->Theme.WIND;case STAR,SINGULARITY->Theme.GRAVITY;case SEPARATION->Theme.PHYSICAL;case FLEET,MOTION->Theme.LIGHTNING;default->Theme.TAO;};
            for(int n=1;n<=5;n++){int skill=n;out.put(id+"_"+n,new Uniques.Skill(theme,(p,power)->cast(p,id,skill,power)));}
        }
    }
    private static boolean safe(ServerLevel l,Vec3 at){return eternia.city.Capital.zone(l,BlockPos.containing(at))||Zones.at(l,at)==Zones.Zone.SAFE;}
    private static boolean safe(Entity e){return !(e.level() instanceof ServerLevel l)||safe(l,e.position());}
    private static boolean eligible(ServerPlayer p,LivingEntity t){return t!=null&&t.isAlive()&&!t.isRemoved()&&t.level()==p.level()&&!safe(t)&&!Laws.friend(p,t);}
    private static LivingEntity foe(ServerPlayer p,double range){var t=Laws.foe(p,range);return eligible(p,t)?t:null;}
    private static List<LivingEntity> foes(ServerPlayer p,double range){return Laws.foes(p,range).stream().filter(t->eligible(p,t)).sorted(Comparator.comparingDouble(t->t.distanceToSqr(p))).toList();}
    private static boolean ownerActive(Personal x){return x!=null&&x.owner.isAlive()&&!x.owner.isRemoved()&&Uniques.holds(x.owner,x.id)&&Uniques.now(x.owner.level())<x.until&&!safe(x.owner);}
    private static Personal personal(ServerPlayer p,String id){var x=PERSONAL.get(p.getUUID());return x!=null&&x.id.equals(id)&&ownerActive(x)?x:null;}
    private static Personal begin(ServerPlayer p,String id,double seconds,double power){
        leavePersonal(p);var x=new Personal(p,id,Uniques.now(p.level())+Uniques.ticks(seconds,power));PERSONAL.put(p.getUUID(),x);return x;
    }
    private static boolean say(ServerPlayer p,String s){Uniques.say(p,s);return true;}
    private static boolean need(ServerPlayer p,String s){return Uniques.refuse(p,s);}
    private static void move(LivingEntity e,Vec3 v){
        if(safe(e))return;
        double f=Uniques.boss(e)?.35:1;
        e.setDeltaMovement(v.scale(f));Weight.moved(e);
    }
    /** How it is really moving. A player's movement is decided on their own computer, so the server's delta for them is stale and would stop them dead. */
    private static Vec3 motion(LivingEntity e){return e instanceof ServerPlayer p?p.getKnownMovement():e.getDeltaMovement();}
    private static Vec3 flat(Vec3 v){return v.multiply(1,0,1);}
    private static Vec3 unit(Vec3 v){return v.lengthSqr()<.0001?Vec3.ZERO:v.normalize();}
    private static Vec3 forward(ServerPlayer p){return unit(flat(p.getLookAngle()));}
    private static void launch(ServerPlayer p,Vec3 dir,double speed,double up){move(p,unit(flat(dir)).scale(speed).add(0,up,0));}
    private static void nudge(LivingEntity e,Vec3 at,double speed,boolean outward){
        var d=unit(flat(e.position().subtract(at))).scale(outward?speed:-speed);
        if(d.lengthSqr()>0)move(e,d.add(0,Math.clamp(motion(e).y,-.6,.35),0));
    }
    private static void hurt(ServerPlayer p,LivingEntity t,float amount){if(eligible(p,t)&&!safe(p))Laws.hurt(p,t,amount);}
    private static boolean cast(ServerPlayer p,String id,int n,double power){
        if(safe(p))return need(p,"Combat laws are dormant in a safe zone");
        return switch(id){
            case RAMPART->rampart(p,n,power);case STAR->star(p,n,power);case SKY->sky(p,n,power);case FLEET->fleet(p,n,power);case SWARM->swarm(p,n,power);
            default->field(p,id,n,power);
        };
    }
    // ---- Mythics: a private exception ----
    private static boolean rampart(ServerPlayer p,int n,double power){
        if(n==1||n==2){
            var x=personal(p,RAMPART);double stored=x==null?0:x.charge;x=begin(p,RAMPART,n==1?12:8,power);x.charge=stored;x.mode=n;
            var a=p.getAttribute(Attributes.KNOCKBACK_RESISTANCE);if(a!=null)a.addOrUpdateTransientModifier(new AttributeModifier(ANCHOR,1,AttributeModifier.Operation.ADD_VALUE));
            return say(p,n==1?"Unseen Rampart: your incoming force is stored":"Counterfort: the next hit is softened; force is stored");
        }
        var x=personal(p,RAMPART);
        if(x==null||x.charge<3)return need(p,"Brace against a hit first to store force");
        if(n==3){var t=foe(p,10);if(t==null)return need(p,"Look at a foe to release the force");nudge(t,p.position(),Math.min(2.1,.5+x.charge*.08),true);hurt(p,t,(float)Math.min(14,x.charge*.75));x.charge=0;}
        else if(n==4){launch(p,forward(p).scale(-1),.8+x.charge*.045,.25);x.charge=0;}
        else{var all=foes(p,8);if(all.isEmpty())return need(p,"No foes close enough for the stored pressure");for(var t:all){nudge(t,p.position(),Math.min(2.2,.65+x.charge*.075),true);hurt(p,t,(float)Math.min(12,x.charge*.6));}x.charge=0;}
        return say(p,"Stored force released");
    }
    private static boolean star(ServerPlayer p,int n,double power){
        if(n==1){var t=foe(p,18);if(t==null)return need(p,"Look at a living anchor");var x=begin(p,STAR,15,power);x.anchor=t;return say(p,"Falling Star: crouch to draw yourself toward "+Laws.name(t));}
        var x=personal(p,STAR);if(x==null||!eligible(p,x.anchor)||x.anchor.distanceToSqr(p)>24*24)return need(p,"Mark a living anchor within reach first");
        var to=x.anchor.position().subtract(p.position());var f=unit(flat(to));
        if(n==2){launch(p,to,1.35,.18);return say(p,"Gravity changes direction");}
        if(n==3){launch(p,new Vec3(-f.z,0,f.x),1.55,.3);return say(p,"Slingshot");}
        if(n==4){if(to.lengthSqr()>25)return need(p,"Get within five blocks of your anchor");hurt(p,x.anchor,18);move(p,new Vec3(0,.38,0));return say(p,"Starfall");}
        var back=x.home.subtract(p.position());if(back.lengthSqr()<1)return need(p,"You are still at your starting point");
        launch(p,back,1.65,.35);return say(p,"Drawn back toward your starting point");
    }
    private static boolean sky(ServerPlayer p,int n,double power){
        if(n==4&&p.onGround())return need(p,"Take to the air before you dive");
        var x=begin(p,SKY,n==5?12:n==1?15:8,power);x.mode=n;
        if(n==2)move(p,new Vec3(0,.85,0));
        if(n==3)move(p,new Vec3(0,.05,0));
        if(n==4){x.airborne=true;move(p,forward(p).scale(.55).add(0,-1.2,0));}
        if(n==5)move(p,new Vec3(0,.45,0));
        var g=p.getAttribute(Attributes.GRAVITY);
        if(g!=null&&(n==3||n==5))g.addOrUpdateTransientModifier(new AttributeModifier(WEIGHTLESS,n==3?-1:-.9,AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL));
        return say(p,switch(n){case 1->"Sky Reaver: the fall cannot hurt you";case 2->"Sky step";case 3->"Held in the air";case 4->"Meteor descent";default->"Crouch to rise, release to drift";});
    }
    private static boolean fleet(ServerPlayer p,int n,double power){
        if(n==1){var old=personal(p,FLEET);double charge=old==null?0:old.charge;var x=begin(p,FLEET,20,power);x.charge=charge;return say(p,"Fleet of Foot: every stride banks speed");}
        var x=personal(p,FLEET);double cost=switch(n){case 2->3;case 3->4;case 4->6;default->8;};
        if(x==null||x.charge<cost)return need(p,"Run to bank "+(int)cost+" strides first");
        double used=n==5?x.charge:cost;x.charge-=used;
        if(n==3)launch(p,forward(p).scale(-1),1.45,.25);
        else if(n==4){Laws.unhold(p);launch(p,forward(p),1.6,.3);}
        else if(n==5){launch(p,forward(p),Math.min(2.4,1.1+used*.07),.35);Uniques.effect(p,MobEffects.SPEED,100,1);}
        else launch(p,forward(p),1.3,.15);
        return say(p,"Stored stride spent");
    }
    private static boolean swarm(ServerPlayer p,int n,double power){
        if(n==1){var nearby=foes(p,12).stream().limit(3).toList();if(nearby.isEmpty())return need(p,"There is no swarm around you");var x=begin(p,SWARM,18,power);x.links.addAll(nearby);for(var t:nearby)Laws.puff(t,ParticleTypes.ENCHANT,8);return say(p,"Heart of the Swarm: three living links may guard you");}
        var x=personal(p,SWARM);
        if(x==null&&n==2){if(foe(p,16)==null)return need(p,"Find a living foe");x=begin(p,SWARM,18,power);}
        if(x==null)return need(p,"Gather living links first");
        x.links.removeIf(t->!eligible(p,t)||t.distanceToSqr(p)>24*24);
        if(n==2){var t=foe(p,16);if(t==null||x.links.contains(t)||x.links.size()>=4)return need(p,"Find a new foe; four links at most");x.links.add(t);Laws.puff(t,ParticleTypes.ENCHANT,12);return say(p,"A new link joins the swarm");}
        if(x.links.isEmpty())return need(p,"No living links remain");
        var first=x.links.removeFirst();
        if(n==3){float was=first.getHealth();hurt(p,first,10);float took=Math.min(8,Math.max(0,was-first.getHealth()));if(took>0)p.heal(took);}
        else if(n==4){launch(p,first.position().subtract(p.position()),1.5,.3);}
        else{hurt(p,first,12);for(var t:List.copyOf(x.links))hurt(p,t,12);x.links.clear();}
        return say(p,"Living link spent");
    }
    private static void tickPersonal(Personal x){
        var p=x.owner;var now=Uniques.now(p.level());
        if(x.id.equals(STAR)&&eligible(p,x.anchor)&&p.isShiftKeyDown()&&x.anchor.distanceToSqr(p)>9&&x.anchor.distanceToSqr(p)<24*24)
            launch(p,x.anchor.position().subtract(p.position()),.65,.1);
        if(x.id.equals(SKY)){
            // Almost no weight in between: a push every few ticks alone does not hold anybody up.
            if(x.mode==3&&!p.onGround())move(p,flat(motion(p)).scale(.6));
            if(x.mode==5&&!p.onGround())move(p,flat(motion(p)).add(0,p.isShiftKeyDown()?.16:Math.max(-.1,motion(p).y),0));
            if(x.mode==4&&x.airborne&&p.onGround()){for(var t:foes(p,6))hurt(p,t,14);x.airborne=false;Laws.ring(p.level(),p.position(),6,ParticleTypes.CLOUD);}
        }
        if(x.id.equals(FLEET)){
            double distance=flat(p.position().subtract(x.last)).length();if(distance<=3)x.charge=Math.min(16,x.charge+distance);x.last=p.position();
            if(now%20==0)Uniques.say(p,"Stored strides: "+(int)x.charge+"/16");
        }
        if(x.id.equals(SWARM))x.links.removeIf(t->!eligible(p,t)||t.distanceToSqr(p)>24*24);
        if(x.id.equals(RAMPART)&&now%20==0)Uniques.say(p,"Stored force: "+(int)x.charge+"/20");
    }
    // ---- Transcendents: one local law for every participant, including its author ----
    private static boolean field(ServerPlayer p,String id,int n,double power){
        Vec3 at=p.position();double radius=n==5?14:n==1?8:11;
        if(id.equals(SINGULARITY)&&n==2){at=at.add(forward(p).scale(6));if(safe(p.level(),at))return need(p,"The centre cannot be in a safe zone");}
        int seconds=n==5?14:10;
        var f=new Field(p,id,n,at,radius,Uniques.ticks(seconds,power));FIELDS.put(p.getUUID(),f);
        Laws.ring(f.level,f.at,f.radius,ParticleTypes.END_ROD);Laws.tell(f.level,f.at,f.radius,"LAW • "+lawName(id,n)+": "+rule(id,n));
        return true;
    }
    private static String lawName(String id,int n){return switch(id){
        case WORLD->switch(n){case 1->"Expel";case 2->"Recoil";case 3->"Outward Course";case 4->"Pressure Wave";default->"Worldbreaker";};
        case SINGULARITY->switch(n){case 1->"Attraction";case 2->"Remote Well";case 3->"Falling Shots";case 4->"Convergence on Contact";default->"Singularity";};
        case SOVEREIGN->switch(n){case 1->"Gentle Gravity";case 2->"Rising Tide";case 3->"Common Altitude";case 4->"Upward Shots";default->"Sovereign Sky";};
        case SEPARATION->switch(n){case 1->"No Crossing";case 2->"Cut the Arrow";case 3->"No Pursuit";case 4->"No Recovery";default->"Final Separation";};
        default->switch(n){case 1->"One Beat";case 2->"Recovery Beat";case 3->"Strike on the Beat";case 4->"Healing Beat";default->"Beyond Motion";};
    };}
    /** What it means for whoever stands in it. The others never saw the skill's description. */
    private static String rule(String id,int n){return switch(id){
        case WORLD->switch(n){case 1->"everyone is pushed out";case 2->"every hit throws both apart";case 3->"shots bend outward";case 4->"a big push every 2 seconds";default->"pushed out, shots bend, hits throw both";};
        case SINGULARITY->switch(n){case 1,2->"everyone is pulled to the middle";case 3->"shots bend to the middle";case 4->"every hit pulls both together";default->"everyone and every shot is pulled in";};
        case SOVEREIGN->switch(n){case 1->"slow falls that never hurt";case 2->"everyone floats 5 blocks up";case 3->"everyone floats 2 blocks up";case 4->"shots fly upward";default->"everyone floats, falls never hurt";};
        case SEPARATION->switch(n){case 1->"no attack crosses the ring";case 2->"no shot crosses the ring";case 3->"monsters can't hunt across the ring";case 4->"nobody here can heal";default->"no attack crosses the ring, nobody heals";};
        default->switch(n){case 1->"one hit a second";case 2->"after being hit, wait 1.5 seconds to attack";case 3->"attack only when the ring flashes";case 4->"heal only when the ring flashes";default->"attack and heal only when the ring flashes";};
    };}
    private static void tickField(Field f){
        long time=Uniques.now(f.level)-f.start;
        if(time%20==0)Laws.ring(f.level,f.at,f.radius,ParticleTypes.END_ROD);
        if(time%5!=0)return;
        boolean world=f.id.equals(WORLD),pull=f.id.equals(SINGULARITY),sky=f.id.equals(SOVEREIGN);
        if(world&&(f.mode==1||f.mode==5||f.mode==4&&time%40==0)||pull&&(f.mode==1||f.mode==2||f.mode==5)){
            for(var e:Laws.around(f.level,f.at,f.radius))if(f.contains(e))nudge(e,f.at,world?(f.mode==4?1.4:.45):.42,world);
        }
        if(sky&&(f.mode==1||f.mode==2||f.mode==3||f.mode==5)){
            for(var e:Laws.around(f.level,f.at,f.radius))if(f.contains(e)){
                var v=motion(e);double y=v.y;
                if(f.mode==1)y=Math.max(-.12,y);
                else if(f.mode==2)y=e.getY()<f.at.y+5?.25:Math.min(y,.05);
                else if(f.mode==3)y=Math.clamp((f.at.y+2-e.getY())*.18,-.25,.25);
                else y=Math.clamp((f.at.y+4-e.getY())*.18,-.2,.3);
                move(e,new Vec3(v.x,y,v.z));
            }
        }
        if(world&&(f.mode==3||f.mode==5)||pull&&(f.mode==3||f.mode==5)||sky&&(f.mode==4||f.mode==5)){
            for(var shot:Laws.shots(f.level,f.at,f.radius))if(f.contains(shot)){
                Vec3 d=world?unit(shot.position().subtract(f.at)):pull?unit(f.at.subtract(shot.position())):new Vec3(0,1,0);
                shot.setDeltaMovement(shot.getDeltaMovement().scale(.55).add(d.scale(.55)));shot.needsSync=true;
            }
        }
    }
    private static List<Field> active(ServerLevel l){return FIELDS.values().stream().filter(f->f.level==l&&f.active()).toList();}
    static void incoming(LivingIncomingDamageEvent e){
        if(!(e.getEntity().level() instanceof ServerLevel l)||e.getAmount()<=0||safe(e.getEntity()))return;
        var victim=e.getEntity();var attacker=e.getSource().getEntity();
        if(attacker!=null&&safe(attacker))return;
        if(victim instanceof ServerPlayer p){
            var x=PERSONAL.get(p.getUUID());if(ownerActive(x)){
                if(x.id.equals(SKY)&&e.getSource().is(DamageTypeTags.IS_FALL)){e.setCanceled(true);return;}
                if(x.id.equals(RAMPART)&&attacker!=null&&attacker!=p&&p.damageCooldownTime<=10){
                    x.charge=Math.min(20,x.charge+Math.min(8,e.getAmount()));
                    if(x.mode==2){e.setAmount(e.getAmount()*.65f);x.mode=1;}
                }
                if(x.id.equals(SWARM)&&attacker!=null&&attacker!=p&&p.damageCooldownTime<=10){
                    x.links.removeIf(t->!eligible(p,t)||t.distanceToSqr(p)>24*24);
                    if(!x.links.isEmpty()){x.links.removeFirst();e.setAmount(e.getAmount()*.65f);}
                }
            }
        }
        for(var f:active(l)){
            boolean inside=f.contains(victim),out=attacker!=null&&f.contains(attacker);
            if(f.id.equals(SOVEREIGN)&&inside&&f.mode!=4&&e.getSource().is(DamageTypeTags.IS_FALL)){e.setCanceled(true);return;}
            if(f.id.equals(SEPARATION)&&attacker!=null&&inside!=out&&(f.mode==1||f.mode==5||f.mode==2&&e.getSource().getDirectEntity() instanceof Projectile)){e.setCanceled(true);return;}
            if(f.id.equals(MOTION)&&attacker instanceof LivingEntity&&attacker!=victim&&out){
                long now=Uniques.now(l);UUID key=attacker.getUUID();
                if((f.mode==1||f.mode==5)&&now-f.attacked.getOrDefault(key,now-20)<20
                    ||f.mode==2&&now-f.hurt.getOrDefault(key,now-30)<30
                    ||(f.mode==3||f.mode==5)&&!f.beat()){e.setCanceled(true);return;}
            }
        }
    }
    static void dealt(LivingDamageEvent.Post e){
        if(!(e.getEntity().level() instanceof ServerLevel l)||safe(e.getEntity())||!(e.getSource().getEntity() instanceof LivingEntity by)||by==e.getEntity()||safe(by))return;
        var victim=e.getEntity();long now=Uniques.now(l);
        for(var f:active(l)){
            if(!f.contains(victim)&&!f.contains(by))continue;
            if(f.id.equals(WORLD)&&(f.mode==2||f.mode==5)){
                if(f.contains(by))nudge(by,victim.position(),.85,true);if(f.contains(victim))nudge(victim,by.position(),.85,true);
            }
            if(f.id.equals(SINGULARITY)&&(f.mode==4||f.mode==5)){
                if(f.contains(by))nudge(by,victim.position(),.65,false);if(f.contains(victim))nudge(victim,by.position(),.65,false);
            }
            if(f.id.equals(MOTION)){
                // One entry per real participant; obsolete timestamps are pruned before the next insertion.
                f.attacked.values().removeIf(t->now-t>40);f.hurt.values().removeIf(t->now-t>40);
                if(f.contains(by))f.attacked.put(by.getUUID(),now);if(f.contains(victim))f.hurt.put(victim.getUUID(),now);
            }
        }
    }
    static boolean unhealed(LivingEntity e){
        if(!(e.level() instanceof ServerLevel l)||safe(e))return false;
        for(var f:active(l))if(f.contains(e)&&(f.id.equals(SEPARATION)&&(f.mode==4||f.mode==5)||f.id.equals(MOTION)&&(f.mode==4||f.mode==5)&&!f.beat()))return true;
        return false;
    }
    static void target(LivingChangeTargetEvent e){
        var t=e.getNewAboutToBeSetTarget();if(t==null||!(e.getEntity().level() instanceof ServerLevel l)||safe(t)||safe(e.getEntity()))return;
        for(var f:active(l))if(f.id.equals(SEPARATION)&&(f.mode==3||f.mode==5)&&f.contains(e.getEntity())!=f.contains(t)){e.setCanceled(true);return;}
    }
    static void tick(){
        for(var f:List.copyOf(FIELDS.values()))if(!f.active())FIELDS.remove(f.owner.getUUID());else tickField(f);
    }
    static void tick(ServerPlayer p){
        var x=PERSONAL.get(p.getUUID());if(x==null)return;
        if(!ownerActive(x)){
            leavePersonal(p);
            // It ran out high up: down gently, not to their death.
            if(x.id.equals(SKY)&&(x.mode==3||x.mode==5)&&p.isAlive()&&!p.onGround())p.addEffect(new net.minecraft.world.effect.MobEffectInstance(MobEffects.SLOW_FALLING,200,0,false,false,true));
            return;
        }
        if(Uniques.now(p.level())%5==0)tickPersonal(x);
    }
    private static void leavePersonal(ServerPlayer p){
        PERSONAL.remove(p.getUUID());var a=p.getAttribute(Attributes.KNOCKBACK_RESISTANCE);if(a!=null)a.removeModifier(ANCHOR);
        var g=p.getAttribute(Attributes.GRAVITY);if(g!=null)g.removeModifier(WEIGHTLESS);
    }
    static void leave(ServerPlayer p){leavePersonal(p);FIELDS.remove(p.getUUID());}
    static void forgetAll(){for(var x:List.copyOf(PERSONAL.values()))leavePersonal(x.owner);FIELDS.clear();}
    static boolean fieldActive(ServerPlayer p,String id){var f=FIELDS.get(p.getUUID());return f!=null&&f.id.equals(id)&&f.active();}
    static boolean personallyActive(ServerPlayer p,String id){return personal(p,id)!=null;}
}
