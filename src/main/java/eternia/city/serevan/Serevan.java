package eternia.city.serevan;

import eternia.city.town.Plan;
import eternia.city.town.Town;
import eternia.city.town.Townsfolk;
import java.util.Arrays;
import net.minecraft.core.Holder;
import net.minecraft.tags.BiomeTags;
import net.minecraft.world.level.biome.Biome;

/** Serevan, the Council of the Held Pass: high, cold country, turned so that its two shoulders and its long slope meet hills that are there already. */
public final class Serevan extends Town {
    /** How far the land may differ from the drawing before it counts. */
    private static final int SLACK = 7;
    public Serevan() { super("serevan", "Serevan"); }
    @Override public Plan plan() { return SerevanPlan.get(); }
    @Override protected int water() { return 0; }
    @Override protected String about() { return "The lit window in the mountain pass."; }
    @Override protected String seeks() { return "a cold slope between high hills"; }
    @Override protected String news() { return "Somebody left a light on in the mountains. Under it is an old wall, and behind the wall a city:"; }
    @Override protected String landing(String from) { return "wagons"; }
    @Override protected String welcome() { return "**Welcome to Serevan**, the city of the Held Pass! **Fire, council and market:** Refuge Court, in the middle. **Wagons, inn and smith:** down the hill. **Guild and greens:** east. **Healer and free beds:** the Old Barracks, west. **The wall:** up the hill, and the steps are open to everyone."; }

    @Override protected boolean mild(Holder<Biome> biome, float warmth) {
        return !biome.is(BiomeTags.IS_OCEAN) && !biome.is(BiomeTags.IS_RIVER) && !biome.is(BiomeTags.IS_BEACH) && (warmth <= .3f || biome.is(BiomeTags.IS_MOUNTAIN) || biome.is(BiomeTags.IS_HILL) || biome.is(BiomeTags.IS_TAIGA));
    }
    /** Reads the land on a wide grid, lays the drawing over it in all four turns and takes the height where most of it fits. */
    @Override protected double cost(Search s, int x, int z, double give, long until) {
        var c = plan().c; int half = Search.HALF, side = 2 * half + 1, all = side * side; double[] land = new double[all]; int[][] at = new int[all][]; double bad = 0;
        for (int i = 0; i < all; i++) {
            int k = i * 23 % all, a = (k % side - half) * Search.STEP, b = (k / side - half) * Search.STEP;
            var q = s.height(x + a, z + b, until); if (q == null) return Double.NaN;
            double h = q % 1000; land[i] = h; at[i] = new int[] {a, b};
            bad += (q >= 1000 ? 3 : 0) + (h < s.sea ? 9 : 0);
            if (bad >= give) return Double.MAX_VALUE;
        }
        double best = Double.MAX_VALUE;
        for (int turn = 0; turn < 4; turn++) {
            double[] off = new double[all];
            for (int i = 0; i < all; i++) {
                int a = at[i][0], b = at[i][1], px = switch (turn) { case 1 -> b; case 2 -> -a; case 3 -> -b; default -> a; }, pz = switch (turn) { case 1 -> -a; case 2 -> -b; case 3 -> a; default -> b; };
                off[i] = land[i] - c.ground(Math.clamp(px, Plan.MIN, Plan.MAX), Math.clamp(pz, Plan.MIN, Plan.MAX));
            }
            var sorted = off.clone(); Arrays.sort(sorted);
            int floor = (int) Math.round(Math.clamp(sorted[all / 2], s.sea + 6, s.sea + 110)); double cost = bad;
            for (double o : off) cost += Math.max(0, Math.abs(o - floor) - SLACK) * .3;
            cost += Math.max(0, s.sea + 24 - floor) * .6;   // rather high up than by the shore
            if (cost < best) { best = cost; s.turned = turn; s.floor = floor; }
        }
        return best;
    }

