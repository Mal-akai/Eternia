package eternia.dev;

import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.LivingEntity;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.common.NeoForge;

/**
 * Client-only, with -Deternia.enchantshots=true and the smoke world: lines up enchanted items and lands real blows,
 * logging "Eternia UI step NAME" for screenshots. Not part of the CI launch test.
 */
public final class EnchantShots {
    private EnchantShots() {}
    private static int t = -1;
    private static boolean asked;
    private static volatile boolean ready;

    public static void install() { NeoForge.EVENT_BUS.addListener(EnchantShots::tick); }

    private static void step(String name) { Smoke.LOG.info("Eternia UI step {}", name); }
    private static void op(String command) { SmokeClient.op(Minecraft.getInstance(), command); }
    private static void hold(String item, String enchantments) { op("item replace entity @s weapon.mainhand with " + item + "[enchantments={" + enchantments + "}]"); }

    /** Six stands in a row, each holding one item toward the camera. */
    private static void row(String... items) {
        op("kill @e[type=minecraft:armor_stand,distance=..40]");
        for (int i = 0; i < items.length; i += 2)
            op("summon minecraft:armor_stand " + (2.7 - i * .5) + " 250 4.5 {Rotation:[160f,0f],ShowArms:1b,NoBasePlate:1b,Pose:{RightArm:[-75f,35f,0f]},equipment:{mainhand:{id:\"minecraft:"
                + items[i] + "\",components:{\"minecraft:enchantments\":{" + items[i + 1] + "}}}}}");
    }

    /** A real blow from the player's own weapon on the husk in front. */
    private static void strike() {
        var mc = Minecraft.getInstance(); var id = mc.player.getUUID(); var server = mc.getSingleplayerServer();
        server.execute(() -> {
            var p = server.getPlayerList().getPlayer(id);
            for (var e : p.level().getEntitiesOfClass(LivingEntity.class, p.getBoundingBox().inflate(6), x -> x.entityTags().contains("shots"))) p.attack(e);
        });
    }
    private static void foe(String extra) {
        op("kill @e[type=minecraft:armor_stand,distance=..40]"); op("kill @e[tag=shots]");
        op("summon minecraft:husk 0.5 250 3.4 {NoAI:1b,Silent:1b,Health:20f,Rotation:[180f,0f],Tags:[\"shots\"]" + extra + "}");
    }

    private static void tick(ClientTickEvent.Post e) {
        var mc = Minecraft.getInstance();
        if (mc.player == null || mc.level == null || mc.getSingleplayerServer() == null) return;
        if (t < 0 && !asked) { asked = true; mc.getSingleplayerServer().execute(() -> ready = true); }
        if (!ready) return;
        switch (++t) {
            case 60 -> { mc.gui.setScreen(null); op("gamemode creative"); op("tp @s 0.5 250 0.5 0 5"); }
            case 80 -> {
                op("fill -10 249 -8 10 249 12 minecraft:smooth_stone"); op("fill -10 250 9 10 257 9 minecraft:deepslate_bricks");
                op("effect clear @s"); op("tp @s 0.5 250 0.5 0 6"); op("kill @e[type=!player,distance=..200]"); op("time set 13500"); op("effect give @s minecraft:night_vision infinite 0 true");
                if (!mc.gui.hud.isHidden()) mc.gui.hud.toggle();
                row("diamond_sword", "fire_aspect:2", "diamond_sword", "smite:5", "diamond_sword", "sharpness:5",
                    "diamond_sword", "bane_of_arthropods:5", "diamond_sword", "knockback:2", "diamond_sword", "looting:3");
            }
            case 130 -> step("row-swords");
            case 170 -> row("trident", "channeling:1", "trident", "riptide:3", "bow", "flame:1", "bow", "infinity:1", "mace", "density:5", "mace", "wind_burst:3");
            case 210 -> step("row-ranged");
            case 250 -> row("diamond_pickaxe", "fortune:3", "diamond_pickaxe", "silk_touch:1", "diamond_pickaxe", "efficiency:5",
                "diamond_axe", "vanishing_curse:1", "diamond_sword", "\"minecraft:fire_aspect\":2,sharpness:5", "diamond_shovel", "mending:1");
            case 290 -> step("row-tools");
            case 330 -> { mc.gui.hud.toggle(); foe(""); hold("minecraft:diamond_sword", "fire_aspect:2,sharpness:5"); }
            case 360 -> step("first-fire");
            case 400 -> hold("minecraft:diamond_sword", "sharpness:5");
            case 445 -> step("first-sharp");
            case 480 -> { mc.gui.hud.toggle(); hold("minecraft:diamond_sword", "fire_aspect:2"); }
            case 500 -> { strike(); step("now-hit-fire"); }
            case 540 -> { foe(""); hold("minecraft:diamond_sword", "smite:5"); }
            case 560 -> { strike(); step("now-hit-smite"); }
            case 600 -> { foe(""); hold("minecraft:diamond_sword", "knockback:2"); }
            case 620 -> { strike(); step("now-hit-knockback"); }
            case 660 -> { foe(",equipment:{chest:{id:\"minecraft:diamond_chestplate\",components:{\"minecraft:enchantments\":{fire_protection:4}}}}"); hold("minecraft:stick", ""); }
            case 680 -> { op("damage @e[tag=shots,limit=1] 1 minecraft:lava"); step("now-ward"); }
            case 720 -> { op("kill @e[tag=shots]"); op("time set noon"); hold("minecraft:diamond_sword", "fire_aspect:2"); mc.options.setCameraType(CameraType.THIRD_PERSON_FRONT); }
            case 750 -> step("day-front");
            case 790 -> step("done");
            default -> {}
        }
    }
}
