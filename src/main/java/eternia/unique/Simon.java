package eternia.unique;

import eternia.power.Status;
import eternia.power.Vfx.Theme;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import eternia.power.Vfx;

/**
 * Simon Says: orders that are obeyed, one at a time, and never the same one twice in a row. The mighty obey for a
 * third as long. Nobody can be told to die, and a player can't be told to fight.
 */
final class Simon {
    private Simon() {}
    static final String ID = "path_guide_mythic";
    static final double RADIUS = 12;
    enum Order { FREEZE, HERE, HANDS_UP, FIGHT }
    private record Told(LivingEntity who, ServerPlayer by, Order what, long until) {}
    private static final Map<UUID, Told> TOLD = new HashMap<>();
    private static final Map<UUID, Order> LAST = new HashMap<>();
    /** Nobody may strike in here unless Simon said so. */
    private record Game(ServerPlayer by, ServerLevel level, Vec3 at, long until) {}
    private static final List<Game> GAMES = new ArrayList<>();

    static void skills(Map<String, Uniques.Skill> out) {
        out.put(ID + "_1", new Uniques.Skill(Theme.PSYCHIC, (p, power) -> say(p, power, Order.FREEZE, 5, "Simon says: freeze!")));
        out.put(ID + "_2", new Uniques.Skill(Theme.PSYCHIC, (p, power) -> say(p, power, Order.HERE, 4, "Simon says: come here!")));
        out.put(ID + "_3", new Uniques.Skill(Theme.PSYCHIC, (p, power) -> say(p, power, Order.HANDS_UP, 8, "Simon says: hands up!")));
        out.put(ID + "_4", new Uniques.Skill(Theme.PSYCHIC, (p, power) -> say(p, power, Order.FIGHT, 15, "Simon says: fight!")));
        out.put(ID + "_5", new Uniques.Skill(Theme.PSYCHIC, Simon::didntSay));
    }

    private static boolean say(ServerPlayer p, double power, Order what, double seconds, String text) {
        var t = Laws.foe(p, 20);
        if (t == null) return Uniques.refuse(p, "Look at the one who should obey");
        if (LAST.get(t.getUUID()) == what) return Uniques.refuse(p, Laws.name(t) + " did that already. Say something else first");
        if (what == Order.FIGHT && !(t instanceof Mob m && Workers.fights(m))) return Uniques.refuse(p, Laws.name(t) + " won't fight for you");
        end(TOLD.get(t.getUUID()));
        int ticks = Uniques.ticks(Uniques.boss(t) ? seconds / 3 : seconds, power);
        TOLD.put(t.getUUID(), new Told(t, p, what, Uniques.now(p.level()) + ticks));
        LAST.put(t.getUUID(), what);
        if (what == Order.FREEZE) Laws.hold(t, ticks);
        if (what == Order.HANDS_UP) Uniques.effect(t, Status.EXPOSED, ticks, 0);
        if (t instanceof Mob m) Uniques.forget(m);
        if (what == Order.FIGHT) fight(TOLD.get(t.getUUID()));
        Laws.tell(p.level(), p.position(), 20, text);
        return true;
    }
    private static boolean didntSay(ServerPlayer p, double power) {
        GAMES.removeIf(g -> g.by == p);
        GAMES.add(new Game(p, p.level(), p.position(), Uniques.now(p.level()) + Uniques.ticks(8, power)));
        Laws.tell(p.level(), p.position(), RADIUS, "Nobody strikes here unless Simon says so!");
        return true;
    }

    private static void end(Told t) {
        if (t == null) return;
        TOLD.remove(t.who.getUUID());
        if (!t.who.isAlive()) return;
        if (t.what == Order.FREEZE) t.who.removeEffect(Status.PARALYSIS);
        if (t.what == Order.HANDS_UP) t.who.removeEffect(Status.EXPOSED);
        if (t.what == Order.FIGHT && t.who instanceof Mob m) Uniques.forget(m);
    }
    private static void fight(Told t) {
        var m = (Mob) t.who;
        if (m.getTarget() != null && m.getTarget().isAlive() && m.getTarget() != t.by) return;
        Laws.foes(t.by, 32).stream().filter(e -> e != m && e.distanceToSqr(m) < 256).min(java.util.Comparator.comparingDouble(e -> e.distanceToSqr(m))).ifPresent(e -> Uniques.hunt(m, e));
    }

    static void tick() {
        for (var t : List.copyOf(TOLD.values())) {
            if (Laws.gone(t.who, t.by) || Uniques.now(t.who.level()) >= t.until) { end(t); continue; }
            if (t.what == Order.HERE) {
                var to = t.by.position().subtract(t.who.position());
                if (to.horizontalDistance() > 2.5) { var d = to.normalize().scale(0.45); t.who.setDeltaMovement(d.x, to.y > 1 ? 0.35 : Math.min(0.1, t.who.getDeltaMovement().y), d.z); Weight.moved(t.who); }
                else if (t.who.getDeltaMovement().horizontalDistanceSqr() > 0.01) { t.who.setDeltaMovement(0, t.who.getDeltaMovement().y, 0); Weight.moved(t.who); }
            }
            if (t.what == Order.FIGHT && t.who.tickCount % 10 == 0) fight(t);
            if (t.who.tickCount % 10 == 0) ((ServerLevel) t.who.level()).sendParticles(ParticleTypes.ENCHANT, t.who.getX(), t.who.getY() + t.who.getBbHeight() + 0.4, t.who.getZ(), 4, 0.2, 0.1, 0.2, 0);
        }
        GAMES.removeIf(g -> Uniques.now(g.level) >= g.until || g.by.isRemoved());
        for (var g : GAMES) if (g.level.getGameTime() % 10 == 0) Laws.ring(g.level, g.at, RADIUS, ParticleTypes.ENCHANT);
        if (LAST.size() > 200 && TOLD.isEmpty()) LAST.clear();
    }

    static boolean obeys(LivingEntity e, Order what) { var t = TOLD.get(e.getUUID()); return t != null && t.what == what; }
    /** Someone under orders never turns on whoever gave them. */
    static boolean spares(LivingEntity e, LivingEntity target) { var t = TOLD.get(e.getUUID()); return t != null && (t.what != Order.FIGHT || target == t.by); }

    private static boolean turning;
    static void incoming(LivingIncomingDamageEvent e) {
        if (turning || !(e.getSource().getEntity() instanceof LivingEntity by) || by == e.getEntity()) return;
        var t = TOLD.get(by.getUUID());
        if (t != null && (t.what != Order.FIGHT || e.getEntity() == t.by)) { e.setCanceled(true); return; }
        if (t != null) return;   // Simon said so
        for (var g : GAMES) if (by.level() == g.level && by.position().distanceToSqr(g.at) <= RADIUS * RADIUS) {
            if (e.getEntity().damageCooldownTime > 10) return;
            e.setCanceled(true);
            turning = true;
            try { float back = (float) Math.min(40 * eternia.progress.Might.reach(g.by), e.getAmount()); eternia.progress.Might.exact(() -> Laws.hurt(g.by, by, back)); } finally { turning = false; }
            if (by instanceof ServerPlayer o) Uniques.say(o, "Simon didn't say!");
            return;
        }
    }
    static void leave(ServerPlayer p) { for (var t : List.copyOf(TOLD.values())) if (t.by == p || t.who == p) end(t); GAMES.removeIf(g -> g.by == p); }
    static void forgetAll() { TOLD.clear(); LAST.clear(); GAMES.clear(); }
}
