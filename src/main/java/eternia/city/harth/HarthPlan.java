package eternia.city.harth;

import eternia.city.harth.Timber.Style;
import eternia.city.town.Canvas;
import eternia.city.town.Canvas.Frame;
import eternia.city.town.Plan;
import java.util.ArrayList;
import java.util.List;

/**
 * Harth, the Free Charter of the Crossroads, from docs/lore/HARTH.md. Nobody planned it: three roads from the north, the west and
 * the south-east meet under the round roof of the Exchange at 0, 0, and everything else stands wherever a road or a lane goes by.
 * So the plan names the roads and says roughly where a house belongs; {@link #near} finds the nearest spot that fits, levels it
 * and turns the house to its road. A brook crosses the west side, and woods close in from all sides. How to add to it: docs/HARTH.md.
 */
public final class HarthPlan extends Plan {
    /** The top block of the brook, seen from the Exchange's floor at {@link #SQUARE}. */
    public static final int WATER = -2, SQUARE = 2;
    private static final int PLAZA = 24;
    private static HarthPlan plan;
    /** Drawn once; kept for the people, who find their way by it. */
    public static synchronized HarthPlan get() { if (plan == null) plan = new HarthPlan(); return plan; }

    /** A way with bends: the points it goes through, half its width, its paving. */
    private record Road(String id, double half, int kind, int[]... points) {}
    private static final List<Road> ROADS = List.of(
        new Road("north", 2.6, 0, p(0, -10), p(3, -34), p(17, -62), p(12, -88), p(20, -112)),
        new Road("west", 2.6, 0, p(-10, 3), p(-38, 9), p(-66, -2), p(-88, 6), p(-112, -2)),
        new Road("southeast", 2.6, 0, p(8, 9), p(26, 32), p(54, 48), p(66, 78), p(88, 95), p(96, 112)),
        new Road("mossgate", 1.7, 1, p(-52, 5), p(-62, -26), p(-50, -56), p(-22, -72), p(14, -70)),
        new Road("orchard", 1.7, 1, p(-72, 0), p(-74, 32), p(-56, 60), p(-22, 72), p(18, 66), p(50, 47)),
        new Road("flint", 1.7, 1, p(12, -52), p(42, -46), p(70, -30), p(80, -2), p(74, 28), p(52, 46)),
        new Road("stones", 1.7, 1, p(12, -2), p(38, -8), p(60, -6), p(80, -4)),
        new Road("lantern", 1.7, 1, p(0, 12), p(-6, 34), p(2, 54), p(-2, 70)),
        new Road("mill", 1.4, 2, p(-22, -72), p(-30, -92), p(-52, -100), p(-78, -92)),
        new Road("grove", 1.4, 2, p(-22, 72), p(-28, 92), p(-4, 100), p(30, 94), p(44, 78), p(62, 68)),
        new Road("brookside", 1.4, 3, p(-31, 10), p(-29, 28), p(-22, 44), p(-3, 46)));
    private static final int[][] BROOK = {p(-60, -84), p(-44, -74), p(-36, -52), p(-44, -30), p(-37, -8), p(-43, 14), p(-38, 38), p(-46, 58), p(-44, 80)};
    private static int[] p(int x, int z) { return new int[] {x, z}; }

    private final boolean[] water = new boolean[SIDE * SIDE], flat = new boolean[SIDE * SIDE];
    private final double[] stream = new double[SIDE * SIDE];
    private int count;
    private static int i(int x, int z) { return (z - MIN) * SIDE + x - MIN; }
    @Override public boolean wet(int x, int z) { return c.in(x, z) && water[i(x, z)]; }
    @Override public int edge(int x, int z) { return c.ground(x, z); }

    private HarthPlan() {
        land(); roads(); exchange(); nursery();
        threeWays(); alderYards(); mossgate(); lanternRow(); brookside(); flintLane(); orchardEnd(); boundStones();
        homes(); smooth(); orchard(); gates(); streetFurniture(); woods(); last();
    }

    // ---- land and ways ----

    /** Points along a curve through all of these, half a block apart. */
    private static List<double[]> curve(int[]... at) {
        var out = new ArrayList<double[]>();
        for (int k = 0; k < at.length - 1; k++) {
            int[] a = at[Math.max(0, k - 1)], b = at[k], d = at[k + 1], e = at[Math.min(at.length - 1, k + 2)]; int n = (int) Math.ceil(Math.hypot(d[0] - b[0], d[1] - b[1]) * 2.2);
            for (int i = 0; i < n; i++) { double t = i / (double) n, u = t * t, v = u * t; double[] q = new double[2]; for (int j = 0; j < 2; j++) q[j] = .5 * (2 * b[j] + (d[j] - a[j]) * t + (2 * a[j] - 5 * b[j] + 4 * d[j] - e[j]) * u + (3 * b[j] - a[j] - 3 * d[j] + e[j]) * v); out.add(q); }
        }
        return out;
    }
    private void land() {
        java.util.Arrays.fill(stream, 99); var brook = curve(BROOK);
        for (int k = 0; k < brook.size(); k++) { double[] q = brook.get(k); double end = k < 14 || k > brook.size() - 18 ? -3.2 : 0; // a spring pool above, a pond below
            for (int dx = -24; dx <= 24; dx++) for (int dz = -24; dz <= 24; dz++) { int x = (int) Math.round(q[0]) + dx, z = (int) Math.round(q[1]) + dz; if (c.in(x, z)) stream[i(x, z)] = Math.min(stream[i(x, z)], Math.max(0, Math.hypot(x - q[0], z - q[1]) + end)); } }
        for (int x = MIN; x <= MAX; x++) for (int z = MIN; z <= MAX; z++) {
            double g = 3.4 + 1.5 * Math.sin(x / 27.0 + 1.1) + 1.4 * Math.cos(z / 25.0 - .4) + 1.1 * Math.sin((x + z) / 21.0) + Math.max(0, (x - 40) / 40.0) * 1.6, r = Math.hypot(x, z), t = Math.clamp((r - PLAZA - 2) / 16, 0, 1);
            g = SQUARE + (g - SQUARE) * t * t * (3 - 2 * t); double far = stream[i(x, z)];
            g = Math.min(g, (far - 3) * .34 - .3); if (far <= 2.7) { water[i(x, z)] = true; g = WATER - 1 - (far < 1.6 ? 1 : 0); } else g = Math.max(g, WATER + 1);
            c.ground(x, z, (int) Math.round(g));
        }
        for (int x = MIN; x <= MAX; x++) for (int z = MIN; z <= MAX; z++) if (water[i(x, z)]) {
            int g = c.ground(x, z), k = Canvas.hash(x, z, 9); for (int y = g + 1; y <= WATER; y++) c.set(x, y, z, "water"); for (int y = g - 1; y >= g - 2; y--) c.set(x, y, z, "clay");
            c.set(x, g, z, k < 4 ? "gravel" : k < 6 ? "clay" : k == 6 ? "mossy_cobblestone" : "sand"); if (k == 7 && g < WATER - 1) c.set(x, g + 1, z, "seagrass"); if (k == 8 && stream[i(x, z)] < 1) c.set(x, WATER + 1, z, "lily_pad");
        }
    }
    @Override protected void pave(int x, int z, int kind) {
        if (!c.in(x, z) || wet(x, z)) return;
        c.street(x, z, true); int r = (Canvas.hash(Math.floorDiv(x + Canvas.hash(z, 5, 2), 2), Math.floorDiv(z, 3), 8) + Canvas.hash(x, z, 5)) % 12;
        c.set(x, c.ground(x, z), z, switch (kind) {
            case 0 -> r < 8 ? "e:road_setts" : r < 10 ? Timber.STONE : r == 10 ? "packed_mud" : "gravel";
            case 1 -> r < 4 ? "e:road_setts" : r < 7 ? "gravel" : r < 9 ? "packed_mud" : r < 11 ? "coarse_dirt" : "cobblestone";
            case 2 -> r < 5 ? "coarse_dirt" : r < 8 ? "packed_mud" : r < 10 ? "rooted_dirt" : "gravel";
            default -> Timber.WALK;
        });
    }
    private void roads() {
        for (int x = -PLAZA; x <= PLAZA; x++) for (int z = -PLAZA; z <= PLAZA; z++) if (Math.hypot(x, z) <= PLAZA) pave(x, z, Math.hypot(x, z) < 18 || Canvas.hash(x / 3, z / 3, 4) > 0 ? 0 : 1);
        for (var road : ROADS) for (double[] q : curve(road.points)) {
            int n = (int) Math.ceil(road.half); for (int dx = -n; dx <= n; dx++) for (int dz = -n; dz <= n; dz++) {
                int x = (int) Math.round(q[0]) + dx, z = (int) Math.round(q[1]) + dz; if (!c.in(x, z) || Math.hypot(x - q[0], z - q[1]) > road.half) continue;
                if (wet(x, z)) bridge(x, z, road.kind); else if (!c.street(x, z)) pave(x, z, road.kind);
            }
        }
        // Rails where a bridge meets the water, and steps wherever a way climbs.
        for (int x = MIN + 1; x < MAX; x++) for (int z = MIN + 1; z < MAX; z++) {
            if (!c.street(x, z)) continue; int g = c.ground(x, z);
            if (c.get(x, g, z).equals(Timber.WALK) && c.get(x, g - 1, z).startsWith("stripped")) { boolean rim = false; for (int k = 0; k < 4; k++) { int nx = x + Canvas.DX[k], nz = z + Canvas.DZ[k]; rim |= wet(nx, nz) && !c.street(nx, nz); } if (rim) { c.set(x, g + 1, z, "birch_fence"); if (Canvas.hash(x, z, 5) == 0) c.set(x, g + 2, z, "e:way_lantern"); rails.add(p(x, z)); } }
            else for (int k = 0; k < 4; k++) { int nx = x + Canvas.DX[k], nz = z + Canvas.DZ[k]; if (c.street(nx, nz) && c.ground(nx, nz) == g + 1 && c.free(x, g + 1, z)) { c.set(x, g + 1, z, "e:gathered_stone_steps[facing=" + Canvas.SIDE[k] + "]"); break; } }
        }
        for (int[] q : rails) c.street(q[0], q[1], false);
    }
    private final List<int[]> rails = new ArrayList<>();
    private void bridge(int x, int z, int kind) { int g = 0; c.ground(x, z, g); c.set(x, g, z, Timber.WALK); c.set(x, g - 1, z, "stripped_dark_oak_log[axis=x]"); if ((x + z) % 7 == 0 && Canvas.hash(x, z, 2) == 0) for (int y = g - 2; y >= WATER - 2; y--) c.set(x, y, z, Timber.STONE); c.street(x, z, true); }

