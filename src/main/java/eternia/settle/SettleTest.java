package eternia.settle;

import eternia.dev.Mock;
import eternia.economy.Money;
import eternia.folk.Citizen;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;

/** Launch test: every drawing in every land, and one settlement from its banner to a ruin and back. CI requires "settlements OK". */
public final class SettleTest {
    private SettleTest() {}
    private static void check(boolean ok, String what) { if (!ok) throw new IllegalStateException(what); }
    private static final int HALF = 46;

    /** Drawings: all blocks exist, all can be paid for, and each does what the page says of it. */
    static String drawings() {
        int n = 0; var bad = new java.util.TreeSet<String>();
        check(Plans.ids().equals(Rules.KINDS.keySet()), "drawings " + Plans.ids() + " and buildings " + Rules.KINDS.keySet());
        for (var k : Rules.KINDS.values()) {
            check(Rules.item(k.icon()) != Items.AIR, k.id() + " has no icon " + k.icon());
            for (String land : Draft.Palette.ALL.keySet()) {
                var p = Plans.get(k.id(), land); n++;
                for (var c : p.cells()) if (!(c.state().isAir() || Stuff.of(c.state()) != null || Ground.natural(c.state()) || java.util.List.of("water", "farmland", "wheat", "carrots", "potatoes", "beetroots", "carved_pumpkin", "coal_block", "magma_block", "blast_furnace").contains(net.minecraft.core.registries.BuiltInRegistries.BLOCK.getKey(c.state().getBlock()).getPath()))) bad.add(k.id() + " in " + land + " has " + c.state() + ", which nobody can pay for");
                if (!(p.high().getZ() == 0 && p.wide() <= 20 && p.deep() <= 20 && p.high().getY() <= 24)) bad.add(k.id() + " is " + p.wide() + " x " + p.deep());
                if (!(p.cells().stream().noneMatch(c -> c.at().equals(p.work()) && !c.state().getCollisionShape(net.minecraft.world.level.EmptyBlockGetter.INSTANCE, BlockPos.ZERO).isEmpty()))) bad.add("nobody can stand where the " + k.id() + " wants them: " + p.work());
                var says = java.util.regex.Pattern.compile("(\\d+) beds").matcher(k.gives()); int beds = says.find() ? Integer.parseInt(says.group(1)) : 0;
                if (p.beds().size() != beds) bad.add(k.id() + " has " + p.beds().size() + " beds, the page says " + beds);
            }
        }
        for (var s : Rules.STAGES) { for (String id : s.needs().keySet()) check(Rules.KINDS.containsKey(id), s.title() + " needs " + id); check(s.bring().isEmpty() || Rules.item(s.bring()) != Items.AIR, "no item " + s.bring()); }
        for (int i = 1; i < Rules.STAGES.size(); i++) for (String id : Rules.STAGES.get(i).needs().keySet()) check(Rules.KINDS.get(id).stage() < i, Rules.STAGES.get(i).title() + " needs a " + id + ", which only comes then");
        check(bad.isEmpty(), String.join("; ", bad));
        return n + " drawings";
    }

    /** Runs one danger from beginning to end and counts what it broke. */
    private static int peril(ServerLevel l, Settlement s, Perils.Kind k) {
        Perils.announce(l, s, k); check(s.peril == k, "no warning"); for (int i = 0; i < Perils.WARN; i++) Perils.second(l, s);
        var n = Perils.now(s); check(n != null, k + " never came"); if (k == Perils.Kind.RAID) { check(n.all >= 5, "only " + n.all + " raiders"); for (var x : s.sites) if (x.done && !x.plan.equals("store") && n.smashed < 6) for (var id : n.foes) if (l.getEntity(id) instanceof net.minecraft.world.entity.Mob m) m.snapTo(x.at.getX() + .5, x.at.getY() + 1, x.at.getZ() + .5); }
        var away = java.util.UUID.randomUUID(); if (k == Perils.Kind.RAID) { n.foes.add(away); n.seen.put(away, s.banner.offset(9000, 0, 9000)); for (int i = 0; i < 12; i++) Perils.second(l, s); check(n.foes.remove(away), "a raider whose land is asleep counts as beaten"); }
        for (int i = 0; i <= Perils.RAID && Perils.now(s) == n; i++) { if (k == Perils.Kind.RAID && i == 30) for (var id : List.copyOf(n.foes)) if (l.getEntity(id) instanceof net.minecraft.world.entity.LivingEntity e) e.kill(l); Perils.second(l, s); }
        check(Perils.now(s) == null, k + " never ends"); if (k == Perils.Kind.RAID) check(n.smashed > 0 && n.foes.isEmpty(), n.foes.size() + " raiders broke " + n.smashed + " blocks"); return n.smashed;
    }
    private static void mend(ServerLevel l, Settlement s) { for (int i = 0; i < 20000 && Crew.busy(s) instanceof Settlement.Site x; i++) { for (var k : Stuff.values()) s.stuff[k.ordinal()] = 600; check(Crew.step(l, s, x), x.plan + " is stuck at " + (x.done ? "a repair" : "" + s.plan(x).cells().get(Math.min(x.cursor, s.plan(x).cells().size() - 1)))); } }

