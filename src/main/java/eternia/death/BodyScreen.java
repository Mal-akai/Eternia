package eternia.death;

import com.mojang.blaze3d.platform.InputConstants;
import eternia.text.Emphasis;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.client.network.ClientPacketDistributor;

/** "Your body is safe": what is in it, how far away it lies, and the ways to get it. */
final class BodyScreen extends Screen {
    private static final int W = 260, H = 192;
    private static final int NIGHT = 0xf5101a2c, EDGE = 0xff050912, LINE = 0xff3f8fa8, PALE = 0xffe6f8ff, SOFT = 0xff93adbd;
    private DeathNet.Open at;
    private int shown;
    private boolean sent;

    private record Button(int x, int y, int w, int h, String text, String under, int color, boolean on, Runnable press) {
        boolean over(double mx, double my) { return mx >= x && mx < x + w && my >= y && my < y + h; }
    }

    private BodyScreen(DeathNet.Open m) { super(Component.literal("Your body")); at = m; }
    static void receive(DeathNet.Open m) {
        var mc = Minecraft.getInstance();
        if (mc.gui.screen() == null || mc.gui.screen() instanceof BodyScreen) mc.gui.setScreen(new BodyScreen(m));
    }
    @Override public boolean isPauseScreen() { return false; }

    private int left() { return (width - W) / 2; }
    private int top() { return (height - H) / 2; }
    private DeathNet.Body body() { return at.bodies().get(Math.min(shown, at.bodies().size() - 1)); }
    private void act(int what) {
        if (sent) return;
        sent = true;
        ClientPacketDistributor.sendToServer(new DeathNet.Act(what, body().id()));
        onClose();
    }
    /** The launch script presses these too. */
    void press(int i) { buttons().get(i).press.run(); }

    private List<Button> buttons() {
        int l = left(), t = top();
        if (at.choose()) return List.of(
            new Button(l + 10, t + 92, 116, 40, "STAND UP HERE", "safe for 10 seconds", 0xff2f7d6a, true, () -> act(DeathNet.HERE)),
            new Button(l + 134, t + 92, 116, 40, "TAKE IT HOME", "back where you were", 0xff3b6aa8, true, () -> act(DeathNet.HOME)));
        var main = new java.util.ArrayList<Button>();
        if (!body().dead() && body().dog() == 0) main.addAll(List.of(
            new Button(l + 10, t + 88, 240, 32, "SOUL RUN", "free! race the Reaper", 0xff2f7d6a, true, () -> act(DeathNet.RUN)),
            new Button(l + 10, t + 125, 117, 32, "SEND A DOG", "5 silver, " + Dogs.PAID / 20 + " seconds", 0xffa8782a, at.purse() >= Dogs.PRICE, () -> act(DeathNet.DOG)),
            new Button(l + 133, t + 125, 117, 32, "BRIBE A DOG", Dogs.BONES + " bones or " + Dogs.MEAT + " meat", 0xff8a5a3c, at.treats(), () -> act(DeathNet.BRIBE))));
        if (at.bodies().size() > 1) {
            main.add(new Button(l + W - 42, t + 6, 16, 14, "<", "", 0xff27405a, true, () -> shown = (shown + at.bodies().size() - 1) % at.bodies().size()));
            main.add(new Button(l + W - 22, t + 6, 16, 14, ">", "", 0xff27405a, true, () -> shown = (shown + 1) % at.bodies().size()));
        }
        return main;
    }

