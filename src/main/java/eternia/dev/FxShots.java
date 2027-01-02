package eternia.dev;

import eternia.power.Vfx;
import eternia.vfx.SpellFx;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.phys.Vec3;

/**
 * Local pictures of the kinds of spell effect side by side, by day and by night (launch test plus -Deternia.smoke.fx=all, or
 * a list such as fire-beam,ice-field): run/screenshots/fx-NAME-TICK.png. Not part of the CI launch test.
 */
final class FxShots {
    private FxShots() {}
    static final boolean ACTIVE = System.getProperty("eternia.smoke.fx") != null;
    private static final List<Integer> AT = List.of(3, 8, 14);
    private static int ticks, t = -1, which, shown = -1; private static boolean night; private static BlockPos spot;

    private interface Scene { void play(ServerLevel l, Vec3 at); }
    private record Shot(String name, Scene scene) {}
    private static void fx(ServerLevel l, Vec3 at, int kind, Vfx.Theme th, double heat, float size, int life, Vec3 dir, float length) {
        SpellFx.spawn(l, at, kind, Vfx.shade(th, heat), size, life, dir, length, th.ordinal());
    }
    private static void raw(ServerLevel l, Vec3 at, int kind, int rgb, float size, int life, Vec3 dir, float length, Vfx.Theme th) { SpellFx.spawn(l, at, kind, rgb, size, life, dir, length, th); }
    private static Shot line(String name, int kind, Vfx.Theme th, double heat, float width, int life) {
        return new Shot(name, (l, at) -> { fx(l, at.add(-6, 0, 0), SpellFx.CIRCLE, th, heat, 1.55f, 20, null, 0); fx(l, at.add(-6, 1.3, 0), kind, th, heat, width, life, new Vec3(1, 0, 0), 11); });
    }
    private static Shot area(String name, int kind, Vfx.Theme th, double heat, float r) { return new Shot(name, (l, at) -> fx(l, at, kind, th, heat, r, 26, null, 0)); }
    private static Shot fan(String name, int kind, Vfx.Theme th) { return new Shot(name, (l, at) -> fx(l, at.add(0, .2, -3), kind, th, .3, 6, 18, new Vec3(0, 0, 1), 0)); }
    private static final List<Shot> ALL = List.of(
        line("fire-beam", SpellFx.BEAM, Vfx.Theme.FIRE, .3, .3f, 16), line("fire-ember", SpellFx.EMBER, Vfx.Theme.FIRE, .3, .24f, 16),
        line("blue-arc", SpellFx.ARC, Vfx.Theme.LIGHTNING, .3, .24f, 16), line("water-jet", SpellFx.JET, Vfx.Theme.WATER, .3, .24f, 16),
        line("dark-dart", SpellFx.DART, Vfx.Theme.DARK, .3, .24f, 16), line("sound-rings", SpellFx.RESONATE, Vfx.Theme.SOUND, .3, .24f, 16),
        line("wind-dart", SpellFx.DART, Vfx.Theme.WIND, .3, .24f, 16), line("light-dart", SpellFx.DART, Vfx.Theme.LIGHT, .3, .24f, 16), line("space-dart", SpellFx.DART, Vfx.Theme.SPACE, .3, .24f, 16), line("gravity-dart", SpellFx.DART, Vfx.Theme.GRAVITY, .3, .24f, 16),
        line("acid-dart", SpellFx.DART, Vfx.Theme.ACID, .3, .24f, 16), line("healing-dart", SpellFx.DART, Vfx.Theme.HEALING, .3, .24f, 16), line("poison-dart", SpellFx.DART, Vfx.Theme.POISON, .3, .24f, 16), line("psychic-dart", SpellFx.DART, Vfx.Theme.PSYCHIC, .3, .24f, 16),
        area("fire-field", SpellFx.FLAME, Vfx.Theme.FIRE, .3, 5), area("ice-field", SpellFx.FROST, Vfx.Theme.ICE, .3, 5),
        area("storm", SpellFx.STORM, Vfx.Theme.LIGHTNING, .7, 5), area("gravity-vortex", SpellFx.VORTEX, Vfx.Theme.GRAVITY, .3, 5),
        area("meteor", SpellFx.METEOR, Vfx.Theme.FIRE, .3, 5), area("poison-cloud", SpellFx.CLOUD, Vfx.Theme.POISON, .3, 5),
        area("earth-fracture", SpellFx.FRACTURE, Vfx.Theme.EARTH, .3, 5), area("ground-slam", SpellFx.WAVE, Vfx.Theme.PHYSICAL, .3, 5),
        area("light-field", SpellFx.FIELD, Vfx.Theme.LIGHT, .3, 5), area("space-field", SpellFx.FIELD, Vfx.Theme.SPACE, .3, 5),
        fan("slash", SpellFx.SLASH_FAN, Vfx.Theme.PHYSICAL), fan("psychic-fan", SpellFx.FAN, Vfx.Theme.PSYCHIC),
        new Shot("strike", (l, at) -> fx(l, at.add(0, 1, 0), SpellFx.STRIKE, Vfx.Theme.PHYSICAL, .3, .8f, 10, new Vec3(1, 0, 0), 0)),
        area("ice-ward", SpellFx.WARD, Vfx.Theme.ICE, .3, 1.3f), area("healing", SpellFx.MEND, Vfx.Theme.HEALING, .3, 1.2f), area("aura", SpellFx.AURA, Vfx.Theme.ACID, .3, 1),
        new Shot("flash-pillar", (l, at) -> { fx(l, at, SpellFx.PILLAR, Vfx.Theme.LIGHTNING, .7, .5f, 18, null, 12); fx(l, at.add(0, 1, 0), SpellFx.FLASH, Vfx.Theme.LIGHTNING, .7, 2, 14, null, 0); fx(l, at, SpellFx.RING, Vfx.Theme.LIGHTNING, .7, 5, 18, null, 0); }),
        new Shot("x-fountain", (l, at) -> { raw(l, at, SpellFx.FIELD, 0x7fd8ff, 6, 40, null, 0, Vfx.Theme.WATER); raw(l, at, SpellFx.PILLAR, 0x7fd8ff, .7f, 40, null, 4, Vfx.Theme.WATER); }),
        new Shot("x-light", (l, at) -> raw(l, at.add(-6, 1.3, 0), SpellFx.BEAM, 0xfff0a0, .3f, 20, new Vec3(1, 0, 0), 12, Vfx.Theme.LIGHT)),
        new Shot("x-string", (l, at) -> { for (int i = -1; i < 2; i++) raw(l, at.add(-6, 2.6 + i * .5, i), SpellFx.CORD, 0xf0e0b8, .14f, 20, new Vec3(1, -.12, 0), 8, Vfx.Theme.PHYSICAL); }),
        new Shot("x-warning", (l, at) -> { raw(l, at.add(-3, .1, 0), SpellFx.ZONE, 0xffb84a, 2.5f, 20, null, 0, Vfx.Theme.PHYSICAL); raw(l, at.add(1, .3, -3), SpellFx.PATH, 0xffb84a, .3f, 20, new Vec3(.4, 0, 1), 8, Vfx.Theme.PHYSICAL); }),
        new Shot("x-spring", (l, at) -> raw(l, at, SpellFx.PILLAR, 0x9be36b, 1.5f, 40, null, 20, Vfx.Theme.HEALING)),
        new Shot("x-blades", (l, at) -> { for (int i = -2; i < 3; i++) raw(l, at.add(i * 2, 0, i % 2), SpellFx.RAIN_LANCE, 0x7feaf2, .3f, 24, null, 18, Vfx.Theme.PHYSICAL); }),
        new Shot("x-party", (l, at) -> eternia.fun.Fun.confetti(l, at.add(0, 1, 4), 150)),
        new Shot("x-gift", (l, at) -> { var g = eternia.fun.Fun.PRESENT.get().create(l, net.minecraft.world.entity.EntitySpawnReason.EVENT); g.snapTo(at.x - 1, at.y + .2, at.z + 5, 0, 0); l.addFreshEntity(g); raw(l, at.add(-1, 0, 5), SpellFx.GIFT, 0xffd75e, 1.5f, 30, null, 0, Vfx.Theme.LIGHT); }),
        new Shot("x-pillars", (l, at) -> { var of = new Vfx.Theme[]{Vfx.Theme.FIRE, Vfx.Theme.LIGHT, Vfx.Theme.WATER, Vfx.Theme.WIND, Vfx.Theme.EARTH, Vfx.Theme.LIGHTNING}; for (int i = 0; i < of.length; i++) fx(l, at.add(i * 2.4 - 6, 0, -1), SpellFx.PILLAR, of[i], .3, .7f, 24, null, 6); }),
        new Shot("sphere", (l, at) -> fx(l, at.add(0, 1.2, 0), SpellFx.SPHERE, Vfx.Theme.FIRE, .7, 1.6f, 18, null, 0)));

