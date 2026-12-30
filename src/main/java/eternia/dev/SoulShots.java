package eternia.dev;

import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.common.NeoForge;

/** Client-only, with -Deternia.soulshots=true and the smoke world: plays the soulbinding ritual with the real sneak key. Logs "Eternia UI step NAME" for screenshots. */
public final class SoulShots {
    private SoulShots() {}
    private static int t = -1, down;
    private static boolean asked, dancing;
    private static volatile boolean ready;
    private static BlockPos fire;

    public static void install() { NeoForge.EVENT_BUS.addListener(SoulShots::tick); }
    private static void step(String name) { Smoke.LOG.info("Eternia UI step {}", name); }

    private static void tick(ClientTickEvent.Post e) {
        var mc = Minecraft.getInstance();
        if (mc.player == null || mc.level == null || mc.getSingleplayerServer() == null) return;
        if (!asked) { asked = true; mc.getSingleplayerServer().execute(() -> ready = true); }
        if (!ready) return;
        if (dancing) dance(mc);
        switch (++t) {
            case 60 -> { mc.gui.setScreen(null); for (String c : new String[]{"gamemode creative", "time set 14000", "weather clear", "clear @s", "effect clear @s", "fun tips off", "tp @s 3000 200 0"}) SmokeClient.op(mc, c); }
            case 130 -> { SmokeClient.op(mc, "fill 2990 150 -10 3010 150 10 grass_block"); SmokeClient.op(mc, "fill 2990 151 -10 3010 158 10 air"); SmokeClient.op(mc, "tp @s 3000.5 151 0.5 0 12"); }
            case 150 -> { SmokeClient.op(mc, "item replace entity @s hotbar.0 with minecraft:diamond_sword"); SmokeClient.op(mc, "gamemode survival"); SmokeClient.op(mc, "effect give @s resistance 600 4 true"); mc.player.getInventory().setSelectedSlot(0); }
            case 165 -> { mc.gui.hud.getChat().clearMessages(true); SmokeClient.op(mc, "soulbound admin wake"); }
            case 185 -> step("awake");
            case 200 -> SmokeClient.op(mc, "soulbound admin circle");
            case 260 -> { fire = mc.player.blockPosition().relative(mc.player.getDirection(), 3); mc.gui.hud.getChat().clearMessages(true); mc.gameMode.useItemOn(mc.player, InteractionHand.MAIN_HAND, new BlockHitResult(Vec3.atCenterOf(fire), net.minecraft.core.Direction.UP, fire, false)); dancing = true; }
            case 330 -> step("ritual");
            case 700 -> { mc.gui.hud.getChat().clearMessages(true); SmokeClient.op(mc, "soulbound"); }
            case 730 -> { mc.gui.setScreen(new net.minecraft.client.gui.screens.inventory.InventoryScreen(mc.player)); }
            case 735 -> step("list");
            case 770 -> { mc.gui.setScreen(null); mc.options.setCameraType(CameraType.FIRST_PERSON); Smoke.LOG.info("Eternia smoke: tooltip {}", net.minecraft.client.gui.screens.Screen.getTooltipFromItem(mc, mc.player.getMainHandItem()).stream().map(net.minecraft.network.chat.Component::getString).toList()); }
            case 800 -> mc.stop();
            default -> { }
        }
    }
    private static int touches;
    private static void dance(Minecraft mc) {
        double left = eternia.soulbind.Soulbound.until(mc.getSingleplayerServer().getPlayerList().getPlayers().get(0));
        if (down > 0 && --down == 0) mc.options.keyShift.setDown(false);
        if (Double.isNaN(left)) { if (touches > 0) { dancing = false; mc.options.keyShift.setDown(false); step("bound"); Smoke.LOG.info("Eternia smoke: ritual over after {} touches", touches); } return; }
        if (left <= 1.5 && down == 0) { down = 6; touches++; mc.options.keyShift.setDown(true); if (touches == 3) step("touch"); }
    }
}
