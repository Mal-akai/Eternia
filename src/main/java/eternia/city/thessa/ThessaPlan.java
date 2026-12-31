package eternia.city.thessa;

import eternia.city.thessa.Port.Style;
import eternia.city.town.Canvas;
import eternia.city.town.Canvas.Frame;
import eternia.city.town.Plan;
import java.util.ArrayList;
import java.util.List;

/**
 * Thessa, the Republic of the Open Harbour, from docs/lore/THESSA.md. The sea lies to the south, z grows towards it; 0, 0 is
 * the plaza on the Salt Quay. The city climbs from there: the Exchange, Glass Lane and Foreign Row four blocks up, the
 * Indigo Steps above them in three rows, the Wind Gardens on top. West lies Long Reach with its slips, east the headland
 * with the light, and the breakwater bends round the harbour from its foot. How to add to it: docs/THESSA.md.
 */
public final class ThessaPlan extends Plan {
    /** The top block of the sea, seen from the quay. */
    public static final int WATER = -2, BED = -8;
    private static final int EDGE = 21;
    private int count;
    private static ThessaPlan plan;
    /** Drawn once; kept for the people, who find their way by it. */
    public static synchronized ThessaPlan get() { if (plan == null) plan = new ThessaPlan(); return plan; }

    @Override public boolean wet(int x, int z) { return c.in(x, z) && sea[(z - MIN) * SIDE + x - MIN]; }
    private final boolean[] sea = new boolean[SIDE * SIDE];
    @Override public int edge(int x, int z) { return c.ground(x, z); }

    private ThessaPlan() {
        land(); streets();
        saltQuay(); exchange(); glassLane(); arcade(); foreignRow(); steps(); longReach(); rise(); windGardens();
        harbour(); streetFurniture(); trees(); last();
    }

    // ---- land ----

    private static double mix(double z, double... at) {   // pairs of z and height, from south to north
        if (z >= at[0]) return at[1];
        for (int i = 2; i < at.length; i += 2) if (z >= at[i]) return at[i + 1] + (at[i - 1] - at[i + 1]) * (z - at[i]) / (at[i - 2] - at[i]);
        return at[at.length - 1];
    }
    private static double headland(int x, int z) { if (x >= 66 && x <= 104 && z >= -5 && z <= 26) return 12; double r = Math.hypot((x - 90) / 26.0, (z - 22) / 34.0) + (Canvas.hash(x / 3, z / 3, 5) - 2) * .012; return r <= 1 ? 12 : 12 - (r - 1) * 34; }
    private static int height(int x, int z) {
        double g;
        if (x >= -57 && x <= 58 && z <= EDGE) g = z >= -19 ? 0 : z >= -44 ? 4 : z >= -62 ? 8 : z >= -80 ? 12 : z >= -98 ? 16 : mix(z, -98, 16, -112, 8);
        else if (x < -57) {
            double shore = 24 + 3 * Math.sin(x / 9.0);
            g = z > shore ? Math.max(BED, -(z - shore) * .5) : mix(z, -36, 0, -60, 8, -80, 12, -95, 15, -112, 8) * (1 + (x + 57) / 54.0 * .55);
        } else {
            g = z > EDGE ? BED : z > 0 ? 0 : z > -45 ? 4 : mix(z, -44, 4, -60, 8, -80, 12, -95, 15, -112, 8) * (1 - (x - 58) / 54.0 * .4);
            g = Math.max(g, headland(x, z));
        }
        if (x >= 53 && x <= 61 && z > -20 && z <= 66) g = 0;                                                                  // the east quay
        if (x >= -57 && x <= 52 && z > EDGE) g = BED + (Canvas.hash(x / 4, z / 4, 3) == 0 ? 1 : 0);
        return (int) Math.max(BED, Math.round(g));
    }
    /** Stairs: from here on uphill the ground rises by one every {@code run} blocks. */
    private void climb(int x0, int x1, int z, int dx, int dz, int from, int rise, int run) {
        int n = Math.abs(rise) * run;
        for (int i = 0; i < n; i++) for (int k = 0; k <= x1 - x0; k++) {
            int x = dz != 0 ? x0 + k : z + dx * i, zz = dz != 0 ? z + dz * i : x0 + k, g = from + i / run + 1;
            c.ground(x, zz, i % run == 0 ? g - 1 : g); pave(x, zz, 0);
            for (int y = g - 3; y < g; y++) c.set(x, y, zz, Port.STONE);
            if (i % run == 0) { c.set(x, g - 1, zz, Port.STONE); c.set(x, g, zz, "e:harbour_steps[facing=" + (dz < 0 ? "north" : dz > 0 ? "south" : dx > 0 ? "east" : "west") + "]"); }
        }
    }
    private void land() {
        for (int x = MIN; x <= MAX; x++) for (int z = MIN; z <= MAX; z++) c.ground(x, z, height(x, z));
        // The breakwater: a bent back of rock from the end of the east quay, open to the west.
        for (int i = 0; i <= 260; i++) {
            double t = i / 260.0, bx = (1 - t) * (1 - t) * 57 + 2 * t * (1 - t) * 50 + t * t * -30, bz = (1 - t) * (1 - t) * 66 + 2 * t * (1 - t) * 96 + t * t * 93;
            for (int dx = -7; dx <= 7; dx++) for (int dz = -7; dz <= 7; dz++) {
                int x = (int) Math.round(bx) + dx, z = (int) Math.round(bz) + dz; double r = Math.hypot(x - bx, z - bz); if (!c.in(x, z) || r > 7) continue;
                int g = r <= 2.4 ? 0 : (int) Math.round(-(r - 2.4) * 1.5 + (Canvas.hash(x, z, 3) - 1) * .6 - .3);
                if (g > c.ground(x, z)) c.ground(x, z, g);
                if (r <= 2.4) { c.street(x, z, true); c.set(x, 0, z, Canvas.hash(x, z, 4) == 0 ? "andesite" : Port.STONE); }
            }
        }
        for (int x = MIN; x <= MAX; x++) for (int z = MIN; z <= MAX; z++) {
            int g = c.ground(x, z);
            if (g > WATER) continue;
            sea[(z - MIN) * SIDE + x - MIN] = true;
            for (int y = g + 1; y <= WATER; y++) c.set(x, y, z, "water");
            boolean rock = x > 50 || z > 60 && c.ground(x, z) > BED + 1;
            c.set(x, g, z, rock ? Canvas.hash(x, z, 3) == 0 ? "mossy_cobblestone" : Canvas.hash(x, z, 2) == 0 ? "cobblestone" : "andesite" : Canvas.hash(x, z, 5) == 0 ? "gravel" : "sand");
            if (g < WATER - 1 && Canvas.hash(x, z, 8) == 0) c.set(x, g + 1, z, "seagrass");
        }
    }
    @Override protected void pave(int x, int z, int kind) {
        if (!c.in(x, z) || wet(x, z)) return;
        c.street(x, z, true);
        int r = (Canvas.hash(Math.floorDiv(x + Canvas.hash(z, 3, 2), 3), Math.floorDiv(z, 2), 9) + Canvas.hash(x, z, 4)) % 12;
        c.set(x, c.ground(x, z), z, switch (kind) {
            case 0 -> r < 7 ? Port.STONE : r < 9 ? "stone_bricks" : r < 11 ? "polished_andesite" : "andesite";   // quays and main streets
            case 1 -> r < 5 ? "cobblestone" : r < 8 ? "andesite" : r < 10 ? Port.STONE : "mossy_cobblestone";    // lanes
            case 2 -> r < 5 ? "gravel" : r < 8 ? "coarse_dirt" : r < 10 ? "packed_mud" : "sand";                 // yards and tracks
            default -> r < 8 ? "spruce_planks" : "stripped_spruce_log[axis=z]";                                  // decks
        });
    }
    private void area(int x0, int z0, int x1, int z1, int kind) { for (int x = x0; x <= x1; x++) for (int z = z0; z <= z1; z++) if (!c.street(x, z)) pave(x, z, kind); }

    private void streets() {
        area(-57, 5, 61, EDGE, 0); area(55, 5, 61, 66, 0); area(-9, -12, 9, 4, 0); area(-57, -11, 58, -9, 1);
        for (int x : new int[] {-44, -32, -20, 20, 32, 44}) area(x, -8, x, 4, 1);          // alleys between the warehouses
        // Long Reach.
        area(-108, 5, -58, 9, 2); area(-65, -24, -62, 9, 1); area(MIN, -24, -66, -21, 1); area(-106, -11, -66, -8, 2);
        // One street along every terrace. The lowest is the road through the city, from the west to the east.
        area(-57, -24, MAX, -21, 0); area(-57, -49, 57, -46, 0); area(-57, -67, 57, -64, 0); area(-57, -85, 57, -82, 0);
        area(-22, -25, 22, -25, 0);
        climb(-5, 5, -13, 0, -1, 0, 4, 2);                                                 // from the plaza to the Exchange
        climb(-24, -21, -65, 1, 0, 0, 4, 2);                                               // up from Long Reach
        for (int x : new int[] {-25, 25}) climb(x - 1, x + 1, -30, 0, -1, 4, 4, 4);
        for (int x : new int[] {-42, 0, 42}) climb(x - 1, x + 1, -52, 0, -1, 8, 4, 3);
        for (int x : new int[] {-20, 20}) climb(x - 1, x + 1, -70, 0, -1, 12, 4, 3);
        for (int x : new int[] {-25, 25}) area(x - 1, -29, x + 1, -25, 0);
        for (int x : new int[] {-42, 0, 42}) area(x - 1, -51, x + 1, -50, 0);
        for (int x : new int[] {-20, 20}) area(x - 1, -69, x + 1, -68, 0);
        for (int z = -86; z >= MIN; z--) for (int x = -1; x <= 1; x++) pave(x, z, z < -98 ? 2 : 0);
        area(-40, -101, 40, -100, 2);
        // Up to the headland, and down from it to the east quay.
        climb(84, 87, -20, 0, -1 + 2, 4, 8, 1); area(84, -12, 87, 40, 1);
        for (int x = 71; x <= 83; x++) for (int z = 27; z <= 30; z++) pave(x, z, 1);
        climb(27, 30, 59, 1, 0, 0, 12, 1);
        area(78, 36, 98, 40, 1);
    }

    // ---- houses in rows ----