    @Override public void extractRenderState(GuiGraphicsExtractor g, int mx, int my, float dt) {
        int l = left(), t = top();
        var b = body();
        g.fill(l - 2, t - 2, l + W + 2, t + H + 2, EDGE);
        g.fill(l, t, l + W, t + H, NIGHT);
        g.outline(l, t, W, H, LINE);
        String title = at.choose() ? "You reached your body!" : at.bodies().size() > 1 ? "Body " + (shown + 1) + " of " + at.bodies().size() + " is safe" : "Your body is safe";
        g.text(font, Component.literal(title).withStyle(s -> s.withBold(true)), l + 10, t + 9, 0xff8df0ff, true);
        String place = b.where().isEmpty() ? "**" + String.format(java.util.Locale.ROOT, "%,d", b.far()) + " blocks** away" : "In **" + b.where() + "**";
        g.text(font, Emphasis.CHAT.of(at.choose() ? "**Where do you want to wake up?**" : place + (b.tao() > 0 ? "  holding {+" + b.tao() + " Tao}" : "")), l + 10, t + 24, PALE, false);
        String how = font.plainSubstrByWidth(b.how(), W - 20);
        g.text(font, how.length() < b.how().length() ? font.plainSubstrByWidth(b.how(), W - 30) + "..." : how, l + 10, t + 36, SOFT, false);

        ItemStack over = ItemStack.EMPTY;
        for (int i = 0; i < DeathNet.SHOWN - 3; i++) {
            int x = l + 10 + i * 18, y = t + 52;
            g.fill(x, y, x + 17, y + 17, 0xff0a111e);
            boolean last = i == DeathNet.SHOWN - 4 && b.count() > i + 1;
            if (last) { g.centeredText(font, "+" + (b.count() - i), x + 8, y + 5, 0xffffce71); continue; }
            if (i >= b.items().size()) continue;
            g.item(b.items().get(i), x, y); g.itemDecorations(font, b.items().get(i), x, y);
            if (mx >= x && mx < x + 17 && my >= y && my < y + 17) over = b.items().get(i);
        }
        if (!at.choose() && b.dead()) {
            g.centeredText(font, Emphasis.CHAT.of("{-DEAD ZONE: no shortcuts!}"), l + W / 2, t + 84, PALE);
            g.centeredText(font, Emphasis.CHAT.of(b.spot().isEmpty() ? "**Go back into the dungeon** and touch your body." : "**Walk there** and touch it: **" + b.spot() + "**"), l + W / 2, t + 104, PALE);
            g.centeredText(font, Emphasis.CHAT.of("A **friend** can hold right-click to {+revive you}."), l + W / 2, t + 120, PALE);
        } else if (!at.choose() && b.dog() > 0) {
            g.centeredText(font, Emphasis.CHAT.of("{+A Guild dog is on its way!}"), l + W / 2, t + 90, PALE);
            g.centeredText(font, Emphasis.CHAT.of("Your things are here in **" + b.dog() + " seconds**."), l + W / 2, t + 110, PALE);
        } else if (!at.choose()) g.text(font, Emphasis.CHAT.of("**" + b.tries() + (b.tries() == 1 ? " try" : " tries") + "** left. Then it comes home {-without Tao}."), l + 10, t + 75, SOFT, false);
        for (var k : buttons()) {
            boolean hover = k.on && k.over(mx, my);
            g.fill(k.x - 1, k.y - 1, k.x + k.w + 1, k.y + k.h + 1, EDGE);
            g.fill(k.x, k.y, k.x + k.w, k.y + k.h, k.on ? hover ? brighter(k.color) : k.color : 0xff2b3440);
            g.outline(k.x, k.y, k.w, k.h, k.on ? hover ? 0xffffffff : 0xff9ef4ff : 0xff4a5664);
            g.centeredText(font, Component.literal(k.text).withStyle(s -> s.withBold(true)), k.x + k.w / 2, k.y + (k.under.isEmpty() ? 3 : k.h < 36 ? 6 : 10), k.on ? 0xffffffff : SOFT);
            if (!k.under.isEmpty()) g.centeredText(font, k.under, k.x + k.w / 2, k.y + (k.h < 36 ? 18 : 24), k.on ? PALE : SOFT);
        }
        String foot = at.choose() ? "Look around first: press **Esc**, then **" + DeathClient.KEY.getTranslatedKeyMessage().getString().toUpperCase(java.util.Locale.ROOT) + "**."
            : at.streak() > 0 ? "{-The Reaper is faster:} you died a lot lately." : "Or **walk there**. A **friend** can click it too.";
        if (at.choose() || !b.dead()) g.centeredText(font, Emphasis.CHAT.of(foot), l + W / 2, t + 163, PALE);
        if (!at.choose()) g.centeredText(font, Emphasis.CHAT.of("Later: press **" + DeathClient.KEY.getTranslatedKeyMessage().getString().toUpperCase(java.util.Locale.ROOT) + "**. {+Your things never vanish.}"), l + W / 2, t + 176, PALE);
        super.extractRenderState(g, mx, my, dt);
        if (!over.isEmpty()) g.setTooltipForNextFrame(font, over, mx, my);
    }
    private static int brighter(int c) { return 0xff000000 | Math.min(255, (c >> 16 & 255) + 28) << 16 | Math.min(255, (c >> 8 & 255) + 28) << 8 | Math.min(255, (c & 255) + 28); }

    @Override public boolean mouseClicked(MouseButtonEvent e, boolean twice) {
        if (e.button() == InputConstants.MOUSE_BUTTON_LEFT) for (var k : buttons()) if (k.on && k.over(e.x(), e.y())) {
            Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK, 1));
            k.press.run();
            return true;
        }
        return super.mouseClicked(e, twice);
    }
}
