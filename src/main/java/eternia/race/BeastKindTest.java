package eternia.race;

import eternia.artisans.PlayerPoints;
import eternia.dev.Mock;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

/** Launch test: every Beastkind birth has its body, its skills do what they say, and its weakness is real. CI requires "beastkind OK". */
public final class BeastKindTest {
    private BeastKindTest() {}
    private static void check(boolean ok, String what) { if (!ok) throw new IllegalStateException(what); }
    private static BlockPos AT = BlockPos.ZERO;

    private static Mob foe(ServerPlayer p, double ahead) {
        var m = EntityTypes.HUSK.create((ServerLevel) p.level(), net.minecraft.world.entity.EntitySpawnReason.COMMAND);
        eternia.progress.Awakened.ordinary(m);
        m.snapTo(p.getX(), p.getY(), p.getZ() + ahead, 0, 0);
        m.setNoAi(true); m.setOnGround(true);
        m.getAttribute(Attributes.MAX_HEALTH).setBaseValue(200); m.setHealth(200);
        p.level().addFreshEntity(m);
        return m;
    }
    private static void place(ServerPlayer p) {
        p.teleportTo(AT.getX() + .5, AT.getY() + 1, AT.getZ() - 2.5);
        p.setDeltaMovement(Vec3.ZERO);
        p.setYRot(0); p.setYHeadRot(0); p.setXRot(0);
        p.removeAllEffects(); p.damageCooldownTime = 0;
        p.getAttribute(eternia.power.Stats.DODGE).setBaseValue(-100); p.getAttribute(eternia.power.Stats.CRIT_CHANCE).setBaseValue(-100);
        p.setHealth(p.getMaxHealth()); PlayerPoints.fill(p);
    }
    private static void be(ServerPlayer p, BeastKind k) { check(PlaytestRace.become(p, k.id()), "could not become " + k); BeastKind.second(p); place(p); }
    /** Casts a skill at a husk and wants it hurt. */
    private static void hits(ServerPlayer p, BeastKind k, String what, double ahead, boolean rush) {
        be(p, k);
        var husk = foe(p, ahead);
        Physiology.act(p, "beast/" + what);
        if (rush) BeastKind.tick(p);
        check(husk.getHealth() < 200, k + " missed with " + what);
        husk.discard();
        p.removeAllEffects();
    }

