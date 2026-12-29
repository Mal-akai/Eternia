package eternia.hunt;

import eternia.rewards.Rewards;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import net.neoforged.neoforge.client.network.ClientPacketDistributor;

/** The bounty board's page: one notice per slot with its goal, progress, reward and button. */
final class BountyScreen extends Screen {
    private static final int INK = 0xff3a2a1c, FADED = 0xff7a6448, PAPER = 0xffe6d6ac, WOOD = 0xff4e3420, EDGE = 0xff2a1a0e, GOLD = 0xffeac27c;
    private static final int ROW = 48, HEAD = 24, BUTTON_W = 58, BUTTON_H = 14;
    private BountySync data;
    private long received = System.currentTimeMillis();

    private BountyScreen(BountySync s) { super(Component.translatable("block.eternia.bounty_board")); data = s; }

    static void receive(BountySync s) {
        var mc = Minecraft.getInstance();
        if (mc.gui.screen() instanceof BountyScreen open) { open.data = s; open.received = System.currentTimeMillis(); }
        else mc.gui.setScreen(new BountyScreen(s));
    }

    @Override public boolean isPauseScreen() { return false; }

    private int w() { return Math.min(340, width - 12); }
    private int left() { return (width - w()) / 2; }
    private int top() { return Math.max(2, (height - HEAD - data.rows().size() * ROW - 6) / 2); }
    private int rowY(int i) { return top() + HEAD + i * ROW; }
    private int buttonX() { return left() + w() - BUTTON_W - 12; }

    /** The button a notice shows: accept, claim, give up, or nothing once paid. */
    private static int kind(BountySync.Row r) {
        return r.state() == Bounties.PAID ? -1 : r.state() == Bounties.OFFERED ? BountyAction.ACCEPT : r.have() >= r.need() ? BountyAction.CLAIM : BountyAction.ABANDON;
    }

    private static boolean inside(double mx, double my, int x, int y, int w, int h) { return mx >= x && my >= y && mx < x + w && my < y + h; }

    @Override public void extractRenderState(GuiGraphicsExtractor g, int mx, int my, float dt) {
        int x = left(), y = top(), w = w(), h = HEAD + data.rows().size() * ROW + 6;
        g.fill(0, 0, width, height, 0x90030609);
        g.fill(x - 2, y - 2, x + w + 2, y + h + 2, EDGE);
        g.fill(x, y, x + w, y + h, WOOD);
        g.text(font, title, x + 8, y + 8, GOLD, true);
        int s = Math.max(0, data.secondsLeft() - (int) ((System.currentTimeMillis() - received) / 1000));
        String next = "New goals in " + s / 60 + ":" + String.format("%02d", s % 60);
        g.text(font, next, x + w - 8 - font.width(next), y + 8, 0xffc8b48c, false);
        if (eternia.dev.Smoke.ACTIVE) { var t = Hunts.TEST_BUTTON; t[0] = buttonX() + BUTTON_W / 2; t[1] = rowY(0) + 19 + BUTTON_H / 2; t[2] = data.rows().get(0).state(); }
        for (int i = 0; i < data.rows().size(); i++) notice(g, data.rows().get(i), x + 6, rowY(i), w - 12, buttonX(), mx, my);
    }

    private void notice(GuiGraphicsExtractor g, BountySync.Row r, int x, int y, int w, int bx, int mx, int my) {
        boolean paid = r.state() == Bounties.PAID;
        var tier = Rewards.Tier.values()[r.reward()];
        g.fill(x, y, x + w, y + ROW - 3, paid ? 0xffb8a888 : PAPER);
        g.fill(x, y, x + 3, y + ROW - 3, 0xff000000 | net.minecraft.network.chat.TextColor.fromLegacyFormat(tier.color).getValue());
        g.fakeItem(Rewards.satchel(tier), x + 8, y + 4);
        int tx = x + 30, room = bx - tx - 6;
        g.text(font, font.plainSubstrByWidth(r.name(), room), tx, y + 4, INK, false);
        var lines = font.split(Component.literal(r.task()), room);
        for (int i = 0; i < Math.min(2, lines.size()); i++) g.text(font, lines.get(i), tx, y + 15 + i * 10, FADED, false);
        g.text(font,"+"+eternia.economy.Money.format(eternia.economy.Money.bountyValue(r.reward())),tx,y+35,INK,false);
        String right = paid ? "Paid" : r.state() == Bounties.ACTIVE ? r.have() + "/" + r.need() : tier.title();
        g.text(font, right, bx + (BUTTON_W - font.width(right)) / 2, y + 6, paid ? FADED : INK, false);
        int kind = kind(r);
        if (kind < 0) return;
        boolean hover = inside(mx, my, bx, y + 19, BUTTON_W, BUTTON_H);
        int fill = kind == BountyAction.CLAIM ? 0xff3f7a34 : kind == BountyAction.ACCEPT ? 0xff6a4526 : 0xff8a7a60;
        g.fill(bx - 1, y + 18, bx + BUTTON_W + 1, y + 19 + BUTTON_H + 1, hover ? GOLD : EDGE);
        g.fill(bx, y + 19, bx + BUTTON_W, y + 19 + BUTTON_H, fill);
        String label = kind == BountyAction.CLAIM ? "Claim" : kind == BountyAction.ACCEPT ? "Accept" : "Give up";
        g.text(font, label, bx + (BUTTON_W - font.width(label)) / 2, y + 22, 0xfffff4dc, false);
    }

    @Override public boolean mouseClicked(MouseButtonEvent e, boolean doubleClick) {
        for (int i = 0; i < data.rows().size(); i++) {
            int kind = kind(data.rows().get(i));
            if (kind >= 0 && e.button() == com.mojang.blaze3d.platform.InputConstants.MOUSE_BUTTON_LEFT && inside(e.x(), e.y(), buttonX(), rowY(i) + 19, BUTTON_W, BUTTON_H)) {
                ClientPacketDistributor.sendToServer(new BountyAction(data.pos(), i, kind));
                return true;
            }
        }
        return super.mouseClicked(e, doubleClick);
    }
}
