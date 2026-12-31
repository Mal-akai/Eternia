package eternia.city.keldran;

import eternia.city.town.Plan;
import eternia.city.town.Town;
import eternia.city.town.Townsfolk;
import java.util.Arrays;
import net.minecraft.core.Holder;
import net.minecraft.tags.BiomeTags;
import net.minecraft.world.level.biome.Biome;

/** Keldran, the forge city: a bowl in the hills, open to one side. It takes its height from the land instead of the sea, and is turned so that its ridge lies where the hill is. */
public final class Keldran extends Town {
    public Keldran() { super("keldran", "Keldran"); }
    @Override public Plan plan() { return KeldranPlan.get(); }
    @Override protected int water() { return KeldranPlan.WATER; }
    @Override protected String about() { return "The forge city in the hills."; }
    @Override protected String seeks() { return "a mild hillside"; }
    @Override protected String news() { return "Hammers ring and smoke climbs over the hills: there is a forge city,"; }
    @Override protected String landing(String from) { return "wagons"; }
    @Override protected String welcome() { return "**Welcome to Keldran**, the city of the Common Anvil! **Guild, bank and kitchen:** on the square. **Assembly Forge:** the big chimney. **Homes and clinic:** west, up the stairs. **Smiths and workshops:** east. **Mine:** at the top. **Inn and wagons to Veyr:** south."; }

    /** Not too cold for the stream, and with rain for the fields. */
    @Override protected boolean mild(Holder<Biome> biome, float warmth) {
        return warmth > .15f && warmth <= .85f && !biome.is(BiomeTags.IS_JUNGLE) && !biome.is(BiomeTags.IS_BADLANDS) && !biome.is(BiomeTags.IS_OCEAN) && !biome.is(BiomeTags.IS_BEACH) && !biome.is(BiomeTags.IS_SAVANNA);
    }
    /** How far above the sea its streets lie at least, how high up they may be, and how much the ground may differ before it costs anything. */
    private static final int LOW = 8, HIGH = 150, SLACK = 5;
    /** The land is measured once; then every way of turning the city picks the height that fits it best. */
    @Override protected double cost(Search s, int x, int z, double give, long until) {
        var c = plan().c; int half = Search.HALF, all = 49; double[] land = new double[all]; int[][] at = new int[all][]; double bad = 0;
        for (int i = 0; i < all; i++) {
            int k = i * 23 % all, a = (k % 7 - half) * Search.STEP, b = (k / 7 - half) * Search.STEP;
            var q = s.height(x + a, z + b, until); if (q == null) return Double.NaN;
            double h = q % 1000; land[i] = h; at[i] = new int[] {a, b};
            bad += (h != q ? 14 : 0) + (h < s.sea ? 9 : 0);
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
            int floor = (int) Math.round(Math.clamp(sorted[all / 2], s.sea + LOW, HIGH)); double cost = bad;
            for (double o : off) cost += Math.max(0, Math.abs(o - floor) - SLACK) * .35;
            cost += Math.max(0, s.sea + 20 - floor) * .8;   // rather in the hills than on the plain
            if (cost < best) { best = cost; s.turned = turn; s.floor = floor; }
        }
        return best;
    }

    @Override protected void people(Townsfolk.Book b) {
        b.homes(new String[] {"miner", "resident", "apprentice", "porter", "miner", "resident", "gardener", "resident", "miner", "porter", "resident", "apprentice"}, (role, n) -> job(b, role, n));
        for (String[] w : new String[][] {{"nera_coalwick", "assembly"}, {"torven", "office"}, {"maela", "petitions"}, {"siv", "witness"}, {"kerris", "relief"}, {"brenn", "accounts"}, {"vena", "watch"}, {"kora_fern", "clinic"}, {"derrik", "patterns"}, {"hale", "toolyard"}, {"edda", "carpenter"},
            {"pella", "waterhouse"}, {"oren", "kitchen"}, {"janek", "assay"}, {"bryn", "depot"}, {"leta", "seeds"}, {"fenn", "memorial"}, {"rill", "bramble"}}) b.named(w[0], b.in(w[1]));
        b.named("tilda", b.beside("kitchen", 1, 0), b.in("home3"));
        b.desks("inn", "innkeeper", "axle", "innkeeper", "bank", "banker", "guild", "registrar", "wagons", "wagoner", "smithy", "smith", "rivets", "nailer", "leather", "leatherworker", "grinder", "grinder", "foundry", "founder", "charcoal", "collier", "copper", "coppersmith", "lamps", "lampmaker", "books", "bookseller",
            "mason", "mason", "tailor", "tailor", "greens", "greengrocer", "bakery", "baker", "school", "teacher", "samples", "archivist", "mill", "miller", "wheelwright", "wheelwright", "scales", "weigher", "tools", "smith", "laundry", "resident", "lodging", "innkeeper", "boarding", "innkeeper", "granary", "porter", "racks", "miner",
            "stall0", "greengrocer", "stall1", "baker", "stall2", "nailer", "stall3", "coppersmith", "stall4", "tailor", "stall5", "leatherworker");
        b.one("clinic2", "apothecary", b.beside("clinic", 2, 0)); b.one("patterns2", "finisher", b.beside("patterns", 2, 0)); b.one("carpenter2", "carpenter", b.beside("carpenter", -2, 0)); b.one("assay2", "apprentice", b.beside("assay", 2, 0));
        b.one("stories", "storyteller", b.door("inn"));
        for (int i = 0; i < plan().posts.size(); i++) b.one("post" + i, "guard", plan().posts.get(i));
        for (int i = 0; i < 3; i++) b.one("patrol" + i, "guard", b.door("market"));
    }
    private int[] job(Townsfolk.Book b, String role, int n) {
        int k = n * 5 / 12;   // the trades come round every twelve people
        String[] shops = {"market", "laundry", "greens", "kitchen", "books", "bakery", "clinic", "tailor", "ponds", "relief"}, loads = {"depot", "granary", "foundry", "charcoal", "sheds", "mill"}, pits = {"mine", "sheds", "racks", "timber"}, learn = {"toolyard", "school", "smithy", "carpenter", "patterns", "samples"};
        return switch (role) {
            case "gardener" -> plan().fields.get(n * 7 % plan().fields.size());
            case "miner" -> b.door(pits[k % pits.length]);
            case "porter" -> b.door(loads[k % loads.length]);
            case "apprentice" -> b.door(learn[k % learn.length]);
            default -> b.door(shops[k % shops.length]);
        };
    }
    @Override protected int[] spot(String kind, int n) {
        var at = plan().places;
        return switch (kind) {
            case "market" -> n % 3 == 0 ? Townsfolk.around(at.get("kitchen").in(), n, 2) : Townsfolk.around(at.get("market").door(), n, 8);
            case "inn" -> n % 3 == 0 ? Townsfolk.around(at.get("kitchen").in(), n, 2) : Townsfolk.around(at.get("inn").in(), n, 3);
            case "theatre" -> Townsfolk.around(at.get("inn").door(), n, 3);
            case "plaza" -> n % 3 == 0 ? Townsfolk.around(at.get("lookout").door(), n, 2) : Townsfolk.around(at.get("gate").door(), n, 4);
            case "assembly", "clinic", "kitchen", "guild", "bank", "smithy", "bakery", "mason", "assay", "seeds", "memorial", "wagons", "bramble" -> at.get(kind).in();
            case "mine", "lookout" -> at.get(kind).door();
            default -> null;
        };
    }
}
