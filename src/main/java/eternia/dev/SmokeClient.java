package eternia.dev;

import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.Minecraft;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonInfo;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Client-only launch-test driver (only with -Deternia.smoke=true). Plays a short script through Minecraft's own
 * keyboard and mouse handlers (the same entry points real input reaches), so key bindings and screen clicks are
 * exercised end to end. Each step logs "Eternia UI step NAME"; the launch script screenshots it.
 * Coordinates assume the test window (854x480 pixels, GUI scale 2).
 */
public final class SmokeClient {
    private SmokeClient() {}
    private static final Logger LOG = LoggerFactory.getLogger("EterniaSmoke");
    private static int ticks = -1;
    /** Page within a step that shows several Codex pages. */
    private static int codexPage;
    /** -Deternia.smoke.step=N starts the script at step N, to look at one thing quickly. */
    private static int step = Integer.getInteger("eternia.smoke.step", 0);
    /** -Deternia.smoke.until=N ends the script just before step N: GitHub runs it in two halves at the same time (.github/smoke.sh). */
    private static final int UNTIL = Integer.getInteger("eternia.smoke.until", -1);
    private static final int SCALE = 2, GW = 427, GH = 240;

    private static net.minecraft.world.phys.Vec3 home; private static float homeYaw;

    /** The jet test: ticks left of two presses of the jump key, and how high the player got. */
    private static int jump; private static double top;

    /** Runs a command as the test player with operator rights, through the integrated server's console. */
    static void op(Minecraft mc, String command) {
        var server = mc.getSingleplayerServer();
        if (server == null || mc.player == null) return;
        String name = mc.player.getName().getString();
        server.execute(() -> server.getCommands().performPrefixedCommand(server.createCommandSourceStack(),
            "execute as " + name + " at @s run " + command));
    }

    /** Back to the overworld spot the test started from, looking slightly down. */
    static void overworld(Minecraft mc) {
        var server = mc.getSingleplayerServer();
        if (server == null || mc.player == null || home == null) return;
        var id = mc.player.getUUID(); var at = home; float yaw = homeYaw;
        server.execute(() -> {
            var p = server.getPlayerList().getPlayer(id);
            if (p != null) { eternia.creation.WhiteRoom.VISITORS.remove(id); p.teleportTo(server.overworld(), at.x, at.y, at.z, java.util.Set.of(), yaw, 12f, false); }
        });
    }

    /** Moves the test player into the White Room through the integrated server (the test has no operator rights). */
    static void whiteRoom(Minecraft mc, double x, double y, double z, float yaw, float pitch) {
        var server = mc.getSingleplayerServer();
        if (server == null || mc.player == null) { LOG.info("Eternia smoke: no integrated server for the White Room shots"); return; }
        var id = mc.player.getUUID();
        server.execute(() -> {
            var p = server.getPlayerList().getPlayer(id);
            var room = server.getLevel(eternia.creation.WhiteRoom.DIMENSION);
            if (p != null && room != null) { eternia.creation.WhiteRoom.VISITORS.add(p.getUUID()); p.teleportTo(room, x, y, z, java.util.Set.of(), yaw, pitch, false); }
        });
    }

    /** Raises the White Room's sky again, so that it reaches the client after The One does. */
    static void lateSky(Minecraft mc) {
        var server = mc.getSingleplayerServer();
        if (server != null) server.execute(() -> eternia.creation.WhiteRoom.testLateSky(server));
    }

