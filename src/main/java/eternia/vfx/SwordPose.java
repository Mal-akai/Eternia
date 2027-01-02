package eternia.vfx;

import com.mojang.blaze3d.vertex.PoseStack;
import eternia.combat.Swordplay;
import eternia.combat.SwordplayClient;
import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.entity.state.HumanoidRenderState;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.player.Player;
import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.joml.Vector3f;

/**
 * Client only: the whole-body poses of the sword moves and of weapons held in both hands. Each pose says where the hilt is and which way the blade points;
 * the arms are then aimed so the hands land on the hilt, wherever the shoulders are. That keeps hands and sword together
 * both on the normal player model and on one that another animator (Fresh Animations) has already moved.
 *
 * <p>Model space: pixels, x to the player's left, y down, z backwards; feet at y 24. Written for a right-handed player,
 * mirrored for a left-handed one.
 */
public final class SwordPose {
    private SwordPose() {}

    private enum Kind { NONE, GUARD, GROUND, WALL, PLUNGE, REEL, WIND, DASH, TWO_HANDED }

    /** The six parts a pose moves, and the root they hang from. */
    public record Body(ModelPart root, ModelPart head, ModelPart body, ModelPart rightArm, ModelPart leftArm, ModelPart rightLeg, ModelPart leftLeg) {}

    /** A player's current pose and how far they are into it (0 to 1), so moves ease in and out. */
    private static final class Ease { Kind kind = Kind.NONE; float weight, age; final TwoHanded held = new TwoHanded(); final Quaternionf heldTurn = new Quaternionf(); }
    private static final Map<Player, Ease> EASES = new WeakHashMap<>();
    private static final float EASE_TICKS = 3;

    /** Where a held item's grip sits in the arm, and the way its blade points there, before any turn. */
    private static final Vector3f GRIP = new Vector3f(-1, 8.56f, -.67f), BLADE = new Vector3f(0, .174f, -.985f);

    private static final Vector3f GUARD_HILT = new Vector3f(-2, 4.5f, -6.7f), GUARD_BLADE = new Vector3f(.75f, -.58f, -.32f).normalize();
    private static final float GUARD_SUPPORT = 8;
    private static final Vector3f GROUND_HILT = new Vector3f(-.5f, 13.5f, -8.3f), GROUND_BLADE = new Vector3f(0, .97f, -.24f).normalize();
    private static final Vector3f WALL_HILT = new Vector3f(-7.5f, -4.3f, -.8f), WALL_BLADE = new Vector3f(.1f, -.75f, -.66f).normalize();
    private static final Vector3f WALL_PALM = new Vector3f(6, 0, -4);

    private static final Vector3f PLUNGE_HILT = new Vector3f(-.5f, 1.5f, -7.6f), PLUNGE_BLADE = new Vector3f(0, .98f, -.18f).normalize();
    /** Thrown open: the sword knocked wide and behind. */
    private static final Vector3f REEL_HILT = new Vector3f(-11.5f, -1, 1.5f), REEL_BLADE = new Vector3f(-.6f, -.6f, .55f).normalize(), REEL_HAND = new Vector3f(12, 3, -.5f);

    /** Drawn back over the shoulder for a heavy strike. */
    private static final Vector3f WIND_HILT = new Vector3f(-7.5f, -3.2f, 3.2f), WIND_BLADE = new Vector3f(.35f, -.55f, .76f).normalize(), WIND_HAND = new Vector3f(3.5f, 2.5f, -8);
    /** Low and quick, the sword trailing. */
    private static final Vector3f DASH_HILT = new Vector3f(-9.5f, 11, 3.5f), DASH_BLADE = new Vector3f(-.25f, .12f, .96f).normalize(), DASH_HAND = new Vector3f(7.5f, 8, -6.5f);

    private static Player player(int id) {
        var level = Minecraft.getInstance().level;
        return level != null && level.getEntity(id) instanceof Player p ? p : null;
    }

