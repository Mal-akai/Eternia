package eternia.codex;

import eternia.science.ScienceSync;
import eternia.science.Tech;
import eternia.text.Emphasis;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.client.network.ClientPacketDistributor;

/** The technology tree: ages from left to right, one row per branch. Clicking a technology opens its page. */
public final class SciencePanel extends Screen {
    private static final int CELL = 88, GAP = 16, TOP = 24, GREEN = 0xff93dbb6, RED = 0xffff7a6b, DIM = 0xff6f6455;
    private static ScienceSync state = new ScienceSync(List.of(), List.of(), "", 0, 0, false);
    private static long received;
    /** Whether the page was opened from a Research Desk: only there can you study and build. */
    private static boolean desk;

    private Tech open;
    private int scroll, page, pageMax;
    /** Where the Build buttons of the open page are. */
    private final List<Integer> rows = new ArrayList<>();

    SciencePanel() { super(Component.literal("Science")); }

    public static void receive(ScienceSync s) {
        state = s;
        received = System.currentTimeMillis();
        if (!s.open()) return;
        Codex.open(Codex.SCIENCE);
        desk = true;
    }
    static void away() { desk = false; }

    private int step() { return Math.clamp((height - TOP - 6) / Tech.BRANCHES.size(), 22, 34); }
    private int most() { return Math.max(0, Tech.AGES.size() * (CELL + GAP) + 6 - width); }
    private int x(Tech t) { return 6 + (t.age() - 1) * (CELL + GAP) - scroll; }
    private int y(Tech t) { return TOP + new ArrayList<>(Tech.BRANCHES.keySet()).indexOf(t.branch()) * step(); }

    private static boolean known(String id) { return state.known().contains(id); }
    private static boolean next(Tech t) { return t.ready() && !known(t.id()) && t.needs().stream().allMatch(SciencePanel::known); }
    private static int color(Tech t) { return known(t.id()) ? GREEN : next(t) ? Codex.GOLD : DIM; }
    private static void path(Tech t, Set<String> into) { for (String n : t.needs()) if (into.add(n)) path(Tech.ALL.get(n), into); }

    /** Seconds of study left, counted on between the server's messages. */
    private static int left() { return Math.max(0, (int) (state.left() / 20 - (System.currentTimeMillis() - received) / 1000)); }
    private static String clock(int s) { return s / 60 + ":" + String.format("%02d", s % 60); }

    @Override public void extractRenderState(GuiGraphicsExtractor g, int mx, int my, float dt) {
        if (open != null) { page(g, mx, my); return; }
        scroll = Math.clamp(scroll, 0, most());
        Tech over = null;
        for (var t : Tech.ALL.values()) if (Codex.inside(mx, my, x(t), y(t), CELL, step() - 4)) over = t;
        var lit = new HashSet<String>();
        if (over != null) { path(over, lit); lit.add(over.id()); }
        for (int i = 0; i < Tech.AGES.size(); i++) {
            int x = 6 + i * (CELL + GAP) - scroll;
            g.text(font, (i + 1) + ". " + Tech.AGES.get(i).name(), x, 4, Codex.GOLD, true);
            g.text(font, font.plainSubstrByWidth(Tech.AGES.get(i).about(), CELL + GAP - 4), x, 14, Codex.MUTED, false);
        }
        for (int pass = 0; pass < 2; pass++)   // lit lines on top
            for (var t : Tech.ALL.values()) for (String n : t.needs()) {
                boolean on = lit.contains(t.id());
                if (on != (pass == 1)) continue;
                var from = Tech.ALL.get(n);
                int color = on ? Codex.GOLD : 0xff43382a, a = x(from) + CELL, b = x(t), mid = (a + b) / 2, h = (step() - 4) / 2, y1 = y(from) + h, y2 = y(t) + h;
                g.fill(a, y1, mid, y1 + 1, color);
                g.fill(mid, Math.min(y1, y2), mid + 1, Math.max(y1, y2) + 1, color);
                g.fill(mid, y2, b, y2 + 1, color);
            }
        for (var t : Tech.ALL.values()) {
            int x = x(t), y = y(t), h = step() - 4;
            if (x > width || x + CELL < 0) continue;
            boolean studying = t.id().equals(state.now());
            g.fill(x, y, x + CELL, y + h, lit.contains(t.id()) ? 0xff5a4526 : known(t.id()) ? 0xff31543f : 0xff33291f);
            g.fill(x + 1, y + 1, x + CELL - 1, y + h - 1, t == over ? 0xff2b2119 : Codex.PANEL);
            g.fill(x, y, x + 2, y + h, color(t));
            if (studying && state.total() > 0) g.fill(x + 2, y + h - 2, x + 2 + (CELL - 2) * (state.total() - left() * 20) / state.total(), y + h, Codex.GOLD);
            var lines = font.split(Component.literal(t.name()), CELL - 8);
            int shown = h >= 20 ? Math.min(2, lines.size()) : 1, ty = y + (h - shown * 9) / 2 + 1;
            for (int i = 0; i < shown; i++) g.text(font, lines.get(i), x + 5, ty + i * 9, known(t.id()) ? GREEN : t.ready() ? Codex.CREAM : 0xff94887a, false);
        }
        if (most() > 0) {
            int w = width - 8, bar = w * width / (width + most());
            g.fill(4 + (w - bar) * scroll / most(), height - 3, 4 + (w - bar) * scroll / most() + bar, height - 1, Codex.GOLD);
        }
    }

