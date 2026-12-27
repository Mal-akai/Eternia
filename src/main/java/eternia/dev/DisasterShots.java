package eternia.dev;

import eternia.world.Disasters;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.Heightmap;

/**
 * Local pictures of disasters (launch test plus -Deternia.smoke.disaster=split, smash or volcano, and
 * -Deternia.smoke.magnitude=1 to 10): saved as run/screenshots/disaster-NAME.png, with the work done and the server's
 * tick time in the log. Not part of the CI launch test.
 */
final class DisasterShots {
    private DisasterShots() {}
    private static final String KIND = System.getProperty("eternia.smoke.disaster", "");
    static final boolean ACTIVE = !KIND.isEmpty();
    private static final int SIZE = Integer.getInteger("eternia.smoke.magnitude", 10), SECOND = 20;
    private static int ticks, t;
    private static double worst;
    private static int tall = 35;
    private static BlockPos middle;

    private static void op(String c) { SmokeClient.op(Minecraft.getInstance(), c); }
    private static void shot(Minecraft mc, String name) {
        Screenshot.grab(mc.gameDirectory, "disaster-" + KIND + "-" + name + ".png", mc.gameRenderer.mainRenderTarget(), 1, m -> {});
        Smoke.LOG.info("Eternia smoke: picture {}; worst tick {} ms; {}", name, String.format("%.1f", worst), Disasters.work()); worst = 0;
    }
    /** Looks at the middle from this far away and this high above it. */
    private static void look(double away, double up, double turn) {
        double x = middle.getX() + Math.cos(turn) * away, z = middle.getZ() + Math.sin(turn) * away;
        op(String.format("tp @s %.1f %.1f %.1f facing %d %d %d", x, middle.getY() + up, z, middle.getX(), middle.getY() + (KIND.equals("split") ? 0 : tall), middle.getZ()));
    }

    static void tick(Minecraft mc) {
        if (++ticks < 640 || mc.gui.overlay() != null) return;
        var server = mc.getSingleplayerServer();
        if (t > 1) { mc.player.getAbilities().flying = true; mc.player.setDeltaMovement(net.minecraft.world.phys.Vec3.ZERO); worst = Math.max(worst, server.getAverageTickTimeNanos() / 1e6); }
        boolean split = KIND.equals("split"), volcano = KIND.equals("volcano");
        switch (t++) {
            case 0 -> {
                mc.gui.setScreen(null); mc.getWindow().setWindowed(1280, 720); mc.options.renderDistance().set(18); mc.options.cloudStatus().set(net.minecraft.client.CloudStatus.OFF);
                for (String c : new String[]{"gamemode creative", "weather clear", "season set summer", "time set 3000", "gamerule advance_time false", "gamerule advance_weather false", "gamerule spawn_mobs false", "effect clear @s", "kill @e[type=!player]"}) op(c);
                server.execute(() -> {
                    var l = server.overworld();
                    for (int r = 600; r < 6000 && middle == null; r += 64) for (int k = 0; k < 16 && middle == null; k++) {
                        int x = (int) (Math.cos(k * Math.PI / 8) * r), z = (int) (Math.sin(k * Math.PI / 8) * r); boolean land = true;
                        for (int i = -128; i <= 128 && land; i += 64) for (int j = -128; j <= 128; j += 64) { var b = l.getUncachedNoiseBiome(x + i >> 2, 17, z + j >> 2); if (b.is(net.minecraft.tags.BiomeTags.IS_OCEAN) || b.is(net.minecraft.tags.BiomeTags.IS_RIVER) || b.is(net.minecraft.tags.BiomeTags.IS_MOUNTAIN)) land = false; }
                        if (!land) continue;
                        l.getChunk(x >> 4, z >> 4); middle = new BlockPos(x, l.getHeight(Heightmap.Types.OCEAN_FLOOR, x, z), z); if (middle.getY() < 64 || middle.getY() > 78) middle = null;
                    }
                    // A small house that has to survive.
                    int hx = middle.getX() + (KIND.equals("split") ? -70 : 95), hz = middle.getZ() + (KIND.equals("split") ? -50 : 70); l.getChunk(hx >> 4, hz >> 4); int hy = l.getHeight(Heightmap.Types.OCEAN_FLOOR, hx, hz);
                    for (BlockPos q : BlockPos.betweenClosed(hx - 3, hy, hz - 3, hx + 3, hy + 4, hz + 3)) l.setBlock(q, Blocks.OAK_PLANKS.defaultBlockState(), 2);
                    Smoke.LOG.info("Eternia smoke: filming at {}", middle);
                    look(KIND.equals("split") ? 90 : 210, KIND.equals("split") ? 75 : 90, .5);
                });
            }
            case 38 * SECOND -> { if (!mc.gui.hud.isHidden()) mc.gui.hud.toggle(); }
            case 40 * SECOND -> { shot(mc, "0-before"); server.execute(() -> Disasters.film(server.overworld(), middle, SIZE, KIND)); }
            case 50 * SECOND -> shot(mc, "1-moving");
            case 60 * SECOND -> shot(mc, "2-moving");
            case 86 * SECOND -> { shot(mc, "4-done"); look(split ? 60 : 170, split ? 40 : 120, 2.6); }
            case 92 * SECOND -> { shot(mc, "5-other-side"); op(String.format("tp @s %d %d %d facing %d %d %d", middle.getX() + (split ? -25 : 140), middle.getY() + 60, middle.getZ() + (split ? -10 : 110), middle.getX() + (split ? -70 : 95), middle.getY() + 5, middle.getZ() + (split ? -50 : 70))); }
            case 98 * SECOND -> { shot(mc, "6-house"); if (volcano) { tall = 95; look(170, 60, .5); server.execute(() -> Disasters.film(server.overworld(), middle, SIZE, "wake")); } else { Smoke.LOG.info("Eternia UI step done"); mc.stop(); } }
            case 130 * SECOND -> shot(mc, "8-blast");
            case 138 * SECOND -> { shot(mc, "9-eruption"); op("time set 18000"); }
            case 146 * SECOND -> { shot(mc, "b-night"); op("time set 3000"); tall = 90; look(120, 185, 3.6); }
            case 153 * SECOND -> { shot(mc, "d-crater"); Smoke.LOG.info("Eternia UI step done"); mc.stop(); }
            default -> {}
        }
    }
}
