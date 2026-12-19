package eternia.dev;

import net.minecraft.server.MinecraftServer;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.server.ServerStartedEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import org.slf4j.Logger;

/**
 * Automated launch test support, active only with -Deternia.smoke=true (set by the CI smoke run, never in
 * normal play).
 * On server start it summons a Rig Test creature at the world spawn and hurts it every few seconds so the
 * client exercises the model renderer and the bite animation; the renderer logs once it has drawn it.
 */
public final class Smoke {
    public static final boolean ACTIVE = Boolean.getBoolean("eternia.smoke");
    public static final Logger LOG = org.slf4j.LoggerFactory.getLogger("EterniaSmoke");
    private Smoke() {}

    public static void install() {
        if (!ACTIVE) return;
        LOG.info("Eternia smoke test mode active");
        NeoForge.EVENT_BUS.addListener(Smoke::started);
        NeoForge.EVENT_BUS.addListener(Smoke::tick);
    }

    private static void run(MinecraftServer server, String command) {
        server.getCommands().performPrefixedCommand(server.createCommandSourceStack().withSuppressedOutput(), command);
    }

    private static void started(ServerStartedEvent e) {
        // Eternia's custom dimensions make vanilla flag the world as "experimental" and ask once before opening
        // it in singleplayer. Pre-confirm so the automated client can open the test world without a click.
        if (e.getServer().getWorldData() instanceof net.minecraft.world.level.storage.PrimaryLevelData data) data.withConfirmedWarning(true);
        run(e.getServer(), "forceload add ~ ~");
        run(e.getServer(), "summon eternia:rig_test ~ ~1 ~2");
        run(e.getServer(), "summon eternia:graybox_dragon ~6 ~1 ~6");
        run(e.getServer(), "save-all flush");
        LOG.info("Eternia smoke: summoned rig_test at spawn");
    }

    private static void tick(ServerTickEvent.Post e) {
        if (e.getServer().getTickCount() % 60 == 0) run(e.getServer(), "damage @e[type=eternia:rig_test,limit=3] 1");
    }
}
