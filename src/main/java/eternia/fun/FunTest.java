package eternia.fun;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.RandomizableContainerBlockEntity;
import net.minecraft.world.level.levelgen.Heightmap;

/** Launch test for the instant fun: prizes, odds, Goldie, presents, a shroom patch, streaks and what the coach remembers. */
public final class FunTest {
    private FunTest() {}
    private static void check(List<String> bad, String what, boolean ok) { if (!ok) bad.add(what); }

    public static String test(ServerLevel l) {
        var bad = new ArrayList<String>();
        var p = new net.neoforged.neoforge.common.util.FakePlayer(l, new com.mojang.authlib.GameProfile(UUID.fromString("e7e12a1a-0000-4000-8000-00000000f017"), "FunTester"));
        var s = l.getRespawnData().pos();
        int y = l.getHeight(Heightmap.Types.MOTION_BLOCKING, s.getX(), s.getZ());
        p.setPos(s.getX() + .5, y + 40, s.getZ() + .5);
        for (String t : new String[]{"goldie_hit", "goldie_jackpot", "present", "first_present", "boing", "petals", "cairn"}) check(bad, "nothing in fun/" + t, !Fun.loot(l, p, t).isEmpty());
        check(bad, "the first present has no Gobbler", Fun.loot(l, p, "first_present").stream().anyMatch(i -> i.is(Fun.GOBBLER_ITEM.get())));

        // The Gobbler: every tier pays what it lists, the odds add up, and the promises hold.
        int sum = 0; for (int o : Gobbler.ODDS) sum += o;
        check(bad, "odds add up to " + sum, sum == 1000);
        int[] seen = new int[5];
        for (int r = 0; r < 1000; r++) seen[Gobbler.roll(r)]++;
        check(bad, "rolls " + java.util.Arrays.toString(seen), java.util.Arrays.equals(seen, Gobbler.ODDS));
        check(bad, "promises", Gobbler.tier(0, 0, true) == 2 && Gobbler.tier(0, Gobbler.PITY - 1, false) == 3 && Gobbler.tier(0, Gobbler.PITY - 2, false) == 0 && Gobbler.tier(999, 0, true) == 4);
        var found = new java.util.HashSet<String>();
        for (int t = 0; t < 5; t++) for (int i = 0; i < 300; i++) {
            var prize = Gobbler.prize(p, t);
            check(bad, "an empty prize in " + Gobbler.TIERS[t], !prize.isEmpty());
            String id = net.minecraft.core.registries.BuiltInRegistries.ITEM.getKey(prize.getItem()).getPath();
            if (id.startsWith("minikin_") && Fun.MINIKINS.get(id.substring(8)) == t) found.add(id);
        }
        check(bad, "Minikins found " + found.size(), found.size() == Fun.MINIKINS.size());
        int worst = 0, dry = 0;
        for (int i = 0; i < 200; i++) { Gobbler.spin(p); Gobbler.deliver(p); dry = Fun.data(p).getIntOr("dry", 99); worst = Math.max(worst, dry); p.getInventory().clearContent(); }
        check(bad, worst + " pulls without an Epic", worst < Gobbler.PITY);
        Fun.data(p).remove("minikins");
        for (String k : Fun.MINIKINS.keySet()) { Gobbler.collect(p, k); Gobbler.collect(p, k); }
        check(bad, "a full set paid " + p.getInventory().countItem(eternia.rewards.Rewards.satchel(eternia.rewards.Rewards.Tier.MYTHIC).getItem()) + " Mythic Satchels",
            p.getInventory().countItem(eternia.rewards.Rewards.satchel(eternia.rewards.Rewards.Tier.MYTHIC).getItem()) == 1);
        check(bad, "woodland set paid more than once", p.getInventory().countItem(eternia.rewards.Rewards.satchel(eternia.rewards.Rewards.Tier.EPIC).getItem()) == 1);
        p.getInventory().clearContent();

        // Goldie: eight hits, each with treasure, none counted twice, and nobody but a player can hurt her.
        var at = p.position();
        l.waitForEntities(net.minecraft.world.level.ChunkPos.containing(BlockPos.containing(at)), 2); // creatures of a used world load in the background and can't be found until then
        var g = Fun.GOLDIE.get().create(l, EntitySpawnReason.COMMAND);
        g.setPos(at); l.addFreshEntity(g);
        check(bad, "Goldie burns", !g.hurtServer(l, l.damageSources().lava(), 100));
        for (int i = 0; i < Goldie.HITS && !g.isRemoved(); i++) {
            check(bad, "hit " + (i + 1), g.hurtServer(l, l.damageSources().playerAttack(p), 1000));
            if (!g.isRemoved()) { check(bad, "one swing counted twice", !g.hurtServer(l, l.damageSources().playerAttack(p), 1)); for (int k = 0; k < Goldie.BETWEEN; k++) g.tick(); }
        }
        check(bad, "Goldie survived", g.isRemoved());
        var b = Fun.PRESENT.get().create(l, EntitySpawnReason.COMMAND);
        b.setPos(at); l.addFreshEntity(b);
        b.open(l, p); b.open(l, p);
        check(bad, "the present stayed", b.isRemoved());
        var drops = l.getEntitiesOfClass(ItemEntity.class, p.getBoundingBox().inflate(24));
        int tokens = drops.stream().map(ItemEntity::getItem).filter(i -> i.is(Fun.TOKEN.get())).mapToInt(ItemStack::getCount).sum();
        check(bad, "Goldie and a present dropped " + tokens + " tokens", tokens >= 3 && tokens <= 5);
        drops.forEach(ItemEntity::discard);

        // A patch on a flat stage in the sky: the chest on top has loot and every cap is there.
        var c = new BlockPos((s.getX() >> 4 << 4) + 8, y + 60, (s.getZ() >> 4 << 4) + 8);
        check(bad, "a patch grows on nothing", !BoingPatch.good(l, c));
        check(bad, "no patch", BoingPatch.build(l, c, 7));
        check(bad, "no chest with loot on the top cap", l.getBlockEntity(c.offset(4, 13, -2)) instanceof RandomizableContainerBlockEntity chest && chest.getLootTable() != null);
        check(bad, "caps", l.getBlockState(c.offset(-5, 4, -1)).getBlock() instanceof BoingShroom && l.getBlockState(c.offset(4, 12, -2)).getBlock() instanceof BoingShroom);
        int gy = l.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, c.getX() - 2, c.getZ() + 6) - 1;
        check(bad, "no Gobbler at the foot", l.getBlockState(new BlockPos(c.getX() - 2, gy, c.getZ() + 6)).is(Fun.GOBBLER.get()));
        for (var q : BlockPos.betweenClosed(c.offset(-8, 0, -8), c.offset(7, 16, 7))) if (!l.getBlockState(q).isAir()) { if (l.getBlockEntity(q) instanceof RandomizableContainerBlockEntity chest) chest.setLootTable(null); l.setBlock(q, Blocks.AIR.defaultBlockState(), 2); }
        // So did the stems of the high caps: left standing, they get in the way of tests that need open air near spawn.
        for (var stem : BlockPos.betweenClosed(new BlockPos(c.getX() - 7, y - 1, c.getZ() - 7), new BlockPos(c.getX() + 6, c.getY(), c.getZ() + 7))) if (l.getBlockState(stem).is(Fun.STEM.get())) l.setBlock(stem, Blocks.AIR.defaultBlockState(), 2);
        // The Gobbler and the two low caps found real ground, far below this stage.
        for (var low : BlockPos.betweenClosed(new BlockPos(c.getX() - 7, l.getMinY(), c.getZ() + 3), new BlockPos(c.getX() + 6, c.getY(), c.getZ() + 7))) if (l.getBlockState(low).getBlock() instanceof BoingShroom) l.setBlock(low, Blocks.AIR.defaultBlockState(), 2);
        for (int q = y - 1; q <= gy; q++) { var w = new BlockPos(c.getX() - 2, q, c.getZ() + 6); if (l.getBlockState(w).is(Fun.GOBBLER.get())) l.setBlock(w, Blocks.AIR.defaultBlockState(), 2); }

