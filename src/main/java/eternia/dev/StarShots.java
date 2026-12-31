package eternia.dev;

import eternia.forging.Starfall;
import eternia.vfx.SpellFx;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.core.BlockPos;

/**
 * Local pictures of a falling star, its landing and the stone at three heats (launch test plus -Deternia.smoke.star=true),
 * by night and by day: run/screenshots/star-NAME.png. Not part of the CI launch test.
 */
final class StarShots {
    private StarShots() {}
    static final boolean ACTIVE = Boolean.getBoolean("eternia.smoke.star");
    private static final List<Integer> FALL = List.of(12, 40, 62, 76), LAND = List.of(2, 6, 12, 22, 40, 120);
    private static int ticks, t, last = -1; private static boolean day; private static BlockPos spot;

    private static void op(String c) { SmokeClient.op(Minecraft.getInstance(), c); }
    private static void shot(Minecraft mc, String name) { Screenshot.grab(mc.gameDirectory, "star-" + name + ".png", mc.gameRenderer.mainRenderTarget(), 1, m -> Smoke.LOG.info("Eternia smoke: picture {}", name)); }
    private static void look(double x, double y, double z, double tx, double ty, double tz) { op(String.format("tp @s %.1f %.1f %.1f facing %.1f %.1f %.1f", x, y, z, tx, ty, tz)); }

    static void tick(Minecraft mc) {
        if (++ticks < 640 || mc.gui.overlay() != null) return;
        mc.player.getAbilities().flying = true; mc.player.setDeltaMovement(net.minecraft.world.phys.Vec3.ZERO);
        for (var e : mc.level.entitiesForRendering()) if (e instanceof SpellFx f && (f.kind() == SpellFx.FALLING_STAR ? FALL : f.kind() == SpellFx.STAR_IMPACT ? LAND : List.<Integer>of()).contains(f.tickCount) && last != f.kind() * 1000 + f.tickCount) {
            last = f.kind() * 1000 + f.tickCount; shot(mc, (day ? "day-" : "night-") + (f.kind() == SpellFx.FALLING_STAR ? "fall-" : "land-") + f.tickCount);
        }
        var server = mc.getSingleplayerServer();
        switch (t++) {
            case 0 -> {
                eternia.world.SkillWeatherClient.anyFrameRate = true;
                mc.gui.setScreen(null); mc.getWindow().setWindowed(1280, 720); mc.options.renderDistance().set(8);
                for (String c : new String[]{"gamemode creative", "weather clear", "season set summer", "time set 18000", "gamerule advance_time false", "gamerule advance_weather false", "gamerule spawn_mobs false", "effect clear @s", "kill @e[type=!player]"}) op(c);
                server.execute(() -> {
                    var l = server.overworld(); int x = 400, z = 400;   // a level meadow of its own, above the trees
                    spot = new BlockPos(x, 121, z);
                    for (int i = -30; i <= 45; i++) for (int j = -30; j <= 30; j++) l.setBlock(new BlockPos(x + i, 120, z + j), net.minecraft.world.level.block.Blocks.GRASS_BLOCK.defaultBlockState(), 2);
                    look(x + 36, spot.getY() + 5, z + 14, x, spot.getY() + 14, z);
                });
            }
            case 200 -> { if (!mc.gui.hud.isHidden()) mc.gui.hud.toggle(); server.execute(() -> Starfall.film(server.overworld(), spot, null)); }
            case 420 -> server.execute(() -> {
                var at = spot.offset(20, 0, 8); Starfall.film(server.overworld(), null, at);
                look(at.getX() + .5, at.getY() + .4, at.getZ() + 4.2, at.getX() + .5, at.getY() - 1.1, at.getZ() + .5);
            });
            case 460 -> { shot(mc, "stones-night"); op("time set 5000"); day = true; }
            case 490 -> { shot(mc, "stones-day"); look(spot.getX() + 36, spot.getY() + 5, spot.getZ() + 14, spot.getX(), spot.getY() + 14, spot.getZ()); server.execute(() -> server.overworld().removeBlock(spot, false)); }
            case 520 -> server.execute(() -> Starfall.film(server.overworld(), spot, null));
            case 660 -> { Smoke.LOG.info("Eternia UI step done"); mc.stop(); }
            default -> { }
        }
    }
}