    public static String test(ServerLevel l) {
        ServerPlayer p = null;
        AT = l.getRespawnData().pos().atY(270);
        for (var b : BlockPos.betweenClosed(AT.offset(-7, 0, -7), AT.offset(7, 0, 7))) l.setBlockAndUpdate(b, Blocks.STONE.defaultBlockState());
        try {
            check(Lineage.wheel("beast").size() == BeastKind.values().length && Lineage.wheel("beast").stream().mapToInt(Lineage.Slice::percent).sum() == 100, "the wheel of Beastkind");
            check(Births.set(l.getServer(), "minotaur", false) && Lineage.wheel("beast").size() == BeastKind.values().length - 1 && Births.set(l.getServer(), "minotaur", true), "switching a race off");

            p = Mock.join(l, "cub", AT.getX() + .5, AT.getY() + 1, AT.getZ() - 2.5);
            PlayerPoints.journal(p).putString("package", "");   // a random birth ability can soften or dodge a blow
            for (var k : BeastKind.values()) {
                be(p, k);
                var skills = PlayerPoints.skills(p);
                check(k.skills.size() >= 2 && !k.power.isEmpty() && !k.weakness.isEmpty(), k + " has too little to it");
                for (String s : eternia.progress.Abilities.ALL.keySet()) if (BeastKind.skill(s)) check(skills.contains(s) == k.skills.contains(s), k + " and " + s);
                for (String s : k.skills) check(eternia.progress.Abilities.ALL.containsKey(s), "no skill " + s);
                check(Lineage.species(k.shown()).equals("Beastkind") && Demon.shown(p).equals(k.shown()) && Lineage.subrace(k.shown()).equals(k.title) && Lineage.slice(k.shown()).name().equals(k.title), "name of " + k);
                check(p.getData(RaceLook.TYPE).equals("beast:" + k.id()), "look of " + k + ": " + p.getData(RaceLook.TYPE));
                check(Blood.of(p).equals(k.id()) && Undeath.kind(p).equals("beast") && !Birth.born(p), "blood of " + k);
            }
            // the mirror: a choice out of the list of their own birth, and nothing that is not in it
            be(p, BeastKind.CATFOLK);
            int calico = 5 << Coat.COAT | 2 << Coat.SHAPE | 1;
            RaceLook.choose(p, calico);
            check(p.getData(RaceLook.STYLE) == calico && Blood.of(p).equals("catfolk/5"), "a coat of their own: " + p.getData(RaceLook.STYLE) + " " + Blood.of(p));
            for (int no : new int[] {9 << Coat.COAT, 3 << Coat.SHAPE, 1 << 9, Coat.DEMON, -1}) { RaceLook.choose(p, no); check(p.getData(RaceLook.STYLE) == calico, "a look that cats do not have: " + no); }
            check(Coat.keeps(p, 7) == 0, "a second animal's ears on a cat");
            be(p, BeastKind.RABBITFOLK);
            check(p.getData(RaceLook.STYLE) == 1, "a cat's coat on a rabbit: " + p.getData(RaceLook.STYLE));
            RaceLook.choose(p, 7 << Coat.COAT); check(p.getData(RaceLook.STYLE) == 1, "a coat rabbits do not have");
            be(p, BeastKind.MINOTAUR); RaceLook.choose(p, 1 << Coat.SHAPE); check(p.getData(RaceLook.STYLE) == 1 << Coat.SHAPE, "long horns");

            hits(p, BeastKind.MERFOLK, "wave", 3, false);
            hits(p, BeastKind.CATFOLK, "pounce", 1.5, true);
            hits(p, BeastKind.CATFOLK, "scratch", 2, false);
            hits(p, BeastKind.BEARFOLK, "hug", 2, false);
            hits(p, BeastKind.HAWKFOLK, "dive", 1.5, true);
            hits(p, BeastKind.FOXFOLK, "foxfire", 6, false);
            hits(p, BeastKind.RABBITFOLK, "kick", 2, false);
            hits(p, BeastKind.MINOTAUR, "gore", 1.5, true);
            hits(p, BeastKind.MINOTAUR, "stomp", 3, false);

            be(p, BeastKind.WEREWOLF);
            double blow = p.getAttributeValue(Attributes.ATTACK_DAMAGE); float height = p.getScale();
            Physiology.act(p, "beast/form");
            check(BeastKind.form(p) && p.getAttributeValue(Attributes.ATTACK_DAMAGE) > blow + 3 && p.getScale() > height && p.getData(RaceLook.TYPE).endsWith(":form"), "the beast stayed in");
            check(Physiology.stopped(p, "beast_form") && !BeastKind.form(p) && p.getScale() == height, "the beast stayed out");
            var husk = foe(p, 3);
            Physiology.act(p, "beast/howl");
            check(p.hasEffect(MobEffects.STRENGTH) && husk.hasEffect(MobEffects.WEAKNESS), "a silent howl");
            // Gold against fur: the same blow with iron and with gold, neither counting armour.
            husk.getAttribute(Attributes.ATTACK_DAMAGE).setBaseValue(4);
            float[] took = new float[2];
            for (int i = 0; i < 2; i++) {
                place(p);
                husk.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, new ItemStack(i == 0 ? Items.STICK : Items.GOLDEN_HOE));
                p.hurtServer(l, p.damageSources().mobAttack(husk), 4);
                took[i] = p.getMaxHealth() - p.getHealth();
            }
            check(took[0] > 0 && took[1] > took[0] * 1.5f, "gold does nothing: " + took[0] + " and " + took[1]);
            husk.discard();

            be(p, BeastKind.MERFOLK);
            check(p.getAttributeValue(Attributes.WATER_MOVEMENT_EFFICIENCY) >= 1, "slow merfolk");
            husk = foe(p, 4); husk.setTarget(p);
            Physiology.act(p, "beast/song");
            check(husk.getTarget() == null && husk.getDeltaMovement().z < 0, "nobody heard the song"); husk.discard();
            double quick = p.getAttributeValue(Attributes.MOVEMENT_SPEED);
            Physiology.d(p).putInt("eternia_dry", BeastKind.DRIES); BeastKind.second(p);
            check(p.getAttributeValue(Attributes.MOVEMENT_SPEED) < quick || p.isInWaterOrRain(), "merfolk never dry out");

            be(p, BeastKind.CATFOLK);
            check(p.getAttributeValue(Attributes.FALL_DAMAGE_MULTIPLIER) == 0, "cats that fall badly");

            be(p, BeastKind.BEARFOLK);
            check(p.getMaxHealth() >= 30, "a thin bear: " + p.getMaxHealth());
            p.setHealth(10); Physiology.act(p, "beast/rest"); p.tickCount = 20; BeastKind.second(p);
            check(p.getHealth() > 11, "no rest");

            be(p, BeastKind.HAWKFOLK);
            check(PlayerPoints.skills(p).contains("beast_wings") && !p.mayFly(), "a hawk without wings");
            Physiology.act(p, "beast/wings");
            check(Physiology.wings(p) && p.mayFly() && p.getData(RaceLook.TYPE).endsWith(":form"), "a hawk that can't fly");
            PlaytestRace.become(p, "human"); NaturalWings.tick(p);
            check(!Physiology.wings(p) && !p.mayFly() && p.getData(RaceLook.TYPE).isEmpty(), "a flying human");

            be(p, BeastKind.FOXFOLK);
            husk = foe(p, 5); husk.setTarget(p);
            Physiology.act(p, "beast/decoy");
            check(husk.getTarget() != null && husk.getTarget() != p && p.hasEffect(MobEffects.INVISIBILITY), "nobody fell for the double");
            var twin = husk.getTarget(); husk.discard();
            be(p, BeastKind.RABBITFOLK);
            twin.discard(); BeastKind.tick(p);
            Physiology.act(p, "beast/hop");
            check(p.getDeltaMovement().y > .8 && p.getAttributeValue(Attributes.JUMP_STRENGTH) > .55, "a rabbit that can't jump");

            be(p, BeastKind.MINOTAUR);
            blow = p.getAttributeValue(Attributes.ATTACK_DAMAGE);
            p.setHealth(p.getMaxHealth() * .4f); BeastKind.second(p);
            check(p.getAttributeValue(Attributes.ATTACK_DAMAGE) > blow * 1.15, "a calm minotaur");
            return "beastkind OK, " + BeastKind.values().length + " births";
        } catch (RuntimeException e) {
            return "beastkind FAILED: " + e.getMessage();
        } finally {
            if (p != null) Mock.leave(p);
            for (var b : BlockPos.betweenClosed(AT.offset(-7, 0, -7), AT.offset(7, 0, 7))) l.setBlockAndUpdate(b, Blocks.AIR.defaultBlockState());
        }
    }
}
