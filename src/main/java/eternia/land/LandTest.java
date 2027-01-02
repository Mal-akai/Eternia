package eternia.land;

import eternia.artisans.PlayerPoints;
import eternia.dev.Mock;
import eternia.world.Disasters;
import eternia.world.Influences;
import eternia.world.Shaping;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;

/** Launch test of the machines and rites that change the land, and of the Chronicle. */
public final class LandTest {
    private LandTest() {}
    private static void check(boolean ok, String what) { if (!ok) throw new IllegalStateException(what); }
    private static final int HALF = 46;

    private static int count(ServerLevel l, BlockPos mid, int r, java.util.function.Predicate<net.minecraft.world.level.block.state.BlockState> is) {
        int n = 0; for (int packed : Shaping.order(r)) { int x = mid.getX() + Shaping.dx(packed), z = mid.getZ() + Shaping.dz(packed), y = Shaping.ground(l, x, z); if (y != Integer.MIN_VALUE && is.test(l.getBlockState(new BlockPos(x, y, z)))) n++; } return n;
    }
    /** Runs a job to its end with full power. Returns the longest second in milliseconds. */
    private static double run(ServerLevel l, ServerPlayer p, BlockPos at, Job j) {
        String said = Lands.begin(p, at, j); var w = Chronicle.of(l).work(at); check(w.on, j + " did not start: " + said + " " + l.getBlockState(at) + " " + w.last + " " + w.cursor); double worst = 0;
        for (int i = 0; i < 4000 && w.on; i++) { long t = System.nanoTime(); double used = Lands.shaper(l, at, Lands.SHAPER); worst = Math.max(worst, (System.nanoTime() - t) / 1e6); check(used <= Lands.SHAPER && used > 0, j + " used " + used + " at " + w.cursor); }
        check(!w.on, j + " never ends"); return worst;
    }

