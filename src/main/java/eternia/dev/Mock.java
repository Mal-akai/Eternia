package eternia.dev;

import com.mojang.authlib.GameProfile;
import io.netty.channel.embedded.EmbeddedChannel;
import java.util.UUID;
import net.minecraft.network.Connection;
import net.minecraft.network.protocol.PacketFlow;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.CommonListenerCookie;
import net.minecraft.world.level.GameType;
import net.neoforged.neoforge.network.registration.NetworkRegistry;

/** Launch tests only: players nobody is behind, for rules that need one or two of them on a server without a client. */
public final class Mock {
    private Mock() {}
    private static final String NAME = "mock_";

    public static ServerPlayer join(ServerLevel l, String name, double x, double y, double z) {
        var cookie = CommonListenerCookie.createInitial(new GameProfile(UUID.randomUUID(), NAME + name), false);
        var p = new ServerPlayer(l.getServer(), l, cookie.gameProfile(), cookie.clientInformation());
        return enter(l, p, cookie, x, y, z);
    }
    private static ServerPlayer enter(ServerLevel l, ServerPlayer p, CommonListenerCookie cookie, double x, double y, double z) {
        var connection = new Connection(PacketFlow.SERVERBOUND);
        new EmbeddedChannel(connection);
        NetworkRegistry.configureMockConnection(connection);
        l.getServer().getPlayerList().placeNewPlayer(connection, p, cookie);
        p.setGameMode(GameType.SURVIVAL);
        p.connection.markClientLoaded(); p.hasChangedDimension(); p.setInvulnerableTime(0);   // a joining player cannot be touched yet
        eternia.artisans.PlayerPoints.journal(p).putBoolean("created", true);   // past the White Room, where nothing can hurt them
        p.teleportTo(l, x, y, z, java.util.Set.of(), 0, 0, true);
        p.connection.markClientLoaded(); p.hasChangedDimension();
        return p;
    }
    /** The same player leaves and comes back, through what the world saves of them. */
    public static ServerPlayer again(ServerPlayer p) {
        var l = p.level(); var server = l.getServer(); var cookie = CommonListenerCookie.createInitial(p.getGameProfile(), false);
        double x = p.getX(), y = p.getY(), z = p.getZ();
        out(p);
        var back = new ServerPlayer(server, l, cookie.gameProfile(), cookie.clientInformation());
        server.getPlayerList().loadPlayerData(new net.minecraft.server.players.NameAndId(cookie.gameProfile()))
            .ifPresent(saved -> back.load(net.minecraft.world.level.storage.TagValueInput.create(net.minecraft.util.ProblemReporter.DISCARDING, l.registryAccess(), saved)));
        return enter(l, back, cookie, x, y, z);
    }
    public static boolean is(net.minecraft.world.entity.Entity e) { return e.getScoreboardName().startsWith(NAME); }
    /** Gone for good, with everything the world knew of them. */
    public static void leave(ServerPlayer p) { out(p); eternia.artisans.PlayerPoints.forget(p); }
    private static void out(ServerPlayer p) { p.level().getServer().getPlayerList().remove(p); }
}