    private static Kind kind(Player p) {
        return switch (Swordplay.stance(p)) {
            case GROUND -> Kind.GROUND;
            case WALL -> Kind.WALL;
            case PLUNGE -> Kind.PLUNGE;
            case REEL -> Kind.REEL;
            case WIND -> Kind.WIND;
            case DASH -> Kind.DASH;
            case NONE -> SwordplayClient.guarding(p) ? Kind.GUARD : TwoHanded.holds(p) ? Kind.TWO_HANDED : Kind.NONE;
        };
    }

    /** Called for each living entity as its render state is filled: moves the ease on, and faces a wall slide to the wall. */
    public static void extract(net.minecraft.world.entity.LivingEntity entity, LivingEntityRenderState state) {
        if (!(entity instanceof Player p)) return;
        var now = kind(p);
        var e = EASES.get(p);
        if (e == null) { if (now == Kind.NONE) return; EASES.put(p, e = new Ease()); e.age = state.ageInTicks; }
        float step = Math.max(0, state.ageInTicks - e.age) / EASE_TICKS;
        e.age = state.ageInTicks;
        if (now != Kind.NONE && now != e.kind) { e.kind = now; e.weight = Math.min(e.weight, .3f); }
        e.weight = Mth.clamp(e.weight + (now == Kind.NONE ? -step : step), 0, 1);
        if (e.weight == 0 && now == Kind.NONE) { EASES.remove(p); return; }
        if (e.kind == Kind.TWO_HANDED) e.held.advance(p, state.ageInTicks);
        if (e.kind != Kind.WALL) return;
        var wall = Swordplay.wall(p);
        if (wall == null) return;
        float head = state.bodyRot + state.yRot;
        state.bodyRot = Mth.rotLerp(e.weight, state.bodyRot, wall.toYRot());
        state.yRot = Mth.clamp(Mth.wrapDegrees(head - state.bodyRot), -75, 75);
    }

    private static Ease ease(Object state) {
        if (EASES.isEmpty() || !(state instanceof PoseHolder h)) return null;
        var p = player(h.eternia$entity());
        return p == null ? null : EASES.get(p);
    }

