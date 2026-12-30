package eternia.world;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.EntityJoinLevelEvent;

import java.util.Random;

/**
 * Exposed arrows inherit a fraction of the local storm current. A tailwind helps,
 * a headwind slows and a crosswind bends the path. Roofs and caves block the current.
 */
public final class Wind {
    private Wind() {}

    static final double TURBULENCE = .025, CURRENT = .12, DRAG = .08;
    static final Random RNG = new Random();

    public static void register() { NeoForge.EVENT_BUS.addListener(Wind::join); NeoForge.EVENT_BUS.addListener(LocalHeat::glide); }

    public static boolean strong(ServerLevel l) {
        return l.dimension() == Level.OVERWORLD && (l.isThundering() || l.isRaining() && Disasters.climate(l) == Disasters.Climate.DELUGE);
    }

    /** The wind's direction (unit vector, horizontal), turning once around over about two in-game days. */
    public static Vec3 direction(long gameTime) {
        double a = gameTime / 48000.0 * Math.PI * 2;
        return new Vec3(Math.cos(a), 0, Math.sin(a));
    }

    /** A projectile's new velocity in strong wind. */
    static Vec3 gust(Vec3 v, long gameTime, Random r) {
        double s = v.length();
        if (s < 1e-4) return v;
        Vec3 current = direction(gameTime);
        double headwind = Math.max(0, -v.normalize().dot(current));
        Vec3 jitter = new Vec3(r.nextGaussian(), r.nextGaussian() * .35, r.nextGaussian()).scale(TURBULENCE * s);
        return v.scale(1 - DRAG * headwind).add(current.scale(CURRENT * s)).add(jitter);
    }

    static void join(EntityJoinLevelEvent e) {
        if (e.loadedFromDisk() || !(e.getEntity() instanceof Projectile p) || !(e.getLevel() instanceof ServerLevel l) || !strong(l)) return;
        if (!l.canSeeSky(p.blockPosition())) return;
        p.setDeltaMovement(gust(p.getDeltaMovement(), l.getGameTime(), RNG));
    }

    public static String test() {
        Random r = new Random(7);
        Vec3 v = new Vec3(0, 0, 3);
        double miss = 0, speed = 0;
        for (int i = 0; i < 1000; i++) {
            Vec3 g = gust(v, 0, r);
            miss += Math.toDegrees(Math.acos(Math.max(-1, Math.min(1, g.normalize().dot(v.normalize())))));
            speed += g.length();
        }
        return String.format("wind: a 3 m/tick arrow is pushed %.1f degrees off line on average and keeps %.0f%% of its speed", miss / 1000, speed / 1000 / 3 * 100);
    }
}
