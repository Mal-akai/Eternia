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
        String C = "eternia_dragonkind:light_chestplate";
        switch (step++) {
            case 0 -> { mc.gui.setScreen(null); op(mc, "gamemode creative"); op(mc, "time set noon"); op(mc, "execute in minecraft:overworld run tp @s 0 200 0 0 12"); }
            case 1 -> op(mc, "fill -9 199 -6 9 199 12 minecraft:smooth_stone");
            case 2 -> { mc.player.getAbilities().flying = false; mc.player.onUpdateAbilities(); op(mc, "tp @s 0 200 0.3 0 14"); op(mc, "clear @s"); mc.gui.hud.toggle(); }
            case 3 -> { suit(mc, 1.4, 200, "eternia_dragonkind:light_heavy", "eternia_dragonkind:light_longsword"); suit(mc, 0, 155, "eternia_dragonkind:light_light", "eternia_dragonkind:light_shortsword"); suit(mc, -1.4, 160, "eternia_dragonkind:light", "eternia_dragonkind:light_spear"); }
            case 8 -> shot("front");
            case 9 -> op(mc, "tp @s 0 200 5.8 180 14");
            case 11 -> shot("back");
            case 12 -> { op(mc, "kill @e[type=mannequin]"); op(mc, "tp @s 0 200 -0.2 0 14"); stand(mc, 2.4, 120, C, "eternia_dragonkind:light_greatsword"); stand(mc, 0.9, 120, C, "eternia_dragonkind:light_axe"); stand(mc, -0.5, 120, C, "eternia_dragonkind:light_scythe"); stand(mc, -1.9, 120, C, "eternia_dragonkind:light_dagger"); }
            case 16 -> shot("hand");
            case 17 -> shot("done");
            default -> {}
        }
    }
}
