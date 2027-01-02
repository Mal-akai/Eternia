package eternia.text;

import com.mojang.blaze3d.platform.InputConstants;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;

/** Every message that came, newest first, and on the left who it came from. Drawn in the same size as the messages themselves. */
public final class MessageScreen extends Screen {
    private static final int SIDE = 104, ROW = 19, GAP = 3, HEAD = 30;
    /** The sender picked on the left, or null for all. Stays picked until the game closes. */
    private static Voice only;
    private final List<MessageLog.Entry> list = new ArrayList<>();
    private float top; private int all; private int known = -1; private boolean dragging;
    private float small = 1; private int x, y, w, h;

    public MessageScreen() { super(Component.literal("Messages")); }

    private static final class Row { final Voice voice; final String name; int count; Row(Voice voice, String name) { this.voice = voice; this.name = name; } }
    private List<Row> rows() {
        var out = new ArrayList<Row>(); var every = new Row(null, "All"); out.add(every);
        for (var v : Voice.values()) {
            var r = new Row(v, switch (v) { case SYSTEMUS -> "Systemus"; case GUILD -> "Guild"; case STORY -> "Story"; case FOLK -> "People"; case CITY -> "Cities"; case SOUL -> "Within you"; case DANGER -> "Danger"; case COIN -> "Treasury"; case SCIENCE -> "Science"; case STAFF -> "Staff"; case WORLD -> "The world"; });
            for (var e : MessageLog.ALL) if (e.message.voice() == v.ordinal()) r.count++;
            every.count += r.count;
            if (r.count > 0 || v == only) out.add(r);
        }
        return out;
    }

    private void measure() {
        small = Messages.measure(minecraft);
        int across = (int) (width / small), down = (int) (height / small);
        w = Math.min(430, across - 12); h = Math.min(460, down - 12); x = (across - w) / 2; y = (down - h) / 2;
    }
    private int listX() { return x + SIDE + 8; }
    private int listW() { return w - SIDE - 24; }
    private int listY() { return y + HEAD; }
    private int listH() { return h - HEAD - 13; }

    private static String ago(long time) {
        long m = Math.max(0, System.currentTimeMillis() - time) / 60000;
        return m < 1 ? "just now" : m < 60 ? m + " min ago" : m < 1440 ? m / 60 + " h ago" : m / 1440 + (m < 2880 ? " day ago" : " days ago");
    }

    /** Lays out what is listed. Their heights only change with the width and with what comes in. */
    private void fill() {
        list.clear(); all = 0;
        for (int i = MessageLog.ALL.size() - 1; i >= 0; i--) {
            var e = MessageLog.ALL.get(i);
            if (only != null && e.message.voice() != only.ordinal()) continue;
            if (e.card == null) { e.card = new Messages.Card(Voice.values()[e.message.voice()], e.message); e.card.times = e.times; e.card.when = ""; }
            e.card.lay(font, listW()); e.card.width = listW();
            list.add(e); all += e.card.height + GAP;
        }
        top = Mth.clamp(top, 0, Math.max(0, all - listH()));
    }

