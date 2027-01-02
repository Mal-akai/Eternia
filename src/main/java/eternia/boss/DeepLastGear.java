package eternia.boss;

import eternia.power.Element;
import eternia.vfx.SpellFx;
import java.util.HashSet;
import java.util.Map;
import java.util.UUID;
import java.util.WeakHashMap;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import eternia.power.Vfx;

/** What the things left by the Lost Train of Thought, Piggy Bankrupt and White Dwarf do. Extra harm is a share of a hit, see {@link DeepestGear#part}. PROVISIONAL BALANCE. */
final class DeepLastGear {
    private DeepLastGear() {}
    static final int SAVES = 20; private static final Map<Player, Integer> RAN = new WeakHashMap<>();

    static void register() {
        NeoForge.EVENT_BUS.addListener((PlayerTickEvent.Post e) -> { if (e.getEntity() instanceof ServerPlayer p && p.isSprinting()) RAN.put(p, DeepGear.clock()); });
        NeoForge.EVENT_BUS.addListener((LivingDamageEvent.Post e) -> {
            if (!(e.getSource().getEntity() instanceof ServerPlayer p) || p == e.getEntity() || !e.getSource().is(net.minecraft.world.damagesource.DamageTypes.PLAYER_ATTACK)) return;
            for (int i = 0; i < p.getInventory().getContainerSize(); i++) { ItemStack s = p.getInventory().getItem(i); if (s.is(DeepBosses.SAVINGS_ACCOUNT.get())) { if (coins(s) < SAVES) coins(s, coins(s) + 1); break; } }
        });
    }

    // ---- Lost Train of Thought --------------------------------------------------------------------------------
    /** One-Track Mind: straight on, whoever stands there. */
    static boolean track(ServerPlayer p, ServerLevel w, ItemStack stack) {
        Vec3 way = Vec3.directionFromRotation(0, p.getYRot()); var hit = new HashSet<UUID>(); p.stopRiding(); DeepGear.sound(w, p, SoundEvents.GHAST_WARN, 1, .6f);
        DeepGear.during(9, () -> {
            if (!p.isAlive() || p.level() != w || p.isShiftKeyDown()) return false; p.setDeltaMovement(0, Math.min(0, p.getDeltaMovement().y), 0); Boss.shove(p, way.scale(1.35)); p.resetFallDistance(); w.sendParticles(ParticleTypes.SOUL_FIRE_FLAME, p.getX(), p.getY() + .2, p.getZ(), 6, .3, .1, .3, .02);
            for (LivingEntity e : BossItem.foes(p, 4)) if (e.getBoundingBox().intersects(p.getBoundingBox().inflate(1.1, .4, 1.1)) && hit.add(e.getUUID())) { DeepGear.extra(p, w, e, DeepestGear.part(p, 1.2), null); if (!Bosses.is(e)) Boss.shove(e, way.yRot((float) Math.PI / 2).scale(.5).add(0, .35, 0)); DeepGear.sound(w, e, SoundEvents.ANVIL_LAND, .7f, 1.2f); } return true;
        }, () -> { p.setDeltaMovement(Vec3.ZERO); Boss.shove(p, way.scale(.2)); }); return true;
    }
    /** Derailer: with a run-up. */
    static void derail(ServerPlayer p, ServerLevel w, LivingEntity foe, boolean full) {
        if (!full || DeepGear.clock() - RAN.getOrDefault(p, -100) > 12 || !DeepGear.extra(p, w, foe, DeepestGear.part(p, .45), null)) return;
        if (!Bosses.is(foe)) Boss.shove(foe, foe.position().subtract(p.position()).multiply(1, 0, 1).normalize().scale(.7).add(0, .2, 0)); w.sendParticles(ParticleTypes.CAMPFIRE_COSY_SMOKE, foe.getX(), foe.getY() + 1, foe.getZ(), 6, .2, .2, .2, .02); DeepGear.sound(w, foe, SoundEvents.ANVIL_LAND, .8f, .9f);
    }
    static void ran(ServerPlayer p) { RAN.put(p, DeepGear.clock()); }
    /** All Aboard: for everybody who is not a foe. */
    static boolean aboard(ServerPlayer p, ServerLevel w, ItemStack stack) {
        DeepGear.sound(w, p, SoundEvents.BELL_BLOCK, 2, 1.1f); SpellFx.spawn(w, p.position().add(0, .2, 0), SpellFx.RING, 0x90f4ff, 12, 12, null, 0, Vfx.Theme.SOUND);
        for (ServerPlayer o : w.players()) if (o == p || o.distanceTo(p) < 12 && o.isAlive() && !o.isSpectator() && o.getLastHurtByMob() != p && p.getLastHurtByMob() != o) { o.addEffect(new MobEffectInstance(MobEffects.SPEED, 300, 1, false, true)); o.addEffect(new MobEffectInstance(MobEffects.JUMP_BOOST, 300, 0, false, true)); } return true;
    }

