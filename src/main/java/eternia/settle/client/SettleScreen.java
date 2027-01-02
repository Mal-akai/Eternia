package eternia.settle.client;

import com.mojang.blaze3d.platform.InputConstants;
import eternia.settle.SettleSync;
import eternia.settle.Shown;
import eternia.text.Emphasis;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.client.network.ClientPacketDistributor;

/** The city page: how the settlement is doing, what to build, what lies in the store and what to order from Veyr. */
public final class SettleScreen extends Screen {
    private static final int INK = 0xff3a2a1c, FADED = 0xff7a6448, SHEET = 0xfff0e4c0, PAPER = 0xffe6d6ac, WOOD = 0xff4e3420, EDGE = 0xff2a1a0e, GOLD = 0xffeac27c, PALE = 0xffc8b48c, GREEN = 0xff3f7a34, RED = 0xffa8362a, LINE = 0xffb08a52, HEAD = 0xff8a4b00;
    private static final String[][] TABS = {{"home", "City"}, {"build", "Build"}, {"store", "Store"}, {"trade", "Trade"}, {"safety", "Safety"}};
    private static final int TOP = 24, SIDE = 118;
    private CompoundTag data; private String tab, said = "";
    private int scroll, max, age; private long saidAt; private boolean sure;
    /** Everything that can be clicked, as it was last drawn. */
    private record Spot(int x, int y, int w, int h, String what, String with, int n, String tip) { boolean over(double mx, double my) { return mx >= x && mx < x + w && my >= y && my < y + h; } }
    private final List<Spot> spots = new ArrayList<>();
    private int mx, my, clipTop, clipBottom;

    private SettleScreen(CompoundTag t) { super(Component.literal(t.getStringOr("name", ""))); take(t); tab = t.getStringOr("tab", "home"); }
    /** An answer that arrives after the page was closed must not open it again. */
    public static void receive(SettleSync s) {
        var mc = Minecraft.getInstance(); var t = s.page();
        if (mc.gui.screen() instanceof SettleScreen open && open.data.getIntOr("id", 0) == t.getIntOr("id", 0)) open.take(t); else if (!t.getBooleanOr("reply", false)) mc.gui.setScreen(new SettleScreen(t));
    }
    private void take(CompoundTag t) { data = t; String x = t.getStringOr("said", ""); if (!x.isEmpty()) { said = x; saidAt = System.currentTimeMillis(); } }
    private int num(String k) { return data.getIntOr(k, 0); }
    private String str(String k) { return data.getStringOr(k, ""); }
    private List<CompoundTag> list(String k) { return data.getListOrEmpty(k).stream().map(x -> (CompoundTag) x).toList(); }
    private void send(String what, String with, int n) { ClientPacketDistributor.sendToServer(new SettleSync.Act(num("id"), tab, what, with, n)); }
    public String shown() { return tab; }
    /** For the launch test and pictures. */
    public void turn(String to) { tab = to; scroll = 0; }

    @Override public boolean isPauseScreen() { return false; }
    @Override public void tick() { if (++age % 30 == 0) send("", "", 0); }

    private int w() { return Math.min(400, width - 12); }
    private int h() { return Math.min(236, height - 8); }
    private int left() { return (width - w()) / 2; }
    private int top() { return (height - h()) / 2; }

