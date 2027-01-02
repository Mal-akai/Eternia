package eternia.codex;

import com.mojang.blaze3d.platform.InputConstants;
import eternia.family.FamilyNet;
import eternia.family.Kin;
import eternia.text.Emphasis;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import net.neoforged.neoforge.client.network.ClientPacketDistributor;

/** The family: everybody on the left, whoever is chosen on the right, with their scores and what you can ask of them. */
public final class FamilyPanel extends Screen {
    private static final int ROW = 24, LIST = 112, GREEN = 0xff93dbb6, SHOWN = 30000;
    private static List<FamilyNet.Row> rows = List.of();
    private static long asked;
    private int chosen, scroll, down;
    private String armed = "";
    private static final TreeView TREE = new TreeView();
    private boolean tree, dragged;

    FamilyPanel() { super(Component.literal("Roleplay")); }
    public static void receive(FamilyNet.View v) {
        rows = v.rows(); TREE.set(v.tree());
        if (v.open()) Codex.open(Codex.FAMILY);
    }
    private static void ask() { long now = System.currentTimeMillis(); if (now - asked > SHOWN / 6) { asked = now; ClientPacketDistributor.sendToServer(new FamilyNet.Ask(true)); } }

    private int listW() { return Math.min(LIST, width * 2 / 5); }
    private int buttonsY(FamilyNet.Row r) { return height - 2 - 17 * ((r.buttons().size() + 1) / 2); }
    private int[] button(FamilyNet.Row r, int i) { int x = listW() + 8, w = (width - x - 6) / 2; return new int[] {x + i % 2 * (w + 2), buttonsY(r) + i / 2 * 17, w, 15}; }

    @Override public void extractRenderState(GuiGraphicsExtractor g, int mx, int my, float dt) {
        ask();
        if (rows.isEmpty()) { g.text(font, "Looking for your family...", 8, 8, Codex.MUTED, false); return; }
        chosen = Math.clamp(chosen, 0, rows.size() - 1); scroll = Math.clamp(scroll, 0, Math.max(0, rows.size() * ROW - height + 22));
        if (tree) {
            int heir = rows.stream().filter(r -> r.who().startsWith("your heir")).mapToInt(FamilyNet.Row::id).findFirst().orElse(0);
            TREE.draw(g, font, (gg, c, x, y, size) -> face(gg, new FamilyNet.Row(c.id(), c.name(), c.who(), c.face() == -1 && !c.who().equals("You") ? -1 : c.face(), "", new int[0], -1, List.of()), x, y, size), width, height - 18, mx, my, heir);
            key(g, "Back to the list", 2, height - 16, 100, mx, my); g.text(font, fit("Drag to look around, click somebody", width - 110), 108, height - 12, Codex.MUTED, false); return;
        }
        int lw = listW(); key(g, "Family tree", 2, height - 16, lw - 2, mx, my);
        g.enableScissor(0, 0, lw + 2, height - 18);
        for (int i = 0; i < rows.size(); i++) {
            var r = rows.get(i); int y = 2 + i * ROW - scroll; if (y > height || y + ROW < 0) continue;
            g.fill(2, y, lw, y + ROW - 2, i == chosen ? 0xff3b3020 : Codex.inside(mx, my, 2, y, lw - 2, ROW - 2) ? 0xff2b2119 : Codex.PANEL);
            if (i == chosen) g.fill(2, y, 4, y + ROW - 2, Codex.GOLD);
            face(g, r, 6, y + 3, 16);
            g.text(font, fit(r.name(), lw - 30), 26, y + 3, Codex.CREAM, false); g.text(font, fit(r.who().replaceFirst("^your ", ""), lw - 30), 26, y + 12, r.who().startsWith("your heir") ? Codex.GOLD : Codex.MUTED, false);
        }
        g.disableScissor();
        var r = rows.get(chosen); int x = lw + 8, w = width - x - 6, y = 4;
        face(g, r, x, y, 32);
        g.text(font, Component.literal(r.name()).withStyle(s -> s.withBold(true)), x + 38, y + 4, Codex.GOLD, false); g.text(font, fit(r.who(), w - 38), x + 38, y + 16, Codex.MUTED, false);
        y += 38;
        if (r.growth() >= 0) { g.fill(x, y, x + w, y + 4, 0xff3d3424); g.fill(x, y, x + w * r.growth() / 100, y + 4, GREEN); y += 8; }
        if (r.scores().length == 6) {
            int cell = w / 6;
            for (int i = 0; i < 6; i++) {
                int cx = x + i * cell, n = r.scores()[i], mod = Math.floorDiv(n - 10, 2); g.fill(cx, y, cx + cell - 2, y + 24, Codex.PANEL);
                String a = Kin.Score.values()[i].name(), b = n + " (" + (mod >= 0 ? "+" : "") + mod + ")"; if (font.width(b) > cell - 3) b = "" + n;
                g.text(font, a, cx + (cell - 2 - font.width(a)) / 2, y + 3, Codex.MUTED, false); g.text(font, b, cx + (cell - 2 - font.width(b)) / 2, y + 13, mod > 0 ? GREEN : Codex.CREAM, false);
                if (Codex.inside(mx, my, cx, y, cell - 2, 24)) { String t = Kin.Score.values()[i].title + ": " + Kin.Score.values()[i].use; g.text(font, fit(t, w - 38), x + 38, 28, Codex.CREAM, false); }
            }
            y += 30;
        }
        int end = r.buttons().isEmpty() ? height : buttonsY(r) - 4; var text = Emphasis.CHAT.of(r.about()); int tall = font.wordWrapHeight(text, w);
        down = Math.clamp(down, 0, Math.max(0, tall - (end - y)));
        g.enableScissor(x, y, x + w, end); g.textWithWordWrap(font, text, x, y - down, w, Codex.CREAM, false); g.disableScissor();
        for (int i = 0; i < r.buttons().size(); i++) {
            var b = r.buttons().get(i); int[] at = button(r, i); boolean over = Codex.inside(mx, my, at[0], at[1], at[2], at[3]), sure = armed.equals(b.command());
            g.fill(at[0], at[1], at[0] + at[2], at[1] + at[3], sure ? 0xff8a2f22 : over ? 0xff77582a : 0xff48351b);
            String label = fit(sure ? "Sure? Click again" : b.label(), at[2] - 4); g.text(font, label, at[0] + (at[2] - font.width(label)) / 2, at[1] + 4, Codex.CREAM, false);
        }
    }
    private void key(GuiGraphicsExtractor g, String s, int x, int y, int w, int mx, int my) { g.fill(x, y, x + w, y + 15, Codex.inside(mx, my, x, y, w, 15) ? 0xff77582a : 0xff48351b); g.text(font, s, x + (w - font.width(s)) / 2, y + 4, Codex.CREAM, false); }
    private void face(GuiGraphicsExtractor g, FamilyNet.Row r, int x, int y, int size) {
        g.fill(x - 1, y - 1, x + size + 1, y + size + 1, 0xff3d3424);
        if (r.face() < -1 && Minecraft.getInstance().level != null && Minecraft.getInstance().level.getEntity((int) (-2 - r.face())) instanceof net.minecraft.client.player.AbstractClientPlayer a) net.minecraft.client.gui.components.PlayerFaceExtractor.extractRenderState(g, a.getSkin(), x, y, size);
        else if (r.face() >= 0) eternia.folk.client.Face.draw(g, r.face(), x, y, size);
        else if (r.who().equals("You") && Minecraft.getInstance().player != null) net.minecraft.client.gui.components.PlayerFaceExtractor.extractRenderState(g, Minecraft.getInstance().player.getSkin(), x, y, size);
        else g.text(font, "?", x + (size - 5) / 2, y + (size - 8) / 2, Codex.MUTED, false);
    }
    private String fit(String s, int w) { return font.width(s) <= w ? s : font.plainSubstrByWidth(s, Math.max(0, w - font.width("..."))) + "..."; }

