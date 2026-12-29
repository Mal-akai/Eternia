package eternia.power;

import eternia.artisans.PlayerPoints;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

/**
 * Keeps the hearts above ten when a player leaves and comes back. Tao, race, perks and gear all raise maximum health a
 * moment after the player is loaded, and Minecraft cuts the saved health down to the plain ten hearts before that. So
 * the health is noted once a second and on leaving, and what loading cut off is given back on the first tick. A new
 * body after death, or on the way back from the End, starts just as short and is topped up the same way.
 */
public final class KeptHealth {
    private KeptHealth() {}
    private static final String KEY = "eternia_kept_health";
    private static final Map<UUID, Float> CUT = new HashMap<>();

    public static void register() {
        var bus = NeoForge.EVENT_BUS;
        bus.addListener((PlayerEvent.PlayerLoggedInEvent e) -> { if (e.getEntity() instanceof ServerPlayer p) joined(p); });
        bus.addListener((PlayerEvent.PlayerLoggedOutEvent e) -> { if (e.getEntity() instanceof ServerPlayer p && CUT.remove(p.getUUID()) == null) note(p); });
        // Dying means waking with full health, all of it. Coming back from the End keeps what they had.
        bus.addListener((PlayerEvent.Clone e) -> { if (e.getEntity() instanceof ServerPlayer p) CUT.put(p.getUUID(), e.isWasDeath() ? Float.MAX_VALUE : Math.max(0, e.getOriginal().getHealth() - p.getHealth())); });
        bus.addListener((PlayerTickEvent.Post e) -> {
            if (!(e.getEntity() instanceof ServerPlayer p)) return;
            Float cut = CUT.remove(p.getUUID());
            if (cut != null) give(p, cut);
            else if (p.tickCount % 20 == 0) note(p);
        });
    }

    static void note(ServerPlayer p) { p.getPersistentData().putFloat(KEY, p.getHealth()); }

    static void joined(ServerPlayer p) {
        float cut = p.getPersistentData().getFloatOr(KEY, 0) - p.getHealth();
        if (cut > 0 && p.isAlive()) CUT.put(p.getUUID(), cut);
    }

    private static void give(ServerPlayer p, float cut) {
        PlayerPoints.body(p);   // the gear's share is there from the player's own tick
        if (p.isAlive()) p.setHealth(Math.min(p.getMaxHealth(), p.getHealth() + cut));
    }

    /** Launch test: a half-dragon with 13 hearts keeps them through leaving, coming back and dying. */
    public static String test(ServerLevel l) {
        var at = l.getRespawnData().pos();
        var p = eternia.dev.Mock.join(l, "hearts", at.getX() + .5, l.getMaxY() - 5, at.getZ() + .5);
        try {
            PlayerPoints.journal(p).putString("race", "dragon"); PlayerPoints.body(p);
            float full = p.getMaxHealth();
            p.setHealth(full - 1);
            p = eternia.dev.Mock.again(p);
            float loaded = p.getHealth();
            p.doTick();
            float back = p.getHealth();
            var next = new ServerPlayer(l.getServer(), l, p.getGameProfile(), p.clientInformation());
            next.restoreFrom(p, false);
            Float woke = CUT.remove(p.getUUID());
            boolean ok = full == 26 && loaded <= 20 && back == full - 1 && woke != null && woke > full;
            return "hearts kept " + (ok ? "OK" : "FAILED") + ": " + (full - 1) + " of " + full + ", loaded as " + loaded + ", back to " + back + ", after death " + woke;
        } finally { eternia.dev.Mock.leave(p); }
    }
}
