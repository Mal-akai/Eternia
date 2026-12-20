package eternia.progress;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.neoforged.neoforge.client.network.ClientPacketDistributor;

/**
 * The soul tree (Noxys, 20 Dec 2026): one perk tree for the soul, paid with soul points from maximum-Tao milestones.
 * Click a green node to learn it. Click a learned ability, or a skill in the Skills row, to put it on the selected key.
 */
final class TreeScreen extends Screen {
    static final int CREAM = 0xffeee6cd, GOLD = 0xffeac27c, MUTED = 0xff7f8f9a, GREEN = 0xff7fd48a, PANEL = 0xf00b1722, EDGE = 0xffbb986c;
    static final int NODE = 22;
    int slot = 0, scroll = 0;
    String hovered;

    TreeScreen() { super(Component.literal("Soul Tree")); }

    @Override public boolean isPauseScreen() { return false; }

    // Layout: the tree fills the screen with margins; cell size follows the number of columns and rows.
    int left() { return 30; }
    int top() { return 44; }
    int cellW() { return Math.max(NODE + 8, (width - 60) / Math.max(1, TreeData.columns)); }
    int cellH() { return Math.max(NODE + 10, (height - 100) / Math.max(1, TreeData.rows)); }
    int nx(TreeData.Node n) { return left() + n.x() * cellW() + (cellW() - NODE) / 2; }
    int ny(TreeData.Node n) { return top() + n.y() * cellH() + (cellH() - NODE) / 2 - scroll; }
    int bottom() { return height - 58; }
    int maxScroll() { return Math.max(0, top() + (TreeData.rows - 1) * cellH() + (cellH() + NODE) / 2 - bottom()); }
    boolean visible(int y) { return y >= top() && y + NODE <= bottom(); }
    int clipY(int y) { return Math.max(top(), Math.min(bottom(), y)); }

    @Override public boolean mouseScrolled(double x, double y, double sx, double sy) {
        if (y < top() || y > bottom() || maxScroll() == 0 || sy == 0) return false;
        scroll = Math.max(0, Math.min(maxScroll(), scroll + (sy > 0 ? -cellH() : cellH())));
        hovered = null;
        return true;
    }

    @Override public void extractRenderState(GuiGraphicsExtractor g, int mx, int my, float dt) {
        
        scroll = Math.max(0, Math.min(scroll, maxScroll()));
        var s = ProgressClient.state;
        var owned = s.nodes();
        g.text(font, "S O U L   T R E E", 12, 10, GOLD, true);
        String pts = s.free() + " soul points";
        g.text(font, pts, width - 12 - font.width(pts), 10, GREEN, true);
        int next = 100; while (next <= s.soulPeak()) next += next < 1000 ? 100 : 250;
        g.text(font, s.sealed() ? "Your soul is sealed by Systemus at 10 Tao. This tree opens when the seal lifts."
            : "Soul points come as your maximum Tao grows (next at " + next + "). Green: available. Gold: learned.", 12, 22, s.sealed() ? 0xffd4a05f : MUTED, false);

        // Branch titles.
        for (var b : TreeData.BRANCHES.values()) {
            int minX = Integer.MAX_VALUE, maxX = 0;
            for (var n : TreeData.NODES.values()) if (n.branch().equals(b.id())) { minX = Math.min(minX, nx(n)); maxX = Math.max(maxX, nx(n) + NODE); }
            if (minX != Integer.MAX_VALUE) g.centeredText(font, b.name(), (minX + maxX) / 2, top() - 10, b.color());
        }
        // Connections first, under the nodes.
        for (var n : TreeData.NODES.values()) for (String r : n.requires()) {
            var p = TreeData.NODES.get(r);
            if (p == null) continue;
            int color = owned.contains(n.id()) ? GOLD : owned.contains(r) ? GREEN : 0xff3a4a56;
            int x1 = nx(p) + NODE / 2, y1 = ny(p) + NODE, x2 = nx(n) + NODE / 2, y2 = ny(n);
            int mid = (y1 + y2) / 2;
            if (Math.max(y1, y2) < top() || Math.min(y1, y2) > bottom()) continue;
            g.verticalLine(x1, clipY(Math.min(y1, mid)), clipY(Math.max(y1, mid)), color);
            if (mid >= top() && mid <= bottom()) g.horizontalLine(Math.min(x1, x2), Math.max(x1, x2), mid, color);
            g.verticalLine(x2, clipY(Math.min(mid, y2)), clipY(Math.max(mid, y2)), color);
        }
        hovered = null;
        for (var n : TreeData.NODES.values()) {
            int x = nx(n), y = ny(n);
            if (!visible(y)) continue;
            boolean have = owned.contains(n.id()), ready = !have && TreeData.available(n, owned) && s.soulPeak() >= n.minTao();
            int branch = TreeData.BRANCHES.containsKey(n.branch()) ? TreeData.BRANCHES.get(n.branch()).color() : CREAM;
            g.fill(x, y, x + NODE, y + NODE, have ? 0xff3b2f17 : ready ? 0xff17331d : 0xff131c24);
            g.outline(x, y, NODE, NODE, have ? GOLD : ready ? (s.free() >= n.cost() ? GREEN : 0xff4f7a55) : 0xff3a4a56);
            String mark = n.ability() != null ? "✦" : n.name().substring(0, 1);
            if (n.ability() == null || !AbilityIcons.draw(g, n.ability(), x + 3, y + 3, 16))
                g.centeredText(font, mark, x + NODE / 2, y + 7, have ? GOLD : ready ? branch : MUTED);
            else if (!have && !ready) g.fill(x + 2, y + 2, x + NODE - 2, y + NODE - 2, 0x8809121b);
            int slotted = s.slots().indexOf(n.ability() == null ? "\u0000" : n.ability());
            if (slotted >= 0) { String k = keyName(slotted).substring(0, 1); g.text(font, k, x + NODE - 2 - font.width(k), y + 2, CREAM, true); }
            if (mx >= x && mx < x + NODE && my >= y && my < y + NODE) hovered = n.id();
        }
        if (maxScroll() > 0) {
            int h = Math.max(12, (bottom() - top()) / 4), track = Math.max(0, bottom() - top() - h);
            int y = top() + (int)((long)track * scroll / maxScroll());
            g.fill(width - 10, top(), width - 6, bottom(), 0xff202a35);
            g.fill(width - 10, y, width - 6, y + h, EDGE);
        }
        // Skills from books (and Tao Sight): click one to put it on the selected key.
        g.text(font, "Skills:", 12, height - 48, MUTED, false);
        int sx = 18 + font.width("Skills:");
        if (s.skills().isEmpty()) g.text(font, "none yet (learn them from skill books)", sx, height - 48, 0xff5b6872, false);
        for (String id : s.skills()) {
            var a = Abilities.ALL.get(id); if (a == null) continue;
            int w = font.width(a.name()) + 8;
            boolean on = s.slots().contains(id);
            g.fill(sx, height - 52, sx + w, height - 38, on ? 0xff3b2f17 : 0xff131c24);
            g.outline(sx, height - 52, w, 14, on ? GOLD : 0xff3a4a56);
            g.text(font, a.name(), sx + 4, height - 49, on ? GOLD : CREAM, false);
            sx += w + 4;
        }
        // Key slot picker for abilities.
        g.text(font, "Put learned abilities on:", 12, height - 26, MUTED, false);
        for (int i = 0; i < Progress.SLOTS; i++) {
            int bx = slotX(i), by = height - 30;
            g.fill(bx, by, bx + SLOT_W, by + 16, i == slot ? 0xff3b2f17 : 0xff131c24);
            g.outline(bx, by, SLOT_W, 16, i == slot ? GOLD : 0xff3a4a56);
            var a = Abilities.ALL.get(i < s.slots().size() ? s.slots().get(i) : "");
            g.centeredText(font, keyName(i) + ": " + (a == null ? "empty" : a.name()), bx + SLOT_W / 2, by + 4, i == slot ? GOLD : CREAM);
        }
        super.extractRenderState(g, mx, my, dt);
        if (hovered != null) g.setComponentTooltipForNextFrame(font, tooltip(TreeData.NODES.get(hovered), owned, s.free()), mx + eternia.codex.Codex.originX, my + eternia.codex.Codex.originY);
    }

