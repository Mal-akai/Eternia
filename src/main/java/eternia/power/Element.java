package eternia.power;

/**
 * Elemental character of an attack, spell or ability. Shared by every source of damage so resistances,
 * barriers and affinities can read one value. Replaces Tensura's {@code Element} (crosswalk #12).
 * PROVISIONAL: the final element list follows the affinity canon (Light and Darkness are primordial).
 */
public enum Element {
    NONE, FIRE, WATER, ICE, WIND, EARTH, LIGHTNING, LIGHT, DARKNESS, SOUND, SPACE;

    public boolean magical() { return this != NONE; }
}
