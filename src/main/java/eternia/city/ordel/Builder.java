package eternia.city.ordel;

import eternia.city.town.Canvas;
import eternia.city.town.Canvas.Frame;

/**
 * How Ordel builds: old brick at the foot, russet brick below, painted timber and lime plaster above, a steep slate roof
 * whose gable looks at the street, and flowers under the windows. Every house is put together from the same few parts.
 */
final class Builder {
    private Builder() {}
    static final String BRICK = "e:river_brick", OLD = "e:old_river_brick", BAND = "e:river_brick_band", SLATE = "e:river_slate", MOSSY = "e:mossy_river_slate";
    static final String[] FRAMES = {"oak", "moss", "river"}, SHUTTERS = {"moss", "river", "russet"}, WALLS = {"e:ivory_plaster", "e:ivory_plaster", "e:sage_plaster", "white_terracotta", "e:ochre_plaster", "e:rose_plaster"};
    private static final char[] WAYS = {'F', 'R', 'B', 'L'};

    /** How one house looks: its painted frame, its shutters and its plaster. */
    record Style(String frame, String shutters, String wall, String brick, String tile) {
        Style(String frame, String shutters, String wall, String brick) { this(frame, shutters, wall, brick, ""); }
        static Style of(int n) { return new Style(FRAMES[n % 3], SHUTTERS[(n / 3 + n) % 3], WALLS[n * 7 % WALLS.length], n % 5 == 3 ? OLD : BRICK, n % 7 == 2 ? "dark_oak_stairs" : n % 7 == 5 ? "spruce_stairs" : n % 7 == 6 ? MOSSY + "_slope" : ""); }
        String panel(int kind) { return "e:" + frame + (kind == 1 ? "_braced_plaster" : kind == 2 ? "_crossed_plaster" : "_framed_plaster"); }
    }

    // ---- parts ----

    static String slate(Frame f, int a, int b) { return f.hash(a, b, 7) == 0 ? MOSSY : SLATE; }
    /** A gable roof over the whole footprint and one block of eaves. {@code deep}: the ridge runs into the building, so the gable is the front. */
    static void roof(Frame f, int eave, boolean deep, int a0, int b0, int a1, int b1) { roof(f, eave, deep, a0, b0, a1, b1, ""); }
    /** @param tile the slope to use, or empty for slate with a little moss. */
    static void roof(Frame f, int eave, boolean deep, int a0, int b0, int a1, int b1, String tile) {
        int span = deep ? a1 - a0 : b1 - b0;
        for (int a = a0; a <= a1; a++) for (int b = b0; b <= b1; b++) {
            int i = deep ? a - a0 : b - b0, up = Math.min(i, span - i), h = eave + up;
            boolean ridge = i * 2 == span;
            if (ridge) f.put(a, h, b, "e:river_slate_ridge", deep ? 'F' : 'R');
            else f.put(a, h, b, tile.isEmpty() ? slate(f, a, b) + "_slope" : tile, deep ? i < span - i ? 'R' : 'L' : i < span - i ? 'B' : 'F');
            if (span % 2 == 1 && (i == span / 2 || i == span / 2 + 1)) f.put(a, h + 1, b, "deepslate_tile_slab[type=bottom]");
        }
    }
    /** The wall under a gable, from the top of the walls up to the slate. */
    static void gable(Frame f, int from, int a0, int a1, int b, Style s, boolean front) {
        for (int a = a0; a <= a1; a++) {
            int top = Math.min(a - a0, a1 - a);
            for (int h = 0; h <= top; h++) {
                boolean middle = a * 2 == a0 + a1, window = middle && h == 1 && a1 - a0 >= 6;
                f.put(a, from + h, b, window ? "glass_pane" : h == top ? s.panel(0) : s.panel(middle ? 0 : (a + h) % 2 == 0 ? 1 : 0));
                if (window) f.add(a, from + h, b + (front ? -1 : 1), "e:" + s.shutters + "_shutters", front ? 'F' : 'B');
            }
        }
        if (front) { int m = (a0 + a1) / 2; if ((a0 + a1) % 2 == 0) f.add(m, from + (a1 - a0) / 2, b - 1, "e:oak_gable_beam", 'F'); }
    }
    static void chimney(Frame f, int a, int b, int from, int to) {
        for (int h = from; h <= to; h++) f.put(a, h, b, h > to - 2 ? OLD : BRICK);
        f.put(a, to + 1, b, "flower_pot");
    }
    /** Glass with shutters and perhaps flowers outside, wherever nothing stands in front of it. */
    static void window(Frame f, int a, int h, int b, char way, Style s, int tall, boolean flowers) {
        int da = way == 'L' ? -1 : way == 'R' ? 1 : 0, db = way == 'F' ? -1 : way == 'B' ? 1 : 0;
        for (int i = 0; i < tall; i++) {
            f.put(a, h + i, b, "glass_pane");
            f.add(a + da, h + i, b + db, "e:" + s.shutters + (flowers && i == 0 ? "_window_box" : "_shutters"), way);
        }
    }
    static void lamp(Canvas c, int x, int z) {
        int g = c.ground(x, z);
        if (!c.free(x, g + 1, z)) return;
        c.set(x, g + 1, z, "e:ferry_lantern"); c.set(x, g + 2, z, "e:bronze_pole"); c.set(x, g + 3, z, "e:ferry_lantern_top");
    }