    public static void tick(net.neoforged.neoforge.client.event.ClientTickEvent.Post e) {
        var mc = Minecraft.getInstance();
        if (mc.player == null || mc.level == null) return;
        if (RavenShots.ACTIVE) return;
        if (WingShots.ACTIVE) { WingShots.tick(mc); return; }
        if (LawShots.ACTIVE) { LawShots.tick(mc); return; }
        if (StarShots.ACTIVE) { StarShots.tick(mc); return; }
        if (FxShots.ACTIVE) { FxShots.tick(mc); return; }
        if (DisasterShots.ACTIVE) { DisasterShots.tick(mc); return; }
        if (BreathShots.ACTIVE) { BreathShots.tick(mc); return; }
        if (WeatherShots.ACTIVE) { WeatherShots.tick(mc); return; }
        if (ticks < 0) { ticks = 0; LOG.info("Eternia smoke: effect colours {}", eternia.vfx.Glow.test()); LOG.info("Eternia smoke: key codes J={} K={} R={} mouse left={} right={}  character key bound to {}", InputConstants.KEY_J, InputConstants.KEY_K, InputConstants.KEY_R, InputConstants.MOUSE_BUTTON_LEFT, InputConstants.MOUSE_BUTTON_RIGHT,
            keyName("key.eternia.character")); }
        // Half a second into the skills page step, once it has been drawn: open what the ability always gives, for the screenshot.
        if (step == 15 && codexPage == 0 && ticks % 50 == 10) click(mc, eternia.codex.Codex.contentX() + 60, eternia.codex.Codex.contentY() + 66);
        if (jump > 0) { mc.options.keyJump.setDown(jump > 46 || jump < 40 && jump > 36); jump--; top = Math.max(top, mc.player.getY()); }
        if (++ticks < 700 || ticks % 50 != 0) return;
        int cw = eternia.codex.Codex.contentW(GW), ch = eternia.codex.Codex.contentH(GH);
        int cx = eternia.codex.Codex.contentX(), cy = eternia.codex.Codex.contentY();
        double cs = Math.min(1, Math.min((cw - 8.0) / 358, (ch - 8.0) / 230));
        double ox = cx + (cw - 358 * cs) / 2, oy = cy + (ch - 230 * cs) / 2;
        int[] vigor = eternia.progress.ProgressClient.nodeCentre("hale_vessel", cw);
        int s = step++;
        if (UNTIL >= 0 && s >= UNTIL) { if (s == UNTIL) done(mc); return; }
        // The White Room, in preview (the server already made this test character): each of its five steps.
        if (s < 5) {
            if (s == 0) eternia.creation.WhiteRoomScreen.preview(0, -1, -1);
            else eternia.creation.WhiteRoomScreen.preview(s, s >= 2 ? 1 : -1, s >= 3 ? 0 : -1);
            log(mc, "00-white-room-" + s);
            return;
        }
        if (s == 5) { mc.gui.setScreen(null); }
        switch (s - 5) {
            case 0 -> log(mc, "01-world");
            case 1 -> { key(mc, InputConstants.KEY_J); log(mc, "02-codex-character"); }
            // Allocate a Physical Point on the right arm through the real UI, then save it to the server.
            case 2 -> {
                click(mc, ox + 295 * cs, oy + 61 * cs); // Circuits view: only now are the veins shown and clickable
                click(mc, ox + 56.5 * cs, oy + 108.5 * cs); // a right-arm vein in Aristotle's hit map (AnatomyMap 33,58)
                String pathway = eternia.artisans.CharacterPanel.testState();
                if (!pathway.startsWith("part=2 ") || !pathway.contains("layer=circuits")) throw new IllegalStateException("Right arm pathway not selected: " + pathway);
                click(mc, ox + 202 * cs, oy + 61 * cs); // back to the Physical view
                click(mc, ox + 56.5 * cs, oy + 108.5 * cs); // the same spot is right-arm skin in the Physical view
                String muscle = eternia.artisans.CharacterPanel.testState();
                if (!muscle.startsWith("part=2 ") || !muscle.contains("layer=physical")) throw new IllegalStateException("Right arm muscle not selected: " + muscle);
                LOG.info("Eternia smoke: character {}", muscle); log(mc, "03-right-arm");
            }
            case 3 -> { click(mc, ox + 330 * cs, oy + 144 * cs); LOG.info("Eternia smoke: character after + {}", eternia.artisans.CharacterPanel.testState()); log(mc, "04-arm-plus"); }
            case 4 -> { click(mc, ox + 307 * cs, oy + 217 * cs); log(mc, "05-arm-saved"); }
            case 5 -> { LOG.info("Eternia smoke: character after save {}", eternia.artisans.CharacterPanel.testState()); click(mc, ox + (10 + 2 * 84 + 41) * cs, oy + 33 * cs); log(mc, "06-character-stats"); }
            case 6 -> { section(mc, eternia.codex.Codex.ARTS); LOG.info("Eternia smoke: soul tree cards {}", eternia.progress.ProgressClient.treeCardsForTest()); log(mc, "07-soul-tree"); }
            case 7 -> { move(mc, cx + vigor[0], cy + vigor[1]); log(mc, "08-soul-tree-hover"); }
            case 8 -> { click(mc, cx + vigor[0], cy + vigor[1]); log(mc, "09-soul-tree-bought"); }
            case 9 -> { LOG.info("Eternia smoke: skill glyphs OK {}",eternia.progress.ProgressClient.skillGlyphsForTest()); section(mc, eternia.codex.Codex.SKILLS); LOG.info("Eternia smoke: skills page lists {}", eternia.progress.ProgressClient.skillRowsForTest()); log(mc, "09b-skills"); }
            // The Soul page and its Ascension tab. -Deternia.ascend=true goes through with it, which the rest of the script could not use.
            case 10 -> {
                if (codexPage == 0) { section(mc, eternia.codex.Codex.SOUL); log(mc, "10-soul"); }
                else if (codexPage == 1) {
                    click(mc, cx + 140, cy + 10);
                    String open = ((eternia.codex.Codex) mc.gui.screen()).openPanel();
                    LOG.info("Eternia smoke: ascension tab {}", open.equals("Ascension") ? "OK" : "FAILED " + open); log(mc, "10-soul-ascension");
                }
                else if (codexPage == 2) { op(mc, "gamemode creative @s"); op(mc, "eternia admin ascend ready @s"); log(mc, "10-soul-ready"); }
                else if (codexPage < 5) { int[] b = ((eternia.codex.Codex) mc.gui.screen()).soulButtonForTest(); click(mc, cx + b[0], cy + b[1]); log(mc, "10-soul-press" + codexPage); }
                else if (codexPage == 5) { LOG.info("Eternia smoke: ascended {}", eternia.progress.Ascension.shown); log(mc, "10-soul-free"); }
                else if (codexPage == 6) { section(mc, eternia.codex.Codex.CHARACTER); click(mc, ox + 51 * cs, oy + 33 * cs); log(mc, "10-character-free"); }
                else { click(mc, ox + 51 * cs, oy + 33 * cs); click(mc, ox + 295 * cs, oy + 61 * cs); log(mc, "10-circuits-free"); }
                if (codexPage++ < (Boolean.getBoolean("eternia.ascend") ? 7 : 1)) step--; else codexPage = 0;
            }
            // Discovery: everything still black, then a kind opened with a real click, a card that is a secret, and the same card once it is discovered.
            case 11 -> {
                if (codexPage == 0) { op(mc, "playtest on"); if (mc.gui.screen() == null) eternia.codex.Codex.open(eternia.codex.Codex.SOUL); section(mc, eternia.codex.Codex.DISCOVERY); log(mc, "11-discovery"); }
                else if (codexPage == 1) { click(mc, cx + 40, cy + 26 + 2 * 12 + 4); log(mc, "11-discovery-bosses"); }
                else if (codexPage == 2) { click(mc, cx + 130, cy + 50); log(mc, "11-discovery-secret"); }
                else if (codexPage == 3) { op(mc, "playtest discover"); log(mc, "11-discovery-page"); }
                else if (codexPage == 4) { click(mc, cx + 20, cy + 10); log(mc, "11-discovery-met"); }
                else { click(mc, cx + 40, cy + 26 + 4); log(mc, "11-discovery-all"); }
                LOG.info("Eternia smoke: discovery page {}", ((eternia.codex.Codex) mc.gui.screen()).openPanel());
                if (codexPage++ < 5) step--; else codexPage = 0;
            }
            // The Racial page, every tab of the World page, then every tab of the Guide.
            case 12 -> {
                if (codexPage == 0) { section(mc, eternia.codex.Codex.RACIAL); log(mc, "11b-racial"); }
                else if (codexPage > 5) {
                    if (codexPage == 6) section(mc, eternia.codex.Codex.GUIDE);
                    else click(mc, cx + 4 + (codexPage - 6) * (cw - 8) / 4 + 10, cy + 12);
                    String open = ((eternia.codex.Codex) mc.gui.screen()).openPanel();
                    LOG.info("Eternia smoke: guide tab {} {}", open, open.equals(java.util.List.of("Quests", "Story", "Keys", "Help").get(codexPage - 6)) ? "OK" : "FAILED");
                    log(mc, "12b-guide-" + open.toLowerCase(java.util.Locale.ROOT));
                }
                else {
                    if (codexPage == 1) section(mc, eternia.codex.Codex.WORLD);
                    else click(mc, cx + 4 + (codexPage - 1) * (cw - 8) / 5 + 10, cy + 12);
                    log(mc, "12-world-" + ((eternia.codex.Codex) mc.gui.screen()).openPanel().toLowerCase(java.util.Locale.ROOT));
                }
                if (codexPage++ < 9) step--; else codexPage = 0;
            }
            case 13 -> { LOG.info("Eternia smoke: client sees nodes {}", eternia.progress.ProgressClient.ownedForTest()); click(mc, GW - 50, eternia.codex.Codex.contentY() - 14); }
            case 14 -> { if (mc.gui.screen() instanceof eternia.folk.client.MirrorScreen) { ribbons(mc); step--; break; }   // the server opens it
                if (mc.gui.screen() instanceof eternia.codex.Codex) { skillTabs(mc, cx + cw - 40, cy + 30); key(mc, InputConstants.KEY_ESCAPE); log(mc, "13-closed"); }
                LOG.info("Eternia smoke: appearance {}", (mc.player.getData(eternia.race.RaceLook.STYLE) & 3) == 1 && eternia.look.Self.of(mc.player).made() && eternia.look.Self.of(mc.player).look() >= 0 ? "OK" : "FAILED: " + eternia.look.Self.of(mc.player) + ", ornaments " + mc.player.getData(eternia.race.RaceLook.STYLE)); key(mc, InputConstants.KEY_K); log(mc, "14-k-opens-soul-tree"); }
            case 15 -> { key(mc, InputConstants.KEY_ESCAPE); home = mc.player.position(); homeYaw = mc.player.getYRot(); whiteRoom(mc, 0.5, -62, 0.5, 0f, -8f); }
            // The White Room as the player sees it (sky, lake, The One): screenshots for visual review.
            case 16 -> log(mc, "15-white-room");
            case 17 -> { whiteRoom(mc, 6.5, -62, 8.5, 25f, -28f); lateSky(mc); }
            case 18 -> log(mc, "16-the-one-close");
            case 19 -> { whiteRoom(mc, -14.5, -62, 10.5, -60f, -10f); }
            case 20 -> log(mc, "17-the-one-side");
            case 21 -> { whiteRoom(mc, 0.5, -62, 0.5, 180f, 50f); }
            case 22 -> log(mc, "18-lake");
            // Legendary playtest powers GOD wants to try: Mahō's Quantum Rain and Ketsu's Break Strike punch.
            case 23 -> overworld(mc);
            case 24 -> { op(mc, "gamemode creative"); op(mc, "eternia_profile enter maho"); op(mc, "eternia_profile charge_test 9"); op(mc, "eternia_profile cast legend_maho_quantum_rain"); log(mc, "19-quantum-rain-cast"); }
            case 25 -> log(mc, "20-quantum-rain-charge");
            case 26 -> log(mc, "21-quantum-rain-waves");
            case 27 -> log(mc, "22-quantum-rain-late");
            case 28 -> { mc.options.setCameraType(net.minecraft.client.CameraType.THIRD_PERSON_FRONT); op(mc, "eternia_profile exit"); op(mc, "eternia_profile enter origin_ketsu");
                         op(mc, "summon minecraft:husk ^ ^ ^6 {NoAI:1b,Tags:[\"eternia_cast_dummy\"]}"); }
            case 29 -> { op(mc, "eternia_profile cast legend_origin_ketsu_break_strike"); log(mc, "23-ketsu-punch"); }
            case 31 -> { op(mc, "eternia_profile enter maho"); op(mc, "eternia_profile cast legend_maho_quantum_rain"); log(mc, "25-pose-spread"); }
            case 30 -> { log(mc, "24-ketsu-after"); LOG.info("Eternia smoke: cast pose model hook {}", eternia.vfx.CastPoseClient.applied ? "ran" : "did NOT run"); mc.options.setCameraType(net.minecraft.client.CameraType.FIRST_PERSON); op(mc, "eternia_profile exit"); }
            // The living-world creature roster (#16): three lineups of nine, frozen in front of the player.
            case 32 -> { op(mc, "gamemode creative"); op(mc, "time set day"); op(mc, "tp @s ~ ~ ~ ~ 8"); showcase(mc, 0); }
            case 33 -> log(mc, "26-creatures-1");
            case 34 -> showcase(mc, 1);
            case 35 -> log(mc, "27-creatures-2");
            case 36 -> showcase(mc, 2);
            case 37 -> { log(mc, "28-creatures-3"); }
            case 38 -> { mc.options.setCameraType(net.minecraft.client.CameraType.FIRST_PERSON); op(mc, "gamemode survival"); op(mc, "tp @s ~ ~ ~ 0 0"); mine(mc); }
            case 39 -> log(mc, "29-world-mining");
            case 40 -> barriers(mc);
            case 41 -> log(mc, "30-element-barriers");
            // The expanded Eternia bestiary: five more lineups of nine.
            case 42 -> { op(mc, "gamemode creative"); op(mc, "time set day"); op(mc, "tp @s ~ ~ ~ 0 8"); showcase(mc, 3); }
            case 43 -> log(mc, "31-bestiary-1");
            case 44 -> showcase(mc, 4);
            case 45 -> log(mc, "32-bestiary-2");
            case 46 -> showcase(mc, 5);
            case 47 -> log(mc, "33-bestiary-3");
            case 48 -> showcase(mc, 6);
            case 49 -> log(mc, "34-bestiary-4");
            case 50 -> showcase(mc, 7);
            case 51 -> log(mc, "35-bestiary-5");
            case 52 -> op(mc, "eternia admin maxout");
            case 53 -> site(mc, 0, 16, 9);
            case 54 -> log(mc, "36-site-den");
            case 55 -> site(mc, 4, 18, 10);
            case 56 -> log(mc, "37-site-camp");
            case 57 -> site(mc, 3, 16, 12);
            case 58 -> log(mc, "38-site-tower");
            // Hunting: the gear worn, then a bounty accepted through the real board and screen.
            case 59 -> {
                op(mc, "gamemode creative"); op(mc, "tp @s ~ 200 ~ 180 10"); op(mc, "fill ~-4 199 ~-6 ~4 199 ~4 minecraft:smooth_stone");
                op(mc, "setblock ~ 200 ~-2 eternia:bounty_board[facing=south]");
                String[][] worn = {{"hunter", "-2"}, {"slateback", "2"}};
                for (String[] g : worn) op(mc, "summon minecraft:armor_stand ~" + g[1] + " 200 ~-3 {ShowArms:1b,equipment:{head:{id:\"eternia:" + g[0] + "_helmet\"},chest:{id:\"eternia:" + g[0] + "_chestplate\"},legs:{id:\"eternia:" + g[0]
                    + "_leggings\"},feet:{id:\"eternia:" + g[0] + "_boots\"},mainhand:{id:\"eternia:" + (g[0].equals("hunter") ? "magisteel" : "orichalcum") + "_sword\"}}}");
                // Someone wearing Dragonkind wings: the launch test fails if they are not drawn.
                op(mc, "summon minecraft:mannequin ~3.5 200 ~-3 {NoGravity:1b,Rotation:[180f,0f],equipment:{chest:{id:\"eternia_dragonkind:inferno_wings\"}}}");
            }
            case 60 -> log(mc, "39-hunting-gear");
            case 61 -> {
                var hit = new net.minecraft.world.phys.BlockHitResult(net.minecraft.world.phys.Vec3.atCenterOf(mc.player.blockPosition().north(2)), net.minecraft.core.Direction.SOUTH, mc.player.blockPosition().north(2), false);
                mc.gameMode.useItemOn(mc.player, net.minecraft.world.InteractionHand.MAIN_HAND, hit);
            }
            case 62 -> { log(mc, "40-bounty-board"); click(mc, eternia.hunt.Hunts.TEST_BUTTON[0], eternia.hunt.Hunts.TEST_BUTTON[1]); }
            case 63 -> { log(mc, "41-bounty-accepted"); LOG.info("Eternia smoke: bounty board first notice accepted={}", eternia.hunt.Hunts.TEST_BUTTON[2] == 1); }
            case 64 -> {
                key(mc, InputConstants.KEY_ESCAPE);
            }
            // Sacred Relics: each held by a stand-in, then in the player's own hands.
            case 65 -> relics(mc);
            case 66 -> log(mc, "39-relics-held");
            // The dragon the server test leaves loose at spawn can fly up here, so nothing may hurt the player until 89.
            case 67 -> { op(mc, "effect give @s minecraft:resistance infinite 4 true"); op(mc, "gamemode survival"); hold(mc, "mjolnir", "aegis"); }
            case 68 -> { log(mc, "40-relic-mjolnir-aegis"); }
            case 69 -> { hold(mc, "aegis", ""); mc.options.keyUse.setDown(true); }
            case 70 -> { log(mc, "41-relic-aegis-raised"); }
            case 71 -> { mc.options.keyUse.setDown(false); hold(mc, "ruyi_jingu_bang", ""); }
            case 72 -> { log(mc, "42-relic-staff"); }
            case 73 -> { op(mc, "give @s minecraft:arrow 8"); hold(mc, "houyi_bow", ""); mc.options.keyUse.setDown(true); }
            case 74 -> { log(mc, "43-relic-bow-drawn"); }
            case 75 -> { mc.options.keyUse.setDown(false); hold(mc, "gungnir", ""); op(mc, "item replace entity @s weapon.offhand with eternia_dragonkind:inferno_shield"); }
            case 76 -> { log(mc, "44-dragon-shield-held"); }
            case 77 -> { op(mc, "clear @s eternia_relics:gungnir"); mc.options.keyUse.setDown(true); }
            case 78 -> { LOG.info("Eternia smoke: dragon shield raised by the use key: {}", mc.player.isBlocking()); log(mc, "45-dragon-shield-raised"); }
            case 79 -> mc.options.setCameraType(net.minecraft.client.CameraType.THIRD_PERSON_FRONT);
            case 80 -> { log(mc, "46-dragon-shield-raised-front"); }
            case 81 -> {
                mc.options.setCameraType(net.minecraft.client.CameraType.FIRST_PERSON);
                mc.options.keyUse.setDown(false);
                if (mc.level != null && mc.player != null) {
                    int saved = eternia.world.SeasonClock.clientSeason; float sp = eternia.world.SeasonClock.clientProgress;
                    eternia.world.SeasonClock.clientProgress = .5f;
                    eternia.world.SeasonClock.clientSeason = 1;
                    int summer = net.minecraft.client.renderer.BiomeColors.getAverageFoliageColor(mc.level, mc.player.blockPosition());
                    eternia.world.SeasonClock.clientSeason = 2;
                    int autumn = net.minecraft.client.renderer.BiomeColors.getAverageFoliageColor(mc.level, mc.player.blockPosition());
                    eternia.world.SeasonClock.clientSeason = saved; eternia.world.SeasonClock.clientProgress = sp;
                    LOG.info("Eternia smoke: season colours summer #{} autumn #{} ({})", Integer.toHexString(summer & 0xffffff), Integer.toHexString(autumn & 0xffffff), summer != autumn ? "hook on" : "hook OFF");
                } LOG.info("Eternia smoke: after maxout {} abilities owned", mc.getSingleplayerServer() == null ? -1
                : mc.getSingleplayerServer().getPlayerList().getPlayers().stream().mapToInt(q -> eternia.progress.Progress.owned(q).size()).max().orElse(-1));
            }
            // New World Order powers are retired; inspect the ordinary skill page instead.
            case 82 -> { op(mc, "effect give @s slow_falling 60"); op(mc, "gamemode survival"); }
            case 83 -> { eternia.world.NatureScreen.preview(0); log(mc, "47-nature-climate"); }
            case 84 -> { eternia.world.NatureScreen.preview(1); log(mc, "48-nature-disasters"); }
            case 85 -> { mc.gui.setScreen(null); key(mc, InputConstants.KEY_J); }
            case 86 -> section(mc, eternia.codex.Codex.SKILLS);
            case 87 -> { click(mc, cx + 40, cy + 114); LOG.info("Eternia smoke: skills page {}", eternia.progress.ProgressClient.skillRowsForTest()); log(mc, "49-skills"); }
            case 88 -> key(mc, InputConstants.KEY_ESCAPE);
            // The Unique abilities with rules of their own, played live in a small stone room high up.
            case 89 -> { op(mc, "gamemode survival"); op(mc, "time set midnight"); op(mc, "fill -8 249 -12 8 258 12 minecraft:stone_bricks hollow"); op(mc, "fill -7 258 -11 7 258 11 minecraft:sea_lantern"); op(mc, "effect clear @s"); op(mc, "effect give @s minecraft:resistance 60 4 true"); op(mc, "tp @s 0.5 250 -2.5 0 5"); op(mc, "eternia_ability power_heavyweight 100"); }
            case 90 -> { op(mc, "summon minecraft:cow 0.5 250 1.5"); press(mc, "power_heavyweight_1"); }
            case 92 -> { tell(mc, "float"); log(mc, "50-heavyweight-float"); }
            case 93 -> { press(mc, "power_heavyweight_1"); op(mc, "kill @e[type=!player,distance=..20]"); op(mc, "tp @s 0.5 250 5.5 0 -40"); }
            case 94 -> press(mc, "power_heavyweight_4");
            case 95 -> { tell(mc, "wall"); log(mc, "51-heavyweight-wall"); }
            case 96 -> { press(mc, "power_heavyweight_4"); op(mc, "tp @s 0.5 250 -3.5 0 15"); op(mc, "eternia_ability power_group_project 100"); mc.options.setCameraType(net.minecraft.client.CameraType.THIRD_PERSON_BACK); press(mc, "power_group_project_1"); }
            case 97 -> { log(mc, "52-group-project-split"); op(mc, "summon minecraft:husk 0.5 250 3.5 {attributes:[{id:\"minecraft:max_health\",base:200}],Health:200f}"); }
            case 99 -> { tell(mc, "bodies"); log(mc, "53-group-project-fight"); }
            case 100 -> { press(mc, "power_group_project_5"); op(mc, "kill @e[type=!player,distance=..20]"); op(mc, "eternia_ability power_lights_out 100"); op(mc, "fill -7 258 -11 7 258 11 minecraft:stone_bricks"); op(mc, "setblock -3 250 3 minecraft:torch"); op(mc, "setblock 3 250 3 minecraft:lantern"); op(mc, "setblock 0 250 6 minecraft:chest"); op(mc, "tp @s 0.5 250 -5.5 0 5"); mc.options.setCameraType(net.minecraft.client.CameraType.FIRST_PERSON); }
            case 101 -> op(mc, "tp @s 0.5 250 -5.5 0 12");
            case 102 -> log(mc, "54-lights-out-before");
            case 103 -> press(mc, "power_lights_out_1");
            case 104 -> { log(mc, "55-lights-out-after"); op(mc, "summon minecraft:husk 0.5 250 4.5"); }
            case 105 -> { press(mc, "power_lights_out_5"); op(mc, "tp @s 2.5 250 -7.5 30 10"); }
            case 106 -> { tell(mc, "decoy"); log(mc, "56-lights-out-decoy"); }
            case 107 -> { op(mc, "kill @e[type=!player,distance=..20]"); op(mc, "fill -8 249 -12 8 258 12 minecraft:air"); op(mc, "fill -16 249 -30 16 249 30 minecraft:stone_bricks"); op(mc, "gamemode survival"); op(mc, "weather clear"); op(mc, "effect clear @s"); op(mc, "effect give @s minecraft:resistance 90 4 true"); op(mc, "effect give @s minecraft:night_vision 90 0 true");
                op(mc, "tp @s 0.5 250 -8.5 0 15"); op(mc, "eternia_ability power_group_project 100"); op(mc, "eternia_ability evolve"); mc.options.setCameraType(net.minecraft.client.CameraType.THIRD_PERSON_BACK); }
            // The evolved Uniques and the Legendary abilities, on an open platform.
            case 108 -> press(mc, "power_group_project_form1_1");
            case 109 -> log(mc, "57-incorporated-five-bodies");
            case 110 -> { press(mc, "power_group_project_5"); op(mc, "eternia_ability power_house_rules 100"); op(mc, "setblock 0 250 -5 minecraft:oak_door[half=lower,facing=south]"); op(mc, "setblock 0 251 -5 minecraft:oak_door[half=upper,facing=south]"); mc.options.setCameraType(net.minecraft.client.CameraType.FIRST_PERSON); }
            case 111 -> { press(mc, "power_house_rules_1"); op(mc, "summon minecraft:husk 0.5 250 2.5"); op(mc, "tp @s 0.5 250 16.5 0 5"); }
            case 112 -> { tell(mc, "home"); log(mc, "58-house-rules-border"); }
            // Creative from here: the big skills cost more Mana than a new character has.
            case 113 -> { op(mc, "setblock 0 251 -5 minecraft:air"); op(mc, "setblock 0 250 -5 minecraft:air"); op(mc, "kill @e[type=!player,distance=..60]"); op(mc, "gamemode creative"); op(mc, "tp @s 0.5 250 -8.5 0 15"); op(mc, "eternia_ability power_what_are_the_odds 100"); }
            case 114 -> { op(mc, "effect clear @s"); for (int x = -4; x <= 4; x += 2) op(mc, "summon minecraft:vindicator " + x + ".5 250 -2.5 {NoAI:1b}"); }
            case 115 -> press(mc, "power_what_are_the_odds_5");
            case 116 -> { tell(mc, "rolls"); log(mc, "59-odds-everyone-rolls"); }
            case 117 -> { op(mc, "kill @e[type=!player,distance=..60]"); op(mc, "eternia_ability power_local_forecast 100"); op(mc, "weather thunder"); }
            case 118 -> { for (int z = 0; z <= 16; z += 4) op(mc, "summon minecraft:vindicator " + (z % 8 - 2) + ".5 250 " + z + ".5 {NoAI:1b}"); }
            case 119 -> press(mc, "power_local_forecast_5");
            case 120 -> { tell(mc, "storm"); log(mc, "60-forecast-act-of-god"); }
            case 121 -> { op(mc, "kill @e[type=!player,distance=..80]"); op(mc, "eternia_ability power_not_today 100"); op(mc, "summon minecraft:vindicator 0.5 250 -3.5 {NoAI:1b,Health:3f,NeoForgeData:{eternia_awakened:-1}}"); }
            case 122 -> { tell(mc, "near death"); log(mc, "61-not-today-near-death"); }
            case 123 -> { op(mc, "kill @e[type=!player,distance=..80]"); op(mc, "weather clear"); op(mc, "fill -16 249 -30 16 249 30 minecraft:air"); op(mc, "gamemode spectator"); overworld(mc); }
            // The Glory shop, opened by the real command: bank, abilities, then a spin of the wheel.
            case 124 -> { op(mc, "gamemode creative"); op(mc, "item replace entity @s hotbar.0 with minecraft:iron_ingot 12"); op(mc, "item replace entity @s hotbar.1 with eternia_glory:god_coin 40"); op(mc, "item replace entity @s inventory.4 with minecraft:diamond_sword"); }
            case 125 -> mc.player.connection.sendCommand("glory shop");
            case 126 -> log(mc, "62-shop-bank");
            case 127 -> { com.eternia.glory.shop.ShopShots.page(mc, 1); log(mc, "63-shop-abilities"); }
            case 128 -> { com.eternia.glory.shop.ShopShots.page(mc, 2); log(mc, "64-shop-upgrade"); }
            case 129 -> { com.eternia.glory.shop.ShopShots.spin(mc); log(mc, "65-shop-spinning"); }
            case 130 -> {}
            case 131 -> log(mc, "66-shop-result");
            // Goldie's Den: a race, a heist (leaving with the loot if the first grab worked) and a spin.
            case 132 -> com.eternia.glory.shop.ShopShots.den(mc, 0);
            case 133 -> log(mc, "66a-den-derby");
            case 134 -> op(mc, "glory gamble heist 10");   // so that it nearly always wakes up
            case 135 -> { com.eternia.glory.shop.ShopShots.den(mc, 1); log(mc, "66b-den-heist"); }
            case 136 -> com.eternia.glory.shop.ShopShots.den(mc, 1);
            case 137 -> op(mc, "glory gamble reset");
            case 138 -> { com.eternia.glory.shop.ShopShots.den(mc, 2); log(mc, "66c-den-reels"); }
            // The enchanting table, opened with a real right-click. The pattern is drawn with the real mouse.
            case 139 -> {
                mc.gui.setScreen(null); op(mc, "tp @s 0.5 250 0.5 0 20"); op(mc, "effect give @s minecraft:resistance infinite 5 true"); op(mc, "gamemode survival"); op(mc, "clear @s");
                op(mc, "fill -4 249 -4 4 249 4 minecraft:smooth_stone"); op(mc, "fill -4 250 -4 4 253 4 minecraft:air"); op(mc, "setblock 0 250 2 minecraft:enchanting_table");
                op(mc, "item replace entity @s hotbar.0 with minecraft:diamond_sword[enchantments={sharpness:2}]"); op(mc, "item replace entity @s hotbar.1 with eternia_artisans:epic_magic_ink 4");
                op(mc, "item replace entity @s hotbar.2 with minecraft:book 3"); op(mc, "item replace entity @s hotbar.3 with eternia_artisans:magic_ink 2");
            }
            case 140 -> {
                var table = mc.player.blockPosition().south(2);
                mc.gameMode.useItemOn(mc.player, net.minecraft.world.InteractionHand.MAIN_HAND,
                    new net.minecraft.world.phys.BlockHitResult(net.minecraft.world.phys.Vec3.atCenterOf(table), net.minecraft.core.Direction.NORTH, table, false));
            }
            case 141 -> log(mc, "67-enchanting-empty");
            case 142 -> { quickMove(mc, 0); quickMove(mc, 1); }
            case 143 -> { var path = eternia.artisans.CharacterPanel.enchantingPath("minecraft:sharpness"); if (path.length > 0) click(mc, path[0][0], path[0][1]); log(mc, "68-enchanting-pick"); }
            case 144 -> trace(mc, eternia.artisans.CharacterPanel.enchantingPath("minecraft:sharpness"));
            case 145 -> {
                var made = mc.player.containerMenu.getSlot(0).getItem();
                boolean ok = made.getEnchantments().entrySet().stream().anyMatch(n -> n.getIntValue() == 4) && mc.player.containerMenu.getSlot(1).getItem().getCount() == 3;
                LOG.info("Eternia smoke: enchanting by hand {} {} with {} left", ok ? "OK" : "FAILED", made.getEnchantments(), mc.player.containerMenu.getSlot(1).getItem());
                log(mc, "69-enchanting-done"); quickMove(mc, -2); quickMove(mc, -1); quickMove(mc, 2); quickMove(mc, 3);
            }
            case 146 -> log(mc, "70-enchanting-book");
            case 147 -> { mc.gui.setScreen(null); op(mc, "gamemode spectator"); }
            case 148 -> { eternia.forging.SmithScreen.preview(0); log(mc, "71-smith-design"); }
            case 149 -> { eternia.forging.SmithScreen.preview(5); log(mc, "72-smith-crucible"); }
            case 150 -> { eternia.forging.SmithScreen.preview(1); log(mc, "73-smith-anvil"); }
            case 151 -> { eternia.forging.SmithScreen.preview(2); log(mc, "74-smith-quench"); }
            case 152 -> { eternia.forging.SmithScreen.preview(3); log(mc, "75-smith-grind"); }
            case 153 -> { eternia.forging.SmithScreen.preview(4); log(mc, "76-smith-result"); }
            case 154 -> {
                mc.gui.setScreen(null); op(mc, "time set noon"); op(mc, "weather clear"); op(mc, "tp @s 0.5 260 0.5 180 8");
                var server = mc.getSingleplayerServer();
                server.execute(() -> server.getPlayerList().getPlayers().forEach(eternia.forging.WorkshopTest::display));
            }
            case 155 -> log(mc, "77-forged-armour");
            case 156 -> { eternia.world.NatureScreen.preview(2); log(mc, "78-nature-ecology"); }
            case 157 -> { eternia.world.NatureScreen.preview(3); log(mc, "79-genesis"); }
            case 158 -> { eternia.world.NatureScreen.preview(4); log(mc, "80-genesis-biomes"); }
            case 159 -> {
                mc.gui.setScreen(null);
                op(mc, "gamemode creative"); op(mc, "tp @s 40.5 260 0.5 180 14"); op(mc, "fill 34 259 -8 48 259 4 minecraft:smooth_stone");
                var server = mc.getSingleplayerServer();
                server.execute(() -> server.getPlayerList().getPlayers().forEach(eternia.science.ScienceTest::display));
            }
            case 160 -> { LOG.info("Eternia smoke: science page {}", mc.gui.screen() instanceof eternia.codex.Codex c ? c.openPanel() : "FAILED to open"); log(mc, "81-technology-tree"); }
            case 161 -> science(mc, "f1", 0, false);
            case 162 -> { log(mc, "82-technology"); science(mc, "", cw - 50, true); }
            case 163 -> { LOG.info("Eternia smoke: science after Study {}", mc.gui.screen() instanceof eternia.codex.Codex c ? c.openPanel() : "FAILED"); log(mc, "83-studying"); science(mc, "", 30, true); }
            case 164 -> science(mc, "m1", 0, false);
            case 165 -> { log(mc, "84-build"); }
            case 166 -> mc.gui.setScreen(null);
            case 167 -> log(mc, "85-machines");
            case 168 -> op(mc, "tp @s 41.5 260 -7.5 180 -8");
            case 169 -> log(mc, "86-lift-cannon-airship");
            case 170 -> {   // step up to the lift, with power waiting in it
                op(mc, "gamemode survival"); op(mc, "tp @s 40.4 260 -11.5 180 0");
                var server = mc.getSingleplayerServer();
                server.execute(() -> server.getPlayerList().getPlayers().forEach(eternia.science.ScienceTest::power));
            }
            case 171 -> LOG.info("Eternia smoke: hoist {}", mc.player.getY() > 262.5 && mc.player.getY() < 263.5 ? "OK" : "FAILED: the player is at " + mc.player.position());
            // Fly the airship with the real jump key.
            case 172 -> {
                op(mc, "gamemode survival"); op(mc, "ride @s mount @e[type=eternia:airship,limit=1,sort=nearest]");
                mc.options.setCameraType(net.minecraft.client.CameraType.THIRD_PERSON_BACK); mc.options.keyJump.setDown(true);
            }
            case 173 -> log(mc, "87-airship");
            case 174 -> {
                LOG.info("Eternia smoke: airship {}", eternia.science.ScienceTest.flown(mc.player));
                mc.options.keyJump.setDown(false); mc.options.setCameraType(net.minecraft.client.CameraType.FIRST_PERSON);
                op(mc, "gamemode creative"); op(mc, "ride @s dismount"); op(mc, "tp @s 40.5 260 0.5 180 14");
            }
            // Age 3: machines on cable, vehicles, and a drive with the real W key.
            case 175 -> {
                op(mc, "tp @s 61.5 260.2 6.5 180 14");
                var server = mc.getSingleplayerServer();
                server.execute(() -> server.getPlayerList().getPlayers().forEach(eternia.science.ScienceTest::electric));
            }
            case 176 -> op(mc, "tp @s 61.5 260.2 2.5 180 14");
            case 177 -> log(mc, "87b-electricity");
            case 178 -> op(mc, "tp @s 59 260 5.4 205 14");
            case 179 -> log(mc, "87b-vehicles");
            case 180 -> {
                op(mc, "gamemode survival"); op(mc, "tp @s 54 260 3"); op(mc, "ride @s mount @e[tag=smoke_drive,limit=1]");
                mc.options.setCameraType(net.minecraft.client.CameraType.THIRD_PERSON_BACK); mc.options.keyUp.setDown(true);
            }
            case 181 -> log(mc, "87c-car");
            case 182 -> {
                LOG.info("Eternia smoke: car {}", eternia.science.ScienceTest.driven(mc.player));
                mc.options.keyUp.setDown(false); mc.options.setCameraType(net.minecraft.client.CameraType.FIRST_PERSON);
                op(mc, "gamemode creative"); op(mc, "ride @s dismount"); op(mc, "tp @s 40.5 260 0.5 180 14");
            }
            // Age 4: batteries, a Rune Computer, golems and the Exo-Suit.
            case 183 -> {
                op(mc, "tp @s 58.5 260.4 24.5 180 12");
                var server = mc.getSingleplayerServer();
                server.execute(() -> server.getPlayerList().getPlayers().forEach(eternia.science.ScienceTest::clever));
            }
            case 184 -> op(mc, "tp @s 58.5 260 23 180 10");
            case 185 -> log(mc, "87d-age-4");
            // The jet, with the real jump key: once from the ground, once more in the air.
            case 186 -> { op(mc, "gamemode survival"); op(mc, "tp @s 58.5 260 22 180 0"); mc.options.setCameraType(net.minecraft.client.CameraType.THIRD_PERSON_BACK); }
            case 187 -> { jump = 50; top = 0; }
            case 188 -> { LOG.info("Eternia smoke: jet {}", eternia.science.ScienceTest.jumped(top)); log(mc, "87e-exo-suit"); }
            case 189 -> { mc.options.setCameraType(net.minecraft.client.CameraType.FIRST_PERSON); op(mc, "clear @s"); op(mc, "gamemode creative"); op(mc, "kill @e[tag=smoke_age4]"); op(mc, "tp @s 40.5 260 0.5 180 14"); }
            // Age 5: the reactor and the machines round it, and a Soul Record opened by hand.
            case 190 -> { op(mc, "tp @s 81.5 260.4 24 180 14"); var server = mc.getSingleplayerServer(); server.execute(() -> server.getPlayerList().getPlayers().forEach(eternia.science.ScienceTest::splitting)); }
            case 191 -> op(mc, "tp @s 81.5 260 22 180 16");
            case 192 -> { log(mc, "87f-age-5"); mc.player.getInventory().setSelectedSlot(7); }
            case 193 -> { var server = mc.getSingleplayerServer(); server.execute(() -> server.getPlayerList().getPlayers().forEach(p -> p.openItemGui(p.getInventory().getItem(7), net.minecraft.world.InteractionHand.MAIN_HAND))); }
            case 194 -> { LOG.info("Eternia smoke: soul record {}", mc.gui.screen() instanceof net.minecraft.client.gui.screens.inventory.BookViewScreen ? "OK" : "FAILED"); log(mc, "87g-soul-record"); }
            case 195 -> { if (mc.gui.screen() != null) mc.gui.screen().onClose(); op(mc, "tp @s 101.5 260.4 24 180 14"); var server = mc.getSingleplayerServer(); server.execute(() -> server.getPlayerList().getPlayers().forEach(eternia.science.ScienceTest::colliding)); }
            case 196 -> { op(mc, "weather clear"); op(mc, "time set noon"); op(mc, "tp @s 100.5 261.6 22 180 26"); }
            case 197 -> log(mc, "87h-age-6");
            case 198 -> { op(mc, "tp @s 121.5 260.4 24 180 14"); var server = mc.getSingleplayerServer(); server.execute(() -> server.getPlayerList().getPlayers().forEach(eternia.science.ScienceTest::garden)); }
            case 199 -> op(mc, "tp @s 120.9 260.4 22.9 180 8");
            case 200 -> log(mc, "87i-age-7");
            case 201 -> { op(mc, "kill @e[tag=smoke_age4]"); op(mc, "tp @s 141.5 260.4 24 180 14"); var server = mc.getSingleplayerServer(); server.execute(() -> server.getPlayerList().getPlayers().forEach(eternia.science.ScienceTest::stars)); }
            case 202 -> op(mc, "tp @s 140.6 260.4 23.6 180 4");
            case 203 -> log(mc, "87j-age-8");
            // The Xenari's own world, from above.
            case 204 -> op(mc, "execute in eternia:xenar run tp @s 40 200 40 180 20");
            case 205 -> {
                LOG.info("Eternia smoke: xenar {}", mc.level.dimension().equals(eternia.science.Stars.XENAR) ? "OK" : "FAILED");
                op(mc, "execute positioned 40 0 34 positioned over motion_blocking run summon eternia:xenari ~ ~ ~");
                op(mc, "execute positioned 40 0 40 positioned over motion_blocking run tp @s ~ ~9 ~ 180 15");
            }
            case 206 -> { log(mc, "87k-xenar"); }
            // The playtest menu, opened with its key; then a search, and a button pressed with a real click.
            case 207 -> {
                op(mc, "execute in minecraft:overworld run tp @s 140.6 260.4 23.6 180 4"); op(mc, "clear @s"); op(mc, "kill @e[tag=smoke_age4]"); mc.gui.setScreen(null); op(mc, "gamemode creative"); op(mc, "playtest on");
                var server = mc.getSingleplayerServer(); var me = new net.minecraft.server.players.NameAndId(mc.player.getGameProfile());
                server.execute(() -> server.getPlayerList().op(me));
            }
            case 208 -> key(mc, InputConstants.KEY_U);
            case 209 -> { LOG.info("Eternia smoke: playtest menu {}", eternia.playtest.TestClient.show(0, "") >= 8 ? "OK" : "FAILED"); log(mc, "88-playtest-reset"); }
            case 210 -> { eternia.playtest.TestClient.show(3, ""); log(mc, "89-playtest-abilities"); }
            case 211 -> { eternia.playtest.TestClient.show(1, "god coin"); click(mc, 150, 68); log(mc, "90-playtest-pressed"); }
            case 212 -> { LOG.info("Eternia smoke: playtest button {}", eternia.playtest.TestClient.said().contains("64") ? "OK" : "FAILED"); log(mc, "91-playtest-done"); mc.gui.screen().onClose(); key(mc, InputConstants.KEY_I); } // and the admin panel opens with its own key
            // A Neutrino Bomb in real land: before, the wave coming, what it leaves, and the hole in the middle.
            case 213 -> { LOG.info("Eternia smoke: admin panel {}", eternia.admin.PanelClient.said().startsWith("players") ? "OK" : "FAILED"); log(mc, "91b-admin"); if (mc.gui.screen() != null) mc.gui.screen().onClose(); op(mc, "gamemode creative"); op(mc, "time set noon"); op(mc, "weather clear"); mc.getSingleplayerServer().execute(() -> mc.getSingleplayerServer().getPlayerList().getPlayers().forEach(eternia.science.ScienceTest::woods)); }
            case 217 -> log(mc, "92-before");
            case 218 -> mc.getSingleplayerServer().execute(() -> mc.getSingleplayerServer().getPlayerList().getPlayers().forEach(p -> eternia.science.ScienceTest.wave(p, 120)));
            case 219 -> log(mc, "93-wave");
            case 225 -> { log(mc, "94-void"); mc.getSingleplayerServer().execute(() -> mc.getSingleplayerServer().getPlayerList().getPlayers().forEach(p -> LOG.info("Eternia smoke: {}", eternia.science.ScienceTest.aftermath(p)))); }
            case 226 -> mc.getSingleplayerServer().execute(() -> mc.getSingleplayerServer().getPlayerList().getPlayers().forEach(eternia.science.ScienceTest::brink));
            case 231 -> { log(mc, "95-hole"); mc.getSingleplayerServer().execute(() -> mc.getSingleplayerServer().getPlayerList().getPlayers().forEach(p -> LOG.info("Eternia smoke: {}", eternia.science.ScienceTest.aftermath(p)))); }
            case 232 -> mc.getSingleplayerServer().execute(() -> mc.getSingleplayerServer().getPlayerList().getPlayers().forEach(p -> eternia.science.ScienceTest.calm(p)));
            case 233 -> done(mc);
            default -> {}
        }
    }

