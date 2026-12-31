package eternia.city.keldran;

import eternia.city.keldran.Hearth.Style;
import eternia.city.town.Canvas;
import eternia.city.town.Canvas.Frame;
import eternia.city.town.Plan;
import java.util.List;

/**
 * Keldran, the Assembly of the Living Forge, from docs/lore/KELDRAN.md. A bowl in the hills, open to the south: 0, 0 is the
 * Common Anvil on the floor of the valley, and three terraces rise round it, six blocks each. In the west lie the Hearth
 * Terraces, in the east the Working Lanes, in the north the Assembly Forge with Seamward and the mine above it, and behind
 * everything the dark ridge. South of the gate runs the Redbank, and beyond it are the fields and the East Track. How to add
 * to it: docs/KELDRAN.md.
 */
public final class KeldranPlan extends Plan {
    /** The top block of the stream, seen from the square. */
    static final int WATER = -2, BED = -4;
    /** How high a terrace is, how deep, and where the first one begins, to the west and east and to the north. */
    private static final int RISE = 6, DEEP = 20, WIDE = 38, NORTH = 22;
    private static final int N = 0, E = 1, W = 3;
    private int count;
    private static KeldranPlan plan;
    /** Drawn once; kept for the people, who find their way by it. */
    public static synchronized KeldranPlan get() { if (plan == null) plan = new KeldranPlan(); return plan; }

    @Override public boolean wet(int x, int z) { return c.in(x, z) && water[(z - MIN) * SIDE + x - MIN]; }
    private final boolean[] water = new boolean[SIDE * SIDE];
    private void wet(int x, int z, boolean is) { if (c.in(x, z)) water[(z - MIN) * SIDE + x - MIN] = is; }
    @Override public int edge(int x, int z) { return c.ground(x, z); }

    private KeldranPlan() {
        land(); streets();
        square(); assembly(); rows(); seamward(); corners(); redbank(); southBank(); eastTrack(); shaleGarden();
        furniture(); trees(); last();
    }

    // ---- land ----

    private static double soft(double x, double z, int seed) {   // rolling numbers from 0 to 1
        int a = (int) Math.floor(x), b = (int) Math.floor(z); double u = x - a, v = z - b; u = u * u * (3 - 2 * u); v = v * v * (3 - 2 * v);
        double p = Canvas.hash(a + seed, b, 97) / 96.0, q = Canvas.hash(a + 1 + seed, b, 97) / 96.0, r = Canvas.hash(a + seed, b + 1, 97) / 96.0, s = Canvas.hash(a + 1 + seed, b + 1, 97) / 96.0;
        return (p + (q - p) * u) * (1 - v) + (r + (s - r) * u) * v;
    }
    private static int terraces(int z) { return z <= 12 ? 3 : z <= 28 ? 2 : z <= 44 ? 1 : 0; }
    /** How far this spot lies inside the terraces: 1 is the edge of the first one; 0 and less is the floor of the valley. */
    private static int depth(int x, int z) { return Math.max(Math.abs(x) - WIDE, -NORTH - z); }
    /** Whether this belongs to the ground that people made level. */
    private static boolean built(int x, int z) { return z <= 44 && z >= -82 && x >= -98 && x <= 78; }
    private static int height(int x, int z) {
        if (built(x, z)) {
            if (Math.abs(x) <= 21 && z <= -6 && z >= -NORTH) return 2;
            int d = depth(x, z); return d <= 0 ? 0 : Math.min((d - 1) / DEEP + 1, z < -NORTH ? 3 : terraces(z)) * RISE;
        }
        double wave = soft(x / 13.0, z / 13.0, 5) * .7 + soft(x / 5.0, z / 5.0, 9) * .3, h;
        if (z <= 44) {   // the ridge: highest in the north, falling away to both sides
            int west = -98 - x, east = x - 78, north = -82 - z, out = Math.max(west, Math.max(east, north));
            int foot = Math.min(z <= -62 ? 3 : x > 0 ? Math.min(2, terraces(z)) : terraces(z), 3) * RISE;
            double peak = 27 + 19 * Math.exp(-Math.pow((x - 34) / 30.0, 2)) + 13 * Math.exp(-Math.pow((x + 48) / 22.0, 2)), side = 15 + 15 * Math.exp(-Math.pow((z + 40) / 40.0, 2));
            double top = north > 0 ? Math.max(peak, side) : side, fall = z > 0 ? 1 - z / 44.0 * .45 : 1;
            h = Math.min(foot + out * (1.05 + wave * .9) - 1, top * fall * (.72 + wave * .5));
            h = Math.max(h, Math.min(foot, 10) * .6);
            if (z < -104) h -= (-104 - z) * 1.1;
        } else {
            double shore = 86 + 5 * Math.sin(z / 8.0), out = Math.abs(x) - shore;
            h = out <= 0 ? 0 : Math.min(out * (.7 + wave * .7), 6 + 7 * wave + Math.max(0, 70 - z) * .15);
            h = Math.min(h, Math.max(0, x > 0 ? (Math.abs(z - 86) - 5) * 1.3 : 99));                // the pass of the East Track
        }
        return (int) Math.round(Math.max(0, Math.min(46, h)));
    }
    /** The middle of the stream. It comes out of the hill in the west and goes into the hill in the east. */
    private static double stream(int x) { return x > -72 && x < -30 ? 65 : 65 + 1.6 * Math.sin((x + 72) / 10.0); }

    private void land() {
        for (int x = MIN; x <= MAX; x++) for (int z = MIN; z <= MAX; z++) c.ground(x, z, height(x, z));
        for (int x = -99; x <= 99; x++) for (int z = 52; z <= 78; z++) {
            double r = Math.abs(z - stream(x)); int g = c.ground(x, z);
            if (r <= 2.5) { c.ground(x, z, BED); wet(x, z, true); } else if (g > 0 || r < 4) c.ground(x, z, Math.min(g, (int) Math.max(r < 3.5 ? -1 : 0, Math.round((r - 3.5) * 1.8))));
        }
        for (int x = -99; x <= 99; x++) for (int z = 58; z <= 72; z++) if (wet(x, z)) {
            for (int y = BED + 1; y <= WATER; y++) c.set(x, y, z, "water"); int k = Canvas.hash(x, z, 9);
            c.set(x, BED, z, k < 4 ? "gravel" : k < 6 ? "cobbled_deepslate" : k < 8 ? "tuff" : "clay");
            c.set(x, BED - 1, z, "stone"); if (k == 8) c.set(x, BED + 1, z, "seagrass");
        }
        // The spring: water falls out of a cleft in the western shoulder. The Swallow, in the east, takes it back.
        int top = 9;
        for (int x = -104; x <= -100; x++) for (int z = 61; z <= 69; z++) {
            int far = Math.abs(z - (int) Math.round(stream(-99))); boolean cleft = far <= 1 && x >= -102; c.ground(x, z, cleft ? top - 1 : top + 3 + Canvas.hash(x, z, 3) - (far > 3 ? 1 : 0));
            if (cleft) { c.set(x, top - 1, z, "tuff"); c.set(x, top, z, "water"); }
        }
        for (int dz = -1; dz <= 1; dz++) for (int y = WATER + 1; y <= top; y++) c.set(-99, y, (int) Math.round(stream(-99)) + dz, "water[level=8]");
        for (int x = 97; x <= 108; x++) for (int z = 58; z <= 73; z++) {
            double r = Math.abs(z - stream(Math.min(x, 99))); c.ground(x, z, Math.max(c.ground(x, z), 7 + Canvas.hash(x / 2, z / 2, 3) - (int) (r / 3))); wet(x, z, false);
            if (r <= 2.5 && x <= 105) for (int y = BED; y <= 2; y++) c.set(x, y, z, y == BED ? "gravel" : y <= WATER ? "water" : r > 1.8 && y == 2 ? "tuff" : "air");
        }
    }
    /** Stairs: from here on uphill the ground rises by one every {@code run} blocks. */
    private void climb(int x0, int x1, int z, int dx, int dz, int from, int rise, int run) {
        int n = rise * run;
        for (int i = 0; i < n; i++) for (int k = 0; k <= x1 - x0; k++) {
            int x = dz != 0 ? x0 + k : z + dx * i, zz = dz != 0 ? z + dz * i : x0 + k, g = from + i / run + 1;
            c.ground(x, zz, i % run == 0 ? g - 1 : g); pave(x, zz, 0);
            for (int y = Math.min(from, g - 3); y < g; y++) c.set(x, y, zz, Hearth.BASALT);
            if (i % run == 0) { c.set(x, g - 1, zz, Hearth.BASALT); c.set(x, g, zz, "e:basalt_steps[facing=" + (dz < 0 ? "north" : dz > 0 ? "south" : dx > 0 ? "east" : "west") + "]"); }
        }
    }
    @Override protected void pave(int x, int z, int kind) {
        if (!c.in(x, z) || wet(x, z)) return;
        c.street(x, z, true);
        int r = (Canvas.hash(Math.floorDiv(x + Canvas.hash(z, 3, 2), 3), Math.floorDiv(z, 2), 9) + Canvas.hash(x, z, 4)) % 12;
        c.set(x, c.ground(x, z), z, switch (kind) {
            case 0 -> r < 5 ? Hearth.SHALE : r < 8 ? Hearth.BASALT : r < 10 ? "polished_tuff" : "polished_andesite";                // the square and the terraces
            case 1 -> r < 4 ? Hearth.CINDER : r < 7 ? "cobbled_deepslate" : r < 10 ? Hearth.SHALE : "cobblestone";                  // lanes and yards
            case 2 -> r < 5 ? "gravel" : r < 7 ? "coarse_dirt" : r < 10 ? "packed_mud" : "cobblestone";                             // tracks
            default -> r < 8 ? Hearth.HONEY : "spruce_planks";                                                                       // decks
        });
    }
    private void area(int x0, int z0, int x1, int z1, int kind) { for (int x = x0; x <= x1; x++) for (int z = z0; z <= z1; z++) if (!c.street(x, z)) pave(x, z, kind); }

    private void streets() {
        // One street along the edge of every terrace, all the way round.
        for (int x = -98; x <= 78; x++) for (int z = -82; z <= 44; z++) {
            int d = depth(x, z); if (d <= 0 || (d - 1) / DEEP + 1 > (z < -NORTH ? 3 : Math.min(terraces(z), x > 0 ? 2 : 3))) continue;
            int o = (d - 1) % DEEP; if (o >= 1 && o <= 3) pave(x, z, 0);
        }
        area(-26, -5, 26, 19, 0); area(-26, -NORTH, -23, -6, 0); area(23, -NORTH, 26, -6, 0);
        climb(-9, 9, -4, 0, -1, 0, 2, 1); area(-21, -14, 21, -6, 0); climb(-6, 6, -15, 0, -1, 2, 4, 2); area(-21, -15, -7, -15, 0); area(7, -15, 21, -15, 0);
        for (int x = -6; x <= 6; x++) pave(x, -NORTH - 1, 0);
        area(-26, 20, -23, 43, 0); area(23, 20, 26, 43, 0); area(-26, 37, 26, 43, 0); area(-4, 20, 4, 60, 0);
        area(-84, 51, -5, 53, 1); area(5, 51, 62, 53, 1);
        // Where the terraces end, steps lead down to the next one, through the gardens.
        for (int s : new int[] {-1, 1}) { int a = s < 0 ? -42 : 40, b = s < 0 ? -62 : 60; climb(a, a + 2, 50, 0, -1, 0, RISE, 1); climb(b, b + 2, 34, 0, -1, RISE, RISE, 1); area(b, 35, b + 2, 43, 1); area(Math.min(a, b), 41, Math.max(a, b), 43, 1); }
        climb(-82, -80, 18, 0, -1, 2 * RISE, RISE, 1); area(-82, 19, -80, 27, 1); area(-82, 25, -61, 27, 1);
        for (int x : new int[] {-20, 18}) up(N, 1, x);                                              // both sides of the Assembly Forge
        bridge(-4, 4, true); bridge(-46, -44, false); bridge(46, 48, false);
        area(-3, 70, 3, MAX, 0); area(4, 84, MAX, 88, 2); area(-46, 70, -44, 83, 2); area(-80, 84, -4, 86, 2); area(46, 70, 48, 83, 2);
    }
    /** Iron-strapped timber from bank to bank. */
    private void bridge(int x0, int x1, boolean wide) {
        for (int x = x0; x <= x1; x++) for (int z = 60; z <= 70; z++) {
            boolean rim = x == x0 || x == x1, over = wet(x, z);
            c.ground(x, z, 0); wet(x, z, false); c.street(x, z, true); c.set(x, 0, z, rim ? Hearth.STRAP : Canvas.hash(x / 2, z, 5) == 0 ? "spruce_planks" : Hearth.HONEY);
            if (over) c.set(x, -1, z, rim || z % 3 == 0 ? Hearth.BEAM + "[axis=" + (rim ? "z" : "x") + "]" : "air"); else c.set(x, -1, z, Hearth.BASALT);
            if (rim && wide) { c.street(x, z, false); c.set(x, 1, z, z % 5 == 0 ? Hearth.STRAP : "e:iron_railing[facing=" + (x == x0 ? "west" : "east") + "]"); if (z % 5 == 0) c.set(x, 2, z, "e:miners_lamp"); }
        }
        if (!wide) for (int z = 60; z <= 70; z++) for (int x : new int[] {x0 - 1, x1 + 1}) if (wet(x, z)) { c.set(x, 0, z, Hearth.BEAM + "[axis=z]"); c.set(x, 1, z, "spruce_fence"); }
    }
    /** Stairs from the street of this terrace to the next, three wide. */
    private void up(int side, int k, int at) {
        int next = k * DEEP + 1, last = next - 12;
        if (side == N) { climb(at, at + 2, -NORTH - last, 0, -1, k * RISE, RISE, 2); area(at, -NORTH - last + 1, at + 2, -NORTH - last + 5, 0); area(at, -NORTH - next, at + 2, -NORTH - next, 0); return; }
        int s = side == W ? -1 : 1, x = s * (WIDE + last); climb(at, at + 2, x, s, 0, k * RISE, RISE, 2);
        int a = x - s, b = s * (WIDE + last - 5); area(Math.min(a, b), at, Math.max(a, b), at + 2, 0); area(s * (WIDE + next), at, s * (WIDE + next), at + 2, 0);
    }

    // ---- houses in rows ----

