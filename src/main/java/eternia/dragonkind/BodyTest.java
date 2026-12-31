package eternia.dragonkind;

import eternia.combat.Anatomy;
import eternia.model.Assets;
import eternia.model.GeoModel;
import java.util.List;
import java.util.stream.Collectors;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.level.storage.TagValueInput;
import net.minecraft.world.level.storage.TagValueOutput;

/** Launch test for dragon builds: art for every species and build, stats, saving, and what the young inherit. */
public final class BodyTest {
    private BodyTest() {}

    private static void check(boolean ok, String what) { if (!ok) throw new IllegalStateException(what); }

    private static List<String> skeleton(GeoModel m) { return m.bones.stream().map(b -> b.name() + "<" + b.parent()).toList(); }

    private static void resetCooldown(InfernoDragon d) { for (int i = 0; i < 12; i++) d.baseTick(); }

    private static boolean exists(String path) { return BodyTest.class.getResource("/assets/eternia/" + path) != null; }

    private static InfernoDragon make(ServerLevel w, String species, Body body) {
        InfernoDragon d = Dragonkind.INFERNO.get().create(w, EntitySpawnReason.COMMAND);
        if (body != null) d.setBody(body);
        d.configure(Profiles.live.get(species), 2);
        return d;
    }

    /** Saves a dragon and loads it into a new one. forget: drop the build first, like a save from before builds. */
    private static InfernoDragon reload(ServerLevel w, InfernoDragon d, boolean forget) {
        var out = TagValueOutput.createWithContext(ProblemReporter.DISCARDING, w.registryAccess());
        d.addAdditionalSaveData(out);
        CompoundTag tag = out.buildResult();
        check(tag.getCompoundOrEmpty("Dragonkind").contains("DKBody"), "build not saved");
        if (forget) tag.getCompoundOrEmpty("Dragonkind").remove("DKBody");
        InfernoDragon copy = Dragonkind.INFERNO.get().create(w, EntitySpawnReason.COMMAND);
        copy.readAdditionalSaveData(TagValueInput.create(ProblemReporter.DISCARDING, w.registryAccess(), tag));
        return copy;
    }

