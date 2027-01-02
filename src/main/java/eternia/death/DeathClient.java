package eternia.death;

import com.mojang.blaze3d.platform.InputConstants;
import eternia.model.client.GeoRenderer;
import eternia.text.Emphasis;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.DeathScreen;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.client.event.InputEvent;
import net.neoforged.neoforge.client.event.RegisterGuiLayersEvent;
import net.neoforged.neoforge.client.event.RegisterKeyMappingsEvent;
import net.neoforged.neoforge.client.event.ScreenEvent;
import net.neoforged.neoforge.client.network.ClientPacketDistributor;
import net.neoforged.neoforge.common.NeoForge;

/** Client only: the body key, the Soul Run's display, and the comforting line on the death screen. */
public final class DeathClient {
    private DeathClient() {}
    static final KeyMapping KEY = new KeyMapping("key.eternia.body", InputConstants.KEY_O, eternia.codex.Keys.CATEGORY);
    private static DeathNet.Hud run = DeathNet.Hud.OFF;
    /** The zone the player died in, see {@link Zones.Zone}, or {@link DeathNet#NO_BODY}. */
    static int zone = 1;
    private static long started;
    private static Vec3 drift = Vec3.ZERO;
    private static int lights; private static long lit;
    /** Ticks since the server last spoke of the run. It does so every 2, so a long silence means that the run is over. */
    private static int quiet;

    static void install(IEventBus bus) {
        bus.addListener((RegisterKeyMappingsEvent e) -> e.register(KEY));
        bus.addListener((EntityRenderersEvent.RegisterRenderers e) -> e.registerEntityRenderer(Reaper.TYPE.get(), c -> new GeoRenderer<>(c, 0)));
        bus.addListener((RegisterGuiLayersEvent e) -> e.registerAboveAll(Death.id("soul_run"), DeathClient::draw));
        var game = NeoForge.EVENT_BUS;
        game.addListener((ClientPlayerNetworkEvent.LoggingOut e) -> run = DeathNet.Hud.OFF);
        game.addListener((ClientPlayerNetworkEvent.LoggingOut e) -> eternia.folk.client.HouseScreen.leave());
        game.addListener((ClientTickEvent.Pre e) -> {
            var mc = Minecraft.getInstance();
            if (mc.player == null) return;
            if (run.phase() > 0 && !mc.isPaused() && ++quiet > 60) run = DeathNet.Hud.OFF;
            if (run.phase() > 0 && mc.player.isSpectator()) steer(mc);
            while (KEY.consumeClick()) if (mc.gui.screen() == null) ClientPacketDistributor.sendToServer(new DeathNet.Act(DeathNet.ASK, 0));
            // A ghost has no use for the spectator's menu, which would let them visit other players.
            if (run.phase() > 0) for (var k : mc.options.keyHotbarSlots) while (k.consumeClick()) { }
        });
        game.addListener((InputEvent.MouseScrollingEvent e) -> { if (run.phase() > 0 && Minecraft.getInstance().gui.screen() == null) e.setCanceled(true); });
        game.addListener((ScreenEvent.Render.Post e) -> {
            if (!(e.getScreen() instanceof DeathScreen s)) return;
            var font = Minecraft.getInstance().font;
            e.getGuiGraphics().centeredText(font, Emphasis.CHAT.of(zone == DeathNet.GAVE_UP ? "{-You left a fight.} They could loot you. {+Soulbound things stay yours.}" : zone == DeathNet.NO_BODY ? "{+You lost nothing.}" : zone == 0 ? "{+Safe zone! You lost nothing.}" : zone == 2 ? "{-Dead zone!} **Wait here:** {+a friend can revive you.}" : byPlayer(s) ? "**They can loot your body!** {+Soulbound things stay yours.}" : "**Your stuff is safe!** It waits in your body. {+You can get it back.}"), s.width / 2, s.height / 4 + 122, 0xffffffff);
        });
    }

    /** Whether the line on the death screen names another player as the one who did it. */
    private static boolean byPlayer(DeathScreen s) {
        var mc = Minecraft.getInstance();
        if (mc.getConnection() == null || mc.player == null || s.causeOfDeath == null || !(s.causeOfDeath.getContents() instanceof net.minecraft.network.chat.contents.TranslatableContents t)) return false;
        for (int i = 1; i < t.getArgs().length; i++) if (t.getArgs()[i] instanceof net.minecraft.network.chat.Component c)
            for (var o : mc.getConnection().getOnlinePlayers()) if (!o.getProfile().id().equals(mc.player.getUUID()) && c.getString().equals(o.getProfile().name())) return true;
        return false;
    }

    /** For the launch script: phase and lights of the run, blocks to the Reaper and to the body, and a press on a button of the open screen. */
    public static float[] state() { return new float[]{run.phase(), run.lights(), run.reaper(), run.body()}; }
    public static void press(int button) { if (Minecraft.getInstance().gui.screen() instanceof BodyScreen s) s.press(button); }

