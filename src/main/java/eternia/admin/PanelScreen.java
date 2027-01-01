package eternia.admin;

import com.mojang.blaze3d.platform.InputConstants;
import eternia.text.Emphasis;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.MultiLineEditBox;
import net.minecraft.client.gui.screens.ChatScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.neoforged.neoforge.client.network.ClientPacketDistributor;

/** The admin panel: pages on the left, one list of buttons on the right, and what the last click did at the bottom. */
public final class PanelScreen extends Screen {
    private static final int INK = 0xff152737, SOFT = 0xff486071, GOLD = 0xffffda8b, PALE = 0xffedf5f5, WRONG = 0xffa81f1f, FINE = 0xff0b6b2e, ROW = 15;
    PanelNet.Show now;
    private final Map<String, Integer> tops = new HashMap<>();   // how far down each page was
    private String armed = "";
    private int listX, listY, listW, rows;
    /** The button whose text is being written, and the box for it. */
    PanelNet.Row writing;
    private MultiLineEditBox box;
    private static final int FIGURE = 84;

    PanelScreen(PanelNet.Show first) { super(Component.literal("Admin")); now = first; }
    void show(PanelNet.Show m) { now = m; armed = ""; }

    @Override protected void init() { if (writing != null) write(writing, box == null ? writing.text() : box.getValue()); }
    /** Opens the box: Enter or Save sends it, Esc leaves everything as it was. */
    private void write(PanelNet.Row r, String text) {
        clearWidgets(); writing = r; int nav = left() + 84;
        box = addRenderableWidget(MultiLineEditBox.builder().setX(nav + 8).setY(topY() + 50).setTextColor(INK).setTextShadow(false).setCursorColor(INK).setShowBackground(false).build(font, right() - nav - 16, 92, Component.literal(r.name())));
        box.setCharacterLimit(r.most()); box.setValue(text); setFocused(box);
    }
    private void done(boolean save) {
        var r = writing; String text = box.getValue().replaceAll("\\s+", " ").strip();
        writing = null; box = null; clearWidgets(); setFocused(null); click();
        if (save) send(text.isEmpty() ? r.command() : r.command() + " " + text);
    }
    private int saveY() { return topY() + 160; }
    private void box(GuiGraphicsExtractor g, int mx, int my, int x, int w, int b) {
        String what = writing.name().contains(":") ? writing.name().substring(0, writing.name().indexOf(':')) : writing.name().replace("...", "");
        g.text(font, Component.literal(what.strip()).withStyle(s -> s.withBold(true)), x, topY() + 32, INK, false);
        g.fill(x - 1, topY() + 49, x + w + 1, topY() + 143, 0xffbf9550); g.fill(x, topY() + 50, x + w, topY() + 142, 0xffffffff);
        for (int i = 0; i < 2; i++) {
            int l = x + i * 74; boolean over = inside(mx, my, l, saveY(), 70, 16);
            g.fill(l, saveY(), l + 70, saveY() + 16, over ? INK : i == 0 ? 0xffc9e4cf : PALE);
            String s = i == 0 ? "Save" : "Cancel"; g.text(font, s, l + (70 - font.width(s)) / 2, saveY() + 4, over ? GOLD : INK, false);
        }
        int y = b - 34; g.fill(x, y - 3, x + w, y - 2, 0xffbf9550);
        for (var line : font.split(Emphasis.PAPER.of(writing.hint().isEmpty() ? "**Enter** saves. **Esc** goes back." : writing.hint()), w).stream().limit(3).toList()) { g.text(font, line, x, y, INK, false); y += 10; }
    }

    @Override public boolean isPauseScreen() { return false; }
    private int panelW() { return Math.min(420, width - 8); }
    private int panelH() { return Math.min(232, height - 4); }
    private int left() { return (width - panelW()) / 2; }
    private int right() { return left() + panelW(); }
    private int topY() { return (height - panelH()) / 2; }
    private int top() { return Math.clamp(tops.getOrDefault(now.page(), 0), 0, Math.max(0, now.rows().size() - rows)); }
    private static boolean inside(double x, double y, int l, int t, int w, int h) { return x >= l && x < l + w && y >= t && y < t + h; }
    private String fit(String s, int w) { return font.width(s) <= w ? s : font.plainSubstrByWidth(s, Math.max(0, w - font.width("..."))) + "..."; }

