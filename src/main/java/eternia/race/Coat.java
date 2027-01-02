package eternia.race;

import eternia.artisans.PlayerPoints;
import java.util.List;
import java.util.Map;
import net.minecraft.server.level.ServerPlayer;

/**
 * What somebody can choose at the mirror about the parts their own birth gives them: the coat (fur, feathers or the
 * shade of the scales) and the shape of ears, horns or fins. A choice is only ever a place in the list of their own
 * birth, so nobody can ask for the ears of another animal (GOD/Noxys, 2 Jan 2027: "a dog beastman equipping rabbit ears
 * or something makes no sense to me"). The first of each list is how they are born. A birth without an entry has no choice.
 *
 * In {@link RaceLook#STYLE}: bits 2-3 are the shape, bits 5-8 the coat.
 */
public record Coat(String coat, List<Shade> coats, String part, List<String> shapes) {
    /** Name, animal texture (or "" for the sheet the parts already have) and the colour laid over it. */
    public record Shade(String name, String sheet, int tint) {}
    public static final int SHAPE = 2, COAT = 5, SHAPES = 3 << SHAPE, COATS = 15 << COAT, DEMON = 16;
    private static final Coat NONE = new Coat("", List.of(), "", List.of());
    private static final List<String> EARS = List.of("Upright", "Large", "Folded"), LENGTH = List.of("Normal", "Long", "Short");

    private static Shade s(String name, String sheet) { return new Shade(name, sheet, -1); }
    private static Shade s(String name, String sheet, int tint) { return new Shade(name, sheet, 0xff000000 | tint); }
    private static final List<Shade> WOLVES = List.of(s("Ashen", "wolf/wolf_ashen"), s("Pale", "wolf/wolf"), s("Black", "wolf/wolf_black"), s("Chestnut", "wolf/wolf_chestnut"), s("Rusty", "wolf/wolf_rusty"),
        s("Snowy", "wolf/wolf_snowy"), s("Spotted", "wolf/wolf_spotted"), s("Striped", "wolf/wolf_striped"), s("Woods", "wolf/wolf_woods"));
    private static final List<Shade> SCALES = List.of(s("Natural", ""), s("Dusky", "", 0xb0b0bc), s("Night", "", 0x72728a), s("Sunlit", "", 0xffd2a0), s("Frosted", "", 0xb4dcff));

    private static final Map<String, Coat> ALL = Map.ofEntries(
        Map.entry("lycan", new Coat("Your fur at night", WOLVES, "", List.of())),
        Map.entry("beast:werewolf", new Coat("Your fur", WOLVES, "Your ears", EARS)),
        Map.entry("beast:catfolk", new Coat("Your fur", List.of(s("Ginger", "cat/cat_red"), s("Tabby", "cat/cat_tabby"), s("Black", "cat/cat_all_black"), s("White", "cat/cat_white"), s("Siamese", "cat/cat_siamese"),
            s("Calico", "cat/cat_calico"), s("Grey", "cat/cat_british_shorthair"), s("Ragdoll", "cat/cat_ragdoll"), s("Jellie", "cat/cat_jellie")), "Your ears", EARS)),
        Map.entry("beast:foxfolk", new Coat("Your fur", List.of(s("Red", "fox/fox"), s("Snow", "fox/fox_snow"), s("Dusk", "fox/fox", 0xa08482), s("Silver", "fox/fox_snow", 0x8e94a0)), "Your ears", EARS)),
        Map.entry("beast:rabbitfolk", new Coat("Your fur", List.of(s("White", "rabbit/rabbit_white"), s("Brown", "rabbit/rabbit_brown"), s("Black", "rabbit/rabbit_black"), s("Gold", "rabbit/rabbit_gold"),
            s("Salt", "rabbit/rabbit_salt"), s("Splotched", "rabbit/rabbit_white_splotched")), "Your ears", List.of("Upright", "Hanging", "One down"))),
        Map.entry("beast:bearfolk", new Coat("Your fur", List.of(s("Brown", "bear/polarbear", 0x8a6242), s("Black", "bear/polarbear", 0x4a4240), s("Cinnamon", "bear/polarbear", 0xb87848), s("Golden", "bear/polarbear", 0xd8b074),
            s("Polar", "bear/polarbear")), "Your ears", List.of("Round", "Large", "Small"))),
        Map.entry("beast:hawkfolk", new Coat("Your feathers", List.of(s("Tawny", "cow/cow_cold", 0xf0d8b8), s("Magpie", "cow/cow_temperate"), s("Dove", "cow/mooshroom_brown"), s("Scarlet", "cow/mooshroom_red", 0xe8b8b0),
            s("Raven", "cow/cow_temperate", 0x6c6c80)), "Your head feathers", LENGTH)),
        Map.entry("beast:minotaur", new Coat("Your hide", List.of(s("Red", "cow/cow_warm"), s("Umber", "cow/cow_warm", 0xa89a90), s("Dark", "cow/cow_warm", 0x74707a)), "Your horns", LENGTH)),
        Map.entry("beast:merfolk", new Coat("Your scales", List.of(s("Teal", "dolphin/dolphin", 0x6fd8d0), s("Deep blue", "dolphin/dolphin", 0x6c94e0), s("Coral", "dolphin/dolphin", 0xff9a88), s("Violet", "dolphin/dolphin", 0xb890e8),
            s("Kelp", "dolphin/dolphin", 0x8cc470), s("Pearl", "dolphin/dolphin")), "Your fins", LENGTH)),
        Map.entry("dragon", new Coat("The shade of your scales", SCALES, "Your horns", LENGTH)),
        Map.entry("dragon:serpent", new Coat("The shade of your scales", SCALES, "Your fins", LENGTH)),
        Map.entry("dragon:lung", new Coat("The shade of your scales", SCALES, "Your antlers", LENGTH)),
        Map.entry("dragon:faerie", new Coat("The shade of your scales", SCALES, "Your feelers", LENGTH)),
        Map.entry("dragon:basilisk", new Coat("The shade of your scales", SCALES, "Your crown", LENGTH)),
        Map.entry("dragon:kobold", new Coat("The shade of your scales", SCALES, "", List.of())),   // a hide with a crest, no horns
        Map.entry("demon", new Coat("", List.of(), "Your horns", List.of("None", "Curved", "Swept"))));

