package eternia.power;

import eternia.power.mixin.AttributeLimit;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.attributes.RangedAttribute;

/**
 * Minecraft stops every creature at 1,024 health. Dragons are meant to grow to 250,000, so the ceiling is raised.
 * Only the ceiling moves: nothing gains health unless something gives it more. Runs on client and server alike.
 */
public final class Limits {
    private Limits() {}
    /** The most health a dragon profile may ask for (see Profiles), with room for well-fed, small clutches. */
    public static final double MAX_HEALTH = 2_000_000;

    public static void raise() {
        // Another mod may have raised it further already; never lower it.
        if (Attributes.MAX_HEALTH.value() instanceof RangedAttribute health && health.getMaxValue() < MAX_HEALTH)
            ((AttributeLimit) health).eternia$setMaxValue(MAX_HEALTH);
    }
}
