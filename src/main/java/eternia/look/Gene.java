package eternia.look;

import eternia.progress.PowerRarity;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.util.RandomSource;

/**
 * What nobody can choose: a strange hair colour, eyes or skin that a character is born with. Each of the three is rolled
 * with a rarity, may be hidden at the mirror, and is handed down to children. They are only to look at; power comes from
 * abilities. Asked for by a player and the owner on 1 Jan 2027. Names and odds PROVISIONAL (Claude's draft).
 */
public enum Gene {
    WHITE_STREAK(Part.HAIR, PowerRarity.RARE, "White streak", "One lock of hair never had any colour."),
    FROST_HAIR(Part.HAIR, PowerRarity.RARE, "Frost hair", "Pale blue, and cool to the touch."),
    ROSE_HAIR(Part.HAIR, PowerRarity.RARE, "Rose hair", "Pink from the root. Bees are confused."),
    MOSS_HAIR(Part.HAIR, PowerRarity.RARE, "Moss hair", "Green, and a little greener after rain."),
    TIDE_HAIR(Part.HAIR, PowerRarity.EPIC, "Tide hair", "Deep blue that runs out into sea foam."),
    EMBER_HAIR(Part.HAIR, PowerRarity.EPIC, "Ember hair", "Red that burns down to gold."),
    TWILIGHT_HAIR(Part.HAIR, PowerRarity.EPIC, "Twilight hair", "Violet that turns to evening pink."),
    SPLIT_HAIR(Part.HAIR, PowerRarity.UNIQUE, "Split hair", "Half black, half white, right down the middle."),
    STARLIGHT_HAIR(Part.HAIR, PowerRarity.LEGENDARY, "Starlight hair", "Silver, and some of it shines at night."),
    AURORA_HAIR(Part.HAIR, PowerRarity.MYTHIC, "Aurora hair", "Green to violet, with tips that glow like the northern sky."),
    VOID_HAIR(Part.HAIR, PowerRarity.TRANSCENDENT, "Void hair", "Black without any light, except for the stars in it."),

    TWO_COLOURED(Part.EYES, PowerRarity.RARE, "Two-coloured eyes", "Heterochromia: one eye took after somebody else."),
    CRIMSON_EYES(Part.EYES, PowerRarity.RARE, "Crimson eyes", "Red as a good apple."),
    GOLD_EYES(Part.EYES, PowerRarity.RARE, "Gold eyes", "Merchants trust them for no reason."),
    ICE_EYES(Part.EYES, PowerRarity.RARE, "Ice eyes", "So pale that people look twice."),
    BRIGHT_EYES(Part.EYES, PowerRarity.EPIC, "Bright eyes", "Their own colour, and it glows in the dark."),
    FIRE_AND_ICE(Part.EYES, PowerRarity.UNIQUE, "Fire and ice", "One burns, one freezes, both glow."),
    STARLIT_EYES(Part.EYES, PowerRarity.LEGENDARY, "Starlit eyes", "A night sky with one star in each."),
    ECLIPSE_EYES(Part.EYES, PowerRarity.MYTHIC, "Eclipse eyes", "Black all over, with a burning ring of gold."),
    FIRST_LIGHT(Part.EYES, PowerRarity.TRANSCENDENT, "Eyes of first light", "No colour and no dark. Only light."),

    FRECKLES(Part.SKIN, PowerRarity.COMMON, "Freckles", "The sun signed its work."),
    BEAUTY_MARK(Part.SKIN, PowerRarity.COMMON, "Beauty mark", "One dot, in just the right place."),
    PATCHWORK(Part.SKIN, PowerRarity.RARE, "Vitiligo", "Light patches, like clouds on a map."),
    ALBINISM(Part.SKIN, PowerRarity.EPIC, "Albinism", "White hair, pale skin and light eyes."),
    MOONMARK(Part.SKIN, PowerRarity.UNIQUE, "Moon mark", "A crescent on the brow that shines at night."),
    CONSTELLATION(Part.SKIN, PowerRarity.LEGENDARY, "Constellation", "Small stars across the cheeks and arms. They glow."),
    GILDED(Part.SKIN, PowerRarity.MYTHIC, "Gilded", "Cracks of warm gold, as if mended by a master."),
    HOLLOW_SKY(Part.SKIN, PowerRarity.TRANSCENDENT, "Hollow sky", "From the fingers up, skin turns into the night sky.");

