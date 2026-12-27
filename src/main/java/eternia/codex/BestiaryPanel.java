package eternia.codex;

import eternia.text.Emphasis;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

/** Every creature, either under its species (one section open at a time) or in one list from the most health to the least. */
final class BestiaryPanel extends Screen {
    static final int LIST_W = 144, ROW = 12, TOP = 24;
    /** A line of the list: a section heading, or one of its pages. */
    private record Row(Bestiary.Section section, Bestiary.Entry entry) {}

    private boolean byHealth;
    private Bestiary.Section open = Bestiary.Section.MYTHICAL;
    private Bestiary.Entry selected = Bestiary.ALL.getFirst();
    private int scroll, page, pageMax;

    BestiaryPanel() { super(Component.literal("Bestiary")); }

    private List<Row> list() {
        var out = new ArrayList<Row>();
        if (byHealth) { for (var e : Bestiary.BY_HEALTH) out.add(new Row(null, e)); return out; }
        Bestiary.BY_SECTION.forEach((section, entries) -> {
            out.add(new Row(section, null));
            if (section == open) for (var e : entries) out.add(new Row(section, e));
        });
        return out;
    }

    private int rows() { return Math.max(1, (height - TOP - 2) / ROW); }

    @Override public void extractRenderState(GuiGraphicsExtractor g, int mx, int my, float dt) {
        int half = LIST_W / 2;
        for (int i = 0; i < 2; i++) {
            boolean on = byHealth == (i == 1);
            int x = 4 + i * half;
            g.fill(x, 4, x + half - 2, 19, on ? 0xff3b3020 : Codex.PANEL);
            if (on) g.fill(x, 18, x + half - 2, 19, Codex.GOLD);
            g.text(font, i == 0 ? "By species" : "By health", x + 5, 8, on ? Codex.GOLD : Codex.CREAM, false);
        }
        var list = list();
        scroll = Math.clamp(scroll, 0, Math.max(0, list.size() - rows()));
        int right = 2 + LIST_W - 5;
        for (int i = 0; i < rows() && scroll + i < list.size(); i++) {
            var row = list.get(scroll + i);
            int y = TOP + i * ROW;
            boolean hover = Codex.inside(mx, my, 4, y, right - 4, ROW);
            if (row.entry() == null) {
                boolean on = row.section() == open;
                g.fill(4, y, right, y + ROW - 1, hover ? 0xff2b2119 : Codex.PANEL);
                String count = String.valueOf(Bestiary.BY_SECTION.get(row.section()).size());
                g.text(font, on ? "-" : "+", 8, y + 2, Codex.GOLD, false);
                g.text(font, row.section().title, 17, y + 2, row.section().advice() ? Codex.MUTED : Codex.GOLD, false);
                g.text(font, count, right - 3 - font.width(count), y + 2, Codex.MUTED, false);
                continue;
            }
            var e = row.entry();
            boolean on = e == selected;
            if (on || hover) g.fill(4, y, right, y + ROW - 1, on ? 0xff3b3020 : 0xff2b2119);
            String health = e.health() > 0 ? Bestiary.brief(e.health()) : "";
            if (e.health() > 0) {
                g.text(font, e.rank().name(), 8, y + 2, e.rank().color, false);
                g.text(font, health, right - 3 - font.width(health), y + 2, Codex.MUTED, false);
            }
            g.text(font, font.plainSubstrByWidth(e.title(), right - 24 - font.width(health)), 17, y + 2, on ? Codex.GOLD : Codex.CREAM, false);
        }
        if (list.size() > rows()) bar(g, right + 1, TOP, rows() * ROW, scroll, list.size() - rows(), rows());
        g.fill(LIST_W + 6, 4, LIST_W + 7, height - 6, 0xff3d3424);
        page(g, LIST_W + 12);
    }

    private void page(GuiGraphicsExtractor g, int x) {
        int w = width - x - 8;
        var e = selected;
        g.enableScissor(x, 2, width, height - 2);
        int y = g.textWithWordWrap(font, Component.literal(e.title()).withStyle(s -> s.withBold(true)), x, 7 - page, w, Codex.GOLD, false) + 3;
        if (e.health() > 0) {
            String rank = "Rank " + e.rank();
            g.text(font, Component.literal(rank).withStyle(s -> s.withBold(true)), x, y, e.rank().color, false);
            g.text(font, "#" + Bestiary.place(e) + " of " + Bestiary.BY_HEALTH.size(), x + 48, y, Codex.MUTED, false);
            y += 14;
        }
        for (var fact : e.facts()) {
            g.text(font, fact.label(), x, y, Codex.MUTED, false);
            y = g.textWithWordWrap(font, Emphasis.CHAT.of(fact.value()), x + 48, y, w - 48, Codex.CREAM, false) + 2;
        }
        y += 5;
        for (String part : e.text().split("\n"))
            if (!part.isBlank()) y = g.textWithWordWrap(font, Emphasis.CHAT.of(part), x, y, w, Codex.CREAM, false) + 5;
        g.disableScissor();
        pageMax = Math.max(0, y + page - height);
        page = Math.min(page, pageMax);
        if (pageMax > 0) bar(g, width - 4, 4, height - 8, page, pageMax, height);
    }

    private static void bar(GuiGraphicsExtractor g, int x, int y, int h, int at, int most, int shown) {
        int size = Math.max(10, h * shown / (shown + most)), top = y + (h - size) * at / most;
        g.fill(x, top, x + 2, top + size, Codex.GOLD);
    }

    @Override public boolean mouseClicked(net.minecraft.client.input.MouseButtonEvent ev, boolean dbl) {
        if (Codex.inside(ev.x(), ev.y(), 4, 4, LIST_W - 2, 15)) {
            byHealth = ev.x() >= 4 + LIST_W / 2;
            scroll = 0;
            return true;
        }
        int i = (int) Math.floor((ev.y() - TOP) / ROW);
        var list = list();
        if (ev.x() < 4 || ev.x() >= LIST_W + 2 || i < 0 || i >= rows() || scroll + i >= list.size()) return false;
        var row = list.get(scroll + i);
        if (row.entry() != null) { selected = row.entry(); page = 0; }
        else if (row.section() == open) open = null;
        else {
            open = row.section();
            scroll = list().indexOf(row);   // the opened section goes to the top, so its creatures are in view
        }
        return true;
    }

    @Override public boolean mouseScrolled(double x, double y, double sx, double sy) {
        int step = (int) Math.signum(sy);
        if (x > LIST_W + 6) page = Math.clamp(page - step * 20, 0, pageMax);
        else scroll = Math.clamp(scroll - step * 2, 0, Math.max(0, list().size() - rows()));
        return true;
    }

    /** For the launch test: how many creatures are listed, and whether every one of them has a page and stats. */
    @Override public String toString() {
        int missing = 0;
        for (var d : eternia.creature.Roster.ALL.values())
            if (Bestiary.BY_HEALTH.stream().noneMatch(e -> e.title().equals(d.name()) && e.health() == d.health() && !e.text().isBlank())) missing++;
        return Bestiary.BY_HEALTH.size() + " creatures in " + Bestiary.BY_SECTION.size() + " sections, " + missing + " missing, showing " + selected.title();
    }
}
