package eternia.land.client;

import eternia.land.LandSync;
import eternia.settle.Shown;
import eternia.text.Emphasis;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.neoforged.neoforge.client.network.ClientPacketDistributor;

/** The page of a machine or a rite stone that changes the land, and the Chronicle of what players did. */
public final class LandScreen extends Screen {
    private static final int INK = 0xff24303a, FADED = 0xff5f7280, SHEET = 0xffe4e8e2, PAPER = 0xffd2dad4, FRAME = 0xff2c3f47, EDGE = 0xff131d22, GOLD = 0xffeaca82, HEAD = 0xff1f5a5e, LINE = 0xff8fa5a4;
    private static final int TOP = 24;
    private CompoundTag data; private String tab, said = ""; private long saidAt; private int scroll, max, age, mx, my, clipTop, clipBottom;
    private record Spot(int x, int y, int w, int h, String what, String with, String tip) { boolean over(double mx, double my) { return mx >= x && mx < x + w && my >= y && my < y + h; } }
    private final List<Spot> spots = new ArrayList<>();

    private LandScreen(CompoundTag t) { super(Component.literal(t.getStringOr("title", "Chronicle"))); tab = t.getStringOr("tab", "work"); take(t); }
    /** An answer that arrives after the page was closed must not open it again. */
    public static void receive(LandSync s) {
        var mc = Minecraft.getInstance(); var t = s.page();
        if (mc.gui.screen() instanceof LandScreen open && open.data.getLongOr("at", 0) == t.getLongOr("at", 0)) open.take(t); else if (!t.getBooleanOr("reply", false)) mc.gui.setScreen(new LandScreen(t));
    }
    private void take(CompoundTag t) { data = t; String x = t.getStringOr("said", ""); if (!x.isEmpty()) { said = x; saidAt = System.currentTimeMillis(); } }
    private int num(String k) { return data.getIntOr(k, 0); }
    private String str(String k) { return data.getStringOr(k, ""); }
    private boolean is(String k) { return data.getBooleanOr(k, false); }
    private List<CompoundTag> list(String k) { return data.getListOrEmpty(k).stream().map(x -> (CompoundTag) x).toList(); }
    private void send(String what, String with) { ClientPacketDistributor.sendToServer(new LandSync.Act(BlockPos.of(data.getLongOr("at", 0)), what, with)); }
    /** For the launch test and pictures. */
    public void turn(String to) { tab = to; scroll = 0; }

    @Override public boolean isPauseScreen() { return false; }
    @Override public void tick() { if (++age % 20 == 0) send("", ""); }
    private int w() { return Math.min(360, width - 12); }
    private int h() { return Math.min(232, height - 8); }

    @Override public void extractBackground(GuiGraphicsExtractor g, int mx, int my, float dt) { g.fill(0, 0, width, height, 0x90030609); }
    @Override public void extractRenderState(GuiGraphicsExtractor g, int mx, int my, float dt) {
        spots.clear(); this.mx = mx; this.my = my; clipTop = 0; clipBottom = height;
        int w = w(), h = h(), x = (width - w) / 2, y = (height - h) / 2, tx = x + 4;
        g.fill(x - 2, y - 2, x + w + 2, y + h + 2, EDGE); g.fill(x, y, x + w, y + h, FRAME);
        String[][] tabs = is("book") ? new String[][] {{"chronicle", "Deeds"}, {"lands", "Lands"}} : new String[][] {{"work", is("rite") ? "Rites" : "Work"}, {"chronicle", "Deeds"}, {"lands", "Lands"}};
        for (var t : tabs) {
            boolean on = t[0].equals(tab), over = mx >= tx && mx < tx + 50 && my >= y + 3 && my < y + TOP;
            g.fill(tx, y + 3, tx + 50, y + TOP, on ? SHEET : over ? 0xff56737c : 0xff3f5660); middle(g, bold(t[1]), tx, y + 9, 50, on ? INK : 0xffe8efe8);
            spots.add(new Spot(tx, y + 3, 50, TOP - 3, "tab", t[0], "")); tx += 52;
        }
        var title = bold(is("book") ? "The Chronicle" : str("title")); g.text(font, title, x + w - 8 - font.width(title), y + 9, GOLD, true);
        int sx = x + 4, sw = w - 8, sy = y + TOP, foot = y + h - 4, bottom = said.isEmpty() || System.currentTimeMillis() - saidAt > 6000 ? foot : foot - 14;
        g.fill(sx, sy, sx + sw, foot, SHEET); clipTop = sy; clipBottom = bottom; g.enableScissor(sx, sy, sx + sw, bottom);
        int at = switch (tab) { case "chronicle" -> deeds(g, sx + 8, sy + 7 - scroll, sw - 20); case "lands" -> lands(g, sx + 8, sy + 7 - scroll, sw - 20); default -> work(g, sx + 8, sy + 7 - scroll, sw - 20); };
        g.disableScissor();
        max = Math.max(0, at + scroll - bottom + 4); scroll = Math.min(scroll, max);
        if (max > 0) { int room = bottom - sy, bar = Math.max(12, room * room / (room + max)), by = sy + (room - bar) * scroll / max; g.fill(sx + sw - 4, by, sx + sw - 1, by + bar, LINE); }
        if (bottom < foot) { g.fill(sx, bottom, sx + sw, foot, FRAME); g.text(font, font.split(Emphasis.CHAT.of(said), sw - 8).getFirst(), sx + 5, bottom + 3, 0xfff4f8f0, false); }
        for (var s : spots) if (!s.tip.isEmpty() && s.over(mx, my)) { g.setTooltipForNextFrame(font, font.split(Emphasis.CHAT.of(s.tip), 200), mx, my); break; }
    }

