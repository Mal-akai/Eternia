package eternia.dragonkind;
import eternia.text.Voice;
import net.minecraft.core.BlockPos;

import static eternia.dragonkind.Profiles.*;
import net.minecraft.resources.Identifier;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.effect.*;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerBossEvent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.BossEvent;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.ai.attributes.*;
import net.minecraft.world.entity.ai.control.FlyingMoveControl;
import net.minecraft.world.entity.ai.goal.FloatGoal;


import net.minecraft.world.entity.ai.navigation.FlyingPathNavigation;
import net.minecraft.world.entity.ai.navigation.PathNavigation;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

public final class InfernoDragon extends Monster implements eternia.model.Animated {
    private static final EntityDataAccessor<Integer> CARGO=SynchedEntityData.defineId(InfernoDragon.class,EntityDataSerializers.INT);
    int cargoId(){return entityData.get(CARGO);}
    private static final EntityDataAccessor<Boolean> FEMALE=SynchedEntityData.defineId(InfernoDragon.class,EntityDataSerializers.BOOLEAN);
    boolean femaleForm(){return entityData.get(FEMALE)&&SPECIES.contains(art());}
    private static final float HP = 10000;
    private static final EntityDataAccessor<Integer> ACTION = SynchedEntityData.defineId(InfernoDragon.class, EntityDataSerializers.INT);
    private final ServerBossEvent boss = new ServerBossEvent(java.util.UUID.randomUUID(),getDisplayName(), BossEvent.BossBarColor.RED, BossEvent.BossBarOverlay.PROGRESS);
    private int cooldown = 40, actionTicks;
    boolean initialized, noReward = true;
    public InfernoDragon(EntityType<? extends Monster> type, Level level) {
        super(type, level);
        airControl = new FlyingMoveControl(this, 55, true);
        airPath=navigation;
        moveControl=airControl;
        landControl=new net.minecraft.world.entity.ai.control.MoveControl(this);
        landPath=Pathfinding.land(this,level);
        setNoGravity(true);
        xpReward = 50;
    }
    public static AttributeSupplier.Builder attributes() {
        return Monster.createMonsterAttributes().add(Attributes.MAX_HEALTH, HP).add(Attributes.ATTACK_DAMAGE, 150)
            .add(Attributes.ARMOR, 20).add(Attributes.ARMOR_TOUGHNESS, 12).add(Attributes.KNOCKBACK_RESISTANCE, 1)
            .add(Attributes.MOVEMENT_SPEED, .28).add(Attributes.FLYING_SPEED, .45).add(Attributes.FOLLOW_RANGE, 64);
    }
    @Override protected void defineSynchedData(SynchedEntityData.Builder b) { super.defineSynchedData(b); b.define(MOOD,0);b.define(CARGO,0);b.define(FEMALE,false);b.define(ACTION, 0);b.define(PACE,0);b.define(BEAM,new org.joml.Vector3f());b.define(COLOR,0); b.define(ART,"inferno"); b.define(TIER,0); b.define(RARE,false); b.define(BODY,Body.REAVER.ordinal()); }
    @Override protected PathNavigation createNavigation(Level level) { return Pathfinding.air(this, level); }
    @Override protected void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
        // A recent hit contributes evidence. Vanilla retaliation would overwrite the selected healer.
        // Visible players are ranked by acquire() after vanilla retaliation.
    }
    private static final EntityDataAccessor<Integer> MOOD=SynchedEntityData.defineId(InfernoDragon.class,EntityDataSerializers.INT);
    int mood(){return entityData.get(MOOD);}
    private final Rivals rivals=new Rivals();
    int chewing, settleTicks, sated,searchFood;
    private int nextVisit;
    private void remember(Player p,boolean win){
        rivals.encounter(p.getUUID(),level().getGameTime(),p.blockPosition().asLong(),level().dimension().identifier().toString(),win);
    }
    boolean revisit(ServerLevel w){
        if(age<2||tickCount<nextVisit||life.ore!=null||life.cargo!=null||life.den!=null&&life.build<12)return false;
        nextVisit=tickCount+600;
        Rivals.Record best=null;
        for(var r:rivals.book.values()){
            if(rivals.get(r.id(),w.getGameTime())==null||r.wounds()==0||w.getGameTime()-r.seen()<400||
                !w.dimension().identifier().toString().equals(r.realm()))continue;
            BlockPos site=BlockPos.of(r.site());
            if(!site.closerToCenterThan(position(),56)||site.closerToCenterThan(position(),9)||
                !home.closerToCenterThan(Vec3.atCenterOf(site),radius())||!eternia.world.Loaded.column(w, site))continue;
            if(best==null||r.seen()>best.seen())best=r;
        }
        if(best==null)return false;
        nextVisit=tickCount+4800;
        return Ecology.fly(w,this,BlockPos.of(best.site()).above(5),"revisit");
    }
    @Override public boolean killedEntity(ServerLevel w,LivingEntity prey,DamageSource source){
        boolean result=super.killedEntity(w,prey,source);
        if(result&&prey.isDeadOrDying()){
            if(prey instanceof Player p)remember(p,true);
            Ecology.eat(this,prey);
            if(prey instanceof InfernoDragon rival&&rival.age>age)configure(profile,age+1);
            else if(prey instanceof InfernoDragon&&age<4)elapsed=(int)Math.min(Integer.MAX_VALUE-1L,(long)elapsed+Math.max(1200,stats().growTicks()/5));
        }
        return result;
    }
    @Override public void die(DamageSource source){
        super.die(source);
        if(dead&&level() instanceof ServerLevel w){
            navigation.stop();stopAttack();setNoGravity(false);
            setDeltaMovement(getDeltaMovement().multiply(.42,.25,.42));
            Ecology.death(w,this);
        }
    }
    @Override public void remove(Entity.RemovalReason reason){
        if(reason==Entity.RemovalReason.DISCARDED&&life!=null&&life.den!=null&&level() instanceof ServerLevel w)
            Ecology.death(w,this);
        if(reason==Entity.RemovalReason.KILLED&&level() instanceof ServerLevel sl)eternia.world.Influences.remove(sl,"dragon:"+getUUID());
        super.remove(reason);
    }
    @Override public boolean removeWhenFarAway(double distance) { return false; }
    @Override public void startSeenByPlayer(ServerPlayer player) { super.startSeenByPlayer(player); boss.addPlayer(player); }
    @Override public void stopSeenByPlayer(ServerPlayer player) { super.stopSeenByPlayer(player); boss.removePlayer(player); }
    private static final EntityDataAccessor<String> ART=SynchedEntityData.defineId(InfernoDragon.class,EntityDataSerializers.STRING);
    private static final EntityDataAccessor<Integer> TIER=SynchedEntityData.defineId(InfernoDragon.class,EntityDataSerializers.INT);
    /** Client only: a grown dragon of this element that stands in no world, for its picture in the Codex. */
    public static InfernoDragon portrait(net.minecraft.world.level.Level level,TaoAffinity element){
        var d=new InfernoDragon(Dragonkind.INFERNO.get(),level);
        d.entityData.set(ART,element.id);d.entityData.set(TIER,2);d.setBody(Body.REAVER);
        return d;
    }
    String geometry(){int n=entityData.get(TIER);return art()+(entityData.get(RARE)&&SPECIES.contains(art())?"_rare":"")+(femaleForm()?"_female":"")+(n>0&&SPECIES.contains(art())?"_"+n:"");}
    Species profile=live.get("inferno");
    final Brood life=new Brood();
    int age,elapsed;
    /** Growth stage, 0 (hatchling) and up; 3 and above count as adult. */
    public int growth(){return age;}
    /** Home and grown: the den itself fights for it. */
    public boolean inLair(){return Lair.home(this);}
    @Override public boolean fireImmune(){return art().equals("inferno")||super.fireImmune();}
    @Override public boolean canBreatheUnderwater(){return art().equals("water")||super.canBreatheUnderwater();}
    java.util.UUID premature,eggThief;
    private java.util.UUID announcedTarget;
    private boolean hunt;
    private double[] restored;
    private float savedFraction=-1;
    void authorizeHunt(){hunt=true;}
    private boolean applied,enraged;
    private Vec3 aim;
    net.minecraft.core.BlockPos home;
    java.util.UUID family;
    private int temperament=-1,variant;
    private static final EntityDataAccessor<Integer> BODY=SynchedEntityData.defineId(InfernoDragon.class,EntityDataSerializers.INT);
    private boolean bodyKnown;
    Body body(){return Body.values()[Math.clamp(entityData.get(BODY),0,Body.values().length-1)];}
    /** Chooses the build. Call configure afterwards on a dragon already in the world, so its stats follow. */
    void setBody(Body body){bodyKnown=true;entityData.set(BODY,body.ordinal());refreshDimensions();}
    @Override protected EntityDimensions getDefaultDimensions(Pose pose){return body().hitbox;}
    @Override public void onSyncedDataUpdated(EntityDataAccessor<?> key){
        super.onSyncedDataUpdated(key);
        if(BODY.equals(key))refreshDimensions();
    }
    private static final EntityDataAccessor<Boolean> RARE=SynchedEntityData.defineId(InfernoDragon.class,EntityDataSerializers.BOOLEAN);
    String texture(){return art()+(entityData.get(RARE)&&SPECIES.contains(art())?"_rare":"")+(femaleForm()?"_female":"")+(SPECIES.contains(art())&&entityData.get(TIER)>0?"_age"+entityData.get(TIER):"");}
    private void establish(){
        life.init(this);entityData.set(FEMALE,life.female);
        if(!bodyKnown)setBody(Body.roll(random));
        if(home==null)home=blockPosition();
        if(family==null)family=getUUID();
        if(temperament<0){
            temperament=random.nextInt(3);
            variant=random.nextInt(32)==0?1:0;
        }
        entityData.set(RARE,variant==1);
    }
    boolean adopt(InfernoDragon child){
        if(child==this||age<2||child.age>=2||level()!=child.level()||distanceToSqr(child)>32*32||!profile.id().equals(child.profile.id()))return false;
        establish();child.establish();
        child.family=family;child.home=home;
        return true;
    }
    private int radius(){return (life.female&&life.laid>0&&life.rest>0?16:0)+switch(temperament){case 0 -> 18;case 1 -> 32;default -> 48;}+age*3;}
    private boolean intruder(LivingEntity other){
        return home!=null && home.closerToCenterThan(other.position(),radius()) && home.closerToCenterThan(position(),radius()+12);
    }
    private void patrol(ServerLevel world){
        if((tickCount+getId())%30!=0)return;
        if(age>=2){
            for(var young:world.getEntitiesOfClass(InfernoDragon.class,getBoundingBox().inflate(24),d->d.age<2&&kin(d))){
                var foe=young.getLastHurtByMob();
                if(foe!=null&&young.tickCount-young.getLastHurtByMobTimestamp()<=120&&intruder(foe)&&canAttack(foe)
                   &&eligible(foe)){
                    setTarget(foe);return;
                }
            }
        }
        if(!getNavigation().isDone()||!eternia.world.Loaded.column(world, home))return;
        var goal=home;
        if(home.closerToCenterThan(position(),8)){
            if(random.nextInt(4)!=0)return;
            int n=radius()/2;
            goal=home.offset(random.nextInt(n*2+1)-n,random.nextInt(5),random.nextInt(n*2+1)-n);
        }
        if(eternia.world.Loaded.column(world, goal)&&world.isEmptyBlock(goal))
            getNavigation().moveTo(goal.getX()+.5,goal.getY(),goal.getZ()+.5,.8);
    }
    String art(){return entityData.get(ART);}
    int renderTier(){return entityData.get(TIER);}
    private Stage stats(){return profile.stages().get(age);}
    private String readCombat(net.minecraft.core.Holder<Attribute> k){
        var instance=getAttribute(k);
        return instance==null?"unavailable":Double.toString(instance.getValue());
    }
    private void base(net.minecraft.core.Holder<Attribute> key,double value){
        var a=getAttribute(key);
        if(a!=null)a.setBaseValue(value);
    }
    void configure(Species p,int stage){
        Stage previous=stats();
        boolean changing=applied&&age!=stage;
        float ratio=getHealth()/Math.max(1,getMaxHealth());
        if(age!=stage)elapsed=0;
        profile=p;age=stage;savedId=p.id();establish();
        Stage a=stats();Body b=body();
        // Tensura's capacity callbacks award combat attributes. Apply the profile last.
        base(eternia.power.Stats.MAX_MANA,a.mp());base(eternia.power.Stats.MAX_STAMINA,a.ap());
        base(Attributes.MAX_HEALTH,a.hp()*life.vigor());base(Attributes.ARMOR,a.armor()*Math.sqrt(life.vigor()));
        base(eternia.power.Stats.ACCURACY,20+12*age);
        base(eternia.power.Stats.CRIT_CHANCE,5+3*age);
        base(Attributes.ATTACK_DAMAGE,a.attack()*life.vigor()*b.attack);base(Attributes.SCALE,a.scale()*b.size);
        base(Attributes.FLYING_SPEED,Math.min(2,p.flight()*1.15*b.speed));
        base(Attributes.MOVEMENT_SPEED,(.36 + .018*age)*b.speed);
        base(eternia.power.Stats.MAX_SPIRIT,a.soul());
        entityData.set(ART,p.art());entityData.set(TIER,age);
        setCustomName(WingPresentation.tint(Component.literal(p.name()+" • "+b.label()+" • "+TaoRank.forBand(age).label),p.art()));
        boss.setColor(WingPresentation.bar(p.art()));
        boss.setName(getDisplayName());
        refreshDimensions();
        if(initialized)setHealth(getMaxHealth()*ratio);
        else setHealth(getMaxHealth());
        if(changing && initialized){
            var e=eternia.power.Vitals.of(this);
            if(e!=null){
                e.setMana(Math.min(a.mp(),e.mana()/previous.mp()*a.mp()));
                e.setStamina(Math.min(a.ap(),e.stamina()/previous.ap()*a.ap()));
                e.setSpirit(Math.min(a.soul(),e.spirit()/previous.soul()*a.soul()));
                e.markDirty();
            }
        }
        applied=true;
    }
    @Override protected void addAdditionalSaveData(net.minecraft.world.level.storage.ValueOutput out){
        super.addAdditionalSaveData(out);var t=new CompoundTag();save(t);out.store("Dragonkind",CompoundTag.CODEC,t);
    }
    private void save(CompoundTag t){
        wounds.save(t);
        life.save(t);if(premature!=null)t.store("DKPremature",net.minecraft.core.UUIDUtil.CODEC,premature);
        t.putInt("DKFull",sated);
        int n=0;
        for(var r:rivals.book.values()){
            var v=new CompoundTag();v.store("id",net.minecraft.core.UUIDUtil.CODEC,r.id());v.putLong("time",r.seen());v.putLong("site",r.site());
            v.putString("realm",r.realm());v.putInt("wounds",r.wounds());v.putInt("wins",r.victories());
            t.put("DKRival"+n++,v);
        }
        if(initialized && !level().isClientSide()){
            var e=eternia.power.Vitals.of(this);
            if(e!=null){
                t.putDouble("DKSoul",restored==null?e.spirit():restored[0]);
                t.putDouble("DKMP",restored==null?e.mana():restored[1]);
                t.putDouble("DKAP",restored==null?e.stamina():restored[2]);
                t.putFloat("DKHealthFraction",savedFraction>=0?savedFraction:getHealth()/Math.max(1,getMaxHealth()));
            }
        }
        if(bodyKnown)t.putString("DKBody",body().key());
        if(home!=null)t.putLong("DKHome",home.asLong());
        if(family!=null)t.store("DKFamily",net.minecraft.core.UUIDUtil.CODEC,family);
        t.putInt("DKMood",temperament);t.putInt("DKVariant",variant);
        t.putBoolean("DKHunt",hunt);t.putBoolean("DragonkindInitialized",initialized);t.putBoolean("DragonkindNoReward",noReward);
        t.putString("DKType",savedId);t.putInt("DKStage",age);t.putInt("DKTime",elapsed);
        t.putInt("DKCooldown",cooldown);t.putBoolean("DKRage",enraged);
        if(escape>0&&escapeThreat!=null&&retreatOrigin!=null){
            t.store("DKPursuer",net.minecraft.core.UUIDUtil.CODEC,escapeThreat);t.putLong("DKThreatPoint",BlockPos.containing(retreatOrigin).asLong());
        }
        t.putBoolean("DKFinal",desperate);t.putBoolean("DKRetreated",retreated);t.putInt("DKGrip",gripDelay);
        if(victim!=null)t.store("DKRelease",net.minecraft.core.UUIDUtil.CODEC,victim);
    }
    private String savedId="inferno";
    @Override protected void readAdditionalSaveData(net.minecraft.world.level.storage.ValueInput in){
        super.readAdditionalSaveData(in);load(in.read("Dragonkind",CompoundTag.CODEC).orElseGet(CompoundTag::new));
    }
    private void load(CompoundTag t){
        wounds.load(t);
        life.load(t);premature=t.read("DKPremature",net.minecraft.core.UUIDUtil.CODEC).isPresent()?t.read("DKPremature",net.minecraft.core.UUIDUtil.CODEC).orElseThrow():null;
        sated=Math.clamp(t.getIntOr("DKFull",0),0,2400);
        rivals.book.clear();
        for(int n=0;n<4;n++){
            var v=t.getCompoundOrEmpty("DKRival"+n);
            if(!v.read("id",net.minecraft.core.UUIDUtil.CODEC).isPresent())continue;
            var id=v.read("id",net.minecraft.core.UUIDUtil.CODEC).orElseThrow();
            rivals.book.put(id,new Rivals.Record(id,Math.clamp(v.getIntOr("wounds",0),0,6),Math.clamp(v.getIntOr("wins",0),0,6),
                v.getLongOr("time",0L),v.getLongOr("site",0L),v.getStringOr("realm","")));
        }
        if(t.contains("DKMP")&&t.contains("DKAP")&&t.contains("DKSoul")){
            restored=new double[]{t.getDoubleOr("DKSoul",0D),t.getDoubleOr("DKMP",0D),t.getDoubleOr("DKAP",0D)};
            if(t.contains("DKHealthFraction"))savedFraction=Math.clamp(t.getFloatOr("DKHealthFraction",0F),0,1);
        }
        Body kept=Body.find(t.getStringOr("DKBody",""));   // dragons from before builds get one the first time they load
        if(kept!=null)setBody(kept);
        home=t.contains("DKHome")?net.minecraft.core.BlockPos.of(t.getLongOr("DKHome",0L)):null;
        family=t.read("DKFamily",net.minecraft.core.UUIDUtil.CODEC).isPresent()?t.read("DKFamily",net.minecraft.core.UUIDUtil.CODEC).orElseThrow():null;
        temperament=t.contains("DKMood")?Math.clamp(t.getIntOr("DKMood",0),-1,2):-1;
        variant=t.getIntOr("DKVariant",0)==1?1:0;
        hunt=t.getBooleanOr("DKHunt",false);initialized=t.getBooleanOr("DragonkindInitialized",false);
        noReward=!t.contains("DragonkindNoReward")||t.getBooleanOr("DragonkindNoReward",false);
        savedId=t.contains("DKType")?t.getStringOr("DKType",""):"inferno";
        age=Math.clamp(t.getIntOr("DKStage",0),0,4);elapsed=Math.max(0,t.getIntOr("DKTime",0));
        cooldown=Math.clamp(t.getIntOr("DKCooldown",0),20,1200);
        desperate=false;retreated=t.getBooleanOr("DKRetreated",false);
        if(retreated&&(!t.read("DKPursuer",net.minecraft.core.UUIDUtil.CODEC).isPresent()||!t.contains("DKThreatPoint")))retreated=false;
        if(retreated&&t.read("DKPursuer",net.minecraft.core.UUIDUtil.CODEC).isPresent()&&t.contains("DKThreatPoint")){
            escapeThreat=t.read("DKPursuer",net.minecraft.core.UUIDUtil.CODEC).orElseThrow();retreatOrigin=Vec3.atCenterOf(BlockPos.of(t.getLongOr("DKThreatPoint",0L)));
            escape=320;lastBlow=tickCount;
        }
        gripDelay=Math.clamp(t.getIntOr("DKGrip",0),0,180);
        if(t.read("DKRelease",net.minecraft.core.UUIDUtil.CODEC).isPresent())victim=t.read("DKRelease",net.minecraft.core.UUIDUtil.CODEC).orElseThrow();
        enraged=t.getBooleanOr("DKRage",false);applied=false;
    }
    @Override public SpawnGroupData finalizeSpawn(net.minecraft.world.level.ServerLevelAccessor level, net.minecraft.world.DifficultyInstance difficulty, EntitySpawnReason reason, SpawnGroupData data){
        noReward=reason!=EntitySpawnReason.NATURAL;
        return super.finalizeSpawn(level,difficulty,reason,data);
    }
    void maintainExistence(){
        var e=eternia.power.Vitals.of(this);
        if(e==null)return;
        if(restored!=null){
            e.setSpirit(Math.min(stats().soul(),restored[0]));
            e.setMana(Math.min(stats().mp(),restored[1]));
            e.setStamina(Math.min(stats().ap(),restored[2]));
            restored=null;e.markDirty();initialized=true;
        }
        if(!initialized){
            e.setSpirit(stats().soul());e.setMana(stats().mp());e.setStamina(stats().ap());
            initialized=true;e.markDirty();
        }
        if(e.noRewards()!=noReward){e.setNoRewards(noReward);e.markDirty();}
    }
    private String lastHit="none";
    String inspect(){
        var e=eternia.power.Vitals.of(this);
        var h=getAttribute(Attributes.MAX_HEALTH);
        return profile.name()+" "+body().label()+" "+TaoRank.forBand(age).label+" (Tao minimum "+TaoRank.forBand(age).minimumTao+")"+life.report()+" rivals="+rivals.book.size()+" full="+sated+" mood="+mood()+" ticks="+elapsed+" HP="+getHealth()+"/"+getMaxHealth()
            +" base="+h.getBaseValue()+" modifiers="+h.getModifiers()+" armor="+getArmorValue()
            +" soulMax="+getAttributeValue(eternia.power.Stats.MAX_SPIRIT)+" mpMax="+getAttributeValue(eternia.power.Stats.MAX_MANA)+" apMax="+getAttributeValue(eternia.power.Stats.MAX_STAMINA)+" attack="+getAttributeValue(Attributes.ATTACK_DAMAGE)+" scale="+getScale()
            +(e==null?" no existence":" soul="+e.spirit()+" EP="+e.appraisal()+" MP="+e.mana()+" AP="+e.stamina())
            +" rank="+Math.round(rank()*100)/100.0+" yielding="+avoid+" fleeing="+escape+" final="+desperate+" travel="+(navigation==landPath?"ground":"air")+" home="+home+" family="+family+" radius="+radius()+" morph="+variant+" enraged="+enraged+" action="+entityData.get(ACTION)+" remaining="+actionTicks+" cooldown="+cooldown+" rewards="+(!noReward||hunt)+" skipEP="+noReward+" analysis="+analysis+" crit="+readCombat(eternia.power.Stats.CRIT_CHANCE)+" dodgeNegate="+readCombat(eternia.power.Stats.ACCURACY)+" tactic="+tactic+" misses="+misses+" nearbyPrey="+allies+" quarry="+(getTarget()==null?"none":getTarget().getName().getString())+" grip="+gripReport+" lastHit="+lastHit;
    }
    @Override protected void dropCustomDeathLoot(ServerLevel world,DamageSource src,boolean playerKill){
        super.dropCustomDeathLoot(world,src,playerKill);
        if(life.cargo!=null){spawnAtLocation((ServerLevel)level(),life.cargo);life.cargo=null;}
        if((noReward&&!hunt)||!playerKill)return;
        if(hunt&&!(src.getEntity() instanceof Player))return;
        hunt=false;
        noReward=true;
        for(var d:profile.drops())if(random.nextFloat()<d.chance()){
            if(age<2&&d.item().equals(Dragonkind.ID+":"+profile.id()+"_heart"))continue;
            var item=BuiltInRegistries.ITEM.getOptional(Identifier.parse(d.item())).orElse(null);
            if(item==null)continue;
            int count=(d.min()+random.nextInt(d.max()-d.min()+1))<<age;
            while(count>0){
                var stack=new ItemStack(item);
                int batch=Math.min(count,Math.max(1,stack.getMaxStackSize()));
                stack.setCount(batch);DragonHeart.stamp(stack,age);spawnAtLocation((ServerLevel)level(),stack);count-=batch;
            }
        }
    }
    @Override protected void tickDeath(){
        if(++deathTime>=74&&!level().isClientSide()&&!isRemoved()){
            level().broadcastEntityEvent(this,(byte)60);
            remove(net.minecraft.world.entity.Entity.RemovalReason.KILLED);
        }
    }
    // Body-part damage (issue #18): head shots matter, the armoured torso shrugs blows off, broken wings ground it.
    final eternia.combat.Anatomy.Wounds wounds=new eternia.combat.Anatomy.Wounds();
    eternia.combat.Anatomy.Profile anatomy(){return "withered".equals(art())?eternia.combat.Anatomy.DARKNESS:eternia.combat.Anatomy.LIGHT;}
    public eternia.combat.Anatomy.Wounds wounds(){return wounds;}
    public boolean wingBroken(){return wounds.grounded();}
    @Override public boolean hurtServer(ServerLevel hurtLevel,DamageSource src,float amount){
        if(src.getEntity() instanceof InfernoDragon dragon&&kin(dragon))return false;
        var zone=eternia.combat.Anatomy.zoneOf(this,modelNamespace(),modelName(),getScale(),src);
        amount*=anatomy().of(zone);
        float zoneHp=getHealth();
        boolean landed=hurtServerZoned(hurtLevel,src,amount);
        float lost=Math.max(0,zoneHp-getHealth());
        if(lost>0&&wounds.record(zone,lost,getMaxHealth(),anatomy(),tickCount)){
            stopAttack();navigation.stop();cooldown=Math.max(cooldown,eternia.combat.Anatomy.STAGGER_TICKS);
            voice("step",.9F);
            hurtLevel.sendParticles(net.minecraft.core.particles.ParticleTypes.CRIT,getX(),getEyeY(),getZ(),14,.6,.4,.6,.15);
        }
        if(lost>0&&(zone==eternia.combat.Anatomy.Zone.WING_L||zone==eternia.combat.Anatomy.Zone.WING_R)&&wounds.grounded()&&isNoGravity())
            hurtLevel.sendParticles(net.minecraft.core.particles.ParticleTypes.CLOUD,getX(),getY()+getBbHeight()*.7,getZ(),10,1,.3,1,.05);
        return landed;
    }
    private boolean hurtServerZoned(ServerLevel hurtLevel,DamageSource src,float amount){
        // Blasts and fire count too: only the void and /kill go straight through.
        if(!src.is(net.minecraft.tags.DamageTypeTags.BYPASSES_INVULNERABILITY))amount=body().soften(amount*(1-stats().reduction())*(eggThief!=null?.8f:1f),getMaxHealth()*profile.hitCap());
        float hpBefore=getHealth();
        boolean result=super.hurtServer(hurtLevel,src,amount);
        if(result&&src.getEntity() instanceof Player hitter&&level() instanceof ServerLevel&&eligible(hitter)){
            if(hpBefore>getHealth())remember(hitter,false);
            intel(hitter).incoming(Math.max(0,hpBefore-getHealth())/Math.max(1,getMaxHealth()),distanceToSqr(hitter)<64);
        }
        if(result&&level() instanceof ServerLevel&&src.getEntity() instanceof LivingEntity other
                &&(!(other instanceof Player)||profile.power().equals("radiance"))&&getTarget()==null&&eligible(other)&&canAttack(other)
                &&avoid==0&&escape==0&&hasLineOfSight(other))setTarget(other);
        if((result||hpBefore>getHealth())&&!isNoAi()&&level() instanceof ServerLevel&&src.getEntity() instanceof LivingEntity attacker&&eligible(attacker)&&Resolve.withdraw(vitality(),retreated)&&isAlive())startEscape(attacker);
        if(result&&berth!=null)leaveBed(160);
        if(result&&src.getEntity()!=null){
            pressure=tickCount-lastBlow<55?pressure+1:1;lastBlow=tickCount;
            if(pressure>=2&&actionTicks==0)cooldown=Math.min(cooldown,5);
            if(pressure>=3&&victim!=null){gripReport="broken by hits@"+tickCount;stopAttack();cooldown=5;}
        }
        return result;
    }
    float limitSoulDamage(float amount){
        return body().soften(amount*(1-stats().reduction()*.75F),stats().soul()*profile.hitCap());
    }
    // Action IDs double as compact network state. All hit windows run on the server.
    static final java.util.List<String> MOVES=java.util.List.of("look","bite","breath","rage","tail","rake","snatch","maul","dive","sweep","carry","clamp");
    private static final int[] LENGTH={0,20,52,30,28,22,24,22,30,54,54,32};
    private static final EntityDataAccessor<org.joml.Vector3fc> BEAM=SynchedEntityData.defineId(InfernoDragon.class,EntityDataSerializers.VECTOR3);
    private static final EntityDataAccessor<Integer> COLOR=SynchedEntityData.defineId(InfernoDragon.class,EntityDataSerializers.INT);
    /** Zero while no breath is coming out; otherwise the main colour of its element's BreathStyle. */
    int beamColor(){return entityData.get(COLOR);}
    Vec3 beamVector(){var v=entityData.get(BEAM);return new Vec3(v.x(),v.y(),v.z());}
    private static final EntityDataAccessor<Integer> PACE=SynchedEntityData.defineId(InfernoDragon.class,EntityDataSerializers.INT);
    private boolean desperate,retreated;
    private int escape,avoid,gripDelay,lastMove,forced,step,pressure,lastBlow=-100,activeTime;
    private Vec3 danger,heading,retreatOrigin;
    private java.util.UUID escapeThreat;
    private java.util.UUID victim;
    private double liftStart;
    int action(){return entityData.get(ACTION);}
    boolean yielding(){return avoid>0;}
    boolean fleeing(){return escape>0||retreated&&vitality()<.65;}
    boolean finalStand(){return desperate;}
    void queue(int n){forced=n;cooldown=0;}
    void requestArt(){queue(12);}
    void requestBreath(){queue(2);}
    private double vitality(){return (double)getHealth()/Math.max(1,getMaxHealth());}
    double rank(){
        var e=eternia.power.Vitals.of(this);
        double ep=e==null?(double)stats().mp()+stats().ap():Math.max(0,e.appraisal());
        return (1+age*.55+getScale()*.45+Math.sqrt(getAttributeValue(Attributes.ATTACK_DAMAGE)/11)
            +Math.sqrt(getMaxHealth()/800.)+Math.log1p(ep/2000000.))*(.55+.45*vitality());
    }
    boolean kin(InfernoDragon other){return life.relative(this,other)||family!=null&&family.equals(other.family);}
    boolean friendly(InfernoDragon other){return kin(other)||Ecology.compatible(this,other);}
    boolean eligible(LivingEntity t){
        return t!=this&&t.isAlive()&&!t.isRemoved()&&t.level()==level()&&!t.isSpectator()
            &&!(t instanceof Player p&&p.isCreative())&&!(t instanceof InfernoDragon d&&friendly(d))&&!isAlliedTo(t);
    }
    private void pace(int n){entityData.set(PACE,n);}
    private int nextArt=80;
    private Signature casting;
    private Vec3 mark;
    private void cast(ServerLevel w,int time){
        if(time<=15&&time%3==0&&profile.particles()>0){
            for(int i=0;i<8;i++){
                double angle=i*Math.PI/4+time*.12;
                w.sendParticles(effect(),mark.x+casting.radius*Math.cos(angle),mark.y+.25,
                    mark.z+casting.radius*Math.sin(angle),1,.06,.08,.06,0);
            }
            w.sendParticles(effect(),getX(),getEyeY(),getZ(),5,.65,.45,.65,.025);
        }
        if(time!=18||distanceToSqr(mark)>38*38)return;
        if(profile.particles()>0)w.sendParticles(effect(),mark.x,mark.y+.6,mark.z,36,1.5,.8,1.5,.15);
        playSound(SoundEvents.ENDER_DRAGON_FLAP,1.9f,.68f);
        int r=casting.radius;
        if(profile.particles()>0)Impact.send(w,mark,r,casting);
        var hits=w.getEntitiesOfClass(LivingEntity.class,new net.minecraft.world.phys.AABB(mark,mark).inflate(r),
            e->(e instanceof Mob||e instanceof Player)&&eligible(e)&&canAttack(e)
                &&e.position().distanceToSqr(mark)<=r*r&&hasLineOfSight(e));
        hits.sort(java.util.Comparator.comparingDouble(e->e.position().distanceToSqr(mark)));
        int count=0;
        Vec3 arc=getEyePosition();
        for(var e:hits){
            if(count>=5||!isAlive())break;
            if(casting==Signature.ARC){
                if(clip(w,arc,e.getEyePosition()).distanceToSqr(e.getEyePosition())>.05)continue;
                if(profile.particles()>0)for(int i=1;i<9;i++){
                    var q=arc.lerp(e.getEyePosition(),i/9.);
                    w.sendParticles(effect(),q.x,q.y,q.z,2,.09,.09,.09,.01);
                }
                arc=e.getEyePosition();
            }
            float factor=casting.strength*(casting==Signature.ARC?1-count*.13f:1);
            impact(e,factor,true,0,false,casting);
            count++;
        }
    }
    private void stopAttack(){
        casting=null;mark=null;
        actionTicks=0;activeTime=0;entityData.set(ACTION,0);entityData.set(COLOR,0);
        if(victim!=null){
            for(var rider:getPassengers())if(rider.getUUID().equals(victim))rider.stopRiding();
            victim=null;
        }
    }
    private Vec3 towards(Vec3 point){
        Vec3 v=point.subtract(position()).multiply(1,0,1);
        return v.lengthSqr()<.0001?Vec3.directionFromRotation(0,getYRot()):v.normalize();
    }
    private void face(Vec3 v){
        float yaw=(float)Math.toDegrees(Math.atan2(-v.x,v.z));
        setYRot(yaw);setYBodyRot(yaw);setYHeadRot(yaw);
    }
    private void steer(ServerLevel w,Vec3 dest,double speed){
        var block=net.minecraft.core.BlockPos.containing(dest);
        if(!eternia.world.Loaded.column(w, block)||!w.getWorldBorder().isWithinBounds(block)||w.isOutsideBuildHeight(block))return;
        if(isNoGravity()&&navigation==airPath&&straight(w,dest,speed))return;
        // The search for a way round is slow for something this big, above all when there is none. Then follow what was found for a while.
        if(tickCount<nextSearch){
            if(navigation.isDone()&&isNoGravity())getMoveControl().setWantedPosition(dest.x,dest.y,dest.z,speed);
            return;
        }
        boolean moves=getNavigation().moveTo(dest.x,dest.y,dest.z,speed);
        var path=getNavigation().getPath();
        nextSearch=tickCount+(path!=null&&path.canReach()?10:40);
        if(!moves&&isNoGravity())getMoveControl().setWantedPosition(dest.x,dest.y,dest.z,speed);
    }
    private int nextSearch;
    /** Flies straight there when nothing is in the way, without searching for a path. */
    private boolean straight(ServerLevel w,Vec3 dest,double speed){
        Vec3 way=dest.subtract(position());
        double length=way.length();
        if(length<1||length>48)return false;
        var box=getBoundingBox().deflate(.01);
        int steps=(int)Math.ceil(length/Math.max(1,Math.min(box.getXsize(),box.getYsize())));
        Vec3 step=way.scale(1.0/steps);
        for(int i=0;i<steps;i++){
            var part=box.move(step.scale(i)).expandTowards(step);
            if(!eternia.world.Loaded.area(w, BlockPos.containing(part.minX,part.minY,part.minZ),BlockPos.containing(part.maxX,part.maxY,part.maxZ))||!w.noBlockCollision(this,part))return false;
        }
        double half=(int)(getBbWidth()+1)*.5;
        var node=new net.minecraft.world.level.pathfinder.Node((int)Math.floor(dest.x-half+.5),(int)Math.floor(dest.y),(int)Math.floor(dest.z-half+.5));
        return navigation.moveTo(new net.minecraft.world.level.pathfinder.Path(java.util.List.of(node),BlockPos.containing(dest),true),speed);
    }
    private int foodRoute;
    private static final float[] EXITS={0,.55f,-.55f,1.15f,-1.15f,2.2f,-2.2f};
    private void retreat(ServerLevel w,Vec3 threat){
        double gap=position().subtract(threat).horizontalDistance();
        pace(escape>0&&gap>=120?0:3);
        Vec3 away=gap<.1?Vec3.directionFromRotation(0,getYRot()):towards(threat).scale(-1);
        if(escape>0)away=away.yRot((float)(Math.clamp((gap-120)/16,0,1)*1.57*(getId()%2==0?1:-1)));
        double speed=Resolve.escapeSpeed(getAttributeValue(Attributes.FLYING_SPEED));
        if(escape>0)speed=Resolve.speed(gap,speed);
        double lift=Resolve.climb(getY()-threat.y);
        double[] rises=lift>.05?new double[]{lift,.2,0,1.55}:new double[]{0,.35,-.25};
        // Re-evaluate a short swept clearance every tick; never force a chunk load.
        for(float angle:EXITS){
            Vec3 dir=away.yRot(angle);
            for(double rise:rises){
                Vec3 v=dir.add(0,rise,0).normalize().scale(speed);
                Vec3 end=position().add(v.scale(3));
                var block=net.minecraft.core.BlockPos.containing(end);
                if(!eternia.world.Loaded.column(w, block)||!w.getWorldBorder().isWithinBounds(block)||w.isOutsideBuildHeight(block))continue;
                Vec3 blended=getDeltaMovement().lerp(v,.42);
                if(blended.dot(v)<=0||angle!=0)blended=v.scale(.65);
                var sweep=getBoundingBox().expandTowards(blended.scale(1.4)).deflate(.001);
                if(!eternia.world.Loaded.area(w, net.minecraft.core.BlockPos.containing(sweep.minX,sweep.minY,sweep.minZ),net.minecraft.core.BlockPos.containing(sweep.maxX,sweep.maxY,sweep.maxZ)))continue;
                if(!w.noCollision(this,sweep))continue;
                if(navigation!=airPath){navigation.stop();navigation=airPath;moveControl=airControl;groundTime=0;}
                navigation.stop();airLock=40;setNoGravity(true);
                float targetYaw=(float)Math.toDegrees(Math.atan2(-blended.x,blended.z));
                face(Vec3.directionFromRotation(0,net.minecraft.util.Mth.approachDegrees(getYRot(),targetYaw,18)));
                setDeltaMovement(blended);
                return;
            }
        }
        // A vertical exit lets a large dragon clear trees or a ravine before turning.
        var up=getBoundingBox().expandTowards(0,1.8,0);
        if(up.maxY<w.getMaxY()&&eternia.world.Loaded.area(w, BlockPos.containing(up.minX,up.minY,up.minZ),BlockPos.containing(up.maxX,up.maxY,up.maxZ))&&w.noCollision(this,up)){
            navigation.stop();navigation=airPath;moveControl=airControl;airLock=40;
            setNoGravity(true);setDeltaMovement(0,.864,0);return;
        }
        // Under a roof or in a tight cavity, use ground navigation until there is clearance.
        if(onGround()){
            if(navigation!=landPath){navigation.stop();navigation=landPath;moveControl=landControl;setNoGravity(false);}
            if(tickCount%8==0||navigation.isDone()&&tickCount%3==0)steer(w,position().add(away.scale(10)),2.0);
        }else{
            navigation.stop();setDeltaMovement(getDeltaMovement().scale(.4));
            if(w.noCollision(this,getBoundingBox().move(0,-.35,0)))setDeltaMovement(0,-.35,0);
        }
    }
    private void startEscape(LivingEntity threat){
        boolean first=escape==0;
        if(first){foodRoute=0;stopAttack();forced=0;navigation.stop();playSound(SoundEvents.ENDER_DRAGON_HURT,2,1.55F);}
        desperate=false;retreated=true;avoid=0;escape=320;
        escapeThreat=threat.getUUID();retreatOrigin=threat.position();setTarget(null);
        if(first&&level() instanceof ServerLevel server)retreat(server,retreatOrigin);
    }
    private boolean instincts(ServerLevel w,LivingEntity target){
        if(gripDelay>0)gripDelay--;
        if(tickCount-lastBlow>60)pressure=0;
        if(escape==0&&target!=null&&eligible(target)&&Resolve.withdraw(vitality(),retreated))startEscape(target);
        if(escape>0){
            if(escapeThreat!=null&&w.getEntity(escapeThreat) instanceof LivingEntity pursuer&&eligible(pursuer))retreatOrigin=pursuer.position();
            setTarget(null);
            // A second player can cut off the flight path. Prefer the current pursuer
            // until the other is appreciably nearer to prevent oscillating headings.
            if((tickCount+getId())%5==0){
                double currentGap=position().subtract(retreatOrigin).horizontalDistanceSqr();
                double best=currentGap>=14400?14400:currentGap*.81;
                for(Player player:w.players()){
                    if(!eligible(player)||Math.abs(player.getY()-getY())>128)continue;
                    double dist=position().subtract(player.position()).horizontalDistanceSqr();
                    if(dist<best&&dist<14400){
                        best=dist;escapeThreat=player.getUUID();retreatOrigin=player.position();
                    }
                }
            }
            double gap=position().subtract(retreatOrigin).horizontalDistanceSqr();
            boolean safe=Resolve.safe(gap,tickCount-lastBlow);
            if(safe&&vitality()>=.65){
                escape=0;escapeThreat=null;retreated=false;retreatOrigin=null;
                navigation.stop();cooldown=0;pace(0);airLock=0;
                return true;
            }
            if(!safe){foodRoute=0;retreat(w,retreatOrigin);}
            else {
                if((tickCount+getId())%20==0){
                    heal(getMaxHealth()*Resolve.RECOVERY);
                    if(chewing<=0&&Ecology.scavenge(w,this,retreatOrigin))foodRoute=20;
                }
                if(foodRoute>0)foodRoute--;
                else retreat(w,retreatOrigin);
            }
            return true;
        }
        if(target instanceof InfernoDragon rival&&nemesis(rival)){avoid=0;return false;}
        if(!fleeing()&&(eggThief!=null||premature!=null&&target!=null&&target.getUUID().equals(premature))){avoid=0;return false;}
        if((tickCount+getId())%20==0){
            double best=rank()*1.12;
            InfernoDragon leader=null;
            for(var d:w.getEntitiesOfClass(InfernoDragon.class,getBoundingBox().inflate(24),d->d!=this&&d.isAlive()&&!friendly(d)&&distanceToSqr(d)<576)){
                double r=d.rank();
                if(r>best&&hasLineOfSight(d)){best=r;leader=d;}
            }
            if(leader!=null){
                if(avoid==0){stopAttack();getNavigation().stop();}
                danger=leader.position();avoid=45;
            }
        }
        if(avoid>0){
            setTarget(null);retreat(w,danger);avoid--;return true;
        }
        return false;
    }
    private static final net.minecraft.resources.ResourceKey<net.minecraft.world.damagesource.DamageType> CRUSH=
        net.minecraft.resources.ResourceKey.create(net.minecraft.core.registries.Registries.DAMAGE_TYPE,
            Identifier.fromNamespaceAndPath(Dragonkind.ID,"crush"));
    LivingEntity biting;
    private void bite(LivingEntity target,float factor,double push){
        impact(target,factor,false,push,true);
    }
    void strike(LivingEntity target,float factor,boolean breath,double push){
        impact(target,factor,breath,push,false);
    }
    private void impact(LivingEntity target,float factor,boolean breath,double push,boolean crush){
        impact(target,factor,breath,push,crush,null);
    }
    private void impact(LivingEntity target,float factor,boolean breath,double push,boolean crush,Signature art){
        if(!eligible(target))return;
        DamageSource source=crush?damageSources().source(CRUSH,this):damageSources().mobAttack(this);
        {var t=eternia.power.Hit.of(source);
            if(breath)t.element(DragonArts.element(art==null?Signature.of(profile.power()):art));
            t.resistBypass(2F);
            boolean breaker=resistant&&target.getUUID().equals(quarry);
            t.barrierBypass(breaker?2F:breath?profile.barrier():0);
            if(breaker&&(action()==6||action()==7||action()==10||action()==11||action()==8))t.undodgeable();
        }
        float amount=(float)getAttributeValue(Attributes.ATTACK_DAMAGE)*factor;
        // A target that nullifies this element still takes half from a dragon (provisional).
        if(eternia.power.Resistances.nullifies(target,source))amount*=.5F;
        if(breath&&target instanceof Player wearer&&DragonWings.equipped(wearer)){
            var attack=TaoAffinity.find(profile.id());
            if(attack!=null){
                double factorTao=attack.contactDamageTo(TaoAffinity.find(DragonWings.affinity(wearer)));
                if(factorTao==0)return;
                amount*=factorTao;
            }
        }
        if(breath&&target instanceof InfernoDragon foe){
            var affinity=TaoAffinity.find(profile.id());var defence=TaoAffinity.find(foe.profile.id());
            if(affinity!=null){double elemental=affinity.contactDamageTo(defence);if(elemental==0)return;amount*=(float)elemental;}
        }
        amount*=eggThief!=null?1.5F:desperate?1.5F:enraged?1.15F:1;
        if(target instanceof Player){String set=DragonSword.suit(target);if(set!=null)amount*=set.equals(profile.id())?.75F:.88F;}
        float before=target.getHealth(),shield=target.getAbsorptionAmount();
        boolean landed;
        LivingEntity previous=biting;
        try{
            if(crush)biting=target;
            landed=Kit.hurt(target,source,amount);
        }finally{biting=previous;}
        if(target instanceof Player p&&before>0){
            var r=intel(p);
            r.impact(amount,Math.max(0,before-target.getHealth()),Math.max(0,shield-target.getAbsorptionAmount()),tickCount);
            r.health=target.getHealth();
        }
        lastHit=(breath?"breath":"contact")+" target="+target.getName().getString()+" tick="+tickCount
            +" sent="+amount+" accepted="+landed+" hpLost="+(before-target.getHealth())
            +" absorptionUsed="+(shield-target.getAbsorptionAmount());
        if(crush&&isAlive()&&(target instanceof Mob||target instanceof Player)){
            float taken=Math.min(before,Math.max(0,before-target.getHealth()));
            float gain=Feeding.bite(getMaxHealth(),taken,landed,target.isDeadOrDying());
            float old=getHealth();
            if(gain>0&&old<getMaxHealth())heal(gain);
            lastHit+=" biteHeal="+Math.max(0,getHealth()-old);
        }
        int wear=crush?Combat.crush(age,landed,(before-target.getHealth())+(shield-target.getAbsorptionAmount())):0;
        if(wear>0&&target.isAlive()&&!(target instanceof Player p&&p.isCreative())){
            for(var slot:java.util.List.of(EquipmentSlot.HEAD,EquipmentSlot.CHEST,EquipmentSlot.LEGS,EquipmentSlot.FEET)){
                var armor=target.getItemBySlot(slot);
                if(armor.isDamageableItem())armor.hurtAndBreak(wear,target,slot);
            }
        }
        if(crush)lastHit+=" crushWear="+wear;
        if(landed&&push>0&&target.isAlive()){
            Vec3 v=towards(target.position());
            Kit.knock(target,push,v.x*-1,v.z*-1);target.needsSync=true;
        }
        try{
            if(art!=null){
                float lost=Math.max(0,before-target.getHealth());
                if(landed&&(lost>0||shield>target.getAbsorptionAmount())&&target.isAlive()&&isAlive())
                    DragonArts.apply(art,this,target,mark,lost);
                return;
            }
            if(breath&&target.getUUID().equals(quarry)&&landed)hitQuarry=true;
            if(!landed||!breath)return;
            switch(profile.power()){
                case "radiance" -> {
                    target.addEffect(new MobEffectInstance(MobEffects.GLOWING,100+age*20,0),this);
                    target.addEffect(new MobEffectInstance(MobEffects.WEAKNESS,60+age*10,1),this);
                    removeEffect(MobEffects.WITHER);
                }
                case "quake" -> {
                    target.addEffect(new MobEffectInstance(MobEffects.SLOWNESS,50+10*age,2),this);
                    var v=target.getDeltaMovement();
                    target.setDeltaMovement(v.x*.55,Math.max(-1.2,Math.min(v.y,-.35-.1*age)),v.z*.55);
                    target.needsSync=true;
                }
                case "water" -> {target.clearFire();target.addEffect(new MobEffectInstance(MobEffects.SLOWNESS,80,1),this);}
                case "lightning" -> target.addEffect(new MobEffectInstance(MobEffects.SLOWNESS,35,3),this);
                case "thunder" -> {var v=towards(target.position()).scale(1.4);target.push(v.x,.3,v.z);target.needsSync=true;}
                case "acid" -> target.addEffect(new MobEffectInstance(MobEffects.WEAKNESS,100,2),this);
                case "psychic" -> target.addEffect(new MobEffectInstance(MobEffects.BLINDNESS,65,0),this);
                case "poison" -> target.addEffect(new MobEffectInstance(MobEffects.POISON,140,2),this);
                case "decay" -> {target.addEffect(new MobEffectInstance(MobEffects.WITHER,80+20*age,1),this);target.addEffect(new MobEffectInstance(eternia.power.Status.MANA_POISON,100+20*age,0),this);}
                case "frost" -> {
                    target.addEffect(new MobEffectInstance(MobEffects.SLOWNESS,60+age*10,2),this);
                    target.setTicksFrozen(Math.max(target.getTicksFrozen(),120));
                }
                case "gust" -> {
                    var wind=towards(target.position()).scale(1.2+.2*age);
                    target.push(wind.x,.42,wind.z);target.needsSync=true;
                }
                default -> target.setRemainingFireTicks(Math.max(target.getRemainingFireTicks(),80+age*20));
            }
        }finally{
            if(landed&&target instanceof Player wearer&&(before>target.getHealth()||shield>target.getAbsorptionAmount())){
                String set=DragonSword.suit(wearer);
                if(set!=null)Resonance.defend(wearer,set);
            }
        }
    }
    net.minecraft.core.particles.SimpleParticleType effect(){
        return switch(profile.power()){
            case "radiance" -> ParticleTypes.END_ROD;
            case "quake" -> ParticleTypes.CRIT;
            case "decay" -> ParticleTypes.REVERSE_PORTAL;
            case "frost" -> ParticleTypes.SNOWFLAKE;
            case "gust" -> ParticleTypes.CLOUD;
            case "water" -> ParticleTypes.SPLASH;
            case "lightning" -> ParticleTypes.ELECTRIC_SPARK;
            case "thunder" -> ParticleTypes.CLOUD;
            case "acid","poison" -> ParticleTypes.SPORE_BLOSSOM_AIR;
            case "psychic" -> ParticleTypes.WITCH;
            default -> ParticleTypes.FLAME;
        };
    }
    private Vec3 clip(ServerLevel w,Vec3 a,Vec3 b){
        return w.clip(new net.minecraft.world.level.ClipContext(a,b,net.minecraft.world.level.ClipContext.Block.COLLIDER,
            net.minecraft.world.level.ClipContext.Fluid.NONE,this)).getLocation();
    }
    private void voice(String sound,float volume){
        playSound(net.minecraft.sounds.SoundEvent.createVariableRangeEvent(Identifier.fromNamespaceAndPath(Dragonkind.ID,sound)),
            volume,1.13F-.083F*age+random.nextFloat()*.055F);
    }
    // The stream itself, its charge-up and its impact are drawn on the client: see BreathView.
    private void stream(ServerLevel w,int t,boolean sweep){
        int start=sweep?20:24;
        Vec3 eye=getEyePosition();
        Vec3 dir=aim.subtract(eye).normalize();
        if(sweep)dir=dir.yRot(.60F-1.2F*Math.clamp((t-start)/22F,0F,1F));
        face(dir);
        if(t>=start&&t<=start+22&&(t-start)%2!=0)return;
        var breath=t>=start&&t<=start+22?new ElementalBreath(w,this,profile.power(),eye):null;
        Vec3 end=breath==null?clip(w,eye,eye.add(dir.scale(profile.range()))):breath.pulse(dir,profile.range(),(t-start)/2);
        if(t==start-16)voice("inhale",1.6F);
        if(t==start+23)voice("release",1.2F);
        if(t<start)return;
        if(t>start+22){entityData.set(COLOR,0);return;}
        if(t==start){
            voice(switch(profile.power()){case "radiance" -> "frost";case "quake" -> "gust";case "frost","gust","decay" -> profile.power();default -> "fire";},2.6F);
            playSound(switch(profile.power()){
                case "radiance" -> SoundEvents.AMETHYST_BLOCK_CHIME;
                case "quake" -> SoundEvents.DRAGON_FIREBALL_EXPLODE;
                case "frost" -> SoundEvents.GLASS_BREAK;
                case "gust" -> SoundEvents.ENDER_DRAGON_FLAP;
                case "lightning","thunder" -> SoundEvents.LIGHTNING_BOLT_THUNDER;
                case "water" -> SoundEvents.GENERIC_SPLASH;
                case "acid","poison","psychic" -> SoundEvents.WITHER_SHOOT;
                case "decay" -> SoundEvents.WITHER_SHOOT;
                default -> SoundEvents.FIRECHARGE_USE;
            },.62F,.75F);
        }

        entityData.set(BEAM,end.subtract(eye).toVector3f());
        entityData.set(COLOR,eternia.vfx.BreathStyle.of(profile.power()).mid);
        if(breath!=null&&(t-start)%6==0)breath.deposit(end,dir);
        if(!sweep&&(t-start)%10!=0)return;
        double length=end.distanceTo(eye);
        for(var e:w.getEntitiesOfClass(LivingEntity.class,new net.minecraft.world.phys.AABB(eye,end).inflate(Combat.radius(length,getScale())+1),this::eligible)){
            Vec3 pos=e.getEyePosition();
            double along=pos.subtract(eye).dot(dir);
            double radius=Combat.radius(along,getScale())+e.getBbWidth()*.5;
            if(along>0&&along<=length+.1&&pos.distanceToSqr(eye.add(dir.scale(along)))<=radius*radius&&breath.reaches(pos)){
                if(sweep&&!swept.add(e.getUUID()))continue;
                strike(e,Combat.breath(profile.multiplier(),sweep,along,profile.range()),true,0);
            }
        }
    }
    /** One tick of a breath on a dragon without AI, for the launch test and its pictures. t counts from 1. */
    void rehearse(ServerLevel w,int t,Vec3 at,boolean sweep){
        if(t==1){aim=at;swept.clear();entityData.set(ACTION,sweep?9:2);}
        stream(w,t,sweep);
        if(t>=LENGTH[sweep?9:2])stopAttack();
    }
    private final java.util.Set<java.util.UUID> swept=new java.util.HashSet<>();
    private void slam(ServerLevel w,int kind){
        double radius=(kind==5?3:5)*getScale()+2;
        playSound(kind==4?SoundEvents.ENDER_DRAGON_FLAP:SoundEvents.GENERIC_EXPLODE.value(),2,.72F);
        if(profile.particles()>0)w.sendParticles(ParticleTypes.POOF,getX(),getY()+.4,getZ(),profile.particles()*5,radius*.42,.22,radius*.42,.09);
        for(var e:w.getEntitiesOfClass(LivingEntity.class,getBoundingBox().inflate(radius),this::eligible)){
            if(distanceToSqr(e)>radius*radius||!hasLineOfSight(e))continue;
            double dot=heading.dot(towards(e.position()));
            if(kind==4&&dot>.47||kind==5&&dot<.15)continue;
            strike(e,kind==4?1.25F:kind==5?.85F:1.4F,false,kind==4?2.6:kind==5?1.15:2);
        }
    }
    @Override protected Vec3 getPassengerAttachmentPoint(Entity rider,EntityDimensions size,float scale){
        if(action()!=10&&action()!=11)return super.getPassengerAttachmentPoint(rider,size,scale);
        boolean jaws=action()==11;
        Vec3 forward=Vec3.directionFromRotation(0,yBodyRot);
        return forward.scale((jaws?body().headForward-.4:.9)*getScale()).add(0,Math.max(.1,(jaws?body().headUp-.25:.9)*getScale()-rider.getBbHeight()*.6),0);
    }
    private String gripReport="none";
    private int soaring,landingCooldown,shockAt=-100;
    double shock(Entity viewer){return Combat.shake(entityData.get(TIER),distanceTo(viewer),tickCount-shockAt);}
    @Override public void handleEntityEvent(byte event){
        if(event==110){shockAt=tickCount;return;}
        super.handleEntityEvent(event);
    }
    private void landing(ServerLevel w){
        if(landingCooldown>0)landingCooldown--;
        if(!onGround()){
            if(isNoGravity())soaring=Math.min(60,soaring+1);
            return;
        }
        if(soaring>=20&&age>=2&&landingCooldown==0&&!isInWater()){
            landingCooldown=45;
            w.broadcastEntityEvent(this,(byte)110);
            playSound(SoundEvents.GENERIC_EXPLODE.value(),1.6F,.65F);
            if(profile.particles()>0)w.sendParticles(ParticleTypes.POOF,getX(),getY()+.15,getZ(),18,2*getScale(),.15,2*getScale(),.06);
        }
        soaring=0;
    }
    private boolean canLift(LivingEntity target){
        return gripDelay==0&&!target.isPassenger()&&!target.isVehicle()&&!(target instanceof InfernoDragon)
            &&target.getBbWidth()<=1.8*getScale()&&getPassengers().isEmpty();
    }
    private void grab(LivingEntity t,boolean jaws){
        if(!jaws&&!level().noCollision(this,getBoundingBox().move(0,1.5,0)))jaws=true;
        gripReport="attempt@"+tickCount;
        gripDelay=180;
        if(t.isPassenger()||t.isVehicle()||t instanceof InfernoDragon||t.getBbWidth()>1.8*getScale()||!getPassengers().isEmpty()
                ||!t.startRiding(this,true,true)){
            gripDelay=50;gripReport="mount denied, bite fallback@"+tickCount;
            bite(t,.8F,1.2);lastHit="grab rejected: passenger/size/mount restriction; "+lastHit;return;
        }
        voice("grasp",1.35F);victim=t.getUUID();liftStart=getY();activeTime=0;pressure=0;
        int id=jaws?11:10;entityData.set(ACTION,id);actionTicks=LENGTH[id];
        gripReport=(jaws?"jaw":"claw")+" attached@"+tickCount;
        strike(t,jaws?.72F:.60F,false,0);
        if(!t.isAlive()){stopAttack();return;}
        if(!jaws){launch();airLock=100;}
        tactic=jaws?"maul":"carry";
    }
    private void hold(ServerLevel w){
        var passenger=getFirstPassenger();
        boolean jaws=action()==11;
        if(!(passenger instanceof LivingEntity t)||!eligible(t)||!t.getUUID().equals(victim)||t.isInWall()){
            gripReport="dismounted or obstructed@"+tickCount;stopAttack();cooldown=20;return;
        }
        if(!jaws){
            getNavigation().stop();
            double rise=Math.min(.58,Math.max(0,liftStart+15-getY()));
            if(rise>.01&&w.noCollision(this,getBoundingBox().move(0,rise,0))&&w.noCollision(t,t.getBoundingBox().move(0,rise,0)))
                setDeltaMovement(0,rise,0);
            else actionTicks=1;
        }
        if(--actionTicks<=0){
            stopAttack();
            gripReport=(jaws?"maul":"drop")+" released@"+tickCount;
            if(jaws)bite(t,1.05F,2.2);
            else {t.fallDistance=0;t.setDeltaMovement(0,-.35,0);t.needsSync=true;setDeltaMovement(Vec3.ZERO);}
            cooldown=desperate?6:14;
            if(!jaws&&t instanceof Player&&getTarget()==t&&hasLineOfSight(t)){
                // Reacquire the falling player rather than firing at the old carry position.
                lastPoint=null;velocity=Vec3.ZERO;dropWindow=45;cooldown=8;
            }
        }
    }
    private void begin(int move,LivingEntity t){
        forced=0;activeTime=0;lastMove=move;actionTicks=LENGTH[move];entityData.set(ACTION,move);
        swept.clear();getNavigation().stop();
        aim=t.getEyePosition();
        hitQuarry=false;
        if(t instanceof Player&&(move==2||move==8||move==9)){
            aim=intercept(t,distanceTo(t)).add(0,t.getEyeHeight(),0);
        }else if(move==9||desperate){
            Vec3 lead=t.getDeltaMovement().scale(4);
            aim=aim.add(lead.lengthSqr()>16?lead.normalize().scale(4):lead);
        }
        heading=towards(aim);if(move==4)heading=heading.scale(-1);
        face(heading);
        playSound(SoundEvents.ENDER_DRAGON_GROWL,2F,move==3?.5F:.94F-age*.07F);
        cooldown=Hunting.recovery(Math.round(profile.cooldown()*body().wait),move,desperate,enraged,condition(t)<.35);
        if(desperate)cooldown=Math.min(3,cooldown);
    }
    private void execute(ServerLevel w,LivingEntity t,double reach){
        int id=action(),time=++activeTime;
        if((id==6||id==7)&&time<=8&&hasLineOfSight(t)){
            Vec3 chase=towards(t.position());
            if(chase.dot(heading)>.25)heading=heading.lerp(chase,.38).normalize();
            if(distanceTo(t)>reach*.68&&distanceTo(t)<reach+3){
                Vec3 lunge=heading.scale(.32);
                if(w.noCollision(this,getBoundingBox().move(lunge)))setDeltaMovement(lunge.x,getDeltaMovement().y,lunge.z);
            }
        }
        getNavigation().stop();face(heading);
        if(id==3&&casting!=null)cast(w,time);
        else if(id==2||id==9){
            // Only adjust during the visible windup. Cover and late dodges still work.
            if(t instanceof Player&&time<=(id==2?18:13)&&hasLineOfSight(t)){
                Vec3 correction=intercept(t,distanceTo(t)).add(0,t.getEyeHeight(),0).subtract(aim);
                aim=aim.add(correction.lengthSqr()>.64?correction.normalize().scale(.8):correction.scale(.6));
            }
            stream(w,time,id==9);
            if(actionTicks==1)misses=hitQuarry?0:Math.min(3,misses+1);
        }
        else if(id==8){
            if(time>=7&&time<18)setDeltaMovement(aim.subtract(getEyePosition()).scale(.27).normalize().scale(Math.min(1.5,aim.distanceTo(getEyePosition())*.32)));
            if(time==18){
                setDeltaMovement(Vec3.ZERO);
                if(t instanceof Player&&canLift(t)&&distanceTo(t)<=reach*.85&&hasLineOfSight(t)
                        &&w.noCollision(this,getBoundingBox().move(0,2,0))){
                    grab(t,false);
                    if(victim!=null){tactic="dive catch";return;}
                }else slam(w,id);
            }
        }else if(id==3&&time==18){
            if(profile.particles()>0)w.sendParticles(effect(),getX(),getEyeY(),getZ(),profile.particles()*6,2,1,2,.13);
            if(distanceTo(t)<reach+2&&hasLineOfSight(t))Kit.knock(t,1.4,getX()-t.getX(),getZ()-t.getZ());
        }else if(id==4&&time==15||id==5&&time==10)slam(w,id);
        else if((id==1&&time==10||id==6&&time==12||id==7&&time==11)&&distanceTo(t)<=reach&&hasLineOfSight(t)&&heading.dot(towards(t.position()))>0){
            if(id==1)bite(t,.8F,.95);
            else{grab(t,id==7);if(victim!=null)return;}
        }
        else if((id==6&&time==12)||(id==7&&time==11)){
            gripReport="miss range/angle/cover@"+tickCount;gripDelay=32;
        }
        if(actionTicks>0&&--actionTicks<=0)stopAttack();
    }
    // Per-dragon, deliberately transient. No target survives a world reload.
    private java.util.UUID quarry;
    private Vec3 trail,velocity=Vec3.ZERO,lastPoint;
    private int seenAt,misses,lockedUntil,allies,nextRoute,dropWindow;
    private boolean hitQuarry;
    private String tactic="patrol";

    private double condition(LivingEntity prey){
        return prey.getHealth()/Math.max(1F,prey.getMaxHealth());
    }
    private void forget(){
        evaluatedHunt=false;
        stalkingUntil=0;
        analysis="none";resistant=priority=false;screenSide=0;quarry=null;trail=null;lastPoint=null;velocity=Vec3.ZERO;
        misses=allies=lockedUntil=nextRoute=dropWindow=0;tactic="patrol";
    }
    private void watch(LivingEntity t){
        if(!t.getUUID().equals(quarry)){
            forget();quarry=t.getUUID();lockedUntil=tickCount+55;
        }
        if(lastPoint!=null&&tickCount-seenAt==1){
            Vec3 sample=t.position().subtract(lastPoint);
            velocity=sample.lengthSqr()>4?Vec3.ZERO:velocity.lerp(sample,.48);
        }else if(tickCount!=seenAt)velocity=Vec3.ZERO;
        lastPoint=t.position();seenAt=tickCount;
        trail=lastPoint.add(velocity.scale(4));
    }
    private final java.util.Map<java.util.UUID,Encounter> opponents=new java.util.LinkedHashMap<>();
    private String analysis="none";
    private boolean resistant,priority;
    private int screenSide;
    private Encounter intel(Player player){
        var key=player.getUUID();
        var record=opponents.get(key);
        if(record==null){
            if(opponents.size()>=32)opponents.remove(opponents.keySet().iterator().next());
            record=new Encounter(tickCount);opponents.put(key,record);
        }
        record.advance(tickCount);
        return record;
    }
    private void analyze(java.util.List<Player> visible){
        int restored=0;
        for(Player p:visible){
            var r=intel(p);
            if(r.sample(p.getHealth(),Math.max(1,p.getMaxHealth()),tickCount))restored++;
        }
        for(Player p:visible){
            var r=intel(p);
            Aid.observe(p,visible,r);
            if(tickCount-r.readAt<10)continue;
            boolean consecutive=tickCount-r.readAt<=25;
            if(!consecutive)r.cooldowns.clear();
            r.readAt=tickCount;
            r.guard=Math.min(14,p.getArmorValue()*.25);
            r.medic=false;r.buffer=false;
            boolean healerCast=false,shieldCast=false;
            if(eternia.power.Resistances.nullifies(p,damageSources().mobAttack(this)))r.guard=Math.max(24,r.guard);
            // Reading healer/shield abilities waits for the shared ability engine (crosswalk #12, step 3).
            // Cooldown plus another player's recovery is evidence, not proof of ownership.
            if(Combat.inferHeal(healerCast,restored,r.recoveredAt==tickCount)){
                for(Player other:visible)if(other!=p&&intel(other).recoveredAt==tickCount&&p.distanceToSqr(other)<=24*24){
                    r.inferred=Math.max(r.inferred,16);break;
                }
            }
            if(shieldCast&&visible.size()>1)r.support=Math.max(r.support,39);
        }
    }
    private boolean provoked(LivingEntity enemy){
        if(enemy.getUUID().equals(premature)||enemy.getUUID().equals(eggThief))return true;
        return enemy==getLastHurtByMob()&&tickCount-getLastHurtByMobTimestamp()<160;
    }
    private boolean nemesis(InfernoDragon o){
        return o!=this&&opposed(profile.id(),o.profile.id())&&eligible(o)&&canAttack(o);
    }
    private void acquire(ServerLevel world){
        if(escape>0||retreated&&vitality()<.65||isNoAi()||tickCount>2&&(tickCount+getId())%5!=0)return;
        var current=getTarget();
        if(eggThief!=null)return;
        if(premature!=null&&world.getEntity(premature) instanceof LivingEntity attacker&&eligible(attacker)&&distanceToSqr(attacker)<128*128){setTarget(attacker);return;}
        if(profile.power().equals("radiance")){if(current!=null&&!provoked(current))setTarget(null);return;}
        if(current instanceof InfernoDragon foe&&nemesis(foe)&&distanceToSqr(foe)<64*64&&hasLineOfSight(foe))return;
        if(victim==null){
            InfernoDragon rival=null;
            double nearest=64*64;
            for(var other:world.getEntitiesOfClass(InfernoDragon.class,getBoundingBox().inflate(64),this::nemesis)){
                double distance=distanceToSqr(other);
                if(distance<nearest&&hasLineOfSight(other)){nearest=distance;rival=other;}
            }
            if(rival!=null){avoid=0;forget();setTarget(rival);tactic="elemental rival";return;}
        }
        if(avoid>0||(tickCount+getId())%10!=0)return;
        if(current!=null&&eligible(current)&&!(current instanceof Player)&&tickCount-lastBlow<20)return;
        double reach=64;
        var candidates=new java.util.ArrayList<>(world.getEntitiesOfClass(Player.class,getBoundingBox().inflate(reach),
            p->eligible(p)&&canAttack(p)&&distanceToSqr(p)<=reach*reach&&(p==current||intruder(p)||provoked(p))));
        candidates.sort(java.util.Comparator.comparingDouble(p->distanceToSqr(p)));
        var visible=new java.util.ArrayList<Player>();
        for(int i=0;i<Math.min(12,candidates.size());i++){
            Player p=candidates.get(i);
            if(hasLineOfSight(p))visible.add(p);
        }
        if(current instanceof Player p&&!visible.contains(p)&&eligible(p)&&hasLineOfSight(p))visible.add(p);
        if(visible.isEmpty())return;
        analyze(visible);
        if(actionTicks>0||victim!=null)return;
        Player winner=null;double best=-Double.MAX_VALUE,held=-Double.MAX_VALUE;int support=0;
        for(Player p:visible){
            int nearby=0;
            for(Player other:visible)if(other!=p&&p.distanceToSqr(other)<64)nearby++;
            double value=Hunting.score(distanceTo(p),condition(p),nearby,p.isSprinting(),
                p==getLastHurtByMob()&&tickCount-lastBlow<100,p==current)
                +rivals.bonus(p.getUUID(),world.getGameTime())+intel(p).adjustment(condition(p),visible.size()>1);
            if(p==current)held=value;
            if(value>best){best=value;winner=p;support=nearby;}
        }
        if(current instanceof Player p&&visible.contains(p)&&Combat.keep(lockedUntil-tickCount,best-held)){
            allies=0;
            for(var other:visible)if(other!=p&&p.distanceToSqr(other)<64)allies++;
            winner=p;support=allies;best=held;
        }
        if(winner!=null){
            if(winner!=current){
                setTarget(winner);
                if(getTarget()!=winner)return;
                getNavigation().stop();watch(winner);
                cooldown=Math.min(cooldown,12);
            }
            allies=support;
            var r=intel(winner);
            resistant=r.blocked+r.guard>=32||r.repaired>=20;
            priority=r.healing>=24||r.support>=20||r.damage>28||r.medic;
            screenSide=0;
            if(priority&&distanceTo(winner)>7){
                Vec3 line=towards(winner.position());
                for(Player blocker:visible){
                    if(blocker==winner)continue;
                    Vec3 v=blocker.position().subtract(position());
                    double along=v.dot(line);
                    if(along>0&&along<distanceTo(winner)-1&&v.subtract(line.scale(along)).horizontalDistanceSqr()<9){
                        screenSide=line.cross(v).y>0?1:-1;
                        break;
                    }
                }
            }
            analysis=r.role()+" guard="+Math.round(r.guard)+" screen="+(screenSide!=0)+" score="+Math.round(best)+" pressure="+Math.round(r.damage)
                +" healing="+Math.round(r.healing)+" inferred="+Math.round(r.inferred)+" support="+Math.round(r.support)
                +" stopped="+Math.round(r.blocked)+" sustain="+Math.round(r.repaired);
        }
    }
    private void search(ServerLevel w){
        int lost=tickCount-seenAt;
        if(trail==null||lost>Hunting.MEMORY||!eternia.world.Loaded.column(w, net.minecraft.core.BlockPos.containing(trail))){
            getNavigation().stop();setTarget(null);forget();return;
        }
        // On losing prey, stop briefly and listen before sweeping likely exits.
        if(lost>=30&&lost<44){
            if(!tactic.equals("listen")){getNavigation().stop();voice("inhale",.36F);}
            tactic="listen";pace(1);return;
        }
        tactic=lost<30?"last sighting":"search";pace(2);
        if(tickCount<nextRoute)return;
        nextRoute=tickCount+10;
        Vec3 dest=trail;
        if(lost>=30){
            double turn=(getId()%2==0?1:-1)*((lost-44)/20+1)*1.22;
            dest=trail.add(new Vec3(0,0,5+lost*.045).yRot((float)turn));
            if(!isNoGravity()&&horizontalCollision&&w.noCollision(this,getBoundingBox().move(0,2,0)))launch();
        }
        steer(w,dest.add(0,isNoGravity()?3:0,0),1.48);
    }
    private Vec3 intercept(LivingEntity t,double distance){
        Vec3 lead=velocity.scale(Hunting.lead(distance,!t.onGround()));
        if(lead.lengthSqr()>36)lead=lead.normalize().scale(6);
        return t.position().add(lead);
    }
    private boolean evaluatedHunt;
    private int stalkingUntil, nextStalk;
    private boolean ambush(ServerLevel w,ServerPlayer p,double dist,double reach){
        if(stalkingUntil==0&&evaluatedHunt)return false;
        evaluatedHunt=true;
        if(age<2||desperate||enraged||provoked(p)||hurtTime>0||vitality()<.5){
            stalkingUntil=0;return false;
        }
        long now=w.getGameTime();
        var data=p.getPersistentData();
        if(stalkingUntil==0){
            if(tickCount<nextStalk||dist<reach+5||dist>52||data.getLongOr("DKHuntUntil",0L)>now)return false;
            nextStalk=tickCount+1200;
            if(rivals.get(p.getUUID(),now)==null&&random.nextInt(100)>=(w.isDarkOutside()?80:40))return false;
            stalkingUntil=tickCount+80+random.nextInt(61);
            data.putLong("DKHuntUntil",now+1200);
            nextRoute=0;
        }
        boolean spotted=p.getLookAngle().dot(getEyePosition().subtract(p.getEyePosition()).normalize())>.94;
        if(spotted||tickCount>=stalkingUntil||dist<reach+3||horizontalCollision){
            stalkingUntil=0;nextRoute=0;cooldown=0;
            if(dist<=52&&data.getLongOr("DKDreadUntil",0L)<=now){
                data.putLong("DKDreadUntil",now+1800);
                p.addEffect(new MobEffectInstance(MobEffects.DARKNESS,42,0,false,false),this);
                p.addEffect(new MobEffectInstance(MobEffects.SLOWNESS,28,0,false,false),this);
                playSound(SoundEvents.ENDER_DRAGON_GROWL,2,.55F);
                var rival=rivals.get(p.getUUID(),now);
                String warning=rival!=null&&rival.victories()>0?"I remember how still you went.":
                    rival!=null&&rival.wounds()>0?"I still carry the mark you left.":null;
                (warning!=null||age>=3?Voice.DANGER.say("",net.minecraft.network.chat.Component.literal("\""+(warning!=null?warning:spotted?"You finally looked up.":"I know the sound of your steps.")+"\"").withStyle(net.minecraft.ChatFormatting.ITALIC)).from(getName().getString()):Voice.WORLD.say("The birds have gone quiet","")).to(p);
            }
            return false;
        }
        tactic="stalk";pace(1);
        if(tickCount>=nextRoute){
            nextRoute=tickCount+12;
            Vec3 flank=towards(p.position()).yRot((getId()&1)==0?1.05F:-1.05F);
            steer(w,p.position().add(flank.scale(-Math.min(dist*.6,12))).add(0,isNoGravity()?5:0,0),.85);
        }
        return true;
    }
    private void fight(ServerLevel w,LivingEntity target){
        double dist=distanceTo(target),reach=3+2.5*getScale();
        if(quarry!=null&&!target.getUUID().equals(quarry))forget();
        boolean sight=hasLineOfSight(target);
        if(sight){
            if(target instanceof Player&&target.getUUID().equals(quarry)&&tickCount-seenAt>30){
                cooldown=Math.min(5,cooldown);nextRoute=0;
            }
            watch(target);getLookControl().setLookAt(target,55,45);
        }else if(actionTicks==0){
            if(cooldown>0)cooldown--;
            if(cooldown==0&&trail!=null&&tickCount-seenAt<=45&&tickCount-seenAt>=5
                &&target.getUUID().equals(quarry)&&trail.distanceToSqr(getEyePosition())<profile.range()*profile.range()){
                begin(2,target);aim=trail.add(0,target.getEyeHeight(),0);heading=towards(aim);face(heading);return;
            }
            search(w);return;
        }
        if(actionTicks>0){execute(w,target,reach);return;}
        if(target instanceof ServerPlayer prey && ambush(w,prey,dist,reach))return;
        if(!desperate&&!enraged&&vitality()<.45){enraged=true;begin(3,target);return;}
        if(cooldown>0)cooldown--;
        boolean tower=Combat.elevated(target.getY()-getY(),target.position().subtract(position()).horizontalDistance(),reach);
        boolean close=dist<=reach&&!tower,visible=sight;
        if(tower&&target.getY()>getY()&&!isNoGravity()&&w.noCollision(this,getBoundingBox().move(0,2,0)))launch();
        boolean seize=canLift(target);
        boolean weak=condition(target)<.35;
        boolean running=velocity.dot(towards(target.position()))>.09;
        boolean grouped=allies>0&&target instanceof Player;
        boolean rush=!close&&(resistant||weak||running||misses>=2||seize&&dist<16&&(lastMove==2||lastMove==9));
        boolean flank=!close&&((!rush&&dist<profile.range()*.86&&cooldown>5)||screenSide!=0&&cooldown>0);
        tactic=close?"pin":rush?"intercept":flank?"flank":"pursue";
        pace(desperate||rush?2:flank||dist<16&&cooldown>0?1:0);
        if(tickCount>=nextRoute&&(cooldown>0||dist>profile.range())){
            nextRoute=tickCount+6;
            Vec3 dest=intercept(target,dist);
            boolean sky=(profile.power().equals("gust")||profile.power().equals("radiance"))&&dist>reach+3&&!close;
            if(sky&&!isNoGravity()&&w.noCollision(this,getBoundingBox().move(0,2,0)))launch();
            if(profile.power().equals("decay")&&weak&&!close){
                // Stay on a wounded target even when it breaks from a group.
                lockedUntil=Math.max(lockedUntil,tickCount+40);
                tactic="finish";
            }
            if(flank){
                float turn=screenSide!=0?screenSide*1.12F:(step%2==0?1:-1)*(profile.power().equals("gust")?1.28F:.91F);
                if(screenSide!=0)tactic="bypass screen";
                dest=dest.add(towards(target.position()).scale(-Math.min(dist,12)).yRot(turn));
            }
            if((horizontalCollision||misses>=2||grouped&&pressure>=2)&&!isNoGravity()&&!close
                    &&w.noCollision(this,getBoundingBox().move(0,2,0)))launch();
            if(profile.power().equals("radiance")&&isNoGravity()&&!close&&!rush&&dist<profile.range()){
                dest=dest.add(towards(target.position()).multiply(1,0,1).normalize().scale(-Math.min(dist,14))).add(0,7,0);
                tactic="high watch";
            }
            if(profile.power().equals("frost")&&running&&!close){
                // Cut across the exit line before attempting a hold.
                Vec3 ahead=velocity.multiply(1,0,1).normalize();
                dest=dest.add(ahead.scale(2.5));tactic="cut off";
            }
            if(tower&&isNoGravity()){
                // Approach from an offset instead of hovering directly under a one-block pillar.
                dest=target.position().add(towards(target.position()).yRot(1.35F).scale(5));tactic="break elevation";
            }else if(!close&&horizontalCollision&&isNoGravity()){
                Vec3 side=towards(dest).yRot(step%2==0?1.35F:-1.35F);
                dest=position().add(side.scale(6)).add(0,3,0);tactic="break obstacle";
            }
            if(!close&&resistant&&seize&&screenSide==0&&!tower&&!horizontalCollision){
                tactic="extract";dest=intercept(target,dist);
            }
            if(!close)steer(w,dest.add(0,isNoGravity()?(sky?6:flank?5:1.4):0,0),desperate?2.18:rush?1.76:flank?1.53:1.4);
            else if(cooldown>5&&dist>reach*.74)steer(w,dest,1.24);
        }
        if(cooldown!=0||dist>profile.range()||!visible)return;
        if(forced==12||forced==0&&tickCount>=nextArt){
            var skill=Signature.of(profile.power());
            if(forced==12||skill.ready(dist,grouped,weak,!target.onGround(),vitality()<.75)){
                begin(3,target);
                casting=skill;mark=target.position();tactic=skill.name();
                nextArt=tickCount+skill.interval(age,desperate);
                return;
            }
        }
        int move=forced;
        if(forced!=0&&(forced==6||forced==7)&&dist>reach+1.4){
            if(tickCount>=nextRoute){nextRoute=tickCount+6;steer(w,intercept(target,dist),1.6);}
            return;
        }
        if(move==0){
            double dot=Vec3.directionFromRotation(0,yBodyRot).dot(towards(target.position()));
            if(tower||profile.power().equals("quake")&&!close&&!target.onGround()&&target.getY()>getY()+1)move=2;
            else if(profile.power().equals("radiance")&&!close&&!target.hasEffect(MobEffects.GLOWING))move=grouped?9:2;
            else if(priority&&seize&&close&&dot>=-.15&&!resistant&&grouped)move=6;
            else if(resistant&&seize&&close&&dot>=-.15)move=6;
            else if(dropWindow>0&&!close)move=2;
            else if(!close&&seize&&dist<=reach+1.5&&lastMove!=6&&lastMove!=7)move=6;
            else move=Hunting.attack(close,dot<-.15,seize,isNoGravity(),grouped,
                isNoGravity()&&getY()>target.getY()+3&&dist<18,running,weak,
                velocity.horizontalDistanceSqr()>.045,lastMove,pressure,step,misses,profile.power());
        }
        if(forced==0&&desperate&&!close)move=grouped||misses>0||step%3==2?9:2;
        if(forced==0&&!priority&&profile.power().equals("fire")&&!close&&move==8&&!weak&&misses==0)
            move=grouped?9:2;
        dropWindow=0;tactic=MOVES.get(move);
        step++;pressure=0;begin(move,target);
    }
    private final PathNavigation airPath,landPath;
    private final net.minecraft.world.entity.ai.control.MoveControl airControl,landControl;
    private int airLock,groundTime;
    private double visualSpeed;
    private String motion="hover";
    void launch(){
        navigation.stop();navigation=airPath;moveControl=airControl;
        setNoGravity(true);airLock=120;groundTime=0;
        setDeltaMovement(getDeltaMovement().add(0,.50,0));
        getNavigation().moveTo(getX(),getY()+6,getZ(),1.05);
    }
    private static final String[] HABITS={"scent","yawn","listen","shake","watch","doze","gnash"};
    private int habitTicks,restTicks;
    private String habit;
    final float[] support=new float[5],previousSupport=new float[5];
    private final float[] floors=new float[4];
    // Paw centres in bind space. Never request a chunk for a footing check.
    private int sampleFeet(double base){
        double width=switch(DragonAnatomy.rig(art())){case "glacial"->11.5;case "withered"->6.5;case "tempest","light"->8;default->10.5;};
        Vec3 forward=Vec3.directionFromRotation(0,yBodyRot);
        double unit=getScale()/16.0;
        int count=0;
        for(int i=0;i<4;i++){
            double maturity=Math.min(1,.32+.34*age);
            if(level().isClientSide())maturity=Math.min(1,.32+.34*entityData.get(TIER));
            double stance=1+maturity*(i<2?(femaleForm()?-.19:.27):(femaleForm()?-.12:.045));
            double x=(i%2==0?1:-1)*width*stance*unit,z=(i<2?10:-10)*unit;
            Vec3 top=new Vec3(getX()+forward.x*z+forward.z*x,base+1.24,getZ()+forward.z*z-forward.x*x);
            floors[i]=Float.NaN;
            if(!eternia.world.Loaded.column(level(), net.minecraft.core.BlockPos.containing(top)))continue;
            var hit=level().clip(new net.minecraft.world.level.ClipContext(top,top.add(0,-2.5,0),
                net.minecraft.world.level.ClipContext.Block.COLLIDER,net.minecraft.world.level.ClipContext.Fluid.NONE,this));
            if(hit.getType()==net.minecraft.world.phys.HitResult.Type.MISS||hit.isInside())continue;
            floors[i]=(float)((hit.getLocation().y-base)/unit);
            count++;
        }
        return count;
    }
    private final float[] desiredSupport=new float[5];
    private void groundPose(){
        System.arraycopy(support,0,previousSupport,0,5);
        boolean planted=onGround()&&!isNoGravity()&&isAlive()&&SPECIES.contains(art());
        if(!planted||(tickCount+getId())%(visualSpeed<.012?6:2)==0){
            int n=planted?sampleFeet(getY()):0;
            float mean=0;
            if(n>0)for(float h:floors)if(Float.isFinite(h))mean+=h/n;
            mean=Math.clamp(mean,-5f,5f);
            desiredSupport[4]=mean;
            for(int i=0;i<4;i++){
                float target=n==0?0:Float.isFinite(floors[i])?Math.clamp(floors[i]-mean,-4f,8f):-3;
                desiredSupport[i]=target;
            }
        }
        for(int i=0;i<5;i++){
            support[i]+=.24f*(desiredSupport[i]-support[i]);
        }
    }
    // A berth is local to this visit. Revalidate on load, displacement and growth.
    private BlockPos berth;
    private int wakeAt,awakeUntil,landSince,still,attempt;
    double dream,priorDream;
    private void leaveBed(int pause){
        berth=null;still=0;wakeAt=0;awakeUntil=tickCount+pause;
        if(mood()==6)entityData.set(MOOD,0);
        if(life.task.equals("sleep")||life.task.equals("land"))life.task="settle";
    }
    private boolean room(ServerLevel w,BlockPos p){
        var box=getBoundingBox().move(Vec3.atBottomCenterOf(p).subtract(position())).deflate(.015);
        return eternia.world.Loaded.area(w, BlockPos.containing(box.minX,p.getY()-1,box.minZ),BlockPos.containing(box.maxX,box.maxY,box.maxZ))
            &&w.getBlockState(p.below()).isFaceSturdy(w,p.below(),net.minecraft.core.Direction.UP)
            &&w.getFluidState(p).isEmpty()&&w.noCollision(this,box)
            &&w.getEntitiesOfClass(InfernoDragon.class,box,o->o!=this&&o.isAlive()).isEmpty();
    }
    private boolean nearBed(){
        return life.den!=null&&!DeepDen.digging(life)&&life.den.closerToCenterThan(position(),15)
            &&getY()<life.den.getY()+14&&getY()>=life.den.getY()-1;
    }
    private boolean roost(ServerLevel w){
        if(!nearBed()||tickCount<awakeUntil||hurtTime>0||tickCount-lastBlow<60||action()!=0||
            life.cargo!=null||life.recoveredEgg!=null||chewing>0||isInWater()||isInLava()||isPassenger()){
            if(berth!=null)leaveBed(40);
            return false;
        }
        if(berth!=null&&(tickCount%20==0&&!room(w,berth)||wakeAt==0&&tickCount-landSince>100)){
            berth=null;still=0;wakeAt=0;attempt++;
        }
        if(berth==null){
            int side=life.female?1:-1;
            for(int i=0;i<6&&berth==null;i++){
                int k=(attempt+i)%6;
                int z=side*switch(k){case 0,3->4;case 1->0;case 2,4->-4;default->2;};
                int x=k>=3?-5:0;
                var site=DeepDen.slope(life)?DeepDen.local(life,Burrow.RUN+x,-Burrow.DEPTH,z):life.den.offset(x,0,z);
                for(int h=0;h<=2;h++)if(room(w,site.above(h))){berth=site.above(h);break;}
            }
            if(berth==null){awakeUntil=tickCount+40;return false;}
            landSince=tickCount;life.ore=null;pace(0);forget();
        }
        Vec3 delta=Vec3.atBottomCenterOf(berth).subtract(position());
        double gap=Math.sqrt(delta.horizontalDistanceSqr());
        navigation.stop();groundTime=0;airLock=0;
        if(gap>.68||Math.abs(delta.y)>.32||!onGround()){
            wakeAt=0;still=0;life.task="land";
            if(gap>.68||delta.y>.32){
                navigation=airPath;moveControl=airControl;setNoGravity(true);
                double rise=delta.y+Math.max(0,Math.min(2.8,(gap-.7)*.7));
                double h=Roost.speed(gap)/Math.max(.01,gap);
                setDeltaMovement(delta.x*h,Math.clamp(rise*.24,-.32,.24),delta.z*h);
            }else{
                navigation=landPath;moveControl=landControl;setNoGravity(false);
                setDeltaMovement(0,Math.max(-.4,Math.min(-.08,getDeltaMovement().y)),0);
            }
            return true;
        }
        navigation=landPath;moveControl=landControl;setNoGravity(false);
        setDeltaMovement(0,0,0);
        if(++still<12)return true;
        if(wakeAt==0)wakeAt=tickCount+600+Math.floorMod(getId()*37,301);
        if(tickCount>=wakeAt){leaveBed(300);return false;}
        life.task="sleep";entityData.set(MOOD,6);
        return true;
    }
    private void terrain(){
        if(berth!=null)return;
        if(isNoAi()||!isAlive()||escape>0)return;
        var prey=getTarget();
        boolean climb=isInWater()||isInLava()||(prey!=null&&prey.getY()>getY()+3&&hasLineOfSight(prey));
        if(airLock>0)airLock--;
        if(navigation==landPath){
            groundTime++;
            if(climb||fallDistance>2.5||(groundTime>80&&horizontalCollision&&prey!=null)
                    ||(groundTime>360&&prey==null&&getNavigation().isDone())){
                launch();
            }
        }else{
            setNoGravity(true);
            if(!climb&&escape==0&&avoid==0&&airLock==0&&(tickCount+getId())%8==0&&actionTicks==0
                    &&(prey==null||prey.onGround()&&distanceToSqr(prey)<256)){
                var pos=blockPosition();
                for(int i=1;i<=4;i++){
                    var below=pos.below(i);
                    var state=level().getBlockState(below);
                    if(!state.getFluidState().isEmpty())break;
                    if(state.isFaceSturdy(level(),below,net.minecraft.core.Direction.UP)){
                        if(SPECIES.contains(art())&&sampleFeet(below.getY()+1)<3)break;
                        navigation.stop();navigation=landPath;moveControl=landControl;
                        setNoGravity(false);groundTime=0;setDeltaMovement(0,-.08,0);break;
                    }
                }
            }
        }
    }
    private boolean wasFlying;
    private int transition;
    final float[] gaze=new float[8],oldGaze=new float[8];
    private void gazeTick(){
        System.arraycopy(gaze,0,oldGaze,0,8);
        double clock=tickCount+getId()*37.;
        boolean free=action()==0&&!isDeadOrDying();
        double weight=habit==null?1:.19;
        double yaw=net.minecraft.util.Mth.wrapDegrees(yHeadRot-yBodyRot);
        double pitch=mood()==2?getXRot():0;
        if(free&&mood()!=2&&Math.abs(yaw)<6){
            double cycle=Math.floor(clock/93),u=clock%93;
            double focus=Math.clamp(Math.min(u/8,(71-u)/16),0.,1.);
            focus=focus*focus*(3-2*focus);
            double side=Math.sin(cycle*4.76+getId()*2.41);
            yaw+=weight*(focus*side*23+Math.sin(clock*.063)*1.5);
            pitch+=weight*(focus*(2+6*Math.cos(cycle*3.8+getId()))+Math.sin(clock*.085)*1.3);
        }
        if(free&&isNoGravity()&&!onGround()&&mood()!=2&&beamColor()==0){
            pitch=Math.clamp(pitch,-5.,8.);
            yaw=Math.clamp(yaw,-24.,24.);
        }
        if(beamColor()!=0){
            var v=beamVector();
            pitch=-Math.toDegrees(Math.atan2(v.y,v.horizontalDistance()));
            yaw=0;
        }
        double rate=free?(femaleForm()?.43:.36):.58;
        for(int j=3;j>=0;j--){
            float wantYaw=j==3?(float)(free?Math.clamp(yaw,-49,49):0):gaze[j+1];
            float wantPitch=j==3?(float)(free||beamColor()!=0?Math.clamp(pitch,-32,32):0):gaze[j+5];
            gaze[j]+=rate*(wantYaw-gaze[j]);gaze[j+4]+=rate*(wantPitch-gaze[j+4]);
        }
    }
    float renderYaw,priorYaw;
    float lean,oldLean,attitude,oldAttitude,groundRoll,oldGroundRoll;
    private double stridePhase;
    private boolean haveYaw;
    private int airFrames;
    private boolean running,descending;
    /** Client only: a dragon for a picture on a page, asleep. It is never put in the world; {@link #act} moves it. */
    public static InfernoDragon actor(Level level){
        var d=new InfernoDragon(Dragonkind.INFERNO.get(),level);
        d.setOnGround(true);d.entityData.set(MOOD,6);d.dream=d.priorDream=1;
        return d;
    }
    /** One tick of the actor: sound asleep, or up and breathing fire at whoever woke it. */
    public void act(boolean awake){
        tickCount++;
        entityData.set(MOOD,awake?0:6);entityData.set(ACTION,awake?2:0);
        priorDream=dream;dream=Roost.sleep(dream,!awake);
    }
    private void observeMotion(){
        if(!haveYaw){renderYaw=yBodyRot;haveYaw=true;}
        priorYaw=renderYaw;
        float error=net.minecraft.util.Mth.wrapDegrees(yBodyRot-renderYaw);
        renderYaw+=error*(renderTier()>=3&&action()==0&&isAlive()?.39f:1f);
        priorDream=dream;dream=Roost.sleep(dream,mood()==6&&isAlive());
        gazeTick();
        groundPose();
        if(tickCount>2&&wasFlying!=isNoGravity())transition=isNoGravity()?12:-12;
        else transition-=Integer.signum(transition);
        wasFlying=isNoGravity();
        // Use client interpolation displacement, independent of render frame rate.
        double blend=renderTier()>=3?.19:.3;
        visualSpeed=(1-blend)*visualSpeed+blend*Math.min(1,Math.hypot(getX()-xo,getZ()-zo));
        oldLean=lean;oldAttitude=attitude;oldGroundRoll=groundRoll;
        boolean free=isAlive()&&action()==0&&beamColor()==0;
        boolean airborne=free&&isNoGravity()&&!isInWater()&&!onGround()&&visualSpeed>.09;
        double climb=Math.atan2(getY()-yo,Math.max(.15,visualSpeed));
        lean+=.22f*((airborne?Math.clamp((renderYaw-priorYaw)*.045f,-.48f,.48f):0)-lean);
        attitude+=.19f*((airborne?(float)Math.clamp(climb*.53,-.39,.34):0)-attitude);
        double travel=Math.min(.65,Math.hypot(getX()-xo,getZ()-zo));
        stridePhase+=travel*3.1/Math.max(.5,getScale());
        groundRoll+=.32f*((free&&onGround()?(float)(Math.sin(stridePhase)*Math.min(.048,travel*.38)):0)-groundRoll);
        airFrames=onGround()?0:Math.min(4,airFrames+1);
        running=visualSpeed>(running?.245:.32);
        descending=getY()-yo<(descending?.13:.035);
        if(!isNoGravity()&&airFrames<4){
            motion=visualSpeed>(motion.equals("walk")?.012:.035)?"walk":"idle";
        }else if(visualSpeed>(motion.equals("glide")?.28:.42)&&descending) motion="glide";
        else motion=visualSpeed>(motion.equals("fly")?.045:.09)?"fly":"hover";
        if(mood()==6||action()!=0||transition!=0||!motion.equals("idle")||!SPECIES.contains(art())||entityData.get(PACE)!=0||!isAlive()){
            habit=null;habitTicks=restTicks=0;
        }else if(habitTicks>0){
            if(--habitTicks==0)habit=null;
        }else if(++restTicks>=45+Math.floorMod(getId(),37)){
            restTicks=0;habitTicks=64;
            habit=HABITS[Math.floorMod(tickCount/100+getId(),HABITS.length)];
        }
    }
    /**
     * A grown dragon shapes the climate where it lives (#22 phase 2): frost dragons hold winter around them, fire dragons
     * parch the land, water and storm dragons bring rain. The territory follows where the dragon lingers and fades within
     * two real hours once it leaves or dies. Hatchlings and juveniles don't (yet) bend the weather.
     */
    private void climate(){
        if(age<2||!(level() instanceof ServerLevel sl)||sl.dimension()!=net.minecraft.world.level.Level.OVERWORLD)return;
        float heat=0,wet=0;String what=null;
        switch(TaoAffinity.of(this)){
            case ICE->{heat=-1.1f;wet=.25f;what="frost";}
            case FIRE->{heat=.8f;wet=-.6f;what="fire";}
            case WATER->{wet=.7f;what="water";}
            case LIGHTNING,THUNDER->{wet=.5f;what="storm";}
            case AIR->{wet=-.2f;heat=-.2f;what="wind";}
            default->{}
        }
        if(what==null)return;
        var at=new net.minecraft.core.BlockPos(blockPosition().getX()>>4<<4,blockPosition().getY(),blockPosition().getZ()>>4<<4);
        eternia.world.Influences.sustain(sl,"dragon:"+getUUID(),"a "+what+" dragon's territory",at,24+age*8,heat,wet,2L*3600*1000);
    }
    /** A broken wing: no powered flight, hover or launch; a falling dragon glides down instead of dropping. */
    private void grounding(){
        if(!wounds.grounded())return;
        if(navigation==airPath){navigation.stop();navigation=landPath;moveControl=landControl;}
        airLock=0;
        if(isNoGravity())setNoGravity(false);
        var v=getDeltaMovement();
        if(!onGround()&&!isInWater()&&(v.y>.02||v.y<-.35))setDeltaMovement(v.x*.98,Math.clamp(v.y,-.35,.02),v.z*.98);
        if(fallDistance>2)fallDistance=2;
    }
    @Override public void aiStep(){
        if(!level().isClientSide()){
            grounding();
            if(wounds.stagger>0){wounds.stagger--;navigation.stop();setDeltaMovement(getDeltaMovement().multiply(.4,1,.4));}
            if(tickCount%20==0)wounds.recover(anatomy(),tickCount,onGround(),getTarget()==null&&tickCount-lastBlow>eternia.combat.Anatomy.RECOVERY_DELAY);
            if(tickCount%200==0)climate();
        }
        if(!level().isClientSide())terrain();
        if(!level().isClientSide())grounding();
        super.aiStep();
        if(!level().isClientSide())grounding();
        if(level().isClientSide())observeMotion();
        if(!(level() instanceof ServerLevel server)||!isAlive())return;
        if(!applied){String id=savedId;configure(live.getOrDefault(id,live.get("inferno")),age);savedId=id;}
        if((tickCount+getId())%100==0)opponents.values().removeIf(r->tickCount-r.updated>300);
        if((tickCount+getId())%20==0){
            var updated=live.get(savedId);
            if(updated!=null&&updated!=profile)configure(updated,age);
        }
        if(savedFraction>=0){setHealth(getMaxHealth()*savedFraction);savedFraction=-1;}
        if(restored!=null||!initialized||(tickCount+getId())%20==0)maintainExistence();
        if(!tactic.equals("listen")&&action()==0&&getDeltaMovement().horizontalDistanceSqr()>.012&&tickCount%(isNoGravity()?23:14)==0)
            voice(isNoGravity()?"wing":"step",.42F);
        if(life.feedDelay>0)life.feedDelay--;
        if(sated>0)sated--;
        if(chewing>0)chewing--;
        if(settleTicks>0)settleTicks--;
        if(searchFood>0)searchFood--;
        int expression=hurtTime>4?4:actionTicks>0?3:getTarget()!=null?2:chewing>0?1:life.task.equals("approach")?5:0;
        if(wakeAt>0)expression=6;
        if(expression!=mood())entityData.set(MOOD,expression);
        if(life.rest>0)life.rest--;
        if(age<4&&stats().growTicks()>0&&++elapsed>=stats().growTicks())configure(profile,age+1);
        if((tickCount+getId())%20==0&&getTarget()==null&&profile.regen()>0&&getHealth()<getMaxHealth())heal(getMaxHealth()*profile.regen());
        boss.setProgress(Math.min(1,getHealth()/Math.max(1,getMaxHealth())));
        landing(server);
        if(dropWindow>0)dropWindow--;
        int cargo=life.cargo==null?0:net.minecraft.world.level.block.Block.getId(life.cargo.defaultBlockState());
        if(cargoId()!=cargo)entityData.set(CARGO,cargo);
        if(isNoAi())return;
        if(escape==0&&getTarget()!=null&&eligible(getTarget())&&Resolve.withdraw(vitality(),retreated))startEscape(getTarget());
        if(escape==0&&retreated&&retreatOrigin!=null&&vitality()<.65)escape=320;
        if(escape>0){
            if(berth!=null)leaveBed(160);
            instincts(server,null);forget();tactic=escape>0&&retreatOrigin!=null&&!Resolve.safe(position().subtract(retreatOrigin).horizontalDistanceSqr(),tickCount-lastBlow)?"retreat":"recover";return;
        }
        if(!fleeing()&&(tickCount+getId())%20==0)Ecology.update(server,this);
        boolean mother=escape==0&&Ecology.maternal(server,this);
        if(mother&&eggThief==null&&escape==0){if(berth!=null)leaveBed(60);stopAttack();return;}
        acquire(server);
        if(berth!=null&&(getTarget()!=null||avoid>0||eggThief!=null))leaveBed(100);
        if(DeepDen.digging(life))DeepDen.work(server,this);
        if(!(nearBed()&&tickCount>=awakeUntil)&&!DeepDen.digging(life)&&getTarget()==null&&avoid==0&&escape==0&&(!retreated||vitality()>=.65)&&(tickCount+getId())%20==0){
            if(!Ecology.foraging(server,this))Ecology.hunt(server,this);
        }
        var target=getTarget();
        if(target!=null&&!target.getUUID().equals(announcedTarget)){playSound(SoundEvents.ENDER_DRAGON_GROWL,2.5F,.65F);announcedTarget=target.getUUID();}else if(target==null)announcedTarget=null;
        if(instincts(server,target)){if(berth!=null)leaveBed(100);forget();tactic=avoid>0?"yield":"retreat";return;}
        if(actionTicks>0&&victim==null&&target!=null&&quarry!=null&&!target.getUUID().equals(quarry))stopAttack();
        if(victim!=null){
            if(action()==10||action()==11){hold(server);return;}
            stopAttack();
        }
        if(target==null||!eligible(target)){
            if(target!=null)setTarget(null);
            stopAttack();forget();pace(0);if(eggThief==null&&roost(server))return;if(!Ecology.idle(server,this))patrol(server);return;
        }
        boolean provoked=provoked(target);
        int leash=provoked?Math.max(72,radius()+24):radius()+(desperate?42:24);
        if(target instanceof InfernoDragon enemy&&nemesis(enemy))leash=Math.max(leash,96);
        if(life.den==null&&life.dispersed)home=blockPosition();
        if(!target.getUUID().equals(eggThief)&&!target.getUUID().equals(premature)&&((hasLineOfSight(target)&&!home.closerToCenterThan(target.position(),leash))||!home.closerToCenterThan(position(),leash+8))){
            setTarget(null);getNavigation().stop();stopAttack();forget();pace(0);return;
        }
        fight(server,target);
    }
    private String poseClip(){
        if(isDeadOrDying())return "death";
        if(mood()==6)return "idle";
        if(!SPECIES.contains(art()))return motion.equals("hover")?"fly":motion;
        int id=action();
        if(id==4)return isNoGravity()?"spin_air":"spin";
        if(id==5)return isNoGravity()?"swipe_air":"swipe";
        if(id==6)return isNoGravity()?"pounce":"coil";
        if(id==8)return "plunge";
        if(id==10)return "lift";
        if(id==11)return isNoGravity()?"wrench_air":"wrench";
        if((id==2||id==9)&&!isNoGravity())return "brace";
        if(id==9&&isNoGravity())return "cast";
        int pace=entityData.get(PACE);
        if(id==0&&transition!=0)return transition>0?"takeoff":"brake";
        if(id==0&&motion.equals("idle")&&pace==1)return "alert";
        if(motion.equals("walk"))return pace>=2||running?"run":pace==1?"stalk":"walk";
        if(isNoGravity()&&pace>=2)return "sprint";
        if(motion.equals("fly")&&pace==1)return "bank";
        return motion;
    }
    private double tempo(){
        if(isDeadOrDying())return 1;
        return switch(poseClip()){
            case "walk" -> .9*Math.clamp(visualSpeed*20.416/getScale(),.48,2.8);
            case "stalk","run" -> Math.clamp(visualSpeed*20.416/getScale(),.48,2.8);
            case "sprint" -> 1.45/(1+.085*renderTier());
            case "hover","fly" -> 1.25/(1+.045*entityData.get(TIER));
            default -> 1;
        };
    }
    // The look follows the synced species and build; custom species without art use the placeholder.
    @Override public String modelNamespace(){return "eternia";}
    @Override public String modelName(){return DragonArt.model(art(),body());}
    @Override public String animationName(){return DragonArt.PLACEHOLDER;}
    @Override public String texturePath(){return DragonArt.texture(art(),body());}
    @Override public String glowPath(){return DragonArt.glow(art(),body());}
    @Override public float modelScale(){return getScale();}
    @Override public void animate(eternia.model.Animator.Layer body,float ticks){
        String n=poseClip();
        if(!SPECIES.contains(art())&&n.equals("hover"))n="fly";
        body.play("animation.dragon."+n,ticks);
        body.speed((float)tempo(),ticks);
    }
    private Vec3 mouth;
    private int mouthTick=-100;
    /** Client only: the tip of the jaws as last drawn, or a guess from the build when the dragon is out of view. */
    Vec3 mouth(float partial){
        if(mouth!=null&&tickCount-mouthTick<3)return getPosition(partial).add(mouth);
        return getPosition(partial).add(Vec3.directionFromRotation(0,yBodyRot).scale(body().headForward*1.45*getScale())).add(0,body().headUp*.8*getScale(),0);
    }
    @Override public void posed(eternia.model.GeoModel model,eternia.model.Rig rig,float partial){
        if(action()!=2&&action()!=9&&beamColor()==0)return;
        int head=model.indexOf("head"),jaw=model.indexOf("lowerjaw");
        if(head<0||jaw<0)return;
        float y=model.bones.get(jaw).pivot()[1],z=model.bones.get(jaw).pivot()[2];
        for(var c:model.bones.get(jaw).cubes())z=Math.min(z,c.origin()[2]);
        float[] m=new float[12];rig.matrix(head,m,0);
        y=(y-.8f)/16;z=z/16;
        double turn=Math.toRadians(180-net.minecraft.util.Mth.rotLerp(partial,yBodyRotO,yBodyRot)),k=modelScale();
        double mx=(m[1]*y+m[2]*z+m[3])*k,my=(m[5]*y+m[6]*z+m[7])*k,mz=(m[9]*y+m[10]*z+m[11])*k;
        mouth=new Vec3(mx*Math.cos(turn)+mz*Math.sin(turn),my,mz*Math.cos(turn)-mx*Math.sin(turn));mouthTick=tickCount;
    }
    private static final String[] NECK={"neck1","neck2","neck3","neck4","head"},TAIL={"tail1","tail2","tail3","tail4"},
        FEET={"leftfrontfoot","rightfrontfoot","leftbackfoot","rightbackfoot"};
    /** Everything that follows the world and not a fixed animation: eyes, turns, the ground underfoot, sleep. */
    @Override public void bend(eternia.model.Pose pose,float partial){
        if(isDeadOrDying()||!SPECIES.contains(art()))return;
        float rad=net.minecraft.util.Mth.DEG_TO_RAD,rest=net.minecraft.util.Mth.lerp(partial,(float)priorDream,(float)dream);
        rest=rest*rest*(3-2*rest);
        double clock=tickCount+partial+getId()*37;
        for(int j=0;j<5;j++){
            int b=pose.bone(NECK[j]),at=Math.min(3,j);
            if(b<0)continue;
            float f=(j==4?.34f:.165f)*rad*(1-rest);
            float turn=net.minecraft.util.Mth.lerp(partial,oldGaze[at],gaze[at])*f,nod=net.minecraft.util.Mth.lerp(partial,oldGaze[at+4],gaze[at+4])*f;
            pose.setRotY(b,pose.rotY(b)-turn);
            pose.setRotX(b,pose.rotX(b)-nod-(float)Roost.curl(NECK[j])*rad*rest);
            pose.setRotZ(b,pose.rotZ(b)-turn*(j==4?-.18f:.09f));
        }
        // The tail sways by itself and trails behind in a turn.
        if(action()==0)for(int j=0;j<4;j++){
            int b=pose.bone(TAIL[j]);
            if(b<0)continue;
            double sway=(1-.8*rest)*(2.2+j)*Math.sin(clock*.055-j*.7);
            pose.setRotY(b,pose.rotY(b)+(float)(sway*rad)-net.minecraft.util.Mth.lerp(partial,oldLean,lean)*.35f+(float)Roost.curl(TAIL[j])*rad*rest);
        }
        int body=pose.bone("body"),root=pose.bone("root"),eyes=pose.bone("eyes");
        if(body>=0){
            pose.setRotZ(body,pose.rotZ(body)-net.minecraft.util.Mth.lerp(partial,oldLean,lean)-net.minecraft.util.Mth.lerp(partial,oldGroundRoll,groundRoll));
            pose.setRotX(body,pose.rotX(body)+net.minecraft.util.Mth.lerp(partial,oldAttitude,attitude));
        }
        if(root>=0)pose.setPosY(root,pose.posY(root)+net.minecraft.util.Mth.lerp(partial,previousSupport[4],support[4]));
        for(int j=0;j<4;j++){
            int b=pose.bone(FEET[j]);
            if(b>=0)pose.setPosY(b,pose.posY(b)+Math.clamp(net.minecraft.util.Mth.lerp(partial,previousSupport[j],support[j]),-3f,4f)*(1-rest));
        }
        if(eyes>=0){
            double blink=Math.max(rest,Math.max(0,1-Math.abs(clock%(98+getId()%47)-3)/3));
            pose.setScale(eyes,pose.scaleX(eyes),pose.scaleY(eyes)*(float)(1-.88*blink)*(mood()==4?.4f:1),pose.scaleZ(eyes));
        }
    }
    /** The oldest are heavy: their body follows a turn slowly. */
    @Override public float facing(float turned,float partial){
        return tickCount>2&&haveYaw&&isAlive()&&action()==0&&renderTier()>=3?net.minecraft.util.Mth.rotLerp(partial,priorYaw,renderYaw):turned;
    }
    @Override public void animateHead(eternia.model.Animator.Layer head,float ticks){
        int action=entityData.get(ACTION);
        if(isDeadOrDying()||!SPECIES.contains(art())&&action==0||mood()==6||action==0&&mood()!=1&&habit==null){head.play(null,ticks);return;}
        String n=action==0&&mood()==1?"feed":action==0&&habit!=null?habit:MOVES.get(action);
        if(!SPECIES.contains(art())&&action>3)n=action==9?"breath":"bite";
        head.play("animation.dragon."+n,ticks);
    }
}
