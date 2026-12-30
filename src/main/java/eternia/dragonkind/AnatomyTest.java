package eternia.dragonkind;

import eternia.combat.Anatomy;
import eternia.combat.Anatomy.Zone;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.phys.Vec3;

/** Smoke test for issue #18: arrow to the head vs chest, mirrored wing breaks, grounding, recovery, save/load. */
public final class AnatomyTest {
    private AnatomyTest() {}

    /** For other launch tests: a dragon of this age band (0 Wyrmling to 4 Titan) that only stands there. */
    public static net.minecraft.world.entity.LivingEntity still(ServerLevel w, Vec3 at, int age) {
        var d = spawn(w, at.x, at.y, at.z, "light");
        d.configure(Profiles.live.get("light"), age);
        d.setNoGravity(true); d.setHealth(d.getMaxHealth());
        return d;
    }
    /** For other launch tests: health this player loses to one bite, and to a whole breath, of a fire dragon of this age. */
    public static double[] harm(ServerLevel w, Vec3 at, int age, net.minecraft.world.entity.player.Player p) {
        var d = spawn(w, at.x, at.y, at.z, "inferno");
        d.configure(Profiles.live.get("inferno"), age); d.setNoGravity(true);
        d.getAttribute(eternia.power.Stats.CRIT_CHANCE).setBaseValue(-1000);
        double[] lost = new double[2];
        // Extra health only while measuring, so the player lives through it.
        var spare = new net.minecraft.world.entity.ai.attributes.AttributeModifier(Kit.key("test_spare"), 1000, net.minecraft.world.entity.ai.attributes.AttributeModifier.Operation.ADD_VALUE);
        var max = p.getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.MAX_HEALTH);
        max.addTransientModifier(spare);
        for (int kind = 0; kind < 2; kind++) {
            p.setHealth(p.getMaxHealth()); p.setAbsorptionAmount(0); p.damageCooldownTime = 0;
            d.strike(p, kind == 0 ? .72f : Combat.breath(d.profile.multiplier(), false, 5, d.profile.range()), kind == 1, 0);
            lost[kind] = (p.getMaxHealth() - p.getHealth()) * (kind == 0 ? 1 : 3);   // a breath reaches the same victim three times
        }
        max.removeModifier(spare); d.discard(); p.clearFire(); p.removeAllEffects(); p.setHealth(p.getMaxHealth());
        return lost;
    }
    /** What is wrong with dragon files and dragon gear, or nothing. */
    public static java.util.List<String> balance() {
        var wrong = new java.util.ArrayList<String>();
        for (String id : Profiles.SPECIES) {
            var now = Profiles.defaults().get(id).stages();
            if (!Profiles.current(id, Profiles.retired().get(id)).equals(now)) wrong.add(id + " keeps its old numbers in old worlds");
            var own = new java.util.ArrayList<>(Profiles.retired().get(id)); own.set(0, now.get(0));
            if (!Profiles.current(id, own).equals(own)) wrong.add(id + " loses numbers somebody chose");
        }
        for (var m : Engine.materials) {
            double[] sum = new double[2];
            m.get().components().getOrDefault(net.minecraft.core.component.DataComponents.ATTRIBUTE_MODIFIERS, net.minecraft.world.item.component.ItemAttributeModifiers.EMPTY).modifiers().forEach(e -> {
                if (e.attribute().is(net.minecraft.world.entity.ai.attributes.Attributes.ATTACK_DAMAGE)) sum[0] += e.modifier().amount();
                if (e.attribute().is(net.minecraft.world.entity.ai.attributes.Attributes.MAX_HEALTH)) sum[1] += e.modifier().amount();
            });
            if (sum[0] > 16 || sum[1] > 10) wrong.add(m.get() + " gives " + sum[0] + " damage and " + sum[1] + " health");
        }
        return wrong;
    }
    /** The Tao minimum of the rank a dragon of this age band has. */
    public static int tao(int age) { return TaoRank.forBand(age).minimumTao; }

    static InfernoDragon spawn(ServerLevel w, double x, double y, double z, String id) {
        InfernoDragon d = Dragonkind.INFERNO.get().create(w, EntitySpawnReason.COMMAND);
        d.setBody(Body.REAVER);   // one build, so the numbers below are the same every run
        d.snapTo(x, y, z, 0, 0);
        d.setYBodyRot(0); d.yBodyRotO = 0; d.setYHeadRot(0);
        d.setNoAi(true);
        d.getPersistentData().putInt("eternia_awakened", -1);   // one in a while would join with an awakened soul and far more health
        w.addFreshEntity(d);
        var sp = Profiles.live.get(id);
        if (sp != null) d.configure(sp, 2);
        d.setHealth(d.getMaxHealth());
        return d;
    }

    /** Fires an arrow (no world entity needed) from 8 blocks in front-right at the zone's centre; returns HP lost. */
    static float shoot(ServerLevel w, ServerPlayer owner, InfernoDragon d, Zone z, StringBuilder log) { return shoot(w, owner, d, z, log, 40f); }
    static float shoot(ServerLevel w, ServerPlayer owner, InfernoDragon d, Zone z, StringBuilder log, float damage) {
        double[] c = Anatomy.centre(d.modelNamespace(), d.modelName(), z);
        if (c == null) { log.append(" no ").append(z); return -1; }
        Vec3 aim = Anatomy.toWorld(d, d.getScale(), c[0], c[1], c[2]);
        // Wings from the side they are on, everything else from the dragon's front-left at a shallow angle.
        Vec3 side = Anatomy.toWorld(d, d.getScale(), c[0] * 4, c[1] + 1, c[2]).subtract(aim);
        // Wings from above their own side, the torso from wherever the shot is clear, the head from in front.
        Vec3 from = z == Zone.WING_L || z == Zone.WING_R ? aim.add(0, 6, 0).add(side.normalize().scale(2))
            : z == Zone.TORSO ? clear(d, z, aim)
            : aim.add(d.getForward().scale(9)).add(0, 1.5, 0);
        var arrow = net.minecraft.world.entity.EntityTypes.ARROW.create(w, EntitySpawnReason.COMMAND);
        arrow.setPos(from.x, from.y, from.z);
        arrow.setOwner(owner);
        arrow.setDeltaMovement(aim.subtract(from).normalize().scale(2.5));
        var src = w.damageSources().arrow(arrow, owner);
        Zone traced = Anatomy.zoneOf(d, d.modelNamespace(), d.modelName(), d.getScale(), src);
        resetCooldown(d);
        float before = d.getHealth();
        d.hurtServer(w, src, damage);
        float lost = before - d.getHealth();
        log.append(' ').append(z.name().toLowerCase()).append("->").append(traced.name().toLowerCase()).append(String.format(" %.1f", lost));
        return lost;
    }

    /** A spot with a clear shot at the zone: from above, or from behind or below if a curved neck or a wing is in the way. */
    private static Vec3 clear(InfernoDragon d, Zone z, Vec3 aim) {
        Vec3 back = d.getForward().scale(-6);
        for (Vec3 off : new Vec3[]{new Vec3(0, 8, 0), back.add(0, 8, 0), back.add(0, 3, 0), new Vec3(0, -8, 0)})
            if (Anatomy.trace(d, d.modelNamespace(), d.modelName(), d.getScale(), aim.add(off), off.scale(-1)) == z) return aim.add(off);
        return aim.add(0, 8, 0);
    }

    private static void resetCooldown(net.minecraft.world.entity.Entity e) {
        // The hit cooldown counts down in the entity's base tick; run it out.
        for (int i = 0; i < 12; i++) e.baseTick();
    }

    public static String test(ServerLevel w, ServerPlayer p) {
        StringBuilder log = new StringBuilder("anatomy:");
        Vec3 at = p.position().add(40, 30, 40);
        int cx = (int) Math.floor(at.x) >> 4, cz = (int) Math.floor(at.z) >> 4;
        w.setChunkForced(cx, cz, true);
        try {
            InfernoDragon light = spawn(w, at.x, at.y, at.z, "light");
            float head = shoot(w, p, light, Zone.HEAD, log);
            light.setHealth(light.getMaxHealth());
            float chest = shoot(w, p, light, Zone.TORSO, log);
            log.append(head > chest * 2 ? " | head>chest OK" : " | head>chest FAIL");
            light.setHealth(light.getMaxHealth());
            // Left wing until it breaks; the right one must stay whole.
            int n = 0;
            while (!light.wounds().broken[0] && n < 40) { light.setHealth(light.getMaxHealth()); shoot(w, p, light, Zone.WING_L, new StringBuilder(), light.getMaxHealth() * .2f); n++; }
            log.append(" | left wing broke after ").append(n).append(" arrows, right ").append(light.wounds().broken[1] ? "broken (FAIL)" : "whole");
            light.setNoGravity(true);
            light.aiStep();
            log.append(", flying after ground check=").append(light.isNoGravity());
            // Save and reload.
            var tag = new net.minecraft.nbt.CompoundTag();
            light.wounds().save(tag);
            var copy = new Anatomy.Wounds(); copy.load(tag);
            log.append(", reload broken=").append(copy.broken[0]);
            // Recovery: nothing in the first 12 s, then knits back while grounded and calm.
            long now = 1000; copy.wingHurt[0] = now;
            int seconds = 0;
            while (copy.broken[0] && seconds < 600) { now += 20; seconds++; copy.recover(Anatomy.LIGHT, now, true, true); }
            log.append(", flies again after ").append(seconds).append("s");
            // Darkness: heavier torso armour, separate thresholds.
            InfernoDragon dark = spawn(w, at.x + 12, at.y, at.z, "withered");
            float dchest = shoot(w, p, dark, Zone.TORSO, log);
            log.append(" | ").append(light.wounds().describe());
            // Large Bestiary creature: same zones from its own model.
            var bt = eternia.creature.Creatures.BEASTS.get("basalt_warden").get().create(w, EntitySpawnReason.COMMAND);
            bt.snapTo(at.x - 12, at.y, at.z, 0, 0); bt.setYBodyRot(0); bt.yBodyRotO = 0; bt.setNoAi(true); bt.setNoGravity(true);
            w.addFreshEntity(bt);
            float[] lost = new float[2];
            Zone[] zs = {Zone.HEAD, Zone.TORSO};
            for (int k = 0; k < 2; k++) {
                bt.setHealth(bt.getMaxHealth()); resetCooldown(bt);
                double[] c = Anatomy.centre(bt.modelNamespace(), bt.modelName(), zs[k]);
                Vec3 aim = Anatomy.toWorld(bt, bt.getScale(), c[0], c[1], c[2]);
                Vec3 fw = bt.getForward(), side = new Vec3(fw.z, 0, -fw.x);
                // Head from the front; the body from behind at chest height (arms are in the way from the side, the head from above).
                Vec3 from = k == 0 ? aim.add(fw.scale(6)).add(0, 1, 0) : aim.subtract(fw.scale(6));
                var arrow = net.minecraft.world.entity.EntityTypes.ARROW.create(w, EntitySpawnReason.COMMAND);
                arrow.setPos(from.x, from.y, from.z); arrow.setOwner(p);
                arrow.setDeltaMovement(aim.subtract(from).normalize().scale(2.5));
                float before = bt.getHealth();
                var src = w.damageSources().arrow(arrow, p);
                log.append(" warden ").append(zs[k]).append("->").append(Anatomy.zoneOf(bt, bt.modelNamespace(), bt.modelName(), bt.getScale(), src));
                bt.hurtServer(w, src, 20f);
                lost[k] = before - bt.getHealth();
            }
            log.append(String.format(" | basalt warden (max %.0f, armor %.0f) head %.1f torso %.1f %s", bt.getMaxHealth(), bt.getArmorValue() * 1f, lost[0], lost[1], lost[0] > lost[1] * 1.8 ? "OK" : "FAIL"));
            bt.discard();
            light.discard(); dark.discard();
        } catch (Exception ex) {
            log.append(" FAILED ").append(ex);
        } finally {
            w.setChunkForced(cx, cz, false);
        }
        return log.toString();
    }
}
