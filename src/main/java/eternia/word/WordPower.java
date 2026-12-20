package eternia.word;

import net.minecraft.server.level.ServerPlayer;

/**
 * The direct power a Word gives over its verb. Two forms: True Soul (revealed) and Enlightened (stronger, often
 * wider). Paid in Tao. {@code cast} returns false if nothing could be affected (then nothing is paid).
 * PROVISIONAL BALANCE throughout.
 */
public record WordPower(String word, String trueSoul, String enlightened, int cost, int cooldownTicks, Cast cast) {
    @FunctionalInterface
    public interface Cast { boolean apply(ServerPlayer player, boolean enlightened); }
}