    /**
     * Houses side by side along a terrace, all looking down into the valley: "7" is a home seven wide, "9:bakery" a place of its own, "13x12:smithy" one that
     * is twelve deep, "|" stairs to the next terrace, "_2" room for a tree.
     */
    private void row(int side, int k, int at, int floors, String... what) {
        for (int i = 0; i < what.length; i++) {
            if (what[i].equals("|")) { up(side, k, at); at += 3; continue; }
            if (what[i].startsWith("_")) { at += Integer.parseInt(what[i].substring(1)); continue; }
            String[] t = what[i].split(":"); String[] size = t[0].split("x"); int w = Integer.parseInt(size[0]), d = size.length > 1 ? Integer.parseInt(size[1]) : 10, n = count++; String id = t.length > 1 ? t[1] : "";
            int front = k == 0 ? WIDE - 10 : WIDE + (k - 1) * DEEP + 6; if (side == N) front = NORTH + (k - 1) * DEEP + 6;
            var f = side == N ? lot(id.isEmpty() ? "home " + n : id, at, -front - d + 1, 2, w, d) : side == W ? lot(id.isEmpty() ? "home " + n : id, -front - d + 1, at, 1, w, d) : lot(id.isEmpty() ? "home " + n : id, front, at, 3, w, d);
            boolean first = i == 0 || what[i - 1].equals("|") || what[i - 1].startsWith("_"), last = i == what.length - 1 || what[i + 1].equals("|") || what[i + 1].startsWith("_");
            boolean left = side == W ? first : last, right = side == W ? last : first; int m = w / 2;
            if (id.isEmpty()) {
                int up = Math.max(1, floors - (Canvas.hash(at, front, 5) == 1 ? 1 : 0)); var s = Style.of(n);
                Hearth.shell(f, up, s, n % 2 == 0 ? "spruce_planks" : Hearth.HONEY, left, right); Hearth.home(f, up, s, n);
                id = "home" + homes.size(); homes.add(id); place(id, f, m, m, 4);
                if (n % 3 == 0) f.add(1, 2, -1, "e:ceramic_flower_box", 'F'); if (n % 4 == 1) f.add(1, 1, -1, "e:firewood", 'F'); if (n % 5 == 2) f.add(w - 1, 1, -1, "e:cedar_bench", 'F'); if (n % 6 == 3) f.add(w - 1, 1, -1, "e:tool_barrel"); if (n % 5 == 4) f.add(0, 1, -1, "e:boot_rack", 'F');
            } else shop(id, f, left, right);
            yard(f, n);
            at += w;
        }
    }
    /** What lies between the back wall and the rock: wood for the winter, washing, ferns that like the shade. */
    private void yard(Frame f, int n) {
        for (int a = 0; a < f.w; a++) for (int b = f.d; b < f.d + 6; b++) {
            int x = f.x(a, b), z = f.z(a, b); if (c.street(x, z) || c.ground(x, z) != f.base || !c.free(x, f.base + 1, z) || taken(x, z) != null || wet(x, z)) continue;
            int k = Canvas.hash(x, z, 9); boolean foot = b == f.d; c.set(x, f.base, z, k < 3 ? "gravel" : k < 5 ? "coarse_dirt" : k == 5 ? "moss_block" : "grass_block");
            if (foot && k < 4) f.put(a, 1, b, n % 3 == 0 ? "e:firewood" : n % 3 == 1 ? "barrel[facing=up]" : "e:charcoal_heap", 'B', n % 3 == 0);
            else if (!foot && k > 5) c.set(x, f.base + 1, z, new String[] {"fern", "short_grass", "e:garden_hosta"}[k - 6]);
        }
        int b = f.d + 2; if (n % 2 == 0 && f.w > 5 && c.ground(f.x(1, b), f.z(1, b)) == f.base) { for (int a = 2; a < f.w - 2; a++) f.put(a, 2, b, "e:washing_line", 'F'); for (int a : new int[] {1, f.w - 2}) for (int h = 1; h <= 2; h++) f.put(a, h, b, "spruce_fence"); }
    }
    private void rows() {
        row(W, 0, -20, 2, "15:kitchen", "9:bakery", "|", "9:greens", "9:tailor", "7", "7");
        row(E, 0, -20, 2, "15:guild", "11:bank", "|", "9:lamps", "9:books", "9:mason");
        row(W, 1, -26, 2, "7", "6", "7", "|", "7", "6", "7", "7", "|", "7", "6");
        row(W, 2, -42, 2, "7", "7", "9:laundry", "|", "7", "6", "7", "9:lodging", "|", "7");
        row(W, 3, -62, 2, "7", "7", "6", "7", "7", "_2", "7", "6", "7", "7", "6");
        row(E, 1, -26, 2, "13x12:smithy", "9x12:rivets", "|", "11x12:bramble", "9:leather", "9x12:grinder", "|", "9:carpenter");
        row(E, 2, -42, 2, "7", "7", "7", "_2", "15x13:foundry", "11x11:charcoal", "9:copper", "7");
        row(N, 1, -37, 2, "16x14:patterns"); row(N, 1, 22, 2, "16x14:assay");
        row(N, 2, -58, 2, "15x12:clinic", "9:relief", "_1", "|", "7", "7", "13x12:school", "7", "7", "7", "|", "11x12:samples", "7", "7", "7");
        row(N, 3, -80, 2, "7", "7", "6", "7", "7", "_2", "11:boarding", "_3", "13x12:office");
    }

    private static final Style CIVIC = new Style(Hearth.BASALT, Hearth.SMOKE, "oxide", "dark_oak", Hearth.SIDE, "clay"), WORK = new Style(Hearth.SHALE, Hearth.SMOKED, "amber", "dark_oak", Hearth.SIDE, "sooty"),
        WARM = new Style(Hearth.FIELD, Hearth.HONEY, "oxide", "spruce", Hearth.CROSS, "clay"), REST = new Style(Hearth.FIELD, Hearth.SMOKE, "amber", "birch", Hearth.GABLE, "mossy");

    /** Rows of the same thing along a line inside a building. */
    private static void line(Frame f, int a0, int a1, int h, int b, char way, String... what) { for (int a = a0, i = 0; a <= a1; a++, i++) { String s = what[i % what.length]; if (s.isEmpty()) continue; f.put(a, h, b, s, way, !s.contains("[") && turns(s)); } }
    private static final java.util.Set<String> STILL = java.util.Set.of("e:root_crate", "e:bread_crate", "e:apple_crate", "e:garden_crate", "e:odd_bowls", "e:rivet_keg", "e:charcoal_heap", "e:tool_barrel", "e:stew_pot", "e:stacked_books", "e:folded_linen", "e:ceramic_plate_stack", "e:cedar_table", "e:cedar_stool",
        "e:open_grain_sack", "e:salt_barrel", "e:cargo_crate", "e:patchwork_rug", "e:miners_lamp", "e:clay_amphora", "e:copper_cookpot", "e:wicker_basket", "e:kiln_brick", "e:clay_tiles", "e:mossy_clay_tiles", "e:fieldstone", "e:shale_wall", "e:basalt_ashlar", "e:strapped_timber", "e:honey_planks", "e:cinder_paving", "e:smoke_pot", "e:stone_planter", "e:smoked_planks");
    private static boolean turns(String s) { return s.startsWith("e:") ? !STILL.contains(s) && !s.endsWith("_plaster") : List.of("smoker", "furnace", "blast_furnace", "loom", "anvil", "chiseled_bookshelf").contains(s); }
    /** A forge against the back wall: hearth, bellows, anvil, trough, and a stack that smokes. */
    private static void forge(Frame f, int a, int high) {
        int b = f.d - 2; f.put(a, 2, b, "e:forge_hearth", 'F'); f.put(a - 1, 2, b, "e:great_bellows", 'R'); f.put(a + 1, 2, b, "blast_furnace", 'F'); f.put(a, 2, b - 3, "anvil", 'R'); f.put(a + 1, 2, b - 3, "e:quench_trough", 'F');
        for (int x = a - 1; x <= a + 1; x++) for (int h = 5; h < 7; h++) f.put(x, h, b, Hearth.KILN);
        Hearth.stack(f, a, b, 7, high);
    }

