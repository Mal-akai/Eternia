package eternia.boss;

import eternia.city.Capital;
import java.util.List;
import net.neoforged.neoforge.common.Tags;
import net.minecraft.tags.BiomeTags;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.registries.DeferredItem;

/** The bosses of dungeons, cities and the sky. Each one is made here as a {@link BossSpec}; its fight is a class of its own. */
public final class HighBosses {
    private HighBosses() {}
    /** Outside the walls of a city, but no further than this from it. */
    static final int SUBURB = 128;
    /** How high up the ram with the thundercloud grazes. */
    static final int HIGH = 110;
    private static final Place.Test SUBURBS = (w, p, at) -> Capital.intersects(w, at, SUBURB) && !Capital.intersects(w, at, 8);

    private static final java.util.Set<net.minecraft.world.level.levelgen.structure.StructureType<?>> OLD = java.util.Set.of(net.minecraft.world.level.levelgen.structure.StructureType.STRONGHOLD, net.minecraft.world.level.levelgen.structure.StructureType.DESERT_PYRAMID, net.minecraft.world.level.levelgen.structure.StructureType.JUNGLE_TEMPLE, net.minecraft.world.level.levelgen.structure.StructureType.WOODLAND_MANSION, net.minecraft.world.level.levelgen.structure.StructureType.RUINED_PORTAL);
    /** Within about five chunks of a ruin or the way into a dungeon. */
    private static final Place.Test RUINS = (w, p, at) -> {
        var c = net.minecraft.world.level.ChunkPos.containing(at);
        for (int x = -5; x <= 5; x++) for (int z = -5; z <= 5; z++) if (w.hasChunk(c.x() + x, c.z() + z) && !w.structureManager().startsForStructure(c.x() + x, c.z() + z, s -> s instanceof eternia.sites.Sites.Site || OLD.contains(s.type())).isEmpty()) return true;
        return false;
    };

    public static BossSpec PALLBEARER, COPYCAT, DEADBOLT, COO, KETTLEDRUM, WEATHERCOCK, CURFEW, CUMULONIMBAA, RACCOONTEUR, MOOMENTUM, BILL, KNIGHTMARE, DINGBAT, GUSTAV, WRAPSTAR, VANGECKO, URSA, PAIGE, MARY, HARE, WAXY, STATUE, BUFFOON, SCHEMER, SUPREME;
    static BossSpec.PropType GRAVE, LIT, DARK, TUFT, BARREL, PARCEL, CHAPEL, PAGE, MOON, WAX, FLAME, SEAL, ANCHOR, ROD, ROD_LIT;
    static BossSpec.PropType[] POTS, RECRUITS;
    static DeferredItem<BossItem> GRAVE_CONCERN, MIRROR, LOCKDOWN, COURT, METRONOME, CHANGE, STORY, NINE, SHELLS, TRAIL, SENDER, GAMBIT, DINNER, STORM, SONG, MASTERSTROKE, WISH, TWIST, MAGIC, BOUNCE, DAWN, ADJOURN, RISE, INCOME, REIGN;

    /** Called before the registries close. */
    static void all() {
        HighGear.listen();
        pallbearer(); copycat(); deadbolt(); coo(); kettledrum(); weathercock(); curfew(); cumulonimbaa(); raccoonteur(); moomentum(); bill(); knightmare(); dingbat(); gustav(); wrapstar(); vangecko(); ursa(); paige(); mary(); hare(); waxy(); statue(); buffoon(); schemer(); supreme();
    }

    /** Puts a boss in the room of a site that is being built: it waits there for good, facing {@code yaw}, and lets go of whoever is further than {@code leash} from its spot. */
    public static void keep(ServerLevelAccessor l, BossSpec b, Vec3 at, float yaw, double leash) {
        Boss it = b.type.get().create(l.getLevel(), EntitySpawnReason.STRUCTURE); if (it == null) return;
        it.snapTo(at.x, at.y, at.z, yaw, 0); it.setYBodyRot(yaw); it.setYHeadRot(yaw); it.hold(at, leash); l.addFreshEntityWithPassengers(it);
    }

    private static void pallbearer() {
        var b = PALLBEARER = BossSpec.of("pallbearer", "The Pallbearer", "It buries its own wounds").level(16).body(Pallbearer::new, 2.8f, 4.2f).color(0xff9a3d)
            .codex("A beetle in a top hat who carries coffins for a living. It **buries the health you take from it** and digs it up again later.",
                "Every time it loses an eighth of its health, a **grave** appears. **Smash the grave** (3 hits) within 12 seconds, or it gets the health back. Smash the one it is **digging up** and it is **stunned**.",
                "The **last room of a crypt**. It waits there and never leaves.",
                "**Grave Concern** gives back half the health you lost in the last 5 seconds.", "Crypts");
        GRAVE = b.prop("pallbearer_grave", 1.3f, 1.5f, 3, () -> Blocks.ROOTED_DIRT, true);
        GRAVE_CONCERN = b.special("grave_concern", "Rest in pieces. Your pieces, please.", List.of("Use: dig up half the health you lost", "in the last 5 seconds, and at least a heart.", "Every 60 seconds."), 1200, HighGear::dig);
        b.weapon("undertakers_spade", 1.3, 1300, Rarity.RARE, BossSpec.mends("grave_chitin"), "Business is always good.", List.of("Every kill with it heals 10% of your health."), HighGear::bury);
        b.charge("wake_candle", "It is called a wake for a reason.", List.of("Use: every monster within 24 blocks glows", "through walls for 15 seconds."), 100, HighGear::wake);
        b.material("grave_chitin", Rarity.UNCOMMON, "Black, orange, and very formal.");
        b.material("soul_wick", Rarity.RARE, "Still burning. Nobody lit it.");
        b.material("coffin_nail", Rarity.COMMON, "One more of these and that is it.");
        b.armour("Dressed for somebody else's big day.", HighArmour.BURY);
    }

    private static void copycat() {
        var b = COPYCAT = BossSpec.of("copycat", "Copycat", "It fights with your own moves").level(8).body(Copycat::new, 2.4f, 3.4f).color(0xffd25a)
            .codex("A stone cat that **learns from you**. The three stones over its head show the **last three moves** it saw. Then it plays them back.",
                "**Mix your moves.** Three **different** ones make it **trip and fall**. Three of the **same** make its copies hit **50% harder**. When it holds up its **mirror**, use a **heavy strike**. When it winds up, a **quick hit** stops it.",
                "The **heart of a labyrinth**. It looks like a statue until you hit it.",
                "**Hindsight** sends half of every blow back for 5 seconds.", "Labyrinths");
        MIRROR = b.special("hindsight", "Everything is clearer in it.", List.of("Use: for 5 seconds, half of every blow", "goes back to whoever struck it. Every 45 seconds."), 900, HighGear::mirror);
        b.weapon("double_entendre", 1.7, 1300, Rarity.RARE, BossSpec.mends("riddle_stone"), "It means it both ways.", List.of("Every third full swing lands twice:", "3 more damage."), HighGear::twice);
        b.charge("smoke_and_mirrors", "Now you see you.", List.of("Use: turn invisible for 5 seconds.", "Monsters within 16 blocks forget you."), 200, HighGear::vanish);
        b.material("riddle_stone", Rarity.UNCOMMON, "What has four legs and your sword arm?");
        b.material("mirror_shard", Rarity.RARE, "Your reflection is a moment late.");
        b.material("stone_whisker", Rarity.COMMON, "It twitches when you lie.");
        b.armour("It asks itself riddles at night.", HighArmour.COPY);
    }

