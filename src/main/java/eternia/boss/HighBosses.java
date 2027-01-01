package eternia.boss;

import eternia.city.Capital;
import java.util.List;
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
    private static final Place.Test SUBURBS = (w, p, at) -> Capital.intersects(w, at, SUBURB) && !Capital.intersects(w, at, 8);

    public static BossSpec PALLBEARER, COPYCAT, DEADBOLT, COO, KETTLEDRUM;
    static BossSpec.PropType GRAVE;
    static DeferredItem<BossItem> GRAVE_CONCERN, MIRROR, LOCKDOWN, COURT, METRONOME;

    /** Called before the registries close. */
    static void all() {
        HighGear.listen();
        pallbearer(); copycat(); deadbolt(); coo(); kettledrum();
    }

    /** Puts a boss in the room of a site that is being built: it waits there for good, facing {@code yaw}, and lets go of whoever is further than {@code leash} from its spot. */
    public static void keep(ServerLevelAccessor l, BossSpec b, Vec3 at, float yaw, double leash) {
        Boss it = b.type.get().create(l.getLevel(), EntitySpawnReason.STRUCTURE); if (it == null) return;
        it.snapTo(at.x, at.y, at.z, yaw, 0); it.setYBodyRot(yaw); it.setYHeadRot(yaw); it.hold(at, leash); l.addFreshEntityWithPassengers(it);
    }

    private static void pallbearer() {
        var b = PALLBEARER = BossSpec.of("pallbearer", "The Pallbearer", "It buries its own wounds").body(Pallbearer::new, 2.8f, 4.2f).color(0xff9a3d)
            .codex("A beetle in a top hat who carries coffins for a living. It **buries the health you take from it** and digs it up again later.",
                "Every time it loses an eighth of its health, a **grave** appears. **Smash the grave** (3 hits) within 12 seconds, or it gets the health back. Smash the one it is **digging up** and it is **stunned**.",
                "The **last room of a crypt**. It waits there and never leaves.",
                "**Grave Concern** gives back half the health you lost in the last 5 seconds.", "Crypts");
        GRAVE = b.prop("pallbearer_grave", 1.3f, 1.5f, 3, () -> Blocks.ROOTED_DIRT, true);
        GRAVE_CONCERN = b.special("grave_concern", "Rest in pieces. Your pieces, please.", List.of("Use: dig up half the health you lost", "in the last 5 seconds, and at least a heart.", "Every 60 seconds."), 1200, HighGear::dig);
        b.weapon("undertakers_spade", 9, 1.3, 1300, Rarity.RARE, BossSpec.mends("grave_chitin"), "Business is always good.", List.of("Every kill with it heals 10% of your health."), HighGear::bury);
        b.charge("wake_candle", "It is called a wake for a reason.", List.of("Use: every monster within 24 blocks glows", "through walls for 15 seconds."), 100, HighGear::wake);
        b.material("grave_chitin", Rarity.UNCOMMON, "Black, orange, and very formal.");
        b.material("soul_wick", Rarity.RARE, "Still burning. Nobody lit it.");
        b.material("coffin_nail", Rarity.COMMON, "One more of these and that is it.");
    }

    private static void copycat() {
        var b = COPYCAT = BossSpec.of("copycat", "Copycat", "It fights with your own moves").body(Copycat::new, 2.4f, 3.4f).color(0xffd25a)
            .codex("A stone cat that **learns from you**. The three stones over its head show the **last three moves** it saw. Then it plays them back.",
                "**Mix your moves.** Three **different** ones make it **trip and fall**. Three of the **same** make its copies hit **50% harder**. When it holds up its **mirror**, use a **heavy strike**. When it winds up, a **quick hit** stops it.",
                "The **heart of a labyrinth**. It looks like a statue until you hit it.",
                "**Hindsight** sends half of every blow back for 5 seconds.", "Labyrinths");
        MIRROR = b.special("hindsight", "Everything is clearer in it.", List.of("Use: for 5 seconds, half of every blow", "goes back to whoever struck it. Every 45 seconds."), 900, HighGear::mirror);
        b.weapon("double_entendre", 8, 1.7, 1300, Rarity.RARE, BossSpec.mends("riddle_stone"), "It means it both ways.", List.of("Every third full swing lands twice:", "3 more damage."), HighGear::twice);
        b.charge("smoke_and_mirrors", "Now you see you.", List.of("Use: turn invisible for 5 seconds.", "Monsters within 16 blocks forget you."), 200, HighGear::vanish);
        b.material("riddle_stone", Rarity.UNCOMMON, "What has four legs and your sword arm?");
        b.material("mirror_shard", Rarity.RARE, "Your reflection is a moment late.");
        b.material("stone_whisker", Rarity.COMMON, "It twitches when you lie.");
    }

    private static void deadbolt() {
        var b = DEADBOLT = BossSpec.of("deadbolt", "Deadbolt", "It can only be opened").body(Deadbolt::new, 2.8f, 2.8f).color(0xffc23d)
            .codex("A pangolin that swallowed a bank vault, or the other way round. While its **locks** hold, blows do **80% less**.",
                "**Hold attack for a heavy strike**, or **plunge** from above: each one **opens a lock**. Other blows only wear a lock down. With all four open it lies **wide open for 8 seconds**. When it throws its **ring of chains**, you can't leave it for a while, so watch its tail.",
                "**Asleep in the treasury of a sealed vault.** It wakes when you hit it.",
                "**Lockdown** chains up every foe within 5 blocks.", "Sealed vaults");
        LOCKDOWN = b.special("lockdown", "For your own safety.", List.of("Use: chain up every foe within 5 blocks.", "Every 40 seconds."), 800, HighGear::chain);
        b.weapon("bolt_cutter", 10, 1.1, 1500, Rarity.RARE, BossSpec.mends("vault_plate"), "Opens anything once.", List.of("Full swings do 4 more damage", "to foes in armour."), HighGear::cut);
        b.charge("pocket_spring", "Do not sit on it.", List.of("Use: jump about 8 blocks up", "and float down."), 60, HighGear::spring);
        b.material("vault_plate", Rarity.UNCOMMON, "Insured for more than you are.");
        b.material("brass_tumbler", Rarity.RARE, "Click. Click. Click. Open.");
        b.material("vault_spring", Rarity.COMMON, "Under a lot of pressure.");
    }

    private static void coo() {
        var b = COO = BossSpec.of("coo_detat", "Coo d'État", "His pigeons take the blows").body(PigeonKing::new, 2.2f, 3.2f).color(0xff5a5a)
            .arrives(Place.land(x -> !x.is(BiomeTags.IS_OCEAN) && !x.is(BiomeTags.IS_RIVER)).when(SUBURBS).when(Place.DAY), "The pigeons have a king now", "**Coo d'État** holds court outside the city, to the **{way}**. **Bring bread.**")
            .codex("The king of every city pigeon. **Eight pigeons fly round him**, and each one **takes one blow** for him.",
                "**Drop bread or seeds** on the ground. King and court come down to eat, and **nobody guards him** for 5 seconds. **Jump over** the rings when he coos. When he beats his wings, **stab your sword into the ground** to stay where you are.",
                "**Outside the walls of a city**, by day.",
                "**Court of Coos** sends three pigeons to take blows for you.", "Near cities, by day");
        COURT = b.special("court_of_coos", "Long live whoever has the bread.", List.of("Use: three pigeons each take one blow", "for you, for 30 seconds. Every 60 seconds."), 1200, HighGear::court);
        b.weapon("coup_de_grace", 7.5, 1.9, 1300, Rarity.RARE, BossSpec.mends("crown_gilt"), "The last word, politely.", List.of("Full swings do 5 more damage to a foe", "with less than 30% of its health."), HighGear::finish);
        b.charge("breadcrumbs", "Nobody can resist them.", List.of("Use: monsters within 14 blocks leave you", "alone and walk here, for 5 seconds."), 200, HighGear::crumbs);
        b.material("royal_feather", Rarity.UNCOMMON, "Ruffled, but noble.");
        b.material("crown_gilt", Rarity.RARE, "Heavy is the head, for a pigeon.");
        b.material("pigeon_post", Rarity.COMMON, "Sealed. It smells of bread.");
    }

    private static void kettledrum() {
        var b = KETTLEDRUM = BossSpec.of("kettledrum", "Kettledrum", "It plays the storm").body(Kettledrum::new, 2.8f, 3.8f).color(0x8fe6ff)
            .arrives(Place.land(x -> !x.is(BiomeTags.IS_OCEAN) && !x.is(BiomeTags.IS_RIVER)).when(Place.STORM), "That was not thunder", "Something **drums in the storm** to the **{way}**.")
            .codex("An ape with a thundercloud on its back. It **drums its attack first**, and then the same beat comes along the ground.",
                "**Listen to the 3 or 4 beats.** Then **jump or dodge on the same beat**, once for each ring. If **nobody is hit**, it loses the rhythm and is **stunned for 5 seconds**.",
                "**Anywhere on land, in a thunderstorm.**",
                "**Heart Metronome** makes your blows 35% stronger when you hit on the beat.", "Thunderstorms");
        METRONOME = b.special("heart_metronome", "It only knows one song. It is yours.", List.of("Use: for 12 seconds you hear a beat.", "Blows on the beat do 35% more. Every 50 seconds."), 1000, HighGear::beat);
        b.weapon("thunderstick", 8.5, 1.5, 1300, Rarity.RARE, BossSpec.mends("storm_hide"), "One half of a pair.", List.of("Full swings jump to two more foes", "within 5 blocks for 3 damage."), HighGear::jump);
        b.charge("bottled_thunder", "Shake well. Then run.", List.of("Use: lightning strikes where you look,", "up to 24 blocks away."), 40, HighGear::strike);
        b.material("storm_hide", Rarity.UNCOMMON, "Your hair stands up when you hold it.");
        b.material("thunder_core", Rarity.RARE, "A very small storm, in a very bad mood.");
        b.material("drum_cord", Rarity.COMMON, "Hums when it rains.");
    }
}