    // ---- finding a place for a house ----

    /** Whether a house fits here with its front to a street; the height of that street, or -99. */
    private int fits(int x0, int z0, int face, int w, int d, int from, int to) {
        int sx = face % 2 == 0 ? w : d, sz = face % 2 == 0 ? d : w, low = 99, high = -99;
        if (x0 < MIN + 5 || z0 < MIN + 5 || x0 + sx > MAX - 4 || z0 + sz > MAX - 4) return -99;
        for (int x = x0 - 2; x < x0 + sx + 2; x++) for (int z = z0 - 2; z < z0 + sz + 2; z++) { int k = i(x, z); if (c.street(x, z) || taken[k] != null || stream[k] < 5.2 || flat[k]) return -99; low = Math.min(low, c.ground(x, z)); high = Math.max(high, c.ground(x, z)); }
        if (high - low > 4) return -99;
        var f = new Frame(c, x0, z0, face, w, d); int m = w / 2;
        for (int b = -1; b >= -to; b--) {
            boolean street = c.street(f.x(m, b), f.z(m, b)); if (street) return -b >= from && c.street(f.x(m - 1, b - 1), f.z(m - 1, b - 1)) && c.street(f.x(m + 1, b - 1), f.z(m + 1, b - 1)) ? c.ground(f.x(m, b), f.z(m, b)) : -99;
            for (int a = -1; a <= w; a++) { int x = f.x(a, b), z = f.z(a, b); if (!c.in(x, z) || taken[i(x, z)] != null || flat[i(x, z)] || wet(x, z)) return -99; }
        }
        return -99;
    }
    /** The nearest spot to x, z where a house of this size can look at a street; levels it. */
    private Frame near(String id, int x, int z, int w, int d) { var f = near(id, x, z, w, d, 40, 4, 8); if (f == null) { faults.add("no room for " + id); f = new Frame(new Canvas(MIN, SIDE), 0, 0, 0, w, d); } return f; }
    private Frame near(String id, int x, int z, int w, int d, int reach, int from, int to) {
        for (int r = 0; r <= reach; r++) for (int dx = -r; dx <= r; dx++) for (int dz = -r; dz <= r; dz += Math.abs(dx) == r ? 1 : 2 * r) for (int k = 0; k < 4; k++) {
            int face = (k + Canvas.hash(x, z, 4)) % 4, x0 = x + dx - (face % 2 == 0 ? w : d) / 2, z0 = z + dz - (face % 2 == 0 ? d : w) / 2, g = fits(x0, z0, face, w, d, from, to); if (g == -99) continue;
            var f = new Frame(c, x0, z0, face, w, d);
            for (int a = -1; a <= w; a++) for (int b = -to; b <= d; b++) { int px = f.x(a, b), pz = f.z(a, b); if (b < 0 && front(f, w / 2, b)) continue; if (c.in(px, pz) && !c.street(px, pz) && !wet(px, pz) && taken[i(px, pz)] == null && !flat[i(px, pz)]) { c.ground(px, pz, g); flat[i(px, pz)] = true; } }
            return lot(id, x0, z0, face, w, d);
        }
        return null;
    }
    /** Whether this row lies on or behind the street in front of a house. */
    private boolean front(Frame f, int m, int b) { for (int k = -1; k >= b; k--) if (c.street(f.x(m, k), f.z(m, k))) return true; return false; }
    private void done(String id, Frame f, int a, int b) { if (f.c == c) place(id, f, f.w / 2, a, b); }
    private void sign(int x, int z, int turn, String... lines) { int y = c.ground(x, z) + 1; c.set(x, y, z, "birch_sign[rotation=" + turn + "]"); c.signs.add(new Canvas.Sign(x, y, z, List.of(lines))); c.street(x, z, false); }
    private void stand(int x, int z, String block) { if (!c.in(x, z)) return; c.set(x, c.ground(x, z) + 1, z, block); c.street(x, z, false); }
    /** Goods along the back wall and the sides, with the middle left free. */
    private static void goods(Frame f, int n, String... what) {
        for (int a = 1; a < f.w - 1; a++) for (int b = 2; b < f.d - 1; b++) {
            boolean back = b >= f.d - 3, side = a <= 2 || a >= f.w - 3; if (!back && !side || (a + b + n) % 5 == 0 || !f.free(a, 2, b)) continue; int k = f.hash(a * 3 + n, b * 5, what.length + 2); if (k >= what.length) continue;
            f.put(a, 2, b, what[k], a <= 2 && !back ? 'R' : a >= f.w - 3 && !back ? 'L' : 'F', turns(what[k])); if (f.hash(a, b + n, 3) == 0 && !turns(what[k])) f.put(a, 3, b, what[(k + 1) % what.length], 'F', turns(what[(k + 1) % what.length]));
        }
    }
    private static boolean turns(String s) { return !s.contains("[") && !List.of("e:gathered_stone", "e:ceramic_plate_stack", "e:cargo_crate", "e:salt_barrel", "e:apple_crate", "e:garden_crate", "e:bread_crate", "e:mushroom_crate", "e:wheel_stack", "e:clay_amphora", "e:open_grain_sack", "e:folded_linen", "e:harbour_rope_coil", "hay_block", "melon", "pumpkin").contains(s); }
    private static void counter(Frame f, int a0, int a1, int b) { for (int a = a0; a <= a1; a++) f.put(a, 2, b, "e:cedar_counter", 'F'); }
    private static void ladder(Frame f, int a, int b, int to, char way) { for (int h = 2; h <= to; h++) f.put(a, h, b, "ladder", way); }

    // ---- Three Ways ----

