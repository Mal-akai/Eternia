package eternia.city.thessa;

import eternia.city.town.Canvas;
import eternia.city.town.Canvas.Frame;

/**
 * How Thessa builds: narrow houses wall to wall, painted brick below and clapboard above, no two roofs of a row alike, brass
 * lamps on brackets, and a hoist wherever something heavy has to go up. Public roofs are indigo, all others are grey shingle.
 */
final class Port {
    private Port() {}
    static final String CHALK = "e:chalk_brick", WORN = "e:worn_chalk_brick", OCHRE = "e:ochre_brick", RED = "e:quay_red_brick", STONE = "e:harbour_stone", WEEDY = "e:weedy_harbour_stone", TAR = "e:tarred_planks",
        INDIGO = "e:indigo_clapboard", SEA = "e:seaglass_clapboard", WHITE = "e:chalk_clapboard", SHINGLE = "e:silver_shingles", TILE = "e:indigo_tiles", LAMP = "e:hanging_harbour_lamp";
    static final int GABLE = 0, SIDE = 1, FLAT = 2, STEPS = 3;
    private static final String[][] FACES = {{CHALK, INDIGO, "chalk"}, {OCHRE, WHITE, "indigo"}, {CHALK, CHALK, "indigo"}, {RED, RED, "chalk"}, {CHALK, SEA, "chalk"}, {WORN, WORN, "seaglass"}, {OCHRE, OCHRE, "seaglass"}, {RED, WHITE, "seaglass"}, {STONE, INDIGO, "chalk"}, {WORN, SEA, "indigo"}};
    private static final String[] DOORS = {"warped", "dark_oak", "spruce", "mangrove", "dark_oak"};

    /** How one house looks: what its walls are painted with below and above, its shutters, its door and its roof. */
    record Style(String lower, String upper, String louvre, String door, int top, String roof) {
        static Style of(int n) { var f = FACES[Math.floorMod(n * 3, FACES.length)]; return new Style(f[0], f[1], f[2], DOORS[Math.floorMod(n * 2 + 1, DOORS.length)], f[1].equals(RED) || f[1].equals(OCHRE) ? n % 3 == 0 ? SIDE : STEPS : new int[] {GABLE, SIDE, FLAT, GABLE, SIDE}[Math.floorMod(n, 5)], n % 6 == 4 ? "dark_oak_stairs" : SHINGLE); }
        String slope() { return roof.startsWith("e:") ? roof.substring(0, roof.length() - 1) + "_slope" : roof; }
        String ridge() { return roof.equals(TILE) ? "e:indigo_tile_ridge" : roof.equals(SHINGLE) ? "e:silver_shingle_ridge" : ""; }
    }

    // ---- parts ----

