package eternia.dev;

import java.util.Locale;
import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.network.protocol.game.ClientboundSetEntityMotionPacket;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.ViewportEvent;
import net.neoforged.neoforge.common.NeoForge;

/**
 * Client-only, with -Deternia.swordshots=true and the smoke world: plays the sword moves with the real keys, measures
 * them and logs "Eternia UI step NAME" for screenshots. Not part of the CI launch test.
 */
public final class SwordShots {
    private SwordShots() {}
    private static int t = -1;
    private static boolean asked;
    private static volatile boolean ready;
    /** Degrees the outside camera is swung round the player. */
    private static float orbit;
    private static Vec3 from = Vec3.ZERO;

    public static void install() {
        NeoForge.EVENT_BUS.addListener(SwordShots::tick);
        NeoForge.EVENT_BUS.addListener((ViewportEvent.ComputeCameraAngles e) -> { if (orbit != 0) e.setYaw(e.getYaw() + orbit); });
    }

    private static void step(String name) { Smoke.LOG.info("Eternia UI step {}", name); }

    /** Third person without the HUD, first person with it (hiding the HUD hides the hands too). */
    private static void view(Minecraft mc, CameraType type) {
        mc.options.setCameraType(type);
        if (mc.gui.hud.isHidden() == type.isFirstPerson()) mc.gui.hud.toggle();
    }

    /** Throws the player east the way a server-side blow does. */
    private static void blow(Minecraft mc) {
        from = mc.player.position();
        var id = mc.player.getUUID(); var server = mc.getSingleplayerServer();
        server.execute(() -> {
            var p = server.getPlayerList().getPlayer(id);
            p.setDeltaMovement(1.2, .4, 0); p.connection.send(new ClientboundSetEntityMotionPacket(p));
        });
    }

    private static void moved(Minecraft mc, String what) {
        Smoke.LOG.info("Eternia smoke: {} moved the player {} blocks", what, String.format(Locale.ROOT, "%.2f", mc.player.position().subtract(from).horizontalDistance()));
    }

    private static void health(Minecraft mc, String what) {
        Smoke.LOG.info("Eternia smoke: {}: health {} of {}, y {}, blade wear {}, stance {}", what, mc.player.getHealth(), mc.player.getMaxHealth(),
            String.format(Locale.ROOT, "%.1f", mc.player.getY()), mc.player.getMainHandItem().getDamageValue(), eternia.combat.Swordplay.stance(mc.player));
    }

    private static void arrow(Minecraft mc) { SmokeClient.op(mc, "summon minecraft:arrow 0.5 251.3 6.5 {Motion:[0.0,0.1,-1.6],damage:2.0d}"); }

    private static void tick(ClientTickEvent.Post e) {
        var mc = Minecraft.getInstance();
        if (mc.player == null || mc.level == null || mc.getSingleplayerServer() == null) return;
        // Wait for the server to finish the launch tests it runs when the player joins.
        if (t < 0 && !asked) { asked = true; mc.getSingleplayerServer().execute(() -> ready = true); }
        if (!ready) return;
        var stab = eternia.combat.SwordplayClient.STAB; var use = mc.options.keyUse;
        switch (++t) {
            case 100 -> {
                mc.gui.setScreen(null);
                SmokeClient.op(mc, "tp @s 0.5 250 0.5 0 5");
                SmokeClient.op(mc, "gamemode creative");
            }
            case 130 -> {
                SmokeClient.op(mc, "fill -8 249 -8 24 249 12 minecraft:smooth_stone");
                SmokeClient.op(mc, "fill -8 250 -6 8 290 -6 minecraft:stone_bricks");
                SmokeClient.op(mc, "item replace entity @s weapon.mainhand with " + System.getProperty("eternia.swordshots.sword", "minecraft:iron_sword"));
                SmokeClient.op(mc, "item replace entity @s weapon.offhand with minecraft:air");
                SmokeClient.op(mc, "gamemode survival"); SmokeClient.op(mc, "effect clear @s"); SmokeClient.op(mc, "tp @s 0.5 250 0.5 0 5");
            }
            // Arrows: one unguarded, then two against the raised blade.
            case 150 -> arrow(mc);
            case 170 -> { health(mc, "arrow, sword lowered"); SmokeClient.op(mc, "effect give @s minecraft:instant_health 1 5"); use.setDown(true); }
            case 180 -> step("guard-first");
            case 210 -> { health(mc, "before the guarded arrow"); arrow(mc); }
            case 235 -> { health(mc, "arrow, sword raised"); view(mc, CameraType.THIRD_PERSON_FRONT); }
            case 245 -> step("guard-front");
            case 255 -> orbit = 65;
            case 260 -> step("guard-side");
            case 285 -> { orbit = 0; use.setDown(false); view(mc, CameraType.FIRST_PERSON); SmokeClient.op(mc, "tp @s 0.5 250 0.5 0 5"); }
            // The same blow without and with the blade in the ground.
            case 300 -> blow(mc);
            case 340 -> { moved(mc, "a blow"); SmokeClient.op(mc, "tp @s 0.5 250 0.5 0 5"); }
            case 350 -> stab.setDown(true);
            case 360 -> blow(mc);
            case 400 -> { moved(mc, "the same blow, stabbed in"); step("ground-first"); }
            case 440 -> view(mc, CameraType.THIRD_PERSON_FRONT);
            case 445 -> step("ground-front");
            case 485 -> view(mc, CameraType.THIRD_PERSON_BACK);
            case 490 -> step("ground-back");
            case 500 -> orbit = 90;
            case 505 -> step("ground-side");
            case 530 -> { orbit = 0; stab.setDown(false); SmokeClient.op(mc, "effect give @s minecraft:instant_health 1 5"); SmokeClient.op(mc, "tp @s 0.5 262 0.5 180 5"); }
            case 570 -> { health(mc, "12-block fall, no blade"); SmokeClient.op(mc, "effect give @s minecraft:instant_health 1 5"); SmokeClient.op(mc, "tp @s 0.5 288 -4.65 180 5"); }
            // The wall: fall freely for a second, then stab.
            case 592 -> { health(mc, "falling beside the wall"); stab.setDown(true); }
            case 612 -> { health(mc, "one second after the stab"); step("wall-back"); }
            case 636 -> orbit = 75;
            case 641 -> step("wall-side");
            case 655 -> { orbit = 0; view(mc, CameraType.FIRST_PERSON); }
            case 657 -> step("wall-first");
            case 850 -> { health(mc, "bottom of the wall"); stab.setDown(false); eternia.codex.Codex.open(eternia.codex.Codex.GUIDE); }
            case 870 -> { for (int i = 0; i < 40; i++) mc.gui.screen().mouseScrolled(200, 120, 0, -1); }
            case 875 -> step("guide");
            case 910 -> step("done");
            default -> {}
        }
    }
}
