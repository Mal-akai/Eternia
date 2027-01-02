package eternia.science;

import eternia.artisans.Ambient;
import eternia.vfx.SpellFx;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import eternia.power.Vfx;

/**
 * The Neutrino Bomb. Splitting atoms gives a twentieth of its energy to neutrinos, which fly through whole planets. They
 * feel Mana, though, so where there is Mana every one of them hits and takes a molecule apart. No wall helps against that,
 * and where the land has been drained nothing happens at all. The middle comes apart whole; from there the break runs
 * on through the land's Mana and leaves none of it ({@link Voids}).
 */
final class Neutrino {
    private Neutrino() {}
    /** How far matter itself comes apart, and the harm in the middle of land that is full of Mana. */
    static final double SPHERE = 64, HARM = 400;

    static final class Bomb extends Atom.Bomb {
        Bomb(Properties p) { super(p); }
        @Override String warning() { return "**Neutrino Bomb.** {-Everything alive within 128 blocks.} No wall helps. **Only land drained of Mana is safe.**"; }
        @Override double hears() { return Voids.SEEN; }
        @Override String advice(ServerPlayer p, BlockPos at) {
            double d = Math.hypot(p.getX() - at.getX(), p.getZ() - at.getZ());
            return d < Voids.RANGE ? "{-You are inside the circle!} **Run " + Math.max(1, Math.round(Voids.RANGE - d) + 4) + " more blocks**, or stop it by hand." : "{+You are outside the circle.} Stay **" + (int) Voids.RANGE + " blocks** away and enjoy the view.";
        }
        @Override void go(ServerLevel l, BlockPos at) { Research.nearby(l, at, "w7", 512); blow(l, at, GATHERS); }
    }

    /** How full of Mana the land is here, from 0 to 1. It is what neutrinos hit. */
    static double share(ServerLevel l, BlockPos at) { return Math.clamp(Ambient.land(l, at) / (double) Ambient.landCap(), 0, 1); }

    /** Ticks it draws light in before it goes off, and how long the whole show lasts: until the middle has come apart. */
    static final int GATHERS = 30, SHOW = 430;
    static Voids.Hole blow(ServerLevel l, BlockPos at, int wait) {
        var c = Vec3.atCenterOf(at);
        l.playSound(null, at, SoundEvents.WARDEN_SONIC_CHARGE, SoundSource.BLOCKS, 16, .5f);
        l.playSound(null, at, SoundEvents.BEACON_POWER_SELECT, SoundSource.BLOCKS, 16, .5f);
        SpellFx.spawn(l, c, SpellFx.FRONT, 0x8fd0ff, (float) Voids.RANGE, wait + SHOW, null, (float) Voids.SPEED, wait);
        ManaField.of(l).scorch(l, at, SPHERE);
        var h = Voids.open(l, at, wait);
        FADING.computeIfAbsent(l, k -> new ArrayList<>()).add(new Fade(at.immutable(), l.getRandom().nextLong(), h));
        return h;
    }

    // ---- what comes apart ----

    /** A ball of land that turns to dust from the middle outward, a shell at a time. */
    static final class Fade {
        final BlockPos at; final long seed; double r;
        /** How far it goes, and whether it takes land without Mana as well. */
        final double size; final boolean all;
        /** The void it is the middle of, which knows how much Mana there was. */
        final Voids.Hole hole;
        /** Which 4 by 4 by 4 pieces of land are free of anything built. */
        final Map<Long, Boolean> free = new HashMap<>();
        Fade(BlockPos at, long seed, Voids.Hole hole) { this.at = at; this.seed = seed; this.hole = hole; size = SPHERE; all = false; }
        Fade(BlockPos at, long seed, double size) { this.at = at; this.seed = seed; this.size = size; all = true; hole = null; }
    }
    static final Map<ServerLevel, List<Fade>> FADING = new WeakHashMap<>();

    static void step(ServerLevel l) {
        var all = FADING.get(l);
        if (all == null || all.isEmpty()) return;
        for (var f : List.copyOf(all)) if (!wear(l, f)) all.remove(f);
    }
    private static boolean free(ServerLevel l, Fade f, BlockPos q) {
        var cell = new BlockPos((q.getX() >> 2 << 2) + 2, (q.getY() >> 2 << 2) + 2, (q.getZ() >> 2 << 2) + 2);
        return f.free.computeIfAbsent(cell.asLong(), k -> eternia.world.Disasters.wild(l, cell, 5));
    }
    /** About as many blocks as one tick has time for. */
    static final int EACH = 3000;
    /** Half a block further out, or less when the shell is big. What is left standing at the edge glows with the heat the pieces gave back. */
    static boolean wear(ServerLevel l, Fade f) {
        // The middle stays loaded until it is done, also when everybody has run.
        eternia.world.Disasters.hold(l, f.at, (int) Math.ceil(f.size / 16) + 1);
        if (!eternia.world.Loaded.at(l, f.at)) return true;
        if (f.hole != null && l.getServer().overworld().getGameTime() < f.hole.born) return true;
        double from = f.r, to = f.r += Math.min(.5, EACH / (4 * Math.PI * Math.max(1, f.r * f.r)));
        boolean edge = to >= f.size;
        double out = edge ? to + 1 : to;
        int n = (int) Math.ceil(out);
        var shares = new HashMap<Long, Boolean>();
        for (int x = -n; x <= n; x++) for (int z = -n; z <= n; z++) {
            double flat = x * x + z * z;
            if (flat >= out * out) continue;
            int high = (int) Math.floor(Math.sqrt(out * out - flat)), low = flat >= from * from ? 0 : (int) Math.floor(Math.sqrt(from * from - flat));
            for (int k = low; k <= high; k++) for (int y = k; ; y = -k) {
                double d = Math.sqrt(flat + k * k);
                if (d >= from && d < out) turn(l, f, f.at.offset(x, y, z), edge, shares);
                if (y == -k) break;
            }
        }
        return !edge;
    }
    private static void turn(ServerLevel l, Fade f, BlockPos q, boolean edge, Map<Long, Boolean> shares) {
        if (!eternia.world.Loaded.at(l, q)) return;
        var s = l.getBlockState(q);
        if (s.isAir() || s.getDestroySpeed(l, q) < 0 || !s.getFluidState().isEmpty()) return;
        if (!f.all && shares.computeIfAbsent(net.minecraft.world.level.ChunkPos.pack(q.getX() >> 4, q.getZ() >> 4), k -> Voids.share(l, q, f.hole) < .05) || !free(l, f, q)) return;
        if (edge) {
            if (!f.all && s.isCollisionShapeFullBlock(l, q) && l.getRandom().nextInt(3) == 0) l.setBlock(q, Blocks.MAGMA_BLOCK.defaultBlockState(), 2);   // a hole leaves a clean cut
            return;
        }
        l.setBlock(q, Blocks.AIR.defaultBlockState(), 2 | Block.UPDATE_SUPPRESS_DROPS);
        if (l.getRandom().nextInt(f.size > 20 ? 90 : 24) == 0) l.sendParticles(ParticleTypes.WHITE_ASH, q.getX() + .5, q.getY() + .5, q.getZ() + .5, 4, .4, .4, .4, .01);
    }
}