    @Override public void extractRenderState(GuiGraphicsExtractor g, int mx, int my, float dt) {
        measure();
        if (known >= 0 && known < MessageLog.ALL.size() && top > 0) top += MessageLog.ALL.getLast().card == null ? 40 : 0;   // what is being read stays about where it is
        known = MessageLog.ALL.size();
        fill();
        double px = mx / small, py = my / small;
        g.pose().pushMatrix(); g.pose().scale(small, small);
        Messages.frame(g, Messages.art("coin"), x, y, w, h);
        g.text(font, Messages.bold("Messages"), x + 15, y + 14, 0xfffff2c8, true);
        String close = Messages.readKey() + " closes this";
        g.text(font, close, x + w - 15 - font.width(close), y + 14, 0xffa98a5c, true);
        int ry = listY();
        for (var r : rows()) {
            boolean on = r.voice == only, over = px >= x + 12 && px < x + 12 + SIDE - 8 && py >= ry && py < ry + ROW - 1;
            g.fill(x + 12, ry, x + 4 + SIDE, ry + ROW - 1, on ? 0xff7c5228 : over ? 0xff533024 : 0x70180c0c);
            if (on) g.fill(x + 12, ry, x + 14, ry + ROW - 1, 0xfff0d08a);
            if (r.voice != null) {
                g.pose().pushMatrix(); g.pose().translate(x + 16, ry + 1); g.pose().scale(.5f, .5f);
                Messages.crest(g, r.voice == Voice.FOLK ? "voice" : r.voice.art, 0, 0); g.pose().popMatrix();
            }
            g.text(font, r.name, x + 35, ry + 5, on ? 0xfffff2c8 : 0xffe9d3a0, true);
            ry += ROW;
        }
        g.enableScissor(listX(), listY(), listX() + listW(), listY() + listH());
        int cy = listY() - Math.round(top);
        for (var e : list) {
            var c = e.card;
            if (cy + c.height > listY() && cy < listY() + listH()) { c.when = (e.time > MessageLog.seen ? "NEW  " : "") + ago(e.time); Messages.card(g, minecraft, c, listX(), cy); }
            else c.spots.clear();
            cy += c.height + GAP;
        }
        if (list.isEmpty()) g.text(font, "No messages yet.", listX() + 8, listY() + 8, 0xffe9d3a0, true);
        g.disableScissor();
        if (all > listH()) {
            g.nextStratum();
            int bx = listX() + listW() + 3, bh = Math.max(16, listH() * listH() / all), by = listY() + Math.round((listH() - bh) * top / (all - listH()));
            g.fill(bx, listY(), bx + 4, listY() + listH(), 0x80180c0c); g.fill(bx, by, bx + 4, by + bh, 0xffd3a654); g.fill(bx, by, bx + 3, by + 1, 0xfffff2c8);
        }
        g.pose().popMatrix();
    }

    @Override public boolean mouseClicked(MouseButtonEvent e, boolean doubleClick) {
        if (e.button() != InputConstants.MOUSE_BUTTON_LEFT) return super.mouseClicked(e, doubleClick);
        double px = e.x() / small, py = e.y() / small;
        int ry = listY();
        for (var r : rows()) {
            if (px >= x + 12 && px < x + 4 + SIDE && py >= ry && py < ry + ROW - 1) { only = r.voice; top = 0; minecraft.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK, 1)); return true; }
            ry += ROW;
        }
        if (px >= listX() + listW() && px < listX() + listW() + 10 && py >= listY() && py < listY() + listH()) { dragging = true; drag(py); return true; }
        if (py >= listY() && py < listY() + listH()) for (var m : list) if (Messages.click(m.card, e.x(), e.y())) { onClose(); return true; }
        return super.mouseClicked(e, doubleClick);
    }
    @Override public boolean mouseDragged(MouseButtonEvent e, double dx, double dy) { if (dragging) { drag(e.y() / small); return true; } return super.mouseDragged(e, dx, dy); }
    @Override public boolean mouseReleased(MouseButtonEvent e) { dragging = false; return super.mouseReleased(e); }
    private void drag(double py) { top = Mth.clamp((float) ((py - listY()) / listH() * all - listH() / 2f), 0, Math.max(0, all - listH())); }
    @Override public boolean mouseScrolled(double mx, double my, double dx, double dy) { top = Mth.clamp(top - (float) dy * 30, 0, Math.max(0, all - listH())); return true; }
    @Override public boolean keyPressed(KeyEvent e) {
        if (Messages.reads(e)) { onClose(); return true; }
        return super.keyPressed(e);
    }
    @Override public void removed() { MessageLog.seen = System.currentTimeMillis(); }
    @Override public boolean isPauseScreen() { return false; }
}