    /** What a wall is made of at this spot: corners of stone or white boards, and paint that has worn off here and there. */
    static String wall(Frame f, int a, int h, int b, String of, boolean corner) {
        boolean boards = of.endsWith("clapboard");
        if (corner) return boards ? of.equals(WHITE) ? INDIGO : WHITE : h % 2 == 0 ? STONE : of;
        if (of.equals(CHALK) && f.hash(a * 5 + h * 3, b * 7 + h, 13) == 0) return WORN;
        return of;
    }
    static void window(Frame f, int a, int h, int b, char way, String louvre, int tall) {
        int da = way == 'L' ? -1 : way == 'R' ? 1 : 0, db = way == 'F' ? -1 : way == 'B' ? 1 : 0;
        for (int i = 0; i < tall; i++) { f.put(a, h + i, b, "glass_pane"); f.add(a + da, h + i, b + db, "e:" + louvre + "_louvres", way); }
    }
    /** A roof over a0..a1, b0..b1 whose lowest row lies at {@code low}. {@code deep}: the ridge runs into the building. */
    static void roof(Frame f, int low, boolean deep, int a0, int b0, int a1, int b1, Style s) {
        int span = deep ? a1 - a0 : b1 - b0;
        for (int a = a0; a <= a1; a++) for (int b = b0; b <= b1; b++) {
            int i = deep ? a - a0 : b - b0, up = Math.min(i, span - i), h = low + up;
            if (i * 2 == span) { if (s.ridge().isEmpty()) f.put(a, h, b, "dark_oak_slab[type=bottom]"); else f.put(a, h, b, s.ridge(), deep ? 'F' : 'R'); }
            else f.put(a, h, b, s.slope(), deep ? i < span - i ? 'R' : 'L' : i < span - i ? 'B' : 'F');
            if (span % 2 == 1 && (i == span / 2 || i == span / 2 + 1)) f.put(a, h + 1, b, "dark_oak_slab[type=bottom]");
        }
    }
    /** Closes a building above its walls; {@code h} is the row on top of them. */
    static void top(Frame f, int h, Style s, int kind) {
        int w = f.w, d = f.d, m = w / 2; String up = s.upper;
        switch (kind) {
            case GABLE -> {
                for (int b : new int[] {0, d - 1}) for (int a = 1; a < w - 1; a++) for (int i = 0; i < Math.min(a, w - 1 - a); i++) f.put(a, h + i, b, i == 1 && a == m && w % 2 == 1 && w > 6 ? "glass_pane" : up);
                roof(f, h, true, 0, -1, w - 1, d, s);
                f.add(m, h + (w - 1) / 2 - 1, -1, "e:oak_gable_beam", 'F');
            }
            case SIDE -> {
                for (int a : new int[] {0, w - 1}) for (int b = 0; b < d; b++) for (int i = 0; i < Math.min(b + 1, d - b); i++) f.put(a, h - 1 + i, b, i == 0 ? TAR : up);
                roof(f, h - 1, false, 0, -1, w - 1, d, s);
                for (int a = 0; a < w; a++) for (int b : new int[] {0, d - 1}) f.put(a, h - 1, b, TAR);
                for (int a = 0; a < w; a++) for (int b : new int[] {0, d - 1}) f.put(a, h, b, s.slope(), b == 0 ? 'B' : 'F');
                if (w >= 6) {   // a dormer looks out of the roof
                    for (int a = m - 1; a <= m + 1; a++) { f.put(a, h + 2, 1, a == m ? "glass_pane" : up); f.put(a, h + 1, 1, up); for (int b = 0; b <= 3; b++) f.put(a, h + 3, b, a == m ? "dark_oak_slab[type=top]" : "dark_oak_slab[type=bottom]"); for (int b = 2; b <= 3; b++) if (a != m) f.put(a, h + 2, b, up); }
                }
            }
            case FLAT -> {   // people live on it: washing, pots, a barrel for the rain
                for (int a = 0; a < w; a++) for (int b = 0; b < d; b++) {
                    boolean edge = a == 0 || b == 0 || a == w - 1 || b == d - 1;
                    if (edge) { f.put(a, h - 1, b, STONE); f.put(a, h, b, "e:harbour_parapet", b == 0 ? 'F' : b == d - 1 ? 'B' : a == 0 ? 'L' : 'R'); }
                    else f.put(a, h - 1, b, f.hash(a, b, 4) == 0 ? "spruce_planks" : TAR);
                }
                f.put(1, h, d - 2, "water_cauldron[level=3]"); f.put(2, h, 1, "e:ceramic_flower_box"); f.put(w - 3, h, 1, "potted_azalea_bush"); f.put(1, h, 2, "e:lobster_pot", 'R');
                for (int a = 1; a < w - 1; a++) f.put(a, h + 1, d / 2, "e:washing_line", 'F');
                for (int a : new int[] {1, w - 2}) f.put(a, h, d / 2, "oak_fence");
                f.put(m, h, d - 2, "e:cedar_bench", 'F');
            }
            default -> {   // the front climbs in steps above the roof
                roof(f, h, true, 0, 1, w - 1, d - 2, s);
                for (int b : new int[] {0, d - 1}) for (int a = 0; a < w; a++) {
                    int i = Math.min(a, w - 1 - a), to = i / 2 * 2 + 1;
                    for (int k = 0; k <= to; k++) f.put(a, h + k, b, a == m && w % 2 == 1 && (k == 1 || k == 2 && w > 9) && b == 0 ? "glass_pane" : k == to ? STONE : up);
                    f.put(a, h + to + 1, b, "smooth_quartz_slab[type=bottom]");
                }
            }
        }
    }
    static void chimney(Frame f, int a, int b, int from, int to) { for (int h = from; h <= to; h++) f.put(a, h, b, h > to - 1 ? STONE : RED); f.put(a, to + 1, b, "flower_pot"); }
    static void lamp(Canvas c, int x, int z) {
        int g = c.ground(x, z); if (!c.free(x, g + 1, z)) return;
        c.set(x, g + 1, z, "polished_andesite_wall"); c.set(x, g + 2, z, "e:bronze_pole"); c.set(x, g + 3, z, "e:harbour_lamp");
    }
    /** A beam out of the wall with a rope, and what hangs on it. */
    static void hoist(Frame f, int a, int h, int out, int rope, String load) {
        for (int b = -1; b >= -out; b--) f.put(a, h, b, b == -out ? "e:hoist_beam" : "stripped_dark_oak_log[axis=" + (f.side('B') % 2 == 0 ? "z" : "x") + "]", 'F', b == -out);
        for (int i = 1; i <= rope; i++) f.put(a, h - i, -out, "e:hoist_rope");
        if (!load.isEmpty()) f.put(a, h - rope - 1, -out, load);
    }