    private static void done(Minecraft mc) {
        LOG.info("Eternia UI step done");
        if (Smoke.STOP) mc.stop();
    }

    /** Clicks a technology on the tree, or a button at the foot of its page. */
    private static void science(Minecraft mc, String id, int x, boolean foot) {
        int cx = eternia.codex.Codex.contentX(), cy = eternia.codex.Codex.contentY(), w = eternia.codex.Codex.contentW(GW), h = eternia.codex.Codex.contentH(GH);
        int[] at = foot ? new int[]{x, h - 12} : eternia.codex.SciencePanel.spot(id, w, h);
        click(mc, cx + at[0], cy + at[1]);
    }

    /** Uses one of the test player's skills as if from a key. */
    static void press(Minecraft mc, String skill) {
        var server = mc.getSingleplayerServer();
        if (server == null || mc.player == null) return;
        var id = mc.player.getUUID();
        server.execute(() -> { var p = server.getPlayerList().getPlayer(id); if (p != null) eternia.progress.Progress.smokePress(p, skill); });
    }
    /** Logs what the server sees around the test player. */
    static void tell(Minecraft mc, String what) {
        var server = mc.getSingleplayerServer();
        if (server == null || mc.player == null) return;
        var id = mc.player.getUUID();
        server.execute(() -> { var p = server.getPlayerList().getPlayer(id); if (p != null) LOG.info("Eternia smoke: unique {}: you at {} health {}/{}, around you {}", what, p.position(), p.getHealth(), p.getMaxHealth(),
            p.level().getEntitiesOfClass(net.minecraft.world.entity.LivingEntity.class, p.getBoundingBox().inflate(20), e -> e != p).stream().map(e -> e.getName().getString() + " " + e.getHealth() + " at " + e.position() + (e instanceof net.minecraft.world.entity.Mob m && m.getTarget() != null ? " after " + m.getTarget().getType() : "")).toList()); });
    }

