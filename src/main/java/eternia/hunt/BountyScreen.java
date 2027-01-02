package eternia.hunt;

import com.mojang.blaze3d.platform.InputConstants;
import eternia.economy.Money;
import eternia.rewards.Rewards;
import eternia.text.Emphasis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.TextColor;
import net.neoforged.neoforge.client.network.ClientPacketDistributor;

/** The quest page: six notices on the left, the letter of the chosen one on the right with its task, reward and button. */
final class BountyScreen extends Screen {
    private static final int INK = 0xff3a2a1c, FADED = 0xff7a6448, PAPER = 0xffe6d6ac, SHEET = 0xfff0e4c0, WOOD = 0xff4e3420, EDGE = 0xff2a1a0e, GOLD = 0xffeac27c, PALE = 0xffc8b48c, GREEN = 0xff3f7a34, VIOLET = 0xffb684de;
    private static final int HEAD = 34, LIST = 132, BUTTON_W = 104, BUTTON_H = 16, QUIT_W = 50;
    private BountySync data;
    private long received = System.currentTimeMillis();
    private int chosen;

    private BountyScreen(BountySync s) {
        super(Component.literal(s.viaRaven() ? "Quests from the Guild" : "Bounty Board"));
        data = s;
        for (int i = s.rows().size() - 1; i >= 0; i--) if (button(s.rows().get(i)) == BountyAction.CLAIM) chosen = i;   // a finished one first
    }

    static void receive(BountySync s) {
        var mc = Minecraft.getInstance();
        if (mc.gui.screen() instanceof BountyScreen open) { open.data = s; open.received = System.currentTimeMillis(); }
        else mc.gui.setScreen(new BountyScreen(s));
    }

    @Override public boolean isPauseScreen() { return false; }

    private int w() { return Math.min(392, width - 12); }
    private int h() { return Math.min(262, height - 8); }
    private int left() { return (width - w()) / 2; }
    private int top() { return (height - h()) / 2; }
    private int rowH() { return (h() - HEAD - 6) / data.rows().size(); }
    private int rowY(int i) { return top() + HEAD + i * rowH(); }
    private int sheetX() { return left() + LIST + 10; }
    private int buttonX() { return sheetX() + 8; }
    private int buttonY() { return top() + h() - 6 - BUTTON_H - 7; }
    private int quitX() { return left() + w() - 6 - QUIT_W - 8; }
    private int elapsed() { return (int) ((System.currentTimeMillis() - received) / 1000); }
    /** Seconds until the raven is back; stays at 1 until the server says that it landed. */
    private int away() { return data.away() == 0 ? 0 : Math.max(1, data.away() - elapsed()); }

    /** The main button of a quest: accept, claim (or send the raven), or -1 for none. */
    private static int button(BountySync.Row r) { return r.state() == Bounties.OFFERED ? BountyAction.ACCEPT : r.state() == Bounties.ACTIVE && r.have() >= r.need() ? BountyAction.CLAIM : -1; }
    private static boolean inside(double mx, double my, int x, int y, int w, int h) { return mx >= x && my >= y && mx < x + w && my < y + h; }
    private static int color(int tier) { return 0xff000000 | TextColor.fromLegacyFormat(Rewards.Tier.values()[tier].color).getValue(); }
    private static String time(int s) { return s / 60 + ":" + String.format("%02d", s % 60); }