    /** What is inside each building that is not a home. */
    private void shop(String id, Frame f, boolean left, boolean right) {
        int w = f.w, d = f.d, m = w / 2, z = d - 2;
        switch (id) {
            case "kitchen" -> {   // the Kitchen of Moss: one long table, a stew that never quite ends, and the winter board
                Hearth.hall(f, 5, WARM, "e:honey_planks", 2, left, right);
                for (int a = 4; a <= w - 5; a++) { f.put(a, 2, 4, "e:cedar_table"); f.put(a, 3, 4, a % 3 == 0 ? "e:odd_bowls" : a % 3 == 1 ? "e:mended_kettle" : "e:bread_crate", 'F', a % 3 == 1); if (a % 2 == 0) { f.put(a, 2, 3, "e:cedar_stool"); f.put(a, 2, 5, "e:cedar_stool"); } }
                line(f, 1, w - 2, 2, z, 'F', "e:grain_sacks", "e:cedar_counter", "e:stew_pot", "e:stew_pot", "smoker", "smoker", "e:kiln_brick", "furnace", "e:cedar_counter", "e:root_crate", "e:open_grain_sack", "e:salt_barrel", "barrel[facing=up]");
                line(f, 4, 9, 4, z, 'F', "e:kitchen_pot_rack", "e:kitchen_pot_rack", "e:hanging_herb_bundle"); f.put(w - 2, 3, 3, "e:tally_board", 'L'); f.put(w - 2, 3, 4, "e:tally_board", 'L'); f.put(1, 2, 1, "e:firewood", 'R'); f.put(1, 2, 2, "e:firewood", 'R'); f.put(1, 3, 1, "e:firewood", 'R'); f.put(w - 2, 2, 1, "e:boot_rack", 'L'); f.put(2, 3, z, "e:odd_bowls");
                Hearth.chimney(f, 0, 4, 2, 2, 15); f.sign(3, 4, -1, 'F', "KITCHEN", "OF MOSS", "bring a bowl", "or borrow one"); f.put(11, 5, -1, "e:sign_household", 'L'); place(id, f, m, m, 6);
            }
            case "bakery" -> { Hearth.shell(f, 2, WARM, "e:honey_planks", left, right); counter(f); line(f, 1, 4, 2, z, 'F', "smoker", "smoker", "e:kiln_brick", "e:grain_sacks"); f.put(1, 3, 6, "e:bread_crate"); f.put(3, 3, 6, "cake"); f.put(1, 2, 1, "e:cedar_table"); f.put(1, 3, 1, "e:bread_crate"); f.put(1, 2, 2, "e:open_grain_sack"); f.put(7, 2, 1, "e:grain_sacks", 'L'); upstairs(f); Hearth.chimney(f, 0, 6, 2, 2, 14); sell(f, id, "household", "BAKEHOUSE", "hammer cakes", "mind the", "first bell"); }
            case "greens" -> { Hearth.shell(f, 2, new Style(Hearth.SHALE, Hearth.SMOKE, "amber", "oak", Hearth.GABLE, "mossy"), "spruce_planks", left, right); counter(f); line(f, 1, 4, 2, z, 'F', "e:root_crate", "e:garden_crate", "e:apple_crate", "e:root_crate"); f.put(1, 3, z, "e:apple_crate"); f.put(4, 3, z, "e:garden_crate"); f.put(1, 3, 6, "e:garden_crate"); f.put(3, 3, 6, "e:merchant_balance", 'F'); f.put(1, 2, 1, "e:root_crate"); f.put(1, 2, 2, "e:apple_crate"); f.put(1, 3, 1, "e:root_crate"); f.put(7, 2, 1, "e:salt_barrel"); f.put(2, 4, z, "e:hanging_herb_bundle", 'F'); upstairs(f); f.add(1, 1, -1, "e:root_crate"); f.add(7, 1, -1, "e:garden_crate"); Hearth.awning(f, 1, 7, 4); sell(f, id, "household", "ROOTS &", "PICKLES", "from here", "as far as it goes"); }
            case "tailor" -> { Hearth.shell(f, 2, Style.of(3).top(Hearth.CROSS), "spruce_planks", left, right); counter(f); line(f, 1, 4, 2, z, 'F', "loom", "loom", "e:folded_linen", "red_wool"); f.put(4, 3, z, "orange_wool"); f.put(1, 3, 6, "e:folded_linen"); f.put(3, 3, 6, "e:patchwork_rug"); f.put(1, 2, 1, "yellow_wool"); f.put(1, 3, 1, "gray_wool"); f.put(1, 2, 2, "red_wool"); f.put(7, 2, 1, "e:boot_rack", 'L'); f.put(7, 2, 2, "e:cedar_wardrobe", 'L'); upstairs(f); sell(f, id, "household", "WOOL & LINEN", "patches are", "free", ""); }
            case "guild" -> {
                Hearth.hall(f, 5, CIVIC, "dark_oak_planks", 2, left, right); line(f, 4, 10, 2, 6, 'F', "e:cedar_counter"); f.put(5, 3, 6, "e:stacked_books"); f.put(9, 3, 6, "e:ceramic_plate_stack"); line(f, 3, 11, 3, z, 'F', "e:civic_noticeboard", ""); f.put(1, 2, 3, "e:cartographers_table", 'R'); f.put(1, 2, 5, "e:bastion_weapon_display", 'R'); f.put(w - 2, 2, 5, "target"); f.put(w - 2, 2, 2, "e:cedar_table"); f.put(w - 2, 3, 2, "e:odd_bowls"); f.put(w - 3, 2, 2, "e:cedar_stool"); f.put(1, 2, 1, "e:tool_barrel"); f.put(1, 3, 7, "e:peg_board", 'R');
                f.sign(3, 4, -1, 'F', "ADVENTURERS'", "GUILD", "all ranks", "wipe your boots"); f.put(11, 5, -1, "e:noble_banner", 'F'); f.put(3, 5, -1, "e:noble_banner", 'F'); place(id, f, m, m, 8);
            }
            case "bank" -> { Hearth.hall(f, 5, new Style(Hearth.BASALT, Hearth.SHALE, "oxide", "dark_oak", Hearth.GABLE, "clay"), "polished_andesite", 2, left, right); line(f, 1, w - 2, 2, 5, 'F', "e:cedar_counter"); f.put(w - 2, 2, 5, "air"); f.put(3, 3, 5, "e:merchant_balance", 'F'); f.put(7, 3, 5, "e:stacked_books"); line(f, 1, w - 2, 2, z, 'F', "e:cedar_drawer_cabinet", "e:bar_stack", "e:cedar_drawer_cabinet", "gold_block"); f.put(4, 2, z, "e:bar_rack", 'F'); f.put(8, 2, z, "e:bar_rack", 'F'); f.put(1, 2, 2, "e:cedar_bench", 'R'); f.put(m, 4, z, "e:tide_clock", 'F'); f.sign(2, 4, -1, 'F', "", "BANK", "same coins", "as everywhere"); place(id, f, m, m, 7); }
            case "lamps" -> { Hearth.shell(f, 2, new Style(Hearth.BASALT, Hearth.HONEY, "amber", "spruce", Hearth.GABLE, "clay"), "spruce_planks", left, right); counter(f); line(f, 1, 4, 2, z, 'F', "e:lamp_rack", "e:lamp_rack", "e:smiths_bench", "e:lamp_rack"); f.put(1, 3, 6, "e:miners_lamp"); f.put(3, 3, 6, "e:mended_kettle", 'F'); f.put(1, 2, 1, "e:cedar_table"); f.put(1, 3, 1, "e:miners_lamp"); f.put(7, 2, 1, "e:clay_amphora"); f.put(1, 4, 3, "e:wall_miners_lamp", 'R'); upstairs(f); Hearth.awning(f, 1, 7, 4); sell(f, id, "finishing", "LAMPS", "one for you", "one for the", "way back"); }
            case "books" -> { Hearth.shell(f, 2, Style.of(4).top(Hearth.CROSS), "dark_oak_planks", left, right); counter(f); line(f, 1, 4, 2, z, 'F', "bookshelf"); line(f, 1, 4, 3, z, 'F', "bookshelf", "e:pattern_board", "bookshelf", "bookshelf"); f.put(1, 3, 6, "e:stacked_books"); f.put(1, 2, 1, "bookshelf"); f.put(1, 3, 1, "bookshelf"); f.put(1, 2, 2, "e:charter_lectern", 'R'); f.put(7, 2, 1, "e:writing_desk", 'L'); upstairs(f); sell(f, id, "finishing", "BOOKS &", "RECEIPTS", "please sign", "for both"); }
            case "mason" -> { Hearth.shell(f, 2, new Style(Hearth.FIELD, Hearth.SHALE, "oxide", "spruce", Hearth.SIDE, "mossy"), "stone_bricks", left, right); counter(f); line(f, 1, 4, 2, z, 'F', "stonecutter[facing=north]", "e:clay_tiles", "e:mossy_clay_tiles", "e:shale_wall"); f.put(2, 3, z, "e:fieldstone"); f.put(1, 3, 6, "e:clay_tiles"); f.put(1, 2, 1, "e:basalt_ashlar"); f.put(1, 2, 2, "e:kiln_brick"); f.put(1, 3, 1, "e:fieldstone"); f.put(7, 2, 1, "e:peg_board", 'L'); upstairs(f); f.add(1, 1, -1, "e:kiln_brick"); f.add(7, 1, -1, "e:basalt_ashlar"); sell(f, id, "masonry", "MASONRY", "stone, tile", "gutters", "no miracles"); }
            case "laundry" -> { Hearth.shell(f, 2, REST, "stone_bricks", left, right); line(f, 1, 4, 2, z, 'F', "water_cauldron[level=3]"); line(f, 1, 3, 2, 5, 'F', "e:wash_trough"); f.put(1, 2, 1, "e:wicker_basket"); f.put(1, 2, 2, "e:folded_linen"); f.put(7, 2, 1, "e:folded_linen"); for (int b = 2; b <= 4; b++) f.put(1, 4, b, "e:washing_line", 'R'); f.put(m, 4, 4, Hearth.LAMP); upstairs(f); Hearth.chimney(f, 0, 6, 2, 2, 15); f.sign(6, 3, -1, 'F', "LAUNDRY", "shared water", "own socks", ""); place(id, f, m, m, 3); }
            case "lodging", "boarding" -> {   // rooms for apprentices and for whoever came for a week and stayed
                Hearth.shell(f, 3, id.equals("lodging") ? Style.of(6).top(Hearth.CROSS) : Style.of(2).top(Hearth.SIDE), "spruce_planks", left, right);
                f.put(1, 2, z, "smoker", 'F'); f.put(2, 2, z, "e:stew_pot"); f.put(3, 2, z, "e:cedar_counter", 'F'); f.put(3, 3, z, "e:odd_bowls"); line(f, 1, 3, 2, 4, 'F', "e:cedar_table"); f.put(2, 3, 4, "e:odd_bowls"); f.put(1, 2, 3, "e:cedar_stool"); f.put(3, 2, 3, "e:cedar_stool"); f.put(2, 2, 5, "e:cedar_stool"); f.put(1, 2, 1, "e:boot_rack", 'R'); f.put(w - 2, 2, 1, "e:boot_rack", 'L'); f.put(m, 4, 5, Hearth.LAMP);
                for (int k = 1; k < 3; k++) { int h = 2 + 4 * k; for (int a = 1; a < w - 3; a += 2) f.bed(a, h, 1, a % 4 == 1 ? "red" : "brown", 'F'); for (int a = 1; a < w - 3; a += 3) f.bed(a, h, z - 1, "gray", 'B'); f.put(1, h, 4, "e:cedar_drawer_cabinet", 'R'); f.put(m, h, 4, "e:patchwork_rug"); f.put(m, h + 2, 4, Hearth.LAMP); }
                Hearth.chimney(f, 0, d - 4, 2, 2, 19); f.sign(1, 3, -1, 'F', "ROOMS", id.equals("lodging") ? "for learners" : "for shifts", "", "quiet after", "the bell"); place(id, f, m, m, 6);
            }
            case "smithy" -> {
                Hearth.hall(f, 6, WORK, "e:cinder_paving", 5, left, right); forge(f, 3, 15); f.put(9, 2, z, "e:forge_hearth", 'F'); f.put(10, 2, z, "e:great_bellows", 'L'); f.put(8, 2, z, "furnace", 'F'); f.put(9, 2, z - 3, "anvil", 'R'); f.put(8, 2, z - 3, "e:quench_trough", 'F');
                line(f, 4, 8, 3, z, 'F', "", "e:peg_board", "e:peg_board"); f.put(6, 2, z, "e:charcoal_heap"); f.put(11, 2, 1, "e:bar_rack", 'L'); f.put(11, 2, 2, "e:bar_stack", 'L'); f.put(1, 2, 1, "e:smiths_bench", 'R'); f.put(1, 2, 2, "e:rivet_keg"); f.put(11, 2, 5, "e:tool_barrel"); f.put(1, 2, 5, "smithing_table");
                f.put(3, 2, 3, "anvil", 'R'); f.put(3, 2, 4, "e:quench_trough", 'R'); f.put(3, 2, 5, "e:tool_barrel"); f.put(9, 2, 3, "e:smiths_bench", 'L'); f.put(9, 2, 4, "anvil", 'R'); f.put(9, 2, 5, "e:rivet_keg");
                f.sign(2, 4, -1, 'F', "SMITHY", "bring it", "broken,", "take it whole"); f.put(10, 5, -1, "e:sign_finishing", 'L'); place(id, f, m, m, 6);
            }
            case "rivets" -> { Hearth.hall(f, 5, new Style(Hearth.BASALT, Hearth.OXIDE, "amber", "dark_oak", Hearth.GABLE, "sooty"), "e:cinder_paving", 5, left, right); forge(f, 2, 16); line(f, 5, 7, 2, z, 'F', "e:rivet_keg", "e:rivet_keg", "e:bar_stack"); f.put(6, 3, z, "e:rivet_keg"); f.put(7, 2, 5, "e:smiths_bench", 'L'); f.put(7, 2, 4, "e:rivet_keg"); f.put(7, 2, 1, "e:rivet_keg"); f.put(1, 2, 1, "e:tool_barrel"); f.sign(1, 4, -1, 'F', "RIVETS", "nails, chain", "sold by the", "honest keg"); place(id, f, m, m, 6); }
            case "bramble" -> {   // Rill Bramble's: nothing is scrap until it has been checked twice
                Hearth.hall(f, 5, new Style(Hearth.FIELD, Hearth.HONEY, "oxide", "oak", Hearth.CROSS, "mossy"), "spruce_planks", 5, left, right); line(f, 1, w - 2, 2, z, 'F', "e:mended_kettle", "e:spare_wheel", "e:smiths_bench", "e:smiths_bench", "anvil", "e:tool_barrel", "e:gear_toy", "e:boot_rack", "e:mended_kettle"); line(f, 3, 7, 3, z, 'F', "e:peg_board", "e:pattern_board");
                f.put(1, 2, 5, "e:cargo_crate"); f.put(1, 3, 5, "e:mended_kettle", 'R'); f.put(1, 2, 6, "e:spare_wheel", 'R'); f.put(9, 2, 5, "e:spare_wheel", 'L'); f.put(9, 2, 6, "e:rivet_keg"); f.put(4, 2, 6, "e:cedar_table"); f.put(4, 3, 6, "e:gear_toy", 'F'); f.put(6, 2, 6, "grindstone[face=floor,facing=north]"); f.put(1, 2, 1, "e:wicker_basket"); f.put(9, 2, 1, "e:cargo_stack", 'L');
                f.add(1, 1, -1, "e:spare_wheel", 'F'); f.add(9, 1, -1, "e:tool_barrel"); f.sign(2, 4, -1, 'F', "BRAMBLE'S", "it isn't scrap", "until checked", "twice"); f.put(8, 5, -1, "e:sign_hauling", 'L'); place(id, f, m, m, 7);
            }
            case "leather" -> { Hearth.shell(f, 2, new Style(Hearth.SHALE, Hearth.HONEY, "amber", "oak", Hearth.SIDE, "clay"), "spruce_planks", left, right); counter(f); line(f, 1, 4, 2, z, 'F', "e:hide_frame", "e:boot_rack", "e:hide_frame", "water_cauldron[level=2]"); f.put(1, 3, 6, "e:boot_rack", 'F'); f.put(1, 2, 1, "e:boot_rack", 'R'); f.put(1, 2, 2, "e:boot_rack", 'R'); f.put(7, 2, 1, "e:hide_frame", 'L'); upstairs(f); f.add(1, 1, -1, "e:hide_frame", 'F'); sell(f, id, "household", "BOOTS &", "GLOVES", "two of each", "usually"); }
            case "grinder" -> { Hearth.hall(f, 5, new Style(Hearth.SHALE, Hearth.OXIDE, "amber", "dark_oak", Hearth.SIDE, "clay"), "e:cinder_paving", 5, left, right); for (int a : new int[] {2, 4, 6}) f.put(a, 2, 6, "grindstone[face=floor,facing=" + Canvas.SIDE[f.side('F')] + "]"); line(f, 1, w - 2, 2, z, 'F', "e:smiths_bench", "e:tool_barrel", "e:bar_rack", "e:tool_barrel", "e:smiths_bench", "e:quench_trough", "e:rivet_keg"); line(f, 2, 6, 3, z, 'F', "", "e:peg_board"); f.put(1, 2, 1, "water_cauldron[level=3]"); f.put(7, 2, 1, "e:tool_barrel"); f.sign(1, 4, -1, 'F', "EDGES", "knives, tools", "tempers: no", "charge"); place(id, f, m, m, 4); }
            case "carpenter" -> { Hearth.shell(f, 2, new Style(Hearth.FIELD, Hearth.HONEY, "oxide", "spruce", Hearth.GABLE, "mossy"), "e:honey_planks", left, right); counter(f); line(f, 1, 4, 2, z, 'F', "e:mine_props", "e:mine_props", "crafting_table", "e:peg_board"); f.put(1, 3, 6, "e:gear_toy", 'F'); f.put(1, 2, 1, "e:mine_props", 'R'); f.put(1, 2, 2, "e:cedar_stool"); f.put(7, 2, 1, "e:pattern_board", 'L'); upstairs(f); f.add(1, 1, -1, "e:mine_props", 'F'); f.add(7, 1, -1, "e:mine_props", 'F'); sell(f, id, "masonry", "CARPENTER", "props, doors", "measured", "under load"); }
            case "foundry" -> {   // copper and iron leave here in bars
                Hearth.hall(f, 7, new Style(Hearth.BASALT, Hearth.BASALT, "amber", "dark_oak", Hearth.SIDE, "sooty"), "e:cinder_paving", 5, left, right);
                for (int a : new int[] {3, 11}) { f.fill(a - 1, 2, z - 1, a + 1, 6, z, Hearth.KILN); f.put(a, 2, z - 2, "e:forge_hearth", 'F'); f.put(a, 3, z - 1, "blast_furnace", 'F'); f.put(a - 1, 2, z - 2, "e:great_bellows", 'R'); f.put(a + 1, 2, z - 2, "lava_cauldron"); Hearth.stack(f, a, z - 1, 7, 19); }
                line(f, 5, 9, 2, z, 'F', "e:bar_stack", "e:bar_rack", "e:charcoal_heap", "e:bar_rack", "e:bar_stack"); f.put(7, 2, 6, "e:quench_trough", 'F'); f.put(6, 2, 6, "e:quench_trough", 'F'); f.put(1, 2, 1, "e:coal_cart", 'R'); f.put(1, 2, 2, "e:iron_ore_bin", 'R'); f.put(1, 2, 3, "e:copper_ore_bin", 'R'); f.put(13, 2, 1, "e:charcoal_heap"); f.put(13, 2, 2, "e:charcoal_heap"); f.put(13, 2, 4, "e:tally_board", 'L');
                for (int a : new int[] {4, 9}) { f.put(a, 2, 3, "e:bar_stack", 'F'); f.put(a + 1, 2, 3, a == 4 ? "e:bar_stack" : "e:smiths_bench", 'F'); f.put(a, 2, 4, Hearth.STRAP); f.put(a + 1, 2, 4, Hearth.STRAP); if (a == 4) f.put(a, 3, 4, "e:rivet_keg"); else f.put(a, 3, 4, "e:mended_kettle", 'F'); if (a == 4) f.put(a + 1, 3, 4, "e:bar_stack", 'F'); else f.put(a + 1, 3, 4, "e:tool_barrel"); } f.put(11, 2, 6, "anvil", 'R'); f.put(3, 2, 6, "e:freight_scale", 'R');
                f.sign(2, 4, -1, 'F', "TAPPING BELL", "foundry", "ring first", "then pour"); f.put(12, 5, -1, "e:sign_smelting", 'L'); place(id, f, m, m, 8);
            }
            case "charcoal" -> { Hearth.hall(f, 5, new Style(Hearth.BASALT, Hearth.SMOKED, "oxide", "dark_oak", Hearth.SIDE, "sooty"), "cobbled_deepslate", 5, left, right); for (int a = 1; a < w - 1; a++) for (int b = 5; b <= z; b++) if (a < 4 || a > 6) { f.put(a, 2, b, a < 4 ? "e:charcoal_heap" : "e:firewood", 'F', a > 6); if (b > 6 && a > 6) f.put(a, 3, b, "e:firewood", 'F'); if (b > 7 && a < 4) { f.put(a, 2, b, "coal_block"); f.put(a, 3, b, "e:charcoal_heap"); } } f.put(1, 2, 2, "e:coal_cart", 'R'); f.put(9, 2, 2, "e:freight_scale", 'L'); f.sign(2, 4, -1, 'F', "FUEL", "charcoal, logs", "no smoking", "obviously"); place(id, f, m, m, 6); }
            case "copper" -> { Hearth.shell(f, 2, new Style(Hearth.SHALE, Hearth.SMOKE, "oxide", "spruce", Hearth.CROSS, "clay"), "spruce_planks", left, right); counter(f); line(f, 1, 4, 2, z, 'F', "e:smiths_bench", "e:bar_stack", "e:mended_kettle", "e:mended_kettle"); f.put(1, 3, 6, "e:mended_kettle", 'F'); f.put(1, 2, 1, "waxed_cut_copper"); f.put(1, 3, 1, "e:mended_kettle", 'R'); f.put(1, 2, 2, "waxed_weathered_cut_copper"); f.put(7, 2, 1, "e:copper_downpipe", 'L'); f.put(1, 4, z, "e:kitchen_pot_rack", 'F'); upstairs(f); sell(f, id, "finishing", "COPPERSMITH", "kettles with", "a second", "life"); }
            case "patterns" -> {   // the Hall of Patterns: how it is done, and next to it how it was done wrong
                Hearth.hall(f, 6, CIVIC, "e:honey_planks", 2, left, right); line(f, 1, w - 2, 3, z, 'F', "e:pattern_board", "e:pattern_board", "e:tally_board", "e:pattern_board"); line(f, 2, w - 3, 4, z, 'F', "e:pattern_board", "e:peg_board");
                for (int b : new int[] {5, 8}) for (int a : new int[] {3, 5, 10, 12}) { f.put(a, 2, b, "e:smiths_bench", 'B'); f.put(a, 2, b - 1, "e:cedar_stool"); } f.put(m, 2, z, "e:charter_lectern", 'F'); line(f, 1, 1, 2, z, 'F', "e:cedar_drawer_cabinet");
                for (int b : new int[] {2, 4, 6, 8}) { f.put(1, 2, b, "e:ceremonial_display_case", 'R'); f.put(w - 2, 2, b, b % 4 == 0 ? "e:bar_rack" : "e:ceremonial_display_case", 'L'); } f.put(1, 3, 10, "e:tally_board", 'R'); f.sign(3, 4, -1, 'F', "HALL OF", "PATTERNS", "failures on", "the left"); f.put(12, 5, -1, "e:sign_finishing", 'L'); f.put(5, 6, -1, "e:keldran_banner", 'F'); f.put(10, 6, -1, "e:keldran_banner", 'F'); place(id, f, m, m, 10);
            }
            case "assay" -> {
                Hearth.hall(f, 6, new Style(Hearth.SHALE, Hearth.SMOKE, "oxide", "dark_oak", Hearth.SIDE, "clay"), "polished_andesite", 2, left, right); line(f, 2, w - 5, 2, 6, 'F', "e:cedar_counter"); f.put(4, 3, 6, "e:merchant_balance", 'F'); f.put(7, 3, 6, "e:stacked_books"); f.put(10, 3, 6, "e:merchant_balance", 'F');
                line(f, 1, w - 2, 2, z, 'F', "e:bar_rack", "e:cedar_drawer_cabinet", "e:bar_rack", "e:bar_stack"); line(f, 2, w - 3, 4, z, 'F', "e:pattern_board", "", "e:tally_board", ""); f.put(1, 2, 9, "e:forge_hearth", 'R'); f.put(1, 2, 8, "brewing_stand"); f.put(w - 2, 2, 9, "e:smiths_bench", 'L'); f.put(w - 2, 2, 8, "e:freight_scale", 'L'); f.put(1, 2, 2, "e:cedar_bench", 'R'); f.put(1, 2, 3, "e:cedar_bench", 'R'); f.put(w - 2, 2, 2, "e:iron_ore_bin", 'L'); f.put(w - 2, 2, 3, "e:copper_ore_bin", 'L'); Hearth.chimney(f, 0, 9, 2, 2, 17);
                for (int a = 5; a <= 9; a++) for (int b = 2; b <= 3; b++) f.put(a, 2, b, "e:patchwork_rug"); f.put(3, 2, 3, "e:cedar_table"); f.put(3, 3, 3, "e:miners_lamp"); f.put(3, 2, 2, "e:cedar_stool"); f.put(3, 2, 4, "e:cedar_stool"); f.put(11, 2, 3, "e:ceremonial_display_case", 'F');
                f.sign(3, 4, -1, 'F', "ASSAY HALL", "we don't sell", "that's the", "point"); f.put(12, 5, -1, "e:sign_mining", 'L'); f.put(5, 6, -1, "e:keldran_banner", 'F'); f.put(10, 6, -1, "e:keldran_banner", 'F'); place(id, f, m, 6, 8);
            }
            case "clinic" -> {
                Hearth.hall(f, 5, REST, "birch_planks", 2, left, right); for (int a : new int[] {1, 3, 5}) { f.bed(a, 2, z - 1, "white", 'B'); f.put(a + 1, 2, z, "e:cedar_drawer_cabinet", 'F'); f.put(a + 1, 3, z, a == 3 ? "e:miners_lamp" : "potted_oxeye_daisy"); } for (int h = 2; h <= 4; h++) f.put(7, h, z - 1, "e:linen_privacy_screen", 'R');
                line(f, 9, 12, 2, 6, 'F', "e:cedar_counter"); f.put(10, 3, 6, "e:physicians_tray", 'F'); line(f, 9, 12, 2, z, 'F', "e:medicine_shelf", "e:vessel_shelf"); line(f, 9, 12, 3, z, 'F', "e:vessel_shelf"); f.put(13, 2, 8, "brewing_stand"); f.put(13, 2, 7, "e:porcelain_washstand", 'L'); f.bed(1, 2, 3, "light_gray", 'F'); f.put(1, 2, 4, "e:cedar_stool"); f.put(13, 2, 2, "e:cedar_bench", 'L'); f.put(13, 2, 3, "e:cedar_bench", 'L'); f.put(3, 2, 5, "e:patchwork_rug"); f.put(11, 4, z, "e:herb_drying_rack", 'F');
                Hearth.chimney(f, 0, 6, 2, 2, 17); f.sign(3, 4, -1, 'F', "RECOVERY", "ROOMS", "no names", "at the door"); place(id, f, m, m, 7);
            }
            case "relief" -> { Hearth.shell(f, 2, new Style(Hearth.BASALT, Hearth.SMOKE, "oxide", "dark_oak", Hearth.SIDE, "clay"), "stone_bricks", left, right); counter(f); line(f, 1, 4, 2, z, 'F', "e:grain_sacks", "e:sealed_bin", "e:sealed_bin", "e:grain_sacks"); line(f, 1, 4, 3, z, 'F', "", "e:sealed_bin", "e:folded_linen", ""); f.put(1, 3, 6, "e:stacked_books"); f.put(1, 3, 3, "e:tally_board", 'R'); f.put(1, 2, 1, "e:salt_barrel"); f.put(7, 2, 1, "e:sealed_bin", 'L'); upstairs(f); f.sign(6, 3, -1, 'F', "RELIEF TABLE", "stocks on the", "board, for", "all to read"); place(id, f, m, 3, 7); }
            case "school" -> { Hearth.hall(f, 5, WARM, "e:honey_planks", 2, left, right); for (int b : new int[] {4, 6}) for (int a : new int[] {2, 4, 8, 10}) { f.put(a, 2, b, "e:cedar_table"); f.put(a, 2, b - 1, "e:cedar_stool"); if ((a + b) % 3 == 0) f.put(a, 3, b, "e:gear_toy", 'F'); } f.put(6, 2, 9, "e:charter_lectern", 'F'); line(f, 2, 10, 3, z, 'F', "e:pattern_board", "", "e:tally_board", "e:tally_board", "", "e:tally_board", "e:tally_board", "", "e:pattern_board"); f.put(1, 2, z, "bookshelf"); f.put(1, 3, z, "bookshelf"); f.put(w - 2, 2, z, "bookshelf"); f.put(w - 2, 3, z, "e:gear_toy", 'F'); f.put(1, 2, 7, "e:boot_rack", 'R'); Hearth.chimney(f, 0, 7, 2, 2, 17); f.sign(3, 4, -1, 'F', "SCHOOL", "ask why", "then ask", "again"); place(id, f, m, m, 8); }
            case "samples" -> { Hearth.hall(f, 5, new Style(Hearth.SHALE, Hearth.HONEY, "oxide", "dark_oak", Hearth.GABLE, "clay"), "spruce_planks", 2, left, right); for (int b : new int[] {4, 7}) for (int a : new int[] {2, 3, 7, 8}) { f.put(a, 2, b, a % 2 == 0 ? "e:iron_ore_bin" : "e:copper_ore_bin", 'F'); } line(f, 1, w - 2, 2, z, 'F', "e:bar_rack", "bookshelf", "e:cedar_drawer_cabinet"); line(f, 1, w - 2, 3, z, 'F', "", "bookshelf", "e:stacked_books"); f.put(1, 2, 2, "e:charter_lectern", 'R'); f.put(w - 2, 2, 2, "e:writing_desk", 'L'); f.put(1, 3, 6, "e:pattern_board", 'R'); f.sign(2, 4, -1, 'F', "SAMPLES", "good ones and", "bad ones", "touch both"); place(id, f, m, m, 8); }
            case "office" -> {
                Hearth.hall(f, 5, CIVIC, "spruce_planks", 2, left, right); line(f, 2, 7, 2, 6, 'F', "e:cedar_counter"); f.put(4, 3, 6, "e:stacked_books"); f.put(6, 3, 6, "e:miners_lamp"); line(f, 1, w - 2, 2, z, 'F', "e:cedar_drawer_cabinet", "bookshelf", "e:cedar_drawer_cabinet", "e:iron_ore_bin"); line(f, 2, w - 3, 4, z, 'F', "e:tally_board", "", "e:route_board", ""); f.put(w - 2, 2, 6, "e:cartographers_table", 'L'); f.put(w - 2, 2, 3, "e:boot_rack", 'L'); f.put(1, 2, 2, "e:cedar_bench", 'R'); f.put(1, 2, 3, "e:cedar_bench", 'R'); f.put(w - 2, 3, 8, "e:peg_board", 'L'); Hearth.chimney(f, 0, 7, 2, 2, 17);
                f.sign(3, 4, -1, 'F', "MINING OFFICE", "claims, maps", "and who is", "still inside"); f.put(10, 5, -1, "e:sign_mining", 'L'); place(id, f, m, 5, 8);
            }
            case "tools" -> { Hearth.shell(f, 2, new Style(Hearth.BASALT, Hearth.HONEY, "amber", "dark_oak", Hearth.GABLE, "sooty"), "spruce_planks", left, right); counter(f); line(f, 1, 4, 2, z, 'F', "e:lamp_rack", "e:tool_barrel", "e:lamp_rack", "e:tool_barrel"); line(f, 2, 4, 3, z, 'F', "e:peg_board", "", "e:peg_board"); f.put(1, 3, 6, "e:miners_lamp"); f.put(3, 3, 6, "e:stacked_books"); f.put(1, 3, 3, "e:tally_board", 'R'); f.put(1, 2, 1, "e:boot_rack", 'R'); f.put(7, 2, 1, "e:harbour_rope_coil"); upstairs(f); sell(f, id, "mining", "LAMPS & TOOLS", "out: sign", "back: sign", "both. always"); }
            default -> throw new IllegalArgumentException(id);
        }
    }
    /** The counter of a small shop, with room to walk round it. */
    private static void counter(Frame f) { line(f, 1, 3, 2, 6, 'F', "e:cedar_counter"); f.put(f.w / 2, 4, 4, Hearth.LAMP); f.put(f.w / 2, 2, 2, "e:patchwork_rug"); }
    private static void upstairs(Frame f) { f.bed(1, 6, 1, "orange", 'F'); f.put(1, 6, 4, "e:cedar_wardrobe", 'R'); f.put(1, 6, f.d - 2, "barrel[facing=up]"); f.put(3, 6, f.d - 2, "e:writing_desk", 'F'); f.put(f.w / 2, 8, 4, Hearth.LAMP); f.put(3, 6, 4, "e:patchwork_rug"); }
    private void sell(Frame f, String id, String bench, String... words) { int m = f.w / 2; f.sign(m + 2, 3, -1, 'F', words); if (f.free(1, 4, -1)) f.put(1, 4, -1, "e:sign_" + bench, 'L'); place(id, f, m, 2, 7); }

