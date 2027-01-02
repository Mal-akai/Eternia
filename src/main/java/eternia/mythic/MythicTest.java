package eternia.mythic;

import static eternia.mythic.Mythic.*;

import eternia.power.Status;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.BooleanSupplier;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.projectile.arrow.Arrow;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * Launch test (eternia.dev.Smoke): plays every Mythic skill and all sixty malfunctions against the real server rules,
 * with fixed dice, on a small stone stage that is taken down again. The launch script requires "mythic: passed".
 */
public final class MythicTest {
    private MythicTest() {}

    private static final List<String> WRONG = new ArrayList<>();
    private static int checks;
    private static void check(String what, BooleanSupplier ok) {
        checks++;
        try { if (!ok.getAsBoolean()) WRONG.add(what); }
        catch (Throwable t) { WRONG.add(what + " threw " + t + " at " + (t.getStackTrace().length > 0 ? t.getStackTrace()[0] : "?")); }
    }
    /** Every die shows this, or its highest face. */
    private static void roll(int n) { dice = sides -> Math.min(n, sides); }

    private static ServerPlayer p;
    private static ServerLevel l;
    private static Vec3 home;

    private static void reset() {
        stop();
        clearFlags(p);
        p.closeContainer();
        p.removeAllEffects();
        p.setHealth(p.getMaxHealth());
        p.damageCooldownTime = 0;
        p.setDeltaMovement(Vec3.ZERO);
        p.teleportTo(l, home.x, home.y, home.z, java.util.Set.of(), 0, 0, false);
        p.setOnGround(true);
        p.resetFallDistance();
        charges(p, Strain.CHARGES); strain(p, 0);
        roll(20);
    }
    private static void stop() { dice = sides -> sides; forgetLater(); }

    private static LivingEntity husk(double ahead) {
        var h = EntityTypes.HUSK.create(l, EntitySpawnReason.COMMAND);
        h.snapTo(home.x, home.y, home.z + ahead, 180, 0);
        h.setNoAi(true);
        h.addTag("eternia_mythic_dummy");
        l.addFreshEntity(h);
        h.setItemSlot(net.minecraft.world.entity.EquipmentSlot.HEAD, ItemStack.EMPTY);
        return h;
    }
    private static boolean struck(LivingEntity by, float damage) {
        p.damageCooldownTime = 0;
        float was = p.getHealth();
        p.hurtServer(l, l.damageSources().mobAttack(by), damage);
        return p.getHealth() < was;
    }