    /** A ghost flies to where it looks. The spectator's own flight keeps level and needs two more keys for up and down. */
    private static void steer(Minecraft mc) {
        var p = mc.player;
        var o = mc.options;
        boolean still = run.phase() == 1 || mc.gui.screen() != null;
        double ahead = still ? 0 : (o.keyUp.isDown() ? 1 : 0) - (o.keyDown.isDown() ? 1 : 0), aside = still ? 0 : (o.keyLeft.isDown() ? 1 : 0) - (o.keyRight.isDown() ? 1 : 0), up = still ? 0 : (o.keyJump.isDown() ? 1 : 0) - (o.keyShift.isDown() ? 1 : 0);
        double yaw = Math.toRadians(p.getYRot());
        var to = p.getLookAngle().scale(ahead).add(Math.cos(yaw) * aside, up, Math.sin(yaw) * aside);
        double speed = (run.phase() == 2 && (o.keySprint.isDown() || p.isSprinting()) ? SoulRun.DASH : SoulRun.GLIDE) / 20;
        drift = drift.lerp(to.lengthSqr() < .01 ? Vec3.ZERO : to.normalize().scale(speed), .4);
        p.setDeltaMovement(drift);
    }

    static void hud(DeathNet.Hud h) {
        if (run.phase() == 0 && h.phase() > 0) { started = System.currentTimeMillis(); lights = 0; drift = Vec3.ZERO; }
        if (h.lights() > lights) lit = System.currentTimeMillis();
        lights = h.lights();
        run = h; quiet = 0;
    }

    private static void draw(GuiGraphicsExtractor g, DeltaTracker partial) {
        var mc = Minecraft.getInstance();
        if (run.phase() == 0 || mc.player == null || !mc.player.isSpectator() || mc.gui.hud.isHidden()) return;
        int w = g.guiWidth(), h = g.guiHeight();
        long now = System.currentTimeMillis();
        // The world seen from the other side: cold, darker at the edges, red when the Reaper is close.
        float near = run.phase() == 2 ? Mth.clamp(1 - (run.reaper() - 3) / 14f, 0, 1) : 0;
        int rgb = near > 0 ? 0xa01020 : 0x0a3050, edge = (int) (90 + near * 110 * (.75f + .25f * Mth.sin(now / 110f)));
        g.fill(0, 0, w, h, 0x18204060);
        for (int i = 0; i < 6; i++) {
            int a = edge * (6 - i) / 14 << 24 | rgb, o = i * 7;
            g.fill(o, o, w - o, o + 7, a); g.fill(o, h - o - 7, w - o, h - o, a);
            g.fill(o, o + 7, o + 7, h - o - 7, a); g.fill(w - o - 7, o + 7, w - o, h - o - 7, a);
        }
        if (run.phase() == 3) {
            if (mc.gui.screen() == null) { var t = Emphasis.CHAT.of("Press **" + KEY.getTranslatedKeyMessage().getString().toUpperCase(java.util.Locale.ROOT) + "** to choose where to {+wake up}"); g.centeredText(mc.font, t, w / 2, h - 60, 0xffffffff); }
            return;
        }
        if (run.phase() == 1) {
            float beat = 1 - (now - started) % 1000 / 1000f;
            var pose = g.pose();
            pose.pushMatrix(); pose.translate(w / 2f, h * .5f + 14); pose.scale(3 + beat, 3 + beat);
            g.centeredText(mc.font, "" + Math.max(1, run.count()), 0, 0, 0xff9ef4ff);
            pose.popMatrix();
        }
        // One bar tells it all: the Reaper on the left, you, and your body on the right.
        int bw = Math.min(260, w - 60), x = (w - bw) / 2, y = h - 46;
        g.fill(x - 2, y - 2, x + bw + 2, y + 10, 0xd0060a14);
        float span = SoulRun.LENGTH + 40f, me = 1 - Mth.clamp(run.body() / span, 0, 1), him = Mth.clamp(me - run.reaper() / span, 0, 1);
        int mx = x + (int) (bw * me), rx = x + (int) (bw * him);
        g.fill(x, y, rx, y + 8, 0xff5a1020); g.fill(rx, y, mx, y + 8, 0xff1e5a70);
        g.fill(rx - 2, y - 3, rx + 2, y + 11, 0xffff4a4a); g.fill(mx - 2, y - 3, mx + 2, y + 11, 0xff9ef4ff); g.fill(x + bw - 3, y - 3, x + bw, y + 11, 0xffffdd63);
        g.centeredText(mc.font, "You", mx, y - 13, 0xff9ef4ff);
        if (mx - rx > 34) g.centeredText(mc.font, "Reaper", Math.max(rx, x + 10), y - 13, 0xffff7a6b);
        if (x + bw - mx > 34) g.centeredText(mc.font, "Body", x + bw - 4, y - 13, 0xffffdd63);
        String left = (int) run.body() + " blocks";
        g.text(mc.font, left, x + bw - mc.font.width(left), y + 14, 0xffffdd63, true);
        String got = "Lights " + run.lights() + "/" + SoulRun.LIGHTS;
        g.text(mc.font, got, x, y + 14, now - lit < 300 ? 0xffffffff : 0xff9ef4ff, true);
        if (run.phase() == 2 && now / 400 % 2 == 0 && near > .55f) g.centeredText(mc.font, Emphasis.CHAT.of("{-FASTER!} Hold **" + mc.options.keySprint.getTranslatedKeyMessage().getString() + "**"), w / 2, y - 28, 0xffffffff);
    }
}
