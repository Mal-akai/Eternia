package eternia.progress;

import java.util.Locale;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import net.minecraft.world.effect.MobEffects;
import net.neoforged.neoforge.client.event.RenderGuiLayerEvent;
import net.neoforged.neoforge.client.gui.VanillaGuiLayers;

/** Past three rows of hearts, Minecraft would cover the screen with them: one row and a number instead. */
final class HealthBar {
    private HealthBar() {}
    private static final int ROWS = 60;

    static void draw(RenderGuiLayerEvent.Pre e) {
        var mc = Minecraft.getInstance();
        if (!e.getName().equals(VanillaGuiLayers.PLAYER_HEALTH) || e.isCanceled() || mc.player == null || mc.gameMode == null || !mc.gameMode.canHurtPlayer() || mc.gui.hud.isHidden() || mc.getCameraEntity() != mc.player) return;
        var p = mc.player;
        float max = p.getMaxHealth(), shield = p.getAbsorptionAmount();
        if (max + shield <= ROWS) return;
        e.setCanceled(true);
        var g = e.getGuiGraphics();
        int x = g.guiWidth() / 2 - 91, y = g.guiHeight() - mc.gui.hud.leftHeight;
        mc.gui.hud.leftHeight += 10;
        String kind = p.hasEffect(MobEffects.POISON) ? "poisoned_" : p.hasEffect(MobEffects.WITHER) ? "withered_" : p.isFullyFrozen() ? "frozen_" : "";
        int halves = p.getHealth() <= 0 ? 0 : Math.max(1, Mth.floor(p.getHealth() / max * 20 + .001f));
        for (int i = 0; i < 10; i++) {
            heart(g, "container", x + i * 8, y);
            if (halves > i * 2) heart(g, kind + (halves > i * 2 + 1 ? "full" : "half"), x + i * 8, y);
        }
        String text = String.format(Locale.ROOT, "**%,d**", Mth.ceil(p.getHealth())) + (shield > 0 ? String.format(Locale.ROOT, " {+%,d}", Mth.ceil(shield)) : "");
        Component c = eternia.text.Emphasis.CHAT.of(text);
        g.text(mc.font, c, x + 40 - mc.font.width(c) / 2, y, 0xffffffff, true);
    }
    private static void heart(net.minecraft.client.gui.GuiGraphicsExtractor g, String name, int x, int y) {
        g.blitSprite(RenderPipelines.GUI_TEXTURED, Identifier.withDefaultNamespace("hud/heart/" + name), x, y, 9, 9);
    }
}