    static final int SLOT_W = 92;
    int slotX(int i) { return 18 + font.width("Put learned abilities on:") + i * (SLOT_W + 4); }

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
        if (owned.contains(n.id())) out.add(Component.literal(a != null ? "Learned  •  click to put on " + keyName(slot) : "Learned").withColor(GOLD));
        else {
            out.add(Component.literal("Cost: " + n.cost() + " soul points").withColor(free >= n.cost() ? GREEN : 0xffd47f7f));
            var missing = new ArrayList<String>();
            for (String r : n.requires()) if (!owned.contains(r) && TreeData.NODES.containsKey(r)) missing.add(TreeData.NODES.get(r).name());
            if (!missing.isEmpty()) out.add(Component.literal("Needs: " + String.join(", ", missing)).withColor(0xffd47f7f));
            if (n.minTao() > 0) out.add(Component.literal("Your soul must hold " + n.minTao() + " Tao").withColor(ProgressClient.state.soulPeak() >= n.minTao() ? GREEN : 0xffd47f7f));
        }
        return out;
    }

    @Override public boolean mouseClicked(net.minecraft.client.input.MouseButtonEvent event, boolean doubleClick) {
        double x = event.x(), y = event.y();
        if (event.button() != com.mojang.blaze3d.platform.InputConstants.MOUSE_BUTTON_LEFT) return super.mouseClicked(event, doubleClick);
        for (int i = 0; i < Progress.SLOTS; i++) {
            int bx = slotX(i), by = height - 30;
            if (x >= bx && x < bx + SLOT_W && y >= by && y < by + 16) { slot = i; return true; }
        }
        int sx = 18 + font.width("Skills:");
        for (String id : ProgressClient.state.skills()) {
            var a = Abilities.ALL.get(id); if (a == null) continue;
            int w = font.width(a.name()) + 8;
            if (x >= sx && x < sx + w && y >= height - 52 && y < height - 38) {
                ClientPacketDistributor.sendToServer(new ProgressAction(ProgressAction.ASSIGN, id, slot)); return true;
            }
            sx += w + 4;
        }
        for (var n : TreeData.NODES.values()) {
            int nx = nx(n), ny = ny(n);
            if (!visible(ny) || x < nx || x >= nx + NODE || y < ny || y >= ny + NODE) continue;
            var owned = ProgressClient.state.nodes();
            if (owned.contains(n.id())) {
                if (n.ability() != null) ClientPacketDistributor.sendToServer(new ProgressAction(ProgressAction.ASSIGN, n.ability(), slot));
            } else ClientPacketDistributor.sendToServer(new ProgressAction(ProgressAction.BUY, n.id(), 0));
            return true;
        }
        return super.mouseClicked(event, doubleClick);
    }
}