    private static void deadbolt() {
        var b = DEADBOLT = BossSpec.of("deadbolt", "Deadbolt", "It can only be opened").level(24).body(Deadbolt::new, 2.8f, 2.8f).color(0xffc23d)
            .codex("A pangolin that swallowed a bank vault, or the other way round. While its **locks** hold, blows do **80% less**.",
                "**Hold attack for a heavy strike**, or **plunge** from above: each one **opens a lock**. Other blows only wear a lock down. With all four open it lies **wide open for 8 seconds**. When it throws its **ring of chains**, you can't leave it for a while, so watch its tail.",
                "**Asleep in the treasury of a sealed vault.** It wakes when you hit it.",
                "**Lockdown** chains up every foe within 5 blocks.", "Sealed vaults");
        LOCKDOWN = b.special("lockdown", "For your own safety.", List.of("Use: chain up every foe within 5 blocks.", "Every 40 seconds."), 800, HighGear::chain);
        b.weapon("bolt_cutter", 1.1, 1500, Rarity.RARE, BossSpec.mends("vault_plate"), "Opens anything once.", List.of("Full swings do 4 more damage", "to foes in armour."), HighGear::cut);
        b.charge("pocket_spring", "Do not sit on it.", List.of("Use: jump about 8 blocks up", "and float down."), 60, HighGear::spring);
        b.material("vault_plate", Rarity.UNCOMMON, "Insured for more than you are.");
        b.material("brass_tumbler", Rarity.RARE, "Click. Click. Click. Open.");
        b.material("vault_spring", Rarity.COMMON, "Under a lot of pressure.");
        b.armour("The combination is on the inside.", HighArmour.SAFE);
    }

    private static void coo() {
        var b = COO = BossSpec.of("coo_detat", "Coo d'État", "His pigeons take the blows").level(36).body(PigeonKing::new, 2.2f, 3.2f).color(0xff5a5a)
            .arrives(Place.land(x -> !x.is(BiomeTags.IS_OCEAN) && !x.is(BiomeTags.IS_RIVER)).when(SUBURBS).when(Place.DAY), "The pigeons have a king now", "**Coo d'État** holds court outside the city, to the **{way}**. **Bring bread.**")
            .codex("The king of every city pigeon. **Eight pigeons fly round him**, and each one **takes one blow** for him.",
                "**Drop bread or seeds** on the ground. King and court come down to eat, and **nobody guards him** for 5 seconds. **Jump over** the rings when he coos. When he beats his wings, **stab your sword into the ground** to stay where you are.",
                "**Outside the walls of a city**, by day.",
                "**Court of Coos** sends three pigeons to take blows for you.", "Near cities, by day");
        COURT = b.special("court_of_coos", "Long live whoever has the bread.", List.of("Use: three pigeons each take one blow", "for you, for 30 seconds. Every 60 seconds."), 1200, HighGear::court);
        b.weapon("coup_de_grace", 1.9, 1300, Rarity.RARE, BossSpec.mends("crown_gilt"), "The last word, politely.", List.of("Full swings do 5 more damage to a foe", "with less than 30% of its health."), HighGear::finish);
        b.charge("breadcrumbs", "Nobody can resist them.", List.of("Use: monsters within 14 blocks leave you", "alone and walk here, for 5 seconds."), 200, HighGear::crumbs);
        b.material("royal_feather", Rarity.UNCOMMON, "Ruffled, but noble.");
        b.material("crown_gilt", Rarity.RARE, "Heavy is the head, for a pigeon.");
        b.material("pigeon_post", Rarity.COMMON, "Sealed. It smells of bread.");
        b.armour("Stale bread is a tax.", HighArmour.COURT);
    }

    private static void kettledrum() {
        var b = KETTLEDRUM = BossSpec.of("kettledrum", "Kettledrum", "It plays the storm").level(20).body(Kettledrum::new, 2.8f, 3.8f).color(0x8fe6ff)
            .arrives(Place.land(x -> !x.is(BiomeTags.IS_OCEAN) && !x.is(BiomeTags.IS_RIVER)).when(Place.STORM), "That was not thunder", "Something **drums in the storm** to the **{way}**.")
            .codex("An ape with a thundercloud on its back. It **drums its attack first**, and then the same beat comes along the ground.",
                "**Listen to the 3 or 4 beats.** Then **jump or dodge on the same beat**, once for each ring. If **nobody is hit**, it loses the rhythm and is **stunned for 5 seconds**.",
                "**Anywhere on land, in a thunderstorm.**",
                "**Heart Metronome** makes your blows 35% stronger when you hit on the beat.", "Thunderstorms");
        METRONOME = b.special("heart_metronome", "It only knows one song. It is yours.", List.of("Use: for 12 seconds you hear a beat.", "Blows on the beat do 35% more. Every 50 seconds."), 1000, HighGear::beat);
        b.weapon("thunderstick", 1.5, 1300, Rarity.RARE, BossSpec.mends("storm_hide"), "One half of a pair.", List.of("Full swings jump to two more foes", "within 5 blocks for 3 damage."), HighGear::jump);
        b.charge("bottled_thunder", "Shake well. Then run.", List.of("Use: lightning strikes where you look,", "up to 24 blocks away."), 40, HighGear::strike);
        b.material("storm_hide", Rarity.UNCOMMON, "Your hair stands up when you hold it.");
        b.material("thunder_core", Rarity.RARE, "A very small storm, in a very bad mood.");
        b.material("drum_cord", Rarity.COMMON, "Hums when it rains.");
        b.armour("Everybody hears you coming.", HighArmour.DRUM);
    }

    private static void weathercock() {
        var b = WEATHERCOCK = BossSpec.of("weathercock", "Weathercock", "He tells the wind what to do").level(28).body(Weathercock::new, 2.2f, 3.8f).color(0xffb060)
            .codex("A copper rooster who tore himself off a spire. The **arrow** is still stuck through him, and the storm goes where it points.",
                "When he **stands on one leg**, the arrow spins and stops: that whole side is **struck by lightning**. Run to **the other end of the arrow**, behind its feathers. If **everyone is safe** there, the lightning finds only him and he is **stunned for 5 seconds**. **Jump over** his crow.",
                "**On top of a ruined watchtower.** He stands there like a weathervane. Hit him, even with an arrow, and he comes down.",
                "**Wind of Change** throws every foe near you the way you look.", "Ruined watchtowers");
        CHANGE = b.special("wind_of_change", "It was blowing your way all along.", List.of("Use: throw every foe within 8 blocks", "the way you look, and run 40% faster", "for 5 seconds. Every 40 seconds."), 800, HighGear::blow);
        b.weapon("pecking_order", 1.6, 1300, Rarity.RARE, BossSpec.mends("copper_plume"), "You are about to move up in it.", List.of("Full swings do 4 more damage to a foe", "with more health than you."), HighGear::peck);
        b.charge("sunny_side_up", "Best served at high speed.", List.of("Use: throw it up to 24 blocks. It bursts", "for 7 damage and pushes foes away."), 40, HighGear::egg);
        b.material("copper_plume", Rarity.UNCOMMON, "Light as a feather. A copper one.");
        b.material("wind_rose", Rarity.RARE, "North is wherever it wants.");
        b.material("verdigris_flake", Rarity.COMMON, "Rust, but with taste.");
        b.armour("The view is worth the draught.", HighArmour.HEIGHT);
    }