    // ---- a house ----

    /** Walls, floors, stairs and roof. The front is at b=0; upper floors lean one block over the street if {@code jetty}. */
    static void shell(Frame f, int floors, Style s, boolean jetty, String floor) {
        int w = f.w, d = f.d, m = w / 2;
        for (int a = 0; a < w; a++) for (int b = 0; b < d; b++) {
            boolean edge = a == 0 || b == 0 || a == w - 1 || b == d - 1;
            f.put(a, 0, b, OLD); f.put(a, 1, b, edge ? OLD : floor);
            for (int h = 2; h <= 5 + 4 * (floors - 1); h++) if (!edge) f.put(a, h, b, "air");
        }
        // Ground floor in brick.
        for (int a = 0; a < w; a++) for (int b = 0; b < d; b++) if (a == 0 || b == 0 || a == w - 1 || b == d - 1) for (int h = 2; h <= 4; h++) f.put(a, h, b, f.hash(a * 5 + h, b * 3, 11) == 0 ? OLD : s.brick);
        for (int k = 0; k < floors; k++) {
            int base = 5 + 4 * k; boolean top = k == floors - 1; int front = k > 0 && jetty || floors > 1 && jetty ? -1 : 0;
            for (int a = 0; a < w; a++) for (int b = front; b < d; b++) {
                boolean edge = a == 0 || b == front || a == w - 1 || b == d - 1;
                f.put(a, base, b, edge ? k == 0 ? BAND : "stripped_dark_oak_log[axis=" + (((a == 0 || a == w - 1) == (f.side('B') % 2 == 0)) ? "z" : "x") + "]" : floor);
                if (top || !edge) continue;
                boolean corner = (a == 0 || a == w - 1) && (b == front || b == d - 1);
                int along = a == 0 || a == w - 1 ? b : a;
                f.put(a, base + 1, b, corner ? s.panel(0) : s.panel(along % 2 == 0 ? 1 : 2));
                f.put(a, base + 2, b, corner ? s.panel(0) : s.wall);
                f.put(a, base + 3, b, corner ? s.panel(0) : along % 3 == 0 ? s.panel(0) : s.wall);
            }
            if (top) continue;
            if (k == 0 && jetty) for (int a : new int[] {0, w - 1}) f.add(a, base - 1, -1, "e:oak_gable_beam", 'F');
            for (int a = 2; a <= w - 3; a += 2) if (w > 5 || a == 2) { window(f, a, base + 2, front, 'F', s, 2, true); window(f, a, base + 2, d - 1, 'B', s, 2, false); }
            for (int b = 2; b <= d - 3; b += 3) { window(f, 0, base + 2, b, 'L', s, 1, false); window(f, w - 1, base + 2, b, 'R', s, 1, false); }
        }
        int eave = 5 + 4 * (floors - 1), front = jetty && floors > 1 ? -1 : 0;
        gable(f, eave + 1, 0, w - 1, front, s, true); gable(f, eave + 1, 0, w - 1, d - 1, s, false);
        roof(f, eave, true, -1, front - 1, w, d, s.tile);
        // Door, steps, ground floor windows.
        f.door(m, 0, 2, s.frame.equals("oak") ? "dark_oak" : "spruce", false);
        f.put(m, 1, -1, "e:river_brick_steps", 'B');
        for (int a : new int[] {1, w - 2}) if (Math.abs(a - m) > 1) { window(f, a, 2, 0, 'F', s, 1, false); f.put(a, 3, 0, "glass_pane"); f.add(a, 3, -1, "e:" + s.shutters + "_shutters", 'F'); }
        for (int b : new int[] {2, d - 3}) { window(f, 0, 3, b, 'L', s, 1, false); window(f, w - 1, 3, b, 'R', s, 1, false); }
        f.add(m + 1, 4, jetty && floors > 1 ? -1 : -1, "e:hanging_ferry_lantern");
        // Stairs along the right wall.
        for (int k = 0; k < floors - 1; k++) {
            int base = 1 + 4 * k;
            for (int i = 0; i < 4; i++) {
                int b = d - 3 - i;
                for (int h = base + 1 + i; h <= base + 4; h++) f.put(w - 2, h, b, "air");
                f.put(w - 2, base + 1 + i, b, "spruce_stairs", 'F');
                for (int h = base + 1; h < base + 1 + i; h++) if (h == base + i) f.put(w - 2, h, b, "spruce_slab[type=top]");
                if (i > 0) { f.put(w - 3, base + 5, b + 1, "spruce_fence"); }
            }
            f.put(w - 3, base + 5, d - 3, "spruce_fence");
        }
    }
    /** What a family owns, on both floors. {@code n} makes one household unlike the next. */
    static void home(Frame f, int floors, Style s, int n) {
        int w = f.w, d = f.d, m = w / 2;
        // The kitchen along the back wall.
        f.put(1, 2, d - 2, n % 2 == 0 ? "furnace" : "smoker", 'F'); f.put(2, 2, d - 2, "e:cedar_counter", 'F'); f.put(2, 3, d - 2, "e:cutting_board", 'F');
        f.put(m, 2, d - 2, "e:cedar_counter", 'F'); f.put(m, 3, d - 2, n % 3 == 0 ? "e:copper_cookpot" : n % 3 == 1 ? "e:spice_jar_tray[facing=" + Canvas.SIDE[f.side('F')] + "]" : "e:ceramic_plate_stack");
        f.put(1, 4, d - 2, n % 2 == 0 ? "e:kitchen_pot_rack" : "e:hanging_herb_bundle", 'F');
        // A table with something to sit on, against the left wall.
        int t = Math.max(3, d / 2 - 1);
        f.put(1, 2, t, "e:cedar_table"); f.put(1, 3, t, n % 4 == 0 ? "e:stacked_books" : n % 4 == 1 ? "e:bread_crate" : n % 4 == 2 ? "potted_azure_bluet" : "e:ceramic_plate_stack");
        f.put(1, 2, t - 1, "e:cedar_stool"); f.put(1, 2, t + 1, "e:cedar_stool"); f.put(2, 2, t, "e:cedar_bench", 'R');
        f.put(m, 4, d / 2, "e:hanging_ferry_lantern"); f.put(m, 2, 2, n % 2 == 0 ? "blue_carpet" : "green_carpet");
        if (n % 3 == 2) f.add(w - 2, 2, 1, "e:harbour_rope_coil"); else f.add(w - 2, 2, 1, n % 3 == 0 ? "e:grain_sacks" : "e:wicker_basket", 'F');
        f.add(1, 2, 1, "e:open_grain_sack");
        if (n % 2 == 1) f.add(w - 2, 2, 2, "loom", 'L');
        String[] beds = {"blue", "green", "white", "brown", "light_gray"};
        for (int k = 1; k < floors; k++) {
            int h = 2 + 4 * k; String bed = beds[(n + k) % beds.length];
            f.bed(1, h, 1, bed, 'F'); f.put(1, h, 0, f.c.get(f.x(1, 0), f.base + h, f.z(1, 0)).equals("air") ? "air" : f.c.get(f.x(1, 0), f.base + h, f.z(1, 0)));
            if (w > 6) f.bed(3, h, 1, bed, 'F');
            f.put(2, h, 1, "e:cedar_drawer_cabinet", 'B'); f.put(2, h + 1, 1, n % 2 == 0 ? "potted_oxeye_daisy" : "potted_cornflower");
            f.put(1, h, d - 2, "e:cedar_wardrobe", 'F'); f.put(2, h, d - 2, "e:porcelain_washstand", 'F'); f.put(m, h, d - 2, n % 2 == 0 ? "e:writing_desk" : "bookshelf"); 
            if (n % 2 == 0) f.put(m, h, d - 2, "e:writing_desk", 'F');
            f.put(1, h, d / 2, n % 3 == 0 ? "e:wicker_basket" : "e:folded_linen"); f.put(m, h, d / 2, k % 2 == 0 ? "green_carpet" : "light_gray_carpet"); f.put(m, h, d / 2 - 1, k % 2 == 0 ? "green_carpet" : "light_gray_carpet");
            f.put(m, h + 2, d / 2, "e:hanging_ferry_lantern");
        }
        if (floors == 1) { f.bed(w - 2, 2, 2, beds[n % beds.length], 'F'); f.add(w - 2, 2, d - 2, "e:cedar_wardrobe", 'F'); }
        chimney(f, 0, d - 2, 2, 5 + 4 * (floors - 1) + 4 + w / 3);
    }
    /** A yard behind the house: kitchen beds, a line of washing, a low fence, never two alike. */
    static void yard(Canvas c, int x0, int z0, int x1, int z1, int n) {
        for (int x = x0; x <= x1; x++) for (int z = z0; z <= z1; z++) {
            int g = c.ground(x, z);
            if (c.street(x, z) || !c.get(x, g, z).isEmpty() || !c.free(x, g + 1, z)) continue;
            boolean rim = x == x0 || x == x1 || z == z0 || z == z1;
            c.set(x, g, z, "grass_block");
            if (rim) { c.set(x, g + 1, z, n % 3 == 0 ? "e:trimmed_hedge" : "spruce_fence"); continue; }
            int k = (x - x0) % 4;
            if (n % 4 < 2 && k == 1) { c.set(x, g, z, "farmland[moisture=7]"); c.set(x, g + 1, z, new String[] {"carrots[age=7]", "potatoes[age=7]", "beetroots[age=3]", "e:lavender"}[(n + x) & 3]); if ((n + x & 3) == 3) c.set(x, g, z, "grass_block"); }
            else if (k == 2 && (z - z0) % 3 == 1 && n % 4 >= 2) c.set(x, g + 1, z, new String[] {"e:garden_hosta", "oxeye_daisy", "e:white_jasmine", "cornflower", "fern"}[Canvas.hash(x, z, 5)]);
            else if (Canvas.hash(x, z, 6) == 0) c.set(x, g + 1, z, "short_grass");
        }
    }

