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
            case 2 -> { mc.player.getAbilities().flying = false; mc.player.onUpdateAbilities(); op(mc, "tp @s 0 200 0.5 0 14"); op(mc, "clear @s"); mc.gui.hud.toggle(); }
            case 3 -> { suit(mc, 1.4, 200, "eternia_dragonkind:inferno_light", "eternia_dragonkind:inferno_dagger"); suit(mc, 0, 150, "eternia_dragonkind:inferno_light", "eternia_dragonkind:inferno_shortsword"); suit(mc, -1.4, 160, "eternia_dragonkind:inferno_heavy", "eternia_dragonkind:inferno_greatsword"); }
            case 8 -> shot("front");
            case 9 -> op(mc, "tp @s 0 200 5.6 180 14");
            case 11 -> shot("back");
            case 12 -> { op(mc, "kill @e[type=mannequin]"); op(mc, "fill -9 199 -40 9 199 40 minecraft:smooth_stone"); op(mc, "tp @s 0 200 -35 0 8"); op(mc, "item replace entity @s armor.head with eternia_dragonkind:inferno_heavy_helmet"); op(mc, "item replace entity @s armor.chest with eternia_dragonkind:inferno_heavy_chestplate"); op(mc, "item replace entity @s armor.legs with eternia_dragonkind:inferno_heavy_leggings"); op(mc, "item replace entity @s armor.feet with eternia_dragonkind:inferno_heavy_boots"); op(mc, "item replace entity @s weapon.mainhand with eternia_dragonkind:inferno_longsword"); }
            case 13 -> walk(mc, CameraType.THIRD_PERSON_FRONT);
            case 14 -> shot("walk1");
            case 15 -> mc.options.setCameraType(CameraType.THIRD_PERSON_BACK);
            case 16 -> shot("walk2");
            case 17 -> { op(mc, "tp @s 0 200 -35 0 8"); op(mc, "item replace entity @s armor.head with eternia_dragonkind:inferno_light_helmet"); op(mc, "item replace entity @s armor.chest with eternia_dragonkind:inferno_light_chestplate"); op(mc, "item replace entity @s armor.legs with eternia_dragonkind:inferno_light_leggings"); op(mc, "item replace entity @s armor.feet with eternia_dragonkind:inferno_light_boots"); mc.options.setCameraType(CameraType.THIRD_PERSON_FRONT); }
            case 18 -> shot("walk3");
            case 19 -> mc.options.setCameraType(CameraType.THIRD_PERSON_BACK);
            case 20 -> shot("walk4");
            case 21 -> { mc.options.keyUp.setDown(false); shot("done"); }
            default -> {}
        }
    }
}