    // ---- Hammerstep ----

    private void sign(int x, int z, int turn, String... lines) { int g = c.ground(x, z); c.set(x, g + 1, z, "spruce_sign[rotation=" + turn + "]"); c.signs.add(new Canvas.Sign(x, g + 1, z, List.of(lines))); c.street(x, z, false); }
    private void put(int x, int h, int z, String what) { int g = c.ground(x, z); c.set(x, g + h, z, what); if (h == 1) c.street(x, z, false); }
    /** Somewhere out of doors. */
    private void spot(String id, int doorX, int doorZ, int x, int z) { places.put(id, new Place(id, new int[] {doorX, doorZ}, new int[] {x, z})); }

    private void square() {
        // The Common Anvil, with its scratches, on two rings of steps.
        for (int x = -4; x <= 4; x++) for (int z = 1; z <= 9; z++) { double r = Math.hypot(x, z - 5); if (r < 4.6) c.set(x, 0, z, r > 3.6 ? "waxed_cut_copper" : r > 2.6 ? Hearth.KILN : Hearth.BASALT); }
        for (int x = -2; x <= 2; x++) for (int z = 3; z <= 7; z++) { boolean rim = Math.abs(x) == 2 || Math.abs(z - 5) == 2; if (rim && Math.abs(x) == 2 && Math.abs(z - 5) == 2) { put(x, 1, z, Hearth.BASALT); put(x, 2, z, "e:miners_lamp"); } else if (rim) put(x, 1, z, "e:basalt_steps[facing=" + (z == 3 ? "south" : z == 7 ? "north" : x < 0 ? "east" : "west") + "]"); else { put(x, 1, z, Hearth.BASALT); } }
        put(0, 2, 5, Hearth.STRAP); put(0, 3, 5, "e:cold_anvil[facing=south]"); c.set(0, 0, 2, "polished_andesite");
        sign(4, 9, 7, "THE COMMON", "ANVIL", "year 9", "No hand alone"); spot("anvil", 0, 11, 0, 11); spot("market", 0, 14, 0, 14);
        for (int[] p : new int[][] {{-6, 3, 1}, {-6, 6, 1}, {6, 3, 3}, {6, 6, 3}}) put(p[0], 1, p[1], "e:cedar_bench[facing=" + Canvas.SIDE[p[2]] + "]");
        String[][] goods = {{"e:root_crate", "e:garden_crate"}, {"e:mended_kettle", "e:gear_toy"}, {"e:bread_crate", "e:odd_bowls"}, {"e:bar_stack", "e:rivet_keg"}, {"e:folded_linen", "e:boot_rack"}, {"e:miners_lamp", "e:clay_amphora"}};
        int[][] at = {{-21, 1}, {-14, 1}, {11, 1}, {18, 1}, {-21, 11}, {18, 11}}; for (int i = 0; i < 6; i++) stall("stall" + i, at[i][0], at[i][1], goods[i], i);
        // The upper step: contract benches under a roof on both sides of the stairs, and the boards of the day.
        for (int s : new int[] {-1, 1}) {
            int x0 = s < 0 ? -20 : 10; var f = lot("benches" + s, x0, -21, 2, 11, 6); Hearth.shed(f, 4, WARM, Hearth.HONEY);
            for (int a = 1; a < 10; a += 3) { f.put(a, 1, 3, "e:cedar_table"); f.put(a, 1, 2, "e:cedar_stool"); f.put(a, 1, 4, "e:craft_bench", 'F'); f.put(a, 2, 3, a == 4 ? "e:stacked_books" : "e:odd_bowls"); } for (int a = 1; a < 10; a++) f.put(a, 2, 5, a % 2 == 0 ? "e:tally_board" : "e:pattern_board", 'F'); for (int a = 1; a < 10; a++) f.put(a, 1, 5, Hearth.SMOKED);
            place(s < 0 ? "benches" : "disputes", f, 5, 5, 1); f.sign(4, 3, -1, 'F', s < 0 ? "CONTRACTS" : "QUARRELS", s < 0 ? "read before" : "settled before", s < 0 ? "you sign" : "supper", "");
        }
        sign(-10, -7, 0, "HAMMERSTEP", "Forge: up", "Homes: west", "Work: east"); sign(10, -7, 0, "KELDRAN", "Mine: top", "Clinic: up left", "Wagons: south");
        // The tavern and the public scales stand at the lower end of the square.
        var t = lot("inn", -21, 22, 0, 15, 13); Hearth.shell(t, 3, new Style(Hearth.FIELD, Hearth.OXIDE, "amber", "mangrove", Hearth.CROSS, "clay"), Hearth.HONEY, true, true);
        line(t, 1, 7, 2, 9, 'F', "e:cedar_counter"); t.put(3, 3, 9, "e:odd_bowls"); t.put(5, 3, 9, "e:mended_kettle", 'F'); line(t, 1, 6, 2, 11, 'F', "barrel[facing=south]", "barrel[facing=south]", "smoker", "e:stew_pot", "e:cedar_counter", "barrel[facing=south]"); line(t, 1, 2, 3, 11, 'F', "barrel[facing=south]"); t.put(4, 4, 11, "e:kitchen_pot_rack", 'F');
        for (int[] p : new int[][] {{2, 2}, {2, 6}, {10, 3}, {10, 6}, {5, 4}}) { t.put(p[0], 2, p[1], "e:cedar_table"); t.put(p[0], 3, p[1], p[1] % 3 == 0 ? "e:odd_bowls" : "e:miners_lamp"); t.put(p[0] - 1, 2, p[1], "e:cedar_stool"); t.put(p[0] + 1, 2, p[1], "e:cedar_stool"); } t.put(7, 4, 6, Hearth.LAMP); t.put(3, 4, 4, Hearth.LAMP); t.put(11, 4, 4, Hearth.LAMP); t.put(1, 2, 4, "e:firewood", 'R');
        for (int k = 1; k < 3; k++) { int h = 2 + 4 * k; for (int a = 1; a <= 9; a += 4) { t.bed(a, h, 1, k == 1 ? "red" : "orange", 'F'); t.put(a + 1, h, 0, "e:cedar_drawer_cabinet", 'B'); if (a > 1) for (int b = 0; b <= 3; b++) for (int q = 0; q < 3; q++) t.put(a - 1, h + q, b, b == 3 ? "e:smoked_planks" : Hearth.HONEY); } for (int a = 1; a <= 9; a += 4) t.bed(a, h, 10, "brown", 'B'); for (int a = 3; a < 12; a += 4) t.put(a, h + 2, 6, Hearth.LAMP); line(t, 2, 9, h, 6, 'F', "e:patchwork_rug"); t.put(12, h, 1, "e:cedar_wardrobe", 'B'); }
        Hearth.chimney(t, 0, 4, 2, 2, 20); t.sign(4, 4, -1, 'F', "THE QUIET", "HAMMER", "beds, stew,", "no speeches"); t.put(3, 4, -1, "e:sign_household", 'L'); place("inn", t, 7, 4, 10);
        var v = lot("scales", 7, 22, 0, 15, 13); Hearth.shed(v, 5, CIVIC, Hearth.SHALE);
        for (int a : new int[] {3, 7, 11}) v.put(a, 1, 6, "e:freight_scale", 'F'); line(v, 2, 12, 1, 10, 'F', "e:cargo_crate", "e:iron_ore_bin", "e:cargo_stack", "e:bar_stack", "e:grain_sacks", "e:copper_ore_bin"); v.put(5, 1, 3, "e:cedar_counter", 'F'); v.put(6, 1, 3, "e:cedar_counter", 'F'); v.put(5, 2, 3, "e:merchant_balance", 'F'); v.put(6, 2, 3, "e:stacked_books"); v.put(12, 1, 2, "e:charter_lectern", 'F'); v.put(3, 2, 10, "e:tally_board", 'F');
        v.sign(8, 4, -1, 'F', "PUBLIC", "SCALES", "one weight", "for everyone"); place("scales", v, 7, 6, 4);
        // The gate, more a frame for the view than a defence.
        for (int s : new int[] {-1, 1}) for (int x = 5; x <= 9; x++) for (int z = 45; z <= 49; z++) { boolean edge = x == 5 || x == 9 || z == 45 || z == 49, corner = (x == 5 || x == 9) && (z == 45 || z == 49); if (!edge) continue; for (int h = 1; h <= 9; h++) put(s * x, h, z, corner ? Hearth.BASALT : h == 5 ? Hearth.STRAP : h > 5 ? Hearth.HONEY : h == 3 && z == 47 && x == 9 ? "glass_pane" : Canvas.hash(x + h, z, 9) == 0 ? Hearth.MOSSY : Hearth.SHALE); }
        for (int s : new int[] {-1, 1}) { for (int i = 0; i < 3; i++) for (int x = 4 + i; x <= 10 - i; x++) for (int z = 44 + i; z <= 50 - i; z++) { boolean l = x == 4 + i, r = x == 10 - i, n = z == 44 + i, k = z == 50 - i; int sx = s * x; if (l || r || n || k) c.set(sx, 10 + i, z, "e:clay_tile_slope[facing=" + (n ? "south" : k ? "north" : l == s > 0 ? "east" : "west") + "]"); } c.set(s * 7, 13, 47, "e:clay_tiles"); c.set(s * 7, 14, 47, "waxed_lightning_rod"); c.set(s * 7, 6, 44, "e:keldran_banner[facing=north]"); c.set(s * 7, 6, 50, "e:keldran_banner[facing=south]"); }
        for (int x = -4; x <= 4; x++) for (int z = 46; z <= 48; z++) { c.set(x, 7, z, Hearth.STRAP); c.set(x, 8, z, z == 47 ? Hearth.HONEY : "e:iron_railing[facing=" + (z == 46 ? "north" : "south") + "]"); } c.set(0, 6, 47, Hearth.LAMP); c.set(-3, 6, 47, Hearth.LAMP); c.set(3, 6, 47, Hearth.LAMP); c.set(0, 7, 50, "air"); c.set(0, 7, 49, "e:sign_finishing[facing=west]");
        spot("gate", 0, 50, 0, 50);
    }
    /** Four posts, red oilcloth, and a counter to the street on the south side. */
    private void stall(String id, int x, int z, String[] goods, int n) {
        int g = c.ground(x, z);
        for (int a = 0; a < 4; a++) for (int b = 0; b < 3; b++) {
            c.street(x + a, z + b, false); boolean post = (a == 0 || a == 3) && b != 1;
            for (int y = 1; y <= 2; y++) if (post) c.set(x + a, g + y, z + b, "dark_oak_fence");
            c.set(x + a, g + 3, z + b, b == 1 ? n % 2 == 0 ? "red_wool" : "brown_wool" : "e:forge_awning[facing=" + (b == 0 ? "north" : "south") + "]");
        }
        for (int a = 1; a <= 2; a++) { c.set(x + a, g + 1, z + 2, "e:cedar_counter[facing=south]"); String what = goods[a - 1]; c.set(x + a, g + 2, z + 2, what + (turns(what) ? "[facing=south]" : "")); }
        c.set(x, g + 1, z + 1, n % 2 == 0 ? "e:root_crate" : "e:cargo_crate"); c.set(x + 3, g + 1, z + 1, n % 3 == 0 ? "e:salt_barrel" : "e:tool_barrel"); c.set(x + 1, g + 2, z + 1, "air");
        spot(id, x + 1, z + 4, x + 1, z);
    }

