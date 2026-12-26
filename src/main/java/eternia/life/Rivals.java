package eternia.life;

import java.util.EnumSet;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.util.DefaultRandomPos;
import net.minecraft.world.entity.monster.Creeper;
import net.minecraft.world.phys.Vec3;

/**
 * The struggle for the few places among the monsters that never vanish (GOD/Noxys, 26 Dec 2026): when every place is
 * taken, those who hold one hunt each other about once a day, and those who deserve one come for the holders. The
 * winner eats the loser and takes the place. Nobody loses a place to time: one that keeps winning deserves it.
 *
 * It only looks at the holders already on the list (at most {@link Growth#KEEP}), never at the area, once every ten
 * seconds, and only while the list is full.
 */
final class Rivals {
    private Rivals() {}
    static final double REACH = 96, FIGHT = 24;

    static void instil(PathfinderMob m) {
        if (m instanceof Creeper) return;   // it would only blow itself up
        m.targetSelector.addGoal(6, new Fight(m));
        m.goalSelector.addGoal(5, new Stalk(m));
    }

    /** The nearest holder {@code m} would challenge, or null. */
    static Mob rival(PathfinderMob m) {
        if (!(m.level() instanceof ServerLevel w) || !Growth.contender(m) || m.isPersistenceRequired() || m.isLeashed()) return null;
        var kept = Growth.holders(w);
        if (kept.size() < Growth.KEEP || kept.contains(m.getUUID()) && !Growth.story(m).hungry(w.getGameTime())) return null;
        Mob best = null;
        double near = REACH * REACH;
        for (var id : kept) {
            if (id.equals(m.getUUID()) || !(w.getEntity(id) instanceof Mob x) || !x.isAlive() || Growth.special(x)) continue;
            double d = x.distanceToSqr(m);
            if (d < near && x.getMaxHealth() <= m.getMaxHealth() * 2 && m.canAttack(x)) { near = d; best = x; }
        }
        return best;
    }
    private static boolean time(Mob m) { return (m.tickCount + m.getId()) % 200 == 0 && m.getTarget() == null; }

    static final class Fight extends Goal {
        private final PathfinderMob m;
        private Mob foe;
        private int left;
        Fight(PathfinderMob m) { this.m = m; setFlags(EnumSet.of(Flag.TARGET)); }
        @Override public boolean canUse() { return time(m) && (foe = rival(m)) != null && foe.distanceToSqr(m) < FIGHT * FIGHT; }
        @Override public void start() { left = 600; m.setTarget(foe); }
        @Override public boolean canContinueToUse() { return m.getTarget() == foe && foe.isAlive() && --left > 0; }
        @Override public void stop() { if (m.getTarget() == foe) m.setTarget(null); foe = null; }
    }

    /** Walks toward a rival too far away to fight yet. */
    static final class Stalk extends Goal {
        private final PathfinderMob m;
        Stalk(PathfinderMob m) { this.m = m; setFlags(EnumSet.of(Flag.MOVE)); }
        @Override public boolean canUse() {
            if (!time(m)) return false;
            var foe = rival(m);
            if (foe == null || foe.distanceToSqr(m) < FIGHT * FIGHT) return false;
            Vec3 to = DefaultRandomPos.getPosTowards(m, 16, 7, foe.position(), Math.PI / 2);
            return to != null && m.getNavigation().moveTo(to.x, to.y, to.z, 1);
        }
        @Override public boolean canContinueToUse() { return m.getTarget() == null && !m.getNavigation().isDone(); }
        @Override public void stop() { m.getNavigation().stop(); }
    }
}
