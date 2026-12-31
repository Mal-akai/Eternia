package eternia.city.ordel;

import eternia.city.ordel.Builder.Style;
import eternia.city.ordel.Canvas.Frame;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Ordel, the city of the Two Banks, from docs/lore/ORDEL.md. The river runs from north to south through the middle, 0, 0 is
 * the middle of the Broad Crossing. No walls, no palace, no grid: streets bend with the river, and what matters stands where
 * its water, its height or its trade is. West: Millbank, the market and Commons Rise, Repair Row, Reed Quay. East: Quietbank,
 * High Steps, Sedgeward, and the Green Rows all round. How to add to it: docs/ORDEL.md.
 */
public final class OrdelPlan {
    public static final int MIN = -112, SIDE = 224, MAX = MIN + SIDE - 1;
    /** The top block of the river, seen from the street. */
    public static final int WATER = -3, BED = -7;

    /** Somewhere to go: the street in front of it and a free spot inside. */
    public record Place(String id, int[] door, int[] in) {}
    public final Canvas c = new Canvas(MIN, SIDE);
    public final Map<String, Place> places = new LinkedHashMap<>();
    /** The homes, in the order they were built, by the names of their places. */
    public final List<String> homes = new ArrayList<>();
    public final List<int[]> fields = new ArrayList<>(), posts = new ArrayList<>(), greens = new ArrayList<>();
    /** What does not fit: two buildings on one spot, a door without a street. Empty in a sound plan. */
    public final List<String> faults = new ArrayList<>();
    private final String[] taken = new String[SIDE * SIDE];
    /** Which place each spot under a roof belongs to. */
    private final String[] rooms = new String[SIDE * SIDE];
    private int count;

    private static OrdelPlan plan;
    /** Drawn once; kept for the people, who find their way by it (about 7 MB). */
    public static synchronized OrdelPlan get() { if (plan == null) plan = new OrdelPlan(); return plan; }

    /** The middle of the river. */
    public static int river(int z) { return (int) Math.round(6 * Math.sin(z / 34.0)); }
    static int west(int z) { return -44 + (int) Math.round(3 * Math.sin(z / 26.0)); }
    static int east(int z) { return 43 + (int) Math.round(3 * Math.sin(z / 30.0 + 1)); }
    static boolean basin(int x, int z) { return x >= -36 && x <= river(z) && z >= 71 && z <= 97; }
    public static boolean wet(int x, int z) { return Math.abs(x - river(z)) <= 7 || basin(x, z); }

    private OrdelPlan() {
        land(); streets();
        crossing(); millbank(); commons(); market(); services(); repairRow(); quay(); quietbank(); highSteps(); sedgeward(); greenRows();
        banks(); streetFurniture(); trees(); last();
    }

    // ---- land, water, streets ----

    private void land() {
        for (int x = MIN; x <= MAX; x++) for (int z = MIN; z <= MAX; z++) {
            int g = 0;
            if (x >= -76 && x <= -53 && z >= -32 && z <= -5) g = 3;
            if (x >= -52 && x <= -50 && z >= -21 && z <= -15) g = -49 - x;                     // up to the Commons
            if (x >= 50 && x <= 110 && z >= -64 && z <= -42) g = Math.min(6, 110 - x);
            if (x >= 57 && x <= 63 && z >= -41 && z <= -36) g = -35 - z;                       // the High Steps themselves
            if (wet(x, z)) {
                g = BED + (basin(x, z) || Math.abs(x - river(z)) < 6 ? 0 : 1);
                c.set(x, g, z, Canvas.hash(x, z, 5) == 0 ? "clay" : Canvas.hash(x, z, 3) == 0 ? "gravel" : "sand");
                for (int y = g + 1; y <= WATER; y++) c.set(x, y, z, "water");
                if (Canvas.hash(x, z, 9) == 0) c.set(x, g + 1, z, "seagrass");
            }
            c.ground(x, z, g);
        }
    }
    private void pave(int x, int z, int kind) {
        if (!c.in(x, z) || wet(x, z)) return;
        c.street(x, z, true);
        int r = (Canvas.hash(Math.floorDiv(x + Canvas.hash(z, 1, 2), 3), Math.floorDiv(z + Canvas.hash(x, 2, 2), 3), 9) + Canvas.hash(x, z, 4)) % 12;
        c.set(x, c.ground(x, z), z, switch (kind) {
            case 0 -> r < 7 ? "e:river_brick" : r < 10 ? "e:old_river_brick" : r < 11 ? "bricks" : "mossy_stone_bricks";       // main streets
            case 1 -> r < 6 ? "cobblestone" : r < 9 ? "mossy_cobblestone" : r < 11 ? "stone_bricks" : "andesite";  // lanes
            case 2 -> r < 6 ? "packed_mud" : r < 9 ? "gravel" : "coarse_dirt";                                                        // farm tracks
            default -> r < 8 ? "spruce_planks" : "stripped_spruce_log[axis=x]";                                                       // decks
        });
    }
    private void streets() {
        for (int z = MIN; z <= MAX; z++) {
            int edge = Math.abs(z) > 104 ? 2 : 1;
            for (int i = -2; i <= 2; i++) { pave(west(z) + i, z, edge == 2 ? 2 : Math.abs(i) == 2 ? 1 : 0); pave(east(z) + i, z, edge == 2 ? 2 : Math.abs(i) == 2 ? 1 : 0); }
            for (int i = 9; i <= 11; i++) { if (z > -68 && z < 66) pave(river(z) - i, z, 0); pave(river(z) + i, z, z > 66 || z < -104 ? 2 : 0); }
            for (int i = -1; i <= 1; i++) { if (Math.abs(z) <= 104) pave(-78 + i, z, 1); if (z > -40 && z <= 104) pave(77 + i, z, 1); }
        }
        for (int x = MIN; x <= MAX; x++) {
            for (int i = -3; i <= 3; i++) if (Math.abs(x - river(i)) > 8) pave(x, i, Math.abs(x) > 80 ? 2 : Math.abs(i) == 3 ? 1 : 0);
            for (int i = -1; i <= 1; i++) for (int lane : new int[] {-66, -34, 34, 64}) {
                if (lane == -34 && x < -48 || lane == -66 && x > 67) continue;
                if (x >= -79 && x <= 78) pave(x, lane + i, 1); else if (lane == 34 || lane == 64 || lane == -66 && x < 0) pave(x, lane + i, 2);
            }
        }
        for (int x = -52; x <= -49; x++) for (int z = -21; z <= -15; z++) pave(x, z, 0);
        for (int x = -56; x <= -53; x++) for (int z = -31; z <= -6; z++) pave(x, z, 0);
        for (int x = 57; x <= 63; x++) for (int z = -41; z <= -36; z++) pave(x, z, 0);
        for (int x = 51; x <= 102; x++) for (int z = -49; z <= -42; z++) pave(x, z, Canvas.hash(x / 2, z / 2, 5) == 0 ? 1 : 0);
        for (int z = 66; z <= 70; z++) for (int x = -41; x <= river(z) - 9; x++) pave(x, z, z == 70 ? 3 : 0);
        for (int z = 71; z <= 98; z++) for (int x = -40; x <= -37; x++) pave(x, z, x == -37 ? 3 : 1);
        for (int x = -40; x <= river(98) - 9; x++) pave(x, 98, 3);
    }

    // ---- putting buildings down ----

    private Frame lot(String what, int x0, int z0, int face, int w, int d) {
        var f = new Frame(c, x0, z0, face, w, d);
        int sx = face % 2 == 0 ? w : d, sz = face % 2 == 0 ? d : w;
        for (int x = x0; x < x0 + sx; x++) for (int z = z0; z < z0 + sz; z++) {
            if (!c.in(x, z)) { faults.add(what + " leaves the map"); return f; }
            int i = (z - MIN) * SIDE + x - MIN;
            if (taken[i] != null) { faults.add(what + " stands on " + taken[i] + " at " + x + ", " + z); return f; }
            if (wet(x, z)) { faults.add(what + " stands in the river at " + x + ", " + z); return f; }
            if (c.street(x, z)) { faults.add(what + " stands on a street at " + x + ", " + z); return f; }
            if (c.ground(x, z) != f.base) { faults.add(what + " stands on a slope at " + x + ", " + z); return f; }
            taken[i] = what;
        }
        return f;
    }
    /** Remembers a place and joins its door to the nearest street in front of it. */
    private void place(String id, Frame f, int door, int inA, int inB) {
        for (int a = 0; a < f.w; a++) for (int b = 0; b < f.d; b++) rooms[(f.z(a, b) - MIN) * SIDE + f.x(a, b) - MIN] = id;
        int[] step = null;
        for (int b = -1; b >= -16; b--) {
            int x = f.x(door, b), z = f.z(door, b);
            if (c.street(x, z)) { step = new int[] {x, z}; break; }
        }
        if (step == null) { faults.add(id + " has no street before its door"); return; }
        for (int b = -1; b >= -16; b--) {
            int x = f.x(door, b), z = f.z(door, b);
            if (c.street(x, z)) break;
            for (int a = -1; a <= 0; a++) { int px = f.x(door + a, b), pz = f.z(door + a, b); if (!c.street(px, pz) && taken[(pz - MIN) * SIDE + px - MIN] == null) pave(px, pz, 1); }
        }
        places.put(id, new Place(id, new int[] {f.x(door, -2), f.z(door, -2)}, new int[] {f.x(inA, inB), f.z(inA, inB)}));
        if (!c.street(f.x(door, -2), f.z(door, -2))) places.put(id, new Place(id, step, new int[] {f.x(inA, inB), f.z(inA, inB)}));
    }
    private Frame house(int x0, int z0, int face, int w, int d, int floors, String id) {
        int n = count++;
        var f = lot(id.isEmpty() ? "home " + n : id, x0, z0, face, w, d); var s = Style.of(n * 5 + 1);
        Builder.shell(f, floors, s, floors > 1 && n % 3 != 2, n % 2 == 0 ? "spruce_planks" : "oak_planks");
        if (id.isEmpty()) { id = "home" + homes.size(); homes.add(id); Builder.home(f, floors, s, n); }
        place(id, f, w / 2, w / 2, d / 2);
        return f;
    }
    /** A home on a plot of 7 by 10: some are narrower, some lower, some stand back from the street behind a front garden. */
    private void home(int x0, int z0, int face, int floors) {
        int k = Canvas.hash(x0, z0, 6), w = k == 1 ? 6 : 7, back = k == 2 || k == 3 ? 1 : 0, d = back > 0 ? 9 : 10;
        house(x0 + (face == 3 ? back : 0), z0 + (face == 0 ? back : 0), face, w, d, floors, "");
    }

    // ---- the Broad Crossing ----

    private void crossing() {
        for (int z = -3; z <= 3; z++) for (int x = -13; x <= 13; x++) {
            int u = Math.abs(x), top = u >= 12 ? 0 : u >= 10 ? 1 : u >= 7 ? 2 : 3;
            boolean rail = Math.abs(z) == 3;
            if (u < 9) c.ground(x, z, top); else if (!wet(x, z)) { c.ground(x, z, top); }
            // Two piers and three arches.
            int from = u >= 12 ? -2 : u == 3 || u == 4 ? BED : u == 2 || u == 5 ? top - 3 : u >= 9 ? BED + 2 : u == 8 ? top - 4 : top - 1;
            for (int y = from; y <= top; y++) if (y > WATER || u == 3 || u == 4 || u >= 9) c.set(x, y, z, y == top ? (Math.abs(z) == 2 ? "stone_bricks" : Canvas.hash(x, z, 4) == 0 ? "e:old_river_brick" : "e:river_brick") : Canvas.hash(x + y, z, 3) == 0 ? "mossy_stone_bricks" : "stone_bricks");
            c.street(x, z, !rail);
            boolean step = u == 11 || u == 9 || u == 6;
            if (rail) {
                c.set(x, top + 1, z, "e:river_brick_parapet[facing=" + (z < 0 ? "north" : "south") + "]");
                if (u == 12 || u == 4) { c.set(x, top + 1, z, "e:river_brick"); c.set(x, top + 2, z, "e:bronze_pole"); c.set(x, top + 3, z, "e:ferry_lantern_top"); }
                if (u == 0) c.set(x, top + 2, z, "potted_cornflower");
            } else if (step) { c.set(x, top, z, "e:river_brick"); }
            if (!rail && (u == 12 || u == 10 || u == 7)) c.set(x, top + 1, z, "e:river_brick_steps[facing=" + (x < 0 ? "east" : "west") + "]");
        }
        for (int side : new int[] {-1, 1}) {   // the banner of the Two Banks, seen from the water
            c.set(0, 2, 4 * side, "e:ordel_banner[facing=" + (side < 0 ? "north" : "south") + "]");
        }
        places.put("crossing", new Place("crossing", new int[] {0, 0}, new int[] {0, 1}));
        // The public closure board and a repaired carved oar at the west end.
        c.set(-15, 1, -5, "e:civic_noticeboard[facing=south]"); c.set(-16, 1, -5, "e:civic_noticeboard[facing=south]");
        c.set(15, 1, 5, "spruce_sign[rotation=8]"); c.signs.add(new Canvas.Sign(15, 1, 5, List.of("BROAD CROSSING", "Neither bank", "owns the river", "")));
        // Timber footbridges further up and down.
        for (int bz : new int[] {-66, 64}) for (int z = bz - 2; z <= bz + 2; z++) for (int x = river(bz) - 9; x <= river(bz) + 9; x++) {
            if (Math.abs(z - bz) == 2) { if (wet(x, bz)) { c.set(x, 1, z, "spruce_fence"); c.set(x, 0, z, "stripped_dark_oak_log[axis=x]"); if ((x - river(bz)) % 5 == 0) { for (int y = BED; y < 0; y++) c.set(x, y, z, "dark_oak_log"); if (Math.abs(x - river(bz)) == 5) c.set(x, 2, z, "lantern"); } } continue; }
            if (!wet(x, z)) continue;
            c.set(x, 0, z, Canvas.hash(x, z, 5) == 0 ? "stripped_spruce_log[axis=z]" : "spruce_planks"); c.ground(x, z, 0); c.street(x, z, true);
        }
    }

