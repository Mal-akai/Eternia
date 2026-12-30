package eternia.progress;

import eternia.artisans.PlayerPoints;
import eternia.power.Element;
import eternia.power.Hit;
import eternia.progress.Builds.Energy;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.function.BooleanSupplier;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/** Launch test: batteries and weaknesses against the real damage rules. The launch script requires "builds: passed". */
public final class BuildTest {
    private BuildTest() {}

    private static final List<String> WRONG = new ArrayList<>();
    private static int checks;
    private static ServerPlayer p;
    private static ServerLevel l;

    private static void check(String what, BooleanSupplier ok) {
        checks++;
        try { if (!ok.getAsBoolean()) WRONG.add(what); } catch (Throwable t) { WRONG.add(what + " threw " + t); }
    }
    private static boolean about(String what, double a, double b) {
        if (Math.abs(a - b) < 0.05) return true;
        WRONG.add("(" + what + " was " + a + ", wanted " + b + ")");
        return false;
    }
    /** Your ability is now this Word's first one, empty and freshly rolled. */
    private static Packages.Pack be(String word) {
        var pack = Packages.ALL.values().stream().filter(x -> x.word().equals(word)).findFirst().orElseThrow();
        Packages.choose(p, pack);
        Builds.Tanks.clear(p); PlayerPoints.journal(p).putString("tankOf", pack.rules().battery() ? pack.id() : "");
        Builds.store(p, 0);
        p.setHealth(p.getMaxHealth()); p.damageCooldownTime = 0;
        return pack;
    }
    private static final net.minecraft.world.entity.ai.attributes.AttributeModifier STAND = new net.minecraft.world.entity.ai.attributes.AttributeModifier(
        net.minecraft.resources.Identifier.fromNamespaceAndPath("eternia", "test_stand"), -1000, net.minecraft.world.entity.ai.attributes.AttributeModifier.Operation.ADD_VALUE);
    private static float lost(LivingEntity e, DamageSource s, float amount) {
        e.setHealth(e.getMaxHealth()); e.damageCooldownTime = 0;
        float was = e.getHealth();
        e.hurtServer(l, s, amount);
        return was - e.getHealth();
    }
    private static DamageSource magic(LivingEntity from, Element element) {
        var s = l.damageSources().indirectMagic(from, from);
        Hit.of(s).element(element);
        return s;
    }
    private static void tanks(String energies, boolean mixed) { PlayerPoints.journal(p).putString("tankEnergies", energies); PlayerPoints.journal(p).putBoolean("tankMixed", mixed); }
    /** The least of several equal hits: critical hits are random and only ever add. */
    private static float least(LivingEntity at, float amount) {
        float least = Float.MAX_VALUE;
        for (int i = 0; i < 8; i++) least = Math.min(least, lost(at, p.damageSources().indirectMagic(p, p), amount));
        return least;
    }
    /** What a skill's own hit of {@code amount} takes from this creature, beside the same hit made outside a skill. */
    private static float cast(LivingEntity at, float amount) {
        float plain = least(at, 2);
        var c = Builds.begin(p, Packages.owned(p).skills().get(0).cast());
        try { return c == null ? -1 : least(at, 2) / plain * amount; } finally { Builds.end(); }
    }

