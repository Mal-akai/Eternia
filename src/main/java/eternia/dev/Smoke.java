package eternia.dev;

import java.util.List;
import net.minecraft.server.MinecraftServer;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.server.ServerStartedEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import org.slf4j.Logger;

/**
 * Automated launch test support, active only with -Deternia.smoke=true (set by the CI smoke run, never in
 * normal play).
 * On server start it summons a Rig Test creature at the world spawn and hurts it every few seconds so the
 * client exercises the model renderer and the bite animation; the renderer logs once it has drawn it.
 */
public final class Smoke {
    public static final boolean ACTIVE = Boolean.getBoolean("eternia.smoke");
    public static final Logger LOG = org.slf4j.LoggerFactory.getLogger("EterniaSmoke");
    private Smoke() {}

    public static void install() {
        if (!ACTIVE) return;
        LOG.info("Eternia smoke test mode active");
        if (Boolean.getBoolean("eternia.enchantshots") && net.neoforged.fml.loading.FMLEnvironment.getDist().isClient()) EnchantShots.install();
        NeoForge.EVENT_BUS.addListener(Smoke::started);
        NeoForge.EVENT_BUS.addListener(Smoke::tick);
        NeoForge.EVENT_BUS.addListener(Smoke::joined);
    }

    private static void run(MinecraftServer server, String command) {
        server.getCommands().performPrefixedCommand(server.createCommandSourceStack().withSuppressedOutput(), command);
    }

    /** For working on demonkind: {@code DEMON_ONLY=1 ./gradlew runServer -Psmoke} runs only its test and stops, in about 20 seconds. */
    private static final boolean DEMONS = System.getenv("DEMON_ONLY") != null;

    /** The same for the playtest menu: {@code PLAYTEST_ONLY=1 ./gradlew runServer -Psmoke}. */
    private static final boolean PLAYTEST = System.getenv("PLAYTEST_ONLY") != null;

    /** The same for the admin panel: {@code ADMIN_ONLY=1 ./gradlew runServer -Psmoke}. */
    private static final boolean ADMIN = System.getenv("ADMIN_ONLY") != null;

    /** The same for death and bodies: {@code DEATH_ONLY=1 ./gradlew runServer -Psmoke}. */
    private static final boolean BODIES = System.getenv("DEATH_ONLY") != null;

    /** The same for dust jackals: {@code JACKAL_ONLY=5 ./gradlew runServer -Psmoke} runs it five times, because they are unpredictable. */
    private static final boolean JACKALS = System.getenv("JACKAL_ONLY") != null;
    private static final boolean CREATURES = System.getenv("DISCOVERY_ONLY") != null;   // pages of creatures

    /** The same for characters and families: {@code FAMILY_ONLY=1 ./gradlew runServer -Psmoke}. */
    private static final boolean FAMILY = System.getenv("FAMILY_ONLY") != null;
    /** The same for the people of Veyr: {@code PEOPLE_ONLY=1 ./gradlew runServer -Psmoke}. */
    private static final boolean PEOPLE = System.getenv("PEOPLE_ONLY") != null;
    /** The same for the stories: {@code STORY_ONLY=1 ./gradlew runServer -Psmoke}. */
    private static final boolean STORY = System.getenv("STORY_ONLY") != null;
    /** The same for the land and the Chronicle: {@code LAND_ONLY=1 ./gradlew runServer -Psmoke}. */
    private static final boolean LAND = System.getenv("LAND_ONLY") != null;
    /** The same for fights between players: {@code FIGHT_ONLY=1 ./gradlew runServer -Psmoke}. */
    private static final boolean BOSSES = System.getenv("BOSS_ONLY") != null;   // and for the bosses
    private static final boolean FIGHTS = System.getenv("FIGHT_ONLY") != null;
    /** The same for settlements: {@code SETTLE_ONLY=1 ./gradlew runServer -Psmoke}. */
    private static final boolean SETTLE = System.getenv("SETTLE_ONLY") != null;
    /** The same for what abilities do beyond the fight: {@code ABILITY_ONLY=1 ./gradlew runServer -Psmoke}. */
    private static final boolean ABILITIES = System.getenv("ABILITY_ONLY") != null;

    /** The same for everything that uses what bosses leave: {@code SPOILS_ONLY=1 ./gradlew runServer -Psmoke}. */
    private static final boolean SPOILS = System.getenv("SPOILS_ONLY") != null;

