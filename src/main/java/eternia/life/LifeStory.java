package eternia.life;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.Optional;
import java.util.UUID;
import net.minecraft.core.UUIDUtil;

/**
 * What a creature has lived through, saved on the creature beside its {@link CreatureSoul}: how long it has lived,
 * what it has eaten and who hurt it. Capacity is always worked out from this record, so a creature in an unloaded
 * area costs nothing: the time it missed is added in one step when it is next loaded.
 *
 * PROVISIONAL BALANCE: the growth curve, caps and hunger are first playtest values.
 *
 * @param born   capacity it was born with; 0 marks a story not begun
 * @param lived  ticks it has been alive (loaded or not)
 * @param seen   game time up to which {@code lived} is counted
 * @param eaten  Tao taken from prey and made its own
 * @param meals  how many creatures it has killed and eaten
 * @param fedAt  game time of the last meal
 * @param slayer whether it has killed a player
 * @param grudge the player who last hurt it, remembered until {@code grudgeUntil}
 */
public record LifeStory(int born, long lived, long seen, int eaten, int meals, long fedAt, boolean slayer, Optional<UUID> grudge, long grudgeUntil) {
    public static final long DAY = 24000;
    /** Growth from living: +25% of birth capacity times the square root of the days lived (1 day 1.25x, 16 days 2x, 64 days 3x). */
    public static final double LIVING = 0.25;
    /** An animal's growth ends here, a monster's here. Dragons have no cap: eating prey is how they rose to power (canon). */
    public static final double ANIMAL_CAP = 3, MONSTER_CAP = 5, NO_CAP = Double.MAX_VALUE;
    /** The young hold this share of the Tao they will have when grown. */
    public static final double YOUNG = 0.3;
    /** Lost Tao comes back at this share of capacity per day. */
    public static final double RECOVERY = 0.5;
    /** Growth from which a creature counts as seasoned. */
    public static final double SEASONED = 1.5;

    public static final LifeStory UNWRITTEN = new LifeStory(0, 0, 0, 0, 0, 0, false, Optional.empty(), 0);
    public boolean unwritten() { return born <= 0; }

    public static final MapCodec<LifeStory> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
        Codec.INT.fieldOf("born").forGetter(LifeStory::born),
        Codec.LONG.fieldOf("lived").forGetter(LifeStory::lived),
        Codec.LONG.fieldOf("seen").forGetter(LifeStory::seen),
        Codec.INT.optionalFieldOf("eaten", 0).forGetter(LifeStory::eaten),
        Codec.INT.optionalFieldOf("meals", 0).forGetter(LifeStory::meals),
        Codec.LONG.fieldOf("fed").forGetter(LifeStory::fedAt),
        Codec.BOOL.optionalFieldOf("slayer", false).forGetter(LifeStory::slayer),
        UUIDUtil.CODEC.optionalFieldOf("grudge").forGetter(LifeStory::grudge),
        Codec.LONG.optionalFieldOf("grudge_until", 0L).forGetter(LifeStory::grudgeUntil)
    ).apply(i, LifeStory::new));

    /** Counts the time since it was last seen, however long that was. A clock that ran backwards counts as nothing. */
    public LifeStory until(long now) { return new LifeStory(born, lived + Math.max(0, now - seen), now, eaten, meals, fedAt, slayer, grudge, grudgeUntil); }

    public LifeStory fed(int tao, long now, boolean player) {
        return new LifeStory(born, lived, seen, (int) Math.min(CreatureSoul.MAX_FINITE, (long) eaten + Math.max(0, tao)), meals + 1, now, slayer || player, grudge, grudgeUntil);
    }

    /** A body that has just gained new flesh: not hungry yet, and its meals are counted afresh. What it grew stays. */
    public LifeStory sated(long now) { return new LifeStory(born, lived, seen, eaten, 0, now, slayer, grudge, grudgeUntil); }

    /** Has eaten its fill of someone else's kill: no Tao, no meal of its own. */
    public LifeStory sharing(long now) { return new LifeStory(born, lived, seen, eaten, meals, now, slayer, grudge, grudgeUntil); }

    public LifeStory resenting(UUID who, long until) { return new LifeStory(born, lived, seen, eaten, meals, fedAt, slayer, Optional.of(who), until); }
    public LifeStory forgiving() { return new LifeStory(born, lived, seen, eaten, meals, fedAt, slayer, Optional.empty(), 0); }
    public boolean resents(UUID who, long now) { return now < grudgeUntil && grudge.isPresent() && grudge.get().equals(who); }

    /** A predator hunts again a day after its last meal. */
    public boolean hungry(long now) { return now - fedAt >= DAY; }

    /** How much stronger than at birth, never above {@code cap}. {@code ages} is false for spawner- and command-made creatures: only prey strengthens those. */
    public double growth(double cap, boolean ages) {
        if (born <= 0) return 1;
        double g = 1 + (ages ? LIVING * Math.sqrt(lived / (double) DAY) : 0) + eaten / (double) born;
        return Math.min(cap, g);
    }

    public int capacity(double cap, boolean ages, boolean young) {
        return (int) Math.max(1, Math.min(CreatureSoul.MAX_FINITE, Math.round(born * growth(cap, ages) * (young ? YOUNG : 1))));
    }
}