    private static Component bold(String s) { return Component.literal(s).withStyle(t -> t.withBold(true)); }
    private void middle(GuiGraphicsExtractor g, Component t, int x, int y, int w, int ink) { g.text(font, t, x + (w - font.width(t)) / 2, y, ink, false); }
    private int wrap(GuiGraphicsExtractor g, String s, int x, int y, int w, int ink) { for (var line : font.split(Emphasis.PAPER.of(s), w)) { g.text(font, line, x, y, ink, false); y += 10; } return y; }
    private void bar(GuiGraphicsExtractor g, int x, int y, int w, float full, int colour, String text) {
        g.fill(x, y, x + w, y + 12, EDGE); g.fill(x + 1, y + 1, x + 1 + Math.round((w - 2) * Math.clamp(full, 0, 1)), y + 11, colour); g.text(font, text, x + (w - font.width(text)) / 2, y + 2, 0xfff4f8f0, true);
    }
    /** A button. It only listens where it can be seen. */
    private void button(GuiGraphicsExtractor g, int x, int y, int w, String text, boolean on, String what, String with, String tip) {
        boolean seen = y + 13 > clipTop && y < clipBottom, over = seen && mx >= x && mx < x + w && my >= Math.max(y, clipTop) && my < Math.min(y + 13, clipBottom);
        g.fill(x, y, x + w, y + 13, EDGE); g.fill(x + 1, y + 1, x + w - 1, y + 12, !on ? 0xff8b9995 : over ? 0xff3f8f8a : 0xff2f706d); middle(g, Component.literal(text), x, y + 3, w, on ? 0xfff4f8f0 : 0xffccd4d0);
        if (seen) spots.add(new Spot(x, Math.max(y, clipTop), w, Math.min(y + 13, clipBottom) - Math.max(y, clipTop), on ? what : "", with, tip));
    }