    @Override public void extractBackground(GuiGraphicsExtractor g, int mx, int my, float dt) { g.fill(0, 0, width, height, 0x90030609); }
    @Override public void extractRenderState(GuiGraphicsExtractor g, int mx, int my, float dt) {
        spots.clear(); this.mx = mx; this.my = my; clipTop = 0; clipBottom = height;
        int x = left(), y = top(), w = w(), h = h();
        g.fill(x - 2, y - 2, x + w + 2, y + h + 2, EDGE); g.fill(x, y, x + w, y + h, WOOD);
        boolean ruin = data.getBooleanOr("ruined", false);
        int tx = x + 4;
        for (var t : TABS) {
            if (ruin && !t[0].equals("home")) continue;
            boolean on = t[0].equals(tab), over = mx >= tx && mx < tx + 50 && my >= y + 3 && my < y + TOP;
            g.fill(tx, y + 3, tx + 50, y + TOP, on ? SHEET : over ? 0xff8a6540 : 0xff6a4a2e);
            middle(g, bold(t[1]), tx, y + 9, 50, on ? INK : 0xfff4e6c2);
            spots.add(new Spot(tx, y + 3, 50, TOP - 3, "tab", t[0], 0, "")); tx += 52;
        }
        String title = str("name"); int room_ = x + w - 8 - tx - 4; while (title.length() > 3 && font.width(bold(title)) > room_) title = title.substring(0, title.length() - 1); g.text(font, bold(title), x + w - 8 - font.width(bold(title)), y + 9, GOLD, true);
        side(g, x + 4, y + TOP, SIDE, h - TOP - 4, ruin);
        int sx = x + 4 + SIDE, sw = w - SIDE - 8, sy = y + TOP, foot = y + h - 4, bottom = said.isEmpty() || System.currentTimeMillis() - saidAt > 6000 ? foot : foot - 14;
        g.fill(sx, sy, sx + sw, foot, SHEET);
        clipTop = sy; clipBottom = bottom;
        g.enableScissor(sx, sy, sx + sw, bottom);
        int at = ruin ? ruin(g, sx + 8, sy + 7, sw - 20) : switch (tab) { case "build" -> build(g, sx + 8, sy + 7 - scroll, sw - 20); case "store" -> store(g, sx + 8, sy + 7 - scroll, sw - 20); case "trade" -> trade(g, sx + 8, sy + 7 - scroll, sw - 20); case "safety" -> safety(g, sx + 8, sy + 7 - scroll, sw - 20); default -> home(g, sx + 8, sy + 7 - scroll, sw - 20); };
        g.disableScissor();
        max = Math.max(0, at + scroll - bottom + 4); scroll = Math.min(scroll, max);
        if (max > 0) { int room = bottom - sy, bar = Math.max(12, room * room / (room + max)), by = sy + (room - bar) * scroll / max; g.fill(sx + sw - 4, by, sx + sw - 1, by + bar, LINE); }
        if (bottom < foot) { g.fill(sx, bottom, sx + sw, foot, WOOD); g.text(font, font.split(Emphasis.CHAT.of(said), sw - 8).getFirst(), sx + 5, bottom + 3, 0xfffff4dc, false); }
        for (var s : spots) if (!s.tip.isEmpty() && s.over(mx, my)) { g.setTooltipForNextFrame(font, font.split(Emphasis.CHAT.of(s.tip), 190), mx, my); break; }
    }

    // ---- drawing ----

    private static Component bold(String s) { return Component.literal(s).withStyle(t -> t.withBold(true)); }
    private void middle(GuiGraphicsExtractor g, Component t, int x, int y, int w, int ink) { g.text(font, t, x + (w - font.width(t)) / 2, y, ink, false); }
    private int wrap(GuiGraphicsExtractor g, String s, int x, int y, int w, int ink) { for (var line : font.split(Emphasis.PAPER.of(s), w)) { g.text(font, line, x, y, ink, false); y += 10; } return y; }
    private int head(GuiGraphicsExtractor g, String s, int x, int y) { g.text(font, bold(s), x, y, HEAD, false); return y + 12; }
    private void right(GuiGraphicsExtractor g, String s, int x, int y, int ink) { g.text(font, s, x - font.width(s), y, ink, false); }
    private void bar(GuiGraphicsExtractor g, int x, int y, int w, float full, int colour, String text) {
        g.fill(x, y, x + w, y + 12, EDGE); g.fill(x + 1, y + 1, x + 1 + Math.round((w - 2) * Math.clamp(full, 0, 1)), y + 11, colour);
        g.text(font, text, x + (w - font.width(text)) / 2, y + 2, 0xfffff4dc, true);
    }
    /** A button. It only listens where it can be seen. */
    private void button(GuiGraphicsExtractor g, int x, int y, int w, String text, boolean on, String what, String with, int n, String tip) {
        boolean seen = y + 13 > clipTop && y < clipBottom, over = seen && mx >= x && mx < x + w && my >= Math.max(y, clipTop) && my < Math.min(y + 13, clipBottom);
        g.fill(x, y, x + w, y + 13, EDGE); g.fill(x + 1, y + 1, x + w - 1, y + 12, !on ? 0xff9a8a6a : over ? 0xff6f9a4f : 0xff557a3c);
        middle(g, Component.literal(text), x, y + 3, w, on ? 0xfffff4dc : 0xffd8ccaa);
        if (seen) spots.add(new Spot(x, Math.max(y, clipTop), w, Math.min(y + 13, clipBottom) - Math.max(y, clipTop), on ? what : "", with, n, tip));
    }
    private static int tone(int mood) { return mood >= 60 ? 0xff4f8a3f : mood >= 40 ? 0xffb98a2c : 0xffa8442f; }