    // ---- Millbank ----

    private void millbank() {
        // The mill yard: carts, timber and wheels.
        for (int x = -27; x <= -25; x++) for (int z = -103; z <= -68; z++) if (!c.street(x, z)) pave(x, z, 1);
        for (int x = -24; x <= -14; x++) for (int z = -82; z <= -68; z++) if (!c.street(x, z)) pave(x, z, Canvas.hash(x, z, 3) == 0 ? 2 : 1);
        var s = new Style("oak", "moss", "e:ivory_plaster", Builder.BRICK);
        var f = lot("mill", -23, -96, 3, 13, 11);
        Builder.hall(f, 10, false, s, "spruce_planks", 2, true);
        // An upper floor for the sacks, reached by a ladder.
        for (int a = 1; a < 12; a++) for (int b = 1; b < 10; b++) if (!(a == 11 && b == 1)) f.put(a, 6, b, "spruce_planks");
        for (int h = 2; h <= 6; h++) f.put(11, h, 1, "ladder", 'L');
        for (int a : new int[] {4, 8}) { f.put(a, 2, 7, "e:millstone"); f.put(a, 3, 7, "stripped_oak_log"); f.put(a, 4, 7, "stripped_oak_log"); f.put(a, 5, 7, "stripped_oak_log"); }
        for (int b = 7; b <= 10; b++) f.beam(6, 4, b, "stripped_dark_oak_log", 'B');
        for (int a = 4; a <= 8; a++) if (a != 6) f.beam(a, 4, 7, "stripped_dark_oak_log", 'R');
        for (int[] p : new int[][] {{1, 9}, {2, 9}, {1, 8}, {1, 6}, {10, 9}}) f.put(p[0], 2, p[1], "e:grain_sacks", 'F');
        f.put(10, 2, 3, "e:freight_scale", 'L'); f.put(1, 2, 3, "e:cedar_counter", 'R'); f.put(1, 3, 3, "e:merchant_balance", 'R'); f.put(1, 2, 2, "e:open_grain_sack"); f.put(11, 2, 5, "e:open_grain_sack"); f.put(11, 2, 6, "barrel[facing=up]");
        for (int[] p : new int[][] {{2, 3}, {3, 3}, {2, 5}, {9, 8}, {10, 8}, {6, 9}, {3, 8}}) f.put(p[0], 7, p[1], "e:grain_sacks", 'F');
        f.sign(4, 4, -1, 'F', "", "MILL &", "TOOL YARD", "");
        f.put(8, 5, -1, "e:sign_water", 'L');
        place("mill", f, 6, 6, 4);
        // The wheel, five blocks out from its axle, turning in the river.
        for (int x = -11; x <= -10; x++) for (int dy = -6; dy <= 6; dy++) for (int dz = -6; dz <= 6; dz++) {
            double r = Math.hypot(dy, dz); int y = 1 + dy, z = -90 + dz;
            if (r < 1.2) c.set(x, y, z, "stripped_dark_oak_log[axis=x]");
            else if (r >= 4.4 && r < 5.4) c.set(x, y, z, "spruce_planks");
            else if (r >= 5.4 && r < 6.5 && (dy * dz == 0 || Math.abs(dy) == Math.abs(dz) || Math.floorMod(dy + dz, 3) == 0)) c.set(x, y, z, "spruce_slab[type=" + (dy > 0 ? "bottom" : "top") + (y <= WATER ? ",waterlogged=true" : "") + "]");
            else if (r < 4.4 && (dy == 0 || dz == 0)) c.set(x, y, z, "stripped_spruce_log[axis=" + (dy == 0 ? "z" : "y") + "]");
        }
        c.set(-12, 1, -90, "stripped_dark_oak_log[axis=x]"); c.set(-12, 2, -90, "stripped_dark_oak_log[axis=x]");
        // The floodgate above the mill.
        for (int x = river(-107) - 8; x <= river(-107) + 8; x++) {
            int k = Math.floorMod(x - river(-107) + 8, 4);
            for (int y = BED; y <= 1; y++) if (k == 0) c.set(x, y, -107, "e:old_river_brick"); else if (y >= -2 && y <= 0) c.set(x, y, -107, "spruce_trapdoor[facing=north,open=true,half=bottom]");
            c.set(x, 2, -107, k == 0 ? "e:river_brick" : "stripped_dark_oak_log[axis=x]"); if (k == 0) c.set(x, 3, -107, "e:bronze_pole"); 
            if (k == 2) c.set(x, 3, -107, "e:mooring_post");
        }
        var g = lot("granary", -38, -103, 1, 15, 11); Builder.hall(g, 7, true, new Style("oak", "russet", "white_terracotta", Builder.OLD), "oak_planks", 3, true);
        for (int a = 1; a < 14; a++) for (int b = 6; b < 10; b++) if ((a + b) % 5 != 0 && a != 7) { g.put(a, 2, b, b % 2 == 0 ? "hay_block" : "e:grain_sacks" + "[facing=" + Canvas.SIDE[g.side('F')] + "]"); if (Canvas.hash(a, b, 3) == 0) g.put(a, 3, b, b % 2 == 0 ? "hay_block" : "e:open_grain_sack"); }
        g.put(1, 2, 2, "e:charter_lectern", 'R'); g.put(12, 2, 3, "e:freight_scale", 'F');
        place("granary", g, 7, 7, 4);
        house(-38, -83, 1, 7, 10, 2, "");
        house(-38, -75, 1, 7, 10, 3, "");
        for (int[] p : new int[][] {{-22, -80}, {-21, -80}, {-20, -80}, {-22, -79}}) for (int y = 1; y <= 2; y++) c.set(p[0], y, p[1], "oak_log[axis=x]");
        cart(-19, -74, "hay_block"); cart(-23, -100, "e:grain_sacks[facing=north]"); c.set(-16, 1, -81, "e:harbor_barrels[facing=west]"); c.set(-15, 1, -78, "grindstone[face=floor,facing=west]"); c.set(-17, 1, -81, "e:smith_tool_rack[facing=south]");
        var w = lot("wheelwright", -64, -103, 1, 13, 13); Builder.hall(w, 6, false, Style.of(7), "packed_mud", 5, true);
        for (int[] p : new int[][] {{1, 11}, {2, 11}, {3, 11}}) { w.beam(p[0], 2, p[1], "stripped_oak_log", 'R'); w.beam(p[0], 3, p[1], "stripped_oak_log", 'R'); }
        w.put(10, 2, 11, "e:smith_tool_rack", 'F'); w.put(9, 2, 11, "e:architects_drafting_table", 'F'); w.put(6, 2, 11, "crafting_table"); w.put(1, 2, 5, "e:cedar_counter", 'R'); w.put(1, 2, 6, "stonecutter", 'R'); w.put(11, 2, 5, "e:water_wheel");
        w.sign(2, 4, -1, 'F', "", "WHEELWRIGHT", "", ""); w.put(9, 5, -1, "e:sign_water", 'L');
        place("wheelwright", w, 6, 6, 6);
        house(-62, -86, 1, 7, 10, 2, ""); house(-62, -77, 1, 7, 10, 2, "");
        home(-75, -103, 3, 2); home(-75, -93, 3, 3); home(-75, -84, 3, 2); home(-75, -75, 3, 2);
        // South of the lane.
        for (int z : new int[] {-62, -53, -44}) { if (z != -44) home(-29, z, 1, z == -53 ? 3 : 2); if (z != -53) home(-61, z, 1, z == -44 ? 3 : 2); home(-75, z, 3, z == -62 ? 3 : 2); }
        court(-62, -54, -51, -46); court(-31, -45, -19, -37);
        var t = lot("waterwrights", -42, -62, 3, 15, 12); Builder.hall(t, 6, false, new Style("river", "river", "e:ivory_plaster", Builder.BRICK), "oak_planks", 2, true);
        t.put(3, 2, 6, "e:architects_drafting_table", 'F'); t.put(4, 2, 6, "e:cartographers_table", 'F'); t.put(11, 2, 6, "e:cartographers_table", 'F'); t.put(3, 2, 7, "e:cedar_stool"); t.put(11, 2, 7, "e:cedar_stool");
        t.put(1, 2, 10, "bookshelf"); t.put(1, 3, 10, "bookshelf"); t.put(2, 2, 10, "e:cedar_drawer_cabinet", 'F'); t.put(13, 2, 10, "cauldron"); t.put(12, 2, 10, "water_cauldron[level=3]"); t.put(11, 2, 10, "water_cauldron[level=2]"); t.put(10, 2, 10, "water_cauldron[level=1]");
        t.put(7, 4, 10, "e:ordel_banner", 'F'); t.put(13, 2, 2, "e:harbour_rope_coil"); t.put(1, 2, 2, "e:smith_tool_rack", 'R'); t.put(4, 5, -1, "e:sign_water", 'L'); t.sign(10, 4, -1, 'F', "WATERWRIGHT", "FELLOWSHIP", "", "Water Board");
        place("waterwrights", t, 7, 7, 5);
        home(-42, -45, 3, 2);
        Builder.yard(c, -65, -89, -62, -68, 1);
    }
    private void cart(int x, int z, String load) {
        int g = c.ground(x, z);
        for (int i = 0; i < 3; i++) { c.set(x + i, g + 1, z, i == 1 ? "stripped_dark_oak_log[axis=x]" : "spruce_slab[type=top]"); c.set(x + i, g + 1, z + 1, i == 1 ? "stripped_dark_oak_log[axis=x]" : "spruce_slab[type=top]"); if (i < 2) { c.set(x + i, g + 2, z, load); c.set(x + i, g + 2, z + 1, i == 0 ? load : "spruce_trapdoor[facing=west,open=true,half=bottom]"); } }
        c.set(x, g + 1, z - 1, "spruce_trapdoor[facing=north,open=true,half=bottom]"); c.set(x, g + 1, z + 2, "spruce_trapdoor[facing=south,open=true,half=bottom]");
        c.set(x + 3, g + 1, z, "spruce_fence"); c.set(x + 3, g + 1, z + 1, "spruce_fence");
    }

    // ---- Commons Rise ----

