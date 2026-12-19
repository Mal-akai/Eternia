package eternia.life;

/**
 * The one contract every soul-bearing thing exposes to the rest of Eternia: players, creatures, dragons,
 * future races. Abilities, kill transfer, soul devouring, appraisal and healing all work through this,
 * so no module needs its own energy system.
 *
 * Capacity = maximum Tao (the soul's size; drives spiritual and physical health).
 * Current  = spendable Tao reserve. Spending current never reduces capacity.
 */
public interface SoulView {
    int capacity();
    int current();
    /** Removes up to {@code amount} current Tao and returns how much was actually taken. */
    int drain(int amount);
    /**
     * Adds Tao that came from a real source (a kill, food, absorption). Returns how much was accepted.
     * {@code overflow} allows exceeding capacity (over-saturation), as kills and soul devouring can.
     */
    int receive(int amount, boolean overflow);
    /** Innate strength relative to the species norm (1 = typical). Players report 1 until races exist. */
    default float potential() { return 1f; }
}