    private void side(GuiGraphicsExtractor g, int x, int y, int w, int h, boolean ruin) {
        g.fill(x, y, x + w, y + h, PAPER);
        g.pose().pushMatrix(); g.pose().translate(x + (w - 48) / 2f, y + 4); g.pose().scale(3, 3); g.item(Shown.icon("eternia:city_banner"), 0, 0); g.pose().popMatrix();
        int at = y + 55;
        middle(g, bold(ruin ? "Ruin" : str("title")), x, at, w, INK); at += 13;
        if (ruin) return;
        g.text(font, "People", x + 6, at, FADED, false); right(g, num("people") + " / " + num("most"), x + w - 6, at, INK); at += 11;
        boolean short_ = num("beds") <= num("people") && num("people") < num("most");
        g.text(font, "Beds", x + 6, at, FADED, false); right(g, "" + num("beds"), x + w - 6, at, short_ ? RED : INK); at += 13;
        bar(g, x + 6, at, w - 12, num("mood") / 100f, tone(num("mood")), "Mood " + num("mood"));
        var why = new StringBuilder(); for (var r : list("why")) { int m = r.getIntOr("mood", 0); why.append(why.isEmpty() ? "" : "\n").append(m >= 0 ? "{++" + m + "} " : "{-" + m + "} ").append(r.getStringOr("text", "")); }
        spots.add(new Spot(x + 6, at, w - 12, 12, "", "", 0, "**Heading for " + num("wants") + "**\n" + why)); at += 17;
        for (var k : Shown.STUFF) {
            g.item(Shown.icon(Shown.icon(k, str("land"))), x + 5, at - 3); int has = num("has_" + k), rate = num("rate_" + k);
            g.text(font, "" + has, x + 25, at + 1, has < 10 ? RED : INK, false); right(g, (rate >= 0 ? "+" : "") + (rate / 10f) + "/min", x + w - 5, at + 1, rate < 0 ? RED : FADED); at += 16;
        }
        g.fill(x + 6, at, x + w - 6, at + 1, LINE);
    }

    private int home(GuiGraphicsExtractor g, int x, int y, int w) {
        // What is wrong comes first, then what to do next.
        String lacks = str("lacks"); int trouble = num("trouble");
        if (!lacks.isEmpty()) y = wrap(g, "{-Your builders ran out of " + lacks.toLowerCase(java.util.Locale.ROOT) + ".} " + (num("rate_" + lacks.toLowerCase(java.util.Locale.ROOT)) > 0 ? "Wait, or" : "Nobody here can find any, so") + " put **" + switch (lacks) { case "Wood" -> "logs"; case "Stone" -> "cobblestone"; case "Metal" -> "iron or copper"; default -> "food"; } + "** in the **City Store**. A **Trade Post** orders it for coins.", x, y, w, INK) + 5;
        if (trouble > 0) y = wrap(g, trouble == 1 ? "{-Something is broken} (" + num("damage") + "%). Your builders mend it." : trouble == 2 ? "{-People are unhappy.} Hold the mouse over **Mood** to see why." : "{-People are about to leave!} When the last one goes, it falls to **ruin**.", x, y, w, INK) + 5;
        if (num("beds") <= num("people") && num("people") < num("most")) y = wrap(g, "**No free beds.** Build a **Tent** or **Cottage** and more people come.", x, y, w, INK) + 5;
        if (!str("next").isEmpty()) {
            y = head(g, "To become a " + str("next"), x, y); boolean all = true;
            for (var n : list("needs")) { boolean met = n.getBooleanOr("met", false); all &= met; g.text(font, met ? "✔" : "•", x, y, met ? GREEN : FADED, false); wrap(g, n.getStringOr("text", ""), x + 10, y, w - 40, met ? FADED : INK); right(g, n.getStringOr("have", ""), x + w, y, met ? GREEN : FADED); y += 11; }
            y += 2; button(g, x, y, 130, "Become a " + str("next"), all, "grow", "", 0, all ? "" : "Everything on the list has to be there."); y += 19;
        }
        y = head(g, "What matters most?", x, y); int bx = x;
        for (var k : Shown.STUFF) { boolean on = str("focus").equals(k); button(g, bx, y, 54, (on ? "✔ " : "") + Shown.title(k), true, "focus", k, 0, on ? "Click again to go back to normal." : "{+60% more " + k + "}, a little less of the rest."); bx += 57; }
        y += 20; y = head(g, "What happened", x, y);
        for (var n : data.getListOrEmpty("news")) y = wrap(g, n.asString().orElse(""), x, y, w, INK) + 3;
        if (data.getBooleanOr("mine", false)) { y += 6; button(g, x, y, 150, sure ? "Really? Click again" : "Give up this settlement", true, sure ? "leave" : "sure", "", 0, "{-Everyone leaves and it falls to ruin.} Then you can found another one."); y += 16; }
        return y;
    }
    private int ruin(GuiGraphicsExtractor g, int x, int y, int w) {
        y = head(g, str("name") + " has fallen", x, y);
        y = wrap(g, "The people are gone, the roofs leak, and {-something moved in}.", x, y, w, INK) + 6;
        y = wrap(g, "**Claim it** and four people come back with you. The buildings stay, and {+your builders mend them}.", x, y, w, INK) + 8;
        button(g, x, y, 150, "Claim it for " + Shown.coins(Shown.CLAIM), true, "claim", "", 0, "");
        return y + 20;
    }

