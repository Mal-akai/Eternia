package eternia.dev;

import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;

/**
 * Local picture tour of the Dragonkind wings (launch test plus -Deternia.smoke.wings=true). All twelve pairs stand on
 * a stage, then the player wears each flight pose. Every step logs "Eternia UI step NAME", like {@link SmokeClient}.
 */
final class WingShots {
    private WingShots() {}
    static final boolean ACTIVE = Boolean.getBoolean("eternia.smoke.wings"), TAILS = Boolean.getBoolean("eternia.smoke.tails"),
        PLATES = Boolean.getBoolean("eternia.smoke.plates"), SUITS = Boolean.getBoolean("eternia.smoke.suits"), AURAS = Boolean.getBoolean("eternia.smoke.auras");
    private static final String[] ALL = {"inferno", "glacial", "earth", "tempest", "light", "withered", "water", "lightning", "thunder", "acid", "psychic", "poison"};
    private static int ticks, step;
    private static boolean turning, gliding;
    /** Turns the body away from the camera, for side views. */
    private static float turn;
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
        if (turn != 0) mc.player.yBodyRot = mc.player.yBodyRotO = mc.player.getYRot() + turn;
        if (AURAS) { if (++ticks >= 400) auras(mc, ticks - 400); return; }
        if (++ticks < 400 || ticks % 40 != 0) return;
        if (SUITS) { suits(mc, step++); return; }
        if (PLATES) { plates(mc, step++); return; }
        if (TAILS) { tails(mc, step++); return; }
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

    /** Only with -Deternia.smoke.suits=true as well: all twelve from the front, the back and in the dark, then each pair spread. */
    private static void suits(Minecraft mc, int step) {
        switch (step) {
            case 0 -> {
                mc.gui.setScreen(null);
                for (String line : new String[]{"gamemode creative", "time set noon", "weather clear", "execute in minecraft:overworld run tp @s 0 200.6 0 0 2", "fill -9 199 -9 9 199 12 minecraft:smooth_stone"})
                    SmokeClient.op(mc, line);
            }
            case 1 -> { mc.gui.hud.toggle(); SmokeClient.op(mc, "tp @s 0 200.6 0 0 2"); fly(mc); stand(mc, 160, 200); }
            case 3 -> mc.gui.hud.getChat().clearMessages(true);
            case 4 -> shot("suits-front");
            case 5 -> { SmokeClient.op(mc, "kill @e[type=minecraft:mannequin]"); stand(mc, 30, -30); }
            case 7 -> shot("suits-back");
            case 8 -> { SmokeClient.op(mc, "kill @e[type=minecraft:mannequin]"); stand(mc, 160, 200); SmokeClient.op(mc, "time set midnight"); }
            case 11 -> shot("suits-dark");
            case 12 -> { SmokeClient.op(mc, "kill @e[type=minecraft:mannequin]"); SmokeClient.op(mc, "time set noon"); mc.options.setCameraType(CameraType.THIRD_PERSON_BACK); SmokeClient.op(mc, "tp @s 60 700 60 0 10"); wear(mc, ALL[0]); gliding = true; }
            // Air braking rears the wearer up, which shows the whole wing.
            case 14 -> mc.options.keyDown.setDown(true);
            case 40 -> { mc.options.keyDown.setDown(false); gliding = false; SmokeClient.op(mc, "tp @s 0 240 0 0 0"); mc.options.setCameraType(CameraType.THIRD_PERSON_FRONT); wear(mc, "light"); mc.options.keyShift.setDown(true); }
            case 42 -> shot("wrap-light");
            case 43 -> { mc.options.keyShift.setDown(false); mc.options.setCameraType(CameraType.THIRD_PERSON_BACK); SmokeClient.op(mc, "tp @s 60 500 60 0 25"); gliding = true; }
            case 46 -> shot("glide-light");
            case 47 -> { gliding = false; mc.gui.hud.toggle(); Smoke.LOG.info("Eternia UI step done"); }
            default -> {
                int at = step - 16;
                if (at < 0 || at >= 2 * ALL.length) return;
                if (at % 2 == 0) shot("spread-" + ALL[at / 2]);
                else if (at / 2 + 1 < ALL.length) wear(mc, ALL[at / 2 + 1]);
            }
        }
    }

