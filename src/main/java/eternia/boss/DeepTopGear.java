package eternia.boss;

import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import eternia.power.Vfx;

/** What the things left by the Web Developer, Head Count and Simon Glares do. Extra harm is a share of a hit, see {@link DeepestGear#part}. PROVISIONAL BALANCE. */
final class DeepTopGear {
    private DeepTopGear() {}
    private record Caught(ServerPlayer by, int until) {}
    private static final Map<LivingEntity, Caught> WEB = new WeakHashMap<>(); private static final Map<LivingEntity, Integer> HEADS = new WeakHashMap<>();

    static void register() {
        NeoForge.EVENT_BUS.addListener(EventPriority.LOWEST, (LivingIncomingDamageEvent e) -> {
            if (!(e.getSource().getEntity() instanceof ServerPlayer p) || p == e.getEntity() || !(p.level() instanceof ServerLevel w)) return; LivingEntity foe = e.getEntity();
            Caught c = WEB.get(foe); if (c != null && c.by == p && c.until > DeepGear.clock()) e.setAmount(e.getAmount() * 1.2f);
            if (!e.getSource().isDirect() || !e.getSource().is(net.minecraft.world.damagesource.DamageTypes.PLAYER_ATTACK) || HEADS.getOrDefault(p, 0) <= DeepGear.clock()) return; float bite = e.getAmount() * .3f;
            for (int i = 1; i < 3; i++) DeepGear.during(i * 5, () -> foe.isAlive() && p.isAlive() && foe.level() == p.level(), () -> eternia.progress.Might.exact(() -> { if (DeepGear.extra(p, w, foe, bite, null)) { w.sendParticles(ParticleTypes.CRIT, foe.getX(), foe.getY() + 1, foe.getZ(), 10, .3, .4, .3, .2); DeepGear.sound(w, foe, SoundEvents.EVOKER_FANGS_ATTACK, .8f, 1.3f); } }));
        });
        NeoForge.EVENT_BUS.addListener((LivingDeathEvent e) -> {
            WEB.remove(e.getEntity()); HEADS.remove(e.getEntity());
            if (e.getSource().isDirect() && e.getSource().getEntity() instanceof ServerPlayer p && p != e.getEntity() && p.isAlive() && DeepBosses.SEVERANCE_PACKAGE.is(p.getMainHandItem().typeHolder())) { p.heal(p.getMaxHealth() * .1f); p.level().sendParticles(ParticleTypes.HEART, p.getX(), p.getY() + 1.6, p.getZ(), 5, .4, .3, .4, 0); }
        });
    }