    /** A row of houses wall to wall along a terrace, looking at the sea. Widths of 0 leave the lot to a shop. */
    private void row(int x, int front, int floors, String... what) {
        for (int i = 0; i < what.length; i++) {
            String[] t = what[i].split(":"); int w = Integer.parseInt(t[0]), n = count++; String id = t.length > 1 ? t[1] : "";
            int up = Math.max(2, floors + (Canvas.hash(x, front, 3) == 0 ? 1 : 0) - (Canvas.hash(x, front, 5) == 1 ? 1 : 0));
            var f = lot(id.isEmpty() ? "home " + n : id, x, front - 9, 2, w, 10); var s = Style.of(n);
            Port.shell(f, up, s, n % 2 == 0 ? "spruce_planks" : "oak_planks", i == what.length - 1, i == 0);
            if (id.isEmpty()) { id = "home" + homes.size(); homes.add(id); Port.home(f, up, s, n); } else shop(id, f, up, n);
            place(id, f, w / 2, w / 2, 5);
            if (id.startsWith("home") && n % 3 == 0) f.add(w / 2 - 1, 2, -1, "e:ceramic_flower_box"); if (id.startsWith("home") && n % 4 == 1) f.add(1, 2, -1, "e:lobster_pot", 'F'); if (n % 5 == 2) f.add(w - 2, 2, -1, "e:cedar_bench", 'F');
            yard(x, front - 12, x + w - 1, front - 10, n);
            x += w;
        }
    }
    /** Three blocks between the back wall and the rock behind it. */
    private void yard(int x0, int z0, int x1, int z1, int n) {
        for (int x = x0; x <= x1; x++) for (int z = z0; z <= z1; z++) {
            int g = c.ground(x, z); if (c.street(x, z) || !c.free(x, g + 1, z)) continue;
            boolean rock = z == z0; c.set(x, g, z, n % 3 == 0 ? "grass_block" : "gravel"); int k = Canvas.hash(x, z, 9);
            if (rock) c.set(x, g + 1, z, n % 3 == 0 ? new String[] {"fern", "e:garden_hosta", "oxeye_daisy"}[k % 3] : k < 2 ? "e:cargo_crate" : k == 2 ? "barrel[facing=up]" : k == 3 ? "e:harbour_rope_coil" : k == 4 ? "e:salt_barrel" : "air");
            if (rock && n % 3 == 0) c.set(x, g, z, "grass_block");
        }
        int z = z0 + 1, g = c.ground(x0 + 1, z); if (n % 2 == 0) for (int x = x0 + 1; x < x1; x++) c.add(x, g + 2, z, "e:washing_line[facing=north]");
        if (n % 2 == 0) for (int x : new int[] {x0, x1}) { c.add(x, g + 1, z, "oak_fence"); c.add(x, g + 2, z, "oak_fence"); }
    }
    private void steps() {
        row(-56, -51, 3, "7", "6"); row(-40, -51, 3, "7", "7:bakery", "6", "7", "6", "6"); row(2, -51, 3, "7", "6", "7:tailor", "6", "7", "6"); row(44, -51, 3, "7", "6");
        row(-56, -69, 2, "7", "7", "7:tavern", "7", "7"); row(-18, -69, 2, "6", "6", "7", "6", "6", "6"); row(22, -69, 2, "7", "7", "7:washhouse", "7", "7");
        // The top row: clinic, school and the house of the cisterns between the last homes.
        row(-56, -87, 2, "7", "7", "7"); row(14, -87, 2, "7", "7"); row(43, -87, 2, "7", "7");
        clinic(); school(); cisterns();
        for (int[] p : new int[][] {{-49, -45}, {-12, -63}, {12, -63}, {-34, -45}, {34, -45}, {-52, -63}, {52, -63}, {-8, -81}, {30, -81}}) { int g = c.ground(p[0], p[1]); c.add(p[0], g + 1, p[1], "e:cedar_bench[facing=north]"); }
    }

    /** What stands behind the counters of the small shops in the rows. */
    private void shop(String id, Frame f, int floors, int n) {
        int w = f.w, m = w / 2;
        for (int a = 1; a <= 3; a++) f.put(a, 2, 6, "e:cedar_counter", 'F');
        f.put(m, 4, 4, Port.LAMP); Port.awning(f, 1, w - 2, 4); f.put(m, 5, -1, "air");
        switch (id) {
            case "bakery" -> {
                f.put(1, 2, 8, "smoker", 'F'); f.put(2, 2, 8, "furnace", 'F'); f.put(3, 2, 8, "e:cedar_counter", 'F'); f.put(3, 3, 8, "e:bread_crate"); f.put(1, 3, 6, "e:bread_crate"); f.put(3, 3, 6, "cake"); f.put(5, 2, 1, "e:grain_sacks", 'F'); f.put(5, 2, 2, "e:open_grain_sack"); f.put(1, 2, 1, "e:cedar_table"); f.put(1, 3, 1, "e:bread_crate"); f.put(1, 4, 8, "e:kitchen_pot_rack", 'F');
                f.sign(5, 3, -1, 'F', "BAKERY", "Bread, if", "the ship", "came in");
            }
            case "tailor" -> {
                f.put(1, 2, 8, "loom", 'F'); f.put(2, 2, 8, "loom", 'F'); f.put(3, 2, 8, "e:sail_bolts", 'F'); f.put(1, 3, 6, "e:folded_linen"); f.put(5, 2, 1, "e:sail_bolts", 'L'); f.put(5, 2, 2, "indigo_wool".isEmpty() ? "" : "blue_wool"); f.put(5, 3, 2, "white_wool"); f.put(1, 2, 1, "blue_wool"); f.put(1, 3, 1, "cyan_wool"); f.put(1, 2, 2, "white_wool");
                f.sign(5, 3, -1, 'F', "COATS &", "STRIPES", "mended while", "you shiver");
            }
            case "tavern" -> {
                for (int a = 1; a <= 3; a++) { f.put(a, 2, 8, "barrel[facing=" + Canvas.SIDE[f.side('F')] + "]"); f.put(a, 3, 8, "barrel[facing=" + Canvas.SIDE[f.side('F')] + "]"); } f.put(2, 3, 6, "e:ceramic_plate_stack"); f.put(1, 2, 2, "e:cedar_table"); f.put(1, 2, 1, "e:cedar_stool"); f.put(1, 2, 3, "e:cedar_stool"); f.put(5, 2, 1, "e:cedar_table"); f.put(5, 3, 1, "e:harbour_lamp"); f.put(5, 2, 2, "e:cedar_stool"); f.put(1, 4, 5, "e:draped_net", 'R');
                f.sign(5, 3, -1, 'F', "THE EMPTY", "BERTH", "food, dice", "bad singing");
            }
            default -> {
                for (int a = 1; a <= 3; a++) f.put(a, 2, 8, "water_cauldron[level=3]"); f.put(1, 3, 6, "e:folded_linen"); f.put(3, 3, 6, "e:folded_linen"); f.put(5, 2, 1, "e:wicker_basket"); f.put(1, 2, 1, "e:wicker_basket"); for (int b = 2; b <= 4; b++) f.put(1, 4, b, "e:washing_line", 'R');
                f.sign(5, 3, -1, 'F', "WASHHOUSE", "", "shared water", "own socks");
            }
        }
        for (int k = 1; k < floors; k++) { int h = 2 + 4 * k; f.bed(1, h, 2, "blue", 'F'); f.put(3, h, 1, "e:cedar_wardrobe", 'B'); f.put(1, h, 5, "barrel[facing=up]"); f.put(m, h, 8, "e:writing_desk", 'F'); f.put(m, h + 2, 5, Port.LAMP); }
    }
    private static final Style PUBLIC = new Style(Port.CHALK, Port.CHALK, "indigo", "dark_oak", Port.SIDE, Port.TILE);
    private static final Style WORKS = new Style(Port.WORN, Port.SEA, "chalk", "spruce", Port.SIDE, Port.SHINGLE);

    private void clinic() {
        var f = lot("clinic", -34, -97, 2, 15, 11); Port.hall(f, 2, new Style(Port.CHALK, Port.WHITE, "seaglass", "birch", Port.SIDE, Port.TILE), "smooth_quartz", 2, true);
        for (int a : new int[] {1, 3, 5}) { f.bed(a, 2, 8, "white", 'B'); f.put(a + 1, 2, 9, "e:cedar_drawer_cabinet", 'F'); f.put(a + 1, 3, 9, a == 3 ? "e:harbour_lamp" : "potted_blue_orchid"); }
        for (int h = 2; h <= 4; h++) f.put(7, h, 7, "e:linen_privacy_screen", 'R'); f.put(9, 2, 6, "e:cedar_counter", 'F'); f.put(10, 2, 6, "e:cedar_counter", 'F'); f.put(11, 2, 6, "e:cedar_counter", 'F'); f.put(10, 3, 6, "e:physicians_tray", 'F'); f.put(11, 3, 6, "e:sealed_jars", 'F');
        for (int a = 9; a <= 12; a++) { f.put(a, 2, 9, a % 2 == 0 ? "e:vessel_shelf" : "e:medicine_shelf", 'F'); f.put(a, 3, 9, "e:vessel_shelf", 'F'); } f.put(13, 2, 8, "brewing_stand"); f.put(13, 2, 7, "e:porcelain_washstand", 'L');
        f.put(1, 2, 2, "e:cedar_bench", 'R'); f.put(1, 2, 3, "e:cedar_bench", 'R'); f.put(13, 2, 2, "potted_azalea_bush"); for (int h = 2; h < 7; h++) f.put(13, h, 1, "ladder", 'L');
        for (int a : new int[] {2, 5, 8}) { f.bed(a, 7, 7, "light_blue", 'B'); f.put(a + 1, 7, 8, "e:folded_linen"); }
        f.sign(4, 4, -1, 'F', "", "CLINIC", "open to", "every crew"); f.put(10, 5, -1, "e:sign_vessels", 'L');
        place("clinic", f, 7, 10, 8); yard(-34, -98, -20, -98, 1);
    }
    private void school() {
        var f = lot("school", -17, -97, 2, 13, 11); Port.hall(f, 1, new Style(Port.OCHRE, Port.OCHRE, "indigo", "warped", Port.STEPS, Port.SHINGLE), "oak_planks", 2, false);
        for (int b : new int[] {3, 5}) for (int a : new int[] {2, 4, 8, 10}) { f.put(a, 2, b, "e:cedar_table"); f.put(a, 2, b - 1, "e:cedar_stool"); if ((a + b) % 3 == 0) f.put(a, 3, b, "e:model_boat", 'F'); }
        f.put(6, 2, 8, "e:charter_lectern", 'F'); for (int a : new int[] {4, 5, 7, 8}) f.put(a, 3, 9, "e:route_board", 'F'); f.put(6, 4, 9, "e:tide_clock", 'F'); for (int h = 2; h <= 4; h++) { f.put(1, h, 9, "bookshelf"); f.put(11, h, 9, "bookshelf"); }
        f.put(11, 2, 7, "e:ships_wheel", 'L'); f.sign(3, 4, -1, 'F', "SCHOOL", "bring a", "question", "");
        place("school", f, 6, 6, 7); yard(-17, -98, -5, -98, 3);
    }
    private void cisterns() {
        var f = lot("cistern", 30, -97, 2, 11, 11); Port.hall(f, 1, WORKS, "stone_bricks", 2, false);
        for (int a = 2; a <= 8; a++) for (int b = 5; b <= 8; b++) { boolean rim = a == 2 || a == 8 || b == 5 || b == 8; f.put(a, 2, b, rim ? Port.STONE : "water"); if (rim && (a + b) % 4 == 0) f.put(a, 3, b, "e:bronze_railing", b == 5 ? 'F' : b == 8 ? 'B' : a == 2 ? 'L' : 'R'); }
        f.put(1, 2, 1, "water_cauldron[level=3]"); f.put(9, 2, 1, "e:civic_noticeboard", 'L'); f.sign(3, 4, -1, 'F', "CISTERN", "You don't", "drink a", "contract"); f.put(1, 2, 3, "barrel[facing=up]");
        place("cistern", f, 5, 5, 3); yard(30, -98, 40, -98, 2);
    }

    // ---- Salt Quay ----