    // ---- larger buildings ----

    /** One tall room (or two floors) under a wide roof: hall, warehouse, workshop. Openings of {@code door} width in the middle of the front. */
    static void hall(Frame f, int high, boolean deep, Style s, String floor, int door, boolean timber) {
        int w = f.w, d = f.d;
        for (int a = 0; a < w; a++) for (int b = 0; b < d; b++) {
            boolean edge = a == 0 || b == 0 || a == w - 1 || b == d - 1, corner = (a == 0 || a == w - 1) && (b == 0 || b == d - 1);
            f.put(a, 0, b, OLD); f.put(a, 1, b, edge ? OLD : floor);
            for (int h = 2; h <= high; h++) {
                if (!edge) { f.put(a, h, b, "air"); continue; }
                int along = a == 0 || a == w - 1 ? b : a; boolean post = corner || along % 4 == 0;
                f.put(a, h, b, h == high ? "stripped_dark_oak_log[axis=" + ((a == 0 || a == w - 1) == (f.side('B') % 2 == 0) ? "z" : "x") + "]" : h == 5 ? BAND : timber && h > 5 ? post ? s.panel(0) : h == 6 ? s.panel(1 + along % 2) : s.wall : post && h < 5 ? OLD : f.hash(a * 5 + h, b * 3, 9) == 0 ? OLD : s.brick);
                if (!post && along % 4 == 2 && (h == 3 || h == 4 || high > 7 && (h == 7 || h == 8 && high > 8))) {
                    char way = b == 0 ? 'F' : b == d - 1 ? 'B' : a == 0 ? 'L' : 'R';
                    window(f, a, h, b, way, s, 1, h == 3 && way == 'F' || h == 7);
                }
            }
        }
        if (deep) { gable(f, high + 1, 0, w - 1, 0, s, true); gable(f, high + 1, 0, w - 1, d - 1, s, false); }
        else for (int a : new int[] {0, w - 1}) for (int b = 0; b < d; b++) for (int h = 0; h <= Math.min(b, d - 1 - b); h++) f.put(a, high + 1 + h, b, b * 2 == d - 1 && h % 3 == 1 ? "glass_pane" : s.panel((b + h) % 2));
        roof(f, high, deep, -1, -1, w, d, s.tile);
        // Tie beams, with lanterns from every other one.
        if (deep) for (int b = 4; b < d - 2; b += 4) { for (int a = 1; a < w - 1; a++) f.beam(a, high, b, "stripped_dark_oak_log", 'R'); f.put(w / 2, high - 1, b, "e:hanging_ferry_lantern"); }
        else for (int a = 4; a < w - 2; a += 4) { for (int b = 1; b < d - 1; b++) f.beam(a, high, b, "stripped_dark_oak_log", 'B'); f.put(a, high - 1, d / 2, "e:hanging_ferry_lantern"); }
        entrance(f, w / 2, door);
    }
    static void entrance(Frame f, int m, int door) {
        for (int a = m - door / 2; a < m - door / 2 + door; a++) {
            for (int h = 2; h <= 4; h++) { f.put(a, h, 0, "air"); if (!f.free(a, h, -1)) f.put(a, h, -1, "air"); }
            f.put(a, 1, 0, OLD); f.put(a, 1, -1, "e:river_brick_steps", 'B');
        }
        if (door == 2) { f.door(m - 1, 0, 2, "dark_oak", false); f.door(m, 0, 2, "dark_oak", true); for (int a : new int[] {m - 1, m}) f.put(a, 4, 0, "glass_pane"); }
        if (door == 1) { f.door(m, 0, 2, "dark_oak", false); f.put(m, 4, 0, "glass_pane"); }
    }
    /** An opening for work: posts, a roof over the street and no doors. */
    static void awning(Frame f, int a0, int a1, int h) { for (int a = a0; a <= a1; a++) f.put(a, h, -1, "e:oilcloth_awning", 'F'); }