    // ---- Web Developer ----------------------------------------------------------------------------------------
    /** World Wide Web: everybody over there hangs in it. Bosses don't stop for it, but it costs them too. */
    static boolean web(ServerPlayer p, ServerLevel w, ItemStack stack) {
        LivingEntity to = BossItem.aim(p, 20); if (to == null) { DeepGear.tell(p, "Look at whoever should get stuck."); return false; } Vec3 at = to.position();
        for (int i = 0; i < 12; i++) for (double r = .5; r < 4.2; r += .5) { double g = i * Math.PI / 6; w.sendParticles(ParticleTypes.ITEM_COBWEB, at.x + Math.cos(g) * r, at.y + .3, at.z + Math.sin(g) * r, 1, .02, .02, .02, 0); }
        DeepGear.sound(w, to, SoundEvents.COBWEB_PLACE, 2, .6f);
        for (LivingEntity e : BossItem.foes(p, 26)) if (e.position().distanceTo(at) < 4) { WEB.put(e, new Caught(p, DeepGear.clock() + 120)); boolean player = e instanceof Player; e.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, player ? 30 : 60, player ? 2 : 6, false, true), p); if (!Bosses.is(e) && !player) e.setDeltaMovement(0, Math.min(0, e.getDeltaMovement().y), 0); } return true;
    }
    /** Stack Trace: the same one again and again. */
    static void stack(ServerPlayer p, ServerLevel w, LivingEntity foe, boolean full) {
        if (!full) return; var kept = p.getPersistentData(); int n = kept.getIntOr("eternia_trace_on", -1) == foe.getId() ? Math.min(5, kept.getIntOr("eternia_trace", 0) + 1) : 0; kept.putInt("eternia_trace_on", foe.getId()); kept.putInt("eternia_trace", n);
        if (n > 0 && DeepGear.extra(p, w, foe, DeepestGear.part(p, .08 * n), null)) { w.sendParticles(ParticleTypes.WAX_OFF, foe.getX(), foe.getY() + 1, foe.getZ(), 2 * n, .3, .5, .3, 1); DeepGear.sound(w, foe, SoundEvents.NOTE_BLOCK_BIT.value(), .7f, .6f + n * .2f); }
    }
    /** Hyperlink: click, and you are there. */
    static boolean link(ServerPlayer p, ServerLevel w, ItemStack stack) {
        Vec3 eye = p.getEyePosition(); var hit = w.clip(new ClipContext(eye, eye.add(p.getLookAngle().scale(24)), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, p)); if (hit.getType() == HitResult.Type.MISS) { DeepGear.tell(p, "Look at a block within 24 blocks."); return false; }
        Vec3 to = hit.getLocation(); p.stopRiding(); DeepGear.sound(w, p, SoundEvents.CROSSBOW_SHOOT, 1, 1.4f); for (double d = 1; d < to.distanceTo(eye); d += .5) { Vec3 q = eye.add(0, -.4, 0).lerp(to, d / to.distanceTo(eye)); w.sendParticles(ParticleTypes.ITEM_COBWEB, q.x, q.y, q.z, 1, 0, 0, 0, 0); }
        DeepGear.during(40, () -> {
            p.resetFallDistance(); Vec3 d = to.subtract(p.getEyePosition()); if (!p.isAlive() || p.level() != w || p.isShiftKeyDown()) return false; if (d.length() < 2) { p.setDeltaMovement(Vec3.ZERO); Boss.shove(p, new Vec3(0, .45, 0)); return false; }
            p.setDeltaMovement(Vec3.ZERO); Boss.shove(p, d.normalize().scale(Math.min(1.3, d.length() * .35)).add(0, .06, 0)); return true;
        }, () -> {}); return true;
    }

    // ---- Head Count -------------------------------------------------------------------------------------------
    /** Three Heads Are Better: two more bite after every blow. */
    static boolean heads(ServerPlayer p, ServerLevel w, ItemStack stack) { HEADS.put(p, DeepGear.clock() + 160); DeepGear.sound(w, p, SoundEvents.ENDER_DRAGON_GROWL, .6f, 1.5f); w.sendParticles(ParticleTypes.HAPPY_VILLAGER, p.getX(), p.getY() + 1.6, p.getZ(), 20, .6, .4, .6, 0); return true; }
    /** Severance Package: best while they still feel fine. */
    static void behead(ServerPlayer p, ServerLevel w, LivingEntity foe, boolean full) { if (full && foe.getHealth() > foe.getMaxHealth() * .75 && DeepGear.extra(p, w, foe, DeepestGear.part(p, .35), null)) { w.sendParticles(ParticleTypes.SWEEP_ATTACK, foe.getX(), foe.getEyeY(), foe.getZ(), 1, 0, 0, 0, 0); DeepGear.sound(w, foe, SoundEvents.PLAYER_ATTACK_CRIT, 1, .6f); } }

    // ---- Simon Glares -----------------------------------------------------------------------------------------
    /** Because I Said So: up. And down. */
    static boolean said(ServerPlayer p, ServerLevel w, ItemStack stack) {
        LivingEntity to = BossItem.aim(p, 16); if (to == null) { DeepGear.tell(p, "Look at whoever should jump."); return false; } boolean heavy = Bosses.is(to); if (!heavy) Boss.shove(to, new Vec3(0, to instanceof Player ? .8 : 1.1, 0));
        DeepGear.sound(w, to, SoundEvents.VILLAGER_NO, 1.5f, .6f); w.sendParticles(ParticleTypes.WITCH, to.getX(), to.getY() + .3, to.getZ(), 30, .5, .1, .5, .1);
        DeepGear.during(12, to::isAlive, () -> { if (!heavy) Boss.shove(to, new Vec3(0, -1.6, 0)); });
        DeepGear.during(17, () -> to.isAlive() && p.isAlive() && to.level() == w && p.level() == w, () -> { DeepGear.extra(p, w, to, DeepestGear.part(p, 1.2), null); DeepGear.sound(w, to, SoundEvents.MACE_SMASH_GROUND_HEAVY, 1.2f, .8f); w.sendParticles(ParticleTypes.POOF, to.getX(), to.getY() + .2, to.getZ(), 30, .8, .1, .8, .06); }); return true;
    }
    /** What Did I Say: once every five seconds it is not a request. */
    static void order(ServerPlayer p, ServerLevel w, LivingEntity foe, boolean full) {
        var kept = p.getPersistentData(); long now = w.getGameTime(); if (!full || kept.getLongOr("eternia_order", 0) > now) return; kept.putLong("eternia_order", now + 100);
        if (DeepGear.extra(p, w, foe, DeepestGear.part(p, .7), null)) { w.sendParticles(ParticleTypes.WITCH, foe.getX(), foe.getY() + 1.2, foe.getZ(), 24, .3, .5, .3, .2); DeepGear.sound(w, foe, SoundEvents.VILLAGER_YES, 1, .6f); }
    }
    /** Megaphone: no hiding from that. */
    static boolean shout(ServerPlayer p, ServerLevel w, ItemStack stack) {
        DeepGear.sound(w, p, SoundEvents.RAID_HORN.value(), 2, 1.4f); eternia.vfx.SpellFx.spawn(w, p.position().add(0, .2, 0), eternia.vfx.SpellFx.RING, 0xffd040, 16, 16, null, 0, Vfx.Theme.SOUND);
        for (LivingEntity e : BossItem.foes(p, 16)) { e.addEffect(new MobEffectInstance(MobEffects.GLOWING, 300, 0, false, false), p); e.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 160, 0, false, true), p); } return true;
    }
}