    /** Poses the parts over whatever they were set to. */
    public static void apply(Body m, HumanoidRenderState state) {
        var e = ease(state);
        if (e == null) return;
        float w = e.weight * e.weight * (3 - 2 * e.weight);
        boolean right = state.mainArm == HumanoidArm.RIGHT;
        int s = right ? 1 : -1;
        var sword = right ? m.rightArm : m.leftArm; var other = right ? m.leftArm : m.rightArm;
        var near = right ? m.rightLeg : m.leftLeg; var far = right ? m.leftLeg : m.rightLeg;
        switch (e.kind) {
            case NONE -> {}
            case GUARD -> {
                // Follow the shoulders and, a little, the look; the free hand braces the flat of the blade.
                var chest = new Vector3f(sword.x + other.x, sword.y + other.y, sword.z + other.z).mul(.5f);
                float look = Mth.clamp(m.head.xRot, -.8f, .5f) * .6f;
                var hilt = new Vector3f(GUARD_HILT).rotateX(look); var blade = new Vector3f(GUARD_BLADE).rotateX(look);
                reach(sword, mirror(hilt, s).add(chest), s, w);
                if ((right ? state.leftHandItemState : state.rightHandItemState).isEmpty())
                    reach(other, mirror(hilt, s).add(chest).add(mirror(blade, s).mul(GUARD_SUPPORT)).add(0, 0, 1.5f), -s, w);
            }
            case TWO_HANDED -> {
                var hold = e.held.now();
                float twist = hold.twist() * s * w;
                m.body.yRot += twist;
                swing(sword, m.body, twist); swing(other, m.body, twist);
                // Everything is measured from the shoulders and turns with them.
                var chest = new Vector3f(sword.x + other.x, sword.y + other.y, sword.z + other.z).mul(.5f);
                float yaw = (float) Mth.atan2(sword.z - other.z, (other.x - sword.x) * s) * s;
                float bob = Mth.cos(state.walkAnimationPos * 1.33f) * Math.min(state.walkAnimationSpeed, 1) * .5f;
                chest.y += bob;
                var turn = hold.turn();
                e.heldTurn.set(turn.x, turn.y * s, turn.z * s, turn.w).premul(new Quaternionf().rotationY(yaw));
                reach(sword, mirror(hold.hand(), s).rotateY(yaw).add(chest), s, w);
                var grip = mirror(hold.support(), s).rotateY(yaw).add(chest);
                // The free shoulder gives a little when the shaft is further away than the arm is long.
                var away = new Vector3f(grip).sub(other.x, other.y, other.z);
                float gap = Mth.clamp(away.length() - GRIP.length(), 0, 2.5f) * w;
                away.normalize(gap); other.x += away.x; other.y += away.y; other.z += away.z;
                reach(other, grip, -s, w);
            }
            case GROUND -> {
                // A low lunge: hips dropped between the feet, chest over the hilt, both hands on it.
                stand(m.root, 0, 0, 0, 0, 0, w);
                stand(m.body, 0, 5.1f, -5.75f, .5f, 0, w);
                place(m.head, 0, 5.1f, -5.75f, w);
                place(sword, -5 * s, 6.85f, -4.8f, w); place(other, 5 * s, 6.85f, -4.8f, w);
                stand(far, 2 * s, 15.6f, 0, -.8f, 0, w); stand(near, -2 * s, 15.6f, 0, .8f, 0, w);
                reach(sword, mirror(GROUND_HILT, s), s, w);
                reach(other, mirror(GROUND_HILT, s).sub(mirror(GROUND_BLADE, s).mul(1.8f)), -s, w);
            }
            case PLUNGE -> {
                // Dropping blade first: both hands on the hilt before the face, knees drawn up.
                stand(m.root, 0, 0, 0, 0, 0, w);
                stand(m.body, 0, 0, -1, .2f, 0, w);
                place(m.head, 0, 0, -1, w);
                place(sword, -5 * s, 2, -.6f, w); place(other, 5 * s, 2, -.6f, w);
                stand(near, -2 * s, 11.8f, 1.4f, .7f, 0, w); stand(far, 2 * s, 11.2f, 1, -.7f, 0, w);
                reach(sword, mirror(PLUNGE_HILT, s), s, w);
                reach(other, mirror(PLUNGE_HILT, s).sub(mirror(PLUNGE_BLADE, s).mul(1.8f)), -s, w);
            }
            case WIND -> {
                // Weight on the back foot, free hand out in front to measure the distance.
                stand(m.root, 0, 0, 0, 0, 0, w);
                stand(m.body, 0, 1, 1.5f, -.12f, 0, w);
                place(m.head, 0, 1, 1.5f, w);
                place(sword, -5 * s, 3, 3, w); place(other, 5 * s, 3, 0, w);
                stand(near, -2 * s, 12, .8f, .5f, 0, w); stand(far, 2 * s, 12, .8f, -.5f, 0, w);
                reach(sword, mirror(WIND_HILT, s), s, w);
                reach(other, mirror(WIND_HAND, s), -s, w);
            }
            case DASH -> {
                stand(m.root, 0, 0, 0, 0, 0, w);
                stand(m.body, 0, 4.2f, -4.5f, .42f, 0, w);
                place(m.head, 0, 4.2f, -4.5f, w);
                place(sword, -5 * s, 6, -3.8f, w); place(other, 5 * s, 6, -3.8f, w);
                stand(far, 2 * s, 14.8f, .3f, -.95f, 0, w); stand(near, -2 * s, 14.8f, .3f, .75f, 0, w);
                reach(sword, mirror(DASH_HILT, s), s, w);
                reach(other, mirror(DASH_HAND, s), -s, w);
            }
            case REEL -> {
                // Knocked back on the heels, chest open, arms flung wide.
                stand(m.root, 0, 0, 0, 0, 0, w);
                stand(m.body, 0, .5f, 3.6f, -.3f, 0, w);
                stand(m.head, 0, .5f, 3.6f, -.35f, .12f * s, w);
                place(sword, -5 * s, 2.4f, 3, w); place(other, 5 * s, 2.4f, 3, w);
                stand(near, -2 * s, 12, 0, .35f, 0, w); stand(far, 2 * s, 12, 0, -.35f, 0, w);
                reach(sword, mirror(REEL_HILT, s), s, w);
                reach(other, mirror(REEL_HAND, s), -s, w);
            }
            case WALL -> {
                // Hanging off the blade: hips out, feet and the free palm braking on the wall.
                stand(m.root, 0, 0, 0, 0, 0, w);
                stand(m.body, 0, 0, 4, -.08f, 0, w);
                place(m.head, 0, 0, 4, w);
                place(sword, -5 * s, 2, 3.8f, w); place(other, 5 * s, 2, 3.8f, w);
                stand(near, -2 * s, 12, 3, -.45f, .06f * s, w); stand(far, 2 * s, 11.5f, 3, -.8f, -.1f * s, w);
                reach(sword, mirror(WALL_HILT, s), s, w);
                reach(other, mirror(WALL_PALM, s), -s, w);
            }
        }
    }