    /** The choices of a race as the client knows it ("beast:0:catfolk", "dragon:1:drake", "demon:3:greed", "elf"). */
    public static Coat of(String race) {
        String base = Lineage.base(race); String[] w = race.split(":");
        var own = w.length > 2 && !base.equals("demon") ? ALL.get(base + ":" + w[2]) : null;
        return own != null ? own : ALL.getOrDefault(base, NONE);
    }
    private static String race(ServerPlayer p) {
        String r = Physiology.race(p); var b = BeastKind.of(p);
        return b != null ? b.shown() : r.equals("dragon") ? "dragon:0:" + DragonKind.of(p).id() : r;
    }
    public static Coat of(ServerPlayer p) { return of(race(p)); }

    /** The coat of a Beastkind birth by its number; the one they are born with if there is no such coat. */
    public static Shade shade(String race, int style) { var c = of(race); int i = coat(style); return c.coats.isEmpty() ? new Shade("", "", -1) : c.coats.get(i < c.coats.size() ? i : 0); }
    public static int shape(int style) { return (style & SHAPES) >> SHAPE; }
    public static int coat(int style) { return (style & COATS) >> COAT; }
    /** Whether everything this style asks for is in these lists. */
    boolean allows(int style) { return (shape(style) == 0 || shape(style) < shapes.size()) && (coat(style) == 0 || coat(style) < coats.size()); }

    // ---- saved with the birth it was chosen for, so a new birth starts as it is born ----
    static void save(ServerPlayer p, int style) {
        var j = PlayerPoints.journal(p);
        j.putInt("appearance", style); j.putString("appearanceOf", race(p));
        PlayerPoints.save(p);
    }
    static int saved(ServerPlayer p) {
        var j = PlayerPoints.journal(p); int s = j.getIntOr("appearance", 0);
        return j.getStringOr("appearanceOf", "").equals(race(p)) && of(p).allows(s) ? s : s & 3;
    }

    /**
     * What is left of animal parts from elsewhere (1 ears, 2 and 4 tails, as Gribble's bottles give them) on this body:
     * nobody grows those of a second animal, and whoever has long ears already gets no more of them.
     */
    public static int keeps(ServerPlayer p, int parts) {
        if (Lycan.out(p) || p.getData(DragonLook.TYPE).stage() >= DragonLook.HIDE) return 0;
        return switch (Physiology.race(p)) { case "dragon", "demon", "beast", "lizardfolk" -> 0; case "elf", "vampire" -> parts & ~1; default -> parts; };
    }
}
