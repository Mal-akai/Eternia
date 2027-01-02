package eternia.forging;

import eternia.artisans.PlayerPoints;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import static eternia.forging.Smithing.*;

/**
 * What the magical metals do for whoever wears or holds them, from GOD/Noxys's metal notes (29 Dec 2026). Each of the four
 * portions of a piece counts for a quarter, so half a Mythril blade gives half the gift. The amounts are PROVISIONAL.
 */
public final class Metals {
    private Metals(){}
    private static final EquipmentSlot[] SLOTS={EquipmentSlot.MAINHAND,EquipmentSlot.HEAD,EquipmentSlot.CHEST,EquipmentSlot.LEGS,EquipmentSlot.FEET};
    /** Magic damage per full piece: Mythril, Star Metal (doubled under the night sky) and Aetherium. */
    static final double MYTHRIL_MAGIC=.04,STAR_MAGIC=.05,AETHER_MAGIC=.08;
    /** The thickest wall that can be phased through, and the ticks between two steps. */
    static final int PHASE=6,PHASE_WAIT=240;

    static void register(){
        var bus=NeoForge.EVENT_BUS;
        bus.addListener((PlayerTickEvent.Post e)->{if(e.getEntity() instanceof ServerPlayer p&&p.tickCount%100==0&&p.isAlive()&&!p.isSpectator())pulse(p);});
        bus.addListener(EventPriority.HIGHEST,Metals::use);
        bus.addListener(Metals::absorb);
        bus.addListener(EventPriority.LOWEST,Metals::duel);
    }

    /** Legacy ready-made swords get their metal gifts, not a forge serial, growth or salvage entitlement. */
    static Plan metalPlan(ItemStack stack){
        Plan plan=Heritage.plan(stack);
        if(plan!=null)return plan;
        if(stack.is(Forging.HIIHIIROKANE_BLADE.get()))return Plan.parse("0888800");
        if(stack.is(Forging.ADAMANTITE_BLADE.get()))return Plan.parse("0666600");
        var key=net.minecraft.core.registries.BuiltInRegistries.ITEM.getKey(stack.getItem()).toString();
        if(key.equals("eternia:magisteel_sword"))return Plan.parse("0333300");
        if(key.equals("eternia:orichalcum_sword"))return Plan.parse("0555500");
        return null;
    }
    /** The gear that is in its proper place: a helmet carried in the hand gives nothing. */
    private static Plan worn(Player p,EquipmentSlot slot){
        var plan=metalPlan(p.getItemBySlot(slot));
        return plan!=null&&Heritage.slot(plan)==slot?plan:null;
    }
    /** How many full pieces of these metals the player wears and holds, 0 to 5. */
    static double pieces(Player p,Metal... metals){
        double sum=0;
        for(var slot:SLOTS){
            var plan=worn(p,slot);
            if(plan!=null)for(Metal m:metals)sum+=plan.count(m)/4.0;
        }
        return sum;
    }
    private static boolean sky(ServerPlayer p){return p.level().canSeeSky(p.blockPosition().above())&&!p.level().isRaining();}
    static boolean starlit(ServerPlayer p){return p.level().isDarkOutside()&&sky(p);}

    /** Multiplies the magic damage this player deals. */
    public static double magic(ServerPlayer p){
        return 1+Inlays.magic(p)+MYTHRIL_MAGIC*pieces(p,Metal.MYTHRIL,Metal.PURE)+AETHER_MAGIC*pieces(p,Metal.AETHER)
            +STAR_MAGIC*pieces(p,Metal.STAR)*(starlit(p)?2:1);
    }

    /** Every five seconds. */
    static void pulse(ServerPlayer p){
        double star=0;
        for(var slot:SLOTS){
            var plan=worn(p,slot);
            if(plan==null)continue;
            var stack=p.getItemBySlot(slot);
            if(Heritage.plan(stack)!=null)Smithy.refresh(stack,plan);
            star+=plan.count(Metal.STAR)/4.0;
            // The Sun is a star too, so daylight mends as well as the night sky does.
            if(plan.count(Metal.STAR)>0&&stack.isDamaged()&&sky(p))stack.setDamageValue(Math.max(0,stack.getDamageValue()-2*plan.count(Metal.STAR)));
        }
        double mythril=pieces(p,Metal.MYTHRIL,Metal.PURE),aether=pieces(p,Metal.AETHER);
        double mana=.01*mythril+(sky(p)?.01*star:0);
        if(mana>0)PlayerPoints.restoreMana(p,(int)Math.ceil(PlayerPoints.manaMax(p)*mana));
        if(aether>0)PlayerPoints.restoreTao(p,.004*aether);
        if(mythril>=2&&p.hasEffect(MobEffects.WITHER))p.removeEffect(MobEffects.WITHER);
    }