    @Override public boolean mouseClicked(MouseButtonEvent e, boolean twice) {
        if (e.button() != InputConstants.MOUSE_BUTTON_LEFT || rows.isEmpty()) return false;
        dragged = false;
        if (tree) { if (Codex.inside(e.x(), e.y(), 2, height - 16, 100, 15)) tree = false; return true; }
        if (Codex.inside(e.x(), e.y(), 2, height - 16, listW() - 2, 15)) { tree = true; TREE.centre(); return true; }
        if (e.x() < listW()) { int i = (int) (e.y() - 2 + scroll) / ROW; if (i >= 0 && i < rows.size()) { chosen = i; down = 0; armed = ""; } return true; }
        var r = rows.get(Math.clamp(chosen, 0, rows.size() - 1));
        for (int i = 0; i < r.buttons().size(); i++) {
            int[] at = button(r, i); if (!Codex.inside(e.x(), e.y(), at[0], at[1], at[2], at[3])) continue;
            var b = r.buttons().get(i);
            if (b.sure() && !armed.equals(b.command())) { armed = b.command(); return true; }
            armed = ""; Minecraft.getInstance().player.connection.sendCommand(b.command());
            if (b.command().equals("family end")) Minecraft.getInstance().gui.setScreen(null);   // the question comes as a message
            return true;
        }
        armed = ""; return false;
    }
    @Override public boolean mouseDragged(MouseButtonEvent e, double dx, double dy) { if (!tree) return false; TREE.drag(dx, dy); dragged = true; return true; }
    @Override public boolean mouseReleased(MouseButtonEvent e) {
        if (!tree || dragged || e.y() > height - 18) return false;
        int id = TREE.at(e.x(), e.y()); for (int i = 0; id != 0 && i < rows.size(); i++) if (rows.get(i).id() == id) { chosen = i; down = 0; armed = ""; tree = false; scroll = Math.max(0, (i - 2) * ROW); return true; }
        return false;
    }
    @Override public boolean mouseScrolled(double x, double y, double sx, double sy) { if (tree) { TREE.drag(0, sy * 12); return true; } if (x < listW()) scroll -= (int) (sy * 12); else down -= (int) (sy * 10); return true; }
    /** For the harness: what is on the page. */
    public static String read() { return String.join(" | ", rows.stream().map(r -> r.name() + ", " + r.who()).toList()); }
}
