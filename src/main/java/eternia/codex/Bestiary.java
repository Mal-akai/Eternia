package eternia.codex;

import eternia.boss.Rentfree;
import eternia.creature.Roster;
import eternia.mimic.Kind;
import eternia.mythical.Aurelith;
import eternia.mythical.Cindervow;
import eternia.mythical.Encore;
import eternia.mythical.Moltilda;
import eternia.mythical.Pindrop;
import eternia.mythical.Nacreveil;
import eternia.mythical.Ohmen;
import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.function.BiConsumer;
import java.util.stream.Collectors;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.attributes.DefaultAttributes;

/**
 * What the Discovery page knows: every creature under its species, strongest first, with numbers read from the creatures
 * themselves so the pages can't fall behind the balance. Minecraft's own creatures, and a few of Eternia's that stand
 * alone, are in wild_notes.txt: "id|section|health, if not its attribute|damage, * for its attribute|home|mood|text", with
 * the name after the id. The dragon field notes that are advice rather than creatures have two sections of their own at the end.
 * Who has met what: {@link Discovery}. Portraits are drawn from the creature with the page's id, see {@link Portrait}.
 */
final class Bestiary {
    private Bestiary() {}

    enum Section {
        MYTHICAL("Mythical Beasts"), BOSS("Bosses"), HENCHMAN("Henchmen"), DRAGON("Dragons"), BEAST("Beasts"), FLIER("Fliers"), SWIMMER("Water life"), SERPENT("Serpents"), INSECT("Insects"),
        ELEMENTAL("Elementals"), PLANT("Plants"), OOZE("Oozes"), MONSTROSITY("Monstrosities"), UNDEAD("Undead"), PEOPLE("People"), GOLEM("Golems"), MIMIC("Mimics"),
        HUNTING("Dragon tips"), WINGS("Wing tips");
        final String title;
        Section(String title) { this.title = title; }
        /** Pages of advice, with no creature behind them. */
        boolean advice() { return this == HUNTING || this == WINGS; }
    }

    /** The letter a creature earns by its health. */
    enum Rank {
        S(1000, 0xffffce71), A(200, 0xffff7a6b), B(60, 0xffc9a0ff), C(30, 0xff8ac6ff), D(12, 0xff93dbb6), E(0, 0xffa39684);
        final int from, color;
        Rank(int from, int color) { this.from = from; this.color = color; }
        static Rank of(double health) {
            for (Rank r : values()) if (health >= r.from) return r;
            return E;
        }
    }

    static final String HOME = "Lives in";
    /** One line of facts beside a creature: what it is called and what it says (with Emphasis marks). */
    record Fact(String label, String value) {}

    /**
     * @param id of its entity type, without the namespace; dragons see {@link Discovery#dragon}; "" for a page of advice
     * @param health at its strongest, or 0 for a page of advice
     */
    record Entry(String id, Section section, String title, String text, double health, List<Fact> facts) {
        Rank rank() { return Rank.of(health); }
        /** What stands in the corner of its card: a boss's level, or the letter of its health. */
        String corner() { return facts.stream().filter(f -> f.label().equals(LEVEL)).map(f -> "Lv " + f.value().replaceAll("^\\*\\*(\\d+).*", "$1")).findFirst().orElse(rank().name()); }
        /** Where to look for it, the one thing a page says before it is discovered. */
        String home() { return facts.stream().filter(f -> f.label().equals(HOME)).map(Fact::value).findFirst().orElse("Unknown"); }
    }

    /** What is wrong with the notes, for the launch test: a page with a gap is better than a game that won't start. */
    static final List<String> MISTAKES = new ArrayList<>();
    /** Every page: sections in order, the strongest creature of each first. */
    static final List<Entry> ALL = load();
    /** Creatures only, strongest first. */
    static final List<Entry> BY_HEALTH = ALL.stream().filter(e -> !e.section().advice()).sorted(Comparator.comparingDouble(Entry::health).reversed()).toList();
    static final Map<String, Entry> BY_ID = BY_HEALTH.stream().collect(Collectors.toMap(Entry::id, e -> e));
    static final Map<Section, List<Entry>> BY_SECTION = ALL.stream().collect(Collectors.groupingBy(Entry::section, java.util.TreeMap::new, Collectors.toList()));

