package eternia.city.ordel;

import eternia.city.town.Plan;
import eternia.city.town.Town;
import eternia.city.town.Townsfolk;
import net.minecraft.core.Holder;
import net.minecraft.tags.BiomeTags;
import net.minecraft.world.level.biome.Biome;

/** Ordel, the city of the Two Banks: flat, mild land near the height of the sea, best with water north and south of it. */
public final class Ordel extends Town {
    public Ordel() { super("ordel", "Ordel"); }
    @Override public Plan plan() { return OrdelPlan.get(); }
    @Override protected int water() { return OrdelPlan.WATER; }
    @Override protected String about() { return "The river city."; }
    @Override protected String seeks() { return "a river in flat land"; }
    @Override protected String news() { return "Word comes up the river: there is a second city,"; }
    @Override protected String landing(String from) { return from.equals("thessa") ? "quay" : "wagons"; }
    @Override protected String welcome() { return "**Welcome to Ordel**, the city of the Two Banks! **Clinic:** north-east. **Market and Commons Hall:** west of the bridge. **Inn and wagons to Veyr:** east of it. **Mill:** north. **Boats and fish:** south."; }

    @Override protected boolean mild(Holder<Biome> biome, float warmth) { return warmth >= .3f && warmth <= 1.3f && !biome.is(BiomeTags.IS_JUNGLE) && !biome.is(BiomeTags.IS_DEEP_OCEAN) && !biome.is(BiomeTags.IS_BADLANDS); }
    @Override protected double cost(Search s, int x, int z, double give, long until) {
        double all = 0; int half = Search.HALF, side = 2 * half + 1;
        for (int i = 0; i < side * side; i++) {
            int k = i * 23 % 49, a = k % 7 - half, b = k / 7 - half;   // here and there first, to give up early
            var q = s.height(x + a * Search.STEP, z + b * Search.STEP, until); if (q == null) return Double.NaN;
            double h = q % 1000, d = h - s.sea - 3;
            all += (h == q ? 0 : 14) + (d < -3 ? (Math.abs(a) <= 1 ? .4 : 1.6) + (-3 - d) * (Math.abs(a) <= 1 ? .15 : .7) : Math.max(0, Math.abs(d) - 3) * (d > 12 ? 1.8 : 1));
            if (all >= give) return Double.MAX_VALUE;
        }
        // Water for the river to come from and go to.
        for (int way : new int[] {-1, 1}) {
            boolean water = false;
            for (int a = -2; a <= 2; a++) for (int b = 4; b <= 7; b++) { var q = s.height(x + a * Search.STEP, z + way * b * Search.STEP, until); if (q == null) return Double.NaN; water |= q % 1000 < s.sea - 1; }
            if (!water) all += 12;
        }
        return all;
    }

    @Override protected void people(Townsfolk.Book b) {
        b.homes(new String[] {"resident", "farmer", "porter", "resident", "farmer", "sailor", "gardener", "resident", "farmer", "resident"}, (role, n) -> job(b, role, n));
        // The Commons: the steward, the clerk, the examiner and the magistrate, each at their own table.
        b.named("damar", b.beside("commons", 0, 2)); b.named("edrin", b.in("registry")); b.named("rovan", b.in("treasury")); b.named("kess", b.beside("commons", 0, -4)); b.named("aven", b.beside("washhouse", 0, -4));
        for (String[] w : new String[][] {{"tavia", "waterwrights"}, {"del", "carriers"}, {"jassa", "seedhouse"}, {"brin", "mill"}, {"rysa", "reserve"}, {"halla", "kitchen"}, {"vesna", "clinic"}, {"meret", "college"},
            {"silas", "dispensary"}, {"cale", "laboratory"}, {"nell", "mutual"}, {"olla", "bakery"}, {"leth", "fish1"}, {"una", "inn"}, {"fenrik", "guild"}, {"bren", "watch"}}) b.named(w[0], b.in(w[1]));
        b.named("ternwick", b.door("stage"), b.in("home20"));
        // Behind the other counters.
        b.desks("bank", "banker", "smithy", "smith", "wagons", "wagoner", "books", "bookseller", "tailor", "tailor", "kiln", "potter", "school", "teacher", "wheelwright", "wheelwright", "boathouse", "boatwright", "ward", "healer",
            "weigh", "weigher", "fish0", "fishmonger", "fish2", "fishmonger", "granary", "porter", "warehouse0", "porter", "warehouse1", "porter",
            "stall0", "greengrocer", "stall1", "fishmonger", "stall2", "baker", "stall3", "tailor", "stall4", "apothecary", "stall5", "dairymaid", "stall6", "potter");
        for (int i = 0; i < plan().posts.size(); i++) b.one("post" + i, "guard", plan().posts.get(i));
        for (int i = 0; i < 3; i++) b.one("patrol" + i, "guard", b.door("crossing"));
    }
    private int[] job(Townsfolk.Book b, String role, int n) {
        var plan = plan();
        String[] shops = {"market", "bakery", "washhouse", "mutual", "books", "carriers", "stall3", "seedhouse", "wheelwright"}, loads = {"carriers", "granary", "weigh", "warehouse0", "warehouse1", "mill"};
        return switch (role) {
            case "farmer" -> plan.fields.get(n * 7 % plan.fields.size());
            case "gardener" -> n % 3 == 0 ? b.door("ward") : n % 3 == 1 ? b.door("clinic") : plan.greens.get(n % plan.greens.size());
            case "sailor" -> switch (n / 10 % 4) { case 0 -> b.door("boathouse"); case 1 -> b.in("quay"); case 2 -> b.door("fish0"); default -> b.door("weigh"); };
            case "porter" -> b.door(loads[n % loads.length]);
            default -> b.door(shops[n % shops.length]);
        };
    }
    @Override protected int[] spot(String kind, int n) {
        var at = plan().places;
        return switch (kind) {
            case "market" -> Townsfolk.around(at.get("market").door(), n, 6);
            case "inn" -> Townsfolk.around(at.get(n % 3 == 0 ? "kitchen" : "inn").in(), n, 3);
            case "theatre" -> Townsfolk.around(at.get("stage").door(), n, 3);
            case "plaza" -> Townsfolk.around(n % 2 == 0 ? at.get("crossing").door() : new int[] {-34, 68}, n, 2);   // over the river, or by the boats
            case "smithy", "commons", "clinic", "guild", "bank", "dispensary", "kitchen", "seedhouse", "mill", "quay", "wagons" -> at.get(kind).in();
            case "mason" -> at.get("mutual").in();
            case "barge" -> at.get("carriers").in();
            default -> null;
        };
    }
}
