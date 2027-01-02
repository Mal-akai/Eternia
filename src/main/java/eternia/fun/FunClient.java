package eternia.fun;

import com.mojang.blaze3d.platform.InputConstants;
import eternia.model.client.GeoRenderer;
import eternia.text.Emphasis;
import java.util.ArrayDeque;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.util.Mth;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.client.event.RegisterGuiLayersEvent;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

/** Client only: the cheers, the coach's key hints, the renderers, and the bounce of the player this client moves. */
final class FunClient {
    private FunClient() {}
    private static final int WOOD = 0xf03a2618, EDGE = 0xff1c110a, BRASS = 0xffbb986c, CREAM = 0xfffff4dc;
    private static final long CHEER = 2200;

    private static final ArrayDeque<Cheer> CHEERS = new ArrayDeque<>();
    /** When the first cheer in the queue was first drawn, 0 while it waits, and when a cheer came in last. */
    private static long cheerAt, cheerCame;
    private static Coach.Hint hint;
    private static long hintAt;

    static void install(IEventBus bus) {
        bus.addListener((EntityRenderersEvent.RegisterRenderers e) -> { e.registerEntityRenderer(Fun.GOLDIE.get(), c -> new GeoRenderer<>(c, .5f)); e.registerEntityRenderer(Fun.PRESENT.get(), c -> new GeoRenderer<>(c, .5f)); });
        bus.addListener((RegisterGuiLayersEvent e) -> e.registerAboveAll(Fun.id("fun"), FunClient::draw));
        NeoForge.EVENT_BUS.addListener((PlayerTickEvent.Post e) -> { if (e.getEntity() instanceof LocalPlayer p && p == Minecraft.getInstance().player) bounce(p); });
    }

    private static void bounce(LocalPlayer p) {
        if (!p.onGround() || p.isShiftKeyDown() || p.isPassenger() || p.isSpectator() || p.getAbilities().flying || !BoingShroom.under(p, .1)) return;
        var v = p.getDeltaMovement();
        p.setDeltaMovement(v.x, BoingShroom.UP, v.z);
        p.setOnGround(false);
    }

    static void cheer(Cheer c) {
        cheerCame = System.currentTimeMillis();
        if (CHEERS.isEmpty()) cheerAt = 0;
        else if (CHEERS.size() > 2) CHEERS.removeLast();   // never a long queue: the newest matters more
        CHEERS.add(c);
    }
    static boolean cheering() { return !CHEERS.isEmpty(); }
    static boolean seen() { return !CHEERS.isEmpty() && cheerAt > 0; }
    static int tip() { return hint == null ? -1 : Minecraft.getInstance().getWindow().getGuiScaledHeight() - 100; }
    static void hint(Coach.Hint h) { hint = h; hintAt = System.currentTimeMillis(); }

    private static void draw(GuiGraphicsExtractor g, DeltaTracker partial) {
        var mc = Minecraft.getInstance();
        if (mc.player == null || mc.gui.hud.isHidden() || mc.getCameraEntity() != mc.player) return;
        long now = System.currentTimeMillis();
        drawCheer(g, mc, now);
        if (hint != null) { if (now - hintAt > hint.ticks() * 50L || eternia.death.DeathClient.state()[0] > 0) hint = null; else drawHint(g, mc, now); }
    }

    /** Clear of the Tao, Mana and Stamina panel, which ends at about 76. */
    private static float cheerY(GuiGraphicsExtractor g) { return Math.max(90, g.guiHeight() * .28f); }

