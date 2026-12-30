package eternia.unique;

import eternia.power.Vfx.Theme;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;

/**
 * Even Stevens: there is only so much health in a place, and you decide who has it. Health is moved, never made and
 * never destroyed, so sharing can't kill anyone, and it works on the undead too. The mighty only part with a tenth.
 */
final class Even {
    private Even() {}
    static final String ID = "path_mend_transcendent";
    static final double RADIUS = 12;
    private record Chain(ServerPlayer by, List<LivingEntity> all, long until) {}
    private static final Map<UUID, Chain> CHAINS = new HashMap<>();
    private static boolean sharing;

    static void skills(Map<String, Uniques.Skill> out) {
        out.put(ID + "_1", new Uniques.Skill(Theme.HEALING, Even::split));
        out.put(ID + "_2", new Uniques.Skill(Theme.HEALING, (p, power) -> { var all = Laws.company(p, RADIUS); return all.size() < 2 ? Uniques.refuse(p, "Nobody here to share with") : level(p, all); }));
        out.put(ID + "_3", new Uniques.Skill(Theme.HEALING, (p, power) -> trade(p)));
        out.put(ID + "_4", new Uniques.Skill(Theme.HEALING, Even::together));
        out.put(ID + "_5", new Uniques.Skill(Theme.HEALING, (p, power) -> everyone(p)));
    }
    static float part(LivingEntity e) { return e.getHealth() / e.getMaxHealth(); }
    private static void set(LivingEntity e, float health) {
        Laws.puff(e, health > e.getHealth() ? ParticleTypes.HEART : ParticleTypes.DAMAGE_INDICATOR, 5);
        e.setHealth(Math.max(1, health));
    }

    private static boolean split(ServerPlayer p, double power) {
        var t = Laws.foe(p, 16);
        if (t == null) return Uniques.refuse(p, "Look at the one who is paying");
        // The amount that leaves both with the same part of their health.
        double h = ((double) t.getHealth() * p.getMaxHealth() - (double) p.getHealth() * t.getMaxHealth()) / (p.getMaxHealth() + t.getMaxHealth()) * Math.min(1, power);
        if (h < 1) return Uniques.refuse(p, Laws.name(t) + " is no better off than you");
        if (Uniques.boss(t)) h = Math.min(h, t.getMaxHealth() * 0.1);
        h = Math.min(h, t.getHealth() - 1);
        set(t, (float) (t.getHealth() - h)); set(p, (float) (p.getHealth() + h));
        Laws.angers(p, t);
        return true;
    }
    private static boolean trade(ServerPlayer p) {
        var t = Laws.foe(p, 16);
        if (t == null) return Uniques.refuse(p, "Look at the one to trade with");
        if (Uniques.boss(t)) return Uniques.refuse(p, Laws.name(t) + " is far too mighty to trade with you");
        float mine = part(p), its = part(t);
        if (its <= mine) return Uniques.refuse(p, "That would be a bad trade");
        set(p, its * p.getMaxHealth()); set(t, mine * t.getMaxHealth());
        Laws.angers(p, t);
        return true;
    }
    private static boolean together(ServerPlayer p, double power) {
        var all = Laws.foes(p, RADIUS).stream().sorted(java.util.Comparator.comparingDouble(e -> e.distanceToSqr(p))).limit(6).toList();
        if (all.size() < 2) return Uniques.refuse(p, "It takes at least two foes to be in this together");
        CHAINS.put(p.getUUID(), new Chain(p, new ArrayList<>(all), Uniques.now(p.level()) + Uniques.ticks(15, power)));
        return true;
    }
    private static boolean everyone(ServerPlayer p) {
        var all = Laws.around(p.level(), p.position(), RADIUS).stream().filter(e -> !Uniques.boss(e) || e == p).toList();
        if (all.size() < 2 || !all.contains(p)) return Uniques.refuse(p, "Nobody here to be even with");
        Laws.tell(p.level(), p.position(), RADIUS, "Even Stevens! Everyone here has the same share of health");
        return level(p, all);
    }
    /** Everyone ends with the same part of their health, and the total stays what it was. */
    private static boolean level(ServerPlayer p, List<LivingEntity> all) {
        double have = 0, most = 0;
        for (var e : all) { have += e.getHealth(); most += e.getMaxHealth(); }
        for (var e : all) set(e, (float) (have / most * e.getMaxHealth()));
        return true;
    }

    static void dealt(LivingDamageEvent.Post e) {
        if (sharing || e.getHealthDamage() <= 0) return;
        for (var c : CHAINS.values()) if (c.all.contains(e.getEntity()) && Uniques.now(c.by.level()) < c.until) {
            float half = Math.min(e.getHealthDamage(), e.getEntity().getMaxHealth()) * 0.5f;   // nobody shares more health than there was
            sharing = true;
            try { for (var o : List.copyOf(c.all)) if (o != e.getEntity() && !Laws.gone(o, c.by)) { eternia.progress.Might.exact(() -> Laws.hurt(c.by, o, half)); Laws.puff(o, ParticleTypes.DAMAGE_INDICATOR, 3); } } finally { sharing = false; }
            return;
        }
    }
    static void tick() {
        for (var c : List.copyOf(CHAINS.values())) {
            c.all.removeIf(x -> Laws.gone(x, c.by));
            if (c.all.size() < 2 || Uniques.now(c.by.level()) >= c.until) { CHAINS.remove(c.by.getUUID()); continue; }
            if (c.by.tickCount % 10 == 0) for (var x : c.all) Laws.puff(x, ParticleTypes.HAPPY_VILLAGER, 2);
        }
    }
    static void leave(ServerPlayer p) { CHAINS.remove(p.getUUID()); }
    static void forgetAll() { CHAINS.clear(); }
}