    private void commons() {
        var s = new Style("moss", "moss", "e:ivory_plaster", Builder.BRICK);
        var f = lot("commons", -73, -30, 1, 25, 16);
        Builder.hall(f, 9, false, s, "oak_planks", 0, true);
        // Two doors of the same size, one for each bank, and no way in between.
        for (int m : new int[] {6, 19}) {
            Builder.entrance(f, m, 2);
            for (int a = m - 3; a <= m + 2; a++) { int up = Math.min(a - m + 3, m + 2 - a); for (int h = 6; h <= 10 + up; h++) f.put(a, h, 0, h > 9 ? s.panel(0) : (a == m || a == m - 1) && h >= 7 && h <= 8 ? "glass_pane" : a == m - 3 || a == m + 2 ? s.panel(0) : s.panel(h % 2 == 0 ? 1 : 0)); }
            for (int b = -2; b <= 6; b++) for (int i = 0; i <= 3; i++) for (int a : new int[] {m - 4 + i, m + 3 - i}) f.put(a, 10 + i, b, Builder.slate(f, a, b) + "_slope", a < m ? 'R' : 'L');
            for (int a : new int[] {m - 3, m + 2}) { for (int h = 1; h <= 9; h++) f.put(a, h, -2, h == 1 ? Builder.OLD : "stripped_dark_oak_log"); }
            f.put(m - 3, 6, -1, "e:ordel_banner", 'F'); f.put(m + 2, 6, -1, "e:ordel_banner", 'F');
        }
        f.sign(12, 4, -1, 'F', "", "COMMONS HALL", "of the", "Two Banks");
        // The delegates sit facing one another; nine seats, and the table of the Compact between them.
        for (int i = 0; i < 9; i++) { int a = 5 + i * 2 - (i > 4 ? 10 : 0); f.put(i < 5 ? 5 + i * 3 : 6 + (i - 5) * 4, 2, i < 5 ? 11 : 6, "e:council_chair", i < 5 ? 'F' : 'B'); }
        for (int a = 8; a <= 16; a++) f.put(a, 2, 8, "e:cedar_table");
        f.put(9, 3, 8, "e:stacked_books"); f.put(15, 3, 8, "e:stacked_books"); f.put(11, 3, 8, "e:civic_noticeboard", 'F'); f.put(11, 3, 8, "potted_fern"); f.put(13, 3, 8, "e:merchant_balance", 'F');
        f.put(10, 2, 14, "e:charter_lectern", 'F'); f.put(14, 2, 14, "e:charter_lectern", 'F'); f.sign(12, 4, 14, 'F', "THE RIVER", "COMPACT", "one copy for", "each bank");
        f.put(12, 2, 14, "e:ceremonial_display_case");
        for (int a : new int[] {8, 16}) f.put(a, 5, 14, "e:ordel_banner", 'F');
        // Registry left, treasury right.
        for (int a = 2; a <= 4; a++) { f.put(a, 2, 4, "e:cedar_counter", 'F'); f.put(a + 18, 2, 4, "e:cedar_counter", 'F'); }
        f.put(3, 3, 4, "e:stacked_books"); f.put(21, 3, 4, "e:merchant_balance", 'F'); f.put(1, 2, 13, "bookshelf"); for (int h = 2; h <= 4; h++) for (int b = 11; b <= 14; b++) { f.put(1, h, b, "bookshelf"); f.put(23, h, b, h == 4 ? "e:cedar_drawer_cabinet" + "[facing=" + Canvas.SIDE[f.side('L')] + "]" : "bookshelf"); }
        f.sign(2, 4, 1, 'B', "", "REGISTRY", "", ""); f.sign(21, 4, 1, 'B', "", "TREASURY", "the books", "are open");
        f.put(12, 2, 1, "e:memorial_plinth"); f.sign(12, 4, 1, 'B', "KEPT EMPTY", "for what we", "have yet", "to decide");
        // Tern Sallow's oar on the wall, or somebody's.
        for (int a = 10; a <= 13; a++) f.beam(a, 6, 14, a == 10 ? "stripped_oak_wood" : "stripped_oak_log", 'R');
        f.sign(12, 5, 14, 'F', "TERN SALLOW'S", "OAR", "(so they say)", "");
        // The tall chimney is the boiler of laundry and kitchen.
        for (int a = 20; a <= 22; a++) for (int b = 15; b <= 15; b++) for (int h = 1; h <= 24; h++) f.put(a, h, b, h % 6 == 5 ? Builder.BAND : h > 21 ? Builder.OLD : Builder.BRICK);
        for (int a = 20; a <= 22; a++) for (int b = 13; b <= 14; b++) for (int h = 7; h <= 24; h++) if (b == 13 || a != 21) f.put(a, h, b, h % 6 == 5 ? Builder.BAND : h > 21 ? Builder.OLD : Builder.BRICK);
        f.put(21, 24, 14, "campfire[lit=true,facing=north]"); f.put(21, 23, 14, "hay_block");
        f.put(20, 2, 14, "furnace", 'F'); f.put(21, 2, 14, "blast_furnace", 'F'); f.put(22, 2, 14, "e:copper_cookpot");
        place("commons", f, 6, 12, 5); places.put("treasury", new Place("treasury", places.get("commons").door, new int[] {f.x(21, 5), f.z(21, 5)})); places.put("registry", new Place("registry", places.get("commons").door, new int[] {f.x(3, 5), f.z(3, 5)}));
        // The covered walk down to the market.
        for (int x = -52; x <= -44; x++) for (int z : new int[] {-22, -14}) if (x % 4 == 0) for (int y = c.ground(x, z) + 1; y <= 6; y++) c.add(x, y, z, "stripped_dark_oak_log");
        for (int x = -53; x <= -43; x++) for (int z = -23; z <= -13; z++) { int up = Math.min(z + 23, -13 - z); if (up == 5) c.set(x, 7 + up, z, "e:river_slate_ridge[facing=east]"); else c.set(x, 7 + up, z, (Canvas.hash(x, z, 6) == 0 ? Builder.MOSSY : Builder.SLATE) + "_slope[facing=" + (z < -18 ? "south" : "north") + "]"); }
        for (int x : new int[] {-52, -48, -44}) { for (int z = -21; z <= -15; z++) c.set(x, 7, z, "stripped_dark_oak_log[axis=z]"); c.set(x, 6, -18, "e:hanging_ferry_lantern"); }
        for (int z : new int[] {-31, -29, -7, -5}) { c.set(-54, 4, z, "e:stone_planter"); c.set(-54, 5, z, "e:olive_shrub"); }
        c.set(-55, 4, -25, "e:cedar_bench[facing=east]"); c.set(-55, 4, -24, "e:cedar_bench[facing=east]"); c.set(-55, 4, -12, "e:cedar_bench[facing=east]"); c.set(-55, 4, -11, "e:cedar_bench[facing=east]");
    }

    // ---- the market and the services beside it ----

    private void market() {
        for (int z = -31; z <= -4; z++) for (int x = west(z) + 3; x <= river(z) - 12; x++) pave(x, z, Canvas.hash(x / 3, z / 3, 4) == 0 ? 0 : 1);
        // Diamonds of pale stone in the paving round the well.
        for (int x = -36; x <= -20; x++) for (int z = -26; z <= -10; z++) { int r = Math.abs(x + 28) + Math.abs(z + 18); if (r == 8 || r == 4) c.set(x, 0, z, r == 8 ? "calcite" : "e:river_brick_band"); }
        // The bell: rung for the ferry, for the market and for high water.
        var f = lot0("bell tower", -42, -31, 5);
        for (int a = 0; a < 5; a++) for (int b = 0; b < 5; b++) for (int h = 0; h <= 17; h++) {
            boolean edge = a == 0 || b == 0 || a == 4 || b == 4, corner = (a == 0 || a == 4) && (b == 0 || b == 4), mid = a == 2 || b == 2;
            if (h == 0) { f.put(a, h, b, Builder.OLD); continue; }
            if (h >= 13 && h <= 15) { if (corner) f.put(a, h, b, "stripped_dark_oak_log"); continue; }
            if (h == 12 || h == 16) { f.put(a, h, b, edge ? Builder.BAND : "spruce_planks"); continue; }
            if (h == 17) { continue; }
            if (!edge) { if (a == 2 && b == 3 && h < 12) f.put(a, h, b, "ladder", 'F'); continue; }
            if (b == 0 && a == 2 && h <= 2) { if (h == 1) f.door(a, b, 1, "dark_oak", false); continue; }
            f.put(a, h, b, h == 5 || h == 11 ? Builder.BAND : mid && !corner && b != 4 && (h == 7 || h == 8) ? "glass_pane" : h < 3 || corner ? Builder.OLD : Builder.BRICK);
        }
        f.put(2, 12, 3, "ladder", 'F'); f.put(2, 15, 2, "bell[attachment=ceiling,facing=north]");
        for (int i = 0; i <= 3; i++) for (int a = -1 + i; a <= 5 - i; a++) for (int b = -1 + i; b <= 5 - i; b++) {
            boolean e = a == -1 + i || b == -1 + i || a == 5 - i || b == 5 - i; if (!e && i < 3) continue;
            char way = b == -1 + i ? 'B' : b == 5 - i ? 'F' : a == -1 + i ? 'R' : 'L';
            for (int k = 0; k < 2; k++) if (i < 3) f.put(a, 17 + 2 * i + k, b, k == 0 ? Builder.SLATE : Builder.slate(f, a, b) + "_slope[facing=" + Canvas.SIDE[f.side(way)] + "]"); else if (k == 0) f.put(a, 17 + 2 * i, b, Builder.SLATE);
        }
        f.put(2, 24, 2, "e:bronze_pole"); f.put(2, 25, 2, "lightning_rod[facing=up]");
        for (int a : new int[] {1, 3}) f.put(a, 9, -1, "e:ordel_banner", 'F');
        // The well, with a slate hat.
        for (int x = -29; x <= -27; x++) for (int z = -19; z <= -17; z++) {
            boolean e = x != -28 || z != -18; c.set(x, 0, z, e ? Builder.OLD : "water"); c.set(x, -1, z, Builder.OLD); c.set(x, 1, z, e ? "stone_brick_wall" : "water"); if (e && x != -28 && z != -18) { c.set(x, 2, z, "stripped_dark_oak_log"); c.set(x, 3, z, "stripped_dark_oak_log"); }
            c.set(x, 4, z, x == -28 ? "e:river_slate_ridge[facing=north]" : "e:river_slate_slope[facing=" + (x < -28 ? "east" : "west") + "]"); c.street(x, z, false);
        }
        c.set(-28, 1, -18, "water"); c.set(-28, 3, -18, "e:hanging_ferry_lantern"); c.set(-28, 1, -16, "e:wicker_basket[facing=south]");
        String[][] goods = {{"e:garden_crate", "e:apple_crate"}, {"e:fish_crate", "e:drying_fish_rack[facing=south]"}, {"e:bread_crate", "e:open_grain_sack"}, {"e:folded_linen", "blue_wool"}, {"e:spice_jar_tray[facing=south]", "e:medicine_shelf[facing=south]"}, {"e:apple_crate", "pumpkin"}, {"e:clay_amphora", "decorated_pot"}};
        int[][] at = {{-36, -28}, {-29, -29}, {-22, -28}, {-21, -20}, {-20, -12}, {-28, -10}, {-36, -10}};
        String[] cloth = {"green", "striped", "crimson", "golden"};
        for (int i = 0; i < at.length; i++) {
            int x = at[i][0], z = at[i][1]; boolean south = z < -15;
            for (int dx = -1; dx <= 2; dx++) for (int dz = 0; dz <= 2; dz++) {
                c.set(x + dx, 4, z + dz, (i % 2 == 0 ? "e:oilcloth_awning" : "e:" + cloth[i % 4] + "_awning") + "[facing=" + (south ? "south" : "north") + "]");
                if ((dx == -1 || dx == 2) && dz != 1) for (int y = 1; y <= 3; y++) c.set(x + dx, y, z + dz, "spruce_fence");
            }
            int front = south ? z + 2 : z, back = south ? z : z + 2;
            places.put("stall" + i, new Place("stall" + i, new int[] {x, south ? z + 4 : z - 2}, new int[] {x, z + 1}));
            c.set(x, 1, front, "e:cedar_counter[facing=" + (south ? "south" : "north") + "]"); c.set(x + 1, 1, front, "e:cedar_counter[facing=" + (south ? "south" : "north") + "]");
            c.set(x, 2, front, goods[i][0]); c.set(x + 1, 2, front, i % 2 == 0 ? "e:merchant_balance[facing=" + (south ? "south" : "north") + "]" : goods[i][0]); c.set(x + 1, 1, back, goods[i][1]);
            places.put("stall" + i, new Place("stall" + i, new int[] {x, south ? front + 1 : front - 1}, new int[] {x, z + 1}));
        }
        places.put("market", new Place("market", new int[] {-28, -14}, new int[] {-28, -14}));
        c.set(-41, 1, -8, "e:cedar_bench[facing=east]"); c.set(-41, 1, -9, "e:cedar_bench[facing=east]"); c.set(-39, 1, -5, "e:cedar_bench[facing=north]");
    }
    /** A square building that may stand on paving. */
    private Frame lot0(String what, int x0, int z0, int size) {
        for (int x = x0; x < x0 + size; x++) for (int z = z0; z < z0 + size; z++) { c.street(x, z, false); taken[(z - MIN) * SIDE + x - MIN] = what; }
        return new Frame(c, x0, z0, 2, size, size);
    }
    private void services() {
        // The Guild looks at Bridge Street.
        var f = lot("guild", -37, 5, 0, 15, 13); Builder.hall(f, 7, false, new Style("river", "river", "e:ivory_plaster", Builder.BRICK), "spruce_planks", 2, true);
        f.put(3, 2, 10, "e:bounty_board"); f.put(5, 2, 9, "e:cedar_counter", 'F'); f.put(6, 2, 9, "e:cedar_counter", 'F'); f.put(8, 2, 9, "e:cedar_counter", 'F'); f.put(9, 2, 9, "e:cedar_counter", 'F'); f.put(6, 3, 9, "e:stacked_books"); f.put(7, 2, 11, "e:cartographers_table", 'F');
        for (int h = 2; h <= 4; h++) f.put(9, h, 11, "bookshelf"); f.put(10, 2, 11, "e:bastion_weapon_display", 'F'); f.put(4, 4, 11, "e:ordel_banner", 'F'); f.put(10, 4, 11, "e:ordel_banner", 'F');
        for (int a : new int[] {2, 12}) { f.put(a, 2, 4, "e:cedar_table"); f.put(a, 3, 4, "e:ceramic_plate_stack"); f.put(a, 2, 3, "e:cedar_stool"); f.put(a, 2, 5, "e:cedar_stool"); }
        for (int a = 6; a <= 8; a++) for (int b = 2; b <= 7; b++) f.put(a, 2, b, "e:woven_rug");
        f.put(13, 2, 9, "campfire[lit=true,facing=north]"); f.put(13, 1, 9, "bricks"); f.sign(5, 4, -1, 'F', "ADVENTURERS'", "GUILD", "", "routes & bounties"); f.put(11, 5, -1, "e:bastion_weapon_display", 'F');
        Builder.chimney(f, 14, 9, 2, 15);
        place("guild", f, 7, 7, 10);
        var b = lot("bank", -20, 5, 0, 9, 11); Builder.hall(b, 6, true, new Style("oak", "moss", "e:sage_plaster", Builder.BRICK), "polished_andesite", 1, true);
        for (int a = 1; a <= 7; a++) if (a != 6) { b.put(a, 2, 6, "e:cedar_counter", 'F'); b.put(a, 3, 6, a % 2 == 0 ? "iron_bars" : a == 3 ? "e:merchant_balance[facing=" + Canvas.SIDE[b.side('F')] + "]" : "air"); }
        for (int a = 1; a <= 7; a++) b.put(a, 2, 9, a % 2 == 0 ? "iron_block" : "e:cedar_drawer_cabinet[facing=" + Canvas.SIDE[b.side('F')] + "]"); b.put(4, 4, 9, "e:ordel_banner", 'F'); b.put(1, 2, 2, "e:cedar_bench", 'R'); b.put(1, 2, 3, "e:cedar_bench", 'R'); b.put(7, 2, 2, "e:stone_planter"); b.put(7, 3, 2, "e:garden_hosta");
        b.sign(2, 4, -1, 'F', "", "BANK", "ordinary ledger", ""); place("bank", b, 4, 4, 7);
        home(-38, 20, 3, 2);
        var shop = house(-20, 18, 1, 7, 10, 2, "books"); books(shop);
        var tail = house(-20, 26, 1, 6, 10, 2, "tailor");
        tail.put(1, 2, 8, "loom", 'F'); tail.put(2, 2, 8, "loom", 'F'); tail.put(1, 2, 4, "e:cedar_counter", 'R'); tail.put(1, 3, 4, "e:folded_linen"); tail.put(1, 2, 5, "e:cedar_counter", 'R'); tail.put(1, 2, 6, "blue_wool"); tail.put(1, 3, 6, "green_wool"); tail.put(3, 2, 8, "light_gray_wool"); tail.put(3, 3, 8, "brown_wool"); tail.sign(1, 4, -1, 'F', "", "OILCLOTH", "& WOOL", "");
        for (int x = -28; x <= -21; x++) for (int z = 19; z <= 31; z++) if (!c.street(x, z) && taken[(z - MIN) * SIDE + x - MIN] == null && (x < -22)) c.set(x, 0, z, "grass_block");
        Builder.yard(c, -28, 19, -22, 31, 2);
    }
    private void books(Frame f) {
        for (int h = 2; h <= 4; h++) for (int b = 5; b <= 8; b++) f.put(1, h, b, "bookshelf");
        for (int a = 2; a <= 3; a++) for (int h = 2; h <= 3; h++) f.put(a, h, 8, "bookshelf");
        f.put(1, 2, 3, "e:cedar_counter", 'R'); f.put(1, 3, 3, "e:stacked_books"); f.put(3, 4, 5, "e:hanging_ferry_lantern"); f.put(1, 2, 2, "e:writing_desk", 'R'); f.sign(1, 4, -1, 'F', "", "BOOKS", "& TALES", "");
        f.bed(1, 6, 1, "green", 'F'); f.put(3, 6, 8, "e:writing_desk", 'F'); f.put(1, 6, 8, "e:cedar_wardrobe", 'F');
    }

