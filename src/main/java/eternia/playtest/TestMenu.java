package eternia.playtest;

import eternia.creature.Roster;
import eternia.mimic.Kind;
import eternia.mythic.Mythic;
import eternia.progress.Abilities;
import eternia.progress.Packages;
import eternia.progress.Skills;
import eternia.race.DemonKind;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;

/**
 * What the playtest menu offers. Every button is a command, so anything with a command can be a button. To add one from
 * another module: {@code TestMenu.add("World", "Name", "What it does", "the command")} while the mod loads. Items,
 * creatures, abilities and scrolls list themselves.
 */
public final class TestMenu {
    private TestMenu() {}
    /** Asks for a second click first. */
    public static final int CONFIRM = 1;
    /** Closes the menu, because the thing happens in the world. */
    public static final int CLOSE = 2;

    /** One button. The command has no slash; several commands go on lines of their own. */
    public record Entry(Component name, String hint, String command, int flags) {}
    public record Page(String name, String about, List<Entry> entries) {}

    private static final Map<String, Page> PAGES = new LinkedHashMap<>();
    private static final Map<String, List<Entry>> MORE = new LinkedHashMap<>();

    public static void add(String page, String name, String hint, String command) { add(page, name, hint, command, 0); }
    public static void add(String page, String name, String hint, String command, int flags) {
        MORE.computeIfAbsent(page, k -> new ArrayList<>()).add(new Entry(Component.literal(name), hint, command, flags));
    }

    /** Built when first asked for, once every registry is full. */
    static synchronized List<Page> pages() {
        if (PAGES.isEmpty()) {
            reset(); me(); races(); abilities(); items(); creatures(); world();
            MORE.forEach((page, entries) -> {
                var there = PAGES.computeIfAbsent(page, k -> new Page(k, "", new ArrayList<>()));
                there.entries().addAll(entries);
            });
        }
        return List.copyOf(PAGES.values());
    }
    static Entry find(String command) {
        for (var page : pages()) for (var e : page.entries()) if (e.command().equals(command)) return e;
        return null;
    }

    private static List<Entry> page(String name, String about) {
        var list = new ArrayList<Entry>();
        PAGES.put(name, new Page(name, about, list));
        return list;
    }
    private static void put(List<Entry> to, String name, String hint, String command, int flags) { to.add(new Entry(Component.literal(name), hint, command, flags)); }
    private static void put(List<Entry> to, String name, String hint, String command) { put(to, name, hint, command, 0); }
    private static String title(String id) {
        var out = new StringBuilder();
        for (String w : id.split("_")) out.append(out.isEmpty() ? "" : " ").append(w.isEmpty() ? "" : w.substring(0, 1).toUpperCase(Locale.ROOT) + w.substring(1));
        return out.toString();
    }
    private static String shorter(String text) {
        text = text.replaceAll("\\*\\*|\\{[+-]|}", "").replace('\n', ' ');
        return text.length() <= 170 ? text : text.substring(0, 167) + "...";
    }

    private static void reset() {
        var e = page("Reset", "Your character is **saved by itself** before your first test.");
        put(e, "Put me back", "Everything about you returns to how it was before you started testing: items, race, powers, health and place.", "playtest restore", CONFIRM);
        put(e, "Save me as I am now", "Put me back will return to this moment instead.", "playtest save", CONFIRM);
        put(e, "Heal and refill", "Full health, food, Mana, Stamina and Tao. No effects, exhaustion or recharge times.", "playtest heal");
        put(e, "Reset my powers", "Points, ranks, Soul Tree, learned skills and ability level start over. You keep your race, ability and items.", "playtest powers", CONFIRM);
        put(e, "New character", "Back to the White Room to choose everything again. Your items stay.", "playtest fresh", CONFIRM);
        put(e, "Empty my inventory", "Deletes everything you carry and wear.", "clear @s", CONFIRM);
        put(e, "Remove creatures", "Eternia creatures and practice dummies within 160 blocks vanish without loot. Tamed ones stay.", "playtest creatures", CONFIRM);
        put(e, "Remove dropped items", "Everything lying on the ground within 64 blocks.", "kill @e[type=minecraft:item,distance=..64]", CONFIRM);
        put(e, "Calm the world", "Stops disasters, strange climate, volcanoes, skill weather and rain. Broken land and the season you picked stay.", "disaster stop\ndisaster influence clear 4 1\nskillweather clear\nweather clear", CONFIRM);
        put(e, "Close all dungeons", "Ends every dungeon run in this world, other players' too.", "edungeon reset", CONFIRM);
    }

