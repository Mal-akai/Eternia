package eternia.unique;

import eternia.artisans.PlayerPoints;
import eternia.power.Element;
import eternia.power.Hit;
import eternia.power.Status;
import eternia.progress.Packages;
import eternia.progress.Progress;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.function.BooleanSupplier;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.decoration.Mannequin;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** Launch test: the abilities with rules of their own against real creatures and damage. The launch script requires "uniques: passed". */
public final class UniqueTest {
    private UniqueTest() {}
    private static final List<String> WRONG = new ArrayList<>();
    private static final List<LivingEntity> MADE = new ArrayList<>();
    private static int checks, brightness;
    static ServerPlayer p;
    static ServerLevel l;
    static BlockPos feet;
    static Vec3 home;

    private static final AttributeModifier NO_CHANCE = new AttributeModifier(Identifier.fromNamespaceAndPath("eternia", "test_no_chance"), -1, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL);
    static void check(String what, BooleanSupplier ok) {
        checks++;
        try { clean(); if (!ok.getAsBoolean()) WRONG.add(what); } catch (Throwable t) { WRONG.add(what + " threw " + t + " at " + List.of(t.getStackTrace()).stream().limit(3).toList()); }
    }
    static boolean about(double a, double b) { if (Math.abs(a - b) < 0.05) return true; WRONG.add("(was " + a + ", wanted " + b + ")"); return false; }

    private static void clean() {
        Uniques.leave(p); Bodies.forgetLost(p); Contracts.forgetAll(); Home.forget(p); Mortal.forgetAll(); Mortal.forget(p); Forecast.forgetAll(); Odds.forgetAll(); Laws.forgetAll(); Odds.chance = () -> 0.99;
        for (var e : MADE) e.discard();
        MADE.clear();
        p.removeAllEffects(); p.setShiftKeyDown(false); p.setSprinting(false);
        p.setLastHurtMob(null); p.setLastHurtByMob(null);
        p.teleportTo(l, home.x, home.y, home.z, java.util.Set.of(), 0, 0, false);
        p.setOnGround(true); p.setHealth(p.getMaxHealth()); p.damageCooldownTime = 0;
        brightness = 0;
        Uniques.skipped = 0;
    }
    static void be(String id, int casts) { Packages.choose(p, Packages.ALL.get(id)); PlayerPoints.journal(p).putInt("packageMastery", casts); }
    static <T extends Mob> T mob(EntityType<T> type, double side, double ahead) {
        var m = type.create(l, EntitySpawnReason.COMMAND);
        m.snapTo(home.x + side, home.y, home.z + ahead, 180, 0);
        m.setNoAi(true); m.setOnGround(true);
        for (var slot : EquipmentSlot.values()) m.setItemSlot(slot, ItemStack.EMPTY);
        m.getPersistentData().putInt("eternia_awakened", -1);   // one in a while would join as an elite, too strong for these checks
        l.addFreshEntity(m); MADE.add(m);
        return m;
    }
    static boolean cast(String id, int n) { return Uniques.cast(id + "_" + n, p); }
    static boolean cast(String id, String n) { return Uniques.cast(id + "_" + n, p); }
    static boolean refused(String id, String n) { return !cast(id, n) && Uniques.refused(); }
    static boolean refused(String id, int n) { return !cast(id, n) && Uniques.refused(); }
    static float hit(LivingEntity by, LivingEntity at, float amount) {
        at.damageCooldownTime = 0; float was = at.getHealth();
        if (at instanceof ServerPlayer one) eternia.combat.Clash.fresh(one);   // each blow by itself, not as a burst
        at.hurtServer(l, by instanceof ServerPlayer o ? l.damageSources().playerAttack(o) : l.damageSources().mobAttack(by), amount);
        return was - at.getHealth();
    }
    static void later(int ticks) { Uniques.skipped += ticks; }

    /** Ends whatever the launch script's run through every ability left behind. */
    public static void settle(ServerPlayer player) { Uniques.leave(player); Bodies.forgetLost(player); Contracts.forgetAll(); Home.forget(player); Mortal.forgetAll(); Mortal.forget(player); Forecast.forgetAll(); Odds.forgetAll(); Laws.leave(player); Laws.forgetAll(); }

