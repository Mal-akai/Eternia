package eternia.world;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.entity.AgeableMob;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent.LeftClickBlock;
import net.minecraft.network.chat.Component;
import net.neoforged.neoforge.event.tick.EntityTickEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

/** Small local effects sampled on demand. No persistent heat map or chunk tickets. */
final class LocalHeat {
    private LocalHeat() {}

    static boolean hot(BlockState s) {
        return s.getFluidState().is(FluidTags.LAVA) || s.is(Blocks.MAGMA_BLOCK) || s.is(BlockTags.FIRE)
            || s.is(BlockTags.CAMPFIRES) && s.getValue(BlockStateProperties.LIT);
    }

    private static boolean copper(BlockState s) {
        return s.is(Blocks.COPPER_BLOCK.weathering().unaffected()) || s.is(Blocks.COPPER_BLOCK.waxed().unaffected())
            || s.is(Blocks.CUT_COPPER.weathering().unaffected()) || s.is(Blocks.CUT_COPPER.waxed().unaffected());
    }

    /** Heat under a straight copper path carries up to eight blocks in either direction. */
    static boolean heatedPath(ServerLevel l, BlockPos floor) {
        if (!copper(l.getBlockState(floor))) return false;
        if (hot(l.getBlockState(floor.below()))) return true;
        for (Direction d : Direction.Plane.HORIZONTAL) {
            for (int n = 1; n <= 8; n++) {
                BlockPos q = floor.relative(d, n);
                if (!Loaded.at(l, q) || !copper(l.getBlockState(q))) break;
                if (hot(l.getBlockState(q.below()))) return true;
            }
        }
        return false;
    }

    /** Only uninterrupted water columns carry vent heat to the surface. */
    static boolean vent(ServerLevel l, BlockPos surface) {
        for (int n = 1; n <= 32; n++) {
            var s = l.getBlockState(surface.below(n));
            if (s.is(Blocks.MAGMA_BLOCK)) return true;
            if (!s.is(Blocks.WATER) && !s.is(Blocks.BUBBLE_COLUMN)) break;
        }
        return false;
    }

    /** Vertical impulse every two ticks. Limit added lift and sink without clipping existing velocity. */
    static double drift(double y, int height, boolean rising) {
        double strength = (17 - height) / 16.0;
        return rising ? Math.min(Math.max(0, .32 - y), .085 * strength)
                      : -Math.min(Math.max(0, y + .28), .028 * strength);
    }

    static void glide(PlayerTickEvent.Post e) {
        if (!(e.getEntity() instanceof ServerPlayer p) || !p.isFallFlying() || p.isSpectator()
            || p.tickCount % 2 != 0 || p.isInWater() || p.isInLava()) return;
        ServerLevel l = p.level();
        for (int h = 1; h <= 16; h++) {
            var s = l.getBlockState(p.blockPosition().below(h));
            if (s.isAir()) continue;
            boolean rising = hot(s);
            if (!rising && !s.is(BlockTags.ICE)) return;
            var v = p.getKnownMovement();   // a player's own movement; the server's delta is stale and would stop the glide
            double dy = drift(v.y, h, rising);
            if (dy != 0) {
                p.setDeltaMovement(v.add(0, dy, 0));
                eternia.progress.Abilities.launch(p);
            }
            return;
        }
    }

    /** Warn only on contact with stone directly bordering lava. */
    static void warnMiner(LeftClickBlock e) {
        if (!(e.getEntity() instanceof ServerPlayer p) || e.getAction() != LeftClickBlock.Action.START
            || p.isCreative() || p.isSpectator() || p.distanceToSqr(net.minecraft.world.phys.Vec3.atCenterOf(e.getPos())) > 64) return;
        ServerLevel l = p.level();
        BlockPos at = e.getPos();
        if (!Loaded.at(l, at) || !l.getBlockState(at).is(BlockTags.BASE_STONE_OVERWORLD)) return;
        for (Direction d : Direction.values()) {
            BlockPos q = at.relative(d);
            if (Loaded.at(l, q) && l.getFluidState(q).is(FluidTags.LAVA)) {
                p.sendSystemMessage(Component.literal("The stone is scorching hot.").withColor(0xff7744), true);
                return;
            }
        }
    }

    /** Stagger searches and leave busy animals and their navigation alone. */
    static void shade(EntityTickEvent.Post e) {
        if (!(e.getEntity() instanceof AgeableMob a) || !(a.level() instanceof ServerLevel l)
            || (a.tickCount + a.getId()) % 100 != 0 || l.dimension() != Level.OVERWORLD) return;
        var type = a.getType();
        if (type != EntityTypes.COW && type != EntityTypes.SHEEP && type != EntityTypes.PIG && type != EntityTypes.CHICKEN) return;
        if (!a.isAlive() || a.isNoAi() || a.isLeashed() || a.isPassenger() || a.isVehicle() || a.isInWater()
            || a.getTarget() != null || !a.getNavigation().isDone() || !l.isBrightOutside()) return;
        BlockPos here = a.blockPosition();
        if (!l.canSeeSky(here) || Exposure.at(l, here) != Exposure.Kind.HEAT) return;
        for (int i = 0; i < 12; i++) {
            BlockPos q = here.offset(a.getRandom().nextInt(17) - 8, 0, a.getRandom().nextInt(17) - 8);
            if (!Loaded.at(l, q) || l.canSeeSky(q) || !l.getBlockState(q).isAir() || !l.getBlockState(q.above()).isAir()) continue;
            var floor = l.getBlockState(q.below());
            if (!floor.isFaceSturdy(l, q.below(), Direction.UP) || hot(floor) || floor.is(Blocks.CACTUS)) continue;
            a.getNavigation().moveTo(q.getX() + .5, q.getY(), q.getZ() + .5, .9);
            return;
        }
    }
}