    public static String test(ServerPlayer player) {
        if (!WORLD_ORDER_ENABLED) return retiredTest(player);
        WRONG.clear(); checks = 0;
        p = player; l = (ServerLevel) player.level();
        var mode = p.gameMode.getGameModeForPlayer();
        Vec3 back = p.position(); float yaw = p.getYRot(), pitch = p.getXRot(), health = p.getHealth();
        Power heldBefore = held(p);
        var keys = p.getData(eternia.progress.Progress.SLOTTED);
        var bag = new ArrayList<ItemStack>();
        for (int i = 0; i < p.getInventory().getContainerSize(); i++) bag.add(p.getInventory().getItem(i).copy());
        var pocket = p.getData(Pocket.ITEMS);
        // Creation can roll a Mythic, and earlier launch tests cast whatever the player owns: start with nothing used up.
        eternia.artisans.PlayerPoints.journal(p).remove("mythicState");
        Map<BlockPos, BlockState> stage = new HashMap<>();
        BlockPos floor = p.blockPosition().above(25);
        for (int x = -10; x <= 10; x++) for (int z = -10; z <= 10; z++) for (int y = 0; y <= 8; y++) {
            var q = floor.offset(x, y, z);
            stage.put(q, l.getBlockState(q));
            l.setBlock(q, (y == 0 ? Blocks.STONE : Blocks.AIR).defaultBlockState(), Block.UPDATE_CLIENTS);
        }
        home = Vec3.atBottomCenterOf(floor.above());
        try {
            p.setGameMode(GameType.SURVIVAL);
            // The test player is still logging in, and earlier tests moved it between worlds: both make players untouchable.
            p.connection.markClientLoaded(); p.hasChangedDimension(); p.setInvulnerableTime(0);
            p.getInventory().clearContent();
            birth(); rules(); time(); space(); reality(); malfunctions();
        } catch (Throwable t) {
            WRONG.add("the test stopped: " + t + " at " + List.of(t.getStackTrace()).stream().limit(4).toList());
        } finally {
            stop(); randomDice();
            Nonsense.unmake(p);
            stage.forEach((q, s) -> l.setBlock(q, s, Block.UPDATE_CLIENTS));
            for (Entity e : l.getEntitiesOfClass(Entity.class, new AABB(floor).inflate(40), e -> e instanceof ItemEntity || e instanceof Arrow || e.entityTags().contains("eternia_mythic_dummy") || e.hasCustomName() && e.getName().getString().contains("Goose"))) e.discard();
            for (int i = 0; i < bag.size(); i++) p.getInventory().setItem(i, bag.get(i));
            p.setData(Pocket.ITEMS, pocket);
            p.setData(eternia.progress.Progress.SLOTTED, keys);
            clearFlags(p); Malfunctions.land(p); p.closeContainer(); p.removeAllEffects();
            eternia.artisans.PlayerPoints.journal(p).remove("mythicState");
            grant(p, heldBefore);
            p.setGameMode(mode);
            p.teleportTo(l, back.x, back.y, back.z, java.util.Set.of(), yaw, pitch, false);
            p.setHealth(health);
        }
        return "mythic: " + (WRONG.isEmpty() ? "passed" : "FAILED") + " (" + (checks - WRONG.size()) + "/" + checks + " checks)" + (WRONG.isEmpty() ? "" : " " + WRONG);
    }

    /** Launch check for the retired release, including stale saved gifts and all loadouts. */
    private static String retiredTest(ServerPlayer player) {
        var j = eternia.artisans.PlayerPoints.journal(player);
        var before = j.copy();
        var keys = player.getData(eternia.progress.Progress.SLOTTED);
        var pocket = player.getData(Pocket.ITEMS);
        var inv = player.getInventory();
        var inventory = new ArrayList<ItemStack>();
        for (int i = 0; i < inv.getContainerSize(); i++) inventory.add(inv.getItem(i).copy());
        var mode = player.gameMode.getGameModeForPlayer();
        try {
            if (!ALL.isEmpty()) throw new IllegalStateException("Retired powers still registered");
            for (Power power : List.of(Timeline.POWER, Distance.POWER, Nonsense.POWER)) {
                for (Skill skill : power.skills()) {
                    if (eternia.progress.Abilities.ALL.containsKey(skill.id()) || cast(player, skill.id()))
                        throw new IllegalStateException("Retired skill is playable: " + skill.id());
                }
                String first = power.skills().getFirst().id();
                j.putString("mythic", power.id());
                j.putString("gift", first);
                j.putString("offer", power.id());
                j.putInt("offerRoll", j.getIntOr("creationRerolls", 0) + 1);
                player.setData(eternia.progress.Progress.SLOTTED, new ArrayList<>(List.of(first, "dash", first)));
                if (held(player) != null || !eternia.progress.GiftRolls.saved(player).stream().noneMatch(o -> retired(o.id())))
                    throw new IllegalStateException("Retired saved authority remains available");
                retireSaved(player);
                if (j.contains("mythic") || j.contains("gift") || !j.getBooleanOr("worldOrderReplacement", false)
                        || !player.getData(eternia.progress.Progress.SLOTTED).equals(List.of("", "dash", "")))
                    throw new IllegalStateException("Retired gift migration failed");
                grant(player, power);
                if (held(player) != null || j.contains("mythic")) throw new IllegalStateException("Retired grant succeeded");
            }
            player.setGameMode(GameType.SURVIVAL);
            for (int i = 0; i < inv.getContainerSize(); i++) inv.setItem(i, new ItemStack(Items.COBBLESTONE, 64));
            player.setData(Pocket.ITEMS, new ArrayList<>(List.of(new ItemStack(Items.DIAMOND, 3))));
            if (Pocket.recover(player) != 1 || player.getData(Pocket.ITEMS).getFirst().getCount() != 3)
                throw new IllegalStateException("Full inventory lost pocket contents");
            inv.setItem(0, ItemStack.EMPTY);
            if (Pocket.recover(player) != 0 || Pocket.recover(player) != 0 || !inv.getItem(0).is(Items.DIAMOND) || inv.getItem(0).getCount() != 3)
                throw new IllegalStateException("Pocket recovery lost or duplicated items");
            return "mythic: passed (three powers retired, saved skills cleared, pocket recovery safe)";
        } finally {
            player.setGameMode(mode);
            for (int i = 0; i < inventory.size(); i++) inv.setItem(i, inventory.get(i));
            player.setData(Pocket.ITEMS, pocket);
            for (String key : List.copyOf(j.keySet())) j.remove(key);
            j.merge(before);
            player.setData(eternia.progress.Progress.SLOTTED, keys);
            eternia.artisans.PlayerPoints.save(player);
        }
    }

