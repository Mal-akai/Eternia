package eternia.folk.client;

import com.mojang.blaze3d.platform.InputConstants;
import eternia.folk.HouseSync;
import eternia.text.Emphasis;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.client.network.ClientPacketDistributor;

/** The book of a Great House: a tab for each of the eight, its crest and people on the left, what a member does and gets on the right. */
public final class HouseScreen extends Screen {
    private static final int INK = 0xff3a2a1c, FADED = 0xff7a6448, SHEET = 0xfff0e4c0, PAPER = 0xffe6d6ac, WOOD = 0xff4e3420, EDGE = 0xff2a1a0e, GOLD = 0xffeac27c, PALE = 0xffc8b48c, GREEN = 0xff3f7a34;
    static final String CROWN = "crown";
    /** The tabs: the eight houses, and the Crown at the end. */
    private static final List<String> HOUSES = List.of("bastion", "lantern", "mercy", "hearth", "measure", "arch", "anvil", "horizon", CROWN);
    static final int SIDE = 118, TABS = 24;
    private HouseSync data;
    private int scroll, max;
    /** The player's own page as the server last told it, for the Codex; null where there is no Veyr. */
    private static HouseSync mine;

    private HouseScreen(HouseSync s) { super(Component.literal(s.name())); data = s; }

    public static void receive(HouseSync s) {
        var mc = Minecraft.getInstance();
        if (!s.open()) {
            mine = s;
            if (mc.gui.screen() instanceof HouseScreen open && open.data.house().equals(s.house())) open.data = s;
        } else if (mc.gui.screen() instanceof HouseScreen open) { if (!open.data.house().equals(s.house())) open.scroll = 0; open.data = s; }
        else mc.gui.setScreen(new HouseScreen(s));
    }
    /** For the Codex: who the player is in Veyr, and what to do next. Null where there is no Veyr. */
    public static String[] summary() { return mine == null ? null : new String[] {mine.title(), mine.next()}; }
    public static void leave() { mine = null; }
    public static void ask(String house) { ClientPacketDistributor.sendToServer(new HouseSync.Ask(house)); }
    public String shown() { return data.house(); }

    @Override public boolean isPauseScreen() { return false; }
    /** The binding of the book and its tabs, the same for the houses and the Crown. */
    record Frame(int width, int height) {
        int w() { return Math.min(400, width - 12); }
        int h() { return Math.min(236, height - 8); }
        int left() { return (width - w()) / 2; }
        int top() { return (height - h()) / 2; }
        int tabW() { return (w() - 8) / HOUSES.size(); }
        int tabX(int i) { return left() + 4 + i * tabW(); }
        boolean over(int i, double mx, double my) { return mx >= tabX(i) && mx < tabX(i) + tabW() - 2 && my >= top() + 3 && my < top() + TABS; }
        void draw(GuiGraphicsExtractor g, net.minecraft.client.gui.Font font, String shown, String mine, int mx, int my) {
            int x = left(), y = top(), w = w(), h = h();
            g.fill(x - 2, y - 2, x + w + 2, y + h + 2, EDGE);
            g.fill(x, y, x + w, y + h, WOOD);
            for (int i = 0; i < HOUSES.size(); i++) {
                boolean on = HOUSES.get(i).equals(shown), over = over(i, mx, my);
                g.fill(tabX(i), y + 3, tabX(i) + tabW() - 2, y + TABS, on ? SHEET : over ? 0xff8a6540 : 0xff6a4a2e);
                g.item(icon(HOUSES.get(i)), tabX(i) + (tabW() - 18) / 2, y + 5);
                if (HOUSES.get(i).equals(mine)) g.fill(tabX(i), y + TABS - 2, tabX(i) + tabW() - 2, y + TABS, 0xff6fe08a);
                if (over) { String n = HOUSES.get(i); g.setTooltipForNextFrame(font, Component.literal(n.equals(CROWN) ? "The Crown and elections" : "House " + n.substring(0, 1).toUpperCase(java.util.Locale.ROOT) + n.substring(1)), mx, my); }
            }
        }
        /** Turns to the tab that was clicked, if one was. */
        boolean click(double mx, double my) {
            for (int i = 0; i < HOUSES.size(); i++) if (over(i, mx, my)) {
                Minecraft.getInstance().getSoundManager().play(net.minecraft.client.resources.sounds.SimpleSoundInstance.forUI(net.minecraft.sounds.SoundEvents.BOOK_PAGE_TURN, 1));
                if (HOUSES.get(i).equals(CROWN)) CrownScreen.ask(); else ask(HOUSES.get(i));
                return true;
            }
            return false;
        }
    }
    private Frame frame() { return new Frame(width, height); }
    private int w() { return frame().w(); }
    private int h() { return frame().h(); }
    private int left() { return frame().left(); }
    private int top() { return frame().top(); }
    /** For the launch test: the middle of a house's tab. */
    public int[] tab(String house) { return new int[] {frame().tabX(HOUSES.indexOf(house)) + frame().tabW() / 2, top() + 12}; }
    static ItemStack icon(String tab) { return tab.equals(CROWN) ? new ItemStack(BuiltInRegistries.ITEM.getValue(Identifier.fromNamespaceAndPath("eternia", "royal_banner"))) : item(tab, "crest"); }
    private static ItemStack item(String house, String kind) { return new ItemStack(BuiltInRegistries.ITEM.getValue(Identifier.fromNamespaceAndPath("eternia", "house_" + house + "_" + kind))); }

