package eternia.admin;

import java.util.concurrent.ThreadLocalRandom;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.level.LevelEvent;

/**
 * Gives a struggling server room to breathe. Most of a busy server's time goes to wild creatures: thirty players far apart bring
 * thousands. When a tick takes longer than {@link #FULL}, fewer new ones appear, and none at all from {@link #TOO_MUCH} on. Those
 * far from everybody vanish by themselves as always, so the server recovers within a minute or two. Citizens, pets, farm animals,
 * bosses, dungeons and events are not touched.
 */
final class Breather {
    private Breather() {}
    /** Milliseconds of the 50 that a tick has. */
    static final double FULL = 38, TOO_MUCH = 46;

    static void register() {
        NeoForge.EVENT_BUS.addListener((LevelEvent.PotentialSpawns e) -> {
            if (e.getLevel() instanceof ServerLevel l && l.getServer().isDedicatedServer() && ThreadLocalRandom.current().nextDouble() < held(ms(l.getServer()))) e.setCanceled(true);
        });
    }
    static double ms(MinecraftServer server) { return server.getAverageTickTimeNanos() / 1e6; }
    /** The part of new wild creatures that stays away, 0 to 1. */
    static double held(double ms) { return Math.clamp((ms - FULL) / (TOO_MUCH - FULL), 0, 1); }
}