    private static void rules() {
        grant(p, Timeline.POWER);
        String second = "mythic_deja_vu_give_me_a_second", again = "mythic_deja_vu_do_that_again", undo = "mythic_deja_vu_undo";
        reset();
        check("three abilities of twenty malfunctions", () -> ALL.size() == 3 && ALL.values().stream().allMatch(w -> w.malfunctions().size() == 20));
        check("Undo is locked at Rank I", () -> !skills(p).contains(undo) && skills(p).contains(second));
        check("owned skills include the Mythic ones", () -> eternia.progress.Progress.owned(p).contains(second));
        check("another power's skill is refused", () -> !cast(p, "mythic_bullshit_trust_me_bro"));
        check("one charge, one strain, no backlash on 20", () -> cast(p, second) && charges(p) == 3 && strain(p) == 1);
        check("a key press spends a charge, and the cooldown stops a second press", () -> {
            reset(); eternia.progress.Progress.smokePress(p, second); int once = charges(p); eternia.progress.Progress.smokePress(p, second);
            return once == 3 && charges(p) == 3; });
        check("a skill without a target costs nothing", () -> !cast(p, again) && charges(p) == 3);
        // Backlash: a 1 always malfunctions (result 1), and takes 3 strain off.
        check("a 1 is backlash", () -> { reset(); strain(p, 5); roll(1); return cast(p, second) && strain(p) == 3 && p.hasEffect(MobEffects.WEAKNESS); });
        // Overclocking: no charges, 1d6 health, +2 strain, always a malfunction (here 20: the jackpot).
        check("overclocking costs health and always malfunctions", () -> {
            reset(); charges(p, 0); float was = p.getHealth();
            return cast(p, second) && p.getHealth() == was - 6 && charges(p) == 2 && strain(p) == 0; });
        check("a long rest refills", () -> { charges(p, 1); strain(p, 8); longRest(p); return charges(p) == 4 && strain(p) == 0; });
        check("a short rest eases 1d4", () -> { strain(p, 8); roll(3); shortRest(p); return strain(p) == 5; });
        check("ranks unlock skills", () -> {
            reset(); state(p).putInt("uses", Strain.usesFor(3) - 1);
            return !skills(p).contains(undo) && cast(p, second) && rank(p) == 3 && skills(p).contains(undo); });
        check("each ability keeps its own progress", () -> { charges(p, 2); grant(p, Nonsense.POWER); boolean fresh = charges(p) == 4 && rank(p) == 1; grant(p, Timeline.POWER); return fresh && charges(p) == 2 && rank(p) == 3; });
    }

