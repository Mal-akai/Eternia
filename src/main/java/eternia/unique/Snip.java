package eternia.unique;

import eternia.power.Vfx.Theme;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.entity.living.MobEffectEvent;

/**
 * Snip Snip: scissors for ties instead of things: what someone hates, what keeps them healthy, what holds you. Every
 * tie grows back, and your own blow ties a creature's anger to you again.
 */
final class Snip {
    private Snip() {}
    static final String ID = "path_sever_mythic";
    /** Cut off from hating the cutter, and cut off from anything that helps. */
    private static final Map<UUID, Laws.Mark> ANGER = new HashMap<>(), HELP = new HashMap<>();
    /** Whom nothing bad sticks to. */
    private static final Map<UUID, Long> LOOSE = new HashMap<>();

    static void skills(Map<String, Uniques.Skill> out) {
        out.put(ID + "_1", new Uniques.Skill(Theme.PHYSICAL, Snip::snip));
        out.put(ID + "_2", new Uniques.Skill(Theme.PHYSICAL, Snip::looseEnds));
        out.put(ID + "_3", new Uniques.Skill(Theme.PHYSICAL, Snip::noStrings));
        out.put(ID + "_4", new Uniques.Skill(Theme.PHYSICAL, (p, power) -> cleanBreak(p)));
        out.put(ID + "_5", new Uniques.Skill(Theme.PHYSICAL, Snip::cutTies));
    }
    private static void cut(Map<UUID, Laws.Mark> tie, ServerPlayer p, LivingEntity t, double seconds, double power) {
        if (!t.isAlive()) return;
        tie.put(t.getUUID(), new Laws.Mark(t, p, Uniques.now(p.level()) + Uniques.ticks(Uniques.boss(t) ? seconds / 3 : seconds, power)));
        if (tie == ANGER && t instanceof Mob m) Uniques.forget(m);
        if (tie == HELP && !Uniques.boss(t)) for (var i : List.copyOf(t.getActiveEffects())) if (i.getEffect().value().getCategory() == MobEffectCategory.BENEFICIAL) t.removeEffect(i.getEffect());
        Laws.puff(t, ParticleTypes.SWEEP_ATTACK, 2);
        t.level().playSound(null, t.blockPosition(), SoundEvents.SHEARS_SNIP, SoundSource.PLAYERS, 1f, 1f);
    }
    static int ties(LivingEntity t) { return (ANGER.containsKey(t.getUUID()) ? 1 : 0) + (HELP.containsKey(t.getUUID()) ? 1 : 0); }

    private static boolean snip(ServerPlayer p, double power) {
        var t = Laws.foe(p, 16);
        if (t == null) return Uniques.refuse(p, "Look at the one who should forget you");
        Laws.hurt(p, t, 5);
        cut(ANGER, p, t, 10, power);
        return true;
    }
    private static boolean looseEnds(ServerPlayer p, double power) {
        for (var i : List.copyOf(p.getActiveEffects())) if (i.getEffect().value().getCategory() == MobEffectCategory.HARMFUL) p.removeEffect(i.getEffect());
        p.stopRiding(); p.clearFire();
        LOOSE.put(p.getUUID(), Uniques.now(p.level()) + Uniques.ticks(8, power));
        return true;
    }
    private static boolean noStrings(ServerPlayer p, double power) {
        var t = Laws.foe(p, 16);
        if (t == null) return Uniques.refuse(p, "Look at the one to cut off");
        Laws.hurt(p, t, 8);
        cut(HELP, p, t, 14, power);
        return true;
    }
    private static boolean cleanBreak(ServerPlayer p) {
        var t = Laws.foe(p, 16);
        if (t == null) return Uniques.refuse(p, "Look at the one to cut");
        Laws.hurt(p, t, 16 + 8 * ties(t));
        Laws.puff(t, ParticleTypes.SWEEP_ATTACK, 4);
        return true;
    }
    private static boolean cutTies(ServerPlayer p, double power) {
        var foes = Laws.foes(p, 10);
        if (foes.isEmpty()) return Uniques.refuse(p, "Nobody here to cut off");
        for (var t : foes) { Laws.hurt(p, t, 10); cut(HELP, p, t, 10, power); cut(ANGER, p, t, 10, power); }
        return true;
    }

    static boolean unknown(LivingEntity e, LivingEntity target) { var c = ANGER.get(e.getUUID()); return c != null && !c.over() && Laws.friend(c.by(), target); }
    static boolean unhealed(LivingEntity e) { var c = HELP.get(e.getUUID()); return c != null && !c.over(); }
    static boolean refuses(MobEffectEvent.Applicable e) {
        var kind = e.getEffectInstance().getEffect().value().getCategory(); var who = e.getEntity();
        return kind == MobEffectCategory.BENEFICIAL && unhealed(who) || kind == MobEffectCategory.HARMFUL && LOOSE.getOrDefault(who.getUUID(), 0L) > Uniques.now(who.level());
    }
    static void incoming(LivingIncomingDamageEvent e) { if (e.getSource().getEntity() instanceof LivingEntity by && unknown(by, e.getEntity())) e.setCanceled(true); }
    /** Your blow makes it remember you. */
    static void dealt(LivingDamageEvent.Post e) { var c = ANGER.get(e.getEntity().getUUID()); if (c != null && e.getSource().getEntity() == c.by()) ANGER.remove(c.who().getUUID()); }

    static void tick() { ANGER.values().removeIf(Laws.Mark::over); HELP.values().removeIf(Laws.Mark::over); }
    static void leave(ServerPlayer p) { ANGER.values().removeIf(c -> c.by() == p); HELP.values().removeIf(c -> c.by() == p || c.who() == p); LOOSE.remove(p.getUUID()); }
    static void forgetAll() { ANGER.clear(); HELP.clear(); LOOSE.clear(); }
}