    /** The round roof over the crossing: twelve trunks outside, six inside, a ring of windows, and a hole in the middle that is never closed. */
    private void exchange() {
        int g = SQUARE;
        for (int dx = -17; dx <= 17; dx++) for (int dz = -17; dz <= 17; dz++) {
            double r = Math.hypot(dx, dz), turn = Math.toDegrees(Math.atan2(dz, dx)); if (r > 16.7) continue;
            if (r <= 15.4) c.set(dx, g, dz, r < 1.2 ? Timber.MOSSY : r > 4.4 && r < 5.5 && Math.abs(turn + 60) > 22 ? "waxed_exposed_cut_copper" : r > 14.4 ? Timber.STONE : r < 4.4 ? "polished_andesite" : ((int) (r / 2) + (int) Math.floor((turn + 180) / 30)) % 2 == 0 ? Timber.HONEY : Timber.WALK);
            if (r > 7.3) { int h = high(r), in = high(r - 1); boolean step = in > h; put(dx, g + h, dz, step ? "e:rust_shingle_slope[facing=" + inward(dx, dz) + "]" : "e:rust_shingles"); if (r < 16) put(dx, g + h - 1, dz, r > 13.4 && r < 14.6 ? "" : r < 8.4 ? Timber.CARVED : "e:rust_shingles"); }
            if (r > 6.3 && r <= 7.4) for (int h = 13; h <= 16; h++) put(dx, g + h, dz, h == 13 || h == 16 ? Timber.CARVED : (dx + dz) % 3 == 0 ? Timber.POST : "glass_pane");
            if (r <= 8.7 && r > 2.2) { int h = 17 + (int) Math.round((8.7 - r) * .95), in = 17 + (int) Math.round((9.7 - r) * .95); put(dx, g + h, dz, r < 3.2 ? "waxed_exposed_cut_copper" : in > h ? "e:moss_shingle_slope[facing=" + inward(dx, dz) + "]" : "e:moss_shingles"); if (r > 3.2 && r < 7.5) put(dx, g + h - 1, dz, "e:moss_shingles"); }
        }
        for (int k = 0; k < 12; k++) {
            double t = Math.toRadians(k * 30 + 15); int x = (int) Math.round(14 * Math.cos(t)), z = (int) Math.round(14 * Math.sin(t)); String to = inward(x, z);
            for (int h = 1; h < high(Math.hypot(x, z)); h++) put(x, g + h, z, h == 1 ? Timber.STONE : h == 7 ? Timber.CARVED : Timber.POST); c.street(x, z, false);
            for (double r = 8; r < 14; r += .5) { int px = (int) Math.round(r * Math.cos(t)), pz = (int) Math.round(r * Math.sin(t)); put(px, g + high(r) - 2, pz, Timber.DARK); }
            int lx = (int) Math.round(10.5 * Math.cos(t)), lz = (int) Math.round(10.5 * Math.sin(t)); put(lx, g + high(10.5) - 3, lz, Timber.LAMP); put(lx, g + high(10.5) - 2, lz, Timber.DARK);
            if (k % 2 == 0) { double q = Math.toRadians(k * 30); int ix = (int) Math.round(7 * Math.cos(q)), iz = (int) Math.round(7 * Math.sin(q)); for (int h = 1; h <= 13; h++) put(ix, g + h, iz, h == 1 ? Timber.STONE : h == 5 || h == 12 ? Timber.CARVED : Timber.POST); c.street(ix, iz, false); }
            int bx = (int) Math.round(15 * Math.cos(t)), bz = (int) Math.round(15 * Math.sin(t)); if (k % 3 == 1 && c.free(bx, g + 6, bz)) { int way = side(-x, -z); int ox = x + (Math.abs(x) >= Math.abs(z) ? Integer.signum(x) : 0), oz = z + (Math.abs(x) >= Math.abs(z) ? 0 : Integer.signum(z)); c.set(ox, g + 5, oz, "e:harth_banner[facing=" + Canvas.SIDE[(way + 2) % 4] + "]"); }
        }
        // The middle: where every road is measured from.
        c.set(0, g + 1, 0, Timber.STONE); c.set(0, g + 2, 0, "e:open_ring[facing=north]"); c.street(0, 0, false);
        for (int k = 0; k < 4; k++) stand(Canvas.DX[k], Canvas.DZ[k], "e:distance_stone[facing=" + Canvas.SIDE[k] + "]");
        // Fourteen equal seats to the east, benches for whoever wants to listen, and desks where receipts are copied.
        for (int k = 0; k < 14; k++) { double t = Math.toRadians(-62 + k * 7.1); int x = (int) Math.round(12 * Math.cos(t)), z = (int) Math.round(12 * Math.sin(t)); if (!c.get(x, g + 1, z).isEmpty() && !c.get(x, g + 1, z).equals("air")) { x = (int) Math.round(10.8 * Math.cos(t)); z = (int) Math.round(10.8 * Math.sin(t)); } stand(x, z, "e:council_chair[facing=" + inward(x, z) + "]"); }
        stand(8, -3, "e:charter_lectern[facing=west]"); stand(9, 0, "e:cedar_table"); c.set(9, g + 2, 0, "e:stacked_books"); stand(9, -1, "e:cedar_table");
        for (int[] q : new int[][] {{-5, 9}, {-3, 9}, {-1, 10}, {-6, 11}, {-4, 11}, {-2, 12}}) stand(q[0], q[1], "e:cedar_bench[facing=north]");
        for (int[] q : new int[][] {{-9, -6}, {-8, -7}, {-6, -9}}) { stand(q[0], q[1], "e:writing_desk[facing=south]"); }
        for (int[] q : new int[][] {{-11, -6}, {-10, -8}, {-7, -11}}) stand(q[0], q[1], "e:letter_rack[facing=south]");
        sign(4, -13, 0, "THREE WAYS", "north: Keldran", "west: Ordel", "south: Thessa"); sign(-13, -2, 4, "THE EXCHANGE", "fourteen seats", "no throne", "");
        places.put("exchange", new Place("exchange", p(5, 5), p(6, 3))); places.put("plaza", new Place("plaza", p(-4, 5), p(-3, 4)));
        for (int k = 0; k < 6; k++) stall("stall" + k, new int[][] {{17, -14}, {20, 6}, {5, 19}, {-13, 17}, {-22, -8}, {-13, -20}}[k], new int[] {3, 3, 0, 0, 1, 2}[k], k);
        places.put("market", new Place("market", p(16, 16), p(14, 17)));
    }
    private static int high(double r) { return 8 + (int) Math.round((16.5 - r) * .6); }
    private void put(int x, int y, int z, String block) { if (!block.isEmpty()) c.set(x, y, z, block); }
    private static int side(int x, int z) { return Math.abs(x) >= Math.abs(z) ? x > 0 ? 1 : 3 : z > 0 ? 2 : 0; }
    private static String inward(int x, int z) { return Canvas.SIDE[side(-x, -z)]; }
    /** Four posts, green cloth and a counter towards the crossing. */
    private void stall(String id, int[] at, int face, int n) {
        String[][] goods = {{"e:apple_crate", "e:garden_crate"}, {"e:mushroom_crate", "e:preserve_shelf"}, {"e:blanket_stack", "e:folded_linen"}, {"e:bread_crate", "e:ceramic_plate_stack"}, {"e:candle_rack", "e:bee_skep"}, {"e:parcel_stack", "e:wicker_basket"}};
        var f = new Frame(c, at[0], at[1], face, 4, 3);
        for (int a = 0; a < 4; a++) for (int b = 0; b < 3; b++) { c.street(f.x(a, b), f.z(a, b), false); if ((a == 0 || a == 3) && b != 1) for (int h = 1; h <= 2; h++) f.put(a, h, b, "birch_fence"); f.put(a, 3, b, b == 1 ? "green_wool" : "e:fern_awning", b == 0 ? 'F' : 'B', b != 1); }
        for (int a = 1; a <= 2; a++) { f.put(a, 1, 0, "e:cedar_counter", 'F'); f.put(a, 2, 0, goods[n][a - 1], 'F', turns(goods[n][a - 1])); } f.put(0, 1, 1, "e:cargo_crate"); f.put(3, 1, 1, n % 2 == 0 ? "barrel[facing=up]" : "e:apple_crate");
        places.put(id, new Place(id, new int[] {f.x(1, -2), f.z(1, -2)}, new int[] {f.x(1, 1), f.z(1, 1)}));
    }
    private void threeWays() {
        var f = near("registry", 28, -20, 13, 11); Timber.barn(f, 6, new Style("", "fern", "dark_oak", Timber.MOSS, true), "birch_planks", 2, false, true);
        for (int a = 1; a <= 4; a++) f.put(a, 2, 5, "e:cedar_counter", 'F'); for (int a = 8; a <= 11; a++) f.put(a, 2, 5, "e:cedar_counter", 'F'); f.put(2, 3, 5, "e:stacked_books"); f.put(9, 3, 5, "e:way_lantern"); f.put(11, 3, 5, "e:merchant_balance", 'F');
        for (int a = 1; a <= 11; a++) for (int h = 2; h <= 4; h++) if (a != 6) f.put(a, h, 9, (a + h) % 3 == 0 ? "e:letter_rack" : "bookshelf", 'F', (a + h) % 3 == 0); f.put(6, 2, 9, "e:ceremonial_display_case"); f.put(1, 2, 2, "e:writing_desk", 'R'); f.put(1, 2, 3, "e:cedar_stool"); f.put(11, 2, 2, "e:charter_lectern", 'L'); f.put(11, 2, 3, "e:cedar_bench", 'L');
        f.sign(4, 4, -1, 'F', "REGISTRY", "Keep a copy.", "Keep another.", ""); done("registry", f, 6, 7);
        var h = near("freehands", -24, -26, 9, 10); Timber.house(h, 2, new Style(Timber.HONEY, "rust", "oak", Timber.RUST, true), "birch_planks", true);
        counter(h, 1, 3, 6); h.put(2, 3, 6, "e:stacked_books"); h.put(1, 2, 8, "bookshelf"); h.put(2, 2, 8, "bookshelf"); h.put(3, 2, 8, "bookshelf"); h.put(1, 2, 2, "e:cedar_table"); h.put(1, 3, 2, "e:way_lantern"); h.put(1, 2, 3, "e:cedar_bench", 'R'); h.put(6, 2, 1, "e:cedar_bench", 'B'); h.put(4, 4, 4, Timber.LAMP); upstairs(h, "orange", 1);
        h.sign(2, 3, -1, 'F', "FREE HANDS", "We read it", "to you. Slowly.", ""); h.put(7, 3, -1, "e:sign_free_hands", 'L'); done("freehands", h, 4, 7);
        var b = near("bank", 32, 12, 9, 10); Timber.house(b, 2, new Style(Timber.STONE, "fern", "dark_oak", Timber.SILVER, true), "polished_andesite", true);
        counter(b, 1, 6, 6); b.put(2, 3, 6, "e:merchant_balance", 'F'); b.put(4, 3, 6, "e:stacked_books"); for (int a = 1; a <= 4; a++) b.put(a, 2, 8, a % 2 == 0 ? "e:sealed_bin" : "e:cedar_drawer_cabinet", 'F'); b.put(1, 2, 2, "e:cedar_bench", 'R'); b.put(4, 4, 4, Timber.LAMP); upstairs(b, "green", 2); b.put(6, 2, 6, "air"); b.sign(2, 3, -1, 'F', "", "BANK", "one coin", "every road"); done("bank", b, 4, 7);
    }
    /** A small household above a shop. */
    private void upstairs(Frame f, String bed, int n) { f.bed(1, 6, 2, bed, 'F'); f.put(3, 6, 1, "e:cedar_wardrobe", 'B'); f.put(1, 6, 5, "e:blanket_stack", 'R'); f.put(f.w / 2, 6, f.d - 2, n % 2 == 0 ? "e:writing_desk" : "e:porcelain_washstand", 'F'); f.put(f.w / 2, 8, f.d / 2, Timber.LAMP); }

    // ---- Alder Yards ----

