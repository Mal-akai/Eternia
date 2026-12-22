package eternia.artisans;

import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import static eternia.artisans.Rules.*;

/**
 * Client side of in-world crystal extraction (issue #23). Draws the deposit's seeded fracture path on the
 * face the player is working: the current weak point pulses in the deposit's rarity colour with a ring the size of
 * the strike window, the rest of the batch glows faintly, and chips fly where a strike lands. Purely visual; the
 * server traces the eye ray and judges every strike.
 */
final class WorldMining {
    private WorldMining() {}
    static MineFace state;
    private static int[][] points;
    private static int pattern = Integer.MIN_VALUE;
    private static long age;

    static void install() {
        net.neoforged.neoforge.common.NeoForge.EVENT_BUS.addListener(WorldMining::tick);
    }

    static void receive(MineFace m) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null) return;
        MineFace old = state;
        if (!m.active()) {
            if (old != null && m.result() >= 0) burst(mc, old, m.result());
            state = null;
            return;
        }
        if (points == null || pattern != m.pattern()) { points = field(m.pattern()); pattern = m.pattern(); }
        if (old != null && old.pos() == m.pos() && old.step() < Math.min(m.step(), NODES[old.tier()])) chips(mc, m, old.step(), true);
        else if (old != null && old.pos() == m.pos() && m.misses() > old.misses()) chips(mc, m, m.step(), false);
        state = m;
    }

    static double[] world(MineFace m, int[] point, double out) {
        BlockPos pos = BlockPos.of(m.pos());
        double[] l = localAt(Direction.from3DDataValue(m.face()), point[0], point[1], out);
        return new double[]{pos.getX() + l[0], pos.getY() + l[1], pos.getZ() + l[2]};
    }

    static void tick(net.neoforged.neoforge.client.event.ClientTickEvent.Post e) {
        Minecraft mc = Minecraft.getInstance();
        MineFace m = state;
        if (m == null || mc.level == null || mc.player == null || points == null) return;
        BlockPos pos = BlockPos.of(m.pos());
        if (!pos.closerToCenterThan(mc.player.position(), 7)) { state = null; return; }
        age++;
        int tier = m.tier(), step = m.step();
        if (step >= NODES[tier]) return;
        int rgb = COLOR[tier];
        int end = Focus.end(tier, step);
        // Faint fracture path through the rest of this batch, so the player can read ahead.
        if (age % 6 == 0) {
            int prev = -1;
            for (int i = step; i < end; i = Technique.next(tier, i, m.advantage())) {
                if (prev >= 0) for (int k = 1; k < 4; k++) {
                    int[] a = points[prev], b = points[i];
                    int[] q = {a[0] + (b[0] - a[0]) * k / 4, a[1] + (b[1] - a[1]) * k / 4};
                    dust(mc, world(m, q, .02), 0x6a5a50, .35f);
                }
                if (i != step) dust(mc, world(m, points[i], .03), rgb, .55f);
                prev = i;
            }
        }
        // The live weak point: a bright core and a ring as wide as the strike window.
        if (age % 3 == 0) {
            int[] c = points[step];
            dust(mc, world(m, c, .04), rgb, 1.1f);
            double r = hitRadius(tier) * WORLD_SCALE * .85;
            int spokes = 10;
            for (int k = 0; k < spokes; k++) {
                double a = (age / 3.0 * .35) + k * Math.PI * 2 / spokes;
                int[] q = {(int) Math.round(c[0] + Math.cos(a) * r), (int) Math.round(c[1] + Math.sin(a) * r)};
                dust(mc, world(m, q, .03), 0xfff6e0, .4f);
            }
        }
    }

    private static void dust(Minecraft mc, double[] p, int rgb, float size) {
        mc.level.addParticle(new DustParticleOptions(rgb, size), p[0], p[1], p[2], 0, 0, 0);
    }

    private static void chips(Minecraft mc, MineFace m, int index, boolean good) {
        if (index >= points.length) return;
        double[] p = world(m, points[index], .06);
        Direction f = Direction.from3DDataValue(m.face());
        for (int k = 0; k < (good ? 10 : 5); k++) {
            double s = .06;
            mc.level.addParticle(good ? ParticleTypes.CRIT : ParticleTypes.SMOKE, p[0], p[1], p[2],
                f.getStepX() * .08 + (Math.random() - .5) * s, f.getStepY() * .08 + (Math.random() - .3) * s, f.getStepZ() * .08 + (Math.random() - .5) * s);
        }
        if (good) dust(mc, p, COLOR[m.tier()], 1.6f);
    }

    private static void burst(Minecraft mc, MineFace m, int rarity) {
        BlockPos pos = BlockPos.of(m.pos());
        Direction f = Direction.from3DDataValue(m.face());
        double x = pos.getX() + .5 + f.getStepX() * .6, y = pos.getY() + .5 + f.getStepY() * .6, z = pos.getZ() + .5 + f.getStepZ() * .6;
        int rgb = COLOR[Math.max(0, Math.min(COLOR.length - 1, rarity))];
        for (int k = 0; k < 24; k++) {
            double a = k * Math.PI * 2 / 24;
            mc.level.addParticle(ParticleTypes.END_ROD, x, y, z, Math.cos(a) * .12, (Math.random() - .3) * .12, Math.sin(a) * .12);
            dust(mc, new double[]{x + Math.cos(a) * .35, y + Math.sin(a) * .35, z}, rgb, 1.3f);
        }
    }
}