    // ---- Repair Row ----

    private void repairRow() {
        // Rebuilt in brick: a smithy and a potter's kiln behind open fronts.
        var a1 = lot("smithy", -58, 6, 1, 11, 12); Builder.hall(a1, 6, true, new Style("oak", "russet", "e:ivory_plaster", Builder.BRICK), "stone_bricks", 5, false);
        String[] tools = {"smith_forge", "smith_anvil", "quench_basin", "finishing_wheel", "assembly_table"};
        for (int i = 0; i < tools.length; i++) a1.put(2 + i * 2 - (i > 3 ? 1 : 0), 2, 10, "e:" + tools[i]);
        a1.put(1, 2, 6, "e:smith_tool_rack", 'R'); a1.put(1, 2, 4, "barrel[facing=up]"); a1.put(9, 2, 6, "e:cedar_counter", 'L'); a1.put(9, 3, 6, "e:merchant_balance", 'L'); a1.put(9, 2, 3, "iron_bars"); Builder.chimney(a1, 0, 9, 2, 15);
        a1.sign(1, 4, -1, 'F', "", "WORKSHOPS", "", "Repair Row"); a1.put(9, 5, -1, "e:sign_repair", 'L'); place("smithy", a1, 5, 5, 6);
        var a2 = lot("kiln", -58, 19, 1, 12, 12); Builder.hall(a2, 5, true, new Style("oak", "moss", "white_terracotta", Builder.OLD), "packed_mud", 5, false);
        for (int i = 2; i <= 9; i += 2) { a2.put(i, 2, 10, i == 4 || i == 6 ? "furnace" + "[lit=true,facing=" + Canvas.SIDE[a2.side('F')] + "]" : "bricks"); a2.put(i + 1, 2, 10, "decorated_pot"); } a2.put(1, 2, 5, "clay"); a2.put(1, 3, 5, "clay"); a2.put(1, 2, 6, "clay"); a2.put(10, 2, 5, "e:cedar_table"); a2.put(10, 3, 5, "e:clay_amphora"); a2.put(10, 2, 7, "e:ceramic_plate_stack"); a2.put(10, 2, 3, "bricks"); a2.put(10, 3, 3, "bricks");
        a2.sign(2, 4, -1, 'F', "", "BRICKS", "& POTS", ""); place("kiln", a2, 6, 6, 6); Builder.chimney(a2, 11, 9, 2, 13);
        // What the fire of 66 left: walls open to the sky, one great beam, lamps beside the names.
        var r = lot("the burnt house", -75, 6, 3, 13, 12);
        for (int i = 0; i < 13; i++) for (int b = 0; b < 12; b++) {
            boolean e = i == 0 || b == 0 || i == 12 || b == 11; int h = e ? Math.max(1, 6 - r.hash(i / 2, b / 2, 5) - (b == 0 ? 2 : 0)) : 0;
            r.put(i, 0, b, r.hash(i, b, 3) == 0 ? "coarse_dirt" : r.hash(i, b, 3) == 1 ? "gravel" : "e:scorched_river_brick");
            for (int k = 1; k <= h; k++) if (!(b == 0 && (i == 6 || i == 5)) && !(e && (i == 3 || i == 9) && k == 3)) r.put(i, k, b, k == h || r.hash(i + k, b, 3) == 0 ? "e:scorched_river_brick" : "e:old_river_brick");
            if (!e && r.hash(i, b, 6) == 0) r.put(i, 1, b, r.hash(i, b * 3, 2) == 0 ? "fern" : "short_grass");
        }
        for (int i = 1; i < 12; i++) r.put(i, i < 7 ? 1 + i / 2 : 4, 7, "e:charred_beam");
        r.put(2, 1, 9, "e:charred_beam"); r.put(2, 2, 9, "e:charred_beam"); r.put(10, 1, 3, "e:charred_beam"); r.put(9, 1, 3, "e:charred_beam");
        for (int i = 2; i <= 10; i += 2) { r.put(i, 1, -2, "e:river_brick"); r.put(i, 2, -2, "e:ferry_lantern_top"); }
        r.put(6, 1, 4, "e:memorial_plinth"); r.put(6, 2, 4, "e:ferry_lantern_top"); r.put(3, 2, 0, "e:old_river_brick"); r.put(3, 1, 0, "e:scorched_river_brick"); r.sign(3, 2, -1, 'F', "REPAIR ROW", "66 AF", "eleven shops,", "every name kept");
        place("memorial", r, 6, 6, 3);
        // Canvas over the trades that still wait for a wall.
        for (int i = 0; i < 2; i++) for (int x = -74; x <= -66; x++) for (int z = 21 + i * 6; z <= 24 + i * 6; z++) {
            int up = Math.min(z - 21 - i * 6, 24 + i * 6 - z); c.set(x, 3 + up, z, (x + i) % 3 == 0 ? "light_gray_wool" : i == 0 ? "white_wool" : "cyan_wool"); if ((x == -74 || x == -66 || x == -70) && up == 0) for (int y = 1; y <= 2; y++) c.set(x, y, z, "spruce_fence"); c.set(x, 0, z, Canvas.hash(x, z, 3) == 0 ? "coarse_dirt" : "packed_mud");
            if (up == 1 && x % 3 == 0) c.set(x, 1, z, new String[] {"crafting_table", "e:cedar_table", "e:harbor_barrels[facing=west]", "e:grain_sacks[facing=west]"}[Canvas.hash(x, z, 4)]);
        }
        var m = lot("repair mutual", -58, 38, 1, 13, 12); Builder.hall(m, 7, true, new Style("river", "russet", "e:ochre_plaster", Builder.BRICK), "oak_planks", 2, true);
        for (int i = 3; i <= 9; i++) if (i != 6) { m.put(i, 2, 8, "e:cedar_counter", 'F'); } m.put(4, 3, 8, "e:stacked_books"); m.put(8, 3, 8, "e:merchant_balance", 'F'); m.put(2, 2, 10, "e:architects_drafting_table", 'F'); m.put(10, 2, 10, "e:smith_tool_rack", 'F'); m.put(6, 4, 10, "e:ordel_banner", 'F');
        m.put(1, 2, 4, "e:cedar_bench", 'R'); m.put(1, 2, 5, "e:cedar_bench", 'R'); m.put(11, 2, 4, "e:cedar_table"); m.put(11, 2, 5, "e:cedar_stool"); m.put(11, 2, 3, "e:cedar_stool"); m.sign(3, 4, -1, 'F', "", "REPAIR MUTUAL", "loans & tools", ""); m.put(10, 5, -1, "e:sign_repair", 'L');
        place("mutual", m, 6, 6, 9);
        // One house still wears its scaffold.
        house(-57, 53, 1, 7, 10, 3, "");
        for (int z = 52; z <= 60; z++) for (int y : new int[] {4, 8, 12}) { c.add(-46, y, z, "spruce_slab[type=top]"); if (z % 4 == 0) for (int k = y - 3; k < y; k++) c.add(-46, k, z, "spruce_fence"); }
        for (int z = 53; z <= 57; z += 2) c.add(-46, 1, z, "bricks");
        home(-75, 38, 3, 2); home(-75, 46, 3, 2); home(-75, 54, 3, 3);
    }

    // ---- Reed Quay ----