    public static String test(ServerLevel w) {
        try {
            var bones = skeleton(Assets.model("eternia", DragonArt.PLACEHOLDER));
            for (String species : Profiles.SPECIES) for (Body b : Body.values()) {
                InfernoDragon d = make(w, species, b);
                String look = species + " " + b.key();
                check(!d.modelName().equals(DragonArt.PLACEHOLDER), look + " has no model of its own");
                check(skeleton(Assets.model(d.modelNamespace(), d.modelName())).equals(bones), look + " skeleton differs, so moves would break");
                check(exists(d.texturePath()) && exists(d.glowPath()), look + " texture missing");
                for (var zone : Anatomy.Zone.values())
                    check(zone == Anatomy.Zone.NONE || zone == Anatomy.Zone.CRYSTAL || Anatomy.centre(d.modelNamespace(), d.modelName(), zone) != null, look + " cannot be hit in the " + zone);
            }
            check(DragonArt.model("my_custom_dragon", Body.TANK).equals(DragonArt.PLACEHOLDER) && DragonArt.glow("my_custom_dragon", Body.TANK) == null, "custom species lost the placeholder");

            InfernoDragon tank = make(w, "water", Body.TANK), blitzer = make(w, "water", Body.BLITZER), reaver = make(w, "water", Body.REAVER), power = make(w, "water", Body.POWERHOUSE);
            float[] lost = new float[4];
            var foe = net.minecraft.world.entity.EntityTypes.HUSK.create(w, EntitySpawnReason.COMMAND);
            for (int n = 0; n < 4; n++) {
                InfernoDragon d = List.of(tank, blitzer, reaver, power).get(n);
                var blow = w.damageSources().mobAttack(foe);
                // The same blow lands on different body parts of each build; take that out so only toughness is left.
                float part = d.anatomy().of(Anatomy.zoneOf(d, d.modelNamespace(), d.modelName(), d.getScale(), blow));
                float before = d.getHealth();
                d.hurtServer(w, blow, 60f / part);
                lost[n] = before - d.getHealth();
            }
            check(lost[0] > 0 && lost[0] < lost[3] && lost[3] < lost[2] && lost[2] < lost[1], "toughness order " + java.util.Arrays.toString(lost));
            check(blitzer.getAttributeValue(Attributes.FLYING_SPEED) > power.getAttributeValue(Attributes.FLYING_SPEED) && tank.getAttributeValue(Attributes.FLYING_SPEED) < reaver.getAttributeValue(Attributes.FLYING_SPEED), "speed order");
            check(reaver.getAttributeValue(Attributes.ATTACK_DAMAGE) > power.getAttributeValue(Attributes.ATTACK_DAMAGE) && power.getAttributeValue(Attributes.ATTACK_DAMAGE) > tank.getAttributeValue(Attributes.ATTACK_DAMAGE), "attack order");
            check(power.getScale() > tank.getScale() && tank.getScale() > reaver.getScale() && reaver.getScale() > blitzer.getScale(), "size order");
            check(power.getBbHeight() > reaver.getBbHeight() && blitzer.getBbWidth() < tank.getBbWidth(), "hitboxes do not follow the build");

            // Health really grows with age, past Minecraft's usual 1,024, and a wound survives growing up and reloading.
            StringBuilder ages = new StringBuilder();
            InfernoDragon grow = make(w, "inferno", Body.REAVER);
            float last = 0;
            for (int age = 0; age < 5; age++) {
                var stage = Profiles.live.get("inferno").stages().get(age);
                grow.configure(Profiles.live.get("inferno"), age);
                check(grow.getMaxHealth() > last && Math.abs(grow.getMaxHealth() - stage.hp() * grow.life.vigor()) < 1, "age " + age + " has " + grow.getMaxHealth() + " health, not " + stage.hp());
                last = grow.getMaxHealth();
                grow.setHealth(last);
                resetCooldown(grow);
                // One strong dragon weapon cast to a body part that counts in full.
                grow.hurtServer(w, w.damageSources().mobAttack(foe), 480f / grow.anatomy().of(Anatomy.zoneOf(grow, grow.modelNamespace(), grow.modelName(), grow.getScale(), w.damageSources().mobAttack(foe))));
                float dealt = last - grow.getHealth();
                check(dealt > 0 && dealt < last, "a strong cast did " + dealt + " at age " + age);
                ages.append(String.format("%.0f health = %.0f casts; ", last, last / dealt));
            }
            // A dragon saved while the old limit held: full health then is full health now.
            var out = TagValueOutput.createWithContext(ProblemReporter.DISCARDING, w.registryAccess());
            grow.setHealth(grow.getMaxHealth());
            grow.maintainExistence();
            grow.saveWithoutId(out);
            CompoundTag capped = out.buildResult();
            check(capped.getCompoundOrEmpty("Dragonkind").contains("DKHealthFraction"), "health share not saved");
            capped.putFloat("Health", 1024f);
            InfernoDragon woken = Dragonkind.INFERNO.get().create(w, EntitySpawnReason.COMMAND);
            woken.load(TagValueInput.create(ProblemReporter.DISCARDING, w.registryAccess(), capped));
            woken.setNoAi(true);
            woken.aiStep();
            check(woken.getHealth() > last * .99f, "an old full-health dragon woke with " + woken.getHealth() + " of " + woken.getMaxHealth());

            for (InfernoDragon d : List.of(tank, blitzer, reaver, power)) check(reload(w, d, false).body() == d.body(), d.body() + " changed after loading");
            InfernoDragon old = reload(w, tank, true);
            old.configure(Profiles.live.get("water"), 2);
            check(reload(w, old, false).body() == old.body(), "an older dragon keeps changing its build");

            int[] seen = new int[Body.values().length];
            for (int i = 0; i < 2000; i++) seen[Body.roll(w.getRandom()).ordinal()]++;
            check(seen[Body.POWERHOUSE.ordinal()] > 100 && seen[Body.POWERHOUSE.ordinal()] < 320 && seen[Body.TANK.ordinal()] > 300 && seen[Body.TANK.ordinal()] < 520, "odds are off");
            int same = 0, alpha = 0;
            for (int i = 0; i < 2000; i++) {
                if (Body.inherit(w.getRandom(), Body.TANK, Body.TANK) == Body.TANK) same++;
                if (Body.inherit(w.getRandom(), Body.POWERHOUSE, Body.POWERHOUSE) == Body.POWERHOUSE) alpha++;
            }
            check(same > 1500 && alpha < 320, "young don't take after their parents");
            return "dragon builds OK: 60 damage does " + java.util.Arrays.toString(lost) + "; " + ages + Profiles.SPECIES.size() * Body.values().length + " looks; attack/speed/scale " + List.of(tank, blitzer, reaver, power).stream()
                .map(d -> String.format("%s %.0f/%.2f/%.2f", d.body().key(), d.getAttributeValue(Attributes.ATTACK_DAMAGE), d.getAttributeValue(Attributes.FLYING_SPEED), d.getScale())).collect(Collectors.joining(", "));
        } catch (Exception ex) {
            return "dragon builds FAILED " + ex;
        }
    }
}
