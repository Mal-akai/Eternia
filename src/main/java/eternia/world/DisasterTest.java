package eternia.world;

import net.minecraft.core.BlockPos;
import net.minecraft.nbt.ListTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BiomeTags;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.level.block.Blocks;

import java.util.ArrayList;
import java.util.Random;

/** Launch test: a small mountain, a small rift and a whole eruption on real land, with a house beside them. */
public final class DisasterTest {
    private DisasterTest() {}

    public static String test(ServerLevel l) {
        var wrong = new ArrayList<String>();
        var st = Seasons.state(l);
        BlockPos c = land(l);
        int r = 7;
        for (int i = -r; i <= r; i++) for (int k = -r; k <= r; k++) l.getChunk((c.getX() >> 4) + i, (c.getZ() >> 4) + k);
        c = c.atY(Upheaval.ground(l, c.getX(), c.getZ()));
        BlockPos house = c.offset(26, 0, 0); house = house.atY(Upheaval.ground(l, house.getX(), house.getZ()) + 1);
        for (BlockPos q : BlockPos.betweenClosed(house, house.offset(3, 3, 3))) l.setBlock(q, Blocks.OAK_PLANKS.defaultBlockState(), 2);
        int under = Upheaval.ground(l, house.getX(), house.getZ() - 2);

        // Smashed together: the middle rises, whoever stood there stands on top, and the house does not move.
        for (int y = 1; y < 4; y++) l.setBlock(c.above(y), Blocks.AIR.defaultBlockState(), 2);
        var cow = EntityTypes.COW.create(l, EntitySpawnReason.COMMAND);
        cow.setPos(c.getX() + .5, c.getY() + 1, c.getZ() + .5); l.addFreshEntity(cow);
        run(l, c, new Upheaval.Range(c, 2, 0, true, new Random(1)));
        int up = Upheaval.ground(l, c.getX(), c.getZ()) - c.getY();
        if (up < 6) wrong.add("the mountain rose only " + up);
        if (cow.getY() < c.getY() + up) wrong.add("a cow was buried by the mountain");
        cow.discard();
        if (!stands(l, house) || Upheaval.ground(l, house.getX(), house.getZ() - 2) != under) wrong.add("the mountain moved a house");

        // Torn open right under the house: safe as long as builds are, gone when they are not.
        boolean before = st.wreckBuilds;
        BlockPos far = house.offset(-20, 0, 24); int top = Upheaval.ground(l, far.getX(), far.getZ());
        st.wreckBuilds = false; run(l, far, new Upheaval.Rift(far, 4, 0, new Random(2)));
        int down = top - Upheaval.ground(l, far.getX(), far.getZ());
        if (down < 5) wrong.add("the ground opened only " + down);
        run(l, house, new Upheaval.Rift(house, 4, 0, new Random(3)));
        if (!stands(l, house)) wrong.add("a rift took a house");
        st.wreckBuilds = true; run(l, house, new Upheaval.Rift(house, 4, 0, new Random(3)));
        if (stands(l, house)) wrong.add("/disaster builds true did not reach a house");
        st.wreckBuilds = before;

        // The life of a volcano: awake, an eruption with lava, cooling, sleep, and all of it saved.
        // The crater holds a lake on the side of a mountain too, where one rim is far lower than the other.
        for (int dx = 6; dx <= 18; dx += 6) {
            var lopsided = new Volcanoes.Site(); lopsided.size = 4; lopsided.at = new BlockPos(c.getX() - dx, Upheaval.ground(l, c.getX() - dx, c.getZ()), c.getZ());
            new Volcanoes.Eruption(l, lopsided).fill();
            if (lopsided.lake.isEmpty()) wrong.add("no lava lake on a slope, " + dx + " blocks from the top");
            for (int i = 0; i < 100; i++) Volcanoes.harden(l, lopsided.lake, 40);
        }

        // Land that is not made yet: the seasons leave it alone, and its climate is known without making it.
        var unmade = new BlockPos(c.getX() + 60000, 80, c.getZ());
        Seasons.column(l, st, unmade, true); Seasons.temperature(l, unmade); SoilMoisture.baseline(l, unmade);
        if (!Loaded.at(l, c) || Loaded.column(l, unmade)) wrong.add("the seasons made land nobody has been to");

        BlockPos summit = Disasters.summit(l, c, 12);
        var s = Volcanoes.wake(l, summit, 4, 100, true);
        if (s == null || !s.active) wrong.add("the mountain did not wake");
        else {
            var e = new Volcanoes.Eruption(l, s); int most = 0;
            while (e.tick() && e.age < 5000) { Upheaval.tick(l); Volcanoes.fly(l); most = Math.max(most, s.rivers.size()); }
            Volcanoes.clear(l);
            if (e.age != e.lasts) wrong.add("an eruption ran " + e.age + " ticks and not " + e.lasts);
            if (s.lake.isEmpty() || most < 20) wrong.add("an eruption made " + s.lake.size() + " blocks of lake and " + most + " of rivers");
            var copy = new ArrayList<Volcanoes.Site>(); ListTag saved = Volcanoes.save(st.volcanoes); Volcanoes.load(saved, copy);
            if (copy.size() != st.volcanoes.size() || !copy.getLast().rivers.equals(s.rivers) || copy.getLast().until != s.until) wrong.add("a volcano was not saved whole");
            var lava = new ArrayList<Long>(s.rivers); lava.addAll(s.lake);
            for (int i = 0; i < 400; i++) { Volcanoes.harden(l, s.rivers, 40); Volcanoes.harden(l, s.lake, 40); }
            for (long p : lava) if (l.getFluidState(BlockPos.of(p)).is(net.minecraft.tags.FluidTags.LAVA)) { wrong.add("lava did not harden"); break; }
            Volcanoes.stop(l);
            if (s.active || s.until < l.getGameTime() + 9L * Volcanoes.DAY) wrong.add("the volcano did not go to sleep");
            st.volcanoes.remove(s);
        }
        // The client launch test opens a copy of this world and runs this again: a house left behind would hold the land in place.
        for (BlockPos q : BlockPos.betweenClosed(house.offset(0, -30, 0), house.offset(3, 8, 3))) if (l.getBlockState(q).is(Blocks.OAK_PLANKS)) l.setBlock(q, Blocks.AIR.defaultBlockState(), 2);
        return "disasters reshape the land " + (wrong.isEmpty() ? "OK: up " + up + ", down " + down : "FAILED: " + String.join("; ", wrong));
    }

    private static boolean stands(ServerLevel l, BlockPos house) {
        for (BlockPos q : BlockPos.betweenClosed(house, house.offset(3, 3, 3))) if (!l.getBlockState(q).is(Blocks.OAK_PLANKS)) return false;
        return true;
    }
    private static void run(ServerLevel l, BlockPos at, Upheaval.Shape shape) {
        var job = new Upheaval.Job(l, at, shape, true, null);
        for (int i = 0; i < 2000 && Upheaval.work(job, 1000, Integer.MAX_VALUE); i++) { /* until it is done */ }
    }
    static BlockPos land(ServerLevel l) {
        for (int i = 0; i < 200; i++) {
            int x = 5000 + i * 96; boolean good = true;
            for (int dx = -64; dx <= 64 && good; dx += 32) for (int dz = -64; dz <= 64; dz += 32) {
                var b = l.getUncachedNoiseBiome(x + dx >> 2, 17, 5000 + dz >> 2);
                if (b.is(BiomeTags.IS_OCEAN) || b.is(BiomeTags.IS_RIVER) || b.is(BiomeTags.IS_BEACH)) good = false;
            }
            if (good) return new BlockPos(x, 0, 5000);
        }
        return new BlockPos(5000, 0, 5000);
    }
}