    /** The same for the bosses of the deep: {@code DEEP_ONLY=1 ./gradlew runServer -Psmoke}. */
    private static final boolean DEEP = System.getenv("DEEP_ONLY") != null;

    private static void started(ServerStartedEvent e) {
        // Eternia's custom dimensions make vanilla flag the world as "experimental" and ask once before opening
        // it in singleplayer. Pre-confirm so the automated client can open the test world without a click.
        if (e.getServer().getWorldData() instanceof net.minecraft.world.level.storage.PrimaryLevelData data) data.withConfirmedWarning(true);
        if (Boolean.getBoolean("eternia.demonlook")) return;
        if (DEEP) { run(e.getServer(), "forceload add ~-32 ~-32 ~32 ~32"); LOG.info("Eternia smoke: {}", eternia.boss.Ladder.evenly(() -> eternia.boss.DeepTest.test(e.getServer().overworld()))); e.getServer().halt(false); return; }
        if (SPOILS) {
            var w = e.getServer().overworld(); run(e.getServer(), "forceload add ~-32 ~-32 ~32 ~32");
            for (String line : List.of(eternia.boss.Spoils.test(w), eternia.hunt.HuntTest.test(w), eternia.forging.WorkshopTest.test(w), eternia.settle.SettleTest.test(w))) LOG.info("Eternia smoke: {}", line);
            e.getServer().halt(false); return;
        }
        if (STORY) { LOG.info("Eternia smoke: {}", eternia.folk.StoryTest.test(e.getServer().overworld())); e.getServer().halt(false); return; }
        if (ADMIN) { LOG.info("Eternia smoke: {}", eternia.admin.AdminTest.test(e.getServer().overworld())); LOG.info("Eternia smoke: {}", eternia.admin.StoryToolsTest.test(e.getServer().overworld())); e.getServer().halt(false); return; }
        if (LAND) { LOG.info("Eternia smoke: {}", eternia.land.LandTest.test(e.getServer().overworld())); LOG.info("Eternia smoke: {}", eternia.statue.StatueTest.test(e.getServer().overworld())); e.getServer().halt(false); return; }
        if (BOSSES) { run(e.getServer(), "forceload add ~-32 ~-32 ~32 ~32"); LOG.info("Eternia smoke: {}", eternia.boss.Ladder.test(e.getServer().overworld())); LOG.info("Eternia smoke: {}", eternia.boss.Spoils.test(e.getServer().overworld())); for (String line : eternia.boss.Ladder.evenly(() -> eternia.boss.BossTest.test(e.getServer().overworld())).split("; ")) LOG.info("Eternia smoke: {}", line); LOG.info("Eternia smoke: {}", eternia.boss.Ladder.evenly(() -> eternia.boss.SeaTest.test(e.getServer().overworld()))); e.getServer().halt(false); return; }
        if (SETTLE) { LOG.info("Eternia smoke: {}", eternia.settle.SettleTest.test(e.getServer().overworld())); e.getServer().halt(false); return; }
        if (FAMILY) { LOG.info("Eternia smoke: {}", eternia.look.SelfTest.test(e.getServer().overworld())); LOG.info("Eternia smoke: {}", eternia.family.FamilyTest.test(e.getServer().overworld())); LOG.info("Eternia smoke: {}", eternia.family.BeingTest.test(e.getServer().overworld())); e.getServer().halt(false); return; }
        if (PEOPLE) { LOG.info("Eternia smoke: {}", eternia.margin.Margin.test()); LOG.info("Eternia smoke: {}", eternia.folk.PeopleTest.test(e.getServer().overworld())); LOG.info("Eternia smoke: {}", eternia.folk.CivicTest.test(e.getServer().overworld())); for (String line : eternia.city.town.TownTest.test(e.getServer().overworld()).split("\n")) LOG.info("Eternia smoke: {}", line); e.getServer().halt(false); return; }
        if (DEMONS || PLAYTEST || BODIES || ABILITIES || FIGHTS) { run(e.getServer(), "forceload add ~-16 ~-16 ~16 ~16"); return; }
        if (CREATURES) { LOG.info("Eternia smoke: {}", eternia.codex.DiscoveryTest.test(e.getServer().overworld())); e.getServer().halt(false); return; }
        if (JACKALS) { run(e.getServer(), "forceload add ~-16 ~-16 ~16 ~16"); for (int i = Integer.parseInt(System.getenv("JACKAL_ONLY")); i > 0; i--) LOG.info("Eternia smoke: {}", eternia.creature.JackalTest.test(e.getServer().overworld())); e.getServer().halt(false); return; }
        MessageTest.listen();
        LOG.info("Eternia smoke: {}", eternia.rewards.LootTest.test(e.getServer().overworld()));
        LOG.info("Eternia smoke: {}", eternia.rewards.Rewards.dailyTest(e.getServer().overworld()));
        run(e.getServer(), "forceload add ~ ~");
        run(e.getServer(), "summon eternia:rig_test ~ ~1 ~2");
        run(e.getServer(), "summon eternia:graybox_dragon ~6 ~1 ~6");
        // A live Dragonkind dragon with its full AI, so its server logic runs during the test.
        run(e.getServer(), "summon eternia_dragonkind:inferno_dragon ~-12 ~2 ~-12");
        run(e.getServer(), "save-all flush");
        LOG.info("Eternia smoke: {}", eternia.hunt.HuntTest.test(e.getServer().overworld()));
        LOG.info("Eternia smoke: {}", eternia.artisans.ConnectionsTest.test(e.getServer().overworld()));
        LOG.info("Eternia smoke: {}", eternia.fun.FunTest.test(e.getServer().overworld()));
        LOG.info("Eternia smoke: {}", eternia.guide.GuideTest.test(e.getServer().overworld()));
        LOG.info("Eternia smoke: {}", eternia.codex.DiscoveryTest.test(e.getServer().overworld()));
        LOG.info("Eternia smoke: {}", eternia.forging.WorkshopTest.test(e.getServer().overworld()));
        LOG.info("Eternia smoke: {}", eternia.science.ScienceTest.test(e.getServer().overworld()));
        LOG.info("Eternia smoke: {}", eternia.world.NatureTest.test(e.getServer().overworld()));
        LOG.info("Eternia smoke: {}", eternia.dragonkind.BodyTest.test(e.getServer().overworld()));
        run(e.getServer(), "forceload add ~-16 ~-16 ~16 ~16");   // the lair test below needs these chunks awake
        LOG.info("Eternia smoke: {}", eternia.mythical.MythicalTest.test(e.getServer().overworld()));
        LOG.info("Eternia smoke: {}", eternia.boss.Ladder.test(e.getServer().overworld()));
        LOG.info("Eternia smoke: {}", eternia.boss.Spoils.test(e.getServer().overworld()));
        LOG.info("Eternia smoke: {}", eternia.boss.Ladder.evenly(() -> eternia.boss.BossTest.test(e.getServer().overworld()))); LOG.info("Eternia smoke: {}", eternia.boss.Ladder.evenly(() -> eternia.boss.SeaTest.test(e.getServer().overworld())));
        LOG.info("Eternia smoke: {}", eternia.boss.Ladder.evenly(() -> eternia.boss.DeepTest.test(e.getServer().overworld())));
        LOG.info("Eternia smoke: {}", eternia.creature.JackalTest.test(e.getServer().overworld()));
        LOG.info("Eternia smoke: {}", eternia.mimic.MimicTest.test(e.getServer().overworld()));
        LOG.info("Eternia smoke: {}", eternia.life.LifeTest.test(e.getServer().overworld()));
        LOG.info("Eternia smoke: {}", eternia.life.TribeTest.test(e.getServer().overworld()));
        LOG.info("Eternia smoke: {}", eternia.life.FolkTest.test(e.getServer().overworld()));
        LOG.info("Eternia smoke: {}", eternia.look.SelfTest.test(e.getServer().overworld())); LOG.info("Eternia smoke: {}", eternia.family.FamilyTest.test(e.getServer().overworld())); LOG.info("Eternia smoke: {}", eternia.family.BeingTest.test(e.getServer().overworld()));
        LOG.info("Eternia smoke: {}", eternia.folk.PeopleTest.test(e.getServer().overworld())); LOG.info("Eternia smoke: {}", eternia.folk.CivicTest.test(e.getServer().overworld()));
        for (String line : eternia.city.town.TownTest.test(e.getServer().overworld()).split("\n")) LOG.info("Eternia smoke: {}", line);
        LOG.info("Eternia smoke: {}", eternia.land.LandTest.test(e.getServer().overworld()));
        LOG.info("Eternia smoke: {}", eternia.statue.StatueTest.test(e.getServer().overworld()));
        LOG.info("Eternia smoke: {}", eternia.settle.SettleTest.test(e.getServer().overworld()));
        LOG.info("Eternia smoke: {}", eternia.margin.Margin.test());
        LOG.info("Eternia smoke: {}", eternia.folk.StoryTest.test(e.getServer().overworld()));
        LOG.info("Eternia smoke: {}", eternia.evolution.EvolutionTest.test(e.getServer().overworld()));
        // Well away from spawn, where the client half builds its own set.
        LOG.info("Eternia smoke: {}", eternia.sites.Sites.test(e.getServer().overworld(), new net.minecraft.core.BlockPos(-3000, 64, -3000)));
        LOG.info("Eternia smoke: {}", eternia.world.DisasterTest.test(e.getServer().overworld()));
        LOG.info("Eternia smoke: {}", eternia.combat.GuardTest.test(e.getServer().overworld()));
        LOG.info("Eternia smoke: {}", eternia.combat.ClashTest.test(e.getServer().overworld()));
        LOG.info("Eternia smoke: {}", eternia.vesper.Vesper.smoke(e.getServer().overworld()));
        LOG.info("Eternia smoke: {}", eternia.economy.Money.smoke(e.getServer().overworld()));
        LOG.info("Eternia smoke: summoned rig_test at spawn");
    }