    /** Place in the whole world by health. Creatures with the same health share a place. */
    static int place(Entry e) { return 1 + (int) BY_HEALTH.stream().filter(o -> o.health() > e.health()).count(); }

    private static List<Entry> load() {
        var out = new ArrayList<Entry>();
        out.add(new Entry("aurelith", Section.MYTHICAL, "Aurelith",
            "**The Living Hoard.** Gold and amethyst grow out of its back because it holds more energy than any body should. The purple bar is its **Savings**: {-at 100% it explodes}, so hide behind something solid."
            + "\n**How to beat it:** {+break the crystals it puts on the ground, then hit the ones on its back} until it goes **Bankrupt**. It then lies helpless and takes triple damage."
            + "\n**Where to find it:** it climbs out of the ground in **mountains** and **badlands**. {-Very rare}, and only one lives at a time. It is calm until you come within 20 blocks or hurt it.",
            Aurelith.HEALTH, facts(Aurelith.HEALTH, number(Aurelith.ATTACK), 0, "Very rare, one at a time", "Calm until you come close")));
        out.add(new Entry("ohmen", Section.MYTHICAL, "Ohmen",
            "**The Short Circuit.** A bull struck by so much lightning that it kept some. Running charges it up, and the bar is its **Current**: {-at 100% it turns into a lightning bolt}, crosses the field again and again, and lands hard. Leave the circles."
            + "\n**How to beat it:** put up **lightning rods** and {+make it charge past one}. All its Current runs into the ground and it goes down **Grounded**: helpless for 8 seconds, taking triple damage. A used rod needs a minute to cool, so bring several."
            + "\n**Where to find it:** it comes down with the lightning in **plains, savannas and windswept hills**, only in a **thunderstorm**. {-Very rare}, and only one lives at a time. It is calm until you come within 20 blocks or hurt it.",
            Ohmen.HEALTH, facts(Ohmen.HEALTH, number(Ohmen.ATTACK), 0, "Very rare, one at a time", "Calm until you come close")));
        out.add(new Entry("cindervow", Section.MYTHICAL, "Cindervow",
            "**The Forest's Witness.** A black stag with embers in its runes. It remembers where you walked: your old footprints glow, and burning roots burst out of them. The bar is its **Memory**: {-at 100% every footprint erupts at once}, so stand where you have not been."
            + "\n**How to beat it:** {+hit its antlers} until the crown is **Shattered**. It is then helpless for 8 seconds and takes double damage. Hits on the antlers also lower its Memory."
            + "\n**Where to find it:** it walks out of **forests and taigas**. {-Very rare}, and only one lives at a time. It is calm until you come within 20 blocks or hurt it.",
            Cindervow.HEALTH, facts(Cindervow.HEALTH, number(Cindervow.ATTACK), 0, "Very rare, one at a time", "Calm until you come close")));
        out.add(new Entry("nacreveil", Section.MYTHICAL, "Nacreveil",
            "**The Prism Weaver.** A white and midnight-blue beast on eight spider legs, with crystals on its back. Every **new direction** you hit it from cuts a facet, and the newest facet splits its light into two beams. The bar is its **Refraction**: {-at eight facets it fires sixteen beams at once}. Stand between them or behind something solid."
            + "\n**How to beat it:** keep hitting from **one side**, and {+strike the crystals} until they **fracture**. It is then helpless for 8 seconds and takes double damage."
            + "\n**Where to find it:** **snowy plains, ice spikes, snowy taigas and frozen peaks**. {-Very rare}, and only one lives at a time. It is calm until you come within 20 blocks or hurt it.",
            Nacreveil.HEALTH, facts(Nacreveil.HEALTH, number(Nacreveil.ATTACK), 0, "Very rare, one at a time", "Calm until you come close")));
        out.add(new Entry("encore", Section.MYTHICAL, "Encore",
            "**The Curtain Call.** A phoenix that lives its life in **four acts**. Each time it loses a quarter of its health it dies and leaves an egg of coals. {-Leave the coals alone} and it is reborn, used to whatever hurt it most: **blades, arrows or magic** then do 40% less. The colour of its fire tells you which."
            + "\n**How to beat it:** {+hit the coals until they go out}. You have 10 seconds, every hit counts the same, and in **rain** it goes twice as fast. It wakes up helpless, takes triple damage for 8 seconds and learns nothing. If it does learn, {+switch weapons}."
            + "\n**The Showstopper:** the bar is its **Ovation**. {-At 100% everything burns}, except the **spotlights**. Run into one!"
            + "\n**Where to find it:** at **sunrise** in **savannas, sunflower plains, meadows, cherry groves and sparse jungles**. {-Very rare}, and only one lives at a time. It is calm until you come within 20 blocks or hurt it.",
            Encore.HEALTH, facts(Encore.HEALTH, number(Encore.ATTACK), 0, "Very rare, one at a time", "Calm until you come close")));
        out.add(new Entry("moltilda", Section.MYTHICAL, "Moltilda",
            "**The Slow Burn.** A lava salamander who **swims through solid ground**, walls and hills included. Watch for the sail on her back and {-get out of the circle} before she bursts out of it. While she is under, hits do 60% less. {-Fire only feeds her}: it does 75% less and heats her up."
            + "\n**How to beat her:** cool her down. **Ice, water, splash bottles, rain and snowballs** all lower her **Heat**. {+At 0% she sets solid}: she is a statue for 8 seconds and takes triple damage. The **pool on her back** takes extra damage too."
            + "\n**The Floor Is Lava:** {-at 100% Heat the floor around her turns to lava}. {+Stand on top of a block}, or cool her below 50% before it pours."
            + "\n**Where to find her:** **deserts and badlands**. {-Very rare}, and only one lives at a time. She is calm until you come within 20 blocks or hurt her.",
            Moltilda.HEALTH, facts(Moltilda.HEALTH, number(Moltilda.ATTACK), 0, "Very rare, one at a time", "Calm until you come close")));
        out.add(new Entry("pindrop", Section.MYTHICAL, "Pindrop",
            "**The Big Quiet.** A giant of sculk and old bones with huge ears and **no eyes**. It never sees you. {-It strikes where it last heard you}. Running, jumping, fighting and skills are loud. {+Sneaking, standing still and wool make no sound}, and a thrown **snowball** sends it the wrong way. When it hears nothing its echo finds you, unless you are behind something."
            + "\n**The Hush:** noise fills its **Racket**. {-At 100% all sound is gone} and it listens for 8 seconds. Whoever makes a noise is shrieked at, so {+sneak or stand still}."
            + "\n**How to beat it:** be far too loud in the Hush. {+Two or three bells, note blocks or explosions} deafen it. It then covers its ears for 8 seconds and takes triple damage. The **drum behind its ribs** takes extra damage too."
            + "\n**Where to find it:** at **night** in **swamps, mangrove swamps and pale gardens**. {-Very rare}, and only one lives at a time. It is calm until it hears you within 20 blocks, or you hurt it.",
            Pindrop.HEALTH, facts(Pindrop.HEALTH, number(Pindrop.ATTACK), 0, "Very rare, one at a time", "Calm until it hears you")));
        out.add(new Entry("rentfree", Section.BOSS, "Rentfree",
            "**Level " + eternia.boss.Ladder.RENTFREE + ". The House Hunter.** A giant hermit crab that wears buildings. While it has a house, {-every hit lands on the house}. The house also fights: the **cottage** throws embers, the **bell** sends rings along the floor (jump), the **teapot** pours boiling tea (walk around it)."
            + "\n**How to beat it:** {+break its house, then hit the soft crab}. It takes 50% more damage and runs for one of its **two spare houses**. {+Smash the spare ones first} and it has nowhere to go. Make it dash into a wall to crack its house faster."
            + "\n**Where to find it:** on **beaches**, from the second day on. A message says when one digs itself out. Bring **iron armor and a good sword**. It is a fair fight alone, and gets tougher with every friend."
            + "\n**Prize:** the **Mobile Home**. Hide in a house for 3 seconds and take 80% less damage.",
            Rentfree.HEALTH, levelled(eternia.boss.Ladder.RENTFREE, facts(Rentfree.HEALTH, number(Rentfree.ATTACK), 0, "Beaches", "Calm until you hit it or its houses"))));
        for (var b : eternia.boss.BossSpec.all()) out.add(new Entry(b.id, Section.BOSS, b.name, b.page(), b.health(), levelled(b.level(), facts(b.health(), number(b.attack()), 0, b.lives(), "Calm until you hit it"))));
        dragons(out);
        var byName = new LinkedHashMap<String, Roster.Def>();
        for (var d : Roster.ALL.values()) byName.put(d.name(), d);
        pages("/creature_notes.txt", (name, text) -> {
            var d = byName.get(name);
            if (d != null) out.add(new Entry(d.id(), Section.valueOf(d.species().toUpperCase(Locale.ROOT)), name, plain(text), d.health(),
                facts(d.health(), d.passive() ? "" : number(d.damage()), d.armor(), home(d), temper(d))));
        });
        pages("/undead_notes.txt", (id, rest) -> {
            int split = rest.indexOf('|');
            out.add(undead(id, rest.substring(0, split), rest.substring(split + 1)));
        });
        pages("/mimic_notes.txt", (name, text) -> {
            var k = Kind.valueOf(name.toUpperCase(Locale.ROOT));
            out.add(new Entry(k.id(), Section.MIMIC, name, plain(text), k.health, facts(k.health, number(k.damage), k.armor,
                "Overworld and Nether, posing as a " + k.box, "{-Bites when you touch it}")));
        });
        pages("/wild_notes.txt", (id, rest) -> out.add(wild(id, rest.split("\\|", 7))));
        out.sort(Comparator.comparing(Entry::section).thenComparing(Comparator.comparingDouble(Entry::health).reversed()));
        return List.copyOf(out);
    }

