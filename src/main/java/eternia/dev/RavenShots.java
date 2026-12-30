package eternia.dev;

import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.common.NeoForge;

/** Client-only, with -Deternia.ravenshots=true and the smoke world: the quest raven's day, with "Eternia UI step NAME" logged for screenshots. */
public final class RavenShots {
    private RavenShots() {}
    static final boolean ACTIVE = Boolean.getBoolean("eternia.ravenshots");
    private static int t = -1;
    private static boolean asked;
    private static volatile boolean ready;

    public static void install() { NeoForge.EVENT_BUS.addListener(RavenShots::tick); }
    private static void step(String name) { Smoke.LOG.info("Eternia UI step {}", name); }

    private static void tick(ClientTickEvent.Post e) {
        var mc = Minecraft.getInstance();
        if (mc.player == null || mc.level == null || mc.getSingleplayerServer() == null) return;
        if (!asked) { asked = true; mc.getSingleplayerServer().execute(() -> ready = true); }   // after the launch test has had its turn
        if (!ready) return;
        if (t % 10 == 0) { mc.gui.hud.getChat().clearMessages(true); mc.player.setPortalCooldown(0); }
        switch (++t) {
            case 60 -> { mc.gui.setScreen(null); SmokeClient.op(mc, "gamemode creative"); SmokeClient.op(mc, "tp @s 0.5 200 0.5 0 10"); SmokeClient.op(mc, "time set noon"); SmokeClient.op(mc, "weather clear"); }
            case 75 -> { SmokeClient.op(mc, "fill -24 199 -24 24 199 24 minecraft:grass_block"); SmokeClient.op(mc, "tp @s 0.5 200 0.5 0 -8"); SmokeClient.op(mc, "clear @s"); SmokeClient.op(mc, "effect clear @s"); SmokeClient.op(mc, "kill @e[type=!player]"); SmokeClient.op(mc, "raven admin give"); }
            case 135 -> step("raven-coming");
            case 205, 505, 630 -> SmokeClient.op(mc, "kill @e[type=eternia:present]");
            case 210 -> { step("raven-landed"); }
            case 260 -> { mc.options.setCameraType(CameraType.THIRD_PERSON_FRONT); mc.options.fov().set(30); SmokeClient.op(mc, "tp @s 0.5 200 0.5 0 -4"); }
            case 290 -> step("raven-front");
            case 330 -> { mc.options.setCameraType(CameraType.THIRD_PERSON_BACK); }
            case 345 -> step("raven-back");
            case 390 -> { mc.options.fov().set(70); mc.options.setCameraType(CameraType.FIRST_PERSON); mc.options.keyUse.setDown(true); }
            case 392 -> mc.options.keyUse.setDown(false);
            case 420 -> step("raven-page");
            case 460 -> click(mc, 60, 195);
            case 470 -> step("raven-page-tale");
            case 510 -> { mc.gui.setScreen(null); SmokeClient.op(mc, "raven admin finish"); }
            case 526 -> { mc.options.setCameraType(CameraType.THIRD_PERSON_BACK); step("raven-leaving"); }
            case 575 -> { mc.options.setCameraType(CameraType.FIRST_PERSON); mc.options.keyUse.setDown(true); }
            case 577 -> mc.options.keyUse.setDown(false);
            case 600 -> step("raven-page-away");
            case 640 -> { mc.gui.setScreen(null); SmokeClient.op(mc, "raven admin hurry"); }
            case 676 -> step("raven-parcel");
            case 760 -> step("raven-reward");
            case 800 -> mc.stop();
            default -> { }
        }
    }
    private static void click(Minecraft mc, double x, double y) { SmokeClient.click(mc, x, y); }
}
