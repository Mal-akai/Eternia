package eternia.dev;
import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
final class ArtShots {
    static final boolean ACTIVE = Boolean.getBoolean("eternia.smoke.art");
    private static int ticks, step;
    private static void op(Minecraft mc, String c) { SmokeClient.op(mc, c); }
    private static void shot(String n) { Smoke.LOG.info("Eternia UI step {}", n); }
    private static void stand(Minecraft mc, double x, int yaw, String chest, String hand) {
        op(mc, String.format(java.util.Locale.ROOT, "summon minecraft:mannequin %.1f 200 3 {NoGravity:1b,Rotation:[%df,0f],equipment:{chest:{id:\"%s\"},mainhand:{id:\"%s\"}}}", x, yaw, chest, hand));
    }
    private static void suit(Minecraft mc, double x, int yaw, String set, String hand) {
        op(mc, String.format(java.util.Locale.ROOT, "summon minecraft:mannequin %.1f 200 3 {NoGravity:1b,Rotation:[%df,0f],equipment:{head:{id:\"%3$s_helmet\"},chest:{id:\"%3$s_chestplate\"},legs:{id:\"%3$s_leggings\"},feet:{id:\"%3$s_boots\"},mainhand:{id:\"%4$s\"}}}", x, yaw, set, hand));
    }
    private static void walk(Minecraft mc, CameraType camera) { mc.options.setCameraType(camera); mc.options.keyUp.setDown(true); }
    static void tick(Minecraft mc) {
        if (step > 13 && step < 22) { mc.options.keyUp.setDown(true); if (ticks % 9 == 0) net.minecraft.client.KeyMapping.click(mc.options.keyAttack.getKey()); }
        if (++ticks < 300 || ticks % 40 != 0 || mc.gui.overlay() != null) return;
        String C = "eternia_dragonkind:inferno_chestplate";
        switch (step++) {
            case 0 -> { mc.gui.setScreen(null); op(mc, "gamemode creative"); op(mc, "time set noon"); op(mc, "execute in minecraft:overworld run tp @s 0 200 0 0 12"); }
            case 1 -> op(mc, "fill -9 199 -6 9 199 12 minecraft:smooth_stone");
            case 2 -> { mc.player.getAbilities().flying = false; mc.player.onUpdateAbilities(); op(mc, "tp @s 0 200 -0.2 0 14"); op(mc, "clear @s"); mc.gui.hud.toggle(); }
            case 3 -> { stand(mc, 2.4, 120, C, "eternia_dragonkind:inferno_scythe"); stand(mc, 0.8, 120, C, "eternia_dragonkind:inferno_dagger"); stand(mc, -0.6, 120, C, "eternia_dragonkind:inferno_pickaxe"); stand(mc, -1.9, 120, C, "minecraft:iron_pickaxe"); }
            case 8 -> shot("front");
            case 9 -> { mc.gui.hud.toggle(); mc.gui.hud.getChat().clearMessages(true); op(mc, "tp @s 0 200 -3 180 5"); op(mc, "item replace entity @s weapon.mainhand with eternia_dragonkind:inferno_scythe"); }
            case 11 -> shot("back");
            case 12 -> shot("done");
            default -> {}
        }
    }
}
