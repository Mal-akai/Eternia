package eternia.boss;

import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.LightLayer;
import eternia.power.Vfx;

/** What a full set from the first eleven bosses of dungeons, cities and storms does. PROVISIONAL BALANCE. */
final class HighArmour {
    private HighArmour() {}
    private static final class Worn { int graves, dash, still, tail, hits, mark, yank, blows, touched; float owed; final java.util.ArrayDeque<Float> pages = new java.util.ArrayDeque<>(); float seen = -1; }
    private static final Map<ServerPlayer, Worn> WORN = new WeakHashMap<>();
    private static Worn of(ServerPlayer p) { return WORN.computeIfAbsent(p, x -> new Worn()); }

    static final BossArmour.Trick BURY = new BossArmour.Trick("Each foe you defeat buries a blow:", "the next one on you does half.", "Three at most.") {
        @Override protected void beat(ServerPlayer p, ServerLevel w, LivingEntity foe) { Worn t = of(p); if (t.graves < 3) { t.graves++; w.sendParticles(ParticleTypes.SOUL, p.getX(), p.getY() + 1, p.getZ(), 6, .3, .5, .3, .02); } }
        @Override protected float hurt(ServerPlayer p, ServerLevel w, DamageSource source, float amount) { Worn t = of(p); if (t.graves == 0 || source.getEntity() == null) return amount; t.graves--; w.playSound(null, p.blockPosition(), SoundEvents.SHOVEL_FLATTEN.value(), SoundSource.PLAYERS, 1, .7f); return amount * .5f; }
    };
    static final BossArmour.Trick COPY = new BossArmour.Trick("Full hits do 20% more", "to whoever struck you last.") {
        @Override protected float hit(ServerPlayer p, ServerLevel w, LivingEntity foe, float amount, boolean full) { return full && p.getLastHurtByMob() == foe ? amount * 1.2f : amount; }
    };
    static final BossArmour.Trick SAFE = new BossArmour.Trick("No single blow can take more", "than 30% of your health.") {
        @Override protected float hurt(ServerPlayer p, ServerLevel w, DamageSource source, float amount) { return Math.min(amount, p.getMaxHealth() * .3f); }
    };
    static final BossArmour.Trick COURT = new BossArmour.Trick("Full hits do 5% more for every foe", "within 8 blocks, up to 25%.") {
        @Override protected float hit(ServerPlayer p, ServerLevel w, LivingEntity foe, float amount, boolean full) { return full ? amount * (1 + .05f * Math.min(5, HighGear.foes(p, p.position(), 8).size())) : amount; }
    };
    static final BossArmour.Trick DRUM = new BossArmour.Trick("Full hits do 20% more", "while your feet are off the ground.") {
        @Override protected float hit(ServerPlayer p, ServerLevel w, LivingEntity foe, float amount, boolean full) { return full && !p.onGround() && !p.isInWater() ? amount * 1.2f : amount; }
    };
    static final BossArmour.Trick HEIGHT = new BossArmour.Trick("Full hits do 1% more for every 10 blocks", "you stand above the sea, up to 20%.") {
        @Override protected float hit(ServerPlayer p, ServerLevel w, LivingEntity foe, float amount, boolean full) { return full ? amount * (1 + .01f * Math.clamp((p.getBlockY() - w.getSeaLevel()) / 10, 0, 20)) : amount; }
    };
    static final BossArmour.Trick LAMP = new BossArmour.Trick("Near a lamp or a fire you heal", "half a heart every 3 seconds.") {
        @Override protected void worn(ServerPlayer p, ServerLevel w) { if (p.tickCount % 60 == 0 && p.getHealth() < p.getMaxHealth() && w.getBrightness(LightLayer.BLOCK, p.blockPosition()) >= 10) { p.heal(1); w.sendParticles(ParticleTypes.WAX_ON, p.getX(), p.getY() + 1, p.getZ(), 4, .4, .6, .4, 0); } }
    };
    static final BossArmour.Trick CLOUD = new BossArmour.Trick("After 10 seconds without a blow", "a cloud gives you 3 extra hearts.") {
        @Override protected void worn(ServerPlayer p, ServerLevel w) {
            Worn t = of(p); float now = p.getHealth() + p.getAbsorptionAmount(); t.still = now < t.seen - .01f ? 0 : t.still + 1; t.seen = now;
            if (t.still >= 20 && p.getAbsorptionAmount() < 6) { p.addEffect(new MobEffectInstance(MobEffects.ABSORPTION, 1200, 1, false, false)); p.setAbsorptionAmount(6); t.seen = p.getHealth() + 6; w.sendParticles(ParticleTypes.CLOUD, p.getX(), p.getY() + 1, p.getZ(), 12, .5, .6, .5, .01); }
        }
    };
    static final BossArmour.Trick QUIET = new BossArmour.Trick("Monsters lose track of you", "from 8 blocks away.") {
        @Override protected void worn(ServerPlayer p, ServerLevel w) { for (Mob m : w.getEntitiesOfClass(Mob.class, p.getBoundingBox().inflate(40), m -> m.getTarget() == p && !Bosses.is(m) && m.getMaxHealth() < 150 && m.distanceTo(p) > 8)) { m.setTarget(null); m.setLastHurtByMob(null); } }
    };
    static final BossArmour.Trick DASH = new BossArmour.Trick("Sprint for 3 seconds and you", "run 40% faster, until you stop.") {
        @Override protected void worn(ServerPlayer p, ServerLevel w) { Worn t = of(p); t.dash = p.isSprinting() ? t.dash + 1 : 0; if (t.dash >= 6) { p.addEffect(new MobEffectInstance(MobEffects.SPEED, 15, 1, false, false)); w.sendParticles(ParticleTypes.FLAME, p.getX(), p.getY() + .1, p.getZ(), 3, .2, .05, .2, .01); } }
    };
    static final BossArmour.Trick POST = new BossArmour.Trick("Poison, slowness and weakness", "are returned within half a second.") {
        @Override protected void worn(ServerPlayer p, ServerLevel w) { p.removeEffect(MobEffects.POISON); p.removeEffect(MobEffects.SLOWNESS); p.removeEffect(MobEffects.WEAKNESS); }
    };
    static final BossArmour.Trick LATER = new BossArmour.Trick("Half of every blow comes later, over", "5 seconds, and that half can't kill you.") {
        @Override protected float hurt(ServerPlayer p, ServerLevel w, DamageSource source, float amount) { if (amount >= 1000) return amount; of(p).owed += amount * .5f; return amount * .5f; }
        @Override protected void worn(ServerPlayer p, ServerLevel w) {
            Worn t = of(p); if (t.owed <= 0) return; float now = Math.min(t.owed, Math.max(.5f, p.getMaxHealth() * .02f + t.owed * .1f)); t.owed = p.isAlive() ? t.owed - now : 0;
            if (p.isAlive()) { p.setHealth(Math.max(Math.min(1, p.getHealth()), p.getHealth() - now)); w.sendParticles(ParticleTypes.WHITE_ASH, p.getX(), p.getY() + 1, p.getZ(), 6, .3, .5, .3, 0); }
        }
    };
    static final BossArmour.Trick TAIL = new BossArmour.Trick("Once a minute, a blow of 3 hearts or", "more only gets your tail.") {
        @Override protected float hurt(ServerPlayer p, ServerLevel w, DamageSource source, float amount) {
            Worn t = of(p); if (amount < 6 || amount >= 1000 || t.tail > p.tickCount) return amount; t.tail = p.tickCount + 1200;
            w.playSound(null, p.blockPosition(), SoundEvents.SLIME_BLOCK_BREAK, SoundSource.PLAYERS, 1.5f, 1.3f); w.sendParticles(ParticleTypes.ITEM_SLIME, p.getX(), p.getY() + .6, p.getZ(), 30, .3, .3, .3, .1); return 0;
        }
        @Override protected void worn(ServerPlayer p, ServerLevel w) { Worn t = of(p); if (t.tail - p.tickCount > 1200) t.tail = 0; }   // somebody who died starts counting again
    };
    static final BossArmour.Trick STARS = new BossArmour.Trick("With every fourth full hit a star falls", "and does 60% of it to foes within 3 blocks.") {
        @Override protected float hit(ServerPlayer p, ServerLevel w, LivingEntity foe, float amount, boolean full) {
            if (!full || ++of(p).hits % 4 != 0) return amount;
            HighGear.star(w, foe.position()); for (LivingEntity e : HighGear.foes(p, foe.position(), 3)) if (e != foe) HighGear.extra(p, w, e, amount * .6f, eternia.power.Element.LIGHT); return amount * 1.6f;
        }
    };
    static final BossArmour.Trick BOOKMARK = new BossArmour.Trick("When a blow would leave you below 30% health,", "you first get back what you had 6 seconds", "ago. Once every 2 minutes.") {
        @Override protected float hurt(ServerPlayer p, ServerLevel w, DamageSource source, float amount) {
            Worn t = of(p); if (amount >= 1000 || t.mark > p.tickCount || p.getHealth() - amount >= p.getMaxHealth() * .3f || t.pages.isEmpty() || t.pages.peek() <= p.getHealth() + 1) return amount;
            t.mark = p.tickCount + 2400; p.setHealth(Math.min(p.getMaxHealth(), t.pages.peek())); w.playSound(null, p.blockPosition(), SoundEvents.BOOK_PAGE_TURN, SoundSource.PLAYERS, 3, .7f); w.sendParticles(ParticleTypes.ENCHANT, p.getX(), p.getY() + 1.5, p.getZ(), 50, .5, .6, .5, .5); return amount;
        }
        @Override protected void worn(ServerPlayer p, ServerLevel w) { Worn t = of(p); if (t.mark - p.tickCount > 2400) { t.mark = 0; t.pages.clear(); } t.pages.add(p.getHealth()); while (t.pages.size() > 12) t.pages.poll(); }
    };
    static final BossArmour.Trick YANK = new BossArmour.Trick("Every 10 seconds, whoever strikes you", "by hand is yanked into the air.") {
        @Override protected float hurt(ServerPlayer p, ServerLevel w, DamageSource source, float amount) {
            Worn t = of(p); if (t.yank - p.tickCount > 200) t.yank = 0; if (t.yank > p.tickCount || !(source.getEntity() instanceof LivingEntity foe) || source.getDirectEntity() != foe || foe == p || Bosses.is(foe)) return amount;
            t.yank = p.tickCount + 200; foe.setDeltaMovement(0, 1, 0); foe.needsSync = true; if (foe instanceof ServerPlayer o) o.connection.send(new net.minecraft.network.protocol.game.ClientboundSetEntityMotionPacket(o)); eternia.vfx.SpellFx.spawn(w, foe.position().add(0, 10, 0), eternia.vfx.SpellFx.CORD, 0xff8fb4, .1f, 14, new net.minecraft.world.phys.Vec3(0, -1, 0), 10, Vfx.Theme.PHYSICAL); return amount;
        }
    };
    static final BossArmour.Trick LUCKY = new BossArmour.Trick("15% of your full hits are lucky", "and do 60% more.") {
        @Override protected float hit(ServerPlayer p, ServerLevel w, LivingEntity foe, float amount, boolean full) {
            if (!full || p.getRandom().nextInt(100) >= 15) return amount; w.playSound(null, p.blockPosition(), SoundEvents.EXPERIENCE_ORB_PICKUP, SoundSource.PLAYERS, 1, .8f); w.sendParticles(ParticleTypes.HAPPY_VILLAGER, foe.getX(), foe.getY(.7), foe.getZ(), 10, .4, .4, .4, 0); return amount * 1.6f;
        }
    };
    static final BossArmour.Trick MELT = new BossArmour.Trick("Fire and lava do 80% less to you, and", "whoever strikes you by hand burns.") {
        @Override protected float hurt(ServerPlayer p, ServerLevel w, DamageSource source, float amount) {
            if (source.is(net.minecraft.tags.DamageTypeTags.IS_FIRE)) return amount * .2f; if (source.getEntity() instanceof LivingEntity foe && source.getDirectEntity() == foe && foe != p) foe.igniteForSeconds(4); return amount;
        }
    };
    static final BossArmour.Trick DISMISS = new BossArmour.Trick("Every sixth blow on you is thrown out", "of court: it does nothing.") {
        @Override protected float hurt(ServerPlayer p, ServerLevel w, DamageSource source, float amount) {
            if (source.getEntity() == null || source.getEntity() == p || amount < .5f || amount >= 1000) return amount; Worn t = of(p); if (++t.blows < 6) return amount;
            t.blows = 0; w.playSound(null, p.blockPosition(), SoundEvents.ANVIL_LAND, SoundSource.PLAYERS, .8f, 1.5f); w.sendParticles(ParticleTypes.ENCHANTED_HIT, p.getX(), p.getY() + 1, p.getZ(), 20, .4, .6, .4, .1); return 0;
        }
    };
    static final BossArmour.Trick FLOAT = new BossArmour.Trick("Falls never hurt you. Above half your", "health your full hits do 15% more.") {
        @Override protected float hurt(ServerPlayer p, ServerLevel w, DamageSource source, float amount) { return source.is(net.minecraft.tags.DamageTypeTags.IS_FALL) ? 0 : amount; }
        @Override protected float hit(ServerPlayer p, ServerLevel w, LivingEntity foe, float amount, boolean full) { return full && p.getHealth() > p.getMaxHealth() * .5f ? amount * 1.15f : amount; }
    };
    static final BossArmour.Trick FOUNDER = new BossArmour.Trick("Every foe within 8 blocks pays:", "4% less damage to you, up to 24%.") {
        @Override protected float hurt(ServerPlayer p, ServerLevel w, DamageSource source, float amount) { return source.getEntity() == null || amount >= 1000 ? amount : amount * (1 - .04f * Math.min(6, HighGear.foes(p, p.position(), 8).size())); }
    };
    static final BossArmour.Trick CROWNED = new BossArmour.Trick("Nobody touches the king: after 6 seconds", "without a blow your full hits do 25% more.") {
        @Override protected float hurt(ServerPlayer p, ServerLevel w, DamageSource source, float amount) { if (source.getEntity() != null && source.getEntity() != p) of(p).touched = p.tickCount + 120; return amount; }
        @Override protected float hit(ServerPlayer p, ServerLevel w, LivingEntity foe, float amount, boolean full) { Worn t = of(p); if (t.touched - p.tickCount > 120) t.touched = 0; if (!full || t.touched > p.tickCount) return amount; w.sendParticles(ParticleTypes.ELECTRIC_SPARK, foe.getX(), foe.getY(.7), foe.getZ(), 10, .3, .4, .3, .2); return amount * 1.25f; }
    };
}