    @Override public void extractRenderState(GuiGraphicsExtractor g, int mx, int my, float dt) {
        int l = left(), t = topY(), r = right(), b = t + panelH(), nav = l + 84;
        g.fill(l + 3, t + 4, r + 3, b + 4, 0x40223648);
        g.fill(l, t, r, b, 0xfff3f8f8);
        g.fill(l, t, r, t + 22, INK);
        g.fill(l, t + 22, r, t + 23, 0xffbf9550);
        g.fill(l, t + 23, nav, b, 0xffdae8e9);
        g.text(font, "Admin", l + 8, t + 7, GOLD, false);
        g.text(font, fit(now.title(), r - nav - 16), nav + 8, t + 7, 0xffffffff, false);
        for (int i = 0; i < Panel.TABS.size(); i++) {
            int y = t + 28 + i * 22; boolean active = i == now.tab();
            g.fill(l + 4, y, l + 80, y + 20, active ? INK : inside(mx, my, l + 4, y, 76, 20) ? 0xffffffff : PALE);
            if (active) g.fill(l + 4, y, l + 7, y + 20, GOLD);
            g.text(font, Panel.TABS.get(i), l + 12, y + 6, active ? GOLD : INK, false);
            int n = i < now.counts().size() ? now.counts().get(i) : 0;
            if (n > 0) { String s = "" + n; int w = font.width(s); g.fill(l + 72 - w, y + 5, l + 77, y + 16, WRONG); g.text(font, s, l + 75 - w, y + 7, 0xffffffff, false); }
        }
        int x = nav + 8, w = r - x - 8, y0 = t + 28;
        if (writing != null) { box(g, mx, my, x, w, b); super.extractRenderState(g, mx, my, dt); return; }
        for (var line : font.split(Emphasis.PAPER.of(now.about()), w).stream().limit(4).toList()) { g.text(font, line, x, y0, INK, false); y0 += 10; }
        int all0 = w;
        if (now.figure() >= 0 && minecraft.level != null && minecraft.level.getEntity(now.figure()) instanceof net.minecraft.world.entity.LivingEntity e) {
            int fx = r - FIGURE - 4, fy = y0 + 4, bottom = b - 42; w -= FIGURE;
            g.fillGradient(fx, fy, r - 8, bottom, 0xff9db3a8, 0xffcdbf94);
            net.minecraft.client.gui.screens.inventory.InventoryScreen.extractEntityInInventoryFollowsMouse(g, fx, fy, r - 8, bottom, Math.round((bottom - fy) * .74f / Math.max(.5f, e.getBbHeight())), .06f, mx, my, e);
        }
        listX = x; listY = y0 + 4; listW = w; rows = Math.max(1, (b - 40 - listY) / ROW);
        int top = top(); var all = now.rows(); PanelNet.Row under = null;
        for (int i = 0; i < rows && top + i < all.size(); i++) {
            var e = all.get(top + i); int y = listY + i * ROW;
            if ((e.flags() & PanelNet.HEAD) != 0) { g.text(font, Component.literal(e.name()).withStyle(s -> s.withBold(true)), x + 2, y + 4, SOFT, false); g.fill(x, y + ROW - 2, x + w - 6, y + ROW - 1, 0xffbf9550); continue; }
            boolean hover = inside(mx, my, x, y, w - 6, ROW - 1), sure = armed.equals(e.command());
            if (hover) under = e;
            g.fill(x, y, x + w - 6, y + ROW - 1, sure ? WRONG : hover ? INK : PALE);
            int end = font.width(e.end());
            if (!sure && end > 0) g.text(font, e.end(), x + w - 10 - end, y + 3, e.tone() == PanelNet.GOOD ? hover ? 0xff6fe08a : FINE : e.tone() == PanelNet.BAD ? hover ? 0xffff7a6b : WRONG : hover ? 0xff9fb4c0 : SOFT, false);
            g.text(font, fit(sure ? "Click again: " + e.name() : e.name(), w - 18 - (sure ? 0 : end)), x + 4, y + 3, sure ? 0xffffffff : hover ? GOLD : INK, false);
        }
        if (all.size() > rows) {
            int h = rows * ROW, bar = Math.max(8, h * rows / all.size()), at = (h - bar) * top / (all.size() - rows);
            g.fill(x + w - 3, listY, x + w, listY + h, 0xffdae8e9);
            g.fill(x + w - 3, listY + at, x + w, listY + at + bar, SOFT);
        }
        // What the button under the mouse does, otherwise what the last click did.
        int fy = b - 34;
        g.fill(x, fy - 3, r - 8, fy - 2, 0xffbf9550);
        var foot = under != null && !under.hint().isEmpty() ? Emphasis.PAPER.of(under.hint()) : Component.literal(now.notice().getString());
        for (var line : font.split(foot, all0).stream().limit(3).toList()) { g.text(font, line, x, fy, INK, false); fy += 10; }
        super.extractRenderState(g, mx, my, dt);
    }