    private void alderYards() {
        var f = near("wagons", -66, 18, 17, 11); Timber.barn(f, 6, new Style(Timber.GREY, "rust", "spruce", Timber.RUST, false), "packed_mud", 5, true, false);
        for (int a : new int[] {1, 5, 11, 15}) { f.put(a, 2, 9, "hay_block"); f.put(a, 2, 8, "e:open_grain_sack"); f.put(a, 3, 9, "e:harness_rack", 'F'); } for (int a : new int[] {3, 7, 9, 13}) { for (int b = 6; b <= 9; b++) f.put(a, 2, b, "birch_fence"); } f.put(4, 2, 9, "water_cauldron[level=3]"); f.put(12, 2, 9, "water_cauldron[level=3]"); f.put(1, 2, 2, "e:saddle_stand", 'R'); f.put(1, 2, 3, "e:saddle_stand", 'R'); f.put(15, 2, 2, "e:wheel_stack"); f.put(15, 2, 3, "e:cart_wheel", 'L'); f.put(14, 2, 2, "e:cedar_counter", 'F'); f.put(14, 3, 2, "e:route_board", 'F');
        f.sign(4, 4, -1, 'F', "WAGONS", "Ordel, Veyr", "and wherever", "you like"); done("wagons", f, 8, 3);
        String[][] names = {{"BRACKEN & CO", "stacked high"}, {"SMALL WHEELS", "one roof,", "forty carts"}, {"COMMON SHED", "ask first", "share after"}}; int[][] at = {{-94, 20}, {-88, -14}, {-70, -18}};
        for (int k = 0; k < 3; k++) {
            var d = near("depot" + k, at[k][0], at[k][1], 15, 12); Timber.barn(d, k == 0 ? 8 : 6, new Style(new String[] {Timber.UMBER, Timber.GREY, Timber.HONEY}[k], k == 1 ? "fern" : "rust", "spruce", new String[] {Timber.MOSS, Timber.RUST, Timber.SILVER}[k], k == 1), "e:boardwalk", 5, true, k == 1);
            goods(d, k, k == 0 ? new String[] {"e:cargo_crate", "e:cargo_stack", "e:sail_bolts", "e:salt_barrel"} : k == 1 ? new String[] {"e:parcel_stack", "e:cargo_crate", "e:apple_crate", "e:grain_sacks"} : new String[] {"e:grain_sacks", "e:blanket_stack", "e:cargo_crate", "hay_block"}); d.put(1, 2, 1, "e:freight_scale", 'R'); d.put(13, 2, 1, "e:charter_lectern", 'L');
            d.sign(4, 4, -1, 'F', names[k]); if (k == 1) d.put(11, 5, -1, "e:sign_wheels", 'L'); done("depot" + k, d, 7, 4);
        }
        var r = near("carriers", -50, -14, 13, 10); Timber.barn(r, 6, new Style("", "rust", "dark_oak", Timber.RUST, true), "birch_planks", 2, false, true);
        counter(r, 3, 9, 5); r.put(4, 3, 5, "e:stacked_books"); r.put(8, 3, 5, "e:way_lantern"); for (int a = 2; a <= 10; a += 1) if (a != 6) r.put(a, 3, 8, a % 2 == 0 ? "e:dispatch_board" : "e:route_board", 'F'); r.put(1, 2, 2, "e:satchel_hooks", 'R'); r.put(1, 2, 3, "e:cedar_bench", 'R'); r.put(11, 2, 2, "e:cedar_bench", 'L'); r.put(11, 2, 7, "e:cartographers_table", 'L'); r.sign(4, 4, -1, 'F', "CARRIERS' RING", "loads out: left", "loads in: right", "arguments: out"); r.put(9, 5, -1, "e:sign_carriers", 'L'); done("carriers", r, 6, 6);
        var g = near("weigh", -50, 22, 9, 9); Timber.barn(g, 5, new Style(Timber.HONEY, "fern", "oak", Timber.MOSS, true), "stone_bricks", 3, true, true);
        g.put(2, 2, 4, "e:freight_scale", 'F'); g.put(6, 2, 4, "e:freight_scale", 'F'); counter(g, 3, 5, 6); g.put(4, 3, 6, "e:merchant_balance", 'F'); g.put(1, 2, 7, "e:grain_sacks", 'F'); g.put(7, 2, 7, "e:parcel_stack", 'F'); g.sign(1, 3, -1, 'F', "PUBLIC", "SCALES", "thumbs off", ""); done("weigh", g, 4, 7);
        var w = near("wheelwright", -90, 40, 13, 11); Timber.barn(w, 6, new Style(Timber.GREY, "fern", "spruce", Timber.SILVER, true), "packed_mud", 5, true, true);
        w.put(2, 2, 5, "e:wheel_bench", 'F'); w.put(3, 2, 5, "e:wheel_bench", 'F'); w.put(1, 2, 8, "e:wheel_stack"); w.put(2, 2, 9, "e:wheel_stack"); w.put(3, 2, 9, "e:wheel_stack"); w.put(10, 2, 9, "e:sawn_boards", 'F'); w.put(11, 2, 9, "e:sawn_boards", 'F'); w.put(11, 3, 9, "e:sawn_boards", 'F'); w.put(9, 2, 9, "stonecutter", 'F'); w.put(11, 2, 6, "e:smith_tool_rack", 'L'); w.put(11, 2, 5, "anvil", 'F'); for (int a = 4; a <= 8; a++) w.put(a, 4, 9, "e:cart_wheel", 'F'); w.sign(2, 4, -1, 'F', "CARTWRIGHT", "round is", "a promise", ""); done("wheelwright", w, 6, 5);
        var s = near("saddler", -78, -30, 9, 10); Timber.house(s, 2, new Style(Timber.UMBER, "rust", "spruce", Timber.MOSS, true), "spruce_planks", true);
        counter(s, 1, 3, 6); s.put(1, 3, 6, "e:harness_rack".isEmpty() ? "" : "e:folded_linen"); s.put(1, 2, 8, "e:saddle_stand", 'F'); s.put(3, 2, 8, "e:saddle_stand", 'F'); s.put(2, 3, 8, "e:harness_rack", 'F'); s.put(1, 2, 2, "e:saddle_stand", 'R'); s.put(1, 3, 4, "e:harness_rack", 'R'); s.put(4, 4, 4, Timber.LAMP); upstairs(s, "brown", 0); s.sign(2, 3, -1, 'F', "SADDLER", "for backs", "of all kinds", ""); done("saddler", s, 2, 7);
    }

    // ---- Mossgate ----

    private void mossgate() {
        var f = near("sawmill", -52, -92, 17, 10); Timber.barn(f, 6, new Style(Timber.GREY, "fern", "spruce", Timber.MOSS, false), "coarse_dirt", 7, true, false);
        for (int a = 6; a <= 10; a++) f.put(a, 2, 5, a == 8 ? "stonecutter" : "stripped_birch_log[axis=" + (f.side('R') % 2 == 0 ? "z" : "x") + "]", 'F', a == 8); goods(f, 4, "e:timber_stack", "e:sawn_boards", "e:timber_stack"); f.put(15, 2, 1, "e:smith_tool_rack", 'L'); f.sign(3, 4, -1, 'F', "TIMBER STORE", "one felled", "two planted", ""); done("sawmill", f, 8, 3);
        var h = near("coppice", -34, -66, 11, 10); Timber.barn(h, 6, new Style("", "fern", "birch", Timber.MOSS, true), "birch_planks", 2, false, true);
        for (int a = 3; a <= 7; a++) h.put(a, 2, 4, "e:cedar_table"); for (int a = 3; a <= 7; a += 2) { h.put(a, 2, 3, "e:cedar_stool"); h.put(a, 2, 5, "e:cedar_stool"); } h.put(5, 3, 4, "e:counted_stump", 'F'); h.put(3, 3, 4, "e:mushroom_crate"); h.put(1, 2, 8, "smoker", 'F'); h.put(2, 2, 8, "e:cedar_counter", 'F'); h.put(9, 3, 8, "e:coat_hooks", 'F'); h.put(8, 3, 8, "e:coat_hooks", 'F'); h.put(5, 3, 8, "e:dispatch_board", 'F'); h.put(9, 2, 2, "e:timber_stack", 'L'); h.sign(3, 4, -1, 'F', "GREEN MARK", "count leaves", "as well as", "loads"); h.put(8, 5, -1, "e:sign_green_mark", 'L'); done("coppice", h, 5, 7);
        var k = near("charcoal", -74, -80, 9, 8); Timber.barn(k, 5, new Style(Timber.UMBER, "rust", "spruce", Timber.RUST, false), "coarse_dirt", 5, true, true); for (int a = 1; a <= 7; a++) if (a != 4) { k.put(a, 2, 6, "coal_block"); if (a % 2 == 1) k.put(a, 3, 6, "coal_block"); } k.put(1, 2, 3, "e:timber_stack", 'R'); k.put(7, 2, 3, "e:grain_sacks", 'L'); k.sign(1, 3, -1, 'F', "CHARCOAL", "far from", "the houses", "on purpose"); done("charcoal", k, 4, 4);
    }
    /** Beds of young trees, a counted field of stumps, and the shed between them. */
    private void nursery() {
        for (int bed = 0; bed < 3; bed++) for (int x = -8; x <= 10; x++) for (int z = -98 + bed * 7; z <= -94 + bed * 7; z++) {
            if (!open(x, z)) continue; int g = c.ground(x, z); flat[i(x, z)] = true; boolean rim = z == -98 + bed * 7 || z == -94 + bed * 7 || x == -8 || x == 10; if (rim) { if (Canvas.hash(x, z, 5) == 0) c.add(x, g + 1, z, "short_grass"); continue; }
            c.set(x, g, z, "podzol"); if ((x + z) % 2 == 0) c.set(x, g + 1, z, new String[] {"oak_sapling", "birch_sapling", "e:seedling_tray[facing=north]", "azalea"}[(bed + Canvas.hash(x, z, 2) * 2) % 4]); else if (Canvas.hash(x, z, 7) == 0) c.set(x, g + 1, z, "e:leaf_marker[facing=south]");
        }
        fields.add(at(8, -90));
    }
    private boolean open(int x, int z) { return c.in(x, z) && !c.street(x, z) && taken(x, z) == null && !wet(x, z) && c.free(x, c.ground(x, z) + 1, z) && c.get(x, c.ground(x, z), z).isEmpty(); }

    // ---- Lantern Row ----

