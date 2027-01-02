package eternia.dev;

import eternia.race.DragonLook;
import java.util.List;
import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;

/**
 * Test pictures of the half-dragon look, only with -Deternia.dragonlook=true in a singleplayer world (and -Deternia.dragonbirths=true for the births alone, with -Deternia.beasts=true for Beastkind). Makes the player
 * a half-dragon through the real race data and wing skill, then saves run/screenshots/dragon-*.png.
 */
@EventBusSubscriber(modid = "eternia", value = Dist.CLIENT)
final class DragonLookShots {
    private DragonLookShots() {}
    private static final boolean ACTIVE = Boolean.getBoolean("eternia.dragonlook");
    private static final List<String> KEYS = List.of("fire", "light", "darkness", "air", "earth", "lightning", "water", "ice", "thunder", "acid", "psychic", "poison");
    private static int ticks;
    /** Turns the body away from the camera, for three-quarter views. */
    private static float turn;

    @SubscribeEvent static void tick(ClientTickEvent.Post e) {
        var mc = Minecraft.getInstance();
        if (!ACTIVE || mc.player == null || mc.level == null) return;
        if (turn != 0) { mc.player.yBodyRot = mc.player.yBodyRotO = mc.player.getYRot() + turn; mc.player.yHeadRot = mc.player.yHeadRotO = mc.player.getYRot() + turn * .7f; }
        int t = ++ticks;
        if (t % 20 != 0) return;
        switch (t / 20) {
            case 2 -> server(mc, p -> {
                var d = eternia.artisans.PlayerPoints.journal(p);
                d.putBoolean("created", true); d.putString("race", "dragon");
                for (int i = 0; i < 500 && eternia.dragonkind.TaoAffinity.of(p) != eternia.dragonkind.TaoAffinity.FIRE; i++) eternia.artisans.PlayerWord.reroll(p);
                eternia.artisans.PlayerPoints.save(p);
                eternia.race.Physiology.grant(p);
            });
            case 6 -> {
                for (String c : List.of("time set 2000", "gamerule advance_time false", "weather clear", "gamemode creative", "clear @s", "difficulty peaceful", "tp @s ~ 150 ~ 180 6",
                    "fill ~-12 149 ~-12 ~12 149 ~12 minecraft:grass_block")) SmokeClient.op(mc, c);
                hud(mc, true);
                mc.options.fov().set(50);
                mc.options.setCameraType(CameraType.THIRD_PERSON_BACK);
            }
            case 9 -> { if (Boolean.getBoolean("eternia.dragonbirths")) { SmokeClient.op(mc, "kill @e[type=!player]"); SmokeClient.op(mc, "fillbiome ~-16 168 ~-16 ~16 191 ~16 minecraft:desert"); mc.options.fov().set(45); server(mc, p -> births(p, 205)); ticks = 28 * 20; mc.options.setCameraType(CameraType.FIRST_PERSON); } else SmokeClient.op(mc, "tp @s ~ 150 ~ 180 16"); }
            case 11 -> { shot(mc, "back"); turn = 45; }
            case 12 -> { shot(mc, "back-side"); turn = 90; }
            case 13 -> { shot(mc, "side"); mc.options.setCameraType(CameraType.THIRD_PERSON_FRONT); turn = 25; }
            case 14 -> { shot(mc, "front"); turn = 25; server(mc, p -> eternia.race.Physiology.act(p, "wings")); }
            case 16 -> { shot(mc, "front-open"); mc.options.setCameraType(CameraType.THIRD_PERSON_BACK); turn = 35; }
            case 17 -> { shot(mc, "back-open"); turn = 60; mc.options.keyShift.setDown(true); }
            case 18 -> { shot(mc, "crouch"); mc.options.keyShift.setDown(false); turn = 0; }
            case 19 -> { SmokeClient.op(mc, "tp @s ~ 170 ~ 200 14"); mc.player.getAbilities().flying = true; mc.player.onUpdateAbilities(); mc.options.keyUp.setDown(true); turn = 30; }
            case 20 -> shot(mc, "fly-1");
            case 21 -> { shot(mc, "fly-2"); mc.options.keyUp.setDown(false); turn = 0; }
            case 22 -> { SmokeClient.op(mc, "item replace entity @s armor.chest with minecraft:diamond_chestplate"); SmokeClient.op(mc, "item replace entity @s armor.legs with minecraft:diamond_leggings");
                SmokeClient.op(mc, "item replace entity @s armor.head with minecraft:diamond_helmet"); turn = 40; }
            case 23 -> { shot(mc, "armour"); SmokeClient.op(mc, "item replace entity @s armor.chest with minecraft:elytra"); }
            case 24 -> { shot(mc, "elytra"); turn = 0; SmokeClient.op(mc, "item replace entity @s armor.chest with minecraft:air"); mc.options.setCameraType(CameraType.FIRST_PERSON); mc.options.fov().set(70); hud(mc, false); }
            case 26 -> { shot(mc, "first-person"); hud(mc, true); mc.options.fov().set(60); server(mc, DragonLookShots::lineup); }
            case 29 -> { if (!Boolean.getBoolean("eternia.dragonbirths")) shot(mc, "affinities"); server(mc, p -> births(p, 205)); }
            case 32 -> { shot(mc, "births-front"); server(mc, p -> births(p, 20)); }
            case 35 -> { shot(mc, "births-back"); }
            case 36 -> { Smoke.LOG.info("Eternia dragon pictures done"); mc.stop(); }
            default -> {}
        }
    }