    /** The Assembly Forge: squat, warm, one great hearth in the middle, twelve equal benches on one side and everybody's business on the other. */
    private void assembly() {
        int w = 33, d = 14, m = 16; var f = lot("assembly", -16, -41, 2, w, d); var s = CIVIC;
        for (int a = 0; a < w; a++) for (int b = 0; b < d; b++) {
            boolean edge = a == 0 || b == 0 || a == w - 1 || b == d - 1; int along = a == 0 || a == w - 1 ? b : a; boolean pier = edge && (along % 4 == 0 || along == d - 1);
            f.put(a, 0, b, Hearth.BASALT); f.put(a, 1, b, edge ? Hearth.BASALT : (a / 2 + b / 2) % 2 == 0 ? Hearth.HONEY : "dark_oak_planks");
            for (int h = 2; h <= 8; h++) f.put(a, h, b, !edge ? "air" : h == 2 || pier ? f.hash(a + h, b, 7) == 0 ? Hearth.MOSSY : Hearth.BASALT : h == 8 ? Hearth.STRAP : h == 7 ? "waxed_cut_copper" : Hearth.wall(f, a, h, b, h < 5 ? Hearth.SHALE : Hearth.SMOKE, false));
            if (edge && !pier && along % 4 == 2 && !(b == 0 && Math.abs(a - m) < 3)) Hearth.window(f, a, 4, b, b == 0 ? 'F' : b == d - 1 ? 'B' : a == 0 ? 'L' : 'R', "oxide", 2);
        }
        for (int a = 0; a < w; a++) if (a % 4 == 0 && Math.abs(a - m) > 2) for (int h = 0; h <= 6; h++) f.put(a, h, -1, h == 6 ? "e:basalt_steps[facing=" + Canvas.SIDE[f.side('B')] + "]" : h == 0 ? Hearth.BASALT : f.hash(a, h, 5) == 0 ? Hearth.MOSSY : Hearth.BASALT);   // buttresses
        for (int b = 2; b < d - 1; b += 3) for (int a = 1; a < w - 1; a++) f.put(a, 8, b, Hearth.BEAM + "[axis=" + (f.side('R') % 2 == 0 ? "z" : "x") + "]");
        for (int a : new int[] {0, w - 1}) for (int b = 0; b < d; b++) for (int i = 0; i < Math.min(6, Math.min(b + 1, d - b)); i++) f.put(a, 9 + i, b, i == 3 && b == 6 ? "glass_pane" : Hearth.wall(f, a, 9 + i, b, Hearth.SMOKE, false));
        Hearth.roof(f, 8, false, -1, -1, w, d, s, 6); for (int a = 0; a < w; a++) for (int b : new int[] {0, d - 1}) f.put(a, 8, b, Hearth.STRAP); for (int a = 0; a < w; a++) f.put(a, 7, -1, "e:copper_gutter", 'F');
        for (int a = 1; a < w - 1; a++) for (int b = 1; b < d - 1; b++) if (Math.min(b + 1, d - b) > 1) f.put(a, 9, b, "air");
        // The great hearth: four piers, coals between them, and a stack that can be seen from everywhere in the valley.
        for (int a = m - 2; a <= m + 2; a++) for (int b = 5; b <= 9; b++) {
            boolean edge = Math.abs(a - m) == 2 || Math.abs(b - 7) == 2, corner = Math.abs(a - m) == 2 && Math.abs(b - 7) == 2;
            for (int h = 2; h <= 27; h++) f.put(a, h, b, corner ? h % 6 == 1 ? Hearth.STRAP : Hearth.BASALT : edge ? h == 2 ? "e:basalt_parapet[facing=" + Canvas.SIDE[f.side(b == 5 ? 'F' : b == 9 ? 'B' : a < m ? 'L' : 'R')] + "]" : h < 5 ? "air" : h == 20 && (a == m || b == 7) ? "e:forge_hearth[facing=" + Canvas.SIDE[f.side(b == 5 ? 'F' : b == 9 ? 'B' : a < m ? 'L' : 'R')] + "]" : h > 25 || h == 14 ? Hearth.BASALT : f.hash(a * 3 + h, b, 6) == 0 ? Hearth.BASALT : Hearth.KILN : h == 2 ? "e:forge_hearth[facing=" + Canvas.SIDE[f.side('F')] + "]" : h == 25 ? "campfire[lit=true,signal_fire=false]" : h == 24 ? Hearth.KILN : "air");
        }
        // The door, three wide, under the hammer.
        for (int a = m - 1; a <= m + 1; a++) { for (int h = 2; h <= 5; h++) f.put(a, h, 0, "air"); f.put(a, 6, 0, Hearth.STRAP); f.put(a, 1, -1, "e:basalt_steps", 'B'); } for (int a : new int[] {m - 2, m + 2}) { for (int h = 2; h <= 6; h++) f.put(a, h, 0, Hearth.BASALT); f.put(a, 4, -1, "e:wall_miners_lamp", 'F'); }
        f.put(m, 7, -1, "e:keldran_banner", 'F'); for (int a : new int[] {6, 10, 22, 26}) f.put(a, 6, -2, "e:keldran_banner", 'F');
        for (int a : new int[] {6, 10, 22, 26}) f.put(a, 6, -1, Hearth.BASALT); 
        for (int i = 0; i < 6; i++) { int a = 3 + i * 2; f.put(a, 2, 3, "e:craft_bench", 'B'); f.put(a, 2, 10, "e:craft_bench", 'F'); f.put(a, 4, 12, i % 2 == 0 ? "e:tally_board" : "e:pattern_board", 'F'); } String[] bench = {"mining", "smelting", "finishing", "masonry", "hauling", "household"}; for (int i = 0; i < 6; i++) f.put(3 + i * 2, 6, 11, "e:sign_" + bench[i], 'L');
        for (int a = 5; a <= 11; a++) for (int b = 6; b <= 7; b++) { f.put(a, 2, b, "e:cedar_table"); if ((a + b) % 4 == 0) f.put(a, 3, b, a == 5 || a == 9 ? "e:stacked_books" : "e:odd_bowls"); } f.put(8, 3, 6, "e:miners_lamp"); f.put(1, 2, 6, "e:cedar_stool"); f.put(1, 4, 6, "e:keldran_banner", 'R'); f.put(1, 4, 7, "e:keldran_banner", 'R'); f.put(2, 2, 12, "e:cedar_drawer_cabinet", 'F'); f.put(2, 2, 1, "e:firewood", 'B');
        for (int a = 6; a < w; a += 5) for (int b : new int[] {5, 8}) if (Math.abs(a - m) > 3) f.put(a, 7, b, Hearth.LAMP);
        line(f, 21, 24, 2, 4, 'F', "e:cedar_counter"); f.put(22, 3, 4, "e:stacked_books"); f.put(24, 3, 4, "e:miners_lamp"); line(f, 27, 30, 2, 3, 'F', "e:cedar_counter"); f.put(28, 3, 3, "e:merchant_balance", 'F'); line(f, 27, 30, 2, 9, 'F', "e:cedar_counter"); f.put(29, 3, 9, "e:stacked_books"); line(f, 20, 31, 2, 12, 'F', "e:cedar_drawer_cabinet", "bookshelf", "e:sealed_bin"); line(f, 20, 31, 3, 12, 'F', "", "bookshelf", ""); line(f, 20, 30, 4, 12, 'F', "e:tally_board", "", ""); f.put(31, 2, 6, "e:ceremonial_display_case", 'L'); f.put(31, 3, 7, "e:pattern_board", 'L'); for (int a : new int[] {19, 21, 23}) f.put(a, 2, 1, "e:cedar_bench", 'B');
        f.sign(m - 3, 4, -2, 'F', "ASSEMBLY", "FORGE", "No hand", "works alone"); f.put(m - 3, 4, -2, "air"); c.signs.removeLast(); f.sign(m - 2, 3, -1, 'F', "ASSEMBLY", "FORGE", "No hand", "works alone"); f.sign(m + 2, 3, -1, 'F', "Benches: left", "Petitions:", "right", "Fire: middle");
        place("assembly", f, m, 2, 6); int[] door = places.get("assembly").door(); for (var q : new Object[][] {{"petitions", 23, 5}, {"accounts", 29, 4}, {"witness", 29, 10}, {"delegates", 7, 5}}) spot((String) q[0], door[0], door[1], f.x((int) q[1], (int) q[2]), f.z((int) q[1], (int) q[2]));
        yard(f, 2);
    }