    private int build(GuiGraphicsExtractor g, int x, int y, int w) {
        var sites = list("sites"); boolean any = false;
        for (var s : sites) if (!s.getBooleanOr("done", false)) {
            if (!any) { y = head(g, "Being built", x, y); any = true; }
            int part = s.getIntOr("part", 0); bar(g, x, y, w - 52, part / 100f, 0xff4f8a3f, s.getStringOr("title", "") + " " + part + "%"); button(g, x + w - 48, y, 48, "Stop", true, "drop", "", s.getIntOr("id", 0), part == 0 ? "Takes it off the list." : "{-What stands stays standing.}"); y += 16;
        }
        if (any) y += 5;
        y = head(g, "Pick a building", x, y); int stage = num("stage");
        var locked = data.getCompoundOrEmpty("locked");
        for (var k : Shown.kinds(str("land"))) {
            String no = k.stage() > stage ? "Needs a {-" + Shown.stage(k.stage()) + "}." : locked.getStringOr(k.id(), ""); boolean on = no.isEmpty(); int from = y;
            if (k.id().equals("store") && sites.stream().anyMatch(s -> s.getStringOr("plan", "").equals("store"))) continue;
            g.item(Shown.icon(k.icon()), x, y);
            int have = (int) sites.stream().filter(s -> s.getStringOr("plan", "").equals(k.id())).count();
            g.text(font, bold(k.title() + (have > 0 ? " (" + have + ")" : "")), x + 20, y, on ? INK : FADED, false);
            y = wrap(g, on ? k.gives() : no, x + 20, y + 10, w - 76, on ? INK : FADED);
            if (on) y = cost(g, k.cost(), x + 20, y);
            button(g, x + w - 48, from + 3, 48, "Place", on, "plan", k.id(), 0, "Then **right-click the ground** with your wand.");
            y += 5; g.fill(x, y - 3, x + w, y - 2, 0x40b08a52);
        }
        y = head(g, "Your own plans", x, y + 3);
        for (var o : list("own")) {
            g.text(font, bold(o.getStringOr("title", "")), x, y, INK, false); int beds = o.getIntOr("beds", 0); g.text(font, beds + (beds == 1 ? " bed" : " beds"), x + 90, y, FADED, false);
            button(g, x + w - 48, y, 48, "Place", true, "plan", o.getStringOr("id", ""), 0, ""); button(g, x + w - 100, y, 48, "Forget", true, "forget", o.getStringOr("id", ""), 0, "");
            y = cost(g, java.util.Arrays.stream(Shown.STUFF).mapToInt(k -> o.getIntOr(k, 0)).toArray(), x, y + 11) + 5;
        }
        y = wrap(g, "Built something nice yourself? {+Your people can copy it}, up to 16 blocks each way.", x, y, w, INK) + 3;
        button(g, x, y, 110, "Copy a building", true, "copy", "", 0, "Then click **two opposite corners** with your wand. Stand in front of the building."); button(g, x + 114, y, 90, "New wand", true, "wand", "", 0, "If you lost yours."); y += 20;
        any = false;
        for (var s : sites) if (s.getBooleanOr("done", false)) {
            if (!any) { y = head(g, "What stands", x, y); any = true; }
            int part = s.getIntOr("part", 0); g.text(font, s.getStringOr("title", ""), x, y + 3, INK, false); if (part > 0) g.text(font, part + "% broken", x + 110, y + 3, RED, false);
            if (!s.getStringOr("plan", "").equals("store")) button(g, x + w - 60, y, 60, "Leave alone", true, "drop", "", s.getIntOr("id", 0), "Nobody lives, works or mends there any more. {-What stands stays standing}, so you can take it down.");
            y += 15;
        }
        return y;
    }
    private int cost(GuiGraphicsExtractor g, int[] cost, int x, int y) {
        for (int i = 0; i < cost.length; i++) if (cost[i] > 0) { String k = Shown.STUFF[i], t = cost[i] + " " + k; g.text(font, t, x, y, num("has_" + k) >= cost[i] ? GREEN : RED, false); x += font.width(t) + 8; }
        return y + 11;
    }

