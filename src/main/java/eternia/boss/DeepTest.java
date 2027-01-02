package eternia.boss;

import eternia.dev.Mock;
import eternia.model.Assets;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** Launch test, high above spawn: the bosses of the deep, the one thing each does that no other does, and what their items do. */
public final class DeepTest {
    private DeepTest() {}
    private static final int R = 24; private static final String[] ALL = {"motherlode", "peekaboo", "hothead", "loan_shark", "deja_vu", "second_opinion", "soul_mate", "florence", "escargone", "hangover", "smelvin", "hot_potato", "deadline", "checkmate", "web_developer", "head_count", "simon", "lost_train", "piggy_bank", "white_dwarf", "minor_inconvenience", "knock_knock", "magnetic_personality", "wax_poetic", "loophole"};
    private static void check(boolean ok, String what) { if (!ok) throw new IllegalStateException(what); }
    public static String test(ServerLevel w) {
        BlockPos at = w.getRespawnData().pos().atY(230); w.waitForEntities(net.minecraft.world.level.ChunkPos.containing(at), 1); var out = new StringBuilder();
        ServerPlayer p = null; floor(w, at, Blocks.SMOOTH_STONE); clear(w, at);
        try {
            p = Mock.join(w, "deep", at.getX() + .5, at.getY(), at.getZ() + 5.5); eternia.artisans.PlayerPoints.journal(p).putString("word", "CREATE"); p.getAttribute(Attributes.MAX_HEALTH).setBaseValue(1000); for (var luck : List.of(eternia.power.Stats.CRIT_CHANCE, eternia.power.Stats.DODGE)) p.getAttribute(luck).setBaseValue(0);
            for (String id : ALL) { clear(w, at); home(p, at, 5); fight(w, at, p, id, out); clear(w, at); home(p, at, 5); brink(w, at, p, id); }   // CREATE: Words are random, and some halve fire
            clear(w, at); home(p, at, 5); mole(w, at, p); clear(w, at); home(p, at, 5); statue(w, at, p); clear(w, at); home(p, at, 5); toad(w, at, p); clear(w, at); home(p, at, 5); shark(w, at, p); clear(w, at); home(p, at, 5); cat(w, at, p);
            for (Case c : List.<Case>of(DeepTest::ettin, DeepTest::bride, DeepTest::nurse, DeepTest::snail, DeepTest::bat, DeepTest::smith, DeepTest::potato, DeepTest::clock, DeepTest::queen, DeepTest::more, DeepTest::spider, DeepTest::hydra, DeepTest::eye, DeepTest::most, DeepTest::last, DeepTest::train, DeepTest::pig, DeepTest::dwarf, DeepTest::latest, DeepTest::kobold, DeepTest::door, DeepTest::magnet, DeepTest::candle, DeepTest::lawyer, DeepTest::odd, DeepTest::wardrobe)) { clear(w, at); home(p, at, 5); c.run(w, at, p); }
            clear(w, at); home(p, at, 5); items(w, at, p);
            return "deep bosses OK (" + out + ")";
        } catch (Exception e) { return "deep bosses FAILED: " + e + " at " + List.of(e.getStackTrace()).subList(0, Math.min(4, e.getStackTrace().length)) + " after " + out; }
        finally { if (p != null) Mock.leave(p); clear(w, at); floor(w, at, Blocks.AIR); }
    }
    private static void floor(ServerLevel w, BlockPos at, Block b) { for (int x = -R; x <= R; x++) for (int z = -R; z <= R; z++) for (int y = -2; y < 0; y++) w.setBlock(at.offset(x, y, z), b.defaultBlockState(), Block.UPDATE_CLIENTS); }
    private static void clear(ServerLevel w, BlockPos at) { for (var e : w.getEntities((net.minecraft.world.entity.Entity) null, new AABB(at).inflate(60, 30, 60), x -> !(x instanceof net.minecraft.world.entity.player.Player))) e.discard(); }
    private static void home(ServerPlayer p, BlockPos at, double z) { stand(p, new Vec3(at.getX() + .5, at.getY(), at.getZ() + .5 + z), 180); p.removeAllEffects(); p.clearFire(); p.setHealth(p.getMaxHealth()); }
    private static void stand(ServerPlayer p, Vec3 at, float yaw) { p.snapTo(at.x, at.y, at.z, yaw, 0); p.setYHeadRot(yaw); p.setDeltaMovement(Vec3.ZERO); p.damageCooldownTime = 0; }
    @SuppressWarnings("unchecked") private static <T extends Boss> T boss(ServerLevel w, BlockPos at, String id) {
        T b = (T) Bosses.arrive(w, Vec3.atBottomCenterOf(at), BossSpec.ALL.get(id)); check(b != null, id + " did not come"); for (int i = 0; i < 60; i++) tick(b); check(b.getTarget() == null && b.now() == Boss.NONE, id + " picked a fight: " + b.now()); b.snapTo(at.getX() + .5, at.getY(), at.getZ() + .5, 0, 0); return b;
    }
    private static void tick(Boss b) { b.tickCount++; b.tick(); }
    private static void blow(ServerLevel w, Boss b, ServerPlayer p, float amount) { b.damageCooldownTime = 0; b.hurtServer(w, w.damageSources().playerAttack(p), amount); }
    private static Item item(String id) { Item i = BuiltInRegistries.ITEM.getValue(Identifier.fromNamespaceAndPath("eternia", id)); check(i != Items.AIR, "no item " + id); return i; }
    private static int lying(ServerLevel w, BlockPos at, Item i) { return w.getEntitiesOfClass(ItemEntity.class, new AABB(at).inflate(30), e -> e.getItem().is(i)).stream().mapToInt(e -> e.getItem().getCount()).sum(); }