    /** Only with -Deternia.smoke.auras=true as well: the light and psychic powers, slowed down so each moment can be caught. */
    private static void auras(Minecraft mc, int at) {
        switch (at) {
            case 0 -> {
                mc.gui.setScreen(null);
                for (String line : new String[]{"gamemode creative", "time set 13500", "weather clear", "execute in minecraft:overworld run tp @s 0 200 0 0 18", "fill -20 199 -20 20 199 20 minecraft:grass_block"})
                    SmokeClient.op(mc, line);
                mc.options.setCameraType(CameraType.THIRD_PERSON_BACK);
            }
            case 40 -> { mc.gui.hud.toggle(); SmokeClient.op(mc, "tp @s 0 200 0 0 18"); wear(mc, "light");
                for (String pet : new String[]{"cow ~-3 ~ ~4", "sheep ~3 ~ ~5", "wolf ~1 ~ ~7"}) SmokeClient.op(mc, "execute at @s run summon " + pet + " {NoAI:1b,Health:1f}"); }
            case 80 -> { mc.gui.hud.getChat().clearMessages(true); SmokeClient.op(mc, "tick rate 4"); mc.options.keyShift.setDown(true); }
            case 87 -> shot("light-1");
            case 92 -> shot("light-2");
            case 98 -> { shot("light-3"); mc.options.keyShift.setDown(false); }
            case 100 -> SmokeClient.op(mc, "tick rate 20");
            case 110 -> { SmokeClient.op(mc, "kill @e[type=!player,distance=..60]"); wear(mc, "psychic"); }
            case 130 -> { for (String foe : new String[]{"husk ~-3 ~ ~5", "husk ~3 ~ ~4", "ravager ~0 ~ ~9"}) SmokeClient.op(mc, "execute at @s run summon " + foe + " {NoAI:1b,Invulnerable:1b}"); }
            case 160 -> { mc.gui.hud.getChat().clearMessages(true); SmokeClient.op(mc, "tick rate 4"); mc.options.keyShift.setDown(true); }
            case 172 -> shot("psychic-1");
            case 177 -> shot("psychic-2");
            case 182 -> shot("psychic-3");
            case 188 -> { shot("psychic-4"); mc.options.keyShift.setDown(false); }
            case 190 -> SmokeClient.op(mc, "tick rate 20");
            case 200 -> { mc.gui.hud.toggle(); Smoke.LOG.info("Eternia UI step done"); }
            default -> {}
        }
    }

    /** Two rows of six, turned one way on the left and the other way on the right. */
    private static void stand(Minecraft mc, int left, int right) {
        for (int i = 0; i < ALL.length; i++)
            SmokeClient.op(mc, String.format(java.util.Locale.ROOT, "summon minecraft:mannequin %.1f %.1f 5 {NoGravity:1b,Rotation:[%df,0f],equipment:{chest:{id:\"eternia_dragonkind:%s_wings\"}}}",
                (i % 6 - 2.5) * -1.9, i < 6 ? 200 : 202.3, i % 6 < 3 ? left : right, ALL[i]));
    }

    /** Only with -Deternia.smoke.plates=true as well: all twelve, then the fire set close up on the ground and in the air. */
    private static void plates(Minecraft mc, int step) {
        switch (step) {
            case 0 -> {
                mc.gui.setScreen(null);
                SmokeClient.op(mc, "gamemode creative");
                SmokeClient.op(mc, "time set noon");
                SmokeClient.op(mc, "weather clear");
                SmokeClient.op(mc, "execute in minecraft:overworld run tp @s 0 200 0 0 4");
                SmokeClient.op(mc, "fill -9 199 -9 9 199 12 minecraft:smooth_stone");
            }
            case 1 -> {
                mc.gui.hud.toggle();
                SmokeClient.op(mc, "tp @s 0 200.6 0 0 2");
                fly(mc);
                for (int i = 0; i < ALL.length; i++)
                    SmokeClient.op(mc, String.format(java.util.Locale.ROOT, "summon minecraft:mannequin %.1f %.1f 5 {NoGravity:1b,Rotation:[%df,0f],equipment:{chest:{id:\"eternia_dragonkind:%s_wings\"}}}",
                        (i % 6 - 2.5) * -1.9, i < 6 ? 200 : 202.3, i % 6 < 3 ? 155 : 205, ALL[i]));
            }
            case 4 -> mc.gui.hud.getChat().clearMessages(true);
            case 5 -> shot("plates-all");
            case 6 -> { SmokeClient.op(mc, "kill @e[type=minecraft:mannequin]"); SmokeClient.op(mc, "tp @s 0 200 0 0 4"); }
            case 7 -> {
                int[] facing = {180, 145, 90, 20};
                for (int i = 0; i < facing.length; i++)
                    SmokeClient.op(mc, String.format(java.util.Locale.ROOT, "summon minecraft:mannequin %.1f 200 4 {NoGravity:1b,Rotation:[%df,0f],equipment:{chest:{id:\"eternia_dragonkind:inferno_wings\"}}}",
                        (i - 1.5) * -1.9, facing[i]));
            }
            case 13 -> shot("plates-turn");
            case 14 -> { SmokeClient.op(mc, "kill @e[type=minecraft:mannequin]"); mc.options.setCameraType(CameraType.THIRD_PERSON_FRONT); wear(mc, "inferno"); turn = 25; }
            case 16 -> shot("plates-front");
            case 17 -> mc.options.keyShift.setDown(true);
            case 19 -> shot("plates-wrap");
            case 20 -> { mc.options.keyShift.setDown(false); SmokeClient.op(mc, "tp @s 0 240 0 0 0"); }
            case 21 -> { SmokeClient.op(mc, "tp @s 0 240 0 0 0"); fly(mc); }
            case 22 -> shot("plates-hover");
            case 23 -> { turn = 0; SmokeClient.op(mc, "tp @s 60 500 60 0 5"); gliding = true; }
            case 25 -> shot("plates-glide");
            case 26 -> { gliding = false; SmokeClient.op(mc, "tp @s 0 200 0 0 4"); mc.options.setCameraType(CameraType.THIRD_PERSON_FRONT); turn = 25;
                server(mc, p -> {
                    var d = eternia.artisans.PlayerPoints.journal(p);
                    d.putBoolean("created", true); d.putString("race", "dragon");
                    eternia.artisans.PlayerPoints.save(p);
                    eternia.race.Physiology.grant(p);
                });
                SmokeClient.op(mc, "item replace entity @s armor.legs with minecraft:diamond_leggings"); }
            case 29 -> shot("plates-half-dragon");
            case 30 -> { mc.gui.hud.toggle(); Smoke.LOG.info("Eternia UI step done"); }
            default -> {}
        }
    }