    // ---- a house ----

    /** Walls, floors, stairs and roof. {@code left}, {@code right}: whether anything can be seen on that side. */
    static void shell(Frame f, int floors, Style s, String floor, boolean left, boolean right) {
        int w = f.w, d = f.d, m = w / 2, roof = 2 + 4 * floors;
        for (int a = 0; a < w; a++) for (int b = 0; b < d; b++) {
            boolean edge = a == 0 || b == 0 || a == w - 1 || b == d - 1, corner = (a == 0 || a == w - 1) && (b == 0 || b == d - 1);
            f.put(a, 0, b, STONE); f.put(a, 1, b, edge ? STONE : floor);
            for (int h = 2; h < roof; h++) {
                boolean plate = h % 4 == 1; String of = h < 5 ? s.lower : s.upper;
                f.put(a, h, b, !edge ? plate ? floor : "air" : plate ? h == 5 && s.upper.endsWith("clapboard") ? "stripped_dark_oak_log[axis=" + (((a == 0 || a == w - 1) == (f.side('B') % 2 == 0)) ? "z" : "x") + "]" : wall(f, a, h, b, of.equals(s.lower) ? STONE : of, corner) : wall(f, a, h, b, of, corner));
            }
        }
        for (int k = 0; k < floors; k++) {
            int h = 3 + 4 * k;
            for (int a = 1; a <= w - 2; a += 2) if (k > 0 || Math.abs(a - m) > 1) { window(f, a, k == 0 ? 3 : h, 0, 'F', s.louvre, k == 0 ? 1 : 2 - k % 2); window(f, a, h, d - 1, 'B', s.louvre, 1); }
            for (int b = 2; b <= d - 3; b += 3) { if (left) window(f, 0, h, b, 'L', s.louvre, 1); if (right) window(f, w - 1, h, b, 'R', s.louvre, 1); }
        }
        top(f, roof, s, s.top);
        f.door(m, 0, 2, s.door, false);
        f.put(m, 1, -1, "e:harbour_steps", 'B');
        f.add(m + 1, 4, -1, "e:wall_harbour_lamp", 'F');
        for (int k = 0; k < floors - 1; k++) {   // stairs along the right wall
            int base = 1 + 4 * k;
            for (int i = 0; i < 4; i++) {
                int b = d - 3 - i;
                for (int h = base + 1 + i; h <= base + 4; h++) f.put(w - 2, h, b, "air");
                f.put(w - 2, base + 1 + i, b, "spruce_stairs", 'F');
                if (i > 0) { f.put(w - 2, base + i, b, "spruce_slab[type=top]"); f.put(w - 3, base + 5, b + 1, "spruce_fence"); }
            }
            f.put(w - 3, base + 5, d - 3, "spruce_fence");
        }
        if (s.top == FLAT) { for (int h = roof - 4; h < roof; h++) f.put(1, h, d - 3, "ladder", 'R'); f.put(1, roof - 1, d - 3, "spruce_trapdoor[facing=" + Canvas.SIDE[f.side('L')] + ",half=top]"); }
    }
    /** What a family owns. {@code n} makes one household unlike the next. */
    static void home(Frame f, int floors, Style s, int n) {
        int w = f.w, d = f.d, m = w / 2;
        f.put(1, 2, d - 2, n % 2 == 0 ? "smoker" : "furnace", 'F'); f.put(2, 2, d - 2, "e:cedar_counter", 'F'); f.put(2, 3, d - 2, n % 2 == 0 ? "e:cutting_board" : "e:sealed_jars", 'F');
        f.put(m, 2, d - 2, "e:cedar_counter", 'F'); f.put(m, 3, d - 2, "e:spice_jar_tray", 'F');
        f.put(1, 4, d - 2, n % 2 == 0 ? "e:kitchen_pot_rack" : "e:hanging_herb_bundle", 'F');
        int t = Math.max(3, d / 2 - 1);
        f.put(1, 2, t, "e:cedar_table"); f.put(1, 3, t, new String[] {"e:ceramic_plate_stack", "e:fish_crate", "e:stacked_books", "potted_red_tulip"}[n % 4]); f.put(1, 2, t - 1, "e:cedar_stool"); f.put(1, 2, t + 1, "e:cedar_stool");
        f.put(m, 4, d / 2, LAMP); f.put(m, 2, 2, n % 3 == 0 ? "light_blue_carpet" : n % 3 == 1 ? "blue_carpet" : "white_carpet");
        switch (n % 5) { case 0 -> f.add(w - 2, 2, 1, "e:rope_spool", 'F'); case 1 -> f.add(w - 2, 2, 1, "e:lobster_pot", 'F'); case 2 -> f.add(w - 2, 2, 1, "e:sail_bolts", 'F'); case 3 -> f.add(w - 2, 2, 1, "loom", 'F'); default -> f.add(w - 2, 2, 1, "e:harbour_rope_coil"); }
        f.add(1, 2, 1, n % 2 == 0 ? "e:salt_barrel" : "barrel[facing=up]");
        String[] beds = {"blue", "white", "cyan", "light_gray", "red"};
        for (int k = 1; k < floors; k++) {
            int h = 2 + 4 * k; String bed = beds[(n + k) % beds.length];
            f.bed(1, h, 2, bed, 'F'); f.put(2, h, 1, "e:cedar_drawer_cabinet", 'B'); f.put(2, h + 1, 1, n % 3 == 0 ? "e:model_boat" : n % 3 == 1 ? "potted_blue_orchid" : "e:stacked_books", 'B', n % 3 == 0);
            if (w > 6) f.bed(4, h, 2, bed, 'F');
            f.put(w - 2, h, d - 2, "e:cedar_wardrobe", 'F'); f.put(m, h, d - 2, n % 2 == 0 ? "e:writing_desk" : "e:porcelain_washstand", 'F');
            f.put(1, h, d / 2, n % 3 == 0 ? "e:wicker_basket" : "e:folded_linen"); f.put(2, h, d / 2, k % 2 == 0 ? "cyan_carpet" : "blue_carpet"); f.put(m, h + 2, d / 2, LAMP);
        }
        if (floors == 1) { f.bed(w - 2, 2, 3, beds[n % beds.length], 'F'); f.put(w - 2, 2, d - 2, "e:cedar_wardrobe", 'F'); }
        if (s.top != FLAT) chimney(f, 0, d - 2, 2 + 4 * floors, 4 * floors + (s.top == SIDE ? 6 : 5));
    }

