package eternia.mythical;

import eternia.combat.Anatomy;
import eternia.model.Assets;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** Launch test: Aurelith's art, its rite, and the whole account from Deposit to Overdraft to Bankrupt, high above spawn. */
public final class MythicalTest {
    private MythicalTest() {}
    private static void check(boolean ok, String what) { if (!ok) throw new IllegalStateException(what); }
    private static boolean exists(String path) { return MythicalTest.class.getClassLoader().getResource("assets/eternia/" + path) != null; }

    public static String test(ServerLevel w) {
        BlockPos at = w.getRespawnData().pos().atY(230);
        for (int x = -34; x <= 34; x++) for (int z = -34; z <= 34; z++) w.setBlock(at.offset(x, -1, z), Blocks.SMOOTH_STONE.defaultBlockState(), Block.UPDATE_CLIENTS);
        try { return run(w, at); }
        catch (Exception e) { return "mythical beasts FAILED: " + e; }
        finally {
            Rite.ACTIVE.clear();
            for (var e : w.getEntities((net.minecraft.world.entity.Entity) null, new AABB(at).inflate(90, 60, 90), x -> !(x instanceof net.minecraft.world.entity.player.Player))) e.discard();
            for (int x = -34; x <= 34; x++) for (int z = -34; z <= 34; z++) for (int y = -1; y < 5; y++) w.setBlock(at.offset(x, y, z), Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS);
            Ledger.of(w).wake("aurelith");
        }
    }