        // A consumed cache must not be regenerated, even if the generation function is called again.
        for (var kind : SurprisePatch.Kind.values()) {
            var spot=c.offset(0,20,0);
            for(var q:BlockPos.betweenClosed(spot.offset(-2,-1,-2),spot.offset(2,-1,2))) l.setBlock(q,Blocks.GRASS_BLOCK.defaultBlockState(),2);
            check(bad,"new surprise "+kind,SurprisePatch.build(l,spot,kind,19));
            if(l.getBlockEntity(spot) instanceof RandomizableContainerBlockEntity chest) {
                check(bad,"surprise loot "+kind,chest.getLootTable()!=null);
                chest.setLootTable(null);
                check(bad,"surprise regenerated "+kind,!SurprisePatch.build(l,spot,kind,19)&&chest.getLootTable()==null);
            } else check(bad,"missing surprise chest "+kind,false);
            for(var q:BlockPos.betweenClosed(spot.offset(-2,-1,-2),spot.offset(2,1,2))) l.setBlock(q,Blocks.AIR.defaultBlockState(),2);
        }

        // Streaks: a token for the first win and for the fifth in a row, but not for the next five.
        int n = 0;
        for (int i = 0; i < 5; i++) n = Streak.beaten(p, 100_000 + i * 20);
        check(bad, n + " in a row", n == 5 && p.getInventory().countItem(Fun.TOKEN.get()) == 2);
        check(bad, "a streak outlived its time", Streak.beaten(p, 101_000) == 1);
        for (int i = 1; i < 5; i++) Streak.beaten(p, 101_000 + i * 20);
        check(bad, "streaks pay too often", p.getInventory().countItem(Fun.TOKEN.get()) == 2);

