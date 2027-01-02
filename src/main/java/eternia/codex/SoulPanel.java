package eternia.codex;

import eternia.artisans.CharacterPanel;
import eternia.power.Scaling;
import eternia.progress.Ascension;
import eternia.progress.ProgressAction;
import eternia.text.Emphasis;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import net.neoforged.neoforge.client.network.ClientPacketDistributor;

/** The soul: Tao, its energy pools, and the path (Native or Monarch). The Word appears here once revealed. */
final class SoulPanel extends Screen {
    private static final String[] TABS = {"Your soul", "Ascension"};
    private static final int GOOD = 0xff93dbb6, BAD = 0xffe08a7a, TAB_W = 90;
    /** Ascension opens by itself once Systemus has nothing more to teach. */
    private int tab = Ascension.shown.ready() ? 1 : 0;
    /** The button was pressed once and asks again. */
    private boolean sure;
    private int[] button = {0, 0, 0, 0};
    SoulPanel() { super(Component.literal("Soul")); }

    /** For the launch test: the open tab, and the middle of its button. */
    @Override public String toString() { return TABS[tab]; }
    public int[] buttonForTest() { return new int[]{button[0] + button[2] / 2, button[1] + button[3] / 2}; }

    private static Component text(String s) { return Emphasis.CHAT.of(s); }

    @Override public boolean mouseClicked(MouseButtonEvent e, boolean twice) {
        if (e.button() != com.mojang.blaze3d.platform.InputConstants.MOUSE_BUTTON_LEFT) return false;
        for (int i = 0; i < TABS.length; i++) if (Codex.inside(e.x(), e.y(), 6 + i * (TAB_W + 2), 3, TAB_W, 15)) { tab = i; sure = false; return true; }
        if (tab != 1 || !Ascension.shown.ready()) return false;
        if (Codex.inside(e.x(), e.y(), button[0], button[1], button[2], button[3])) {
            if (sure) ClientPacketDistributor.sendToServer(new ProgressAction(ProgressAction.ASCEND, "", 0));
            sure = !sure;
            return true;
        }
        sure = false;
        return false;
    }

    /** What it takes to leave Systemus, and afterwards what the soul gives in its place. */
    private void ascension(GuiGraphicsExtractor g, int mx, int my) {
        var s = Ascension.shown;
        int x = 8, y = 24, w = Math.min(320, width - 16);
        if (s.ascended()) { free(g, x, y, w); return; }
        if (!s.systemus()) { g.textWithWordWrap(font, text("Systemus sleeps in this world. **Nothing seals your soul.**"), x, y, w, Codex.CREAM, false); return; }
        y = g.textWithWordWrap(font, text("Outgrow Systemus and your **soul** makes you stronger, {+far past what points can do}."), x, y, w, Codex.CREAM, false) + 5;
        boolean ranks = s.ranks() >= Scaling.ASCEND_RANKS, deeds = s.count() >= Scaling.ASCEND_DEEDS;
        g.text(font, text((ranks ? "✔ " : "1. ") + "**Train " + Scaling.ASCEND_RANKS + " ranks** (body and circuits)"), x, y, ranks ? GOOD : Codex.CREAM, false);
        String n = s.ranks() + " / " + Scaling.ASCEND_RANKS;
        g.text(font, n, x + w - font.width(n), y, ranks ? GOOD : Codex.GOLD, false);
        bar(g, x, y + 11, w, s.ranks(), Scaling.ASCEND_RANKS, ranks ? GOOD : Codex.GOLD);
        y += 21;
        g.text(font, text((deeds ? "✔ " : "2. ") + "**Do any " + Scaling.ASCEND_DEEDS + " great deeds**"), x, y, deeds ? GOOD : Codex.CREAM, false);
        n = s.count() + " / " + Scaling.ASCEND_DEEDS;
        g.text(font, n, x + w - font.width(n), y, deeds ? GOOD : Codex.GOLD, false);
        y += 12;
        var all = Ascension.Deed.values();
        for (int i = 0; i < all.length; i++) {
            boolean did = s.did(all[i]);
            g.text(font, (did ? "✔ " : "☐ ") + all[i].text, x + i % 2 * (w * 53 / 100), y + i / 2 * 10, did ? GOOD : Codex.MUTED, false);
        }
        y += (all.length + 1) / 2 * 10 + 4;
        y = g.textWithWordWrap(font, text("{-You lose} every rank and point, for good. **You keep** your ability, skills, race and items."), x, y, w, Codex.CREAM, false) + 2;
        y = g.textWithWordWrap(font, text("{+You get " + String.format(java.util.Locale.ROOT, "%,d", Math.min(Scaling.FULL, Scaling.ascended(s.ranks()) + (eternia.progress.ProgressClient.snapshot().sealed() ? 0 : CharacterPanel.taoMax()))) + " Tao}, the **Soul Tree** and your **Word**. More ranks give more Tao."), x, y, w, Codex.CREAM, false) + 4;
        int bw = Math.min(w, 200);
        button = new int[]{x, y, bw, 16};
        boolean hover = s.ready() && Codex.inside(mx, my, x, y, bw, 16);
        g.fill(x, y, x + bw, y + 16, !s.ready() ? 0xff1c1611 : sure ? 0xff5a2018 : hover ? 0xff4a3a1c : 0xff33281a);
        g.outline(x, y, bw, 16, !s.ready() ? 0xff4a3f33 : sure ? BAD : Codex.GOLD);
        var label = Component.literal(!s.ready() ? "Not strong enough yet" : sure ? "No way back. Click again!" : "Let go of Systemus").withStyle(st -> st.withBold(s.ready()));
        g.text(font, label, x + (bw - font.width(label)) / 2, y + 4, !s.ready() ? Codex.MUTED : sure ? 0xffffd0c0 : Codex.GOLD, false);
    }
    private void free(GuiGraphicsExtractor g, int x, int y, int w) {
        int tao = CharacterPanel.taoMax();
        g.text(font, text("{+You are free.} Your soul carries you now."), x, y, Codex.CREAM, false); y += 16;
        g.text(font, text("**Maximum Tao**"), x, y, Codex.CREAM, false);
        String n = String.format(java.util.Locale.ROOT, "%,d / %,d", tao, Scaling.FULL);
        g.text(font, n, x + w - font.width(n), y, 0xff4cbcb0, false);
        bar(g, x, y + 11, w, tao, Scaling.FULL, 0xff4cbcb0);
        y += 24;
        String[][] rows = {{"Damage, healing and shields", "+" + Math.round(Scaling.soul(tao) * 100) + "%", "+200%"}, {"Health", "+" + Math.round(Scaling.health(tao) * 100) + "%", "+400%"},
            {"Every body stat", String.format(java.util.Locale.ROOT, "%.1f ranks", 10 * Scaling.share(tao)), "10 ranks"}, {"Every circuit", String.format(java.util.Locale.ROOT, "%.1f ranks", 6 * Scaling.share(tao)), "6 ranks"},
            {"Mana and Stamina", "+" + Scaling.pool(tao), "+" + Scaling.pool(Scaling.FULL)}};
        g.text(font, "Now", x + w * 6 / 10, y, Codex.MUTED, false); g.text(font, "Full soul", x + w * 8 / 10, y, Codex.MUTED, false); y += 12;
        for (var r : rows) {
            g.text(font, r[0], x, y, Codex.CREAM, false); g.text(font, r[1], x + w * 6 / 10, y, GOOD, false); g.text(font, r[2], x + w * 8 / 10, y, Codex.MUTED, false);
            y += 12;
        }
        y += 6;
        g.textWithWordWrap(font, text("**Slay, fight, mine and cast** to hold more Tao. **Strong foes** count double. Spend soul points in the **Soul Tree**."), x, y, w, Codex.CREAM, false);
    }
    private static void bar(GuiGraphicsExtractor g, int x, int y, int w, int n, int of, int color) {
        g.fill(x, y, x + w, y + 4, 0xff2e241b);
        g.fill(x, y, x + (int) ((long) w * Math.clamp(n, 0, of) / of), y + 4, color);
    }