    private static final boolean OWN = Boolean.getBoolean("eternia.smoke.fx.own");   // cast by the camera itself
    /** The settings page, reached the way a player does: the button under Options. */
    private static void menu(Minecraft mc) {
        if (t == 220) mc.gui.setScreen(new net.minecraft.client.gui.screens.options.OptionsScreen(null, mc.options));
        if (t == 240) shot(mc, "menu-options");
        if (t == 245) for (var c : mc.gui.screen().children()) if (c instanceof net.minecraft.client.gui.components.Button b && b.getMessage().getString().equals("Eternia Visuals")) { Smoke.LOG.info("Eternia smoke: visuals button found"); b.onPress(null); break; }
        if (t == 265) shot(mc, "menu-visuals");
        if (t == 270) for (var c : mc.gui.screen().children()) if (c instanceof net.minecraft.client.gui.components.Button b && b.getMessage().getString().equals("Slow PC")) { b.onPress(null); break; }
        if (t == 290) shot(mc, "menu-slow");
        if (t == 300) { Smoke.LOG.info("Eternia UI step done"); mc.stop(); }
    }
    private static int frames; private static long began; private static boolean counting;
    /** Frames a second with a fight's worth of effects, at each quality; the first round has none. */
    private static void bench(Minecraft mc) {
        if (!counting) { counting = true; net.neoforged.neoforge.common.NeoForge.EVENT_BUS.addListener((net.neoforged.neoforge.client.event.RenderFrameEvent.Pre e) -> frames++); mc.options.framerateLimit().set(260); }
        int round = (t - 220) / 160, at = (t - 220) % 160; if (t < 220) return;
        if (at == 0) { if (round > 4) { Smoke.LOG.info("Eternia UI step done"); mc.stop(); return; } if (round > 0) eternia.vfx.VisualSettings.test(round - 1); }
        if (at == 40) { frames = 0; began = System.nanoTime(); }
        if (at == 159) Smoke.LOG.info("Eternia smoke: effects bench {} {} fps", round == 0 ? "none" : eternia.vfx.VisualSettings.Quality.values()[round - 1], Math.round(frames / ((System.nanoTime() - began) / 1e9)));
        if (round > 0 && t % 4 == 0) { var s = ALL.get(t / 4 * 7 % ALL.size()); mc.getSingleplayerServer().execute(() -> s.scene.play(mc.getSingleplayerServer().overworld(), Vec3.atBottomCenterOf(spot.offset(t % 9 - 4, 0, t % 7 - 3)))); }
    }
    private static void shot(Minecraft mc, String name) { Screenshot.grab(mc.gameDirectory, "fx-" + name + ".png", mc.gameRenderer.mainRenderTarget(), 1, m -> {}); }
    private static void op(String c) { SmokeClient.op(Minecraft.getInstance(), c); }

