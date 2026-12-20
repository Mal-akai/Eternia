package eternia.dev;

import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.Minecraft;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonInfo;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Client-only launch-test driver (only with -Deternia.smoke=true). Plays a short script through Minecraft's own
 * keyboard and mouse handlers (the same entry points real input reaches), so key bindings and screen clicks are
 * exercised end to end. Each step logs "Eternia UI step NAME"; the launch script screenshots it.
 * Coordinates assume the test window (854x480 pixels, GUI scale 2).
 */
public final class SmokeClient {
    private SmokeClient() {}
    private static final Logger LOG = LoggerFactory.getLogger("EterniaSmoke");
    private static int ticks = -1, step;
    private static final int SCALE = 2, GW = 427, GH = 240;

    public static void tick(net.neoforged.neoforge.client.event.ClientTickEvent.Post e) {
        var mc = Minecraft.getInstance();
        if (mc.player == null || mc.level == null) return;
        if (ticks < 0) { ticks = 0; LOG.info("Eternia smoke: key codes J={} K={} R={} mouse left={} right={}  character key bound to {}", InputConstants.KEY_J, InputConstants.KEY_K, InputConstants.KEY_R, InputConstants.MOUSE_BUTTON_LEFT, InputConstants.MOUSE_BUTTON_RIGHT,
            keyName("key.eternia.character")); }
        if (++ticks < 700 || ticks % 50 != 0) return;
        int cw = eternia.codex.Codex.contentW(GW), ch = eternia.codex.Codex.contentH(GH);
        int cx = eternia.codex.Codex.contentX(), cy = eternia.codex.Codex.contentY();
        double cs = Math.min(1, Math.min((cw - 8.0) / 358, (ch - 8.0) / 230));
        double ox = cx + (cw - 358 * cs) / 2, oy = cy + (ch - 230 * cs) / 2;
        int[] vigor = eternia.progress.ProgressClient.nodeCentre("hale_vessel", cw, ch);
        switch (step++) {
            case 0 -> log(mc, "01-world");
            case 1 -> { key(mc, InputConstants.KEY_J); log(mc, "02-codex-character"); }
            case 2 -> { click(mc, ox + (10 + 84 + 41) * cs, oy + 33 * cs); log(mc, "03-character-resistances"); }
            case 3 -> { click(mc, ox + (10 + 2 * 84 + 41) * cs, oy + 33 * cs); log(mc, "04-character-stats"); }
            case 4 -> { section(mc, eternia.codex.Codex.ARTS); log(mc, "05-soul-tree"); }
            case 5 -> { move(mc, cx + vigor[0], cy + vigor[1]); log(mc, "06-soul-tree-hover"); }
            case 6 -> { click(mc, cx + vigor[0], cy + vigor[1]); log(mc, "07-soul-tree-bought"); }
            case 7 -> { section(mc, eternia.codex.Codex.SOUL); log(mc, "08-soul"); }
            case 8 -> { section(mc, eternia.codex.Codex.BESTIARY); click(mc, cx + 40, cy + 22 + 2 * 12 + 4); log(mc, "09-bestiary"); }
            case 9 -> { section(mc, eternia.codex.Codex.GUIDE); log(mc, "10-guide"); }
            case 10 -> { LOG.info("Eternia smoke: client sees nodes {}", eternia.progress.ProgressClient.ownedForTest()); key(mc, InputConstants.KEY_ESCAPE); log(mc, "11-closed"); }
            case 11 -> { key(mc, InputConstants.KEY_K); log(mc, "12-k-opens-soul-tree"); }
            case 12 -> { key(mc, InputConstants.KEY_ESCAPE); LOG.info("Eternia UI step done"); }
            default -> {}
        }
    }

    private static void section(Minecraft mc, int i) {
        click(mc, eternia.codex.Codex.sectionX() + 20, eternia.codex.Codex.sectionY(i) + 10);
    }

    private static String keyName(String id) {
        var k = net.minecraft.client.KeyMapping.get(id);
        return k == null ? "(not registered)" : k.getTranslatedKeyMessage().getString();
    }

    private static void log(Minecraft mc, String name) {
        var s = mc.gui.screen();
        String extra = s instanceof eternia.codex.Codex c ? " section " + c.section() + (c.character() == null ? "" : " with " + c.character().getClass().getSimpleName()) : "";
        LOG.info("Eternia UI step {} (screen: {}{})", name, s == null ? "none" : s.getClass().getSimpleName() + " '" + s.getTitle().getString() + "'", extra);
    }

    private static void key(Minecraft mc, int code) {
        long w = mc.getWindow().handle();
        mc.keyboardHandler.keyPress(w, 1, new KeyEvent(code, 0, 0));
        mc.keyboardHandler.keyPress(w, 0, new KeyEvent(code, 0, 0));
    }

    private static void move(Minecraft mc, double gx, double gy) {
        mc.mouseHandler.onMove(mc.getWindow().handle(), gx * SCALE, gy * SCALE, 0, 0);
    }

    private static void click(Minecraft mc, double gx, double gy) {
        move(mc, gx, gy);
        long w = mc.getWindow().handle();
        mc.mouseHandler.onButton(w, new MouseButtonInfo(InputConstants.MOUSE_BUTTON_LEFT, 0), 1);
        mc.mouseHandler.onButton(w, new MouseButtonInfo(InputConstants.MOUSE_BUTTON_LEFT, 0), 0);
    }
}