    public static String test(ServerLevel l) {
        ServerPlayer p = null, q = null; Settlement s = null; String stage = "drawings"; var mid = new BlockPos(2200, 170, 2200);
        try {
            String drawn = drawings();
            stage = "land";
            l.getServer().getCommands().performPrefixedCommand(l.getServer().createCommandSourceStack().withSuppressedOutput(), "forceload add " + (mid.getX() - HALF) + " " + (mid.getZ() - HALF) + " " + (mid.getX() + HALF) + " " + (mid.getZ() + HALF));
            for (int x = -HALF >> 4; x <= HALF >> 4; x++) for (int z = -HALF >> 4; z <= HALF >> 4; z++) l.getChunk((mid.getX() >> 4) + x, (mid.getZ() >> 4) + z);
            for (int x = -HALF; x <= HALF; x++) for (int z = -HALF; z <= HALF; z++) for (int y = -3; y <= 0; y++) l.setBlock(mid.offset(x, y - 1, z), (y == 0 ? Blocks.GRASS_BLOCK : Blocks.DIRT).defaultBlockState(), 2);
            p = Mock.join(l, "founder", mid.getX() + .5, mid.getY(), mid.getZ() + 2.5); q = Mock.join(l, "heir", mid.getX() + 1.5, mid.getY(), mid.getZ() + 2.5);
            l.waitForEntities(net.minecraft.world.level.ChunkPos.containing(mid), 3);

            stage = "founding";
            l.setBlock(mid, Settle.BANNER.get().defaultBlockState(), 3);
            String no = Desk.found(l, p, mid); check(no == null, "refused: " + no);
            s = Settlements.owned(l, p.getUUID());
            check(s != null && s.people.size() == 4 && s.sites.size() == 3, "the camp has " + s.people.size() + " people and " + s.sites.size() + " plans");
            check(Desk.refuse(l, p, mid.offset(400, 0, 0)) != null && Desk.refuse(l, q, mid.offset(60, 0, 0)) != null, "a second settlement was allowed");
            check(p.getInventory().countItem(Settle.WAND.get()) == 1, "no wand");
            for (int i = 0; i < 8; i++) Settlers.tend(l, s);
            check(Settlers.roll(l, s).startsWith("4 of 4 here, 0 twice"), Settlers.roll(l, s));

            stage = "the first buildings";
            int blocks = 0, seconds = 0;
            for (; Crew.busy(s) != null && seconds < 3600; seconds++) { for (int i = 0; i < 20; i++) Crew.tick(l, s, 1); Life.second(l, s); }
            check(Crew.busy(s) == null, "after an hour " + s.sites.getFirst().cursor + " blocks stand, missing " + s.lacks);
            check(seconds < 1200, "the first camp took " + seconds + " s");
            for (var x : s.sites) { Crew.look(l, s, x); check(x.damage == 0, x.plan + " is " + x.damage + " broken when finished: " + (x.broken.isEmpty() ? "" : s.plan(x).cells().get(x.broken.peek()))); }
            check(s.beds() == 4, s.beds() + " beds"); check(s.people.stream().allMatch(x -> x.home >= 0), "somebody has no bed");

            stage = "gathering"; double wood = s.has(Stuff.WOOD);
            for (int i = 0; i < 60; i++) Life.second(l, s);
            check(s.has(Stuff.WOOD) > wood + 3, "a minute brought " + (s.has(Stuff.WOOD) - wood) + " wood");
            check(s.has(Stuff.FOOD) > 0, "the first camp starves");

            stage = "placing"; for (var k : Stuff.values()) s.stuff[k.ordinal()] = 600;
            check(Desk.place(p, s, "inn", mid.offset(20, -1, 20), 0) != null, "a camp built an inn");
            check(Desk.place(q, s, "cottage", mid.offset(20, -1, 20), 0) != null, "a stranger gave orders");
            var spots = new BlockPos[4]; int found = 0;
            for (int turn = 0; turn < 4; turn++) for (int r = 14; r < 34 && spots[turn] == null; r += 4) for (int a = 0; a < 16; a++) { var at = mid.offset((int) (Math.cos(a * .4) * r), -1, (int) (Math.sin(a * .4) * r)); String id = new String[] {"cottage", "lodge", "trade", "farm"}[turn]; if (Desk.fits(l, s, id, at, turn) == null) { spots[turn] = at; check(Desk.place(p, s, id, at, turn) == null, "it fits but can't be placed"); found++; break; } }
            check(found == 4, "only " + found + " of 4 fit");
            check(Desk.fits(l, s, "tent", spots[0], 0) != null, "a tent inside a cottage"); check(Desk.fits(l, s, "tent", mid.offset(90, -1, 0), 0) != null, "a tent outside the land");
            l.setBlock(mid.offset(-30, -1, -30), Blocks.WATER.defaultBlockState(), 2); check(Desk.fits(l, s, "tent", mid.offset(-30, -1, -28), 0) != null, "a tent on water"); l.setBlock(mid.offset(-30, -1, -30), Blocks.GRASS_BLOCK.defaultBlockState(), 2);
            var cottage = s.sites.get(3); double had = s.has(Stuff.WOOD); int cost = s.plan(cottage).cost().get(Stuff.WOOD);
            while (!cottage.done) check(Crew.step(l, s, cottage), "stuck at " + cottage.cursor + ", missing " + s.lacks);
            check(Math.abs(had - s.has(Stuff.WOOD) - cost) < 1, "the cottage took " + (had - s.has(Stuff.WOOD)) + " wood, not " + cost);
            while (Crew.busy(s) instanceof Settlement.Site x) { for (var k : Stuff.values()) s.stuff[k.ordinal()] = 600; check(Crew.step(l, s, x), x.plan + " is stuck at " + s.plan(x).cells().get(Math.min(x.cursor, s.plan(x).cells().size() - 1))); blocks++; }
            for (var x : s.sites) { Crew.look(l, s, x); check(x.damage == 0, x.plan + ", turned " + x.turn + ", lacks " + (x.broken.isEmpty() ? "" : s.plan(x).cells().get(x.broken.peek()))); }
            check(s.people.stream().anyMatch(x -> x.role.equals("farmer")) && s.people.stream().anyMatch(x -> x.role.equals("woodcutter")), "nobody took the work: " + s.people.stream().map(x -> x.role).toList());
            check(s.people.stream().anyMatch(x -> x.home == cottage.id), "nobody moved out of the tents");

            stage = "newcomers"; s.mood = 70; int before = s.people.size(); for (int i = 0; i < Rules.ARRIVE * 2 + 2; i++) Life.second(l, s); check(s.people.size() > before, "nobody came");

            stage = "no materials"; s.stuff[0] = 0; s.stuff[1] = 0; Settle.hurt(l, s, 6); check(s.damage() > .05, "only " + s.damage() + " broken");
            for (var x : s.sites) while (x.done && x.broken.peek() != null && Crew.step(l, s, x)) { } check(s.lacks != null, "it was mended out of nothing"); check(Life.reasons(s).stream().anyMatch(r -> r.text().startsWith("Nothing to mend")), "nobody minds");
            stage = "Trade Post"; p.getInventory().clearContent(); check(Desk.buy(p, s, Stuff.WOOD, 1).contains("can't pay"), "free wood"); Money.reward(p, 100); check(Desk.buy(p, s, Stuff.WOOD, 2).startsWith("{+"), "no wood for coins"); check(s.has(Stuff.WOOD) == 128 && Money.balance(p) == 100 - 2 * Stuff.WOOD.buy, "paid " + Money.balance(p) + " for " + s.has(Stuff.WOOD));
            check(Desk.sell(p, s, Stuff.WOOD).startsWith("Sold"), "Veyr buys nothing"); for (var k : Stuff.values()) { check(k.sell * 2 <= k.buy, "trade makes money"); s.stuff[k.ordinal()] = 600; }
            stage = "mending"; for (int i = 0; i < 8000 && Crew.busy(s) instanceof Settlement.Site x; i++) Crew.step(l, s, x); for (var x : s.sites) Crew.look(l, s, x); check(s.damage() == 0, "still " + s.damage() + " broken");
            stage = "a friend's changes"; var wall = s.plan(cottage).cells().stream().filter(c -> Crew.counts(c.state()) && c.at().getY() == 2).findFirst().orElseThrow(); l.removeBlock(cottage.world(wall.at()), false); Crew.taken(s, cottage.world(wall.at())); Crew.look(l, s, cottage); check(cottage.damage == 0, "they mend what a friend took out");

            stage = "copying"; var plan = s.plan(cottage); var t = Settlement.turn(cottage.turn); var drawing = Copies.read("own1", Copies.draw(l, cottage.at.offset(plan.low().rotate(t)), cottage.at.offset(plan.high().rotate(t)), t.rotate(Direction.SOUTH)));
            int worth = plan.cells().stream().filter(c -> !Stuff.second(c.state()) && !c.state().isAir() && Stuff.of(c.state()) == Stuff.WOOD).mapToInt(c -> Stuff.cost(c.state())).sum();
            check(drawing.beds().size() == plan.beds().size() && drawing.wide() == plan.wide() && Math.abs(drawing.cost().get(Stuff.WOOD) - worth) < 32 && worth > plan.cost().get(Stuff.WOOD), "the copy has " + drawing.beds().size() + " beds and costs " + drawing.cost() + ", not " + worth + " wood");
            check(Desk.copy(p, s, cottage.at.offset(plan.low().rotate(t)), cottage.at.offset(plan.high().rotate(t))) == null && s.designs.containsKey("own1"), "no copy on the page");
            stage = "the wand"; double left = s.has(Stuff.STONE); int n = Wand.fill(p, s, mid.offset(-40, 0, -40), mid.offset(-37, 2, -40), Blocks.COBBLESTONE.defaultBlockState(), 12, 4); check(n == 12 && s.has(Stuff.STONE) == left - 12, "a wall of " + n); check(Wand.fill(p, s, mid.offset(-40, 0, -39), mid.offset(-37, 2, -39), Blocks.DIAMOND_BLOCK.defaultBlockState(), 12, 4) == 0, "a wall of diamonds");
            stage = "nothing multiplies"; s.stuff[0] = 600; Wand.fill(p, s, mid.offset(-40, 0, -38), mid.offset(-37, 2, -38), Blocks.OAK_LOG.defaultBlockState(), 12, 4); check(s.has(Stuff.WOOD) == 600 - 12 * 4, "12 logs cost " + (600 - s.has(Stuff.WOOD)) + " wood and are worth 48");
            for (var x : new ItemStack[] {new ItemStack(Items.OAK_LOG), new ItemStack(Items.HAY_BLOCK), new ItemStack(Items.OAK_PLANKS), new ItemStack(Items.COBBLESTONE), new ItemStack(Items.STONE_BRICKS)}) check(Stuff.cost(net.minecraft.world.level.block.Block.byItem(x.getItem()).defaultBlockState()) >= Stuff.value(x), "building with " + x + " makes something out of nothing");
            stage = "a stranger"; var other = s.plan(cottage).cells().stream().filter(c -> Crew.counts(c.state()) && c.at().getY() == 2 && !cottage.left.contains(c.at().asLong())).findFirst().orElseThrow(); var spot = cottage.world(other.at()); var room = new net.minecraft.world.phys.AABB(spot).inflate(4);
            for (var e : l.getEntitiesOfClass(net.minecraft.world.entity.item.ItemEntity.class, room)) e.discard(); q.gameMode.destroyBlock(spot);
            check(l.getBlockState(spot).isAir() && l.getEntitiesOfClass(net.minecraft.world.entity.item.ItemEntity.class, room).isEmpty(), "a stranger carries the city off"); Crew.look(l, s, cottage); check(cottage.damage > 0, "nobody mends what a stranger broke"); mend(l, s);
            stage = "a bomb"; var shop = s.first("store"); var chest = s.plan(shop).cells().stream().filter(c -> c.state().is(Settle.STORE.get())).findFirst().orElseThrow(); l.removeBlock(mid, false); l.removeBlock(shop.world(chest.at()), false); Life.keep(l, s);
            check(l.getBlockState(mid).is(Settle.BANNER.get()) && l.getBlockState(shop.world(chest.at())).is(Settle.STORE.get()), "the banner or the store stays away");
            stage = "a friend who left"; s.friends.put(java.util.UUID.randomUUID(), "Goner"); check(Settle.friend(q, s, "Goner").startsWith("Only") && Settle.friend(p, s, "goner").contains("no longer") && s.friends.isEmpty(), "a friend who is away can't be removed");
            stage = "the store"; var logs = new ItemStack(Items.OAK_LOG, 10); s.stuff[0] = 0; check(Desk.put(s, logs) == 40 && logs.isEmpty(), "logs are not taken"); check(Stuff.of(new ItemStack(Items.DIAMOND_SWORD)) == null && Stuff.of(new ItemStack(Items.GOLDEN_APPLE)) == null, "the store eats treasure");
            Desk.page(p, s, "home", "");

            stage = "saving"; var saved = s.save(); check(Settlement.load(saved).save().equals(saved), "a settlement changes when it is saved");
            stage = "growing"; check(Life.grow(p, s) != null, "it grew without what it needs"); s.stage = 1;
            stage = "speed"; long start = System.nanoTime(); for (int i = 0; i < 400; i++) { Crew.tick(l, s, 1); if (i % 20 == 0) Life.second(l, s); } double ms = (System.nanoTime() - start) / 4e8; check(ms < 1.5, "a tick takes " + ms + " ms");

            stage = "learning"; s.stage = 2; Mock.leave(q); q = Mock.join(l, "heir", mid.getX() + 1.5, mid.getY(), mid.getZ() + 2.5);
            for (var k : Rules.KINDS.values()) { check(k.guard().isEmpty() == k.asks().isEmpty(), k.id() + " protects but asks nothing"); if (!k.asks().isEmpty()) check(Desk.lacks(q, k.id()) != null, "anyone can build a " + k.id()); }
            for (var k : Perils.Kind.values()) for (String way : new String[] {"science", "magic"}) check(Rules.KINDS.values().stream().anyMatch(x -> x.guard().equals(k.guard) && x.way().equals(way)), "no " + way + " against " + k.title);
            stage = "a storm and an earthquake"; int bare = peril(l, s, Perils.Kind.QUAKE); check(bare >= 20, "an earthquake broke " + bare + " blocks"); mend(l, s);
            int wind = peril(l, s, Perils.Kind.STORM); check(wind >= 8, "a storm broke " + wind + " blocks"); mend(l, s);
            stage = "raiders"; s.stage = 1; int raid = peril(l, s, Perils.Kind.RAID); check(raid >= 0 && s.book.size() >= 3, "the raid was not written down"); mend(l, s);
            stage = "the Trophy Hall"; Trophies.test(l, p, q, s, mid); Settlers.assign(l, s);
            stage = "the six that protect"; s.stage = 2; int put = s.sites.size(); for (String id : new String[] {"arc", "ward", "engine", "circle", "glasshouse", "shrine"}) check(Desk.pitch(l, s, id), "no room for the " + id); mend(l, s);
            while (s.people.size() < 20) Life.arrive(l, s); Settlers.assign(l, s); for (var x : s.sites.subList(put, s.sites.size())) check(x.works() && Perils.staffed(s, x), "nobody works at the " + x.plan);
            int held = peril(l, s, Perils.Kind.QUAKE); check(held * 5 < bare, "protected, and still " + held + " of " + bare + " blocks broke"); mend(l, s);
            check(Perils.harvest(s, eternia.world.Disasters.Climate.DROUGHT) == 1, "a drought reaches the glasshouse"); s.sites.get(put + 4).damage = 1; s.sites.get(put + 5).damage = 1; check(Perils.harvest(s, eternia.world.Disasters.Climate.DROUGHT) < .5, "a drought harms nobody"); mend(l, s);
            var arc = s.sites.get(put); var foe = net.minecraft.world.entity.EntityTypes.ZOMBIE.create(l, net.minecraft.world.entity.EntitySpawnReason.COMMAND); var by = arc.world(new BlockPos(0, 1, 3)); foe.snapTo(by.getX() + .5, by.getY(), by.getZ() + .5); foe.setNoAi(true); l.addFreshEntity(foe); s.add(Stuff.METAL, 50); s.add(Stuff.FOOD, 50); l.waitForEntities(net.minecraft.world.level.ChunkPos.containing(by), 1);
            Guards.work(l, s, arc); check(foe.getHealth() < foe.getMaxHealth() - 4, "a zombie stands under the Arc Tower with " + foe.getHealth() + " health"); foe.discard();
            check(Desk.page(p, s, "safety", "").getListOrEmpty("perils").size() == 3, "no Safety page"); check(Settle.gossip(l, l.getRandom()) != null, "nobody talks about it"); var kept = s.save(); check(Settlement.load(kept).save().equals(kept), "the book changes when it is saved");
            for (var x : List.copyOf(s.sites.subList(put, s.sites.size()))) { Crew.drop(s, x); } s.proud = 0; String perils = bare + " blocks fell in a quake, " + held + " when protected, " + wind + " in a storm, " + raid + " to raiders";

            stage = "hunger"; s.stage = 0; s.stuff[Stuff.FOOD.ordinal()] = 0; for (var x : s.sites) if (x.plan.equals("farm")) x.damage = 1; Settlers.assign(l, s); Settle.hurt(l, s, 2); s.stuff[0] = s.stuff[1] = s.stuff[3] = 0; int minutes = 0;
            for (; !s.ruined && minutes < 120; minutes++) for (int i = 0; i < 60; i++) { s.stuff[0] = s.stuff[1] = s.stuff[2] = 0; if (s.ruined) break; Life.second(l, s); }
            check(s.ruined && s.owner == null && s.people.isEmpty(), "still " + s.people.size() + " people after two hours of hunger, mood " + s.mood); check(minutes >= 8, "it fell in " + minutes + " minutes");
            stage = "ruin"; for (int i = 0; i < 300; i++) Life.ruin(l, s); check(!s.weeds.isEmpty(), "nothing grows in the ruin");
            Money.reward(q, 200); check(Desk.claim(q, s).startsWith("{+") && !s.ruined && s.people.size() == 4 && q.getUUID().equals(s.owner) && Money.balance(q) == 100, "nobody could claim it");
            Mock.leave(q); q = null; double food = s.has(Stuff.FOOD); for (int i = 0; i < 60; i++) Life.tick(l); check(s.has(Stuff.FOOD) == food, "time passes while its founder is away");
            stage = "giving up in danger"; p.getInventory().clearContent(); Money.reward(p, 100); s.ruined = true; s.owner = null; check(Desk.claim(p, s).startsWith("{+"), "nobody could claim it again"); Perils.start(l, s, Perils.Kind.QUAKE, true); check(Perils.now(s) != null, "no earthquake");
            Desk.act(p, s, "leave", "", 0); check(s.ruined && Perils.now(s) == null, "the danger outlives the city");
            return "settlements OK: " + drawn + ", first camp stands after " + seconds + " s, " + blocks + " steps for three more, ruin after " + minutes + " min of hunger, " + String.format(java.util.Locale.ROOT, "%.2f", ms) + " ms a tick, " + perils;
        } catch (Exception e) {
            eternia.dev.Smoke.LOG.error("settlements", e);
            return "settlements FAILED: [" + stage + "] " + e.getMessage();
        } finally {
            if (s != null) { for (var x : s.people) Settlers.gone(l, x); Settlements.of(l).all.remove(s); Settlements.of(l).setDirty(); }
            for (var e : l.getEntitiesOfClass(Citizen.class, new net.minecraft.world.phys.AABB(mid).inflate(90))) e.discard();
            if (p != null) Mock.leave(p); if (q != null) Mock.leave(q);
            l.getServer().getCommands().performPrefixedCommand(l.getServer().createCommandSourceStack().withSuppressedOutput(), "forceload remove " + (mid.getX() - HALF) + " " + (mid.getZ() - HALF) + " " + (mid.getX() + HALF) + " " + (mid.getZ() + HALF));
        }
    }
}