    // ---- Seamward and the High Sheds ----

    private void seamward() {
        // The way into the hill. Behind the bars it is no place for visitors.
        int g = 3 * RISE; area(-6, -82, 6, -67, 1);
        for (int z = -83; z >= -104; z--) for (int x = -4; x <= 4; x++) {
            if (z == -83) { int top = Math.max(c.ground(x, z), g + 8); c.ground(x, z, top); }
            boolean hollow = Math.abs(x) <= 2; if (z < -83) c.ground(x, z, Math.max(c.ground(x, z), g + 9));
            for (int y = g - 1; y <= g + 6; y++) { boolean room = hollow && y > g && y <= g + 4, set = z % 4 == -3;
                c.set(x, y, z, room ? set && Math.abs(x) == 2 ? Hearth.STRAP : "air" : hollow && y == g ? "gravel" : hollow && y == g + 5 && set ? Hearth.STRAP : Canvas.hash(x + y, z, 4) == 0 ? "cobbled_deepslate" : "deepslate"); }
            if (hollow && z % 8 == -3 && x == 0) c.set(x, g + 4, z, Hearth.LAMP);
            if (x == 0) c.set(x, g + 1, z, "rail[shape=north_south]");
            if (z == -96 && hollow) for (int y = 1; y <= 4; y++) c.set(x, g + y, z, "iron_bars");
        }
        for (int x = -5; x <= 5; x++) for (int y = 1; y <= 8; y++) { boolean post = Math.abs(x) == 3 || Math.abs(x) == 5, lintel = y == 6; c.set(x, g + y, -83, Math.abs(x) <= 2 && y <= 4 ? "air" : lintel || post ? Hearth.STRAP : y > 6 ? Hearth.HONEY : Hearth.BASALT); c.ground(x, -83, Math.max(c.ground(x, -83), g)); }
        c.set(0, g + 1, -83, "rail[shape=north_south]"); for (int z = -82; z <= -72; z++) put(0, 1, z, "rail[shape=north_south]"); put(0, 1, -78, "e:ore_cart[facing=east]"); put(0, 1, -73, "e:coal_cart[facing=east]"); c.set(0, g + 7, -82, "e:sign_mining[facing=west]"); for (int x : new int[] {-3, 3}) c.set(x, g + 4, -82, "e:wall_miners_lamp[facing=south]");
        for (int x : new int[] {-6, 6}) { put(x, 1, -80, "e:mine_props[facing=east]"); put(x, 2, -80, "e:mine_props[facing=east]"); put(x, 1, -78, "e:tool_barrel"); } put(5, 1, -81, "e:lamp_rack[facing=south]"); put(-5, 1, -81, "e:tally_board[facing=south]"); sign(4, -72, 0, "SEAMWARD", "no visitors", "behind the", "bars"); spot("mine", 2, -68, 3, -79);
        row(N, 3, 10, 1, "9:tools");
        // The safety bell.
        var b = lot("bell", 22, -76, 2, 7, 7); for (int h = 0; h <= 17; h++) for (int a = 0; a < 7; a++) for (int q = 0; q < 7; q++) { boolean edge = a == 0 || q == 0 || a == 6 || q == 6, corner = (a == 0 || a == 6) && (q == 0 || q == 6); f(b, a, h, q, h < 2 ? h == 1 && !edge ? "spruce_planks" : Hearth.BASALT : corner ? h < 13 ? Hearth.BASALT : Hearth.STRAP : !edge ? h == 12 ? Hearth.HONEY : "air" : h > 13 ? "air" : h == 13 ? "" : h == 12 || h == 6 ? Hearth.STRAP : h < 7 ? Hearth.SHALE : Hearth.wall(b, a, h, q, Hearth.SMOKE, false)); }
        for (int a = 0; a < 7; a++) for (int q = 0; q < 7; q++) if ((a == 0 || q == 0 || a == 6 || q == 6) && !((a == 0 || a == 6) && (q == 0 || q == 6))) b.put(a, 13, q, "e:iron_railing", q == 0 ? 'F' : q == 6 ? 'B' : a == 0 ? 'L' : 'R');
        for (int i = 0; i < 4; i++) for (int a = -1 + i; a <= 7 - i; a++) for (int q = -1 + i; q <= 7 - i; q++) { boolean l = a == -1 + i, r = a == 7 - i, n = q == -1 + i, k = q == 7 - i; if (l || r || n || k) b.put(a, 18 + i, q, "e:clay_tile_slope", n ? 'B' : k ? 'F' : l ? 'R' : 'L'); else if (i == 0) b.put(a, 18, q, Hearth.STRAP); } b.put(3, 22, 3, "e:clay_tiles"); b.put(3, 23, 3, "waxed_lightning_rod");
        b.put(3, 17, 3, "bell[attachment=ceiling]"); for (int h = 2; h <= 12; h++) b.put(1, h, 5, "ladder", 'F'); b.put(5, 2, 5, "e:lamp_rack", 'F'); b.put(5, 2, 1, "e:boot_rack", 'L'); b.put(5, 3, 3, "e:peg_board", 'L'); b.put(1, 2, 1, "e:harbour_rope_coil"); b.door(3, 0, 2, "dark_oak", false); b.put(3, 1, -1, "e:basalt_steps", 'B'); b.add(4, 4, -1, "e:wall_miners_lamp", 'F'); b.sign(2, 3, -1, 'F', "THE BELL", "is for", "every hand", ""); b.put(3, 5, 3, Hearth.LAMP); place("watch", b, 3, 3, 3);
        // Sorting sheds: what came out of the hill, by weight and by name.
        for (int i = 0; i < 2; i++) { var f = lot("sheds" + i, 34 + i * 20, -78, 2, 17, 11); Hearth.shed(f, 5, WORK, Hearth.CINDER); for (int a = 1; a < 16; a++) { if (a % 4 == 0) continue; f.put(a, 1, 9, (a / 4 + i) % 2 == 0 ? "e:iron_ore_bin" : "e:copper_ore_bin", 'F'); if (a % 4 != 2) f.put(a, 1, 5, a < 8 ? "e:smiths_bench" : "e:bar_stack", 'F'); } f.put(8, 1, 7, "e:ore_cart", 'L'); f.put(1, 1, 2, "e:freight_scale", 'R'); f.put(15, 1, 2, "e:charcoal_heap"); f.put(4, 2, 10, "e:tally_board", 'F'); f.put(12, 2, 10, "e:tally_board", 'F'); f.put(4, 1, 10, Hearth.BASALT); f.put(12, 1, 10, Hearth.BASALT); f.sign(4, 4, -1, 'F', "HIGH SHEDS", i == 0 ? "sorting" : "waiting to be", i == 0 ? "" : "sorted", ""); place(i == 0 ? "sheds" : "racks", f, 8, 8, 4); }
    }
    private static void f(Frame f, int a, int h, int b, String what) { if (!what.isEmpty()) f.put(a, h, b, what); }

    /** The four corners where the terraces turn: places for people rather than for houses. */
    private void corners() {
        // The Contract Circle: seats in a ring, nobody at the head.
        area(-56, -40, -43, -27, 1); for (int x = -56; x <= -43; x++) for (int z = -40; z <= -27; z++) { double r = Math.hypot(x + 49.5, z + 33.5); if (r > 6.8) { c.street(x, z, false); c.set(x, RISE, z, "grass_block"); if (Canvas.hash(x, z, 3) == 0) c.add(x, RISE + 1, z, "fern"); } }
        for (int i = 0; i < 8; i++) { double t = i * Math.PI / 4 + .39; int x = (int) Math.round(-49.5 + 5 * Math.cos(t)), z = (int) Math.round(-33.5 + 5 * Math.sin(t)); put(x, 1, z, "e:craft_bench[facing=" + (Math.abs(Math.cos(t)) > .7 ? Math.cos(t) > 0 ? "west" : "east" : Math.sin(t) > 0 ? "north" : "south") + "]"); }
        put(-50, 1, -34, Hearth.BASALT); put(-49, 1, -34, Hearth.BASALT); put(-50, 1, -33, Hearth.BASALT); put(-49, 1, -33, Hearth.BASALT); put(-50, 2, -34, "e:miners_lamp"); put(-49, 2, -33, "e:stacked_books"); area(-44, -29, -41, -25, 1); spot("contracts", -43, -27, -47, -33); greens.add(new int[] {-47, -31});
        // The tool yard, where the apprentices finish what the smithies began.
        area(43, -40, 57, -27, 1); area(41, -29, 44, -25, 1); for (int[] p : new int[][] {{46, -38}, {50, -38}, {54, -38}, {46, -32}, {54, -32}}) { put(p[0], 1, p[1], "e:smiths_bench[facing=north]"); put(p[0] + 1, 1, p[1], "e:tool_barrel"); } for (int x = 44; x <= 56; x++) { put(x, 1, -40, x % 4 == 0 ? Hearth.STRAP : Hearth.HONEY); put(x, 2, -40, x % 4 == 0 ? Hearth.STRAP : "e:peg_board[facing=south]"); if (x % 4 != 0) c.set(x, RISE + 2, -41, Hearth.HONEY); c.set(x, RISE + 3, -40, "e:forge_awning[facing=south]"); }
        put(50, 1, -34, "anvil[facing=east]"); put(50, 1, -32, "grindstone[face=floor,facing=south]"); put(57, 1, -35, "e:bar_rack[facing=west]"); put(57, 1, -34, "e:bar_stack[facing=west]"); put(57, 1, -30, "e:quench_trough[facing=west]"); put(50, 1, -29, "e:forge_hearth[facing=south]"); spot("toolyard", 45, -28, 48, -36); posts.add(new int[] {42, -25});
        // Memorial Steps: names, a lamp for each winter, and seats that look away from the noise.
        int g = 2 * RISE; area(-76, -60, -63, -47, 1); area(-65, -49, -61, -45, 1); for (int x = -76; x <= -63; x++) for (int z = -60; z <= -47; z++) if ((x < -72 || z < -56) && x < -64 && z < -48) { c.street(x, z, false); c.set(x, g, z, "moss_block"); if (Canvas.hash(x, z, 4) == 0) c.add(x, g + 1, z, new String[] {"lily_of_the_valley", "fern", "azure_bluet", "oxeye_daisy"}[Canvas.hash(z, x, 4)]); }
        for (int i = 0; i < 6; i++) { put(-71 + i, 1, -57, Hearth.BASALT); c.set(-71 + i, g + 2, -57, "e:name_stone[facing=south]"); put(-73, 1, -55 + i, Hearth.BASALT); c.set(-73, g + 2, -55 + i, "e:name_stone[facing=east]"); }
        put(-73, 1, -57, Hearth.BASALT); put(-73, 2, -57, Hearth.STRAP); put(-73, 3, -57, "e:miners_lamp"); for (int[] p : new int[][] {{-70, -52, 0}, {-68, -52, 0}, {-66, -54, 3}}) put(p[0], 1, p[1], "e:cedar_bench[facing=" + Canvas.SIDE[p[2]] + "]"); for (int x : new int[] {-72, -65}) { put(x, 1, -49, "e:stone_planter"); put(x, 2, -49, x < -70 ? "e:lavender" : "e:white_jasmine"); } sign(-64, -48, 6, "MEMORIAL", "STEPS", "sit as long", "as you like"); spot("memorial", -65, -47, -70, -55); greens.add(new int[] {-68, -50});
        // Timber for the props, stacked where the wind can reach it.
        area(61, -52, 76, -45, 1); var f = lot("timber", 64, -60, 2, 13, 7); Hearth.shed(f, 5, WARM, "spruce_planks"); for (int a = 1; a < 12; a++) if (a % 4 != 0) { f.put(a, 1, 4, "e:mine_props", a % 2 == 0 ? 'L' : 'F'); f.put(a, 1, 5, "e:firewood", 'F'); f.put(a, 2, 5, "e:firewood", 'F'); if (a % 3 == 0) f.put(a, 2, 4, "e:mine_props", 'F'); } f.sign(4, 4, -1, 'F', "TIMBER", "seasoned", "two winters", ""); place("timber", f, 6, 6, 2); put(74, 1, -50, "e:mine_props[facing=east]"); put(74, 1, -49, "e:mine_props[facing=east]"); put(73, 1, -50, "e:spare_wheel[facing=north]");
        // The lookout over the whole valley.
        area(-92, -78, -83, -67, 1); area(-85, -69, -81, -65, 1); for (int[] p : new int[][] {{-86, -72}, {-84, -74}}) put(p[0], 1, p[1], "e:cedar_bench[facing=south]"); greens.add(new int[] {-85, -69}); spot("lookout", -83, -67, -86, -70);
    }

    // ---- the Redbank ----

