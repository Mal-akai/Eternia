package eternia.city.thessa;

import eternia.city.town.Plan;
import eternia.city.town.Town;
import eternia.city.town.Townsfolk;
import net.minecraft.core.Holder;
import net.minecraft.tags.BiomeTags;
import net.minecraft.world.level.biome.Biome;

/** Thessa, the Republic of the Open Harbour: a coast with open water in front of it, whichever way it looks. The city is turned to face the sea. */
public final class Thessa extends Town {
    public Thessa() { super("thessa", "Thessa"); }
    @Override public Plan plan() { return ThessaPlan.get(); }
    @Override protected int water() { return ThessaPlan.WATER; }
    @Override protected String about() { return "The harbour city."; }
    @Override protected String seeks() { return "a coast with open water"; }
    @Override protected String news() { return "A sail, a bell, a smell of fish: there is a city by the sea,"; }
    @Override protected String landing(String from) { return "berths"; }
    @Override protected String welcome() { return "**Welcome to Thessa**, the Open Harbour! **Market and ferry:** on the quay. **Exchange, bank and glass:** up the stairs. **Inn and Guild:** east along the road. **Clinic:** at the very top. **Ships:** west. **The light:** on the headland."; }

    @Override protected boolean mild(Holder<Biome> biome, float warmth) { return warmth >= .2f && !biome.is(BiomeTags.IS_JUNGLE) && !biome.is(BiomeTags.IS_BADLANDS); }
    /** The four ways it could look are compared with the ground as it is, so little has to be cut or filled, and the sea must be sea. */
    @Override protected double cost(Search s, int x, int z, double give, long until) {
        var c = plan().c; int half = Search.HALF, side = 2 * half + 1; double[] all = new double[4]; int least = 0;
        for (int i = 0; i < side * side; i++) {
            int k = i * 23 % 49, a = (k % 7 - half) * Search.STEP, b = (k / 7 - half) * Search.STEP;
            var q = s.height(x + a, z + b, until); if (q == null) return Double.NaN;
            double h = q % 1000 - s.sea; boolean wild = h + s.sea != q;
            for (int turn = 0; turn < 4; turn++) {
                int px = switch (turn) { case 1 -> b; case 2 -> -a; case 3 -> -b; default -> a; }, pz = switch (turn) { case 1 -> -a; case 2 -> -b; case 3 -> a; default -> b; };
                boolean out = pz > 111; int g = c.ground(Math.clamp(px, Plan.MIN, Plan.MAX), Math.clamp(pz, Plan.MIN, Plan.MAX)) - water();
                if (out || g < 0) all[turn] += h < -2 ? 0 : (out ? 5 : 2) + Math.max(0, h) * .4;   // where the plan has sea, and in front of it
                else all[turn] += (wild && h >= 0 ? 14 : 0) + (h < 0 ? 1.2 + Math.min(12, -h) * .25 : Math.max(0, Math.abs(h - g) - 4) * (h > g + 12 ? 1.4 : .5));
            }
            least = 0; for (int t = 1; t < 4; t++) if (all[t] < all[least]) least = t;
            if (all[least] >= give) return Double.MAX_VALUE;
        }
        // Water that goes on and on, not a pond.
        double best = Double.MAX_VALUE;
        for (int turn = 0; turn < 4; turn++) {
            if (all[turn] >= Math.min(give, best)) continue;
            for (int far = 160; far <= 400; far += 80) for (int i = -1; i <= 1; i++) {
                int a = i * 80, wx = switch (turn) { case 1 -> -far; case 2 -> -a; case 3 -> far; default -> a; }, wz = switch (turn) { case 1 -> a; case 2 -> -far; case 3 -> -a; default -> far; };
                var q = s.height(x + wx, z + wz, until); if (q == null) return Double.NaN;
                if (q % 1000 >= s.sea - 2) all[turn] += far < 250 ? 6 : 3;
            }
            if (all[turn] < best) { best = all[turn]; s.turned = turn; }
        }
        return best;
    }