    private static void curfew() {
        var b = CURFEW = BossSpec.of("curfew", "Curfew", "Lights out, everyone").level(44).body(Curfew::new, 2.4f, 4).color(0xffc85a)
            .arrives(Place.land(x -> !x.is(BiomeTags.IS_OCEAN) && !x.is(BiomeTags.IS_RIVER)).when(SUBURBS).when(Place.NIGHT), "The street lamps are going out", "**Curfew** eats the lights outside the city, to the **{way}**.")
            .codex("A giant moth who eats lamplight. She fights between **four lanterns** and puts them out one by one.",
                "**Tap a dark lantern** to light it again. If **all four are dark**, the night comes down on you: light one before it does and she is **stunned**. When she lunges, **stand behind a burning lantern** and she flies into it. When her wings open wide, **look away**.",
                "**Outside the walls of a city**, at night.",
                "**Bedtime Story** puts every foe near you to sleep.", "Near cities, at night");
        LIT = b.prop("curfew_lantern", .9f, 1.7f, 1, () -> Blocks.LANTERN, true); DARK = b.prop("curfew_lantern_dark", .9f, 1.7f, 1, () -> Blocks.LANTERN, false);
        STORY = b.special("bedtime_story", "They never hear the end of it.", List.of("Use: foes within 8 blocks fall asleep for", "4 seconds. The blow that wakes one does", "50% more. Bosses only yawn. Every 50 seconds."), 1000, HighGear::sleep);
        b.weapon("night_shift", 1.8, 1300, Rarity.RARE, BossSpec.mends("dusk_scale"), "Somebody has to.", List.of("Full swings do 4 more damage", "where it is dark."), HighGear::dark);
        b.charge("glow_syrup", "Tastes like a street at night.", List.of("Use: heal 4 hearts over 5 seconds and", "see in the dark for 3 minutes."), 60, HighGear::syrup);
        b.material("dusk_scale", Rarity.UNCOMMON, "It comes off on your fingers. So does the evening.");
        b.material("lamp_heart", Rarity.RARE, "Four lamps went into it.");
        b.material("evening_velvet", Rarity.COMMON, "Every moth's favourite dinner, for once the other way round.");
        b.armour("Please leave one light on.", HighArmour.LAMP);
    }

    private static void cumulonimbaa() {
        var b = CUMULONIMBAA = BossSpec.of("cumulonimbaa", "Cumulonimbaa", "A storm in sheep's clothing").level(40).body(Cumulonimbaa::new, 2.8f, 3.4f).color(0xbfe8ff)
            .arrives(Place.land(x -> !x.is(BiomeTags.IS_OCEAN) && !x.is(BiomeTags.IS_RIVER)).when((w, p, at) -> at.getY() >= HIGH), "One of the clouds just sneezed", "**Cumulonimbaa** grazes on the heights, to the **{way}**.")
            .codex("A ram who wears a thunderstorm. **Each of her five banks of wool** makes your blows do 8% less.",
                "The more you hurt her, the more wool **falls off and stays on the ground**. Don't smash it: when she **bleats**, the ground is charged, and only those **beside a tuft of wool** are safe. If **everyone is safe**, she shocks herself and is **stunned for 5 seconds**. If not, she **eats a tuft** and heals.",
                "**High up in the hills and mountains**, above height 110.",
                "**Cloud Nine** wraps you in a storm that soaks up blows.", "High hills and mountains");
        TUFT = b.prop("cumulonimbaa_tuft", 1.4f, 1.1f, 3, () -> Blocks.SNOW_BLOCK, true);
        NINE = b.special("cloud_nine", "The other eight were taken.", List.of("Use: a cloud soaks up 4 hearts of harm for", "10 seconds. Then it strikes every foe within", "5 blocks for 6 damage. Every 45 seconds."), 900, HighGear::cloud);
        b.weapon("battering_lamb", 1.1, 1400, Rarity.RARE, BossSpec.mends("storm_wool"), "It went to the front line like one.", List.of("Every third full swing strikes like lightning:", "4 more damage to all foes within 3 blocks."), HighGear::lamb);
        b.charge("silver_lining", "There always is one.", List.of("Use: heal a third of the health you lost,", "or two thirds of it in the rain."), 300, HighGear::lining);
        b.material("storm_wool", Rarity.UNCOMMON, "Do not rub it on a balloon.");
        b.material("static_heart", Rarity.RARE, "It skips a beat. Then it catches up.");
        b.material("sky_lanolin", Rarity.COMMON, "Very soft hands, very wild hair.");
        b.armour("Dry clean only. Really only dry.", HighArmour.CLOUD);
    }

    private static void raccoonteur() {
        var b = RACCOONTEUR = BossSpec.of("raccoonteur", "The Raccoonteur", "Keep your eye on the barrel").level(12).body(Raccoonteur::new, 1.8f, 3.4f).color(0xffb84a)
            .codex("The boss of every bandit camp, in a coat full of other people's things. He can't resist a **shell game**.",
                "He **hides in one of three barrels** and the barrels change places. **Watch his**, then **smash it** and he is **stunned for 5 seconds**. A **wrong barrel blows up**. Two wrong ones, or too slow, and he jumps out at you.",
                "**By the fire of a bandit camp.** He leaves you alone until you hit him. His friends don't.",
                "**Shell Game** swaps your place with a foe's.", "Bandit camps");
        BARREL = b.prop("raccoonteur_barrel", 1.1f, 1.3f, 1, () -> Blocks.BARREL, false);
        SHELLS = b.special("shell_game", "Now you are under this one.", List.of("Use: change places with the foe you look at,", "up to 20 blocks away. It is slowed for", "2 seconds. Every 30 seconds."), 600, HighGear::swap);
        b.weapon("five_finger_discount", 2.2, 1300, Rarity.RARE, BossSpec.mends("bandit_fur"), "Everything must go.", List.of("Full swings at a foe that isn't looking", "at you do " + (int) b.gear(5) + " more damage."), HighGear::behind);
        b.charge("getaway_bag", "Packed for exactly this.", List.of("Use: run 60% faster for 6 seconds.", "Shakes off slowness."), 100, HighGear::away);
        b.material("bandit_fur", Rarity.UNCOMMON, "Grey, black, and wanted.");
        b.material("loaded_dice", Rarity.RARE, "Six. Six. Six. What are the odds?");
        b.material("hot_goods", Rarity.COMMON, "It fell off a cart. So did the cart.");
        b.armour("Nobody was here.", HighArmour.QUIET);
    }

