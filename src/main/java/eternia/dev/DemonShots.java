package eternia.dev;

import eternia.race.DemonKind;
import eternia.race.DemonLook;
import eternia.race.DemonTest;
import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityTypes;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;

/**
 * Test pictures of demonkind, only with -Deternia.demonlook=true in a singleplayer world: the fourteen halos, a demon
 * wearing a ravager, a walk through a wall, the spirit world, the marks on their skin and the White Room page. -Deternia.demonmarks=true takes only the last two. Saves run/screenshots/demon-*.png.
 */
@EventBusSubscriber(modid = "eternia", value = Dist.CLIENT)
final class DemonShots {
    private DemonShots() {}
    private static final boolean ACTIVE = Boolean.getBoolean("eternia.demonlook");
    private static int ticks;

    @SubscribeEvent static void tick(ClientTickEvent.Post e) {
        var mc = Minecraft.getInstance();
        if (!ACTIVE || mc.player == null || mc.level == null || ++ticks % 20 != 0) return;
        if (ticks == 160 && Boolean.getBoolean("eternia.demonmarks")) ticks = 800;
        switch (ticks / 20) {
            case 2 -> server(mc, p -> { eternia.artisans.PlayerPoints.journal(p).putBoolean("created", true); eternia.artisans.PlayerPoints.save(p); });
            case 4 -> {
                mc.gui.setScreen(null);
                for (String c : new String[] {"time set 2000", "gamerule advance_time false", "weather clear", "gamemode creative", "execute in minecraft:overworld run tp @s 0 180 0 0 4",
                    "fill -14 179 -14 14 190 20 minecraft:air", "fill -14 179 -14 14 179 20 minecraft:smooth_stone"}) SmokeClient.op(mc, c);
                mc.options.fov().set(50);
                hud(mc, true);
                SmokeClient.op(mc, "kill @e[type=!player]");
            }
            case 8 -> { SmokeClient.op(mc, "tp @s 0 180 0 0 -4"); mc.options.fov().set(44); server(mc, DemonShots::lineup); }
            case 13 -> shot(mc, "halos");
            case 14 -> { SmokeClient.op(mc, "kill @e[type=minecraft:mannequin]"); SmokeClient.op(mc, "demonkind @s 5 wrath"); SmokeClient.op(mc, "tp @s 0 180 0 0 10"); mc.options.setCameraType(CameraType.THIRD_PERSON_FRONT); mc.options.fov().set(35); }
            case 17 -> { shot(mc, "wrath"); SmokeClient.op(mc, "demonkind @s 1 diablo"); }
            case 19 -> { shot(mc, "diablo"); SmokeClient.op(mc, "demonkind @s 5 pride"); mc.options.fov().set(70); mc.options.setCameraType(CameraType.THIRD_PERSON_BACK); server(mc, p -> DemonTest.wear(p, EntityTypes.RAVAGER)); }
            case 20 -> { worn(mc); shot(mc, "ravager-still"); }
            case 21 -> mc.options.keyUp.setDown(true);
            case 22 -> { worn(mc); shot(mc, "ravager"); mc.options.setCameraType(CameraType.FIRST_PERSON); }
            case 23 -> { shot(mc, "ravager-eyes"); mc.options.keyUp.setDown(false); SmokeClient.op(mc, "gamemode survival"); server(mc, p -> DemonTest.ghost(p, false)); }
            // A ghost walks through a wall two blocks thick.
            case 24 -> { SmokeClient.op(mc, "tp @s 0 180 0 0 0"); SmokeClient.op(mc, "fill -3 180 3 3 184 4 minecraft:stone_bricks"); server(mc, p -> DemonTest.ghost(p, true)); }
            case 26 -> { shot(mc, "before-wall"); mc.options.keyUp.setDown(true); }
            case 29 -> { mc.options.keyUp.setDown(false); Smoke.LOG.info("Eternia demon phasing {}: z {}", mc.player.getZ() > 5 && mc.player.getY() > 179.9 ? "OK" : "FAILED", mc.player.position()); }
            case 30 -> server(mc, p -> { Smoke.LOG.info("Eternia demon phasing on the server: {}", p.position()); DemonTest.ghost(p, false); });
            case 31 -> { SmokeClient.op(mc, "execute in eternia:spirit_world run tp @s 0 140 0 0 15"); SmokeClient.op(mc, "gamemode creative"); mc.player.getAbilities().flying = true; mc.player.onUpdateAbilities(); }
            // The marks: every tier from the front, every pattern from both sides, at night, and on the hand.
            case 40 -> { shot(mc, "spirit-world"); SmokeClient.op(mc, "demonkind @s 5 plain"); SmokeClient.op(mc, "execute in minecraft:overworld run fill -14 180 -14 14 190 20 minecraft:air"); SmokeClient.op(mc, "clear @s"); SmokeClient.op(mc, "execute in minecraft:overworld run tp @s 0 180.5 -1 0 0"); mc.player.getAbilities().flying = true; mc.player.onUpdateAbilities(); mc.options.setCameraType(CameraType.FIRST_PERSON); mc.options.fov().set(40); }
            case 43 -> server(mc, p -> marks(p, false));
            case 45 -> { shot(mc, "marks"); SmokeClient.op(mc, "time set 18000"); }
            case 47 -> { shot(mc, "marks-night"); SmokeClient.op(mc, "time set 2000"); SmokeClient.op(mc, "tp @e[type=minecraft:mannequin] 0 -100 0"); server(mc, p -> marks(p, true)); }
            case 49 -> { shot(mc, "marks-back"); SmokeClient.op(mc, "tp @e[type=minecraft:mannequin] 0 -100 0"); hud(mc, false); }
            case 51 -> { shot(mc, "marks-hand"); server(mc, p -> eternia.race.PlaytestRace.become(p, eternia.race.Vampire.VAMPIRE)); }
            case 53 -> { shot(mc, "vampire-hand"); server(mc, p -> eternia.race.PlaytestRace.become(p, "demon")); mc.options.fov().set(70); eternia.creation.WhiteRoomScreen.previewKind(1); }
            case 55 -> { shot(mc, "white-room"); eternia.codex.Codex.open(eternia.codex.Codex.RACIAL); }
            case 58 -> shot(mc, "codex");
            case 59 -> { Smoke.LOG.info("Eternia demon pictures done"); mc.stop(); }
            default -> {}
        }
    }