    private void lanternRow() {
        var f = near("inn", 44, 30, 17, 13); Timber.barn(f, 10, new Style("", "rust", "dark_oak", Timber.RUST, false), "spruce_planks", 2, false, false);
        for (int a = 1; a < 16; a++) for (int b = 1; b < 12; b++) f.put(a, 6, b, "birch_planks"); for (int a = 4; a < 15; a += 4) f.put(a, 5, 5, Timber.LAMP);
        counter(f, 9, 13, 8); f.put(10, 3, 8, "e:ceramic_plate_stack"); f.put(13, 3, 8, "e:way_lantern"); for (int a = 9; a <= 13; a++) { f.put(a, 2, 11, "barrel[facing=" + Canvas.SIDE[f.side('F')] + "]"); f.put(a, 3, 11, a % 2 == 0 ? "e:preserve_shelf" : "barrel[facing=" + Canvas.SIDE[f.side('F')] + "]", 'F', a % 2 == 0); }
        for (int b : new int[] {3, 7}) for (int a : new int[] {2, 6}) { if (a == 6 && b == 3) continue; f.put(a, 2, b, "e:cedar_table"); f.put(a + 1, 2, b, "e:cedar_table"); f.put(a - 1, 2, b, "e:cedar_stool"); f.put(a + 2, 2, b, "e:cedar_stool"); f.put(a, 3, b, b == 3 ? "e:ceramic_plate_stack" : "e:way_lantern"); } f.put(2, 2, 11, "campfire"); f.put(1, 2, 11, Timber.STONE); f.put(3, 2, 11, Timber.STONE); f.put(1, 3, 1, "e:coat_hooks", 'R'); f.put(1, 3, 2, "e:coat_hooks", 'R');
        for (int i = 0; i < 5; i++) { int b = 6 - i; for (int h = 3 + i; h <= 6; h++) f.put(15, h, b, "air"); f.put(15, 2 + i, b, "birch_stairs", 'F'); if (i > 0) f.put(15, 1 + i, b, "birch_slab[type=top]"); f.put(14, 7, b, "birch_fence"); } f.put(14, 7, 7, "birch_fence");
        for (int a : new int[] {1, 5, 9}) { f.bed(a, 7, 10, a == 5 ? "green" : "orange", 'B'); f.put(a + 1, 7, 11, "e:cedar_drawer_cabinet", 'F'); f.put(a + 1, 8, 11, "e:way_lantern"); f.put(a + 2, 7, 11, "e:blanket_stack", 'F'); if (a > 1) for (int h = 7; h <= 9; h++) for (int b = 8; b <= 11; b++) f.put(a - 1, h, b, "e:linen_privacy_screen", 'R'); } for (int a : new int[] {3, 7, 11}) { f.bed(a, 7, 2, "white", 'F'); f.put(a + 1, 7, 1, "e:coat_hooks".isEmpty() ? "" : "e:cedar_drawer_cabinet", 'B'); }
        f.sign(5, 4, -1, 'F', "THE LONG", "LANTERN", "beds, stew", "and dry socks"); f.put(12, 5, -1, "e:sign_wayhouse", 'L'); done("inn", f, 11, 10);
        var g = near("guild", 26, 48, 13, 12); Timber.barn(g, 7, new Style(Timber.STONE, "fern", "dark_oak", Timber.MOSS, true), "dark_oak_planks", 2, false, true);
        counter(g, 4, 8, 7); g.put(5, 3, 7, "e:stacked_books"); g.put(8, 3, 7, "e:way_lantern"); for (int a = 2; a <= 10; a += 2) g.put(a, 3, 10, "e:civic_noticeboard", 'F'); g.put(1, 2, 3, "e:cartographers_table", 'R'); g.put(1, 2, 5, "e:bastion_weapon_display", 'R'); g.put(11, 2, 3, "e:cedar_table"); g.put(11, 2, 4, "e:cedar_stool"); g.put(11, 2, 2, "e:cedar_stool"); g.put(11, 3, 3, "e:ceramic_plate_stack"); g.put(11, 2, 8, "e:saddle_stand", 'L'); g.sign(4, 4, -1, 'F', "", "GUILD", "same board", "more mud"); done("guild", g, 6, 9);
        var w = near("wayhouse", 58, 64, 15, 11); Timber.barn(w, 6, new Style(Timber.HONEY, "rust", "oak", Timber.SILVER, false), "birch_planks", 2, false, false);
        for (int a = 1; a <= 9; a += 2) { w.bed(a, 2, 8, a % 4 == 1 ? "brown" : "green", 'B'); w.put(a + 1, 2, 9, "e:blanket_stack", 'F'); } for (int a = 11; a <= 13; a++) w.put(a, 2, 9, a == 12 ? "smoker" : "e:cedar_counter", 'F'); w.put(11, 3, 9, "e:copper_cookpot"); w.put(13, 4, 9, "e:kitchen_pot_rack", 'F'); for (int a = 10; a <= 12; a++) w.put(a, 2, 4, "e:cedar_table"); w.put(10, 2, 3, "e:cedar_stool"); w.put(12, 2, 3, "e:cedar_stool"); w.put(11, 2, 5, "e:cedar_stool"); w.put(11, 3, 4, "e:bread_crate"); for (int b = 2; b <= 4; b++) w.put(1, 3, b, "e:coat_hooks", 'R'); w.put(1, 2, 1, "water_cauldron[level=3]"); w.put(4, 3, 1, "e:dispatch_board", 'B'); w.sign(4, 4, -1, 'F', "WAYHOUSE", "no coin?", "come in", "anyway"); done("wayhouse", w, 9, 6);
        var t = near("tavern", 14, 34, 11, 10); Timber.barn(t, 6, new Style(Timber.UMBER, "fern", "jungle", Timber.RUST, true), "spruce_planks", 2, false, true);
        counter(t, 5, 8, 6); t.put(6, 3, 6, "e:ceramic_plate_stack"); for (int a = 5; a <= 9; a++) t.put(a, 2, 8, "barrel[facing=" + Canvas.SIDE[t.side('F')] + "]"); for (int b : new int[] {2, 5}) { t.put(2, 2, b, "e:cedar_table"); t.put(1, 2, b, "e:cedar_stool"); t.put(3, 2, b, "e:cedar_stool"); t.put(2, 3, b, b == 2 ? "e:way_lantern" : "cake"); } t.put(2, 2, 8, "campfire"); t.put(9, 2, 2, "note_block"); t.put(9, 2, 3, "e:cedar_stool"); t.sign(3, 4, -1, 'F', "THE SPARE", "WHEEL", "pie, pie", "or pie"); done("tavern", t, 7, 7);
        var k = near("courier", 72, 60, 9, 10); Timber.house(k, 2, new Style(Timber.HONEY, "fern", "oak", Timber.MOSS, true), "birch_planks", true);
        counter(k, 1, 3, 6); k.put(2, 3, 6, "e:parcel_stack", 'F'); for (int a = 1; a <= 3; a++) { k.put(a, 2, 8, "e:letter_rack", 'F'); k.put(a, 3, 8, a == 2 ? "e:route_board" : "e:letter_rack", 'F'); } k.put(1, 3, 2, "e:satchel_hooks", 'R'); k.put(1, 3, 3, "e:satchel_hooks", 'R'); k.put(1, 2, 4, "e:parcel_stack", 'R'); k.put(4, 4, 4, Timber.LAMP); upstairs(k, "lime", 1); k.sign(2, 3, -1, 'F', "COURIER", "today, maybe", "", ""); k.put(7, 3, -1, "e:sign_courier", 'L'); done("courier", k, 2, 7);
    }

    // ---- Brookside ----

    private void brookside() {
        var f = near("clinic", -18, 34, 13, 11); Timber.barn(f, 6, new Style(Timber.HONEY, "fern", "birch", Timber.SILVER, true), "smooth_stone", 2, false, true);
        for (int a : new int[] {1, 3, 5}) { f.bed(a, 2, 8, "white", 'B'); f.put(a + 1, 2, 9, "e:cedar_drawer_cabinet", 'F'); f.put(a + 1, 3, 9, a == 3 ? "e:way_lantern" : "potted_oxeye_daisy"); } counter(f, 8, 10, 5); f.put(9, 3, 5, "e:physicians_tray", 'F'); f.put(10, 3, 5, "e:sealed_jars", 'F'); for (int a = 8; a <= 11; a++) { f.put(a, 2, 9, "e:medicine_shelf", 'F'); f.put(a, 3, 9, a % 2 == 0 ? "e:hanging_herb_bundle" : "e:vessel_shelf", 'F'); } f.put(1, 2, 2, "e:cedar_bench", 'R'); f.put(1, 2, 3, "e:cedar_bench", 'R'); f.put(11, 2, 2, "e:porcelain_washstand", 'L'); f.put(11, 2, 7, "brewing_stand"); for (int h = 2; h <= 4; h++) f.put(7, h, 8, "e:linen_privacy_screen", 'R');
        f.sign(4, 4, -1, 'F', "HEALER", "wheels, axes", "bees", "and pride"); done("clinic", f, 9, 7);
        var w = near("washhouse", -30, 52, 11, 9); Timber.barn(w, 5, new Style(Timber.GREY, "fern", "oak", Timber.MOSS, false), "stone_bricks", 5, true, false); for (int a = 3; a <= 7; a += 2) w.put(a, 2, 5, "water_cauldron[level=3]"); for (int a = 1; a <= 9; a++) if (a != 5) w.put(a, 4, 6, "e:washing_line", 'F'); w.put(1, 2, 2, "e:wicker_basket"); w.put(1, 2, 3, "e:folded_linen"); w.put(9, 2, 7, "e:cedar_counter", 'F'); w.put(8, 2, 7, "e:cedar_counter", 'F'); w.put(8, 3, 7, "e:folded_linen"); w.sign(2, 3, -1, 'F', "WASHHOUSE", "gossip is", "free", ""); done("washhouse", w, 5, 6);
        var b = near("books", -20, -48, 9, 10); Timber.house(b, 2, new Style(Timber.UMBER, "fern", "dark_oak", Timber.MOSS, true), "oak_planks", true); counter(b, 1, 3, 6); b.put(2, 3, 6, "e:stacked_books"); for (int a = 1; a <= 4; a++) for (int h = 2; h <= 3; h++) b.put(a, h, 8, "bookshelf"); b.put(1, 2, 2, "bookshelf"); b.put(1, 3, 2, "e:stacked_books"); b.put(1, 2, 4, "e:cedar_bench", 'R'); b.put(4, 4, 4, Timber.LAMP); upstairs(b, "green", 0); b.sign(2, 3, -1, 'F', "READING", "ROOM", "it doesn't", "travel yet"); done("books", b, 2, 7);
    }

