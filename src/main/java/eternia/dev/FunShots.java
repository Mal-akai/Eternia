package eternia.dev;

import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.common.NeoForge;

/** Client-only, with -Deternia.funshots=true and the smoke world: plays through the instant fun with the real keys and logs "Eternia UI step NAME" for screenshots. */
public final class FunShots {
    private FunShots() {}
    private static int t = -1;
    private static boolean asked;
    private static volatile boolean ready;
    private static double highest;

    public static void install() { NeoForge.EVENT_BUS.addListener(FunShots::tick); }
    private static void step(String name) { Smoke.LOG.info("Eternia UI step {}", name); }
    private static void hold(Minecraft mc, String item) { SmokeClient.op(mc, "item replace entity @s weapon.mainhand with " + item); }

    private static void tick(ClientTickEvent.Post e) {
        var mc = Minecraft.getInstance();
        if (mc.player == null || mc.level == null || mc.getSingleplayerServer() == null) return;
        if (t < 0 && !asked) { asked = true; mc.getSingleplayerServer().execute(() -> ready = true); }
        if (!ready) return;
        if (t > 700 && t < 900) highest = Math.max(highest, mc.player.getY());
        if (t == 130) t = Integer.getInteger("eternia.funshots.from", 130);   // the stage stands: skip to one part of the script
        switch (++t) {
            case 100 -> { mc.gui.setScreen(null); SmokeClient.op(mc, "tp @s 0.5 200 0.5 0 10"); SmokeClient.op(mc, "gamemode creative"); SmokeClient.op(mc, "kill @e[type=!player]"); }
            case 120 -> { SmokeClient.op(mc, "fill -24 199 -24 24 199 24 minecraft:grass_block"); SmokeClient.op(mc, "tp @s 0.5 200 0.5 0 5"); SmokeClient.op(mc, "clear @s"); SmokeClient.op(mc, "gamemode survival"); SmokeClient.op(mc, "effect clear @s"); SmokeClient.op(mc, "weather clear"); SmokeClient.op(mc, "time set noon"); }
            case 140 -> SmokeClient.op(mc, "fun call first_present");
            case 160 -> step("present-falling");
            case 240 -> step("present-low");
            case 300 -> SmokeClient.op(mc, "execute as @e[type=eternia:present,limit=1] at @s run tp " + mc.player.getName().getString() + " ~ ~ ~-2.5 0 0");
            case 310 -> step("present-near");
            case 330 -> mc.options.keyUp.setDown(true);
            case 345 -> { mc.options.keyUp.setDown(false); step("present-pop"); }
            case 420 -> { SmokeClient.op(mc, "kill @e[type=item]"); SmokeClient.op(mc, "tp @s 0.5 200 0.5 0 5"); SmokeClient.op(mc, "clear @s"); SmokeClient.op(mc, "fun call goldie"); hold(mc, "minecraft:iron_sword"); }
            case 432 -> step("goldie-arrives");
            case 460 -> SmokeClient.op(mc, "tp @s ~ ~ ~ facing entity @e[type=eternia:goldie,limit=1]");
            case 464 -> step("goldie");
            case 470, 610, 940 -> SmokeClient.op(mc, "kill @e[type=eternia:present]");
            case 480, 492, 504, 516, 528, 540, 552 -> SmokeClient.op(mc, "damage @e[type=eternia:goldie,limit=1] 1 minecraft:player_attack by @s");
            case 554 -> SmokeClient.op(mc, "tp @s ~ ~ ~ facing entity @e[type=eternia:goldie,limit=1]");
            case 560 -> step("goldie-hit");
            case 566 -> SmokeClient.op(mc, "damage @e[type=eternia:goldie,limit=1] 1 minecraft:player_attack by @s");
            case 576 -> step("goldie-jackpot");
            case 640 -> { SmokeClient.op(mc, "kill @e[type=item]"); SmokeClient.op(mc, "clear @s"); SmokeClient.op(mc, "tp @s 0.5 200 0.5 -90 -8"); SmokeClient.op(mc, "fun call shrooms"); SmokeClient.op(mc, "tp @s -6.5 203 12.5 facing 10 206 0"); }
            case 690 -> step("shrooms");
            // Middle of the patch is (10, 0): the first cap is at (5, 4).
            case 700 -> { highest = 0; SmokeClient.op(mc, "tp @s 5.5 204 4.5 -90 0"); }
            case 712 -> step("boing");
            case 860 -> step("boing-more");
            case 740 -> mc.options.keyRight.setDown(false);
            case 900 -> { Smoke.LOG.info("Eternia smoke: boing threw the player to y {} from 203, health {}", highest, mc.player.getHealth()); SmokeClient.op(mc, "tp @s 8.5 204 9.5 180 25"); }
            case 930 -> { Smoke.LOG.info("Eternia smoke: health after landing {}", mc.player.getHealth()); SmokeClient.op(mc, "tp @s 8.5 200 9.5 180 25"); SmokeClient.op(mc, "give @s eternia:lucky_token 12"); }
            case 945 -> step("gobbler-block");
            case 950 -> mc.options.keyUse.setDown(true);
            case 952 -> mc.options.keyUse.setDown(false);
            case 965 -> step("gobbler");
            case 975, 1100, 1220 -> eternia.fun.FunShotsHook.pull();
            case 1000 -> step("gobbler-spin");
            case 1070 -> step("gobbler-prize");
            case 1190 -> step("gobbler-prize2");
            case 1320 -> step("gobbler-later");
            case 1330 -> { mc.gui.setScreen(null); SmokeClient.op(mc, "tp @s -10.5 200 -10.5 90 5"); SmokeClient.op(mc, "clear @s"); hold(mc, "minecraft:iron_sword"); SmokeClient.op(mc, "time set midnight"); SmokeClient.op(mc, "fun tips on"); }
            case 1350 -> SmokeClient.op(mc, "summon minecraft:skeleton ~-7 ~ ~");
            case 1385 -> step("coach-block");
            case 1390 -> mc.options.keyUse.setDown(true);
            case 1440 -> SmokeClient.op(mc, "damage @s 4 minecraft:mob_attack by @e[type=skeleton,limit=1]");
            case 1446 -> step("coach-nice");
            case 1500 -> { mc.options.keyUse.setDown(false); var sv = mc.getSingleplayerServer(); sv.execute(() -> Smoke.LOG.info("Eternia smoke: coach remembers {}", eternia.fun.FunShotsHook.done(sv.getPlayerList().getPlayers().getFirst()))); }
            case 1510 -> { SmokeClient.op(mc, "kill @e[type=skeleton]"); for (int i = 0; i < 4; i++) SmokeClient.op(mc, "summon minecraft:zombie ~-4 ~ ~" + (i - 1)); }
            case 1520, 1528, 1536, 1544 -> SmokeClient.op(mc, "damage @e[type=zombie,limit=1,sort=nearest] 100 minecraft:player_attack by @s");
            case 1580 -> step("streak");
            case 1640 -> step("done");
            default -> {}
        }
    }
}