    /** Turns the held sword about its grip so the blade points where the pose wants it, whatever the arm does. */
    public static void turnBlade(PoseStack pose, ModelPart arm, HumanoidRenderState state) {
        var e = ease(state);
        if (e == null || e.kind == Kind.NONE) return;
        int s = state.mainArm == HumanoidArm.RIGHT ? 1 : -1;
        float x = GRIP.x * s / 16, y = GRIP.y / 16, z = GRIP.z / 16;
        var unarm = new Quaternionf().rotationZYX(arm.zRot, arm.yRot, arm.xRot).conjugate();
        if (e.kind == Kind.TWO_HANDED) {    // its blade has to face the right way too, so the whole turn counts
            float w = e.weight * e.weight * (3 - 2 * e.weight);
            pose.mulPose(new Matrix4f().rotateAround(new Quaternionf().slerp(unarm.mul(e.heldTurn), w), x, y, z));
            return;
        }
        var want = new Vector3f(switch (e.kind) { case GUARD -> GUARD_BLADE; case GROUND -> GROUND_BLADE; case PLUNGE -> PLUNGE_BLADE; case REEL -> REEL_BLADE; case WIND -> WIND_BLADE; case DASH -> DASH_BLADE; default -> WALL_BLADE; });
        if (e.kind == Kind.GUARD) want.rotateX(Mth.clamp(state.xRot * Mth.DEG_TO_RAD, -.8f, .5f) * .6f);
        want = mirror(want, s).rotate(unarm);
        var turn = new Quaternionf().slerp(new Quaternionf().rotationTo(BLADE, want), e.weight);
        pose.mulPose(new Matrix4f().rotateAround(turn, x, y, z));
    }

    private static Vector3f mirror(Vector3f v, int s) { return new Vector3f(v.x * s, v.y, v.z); }

    private static void place(ModelPart p, float x, float y, float z, float w) {
        p.x = Mth.lerp(w, p.x, x); p.y = Mth.lerp(w, p.y, y); p.z = Mth.lerp(w, p.z, z);
    }

    /** Carries a shoulder round with the chest. */
    private static void swing(ModelPart arm, ModelPart body, float yaw) {
        var at = new Vector3f(arm.x - body.x, 0, arm.z - body.z).rotateY(yaw);
        arm.x = body.x + at.x; arm.z = body.z + at.z;
    }

    private static void stand(ModelPart p, float x, float y, float z, float xRot, float zRot, float w) {
        place(p, x, y, z, w);
        turn(p, new Quaternionf().rotationZYX(zRot, 0, xRot), w);
    }

    private static void turn(ModelPart p, Quaternionf to, float w) {
        var q = new Quaternionf().rotationZYX(p.zRot, p.yRot, p.xRot).slerp(to, w);
        var a = q.getEulerAnglesZYX(new Vector3f());
        p.xRot = a.x; p.yRot = a.y; p.zRot = a.z;
    }

    /** Aims an arm (side 1 right, -1 left) so its grip points at a spot. */
    private static void reach(ModelPart arm, Vector3f at, int side, float w) {
        turn(arm, new Quaternionf().rotationTo(mirror(GRIP, side), at.sub(arm.x, arm.y, arm.z)), w);
    }
}
