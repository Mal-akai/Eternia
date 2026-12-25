package eternia.dragonkind;

import java.util.Locale;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.EntityDimensions;

/**
 * A dragon's build: its shape, size and what it is good at. Its element decides everything else about its look.
 * All numbers are a first draft. The stat columns multiply the species' own numbers from its profile.
 * Models come from tools/generate_dragon_builds.py.
 */
enum Body {
    //         odds  size   tough  attack speed  wait   hitbox      head: forward, up
    TANK      (30,   1.07f, 1.6f,  .90f,  .80f,  1.15f, 3.6f, 2.8f, 2.5f, 1.9f),
    BLITZER   (30,   .87f,  .7f,   .90f,  1.35f, .75f,  3.0f, 3.0f, 3.0f, 2.5f),
    REAVER    (30,   1f,    1f,    1.30f, 1f,    1f,    3.4f, 3.0f, 2.85f, 2.35f),
    POWERHOUSE(10,   1.45f, 1.4f,  1.20f, 1.05f, 1f,    3.0f, 3.0f, 2.95f, 2.7f);

    /** Chance out of 100 that a new dragon has this build. */
    final int odds;
    final float size, attack, speed;
    /**
     * How many times more damage it takes to kill this build. It divides damage instead of raising health or armor,
     * because grown dragons already sit at the game's limits for both (1,024 health, 30 armor).
     */
    final float tough;
    /** Multiplies the pause between attacks: lower is quicker. */
    final float wait;
    /** Where the head sits at size 1, in blocks from the feet: a victim held in the jaws hangs here. */
    final float headForward, headUp;
    final EntityDimensions hitbox;

    Body(int odds, float size, float tough, float attack, float speed, float wait, float width, float height, float headForward, float headUp) {
        this.odds = odds; this.size = size; this.tough = tough; this.attack = attack; this.speed = speed; this.wait = wait;
        this.headForward = headForward; this.headUp = headUp;
        hitbox = EntityDimensions.scalable(width, height).withEyeHeight(headUp);
    }

    String key() { return name().toLowerCase(Locale.ROOT); }
    String label() { return name().charAt(0) + key().substring(1); }

    /** Damage after toughness. cap: the most one blow may do to a normal dragon; tougher builds lower it further. */
    float soften(float damage, float cap) { return Math.min(damage / tough, cap / Math.max(1f, tough)); }

    /** The build with this name, or null. */
    static Body find(String key) {
        for (Body b : values()) if (b.key().equalsIgnoreCase(key)) return b;
        return null;
    }

    static Body roll(RandomSource random) {
        int n = random.nextInt(100);
        for (Body b : values()) if ((n -= b.odds) < 0) return b;
        return REAVER;
    }

    /** Young usually take after one parent. Powerhouses don't breed true: each one is born by luck. */
    static Body inherit(RandomSource random, Body mother, Body father) {
        Body taken = random.nextBoolean() ? mother : father;
        return taken == POWERHOUSE || random.nextInt(5) == 0 ? roll(random) : taken;
    }
}
