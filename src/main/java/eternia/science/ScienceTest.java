package eternia.science;

import eternia.artisans.Ambient;
import eternia.artisans.PlayerPoints;
import eternia.dev.Mock;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;

/** Launch test: Mana in metal follows the rules in docs/SCIENCE.md, none is made or lost, and research works. */
public final class ScienceTest {
    private ScienceTest() {}
    private static void check(boolean ok, String what) { if (!ok) throw new IllegalStateException("Science: " + what); }
    private static boolean near(double a, double b, double by) { return Math.abs(a - b) <= by; }
    private static void put(ServerLevel l, BlockPos at, Block b) { l.setBlock(at, b.defaultBlockState(), 2); }

    public static String test(ServerLevel l) {
        check(Tech.ALL.size() == 48, "48 technologies, not " + Tech.ALL.size());
        for (var t : Tech.ALL.values()) {
            for (String n : t.needs()) check(Tech.ALL.containsKey(n) && Tech.ALL.get(n).age() == t.age() - 1, t.id() + " needs " + n);
            if (!t.ready()) continue;
            check(t.needs().stream().allMatch(n -> Tech.ALL.get(n).ready()), t.id() + " can never be reached");
            for (var bill : new java.util.Map[]{t.samples(), t.cost(), java.util.Map.of(t.makes(), 1)})
                for (Object id : bill.keySet()) check(Research.item((String) id) != Items.AIR, t.id() + " uses unknown " + id);
        }
        check(l.getServer().getRecipeManager().byKey(ResourceKey.create(Registries.RECIPE, Identifier.fromNamespaceAndPath("eternia", "science/research_desk"))).isPresent(), "desk recipe");

        var a = new BlockPos(9, 290, 9);   // a chunk region of its own height, away from everything
        l.getChunkAt(a);
        long now = 1_000_000;
        // Half the charge leaks in one half-life, and all of it ends up in the land.
        Ambient.takeLand(l, a, 200);
        put(l, a, Blocks.IRON_BLOCK);
        var f = new ManaField();
        f.set(a, 16, now);
        f.step(l, now + (long) ManaField.HALF_LIFE);
        check(near(f.get(a), 8, .01), "half-life: " + f.get(a));
        check(near(Ambient.land(l, a) + f.purse(l, a) + f.get(a), 16, .01), "leaked Mana goes to the land: " + Ambient.land(l, a) + " + " + f.purse(l, a));
        // A south pole fills iron from the land and holds it; a north pole empties it 16 times as fast.
        var magnet = Science.MAGNET.get().defaultBlockState();
        l.setBlock(a.east(), magnet.setValue(BarMagnet.FACING, Direction.EAST), 2);
        check(near(ManaField.pull(l, a), 1, 1e-9), "south pole: " + ManaField.pull(l, a));
        Ambient.giveLand(l, a, 100);
        double before = Ambient.land(l, a) + f.purse(l, a) + f.get(a);
        long t = now + (long) ManaField.HALF_LIFE;
        for (int i = 0; i < 100; i++) f.step(l, t += 20);
        check(f.get(a) > 17.9 && f.get(a) <= 18, "a magnet fills iron: " + f.get(a));
        check(near(Ambient.land(l, a) + f.purse(l, a) + f.get(a), before, .01), "filling takes it from the land");
        f.step(l, t += 100_000);
        check(f.get(a) > 17.9, "a south pole stops the leak: " + f.get(a));
        l.setBlock(a.east(), magnet.setValue(BarMagnet.FACING, Direction.WEST), 2);
        double full = f.get(a);
        f.step(l, t += (long) ManaField.HALF_LIFE / 16);
        check(near(f.get(a), full / 2, .01), "north pole: " + f.get(a));
        // The field fades with the cube of distance, and iron in between shields.
        put(l, a.east(), Blocks.AIR);
        l.setBlock(a.east(2), magnet.setValue(BarMagnet.FACING, Direction.EAST), 2);
        check(near(ManaField.pull(l, a), .125, 1e-9), "cube law: " + ManaField.pull(l, a));
        put(l, a.east(), Blocks.IRON_BLOCK);
        check(ManaField.pull(l, a) == 0, "iron shields");
        put(l, a.east(), Blocks.AIR); put(l, a.east(2), Blocks.AIR);
        // Copper evens out two blocks and loses a little on the way. Wood does nothing.
        var b = a.east(4);
        put(l, b, Blocks.IRON_BLOCK);
        for (int i = 1; i < 4; i++) put(l, a.east(i), i == 2 ? Blocks.OAK_PLANKS : Blocks.COPPER_BLOCK.weathering().unaffected());
        f.set(a, 18, t);
        for (int i = 0; i < 40; i++) f.step(l, t);
        check(f.get(a) == 18 && f.get(b) == 0, "wood does not conduct");
        put(l, a.east(2), Blocks.GOLD_BLOCK);
        for (int i = 0; i < 200; i++) f.step(l, t);
        check(near(f.get(a), f.get(b), .5) && f.get(a) + f.get(b) < 18 && f.get(a) + f.get(b) > 17, "a line shares: " + f.get(a) + " and " + f.get(b));
        // Hot iron lets go of everything.
        Ambient.takeLand(l, a, 200);
        double holds = f.get(b) + f.purse(l, a);
        put(l, b.above(), Blocks.LAVA);
        check(Metals.hot(l, b), "lava is hot");
        f.step(l, t);
        check(f.get(b) == 0, "past 770 degrees iron is empty");
        check(Ambient.land(l, a) >= Math.floor(holds) - 1, "the burst goes to the land: " + Ambient.land(l, a) + " of " + holds);
        for (int i = 0; i < 5; i++) for (int y = 0; y < 2; y++) put(l, a.east(i).above(y), Blocks.AIR);

        // Research, by a player who has no powers at all.
        var p = Mock.join(l, "scholar", 9.5, 290, 9.5);
        try {
            put(l, a.below(), Blocks.STONE);
            p.teleportTo(9.5, 290, 9.5);
            give(p, Items.IRON_INGOT, 8); give(p, Items.COPPER_INGOT, 5);
            Research.ask(p, new ScienceSync.Ask(false, "m1"));
            check(PlayerPoints.journal(p).getStringOr("sciNow", "").isEmpty(), "studying needs a desk");
            put(l, a.north(2), Science.DESK.get());
            Research.ask(p, new ScienceSync.Ask(false, "s2"));
            check(PlayerPoints.journal(p).getStringOr("sciNow", "").isEmpty(), "s2 needs s1 and f1");
            Research.quest(p, "m1");
            Research.ask(p, new ScienceSync.Ask(false, "m1"));
            check(PlayerPoints.journal(p).getIntOr("sciLeft", 0) == 2160 && p.getInventory().countItem(Items.IRON_INGOT) == 5, "a shortcut takes 40% off");
            Research.ask(p, new ScienceSync.Ask(true, "m1"));
            check(p.getInventory().countItem(Science.PARTS.get()) == 0, "nothing can be built before it is learned");
            for (int i = 0; i < 108; i++) Research.second(p);
            check(Research.knows(p, "m1"), "learned after its time");
            Research.ask(p, new ScienceSync.Ask(true, "m1"));
            check(p.getInventory().countItem(Science.PARTS.get()) == 2 && p.getInventory().countItem(Items.IRON_INGOT) == 3 && p.getInventory().countItem(Items.COPPER_INGOT) == 1, "building pays its cost");
        } finally {
            Mock.leave(p);
            put(l, a.below(), Blocks.AIR); put(l, a.north(2), Blocks.AIR);
        }
        return "science OK: 48 technologies, leaks, poles, cube law, shielding, copper lines, 770 degrees, research";
    }
    private static void give(net.minecraft.server.level.ServerPlayer p, Item item, int n) { p.getInventory().add(new ItemStack(item, n)); }