    private void quay() {
        var f = lot("carriers", -21, 38, 1, 15, 12); Builder.hall(f, 8, false, new Style("oak", "river", "e:ivory_plaster", Builder.BRICK), "spruce_planks", 2, true);
        for (int a = 2; a <= 12; a++) if (a != 7) f.put(a, 2, 7, "e:cedar_counter", 'F'); f.put(4, 3, 7, "e:stacked_books"); f.put(10, 3, 7, "e:merchant_balance", 'F'); f.put(3, 2, 10, "e:cartographers_table", 'F'); f.put(11, 2, 10, "e:cedar_drawer_cabinet", 'F'); f.put(12, 2, 10, "e:cedar_drawer_cabinet", 'F'); f.put(6, 2, 10, "bookshelf"); f.put(6, 3, 10, "bookshelf");
        f.put(1, 2, 2, "e:harbour_rope_coil"); f.put(13, 2, 2, "e:harbor_barrels", 'F'); f.put(1, 2, 4, "e:cedar_bench", 'R'); f.put(13, 2, 4, "e:cedar_bench", 'L'); f.put(7, 5, 10, "e:ordel_banner", 'F'); f.sign(4, 4, -1, 'F', "CARRIERS'", "EXCHANGE", "ferry & freight", ""); f.put(11, 5, -1, "e:sign_oars", 'L');
        place("carriers", f, 7, 7, 9);
        for (int[] at : new int[][] {{-37, 38, 13}, {-37, 53, 9}}) {
            var w = lot("warehouse " + at[1], at[0], at[1], 3, at[2], 12); Builder.hall(w, 7, true, Style.of(at[1]), "spruce_planks", 3, false);
            for (int a = 1; a < at[2] - 1; a++) for (int b = 5; b < 11; b++) if (Math.abs(a - at[2] / 2) > 0 && w.hash(a, b, 4) > 0) { w.put(a, 2, b, crate(w.hash(a, b * 5, 6), Canvas.SIDE[w.side('F')])); if (w.hash(a * 3, b, 3) == 0) w.put(a, 3, b, crate(w.hash(a, b * 7, 6), Canvas.SIDE[w.side('F')])); }
            place("warehouse" + (at[1] == 38 ? 0 : 1), w, at[2] / 2, at[2] / 2, 3);
        }
        // The weigh shed is open to everyone who wants to read the scale.
        for (int x = -20; x <= -10; x++) { pave(x, 62, 1); pave(x, 53, 1); }
        for (int x = -20; x <= -10; x++) for (int z = 54; z <= 61; z++) {
            pave(x, z, 3); boolean post = (x == -20 || x == -15 || x == -10) && (z == 54 || z == 61); if (post) { c.street(x, z, false); for (int y = 1; y <= 4; y++) c.set(x, y, z, "stripped_dark_oak_log"); }
            int up = Math.min(z - 53, 62 - z); c.set(x, 4 + up, z, (Canvas.hash(x, z, 6) == 0 ? Builder.MOSSY : Builder.SLATE) + "_slope[facing=" + (z < 58 ? "south" : "north") + "]");
        }
        for (int x = -20; x <= -10; x++) { c.set(x, 4, 53, Builder.SLATE + "_slope[facing=south]"); c.set(x, 4, 62, Builder.SLATE + "_slope[facing=north]"); }
        c.set(-15, 1, 57, "e:freight_scale[facing=south]"); c.set(-14, 1, 57, "e:freight_scale[facing=south]"); c.set(-19, 1, 56, "e:cedar_counter[facing=south]"); c.set(-19, 2, 56, "e:merchant_balance[facing=south]"); c.set(-11, 1, 59, "e:grain_sacks[facing=west]"); c.set(-11, 1, 60, "e:harbor_barrels[facing=west]"); c.set(-19, 1, 60, "e:grain_sacks[facing=east]"); c.set(-15, 5, 57, "e:hanging_ferry_lantern");
        c.set(-21, 2, 57, "spruce_wall_sign[facing=west]"); c.set(-20, 2, 57, "stripped_dark_oak_log"); c.set(-20, 1, 57, "stripped_dark_oak_log"); c.signs.add(new Canvas.Sign(-21, 2, 57, List.of("WEIGH SHED", "one weight", "for everyone", "")));
        places.put("weigh", new Place("weigh", new int[] {-15, 62}, new int[] {-16, 58}));
        // Fish stalls under rain awnings, with the net racks behind.
        for (int i = 0; i < 3; i++) {
            int x = -34 + i * 7; for (int dx = 0; dx < 4; dx++) { for (int dz = 0; dz <= 1; dz++) c.set(x + dx, 4, 67 + dz, "e:oilcloth_awning[facing=south]"); if (dx == 0 || dx == 3) for (int y = 1; y <= 3; y++) c.set(x + dx, y, 68, "spruce_fence"); else { c.set(x + dx, 1, 68, "e:cedar_counter[facing=south]"); c.set(x + dx, 2, 68, "e:fish_crate"); } }
            c.set(x + 4, 1, 67, "e:drying_fish_rack[facing=south]"); c.set(x + 5, 1, 67, "e:drying_fish_rack[facing=south]"); places.put("fish" + i, new Place("fish" + i, new int[] {x + 1, 69}, new int[] {x + 1, 67}));
        }
        c.set(-40, 1, 68, "spruce_sign[rotation=0]"); c.signs.add(new Canvas.Sign(-40, 1, 68, List.of("REED QUAY", "Ferry - Freight", "Fish", "")));
        // Jetties and boats.
        for (int z : new int[] {79, 89}) for (int x = -36; x <= -20; x++) for (int dz = -1; dz <= 1; dz++) { c.set(x, 0, z + dz, "spruce_planks"); c.ground(x, z + dz, 0); c.street(x, z + dz, true); if (dz != 0 && x % 5 == 0) { for (int y = BED; y < 0; y++) c.set(x, y, z + dz, "spruce_log"); c.set(x, 1, z + dz, x == -20 ? "e:ferry_lantern_top" : "e:mooring_post"); } }
        Builder.barge(c, -34, 74, false, 15, WATER, "e:grain_sacks[facing=north]", "cyan_wool"); Builder.barge(c, -33, 84, false, 13, WATER, "barrel[facing=up]", ""); Builder.barge(c, -30, 94, false, 11, WATER, "hay_block", "green_wool");
        for (int z = 73; z <= 96; z += 5) c.set(-39, 1, z, z % 2 == 0 ? "e:harbor_barrels[facing=east]" : "e:harbour_rope_coil");
        for (int z = 72; z <= 96; z += 6) c.set(-37, 1, z, "e:mooring_post");
        // The hoist that swings cargo ashore.
        for (int y = 1; y <= 7; y++) c.set(-38, y, 84, "stripped_dark_oak_log"); for (int x = -37; x <= -33; x++) c.set(x, 7, 84, "stripped_dark_oak_log[axis=x]"); for (int y = 4; y <= 6; y++) c.set(-33, y, 84, "iron_chain[axis=y]"); c.set(-33, 3, 84, "e:grain_sacks[facing=north]");
        // The ferry waits on the east bank.
        var o = lot("boathouse", -36, 100, 0, 15, 11); Builder.hall(o, 6, true, Style.of(5), "spruce_planks", 5, true);
        for (int b = 3; b <= 9; b++) for (int a = 3; a <= 5; a++) o.put(a, 2, b, a == 4 ? "spruce_planks" : "spruce_stairs[facing=" + Canvas.SIDE[o.side(a == 3 ? 'L' : 'R')] + "]"); o.put(12, 2, 9, "e:smith_tool_rack", 'F'); o.put(10, 2, 9, "crafting_table"); o.put(13, 2, 5, "e:harbour_rope_coil"); o.put(13, 2, 4, "barrel[facing=up]");
        place("boathouse", o, 7, 8, 5);
        home(-59, 68, 1, 2); home(-59, 77, 1, 2); home(-59, 86, 1, 2);
    }
    private static String crate(int n, String way) { return switch (n) { case 0 -> "e:garden_crate"; case 1 -> "barrel[facing=up]"; case 2 -> "e:grain_sacks[facing=" + way + "]"; case 3 -> "e:harbor_barrels[facing=" + way + "]"; case 4 -> "hay_block"; default -> "e:apple_crate"; }; }

    // ---- Quietbank ----

    private void quietbank() {
        var pale = new Style("moss", "moss", "e:ivory_plaster", Builder.BRICK);
        // The College round its herb court.
        for (int x = 55; x <= 65; x++) for (int z = -92; z <= -68; z++) if (x == 60 || x == 55 || x == 65 || z == -92 || z == -82 || z >= -72) pave(x, z, 1);
        var f = lot("college", 45, -104, 2, 31, 11); Builder.hall(f, 9, false, pale, "oak_planks", 2, true);
        for (int i = 0; i < 4; i++) for (int b = 4; b <= 8; b += 2) { f.put(3 + i * 2, 2, b, "e:cedar_table"); f.put(3 + i * 2, 2, b + 1, "e:cedar_bench", 'F'); } f.put(2, 2, 2, "e:charter_lectern", 'B'); f.put(5, 3, 4, "e:stacked_books");
        for (int a = 19; a <= 29; a++) for (int h = 2; h <= 4; h++) f.put(a, h, 9, "bookshelf"); for (int a = 20; a <= 28; a += 4) { f.put(a, 2, 5, "e:writing_desk", 'F'); f.put(a, 2, 6, "e:cedar_stool"); f.put(a + 1, 2, 5, "e:physicians_tray", 'F'); } f.put(29, 2, 4, "brewing_stand"); f.put(29, 2, 3, "water_cauldron[level=3]"); f.put(15, 5, 9, "e:ordel_banner", 'F');
        f.sign(12, 4, -1, 'F', "", "COLLEGE", "of Quietbank", ""); f.put(18, 5, -1, "e:sign_quiet", 'L'); place("college", f, 15, 15, 5);
        var w = lot("college ward", 45, -91, 1, 16, 10); Builder.hall(w, 5, true, pale, "spruce_planks", 2, false);
        for (int a = 2; a <= 13; a += 3) if (Math.abs(a - 7) > 1) { w.bed(a, 2, 7, "white", 'B'); w.put(a + 1, 2, 8, "e:cedar_drawer_cabinet", 'F'); w.put(a + 1, 3, 8, "e:physicians_tray", 'F'); } w.put(1, 2, 2, "e:porcelain_washstand", 'B'); w.put(14, 2, 2, "e:linen_privacy_screen", 'B'); place("ward", w, 8, 8, 4);
        var l = lot("college laboratory", 66, -91, 3, 16, 10); Builder.hall(l, 5, true, pale, "polished_andesite", 2, false);
        for (int a = 2; a <= 13; a++) if (a < 6 || a > 9) l.put(a, 2, 8, a % 3 == 0 ? "brewing_stand" : "e:cedar_counter[facing=" + Canvas.SIDE[l.side('F')] + "]"); for (int a : new int[] {2, 5, 11}) l.put(a, 4, 8, "e:medicine_shelf", 'F'); l.put(1, 2, 3, "water_cauldron[level=3]"); l.put(14, 2, 3, "e:cedar_drawer_cabinet", 'L'); l.put(4, 3, 8, "e:spice_jar_tray", 'F'); place("laboratory", l, 8, 8, 5);
        String[] herbs = {"e:lavender", "e:swiftmint[age=2]", "e:silverfern[age=2]", "e:bitterleaf[age=2]", "allium", "e:vital_fern", "cornflower", "oxeye_daisy"};
        for (int x = 55; x <= 65; x++) for (int z = -92; z <= -72; z++) { if (c.street(x, z) || taken[(z - MIN) * SIDE + x - MIN] != null) continue; c.set(x, 0, z, "grass_block"); boolean rim = x == 56 || x == 64 || z == -91 || z == -83 || z == -81 || z == -73; if (rim) c.set(x, 1, z, (x + z) % 5 == 0 ? "e:stone_planter" : "short_grass"); else c.set(x, 1, z, herbs[Math.floorMod(x / 2 + z / 3 * 3, herbs.length)]); }
        for (int x = 59; x <= 61; x++) for (int z = -83; z <= -81; z++) { boolean e = x != 60 || z != -82; c.set(x, 0, z, "e:river_brick_band"); c.set(x, 1, z, e ? "e:river_brick_parapet[facing=" + (z < -82 ? "north" : z > -82 ? "south" : x < 60 ? "west" : "east") + "]" : "e:limestone_fountain_basin"); c.street(x, z, false); }
        // The clinic lies above every drain of the city.
        var k = lot("clinic", 20, -102, 3, 19, 13); Builder.hall(k, 8, false, new Style("river", "moss", "e:ivory_plaster", Builder.BRICK), "oak_planks", 2, true);
        for (int a = 2; a <= 16; a += 3) if (Math.abs(a - 9) > 1) { k.bed(a, 2, 10, a % 2 == 0 ? "white" : "light_blue", 'B'); k.put(a + 1, 2, 11, "e:cedar_drawer_cabinet", 'F'); k.put(a + 1, 3, 11, a % 2 == 0 ? "e:physicians_tray[facing=" + Canvas.SIDE[k.side('F')] + "]" : "potted_oxeye_daisy"); k.put(a + 1, 2, 9, "e:linen_privacy_screen", 'R'); }
        k.put(7, 2, 5, "e:cedar_counter", 'F'); k.put(8, 2, 5, "e:cedar_counter", 'F'); k.put(10, 2, 5, "e:cedar_counter", 'F'); k.put(11, 2, 5, "e:cedar_counter", 'F'); k.put(8, 3, 5, "e:stacked_books"); k.put(11, 3, 5, "e:physicians_tray", 'F'); k.put(2, 2, 1, "e:cedar_bench", 'B'); k.put(3, 2, 1, "e:cedar_bench", 'B'); k.put(15, 2, 1, "e:cedar_bench", 'B'); k.put(16, 2, 1, "e:cedar_bench", 'B'); k.put(1, 2, 5, "e:porcelain_washstand", 'R'); k.put(17, 2, 5, "e:porcelain_washstand", 'L'); k.put(17, 2, 6, "e:folded_linen"); k.put(1, 4, 4, "e:herb_drying_rack", 'R'); k.put(17, 4, 4, "e:herb_drying_rack", 'R');
        k.sign(7, 4, -1, 'F', "", "CLINIC", "take a seat", ""); k.put(12, 5, -1, "e:sign_quiet", 'L'); place("clinic", k, 9, 9, 7);
        var p = lot("dispensary", 22, -81, 3, 9, 11); Builder.hall(p, 6, true, new Style("moss", "river", "e:sage_plaster", Builder.BRICK), "spruce_planks", 1, true);
        for (int a = 1; a <= 7; a++) { if (a != 6) p.put(a, 2, 5, "e:cedar_counter", 'F'); p.put(a, 2, 9, "e:medicine_shelf", 'F'); p.put(a, 3, 9, "e:medicine_shelf", 'F'); } p.put(3, 3, 5, "e:merchant_balance", 'F'); p.put(1, 3, 5, "e:clay_amphora"); p.put(7, 2, 7, "brewing_stand"); p.put(1, 2, 7, "e:cedar_drawer_cabinet", 'R'); p.put(2, 4, 3, "e:herb_drying_rack", 'F'); p.put(6, 4, 3, "e:herb_drying_rack", 'F'); p.sign(2, 4, -1, 'F', "", "DISPENSARY", "", ""); place("dispensary", p, 4, 4, 7);
        // Lawn and herb beds down to the walk.
        for (int z = -103; z <= -69; z++) for (int x = river(z) + 12; x <= 37; x++) if (!c.street(x, z) && c.get(x, 0, z).isEmpty() && taken[(z - MIN) * SIDE + x - MIN] == null) { c.set(x, 0, z, "grass_block"); if (x < 18 && z < -72 && Math.floorMod(z, 6) < 3 && x > river(z) + 13 && c.free(x, 1, z)) c.set(x, 1, z, herbs[Math.floorMod(z / 6 + 3, herbs.length)]); }
        for (int z : new int[] {-62, -53, -44}) { if (z != -53) home(9, z, 3, 3); if (z != -62) home(28, z, 1, 2); Builder.yard(c, 19, z, 27, z + 7, z + 70); }
        court(8, -54, 18, -46); court(28, -63, 37, -55);
    }

