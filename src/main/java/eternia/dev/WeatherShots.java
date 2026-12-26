package eternia.dev;

import eternia.world.SkillWeatherClient;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.Heightmap;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RenderFrameEvent;

/**
 * Local pictures of skill weather (launch test plus -Deternia.smoke.weather=true): real skills are cast in a natural
 * valley, pictures are saved as run/screenshots/weather-NAME.png, and frame times are logged with nothing, with skill
 * weather and with vanilla rain. Not part of the CI launch test.
 */
@EventBusSubscriber(modid = "eternia", value = Dist.CLIENT)
final class WeatherShots {
    private WeatherShots() {}
    static final boolean ACTIVE = !System.getProperty("eternia.smoke.weather", "").isEmpty();
    private static final int SECOND = 20;
    /** =sky films skills shot into the sky instead. */
    private static final boolean SKY = System.getProperty("eternia.smoke.weather", "").equals("sky");
    /** =show films the whirlwinds and sky sights. */
    private static final boolean SHOW = System.getProperty("eternia.smoke.weather", "").equals("show");
    private static int ticks, t, frames;
    private static long since;

    private static void op(String c) { SmokeClient.op(Minecraft.getInstance(), c); }
    private static void shot(Minecraft mc, String name) { Screenshot.grab(mc.gameDirectory, "weather-" + name + ".png", mc.gameRenderer.mainRenderTarget(), 1, m -> Smoke.LOG.info("Eternia smoke: picture {}", name)); }

    private static void cast(Minecraft mc, String skill) {
        var server = mc.getSingleplayerServer(); var id = mc.player.getUUID();
        server.execute(() -> Smoke.LOG.info("Eternia smoke: cast {} {}", skill, eternia.progress.Abilities.ALL.get(skill).cast().apply(server.getPlayerList().getPlayer(id))));
    }
    /** Frame rate over the time since the last call. */
    private static void rate(Minecraft mc, String name) {
        long now = System.nanoTime();
        if (!name.isEmpty()) Smoke.LOG.info("Eternia smoke: {}: {} ms a frame, {} particles, {} made by skill weather", name, String.format("%.2f", (now - since) / 1e6 / Math.max(1, frames)), mc.particleEngine.countParticles(), SkillWeatherClient.made);
        since = now; frames = 0;
    }
    @SubscribeEvent static void frame(RenderFrameEvent.Post e) { if (ACTIVE) frames++; }

