package eternia.unique;

import eternia.power.Vfx.Theme;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.NeoForgeMod;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;

/**
 * The Floor Is Water: a sea nobody can see. Lungs fill, fires die, arrows drift and people float, but no block gets
 * wet. Anything that breathes water, and most of the undead, has no breath to lose.
 */
final class Sea {
    private Sea() {}
    static final String ID = "path_breathe_transcendent";
    static final double RADIUS = 14;
    private static final Identifier SWIM = Identifier.fromNamespaceAndPath("eternia", "doggy_paddle");
    private static final net.minecraft.core.particles.DustParticleOptions WAVE = new net.minecraft.core.particles.DustParticleOptions(0x2f7fe8, 1.8f), FOAM = new net.minecraft.core.particles.DustParticleOptions(0x9fdcff, 1.4f);
    private static final Map<UUID, Laws.Mark> DROWNING = new HashMap<>();
    private static final Map<UUID, Long> SWIMMING = new HashMap<>();
    private static final class Tide {
        final ServerPlayer by; final ServerLevel level; final Vec3 at; final long until; final Map<UUID, Integer> under = new HashMap<>();
        Tide(ServerPlayer by, long until) { this.by = by; level = by.level(); at = by.position(); this.until = until; }
        boolean holds(LivingEntity e) { return e.level() == level && e.position().distanceToSqr(at) <= RADIUS * RADIUS; }
    }
    private static final List<Tide> TIDES = new ArrayList<>();

    static void skills(Map<String, Uniques.Skill> out) {
        out.put(ID + "_1", new Uniques.Skill(Theme.WATER, Sea::deepEnd));
        out.put(ID + "_2", new Uniques.Skill(Theme.WATER, Sea::paddle));
        out.put(ID + "_3", new Uniques.Skill(Theme.WATER, (p, power) -> undertow(p)));
        out.put(ID + "_4", new Uniques.Skill(Theme.WATER, (p, power) -> pressure(p)));
        out.put(ID + "_5", new Uniques.Skill(Theme.WATER, Sea::tide));
    }
    static boolean breathless(LivingEntity e) { return e.canBreatheUnderwater() || e.hasEffect(MobEffects.WATER_BREATHING); }
    static boolean under(LivingEntity e) { for (var t : TIDES) if (t.holds(e)) return true; return DROWNING.containsKey(e.getUUID()); }

    private static boolean deepEnd(ServerPlayer p, double power) {
        var t = Laws.foe(p, 20);
        if (t == null) return Uniques.refuse(p, "Look at the one to throw in");
        if (breathless(t)) return Uniques.refuse(p, Laws.name(t) + " has no breath to lose");
        DROWNING.put(t.getUUID(), new Laws.Mark(t, p, Uniques.now(p.level()) + Uniques.ticks(Uniques.boss(t) ? 5 : 10, power)));
        gulp(p, t); Laws.angers(p, t);
        return true;
    }
    private static void gulp(ServerPlayer by, LivingEntity t) {
        t.setAirSupply(0);
        Laws.hurt(by, t, 3); Uniques.effect(t, MobEffects.SLOWNESS, 30, 1);
        Laws.puff(t, ParticleTypes.SPLASH, 12);
    }
    private static boolean paddle(ServerPlayer p, double power) {
        SWIMMING.put(p.getUUID(), Uniques.now(p.level()) + Uniques.ticks(12, power));
        var fly = p.getAttribute(NeoForgeMod.CREATIVE_FLIGHT);
        if (fly != null) fly.addOrUpdateTransientModifier(new AttributeModifier(SWIM, 1, AttributeModifier.Operation.ADD_VALUE));
        p.getAbilities().flying = true; p.onUpdateAbilities();
        p.setDeltaMovement(p.getDeltaMovement().add(0, 0.4, 0)); eternia.progress.Abilities.launch(p);
        return true;
    }
    private static void dry(ServerPlayer p) {
        if (SWIMMING.remove(p.getUUID()) == null) return;
        var fly = p.getAttribute(NeoForgeMod.CREATIVE_FLIGHT);
        if (fly != null) fly.removeModifier(SWIM);
        if (!p.isCreative() && !p.isSpectator()) p.getAbilities().flying = false;
        p.onUpdateAbilities();
        if (p.isAlive()) Uniques.effect(p, MobEffects.SLOW_FALLING, 100, 0);
    }
    private static boolean undertow(ServerPlayer p) {
        var foes = Laws.foes(p, RADIUS);
        if (foes.isEmpty()) return Uniques.refuse(p, "Nobody here to drag under");
        for (var t : foes) {
            Laws.hurt(p, t, 8);
            var to = p.position().subtract(t.position()).multiply(1, 0, 1); double far = to.length();
            double pull = Math.min(1.8, 0.35 * Math.max(0, far - 2)) * (Uniques.boss(t) ? 0.3 : 1);
            if (far > 2.5) { to = to.normalize().scale(pull); t.setDeltaMovement(to.x, t.onGround() ? 0.2 : -0.6, to.z); Weight.moved(t); }
            Uniques.effect(t, MobEffects.SLOWNESS, 80, 1);
            Laws.puff(t, ParticleTypes.SPLASH, 12);
        }
        return true;
    }
    private static boolean pressure(ServerPlayer p) {
        var foes = Laws.foes(p, 10);
        if (foes.isEmpty()) return Uniques.refuse(p, "Nobody here to press on");
        for (var t : foes) { Laws.hurt(p, t, under(t) ? 24 : 14); Uniques.effect(t, MobEffects.MINING_FATIGUE, 100, 1); Laws.puff(t, ParticleTypes.SPLASH, 20); }
        return true;
    }
    private static boolean tide(ServerPlayer p, double power) {
        TIDES.removeIf(t -> t.by == p);
        TIDES.add(new Tide(p, Uniques.now(p.level()) + Uniques.ticks(18, power)));
        Laws.tell(p.level(), p.position(), RADIUS, "The floor is water! Hold your breath");
        return true;
    }

