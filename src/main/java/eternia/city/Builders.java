package eternia.city;

import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import eternia.city.town.Town;
import com.mojang.logging.LogUtils;
import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.TicketType;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

/** How the cities are built without stopping the game: how long per tick, which land to ask for, and how a block is laid. */
public final class Builders {
    private Builders() {}
    private static final TicketType HOLD = new TicketType(200L, TicketType.FLAG_LOADING);
    private static final double MS = 1_000_000;

    /**
     * Nanoseconds of this tick that a city may use. With nobody online it takes most of the tick, so that a new world is
     * finished soon. With players it takes half of what the server has to spare, between {@code least} and {@code most}.
     */
    public static long budget(MinecraftServer server, long least, long most) {
        if (server.getPlayerCount() == 0) return (long) (30 * MS);
        double spare = 42 * MS - server.getAverageTickTimeNanos();
        return (long) Math.clamp(spare / 2, least, most);
    }

    /** How many chunks to have ready: many while nobody is online, few while players need the land they walk on. */
    public static int ahead(MinecraftServer server) { return server.getPlayerCount() == 0 ? 48 : 8; }

    /** Whether this chunk and the eight round it are there. Asks for them if not, and never waits. */
    public static boolean there(ServerLevel l, int x, int z) {
        var source = l.getChunkSource();
        for (int a = -1; a <= 1; a++) for (int b = -1; b <= 1; b++) if (source.getChunkNow(x + a, z + b) == null) { ask(l, x, z); return false; }
        return true;
    }
    /** Keeps a chunk and its neighbours for ten seconds, and has them made if they are new. */
    public static void ask(ServerLevel l, int x, int z) { l.getChunkSource().addTicketWithRadius(HOLD, new ChunkPos(x, z), 1); }

    /**
     * Lays a block and shows it to whoever is near. Unlike the game's own way it does not ask every creature in the world
     * whether its path has changed: with a thousand of them about, that took longer than the building.
     */
    public static void lay(ServerLevel l, BlockPos at, BlockState b) {
        if (!l.setBlock(at, b, Block.UPDATE_KNOWN_SHAPE | Block.UPDATE_SKIP_ON_PLACE)) return;
        l.getChunkSource().blockChanged(at);
        l.getPathTypeCache().invalidate(at);
    }

    /** Whether any city of this world is still looked for or built. The server does not go to sleep before that. */
    public static boolean busy(MinecraftServer server) {
        var l = server.overworld();
        return l != null && (Capital.generating(l) || Town.working(l));
    }

    private static boolean told;
    /** Tells whoever started a new server, on its console, when players can come. */
    public static void register() {
        NeoForge.EVENT_BUS.addListener((ServerStoppedEvent e) -> told = false);
        NeoForge.EVENT_BUS.addListener((ServerTickEvent.Post e) -> {
            var server = e.getServer();
            if (!server.isDedicatedServer() || server.getTickCount() % 40 != 20) return;
            boolean busy = busy(server);
            if (busy != told) LogUtils.getLogger().info(busy ? "ETERNIA: the six cities of this new world are being built. It takes a few minutes. Best let nobody in yet."
                    : "ETERNIA: all six cities are finished. Players can join now.");
            told = busy;
        });
    }
}