    @Override public void extractBackground(GuiGraphicsExtractor g, int mx, int my, float dt) { g.fill(0, 0, width, height, 0x90030609); }
    @Override public void extractRenderState(GuiGraphicsExtractor g, int mx, int my, float dt) {
        int x = left(), y = top(), w = w(), h = h();
        frame().draw(g, font, data.house(), data.mine(), mx, my);
        side(g, x + 4, y + TABS, SIDE, h - TABS - 4);
        int sx = x + 4 + SIDE, sw = w - SIDE - 8, sy = y + TABS, bottom = y + h - 4;
        g.fill(sx, sy, sx + sw, bottom, SHEET);
        g.enableScissor(sx, sy, sx + sw, bottom);
        int at = body(g, sx + 8, sy + 7 - scroll, sw - 20);
        g.disableScissor();
        max = Math.max(0, at + scroll - bottom + 4); scroll = Math.min(scroll, max);
        if (max > 0) { int room = bottom - sy, bar = Math.max(12, room * room / (room + max)), by = sy + (room - bar) * scroll / max; g.fill(sx + sw - 4, by, sx + sw - 1, by + bar, 0xffb08a52); }
    }

    private void side(GuiGraphicsExtractor g, int x, int y, int w, int h) {
        g.fill(x, y, x + w, y + h, PAPER);
        g.pose().pushMatrix();
        g.pose().translate(x + (w - 64) / 2f, y + 4); g.pose().scale(4, 4);
        g.item(item(data.house(), "crest"), 0, 0);
        g.pose().popMatrix();
        int at = y + 72;
        middle(g, Component.literal(data.name()).withStyle(s -> s.withBold(true)), x, at, w, INK); at += 12;
        at = wrap(g, "\"" + data.motto() + "\"", x + 5, at, w - 10, FADED) + 4;
        at = wrap(g, "Head: **" + data.head() + "**", x + 5, at, w - 10, INK) + 4;
        g.fill(x + 5, at, x + w - 5, at + 1, 0xffb08a52); at += 5;
        g.text(font, "Players here", x + 5, at, FADED, false); at += 11;
        if (data.people().isEmpty()) { wrap(g, "Nobody yet. **Be the first!**", x + 5, at, w - 10, INK); return; }
        for (String s : data.people()) { if (at + 9 > y + h - 2) break; g.text(font, font.plainSubstrByWidth(s, w - 10), x + 5, at, INK, false); at += 10; }
    }
    private void middle(GuiGraphicsExtractor g, Component t, int x, int y, int w, int ink) { g.text(font, t, x + (w - font.width(t)) / 2, y, ink, false); }
    private int wrap(GuiGraphicsExtractor g, String s, int x, int y, int w, int ink) { for (var line : font.split(Emphasis.PAPER.of(s), w)) { g.text(font, line, x, y, ink, false); y += 10; } return y; }
    private int head(GuiGraphicsExtractor g, String s, int x, int y) { g.text(font, Component.literal(s).withStyle(t -> t.withBold(true)), x, y, 0xff8a4b00, false); return y + 12; }
    private void bar(GuiGraphicsExtractor g, int x, int y, int w, float full, String text) {
        g.fill(x, y, x + w, y + 12, EDGE);
        g.fill(x + 1, y + 1, x + 1 + Math.round((w - 2) * Math.clamp(full, 0, 1)), y + 11, 0xff4f8a3f);
        g.text(font, text, x + (w - font.width(text)) / 2, y + 2, 0xfffff4dc, true);
    }

