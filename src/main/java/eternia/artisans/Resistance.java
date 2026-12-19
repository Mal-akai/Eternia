package eternia.artisans;

import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.*;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.*;
import net.minecraft.world.effect.MobEffects;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.neoforge.network.PacketDistributor;
import java.util.Locale;
import static net.minecraft.world.damagesource.DamageTypes.*;

enum Resistance {
    FIRE("Fire"), COLD("Cold"), LIGHTNING("Lightning"), POISON("Poison"),
    WITHER_TYPE("Wither"), MAGIC_TYPE("Magic"), MELEE("Melee"), PROJECTILE("Projectile"),
    BLAST("Explosion"), FALL_TYPE("Fall"), DROWNING("Drowning"), SUFFOCATION("Suffocation"),
    HUNGER("Starvation"), SOUND("Sonic");
    static final int[] LEVELS={500,2500,12500,62500,250000};
    static ResourceKey<DamageType> taoPoison(){return PoisonKey.KEY;}
    private static class PoisonKey {static final ResourceKey<DamageType> KEY=ResourceKey.create(Registries.DAMAGE_TYPE,Identifier.fromNamespaceAndPath("eternia","tao_poisoning"));}
    final String title;
    Resistance(String title){this.title=title;}
    String key(){return "exposure_"+name();}
    String grantKey(){return "null_"+name();}
    String command(){return title.toLowerCase(Locale.ROOT);}
    int exposure(CompoundTag d){return Math.clamp(d.getIntOr(key(),0),0,LEVELS[LEVELS.length-1]);}
    boolean granted(CompoundTag d){return d.getBooleanOr(grantKey(),false);}
    static int tier(int xp){int n=0;for(int v:LEVELS)if(xp>=v)n++;return n;}
    static float multiplier(int xp,boolean grant){return grant?0f:1f-tier(xp)*.1f;}
    static int next(int xp){return LEVELS[Math.min(tier(xp),LEVELS.length-1)];}
    static Resistance classify(ServerPlayer p,DamageSource s){
        if(s.is(taoPoison())||s.is(DamageTypeTags.BYPASSES_INVULNERABILITY)||s.is(GENERIC_KILL)||s.is(FELL_OUT_OF_WORLD))return null;
        if(s.is(DamageTypeTags.IS_LIGHTNING))return LIGHTNING;
        if(s.is(DamageTypeTags.IS_FIRE))return FIRE;
        if(s.is(DamageTypeTags.IS_FREEZING))return COLD;
        if(s.is(WITHER)||s.is(WITHER_SKULL))return WITHER_TYPE;
        if(s.is(MAGIC)&&s.getEntity()==null&&p.hasEffect(MobEffects.POISON))return POISON;
        if(s.is(MAGIC)||s.is(INDIRECT_MAGIC)||s.is(DRAGON_BREATH))return MAGIC_TYPE;
        if(s.is(SONIC_BOOM))return SOUND;
        if(s.is(DamageTypeTags.IS_EXPLOSION))return BLAST;
        if(s.is(DamageTypeTags.IS_PROJECTILE))return PROJECTILE;
        if(s.is(DamageTypeTags.IS_FALL)||s.is(FLY_INTO_WALL))return FALL_TYPE;
        if(s.is(DamageTypeTags.IS_DROWNING))return DROWNING;
        if(s.is(IN_WALL)||s.is(CRAMMING))return SUFFOCATION;
        if(s.is(STARVE))return HUNGER;
        if(s.is(PLAYER_ATTACK)||s.is(MOB_ATTACK)||s.is(MOB_ATTACK_NO_AGGRO)||s.is(STING))return MELEE;
        return null;
    }
    static void damage(LivingDamageEvent.Pre e){
        if(!(e.getEntity() instanceof ServerPlayer p)||!Energy.survival(p)||e.getNewDamage()<=0||!Float.isFinite(e.getNewDamage()))return;
        Resistance r=classify(p,e.getSource());if(r==null)return;
        var d=Meditation.journal(p);
        int before=r.exposure(d);boolean grant=r.granted(d);
        e.setNewDamage(e.getNewDamage()*multiplier(before,grant));
        long now=p.level().getServer().overworld().getGameTime();
        String last=r.key()+"_tick";
        if(grant||before>=LEVELS[4]||(d.contains(last)&&now-d.getLongOr(last,0L)<20))return;
        int after=Math.min(LEVELS[4],before+Math.clamp((int)Math.ceil(e.getNewDamage()),1,5));
        d.putInt(r.key(),after);d.putLong(last,now);Meditation.get(p).setDirty();
        PacketDistributor.sendToPlayer(p,new Signal(40,r.ordinal(),after,0,0,0,0,0));
        if(tier(after)>tier(before))Artisans.tell(p,r.title+" Resistance "+tier(after)+" • "+(10*tier(after))+"% damage reduction");
    }
    static void sync(ServerPlayer p){
        var d=Meditation.journal(p);
        for(var r:values())PacketDistributor.sendToPlayer(p,new Signal(40,r.ordinal(),r.exposure(d),r.granted(d)?1:0,0,0,0,0));
    }
    static int set(ServerPlayer p,Resistance r,boolean grant){
        Meditation.journal(p).putBoolean(r.grantKey(),grant);Meditation.get(p).setDirty();
        Resistance.sync(p);Artisans.tell(p,r.title+" nullification "+(grant?"granted":"revoked"));return 1;
    }
}
