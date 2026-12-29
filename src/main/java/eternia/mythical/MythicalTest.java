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

/** Launch test, high above spawn: the art, rite, fight and defeat of every mythical beast. */
public final class MythicalTest {
    private MythicalTest() {}
    private static void check(boolean ok, String what) { if (!ok) throw new IllegalStateException(what); }
    private static boolean exists(String path) { return MythicalTest.class.getClassLoader().getResource("assets/eternia/" + path) != null; }

    public static String test(ServerLevel w) {
        BlockPos at = w.getRespawnData().pos().atY(230);
        for (int x = -34; x <= 34; x++) for (int z = -34; z <= 34; z++) w.setBlock(at.offset(x, -1, z), Blocks.SMOOTH_STONE.defaultBlockState(), Block.UPDATE_CLIENTS);
        try { String gold = run(w, at); clear(w, at); return gold + "; " + ohmen(w, at); }
        catch (Exception e) { return "mythical beasts FAILED: " + e; }
        finally {
            clear(w, at);
            for (int x = -34; x <= 34; x++) for (int z = -34; z <= 34; z++) w.setBlock(at.offset(x, -1, z), Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS);
        }
    }
    /** Empties the platform and forgets every beast. */
    private static void clear(ServerLevel w, BlockPos at) {
        Rite.ACTIVE.clear();
        for (var e : w.getEntities((net.minecraft.world.entity.Entity) null, new AABB(at).inflate(90, 60, 90), x -> !(x instanceof net.minecraft.world.entity.player.Player))) e.discard();
        for (int x = -34; x <= 34; x++) for (int z = -34; z <= 34; z++) for (int y = 0; y < 6; y++) w.setBlock(at.offset(x, y, z), Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS);
        for (Rite.Calling who : Rite.ALL) Ledger.of(w).wake(who.beast());
    }