    private int body(GuiGraphicsExtractor g, int x, int y, int w) {
        // Who you are and what to do now come first.
        String merit = data.merit() + " Merit";
        g.text(font, Component.literal(data.title()).withStyle(s -> s.withBold(true)), x, y, INK, false);
        g.text(font, merit, x + w - font.width(merit), y, FADED, false); y += 12;
        y = wrap(g, data.next(), x, y, w, INK) + 6;
        if (data.rank() < 0) {
            y = head(g, "What they do", x, y);
            y = wrap(g, data.about(), x, y, w, INK) + 6;
        } else {
            bar(g, x, y, w, data.to() == 0 ? 1 : (data.service() - data.from()) / (float) (data.to() - data.from()), data.to() == 0 ? data.service() + " Service, highest rank" : data.service() + " / " + data.to() + " Service");
            y = head(g, "Work today", x, y + 18);
            for (var r : data.work()) {
                g.text(font, r.done() ? "✔" : "•", x, y, r.done() ? GREEN : FADED, false);
                g.text(font, r.text(), x + 10, y, r.done() ? FADED : INK, false);
                String have = r.done() ? "done" : r.have();
                g.text(font, have, x + w - font.width(have), y, r.done() ? GREEN : FADED, false);
                y += 11;
            }
            y += 5;
        }
        y = head(g, "Counts by itself", x, y);
        y = wrap(g, data.deeds() + ".", x, y, w, INK) + 2;
        if (data.rank() >= 0) { bar(g, x, y, w, data.steps() >= 5 ? 1 : (data.steps() + data.part() / (float) data.step()) / 5, data.steps() + " / 5 Service today"); y += 18; } else y += 4;
        y = head(g, "What members get", x, y);
        String[] ranks = {"Member", "Fellow, 50 Service", "Steward, 150 Service"};
        for (int i = 0; i < 3; i++) {
            boolean on = i == data.rank();
            if (on) g.fill(x - 4, y - 2, x + w + 4, y + 11 + 10 * font.split(Emphasis.PAPER.of(data.gives().get(i)), w - 6).size(), 0xffdfe6b0);
            g.text(font, Component.literal(ranks[i]).withStyle(s -> s.withBold(true)), x, y, on ? GREEN : FADED, false); y += 10;
            y = wrap(g, data.gives().get(i), x + 6, y, w - 6, INK) + 3;
        }
        return y;
    }

    @Override public boolean mouseClicked(MouseButtonEvent e, boolean twice) {
        if (e.button() == InputConstants.MOUSE_BUTTON_LEFT && frame().click(e.x(), e.y())) return true;
        return super.mouseClicked(e, twice);
    }
    @Override public boolean mouseScrolled(double x, double y, double sx, double sy) { scroll = Math.clamp(scroll - (int) Math.signum(sy) * 20, 0, max); return true; }
    @Override public boolean keyPressed(KeyEvent e) { if (minecraft.options.keyInventory.matches(e)) { onClose(); return true; } return super.keyPressed(e); }
}