    /** Looks at a test-built site from a little way off and above. */
    private static void site(Minecraft mc, int k, int back, int up) {
        var at = eternia.sites.Sites.AT[k];
        if (at == null) return;
        op(mc, "gamemode spectator");
        op(mc, "time set noon");
        op(mc, String.format("tp @s %d %d %d 180 30", at.getX(), at.getY() + up, at.getZ() + back));
    }

    /** Every element's barrier side by side (universal effect rules), in two rows in front of the player. */
    private static void barriers(Minecraft mc) {
        var server = mc.getSingleplayerServer();
        if (server == null || mc.player == null) return;
        var id = mc.player.getUUID();
        server.execute(() -> {
            var p = server.getPlayerList().getPlayer(id);
            if (p == null) return;
            var level = p.level();
            var all = eternia.power.Vfx.Theme.values();
            var shown = new java.util.ArrayList<eternia.power.Vfx.Theme>();
            for (var t : all) if (t != eternia.power.Vfx.Theme.TAO && t != eternia.power.Vfx.Theme.NATURE) shown.add(t);
            p.teleportTo(level, p.getX(), p.getY(), p.getZ(), java.util.Set.of(), 0, 12, false);
            // Clear the mining test's deposit out of the view.
            level.setBlockAndUpdate(net.minecraft.core.BlockPos.containing(p.getEyePosition()).relative(net.minecraft.core.Direction.SOUTH, 2),
                net.minecraft.world.level.block.Blocks.AIR.defaultBlockState());
            int per = (shown.size() + 1) / 2;
            for (int i = 0; i < shown.size(); i++) {
                int row = i / per, col = i % per;
                var at = p.position().add((col - (per - 1) / 2.0) * 2.3, row * 2.6 - .4, 9 + row * 1.5);
                var t = shown.get(i);
                eternia.vfx.SpellFx.spawn(level, at, eternia.vfx.SpellFx.WARD, t.shown(), 1f, 120, null, 0, t.ordinal());
            }
            LOG.info("Eternia smoke: element barriers {}", shown);
        });
    }

