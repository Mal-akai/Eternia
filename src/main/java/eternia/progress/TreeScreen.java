package eternia.progress;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import net.neoforged.neoforge.client.network.ClientPacketDistributor;

/**
 * The Soul Tree as a celestial chart (Noxys, 20 Dec 2026; direction #49): the soul glows at the centre and every buff is
 * a small star on a ray leaving it. Drag to move around, scroll to zoom, click a bright star to learn it. Learned stars
 * shine gold and bloom when the server confirms them. Original presentation; all purchase rules stay on the server.
 */
final class TreeScreen extends Screen {
    static final int CREAM = 0xffeee6cd, GOLD = 0xffeac27c, MUTED = 0xff7f8f9a, GREEN = 0xff7fd48a, TEAL = 0xff4cbcb0;
    static final int NODE = 22; // kept for older callers
    double panX, panY, zoom = 1;
    double pressX, pressY; boolean dragging;
    String hovered;
    /** When each star was first seen learned (for the bloom). */
    final Map<String, Long> bloom = new HashMap<>();
    List<String> lastOwned;

    TreeScreen() { super(Component.literal("Soul Tree")); }
    @Override public boolean isPauseScreen() { return false; }

    int top() { return 30; }
    int cx() { return width / 2; }
    int cy() { return top() + (height - top()) / 2 + 10; }
    double sx(TreeData.Node n) { return cx() + panX + n.x() * zoom; }
    double sy(TreeData.Node n) { return cy() + panY + n.y() * zoom; }
    int starSize(TreeData.Node n) { return Math.max(3, (int) Math.round((n.ability() != null || "open_nth".equals(n.perk()) ? 7 : 4) * Math.min(1.6, zoom))); }

    @Override public void extractRenderState(GuiGraphicsExtractor g, int mx, int my, float dt) {
        var s = ProgressClient.state;
        var owned = s.nodes();
        long now = System.currentTimeMillis();
        if (lastOwned != null) for (String id : owned) if (!lastOwned.contains(id)) bloom.put(id, now);
        lastOwned = owned;
        // Field: deep night with faint fixed stars that drift slowly with the view.
        g.fill(0, top(), width, height, 0xff060b12);
        g.enableScissor(0, top(), width, height);
        long seed = 77;
        for (int i = 0; i < 160; i++) {
            seed = seed * 6364136223846793005L + 1442695040888963407L;
            int x = (int) Math.floorMod((long) ((seed >>> 33) % 2000) + (long) (panX * 0.3), (long) Math.max(1, width));
            int y = top() + (int) Math.floorMod((long) ((seed >>> 13) % 2000) + (long) (panY * 0.3), (long) Math.max(1, height - top()));
            g.fill(x, y, x + 1, y + 1, (0x30 + (int) ((seed >>> 50) & 0x3f)) << 24 | 0xcfe0ff);
        }
        // The soul at the centre: a soft glow that breathes.
        int scx = (int) (cx() + panX), scy = (int) (cy() + panY);
        double breathe = 1 + 0.12 * Math.sin(now / 600.0);
        int glow = (int) (18 * zoom * breathe);
        for (int r = glow; r > 0; r -= 2) {
            int a = Math.min(200, (int) (220.0 * (1 - (double) r / glow)));
            g.fill(scx - r, scy - r * 3 / 4, scx + r, scy + r * 3 / 4, (a / 6) << 24 | 0x4cbcb0);
        }
        g.fill(scx - 3, scy - 3, scx + 3, scy + 3, 0xffe8fbf7);
        // Lines between stars.
        for (var n : TreeData.NODES.values()) for (String r : n.requires()) {
            var p = TreeData.NODES.get(r);
            if (p == null) continue;
            int color = owned.contains(n.id()) ? 0xc0eac27c : owned.contains(r) ? 0x904cbcb0 : 0x40607888;
            line(g, sx(p), sy(p), sx(n), sy(n), color);
        }
        // Rays from the soul to the first star of each line.
        for (var n : TreeData.NODES.values()) if (n.requires().isEmpty())
            line(g, scx, scy, sx(n), sy(n), owned.contains(n.id()) ? 0x80eac27c : 0x30607888);
        // Stars.
        hovered = null;
        for (var n : TreeData.NODES.values()) {
            int x = (int) sx(n), y = (int) sy(n), sz = starSize(n);
            if (x < -10 || x > width + 10 || y < top() - 10 || y > height + 10) continue;
            boolean have = owned.contains(n.id());
            boolean ready = !have && !s.sealed() && TreeData.available(n, owned) && s.soulPeak() >= n.minTao();
            int branch = TreeData.BRANCHES.containsKey(n.branch()) ? TreeData.BRANCHES.get(n.branch()).color() : CREAM;
            int color = have ? GOLD : ready ? (s.free() >= n.cost() ? branch : (branch & 0x00ffffff) | 0x90000000) : 0xff334250;
            Long b = bloom.get(n.id());
            if (b != null && now - b < 900) { // server-confirmed purchase: a short bloom
                int r = (int) (sz + (now - b) / 60);
                int a = (int) (200 * (1 - (now - b) / 900.0));
                g.fill(x - r, y - r, x + r, y + r, a << 24 | 0xfff2c8);
            }
            if (have || ready) g.fill(x - sz, y - sz, x + sz, y + sz, (have ? 0x40 : 0x24) << 24 | (color & 0xffffff));
            g.fill(x - sz / 2 - 1, y - 1, x + sz / 2 + 1, y + 1, color);  // a four-pointed star
            g.fill(x - 1, y - sz / 2 - 1, x + 1, y + sz / 2 + 1, color);
            if (n.ability() != null && zoom >= 0.9) AbilityIcons.draw(g, n.ability(), x - 8, y - sz - 18, 16);
            if (Math.abs(mx - x) <= sz + 2 && Math.abs(my - y) <= sz + 2 && my >= top()) hovered = n.id();
        }
        g.disableScissor();
        // Header.
        g.fill(0, 0, width, top(), 0xff0b1722);
        g.text(font, "S O U L   T R E E", 10, 6, GOLD, true);
        String pts = s.free() + " soul points";
        g.text(font, pts, width - 10 - font.width(pts), 6, GREEN, true);
        int next = 100; while (next <= s.soulPeak()) next += next < 1000 ? 100 : 250;
        String sub = s.sealed() ? "Sealed by Systemus at 10 Tao. The stars wake when the seal lifts."
            : "Next soul points at " + next + " max Tao. Drag to move, scroll to zoom, click a bright star.";
        g.text(font, sub, 10, 18, s.sealed() ? 0xffd4a05f : MUTED, false);
        super.extractRenderState(g, mx, my, dt);
        if (hovered != null) g.setComponentTooltipForNextFrame(font, tooltip(TreeData.NODES.get(hovered), owned, s.free()), mx + eternia.codex.Codex.originX, my + eternia.codex.Codex.originY);
    }

