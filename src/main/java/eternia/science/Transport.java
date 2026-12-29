package eternia.science;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.vehicle.minecart.AbstractMinecart;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.RailBlock;
import net.minecraft.world.level.block.state.properties.RailShape;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.event.tick.EntityTickEvent;

/** The Hoist and Fast Rails. */
final class Transport {
    private Transport() {}
    /** Kilograms, the share of the power that reaches the load, blocks of chain, and the fastest it goes in metres a second. */
    static final double PERSON = 80, PULLEYS = .8, FAST = 4;
    static final int CHAIN = 64;

    /** Metres a second at which this many watts lift this many people. */
    static double speed(double watts, int people) { return people <= 0 ? 0 : Math.min(FAST, watts * PULLEYS / (PERSON * 9.81 * people)); }
    static int chain(ServerLevel l, BlockPos hoist) {
        int n = 0;
        while (n < CHAIN && l.getBlockState(hoist.below(n + 1)).is(Blocks.IRON_CHAIN)) n++;
        return n;
    }

    /** One tick: everyone round the chain goes up with the power there is, holds still without any, or goes down when sneaking. */
    static void hoist(ServerLevel l, BlockPos at) {
        int n = chain(l, at);
        if (n < 1) return;
        var on = l.getEntitiesOfClass(ServerPlayer.class, new AABB(at.getX() - .7, at.getY() - n - 1.2, at.getZ() - .7, at.getX() + 1.7, at.getY() - .2, at.getZ() + 1.7),
            p -> !p.isSpectator() && !p.getAbilities().flying && !p.isPassenger());
        double top = at.getY() - 2;
        int going = (int) on.stream().filter(p -> !p.isShiftKeyDown() && p.getY() < top).count();
        var works = Works.of(l);
        double joules = works.stored(at), v = speed(joules, going);   // what waits in it is one second of power
        works.charge(at, joules - v * going * PERSON * 9.81 / PULLEYS / 20);
        for (var p : on) {
            boolean down = p.isShiftKeyDown();
            if (p.onGround() && (down || v < .1)) continue;
            double y = down ? -3 : p.getY() >= top ? Math.max(-.5, (top - p.getY()) * 2) : v;
            var m = p.getKnownMovement().scale(.91);   // how the player is really moving, so they can step off
            p.setDeltaMovement(m.x, y / 20, m.z);
            p.syncVelocity = true;
            p.resetFallDistance();
            p.connection.resetFlyingTicks();
        }
    }

    // ---- rails ----

    /** Blocks a tick on Fast Rails (20 metres a second), against 0.4 on any other. */
    static final double RAIL = 1;
    private static Direction.Axis straight(ServerLevel l, BlockPos at) {
        var s = l.getBlockState(at);
        if (!s.is(Science.RAIL.get())) return null;
        var shape = s.getValue(RailBlock.SHAPE);
        return shape == RailShape.NORTH_SOUTH ? Direction.Axis.Z : shape == RailShape.EAST_WEST ? Direction.Axis.X : null;
    }
    /** Minecraft holds a cart to 8 metres a second however hard it is pushed. On straight Fast Rails the rest of its speed counts too. */
    static void cart(EntityTickEvent.Post e) {
        if (e.getEntity() instanceof AbstractMinecart c && c.level() instanceof ServerLevel l) more(l, c);
    }
    static void more(ServerLevel l, AbstractMinecart c) {
        var at = c.blockPosition();
        var axis = straight(l, at);
        if (axis == null) return;
        var v = c.getDeltaMovement();
        double s = axis == Direction.Axis.X ? v.x : v.z;
        double extra = Math.min(RAIL, Math.abs(s) * (c.isVehicle() ? .75 : 1)) - .4;
        if (extra <= 0) return;
        var way = Direction.fromAxisAndDirection(axis, s > 0 ? Direction.AxisDirection.POSITIVE : Direction.AxisDirection.NEGATIVE);
        if (straight(l, at.relative(way)) != axis) return;   // brake for the end of the line, a bend or a slope
        c.move(MoverType.SELF, new Vec3(way.getStepX() * extra, 0, way.getStepZ() * extra));
    }
}
