package eternia.dev;

import eternia.dragonkind.BreathTest;
import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RenderFrameEvent;

/**
 * Local film of the dragon breaths (launch test plus -Deternia.smoke.breath=fire,ice or =all). For every element a
 * dragon breathes on the player, seen from the side and through the player's eyes. Time runs slowly and numbered
 * pictures are saved as run/screenshots/breath-ELEMENT-VIEW-NNN.png, to be joined into a clip.
 */
@EventBusSubscriber(modid = "eternia", value = Dist.CLIENT)
public final class BreathShots {
    private BreathShots() {}
    private static final String WANTED = System.getProperty("eternia.smoke.breath", "");
    static final boolean ACTIVE = !WANTED.isEmpty();
    private static final String[] CAST = WANTED.equals("all") ? "fire,ice,light,darkness,air,earth,water,lightning,thunder,acid,psychic,poison".split(",") : WANTED.split(",");
    private static final String[] VIEWS = System.getProperty("eternia.smoke.breath.views", "eyes,side").split(",");
    /** Pictures per game tick, and game ticks per second while filming. */
    private static final double RATE = Double.parseDouble(System.getProperty("eternia.smoke.breath.rate", "1"));
    private static final int SPEED = Integer.getInteger("eternia.smoke.breath.speed", 5), STAGE = Integer.getInteger("eternia.smoke.breath.stage", 2);
    private static final String BUILD = System.getProperty("eternia.smoke.breath.build", "reaver");
    private static final int FROM = 6;
    private static int ticks, take = -1, at, frame;
    private static boolean rolling;

    private static void op(Minecraft mc, String c) { SmokeClient.op(mc, c); }
    private static double time(Minecraft mc) { return at + mc.getDeltaTracker().getGameTimeDeltaPartialTick(false); }

    static void tick(Minecraft mc) {
        if (++ticks < 640 || mc.gui.overlay() != null) return;
        if (take < 0) {
            if (ticks % 20 != 0) return;
            if (at++ == 0) {
                mc.gui.setScreen(null);
                mc.getWindow().setWindowed(1280, 720);
                for (String c : new String[]{"gamemode creative", "weather clear", "time set 13000", "gamerule advance_time false", "gamerule spawn_mobs false", "execute in minecraft:overworld run tp @s 0 241 0 0 0"}) op(mc, c);
            } else if (at == 3) op(mc, "fill -20 239 -8 20 239 36 minecraft:grass_block");
            else if (at == 4) { op(mc, "kill @e[type=!player]"); mc.gui.hud.toggle(); take = 0; at = 0; }
            return;
        }
        if (take >= CAST.length * VIEWS.length) { if (at++ == 0) { Smoke.LOG.info("Eternia UI step done"); mc.stop(); } return; }
        String who = CAST[take / VIEWS.length]; boolean eyes = VIEWS[take % VIEWS.length].equals("eyes");
        var server = mc.getSingleplayerServer();
        int now = at++;
        if (now == 0) {
            op(mc, "tick rate 20");
            op(mc, eyes ? "tp @s 0 240 0 0 -8" : "tp @s -14 242 6 -82 -2");
            if (!VIEWS[take % VIEWS.length].startsWith("own")) server.execute(() -> BreathTest.cue(server.overworld(), who, STAGE, BUILD, new Vec3(.5, 240, 17), new Vec3(.5, 241.62, .5)));
        }
        if (!eyes && now >= 4) { mc.player.getAbilities().flying = true; mc.player.onUpdateAbilities(); mc.player.setDeltaMovement(Vec3.ZERO); }
        if (now == 17) Smoke.LOG.info("Eternia smoke: filming {} from {} in {}", who, mc.player.position(), mc.level.dimension().identifier());
        if (now == 18) { op(mc, "tick rate " + SPEED); mc.gui.hud.getChat().clearMessages(true); }
        if (now == 20) { frame = 0; rolling = true; long base = System.nanoTime(); eternia.vfx.ImpactClient.clock = () -> base + (long) (time(mc) * 50_000_000L); }
        boolean own = VIEWS[take % VIEWS.length].startsWith("own");           // the half-dragon's own breath
        if (own && now == 2) { mc.options.setCameraType(VIEWS[take % VIEWS.length].equals("own") ? CameraType.FIRST_PERSON : CameraType.THIRD_PERSON_BACK); op(mc, "tp @s 0 240 0 0 8"); }
        if (own) { if (now == 34) server.execute(() -> eternia.race.Physiology.act(server.getPlayerList().getPlayer(mc.player.getUUID()), "breath")); }
        else if (now >= 20) server.execute(() -> BreathTest.step(server.overworld()));
        if (now == 20 + 60) { rolling = false; take++; at = 0; eternia.vfx.ImpactClient.clock = System::nanoTime; }
    }

    @SubscribeEvent static void frame(RenderFrameEvent.Post e) {
        if (!ACTIVE || !rolling) return;
        var mc = Minecraft.getInstance();
        double t = time(mc) - 21;
        if (t < FROM + frame / RATE) return;
        int n = (int) ((t - FROM) * RATE);
        frame = n + 1;
        Screenshot.grab(mc.gameDirectory, String.format("breath-%s-%s-%03d.png", CAST[take / VIEWS.length], VIEWS[take % VIEWS.length], n), mc.gameRenderer.mainRenderTarget(), 1, m -> {});
    }
}