    /** Only with -Deternia.smoke.tails=true as well: the tails, and a half-dragon wearing a set. */
    private static void tails(Minecraft mc, int step) {
        switch (step) {
            case 0 -> {
                mc.gui.setScreen(null);
                SmokeClient.op(mc, "gamemode creative");
                SmokeClient.op(mc, "execute in minecraft:overworld run tp @s 0 201 -1 0 6");
                SmokeClient.op(mc, "fill -12 199 -9 12 199 12 minecraft:smooth_stone");
            }
            case 1 -> {
                for (int i = 0; i < ALL.length; i++)
                    SmokeClient.op(mc, String.format(java.util.Locale.ROOT, "summon minecraft:mannequin %.1f %d %d {NoGravity:1b,Rotation:[50f,0f],equipment:{chest:{id:\"eternia_dragonkind:%s_wings\"}}}",
                        (i % 6 - 2.5) * -3.1, i < 6 ? 200 : 203, 8, ALL[i]));
                mc.gui.hud.toggle();
            }
            case 3 -> mc.gui.hud.getChat().clearMessages(true);
            case 5 -> shot("tails-all");
            case 6 -> { SmokeClient.op(mc, "kill @e[type=minecraft:mannequin]"); mc.options.setCameraType(CameraType.THIRD_PERSON_BACK); SmokeClient.op(mc, "tp @s 0 200 0 0 8"); wear(mc, "inferno"); turn = 70; }
            case 8 -> shot("stand-side");
            case 9 -> { turn = 35; mc.options.keyShift.setDown(true); }
            case 11 -> shot("wrap");
            case 12 -> { mc.options.keyShift.setDown(false); SmokeClient.op(mc, "tp @s 0 240 0 0 10"); wear(mc, "glacial"); fly(mc); turn = 60; }
            case 13 -> { SmokeClient.op(mc, "tp @s 0 240 0 0 10"); fly(mc); }
            case 14 -> shot("hover-side");
            case 15 -> { turn = 0; SmokeClient.op(mc, "tp @s 60 500 60 0 25"); wear(mc, "earth"); gliding = true; }
            case 17 -> shot("glide-behind");
            case 18 -> { SmokeClient.op(mc, "tp @s 60 500 60 0 8"); turning = true; }
            case 20 -> shot("glide-turn");
            case 21 -> { turning = false; SmokeClient.op(mc, "tp @s 60 500 60 0 10"); wear(mc, "inferno"); }
            case 22 -> roll = 50;
            case 24 -> { gliding = false; SmokeClient.op(mc, "tp @s 0 200 0 0 8"); turn = 50;
                server(mc, p -> {
                    var d = eternia.artisans.PlayerPoints.journal(p);
                    d.putBoolean("created", true); d.putString("race", "dragon");
                    eternia.artisans.PlayerPoints.save(p);
                    eternia.race.Physiology.grant(p);
                });
                wear(mc, "inferno"); }
            case 27 -> shot("half-dragon-in-set");
            case 28 -> SmokeClient.op(mc, "item replace entity @s armor.chest with minecraft:elytra");
            case 30 -> shot("half-dragon-elytra");
            case 31 -> SmokeClient.op(mc, "item replace entity @s armor.chest with minecraft:air");
            case 33 -> shot("half-dragon-own");
            case 35 -> { mc.gui.hud.toggle(); Smoke.LOG.info("Eternia UI step done"); }
            default -> {}
        }
    }

    private static void server(Minecraft mc, java.util.function.Consumer<net.minecraft.server.level.ServerPlayer> work) {
        var server = mc.getSingleplayerServer(); var id = mc.player.getUUID();
        server.execute(() -> { var p = server.getPlayerList().getPlayer(id); if (p != null) work.accept(p); });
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
