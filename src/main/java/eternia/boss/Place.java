package eternia.boss;

import eternia.world.Loaded;
import eternia.world.Seasons;
import java.util.function.Predicate;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** Where a boss may turn up near a player. Asked now and then for everybody, so look at loaded land only. */
@FunctionalInterface
public interface Place {
    /** A spot for this boss near this player, or null when there is none. */
    BlockPos find(BossSpec boss, ServerLevel w, ServerPlayer p, RandomSource r);

    /** One more condition on a spot that fits: night, a storm, near a city. */
    @FunctionalInterface interface Test { boolean ok(ServerLevel w, ServerPlayer p, BlockPos at); }
    default Place when(Test also) { return (boss, w, p, r) -> { BlockPos at = find(boss, w, p, r); return at != null && also.ok(w, p, at) ? at : null; }; }

    Test NIGHT = (w, p, at) -> w.isDarkOutside(), DAY = (w, p, at) -> w.isBrightOutside(), RAIN = (w, p, at) -> w.isRainingAt(at.above()), STORM = (w, p, at) -> w.isThundering();

    double NEAR = 18, FAR = 48;

    /** Under the open sky, on dry, fairly level, natural ground. */
    static Place land(Predicate<Holder<Biome>> where) {
        return (boss, w, p, r) -> {
            for (int i = 0; i < 40; i++) {
                BlockPos at = around(p, r); if (!Loaded.column(w, at)) continue;
                at = at.atY(w.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, at.getX(), at.getZ()));
                if (Math.abs(at.getY() - p.getY()) < 24 && where.test(Loaded.biome(w, at)) && fits(boss, w, at) && Seasons.natural(w, at)) return at;
            }
            return null;
        };
    }
    /** On a floor near the player's own height: caves, the Nether, the End. */
    static Place near(Predicate<Holder<Biome>> where) {
        return (boss, w, p, r) -> {
            for (int i = 0; i < 60; i++) {
                BlockPos at = around(p, r).atY(p.getBlockY() + r.nextInt(13) - 6); if (!Loaded.at(w, at)) continue;
                double y = search(w, Vec3.atBottomCenterOf(at), 1, 12); if (Double.isNaN(y)) continue;
                at = at.atY(Mth.floor(y + .01)); if (where.test(Loaded.biome(w, at)) && fits(boss, w, at) && Seasons.natural(w, at)) return at;
            }
            return null;
        };
    }
    /** On the surface of water at least so many blocks deep. */
    static Place water(Predicate<Holder<Biome>> where, int deep) {
        return (boss, w, p, r) -> {
            for (int i = 0; i < 40; i++) {
                BlockPos at = around(p, r); if (!Loaded.column(w, at)) continue;
                at = at.atY(w.getHeight(Heightmap.Types.MOTION_BLOCKING, at.getX(), at.getZ()) - 1);
                if (Math.abs(at.getY() - p.getY()) > 24 || !where.test(Loaded.biome(w, at))) continue;
                boolean wet = true; for (int d = 0; d < deep && wet; d++) for (int x = -2; x <= 2 && wet; x += 2) for (int z = -2; z <= 2 && wet; z += 2) { BlockPos q = at.offset(x, -d, z); wet = Loaded.at(w, q) && w.getFluidState(q).is(FluidTags.WATER); }
                if (wet) return at;
            }
            return null;
        };
    }
    private static BlockPos around(ServerPlayer p, RandomSource r) { double a = r.nextDouble() * Math.PI * 2, d = NEAR + r.nextDouble() * (FAR - NEAR); return p.blockPosition().offset((int) (Math.cos(a) * d), 0, (int) (Math.sin(a) * d)); }

    /** Room for its body, dry, and no steps of more than one block under it. */
    static boolean fits(BossSpec boss, ServerLevel w, BlockPos at) {
        int half = Math.max(1, Mth.ceil(boss.width * .5f));
        for (int x = -half; x <= half; x += half) for (int z = -half; z <= half; z += half) {
            BlockPos q = at.offset(x, 0, z); if (!Loaded.at(w, q)) return false; double y = search(w, Vec3.atBottomCenterOf(q), 2, 3);
            if (Double.isNaN(y) || Math.abs(y - at.getY()) > 1.1 || !w.getFluidState(q).isEmpty() || !w.getFluidState(q.below()).isEmpty()) return false;
        }
        double r = boss.width * .5; return w.noCollision(new AABB(at.getX() + .5 - r, at.getY() + 1.1, at.getZ() + .5 - r, at.getX() + .5 + r, at.getY() + Math.max(2, boss.height), at.getZ() + .5 + r));
    }
    /** The first floor going down from {@code up} blocks above a point to {@code down} below it, leaves not counted. Its own height when there is none. */
    static double floor(ServerLevel w, Vec3 at, int up, int down) { double y = search(w, at, up, down); return Double.isNaN(y) ? at.y : y; }
    /** The same, but NaN when there is no floor. */
    static double search(ServerLevel w, Vec3 at, int up, int down) {
        BlockPos.MutableBlockPos q = new BlockPos.MutableBlockPos(Mth.floor(at.x), Mth.floor(at.y) + up, Mth.floor(at.z)); boolean air = false;
        for (int i = 0; i <= up + down; i++, q.move(0, -1, 0)) {
            if (!Loaded.at(w, q)) return Double.NaN;
            var b = w.getBlockState(q); var shape = b.getCollisionShape(w, q);
            if (shape.isEmpty() || b.is(net.minecraft.tags.BlockTags.LEAVES)) air = true; else if (air) return q.getY() + shape.max(net.minecraft.core.Direction.Axis.Y);
        }
        return Double.NaN;
    }
}
