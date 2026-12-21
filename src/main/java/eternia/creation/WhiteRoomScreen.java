package eternia.creation;

import com.mojang.blaze3d.platform.InputConstants;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import net.neoforged.neoforge.client.network.ClientPacketDistributor;

/**
 * The White Room (canon: an all-white space, a bottomless water surface, a ripple spreading from where you stand, the
 * silhouette of a man opposite). Original minimal scene; a full 3D room comes later. Five steps: arrival, race,
 * wish of power, wish of the past, confirmation. Esc does not close it: the soul must choose.
 */
public final class WhiteRoomScreen extends Screen {
    static final int INK = 0xff2a2f36, SOFT = 0xff7d8792, GOLD = 0xffc89b3c, CARD = 0xd8f7f8fa, EDGE = 0xffcfd5dc, PICK = 0xe0e9dcc0;
    CreationOpen data;
    final boolean preview;
    int stage, power = -1, past = -1;
    final long born = System.currentTimeMillis();

    public WhiteRoomScreen(CreationOpen data, boolean preview, int stage) {
        super(Component.literal("The White Room"));
        this.data = data; this.preview = preview; this.stage = stage;
    }

    void update(CreationOpen next) { data = next; power = -1; }

    @Override public boolean shouldCloseOnEsc() { return true; }
    @Override public boolean isPauseScreen() { return false; }

    // ---- Drawing ----
    @Override public void extractRenderState(GuiGraphicsExtractor g, int mx, int my, float dt) {
        int horizon = height * 3 / 5;
        if (!preview) { g.fill(0, 0, width, height, 0x70ffffff); stages(g, mx, my); super.extractRenderState(g, mx, my, dt); return; }
        // Preview: the painted scene. Sky white, faintly bluer near the horizon.
        for (int y = 0; y < height; y += 2) {
            int t = Math.min(255, Math.abs(y - horizon) * 255 / Math.max(1, horizon));
            int c = 0xff000000 | mix(0xe6ecf2, 0xffffff, t);
            g.fill(0, y, width, y + 2, c);
        }
        g.horizontalLine(0, width, horizon, 0xffdfe5eb);
        ripples(g, horizon);
        silhouette(g, width / 2, horizon);
        stages(g, mx, my);
        super.extractRenderState(g, mx, my, dt);
    }

    void stages(GuiGraphicsExtractor g, int mx, int my) {
        switch (stage) {
            case 0 -> text(g, "The One, a giant made of stars, looks down at you. Every step you took here sent a ripple to the edge of everything.",
                "\"You are awake. Before you go, you may ask for three things.\"  (Press Esc to walk away; come back to continue.)", "Continue");
            case 1 -> { title(g, "The First Wish: what you are");
                cards(g, mx, my, List.of("Human"), List.of("Adaptable, with no limit to what you can become. The only path open in this age."), 0);
                button(g, mx, my, "Continue", true); }
            case 2 -> { title(g, "The Second Wish: a gift of power");
                sub(g, "Something in your soul answers. Choose one of its powers. Systemus will teach you its first form.");
                cards(g, mx, my, data.names(), data.descriptions(), power);
                if (data.rerollsLeft() > 0) smallButton(g, mx, my, width / 2 - 140, height - 30, "Ask again (" + data.rerollsLeft() + " left)");
                button(g, mx, my, "Continue", power >= 0); }
            case 3 -> { title(g, "The Third Wish: who you were");
                sub(g, "What did you spend your life getting good at?");
                var bg = Creation.BACKGROUNDS;
                cards(g, mx, my, bg.stream().map(Creation.Background::name).toList(), bg.stream().map(Creation.Background::story).toList(), past);
                button(g, mx, my, "Continue", past >= 0); }
            default -> {
                title(g, "Your wishes");
                String gift = power >= 0 && power < data.names().size() ? data.names().get(power) : "?";
                String bg = past >= 0 ? Creation.BACKGROUNDS.get(past).name() : "?";
                g.centeredText(font, "Human  ·  " + bg + "  ·  the gift of " + gift, width / 2, height / 2 - 20, INK);
                g.centeredText(font, "The One nods. \"Then go. Grow. Systemus will watch over you until you no longer need it.\"", width / 2, height / 2, SOFT);
                button(g, mx, my, "Enter the world", true);
            }
        }
    }

