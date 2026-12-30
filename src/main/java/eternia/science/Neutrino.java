package eternia.science;

import eternia.artisans.Ambient;
import eternia.text.Emphasis;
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
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * The Neutrino Bomb. Splitting atoms gives a twentieth of its energy to neutrinos, which fly through whole planets. They
 * feel Mana, though, so where there is Mana every one of them hits and takes a molecule apart. No wall helps against that,
 * and where the land has been drained nothing happens at all.
 */
final class Neutrino {
    private Neutrino() {}
    /** How far it is felt, how far matter itself comes apart, and the harm in the middle of land that is full of Mana. */
    static final double RANGE = 64, SPHERE = 18, HARM = 400;

    static final class Bomb extends Atom.Bomb {
        Bomb(Properties p) { super(p); }
        @Override String warning() { return "**Neutrino Bomb.** {-No wall helps.} **Only land drained of Mana is safe**, or 64 blocks."; }
        @Override void go(ServerLevel l, BlockPos at) { Research.nearby(l, at, "w7", RANGE * 2); blow(l, at); }
    }

    /** How full of Mana the land is here, from 0 to 1. It is what neutrinos hit. */
    static double share(ServerLevel l, BlockPos at) { return Math.clamp(Ambient.land(l, at) / (double) Ambient.landCap(), 0, 1); }
    static float harm(double share, double d) { return share < .05 || d >= RANGE ? 0 : (float) (HARM * share * (1 - d * d / (RANGE * RANGE))); }

    static void blow(ServerLevel l, BlockPos at) {
        var c = Vec3.atCenterOf(at);
        l.playSound(null, at, SoundEvents.WARDEN_SONIC_BOOM, SoundSource.BLOCKS, 16, .5f);
        SpellFx.spawn(l, c, SpellFx.SPHERE, 0xbfe9ff, (float) SPHERE, 30, null, 0);
        for (var e : l.getEntitiesOfClass(LivingEntity.class, new AABB(at).inflate(RANGE), x -> x.isAlive() && !(x instanceof net.minecraft.world.entity.player.Player p && (p.isCreative() || p.isSpectator())))) {
            float harm = harm(share(l, e.blockPosition()), e.position().distanceTo(c));
            if (harm < 1) {
                if (e instanceof ServerPlayer p && e.position().distanceTo(c) < RANGE) p.sendSystemMessage(Emphasis.CHAT.of("{+The neutrinos went straight through you.} There was no Mana here for them to hit."));
                continue;
            }
            e.damageCooldownTime = 0;
            e.hurtServer(l, l.damageSources().fellOutOfWorld(), harm);   // armour and wards are made of molecules too
            l.sendParticles(ParticleTypes.WHITE_ASH, e.getX(), e.getY() + e.getBbHeight() / 2, e.getZ(), 60, e.getBbWidth() / 2, e.getBbHeight() / 2, e.getBbWidth() / 2, .02);
        }
        ManaField.of(l).scorch(l, at, SPHERE);
        FADING.computeIfAbsent(l, k -> new ArrayList<>()).add(new Fade(at.immutable(), l.getRandom().nextLong()));
    }

    // ---- what comes apart ----

    /** A ball of land that turns to dust from the middle outward, a shell at a time. */
    static final class Fade {
        final BlockPos at; final long seed; double r;
        /** How far it goes, and whether it takes land without Mana as well. */
        final double size; final boolean all;
        /** Which 4 by 4 by 4 pieces of land are free of anything built. */
        final Map<Long, Boolean> free = new HashMap<>();
        Fade(BlockPos at, long seed) { this.at = at; this.seed = seed; size = SPHERE; all = false; }
        Fade(BlockPos at, long seed, double size) { this.at = at; this.seed = seed; this.size = size; all = true; }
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
    /** Half a block further out. What is left standing at the edge glows with the heat the pieces gave back. */
    static boolean wear(ServerLevel l, Fade f) {
        double from = f.r, to = f.r += .5;
        int n = (int) Math.ceil(to) + 1;
        boolean edge = to >= f.size;
        for (int x = -n; x <= n; x++) for (int z = -n; z <= n; z++) for (int y = -n; y <= n; y++) {
            double d = Math.sqrt(x * x + y * y + z * z);
            if (d < from || d >= (edge ? to + 1 : to)) continue;
            var q = f.at.offset(x, y, z);
            if (!l.isLoaded(q)) continue;
            var s = l.getBlockState(q);
            if (s.isAir() || s.getDestroySpeed(l, q) < 0 || !s.getFluidState().isEmpty() || !f.all && share(l, q) < .05 || !free(l, f, q)) continue;
            if (edge) {
                if (f.all) continue;   // a hole leaves a clean cut
                if (s.isCollisionShapeFullBlock(l, q) && l.getRandom().nextInt(3) == 0) l.setBlock(q, Blocks.MAGMA_BLOCK.defaultBlockState(), 2);
                continue;
            }
            l.setBlock(q, Blocks.AIR.defaultBlockState(), 2 | Block.UPDATE_SUPPRESS_DROPS);
            if (l.getRandom().nextInt(24) == 0) l.sendParticles(ParticleTypes.WHITE_ASH, q.getX() + .5, q.getY() + .5, q.getZ() + .5, 4, .4, .4, .4, .01);
        }
        return !edge;
    }
}