    /** Twelve armour stands in two rows on a stone stage, each holding a relic. */
    private static void relics(Minecraft mc) {
        String[] all = {"mjolnir", "gungnir", "kusanagi", "ruyi_jingu_bang", "tyrfing", "carnwennan", "houyi_bow", "aegis", "rod_of_asclepius", "xiuhcoatl", "zomorrodnegar", "sharur"};
        op(mc, "time set noon");
        op(mc, "tp @s 8 180 0 0 5");
        op(mc, "fill 1 179 0 14 179 12 minecraft:smooth_stone");
        for (int i = 0; i < all.length; i++)
            op(mc, String.format(java.util.Locale.ROOT, "summon minecraft:armor_stand %.1f %d %d {ShowArms:1b,NoGravity:1b,Rotation:[205f,0f],Pose:{RightArm:[-35f,0f,0f]},equipment:{mainhand:{id:\"eternia_relics:%s\",count:1}}}",
                8 + (i % 6 - 2.5) * -1.8, i < 6 ? 180 : 182, i < 6 ? 5 : 6, all[i]));
    }

    private static void hold(Minecraft mc, String main, String off) {
        op(mc, "item replace entity @s weapon.mainhand with eternia_relics:" + main);
        op(mc, "item replace entity @s weapon.offhand with " + (off.isEmpty() ? "minecraft:air" : "eternia_relics:" + off));
        op(mc, "tp @s 8 180 0 0 5");
    }