    // ---- larger buildings ----

    /** Storeys of five blocks round one room, for work and for goods; {@code door} blocks of opening in the middle of the front. */
    static void hall(Frame f, int storeys, Style s, String floor, int door, boolean lofts) {
        int w = f.w, d = f.d, m = w / 2, roof = 2 + 5 * storeys;
        for (int a = 0; a < w; a++) for (int b = 0; b < d; b++) {
            boolean edge = a == 0 || b == 0 || a == w - 1 || b == d - 1, corner = (a == 0 || a == w - 1) && (b == 0 || b == d - 1); int along = a == 0 || a == w - 1 ? b : a;
            f.put(a, 0, b, STONE); f.put(a, 1, b, edge ? STONE : floor);
            for (int h = 2; h < roof; h++) {
                boolean plate = h % 5 == 1; String of = h < 6 ? s.lower : s.upper;
                f.put(a, h, b, !edge ? plate && (lofts || h == roof - 1) ? "spruce_planks" : "air" : h == 2 ? STONE : plate ? s.upper.endsWith("clapboard") ? TAR : STONE : along % 4 == 0 && !of.endsWith("clapboard") ? h % 2 == 0 ? STONE : of : wall(f, a, h, b, of, corner));
                if (edge && !plate && !corner && along % 4 == 2 && h % 5 >= 3) window(f, a, h, b, b == 0 ? 'F' : b == d - 1 ? 'B' : a == 0 ? 'L' : 'R', s.louvre, 1);
            }
        }
        for (int k = 0; k < storeys; k++) for (int b = 3; b < d - 1; b += 4) { for (int a = 1; a < w - 1; a++) if (lofts || k == storeys - 1) f.add(a, 5 * k + 5, b, "stripped_dark_oak_log[axis=" + (f.side('R') % 2 == 0 ? "z" : "x") + "]"); if (lofts || k == storeys - 1) f.put(m, 5 * k + 4, b, LAMP); }
        top(f, roof, s, s.top);
        entrance(f, m, door, s.door);
    }
    static void entrance(Frame f, int m, int door, String wood) {
        for (int a = m - door / 2; a < m - door / 2 + door; a++) {
            for (int h = 2; h <= 4; h++) { f.put(a, h, 0, "air"); f.put(a, h, -1, "air"); }
            f.put(a, 1, 0, STONE); f.put(a, 1, -1, "e:harbour_steps", 'B');
        }
        if (door == 2) { f.door(m - 1, 0, 2, wood, false); f.door(m, 0, 2, wood, true); for (int a : new int[] {m - 1, m}) f.put(a, 4, 0, "glass_pane"); }
        if (door == 1) { f.door(m, 0, 2, wood, false); f.put(m, 4, 0, "glass_pane"); }
    }
    /** A warehouse: goods doors one above the other, and a hoist over the street that serves them all. */
    static void warehouse(Frame f, int storeys, Style s, int n) {
        int w = f.w, d = f.d, m = w / 2;
        hall(f, storeys, s, "stone_bricks", 3, true);
        for (int k = 1; k < storeys; k++) { f.put(m, 5 * k + 1, 0, STONE); f.door(m, 0, 5 * k + 2, "spruce", n % 2 == 0); f.put(m, 5 * k + 4, 0, TAR); f.put(m, 5 * k + 2, -1, "air"); f.put(m, 5 * k + 3, -1, "air"); }
        int beam = 2 + 5 * storeys; f.put(m, beam + 1, 0, s.upper); f.put(m, beam, 0, TAR);
        hoist(f, m, beam, 2, 2 + n % 3, new String[] {"e:hoisted_net", "", "e:cargo_crate"}[n % 3]);
        // Goods, with a way through the middle.
        for (int k = 0; k < storeys; k++) for (int a = 1; a < w - 1; a++) for (int b = 2; b < d - 1; b++) {
            int h = 5 * k + 2; if (Math.abs(a - m) < 2 || a == 1 && b > d - 4 || b == 6 || (a + k) % 7 == 3) continue;
            int r = f.hash(a + k * 3, b + n, 12); String goods = r < 3 ? "e:cargo_crate" : r < 5 ? "e:cargo_stack" : r == 5 ? "e:salt_barrel" : r == 6 ? "e:rope_spool" : r == 7 ? "e:grain_sacks" : r == 8 ? "e:sail_bolts" : r == 9 ? "barrel[facing=up]" : "";
            if (goods.isEmpty()) continue;
            f.put(a, h, b, goods, 'F', !goods.contains("[") && !goods.endsWith("crate") && !goods.endsWith("barrel")); if (goods.endsWith("crate") && r < 2) f.put(a, h + 1, b, r == 0 ? "e:cargo_crate" : "e:salt_barrel");
        }
        for (int h = 2; h < 5 * (storeys - 1) + 2; h++) f.put(1, h, d - 2, "ladder", 'R');
        f.put(w - 2, 2, 1, "e:freight_scale", 'L'); f.put(1, 2, 1, "e:charter_lectern", 'R');
    }
    /** An awning of sailcloth over this part of the front, and what is sold under it. */
    static void awning(Frame f, int a0, int a1, int h) { for (int a = a0; a <= a1; a++) f.put(a, h, -1, "e:sailcloth_awning", 'F'); }