    @Override protected void people(Townsfolk.Book b) {
        b.homes(new String[] {"resident", "sailor", "porter", "resident", "sailor", "porter", "gardener", "resident", "sailor", "resident"}, (role, n) -> job(b, role, n));
        for (String[] w : new String[][] {{"selwyn", "factor"}, {"marda", "accounts"}, {"tovin", "registry"}, {"tessa", "contracts"}, {"erol", "berths"}, {"dyra", "weigh"}, {"finn", "shipyard"}, {"sena", "sailloft"}, {"issen", "glassworks"}, {"vett", "pottery"}, {"rielle", "wards"},
            {"whinn", "highstore"}, {"perri", "stall2"}, {"ashen", "bakery"}, {"orran", "bank"}, {"elsi", "inn"}, {"lio", "guild"}, {"rusk", "watch"}, {"tavi", "lamps"}, {"kora", "weather"}}) b.named(w[0], b.in(w[1]));
        b.named("nera", new int[] {-12, 7}); b.named("calder", b.in("slips")); b.named("wella", b.door("cistern"), b.in("home33"));
        b.desks("clinic", "healer", "school", "teacher", "tavern", "cook", "tailor", "tailor", "books", "bookseller", "smithy", "smith", "chandler", "chandler", "ropewalk", "ropemaker", "cooper", "cooper", "brokers", "broker", "light", "lightkeeper", "court", "mason",
            "stall0", "fishmonger", "stall1", "greengrocer", "stall3", "tailor", "stall4", "potter", "stall5", "fishmonger", "warehouse0", "porter", "warehouse1", "porter", "warehouse2", "porter", "warehouse3", "porter", "warehouse4", "porter");
        b.one("clinic2", "apothecary", b.beside("clinic", 2, 0)); b.one("singer", "storyteller", b.door("tavern"));
        for (int i = 0; i < plan().posts.size(); i++) b.one("post" + i, "guard", plan().posts.get(i));
        for (int i = 0; i < 3; i++) b.one("patrol" + i, "guard", b.door("plaza"));
    }
    private int[] job(Townsfolk.Book b, String role, int n) {
        String[] shops = {"market", "exchange", "washhouse", "bakery", "books", "tavern", "stall3", "terrace", "nets", "glassworks"}, loads = {"warehouse0", "warehouse3", "weigh", "warehouse1", "brokers", "warehouse4", "warehouse2", "highstore"};
        return switch (role) {
            case "gardener" -> plan().fields.get(n * 7 % plan().fields.size());
            case "sailor" -> switch (n / 10 % 6) { case 0 -> new int[] {-39, 40}; case 1 -> new int[] {-7, 45}; case 2 -> new int[] {27, 38}; case 3 -> b.door("slips"); case 4 -> new int[] {58, 40}; default -> new int[] {-7, 28}; };
            case "porter" -> b.door(loads[n % loads.length]);
            default -> b.door(shops[n % shops.length]);
        };
    }
    @Override protected int[] spot(String kind, int n) {
        var at = plan().places;
        return switch (kind) {
            case "market" -> Townsfolk.around(at.get("market").door(), n, 7);
            case "inn" -> n % 3 == 0 ? Townsfolk.around(at.get("tavern").in(), n, 2) : Townsfolk.around(at.get("inn").in(), n, 3);
            case "theatre" -> Townsfolk.around(at.get("tavern").door(), n, 3);
            case "plaza" -> n % 3 == 0 ? Townsfolk.around(at.get("terrace").door(), n, 2) : n % 3 == 1 ? Townsfolk.around(at.get("plaza").door(), n, 4) : new int[] {n % 2 == 0 ? -7 : 27, 24 + n % 24};   // the terrace, the compass, the piers
            case "exchange", "clinic", "guild", "bank", "smithy", "bakery", "shipyard", "glassworks", "highstore", "light", "chandler", "gardens", "court", "brokers" -> at.get(kind).in();
            case "berths", "barge" -> at.get("berths").in();
            default -> null;
        };
    }
}
