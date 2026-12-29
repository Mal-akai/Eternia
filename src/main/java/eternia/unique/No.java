package eternia.unique;

import eternia.power.Vfx.Theme;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.entity.living.MobEffectEvent;

/**
 * Absolutely Not: things don't happen because you said no. It only works close by, and each no leaves your body
 * refusing too: nothing heals you for a few seconds.
 */
final class No {
    private No() {}
    static final String ID = "path_guard_transcendent";
    static final double RADIUS = 12;
    static final int HOARSE = 100;
    /** Until when: the next blow is refused, shots fall, nothing heals the speaker. */
    private static final Map<UUID, Long> WAITING = new HashMap<>(), HEALLESS = new HashMap<>();
    private record Shotless(ServerPlayer by, long until) {}
    private static final Map<UUID, Shotless> NOPE = new HashMap<>();
    private record Harm(float amount, long at) {}
    private static final Map<UUID, List<Harm>> HARM = new HashMap<>();
    private static final Map<UUID, Laws.Mark> MUTED = new HashMap<>();
    /** Nothing changes for anyone in here. */
    private record Zone(ServerPlayer by, ServerLevel level, Vec3 at, long until) { boolean holds(LivingEntity e) { return e.level() == level && e.position().distanceToSqr(at) <= RADIUS * RADIUS; } }
    private static final List<Zone> ZONES = new ArrayList<>();

    static void skills(Map<String, Uniques.Skill> out) {
        out.put(ID + "_1", new Uniques.Skill(Theme.LIGHT, (p, power) -> { WAITING.put(p.getUUID(), Uniques.now(p.level()) + Uniques.ticks(5, power)); return said(p, "No."); }));
        out.put(ID + "_2", new Uniques.Skill(Theme.LIGHT, (p, power) -> { NOPE.put(p.getUUID(), new Shotless(p, Uniques.now(p.level()) + Uniques.ticks(10, power))); for (var s : Laws.shots(p.level(), p.position(), RADIUS)) Laws.drop(s); return said(p, "Nope."); }));
        out.put(ID + "_3", new Uniques.Skill(Theme.LIGHT, (p, power) -> youDidnt(p)));
        out.put(ID + "_4", new Uniques.Skill(Theme.LIGHT, No::notYou));
        out.put(ID + "_5", new Uniques.Skill(Theme.LIGHT, No::noMeansNo));
    }
    private static boolean said(ServerPlayer p, String text) { HEALLESS.put(p.getUUID(), Uniques.now(p.level()) + HOARSE); Uniques.say(p, text); return true; }

    private static boolean youDidnt(ServerPlayer p) {
        long now = Uniques.now(p.level());
        float all = 0;
        for (var h : HARM.getOrDefault(p.getUUID(), List.of())) if (now - h.at <= 120) all += h.amount;
        if (all <= 0) return Uniques.refuse(p, "Nothing has hurt you in the last few seconds");
        HARM.remove(p.getUUID());
        p.setHealth(Math.min(p.getMaxHealth(), p.getHealth() + all)); p.clearFire();
        return said(p, "No, you didn't.");
    }
    private static boolean notYou(ServerPlayer p, double power) {
        var t = Laws.foe(p, RADIUS);
        if (t == null) return Uniques.refuse(p, "Look at the one who isn't allowed");
        MUTED.put(t.getUUID(), new Laws.Mark(t, p, Uniques.now(p.level()) + Uniques.ticks(Uniques.boss(t) ? 3 : 8, power)));
        if (t instanceof Mob m) Uniques.forget(m);
        if (t instanceof ServerPlayer o) Uniques.say(o, "You are not allowed to do anything");
        return said(p, "Not you.");
    }
    private static boolean noMeansNo(ServerPlayer p, double power) {
        ZONES.removeIf(z -> z.by == p);
        ZONES.add(new Zone(p, p.level(), p.position(), Uniques.now(p.level()) + Uniques.ticks(8, power)));
        said(p, "");
        Laws.tell(p.level(), p.position(), RADIUS, "NO MEANS NO. Nothing can hurt, heal or change anyone here");
        return true;
    }