    public static String test(ServerPlayer player) {
        WRONG.clear(); checks = 0; p = player; l = player.level();
        // A Word's element can make its owner immune to a hit (water ignores ice), so every run uses the same Word.
        String word = eternia.artisans.PlayerWord.key(p);
        eternia.artisans.PlayerWord.become(p, "REFLECT");
        var journal = PlayerPoints.journal(p);
        var before = journal.copy();
        var mode = p.gameMode.getGameModeForPlayer();
        Vec3 back = p.position(); float yaw = p.getYRot(), pitch = p.getXRot(), health = p.getHealth();
        var stage = new HashMap<BlockPos, BlockState>();
        BlockPos floor = p.blockPosition().above(25);
        for (int x = -8; x <= 8; x++) for (int z = -8; z <= 8; z++) for (int y = 0; y <= 8; y++) {
            var q = floor.offset(x, y, z);
            stage.put(q, l.getBlockState(q));
            l.setBlock(q, (y == 0 || y == 8 ? Blocks.STONE : Blocks.AIR).defaultBlockState(), Block.UPDATE_CLIENTS);
        }
        var foe = EntityTypes.HUSK.create(l, EntitySpawnReason.COMMAND);
        var cow = EntityTypes.COW.create(l, EntitySpawnReason.COMMAND);
        try {
            Vec3 home = Vec3.atBottomCenterOf(floor.above());
            p.setGameMode(GameType.SURVIVAL);
            p.connection.markClientLoaded(); p.hasChangedDimension(); p.setInvulnerableTime(0);
            p.removeAllEffects(); p.clearFire();
            p.teleportTo(l, home.x, home.y, home.z, java.util.Set.of(), 0, 0, false);
            p.setOnGround(true);
            p.getAttribute(eternia.power.Stats.DODGE).addTransientModifier(STAND);   // one dodge in a while upset the checks that need a blow to land
            for (var e : List.of(foe, cow)) { e.setNoAi(true); e.snapTo(home.x + (e == foe ? 0 : 2), home.y, home.z + 3, 180, 0); e.setOnGround(true); l.addFreshEntity(e); }
            for (var slot : net.minecraft.world.entity.EquipmentSlot.values()) foe.setItemSlot(slot, net.minecraft.world.item.ItemStack.EMPTY);
            run(foe, cow, floor.above());
        } catch (Throwable t) {
            WRONG.add("the test stopped: " + t + " at " + List.of(t.getStackTrace()).stream().limit(4).toList());
        } finally {
            Builds.end();
            p.getAttribute(eternia.power.Stats.DODGE).removeModifier(STAND);
            foe.discard(); cow.discard();
            stage.forEach((q, s) -> l.setBlock(q, s, Block.UPDATE_CLIENTS));
            for (String k : List.copyOf(journal.keySet())) journal.remove(k);
            journal.merge(before);
            eternia.artisans.PlayerWord.become(p, word);
            PlayerPoints.save(p);
            p.removeAllEffects(); p.clearFire();
            p.setGameMode(mode);
            p.teleportTo(l, back.x, back.y, back.z, java.util.Set.of(), yaw, pitch, false);
            p.setHealth(health);
        }
        return "builds: " + (WRONG.isEmpty() ? "passed" : "FAILED") + " (" + (checks - WRONG.size()) + "/" + checks + " checks)" + (WRONG.isEmpty() ? "" : " " + WRONG);
    }

    private static boolean about(double a, double b) { return about("it", a, b); }