    static void tick() {
        DROWNING.values().removeIf(Laws.Mark::over);
        for (var d : List.copyOf(DROWNING.values())) if (d.who().tickCount % 20 == 0) gulp(d.by(), d.who());
        TIDES.removeIf(t -> t.by.isRemoved() || Uniques.now(t.level) >= t.until);
        for (var t : TIDES) flood(t);
    }
    private static void flood(Tide t) {
        for (var s : Laws.shots(t.level, t.at, RADIUS)) { s.setDeltaMovement(s.getDeltaMovement().scale(0.55)); s.needsSync = true; }
        long time = t.level.getGameTime();
        if (time % 5 == 0) {
            Laws.ring(t.level, t.at, RADIUS, WAVE); Laws.floor(t.level, t.at, RADIUS, WAVE, 50); Laws.floor(t.level, t.at, RADIUS, FOAM, 25);
            Laws.floor(t.level, t.at, RADIUS, ParticleTypes.SPLASH, 80);
            t.level.sendParticles(ParticleTypes.BUBBLE_POP, t.at.x, t.at.y + 1.5, t.at.z, 50, RADIUS * 0.45, 1, RADIUS * 0.45, 0.02);
            t.level.sendParticles(ParticleTypes.FALLING_WATER, t.at.x, t.at.y + 4, t.at.z, 60, RADIUS * 0.5, 2, RADIUS * 0.5, 0);
        }
        if (time % 20 == 0) soak(t);
    }
    /** Once a second for everyone in it: friends breathe it, foes have three seconds of air. */
    private static void soak(Tide t) {
        for (var e : Laws.around(t.level, t.at, RADIUS)) {
            e.clearFire();
            Uniques.effect(e, MobEffects.SLOW_FALLING, 30, 0);
            if (Laws.friend(t.by, e)) continue;
            Uniques.effect(e, MobEffects.SLOWNESS, 30, 1);
            if (e.isSensitiveToWater()) Laws.hurt(t.by, e, 3);
            if (breathless(e)) continue;
            int in = t.under.merge(e.getUUID(), 1, Integer::sum);
            e.setAirSupply(Math.max(0, e.getMaxAirSupply() * (3 - in) / 3));
            if (in > 3) Laws.hurt(t.by, e, 4);
        }
    }
    /** Launch test only: a second passes in every sea. */
    static void second() { for (var t : TIDES) soak(t); }
    static void tick(ServerPlayer p) {
        var until = SWIMMING.get(p.getUUID());
        if (until == null) return;
        if (!p.isAlive() || p.isSpectator() || Uniques.now(p.level()) >= until) { dry(p); return; }
        if (p.tickCount % 3 == 0) p.level().sendParticles(ParticleTypes.SPLASH, p.getX(), p.getY(), p.getZ(), 6, 0.3, 0.1, 0.3, 0);
    }
    /** In the sea nobody burns and nobody falls hard, whichever side they are on. */
    static void incoming(LivingIncomingDamageEvent e) {
        boolean fire = e.getSource().is(DamageTypeTags.IS_FIRE), fall = e.getSource().is(DamageTypeTags.IS_FALL);
        if (!fire && !fall) return;
        if (fall && SWIMMING.containsKey(e.getEntity().getUUID())) { e.setCanceled(true); return; }
        for (var t : TIDES) if (t.holds(e.getEntity())) { e.setCanceled(true); return; }
    }
    static void leave(ServerPlayer p) { dry(p); DROWNING.values().removeIf(d -> d.by() == p || d.who() == p); TIDES.removeIf(t -> t.by == p); }
    static void forgetAll() { DROWNING.clear(); SWIMMING.clear(); TIDES.clear(); }
}