        // The coach: what a player has done stays done, also after death.
        p.getInventory().clearContent();
        p.getInventory().add(new ItemStack(Fun.GOBBLER_ITEM.get()));
        var tip = Coach.pick(p);
        check(bad, "the coach said " + (tip == null ? "nothing" : tip.id()), tip != null && tip.id().equals("gobbler"));
        Coach.did(p, "gobbler");
        Coach.did(p, "messages");   // this player has heard enough by now to be told where the old ones are
        var reborn = new net.neoforged.neoforge.common.util.FakePlayer(l, p.getGameProfile());
        reborn.restoreFrom(p, false);
        check(bad, "death made the coach forget", Coach.done(reborn, "gobbler") && Coach.pick(p) == null && Coach.pick(reborn) == null);
        // A sword meets a blow in time and is held up against arrows; a shield is held up against both.
        var q = eternia.dev.Mock.join(l, "pupil", p.getX(), p.getY(), p.getZ());
        try {
            q.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, new ItemStack(net.minecraft.world.item.Items.IRON_SWORD));
            var zombie = foe(l, q, net.minecraft.world.entity.EntityTypes.ZOMBIE);
            check(bad, "a zombie against a sword: " + said(q), said(q).equals("block"));
            Coach.did(q, "block");
            check(bad, "a zombie, blocking known: " + said(q), said(q).equals("parry"));
            q.setItemInHand(net.minecraft.world.InteractionHand.OFF_HAND, new ItemStack(net.minecraft.world.item.Items.SHIELD));
            check(bad, "a zombie against a shield: " + said(q), said(q).equals("guard"));
            q.setItemInHand(net.minecraft.world.InteractionHand.OFF_HAND, ItemStack.EMPTY);
            zombie.discard();
            var skeleton = foe(l, q, net.minecraft.world.entity.EntityTypes.SKELETON);
            check(bad, "a skeleton against a sword: " + said(q), said(q).equals("guard"));
            skeleton.discard();
        } finally { eternia.dev.Mock.leave(q); }
        return bad.isEmpty() ?  "instant fun OK: "+Fun.MINIKINS.size()+" Minikins, two one-time surprise caches, longest wait for an Epic " + (worst + 1) + " pulls, " + tokens + " tokens from one pig and one present" : "instant fun FAILED: " + bad;
    }

    private static String said(net.minecraft.server.level.ServerPlayer p) { var t = Coach.pick(p); return t == null ? "nothing" : t.id(); }
    private static net.minecraft.world.entity.Mob foe(ServerLevel l, net.minecraft.server.level.ServerPlayer p, net.minecraft.world.entity.EntityType<? extends net.minecraft.world.entity.Mob> type) {
        var m = type.create(l, net.minecraft.world.entity.EntitySpawnReason.COMMAND);
        m.setPos(p.position().add(0, 0, 2)); m.setNoAi(true); l.addFreshEntity(m); m.setTarget(p);
        return m;
    }
}
