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
            check(Research.grant(p, "all") == 11 && Research.knows(p, "p2"), "granting everything");
            check(Research.clear(p, "m1") == 1 && !Research.knows(p, "m1") && Research.clear(p, "all") == 11, "clearing");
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
            ManaField.of(l).step(l, l.getGameTime());
        } finally {
            Mock.leave(p);
            put(l, a.below(), Blocks.AIR); put(l, a.north(2), Blocks.AIR);
        }
        return "science OK: 48 technologies, leaks, poles, cube law, shielding, copper lines, 770 degrees, shafts, wheels, pump, steam, lathe, wards, crossbow, rifle, cannon, hoist, fast rails, airship, research; " + many.cells().size() + " wired blocks take " + String.format("%.1f", ms) + " ms a second";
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
    private static void give(net.minecraft.server.level.ServerPlayer p, Item item, int n) { p.getInventory().add(new ItemStack(item, n)); }

    /** Launch test, on the client: whether the pilot's own keys lit the burner. */
    public static String flown(net.minecraft.world.entity.player.Player p) {
        return p.getVehicle() instanceof Airship s && s.heat() > Airship.balance(0) + 1 ? "OK: " + s.report() : "FAILED: riding " + p.getVehicle() + (p.getVehicle() instanceof Airship s ? " at " + s.heat() : "");
    }

    /** Launch test: winds up the hoist from the picture below. */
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
