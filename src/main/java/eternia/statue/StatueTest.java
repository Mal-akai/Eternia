package eternia.statue;

import eternia.city.town.Canvas;
import eternia.city.town.Town;
import eternia.dev.Mock;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;

/** Launch test of the statues: places in the plans, who gets one, the sheet, flowers, thieves, and that all of it can be undone. */
public final class StatueTest {
    private StatueTest() {}
    private static void check(boolean ok, String what) { if (!ok) throw new IllegalStateException(what); }
    private static Hero hero(String name, int rank, String did, long day) { return new Hero(null, UUID.nameUUIDFromBytes(name.getBytes()), name, Hero.Pose.SWORD, rank, "**" + name + "** " + did + ".", did, day); }
    private static boolean soft(String b) { return b.matches(".*(short_grass|fern|daisy|poppy|dandelion|tulip|bluet|cornflower).*"); }

    public static String test(ServerLevel l) {
        ServerPlayer p = null, q = null; var kept = new ArrayList<>(Statues.of(l).stands); var all = Statues.of(l); var base = new BlockPos(3600, 180, 3600);
        try {
            int places = 0;
            for (var city : Statues.CITIES.entrySet()) {
                var t = Town.of(city.getKey()); check(t != null || city.getKey().equals("veyr"), "no city " + city.getKey()); if (t == null) continue; var c = t.plan().c;
                for (var s : city.getValue().spots()) {
                    String at = t.name + " " + s.x() + ", " + s.z(); int g = c.ground(s.x(), s.z()); places++;
                    check(!c.street(s.x(), s.z()) && t.plan().room(s.x(), s.z()) == null && !t.plan().wet(s.x(), s.z()), at + " is no place for a statue"); check(!c.free(s.x(), g, s.z()) || c.get(s.x(), g, s.z()).isEmpty(), at + " has no ground");
                    for (int y = 1; y <= 4; y++) check(c.free(s.x(), g + y, s.z()) || y == 1 && soft(c.get(s.x(), g + y, s.z())), at + " is taken by " + c.get(s.x(), g + y, s.z()));
                    check(c.street(s.x() + Canvas.DX[s.face()], s.z() + Canvas.DZ[s.face()]) || c.street(s.x() + 2 * Canvas.DX[s.face()], s.z() + 2 * Canvas.DZ[s.face()]), at + " does not look at a street");
                }
            }
            check(Statues.rank("slain", "**A** defeated **a dragon, X**.") >= Statues.GREAT && Statues.rank("study:fusion", "") >= Statues.GREAT && Statues.rank("bomb", "") == 0 && Statues.rank("raid", "") < Statues.GREAT && Statues.pose("study:fusion") == Hero.Pose.BOOK, "the wrong deeds count");

            all.stands.clear(); Statues.TEST = base;
            for (int x = -3; x < 13; x++) for (int z = -3; z <= 3; z++) { l.getChunk(base.getX() + x >> 4, base.getZ() + z >> 4); l.setBlock(base.offset(x, -1, z), Blocks.STONE.defaultBlockState(), 2); }
            var old = Blocks.POLISHED_ANDESITE.defaultBlockState(); l.setBlock(base, old, 2);
            var a = Statues.carve(l, null, hero("Anna", 4, "defeated a dragon", 1), null); check(a != null && a.city.equals("veyr") && a.spot == 0, "no city carves");
            Statues.sync(l, a); var s = l.getBlockState(base); check(s.is(Statues.BLOCK.get()) && s.getValue(StatueBlock.VEILED) && s.getValue(StatueBlock.MATERIAL) == Hero.Material.MARBLE && l.getBlockState(base.above(2)).is(Statues.BLOCK.get()), "no veiled statue, but " + s);
            Statues.unveil(l, a); Statues.sync(l, a); var e = StatueBlock.entity(l, base.above(2)); check(e != null && e.city() && e.hero().name.equals("Anna") && !l.getBlockState(base).getValue(StatueBlock.VEILED), "not unveiled");
            check(Statues.carve(l, null, hero("Anna", 4, "calmed a volcano", 2), null) == a && a.hero.more.size() == 1 && a.hero.text.contains("dragon") && !a.veiled, "a second deed of the same size changes more than the plate");
            Statues.carve(l, null, hero("Anna", 5, "defeated a beast", 2), null); check(a.veiled && a.hero.text.contains("beast") && a.hero.more.size() == 2 && a.hero.story().length() < 420, "a greater deed does not change the statue"); int n = all.stands.size(); check(n == 1, n + " statues of one hero in one city");
            for (String name : new String[] {"Ben", "Cleo", "Dov"}) check(Statues.carve(l, null, hero(name, 4, "defeated a dragon", 3), null) != null, "no place for " + name);
            var full = Statues.carve(l, null, hero("Edda", 3, "understood it", 4), null); check(full == null, "a smaller deed took a place");
            full = Statues.carve(l, null, hero("Finn", 4, "defeated a dragon", 5), null); check(full != null && full.spot == 1 && full.hero.name.equals("Finn") && all.stands.size() == 4, "the oldest of the smallest does not make room");
            check(all.whole(), "statues are lost in a save"); for (var x : all.stands) Statues.sync(l, x);

            // Flowers, and thieves.
            p = Mock.join(l, "visitor", base.getX() + .5, base.getY(), base.getZ() + 2.5); p.getInventory().clearContent(); var poppies = new ItemStack(Items.POPPY, 2);
            e = StatueBlock.entity(l, base); Statues.flower(p, e, poppies); check(poppies.getCount() == 1 && p.hasEffect(MobEffects.LUCK) && a.hero.flowers.size() == 1 && StatueBlock.entity(l, base).hero().flowers.size() == 1, "the flower is lost"); Statues.flower(p, e, poppies); check(poppies.getCount() == 1, "two flowers on one day");
            p.setGameMode(net.minecraft.world.level.GameType.SURVIVAL); var far = base.offset(-3, 0, 2); q = Mock.join(l, "hero", far.getX() + .5, far.getY(), far.getZ() + 1.5); q.setGameMode(net.minecraft.world.level.GameType.SURVIVAL); q.getInventory().clearContent();
            var h = new Hero(q, q.getUUID(), "hero", Hero.Pose.BOOK, 3, "**hero** read a book.", "read a book", 1); q.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, Statues.item(h));
            q.gameMode.useItemOn(q, l, q.getMainHandItem(), net.minecraft.world.InteractionHand.MAIN_HAND, new net.minecraft.world.phys.BlockHitResult(net.minecraft.world.phys.Vec3.atBottomCenterOf(far), net.minecraft.core.Direction.UP, far.below(), false));
            e = StatueBlock.entity(l, far); check(e != null && e.hero() != null && e.hero().pose == Hero.Pose.BOOK && l.getBlockState(far.above(2)).is(Statues.BLOCK.get()) && e.keeper(q.getUUID()) && !e.city(), "a statue can't be placed: " + l.getBlockState(far));
            p.gameMode.destroyBlock(far.above()); check(l.getBlockState(far).is(Statues.BLOCK.get()), "a stranger took the statue");
            q.gameMode.destroyBlock(far.above()); check(!l.getBlockState(far).is(Statues.BLOCK.get()) && !l.getBlockState(far.above(2)).is(Statues.BLOCK.get()), "a part of the statue is left");
            var drops = l.getEntitiesOfClass(net.minecraft.world.entity.item.ItemEntity.class, new net.minecraft.world.phys.AABB(far).inflate(4), x -> x.getItem().is(Statues.ITEM.get())); check(drops.size() == 1 && drops.getFirst().getItem().getHoverName().getString().equals("Statue of hero"), drops.size() + " statues dropped"); drops.forEach(net.minecraft.world.entity.Entity::discard);

            // All of it can be undone.
            for (var x : List.copyOf(all.stands)) { x.gone = true; Statues.sync(l, x); } check(all.stands.isEmpty() && l.getBlockState(base) == old && l.getBlockState(base.above()).isAir(), "what stood there does not come back: " + l.getBlockState(base));
            return "statues OK: " + places + " places in 5 plans, carved, unveiled, kept and undone";
        } catch (Throwable t) { com.mojang.logging.LogUtils.getLogger().error("statues", t); return "statues FAILED: " + t; }
        finally {
            Statues.TEST = null; all.stands.clear(); all.stands.addAll(kept); if (p != null) Mock.leave(p); if (q != null) Mock.leave(q);
            for (int x = -3; x < 13; x++) for (int z = -3; z <= 3; z++) for (int y = -1; y < 4; y++) l.setBlock(base.offset(x, y, z), Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
        }
    }
}
