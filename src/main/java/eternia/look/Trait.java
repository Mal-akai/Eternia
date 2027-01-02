package eternia.look;

import eternia.power.Stats;
import java.util.List;
import net.minecraft.core.Holder;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.AttributeModifier.Operation;
import net.minecraft.world.entity.ai.attributes.Attributes;

/**
 * What kind of person somebody is. A character has two for life, and children take after their parents. Each is small on
 * purpose: they give a character a shape, races and abilities give the power. PROVISIONAL (Claude's draft).
 */
public enum Trait {
    STURDY("Sturdy", "+2 health", "Falls off roofs and asks for the ladder back."),
    SWIFT("Swift", "+4% speed", "Late for everything, but never by much."),
    STRONG("Strong", "+4% damage", "Opens every jar in the street."),
    STEADY("Steady", "+10% knockback resistance", "Has never once been pushed into a pond."),
    NIMBLE("Nimble", "+1% dodge", "Steps aside before you throw it."),
    SHARP_EYED("Sharp-eyed", "+2% accuracy, +1% crit", "Sees the last biscuit from across the room."),
    LIGHT_FOOTED("Light-footed", "falls 1.5 blocks further unhurt", "Cats take notes."),
    LONG_ARMED("Long-armed", "+0.25 block reach", "Top shelf? No problem."),
    HARD_WORKER("Hard worker", "+8% mining speed", "Rests by doing something else."),
    GREEN_THUMB("Green thumb", "10% of ripe crops give double", "Talks to carrots. They listen."),
    CHARMING("Charming", "makes friends faster", "Says 'hello' and gets dinner."),
    THRIFTY("Thrifty", "5% lower prices in cities", "Still has their first copper."),
    LUCKY("Lucky", "+1 luck", "Finds coins. Loses umbrellas."),
    DEEP_LUNGS("Deep lungs", "holds breath twice as long", "Wins every staring contest with fish.");

    public final String title, effect, joke;
    Trait(String title, String effect, String joke) { this.title = title; this.effect = effect; this.joke = joke; }
    public static final List<Trait> ALL = List.of(values());
    /** How many a character has. */
    public static final int OWN = 2;
    public int bit() { return 1 << ordinal(); }
    public boolean in(int mask) { return (mask & bit()) != 0; }
    public static List<Trait> of(int mask) { return ALL.stream().filter(t -> t.in(mask)).toList(); }
    public static String names(int mask) { return String.join(", ", of(mask).stream().map(t -> t.title).toList()); }
    /** Exactly two, and only ones that exist. */
    public static boolean valid(int mask) { return mask >= 0 && mask < 1 << ALL.size() && Integer.bitCount(mask) == OWN; }
    public static boolean has(ServerPlayer p, Trait t) { return t.in(Self.of(p).traits()); }
    public static int roll(net.minecraft.util.RandomSource r) { int m = 0; while (Integer.bitCount(m) < OWN) m |= 1 << r.nextInt(ALL.size()); return m; }

    static void apply(ServerPlayer p, int mask) {
        mod(p, Attributes.MAX_HEALTH, STURDY, mask, 2, Operation.ADD_VALUE);
        mod(p, Attributes.MOVEMENT_SPEED, SWIFT, mask, .04, Operation.ADD_MULTIPLIED_BASE);
        mod(p, Attributes.ATTACK_DAMAGE, STRONG, mask, .04, Operation.ADD_MULTIPLIED_TOTAL);
        mod(p, Attributes.KNOCKBACK_RESISTANCE, STEADY, mask, .1, Operation.ADD_VALUE);
        mod(p, Stats.DODGE, NIMBLE, mask, 1, Operation.ADD_VALUE);
        mod(p, Stats.ACCURACY, SHARP_EYED, mask, 2, Operation.ADD_VALUE);
        mod(p, Stats.CRIT_CHANCE, SHARP_EYED, mask, 1, Operation.ADD_VALUE);
        mod(p, Attributes.SAFE_FALL_DISTANCE, LIGHT_FOOTED, mask, 1.5, Operation.ADD_VALUE);
        mod(p, Attributes.BLOCK_INTERACTION_RANGE, LONG_ARMED, mask, .25, Operation.ADD_VALUE);
        mod(p, Attributes.ENTITY_INTERACTION_RANGE, LONG_ARMED, mask, .25, Operation.ADD_VALUE);
        mod(p, Attributes.BLOCK_BREAK_SPEED, HARD_WORKER, mask, .08, Operation.ADD_MULTIPLIED_BASE);
        mod(p, Attributes.LUCK, LUCKY, mask, 1, Operation.ADD_VALUE);
        mod(p, Attributes.OXYGEN_BONUS, DEEP_LUNGS, mask, 1, Operation.ADD_VALUE);
        if (p.getHealth() > p.getMaxHealth()) p.setHealth(p.getMaxHealth());
    }
    private static void mod(ServerPlayer p, Holder<Attribute> a, Trait t, int mask, double v, Operation op) { set(p, a, Identifier.fromNamespaceAndPath("eternia", "trait_" + t.name().toLowerCase(java.util.Locale.ROOT)), t.in(mask) ? v : 0, op); }
    static void set(ServerPlayer p, Holder<Attribute> a, Identifier id, double v, Operation op) {
        var inst = p.getAttribute(a);
        if (inst == null) return;
        if (v == 0) inst.removeModifier(id); else inst.addOrUpdateTransientModifier(new AttributeModifier(id, v, op));
    }
}