    private int buttonY() { return height - 21; }
    private void button(GuiGraphicsExtractor g, String text, int x, int y, int w, int mx, int my, int color) {
        boolean hover = Codex.inside(mx, my, x, y, w, 17);
        g.fill(x, y, x + w, y + 17, color);
        g.fill(x + 1, y + 1, x + w - 1, y + 16, hover ? 0xff3b3020 : 0xff2a2215);
        g.text(font, text, x + (w - font.width(text)) / 2, y + 5, color, false);
    }

    private static String bill(Map<String, Integer> bill, boolean quest) {
        var out = new ArrayList<String>();
        var bag = Minecraft.getInstance().player == null ? null : Minecraft.getInstance().player.getInventory();
        bill.forEach((id, n) -> {
            var item = BuiltInRegistries.ITEM.getValue(Identifier.parse(id));
            int need = quest ? (int) Math.ceil(n * .6) : n, have = bag == null ? 0 : bag.countItem(item);
            out.add((have >= need ? "{+" : "{-") + need + " " + new ItemStack(item).getHoverName().getString() + "}");
        });
        return String.join(", ", out);
    }

    private int line(GuiGraphicsExtractor g, String label, String text, int y, int color) {
        if (!label.isEmpty()) { g.text(font, label, 8, y, color, false); y += 10; }
        return g.textWithWordWrap(font, Emphasis.CHAT.of(text), 8, y, width - 20, Codex.CREAM, false) + 5;
    }

