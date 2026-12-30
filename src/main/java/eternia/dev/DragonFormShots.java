package eternia.dev;

import eternia.race.DragonForm;
import eternia.race.DragonLook;
import eternia.race.Physiology;
import eternia.race.PlaytestRace;
import java.util.List;
import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;

/** Test pictures of Dragonification, only with -Deternia.dragonform=true in a singleplayer world: run/screenshots/form-*.png. */
@EventBusSubscriber(modid = "eternia", value = Dist.CLIENT)
final class DragonFormShots {
    private DragonFormShots() {}
    private static final boolean ACTIVE = Boolean.getBoolean("eternia.dragonform");
    private static final List<String> KEYS = List.of("ice", "lightning", "light", "darkness", "water", "psychic", "earth", "poison");
    private static final List<String> BUILDS = List.of("reaver", "blitzer", "powerhouse", "tank");
    private static int ticks;
    private static float turn;

    @SubscribeEvent static void tick(ClientTickEvent.Post e) {
        var mc = Minecraft.getInstance();
        if (!ACTIVE || mc.player == null || mc.level == null) return;
        if (turn != 0) { mc.player.yBodyRot = mc.player.yBodyRotO = mc.player.getYRot() + turn; mc.player.yHeadRot = mc.player.yHeadRotO = mc.player.getYRot() + turn * .8f; }
        int t = ++ticks;
        if (t % 10 != 0) return;
        switch (t / 10) {
            case 4 -> server(mc, p -> eternia.artisans.PlayerPoints.journal(p).putBoolean("created", true));
            case 10 -> {
                for (String c : List.of("time set 2000", "gamerule advance_time false", "weather clear", "gamemode survival", "clear @s", "tp @s ~ 150 ~ 180 10",
                    "fill ~-14 149 ~-14 ~14 149 ~14 minecraft:grass_block")) SmokeClient.op(mc, c);
                hud(mc, true);
                mc.options.fov().set(60);
            }
            case 16 -> { server(mc, p -> { PlaytestRace.become(p, "dragon"); eternia.artisans.PlayerPoints.journal(p).putString("dragonLast", "fire"); PlaytestRace.trainFlight(p); PlaytestRace.dragon(p); }); mc.options.setCameraType(CameraType.THIRD_PERSON_BACK); }
            case 18 -> { shot(mc, "back"); turn = 50; }
            case 20 -> { shot(mc, "back-side"); mc.options.setCameraType(CameraType.THIRD_PERSON_FRONT); turn = 40; }
            case 22 -> { shot(mc, "front"); turn = 90; mc.options.keyUp.setDown(true); }
            case 23 -> { shot(mc, "walk"); mc.options.keyUp.setDown(false); turn = 60; server(mc, p -> Physiology.act(p, "breath")); }
            case 24 -> shot(mc, "breath-1");
            case 25 -> { shot(mc, "breath-2"); }
            case 29 -> { turn = 0; mc.options.setCameraType(CameraType.FIRST_PERSON); hud(mc, false); server(mc, p -> Physiology.act(p, "breath")); }
            case 30 -> shot(mc, "first-person");
            case 33 -> { hud(mc, true); mc.options.setCameraType(CameraType.THIRD_PERSON_BACK); mc.options.keyJump.setDown(true); mc.player.getAbilities().flying = mc.player.mayFly(); mc.player.onUpdateAbilities(); }
            case 35 -> { mc.options.keyJump.setDown(false); turn = 40; shot(mc, "hover"); mc.options.keyUp.setDown(true); }
            case 37 -> { shot(mc, "fly"); mc.options.keyUp.setDown(false); turn = 0; Smoke.LOG.info("Eternia dragon form flying {}, width {}", mc.player.getAbilities().flying, mc.player.getBbWidth()); }
            case 38 -> server(mc, p -> { Physiology.stopped(p, DragonForm.ID); });
            case 40 -> { shot(mc, "after"); Smoke.LOG.info("Eternia dragon form over, width {}", mc.player.getBbWidth()); server(mc, DragonFormShots::lineup); }
            case 46 -> { shot(mc, "elements"); hud(mc, false); }
            case 47 -> shot(mc, "names");
            case 48 -> { Smoke.LOG.info("Eternia dragon form pictures done"); mc.stop(); }
            default -> {}
        }
    }

    private static void lineup(ServerPlayer p) {
        var level = p.level();
        p.setGameMode(net.minecraft.world.level.GameType.SPECTATOR);
        p.teleportTo(level, p.getX(), 180, p.getZ(), java.util.Set.of(), 0, 8, false);
        for (int i = 0; i < KEYS.size(); i++) {
            var m = net.minecraft.world.entity.EntityTypes.MANNEQUIN.create(level, net.minecraft.world.entity.EntitySpawnReason.COMMAND);
            if (m == null) return;
            int row = i / 4;
            m.snapTo(p.getX() + 9.5 - (i % 4) * 6.4, 180 - row * 4.2, p.getZ() + 9.5, 150, 0);
            m.setNoGravity(true);
            m.setYBodyRot(150); m.setYHeadRot(150);
            m.setData(DragonLook.TYPE, new DragonLook(KEYS.get(i), true));
            m.setData(DragonForm.TYPE, new DragonForm.Look(BUILDS.get(i % 4), 0));
            m.setCustomName(net.minecraft.network.chat.Component.literal(KEYS.get(i)));
            m.setCustomNameVisible(true);
            level.addFreshEntity(m);
        }
    }

    private static void server(Minecraft mc, java.util.function.Consumer<ServerPlayer> work) {
        var server = mc.getSingleplayerServer();
        var id = mc.player.getUUID();
        if (server != null) server.execute(() -> { var p = server.getPlayerList().getPlayer(id); if (p != null) work.accept(p); });
    }
    private static void hud(Minecraft mc, boolean hidden) { if (mc.gui.hud.isHidden() != hidden) mc.gui.hud.toggle(); }
    private static void shot(Minecraft mc, String name) {
        Screenshot.grab(mc.gameDirectory, "form-" + name + ".png", mc.gameRenderer.mainRenderTarget(), 1, m -> Smoke.LOG.info("Eternia dragon picture {}", name));
    }
}
