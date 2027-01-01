package eternia.codex;

import eternia.text.Emphasis;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;

/**
 * Every creature and boss as a card. One the player has not met is a black shape without a name; once they have seen it, a
 * click opens its page with what it is, where it lives and how to beat it. What counts as met: {@link Discovery}.
 */
final class DiscoveryPanel extends Screen {
    static final int LIST_W = 100, ROW = 12, TOP = 26, CARD_W = 56, LABEL = 22, GAP = 3;
    private static final int GREEN = 0xff93dbb6, MIST = 0xff6b5d48, MIST_LOW = 0xff41372a, INK = 0xff2a2018, INK_LOW = 0xff171009;

    /** Null is every creature, the strongest first. */
    private Bestiary.Section section;
    private Bestiary.Entry open;
    private int list, grid, page, pageMax;

    DiscoveryPanel() { super(Component.literal("Discovery")); }

    private List<Bestiary.Entry> shown() { return section == null ? Bestiary.BY_HEALTH : Bestiary.BY_SECTION.get(section); }
    private static List<Bestiary.Section> sections() { var out = new ArrayList<Bestiary.Section>(); out.add(null); out.addAll(Bestiary.BY_SECTION.keySet()); return out; }
    private static boolean known(Bestiary.Entry e) { var p = Minecraft.getInstance().player; return e.section().advice() || p != null && Discovery.knows(p, e.id()); }

    private int gridX() { return LIST_W + 10; }
    /** Eight in a row at most: on a big screen the cards grow. */
    private int columns() { return Math.clamp((width - gridX() - 6 + GAP) / (CARD_W + GAP), 1, 8); }
    /** Cards share what is left of the width. */
    private int cardW() { return (width - gridX() - 6 + GAP) / columns() - GAP; }
    private int cardH() { return cardW() * 3 / 4 + LABEL; }
    private int rows() { return Math.max(1, (height - TOP - 2) / ROW); }
    private int gridMax() {
        if (section != null && section.advice()) return Math.max(0, shown().size() * (ROW + 5) - (height - TOP - 4));
        return Math.max(0, (shown().size() + columns() - 1) / columns() * (cardH() + GAP) - (height - TOP - 4));
    }

    @Override public void extractRenderState(GuiGraphicsExtractor g, int mx, int my, float dt) {
        if (open != null) { page(g, mx, my); return; }
        var p = Minecraft.getInstance().player;
        if (p == null) return;
        // How much of the world you have seen.
        int found = Discovery.found(p, Bestiary.BY_HEALTH), all = Bestiary.BY_HEALTH.size(), w = width - 10;
        g.text(font, Emphasis.CHAT.of("**Discovered**"), 5, 5, Codex.GOLD, false);
        String count = found + " / " + all, how = "Look at a creature to discover it";
        g.text(font, count, 5 + w - font.width(count), 5, found == all ? GREEN : Codex.GOLD, false);
        if (font.width(how) + 90 + font.width(count) < w) g.text(font, how, 78, 5, Codex.MUTED, false);
        g.fill(5, 16, 5 + w, 19, 0xff3d3424);
        g.fill(5, 16, 5 + w * found / all, 19, GREEN);
        kinds(g, mx, my, p);
        g.fill(LIST_W + 5, TOP - 2, LIST_W + 6, height - 4, 0xff3d3424);
        grid = Math.clamp(grid, 0, gridMax());
        g.enableScissor(gridX() - 1, TOP - 1, width, height - 2);
        var pages = shown();
        for (int i = 0; i < pages.size(); i++) {
            int[] at = place(i);
            if (at[1] + at[3] < TOP || at[1] > height) continue;
            boolean hover = my >= TOP && Codex.inside(mx, my, at[0], at[1], at[2], at[3]);
            if (pages.get(i).section().advice()) {
                g.fill(at[0], at[1], at[0] + at[2], at[1] + at[3], hover ? 0xff3b3020 : Codex.PANEL);
                g.text(font, pages.get(i).title(), at[0] + 6, at[1] + 4, hover ? Codex.GOLD : Codex.CREAM, false);
            } else card(g, pages.get(i), at[0], at[1], at[2], hover);
        }
        // Levels and ranks go over the pictures, which are painted last in their layer.
        g.nextStratum();
        for (int i = 0; i < pages.size(); i++) {
            int[] at = place(i); var e = pages.get(i);
            if (at[1] + at[3] >= TOP && at[1] <= height && !e.section().advice() && known(e)) g.text(font, e.corner(), at[0] + 4, at[1] + 4, e.rank().color, true);
        }
        g.disableScissor();
        if (gridMax() > 0) bar(g, width - 4, TOP, height - TOP - 4, grid, gridMax(), height - TOP - 4);
    }

