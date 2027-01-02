package eternia.codex;

import eternia.family.Tree;
import java.util.List;
import java.util.Map;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;

/** The family tree on the Roleplay page: drag to look around, click somebody to read about them. */
final class TreeView {
    private static final int WIDE = 50, HIGH = 56, CARD = 46, TALL = 40, FACE = 20;
    private static final int[] INKS = {0xffa98a55, 0xff6f9a8a, 0xff8a7fb0};
    interface Faces { void draw(GuiGraphicsExtractor g, Tree.Leaf c, int x, int y, int size); }
    private List<Tree.Leaf> leaves = List.of(); private Map<Integer, Tree.Spot> spots = Map.of();
    private double x, y; private boolean fresh = true;

    void set(List<Tree.Leaf> l) { if (l.equals(leaves)) return; leaves = l; spots = Tree.lay(l); }
    /** The next time it is drawn, the player is in the middle again. */
    void centre() { fresh = true; }
    void drag(double dx, double dy) { x += dx; y += dy; }
    private int left(Tree.Spot s) { return (int) Math.round(x + s.x() * WIDE); }
    private int top(Tree.Spot s) { return (int) Math.round(y + s.row() * HIGH); }

    void draw(GuiGraphicsExtractor g, Font font, Faces faces, int w, int h, int mx, int my, int heir) {
        if (leaves.isEmpty()) return;
        if (fresh) { var me = spots.get(leaves.getFirst().id()); x = w / 2.0 - CARD / 2.0 - me.x() * WIDE; y = h / 2.0 - TALL / 2.0 - me.row() * HIGH; fresh = false; }
        float far = 0; int low = 0, high = 0; for (var s : spots.values()) { far = Math.max(far, s.x()); low = Math.min(low, s.row()); high = Math.max(high, s.row()); }
        x = Math.clamp(x, 30 - (far + 1) * WIDE, w - 30); y = Math.clamp(y, 20 - (high + 1) * HIGH, h - 20 - low * HIGH);
        g.enableScissor(0, 0, w, h);
        for (var c : leaves) {   // who belongs to whom, under the cards
            var s = spots.get(c.id()); var a = spots.get(c.mum()); var b = spots.get(c.dad()); if (a == null) a = b; if (b == null) b = a;
            if (c.spouse() > c.id() && spots.get(c.spouse()) instanceof Tree.Spot o && o.row() == s.row()) { int l = Math.min(left(s), left(o)) + CARD / 2, r = Math.max(left(s), left(o)) + CARD / 2, ty = top(s) + 4 + FACE / 2; g.fill(l, ty, r, ty + 2, 0xffc9647a); }
            if (a == null) continue;
            int px = (left(a) + left(b)) / 2 + CARD / 2, py = top(a) + (a == b ? TALL : 4 + FACE / 2), cx = left(s) + CARD / 2, cy = top(s), pair = Math.max(c.mum(), 0) * 7 + c.dad(), mid = cy - 4 - pair % 3 * 4, ink = INKS[pair % 3];   // two families side by side keep their lines apart
            g.fill(px, Math.min(py, mid), px + 1, Math.max(py, mid) + 1, ink); g.fill(Math.min(px, cx), mid, Math.max(px, cx) + 1, mid + 1, ink); g.fill(cx, mid, cx + 1, cy, ink);
        }
        Tree.Leaf over = null;
        for (var c : leaves) {
            var s = spots.get(c.id()); int cx = left(s), cy = top(s); if (cx > w || cx + CARD < 0 || cy > h || cy + TALL < 0) continue;
            boolean me = c == leaves.getFirst(), on = Codex.inside(mx, my, cx, cy, CARD, TALL); if (on) over = c;
            g.fill(cx, cy, cx + CARD, cy + TALL, on ? 0xff3b3020 : Codex.PANEL); g.outline(cx, cy, CARD, TALL, me ? Codex.GOLD : c.id() == heir ? 0xff93dbb6 : 0xff5a4a32);
            faces.draw(g, c, cx + (CARD - FACE) / 2, cy + 4, FACE); if (c.gone()) g.fill(cx + 1, cy + 1, cx + CARD - 1, cy + 27, 0xa0100c08);
            String n = c.name().split(" ")[0]; if (font.width(n) > CARD - 4) n = font.plainSubstrByWidth(n, CARD - 8) + "."; g.text(font, n, cx + (CARD - font.width(n)) / 2, cy + 29, me ? Codex.GOLD : c.gone() ? Codex.MUTED : Codex.CREAM, false);
        }
        g.disableScissor();
        if (over != null) g.setTooltipForNextFrame(font, font.split(Component.literal(over.name() + "\n" + (over.who().isEmpty() ? "Family" : over.who()) + (over.gone() ? ", gone" : "")), 160), (int) (mx), (int) (my));
    }
    /** Who is under the mouse, or 0. */
    int at(double mx, double my) { for (var c : leaves) { var s = spots.get(c.id()); if (Codex.inside(mx, my, left(s), top(s), CARD, TALL)) return c.id(); } return 0; }
}