    static void line(GuiGraphicsExtractor g, double x1, double y1, double x2, double y2, int color) {
        double len = Math.hypot(x2 - x1, y2 - y1);
        int steps = (int) Math.min(400, Math.max(1, len / 2));
        for (int i = 0; i <= steps; i++) {
            int x = (int) (x1 + (x2 - x1) * i / steps), y = (int) (y1 + (y2 - y1) * i / steps);
            g.fill(x, y, x + 1, y + 1, color);
        }
    }

    static String keyName(int i) {
        String k = ProgressClient.CAST[i].getTranslatedKeyMessage().getString();
        return k.length() > 3 ? k.substring(0, 3) : k;
    }

    List<Component> tooltip(TreeData.Node n, List<String> owned, int free) {
        var out = new ArrayList<Component>();
        out.add(Component.literal(n.name()).withColor(GOLD));
        if (!n.description().isEmpty()) out.add(Component.literal(n.description()).withColor(CREAM));
        var a = n.ability() == null ? null : Abilities.ALL.get(n.ability());
        if (a != null) {
            out.add(Component.literal("Ability: " + a.description()).withColor(0xff9fd0ff));
            out.add(Component.literal("Costs " + a.cost() + " " + a.fuel().name().charAt(0) + a.fuel().name().substring(1).toLowerCase() + "  •  recharge " + a.cooldownTicks() / 20 + "s").withColor(MUTED));
        }
        if (owned.contains(n.id())) out.add(Component.literal(a != null ? "Learned  •  put it on a key in Skills" : "Learned").withColor(GOLD));
        else {
            out.add(Component.literal("Cost: " + n.cost() + " soul point" + (n.cost() == 1 ? "" : "s")).withColor(free >= n.cost() ? GREEN : 0xffd47f7f));
            var missing = new ArrayList<String>();
            for (String r : n.requires()) if (!owned.contains(r) && TreeData.NODES.containsKey(r)) missing.add(TreeData.NODES.get(r).name());
            if (!missing.isEmpty()) out.add(Component.literal("Needs: " + String.join(", ", missing)).withColor(0xffd47f7f));
            if (n.minTao() > 0) out.add(Component.literal("Your soul must hold " + n.minTao() + " Tao").withColor(ProgressClient.state.soulPeak() >= n.minTao() ? GREEN : 0xffd47f7f));
        }
        return out;
    }

    @Override public boolean mouseScrolled(double x, double y, double sx, double sy) {
        double before = zoom;
        zoom = Math.max(0.35, Math.min(2.5, zoom * (sy > 0 ? 1.15 : 1 / 1.15)));
        // Zoom towards the cursor.
        panX = (x - cx()) - (x - cx() - panX) * zoom / before;
        panY = (y - cy()) - (y - cy() - panY) * zoom / before;
        return true;
    }

    @Override public boolean mouseDragged(MouseButtonEvent e, double dx, double dy) {
        if (Math.abs(e.x() - pressX) + Math.abs(e.y() - pressY) > 3) dragging = true;
        if (dragging) { panX += dx; panY += dy; }
        return true;
    }

    @Override public boolean mouseClicked(MouseButtonEvent e, boolean doubleClick) {
        pressX = e.x(); pressY = e.y(); dragging = false;
        if (e.button() != com.mojang.blaze3d.platform.InputConstants.MOUSE_BUTTON_LEFT) return true;
        for (var n : TreeData.NODES.values()) {
            int sz = starSize(n);
            if (Math.abs(e.x() - sx(n)) <= sz + 2 && Math.abs(e.y() - sy(n)) <= sz + 2 && e.y() >= top()) {
                if (!ProgressClient.state.nodes().contains(n.id())) ClientPacketDistributor.sendToServer(new ProgressAction(ProgressAction.BUY, n.id(), 0));
                return true;
            }
        }
        return true;
    }

    @Override public boolean mouseReleased(MouseButtonEvent e) { dragging = false; return true; }

    /** Launch-test helper: where a star is drawn at the default view, for a panel of w x h. */
    static int[] centre(String id, int w, int h) {
        var n = TreeData.NODES.get(id);
        int cx = w / 2, cy = 30 + (h - 30) / 2 + 10;
        return new int[]{cx + n.x(), cy + n.y()};
    }
}
