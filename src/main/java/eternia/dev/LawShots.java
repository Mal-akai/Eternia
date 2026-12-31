package eternia.dev;

import net.minecraft.client.Minecraft;

/**
 * -Deternia.smoke.laws=1 films the Transcendent and Mythic places on an open platform and stops, instead of the whole
 * tour. A list of skills instead of the 1 films those, one and three seconds after each cast:
 * -Deternia.smoke.laws=path_absorb_transcendent_5,path_corrode_transcendent_5
 */
final class LawShots {
    private LawShots() {}
    static final boolean ACTIVE = System.getProperty("eternia.smoke.laws") != null;
    private static int ticks;

    static void tick(Minecraft mc) {
        if (++ticks < 400 || ticks % 20 != 0) return;
        String[] list = System.getProperty("eternia.smoke.laws").split(",");
        if (list[0].startsWith("path_")) { film(mc, list, (ticks - 400) / 20); return; }
        switch ((ticks - 400) / 20) {
            case 0 -> platform(mc);
            case 2 -> { ability(mc, "path_still_transcendent"); foes(mc, false); }
            case 3 -> { SmokeClient.press(mc, "path_still_transcendent_5"); above(mc); }
            case 4 -> SmokeClient.log(mc, "laws-green-light");
            case 6 -> SmokeClient.log(mc, "laws-red-light");
            case 8 -> SmokeClient.tell(mc, "red light");
            case 9 -> { clear(mc); ability(mc, "path_breathe_transcendent"); foes(mc, true); }
            case 10 -> { SmokeClient.press(mc, "path_breathe_transcendent_5"); above(mc); }
            case 14 -> SmokeClient.log(mc, "laws-sea");
            case 17 -> { SmokeClient.tell(mc, "sea"); clear(mc); ability(mc, "path_guide_mythic"); foes(mc, false); SmokeClient.op(mc, "tp @s 0.5 250 -8.5 0 4"); }
            case 18 -> SmokeClient.press(mc, "path_guide_mythic_4");
            case 19 -> SmokeClient.log(mc, "laws-simon-fight");
            case 24 -> { SmokeClient.tell(mc, "simon"); clear(mc); ability(mc, "path_guard_transcendent"); foes(mc, false); }
            case 25 -> { SmokeClient.press(mc, "path_guard_transcendent_5"); above(mc); }
            case 26 -> SmokeClient.log(mc, "laws-no-means-no");
            case 28 -> { SmokeClient.tell(mc, "no"); clear(mc); SmokeClient.log(mc, "laws-done"); }
            default -> {}
        }
    }
    private static void platform(Minecraft mc) { mc.gui.setScreen(null); SmokeClient.op(mc, "gamemode survival"); SmokeClient.op(mc, "effect clear @s"); SmokeClient.op(mc, "effect give @s minecraft:resistance infinite 4 true"); SmokeClient.op(mc, "fill -20 249 -20 20 249 20 minecraft:stone_bricks"); SmokeClient.op(mc, "fill -20 250 -20 20 256 20 minecraft:air"); SmokeClient.op(mc, "time set noon"); SmokeClient.op(mc, "weather clear"); SmokeClient.op(mc, "tp @s 0.5 250 -8.5 0 18"); }
    private static void film(Minecraft mc, String[] list, int second) {
        if (second < 3) {
            if (second != 0) return;
            platform(mc);   // with things under the floor for the abilities that see through it
            SmokeClient.op(mc, "fill -4 246 -6 -2 247 -4 minecraft:diamond_ore"); SmokeClient.op(mc, "fill 3 247 -3 4 247 -1 minecraft:gold_ore"); SmokeClient.op(mc, "setblock 0 247 -2 minecraft:dispenser"); SmokeClient.op(mc, "setblock 2 247 -6 minecraft:spawner");
            return;
        }
        int which = (second - 3) / 7; if (which >= list.length) { if ((second - 3) % 7 == 0) SmokeClient.log(mc, "laws-done"); return; }
        String id = list[which];
        switch ((second - 3) % 7) {
            case 0 -> { clear(mc); ability(mc, id.substring(0, id.length() - 2)); foes(mc, true); }
            case 1 -> { SmokeClient.press(mc, id); above(mc); }
            case 2 -> SmokeClient.log(mc, id + "-1s");
            case 4 -> SmokeClient.log(mc, id + "-3s");
            default -> {}
        }
    }
    private static void ability(Minecraft mc, String id) { SmokeClient.op(mc, "eternia admin mana @s 1000"); SmokeClient.op(mc, "eternia_ability " + id + " 100"); }
    private static void clear(Minecraft mc) { SmokeClient.op(mc, "kill @e[type=!player,distance=..60]"); SmokeClient.op(mc, "gamemode survival"); SmokeClient.op(mc, "tp @s 0.5 250 -8.5 0 18"); SmokeClient.op(mc, "weather clear"); }
    /** Where the whole ring fits in the picture. */
    private static void above(Minecraft mc) { SmokeClient.op(mc, "gamemode spectator"); SmokeClient.op(mc, "tp @s 0.5 263 -24 0 40"); }
    private static void foes(Minecraft mc, boolean still) {
        for (int x = -4; x <= 4; x += 4) SmokeClient.op(mc, "summon minecraft:vindicator " + x + ".5 250 1.5 {NoAI:" + (still ? 1 : 0) + "b,NeoForgeData:{eternia_awakened:-1}}");
    }
}
