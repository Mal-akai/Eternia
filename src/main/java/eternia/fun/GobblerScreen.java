package eternia.fun;

import com.mojang.blaze3d.platform.InputConstants;
import eternia.text.Emphasis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.client.network.ClientPacketDistributor;

/** The Gobbler's screen: a reel that runs past the marker, one big button, the odds, and the Minikins found so far. */
final class GobblerScreen extends Screen {
    private static final int W = 270, H = 212, CELL = 30;
    private static final int WOOD = 0xff3a2618, DARK = 0xff20140c, EDGE = 0xff140b06, BRASS = 0xffbb986c, CREAM = 0xfffff4dc, SOFT = 0xffc8b48c;
    static final int[] COLORS = {0xffb0a898, 0xff6fcf6a, 0xff55b8f0, 0xffc77df0, 0xffffb52e};
    private static final String[] NAMES = {"Common", "Uncommon", "Rare", "Epic", "Legendary"};
    private static final long SPIN = 3800;

    private Gobbler.Sync at, reel;
    private long started = -1;
    private int passed;
    private boolean shown = true, asked;

    private GobblerScreen(Gobbler.Sync s) { super(Component.literal("The Gobbler")); at = s; }

    static void receive(Gobbler.Sync s) {
        var mc = Minecraft.getInstance();
        if (mc.gui.screen() instanceof GobblerScreen g) g.update(s);
        // A prize that arrives after the player closed the machine must not open it again.
        else if (s.strip().isEmpty() && mc.gui.screen() == null && !closedMidSpin()) mc.gui.setScreen(new GobblerScreen(s));
        leftAt = 0;
    }
    private static long leftAt;
    private static boolean closedMidSpin() { return leftAt != 0 && System.currentTimeMillis() - leftAt < 5000; }

    private void update(Gobbler.Sync s) {
        at = s; asked = false;
        if (s.strip().isEmpty()) return;
        reel = s; started = System.currentTimeMillis(); passed = 0; shown = false;
    }

    private boolean spinning() { return started >= 0 && !shown; }
    void pull() {
        if (spinning() || asked || at.tokens() < 1) return;
        asked = true;
        ClientPacketDistributor.sendToServer(new Gobbler.Pull());
    }

