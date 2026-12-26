package eternia.codex;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

/** Creatures and field notes. First content: the Dragonkind field notes, read as Codex pages. */
final class BestiaryPanel extends Screen {
    record Entry(String title, String text) {}
    static final List<Entry> ENTRIES = load();
    private int selected, scroll;

    BestiaryPanel() { super(Component.literal("Bestiary")); }

    static List<Entry> load() {
        var out = new ArrayList<Entry>();
        read("/creature_notes.txt", out);   // living-world creatures (issue #16) first, then the Dragonkind notes
        read("/mimic_notes.txt", out);
        read("/dragonkind_guide.txt", out);
        return out;
    }

    private static void read(String file, List<Entry> out) {
        try (var in = BestiaryPanel.class.getResourceAsStream(file)) {
            if (in == null) return;
            var r = new BufferedReader(new InputStreamReader(in, StandardCharsets.UTF_8));
            for (String line; (line = r.readLine()) != null; ) {
                int split = line.indexOf('|');
                if (split > 0) out.add(new Entry(line.substring(0, split), line.substring(split + 1).replace("\\n", "\n")));
            }
        } catch (Exception ignored) {}
    }

    static final int LIST_W = 112, ROW = 12;
    int rows() { return Math.max(1, (height - 30) / ROW); }

    @Override public void extractRenderState(GuiGraphicsExtractor g, int mx, int my, float dt) {
        g.text(font, "Field notes", 8, 6, Codex.GOLD, true);
        if (ENTRIES.isEmpty()) { g.text(font, "No notes yet.", 8, 24, Codex.MUTED, false); return; }
        int n = rows();
        for (int i = 0; i < n && scroll + i < ENTRIES.size(); i++) {
            int idx = scroll + i, y = 22 + i * ROW;
            boolean on = idx == selected, hover = Codex.inside(mx, my, 6, y - 1, LIST_W, ROW);
            if (on || hover) g.fill(6, y - 2, 6 + LIST_W, y + ROW - 2, on ? 0xff2a2215 : 0xff2b2119);
            String t = font.plainSubstrByWidth(ENTRIES.get(idx).title(), LIST_W - 6);
            g.text(font, t, 9, y, on ? Codex.GOLD : Codex.CREAM, false);
        }
        int px = LIST_W + 16, pw = width - px - 8;
        g.fill(px - 6, 4, px - 5, height - 6, 0xff3d3424);
        var e = ENTRIES.get(selected);
        g.text(font, e.title(), px, 6, Codex.GOLD, true);
        int y = 22;
        for (String para : e.text().split("\n")) {
            y = g.textWithWordWrap(font, Component.literal(para), px, y, pw, Codex.CREAM, false) + 4;
        }
    }

    @Override public boolean mouseClicked(net.minecraft.client.input.MouseButtonEvent ev, boolean dbl) {
        int n = rows();
        for (int i = 0; i < n && scroll + i < ENTRIES.size(); i++)
            if (Codex.inside(ev.x(), ev.y(), 6, 21 + i * ROW, LIST_W, ROW)) { selected = scroll + i; return true; }
        return false;
    }

    @Override public boolean mouseScrolled(double x, double y, double sx, double sy) {
        scroll = Math.clamp(scroll - (int) Math.signum(sy), 0, Math.max(0, ENTRIES.size() - rows()));
        return true;
    }
}
