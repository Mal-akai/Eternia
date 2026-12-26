package eternia.life;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.Random;
import java.util.UUID;

/**
 * A non-player creature's soul, saved with the entity and created the first time anything needs it.
 *
 * Canon (Foundations, author clarification 19 Dec 2026): everything has a soul; capacity varies greatly and
 * nearly randomly between individuals, with size only a loose clue; some souls have infinite capacity; kills
 * transfer only part of the available energy; the soul's identity is separate from its energy and survives
 * death, travelling to Gaia's artificial sun to recover until reincarnation.
 *
 * So the record keeps a persistent soul identity ({@code soulId}) apart from its energy (capacity/current).
 * The three aspects (Ego, Spirituality, Body) are not modelled yet; soulId is the hook they will attach to.
 *
 * PROVISIONAL BALANCE: the variation curve, anomaly odds and constructed reserve are first playtest values.
 */
public record CreatureSoul(UUID soulId, int capacity, int current, float potential, Origin origin, boolean anomaly, boolean unbounded) {
    public enum Origin { NATURAL, SPAWNER, BRED, EGG, COMMAND, OTHER }

    /** Log-normal spread of individuals around the species prior: wide, because capacity is nearly random. */
    public static final double SPREAD = 0.6;
    /** Chance an individual is a born anomaly (outclasses its kind), and the extra strength anomalies get. */
    public static final double ANOMALY_CHANCE = 0.003, ANOMALY_MIN = 3.0, ANOMALY_MAX = 8.0;
    /** Ordinary potential bounds; anomalies may exceed the upper one. */
    public static final double POTENTIAL_MIN = 0.1, POTENTIAL_MAX = 5.0;
    /** Share of capacity a spawner/command-made creature starts with (no prey eaten, no life lived). */
    public static final double CONSTRUCTED_RESERVE = 0.2;

    public static final MapCodec<CreatureSoul> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
        net.minecraft.core.UUIDUtil.CODEC.fieldOf("soul").forGetter(CreatureSoul::soulId),
        Codec.INT.fieldOf("capacity").forGetter(CreatureSoul::capacity),
        Codec.INT.fieldOf("current").forGetter(CreatureSoul::current),
        Codec.FLOAT.fieldOf("potential").forGetter(CreatureSoul::potential),
        Codec.STRING.xmap(Origin::valueOf, Origin::name).fieldOf("origin").forGetter(CreatureSoul::origin),
        Codec.BOOL.optionalFieldOf("anomaly", false).forGetter(CreatureSoul::anomaly),
        Codec.BOOL.optionalFieldOf("unbounded", false).forGetter(CreatureSoul::unbounded)
    ).apply(i, CreatureSoul::new));

    /** Marker for "not yet created"; replaced on first real use. */
    public static final CreatureSoul UNBORN = new CreatureSoul(new UUID(0, 0), 0, 0, 0f, Origin.OTHER, false, false);
    public boolean unborn() { return capacity <= 0; }

    /**
     * Rolls a new individual. {@code prior} is the species-typical capacity (a weak prior, see SoulProfiles);
     * {@code seed} makes the roll reproducible. Unbounded capacity is never rolled: only authored content
     * (a specific dragon, a sacred tree) may grant it, because its rules are not yet defined.
     */
    public static CreatureSoul roll(int prior, Origin origin, long seed) {
        Random r = new Random(seed);
        double potential = Math.exp(r.nextGaussian() * SPREAD);
        potential = Math.max(POTENTIAL_MIN, Math.min(POTENTIAL_MAX, potential));
        boolean anomaly = r.nextDouble() < ANOMALY_CHANCE;
        if (anomaly) potential *= ANOMALY_MIN + r.nextDouble() * (ANOMALY_MAX - ANOMALY_MIN);
        int capacity = (int) Math.max(1, Math.min(MAX_FINITE, Math.round(prior * potential)));
        boolean constructed = origin == Origin.SPAWNER || origin == Origin.COMMAND;
        int current = constructed ? (int) Math.round(capacity * CONSTRUCTED_RESERVE) : capacity;
        return new CreatureSoul(new UUID(r.nextLong(), r.nextLong()), capacity, current, (float) potential, origin, anomaly, false);
    }

    /**
     * People are born alike: nearly everyone holds what their kind holds. About one in 40 is gifted and one in 400 a
     * born hero; {@link Folk} reads which from the potential.
     */
    public static final double GIFTED_CHANCE = 0.025, HERO_CHANCE = 0.0025, GIFTED_FROM = 2.5, HERO_FROM = 8;
    public static CreatureSoul rollPerson(int prior, Origin origin, long seed) {
        Random r = new Random(seed);
        double luck = r.nextDouble();
        double potential = luck < HERO_CHANCE ? 10 + r.nextDouble() * 10 : luck < HERO_CHANCE + GIFTED_CHANCE ? 3 + r.nextDouble() * 3 : 0.9 + r.nextDouble() * 0.2;
        int capacity = (int) Math.max(1, Math.round(prior * potential));
        return new CreatureSoul(new UUID(r.nextLong(), r.nextLong()), capacity, capacity, (float) potential, origin, potential >= HERO_FROM, false);
    }

    /** Largest finite capacity we store; far below int overflow. Unbounded souls use the flag, never a sentinel. */
    public static final int MAX_FINITE = 1_000_000_000;

    public CreatureSoul withCurrent(int value) { return new CreatureSoul(soulId, capacity, Math.max(0, value), potential, origin, anomaly, unbounded); }
    public CreatureSoul withCapacity(int value) { return new CreatureSoul(soulId, Math.max(1, Math.min(MAX_FINITE, value)), current, potential, origin, anomaly, unbounded); }
    public CreatureSoul asUnbounded() { return new CreatureSoul(soulId, capacity, current, potential, origin, anomaly, true); }
}