    private static void drawCheer(GuiGraphicsExtractor g, Minecraft mc, long now) {
        if (CHEERS.isEmpty()) return;
        if (cheerAt == 0) {
            // Nobody sees it behind the loading screen of another world, or under the title of a dungeon. Then it waits, but not for ever.
            if (now - cheerCame > 20000) { CHEERS.clear(); return; }
            if (mc.gui.screen() instanceof net.minecraft.client.gui.screens.LevelLoadingScreen || mc.gui.hud.titleTime > 0) return;
            cheerAt = now;
        }
        if (mc.gui.hud.titleTime > 0 && now - cheerCame < 20000) { cheerAt = 0; return; }   // a title came up over it: once more from the start when that is gone
        long age = now - cheerAt, life = CHEERS.size() > 1 ? CHEER / 2 : CHEER;
        if (age > life) { CHEERS.poll(); cheerAt = now; return; }
        var c = CHEERS.peek();
        float in = Math.min(1, age / 220f), out = Mth.clamp((life - age) / 250f, 0, 1);
        // Shoots past full size, then settles.
        float size = 2.6f * (in < 1 ? in * (1.7f - .7f * in) + .25f * Mth.sin(in * Mth.PI) : 1 + .02f * Mth.sin(age / 90f));
        size = Math.min(size, (g.guiWidth() - 20f) / Math.max(1, mc.font.width(c.title())));
        int alpha = Math.max(8, (int) (255 * out)) << 24;
        var pose = g.pose();
        pose.pushMatrix();
        pose.translate(g.guiWidth() / 2f, cheerY(g));
        pose.rotate((1 - in) * -.25f);
        pose.scale(size, size);
        int x = -mc.font.width(c.title()) / 2;
        for (int[] o : new int[][]{{-1, 0}, {1, 0}, {0, -1}, {0, 1}, {1, 1}}) g.text(mc.font, c.title(), x + o[0], -4 + o[1], alpha | 0x2a140c, false);
        g.text(mc.font, c.title(), x, -4, alpha | c.color() & 0xffffff, false);
        pose.popMatrix();
        if (!c.line().isEmpty() && age > 160) g.centeredText(mc.font, Emphasis.CHAT.of(c.line()), g.guiWidth() / 2, (int) cheerY(g) + 18, alpha | 0xffffff);
    }

    private static void drawHint(GuiGraphicsExtractor g, Minecraft mc, long now) {
        long age = now - hintAt;
        var text = Emphasis.CHAT.of(hint.text());
        KeyMapping key = null;
        for (var k : mc.options.keyMappings) if (k.getName().equals(hint.key())) key = k;
        boolean mouse = key != null && key.getKey().getType() == InputConstants.Type.MOUSE && (key.getKey().getValue() == InputConstants.MOUSE_BUTTON_LEFT || key.getKey().getValue() == InputConstants.MOUSE_BUTTON_RIGHT);
        String cap = key == null ? "" : key.getTranslatedKeyMessage().getString().toUpperCase(java.util.Locale.ROOT);
        int kw = key == null ? 0 : mouse ? 16 : Math.max(18, mc.font.width(cap) + 10);
        int w = kw + mc.font.width(text) + (kw > 0 ? 24 : 18), h = 28, x = (g.guiWidth() - w) / 2;
        float slide = Math.min(1, age / 160f);
        int y = g.guiHeight() - 100 + (int) ((1 - slide) * 12);
        g.fill(x - 1, y - 1, x + w + 1, y + h + 1, EDGE);
        g.fill(x, y, x + w, y + h, hint.done() ? 0xf0243a1c : WOOD);
        g.outline(x, y, w, h, BRASS);
        boolean down = age / 350 % 2 == 1;   // the key presses itself
        int kx = x + 8, ky = y + 5 + (down ? 1 : 0);
        if (mouse) {
            boolean right = key.getKey().getValue() == InputConstants.MOUSE_BUTTON_RIGHT;
            g.fill(kx + 2, y + 4, kx + 14, y + 24, EDGE); g.fill(kx + 1, y + 6, kx + 15, y + 22, EDGE);
            g.fill(kx + 3, y + 5, kx + 13, y + 23, 0xffd8ccb0); g.fill(kx + 2, y + 7, kx + 14, y + 21, 0xffd8ccb0);
            g.fill(kx + 2, y + 13, kx + 14, y + 14, EDGE); g.fill(kx + 7, y + 5, kx + 9, y + 13, EDGE);
            int lit = down ? 0xffffa51e : 0xffc4672a;
            if (right) { g.fill(kx + 9, y + 5, kx + 13, y + 13, lit); g.fill(kx + 13, y + 7, kx + 14, y + 13, lit); }
            else { g.fill(kx + 3, y + 5, kx + 7, y + 13, lit); g.fill(kx + 2, y + 7, kx + 3, y + 13, lit); }
        } else if (key != null) {
            g.fill(kx, ky, kx + kw, y + 23, EDGE);
            g.fill(kx + 1, ky + 1, kx + kw - 1, y + 22, 0xff968872);
            g.fill(kx + 1, ky + 1, kx + kw - 1, ky + 14, down ? 0xffffdd63 : 0xfff4ecd4);
            g.text(mc.font, cap, kx + (kw - mc.font.width(cap)) / 2 + 1, ky + 4, 0xff2a1a0e, false);
        }
        g.text(mc.font, text, x + (kw > 0 ? kw + 16 : 9), y + 10, CREAM, true);
    }
}