    @Override protected void people(Townsfolk.Book b) {
        b.homes(new String[] {"resident", "porter", "farmer", "resident", "herder", "cook", "resident", "gardener", "porter", "resident"}, (role, n) -> job(b, role, n));
        // Six seats of one height, the Marshal beside them; and three chairs across the court.
        b.named("teren", b.beside("council", 0, 6)); b.named("lira", b.beside("council", 0, -3)); b.named("hella", b.in("council")); b.named("orran_clay", b.beside("council", 0, 3));
        b.named("vessa", b.in("watch")); b.named("soren", b.in("relief")); b.named("brask", b.in("works"));
        b.named("sava", b.in("court")); b.named("perrin", b.beside("court", 0, 2)); b.named("elow", b.beside("court", 0, -2));
        for (String[] w : new String[][] {{"kara", "voice"}, {"hollin", "stores0"}, {"nessa_pike", "clinic"}, {"wera", "school"}, {"edda_flint", "kitchen"}, {"pella_birch", "repair"}, {"irena", "welcome"}, {"dunn", "wagons"}, {"maud", "guild"}, {"osk", "bank"}, {"bettany", "wayhouse"}}) b.named(w[0], b.in(w[1]));
        b.named("darrin", b.door("gate"), b.in("home0")); b.named("kern", b.door("hearth"), b.in("home1")); b.named("kett", b.door("school"), b.in("refuge")); b.named("venn", b.in("greenhouse"));
        b.desks("offices", "official", "maproom", "archivist", "inspection", "weigher", "stores1", "porter", "refuge", "keeper", "washhouse", "resident", "bakery", "baker", "tailor", "tailor", "books", "bookseller", "tavern", "cook", "smithy", "smith", "greengrocer", "greengrocer", "fold", "herder", "beacon", "guard",
            "stall0", "baker", "stall1", "greengrocer", "stall2", "toolwright", "stall3", "merchant", "stall4", "tailor", "stall5", "lampmaker");
        b.one("mender", "mason", b.door("works")); b.one("clinic2", "apothecary", b.beside("clinic", 0, 2)); b.one("singer", "storyteller", b.door("tavern"));
        for (int i = 0; i < plan().posts.size(); i++) b.one("post" + i, "guard", plan().posts.get(i));
        for (int i = 0; i < 3; i++) b.one("patrol" + i, "guard", b.door("plaza"));
    }
    private int[] job(Townsfolk.Book b, String role, int n) {
        var plan = plan();
        String[] shops = {"market", "washhouse", "bakery", "books", "greengrocer", "tavern", "stall1", "tailor", "hearth", "stall3"}, loads = {"stores0", "stores1", "inspection", "wagons", "repair", "kitchen"};
        return switch (role) {
            case "farmer" -> plan.fields.get(new int[] {1, 2, 4, 6, 7}[n % 5]);
            case "herder" -> plan.fields.get(new int[] {0, 3, 5, 8}[n % 4]);
            case "gardener" -> plan.greens.get(n % plan.greens.size());
            case "cook" -> b.door(n % 20 < 10 ? "kitchen" : "refuge");
            case "porter" -> b.door(loads[n % loads.length]);
            default -> b.door(shops[n % shops.length]);
        };
    }
    @Override protected int[] spot(String kind, int n) {
        var at = plan().places;
        return switch (kind) {
            case "market" -> Townsfolk.around(at.get("market").door(), n, 5);
            case "inn" -> Townsfolk.around(at.get(new String[] {"wayhouse", "tavern", "refuge"}[n % 3]).in(), n, 2);
            case "theatre" -> Townsfolk.around(at.get("tavern").door(), n, 3);
            case "plaza" -> n % 3 != 2 ? Townsfolk.around(at.get(n % 2 == 0 ? "plaza" : "hearth").door(), n, 4) : plan().greens.get(n % plan().greens.size());   // by the fire, or among the cairns
            case "council", "court", "welcome", "refuge", "clinic", "guild", "bank", "smithy", "wagons", "wayhouse", "kitchen", "inspection", "greenhouse", "repair", "maproom" -> at.get(kind).in();
            case "works", "gate", "cairns", "highwalk", "hearth" -> at.get(kind).door();
            default -> null;
        };
    }
}