    /** The Dragonkind notes: the affinity pages become the twelve dragons, the others the two advice sections. */
    private static void dragons(List<Entry> out) {
        var ranges = eternia.dragonkind.Profiles.ranges().stream().collect(Collectors.toMap(eternia.dragonkind.Profiles.Range::title, r -> r));
        var homes = new LinkedHashMap<String, String>();
        var notes = new LinkedHashMap<String, String>();
        pages("/dragonkind_guide.txt", notes::put);
        for (String page : List.of("Where they live", "Homes, continued"))
            for (String line : notes.getOrDefault(page, "").split("\n")) {
                int split = line.indexOf(": ");
                if (split > 0) homes.put(line.substring(0, split), Character.toUpperCase(line.charAt(split + 2)) + line.substring(split + 3));
            }
        var wings = List.of("Making wings", "Wearing wings", "First flight", "Earthfall", "Safe landings", "Launch Thrust", "Awakening");
        notes.forEach((title, text) -> {
            var r = ranges.get(title);
            if (r == null) out.add(new Entry("", wings.contains(title) ? Section.WINGS : Section.HUNTING, title, text, 0, List.of()));
            else out.add(new Entry(Discovery.dragon(title.toLowerCase(Locale.ROOT)), Section.DRAGON, title + " Dragon", text.replace("\n\nWings\n", "\n**Its wings:** "), r.strongest(), List.of(
                new Fact("Health", number(r.weakest()) + " to **" + number(r.strongest()) + "** as it ages"),
                new Fact("Damage", number(r.gentlest()) + " to " + number(r.fiercest())),
                new Fact(HOME, homes.getOrDefault(title, "Unknown")))));
        });
    }