    private static void run(LivingEntity foe, LivingEntity cow, BlockPos feet) {
        check("every ability has a weakness in words", () -> Packages.ALL.values().stream().noneMatch(x -> x.rules().text().isEmpty()));
        check("nobody makes and stores", () -> Packages.ALL.values().stream().noneMatch(x -> x.rules().energy() != null && x.rules().battery()));
        check("every place and target rule runs", () -> {
            for (var x : Builds.Place.values()) x.at(p);
            for (var x : Builds.Foe.values()) x.is(p, foe);
            return true; });
        check("fire fills a heat battery, ice and light don't", () -> { var heat = be("HEAT").rules();
            return Builds.takes(heat, Energy.FIRE) && !Builds.takes(heat, Energy.ICE) && !Builds.takes(heat, Energy.LIGHT); });
        check("a teammate can't fill Life-Force Absorption", () -> !Builds.takes(be("NOURISH").rules(), Energy.LIFE));

        be("CUSHION");
        check("a blow fills the kinetic battery and hurts a quarter less", () -> {
            Builds.store(p, 100); float full = lost(p, l.damageSources().generic(), 4);
            Builds.store(p, 0); float soaked = lost(p, l.damageSources().generic(), 4);
            return about("health", soaked / full, 0.75) && Builds.store(p) > 0; });
        check("fire doesn't fill it", () -> { Builds.store(p, 0); lost(p, magic(foe, Element.FIRE), 4); return Builds.store(p) == 0; });
        check("your own magic never fills it", () -> { Builds.store(p, 0); lost(p, magic(p, Element.SOUND), 2); return Builds.store(p) == 0; });
        check("it never holds more than its cap", () -> { Builds.store(p, 99); lost(p, l.damageSources().mobAttack(foe), 10); return Builds.store(p) == 100; });
        check("empty is weak, a full quarter is strong", () -> { Builds.store(p, 0); float weak = cast(foe, 5); Builds.store(p, 100); float strong = cast(foe, 5); return about(weak, 3.45) && about(strong, 10); });
        check("partial charge tapers the bonus", () -> { Builds.store(p, 10); return about(cast(foe, 5), 6.322); });
        check("one skill spends a quarter at most", () -> { Builds.store(p, 100); var c = Builds.begin(p, Packages.owned(p).skills().get(0).cast()); Builds.end(); Builds.done(c); return about(Builds.store(p), 75); });
        check("a real key press spends it", () -> {
            mastery(0); PlayerPoints.restoreStamina(p, 1000);
            p.setGameMode(GameType.CREATIVE); Builds.store(p, 80);
            Progress.smokePress(p, Packages.owned(p).skills().get(0).cast());
            p.setGameMode(GameType.SURVIVAL);
            return about(Builds.store(p), 55); });
        check("it leaks", () -> { Builds.store(p, 50); Builds.second(p); return Builds.store(p) < 50; });
        check("changing ability loses the store", () -> { Builds.store(p, 50); Packages.choose(p, Packages.ALL.get("power_kindle")); Builds.second(p); return Builds.store(p) == 0; });
        check("heat fills from a fire nearby", () -> {
            be("HEAT"); l.setBlock(feet.east(2), Blocks.LAVA.defaultBlockState(), Block.UPDATE_CLIENTS);
            Builds.store(p, 10); Builds.second(p); boolean up = Builds.store(p) > 10;
            if (!up) WRONG.add("(store " + Builds.store(p) + ", hot " + Builds.hot(p) + ", wet " + p.isInWaterOrRain() + ", cold " + Builds.Place.COLD.at(p) + ", at " + p.blockPosition() + " feet " + feet + ")");
            l.setBlock(feet.east(2), Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS); return up; });
        check("water drains heat", () -> {
            be("HEAT"); Builds.store(p, 50); l.setBlock(feet, Blocks.WATER.defaultBlockState(), Block.UPDATE_CLIENTS); p.baseTick();
            Builds.second(p); double left = Builds.store(p);
            l.setBlock(feet, Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS); p.baseTick(); return left < 48; });
        check("each soul's Energy Absorption takes three energies of its own", () -> { be("ABSORB"); var mine = Builds.Tanks.accepts(p); return mine.size() == 3 && mine.equals(Builds.Tanks.accepts(p)); });
        check("separate tanks stay apart and keep their element", () -> {
            be("ABSORB"); tanks("FIRE,ICE,LIGHT", false);
            lost(p, magic(foe, Element.FIRE), 2); lost(p, magic(foe, Element.WATER), 2);
            double fire = Builds.Tanks.get(p, Energy.FIRE);
            Builds.Tanks.set(p, Energy.ICE, 500);
            var s = p.damageSources().indirectMagic(p, p);
            Builds.begin(p, Packages.owned(p).skills().get(0).cast()); lost(foe, s, 1); Builds.end();
            return fire > 0 && Builds.Tanks.get(p, Energy.ICE) == 50 && Builds.Tanks.get(p, Energy.LIGHT) == 0 && Hit.read(s).element() == Element.ICE; });
        check("one mixed tank takes them all in, without an element", () -> {
            be("ABSORB"); tanks("FIRE,ICE,LIGHT", true);
            lost(p, magic(foe, Element.FIRE), 2); double one = Builds.store(p); lost(p, magic(foe, Element.ICE), 2);
            var s = p.damageSources().indirectMagic(p, p);
            Builds.begin(p, Packages.owned(p).skills().get(0).cast()); lost(foe, s, 1); Builds.end();
            return one > 0 && Builds.store(p) > one && Hit.read(s).element() == Element.NONE; });
        check("it drinks in the energy around it", () -> {
            be("ABSORB"); tanks("LIGHTNING,ICE,FIRE", false); l.setBlock(feet.east(3), Blocks.REDSTONE_BLOCK.defaultBlockState(), Block.UPDATE_CLIENTS);
            Builds.second(p); l.setBlock(feet.east(3), Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS);
            return about(Builds.Tanks.get(p, Energy.LIGHTNING), 2) && Builds.Tanks.get(p, Energy.FIRE) == 0; });
        check("life comes from the living, not the undead", () -> {
            be("NOURISH"); lost(foe, l.damageSources().playerAttack(p), 4); double undead = Builds.store(p);
            lost(cow, l.damageSources().playerAttack(p), 4); return undead == 0 && Builds.store(p) > 0; });

        check("another skill is untouched by the ability's rules", () -> { be("THUNDER"); return Builds.begin(p, "tao_sight") == null; });
        check("lightning is weak with no source", () -> { be("THUNDER"); return about(cast(foe, 5), 3.45); });
        check("lightning is strong beside a source", () -> {
            l.setBlock(feet.east(3), Blocks.REDSTONE_BLOCK.defaultBlockState(), Block.UPDATE_CLIENTS);
            float hit = cast(foe, 5); l.setBlock(feet.east(3), Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS); return about(hit, 8.625); });
        check("a weakened skill recharges slowly", () -> { var c = Builds.begin(p, Packages.owned(p).skills().get(0).cast()); Builds.end(); return c.slow(); });
        check("bare targets give Defense Bypassing nothing to bypass", () -> { be("PIERCE"); return foe.getArmorValue() == 0 ? about(cast(foe, 5), 3.45) : about(cast(foe, 5), 5.75); });
        check("trajectories need distance", () -> { be("GUIDE"); var was = foe.position(); foe.setPos(was.add(0, 0, -1)); float near = cast(foe, 5); foe.setPos(was.add(0, 0, 2)); float far = cast(foe, 5); foe.setPos(was); return about(near, 3.45) && about(far, 5.75); });
        check("healing is weakened too", () -> { be("RESTORE"); p.setHealth(5); p.igniteForSeconds(5); Builds.begin(p, Packages.owned(p).skills().get(0).cast()); p.heal(5); Builds.end(); p.clearFire(); return about(p.getHealth(), 8.45); });
        check("a price is paid", () -> { be("DISPERSE"); var c = Builds.begin(p, Packages.owned(p).skills().get(0).cast()); Builds.end(); Builds.done(c); return about(p.getHealth(), p.getMaxHealth() - 1); });

        check("every made, controlled or stored ability can evolve to the top", () -> Packages.ALL.values().stream().filter(x -> switch (x.build()) { case EMITTER, CONTROLLER, GENERATOR, MANIPULATOR, BATTERY -> true; default -> false; }).allMatch(x -> {
            var at = x; while (Packages.next(at) != null) at = Packages.next(at);
            return at.passive() != null && at.form() == (x.build() == Packages.Build.EMITTER || x.build() == Packages.Build.CONTROLLER ? 2 : 1)
                && at.skills().stream().allMatch(k -> Abilities.ALL.containsKey(k.cast())); }));
        check("it can't evolve early", () -> { be("SURGE"); mastery(999); return !Packages.evolve(p) && Packages.owned(p).name().equals("Water Emission"); });
        check("Emission becomes Generation, then Embodiment, keeping its skills", () -> {
            be("SURGE"); mastery(1000); var had = Packages.skills(p);
            boolean one = Packages.evolve(p) && Packages.owned(p).name().equals("Water Generation") && Packages.level(p) == 1 && Packages.skills(p).containsAll(had);
            mastery(25); boolean opened = Packages.skills(p).size() == had.size() + 1;
            mastery(1000); boolean two = Packages.evolve(p) && Packages.owned(p).name().equals("Water Embodiment") && Packages.skills(p).size() == had.size() + 2;
            mastery(1000); return one && opened && two && !Packages.evolve(p); });
        check("the Word's passive works", () -> { Passive.second(p); return p.hasEffect(net.minecraft.world.effect.MobEffects.WATER_BREATHING); });
        check("an evolved ability hits harder", () -> { be("PUSH"); float plain = cast(foe, 4); mastery(1000); Packages.evolve(p); return about(cast(foe, 4) / plain, 1.25); });
        check("a battery keeps its energy when it evolves", () -> { be("CUSHION"); Builds.store(p, 60); mastery(1000); Packages.evolve(p); Builds.second(p); return Packages.owned(p).name().equals("Kinetic Vessel") && Builds.store(p) > 55; });
        check("healing is a skill that several abilities teach", () -> Packages.ALL.values().stream().filter(x -> !Packages.SKILLS.contains(x.id())
            && x.skills().stream().anyMatch(k -> k.name().equals("Mending Touch"))).map(Packages.Pack::name).toList().equals(java.util.List.of("Water Manipulation", "Flesh Control")));
        check("a taught skill opens at its level", () -> { Packages.choose(p, Packages.ALL.get("power_flesh_control")); mastery(0); int first = Packages.skills(p).size(); mastery(1000);
            return first == 1 && Packages.skills(p).size() == 10 && Packages.evolve(p) && Packages.owned(p).name().equals("Flesh Manipulation"); });
        check("an older character can evolve too", () -> { Packages.choose(p, Packages.CATALOG.get("ability_kindle_cinderhand")); mastery(1000); return Packages.evolve(p) && Packages.owned(p).name().equals("Fire Embodiment"); });
    }
    private static void mastery(int casts) { PlayerPoints.journal(p).putInt("packageMastery", casts); }
}