    /** Virtues behind and above, Sins in front. */
    private static void lineup(ServerPlayer p) {
        for (var k : DemonKind.values()) {
            if (!k.legend()) continue;
            var m = EntityTypes.MANNEQUIN.create(p.level(), net.minecraft.world.entity.EntitySpawnReason.COMMAND);
            int i = (k.ordinal() - 1) % 7;
            m.snapTo(4.5 - i * 1.5, k.virtue() ? 182.6 : 180, k.virtue() ? 9 : 8, 180, 0);
            m.setNoGravity(true); m.setYBodyRot(180); m.setYHeadRot(180);
            m.setCustomName(Component.literal(k.title)); m.setCustomNameVisible(true);
            m.setData(DemonLook.TYPE, new DemonLook(1, k.id(), false, -1));
            p.level().addFreshEntity(m);
        }
    }

    /** Below: a plain demon of every tier. Above: one Baron of each pattern. */
    private static void marks(ServerPlayer p, boolean back) {
        var kinds = new DemonKind[] {DemonKind.PLAIN, DemonKind.PATIENCE, DemonKind.GREED, DemonKind.DJINN, DemonKind.FAE, DemonKind.DEVIL, DemonKind.DIABLO};
        for (int i = 0; i < 12; i++) {
            boolean tiers = i < 5;
            var m = EntityTypes.MANNEQUIN.create(p.level(), net.minecraft.world.entity.EntitySpawnReason.COMMAND);
            float yaw = back ? 0 : 180;
            m.snapTo(tiers ? 2.6 - i * 1.3 : 3.9 - (i - 5) * 1.3, tiers ? 180 : 182.4, 8, yaw, 0);
            m.setNoGravity(true); m.setYBodyRot(yaw); m.setYHeadRot(yaw);
            m.setData(DemonLook.TYPE, new DemonLook(tiers ? i + 1 : 5, tiers ? "" : kinds[i - 5].id(), false, -1));
            p.level().addFreshEntity(m);
        }
    }

    private static void server(Minecraft mc, java.util.function.Consumer<ServerPlayer> work) {
        var server = mc.getSingleplayerServer();
        var id = mc.player.getUUID();
        if (server != null) server.execute(() -> { var p = server.getPlayerList().getPlayer(id); if (p != null) work.accept(p); });
    }
    private static void worn(Minecraft mc) {
        var look = mc.player.getData(DemonLook.TYPE); var body = mc.level.getEntity(look.host());
        Smoke.LOG.info("Eternia demon wears {}, seen {}, player at {}", body, body != null && mc.getEntityRenderDispatcher().shouldRender(body, mc.gameRenderer.mainCamera().getCullFrustum(), mc.gameRenderer.mainCamera().position().x, mc.gameRenderer.mainCamera().position().y, mc.gameRenderer.mainCamera().position().z, 1), mc.player.position());
    }
    private static void hud(Minecraft mc, boolean hidden) { if (mc.gui.hud.isHidden() != hidden) mc.gui.hud.toggle(); }
    private static void shot(Minecraft mc, String name) { Screenshot.grab(mc.gameDirectory, "demon-" + name + ".png", mc.gameRenderer.mainRenderTarget(), 1, m -> Smoke.LOG.info("Eternia demon picture {}", name)); }
}