    private static void mine(Minecraft mc) {
        var server = mc.getSingleplayerServer();
        if (server == null || mc.player == null) return;
        var id = mc.player.getUUID();
        server.execute(() -> {
            var p = server.getPlayerList().getPlayer(id);
            if (p == null) return;
            // Up in open air on a single stone, facing south with level eyes, so the deposit face fills the view.
            var level = p.level();
            double x = Math.floor(p.getX()) + .5, y = Math.max(p.getY(), level.getSeaLevel()) + 30, z = Math.floor(p.getZ()) + .5;
            var under = net.minecraft.core.BlockPos.containing(x, y - 1, z);
            level.setBlockAndUpdate(under, net.minecraft.world.level.block.Blocks.STONE.defaultBlockState());
            p.teleportTo(level, x, y, z, java.util.Set.of(), 0, 0, false);
            LOG.info("Eternia smoke: {}", eternia.artisans.Artisans.testWorld(p));
            LOG.info("Eternia smoke: {}", eternia.forage.Foraging.test(p));
            p.teleportTo(level, x, y, z, java.util.Set.of(), 0, 8, false);
        });
    }

    private static void showcase(Minecraft mc, int group) {
        var server = mc.getSingleplayerServer();
        if (server == null || mc.player == null) return;
        var id = mc.player.getUUID();
        server.execute(() -> eternia.creature.CreatureTest.showcase(server, id, group, 9));
    }

