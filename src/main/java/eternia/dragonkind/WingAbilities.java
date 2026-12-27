package eternia.dragonkind;
import static eternia.power.Status.*;

import java.util.WeakHashMap;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.ai.attributes.*;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.phys.AABB;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;

/** Server-authoritative passive abilities. No extra client inputs or packets. */
@EventBusSubscriber(modid = "eternia")
final class WingAbilities {
    static final net.minecraft.resources.Identifier POSE=net.minecraft.resources.Identifier.fromNamespaceAndPath(Dragonkind.ID,"wing_pose");
    private static final AttributeModifier ACTIVE=new AttributeModifier(POSE,0,AttributeModifier.Operation.ADD_VALUE);
    private static void pose(ServerPlayer p,boolean enabled){
        var a=p.getAttribute(net.neoforged.neoforge.common.NeoForgeMod.CREATIVE_FLIGHT);
        if(a==null||a.hasModifier(POSE)==enabled)return;
        if(enabled)a.addTransientModifier(ACTIVE);else a.removeModifier(POSE);
    }
    private static final WeakHashMap<ServerPlayer,State> STATES=new WeakHashMap<>();
    private static final class State {
        String affinity;
        final Ascension.Cast cast=new Ascension.Cast();
        Vec3 origin;
        Object level;
        int charge,wave;
        boolean braced,veiled,wasFlying;
        int nextFx;
        final EarthDive dive=new EarthDive();
        Vec3 previous,center,side,up;
        final WingTiming timing=new WingTiming();
        final java.util.ArrayDeque<Vec3> wake=new java.util.ArrayDeque<>();
    }
    private static final net.minecraft.resources.Identifier ETCH=net.minecraft.resources.Identifier.fromNamespaceAndPath(Dragonkind.ID,"corrosion");
    private static final WeakHashMap<Mob,Integer> corrosion=new WeakHashMap<>();
    private static boolean active(ServerPlayer p){return DragonWings.equipped(p)&&p.isAlive()&&!p.isSpectator()&&!p.isPassenger();}
    private static State state(ServerPlayer p){
        State s=STATES.get(p);String a=DragonWings.affinity(p);
        if(s==null||!a.equals(s.affinity)||s.level!=p.level().dimension()){
            s=new State();s.affinity=a;s.level=p.level().dimension();STATES.put(p,s);
        }
        return s;
    }
    private static boolean ready(ServerPlayer p,int delay){
        long now=p.level().getGameTime(),until=p.getPersistentData().getLongOr("DragonkindWingAbilityUntil",0L);
        if(now<until&&until-now<=200)return false;
        p.getPersistentData().putLong("DragonkindWingAbilityUntil",now+delay);return true;
    }
    static boolean wrapped(ServerPlayer p){
        return WingWrap.held(p);
    }
    private static boolean wildEnemy(Mob m){
        if(m instanceof Enemy||m instanceof InfernoDragon||m.getType().getCategory()==net.minecraft.world.entity.MobCategory.MONSTER)return true;
        var id=net.minecraft.core.registries.BuiltInRegistries.ENTITY_TYPE.getKey(m.getType());
        return id.getNamespace().equals("tensura")&&id.getPath().equals("giant_ant");
    }
    private static boolean hostile(ServerPlayer p,Mob m){
        return (wildEnemy(m)||m.getTarget()==p)&&m.isAlive()&&!m.isSpectator()&&!p.isAlliedTo(m)&&!m.isAlliedTo(p)
            &&!m.isVehicle()&&!(m instanceof net.minecraft.world.entity.TamableAnimal tame&&tame.isTame())
            &&!(m instanceof net.minecraft.world.entity.OwnableEntity pet&&pet.getOwnerReference()!=null)&&p.hasLineOfSight(m);
    }
    private static java.util.List<Mob> near(ServerPlayer p,Vec3 center,double radius){
        return p.level().getEntitiesOfClass(Mob.class,new AABB(center,center).inflate(radius),
            m->m.getBoundingBox().distanceToSqr(center)<=radius*radius&&hostile(p,m));
    }
    private static void wave(ServerPlayer p,State s,Vec3 direction){
        s.center=p.position().add(0,direction==null?.18:.45,0);
        s.side=new Vec3(1,0,0);s.up=new Vec3(0,0,1);
        if(direction!=null){
            s.side=direction.cross(Math.abs(direction.y)>.95?s.side:new Vec3(0,1,0)).normalize();
            s.up=direction.cross(s.side).normalize();
        }
        s.wave=3;
    }
    private static void draw(ServerPlayer p,State s){
        if(s.wave==0)return;
        double radius=(4-s.wave--)*(s.affinity.equals("thunder")?1.25:1.65);
        var fx=switch(s.affinity){
            case "inferno" -> ParticleTypes.FLAME;
            case "glacial" -> ParticleTypes.SNOWFLAKE;
            default -> ParticleTypes.END_ROD;
        };
        for(int i=0;i<18;i++){
            double a=i*Math.PI/9+s.wave*.15;
            Vec3 q=s.center.add(s.side.scale(Math.cos(a)*radius)).add(s.up.scale(Math.sin(a)*radius));
            p.level().sendParticles(fx,q.x,q.y,q.z,1,.025,.04,.025,.012);
        }
    }
    private static void descent(ServerPlayer p,State s){
        boolean fire=s.affinity.equals("inferno");
        Impact.send(p.level(),p.position(),50,fire?Signature.PYRE:Signature.WHITEOUT);
        p.playSound(fire?SoundEvents.GENERIC_EXPLODE.value():SoundEvents.GLASS_BREAK,1.1f,fire?.83f:.58f);
        int n=0;
        var victims=near(p,p.position(),50);
        if(victims.isEmpty()&&p.entityTags().contains("wingdebug"))
            p.sendSystemMessage(net.minecraft.network.chat.Component.literal("Landing triggered, no visible hostile mobs within 50 blocks."));
        for(var m:victims){
            if(fire){
                if(hit(p,m,Signature.PYRE,1)){
                    m.setRemainingFireTicks(Math.max(m.getRemainingFireTicks(),140));
                    Kit.knock(m,.7,p.getX()-m.getX(),p.getZ()-m.getZ());
                }
            }else {
                hit(p,m,Signature.WHITEOUT,.8f);
                if(m.isAlive()&&m.canFreeze()){
                    m.setTicksFrozen(Math.max(m.getTicksFrozen(),m.getTicksRequiredToFreeze()+40));
                    if(m.distanceToSqr(p)<144&&n++<6)Impact.send(p.level(),m.position(),1,Signature.WHITEOUT);
                }
                m.addEffect(new MobEffectInstance(MobEffects.SLOWNESS,100,2),p);
            }
        }
    }
    private static final net.minecraft.resources.ResourceKey<net.minecraft.world.damagesource.DamageType> IMPACT=
        net.minecraft.resources.ResourceKey.create(net.minecraft.core.registries.Registries.DAMAGE_TYPE,
            net.minecraft.resources.Identifier.fromNamespaceAndPath(Dragonkind.ID,"wing_impact"));
    private static float power(ServerPlayer p,LivingEntity victim){
        return WingBalance.power(p.getAttributeValue(Attributes.ATTACK_DAMAGE),victim.getMaxHealth());
    }
    private static boolean hit(ServerPlayer p,Mob target,Signature art,float strength){
        return hit(p,target,art,strength,false);
    }
    private static boolean hit(ServerPlayer p,Mob target,Signature art,float strength,boolean ultimate){
        var source=p.damageSources().source(IMPACT,p);
        {var magic=eternia.power.Hit.of(source);
            magic.element(DragonArts.element(art));
            if(ultimate)magic.order(eternia.power.Hit.Order.ULTIMATE);
            magic.resistBypass(2F);
            magic.barrierBypass(2F);
            magic.undodgeable();
        }
        float amount=power(p,target)*strength;
        float before=target.getHealth();
        boolean accepted=Kit.hurt(target,source,amount);
        if(p.entityTags().contains("wingdebug")){
            p.sendSystemMessage(net.minecraft.network.chat.Component.literal(art+" "+target.getName().getString()
                +" | sent "+amount+" | accepted "+accepted+" | HP "+before+" -> "+target.getHealth()));
        }
        return accepted;
    }
    /** Light never helps an enemy: monsters, creatures hunting a player, other teams, or whoever is fighting the wearer. */
    static boolean friend(ServerPlayer p,LivingEntity e){
        if(e==p)return true;
        if(!(e instanceof Player||e instanceof Mob)||e instanceof Enemy||e instanceof InfernoDragon||e.isSpectator())return false;
        if(e instanceof Mob m&&(m.getType().getCategory()==net.minecraft.world.entity.MobCategory.MONSTER||m.getTarget() instanceof Player))return false;
        if(e.getTeam()!=null&&p.getTeam()!=null&&!p.isAlliedTo(e))return false;
        return p.getLastHurtByMob()!=e&&e.getLastHurtByMob()!=p;
    }
    static void dawn(ServerPlayer p){
        int reach=WingBalance.HEAL_RANGE;
        var hurt=p.level().getEntitiesOfClass(LivingEntity.class,p.getBoundingBox().inflate(reach),
            e->e.isAlive()&&e.getHealth()<e.getMaxHealth()&&e.distanceToSqr(p)<=reach*reach&&friend(p,e)&&(e==p||p.hasLineOfSight(e)));
        if(hurt.isEmpty()||!ready(p,WingBalance.HEAL_EVERY))return;
        Impact.field(p.level(),p.position(),reach,Signature.DAWN);
        p.level().playSound(null,p.blockPosition(),SoundEvents.AMETHYST_BLOCK_CHIME,net.minecraft.sounds.SoundSource.PLAYERS,.8f,1.18f);
        hurt.sort(java.util.Comparator.comparingDouble(e->e.distanceToSqr(p)));
        int marks=0;
        for(var e:hurt){
            e.heal(WingBalance.HEAL_FLAT+e.getMaxHealth()*WingBalance.HEAL_SHARE);
            if(marks++<WingBalance.MARKS)Impact.touch(p.level(),e,Signature.DAWN);
            p.level().sendParticles(ParticleTypes.END_ROD,e.getX(),e.getEyeY(),e.getZ(),9,.4,.65,.4,.06);
        }
    }
    static void field(ServerPlayer p){
        boolean beat=p.tickCount%20<10;
        if(beat){
            Impact.field(p.level(),p.position(),WingBalance.FIELD_RANGE,Signature.MIRAGE);
            if(p.tickCount%60<10)p.level().playSound(null,p.blockPosition(),net.minecraft.sounds.SoundEvent.createVariableRangeEvent(
                net.minecraft.resources.Identifier.fromNamespaceAndPath(Dragonkind.ID,"crest_psychic")),net.minecraft.sounds.SoundSource.PLAYERS,.6f,.7f);
        }
        int n=0;
        var foes=near(p,p.position(),WingBalance.FIELD_RANGE);
        foes.sort(java.util.Comparator.comparingDouble(m->m.distanceToSqr(p)));
        for(var m:foes){
            if(beat&&n<WingBalance.MARKS)Impact.touch(p.level(),m,Signature.MIRAGE);
            if(++n>WingBalance.FIELD_FOES)break;
            var push=m.position().subtract(p.position()).normalize().scale(WingBalance.FIELD_PUSH);
            if(beat&&hit(p,m,Signature.MIRAGE,WingBalance.FIELD_DAMAGE)&&!m.isAlive())continue;
            m.push(push.x,WingBalance.FIELD_LIFT,push.z);m.needsSync=true;
            p.level().sendParticles(ParticleTypes.WITCH,m.getX(),m.getEyeY(),m.getZ(),6,.4,.4,.4,.15);
            m.addEffect(new MobEffectInstance(MobEffects.SLOWNESS,25,3,false,false),p);
        }
        n=0;
        for(var shot:p.level().getEntitiesOfClass(net.minecraft.world.entity.projectile.Projectile.class,p.getBoundingBox().inflate(WingBalance.SHOT_RANGE))){
            Vec3 v=shot.getDeltaMovement();
            if(!(shot.getOwner() instanceof Mob m)||!hostile(p,m)||!p.hasLineOfSight(shot)
                ||shot.getPersistentData().getBooleanOr("DKBent",false)||v.dot(p.position().subtract(shot.position()))<=0)continue;
            shot.setDeltaMovement(v.scale(-1.1));shot.setOwner(p);shot.needsSync=true;
            shot.getPersistentData().putBoolean("DKBent",true);
            Impact.touch(p.level(),shot,Signature.MIRAGE);
            p.level().playSound(null,shot.blockPosition(),SoundEvents.ILLUSIONER_MIRROR_MOVE,net.minecraft.sounds.SoundSource.PLAYERS,.8f,1.5f);
            if(++n>=WingBalance.FIELD_SHOTS)break;
        }
    }
    private static boolean shell(ServerPlayer p){
        State s=STATES.get(p);
        return s!=null&&s.dive.falling&&s.level==p.level().dimension()&&p.isShiftKeyDown()
            &&active(p)&&(DragonWings.affinity(p).equals("earth")||DragonWings.affinity(p).equals("inferno"))&&!p.isInWater()&&!p.isInLava();
    }
    @SubscribeEvent public static void cushion(net.neoforged.neoforge.event.entity.living.LivingFallEvent event){
        if(event.getEntity() instanceof ServerPlayer p&&shell(p))event.setDamageMultiplier(0);
    }
    private static void plunge(ServerPlayer p,State s,boolean glide){
        var w=p.level();
        boolean blocked=p.isInWater()||p.isInLava()||p.onClimbable()||p.hasEffect(MobEffects.LEVITATION);
        int radius=s.dive.step(p.isShiftKeyDown(),glide||p.getAbilities().flying,p.onGround(),blocked,p.getY());
        if(s.dive.falling){
            if(s.affinity.equals("inferno")){
                w.sendParticles(ParticleTypes.FLAME,p.getX(),p.getY()+.9,p.getZ(),18,.51,.61,.51,.06);
                w.sendParticles(ParticleTypes.LAVA,p.getX(),p.getY()+1.2,p.getZ(),2,.36,.41,.36,0);
            }
        }
        if(radius==0||!ready(p,120))return;
        if(s.affinity.equals("inferno")||s.affinity.equals("glacial")){descent(p,s);return;}
        Impact.send(w,p.position(),10*(3+radius),Signature.FAULT);
        var center=net.minecraft.core.BlockPos.containing(p.getX(),p.getY()-.1,p.getZ());
        
        w.playSound(null,center,SoundEvents.GENERIC_EXPLODE.value(),net.minecraft.sounds.SoundSource.PLAYERS,1.4f,.59f);
        w.sendParticles(ParticleTypes.POOF,p.getX(),p.getY()+.15,p.getZ(),24,1.2,.12,1.2,.13);
        for(var m:near(p,p.position(),10*(3+radius))){
            if(hit(p,m,Signature.FAULT,radius*.5f)){
                Kit.knock(m,.55+.32*radius,p.getX()-m.getX(),p.getZ()-m.getZ());
                m.push(0,.26*radius,0);
            }
        }
        if(p.mayBuild())craters.put(p,new Crater(center,radius,w.dimension()));
    }
    private static final WeakHashMap<ServerPlayer,Crater> craters=new WeakHashMap<>();
    private static final class Crater {
        final net.minecraft.core.BlockPos center;
        final int r,span,end;
        final Object dimension;
        int i;
        Crater(net.minecraft.core.BlockPos center,int tier,Object dimension){
            this.center=center;this.dimension=dimension;r=tier==2?14:8;
            span=2*r+1;end=span*span*(tier*4);
        }
        boolean done(ServerPlayer p,int[] budget){
            if(p==null||p.isRemoved()||!p.isAlive()||!p.mayBuild()||p.isSpectator()||p.level().dimension()!=dimension)return true;
            var w=p.level();
            if(!w.getGameRules().get(net.minecraft.world.level.gamerules.GameRules.MOB_GRIEFING))return true;
            while(i<end&&budget[0]>0&&budget[1]>0){
                int x=i%span-r,z=i/span%span-r,y=i/(span*span);
                i++;budget[0]--;
                if(!EarthDive.bowl(x,z,y,r))continue;
                var pos=center.offset(x,-y,z);
                if(w.isOutsideBuildHeight(pos)||!w.hasChunkAt(pos)||!w.getWorldBorder().isWithinBounds(pos)||!w.mayInteract(p,pos))continue;
                var state=w.getBlockState(pos);
                if(state.hasBlockEntity()||!state.getFluidState().isEmpty()||state.getDestroySpeed(w,pos)<0
                    ||state.getDestroySpeed(w,pos)>5||!state.is(CRUMBLE)||!state.canEntityDestroy(w,pos,p))continue;
                var check=net.neoforged.neoforge.common.CommonHooks.fireBlockBreak(w,p.gameMode.getGameModeForPlayer(),p,pos,state);
                if(!check.isCanceled()&&w.getBlockState(pos)==state&&w.destroyBlock(pos,false,p))budget[1]--;
            }
            return i==end;
        }
    }
    private static final net.minecraft.tags.TagKey<net.minecraft.world.level.block.Block> CRUMBLE=
        net.minecraft.tags.TagKey.create(net.minecraft.core.registries.Registries.BLOCK,
            net.minecraft.resources.Identifier.fromNamespaceAndPath(Dragonkind.ID,"earth_crumble"));
    private static void awaken(ServerPlayer p,State s){
        boolean gesture=p.isShiftKeyDown()&&p.onGround()&&!p.isInLava()&&!p.isFallFlying()
            &&!p.getAbilities().flying&&p.getXRot()<=-45;
        if(!gesture&&s.cast.remaining==0&&s.cast.hold==0&&s.cast.released)return;
        var a=Ascension.of(s.affinity);
        if(a==null)return;
        long now=p.level().getGameTime(),left=p.getPersistentData().getLongOr("DragonkindAscensionUntil",0L)-now;
        boolean ready=left<=0||left>Ascension.COOLDOWN;
        int step=s.cast.tick(gesture,ready);
        if(gesture&&!ready&&p.tickCount%20==0)
            notice(p,a,"  "+((left+19)/20)+"s");
        if(step==1){
            if(s.cast.hold%4==0)notice(p,a,"  "+"◆".repeat(s.cast.hold/4)+"◇".repeat(6-s.cast.hold/4));
            if(s.cast.hold==1)p.playSound(SoundEvents.AMETHYST_BLOCK_CHIME,.65f,.66f);
            if(s.cast.hold%2==0){
                double angle=s.cast.hold*.58,r=3.6-s.cast.hold*.12;
                for(int sign:new int[]{-1,1})p.level().sendParticles(ParticleTypes.END_ROD,
                    p.getX()+sign*r*Math.cos(angle),p.getY()+s.cast.hold*.095,p.getZ()+sign*r*Math.sin(angle),3,.08,.08,.08,.015);
            }
        }
        if(step<2)return;
        boolean finish=step==3;
        if(!finish){
            p.getPersistentData().putLong("DragonkindAscensionUntil",now+Ascension.COOLDOWN);
            s.origin=p.position();notice(p,a,"");
        }
        Vec3 o=s.origin;
        if(o==null||p.position().distanceToSqr(o)>64*64||!p.level().hasChunkAt(net.minecraft.core.BlockPos.containing(o)))return;
        Impact.ascend(p.level(),o,a,finish);
        if(a==Ascension.GRACE){
            var allies=p.level().getEntitiesOfClass(LivingEntity.class,new AABB(o,o).inflate(a.radius),
                e->e.isAlive()&&!e.isSpectator()&&e.distanceToSqr(o)<=a.radius*a.radius
                &&(e instanceof Player||e instanceof Mob m&&!wildEnemy(m)&&m.getTarget()==null)&&(e==p||p.hasLineOfSight(e)));
            allies.sort(java.util.Comparator.comparingDouble(e->e.distanceToSqr(p)));
            for(var e:allies.subList(0,Math.min(48,allies.size()))){
                e.removeEffect(MobEffects.WITHER);e.removeEffect(MobEffects.POISON);e.removeEffect(MobEffects.WEAKNESS);
                e.heal(e.getMaxHealth()*.6f);
                boon(e,finish?MANA_REGENERATION:MAGIC_BARRIER,160,1,p);
                if(finish)e.addEffect(new MobEffectInstance(MobEffects.ABSORPTION,200,5),p);
            }
            return;
        }
        if(!finish)switch(a){
            case MOUNTAIN->boon(p,PHYSICAL_BARRIER,200,2,p);
            case WINTER->boon(p,MAGIC_BARRIER,200,2,p);
            case ROAR,SUN->boon(p,STRENGTHEN,180,2,p);
            case BOLT,SKY->p.addEffect(new MobEffectInstance(MobEffects.SPEED,160,2),p);
            case MIND,TIDE->boon(p,MANA_REGENERATION,160,1,p);
            default->{}
        }
        var foes=near(p,o,a.radius);
        foes.sort(java.util.Comparator.comparingDouble(m->m.distanceToSqr(o)));
        float drain=0;
        for(var m:foes.subList(0,Math.min(48,foes.size()))){
            var away=m.position().subtract(o).multiply(1,0,1).normalize();
            if(!finish){
                switch(a){
                    case SUN -> {m.setRemainingFireTicks(240);boon(m,BLACK_BURN,120,0,p);}
                    case WINTER -> {m.setTicksFrozen(Math.max(360,m.getTicksFrozen()));m.addEffect(new MobEffectInstance(MobEffects.SLOWNESS,130,6),p);}
                    case MOUNTAIN -> {m.setDeltaMovement(0,-1.6,0);m.needsSync=true;m.addEffect(new MobEffectInstance(MobEffects.SLOWNESS,100,5),p);}
                    case SKY -> {m.push(-away.x,1.5,-away.z);m.addEffect(new MobEffectInstance(MobEffects.LEVITATION,32,3),p);}
                    case NIGHT -> {m.push(-away.x*1.7,.1,-away.z*1.7);boon(m,FEAR,100,0,p);}
                    case TIDE -> {m.clearFire();m.push(-away.x*2,-.8,-away.z*2);m.addEffect(new MobEffectInstance(MobEffects.SLOWNESS,80,4),p);}
                    case BOLT -> {boon(m,PARALYSIS,60,0,p);m.addEffect(new MobEffectInstance(MobEffects.GLOWING,100,0),p);}
                    case ROAR -> {boon(m,FEAR,80,0,p);m.push(away.x*2,.68,away.z*2);}
                    case VENOM -> {
                        var armor=m.getAttribute(Attributes.ARMOR);
                        if(armor!=null){
                            if(!armor.hasModifier(ETCH))armor.addTransientModifier(new AttributeModifier(ETCH,-.75,AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL));
                            corrosion.put(m,180);
                        }
                        m.addEffect(new MobEffectInstance(MobEffects.WEAKNESS,180,4),p);
                    }
                    case MIND -> {boon(m,PARALYSIS,80,0,p);m.addEffect(new MobEffectInstance(MobEffects.BLINDNESS,100,0),p);}
                    case PLAGUE -> {boon(m,MANA_POISON,180,0,p);boon(m,FATAL_POISON,120,0,p);}
                    default->{}
                }
            }
            float before=m.getHealth();
            if(hit(p,m,a.art,finish?2f:1f,true)){
                if(a==Ascension.NIGHT)drain+=Math.max(0,before-m.getHealth());
                if(finish&&a==Ascension.TIDE)m.push(away.x*2,1,away.z*2);
                if(finish&&a==Ascension.MOUNTAIN)m.push(0,1.35,0);
            }
        }
        if(drain>0)p.heal(Math.min(p.getMaxHealth()*.5f,drain*.25f));
    }
    private static void notice(ServerPlayer p,Ascension a,String extra){
        p.sendOverlayMessage(WingPresentation.tint(net.minecraft.network.chat.Component.literal(a.name+extra),a.id));
    }
    private static void boon(LivingEntity e,java.util.function.Supplier<net.minecraft.world.effect.MobEffect> effect,int duration,int level,ServerPlayer p){
        e.addEffect(new MobEffectInstance(net.minecraft.core.registries.BuiltInRegistries.MOB_EFFECT.wrapAsHolder(effect.get()),duration,level),p);
    }
    static void tick(ServerPlayer p){
        if(!active(p)){if(WingWrap.held(p))WingWrap.drop(p);pose(p,false);STATES.remove(p);return;}
        State s=state(p);String a=s.affinity;Vec3 v=p.getKnownMovement();
        boolean wrapping=WingWrap.held(p);
        boolean inFlight=p.isFallFlying()||p.getAbilities().flying;
        // Vanilla may clear glide before Post when the shift key reaches the server.
        boolean enteredFromFlight=inFlight||s.wasFlying;
        s.wasFlying=inFlight&&!wrapping&&!p.onGround();
        if(wrapping)WingWrap.drop(p);
        boolean glide=WingFlap.eligible(p);
        double speed=v.length();
        Vec3 pos=p.position();
        if(speed>35||!Double.isFinite(speed)||s.previous!=null&&pos.distanceToSqr(s.previous)>1296){pose(p,false);STATES.remove(p);return;}
        if(a.equals("earth")||a.equals("inferno")||a.equals("glacial"))plunge(p,s,enteredFromFlight);
        s.braced=wrapping;
        awaken(p,s);
        if(s.timing.landing(glide,p.onGround(),p.getAbilities().flying||p.isInWater(),v.y)
                &&(a.equals("inferno")||a.equals("glacial"))&&ready(p,120))descent(p,s);
        boolean fast=glide&&speed>1.15;
        if(a.equals("tempest")&&p.onGround()&&s.previous!=null&&s.previous.y-pos.y>.32&&p.tickCount>=s.nextFx){
            Impact.send(p.level(),pos,4,Signature.CYCLONE);s.nextFx=p.tickCount+24;
        }
        switch(a){
            case "light" -> {if(s.braced||p.getAbilities().flying||glide)dawn(p);}
            case "thunder" -> {
                if(s.timing.boom(glide?speed:0)&&ready(p,80)){
                    s.timing.armed=false;
                    wave(p,s,v.normalize());p.playSound(SoundEvents.WARDEN_SONIC_BOOM,.68f,1.3f);
                    Impact.send(p.level(),pos,40,Signature.CLAP);
                    for(var m:near(p,pos,40)){
                        hit(p,m,Signature.CLAP,.5f);
                        Vec3 away=m.position().subtract(pos).normalize();
                        m.push(away.x*1.8,.5,away.z*1.8);m.needsSync=true;

                    }
                }
            }
            case "lightning" -> {
                if(fast&&s.charge<100){
                    if(++s.charge==40)p.playSound(SoundEvents.AMETHYST_BLOCK_CHIME,.85f,1.8f);
                }else if(!fast&&s.charge>0&&p.tickCount%10==0)s.charge--;
                if(s.charge>=40&&p.tickCount%6==0)
                    p.level().sendParticles(ParticleTypes.ELECTRIC_SPARK,p.getX(),p.getY()+.65,p.getZ(),3,.52,.24,.52,.02);
            }
            case "poison" -> {
                if(p.tickCount%10==0)p.removeEffect(MobEffects.POISON);
                if(p.tickCount%3==0){
                    if(fast&&p.tickCount>=s.nextFx){
                        Impact.send(p.level(),pos,2,Signature.BLOOM);s.nextFx=p.tickCount+12;
                    }
                    if(fast)s.wake.addLast(pos);else if(!s.wake.isEmpty())s.wake.removeFirst();
                    while(s.wake.size()>5)s.wake.removeFirst();
                    if(fast)p.level().sendParticles(ParticleTypes.SPORE_BLOSSOM_AIR,p.getX(),p.getY()+.4,p.getZ(),6,.7,.35,.7,.024);
                    if(!s.wake.isEmpty()&&p.tickCount%6==0&&p.getPersistentData().getLongOr("DragonkindWingAbilityUntil",0L)<=p.level().getGameTime()){
                        boolean hit=false;
                        for(var m:near(p,pos,57)){
                            if(m.hasEffect(MobEffects.POISON))continue;
                            for(Vec3 pt:s.wake)if(pt.distanceToSqr(pos)<=1024&&m.getBoundingBox().distanceToSqr(pt)<=625){
                                if(!hit&&!ready(p,20))break;
                                hit=true;m.addEffect(new MobEffectInstance(MobEffects.POISON,120,3),p);
                                hit(p,m,Signature.BLOOM,.12f);break;
                            }
                        }
                    }
                }
            }
            case "water" -> {
                if(WingFlap.surf(p)&&speed>.22&&p.tickCount>=s.nextFx){
                    Impact.send(p.level(),pos,2,Signature.UNDERTOW);s.nextFx=p.tickCount+12;
                }
                if(p.isInWater()&&p.tickCount%10==0){
                    p.addEffect(new MobEffectInstance(MobEffects.DOLPHINS_GRACE,25,0,false,false));
                    p.addEffect(new MobEffectInstance(MobEffects.WATER_BREATHING,25,0,false,false));
                }
            }
            case "psychic" -> {if((s.braced||p.getAbilities().flying&&speed<.35)&&p.tickCount%10==0)field(p);}
            case "withered" -> {
                boolean hidden=glide&&p.level().getMaxLocalRawBrightness(p.blockPosition())<=5;
                if(!s.veiled&&hidden&&p.tickCount>=s.nextFx){
                    Impact.send(p.level(),pos,4,Signature.ECLIPSE);s.nextFx=p.tickCount+60;
                }
                s.veiled=hidden;
                if(hidden&&p.tickCount%8==0)
                    p.addEffect(new MobEffectInstance(MobEffects.INVISIBILITY,14,0,false,false));
            }
        }
        pose(p,s.dive.falling||s.braced||s.charge>=40);
        draw(p,s);s.previous=pos;
    }
    @SubscribeEvent public static void etch(net.neoforged.neoforge.event.tick.ServerTickEvent.Post event){
        if(!craters.isEmpty()){
            int[] budget={700,144};
            craters.entrySet().removeIf(job->job.getValue().done(job.getKey(),budget));
        }
        if(corrosion.isEmpty())return;
        corrosion.entrySet().removeIf(entry->{
            var m=entry.getKey();
            if(m!=null&&m.isAlive()&&!m.isRemoved()&&entry.getValue()>1){entry.setValue(entry.getValue()-1);return false;}
            if(m!=null&&m.getAttribute(Attributes.ARMOR)!=null)m.getAttribute(Attributes.ARMOR).removeModifier(ETCH);
            return true;
        });
    }
    @SubscribeEvent public static void contact(LivingDamageEvent.Post e){
        if(e.getInflictedDamage()<=0||!(e.getEntity() instanceof ServerPlayer p)||!active(p)
            ||!DragonWings.affinity(p).equals("acid")||!(e.getSource().getDirectEntity() instanceof Mob m)
            ||!hostile(p,m))return;
        State acid=state(p);
        if(p.tickCount>=acid.nextFx){
            Impact.send(p.level(),m.position(),4,Signature.ETCH);acid.nextFx=p.tickCount+18;
        }
        p.level().sendParticles(ParticleTypes.SNEEZE,m.getX(),m.getEyeY(),m.getZ(),16,.48,.4,.48,.11);
        m.addEffect(new MobEffectInstance(MobEffects.WEAKNESS,100,1),p);
        if(ready(p,30)&&hit(p,m,Signature.ETCH,.15f)&&!m.isAlive())return;
        var armor=m.getAttribute(Attributes.ARMOR);
        if(armor!=null){
            if(!armor.hasModifier(ETCH))armor.addTransientModifier(new AttributeModifier(ETCH,-.45,AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL));
            corrosion.put(m,100);
        }
    }
    @SubscribeEvent public static void brace(net.neoforged.neoforge.event.entity.living.LivingKnockBackEvent e){
        if(e.getEntity() instanceof ServerPlayer p&&wrapped(p))
            e.setStrength(e.getStrength()*.35f);
    }
    @SubscribeEvent public static void damage(LivingDamageEvent.Pre e){
        if(e.getEntity() instanceof ServerPlayer dragon && !active(dragon) && wrapped(dragon)
            && !e.getSource().is(net.minecraft.tags.DamageTypeTags.BYPASSES_SHIELD) && e.getNewDamage()>0){
            e.setNewDamage(e.getNewDamage()*.5f);
            dragon.playSound(SoundEvents.SHIELD_BLOCK.value(),.42f,.78f);
        }
        if(e.getEntity() instanceof ServerPlayer p&&active(p)){
            String a=DragonWings.affinity(p);var src=e.getSource();float d=e.getNewDamage();
            if(src.is(DamageTypes.FALL)&&(shell(p)||((a.equals("inferno")||a.equals("glacial"))&&state(p).timing.dive>0)))e.setNewDamage(0);
            else if(a.equals("tempest")&&(src.is(DamageTypes.FALL)||src.is(DamageTypes.FLY_INTO_WALL)))e.setNewDamage(0);
            else if(src.is(DamageTypes.FALL)||src.is(DamageTypes.FLY_INTO_WALL))e.setNewDamage(d*(WingFlap.braking(p)?.25f:.5f));
            else if(a.equals("glacial")&&src.is(DamageTypes.FREEZE))e.setNewDamage(0);
            else if(a.equals("inferno")&&(src.is(DamageTypes.IN_FIRE)||src.is(DamageTypes.ON_FIRE)||src.is(DamageTypes.LAVA)))e.setNewDamage(d*.4f);
            if(wrapped(p)&&!src.is(DamageTypes.FELL_OUT_OF_WORLD)&&!src.is(DamageTypes.GENERIC_KILL)&&e.getNewDamage()>0){
                float incoming=e.getNewDamage();
                e.setNewDamage(incoming*WingBalance.taken(a));
                p.playSound(SoundEvents.SHIELD_BLOCK.value(),.42f,.78f);
                if(p.entityTags().contains("wingdebug"))p.sendSystemMessage(net.minecraft.network.chat.Component.literal(
                    "Wrap "+incoming+" -> "+e.getNewDamage()));
            }
        }
        if(e.getNewDamage()>0&&e.getEntity() instanceof Mob m&&e.getSource().is(DamageTypes.PLAYER_ATTACK)&&e.getSource().getDirectEntity() instanceof ServerPlayer p&&active(p)&&hostile(p,m)&&DragonWings.affinity(p).equals("lightning")){
            State s=state(p);if(s.charge>=40&&ready(p,80)){s.charge=0;pose(p,s.braced);Impact.send(p.level(),m.position(),5,Signature.ARC);p.level().sendParticles(ParticleTypes.ELECTRIC_SPARK,m.getX(),m.getEyeY(),m.getZ(),42,.8,1,.8,.24);e.setNewDamage(e.getNewDamage()+power(p,m));p.playSound(SoundEvents.TRIDENT_THUNDER.value(),.53f,1.55f);}
        }
    }
}