    // ---- Flint Lane ----

    private void flintLane() {
        var j = near("joiner", 32, -52, 13, 10); Timber.barn(j, 6, new Style(Timber.HONEY, "fern", "birch", Timber.RUST, true), "e:boardwalk", 5, true, true);
        for (int a = 2; a <= 4; a++) j.put(a, 2, 5, "e:cedar_table"); j.put(3, 3, 5, "e:cedar_drawer_cabinet", 'F'); j.put(9, 2, 5, "stonecutter", 'F'); j.put(10, 2, 5, "crafting_table"); for (int a = 1; a <= 11; a++) if (a != 6 && a != 7) j.put(a, 2, 8, a < 4 ? "e:sawn_boards" : a < 6 ? "e:smith_tool_rack" : a < 10 ? "e:timber_stack" : "e:council_chair", 'F'); j.put(1, 3, 8, "e:sawn_boards", 'F'); j.sign(2, 4, -1, 'F', "JOINER", "doors, stairs", "coffins", "(half price)"); done("joiner", j, 6, 6);
        var k = near("smithy", 58, -40, 11, 10); Timber.barn(k, 6, new Style(Timber.STONE, "rust", "spruce", Timber.SILVER, false), "cobblestone", 5, true, true); k.put(2, 2, 8, "blast_furnace", 'F'); k.put(3, 2, 8, "lava_cauldron"); k.put(4, 2, 8, "furnace", 'F'); k.put(4, 2, 5, "anvil", 'R'); k.put(1, 2, 5, "e:smith_tool_rack", 'R'); k.put(1, 2, 4, "e:smith_tool_rack", 'R'); k.put(9, 2, 8, "e:cart_wheel", 'L'); k.put(9, 2, 7, "e:wheel_stack"); k.put(9, 2, 5, "smithing_table"); k.put(8, 2, 8, "water_cauldron[level=3]"); Timber.chimney(k, 3, 9, 16); k.sign(2, 4, -1, 'F', "TINKER", "& SMITH", "hinges, pots", "dignity"); done("smithy", k, 6, 6);
        var t = near("tailor", 72, -44, 9, 10); Timber.house(t, 2, new Style(Timber.GREY, "rust", "jungle", Timber.RUST, true), "spruce_planks", true); counter(t, 1, 3, 6); t.put(1, 3, 6, "e:folded_linen"); t.put(1, 2, 8, "loom", 'F'); t.put(2, 2, 8, "loom", 'F'); t.put(3, 2, 8, "e:blanket_stack", 'F'); t.put(1, 3, 2, "e:coat_hooks", 'R'); t.put(1, 3, 3, "e:coat_hooks", 'R'); t.put(1, 2, 4, "green_wool"); t.put(1, 3, 4, "orange_wool"); t.put(4, 4, 4, Timber.LAMP); upstairs(t, "orange", 1); t.sign(2, 3, -1, 'F', "COATS", "rain in,", "money back", ""); done("tailor", t, 2, 7);
        var s = near("school", 92, -22, 13, 10); Timber.barn(s, 6, new Style("", "fern", "oak", Timber.MOSS, true), "oak_planks", 2, false, true); for (int b : new int[] {3, 5}) for (int a : new int[] {2, 4, 8, 10}) { s.put(a, 2, b, "e:cedar_table"); s.put(a, 2, b - 1, "e:cedar_stool"); if ((a + b) % 3 == 0) s.put(a, 3, b, "e:leaf_marker".isEmpty() ? "" : "e:stacked_books"); } s.put(6, 2, 7, "e:charter_lectern", 'F'); for (int a : new int[] {4, 5, 7, 8}) s.put(a, 3, 8, "e:route_board", 'F'); for (int h = 2; h <= 4; h++) { s.put(1, h, 8, "bookshelf"); s.put(11, h, 8, "bookshelf"); } s.sign(3, 4, -1, 'F', "SCHOOL", "first lesson:", "read it twice", ""); done("school", s, 7, 6);
        var l = near("lampmaker", 92, 20, 9, 9); Timber.house(l, 2, new Style(Timber.HONEY, "rust", "birch", Timber.MOSS, true), "birch_planks", true); counter(l, 1, 3, 5); l.put(1, 3, 5, "e:way_lantern"); l.put(3, 3, 5, "e:candle_rack", 'F'); l.put(1, 2, 7, "e:candle_rack", 'F'); l.put(2, 2, 7, "smoker", 'F'); l.put(3, 2, 7, "e:candle_rack", 'F'); l.put(1, 2, 2, "e:bee_skep", 'R'); l.put(4, 4, 4, Timber.LAMP); upstairs(l, "white", 0); l.sign(2, 3, -1, 'F', "WAX & WICKS", "the bees did", "most of it", ""); done("lampmaker", l, 2, 6);
    }

    // ---- Orchard End ----

    private void orchardEnd() {
        var f = near("bakery", -50, 46, 9, 10); Timber.house(f, 2, new Style("", "rust", "oak", Timber.RUST, true), "birch_planks", true); counter(f, 1, 3, 6); f.put(1, 3, 6, "e:bread_crate"); f.put(3, 3, 6, "cake"); f.put(1, 2, 8, "smoker", 'F'); f.put(2, 2, 8, "furnace", 'F'); f.put(3, 2, 8, "e:cedar_counter", 'F'); f.put(3, 3, 8, "e:bread_crate"); f.put(1, 2, 2, "e:open_grain_sack"); f.put(1, 2, 3, "e:grain_sacks", 'R'); f.put(4, 4, 4, Timber.LAMP); upstairs(f, "white", 1); f.sign(2, 3, -1, 'F', "BAKERY", "honey bread", "travel cakes", "crumbs"); done("bakery", f, 2, 7);
        var b = near("preserves", 0, 84, 13, 10); Timber.barn(b, 6, new Style(Timber.HONEY, "rust", "oak", Timber.MOSS, true), "birch_planks", 3, true, true); for (int a = 1; a <= 11; a++) { b.put(a, 2, 8, "e:preserve_shelf", 'F'); if (a % 3 != 0) b.put(a, 3, 8, "e:preserve_shelf", 'F'); } counter(b, 3, 5, 5); b.put(3, 3, 5, "e:copper_cookpot"); b.put(4, 3, 5, "e:cutting_board", 'F'); b.put(9, 2, 5, "campfire"); b.put(1, 2, 3, "e:apple_crate"); b.put(1, 2, 4, "e:apple_crate"); b.put(1, 3, 3, "e:apple_crate"); b.put(11, 2, 3, "barrel[facing=up]"); b.put(11, 2, 4, "e:mushroom_crate"); b.sign(2, 4, -1, 'F', "PRESERVES", "summer,", "in a jar", ""); done("preserves", b, 7, 6);
        var g = near("greengrocer", 30, 76, 9, 9); Timber.house(g, 2, new Style(Timber.GREY, "fern", "birch", Timber.SILVER, true), "spruce_planks", true); counter(g, 1, 3, 5); g.put(1, 3, 5, "e:apple_crate"); g.put(3, 3, 5, "e:garden_crate"); g.put(1, 2, 7, "e:garden_crate"); g.put(2, 2, 7, "e:mushroom_crate"); g.put(3, 2, 7, "e:apple_crate"); g.put(1, 2, 2, "pumpkin"); g.put(1, 2, 3, "e:garden_crate"); g.put(4, 4, 4, Timber.LAMP); upstairs(g, "lime", 1); Timber.awning(g, 1, 1, 4); g.sign(2, 3, -1, 'F', "GROWERS", "we don't need", "a road for", "this one"); done("greengrocer", g, 2, 6);
    }
    /** Apple trees in rows, skeps between flowers, and beds of greens wherever Orchard End has a flat piece left. */
    private void orchard() {
        patch(-104, 62, -66, 104, 0); patch(-18, 88, 24, 92, 1); patch(-58, 72, -48, 84, 1); patch(68, 88, 80, 104, 2); patch(24, 100, 60, 108, 2); patch(-104, -56, -82, -40, 2); patch(-24, 100, 16, 108, 2);
        for (int[] q : new int[][] {{-62, 76}, {-60, 80}, {-64, 80}, {-62, 84}, {-60, 88}, {-65, 87}}) if (open(q[0], q[1])) { int g = c.ground(q[0], q[1]); c.set(q[0], g + 1, q[1], "e:bee_skep[facing=south]"); }
        places.put("apiary", new Place("apiary", at(-66, 68), at(-66, 68))); places.put("orchard", new Place("orchard", at(-74, 40), at(-74, 40)));
        greens.add(at(-74, 32)); greens.add(p(0, 20)); greens.add(at(14, 66)); greens.add(at(80, -10)); greens.add(at(-29, 26));
    }
    /** The street nearest to this spot. */
    private int[] at(int x, int z) { for (int r = 0; r < 40; r++) for (int dx = -r; dx <= r; dx++) for (int dz = -r; dz <= r; dz++) if (Math.max(Math.abs(dx), Math.abs(dz)) == r && c.street(x + dx, z + dz) && c.free(x + dx, c.ground(x + dx, z + dz) + 1, z + dz)) return p(x + dx, z + dz); return p(0, 5); }
    private void patch(int x0, int z0, int x1, int z1, int kind) {
        for (int x = x0; x <= x1; x++) for (int z = z0; z <= z1; z++) {
            if (!open(x, z)) continue; int g = c.ground(x, z), a = x - x0, b = z - z0;
            if (kind == 0) { if (a % 7 == 3 && b % 7 == 3) { if (Timber.tree(c, x, z, 6)) c.set(x, g, z, "rooted_dirt"); } else if (a % 7 == 0 && b % 3 != 0) { c.set(x, g, z, "grass_block"); c.add(x, g + 1, z, new String[] {"oxeye_daisy", "dandelion", "short_grass", "e:lavender"}[Canvas.hash(x, z, 4)]); } }
            else if (kind == 1) { c.set(x, g, z, "grass_block"); if (Canvas.hash(x, z, 3) > 0) c.add(x, g + 1, z, new String[] {"oxeye_daisy", "cornflower", "dandelion", "e:lavender", "allium", "short_grass"}[Canvas.hash(x, z, 6)]); }
            else { boolean flat = true; for (int k = 0; k < 4; k++) flat &= c.in(x + Canvas.DX[k], z + Canvas.DZ[k]) && c.ground(x + Canvas.DX[k], z + Canvas.DZ[k]) >= g; if (!flat || a % 4 == 0) { c.set(x, g, z, "grass_block"); if (a % 4 == 0 && b % 5 == 2) c.add(x, g + 1, z, "e:wattle_fence[facing=north]"); continue; } if (a % 4 == 2 && b % 6 == 3) { c.set(x, g, z, "water"); c.set(x, g - 1, z, "clay"); continue; } c.set(x, g, z, "farmland[moisture=7]"); c.set(x, g + 1, z, new String[] {"carrots[age=7]", "beetroots[age=3]", "potatoes[age=7]", "wheat[age=7]"}[Math.floorMod(a / 4 + b / 9, 4)]); }
        }
        fields.add(at((x0 + x1) / 2, (z0 + z1) / 2));
    }

