package eternia.city.harth;

import eternia.city.town.Plan;
import eternia.city.town.Town;
import eternia.city.town.Townsfolk;
import net.minecraft.core.Holder;
import net.minecraft.tags.BiomeTags;
import net.minecraft.world.level.biome.Biome;

/** Harth, the Free Charter of the Crossroads: rolling woodland away from the sea. It stands as high as the land there does. */
public final class Harth extends Town {
    /** The middle height of the drawing: its lanes climb and fall by three blocks round this. */
    private static final int MEAN = 3;
    public Harth() { super("harth", "Harth"); }
    @Override public Plan plan() { return HarthPlan.get(); }
    @Override protected int water() { return HarthPlan.WATER; }
    @Override protected String about() { return "The crossroads in the forest."; }
    @Override protected String seeks() { return "gentle hills in a forest"; }
    @Override protected String news() { return "Three roads meet somewhere in the woods, and nobody locks any of them: there is a city there,"; }
    @Override protected String landing(String from) { return "wagons"; }
    @Override protected String welcome() { return "**Welcome to Harth**, the Free Charter of the Crossroads! **Exchange and market:** where the three roads meet. **Wagons, wheels and saddles:** west, over the bridge. **Inn, Guild and beds:** south-east. **Clinic:** south of the market. **Timber:** north-west. **Joiners and smithy:** north-east."; }

    @Override protected boolean mild(Holder<Biome> biome, float warmth) { return warmth >= .2f && (biome.is(BiomeTags.IS_FOREST) || biome.is(BiomeTags.IS_TAIGA)); }
    /** The land is read first and the city set at its middle height; then it is compared with the hills of the drawing, in all four turns. */
    @Override protected double cost(Search s, int x, int z, double give, long until) {
        var c = plan().c; int half = Search.HALF, side = 2 * half + 1; double all = 0; int low = 999, high = 0; int[] land = new int[side * side], sorted = new int[side * side];
        for (int i = 0; i < side * side; i++) {
            int k = i * 23 % 49; var q = s.height(x + (k % 7 - half) * Search.STEP, z + (k / 7 - half) * Search.STEP, until); if (q == null) return Double.NaN;
            int h = (int) (q % 1000); land[k] = sorted[i] = h; low = Math.min(low, h); high = Math.max(high, h);
            all += (q >= 1000 ? 4 : 0) + (h < s.sea ? 7 : 0);
            if (all >= give || high - low > 60) return Double.MAX_VALUE;
        }
        java.util.Arrays.sort(sorted);
        s.floor = Math.clamp(sorted[sorted.length / 2] - MEAN, s.sea + 4, s.sea + 70);
        double[] turns = new double[4]; int least = 0;
        for (int turn = 0; turn < 4; turn++) {
            for (int k = 0; k < land.length; k++) {
                int a = (k % 7 - half) * Search.STEP, b = (k / 7 - half) * Search.STEP;
                int px = switch (turn) { case 1 -> b; case 2 -> -a; case 3 -> -b; default -> a; }, pz = switch (turn) { case 1 -> -a; case 2 -> -b; case 3 -> a; default -> b; };
                int d = land[k] - s.floor - c.ground(Math.clamp(px, Plan.MIN, Plan.MAX), Math.clamp(pz, Plan.MIN, Plan.MAX));
                turns[turn] += Math.max(0, Math.abs(d) - 3) * (d > 10 ? 1.6 : .8);
            }
            if (turns[turn] < turns[least]) least = turn;
        }
        s.turned = least;
        return all + turns[least];
    }

    @Override protected void people(Townsfolk.Book b) {
        b.homes(new String[] {"resident", "porter", "farmer", "resident", "forester", "porter", "gardener", "resident", "farmer", "resident"}, (role, n) -> job(b, role, n));
        // The round hall and the Bound Stones: everyone at a place of their own, none of them higher.
        b.named("mira", b.in("exchange")); b.named("anwen", b.in("court")); b.named("merric", b.beside("court", -3, 0)); b.named("yara", b.beside("court", 3, 0));
        for (String[] w : new String[][] {{"bracken", "depot0"}, {"lena", "carriers"}, {"rook", "coppice"}, {"rennet", "watch"}, {"quillt", "freehands"}, {"alder", "wheelwright"}, {"emere", "registry"}, {"raddock", "inn"}, {"cenn", "courier"},
            {"mara", "washhouse"}, {"brinak", "wayhouse"}, {"hob", "wagons"}, {"sanna", "guild"}, {"ivy", "clinic"}, {"corl", "bank"}}) b.named(w[0], b.in(w[1]));
        b.named("nila", plan().fields.get(0), b.in("home6")); b.named("vellin", b.door("freehands"), b.in("home0")); b.named("preed", b.in("stall0"), b.in("home11")); b.named("joren", b.door("apiary"), b.in("home11"));
        b.desks("smithy", "smith", "books", "bookseller", "tailor", "tailor", "school", "teacher", "saddler", "saddler", "joiner", "joiner", "sawmill", "sawyer", "charcoal", "charburner", "lampmaker", "lampmaker", "bakery", "baker", "preserves", "preserver",
            "greengrocer", "greengrocer", "tavern", "cook", "weigh", "weigher", "roadstore", "mason", "depot1", "merchant", "depot2", "porter",
            "stall1", "forester", "stall2", "tailor", "stall3", "baker", "stall4", "beekeeper", "stall5", "merchant");
        b.one("clinic2", "apothecary", b.beside("clinic", 2, 0)); b.one("singer", "storyteller", b.door("tavern"));
        for (int i = 0; i < plan().posts.size(); i++) b.one("post" + i, "guard", plan().posts.get(i));
        for (int i = 0; i < 3; i++) b.one("patrol" + i, "guard", b.door("plaza"));
    }
    private int[] job(Townsfolk.Book b, String role, int n) {
        var plan = plan();
        String[] shops = {"market", "washhouse", "bakery", "registry", "books", "greengrocer", "tavern", "stall2", "joiner", "stall4"}, loads = {"depot0", "depot1", "weigh", "depot2", "carriers", "sawmill", "roadstore", "wagons"};
        return switch (role) {
            case "farmer" -> plan.fields.get(1 + n * 7 % (plan.fields.size() - 1));
            case "gardener" -> plan.greens.get(n % plan.greens.size());
            case "forester" -> b.door(new String[] {"coppice", "sawmill", "charcoal", "orchard"}[n / 10 % 4]);
            case "porter" -> b.door(loads[n % loads.length]);
            default -> b.door(shops[n % shops.length]);
        };
    }
    @Override protected int[] spot(String kind, int n) {
        var at = plan().places;
        return switch (kind) {
            case "market" -> Townsfolk.around(at.get("market").door(), n, 5);
            case "inn" -> Townsfolk.around(at.get(new String[] {"inn", "wayhouse", "tavern"}[n % 3]).in(), n, 2);
            case "theatre" -> Townsfolk.around(at.get("tavern").door(), n, 3);
            case "plaza" -> n % 2 == 0 ? Townsfolk.around(at.get("plaza").door(), n, 4) : plan().greens.get(n % plan().greens.size());   // under the round roof, or on the grass
            case "exchange", "registry", "freehands", "clinic", "guild", "bank", "smithy", "wagons", "wayhouse", "court", "courier", "saddler", "sawmill", "wheelwright", "joiner", "roadstore" -> at.get(kind).in();
            default -> null;
        };
    }
}