    // ---- on the water ----

    /** Half the width of a hull at this part of its length, from the stern at 0 to the bow at 1. */
    private static double beam(double t, double half) { return half * (t < .2 ? .72 + t * 1.4 : t > .62 ? Math.sqrt(Math.max(0, 1 - Math.pow((t - .62) / .38, 2))) : 1); }
    /**
     * A ship that points to the south, its stern at z. {@code ribs}: only the frames stand yet, on the slip.
     * @param deck how high the deck lies; the hull goes five blocks below it.
     */
    static void ship(Canvas c, int x, int z, int length, int half, int deck, String stripe, int masts, boolean ribs) {
        int keel = deck - 5;
        for (int i = 0; i < length; i++) for (int y = keel; y <= deck + 1; y++) {
            double t = i / (double) (length - 1), full = beam(t, half), r = full * (y > deck ? 1 : Math.pow((y - keel + 1) / 6.0, .45)); int at = (int) Math.round(r); if (full < .4 && y < deck) at = 0;
            for (int j = -at; j <= at; j++) {
                boolean skin = Math.abs(j) == at || y == keel || i == 0 || i == length - 1 || Math.abs(j) > beam((i + 1) / (double) (length - 1), half) * (y > deck ? 1 : Math.pow((y - keel + 1) / 6.0, .45)) + .49;
                int px = x + j, pz = z + i;
                if (ribs) {
                    boolean keelson = j == 0 && y == keel, rib = skin && i % 3 == 0 && y <= deck, plank = skin && y < keel + 3 && i < length * .6;
                    if (keelson || rib || plank) c.set(px, y, pz, plank && !rib ? "spruce_planks" : y > keel + 3 ? "stripped_spruce_log" : "stripped_spruce_log[axis=" + (keelson ? "z" : "y") + "]");
                    continue;
                }
                if (y > deck) { if (skin) c.set(px, y, pz, i % 6 == 3 ? "dark_oak_planks" : Port.TAR); }
                else if (y == deck) c.set(px, y, pz, skin ? stripe : Canvas.hash(px, pz / 3, 5) == 0 ? "stripped_spruce_log[axis=z]" : "spruce_planks");
                else c.set(px, y, pz, skin ? y == deck - 1 ? WHITE : TAR : "air");
            }
        }
        if (ribs) {   // props left and right, and a scaffold
            for (int i = 3; i < length - 5; i += 6) for (int side : new int[] {-1, 1}) { int px = x + side * (half + 2), pz = z + i; for (int y = c.ground(px, pz) + 1; y <= deck; y++) c.set(px, y, pz, "oak_fence"); c.set(px - side, deck, pz, "spruce_slab[type=top]"); }
            return;
        }
        // The raised stern with its wheel, lamp and cabin window.
        int back = Math.max(4, length / 5);
        for (int i = 0; i < back; i++) { int at = (int) Math.round(beam(i / (double) (length - 1), half)); for (int j = -at; j <= at; j++) { boolean skin = Math.abs(j) == at || i == 0 || i == back - 1; for (int y = deck + 1; y <= deck + 3; y++) c.set(x + j, y, z + i, skin ? y == deck + 2 && (j == 0 && i == 0 || Math.abs(j) == 1 && i == 0) ? "glass_pane" : y == deck + 3 ? stripe : TAR : y == deck + 3 ? "spruce_planks" : "air"); if (skin && i < back - 1) c.set(x + j, deck + 4, z + i, "spruce_fence"); } }
        c.set(x, deck + 1, z + back - 1, "dark_oak_door[facing=north,half=lower]"); c.set(x, deck + 2, z + back - 1, "dark_oak_door[facing=north,half=upper]");
        c.set(x, deck + 4, z + back - 2, "e:ships_wheel[facing=south]"); c.set(x, deck + 5, z, "e:harbour_lamp"); for (int y = 1; y <= 3; y++) c.set(x + half - 1, deck + y, z + back, "ladder[facing=south]");
        for (int k = 0; k < masts; k++) {
            int pz = z + (int) (length * (masts == 1 ? .5 : k == 0 ? .38 : .68)), high = masts == 1 ? 13 : k == 0 ? 20 : 16;
            for (int y = 1; y <= high; y++) c.set(x, deck + y, pz, y > high - 3 ? "spruce_fence" : "stripped_spruce_log");
            for (int spar = 7; spar < high - 1; spar += 6) { int wide = Math.max(2, half + 2 - (spar - 7) / 3); for (int j = -wide; j <= wide; j++) if (j != 0) { c.set(x + j, deck + spar, pz + 1, "stripped_spruce_log[axis=x]"); c.set(x + j, deck + spar - 1, pz + 1, Math.abs(j) == wide ? "spruce_fence" : "e:sailcloth"); if (k == 0 && spar == 7 && Math.abs(j) < wide - 1) for (int y = 2; y <= 3; y++) c.set(x + j, deck + spar - y, pz + 1, "e:sailcloth"); } c.set(x, deck + spar, pz + 1, "stripped_spruce_log[axis=x]"); }
            c.set(x, deck + high + 1, pz, "e:signal_flags[facing=north]"); if (k == 0 && masts > 1) for (int dx = -1; dx <= 1; dx++) for (int dz = -1; dz <= 1; dz++) if (dx != 0 || dz != 0) c.set(x + dx, deck + high - 4, pz + dz, "spruce_slab[type=bottom]");
        }
        int hatch = z + length / 2 + (masts == 1 ? 2 : 0); for (int j = -1; j <= 1; j++) for (int i = 0; i < 2; i++) c.set(x + j, deck + 1, hatch + i, Canvas.hash(j, hatch + i, 3) == 0 ? "e:cargo_stack[facing=north]" : "spruce_trapdoor[facing=north,half=bottom]");
        c.set(x - 1, deck + 1, z + length - 6, "e:rope_spool[facing=east]"); c.set(x + 1, deck + 1, z + back + 1, "e:salt_barrel");
        for (int i = 0; i < 4; i++) c.set(x, deck + 2 + i / 2, z + length - 1 + i, "stripped_spruce_log[axis=z]");
    }
    static void rowboat(Canvas c, int x, int z, int water, String wood) {
        for (int i = 0; i < 5; i++) for (int j = -1; j <= 1; j++) { if (i == 4 && j != 0) continue; boolean side = Math.abs(j) == 1 || i == 4; c.set(x + j, water, z + i, side ? wood + "_planks" : wood + "_slab[type=bottom,waterlogged=false]"); if (side) c.set(x + j, water + 1, z + i, wood + "_slab[type=bottom]"); }
        c.set(x, water + 1, z + 1, "e:lobster_pot[facing=north]");
    }