    private int store(GuiGraphicsExtractor g, int x, int y, int w) {
        y = head(g, "City Store", x, y); int room = Math.max(1, num("room"));
        for (var k : Shown.STUFF) {
            g.item(Shown.icon(Shown.icon(k, str("land"))), x, y - 1); int has = num("has_" + k);
            bar(g, x + 20, y + 1, w - 82, has / (float) room, 0xff4f8a3f, Shown.title(k) + " " + has + " / " + room);
            button(g, x + w - 58, y + 1, 58, "Take 16", has >= Shown.sixteen(k), "take", k, 0, "Costs **" + Shown.sixteen(k) + " " + k + "**."); y += 19;
        }
        y += 4; button(g, x, y, w, num("carries") > 0 ? "Put in everything useful I carry (+" + num("carries") + ")" : "Nothing in your bag for the store", num("carries") > 0, "put", "", 0, "Logs, planks, stone, iron, copper and food. {+Your hotbar is left alone.}"); y += 20;
        y = wrap(g, "**Your builders take what they need from here.** Bring **logs, planks, stone, iron, copper or food**. {-Your bottom row is left alone:} hold a stack from it and **right-click the store**.", x, y, w, INK) + 4;
        return wrap(g, "**Builder's Wand:** hold a block in your other hand and click two corners to build walls and floors. The store pays.", x, y, w, INK);
    }

    /** What threatens the city, and for each the answer from science and the one from magic. */
    private int safety(GuiGraphicsExtractor g, int x, int y, int w) {
        String now = str("now"); int in = num("nowIn");
        if (!now.isEmpty()) y = wrap(g, in > 0 ? "{-" + now + "} in **" + in / 60 + ":" + String.format(java.util.Locale.ROOT, "%02d", in % 60) + "**. " + (now.startsWith("Raid") ? "**Get ready to fight.**" : "**Fill the City Store** for repairs.") : "{-" + now + " now!}", x, y, w, INK) + 5;
        else if (num("stage") == 0) y = wrap(g, "{+Nobody bothers a camp.} Once it is a **Village**, trouble comes about once an hour, always with **3 minutes of warning** and only while you are here.", x, y, w, INK) + 5;
        var kinds = Shown.kinds(str("land")); var locked = data.getCompoundOrEmpty("locked"); int stage = num("stage");
        for (var o : list("perils")) {
            int ready = o.getIntOr("ready", 0); String guard = o.getStringOr("guard", ""), sky = guard.equals("harvest") ? str("sky") : "";
            y = head(g, o.getStringOr("title", ""), x, y); String is = ready == 0 ? "not protected" : ready == 1 ? "protected" : "well protected"; right(g, is, x + w, y - 12, ready == 0 ? RED : GREEN);
            y = wrap(g, (sky.isEmpty() ? "" : "{-Right now: " + sky + ".} ") + o.getStringOr("harm", ""), x, y, w, INK) + 2;
            for (var k : kinds) {
                if (!k.guard().equals(guard)) continue;
                boolean magic = k.way().equals("magic"); String has = o.getStringOr("has_" + k.id(), ""), no = k.stage() > stage ? "Needs a **" + Shown.stage(k.stage()) + "**." : locked.getStringOr(k.id(), "");
                g.fill(x, y, x + w, y + 18, magic ? 0x306a3f9a : 0x30c07030); g.item(Shown.icon(k.icon()), x + 1, y + 1);
                g.text(font, bold(k.title()), x + 20, y + 1, INK, false); g.text(font, magic ? "Magic" : "Science", x + 20, y + 10, magic ? 0xff6a3f9a : 0xffa05a1a, false);
                if (has.isEmpty()) button(g, x + w - 48, y + 3, 46, "Place", no.isEmpty(), "plan", k.id(), 0, k.gives() + (no.isEmpty() ? "" : "\n" + no)); else { right(g, has, x + w - 4, y + 5, has.equals("ready") ? GREEN : RED); spots.add(new Spot(x, Math.max(y, clipTop), w, Math.max(0, Math.min(y + 18, clipBottom) - Math.max(y, clipTop)), "", "", 0, k.gives())); }
                y += 20;
            }
            y += 4;
        }
        y = head(g, "The city's book", x, y + 2); int held = num("held"); if (held > 0) right(g, held == 1 ? "1 danger held" : held + " dangers held", x + w, y - 12, GREEN);
        for (var n : data.getListOrEmpty("book")) y = wrap(g, n.asString().orElse(""), x, y, w, INK) + 3;
        return y;
    }

