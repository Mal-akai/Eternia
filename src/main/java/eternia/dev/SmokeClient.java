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
        double cs = Math.min(1, Math.min((GW - 8.0) / 358, (GH - 8.0) / 230));
        double ox = (GW - 358 * cs) / 2, oy = (GH - 230 * cs) / 2;
        int cw = Math.max(30, (GW - 60) / 8), ch = Math.max(32, (GH - 100) / 4);
        int vx = 30 + (cw - 22) / 2 + 11, vy = 44 + ch + (ch - 22) / 2 + 11;
        switch (step++) {
            case 0 -> log(mc, "01-world");
            case 1 -> { key(mc, InputConstants.KEY_J); log(mc, "02-character"); }
            case 2 -> { click(mc, ox + (10 + 84 + 41) * cs, oy + 33 * cs); log(mc, "03-character-tab1"); }
            case 3 -> { click(mc, ox + (10 + 2 * 84 + 41) * cs, oy + 33 * cs); log(mc, "03-character-tab2"); }
            case 4 -> { click(mc, ox + (10 + 3 * 84 + 41) * cs, oy + 33 * cs); log(mc, "03-character-tab3"); }
            case 5 -> { key(mc, InputConstants.KEY_ESCAPE); log(mc, "04-closed"); }
            case 6 -> { key(mc, InputConstants.KEY_K); log(mc, "05-tree"); }
            case 7 -> { move(mc, vx, vy); log(mc, "06-tree-hover"); }
            case 8 -> { click(mc, vx, vy); log(mc, "07-tree-bought"); }
            case 9 -> { LOG.info("Eternia smoke: client sees nodes {}", eternia.progress.ProgressClient.ownedForTest()); key(mc, InputConstants.KEY_ESCAPE); log(mc, "08-closed"); }
            case 10 -> LOG.info("Eternia UI step done");
            default -> {}
        }
    }

    private static String keyName(String id) {
        var k = net.minecraft.client.KeyMapping.get(id);
        return k == null ? "(not registered)" : k.getTranslatedKeyMessage().getString();
    }

    private static void log(Minecraft mc, String name) {
        var s = mc.gui.screen();
        LOG.info("Eternia UI step {} (screen: {})", name, s == null ? "none" : s.getClass().getSimpleName() + " '" + s.getTitle().getString() + "'");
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