    private void saltQuay() {
        int[] at = {-55, -43, -31, 21, 33}; String[][] walls = {{Port.RED, Port.RED, "chalk"}, {Port.CHALK, Port.CHALK, "indigo"}, {Port.OCHRE, Port.OCHRE, "seaglass"}, {Port.CHALK, Port.INDIGO, "chalk"}, {Port.RED, Port.WORN, "seaglass"}};
        for (int i = 0; i < at.length; i++) {
            var s = new Style(walls[i][0], walls[i][1], walls[i][2], "dark_oak", i == 3 ? Port.GABLE : Port.STEPS, Port.SHINGLE); var f = lot("warehouse" + i, at[i], -8, 2, 11, 13); Port.warehouse(f, i % 2 == 0 ? 3 : 2, s, i);
            f.put(3, 5, -1, i % 2 == 0 ? "e:sign_berths" : "e:sign_ledger", 'L'); f.sign(8, 4, -1, 'F', "WAREHOUSE", String.valueOf(i + 1), i == 1 ? "ORDEL GRAIN" : i == 3 ? "JARS. GENTLY" : "", "");
            place("warehouse" + i, f, 5, 5, 4);
        }
        // The harbour master, under the clock that everybody quarrels with.
        var f = lot("berths", -19, -4, 2, 9, 9); Port.hall(f, 2, new Style(Port.CHALK, Port.SEA, "chalk", "warped", Port.GABLE, Port.TILE), "spruce_planks", 1, true);
        for (int a = 2; a <= 6; a++) f.put(a, 2, 5, "e:cedar_counter", 'F'); f.put(3, 3, 5, "e:stacked_books"); f.put(5, 3, 5, "e:ceramic_plate_stack"); f.put(4, 2, 5, "e:cedar_counter", 'F'); f.put(4, 3, 7, "e:route_board", 'F'); f.put(3, 3, 7, "e:route_board", 'F'); f.put(5, 3, 7, "e:tide_clock", 'F'); f.put(1, 2, 7, "e:cartographers_table", 'F'); f.put(7, 2, 1, "e:harbour_rope_coil"); f.put(1, 2, 1, "e:cedar_bench", 'R'); f.put(1, 2, 2, "e:cedar_bench", 'R');
        for (int h = 2; h < 7; h++) f.put(7, h, 7, "ladder", 'F'); f.put(4, 9, -1, "e:tide_clock", 'F'); f.put(4, 9, 0, Port.TAR); f.put(2, 7, 5, "e:writing_desk", 'F'); f.put(5, 7, 5, "e:ships_wheel", 'F'); f.sign(6, 4, -1, 'F', "BERTHS &", "MANIFESTS", "ferry to", "Ordel");
        f.put(2, 5, -1, "e:thessa_banner", 'F'); f.put(6, 5, -1, "e:thessa_banner", 'F'); place("berths", f, 4, 4, 6);
        var w = lot("weigh", 11, -4, 2, 9, 9); Port.hall(w, 1, new Style(Port.OCHRE, Port.OCHRE, "indigo", "dark_oak", Port.FLAT, Port.SHINGLE), "stone_bricks", 3, false);
        w.put(2, 2, 4, "e:freight_scale", 'F'); w.put(6, 2, 4, "e:freight_scale", 'F'); w.put(4, 2, 6, "e:cedar_counter", 'F'); w.put(4, 3, 6, "e:merchant_balance", 'F'); w.put(1, 2, 7, "e:salt_barrel"); w.put(2, 2, 7, "e:salt_barrel"); w.put(7, 2, 7, "e:cargo_stack", 'F'); w.put(6, 2, 7, "e:cargo_crate"); w.sign(7, 4, -1, 'F', "WEIGH HOUSE", "", "two scales", "one weight");
        place("weigh", w, 4, 4, 7);
        var h = lot("chandler", 45, -6, 2, 9, 11); Port.shell(h, 2, new Style(Port.STONE, Port.INDIGO, "chalk", "dark_oak", Port.SIDE, Port.SHINGLE), "spruce_planks", true, true);
        for (int a = 1; a <= 4; a++) h.put(a, 2, 6, "e:cedar_counter", 'F'); h.put(2, 3, 6, "e:harbour_lamp"); h.put(1, 2, 9, "e:rope_spool", 'F'); h.put(2, 2, 9, "e:rope_spool", 'F'); h.put(3, 2, 9, "e:anchor", 'F'); h.put(1, 3, 9, "e:draped_net", 'F'); h.put(1, 2, 1, "e:buoy"); h.put(1, 2, 2, "e:lobster_pot", 'R'); h.put(7, 2, 1, "e:ships_wheel", 'L'); h.put(7, 2, 2, "e:harbour_rope_coil"); h.put(4, 4, 4, Port.LAMP); h.put(2, 6, 2, "e:cedar_table"); h.bed(1, 6, 3, "cyan", 'F'); h.put(4, 6, 9, "e:cedar_wardrobe", 'F'); h.put(4, 8, 5, Port.LAMP);
        Port.awning(h, 1, 7, 4); h.sign(6, 3, -1, 'F', "CHANDLERY", "rope, lamps", "and one", "good anchor"); place("chandler", h, 4, 3, 8);
        // The market of the quay: stalls under striped sailcloth.
        String[][] goods = {{"e:fish_crate", "e:salt_barrel"}, {"e:garden_crate", "e:apple_crate"}, {"e:bread_crate", "e:ceramic_plate_stack"}, {"e:sail_bolts", "e:folded_linen"}, {"e:sealed_jars", "e:clay_amphora"}, {"e:fish_crate", "e:lobster_pot"}};
        for (int i = 0; i < goods.length; i++) stall("stall" + i, new int[] {-29, -23, -17, 13, 19, 25}[i], 8, goods[i], i);
        places.put("market", new Place("market", new int[] {0, 9}, new int[] {0, 7}));
        // The plaza: a compass in the paving, the articles of the harbour, and the map.
        for (int x = -3; x <= 3; x++) for (int z = -3; z <= 3; z++) { double r = Math.hypot(x, z); if (r < 3.6) c.set(x, 0, z, x == 0 && z == 0 ? "e:compass_stone" : r > 2.7 ? "waxed_exposed_cut_copper" : x == 0 || z == 0 ? "smooth_quartz" : "blue_terracotta"); }
        for (int[] p : new int[][] {{-8, 3}, {8, 3}, {-8, -7}, {8, -7}}) { c.set(p[0], 1, p[1], "e:harbour_stone"); c.set(p[0], 2, p[1], "e:bronze_pole"); c.set(p[0], 3, p[1], "e:bronze_pole"); c.set(p[0], 4, p[1], "e:harbour_lamp"); }
        c.set(-7, 1, 0, "e:route_board[facing=east]"); c.set(-7, 1, 1, "e:route_board[facing=east]"); c.set(7, 1, 0, "e:civic_noticeboard[facing=west]"); c.set(7, 1, 1, "e:civic_noticeboard[facing=west]");
        sign(-6, 1, 3, 10, "OPEN HARBOUR", "Exchange: up", "Inn, Guild: E", "Repairs: W"); sign(6, 1, 3, 6, "This quay", "belongs to", "nobody. That", "is the point");
        places.put("plaza", new Place("plaza", new int[] {0, 4}, new int[] {0, 2}));
        // Behind the warehouses, against the rock.
        for (int x = -56; x <= 57; x++) for (int z = -19; z <= -12; z++) { if (c.street(x, z)) continue; int k = Canvas.hash(x, z, 23), g = 0; c.set(x, g, z, k % 3 == 0 ? "gravel" : k % 3 == 1 ? "cobblestone" : "coarse_dirt"); if (z < -16 && k < 9) c.add(x, 1, z, new String[] {"e:cargo_crate", "e:cargo_crate", "e:cargo_stack[facing=south]", "barrel[facing=up]", "e:rope_spool[facing=east]", "e:lobster_pot[facing=south]", "e:salt_barrel", "e:harbour_rope_coil", "e:anchor[facing=south]"}[k]); if (z == -19 && k < 3) c.add(x, 2, z, "e:cargo_crate"); }
        for (int x0 : new int[] {-50, -28, 26, 46}) for (int x = x0; x < x0 + 6; x += 2) { c.set(x, 1, -14, "e:net_frame[facing=south]"); c.set(x + 1, 1, -14, "e:net_frame[facing=south]"); }
        places.put("nets", new Place("nets", new int[] {-47, -10}, new int[] {-47, -11}));
    }
    private void sign(int x, int y, int z, int turn, String... lines) { c.set(x, y, z, "spruce_sign[rotation=" + turn + "]"); c.signs.add(new Canvas.Sign(x, y, z, List.of(lines))); }
    /** Four posts, striped cloth, and a counter to the street on the south side. */
    private void stall(String id, int x, int z, String[] goods, int n) {
        int g = c.ground(x, z);
        for (int a = 0; a < 4; a++) for (int b = 0; b < 3; b++) {
            c.street(x + a, z + b, false); boolean post = (a == 0 || a == 3) && b != 1;
            for (int y = 1; y <= 2; y++) if (post) c.set(x + a, g + y, z + b, "oak_fence");
            c.set(x + a, g + 3, z + b, b == 1 ? "e:sailcloth" : "e:sailcloth_awning[facing=" + (b == 0 ? "north" : "south") + "]"); 
        }
        for (int a = 1; a <= 2; a++) { c.set(x + a, g + 1, z + 2, "e:cedar_counter[facing=south]"); String what = goods[a - 1]; c.set(x + a, g + 2, z + 2, what + (what.endsWith("crate") || what.endsWith("barrel") || what.endsWith("stack") || what.endsWith("linen") || what.endsWith("amphora") ? "" : "[facing=south]")); }
        c.set(x, g + 1, z + 1, n % 2 == 0 ? "e:fish_crate" : "e:cargo_crate"); c.set(x + 3, g + 1, z + 1, n % 3 == 0 ? "e:salt_barrel" : "e:wicker_basket" + (n % 3 == 5 ? "" : ""));
        places.put(id, new Place(id, new int[] {x + 1, z + 4}, new int[] {x + 1, z}));
    }

    // ---- the Exchange ----