    private static void section(Minecraft mc, int i) {
        click(mc, eternia.codex.Codex.halfX(eternia.codex.Codex.half(i)) + 10, eternia.codex.Codex.halfY() + 8);
        click(mc, eternia.codex.Codex.sectionX() + 20, eternia.codex.Codex.sectionY(i) + 10);
    }

    /** Codex > Appearance: ribbons, two traits and Done, with real clicks. The next step checks that the server kept the choice. */
    private static void ribbons(Minecraft mc) {
        if (!(mc.gui.screen() instanceof eternia.folk.client.MirrorScreen mirror)) return;   // the next step reports it
        for (String s : new String[] {"Race", "Rose ribbons", "Traits !", "Charming", "Deep lungs", "Done"}) { var at = mirror.spot(s); if (at == null) { LOG.info("Eternia smoke: appearance FAILED: no button {}", s); return; } click(mc, at[0], at[1]); }
    }

    /** Codex > Skills > Physical, with real clicks. */
    private static void skillTabs(Minecraft mc, double x, double y) {
        section(mc, eternia.codex.Codex.SKILLS);
        click(mc, x, y);
        LOG.info("Eternia smoke: skill tabs {}", mc.gui.screen() instanceof eternia.codex.Codex c && c.openPanel().equals("Physical") ? "OK" : "FAILED");
    }

