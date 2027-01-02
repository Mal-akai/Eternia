package eternia.mythical;

import eternia.combat.Anatomy;
import eternia.model.Animator;
import eternia.power.Element;
import eternia.vfx.SpellFx;
import java.util.ArrayList;
import java.util.List;
import java.util.HashSet;
import java.util.UUID;
import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.BossEvent;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import eternia.power.Vfx;

/** Nacreveil, the Prism Weaver. A hit engraves its direction into a crystal facet.
 * Those facets split the direction into two visible, fixed light lanes, not an area of unavoidable damage.
 * No persistent attack entities, summoned copies or blocks are created. */
public final class Nacreveil extends MythicalBeast {
    enum Move {
        NONE(null,0), BITE("bite",32), PINCER("pincer",40), PRISM("prism",58),
        KALEIDOSCOPE("kaleidoscope",104), CRACKED("cracked",160), WINDED("cracked",60), ARRIVE("arrive",44);
        final String clip;final int ticks;Move(String clip,int ticks){this.clip=clip;this.ticks=ticks;}
    }
    static final int CYAN=0x86d5ff, WHITE=0xe9f6ff, LIMIT=8;
    private final List<Vec3> facets=new ArrayList<>();
    record Ray(Vec3 from,Vec3 to){}
    private List<Ray> armed=List.of();
    private int wait=22,quarter=4,crystalHits,breakWait;
    public Nacreveil(EntityType<? extends Nacreveil> type,Level world){super(type,world);xpReward=2000;}
    static AttributeSupplier.Builder attributes(){
        return Monster.createMonsterAttributes().add(Attributes.MAX_HEALTH,1024).add(Attributes.ATTACK_DAMAGE,ATTACK)
            .add(Attributes.KNOCKBACK_RESISTANCE,1).add(Attributes.MOVEMENT_SPEED,.30).add(Attributes.FOLLOW_RANGE,72).add(Attributes.STEP_HEIGHT,1.6);
    }
    @Override public String beast(){return "nacreveil";}
    @Override public double trueHealth(){return HEALTH;}
    @Override protected Element element(){return Element.LIGHT;}
    @Override protected int length(int move){return Move.values()[move].ticks;}
    @Override Enum<?>[] moves(){return Move.values();}
    Move now(){return Move.values()[Mth.clamp(move(),0,Move.values().length-1)];}
    void begin(Move m){begin(m.ordinal());}
    @Override protected boolean untouchable(){return now()==Move.ARRIVE;}
    @Override protected Part[] parts(){
        var p=new ArrayList<Part>();
        p.add(new Part(this,Anatomy.Zone.NECK,2.0f,2.2f,3.5,-2.5));
        p.add(new Part(this,Anatomy.Zone.HEAD,2.2f,1.7f,3.8,-4.9));
        p.add(new Part(this,Anatomy.Zone.CRYSTAL,4.4f,3.5f,5.4,.5));
        for(int side:new int[]{-1,1})for(int i=0;i<4;i++){
            var leg=new Part(this,Anatomy.Zone.LEGS,2.3f,2.1f,1.3,-2.4+i*1.6);
            leg.x=side*(i==0||i==3?3.3:4.2);p.add(leg);
        }return p.toArray(Part[]::new);
    }
    @Override public void animate(Animator.Layer body,float ticks){
        body.speed(1,ticks);
        if(deathTime>0){body.play("death",ticks);return;}
        if(now()!=Move.NONE){body.play(now().clip,ticks);return;}
        double speed=Math.hypot(getX()-xo,getZ()-zo);
        body.play(speed>.02?"walk":"idle",ticks);if(speed>.02)body.speed((float)Mth.clamp(speed/.20,.5,1.8),ticks);
    }
    /** Each distinct incoming attack angle engraves exactly one facet; repeatedly stabbing from one direction will not feed it. */
    void engrave(Vec3 at){
        if(now()==Move.KALEIDOSCOPE||now()==Move.CRACKED||now()==Move.WINDED)return;
        Vec3 dir=at.subtract(position()).multiply(1,0,1);
        if(dir.lengthSqr()<.01||facets.size()>=LIMIT)return;
        dir=dir.normalize();
        for(Vec3 previous:facets)if(dir.dot(previous)>.94)return;
        facets.add(dir);setEnergy(energy()+12.5f);
    }
    int facetCount(){return facets.size();}
    int rayCount(){return armed.size();}
    @Override public boolean hurtPart(ServerLevel w,Anatomy.Zone zone,DamageSource src,float amount){
        float before=getHealth();boolean hit=super.hurtPart(w,zone,src,amount);
        if(hit&&before>getHealth()&&isAlive()&&zone!=Anatomy.Zone.CRYSTAL&&src.getEntity() instanceof LivingEntity attacker)engrave(attacker.position());
        return hit;
    }
    /** The rays are locked to a position and angle at the start of the warning, and end at the first solid block. */
    void arm(ServerLevel w,boolean full,Vec3 fallback){
        List<Vec3> dirs=full?List.copyOf(facets):facets.isEmpty()?List.of(fallback.subtract(position()).multiply(1,0,1).normalize()):List.of(facets.getLast());
        Vec3 from=position().add(0,1.25,0);
        var out=new ArrayList<Ray>();
        for(Vec3 d:dirs)if(d.lengthSqr()>.01)for(int side:new int[]{-1,1}){
            Vec3 rotated=d.yRot((float)Math.toRadians(side*23));
            Vec3 end=w.clip(new ClipContext(from,from.add(rotated.scale(full?30:22)),ClipContext.Block.COLLIDER,ClipContext.Fluid.NONE,this)).getLocation();
            if(end.distanceTo(from)>2){
                out.add(new Ray(from,end));
                SpellFx.spawn(w,from,SpellFx.BEAM,CYAN,.18f,full?68:32,end.subtract(from),(float)end.distanceTo(from), Vfx.Theme.LIGHT);
            }
        }
        armed=List.copyOf(out);sound(SoundEvents.AMETHYST_BLOCK_CHIME,4,.65f);
    }
    void release(ServerLevel w,boolean full){
        var struck=new HashSet<UUID>();
        for(Ray r:armed){
            Vec3 end=w.clip(new ClipContext(r.from,r.to,ClipContext.Block.COLLIDER,ClipContext.Fluid.NONE,this)).getLocation();
            SpellFx.spawn(w,r.from,SpellFx.BEAM,WHITE,full?1.2f:.75f,15,end.subtract(r.from),(float)end.distanceTo(r.from), Vfx.Theme.LIGHT);
            for(var e:foes(w,34))if(gap(e.getBoundingBox(),r.from,end)<(full?1.2:.7)&&struck.add(e.getUUID())){
                if(burn(w,e,full?2.5f:1.05f))fling(e,r.from,.6,.2);
            }
        }
        armed=List.of();
        if(full){facets.clear();setEnergy(0);begin(Move.WINDED);}
        else if(!facets.isEmpty()){facets.removeLast();setEnergy(energy()-12.5f);}
    }
    @Override protected void think(ServerLevel w){
        if(tickCount%10==0)choose(w,ParticleTypes.END_ROD);
        if(isRemoved())return;
        if(breakWait>0)breakWait--;
        store.setColor(now()==Move.KALEIDOSCOPE?BossEvent.BossBarColor.RED:now()==Move.CRACKED?BossEvent.BossBarColor.GREEN:BossEvent.BossBarColor.BLUE);
        store.setName(Component.literal(now()==Move.KALEIDOSCOPE?"KALEIDOSCOPE — move between the rays!":now()==Move.CRACKED?"Prism fractured":"Refraction "+(int)energy()+"%"));
        LivingEntity foe=getTarget();
        if(foe==null&&now()==Move.NONE){facets.clear();setEnergy(0);roam(w);return;}
        if(now()!=Move.NONE){
            halt();if(foe!=null&&moveTicks<8)face(foe.position(),5);
            switch(now()){
                case BITE->{if(moveTicks==16){sound(SoundEvents.RAVAGER_ATTACK,3,.6f);hitAround(w,position().add(Vec3.directionFromRotation(0,getYRot()).scale(5)).add(0,2,0),3.5,1f,1.2);}}
                case PINCER->{if(moveTicks==22){quakeDust(w,7);SpellFx.spawn(w,position(),SpellFx.RING,CYAN,8,18,null,0, Vfx.Theme.LIGHT);for(var e:foes(w,8))if(e.onGround()&&burn(w,e,1.1f))fling(e,position(),.9,.4);}}
                case PRISM->{if(moveTicks==6&&foe!=null)arm(w,false,foe.position());if(moveTicks==38)release(w,false);}
                case KALEIDOSCOPE->{if(moveTicks==6&&foe!=null){arm(w,true,foe.position());announce(w,"Kaleidoscope",ChatFormatting.AQUA,"Shelter or stand between the beams",ChatFormatting.WHITE);}if(moveTicks==74)release(w,true);}
                default->{}
            }return;
        }
        if(foe==null)return;
        if(energy()>=100&&!facets.isEmpty()){begin(Move.KALEIDOSCOPE);return;}
        int phase=(int)Math.ceil(getHealth()/getMaxHealth()*4);
        if(phase<quarter){quarter=phase;begin(Move.PRISM);return;}
        float off=face(foe.position(),5);double distance=foe.distanceTo(this);
        if(--wait<=0&&off<50){
            if(distance<7){begin(random.nextBoolean()?Move.BITE:Move.PINCER);wait=28;return;}
            if(distance<40){begin(Move.PRISM);wait=40;return;}
        }
        if(distance>5&&off<60){Vec3 dir=Vec3.directionFromRotation(0,getYRot());setDeltaMovement(dir.x*.32,isInWater()?.15:getDeltaMovement().y,dir.z*.32);}else halt();
        setYHeadRot(getYRot());
    }
    @Override protected float struck(ServerLevel w,Anatomy.Zone zone,float raw){
        if(now()==Move.CRACKED)return raw*2;
        if(zone!=Anatomy.Zone.CRYSTAL||raw<=0)return 0;
        if(breakWait==0&&(crystalHits+=now()==Move.KALEIDOSCOPE?2:1)>=18)breakOpen(w);
        return raw*.6f;
    }
    @Override void breakOpen(ServerLevel w){
        if(now()==Move.CRACKED)return;
        armed=List.of();facets.clear();setEnergy(0);crystalHits=0;breakWait=460;
        setHealth(Math.max(.01f,getHealth()-getMaxHealth()*.05f));begin(Move.CRACKED);sound(SoundEvents.AMETHYST_BLOCK_BREAK,4,.65f);
    }
    @Override protected void addAdditionalSaveData(ValueOutput out){super.addAdditionalSaveData(out);out.putInt("PrismWait",breakWait);}
    @Override protected void readAdditionalSaveData(ValueInput in){super.readAdditionalSaveData(in);breakWait=Mth.clamp(in.getIntOr("PrismWait",0),0,460);facets.clear();armed=List.of();setEnergy(0);}
    @Override protected void tickDeath(){
        deathTime++;if(!(level() instanceof ServerLevel w))return;
        if(deathTime==1){facets.clear();armed=List.of();sound(SoundEvents.AMETHYST_BLOCK_BREAK,5,.5f);}
        if(deathTime%12==0&&deathTime<85)w.sendParticles(ParticleTypes.END_ROD,getX(),getY()+3,getZ(),50,2,3,2,.1);
        if(deathTime>=130&&!isRemoved())remove(RemovalReason.KILLED);
    }
    @Override protected SoundEvent getAmbientSound(){return SoundEvents.AMETHYST_BLOCK_CHIME;}
    @Override protected SoundEvent getHurtSound(DamageSource source){return SoundEvents.AMETHYST_BLOCK_HIT;}
    @Override public float getVoicePitch(){return .6f;}
}