    @Override public void extractRenderState(GuiGraphicsExtractor g, int mx, int my, float dt) {
        int x = left(), y = top(), w = w(), h = h();
        g.fill(0, 0, width, height, 0x90030609);
        g.fill(x - 2, y - 2, x + w + 2, y + h + 2, EDGE);
        g.fill(x, y, x + w, y + h, WOOD);
        g.text(font, title, x + 8, y + 6, GOLD, true);
        String next = "New quests in " + time(Math.max(0, data.secondsLeft() - elapsed()));
        g.text(font, next, x + w - 8 - font.width(next), y + 6, PALE, false);
        String bird = !data.raven() ? "Finish 1 quest and the Guild gives you a raven!" : away() > 0 ? data.ravenName() + " is back in " + time(away()) : data.ravenName() + " is here";
        g.text(font, bird, x + 8, y + 19, !data.raven() || away() == 0 ? VIOLET : PALE, false);
        rank(g, x + w - 8, y + 18);
        if (eternia.dev.Smoke.ACTIVE) { var t = Hunts.TEST_BUTTON; t[0] = buttonX() + BUTTON_W / 2; t[1] = buttonY() + BUTTON_H / 2; t[2] = data.rows().get(0).state(); }
        for (int i = 0; i < data.rows().size(); i++) notice(g, i, x + 6, rowY(i), mx, my);
        letter(g, data.rows().get(chosen), sheetX(), y + HEAD, w - LIST - 16, h - HEAD - 6, mx, my);
    }

    private void rank(GuiGraphicsExtractor g, int right, int y) {
        String s = "Guild rank " + Bounties.RANKS[data.rank()];
        int bar = 54, x = right - bar;
        g.fill(x - 1, y, right + 1, y + 10, EDGE);
        int from = Bounties.NEEDS[data.rank()];
        float full = data.next() == 0 ? 1 : (data.points() - from) / (float) (data.next() - from);
        g.fill(x, y + 1, x + Math.round(bar * full), y + 9, 0xff6536a0);
        String n = data.next() == 0 ? "Top!" : data.points() + "/" + data.next();
        g.text(font, n, x + (bar - font.width(n)) / 2, y + 1, 0xfffff4dc, true);
        g.text(font, s, x - 6 - font.width(s), y + 1, GOLD, false);
    }

    private void notice(GuiGraphicsExtractor g, int i, int x, int y, int mx, int my) {
        var r = data.rows().get(i);
        int h = rowH() - 3;
        boolean dim = r.state() == Bounties.PAID || r.state() == Bounties.LOCKED;
        if (i == chosen || inside(mx, my, x, y, LIST, h)) g.fill(x - 1, y - 1, x + LIST + (i == chosen ? 4 : 1), y + h + 1, i == chosen ? GOLD : PALE);
        g.fill(x, y, x + LIST, y + h, dim ? 0xffb8a888 : i == chosen ? SHEET : PAPER);
        boolean tale = i == Bounties.STORY;
        g.fill(x, y, x + 3, y + h, tale ? 0xff8f56c4 : i == Bounties.BOSS ? 0xffb02c20 : color(r.reward()));
        var lines = font.split(Component.literal(r.name()), LIST - 12);
        for (int k = 0; k < Math.min(h > 32 ? 2 : 1, lines.size()); k++) g.text(font, lines.get(k), x + 8, y + 4 + k * 10, INK, false);
        boolean done = button(r) == BountyAction.CLAIM;
        String state = switch (r.state()) {
            case Bounties.PAID -> "Paid"; case Bounties.SENT -> "The raven has it"; case Bounties.LOCKED -> "Sealed"; case Bounties.ACTIVE -> done ? "Done!" : r.have() + "/" + r.need();
            default -> tale ? "New letter" : Rewards.Tier.values()[r.reward()].title();
        };
        g.text(font, state, x + 8, y + h - 10, done ? GREEN : FADED, false);
    }