    /** A minute and a half against someone who stands there, pokes it, and turns round now and then: every move comes up, and it hurts, but not too much. */
    private static void fight(ServerLevel w, BlockPos at, ServerPlayer p, String id, StringBuilder out) {
        Boss b = boss(w, at, id); var clips = Assets.animations("eternia", "boss/" + id); for (Boss.Move m : b.moves()) check(clips.containsKey(m.id()), id + " has no clip " + m.id());
        Map<String, Integer> used = new TreeMap<>(); Boss.Move was = Boss.NONE; double lost = 0, most = 0;
        for (int i = 0; i < 1800; i++) {
            if (i % 40 == 0) { b.setHealth(b.getMaxHealth()); blow(w, b, p, 4); }
            if (i % 200 == 0) stand(p, Vec3.atBottomCenterOf(at).add((i / 200 % 3 - 1) * 9, 0, i / 200 % 2 == 0 ? 4 : 11), i / 200 % 2 == 0 ? 180 : 0);
            if (p.damageCooldownTime > 0) p.damageCooldownTime--; p.setHealth(1000); float before = p.getHealth(); tick(b); double took = before - p.getHealth(); lost += took; most = Math.max(most, took);
            if (b.now() != was) { was = b.now(); if (was != Boss.NONE) used.merge(was.id(), 1, Integer::sum); }
            check(b.isAlive() && b.distanceToSqr(Vec3.atBottomCenterOf(at)) < 60 * 60, id + " got lost at " + b.position());
        }
        out.append(id).append(' ').append(used).append(" took ").append(Math.round(lost)).append(", at most ").append(Math.round(most)).append("; ");
        check(lost > 15, id + " hardly hurt anyone: " + lost + " " + used); check(most < 30, id + " hit for " + most);
        p.setHealth(1000); home(p, at, 5); b.hurtServer(w, w.damageSources().genericKill(), Float.MAX_VALUE); for (int i = 0; i < 80 && !b.isRemoved(); i++) tick(b); check(b.isRemoved(), id + " did not go");
    }
    /** Over the edge, with nothing below: it comes back instead of falling out of the fight, or out of the End. */
    private static void brink(ServerLevel w, BlockPos at, ServerPlayer p, String id) {
        Boss b = boss(w, at, id); blow(w, b, p, 4); for (int i = 0; i < 5; i++) tick(b); b.begin(Boss.NONE); b.snapTo(at.getX() + .5 + R + 6, at.getY(), at.getZ() + .5, 90, 0); b.setOnGround(false); double low = 0; int i = 0;
        for (; i < 200 && (i < 20 || !b.onGround()); i++) { tick(b); low = Math.min(low, b.getY() - at.getY()); } check(b.isAlive() && b.onGround() && b.getY() > at.getY() - 1, id + " fell off the edge: " + b.position().subtract(Vec3.atBottomCenterOf(at)) + " after " + i); check(low > -40, id + " fell " + low);
    }
    private static void mole(ServerLevel w, BlockPos at, ServerPlayer p) {
        Motherlode b = boss(w, at, "motherlode"); p.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.IRON_PICKAXE));
        for (int i = 0; i < 400 && b.state() != 0; i++) { tick(b); b.setHealth(b.getMaxHealth()); if (i % 12 == 0 && b.now() != Motherlode.UNDER) blow(w, b, p, 4); }
        check(b.state() == 0, "the coat is still on: " + b.state()); check(lying(w, at, Items.COAL) >= 8 && lying(w, at, Items.DIAMOND) >= 2 && lying(w, at, Items.REDSTONE) >= 12, "its coat left no ore");
        p.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY); kill(w, at, b, p, "nose_that_knows", "living_ore", "mole_velvet");
    }
    private static void kill(ServerLevel w, BlockPos at, Boss b, ServerPlayer p, String... leaves) {
        b.hurtServer(w, w.damageSources().genericKill(), Float.MAX_VALUE); for (int i = 0; i < 80 && !b.isRemoved(); i++) tick(b);
        check(lying(w, at, item(leaves[0])) == 1, b.spec().id + " left " + lying(w, at, item(leaves[0])) + " of its special item"); for (String s : leaves) check(lying(w, at, item(s)) > 0, b.spec().id + " left no " + s);
    }
    private static void statue(ServerLevel w, BlockPos at, ServerPlayer p) {
        Peekaboo b = boss(w, at, "peekaboo"); home(p, at, 10); blow(w, b, p, 10); double stone = b.getMaxHealth() - b.getHealth(); Vec3 was = b.position();
        for (int i = 0; i < 60; i++) tick(b); check(b.sees(p), "it is not seen from ahead"); check(b.position().distanceTo(was) < .3, "it moved while somebody looked");
        stand(p, p.position(), 0); check(!b.sees(p), "it is seen from behind"); int n = 0; while (b.now() != Peekaboo.BOO && n++ < 200) tick(b); check(b.now() == Peekaboo.BOO, "it did not creep up: " + b.position().distanceTo(was));
        for (int i = 0; i < 6; i++) tick(b); stand(p, p.position(), (float) Math.toDegrees(Math.atan2(b.getZ() - p.getZ(), b.getX() - p.getX())) - 90); p.setXRot(-15); tick(b); tick(b); check(b.stunned(), "turning round did not catch it: " + b.now());
        float h = b.getHealth(); blow(w, b, p, 10); check(h - b.getHealth() > 15 && stone < 3, "a blow of 10 took " + stone + " from stone and " + (h - b.getHealth()) + " from it caught");
        b.setHealth(b.getMaxHealth() * .4f); tick(b); check(b.props(w).size() == 2, "it hides among " + b.props(w).size()); kill(w, at, b, p, "peekaboo_hands", "watchful_stone", "borrowed_grin"); check(w.getEntitiesOfClass(Prop.class, new AABB(at).inflate(40)).isEmpty(), "hollow ones stayed");
    }
    private static void toad(ServerLevel w, BlockPos at, ServerPlayer p) {
        Hothead b = boss(w, at, "hothead"); blow(w, b, p, 10); float cold = b.getMaxHealth() - b.getHealth(); float hot = 0; int hits = 1;
        while (b.now() != Hothead.BLOW && hits < 20) { for (int i = 0; i < 11; i++) tick(b); if (b.now() == Hothead.BLOW) break; float h = b.getHealth(); blow(w, b, p, 10); hot = h - b.getHealth(); hits++; }
        check(hits >= 8 && hits <= 12, "it blew after " + hits); check(hot > cold * 2, "cold " + cold + ", hot " + hot);
        home(p, at, 5); stand(p, b.position().add(4, 0, 0), 90); p.setHealth(1000); for (int i = 0; i < 40; i++) tick(b); check(p.getHealth() < 992, "its blast took " + (1000 - p.getHealth())); check(b.heat() < 1, "it is still at " + b.heat());
        kill(w, at, b, p, "bottled_temper", "cooled_temper", "toad_bellows", "hothead_chili");
    }
    private static void shark(ServerLevel w, BlockPos at, ServerPlayer p) {
        LoanShark b = boss(w, at, "loan_shark"); blow(w, b, p, 10); int n = 0; while (b.owed(p) <= 0 && n++ < 1200) { if (p.damageCooldownTime > 0) p.damageCooldownTime--; tick(b); if (b.under()) { float h = b.getHealth(); blow(w, b, p, 10); check(h == b.getHealth(), "it was hurt under the ground"); } }
        float owed = b.owed(p); check(owed > 2, "no loan after " + n); p.setHealth(900); while (b.under()) tick(b); blow(w, b, p, 4); check(p.getHealth() > 901 && b.owed(p) < owed, "no health came back: " + p.getHealth());
        b.begin(LoanShark.LUNGE); b.answered(p, "parry"); tick(b); tick(b); check(b.stunned(), "a parry did not beach it"); kill(w, at, b, p, "shady_contract", "gold_tooth", "repossessed_hide");
    }
    private static void cat(ServerLevel w, BlockPos at, ServerPlayer p) {
        DejaVu b = boss(w, at, "deja_vu"); blow(w, b, p, 20); float h = b.getHealth(); for (int i = 0; i < 64; i++) tick(b); check(Math.abs(h - b.getHealth() - 20 * DejaVu.TWICE) < 1, "the blow took " + (h - b.getHealth()) + " the second time");
        for (int i = 0; i < 30; i++) tick(b); check(w.getEntitiesOfClass(DejaVu.Echo.class, new AABB(at).inflate(40)).size() == 1, "no echo"); kill(w, at, b, p, "yesterdays_collar", "echo_fur", "twice_pearl", "leftovers"); for (var e : w.getEntitiesOfClass(DejaVu.Echo.class, new AABB(at).inflate(40))) check(e.isRemoved(), "its echo stayed");
    }

    private static boolean use(ServerPlayer p, ServerLevel w, String id) { ItemStack s = new ItemStack(item(id)); return use(p, w, s); }
    private static boolean use(ServerPlayer p, ServerLevel w, ItemStack s) { p.setItemInHand(InteractionHand.MAIN_HAND, s); p.getCooldowns().removeCooldown(p.getCooldowns().getCooldownGroup(s)); return s.use(w, p, InteractionHand.MAIN_HAND).consumesAction(); }
    /** Its health is set after it joined, in case it woke up with a soul of its own. */
    private static Mob dummy(ServerLevel w, Vec3 at) { Mob m = EntityTypes.HUSK.create(w, EntitySpawnReason.COMMAND); eternia.progress.Awakened.ordinary(m); m.setNoAi(true); m.snapTo(at.x, at.y, at.z, 180, 0); m.setYHeadRot(180); w.addFreshEntity(m); m.getAttribute(Attributes.MAX_HEALTH).removeModifiers(); m.getAttribute(Attributes.MAX_HEALTH).setBaseValue(400); m.setHealth(400); return m; }
    private static void items(ServerLevel w, BlockPos at, ServerPlayer p) {
        // Motherlode
        w.setBlock(at.offset(4, -2, 4), Blocks.DIAMOND_ORE.defaultBlockState(), 2); check(use(p, w, "nose_that_knows"), "the nose smells nothing"); check(w.getEntitiesOfClass(DeepGear.Glimpse.class, new AABB(at).inflate(30)).size() == 1, "the nose shows nothing"); w.setBlock(at.offset(4, -2, 4), Blocks.SMOOTH_STONE.defaultBlockState(), 2);
        for (int x = 0; x < 3; x++) for (int y = 0; y < 2; y++) for (int z = 0; z < 2; z++) w.setBlock(at.offset(x - 6, y, z), Blocks.IRON_ORE.defaultBlockState(), 2);
        p.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(item("seam_ripper"))); p.gameMode.destroyBlock(at.offset(-6, 0, 0)); int rest = 0; for (int x = 0; x < 3; x++) for (int y = 0; y < 2; y++) for (int z = 0; z < 2; z++) if (!w.getBlockState(at.offset(x - 6, y, z)).isAir()) { rest++; w.setBlock(at.offset(x - 6, y, z), Blocks.AIR.defaultBlockState(), 2); }
        check(rest == 12 - 1 - DeepGear.VEIN, rest + " of 12 ores stood"); check(!use(p, w, "way_up"), "it dug up from the open air");
        for (int x = -1; x <= 1; x++) for (int z = -1; z <= 1; z++) w.setBlock(p.blockPosition().offset(x, 8, z), Blocks.STONE.defaultBlockState(), 2); double low = p.getY(); check(use(p, w, "way_up"), "it will not dig under a roof"); for (int i = 0; i < 62; i++) DeepGear.turn(); check(p.getY() > low + 8, "it dug up to " + (p.getY() - low)); home(p, at, 5); for (int x = -1; x <= 1; x++) for (int z = -1; z <= 1; z++) w.setBlock(p.blockPosition().offset(x, 8, z), Blocks.AIR.defaultBlockState(), 2);
        // Peekaboo
        check(use(p, w, "peekaboo_hands") && p.hasEffect(MobEffects.INVISIBILITY) && p.hasEffect(MobEffects.BLINDNESS), "the hands hide nobody"); p.removeAllEffects();
        Mob m = dummy(w, p.position().add(0, 0, -2)); m.setTarget(p); check(use(p, w, "boo_horn") && m.hasEffect(MobEffects.SLOWNESS) && m.getTarget() == null, "the horn scares nobody"); m.discard();
        // Blows: what each weapon adds to a full hit.
        check(adds(w, p, "turn_around", 1, 0, 180) > .4 && adds(w, p, "turn_around", 1, 0, 0) < .01, "Turn Around adds " + adds(w, p, "turn_around", 1, 0, 180) + " from behind");
        check(adds(w, p, "boiling_point", 4, 0, 0) < .01 && adds(w, p, "boiling_point", 5, 0, 0) > .8, "the axe does not boil"); p.setHealth(900); adds(w, p, "interest_rate", 1, 0, 0); check(p.getHealth() == 901, "no interest: " + p.getHealth());
        // Hothead
        ItemStack bottle = new ItemStack(item("bottled_temper")); check(!use(p, w, bottle), "an empty bottle went off"); m = dummy(w, p.position().add(0, 0, -3)); p.damageCooldownTime = 0; p.hurtServer(w, w.damageSources().mobAttack(m), 20); check(DeepGear.temper(bottle) > 5, "the bottle holds " + DeepGear.temper(bottle));
        float held = DeepGear.temper(bottle); check(use(p, w, bottle) && m.getHealth() < 400 - held * .5 && DeepGear.temper(bottle) == 0, "the bottle took " + (400 - m.getHealth()) + " with " + held); m.discard();
        // Loan Shark
        p.setHealth(900); check(use(p, w, "shady_contract") && Math.abs(p.getHealth() - 912) < .1 && DeepGear.debt(p) == DeepGear.OWED, "the contract gave " + (p.getHealth() - 900)); check(!use(p, w, "shady_contract"), "two loans at once"); m = dummy(w, p.position().add(0, 0, -2)); m.damageCooldownTime = 0; m.hurtServer(w, w.damageSources().playerAttack(p), 20); check(DeepGear.debt(p) < DeepGear.OWED - 1, "hits pay nothing"); p.getPersistentData().remove("eternia_loan"); m.discard();
        home(p, at, 5); m = dummy(w, p.position().add(0, 0, -9)); check(use(p, w, "debt_collector") && m.getDeltaMovement().z > .5, "the hook pulled " + m.getDeltaMovement()); m.discard();
        // Deja Vu
        check(!use(p, w, "yesterdays_collar"), "the collar remembers too soon"); ItemStack collar = new ItemStack(item("yesterdays_collar")); p.setItemInHand(InteractionHand.MAIN_HAND, collar);
        Vec3 was = p.position(); p.setHealth(800); for (int i = 0; i < 90; i++) { p.tickCount++; net.neoforged.neoforge.common.NeoForge.EVENT_BUS.post(new net.neoforged.neoforge.event.tick.PlayerTickEvent.Post(p)); } stand(p, was.add(6, 0, 0), 0); p.setHealth(500); check(use(p, w, collar) && p.position().distanceTo(was) < .2 && p.getHealth() >= 800, "the collar took them to " + p.position() + " with " + p.getHealth());
        int kept = 0; for (int i = 0; i < 60; i++) { ItemStack s = new ItemStack(item("leftovers"), 1); if (!s.finishUsingItem(w, p).isEmpty()) kept++; } check(kept > 12 && kept < 48, kept + " of 60 leftovers left"); ItemStack chili = new ItemStack(item("hothead_chili")); chili.finishUsingItem(w, p); check(p.hasEffect(MobEffects.FIRE_RESISTANCE), "the chili is mild"); p.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
    }
    /** What so many full hits in a row do beyond the hits themselves. */
    private static double adds(ServerLevel w, ServerPlayer p, String id, int hits, int wait, float turned) {
        Mob m = dummy(w, p.position().add(0, 0, -2)); m.setYHeadRot(turned); m.setYRot(turned); ItemStack s = new ItemStack(item(id)); p.setItemInHand(InteractionHand.MAIN_HAND, s); double more = 0;
        for (int i = 0; i < hits; i++) { float h = m.getHealth(); switch (id) { case "turn_around" -> DeepGear.backstab(p, w, m, true); case "boiling_point" -> DeepGear.boil(p, w, m, true); default -> DeepGear.interest(p, w, m, true); } more += h - m.getHealth(); } m.discard(); return more;
    }

    // ---- the second wave --------------------------------------------------------------------------------------
    private interface Case { void run(ServerLevel w, BlockPos at, ServerPlayer p); }
    /** Aims at the left or right half of something that looks south, from in front of it, and strikes. */
    private static void poke(ServerLevel w, Boss b, ServerPlayer p, double x, float amount) { Vec3 to = b.position().add(x, 1.6, 0); p.setPos(b.getX(), b.getY(), b.getZ() + 4); b.setYRot(0); Vec3 d = to.subtract(p.getEyePosition()); float yaw = (float) Math.toDegrees(Math.atan2(d.z, d.x)) - 90; p.setYRot(yaw); p.setYHeadRot(yaw); p.setXRot(0); blow(w, b, p, amount); }
    private static void ettin(ServerLevel w, BlockPos at, ServerPlayer p) {
        SecondOpinion b = boss(w, at, "second_opinion"); for (int i = 0; i < 4; i++) poke(w, b, p, .8, 10); check(b.state() == 1, "its left, the red side, took 40 and the bucket is on " + b.state() + ", lead " + b.lead());
        float h = b.getHealth(); poke(w, b, p, .8, 10); check(h - b.getHealth() < 3, "a bucket let through " + (h - b.getHealth())); h = b.getHealth(); poke(w, b, p, -.8, 10); check(h - b.getHealth() > 9, "the other side took " + (h - b.getHealth()));
        for (int i = 0; i < 4; i++) poke(w, b, p, -.8, 10); tick(b); tick(b); check(b.stunned() && b.state() == 0, "even, and the heads did not meet: " + b.now() + " " + b.lead()); kill(w, at, b, p, "spare_head", "final_say", "stubborn_hide", "split_horn", "humble_pie");
    }
    private static void bride(ServerLevel w, BlockPos at, ServerPlayer p) {
        SoulMate b = boss(w, at, "soul_mate"); blow(w, b, p, 10); check(p.getHealth() == p.getMaxHealth(), "it hurt before the wedding"); b.bind(w, p); p.setHealth(500); blow(w, b, p, 10); check(Math.abs(500 - p.getHealth() - 10 * SoulMate.SHARED) < .1, "a shared blow took " + (500 - p.getHealth()));
        p.setHealth(1.5f); blow(w, b, p, 10); check(p.isAlive() && p.getHealth() == 1, "her pain may not kill: " + p.getHealth()); stand(p, b.position().add(0, 0, 12), 180); tick(b); check(b.stunned() && !b.bound(p), "the chain held at 12 blocks"); kill(w, at, b, p, "till_death", "cold_bouquet", "soul_lace", "tarnished_vow");
    }
    private static void nurse(ServerLevel w, BlockPos at, ServerPlayer p) {
        Florence b = boss(w, at, "florence"); blow(w, b, p, 10); check(Math.abs(b.getMaxHealth() - b.getHealth() - 5.5) < .1, "her petals let through " + (b.getMaxHealth() - b.getHealth()));
        for (int round = 0; round < 2; round++) {
            p.setHealth(1000); int n = 0; while ((b.bells().isEmpty() || b.now() == Florence.ROUNDS) && n++ < 900) { tick(b); if (b.getTarget() == null) blow(w, b, p, 1); } var bells = List.copyOf(b.bells()); check(bells.size() == 4, "she called " + bells.size() + " flowers after " + n); p.damageCooldownTime = 0; p.setHealth(1000);
            if (round == 0) { b.setHealth(200); smash(w, bells.get(2), p); tick(b); tick(b); check(b.getHealth() > 205 && p.getHealth() < 1000 && b.bells().isEmpty(), "the wrong flower did nothing: " + b.getHealth() + " " + p.getHealth()); }
            else { for (Prop x : bells) { check(!b.stunned(), "stunned too soon"); smash(w, x, p); } check(b.stunned(), "the right order did nothing"); float h = b.getHealth(); blow(w, b, p, 10); check(h - b.getHealth() > 19, "wilted, a blow of 10 took " + (h - b.getHealth())); }
        }
        kill(w, at, b, p, "second_aid_kit", "clean_bill", "nightshade_petal", "bandage_vine", "placebo");
    }
    private static void smash(ServerLevel w, Prop x, ServerPlayer p) { x.damageCooldownTime = 0; x.hurtServer(w, w.damageSources().playerAttack(p), 5); }
    private static void snail(ServerLevel w, BlockPos at, ServerPlayer p) {
        Escargone b = boss(w, at, "escargone"); p.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.IRON_SWORD)); b.slime(w, p); check(b.slimy(p), "its tongue leaves nothing"); float h = b.getHealth(); blow(w, b, p, 10); check(h - b.getHealth() < 2, "a slimy sword took " + (h - b.getHealth()));
        p.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY); h = b.getHealth(); for (int i = 0; i < 3; i++) blow(w, b, p, 1); check(h - b.getHealth() > 8 && !b.slimy(p), "three fists took " + (h - b.getHealth())); p.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.IRON_SWORD)); h = b.getHealth(); blow(w, b, p, 10); check(h - b.getHealth() > 9, "the clean sword took " + (h - b.getHealth()));
        b.begin(Escargone.LICK); b.answered(p, "dodge"); tick(b); tick(b); check(b.stunned(), "a dodge did not stick its tongue"); p.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY); kill(w, at, b, p, "snail_mail", "house_key", "void_slime", "half_eaten_blade");
    }
    private static void bat(ServerLevel w, BlockPos at, ServerPlayer p) {
        Hangover b = boss(w, at, "hangover"); blow(w, b, p, 1); b.begin(Hangover.HANG); double low = b.getY(); for (int i = 0; i < 29; i++) tick(b); check(b.getY() > low + 5 && b.props(w).size() == 3, "it hangs " + (b.getY() - low) + " up, over " + b.props(w).size() + " bottles");
        blow(w, b, p, 1); tick(b); tick(b); check(!b.stunned(), "a sword reached it"); aim(p, b); smash(w, b.props(w).get(0), p); for (int i = 0; i < 7; i++) tick(b); check(b.stunned() && b.props(w).isEmpty(), "the bottle missed"); for (int i = 0; i < 130; i++) tick(b); check(b.getY() < low + 1, "it is still " + (b.getY() - low) + " up");
        b.begin(Hangover.HANG); for (int i = 0; i < 20; i++) tick(b); var ball = EntityTypes.SNOWBALL.create(w, EntitySpawnReason.COMMAND); b.damageCooldownTime = 0; b.hurtServer(w, w.damageSources().thrown(ball, p), 1); tick(b); tick(b); check(b.stunned(), "a snowball did nothing"); kill(w, at, b, p, "hair_of_the_bat", "ice_bag", "night_fluff", "sore_tooth");
    }
    private static void aim(ServerPlayer p, Boss b) { Vec3 d = b.getBoundingBox().getCenter().subtract(p.getEyePosition()); p.setYRot((float) Math.toDegrees(Math.atan2(d.z, d.x)) - 90); p.setYHeadRot(p.getYRot()); p.setXRot((float) -Math.toDegrees(Math.atan2(d.y, d.horizontalDistance()))); }
    private static void smith(ServerLevel w, BlockPos at, ServerPlayer p) {
        Smelvin b = boss(w, at, "smelvin"); blow(w, b, p, 1); b.begin(Smelvin.FORGE); for (int i = 0; i < 12; i++) tick(b); check(b.state() == 1, "no glow"); for (int i = 0; i < Smelvin.SPOILS; i++) { check(!b.stunned(), "spoiled after " + i); blow(w, b, p, 1); tick(b); tick(b); } check(b.stunned() && b.state() == 0, "the work was not spoiled: " + b.state());
        for (int i = 0; i < 130; i++) tick(b); b.begin(Smelvin.FORGE); for (int i = 0; i < 99; i++) { p.setHealth(1000); tick(b); } check(b.state() > 1, "he made nothing"); kill(w, at, b, p, "strike_while_hot", "seal_of_approval", "undying_ember", "star_slag");
    }
    private static void potato(ServerLevel w, BlockPos at, ServerPlayer p) {
        HotPotato b = boss(w, at, "hot_potato"); blow(w, b, p, 1); b.give(w, p); tick(b); check(b.holder(w) == p && b.state() == 1, "the player has nothing"); home(p, at, 12); blow(w, b, p, 1); check(b.holder(w) == null && b.state() == 0, "a blow did not hand it back");
        int n = 0; while (!b.stunned() && n++ < 210 && b.fuse() > 0) { home(p, at, 14); b.snapTo(at.getX() + .5, at.getY(), at.getZ() + .5); tick(b); if (b.holder(w) != null) blow(w, b, p, 1); } tick(b); tick(b); tick(b); check(b.stunned() && b.getHealth() < b.getMaxHealth() * .95, "it did not go off in his hands: " + b.now() + ", fuse " + b.fuse() + ", " + b.getHealth());
        for (int i = 0; i < 130; i++) tick(b); home(p, at, 20); blow(w, b, p, 1); b.give(w, p); n = 0; double lost = 0; while (b.fuse() > 0 && n++ < 210) { p.setHealth(1000); p.setPos(b.position().add(0, 0, 15)); if (b.holder(w) == null) b.give(w, p); tick(b); lost = 1000 - p.getHealth(); } check(lost > 8, "the bang took " + lost); b.snapTo(at.getX() + .5, at.getY(), at.getZ() + .5); kill(w, at, b, p, "pass_it_on", "last_fuse", "fireproof_peel", "magma_starch", "twice_baked");
    }
    private static void clock(ServerLevel w, BlockPos at, ServerPlayer p) {
        Deadline b = boss(w, at, "deadline"); blow(w, b, p, 1); tick(b); int was = b.left(); blow(w, b, p, 1); check(was - b.left() == Deadline.COSTS, "a blow cost " + (was - b.left()));
        for (int round = 0; round < 2; round++) { int n = 0; while (b.now() != Deadline.STRIKES && n++ < 900) { p.setHealth(1000); if (n % 12 == 0) blow(w, b, p, 1); tick(b); } check(b.now() == Deadline.STRIKES, "he is late"); b.setHealth(b.getMaxHealth() * .8f); stand(p, b.position().add(0, 0, round == 0 ? 11 : 5), 180); p.setHealth(1000); for (int i = 0; i < 54; i++) tick(b); check(round == 0 == b.stunned() && round == 0 == p.getHealth() > 999, "time was up, the player " + (round == 0 ? "away" : "near") + " lost " + (1000 - p.getHealth()) + ", stunned " + b.stunned()); for (int i = 0; i < 110; i++) tick(b); }
        b.snapTo(at.getX() + .5, at.getY(), at.getZ() + .5); kill(w, at, b, p, "five_more_minutes", "stopped_watch", "grave_silk", "hour_sand");
    }
    private static void queen(ServerLevel w, BlockPos at, ServerPlayer p) {
        Checkmate b = boss(w, at, "checkmate"); blow(w, b, p, 1);
        for (var piece : Checkmate.Piece.values()) for (int[] to : new int[][]{{0, 6}, {6, 6}, {3, 6}, {6, 9}}) {
            boolean takes = switch (piece) { case ROOK -> to[0] == 0; case BISHOP -> to[0] == to[1]; case KNIGHT -> to[0] == 3; case QUEEN -> to[0] == 0 || to[0] == to[1]; };
            b.play(piece); p.setHealth(1000); stand(p, b.position().add(to[0], 0, to[1]), 180); for (int i = 0; i < 58; i++) { p.setPos(b.getX() + to[0], at.getY(), b.getZ() + to[1]); tick(b); } check(takes == p.getHealth() < 999 && takes != b.stunned(), piece + " at " + to[0] + "," + to[1] + ": lost " + (1000 - p.getHealth()) + ", stunned " + b.stunned()); for (int i = 0; i < 120 && b.stunned(); i++) tick(b); b.begin(Boss.NONE);
        }
        b.begin(Checkmate.PAWNS); for (int i = 0; i < 13; i++) tick(b); check(b.props(w).size() == 3, b.props(w).size() + " pawns"); smash(w, b.props(w).get(0), p); check(b.props(w).size() == 2, "a pawn stands"); kill(w, at, b, p, "castling", "fallen_crown", "chequered_ivory", "royal_void", "promotion"); check(w.getEntitiesOfClass(Prop.class, new AABB(at).inflate(40)).isEmpty(), "pawns stayed");
    }
    /** What the third wave leaves. */
    private static void most(ServerLevel w, BlockPos at, ServerPlayer p) {
        p.setXRot(0); double each = p.getAttributeValue(Attributes.ATTACK_DAMAGE); check(use(p, w, "hair_of_the_bat") && p.getDeltaMovement().y > 1, "it lifts nobody"); turns(13); check(p.hasEffect(MobEffects.SLOW_FALLING), "a hard landing"); home(p, at, 5);
        Mob m = dummy(w, p.position().add(0, 0, -2)); p.setOnGround(false); float h = m.getHealth(); DeepestGear.drop(p, w, m, true); float air = h - m.getHealth(); p.setOnGround(true); h = m.getHealth(); DeepestGear.drop(p, w, m, true); check(air > 0 && h == m.getHealth(), "from the air " + air); check(use(p, w, "one_for_the_road") && m.hasEffect(MobEffects.WEAKNESS), "a weak drink"); m.discard();
        m = dummy(w, p.position().add(0, 0, -2)); check(use(p, w, "strike_while_hot"), "it is cold"); m.hurtServer(w, w.damageSources().playerAttack(p), 10); check(m.isOnFire() && m.getHealth() < 392, "it does not glow: " + m.getHealth()); m.discard(); m = dummy(w, p.position().add(0, 0, -2)); for (int i = 0; i < 3; i++) DeepestGear.drops(p, w, m, true); check(m.getHealth() == 400, "an early anvil"); DeepestGear.drops(p, w, m, true); check(m.getHealth() < 400, "no anvil"); m.discard();
        ItemStack worn = new ItemStack(Items.DIAMOND_SWORD); worn.setDamageValue(1000); p.setItemInHand(InteractionHand.OFF_HAND, worn); check(use(p, w, "pocket_forge") && worn.getDamageValue() == 1000 - worn.getMaxDamage() / 4, "it mended " + (1000 - worn.getDamageValue())); p.setItemInHand(InteractionHand.OFF_HAND, ItemStack.EMPTY); check(!use(p, w, "pocket_forge"), "it mends air");
        m = dummy(w, p.position().add(0, 0, -3)); Mob next = dummy(w, p.position().add(3, 0, -3)); check(use(p, w, "pass_it_on"), "nobody has it"); turns(20); m.discard(); turns(64); check(next.getHealth() < 395, "it did not hop on"); next.discard();
        m = dummy(w, p.position().add(0, 0, -2)); DeepestGear.mash(p, w, m, true); h = m.getHealth(); check(h == 400 && m.isOnFire(), "a cold masher"); DeepestGear.mash(p, w, m, true); check(m.getHealth() < h, "nothing more for the burning"); m.discard();
        m = dummy(w, p.position().add(0, 0, -2)); check(use(p, w, "five_more_minutes"), "no time"); double now = hurts(w, p, m); p.setHealth(500); turns(125); double then = 500 - p.getHealth(); check(now == 0 && then > 1, "now " + now + ", later " + then); DeepestGear.reap(p, w, m, true); check(m.getHealth() == 400, "overtime for the healthy"); m.setHealth(100); DeepestGear.reap(p, w, m, true); check(m.getHealth() < 100, "no overtime");
        m.setTarget(p); check(use(p, w, "snooze_button") && m.hasEffect(MobEffects.SLOWNESS) && m.getTarget() == null, "nobody snoozes"); m.discard();
        home(p, at, 5); m = dummy(w, p.position().add(0, 0, -6)); Vec3 mine = p.position(), its = m.position(); check(use(p, w, "castling") && p.position().distanceTo(its) < .3 && m.position().distanceTo(mine) < .3, "they stand at " + p.position() + " and " + m.position()); m.discard();
        home(p, at, 5); m = dummy(w, p.position().add(3, 0, -3)); next = dummy(w, p.position().add(2, 0, -4.5)); for (int i = 0; i < 3; i++) DeepestGear.lines(p, w, m, true); check(m.getHealth() < 400 && next.getHealth() == 400, "the lines took " + (400 - m.getHealth()) + " and " + (400 - next.getHealth())); m.discard(); next.discard();
        p.setHealth(100); check(use(p, w, "promotion") && p.getHealth() == 500 && p.hasEffect(MobEffects.STRENGTH), "no promotion"); p.removeAllEffects(); p.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY); home(p, at, 5); check(each > 0, "no strength");
    }
    private static double hurts(ServerLevel w, ServerPlayer p, Mob by) { p.setHealth(500); p.damageCooldownTime = 0; p.hurtServer(w, w.damageSources().mobAttack(by), 20); return 500 - p.getHealth(); }
    /** What each full set does for its wearer, who looks north. */
    private static void wardrobe(ServerLevel w, BlockPos at, ServerPlayer p) {
        Mob front = dummy(w, p.position().add(0, 0, -2)), back = dummy(w, p.position().add(0, 0, 2)); var src = w.damageSources(); var hand = src.mobAttack(front);
        for (String set : ALL) {
            for (var t : BossArmour.SLOTS) {
                String id = set + "_" + t.getName(); ItemStack i = new ItemStack(item(id)); check(i.getItem() instanceof BossArmour.Piece, id + " is no piece"); p.setItemSlot(t.getSlot(), i);
                check(DeepTest.class.getResource("/data/eternia/recipe/boss/" + id + ".json") != null, id + " has no recipe"); check(i.is(net.minecraft.tags.TagKey.create(net.minecraft.core.registries.Registries.ITEM, Identifier.withDefaultNamespace(new String[]{"head", "chest", "leg", "foot"}[t.ordinal()] + "_armor"))), id + " is no armour");
            }
            check(DeepTest.class.getResource("/assets/eternia/geo/armour/" + set + ".geo.json") != null && DeepTest.class.getResource("/data/eternia/tags/item/repairs/" + set + ".json") != null, set + " has no shape or repairs");
            var trick = BossArmour.of(p); check(trick != null, set + " is no set"); p.setHealth(500); front.setHealth(400); back.setHealth(400); front.damageCooldownTime = back.damageCooldownTime = 0; trick.worn(p, w);
            switch (set) {
                case "motherlode" -> check(p.hasEffect(MobEffects.HASTE) && near(trick.hurt(p, w, src.explosion(front, front), 10), 5) && near(trick.hurt(p, w, hand, 10), 10), "no mole");
                case "peekaboo" -> { check(near(trick.hit(p, w, front, 10, true), 12) && near(trick.hit(p, w, front, 10, false), 10), "nobody looked away"); back.setYHeadRot(180); check(near(trick.hit(p, w, back, 10, true), 10), "it was looking"); }
                case "hothead" -> { check(trick.hurt(p, w, src.lava(), 4) == 0, "lava burns"); for (int i = 0; i < 5; i++) { check(front.getHealth() == 400, "boiled over early"); trick.hurt(p, w, hand, 3); } turns(2); check(front.getHealth() < 400, "never boils over"); }
                case "loan_shark" -> { trick.hurt(p, w, hand, 10); check(near(trick.hit(p, w, front, 7, false), 7) && near(trick.hit(p, w, front, 7, true), 12) && near(trick.hit(p, w, front, 7, true), 7), "bad interest"); trick.hurt(p, w, hand, 90); check(near(trick.hit(p, w, front, 7, true), 12.6), "no limit"); }
                case "deja_vu" -> { trick.hit(p, w, front, 10, true); check(front.getHealth() == 400, "too early"); turns(14); float h = front.getHealth(); check(h < 397 && h > 390, "the second time did " + (400 - h)); trick.hit(p, w, front, 10, true); turns(14); check(front.getHealth() == h, "a third time"); }
                case "second_opinion" -> check(near(trick.hit(p, w, front, 10, true), 11.5) ^ near(trick.hurt(p, w, hand, 10), 8.5), "both or neither");
                case "soul_mate" -> { check(near(trick.hit(p, w, front, 10, true), 11) && near(trick.hurt(p, w, hand, 10), 10), "not alone"); var dog = EntityTypes.WOLF.create(w, EntitySpawnReason.COMMAND); dog.snapTo(p.position()); dog.tame(p); w.addFreshEntity(dog); check(near(trick.hit(p, w, front, 10, true), 10) && near(trick.hurt(p, w, hand, 10), 8.5), "no good dog"); dog.discard(); }
                case "florence" -> { p.addEffect(new net.minecraft.world.effect.MobEffectInstance(MobEffects.POISON, 200)); trick.hurt(p, w, hand, 1); p.setHealth(500); trick.worn(p, w); check(!p.hasEffect(MobEffects.POISON) && p.getHealth() == 500, "a bad nurse"); p.getPersistentData().putLong("eternia_wear_hit", w.getGameTime() - 130); p.getPersistentData().remove("eternia_wear_nurse"); trick.worn(p, w); check(p.getHealth() == 501, "no nurse"); }
                case "hangover" -> { boolean floor = p.onGround(); p.setOnGround(false); float air = trick.hit(p, w, front, 10, true); p.setOnGround(true); check(near(air, 12) && near(trick.hit(p, w, front, 10, true), 10) && trick.hurt(p, w, src.fall(), 9) == 0, "no wings: " + air); p.setOnGround(floor); }
                case "smelvin" -> { trick.hurt(p, w, hand, 10); check(near(trick.hit(p, w, front, 10, true), 12.5) && near(trick.hit(p, w, front, 10, true), 10), "no heat"); }
                case "hot_potato" -> { trick.hurt(p, w, hand, 1); turns(30); check(front.getHealth() == 400, "too soon"); turns(14); check(front.getHealth() < 395, "no potato"); }
                case "deadline" -> { check(near(trick.hurt(p, w, hand, 10), 10), "there was time"); p.setHealth(100); trick.worn(p, w); check(near(trick.hurt(p, w, hand, 10), 7.5) && front.hasEffect(MobEffects.SLOWNESS), "no time"); front.removeAllEffects(); }
                case "checkmate" -> { check(near(trick.hit(p, w, front, 10, true), 10) && near(trick.hurt(p, w, hand, 10), 8) && near(trick.hit(p, w, front, 10, true), 12.5) && near(trick.hit(p, w, front, 10, true), 10), "nobody takes turns"); }
                case "web_developer" -> { check(near(trick.hit(p, w, front, 10, true), 10), "it is not sneaking"); p.setShiftKeyDown(true); check(near(trick.hit(p, w, front, 10, true), 14) && near(trick.hit(p, w, front, 10, true), 10), "no ambush"); p.setShiftKeyDown(false); }
                case "head_count" -> { p.setHealth(600); trick.worn(p, w); check(p.getHealth() == 600, "it grows too early"); p.setHealth(400); trick.worn(p, w); check(p.getHealth() == 410, "it grew " + (p.getHealth() - 400)); }
                case "simon" -> { var kept = p.getPersistentData(); check(near(trick.hit(p, w, front, 10, true), 10), "nobody said so"); p.setLastHurtMob(front); trick.worn(p, w); int o = kept.getIntOr("eternia_wear_order", 0); check(o > 0, "he says nothing"); boolean floor = p.onGround(); p.setOnGround(true); trick.worn(p, w); check(near(trick.hit(p, w, front, 10, true), 10), "nobody did it"); if (o == 1) p.setOnGround(false); else p.setShiftKeyDown(true); trick.worn(p, w); check(near(trick.hit(p, w, front, 10, true), 12), "he doesn't thank for " + o); p.setShiftKeyDown(false); p.setOnGround(floor); }
                case "lost_train" -> { trick.hurt(p, w, hand, 1); check(front.hasEffect(MobEffects.WEAKNESS), "no steam"); front.removeAllEffects(); trick.hurt(p, w, hand, 1); check(!front.hasEffect(MobEffects.WEAKNESS), "steam again"); }
                case "piggy_bank" -> { for (int i = 0; i < 10; i++) { check(!p.hasEffect(MobEffects.ABSORPTION), "rich after " + i); trick.hit(p, w, front, 1, true); } check(p.hasEffect(MobEffects.ABSORPTION), "ten coins buy nothing"); }
                case "white_dwarf" -> check(near(trick.hit(p, w, front, 10, true), 11.6), "two foes give " + trick.hit(p, w, front, 10, true));
                case "minor_inconvenience" -> { check(near(trick.hit(p, w, front, 10, true), 10), "dark at noon"); Vec3 was = front.position(); front.setPos(was.x, w.getMinY() + 9, was.z); check(near(trick.hit(p, w, front, 10, true), 11), "no dark"); front.setPos(was); }
                case "knock_knock" -> check(near(trick.hurt(p, w, hand, 10), 5) && near(trick.hurt(p, w, hand, 10), 10), "no door");
                case "magnetic_personality" -> { var arrow = EntityTypes.ARROW.create(w, EntitySpawnReason.COMMAND); check(near(trick.hurt(p, w, src.arrow(arrow, front), 10), 4) && near(trick.hurt(p, w, hand, 10), 10) && trick.steady(), "no magnet"); }
                case "wax_poetic" -> { check(near(trick.hit(p, w, front, 10, true), 10) && front.hasEffect(MobEffects.SLOWNESS) && near(trick.hit(p, w, front, 10, true), 11.2), "no wax"); front.removeAllEffects(); }
                case "loophole" -> check(trick.hurt(p, w, hand, 10) == 0 && near(trick.hurt(p, w, hand, 10), 10), "no hole");
                default -> check(near(trick.hurt(p, w, src.mobAttack(back), 10), 5) && near(trick.hurt(p, w, hand, 10), 10), "no shell");
            }
            p.removeAllEffects();
        }
        for (var t : BossArmour.SLOTS) p.setItemSlot(t.getSlot(), ItemStack.EMPTY); front.discard(); back.discard();
    }
    private static void turns(int n) { for (int i = 0; i < n; i++) DeepGear.turn(); }
    private static boolean near(double a, double b) { return Math.abs(a - b) < .02; }
    private static void more(ServerLevel w, BlockPos at, ServerPlayer p) {
        Mob m = dummy(w, p.position().add(0, 0, 2)); double open = hurts(w, p, m); check(use(p, w, "spare_head"), "the head sleeps"); double less = hurts(w, p, m); check(less < open * .6, "from behind " + open + ", with the head " + less); m.discard();
        m = dummy(w, p.position().add(0, 0, -5)); p.setXRot(0); check(use(p, w, "till_death"), "nobody to marry"); float h = m.getHealth(); hurts(w, p, m); check(h - m.getHealth() > 3, "it shares " + (h - m.getHealth())); m.discard(); check(!use(p, w, "till_death"), "married to nobody");
        int hits = 0; for (int i = 0; i < 60; i++) { m = dummy(w, p.position().add(0, 0, -2)); h = m.getHealth(); DeeperGear.toss(p, w, m, true); if (m.getHealth() < h) hits++; m.discard(); } check(hits > 14 && hits < 46, "the coin fell " + hits + " of 60 times");
        m = dummy(w, p.position().add(0, 0, -2)); h = m.getHealth(); DeeperGear.first(p, w, m, true); float once = h - m.getHealth(); h = m.getHealth(); DeeperGear.first(p, w, m, true); check(once > .7 && h == m.getHealth(), "the heart broke for " + once + ", then " + (h - m.getHealth()));
        DeeperGear.nurse(p, w, m, true); check(m.hasEffect(MobEffects.POISON) || m.isInvertedHealAndHarm(), "no poison"); DeeperGear.stick(p, w, m, true); check(m.hasEffect(MobEffects.SLOWNESS), "it is not sticky"); m.discard();
        p.addEffect(new net.minecraft.world.effect.MobEffectInstance(MobEffects.SLOWNESS, 200)); check(use(p, w, "runaway_veil") && p.hasEffect(MobEffects.SPEED) && !p.hasEffect(MobEffects.SLOWNESS), "the veil is slow"); p.removeAllEffects();
        p.setHealth(500); check(use(p, w, "second_aid_kit") && p.getHealth() == 506, "the kit healed " + (p.getHealth() - 500)); p.removeAllEffects(); check(!use(p, w, "placebo"), "a pill for the healthy"); p.addEffect(new net.minecraft.world.effect.MobEffectInstance(MobEffects.POISON, 200)); check(use(p, w, "placebo") && !p.hasEffect(MobEffects.POISON), "the pill cures nothing");
        p.getEnderChestInventory().clearContent(); check(!use(p, w, "snail_mail"), "it sent nothing"); p.setItemInHand(InteractionHand.OFF_HAND, new ItemStack(Items.DIAMOND, 7)); check(use(p, w, "snail_mail") && p.getOffhandItem().isEmpty() && p.getEnderChestInventory().countItem(Items.DIAMOND) == 7, "the mail got lost"); p.getEnderChestInventory().clearContent();
        ItemEntity lost = new ItemEntity(w, p.getX() + 9, p.getY(), p.getZ(), new ItemStack(Items.APPLE)); lost.setNoPickUpDelay(); w.addFreshEntity(lost); check(use(p, w, "lost_and_found") && lost.distanceTo(p) < 1, "it lies " + lost.distanceTo(p) + " away"); lost.discard();
        new ItemStack(item("humble_pie")).finishUsingItem(w, p); check(p.hasEffect(MobEffects.RESISTANCE), "the pie is proud"); p.removeAllEffects(); p.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
    }

    // ---- the fourth wave --------------------------------------------------------------------------------------
    private static void spider(ServerLevel w, BlockPos at, ServerPlayer p) {
        WebDeveloper b = boss(w, at, "web_developer"); blow(w, b, p, 10); check(Math.abs(b.getMaxHealth() - b.getHealth() - 10 * WebDeveloper.SHELL) < .1, "the wool let through " + (b.getMaxHealth() - b.getHealth())); p.setShiftKeyDown(true); p.setPose(net.minecraft.world.entity.Pose.CROUCHING);
        try {
            for (int n = 1; n <= WebDeveloper.SURPRISES; n++) {
                check(!b.stunned(), "stunned after " + (n - 1)); for (int i = 0; i < WebDeveloper.LOST + 2; i++) { home(p, at, 9); p.setShiftKeyDown(true); p.setPose(net.minecraft.world.entity.Pose.CROUCHING); tick(b); } check(b.lost(), "she still feels a sneaker"); float h = b.getHealth(); blow(w, b, p, 10); check(h - b.getHealth() > 21, "out of nowhere it took " + (h - b.getHealth())); tick(b); tick(b);
                if (n == 1) { check(b.now() == WebDeveloper.STAB, "she doesn't stab back: " + b.now()); check(b.last().distanceTo(p.position()) < .1, "she stabs elsewhere"); }
            }
            check(b.stunned(), "three surprises did nothing");
        } finally { p.setShiftKeyDown(false); p.setPose(net.minecraft.world.entity.Pose.STANDING); }
        for (int i = 0; i < 130; i++) tick(b); tick(b); check(!b.lost(), "she can't feel steps"); kill(w, at, b, p, "world_wide_web", "bug_report", "debugged_silk", "blind_eye");
    }
    private static void hydra(ServerLevel w, BlockPos at, ServerPlayer p) {
        HeadCount b = boss(w, at, "head_count"); blow(w, b, p, 1); counts(w, at, p, b, 3, 2); check(b.heads() == 4 && !b.stunned(), "one short, and it has " + b.heads()); counts(w, at, p, b, 1, 2); check(b.heads() == 5, "one too many, and it has " + b.heads()); counts(w, at, p, b, 2, 0); check(b.heads() == 5, "six heads: " + b.heads());
        for (int head = 5; head > 0; head--) { check(!b.stunned() && b.heads() == head, "it has " + b.heads() + ", not " + head); counts(w, at, p, b, head, head); } check(b.stunned(), "all asleep and it stands: " + b.now()); for (int i = 0; i < 190; i++) { p.setHealth(1000); tick(b); } check(b.heads() == HeadCount.HEADS, "they sleep on: " + b.heads());
        home(p, at, 5); b.snapTo(at.getX() + .5, at.getY(), at.getZ() + .5); kill(w, at, b, p, "three_heads", "headless_portrait", "regrowing_scale", "knotted_neck", "hydra_jerky");
    }
    private static void counts(ServerLevel w, BlockPos at, ServerPlayer p, HeadCount b, int up, int blows) {
        b.count(up); for (int i = 0; i < 122; i++) { p.setHealth(1000); if (i >= 20 && i % 12 == 8 && blows > 0) { blow(w, b, p, 1); blows--; b.damageCooldownTime = 0; b.hurtServer(w, w.damageSources().indirectMagic(p, p), 1); } tick(b); if (b.now() != HeadCount.COUNT) break; check(b.state() == up, "it shows " + b.state() + " of " + up); } tick(b); tick(b);
    }
    /** Plays one order; what the player does, they do all the time. */
    private static float plays(ServerLevel w, BlockPos at, ServerPlayer p, Simon b, Simon.Order o, boolean simon, Simon.Order does) {
        home(p, at, 7); p.setOnGround(true); p.setHealth(1000); b.say(o, simon); for (int i = 0; i < 46; i++) {
            p.damageCooldownTime = 0; if (does == Simon.Order.JUMP) { p.setOnGround(i % 10 == 0); p.setPos(p.getX(), at.getY() + (i % 10 == 0 ? 0 : .9), p.getZ()); } if (does == Simon.Order.CROUCH) { p.setShiftKeyDown(true); p.setPose(net.minecraft.world.entity.Pose.CROUCHING); } if (does == Simon.Order.RUN) p.setPos(p.getX() + .15, p.getY(), p.getZ()); if (does == Simon.Order.HIT && i % 12 == 1) blow(w, b, p, 1); tick(b);
        }
        p.setShiftKeyDown(false); p.setPose(net.minecraft.world.entity.Pose.STANDING); return 1000 - p.getHealth();
    }
    private static void eye(ServerLevel w, BlockPos at, ServerPlayer p) {
        Simon b = boss(w, at, "simon"); blow(w, b, p, 1);
        for (var o : Simon.Order.values()) { float idle = plays(w, at, p, b, o, true, Simon.Order.FREEZE); check(idle > 0 == (o != Simon.Order.FREEZE), o + " and nobody moved: " + idle); check(b.row() == (o == Simon.Order.FREEZE ? 1 : 0), "in a row " + b.row()); b.begin(Boss.NONE); }
        check(plays(w, at, p, b, Simon.Order.FREEZE, true, Simon.Order.RUN) > 0, "they ran and he didn't mind"); check(plays(w, at, p, b, Simon.Order.JUMP, false, Simon.Order.JUMP) > 0, "Simon didn't say so"); check(b.row() == 0, "a row of wrong ones");
        int n = 0; for (var o : List.of(Simon.Order.JUMP, Simon.Order.CROUCH, Simon.Order.HIT, Simon.Order.RUN)) { if (++n > Simon.ROW) break; check(!b.stunned(), "dizzy too early"); float lost = plays(w, at, p, b, o, true, o); check(lost == 0, o + " done and punished: " + lost); } for (int i = 0; i < 4; i++) tick(b); check(b.stunned(), "three right and not dizzy: " + b.row());
        for (int i = 0; i < 130; i++) tick(b); check(plays(w, at, p, b, Simon.Order.RUN, true, Simon.Order.RUN) == 0, "running is punished"); b.snapTo(at.getX() + .5, at.getY(), at.getZ() + .5); kill(w, at, b, p, "because_i_said_so", "simons_monocle", "glaring_lens", "bossy_nerve");
    }
    /** What the fourth wave leaves. */
    private static void last(ServerLevel w, BlockPos at, ServerPlayer p) {
        p.setXRot(0); Mob m = dummy(w, p.position().add(0, 0, -4)), by = dummy(w, p.position().add(2, 0, -5)); check(use(p, w, "world_wide_web") && m.hasEffect(MobEffects.SLOWNESS) && by.hasEffect(MobEffects.SLOWNESS), "the web holds nobody"); double in = strikes(w, p, m); turns(122); double out = strikes(w, p, m); check(in > out * 1.1, "in the web " + in + ", outside " + out); by.discard();
        float h = m.getHealth(); DeepTopGear.stack(p, w, m, true); check(h == m.getHealth(), "the first one counts"); double was = 0; for (int i = 0; i < 6; i++) { h = m.getHealth(); DeepTopGear.stack(p, w, m, true); double did = h - m.getHealth(); check(i == 5 ? near(did, was) : did > was, "trace " + i + " did " + did + " after " + was); was = did; } m.discard();
        check(!use(p, w, "hyperlink"), "a link to nowhere"); w.setBlock(at.offset(0, 1, -6), Blocks.STONE.defaultBlockState(), 2); check(use(p, w, "hyperlink"), "a dead link"); turns(1); check(p.getDeltaMovement().z < -.5, "it pulls " + p.getDeltaMovement()); p.setShiftKeyDown(true); turns(1); p.setShiftKeyDown(false); w.setBlock(at.offset(0, 1, -6), Blocks.AIR.defaultBlockState(), 2); home(p, at, 5);
        m = dummy(w, p.position().add(0, 0, -2)); double one = strikes(w, p, m); m.setHealth(400); check(use(p, w, "three_heads"), "one head"); strikes(w, p, m); turns(12); check(Math.abs(400 - m.getHealth() - one * 1.6) < .2, "three heads did " + (400 - m.getHealth()) + ", one " + one); turns(160);
        m.setHealth(400); DeepTopGear.behead(p, w, m, true); check(m.getHealth() < 400, "its head is safe"); m.setHealth(200); DeepTopGear.behead(p, w, m, true); check(m.getHealth() == 200, "it takes from the weak"); p.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(item("severance_package"))); p.setHealth(500); m.damageCooldownTime = 0; m.hurtServer(w, w.damageSources().playerAttack(p), 9999); check(p.getHealth() == 600, "the kill healed " + (p.getHealth() - 500)); m.discard();
        new ItemStack(item("hydra_jerky")).finishUsingItem(w, p); check(p.hasEffect(MobEffects.REGENERATION), "old jerky"); home(p, at, 5);
        m = dummy(w, p.position().add(0, 0, -3)); check(use(p, w, "because_i_said_so") && m.getDeltaMovement().y > .9, "it stays down"); turns(18); check(m.getHealth() < 400, "no slam"); m.setHealth(400); p.getPersistentData().remove("eternia_order"); DeepTopGear.order(p, w, m, true); h = m.getHealth(); DeepTopGear.order(p, w, m, true); check(h < 400 && h == m.getHealth(), "he said it " + h); check(use(p, w, "megaphone") && m.hasEffect(MobEffects.GLOWING) && m.hasEffect(MobEffects.WEAKNESS), "nobody heard"); m.discard(); p.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
    }
    private static double strikes(ServerLevel w, ServerPlayer p, Mob m) { float h = m.getHealth(); m.damageCooldownTime = 0; m.hurtServer(w, w.damageSources().playerAttack(p), 10); return h - m.getHealth(); }

    // ---- the fifth wave ---------------------------------------------------------------------------------------
    private static void train(ServerLevel w, BlockPos at, ServerPlayer p) {
        LostTrain b = boss(w, at, "lost_train"); home(p, at, 9); blow(w, b, p, 1);
        for (int round = 0; round < 2; round++) {
            b.snapTo(at.getX() + .5, at.getY(), at.getZ() + .5); home(p, at, 9); b.begin(LostTrain.EXPRESS); for (int i = 0; i < 6; i++) tick(b); check(b.props(w).size() == 1, b.props(w).size() + " signals"); Prop signal = b.props(w).getFirst(); double off = Math.abs(signal.getX() - b.getX()); check(off > 2 && off < 4 && Math.abs(signal.getZ() - p.getZ()) < 2.5, "the signal is at " + signal.position() + ", the player at " + p.position());
            if (round == 0) { for (int i = 0; i < 31; i++) { p.damageCooldownTime = 0; tick(b); } check(p.getHealth() < 1000, "it ran over nobody"); check(b.getZ() > at.getZ() + 8, "it ran to " + b.position()); b.begin(Boss.NONE); tick(b); tick(b); check(b.props(w).isEmpty(), "the signal stays"); }
            else { for (int i = 0; i < 20; i++) tick(b); smash(w, signal, p); tick(b); tick(b); check(b.stunned() && b.props(w).isEmpty(), "red, and it runs on: " + b.now()); }
        }
        kill(w, at, b, p, "one_track_mind", "lost_ticket", "ghost_coal", "whistling_brass");
    }
    private static void pig(ServerLevel w, BlockPos at, ServerPlayer p) {
        PiggyBank b = boss(w, at, "piggy_bank"); home(p, at, 20); float h = b.getHealth(); blow(w, b, p, 10); check(Math.abs(h - b.getHealth() - 10 * PiggyBank.GOLD) < .1 && b.props(w).size() == 1, "gold: " + (h - b.getHealth()) + ", coins " + b.props(w).size());
        Prop coin = b.props(w).getFirst(); for (int i = 0; i < 10; i++) { coin.tickCount++; b.always(w); } stand(p, coin.position(), 180); b.always(w); check(b.purse(p) == 1 && b.props(w).isEmpty(), "nobody picks up a coin: " + b.purse(p));
        home(p, at, 5); p.setHealth(1000); p.hurtServer(w, w.damageSources().mobAttack(b), 5); b.always(w); check(b.purse(p) == 0 && b.props(w).size() == 1, "a blow shakes out nothing: " + b.purse(p) + ", " + b.props(w).size()); home(p, at, 20);
        for (int n = 1; n <= PiggyBank.BREAKS; n++) { check(!b.stunned(), "broken early"); for (int i = 0; i < PiggyBank.PAYS + 1; i++) b.take(w, p); check(b.purse(p) == PiggyBank.PAYS, "a purse of " + b.purse(p)); h = b.getHealth(); blow(w, b, p, 10); check(h - b.getHealth() > 15 && b.purse(p) == 0, "the payment did " + (h - b.getHealth())); tick(b); tick(b); } check(b.stunned() && b.cracks() == 0, "three cracks and whole: " + b.cracks());
        b.snapTo(at.getX() + .5, at.getY(), at.getZ() + .5); kill(w, at, b, p, "savings_account", "last_penny", "cold_cash", "golden_crackling", "pork_futures");
    }
    private static void dwarf(ServerLevel w, BlockPos at, ServerPlayer p) {
        WhiteDwarf b = boss(w, at, "white_dwarf"); blow(w, b, p, 1);
        for (int round = 0; round < 2; round++) {
            b.snapTo(at.getX() + .5, at.getY(), at.getZ() + .5); home(p, at, 6); p.setDeltaMovement(Vec3.ZERO); p.setHealth(1000); b.begin(WhiteDwarf.WEIGHTLESS); for (int i = 0; i < 60; i++) { tick(b); p.setPos(p.position().add(p.getDeltaMovement())); }
            check(p.getY() > at.getY() + 4 && p.distanceTo(b) < 5 && b.getY() > at.getY() + 3, "nobody flies: " + p.position() + ", he at " + b.position()); float was = p.getHealth();
            if (round == 0) { for (int i = 0; i < 88; i++) { p.damageCooldownTime = 0; tick(b); p.setPos(p.position().add(p.getDeltaMovement())); if (i == 70) was = p.getHealth(); } check(was - p.getHealth() > 7, "the fall took " + (was - p.getHealth())); check(!b.isNoGravity(), "he still floats"); b.begin(Boss.NONE); home(p, at, 28); for (int i = 0; i < 30; i++) { tick(b); b.begin(Boss.NONE); } }
            else { for (int i = 0; i < WhiteDwarf.HOLD; i++) { check(!b.stunned(), "let go after " + i); blow(w, b, p, 1); } tick(b); tick(b); check(b.stunned() && !b.isNoGravity() && p.hasEffect(MobEffects.SLOW_FALLING), "he holds on: " + b.now()); for (int i = 0; i < 40; i++) tick(b); check(b.getY() < at.getY() + 1, "he hangs at " + b.getY()); }
        }
        home(p, at, 5); kill(w, at, b, p, "centre_of_attention", "burnt_out_crown", "beard_of_light", "dense_matter");
    }
    /** What the fifth wave leaves. */
    private static void latest(ServerLevel w, BlockPos at, ServerPlayer p) {
        p.setXRot(0); Mob m = dummy(w, p.position().add(0, 0, -2)), by = dummy(w, p.position().add(3, 0, -3)); check(use(p, w, "one_track_mind"), "off the rails"); for (int i = 0; i < 10; i++) { turns(1); p.setPos(p.position().add(p.getDeltaMovement().multiply(1, 0, 1))); } check(m.getHealth() < 400 && by.getHealth() == 400, "on the track " + m.getHealth() + ", beside it " + by.getHealth()); check(p.getZ() < at.getZ() - 4, "it ends at " + p.position()); m.discard(); home(p, at, 5);
        m = dummy(w, p.position().add(0, 0, -2)); turns(20); DeepLastGear.derail(p, w, m, true); check(m.getHealth() == 400, "no run-up needed"); DeepLastGear.ran(p); DeepLastGear.derail(p, w, m, true); check(m.getHealth() < 400 && m.getDeltaMovement().z < 0, "it stays on the rails"); check(use(p, w, "all_aboard") && p.hasEffect(MobEffects.SPEED), "nobody boards"); p.removeAllEffects(); m.discard();
        m = dummy(w, p.position().add(0, 0, -2)); ItemStack bank = new ItemStack(item("savings_account")); p.setHealth(500); check(!use(p, w, bank), "credit"); for (int i = 0; i < 5; i++) strikes(w, p, m); check(DeepLastGear.coins(bank) == 5, "it holds " + DeepLastGear.coins(bank)); check(use(p, w, bank) && p.getHealth() == 600 && DeepLastGear.coins(bank) == 0, "it paid " + (p.getHealth() - 500));
        int hits = 0; for (int i = 0; i < 90; i++) { m.setHealth(400); DeepLastGear.jackpot(p, w, m, true); if (m.getHealth() < 400) hits++; } check(hits > 3 && hits < 32, hits + " of 90 jackpots"); m.discard(); new ItemStack(item("pork_futures")).finishUsingItem(w, p); check(p.hasEffect(MobEffects.ABSORPTION), "the market fell"); home(p, at, 5);
        m = dummy(w, p.position().add(0, 0, -6)); by = dummy(w, p.position().add(4, 0, -6)); check(use(p, w, "centre_of_attention"), "nobody looks"); turns(2); check(by.getDeltaMovement().x < 0, "nothing falls: " + by.getDeltaMovement()); turns(40); check(m.getHealth() < 400, "no burst"); m.setHealth(400); by.setHealth(400); DeepLastGear.weigh(p, w, m, true); check(by.getHealth() < 400 && m.getHealth() == 400, "not heavy: " + by.getHealth()); m.discard(); by.discard(); check(use(p, w, "pocket_moon") && p.hasEffect(MobEffects.SLOW_FALLING), "no moon"); p.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
    }
    private static void run(Boss b, int n) { for (int i = 0; i < n; i++) tick(b); }
    private static double took(ServerLevel w, Boss b, ServerPlayer p) { b.setHealth(b.getMaxHealth()); blow(w, b, p, 10); return b.getMaxHealth() - b.getHealth(); }
    private static void kobold(ServerLevel w, BlockPos at, ServerPlayer p) {
        Minor b = boss(w, at, "minor_inconvenience"); home(p, at, 4); check(near((float) took(w, b, p), (float) (10 * Minor.DARK)), "in the dark"); for (int i = 0; i < 7; i++) took(w, b, p); check(lying(w, at, Items.TORCH) == 2, "torches: " + lying(w, at, Items.TORCH));
        BlockPos put = at.offset(1, 0, 3), two = at.offset(-1, 0, 3); torch(w, p, put); check(w.getBlockState(put).is(Blocks.TORCH) && b.lights() == 1, "no torch stands there"); run(b, 2); check(b.stunned() && near((float) took(w, b, p), 17), "it likes light");
        run(b, 115); check(!b.stunned(), "dazzled for good"); torch(w, p, two); run(b, 2); check(!b.stunned() && b.lights() == 2, "it doesn't squint"); b.begin(Minor.SNUFF); run(b, 20); check(w.getBlockState(put).isAir() && w.getBlockState(two).isAir() && b.lights() == 0, "the lights are on");
        kill(w, at, b, p, "lights_off", "employee_badge", "scuffed_scale", "borrowed_wick");
    }
    private static void torch(ServerLevel w, ServerPlayer p, BlockPos at) { ItemStack t = new ItemStack(Items.TORCH); p.setItemInHand(InteractionHand.MAIN_HAND, t); p.gameMode.useItemOn(p, w, t, InteractionHand.MAIN_HAND, new net.minecraft.world.phys.BlockHitResult(Vec3.atBottomCenterOf(at), net.minecraft.core.Direction.UP, at.below(), false)); p.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY); }
    private static void door(ServerLevel w, BlockPos at, ServerPlayer p) {
        KnockKnock b = boss(w, at, "knock_knock"); home(p, at, 5); check(near((float) took(w, b, p), (float) (10 * KnockKnock.WOOD)), "a thin door"); b.begin(KnockKnock.GRAB); run(b, 8); b.mobInteract(p, InteractionHand.MAIN_HAND); run(b, 1); check(!b.stunned() && !b.open(), "slammed a shut door");
        run(b, 14); check(b.open() && p.getDeltaMovement().z < 0, "nobody reaches out: " + p.getDeltaMovement()); b.mobInteract(p, InteractionHand.MAIN_HAND); run(b, 2); check(b.stunned(), "no fingers"); kill(w, at, b, p, "not_today", "brass_knocker", "stubborn_oak", "creaky_hinge");
    }
    private static void magnet(ServerLevel w, BlockPos at, ServerPlayer p) {
        Magnet b = boss(w, at, "magnetic_personality"); home(p, at, 6); check(near((float) took(w, b, p), (float) (10 * Magnet.OTHER)) && b.props(w).size() == 2, "opposites: " + b.props(w).size()); b.begin(Magnet.ATTRACT);
        p.setHealth(1000); for (int i = 0; i < 50; i++) { tick(b); p.setPos(p.position().add(p.getDeltaMovement().multiply(1, 0, 1))); if (i == 41) check(p.distanceTo(b) < 4, "he pulls nobody: " + p.distanceTo(b)); } check(p.getHealth() < 995, "a soft landing: " + p.getHealth()); check(!b.stunned(), "stunned though he caught somebody");
        b.begin(Boss.NONE); home(p, at, 6); smash(w, b.props(w).getFirst(), p); check(b.same(p), "the switch is stuck"); check(near((float) took(w, b, p), (float) (10 * Magnet.SAME)), "the same pole"); run(b, 2); home(p, at, 6); b.begin(Magnet.ATTRACT); run(b, 50); check(b.stunned() && p.getHealth() == p.getMaxHealth(), "the scrap missed him");
        boolean was = b.plus(); run(b, 125); b.begin(Magnet.FLIP); run(b, 14); check(b.plus() != was && !b.same(p), "no flip"); kill(w, at, b, p, "animal_magnetism", "moral_compass", "heart_of_lodestone", "polar_scrap");
    }
    private static void candle(ServerLevel w, BlockPos at, ServerPlayer p) {
        WaxPoetic b = boss(w, at, "wax_poetic"); home(p, at, 8); blow(w, b, p, 1); b.begin(WaxPoetic.VERSE); run(b, 5); check(b.props(w).size() == 1, "no wax for anybody"); run(b, 45); check(p.getHealth() < 994 && !b.stunned(), "a small verse: " + p.getHealth());
        b.begin(Boss.NONE); home(p, at, 8); for (Prop q : b.props(w)) q.discard(); b.begin(WaxPoetic.VERSE); run(b, 5); Prop wax = b.props(w).getFirst(); check(wax.distanceTo(p) < 5, "the wax is too far: " + wax.distanceTo(p)); stand(p, wax.position(), 180); p.setOnGround(true); run(b, 11); check(b.coated(p) && p.hasEffect(MobEffects.SLOWNESS), "it doesn't stick");
        run(b, 43); check(p.getHealth() == p.getMaxHealth() && b.stunned() && !b.coated(p), "the wax burned: " + p.getHealth()); kill(w, at, b, p, "wax_on_wax_off", "rejected_poem", "vintage_wax", "velvet_wick");
    }
    private static void lawyer(ServerLevel w, BlockPos at, ServerPlayer p) {
        Loophole b = boss(w, at, "loophole"); home(p, at, 9); check(near((float) took(w, b, p), (float) (10 * Loophole.OBJECTS)), "no objection"); b.begin(Loophole.BEAM); for (int i = 0; i < 50; i++) { p.damageCooldownTime = Math.max(0, p.damageCooldownTime - 1); tick(b); } check(p.getHealth() < 990 && !b.stunned(), "a weak beam: " + p.getHealth());
        b.begin(Boss.NONE); run(b, 1); home(p, at, 9); b.begin(Loophole.BEAM); run(b, 2); check(b.in() != null && b.out() != null, "no holes"); Vec3 d = b.in().position().subtract(b.position()); p.setHealth(1000); stand(p, b.in().position().add(d.normalize().scale(3)), 180); run(b, 52); check(b.stunned() && p.getHealth() == 1000, "the beam went past the hole: " + p.getHealth());
        run(b, 135); b.begin(Boss.NONE); home(p, at, 9); b.holes(w, p); Vec3 out = b.out().position(); stand(p, b.in().position(), 180); b.always(w); check(p.position().distanceTo(out) < 1.6 && b.ahead(p), "nobody comes out: " + p.position() + ", hole at " + out); check(near((float) took(w, b, p), 13), "he objects to that too"); kill(w, at, b, p, "technicality", "exhibit_a", "loose_ends", "bent_glass");
    }
    private static void odd(ServerLevel w, BlockPos at, ServerPlayer p) {
        p.setXRot(0); Mob m = dummy(w, p.position().add(0, 0, -2)), by = dummy(w, p.position().add(3, 0, -3)); check(use(p, w, "lights_off") && m.hasEffect(MobEffects.BLINDNESS) && p.hasEffect(MobEffects.NIGHT_VISION), "the lights are on"); DeepOddGear.claim(p, w, m, true); check(m.getHealth() == 400, "it is noon"); Vec3 was = m.position(); m.setPos(was.x, w.getMinY() + 9, was.z); DeepOddGear.claim(p, w, m, true); check(m.getHealth() < 400, "nothing claimed"); m.setPos(was); check(use(p, w, "lightbulb_moment") && by.hasEffect(MobEffects.GLOWING), "no idea"); m.setHealth(400);
        check(use(p, w, "not_today"), "come in"); p.setHealth(1000); p.damageCooldownTime = 0; p.hurtServer(w, w.damageSources().mobAttack(m), 20); double shut = 1000 - p.getHealth(); turns(61); p.setHealth(1000); p.damageCooldownTime = 0; p.hurtServer(w, w.damageSources().mobAttack(m), 20); double open = 1000 - p.getHealth(); check(near((float) (shut / open), .4f) && m.getDeltaMovement().z < 0, "the door let through " + shut + " of " + open);
        for (int i = 1; i <= 3; i++) { check(m.getHealth() == 400, "knock " + i); DeepOddGear.prize(p, w, m, true); } check(m.getHealth() < 400, "nobody opens"); m.setHealth(400);
        check(!use(p, w, "back_door"), "a door in the open"); for (int x = -2; x <= 2; x++) for (int y = 0; y < 3; y++) w.setBlock(BlockPos.containing(p.position()).offset(x, y, -5), Blocks.STONE.defaultBlockState(), Block.UPDATE_CLIENTS); m.discard(); by.discard(); home(p, at, 2); double z = p.getZ(); check(use(p, w, "back_door") && p.getZ() < z - 2.5, "the wall is a wall: " + p.getZ() + " from " + z); for (BlockPos q : BlockPos.betweenClosed(at.offset(-5, 0, -8), at.offset(5, 3, 8))) w.setBlock(q, Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS);
        home(p, at, 5); m = dummy(w, p.position().add(0, 0, -6)); by = dummy(w, p.position().add(3, 0, -3)); check(use(p, w, "animal_magnetism"), "nobody likes you"); turns(3); check(m.getDeltaMovement().z > 0, "it stays"); turns(12); m.setHealth(400); DeepOddGear.poles(p, w, m, true); check(m.getHealth() == 400 && m.getDeltaMovement().z > 0, "not in"); DeepOddGear.poles(p, w, m, true); check(m.getHealth() < 400, "not out"); new ItemStack(item("iron_rations")).finishUsingItem(w, p); check(p.hasEffect(MobEffects.HASTE), "no iron"); p.removeAllEffects();
        check(use(p, w, "wax_on_wax_off") && by.hasEffect(MobEffects.SLOWNESS) && p.hasEffect(MobEffects.FIRE_RESISTANCE), "no wax"); m.setPos(p.position().add(0, 0, -2)); m.setHealth(400); for (int i = 1; i <= 4; i++) { check(m.getHealth() == 400, "line " + i); DeepOddGear.prose(p, w, m, true); } check(m.getHealth() < 400 && by.getHealth() < 400, "nobody listens: " + m.getHealth() + ", " + by.getHealth()); check(use(p, w, "midnight_oil") && p.hasEffect(MobEffects.SPEED), "the oil is out");
        home(p, at, 5); by.setHealth(400); m.setHealth(400); m.setPos(p.position().add(0, 0, -4)); m.clearFire(); by.clearFire(); double y = m.getY(); check(use(p, w, "technicality") && m.getY() > y + 3, "the floor holds"); turns(12); check(m.getHealth() < 400, "a soft floor"); m.setHealth(400); DeepOddGear.cross(p, w, m, true); DeepOddGear.cross(p, w, by, true); check(m.getHealth() < 400 && by.getHealth() == 400, "the witness slept: " + m.getHealth() + ", " + by.getHealth()); m.discard(); by.discard(); z = p.getZ(); p.addEffect(new net.minecraft.world.effect.MobEffectInstance(MobEffects.SLOWNESS, 200)); check(use(p, w, "escape_clause") && p.getZ() > z + 6 && p.hasEffect(MobEffects.INVISIBILITY) && !p.hasEffect(MobEffects.SLOWNESS), "no way out"); p.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY); p.removeAllEffects();
    }
}
