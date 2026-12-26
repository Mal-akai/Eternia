package eternia.combat;

import eternia.model.Assets;
import eternia.model.GeoModel;
import eternia.model.Pose;
import eternia.model.Rig;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Body-part damage for large creatures (issue #18, GOD's decision 19 Dec). Shared by any creature drawn with an
 * Eternia geo model: the hit zones are the model's own bones (head, neck, torso, each wing, tail, legs), placed
 * where the renderer draws them (rest pose, the entity's body yaw and scale), so a head shot lands on the head the
 * player sees rather than on a corner of one big box.
 *
 * A hit has exactly one zone. Projectiles use their own flight path; melee uses the attacker's eye ray; other
 * attacks with a known attacker use the line from attacker to target. Damage with no attacker (fire, falling)
 * has no zone and no multiplier. Numbers are Aristotle's provisional tuning (issue #18 comment, 20 Dec).
 */
public final class Anatomy {
    private Anatomy() {}

    public enum Zone { HEAD, NECK, TORSO, WING_L, WING_R, TAIL, LEGS, NONE, /** Crystal grown on a mythical beast. */ CRYSTAL }

    /** Per-species tuning: zone multipliers, wing break/recovery thresholds and recovery rate (fractions of max HP). */
    public record Profile(Map<Zone, Float> mult, float wingBreak, float wingRecover, float recoverPerSecond) {
        public float of(Zone z) { return mult.getOrDefault(z, 1f); }
    }

    private static Map<Zone, Float> m(float head, float neck, float torso, float wing, float tail, float legs) {
        var map = new EnumMap<Zone, Float>(Zone.class);
        map.put(Zone.HEAD, head); map.put(Zone.NECK, neck); map.put(Zone.TORSO, torso);
        map.put(Zone.WING_L, wing); map.put(Zone.WING_R, wing); map.put(Zone.TAIL, tail); map.put(Zone.LEGS, legs);
        return map;
    }

    public static final Profile LIGHT = new Profile(m(1.75f, 1.20f, .48f, 1.00f, .80f, .85f), .12f, .07f, .0025f);
    /** Large Bestiary creatures (tier 3+): provisional, between the dragons' numbers (no wing breaks: they fly by nature). */
    public static final Profile BEAST = new Profile(m(1.5f, 1.1f, .6f, 1.0f, .8f, .85f), 9f, 9f, 0f);
    public static final Profile DARKNESS = new Profile(m(1.65f, 1.15f, .38f, .90f, .75f, .80f), .15f, .08f, .0020f);

    /** Head stagger: wound threshold (fraction of max HP), stagger length and minimum time between staggers. */
    public static final float STAGGER_AT = .08f;
    public static final int STAGGER_TICKS = 20, STAGGER_COOLDOWN = 160;
    /** Wing recovery starts this long after the wing was last hurt (and only grounded, out of combat). */
    public static final int RECOVERY_DELAY = 240;

    // ---- zones baked from the model -------------------------------------------------------------------------

    /** One zone box in model space (blocks, Minecraft axes), from one cube in the rest pose. */
    record Box(Zone zone, float x0, float y0, float z0, float x1, float y1, float z1) {}

    private static final Map<String, List<Box>> BOXES = new ConcurrentHashMap<>();

    public static Zone zoneOfBone(String bone) {
        String b = bone.toLowerCase(Locale.ROOT);
        if (b.startsWith("hoard")) return Zone.CRYSTAL;
        if (b.contains("wing")) return b.startsWith("left") ? Zone.WING_L : b.startsWith("right") ? Zone.WING_R : Zone.TORSO;
        if (b.equals("head") || b.contains("jaw") || b.contains("horn") || b.equals("eyes") || b.contains("snout") || b.contains("crest")) return Zone.HEAD;
        if (b.startsWith("neck")) return Zone.NECK;
        if (b.startsWith("tail")) return Zone.TAIL;
        if (b.contains("leg") || b.contains("foot") || b.contains("arm") || b.contains("claw")) return Zone.LEGS;
        return Zone.TORSO;
    }

    static List<Box> boxes(String ns, String name) {
        return BOXES.computeIfAbsent(ns + ":" + name, k -> {
            GeoModel model = Assets.model(ns, name);
            Rig rig = new Rig(model);
            Pose pose = new Pose(model);
            rig.solve(pose);
            List<Box> out = new ArrayList<>();
            float[] p = new float[3];
            for (int i = 0; i < model.bones.size(); i++) {
                var bone = model.bones.get(i);
                Zone zone = zoneOfBone(bone.name());
                for (var c : bone.cubes()) {
                    float lo0 = Float.MAX_VALUE, lo1 = Float.MAX_VALUE, lo2 = Float.MAX_VALUE, hi0 = -Float.MAX_VALUE, hi1 = -Float.MAX_VALUE, hi2 = -Float.MAX_VALUE;
                    for (int q = 0; q < 8; q++) {
                        float x = c.origin()[0] + ((q & 1) != 0 ? c.size()[0] : 0);
                        float y = c.origin()[1] + ((q & 2) != 0 ? c.size()[1] : 0);
                        float z = c.origin()[2] + ((q & 4) != 0 ? c.size()[2] : 0);
                        rig.locate(i, x, y, z, p);
                        lo0 = Math.min(lo0, p[0]); lo1 = Math.min(lo1, p[1]); lo2 = Math.min(lo2, p[2]);
                        hi0 = Math.max(hi0, p[0]); hi1 = Math.max(hi1, p[1]); hi2 = Math.max(hi2, p[2]);
                    }
                    // Paper-thin membranes still need some depth to be hit.
                    float pad = .06f;
                    out.add(new Box(zone, lo0 - pad, lo1 - pad, lo2 - pad, hi0 + pad, hi1 + pad, hi2 + pad));
                }
            }
            return List.copyOf(out);
        });
    }

    // ---- world <-> model --------------------------------------------------------------------------------------

    /** World vector (relative to the entity's feet) to model space: undoes the renderer's Y(180 - bodyRot) and scale. */
    static double[] toModel(double dx, double dy, double dz, float bodyRot, float scale) {
        double t = Math.toRadians(180f - bodyRot);
        double c = Math.cos(t), s = Math.sin(t);
        // inverse of x' = x c + z s, z' = -x s + z c
        double x = dx * c - dz * s, z = dx * s + dz * c;
        return new double[]{x / scale, dy / scale, z / scale};
    }

    /** World position of a model-space point, for effects and tests. */
    public static Vec3 toWorld(LivingEntity e, float scale, double x, double y, double z) {
        double t = Math.toRadians(180f - e.yBodyRot);
        double c = Math.cos(t), s = Math.sin(t);
        x *= scale; y *= scale; z *= scale;
        return e.position().add(x * c + z * s, y, -x * s + z * c);
    }

    /** Centre (model space) of the given zone's largest box, for tests and aiming. */
    public static double[] centre(String ns, String name, Zone zone) {
        Box best = null; double vol = -1;
        for (Box b : boxes(ns, name)) {
            if (b.zone() != zone) continue;
            double v = (b.x1() - b.x0()) * (b.y1() - b.y0()) * (b.z1() - b.z0());
            if (v > vol) { vol = v; best = b; }
        }
        return best == null ? null : new double[]{(best.x0() + best.x1()) / 2, (best.y0() + best.y1()) / 2, (best.z0() + best.z1()) / 2};
    }

    /** The zone a ray strikes, nearest first; if the ray misses every bone, the bone nearest the ray. */
    public static Zone trace(LivingEntity target, String ns, String name, float scale, Vec3 from, Vec3 dir) {
        if (dir.lengthSqr() < 1e-8) return Zone.NONE;
        Vec3 d = dir.normalize();
        double[] o = toModel(from.x - target.getX(), from.y - target.getY(), from.z - target.getZ(), target.yBodyRot, scale);
        double[] v = toModel(d.x, d.y, d.z, target.yBodyRot, 1f);
        Zone hit = Zone.NONE; double bestT = Double.MAX_VALUE, nearest = Double.MAX_VALUE; Zone near = Zone.NONE;
        for (Box b : boxes(ns, name)) {
            double t = slab(o, v, b);
            if (t >= 0 && t < bestT) { bestT = t; hit = b.zone(); }
            if (hit == Zone.NONE) {
                // distance from box centre to the ray
                double cx = (b.x0() + b.x1()) / 2 - o[0], cy = (b.y0() + b.y1()) / 2 - o[1], cz = (b.z0() + b.z1()) / 2 - o[2];
                double along = Math.max(0, cx * v[0] + cy * v[1] + cz * v[2]);
                double qx = cx - v[0] * along, qy = cy - v[1] * along, qz = cz - v[2] * along;
                double dist = qx * qx + qy * qy + qz * qz;
                if (dist < nearest) { nearest = dist; near = b.zone(); }
            }
        }
        return hit != Zone.NONE ? hit : near;
    }

    private static double slab(double[] o, double[] v, Box b) {
        double tmin = -1e9, tmax = 1e9;
        double[] lo = {b.x0(), b.y0(), b.z0()}, hi = {b.x1(), b.y1(), b.z1()};
        for (int a = 0; a < 3; a++) {
            if (Math.abs(v[a]) < 1e-9) { if (o[a] < lo[a] || o[a] > hi[a]) return -1; continue; }
            double t1 = (lo[a] - o[a]) / v[a], t2 = (hi[a] - o[a]) / v[a];
            if (t1 > t2) { double t = t1; t1 = t2; t2 = t; }
            tmin = Math.max(tmin, t1); tmax = Math.min(tmax, t2);
            if (tmin > tmax) return -1;
        }
        if (tmax < 0) return -1;
        return Math.max(0, tmin);
    }

    /** Which zone a damage source struck, or NONE when it has no attacker or projectile to trace. */
    public static Zone zoneOf(LivingEntity target, String ns, String name, float scale, DamageSource src) {
        Entity direct = src.getDirectEntity(), cause = src.getEntity();
        if (direct == null && cause == null) return Zone.NONE;
        Vec3 from, dir;
        if (direct != null && direct != cause && !(direct instanceof LivingEntity)) {
            // A projectile: back along its own flight path, so the swept segment decides.
            Vec3 vel = direct.getDeltaMovement();
            if (vel.lengthSqr() > 1e-4) { from = direct.position().subtract(vel.scale(2)); dir = vel; }
            else { from = direct.position(); dir = target.getBoundingBox().getCenter().subtract(from); }
        } else if (cause instanceof LivingEntity attacker && attacker.distanceToSqr(target) < 14 * 14 && direct == cause) {
            from = attacker.getEyePosition(); dir = attacker.getViewVector(1f);
        } else {
            Entity a = cause != null ? cause : direct;
            from = a instanceof LivingEntity l ? l.getEyePosition() : a.position();
            dir = target.getBoundingBox().getCenter().subtract(from);
        }
        return trace(target, ns, name, scale, from, dir);
    }

    // ---- wounds ------------------------------------------------------------------------------------------------

    /** Per-creature wound state: post-defence HP lost per zone as a fraction of max HP, broken wings, stagger. */
    public static final class Wounds {
        public final float[] wound = new float[Zone.values().length];
        public final boolean[] broken = new boolean[2];   // left, right
        public final long[] wingHurt = {-100000, -100000};
        public float headBuild;
        public int stagger;
        public long staggerReady;
        public Zone last = Zone.NONE;

        public boolean grounded() { return broken[0] || broken[1]; }

        /** Records real HP lost to a zone. Returns true when this blow starts a head stagger. */
        public boolean record(Zone z, float lost, float maxHp, Profile p, long now) {
            last = z;
            if (z == Zone.NONE || lost <= 0) return false;
            float f = lost / Math.max(1f, maxHp);
            wound[z.ordinal()] += f;
            if (z == Zone.WING_L || z == Zone.WING_R) {
                int w = z == Zone.WING_L ? 0 : 1;
                wingHurt[w] = now;
                if (wound[z.ordinal()] >= p.wingBreak()) broken[w] = true;
            }
            if (z == Zone.HEAD) {
                headBuild += f;
                if (headBuild >= STAGGER_AT && now >= staggerReady) {
                    headBuild = 0; stagger = STAGGER_TICKS; staggerReady = now + STAGGER_COOLDOWN;
                    return true;
                }
            }
            return false;
        }

        /** Once a second: wings knit when grounded and out of combat, 12 s after they were last hurt. */
        public void recover(Profile p, long now, boolean grounded, boolean calm) {
            for (int w = 0; w < 2; w++) {
                int i = (w == 0 ? Zone.WING_L : Zone.WING_R).ordinal();
                if (wound[i] <= 0 || now - wingHurt[w] < RECOVERY_DELAY || !grounded || !calm) continue;
                wound[i] = Math.max(0, wound[i] - p.recoverPerSecond());
                if (broken[w] && wound[i] < p.wingRecover()) broken[w] = false;
            }
            if (calm) headBuild = Math.max(0, headBuild - p.recoverPerSecond());
        }

        public void save(net.minecraft.nbt.CompoundTag t) {
            var w = new net.minecraft.nbt.CompoundTag();
            for (Zone z : Zone.values()) if (z != Zone.NONE && wound[z.ordinal()] > 0) w.putFloat(z.name(), wound[z.ordinal()]);
            w.putBoolean("BrokenL", broken[0]); w.putBoolean("BrokenR", broken[1]);
            w.putFloat("Head", headBuild);
            t.put("Anatomy", w);
        }

        public void load(net.minecraft.nbt.CompoundTag t) {
            var w = t.getCompoundOrEmpty("Anatomy");
            for (Zone z : Zone.values()) if (z != Zone.NONE) wound[z.ordinal()] = w.getFloatOr(z.name(), 0f);
            broken[0] = w.getBooleanOr("BrokenL", false); broken[1] = w.getBooleanOr("BrokenR", false);
            headBuild = w.getFloatOr("Head", 0f);
        }

        public String describe() {
            StringBuilder b = new StringBuilder();
            for (Zone z : Zone.values()) if (z != Zone.NONE && wound[z.ordinal()] > 0)
                b.append(z.name().toLowerCase(Locale.ROOT)).append('=').append(String.format(Locale.ROOT, "%.3f", wound[z.ordinal()])).append(' ');
            if (grounded()) b.append("[wing broken: grounded] ");
            return b.toString().trim();
        }
    }
}
