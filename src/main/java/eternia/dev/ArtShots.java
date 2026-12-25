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
    private static float orbit;
    static { net.neoforged.neoforge.common.NeoForge.EVENT_BUS.addListener((net.neoforged.neoforge.client.event.ViewportEvent.ComputeCameraAngles e) -> e.setYaw(e.getYaw() + orbit)); }
    private static int pending = -1;
    static void tick(Minecraft mc) {
        if (pending >= 0 && pending-- == 0) shot("click");
        if (++ticks < 300 || ticks % (step > 5 ? 28 : 40) != 0 || mc.gui.overlay() != null) return;
        switch (step++) {
            case 0 -> { mc.gui.setScreen(null); op(mc, "gamemode creative"); op(mc, "time set noon"); op(mc, "execute in minecraft:overworld run tp @s 0 200 0 0 12"); }
            case 1 -> op(mc, "fill -9 199 -6 9 199 40 minecraft:smooth_stone");
            case 2 -> { mc.player.getAbilities().flying = false; mc.player.onUpdateAbilities(); op(mc, "tp @s 0 200 0.3 0 5"); op(mc, "clear @s"); mc.gui.hud.toggle(); }
            case 3 -> { op(mc, "item replace entity @s weapon.mainhand with eternia_dragonkind:inferno_scythe"); mc.options.setCameraType(CameraType.THIRD_PERSON_FRONT); }
            case 5 -> { op(mc, "weather clear"); mc.options.fov().set(40); orbit = 25; }
            case 7 -> { op(mc, "tick rate 4"); net.minecraft.client.KeyMapping.click(mc.options.keyAttack.getKey()); pending = 3; }
            case 9 -> { op(mc, "tick rate 20"); orbit = 0; mc.options.setCameraType(CameraType.FIRST_PERSON); mc.options.fov().set(70); op(mc, "clear @s"); suit(mc, 1.4, 200, "eternia_dragonkind:light_heavy", "eternia_dragonkind:light_longsword"); suit(mc, 0, 155, "eternia_dragonkind:light_light", "eternia_dragonkind:light_shortsword"); suit(mc, -1.4, 160, "eternia_dragonkind:light", "eternia_dragonkind:light_spear"); }
            case 12 -> shot("front");
            case 13 -> op(mc, "tp @s 0 200 5.8 180 14");
            case 15 -> shot("back");
            case 17 -> { op(mc, "kill @e[type=mannequin]"); op(mc, "tp @s 0 200 0.3 0 5"); mc.options.setCameraType(CameraType.THIRD_PERSON_FRONT); mc.options.fov().set(45); orbit = 25; op(mc, "item replace entity @s weapon.mainhand with eternia_dragonkind:light_scythe"); op(mc, "item replace entity @s armor.chest with eternia_dragonkind:light_heavy_chestplate"); op(mc, "item replace entity @s armor.head with eternia_dragonkind:light_heavy_helmet"); op(mc, "item replace entity @s armor.legs with eternia_dragonkind:light_heavy_leggings"); op(mc, "item replace entity @s armor.feet with eternia_dragonkind:light_heavy_boots"); }
            case 19 -> shot("hand");
            case 21 -> shot("done");
            default -> {}
        }
    }
}