    // ---- Piggy Bankrupt ---------------------------------------------------------------------------------------
    static int coins(ItemStack s) { return s.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag().getIntOr("coins", 0); }
    private static void coins(ItemStack s, int n) { CustomData.update(DataComponents.CUSTOM_DATA, s, t -> t.putInt("coins", n)); }
    /** Savings Account: it all comes back, with the hearts on it. */
    static boolean withdraw(ServerPlayer p, ServerLevel w, ItemStack stack) {
        int n = coins(stack); if (n == 0) { DeepGear.tell(p, "It is empty. Each hit saves a coin."); return false; } if (p.getHealth() >= p.getMaxHealth()) { DeepGear.tell(p, "You are not hurt. Keep saving."); return false; }
        p.heal(p.getMaxHealth() * .02f * n); coins(stack, 0); w.sendParticles(ParticleTypes.WAX_ON, p.getX(), p.getY() + 1, p.getZ(), 2 * n, .4, .6, .4, 1); DeepGear.sound(w, p, SoundEvents.PLAYER_LEVELUP, 1, 1.4f); return true;
    }
    /** Jackpot: one in six. */
    static void jackpot(ServerPlayer p, ServerLevel w, LivingEntity foe, boolean full) { if (full && p.getRandom().nextInt(6) == 0 && DeepGear.extra(p, w, foe, DeepestGear.part(p, 1.5), null)) { w.sendParticles(ParticleTypes.WAX_ON, foe.getX(), foe.getY() + 1.2, foe.getZ(), 40, .5, .6, .5, 2); DeepGear.sound(w, foe, SoundEvents.PLAYER_LEVELUP, .9f, 1.7f); } }

    // ---- White Dwarf ------------------------------------------------------------------------------------------
    /** Centre of Attention: two seconds of everybody falling toward one of them. */
    static boolean centre(ServerPlayer p, ServerLevel w, ItemStack stack) {
        LivingEntity first = BossItem.aim(p, 20); if (first == null) { DeepGear.tell(p, "Look at whoever everything should fall toward."); return false; } Vec3[] at = {first.position()}; DeepGear.sound(w, first, SoundEvents.PORTAL_TRIGGER, .6f, 1.6f);
        DeepGear.during(40, () -> {
            if (!p.isAlive() || p.level() != w) return false; if (first.isAlive() && first.level() == w) at[0] = first.position(); w.sendParticles(ParticleTypes.REVERSE_PORTAL, at[0].x, at[0].y + 1, at[0].z, 10, 1.4, .8, 1.4, .05);
            for (LivingEntity e : BossItem.foes(p, 30)) { Vec3 d = at[0].subtract(e.position()); double far = d.length(); if (e != first && !Bosses.is(e) && !(e instanceof Prop) && far < 8 && far > 1.2) Boss.shove(e, d.normalize().scale(e instanceof Player ? .05 : .14)); } return true;
        }, () -> { w.sendParticles(ParticleTypes.EXPLOSION, at[0].x, at[0].y + 1, at[0].z, 5, 1, .5, 1, 0); DeepGear.sound(w, p, SoundEvents.GENERIC_EXPLODE.value(), 1.2f, .7f); for (LivingEntity e : BossItem.foes(p, 32)) if (e.position().distanceToSqr(at[0]) < 12.3) DeepGear.extra(p, w, e, DeepestGear.part(p, 1.3), Element.SPACE); }); return true;
    }
    /** Heavy Metal: so heavy that the others fall into it. */
    static void weigh(ServerPlayer p, ServerLevel w, LivingEntity foe, boolean full) {
        if (!full) return; for (LivingEntity e : BossItem.foes(p, 10)) if (e != foe && !(e instanceof Prop) && e.distanceTo(foe) < 5 && DeepGear.extra(p, w, e, DeepestGear.part(p, .35), null) && !Bosses.is(e)) Boss.shove(e, foe.position().subtract(e.position()).multiply(1, 0, 1).scale(.16).add(0, .12, 0));
        w.sendParticles(ParticleTypes.REVERSE_PORTAL, foe.getX(), foe.getY() + .6, foe.getZ(), 16, .8, .3, .8, .03);
    }
    /** Pocket Moon: a sixth of your weight. */
    static boolean moon(ServerPlayer p, ServerLevel w, ItemStack stack) { p.addEffect(new MobEffectInstance(MobEffects.JUMP_BOOST, 240, 3, false, true)); p.addEffect(new MobEffectInstance(MobEffects.SLOW_FALLING, 280, 0, false, true)); DeepGear.sound(w, p, SoundEvents.BEACON_ACTIVATE, .8f, 1.8f); w.sendParticles(ParticleTypes.END_ROD, p.getX(), p.getY() + .3, p.getZ(), 24, .5, .2, .5, .05); return true; }
}