    /** A shared court between houses: a tree, benches round it, washing on a line. */
    private void court(int x0, int z0, int x1, int z1) {
        for (int x = x0; x <= x1; x++) for (int z = z0; z <= z1; z++) if (!c.street(x, z) && taken(x, z) == null && !wet(x, z)) { if (z == (z0 + z1) / 2) pave(x, z, 1); else { c.set(x, 0, z, "grass_block"); int k = Canvas.hash(x, z, 9); if (k < 4) c.set(x, 1, z, new String[] {"short_grass", "e:garden_hosta", "oxeye_daisy", "e:lavender"}[k]); } }
        int x = (x0 + x1) / 2; c.set(x, 1, z0 + 2, "air"); Builder.tree(c, x, z0 + 2, Canvas.hash(x, z0, 2) == 0 ? 0 : 3);
        for (int dx : new int[] {-2, 2}) c.set(x + dx, 1, z0 + 2, "e:cedar_bench[facing=" + (dx < 0 ? "west" : "east") + "]");
        for (int dx = -3; dx <= 3; dx++) c.set(x + dx, dx == -3 || dx == 3 ? 1 : 3, z1 - 1, dx == -3 || dx == 3 ? "spruce_fence" : "e:washing_line[facing=north]");
        for (int dx : new int[] {-3, 3}) for (int y = 2; y <= 3; y++) c.set(x + dx, y, z1 - 1, "spruce_fence");
    }

    // ---- High Steps ----

    private void highSteps() {
        var f = lot("reserve", 52, -63, 2, 19, 13); Builder.hall(f, 8, false, new Style("oak", "moss", "white_terracotta", Builder.OLD), "stone_bricks", 3, false);
        for (int a = 1; a <= 17; a++) for (int b = 8; b <= 11; b++) if (a % 6 != 3) { f.put(a, 2, b, b % 2 == 0 ? "e:grain_sacks[facing=" + Canvas.SIDE[f.side('F')] + "]" : "hay_block"); if (b > 9) f.put(a, 3, b, b == 11 ? "barrel[facing=up]" : "e:grain_sacks[facing=" + Canvas.SIDE[f.side('F')] + "]"); }
        f.put(3, 2, 3, "e:cedar_counter", 'F'); f.put(4, 2, 3, "e:cedar_counter", 'F'); f.put(3, 3, 3, "e:stacked_books"); f.put(15, 2, 3, "e:ceremonial_display_case"); f.sign(15, 4, 1, 'B', "FEN BARROW'S", "GRAIN BOX", "sealed, and", "empty"); f.sign(6, 4, -1, 'F', "HIGH STEPS", "RESERVE", "stock is read", "out every week"); f.put(13, 3, -1, "e:civic_noticeboard", 'F'); f.put(14, 3, -1, "e:civic_noticeboard", 'F');
        place("reserve", f, 9, 6, 4);
        var s = lot("school", 74, -63, 2, 15, 12); Builder.hall(s, 6, false, new Style("river", "russet", "e:ochre_plaster", Builder.BRICK), "oak_planks", 2, true);
        for (int a = 2; a <= 12; a += 2) for (int b = 5; b <= 9; b += 2) if (a != 8 || b < 5) { s.put(a, 2, b, b == 9 ? "e:cedar_bench[facing=" + Canvas.SIDE[s.side('F')] + "]" : "e:cedar_table"); s.put(a, 2, b + 1, "e:cedar_stool"); } s.put(3, 2, 2, "e:charter_lectern", 'B'); s.put(5, 3, 1, "e:civic_noticeboard", 'B'); s.put(13, 2, 2, "bookshelf"); s.put(13, 3, 2, "bookshelf"); s.sign(4, 4, -1, 'F', "", "SCHOOL", "wipe your boots", ""); place("school", s, 7, 7, 3);
        // The watch and its light.
        var t = lot("watch", 93, -62, 2, 7, 7);
        for (int a = 0; a < 7; a++) for (int b = 0; b < 7; b++) for (int h = 0; h <= 16; h++) {
            boolean e = a == 0 || b == 0 || a == 6 || b == 6, corner = (a == 0 || a == 6) && (b == 0 || b == 6), mid = a == 3 || b == 3;
            if (h == 0) t.put(a, h, b, Builder.OLD); else if (h == 6 || h == 11) t.put(a, h, b, e ? Builder.BAND : "spruce_planks"); else if (e && h < 12) t.put(a, h, b, mid && !corner && (h == 8 || h == 9 || h == 3) && b != 0 && b != 6 ? "glass_pane" : corner || h < 3 ? Builder.OLD : Builder.BRICK); else if (e && h == 12) t.put(a, h, b, corner ? "stripped_dark_oak_log" : "spruce_fence"); else if (corner && h < 15) t.put(a, h, b, "stripped_dark_oak_log");
        }
        t.door(3, 0, 1, "dark_oak", false); for (int h = 1; h <= 11; h++) t.put(3, h, 5, "ladder", 'F'); t.put(1, 1, 5, "e:bastion_weapon_display", 'F'); t.put(5, 1, 5, "e:harbour_rope_coil"); t.put(5, 1, 1, "e:cedar_table"); t.put(3, 12, 3, "e:bronze_brazier"); t.sign(1, 3, -1, 'F', "", "WATCH", "ring for help", "");
        Builder.roof(t, 15, true, -1, -1, 7, 7); Builder.gable(t, 15, 0, 6, 0, new Style("oak", "moss", "", ""), true); Builder.gable(t, 15, 0, 6, 6, new Style("oak", "moss", "", ""), false);
        t.put(5, 13, 1, "bell[attachment=floor,facing=north]"); t.put(5, 12, 1, "stripped_dark_oak_log"); place("watch", t, 3, 3, 2);
        // The public kitchen: long tables under a roof, a pot that is never quite empty.
        for (int x = 66; x <= 80; x++) for (int z = -49; z <= -44; z++) { boolean post = (x == 66 || x == 73 || x == 80) && (z == -49 || z == -44); if (post) for (int y = 7; y <= 10; y++) c.set(x, y, z, "stripped_dark_oak_log"); int up = Math.min(z + 49, -44 - z); c.set(x, 11 + up, z, (Canvas.hash(x, z, 6) == 0 ? Builder.MOSSY : Builder.SLATE) + "_slope[facing=" + (z < -46 ? "south" : "north") + "]"); if (post) c.street(x, z, false); }
        for (int x = 68; x <= 71; x++) { c.set(x, 7, -46, "e:cedar_table"); c.set(x, 7, -45, "e:cedar_bench[facing=north]"); c.set(x, 7, -47, "e:cedar_bench[facing=south]"); if (x % 2 == 0) c.set(x, 8, -46, "e:ceramic_plate_stack"); }
        c.set(76, 7, -46, "campfire[lit=true]"); c.set(77, 7, -46, "e:copper_cookpot"); c.set(78, 7, -46, "smoker[facing=south]"); c.set(76, 7, -48, "e:cedar_counter[facing=south]"); c.set(77, 7, -48, "e:cedar_counter[facing=south]"); c.set(77, 8, -48, "e:bread_crate"); c.set(73, 10, -46, "e:hanging_ferry_lantern");
        places.put("kitchen", new Place("kitchen", new int[] {74, -43}, new int[] {75, -45}));
        places.put("steps", new Place("steps", new int[] {60, -43}, new int[] {60, -44}));
        for (int x = 85; x <= 91; x += 3) { c.set(x, 7, -47, "e:harbor_barrels[facing=south]"); c.set(x + 1, 7, -47, "e:grain_sacks[facing=south]"); }
    }

    // ---- Sedgeward ----