    private void exchange() {
        int W = 45, D = 15, m = 22; var f = lot("exchange", -22, -40, 2, W, D); var s = PUBLIC;
        for (int a = 0; a < W; a++) for (int b = 0; b < D; b++) {
            boolean edge = a == 0 || a == W - 1 || b == D - 1, front = b == 0, post = a % 4 == 2; boolean pillar = (front || b == 4) && (post || a == 0 || a == W - 1);
            f.put(a, 0, b, Port.STONE); f.put(a, 1, b, b < 5 ? (a + b) % 2 == 0 ? "polished_andesite" : Port.STONE : (a / 2 + b / 2) % 2 == 0 ? "spruce_planks" : "dark_oak_planks");
            for (int h = 2; h <= 6; h++) {   // the arcade: pillars, round arches, and behind it the open hall
                boolean arch = (front || b == 4) && (h == 6 || h == 5 && (a % 4 == 1 || a % 4 == 3));
                f.put(a, h, b, edge && !(b > 0 && b < 4) || edge && h == 6 ? h == 2 ? Port.STONE : Port.wall(f, a, h, b, Port.CHALK, false) : pillar ? h == 2 ? Port.STONE : Port.CHALK : arch ? h == 6 ? Port.CHALK : "smooth_quartz_stairs[half=top,facing=" + Canvas.SIDE[f.side(a % 4 == 1 ? 'R' : 'L')] + "]" : "air");
            }
            f.put(a, 7, b, edge || front ? "waxed_exposed_cut_copper" : "spruce_planks");
            for (int h = 8; h <= 11; h++) f.put(a, h, b, edge || front ? h == 11 ? Port.CHALK : (front || b == D - 1 ? a : b) % 4 == 2 ? Port.CHALK : Port.wall(f, a, h, b, Port.INDIGO, false) : "air");
            if (front && a % 4 == 0 && a > 0 && a < W - 1) Port.window(f, a, 9, 0, 'F', "chalk", 2);
            if (b == D - 1 && a % 4 == 0 && a > 0 && a < W - 1) { Port.window(f, a, 9, b, 'B', "chalk", 1); Port.window(f, a, 4, b, 'B', "chalk", 1); }
            f.put(a, 12, b, edge || front ? Port.TAR : "spruce_planks");
        }
        Port.top(f, 13, s, Port.SIDE);
        // The clock tower stands in the middle of the front, with a bell under an open roof.
        for (int a = m - 3; a <= m + 3; a++) for (int b = -1; b <= 4; b++) { boolean e = a == m - 3 || a == m + 3 || b == -1 || b == 4, corner = (a == m - 3 || a == m + 3) && (b == -1 || b == 4); if (b == -1) for (int h = 0; h < 7; h++) if (corner) f.put(a, h, b, h < 3 ? Port.STONE : Port.CHALK);
            for (int h = 7; h <= 22; h++) { if (b == -1 && h == 7) { f.put(a, h, b, "waxed_exposed_cut_copper"); continue; } if (h < 12 && b >= 0) continue; f.put(a, h, b, e ? corner ? h % 3 == 0 ? Port.STONE : Port.CHALK : h == 12 || h == 18 ? "waxed_exposed_cut_copper" : Port.wall(f, a, h, b, Port.CHALK, false) : h == 12 || h == 18 ? "spruce_planks" : "air"); }
            for (int h = 23; h <= 25; h++) if (corner) f.put(a, h, b, "stripped_dark_oak_log"); else if (e && h == 23) f.put(a, h, b, "e:bronze_railing", b == -1 ? 'F' : b == 4 ? 'B' : a == m - 3 ? 'L' : 'R'); 
        }
        for (int i = 0; i < 4; i++) for (int a = m - 4 + i; a <= m + 4 - i; a++) for (int b = -2 + i; b <= 5 - i; b++) { boolean l = a == m - 4 + i, r = a == m + 4 - i, fr = b == -2 + i, bk = b == 5 - i; if (l || r || fr || bk) f.put(a, 26 + i, b, "e:indigo_tile_slope", fr ? 'B' : bk ? 'F' : l ? 'R' : 'L'); else if (i == 0) f.put(a, 26, b, Port.TAR); }
        for (int b = 1; b <= 2; b++) f.put(m, 30, b, "waxed_exposed_cut_copper"); f.put(m, 31, 1, "lightning_rod"); f.put(m, 25, 1, "bell[attachment=ceiling]"); f.put(m, 25, 2, Port.LAMP);
        for (int a = m - 1; a <= m + 1; a++) for (int h = 14; h <= 16; h++) f.put(a, h, -1, a == m && h == 15 ? "e:compass_stone" : "smooth_quartz"); f.put(m, 15, -2, "e:tide_clock", 'F'); f.put(m, 9, -1, "glass_pane"); f.put(m, 10, -1, "glass_pane"); f.put(m - 2, 9, -2, "e:thessa_banner", 'F'); f.put(m + 2, 9, -2, "e:thessa_banner", 'F');
        for (int a : new int[] {8, 16, 28, 36}) f.put(a, 6, -1, "e:thessa_banner", 'F');
        // Below: desks of the trade, the bank's rival boards, the public slate.
        for (int a = 6; a < W - 4; a += 8) if (Math.abs(a - m) > 3) { f.put(a, 2, 8, "e:cedar_counter", 'F'); f.put(a + 1, 2, 8, "e:cedar_counter", 'F'); f.put(a, 3, 8, a % 16 == 6 ? "e:merchant_balance" : "e:sealed_jars", 'F'); f.put(a + 1, 3, 8, "e:stacked_books"); f.put(a, 2, 10, "e:cedar_stool"); }
        for (int a = 3; a < W - 2; a += 4) { f.put(a, 6, 2, Port.LAMP); if (a % 8 == 3) f.put(a, 6, 9, Port.LAMP); }
        for (int a = m - 4; a <= m + 4; a++) f.put(a, 4, D - 2, a == m ? "e:tide_clock" : "e:route_board", 'F'); for (int a : new int[] {m - 6, m + 6}) f.put(a, 2, D - 2, "e:charter_lectern", 'F'); f.put(m, 2, D - 2, "e:ceremonial_display_case");
        for (int a : new int[] {5, 11, 33, 39}) { f.put(a, 2, D - 2, "e:sealed_bin", 'F'); f.put(a + 1, 2, D - 2, "e:cedar_drawer_cabinet", 'F'); f.put(a + 1, 3, D - 2, "bookshelf"); }
        for (int a : new int[] {9, 17, 27, 35}) f.put(a, 2, 1, "e:cedar_bench", 'B');
        f.sign(m - 5, 4, 4 - 1, 'F', "REPUBLIC", "EXCHANGE", "council", "upstairs"); f.put(m - 5, 4, 3, "air"); f.c.signs.removeLast(); f.sign(m - 4, 4, -1, 'F', "REPUBLIC", "EXCHANGE", "council", "upstairs"); f.sign(m + 4, 4, -1, 'F', "Read the", "small line.", "", ""); 
        f.sign(2, 4, D - 2, 'F', "OPEN HARBOUR", "ARTICLES", "no one owns", "the sea");
        // The stairs, and above them the council: a ring of equal seats, and the bench of the contracts.
        for (int i = 0; i < 6; i++) { int a = 42 - i; for (int h = 3 + i; h <= 7; h++) for (int b : new int[] {11, 12}) f.put(a, h, b, "air"); for (int b : new int[] {11, 12}) { f.put(a, 2 + i, b, "spruce_stairs", 'L'); if (i > 0) f.put(a, 1 + i, b, "spruce_slab[type=top]"); } }
        for (int a = 37; a <= 42; a++) f.put(a, 8, 10, "spruce_fence"); f.put(43, 8, 10, "spruce_fence");
        for (int i = 0; i < 7; i++) f.put(m - 6 + i * 2, 8, 10, "e:council_chair", 'F'); for (int a = m - 6; a <= m + 6; a++) if (a != m) f.put(a, 8, 8, "e:cedar_table"); f.put(m - 4, 9, 8, "e:stacked_books"); f.put(m + 4, 9, 8, "e:model_boat", 'F'); f.put(m - 1, 9, 8, "e:merchant_balance", 'F');
        for (int b = 2; b <= 5; b += 3) for (int a = m - 5; a <= m + 5; a += 2) f.put(a, 8, b, "e:cedar_bench", 'B');
        for (int a = 3; a <= 8; a++) f.put(a, 8, 6, "e:cedar_counter", 'R'); f.put(5, 9, 6, "e:merchant_balance", 'F'); f.put(3, 8, 9, "e:council_chair", 'F'); f.put(5, 8, 9, "e:council_chair", 'F'); f.put(7, 8, 9, "e:council_chair", 'F'); f.sign(5, 10, 13, 'F', "CONTRACT", "BENCH", "", "");
        for (int a = 8; a < 14; a++) for (int h = 8; h <= 10; h++) f.put(a + 2, h, 13, "bookshelf"); for (int a = 6; a < W - 3; a += 8) { f.put(a, 11, 6, Port.LAMP); }
        for (int a = 33; a <= 35; a++) f.put(a, 8, 3, "e:cedar_counter", 'F'); f.put(34, 9, 3, "e:stacked_books"); f.put(m, 10, 13, "e:thessa_banner", 'F');
        // Samples of what is for sale between the desks, and a way through on both sides.
        String[] wares = {"e:cargo_stack", "e:sail_bolts", "e:rope_spool", "e:vessel_shelf", "e:cargo_stack", "e:grain_sacks"}; int k = 0;
        for (int a = 3; a <= 41; a += 4) { if (Math.abs(a - m) < 5) continue; f.add(a, 2, 6, wares[k % wares.length], 'F'); f.add(a + 1, 2, 6, k % 2 == 0 ? "e:cargo_crate" : "e:salt_barrel"); f.add(a, 2, 11, k % 3 == 0 ? "e:sealed_jars" : k % 3 == 1 ? "e:freight_scale" : "e:cargo_stack", 'F'); k++; }
        for (int a = m - 3; a <= m + 3; a++) for (int b = 6; b <= 8; b++) f.add(a, 2, b, a == m - 3 || a == m + 3 || b != 7 ? "blue_carpet" : "white_carpet");
        // Upstairs, east of the ring: the drawing office of the harbour.
        for (int a = 30; a <= 34; a++) { f.add(a, 8, 9, "e:cedar_table"); if (a % 2 == 0) f.add(a, 8, 10, "e:council_chair", 'F'); } f.add(32, 9, 9, "e:model_boat", 'F'); f.add(30, 9, 9, "e:stacked_books"); f.add(34, 9, 9, "e:harbour_lamp");
        for (int a = 30; a <= 35; a++) { f.add(a, 8, 13, a % 2 == 0 ? "e:architects_drafting_table" : "e:cartographers_table", 'F'); f.add(a, 10, 13, "e:route_board", 'F'); } for (int b = 3; b <= 7; b += 2) { f.add(43, 8, b, "e:cedar_drawer_cabinet", 'L'); f.add(43, 9, b, "e:stacked_books"); f.add(43, 8, b + 1, "bookshelf"); f.add(1, 8, b, "bookshelf"); f.add(1, 9, b, "bookshelf"); f.add(1, 8, b + 1, "e:sealed_bin", 'R'); }
        for (int a = 28; a <= 40; a += 4) f.add(a, 8, 5, "e:cedar_bench", 'B'); for (int a = m - 6; a <= m + 6; a++) for (int b = 6; b <= 7; b++) f.add(a, 8, b, b == 6 ? "blue_carpet" : "light_gray_carpet");
        place("exchange", f, m, m, 7);
        int x0 = f.x0, z0 = f.z0;   // rooms of their own for those who work here
        for (Object[] p : new Object[][] {{"factor", 24, 5}, {"accounts", 34, 5}, {"registry", 7, 10}, {"contracts", 15, 10}}) places.put((String) p[0], new Place((String) p[0], places.get("exchange") == null ? new int[] {0, -24} : places.get("exchange").door(), new int[] {f.x((int) p[1], (int) p[2]), f.z((int) p[1], (int) p[2])}));
    }

    // ---- Glass Lane, and the shops across from it ----

