package eternia.playtest;

import com.mojang.blaze3d.platform.InputConstants;
import java.util.List;
import java.util.Locale;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.neoforged.neoforge.client.network.ClientPacketDistributor;

/** The playtest menu: pages on the left, buttons on the right, a search box, and what the last button did at the bottom. */
final class TestScreen extends Screen {
    private static final int INK = 0xff152737, SOFT = 0xff486071, GOLD = 0xffffda8b, PALE = 0xffedf5f5, BAD = 0xffa81f1f, ROW = 15;
    private final List<TestMenu.Page> pages;
    /** Kept between visits, so testing the next thing on a list is two clicks. */
    private static int page;
    private static String query = "";
    private static int top;
    private EditBox search;
    private String armed = "", pressed = "";
    Component notice = Component.empty();
    private int listX, listY, listW, rows;
    private List<TestMenu.Entry> shown = List.of();

    TestScreen(List<TestMenu.Page> pages) {
        super(Component.literal("Playtest menu"));
        this.pages = pages;
        page = Math.min(page, pages.size() - 1);
    }

    int show(int to, String text) { page = to; top = 0; search.setValue(text); filter(); return shown.size(); }

    @Override protected void init() {
        search = addRenderableWidget(new EditBox(font, left() + 92, topY() + 40, right() - left() - 100, 14, Component.literal("Search")));
        search.setHint(Component.literal("Search this page..."));
        search.setMaxLength(40);
        search.setValue(query);
        search.setResponder(q -> { if (!q.equals(query)) { query = q; top = 0; armed = ""; } filter(); });
        filter();
    }
    private void filter() {
        String q = query.toLowerCase(Locale.ROOT).trim();
        shown = pages.get(page).entries().stream().filter(e -> q.isEmpty() || (e.name().getString() + " " + e.hint()).toLowerCase(Locale.ROOT).contains(q)).toList();
    }

    @Override public boolean isPauseScreen() { return false; }
    private int panelW() { return Math.min(420, width - 8); }
    private int panelH() { return Math.min(232, height - 4); }
    private int left() { return (width - panelW()) / 2; }
    private int right() { return left() + panelW(); }
    private int topY() { return (height - panelH()) / 2; }
    private static boolean inside(double x, double y, int l, int t, int w, int h) { return x >= l && x < l + w && y >= t && y < t + h; }
    private String fit(String s, int w) { return font.width(s) <= w ? s : font.plainSubstrByWidth(s, Math.max(0, w - font.width("..."))) + "..."; }