    private void sedgeward() {
        var f = lot("inn", 14, -17, 2, 17, 12); Builder.shell(f, 2, new Style("oak", "russet", "e:ivory_plaster", Builder.BRICK), false, "spruce_planks");
        for (int a = 2; a <= 6; a++) f.put(a, 2, 8, "e:cedar_counter", 'F'); f.put(3, 3, 8, "e:ceramic_plate_stack"); f.put(5, 3, 8, "e:clay_amphora"); f.put(1, 2, 10, "barrel[facing=up]"); f.put(2, 2, 10, "barrel[facing=up]"); f.put(3, 2, 10, "smoker", 'F'); f.put(4, 2, 10, "e:copper_cookpot"); f.put(1, 3, 10, "barrel[facing=up]"); f.put(2, 4, 10, "e:kitchen_pot_rack", 'F');
        for (int[] t : new int[][] {{3, 3}, {11, 3}, {11, 6}, {6, 5}}) { f.put(t[0], 2, t[1], "e:cedar_table"); f.put(t[0], 3, t[1], t[0] == 11 ? "potted_red_tulip" : "potted_cornflower"); f.put(t[0] - 1, 2, t[1], "e:cedar_stool"); f.put(t[0] + 1, 2, t[1], "e:cedar_stool"); }
        f.put(12, 2, 10, "campfire[lit=true,facing=north]"); f.put(12, 1, 10, "bricks"); f.put(11, 2, 10, "bricks"); f.put(13, 2, 10, "bricks"); f.put(12, 2, 8, "e:ivory_settee", 'B'); f.put(8, 4, 5, "e:royal_chandelier"); f.put(4, 4, 4, "e:hanging_ferry_lantern"); f.put(1, 2, 3, "e:cedar_wardrobe", 'R');
        for (int a : new int[] {1, 4, 7, 10}) { f.bed(a, 6, 2, a % 2 == 0 ? "blue" : "green", 'F'); f.put(a + 1, 6, 1, "e:cedar_drawer_cabinet", 'B'); f.put(a + 1, 7, 1, "potted_blue_orchid"); if (a > 1) for (int b = 1; b <= 3; b++) for (int h = 6; h <= 7; h++) f.put(a - 1, h, b, "spruce_planks"); f.bed(a, 6, 9, a % 2 == 0 ? "green" : "blue", 'B'); }
        f.put(8, 8, 5, "e:hanging_ferry_lantern"); f.sign(6, 4, -1, 'F', "", "THE DRY COAT", "Una Spindle", ""); f.put(10, 5, -1, "e:sign_oars", 'L'); Builder.chimney(f, 12, 11, 2, 17); place("inn", f, 8, 5, 9);
        var st = lot("wagon house", 14, -30, 1, 11, 12); Builder.hall(st, 5, true, Style.of(4), "packed_mud", 5, false);
        for (int b = 7; b <= 10; b++) for (int a = 1; a <= 9; a++) { if (a % 3 == 0) st.put(a, 2, b, "spruce_fence"); else if (b == 10) st.put(a, 2, b, "hay_block"); } st.put(1, 2, 3, "water_cauldron[level=3]"); st.put(9, 2, 3, "e:grain_sacks", 'L'); st.sign(1, 4, -1, 'F', "", "WAGONS", "to Veyr", ""); place("wagons", st, 5, 5, 4);
        for (int x = 27; x <= 39; x++) for (int z = -31; z <= -19; z++) if (!c.street(x, z)) pave(x, z, Canvas.hash(x, z, 2) == 0 ? 2 : 1); cart(30, -28, "e:grain_sacks[facing=west]"); cart(33, -22, "e:harbor_barrels[facing=west]"); c.set(38, 1, -30, "hay_block"); c.set(38, 2, -30, "hay_block"); c.set(37, 1, -30, "hay_block");
        var b = house(33, -14, 2, 7, 10, 2, "bakery");
        b.put(1, 2, 8, "furnace", 'F'); b.put(2, 2, 8, "smoker", 'F'); b.put(3, 2, 8, "e:open_grain_sack"); b.put(1, 2, 3, "e:cedar_counter", 'R'); b.put(1, 3, 3, "e:bread_crate"); b.put(1, 2, 4, "e:cedar_counter", 'R'); b.put(1, 2, 5, "e:grain_sacks", 'R'); b.put(1, 2, 2, "e:bread_crate"); b.bed(1, 6, 1, "white", 'F'); b.put(3, 6, 8, "e:cedar_wardrobe", 'F'); b.sign(1, 4, -2, 'F', "", "BAKERY", "", ""); Builder.chimney(b, 0, 8, 2, 13); b.sign(1, 4, -1, 'F', "", "BAKEHOUSE", "Olla Reed", "");
        for (int x : new int[] {50, 59, 68}) { home(x, -14, 2, x == 59 ? 3 : 2); home(x, -31, 0, x == 50 ? 3 : 2); Builder.yard(c, x - 1, -20, x + 7, -16, x); }
        // The wash-house: four basins and more news than the notice board.
        var w = lot("wash-house", 19, 5, 0, 13, 11); Builder.hall(w, 6, false, new Style("river", "river", "e:ivory_plaster", Builder.BRICK), "stone_bricks", 3, true);
        for (int i = 0; i < 2; i++) for (int a = 2; a <= 10; a++) if (a != 6) { w.put(a, 1, 4 + i * 4, "water"); w.put(a, 0, 4 + i * 4, Builder.OLD); } w.put(1, 2, 9, "e:folded_linen"); w.put(11, 2, 9, "e:wicker_basket", 'F'); w.put(1, 2, 6, "e:folded_linen"); for (int a = 2; a <= 10; a += 2) w.put(a, 4, 6, "e:washing_line", 'F'); w.sign(3, 4, -1, 'F', "", "WASH-HOUSE", "", ""); place("washhouse", w, 6, 6, 2);
        for (int x = 19; x <= 31; x += 1) if (x % 4 != 2) c.set(x, 3, 18, "e:washing_line[facing=north]"); for (int x = 18; x <= 34; x += 4) for (int y = 1; y <= 3; y++) c.set(x, y, 18, "spruce_fence");
        home(35, 5, 0, 2); for (int x : new int[] {19, 27, 35}) home(x, 22, 2, x == 27 ? 3 : 2);
        // The green: a pond, an old willow, a small stage.
        for (int x = 49; x <= 64; x++) for (int z = 5; z <= 31; z++) { if (c.street(x, z)) continue; c.set(x, 0, z, "grass_block"); double r = Math.hypot((x - 57) / 5.0, (z - 23) / 4.0); if (r < 1) { c.set(x, 0, z, "water"); c.set(x, -1, z, "clay"); if (Canvas.hash(x, z, 6) == 0) c.set(x, 1, z, "lily_pad"); } else if (r < 1.35) c.set(x, 0, z, Canvas.hash(x, z, 2) == 0 ? "e:old_river_brick" : "mossy_cobblestone"); else if (x == 52 || z == 14) pave(x, z, 2); else { int k = Canvas.hash(x, z, 14); if (k < 5) c.set(x, 1, z, new String[] {"short_grass", "dandelion", "oxeye_daisy", "e:garden_hosta", "cornflower"}[k]); } }
        for (int x = 56; x <= 62; x++) for (int z = 7; z <= 10; z++) { c.set(x, 1, z, "spruce_planks"); if ((x == 56 || x == 62) && z == 7) for (int y = 2; y <= 4; y++) c.set(x, y, z, "stripped_dark_oak_log"); if (z == 7) c.set(x, 5, z, "stripped_dark_oak_log[axis=x]"); if (z == 7 && x > 56 && x < 62) for (int y = 2; y <= 4; y++) c.set(x, y, z, x % 2 == 0 ? "cyan_wool" : "green_wool"); }
        for (int x = 56; x <= 62; x++) if (x != 59) { c.set(x, 1, 13, "e:cedar_bench[facing=north]"); c.set(x, 1, 12, "air"); } c.set(59, 1, 11, "e:river_brick_steps[facing=north]");
        places.put("stage", new Place("stage", new int[] {59, 14}, new int[] {59, 12})); greens.add(new int[] {53, 17}); greens.add(new int[] {60, 16});
        for (int z : new int[] {5, 14, 23}) home(66, z, 1, z == 14 ? 3 : 2);
        for (int x : new int[] {20, 29}) { home(x, 37, 0, 2); home(x, 53, 2, x == 29 ? 3 : 2); Builder.yard(c, x - 1, 47, x + 7, 51, x); }
        for (int x = 18; x <= 41; x++) Builder.yard(c, x, 16, x, 16, 5);
    }

    // ---- the Green Rows ----

    private void greenRows() {
        var f = lot("seed house", 48, 38, 0, 15, 13); Builder.hall(f, 7, false, new Style("moss", "moss", "e:ochre_plaster", Builder.BRICK), "oak_planks", 2, true);
        for (int a = 1; a <= 13; a++) if (a != 7) { f.put(a, 2, 11, "barrel[facing=" + Canvas.SIDE[f.side('F')] + "]"); f.put(a, 3, 11, a % 2 == 0 ? "e:medicine_shelf[facing=" + Canvas.SIDE[f.side('F')] + "]" : "barrel[facing=" + Canvas.SIDE[f.side('F')] + "]"); } for (int a = 4; a <= 10; a++) if (a != 7) { f.put(a, 2, 7, "e:cedar_counter", 'F'); if (a % 2 == 0) f.put(a, 3, 7, "e:spice_jar_tray", 'F'); } f.put(1, 2, 4, "e:open_grain_sack"); f.put(1, 2, 5, "e:grain_sacks", 'R'); f.put(13, 2, 4, "composter"); f.put(13, 2, 5, "e:garden_crate"); f.put(3, 4, 4, "e:hanging_herb_bundle", 'F'); f.put(11, 4, 4, "e:hanging_herb_bundle", 'F');
        f.sign(4, 4, -1, 'F', "", "SEED HOUSE", "Field & Seed", "Cooperative"); f.put(10, 5, -1, "e:sign_seed", 'L'); place("seedhouse", f, 7, 7, 9);
        // Glass over the seedlings.
        for (int x = 66; x <= 74; x++) for (int z = 38; z <= 50; z++) { boolean e = x == 66 || x == 74 || z == 38 || z == 50; int up = Math.min(x - 66, 74 - x); boolean door = z == 38 && x == 70;
            c.set(x, 0, z, e || x == 70 ? Builder.OLD : "farmland[moisture=7]"); if (!e && x != 70) c.set(x, 1, z, new String[] {"wheat[age=3]", "carrots[age=4]", "potatoes[age=3]", "beetroots[age=2]"}[z & 3]); if (e && !door) { c.set(x, 1, z, Builder.BRICK); c.set(x, 2, z, "glass"); c.set(x, 3, z, "glass"); } if (z == 38 || z == 50) for (int y = 4; y < 4 + up; y++) c.set(x, y, z, "glass"); c.set(x, 4 + up, z, z % 4 == 2 ? "stripped_dark_oak_log[axis=x]" : "glass"); taken[(z - MIN) * SIDE + x - MIN] = "glasshouse"; }
        for (int z = 35; z <= 37; z++) pave(70, z, 1); c.set(70, 1, 37, "air");
        String[] crops = {"wheat[age=7]", "potatoes[age=7]", "wheat[age=7]", "carrots[age=7]", "beetroots[age=3]", "wheat[age=5]", "wheat[age=7]"};
        int[][] rows = {{49, 52, 63, 61}, {65, 52, 75, 61}, {16, 68, 38, 82}, {16, 85, 38, 102}, {62, 67, 75, 84}, {47, 86, 60, 102}, {62, 87, 75, 102}, {81, 67, 94, 82}, {81, 86, 94, 102}, {81, 5, 94, 18}, {81, 21, 94, 31}, {81, 37, 94, 49}, {81, 52, 94, 61}, {81, -31, 94, -19}, {81, -16, 94, -5}, {-94, 5, -81, 18}, {-94, 21, -81, 31}, {-94, 37, -81, 48}, {-94, 51, -81, 61}, {-94, 67, -81, 82}, {-75, 68, -62, 80}, {-75, 83, -62, 96}, {-94, -31, -81, -18}, {-94, -15, -81, -5}, {-94, -62, -81, -48}, {-94, -45, -81, -34}, {-110, -62, -97, -44}, {-110, 67, -97, 84}, {-110, 5, -97, 20}, {97, 5, 109, 20}, {97, -20, 109, -5}, {97, 67, 109, 82}};
        int n = 0;
        for (int[] r : rows) { Builder.field(c, r[0], r[1], r[2], r[3], crops[n % crops.length], n % 3 != 1); if (n % 4 == 1) scarecrow((r[0] + r[2]) / 2, (r[1] + r[3]) / 2); fields.add(new int[] {r[0] + 2, r[1] + 1}); n++; }
        // Farmhouses among the fields, each with its barn.
        house(48, 68, 3, 9, 11, 2, ""); house(-94, 86, 1, 9, 11, 2, ""); house(81, -40, 3, 9, 11, 2, "");
        house(-94, -84, 1, 9, 11, 2, "");
        // Orchards.
        for (int x = -108; x <= -98; x += 5) for (int z = -104; z <= 104; z += 5) orchard(x, z); for (int x = -92; x <= -83; x += 5) for (int z = -103; z <= -88; z += 5) orchard(x, z);
        for (int x = 98; x <= 108; x += 5) for (int z = 25; z <= 62; z += 5) orchard(x, z); for (int x = 98; x <= 108; x += 5) for (int z = 87; z <= 104; z += 5) orchard(x, z); for (int x = 82; x <= 108; x += 6) for (int z = -103; z <= -70; z += 6) orchard(x, z);
    }
    private void orchard(int x, int z) { if (c.get(x, 0, z).isEmpty() && !c.street(x, z)) Builder.tree(c, x, z, Canvas.hash(x, z, 4) == 0 ? 2 : 5); }
    private void scarecrow(int x, int z) { c.set(x, 0, z, "coarse_dirt"); c.set(x, 1, z, "oak_fence"); c.set(x, 2, z, "hay_block"); c.set(x, 3, z, "carved_pumpkin[facing=south]"); }

    // ---- what joins it all ----

