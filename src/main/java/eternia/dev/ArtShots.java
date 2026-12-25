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
    static void tick(Minecraft mc) {
        if (++ticks < 300 || ticks % 40 != 0 || mc.gui.overlay() != null) return;
        String C = "eternia_dragonkind:inferno_chestplate", S = "eternia_dragonkind:inferno_longsword", J = "eternia_dragonkind:inferno_shortsword";
        switch (step++) {
            case 0 -> { mc.gui.setScreen(null); op(mc, "gamemode creative"); op(mc, "time set noon"); op(mc, "execute in minecraft:overworld run tp @s 0 200 0 0 12"); }
            case 1 -> op(mc, "fill -9 199 -6 9 199 12 minecraft:smooth_stone");
            case 2 -> { mc.player.getAbilities().flying = false; mc.player.onUpdateAbilities(); op(mc, "tp @s 0 200 0.3 0 14"); op(mc, "clear @s"); mc.gui.hud.toggle(); }
            case 3 -> { stand(mc, 1.9, 125, C, S); stand(mc, .5, 125, C, J); stand(mc, -.9, 125, "minecraft:diamond_chestplate", "minecraft:iron_sword"); }
            case 8 -> shot("front");
            case 9 -> op(mc, "tp @s 0 200 5.3 180 14");
            case 11 -> shot("back");
            case 12 -> { mc.gui.hud.toggle(); mc.gui.hud.getChat().clearMessages(true); op(mc, "tp @s 0 200 -3 180 5"); op(mc, "item replace entity @s weapon.mainhand with " + S); }
            case 14 -> shot("hand");
            case 15 -> op(mc, "item replace entity @s weapon.mainhand with " + J);
            case 17 -> shot("jian");
            case 18 -> shot("done");
            default -> {}
        }
    }
}
