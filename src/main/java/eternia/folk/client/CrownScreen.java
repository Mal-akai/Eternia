package eternia.folk.client;

import com.mojang.blaze3d.platform.InputConstants;
import eternia.folk.CrownSync;
import eternia.text.Emphasis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import net.neoforged.neoforge.client.network.ClientPacketDistributor;

/** The book of the Crown: who rules and what they promised on the left, the election and the ballot on the right. It shares its tabs with the {@link HouseScreen}. */
public final class CrownScreen extends Screen {
    private static final int INK = 0xff3a2a1c, FADED = 0xff7a6448, SHEET = 0xfff0e4c0, PAPER = 0xffe6d6ac, EDGE = 0xff2a1a0e, GREEN = 0xff3f7a34, ROW = 32;
    private CrownSync data;
    private int scroll, max, firstRow;
    private CrownScreen(CrownSync s) { super(Component.literal("The Crown of Veyr")); data = s; }

    public static void receive(CrownSync s) {
        var mc = Minecraft.getInstance();
        if (mc.gui.screen() instanceof CrownScreen open) open.data = s; else if (s.open()) mc.gui.setScreen(new CrownScreen(s));
    }
    public static void ask() { ClientPacketDistributor.sendToServer(new CrownSync.Vote("")); }
    /** For the picture run: the middle of a candidate's row. */
    public int[] row(int i) { return new int[] {sheetX() + 40, firstRow + i * ROW + ROW / 2}; }

    @Override public boolean isPauseScreen() { return false; }
    private HouseScreen.Frame frame() { return new HouseScreen.Frame(width, height); }
    private int sheetX() { return frame().left() + 4 + HouseScreen.SIDE; }
    private int sheetW() { return frame().w() - HouseScreen.SIDE - 8; }

    @Override public void extractBackground(GuiGraphicsExtractor g, int mx, int my, float dt) { g.fill(0, 0, width, height, 0x90030609); }
    @Override public void extractRenderState(GuiGraphicsExtractor g, int mx, int my, float dt) {
        var f = frame(); f.draw(g, font, HouseScreen.CROWN, "", mx, my);
        int x = f.left() + 4, y = f.top() + HouseScreen.TABS, bottom = f.top() + f.h() - 4, w = HouseScreen.SIDE;
        g.fill(x, y, x + w, bottom, PAPER);
        g.enableScissor(x, y, x + w, bottom);
        g.pose().pushMatrix(); g.pose().translate(x + (w - 48) / 2f, y + 4); g.pose().scale(3, 3); g.item(HouseScreen.icon(HouseScreen.CROWN), 0, 0); g.pose().popMatrix();
        int at = y + 56;
        for (var line : font.split(Component.literal(data.ruler()).withStyle(s -> s.withBold(true)), w - 8)) { g.text(font, line, x + (w - font.width(line)) / 2, at, INK, false); at += 10; }
        at += 4;
        if (!data.gives().isEmpty()) { g.text(font, "Every citizen gets", x + 5, at, FADED, false); at += 11; for (String s : data.gives()) at = wrap(g, s, x + 5, at, w - 10) + 3; }
        g.disableScissor();
        int sx = sheetX(), sw = sheetW();
        g.fill(sx, y, sx + sw, bottom, SHEET);
        g.enableScissor(sx, y, sx + sw, bottom);
        int end = body(g, sx + 8, y + 7 - scroll, sw - 20, mx, my, y, bottom);
        g.disableScissor();
        max = Math.max(0, end + scroll - bottom + 4); scroll = Math.min(scroll, max);
        if (max > 0) { int room = bottom - y, bar = Math.max(12, room * room / (room + max)), by = y + (room - bar) * scroll / max; g.fill(sx + sw - 4, by, sx + sw - 1, by + bar, 0xffb08a52); }
    }
    private int wrap(GuiGraphicsExtractor g, String s, int x, int y, int w) { for (var line : font.split(Emphasis.PAPER.of(s), w)) { g.text(font, line, x, y, INK, false); y += 10; } return y; }
    private int head(GuiGraphicsExtractor g, String s, int x, int y) { g.text(font, Component.literal(s).withStyle(t -> t.withBold(true)), x, y, 0xff8a4b00, false); return y + 12; }