    /** The kind of creature behind a page, of Minecraft or of Eternia. Not for dragons. */
    @SuppressWarnings("unchecked") static EntityType<? extends LivingEntity> type(String id) {
        for (var t : BuiltInRegistries.ENTITY_TYPE) {
            var key = BuiltInRegistries.ENTITY_TYPE.getKey(t);
            if (key.getPath().equals(id) && (key.getNamespace().equals("minecraft") || key.getNamespace().startsWith("eternia"))) return (EntityType<? extends LivingEntity>) t;
        }
        throw new IllegalStateException("no creature called " + id);
    }
    /** @param p name, section, health, damage, home, mood, text */
    private static Entry wild(String id, String[] p) {
        var stats = DefaultAttributes.getSupplier(type(id));
        double health = p[2].isEmpty() ? stats.getBaseValue(Attributes.MAX_HEALTH) : Double.parseDouble(p[2]);
        boolean strikes = p[3].startsWith("*") && stats.hasAttribute(Attributes.ATTACK_DAMAGE);
        if (strikes != p[3].startsWith("*")) MISTAKES.add(id + " has no attack damage to show");
        String damage = strikes ? number(stats.getBaseValue(Attributes.ATTACK_DAMAGE)) + p[3].substring(1) : p[3];
        return new Entry(id, Section.valueOf(p[1]), p[0], p[6], health, facts(health, damage, stats.hasAttribute(Attributes.ARMOR) ? stats.getBaseValue(Attributes.ARMOR) : 0, p[4], p[5]));
    }