    static void tick(Minecraft mc) {
        if (++ticks < 640 || mc.gui.overlay() != null) return;
        String want = System.getProperty("eternia.smoke.fx");
        var list = ALL.stream().filter(s -> want.equals("all") || List.of(want.split(",")).contains(s.name)).toList();
        var server = mc.getSingleplayerServer();
        mc.player.getAbilities().flying = true; mc.player.setDeltaMovement(Vec3.ZERO);
        t++;
        if (t == 0) {
            eternia.world.SkillWeatherClient.anyFrameRate = true;
            mc.gui.setScreen(null); mc.getWindow().setWindowed(960, 540); mc.options.renderDistance().set(6);
            for (String c : new String[]{"gamemode creative", "weather clear", "season set summer", "time set 5000", "gamerule advance_time false", "gamerule advance_weather false", "gamerule spawn_mobs false", "effect clear @s", "kill @e[type=!player]"}) op(c);
            server.execute(() -> {
                var l = server.overworld(); spot = new BlockPos(400, 121, 400);
                for (int i = -24; i <= 24; i++) for (int j = -24; j <= 30; j++) l.setBlock(spot.offset(i, -1, j), net.minecraft.world.level.block.Blocks.GRASS_BLOCK.defaultBlockState(), 2);
                op("tp @s 400.5 124.6 411.5 facing 400.5 122.0 400.5");
            });
        }
        if (t == 180) { op("gamemode spectator"); if (!mc.gui.hud.isHidden()) mc.gui.hud.toggle(); op("kill @e[type=!player]"); op("summon minecraft:vindicator 402.5 121 400.5 {NoAI:1b,Rotation:[0f,0f],NeoForgeData:{eternia_awakened:-1}}"); }
        if (!list.isEmpty()) for (var e : mc.level.entitiesForRendering()) if (t > 200 && e instanceof SpellFx f && (OWN || f.position().closerThan(Vec3.atCenterOf(spot), 12)) && AT.contains(f.tickCount) && shown != f.tickCount) {
            shown = f.tickCount; int n = f.tickCount;
            Screenshot.grab(mc.gameDirectory, "fx-" + (night ? "night-" : "day-") + list.get(which).name + "-" + (n < 10 ? "0" : "") + n + ".png", mc.gameRenderer.mainRenderTarget(), 1, m -> {});
        }
        if (OWN && t == 185) op("tp @s 400.5 121 409.5 180 0");
        if (want.equals("menu")) { menu(mc); return; }
        if (want.equals("bench")) { bench(mc); return; }
        if (t < 220 || (t - 220) % 32 != 0) return;
        int k = (t - 220) / 32;
        if (k >= list.size() * 2) { Smoke.LOG.info("Eternia UI step done"); mc.stop(); return; }
        if (k == list.size()) op("time set 18000");
        night = k >= list.size(); which = k % list.size(); shown = -1;
        server.execute(() -> {
            var l = server.overworld(); var p = server.getPlayerList().getPlayers().getFirst(); var th = Vfx.Theme.FIRE; Vec3 look = p.getLookAngle(), eye = p.getEyePosition().add(0, -.28, 0);
            if (!OWN) list.get(which).scene.play(l, Vec3.atBottomCenterOf(spot));
            else if (which % 4 == 0) { fx(l, p.position(), SpellFx.CIRCLE, th, .3, 1.55f, 20, null, 0); fx(l, eye, SpellFx.BEAM, th, .3, .15f, 16, look, 9); }
            else if (which % 4 == 1) fx(l, p.position(), SpellFx.FLAME, th, .3, 5, 26, null, 0);
            else if (which % 4 == 2) fx(l, p.position(), SpellFx.WARD, Vfx.Theme.ICE, .3, 1.3f, 26, null, 0);
            else fx(l, p.position().add(0, .2, 0), SpellFx.SLASH_FAN, Vfx.Theme.PHYSICAL, .3, 4, 18, look, 0);
        });
    }
}
