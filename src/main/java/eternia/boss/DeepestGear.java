package eternia.boss;

import eternia.power.Element;
import eternia.vfx.SpellFx;
import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import eternia.power.Vfx;

/**
 * What the things left by the strongest bosses of the deep do: Hangover, Smelvin, Hot Potato, Deadline and Checkmate. Extra
 * harm is a share of what its owner's blows do, so it keeps up with them. PROVISIONAL BALANCE.
 */
final class DeepestGear {
    private DeepestGear() {}
    private static final class Debt { int until; float owed; }
    private static final Map<LivingEntity, Integer> HOT = new WeakHashMap<>(); private static final Map<LivingEntity, Debt> LATER = new WeakHashMap<>(); private static boolean paying;

    static void register() {
        NeoForge.EVENT_BUS.addListener(EventPriority.LOWEST, (LivingIncomingDamageEvent e) -> {
            if (e.getSource().isDirect() && e.getSource().getEntity() instanceof ServerPlayer p && p != e.getEntity() && e.getSource().is(net.minecraft.world.damagesource.DamageTypes.PLAYER_ATTACK) && HOT.getOrDefault(p, 0) > DeepGear.clock()) { e.setAmount(e.getAmount() * 1.3f); e.getEntity().igniteForSeconds(3); }
            if (paying || !(e.getEntity() instanceof ServerPlayer p) || e.getSource().is(DamageTypeTags.BYPASSES_INVULNERABILITY)) return;
            Debt d = LATER.get(p); if (d != null && d.until > DeepGear.clock()) { d.owed += e.getAmount(); e.setCanceled(true); p.level().sendParticles(ParticleTypes.WAX_OFF, p.getX(), p.getY() + 1, p.getZ(), 8, .3, .5, .3, .1); DeepGear.sound(p.level(), p, SoundEvents.NOTE_BLOCK_HAT.value(), 1, .7f); }
        });
        NeoForge.EVENT_BUS.addListener((LivingDeathEvent e) -> { LATER.remove(e.getEntity()); HOT.remove(e.getEntity()); });
    }
    /** So much of what this player's blows do. */
    static double part(ServerPlayer p, double share) { return p.getAttributeValue(Attributes.ATTACK_DAMAGE) * share; }

