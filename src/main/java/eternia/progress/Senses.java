package eternia.progress;

import net.minecraft.server.level.ServerPlayer;

/** The two senses of {@link Sight}, for races that are born with them. */
public final class Senses {
    private Senses() {}
    public static boolean mana(ServerPlayer p) { return Sight.start(p, Sight.Kind.MANA, 600); }
    public static boolean tao(ServerPlayer p) { return Sight.start(p, Sight.Kind.TAO, 600); }
}