    private void glassLane() {
        var a = lot("glassworks", -56, -38, 2, 10, 12); Port.hall(a, 2, new Style(Port.WORN, Port.WORN, "seaglass", "spruce", Port.STEPS, Port.SHINGLE), "bricks", 3, false);
        for (int i = 2; i <= 7; i++) { a.put(i, 2, 10, i % 2 == 0 ? "blast_furnace" : "bricks", 'F', i % 2 == 0); a.put(i, 3, 10, "bricks"); if (i > 2 && i < 7) a.put(i, 4, 10, "bricks"); } Port.chimney(a, 4, 10, 5, 19); Port.chimney(a, 5, 10, 5, 19);
        a.put(1, 2, 3, "glass"); a.put(1, 3, 3, "light_blue_stained_glass"); a.put(1, 2, 4, "orange_stained_glass"); a.put(1, 2, 6, "e:vessel_shelf", 'R'); a.put(1, 3, 6, "e:vessel_shelf", 'R'); a.put(1, 2, 7, "e:vessel_shelf", 'R'); a.put(8, 2, 4, "sand"); a.put(8, 2, 5, "sand"); a.put(8, 2, 6, "water_cauldron[level=3]"); a.put(4, 2, 6, "e:cedar_table"); a.put(5, 2, 6, "e:cedar_table"); a.put(4, 3, 6, "e:sealed_jars", 'F'); a.put(8, 2, 1, "e:cargo_crate");
        a.sign(8, 4, -1, 'F', "GLASS &", "VESSELS", "hot. Really", "hot."); a.put(2, 5, -1, "e:sign_vessels", 'L'); place("glassworks", a, 5, 5, 7);
        var b = lot("pottery", -43, -37, 2, 8, 11); Port.hall(b, 1, new Style(Port.OCHRE, Port.OCHRE, "indigo", "spruce", Port.FLAT, Port.SHINGLE), "bricks", 2, false);
        b.put(1, 2, 9, "furnace", 'F'); b.put(2, 2, 9, "furnace", 'F'); b.put(3, 2, 9, "bricks"); b.put(6, 2, 9, "clay"); b.put(6, 2, 8, "clay"); b.put(1, 2, 4, "e:cedar_counter", 'R'); b.put(1, 2, 5, "e:cedar_counter", 'R'); b.put(1, 3, 4, "e:clay_amphora"); b.put(1, 3, 5, "decorated_pot"); b.put(6, 2, 3, "decorated_pot"); b.put(6, 2, 4, "e:clay_amphora"); b.put(6, 2, 5, "stonecutter", 'L'); b.sign(6, 4, -1, 'F', "POTTERY", "jars that", "hold", ""); place("pottery", b, 4, 4, 6);
        var d = lot("lamps", -33, -36, 2, 7, 10); Port.shell(d, 2, new Style(Port.CHALK, Port.SEA, "chalk", "warped", Port.GABLE, Port.SHINGLE), "oak_planks", true, true);
        for (int i = 1; i <= 3; i++) { d.put(i, 2, 6, "e:cedar_counter", 'F'); d.put(i, 3, 6, i == 2 ? "e:tide_clock" : "e:harbour_lamp", 'F', i == 2); d.put(i, 2, 8, "e:vessel_shelf", 'F'); }  d.put(1, 2, 1, "e:bronze_brazier"); d.put(5, 2, 1, "e:harbour_lamp"); d.put(3, 4, 4, Port.LAMP); d.bed(1, 6, 2, "light_gray", 'F'); d.put(3, 6, 8, "e:writing_desk", 'F'); d.put(3, 8, 5, Port.LAMP); d.sign(5, 4, -1, 'F', "LAMPS &", "INSTRUMENTS", "", ""); place("lamps", d, 3, 3, 7);
        // The courts between the workshops are empty on purpose: fire can't jump over them.
        area(-46, -39, -44, -25, 1); area(-35, -39, -34, -25, 1);
        c.set(-45, 5, -34, Port.STONE); c.set(-45, 6, -34, "bell[attachment=floor,facing=south]"); sign(-45, 5, -32, 0, "12 AF", "The Empty", "Berth. Keep", "this court free"); for (int x : new int[] {-46, -44}) { c.set(x, 5, -37, "water_cauldron[level=3]"); c.set(x, 5, -38, "water_cauldron[level=3]"); }
        for (int x = -56; x <= -27; x++) for (int z = -44; z <= -39; z++) if (!c.street(x, z) && c.ground(x, z) == 4 && c.free(x, 5, z)) { int k = Canvas.hash(x, z, 17); c.set(x, 4, z, k % 2 == 0 ? "gravel" : "cobblestone"); if (z < -41 && k < 6) c.set(x, 5, z, new String[] {"sand", "e:cargo_crate", "clay", "bricks", "barrel[facing=up]", "coal_block"}[k]); }
        places.put("court", new Place("court", new int[] {-45, -28}, new int[] {-45, -29}));
    }
    private void arcade() {
        var f = lot("bank", 28, -38, 2, 11, 12); Port.hall(f, 1, new Style(Port.CHALK, Port.CHALK, "indigo", "dark_oak", Port.STEPS, Port.TILE), "polished_andesite", 2, false);
        for (int a = 1; a <= 9; a++) if (a != 8) { f.put(a, 2, 6, "e:cedar_counter", 'F'); if (a % 3 == 2) f.put(a, 3, 6, "e:merchant_balance", 'F'); else if (a % 3 == 0) f.put(a, 3, 6, "e:stacked_books"); } for (int a = 2; a <= 8; a++) f.put(a, 2, 10, a % 2 == 0 ? "e:sealed_bin" : "e:cedar_drawer_cabinet", 'F'); f.put(1, 2, 2, "e:cedar_bench", 'R'); f.put(9, 2, 2, "potted_azalea_bush"); f.put(5, 4, 10, "e:thessa_banner", 'F');
        f.sign(8, 4, -1, 'F', "", "BANK", "same coins", "as everywhere"); f.put(2, 5, -1, "e:sign_ledger", 'L'); place("bank", f, 5, 5, 8);
        var k = lot("smithy", 41, -37, 2, 9, 11); Port.hall(k, 1, new Style(Port.STONE, Port.STONE, "chalk", "spruce", Port.SIDE, Port.SHINGLE), "cobblestone", 3, false);
        k.put(2, 2, 9, "blast_furnace", 'F'); k.put(3, 2, 9, "lava_cauldron"); k.put(4, 2, 9, "furnace", 'F'); Port.chimney(k, 3, 9, 6, 13); k.put(4, 2, 5, "anvil", 'R'); k.put(1, 2, 5, "e:smith_tool_rack", 'R'); k.put(7, 2, 8, "e:anchor", 'L'); k.put(7, 2, 6, "smithing_table"); k.put(7, 2, 4, "e:anchor", 'L'); k.put(1, 2, 7, "water_cauldron[level=3]"); k.sign(7, 4, -1, 'F', "SMITHY", "chain, hooks", "anchors", ""); place("smithy", k, 4, 4, 7);
        var b = lot("books", 51, -36, 2, 7, 10); Port.shell(b, 2, new Style(Port.OCHRE, Port.WHITE, "indigo", "warped", Port.GABLE, Port.SHINGLE), "oak_planks", true, true);
        for (int a = 1; a <= 3; a++) { b.put(a, 2, 6, "e:cedar_counter", 'F'); for (int h = 2; h <= 4; h++) b.put(a, h, 8, "bookshelf"); } b.put(1, 3, 6, "e:stacked_books"); b.put(1, 2, 2, "e:cartographers_table", 'R'); b.put(5, 2, 1, "bookshelf"); b.put(5, 3, 1, "e:model_boat", 'F'); b.put(3, 4, 4, Port.LAMP); b.bed(1, 6, 2, "blue", 'F'); b.put(3, 6, 8, "e:architects_drafting_table", 'F'); b.put(3, 8, 5, Port.LAMP); b.sign(5, 4, -1, 'F', "CHARTS &", "BOOKS", "the edges are", "guesses"); place("books", b, 3, 3, 7);
        for (int x = 24; x <= 57; x++) for (int z = -44; z <= -37; z++) if (!c.street(x, z) && c.ground(x, z) == 4 && c.free(x, 5, z) && taken(x, z) == null) c.set(x, 4, z, Canvas.hash(x, z, 3) == 0 ? "gravel" : "grass_block");
        for (int[] p : new int[][] {{30, -42, 1}, {36, -41, 2}, {46, -41, 1}, {54, -41, 2}}) Port.tree(c, p[0], p[1], p[2]);
    }

    // ---- Foreign Row ----

    private void foreignRow() {
        var f = lot("inn", 62, -40, 2, 15, 14); Port.hall(f, 2, new Style(Port.RED, Port.WHITE, "seaglass", "warped", Port.SIDE, Port.SHINGLE), "spruce_planks", 2, true);
        for (int a = 9; a <= 12; a++) f.put(a, 2, 9, "e:cedar_counter", 'F'); f.put(10, 3, 9, "e:ceramic_plate_stack"); f.put(12, 3, 9, "e:ceramic_plate_stack"); for (int a = 9; a <= 13; a++) { f.put(a, 2, 12, "barrel[facing=" + Canvas.SIDE[f.side('F')] + "]"); if (a % 2 == 1) f.put(a, 3, 12, "barrel[facing=" + Canvas.SIDE[f.side('F')] + "]"); }
        for (int b : new int[] {3, 7}) { f.put(3, 2, b, "e:cedar_table"); f.put(4, 2, b, "e:cedar_table"); f.put(2, 2, b, "e:cedar_stool"); f.put(5, 2, b, "e:cedar_stool"); f.put(3, 3, b, b == 3 ? "e:ceramic_plate_stack" : "e:harbour_lamp"); } f.put(2, 2, 12, "campfire"); f.put(1, 2, 12, "bricks"); f.put(3, 2, 12, "bricks"); f.put(1, 2, 10, "e:ivory_settee", 'R'); f.put(4, 4, 12, "e:draped_net", 'F'); f.put(13, 2, 2, "e:route_board", 'L'); f.put(13, 2, 3, "e:route_board", 'L');
        for (int i = 0; i < 5; i++) { int b = 8 - i; for (int h = 3 + i; h <= 6; h++) f.put(13, h, b, "air"); f.put(13, 2 + i, b, "spruce_stairs", 'F'); if (i > 0) f.put(13, 1 + i, b, "spruce_slab[type=top]"); f.put(12, 7, b, "spruce_fence"); }
        for (int a : new int[] {1, 5, 9}) { f.bed(a, 7, 11, a == 5 ? "cyan" : "red", 'B'); f.put(a + 1, 7, 12, "e:cedar_drawer_cabinet", 'F'); f.put(a + 1, 8, 12, "e:harbour_lamp"); for (int h = 7; h <= 9; h++) for (int b = 9; b <= 12; b++) if (a > 1) f.put(a - 1, h, b, "e:linen_privacy_screen", 'R'); } for (int a : new int[] {2, 6}) f.bed(a, 7, 2, "white", 'F');
        f.sign(4, 4, -1, 'F', "THE LATE", "ARRIVAL", "room or stew", "or both"); f.put(11, 5, -1, "e:sign_roads", 'L'); place("inn", f, 7, 10, 11);
        var g = lot("guild", 79, -39, 2, 13, 13); Port.hall(g, 1, new Style(Port.STONE, Port.STONE, "indigo", "dark_oak", Port.STEPS, Port.TILE), "dark_oak_planks", 2, false);
        for (int a = 4; a <= 8; a++) g.put(a, 2, 8, "e:cedar_counter", 'F'); g.put(5, 3, 8, "e:stacked_books"); g.put(8, 3, 8, "e:ceramic_plate_stack"); for (int a = 2; a <= 10; a += 2) g.put(a, 3, 11, "e:civic_noticeboard", 'F'); g.put(1, 2, 3, "e:cartographers_table", 'R'); g.put(1, 2, 5, "e:bastion_weapon_display", 'R'); g.put(11, 2, 3, "e:cedar_table"); g.put(11, 2, 2, "e:cedar_stool"); g.put(11, 2, 4, "e:cedar_stool"); g.put(11, 2, 6, "target"); g.sign(3, 4, -1, 'F', "ADVENTURERS'", "GUILD", "safe work", "first"); place("guild", g, 6, 6, 10);
        var r = lot("brokers", 94, -37, 2, 11, 11); Port.hall(r, 1, new Style(Port.OCHRE, Port.OCHRE, "seaglass", "spruce", Port.GABLE, Port.SHINGLE), "spruce_planks", 3, false);
        r.put(2, 2, 6, "e:cedar_counter", 'F'); r.put(3, 2, 6, "e:cedar_counter", 'F'); r.put(3, 3, 6, "e:merchant_balance", 'F'); r.put(2, 2, 9, "e:cartographers_table", 'F'); r.put(3, 3, 9, "e:route_board", 'F'); r.put(4, 3, 9, "e:route_board", 'F'); for (int[] p : new int[][] {{8, 9}, {9, 9}, {9, 8}, {9, 6}}) r.put(p[0], 2, p[1], "e:cargo_stack", 'F'); r.put(8, 2, 7, "e:cargo_crate"); r.put(9, 2, 2, "hay_block"); r.sign(8, 4, -1, 'F', "FAR ROAD", "BROKERS", "carts inland", "words turned"); r.put(2, 5, -1, "e:sign_roads", 'L'); place("brokers", r, 5, 4, 8);
        // A yard for the carts, and a terrace from which one sees the ships.
        for (int x = 62; x <= 82; x++) for (int z = -20; z <= -10; z++) if (c.ground(x, z) == 4 && !c.street(x, z)) { if (x < 77 && z < -11 && (z > -19 || x > 65 && x < 70)) pave(x, z, (x + z) % 5 == 0 ? 0 : 1); }
        for (int x : new int[] {64, 69, 74}) { if (c.ground(x, -15) == 4) { c.set(x, 5, -15, "e:cedar_table"); c.set(x + 1, 5, -15, "e:cedar_stool"); c.set(x - 1, 5, -15, "e:cedar_stool"); c.street(x, -15, false); } }
        cart(97, -20, "e:cargo_crate"); cart(105, -34, "hay_block");
        places.put("terrace", new Place("terrace", new int[] {67, -18}, new int[] {67, -17}));
        for (int x = 62; x <= 108; x++) for (int z = -45; z <= -26; z++) if (!c.street(x, z) && taken(x, z) == null && c.ground(x, z) == 4 && c.free(x, 5, z)) { int k = Canvas.hash(x, z, 14); c.set(x, 4, z, "grass_block"); if (k < 5) c.set(x, 5, z, new String[] {"short_grass", "short_grass", "fern", "oxeye_daisy", "cornflower"}[k]); }
    }
    private void cart(int x, int z, String load) {
        int g = c.ground(x, z);
        for (int i = 0; i < 3; i++) for (int j = 0; j < 2; j++) { c.set(x + i, g + 1, z + j, i == 1 ? "stripped_dark_oak_log[axis=x]" : "spruce_slab[type=top]"); if (i < 2) c.set(x + i, g + 2, z + j, load); c.street(x + i, z + j, false); }
        for (int j : new int[] {-1, 2}) c.set(x, g + 1, z + j, "spruce_trapdoor[facing=" + (j < 0 ? "north" : "south") + ",open=true,half=bottom]"); c.set(x + 3, g + 1, z, "spruce_fence");
    }

