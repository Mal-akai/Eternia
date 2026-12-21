package eternia.codex;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

/** Placeholder section text. */
final class NoticePanel extends Screen {
    private final String text;
    NoticePanel(String title, String text) { super(Component.literal(title)); this.text = text; }
    @Override public void extractRenderState(GuiGraphicsExtractor g, int mx, int my, float dt) {
        g.centeredText(font, text, width / 2, height / 2 - 4, Codex.MUTED);
    }
}