    private int work(GuiGraphicsExtractor g, int x, int y, int w) {
        boolean on = is("on"), rite = is("rite"), shapes = is("shapes");
        if (on) {
            g.text(font, bold(str("doing")), x, y, HEAD, false); y += 12; y = wrap(g, str("state"), x, y, w, INK) + 3;
            if (!rite) { bar(g, x, y, w, num("kw") / (float) Math.max(1, num("most")), 0xff3f7fb0, "Power " + num("kw") + " of " + num("most") + " kW"); y += 15; }
            else { bar(g, x, y, w, num("mana") / (float) Math.max(1, num("cost")), 0xff6a4fb0, "Mana " + num("mana") + " of " + num("cost")); y += 15; }
            if (num("done") > 0 || shapes && !rite) { bar(g, x, y, w, num("done") / 100f, 0xff4f8a3f, num("done") + "% done"); y += 15; }
            y += 2; if (rite) button(g, x, y, 100, "Give my Mana", num("mana") < num("cost"), "give", "", "As much as it needs and you have. Friends can help."); button(g, x + (rite ? 104 : 0), y, 60, "Stop", true, "stop", "", "What is done stays."); y += 20;
        } else {
            if (!str("last").isEmpty()) y = wrap(g, "Last: **" + str("last") + "**", x, y, w, FADED) + 4;
            if (shapes) {
                g.text(font, "Where", x, y + 3, FADED, false); button(g, x + 36, y, 78, str("side"), true, "side", "", "Around this block, or beside it. A **hill** or **lake** always goes beside it.");
                button(g, x + 118, y, 86, num("size") + " blocks wide", !rite, "size", "", rite ? "Only a **Land Shaper** reaches farther." : "Click for the other size."); button(g, x + 208, y, 74, "Show me", true, "show", "", "Lights mark the edge for a moment."); y += 20;
            }
        }
        for (var j : list("jobs")) {
            boolean now = on && j.getStringOr("id", "").equals(str("job")); String no = j.getStringOr("no", ""), cost = j.getStringOr("cost", "");
            int from = y; g.item(Shown.icon(j.getStringOr("icon", "")), x, y); g.text(font, bold(j.getStringOr("title", "")), x + 21, y, now ? HEAD : INK, false);
            y = wrap(g, j.getStringOr("text", ""), x + 21, y + 11, w - 85, FADED); if (!cost.isEmpty()) y = wrap(g, cost, x + 21, y, w - 85, INK);
            boolean busy = on && (shapes || now); button(g, x + w - 56, from + 2, 56, now ? "Going on" : "Start", !busy && no.isEmpty(), "begin", j.getStringOr("id", ""), busy ? "" : no); y = Math.max(y, from + 18) + 4; g.fill(x, y - 3, x + w, y - 2, PAPER);
        }
        return y;
    }
    private int deeds(GuiGraphicsExtractor g, int x, int y, int w) {
        var all = list("deeds"); if (all.isEmpty()) return wrap(g, "**Nothing yet.** Found a city, change the land, calm a volcano, defeat a dragon or a mythical beast. {+The world will remember you}, and people will talk about it.", x, y, w, INK);
        long day = -1;
        for (var d : all) { long n = d.getLongOr("day", 0); if (n != day) { day = n; g.text(font, bold("Day " + n), x, y, HEAD, false); y += 12; } y = wrap(g, d.getStringOr("text", ""), x + 8, y, w - 8, INK) + 4; }
        return y;
    }
    private int lands(GuiGraphicsExtractor g, int x, int y, int w) {
        var all = list("lands"); if (all.isEmpty()) return wrap(g, "**No land has been made yet.** Use a **Land Shaper** or a **Rite Stone**. Every land you make gets a name.", x, y, w, INK);
        for (var d : all) {
            g.text(font, bold(d.getStringOr("name", "")), x, y, HEAD, false); if (d.getBooleanOr("mine", false)) button(g, x + w - 66, y + 1, 66, "New name", true, "rename", d.getStringOr("id", ""), "Another name, by chance.");
            g.text(font, "by " + d.getStringOr("maker", "") + "  •  " + d.getStringOr("where", ""), x, y + 11, FADED, false); y += 25; g.fill(x, y - 3, x + w, y - 2, PAPER);
        }
        return y;
    }

    @Override public boolean mouseClicked(MouseButtonEvent e, boolean twice) {
        for (var s : List.copyOf(spots)) if (!s.what.isEmpty() && s.over(e.x(), e.y())) {
            minecraft.getSoundManager().play(net.minecraft.client.resources.sounds.SimpleSoundInstance.forUI(net.minecraft.sounds.SoundEvents.UI_BUTTON_CLICK.value(), 1));
            if (s.what.equals("tab")) turn(s.with); else { send(s.what, s.with); if (s.what.equals("show")) onClose(); }
            return true;
        }
        return super.mouseClicked(e, twice);
    }
    @Override public boolean mouseScrolled(double x, double y, double dx, double dy) { scroll = Math.clamp(scroll - (int) (dy * 18), 0, max); return true; }
    @Override public boolean keyPressed(KeyEvent e) { if (minecraft.options.keyInventory.matches(e)) { onClose(); return true; } return super.keyPressed(e); }
}