    @Override public boolean mouseClicked(MouseButtonEvent e, boolean doubleClick) {
        if (writing != null) {
            if (e.button() == InputConstants.MOUSE_BUTTON_LEFT) for (int i = 0; i < 2; i++) if (inside(e.x(), e.y(), left() + 92 + i * 74, saveY(), 70, 16)) { done(i == 0); return true; }
            return super.mouseClicked(e, doubleClick);
        }
        if (e.button() == InputConstants.MOUSE_BUTTON_LEFT) {
            for (int i = 0; i < Panel.TABS.size(); i++) if (inside(e.x(), e.y(), left() + 4, topY() + 28 + i * 22, 76, 20)) { click(); send("admin page " + Panel.TABS.get(i).toLowerCase(java.util.Locale.ROOT)); return true; }
            int row = (int) Math.floor((e.y() - listY) / ROW), top = top();
            if (row >= 0 && row < rows && top + row < now.rows().size() && inside(e.x(), e.y(), listX, listY + row * ROW, listW - 6, ROW - 1)) { press(now.rows().get(top + row)); return true; }
        }
        return super.mouseClicked(e, doubleClick);
    }
    void press(PanelNet.Row r) {
        if ((r.flags() & PanelNet.HEAD) != 0 || r.command().isEmpty()) return;
        click();
        if ((r.flags() & PanelNet.TYPE) != 0) { Minecraft.getInstance().gui.setScreen(new ChatScreen("/" + r.command() + " ", false)); return; }
        if ((r.flags() & PanelNet.WRITE) != 0) { armed = ""; write(r, r.text()); return; }
        if ((r.flags() & PanelNet.CONFIRM) != 0 && !armed.equals(r.command())) { armed = r.command(); return; }
        armed = "";
        boolean close = (r.flags() & PanelNet.CLOSE) != 0;
        if (close) onClose();
        send(r.command());
    }
    private void send(String command) { ClientPacketDistributor.sendToServer(new PanelNet.Press(now.page(), command)); }
    private static void click() { Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK.value(), 1)); }

    @Override public boolean mouseScrolled(double x, double y, double dx, double dy) { if (writing != null) return super.mouseScrolled(x, y, dx, dy); tops.put(now.page(), Math.max(0, top() - (int) Math.signum(dy) * 3)); armed = ""; return true; }
    @Override public boolean keyPressed(KeyEvent e) {
        if (writing != null) {
            if (e.key() == InputConstants.KEY_ESCAPE) { done(false); return true; }
            if (e.key() == InputConstants.KEY_RETURN || e.key() == InputConstants.KEY_NUMPADENTER) { done(true); return true; }
            return super.keyPressed(e);
        }
        if (PanelClient.OPEN.matches(e)) { onClose(); return true; }
        return super.keyPressed(e);
    }
    /** For pictures and tests: writes this in the open box and saves it. */
    void answer(String text) { box.setValue(text); done(true); }
}
