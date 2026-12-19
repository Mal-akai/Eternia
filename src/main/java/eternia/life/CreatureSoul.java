package eternia.life;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.Random;

/**
 * A non-player creature's soul, saved with the entity. Created the first time anything needs it.
 *
 * Canon (Foundations): every living thing has a soul with a maximum and a current Tao; creatures gain Tao by
 * consuming prey; kills transfer energy that actually exists. Per Noxys (19 Dec 2026): individuals vary; some
 * are born far stronger or weaker than their kind, and anomalies can outclass their rank entirely.
 *
 * PROVISIONAL BALANCE: the variation curve, anomaly odds and spawner endowment below are first playtest values.
 */
public record CreatureSoul(int capacity, int current, float potential, Origin origin, boolean anomaly) {
    public enum Origin { NATURAL, SPAWNER, BRED, EGG, COMMAND, OTHER }

    /** Spread of ordinary individuals around the species norm (log-normal sigma). */
    public static final double SPREAD = 0.25;
    /** Chance an individual is a born anomaly, and the strength range anomalies get. */
    public static final double ANOMALY_CHANCE = 0.002, ANOMALY_MIN = 3.0, ANOMALY_MAX = 6.0;
    /** Ordinary potential stays within these bounds; anomalies may exceed the upper one. */
    public static final double POTENTIAL_MIN = 0.4, POTENTIAL_MAX = 2.5;
    /** Share of capacity a spawner/command-made creature starts with (no prey eaten, no life lived). */
    public static final double CONSTRUCTED_RESERVE = 0.2;

    public static final MapCodec<CreatureSoul> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
        Codec.INT.fieldOf("capacity").forGetter(CreatureSoul::capacity),
        Codec.INT.fieldOf("current").forGetter(CreatureSoul::current),
        Codec.FLOAT.fieldOf("potential").forGetter(CreatureSoul::potential),
        Codec.STRING.xmap(Origin::valueOf, Origin::name).fieldOf("origin").forGetter(CreatureSoul::origin),
        Codec.BOOL.optionalFieldOf("anomaly", false).forGetter(CreatureSoul::anomaly)
    ).apply(i, CreatureSoul::new));

    /** Marker for "not yet created"; replaced on first real use. */
    public static final CreatureSoul UNBORN = new CreatureSoul(0, 0, 0f, Origin.OTHER, false);
    public boolean unborn() { return capacity <= 0; }

    /**
     * Rolls a new individual. {@code base} is the species-typical capacity (see SoulProfiles); {@code seed}
     * makes the roll reproducible (the entity's UUID bits, so a creature always rolls the same soul).
     */
    public static CreatureSoul roll(int base, Origin origin, long seed) {
        Random r = new Random(seed);
        double potential = Math.exp(r.nextGaussian() * SPREAD);
        potential = Math.max(POTENTIAL_MIN, Math.min(POTENTIAL_MAX, potential));
        boolean anomaly = r.nextDouble() < ANOMALY_CHANCE;
        if (anomaly) potential *= ANOMALY_MIN + r.nextDouble() * (ANOMALY_MAX - ANOMALY_MIN);
        int capacity = (int) Math.max(1, Math.min(Integer.MAX_VALUE / 4, Math.round(base * potential)));
        boolean constructed = origin == Origin.SPAWNER || origin == Origin.COMMAND;
        int current = constructed ? (int) Math.round(capacity * CONSTRUCTED_RESERVE) : capacity;
        return new CreatureSoul(capacity, current, (float) potential, origin, anomaly);
    }

    public CreatureSoul withCurrent(int value) { return new CreatureSoul(capacity, Math.max(0, value), potential, origin, anomaly); }
    public CreatureSoul withCapacity(int value) { return new CreatureSoul(Math.max(1, value), current, potential, origin, anomaly); }
}