    private static void moomentum() {
        var b = MOOMENTUM = BossSpec.of("moomentum", "Moomentum", "The Cow Who Can't Wait").level(32).body(Moomentum::new, 2.6f, 3.4f).color(0xffa84c)
            .arrives(Place.land(x -> !x.is(BiomeTags.IS_OCEAN) && !x.is(BiomeTags.IS_RIVER)).when((w, p, at) -> twilight(w.getOverworldClockTime())), "Somebody is tapping a hoof", "**Moomentum** is running late, to the **{way}**.")
            .codex("A cow with an hourglass on her back and **no patience at all**. She wants to be home before dark, and you are in the way.",
                "When her **bell rings**, **every spot you stand on blows up 2 seconds later**. **Keep moving, and never turn back over your own path.** If **nobody is hit**, she has run herself out of breath and is **stunned for 5 seconds**.",
                "**On land, at dawn and at dusk.**",
                "**Trailblazer** makes your own steps blow up under your foes.", "Land, at dawn and dusk");
        TRAIL = b.special("trailblazer", "Do not look back.", List.of("Use: for 5 seconds your steps blow up one", "second after you, for " + (int) b.gear(4) + " damage to foes.", "You have to keep moving. Every 45 seconds."), 900, HighGear::blaze);
        b.weapon("rush_hour", 1.3, 1300, Rarity.RARE, BossSpec.mends("hurried_hide"), "No time to explain.", List.of("Full hits make you run and swing", "20% faster for 3 seconds."), HighGear::rush);
        b.charge("instant_milk", "Ready before you are.", List.of("Use: heal 2 hearts and lose every", "harmful effect at once."), 60, HighGear::milk);
        b.material("hurried_hide", Rarity.UNCOMMON, "Tanned in under a minute. It shows.");
        b.material("spare_second", Rarity.RARE, "Everybody asks for one. Here it is.");
        b.material("curdled_time", Rarity.COMMON, "Best before.");
        b.armour("You are late already.", HighArmour.DASH);
    }
    private static void knightmare() {
        var b = KNIGHTMARE = BossSpec.of("knightmare", "Knightmare", "The Last Knight on the Board").level(48).body(Knightmare::new, 2.6f, 5.4f).color(0xffa850)
            .arrives(Place.land(x -> x.is(BiomeTags.IS_MOUNTAIN) || x.is(BiomeTags.IS_HILL)).when(Place.NIGHT), "Something heavy just moved two squares along and one across", "**Knightmare** stands where a castle used to be, to the **{way}**.")
            .codex("A chess knight as tall as a house, half white and half black. He won his last game, and nobody told him it was over.",
                "When he rises into the air, **the ground becomes a chessboard**. Five times, **one colour blows up**, each time faster. **Stand on a square without a circle.** If **nobody is hit**, he falls over: **stunned for 5.5 seconds**. He **jumps like a knight**, along and then across, and the **second jump** hits harder.",
                "**On hills and mountains, at night.**",
                "**Knight's Gambit** jumps you over everything and lands on your foes.", "Hills and mountains, at night");
        GAMBIT = b.special("knights_gambit", "Two along, one across, no regrets.", List.of("Use: jump up to 10 blocks ahead, over", "everything, and land for " + (int) b.gear(6) + " damage to foes", "within 3 blocks. Every 30 seconds."), 600, HighGear::jump);
        b.weapon("pawns_revenge", 1.6, 1500, Rarity.RARE, BossSpec.mends("castle_marble"), "Small pieces finish big games.", List.of("Full swings do " + (int) b.gear(3) + " more damage while", "you are below half health."), HighGear::underdog);
        b.charge("opening_move", "White goes first. You are white.", List.of("Use: hit harder and run faster", "for 10 seconds."), 400, (p, w, s) -> { p.addEffect(new net.minecraft.world.effect.MobEffectInstance(net.minecraft.world.effect.MobEffects.STRENGTH, 200, 0)); p.addEffect(new net.minecraft.world.effect.MobEffectInstance(net.minecraft.world.effect.MobEffects.SPEED, 200, 1)); w.playSound(null, p.blockPosition(), net.minecraft.sounds.SoundEvents.NOTE_BLOCK_BELL.value(), net.minecraft.sounds.SoundSource.PLAYERS, 2, 1.2f); return true; });
        b.material("castle_marble", Rarity.UNCOMMON, "Half of it is right. So is the other half.");
        b.material("missing_king", Rarity.RARE, "They looked for him under the sofa for years.");
        b.material("captured_pawn", Rarity.COMMON, "It did its best.");
        b.armour("It looks good from both sides.", new BossArmour.Trick("Full hits do 12% more damage to foes", "who have more health than you.") {
            @Override protected float hit(net.minecraft.server.level.ServerPlayer p, net.minecraft.server.level.ServerLevel w, net.minecraft.world.entity.LivingEntity foe, float amount, boolean full) { return full && foe.getHealth() > p.getHealth() ? amount * 1.12f : amount; }
        });
    }
    private static void dingbat() {
        var b = DINGBAT = BossSpec.of("dingbat", "Ding Bat", "He heard you the first time").level(52).body(DingBat::new, 2.4f, 4.6f).color(0xffb048).dull()
            .arrives(Place.land(x -> x.is(BiomeTags.IS_FOREST)).when(Place.NIGHT), "A bell is ringing where there is no church", "**Ding Bat** hangs about in the woods, to the **{way}**.")
            .codex("A bat as big as a cart, in the bell he was born under. He is blind, and his ears are longer than your arms.",
                "**Three bells** hang round him. When he **listens**, he dives at the **loudest** of you, four times. **Only a bell is louder: ring one and get away from it.** He crashes into it and is **stunned for 5.5 seconds**. In a group, whoever **sneaks** is hardly heard. **Jump over the rings** of his own bell.",
                "**In forests, at night.**",
                "**Dinner Bell** calls monsters together, then goes off.", "Forests, at night");
        CHAPEL = b.prop("dingbat_bell", 1.2f, 2, 1, () -> Blocks.BELL, false);
        DINNER = b.special("dinner_bell", "Come and get it.", List.of("Use: a bell rings up to 12 blocks ahead.", "Monsters within 14 blocks run to it. After 4", "seconds it does " + (int) b.gear(9) + " damage within 4 blocks.", "Bosses stay, but get hurt. Every 40 seconds."), 800, HighGear::dine);
        b.weapon("bat_out_of_bell", 1.0, 1600, Rarity.RARE, BossSpec.mends("bell_bronze"), "Gone when the morning comes.", List.of("Full swings while you sneak", "do " + (int) b.gear(5) + " more damage."), HighGear::quiet);
        b.charge("hush_puppy", "Crunchy, golden, and nobody heard you eat it.", List.of("Use: unseen for 12 seconds, and", "monsters within 24 blocks forget you."), 60, HighGear::hush);
        b.material("bell_bronze", Rarity.UNCOMMON, "Tap it and the whole room listens.");
        b.material("cracked_clapper", Rarity.RARE, "The part that does the talking.");
        b.material("belfry_fluff", Rarity.COMMON, "Warm, purple and a little holy.");
        b.armour("You could hear a pin drop. Three fields away.", new BossArmour.Trick("Sneak, and foes within 20 blocks", "glow through walls.") {
            @Override protected void worn(net.minecraft.server.level.ServerPlayer p, net.minecraft.server.level.ServerLevel w) { if (p.isShiftKeyDown()) for (var e : HighGear.foes(p, p.position(), 20)) e.addEffect(new net.minecraft.world.effect.MobEffectInstance(net.minecraft.world.effect.MobEffects.GLOWING, 25, 0, false, false)); }
        });
    }
    private static void gustav() {
        var b = GUSTAV = BossSpec.of("gustav", "Gustav", "A whirlwind of good family").level(56).body(Gustav::new, 2.8f, 5.2f).color(0xa8f0ff)
            .arrives(Place.land(x -> x.is(Tags.Biomes.IS_PLAINS) || x.is(Tags.Biomes.IS_SAVANNA) || x.is(Tags.Biomes.IS_DESERT) || x.is(Tags.Biomes.IS_BADLANDS)).when(Place.RAIN), "A hat just flew past, and it was looking for somebody", "**Gustav** is taking the air, and most of the furniture, to the **{way}**.")
            .codex("A tornado with a bowler hat, a monocle and a hen. He is very polite about your house.",
                "When he **takes a deep breath**, run **into his eye**, the shining ring at his feet. Then the storm breaks out everywhere else, and the **eye wanders**: **walk along inside it** for 5 seconds. If **nobody is hit**, he gets dizzy: **stunned for 5.5 seconds**. His **furniture** lands where you stood, so keep moving.",
                "**In plains, savannas, deserts and badlands, while it rains.**",
                "**Eye of the Storm** makes you the calm one.", "Open country, in the rain");
        STORM = b.special("eye_of_the_storm", "It is quite nice in here, actually.", List.of("Use: a storm turns round you for 6 seconds.", "Every second it does " + (int) b.gear(2) + " damage to foes", "within 7 blocks and drags them round.", "Every 45 seconds."), 900, HighGear::gale);
        b.weapon("the_chairman", 1.0, 1700, Rarity.RARE, BossSpec.mends("bottled_gust"), "Please, have a seat.", List.of("Full swings throw foes into the air. Foes", "who are in the air take " + (int) b.gear(5) + " more damage."), HighGear::seat);
        b.charge("second_wind", "The first one was only a warm-up.", List.of("Use: half of your Stamina is back,", "and you run faster for 8 seconds."), 400, HighGear::wind);
        b.material("bottled_gust", Rarity.UNCOMMON, "Do not shake. It shakes you.");
        b.material("second_best_hat", Rarity.RARE, "He wore the best one. It got away.");
        b.material("wind_ribbon", Rarity.COMMON, "It waves even when there is no wind.");
        b.armour("One does not chase after things. Things come.", new BossArmour.Trick("Items and experience within", "12 blocks fly to you.") {
            @Override protected void worn(net.minecraft.server.level.ServerPlayer p, net.minecraft.server.level.ServerLevel w) { HighGear.gather(p, w); }
        });
    }
    private static void wrapstar() {
        var b = WRAPSTAR = BossSpec.of("wrapstar", "Wrap Star", "Number one for three thousand years").level(60).body(WrapStar::new, 2.1f, 4.9f).color(0xffcf50)
            .arrives(Place.land(x -> x.is(Tags.Biomes.IS_DESERT)).when(Place.NIGHT), "You have front row tickets", "**Wrap Star** is back on tour, in the sand to the **{way}**.")
            .codex("A pharaoh who sang. He has been dead for three thousand years and has not cancelled one show.",
                "In his **encore** he ties you to himself with his own bandages. **Run once all the way round him** and he is wrapped up: **stunned for 5.5 seconds**. Too slow, and he **pulls you in**. His **mic drop** sends a ring over the ground: **jump**. Step out of the three rows of **beetles**.",
                "**In deserts, at night.**",
                "**One More Song** ties up everybody near you.", "Deserts, at night");
        SONG = b.special("one_more_song", "They never ask twice.", List.of("Use: bandages hold up to 5 foes within", "10 blocks for 4 seconds, then they do " + (int) b.gear(7), "damage. Bosses only get the damage.", "Every 40 seconds."), 800, HighGear::song);
        b.weapon("mic_drop", 1.0, 1800, Rarity.RARE, BossSpec.mends("royal_linen"), "Nothing left to say.", List.of("Every third full swing drops the mic:", (int) b.gear(4) + " damage to foes within 4 blocks."), HighGear::drop);
        b.charge("gift_wrap", "It is you. You are the gift.", List.of("Use: wraps you up. Heals 6 hearts", "over 6 seconds."), 300, (p, w, s) -> { p.addEffect(new net.minecraft.world.effect.MobEffectInstance(net.minecraft.world.effect.MobEffects.REGENERATION, 145, 2)); w.playSound(null, p.blockPosition(), net.minecraft.sounds.SoundEvents.WOOL_PLACE, net.minecraft.sounds.SoundSource.PLAYERS, 1, .8f); return true; });
        b.material("royal_linen", Rarity.UNCOMMON, "Three thousand years old. Hand wash only.");
        b.material("golden_record", Rarity.RARE, "It only has one song, and it is about him.");
        b.material("tour_dust", Rarity.COMMON, "From every stage he ever stood on.");
        b.armour("Some things only hurt afterwards.", HighArmour.LATER);
    }
    private static void vangecko() {
        var b = VANGECKO = BossSpec.of("vangecko", "Vincent van Gecko", "He has not sold one yet").level(64).body(VanGecko::new, 2.3f, 4.2f).color(0x6cc8ff)
            .arrives(Place.land(x -> !x.is(BiomeTags.IS_OCEAN) && !x.is(BiomeTags.IS_RIVER)).when(SUBURBS).when(Place.DAY), "Somebody wants to paint you. All over.", "**Vincent van Gecko** has set up his easel outside the city, to the **{way}**.")
            .codex("A gecko in a straw hat who paints outside the walls, because the city asked him to stop painting the walls.",
                "He is always **one colour**: look at his **crest and brush**, or at the bar. **Step into the paint of that colour**, and your blows count in full. In any other they do **65% less**. **Six good blows** in his colour **stun him for 5 seconds**. Then he **changes colour**, and so must you. His **tongue** pulls you in: step aside.",
                "**Outside the walls of a city**, by day.",
                "**Masterstroke** paints a stripe of fire, frost or light.", "Near cities, by day");
        POTS = new BossSpec.PropType[]{b.prop("vangecko_red", 1.1f, .9f, 1, () -> Blocks.SLIME_BLOCK, true), b.prop("vangecko_blue", 1.1f, .9f, 1, () -> Blocks.SLIME_BLOCK, true), b.prop("vangecko_yellow", 1.1f, .9f, 1, () -> Blocks.SLIME_BLOCK, true)};
        MASTERSTROKE = b.special("masterstroke", "Worth a fortune, once you are dead.", List.of("Use: paints a stripe 12 blocks ahead that", "does " + (int) b.gear(6) + " damage. Red burns, blue slows,", "yellow shows foes and weakens them.", "In turns, every 20 seconds."), 400, HighGear::paint);
        b.weapon("brush_with_death", 1.6, 1800, Rarity.RARE, BossSpec.mends("gecko_skin"), "It was nearly a still life.", List.of("Each full swing paints a foe. The third coat", "bursts for " + (int) b.gear(6) + " more damage."), HighGear::coat);
        b.charge("paint_thinner", "Do not drink. Well, just this once.", List.of("Use: takes every bad effect off you,", "and you run faster for 8 seconds."), 300, HighGear::thinner);
        b.material("gecko_skin", Rarity.UNCOMMON, "It still can't decide on a colour.");
        b.material("unsold_painting", Rarity.RARE, "Sunflowers. Nobody wanted sunflowers.");
        b.material("wet_paint", Rarity.COMMON, "You touched it. Everybody does.");
        b.armour("It grows back.", HighArmour.TAIL);
    }
    private static void ursa() {
        var b = URSA = BossSpec.of("ursa", "Ursa Minor Inconvenience", "She was asleep for a million years").level(68).body(Ursa::new, 3, 4.4f).color(0x9a8cff)
            .arrives(Place.land(x -> !x.is(BiomeTags.IS_OCEAN) && !x.is(BiomeTags.IS_RIVER) && !x.is(BiomeTags.IS_FOREST) && !x.is(BiomeTags.IS_JUNGLE)).when(Place.NIGHT).when((w, p, at) -> !w.isRaining()), "Seven stars are missing from the sky", "**Ursa** climbed down to see who is making that noise, to the **{way}**.")
            .codex("A bear made of night sky, in a nightcap. Somebody woke her up, and she thinks it was you.",
                "When she **stands up**, five stars fall, one after another. This time the **gold circle is where you want to be**: **stand in it when the star lands**. Each star you catch **heals you**, each one you miss **bursts**. **Catch four of five** and she is **stunned for 5.5 seconds**. Keep away from her **yawn**: it makes you slow.",
                "**In open country, on clear nights.**",
                "**When You Wish** lets stars fall on your foes.", "Open country, on clear nights");
        WISH = b.special("when_you_wish", "Makes no difference who you are.", List.of("Use: seven stars fall on foes within 14", "blocks of where you look. Each does " + (int) b.gear(4), "damage. Every 40 seconds."), 800, HighGear::wish);
        b.weapon("bear_necessities", 1.8, 1900, Rarity.RARE, BossSpec.mends("night_pelt"), "The simple ones.", List.of("Full swings also take 4% of the health", "your foe has left, " + (int) b.gear(8) + " at most."), HighGear::maul);
        b.charge("star_cookie", "Left out for somebody else. Oh well.", List.of("Use: blows do 20% less to you", "for 20 seconds, and you see in the dark."), 600, (p, w, s) -> { p.addEffect(new net.minecraft.world.effect.MobEffectInstance(net.minecraft.world.effect.MobEffects.RESISTANCE, 400, 0)); p.addEffect(new net.minecraft.world.effect.MobEffectInstance(net.minecraft.world.effect.MobEffects.NIGHT_VISION, 2400, 0, false, false)); w.playSound(null, p.blockPosition(), net.minecraft.sounds.SoundEvents.GENERIC_EAT.value(), net.minecraft.sounds.SoundSource.PLAYERS, 1, 1.3f); return true; });
        b.material("night_pelt", Rarity.UNCOMMON, "Look long enough and something looks back.");
        b.material("lost_nightcap", Rarity.RARE, "Please give it back. Please.");
        b.material("sprinkled_stars", Rarity.COMMON, "They get everywhere.");
        b.armour("Somebody up there likes you.", HighArmour.STARS);
    }
    private static void paige() {
        var b = PAIGE = BossSpec.of("paige", "Paige Turner", "You won't be able to put her down").level(72).body(PaigeTurner::new, 2.8f, 4.6f).color(0xffc46a)
            .arrives(Place.land(x -> !x.is(BiomeTags.IS_OCEAN) && !x.is(BiomeTags.IS_RIVER)).when(RUINS), "Somebody has returned a book after nine hundred years", "**Paige Turner** is reading among the ruins, to the **{way}**.")
            .codex("A dragon bound in red leather. She has read every book in every ruin, and you are interrupting the good part.",
                "When she **reads aloud**, pages as high as a house **sweep over the whole field**, each from another side. **Every page has a torn hole: run into the gold lane** before it comes. Three pages, four from half health. If **nobody is hit**, she loses her place: **stunned for 5.5 seconds**. Stand **between** her paper planes, then take **one step**.",
                "**Near ruins and dungeons.**",
                "**Plot Twist** makes monsters turn on each other.", "Near ruins and dungeons");
        PAGE = b.prop("paige_page", .6f, 4.6f, 1, () -> Blocks.BOOKSHELF, false);
        TWIST = b.special("plot_twist", "Nobody saw that coming. Nobody.", List.of("Use: " + (int) b.gear(6) + " damage to foes within 12 blocks.", "Monsters turn on each other for", "8 seconds. Every 40 seconds."), 800, HighGear::twist);
        b.weapon("paper_cut", 1.7, 2000, Rarity.RARE, BossSpec.mends("wyrm_binding"), "It hurts far more than it should.", List.of("Full swings leave a cut that does", (int) b.gear(6) + " more damage over 3 seconds."), HighGear::paper);
        b.charge("spoiler_alert", "The dragon did it.", List.of("Use: foes within 32 blocks glow through", "walls for 20 seconds and are weaker", "for 10."), 300, HighGear::spoil);
        b.material("wyrm_binding", Rarity.UNCOMMON, "Genuine dragon leather. Ask the dragon.");
        b.material("cliffhanger", Rarity.RARE, "And then, all of a sudden,");
        b.material("dog_ear", Rarity.COMMON, "Somebody did this on purpose.");
        b.armour("You always know where you were.", HighArmour.BOOKMARK);
    }
    private static void mary() {
        var b = MARY = BossSpec.of("mary", "Mary O'Nette", "Mind your manners").level(76).body(MaryONette::new, 2.2f, 5.2f).color(0xff8fb4)
            .arrives(Place.land(x -> !x.is(BiomeTags.IS_OCEAN) && !x.is(BiomeTags.IS_RIVER)).when(SUBURBS), "Sit up straight. She is coming", "**Mary O'Nette** is looking for pupils outside the city, to the **{way}**.")
            .codex("A governess on strings. Nobody has ever seen who holds them, and it is rude to ask.",
                "In her **lesson** she shows a dance: **jump, sneak, stand still, look up**, four steps in some order, five from half health. **Remember it and dance it back**, one step at each drum. A wrong step **yanks you into the air**. With **one mistake at most** her strings tangle: **stunned for 5.5 seconds**. Her **waltz** comes twice, so step aside twice.",
                "**Outside the walls of a city.**",
                "**The Magic Word** makes every foe jump.", "Near cities");
        MAGIC = b.special("the_magic_word", "You know which one.", List.of("Use: foes within 10 blocks jump. They", "land hard: " + (int) b.gear(8) + " damage. Bosses stay", "down, but get hurt. Every 35 seconds."), 700, HighGear::magic);
        b.weapon("string_theory", 1.5, 2100, Rarity.RARE, BossSpec.mends("polished_limb"), "Everything is tied together.", List.of("Full swings also pull in the nearest other", "foe within 7 blocks: " + (int) b.gear(7) + " damage to it."), HighGear::tie);
        b.charge("pulling_strings", "It is all about who you know.", List.of("Use: for 20 seconds you jump three", "blocks high and fall slowly."), 300, HighGear::strings);
        b.material("polished_limb", Rarity.UNCOMMON, "An arm, or possibly a leg.");
        b.material("painted_smile", Rarity.RARE, "It does not come off. She tried.");
        b.material("loose_thread", Rarity.COMMON, "Do not pull it.");
        b.armour("Somebody is looking after you. From above.", HighArmour.YANK);
    }
    private static void hare() {
        var b = HARE = BossSpec.of("hare", "Hare Apparent", "Next in line for the moon").level(80).body(HareApparent::new, 2.3f, 4.8f).color(0xbcd4ff)
            .arrives(Place.land(x -> !x.is(BiomeTags.IS_OCEAN)).when(Place.NIGHT).when((w, p, at) -> at.getY() >= 90 && !w.isRaining()), "The moon looks nearer than it did a minute ago", "**Hare Apparent** has come down from the moon, to the **{way}**.")
            .codex("The prince of the moon, who pounds rice cakes up there all night. He will be king one day, and he is tired of waiting.",
                "He makes you **as light as on the moon** and **hangs it over the field**. **Jump under it and hit it three times**, or shoot it: it **falls on him**, **stunned for 6 seconds**. Too slow, and it **falls on you**. He keeps pounding the ground: **be in the air when the ring comes**. His **rice cakes** stick to your feet.",
                "**Above height 90, on clear nights.**",
                "**Over the Moon** makes every landing a blow.", "High country, on clear nights");
        MOON = b.prop("hare_moon", 2.6f, 2.6f, 3, () -> Blocks.CALCITE, true);
        BOUNCE = b.special("over_the_moon", "It is a small step, actually.", List.of("Use: for 12 seconds you jump as if on the", "moon. Each landing does " + (int) b.gear(8) + " damage", "within 4 blocks. Every 45 seconds."), 900, HighGear::bounce);
        b.weapon("mochi_masher", 1.0, 2200, Rarity.RARE, BossSpec.mends("moon_fur"), "Breakfast and weapon in one.", List.of("Full swings stick foes for 2 seconds. Foes", "who can hardly walk take " + (int) b.gear(7) + " more damage."), HighGear::mash);
        b.charge("moon_cake", "Made on the moon, by paw.", List.of("Use: heals 6 hearts at once."), 400, (p, w, s) -> { if (p.getHealth() >= p.getMaxHealth()) return false; p.heal(12); w.playSound(null, p.blockPosition(), net.minecraft.sounds.SoundEvents.GENERIC_EAT.value(), net.minecraft.sounds.SoundSource.PLAYERS, 1, 1.1f); return true; });
        b.material("moon_fur", Rarity.UNCOMMON, "Hare today, gone tomorrow.");
        b.material("paper_crown", Rarity.RARE, "The real one is still taken.");
        b.material("moon_rice", Rarity.COMMON, "Sticky, sweet and slightly lighter than it should be.");
        b.armour("Four lucky feet, and two of them are yours.", HighArmour.LUCKY);
    }
    private static void waxy() {
        var b = WAXY = BossSpec.of("wax", "Wax Lyrical", "The last light in the crypt").level(84).body(WaxLyrical::new, 2.6f, 5.3f).color(0xffb84a)
            .arrives(Place.land(x -> !x.is(BiomeTags.IS_OCEAN) && !x.is(BiomeTags.IS_RIVER)).when(RUINS).when(Place.NIGHT), "Every candle in the ruins has just gone out", "**Wax Lyrical** is holding a vigil by the ruins, to the **{way}**.")
            .codex("The great candle of some forgotten crypt. He has been burning at both ends, and he would like some quiet.",
                "At his **vigil** four candles rise round him. **Hit a candle to light it. Light all four at once**, and he melts: **stunned for 6 seconds**. Every few breaths he **blows one out** along a bright line. **Stand in that line** and you take the breath instead: it hurts, but **the candle stays lit**. Too slow, and the dark **bursts 9 blocks wide**.",
                "**Near ruins and dungeons, at night.**",
                "**Enlightenment** sends eight flames after your foes.", "Near ruins and dungeons, at night");
        WAX = b.prop("wax_candle", 1.1f, 2.4f, 1, () -> Blocks.HONEYCOMB_BLOCK, false); FLAME = b.prop("wax_candle_lit", 1.1f, 2.4f, 1, () -> Blocks.HONEYCOMB_BLOCK, true);
        DAWN = b.special("enlightenment", "It finally dawned on them.", List.of("Use: eight flames fly at the nearest foes", "within 14 blocks, " + (int) b.gear(4) + " damage each, and", "set them on fire. Every 35 seconds."), 700, HighGear::light);
        b.weapon("snuff_said", 1.1, 2300, Rarity.RARE, BossSpec.mends("crypt_tallow"), "The last word, on a stick.", List.of("Full swings set foes on fire. A foe who already", "burns is put out: " + (int) b.gear(8) + " more damage."), HighGear::snuff);
        b.charge("bright_idea", "It comes to you suddenly.", List.of("Use: Fire Resistance, Night Vision and", "Strength II for 45 seconds."), 400, HighGear::idea);
        b.material("crypt_tallow", Rarity.UNCOMMON, "Better not to ask what it is made of.");
        b.material("eternal_flame", Rarity.RARE, "Guaranteed for a hundred years.");
        b.material("spent_match", Rarity.COMMON, "It gave everything it had.");
        b.armour("You have never been so well lit.", HighArmour.MELT);
    }
    private static void statue() {
        var b = STATUE = BossSpec.of("statue", "Statue of Limitations", "Your time is almost up").level(88).body(StatueOfLimitations::new, 2.4f, 4.9f).color(0xffd76a)
            .arrives(Place.land(x -> !x.is(BiomeTags.IS_OCEAN) && !x.is(BiomeTags.IS_RIVER)).when(SUBURBS).when(Place.DAY), "There is an empty plinth in the city square", "The **Statue of Limitations** is hearing cases outside the city, to the **{way}**.")
            .codex("Justice, in marble. He got off his plinth to look for someone in particular, and you will do.",
                "At his **trial** he takes your blows down in a **file**: only a quarter of each lands. **Hit him five times or more, then run to the golden seal and hit it** before time is up. Then the **whole file lands at once, and half as much again**, and he is **stunned for 5 seconds**. Too slow, and the **case is dismissed**: a blast 8 blocks wide, and he heals. The more you hit, the more it pays, and the less time is left.",
                "**Outside the walls of a city, by day.**",
                "**Court Adjourned** holds every foe where it stands.", "Near cities, by day");
        SEAL = b.prop("statue_seal", 1.4f, 1.3f, 1, () -> Blocks.GOLD_BLOCK, false);
        ADJOURN = b.special("court_adjourned", "All rise. Not you.", List.of("Use: foes within 10 blocks take " + (int) b.gear(8) + " damage and", "can't move for 4 seconds. Players for 1.5,", "bosses not at all. Every 40 seconds."), 800, HighGear::adjourn);
        b.weapon("case_closed", 1.0, 2400, Rarity.RARE, BossSpec.mends("verdict_marble"), "Bang, and that is the law.", List.of("Every fourth full swing is the verdict:", (int) b.gear(13) + " more damage."), HighGear::verdict);
        b.charge("bail_money", "Non-refundable.", List.of("Use: ends every harmful effect on you", "and heals 4 hearts."), 400, HighGear::bail);
        b.material("verdict_marble", Rarity.UNCOMMON, "Cold, hard, and final.");
        b.material("golden_gavel", Rarity.RARE, "A small one, for small crimes.");
        b.material("fine_print", Rarity.COMMON, "You agreed to this.");
        b.armour("You have the right to remain standing.", HighArmour.DISMISS);
    }
    private static void buffoon() {
        var b = BUFFOON = BossSpec.of("buffoon", "Hot Air Buffoon", "He rises above it all").level(92).body(HotAirBuffoon::new, 3, 5.8f).color(0xff8a3c)
            .arrives(Place.land(x -> !x.is(BiomeTags.IS_OCEAN) && !x.is(BiomeTags.IS_RIVER) && !x.is(BiomeTags.IS_FOREST) && !x.is(BiomeTags.IS_JUNGLE)).when(Place.DAY).when((w, p, at) -> !w.isRaining()), "Somebody is laughing, a long way up", "The **Hot Air Buffoon** has landed in open country, to the **{way}**.")
            .codex("A balloon that ran away from the fair and took the jester with it. By now nobody can tell them apart.",
                "He **floats up where nobody can reach him** and drops sandbags. His **anchor drags round the field** on its rope. **Hit the anchor five times** to nail it down: each blow slows it, and the fifth **pulls him out of the sky, stunned for 6 seconds**. Don't stand in front of it. Too slow, and **burning ballast falls on everybody**: run out of the big circle. On the ground his **burner sweeps from one side to the other**.",
                "**Open country, on clear days.**",
                "**Full of Hot Air** takes you straight up.", "Open country, on clear days");
        ANCHOR = b.prop("buffoon_anchor", 1.3f, 1.8f, 5, () -> Blocks.IRON_BLOCK, false);
        RISE = b.special("full_of_hot_air", "You have always been told so.", List.of("Use: shoots you 15 blocks up. You fall slowly", "for 12 seconds, and foes within 5 blocks", "burn for " + (int) b.gear(7) + " damage. Every 20 seconds."), 400, HighGear::rise);
        b.weapon("anchors_away", .9, 2500, Rarity.RARE, BossSpec.mends("motley_silk"), "Found it. In somebody.", List.of("Full swings nail foes down for 1.5 seconds", "and do " + (int) b.gear(6) + " more damage. Every 4 seconds."), HighGear::nail);
        b.charge("party_balloon", "Hold on tight. Or don't.", List.of("Use: foes within 7 blocks float up for", "3 seconds. Bosses are too heavy."), 300, HighGear::party);
        b.material("motley_silk", Rarity.UNCOMMON, "Loud enough to hear.");
        b.material("jesters_bell", Rarity.RARE, "It laughs when nobody is near.");
        b.material("loose_ballast", Rarity.COMMON, "Sand. Very sarcastic sand.");
        b.armour("Nothing can bring you down.", HighArmour.FLOAT);
    }
    private static void schemer() {
        var b = SCHEMER = BossSpec.of("schemer", "Pyramid Schemer", "Be your own boss").level(96).body(PyramidSchemer::new, 2.7f, 4.6f).color(0xffcc40)
            .arrives(Place.land(x -> !x.is(BiomeTags.IS_OCEAN) && !x.is(BiomeTags.IS_RIVER)).when(RUINS).when(Place.DAY), "Have you got a minute to talk about your future?", "The **Pyramid Schemer** is holding a seminar by the ruins, to the **{way}**.")
            .codex("The smallest pyramid of the old kingdom. He never forgave the others, bought a suit, and now everybody works for him.",
                "In his **pitch** he takes on **five recruits**. They **grow step by step**, and one with **four steps** soon pays him: it blows up and heals him. **Hit them, biggest first.** If **one pays at most**, his whole scheme falls in: **stunned for 6.4 seconds**. If more do, he **cashes in**, 8 blocks wide. He **rushes twice** while he spins, and after his stomp comes a **ring to jump**.",
                "**Near ruins and dungeons, by day.**",
                "**Passive Income** makes every foe near you pay, in hearts.", "Near ruins and dungeons, by day");
        RECRUITS = new BossSpec.PropType[4]; for (int i = 0; i < 4; i++) RECRUITS[i] = b.prop("schemer_recruit_" + (i + 1), 1 + .28f * i, .9f + .4f * i, 1, () -> Blocks.SANDSTONE, false);
        INCOME = b.special("passive_income", "It works while you sleep.", List.of("Use: for 10 seconds, foes within 8 blocks", "pay every second: " + (int) b.gear(2) + " damage each, and half", "a heart for you. Every 45 seconds."), 900, HighGear::income);
        b.weapon("hostile_takeover", 1.2, 2600, Rarity.RARE, BossSpec.mends("load_bearing_lie"), "It was never personal.", List.of("Full swings take a share of the foe's strength:", "for 5 seconds it hits weaker and you harder."), HighGear::takeover);
        b.charge("golden_handshake", "Firm, and very final.", List.of("Use: the foe you look at, up to 5 blocks", "away, takes " + (int) b.gear(12) + " damage and flies off."), 100, HighGear::handshake);
        b.material("load_bearing_lie", Rarity.UNCOMMON, "Take it away and everything falls down.");
        b.material("golden_capstone", Rarity.RARE, "There is always room at the top. For one.");
        b.material("glossy_brochure", Rarity.COMMON, "You will be rich by Thursday.");
        b.armour("Ask me how.", HighArmour.FOUNDER);
    }
    private static void supreme() {
        var b = SUPREME = BossSpec.of("supreme", "Rain Supreme", "Long may he rain").level(100).body(RainSupreme::new, 2.9f, 6.3f).color(0x9fe8ff)
            .arrives(Place.land(x -> !x.is(BiomeTags.IS_OCEAN) && !x.is(BiomeTags.IS_RIVER)).when(Place.STORM), "The thunder has stopped to let somebody speak", "**Rain Supreme**, king of every storm, holds court to the **{way}**. **Nobody in this world is stronger.**")
            .codex("The king of every storm there ever was. All the others, the drum, the rooster and the sheep, only work for him. **He is the last name on the ladder.**",
                "When he **reigns**, a **thundercloud of your own follows you**, and **copper rods** rise round him: three, and four from half health. The cloud stops, a circle appears, and lightning falls there. **Wait beside a rod until the cloud stops over it, then run.** With **every rod lit**, they all fire at him: **stunned for 6.8 seconds**. Too slow, and the sky falls 10 blocks wide. His **cross of lightning** comes twice, the second between the arms of the first, and three times once he is angry.",
                "**Anywhere on land, in a thunderstorm.**",
                "**Reign Check** brings lightning down on your foes, one a second.", "On land, in a thunderstorm");
        ROD = b.prop("supreme_rod", 1, 3.2f, 1, () -> Blocks.RAW_COPPER_BLOCK, false); ROD_LIT = b.prop("supreme_rod_lit", 1, 3.2f, 1, () -> Blocks.RAW_COPPER_BLOCK, true);
        REIGN = b.special("reign_check", "Valid in any weather.", List.of("Use: for 8 seconds, lightning strikes the", "nearest foe within 16 blocks every second:", (int) b.gear(6) + " damage. Every 50 seconds."), 1000, HighGear::reign);
        b.weapon("bolt_from_the_blue", 1.4, 3000, Rarity.RARE, BossSpec.mends("storm_ermine"), "Nobody ever sees it coming.", List.of("Full swings call down a bolt: " + (int) b.gear(9) + " more", "damage. Every 3 seconds, and with", "every full swing while it rains on you."), HighGear::bolt);
        b.charge("royal_flush", "The best hand in the sky.", List.of("Use: a wave throws foes within 8 blocks back,", "for " + (int) b.gear(6) + " damage, and puts out your fire."), 200, HighGear::flush);
        b.material("storm_ermine", Rarity.UNCOMMON, "Only kings may wear it. It rains on everybody else.");
        b.material("crown_of_thunder", Rarity.RARE, "Heavy is the head. And loud.");
        b.material("royal_raindrop", Rarity.COMMON, "Blue blood, strictly speaking.");
        b.armour("Nobody stands above you.", HighArmour.CROWNED);
    }
    /** The hour around sunrise and sunset. */
    static boolean twilight(long clock) { long t = Math.floorMod(clock, 24000L); return t > 11500 && t < 13800 || t > 22300 || t < 700; }

