package eternia.city.ordel;

import java.util.HashSet;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.ChunkPos;

/** Launch test: the plan and everyone's way through it, the names of its blocks, and that a site is only ever land without a saved chunk. CI requires "ordel OK". */
public final class OrdelTest {
    private OrdelTest() {}
    private static void check(boolean ok, String what) { if (!ok) throw new IllegalStateException(what); }

    public static String test(ServerLevel l) {
        try {
            String plan = OrdelPlan.test(), people = Ordelians.test();
            Ordel.palette();
            check(Ordel.UNKNOWN.isEmpty(), "no such blocks: " + Ordel.UNKNOWN);
            check(Ordel.state(l).phase == Ordel.Phase.SEARCH && !Ordel.zone(l, l.getRespawnData().pos()), "a test world has an Ordel");

            // The ground round the start of the world has been seen, so nothing may be built there; far away it has not.
            var search = new Ordel.Search(l); var spawn = ChunkPos.containing(l.getRespawnData().pos());
            l.getChunk(spawn.x(), spawn.z());
            check(search.seen(spawn.x(), spawn.z()), "the start of the world counts as untouched");
            check(!search.seen(spawn.x() + 9000, spawn.z()), "land nobody has been to counts as visited");
            search.step(System.nanoTime() + 20_000_000_000L);
            var s = new Ordel.State(); search.settle(s);
            check(s.phase == Ordel.Phase.BUILD || s.phase == Ordel.Phase.NONE, "still looking after 20 seconds");
            var again = Ordel.State.load(s.save());
            check(again.phase == s.phase && again.x == s.x && again.z == s.z && java.util.Arrays.equals(again.river, s.river), "a saved site came back different");
            if (s.placed()) {
                var all = Ordel.footprint(s.x, s.z, s.river);
                check(new HashSet<>(all).size() == all.size(), "a chunk is built twice");
                for (var c : all) check(!search.seen(c.x(), c.z()), "the site covers a chunk somebody has seen: " + c);
                check(Math.hypot(s.x - l.getRespawnData().pos().getX(), s.z - l.getRespawnData().pos().getZ()) > 500, "Ordel stands on the doorstep");
            }
            return "ordel OK (" + plan + "; " + people + "; site " + s.phase + " " + s.x + ", " + s.z + ")";
        } catch (Throwable e) {
            eternia.dev.Smoke.LOG.error("ordel", e);
            return "ordel FAILED: " + e.getMessage();
        }
    }
}