    // ---- Bound Stones ----

    private void boundStones() {
        var f = near("court", 62, 12, 17, 12); Timber.barn(f, 7, new Style(Timber.STONE, "fern", "dark_oak", Timber.SILVER, true), "polished_andesite", 5, true, false);
        for (int a : new int[] {6, 8, 10}) f.put(a, 2, 9, "e:council_chair", 'F'); for (int a = 5; a <= 11; a++) if (a != 7 && a != 9) f.put(a, 2, 7, "e:cedar_table"); f.put(6, 3, 7, "e:stacked_books"); f.put(10, 3, 7, "e:way_lantern"); f.put(8, 3, 7, "e:merchant_balance", 'F'); for (int b = 3; b <= 5; b += 2) for (int a : new int[] {3, 4, 5, 11, 12, 13}) f.put(a, 2, b, "e:cedar_bench", 'B'); for (int a : new int[] {2, 3, 4, 12, 13, 14}) for (int h = 2; h <= 4; h++) f.put(a, h, 10, h == 3 ? "e:letter_rack" : "bookshelf", 'F', h == 3); f.put(8, 5, 10, "e:harth_banner", 'F'); f.put(1, 2, 2, "e:charter_lectern", 'R'); f.put(15, 2, 2, "e:charter_lectern", 'L');
        f.sign(4, 4, -1, 'F', "BOUND STONES", "three listen", "two talk", "nobody bows"); done("court", f, 8, 8);
        var r = near("roadstore", 92, -2, 13, 11); Timber.barn(r, 6, new Style(Timber.GREY, "rust", "spruce", Timber.MOSS, true), "gravel", 5, true, true); goods(r, 2, "e:warning_stone", "e:distance_stone", "e:sawn_boards", "e:gathered_stone", "e:finger_post"); r.put(2, 2, 2, "e:smith_tool_rack", 'R'); r.sign(2, 4, -1, 'F', "ROAD STORE", "holes filled", "while you", "complain"); done("roadstore", r, 6, 4);
        var w = near("watch", 44, -24, 11, 10); Timber.barn(w, 6, new Style(Timber.UMBER, "fern", "dark_oak", Timber.RUST, true), "stone_bricks", 2, false, true); w.put(1, 2, 8, "e:bastion_weapon_display", 'F'); w.put(2, 2, 8, "e:harbour_rope_coil"); w.put(5, 3, 8, "e:route_board", 'F'); w.put(4, 3, 8, "e:dispatch_board", 'F'); w.bed(8, 2, 6, "green", 'B'); w.bed(9, 2, 6, "green", 'B'); w.put(4, 2, 5, "e:cedar_table"); w.put(5, 2, 5, "e:cedar_table"); w.put(5, 3, 5, "e:way_lantern"); w.put(4, 2, 6, "e:cedar_stool"); w.put(1, 3, 2, "e:coat_hooks", 'R'); w.put(1, 3, 3, "e:coat_hooks", 'R'); w.put(9, 2, 2, "e:warning_stone", 'L'); w.sign(3, 4, -1, 'F', "WAYKEEPERS", "lost? hurt?", "knock hard", ""); done("watch", w, 6, 6);
    }

    // ---- homes ----

    /** Along every road, on both sides, wherever there is still room for a house and its porch. */
    private void homes() {
        for (int k : new int[] {0, 7, 3, 4, 5, 6, 2, 1, 9, 8}) {
            var road = ROADS.get(k); var at = curve(road.points); int most = k == 8 ? 2 : k == 9 ? 3 : 9;
            for (int side : new int[] {1, -1}) for (int s = 20, built = 0; s < at.size() - 8 && built < most && homes.size() < 46; s += 9) {
                double[] a = at.get(s), b = at.get(Math.min(at.size() - 1, s + 4)); double dx = b[0] - a[0], dz = b[1] - a[1], len = Math.hypot(dx, dz); if (len < .1 || Math.abs(a[0]) > 100 || Math.abs(a[1]) > 100) continue;
                int n = count, w = n % 5 == 2 ? 9 : 7, d = 8 + n % 3, floors = n % 7 == 3 ? 1 : 2, x = (int) Math.round(a[0] - dz / len * side * (road.half + 5 + d / 2.0)), z = (int) Math.round(a[1] + dx / len * side * (road.half + 5 + d / 2.0));
                String id = "home" + homes.size(); var f = near(id, x, z, w, d, 2, 3 + n % 2, 7); if (f == null) continue; count++; built++;
                var style = Style.of(n); Timber.house(f, floors, style, n % 2 == 0 ? "birch_planks" : "spruce_planks", n % 4 != 1); Timber.home(f, floors, style, n); homes.add(id); done(id, f, w / 2, d / 2); garden(f, n);
            }
        }
    }
    /** Beside the porch and along the walls: flowers, firewood, a wheel that waits to be mended. */
    private void garden(Frame f, int n) {
        for (int a = 0; a < f.w; a++) for (int b = -3; b < 0; b++) {
            int x = f.x(a, b), z = f.z(a, b), g = c.ground(x, z); if (c.street(x, z) || !c.get(x, g, z).isEmpty() || !c.free(x, g + 1, z) || g != f.base) continue; c.set(x, g, z, "grass_block"); int k = Canvas.hash(x, z, 9);
            if (k < 6) c.set(x, g + 1, z, new String[] {"fern", "oxeye_daisy", "e:garden_hosta", "short_grass", "cornflower", "e:lavender"}[k]);
        }
        String[] by = {"e:timber_stack", "e:cart_wheel", "barrel[facing=up]", "e:bee_skep", "e:wheel_stack", "e:cedar_bench"}; int b = f.d / 2;
        for (int s : new int[] {-1, f.w}) { int x = f.x(s, b), z = f.z(s, b), k = (n + (s < 0 ? 0 : 3)) % by.length; if (c.in(x, z) && !c.street(x, z) && c.ground(x, z) == f.base) f.add(s, 1, b, by[k].contains("[") || by[k].equals("e:wheel_stack") ? by[k] : by[k] + "[facing=" + Canvas.SIDE[f.side(s < 0 ? 'L' : 'R')] + "]"); if (k == 0) f.add(s, 1, b + 1, "e:timber_stack[facing=" + Canvas.SIDE[f.side(s < 0 ? 'L' : 'R')] + "]"); }
    }

    // ---- between the houses ----

