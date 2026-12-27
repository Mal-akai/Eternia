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
    static boolean is(net.minecraft.world.entity.Entity e) { return e.getScoreboardName().startsWith(NAME); }
    public static void leave(ServerPlayer p) { p.level().getServer().getPlayerList().remove(p); }
}