    static int mix(int a, int b, int t) {
        int r = ((a >> 16 & 255) * (255 - t) + (b >> 16 & 255) * t) / 255, gg = ((a >> 8 & 255) * (255 - t) + (b >> 8 & 255) * t) / 255,
            bb = ((a & 255) * (255 - t) + (b & 255) * t) / 255;
        return r << 16 | gg << 8 | bb;
    }

    void ripples(GuiGraphicsExtractor g, int horizon) {
        double time = (System.currentTimeMillis() - born) / 1000.0;
        int cx = width / 2, cy = height - 18;
        for (int k = 0; k < 4; k++) {
            double r = ((time * 40 + k * 70) % 280);
            int alpha = (int) (120 * (1 - r / 280));
            if (alpha <= 0) continue;
            int color = alpha << 24 | 0x9aa8b6;
            for (int a = 0; a < 180; a++) {
                double ang = a * Math.PI / 90;
                int x = cx + (int) (Math.cos(ang) * r * 1.6), y = cy + (int) (Math.sin(ang) * r * 0.32);
                if (y < horizon || y >= height) continue;
                g.fill(x, y, x + 2, y + 1, color);
            }
        }
    }

    void silhouette(GuiGraphicsExtractor g, int cx, int horizon) {
        int base = horizon + 4, c = 0xe0181b20;
        for (int y = -6; y <= 6; y++) { int w = (int) Math.sqrt(36 - y * y); g.fill(cx - w, base - 64 + y, cx + w, base - 63 + y, c); } // head
        for (int y = 0; y < 30; y++) { int w = 9 + y / 6; g.fill(cx - w, base - 56 + y, cx + w, base - 55 + y, c); }                  // body
        g.fill(cx - 8, base - 26, cx - 2, base, c); g.fill(cx + 2, base - 26, cx + 8, base, c);                                      // legs
        g.fill(cx - 7, base, cx + 7, base + 1, 0x60181b20);                                                                          // reflection
    }

    void title(GuiGraphicsExtractor g, String s) { g.centeredText(font, s, width / 2, 26, INK); }

    /** A centred subtitle that wraps on narrow screens. */
    void sub(GuiGraphicsExtractor g, String s) {
        var lines = font.split(Component.literal(s), Math.max(100, width - 40));
        int y = 40;
        for (var line : lines) { g.centeredText(font, line, width / 2, y, SOFT); y += 10; }
    }

    void text(GuiGraphicsExtractor g, String a, String b, String button) {
        int w = Math.min(320, width - 40), x = (width - w) / 2;
        int y = g.textWithWordWrap(font, Component.literal(a), x, 30, w, INK, false) + 6;
        g.textWithWordWrap(font, Component.literal(b), x, y, w, SOFT, false);
        button(g, -1, -1, button, true);
    }

    // Cards: a row of equal boxes across the middle of the screen.
    int cardW(int n) { return Math.min(130, (width - 40 - (n - 1) * 8) / Math.max(1, n)); }
    int cardX(int n, int i) { int w = cardW(n); return (width - (n * w + (n - 1) * 8)) / 2 + i * (w + 8); }
    int cardY() { return 64; }
    int cardH() { return Math.min(110, height - 120); }

    void cards(GuiGraphicsExtractor g, int mx, int my, List<String> names, List<String> descs, int picked) {
        int n = names.size(), w = cardW(n), h = cardH();
        for (int i = 0; i < n; i++) {
            int x = cardX(n, i), y = cardY();
            boolean hover = mx >= x && mx < x + w && my >= y && my < y + h;
            g.fill(x, y, x + w, y + h, i == picked ? PICK : CARD);
            g.outline(x, y, w, h, i == picked ? GOLD : hover ? SOFT : EDGE);
            g.centeredText(font, names.get(i), x + w / 2, y + 6, i == picked ? GOLD : INK);
            g.textWithWordWrap(font, Component.literal(i < descs.size() ? descs.get(i) : ""), x + 5, y + 20, w - 10, SOFT, false);
        }
    }