    private int trade(GuiGraphicsExtractor g, int x, int y, int w) {
        if (!data.getBooleanOr("trade", false)) {
            y = head(g, "No Trade Post yet", x, y);
            y = wrap(g, "With a **Trade Post** you {+order wood, stone, food and metal from Veyr} for coins. It arrives at once, so nobody has to wait for a slow woodcutter.", x, y, w, INK) + 6;
            button(g, x, y, 110, "Place one", true, "plan", "trade", 0, ""); return y + 20;
        }
        y = head(g, "Order from Veyr", x, y); right(g, "You have " + Shown.coins(data.getLongOr("coins", 0)), x + w, y - 12, FADED);
        for (int i = 0; i < Shown.STUFF.length; i++) {
            String k = Shown.STUFF[i]; int[] p = Shown.prices(i);
            g.item(Shown.icon(Shown.icon(k, str("land"))), x, y - 2); g.text(font, bold(p[0] + " " + Shown.title(k)), x + 20, y + 3, INK, false);
            for (int n = 0; n < 2; n++) { int lots = n == 0 ? 1 : 4; long c = (long) p[1] * lots; boolean room = num("has_" + k) + p[0] * lots <= num("room"); button(g, n == 0 ? x + w - 168 : x + w - 102, y, n == 0 ? 62 : 102, (n == 0 ? "" : "x4: ") + Shown.coins(c), room && data.getLongOr("coins", 0) >= c, "buy", k, lots, !room ? "{-No room in the store.}" : "{+" + p[0] * lots + " " + k + "} for **" + Shown.coins(c) + "**."); } y += 18;
        }
        y += 4; y = head(g, "Sell to Veyr", x, y); right(g, num("left") + " more today", x + w, y - 12, num("left") > 0 ? FADED : RED);
        for (int i = 0; i < Shown.STUFF.length; i++) {
            String k = Shown.STUFF[i]; int[] p = Shown.prices(i);
            g.item(Shown.icon(Shown.icon(k, str("land"))), x, y - 2); g.text(font, bold(p[0] + " " + Shown.title(k)), x + 20, y + 3, INK, false);
            button(g, x + w - 75, y, 75, "+" + Shown.coins(p[2]), num("left") > 0 && num("has_" + k) >= p[0], "sell", k, 1, ""); y += 18;
        }
        return y;
    }

    // ---- input ----

    @Override public boolean mouseClicked(MouseButtonEvent e, boolean twice) {
        if (e.button() == InputConstants.MOUSE_BUTTON_LEFT) for (var s : List.copyOf(spots)) {
            if (s.what.isEmpty() || !s.over(e.x(), e.y())) continue;
            minecraft.getSoundManager().play(net.minecraft.client.resources.sounds.SimpleSoundInstance.forUI(s.what.equals("tab") ? net.minecraft.sounds.SoundEvents.BOOK_PAGE_TURN : net.minecraft.sounds.SoundEvents.UI_BUTTON_CLICK.value(), 1));
            if (s.what.equals("tab")) { turn(s.with); sure = false; return true; }
            if (s.what.equals("sure")) { sure = true; return true; }
            sure = false; send(s.what, s.with, s.n);
            if (s.what.equals("plan") || s.what.equals("copy")) onClose();
            return true;
        }
        return super.mouseClicked(e, twice);
    }
    @Override public boolean mouseScrolled(double x, double y, double sx, double sy) { scroll = Math.clamp(scroll - (int) Math.signum(sy) * 24, 0, max); return true; }
    @Override public boolean keyPressed(KeyEvent e) { if (minecraft.options.keyInventory.matches(e)) { onClose(); return true; } return super.keyPressed(e); }
}
