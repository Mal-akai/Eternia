package eternia.progress;

import net.minecraft.server.level.ServerPlayer;

/**
 * One active ability. Every ability in Eternia (from the skill tree, a race, an item, a relic or a creature
 * power later) is described the same way: what it costs, how long it recharges, and what it does.
 * {@code cast} returns false if it could not take effect (nothing is then paid or put on cooldown).
 */
public record Ability(String id, String name, String description, Fuel fuel, int cost, int cooldownTicks, Effect cast) {
    public PowerRarity.Rating rarity() { return PowerRarity.skill(id); }
    public PowerAuthority.Entry authority() { return PowerAuthority.skill(id); }

    /** What pays for it (canon: martial arts → Stamina, Magika → Mana, native expressions → Tao). */
    public enum Fuel { STAMINA, MANA, TAO }

    @FunctionalInterface
    public interface Effect { boolean apply(ServerPlayer player); }
}