    int buttonX() { return width / 2 + 10; }
    int buttonY() { return height - 30; }
    static final int BW = 130, BH = 18;

    void button(GuiGraphicsExtractor g, int mx, int my, String s, boolean enabled) {
        int x = stage == 0 || stage == 4 ? width / 2 - BW / 2 : buttonX(), y = buttonY();
        boolean hover = enabled && mx >= x && mx < x + BW && my >= y && my < y + BH;
        g.fill(x, y, x + BW, y + BH, enabled ? (hover ? 0xffefe3c6 : CARD) : 0xffe9ecef);
        g.outline(x, y, BW, BH, enabled ? GOLD : EDGE);
        g.centeredText(font, s, x + BW / 2, y + 5, enabled ? INK : 0xffaab2ba);
    }

    void smallButton(GuiGraphicsExtractor g, int mx, int my, int x, int y, String s) {
        boolean hover = mx >= x && mx < x + BW && my >= y && my < y + BH;
        g.fill(x, y, x + BW, y + BH, hover ? 0xffe7edf3 : CARD);
        g.outline(x, y, BW, BH, SOFT);
        g.centeredText(font, s, x + BW / 2, y + 5, SOFT);
    }

    // ---- Input ----
    @Override public boolean mouseClicked(MouseButtonEvent e, boolean doubleClick) {
        if (e.button() != InputConstants.MOUSE_BUTTON_LEFT) return super.mouseClicked(e, doubleClick);
        double x = e.x(), y = e.y();
        int bx = stage == 0 || stage == 4 ? width / 2 - BW / 2 : buttonX(), by = buttonY();
        boolean onButton = x >= bx && x < bx + BW && y >= by && y < by + BH;
        switch (stage) {
            case 0, 1 -> { if (onButton) stage++; }
            case 2 -> {
                int n = data.names().size(), pick = card(n, x, y);
                if (pick >= 0) power = pick;
                else if (data.rerollsLeft() > 0 && x >= width / 2 - 140 && x < width / 2 - 140 + BW && y >= by && y < by + BH) {
                    if (!preview) ClientPacketDistributor.sendToServer(new CreationChoice(CreationChoice.REROLL, 0, ""));
                } else if (onButton && power >= 0) stage++;
            }
            case 3 -> {
                int pick = card(Creation.BACKGROUNDS.size(), x, y);
                if (pick >= 0) past = pick; else if (onButton && past >= 0) stage++;
            }
            default -> {
                if (onButton) {
                    if (!preview) { ClientPacketDistributor.sendToServer(new CreationChoice(CreationChoice.CONFIRM, power, Creation.BACKGROUNDS.get(past).id())); confirmedAt = System.currentTimeMillis(); }
                    Minecraft.getInstance().gui.setScreen(null);
                }
            }
        }
        return true;
    }

    int card(int n, double x, double y) {
        for (int i = 0; i < n; i++) { int cx = cardX(n, i); if (x >= cx && x < cx + cardW(n) && y >= cardY() && y < cardY() + cardH()) return i; }
        return -1;
    }

    static long confirmedAt;

    /** Client entry: open the wishes, or refresh them after a reroll. Ignores a stray open just after confirming. */
    static void receive(CreationOpen o) {
        var mc = Minecraft.getInstance();
        if (System.currentTimeMillis() - confirmedAt < 15000) return;
        if (mc.gui.screen() instanceof WhiteRoomScreen w && !w.preview) { w.update(o); return; }
        mc.gui.setScreen(new WhiteRoomScreen(o, false, 0));
    }

    /** Launch-test preview (no messages to the server). */
    public static void preview(int stage, int power, int past) {
        var s = new WhiteRoomScreen(new CreationOpen(List.of("Shove", "Recoil", "Crushing Force"),
            List.of("Shove whatever you look at far away.", "Push yourself away from where you look, fast.", "Press every foe around you into the ground."), 2), true, stage);
        s.power = power; s.past = past;
        Minecraft.getInstance().gui.setScreen(s);
    }
}