    private static Entry undead(String id, String name, String text) {
        @SuppressWarnings("unchecked")
        var type = (EntityType<? extends LivingEntity>) BuiltInRegistries.ENTITY_TYPE.getValue(Identifier.withDefaultNamespace(id));
        var stats = DefaultAttributes.getSupplier(type);
        double health = stats.getBaseValue(Attributes.MAX_HEALTH);
        boolean archer = List.of("skeleton", "parched", "bogged").contains(id);
        return new Entry(id, Section.UNDEAD, name, text, health, facts(health, archer ? "" : number(stats.getBaseValue(Attributes.ATTACK_DAMAGE)),
            stats.getBaseValue(Attributes.ARMOR), "Overworld, in the dark", archer ? "{-Shoots arrows on sight}" : "{-Attacks on sight}"));
    }

    static final String LEVEL = "Level";
    private static List<Fact> levelled(int level, List<Fact> facts) { facts.addFirst(new Fact(LEVEL, "**" + level + "** of 100")); return facts; }
    private static List<Fact> facts(double health, String damage, double armor, String home, String temper) {
        var out = new ArrayList<Fact>();
        out.add(new Fact("Health", "**" + number(health) + "**" + (health < 1000 ? " (" + number(Math.ceil(health) / 2) + "\u2665)" : "")));
        if (!damage.isEmpty()) out.add(new Fact("Damage", damage));
        if (armor > 0) out.add(new Fact("Armor", number(armor)));
        out.add(new Fact(HOME, home));
        out.add(new Fact("Mood", temper));
        return out;
    }

    private static String temper(Roster.Def d) {
        return switch (d.behaviour()) {
            case "passive" -> "{+Harmless, runs away}";
            case "neutral" -> "{+Leaves you alone} until you hit it";
            case "guardian" -> "{-Attacks if you come too close}";
            case "ambusher" -> "{-Hides, then attacks}";
            case "pack" -> "{-Attacks on sight, in a group}";
            default -> "{-Attacks on sight}";
        };
    }

    private static String home(Roster.Def d) {
        if (d.id().equals("ghoul")) return "Anywhere a zombie has fed";
        String realm = switch (d.realm()) { case "nether" -> "Nether"; case "end" -> "The End"; default -> "Overworld"; };
        if (d.biomes().isEmpty()) return realm;
        return realm + ": " + d.biomes().stream().map(b -> b.substring(b.indexOf(':') + 1).replaceFirst("^is_", "").replace('_', ' ')).collect(Collectors.joining(", "));
    }

    /** 250,000 and 9.5, but not 9.0. */
    static String number(double n) { return n == Math.rint(n) ? String.format(Locale.ROOT, "%,d", (long) n) : String.format(Locale.ROOT, "%,.1f", n); }
    /** The same for a narrow column: 250k. */
    static String brief(double n) { return n >= 10_000 ? (long) (n / 1000) + "k" : number(n); }

    /** A note without its danger line and source mark: the page shows those facts itself, and README credits the source. */
    private static String plain(String text) {
        int danger = text.indexOf("\n\nDanger:");
        return (danger < 0 ? text : text.substring(0, danger)).replaceAll("\\s*\\[SRD [^\\]]*]", "");
    }

    /** Reads "name|text" lines. */
    static void pages(String file, BiConsumer<String, String> page) {
        try (var in = Bestiary.class.getResourceAsStream(file); var r = new BufferedReader(new InputStreamReader(in, StandardCharsets.UTF_8))) {
            for (String line; (line = r.readLine()) != null; ) {
                int split = line.indexOf('|');
                if (split > 0) page.accept(line.substring(0, split), line.substring(split + 1).replace("\\n", "\n"));
            }
        } catch (java.io.IOException e) {
            throw new java.io.UncheckedIOException(file, e);
        }
    }
}