    public static String test(ServerPlayer player) {
        WRONG.clear(); checks = 0; p = player; l = player.level();
        // A Word's element can make its owner immune to a hit, so every run uses the same Word.
        String word = eternia.artisans.PlayerWord.key(p);
        eternia.artisans.PlayerWord.become(p, "PUSH");
        var journal = PlayerPoints.journal(p); var before = journal.copy();
        var keys = p.getData(Progress.SLOTTED);
        var mode = p.gameMode.getGameModeForPlayer();
        Vec3 back = p.position(); float yaw = p.getYRot(), pitch = p.getXRot(), health = p.getHealth();
        // The launch script opened random satchels before this: a Totem of Undying in hand
        // would save every body meant to die here, and then leave bare fists, which hit harder. A stick does neither.
        var main = p.getMainHandItem(); var off = p.getOffhandItem();
        p.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(net.minecraft.world.item.Items.STICK)); p.setItemSlot(EquipmentSlot.OFFHAND, ItemStack.EMPTY);
        eternia.progress.Might.plain = true;   // these checks are about each skill's own numbers
        var stage = new HashMap<BlockPos, BlockState>();
        BlockPos floor = p.blockPosition().above(25);
        for (int x = -12; x <= 12; x++) for (int z = -12; z <= 12; z++) for (int y = 0; y <= 8; y++) {
            var q = floor.offset(x, y, z);
            stage.put(q, l.getBlockState(q));
            l.setBlock(q, (y == 0 || y == 8 || z == 8 ? Blocks.STONE : Blocks.AIR).defaultBlockState(), Block.UPDATE_CLIENTS);
        }
        feet = floor.above(); home = Vec3.atBottomCenterOf(feet);
        for (var e : l.getEntitiesOfClass(Mob.class, new AABB(feet).inflate(20))) e.discard();
        var light = Shade.light; var sky = Forecast.here(l);
        // The launch script buys a perk with a small critical chance; a chance critical would upset the checks that compare two blows.
        var crit = p.getAttribute(eternia.power.Stats.CRIT_CHANCE);
        crit.addTransientModifier(NO_CHANCE);
        // Points and backgrounds give a small chance to dodge, and a blow that misses upsets the checks that need it to land.
        var dodge = p.getAttribute(eternia.power.Stats.DODGE);
        dodge.addTransientModifier(NO_CHANCE);
        try {
            Shade.light = (w, q) -> brightness;
            p.setGameMode(GameType.SURVIVAL);
            p.connection.markClientLoaded(); p.hasChangedDimension(); p.setInvulnerableTime(0);
            weight(); shade(); bodies(); contracts(); LegendTest.run(); LawTest.run();
            clean();
        } catch (Throwable t) {
            WRONG.add("the test stopped: " + t + " at " + List.of(t.getStackTrace()).stream().limit(4).toList());
        } finally {
            crit.removeModifier(NO_CHANCE); dodge.removeModifier(NO_CHANCE); eternia.progress.Might.plain = false;
            Shade.light = light; Uniques.skipped = 0; Odds.chance = Odds.FAIR; Forecast.outside = net.minecraft.world.level.Level::canSeeSky;
            Forecast.set(l, sky, 6000);
            for (var e : MADE) e.discard();
            MADE.clear();
            stage.forEach((q, s) -> l.setBlock(q, s, Block.UPDATE_CLIENTS));
            for (String k : List.copyOf(journal.keySet())) journal.remove(k);
            journal.merge(before); PlayerPoints.save(p);
            eternia.artisans.PlayerWord.become(p, word);
            p.setData(Progress.SLOTTED, keys);
            p.removeAllEffects(); p.setGameMode(mode);
            p.setItemSlot(EquipmentSlot.MAINHAND, main); p.setItemSlot(EquipmentSlot.OFFHAND, off);
            p.teleportTo(l, back.x, back.y, back.z, java.util.Set.of(), yaw, pitch, false);
            p.setHealth(health);
        }
        return "uniques: " + (WRONG.isEmpty() ? "passed" : "FAILED") + " (" + (checks - WRONG.size()) + "/" + checks + " checks)" + (WRONG.isEmpty() ? "" : " " + WRONG);
    }

    /** Some checks on a stone stage of their own round a player nobody is behind. Returns what was wrong. */
    static List<String> alone(ServerPlayer player, Runnable all) {
        WRONG.clear(); checks = 0; p = player; l = player.level();
        BlockPos floor = p.blockPosition();
        for (BlockPos q : BlockPos.betweenClosed(floor.offset(-14, 0, -14), floor.offset(14, 0, 14))) l.setBlock(q, Blocks.STONE.defaultBlockState(), Block.UPDATE_CLIENTS);
        feet = floor.above(); home = Vec3.atBottomCenterOf(feet);
        eternia.progress.Might.plain = true;
        for (var a : List.of(eternia.power.Stats.CRIT_CHANCE, eternia.power.Stats.DODGE)) p.getAttribute(a).addTransientModifier(NO_CHANCE);
        try { all.run(); clean(); }
        finally {
            eternia.progress.Might.plain = false; Uniques.skipped = 0; Odds.chance = Odds.FAIR;
            for (var a : List.of(eternia.power.Stats.CRIT_CHANCE, eternia.power.Stats.DODGE)) p.getAttribute(a).removeModifier(NO_CHANCE);
            for (BlockPos q : BlockPos.betweenClosed(floor.offset(-14, 0, -14), floor.offset(14, 0, 14))) l.setBlock(q, Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS);
        }
        return List.copyOf(WRONG);
    }

    private static void weight() {
        String id = Weight.ID;
        be(id, 1000);
        check("all four are Unique with five skills, and can be rolled", () -> List.of(Weight.ID, Shade.ID, Bodies.ID, Contracts.ID).stream().allMatch(x -> {
            var pack = Packages.ALL.get(x);
            return pack.rarity().rarity() == eternia.progress.PowerRarity.UNIQUE && pack.skills().size() == 5
                && pack.skills().stream().allMatch(s -> Uniques.is(s.cast())) && eternia.artisans.PlayerWord.rollable(pack.word()); }));
        check("a key press lifts a creature, and a second press lets go", () -> {
            var cow = mob(EntityTypes.COW, 0, 3); PlayerPoints.restoreStamina(p, 1000); p.setGameMode(GameType.CREATIVE);
            Progress.smokePress(p, id + "_1");
            boolean up = cow.hasEffect(Status.WEIGHTLESS) && cow.getAttributeValue(Attributes.GRAVITY) == 0 && p.hasEffect(Status.BURDENED);
            Progress.smokePress(p, id + "_1"); p.setGameMode(GameType.SURVIVAL);
            return up && !cow.hasEffect(Status.WEIGHTLESS) && !p.hasEffect(Status.BURDENED); });
        check("held too long, the weight drops on you", () -> { mob(EntityTypes.COW, 0, 3); cast(id, 1); later(400); Weight.tick(p); return p.getHealth() < p.getMaxHealth() && !Weight.holding(p, Weight.Kind.FLOAT); });
        check("a weightless creature can't be lifted", () -> { mob(EntityTypes.VEX, 0, 3).snapTo(home.x, home.y + 1.2, home.z + 3, 180, 0); return refused(id, 1); });
        check("a golem's weight hurts more than your own", () -> {
            var a = mob(EntityTypes.HUSK, 0, 3); a.getAttribute(Attributes.MAX_HEALTH).setBaseValue(100); a.setHealth(100);
            cast(id, 2); float light = 100 - a.getHealth(); a.setHealth(100); a.damageCooldownTime = 0;
            var golem = mob(EntityTypes.IRON_GOLEM, 4, 3); cast(id, 2); float heavy = 100 - a.getHealth();
            return heavy > light * 2 && light > 0 && a.hasEffect(Status.WEIGHED) && golem.hasEffect(Status.WEIGHTLESS); });
        check("Not Moving needs ground", () -> { boolean ok = cast(id, 3) && p.getAttributeValue(Attributes.KNOCKBACK_RESISTANCE) >= 1; Weight.letGo(p); p.setOnGround(false); return ok && refused(id, 3); });
        check("a wall becomes the floor, and lets you go", () -> {
            boolean ok = cast(id, 4) && p.getAbilities().flying && p.mayFly();
            Weight.letGo(p); return ok && !p.getAbilities().flying && !p.mayFly(); });
        check("Wrong Way Down refuses the floor", () -> { p.setXRot(90); return refused(id, 4); });
        check("Everybody Down pins four, and you", () -> {
            var a = mob(EntityTypes.HUSK, 1, 3); var b = mob(EntityTypes.HUSK, -1, 3); cast(id, 5);
            return a.getAttributeValue(Attributes.MOVEMENT_SPEED) == 0 && b.getAttributeValue(Attributes.MOVEMENT_SPEED) == 0 && p.getAttributeValue(Attributes.MOVEMENT_SPEED) == 0; });
        check("falling never hurts", () -> { p.hurtServer(l, l.damageSources().fall(), 10); return p.getHealth() == p.getMaxHealth(); });
    }

    private static void shade() {
        String id = Shade.ID;
        be(id, 1000);
        check("no darkness, nothing to spread", () -> { brightness = 15; return refused(id, 1); });
        check("spread darkness covers a lamp without changing it, and dazzles later", () -> {
            var lamp = feet.offset(2, 0, 2); l.setBlock(lamp, Blocks.TORCH.defaultBlockState(), Block.UPDATE_CLIENTS);
            boolean ok = cast(id, 1); brightness = 15;
            boolean hides = Shade.dark(l, BlockPos.containing(p.getEyePosition().add(0, 0, 6))), same = l.getBlockState(lamp).is(Blocks.TORCH);
            later(600); Shade.tick(l.getServer());
            boolean lifted = !Shade.dark(p) && Shade.dazzle(p);
            l.setBlock(lamp, Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS);
            return ok && hides && same && lifted && p.hasEffect(MobEffects.BLINDNESS); });
        check("a creature in the dark forgets you, one in the light doesn't", () -> {
            var h = mob(EntityTypes.HUSK, 0, 3); h.setTarget(p); boolean hunted = h.getTarget() == p;
            brightness = 15; boolean no = refused(id, 2); brightness = 0; cast(id, 2); h.setTarget(p); boolean forgot = h.getTarget() == null;
            later(400); h.setTarget(p); return hunted && no && forgot && h.getTarget() == p; });
        check("a chest is hidden until light reaches it", () -> {
            var q = feet.offset(0, 1, 3); l.setBlock(q, Blocks.CHEST.defaultBlockState(), Block.UPDATE_CLIENTS);
            boolean ok = cast(id, 3) && Shade.secrets() == 1; brightness = 15; Shade.tick(l.getServer());
            l.setBlock(q, Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS); return ok && Shade.secrets() == 0; });
        check("you travel in a shadow until you step out", () -> {
            var cow = mob(EntityTypes.COW, 0, 3); var h = mob(EntityTypes.HUSK, 3, 3); h.setTarget(p);
            boolean in = cast(id, 4) && p.getVehicle() == cow && Shade.hidden(p) && h.getTarget() == null; h.setTarget(p); boolean unseen = h.getTarget() == null;
            return in && unseen && Uniques.again(p, id + "_4") && p.getVehicle() == null && !Shade.hidden(p); });
        check("light throws you out of the shadow", () -> { mob(EntityTypes.COW, 0, 3); cast(id, 4); brightness = 15; Shade.tick(l.getServer()); boolean out = !Shade.hidden(p) && !p.isPassenger(); p.teleportTo(l, home.x, home.y, home.z, java.util.Set.of(), 0, 0, false); return out && refused(id, 4); });
        check("a decoy draws attackers, and leaves no drops", () -> {
            var h = mob(EntityTypes.HUSK, 0, 3); h.setTarget(p); cast(id, 5);
            boolean drawn = h.getTarget() instanceof Mannequin; if (!drawn) return false;
            var d = h.getTarget(); d.hurtServer(l, l.damageSources().mobAttack(h), 500);
            return d.isRemoved() && !Doubles.is(d) && !Shade.hidden(p); });
        check("striking gives you away", () -> { var h = mob(EntityTypes.HUSK, 0, 3); cast(id, 5); hit(p, h, 1); return !Shade.hidden(p); });
        check("light ends hiding and hurts more", () -> {
            cast(id, 5); var s = l.damageSources().magic(); Hit.of(s).element(Element.LIGHT); p.hurtServer(l, s, 4); float bright = p.getMaxHealth() - p.getHealth();
            boolean seen = !Shade.hidden(p); p.setHealth(p.getMaxHealth()); p.damageCooldownTime = 0;
            var t = l.damageSources().magic(); Hit.of(t).element(Element.FIRE); p.hurtServer(l, t, 4); return seen && bright > p.getMaxHealth() - p.getHealth(); });
    }

    private static void bodies() {
        String id = Bodies.ID;
        be(id, 0);
        check("two bodies share your health, and merging adds none", () -> {
            float max = p.getMaxHealth(); double strong = p.getAttributeValue(Attributes.ATTACK_DAMAGE); p.setHealth(max - 4);
            boolean ok = cast(id, 1) && Bodies.others(p).size() == 1; var b = Bodies.others(p).get(0);
            boolean shared = about(p.getHealth() + b.getHealth(), max - 4) && about(p.getMaxHealth(), max / 2) && about(p.getAttributeValue(Attributes.ATTACK_DAMAGE), strong / 2);
            boolean slow = Bodies.recharge(p) == 1.5 && refused(id, 1);
            return ok && shared && slow && cast(id, 5) && about(p.getHealth(), max - 4) && about(p.getMaxHealth(), max) && b.isRemoved() && Bodies.recharge(p) == 1; });
        check("three bodies from level 50", () -> { be(id, 1000); cast(id, 1); return Bodies.others(p).size() == 2; });
        be(id, 0);
        check("swapping trades places and wounds", () -> {
            cast(id, 1); var b = Bodies.others(p).get(0); var there = b.position(); var here = p.position(); b.setHealth(3); float mine = p.getHealth(); cast(id, 2);
            return p.position().distanceTo(there) < 0.1 && b.position().distanceTo(here) < 0.1 && about(p.getHealth(), 3) && about(b.getHealth(), mine); });
        check("another body takes the blow", () -> {
            cast(id, 1); var b = Bodies.others(p).get(0); var h = mob(EntityTypes.HUSK, 0, 3); float mine = p.getHealth(), its = b.getHealth(); cast(id, 3);
            hit(h, p, 3); return p.getHealth() == mine && b.getHealth() < its && hit(h, p, 3) > 0; });
        check("a dead body keeps its share until you sleep", () -> {
            float max = p.getMaxHealth(); cast(id, 1); var b = Bodies.others(p).get(0); b.damageCooldownTime = 0; b.hurtServer(l, l.damageSources().generic(), 500);
            boolean less = Bodies.others(p).isEmpty() && about(p.getMaxHealth(), max / 2) && about(Bodies.lost(p), 0.5); Bodies.forgetLost(p); return less && about(p.getMaxHealth(), max); });
        check("when the body you are in dies, you go on in the other", () -> {
            float max = p.getMaxHealth(); cast(id, 1); hit(mob(EntityTypes.HUSK, 0, 3), p, 500);
            return p.isAlive() && p.getHealth() > 0 && Bodies.others(p).isEmpty() && about(p.getMaxHealth(), max / 2); });
        check("a pile-on is worth one whole you, split or not", () -> {
            be(id, 1000); var a = mob(EntityTypes.HUSK, 0, 4); a.getAttribute(Attributes.MAX_HEALTH).setBaseValue(200); a.getAttribute(Attributes.ARMOR).setBaseValue(0); a.setHealth(200);
            double strong = eternia.progress.Might.blade(p); boolean alone = refused(id, 4); cast(id, 1); cast(id, 4); float dealt = 200 - a.getHealth();
            return alone && dealt >= strong + 5.9 && dealt <= (strong + 6) * 1.6; });
        check("you can't hurt your own body", () -> { cast(id, 1); return hit(p, Bodies.others(p).get(0), 5) == 0; });
        check("a body walks up to your foe and strikes", () -> {
            cast(id, 1); var b = Bodies.others(p).get(0); var h = mob(EntityTypes.HUSK, 0, 3); p.setLastHurtMob(h); h.damageCooldownTime = 0; float was = h.getHealth();
            b.snapTo(home.x, home.y, home.z + 2, 0, 0); later(40); Bodies.tick(); boolean struck = h.getHealth() < was;
            b.snapTo(home.x - 6, home.y, home.z - 6, 0, 0); Bodies.tick(); return struck && b.zza > 0; });
    }

    private static void contracts() {
        String id = Contracts.ID;
        be(id, 1000);
        check("no signature, no deal; attacking signs", () -> {
            var h = mob(EntityTypes.HUSK, 0, 3); cast(id, 1); boolean offered = !Contracts.dealt(h, Contracts.Kind.TRUCE);
            hit(h, p, 1); return offered && Contracts.dealt(h, Contracts.Kind.TRUCE); });
        check("a foe that breaks a truce pays, then again if you press in time", () -> {
            var h = mob(EntityTypes.HUSK, 0, 3); hit(h, p, 1); cast(id, 1); later(1); hit(h, p, 1); float once = h.getHealth();
            boolean paid = once < h.getMaxHealth() && !Contracts.dealt(h, Contracts.Kind.TRUCE); h.damageCooldownTime = 0;
            return paid && cast(id, 5) && h.getHealth() < once && refused(id, 5); });
        check("a punishment not chosen in time is gone", () -> { var h = mob(EntityTypes.HUSK, 0, 3); hit(h, p, 1); cast(id, 1); later(1); hit(h, p, 1); later(200); return refused(id, 5); });
        check("breaking your own deal costs double and silences you", () -> {
            var h = mob(EntityTypes.HUSK, 0, 3); hit(h, p, 1); cast(id, 1); later(1); p.setHealth(p.getMaxHealth()); hit(p, h, 1);
            return p.getMaxHealth() - p.getHealth() >= 3.8 && refused(id, 1); });   // 4, less the little a free soul wards off
        check("the ban binds you too", () -> {
            var h = mob(EntityTypes.HUSK, 0, 3); hit(h, p, 1); cast(id, 2); Contracts.tick(); boolean on = Contracts.dealt(h, Contracts.Kind.BAN);
            later(40); p.setSprinting(true); Contracts.tick(); return on && !Contracts.dealt(h, Contracts.Kind.BAN) && refused(id, 2); });
        check("sneaking changes the ban, and a healing ban stops healing", () -> {
            p.setShiftKeyDown(true); Uniques.again(p, id + "_2"); Uniques.again(p, id + "_2"); p.setShiftKeyDown(false);
            var h = mob(EntityTypes.HUSK, 0, 3); hit(h, p, 1); h.setHealth(5); cast(id, 2); h.heal(5);
            return Contracts.ban(p) == Contracts.Ban.HEALING && h.getHealth() <= 5 && !Contracts.dealt(h, Contracts.Kind.BAN); });
        check("a pet shares wounds and healing", () -> {
            p.setXRot(25); var wolf = mob(EntityTypes.WOLF, 0, 2); wolf.tame(p); wolf.setHealth(wolf.getMaxHealth()); float its = wolf.getHealth(); cast(id, 3);
            hit(mob(EntityTypes.HUSK, 3, 3), p, 6); float mine = p.getMaxHealth() - p.getHealth(), shared = its - wolf.getHealth();
            return Contracts.dealt(wolf, Contracts.Kind.PARTNERS) && shared > 0 && mine > 0 && mine <= 3.1; });
        check("outsiders barely hurt a duellist", () -> {
            var h = mob(EntityTypes.HUSK, 0, 3); var other = mob(EntityTypes.HUSK, 3, 3); float full = hit(other, p, 5); hit(h, p, 1); cast(id, 4); p.setHealth(p.getMaxHealth());
            return Contracts.dealt(h, Contracts.Kind.DUEL) && hit(other, p, 5) < full * 0.4; });
        check("an old character of these Words has the new ability and keeps the old skill", () -> {
            PlayerPoints.journal(p).putString("package", "ability_pull_anchor_hook");
            return Packages.owned(p).id().equals(Weight.ID) && Packages.skills(p).contains("ability_pull_anchor_hook_hooked_grasp") && Packages.skills(p).contains(Weight.ID + "_1"); });
    }
}