    private static String run(ServerLevel w, BlockPos at) {
        // Art: every clip a move names, every glow, and something to hit in every zone.
        var clips = Assets.animations("eternia", "mythical/aurelith");
        for (Aurelith.Move m : Aurelith.Move.values()) check(m.clip == null || clips.containsKey(m.clip), "no clip " + m.clip);
        for (String c : new String[]{"idle", "walk", "charge", "fly", "hover", "death"}) check(clips.containsKey(c), "no clip " + c);
        for (String b : new String[]{"aurelith", "gold_deposit"}) for (String t : new String[]{".png", "_glow_0.png", "_glow_1.png", "_glow_2.png", "_glow_3.png"}) check(exists("textures/entity/mythical/" + b + t), "no texture " + b + t);
        for (var z : Anatomy.Zone.values()) check(z == Anatomy.Zone.NONE || Anatomy.centre("eternia", "mythical/aurelith", z) != null, "cannot be hit in the " + z);
        for (String i : new String[]{"down_payment", "spare_change", "trust_fund"}) check(exists("items/" + i + ".json") && exists("textures/item/mythical/" + i + ".png"), "no item art for " + i);
        check(w.getServer().getRecipeManager().getRecipes().stream().anyMatch(r -> r.id().identifier().toString().equals("eternia:mythical/down_payment")), "Down Payment has no recipe");

        // The rite: refused without its ring, interrupted by breaking it, then carried through.
        Ledger.of(w).wake("aurelith");
        w.setBlockAndUpdate(at, Blocks.LODESTONE.defaultBlockState());
        check(Rite.refusal(w, at) != null, "the rite began without its ring");
        ring(w, at);
        var no = Rite.refusal(w, at);
        check(no == null, "the finished ring was refused: " + (no == null ? "" : no.getString()));
        Rite.begin(w, at); Rite rite = Rite.ACTIVE.getFirst();
        check(Rite.refusal(w, at) != null, "two rites at once");
        w.setBlockAndUpdate(at.offset(3, 0, 0), Blocks.AIR.defaultBlockState());
        check(play(rite) < 5 && Ledger.of(w).where("aurelith") == null, "a broken ring did not stop the rite");
        check(w.getEntitiesOfClass(net.minecraft.world.entity.item.ItemEntity.class, new AABB(at).inflate(3), i -> i.getItem().is(Mythical.DOWN_PAYMENT.get())).size() == 1, "a broken rite kept the Down Payment");
        ring(w, at); Rite.ACTIVE.clear(); Rite.begin(w, at);
        int took = play(Rite.ACTIVE.getFirst());
        check(took >= Rite.WAKE && w.getBlockState(at).is(Blocks.LODESTONE) && w.getBlockState(at.offset(3, 0, 0)).isAir() && w.getBlockState(at.offset(2, 0, 2)).isAir(), "the rite did not take its price");
        var found = w.getEntitiesOfClass(Aurelith.class, new AABB(at).inflate(8));
        check(found.size() == 1, "the rite woke " + found.size() + " Aureliths");
        Rite.ACTIVE.clear();
        Aurelith a = found.getFirst();
        check(Rite.refusal(w, at) != null && Ledger.of(w).where("aurelith") != null, "a second Aurelith could be called");
        for (int i = 0; i < a.getParts().length; i++) check(a.getParts()[i].getId() == a.getId() + i + 1, "hit box ids are out of step");

        // Arriving: untouchable. Then two bystanders, one behind a wall.
        LivingEntity open = dummy(w, at.offset(0, 0, 18)), hidden = dummy(w, at.offset(18, 0, 0));
        for (int y = 0; y < 5; y++) for (int z = -5; z <= 5; z++) w.setBlock(at.offset(15, y, z), Blocks.OBSIDIAN.defaultBlockState(), Block.UPDATE_CLIENTS);
        var blow = w.damageSources().mobAttack(open);
        check(!a.hurtPart(w, Anatomy.Zone.HEAD, blow, 500) && a.getHealth() == a.getMaxHealth(), "it could be hurt while arriving");
        a.begin(Aurelith.Move.NONE);
        a.hurtPart(w, Anatomy.Zone.HEAD, blow, 1000);
        double lost = (a.getMaxHealth() - a.getHealth()) / a.getMaxHealth() * a.trueHealth();
        check(lost > 1200 && lost < 1800, "a 1,000 damage head shot took " + lost);

        // The account: Deposits pay in when withdrawn.
        Deposit d = Mythical.DEPOSIT.get().create(w, EntitySpawnReason.MOB_SUMMONED); d.snapTo(at.getX() + 6, at.getY(), at.getZ() - 9, 0, 0); w.addFreshEntity(d);
        a.setEnergy(50); a.withdraw(w);
        check(Math.abs(a.energy() - 58) < .01 && d.isRemoved(), "a withdrawal left " + a.energy());
        d = Mythical.DEPOSIT.get().create(w, EntitySpawnReason.MOB_SUMMONED); d.snapTo(at.getX() + 6, at.getY(), at.getZ() - 9, 0, 0); w.addFreshEntity(d);
        for (int i = 0; i < Deposit.BLOWS; i++) { check(!d.isRemoved(), "a Deposit broke too early"); d.hurtServer(w, blow, 1); }
        check(d.isRemoved(), "a Deposit survived " + Deposit.BLOWS + " blows");

        // Overdraft: hurts whoever stands in the open far more than whoever took cover, and empties it.
        a.setEnergy(100); a.begin(Aurelith.Move.OVERDRAFT); a.snapTo(at.getX() + .5, at.getY() + 1, at.getZ() + .5, 0, 0);
        for (int i = 0; i <= Aurelith.FUSE && a.energy() > 0; i++) a.customServerAiStep(w);
        float bare = open.getMaxHealth() - open.getHealth(), covered = hidden.getMaxHealth() - hidden.getHealth();
        check(a.energy() == 0, "Overdraft did not spend the energy");
        check(bare > 400 && covered < bare * .4, "Overdraft took " + bare + " in the open and " + covered + " behind cover");

        // Bankrupt: enough blows to the crystal stop it, cost it a twentieth of its life and triple what it takes.
        a.begin(Aurelith.Move.NONE); a.setEnergy(90);
        float before = a.getHealth(); int blows = 0;
        while (a.now() != Aurelith.Move.BANKRUPT && blows++ < 100) { a.damageCooldownTime = 0; a.hurtPart(w, Anatomy.Zone.CRYSTAL, blow, 60); }
        check(blows >= 12 && blows <= 24 && a.energy() == 0, "bankrupt after " + blows + " blows with " + a.energy() + " energy");
        check(before - a.getHealth() > a.getMaxHealth() * .049, "going bankrupt was free");
        a.damageCooldownTime = 0; before = a.getHealth(); a.hurtPart(w, Anatomy.Zone.HEAD, blow, 1000);
        lost = (before - a.getHealth()) / a.getMaxHealth() * a.trueHealth();
        check(lost > 3600 && lost < 5400, "a head shot while bankrupt took " + lost);

        // Saved and defeated: it rests, and only then can it be called again.
        a.setHealth(1); a.damageCooldownTime = 0; a.hurtPart(w, Anatomy.Zone.HEAD, blow, 100000);
        check(a.isDeadOrDying(), "it would not die");
        for (int i = 0; i < 140 && !a.isRemoved(); i++) a.tickDeath();
        check(a.isRemoved() && Ledger.of(w).where("aurelith") == null && Ledger.of(w).rest("aurelith", w.getGameTime()) > Mythical.REST - 100, "a defeated Aurelith does not rest");
        ring(w, at); check(Rite.refusal(w, at) != null, "a resting Aurelith could be called");
        int hearts = w.getEntitiesOfClass(net.minecraft.world.entity.item.ItemEntity.class, new AABB(at).inflate(12), i -> i.getItem().is(Mythical.TRUST_FUND.get())).size();
        check(hearts == 1, "it dropped " + hearts + " Trust Funds");
        return "mythical beasts OK: rite " + took + " ticks, Overdraft " + (int) bare + " in the open and " + (int) covered + " behind cover, bankrupt after " + blows + " blows";
    }

    private static void ring(ServerLevel w, BlockPos at) {
        for (int[] o : new int[][]{{0, -3}, {3, 0}, {0, 3}, {-3, 0}}) w.setBlockAndUpdate(at.offset(o[0], 0, o[1]), Blocks.GOLD_BLOCK.defaultBlockState());
        for (int[] o : new int[][]{{2, -2}, {2, 2}, {-2, 2}, {-2, -2}}) w.setBlockAndUpdate(at.offset(o[0], 0, o[1]), Blocks.AMETHYST_BLOCK.defaultBlockState());
    }
    private static int play(Rite r) { int n = 1; while (!r.step()) if (++n > 1000) throw new IllegalStateException("the rite never ends"); return n; }
    private static LivingEntity dummy(ServerLevel w, BlockPos at) {
        var m = EntityTypes.IRON_GOLEM.create(w, EntitySpawnReason.COMMAND);
        m.getAttribute(Attributes.MAX_HEALTH).setBaseValue(1024); m.setHealth(1024); m.setNoAi(true); m.snapTo(at.getX() + .5, at.getY(), at.getZ() + .5, 0, 0); w.addFreshEntity(m); return m;
    }
}