    /** A soul whose creation roll was Mythic is born with it instead of an ability package. */
    private static void birth() {
        var j = eternia.artisans.PlayerPoints.journal(p);
        var before = j.copy();
        check("a Mythic roll becomes the birth ability", () -> {
            grant(p, null);
            j.putBoolean("created", false); j.putString("package", "");
            j.putString("offer", Distance.ID); j.putInt("offerRoll", j.getIntOr("creationRerolls", 0) + 1); eternia.race.Birth.offer(p, "human");
            if (!eternia.creation.Creation.pending(p)) { WRONG.add("(creation was not pending)"); return false; }
            var offer = eternia.progress.Packages.offer(p);
            boolean shown = offer.rarity().equals("Mythic") && offer.preview().contains("Rank III");
            return shown && eternia.creation.Creation.complete(p, 0, "warrior") && held(p) == Distance.POWER
                && eternia.progress.Packages.owned(p) == null && eternia.progress.Progress.owned(p).contains("mythic_personal_space_quick_getaway")
                && !eternia.creation.Creation.pending(p); });
        for (String k : List.copyOf(j.keySet())) j.remove(k);
        j.merge(before);
        eternia.artisans.PlayerPoints.save(p);
    }

    private static void time() {
        String deja = "mythic_deja_vu_deja_vu", again = "mythic_deja_vu_do_that_again", undo = "mythic_deja_vu_undo";
        reset();
        var h = husk(2);
        check("an unreadied hit lands", () -> struck(h, 4));
        if (!WRONG.isEmpty()) WRONG.add("(invulnerable=" + p.isInvulnerable() + "/" + p.getAbilities().invulnerable + ", difficulty=" + l.getDifficulty() + ", changing world=" + p.isChangingDimension() + ")");
        check("Déjà Vu makes a low roll miss, and is paid for then", () -> {
            reset(); if (!cast(p, deja) || charges(p) != 4) return false;
            roll(2); boolean missed = !struck(h, 4); roll(20); flush(p); return missed && charges(p) == 3; });
        check("Déjà Vu lets a natural 20 through", () -> { reset(); cast(p, deja); return struck(h, 4) && charges(p) == 3; });
        check("Do That Again repeats the blow on the same spot", () -> {
            reset(); struck(h, 4); p.setHealth(p.getMaxHealth()); p.damageCooldownTime = 0;
            roll(5);
            if (!cast(p, again) || charges(p) != 2 || !h.hasEffect(Status.PARALYSIS)) return false;
            flush(p); return p.getHealth() < p.getMaxHealth(); });
        check("a stunned creature cannot strike", () -> { Combat.stun(h, 50); return !struck(h, 4); });
        check("a save resists Do That Again", () -> { reset(); h.removeAllEffects(); return cast(p, again) && !h.hasEffect(Status.PARALYSIS); });
        h.discard();
        check("Give Me a Second", () -> { reset(); return cast(p, "mythic_deja_vu_give_me_a_second") && p.hasEffect(MobEffects.SPEED) && p.hasEffect(MobEffects.HASTE) && flagged(p, "unseen"); });
        var h2 = husk(2);
        check("Undo heals a recent wound", () -> { reset(); Combat.forgetWounds(p); struck(h2, 6); float was = p.getHealth(); h2.discard(); return cast(p, undo) && p.getHealth() > was && charges(p) == 2; });
        check("Undo brings back a dropped item", () -> {
            reset(); Combat.forgetWounds(p); p.getInventory().clearContent();
            p.drop(new ItemStack(Items.DIAMOND, 3), false, net.minecraft.util.Prediction.SERVER_ONLY);
            return cast(p, undo) && p.getInventory().countItem(Items.DIAMOND) == 3; });
    }