    private static void me() {
        var e = page("Me", "Powers and game mode, for **you only**.");
        put(e, "Max everything", "Full Tao, every stat at rank 10, the whole Soul Tree and every skill.", "eternia admin maxout");
        put(e, "Lift the soul seal", "Your Tao can grow past 10.", "eternia admin unseal @s");
        put(e, "Ready to ascend", "Gives 60 ranks and 3 great deeds. Then see Codex > Soul > Ascension.", "eternia admin ascend ready @s");
        put(e, "Ascend now", "Every rank and point becomes Tao and your soul takes over.", "eternia admin ascend now @s", CONFIRM);
        put(e, "+500 physical points", "Spend them in the Codex.", "eternia admin points @s 500");
        put(e, "1,000 Tao", "Sets your Tao to 1,000 of 1,000, which also earns soul points.", "eternia admin unseal @s\neternia admin tao @s 1000 1000");
        put(e, "Learn every technology", "Fills the Science page of your Codex.", "science grant @s all");
        put(e, "Forget every technology", "Studies and shortcut quests start over too.", "science clear @s all", CONFIRM);
        put(e, "Discover every creature", "Opens every page in Codex > Library > Discovery.", "playtest discover");
        put(e, "Forget every creature", "All of them are black shapes again.", "playtest undiscover", CONFIRM);
        put(e, "64 God Coins", "For rolls and the Glory shop.", "give @s eternia_glory:god_coin 64");
        put(e, "Survival mode", "Creatures ignore you in Creative, so use this to be attacked.", "gamemode survival");
        put(e, "Creative mode", "Fly, and take any item.", "gamemode creative");
        put(e, "Spectator mode", "Fly through walls and watch.", "gamemode spectator");
        put(e, "Skip character creation", "Leaves the White Room as a human Adventurer with the first ability on offer.", "playtest skip", CLOSE);
    }

    private static void races() {
        var e = page("Races", "One click turns you into it, **racial skills included**.");
        String[][] races = {{"human", "Human", "The plain body everyone is compared to."}, {"elf", "Elf", "4 times the Mana, half the Stamina."}, {"halfling", "Halfling", "Twice the Stamina, almost no Mana, small."},
            {"dhampir", "Dhampir", "Born half vampire. Kills heal, and blood is a blade."}, {"seer", "Seer", "Dodges, and sees who hunts them."}, {"aasimar", "Aasimar", "Strong by day, heals friends."},
            {"berserker", "Berserker", "Refuses to die once, and rages."}, {"polymorph", "Polymorph", "Borrows faces and smells."}, {"nullborn", "Nullborn", "Magic barely touches them. Silences others."},
            {"lizardfolk", "Lizardfolk", "Halfway to a dragon: hide and breath."}, {"dragon", "Half-dragon", "Wings, tail, breath and claws."}, {"drake", "Drake", "Dragonkind without wings. Toughest hide, and a charge."}, {"wyvern", "Wyvern", "Dragonkind that flies from birth. Venom, no breath."},
            {"serpent", "Sea serpent", "Dragonkind of the water. Drags foes under."}, {"kobold", "Kobold", "Small Dragonkind. Digs fast, sets snares."},
            {"faerie", "Faerie dragon", "Tiny Dragonkind with wings that can vanish."}, {"hydra", "Hydra", "Rare Dragonkind. A killing blow takes only a head."}, {"lung", "Lung", "Rare Dragonkind. Flies without wings, calls lightning."}, {"basilisk", "Basilisk", "Rare Dragonkind. Its stare turns foes to stone."},
            {"werewolf", "Werewolf", "Beastkind. Lets the beast out at will."}, {"merfolk", "Merfolk", "Beastkind of the water. Sings enemies calm."}, {"catfolk", "Catfolk", "Beastkind. Sees in the dark and pounces."},
            {"bearfolk", "Bearfolk", "Beastkind with the most health. Hugs."}, {"hawkfolk", "Hawkfolk", "Beastkind that flies from birth and dives."}, {"foxfolk", "Foxfolk", "Beastkind. Fox fire and a double."},
            {"rabbitfolk", "Rabbitfolk", "Fastest Beastkind. Kicks and hops."}, {"minotaur", "Minotaur", "Beastkind with horns. Charges and stomps."}, {"lycan", "Lycan", "A human bitten by a werewolf. The beast comes out every night."}, {"vampire", "Vampire", "Fast and strong. Sunlight burns you without a helmet."},
            {"ghoul", "Ghoul", "Undead that eats flesh."}, {"skeleton", "Skeleton", "Undead with nothing left to eat."}};
        for (var r : races) put(e, r[1], r[2], "playtest race " + r[0]);
        put(e, "Half-dragon, flight trained", "Skips the 10 minutes of gliding and 100 boosts.", "playtest race dragon\nplaytest flight");
        put(e, "Grow to your highest form", "A dragon's **fifth rank**, or the higher form of your race: dark elf, saint, vampire lord and more.", "playtest grow");
        put(e, "Turn into a dragon", "A half-dragon's **Dragonification**, at once and without its Mana or recharge. 30 seconds.", "playtest race dragon\nplaytest flight\nplaytest dragon", CLOSE);
        for (int tier = 1; tier <= 5; tier++) put(e, eternia.race.PlaytestRace.tier(tier) + " (demon tier " + tier + ")", "A demon with no special birth.", "playtest race demon\ndemonkind @s " + tier + " plain");
        for (var k : DemonKind.values()) if (k != DemonKind.PLAIN)
            put(e, k.title + " demon", "Tier 5, everything unlocked. " + shorter(k.power) + ".", "playtest race demon\ndemonkind @s 5 " + k.id());
    }