    private void page(GuiGraphicsExtractor g, int mx, int my) {
        var t = open;
        boolean quest = state.quests().contains(t.id()), known = known(t.id()), studying = t.id().equals(state.now());
        g.enableScissor(0, 0, width, buttonY() - 3);
        int y = 6 - page;
        g.text(font, t.name(), 8, y, color(t) == DIM ? Codex.CREAM : color(t), true);
        String where = Tech.BRANCHES.get(t.branch()) + ", Age " + t.age();
        g.text(font, where, width - 12 - font.width(where), y, Codex.MUTED, false);
        y += 13;
        String status = known ? "{+You know this.}" : studying ? "**Studying: " + clock(left()) + " left.** You can walk away." : !t.ready() ? "{-Not in the game yet.}"
            : next(t) ? "**You can study this now.**" : "{-Learn first:} " + String.join(", ", t.needs().stream().filter(n -> !known(n)).map(n -> Tech.ALL.get(n).name()).toList());
        y = line(g, "", status, y, 0);
        y = line(g, "", t.gives(), y, 0);
        y = line(g, "Real science", t.science(), y, Codex.GOLD);
        y = line(g, "With Mana", t.mana(), y, 0xff7fd4ff);
        if (!known) y = line(g, "Shortcut quest", (quest ? "{+Done: 40% less to study.} " : "**40% less to study.** ") + t.quest(), y, Codex.GOLD);
        if (t.ready() && !known && !studying) y = line(g, "To study it", bill(t.samples(), quest) + " and **" + clock((int) Math.ceil(t.minutes() * 60 * (quest ? .6 : 1))) + "**", y, Codex.GOLD);
        rows.clear();
        for (int i = 0; i < t.builds().size(); i++) {
            var b = t.builds().get(i);
            var made = new ItemStack(BuiltInRegistries.ITEM.getValue(Identifier.parse(b.makes())));
            String name = (b.count() > 1 ? b.count() + " " : "") + made.getHoverName().getString();
            if (!known) { y = line(g, i == 0 ? "You can then build" : "", "**" + name + "**", y, Codex.GOLD) - (i < t.builds().size() - 1 ? 4 : 0); continue; }
            g.item(made, 8, y);
            g.text(font, name, 28, y, Codex.GOLD, false);
            int end = g.textWithWordWrap(font, Emphasis.CHAT.of(bill(b.cost(), false)), 28, y + 10, width - 28 - (desk ? 72 : 12), Codex.CREAM, false);
            if (desk) button(g, "Build", width - 64, y + 1, 54, my < buttonY() - 3 ? mx : -1, my, GREEN);
            rows.add(y + 1);
            y = Math.max(end, y + 18) + 6;
        }
        g.disableScissor();
        pageMax = Math.max(0, y + page - buttonY() + 3);
        page = Math.min(page, pageMax);
        if (pageMax > 0) {
            int h = buttonY() - 8, bar = Math.max(10, h * h / (h + pageMax)), top = 4 + (h - bar) * page / pageMax;
            g.fill(width - 4, top, width - 2, top + bar, Codex.GOLD);
        }
        button(g, "Back", 8, buttonY(), 60, mx, my, Codex.MUTED);
        if (known || next(t) && state.now().isEmpty()) {
            if (desk) { if (!known) button(g, "Study", width - 100, buttonY(), 92, mx, my, GREEN); }
            else g.text(font, "Use a Research Desk", width - 12 - font.width("Use a Research Desk"), buttonY() + 5, RED, false);
        }
    }

    @Override public boolean mouseClicked(net.minecraft.client.input.MouseButtonEvent e, boolean twice) {
        if (open == null) {
            for (var t : Tech.ALL.values()) if (Codex.inside(e.x(), e.y(), x(t), y(t), CELL, step() - 4)) { open = t; page = 0; return true; }
            return false;
        }
        if (Codex.inside(e.x(), e.y(), 8, buttonY(), 60, 17)) { open = null; return true; }
        boolean known = known(open.id());
        if (desk && known && e.y() < buttonY() - 3) for (int i = 0; i < rows.size(); i++) if (Codex.inside(e.x(), e.y(), width - 64, rows.get(i), 54, 17)) {
            ClientPacketDistributor.sendToServer(new ScienceSync.Ask(open.id(), i));
            return true;
        }
        if (desk && !known && next(open) && state.now().isEmpty() && Codex.inside(e.x(), e.y(), width - 100, buttonY(), 92, 17)) {
            ClientPacketDistributor.sendToServer(new ScienceSync.Ask(open.id(), -1));
            return true;
        }
        return false;
    }

    @Override public boolean mouseScrolled(double x, double y, double sx, double sy) {
        double by = Math.signum(sy) + Math.signum(sx);
        if (open == null) scroll = Math.clamp(scroll - (int) by * 40, 0, most());
        else page = Math.clamp(page - (int) by * 20, 0, pageMax);
        return true;
    }

    /** For the launch test: opens one technology's page, or the tree at an age. */
    public static int[] spot(String id, int w, int h) {
        var p = new SciencePanel(); p.width = w; p.height = h;
        var t = Tech.ALL.get(id);
        return new int[]{p.x(t) + CELL / 2, p.y(t) + 8};
    }
    @Override public String toString() { return (open == null ? "tree" : open.name()) + ", knows " + state.known() + ", studying " + state.now() + (desk ? ", at a desk" : ""); }
}