    // ---- Long Reach ----

    private void longReach() {
        var f = lot("sailloft", -108, -7, 2, 15, 12); Port.hall(f, 2, new Style(Port.WORN, Port.INDIGO, "chalk", "spruce", Port.SIDE, Port.SHINGLE), "spruce_planks", 3, false);
        for (int a = 3; a <= 11; a++) for (int b = 5; b <= 8; b++) f.put(a, 1, b, a % 3 == 0 ? "e:sailcloth" : "spruce_planks"); for (int a : new int[] {3, 7, 11}) f.put(a, 2, 6, "e:sailmakers_bench", 'F'); for (int a = 1; a <= 5; a++) f.put(a, 2, 10, "e:sail_bolts", 'F'); f.put(13, 2, 10, "loom", 'F'); f.put(12, 2, 10, "loom", 'F'); for (int a = 3; a <= 11; a++) for (int h = 7; h <= 10; h++) if (h > 7 || a % 2 == 0) f.put(a, h, 9, "e:sailcloth"); f.put(1, 2, 2, "e:rope_spool", 'R'); f.put(13, 2, 2, "e:harbour_rope_coil"); f.put(13, 2, 4, "e:cedar_drawer_cabinet", 'L');
        f.sign(11, 4, -1, 'F', "SAIL LOFT", "mind the", "needles", ""); f.put(3, 5, -1, "e:sign_sails", 'L'); place("sailloft", f, 7, 7, 4);
        var y = lot("shipyard", -90, -7, 2, 13, 12); Port.hall(y, 1, new Style(Port.STONE, Port.SEA, "chalk", "spruce", Port.GABLE, Port.SHINGLE), "packed_mud", 5, false);
        y.put(2, 2, 6, "e:architects_drafting_table", 'F'); y.put(3, 2, 6, "e:cedar_table"); y.put(3, 3, 6, "e:model_boat", 'F'); y.put(1, 2, 10, "e:smith_tool_rack", 'F'); y.put(2, 2, 10, "e:smith_tool_rack", 'F'); y.put(3, 2, 10, "crafting_table"); y.put(4, 2, 10, "stonecutter", 'F'); for (int b = 3; b <= 9; b++) { y.beam(10, 2, b, "stripped_spruce_log", 'B'); y.beam(11, 2, b, "stripped_oak_log", 'B'); if (b > 4) y.beam(11, 3, b, "stripped_spruce_log", 'B'); } y.put(1, 2, 3, "e:ships_wheel", 'R'); y.sign(9, 4, -1, 'F', "SHIP REPAIR", "half a plank", "is a start", ""); place("shipyard", y, 6, 5, 8);
        var t = lot("cooper", -74, -6, 2, 9, 11); Port.shell(t, 2, new Style(Port.RED, Port.RED, "chalk", "spruce", Port.STEPS, Port.SHINGLE), "spruce_planks", true, true);
        for (int a = 1; a <= 3; a++) { t.put(a, 2, 9, "barrel[facing=up]"); t.put(a, 3, 9, "barrel[facing=up]"); t.put(a, 2, 6, "e:cedar_counter", 'F'); } t.put(1, 2, 1, "e:salt_barrel"); t.put(1, 2, 2, "barrel[facing=up]"); t.put(7, 2, 1, "e:rope_spool", 'L'); t.put(4, 4, 4, Port.LAMP); t.bed(1, 6, 2, "red", 'F'); t.put(4, 6, 9, "e:cedar_wardrobe", 'F'); t.put(4, 8, 5, Port.LAMP); t.sign(6, 4, -1, 'F', "COOPER", "barrels that", "don't leak", "much"); place("cooper", t, 4, 2, 8);
        // The rope walk: long, low and open to the south, with a rope being laid from end to end.
        var r = lot("ropewalk", -107, -18, 0, 39, 6); for (int a = 0; a < 39; a++) for (int b = 0; b < 6; b++) { boolean end = a == 0 || a == 38, side = b == 0 || b == 5; r.put(a, 0, b, Port.STONE); r.put(a, 1, b, "spruce_planks"); for (int h = 2; h <= 4; h++) r.put(a, h, b, side && a % 4 == 2 || end && side ? "stripped_dark_oak_log" : b == 0 && h == 2 || end ? Port.SEA : "air"); r.put(a, 5, b, side || end ? Port.TAR : "air"); }
        for (int a = 0; a < 39; a++) for (int b = -1; b <= 6; b++) { int up = Math.min(b + 1, 6 - b); r.put(a, 5 + up, b, "e:silver_shingle_slope", b < 3 ? 'B' : 'F'); if ((a == 0 || a == 38) && b >= 0 && b <= 5) for (int h = 5; h < 5 + up; h++) r.put(a, h, b, Port.SEA); }
        for (int a = 4; a <= 34; a++) r.put(a, 3, 3, a % 10 == 4 ? "e:rope_spool" : "e:harbour_rope_coil", 'R', a % 10 == 4); for (int a = 4; a <= 34; a++) r.put(a, 3, 3, "air"); for (int a = 3; a <= 35; a += 8) { r.put(a, 2, 3, "e:rope_spool", 'R'); r.put(a, 4, 3, Port.LAMP); } for (int a = 4; a < 35; a++) if (a % 8 != 3) r.put(a, 2, 3, a % 4 == 1 ? "oak_fence" : "tripwire"); r.put(2, 2, 4, "e:harbour_rope_coil"); r.put(36, 2, 4, "e:harbour_rope_coil");
        for (int h = 2; h <= 3; h++) r.put(19, h, 0, "air"); r.sign(14, 4, -1, 'F', "ROPE WALK", "forty paces", "no stopping", ""); place("ropewalk", r, 19, 19, 1);
        // Two slips: a new ship in its ribs, and an old one that gets a new plank.
        for (int[] p : new int[][] {{-104, -92}, {-84, -73}}) for (int x = p[0]; x <= p[1]; x++) for (int z = 10; z <= 40; z++) { int g = c.ground(x, z); if (z % 3 == 0) c.set(x, Math.max(g, g), z, "stripped_dark_oak_log[axis=x]"); else if (g > WATER) c.set(x, g, z, x == p[0] || x == p[1] ? Port.STONE : "gravel"); }
        Port.ship(c, -98, 11, 24, 4, 6, Port.INDIGO, 2, true); Port.ship(c, -78, 12, 19, 3, 5, "e:quay_red_brick".isEmpty() ? "" : Port.SEA, 1, false);
        for (int z = 15; z <= 26; z += 5) for (int x : new int[] {-83, -73}) for (int y0 = c.ground(x, z) + 1; y0 <= 5; y0++) c.set(x, y0, z, "oak_fence");
        for (int x = -90; x <= -86; x++) for (int z = 11; z <= 21; z++) if (c.ground(x, z) == 0) { int k = Canvas.hash(x / 2, z / 3, 4); pave(x, z, 2); if (x > -90 && z % 4 != 3 && k < 3) { c.street(x, z, false); c.set(x, 1, z, k == 0 ? "spruce_log[axis=z]" : k == 1 ? "oak_log[axis=z]" : "stripped_spruce_log[axis=z]"); if (k == 0) c.set(x, 2, z, "spruce_log[axis=z]"); } }
        crane(-68, 13, 3); c.set(-70, 1, 11, "e:sailmakers_bench[facing=south]"); c.set(-109, 1, 7, "e:anchor[facing=east]"); c.set(-66, 1, 12, "e:anchor[facing=north]");
        // The fishers' cottages, low and all different, each with a boat or a net before the door.
        int n = 0; for (int x : new int[] {-109, -100, -91, -82, -73}) {
            int k = count++; var h = lot("cottage " + k, x, -34, 2, 7, 9); var s = new Style(new String[] {Port.CHALK, Port.WORN, Port.STONE, Port.CHALK, Port.OCHRE}[n], new String[] {Port.CHALK, Port.INDIGO, Port.SEA, Port.WHITE, Port.OCHRE}[n], n % 2 == 0 ? "indigo" : "seaglass", n % 2 == 0 ? "warped" : "spruce", n % 2 == 0 ? Port.SIDE : Port.GABLE, Port.SHINGLE);
            int up = n == 1 || n == 4 ? 2 : 1; Port.shell(h, up, s, "spruce_planks", true, true); String id = "home" + homes.size(); homes.add(id); Port.home(h, up, s, k); place(id, h, 3, 3, 4);
            c.add(x + 5, 1, -25, "e:net_frame[facing=south]"); c.add(x + 6, 1, -25, "e:lobster_pot[facing=south]"); c.add(x + 1, 1, -25, n % 2 == 0 ? "e:buoy" : "e:salt_barrel"); n++;
        }
        places.put("slips", new Place("slips", new int[] {-88, 8}, new int[] {-88, 9}));
    }
    /** A harbour crane: a post, an arm over the water, and a load. */
    private void crane(int x, int z, int way) {
        int g = c.ground(x, z);
        for (int dx = -1; dx <= 1; dx++) for (int dz = -1; dz <= 1; dz++) { c.set(x + dx, g + 1, z + dz, dx == 0 && dz == 0 ? "stripped_dark_oak_log" : "dark_oak_slab[type=bottom]"); c.street(x + dx, z + dz, false); }
        for (int y = 2; y <= 9; y++) c.set(x, g + y, z, "stripped_dark_oak_log");
        int dx = Canvas.DX[way], dz = Canvas.DZ[way]; String axis = dx != 0 ? "x" : "z";
        for (int i = -2; i <= 6; i++) c.set(x + dx * i, g + 10, z + dz * i, i == 6 ? "e:hoist_beam[facing=" + Canvas.SIDE[way] + "]" : "stripped_dark_oak_log[axis=" + axis + "]");
        c.set(x - dx * 2, g + 9, z - dz * 2, Port.STONE); for (int i = 1; i <= 2; i++) c.set(x + dx * i, g + 7 + i, z + dz * i, "stripped_dark_oak_log[axis=" + axis + "]");
        for (int y = 9; y >= 6; y--) c.set(x + dx * 6, g + y, z + dz * 6, "e:hoist_rope"); c.set(x + dx * 6, g + 5, z + dz * 6, "e:hoisted_net"); c.set(x + 1, g + 2, z + 1, "e:ships_wheel[facing=" + Canvas.SIDE[(way + 1) % 4] + "]");
    }

    // ---- Breakwater Rise ----