    /** Puts the player on a plain beside a river, looking along the bank. */
    private static void valley(Minecraft mc) {
        var server = mc.getSingleplayerServer(); var id = mc.player.getUUID();
        server.execute(() -> {
            var l = server.overworld();
            for (int r = 64; r < 4000; r += 24) for (int k = 0; k < 24; k++) {
                int x = (int) (Math.cos(k * Math.PI / 12) * r), z = (int) (Math.sin(k * Math.PI / 12) * r);
                if (!l.getUncachedNoiseBiome(x >> 2, 16, z >> 2).is(Biomes.PLAINS) || !l.getUncachedNoiseBiome(x >> 2, 16, z + 14 >> 2).is(Biomes.RIVER)) continue;
                l.getChunk(x >> 4, z >> 4);
                int y = l.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z);
                if (y < 63 || y > 72 || !l.getBlockState(new net.minecraft.core.BlockPos(x, y - 1, z)).is(Blocks.GRASS_BLOCK)) continue;
                int bank = l.getHeight(Heightmap.Types.MOTION_BLOCKING, x, z + 8), river = 0;
                for (int dz = 6; dz <= 14; dz++) if (l.getFluidState(new net.minecraft.core.BlockPos(x, 62, z + dz)).isSource()) river++;
                if (river < 3 || bank > y + 1) continue;
                Smoke.LOG.info("Eternia smoke: filming at {} {} {}", x, y, z);
                server.getPlayerList().getPlayer(id).teleportTo(l, x + .5, y, z + .5, java.util.Set.of(), 0f, 22f, false);
                return;
            }
        });
    }
    /** One layer of natural-looking snow all around, as after a snowfall. */
    private static void snow(Minecraft mc) {
        var server = mc.getSingleplayerServer(); var at = mc.player.blockPosition();
        server.execute(() -> { for (int x = -30; x <= 30; x++) for (int z = -30; z <= 30; z++) {
            var top = server.overworld().getHeightmapPos(Heightmap.Types.MOTION_BLOCKING, at.offset(x, 0, z));
            if (Blocks.SNOW.defaultBlockState().canSurvive(server.overworld(), top)) server.overworld().setBlock(top, Blocks.SNOW.defaultBlockState(), 2);
        } });
    }

    /** The same path as a key press: the skill's own look and what the sky makes of it. */
    private static void up(Minecraft mc, String skill) {
        op("tp @s ~ ~ ~ 0 -50");
        var server = mc.getSingleplayerServer(); var id = mc.player.getUUID();
        server.execute(() -> { var p = server.getPlayerList().getPlayer(id); p.setXRot(-50);
            Smoke.LOG.info("Eternia smoke: up {} {}", skill, eternia.progress.Abilities.ALL.get(skill).cast().apply(p)); });
    }
    private static void show(Minecraft mc) {
        if (t >= 29 * SECOND && t < 45 * SECOND && t % 2 == 0) Screenshot.grab(mc.gameDirectory, String.format("weather-tornado-%03d.png", t / 2 - 29 * SECOND / 2 + 1), mc.gameRenderer.mainRenderTarget(), 1, m -> {});
        switch (t++) {
            case 0 -> {
                mc.gui.setScreen(null); mc.getWindow().setWindowed(1280, 720);
                for (String c : new String[]{"gamemode creative", "weather clear", "season set spring", "time set 1200", "gamerule advance_time false", "gamerule advance_weather false", "gamerule spawn_mobs false", "effect clear @s", "kill @e[type=!player]"}) op(c);
                valley(mc);
            }
            case 14 * SECOND -> { if (!mc.gui.hud.isHidden()) mc.gui.hud.toggle(); op("kill @e[type=!player]"); mc.gui.hud.getChat().clearMessages(true); rate(mc, ""); }
            case 16 * SECOND -> { rate(mc, "nothing"); up(mc, "spell_water_jet"); }
            case 17 * SECOND -> { op("tp @s ~ ~4 ~ 90 -8"); mc.player.getAbilities().flying = true; mc.player.onUpdateAbilities(); }
            case 20 * SECOND -> { shot(mc, "show-rainbow"); rate(mc, ""); }
            case 22 * SECOND -> { rate(mc, "rainbow"); op("skillweather clear"); op("weather thunder"); }
            case 27 * SECOND -> rate(mc, "");
            case 30 * SECOND -> { rate(mc, "thunderstorm alone"); up(mc, "spell_wind_cutter"); op("execute positioned ~ ~ ~14 run summon minecraft:husk ~-3 ~3 ~ {Silent:1b}"); op("execute positioned ~ ~ ~14 run summon minecraft:husk ~3 ~3 ~2 {Silent:1b}"); }
            case 31 * SECOND -> { op("tp @s ~ ~2 ~-8 0 -4"); mc.player.getAbilities().flying = true; mc.player.onUpdateAbilities(); }
            case 38 * SECOND -> { shot(mc, "show-tornado"); rate(mc, ""); }
            case 44 * SECOND -> rate(mc, "tornado in a storm");
            case 45 * SECOND -> { op("skillweather clear"); op("weather clear"); var server = mc.getSingleplayerServer(); server.execute(() -> { var p = server.getPlayerList().getPlayers().getFirst(); eternia.world.Twister.start(p, p.position().add(0, 0, 14), true); }); }
            case 48 * SECOND -> shot(mc, "show-dust");
            case 48 * SECOND + 1 -> { op("skillweather clear"); op("season set winter"); op("time set 18000"); }
            case 52 * SECOND -> up(mc, "spell_lightning_bolt");
            case 53 * SECOND -> op("tp @s ~ ~ ~ 180 -30");
            case 55 * SECOND -> { shot(mc, "show-aurora"); rate(mc, ""); }
            case 58 * SECOND -> { rate(mc, "northern lights"); op("skillweather clear"); up(mc, "spell_shadow_bind"); }
            case 59 * SECOND -> op("tp @s ~ ~ ~ 90 -38");
            case 63 * SECOND, 63 * SECOND + 4, 63 * SECOND + 8, 63 * SECOND + 12, 63 * SECOND + 16, 64 * SECOND, 64 * SECOND + 4, 64 * SECOND + 8 -> { shot(mc, "stars-" + t); int n = 0; for (var e : mc.level.entitiesForRendering()) if (e instanceof eternia.vfx.SpellFx) n++; Smoke.LOG.info("Eternia smoke: sights here {}", n); }
            case 65 * SECOND -> { op("season set spring"); Smoke.LOG.info("Eternia UI step done"); mc.stop(); }
            default -> {}
        }
    }
    /** A wood seen from above the treetops: -Deternia.smoke.weather=tornado (or tornado-storm) films one going through the trees.
     *  Taking the pictures costs frames, so add -Deternia.smoke.still=true to time it. */
    private static net.minecraft.world.phys.Vec3 edge;
    private static void woods(Minecraft mc) {
        var server = mc.getSingleplayerServer(); var id = mc.player.getUUID();
        server.execute(() -> {
            var l = server.overworld();
            search: for (int r = 64; r < 6000; r += 16) for (int k = 0; k < 32; k++) {
                int x = (int) (Math.cos(k * Math.PI / 16) * r), z = (int) (Math.sin(k * Math.PI / 16) * r), low = 999, high = 0;
                for (int dx = -24; dx <= 8; dx += 8) for (int dz = -16; dz <= 16; dz += 8) if (!l.getUncachedNoiseBiome(x + dx >> 2, 17, z + dz >> 2).is(Biomes.FOREST)) continue search;
                for (int dx = -24; dx <= 8; dx += 8) for (int dz = -16; dz <= 16; dz += 16) { l.getChunk(x + dx >> 4, z + dz >> 4); int y = l.getHeight(Heightmap.Types.OCEAN_FLOOR, x + dx, z + dz); low = Math.min(low, y); high = Math.max(high, y); }
                if (low < 63 || high > 100) continue;
                Smoke.LOG.info("Eternia smoke: filming at {} {} {}", x, high, z);
                edge = new net.minecraft.world.phys.Vec3(x, high, z - 18);
                server.getPlayerList().getPlayer(id).teleportTo(l, x - 38, high + 18, z + 2, java.util.Set.of(), -90f, 16f, false);
                return;
            }
        });
    }
    private static void tornado(Minecraft mc) {
        if (!Boolean.getBoolean("eternia.smoke.still") && t >= 24 * SECOND && t < 47 * SECOND) Screenshot.grab(mc.gameDirectory, String.format("weather-woods-%03d.png", t - 24 * SECOND + 1), mc.gameRenderer.mainRenderTarget(), 1, m -> {});
        if (t > 9 * SECOND && t < 46 * SECOND && t % SECOND == 0 && System.getProperty("eternia.smoke.weather").endsWith("storm")) op("weather thunder");   // the seasons may end it
        if (t > 1) { mc.player.getAbilities().flying = true; mc.player.setDeltaMovement(net.minecraft.world.phys.Vec3.ZERO); }
        switch (t++) {
            case 0 -> {
                mc.gui.setScreen(null); mc.getWindow().setWindowed(1280, 720);
                for (String c : new String[]{"gamemode creative", "weather clear", "season set summer", "time set 5000", "gamerule advance_time false", "gamerule advance_weather false", "gamerule spawn_mobs false", "effect clear @s", "kill @e[type=!player]"}) op(c);
                woods(mc);
            }
            case 14 * SECOND -> { if (!mc.gui.hud.isHidden()) mc.gui.hud.toggle(); op("kill @e[type=!player]"); mc.gui.hud.getChat().clearMessages(true); }
            case 18 * SECOND -> { shot(mc, "woods-before"); rate(mc, ""); }
            case 23 * SECOND -> { rate(mc, "before the tornado");
                var server = mc.getSingleplayerServer(); server.execute(() -> { var p = server.getPlayerList().getPlayers().getFirst(); p.setYRot(0); eternia.world.Twister.start(p, edge, false); p.setYRot(-90);
                    var l = server.overworld(); for (int i = 0; i < 4; i++) op(String.format("summon minecraft:husk %d %d %d {Silent:1b}", (int) edge.x - 6, l.getHeight(Heightmap.Types.MOTION_BLOCKING, (int) edge.x - 6, (int) edge.z + 10 + i * 6), (int) edge.z + 10 + i * 6)); }); }
            case 33 * SECOND -> { shot(mc, "woods-tornado"); rate(mc, ""); }
            case 41 * SECOND -> rate(mc, "with a tornado");
            case 23 * SECOND + 10 -> { if (!Boolean.getBoolean("eternia.smoke.still")) { op("tp @s ~-5 ~ ~"); op("tick rate 8"); } }   // time for a picture of every tick
            case 35 * SECOND -> { if (!Boolean.getBoolean("eternia.smoke.still")) op(String.format("tp @s %d %d %d -90 2", (int) edge.x - 21, (int) edge.y + 5, (int) edge.z + 33)); }
            case 47 * SECOND -> op("tick rate 20");
            case 26 * SECOND, 30 * SECOND, 36 * SECOND, 44 * SECOND -> { var server = mc.getSingleplayerServer(); Smoke.LOG.info("Eternia smoke: sights here, tornado tore up {} blocks, server tick {} ms", eternia.world.Twister.torn, server.getAverageTickTimeNanos() / 1e6); }
            case 46 * SECOND -> op("weather clear");
            case 50 * SECOND -> shot(mc, "woods-after");
            case 51 * SECOND -> { Smoke.LOG.info("Eternia UI step done"); mc.stop(); }
            default -> {}
        }
    }
    private static void sky(Minecraft mc) {
        if (t >= 20 * SECOND && t < 32 * SECOND && t % 2 == 0) Screenshot.grab(mc.gameDirectory, String.format("weather-sky-%03d.png", t / 2 - 10 * SECOND + 1), mc.gameRenderer.mainRenderTarget(), 1, m -> {});
        switch (t++) {
            case 0 -> {
                mc.gui.setScreen(null); mc.getWindow().setWindowed(1280, 720);
                for (String c : new String[]{"gamemode creative", "weather rain", "season set spring", "time set 2500", "gamerule advance_time false", "gamerule advance_weather false", "gamerule spawn_mobs false", "effect clear @s", "kill @e[type=!player]"}) op(c);
                valley(mc);
            }
            case 14 * SECOND -> { if (!mc.gui.hud.isHidden()) mc.gui.hud.toggle(); op("kill @e[type=!player]"); mc.gui.hud.getChat().clearMessages(true); op("tp @s ~ ~ ~ 0 -12"); }
            case 21 * SECOND -> up(mc, "spell_fire_bolt");
            case 23 * SECOND -> op("tp @s ~ ~ ~ 0 -12");
            case 33 * SECOND -> { op("weather clear"); op("skillweather clear"); }
            case 38 * SECOND -> up(mc, "spell_water_jet");
            case 40 * SECOND -> op("tp @s ~ ~ ~ 0 5");
            case 46 * SECOND -> { shot(mc, "sky-drizzle"); cast(mc, "spell_blizzard"); }
            case 49 * SECOND -> up(mc, "spell_water_jet");
            case 51 * SECOND -> op("tp @s ~ ~ ~ 0 5");
            case 60 * SECOND -> shot(mc, "sky-snow");
            case 62 * SECOND -> { Smoke.LOG.info("Eternia UI step done"); mc.stop(); }
            default -> {}
        }
    }

    static void tick(Minecraft mc) {
        if (++ticks < 640 || mc.gui.overlay() != null) return;
        SkillWeatherClient.anyFrameRate = true;
        // The clip: ten pictures a second of an ice skill spreading, then a fire skill melting it.
        int from = 100 * SECOND;
        if (!SKY && !SHOW && t > from && t <= from + 24 * SECOND && t % 2 == 0) Screenshot.grab(mc.gameDirectory, String.format("weather-clip-%03d.png", (t - from) / 2), mc.gameRenderer.mainRenderTarget(), 1, m -> {});
        if (SKY) { sky(mc); return; }
        if (System.getProperty("eternia.smoke.weather", "").startsWith("tornado")) { tornado(mc); return; }
        if (SHOW) { show(mc); return; }
        switch (t++) {
            case 0 -> {
                mc.gui.setScreen(null); mc.getWindow().setWindowed(1280, 720);
                mc.options.framerateLimit().set(260);
                for (String c : new String[]{"gamemode creative", "weather clear", "season set spring", "time set 2500", "gamerule advance_time false", "gamerule advance_weather false", "gamerule spawn_mobs false", "effect clear @s", "kill @e[type=!player]"}) op(c);
                valley(mc);
            }
            case 10 * SECOND -> { if (!mc.gui.hud.isHidden()) mc.gui.hud.toggle(); op("kill @e[type=!player]"); mc.gui.hud.getChat().clearMessages(true); }
            case 12 * SECOND -> { shot(mc, "0-before"); rate(mc, ""); }
            case 16 * SECOND -> { rate(mc, "nothing"); cast(mc, "spell_blizzard"); }
            case 21 * SECOND -> shot(mc, "1-ice-5s");
            case 40 * SECOND -> { shot(mc, "2-ice-25s"); rate(mc, ""); }
            case 44 * SECOND -> { rate(mc, "ice skill weather"); op("weather rain"); }
            case 52 * SECOND -> { shot(mc, "3-ice-in-rain"); rate(mc, ""); }
            case 56 * SECOND -> { rate(mc, "rain turned to snow by the ice skill"); op("skillweather clear"); }
            case 58 * SECOND -> { shot(mc, "4-plain-rain"); rate(mc, ""); }
            case 62 * SECOND -> { rate(mc, "vanilla rain"); cast(mc, "spell_meteor"); }
            case 70 * SECOND -> { shot(mc, "5-fire-in-rain"); rate(mc, ""); }
            case 74 * SECOND -> { rate(mc, "rain stopped by the fire skill"); op("weather clear"); op("skillweather clear"); }
            case 75 * SECOND -> { op("season set winter"); snow(mc); }
            case 77 * SECOND -> { shot(mc, "6-winter-before"); cast(mc, "spell_flame_wall"); }
            case 92 * SECOND -> { shot(mc, "7-winter-after-fire"); op("season set spring"); op("skillweather clear"); op("fill ~-30 ~-3 ~-30 ~30 ~4 ~30 air replace snow"); op("fill ~-30 ~-3 ~-30 ~30 ~-1 ~30 water replace ice"); }
            case 95 * SECOND -> { mc.player.getAbilities().flying = true; mc.player.onUpdateAbilities(); op("tp @s ~ ~5 ~-5 0 32"); }
            case 102 * SECOND -> cast(mc, "spell_blizzard");
            case 115 * SECOND -> cast(mc, "spell_flame_wall");
            default -> {}
        }
        if (t == 125 * SECOND) { Smoke.LOG.info("Eternia UI step done"); mc.stop(); }
    }
}