    public static String test(ServerLevel l) {
        ServerPlayer p = null; String stage = "land"; var mid = new BlockPos(3400, 170, 3400); var at = mid; double worst = 0;
        try {
            l.getServer().getCommands().performPrefixedCommand(l.getServer().createCommandSourceStack().withSuppressedOutput(), "forceload add " + (mid.getX() - HALF) + " " + (mid.getZ() - HALF) + " " + (mid.getX() + HALF) + " " + (mid.getZ() + HALF));
            for (int x = -HALF - 16 >> 4; x <= HALF + 16 >> 4; x++) for (int z = -HALF - 16 >> 4; z <= HALF + 16 >> 4; z++) l.getChunk((mid.getX() >> 4) + x, (mid.getZ() >> 4) + z);
            for (int x = -HALF; x <= HALF; x++) for (int z = -HALF; z <= HALF; z++) for (int y = -14; y <= 0; y++) l.setBlock(mid.offset(x, y - 1, z), (y == 0 ? Blocks.GRASS_BLOCK : y > -4 ? Blocks.DIRT : Blocks.STONE).defaultBlockState(), Block.UPDATE_CLIENTS);
            p = Mock.join(l, "shaper", mid.getX() + .5, mid.getY(), mid.getZ() + 2.5); var c = Chronicle.of(l); int all = Shaping.order(24).length;
            l.setBlock(at, eternia.science.Science.shaper(), 3); var house = mid.offset(12, 0, 0); l.setBlock(house, Blocks.OAK_PLANKS.defaultBlockState(), 3); int deeds = c.deeds.size(), lands = c.lands.size();
            check(Lands.jobs(Lands.kind(l, at)).size() == 9, "the Land Shaper offers " + Lands.jobs(Lands.kind(l, at)));

            var other = mid.offset(-9, 0, 9); l.setBlock(other, eternia.science.Science.weatherer(), 3);
            stage = "a desert"; worst = Math.max(worst, run(l, p, at, Job.DESERT)); int sand = count(l, mid, 24, s -> s.is(Blocks.SAND)); check(sand > all * .7, "only " + sand + " of " + all + " columns are sand");
            check(l.getBlockState(house).is(Blocks.OAK_PLANKS) && l.getBlockState(house.below()).is(Blocks.GRASS_BLOCK), "a build was changed"); check(l.getBiome(mid.offset(-10, 0, 0)).is(net.minecraft.world.level.biome.Biomes.DESERT), "the biome is still " + l.getBiome(mid.offset(-10, 0, 0)).unwrapKey());
            check(c.lands.size() == lands + 1 && c.at(mid) != null && c.at(mid).kind.equals("DESERT"), "the land has no name"); check(c.deeds.size() == deeds + 1, "nobody wrote it down");
            stage = "a forest"; worst = Math.max(worst, run(l, p, at, Job.FOREST)); int logs = 0; for (var q : BlockPos.betweenClosed(mid.offset(-24, 0, -24), mid.offset(24, 14, 24))) if (l.getBlockState(q).is(net.minecraft.tags.BlockTags.LOGS)) logs++;
            check(logs > 80, "a forest with " + logs + " logs"); check(c.lands.size() == lands + 1 && c.at(mid).kind.equals("FOREST"), "the old land is still there");
            stage = "trees go again"; for (int i = 0; i < 6; i++) run(l, p, at, Job.DESERT); int left = 0; for (var q : BlockPos.betweenClosed(mid.offset(-20, 0, -20), mid.offset(20, 14, 20))) if (l.getBlockState(q).is(net.minecraft.tags.BlockTags.LOGS)) left++; check(left * 6 < logs, left + " of " + logs + " logs are left"); check(l.getBlockState(house).is(Blocks.OAK_PLANKS), "a build went with the trees");
            for (var j : new Job[] {Job.MARSH, Job.SNOWFIELD, Job.MEADOW}) { stage = j.title; worst = Math.max(worst, run(l, p, at, j)); }
            int green = count(l, mid, 24, s -> s.is(Blocks.GRASS_BLOCK)); check(green > all * .9, "only " + green + " of " + all + " columns are green");
            check(l.getBlockState(other).equals(eternia.science.Science.weatherer()), "a machine was swallowed: " + l.getBlockState(other)); l.removeBlock(other, false); l.removeBlock(house, false);

            stage = "a lake"; var w = c.work(at); w.side = 0; w.r = 16; worst = Math.max(worst, run(l, p, at, Job.LAKE)); var lake = w.at; int wet = 0; for (int packed : Shaping.order(16)) if (l.getFluidState(new BlockPos(lake.getX() + Shaping.dx(packed), w.level, lake.getZ() + Shaping.dz(packed))).isSource()) wet++;
            check(wet > 400, "a lake of " + wet + " blocks"); check(l.getFluidState(lake.atY(w.level - 2)).isSource(), "it is not deep"); check(l.getBlockState(lake.atY(w.level + 1)).isAir(), l.getBlockState(lake.atY(w.level + 1)) + " over the lake at " + w.level + ", ground was " + (mid.getY() - 1));
            stage = "a hill"; w.side = 2; worst = Math.max(worst, run(l, p, at, Job.HILL)); int top = Shaping.ground(l, w.at.getX(), w.at.getZ()); check(top >= mid.getY() - 1 + Shaping.depth(Shaping.Kind.HILL, 16) - 1, "the hill is " + (top - mid.getY() + 1) + " high");
            stage = "level ground"; worst = Math.max(worst, run(l, p, at, Job.LEVEL)); top = Shaping.ground(l, w.at.getX(), w.at.getZ()); check(top == mid.getY() - 1, "it is " + (top - mid.getY() + 1) + " off");

            stage = "healing"; w.side = -1; w.r = 24; for (int x = -10; x <= 10; x++) for (int z = -10; z <= 10; z++) if (x * x + z * z > 9) l.setBlock(mid.offset(x, -1, z), (x % 2 == 0 ? Blocks.BASALT : Blocks.MAGMA_BLOCK).defaultBlockState(), 2);
            eternia.science.Cleaning.soil(l, mid.offset(8, 0, 0)); check(eternia.science.Cleaning.dirty(l, mid) > 0, "no fallout to heal"); run(l, p, at, Job.HEAL); check(eternia.science.Cleaning.dirty(l, mid) == 0, "the fallout is still there");
            check(count(l, mid, 10, s -> s.is(Blocks.BASALT) || s.is(Blocks.MAGMA_BLOCK)) == 0, "burnt ground is left");

            stage = "power"; Lands.begin(p, at, Job.MEADOW); check(Lands.shaper(l, at, 0) == 0 && Lands.shaper(l, at, Lands.COLUMN * 3.5) == Lands.COLUMN * 3, "it works without power"); check(!Lands.begin(p, at, Job.FOREST).startsWith("{+"), "two jobs at once"); check(c.whole(), "it changes when it is saved"); Lands.stop(p, at); check(!w.on, "it does not stop");
            check(Lands.page(p, at, "work", "").getListOrEmpty("jobs").size() == 9, "no page"); l.removeBlock(at, false); check(!c.works.containsKey(at.toShortString()), "a machine that is gone is remembered");

            stage = "weather"; l.setBlock(at, eternia.science.Science.weatherer(), 3); check(Lands.begin(p, at, Job.RAIN).startsWith("{+"), "no moisture"); check(Lands.weather(l, at, Lands.WEATHER) == Lands.WEATHER && Influences.wet(l, mid) > .5, "it stays dry: " + Influences.wet(l, mid)); check(Influences.wet(l, mid.offset(200, 0, 0)) < .2, "it reaches too far");
            Lands.begin(p, at, Job.WARM); Lands.weather(l, at, Lands.WEATHER); check(Influences.heat(l, mid) > 1 && Influences.wet(l, mid) < .3, "no warmth"); check(Lands.weather(l, at, 5e3) == 5e3, "it takes what it gets"); l.removeBlock(at, false); check(Influences.heat(l, mid) < .3, "it stays warm without the machine");

            stage = "a rite"; l.setBlock(at, Lands.STONE.get().defaultBlockState(), 3); p.setGameMode(net.minecraft.world.level.GameType.SURVIVAL); p.getInventory().clearContent();
            check(Lands.begin(p, at, Job.FOREST).startsWith("Learn"), "anyone can hold a rite"); for (var x : new String[] {"spell_a", "spell_b", "spell_c"}) PlayerPoints.learn(p, x);
            check(Lands.begin(p, at, Job.FOREST).startsWith("Bring"), "no gift was asked"); p.getInventory().add(new ItemStack(Items.BIRCH_SAPLING, 20)); check(Lands.begin(p, at, Job.FOREST).startsWith("{+") && p.getInventory().countItem(Items.BIRCH_SAPLING) == 4, "the gift is wrong");
            w = c.work(at); PlayerPoints.fill(p); int mana = PlayerPoints.mana(p); check(mana > 0 && Lands.give(p, at).startsWith("{+") && PlayerPoints.mana(p) == Math.max(0, mana - Job.FOREST.mana), "it takes no Mana"); double had = w.mana; w.mana = 100; for (int i = 0; i < 500; i++) Lands.rite(l, at, w); check(w.on && w.cursor > 100 && w.cursor < Shaping.order(Lands.RITE).length, "without Mana it did " + w.cursor);
            w.mana = 1000; for (int i = 0; i < 1000 && w.on; i++) Lands.rite(l, at, w); check(!w.on && c.at(mid).kind.equals("FOREST") && c.at(mid).r == 24 | c.at(mid).r == Lands.RITE, "the rite never ends");
            p.setGameMode(net.minecraft.world.level.GameType.CREATIVE); check(Lands.begin(p, at, Job.COOL).startsWith("{+"), "no cold"); w.mana = 400; Lands.rite(l, at, w); check(!w.on && Influences.heat(l, mid) < -.5, "it stays warm"); check(Lands.begin(p, at, Job.LULL).contains("No volcano"), "a volcano in the sky");

            stage = "drought and volcano"; eternia.world.WeatherCheck.run(l, mid); c.forget(at); c.forget(at.offset(100, 0, 0));
            stage = "memory"; check(Chronicle.gossip(l, l.getRandom()) != null, "nobody talks about it"); c.deeds.add(new Chronicle.Deed("test", p.getStringUUID(), "x", 1, "x", "did it")); check(Chronicle.greet(p, l.getRandom()) != null, "nobody knows the hero"); check(c.whole(), "the Chronicle changes when it is saved"); check(Lands.page(p, BlockPos.ZERO, "chronicle", "").getListOrEmpty("deeds").size() > 5, "an empty Chronicle");
            check(worst < 60, "a second of work takes " + worst + " ms");
            return "land OK: " + sand + " of " + all + " columns to sand, " + logs + " logs in a new forest, a lake of " + wet + " blocks, " + String.format(java.util.Locale.ROOT, "%.1f", worst) + " ms in the longest second, " + c.deeds.size() + " deeds, " + mana + " Mana in a new player";
        } catch (Exception e) {
            eternia.dev.Smoke.LOG.error("land", e); return "land FAILED: [" + stage + "] " + e.getMessage();
        } finally {
            var c = Chronicle.of(l); c.deeds.clear(); c.lands.clear(); c.setDirty(); l.removeBlock(at, false); Influences.remove(l, "land:" + at.toShortString());
            if (p != null) Mock.leave(p);
            l.getServer().getCommands().performPrefixedCommand(l.getServer().createCommandSourceStack().withSuppressedOutput(), "forceload remove " + (mid.getX() - HALF) + " " + (mid.getZ() - HALF) + " " + (mid.getX() + HALF) + " " + (mid.getZ() + HALF));
        }
    }
}
