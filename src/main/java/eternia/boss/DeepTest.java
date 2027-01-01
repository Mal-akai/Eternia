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

/** Launch test, high above spawn: the five bosses of the deep, the one thing each does that no other does, and what their items do. */
public final class DeepTest {
    private DeepTest() {}
    private static final int R = 24; private static final String[] ALL = {"motherlode", "peekaboo", "hothead", "loan_shark", "deja_vu"};
    private static void check(boolean ok, String what) { if (!ok) throw new IllegalStateException(what); }
    public static String test(ServerLevel w) {
        BlockPos at = w.getRespawnData().pos().atY(230); w.waitForEntities(net.minecraft.world.level.ChunkPos.containing(at), 1); var out = new StringBuilder();
        ServerPlayer p = null; floor(w, at, Blocks.SMOOTH_STONE); clear(w, at);
        try {
            p = Mock.join(w, "deep", at.getX() + .5, at.getY(), at.getZ() + 5.5); p.getAttribute(Attributes.MAX_HEALTH).setBaseValue(1000);
            for (String id : ALL) { clear(w, at); home(p, at, 5); fight(w, at, p, id, out); }
            clear(w, at); home(p, at, 5); mole(w, at, p); clear(w, at); home(p, at, 5); statue(w, at, p); clear(w, at); home(p, at, 5); toad(w, at, p); clear(w, at); home(p, at, 5); shark(w, at, p); clear(w, at); home(p, at, 5); cat(w, at, p);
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
    private static Mob dummy(ServerLevel w, Vec3 at) { Mob m = EntityTypes.HUSK.create(w, EntitySpawnReason.COMMAND); m.setNoAi(true); m.snapTo(at.x, at.y, at.z, 180, 0); m.setYHeadRot(180); w.addFreshEntity(m); m.getAttribute(Attributes.MAX_HEALTH).removeModifiers(); m.getAttribute(Attributes.MAX_HEALTH).setBaseValue(400); m.setHealth(400); return m; }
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
        check(Math.abs(adds(w, p, "turn_around", 1, 0, 180) - 4) < 2 && adds(w, p, "turn_around", 1, 0, 0) < .5, "Turn Around adds " + adds(w, p, "turn_around", 1, 0, 180) + " from behind, " + adds(w, p, "turn_around", 1, 0, 0) + " from ahead");
        check(adds(w, p, "boiling_point", 4, 0, 0) < .5 && adds(w, p, "boiling_point", 5, 0, 0) > 4, "the axe does not boil"); p.setHealth(900); adds(w, p, "interest_rate", 1, 0, 0); check(p.getHealth() == 901, "no interest: " + p.getHealth());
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
}
