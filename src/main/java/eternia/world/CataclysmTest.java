package eternia.world;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.levelgen.Heightmap;

/** Launch test, called by the one of eternia.unique: the great works begin where they may, rest as they should, and leave this world as it was. */
public final class CataclysmTest {
    private CataclysmTest() {}

    public static List<String> land(ServerPlayer p) {
        var wrong = new ArrayList<String>(); var l = p.level(); var st = Seasons.state(l);
        long offset = st.offsetDays, turned = st.turned, end = st.climateEnd, last = st.lastSeason; boolean powers = st.powers, weather = st.skillWeather;
        BlockPos c = DisasterTest.land(l);
        for (int i = -4; i <= 4; i++) for (int k = -4; k <= 9; k++) l.getChunk((c.getX() >> 4) + i, (c.getZ() >> 4) + k);
        c = l.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, c);
        p.teleportTo(l, c.getX() + .5, c.getY(), c.getZ() + .5, java.util.Set.of(), 0, 0, false);
        try {
            still(p); st.powers = false;
            if (Cataclysm.volcano(p) == null || Cataclysm.quake(p) == null || Cataclysm.season(p, Seasons.Season.WINTER) == null || !Disasters.QUAKES.isEmpty()) wrong.add("/disaster powers false did not hold the land");
            st.powers = true;

            String no = Cataclysm.volcano(p);
            if (no != null || Disasters.QUAKES.size() != 1 || Disasters.QUAKES.getFirst().fault != Disasters.Fault.VOLCANO) wrong.add("no volcano: " + no);
            else if (Math.abs(Disasters.QUAKES.getFirst().center.getZ() - c.getZ() - 90) > 2) wrong.add("the volcano is not 90 blocks ahead");
            Cataclysm.rested(p);
            if (Cataclysm.quake(p) == null) wrong.add("two quakes at once");
            Disasters.QUAKES.clear(); Upheaval.clear();
            no = Cataclysm.quake(p);
            if (no != null || Disasters.QUAKES.size() != 1 || Disasters.QUAKES.getFirst().fault != Disasters.Fault.SPLIT) wrong.add("no earthquake: " + no);
            Disasters.QUAKES.clear(); Upheaval.clear();
            no = Cataclysm.quake(p);
            if (no == null || !no.contains("minutes of rest")) wrong.add("a second great work without rest: " + no);

            // A sleeping volcano close by is woken and no second one is raised beside it.
            still(p); var site = new Volcanoes.Site(); site.size = 3; site.at = c.offset(0, 0, 100); st.volcanoes.add(site);
            no = Cataclysm.volcano(p);
            if (no != null || !site.active || !Disasters.QUAKES.isEmpty()) wrong.add("the sleeping volcano did not wake: " + no);
            Volcanoes.clear(l); Volcanoes.stop(l); st.volcanoes.remove(site);

            // Nothing near a safe zone.
            still(p); eternia.death.Zones.test(l, p.position().add(150, 0, 0), eternia.death.Zones.Zone.SAFE, 20);
            if (Cataclysm.volcano(p) == null || Cataclysm.quake(p) == null) wrong.add("a disaster beside a safe zone");
            eternia.death.Zones.test(l, p.position().add(150, 0, 0), null, 0);

            still(p); st.turned = 0; var was = Seasons.season(l); var want = was == Seasons.Season.WINTER ? Seasons.Season.SPRING : Seasons.Season.WINTER;
            no = Cataclysm.season(p, want);
            if (no != null || Seasons.season(l) != want) wrong.add("the season did not turn: " + no);
            Cataclysm.rested(p); no = Cataclysm.season(p, was);
            if (no == null || !no.contains("not long ago")) wrong.add("the season turned twice in an hour: " + no);

            Cataclysm.rested(p); no = "";
            for (int i = 0; i < 10 && no != null; i++) no = Cataclysm.star(p);
            if (no != null) wrong.add("no star fell: " + no);

            float before = Influences.heat(l, c);
            no = Cataclysm.local(p, "a test", 1, 0, 48, 1);
            if (no != null || Influences.heat(l, c) < before + .5) wrong.add("no weather of its own: " + no + ", " + before + " to " + Influences.heat(l, c));
            Influences.remove(l, "skill:" + p.getUUID() + ":season"); st.skillWeather = false;
            if (Cataclysm.local(p, "a test", 1, 0, 48, 1) == null) wrong.add("skill weather where it is off");
            st.skillWeather = true;

            // A bed of wheat in the open air, in summer: frost would rightly stop it.
            NatureControl.setSeason(l, Seasons.Season.SUMMER);
            BlockPos bed = c.above(40); p.teleportTo(l, bed.getX() + .5, bed.getY(), bed.getZ() + .5, java.util.Set.of(), 0, 0, false);
            for (BlockPos q : BlockPos.betweenClosed(bed.offset(-3, -1, -3), bed.offset(3, -1, 3))) { l.setBlock(q, Blocks.FARMLAND.defaultBlockState(), Block.UPDATE_CLIENTS); l.setBlock(q.above(), Blocks.WHEAT.defaultBlockState(), Block.UPDATE_CLIENTS); }
            int grew = Cataclysm.grow(p, 9, 20), ages = ages(p, bed);
            if (grew != 20 || ages < 20) wrong.add("only " + grew + " plants grew, " + ages + " stages");
            for (int i = 0; i < 300; i++) Cataclysm.tend(p, 40);
            if (ages(p, bed) <= ages) wrong.add("plants near the player grow no faster, " + ages + " stages, temperature " + Seasons.temperature(l, bed) + ", light " + l.getRawBrightness(bed, 0));
            for (BlockPos q : BlockPos.betweenClosed(bed.offset(-3, 0, -3), bed.offset(3, 0, 3))) { l.setBlock(q, Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS); l.setBlock(q.below(), Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS); }
        } finally {
            still(p); st.offsetDays = offset; st.turned = turned; st.climateEnd = end; st.lastSeason = last; st.powers = powers; st.skillWeather = weather; st.setDirty();
            Influences.remove(l, "skill:" + p.getUUID() + ":season");
        }
        return wrong;
    }
    /** No quake under way, and this player rested. */
    private static void still(ServerPlayer p) { Disasters.QUAKES.clear(); Upheaval.clear(); Cataclysm.rested(p); }
    private static int ages(ServerPlayer p, BlockPos bed) {
        int n = 0;
        for (BlockPos q : BlockPos.betweenClosed(bed.offset(-3, 0, -3), bed.offset(3, 0, 3))) { var s = p.level().getBlockState(q); if (s.getBlock() instanceof CropBlock w) n += w.getAge(s); }
        return n;
    }
}