    // ---- growing things ----

    /** Pines that lean away from the sea, and low trees that stay in the lee. */
    static void tree(Canvas c, int x, int z, int kind) {
        int g = c.ground(x, z);
        if (!c.in(x, z) || !c.free(x, g + 1, z) || c.street(x, z)) return;
        for (int dx = -1; dx <= 1; dx++) for (int dz = -2; dz <= 1; dz++) if (!c.free(x + dx, g + 5, z + dz) || !c.free(x + dx, g + 2, z + dz)) return;
        String log = kind == 2 ? "oak_log" : "spruce_log", leaf = (kind == 0 ? "spruce_leaves" : kind == 1 ? "azalea_leaves" : "flowering_azalea_leaves") + "[persistent=true]";
        int tall = kind == 0 ? 7 + Canvas.hash(x, z, 3) : 3;
        for (int h = 1; h <= tall; h++) c.set(x, g + h, z - (kind == 0 ? h / 4 : 0), log);
        if (kind == 0) for (int k = 0; k < 3; k++) { int y = g + tall - 3 + k * 2 - 1, lean = (tall - 2 + k) / 4, r = 3 - k; for (int dx = -r; dx <= r; dx++) for (int dz = -r - 1; dz <= r - 1; dz++) if (dx * dx + (dz + 1) * (dz + 1) <= r * r + Canvas.hash(x + dx, z + dz, 2)) c.add(x + dx, y, z + dz - lean, leaf); }
        else for (int h = tall - 1; h <= tall + 1; h++) for (int dx = -2; dx <= 2; dx++) for (int dz = -2; dz <= 2; dz++) if (dx * dx + dz * dz <= (h > tall ? 2 : 5) - Canvas.hash(x + dx, z + dz + h, 2)) c.add(x + dx, g + h, z + dz, leaf);
    }
}
