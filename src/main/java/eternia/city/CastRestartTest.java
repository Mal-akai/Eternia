package eternia.city;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;
import java.util.UUID;
import net.minecraft.server.level.ServerLevel;

/** CI-only fresh-world/restart check. Never invokes /capital rebuild; the ordinary generation path must finish. */
final class CastRestartTest {
    private static long loaded = -1;
    private static boolean finished;
    private CastRestartTest() {}

    static void tick(ServerLevel l) {
        if (finished || !Capital.ready(l) || !Capital.modern(l)) return;
        if (loaded < 0) {
            loaded = l.getGameTime();
            command(l, "forceload add -128 -128 127 127");
        }
        if (l.getGameTime() - loaded < 400 || l.getGameTime() % 100 != 0) return;
        Map<String, UUID> cast = Citizens.principalSnapshot(l);
        if (cast.isEmpty()) {
            if (l.getGameTime() - loaded > 2400) throw new IllegalStateException("Veyr principal roster did not load");
            return;
        }
        if (cast.size() != 33) throw new IllegalStateException("Expected 33 principals, got " + cast.size());
        try {
            var marker = Path.of("veyr-cast-ci-uuids.txt");
            var lines = cast.entrySet().stream().map(e -> e.getKey() + "=" + e.getValue()).toList();
            boolean restart = Files.exists(marker);
            if (restart && !Files.readAllLines(marker).equals(lines)) throw new IllegalStateException("Veyr principals changed UUID after restart");
            if (!restart) Files.write(marker, lines);
            finished = true;
            System.out.println("Eternia cast " + (restart ? "restart" : "fresh") + " OK: " + cast.size() + " unique named citizens");
            command(l, "stop");
        } catch (java.io.IOException ex) { throw new IllegalStateException("Veyr cast test marker", ex); }
    }

    private static void command(ServerLevel l, String command) {
        var server = l.getServer();
        server.getCommands().performPrefixedCommand(server.createCommandSourceStack().withSuppressedOutput(), command);
    }
}