    /** When the test player joins: face north, slightly down, and place both creatures in plain view. */
    private static void joined(net.neoforged.neoforge.event.entity.player.PlayerEvent.PlayerLoggedInEvent e) {
        if (Mock.is(e.getEntity()) || DEMONS || BODIES || Boolean.getBoolean("eternia.demonlook")) return;
        var server = e.getEntity().level().getServer();
        if (server == null) return;
        String who = e.getEntity().getScoreboardName();
        run(server, "time set noon");
        run(server, "disaster natural false");   // a chance quake must not reshape the stage
        run(server, "gamerule advance_time false");
        run(server, "gamerule doDaylightCycle false");
        run(server, "weather clear");
        // A stone stage in open sky, so terrain and trees never hide the creatures from the camera.
        run(server, "execute at " + who + " run fill ~-10 ~20 ~-16 ~10 ~20 ~4 minecraft:smooth_stone");
        run(server, "execute at " + who + " run summon eternia:rig_test ~-3 ~21 ~");
        run(server, "execute at " + who + " run summon eternia:graybox_dragon ~3 ~21 ~-6");
        run(server, "execute at " + who + " run summon eternia_dragonkind:inferno_dragon ~-5 ~21 ~-10 {NoAI:1b}");
        run(server, "gamemode spectator " + who);
        run(server, "execute at " + who + " run tp " + who + " ~ ~27 ~9 180 35");
        // Exercise the skill tree through the real server rules: points, purchases, prerequisites and abilities.
        var player = server.getPlayerList().getPlayerByName(who);
        if (player != null) {
            eternia.progress.Buffs.quiet = true;   // the ability is rolled at random; BuffTest tries every buff on its own
            // Character creation (#34): Systemus is on by default, so a new soul waits in the White Room.
            LOG.info("Eternia smoke: {}", eternia.creation.WhiteRoom.test(server));
            String first = eternia.artisans.PlayerWord.key(player);
            boolean pending = eternia.creation.Creation.pending(player);
            LOG.info("Eternia smoke: {}", eternia.creation.Creation.smokeRolls(player));
            LOG.info("Eternia smoke: {}", com.eternia.glory.shop.GloryShop.smoke(player));
            LOG.info("Eternia smoke: {}", eternia.creation.Creation.smokeWheel(player));
            boolean rerolled = eternia.creation.Creation.reroll(player);
            String second = eternia.artisans.PlayerWord.key(player);
            eternia.race.Birth.offer(player, "human");   // an ordinary human, so no test depends on the roll
            boolean made = eternia.creation.Creation.complete(player, 1, "warrior");
            boolean again = eternia.creation.Creation.complete(player, 0, "scholar");
            LOG.info("Eternia smoke: {}", eternia.creation.Creation.smokeRace(player));
            LOG.info("Eternia smoke: {}", eternia.creation.Creation.smokeBackgrounds(player));
            LOG.info("Eternia smoke: creation pending={} reroll={} word {} -> {} (different={}), created={}, second attempt refused={}, gift={}, owned={}",
                pending, rerolled, first, second, !first.equals(second), made, !again,
                eternia.artisans.PlayerPoints.journal(player).getStringOr("gift", ""), eternia.progress.Progress.owned(player));
            // Systemus seal, then the soul tree: soul points come from maximum-Tao milestones once the seal lifts.
            run(server, "eternia systemus return");
            eternia.artisans.PlayerPoints.grant(player, 500); // Physical Points for the Character allocation test
            LOG.info("Eternia smoke: character {}", eternia.artisans.PlayerPoints.testInvest(player, 2));
            LOG.info("Eternia smoke: {}", eternia.artisans.PlayerPoints.testTraining(player));
            eternia.progress.Progress.smokeBuy(player, "sturdy_vessel");
            LOG.info("Eternia smoke: sealed={} tao max={} (seal holds at 10), soul nodes while sealed {}", eternia.artisans.PlayerPoints.sealed(player),
                eternia.artisans.PlayerPoints.taoBase(player), eternia.artisans.PlayerPoints.soulNodes(player));
            run(server, "eternia admin unseal " + who);
            run(server, "eternia admin tao " + who + " 400 400");
            eternia.artisans.PlayerPoints.soulTick(player, 0, 0);
            eternia.word.Words.check(player);
            for (String node : new String[]{"sturdy_vessel", "deep_breath", "keen_edge", "fleet"})
                eternia.progress.Progress.smokeBuy(player, node);
            LOG.info("Eternia smoke: soul tree nodes {} , {} soul points left (peak {}), word known={} usable stage={}", eternia.artisans.PlayerPoints.soulNodes(player),
                eternia.artisans.PlayerPoints.soulFree(player), eternia.artisans.PlayerPoints.soulPeak(player), eternia.word.Words.known(player), eternia.word.Words.stage(player));
            LOG.info("Eternia smoke: owned abilities {}", eternia.progress.Progress.owned(player));
            // Word: the rolled Word, then every verb power once (both forms) so each code path runs.
            LOG.info("Eternia smoke: rolled Word {} (stage {}, capacity {})", eternia.artisans.PlayerWord.key(player), eternia.artisans.PlayerWord.stage(player), eternia.artisans.PlayerWord.capacity(player));
            // Cast everything high above spawn, at a dummy of its own, so the creatures the camera films are untouched.
            double ox = player.getX(), oy = player.getY(), oz = player.getZ(); float oyaw = player.getYRot(), opitch = player.getXRot();
            player.teleportTo(ox, oy + 120, oz);
            run(server, "execute at " + who + " run summon minecraft:husk ^ ^ ^3 {NoAI:1b,NoGravity:1b,Tags:[\"eternia_cast_dummy\"]}");
            int worked = 0, total = 0;
            for (var power : eternia.word.WordPowers.ALL.values())
                for (var ex : power.expressions())
                    for (boolean en : new boolean[]{false, true}) {
                        total++;
                        try { ex.cast().apply(player, en); worked++; }
                        catch (Exception ex2) { LOG.error("Eternia smoke: Word {} ability {} failed", power.word(), ex.name(), ex2); }
                    }
            LOG.info("Eternia smoke: {} Words, ran {} Word ability casts without errors out of {}", eternia.word.WordPowers.ALL.size(), worked, total);
            // Every Arts ability once.
            int okA = 0;
            for (var a : eternia.progress.Abilities.ALL.values()) {
                if (a.id().equals("soul_sanctum")) { okA++; continue; } // tested on its own below (it changes dimension)
                try { a.cast().apply(player); okA++; }
                catch (Exception ex2) { LOG.error("Eternia smoke: ability {} failed", a.id(), ex2); }
            }
            eternia.unique.UniqueTest.settle(player);
            LOG.info("Eternia smoke: ran {} Arts abilities without errors out of {}", okA, eternia.progress.Abilities.ALL.size());
            // And again with nothing to hit: every move must still go off at the spot you look at (no target needed).
            run(server, "kill @e[tag=eternia_cast_dummy]");
            int okW = 0;
            for (var a : eternia.progress.Abilities.ALL.values()) {
                if (a.id().equals("soul_sanctum")) { okW++; continue; }
                try { a.cast().apply(player); okW++; }
                catch (Exception ex2) { LOG.error("Eternia smoke: ability {} failed with no target", a.id(), ex2); }
            }
            eternia.unique.UniqueTest.settle(player);
            LOG.info("Eternia smoke: ran {} abilities with no target without errors out of {}", okW, eternia.progress.Abilities.ALL.size());
            run(server, "execute at " + who + " run summon minecraft:husk ^ ^ ^3 {NoAI:1b,NoGravity:1b,Tags:[\"eternia_cast_dummy\"]}");
            int okV = 0;
            for (var theme : eternia.power.Vfx.Theme.values()) {
                try { eternia.power.Vfx.cast(player, theme, 2); eternia.power.Vfx.self(player, theme, 2); okV++; }
                catch (Exception ex2) { LOG.error("Eternia smoke: cast effect {} failed", theme, ex2); }
            }
            LOG.info("Eternia smoke: played {} cast effect themes out of {}", okV, eternia.power.Vfx.Theme.values().length);
            LOG.info("Eternia smoke: {}", eternia.progress.Sanctum.test(server));
            LOG.info("Eternia smoke: {}", eternia.word.SpecPowers.test());
            LOG.info("Eternia smoke: {}", eternia.progress.Skills.census());
            LOG.info("Eternia smoke: {}", eternia.creature.CreatureTest.test(server.overworld(), player));
            LOG.info("Eternia smoke: {}", eternia.dragonkind.AnatomyTest.test(server.overworld(), player));
            LOG.info("Eternia smoke: {}", eternia.power.Vfx.rulesTest());
            LOG.info("Eternia smoke: {}", eternia.creation.FirstBreath.selfTest());
            LOG.info("Eternia smoke: {}", eternia.world.SkillWeather.test(player));
            LOG.info("Eternia smoke: {}", eternia.world.Seasons.test(player));
            LOG.info("Eternia smoke: {}", eternia.world.Disasters.test(player));
            LOG.info("Eternia smoke: {}", eternia.world.Exposure.test(player));
            LOG.info("Eternia smoke: {}", eternia.world.Wildlife.test(player));
            LOG.info("Eternia smoke: {}", eternia.combat.Legendary.test(server.overworld(), player));
            LOG.info("Eternia smoke: {}", eternia.world.Wind.test());
            LOG.info("Eternia smoke: {}", unborn(player, () -> EnchantTest.test(server.overworld(), player)));
            LOG.info("Eternia smoke: {}", eternia.artisans.Enchanting.test(player));
            LOG.info("Eternia smoke: {}", eternia.sites.Sites.test(server.overworld(), player.blockPosition()));
            LOG.info("Eternia smoke: {}", com.eternia.dungeons.DungeonKeyTest.test(player, eternia.sites.Sites.AT[5]));
            LOG.info("Eternia smoke: {}", eternia.rewards.Rewards.test(player));
            LOG.info("Eternia smoke: {}", unborn(player, () -> eternia.relics.RelicPowers.test(player)));
            var shields = new java.util.ArrayList<net.minecraft.world.item.Item>();
            for (var item : net.minecraft.core.registries.BuiltInRegistries.ITEM) if (item instanceof net.minecraft.world.item.ShieldItem) shields.add(item);
            LOG.info("Eternia smoke: {}", unborn(player, () -> eternia.item.Shields.test(player, shields)));
            LOG.info("Eternia smoke: {}", unborn(player, () -> eternia.combat.Swordplay.test(player)));
            LOG.info("Eternia smoke: {}", eternia.race.Physiology.test(player));
            LOG.info("Eternia smoke: {}", unborn(player, () -> eternia.race.UndeathTest.test(player)));
            LOG.info("Eternia smoke: {}", eternia.race.Birth.test(player));
            LOG.info("Eternia smoke: {}", unborn(player, () -> eternia.magic.SpellTest.test(player)));
            LOG.info("Eternia smoke: {}", eternia.race.DragonBlood.test(player));
            LOG.info("Eternia smoke: {}", eternia.race.Vampire.test(player));
            LOG.info("Eternia smoke: {}", eternia.race.Wish.test());
            if (System.getProperty("eternia.smoke.breath") == null) eternia.dragonkind.BreathTest.soon(player);
            try { LOG.info("Eternia smoke: {}", eternia.progress.Mastery.test(player)); }
            catch (Exception ex2) { LOG.error("Eternia smoke: mastery failed", ex2); }
            // Leave some mastery on the test player for the skills page screenshot: the first skill mastered, the rest part way.
            var practised = eternia.progress.Progress.owned(player);
            for (int i = 0; i < practised.size(); i++) run(server, "execute as " + who + " run skilltree mastery " + practised.get(i) + (i == 0 ? " 100" : " 52"));
            LOG.info("Eternia smoke: {}", eternia.progress.Packages.test(player));
            LOG.info("Eternia smoke: {}", eternia.progress.Awakened.test(server.overworld(), player.blockPosition()));
            LOG.info("Eternia smoke: {}", unborn(player, () -> eternia.mythic.MythicTest.test(player)));
            LOG.info("Eternia smoke: {}", eternia.progress.BuildTest.test(player));
            LOG.info("Eternia smoke: {}", unborn(player, () -> eternia.dragonkind.WingDamageTest.test(player)));
            LOG.info("Eternia smoke: {}", unborn(player, () -> eternia.dragonkind.WingAuraTest.test(player)));
            LOG.info("Eternia smoke: {}", eternia.unique.UniqueTest.test(player));
            LOG.info("Eternia smoke: soul sanctum {}", eternia.progress.Sanctum.testOpen(player));
            // Legendary playtest powers: Ketsu's Break Strike punch on a fresh dummy, and Mahō's Quantum Rain.
            boolean wasSpectator = player.isSpectator(), wasCreative = player.isCreative();
            run(server, "gamemode creative " + who); // the test player is a spectator, and spectators cannot cast
            run(server, "execute as " + who + " run eternia_profile enter origin_ketsu");
            run(server, "execute at " + who + " run summon minecraft:husk ^ ^ ^3 {NoAI:1b,NoGravity:1b,Tags:[\"eternia_cast_dummy\"]}");
            var dummies = player.level().getEntitiesOfClass(net.minecraft.world.entity.LivingEntity.class, player.getBoundingBox().inflate(8),
                x -> x.entityTags().contains("eternia_cast_dummy") && x.isAlive());
            LOG.info("Eternia smoke: {}", dummies.isEmpty() ? "Ketsu punch: no dummy" : KetsuPunch.test(player, dummies.get(dummies.size() - 1)));
            LOG.info("Eternia smoke: {}", KetsuPunch.testAir(player));
            run(server, "execute as " + who + " run eternia_profile exit");
            run(server, "execute as " + who + " run eternia_profile enter maho");
            run(server, "execute as " + who + " run eternia_profile charge_test 9");
            run(server, "execute as " + who + " at @s run eternia_profile cast legend_maho_quantum_rain");
            LOG.info("Eternia smoke: Quantum Rain cast; Event Horizon {}", EventHorizon.status(player)); // waves run on later ticks
            run(server, "gamemode " + (wasSpectator ? "spectator " : wasCreative ? "creative " : "survival ") + who);
            run(server, "kill @e[tag=eternia_cast_dummy]");
            player.removeAllEffects(); player.setDeltaMovement(net.minecraft.world.phys.Vec3.ZERO); player.fallDistance = 0;
            run(server, String.format(java.util.Locale.ROOT, "tp %s %.3f %.3f %.3f %.1f %.1f", who, ox, oy, oz, oyaw, opitch));
            player.connection.send(new net.minecraft.network.protocol.game.ClientboundSetEntityMotionPacket(player));
            player.setHealth(player.getMaxHealth());
            eternia.progress.Buffs.quiet = false;
        }
        LOG.info("Eternia smoke: placed creatures in front of {}", who);
    }