    @Override public void extractRenderState(GuiGraphicsExtractor g, int mx, int my, float dt) {
        for (int i = 0; i < TABS.length; i++) {
            int tx = 6 + i * (TAB_W + 2);
            boolean on = i == tab, call = i == 1 && !on && Ascension.shown.ready();
            g.fill(tx, 3, tx + TAB_W, 18, on ? 0xff3b3020 : call ? 0xff4a3a1c : Codex.inside(mx, my, tx, 3, TAB_W, 15) ? 0xff2b2119 : Codex.PANEL);
            if (on || call) g.fill(tx, 17, tx + TAB_W, 18, Codex.GOLD);
            g.text(font, TABS[i], tx + (TAB_W - font.width(TABS[i])) / 2, 7, on || call ? Codex.GOLD : Codex.CREAM, false);
        }
        if (tab == 1) { ascension(g, mx, my); return; }
        int x = 12, y = 24, w = Math.min(300, width - 24);
        y = pool(g, x, y, w, "Tao", "Your soul's energy. Spent by native expressions; taken from what you slay.", CharacterPanel.tao(), CharacterPanel.taoMax(), 0xff4cbcb0);
        y = pool(g, x, y, w, "Stamina", CharacterPanel.ascended() ? "Pays for dodges, heavy strikes and Stamina skills. Grows with your Tao." : "Pays for dodges, heavy strikes and Stamina skills. Grows with every Physical Point: fight and mine.", CharacterPanel.stamina(), CharacterPanel.staminaMax(), 0xffddae59);
        if (CharacterPanel.monarch())
            y = pool(g, x, y, w, "Mana", CharacterPanel.ascended() ? "Fuels Mana skills and spells. Grows with your Tao." : "Fuels Mana skills and spells. Grows with every Magika Point: cast.", CharacterPanel.mana(), CharacterPanel.manaMax(), 0xff8aa6ff);
        else { g.text(font, "Mana", x, y, Codex.MUTED, false); g.text(font, "Magika opens on the Monarch path.", x + 60, y, 0xff6e6152, false); y += 18; }
        y += 6;
        g.text(font, "Path", x, y, Codex.GOLD, true); y += 13;
        g.text(font, CharacterPanel.ascended() ? "Free: Systemus holds you no more." : CharacterPanel.monarch() ? "Monarch: your soul is attached to Magika workers." : "Native: your soul grows through its own Tao and Word.", x, y, Codex.CREAM, false);
        y += 18;
        g.text(font, "Word", x, y, Codex.GOLD, true); y += 13;
        var s = eternia.progress.ProgressClient.snapshot();
        int cap = CharacterPanel.taoMax();
        if (s.word().isEmpty()) {
            if (s.sealed()) {
                y = g.textWithWordWrap(font, Component.literal("Systemus seals your soul at " + 10 + " Tao. While the seal holds, your Word stays hidden and your Tao cannot grow. See Ascension above."), x, y, w, 0xffa39684, false) + 4;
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
