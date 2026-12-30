package eternia.text;

import net.minecraft.client.Minecraft;
import net.minecraft.util.ARGB;
import net.neoforged.neoforge.client.event.RenderGuiLayerEvent;
import net.neoforged.neoforge.client.gui.VanillaGuiLayers;

/** Minecraft draws the notice above the hotbar in one line, however long it is. Ours that are wider than the screen get as many lines as they need. */
public final class Notices {
    private Notices() {}

    public static void draw(RenderGuiLayerEvent.Pre e) {
        if (!e.getName().equals(VanillaGuiLayers.OVERLAY_MESSAGE) || e.isCanceled()) return;
        var mc = Minecraft.getInstance();
        var hud = mc.gui.hud;
        var g = e.getGuiGraphics();
        int wide = g.guiWidth() - 24;
        if (hud.overlayMessageString == null || hud.overlayMessageTime <= 0 || mc.font.width(hud.overlayMessageString) <= wide) return;
        e.setCanceled(true);
        int alpha = Math.min(255, (int) ((hud.overlayMessageTime - e.getPartialTick().getGameTimeDeltaPartialTick(false)) * 255 / 20));
        if (alpha <= 0) return;
        // Lines of about the same length read better than a full one and a single word.
        int lines = mc.font.split(hud.overlayMessageString, wide).size(), width = mc.font.width(hud.overlayMessageString) / lines;
        var text = mc.font.split(hud.overlayMessageString, wide);
        for (int w = width; w < wide; w += 8) {
            var even = mc.font.split(hud.overlayMessageString, w);
            if (even.size() == lines) { text = even; break; }
        }
        g.nextStratum();
        int y = g.guiHeight() - Math.max(Math.max(hud.leftHeight, hud.rightHeight) + 9, 68) - 4 - (text.size() - 1) * 10;
        for (var line : text) {
            int w = mc.font.width(line), x = (g.guiWidth() - w) / 2;
            g.fill(x - 2, y - 1, x + w + 2, y + 9, ARGB.color(alpha / 3, 0));
            g.text(mc.font, line, x, y, ARGB.white(alpha), true);
            y += 10;
        }
    }
}