    private static void bill() {
        var b = BILL = BossSpec.of("bill", "Bill", "He is overdue").level(4).body(PostBill::new, 2.1f, 4).color(0xff8a4a)
            .arrives(Place.land(x -> !x.is(BiomeTags.IS_OCEAN) && !x.is(BiomeTags.IS_RIVER)).when(SUBURBS).when(Place.RAIN), "You have mail", "**Bill** delivers outside the city, to the **{way}**. **He won't take no for an answer.**")
            .codex("A pelican in a postman's cap. Neither rain nor storm stops him, and everything he brings **explodes**.",
                "He spits **three parcels** and each one follows you. **Hit a parcel** and it goes **back to him**. Send **all three back** and he is **stunned for 5 seconds**. His **scoop** throws you far, so step to his side.",
                "**Outside the walls of a city**, in the rain.",
                "**Return to Sender** turns arrows round in the air.", "Near cities, in the rain");
        PARCEL = b.prop("bill_parcel", 1.1f, 1.1f, 1, () -> Blocks.BARREL, true);
        SENDER = b.special("return_to_sender", "Not at this address.", List.of("Use: for 5 seconds, arrows and other shots", "fly back to whoever sent them. Every 40 seconds."), 800, HighGear::refuse);
        b.weapon("letter_opener", 2, 1300, Rarity.RARE, BossSpec.mends("postage_feather"), "Bills, mostly.", List.of("Each full swing in a row at the same foe", "does 1 more damage than the last, up to 4."), HighGear::open);
        b.charge("final_notice", "There will not be another.", List.of("Use: serve it to the foe you look at, up to", "24 blocks away. 2 seconds later it blows up", "for " + (int) b.gear(9) + " damage."), 60, HighGear::notice);
        b.material("postage_feather", Rarity.UNCOMMON, "Weatherproof. He had to be.");
        b.material("golden_stamp", Rarity.RARE, "Worth a fortune. Do not lick it.");
        b.material("red_tape", Rarity.COMMON, "Holds everything together, and everyone up.");
        b.armour("Neither rain nor venom.", HighArmour.POST);
    }
}