    private static String keyName(String id) {
        var k = net.minecraft.client.KeyMapping.get(id);
        return k == null ? "(not registered)" : k.getTranslatedKeyMessage().getString();
    }

    static void log(Minecraft mc, String name) {
        var s = mc.gui.screen();
        String extra = s instanceof eternia.codex.Codex c ? " section " + c.section() + (c.character() == null ? "" : " with " + c.character().getClass().getSimpleName()) : "";
        LOG.info("Eternia UI step {} (screen: {}{})", name, s == null ? "none" : s.getClass().getSimpleName() + " '" + s.getTitle().getString() + "'", extra);
    }

    private static void key(Minecraft mc, int code) {
        long w = mc.getWindow().handle();
        mc.keyboardHandler.keyPress(w, 1, new KeyEvent(code, 0, 0));
        mc.keyboardHandler.keyPress(w, 0, new KeyEvent(code, 0, 0));
    }

    private static void move(Minecraft mc, double gx, double gy) {
        mc.mouseHandler.onMove(mc.getWindow().handle(), gx * SCALE, gy * SCALE, 0, 0);
    }

    /** Shift-clicks a hotbar slot of the open table (0 to 8), or with -2 and -1 its item and ink slots. */
    private static void quickMove(Minecraft mc, int hotbar) {
        var menu = mc.player.containerMenu;
        mc.gameMode.handleContainerInput(menu.containerId, hotbar < 0 ? hotbar + 2 : menu.slots.size() - 9 + hotbar, 0, net.minecraft.world.inventory.ContainerInput.QUICK_MOVE, mc.player);
    }

    /** Holds the left button through these points; the first is only the list line that was clicked. */
    private static void trace(Minecraft mc, double[][] path) {
        if (path.length < 2) { LOG.info("Eternia smoke: no pattern on screen"); return; }
        long w = mc.getWindow().handle();
        move(mc, path[1][0], path[1][1]);
        mc.mouseHandler.onButton(w, new MouseButtonInfo(InputConstants.MOUSE_BUTTON_LEFT, 0), 1);
        for (int i = 2; i < path.length; i++) { move(mc, path[i][0], path[i][1]); mc.mouseHandler.handleAccumulatedMovement(); }
        mc.mouseHandler.onButton(w, new MouseButtonInfo(InputConstants.MOUSE_BUTTON_LEFT, 0), 0);
    }

    static void click(Minecraft mc, double gx, double gy) {
        move(mc, gx, gy);
        long w = mc.getWindow().handle();
        mc.mouseHandler.onButton(w, new MouseButtonInfo(InputConstants.MOUSE_BUTTON_LEFT, 0), 1);
        mc.mouseHandler.onButton(w, new MouseButtonInfo(InputConstants.MOUSE_BUTTON_LEFT, 0), 0);
    }
}
