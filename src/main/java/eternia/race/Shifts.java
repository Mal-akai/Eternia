package eternia.race;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.core.Holder;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;

/**
 * Stats taken, lent or copied for a while. One shift of each name fits on a creature, so casting again renews it instead
 * of piling up. Nothing here is saved: a world that restarts gives everyone their own body back.
 */
final class Shifts {
    private Shifts() {}
    static final List<Holder<Attribute>> BODY = List.of(Attributes.MAX_HEALTH, Attributes.ATTACK_DAMAGE, Attributes.ARMOR);

    private record Shift(String name, LivingEntity who, List<Holder<Attribute>> stats, long until) {}
    private static final List<Shift> ACTIVE = new ArrayList<>();

    /** Adds these amounts to the creature's stats for some ticks. Stats it does not have are left out. */
    static void put(String name, LivingEntity who, int ticks, Map<Holder<Attribute>, Double> change) {
        end(name, who);
        float share = who.getHealth() / who.getMaxHealth();
        var used = new ArrayList<Holder<Attribute>>();
        change.forEach((stat, by) -> {
            var at = who.getAttribute(stat);
            if (at == null || by == 0) return;
            at.addOrUpdateTransientModifier(new AttributeModifier(Physiology.id("shift_" + name), by, AttributeModifier.Operation.ADD_VALUE));
            used.add(stat);
        });
        ACTIVE.add(new Shift(name, who, used, who.level().getGameTime() + ticks));
        share(who, share);
    }
    static boolean has(String name, LivingEntity who) { return ACTIVE.stream().anyMatch(s -> s.who == who && s.name.equals(name)); }
    /** Game ticks until it ends by itself; 0 without one. */
    static long left(String name, LivingEntity who) {
        for (var s : ACTIVE) if (s.who == who && s.name.equals(name)) return s.until - who.level().getGameTime();
        return 0;
    }
    static void end(String name, LivingEntity who) {
        for (var s : List.copyOf(ACTIVE)) if (s.who == who && s.name.equals(name)) { ACTIVE.remove(s); undo(s); }
    }
    /** Every shift on this creature that somebody else forced on it, for exorcism and barriers. */
    static int cleanse(LivingEntity who, List<String> names) {
        int n = 0;
        for (var s : List.copyOf(ACTIVE)) if (s.who == who && names.contains(s.name)) { ACTIVE.remove(s); undo(s); n++; }
        return n;
    }
    private static void undo(Shift s) {
        float share = s.who.getHealth() / s.who.getMaxHealth();
        for (var stat : s.stats) { var at = s.who.getAttribute(stat); if (at != null) at.removeModifier(Physiology.id("shift_" + s.name)); }
        if (s.who.isAlive()) share(s.who, share);
    }
    /** The same share of health as before, so a shift neither heals nor wounds. */
    private static void share(LivingEntity who, float share) { if (who.isAlive()) who.setHealth(Math.max(1, Math.min(1, share) * who.getMaxHealth())); }

    static void tick() {
        for (var s : List.copyOf(ACTIVE)) if (s.who.isRemoved() || !s.who.isAlive() || s.who.level().getGameTime() >= s.until) { ACTIVE.remove(s); undo(s); }
    }
    static void clear() { for (var s : List.copyOf(ACTIVE)) undo(s); ACTIVE.clear(); }

    /** This share of each of the creature's body stats, never more than {@code most(stat)} allows. */
    static Map<Holder<Attribute>, Double> share(LivingEntity who, double share, java.util.function.ToDoubleFunction<Holder<Attribute>> most) {
        var out = new HashMap<Holder<Attribute>, Double>();
        for (var stat : BODY) if (who.getAttribute(stat) != null) out.put(stat, Math.max(0, Math.min(who.getAttributeValue(stat) * share, most.applyAsDouble(stat))));
        return out;
    }
    static Map<Holder<Attribute>, Double> minus(Map<Holder<Attribute>, Double> m) { var out = new HashMap<Holder<Attribute>, Double>(); m.forEach((k, v) -> out.put(k, -v)); return out; }
}