    public enum Part { HAIR, EYES, SKIN;
        /** In the order of the numbers a character keeps: 0 is none. Add new ones at the end of their part only. */
        public final List<Gene> all = new ArrayList<>(); }
    public final Part part; public final PowerRarity rarity; public final String title, about;
    private int number;
    Gene(Part part, PowerRarity rarity, String title, String about) { this.part = part; this.rarity = rarity; this.title = title; this.about = about; }
    static { for (var g : values()) { g.part.all.add(g); g.number = g.part.all.size(); } }

    // A character's genes in one number: five bits for each part, the colour of a second eye, and which parts are hidden.
    private static final int WIDE = 5, EYE = 15, HIDE = 18;
    public static Gene of(int genes, Part part) { int n = genes >> part.ordinal() * WIDE & 31; return n == 0 || n > part.all.size() ? null : part.all.get(n - 1); }
    /** The same, but nothing if its owner hides it. */
    public static Gene seen(int genes, Part part) { return hidden(genes, part) ? null : of(genes, part); }
    public static int with(int genes, Part part, Gene g) { return genes & ~(31 << part.ordinal() * WIDE) | (g == null ? 0 : g.number << part.ordinal() * WIDE); }
    public static boolean hidden(int genes, Part part) { return (genes >> HIDE + part.ordinal() & 1) != 0; }
    public static int hide(int genes, int parts) { return genes & ~(7 << HIDE) | (parts & 7) << HIDE; }
    public static int hides(int genes) { return genes >> HIDE & 7; }
    /** How the other eye differs, for two-coloured eyes. Always another colour than the chosen one. */
    public static int otherEye(int genes, int eye) { int n = eternia.folk.Look.EYES.length; return (eye + 1 + (genes >> EYE & 7) % (n - 1)) % n; }

    /** Chances for each part, in tenths of a percent. What is left is nothing at all. */
    private static int chance(PowerRarity r) { return switch (r) { case COMMON -> 150; case RARE -> 180; case EPIC -> 80; case UNIQUE -> 40; case LEGENDARY -> 20; case MYTHIC -> 8; case TRANSCENDENT -> 2; }; }
    public static String odds() { var b = new ArrayList<String>(); for (var r : PowerRarity.values()) { int c = chance(r); b.add(r.label() + " " + (c % 10 == 0 ? c / 10 : c / 10 + "." + c % 10) + "%"); } return String.join(", ", b); }
    static Gene roll(RandomSource r, Part part) {
        int n = r.nextInt(1000);
        for (var rarity : PowerRarity.values()) {
            if ((n -= chance(rarity)) >= 0) continue;
            var of = part.all.stream().filter(g -> g.rarity == rarity).toList();
            return of.isEmpty() ? null : of.get(r.nextInt(of.size()));
        }
        return null;
    }
    public static int roll(RandomSource r) {
        int genes = r.nextInt(8) << EYE;
        for (var part : Part.values()) genes = with(genes, part, roll(r, part));
        return genes;
    }
    /** A child: every part comes from one of the parents two times in three if they have something there, or is rolled anew. Hidden genes are handed down too. */
    public static int child(int a, int b, RandomSource r) {
        int genes = (r.nextBoolean() ? a : b) & 7 << EYE;
        for (var part : Part.values()) {
            Gene x = of(a, part), y = of(b, part), own = x == null ? y : y == null || r.nextBoolean() ? x : y;
            genes = with(genes, part, own != null && r.nextInt(3) > 0 ? own : roll(r, part));
        }
        return genes;
    }
    public static List<Gene> list(int genes) { var out = new ArrayList<Gene>(); for (var part : Part.values()) if (of(genes, part) != null) out.add(of(genes, part)); return out; }
}