    private void redbank() {
        // The mill: a wheel on the stream, stones inside, bellows driven by the same shaft.
        var f = lot("mill", -66, 54, 0, 13, 7); Hearth.hall(f, 6, new Style(Hearth.FIELD, Hearth.SMOKE, "oxide", "spruce", Hearth.SIDE, "mossy"), "spruce_planks", 2, true, true);
        for (int a : new int[] {3, 9}) { f.put(a, 2, 4, "e:millstone"); f.put(a - 1, 2, 4, "e:open_grain_sack"); } line(f, 1, 11, 2, 5, 'F', "e:grain_sacks", "barrel[facing=up]", "", "e:strapped_timber", "", "", "e:strapped_timber", "", "e:great_bellows", "e:grain_sacks", "e:grain_sacks"); f.put(1, 2, 2, "e:tool_barrel"); f.put(11, 3, 3, "e:tally_board", 'L'); f.beam(6, 4, 4, Hearth.BEAM, 'B'); f.beam(6, 4, 5, Hearth.BEAM, 'B'); f.beam(6, 4, 3, Hearth.BEAM, 'B');
        f.sign(3, 4, -1, 'F', "REDBANK MILL", "Mera Stonehand", "built the", "wheel. Twice"); place("mill", f, 6, 6, 2);
        for (int x = -65; x <= -55; x++) for (int y = -3; y <= 7; y++) { double r = Math.hypot(x + 60, y - 2); if (r > 5.4) continue; boolean rim = r > 4.3, spoke = x == -60 || y == 2 || Math.abs(x + 60) == Math.abs(y - 2); for (int z = 63; z <= 64; z++) if (rim || spoke && z == 63) c.set(x, y, z, rim ? (x + y) % 2 == 0 ? Hearth.STRAP : Hearth.SMOKED : r < 1 ? "waxed_cut_copper" : "stripped_spruce_log"); } for (int z = 61; z <= 63; z++) c.set(-60, 2, z, Hearth.BEAM + "[axis=z]"); 
        // Clean water goes north of the wall, used water south of it. The testers write down which is which.
        var o = lot("waterhouse", -36, 54, 0, 9, 7); Hearth.shell(o, 2, new Style(Hearth.SHALE, Hearth.SMOKE, "amber", "birch", Hearth.GABLE, "mossy"), "birch_planks", true, true); line(o, 1, 4, 2, 5, 'F', "e:vessel_shelf", "e:sealed_jars", "e:vessel_shelf", "e:cedar_counter"); f.put(1, 2, 5, "e:grain_sacks", 'F'); o.put(1, 3, 3, "e:tally_board", 'R'); o.put(1, 2, 1, "water_cauldron[level=3]"); o.put(1, 2, 3, "e:writing_desk", 'R'); o.put(4, 4, 3, Hearth.LAMP); o.bed(1, 6, 1, "blue", 'F'); o.put(3, 6, 5, "e:cedar_wardrobe", 'F'); o.put(4, 8, 3, Hearth.LAMP); o.sign(6, 3, -1, 'F', "WATER", "FELLOWSHIP", "we write it", "all down"); place("waterhouse", o, 4, 4, 3);
        var t = lot("troughs", -51, 54, 0, 13, 5); Hearth.shed(t, 4, REST, Hearth.SHALE); for (int a = 1; a < 12; a++) if (a % 4 != 0 && a != 6) t.put(a, 1, 2, "e:wash_trough", 'F'); t.put(1, 1, 3, "e:wicker_basket"); t.put(9, 1, 3, "e:folded_linen"); t.sign(4, 3, -1, 'F', "WASHING", "clean side:", "left", "really left"); place("troughs", t, 6, 6, 1);
        for (int x = -51; x <= -28; x++) for (int z = 59; z <= 60; z++) if (c.get(x, 0, z).isEmpty() && c.ground(x, z) == 0 && taken(x, z) == null) c.set(x, 0, z, "grass_block");
        // Three ponds where the clay settles, each paler than the last.
        String[] mud = {"red_terracotta", "terracotta", "clay"};
        for (int i = 0; i < 3; i++) for (int x = -78 + i * 11; x <= -69 + i * 11; x++) for (int z = 73; z <= 80; z++) {
            boolean rim = x == -78 + i * 11 || x == -69 + i * 11 || z == 73 || z == 80;
            if (rim) { c.set(x, 0, z, Hearth.SHALE); c.set(x, -1, z, Hearth.SHALE); if ((x + z) % 5 == 0) c.add(x, 1, z, "cobbled_deepslate_slab[type=bottom]"); }
            else { c.ground(x, z, -2); wet(x, z, true); c.set(x, -2, z, mud[i]); c.set(x, -1, z, "water"); }
        }
        for (int i = 0; i < 2; i++) { int x = -68 + i * 11; for (int k : new int[] {77}) { c.set(x, -1, k, "water"); c.set(x, 0, k, "spruce_trapdoor[facing=north,half=bottom]"); c.set(x - 1, -1, k, "water"); c.set(x, -2, k, Hearth.SHALE); c.set(x - 1, 0, k, "spruce_trapdoor[facing=north,half=bottom]"); } }
        area(-80, 81, -45, 83, 2); for (int z = 72; z <= 83; z++) for (int x = -81; x <= -79; x++) pave(x, z, 2); sign(-57, 82, 0, "USED WATER", "do not drink", "do not wade", "do not dare"); spot("ponds", -62, 82, -62, 82); for (int[] p : new int[][] {{-66, 82}, {-55, 82}}) put(p[0], 1, p[1], "e:tool_barrel");
    }

    /** Stores on the town side of the stream, east of the gate. */
    private void southBank() {
        var f = lot("granary", 12, 54, 0, 15, 6); Hearth.hall(f, 5, new Style(Hearth.BASALT, Hearth.HONEY, "oxide", "dark_oak", Hearth.SIDE, "clay"), "spruce_planks", 2, true, true); line(f, 1, 13, 2, 4, 'F', "e:sealed_bin", "e:grain_sacks", "e:sealed_bin", "e:grain_sacks", "e:open_grain_sack"); line(f, 1, 13, 3, 4, 'F', "e:sealed_bin", "", "e:sealed_bin", "", ""); f.put(1, 2, 2, "e:freight_scale", 'R'); f.put(13, 3, 2, "e:tally_board", 'L'); f.put(13, 2, 1, "e:salt_barrel"); f.sign(4, 4, -1, 'F', "RESERVE", "for bad years", "not for", "bad moods"); place("granary", f, 7, 7, 2);
        var h = lot("home cooper", 31, 54, 0, 9, 6); Hearth.shell(h, 2, Style.of(9), "spruce_planks", true, true); Hearth.home(h, 2, Style.of(9), 9); String id = "home" + homes.size(); homes.add(id); place(id, h, 4, 4, 1);
        var k = lot("home smelter", 51, 54, 0, 9, 6); Hearth.shell(k, 2, Style.of(12), "spruce_planks", true, true); Hearth.home(k, 2, Style.of(12), 12); id = "home" + homes.size(); homes.add(id); place(id, k, 4, 4, 1);
    }

    // ---- the East Track ----

    private void eastTrack() {
        var f = lot("depot", 10, 90, 0, 17, 13); Hearth.hall(f, 6, new Style(Hearth.FIELD, Hearth.HONEY, "oxide", "dark_oak", Hearth.SIDE, "clay"), "cobbled_deepslate", 5, true, true);
        for (int a = 1; a < 16; a++) for (int b = 7; b <= 11; b++) { if (a > 6 && a < 10 || b == 9 && a != 1 && a != 15) continue; int r = f.hash(a, b, 8); f.put(a, 2, b, new String[] {"e:cargo_crate", "e:cargo_stack", "e:grain_sacks", "e:bar_stack", "e:cargo_crate", "e:rivet_keg", "e:salt_barrel", "e:mine_props"}[r], 'F', r == 1 || r == 2 || r == 3 || r == 7); if (r == 0 || r == 4) f.put(a, 3, b, r == 0 ? "e:cargo_crate" : "e:miners_lamp"); }
        line(f, 1, 3, 2, 3, 'F', "e:cedar_counter"); f.put(2, 3, 3, "e:stacked_books"); f.put(1, 3, 5, "e:route_board", 'R'); f.put(1, 3, 6, "e:route_board", 'R'); f.put(15, 2, 2, "e:freight_scale", 'L'); f.put(15, 2, 4, "e:spare_wheel", 'L'); f.sign(4, 4, -1, 'F', "DEPOT", "Harth desk", "and every", "other cart"); f.put(13, 5, -1, "e:sign_hauling", 'L'); place("depot", f, 8, 2, 5);
        var i = lot("axle", 31, 90, 0, 15, 11); Hearth.shell(i, 2, new Style(Hearth.SHALE, Hearth.SMOKE, "amber", "mangrove", Hearth.CROSS, "clay"), Hearth.HONEY, true, true);
        line(i, 1, 6, 2, 7, 'F', "e:cedar_counter"); i.put(3, 3, 7, "e:odd_bowls"); line(i, 1, 5, 2, 9, 'F', "smoker", "e:stew_pot", "barrel[facing=up]", "barrel[facing=up]", "e:root_crate"); for (int[] p : new int[][] {{3, 3}, {10, 3}, {10, 6}}) { i.put(p[0], 2, p[1], "e:cedar_table"); i.put(p[0], 3, p[1], "e:odd_bowls"); i.put(p[0] - 1, 2, p[1], "e:cedar_stool"); i.put(p[0] + 1, 2, p[1], "e:cedar_stool"); } i.put(7, 4, 5, Hearth.LAMP); i.put(1, 2, 1, "e:boot_rack", 'R');
        for (int a = 1; a <= 9; a += 2) { i.bed(a, 6, 1, a % 4 == 1 ? "green" : "brown", 'F'); i.bed(a, 6, 8, "gray", 'B'); } i.put(7, 8, 5, Hearth.LAMP); line(i, 2, 9, 6, 5, 'F', "e:patchwork_rug"); Hearth.chimney(i, 0, 4, 2, 2, 15); i.sign(4, 3, -1, 'F', "THE LONG", "AXLE", "beds for", "drivers"); place("axle", i, 7, 3, 8);
        var w = lot("wheelwright", 50, 90, 0, 11, 11); Hearth.hall(w, 5, WORK, "spruce_planks", 5, true, true); line(w, 1, 9, 2, 9, 'F', "e:spare_wheel", "e:spare_wheel", "e:mine_props", "e:smiths_bench", "e:smiths_bench", "crafting_table", "e:mine_props", "e:spare_wheel", "e:spare_wheel"); line(w, 3, 7, 3, 9, 'F', "e:peg_board"); w.put(1, 2, 4, "e:spare_wheel", 'R'); w.put(9, 2, 4, "e:hide_frame", 'L'); w.put(9, 2, 6, "e:tool_barrel"); w.put(1, 2, 6, "e:forge_hearth", 'R'); wagon(5 + 50, 95, 0, false); w.sign(2, 4, -1, 'F', "WHEELS &", "HARNESS", "round again", "by noon"); place("wheelwright", w, 3, 3, 7);
        // Pens, a trough, hay, and wagons that are always about to leave.
        for (int x = 66; x <= 82; x++) for (int z = 92; z <= 104; z++) { boolean rim = x == 66 || x == 82 || z == 92 || z == 104 || x == 74; c.set(x, 0, z, Canvas.hash(x, z, 3) == 0 ? "coarse_dirt" : Canvas.hash(x, z, 3) == 1 ? "packed_mud" : "grass_block"); if (rim) put(x, 1, z, z == 92 && (x == 70 || x == 78) ? "spruce_fence_gate[facing=north]" : "spruce_fence"); else if (Canvas.hash(z, x, 22) == 0) put(x, 1, z, "hay_block[axis=y]"); } for (int x : new int[] {68, 76}) { put(x, 1, 103, "water_cauldron[level=3]"); put(x + 1, 1, 103, "hay_block[axis=y]"); put(x + 1, 2, 103, "hay_block[axis=x]"); }
        spot("pens", 70, 89, 70, 90); area(66, 89, 82, 91, 2);
        area(8, 74, 44, 83, 2); wagon(14, 78, 1, true); wagon(24, 76, 1, true); wagon(34, 79, 1, false); for (int[] p : new int[][] {{11, 75}, {12, 75}, {29, 82}, {30, 82}, {40, 75}, {41, 76}}) put(p[0], 1, p[1], p[0] % 2 == 0 ? "e:cargo_stack[facing=south]" : "e:cargo_crate");
        spot("wagons", 9, 82, 10, 81); sign(8, 83, 8, "EAST TRACK", "Veyr: ask the", "wagoner", "Harth: walk"); posts.add(new int[] {60, 86}); put(43, 1, 75, "e:spare_wheel[facing=south]"); put(42, 1, 75, "e:spare_wheel[facing=south]"); spot("track", 40, 86, 40, 86);
    }
    /** A heavy wagon, four wheels, with or without its cloth. {@code way} 0: it points along z, 1: along x. */
    private void wagon(int x, int z, int way, boolean cloth) {
        int g = c.ground(x, z) + (taken(x, z) != null ? 1 : 0);
        for (int i = 0; i < 6; i++) for (int j = -1; j <= 1; j++) {
            int px = way == 1 ? x + i : x + j, pz = way == 1 ? z + j : z + i; c.street(px, pz, false); String s = way == 1 ? j < 0 ? "north" : "south" : j < 0 ? "west" : "east";
            if (Math.abs(j) == 1 && (i == 1 || i == 4)) c.set(px, g + 1, pz, "e:spare_wheel[facing=" + (way == 1 ? j < 0 ? "north" : "south" : j < 0 ? "west" : "east") + "]"); else if (j == 0) c.set(px, g + 1, pz, i == 1 || i == 4 ? Hearth.BEAM + "[axis=" + (way == 1 ? "z" : "x") + "]" : "spruce_slab[type=top]");
            c.set(px, g + 2, pz, j == 0 ? i == 0 || i == 5 ? Hearth.HONEY : i % 2 == 0 ? "e:cargo_crate" : "e:grain_sacks[facing=north]" : "e:iron_railing[facing=" + s + "]"); if (Math.abs(j) == 1 && i != 1 && i != 4) c.set(px, g + 1, pz, "spruce_slab[type=top]");
            if (cloth) { c.set(px, g + 3, pz, j == 0 ? "air" : "white_wool"); if (j == 0) c.set(px, g + 4, pz, "white_wool"); else if (i == 0 || i == 5) c.set(px, g + 4, pz, "spruce_slab[type=bottom]"); if (j == 0) c.set(px, g + 3, pz, "e:folded_linen"); }
        }
    }

    // ---- the Shale Garden ----