    /** Set by .github/smoke.sh: the game closes itself once its tests are over, so nobody waits for a time limit. */
    static final boolean STOP = System.getenv("SMOKE_STOP") != null;
    private static int rest;

    private static boolean lairsTested, demonsTested;

    /**
     * Runs a test with the player's birth ability set aside. It is rolled at random, and some of them dodge or soften
     * a blow now and then ("What Are the Odds" misses one in ten), which made tests that count on a hit fail by chance.
     */
    private static String unborn(net.minecraft.server.level.ServerPlayer p, java.util.function.Supplier<String> test) {
        String born = eternia.artisans.PlayerPoints.journal(p).getStringOr("package", "");
        eternia.artisans.PlayerPoints.journal(p).putString("package", "");
        try { return test.get(); }
        finally { eternia.artisans.PlayerPoints.journal(p).putString("package", born); }
    }

    private static void tick(ServerTickEvent.Post e) {
        if (!demonsTested && e.getServer().isDedicatedServer() && eternia.dragonkind.LairTest.ready(e.getServer().overworld())) {
            demonsTested = true;
            if (FIGHTS) { LOG.info("Eternia smoke: {}", eternia.combat.GuardTest.test(e.getServer().overworld())); LOG.info("Eternia smoke: {}", eternia.combat.ClashTest.test(e.getServer().overworld())); e.getServer().halt(false); return; }
            LOG.info("Eternia smoke: {}", eternia.unique.CataclysmTest.test(e.getServer().overworld()));
            LOG.info("Eternia smoke: {}", eternia.unique.FourthLawTest.test(e.getServer().overworld()));
            LOG.info("Eternia smoke: {}", eternia.unique.LastLawTest.test(e.getServer().overworld()));
            if (ABILITIES) { LOG.info("Eternia smoke: {}", eternia.progress.BuffTest.test(e.getServer().overworld())); LOG.info("Eternia smoke: {}", eternia.progress.MightTest.test(e.getServer().overworld())); e.getServer().halt(false); return; }
            LOG.info("Eternia smoke: {}", eternia.admin.AdminTest.test(e.getServer().overworld()));
            LOG.info("Eternia smoke: {}", eternia.admin.StoryToolsTest.test(e.getServer().overworld()));
            LOG.info("Eternia smoke: {}", eternia.playtest.PlaytestTest.test(e.getServer().overworld()));
            if (PLAYTEST) { LOG.info("Eternia smoke: {}", eternia.playtest.PlaytestTest.sweep(e.getServer().overworld())); e.getServer().halt(false); return; }
            LOG.info("Eternia smoke: {}", eternia.death.DeathTest.test(e.getServer().overworld()));
            LOG.info("Eternia smoke: {}", eternia.soulbind.SoulbindTest.test(e.getServer().overworld()));
            if (BODIES) { e.getServer().halt(false); return; }
            LOG.info("Eternia smoke: {}", eternia.progress.BuffTest.test(e.getServer().overworld()));
            LOG.info("Eternia smoke: {}", eternia.progress.MightTest.test(e.getServer().overworld()));
            LOG.info("Eternia smoke: {}", eternia.progress.AscensionTest.test(e.getServer().overworld()));
            LOG.info("Eternia smoke: {}", eternia.race.DragonFormTest.test(e.getServer().overworld()));
            LOG.info("Eternia smoke: {}", eternia.race.DragonKindTest.test(e.getServer().overworld()));
            LOG.info("Eternia smoke: {}", eternia.race.HumanKindTest.test(e.getServer().overworld()));
            LOG.info("Eternia smoke: {}", eternia.race.BeastKindTest.test(e.getServer().overworld()));
            LOG.info("Eternia smoke: {}", eternia.race.DemonTest.test(e.getServer().overworld()));
            LOG.info("Eternia smoke: {}", eternia.power.KeptHealth.test(e.getServer().overworld()));
            LOG.info("Eternia smoke: {}", MessageTest.result());
            if (DEMONS) e.getServer().halt(false);
        }
        if (!lairsTested && eternia.dragonkind.LairTest.ready(e.getServer().overworld())) {
            lairsTested = true;
            LOG.info("Eternia smoke: {}", eternia.dragonkind.LairTest.test(e.getServer().overworld()));
        }
        if (e.getServer().getTickCount() % 60 == 0) run(e.getServer(), "damage @e[type=eternia:rig_test,limit=3] 1");
        eternia.dragonkind.BreathTest.tick();
        String pulse = eternia.creature.CreatureTest.tick();
        if (pulse != null) LOG.info("Eternia smoke: {}", pulse);
        // Ten quiet seconds with every creature awake, then a normal stop, which saves the world for the client.
        if (STOP && e.getServer().isDedicatedServer() && demonsTested && lairsTested && ++rest == 200) {
            e.getServer().setWeatherParameters(0, 0, false, false);   // the ability tests leave a minute of rain, and the client's weather test needs a calm sky
            LOG.info("Eternia smoke: server tests finished");
            e.getServer().halt(false);
        }
    }
}
