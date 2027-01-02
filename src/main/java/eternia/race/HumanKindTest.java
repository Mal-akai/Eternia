package eternia.race;

import eternia.artisans.PlayerPoints;
import eternia.dev.Mock;
import eternia.power.Status;
import eternia.progress.Abilities;
import eternia.progress.Progress;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

/** Launch test: every birth of humankind does what its card says, and every race there is has something it always does and a skill of its own. CI requires "humankind OK". */
public final class HumanKindTest {
    private HumanKindTest() {}
    private static void check(boolean ok, String what) { if (!ok) throw new IllegalStateException(what); }
    private static BlockPos AT = BlockPos.ZERO;

    private static Mob foe(ServerPlayer p, EntityType<? extends Mob> type, double ahead) {
        var m = type.create((ServerLevel) p.level(), net.minecraft.world.entity.EntitySpawnReason.COMMAND);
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
    private static void be(ServerPlayer p, String race) { check(PlaytestRace.become(p, race), "could not become " + race); place(p); }
    private static void hits(ServerPlayer p, String race, String what, double ahead) {
        be(p, race);
        var husk = foe(p, EntityTypes.HUSK, ahead);
        Physiology.act(p, "human/" + what);
        check(husk.getHealth() < 200, race + " missed with " + what);
        husk.discard();
    }
    /** What is left of a blow of 8 from this source. */
    private static float took(ServerPlayer p, net.minecraft.world.damagesource.DamageSource s) { place(p); p.hurtServer((ServerLevel) p.level(), s, 8); return p.getMaxHealth() - p.getHealth(); }

    public static String test(ServerLevel l) {
        ServerPlayer p = null, other = null;
        AT = l.getRespawnData().pos().atY(270);
        for (var b : BlockPos.betweenClosed(AT.offset(-7, 0, -7), AT.offset(7, 0, 7))) l.setBlockAndUpdate(b, Blocks.STONE.defaultBlockState());
        try {
            var wheel = Lineage.wheel("human");
            check(wheel.size() == HumanKind.values().length && wheel.stream().mapToInt(Lineage.Slice::percent).sum() == 100 && wheel.getFirst().name().equals("Human") && wheel.getFirst().percent() == 40, "the wheel of Humankind");
            check(Births.set(l.getServer(), "seer", false) && Lineage.wheel("human").getFirst().percent() == 46 && Births.set(l.getServer(), "seer", true) && !Births.set(l.getServer(), "human", false), "switching a birth off");

            p = Mock.join(l, "foundling", AT.getX() + .5, AT.getY() + 1, AT.getZ() - 2.5);
            PlayerPoints.journal(p).putString("package", "");   // a random birth ability can soften or dodge a blow

            // Everything a player can be: one thing it always does, and one skill that came with it.
            for (String race : PlaytestRace.ALL) {
                be(p, race);
                String own = HumanKind.own(p);
                check(Abilities.ALL.containsKey(own) && PlayerPoints.skills(p).contains(own), race + " has no skill: " + own);
                check(Progress.owned(p).contains(own), race + " cannot use " + own);
                for (String s : PlayerPoints.skills(p)) check(!HumanKind.skill(s) || s.equals(own), race + " kept " + s);
                check(Physiology.intrinsic(own), own + " could be sold");
                check(!Knack.ALL.containsKey(Knack.of(p)) == List.of("lizardfolk", "vampire", "ghoul", "skeleton", "demon").contains(race), race + " has nothing that only it can do: " + Knack.of(p));
            }
            for (var k : DemonKind.values()) check(Abilities.ALL.containsKey(Demon.own(k)) && Physiology.intrinsic(Demon.own(k)), "no skill for " + k);
            for (String kind : new String[] {"human", "demon", "dragon", "beast"}) for (String b : Lineage.births(kind)) {
                String said = Birth.traits(b) + Lineage.demon(b.startsWith("demon") ? b.contains(":") ? b.replace("virtue", "patience").replace("sin", "greed") : "demon:1:" : b) + Lineage.dragon(b) + Lineage.beast(b);
                check(said.contains("**Skill: ") && said.strip().contains("\n"), "nothing to read about " + b + ": " + said);
            }
            for (var k : HumanKind.values()) {
                be(p, k.id());
                check(Birth.as(p).equals(k.id()) && Lineage.species(k.id()).equals("Humankind") && Lineage.slice(k.id()).name().equals(k.title()) && Undeath.kind(p).equals("human"), "name of " + k);
                check(p.getData(RaceLook.TYPE).equals(k == HumanKind.ELF ? "elf" : "") && p.getData(DragonLook.TYPE).stage() == 0, k + " does not look human");
                check(eternia.evolution.Step.race(k.id(), eternia.evolution.Step.When.INFECTED).isPresent() && eternia.evolution.Step.race(k.id(), eternia.evolution.Step.When.HEARTS).isPresent(), k + " cannot turn");
                String wish = PlayerPoints.journal(p).getStringOr("wishSkill", "");
                check(wish.startsWith("wish_") && PlayerPoints.skills(p).contains(wish), k + " got no wish");
            }

            hits(p, "elf", "moonlance", 7); hits(p, "dhampir", "crimson", 4); hits(p, "aasimar", "halo", 3); hits(p, "nullborn", "hush", 4); hits(p, "ghoul", "lunge", 3); hits(p, "skeleton", "bones", 4);

            be(p, "human");
            p.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 200, 0)); p.setHealth(4);
            Physiology.act(p, "human/rage"); check(p.hasEffect(MobEffects.WEAKNESS) && !p.hasEffect(MobEffects.STRENGTH), "somebody else's skill");
            Physiology.act(p, "human/grit"); check(!p.hasEffect(MobEffects.WEAKNESS) && p.getHealth() > 8, "no spirit");

            be(p, "halfling");
            Physiology.act(p, "human/tumble");
            p.hurtServer(l, l.damageSources().generic(), 8);
            check(p.getHealth() == p.getMaxHealth() && p.getDeltaMovement().horizontalDistance() > 1, "a roll that hurts");

            be(p, "dhampir");
            var husk = foe(p, EntityTypes.HUSK, 2); p.setHealth(10); husk.hurtServer(l, p.damageSources().playerAttack(p), 5000);
            check(!husk.isAlive() && p.getHealth() >= 13.5f, "a kill that feeds nobody: " + p.getHealth());

            be(p, "seer");
            husk = foe(p, EntityTypes.HUSK, 5); husk.setTarget(p); p.tickCount = 20; HumanKind.second(p);
            check(husk.hasEffect(MobEffects.GLOWING) && p.getAttribute(eternia.power.Stats.DODGE).getModifier(Physiology.id("race_dodge")).amount() == 8, "a blind seer");
            Physiology.act(p, "human/omen"); check(p.hasEffect(Status.FORESIGHT) && husk.hasEffect(Status.EXPOSED), "no omen"); husk.discard();

            be(p, "berserker");
            p.hurtServer(l, l.damageSources().generic(), 5000);
            check(p.isAlive() && p.getHealth() > 0 && !HumanKind.until(p, "eternia_rage_until"), "a berserker that fell at once");
            Physiology.act(p, "human/rage"); check(p.hasEffect(MobEffects.STRENGTH) && HumanKind.until(p, "eternia_rage_until"), "no rage");

            be(p, "human"); float plain = took(p, l.damageSources().magic());
            be(p, "nullborn"); float nothing = took(p, l.damageSources().magic());
            check(plain > 0 && nothing < plain * .6f && PlayerPoints.manaMax(p) < 20, "magic hurts a nullborn " + nothing + " and a human " + plain);

            be(p, "polymorph");
            husk = foe(p, EntityTypes.HUSK, 4); husk.setTarget(p);
            Physiology.act(p, "human/face");
            check(husk.getTarget() == null && HumanKind.kin(p, husk), "the smell fools nobody");
            husk.setTarget(p); check(husk.getTarget() == null, "its own kind hunts it"); husk.discard();
            other = Mock.join(l, "original", AT.getX() + .5, AT.getY() + 1, AT.getZ() + 1.5);
            PlaytestRace.become(other, "elf");
            other.teleportTo(AT.getX() + .5, AT.getY() + 1, AT.getZ() + 1.5);
            Physiology.act(p, "human/face");
            check(p.getData(Face.TYPE).name().endsWith("original") && p.getDisplayName().getString().contains("original") && p.getData(RaceLook.TYPE).equals("elf"), "a face that is not theirs: " + p.getData(Face.TYPE) + ", called " + p.getDisplayName().getString() + ", looks " + p.getData(RaceLook.TYPE) + "; the other " + other.position() + other.getData(RaceLook.TYPE) + ", me " + p.position());
            Physiology.act(p, "human/face");
            check(Face.on(p) == null && p.getDisplayName().getString().contains("foundling") && p.getData(RaceLook.TYPE).isEmpty(), "a face that stays on");

            be(p, "vampire"); Physiology.act(p, "human/mist"); check(p.hasEffect(MobEffects.INVISIBILITY), "no mist");
            be(p, "hydra");
            husk = foe(p, EntityTypes.HUSK, 3); Physiology.act(p, "heads"); check(husk.getHealth() < 194, "two heads too few: " + husk.getHealth()); husk.discard();
            Rise.test(p);
            Lycan.test(p);
            KnackTest.test(p, other, AT);
            return "humankind OK, " + HumanKind.values().length + " births, and a skill for each of " + PlaytestRace.ALL.size() + " races";
        } catch (RuntimeException e) {
            return "humankind FAILED: " + e.getMessage();
        } finally {
            if (other != null) Mock.leave(other);
            if (p != null) Mock.leave(p);
            for (var b : BlockPos.betweenClosed(AT.offset(-7, 0, -7), AT.offset(7, 0, 7))) l.setBlockAndUpdate(b, Blocks.AIR.defaultBlockState());
        }
    }
}