    private void rise() {
        var f = lot("highstore", 68, 1, 1, 17, 14); Port.hall(f, 2, new Style(Port.WORN, Port.CHALK, "indigo", "dark_oak", Port.SIDE, Port.TILE), "stone_bricks", 3, true);
        for (int b = 3; b <= 12; b++) for (int a = 1; a <= 15; a++) if (b != 6 && b != 9 && Math.abs(a - 8) > 1 && (a % 7 != 5) && b != 3) { f.put(a, 2, b, "e:sealed_bin", 'F'); if (f.hash(a, b, 3) == 0) f.put(a, 3, b, "e:sealed_bin", 'F'); else if (f.hash(a, b, 5) == 1) f.put(a, 3, b, "e:grain_sacks", 'F'); }
        for (int a = 2; a <= 14; a += 2) f.put(a, 7, 8, "e:grain_sacks", 'F'); for (int h = 2; h < 7; h++) f.put(15, h, 1, "ladder", 'L'); f.put(1, 2, 1, "e:route_board", 'R'); f.put(1, 2, 2, "e:freight_scale", 'R'); f.put(5, 2, 3, "e:charter_lectern", 'F'); f.sign(4, 4, -1, 'F', "PUBLIC", "RESERVE", "counted in", "the open"); f.sign(12, 4, -1, 'F', "THE HIGH", "STORE", "30 AF", ""); f.put(8, 7, -1, "e:thessa_banner", 'F'); Port.hoist(f, 8, 11, 2, 2, "e:hoisted_net"); place("highstore", f, 8, 8, 4);
        var w = lot("watch", 90, -2, 3, 11, 10); Port.hall(w, 1, new Style(Port.CHALK, Port.CHALK, "indigo", "dark_oak", Port.FLAT, Port.SHINGLE), "stone_bricks", 2, false);
        w.put(1, 2, 8, "e:bastion_weapon_display", 'F'); w.put(2, 2, 8, "e:harbour_rope_coil"); w.put(3, 2, 8, "e:harbour_rope_coil"); w.put(5, 3, 8, "e:route_board", 'F'); w.put(6, 3, 8, "e:tide_clock", 'F'); w.bed(8, 2, 6, "blue", 'B'); w.bed(9, 2, 6, "blue", 'B'); w.put(4, 2, 5, "e:cedar_table"); w.put(5, 2, 5, "e:cedar_table"); w.put(4, 3, 5, "e:harbour_lamp"); w.put(9, 2, 1, "bell"); w.put(1, 2, 2, "e:cedar_bench", 'R'); w.sign(3, 4, -1, 'F', "SIGNAL WATCH", "hear the bell", "find high", "ground"); w.put(8, 5, -1, "e:thessa_banner", 'F'); place("watch", w, 5, 5, 6);
        var h = lot("wards", 90, 12, 3, 11, 10); Port.hall(h, 1, new Style(Port.STONE, Port.INDIGO, "chalk", "warped", Port.SIDE, Port.SHINGLE), "polished_andesite", 2, false);
        h.put(5, 2, 5, "e:cedar_table"); h.put(4, 2, 5, "e:cedar_table"); h.put(5, 3, 5, "e:model_boat", 'F'); h.put(1, 2, 8, "e:architects_drafting_table", 'F'); h.put(2, 2, 8, "e:cedar_drawer_cabinet", 'F'); h.put(8, 2, 8, "amethyst_block"); h.put(8, 3, 8, "amethyst_cluster[facing=up]"); h.put(9, 2, 8, "bookshelf"); h.put(9, 3, 8, "bookshelf"); h.put(1, 2, 3, "e:ceremonial_display_case"); h.put(9, 2, 3, "enchanting_table"); h.sign(3, 4, -1, 'F', "HARBOURWARD", "FELLOWSHIP", "show me the", "inspection"); h.put(8, 5, -1, "e:sign_wards", 'L'); place("wards", h, 5, 5, 7);
        light(86, 47);
        // Kora's garden of winds: vanes, a rain barrel and a bench with the whole sea before it.
        for (int[] p : new int[][] {{94, 33}, {99, 35}, {96, 43}}) { c.set(p[0], 13, p[1], "e:bronze_pole"); c.set(p[0], 14, p[1], "e:bronze_pole"); c.set(p[0], 15, p[1], "e:bronze_pole"); c.set(p[0], 16, p[1], "e:signal_flags[facing=" + (p[0] % 2 == 0 ? "north" : "east") + "]"); }
        c.set(97, 13, 38, "e:route_board[facing=west]"); c.set(97, 13, 37, "e:tide_clock[facing=west]"); c.street(97, 38, false); c.street(97, 37, false); c.set(94, 13, 41, "water_cauldron[level=2]"); c.set(92, 13, 41, "e:cedar_bench[facing=north]"); c.set(91, 13, 41, "e:cedar_bench[facing=north]");
        places.put("weather", new Place("weather", new int[] {94, 38}, new int[] {95, 38}));
        c.set(88, 13, 25, "e:memorial_plinth"); c.set(88, 14, 25, "e:anchor[facing=west]"); sign(88, 13, 26, 4, "For those the", "sea kept", "and those who", "went after them"); c.street(88, 25, false);
    }
    /** The light: chalk with indigo bands, a gallery of brass, and a lamp that is seen far out. */
    private void light(int x, int z) {
        int g = 12;
        for (int dx = -5; dx <= 5; dx++) for (int dz = -5; dz <= 5; dz++) { double r = Math.hypot(dx, dz); c.ground(x + dx, z + dz, r < 5.3 ? g : c.ground(x + dx, z + dz));
            for (int y = 0; y <= 27; y++) {
                double out = y <= 2 ? 4.4 : 3.6 - y * .025, in = out - 1.05; int h = g + y;
                if (y > 23) out = 2.5;
                if (r <= out && y <= 23) c.set(x + dx, h, z + dz, r > in ? y <= 2 ? Port.STONE : (y / 5) % 2 == 1 ? Port.INDIGO : Port.CHALK : y == 0 || y == 23 ? "spruce_planks" : "air");
                else if (y == 23 && r <= 4.6) c.set(x + dx, h, z + dz, "waxed_exposed_cut_copper"); else if (y == 24 && r <= 4.6 && r > 3.6) c.set(x + dx, h, z + dz, "e:bronze_railing[facing=" + Canvas.SIDE[Math.abs(dx) > Math.abs(dz) ? dx > 0 ? 1 : 3 : dz > 0 ? 2 : 0] + "]");
                if (y > 23 && y < 27 && r <= 2.5) c.set(x + dx, h, z + dz, r > 1.6 ? "glass" : r < .5 ? y == 24 ? Port.STONE : "ochre_froglight" : "air");
                if (y == 27 && r <= 3.2) c.set(x + dx, h, z + dz, r < 2.2 ? "waxed_exposed_cut_copper" : "waxed_exposed_cut_copper_slab[type=bottom]");
            }
        }
        c.set(x, g + 28, z, "waxed_exposed_cut_copper_slab[type=bottom]"); c.set(x, g + 29, z, "lightning_rod");
        for (int y = 1; y <= 2; y++) c.set(x + 3, g + y, z, Port.STONE); for (int y = 1; y <= 24; y++) c.set(x + 2, g + y, z, "ladder[facing=west]"); c.set(x + 2, g + 23, z, "ladder[facing=west]"); c.set(x + 3, g + 23, z, Port.STONE); c.set(x + 2, g + 24, z, "air"); 
        for (int zz = z - 5; zz <= z - 3; zz++) for (int y = 1; y <= 2; y++) c.set(x, g + y, zz, "air"); for (int y = 1; y <= 2; y++) c.set(x, g + y, z - 4, "dark_oak_door[facing=south,half=" + (y == 1 ? "lower" : "upper") + "]"); c.set(x, g, z - 4, Port.STONE);
        c.set(x - 1, g + 1, z + 1, "e:cedar_table"); c.set(x - 1, g + 2, z + 1, "e:harbour_lamp"); c.set(x, g + 1, z + 2, "barrel[facing=up]"); c.set(x - 1, g + 4, z - 4, "e:wall_harbour_lamp[facing=north]");
        for (int zz = z - 6; zz <= z - 5; zz++) for (int dx = -1; dx <= 1; dx++) pave(x + dx, zz, 1);
        c.set(x, g + 24, z - 3, "air"); places.put("light", new Place("light", new int[] {x, z - 6}, new int[] {x, z - 1}));
        for (int y = 5; y <= 20; y += 5) { c.set(x, g + y, z + 3, "glass_pane"); c.set(x - 3, g + y + 2, z, "glass_pane"); }
    }

    // ---- Wind Gardens ----

    private void windGardens() {
        // Drying frames and beds of salt-hard greens, stepping down behind the last row.
        for (int side : new int[] {-1, 1}) for (int i = 0; i < 3; i++) {
            int x0 = side < 0 ? -40 + i * 13 : 4 + i * 13, z0 = -110, z1 = -102;
            for (int x = x0; x < x0 + 11; x++) for (int z = z0; z <= z1; z++) {
                int g = c.ground(x, z); if (c.street(x, z)) continue; boolean rim = x == x0 || x == x0 + 10;
                c.set(x, g, z, "grass_block");
                if (rim) c.add(x, g + 1, z, Canvas.hash(x, z, 3) == 0 ? "e:trimmed_hedge" : "short_grass");
                else if ((z - z0) % 4 == 1 && i % 2 == 0) { c.set(x, g + 1, z, "e:net_frame[facing=north]"); }
                else if (i % 2 == 1 && (x - x0) % 3 != 0) { c.set(x, g, z, "farmland[moisture=7]"); c.set(x, g + 1, z, new String[] {"carrots[age=7]", "beetroots[age=3]", "potatoes[age=7]"}[(x - x0) / 4]); if ((x - x0) % 3 == 1 && (z - z0) % 5 == 2) { c.set(x, g + 1, z, "air"); c.set(x, g, z, "water"); c.set(x, g - 1, z, "clay"); if (c.ground(x, z + 1) < g || c.ground(x, z - 1) < g || c.ground(x - 1, z) < g || c.ground(x + 1, z) < g) c.set(x, g, z, "clay"); } }
                else if (Canvas.hash(x, z, 5) < 2) c.add(x, g + 1, z, new String[] {"e:lavender", "oxeye_daisy", "short_grass", "e:white_jasmine"}[Canvas.hash(x, z, 4)]);
            }
            fields.add(new int[] {x0 + 5, -101}); greens.add(new int[] {x0 + 5, -100});
        }
        places.put("gardens", new Place("gardens", new int[] {0, -101}, new int[] {0, -103}));
        greens.add(new int[] {0, 9}); greens.add(new int[] {67, -17}); greens.add(new int[] {86, 20}); greens.add(new int[] {86, 34}); greens.add(new int[] {-45, -28});
    }

    // ---- piers, ships, lamps ----