    // ---- outdoors ----

    static void tree(Canvas c, int x, int z, int kind) {
        int g = c.ground(x, z);
        if (!c.in(x, z) || !c.free(x, g + 1, z) || c.street(x, z)) return;
        for (int dx = -1; dx <= 1; dx++) for (int dz = -1; dz <= 1; dz++) if (!c.free(x + dx, g + 5, z + dz)) return;
        String leaf = switch (kind) { case 1 -> "mangrove_leaves"; case 2 -> "flowering_azalea_leaves"; case 3 -> "yellow_poplar_leaves"; case 4 -> "red_poplar_leaves"; case 5 -> "azalea_leaves"; default -> "oak_leaves"; } + "[persistent=true]";
        int tall = switch (kind) { case 1 -> 6; case 2, 5 -> 3; case 3, 4 -> 7; default -> 5; };
        for (int h = 1; h <= tall; h++) c.set(x, g + h, z, "oak_log");
        if (kind == 3 || kind == 4) {   // a slender poplar
            for (int h = 3; h <= tall + 3; h++) for (int dx = -1; dx <= 1; dx++) for (int dz = -1; dz <= 1; dz++) if (Math.abs(dx) + Math.abs(dz) <= (h == 3 || h > tall + 1 ? h > tall + 2 ? 0 : 1 : 2) && (Math.abs(dx) + Math.abs(dz) < 2 || Canvas.hash(x + dx * h, z + dz, 3) > 0)) c.add(x + dx, g + h, z + dz, leaf);
            return;
        }
        int r = kind == 1 ? 3 : 2;
        for (int h = tall - 1; h <= tall + 2; h++) for (int dx = -r; dx <= r; dx++) for (int dz = -r; dz <= r; dz++) {
            int far = dx * dx + dz * dz, most = h == tall + 2 ? 2 : h == tall - 1 ? r * r - 1 : r * r + 1;
            if (far <= most && (far < most - 1 || Canvas.hash(x + dx, z * 3 + dz + h, 4) > 0)) c.add(x + dx, g + h, z + dz, leaf);
        }
        if (kind == 1) for (int dx = -r; dx <= r; dx++) for (int dz = -r; dz <= r; dz++) if (dx * dx + dz * dz >= 6 && Canvas.hash(x + dx, z + dz, 2) == 0)
            for (int h = tall - 1; h >= 3 + Canvas.hash(x + dx, z + dz, 3); h--) c.add(x + dx, g + h, z + dz, leaf);   // the willow hangs down
    }
    /** A field with furrows, water between them and a low fence or none. */
    static void field(Canvas c, int x0, int z0, int x1, int z1, String crop, boolean fence) {
        for (int x = x0; x <= x1; x++) for (int z = z0; z <= z1; z++) {
            int g = c.ground(x, z);
            if (c.street(x, z) || !c.get(x, g, z).isEmpty()) continue;
            boolean rim = x == x0 || x == x1 || z == z0 || z == z1;
            if (rim) { c.set(x, g, z, "grass_block"); boolean gate = z == z0 && x == (x0 + x1) / 2; if (fence && !gate) c.set(x, g + 1, z, "oak_fence"); else if (!fence && Canvas.hash(x, z, 4) == 0) c.set(x, g + 1, z, "short_grass"); continue; }
            boolean ditch = (x - x0) % 9 == 5;
            boolean end = z == z0 + 1 || z == z1 - 1;
            if (ditch && end) { c.set(x, g, z, "e:old_river_brick"); continue; }
            c.set(x, g, z, ditch ? "water" : "farmland[moisture=7]");
            if (ditch) { c.set(x, g - 1, z, "clay"); if (Canvas.hash(x, z, 7) == 0) c.set(x, g + 1, z, "lily_pad"); }
            else c.set(x, g + 1, z, crop);
        }
    }
    static void barge(Canvas c, int x, int z, boolean northSouth, int length, int water, String load, String sail) {
        for (int i = 0; i < length; i++) for (int j = -2; j <= 2; j++) {
            int narrow = Math.min(i, length - 1 - i); if (Math.abs(j) > Math.min(2, narrow + 1)) continue;
            int px = northSouth ? x + j : x + i, pz = northSouth ? z + i : z + j; boolean side = Math.abs(j) == Math.min(2, narrow + 1) || narrow == 0;
            c.set(px, water, pz, side ? "stripped_dark_oak_log" : "spruce_planks");
            c.set(px, water - 1, pz, "dark_oak_planks");
            if (side) c.set(px, water + 1, pz, narrow == 0 ? "dark_oak_planks" : "dark_oak_slab[type=bottom]");
            else if (i > 2 && i < length - 4 && Canvas.hash(px, pz, 4) > 0) c.set(px, water + 1, pz, load);
        }
        int mx = northSouth ? x : x + length - 5, mz = northSouth ? z + length - 5 : z;
        for (int h = 1; h <= 8; h++) c.set(mx, water + h, mz, h < 8 ? "dark_oak_fence" : "e:ferry_lantern_top");
        if (!sail.isEmpty()) for (int h = 3; h <= 6; h++) for (int j = -2; j <= 2; j++) if (j != 0) c.set(northSouth ? mx + j : mx, water + h, northSouth ? mz : mz + j, h == 3 || Math.abs(j) == 2 && h == 6 ? "white_wool" : sail);
    }
}