    private int body(GuiGraphicsExtractor g, int x, int y, int w, int mx, int my, int top, int bottom) {
        y = head(g, data.stage().isEmpty() ? "The Crown of Veyr" : data.stage(), x, y);
        y = wrap(g, data.next(), x, y, w) + 6;
        firstRow = y;
        for (int i = 0; i < data.who().size(); i++) {
            var r = data.who().get(i); boolean mine = r.id().equals(data.voted()), over = data.canVote() && over(i, mx, my) && my >= top && my < bottom;
            g.fill(x - 4, y, x + w + 4, y + ROW - 3, mine ? 0xffcfe0a0 : over ? 0xffe8c98a : PAPER);
            g.text(font, Component.literal((mine ? "✔ " : "") + r.name()).withStyle(s -> s.withBold(true)), x, y + 3, mine ? GREEN : INK, false);
            String share = r.share() + "%"; g.text(font, share, x + w - font.width(share), y + 3, INK, false);
            g.text(font, font.plainSubstrByWidth(r.promises(), w), x, y + 13, FADED, false);
            g.fill(x, y + 23, x + w, y + 26, EDGE); g.fill(x, y + 23, x + w * Math.clamp(r.share(), 0, 100) / 100, y + 26, 0xff4f8a3f);
            y += ROW;
        }
        if (!data.who().isEmpty()) y = wrap(g, "This is what the city thinks **today**. About **" + data.undecided() + "%** can still change their mind. Players' votes stay secret until the end.", x, y + 2, w) + 6;
        else {
            y = head(g, "How it works", x, y);
            y = wrap(g, "**Everyone in the city has one vote**, and so has every citizen. Nobody is born to the throne, and {-being strong doesn't help}.", x, y, w) + 4;
            y = wrap(g, "Stand with **Vera Fairweather**, promise **two things**, talk to people, and win **more than half**.", x, y, w) + 6;
        }
        if (!data.past().isEmpty()) { y = head(g, "Past votes", x, y); for (String s : data.past()) { g.text(font, s, x, y, INK, false); y += 10; } }
        return y;
    }
    private boolean over(int i, double mx, double my) { return mx >= sheetX() + 4 && mx < sheetX() + sheetW() - 8 && my >= firstRow + i * ROW && my < firstRow + i * ROW + ROW - 3; }

    @Override public boolean mouseClicked(MouseButtonEvent e, boolean twice) {
        if (e.button() != InputConstants.MOUSE_BUTTON_LEFT) return super.mouseClicked(e, twice);
        if (frame().click(e.x(), e.y())) return true;
        if (data.canVote() && e.y() >= frame().top() + HouseScreen.TABS && e.y() < frame().top() + frame().h() - 4) for (int i = 0; i < data.who().size(); i++) if (over(i, e.x(), e.y())) {
            minecraft.getSoundManager().play(net.minecraft.client.resources.sounds.SimpleSoundInstance.forUI(net.minecraft.sounds.SoundEvents.VILLAGER_WORK_CARTOGRAPHER, 1));
            ClientPacketDistributor.sendToServer(new CrownSync.Vote(data.who().get(i).id())); return true;
        }
        return super.mouseClicked(e, twice);
    }
    @Override public boolean mouseScrolled(double x, double y, double sx, double sy) { scroll = Math.clamp(scroll - (int) Math.signum(sy) * 20, 0, max); return true; }
    @Override public boolean keyPressed(KeyEvent e) { if (minecraft.options.keyInventory.matches(e)) { onClose(); return true; } return super.keyPressed(e); }
}
