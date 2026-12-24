package eternia.dev;

import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;

/**
 * Local picture tour of the Dragonkind wings (launch test plus -Deternia.smoke.wings=true). All twelve pairs stand on
 * a stage, then the player wears each flight pose. Every step logs "Eternia UI step NAME", like {@link SmokeClient}.
 */
final class WingShots {
    private WingShots() {}
    static final boolean ACTIVE = Boolean.getBoolean("eternia.smoke.wings");
    private static final String[] ALL = {"inferno", "glacial", "earth", "tempest", "light", "withered", "water", "lightning", "thunder", "acid", "psychic", "poison"};
    private static int ticks, step;
    private static boolean turning, gliding;
    /** Counts down through a held roll, with a picture on the way. */
    private static int roll;

    static void tick(Minecraft mc) {
        if (turning) mc.player.setYRot(mc.player.getYRot() + 3);
        // The server may still be moving the player when the glide starts, so keep asking until it holds.
        if (gliding && ticks % 4 == 0 && !mc.player.isFallFlying()) glide(mc);
        if (roll > 0) {
            mc.options.keyRight.setDown(roll > 20);
            if (roll == 44) shot("roll-" + (mc.options.getCameraType().isFirstPerson() ? "own-eyes" : "edge"));
            if (roll == 40 && mc.options.getCameraType().isFirstPerson()) {
                // Pushing the mouse straight down while tipped over must also swing the heading.
                float yaw = mc.player.getYRot();
                mc.player.turn(0, 40);
                Smoke.LOG.info("Eternia smoke: mouse follows the roll: {}", Math.abs(mc.player.getYRot() - yaw) > .5f);
            }
            if (roll == 36) shot("roll-" + (mc.options.getCameraType().isFirstPerson() ? "own-eyes-over" : "upside-down"));
            if (--roll == 0) shot("roll-" + (mc.options.getCameraType().isFirstPerson() ? "own-eyes-level" : "level"));
        }
        if (++ticks < 400 || ticks % 40 != 0) return;
        switch (step++) {
            case 0 -> {
                mc.gui.setScreen(null);
                SmokeClient.op(mc, "gamemode creative");
                SmokeClient.op(mc, "execute in minecraft:overworld run tp @s 0 200 0 0 6");
            }
            case 1 -> {
                SmokeClient.op(mc, "fill -9 199 -2 9 199 12 minecraft:smooth_stone");
                for (int i = 0; i < ALL.length; i++)
                    SmokeClient.op(mc, String.format(java.util.Locale.ROOT, "summon minecraft:mannequin %.1f %d %d {NoGravity:1b,Rotation:[%df,0f],equipment:{chest:{id:\"eternia_dragonkind:%s_wings\"}}}",
                        (i % 6 - 2.5) * -2.2, i < 6 ? 200 : 202, i < 6 ? 6 : 8, i % 2 == 0 ? 20 : -20, ALL[i]));
            }
            case 2 -> {}
            case 3 -> { mc.gui.hud.toggle(); mc.gui.hud.getChat().clearMessages(true); }
            case 4 -> {}
            case 5 -> { mc.options.setCameraType(CameraType.THIRD_PERSON_FRONT); SmokeClient.op(mc, "tp @s 0 240 0 0 10"); wear(mc, "light"); fly(mc); }
            case 6 -> shot("hover-front");
            case 7 -> { mc.options.setCameraType(CameraType.THIRD_PERSON_BACK); SmokeClient.op(mc, "tp @s 60 500 60 0 45"); wear(mc, "tempest"); gliding = true; }
            case 8 -> { look(mc, 0, 8); turning = true; }
            case 9 -> { shot("glide-turn"); turning = false; }
            case 10 -> { SmokeClient.op(mc, "tp @s 0 300 0 0 -8"); wear(mc, "water"); mc.options.setCameraType(CameraType.THIRD_PERSON_FRONT); gliding = true; }
            case 11 -> shot("glide-front");
            case 12 -> { gliding = false; mc.options.setCameraType(CameraType.THIRD_PERSON_BACK); SmokeClient.op(mc, "tp @s 0 201 0 0 8"); wear(mc, "earth"); mc.options.keyShift.setDown(true); }
            case 13 -> shot("wrap-earth");
            case 14 -> { mc.options.keyShift.setDown(false); SmokeClient.op(mc, "tp @s 0 260 0 0 0"); }
            case 15 -> { SmokeClient.op(mc, "tp @s 60 500 60 0 20"); wear(mc, "inferno"); gliding = true; }
            case 16 -> roll = 50;
            case 17 -> {}
            case 18 -> { SmokeClient.op(mc, "tp @s 60 500 60 0 5"); mc.options.setCameraType(CameraType.FIRST_PERSON); }
            case 19 -> roll = 50;
            case 20 -> {}
            case 21 -> { gliding = false; mc.options.setCameraType(CameraType.THIRD_PERSON_BACK); SmokeClient.op(mc, "tp @s 0 260 0 0 0"); }
            default -> {
                // Every pair spread in a hover: from above, then from below.
                int i = step - 23, pair = i / 4;
                if (pair >= ALL.length) { if (i == 4 * ALL.length) { mc.gui.hud.toggle(); Smoke.LOG.info("Eternia UI step done"); } return; }
                switch (i % 4) {
                    case 0 -> { wear(mc, ALL[pair]); look(mc, 0, 35); fly(mc); }
                    case 1 -> shot("above-" + ALL[pair]);
                    case 2 -> look(mc, 0, -45);
                    default -> shot("below-" + ALL[pair]);
                }
            }
        }
    }

    private static void shot(String name) { Smoke.LOG.info("Eternia UI step {}", name); }
    private static void wear(Minecraft mc, String id) { SmokeClient.op(mc, "item replace entity @s armor.chest with eternia_dragonkind:" + id + "_wings"); }
    private static void look(Minecraft mc, float yaw, float pitch) { mc.player.setYRot(yaw); mc.player.setXRot(pitch); }
    private static void fly(Minecraft mc) { mc.player.getAbilities().flying = true; mc.player.onUpdateAbilities(); }

    /** Starts a glide the way a jump in the air does: on this client and on the server. */
    private static void glide(Minecraft mc) {
        mc.player.getAbilities().flying = false;
        mc.player.onUpdateAbilities();
        var server = mc.getSingleplayerServer(); var id = mc.player.getUUID();
        server.execute(() -> { var p = server.getPlayerList().getPlayer(id); if (p != null) { p.getAbilities().flying = false; p.startFallFlying(); } });
        mc.player.startFallFlying();
    }
}