    @Override public void extractRenderState(GuiGraphicsExtractor g, int mx, int my, float dt) {
        int l = left(), t = topY(), r = right(), b = t + panelH(), nav = l + 84;
        g.fill(l + 3, t + 4, r + 3, b + 4, 0x40223648);
        g.fill(l, t, r, b, 0xfff3f8f8);
        g.fill(l, t, r, t + 22, INK);
        g.fill(l, t + 22, r, t + 23, 0xffbf9550);
        g.fill(l, t + 23, nav, b, 0xffdae8e9);
        g.text(font, "Playtest menu", l + 8, t + 7, GOLD, false);
        String temporary = "Temporary, for testing";
        g.text(font, temporary, r - 8 - font.width(temporary), t + 7, 0xff9fb4c0, false);
        for (int i = 0; i < pages.size(); i++) {
            int y = t + 28 + i * 22;
            boolean active = i == page;
            g.fill(l + 4, y, l + 80, y + 20, active ? INK : inside(mx, my, l + 4, y, 76, 20) ? 0xffffffff : PALE);
            if (active) g.fill(l + 4, y, l + 7, y + 20, GOLD);
            g.text(font, pages.get(i).name(), l + 12, y + 6, active ? GOLD : INK, false);
        }
        int x = nav + 8, w = r - x - 8;
        var about = font.split(eternia.text.Emphasis.PAPER.of(pages.get(page).about()), w);
        if (!about.isEmpty()) g.text(font, about.getFirst(), x, t + 28, INK, false);
        listX = x; listY = t + 58; listW = w; rows = Math.max(1, (b - 40 - listY) / ROW);
        top = Math.clamp(top, 0, Math.max(0, shown.size() - rows));
        if (shown.isEmpty()) g.text(font, "Nothing here has that name.", x, listY + 4, SOFT, false);
        TestMenu.Entry under = null;
        for (int i = 0; i < rows && top + i < shown.size(); i++) {
            var e = shown.get(top + i);
            int y = listY + i * ROW;
            boolean hover = inside(mx, my, x, y, w - 6, ROW - 1), sure = armed.equals(e.command());
            if (hover) under = e;
            g.fill(x, y, x + w - 6, y + ROW - 1, sure ? BAD : hover ? INK : PALE);
            String name = sure ? "Click again: " + e.name().getString() : e.name().getString();
            g.text(font, fit(name, w - 14), x + 4, y + 3, sure ? 0xffffffff : hover ? GOLD : INK, false);
            int used = font.width(name) + 14, room = w - 14 - used;
            if (!sure && room > 40) g.text(font, fit(e.hint(), room), x + used, y + 3, hover ? 0xff9fb4c0 : SOFT, false);
        }
        if (shown.size() > rows) {
            int h = rows * ROW, bar = Math.max(8, h * rows / shown.size()), at = (h - bar) * top / (shown.size() - rows);
            g.fill(r - 11, listY, r - 8, listY + h, 0xffdae8e9);
            g.fill(r - 11, listY + at, r - 8, listY + at + bar, SOFT);
        }
        // What the last button did, until the mouse is on another one; then that one's whole hint.
        int fy = b - 34;
        g.fill(x, fy - 3, r - 8, fy - 2, 0xffbf9550);
        var foot = under != null && !under.hint().isEmpty() && !under.command().equals(pressed) ? Component.literal(under.hint()) : Component.literal(notice.getString());
        for (var line : font.split(foot, w).stream().limit(3).toList()) { g.text(font, line, x, fy, INK, false); fy += 10; }
        super.extractRenderState(g, mx, my, dt);
    }

    @Override public boolean mouseClicked(MouseButtonEvent e, boolean doubleClick) {
        if (e.button() == InputConstants.MOUSE_BUTTON_LEFT) {
            for (int i = 0; i < pages.size(); i++) if (inside(e.x(), e.y(), left() + 4, topY() + 28 + i * 22, 76, 20)) {
                page = i; top = 0; armed = ""; notice = Component.empty();
                search.setValue(""); filter();
                click();
                return true;
            }
            int row = (int) Math.floor((e.y() - listY) / ROW);
            if (row >= 0 && row < rows && top + row < shown.size() && inside(e.x(), e.y(), listX, listY + row * ROW, listW - 6, ROW - 1)) { press(shown.get(top + row)); return true; }
        }
        return super.mouseClicked(e, doubleClick);
    }
    private void press(TestMenu.Entry e) {
        click();
        if ((e.flags() & TestMenu.CONFIRM) != 0 && !armed.equals(e.command())) { armed = e.command(); return; }
        armed = "";
        pressed = e.command();
        notice = Component.literal("...");
        ClientPacketDistributor.sendToServer(new TestMessages.Press(e.command()));
        if ((e.flags() & TestMenu.CLOSE) != 0) onClose();
    }
    private static void click() { Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK.value(), 1)); }

    @Override public boolean mouseScrolled(double x, double y, double dx, double dy) { top -= (int) Math.signum(dy) * 3; armed = ""; return true; }
    /** The key that opens the menu also closes it, unless you are typing. */
    @Override public boolean keyPressed(KeyEvent e) {
        if (!search.isFocused() && TestClient.OPEN.matches(e)) { onClose(); return true; }
        return super.keyPressed(e);
    }
}
