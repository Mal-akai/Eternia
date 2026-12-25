package eternia.combat;

import net.minecraft.world.entity.player.Player;

/** A sword whose right-click sometimes does something else than raise a guard. */
public interface SwordPower {
    /** Whether this right-click uses the sword's own power (so the sword does not guard). */
    boolean powerOnUse(Player p);
}
