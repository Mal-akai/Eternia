package eternia.vfx;

import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.tags.TagKey;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import org.joml.Matrix3f;
import org.joml.Quaternionf;
import org.joml.Vector3f;

/**
 * Client only: how a scythe is held and swung in both hands. The main hand has the lower grip; the free hand holds the
 * peg on the snath at rest and slides down beside the main hand for a swing. {@link SwordPose} puts the arms on it.
 */
final class ScytheSwing {
    private static final TagKey<Item> SCYTHES = TagKey.create(Registries.ITEM, Identifier.fromNamespaceAndPath("eternia", "two_handed_scythes"));
    /** Ticks a swing takes, and how many must pass before the next may cut it short. */
    private static final float TICKS = 12, AGAIN = 8;

    /**
     * One moment of the hold, measured from the middle of the shoulders: the main hand, how the scythe is turned, how far
     * up the snath and behind it the free hand is (pixels), and the twist of the chest (radians, right shoulder back).
     */
    record Moment(Vector3f hand, Quaternionf turn, float up, float behind, float twist) {
        Moment towards(Moment o, float t) {
            return new Moment(new Vector3f(hand).lerp(o.hand, t), new Quaternionf(turn).slerp(o.turn, t), Mth.lerp(t, up, o.up), Mth.lerp(t, behind, o.behind), Mth.lerp(t, twist, o.twist));
        }

        /** The free hand's place on the snath. */
        Vector3f support() { return new Vector3f(SNATH).mul(up).sub(new Vector3f(TIP).mul(behind)).rotate(turn).add(hand); }
    }

    /** The way the snath and the blade's tip point in an unturned hand, as the held model and the vanilla grip place them. */
    private static final Vector3f SNATH = new Vector3f(0, .174f, -.985f), TIP = new Vector3f(0, .985f, .174f);

    private static final Moment
        HOLD = moment(-6.3f, 6.7f, -5.5f, .62f, -.68f, -.4f, .3f, -.25f, -1, 7.6f, 3.2f, 0),
        WIND = moment(.3f, 5.8f, -3.7f, -.45f, -.85f, -.3f, .5f, 0, -.9f, 4.5f, 0, .65f),
        CUT = moment(1.2f, 4.4f, -4.6f, .1f, .15f, -1, 1, .1f, 0, 3, 0, 0),
        END = moment(.6f, 5, -4.3f, .9f, .35f, -.3f, .3f, 0, 1, 4.5f, 0, -.65f);

    private static Moment moment(float x, float y, float z, float sx, float sy, float sz, float tx, float ty, float tz, float up, float behind, float twist) {
        var snath = new Vector3f(sx, sy, sz).normalize();
        var tip = new Vector3f(tx, ty, tz); tip.sub(new Vector3f(snath).mul(tip.dot(snath))).normalize();
        var to = new Matrix3f(snath, tip, new Vector3f(snath).cross(tip));
        var from = new Matrix3f(SNATH, TIP, new Vector3f(SNATH).cross(TIP));
        return new Moment(new Vector3f(x, y, z), to.mul(from.transpose()).getNormalizedRotation(new Quaternionf()), up, behind, twist);
    }

    private LivingEntity.SwingDescription last;
    private float start = -TICKS;
    private Moment from = HOLD, now = HOLD;

    static boolean holds(Player p) {
        return p.getMainHandItem().is(SCYTHES) && p.getOffhandItem().isEmpty() && !p.isUsingItem() && p.isAlive()
            && !p.hasPose(Pose.SWIMMING) && !p.hasPose(Pose.SLEEPING) && CastPoseClient.of(p.getId()) == null;
    }

    /** Moves the swing on to a time in ticks. */
    void advance(Player p, float age) {
        var swing = p.getCurrentSwing();
        // Every swing is a new object, so a held-down attack key is told apart from one long swing.
        if (swing != last && swing != null && swing.hand() == InteractionHand.MAIN_HAND && age - start >= AGAIN) { start = age; from = now; }
        last = swing;
        float t = (age - start) / TICKS;
        now = t < .2f ? from.towards(WIND, ease(t / .2f)) : t < .42f ? WIND.towards(CUT, square((t - .2f) / .22f))
            : t < .62f ? CUT.towards(END, 1 - square(1 - (t - .42f) / .2f)) : t < 1 ? END.towards(HOLD, ease((t - .62f) / .38f)) : HOLD;
    }

    Moment now() { return now; }

    private static float ease(float t) { return t * t * (3 - 2 * t); }
    private static float square(float t) { return t * t; }
}