    private static void abilities() {
        var e = page("Abilities", "Becomes **your ability, level 100**. Best first.");
        put(e, "Evolve my ability", "Its next form, with every skill open.", "eternia_ability evolve");
        put(e, "My ability to level 1", "To see how it starts and what opens when.", "playtest level1");
        for (var w : Mythic.ALL.values()) if (!Mythic.retired(w.id())) put(e, w.name(), "Mythic, with charges and strain.", "eternia_mythic grant " + w.id().substring("mythic_".length()));
        Packages.ALL.values().stream().filter(k -> !Packages.isSkill(k.id()))
            .sorted(Comparator.comparing((Packages.Pack k) -> k.rarity().rarity()).reversed().thenComparing(Packages.Pack::name))
            .forEach(k -> put(e, k.name(), k.rarity().rarity().label() + ". " + shorter(k.description()), "eternia_ability " + k.id() + " 100"));
    }

    private static void items() {
        var e = page("Items", "Every Eternia item. **Type to search.** Scrolls are at the end.");
        for (var key : BuiltInRegistries.ITEM.keySet().stream().filter(k -> k.getNamespace().startsWith("eternia")).sorted(Comparator.comparing(Object::toString)).toList()) {
            var item = BuiltInRegistries.ITEM.getValue(key);
            if (item == Skills.BOOK.get()) continue;
            var stack = new ItemStack(item);
            int n = Math.min(16, stack.getMaxStackSize());
            e.add(new Entry(stack.getHoverName(), key.toString(), "give @s " + key + " " + n, 0));
        }
        for (String id : Skills.universal()) if (Abilities.ALL.containsKey(id)) put(e, "Scroll: " + Abilities.ALL.get(id).name(), "Teaches this skill.", "playtest scroll " + id);
    }

