package eternia.admin;

import java.util.concurrent.ThreadLocalRandom;
import net.minecraft.server.MinecraftServer;
import net.neoforged.neoforge.server.ServerLifecycleHooks;

/**
 * Gives a struggling server room to breathe. Most of a busy server's time goes to wild creatures: thirty players far apart bring
 * thousands. When a tick takes longer than {@link #FULL}, fewer new ones appear, and none at all from {@link #TOO_MUCH} on. Those
 * far from everybody vanish by themselves as always, so the server recovers within a minute or two. Citizens, pets, farm animals,
 * bosses, dungeons and events are not touched.
 */
public final class Breather {
    private Breather() {}
    /** Milliseconds of the 50 that a tick has. */
    static final double FULL = 38, TOO_MUCH = 46;

    /** Whether wild creatures get no turn to appear in this tick. Asked only on dedicated servers. */
    public static boolean rests() {
        var server = ServerLifecycleHooks.getCurrentServer();
        return server != null && ThreadLocalRandom.current().nextDouble() < held(ms(server));
    }
    static double ms(MinecraftServer server) { return server.getAverageTickTimeNanos() / 1e6; }
    /** The part of new wild creatures that stays away, 0 to 1. */
    static double held(double ms) { return Math.clamp((ms - FULL) / (TOO_MUCH - FULL), 0, 1); }
}
