package eternia.dev;

import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.common.NeoForge;

/**
 * Client-only, with -Deternia.deathshots=true and the smoke world: dies 5,000 blocks from home, respawns with the real
 * buttons and flies the Soul Run with the real movement keys. Logs "Eternia UI step NAME" for screenshots.
 * With -Deternia.deathshots.reaper=true it stops on the way to look the Reaper in the face.
 */
public final class DeathShots {
    private DeathShots() {}
    private static int t = -1, flown;
    private static boolean flying, sloppy, asked, seen = !Boolean.getBoolean("eternia.deathshots.reaper");
    private static volatile boolean ready;

    public static void install() { NeoForge.EVENT_BUS.addListener(DeathShots::tick); }
    private static void step(String name) { Smoke.LOG.info("Eternia UI step {}", name); }
    private static void press(Minecraft mc, int code) { long w = mc.getWindow().handle(); mc.keyboardHandler.keyPress(w, 1, new KeyEvent(code, 0, 0)); mc.keyboardHandler.keyPress(w, 0, new KeyEvent(code, 0, 0)); }

    private static void tick(ClientTickEvent.Post e) {
        var mc = Minecraft.getInstance();
        if (mc.player == null || mc.level == null || mc.getSingleplayerServer() == null) return;
        if (!asked) { asked = true; mc.getSingleplayerServer().execute(() -> ready = true); }   // after the launch test has had its turn
        if (!ready) return;
        if (flying) fly(mc);
        t++;
        switch (t) {
            case 60 -> { mc.gui.setScreen(null); SmokeClient.op(mc, "gamemode creative"); SmokeClient.op(mc, "time set noon"); SmokeClient.op(mc, "weather clear"); SmokeClient.op(mc, "spawnpoint @s ~ ~ ~"); SmokeClient.op(mc, "clear @s"); SmokeClient.op(mc, "body admin calm"); SmokeClient.op(mc, "effect clear @s"); SmokeClient.op(mc, "fun tips off"); }
            case 70 -> SmokeClient.op(mc, "tp @s 5000 200 0");
            case 130 -> SmokeClient.op(mc, "execute positioned 5000 0 0 positioned over motion_blocking_no_leaves run tp @s ~ ~ ~ 30 10");
            case 160 -> {
                for (String s : new String[]{"armor.chest with minecraft:diamond_chestplate", "armor.legs with minecraft:iron_leggings", "armor.head with minecraft:golden_helmet", "weapon.offhand with minecraft:shield", "hotbar.0 with minecraft:diamond_sword", "hotbar.1 with minecraft:bow", "inventory.3 with minecraft:bread 31", "inventory.4 with minecraft:emerald 12", "inventory.5 with minecraft:oak_log 64"})
                    SmokeClient.op(mc, "item replace entity @s " + s);
                SmokeClient.op(mc, "gamemode survival");
            }
            case 170 -> mc.gui.hud.getChat().clearMessages(true);
            case 180 -> SmokeClient.op(mc, "damage @s 1000 minecraft:fall");
            case 205 -> step("died");
            case 225 -> mc.player.respawn();
            case 228 -> SmokeClient.op(mc, "effect give @s resistance 600 4 true");   // the smoke world's dragon waits at spawn
            case 300 -> step("screen");
            case 320 -> { if (mc.gui.screen() != null) eternia.death.DeathClient.press(0); else Smoke.LOG.info("Eternia smoke: no body screen"); }
            case 350 -> step("ready");
            case 351 -> { flying = true; flown = 0; }
            case 1200 -> { SmokeClient.op(mc, "spawnpoint @s ~ ~ ~"); SmokeClient.op(mc, "execute positioned ~ ~ ~ run body admin far"); }
            case 1240 -> { step("second-screen"); }
            case 1250 -> { if (mc.gui.screen() != null) eternia.death.DeathClient.press(0); sloppy = true; }
            case 1282 -> { flying = true; flown = 0; }
            case 1900 -> { step("end"); mc.stop(); }
            default -> { }
        }
    }