    /** Where a card stands now: x, y, width, height. */
    private int[] place(int i) {
        if (shown().get(i).section().advice()) return new int[]{gridX(), TOP + i * (ROW + 5) - grid, width - gridX() - 8, ROW + 3};
        int n = columns(), w = cardW();
        return new int[]{gridX() + i % n * (w + GAP), TOP + i / n * (cardH() + GAP) - grid, w, cardH()};
    }

    private void kinds(GuiGraphicsExtractor g, int mx, int my, net.minecraft.world.entity.player.Player p) {
        var all = sections();
        list = Math.clamp(list, 0, Math.max(0, all.size() - rows()));
        int right = LIST_W - 1;
        for (int i = 0; i < rows() && list + i < all.size(); i++) {
            var s = all.get(list + i); int y = TOP + i * ROW;
            boolean on = s == section, hover = Codex.inside(mx, my, 4, y, right - 4, ROW);
            g.fill(4, y, right, y + ROW - 1, on ? 0xff3b3020 : hover ? 0xff2b2119 : Codex.PANEL);
            var pages = s == null ? Bestiary.BY_HEALTH : Bestiary.BY_SECTION.get(s);
            boolean advice = s != null && s.advice(); int found = advice ? 0 : Discovery.found(p, pages);
            g.text(font, s == null ? "All" : s.title, 8, y + 2, on ? Codex.GOLD : advice ? Codex.MUTED : Codex.CREAM, false);
            if (advice) continue;
            String count = font.width(s == null ? "All" : s.title) > 62 ? "" + found : found + "/" + pages.size();
            g.text(font, count, right - 3 - font.width(count), y + 2, found == pages.size() ? GREEN : Codex.MUTED, false);
        }
        if (all.size() > rows()) bar(g, right + 1, TOP, rows() * ROW, list, all.size() - rows(), rows());
    }

    private void card(GuiGraphicsExtractor g, Bestiary.Entry e, int x, int y, int w, boolean hover) {
        boolean known = known(e); int tall = cardH(), high = tall - LABEL;
        g.fill(x, y, x + w, y + tall, hover ? 0xff3b3020 : Codex.PANEL);
        // A black shape needs something light behind it.
        g.fillGradient(x + 1, y + 1, x + w - 1, y + 1 + high, known ? INK : MIST, known ? INK_LOW : MIST_LOW);
        Portrait.draw(g, e.id(), x + 2, y + 2, w - 4, high - 2, !known, false);
        g.outline(x, y, w, tall, hover ? Codex.GOLD : known ? e.rank().color & 0x00ffffff | 0x70000000 : 0xff2a2215);
        String name = known ? e.title() : "? ? ?"; int longest = 0;
        for (String word : name.split(" ")) longest = Math.max(longest, font.width(word));
        if (longest > w - 4) {   // one long word: smaller, rather than broken in two
            float size = (w - 4f) / longest;
            g.pose().pushMatrix(); g.pose().translate(x + 2, y + high + 8); g.pose().scale(size, size);
            g.text(font, font.plainSubstrByWidth(name, longest), 0, 0, Codex.CREAM, false);
            g.pose().popMatrix();
            return;
        }
        var lines = font.split(Component.literal(name), w - 4);
        int at = y + high + (lines.size() > 1 ? 2 : 7);
        for (int i = 0; i < Math.min(2, lines.size()); i++, at += 9) g.text(font, lines.get(i), x + (w - font.width(lines.get(i))) / 2, at, known ? Codex.CREAM : Codex.MUTED, false);
    }

    private static final int BACK_W = 44, PICTURE = 96;