    /** Garden metal absorbs actual incoming energy, not a flat reward for being hit. */
    static double swallowed(double damage,double pieces,boolean duel){
        return Math.max(0,damage)*Math.min(duel?.20:.40,.08*pieces);
    }
    private static void absorb(LivingDamageEvent.Pre e){
        if(!(e.getEntity() instanceof ServerPlayer p)||e.getSource().is(DamageTypes.GENERIC_KILL)||e.getSource().is(DamageTypes.FELL_OUT_OF_WORLD))return;
        double taken=swallowed(e.getNewDamage(),pieces(p,Metal.NTH),e.getSource().getEntity() instanceof Player);
        if(taken<=0)return;
        e.setNewDamage((float)(e.getNewDamage()-taken));
        // Restore only existing Tao, capped per hit; no max-Tao growth or free energy from nullified hits.
        PlayerPoints.restoreTao(p,Math.min(.01,taken/Math.max(1,PlayerPoints.taoBase(p))));
    }
    static float duelDamage(float amount,float maxHealth){return Math.min(amount,maxHealth*.45f);}
    private static void duel(LivingDamageEvent.Pre e){
        if(e.getEntity() instanceof Player target&&e.getSource().is(DamageTypes.PLAYER_ATTACK)
            &&e.getSource().getDirectEntity() instanceof ServerPlayer attacker&&metalPlan(attacker.getMainHandItem())!=null)
            e.setNewDamage(duelDamage(e.getNewDamage(),target.getMaxHealth()));
    }

    /** Sneak and right-click with a blade or tool that is at least half Nth Metal. */
    private static void use(PlayerInteractEvent.RightClickItem e){
        var p=e.getEntity();var stack=e.getItemStack();
        if(e.getHand()!=InteractionHand.MAIN_HAND||!p.isShiftKeyDown())return;
        var plan=metalPlan(stack);
        if(plan==null||plan.armour()||plan.count(Metal.NTH)<2)return;
        e.setCanceled(true);e.setCancellationResult(InteractionResult.CONSUME);
        if(p instanceof ServerPlayer sp)phase(sp,stack);
    }
    /** Steps through the wall in front, for anything that can reach the Nth dimension. The item then has to rest. */
    public static boolean step(ServerPlayer p,ItemStack stack){return phase(p,stack);}
    static boolean phase(ServerPlayer p,ItemStack stack){
        if(p.isPassenger()||p.getCooldowns().isOnCooldown(stack))return false;
        if(p.level().dimension().identifier().getNamespace().equals("eternia_dungeons")){   // or every key and guardian could be walked past
            p.sendOverlayMessage(eternia.text.Emphasis.CHAT.of("{-A dungeon's walls reach into the Nth dimension too.}"));
            return false;
        }
        Vec3 to=beyond(p);
        if(to==null){
            p.sendOverlayMessage(eternia.text.Emphasis.CHAT.of("{-No open space within "+PHASE+" blocks on the other side.}"));
            return false;
        }
        var l=p.level();
        puff(l,p.position());
        p.teleportTo(to.x,to.y,to.z);
        p.fallDistance=0;
        puff(l,to);
        l.playSound(null,p.blockPosition(),SoundEvents.CHORUS_FRUIT_TELEPORT,SoundSource.PLAYERS,.8f,1.4f);
        p.addEffect(new MobEffectInstance(MobEffects.RESISTANCE,30,4,false,false,true));   // half in the Nth dimension: nothing can hurt it
        p.getCooldowns().addCooldown(stack,PHASE_WAIT);
        return true;
    }
    private static void puff(ServerLevel l,Vec3 at){l.sendParticles(ParticleTypes.END_ROD,at.x,at.y+1,at.z,24,.3,.6,.3,.05);}
    /** The first place to stand behind the wall the player faces, or null. Bedrock and the like stop it, and so do unloaded chunks. */
    static Vec3 beyond(ServerPlayer p){
        var l=p.level();
        Vec3 look=p.getLookAngle(),flat=new Vec3(look.x,0,look.z);
        if(flat.lengthSqr()<1e-4)return null;
        flat=flat.normalize();
        boolean wall=false;
        for(double d=.5;d<=PHASE+2;d+=.5){
            Vec3 at=p.position().add(flat.scale(d));
            BlockPos feet=BlockPos.containing(at);
            if(!eternia.world.Loaded.at(l, feet)||!l.getWorldBorder().isWithinBounds(feet))return null;
            for(var q:new BlockPos[]{feet,feet.above()})if(l.getBlockState(q).is(eternia.race.Phasing.STOPS))return null;
            boolean free=l.noCollision(p,p.getBoundingBox().move(at.subtract(p.position())));
            if(!free)wall=true;
            else if(wall)return at;
            else if(d>3)return null;   // no wall within reach
        }
        return null;
    }

    /** The lines on the item, short enough to skim. */
    static List<String> describe(Plan plan){
        var out=new ArrayList<String>();
        if(plan.count(Metal.MYTHRIL)+plan.count(Metal.PURE)>0)out.add("Mythril: stronger magic, faster Mana");
        if(plan.count(Metal.STAR)>0)out.add("Star Metal: mends under open sky, magic grows at night");
        if(plan.count(Metal.AETHER)>0)out.add("Aetherium: magic flows, Tao returns");
        if(plan.count(Metal.NTH)>0)out.add("Nth Metal: absorbs incoming energy into Tao");
        if(plan.count(Metal.NTH)>=2&&!plan.armour())out.add("Sneak + right-click: step through a wall");
        if(plan.eternal())out.add("Never breaks");
        return out;
    }
}