    // ---- Hangover ---------------------------------------------------------------------------------------------
    /** Hair of the Bat: straight up, and slowly down. */
    static boolean soar(ServerPlayer p, ServerLevel w, ItemStack stack) {
        p.setDeltaMovement(p.getDeltaMovement().x, 0, p.getDeltaMovement().z); Boss.shove(p, new Vec3(0, 1.25, 0)); p.resetFallDistance(); DeepGear.sound(w, p, SoundEvents.BAT_TAKEOFF, 1.5f, .6f); w.sendParticles(ParticleTypes.SQUID_INK, p.getX(), p.getY() + .4, p.getZ(), 24, .4, .1, .4, .05);
        DeepGear.during(12, p::isAlive, () -> p.addEffect(new MobEffectInstance(MobEffects.SLOW_FALLING, 120, 0, false, false))); return true;
    }
    /** Last Call: harder from the air. */
    static void drop(ServerPlayer p, ServerLevel w, LivingEntity foe, boolean full) { if (full && !p.onGround() && !p.isInWater() && DeepGear.extra(p, w, foe, part(p, .5), null)) { w.sendParticles(ParticleTypes.CRIT, foe.getX(), foe.getY() + 1.2, foe.getZ(), 16, .3, .4, .3, .2); DeepGear.sound(w, foe, SoundEvents.GLASS_BREAK, 1, .8f); } }
    /** One for the Road: a bottle for everybody over there. */
    static boolean round(ServerPlayer p, ServerLevel w, ItemStack stack) {
        LivingEntity to = BossItem.aim(p, 16); if (to == null) { DeepGear.tell(p, "Look at whoever gets the bottle."); return false; }
        DeepGear.sound(w, p, SoundEvents.SPLASH_POTION_THROW, 1, .7f); DeepGear.sound(w, to, SoundEvents.GLASS_BREAK, 1.5f, .8f); w.sendParticles(ParticleTypes.ITEM_SLIME, to.getX(), to.getY() + 1, to.getZ(), 40, 1, .6, 1, .1);
        for (LivingEntity e : BossItem.foes(p, 20)) if (e.distanceTo(to) < 3.5) { DeepGear.extra(p, w, e, 4, Element.EARTH); e.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 120, 0, false, true), p); e.addEffect(new MobEffectInstance(MobEffects.NAUSEA, 120, 0, false, true), p); } return true;
    }

    // ---- Smelvin ----------------------------------------------------------------------------------------------
    /** Strike While Hot: what you hold glows. */
    static boolean heat(ServerPlayer p, ServerLevel w, ItemStack stack) { HOT.put(p, DeepGear.clock() + 240); DeepGear.sound(w, p, SoundEvents.ANVIL_USE, 1, 1.2f); DeepGear.during(240, () -> { if (DeepGear.clock() % 5 == 0) w.sendParticles(ParticleTypes.FLAME, p.getX(), p.getY() + 1, p.getZ(), 3, .4, .3, .4, .01); return p.isAlive() && p.level() == w; }, () -> DeepGear.sound(w, p, SoundEvents.LAVA_EXTINGUISH, 1, 1)); return true; }
    /** Anvil Dropper: every fourth full hit, an anvil. */
    static void drops(ServerPlayer p, ServerLevel w, LivingEntity foe, boolean full) {
        if (!full) return; var kept = p.getPersistentData(); int n = kept.getIntOr("eternia_anvils", 0) + 1; kept.putInt("eternia_anvils", n % 4); if (n < 4) return; Vec3 at = foe.position();
        for (int i = 0; i < 6; i++) { double h = 5 - i; w.sendParticles(ParticleTypes.LARGE_SMOKE, at.x, at.y + h, at.z, 3, .2, .1, .2, 0); }
        for (LivingEntity e : BossItem.foes(p, 9)) if (e.distanceToSqr(at) < 9) DeepGear.extra(p, w, e, part(p, .8), null); DeepGear.sound(w, foe, SoundEvents.ANVIL_LAND, 1.2f, .7f); LandBosses.bits(w, at, net.minecraft.world.level.block.Blocks.ANVIL, 50, .8);
    }
    /** Pocket Forge: a quarter of what the thing in the other hand can take. */
    static boolean mend(ServerPlayer p, ServerLevel w, ItemStack stack) {
        ItemStack hand = p.getOffhandItem() == stack ? p.getMainHandItem() : p.getOffhandItem(); if (!hand.isDamaged()) { DeepGear.tell(p, "Hold something broken in your other hand."); return false; }
        hand.setDamageValue(Math.max(0, hand.getDamageValue() - Math.max(1, hand.getMaxDamage() / 4))); DeepGear.sound(w, p, SoundEvents.ANVIL_USE, .8f, 1.4f); w.sendParticles(ParticleTypes.LAVA, p.getX(), p.getY() + 1, p.getZ(), 8, .2, .2, .2, 0); return true;
    }

    // ---- Hot Potato -------------------------------------------------------------------------------------------
    /** Pass It On: it ticks on whoever you look at, and when they fall early it hops to the next. */
    static boolean pass(ServerPlayer p, ServerLevel w, ItemStack stack) {
        LivingEntity first = BossItem.aim(p, 16); if (first == null) { DeepGear.tell(p, "Look at whoever should have it."); return false; }
        LivingEntity[] has = {first}; DeepGear.sound(w, first, SoundEvents.TNT_PRIMED, 1.5f, 1.2f);
        DeepGear.during(80, () -> {
            if (!p.isAlive() || p.level() != w) return false;
            if (!has[0].isAlive() || has[0].level() != w) { LivingEntity was = has[0]; has[0] = BossItem.foes(p, 24).stream().filter(e -> e != was && !(e instanceof Prop) && e.distanceTo(was) < 8).min(java.util.Comparator.comparingDouble(e -> e.distanceToSqr(was))).orElse(null); if (has[0] == null) return false; DeepGear.sound(w, has[0], SoundEvents.SLIME_ATTACK, 1, .8f); }
            w.sendParticles(ParticleTypes.FLAME, has[0].getX(), has[0].getY() + has[0].getBbHeight() + .5, has[0].getZ(), 3, .12, .12, .12, .01); if (DeepGear.clock() % 10 == 0) DeepGear.sound(w, has[0], SoundEvents.NOTE_BLOCK_HAT.value(), 1, 1.2f); return true;
        }, () -> burst(p, w, has[0], 1.5)); return true;
    }
    static void burst(ServerPlayer p, ServerLevel w, LivingEntity at, double share) {
        w.sendParticles(ParticleTypes.EXPLOSION, at.getX(), at.getY() + 1, at.getZ(), 4, .6, .4, .6, 0); w.sendParticles(ParticleTypes.LAVA, at.getX(), at.getY() + 1, at.getZ(), 20, .6, .3, .6, 0); DeepGear.sound(w, at, SoundEvents.GENERIC_EXPLODE.value(), 1.4f, .9f); Vec3 middle = at.position();
        for (LivingEntity e : BossItem.foes(p, 32)) if (e.position().distanceToSqr(middle) < 10 && DeepGear.extra(p, w, e, Math.max(6, part(p, share)), Element.FIRE)) e.igniteForSeconds(3);
    }
    /** Masher: whoever burns is soft already. */
    static void mash(ServerPlayer p, ServerLevel w, LivingEntity foe, boolean full) { if (!full) return; if (foe.isOnFire() && DeepGear.extra(p, w, foe, part(p, .35), Element.FIRE)) { w.sendParticles(ParticleTypes.LAVA, foe.getX(), foe.getY() + 1, foe.getZ(), 8, .3, .3, .3, 0); DeepGear.sound(w, foe, SoundEvents.MAGMA_CUBE_SQUISH, 1, .8f); } foe.igniteForSeconds(4); }

    // ---- Deadline ---------------------------------------------------------------------------------------------
    /** Five More Minutes: for six seconds nothing hurts. Then the rest of the bill arrives. */
    static boolean postpone(ServerPlayer p, ServerLevel w, ItemStack stack) {
        Debt d = new Debt(); d.until = DeepGear.clock() + 120; LATER.put(p, d); DeepGear.sound(w, p, SoundEvents.BELL_BLOCK, 1, .6f);
        DeepGear.during(121, () -> p.isAlive() && LATER.get(p) == d, () -> { LATER.remove(p); if (d.owed <= 0) return; paying = true; try { p.damageCooldownTime = 0; p.hurtServer(p.level(), p.damageSources().magic(), d.owed * .5f); } finally { paying = false; } DeepGear.sound(p.level(), p, SoundEvents.BELL_BLOCK, 1.5f, 1.2f); }); return true;
    }
    /** Overtime: the less a foe has left, the more it does. */
    static void reap(ServerPlayer p, ServerLevel w, LivingEntity foe, boolean full) { double gone = 1 - foe.getHealth() / foe.getMaxHealth(); if (full && gone > .1 && DeepGear.extra(p, w, foe, part(p, .6 * gone), null)) w.sendParticles(ParticleTypes.SOUL, foe.getX(), foe.getY() + 1, foe.getZ(), (int) (2 + 8 * gone), .3, .4, .3, .02); }
    /** Snooze Button: not now. */
    static boolean snooze(ServerPlayer p, ServerLevel w, ItemStack stack) {
        DeepGear.sound(w, p, SoundEvents.BELL_BLOCK, 1.5f, 1.6f); SpellFx.spawn(w, p.position().add(0, .2, 0), SpellFx.RING, 0xffd060, 8, 12, null, 0, Vfx.Theme.SOUND);
        for (LivingEntity e : BossItem.foes(p, 8)) if (!Bosses.is(e)) { int ticks = e instanceof Player ? 30 : 70; e.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, ticks, e instanceof Player ? 2 : 6, false, true), p); if (e instanceof Mob m) { m.setTarget(null); m.getNavigation().stop(); } w.sendParticles(ParticleTypes.NOTE, e.getX(), e.getEyeY() + .6, e.getZ(), 3, .3, .2, .3, 1); } return true;
    }

    // ---- Checkmate --------------------------------------------------------------------------------------------
    /** Castling: you there, they here. A boss does not move for anybody, so you come up behind it. */
    static boolean castle(ServerPlayer p, ServerLevel w, ItemStack stack) {
        LivingEntity to = BossItem.aim(p, 24); if (to == null) { DeepGear.tell(p, "Look at whoever you want to trade places with."); return false; }
        Vec3 mine = p.position(), yours = to.position(); boolean heavy = Bosses.is(to) || to.getVehicle() != null; if (heavy) yours = yours.subtract(Vec3.directionFromRotation(0, to.getYRot()).scale(to.getBbWidth() * .5 + 1.2)); yours = new Vec3(yours.x, Place.floor(w, yours, 3, 4), yours.z);
        if (!w.noCollision(p, p.getBoundingBox().move(yours.subtract(mine)).deflate(.05).move(0, .06, 0))) { DeepGear.tell(p, "There is no room over there."); return false; }
        p.stopRiding(); if (!heavy) to.teleportTo(mine.x, mine.y, mine.z); p.teleportTo(yours.x, yours.y, yours.z); p.resetFallDistance(); for (Vec3 q : new Vec3[]{mine, yours}) w.sendParticles(ParticleTypes.REVERSE_PORTAL, q.x, q.y + 1, q.z, 40, .3, .6, .3, .1); DeepGear.sound(w, p, SoundEvents.ENDERMAN_TELEPORT, 1, .8f); return true;
    }
    /** Queen's Gambit: every third full hit goes out in all eight directions. */
    static void lines(ServerPlayer p, ServerLevel w, LivingEntity foe, boolean full) {
        if (!full) return; var kept = p.getPersistentData(); int n = kept.getIntOr("eternia_gambit", 0) + 1; kept.putInt("eternia_gambit", n % 3); if (n < 3) return; Vec3 from = p.position(); float turn = p.getYRot();
        for (int i = 0; i < 8; i++) { Vec3 d = Vec3.directionFromRotation(0, turn + i * 45); for (double r = 1; r < 6.5; r += .6) w.sendParticles(ParticleTypes.WITCH, from.x + d.x * r, from.y + .8, from.z + d.z * r, 1, .03, .03, .03, 0); }
        for (LivingEntity e : BossItem.foes(p, 7)) { Vec3 to = e.position().subtract(from).multiply(1, 0, 1); double a = Math.toDegrees(Math.atan2(to.z, to.x)) - 90 - turn, off = Math.abs(a - Math.round(a / 45) * 45); if (Math.sin(Math.toRadians(off)) * to.length() < .7 + e.getBbWidth() * .5) DeepGear.extra(p, w, e, part(p, .6), null); } DeepGear.sound(w, p, SoundEvents.AMETHYST_BLOCK_CHIME, 1.5f, .6f);
    }
    /** Promotion: for a short while you are the queen. */
    static boolean promote(ServerPlayer p, ServerLevel w, ItemStack stack) { p.heal(p.getMaxHealth() * .4f); p.addEffect(new MobEffectInstance(MobEffects.STRENGTH, 600, 1, false, true)); p.addEffect(new MobEffectInstance(MobEffects.SPEED, 600, 1, false, true)); DeepGear.sound(w, p, SoundEvents.PLAYER_LEVELUP, 1, .7f); w.sendParticles(ParticleTypes.WITCH, p.getX(), p.getY() + 1.2, p.getZ(), 40, .4, .7, .4, .1); return true; }
}