    private static void space() {
        String at = "mythic_personal_space_";
        grant(p, Distance.POWER);
        reset(); state(p).putInt("uses", Strain.usesFor(3)); save(p);
        check("Physics Is Optional crosses open space", () -> { reset(); return cast(p, at + "physics_is_optional") && p.getZ() > home.z + 4 && charges(p) == 3; });
        check("but never a wall", () -> {
            reset();
            var wall = BlockPos.containing(home).offset(0, 0, 3);
            for (int x = -1; x <= 1; x++) for (int y = 0; y < 4; y++) l.setBlock(wall.offset(x, y, 0), Blocks.STONE.defaultBlockState(), Block.UPDATE_CLIENTS);
            cast(p, at + "physics_is_optional"); double z = p.getZ();
            for (int x = -1; x <= 1; x++) for (int y = 0; y < 4; y++) l.setBlock(wall.offset(x, y, 0), Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS);
            return z < wall.getZ(); });
        var far = husk(6);
        check("Get Over Here pulls a creature", () -> { reset(); far.setDeltaMovement(Vec3.ZERO); roll(5); return cast(p, at + "get_over_here") && far.getDeltaMovement().z < -.2 && charges(p) == 2; });
        far.discard();
        check("Get Over Here fetches an item", () -> {
            reset(); p.getInventory().clearContent();
            var i = new ItemEntity(l, home.x, home.y + 1.4, home.z + 5, new ItemStack(Items.EMERALD, 2)); l.addFreshEntity(i);
            return cast(p, at + "get_over_here") && p.getInventory().countItem(Items.EMERALD) == 2 && !i.isAlive(); });
        var near = husk(1.5);
        check("Personal Space throws back what comes close", () -> {
            reset(); near.setDeltaMovement(Vec3.ZERO); if (!cast(p, at + "personal_space")) return false;
            roll(5); p.tickCount = 2; Distance.tick(p); return near.getDeltaMovement().z > .5 && charges(p) == 3; });
        near.discard();
        check("My Own Little World keeps things and is free", () -> {
            reset(); p.setData(Pocket.ITEMS, new ArrayList<>());
            if (!cast(p, at + "my_own_little_world")) return false;
            p.containerMenu.getSlot(0).set(new ItemStack(Items.GOLD_INGOT, 5)); p.closeContainer();
            cast(p, at + "my_own_little_world"); boolean kept = p.containerMenu.getSlot(0).getItem().getCount() == 5; p.closeContainer();
            return kept && charges(p) == 4 && strain(p) == 0; });
        check("it refuses other containers", () -> !Pocket.allowed(new ItemStack(Items.SHULKER_BOX)) && Pocket.allowed(new ItemStack(Items.STICK)));
        check("Quick Getaway is free, three times a rest at Rank III", () -> {
            reset(); int n = 0; for (int i = 0; i < 6; i++) if (cast(p, at + "quick_getaway")) n++;
            return n == 3 && charges(p) == 4; });
        var archer = husk(5);
        check("Wrong Neighbourhood sends a shot back out at the archer", () -> {
            reset(); if (!cast(p, at + "wrong_neighbourhood")) return false;
            var arrow = new Arrow(l, archer, new ItemStack(Items.ARROW), null); arrow.setPos(p.getX(), p.getY() + 1, p.getZ() + 1);
            float was = p.getHealth(), its = archer.getHealth();
            p.hurtServer(l, l.damageSources().arrow(arrow, archer), 5); flush(p);
            return p.getHealth() == was && archer.getHealth() < its && charges(p) == 2; });
        archer.discard();
    }

