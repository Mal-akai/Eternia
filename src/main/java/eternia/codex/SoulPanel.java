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
        y = pool(g, x, y, w, "Stamina", "Fuels Stamina skills. Grows with every Physical Point: fight and mine.", CharacterPanel.stamina(), CharacterPanel.staminaMax(), 0xffddae59);
        if (CharacterPanel.monarch())
            y = pool(g, x, y, w, "Mana", "Fuels Mana skills and spells. Grows with every Magika Point: cast.", CharacterPanel.mana(), CharacterPanel.manaMax(), 0xff8aa6ff);
        else { g.text(font, "Mana", x, y, Codex.MUTED, false); g.text(font, "Magika opens on the Monarch path.", x + 60, y, 0xff6e6152, false); y += 18; }
        y += 6;
        g.text(font, "Path", x, y, Codex.GOLD, true); y += 13;
        g.text(font, CharacterPanel.monarch() ? "Monarch: your soul is attached to Magika workers." : "Native: your soul grows through its own Tao and Word.", x, y, Codex.CREAM, false);
        y += 18;
        g.text(font, "Word", x, y, Codex.GOLD, true); y += 13;
        var s = eternia.progress.ProgressClient.snapshot();
        int cap = CharacterPanel.taoMax();
        if (s.word().isEmpty()) {
            if (s.sealed()) {
                y = g.textWithWordWrap(font, Component.literal("Systemus seals your soul at " + 10 + " Tao. While the seal holds, your Word stays hidden and your Tao cannot grow."), x, y, w, 0xffa39684, false) + 4;
                return;
            }
            int need = eternia.word.Words.REVEAL;
            y = g.textWithWordWrap(font, Component.literal("Your Word is hidden. You will know it when your soul holds "
                + need + " Tao (now " + cap + "). Slay, absorb and grow."), x, y, w, 0xffa39684, false) + 4;
            g.fill(x, y, x + w, y + 3, 0xff2e241b);
            g.fill(x, y, x + (int) ((long) w * Math.min(cap, need) / need), y + 3, 0xffeac27c);
            return;
        }
        var power = eternia.word.WordPowers.ALL.get(s.word());
        g.text(font, s.word(), x, y, Codex.GOLD, true);
        String stage = s.wordStage() == 0 ? "Known" : eternia.word.Words.STAGES[Math.clamp(s.wordStage(), 0, 2)];
        g.text(font, stage, x + font.width(s.word()) + 8, y, Codex.CREAM, false);
        y += 13;
        if (power == null) { g.text(font, "This Word has no power yet.", x, y, Codex.MUTED, false); return; }
        if (s.wordStage() == 0) {
            y = g.textWithWordWrap(font, Component.literal("You know your Word, but it does not answer yet. Finish the soul tree (Open the Nth) to use it."), x, y, w, 0xffd4a05f, false) + 4;
        }
        String key = keyName("key.eternia.word"), next = keyName("key.eternia.word_next");
        g.text(font, "Use: " + key + "   Switch: " + next, x, y, 0xff9fd0ff, false); y += 13;
        int stageNow = s.wordStage();
        var list = power.expressions();
        for (int i = 0; i < list.size(); i++) {
            var ex = list.get(i);
            boolean open = stageNow >= ex.stage(), sel = i == s.wordSelected();
            String head = (sel ? "> " : "  ") + ex.name();
            String tail = open ? eternia.word.Words.cost(ex, stageNow) + " Tao · " + ex.cooldownTicks() / 20 + "s" : "at " + eternia.word.Words.STAGES[ex.stage()];
            g.text(font, head, x, y, sel ? Codex.GOLD : open ? Codex.CREAM : 0xff6e6152, false);
            g.text(font, tail, x + w - font.width(tail), y, open ? 0xff9fd0ff : 0xff6e6152, false);
            y += 10;
            String about = ex.description() + (stageNow >= 2 && !ex.enlightened().isEmpty() && ex.stage() < 2 ? " Attuned: " + ex.enlightened() : "");
            y = g.textWithWordWrap(font, Component.literal(about), x + 8, y, w - 8, open ? 0xffa39684 : 0xff5a4d40, false) + 4;
        }
    }

    private static String keyName(String id) {
        var k = net.minecraft.client.KeyMapping.get(id);
        return k == null ? "?" : k.getTranslatedKeyMessage().getString();
    }

    private int pool(GuiGraphicsExtractor g, int x, int y, int w, String name, String about, int n, int max, int color) {
        g.text(font, name, x, y, Codex.CREAM, false);
        String v = n + " / " + max;
        g.text(font, v, x + w - font.width(v), y, color, false);
        g.fill(x, y + 11, x + w, y + 15, 0xff2e241b);
        g.fill(x, y + 11, x + (int) ((long) w * Math.clamp(n, 0, Math.max(1, max)) / Math.max(1, max)), y + 15, color);
        return g.textWithWordWrap(font, Component.literal(about), x, y + 18, w, 0xff877a69, false) + 8;
    }
}
