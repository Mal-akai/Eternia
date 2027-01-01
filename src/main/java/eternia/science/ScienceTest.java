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
            check(!t.builds().isEmpty(), t.id() + " builds nothing");
            var used = new java.util.HashSet<>(t.samples().keySet());
            for (var b : t.builds()) { used.add(b.makes()); used.addAll(b.cost().keySet()); }
            for (String id : used) check(Research.item(id) != Items.AIR, t.id() + " uses unknown " + id);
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
        // Many blocks take turns: each has one a second, and none is left out.
        var turns = new ManaField();
        var row = new java.util.ArrayList<BlockPos>();
        for (int i = 0; i < 45; i++) { var q = a.offset(i % 3 * 2 - 2, 6 + i / 9 * 2, i / 3 % 3 * 2 - 2); row.add(q); put(l, q, Blocks.IRON_BLOCK); turns.set(q, 16, now); }
        for (int i = 0; i < 400; i++) turns.turn(l, now + (long) ManaField.HALF_LIFE + i % 19);
        long left = row.stream().filter(q -> turns.get(q) > 9).count();
        check(left == 0, left + " of 45 charged blocks never had their turn");
        for (var q : row) put(l, q, Blocks.AIR);
        // A Block of Star Metal works from the moment it is placed.
        l.setBlock(a.above(5), Science.STAR.get().defaultBlockState(), 3);
        check(ManaField.of(l).cells().contains(a.above(5).asLong()), "star metal is noticed when it is placed");
        put(l, a.above(5), Blocks.AIR);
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

        works(l, a);
        // How much server time 108 charged blocks wired together with copper take, once a second. Only logged.
        var many = new ManaField();
        for (int x = 0; x < 6; x++) for (int z = 0; z < 6; z++) for (int y = 0; y < 5; y++) put(l, a.offset(x, y, z), y % 2 == 0 ? Blocks.IRON_BLOCK : Blocks.COPPER_BLOCK.weathering().unaffected());
        for (int x = 0; x < 6; x++) for (int z = 0; z < 6; z++) for (int y = 0; y < 5; y += 2) many.set(a.offset(x, y, z), 9, t);
        for (int i = 0; i < 20; i++) many.step(l, t);
        long began = System.nanoTime();
        for (int i = 0; i < 20; i++) many.step(l, t);
        double ms = (System.nanoTime() - began) / 2e7;
        for (int x = 0; x < 6; x++) for (int z = 0; z < 6; z++) for (int y = 0; y < 5; y++) put(l, a.offset(x, y, z), Blocks.AIR);

        // Research, by a player who has no powers at all.
        var p = Mock.join(l, "scholar", 9.5, 290, 9.5);
        try {
            put(l, a.below(), Blocks.STONE);
            p.teleportTo(9.5, 290, 9.5);
            give(p, Items.IRON_INGOT, 8); give(p, Items.COPPER_INGOT, 5);
            Research.ask(p, new ScienceSync.Ask("m1", -1));
            check(PlayerPoints.journal(p).getStringOr("sciNow", "").isEmpty(), "studying needs a desk");
            put(l, a.north(2), Science.DESK.get());
            Research.ask(p, new ScienceSync.Ask("s2", -1));
            check(PlayerPoints.journal(p).getStringOr("sciNow", "").isEmpty(), "s2 needs s1 and f1");
            Research.quest(p, "m1");
            Research.ask(p, new ScienceSync.Ask("m1", -1));
            check(PlayerPoints.journal(p).getIntOr("sciLeft", 0) == 2160 && p.getInventory().countItem(Items.IRON_INGOT) == 5, "a shortcut takes 40% off");
            Research.ask(p, new ScienceSync.Ask("m1", 0));
            check(p.getInventory().countItem(Science.PARTS.get()) == 0, "nothing can be built before it is learned");
            for (int i = 0; i < 108; i++) Research.second(p);
            check(Research.knows(p, "m1"), "learned after its time");
            Research.ask(p, new ScienceSync.Ask("m1", 0));
            check(p.getInventory().countItem(Science.PARTS.get()) == 2 && p.getInventory().countItem(Items.IRON_INGOT) == 3 && p.getInventory().countItem(Items.COPPER_INGOT) == 1, "building pays its cost");
            check(Research.grant(p, "all") == 47 && Research.knows(p, "p2"), "granting everything");
            check(Research.clear(p, "m1") == 1 && !Research.knows(p, "m1") && Research.clear(p, "all") == 47, "clearing");
            // A spell from the east is caught by a ward on that side only, and a full ward lets the rest through.
            p.teleportTo(9.5, 290, 9.5);
            var ward = new BlockPos(11, 290, 9);
            put(l, ward, Science.WARD.get());
            var east = p.getEyePosition().add(9, 0, 0);
            check(Wards.soak(l, p, p.getEyePosition().add(-9, 0, 0), 5) == 0, "a ward behind you does nothing");
            check(near(Wards.soak(l, p, east, 5), 5, 1e-9) && near(ManaField.held(l, ward), 10, 1e-9), "a ward takes 2 Mana per damage");
            check(near(Wards.soak(l, p, east, 10), 4, 1e-9), "a full ward lets the rest through");
            put(l, ward, Blocks.AIR);
            arms(l, a, p);
            current(l, a, p);
            thinking(l, a, p);
            atoms(l, a, p);
            particles(l, a, p);
            garden(l, a, p);
            stars(l, a, p);
            automation(l, a); making(l, a);
            ManaField.of(l).step(l, l.getGameTime());
        } finally {
            Mock.leave(p);
            put(l, a.below(), Blocks.AIR); put(l, a.north(2), Blocks.AIR);
        }
        return "science OK: 48 technologies, leaks, poles, cube law, shielding, copper lines, 770 degrees, shafts, wheels, pump, steam, lathe, wards, crossbow, rifle, cannon, hoist, fast rails, airship, electricity, electromagnets, refining, minds, arcs, engines, research; " + many.cells().size() + " wired blocks take " + String.format("%.1f", ms) + " ms a second";
    }

    /** The Drill Rig takes ore and leaves rock, and the tubes put each thing where it belongs. */
    private static void automation(ServerLevel l, BlockPos a) {
        for (int x = -1; x < 2; x++) for (int z = -1; z < 2; z++) l.getChunk((a.getX() >> 4) + x, (a.getZ() >> 4) + z);
        var rig = a.above(20); var ore = rig.offset(2, -9, 1); var works = new Works();
        put(l, rig, Science.RIG.get()); put(l, ore, Blocks.DIAMOND_ORE);
        check(Automation.Rig.stopped(l, rig, works).contains("chest"), "a rig needs a chest");
        put(l, rig.east(), Blocks.BARREL);
        var barrel = (net.minecraft.world.Container) l.getBlockEntity(rig.east());
        check(Automation.Rig.stopped(l, rig, works) == null, "a rig that can work: " + Automation.Rig.stopped(l, rig, works));
        check(Automation.Rig.run(l, rig, works) == 0 && works.watts(rig) == 0, "no power, no ore");
        works.charge(rig, 4e5); check(Automation.Rig.run(l, rig, works) == 0 && near(works.cut(rig), 4e5, 1), "it saves up: " + works.cut(rig));
        double spent = 4e5; for (int i = 0; i < 40 && barrel.isEmpty(); i++) { works.charge(rig, 4e5); Automation.Rig.run(l, rig, works); spent += 4e5 - works.stored(rig); }
        check(barrel.countItem(Items.DIAMOND) == 1 && l.getBlockState(ore).is(Blocks.STONE) && spent >= 1e6 && spent < 1.5e6, "one diamond, no hole: " + barrel.getItem(0) + ", " + l.getBlockState(ore) + ", " + spent);
        // A full chest stops it and costs nothing.
        put(l, ore, Blocks.DIAMOND_ORE); works.program(rig, null); works.cut(rig, 0);
        for (int i = 0; i < barrel.getContainerSize(); i++) barrel.setItem(i, new ItemStack(Items.DIRT, 64));
        for (int i = 0; i < 5; i++) { works.charge(rig, 2e6); Automation.Rig.run(l, rig, works); }
        check(l.getBlockState(ore).is(Blocks.DIAMOND_ORE) && works.stored(rig) == 2e6, "a full chest: " + works.stored(rig));
        // Nothing left: it goes on below the bedrock, at ten times the price. How far it got is saved.
        barrel.clearContent(); works.program(rig, new Works.Program((99999L << 12) + ",7", "")); works.cut(rig, 0); int came = 0;
        for (int i = 0; i < 10; i++) { works.charge(rig, 2e6); came += Automation.Rig.run(l, rig, works); }
        check(came == 2 && !barrel.isEmpty() && Automation.Rig.Way.of(works, rig).mined() == 9, "below the bedrock: " + came);
        for (var x : java.util.List.of(ore, rig, rig.east())) put(l, x, Blocks.AIR);
        l.getEntitiesOfClass(net.minecraft.world.entity.item.ItemEntity.class, new net.minecraft.world.phys.AABB(rig).inflate(6)).forEach(net.minecraft.world.entity.Entity::discard);

        // A barrel, a blower, a line of tubes, and four ends: iron, an empty one, a hopper that knows nothing, and a labelled furnace.
        var b = a.above(20); var from = b.west(); works = new Works();
        put(l, from, Blocks.BARREL);
        for (int i = 1; i < 6; i++) put(l, b.east(i), Science.TUBE.get());
        var iron = b.offset(5, 1, 0); var empty = b.offset(2, 1, 0); var hopper = b.offset(3, -1, 0); var oven = b.offset(4, 0, 1);
        l.setBlock(b, Science.BLOWER.get().defaultBlockState(), 3);
        for (var q : java.util.List.of(iron, empty)) l.setBlock(q, Blocks.BARREL.defaultBlockState(), 3);
        for (var q : java.util.List.of(hopper, oven)) l.setBlock(q, Blocks.DROPPER.defaultBlockState(), 3);
        check(l.getBlockState(b.east(5)).getValue(net.minecraft.world.level.block.PipeBlock.UP) && l.getBlockState(b.east(1)).getValue(net.minecraft.world.level.block.PipeBlock.WEST) && !l.getBlockState(b.east(1)).getValue(net.minecraft.world.level.block.PipeBlock.UP), "tubes join what they feed");
        var frame = new net.minecraft.world.entity.decoration.ItemFrame(l, oven.south(), Direction.SOUTH); frame.setItem(new ItemStack(Items.RAW_IRON), false); l.addFreshEntity(frame);
        java.util.function.Function<BlockPos, net.minecraft.world.Container> box = q -> (net.minecraft.world.Container) l.getBlockEntity(q);
        box.apply(iron).setItem(0, new ItemStack(Items.IRON_INGOT));
        box.apply(from).setItem(0, new ItemStack(Items.IRON_INGOT, 20)); box.apply(from).setItem(1, new ItemStack(Items.RAW_IRON, 20)); box.apply(from).setItem(2, new ItemStack(Items.COBBLESTONE, 20));
        check(Automation.Blower.ends(l, b).size() == 4 && Automation.Blower.run(l, b, works) == 0, "four ends, no power: " + Automation.Blower.ends(l, b).size());
        int moved = 0; for (int i = 0; i < 3; i++) { works.charge(b, 8000); int n = Automation.Blower.run(l, b, works); check(n <= 32 && near(works.stored(b), 8000 - 250 * n, 1), "250 joules each"); moved += n; }
        check(moved == 60 && box.apply(from).isEmpty() && box.apply(iron).countItem(Items.IRON_INGOT) == 21 && box.apply(oven).countItem(Items.RAW_IRON) == 20 && box.apply(empty).countItem(Items.COBBLESTONE) == 20 && box.apply(hopper).isEmpty(),
            "sorted: " + moved + " moved, " + box.apply(iron).countItem(Items.IRON_INGOT) + " iron, " + box.apply(oven).countItem(Items.RAW_IRON) + " raw, " + box.apply(empty).countItem(Items.COBBLESTONE) + " stone");
        frame.discard();
        for (var q : java.util.List.of(iron, empty, hopper, oven, from)) { box.apply(q).clearContent(); put(l, q, Blocks.AIR); }
        for (int i = 0; i < 6; i++) put(l, b.east(i), Blocks.AIR);
    }

    /** The Arc Furnace smelts, the Assembler makes what it was shown, and a Blower brings each only what it can use. */
    private static void making(ServerLevel l, BlockPos a) {
        var oven = a.above(20); var bench = oven.east(3); var works = new Works(); var real = Works.of(l);
        java.util.function.Function<BlockPos, net.minecraft.world.Container> box = q -> (net.minecraft.world.Container) l.getBlockEntity(q);
        for (var q : java.util.List.of(oven, bench)) { put(l, q, q == oven ? Science.ARC_FURNACE.get() : Science.ASSEMBLER.get()); put(l, q.above(), Blocks.DROPPER); put(l, q.below(), Blocks.BARREL); }
        var furnace = Science.ARC_FURNACE.get(); var maker = Science.ASSEMBLER.get();
        box.apply(oven.above()).setItem(0, new ItemStack(Items.DIRT)); box.apply(oven.above()).setItem(1, new ItemStack(Items.RAW_IRON, 20));
        works.charge(oven, 1e6);
        check(furnace.run(l, oven, works) == 10 && box.apply(oven.below()).countItem(Items.IRON_INGOT) == 10 && box.apply(oven.above()).countItem(Items.DIRT) == 1, "a megawatt smelts 10 a second: " + box.apply(oven.below()).getItem(0));
        works.charge(oven, 6e4); check(furnace.run(l, oven, works) == 0 && near(works.cut(oven), 6e4, 1), "a little power is saved up");
        works.charge(oven, 6e4); check(furnace.run(l, oven, works) == 1 && near(works.cut(oven), 2e4, 1), "and used: " + works.cut(oven));
        for (int i = 0; i < 27; i++) box.apply(oven.below()).setItem(i, new ItemStack(Items.DIRT, 64));
        works.charge(oven, 1e6); check(furnace.run(l, oven, works) == 0 && works.stored(oven) == 1e6, "a full barrel costs nothing: " + works.stored(oven));
        check(furnace.wants(l, oven, new ItemStack(Items.RAW_GOLD, 5)) == 5 && furnace.wants(l, oven, new ItemStack(Items.OAK_LOG)) == 0 && furnace.wants(l, oven, new ItemStack(Items.REDSTONE)) == 0, "it asks for raw metal only");

        // Shown an iron door: 6 ingots make 3. Shown an ingot twice: from nuggets, then from a block, or the other way round.
        check(Automation.Assembler.learn(l, bench, new ItemStack(Items.BEDROCK), real).startsWith("{-") && maker.wants(l, bench, new ItemStack(Items.IRON_INGOT)) == 0, "nobody makes bedrock");
        String one = Automation.Assembler.learn(l, bench, new ItemStack(Items.IRON_INGOT), real), two = Automation.Assembler.learn(l, bench, new ItemStack(Items.IRON_INGOT), real);
        check(!one.equals(two) && one.contains("way 1 of"), "two ways to an ingot: " + one + " / " + two);
        String said = Automation.Assembler.learn(l, bench, new ItemStack(Items.IRON_DOOR), real);
        check(said.contains("3 Iron Door") && said.contains("6 Iron Ingot"), "what it says: " + said);
        check(maker.wants(l, bench, new ItemStack(Items.IRON_INGOT, 64)) == 48 && maker.wants(l, bench, new ItemStack(Items.GOLD_INGOT)) == 0, "it asks for eight doors' worth");
        box.apply(bench.above()).setItem(0, new ItemStack(Items.IRON_INGOT, 13)); works.charge(bench, 2e5);
        check(maker.run(l, bench, works) == 2 && box.apply(bench.below()).countItem(Items.IRON_DOOR) == 6 && box.apply(bench.above()).countItem(Items.IRON_INGOT) == 1 && near(works.stored(bench), 1e5, 1), "two rounds of doors: " + box.apply(bench.below()).getItem(0) + ", " + works.stored(bench));
        // A cake gives its buckets back.
        Automation.Assembler.learn(l, bench, new ItemStack(Items.CAKE), real); var top = box.apply(bench.above()); top.clearContent();
        int k = 0; for (var x : new net.minecraft.world.item.Item[] {Items.MILK_BUCKET, Items.MILK_BUCKET, Items.MILK_BUCKET}) top.setItem(k++, new ItemStack(x));
        top.setItem(k++, new ItemStack(Items.SUGAR, 2)); top.setItem(k++, new ItemStack(Items.EGG)); top.setItem(k, new ItemStack(Items.WHEAT, 3));
        check(maker.run(l, bench, works) == 1 && box.apply(bench.below()).countItem(Items.CAKE) == 1 && box.apply(bench.below()).countItem(Items.BUCKET) == 3 && top.isEmpty(), "cake and three buckets");
        for (var q : java.util.List.of(oven, bench)) { for (var o : java.util.List.of(q.above(), q.below())) { box.apply(o).clearContent(); put(l, o, Blocks.AIR); } put(l, q, Blocks.AIR); }
    }

    /** Shaft power, wheels, the pump, the lathe and the boiler. */
    private static void works(ServerLevel l, BlockPos a) {
        check(near(Works.windPower(10) / Works.windPower(5), 8, 1e-9), "wind power goes with the cube of speed");
        check(Works.windPower(8) < .593 * .5 * Works.AIR * Works.SWEPT * 512, "no wheel beats Betz");
        // Boiler, 3 shafts, a gearbox round the corner, a pump that lifts Mana from one iron block into another.
        var w = new Works();
        var shaft = Science.SHAFT.get().defaultBlockState();
        for (int i = 1; i < 4; i++) l.setBlock(a.east(i), shaft.setValue(Machines.Shaft.AXIS, Direction.Axis.X), 2);
        put(l, a.east(4), Science.GEARBOX.get());
        var pump = a.east(4).above();
        l.setBlock(pump, Science.PUMP.get().defaultBlockState().setValue(Machines.Pump.FACING, Direction.EAST), 2);
        put(l, pump.west(), Blocks.IRON_BLOCK); put(l, pump.east(), Blocks.IRON_BLOCK);
        var to = Works.reach(l, a, null);
        check(to.size() == 1 && near(to.get(pump), .97 * Math.pow(.99, 3), 1e-9), "shafts and gearboxes: " + to);
        check(Works.reach(l, a, Direction.Axis.Z).isEmpty(), "a wheel only turns its own axle");
        l.setBlock(a.east(2), shaft.setValue(Machines.Shaft.AXIS, Direction.Axis.Y), 2);
        check(Works.reach(l, a, null).isEmpty(), "a shaft carries nothing sideways");
        l.setBlock(a.east(2), shaft.setValue(Machines.Shaft.AXIS, Direction.Axis.X), 2);
        double used = w.send(l, a, null, 3000);
        check(near(used, 3000, 1) && near(w.stored(pump), 3000 * to.get(pump), 1), "power arrives: " + w.stored(pump));
        var f = new ManaField();
        f.set(pump.west(), 9, l.getGameTime()); f.set(pump.east(), 13.5, l.getGameTime());
        double n = f.pump(l, pump.west(), pump.east(), 3000);
        check(near(n, 1, 1e-6) && near(ManaField.lastWork, 3000, 1e-6), "uphill by a quarter costs 3 kilojoules: " + n);
        check(near(f.get(pump.west()) + f.get(pump.east()), 22.5, 1e-9), "a pump makes no Mana");
        // Steam: real tables say 180 degrees for 10 bar.
        var b = w.boiler(a);
        b.temp = 180; b.water = 50;
        check(near(Works.pressure(b), 10, .6), "steam pressure: " + Works.pressure(b));
        check(Works.efficiency(180) > .05 && Works.efficiency(180) < .1, "early engines turn 5 to 10% into work");
        put(l, a, Blocks.STONE);
        b.burn = 1e6; b.temp = 15;
        double joules = 0;
        for (int i = 0; i < 300; i++) { w.charge(pump, 0); check(w.steam(l, a), "a boiler with its valve set is safe"); joules += w.watts(a); }
        check(b.water < 50 && b.water > 5 && joules > 0 && Works.pressure(b) < 11, "a boiler works: " + b.water + " kg, " + joules + " J, " + Works.pressure(b) + " bar");
        // Whatever it gives is less than the coal it burnt.
        check(joules < .1 * 300 * Works.COAL / Works.BURN, "no free energy: " + joules);
        b.shut = true; b.water = 40;
        boolean whole = true;
        w.charge(pump, 8000);
        for (int i = 0; i < 300 && whole; i++) whole = w.steam(l, a);
        check(!whole && l.getBlockState(a).isAir(), "a shut valve bursts the boiler");
        b = w.boiler(a);
        b.temp = 500;
        check(!w.fill(l, a, b, 50), "water on red-hot plates bursts it too");
        // Lathe.
        var at = a.east(2).above(4);
        put(l, at.below(), Blocks.BARREL); put(l, at, Science.LATHE.get()); put(l, at.above(), Blocks.DROPPER);
        var in = (net.minecraft.world.Container) l.getBlockEntity(at.above());
        var out = (net.minecraft.world.Container) l.getBlockEntity(at.below());
        in.setItem(0, new ItemStack(Items.IRON_INGOT, 4)); in.setItem(1, new ItemStack(Items.COPPER_INGOT, 1));
        for (int i = 0; i < 40; i++) { w.charge(at, 1000); w.lathe(l, at); }
        check(out.countItem(Science.PARTS.get()) == 3 && in.countItem(Items.IRON_INGOT) == 2, "20 kilojoules make 3 parts: " + out.countItem(Science.PARTS.get()));
        in.clearContent(); out.clearContent();
        // Wheels.
        put(l, at, Blocks.AIR); put(l, at.above(), Blocks.AIR); put(l, at.below(), Blocks.AIR);
        l.setBlock(at, Science.WATER.get().defaultBlockState(), 2);
        check(Works.waterWheel(l, at, Direction.Axis.X) == 0, "a dry water wheel stands still");
        for (int y = -1; y < 2; y++) l.setBlock(at.south(2).above(y), net.minecraft.world.level.material.Fluids.WATER.getFlowing(8, true).createLegacyBlock(), 2);
        check(near(Works.waterWheel(l, at, Direction.Axis.X), 2060, 1), "water falling 3 metres: " + Works.waterWheel(l, at, Direction.Axis.X));
        check(Works.windWheel(l, at, Direction.Axis.X) > 0, "wind up here: " + Works.blocked(l, at, Direction.Axis.X, false));
        put(l, at.north(), Blocks.STONE);
        check(Works.windWheel(l, at, Direction.Axis.X) == 0, "a blocked wheel stands still");
        for (var q : BlockPos.betweenClosed(a.offset(-1, -1, -1), a.offset(6, 7, 3))) put(l, q, Blocks.AIR);
    }

    /** Weapons, the hoist, rails and the airship. The player stands at a, untouched by anything else. */
    private static void arms(ServerLevel l, BlockPos a, net.minecraft.server.level.ServerPlayer p) {
        // On a used world the creatures of a chunk load in the background, and until then nothing in it can be hit.
        l.waitForEntities(net.minecraft.world.level.ChunkPos.containing(a), 1);
        check(near(Guns.Repeater.speed() * 20, 51.6, .1), "a spring gives back what the crank put in: " + Guns.Repeater.speed());
        // Rifle: load by holding, then a golem 5 blocks away takes the hit. Speed and energy fall on the way.
        var gun = new ItemStack(Science.RIFLE.get());
        give(p, Items.GUNPOWDER, 1); give(p, Science.COPPER_SHOT.get(), 1);
        Science.RIFLE.get().finishUsingItem(gun, l, p);
        check(Guns.loaded(gun).equals("c") && p.getInventory().countItem(Items.GUNPOWDER) == 0 && p.getInventory().countItem(Science.COPPER_SHOT.get()) == 0, "loading takes powder and shot");
        p.setYRot(-90); p.setXRot(0);
        var foe = net.minecraft.world.entity.EntityTypes.IRON_GOLEM.create(l, net.minecraft.world.entity.EntitySpawnReason.COMMAND);
        foe.setNoAi(true); foe.setNoGravity(true); foe.setPos(a.getX() + 5.5, a.getY(), a.getZ() + .5);
        l.addFreshEntity(foe);
        float health = foe.getHealth();
        var shot = new Shots.Shot(p, p.getEyePosition(), p.getLookAngle().scale(Guns.Rifle.SPEED), Guns.Rifle.IRON, .0035, 0, 0);
        for (int i = 0; i < 5 && Shots.fly(l, shot); i++) {}
        check(near(health - foe.getHealth(), 20, .5), "a rifle hits for 20: " + (health - foe.getHealth()));
        var far = new Shots.Shot(null, new net.minecraft.world.phys.Vec3(9.5, 300, 9.5), new net.minecraft.world.phys.Vec3(0, 10, 0), 20, .01, 0, 0);
        Shots.fly(l, far);
        check(near(far.v.y, 10 * Math.exp(-.1) - Shots.FALL, 1e-6) && near(far.hit(), 20 * Math.pow(far.v.length() / 10, 2), 1e-6), "drag and gravity: " + far.v);
        // Two bolts five ticks apart both count.
        foe.setHealth(100); foe.damageCooldownTime = 0;
        for (int i = 0; i < 2; i++) {
            var bolt = Guns.Repeater.shoot(l, p, new ItemStack(Science.REPEATER.get()), false);
            foe.hurtServer(l, l.damageSources().arrow(bolt, p), 5);
            bolt.discard();
            for (int t = 0; t < Guns.Repeater.SHOT && foe.damageCooldownTime > 0; t++) foe.damageCooldownTime--;
        }
        check(near(foe.getHealth(), 90, .1), "a burst of bolts: " + foe.getHealth());
        // Cannon: takes powder and ball, and three times the powder is not three times the speed.
        var at = a.above(6);
        put(l, at.below(), Blocks.BARREL);
        put(l, at, Science.CANNON.get());
        var box = (net.minecraft.world.Container) l.getBlockEntity(at.below());
        box.setItem(0, new ItemStack(Items.GUNPOWDER, 5)); box.setItem(1, new ItemStack(Science.BALL.get(), 1));
        var cannon = l.getBlockState(at).setValue(Machines.Cannon.FACING, Direction.EAST);
        foe.setHealth(100); foe.damageCooldownTime = 0; foe.setPos(a.getX() + 5.5, a.getY() + 5, a.getZ() + .5);
        var ball = Machines.Cannon.fire(l, at, cannon, 3);
        check(ball != null && box.countItem(Items.GUNPOWDER) == 2 && box.countItem(Science.BALL.get()) == 0 && near(ball.muzzle * 20, 69.3, .1), "a cannon uses what it fires");
        for (int i = 0; i < 40 && !foe.isDeadOrDying() && foe.getHealth() == 100; i++) Shots.tick(l);
        check(foe.getHealth() < 60 && foe.getHealth() > 50, "a cannonball hits: " + foe.getHealth());
        check(Machines.Cannon.fire(l, at, cannon, 1) == null, "no ball, no shot");
        box.clearContent(); foe.discard();
        put(l, at, Blocks.AIR); put(l, at.below(), Blocks.AIR);
        // Hoist: 1 kilowatt lifts one person at about a metre a second, and the work comes out of what it was sent.
        check(near(Transport.speed(1000, 1), 1.02, .01) && near(Transport.speed(1000, 2), .51, .01) && Transport.speed(1e6, 1) == Transport.FAST, "pulleys trade speed for load");
        var hoist = new BlockPos(9, 298, 10);
        put(l, hoist, Science.HOIST.get());
        for (int i = 1; i < 9; i++) put(l, hoist.below(i), Blocks.IRON_CHAIN);
        check(Transport.chain(l, hoist) == 8, "chain");
        p.setShiftKeyDown(false); p.setOnGround(false); p.teleportTo(9.5, 290.5, 9.5);
        Works.of(l).charge(hoist, 1000);
        Transport.hoist(l, hoist);
        check(near(p.getDeltaMovement().y, 1.02 / 20, .001) && near(Works.of(l).stored(hoist), 950, 1), "rising: " + p.getDeltaMovement() + ", " + Works.of(l).stored(hoist) + " joules left");
        Works.of(l).charge(hoist, 0);
        Transport.hoist(l, hoist);
        check(p.getDeltaMovement().y == 0, "without power it holds");
        for (int i = 0; i < 9; i++) put(l, hoist.below(i), Blocks.AIR);
        // Fast rails: a cart's full speed counts on them, except just before they end.
        var rail = a.east(3);
        for (int i = 0; i < 6; i++) { put(l, rail.east(i).below(), Blocks.STONE); l.setBlock(rail.east(i), Science.RAIL.get().defaultBlockState().setValue(net.minecraft.world.level.block.RailBlock.SHAPE, net.minecraft.world.level.block.state.properties.RailShape.EAST_WEST), 2); }
        var cart = net.minecraft.world.entity.EntityTypes.MINECART.create(l, net.minecraft.world.entity.EntitySpawnReason.COMMAND);
        cart.setPos(rail.getX() + .5, rail.getY() + .06, rail.getZ() + .5); cart.setDeltaMovement(.9, 0, 0);
        double x = cart.getX();
        Transport.more(l, cart);
        check(near(cart.getX() - x, .5, .01), "a cart goes faster on fast rails: " + (cart.getX() - x));
        cart.setPos(rail.getX() + 5.5, rail.getY() + .06, rail.getZ() + .5); cart.setDeltaMovement(.9, 0, 0);
        x = cart.getX();
        Transport.more(l, cart);
        check(cart.getX() == x, "it brakes for the end of the line");
        cart.discard();
        for (int i = 0; i < 6; i++) { put(l, rail.east(i), Blocks.AIR); put(l, rail.east(i).below(), Blocks.AIR); }
        // Airship: real balloons lift about 300 grams a cubic metre at 100 degrees.
        check(near(Airship.lift(100) / Airship.VOLUME, .27, .01) && near(Airship.lift(Airship.balance(2)), Airship.SHIP + 2 * Airship.CREW, .01), "hot air lift: " + Airship.lift(100));
        check(Airship.lift(100) > Airship.SHIP + Airship.SEATS * Airship.CREW, "it lifts a full crew");
        var ship = new Airship(Science.AIRSHIP.get(), l);
        ship.setPos(9.5, 292, 9.5);
        var still = net.minecraft.world.phys.Vec3.ZERO;
        var burn = new net.minecraft.world.entity.player.Input(false, false, false, false, true, false, false);
        for (int i = 0; i < 20; i++) ship.fly(l, burn, still);
        check(ship.heat() == 15 && ship.getY() < 292, "no coal, no lift: " + ship.heat());
        ship.setItem(0, new ItemStack(Items.COAL, 16));
        ship.setPos(9.5, 292, 9.5);
        ship.heat(70);
        double y = ship.getY();
        for (int i = 0; i < 100; i++) ship.fly(l, burn, still);
        check(ship.getY() > y + 3 && ship.heat() > 74 && ship.heat() < 76, "it stops falling and climbs: " + (ship.getY() - y) + " blocks at " + ship.heat());
        check(near(16 - Works.count(ship.getItemStacks()) - ship.fuel / Works.COAL, 100 * Airship.BURNER / 20 / Works.COAL, .01), "coal burnt: " + Works.count(ship.getItemStacks()));
        double z = ship.getZ();
        ship.setYRot(0);
        for (int i = 0; i < 400; i++) ship.fly(l, new net.minecraft.world.entity.player.Input(true, false, false, false, false, false, false), still);
        check(ship.getZ() > z + 60 && ship.getZ() < z + 130, "engine: " + (ship.getZ() - z) + " blocks in 20 seconds");
        ship.clearContent(); ship.discard();
        p.teleportTo(9.5, 290, 9.5);
    }

    /** Age 3: electricity and what runs on it, the scanner, the gauntlet and the engines. */
    private static void current(ServerLevel l, BlockPos a, net.minecraft.server.level.ServerPlayer p) {
        // 10 metres of cable at 16 kilowatts: 67 amperes through .14 ohms lose 610 watts.
        check(near(16000 * (1 - Grid.arrives(16000, 10)), Math.pow(16000 / 240., 2) * Grid.OHMS * 10, 1e-6) && near(Grid.OHMS, .01376, 1e-5), "cable heat goes with the square of the current");
        var w = new Works();
        var gen = Science.GENERATOR.get().defaultBlockState().setValue(Grid.Generator.FACING, Direction.WEST);   // white end to the east
        l.setBlock(a, gen, 2);
        for (int i = 1; i < 4; i++) put(l, a.above(i), Science.CABLE.get());
        put(l, a.above(3).south(), Science.CABLE.get());
        put(l, a.above(3).south(2), Science.LATHE.get());
        put(l, a.above(4), Science.REFINERY.get());
        var to = Grid.reach(l, a, 4000);
        check(to.size() == 2 && near(to.get(a.above(4)), Grid.arrives(4000, 3), 1e-9), "cable turns corners and finds machines: " + to);
        check(Works.reach(l, a, null).isEmpty(), "cable carries no turning power");
        var f = new ManaField();
        w.charge(a, 3000);
        Grid.Generator.generate(l, a, Direction.WEST, w, f);
        double got = w.stored(a.above(4)) + w.stored(a.above(3).south(2));
        check(got > 2650 && got < 2700 && near(w.stored(a), 0, 1), "nine tenths of the work comes out: " + got);
        // Mana running through it: 18 kilojoules per full block at most, never more than the pump put in.
        put(l, a.east(), Blocks.IRON_BLOCK);
        f.set(a.east(), 18, l.getGameTime());
        double made = 0;
        for (int i = 0; i < 400; i++) { w.charge(a.above(4), 0); w.charge(a.above(3).south(2), 0); Grid.Generator.generate(l, a, Direction.WEST, w, f); made += w.watts(a); }
        double pumped = 0;
        for (double n = 0; n < 18; n += .1) pumped += .1 * Works.lift(0, n / 18);
        check(made > 15000 && made < pumped * .5 && f.get(a.east()) < 1, "Mana gives back less than it cost: " + made + " of " + pumped);
        l.setBlock(a.east(2), Science.MAGNET.get().defaultBlockState().setValue(BarMagnet.FACING, Direction.EAST), 2);
        f.set(a.east(), 18, l.getGameTime());
        check(f.fall(l, a.east(), a.west(), 1e5) == 0, "a magnet's own Mana gives no power");
        put(l, a.east(2), Blocks.AIR);
        // Refinery: 2 raw iron make 3 ingots, or 4 with a point of Mana to sort them.
        var mill = a.above(4);
        put(l, mill.above(), Blocks.DROPPER);
        put(l, mill.below(), Blocks.BARREL);
        var in = (net.minecraft.world.Container) l.getBlockEntity(mill.above());
        var out = (net.minecraft.world.Container) l.getBlockEntity(mill.below());
        in.setItem(0, new ItemStack(Items.RAW_IRON, 4));
        for (int i = 0; i < 10; i++) { w.charge(mill, 4000); Grid.Refinery.refine(l, mill, w, f); }
        check(out.countItem(Items.IRON_INGOT) == 3 && in.countItem(Items.RAW_IRON) == 2, "40 kilojoules refine 2 raw iron: " + out.countItem(Items.IRON_INGOT));
        put(l, mill.east(), Blocks.IRON_BLOCK);
        f.set(mill.east(), 10, l.getGameTime());
        for (int i = 0; i < 10; i++) { w.charge(mill, 4000); Grid.Refinery.refine(l, mill, w, f); }
        check(out.countItem(Items.IRON_INGOT) == 7 && near(f.get(mill.east()), 9, 1e-6), "Mana sorts the ore: " + out.countItem(Items.IRON_INGOT));
        in.setItem(0, new ItemStack(eternia.forging.Forging.MAGISTEEL.get(), 2));
        for (int i = 0; i < 30; i++) { w.charge(mill, 4000); Grid.Refinery.refine(l, mill, w, f); }
        check(out.countItem(eternia.forging.Forging.PURE.get()) == 1, "Pure Mythril");
        in.clearContent(); out.clearContent();
        for (var q : BlockPos.betweenClosed(a.offset(-1, 0, 0), a.offset(2, 5, 2))) put(l, q, Blocks.AIR);

        // Electromagnet: four times the power for twice the pull; redstone swaps its poles; the coil pays for what it lifts.
        check(near(Grid.Electromagnet.watts(8), 4000, 1e-9) && near(Grid.Electromagnet.strength(1000), 4, 1e-9), "field and current");
        var real = Works.of(l);
        var coil = a.east(2);
        var magnet = Science.ELECTROMAGNET.get().defaultBlockState().setValue(Grid.Electromagnet.FACING, Direction.EAST).setValue(Grid.Electromagnet.LEVEL, 3);
        put(l, a, Blocks.IRON_BLOCK);
        l.setBlock(coil, magnet, 2);
        check(ManaField.pull(l, a) == 0, "no current, no pull");
        real.charge(coil, 4000);
        ((Grid.Electromagnet) Science.ELECTROMAGNET.get()).work(magnet, l, coil);
        check(near(ManaField.pull(l, a), 1, 1e-9) && real.stored(coil) == 0, "8 magnets at 2 blocks pull like one that touches: " + ManaField.pull(l, a));
        var field = new ManaField();
        Ambient.giveLand(l, a, 100);
        field.set(a, 0, l.getGameTime() - 20);
        field.step(l, l.getGameTime());
        check(field.get(a) == 0, "no work, no Mana: " + field.get(a));
        real.charge(coil, 4000);
        field.set(a, 0, l.getGameTime() - 20);
        field.step(l, l.getGameTime());
        check(field.get(a) > 1 && near(4000 - real.stored(coil), field.get(a) * 4000 * field.get(a) / 18, 1), "lifting Mana is work: " + field.get(a) + " for " + (4000 - real.stored(coil)));
        l.setBlock(coil, magnet.setValue(Grid.Electromagnet.POWERED, true), 2);
        check(ManaField.pull(l, a) < -.9, "swapped poles push: " + ManaField.pull(l, a));
        l.waitForEntities(net.minecraft.world.level.ChunkPos.containing(a), 1);
        put(l, a, Blocks.AIR);
        var nail = new net.minecraft.world.entity.item.ItemEntity(l, coil.getX() - 1.5, coil.getY() + .4, coil.getZ() + .5, new ItemStack(Items.IRON_INGOT), 0, 0, 0);
        var stick = new net.minecraft.world.entity.item.ItemEntity(l, coil.getX() - 1.5, coil.getY() + .4, coil.getZ() + .5, new ItemStack(Items.COPPER_INGOT), 0, 0, 0);
        l.addFreshEntity(nail); l.addFreshEntity(stick);
        Grid.Electromagnet.drag(l, coil, Direction.WEST, 8);
        check(nail.getDeltaMovement().x > .1 && stick.getDeltaMovement().x == 0, "iron is pulled and copper is not: " + nail.getDeltaMovement());
        nail.discard(); stick.discard();
        put(l, coil, Blocks.AIR);
        real.forget(coil);

        // Arcs. A wet golem takes half as much again; metal clothes help; the coil leaves idle air alone.
        check(near(Grid.Coil.spark(16000), 5.46, .01), "Freau's rule");
        var first = golem(l, a.getX() + 4.5, a.getY(), a.getZ() + .5);
        var next = golem(l, a.getX() + 7.5, a.getY(), a.getZ() + .5);
        p.teleportTo(9.5, 290, 9.5); p.setYRot(-90); p.setXRot(0);
        var glove = new ItemStack(Science.GAUNTLET.get());
        check(!Arcs.Gauntlet.fire(l, p, glove, first), "no Mana, no arc");
        Arcs.Gauntlet.mana(glove, 100);
        check(near(Arcs.Gauntlet.mana(glove), 54, 1e-9) && Arcs.Gauntlet.aim(l, p) == first, "it aims at the nearest in sight: " + Arcs.Gauntlet.aim(l, p));
        double done = Arcs.strike(l, p.getEyePosition(), first, 6, Arcs.Tip.LIGHTNING, l.damageSources().indirectMagic(p, p), 3, e -> true);
        check(near(done, 6 + 4.2, .01) && first.getHealth() < 95 && next.getHealth() < 97, "lightning jumps on: " + done);
        first.damageCooldownTime = 0;
        check(Arcs.Gauntlet.fire(l, p, glove, first) && near(Arcs.Gauntlet.mana(glove), 42, .01), "2 Mana a point: " + Arcs.Gauntlet.mana(glove));
        Arcs.Gauntlet.tip(glove, Arcs.Tip.ICE);
        first.damageCooldownTime = 0;
        Arcs.strike(l, p.getEyePosition(), first, 6, Arcs.Tip.ICE, l.damageSources().indirectMagic(p, p), 1, e -> true);
        check(first.hasEffect(net.minecraft.world.effect.MobEffects.SLOWNESS), "ice slows");
        first.damageCooldownTime = 0;
        float before = first.getHealth();
        check(Arcs.discharge(l, new net.minecraft.world.phys.Vec3(a.getX() + 4.5, a.getY() + 4, a.getZ() + .5), 5, 8) && first.getHealth() < before, "a coil strikes what is near");
        put(l, a.east(4).above(4), Blocks.LIGHTNING_ROD.weathering().unaffected());
        before = first.getHealth(); first.damageCooldownTime = 0;
        check(Arcs.discharge(l, new net.minecraft.world.phys.Vec3(a.getX() + 4.5, a.getY() + 5.2, a.getZ() + .5), 5, 8) && first.getHealth() == before, "a lightning rod takes it");
        put(l, a.east(4).above(4), Blocks.AIR);
        next.discard();
        check(!Arcs.discharge(l, new net.minecraft.world.phys.Vec3(a.getX() + 4.5, a.getY() + 9, a.getZ() + .5), 5, 8), "nothing in reach");

        // Minds.
        check(Minds.threats(p).isEmpty(), "a calm golem is no threat");
        first.setTarget(p);
        check(Minds.wants(first) == p && Minds.read(first, p).contains("you") && Minds.side(p, first).equals("ahead"), "it reads who is angry: " + Minds.read(first, p) + ", " + Minds.side(p, first));
        p.setYRot(90);
        check(Minds.side(p, first).equals("behind you"), "behind: " + Minds.side(p, first));
        first.discard();
        var cat = net.minecraft.world.entity.EntityTypes.CREEPER.create(l, net.minecraft.world.entity.EntitySpawnReason.COMMAND);
        check(Minds.fears(cat).stream().anyMatch(s -> s.toLowerCase(java.util.Locale.ROOT).contains("cat")), "creepers fear cats: " + Minds.fears(cat));
        for (int i = 0; i < 10; i++) Research.studied(p, java.util.List.of(net.minecraft.world.entity.EntityTypes.COW, net.minecraft.world.entity.EntityTypes.PIG).get(i % 2).create(l, net.minecraft.world.entity.EntitySpawnReason.COMMAND));
        check(Research.list(PlayerPoints.journal(p), "sciSeen").size() == 2, "each kind counts once");

        engines(l, a);
    }
    private static net.minecraft.world.entity.animal.golem.IronGolem golem(ServerLevel l, double x, double y, double z) {
        var g = net.minecraft.world.entity.EntityTypes.IRON_GOLEM.create(l, net.minecraft.world.entity.EntitySpawnReason.COMMAND);
        g.setNoAi(true); g.setNoGravity(true); g.setPos(x, y, z);
        l.addFreshEntity(g);
        return g;
    }
    /** Age 4: batteries, the Coilgun, the Spell Breaker, the Exo-Suit, the Rune Computer and golems with orders. */
    private static void thinking(ServerLevel l, BlockPos a, net.minecraft.server.level.ServerPlayer p) {
        // Half of 4 kilojoules a point: 80 Mana are 160 kilojoules, and half the Mana is a quarter of that.
        check(near(Packs.FULL, 160_000, 1e-6) && near(Packs.joules(40), 40_000, 1e-6) && near(Packs.mana(40_000), 40, 1e-9), "a battery's energy goes with the square of its Mana");
        for (int x = -1; x < 12; x++) for (int z = -1; z < 6; z++) for (int y = 0; y < 6; y++) put(l, a.offset(x, y, z), Blocks.AIR);
        var w = new Works();
        var f = new ManaField();
        put(l, a, Science.GENERATOR.get()); put(l, a.above(), Science.CABLE.get()); put(l, a.above(2), Science.BATTERY.get()); put(l, a.above().east(), Science.LATHE.get());
        var pack = a.above(2);
        Ambient.giveLand(l, a, 200);
        double land = Ambient.land(l, a) + f.purse(l, a), given = 0;
        w.charge(a.above().east(), 2000);   // the lathe has all it wants
        for (int i = 0; i < 5; i++) { w.charge(a, 4000); Grid.Generator.generate(l, a, Direction.WEST, w, f); given += w.watts(a); Packs.Battery.work(l, pack, w, f); }
        check(w.pack(pack) > given * .85 && w.pack(pack) < given * .96, "a battery takes what is left over: " + w.pack(pack) + " of " + given);
        check(near(land - Ambient.land(l, a) - f.purse(l, a), Packs.mana(w.pack(pack)), .01), "its Mana comes out of the land");
        put(l, a, Blocks.AIR);
        double before = w.pack(pack);
        w.charge(a.above().east(), 0); w.charge(pack, 0);
        Packs.Battery.work(l, pack, w, f);
        check(near(w.stored(a.above().east()), 2000, 2) && near(before - w.pack(pack), 2000 / Packs.KEEPS, 3), "it feeds a machine that runs short: " + w.stored(a.above().east()));
        check(near(land - Ambient.land(l, a) - f.purse(l, a), Packs.mana(w.pack(pack)), .01), "and its Mana goes home");
        // Mined, it keeps its charge.
        Works.of(l).pack(pack, 50_000);
        l.waitForEntities(net.minecraft.world.level.ChunkPos.containing(a), 1);
        l.removeBlock(pack, false);
        var lying = l.getEntitiesOfClass(net.minecraft.world.entity.item.ItemEntity.class, new net.minecraft.world.phys.AABB(pack).inflate(2), e -> e.getItem().is(Science.BATTERY_ITEM.get()));
        check(lying.size() == 1 && near(Packs.joules(lying.getFirst().getItem()), 50_000, 1), "a mined battery keeps its charge");
        lying.forEach(net.minecraft.world.entity.Entity::discard);
        put(l, a.above(), Blocks.AIR); put(l, a.above().east(), Blocks.AIR);

        var bag = p.getInventory();
        bag.clearContent();
        check(!Packs.draw(l, p, 1), "nothing to draw from");
        var one = Packs.joules(new ItemStack(Science.BATTERY_ITEM.get()), 10_000); var two = Packs.joules(new ItemStack(Science.BATTERY_ITEM.get()), 100_000);
        bag.setItem(9, one); bag.setItem(10, two);
        check(Packs.draw(l, p, 30_000) && Packs.joules(one) == 0 && near(Packs.joules(two), 80_000, 1) && !Packs.draw(l, p, 90_000), "the emptiest goes first: " + Packs.joules(two));

        // Coilgun: 9 of 30 kilojoules reach a 20 gram slug. It goes through one body into the next.
        check(near(Coilgun.speed(60), 949, 1) && near(Coilgun.speed(15) * 2, Coilgun.speed(60), .01), "a quarter of the energy is half the speed: " + Coilgun.speed(60));
        p.teleportTo(9.5, 290, 9.5); p.setYRot(-90); p.setXRot(0);
        var first = golem(l, a.getX() + 4.5, a.getY(), a.getZ() + .5);
        var next = golem(l, a.getX() + 7.5, a.getY(), a.getZ() + .5);
        var slug = Coilgun.fire(l, p, 60);
        slug.mana = 0;
        for (int i = 0; i < 3; i++) Shots.tick(l);
        check(near(first.getHealth(), 76, .6) && near(next.getHealth(), 100 - 24 * .7, .8), "through one and into the next: " + first.getHealth() + ", " + next.getHealth());
        put(l, a.east(3).above(), Blocks.STONE);
        var shot = new Shots.Shot(p, p.getEyePosition(), p.getLookAngle().scale(20), 20, .0035, 0, 0);
        shot.drop = Science.IRON_SHOT.get();
        check(!Shots.fly(l, shot) && l.getEntitiesOfClass(net.minecraft.world.entity.item.ItemEntity.class, new net.minecraft.world.phys.AABB(a).inflate(5), e -> e.getItem().is(Science.IRON_SHOT.get())).size() == 1, "a slug can be picked up again");
        l.getEntitiesOfClass(net.minecraft.world.entity.item.ItemEntity.class, new net.minecraft.world.phys.AABB(a).inflate(5)).forEach(net.minecraft.world.entity.Entity::discard);
        put(l, a.east(3).above(), Blocks.AIR);
        next.discard(); first.discard();

        // Spell Breaker: an evoker halfway through a spell loses it, and its magic does nothing.
        var mage = net.minecraft.world.entity.EntityTypes.EVOKER.create(l, net.minecraft.world.entity.EntitySpawnReason.COMMAND);
        mage.setNoAi(true); mage.setNoGravity(true); mage.setPos(a.getX() + 5.5, a.getY(), a.getZ() + .5);
        l.addFreshEntity(mage);
        mage.spellCastingTickCount = 40;
        check(Jammer.casting(mage) && !Jammer.jams(mage), "an evoker casts");
        double had = Packs.carried(p);
        check(Jammer.Breaker.beam(l, p) && Jammer.jams(mage) && !mage.isCastingSpell() && near(had - Packs.carried(p), 800, 1), "the beam stops it");
        var cow = golem(l, a.getX() + 4.5, a.getY(), a.getZ() + 3.5);
        check(!cow.hurtServer(l, l.damageSources().indirectMagic(mage, mage), 5) && cow.hurtServer(l, l.damageSources().mobAttack(mage), 5), "no magic, but fists still work");
        mage.discard(); cow.discard();

        // Exo-Suit: strength for watts, dead weight without.
        double plain = p.getAttributeValue(net.minecraft.world.entity.ai.attributes.Attributes.MOVEMENT_SPEED);
        for (int i = 0; i < 4; i++) p.setItemSlot(Suit.SLOTS[i], new ItemStack(Science.EXO.get(i).get()));
        Suit.tick(p);
        check(Suit.powered(p) && near(p.getAttributeValue(net.minecraft.world.entity.ai.attributes.Attributes.MOVEMENT_SPEED), plain * 1.3, plain * .02), "a powered suit is quick: " + p.getAttributeValue(net.minecraft.world.entity.ai.attributes.Attributes.MOVEMENT_SPEED) + " from " + plain);
        had = Packs.carried(p);
        check(Suit.jet(l, p) && near(had - Packs.carried(p), 10_000, 1) && p.getDeltaMovement().y > .7, "the jet costs 10 kilojoules");
        bag.clearContent();
        for (int i = 0; i < 4; i++) p.setItemSlot(Suit.SLOTS[i], new ItemStack(Science.EXO.get(i).get()));
        p.tickCount = 10;
        Suit.tick(p);
        check(!Suit.powered(p) && p.getAttributeValue(net.minecraft.world.entity.ai.attributes.Attributes.MOVEMENT_SPEED) < plain, "without power it is heavy");
        for (var s : Suit.SLOTS) p.setItemSlot(s, ItemStack.EMPTY);
        Suit.tick(p);
        check(near(p.getAttributeValue(net.minecraft.world.entity.ai.attributes.Attributes.MOVEMENT_SPEED), plain, 1e-6), "taken off, nothing is left of it");
        p.setDeltaMovement(net.minecraft.world.phys.Vec3.ZERO);

        // Rune Computer: works out Rime Splinter, pays with Mana from the iron beside it, and hits a zombie.
        String frost = "spell_rime_splinter";
        check(Computer.refuse(frost) == null && Computer.refuse("second_wind") != null && Computer.refuse("spell_dawn_mend") != null, "which spells a machine can cast");
        var real = Works.of(l);
        put(l, a, Science.COMPUTER.get());
        check(Computer.load(p, eternia.progress.Skills.book(frost), a).startsWith("{+Loaded"), "loading a scroll");
        var foe = net.minecraft.world.entity.EntityTypes.ZOMBIE.create(l, net.minecraft.world.entity.EntitySpawnReason.COMMAND);
        foe.setNoAi(true); foe.setNoGravity(true); foe.setPos(a.getX() + 6.5, a.getY(), a.getZ() + 2.5);
        l.addFreshEntity(foe);
        put(l, a.below(), Blocks.IRON_BLOCK);
        var field = new ManaField();
        field.set(a.below(), 18, l.getGameTime());
        boolean cast = false;
        for (int i = 0; i < 10 && !cast; i++) { real.charge(a, 1000); cast = Computer.run(l, a, Direction.WEST, true, real, field); }
        check(!cast && Computer.find(l, a, Direction.WEST, 18, "") == null, "it can't see behind itself");
        for (int i = 0; i < 10 && !cast; i++) { real.charge(a, 1000); cast = Computer.run(l, a, Direction.EAST, true, real, field); }
        check(cast && foe.getHealth() < foe.getMaxHealth() && near(field.get(a.below()), 10, 1e-6), "it casts for 8 Mana: " + cast + ", " + foe.getHealth() + ", " + field.get(a.below()));
        // A kill by a machine has no player behind it, and nothing that rewards players may trip over that.
        foe.setHealth(1); foe.damageCooldownTime = 0; cast = false;
        for (int i = 0; i < 10 && !cast; i++) { real.charge(a, 1000); cast = Computer.run(l, a, Direction.EAST, true, real, field); }
        check(cast && foe.isDeadOrDying(), "it can kill: " + foe.getHealth());
        l.players().stream().filter(x -> x instanceof net.neoforged.neoforge.common.util.FakePlayer).forEach(x -> check(false, "the caster is not a player of this world"));
        foe.discard();
        l.removeBlock(a, false); put(l, a.below(), Blocks.AIR);
        lying = l.getEntitiesOfClass(net.minecraft.world.entity.item.ItemEntity.class, new net.minecraft.world.phys.AABB(a).inflate(2));
        check(lying.size() == 1 && Computer.scroll(lying.getFirst().getItem()).equals(frost), "the scroll comes back out: " + lying);
        lying.forEach(net.minecraft.world.entity.Entity::discard);

        golems(l, a);
    }
    private static void golems(ServerLevel l, BlockPos a) {
        for (int x = -1; x < 13; x++) for (int z = -1; z < 7; z++) put(l, a.offset(x, -1, z), Blocks.STONE);
        put(l, a, Blocks.CHEST); put(l, a.east(8), Blocks.CHEST);
        var in = (net.minecraft.world.Container) l.getBlockEntity(a);
        var out = (net.minecraft.world.Container) l.getBlockEntity(a.east(8));
        in.setItem(0, new ItemStack(Items.APPLE, 40));
        var g = Science.WORKER.get().create(l, net.minecraft.world.entity.EntitySpawnReason.COMMAND);
        g.setPos(a.getX() + 1.5, a.getY(), a.getZ() + 1.5);
        l.addFreshEntity(g);
        var orders = Worker.Tablet.mark(Worker.Tablet.mark(new Worker.Orders(Worker.Job.CARRY, java.util.List.of()), a), a.east(8));
        check(orders.ready() && Worker.Orders.read(orders.write()).equals(orders), "orders are kept: " + orders);
        g.order(orders);
        g.think(l);
        check(in.countItem(Items.APPLE) == 40 && g.status.contains("power"), "no power, no work");
        g.energy = 100_000;
        g.think(l);
        check(in.isEmpty() && g.hold.countItem(Items.APPLE) == 40 && near(g.energy, 100_000 - Worker.WORKS / 2, 1), "it takes what is in the chest: " + g.status);
        g.setPos(a.getX() + 7.5, a.getY(), a.getZ() + 1.5);
        g.think(l);
        check(out.countItem(Items.APPLE) == 40 && g.hold.isEmpty(), "and brings it to the other: " + g.status);
        out.clearContent();
        // Farm: a ripe crop is cut and sown again.
        var plot = a.offset(4, 0, 3);
        put(l, plot.below(), Blocks.FARMLAND);
        l.setBlock(plot, ((net.minecraft.world.level.block.CropBlock) Blocks.WHEAT).getStateForAge(7), 2);
        g.setPos(plot.getX() - 1.5, a.getY(), plot.getZ() + .5);
        g.order(new Worker.Orders(Worker.Job.FARM, java.util.List.of(plot, a)));
        g.think(l);
        check(g.hold.countItem(Items.WHEAT) == 1, "it harvests: " + g.status + ", " + l.getBlockState(plot));
        put(l, plot, Blocks.AIR); put(l, plot.below(), Blocks.STONE);
        g.hold.clearContent();
        // Build: copies a small thing for exactly what it is made of.
        BlockPos from = a.offset(0, 0, 5), to = a.offset(4, 0, 5);
        put(l, from, Blocks.OAK_PLANKS); put(l, from.east(), Blocks.OAK_PLANKS); put(l, from.above(), Blocks.TORCH);
        l.setBlock(from.east().above(), Blocks.OAK_SLAB.defaultBlockState().setValue(net.minecraft.world.level.block.state.properties.BlockStateProperties.SLAB_TYPE, net.minecraft.world.level.block.state.properties.SlabType.DOUBLE), 2);
        in.setItem(0, new ItemStack(Items.OAK_PLANKS, 5)); in.setItem(1, new ItemStack(Items.TORCH, 5)); in.setItem(2, new ItemStack(Items.OAK_SLAB, 5));
        g.order(new Worker.Orders(Worker.Job.BUILD, java.util.List.of(a, from, from.east().above(), to)));
        check(Worker.Tablet.size(g.orders) == null, "it fits: " + Worker.Tablet.size(g.orders));
        for (int i = 0; i < 60 && !g.status.contains("Finished"); i++) { g.setPos(a.getX() + 2.5, a.getY(), a.getZ() + 2.5); g.think(l); }
        check(l.getBlockState(to).is(Blocks.OAK_PLANKS) && l.getBlockState(to.above()).is(Blocks.TORCH) && l.getBlockState(to.east().above()).equals(l.getBlockState(from.east().above())), "it copies a building: " + g.status);
        check(in.countItem(Items.OAK_PLANKS) == 3 && in.countItem(Items.TORCH) == 4 && in.countItem(Items.OAK_SLAB) == 3, "for what it is made of: " + in.countItem(Items.OAK_PLANKS) + ", " + in.countItem(Items.TORCH) + ", " + in.countItem(Items.OAK_SLAB));
        // Guard: goes for a zombie. A battery beside it fills it up.
        var foe = net.minecraft.world.entity.EntityTypes.ZOMBIE.create(l, net.minecraft.world.entity.EntitySpawnReason.COMMAND);
        foe.setNoAi(true); foe.setPos(a.getX() + 3.5, a.getY(), a.getZ() + 2.5);
        l.addFreshEntity(foe);
        g.setPos(a.getX() + 2.5, a.getY(), a.getZ() + 2.5);
        g.order(new Worker.Orders(Worker.Job.GUARD, java.util.List.of(a.offset(2, 0, 2))));
        g.tickCount = 20;
        g.think(l);
        check(g.getTarget() == foe && foe.getHealth() < foe.getMaxHealth(), "it guards: " + g.status + ", " + foe.getHealth());
        foe.discard();
        put(l, a.offset(3, 0, 3), Science.BATTERY.get());
        Works.of(l).pack(a.offset(3, 0, 3), 50_000);
        g.energy = 10_000;
        g.think(l);
        check(near(g.energy, 10_000 - Worker.WORKS / 2 + 7600, 1) && near(Works.of(l).pack(a.offset(3, 0, 3)), 42_000, 1), "it charges at a battery: " + g.energy);
        g.discard();
        in.clearContent(); out.clearContent();
        for (var q : BlockPos.betweenClosed(a.offset(-1, -1, -1), a.offset(12, 3, 6))) put(l, q, Blocks.AIR);
        l.getEntitiesOfClass(net.minecraft.world.entity.item.ItemEntity.class, new net.minecraft.world.phys.AABB(a).inflate(14)).forEach(net.minecraft.world.entity.Entity::discard);
    }

    /** Drives each vehicle by itself along a track, with someone made of wood at the wheel. */
    private static void engines(ServerLevel l, BlockPos a) {
        var go = new net.minecraft.world.entity.player.Input(true, false, false, false, false, false, false);
        var stop = new net.minecraft.world.entity.player.Input(false, false, false, false, true, false, false);
        var no = net.minecraft.world.entity.player.Input.EMPTY;
        int z0 = a.getZ() + 3;
        for (int x = -2; x < 4; x++) for (int z = 0; z < 100; z++) { l.getChunkAt(new BlockPos(a.getX() + x, 280, z0 + z)); put(l, new BlockPos(a.getX() + x, 280, z0 + z), Blocks.SMOOTH_STONE); }
        var car = Science.CAR.get().create(l, net.minecraft.world.entity.EntitySpawnReason.COMMAND);
        car.setPos(a.getX() + .5, 281, z0 + 3); car.setYRot(0);
        var dummy = net.minecraft.world.entity.EntityTypes.ARMOR_STAND.create(l, net.minecraft.world.entity.EntitySpawnReason.COMMAND);
        dummy.setPos(car.position());
        l.addFreshEntity(car); l.addFreshEntity(dummy);
        check(dummy.startRiding(car, true, false), "someone gets in");
        for (int i = 0; i < 20; i++) car.drive(l, go);
        check(car.speed.z == 0 && car.onGround(), "no coal, no drive: " + car.speed + " at " + car.position());
        car.setItem(0, new ItemStack(Items.COAL, 2));
        for (int i = 0; i < 100; i++) car.drive(l, go);
        double five = car.speed.z, half = .5 * 980 * five * five;
        check(five > 9 && five < 15 && half < 5 * Motor.Kind.CAR.power, "5 seconds of 20 kilowatts: " + five + " m/s");
        check(near((2 - car.coal()) * Works.COAL, 5 * 20000 / .2, 100), "coal burnt: " + (2 - car.coal()));
        double z = car.getZ();
        for (int i = 0; i < 100 && car.speed.z > .1; i++) car.drive(l, stop);
        double brake = car.getZ() - z, rule = five * five / (2 * .72 * Motor.G);
        check(brake > rule * .8 && brake < rule * 1.2, "braking distance: " + brake + " against " + rule);
        // It climbs one block and stops at two.
        for (int x = -2; x < 4; x++) { put(l, new BlockPos(a.getX() + x, 281, z0 + 70), Blocks.SMOOTH_STONE); for (int y = 281; y < 284; y++) put(l, new BlockPos(a.getX() + x, y, z0 + 80), Blocks.SMOOTH_STONE); }
        car.setPos(a.getX() + .5, 281, z0 + 60); car.speed = new net.minecraft.world.phys.Vec3(0, 0, 8);
        double top = 0;
        for (int i = 0; i < 60; i++) { car.drive(l, go); top = Math.max(top, car.getY()); }
        check(near(top, 282, .05) && car.getZ() > z0 + 72 && car.getZ() < z0 + 80, "over a step and up to a wall: " + car.position() + ", highest " + top);
        // Someone in the way at 15 metres a second takes 225 / 40.
        for (int x = -2; x < 4; x++) put(l, new BlockPos(a.getX() + x, 281, z0 + 70), Blocks.AIR);
        l.waitForEntities(net.minecraft.world.level.ChunkPos.containing(new BlockPos(a.getX(), 281, z0 + 50)), 1);
        var foe = golem(l, a.getX() + .5, 281, z0 + 50);
        car.setPos(a.getX() + .5, 281, z0 + 47); car.speed = new net.minecraft.world.phys.Vec3(0, 0, 15);
        for (int i = 0; i < 4; i++) car.drive(l, no);
        check(foe.getHealth() < 96 && foe.getHealth() > 93 && car.speed.z < 14.5, "run over: " + foe.getHealth() + ", " + car.speed);
        foe.discard();
        // Steering at speed on ice slides; on stone the car goes where it points.
        var left = new net.minecraft.world.entity.player.Input(false, false, true, false, false, false, false);
        double[] slip = new double[2];
        for (int ice = 0; ice < 2; ice++) {
            if (ice == 1) for (int x = -2; x < 4; x++) for (int q = 0; q < 60; q++) put(l, new BlockPos(a.getX() + x, 280, z0 + q), Blocks.PACKED_ICE);
            car.setPos(a.getX() + .5, 281, z0 + 5); car.setYRot(0); car.speed = new net.minecraft.world.phys.Vec3(0, 0, 8);
            for (int i = 0; i < 4; i++) car.drive(l, left);
            for (int i = 0; i < 4; i++) car.drive(l, no);
            var ahead = net.minecraft.world.phys.Vec3.directionFromRotation(0, car.getYRot());
            slip[ice] = Math.abs(car.speed.x * ahead.z - car.speed.z * ahead.x) / Math.max(.01, Math.abs(car.getYRot()));
        }
        check(slip[1] > slip[0] * 1.5 + .005, "ice slides: " + slip[0] + " and " + slip[1]);
        car.clearContent(); dummy.stopRiding(); car.discard();
        // The boat floats, and is faster than rowing.
        for (int x = -4; x < 6; x++) for (int y = 279; y < 282; y++) for (int q = 0; q < 90; q++) put(l, new BlockPos(a.getX() + x, y, z0 + q), y == 279 || x == -4 || x == 5 || q == 0 || q == 89 ? Blocks.SMOOTH_STONE : Blocks.WATER);
        var boat = Science.BOAT.get().create(l, net.minecraft.world.entity.EntitySpawnReason.COMMAND);
        boat.setPos(a.getX() + 1, 282, z0 + 4); boat.setYRot(0);
        l.addFreshEntity(boat);
        dummy.setPos(boat.position());
        check(dummy.startRiding(boat, true, false), "someone gets aboard");
        boat.setItem(0, new ItemStack(Items.COAL, 2));
        for (int i = 0; i < 60; i++) boat.drive(l, no);
        double floats = boat.getY();
        for (int i = 0; i < 130; i++) boat.drive(l, go);
        check(floats > 281.7 && floats < 281.9 && near(boat.getY(), floats, .05), "it floats level: " + floats + ", " + boat.getY());
        check(boat.speed.z > 9 && boat.speed.z < 12.1, "12 metres a second at most: " + boat.speed);
        boat.clearContent(); dummy.stopRiding(); boat.discard(); dummy.discard();
        for (int x = -4; x < 6; x++) for (int q = 0; q < 100; q++) for (int y = 283; y > 278; y--) l.setBlock(new BlockPos(a.getX() + x, y, z0 + q), Blocks.AIR.defaultBlockState(), 2 | 16);
    }
    private static void give(net.minecraft.server.level.ServerPlayer p, Item item, int n) { p.getInventory().add(new ItemStack(item, n)); }

    /** Launch test, on the client: whether the pilot's own keys lit the burner. */
    public static String flown(net.minecraft.world.entity.player.Player p) {
        return p.getVehicle() instanceof Airship s && s.heat() > Airship.balance(0) + 1 ? "OK: " + s.report() : "FAILED: riding " + p.getVehicle() + (p.getVehicle() instanceof Airship s ? " at " + s.heat() : "");
    }

    /** Launch test, on the client: whether the driver's own keys drove the car. */
    public static String driven(net.minecraft.world.entity.player.Player p) {
        return p.getVehicle() instanceof Motor m && p.getX() > 64 ? "OK: " + m.position() : "FAILED: riding " + p.getVehicle() + " at " + p.position();
    }
    /** Launch-test picture of Age 3: a boiler, a generator, cable, a magnet, a refinery, an Arc Coil at work, and the vehicles on a road. */
    public static void electric(net.minecraft.server.level.ServerPlayer p) {
        var l = p.level();
        var at = new BlockPos(56, 260, -4);
        for (int x = -4; x < 80; x++) for (int z = -5; z < 10; z++) { put(l, at.offset(x, -1, z), z > 1 && z < 8 ? Blocks.POLISHED_ANDESITE : Blocks.SMOOTH_STONE); for (int y = 0; y < 6; y++) put(l, at.offset(x, y, z), Blocks.AIR); }
        put(l, at, Blocks.BARREL);
        if (l.getBlockEntity(at) instanceof net.minecraft.world.Container c) c.setItem(0, new ItemStack(Items.COAL, 32));
        put(l, at.above(), Science.BOILER.get());
        var drum = Works.of(l).boiler(at.above()); drum.water = 50; drum.temp = 178;
        l.setBlock(at.offset(1, 1, 0), Science.SHAFT.get().defaultBlockState().setValue(Machines.Shaft.AXIS, Direction.Axis.X), 3);
        l.setBlock(at.offset(2, 1, 0), Science.GENERATOR.get().defaultBlockState().setValue(Grid.Generator.FACING, Direction.SOUTH), 3);
        for (int x = 2; x < 12; x++) l.setBlock(at.offset(x, 2, 0), Block.updateFromNeighbourShapes(Science.CABLE.get().defaultBlockState(), l, at.offset(x, 2, 0)), 3);
        l.setBlock(at.offset(4, 1, 0), Science.ELECTROMAGNET.get().defaultBlockState().setValue(Grid.Electromagnet.FACING, Direction.WEST).setValue(Grid.Electromagnet.LEVEL, 2), 3);
        put(l, at.offset(5, 1, 0), Blocks.IRON_BLOCK);
        put(l, at.offset(7, 0, 1), Blocks.BARREL); put(l, at.offset(7, 1, 1), Science.REFINERY.get()); put(l, at.offset(7, 2, 1), Blocks.DROPPER);
        put(l, at.offset(7, 1, 0), Science.CABLE.get()); put(l, at.offset(8, 1, 0), Science.CABLE.get());
        if (l.getBlockEntity(at.offset(7, 2, 1)) instanceof net.minecraft.world.Container c) c.setItem(0, new ItemStack(Items.RAW_IRON, 64));
        put(l, at.offset(11, 0, 0), Blocks.REDSTONE_BLOCK);
        l.setBlock(at.offset(11, 1, 0), Science.COIL.get().defaultBlockState().setValue(Grid.Coil.POWERED, true), 3);
        put(l, at.offset(11, 2, 0), Blocks.AIR);
        put(l, at.offset(10, 1, 0), Science.CABLE.get());
        for (int x = 2; x < 12; x++) for (int y = 1; y < 3; y++) if (l.getBlockState(at.offset(x, y, 0)).is(Science.CABLE.get())) l.setBlock(at.offset(x, y, 0), Block.updateFromNeighbourShapes(l.getBlockState(at.offset(x, y, 0)), l, at.offset(x, y, 0)), 3);
        golem(l, at.getX() + 13.5, at.getY(), at.getZ() - 1.5);
        int x = 0;
        for (var type : java.util.List.of(Science.CAR, Science.BIKE, Science.BOAT)) {
            var m = type.get().create(l, net.minecraft.world.entity.EntitySpawnReason.COMMAND);
            m.setPos(at.getX() + 1.5 + 4 * x++, at.getY() + .01, at.getZ() + 4); m.setYRot(-60);
            m.setItem(0, new ItemStack(Items.COAL, 16));
            l.addFreshEntity(m);
        }
        var drive = Science.CAR.get().create(l, net.minecraft.world.entity.EntitySpawnReason.COMMAND);
        drive.setPos(at.getX() - 2, at.getY() + .01, at.getZ() + 7); drive.setYRot(-90); drive.setItem(0, new ItemStack(Items.COAL, 16)); drive.addTag("smoke_drive");
        l.addFreshEntity(drive);
        int slot = 0;
        var glove = new ItemStack(Science.GAUNTLET.get()); Arcs.Gauntlet.mana(glove, 40);
        p.getInventory().setItem(slot++, glove);
        for (var i : java.util.List.of(Science.SCANNER, Science.CAR_ITEM, Science.BIKE_ITEM, Science.BOAT_ITEM)) p.getInventory().setItem(slot++, new ItemStack(i.get()));
        for (var b : java.util.List.of(Science.CABLE, Science.GENERATOR, Science.ELECTROMAGNET, Science.REFINERY)) p.getInventory().setItem(slot++, new ItemStack(b.get()));
        p.getInventory().setSelectedSlot(0);
    }

    /** Launch test: winds up the hoist from the picture below. */
    public static void clever(net.minecraft.server.level.ServerPlayer p) {
        var l = p.level();
        var at = new BlockPos(56, 260, 16);
        for (int x = -7; x < 14; x++) for (int z = -5; z < 10; z++) { put(l, at.offset(x, -1, z), Blocks.SMOOTH_STONE); for (int y = 0; y < 6; y++) put(l, at.offset(x, y, z), Blocks.AIR); }
        put(l, at, Science.BATTERY.get()); Works.of(l).pack(at, Packs.FULL);
        for (int x = 1; x < 4; x++) l.setBlock(at.offset(x, 0, 0), Block.updateFromNeighbourShapes(Science.CABLE.get().defaultBlockState(), l, at.offset(x, 0, 0)), 3);
        put(l, at.offset(4, -1, 0), Blocks.REDSTONE_BLOCK);
        var brain = at.offset(4, 0, 0);
        l.setBlock(brain, Science.COMPUTER.get().defaultBlockState().setValue(Computer.FACING, Direction.SOUTH).setValue(Computer.POWERED, true), 3);
        put(l, at.offset(5, 0, 0), Blocks.IRON_BLOCK);
        Works.of(l).program(brain, new Works.Program("spell_rime_splinter", p.getStringUUID()));
        ManaField.of(l).set(at.offset(5, 0, 0), 18, l.getGameTime());
        var husk = net.minecraft.world.entity.EntityTypes.HUSK.create(l, net.minecraft.world.entity.EntitySpawnReason.COMMAND);
        husk.setNoAi(true); husk.setPos(at.getX() + 6.5, at.getY(), at.getZ() + 4.5); husk.addTag("smoke_age4");
        l.addFreshEntity(husk);
        for (int i = 0; i < 2; i++) {
            var g = Science.WORKER.get().create(l, net.minecraft.world.entity.EntitySpawnReason.COMMAND);
            g.setPos(at.getX() - 1 - i * 3.4, at.getY(), at.getZ() + 2); g.setYRot(-20); g.yBodyRot = -20; g.setYHeadRot(-20); g.energy = i == 0 ? Packs.FULL : 0; g.addTag("smoke_age4");
            l.addFreshEntity(g);
        }
        var stand = net.minecraft.world.entity.EntityTypes.ARMOR_STAND.create(l, net.minecraft.world.entity.EntitySpawnReason.COMMAND);
        stand.setPos(at.getX() + 1.5, at.getY(), at.getZ() + 2.5);
        for (int i = 0; i < 4; i++) stand.setItemSlot(Suit.SLOTS[i], new ItemStack(Science.EXO.get(i).get()));
        stand.addTag("smoke_age4");
        l.addFreshEntity(stand);
        for (int i = 0; i < 4; i++) p.setItemSlot(Suit.SLOTS[i], new ItemStack(Science.EXO.get(i).get()));
        p.getInventory().setItem(9, Packs.joules(new ItemStack(Science.BATTERY_ITEM.get()), Packs.FULL));
        p.getInventory().setItem(0, new ItemStack(Science.COILGUN.get()));
        p.getInventory().setItem(1, new ItemStack(Science.WORKER_ITEM.get()));
        p.getInventory().setItem(2, new ItemStack(Science.BREAKER.get()));
        p.getInventory().setItem(3, new ItemStack(Science.DRILL.get()));
    }
    /** The reactor's heat, fallout, the bomb's reach, the foundry, the field, the Soul Reader and the Gene Lab. */
    private static void atoms(ServerLevel l, BlockPos a, net.minecraft.server.level.ServerPlayer p) {
        for (int x = -2; x < 12; x++) for (int z = -2; z < 6; z++) for (int y = 0; y < 6; y++) put(l, a.offset(x, y, z), Blocks.AIR);
        // Enough water: it settles near 340 °C and gives a third of its heat.
        var r = new Atom.Core(); r.fuel = Atom.ROD;
        double made = 0;
        for (int i = 0; i < 1200; i++) made = Atom.burn(r, 8, 10, 1);
        check(r.temp > 280 && r.temp < 420 && made > 100e3 && made < 142e3, "a cooled reactor: " + r.temp + " degrees, " + made + " watts");
        // Rods in: the splitting stops at once, but what it left behind goes on giving heat.
        Atom.burn(r, 8, 10, 0);
        check(r.power == 0 && r.decay > 15e3, "decay heat: " + r.decay);
        for (int i = 0; i < 300; i++) Atom.burn(r, 8, 10, 0);
        check(r.temp < 200, "water carries the decay heat away: " + r.temp);
        // No water: it melts, and pulling the rods in too late does not save it.
        r = new Atom.Core(); r.fuel = Atom.ROD;
        int secs = 0;
        while (r.temp < Atom.MELTS && secs < 600) { Atom.burn(r, 8, 0, 1); secs++; }
        check(secs > 40 && secs < 400, "a dry reactor melts after " + secs + " seconds");
        r = new Atom.Core(); r.fuel = Atom.ROD;
        for (int i = 0; i < 1200; i++) Atom.burn(r, 4, 5, 1);
        check(r.temp < 420 && r.power > 150e3, "half the graphite is half the fire: " + r.temp + ", " + r.power);
        r = new Atom.Core(); r.fuel = 5;
        for (int i = 0; i < 200; i++) Atom.burn(r, 8, 10, 1);
        check(r.fuel == 0 && r.power < 1, "without fuel it goes out");
        // The real block: rods held out by redstone, fuel from above, a cable at the side.
        var w = new Works(); var at = new Atom();
        put(l, a.above(), Science.REACTOR.get()); put(l, a, Blocks.BARREL); put(l, a.above(2), Blocks.DROPPER);
        ((net.minecraft.world.Container) l.getBlockEntity(a.above(2))).setItem(0, new ItemStack(Science.ROD_ITEM.get(), 2));
        for (int x = -1; x < 2; x++) for (int z = -1; z < 2; z++) if (x != 0 && z != 0) for (int y = 0; y < 3; y++) put(l, a.offset(x, y, z), y == 2 ? Blocks.GLASS : Science.GRAPHITE.get());
        for (int x = -1; x < 2; x++) for (int z = -1; z < 2; z++) if (x != 0 ^ z != 0) for (int y = 0; y < 3; y += 2) put(l, a.offset(x, y, z), Blocks.WATER);
        put(l, a.above().south(), Blocks.WATER); put(l, a.above().north(), Blocks.WATER);
        put(l, a.above().east(), Science.CABLE.get()); put(l, a.above().east(2), Science.FOUNDRY.get());
        Atom.Reactor.run(l, a.above(), at, w);
        check(at.core(a.above()).fuel > 0 && at.core(a.above()).power == 0, "no signal, no fire");
        put(l, a.above().west(), Blocks.REDSTONE_BLOCK);
        for (int i = 0; i < 300; i++) { w.charge(a.above().east(2), 0); Atom.Reactor.run(l, a.above(), at, w); }
        var core = at.core(a.above());
        check(core.temp > 250 && core.temp < 700 && near(w.stored(a.above().east(2)), 16000, 1), "it runs a machine: " + core.temp + " degrees, " + w.stored(a.above().east(2)));
        // Its shine: full through a gap, nearly none behind a wall, and none without one.
        for (var q : BlockPos.betweenClosed(a.offset(-1, 0, -1), a.offset(1, 2, 1))) put(l, q, Blocks.AIR);
        put(l, a, Blocks.AIR);

        // Fallout: seven times the wait, a tenth of the danger. A closed room keeps out all but a hundredth.
        check(near(Atom.fades(7) / Atom.fades(1), .1, .01) && near(Atom.fades(49), .01, .001), "seven and ten: " + Atom.fades(7));
        at = new Atom();
        long now = l.getGameTime();
        var up8 = a.above(12);
        at.fallout(up8, 40, 10, now - 1200);
        var here = net.minecraft.world.phys.Vec3.atBottomCenterOf(up8);
        check(near(at.rate(l, here), 10, .1), "in the open: " + at.rate(l, here));
        for (var d : Direction.values()) if (d != Direction.DOWN) put(l, up8.above().relative(d), Blocks.STONE);
        check(near(at.rate(l, here), .1, .002), "in a shelter: " + at.rate(l, here));
        for (var d : Direction.values()) if (d != Direction.DOWN) put(l, up8.above().relative(d), Blocks.AIR);
        check(at.rate(l, here.add(41, 0, 0)) == 0, "outside it");
        check(Atom.flash(30) > 55 && Atom.flash(100) < 7 && Atom.push(30) > 39 && Atom.push(100) > 2 && Atom.push(100) < 5 && Atom.push(200) == 0, "the bomb by distance");
        p.setHealth(p.getMaxHealth());
        Atom.dose(p, 4.5);
        Atom.sicken(p, Atom.dose(p));
        check(p.hasEffect(net.minecraft.world.effect.MobEffects.WEAKNESS), "a sick body is weak");
        // The bomb can be stopped.
        put(l, a, Science.BOMB.get());
        Atom.Bomb.arm(l, a, l.getBlockState(a));
        check(l.getBlockState(a).getValue(Atom.Bomb.FUSE) == 30, "armed");
        Atom.Bomb.use(p, a, l.getBlockState(a));
        check(l.getBlockState(a).getValue(Atom.Bomb.FUSE) == 0, "anyone can stop it");
        // What set it off goes with it, or it would count as a build and the land round it would stay. A circuit that is not joined to it stays.
        put(l, a.east(), Blocks.REDSTONE_BLOCK); put(l, a.east(2), Blocks.REDSTONE_BLOCK); put(l, a.west(), Blocks.OAK_PLANKS); put(l, a.west(3), Blocks.REDSTONE_BLOCK);
        Atom.Bomb.unwire(l, a);
        check(l.getBlockState(a.east()).isAir() && l.getBlockState(a.east(2)).isAir(), "the trigger is gone");
        check(l.getBlockState(a.west()).is(Blocks.OAK_PLANKS) && l.getBlockState(a.west(3)).is(Blocks.REDSTONE_BLOCK), "nothing else is");
        put(l, a.west(), Blocks.AIR); put(l, a.west(3), Blocks.AIR);
        put(l, a, Blocks.AIR);

        // It goes off: burnt and thrown in the open, spared the flash behind a wall, and the iron is empty.
        l.waitForEntities(net.minecraft.world.level.ChunkPos.containing(a), 2);
        var gone = new java.util.ArrayList<net.minecraft.world.entity.Mob>();
        for (int i = 0; i < 2; i++) {
            var m = net.minecraft.world.entity.EntityTypes.IRON_GOLEM.create(l, net.minecraft.world.entity.EntitySpawnReason.COMMAND);
            m.setNoAi(true); m.setPos(a.getX() + (i == 0 ? 20 : -20) + .5, a.getY(), a.getZ() + .5);
            m.getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.MAX_HEALTH).setBaseValue(1000); m.setHealth(1000);
            l.addFreshEntity(m); gone.add(m);
        }
        for (int y = 0; y < 5; y++) for (int z = -2; z < 3; z++) put(l, a.offset(-17, y, z), Blocks.STONE);
        put(l, a.east(6), Blocks.IRON_BLOCK); ManaField.of(l).set(a.east(6), 18, now);
        boolean play = p.gameMode.isSurvival();
        p.setGameMode(net.minecraft.world.level.GameType.CREATIVE);
        Atom.blow(l, a);
        double flash = 1000 - gone.get(0).getHealth(), shade = 1000 - gone.get(1).getHealth();
        while (!Atom.BLASTS.get(l).isEmpty()) Atom.blasts(l);
        double open = 1000 - gone.get(0).getHealth(), wall = 1000 - gone.get(1).getHealth();
        check(flash > 60 && shade == 0 && open > flash + 40 && wall > 20 && wall < open / 2, "the bomb: " + flash + " and " + shade + " by the flash, " + open + " and " + wall + " in all");
        check(ManaField.held(l, a.east(6)) == 0 && Atom.of(l).open(l, here) > 5, "the iron is empty and the land shines");
        if (play) p.setGameMode(net.minecraft.world.level.GameType.SURVIVAL);
        gone.forEach(net.minecraft.world.entity.Entity::discard);
        for (int y = 0; y < 5; y++) for (int z = -2; z < 3; z++) put(l, a.offset(-17, y, z), Blocks.AIR);
        put(l, a.east(6), Blocks.AIR);
        Atom.of(l).clear();

        // The foundry: one Stardust, one Mythril and 8 Mana.
        w = new Works(); var f = new ManaField();
        put(l, a, Blocks.BARREL); put(l, a.above(), Science.FOUNDRY.get()); put(l, a.above(2), Blocks.DROPPER); put(l, a.above().east(), Blocks.IRON_BLOCK);
        var top = (net.minecraft.world.Container) l.getBlockEntity(a.above(2));
        top.setItem(0, new ItemStack(eternia.forging.Forging.STARDUST.get(), 2)); top.setItem(1, new ItemStack(eternia.forging.Forging.MAGISTEEL.get(), 2));
        f.set(a.above().east(), 12, now);
        for (int i = 0; i < 101; i++) { w.charge(a.above(), 8000); Fields.Foundry.run(l, a.above(), w, f); }
        check(((net.minecraft.world.Container) l.getBlockEntity(a)).countItem(eternia.forging.Forging.ORICHALCUM.get()) == 1 && near(f.get(a.above().east()), 4, 1e-6) && top.countItem(eternia.forging.Forging.STARDUST.get()) == 1, "one Star Metal, and it waits for more Mana");
        for (int y = 0; y < 3; y++) put(l, a.above(y), Blocks.AIR);
        put(l, a.above().east(), Blocks.AIR);
        put(l, a, Science.STAR.get());
        check(near(Metals.capacity(l.getBlockState(a)), 90, 1e-9) && near(ManaField.pull(l, a), .6, 1e-9), "Star Metal draws Mana in by itself");
        put(l, a, Blocks.AIR);

        // The field: cold first, then blows and magic are halved, and shots are not.
        w = new Works();
        check(!Fields.Pacifier.run(l, a, w), "no field without power");
        boolean up = false;
        int cool = 0;
        while (!up && cool < 60) { w.charge(a, 8000); up = Fields.Pacifier.run(l, a, w); cool++; }
        check(up && cool >= 30 && cool <= 32 && Fields.Pacifier.in(p), "superconducting after " + cool);
        var src = l.damageSources();
        check(Fields.Pacifier.living(src.playerAttack(p)) && Fields.Pacifier.living(src.indirectMagic(p, p)) && !Fields.Pacifier.living(src.thrown(p, p)), "muscle and magic, not machines");
        var hit = new net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent(p, new net.neoforged.neoforge.common.damagesource.DamageContainer(src.playerAttack(p), 10));
        Fields.Pacifier.hurt(hit);
        check(near(hit.getAmount(), 5, 1e-6), "half: " + hit.getAmount());

        // The Soul Reader writes a book, and keeps the Word to itself.
        w = new Works();
        put(l, a, Blocks.IRON_BLOCK); f.set(a, 12, now);
        l.waitForEntities(net.minecraft.world.level.ChunkPos.containing(a), 1);
        p.teleportTo(a.getX() + .5, a.getY(), a.getZ() + 2.5);
        put(l, a.south().below(), Blocks.STONE); put(l, a.south(2).below(), Blocks.STONE);
        ItemStack record = null;
        for (int i = 0; i < 12 && record == null; i++) { w.charge(a.south(), 4000); record = Reader.run(l, a.south(), Direction.SOUTH, w, f); }
        check(record != null && near(f.get(a), 2, 1e-6), "a soul was read: " + Reader.seat(l, a.south(), Direction.SOUTH));
        String word = eternia.artisans.PlayerWord.held(p);
        var lines = Reader.read(l, p);
        check(lines.size() >= 10 && lines.stream().noneMatch(x -> !word.isEmpty() && x.is().contains(word)) && lines.getLast().is().startsWith("\u2592"), "the Word stays blank: " + lines);
        w.charge(a.south(), 4000);
        check(Reader.run(l, a.south(), Direction.SOUTH, w, f) == null, "nobody is read twice without stepping off");
        l.getEntitiesOfClass(net.minecraft.world.entity.item.ItemEntity.class, new net.minecraft.world.phys.AABB(a).inflate(4)).forEach(net.minecraft.world.entity.Entity::discard);
        put(l, a, Blocks.AIR); put(l, a.south().below(), Blocks.AIR); put(l, a.south(2).below(), Blocks.AIR);

        // The Gene Lab: a cat's gene, one at a time, and healthy blood that cures.
        for (var g : Lab.GENES.entrySet()) check(p.getAttribute(g.getValue().what()) != null && net.minecraft.core.registries.BuiltInRegistries.ENTITY_TYPE.containsKey(Identifier.parse(g.getKey())), "gene " + g.getKey());
        w = Works.of(l);
        p.setHealth(p.getMaxHealth());
        var syringe = new ItemStack(Science.SYRINGE.get());
        var cat = net.minecraft.world.entity.EntityTypes.CAT.create(l, net.minecraft.world.entity.EntitySpawnReason.COMMAND);
        Lab.Syringe.draw(p, syringe, cat);
        check(Lab.held(syringe).equals("minecraft:cat") && Lab.load(p, syringe, a).startsWith("{+") && Lab.held(syringe).isEmpty(), "a sample goes in");
        ItemStack serum = null;
        put(l, a, Science.LAB.get());
        for (int i = 0; i < 61 && serum == null; i++) { w.charge(a, 4000); serum = Lab.run(l, a, w); }
        check(serum != null && Lab.held(serum).equals("minecraft:cat"), "a serum grows");
        Lab.take(p, "minecraft:cat"); Lab.take(p, "minecraft:horse");
        check(!p.getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.FALL_DAMAGE_MULTIPLIER).hasModifier(Lab.GENE) && p.getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.MOVEMENT_SPEED).hasModifier(Lab.GENE), "one borrowed gene at a time");
        int mana = PlayerPoints.manaMax(p);
        for (int i = 0; i < 4; i++) Lab.take(p, Lab.MAGIKA);
        check(PlayerPoints.manaMax(p) == mana + 120, "three doses of magikas: " + mana + " to " + PlayerPoints.manaMax(p));
        String race = eternia.race.Physiology.race(p);
        eternia.race.Birth.set(p, "human");
        Lab.take(p, Lab.ELF);
        check(eternia.race.Physiology.race(p).equals("elf"), "an elf now");
        eternia.race.Undeath.become(p, eternia.race.Undeath.GHOUL);
        Atom.dose(p, 5);
        Lab.take(p, Lab.SELF);
        check(eternia.race.Physiology.race(p).equals("elf") && Atom.dose(p) == 0 && !p.getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.MOVEMENT_SPEED).hasModifier(Lab.GENE), "cured: " + eternia.race.Physiology.race(p));
        PlayerPoints.journal(p).remove("labMana");
        eternia.race.Birth.set(p, race.isEmpty() ? "human" : race);
        l.getEntitiesOfClass(net.minecraft.world.entity.item.ItemEntity.class, new net.minecraft.world.phys.AABB(a).inflate(4)).forEach(net.minecraft.world.entity.Entity::discard);
        l.removeBlock(a, false);
    }

    /** For a look at a real blast: an armed bomb with two seconds left. */
    public static void bomb(net.minecraft.server.level.ServerPlayer p, int far) {
        var l = p.level();
        var at = l.getHeightmapPos(net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, p.blockPosition().north(far));
        l.setBlock(at, Science.BOMB.get().defaultBlockState().setValue(Atom.Bomb.FUSE, 2), 3);
        l.scheduleTick(at, Science.BOMB.get(), 20);
    }

    /** The ring, fusion, the Oversaturation Field, the pads, the Neutrino Bomb and the Soul Jar. */
    private static void particles(ServerLevel l, BlockPos a, net.minecraft.server.level.ServerPlayer p) {
        long now = l.getGameTime();
        for (int x = -2; x < 12; x++) for (int z = -2; z < 6; z++) for (int y = 0; y < 6; y++) put(l, a.offset(x, y, z), Blocks.AIR);
        // The ring: 6 by 6 has 20 blocks round it. Open or forked, it does not count.
        for (int i = 0; i < 6; i++) for (var q : new BlockPos[]{a.offset(i, 1, -1), a.offset(i, 1, 4), a.offset(0, 1, i - 1), a.offset(5, 1, i - 1)}) put(l, q, Science.PIPE.get());
        var hub = a.offset(2, 1, -1);
        put(l, hub, Science.SMASHER.get());
        check(Ring.Smasher.ring(l, hub) == 20 && near(Ring.Smasher.energy(20), 7.64, .01), "a ring of " + Ring.Smasher.ring(l, hub) + " gives " + Ring.Smasher.energy(20));
        put(l, a.offset(3, 1, 0), Science.PIPE.get());
        check(Ring.Smasher.ring(l, hub) == 0, "a fork");
        put(l, a.offset(3, 1, 0), Blocks.AIR); put(l, a.offset(5, 1, 2), Blocks.AIR);
        check(Ring.Smasher.ring(l, hub) == 0, "a gap");
        put(l, a.offset(5, 1, 2), Science.PIPE.get());
        check(Ring.Smasher.pieces(Ring.Smasher.energy(12)) == 0 && Ring.Smasher.pieces(Ring.Smasher.energy(20)) == 1 && Ring.Smasher.pieces(Ring.Smasher.energy(48)) == 3 && Ring.Smasher.pieces(60) == 4, "bigger rings, more pieces");
        for (String m : Ring.MOTES) check(Ring.mote(m) != Items.AIR, "mote " + m);
        put(l, hub.below(), Blocks.BARREL); put(l, hub.above(), Blocks.DROPPER);
        var in = (net.minecraft.world.Container) l.getBlockEntity(hub.above());
        in.setItem(0, new ItemStack(net.minecraft.core.registries.BuiltInRegistries.ITEM.getValue(Identifier.parse("eternia_artisans:rare_mana_crystal_dust")), 2));
        in.setItem(1, new ItemStack(Ring.mote("ice")));
        var w = new Works();
        for (int i = 0; i < 40; i++) { w.charge(hub, Ring.Smasher.WATTS); Ring.Smasher.run(l, hub, w); }
        check(((net.minecraft.world.Container) l.getBlockEntity(hub.below())).countItem(Ring.mote("ice")) == 1 && in.getItem(0).getCount() == 1, "dust became an ice mote");
        for (var q : BlockPos.betweenClosed(a.offset(0, 0, -1), a.offset(5, 2, 4))) l.removeBlock(q, false);
        l.getEntitiesOfClass(net.minecraft.world.entity.item.ItemEntity.class, new net.minecraft.world.phys.AABB(a).inflate(8)).forEach(net.minecraft.world.entity.Entity::discard);

        // Fusion: lit by 100 kW, then it carries itself. Without its field, or with too weak a one, it is out.
        var r = new Atom.Core(); r.temp = 0; r.fuel = Ring.Fusion.CELL;
        int secs = 0;
        while (r.temp < Ring.Fusion.LIT * 1.2 && secs < 600) { Ring.Fusion.burn(r, 64, 100e3); secs++; }
        check(secs > 15 && secs < 200, "lit after " + secs + " seconds, at " + r.temp);
        double made = 0;
        for (int i = 0; i < 600; i++) made = Ring.Fusion.burn(r, 64, 0);
        check(r.temp > 150 && r.temp < 220 && made > 400e3 && made < 500e3, "it burns by itself: " + r.temp + " million degrees, " + made + " watts");
        Ring.Fusion.burn(r, 0, 0);
        check(r.temp == 0 && Ring.Fusion.burn(r, 64, 0) == 0, "the field fails and it is out");
        for (int i = 0; i < 600; i++) Ring.Fusion.burn(r, 32, 100e3);
        check(r.temp < 40, "half the field never lights it: " + r.temp);

        // The Oversaturation Field: power and Mana, then nobody shapes any.
        w = new Works(); var f = new ManaField();
        put(l, a, Science.SATURATOR.get()); put(l, a.above(), Blocks.IRON_BLOCK);
        p.teleportTo(a.getX() + 2.5, a.getY(), a.getZ() + .5);
        w.charge(a, 6000);
        check(!Fields.Saturator.run(l, a, w, f) && !Jammer.bursts(p), "no Mana, no field");
        f.set(a.above(), 1, now);
        check(Fields.Saturator.run(l, a, w, f) && near(f.get(a.above()), .8, 1e-6) && Jammer.bursts(p) && Jammer.jams(p), "one pulse stops all casting");
        put(l, a, Blocks.AIR); put(l, a.above(), Blocks.AIR);

        // The pads: linked, charged, and through after three seconds. Whoever arrives has to step off first.
        w = new Works();
        var far = a.offset(8, 0, 0);
        put(l, a, Science.PAD.get()); put(l, far, Science.PAD.get());
        Pads.link(p, a, w);
        check(Pads.link(p, far, w).startsWith("{+Linked") && far.equals(Pads.other(w, a)) && a.equals(Pads.other(w, far)), "linked both ways");
        check(near(Pads.cost(1000), 120e3, 1), "a thousand blocks: " + Pads.cost(1000));
        var cow = net.minecraft.world.entity.EntityTypes.COW.create(l, net.minecraft.world.entity.EntitySpawnReason.COMMAND);
        cow.setNoAi(true); cow.setPos(a.getX() + .5, a.getY() + .4, a.getZ() + .5);
        l.waitForEntities(net.minecraft.world.level.ChunkPos.containing(a), 2);
        p.teleportTo(a.getX() + .5, a.getY() + 3, a.getZ() + 4.5);
        l.addFreshEntity(cow);
        int went = 0;
        for (int i = 0; i < 8 && went == 0; i++) { w.charge(a, Pads.WATTS); went = Pads.run(l, a, w); }
        check(went == 1 && cow.distanceToSqr(far.getX() + .5, far.getY() + .4, far.getZ() + .5) < .1, "the cow went through: " + went + " " + cow.position());
        for (int i = 0; i < 8; i++) { w.charge(far, Pads.WATTS); check(Pads.run(l, far, w) == 0, "it does not bounce back"); }
        cow.discard();
        l.removeBlock(a, false); l.removeBlock(far, false);

        // The wave breaks only what has Mana, no wall is in its way, and it leaves none behind.
        check(Voids.harm(1, 0) == 400 && Voids.harm(1, 128) == 0 && Voids.harm(0, 0) == 0 && near(Voids.harm(.5, 64), 150, .1), "harm by Mana and distance");
        Voids.close(l);
        boolean play = p.gameMode.isSurvival();
        p.setGameMode(net.minecraft.world.level.GameType.CREATIVE);
        var foe = net.minecraft.world.entity.EntityTypes.IRON_GOLEM.create(l, net.minecraft.world.entity.EntitySpawnReason.COMMAND);
        foe.setNoAi(true); foe.setNoGravity(true); foe.setPos(a.getX() + 4.5, a.getY(), a.getZ() + .5);
        foe.getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.MAX_HEALTH).setBaseValue(1000); foe.setHealth(1000);
        l.addFreshEntity(foe);
        for (int y = 0; y < 4; y++) for (int z = -1; z < 3; z++) put(l, a.offset(2, y, z), Blocks.STONE);
        eternia.artisans.Ambient.takeLand(l, a, 1000);
        long t = l.getServer().overworld().getGameTime();
        var none = new Voids.Hole(a.getX(), a.getZ(), t);
        Voids.meet(l, none, foe, 4);
        check(foe.getHealth() == 1000 && Voids.share(l, a, none) < .05, "drained land is safe: " + foe.getHealth());
        eternia.artisans.Ambient.giveLand(l, a, 1000);
        p.setGameMode(net.minecraft.world.level.GameType.SURVIVAL);
        p.teleportTo(a.getX() + .5, a.getY(), a.getZ() + 1.5);
        eternia.artisans.PlayerPoints.fill(p);
        Fields.Saturator.UP.clear();
        check(eternia.artisans.PlayerPoints.mana(p) > 0 && !Voids.over(p) && !Jammer.bursts(p), "whole land");
        var hole = Neutrino.blow(l, a, 0);
        double full = Voids.share(l, a, hole);
        Voids.meet(l, hole, foe, 4);
        check(full > .9 && foe.getHealth() < 1000 - 300, "a wall does not help: " + full + ", " + foe.getHealth());
        check(Voids.over(p) && Jammer.bursts(p) && Jammer.jams(p) && Jammer.why(p).equals(Voids.WHY), "nothing can be cast in it");
        eternia.artisans.PlayerPoints.drain(p, .1);
        int once = eternia.artisans.PlayerPoints.mana(p);
        for (int i = 0; i < 10; i++) eternia.artisans.PlayerPoints.drain(p, .1);
        check(once > 0 && once < eternia.artisans.PlayerPoints.manaMax(p) && eternia.artisans.PlayerPoints.mana(p) == 0, "Mana runs out of a body: " + once);
        eternia.artisans.PlayerPoints.restoreMana(p, 50);
        check(eternia.artisans.PlayerPoints.mana(p) == 0 && eternia.artisans.PlayerPoints.restoreTao(p, .5) == 0, "nothing gives it back in there");
        eternia.artisans.Ambient.giveLand(l, a, 100);
        check(eternia.artisans.Ambient.land(l, a) == 0 && eternia.artisans.Ambient.takeLand(l, a, 5) == 0, "the land has none and takes none");
        check(hole.over(16, t + 20) && !hole.over(100, t + 20) && hole.over(120, t + 100) && !hole.over(120, t + 34000) && hole.over(40, t + 34000) && !hole.over(1, t + 24000 * 7) && !hole.over(129, t + 100), "it runs outward, and closes from the edge");
        // Its middle first; the test stage is small, so a short stretch of it is enough.
        while (Neutrino.FADING.get(l).getLast().r < 14) Neutrino.step(l);
        Neutrino.FADING.get(l).clear();
        check(l.getBlockState(a.offset(2, 0, 0)).isAir(), "stone comes apart: " + l.getBlockState(a.offset(2, 0, 0)));
        // A whole herd dies at once: what it drops must not send the wave round in circles.
        var herd = new java.util.ArrayList<net.minecraft.world.entity.LivingEntity>();
        for (int i = 0; i < 300; i++) { var c = net.minecraft.world.entity.EntityTypes.COW.create(l, net.minecraft.world.entity.EntitySpawnReason.COMMAND); c.setNoAi(true); c.setNoGravity(true); c.setPos(a.getX() + 1.5 + i % 5, a.getY() + 1, a.getZ() + .5); l.addFreshEntity(c); herd.add(c); }
        p.setGameMode(net.minecraft.world.level.GameType.CREATIVE);
        Voids.front(l, hole, t + 4);
        check(herd.stream().noneMatch(x -> x.isAlive()), "a herd in one tick: " + herd.stream().filter(x -> x.isAlive()).count() + " left");
        herd.forEach(net.minecraft.world.entity.Entity::discard);
        l.getEntitiesOfClass(net.minecraft.world.entity.item.ItemEntity.class, new net.minecraft.world.phys.AABB(a).inflate(12)).forEach(net.minecraft.world.entity.Entity::discard);
        check(Voids.close(l) == 1 && !Voids.over(p) && eternia.artisans.Ambient.land(l, a) > 0, "an admin can close it");
        eternia.artisans.PlayerPoints.fill(p);
        foe.discard();
        eternia.artisans.Ambient.takeLand(l, a, 1000);
        p.setGameMode(play ? net.minecraft.world.level.GameType.SURVIVAL : net.minecraft.world.level.GameType.CREATIVE);
        for (int y = 0; y < 4; y++) for (int z = -1; z < 3; z++) put(l, a.offset(2, y, z), Blocks.AIR);

        // The jar takes a friend's soul only with power, and lets it go without.
        var jar = new ItemStack(Science.JAR.get());
        var friend = eternia.dev.Mock.join(l, "friend", a.getX() + .5, a.getY() + 3, a.getZ() + 4.5);
        try {
            p.getInventory().clearContent();
            check(SoulJar.fill(p, jar, friend, 1) && SoulJar.held(jar) == null, "no power, no soul");
            p.getInventory().add(Packs.joules(new ItemStack(net.minecraft.core.registries.BuiltInRegistries.ITEM.getValue(Identifier.parse("eternia:mana_battery"))), 1200));
            p.getInventory().add(jar);
            jar = java.util.stream.IntStream.range(0, p.getInventory().getContainerSize()).mapToObj(p.getInventory()::getItem).filter(x -> x.is(Science.JAR.get())).findFirst().orElseThrow();
            check(SoulJar.fill(p, jar, friend, 1) && SoulJar.held(jar) != null && SoulJar.held(jar).who().equals(friend.getUUID()), "a soul in the jar");
            SoulJar.second(p);
            check(SoulJar.held(jar) != null, "held while the power lasts");
            SoulJar.second(p); SoulJar.second(p);
            check(SoulJar.held(jar) == null, "gone with the power");
        } finally { eternia.dev.Mock.leave(friend); p.getInventory().clearContent(); }
    }

    /** The Nth Forge, the Garden Core, the two fields that end magic, the Nth Reader and the Phase Suit. */
    private static void garden(ServerLevel l, BlockPos a, net.minecraft.server.level.ServerPlayer p) {
        long now = l.getGameTime();
        for (int x = -2; x < 12; x++) for (int z = -2; z < 6; z++) for (int y = -1; y < 6; y++) put(l, a.offset(x, y, z), y < 0 ? Blocks.STONE : Blocks.AIR);
        l.waitForEntities(net.minecraft.world.level.ChunkPos.containing(a), 2);
        var nth = eternia.forging.Forging.HIIHIIROKANE.get(); var star = eternia.forging.Forging.ORICHALCUM.get(); var aether = eternia.forging.Forging.AETHERIUM.get();

        // The forge: cold next to a dead reactor, 3 Aetherium next to a burning one, and it takes the reactor's heat.
        var w = new Works(); var atoms = new Atom();
        put(l, a, Blocks.BARREL); put(l, a.above(), Science.NTH_FORGE.get()); put(l, a.above(2), Blocks.DROPPER); put(l, a.offset(3, 1, 0), Science.FUSION.get());
        var top = (net.minecraft.world.Container) l.getBlockEntity(a.above(2)); var barrel = (net.minecraft.world.Container) l.getBlockEntity(a);
        top.setItem(0, new ItemStack(nth, 2)); top.setItem(1, new ItemStack(star, 8));
        for (int i = 0; i < 40; i++) { w.charge(a.above(), 20e3); Garden.Forge.run(l, a.above(), atoms, w); }
        check(barrel.countItem(aether) == 0, "no star, no Aetherium");
        atoms.core(a.offset(3, 1, 0)).temp = 190;
        for (int i = 0; i < 30; i++) { w.charge(a.above(), 20e3); Garden.Forge.run(l, a.above(), atoms, w); }
        check(barrel.countItem(aether) == 3 && top.countItem(nth) == 1 && top.countItem(star) == 5 && near(atoms.core(a.offset(3, 1, 0)).temp, 100, .01), "three Aetherium: " + barrel.countItem(aether) + ", " + atoms.core(a.offset(3, 1, 0)).temp);
        // A reactor that is fed carries the forge without going out.
        var r = new Atom.Core(); r.fuel = Ring.Fusion.CELL; r.temp = 180;
        for (int i = 0; i < 900; i++) { Ring.Fusion.burn(r, 64, 0); r.temp -= Garden.Forge.DRINKS; }
        check(r.temp > Ring.Fusion.LIT + 10, "the star keeps burning: " + r.temp);
        for (int y = 0; y < 3; y++) l.removeBlock(a.above(y), false);
        l.removeBlock(a.offset(3, 1, 0), false);
        l.getEntitiesOfClass(net.minecraft.world.entity.item.ItemEntity.class, new net.minecraft.world.phys.AABB(a).inflate(6)).forEach(net.minecraft.world.entity.Entity::discard);

        // The core: a fifth is lost, it fills and never overfills, and iron can feed it too.
        Fields.Saturator.UP.clear();   // the one from the last test has a second left
        w = new Works(); var f = new ManaField();
        put(l, a, Science.CORE.get());
        p.teleportTo(a.getX() + 30.5, a.getY(), a.getZ() + .5);
        for (int i = 0; i < 10; i++) { w.charge(a, 20e3); Garden.Core.run(l, a, w, f); }
        check(near(w.cut(a), 20, 1e-6), "200 kJ are 20 Tao: " + w.cut(a));
        put(l, a.above(), Blocks.IRON_BLOCK); f.set(a.above(), 18, now);
        w.charge(a, 0);
        Garden.Core.run(l, a, w, f);
        check(near(f.get(a.above()), 8, 1e-6) && near(w.cut(a), 22, 1e-6), "ten Mana are two Tao: " + f.get(a.above()) + ", " + w.cut(a));
        f.set(a.above(), 0, now); w.charge(a, 0);
        p.teleportTo(a.getX() + 2.5, a.getY(), a.getZ() + .5);
        PlayerPoints.leaveTao(p, 1);
        var soul = eternia.life.Souls.of(p);
        check(soul.current() == 0, "an empty soul");
        int gave = 0;
        for (int i = 0; i < 40; i++) { w.charge(a, 20e3); gave += Garden.Core.run(l, a, w, f); }
        soul = eternia.life.Souls.of(p);
        check(soul.current() == Math.min(soul.capacity(), gave) && gave >= Math.min(soul.capacity(), 90) && gave <= soul.capacity(), "it fills a soul: " + gave + " of " + soul.capacity());
        put(l, a, Blocks.AIR); put(l, a.above(), Blocks.AIR);

        // Magic switched off: no casting, no good effects, and only muscle in a blow. All of it is back outside.
        w = new Works();
        var weapon = p.getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.ATTACK_DAMAGE);
        weapon.removeModifier(eternia.progress.Might.STRENGTH);
        double plain = weapon.getValue();
        weapon.addTransientModifier(new net.minecraft.world.entity.ai.attributes.AttributeModifier(eternia.progress.Might.STRENGTH, .5, net.minecraft.world.entity.ai.attributes.AttributeModifier.Operation.ADD_MULTIPLIED_BASE));
        p.addEffect(new net.minecraft.world.effect.MobEffectInstance(net.minecraft.world.effect.MobEffects.SPEED, 2000)); p.addEffect(new net.minecraft.world.effect.MobEffectInstance(net.minecraft.world.effect.MobEffects.POISON, 200));
        w.charge(a, 1000);
        check(!Garden.Nullifier.run(l, a, w) && !Jammer.nulls(p), "no power, no field");
        w.charge(a, Garden.Nullifier.WATTS);
        boolean play = p.gameMode.isSurvival();
        p.setGameMode(net.minecraft.world.level.GameType.SURVIVAL);
        check(Garden.Nullifier.run(l, a, w) && Jammer.nulls(p) && Jammer.bursts(p) && Jammer.jams(p), "magic is off");
        check(!p.hasEffect(net.minecraft.world.effect.MobEffects.SPEED) && p.hasEffect(net.minecraft.world.effect.MobEffects.POISON), "good effects stop, poison does not");
        p.removeAllEffects();
        var src = l.damageSources();
        var blow = new net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent(p, new net.neoforged.neoforge.common.damagesource.DamageContainer(src.playerAttack(p), (float) weapon.getValue()));
        Garden.Nullifier.hurt(blow);
        check(near(blow.getAmount(), plain, .01) && weapon.getValue() > plain, "only muscle: " + blow.getAmount() + " of " + weapon.getValue() + ", untrained " + plain);
        p.teleportTo(a.getX() + 20.5, a.getY(), a.getZ() + .5);
        check(!Jammer.nulls(p), "and outside it is back");
        weapon.removeModifier(eternia.progress.Might.STRENGTH);

        // Decay: max Mana goes for good and stops at half, a creature's magic ends, and the lab heals.
        PlayerPoints.journal(p).remove("labMana");
        int mana = PlayerPoints.manaMax(p), secs = 0;
        while (Garden.Decayer.starve(l, p) && secs < 2000) secs++;
        check(PlayerPoints.manaMax(p) == (mana + 1) / 2 && secs >= 90 && secs <= 110, "half of " + mana + " is left: " + PlayerPoints.manaMax(p) + " after " + secs);
        for (int i = 0; i < 20 && PlayerPoints.journal(p).getIntOr("labMana", 0) < 0; i++) Lab.take(p, Lab.MAGIKA);
        check(PlayerPoints.manaMax(p) == mana, "healed: " + PlayerPoints.manaMax(p));
        PlayerPoints.journal(p).remove("labMana");
        var witch = net.minecraft.world.entity.EntityTypes.WITCH.create(l, net.minecraft.world.entity.EntitySpawnReason.COMMAND);
        for (int i = 0; i < 59; i++) Garden.Decayer.starve(l, witch);
        check(!Jammer.jams(witch), "not yet");
        Garden.Decayer.starve(l, witch);
        check(Jammer.jams(witch), "a creature without magic");

        // The Nth Reader names the Word, and whoever is read feels it.
        String word = eternia.artisans.PlayerWord.key(p);
        var lines = Reader.deeper(l, p);
        check(lines.stream().anyMatch(x -> x.is().equals(word)) && lines.stream().noneMatch(x -> x.is().startsWith("\u2592")), "the Word: " + lines);
        check(eternia.forging.Forging.AETHERIUM.get() != Items.AIR && Science.NTH_READER.get().deep() && !Science.READER.get().deep(), "deep and not so deep");
        w = new Works(); f.set(a, 0, now);
        put(l, a, Blocks.IRON_BLOCK); f.set(a, 12, now);
        Reader.run(l, a.south(), Direction.SOUTH, w, f, true);   // nobody there, so it forgets whom it read before
        p.teleportTo(a.getX() + .5, a.getY(), a.getZ() + 2.5);
        ItemStack record = null;
        for (int i = 0; i < 12 && record == null; i++) { w.charge(a.south(), 4000); record = Reader.run(l, a.south(), Direction.SOUTH, w, f, true); }
        check(record != null && p.hasEffect(net.minecraft.world.effect.MobEffects.NAUSEA), "read, and felt");
        p.removeAllEffects();
        put(l, a, Blocks.AIR);
        l.getEntitiesOfClass(net.minecraft.world.entity.item.ItemEntity.class, new net.minecraft.world.phys.AABB(a).inflate(6)).forEach(net.minecraft.world.entity.Entity::discard);

        // The suit: through a wall for 20 kJ, and one blow in ten seconds meets nobody.
        var bag = p.getInventory();
        bag.clearContent();
        var plates = java.util.List.of(Science.EXO.get(0).get(), Science.PHASE.get(), Science.EXO.get(2).get(), Science.EXO.get(3).get());
        for (int i = 0; i < 4; i++) p.setItemSlot(Suit.SLOTS[i], new ItemStack(plates.get(i)));
        check(Suit.full(p) && Garden.Phase.worn(p), "a whole suit");
        var pack = Packs.joules(new ItemStack(Science.BATTERY_ITEM.get()), 60_000);
        bag.setItem(9, pack);
        for (int y = 0; y < 4; y++) for (int z = -1; z < 4; z++) for (int x = 3; x < 5; x++) put(l, a.offset(x, y, z), Blocks.STONE);
        p.teleportTo(a.getX() + 2.5, a.getY(), a.getZ() + 1.5); p.setYRot(-90); p.setXRot(0);
        String said = Garden.Phase.step(p);
        check(said == null && p.getX() > a.getX() + 5 && near(Packs.joules(bag.getItem(9)), 40_000, 1), "through the wall: " + said + ", " + p.position() + ", " + Packs.joules(bag.getItem(9)));
        p.removeAllEffects();
        var foe = net.minecraft.world.entity.EntityTypes.ZOMBIE.create(l, net.minecraft.world.entity.EntitySpawnReason.COMMAND);
        var one = new net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent(p, new net.neoforged.neoforge.common.damagesource.DamageContainer(src.mobAttack(foe), 6));
        Garden.Phase.hurt(one);
        var two = new net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent(p, new net.neoforged.neoforge.common.damagesource.DamageContainer(src.mobAttack(foe), 6));
        Garden.Phase.hurt(two);
        check(one.isCanceled() && !two.isCanceled() && near(Packs.joules(bag.getItem(9)), 30_000, 1), "one blow passes, the next does not");
        for (var s : Suit.SLOTS) p.setItemSlot(s, ItemStack.EMPTY);
        bag.clearContent();
        for (int y = 0; y < 4; y++) for (int z = -1; z < 4; z++) for (int x = 3; x < 5; x++) put(l, a.offset(x, y, z), Blocks.AIR);
        if (!play) p.setGameMode(net.minecraft.world.level.GameType.CREATIVE);
        for (int x = -2; x < 12; x++) for (int z = -2; z < 6; z++) put(l, a.offset(x, -1, z), Blocks.AIR);
    }

    /** Solid light, the Star Engine, sleeping energy, the Second Self, the hole, the ship and the Xenari. */
    private static void stars(ServerLevel l, BlockPos a, net.minecraft.server.level.ServerPlayer p) {
        long now = l.getGameTime();
        for (int x = -2; x < 12; x++) for (int z = -3; z < 6; z++) for (int y = -1; y < 7; y++) put(l, a.offset(x, y, z), y < 0 ? Blocks.STONE : Blocks.AIR);
        p.teleportTo(a.getX() + 30.5, a.getY(), a.getZ() + .5);
        // A bridge 3 wide that stops at a wall, a wall 4 high, and nothing without power.
        var w = new Works(); var f = new ManaField();
        var light = Science.EMITTER.get().defaultBlockState().setValue(Stars.Emitter.FACING, Direction.EAST);
        l.setBlock(a, light, 3);
        for (int z = -1; z < 2; z++) for (int y = 0; y < 5; y++) put(l, a.offset(6, y, z), Blocks.STONE);
        check(Stars.Emitter.run(light, l, a, w) == 0, "no power, no light");
        w.charge(a, 6000);
        int n = Stars.Emitter.run(light, l, a, w);
        check(n == 15 && near(w.stored(a), 6000 - 750, 1e-6) && l.getBlockState(a.offset(5, 0, 1)).is(Science.HARD_LIGHT.get()) && !l.getBlockState(a.offset(5, 0, 1)).getCollisionShape(l, a.offset(5, 0, 1)).isEmpty(), "a bridge: " + n);
        for (int x = 1; x < 6; x++) for (int z = -1; z < 2; z++) put(l, a.offset(x, 0, z), Blocks.AIR);
        n = Stars.Emitter.run(light.setValue(Stars.Emitter.WALL, true), l, a, w);
        check(n == 20 && l.getBlockState(a.offset(3, 3, 0)).is(Science.HARD_LIGHT.get()), "a wall: " + n);
        for (int x = 1; x < 7; x++) for (int z = -1; z < 2; z++) for (int y = 0; y < 5; y++) put(l, a.offset(x, y, z), Blocks.AIR);
        put(l, a, Blocks.AIR);

        // The engine: 50 kW for each mirror, open sky, no more than 40, and they come home when it is taken down.
        put(l, a, Science.ENGINE.get()); put(l, a.east(), Science.CABLE.get()); put(l, a.east(2), Science.NTH_FORGE.get());
        check(near(Stars.Engine.MIRROR, 50e3, 100), "a mirror: " + Stars.Engine.MIRROR);
        for (int i = 0; i < 41; i++) Stars.Engine.launch(l, a, w);
        check(Stars.Engine.mirrors(w, a) == 40, "forty mirrors: " + Stars.Engine.mirrors(w, a));
        double made = Stars.Engine.run(l, a, w);
        check(near(made, 2e6, 2000) && w.stored(a.east(2)) > 30e3, "two megawatts: " + made + ", " + w.stored(a.east(2)));
        // A Land Shaper on solid copper gets nearly all of it, one on thin cable hardly anything.
        put(l, a.east(), Blocks.COPPER_BLOCK.weathering().unaffected()); put(l, a.east(2), Science.SHAPER.get()); w = new Works(); w.pack(a, 40); Stars.Engine.run(l, a, w);
        check(w.stored(a.east(2)) > 1.4e6, "a Land Shaper on solid copper gets " + w.stored(a.east(2)));
        put(l, a.above(3), Blocks.STONE);
        check(Stars.Engine.run(l, a, w) == 0, "not through a roof");
        for (var q : new BlockPos[]{a.above(3), a, a.east(), a.east(2)}) put(l, q, Blocks.AIR);

        // Works remembers a place with both a pattern and a charge.
        w = new Works(); w.pack(a, 7); w.program(a, new Works.Program("x", "y"));
        check(w.saved(a), "a charge and a pattern in one place are both saved");

        Garden.NULLS.clear(); Garden.DECAYS.clear();
        // Energy asleep: machines stand still, batteries give nothing, half of it in the milder one, and magic does not care.
        w = new Works();
        put(l, a.above(), Blocks.IRON_BLOCK); f.set(a.above(), 5, now);
        p.teleportTo(a.getX() + 3.5, a.getY(), a.getZ() + .5);
        p.setGameMode(net.minecraft.world.level.GameType.SURVIVAL);
        var bag = p.getInventory(); bag.clearContent();
        var pack = Packs.joules(new ItemStack(Science.BATTERY_ITEM.get()), 60_000);
        bag.setItem(9, pack);
        check(Packs.draw(l, p, 1000), "awake");
        check(Stars.Dormancy.run(l, a, 0, w, f) && near(f.get(a.above()), 4.8, 1e-6) && !Packs.draw(l, p, 1000) && Stars.Dormancy.sleeps(p) && !Jammer.jams(p), "asleep, but not the magic");
        put(l, a.east(), Science.CORE.get());
        Works.of(l).charge(a.east(), 20e3);
        l.getBlockState(a.east()).tick(l, a.east(), l.getRandom());
        check(near(Works.of(l).stored(a.east()), 20e3, 1), "a machine stands still");
        put(l, a.east(), Blocks.AIR);
        double had = Packs.joules(bag.getItem(9));
        Stars.Dormancy.run(l, a, 2, w, f);
        check(near(had - Packs.joules(bag.getItem(9)), Packs.FULL / 100, 1), "a battery leaks: " + had + " to " + Packs.joules(bag.getItem(9)));

        // A Xenari: its shield takes the first 40, and has none in the field. It greets, and gives one part once.
        var x = Science.XENARI.get().create(l, net.minecraft.world.entity.EntitySpawnReason.COMMAND);
        x.setNoAi(true); x.setPos(a.getX() + 4.5, a.getY(), a.getZ() + 3.5);
        l.waitForEntities(net.minecraft.world.level.ChunkPos.containing(a), 2);
        l.addFreshEntity(x);
        x.hurtServer(l, l.damageSources().generic(), 10);
        check(x.getHealth() < x.getMaxHealth() && x.shield == Xenari.SHIELD, "asleep it can't shield: " + x.getHealth() + ", " + x.shield);
        Stars.Dormancy.UP.clear();
        x.setHealth(x.getMaxHealth()); x.damageCooldownTime = 0;
        x.hurtServer(l, l.damageSources().generic(), 30);
        check(x.getHealth() == x.getMaxHealth() && near(x.shield, 10, .01), "the shield takes it: " + x.shield);
        x.damageCooldownTime = 0;
        x.hurtServer(l, l.damageSources().generic(), 30);
        check(x.getHealth() < x.getMaxHealth() && x.shield == 0, "and then it is down: " + x.getHealth());
        PlayerPoints.journal(p).remove("sciXenari");
        bag.clearContent();
        x.greet(p); x.greet(p);
        check(bag.countItem(Science.PART.get()) == 1, "one present: " + bag.countItem(Science.PART.get()));
        bag.clearContent();
        p.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, new ItemStack(eternia.forging.Forging.ORICHALCUM.get(), 2));
        x.interact(p, net.minecraft.world.InteractionHand.MAIN_HAND, x.position());
        check(bag.countItem(Science.PART.get()) == 2 && bag.countItem(eternia.forging.Forging.ORICHALCUM.get()) == 1, "two parts for Star Metal: " + bag.countItem(Science.PART.get()));
        bag.clearContent();
        x.discard();
        PlayerPoints.journal(p).putString("sciNow", "p8"); PlayerPoints.journal(p).putInt("sciLeft", 48000);
        check("Star Engine".equals(Research.hurry(p, Xenari.Part.LEARNS)) && PlayerPoints.journal(p).getIntOr("sciLeft", 0) == 36000, "a part teaches ten minutes");
        PlayerPoints.journal(p).remove("sciNow");
        put(l, a.above(), Blocks.AIR);

        // The Second Self calls its owner only when it is full.
        w = Works.of(l);
        put(l, a, Science.SECOND.get());
        check(Second.link(p, a, w).startsWith("{+"), "linked");
        for (int i = 0; i < 299; i++) { w.charge(a, Second.WATTS); Second.run(l, a, w); }
        p.teleportTo(a.getX() + 30.5, a.getY(), a.getZ() + .5);
        check(Second.wake(p) != null && p.getX() > a.getX() + 20, "not full yet");
        w.charge(a, Second.WATTS); Second.run(l, a, w);
        String no = Second.wake(p);
        check(no == null && p.distanceToSqr(net.minecraft.world.phys.Vec3.atCenterOf(a)) < 6 && w.pack(a) == 0, "awake beside it: " + no + ", " + p.position());
        l.removeBlock(a, false);
        check(Second.wake(p) != null && Second.wake(p) == null, "gone, and said once");
        l.getEntitiesOfClass(net.minecraft.world.entity.item.ItemEntity.class, new net.minecraft.world.phys.AABB(a).inflate(6)).forEach(net.minecraft.world.entity.Entity::discard);

        // The hole pulls harder the nearer you are, kills what falls in, eats 14 blocks of land and shuts.
        check(Stars.force(4) > Stars.force(16) && Stars.force(16) > Stars.force(28) && Stars.force(32) == 0 && Stars.force(12) > .06, "it pulls: " + Stars.force(4) + ", " + Stars.force(16));
        p.setGameMode(net.minecraft.world.level.GameType.CREATIVE);
        var pig = net.minecraft.world.entity.EntityTypes.PIG.create(l, net.minecraft.world.entity.EntitySpawnReason.COMMAND);
        pig.setNoAi(true); pig.setNoGravity(true); pig.setPos(a.getX() + 1, a.getY() + 1, a.getZ() + 1);
        l.addFreshEntity(pig);
        put(l, a.offset(9, 0, 0), Blocks.STONE);
        var hole = new Stars.Hole(a);
        int age = 0;
        while (Stars.pull(l, hole) && age < 500) age++;
        check(age == Stars.LASTS - 1 && !pig.isAlive(), "it shuts after " + age + ", and the pig is gone");
        while (!Neutrino.FADING.get(l).isEmpty()) Neutrino.step(l);
        check(l.getBlockState(a.offset(9, 0, 0)).isAir() && l.getBlockState(a.below()).isAir(), "the land is gone");
        pig.discard();

        // The ship crosses above the sky with its crew, to a world without Mana, and it needs fuel to fly.
        var xenar = l.getServer().getLevel(Stars.XENAR);
        check(xenar != null, "Xenar is there");
        check(Ambient.land(xenar, a) == 0 && Ambient.takeLand(xenar, a, 10) == 0, "no Mana on Xenar");
        var ship = new Starship(Science.STARSHIP.get(), l);
        ship.setPos(a.getX() + .5, a.getY() + 40, a.getZ() + .5);
        l.addFreshEntity(ship);
        var up = new net.minecraft.world.entity.player.Input(true, false, false, false, true, false, false);
        for (int i = 0; i < 20; i++) ship.fly(l, up);
        check(ship.getY() < a.getY() + 40, "no fuel, no flight");
        ship.setItem(0, new ItemStack(Science.DEUTERIUM.get(), 2));
        double low = ship.getY();
        for (int i = 0; i < 60; i++) ship.fly(l, up);
        check(ship.getY() > low + 25 && near(ship.left(), 1200 - 3, .1), "it climbs: " + (ship.getY() - low) + ", " + ship.left());
        var cow = net.minecraft.world.entity.EntityTypes.COW.create(l, net.minecraft.world.entity.EntitySpawnReason.COMMAND);
        cow.setPos(ship.position()); l.addFreshEntity(cow);
        check(cow.startRiding(ship, true, true), "a cow aboard");
        var there = ship.cross(l);
        check(there instanceof Starship s && s.level() == xenar && near(s.getY(), Starship.ARRIVES, .1) && s.getPassengers().size() == 1 && near(s.left(), 1197, .1), "it arrives with its crew and its fuel: " + there + " " + (there == null ? "" : there.getPassengers()));
        there.getPassengers().forEach(net.minecraft.world.entity.Entity::discard);
        ((Starship) there).clearContent();
        there.discard();
        for (int px = -2; px < 12; px++) for (int z = -3; z < 6; z++) put(l, a.offset(px, -1, z), Blocks.AIR);
    }

    /** Launch-test picture: Age 8 on solid light, with a Xenari and a ship. */
    public static void stars(net.minecraft.server.level.ServerPlayer p) {
        var l = p.level();
        var at = new BlockPos(140, 260, 16);
        for (int x = -7; x < 10; x++) for (int z = -10; z < 10; z++) { put(l, at.offset(x, -1, z), Blocks.SMOOTH_STONE); for (int y = 0; y < 7; y++) put(l, at.offset(x, y, z), Blocks.AIR); }
        int x = -4;
        for (var b : java.util.List.of(Science.ENGINE, Science.DORMANCY, Science.SECOND, Science.SINGULARITY)) { put(l, at.offset(x, 0, 2), b.get()); x += 2; }
        l.setBlock(at.offset(4, 0, 2), Science.EMITTER.get().defaultBlockState().setValue(Stars.Emitter.FACING, Direction.EAST).setValue(Stars.Emitter.WALL, true), 3);
        Works.of(l).charge(at.offset(4, 0, 2), 200e3);
        var man = Science.XENARI.get().create(l, net.minecraft.world.entity.EntitySpawnReason.COMMAND);
        man.setNoAi(true); man.setPos(at.getX() + 2.2, at.getY(), at.getZ() + 4.2); man.setYRot(0); man.setYHeadRot(0); man.setYBodyRot(0); man.addTag("smoke_age4");
        l.addFreshEntity(man);
        var ship = new Starship(Science.STARSHIP.get(), l);
        ship.setPos(at.getX() - .5, at.getY() + 2.4, at.getZ() - 4); ship.setYRot(35); ship.addTag("smoke_age4"); ship.setNoGravity(true);
        l.addFreshEntity(ship);
        p.getInventory().clearContent();
        p.getInventory().setItem(0, new ItemStack(Science.LIGHT_BLADE.get())); p.getInventory().setItem(1, new ItemStack(Science.PART.get())); p.getInventory().setItem(2, new ItemStack(Science.MIRROR.get())); p.getInventory().setItem(3, new ItemStack(Science.STARSHIP_ITEM.get()));
    }

    /** Launch-test picture: Age 7    }

    /** Launch-test picture: Age 7, and the Phase Suit on its wearer. */
    public static void garden(net.minecraft.server.level.ServerPlayer p) {
        var l = p.level();
        var at = new BlockPos(120, 260, 16);
        for (int x = -7; x < 10; x++) for (int z = -8; z < 10; z++) { put(l, at.offset(x, -1, z), Blocks.SMOOTH_STONE); for (int y = 0; y < 6; y++) put(l, at.offset(x, y, z), Blocks.AIR); }
        int x = -4;
        for (var b : java.util.List.of(Science.NTH_FORGE, Science.CORE, Science.NULLIFIER, Science.DECAYER, Science.NTH_READER)) { put(l, at.offset(x, 0, 2), b.get()); x += 2; }
        l.setBlock(at.offset(4, 0, 2), Science.NTH_READER.get().defaultBlockState().setValue(Reader.FACING, Direction.SOUTH), 3);
        var plates = java.util.List.of(Science.EXO.get(0).get(), Science.PHASE.get(), Science.EXO.get(2).get(), Science.EXO.get(3).get());
        var stand = net.minecraft.world.entity.EntityTypes.ARMOR_STAND.create(l, net.minecraft.world.entity.EntitySpawnReason.COMMAND);
        stand.setPos(at.getX() + 2.5, at.getY(), at.getZ() + 4.5); stand.setYRot(0);
        for (int i = 0; i < 4; i++) stand.setItemSlot(Suit.SLOTS[i], new ItemStack(plates.get(i)));
        stand.addTag("smoke_age4");
        l.addFreshEntity(stand);
        p.getInventory().clearContent();
        p.getInventory().setItem(0, new ItemStack(Science.PHASE.get()));
    }

    /** Launch-test picture: Age 6, with a small ring. */
    /** For pictures: into the air over the nearest forest, looking west. */
    public static void woods(net.minecraft.server.level.ServerPlayer p) {
        var l = p.level().getServer().overworld();
        java.util.function.BiFunction<Integer, Integer, net.minecraft.core.Holder<net.minecraft.world.level.biome.Biome>> biome = (x, z) -> l.getUncachedNoiseBiome(x >> 2, 18, z >> 2);
        java.util.function.BiPredicate<Integer, Integer> wood = (x, z) -> biome.apply(x, z).is(net.minecraft.tags.BiomeTags.IS_FOREST) || biome.apply(x, z).is(net.minecraft.tags.BiomeTags.IS_TAIGA);
        BlockPos at = new BlockPos(3000, 70, 3000);
        search: for (int r = 0; r < 60; r++) for (int i = -r; i <= r; i++) for (int k = -r; k <= r; k += Math.abs(i) == r ? 1 : Math.max(1, 2 * r)) {
            int x = 3000 + i * 96, z = 3000 + k * 96;
            if (wood.test(x, z) && wood.test(x - 60, z) && wood.test(x - 120, z) && !biome.apply(x - 420, z).is(net.minecraft.tags.BiomeTags.IS_OCEAN)) { at = new BlockPos(x, 70, z); break search; }
        }
        l.getChunk(at.getX() >> 4, at.getZ() >> 4);
        p.getAbilities().flying = true; p.onUpdateAbilities();
        p.teleportTo(l, at.getX() + .5, l.getHeight(net.minecraft.world.level.levelgen.Heightmap.Types.WORLD_SURFACE, at.getX(), at.getZ()) + 24, at.getZ() + .5, java.util.Set.of(), 90, 14, false);
    }
    /** For pictures: over the edge of the hole the last bomb left. */
    public static void brink(net.minecraft.server.level.ServerPlayer p) {
        var h = Voids.of(p.level()).holes.getLast();
        p.level().getChunk(h.x + 110 >> 4, h.z >> 4);
        p.teleportTo(p.level(), h.x + 110, p.level().getHeight(net.minecraft.world.level.levelgen.Heightmap.Types.WORLD_SURFACE, h.x + 110, h.z) + 60, h.z + .5, java.util.Set.of(), 90, 35, false);
    }
    /** For pictures: a Neutrino Bomb goes off this many blocks west of the player, in real land. */
    public static void wave(net.minecraft.server.level.ServerPlayer p, int west) {
        var l = p.level(); int x = p.getBlockX() - west, z = p.getBlockZ();
        l.getChunk(x >> 4, z >> 4);
        Neutrino.blow(l, l.getHeightmapPos(net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, new BlockPos(x, 0, z)), Neutrino.GATHERS);
    }
    /** What the void and the land look like to the one standing there, and how long a tick takes. */
    public static String aftermath(net.minecraft.server.level.ServerPlayer p) {
        var l = p.level(); var q = l.getHeightmapPos(net.minecraft.world.level.levelgen.Heightmap.Types.WORLD_SURFACE, p.blockPosition()).below();
        return "mana void " + (Voids.over(p) && eternia.artisans.Ambient.land(l, p.blockPosition()) == 0 ? "OK" : "FAILED") + ": " + l.getBlockState(q).getBlock().getName().getString() + " underfoot, "
            + String.format(java.util.Locale.ROOT, "%.1f", l.getServer().getAverageTickTimeNanos() / 1e6) + " ms a tick";
    }
    public static void calm(net.minecraft.server.level.ServerPlayer p) { Voids.close(p.level()); }
    public static void colliding(net.minecraft.server.level.ServerPlayer p) {
        var l = p.level();
        var at = new BlockPos(100, 260, 16);
        for (int x = -7; x < 12; x++) for (int z = -8; z < 10; z++) { put(l, at.offset(x, -1, z), Blocks.SMOOTH_STONE); for (int y = 0; y < 6; y++) put(l, at.offset(x, y, z), Blocks.AIR); }
        for (int i = 0; i < 6; i++) for (var q : new BlockPos[]{at.offset(i - 2, 0, -6), at.offset(i - 2, 0, -1), at.offset(-2, 0, i - 6), at.offset(3, 0, i - 6)}) l.setBlock(q, Science.PIPE.get().defaultBlockState(), 3);
        l.setBlock(at.offset(0, 0, -1), Science.SMASHER.get().defaultBlockState(), 3);
        int x = -3;
        for (var b : java.util.List.of(Science.FUSION, Science.SATURATOR, Science.PAD, Science.NEUTRINO)) { put(l, at.offset(x, 0, 2), b.get()); x += 2; }
        p.getInventory().setItem(0, new ItemStack(Science.JAR.get())); p.getInventory().setItem(1, new ItemStack(Science.DEUTERIUM.get())); p.getInventory().setItem(2, new ItemStack(Science.PIPE.get()));
    }

    /** Launch-test picture: Age 5, with a running reactor. */
    public static void splitting(net.minecraft.server.level.ServerPlayer p) {
        var l = p.level();
        var at = new BlockPos(80, 260, 16);
        for (int x = -7; x < 14; x++) for (int z = -5; z < 10; z++) { put(l, at.offset(x, -1, z), Blocks.SMOOTH_STONE); for (int y = 0; y < 6; y++) put(l, at.offset(x, y, z), Blocks.AIR); }
        int x = -5;
        for (var b : java.util.List.of(Science.FOUNDRY, Science.READER, Science.LAB, Science.REACTOR, Science.PACIFIER, Science.BOMB)) { put(l, at.offset(x, 0, 0), b.get()); x += 2; }
        l.setBlock(at.offset(-3, 0, 0), Science.READER.get().defaultBlockState().setValue(Reader.FACING, Direction.SOUTH), 3);
        put(l, at.offset(7, 0, 0), Science.STAR.get()); put(l, at.offset(8, 0, 0), Science.GRAPHITE.get()); put(l, at.offset(9, 0, 0), Science.URANIUM_ORE.get());
        int slot = 0;
        for (var i : java.util.List.of(Science.GEIGER, Science.SYRINGE, Science.URANIUM, Science.ENRICHED, Science.ROD_ITEM, Science.SPENT_ROD)) p.getInventory().setItem(slot++, new ItemStack(i.get()));
        p.getInventory().setItem(6, Lab.holding(Science.SERUM.get(), "minecraft:cat"));
        p.getInventory().setItem(7, Reader.book(p.getName().getString(), Reader.read(l, p)));
    }

    /** What the launch test's player got out of a real jump and a real second press of the key. */
    public static String jumped(double top) { return top > 263 ? "OK: up at " + Machines.one(top) : "FAILED: only at " + top; }
    public static void power(net.minecraft.server.level.ServerPlayer p) { Works.of(p.level()).charge(new BlockPos(41, 265, -12), 8000); }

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
        var north = at.offset(0, 0, -4);
        for (int x = -4; x < 12; x++) for (int z = -5; z < 3; z++) put(l, north.offset(x, -1, z), Blocks.SMOOTH_STONE);
        for (int x = -4; x < 12; x++) for (int z = -5; z < 3; z++) for (int y = 0; y < 6; y++) put(l, north.offset(x, y, z), Blocks.AIR);
        var shaft = Science.SHAFT.get().defaultBlockState();
        var wind = Science.WIND.get().defaultBlockState().setValue(Machines.Wheel.AXIS, Direction.Axis.Z);
        l.setBlock(north.offset(-2, 1, 1), wind, 3);
        l.setBlock(north.offset(2, 1, 1), Science.WATER.get().defaultBlockState().setValue(Machines.Wheel.AXIS, Direction.Axis.Z), 3);
        l.setBlock(north.offset(2, 1, 0), shaft.setValue(Machines.Shaft.AXIS, Direction.Axis.Z), 3);
        put(l, north.offset(5, 0, 1), Blocks.BARREL);
        put(l, north.offset(5, 1, 1), Science.BOILER.get());
        l.setBlock(north.offset(6, 1, 1), shaft.setValue(Machines.Shaft.AXIS, Direction.Axis.X), 3);
        put(l, north.offset(7, 1, 1), Science.GEARBOX.get());
        l.setBlock(north.offset(7, 2, 1), Science.PUMP.get().defaultBlockState().setValue(Machines.Pump.FACING, Direction.WEST), 3);
        put(l, north.offset(6, 2, 1), Science.WARD.get());
        put(l, north.offset(9, 0, 1), Blocks.BARREL);
        put(l, north.offset(9, 1, 1), Science.LATHE.get());
        put(l, north.offset(9, 2, 1), Blocks.DROPPER);
        l.setBlock(north.offset(8, 1, 1), shaft.setValue(Machines.Shaft.AXIS, Direction.Axis.X), 3);
        if (l.getBlockEntity(north.offset(5, 0, 1)) instanceof net.minecraft.world.Container c) c.setItem(0, new ItemStack(Items.COAL, 16));
        var drum = Works.of(l).boiler(north.offset(5, 1, 1)); drum.water = 50; drum.temp = 150;
        l.setBlock(north.offset(0, 0, -3), Blocks.BARREL.defaultBlockState(), 3);
        l.setBlock(north.offset(0, 1, -3), Science.CANNON.get().defaultBlockState().setValue(Machines.Cannon.FACING, Direction.EAST).setValue(Machines.Cannon.AIM, 1), 3);
        put(l, north.offset(4, 5, -3), Science.HOIST.get());
        for (int i = 1; i < 5; i++) put(l, north.offset(4, 5 - i, -3), Blocks.IRON_CHAIN);
        for (int x = -4; x < 12; x++) l.setBlock(north.offset(x, 0, -1), Science.RAIL.get().defaultBlockState().setValue(net.minecraft.world.level.block.RailBlock.SHAPE, net.minecraft.world.level.block.state.properties.RailShape.EAST_WEST), 2);
        var ship = new Airship(Science.AIRSHIP.get(), l);
        ship.setPos(north.getX() + 6, north.getY() + 4, north.getZ() - 12); ship.setYRot(60); ship.heat(Airship.balance(0)); ship.setItem(0, new ItemStack(Items.COAL, 16));
        l.addFreshEntity(ship);
        int slot = 0;
        for (var i : java.util.List.of(Science.REPEATER, Science.RIFLE, Science.BOLT, Science.IRON_SHOT, Science.COPPER_SHOT, Science.BALL, Science.AIRSHIP_ITEM)) p.getInventory().setItem(slot++, new ItemStack(i.get()));
        p.getInventory().setItem(7, new ItemStack(Science.HOIST.get())); p.getInventory().setItem(8, new ItemStack(Science.RAIL.get()));
        Research.grant(p, "m1");
        Research.sync(p, true);
    }
}
