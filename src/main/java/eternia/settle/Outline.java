package eternia.settle;

import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** Client: where the building in a player's wand would stand, and whether the ground lets it. */
public record Outline(List<AABB> boxes, Vec3 door, Vec3 front, boolean fits) {
    private static net.minecraft.nbt.CompoundTag last; private static Plans.Plan plan;
    private static BlockPos at; private static int turn; private static boolean good; private static long looked;

    public static Outline of(Player p) {
        var s = p.getMainHandItem(); if (!s.is(Settle.WAND.get())) return null;
        var t = Wand.read(s);
        if (t.contains("a")) {
            var h = Wand.aim(p); if (h == null) return null;
            var a = BlockPos.of(t.getLongOr("a", 0)); var b = t.getStringOr("plan", "").equals("copy") || p.level().getBlockState(h.getBlockPos()).canBeReplaced() ? h.getBlockPos() : h.getBlockPos().relative(h.getDirection());
            var box = BoundingBox.fromCorners(a, b); return new Outline(List.of(AABB.of(box).inflate(.02)), null, null, Math.max(box.getXSpan(), Math.max(box.getYSpan(), box.getZSpan())) <= Wand.LONG);
        }
        if (!t.equals(last)) { last = t; plan = Wand.plan(t); looked = 0; }
        if (plan == null) return null;
        var spot = Wand.spot(p); if (spot == null) return null; int now = Wand.turn(p);
        // The ground is only read when the outline moves, or twice a second.
        if (!spot.equals(at) || now != turn || p.level().getGameTime() - looked > 10 || p.level().getGameTime() < looked) { at = spot; turn = now; good = Ground.refuse(p.level(), plan, at, turn) == null; looked = p.level().getGameTime(); }
        var r = Settlement.turn(turn); BlockPos a = at.offset(plan.low().rotate(r)), b = at.offset(plan.high().rotate(r));
        var whole = AABB.of(BoundingBox.fromCorners(new BlockPos(a.getX(), at.getY() + 1, a.getZ()), b)).inflate(.02);
        var floor = new AABB(whole.minX, at.getY() + 1.02, whole.minZ, whole.maxX, at.getY() + 1.08, whole.maxZ);
        var front = Vec3.atLowerCornerOf(new BlockPos(0, 0, 3).rotate(r));
        return new Outline(List.of(whole, floor), Vec3.atCenterOf(at).add(0, 1, 0), front, good);
    }
}