    private static boolean zoned(LivingEntity e) { for (var z : ZONES) if (z.holds(e)) return true; return false; }
    static boolean still(ServerLevel l, Vec3 at) { for (var z : ZONES) if (z.level == l && at.distanceToSqr(z.at) <= RADIUS * RADIUS) return true; return false; }
    static boolean muted(LivingEntity e) { var m = MUTED.get(e.getUUID()); return m != null && !m.over(); }
    static boolean unhealed(LivingEntity e) { return zoned(e) || HEALLESS.getOrDefault(e.getUUID(), 0L) > Uniques.now(e.level()); }
    static boolean refuses(MobEffectEvent.Applicable e) { return zoned(e.getEntity()) || e.getEffectSource() instanceof LivingEntity by && by != e.getEntity() && muted(by); }

    static void incoming(LivingIncomingDamageEvent e) {
        var who = e.getEntity(); var by = e.getSource().getEntity();
        if (zoned(who) || by instanceof LivingEntity b && b != who && muted(b)) { e.setCanceled(true); return; }
        if (!(who instanceof ServerPlayer p) || e.getAmount() <= 0 || p.damageCooldownTime > 10) return;
        var until = WAITING.get(p.getUUID());
        if (until == null) return;
        WAITING.remove(p.getUUID());
        if (until <= Uniques.now(p.level())) return;
        e.setCanceled(true); p.damageCooldownTime = 20;
        Laws.puff(p, ParticleTypes.END_ROD, 16);
        if (by instanceof LivingEntity b && b != p) {
            var away = b.position().subtract(p.position()).multiply(1, 0, 1);
            if (away.lengthSqr() > 1e-4) { away = away.normalize().scale(1.6); b.setDeltaMovement(away.x, 0.45, away.z); Weight.moved(b); }
            Uniques.effect(b, MobEffects.WEAKNESS, 100, 2);
        }
    }
    static void dealt(LivingDamageEvent.Post e) {
        if (!(e.getEntity() instanceof ServerPlayer p) || e.getHealthDamage() <= 0 || !Uniques.holds(p, ID)) return;
        var all = HARM.computeIfAbsent(p.getUUID(), k -> new ArrayList<>());
        all.add(new Harm(e.getHealthDamage(), Uniques.now(p.level())));
        if (all.size() > 60) all.removeFirst();
    }

    static void tick() {
        MUTED.values().removeIf(Laws.Mark::over);
        NOPE.values().removeIf(n -> n.by.isRemoved() || Uniques.now(n.by.level()) >= n.until);
        ZONES.removeIf(z -> z.by.isRemoved() || Uniques.now(z.level) >= z.until);
        for (var n : NOPE.values()) {
            for (var s : Laws.shots(n.by.level(), n.by.position(), RADIUS)) Laws.drop(s);
            if (n.by.tickCount % 10 == 0) Laws.ring(n.by.level(), n.by.position(), RADIUS, ParticleTypes.WAX_ON);
        }
        for (var z : ZONES) {
            for (var s : Laws.shots(z.level, z.at, RADIUS)) Laws.drop(s);
            if (z.level.getGameTime() % 10 == 0) { Laws.ring(z.level, z.at, RADIUS, ParticleTypes.END_ROD); Laws.floor(z.level, z.at, RADIUS, ParticleTypes.END_ROD, 10); }
        }
        for (var m : MUTED.values()) if (m.who().tickCount % 10 == 0) Laws.puff(m.who(), ParticleTypes.WAX_ON, 4);
    }
    /** The hoarse voice stays: leaving doesn't make it better. */
    static void leave(ServerPlayer p) { WAITING.remove(p.getUUID()); NOPE.remove(p.getUUID()); HARM.remove(p.getUUID()); MUTED.values().removeIf(m -> m.by() == p); ZONES.removeIf(z -> z.by == p); if (!p.isAlive()) HEALLESS.remove(p.getUUID()); }
    static void forgetAll() { WAITING.clear(); HEALLESS.clear(); NOPE.clear(); HARM.clear(); MUTED.clear(); ZONES.clear(); }
}
