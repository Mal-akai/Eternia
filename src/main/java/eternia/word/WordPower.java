package eternia.word;

import java.util.List;
import net.minecraft.server.level.ServerPlayer;

/**
 * Everything a Word gives: a list of abilities ("expressions") over its verb. Each unlocks at a Word stage
 * (1 = True Soul, 2 = Enlightened) and grows stronger once the Word is Enlightened. Paid in Tao.
 * PROVISIONAL BALANCE throughout.
 */
public record WordPower(String word, List<Expression> expressions) {
    /** {@code cast} returns false if nothing could be affected (then nothing is paid). */
    @FunctionalInterface
    public interface Cast { boolean apply(ServerPlayer player, boolean enlightened); }

    /** One ability of a Word. {@code enlightened} describes how it changes once the Word is Enlightened ("" = only stronger). */
    public record Expression(String name, String description, String enlightened, int stage, int cost, int cooldownTicks, Cast cast) {}

    /** The abilities usable at a Word stage, in order. */
    public List<Expression> usable(int stage) { return expressions.stream().filter(e -> e.stage() <= stage).toList(); }
}