    /** Brick wherever land drops away: quays, terraces, garden walls. A parapet on top where someone could fall. */
    private void banks() {
        for (int x = MIN; x <= MAX; x++) for (int z = MIN; z <= MAX; z++) {
            int g = c.ground(x, z), low = g;
            for (int i = 0; i < 4; i++) if (c.in(x + Canvas.DX[i], z + Canvas.DZ[i])) low = Math.min(low, wet(x + Canvas.DX[i], z + Canvas.DZ[i]) && c.ground(x + Canvas.DX[i], z + Canvas.DZ[i]) >= 0 ? low : c.ground(x + Canvas.DX[i], z + Canvas.DZ[i]));
            if (wet(x, z) || low >= g - 1) continue;
            boolean soft = low < 0 && (z > 68 && x > 0 || z < -68 && x > 0);     // the east bank stays green above and below the town
            for (int y = low; y <= g; y++) if (c.get(x, y, z).isEmpty() || y < g) c.set(x, y, z, soft ? y > g - 2 ? "grass_block" : "mud" : Canvas.hash(x + y, z, 4) == 0 ? "mossy_stone_bricks" : "e:old_river_brick");
            if (!c.free(x, g + 1, z)) continue;
            if (soft) { int k = Canvas.hash(x, z, 5); if (k < 3) c.set(x, g + 1, z, k == 0 ? "e:rainreed[age=2]" : k == 1 ? "fern" : "short_grass"); continue; }
            boolean open = low < 0 && (z >= 66 && x < 0) || low < 0 && Math.abs(z) % 22 == 11;   // steps down to the water, or a quay to load from
            if (!open) { int out = 0; for (int i = 0; i < 4; i++) if (c.ground(x + Canvas.DX[i], z + Canvas.DZ[i]) < g - 1) out = i; c.set(x, g + 1, z, "e:river_brick_parapet[facing=" + Canvas.SIDE[out] + "]"); c.street(x, z, false); }
        }
        // Reeds and lilies in the slow water.
        for (int z = MIN; z <= MAX; z++) for (int side : new int[] {-7, 7}) { int x = river(z) + side; if (c.get(x, WATER, z).equals("water") && Canvas.hash(x, z, 4) == 0 && Math.abs(z) > 14) c.add(x, WATER + 1, z, "lily_pad"); }
        // Landing steps on both banks of the Crossing.
        for (int z : new int[] {-11, 11}) for (int side : new int[] {-1, 1}) for (int i = 0; i < 3; i++) for (int k = 0; k < 2; k++) {
            int x = river(z) + side * 7, q = z + (z < 0 ? -1 : 1) * i; if (i == 0) x = river(z) + side * 7; c.set(x, -1 - i, q, "e:river_brick_steps[facing=" + (z < 0 ? "south" : "north") + "]"); for (int y = BED; y < -1 - i; y++) c.set(x, y, q, "e:old_river_brick");
        }
        for (int z : new int[] {24, -26}) Builder.barge(c, river(z) + (z > 0 ? 3 : -3), z, true, 9, WATER, z > 0 ? "e:harbor_barrels[facing=north]" : "e:apple_crate", "");
    }
    private void streetFurniture() {
        places.put("market", new Place("market", new int[] {-28, -14}, new int[] {-26, -14})); places.put("quay", new Place("quay", new int[] {-38, 79}, new int[] {-33, 79}));
        for (int z = MIN + 6; z <= MAX - 6; z += 12) {
            for (int[] s : new int[][] {{west(z) - 3, z}, {west(z + 6) + 3, z + 6}, {east(z) + 3, z}, {east(z + 6) - 3, z + 6}, {river(z) - 12, z}, {river(z + 6) + 12, z + 6}, {-80, z}, {79, z + 6}}) lampBeside(s[0], s[1]);
            if (Math.abs(z) < 64) { bench(river(z + 3) - 12, z + 3, "east"); bench(river(z + 3) + 12, z + 3, "west"); }
        }
        for (int x = MIN + 8; x <= MAX - 8; x += 13) for (int z : new int[] {-4, 4, 36, 62, -64, -36}) lampBeside(x, z);
        // Boxes, barrels and flowers on the edge of the streets, never before a door.
        for (int x = MIN + 1; x < MAX; x++) for (int z = MIN + 1; z < MAX; z++) {
            if (c.street(x, z) || wet(x, z) || Canvas.hash(x, z, 9) != 0 || Math.abs(x) > 78 || Math.abs(z) > 66) continue;
            int g = c.ground(x, z); boolean wall = false, street = false;
            for (int i = 0; i < 4; i++) { String t = taken(x + Canvas.DX[i], z + Canvas.DZ[i]); wall |= t != null; street |= c.street(x + Canvas.DX[i], z + Canvas.DZ[i]); }
            if (!wall || !street || taken(x, z) != null || !c.free(x, g + 1, z) || !c.free(x, g + 2, z)) continue;
            int k = Canvas.hash(z, x, 7);
            switch (k) { case 0, 1 -> { c.set(x, g + 1, z, "e:stone_planter"); c.set(x, g + 2, z, new String[] {"e:hibiscus", "e:lavender", "e:white_jasmine", "e:bougainvillea"}[Canvas.hash(x, z + 7, 4)]); } case 2 -> c.set(x, g + 1, z, "barrel[facing=up]"); case 3 -> c.set(x, g + 1, z, "e:harbor_barrels[facing=north]"); case 4 -> c.set(x, g + 1, z, "e:wicker_basket[facing=south]"); case 5 -> c.set(x, g + 1, z, "e:garden_crate"); default -> c.set(x, g + 1, z, "e:clay_amphora"); }
        }
        for (int[] p : new int[][] {{-17, -5}, {17, 5}, {-48, 5}, {48, -5}, {55, -44}, {-42, 67}}) posts.add(p);
    }
    private String taken(int x, int z) { return c.in(x, z) ? taken[(z - MIN) * SIDE + x - MIN] : null; }
    private void lampBeside(int x, int z) { if (c.in(x, z) && !c.street(x, z) && !wet(x, z) && taken(x, z) == null && c.free(x, c.ground(x, z) + 3, z)) Builder.lamp(c, x, z); }
    private void bench(int x, int z, String way) { if (c.in(x, z) && !c.street(x, z) && taken(x, z) == null) c.add(x, c.ground(x, z) + 1, z, "e:cedar_bench[facing=" + way + "]"); }
    private void trees() {
        for (int z = MIN + 4; z <= MAX - 4; z += 9) { if (z > 66 || z < -106) Builder.tree(c, river(z) + 14, z, 1); }
        Builder.tree(c, 53, 27, 1); Builder.tree(c, 63, 18, 3); Builder.tree(c, 50, 11, 0);
        for (int[] t : new int[][] {{-25, 23, 0}, {22, -68, 3}, {36, -100, 4}, {36, -88, 3}, {36, -72, 4}, {-66, -70, 0}, {-49, -12, 4}, {-49, -26, 3}, {47, -69, 0}, {15, 20, 1}, {104, -66, 0}, {88, -66, 3}, {-65, 67, 1}, {24, 49, 0}}) Builder.tree(c, t[0], t[1], t[2]);
        for (int x = MIN + 2; x <= MAX - 2; x += 7) for (int z : new int[] {MIN + 3, MAX - 3}) { int px = x + Canvas.hash(x, z, 4), pz = z + Canvas.hash(z, x, 3) - 1; if (!wet(px, pz) && !c.street(px, pz) && c.get(px, c.ground(px, pz), pz).isEmpty()) Builder.tree(c, px, pz, Canvas.hash(px, pz, 5)); }
    }
    private void last() {
        for (int x = MIN; x <= MAX; x++) for (int z = MIN; z <= MAX; z++) {
            int g = c.ground(x, z);
            if (c.get(x, g, z).isEmpty()) { c.set(x, g, z, "grass_block"); int k = Canvas.hash(x * 3, z, 24); if (c.free(x, g + 1, z) && k < 7) c.set(x, g + 1, z, k < 4 ? "short_grass" : new String[] {"fern", "dandelion", "poppy"}[k - 4]); }
            // A step wherever a street climbs one block.
            if (c.street(x, z) && c.free(x, g + 1, z)) for (int i = 0; i < 4; i++) if (c.street(x + Canvas.DX[i], z + Canvas.DZ[i]) && c.ground(x + Canvas.DX[i], z + Canvas.DZ[i]) == g + 1) { c.set(x, g + 1, z, "e:river_brick_steps[facing=" + Canvas.SIDE[i] + "]"); break; }
        }
    }

    // ---- ways ----

    /** The place whose walls stand round this spot, or null out of doors. */
    public Place room(int x, int z) { String id = c.in(x, z) ? rooms[(z - MIN) * SIDE + x - MIN] : null; return id == null ? null : places.get(id); }
    /** The whole way: out of one door, along the streets and in at the other. */
    public List<int[]> walk(int x, int z, int tx, int tz) {
        var from = room(x, z); var to = room(tx, tz); var out = new ArrayList<int[]>();
        if (from != null && from == to) return out;
        int[] a = from == null ? new int[] {x, z} : from.door, b = to == null ? new int[] {tx, tz} : to.door;
        if (from != null) out.add(a);
        out.addAll(way(a[0], a[1], b[0], b[1]));
        if (to != null) out.add(b);
        return out;
    }
    /** From corner to corner along the streets, the shortest way that keeps off the edges; empty if there is none. */
    public List<int[]> way(int x, int z, int tx, int tz) {
        int from = nearest(x, z), to = nearest(tx, tz);
        if (from < 0 || to < 0) return List.of();
        int[] came = new int[SIDE * SIDE]; java.util.Arrays.fill(came, -1); came[from] = from;
        var next = new ArrayDeque<Integer>(); next.add(from);
        while (!next.isEmpty() && came[to] < 0) {
            int k = next.poll(), kx = k % SIDE + MIN, kz = k / SIDE + MIN;
            for (int i = 0; i < 4; i++) { int nx = kx + Canvas.DX[i], nz = kz + Canvas.DZ[i]; if (!c.street(nx, nz) || Math.abs(c.ground(nx, nz) - c.ground(kx, kz)) > 1) continue; int n = (nz - MIN) * SIDE + nx - MIN; if (came[n] < 0) { came[n] = k; next.add(n); } }
        }
        if (came[to] < 0) return List.of();
        var all = new ArrayList<int[]>(); for (int k = to; ; k = came[k]) { all.addFirst(new int[] {k % SIDE + MIN, k / SIDE + MIN}); if (k == from) break; }
        // Every spot that can be walked to in a straight line from the last one is left out.
        var out = new ArrayList<int[]>(); int at = 0; out.add(all.getFirst());
        while (at < all.size() - 1) { int far = Math.min(all.size() - 1, at + 14); while (far > at + 1 && !clear(all.get(at), all.get(far))) far--; at = far; out.add(all.get(at)); }
        return out;
    }
    private boolean clear(int[] a, int[] b) {
        int n = Math.max(Math.abs(a[0] - b[0]), Math.abs(a[1] - b[1])) * 2, g = c.ground(a[0], a[1]);
        for (int i = 1; i <= n; i++) { int x = Math.round(a[0] + (b[0] - a[0]) * (float) i / n), z = Math.round(a[1] + (b[1] - a[1]) * (float) i / n); if (!c.street(x, z) || Math.abs(c.ground(x, z) - g) > 1) return false; g = c.ground(x, z); }
        return true;
    }
    private int nearest(int x, int z) {
        for (int r = 0; r < 24; r++) for (int dx = -r; dx <= r; dx++) for (int dz = -r; dz <= r; dz++) if (Math.max(Math.abs(dx), Math.abs(dz)) == r && c.street(x + dx, z + dz)) return (z + dz - MIN) * SIDE + x + dx - MIN;
        return -1;
    }

    /** Checks without a world: nothing overlaps, and every door can be reached from the Crossing. */
    public static String test() {
        var p = get(); var faults = new ArrayList<>(p.faults);
        for (var q : p.places.values()) if (p.way(0, 0, q.door[0], q.door[1]).isEmpty()) faults.add("no way from the Crossing to " + q.id);
        for (var q : p.places.values()) if (q.id.startsWith("home") || q.id.equals("clinic")) { int g = p.c.ground(q.in[0], q.in[1]); if (!p.c.free(q.in[0], g + 2, q.in[1]) && !p.c.get(q.in[0], g + 2, q.in[1]).contains("carpet")) faults.add("someone stands in the furniture of " + q.id); }
        if (!faults.isEmpty()) throw new AssertionError(String.join("\n", faults));
        return "Ordel OK: " + p.places.size() + " places, " + p.homes.size() + " homes, " + p.c.palette().size() + " kinds of block, " + p.c.signs.size() + " signs";
    }
    public static void main(String[] a) { System.out.println(test()); }
}