    private void letter(GuiGraphicsExtractor g, BountySync.Row r, int x, int y, int w, int h, int mx, int my) {
        g.fill(x, y, x + w, y + h, SHEET);
        g.fill(x, y, x + w, y + 1, 0xfffffbe6);
        int in = x + 8, room = w - 16, at = y + 7;
        for (var line : font.split(Component.literal(r.name()).withStyle(s -> s.withBold(true)), room)) { g.text(font, line, in, at, INK, false); at += 10; }
        if (!r.tale().isEmpty()) { g.text(font, font.plainSubstrByWidth(r.tale(), room), in, at, 0xff6536a0, false); at += 10; }
        at += 3;
        int end = buttonY() - (r.state() == Bounties.LOCKED ? 4 : 27);
        var task = font.split(Emphasis.PAPER.of(r.task()), room - 8);
        int box = task.size() * 10 + 7;
        // The letter gives way to the task: what to do always fits.
        for (var line : font.split(Component.literal(r.letter()), room)) { if (at + 10 > end - box - 3) break; g.text(font, line, in, at, FADED, false); at += 10; }
        at = Math.min(at + 4, end - box);
        g.fill(in - 2, at, in + room + 2, at + box - 2, 0xffdcc894);
        g.fill(in - 2, at, in, at + box - 2, 0xff8a4b00);
        for (int i = 0; i < task.size(); i++) g.text(font, task.get(i), in + 4, at + 3 + i * 10, INK, false);
        if (r.state() == Bounties.LOCKED) return;
        int ry = buttonY() - 22;
        var tier = Rewards.Tier.values()[r.reward()];
        g.fakeItem(Rewards.satchel(tier), in - 1, ry);
        g.text(font, tier.title() + " Satchel, " + Money.format(r.coins()), in + 19, ry, INK, false);
        g.text(font, "+" + r.points() + (r.points() == 1 ? " Guild point" : " Guild points"), in + 19, ry + 10, 0xff6536a0, false);
        int kind = button(r);
        if (kind == BountyAction.CLAIM && data.viaRaven() && away() > 0) plain(g, "Wait for the raven: " + time(away()));
        else if (kind >= 0) press(g, buttonX(), BUTTON_W, kind == BountyAction.ACCEPT ? "Accept" : data.viaRaven() ? "Send the raven" : "Claim", kind == BountyAction.ACCEPT ? 0xff6a4526 : GREEN, mx, my);
        else plain(g, switch (r.state()) { case Bounties.PAID -> "Paid. Well done!"; case Bounties.SENT -> "The raven brings the reward."; default -> r.have() + " of " + r.need() + " done"; });
        if (r.state() == Bounties.ACTIVE && kind < 0) press(g, quitX(), QUIT_W, "Give up", 0xff8a7a60, mx, my);
    }

    private void plain(GuiGraphicsExtractor g, String s) { g.text(font, Component.literal(s).withStyle(k -> k.withBold(true)), buttonX(), buttonY() + 4, INK, false); }

    private void press(GuiGraphicsExtractor g, int x, int w, String label, int fill, int mx, int my) {
        int y = buttonY();
        g.fill(x - 1, y - 1, x + w + 1, y + BUTTON_H + 1, inside(mx, my, x, y, w, BUTTON_H) ? GOLD : EDGE);
        g.fill(x, y, x + w, y + BUTTON_H, fill);
        g.text(font, label, x + (w - font.width(label)) / 2, y + 4, 0xfffff4dc, false);
    }

    @Override public boolean mouseClicked(MouseButtonEvent e, boolean doubleClick) {
        if (e.button() != InputConstants.MOUSE_BUTTON_LEFT) return super.mouseClicked(e, doubleClick);
        for (int i = 0; i < data.rows().size(); i++) if (inside(e.x(), e.y(), left() + 6, rowY(i), LIST, rowH() - 3)) { chosen = i; return true; }
        var r = data.rows().get(chosen);
        int kind = button(r);
        if (kind >= 0 && !(kind == BountyAction.CLAIM && data.viaRaven() && away() > 0) && inside(e.x(), e.y(), buttonX(), buttonY(), BUTTON_W, BUTTON_H)) return send(kind);
        if (r.state() == Bounties.ACTIVE && kind < 0 && inside(e.x(), e.y(), quitX(), buttonY(), QUIT_W, BUTTON_H)) return send(BountyAction.ABANDON);
        return super.mouseClicked(e, doubleClick);
    }

    private boolean send(int kind) { ClientPacketDistributor.sendToServer(new BountyAction(data.pos(), data.viaRaven(), chosen, kind)); return true; }
}
