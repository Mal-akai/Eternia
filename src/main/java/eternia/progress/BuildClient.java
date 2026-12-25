package eternia.progress;

import net.minecraft.client.Minecraft;
import net.neoforged.neoforge.client.event.RenderGuiLayerEvent;
import net.neoforged.neoforge.client.gui.VanillaGuiLayers;
import net.neoforged.neoforge.common.NeoForge;

/** Client only: how full the player's battery is, above the ability keys (and above the Mythic meter if both show). */
public final class BuildClient {
    private BuildClient() {}
    public static volatile BuildSync state = BuildSync.NONE;
    static void install() { NeoForge.EVENT_BUS.addListener(BuildClient::hud); }

    private static final int W = 130;

    private static void hud(RenderGuiLayerEvent.Post e) {
        if (!e.getName().equals(VanillaGuiLayers.HOTBAR)) return;
        var mc = Minecraft.getInstance();
        var s = state;
        if (s.name().isEmpty() || mc.player == null || mc.player.isSpectator() || mc.gui.hud.isHidden() || mc.getCameraEntity() != mc.player) return;
        var g = e.getGuiGraphics();
        boolean mythic = !eternia.mythic.MythicClient.state.ability().isEmpty();
        int tanks = s.kinds().size(), h = 11 + tanks * 8, x = g.guiWidth() - W - 6, y = g.guiHeight() - (mythic ? 125 : 83) - h;
        g.fill(x - 3, y - 3, x + W + 3, y + h, 0xb00b0f16);
        g.text(mc.font, mc.font.plainSubstrByWidth(s.name(), W), x, y, 0xffffce71, true);
        for (int t = 0; t < tanks; t++) {
            // Each notch is what one skill can spend.
            int notches = s.cap() / Builds.SPEND, wide = W / notches, by = y + 11 + t * 8, color = color(s.kinds().get(t));
            for (int i = 0; i < notches; i++) {
                int part = Math.max(0, Math.min(Builds.SPEND, s.amounts().get(t) - i * Builds.SPEND)), bx = x + i * wide;
                g.fill(bx, by, bx + wide - 2, by + 5, 0xff2a2f38);
                g.fill(bx, by, bx + (wide - 2) * part / Builds.SPEND, by + 5, color);
            }
        }
    }

    private static int color(String energy) {
        return switch (energy) {
            case "FIRE" -> 0xffff7a3c; case "WATER" -> 0xff4c9dff; case "ICE" -> 0xff9fe8ff; case "WIND" -> 0xffc4f0d0;
            case "EARTH" -> 0xffb98a55; case "LIGHTNING" -> 0xffc9a0ff; case "LIGHT" -> 0xfffff3b0; case "DARKNESS" -> 0xff8a5cc0;
            default -> 0xffffce71;
        };
    }
}
