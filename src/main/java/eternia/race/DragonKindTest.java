package eternia.race;

import eternia.artisans.PlayerPoints;
import eternia.dev.Mock;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.level.block.Blocks;

/** Launch test: the chances of births always add up, and every Dragonkind birth has its body, its skills and its weakness. CI requires "dragonkind OK". */
public final class DragonKindTest {
    private DragonKindTest() {}
    private static void check(boolean ok, String what) { if (!ok) throw new IllegalStateException(what); }
    private static BlockPos AT = BlockPos.ZERO;

    private static void chances() {
        var all = new java.util.ArrayList<Births.Birth>();
        for (var k : DragonKind.values()) all.add(new Births.Birth(k == DragonKind.PLAIN ? "half-dragon" : k.id(), k.title, k.weight));
        for (int bits = 0; bits < 1 << 8; bits++) {
            var off = new java.util.HashSet<String>();
            for (int i = 0; i < 8; i++) if ((bits >> i & 1) == 1) off.add(all.get(i + 1).id());
            for (var list : List.of(all, all.subList(1, 9))) {   // with a common birth, and without one
                var c = Births.chances(list, off);
                check(c.values().stream().mapToInt(x -> x).sum() == 100 && c.values().stream().noneMatch(x -> x < 1), "chances " + c);
                check(off.size() == 8 || c.keySet().stream().noneMatch(off::contains), "a race that is off: " + c);
                Births.at(c, 99);
            }
        }
        check(Births.at(Births.chances(all, List.of()), 99).equals("basilisk") && Births.at(Births.chances(all, List.of()), 0).equals("half-dragon"), "the ends of the wheel");
    }

    private static Mob foe(ServerPlayer p, double ahead) {
        var m = EntityTypes.HUSK.create((ServerLevel) p.level(), net.minecraft.world.entity.EntitySpawnReason.COMMAND);
        eternia.progress.Awakened.ordinary(m);
        m.snapTo(p.getX(), p.getY(), p.getZ() + ahead, 0, 0);
        m.setNoAi(true);
        m.getAttribute(Attributes.MAX_HEALTH).setBaseValue(200); m.setHealth(200);
        p.level().addFreshEntity(m);
        return m;
    }
    private static void place(ServerPlayer p) {
        p.teleportTo(AT.getX() + .5, AT.getY() + 1, AT.getZ() - 3 + .5);
        p.setYRot(0); p.setYHeadRot(0); p.setXRot(0);
        p.removeAllEffects(); p.damageCooldownTime = 0;
        p.getAttribute(eternia.power.Stats.DODGE).setBaseValue(-100); p.getAttribute(eternia.power.Stats.CRIT_CHANCE).setBaseValue(-100);
        p.setHealth(p.getMaxHealth()); PlayerPoints.fill(p);
    }