    private void shaleGarden() {
        String[] crop = {"potatoes[age=7]", "carrots[age=7]", "beetroots[age=3]", "wheat[age=7]", "potatoes[age=4]", "carrots[age=5]"}; int n = 0;
        for (int[] p : new int[][] {{-40, 88, 12, 7}, {-26, 88, 12, 7}, {-40, 97, 12, 7}, {-26, 97, 12, 7}, {-38, 73, 13, 8}, {-22, 73, 13, 8}}) bed(p[0], p[1], p[2], p[3], crop[n++ % crop.length]);
        for (int[] p : new int[][] {{-94, 32, 10, 9}, {-82, 32, 9, 9}, {-71, 32, 8, 9}}) bed(p[0], p[1], p[2], p[3], crop[n++ % crop.length]);
        // The seed house: glass on a low wall, warm when the ridge is white.
        var f = lot("seeds", -56, 88, 0, 13, 9); for (int a = 0; a < 13; a++) for (int b = 0; b < 9; b++) { boolean edge = a == 0 || b == 0 || a == 12 || b == 8, post = edge && (a % 4 == 0 || b % 4 == 0) && (a % 4 == 0 && (b == 0 || b == 8) || b % 4 == 0 && (a == 0 || a == 12)); f.put(a, 0, b, Hearth.SHALE); f.put(a, 1, b, edge ? Hearth.SHALE : "e:honey_planks"); for (int h = 2; h <= 4; h++) f.put(a, h, b, !edge ? "air" : post ? Hearth.STRAP : h == 2 ? Hearth.SHALE : "glass_pane"); int up = Math.min(b, 8 - b); for (int h = 5; h <= 5 + up; h++) f.put(a, h, b, h == 5 + up ? a % 4 == 0 ? "dark_oak_stairs[facing=" + Canvas.SIDE[f.side(b < 4 ? 'B' : 'F')] + "]" : "glass" : a == 0 || a == 12 ? "glass" : "air"); if (b == 4) f.put(a, 9, b, "dark_oak_slab[type=top]"); }
        for (int a : new int[] {2, 3, 5, 7, 9, 10}) for (int b : new int[] {3, 6}) { f.put(a, 2, b, "e:stone_planter"); f.put(a, 3, b, new String[] {"e:lavender", "e:white_jasmine", "e:garden_hosta", "e:hibiscus"}[(a + b) % 4]); } f.put(1, 2, 1, "e:cedar_drawer_cabinet", 'R'); f.put(11, 2, 1, "e:cedar_counter", 'L'); f.put(11, 3, 1, "e:spice_jar_tray", 'L'); f.put(11, 2, 7, "composter[level=6]"); f.put(6, 5, 4, Hearth.LAMP); f.put(6, 5, 4, "air"); f.door(6, 0, 2, "birch", false); f.put(6, 1, -1, "e:basalt_steps", 'B'); f.sign(4, 2, -1, 'F', "SEED KEEPER", "it grows or", "we learn", ""); place("seeds", f, 6, 6, 4);
        // Goats, or at least everything they need.
        for (int x = -96; x <= -84; x++) for (int z = 15; z <= 26; z++) { boolean rim = x == -96 || x == -84 || z == 15 || z == 26; if (rim) put(x, 1, z, x == -84 && z == 20 ? "spruce_fence_gate[facing=east]" : "spruce_fence"); } for (int x = -95; x <= -92; x++) for (int z = 16; z <= 18; z++) { put(x, 3, z, "e:mossy_clay_tiles"); if ((x == -95 || x == -92) && z != 17) for (int h = 1; h < 3; h++) put(x, h, z, Hearth.STRAP); } put(-94, 1, 16, "hay_block[axis=y]"); put(-93, 1, 16, "hay_block[axis=y]"); put(-87, 1, 24, "water_cauldron[level=3]"); put(-88, 1, 24, "e:open_grain_sack"); area(-83, 19, -83, 21, 1); spot("goats", -82, 20, -83, 20); fields.add(new int[] {-83, 20});
        // Rain tanks, and three cottages along the path.
        for (int x : new int[] {-70, -66}) { for (int a = 0; a < 3; a++) for (int b = 0; b < 3; b++) for (int h = 1; h <= 4; h++) put(x + a, h, 89 + b, a == 1 && b == 1 ? h == 4 ? "water" : Hearth.SMOKED : h == 4 && a != 1 && b != 1 ? "spruce_slab[type=bottom]" : h == 2 ? Hearth.STRAP : Hearth.SMOKED); } sign(-67, 88, 8, "RAIN", "fell on", "everybody", "");
        int[][] at = {{-78, 90}, {-12, 90}, {-78, 100}}; for (int i = 0; i < 2; i++) { int k = 40 + i; var s = Style.of(k); var h = lot("home farm" + i, at[i][0], 89, 0, 7, 9); Hearth.shell(h, 2, s, "spruce_planks", true, true); Hearth.home(h, 2, s, k); String id = "home" + homes.size(); homes.add(id); place(id, h, 3, 3, 4); }
        greens.add(new int[] {-10, 85}); greens.add(new int[] {20, 86}); greens.add(new int[] {-60, 85}); greens.add(new int[] {0, 16}); greens.add(new int[] {-81, -20}); greens.add(new int[] {-61, 0});
    }
    /** A bed between low walls of shale, with a scarecrow in one of them. */
    private void bed(int x0, int z0, int w, int d, String crop) {
        int g = c.ground(x0, z0);
        for (int x = x0; x < x0 + w; x++) for (int z = z0; z < z0 + d; z++) {
            boolean rim = x == x0 || x == x0 + w - 1 || z == z0 || z == z0 + d - 1; if (c.street(x, z) || taken(x, z) != null || c.ground(x, z) != g) continue; taken[(z - MIN) * SIDE + x - MIN] = "bed";
            if (rim) { c.set(x, g, z, Hearth.SHALE); if ((x + z) % 7 == 0) c.set(x, g + 1, z, "cobbled_deepslate_slab[type=bottom]"); }
            else if ((z - z0) % 4 == 3) { c.set(x, g, z, "water"); c.set(x, g + 1, z, "spruce_trapdoor[facing=north,half=bottom]"); c.set(x, g - 1, z, Hearth.SHALE); }
            else { c.set(x, g, z, "farmland[moisture=7]"); c.set(x, g + 1, z, crop); }
        }
        int x = x0 + w / 2, z = z0 + 1; c.set(x, g, z, "dirt"); c.set(x, g + 1, z, "spruce_fence"); c.set(x, g + 2, z, "hay_block[axis=y]"); c.set(x, g + 3, z, "carved_pumpkin[facing=south]");
        for (int r = 1; r < 12; r++) { int[] near = null; for (int[] q : new int[][] {{x0 + w / 2, z0 - r}, {x0 + w / 2, z0 + d - 1 + r}, {x0 - r, z0 + d / 2}, {x0 + w - 1 + r, z0 + d / 2}}) if (c.street(q[0], q[1])) near = q; if (near != null) { fields.add(near); break; } }
    }

    // ---- lamps, lost things, trees ----

    private void furniture() {
        for (int k = 0; k < 3; k++) for (int i = -90; i <= 70; i += 11) {
            int o = WIDE + k * DEEP + 4, n = -NORTH - k * DEEP - 4;
            if (Math.abs(i) < o && !(k == 0 && Math.abs(i) < 9) && !(k == 2 && Math.abs(i) < 8)) light(i, n); if (i > n && terraces(i) > k) { light(-o, i); if (k < 2) light(o, i); }
        }
        for (int[] p : new int[][] {{-25, -10}, {25, -10}, {-10, -5}, {10, -5}, {-25, 8}, {25, 8}, {-9, 18}, {9, 18}, {-5, 30}, {5, 30}, {-25, 30}, {25, 30}, {-20, 42}, {20, 42}, {-4, 72}, {4, 72}, {-4, 82}, {4, 90}, {-4, 100}, {4, 104}}) light(p[0], p[1]);
        for (int x = -78; x <= 60; x += 13) if (Math.abs(x) > 9) light(x, 50); for (int x = 14; x <= 104; x += 14) light(x, 83); for (int x = -74; x <= -8; x += 13) light(x, 87);
        for (int[] p : new int[][] {{-5, -24}, {5, -24}, {-5, 44}, {5, 44}, {3, 72}, {-41, 20}, {41, 20}, {-61, -10}, {61, -10}, {-24, -45}, {8, -65}, {-8, -6}, {-81, -30}, {-45, 72}}) posts.add(p);
        // Things that stand at the edges of the streets because somebody will need them again tomorrow.
        for (int x = -96; x <= 78; x++) for (int z = -80; z <= 44; z++) {
            int d = depth(x, z), o = (d - 1) % DEEP; if (d <= 0 || o != 4 || !c.free(x, c.ground(x, z) + 1, z) || c.street(x, z) || taken(x, z) != null || Canvas.hash(x, z, 13) != 0) continue;
            boolean work = x > 40; int k = Canvas.hash(z, x, 6); c.set(x, c.ground(x, z) + 1, z, work ? new String[] {"e:rivet_keg", "e:bar_stack[facing=south]", "e:charcoal_heap", "e:tool_barrel", "e:spare_wheel[facing=north]", "e:cargo_crate"}[k] : new String[] {"e:stone_planter", "barrel[facing=up]", "e:firewood[facing=east]", "e:root_crate", "e:cedar_bench[facing=south]", "e:wicker_basket"}[k]);
            if (!work && k == 0) c.add(x, c.ground(x, z) + 2, z, new String[] {"e:lavender", "e:garden_hosta", "e:hibiscus"}[Canvas.hash(x + z, x, 3)]);
        }
    }
    private void light(int x, int z) { for (int[] q : new int[][] {{0, 0}, {0, 1}, {1, 0}, {-1, 0}, {0, -1}}) { int px = x + q[0], pz = z + q[1]; if (taken(px, pz) == null && c.free(px, c.ground(px, pz) + 1, pz) && c.free(px, c.ground(px, pz) + 4, pz) && !wet(px, pz) && !door(px, pz)) { c.street(px, pz, false); Hearth.lamp(c, px, pz); return; } } }
    private boolean door(int x, int z) { for (var p : places.values()) if (Math.abs(p.door()[0] - x) + Math.abs(p.door()[1] - z) < 3) return true; return false; }

    private void trees() {
        for (int x = MIN + 4; x < MAX - 3; x += 6) for (int z = MIN + 4; z < MAX - 3; z += 6) {
            int px = x + Canvas.hash(x, z, 5) - 2, pz = z + Canvas.hash(z, x, 5) - 2, g = c.ground(px, pz); boolean wild = !built(px, pz) && pz <= 50, side = pz > 50 && Math.abs(px) > 84, south = pz > 70 && !side;
            if (taken(px, pz) != null || wet(px, pz) || !(wild && g < 33 || side || south) || Canvas.hash(px, pz, 10) < (south ? 7 : wild ? 3 : 2)) continue;
            boolean near = false; for (int dx = -3; dx <= 3; dx++) for (int dz = -3; dz <= 3; dz++) near |= c.street(px + dx, pz + dz) || taken(px + dx, pz + dz) != null || wet(px + dx, pz + dz) || Math.abs(dx) < 2 && Math.abs(dz) < 2 && Math.abs(c.ground(px + dx, pz + dz) - g) > 3; if (near || Math.abs(px) < 7 && pz < -80) continue;
            Hearth.tree(c, px, pz, wild ? 0 : side ? Canvas.hash(px, pz, 3) == 0 ? 1 : 0 : Canvas.hash(px, pz, 3) == 0 ? 2 : 1);
        }
        for (int[] p : new int[][] {{-49, -40}, {-88, -76}, {-67, 38}, {-73, 20}, {-67, 16}, {-76, 16}, {-70, 24}, {66, 33}, {-66, -58}, {-34, 47}, {-22, 47}, {-14, 47}, {16, 47}, {26, 47}, {36, 47}, {-10, 57}, {-20, 58}, {-12, 74}}) if (taken(p[0], p[1]) == null) Hearth.tree(c, p[0], p[1], p[0] > 60 || p[0] < -80 ? 0 : p[1] > 40 && p[1] < 50 ? 1 : 2);
        // The yard for slag and stone, on the eastern ledge.
        for (int x = 64; x <= 77; x++) for (int z = 30; z <= 43; z++) if (!c.street(x, z) && c.free(x, RISE + 1, z)) { c.set(x, RISE, z, Canvas.hash(x, z, 3) == 0 ? "gravel" : Hearth.CINDER); double r = Math.min(Math.hypot(x - 68, z - 40), Math.hypot(x - 74, z - 34)); if (r < 3.4) for (int h = 1; h <= 3.6 - r; h++) c.set(x, RISE + h, z, x < 71 ? Canvas.hash(x + h, z, 2) == 0 ? "blackstone" : "tuff" : Canvas.hash(x + h, z, 2) == 0 ? Hearth.FIELD : Hearth.SHALE); }
    }

    // ---- last ----

    /** The skin of everything that nobody has covered yet: grass, rock, snow, and the walls that hold the terraces. */
    private void last() {
        for (int x = MIN; x <= MAX; x++) for (int z = MIN; z <= MAX; z++) {
            int g = c.ground(x, z), low = g; boolean city = built(x, z) || c.street(x, z);
            for (int i = 0; i < 4; i++) if (c.in(x + Canvas.DX[i], z + Canvas.DZ[i])) low = Math.min(low, c.ground(x + Canvas.DX[i], z + Canvas.DZ[i]));
            if (wet(x, z)) continue;
            boolean steep = g - low >= 2;
            if (c.get(x, g, z).isEmpty()) {
                int k = Canvas.hash(x, z, 12);
                c.set(x, g, z, steep ? city ? Hearth.SHALE : rock(x, g, z) : !city && g > 31 + Canvas.hash(x / 3, z / 3, 6) ? "snow_block" : !city && g > 15 && k < 4 ? rock(x, g, z) : low < 0 && k < 6 ? "gravel" : "grass_block");
                if (c.get(x, g, z).equals("grass_block")) { if (k < 5) c.add(x, g + 1, z, k < 3 ? "short_grass" : k == 3 ? "fern" : new String[] {"oxeye_daisy", "azure_bluet", "cornflower", "dandelion"}[Canvas.hash(z, x, 4)]); }
            }
            if (BURY.contains(c.get(x, g + 1, z)) && c.get(x, g, z).equals("grass_block")) c.set(x, g, z, "dirt");   // no grass grows under a wall
            if (steep && city && g > 0 && !c.street(x, z) && taken(x, z) == null && c.free(x, g + 1, z)) parapet(x, z, g);
            for (int y = Math.max(low, Canvas.LOW); y < g; y++) if (c.get(x, y, z).isEmpty()) c.set(x, y, z, wall(x, y, z, city, low));
        }
    }
    private static final java.util.Set<String> BURY = java.util.Set.of(Hearth.BASALT, Hearth.MOSSY, Hearth.SHALE, Hearth.KILN, Hearth.STRAP, Hearth.SMOKED, "hay_block[axis=y]", "hay_block[axis=x]", "hay_block[axis=z]", "barrel[facing=up]");
    /** The terraces stand on basalt, with a band of shale at every man's height and moss where the water runs out. */
    private static String wall(int x, int y, int z, boolean city, int low) {
        if (!city) return rock(x, y, z);
        int k = Canvas.hash(x * 3 + y, z * 3, 9); boolean pier = Math.floorMod(x + z, 7) == 0;
        return pier ? Hearth.BASALT : Math.floorMod(y, RISE) == RISE - 1 ? Hearth.SHALE : Math.floorMod(y, RISE) < 3 && k < 3 ? Hearth.MOSSY : k == 8 ? Hearth.FIELD : k < 5 ? Hearth.BASALT : Hearth.FIELD;
    }
    private void parapet(int x, int z, int g) {
        for (int i : new int[] {2, 1, 3, 0}) if (c.in(x + Canvas.DX[i], z + Canvas.DZ[i]) && g - c.ground(x + Canvas.DX[i], z + Canvas.DZ[i]) >= 2) {
            c.add(x, g + 1, z, "e:basalt_parapet[facing=" + Canvas.SIDE[i] + "]");
            int k = Canvas.hash(x, z, 9); if (k == 0) c.add(x, g + 2, z, "e:ceramic_flower_box[facing=" + Canvas.SIDE[i] + "]"); return;
        }
    }
    private static String rock(int x, int y, int z) { int k = (Canvas.hash(x / 3, z / 3 + y / 2, 5) + Canvas.hash(x + y, z, 3)) % 7; return k < 2 ? "deepslate" : k < 4 ? "smooth_basalt" : k == 4 ? "tuff" : k == 5 ? "cobbled_deepslate" : y > 8 ? "stone" : "mossy_cobblestone"; }

    /** Checks without a world: nothing overlaps, and every door can be reached from the square. */
    @Override public String check() { return test("Keldran", new int[] {0, 12}, "clinic", "kitchen", "assembly"); }
    public static void main(String[] a) { System.out.println(get().check()); }
}