    private static String ohmen(ServerLevel w, BlockPos at) {
        var clips = Assets.animations("eternia", "mythical/ohmen");
        for (Ohmen.Move m : Ohmen.Move.values()) check(m.clip == null || clips.containsKey(m.clip), "no clip " + m.clip);
        for (String c : new String[]{"idle", "walk", "rush", "death"}) check(clips.containsKey(c), "no clip " + c);
        for (String t : new String[]{".png", "_glow_0.png", "_glow_1.png", "_glow_2.png", "_glow_3.png"}) check(exists("textures/entity/mythical/ohmen" + t), "no texture ohmen" + t);
        for (var z : new Anatomy.Zone[]{Anatomy.Zone.HEAD, Anatomy.Zone.NECK, Anatomy.Zone.TAIL, Anatomy.Zone.CRYSTAL}) check(Anatomy.centre("eternia", "mythical/ohmen", z) != null, "Ohmen cannot be hit in the " + z);
        for (String i : new String[]{"red_flag", "loose_wire", "main_breaker"}) check(exists("items/" + i + ".json") && exists("textures/item/mythical/" + i + ".png"), "no item art for " + i);
        check(w.getServer().getRecipeManager().getRecipes().stream().anyMatch(r -> r.id().identifier().toString().equals("eternia:mythical/red_flag")), "Red Flag has no recipe");

        // The rite, with a rod at the centre. It is refused by Aurelith's ring and by none at all.
        w.setBlockAndUpdate(at, Blocks.LIGHTNING_ROD.waxed().unaffected().defaultBlockState());
        check(Rite.refusal(Rite.OHMEN, w, at) != null, "Ohmen came without its ring");
        ring(w, at, Blocks.REDSTONE_BLOCK, Blocks.COPPER_BLOCK.waxed().unaffected());
        var no = Rite.refusal(Rite.OHMEN, w, at); check(no == null, "Ohmen's ring was refused: " + (no == null ? "" : no.getString()));
        Rite.begin(Rite.OHMEN, w, at); play(Rite.ACTIVE.getFirst()); Rite.ACTIVE.clear();
        var found = w.getEntitiesOfClass(Ohmen.class, new AABB(at).inflate(8)); check(found.size() == 1, "the rite brought " + found.size() + " Ohmens");
        Ohmen o = found.getFirst(); check(Ledger.of(w).where("ohmen") != null && Ledger.of(w).where("aurelith") == null, "the ledger mixed up its beasts");
        w.setBlockAndUpdate(at, Blocks.AIR.defaultBlockState());
        try { return fight(w, at, o); }
        finally { o.discard(); }   // it may have run into a chunk where clear() cannot see it
    }
    private static String fight(ServerLevel w, BlockPos at, Ohmen o) {
        // A charge makes Current and tramples what stands on its line.
        LivingEntity mark = dummy(w, at.offset(0, 0, 4)); var blow = w.damageSources().mobAttack(mark);
        o.begin(Ohmen.Move.NONE); o.snapTo(at.getX() + .5, at.getY(), at.getZ() - 25.5, 0, 0); o.setTarget(mark); o.setEnergy(0); o.setYBodyRot(0); o.setYHeadRot(0);
        o.begin(Ohmen.Move.PAW);
        for (int i = 0; i < 60 && o.now() != Ohmen.Move.SKID; i++) { o.setTarget(mark); o.setOnGround(true); o.tick(); }
        float gained = o.energy(), hurt = mark.getMaxHealth() - mark.getHealth();
        check(o.getZ() > at.getZ() && gained > 8, "a charge covered " + (o.getZ() - at.getZ() + 25) + " blocks for " + gained + " Current");
        check(hurt > 300, "the charge took only " + hurt);

        // The same charge past a lightning rod: Grounded.
        mark.setHealth(1024); mark.snapTo(at.getX() + .5, at.getY(), at.getZ() + 20.5, 0, 0);
        w.setBlockAndUpdate(at.offset(3, 0, 0), Blocks.LIGHTNING_ROD.waxed().unaffected().defaultBlockState());
        o.snapTo(at.getX() + .5, at.getY(), at.getZ() - 25.5, 0, 0); o.setYBodyRot(0); o.setYHeadRot(0); o.setEnergy(60); o.begin(Ohmen.Move.PAW);
        float before = o.getHealth();
        for (int i = 0; i < 70 && o.now() != Ohmen.Move.GROUNDED; i++) { o.setTarget(mark); o.setOnGround(true); o.tick(); }
        check(o.now() == Ohmen.Move.GROUNDED && o.energy() == 0, "a rod beside the charge did nothing: " + o.now() + " at " + o.position() + " with " + o.energy());
        check(before - o.getHealth() > o.getMaxHealth() * .049, "being grounded was free");
        o.damageCooldownTime = 0; before = o.getHealth(); o.hurtPart(w, Anatomy.Zone.TAIL, blow, 1000);
        double lost = (before - o.getHealth()) / o.getMaxHealth() * o.trueHealth(); check(lost > 2000 && lost < 5400, "a blow while grounded took " + lost);
        w.setBlockAndUpdate(at.offset(3, 0, 0), Blocks.AIR.defaultBlockState());

        // Blackout: untouchable as a bolt, hits hard, and leaves it with nothing.
        o.begin(Ohmen.Move.BLACKOUT); o.setEnergy(100); mark.setHealth(1024); boolean bolt = false;
        for (int i = 0; i < 260 && o.now() != Ohmen.Move.DAZED; i++) {
            o.setTarget(mark); o.tick();
            if (o.now() == Ohmen.Move.BOLT && !bolt) { bolt = true; o.damageCooldownTime = 0; check(!o.hurtPart(w, Anatomy.Zone.HEAD, blow, 500), "it could be hurt as a bolt"); }
        }
        check(bolt && o.now() == Ohmen.Move.DAZED && o.energy() == 0, "Blackout ended as " + o.now() + " with " + o.energy());
        float dark = mark.getMaxHealth() - mark.getHealth(); check(dark > 300, "Blackout took only " + dark);

        o.setHealth(1); o.damageCooldownTime = 0; o.hurtPart(w, Anatomy.Zone.HEAD, blow, 100000); check(o.isDeadOrDying(), "Ohmen would not die");
        for (int i = 0; i < 160 && !o.isRemoved(); i++) o.tickDeath();
        check(o.isRemoved() && Ledger.of(w).rest("ohmen", w.getGameTime()) > Mythical.REST - 100, "a defeated Ohmen does not rest");
        int hearts = w.getEntitiesOfClass(net.minecraft.world.entity.item.ItemEntity.class, new AABB(at).inflate(40), i -> i.getItem().is(Mythical.MAIN_BREAKER.get())).size(); check(hearts == 1, "it dropped " + hearts + " Main Breakers");
        return "Ohmen made " + (int) gained + " Current in one charge, was grounded by a rod, Blackout " + (int) dark;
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
        check(Rite.refusal(Rite.AURELITH, w, at) != null, "the rite began without its ring");
        ring(w, at, Blocks.GOLD_BLOCK, Blocks.AMETHYST_BLOCK);
        var no = Rite.refusal(Rite.AURELITH, w, at);
        check(no == null, "the finished ring was refused: " + (no == null ? "" : no.getString()));
        Rite.begin(Rite.AURELITH, w, at); Rite rite = Rite.ACTIVE.getFirst();
        check(Rite.refusal(Rite.AURELITH, w, at) != null, "two rites at once");
        w.setBlockAndUpdate(at.offset(3, 0, 0), Blocks.AIR.defaultBlockState());
        check(play(rite) < 5 && Ledger.of(w).where("aurelith") == null, "a broken ring did not stop the rite");
        check(w.getEntitiesOfClass(net.minecraft.world.entity.item.ItemEntity.class, new AABB(at).inflate(3), i -> i.getItem().is(Mythical.DOWN_PAYMENT.get())).size() == 1, "a broken rite kept the Down Payment");
        ring(w, at, Blocks.GOLD_BLOCK, Blocks.AMETHYST_BLOCK); Rite.ACTIVE.clear(); Rite.begin(Rite.AURELITH, w, at);
        int took = play(Rite.ACTIVE.getFirst());
        check(took >= Rite.WAKE && w.getBlockState(at).is(Blocks.LODESTONE) && w.getBlockState(at.offset(3, 0, 0)).isAir() && w.getBlockState(at.offset(2, 0, 2)).isAir(), "the rite did not take its price");
        var found = w.getEntitiesOfClass(Aurelith.class, new AABB(at).inflate(8));
        check(found.size() == 1, "the rite woke " + found.size() + " Aureliths");
        Rite.ACTIVE.clear();
        Aurelith a = found.getFirst();
        check(Rite.refusal(Rite.AURELITH, w, at) != null && Ledger.of(w).where("aurelith") != null, "a second Aurelith could be called");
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
        ring(w, at, Blocks.GOLD_BLOCK, Blocks.AMETHYST_BLOCK); check(Rite.refusal(Rite.AURELITH, w, at) != null, "a resting Aurelith could be called");
        int hearts = w.getEntitiesOfClass(net.minecraft.world.entity.item.ItemEntity.class, new AABB(at).inflate(12), i -> i.getItem().is(Mythical.TRUST_FUND.get())).size();
        check(hearts == 1, "it dropped " + hearts + " Trust Funds");
        return "mythical beasts OK: rite " + took + " ticks, Overdraft " + (int) bare + " in the open and " + (int) covered + " behind cover, bankrupt after " + blows + " blows";
    }

    private static void ring(ServerLevel w, BlockPos at, Block side, Block corner) {
        for (int[] o : new int[][]{{0, -3}, {3, 0}, {0, 3}, {-3, 0}}) w.setBlockAndUpdate(at.offset(o[0], 0, o[1]), side.defaultBlockState());
        for (int[] o : new int[][]{{2, -2}, {2, 2}, {-2, 2}, {-2, -2}}) w.setBlockAndUpdate(at.offset(o[0], 0, o[1]), corner.defaultBlockState());
    }
    private static int play(Rite r) { int n = 1; while (!r.step()) if (++n > 1000) throw new IllegalStateException("the rite never ends"); return n; }
    private static LivingEntity dummy(ServerLevel w, BlockPos at) {
        var m = EntityTypes.IRON_GOLEM.create(w, EntitySpawnReason.COMMAND);
        m.getAttribute(Attributes.MAX_HEALTH).setBaseValue(1024); m.setHealth(1024); m.setNoAi(true); m.snapTo(at.getX() + .5, at.getY(), at.getZ() + .5, 0, 0); w.addFreshEntity(m); return m;
    }
}