    public static String test(ServerLevel l) {
        ServerPlayer p = null;
        AT = l.getRespawnData().pos().atY(280);
        for (var b : BlockPos.betweenClosed(AT.offset(-7, 0, -7), AT.offset(7, 0, 7))) l.setBlockAndUpdate(b, Blocks.STONE.defaultBlockState());
        try {
            chances();
            var server = l.getServer();
            check(Births.set(server, "drake", false) && !Births.chances("dragon").containsKey("drake") && !Lineage.births("dragon").contains("dragon:0:drake")
                && Lineage.wheel("dragon").stream().mapToInt(Lineage.Slice::percent).sum() == 100, "switching a race off");
            check(Births.set(server, "drake", true) && Births.chances("dragon").containsKey("drake") && !Births.set(server, "half-dragon", false), "switching a race on");

            p = Mock.join(l, "hatchling", AT.getX() + .5, AT.getY() + 1, AT.getZ() - 2.5);
            PlayerPoints.journal(p).putString("package", "");   // a random birth ability can soften or dodge a blow
            for (var k : DragonKind.values()) {
                check(PlaytestRace.become(p, k == DragonKind.PLAIN ? "dragon" : k.id()), "could not become " + k);
                var skills = PlayerPoints.skills(p);
                for (String s : Physiology.DRAGON_SKILLS) {
                    check(eternia.progress.Abilities.ALL.containsKey(s), "no skill " + s);
                    check(skills.contains(s) == k.skills.contains(s), k + " and " + s);
                }
                check(p.getData(DragonLook.TYPE).winged() == k.wings && Lineage.species(k.shown()).equals("Dragonkind") && Lineage.subrace(Demon.shown(p)).equals(k.title), "look or name of " + k);
                check(Lineage.slice(k.shown()).name().equals(k.title), "wheel of " + k);
                place(p);
                Physiology.act(p, "wings");
                check(Physiology.wings(p) == k.flies && p.mayFly() == (k == DragonKind.WYVERN || k == DragonKind.LUNG), k + " and flying: " + Physiology.wings(p) + " " + p.mayFly());
                if (Physiology.wings(p)) Physiology.act(p, "wings");
                // What a parent of this kind hands down.
                String blood = Blood.of(p);
                check(Blood.kind(blood) == k && !Blood.element(blood).contains("/"), "blood " + blood);
            }

            PlaytestRace.become(p, "drake"); place(p);
            var husk = foe(p, 2);
            Physiology.act(p, "charge"); DragonKind.tick(p);
            check(husk.getHealth() < 200 && p.getDeltaMovement().z > .5, "the charge missed"); husk.discard();

            PlaytestRace.become(p, "wyvern"); place(p); husk = foe(p, 2);
            Physiology.act(p, "breath");
            Physiology.act(p, "venom");
            check(husk.getHealth() < 200, "the venom tail missed"); husk.discard();

            PlaytestRace.become(p, "serpent"); place(p); husk = foe(p, 5);
            Physiology.act(p, "undertow");
            check(husk.getHealth() < 200 && husk.getDeltaMovement().z < 0, "the undertow pulled nobody"); husk.discard();
            DragonKind.second(p);
            double swim = p.getAttributeValue(Attributes.WATER_MOVEMENT_EFFICIENCY);
            check(swim >= 1, "a slow sea serpent: " + swim);

            PlaytestRace.become(p, "kobold"); place(p);
            check(p.getMaxHealth() < 20 && p.getScale() < .7f, "a big kobold");
            for (int i = 0; i < 5; i++) Physiology.act(p, "snare");
            check(DragonKind.SNARES.get(p.getUUID()).size() == DragonKind.MOST_SNARES, "too many snares");
            p.teleportTo(AT.getX() + 4.5, AT.getY() + 1, AT.getZ() + 4.5);
            husk = foe(p, 0); husk.snapTo(AT.getX() + .5, AT.getY() + 1, AT.getZ() - 2.5);
            p.tickCount = 4; DragonKind.tick(p);
            check(husk.getHealth() < 200 && husk.hasEffect(MobEffects.SLOWNESS) && DragonKind.SNARES.get(p.getUUID()).size() < DragonKind.MOST_SNARES, "the snare caught nobody"); husk.discard();

            PlaytestRace.become(p, "faerie"); place(p); husk = foe(p, 4); husk.setTarget(p);
            Physiology.act(p, "vanish");
            check(p.hasEffect(MobEffects.INVISIBILITY) && husk.getTarget() == null, "the faerie dragon is still seen"); husk.discard();

            PlaytestRace.become(p, "hydra"); place(p);
            p.hurtServer(l, p.damageSources().generic(), 1000);
            check(p.isAlive() && p.getHealth() > 5, "no head grew back");
            p.removeAllEffects(); p.damageCooldownTime = 0; p.setHealth(p.getMaxHealth());
            long lost = PlayerPoints.journal(p).getLongOr("hydraRegrown", -1);
            check(lost >= 0, "the lost head was not written down");

            PlaytestRace.become(p, "lung"); place(p); husk = foe(p, 6);
            Physiology.act(p, "storm");
            check(husk.getHealth() < 200, "no lightning"); husk.discard();

            PlaytestRace.become(p, "basilisk"); place(p); husk = foe(p, 6);
            Physiology.act(p, "gaze");
            check(husk.hasEffect(MobEffects.SLOWNESS) && !p.hasEffect(MobEffects.SLOWNESS), "the stare did nothing"); husk.discard();

            // Turned by hearts: always a plain half-dragon, whatever they were before.
            PlaytestRace.become(p, "dragon");
            check(DragonKind.of(p) == DragonKind.PLAIN && !DragonKind.born(p), "hearts made something else");
            return "dragonkind OK, " + DragonKind.values().length + " births";
        } catch (RuntimeException e) {
            return "dragonkind FAILED: " + e.getMessage();
        } finally {
            if (p != null) Mock.leave(p);
            for (var b : BlockPos.betweenClosed(AT.offset(-7, 0, -7), AT.offset(7, 0, 7))) l.setBlockAndUpdate(b, Blocks.AIR.defaultBlockState());
        }
    }
}