    private void page(GuiGraphicsExtractor g, int mx, int my) {
        var e = open; var p = Minecraft.getInstance().player;
        boolean known = known(e), hover = Codex.inside(mx, my, 4, 4, BACK_W, 14);
        g.fill(4, 4, 4 + BACK_W, 18, hover ? 0xff4a3d22 : 0xff2a2215);
        g.outline(4, 4, BACK_W, 14, hover ? Codex.GOLD : 0xff73624d);
        g.text(font, "< Back", 4 + (BACK_W - font.width("< Back")) / 2, 7, hover ? Codex.GOLD : Codex.CREAM, false);
        g.text(font, e.section().title, BACK_W + 12, 7, Codex.MUTED, false);
        g.enableScissor(0, 21, width, height - 2);
        int top = 23 - page, x = 4, w = width - 14, y = top;
        if (!e.section().advice()) {
            g.fillGradient(4, top, 4 + PICTURE, top + PICTURE, known ? INK : MIST, known ? INK_LOW : MIST_LOW);
            Portrait.draw(g, e.id(), 6, top + 2, PICTURE - 4, PICTURE - 4, !known, known);
            g.outline(4, top, PICTURE, PICTURE, known ? e.rank().color : 0xff2a2215);
            x = PICTURE + 12; w = width - x - 10;
        }
        y = g.textWithWordWrap(font, Component.literal(known ? e.title() : "? ? ?").withStyle(s -> s.withBold(true)), x, y + 1, w, Codex.GOLD, false) + 3;
        if (!known) {
            y = g.textWithWordWrap(font, Emphasis.CHAT.of("**Not discovered yet.** Find it and look at it from close by. Then you can read all about it here."), x, y, w, Codex.CREAM, false) + 7;
            y = g.textWithWordWrap(font, Emphasis.CHAT.of("**Where to look:** " + e.home()), x, y, w, Codex.CREAM, false) + 5;
        } else if (!e.section().advice()) {
            g.text(font, Component.literal("Rank " + e.rank()).withStyle(s -> s.withBold(true)), x, y, e.rank().color, false);
            g.text(font, "#" + Bestiary.place(e) + " of " + Bestiary.BY_HEALTH.size(), x + 48, y, Codex.MUTED, false);
            y += 13;
            for (var fact : e.facts()) y = fact(g, fact.label(), fact.value(), x, y, w);
            int beaten = p == null ? 0 : Discovery.defeated(p, e.id());
            if (beaten > 0) y = fact(g, "Beaten", "**" + beaten + "**", x, y, w);
            y = Math.max(y, top + PICTURE) + 6; x = 4; w = width - 14;
        } else y += 2;
        if (known) for (String part : e.text().split("\n")) if (!part.isBlank()) y = g.textWithWordWrap(font, Emphasis.CHAT.of(part), x, y, w, Codex.CREAM, false) + 5;
        g.disableScissor();
        pageMax = Math.max(0, Math.max(y, e.section().advice() ? 0 : top + PICTURE + 4) + page - height);
        page = Math.min(page, pageMax);
        if (pageMax > 0) bar(g, width - 4, 23, height - 27, page, pageMax, height - 23);
    }
    private int fact(GuiGraphicsExtractor g, String label, String value, int x, int y, int w) {
        g.text(font, label, x, y, Codex.MUTED, false);
        return g.textWithWordWrap(font, Emphasis.CHAT.of(value), x + 48, y, w - 48, Codex.CREAM, false) + 2;
    }

    private static void bar(GuiGraphicsExtractor g, int x, int y, int h, int at, int most, int shown) {
        int size = Math.max(10, h * shown / (shown + most)), top = y + (h - size) * at / most;
        g.fill(x, top, x + 2, top + size, Codex.GOLD);
    }

    @Override public boolean mouseClicked(MouseButtonEvent ev, boolean dbl) {
        if (open != null) {
            if (ev.button() != com.mojang.blaze3d.platform.InputConstants.MOUSE_BUTTON_LEFT || Codex.inside(ev.x(), ev.y(), 4, 4, BACK_W, 14)) open = null;
            return true;
        }
        int i = (int) Math.floor((ev.y() - TOP) / ROW); var all = sections();
        if (ev.x() >= 4 && ev.x() < LIST_W + 2 && i >= 0 && i < rows() && list + i < all.size()) { section = all.get(list + i); grid = 0; return true; }
        if (ev.y() < TOP) return false;
        for (int n = 0; n < shown().size(); n++) {
            int[] at = place(n);
            if (Codex.inside(ev.x(), ev.y(), at[0], at[1], at[2], at[3])) { open = shown().get(n); page = 0; return true; }
        }
        return false;
    }

    @Override public boolean mouseScrolled(double x, double y, double sx, double sy) {
        int step = (int) Math.signum(sy);
        if (open != null) page = Math.clamp(page - step * 20, 0, pageMax);
        else if (x > LIST_W + 4) grid = Math.clamp(grid - step * 24, 0, gridMax());
        else list = Math.clamp(list - step * 2, 0, Math.max(0, sections().size() - rows()));
        return true;
    }

    /** For the launch test: how many creatures are listed, whether each has a page and stats, and what is open. */
    @Override public String toString() {
        var p = Minecraft.getInstance().player; int missing = 0;
        for (var d : eternia.creature.Roster.ALL.values()) { var e = Bestiary.BY_ID.get(d.id()); if (e == null || e.health() != d.health() || e.text().isBlank()) missing++; }
        return Bestiary.BY_HEALTH.size() + " creatures in " + Bestiary.BY_SECTION.size() + " sections, " + missing + " missing, " + (p == null ? 0 : Discovery.found(p, Bestiary.BY_HEALTH)) + " discovered, showing "
            + (open != null ? known(open) ? open.title() : "a secret" : section == null ? "All" : section.title);
    }
}