    /** Aims at the next light and holds the forward key, as a player would. The second time it flies straight for the body. */
    private static void fly(Minecraft mc) {
        var h = eternia.death.DeathClient.state();
        if (h[0] == 0 && flown == 0) return;   // the land there is still loading
        if (h[0] == 0 || h[0] == 3) {
            mc.options.keyUp.setDown(false); mc.options.keySprint.setDown(false); flying = false;
            Smoke.LOG.info("Eternia smoke: soul run {} after {} ticks with {} lights", h[0] == 3 ? "won" : "lost", flown, (int) h[1]);
            if (h[0] == 3) t = Math.max(t, 1000 - 60); else t = Math.max(t, 1700);
            wait = 0; NeoForge.EVENT_BUS.addListener(DeathShots::after);
            return;
        }
        if (h[0] == 1) return;
        flown++;
        if (flown % 10 == 0) Smoke.LOG.info("Eternia smoke: soul run at {}: lights {}, Reaper {}, body {}, speed {}", flown, (int) h[1], (int) h[2], (int) h[3], String.format("%.1f", mc.player.position().subtract(last).length() * 2));
        if (flown % 10 == 0) last = mc.player.position();
        if (flown == 20) step("light");
        if (flown == 70) step("flying");
        if (flown >= 90 && !seen) {
            var p = mc.getSingleplayerServer().getPlayerList().getPlayers().get(0);
            mc.options.keyUp.setDown(false); mc.options.keySprint.setDown(false);
            look(mc, eternia.death.SoulRun.behind(p));
            double gap = eternia.death.SoulRun.behind(p).distanceTo(mc.player.getEyePosition());
            if (gap < 5.5) { step("reaper"); seen = true; }
            return;
        }
        look(mc, eternia.death.SoulRun.next(mc.getSingleplayerServer().getPlayerList().getPlayers().get(0), !sloppy));
        mc.options.keyUp.setDown(true); mc.options.keySprint.setDown(sloppy);
    }
    private static int wait;
    private static Vec3 last = Vec3.ZERO;
    private static void after(ClientTickEvent.Post e) {
        var mc = Minecraft.getInstance();
        if (sloppy || mc.player == null) { if (++wait == 25 && sloppy) step("caught"); return; }
        switch (++wait) {
            case 5 -> mc.gui.setScreen(null);
            case 10 -> { var p = mc.getSingleplayerServer().getPlayerList().getPlayers().get(0); var at = eternia.death.SoulRun.next(p, false); SmokeClient.op(mc, String.format(java.util.Locale.ROOT, "tp @s %.2f %.2f %.2f", at.x + 2, at.y + .8, at.z + 2)); }
            case 24 -> { var p = mc.getSingleplayerServer().getPlayerList().getPlayers().get(0); look(mc, eternia.death.SoulRun.next(p, false)); }
            case 30 -> step("body");
            case 36 -> step("body2");
            case 40 -> press(mc, InputConstants.KEY_O);
            case 60 -> step("choose");
            case 70 -> eternia.death.DeathClient.press(0);
            case 90 -> step("back");
            case 95 -> { mc.options.setCameraType(CameraType.THIRD_PERSON_BACK); }
            case 110 -> step("standing");
            case 120 -> { mc.options.setCameraType(CameraType.FIRST_PERSON); Smoke.LOG.info("Eternia smoke: at {} with {} in hand, chest {}", mc.player.position(), mc.player.getMainHandItem(), mc.player.getItemBySlot(net.minecraft.world.entity.EquipmentSlot.CHEST)); t = Math.max(t, 1199); }
            default -> { }
        }
    }
    private static void look(Minecraft mc, Vec3 at) {
        Vec3 off = at.subtract(mc.player.getEyePosition());
        mc.player.setYRot((float) Math.toDegrees(Math.atan2(-off.x, off.z)));
        mc.player.setXRot((float) -Math.toDegrees(Math.atan2(off.y, Math.hypot(off.x, off.z))));
    }
}