    /** Twelve mannequins, one for each Tao affinity, wings open. */
    private static void lineup(ServerPlayer p) {
        var level = p.level();
        p.teleportTo(level, p.getX(), 180, p.getZ(), java.util.Set.of(), 0, 8, false);
        p.getAbilities().flying = true;
        p.onUpdateAbilities();
        for (int i = 0; i < KEYS.size(); i++) {
            var m = net.minecraft.world.entity.EntityTypes.MANNEQUIN.create(level, net.minecraft.world.entity.EntitySpawnReason.COMMAND);
            if (m == null) return;
            int row = i / 6;
            m.snapTo(p.getX() + 12.5 - (i % 6) * 5, 181 - row * 3.4, p.getZ() + 13, 0, 0);
            m.setNoGravity(true);
            m.setYBodyRot(row == 0 ? 25 : -25); m.setYHeadRot(row == 0 ? 25 : -25);
            m.setData(DragonLook.TYPE, new DragonLook(KEYS.get(i), true));
            level.addFreshEntity(m);
        }
    }

    /** One mannequin for every birth of Dragonkind, in the size it has. */
    private static void births(ServerPlayer p, float turn) {
        var level = p.level();
        level.getEntitiesOfClass(net.minecraft.world.entity.decoration.Mannequin.class, p.getBoundingBox().inflate(80)).forEach(net.minecraft.world.entity.Entity::discard);
        p.teleportTo(level, p.getX(), 180, p.getZ(), java.util.Set.of(), 0, 6, false);
        p.getAbilities().flying = true;
        p.onUpdateAbilities();
        p.setDeltaMovement(net.minecraft.world.phys.Vec3.ZERO);
        if (Boolean.getBoolean("eternia.coats")) { coats(p, turn); return; }
        if (Boolean.getBoolean("eternia.beasts")) { beasts(p, turn); return; }
        var kinds = eternia.race.DragonKind.values();
        String[] of = {"fire", "earth", "poison", "water", "lightning", "psychic", "acid", "air", "darkness"};
        for (int i = 0; i < kinds.length; i++) {
            var m = net.minecraft.world.entity.EntityTypes.MANNEQUIN.create(level, net.minecraft.world.entity.EntitySpawnReason.COMMAND);
            if (m == null) return;
            m.snapTo(p.getX() + 5 - (i % 5) * 2.5, 181.2 - (i / 5) * 3, p.getZ() + 8.5, 0, 0);
            m.setNoGravity(true);
            m.setYBodyRot(turn); m.setYHeadRot(turn);
            m.getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.SCALE).setBaseValue(1 + kinds[i].size);
            m.setData(DragonLook.TYPE, new DragonLook(of[i], false, 3, kinds[i].id()));
            level.addFreshEntity(m);
        }
    }

    /** The same for Beastkind, and the two that have another form. */
    private static void beasts(ServerPlayer p, float turn) {
        var kinds = eternia.race.BeastKind.values();
        for (int i = 0; i < kinds.length + 2; i++) {
            var m = net.minecraft.world.entity.EntityTypes.MANNEQUIN.create(p.level(), net.minecraft.world.entity.EntitySpawnReason.COMMAND);
            if (m == null) return;
            var k = i < kinds.length ? kinds[i] : i == kinds.length ? eternia.race.BeastKind.WEREWOLF : eternia.race.BeastKind.HAWKFOLK;
            m.snapTo(p.getX() + 5 - (i % 5) * 2.5, 181.2 - (i / 5) * 3, p.getZ() + 8.5, 0, 0);
            m.setNoGravity(true);
            m.setYBodyRot(turn); m.setYHeadRot(turn);
            m.setData(eternia.race.RaceLook.TYPE, "beast:" + k.id() + (i < kinds.length ? "" : ":form"));
            p.level().addFreshEntity(m);
        }
    }

    /** What can be chosen at the mirror: every Beastkind birth and a half-dragon, each row with the next coat and shape. From behind: the coats after those. */
    private static void coats(ServerPlayer p, float turn) {
        var kinds = eternia.race.BeastKind.values();
        for (int i = 0; i < (kinds.length + 1) * 3; i++) {
            var m = net.minecraft.world.entity.EntityTypes.MANNEQUIN.create(p.level(), net.minecraft.world.entity.EntitySpawnReason.COMMAND);
            if (m == null) return;
            int n = i % (kinds.length + 1), row = i / (kinds.length + 1);
            m.snapTo(p.getX() + 6.4 - n * 1.6, 182.2 - row * 2.5, p.getZ() + 9, 0, 0);
            m.setNoGravity(true);
            m.setYBodyRot(turn); m.setYHeadRot(turn);
            if (n < kinds.length) m.setData(eternia.race.RaceLook.TYPE, "beast:" + kinds[n].id()); else m.setData(DragonLook.TYPE, new DragonLook("fire", false));
            m.setData(eternia.race.RaceLook.STYLE, row << eternia.race.Coat.SHAPE | (turn > 100 ? row + 1 : row + 4) << eternia.race.Coat.COAT);
            p.level().addFreshEntity(m);
        }
    }

    private static void server(Minecraft mc, java.util.function.Consumer<ServerPlayer> work) {
        var server = mc.getSingleplayerServer();
        var id = mc.player.getUUID();
        if (server != null) server.execute(() -> { var p = server.getPlayerList().getPlayer(id); if (p != null) work.accept(p); });
    }

    private static void hud(Minecraft mc, boolean hidden) { if (mc.gui.hud.isHidden() != hidden) mc.gui.hud.toggle(); }

    private static void shot(Minecraft mc, String name) {
        Screenshot.grab(mc.gameDirectory, "dragon-" + name + ".png", mc.gameRenderer.mainRenderTarget(), 1, m -> Smoke.LOG.info("Eternia dragon picture {}", name));
    }
}