    /** Launch-test picture: a desk, two charged cores joined by copper, and a magnet on each side. */
    public static void display(net.minecraft.server.level.ServerPlayer p) {
        var l = p.level();
        var at = p.blockPosition().offset(-3, 0, -5);
        for (int x = -1; x < 9; x++) for (int z = -1; z < 3; z++) put(l, at.offset(x, -1, z), Blocks.SMOOTH_STONE);
        put(l, at, Science.DESK.get());
        var magnet = Science.MAGNET.get().defaultBlockState();
        l.setBlock(at.offset(2, 0, 0), magnet.setValue(BarMagnet.FACING, Direction.WEST), 3);
        put(l, at.offset(3, 0, 0), Blocks.IRON_BLOCK);
        for (int i = 4; i < 6; i++) put(l, at.offset(i, 0, 0), Blocks.COPPER_BLOCK.weathering().unaffected());
        put(l, at.offset(6, 0, 0), Blocks.IRON_BLOCK);
        l.setBlock(at.offset(7, 0, 1), magnet.setValue(BarMagnet.FACING, Direction.UP), 3);
        ManaField.of(l).set(at.offset(3, 0, 0), 18, l.getGameTime());
        ManaField.of(l).set(at.offset(6, 0, 0), 14, l.getGameTime());
        Research.sync(p, true);
    }
}