    /** What was levelled and what was not grow together again. */
    private void smooth() {
        double[] h = new double[SIDE * SIDE]; for (int x = MIN; x <= MAX; x++) for (int z = MIN; z <= MAX; z++) h[i(x, z)] = c.ground(x, z);
        for (int turn = 0; turn < 10; turn++) for (int x = MIN + 1; x < MAX; x++) for (int z = MIN + 1; z < MAX; z++) { int k = i(x, z); if (flat[k] || water[k] || c.street(x, z) || taken[k] != null || !c.get(x, c.ground(x, z), z).isEmpty()) continue; h[k] = (h[k] * 2 + h[k - 1] + h[k + 1] + h[k - SIDE] + h[k + SIDE]) / 6; }
        for (int x = MIN + 1; x < MAX; x++) for (int z = MIN + 1; z < MAX; z++) { int k = i(x, z); if (!flat[k] && !water[k] && !c.street(x, z) && taken[k] == null && c.get(x, c.ground(x, z), z).isEmpty() && c.free(x, c.ground(x, z) + 1, z)) c.ground(x, z, (int) Math.max(stream[k] < 6 ? WATER + 1 : -9, Math.round(h[k]))); }
    }
    /** Three gates that cannot be shut, with a low palisade beside them. */
    private void gates() {
        for (int k = 0; k < 3; k++) {
            var at = curve(ROADS.get(k).points); int s = at.size() - 1; while (s > 0 && Math.max(Math.abs(at.get(s)[0]), Math.abs(at.get(s)[1])) > 99) s--; double[] q = at.get(s), o = at.get(s - 6); boolean alongX = Math.abs(q[0] - o[0]) > Math.abs(q[1] - o[1]); int x = (int) Math.round(q[0]), z = (int) Math.round(q[1]), top = 0;
            for (int j = -26; j <= 26; j++) {
                int px = alongX ? x : x + j, pz = alongX ? z + j : z; if (!c.in(px, pz)) continue; int g = c.ground(px, pz); boolean post = Math.abs(j) == 5 || Math.abs(j) == 4;
                if (post) { top = Math.max(top, g); c.street(px, pz, false); for (int y = g - 1; y <= SQUARE + 9; y++) if (y > g) c.set(px, y, pz, Math.abs(j) == 5 ? y < g + 3 ? Timber.STONE : Timber.POST : y > SQUARE + 7 ? Timber.CARVED : "air"); }
                else if (Math.abs(j) > 5 && open(px, pz)) { c.set(px, g, pz, "rooted_dirt"); c.set(px, g + 1, pz, "e:palisade[facing=" + (alongX ? "west" : "north") + "]"); flat[i(px, pz)] = true; if (j % 6 == 0) { c.set(px, g + 1, pz, "birch_log"); c.set(px, g + 2, pz, "birch_log"); c.set(px, g + 3, pz, "e:way_lantern"); } }
            }
            int y = SQUARE + 9; for (int j = -5; j <= 5; j++) for (int t = -1; t <= 1; t++) { int px = alongX ? x + t : x + j, pz = alongX ? z + j : z + t; if (t == 0) { c.set(px, y, pz, Timber.CARVED); c.set(px, y + 1, pz, "e:rust_shingle_ridge[facing=" + (alongX ? "north" : "east") + "]"); if (Math.abs(j) == 2) c.set(px, y - 1, pz, Timber.LAMP); } else if (j == 0) c.set(px, y, pz, "e:harth_banner[facing=" + (alongX ? t < 0 ? "west" : "east" : t < 0 ? "north" : "south") + "]"); }
            int bx = x - (int) Math.signum(x) * (alongX ? 4 : 0), bz = z - (int) Math.signum(z) * (alongX ? 0 : 4); posts.add(p(bx, bz));
        }
    }
    private void streetFurniture() {
        for (var road : ROADS) {
            var at = curve(road.points); int every = road.kind == 0 ? 26 : road.kind == 1 ? 34 : 48;
            for (int s = every / 2, n = 0; s < at.size() - 4; s += every, n++) {
                double[] a = at.get(s), b = at.get(s + 3); double dx = b[0] - a[0], dz = b[1] - a[1], len = Math.hypot(dx, dz); if (len < .1 || Math.hypot(a[0], a[1]) < 26) continue; int side = n % 2 == 0 ? 1 : -1;
                int x = (int) Math.round(a[0] - dz / len * side * (road.half + 1.2)), z = (int) Math.round(a[1] + dx / len * side * (road.half + 1.2)); if (open(x, z)) { Timber.lamp(c, x, z); c.set(x, c.ground(x, z), z, "gravel"); }
                int ox = (int) Math.round(a[0] + dz / len * side * (road.half + 1.2)), oz = (int) Math.round(a[1] - dx / len * side * (road.half + 1.2)); if (n % 3 == 1 && open(ox, oz)) { c.set(ox, c.ground(ox, oz) + 1, oz, new String[] {"e:finger_post", "e:cedar_bench", "e:warning_stone", "e:distance_stone"}[Canvas.hash(ox, oz, 4)] + "[facing=" + Canvas.SIDE[side((int) Math.round(dz * side * -9), (int) Math.round(dx * side * 9))] + "]"); }
            }
        }
        // Carts that wait, carts that are late, and one that has not moved since spring.
        int[][] carts = {{-24, 4, 1, 0}, {-60, 12, 0, 1}, {-78, 10, 1, 2}, {-98, 4, 1, 0}, {20, 24, 0, 3}, {40, 40, 1, 1}, {-56, -10, 0, 2}, {4, -40, 0, 0}, {-60, -92, 1, 4}, {84, 92, 1, 1}, {16, -100, 0, 4}};
        for (int[] q : carts) for (int r = 0; r < 7; r++) { int x = q[0] + Canvas.hash(q[0], r, 2 * r + 1) - r, z = q[1] + Canvas.hash(q[1], r, 2 * r + 1) - r; boolean free = true; for (int i = -1; i <= 4; i++) for (int j = -1; j <= 4; j++) free &= c.in(x + i, z + j) && !c.street(x + i, z + j) && open(x + i, z + j) && !flat[i(x + i, z + j)]; if (!free) continue; Timber.cart(c, x, z, q[2] == 1, new String[] {"e:cargo_crate", "hay_block", "e:apple_crate", "e:cargo_stack", "birch_log"}[q[3]]); break; }
        for (int[] q : new int[][] {{-12, 19}, {12, 20}}) for (int y = 1; y <= 7; y++) stand(q[0], q[1], Timber.POST); for (int[] q : new int[][] {{-12, 19}, {12, 20}}) for (int y = 1; y <= 7; y++) c.set(q[0], SQUARE + y, q[1], y == 7 ? Timber.CARVED : Timber.POST);
        for (int x = -11; x <= 11; x++) if (c.free(x, SQUARE + 7, 19)) c.set(x, SQUARE + 7, 19, "e:route_ribbons[facing=north]");
        for (int[] q : new int[][] {{0, -20}, {-20, 3}, {18, 18}, {-62, -10}, {-26, -70}, {40, 40}, {72, -10}, {-60, 52}, {22, 64}, {60, 60}}) posts.add(at(q[0], q[1]));
    }
    /** Woods to the edge of the map: tall and mixed outside, coppiced clumps near Mossgate, a single tree wherever a yard has room. */
    private void woods() {
        for (int x = MIN + 3; x < MAX - 2; x += 4) for (int z = MIN + 3; z < MAX - 2; z += 4) {
            int px = x + Canvas.hash(x, z, 4) - 1, pz = z + Canvas.hash(z, x, 4) - 1; if (!c.in(px, pz) || !open(px, pz)) continue; double r = Math.hypot(px, pz); boolean deep = r > 84; int roll = Canvas.hash(px, pz, 10);
            if (roll < (deep ? 2 : r > 60 ? 4 : 6)) continue; boolean near = false; int gap = deep ? 2 : 3; for (int dx = -gap; dx <= gap; dx++) for (int dz = -gap; dz <= gap; dz++) near |= c.street(px + dx, pz + dz) || taken(px + dx, pz + dz) != null; if (near) continue;
            boolean cut = px < -20 && px > -84 && pz < -50 && pz > -110; int k = Canvas.hash(pz, px, 12);
            if (cut && k < 5) { if (k < 2) { int g = c.ground(px, pz); c.set(px, g, pz, "podzol"); c.set(px, g + 1, pz, "e:counted_stump[facing=" + Canvas.SIDE[k * 2] + "]"); } else Timber.tree(c, px, pz, 7); continue; }
            Timber.tree(c, px, pz, k < 4 ? 0 : k < 6 ? 1 : k < 8 ? 2 : k == 8 ? 3 : k == 9 ? 4 : k == 10 ? 5 : 1);
        }
    }
    /** The skin of everything that nobody has covered yet. */
    private void last() {
        for (int x = MIN; x <= MAX; x++) for (int z = MIN; z <= MAX; z++) {
            int g = c.ground(x, z), low = g; for (int k = 0; k < 4; k++) if (c.in(x + Canvas.DX[k], z + Canvas.DZ[k])) low = Math.min(low, c.ground(x + Canvas.DX[k], z + Canvas.DZ[k])); boolean built = taken(x, z) != null || c.street(x, z) || flat[i(x, z)], steep = g - low >= 2;
            if (!wet(x, z) && c.get(x, g, z).isEmpty()) {
                int k = Canvas.hash(x, z, 14); boolean under = false; for (int y = 3; y <= 12 && !under; y++) under = c.get(x, g + y, z).contains("leaves");
                c.set(x, g, z, steep ? Timber.MOSSY : stream[i(x, z)] < 4.2 && k < 5 ? k < 2 ? "gravel" : "mud" : under && k < 5 ? k < 2 ? "podzol" : "moss_block" : "grass_block"); String top = c.get(x, g, z);
                if (stream[i(x, z)] < 4.4 && k > 9 && g == WATER + 1) { c.set(x, g, z, "grass_block"); c.add(x, g + 1, z, k == 10 ? "e:garden_hosta" : "fern"); }
                else if (top.equals("grass_block")) { if (k < 5) c.add(x, g + 1, z, k < 3 ? "short_grass" : new String[] {"fern", "oxeye_daisy", "cornflower", "dandelion", "azalea", "fern"}[Canvas.hash(z, x, 6)]); } else if (top.equals("podzol") && k == 0) c.add(x, g + 1, z, Canvas.hash(z, x, 2) == 0 ? "brown_mushroom" : "red_mushroom");
            }
            for (int y = Math.max(low - 1, Canvas.LOW); y < g; y++) if (c.get(x, y, z).isEmpty()) c.set(x, y, z, steep || built ? (x + z + y * 3) % 4 == 0 ? Timber.MOSSY : Timber.STONE : "dirt");
        }
    }

    /** Checks without a world: nothing overlaps, and every door can be reached from the crossing. */
    @Override public String check() { return test("Harth", p(5, 5), "registry", "freehands", "bank", "wagons", "depot0", "depot1", "depot2", "carriers", "weigh", "wheelwright", "saddler", "sawmill", "coppice", "charcoal", "inn", "guild", "wayhouse", "tavern", "courier", "clinic", "washhouse", "books", "joiner", "smithy", "tailor", "school", "lampmaker", "bakery", "preserves", "greengrocer", "court", "roadstore", "watch"); }
    public static void main(String[] a) { System.out.println(get().check()); }
}