    private void harbour() {
        for (int[] p : new int[][] {{-41, 56}, {-9, 62}, {25, 52}}) {   // three piers on piles
            for (int z = EDGE + 1; z <= p[1]; z++) for (int x = p[0]; x <= p[0] + 4; x++) {
                boolean rim = x == p[0] || x == p[0] + 4; c.set(x, 0, z, rim ? Port.TAR : Canvas.hash(x, z / 3, 5) == 0 ? "stripped_spruce_log[axis=z]" : "spruce_planks"); c.ground(x, z, 0); c.street(x, z, true); c.set(x, -1, z, "air");
                if (rim && z % 5 == 2) { for (int y = BED; y < 0; y++) c.set(x, y, z, "dark_oak_log"); if (z % 10 == 7) { c.set(x, 1, z, "e:mooring_post"); c.street(x, z, false); } }
                if (rim && z % 10 == 2 && z > EDGE + 3) { c.set(x, 1, z, "dark_oak_fence"); c.set(x, 2, z, "e:harbour_lamp"); c.street(x, z, false); }
            }
            c.set(p[0] + 1, 1, p[1], "e:cargo_stack[facing=south]"); c.set(p[0] + 3, 1, p[1] - 1, "e:salt_barrel"); c.set(p[0] + 3, 1, p[1], "e:rope_spool[facing=east]"); for (int x = p[0] + 1; x <= p[0] + 3; x++) c.street(x, p[1], false); c.street(p[0] + 3, p[1] - 1, false);
        }
        Port.ship(c, 3, 27, 36, 5, 1, Port.INDIGO, 2, false); Port.ship(c, -29, 26, 25, 4, 1, Port.SEA, 1, false); Port.ship(c, 37, 28, 22, 3, 0, Port.OCHRE, 1, false);
        for (int[] g : new int[][] {{-4, 40, 1}, {-36, 36, 1}, {30, 38, 0}}) for (int i = 0; i < (g[0] == -4 ? 3 : g[0] == 30 ? 4 : 4); i++) { int x = g[0] + i; for (int dz = 0; dz < 2; dz++) if (c.free(x, 1, g[1] + dz) || c.get(x, 1, g[1] + dz).contains("mooring") || c.get(x, 1, g[1] + dz).contains("fence")) c.set(x, g[2], g[1] + dz, g[2] == 1 ? "spruce_slab[type=bottom]" : "spruce_planks"); }
        for (int[] b : new int[][] {{-52, 26}, {-47, 40}, {-20, 24}, {14, 25}, {19, 40}, {46, 26}, {48, 38}, {51, 50}}) Port.rowboat(c, b[0], b[1], WATER, b[0] % 2 == 0 ? "spruce" : "mangrove");
        for (int[] b : new int[][] {{-50, 66}, {-36, 78}, {-45, 88}, {20, 70}, {-14, 74}}) { c.set(b[0], WATER + 1, b[1], "e:buoy"); }
        // The edge of the quay: posts to moor at, ladders into the water, and things that wait for a ship.
        for (int x = -56; x <= 54; x++) {
            if (c.street(x, EDGE + 1)) continue; c.set(x, 0, EDGE, Port.TAR.isEmpty() ? "" : Canvas.hash(x, 0, 3) == 0 ? Port.WEEDY : Port.STONE);
            if (Math.floorMod(x, 8) == 3) { c.set(x, 1, EDGE, "e:mooring_post"); c.street(x, EDGE, false); } if (Math.floorMod(x, 16) == 7) for (int y = WATER; y <= 0; y++) c.set(x, y, EDGE + 1, y == WATER ? "ladder[facing=south,waterlogged=true]" : "ladder[facing=south]");
        }
        crane(-24, 17, 2); crane(20, 17, 2); crane(45, 17, 2);
        // The small light at the end of the breakwater, and a wall against the waves on its outer side.
        for (int y = 1; y <= 7; y++) for (int dx = -1; dx <= 1; dx++) for (int dz = -1; dz <= 1; dz++) c.set(-29 + dx, y, 93 + dz, y > 5 ? dx == 0 && dz == 0 ? y == 6 ? "ochre_froglight" : "air" : y == 6 && dx * dz != 0 ? "e:bronze_pole" : "air" : y == 5 ? "waxed_exposed_cut_copper" : y == 1 ? Port.STONE : y == 3 ? Port.RED : Port.CHALK);
        for (int dx = -1; dx <= 1; dx++) for (int dz = -1; dz <= 1; dz++) { c.set(-29 + dx, 7, 93 + dz, "waxed_exposed_cut_copper_slab[type=bottom]"); c.street(-29 + dx, 93 + dz, false); }
        for (int x = MIN; x <= MAX; x++) for (int z = 67; z <= MAX; z++) if (c.street(x, z) && !c.street(x, z + 1) && c.ground(x, z) == 0 && Math.abs(x + 29) > 2 && x < 55) c.add(x, 1, z, "e:harbour_parapet[facing=south]");
        for (int x = MIN; x <= MAX; x++) for (int z = 67; z <= MAX; z++) if (c.get(x, 1, z).contains("harbour_parapet")) c.street(x, z, false);
        for (int[] p : new int[][] {{57, 72}, {36, 85}, {12, 91}, {-10, 90}}) for (int dz = -4; dz <= 4; dz++) if (c.street(p[0], p[1] + dz)) { Port.lamp(c, p[0], p[1] + dz); c.street(p[0], p[1] + dz, false); break; }
        places.put("breakwater", new Place("breakwater", new int[] {58, 64}, new int[] {58, 65}));
        for (int[] p : new int[][] {{61, 34}, {61, 44}, {61, 54}}) { c.add(p[0], 1, p[1], "e:lobster_pot[facing=west]"); c.add(p[0], 1, p[1] + 1, "e:lobster_pot[facing=west]"); c.add(p[0], 2, p[1], "e:buoy"); c.add(p[0], 1, p[1] + 3, "e:net_frame[facing=west]"); c.add(p[0], 1, p[1] + 4, "e:net_frame[facing=west]"); for (int i = 0; i < 5; i++) c.street(p[0], p[1] + i, false); }
    }
    private void lamp(int x, int z) { if (!c.in(x, z) || wet(x, z) || !c.free(x, c.ground(x, z) + 1, z) || c.get(x, c.ground(x, z), z).isEmpty() || c.get(x, c.ground(x, z) + 1, z).contains("steps")) return; Port.lamp(c, x, z); c.street(x, z, false); }
    private void streetFurniture() {
        for (int x = -52; x <= 52; x += 13) { lamp(x, 19); lamp(x + 5, 5); }
        for (int x = -50; x <= 54; x += 12) for (int z : new int[] {-46, -64, -82}) lamp(x + (z == -64 ? 5 : 0), z);
        for (int x = -106; x <= 108; x += 13) if (Math.abs(x) > 7) lamp(x, -21); for (int x = -100; x <= -66; x += 11) lamp(x, 9);
        for (int z = 24; z <= 64; z += 10) lamp(55, z); for (int z = -8; z <= 36; z += 11) { lamp(84, z); lamp(87, z + 5); }
        for (int x : new int[] {-54, -38, -14, 9, 30, 49}) lamp(x, -9);
        // Freight on the quay, always with room to walk round it.
        for (int[] p : new int[][] {{-50, 15}, {-45, 13}, {-36, 16}, {-14, 15}, {12, 16}, {31, 14}, {38, 16}, {51, 13}, {-55, 11}, {58, 24}}) for (int dx = 0; dx < 3; dx++) for (int dz = 0; dz < 2; dz++) {
            int x = p[0] + dx, z = p[1] + dz, k = Canvas.hash(x, z, 9); if (!c.free(x, 1, z) || k > 6) continue; c.street(x, z, false);
            c.set(x, 1, z, new String[] {"e:cargo_crate", "e:cargo_crate", "e:cargo_stack[facing=south]", "e:salt_barrel", "e:rope_spool[facing=east]", "e:grain_sacks[facing=south]", "e:cargo_crate"}[k]); if (k < 2) c.set(x, 2, z, k == 0 ? "e:cargo_crate" : "e:harbour_rope_coil");
        }
        // Flags across the quay on feast days, which is every day somebody remembers.
        for (int x : new int[] {-42, 40}) for (int z = 5; z <= 18; z++) if (z > 5 && z < 18) c.add(x, 7, z, "e:signal_flags[facing=east]"); else for (int y = 1; y <= 7; y++) { c.set(x, y, z, "stripped_spruce_log"); c.street(x, z, false); }
        for (int[] p : new int[][] {{-9, 6}, {9, 6}, {55, 14}, {-9, -24}, {24, -47}, {-45, -65}, {40, -83}, {80, -22}, {86, 4}, {86, 38}, {-64, -10}, {-88, 7}, {58, 50}}) posts.add(p);
    }

    // ---- last ----

    private void trees() {
        for (int x = MIN + 4; x < MAX - 3; x += 7) for (int z = MIN + 4; z <= 54; z += 7) {
            int px = x + Canvas.hash(x, z, 6) - 3, pz = z + Canvas.hash(z, x, 6) - 3; boolean hill = (px < -60 || px > 61) && pz < -46, rise = px > 63 && pz > -18 && c.ground(px, pz) == 12, west = px < -58 && pz < -36;
            if (!(hill || rise || west) || taken(px, pz) != null || Canvas.hash(px, pz, 10) < (rise ? 5 : 2)) continue;
            boolean near = false; for (int dx = -2; dx <= 2; dx++) for (int dz = -2; dz <= 2; dz++) near |= c.street(px + dx, pz + dz) || taken(px + dx, pz + dz) != null; if (near) continue;
            c.set(px, c.ground(px, pz), pz, "grass_block"); Port.tree(c, px, pz, Canvas.hash(px, pz, 7) < 4 ? 0 : 1 + Canvas.hash(px, pz, 2));
        }
    }
    /** The skin of everything that nobody has covered yet: grass, rock, sand, and the walls that hold the terraces. */
    private void last() {
        for (int x = MIN; x <= MAX; x++) for (int z = MIN; z <= MAX; z++) {
            int g = c.ground(x, z), low = g; boolean city = x >= -58 && x <= 62 && z >= -99 && z <= 66 || c.street(x, z);
            for (int i = 0; i < 4; i++) if (c.in(x + Canvas.DX[i], z + Canvas.DZ[i])) low = Math.min(low, c.ground(x + Canvas.DX[i], z + Canvas.DZ[i]));
            boolean pier = z > EDGE && x < 53 && z < 64 && c.street(x, z);
            if (pier) continue;
            if (wet(x, z)) { if (city && x < 53 && x > -57 && z < 60) continue; }
            boolean steep = g - low >= 2;
            if (c.get(x, g, z).isEmpty()) {
                int k = Canvas.hash(x, z, 12); boolean beach = x < -57 && z > 9 && g <= 1;
                c.set(x, g, z, steep ? city && x < 62 ? Port.STONE : rock(x, g, z) : beach ? k < 9 ? "sand" : "gravel" : x > 61 && g > 0 && g < 12 && z > -14 && k < 7 ? rock(x, g, z) : "grass_block");
                if (c.get(x, g, z).equals("grass_block")) { if (k < 4) c.add(x, g + 1, z, k < 3 ? "short_grass" : new String[] {"oxeye_daisy", "fern", "cornflower", "allium"}[Canvas.hash(z, x, 4)]); }
                else if (steep && city && g > 0 && taken(x, z) == null) parapet(x, z, g);
            } else if (steep && city && g > 0 && !c.street(x, z) && taken(x, z) == null && c.free(x, g + 1, z)) parapet(x, z, g);
            for (int y = Math.max(low, Canvas.LOW); y < g; y++) if (c.get(x, y, z).isEmpty()) c.set(x, y, z, city ? y < 1 ? Canvas.hash(x + y, z, 3) == 0 ? Port.STONE : Port.WEEDY : (x + z + y * 3) % 11 == 0 ? "mossy_stone_bricks" : Port.STONE : rock(x, y, z));
        }
    }
    private void parapet(int x, int z, int g) {
        for (int i : new int[] {2, 3, 1, 0}) if (c.in(x + Canvas.DX[i], z + Canvas.DZ[i]) && g - c.ground(x + Canvas.DX[i], z + Canvas.DZ[i]) >= 2) {
            c.add(x, g + 1, z, "e:harbour_parapet[facing=" + Canvas.SIDE[i] + "]");
            if (Canvas.hash(x, z, 6) == 0) c.add(x, g + 2, z, "e:ceramic_flower_box"); return;
        }
    }
    private static String rock(int x, int y, int z) { int k = (Canvas.hash(x / 3, z / 3 + y / 2, 5) + Canvas.hash(x + y, z, 3)) % 7; return k < 2 ? "stone" : k < 4 ? "andesite" : k == 4 ? "tuff" : k == 5 ? "cobblestone" : y > 6 ? "stone" : "mossy_cobblestone"; }

    /** Checks without a world: nothing overlaps, and every door can be reached from the plaza. */
    @Override public String check() { return test("Thessa", new int[] {0, 4}, "clinic"); }
    public static void main(String[] a) { System.out.println(get().check()); }
}
