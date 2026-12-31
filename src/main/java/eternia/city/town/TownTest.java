package eternia.city.town;

import java.util.HashSet;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.ChunkPos;

/** Launch test: the plan and everyone's way through it, the names of its blocks, and that a site is only ever land without a saved chunk. CI requires "ordel OK" and the like for every city. */
public final class TownTest {
    private TownTest() {}
    private static void check(boolean ok, String what) { if (!ok) throw new IllegalStateException(what); }

    public static String test(ServerLevel l) { return String.join("\n", Town.ALL.stream().map(t -> test(l, t)).toList()); }
    private static String test(ServerLevel l, Town town) {
        try {
            String plan = town.plan().check(), people = town.folk.test();
            for (int i = 0; i < 4; i++) town.palette(i);
            check(Town.UNKNOWN.isEmpty(), "no such blocks: " + Town.UNKNOWN);
            check(town.state(l).phase == Town.Phase.SEARCH && !town.zone(l, l.getRespawnData().pos()), "a test world has a " + town.name);

            // The drawing may be turned to face the sea: there and back must be the same spot, and it stays within its square.
            for (int turn = 0; turn < 4; turn++) {
                var t = new Town.State(); t.x = 700; t.z = -300; t.turn = turn;
                for (int x : new int[] {Plan.MIN, -7, 0, 50, Plan.MAX}) for (int z : new int[] {Plan.MIN, -1, 13, Plan.MAX}) { int wx = t.x(x, z), wz = t.z(x, z); check(t.px(wx, wz) == x && t.pz(wx, wz) == z && wx - t.x >= Plan.MIN && wx - t.x <= Plan.MAX && wz - t.z >= Plan.MIN && wz - t.z <= Plan.MAX, "turned " + turn + " times, the plan does not fit"); }
            }

            // The ground round the start of the world has been seen, so nothing may be built there; far away it has not.
            var search = town.new Search(l); var spawn = ChunkPos.containing(l.getRespawnData().pos());
            l.getChunk(spawn.x(), spawn.z());
            check(search.seen(spawn.x(), spawn.z()), "the start of the world counts as untouched");
            check(!search.seen(spawn.x() + 9000, spawn.z()), "land nobody has been to counts as visited");
            search.step(System.nanoTime() + 20_000_000_000L);
            var s = new Town.State(); search.settle(s);
            check(s.phase == Town.Phase.BUILD || s.phase == Town.Phase.NONE, "still looking after 20 seconds");
            var again = Town.State.load(s.save());
            check(again.phase == s.phase && again.x == s.x && again.z == s.z && again.turn == s.turn && java.util.Arrays.equals(again.river, s.river), "a saved site came back different");
            if (s.placed()) {
                var all = town.footprint(s.x, s.z, s.river);
                check(new HashSet<>(all).size() == all.size(), "a chunk is built twice");
                for (var c : all) check(!search.seen(c.x(), c.z()), "the site covers a chunk somebody has seen: " + c);
                check(Math.hypot(s.x - l.getRespawnData().pos().getX(), s.z - l.getRespawnData().pos().getZ()) > 500, town.name + " stands on the doorstep");
            }
            return town.id + " OK (" + plan + "; " + people + "; site " + s.phase + " " + s.x + ", " + s.z + ")";
        } catch (Throwable e) {
            eternia.dev.Smoke.LOG.error(town.id, e);
            return town.id + " FAILED: " + e.getMessage();
        }
    }
}