    private static void creatures() {
        var e = page("Creatures", "They appear in front of you. Go **Survival** to be attacked.");
        put(e, "Practice dummy", "Stands still, never dies, and shows how hard you hit.", "playtest dummy", CLOSE);
        String far = "execute rotated ~ 0 positioned ^ ^ ^16 run ", near = "execute rotated ~ 0 positioned ^ ^1 ^6 run ";
        put(e, "Rentfree, the house crab", "Boss. Calm until you hit it.", near.replace("^ ^1 ^6", "^ ^ ^9") + "boss summon rentfree", CLOSE);
        put(e, "Rentfree: break its house", "It runs for the nearest spare one.", "boss evict", CLOSE);
        for (var b : eternia.boss.BossSpec.all().stream().sorted(java.util.Comparator.comparingInt(eternia.boss.BossSpec::level)).toList()) put(e, b.name + ", " + Character.toLowerCase(b.epithet.charAt(0)) + b.epithet.substring(1), "Boss, level " + b.level() + ". Calm until you hit it.", "execute rotated ~ 0 positioned ^ ^ ^9 run boss summon " + b.id, CLOSE);
        put(e, "Boss: stun it", "It lies still and takes more damage.", "boss stun", CLOSE);
        put(e, "Bosses: let them come again", "No more waiting for the next one.", "boss wake");
        put(e, "Aurelith, the crystal dragon", "Use open ground.", far + "mythical summon aurelith", CLOSE);
        put(e, "Ohmen, the storm beast", "Use open ground.", far + "mythical summon ohmen", CLOSE);
        put(e, "Cindervow, the ember stag", "Use open ground.", far + "mythical summon cindervow", CLOSE);
        put(e, "Nacreveil, the prism spider", "Use open ground.", far + "mythical summon nacreveil", CLOSE);
        put(e, "Encore, the phoenix", "Use open ground. It dies four times.", far + "mythical summon encore", CLOSE);
        put(e, "Pindrop, the big quiet", "Use open ground. Sneak! Bring bells or snowballs.", far + "mythical summon pindrop", CLOSE);
        put(e, "Moltilda, the salamander", "Use open ground. Bring snowballs or water.", far + "mythical summon moltilda", CLOSE);
        put(e, "Mythical Beast: full energy", "Skips to its big blast. Hide behind something solid.", "mythical energy 100", CLOSE);
        put(e, "Mythical Beast: stun it", "Breaks it open for a while.", "mythical bankrupt", CLOSE);
        put(e, "Mythical Beasts: allow them again", "If one is lost, or resting after a fight.", "mythical wake");
        for (Kind k : Kind.values()) put(e, "Mimic: " + title(k.id()), "Hides as a " + k.box + " three blocks ahead of you.", "mimic hide " + k.id(), CLOSE);
        put(e, "Wild dragon", "One that belongs where you stand.", "dragonkind wild", CLOSE);
        for (String build : List.of("tank", "blitzer", "reaver", "powerhouse")) put(e, "Fire dragon, prime, " + build, "Drops loot.", far + "dragonkind hunt fire prime " + build, CLOSE);
        for (String s : List.of("fire", "water", "earth", "air", "ice", "lightning", "thunder", "light", "darkness", "acid", "poison", "psychic"))
            for (String age : List.of("wyrmling", "youngling", "prime", "elder", "titan")) put(e, title(s) + " dragon, " + age, "Drops loot. Any build.", far + "dragonkind hunt " + s + " " + age, CLOSE);
        Roster.ALL.values().stream().sorted(Comparator.comparing(Roster.Def::name)).forEach(d ->
            put(e, d.name(), title(d.behaviour()) + ", tier " + d.tier() + ", " + Math.round(d.health()) + " health." + (d.swims() ? " Needs water." : ""), near + "summon eternia:" + d.id(), CLOSE));
    }

    private static void world() {
        var e = page("World", "Disasters **change the land for good**. Use a test world.");
        put(e, "Day", "", "time set noon");
        put(e, "Night", "", "time set midnight");
        put(e, "Nature Control", "Seasons, disasters, plants and land shaping, on one screen of their own.", "nature", CLOSE);
        put(e, "Clear sky", "", "weather clear");
        put(e, "Thunderstorm", "", "weather thunder");
        put(e, "Shooting star", "One lands within 48 blocks and leaves Star Metal.", "playtest star", CLOSE);
        for (String s : List.of("spring", "summer", "autumn", "winter")) put(e, title(s), "Changes the season.", "season set " + s);
        put(e, "Small quake (4)", "Shaking only.", "disaster quake 4 shake", CLOSE);
        put(e, "Quake that splits the ground (7)", "Opens a rift.", "disaster quake 7 split", CLOSE);
        put(e, "Quake that raises a mountain (8)", "Plates smash together.", "disaster quake 8 smash", CLOSE);
        put(e, "New volcano (8)", "The ground builds a volcano.", "disaster quake 8 volcano", CLOSE);
        put(e, "The strongest quake (10)", "Can be slow on weak computers.", "disaster quake 10", CLOSE | CONFIRM);
        put(e, "Wake a nearby mountain", "It erupts in about 30 seconds.", "disaster volcano", CLOSE);
        for (String s : List.of("heatwave", "drought", "long_winter", "year_without_summer", "cold_snap", "deluge")) put(e, title(s), "Climate event. Calm the world ends it.", "disaster climate " + s);
        put(e, "Dungeon: make one", "Takes a moment. Then press Enter the dungeon.", "edungeon generate 3");
        put(e, "Dungeon: enter", "Goes into the one that is ready.", "edungeon enter", CLOSE);
        put(e, "Dungeon: get me out", "", "edungeon rescue", CLOSE);
        for (String s : List.of("camp", "crypt", "den", "labyrinth", "tower", "vault")) put(e, "Go to the nearest " + s, "Takes you to the surface above it. The game can freeze for a few seconds while it looks.", "playtest site " + s, CLOSE);
    }
}