    @Override public void removed() { if (spinning() || asked) leftAt = System.currentTimeMillis(); super.removed(); }
    @Override public boolean isPauseScreen() { return false; }
    private static void sound(SoundEvent s, float pitch, float volume) { Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(s, pitch, volume)); }

    private int left() { return (width - W) / 2; }
    private int top() { return (height - H) / 2; }
    private boolean onButton(double x, double y) { return x >= left() + 65 && x < left() + 205 && y >= top() + 86 && y < top() + 108; }

    @Override public void extractRenderState(GuiGraphicsExtractor g, int mx, int my, float dt) {
        int l = left(), t = top();
        g.fill(l - 2, t - 2, l + W + 2, t + H + 2, EDGE);
        g.fill(l, t, l + W, t + H, WOOD);
        g.outline(l, t, W, H, BRASS);
        g.text(font, Component.literal("The Gobbler").withStyle(s -> s.withBold(true)), l + 8, t + 8, 0xff88c65a, true);
        String tokens = "" + at.tokens();
        g.item(new ItemStack(Fun.TOKEN.get()), l + W - 26, t + 4);
        g.text(font, tokens, l + W - 30 - font.width(tokens), t + 8, 0xffffdd63, true);

        reel(g, l + 8, t + 26, W - 16);
        button(g, mx, my, l + 65, t + 86);

        String promise = at.first() ? "**First pull:** {+Rare or better!}" : at.left() <= 1 ? "{+EPIC or better on this pull!}" : "**Epic or better** in at most **" + at.left() + " pulls**";
        g.centeredText(font, Emphasis.CHAT.of(promise), l + W / 2, t + 113, CREAM);
        int x = l + 9;
        for (int i = 0; i < 5; i++) {
            String odds = (Gobbler.ODDS[i] % 10 == 0 ? "" + Gobbler.ODDS[i] / 10 : "" + Gobbler.ODDS[i] / 10f) + "%";
            g.fill(x, t + 126, x + 48, t + 148, DARK);
            g.fill(x, t + 126, x + 48, t + 128, COLORS[i]);
            var pose = g.pose();
            pose.pushMatrix(); pose.translate(x + 24, t + 131); pose.scale(.75f, .75f);
            g.centeredText(font, NAMES[i], 0, 0, COLORS[i]); g.centeredText(font, odds, 0, 11, CREAM);
            pose.popMatrix();
            x += 51;
        }
        x = l + 9;
        ItemStack over = ItemStack.EMPTY;
        g.text(font, "Minikins " + at.kins().stream().filter(Fun.MINIKINS::containsKey).count() + "/" + Fun.MINIKINS.size(), l + 9, t + 154, SOFT, false);
        int i=0;
        for (var e : Fun.MINIKIN_ITEMS.entrySet()) {
            int yy=t+166+(i/12)*21; x=l+9+(i%12)*21; i++;
            boolean have = at.kins().contains(e.getKey());
            g.fill(x, yy, x + 20, yy + 20, DARK);
            g.outline(x, yy, 20, 20, have ? COLORS[Fun.MINIKINS.get(e.getKey())] : 0xff4a3626);
            var stack = new ItemStack(e.getValue().get());
            if (have) { g.item(stack, x + 2, yy + 2); if (mx >= x && mx < x + 20 && my >= yy && my < yy + 20) over = stack; }
            else g.centeredText(font, "?", x + 10, yy + 6, 0xff6a5040);

        }
        super.extractRenderState(g, mx, my, dt);
        if (!over.isEmpty()) g.setTooltipForNextFrame(font, over, mx, my);
    }

    private void reel(GuiGraphicsExtractor g, int x, int y, int w) {
        g.fill(x, y, x + w, y + 54, EDGE);
        g.fill(x + 1, y + 1, x + w - 1, y + 53, DARK);
        int middle = x + w / 2;
        if (reel == null) {
            g.centeredText(font, Emphasis.CHAT.of(at.tokens() > 0 ? "**Hungry!** Feed me a token!" : "{-No tokens.} Hit **golden pigs**, pop **presents**,"), middle, y + (at.tokens() > 0 ? 23 : 16), CREAM);
            if (at.tokens() == 0) g.centeredText(font, Emphasis.CHAT.of("and beat **5 monsters in a row**!"), middle, y + 29, CREAM);
            return;
        }
        float f = Mth.clamp((System.currentTimeMillis() - started) / (float) SPIN, 0, 1), rest = 1 - f;
        float pos = Gobbler.STOP * (1 - rest * rest * rest * rest);
        if ((int) (pos + .5f) != passed) { passed = (int) (pos + .5f); if (spinning()) sound(SoundEvents.NOTE_BLOCK_HAT.value(), 1.4f, .5f); }
        int tier = reel.tiers().get(Gobbler.STOP);
        if (f >= 1 && !shown) { shown = true; if (tier >= 2) sound(SoundEvents.NOTE_BLOCK_BELL.value(), 1.2f + .1f * tier, 1); }
        g.enableScissor(x + 1, y + 1, x + w - 1, y + 53);
        for (int i = Math.max(0, (int) pos - 6); i < Math.min(reel.strip().size(), (int) pos + 7); i++) {
            int cx = Math.round(middle + (i - pos) * CELL), color = COLORS[reel.tiers().get(i)];
            boolean won = shown && i == Gobbler.STOP;
            int up = won ? 3 : 0;
            g.fill(cx - 13 - up, y + 9 - up, cx + 13 + up, y + 36 + up, won ? 0xff6a4526 : 0xff33221a);
            g.fill(cx - 13 - up, y + 34 + up, cx + 13 + up, y + 36 + up, color);
            if (won) g.outline(cx - 13 - up, y + 9 - up, 26 + 2 * up, 27 + 2 * up, System.currentTimeMillis() / 200 % 2 == 0 ? CREAM : color);
            g.item(reel.strip().get(i), cx - 8, y + 14);
            g.itemDecorations(font, reel.strip().get(i), cx - 8, y + 14);
        }
        g.disableScissor();
        g.fill(middle - 1, y + 1, middle + 1, y + 6, 0xffffdd63);
        if (shown) g.centeredText(font, Component.empty().append(NAMES[tier] + "!  ").append(reel.strip().get(Gobbler.STOP).getHoverName()).withStyle(s -> s.withBold(true).withColor(COLORS[tier])), middle, y + 42, COLORS[tier]);
    }

    private void button(GuiGraphicsExtractor g, int mx, int my, int x, int y) {
        boolean ready = at.tokens() > 0 && !spinning() && !asked, hover = ready && onButton(mx, my);
        g.fill(x - 1, y - 1, x + 141, y + 23, EDGE);
        g.fill(x, y, x + 140, y + 22, !ready ? 0xff4a3a2c : hover ? 0xff62a34a : 0xff3f7a34);
        g.outline(x, y, 140, 22, ready ? 0xffffdd63 : 0xff6a5a48);
        g.centeredText(font, Component.literal(spinning() ? "Nom nom nom..." : at.tokens() < 1 ? "No tokens left" : reel == null ? "FEED IT 1 TOKEN" : "AGAIN! (1 token)").withStyle(s -> s.withBold(true)), x + 70, y + 7, ready ? CREAM : SOFT);
    }

    @Override public boolean mouseClicked(MouseButtonEvent e, boolean twice) {
        if (e.button() == InputConstants.MOUSE_BUTTON_LEFT && onButton(e.x(), e.y())) { pull(); return true; }
        return super.mouseClicked(e, twice);
    }
}