    private static void reality() {
        String at = "mythic_bullshit_";
        grant(p, Nonsense.POWER);
        reset(); state(p).putInt("uses", Strain.usesFor(4)); save(p);
        var h = husk(3);
        check("Calling Bullshit rerolls into a miss", () -> { reset(); cast(p, at + "calling_bullshit"); roll(2); boolean missed = !struck(h, 4); roll(20); flush(p); return missed && charges(p) == 3; });
        check("or into a hit", () -> { reset(); cast(p, at + "calling_bullshit"); return struck(h, 4); });
        check("Plot Armour soaks damage", () -> { reset(); cast(p, at + "plot_armour"); boolean hurt = struck(h, 6); flush(p); return !hurt && charges(p) == 2; });
        check("Actually... corrects a creature", () -> { reset(); roll(3); return cast(p, at + "actually") && h.hasEffect(MobEffects.WEAKNESS) && charges(p) == 2; });
        check("two left hands miss", () -> { reset(); Nonsense.correct(p, h, 4); roll(3); return !struck(h, 4); });
        check("paper skin tears and heals", () -> {
            double was = h.getAttributeValue(Attributes.ARMOR); Nonsense.correct(p, h, 1);
            boolean less = h.getAttribute(Attributes.ARMOR).getModifiers().size() > 0; Nonsense.unmake(p); return less && h.getAttributeValue(Attributes.ARMOR) == was; });
        check("Manifestation drops a piano", () -> { reset(); h.damageCooldownTime = 0; float was = h.getHealth(); boolean ok = cast(p, at + "manifestation"); roll(2); flush(p); return ok && h.getHealth() < was; });
        h.discard();
        check("or raises a wall that vanishes with its maker", () -> { reset(); boolean ok = cast(p, at + "manifestation"); int up = Nonsense.dreams(); Nonsense.unmake(p); return ok && up == 15 && Nonsense.dreams() == 0; });
        check("Trust Me Bro opens an iron door", () -> {
            reset();
            var low = BlockPos.containing(home).offset(0, 0, 2);
            var door = Blocks.IRON_DOOR.defaultBlockState();
            var half = net.minecraft.world.level.block.state.properties.BlockStateProperties.DOUBLE_BLOCK_HALF;
            l.setBlock(low, door, Block.UPDATE_CLIENTS);
            l.setBlock(low.above(), door.setValue(half, net.minecraft.world.level.block.state.properties.DoubleBlockHalf.UPPER), Block.UPDATE_CLIENTS);
            boolean ok = cast(p, at + "trust_me_bro"), open = l.getBlockState(low).getValue(net.minecraft.world.level.block.state.properties.BlockStateProperties.OPEN);
            flush(p);
            boolean shut = !l.getBlockState(low).getValue(net.minecraft.world.level.block.state.properties.BlockStateProperties.OPEN);
            l.setBlock(low.above(), Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS); l.setBlock(low, Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS);
            return ok && open && shut; });
        check("Trust Me Bro makes your tool light", () -> { reset(); p.setXRot(-60); p.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, new ItemStack(Items.IRON_PICKAXE)); return cast(p, at + "trust_me_bro") && p.hasEffect(MobEffects.HASTE); });
    }

    /** Every result of every table, run to its end, must leave a living, unaltered player behind. */
    private static void malfunctions() {
        for (Power w : ALL.values()) {
            grant(p, w);
            for (int n = 1; n <= 20; n++) {
                int k = n;
                String what = w.authority() + " " + n + " " + w.malfunctions().get(n - 1).name();
                check(what, () -> {
                    reset(); charges(p, 1); strain(p, 6);
                    p.getInventory().clearContent();
                    p.getInventory().setItem(0, new ItemStack(Items.BREAD, 8)); p.getInventory().setItem(1, new ItemStack(Items.GOLDEN_APPLE));
                    dice = sides -> Math.min(sides, 1 + (k * 7) % 5);
                    double scale = p.getAttributeValue(Attributes.SCALE);
                    Malfunctions.strike(p, w, k);
                    for (int t = 0; t < 8; t++) { p.tickCount = 480 + t; Malfunctions.tick(p); }
                    Malfunctions.garble(p, "What the hell is this shit?");
                    boolean charged = charges(p) == (k == 20 ? 3 : k == 19 ? 2 : 1), strained = strain(p) == (k == 20 ? 0 : 6);
                    clearFlags(p); flush(p); Malfunctions.land(p);
                    return p.isAlive() && charged && strained && !p.isNoGravity() && p.getAttributeValue(Attributes.SCALE) == scale;
                });
                state(p).remove("due"); state(p).remove("fated"); state(p).remove("doubled"); state(p).remove("jetlag"); state(p).remove("debt"); state(p).remove("wrong_pocket");
            }
        }
        grant(p, Nonsense.POWER);
        reset();
        flag(p, "censored", 100);
        check("swears are censored", () -> Malfunctions.garble(p, "that is bullshit, scrap it").equals("that is [BEEP], scrap it"));
        clearFlags(p); flag(p, "chicken", 100);
        check("a chicken cannot cast", () -> !cast(p, "mythic_bullshit_calling_bullshit"));
        clearFlags(p);
    }
}
