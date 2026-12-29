package eternia.race;

import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.EntityCollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * A Constable's ghost form walks through walls: everything but bedrock, silver and lead. The floor still holds, like
 * scaffolding: sneak to sink, jump to rise. Asked by {@code eternia.race.mixin.PhasingMixin} on both sides, so the
 * player's own movement and the server agree.
 */
public final class Phasing {
    private Phasing() {}
    /** Bedrock, silver and lead, and blocks that players can never pass. */
    public static final TagKey<Block> STOPS = TagKey.create(Registries.BLOCK, Physiology.id("stops_spirits"));

    public static boolean through(BlockState state, VoxelShape shape, BlockPos pos, CollisionContext context) {
        if (!(context instanceof EntityCollisionContext c) || !(c.getEntity() instanceof Player p)) return false;
        var look = p.getExistingDataOrNull(DemonLook.TYPE);
        return look != null && look.phasing() && !state.is(STOPS) && (context.isDescending() || !context.isAbove(shape, pos, true));
    }

    /** Whether this body would be inside a block if it were solid. */
    static boolean inside(ServerPlayer p) {
        return p.level().getBlockCollisionsFromContext(CollisionContext.empty(), p.getBoundingBox().deflate(.01)).iterator().hasNext();
    }

    private static final java.util.Map<ServerPlayer, Vec3> FREE = new java.util.WeakHashMap<>();
    /** Remembers the last open spot, where a ghost that runs dry inside a wall is put back. */
    static void remember(ServerPlayer p) { if (!inside(p)) FREE.put(p, p.position()); }
    static void out(ServerPlayer p) {
        if (!inside(p)) return;
        Vec3 at = FREE.get(p);
        if (at != null && at.distanceToSqr(p.position()) < 256 * 256) p.teleportTo(at.x, at.y, at.z);
        else for (int y = p.getBlockY(); y <= p.level().getMaxY(); y++) {
            p.teleportTo(p.getX(), y, p.getZ());
            if (!inside(p)) return;
        }
    }
}
