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
        String C = "eternia_dragonkind:inferno_chestplate";
        switch (step++) {
            case 0 -> { mc.gui.setScreen(null); op(mc, "gamemode creative"); op(mc, "time set noon"); op(mc, "execute in minecraft:overworld run tp @s 0 200 0 0 12"); }
            case 1 -> op(mc, "fill -9 199 -6 9 199 12 minecraft:smooth_stone");
            case 2 -> { mc.player.getAbilities().flying = false; mc.player.onUpdateAbilities(); op(mc, "tp @s 0 200 -0.4 0 14"); op(mc, "clear @s"); mc.gui.hud.toggle(); }
            case 3 -> { stand(mc, 2.6, 125, C, "eternia_dragonkind:inferno_greatsword"); stand(mc, 1.2, 125, C, "eternia_dragonkind:inferno_dagger"); stand(mc, -0.2, 125, C, "eternia_dragonkind:inferno_axe"); stand(mc, -1.6, 125, C, "eternia_dragonkind:inferno_pickaxe"); }
            case 8 -> { shot("front"); }
            case 9 -> { op(mc, "kill @e[type=mannequin]"); stand(mc, 2.6, 125, C, "eternia_dragonkind:inferno_spear"); stand(mc, 1.2, 125, C, "eternia_dragonkind:inferno_sickle"); stand(mc, -0.2, 125, C, "eternia_dragonkind:inferno_scythe"); }
            case 13 -> shot("back");
            case 14 -> { mc.gui.hud.toggle(); mc.gui.hud.getChat().clearMessages(true); op(mc, "tp @s 0 200 -3 180 5"); op(mc, "item replace entity @s weapon.mainhand with eternia_dragonkind:inferno_greatsword"); }
            case 16 -> shot("hand");
            case 17 -> op(mc, "item replace entity @s weapon.mainhand with eternia_dragonkind:inferno_scythe");
            case 19 -> shot("jian");
            case 20 -> shot("done");
            default -> {}
        }
    }
}
