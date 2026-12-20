package eternia.codex;

import eternia.artisans.CharacterPanel;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

/** The soul: Tao, its energy pools, and the path (Native or Monarch). The Word appears here once revealed. */
final class SoulPanel extends Screen {
    SoulPanel() { super(Component.literal("Soul")); }

    @Override public void extractRenderState(GuiGraphicsExtractor g, int mx, int my, float dt) {
        int x = 12, y = 10, w = Math.min(300, width - 24);
        g.text(font, "Your soul", x, y, Codex.GOLD, true);
        y += 16;
        y = pool(g, x, y, w, "Tao", "Your soul's energy. Spent by native expressions; taken from what you slay.", CharacterPanel.tao(), CharacterPanel.taoMax(), 0xff4cbcb0);
        y = pool(g, x, y, w, "Stamina", "Your body's endurance. Grows with training; fuels Force techniques.", CharacterPanel.stamina(), CharacterPanel.staminaMax(), 0xffddae59);
        if (CharacterPanel.monarch())
            y = pool(g, x, y, w, "Mana", "Refined by your Magika workers; fuels structured spells.", CharacterPanel.mana(), CharacterPanel.manaMax(), 0xff8aa6ff);
        else { g.text(font, "Mana", x, y, Codex.MUTED, false); g.text(font, "Magika opens on the Monarch path.", x + 60, y, 0xff5b6872, false); y += 18; }
        y += 6;
        g.text(font, "Path", x, y, Codex.GOLD, true); y += 13;
        g.text(font, CharacterPanel.monarch() ? "Monarch: your soul is attached to Magika workers." : "Native: your soul grows through its own Tao and Word.", x, y, Codex.CREAM, false);
        y += 18;
        g.text(font, "Word", x, y, Codex.GOLD, true); y += 13;
        g.text(font, "Your Word is hidden until it awakens.", x, y, 0xff5b6872, false);
    }

    private int pool(GuiGraphicsExtractor g, int x, int y, int w, String name, String about, int n, int max, int color) {
        g.text(font, name, x, y, Codex.CREAM, false);
        String v = n + " / " + max;
        g.text(font, v, x + w - font.width(v), y, color, false);
        g.fill(x, y + 11, x + w, y + 15, 0xff1a2732);
        g.fill(x, y + 11, x + (int) ((long) w * Math.clamp(n, 0, Math.max(1, max)) / Math.max(1, max)), y + 15, color);
        return g.textWithWordWrap(font, Component.literal(about), x, y + 18, w, 0xff6f7f8a, false) + 8;
    }
}
