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
 * Client only: how a scythe, greatsword or spear is held and swung in both hands. The main hand has the grip; the free
 * hand has the peg on a scythe's snath, the end of a greatsword's grip, or the shaft of a spear before the main hand.
 * {@link SwordPose} puts the arms on them.
 */
final class TwoHanded {
    /** Ticks a swing takes, and how many must pass before the next may cut it short. */
    private static final float TICKS = 12, AGAIN = 8;

    /**
     * One moment of the hold, measured from the middle of the shoulders: the main hand, how the weapon is turned, how far
     * up the shaft and behind it the free hand is (pixels), and the twist of the chest (radians, right shoulder back).
     */
    record Moment(Vector3f hand, Quaternionf turn, float up, float behind, float twist) {
        Moment towards(Moment o, float t) {
            return new Moment(new Vector3f(hand).lerp(o.hand, t), new Quaternionf(turn).slerp(o.turn, t), Mth.lerp(t, up, o.up), Mth.lerp(t, behind, o.behind), Mth.lerp(t, twist, o.twist));
        }

        /** The free hand's place on the shaft. */
        Vector3f support() { return new Vector3f(SHAFT).mul(up).sub(new Vector3f(TIP).mul(behind)).rotate(turn).add(hand); }
    }

    /** The way the shaft and the cutting edge point in an unturned hand, as the held model and the vanilla grip place them. */
    private static final Vector3f SHAFT = new Vector3f(0, .174f, -.985f), TIP = new Vector3f(0, .985f, .174f);

    /**
     * A kind of weapon: what is in its item tag (eternia:two_handed/...), how it rests, and the three moments of its swing.
     * Only weapons whose held model has the vanilla sword's grip and blade line belong in the tags (tools/dragon_weapons.py).
     */
    private enum Style {
        SCYTHE("scythes",
            moment(-6.3f, 6.7f, -5.5f, .62f, -.68f, -.4f, .3f, -.25f, -1, 7.6f, 3.2f, 0),
            moment(.3f, 5.8f, -3.7f, -.45f, -.85f, -.3f, .5f, 0, -.9f, 4.5f, 0, .65f),
            moment(1.2f, 4.4f, -4.6f, .1f, .15f, -1, 1, .1f, 0, 3, 0, 0),
            moment(.6f, 5, -4.3f, .9f, .35f, -.3f, .3f, 0, 1, 4.5f, 0, -.65f)),
        /** Rests upright before the right hip; cuts from over the right shoulder down to the left. */
        GREATSWORD("greatswords",
            moment(-1.5f, 6.4f, -4.8f, -.35f, -.78f, -.5f, -.1f, .2f, -1, -2.6f, 0, 0),
            moment(-.8f, .6f, -7, -.65f, -.65f, .4f, .2f, -.8f, -.6f, -2.6f, 0, .5f),
            moment(.6f, 4.4f, -5.2f, .15f, .1f, -1, .6f, .8f, 0, -2.6f, 0, 0),
            moment(2, 5.6f, -4, .8f, .5f, -.3f, .2f, .3f, 1, -2.6f, 0, -.5f)),
        /** Rests across the chest; thrusts straight ahead from the right hip. */
        SPEAR("spears",
            moment(-4.2f, 7.2f, -4.4f, .45f, -.8f, -.4f, -.3f, 0, -1, 6.2f, 0, 0),
            moment(-2, 6.5f, -4, .55f, -.1f, -.84f, 0, 1, 0, 4.5f, 0, .7f),
            moment(0, 4, -5.7f, -.2f, -.02f, -1, 0, 1, 0, 2, 0, -.2f),
            moment(0, 4.2f, -5.5f, -.15f, 0, -1, 0, 1, 0, 2.2f, 0, -.15f));

        final TagKey<Item> tag;
        final Moment hold, wind, strike, end;
        Style(String tag, Moment hold, Moment wind, Moment strike, Moment end) {
            this.tag = TagKey.create(Registries.ITEM, Identifier.fromNamespaceAndPath("eternia", "two_handed/" + tag));
            this.hold = hold; this.wind = wind; this.strike = strike; this.end = end;
        }

        static Style of(Player p) {
            for (var style : values()) if (p.getMainHandItem().is(style.tag)) return style;
            return null;
        }
    }

    private static Moment moment(float x, float y, float z, float sx, float sy, float sz, float tx, float ty, float tz, float up, float behind, float twist) {
        var shaft = new Vector3f(sx, sy, sz).normalize();
        var tip = new Vector3f(tx, ty, tz); tip.sub(new Vector3f(shaft).mul(tip.dot(shaft))).normalize();
        var to = new Matrix3f(shaft, tip, new Vector3f(shaft).cross(tip));
        var from = new Matrix3f(SHAFT, TIP, new Vector3f(SHAFT).cross(TIP));
        return new Moment(new Vector3f(x, y, z), to.mul(from.transpose()).getNormalizedRotation(new Quaternionf()), up, behind, twist);
    }

    private LivingEntity.SwingDescription last;
    private float start = -TICKS;
    private Style style = Style.SCYTHE;
    private Moment from = style.hold, now = style.hold;

    static boolean holds(Player p) {
        // Better Combat owns ordinary idle and attack poses. Explicit Eternia
        // guard and stab stances are selected separately by SwordPose.
        return !eternia.compat.Compat.betterCombat() && p.getOffhandItem().isEmpty() && !p.isUsingItem() && p.isAlive()
            && !p.hasPose(Pose.SWIMMING) && !p.hasPose(Pose.SLEEPING) && CastPoseClient.of(p.getId()) == null && Style.of(p) != null;
    }

    /** Moves the swing on to a time in ticks. */
    void advance(Player p, float age) {
        var held = Style.of(p);
        if (held != null && held != style) { style = held; start = age - TICKS; }
        var swing = p.getCurrentSwing();
        // Every swing is a new object, so a held-down attack key is told apart from one long swing.
        if (swing != last && swing != null && swing.hand() == InteractionHand.MAIN_HAND && age - start >= AGAIN) { start = age; from = now; }
        last = swing;
        float t = (age - start) / TICKS;
        now = t < .2f ? from.towards(style.wind, ease(t / .2f)) : t < .42f ? style.wind.towards(style.strike, square((t - .2f) / .22f))
            : t < .62f ? style.strike.towards(style.end, 1 - square(1 - (t - .42f) / .2f)) : t < 1 ? style.end.towards(style.hold, ease((t - .62f) / .38f)) : style.hold;
    }

    Moment now() { return now; }

    private static float ease(float t) { return t * t * (3 - 2 * t); }
    private static float square(float t) { return t * t; }
}
