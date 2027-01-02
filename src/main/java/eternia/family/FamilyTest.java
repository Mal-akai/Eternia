package eternia.family;

import eternia.artisans.PlayerPoints;
import eternia.dev.Mock;
import eternia.family.Kin.Person;
import eternia.family.Kin.Stage;
import eternia.folk.Citizen;
import eternia.folk.Look;
import eternia.folk.PeopleTest;
import eternia.folk.Relatives;
import eternia.look.Gene;
import eternia.look.Self;
import eternia.look.Trait;
import eternia.race.Physiology;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CropBlock;

/** Launch test: a life from the first walk to playing on as the child. CI requires "families OK". */
public final class FamilyTest {
    private FamilyTest() {}
    private static void check(boolean ok, String what) { if (!ok) throw new IllegalStateException(what); }

    public static String test(ServerLevel l) {
        ServerPlayer p = null, q = null; Citizen shop = null; var s = l.getServer(); var k = Kin.of(s); var r = RandomSource.create(11);
        var base = l.getRespawnData().pos(); var floor = new BlockPos((base.getX() & ~15) + 8, 290, (base.getZ() & ~15) + 8);   // all of it in one chunk
        var changed = BlockPos.betweenClosed(floor.offset(-7, 0, -7), floor.offset(7, 3, 7));
        try {
            // What a child gets from whom.
            int[] a = {18, 18, 18, 3, 3, 3}, b = {3, 3, 3, 18, 18, 18}; double strong = 0;
            for (int i = 0; i < 400; i++) { var c = Kin.scores(a, b, r); for (int n : c) check(n >= 3 && n <= 18, "a score of " + n); strong += c[0]; check(Trait.valid(Kin.traits(3, 12, r)), "traits"); }
            check(strong / 400 > 8 && strong / 400 < 13, "scores lean to one parent: " + strong / 400);
            check(Stage.of(0) == Stage.BABY && Stage.of(3L * Kin.DAY) == Stage.CHILD && Stage.of(10L * Kin.DAY) == Stage.ADULT, "stages");

            for (var x : changed) l.setBlock(x, x.getY() == floor.getY() ? Blocks.GRASS_BLOCK.defaultBlockState() : Blocks.AIR.defaultBlockState(), 2);
            p = Mock.join(l, "mum", floor.getX() + .5, floor.getY() + 1, floor.getZ() + .5); q = Mock.join(l, "dad", floor.getX() + 2.5, floor.getY() + 1, floor.getZ() + .5);
            l.waitForEntities(net.minecraft.world.level.ChunkPos.containing(floor), 0);
            Self.set(p, new Self(new Look(2, 2, 4, 1, 0, 0, 3, false, 0).pack(), 1, "Mira Oakhart", Trait.STURDY.bit() | Trait.LUCKY.bit(), Gene.with(0, Gene.Part.HAIR, Gene.VOID_HAIR), 1));

            // Courting somebody of a city: friends, three walks, a ring.
            shop = PeopleTest.stand(l, "stall0", "greengrocer", floor.offset(3, 1, 3), 0); shop.slot = "stall0"; String was = shop.who().name();
            Relatives.talk(p, shop); Relatives.answer(p, shop, "heart:date"); check(FamilyTalk.dates(p, shop) == 0, "a walk with a stranger");
            Relatives.befriend(p, shop, 100); Relatives.talk(p, shop); Relatives.answer(p, shop, "heart:ask"); check(k.spouse(Kin.me(p)) == null, "married without a single walk");
            k.dates.putInt(p.getStringUUID() + "|stall0", 2); Relatives.talk(p, shop); Relatives.answer(p, shop, "heart:date"); Relatives.answer(p, shop, "heart:quiet");
            if (FamilyTalk.dates(p, shop) < 3) k.dates.putInt(p.getStringUUID() + "|stall0", 3);   // not everybody likes silence
            Relatives.talk(p, shop); Relatives.answer(p, shop, "heart:ask"); check(k.spouse(Kin.me(p)) == null, "married without a ring");
            p.getInventory().add(new ItemStack(Items.GOLD_INGOT)); p.getInventory().add(new ItemStack(Items.DIAMOND)); Relatives.talk(p, shop); Relatives.answer(p, shop, "heart:ask");
            var me = Kin.me(p); var spouse = k.spouse(me);
            check(spouse != null && spouse.name.equals(was) && shop.isRemoved() && p.getInventory().countItem(Items.DIAMOND) == 0, "no wedding");
            var body = Bodies.body(s, spouse); check(body != null && body.kin().equals("" + spouse.id) && body.look() == spouse.look, "the spouse has no body: " + body + " " + spouse.dim + " " + spouse.at + " " + spouse.body + (body == null ? "" : " " + body.kin() + " " + body.look() + " " + spouse.look));
            var next = PeopleTest.stand(l, "stall0", "greengrocer", floor.offset(-3, 1, 3), 0); check(!next.who().name().equals(was) && next.who().key().equals("stall0~1"), "the same person sells again: " + next.who().name()); next.discard();
            check(Family.propose(q, p) != null && Family.propose(p, q) != null, "married twice");

            // A child: looks, traits and genes of both.
            Relatives.talk(p, body); Relatives.answer(p, body, "baby"); check(k.coming.size() == 1, "no raven"); Relatives.answer(p, body, "baby"); check(k.coming.size() == 1, "two ravens"); Relatives.hush(p);
            int own = spouse.genes; spouse.genes = 0;   // a hair gene of their own would take half of the children
            Person child = null; int inherited = 0; for (int i = 0; i < 200; i++) { var c = k.born(me, spouse, r); if (Gene.of(c.genes, Gene.Part.HAIR) == Gene.VOID_HAIR) inherited++; check(c.name.endsWith(" Oakhart") && c.child(me.id) && c.child(spouse.id) && Self.allowed(c.look & ~(1 << 24)) != -1, "a strange child: " + c.name); k.all.remove(c.id); }
            spouse.genes = own; check(inherited > 95, "her hair came to " + inherited + " of 200");   // two in three, 133 on average
            check(Family.child(p) != null, "a second raven by command");
            k.coming.clear(); child = k.born(me, spouse, r); child.scores = new int[] {18, 10, 14, 10, 10, 8}; child.race = "elf"; child.job = "follow"; child.boss = p.getUUID(); Bodies.place(child, l, floor.offset(1, 1, 1)); child.home = child.at; child.homeDim = child.dim;
            var cb = Bodies.spawn(s, k, child); check(cb.getScale() < .4 && cb.getMainHandItem().isEmpty(), "a baby of " + cb.getScale());
            check(Family.name(p, child.id, "Wick") != null && child.name.equals("Wick Oakhart") && Family.name(q, child.id, "Hob").startsWith("That name") && child.name.equals("Wick Oakhart"), "names");
            check(!cb.hurtServer(l, l.damageSources().mobAttack(cb), 5), "a baby was hurt");

            // Growing up, learning, working.
            long young = child.age; float small = cb.getScale(); Family.older(p, 3); check(child.stage() == Stage.CHILD && child.age > young && cb.getScale() > small + .1, "did not grow");
            Relatives.talk(p, cb); Relatives.answer(p, cb, "teach"); Relatives.answer(p, cb, "teach:5"); check(child.scores[5] == 9, "learned nothing"); Relatives.answer(p, cb, "teach"); Relatives.answer(p, cb, "teach:5"); check(child.scores[5] == 9, "two lessons a day");
            Relatives.answer(p, cb, "work"); Relatives.answer(p, cb, "farm"); check(child.job.equals("follow"), "child labour"); Relatives.hush(p);
            // Showing that you care: a hug, a game and a flower count once a day; a kiss is for the one you married.
            child.mood = 30; int heart = child.heart; Relatives.talk(p, cb); Relatives.answer(p, cb, "care"); Relatives.answer(p, cb, "kiss"); check(child.heart == heart, "kissed their child"); Relatives.answer(p, cb, "hug"); int after = child.mood; check(after == 37 && child.heart == heart + 4, "a hug: " + after + " " + child.heart);
            Relatives.answer(p, cb, "care"); Relatives.answer(p, cb, "hug"); check(child.mood == after, "two hugs count"); Relatives.answer(p, cb, "care"); Relatives.answer(p, cb, "play"); Relatives.answer(p, cb, "hand:left"); check(child.mood == after + 9, "the hand game");
            p.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, new ItemStack(Items.POPPY, 2)); for (int i = 0; i < 2; i++) { Relatives.answer(p, cb, "care"); Relatives.answer(p, cb, "flower"); } check(child.mood == after + 18 && p.getMainHandItem().getCount() == 1, "flowers: " + p.getMainHandItem()); p.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, ItemStack.EMPTY); Relatives.hush(p);
            child.felt = 0; child.talked = 0; Mood.day(child, 9, r); check(child.why.equals("I missed you") && child.mood == after + 6, "was not missed"); int felt = 0, moods = 0; for (int i = 10; i < 1010; i++) { child.talked = i; Mood.day(child, i, r); felt += child.mood; moods |= 1 << Mood.of(child.mood).ordinal(); } check(felt / 1000 > 50 && felt / 1000 < 75 && (moods & 14) == 14, "moods: " + felt / 1000 + ", " + moods); child.mood = 60;
            Relatives.talk(q, cb); Relatives.answer(q, cb, "wait"); check(child.job.equals("follow"), "a stranger gave orders"); Relatives.hush(q);
            Family.older(p, 7); check(child.grown() && cb.getMaxHealth() >= 24, "grown up with " + cb.getMaxHealth());
            p.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, new ItemStack(Items.IRON_SWORD)); Relatives.talk(p, cb); Relatives.answer(p, cb, "hand"); check(cb.getMainHandItem().is(Items.IRON_SWORD) && p.getMainHandItem().isEmpty() && Bodies.blow(cb, child) >= 10, "hits for " + Bodies.blow(cb, child));
            Relatives.answer(p, cb, "work"); Relatives.answer(p, cb, "farm"); check(child.job.equals("farm"), "does not farm"); Relatives.hush(p);
            l.setBlock(floor.offset(2, 0, 2), Blocks.FARMLAND.defaultBlockState(), 2); l.setBlock(floor.offset(2, 1, 2), ((CropBlock) Blocks.WHEAT).getStateForAge(7), 2);
            cb.snapTo(floor.getX() + 1.5, floor.getY() + 1, floor.getZ() + 1.5); check(Work.farm(l, cb, child) && !child.bag.isEmpty() && l.getBlockState(floor.offset(2, 1, 2)).getValue(CropBlock.AGE) == 0, "the field");
            check(Work.empty(p, child) > 0 && p.getInventory().countItem(Items.WHEAT) == 1 && child.bag.isEmpty(), "the harvest");
            // Wood, fish and the kitchen.
            var trunk = floor.offset(-4, 1, -4); for (int i = 0; i < 4; i++) l.setBlock(trunk.above(i), Blocks.BIRCH_LOG.defaultBlockState(), 2);
            check(Chores.tree(l, trunk).isEmpty(), "a pillar is no tree"); for (var d : net.minecraft.core.Direction.Plane.HORIZONTAL) for (int i = 2; i < 4; i++) l.setBlock(trunk.above(i).relative(d), Blocks.BIRCH_LEAVES.defaultBlockState(), 2);
            l.setBlock(trunk.above().east(), Blocks.OAK_PLANKS.defaultBlockState(), 2); check(Chores.tree(l, trunk).isEmpty(), "a house is no tree"); l.setBlock(trunk.above().east(), Blocks.AIR.defaultBlockState(), 2);
            var logs = Chores.tree(l, trunk); check(logs.size() == 4, "a tree of " + logs.size()); Chores.fell(l, child, trunk, logs); check(l.getBlockState(trunk).is(Blocks.BIRCH_SAPLING) && l.getBlockState(trunk.above()).isAir(), "after the axe: " + l.getBlockState(trunk));
            Work.empty(p, child); check(p.getInventory().countItem(Items.BIRCH_LOG) == 4, "wood: " + p.getInventory().countItem(Items.BIRCH_LOG));
            for (int i = 0; i < 20; i++) check(!Chores.caught(l, child, floor).isEmpty(), "nothing bites");
            l.setBlock(floor.offset(4, 1, -4), Blocks.FURNACE.defaultBlockState(), 2); l.setBlock(floor.offset(5, 1, -4), Blocks.BARREL.defaultBlockState(), 2); var box = (net.minecraft.world.Container) l.getBlockEntity(floor.offset(5, 1, -4));
            box.setItem(0, new ItemStack(Items.BEEF, 2)); box.setItem(1, new ItemStack(Items.RAW_IRON, 3)); check(Chores.meal(l, child, floor.offset(4, 1, -4)) && Chores.meal(l, child, floor.offset(4, 1, -4)) && !Chores.meal(l, child, floor.offset(4, 1, -4)) && box.countItem(Items.COOKED_BEEF) == 2 && box.countItem(Items.RAW_IRON) == 3, "the kitchen");
            box.clearContent(); child.job = "fish"; Bodies.dress(s, k, child, cb); Relatives.talk(p, cb); Relatives.answer(p, cb, "hand"); check(p.getInventory().countItem(Items.FISHING_ROD) == 0 && p.getInventory().countItem(Items.IRON_SWORD) == 1, "the rod is not theirs to give"); Relatives.hush(p); child.job = "farm";

            // Twins, and a tree where everybody has a place of their own.
            var one = k.born(me, spouse, r); var two = Family.twin(k, one, me, spouse, r); check(one.twin == two.id && two.twin == one.id && k.sibling(one, two), "twins");
            var leaves = Tree.leaves(p); var spots = Tree.lay(leaves); check(leaves.size() == 5 && leaves.getFirst().id() == me.id && spots.size() == 5 && new java.util.HashSet<>(spots.values()).size() == 5 && spots.get(one.id).row() == 1 && spots.get(spouse.id).row() == 0, "the tree: " + spots); k.all.remove(one.id); k.all.remove(two.id);

            var husk = net.minecraft.world.entity.EntityTypes.HUSK.create(l, net.minecraft.world.entity.EntitySpawnReason.COMMAND); eternia.progress.Awakened.ordinary(husk); husk.snapTo(floor.getX() + 2, floor.getY() + 1, floor.getZ() + 2); l.addFreshEntity(husk);
            check(cb.hurtServer(l, l.damageSources().mobAttack(husk), 500) && cb.isAlive() && child.rest > l.getGameTime() && cb.act() == Citizen.SIT, "fell and did not get up"); husk.discard(); child.rest = 0; cb.up(); cb.setHealth(20);
            Work.leave(s, k, child, Work.Trip.MINE); check(Bodies.body(s, child) == null && cb.isRemoved(), "two places at once"); Work.home(s, k, child); check(child.trip.isEmpty(), "never came home"); child.rest = 0;
            for (var t : Work.Trip.values()) for (int d = 2; d <= 20; d++) for (var x : Work.finds(t, d, d + 4, r)) check(!x.isEmpty() && x.getCount() <= x.getMaxStackSize(), "a find of " + x);

            // A life of their own, and grandchildren.
            child.own = true; child.news = -1; for (int i = 0; i < 60 && k.children(child).isEmpty(); i++) { child.news = -1; Work.own(s, k, child); } var grand = k.children(child);
            check(!grand.isEmpty() && k.above(me, grand.getFirst()) && k.close(me, grand.getFirst()), "no grandchildren");
            check(Heirs.heirs(k, Kin.me(p)).equals(List.of(child)), "heirs"); var big = Tree.lay(Tree.leaves(p)); check(big.size() >= 5 && new java.util.HashSet<>(big.values()).size() == big.size(), "the big tree: " + big); int shown = FamilyNet.rows(p).size(); check(shown >= 4, "the page shows " + shown);

            // Through what the world saves.
            var saved = Kin.again(k); check(saved.all.size() == k.all.size() && saved.get(child.id).name.equals(child.name) && java.util.Arrays.equals(saved.get(child.id).scores, child.scores) && saved.get(child.id).home.equals(child.home), "saving");

            // The last death: the child carries on, with the things and the home.
            p.getInventory().clearContent(); p.getInventory().add(new ItemStack(Items.EMERALD, 7)); boolean systemus = PlayerPoints.systemus(p); String name = child.name; int old = me.id;
            check(Heirs.pass(p), "nobody carried on");
            check(Self.of(p).name().equals(name) && Self.of(p).traits() == child.traits && p.getInventory().countItem(Items.EMERALD) == 7 && Kin.me(p) == child && k.get(old).gone && k.spouse(k.get(old)) == null, "the heir is " + Self.of(p) + " with " + p.getInventory().countItem(Items.EMERALD) + " of 7");
            if (systemus) check(!eternia.creation.Creation.pending(p) && Physiology.race(p).equals("elf"), "the heir was born as " + Physiology.race(p));
            check(!Heirs.pass(q), "a player without children has an heir");

            // Two players.
            q.getInventory().clearContent(); q.getInventory().add(new ItemStack(Items.GOLD_INGOT)); q.getInventory().add(new ItemStack(Items.DIAMOND)); p.teleportTo(l, q.getX() + 1, q.getY(), q.getZ(), java.util.Set.of(), 0, 0, true);
            if (k.spouse(child) instanceof Person x) { x.spouse = 0; child.spouse = 0; }
            String no = Family.propose(q, p); check(no == null, "no proposal: " + no); check(Family.answer(p, true) == null && k.spouse(Kin.me(p)) == Kin.me(q) && q.getInventory().countItem(Items.DIAMOND) == 0, "no wedding of two players");
            check(Family.child(p) == null && Family.answer(q, true) == null && k.coming.size() == 1, "no child of two players"); Family.part(p); check(k.spouse(Kin.me(q)) == null, "still married");
            return "families OK: " + Tree.leaves(p).size() + " on the tree, " + Stage.values().length + " ages, " + Work.Trip.values().length + " journeys, " + shown + " on the page";
        } catch (Throwable t) { eternia.dev.Smoke.LOG.error("families", t); return "families FAILED: " + t.getMessage(); }
        finally {
            if (shop != null) shop.discard();
            for (var c : l.getEntitiesOfClass(Citizen.class, new net.minecraft.world.phys.AABB(floor).inflate(40), c -> !c.kin().isEmpty())) c.discard();
            k.all.clear(); k.coming.clear(); k.left.remove("stall0"); k.setDirty();
            if (p != null) Mock.leave(p); if (q != null) Mock.leave(q);
            for (var x : changed) l.setBlock(x, Blocks.AIR.defaultBlockState(), 2);
        }
    }
}
