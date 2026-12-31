package eternia.city.harth;

import eternia.city.town.Canvas;
import eternia.city.town.Canvas.Frame;

/**
 * How Harth builds: gathered stone at the foot, boards below, pale ash frames and cream daub above, very steep shingle roofs
 * with a carved leaf at the gable, and a porch on posts, so that nobody waits in the rain. Work happens in open barns.
 */
final class Timber {
    private Timber() {}
    static final String STONE = "e:gathered_stone", MOSSY = "e:mossy_gathered_stone", GREY = "e:weathered_boards", HONEY = "e:honey_boards", UMBER = "e:umber_boards", CARVED = "e:carved_ash", DAUB = "e:cream_daub",
        RUST = "e:rust_shingle", MOSS = "e:moss_shingle", SILVER = "e:silver_shingle", LAMP = "e:hanging_way_lantern", WALK = "e:boardwalk";
    private static final String[] LOWER = {GREY, UMBER, HONEY, "", GREY, STONE, UMBER}, TILES = {RUST, MOSS, SILVER, RUST, MOSS, RUST, SILVER, MOSS}, DOORS = {"birch", "spruce", "jungle", "dark_oak", "oak"};

    /** How one house looks: its boards below (empty for daub), its shutters, its door, its shingles, and whether the roof climbs two blocks at a time. */
    record Style(String lower, String shutters, String door, String tile, boolean steep) {
        static Style of(int n) { return new Style(LOWER[Math.floorMod(n * 3, LOWER.length)], n % 3 == 0 ? "rust" : "fern", DOORS[Math.floorMod(n * 2 + 1, DOORS.length)], TILES[Math.floorMod(n * 5, TILES.length)], n % 4 != 3); }
    }

    // ---- parts ----

    static String stone(Frame f, int a, int h, int b) { return f.hash(a * 3 + h, b * 5 + h, 6) == 0 ? MOSSY : STONE; }
    /** A beam along the front or into the building. */
    static String log(Frame f, boolean along, String wood) { return wood + "[axis=" + ((f.side(along ? 'R' : 'B')) % 2 == 0 ? "z" : "x") + "]"; }
    static final String POST = "stripped_birch_log", DARK = "stripped_dark_oak_log";
    /** Daub in its frame: straight, braced towards the corners, arched under the windows. */
    static String daub(int along, int last, int h) { return along == 0 || along == last ? "e:ash_framed_daub" : h == 0 ? along % 3 == 1 ? "e:ash_arched_daub" : "e:ash_framed_daub" : along == 1 || along == last - 1 ? "e:ash_braced_daub" : (along + h) % 3 == 0 ? "e:ash_framed_daub" : DAUB; }
    static void window(Frame f, int a, int h, int b, char way, String shutters, int tall, boolean box) {
        int da = way == 'L' ? -1 : way == 'R' ? 1 : 0, db = way == 'F' ? -1 : way == 'B' ? 1 : 0;
        for (int i = 0; i < tall; i++) { f.put(a, h + i, b, "glass_pane"); f.add(a + da, h + i, b + db, box && i == 0 ? "e:moss_window_box" : "e:" + shutters + "_leaf_shutters", way); }
    }
    /** How high the roof lies above its eaves, i rows in from the edge. */
    static int rise(int i, boolean steep) { return steep ? i * 2 : i; }
    /** @param deep the ridge runs into the building, so the gable looks at the street. */
    static void roof(Frame f, int eave, boolean deep, int a0, int b0, int a1, int b1, String tile, boolean steep) {
        int span = deep ? a1 - a0 : b1 - b0;
        for (int a = a0; a <= a1; a++) for (int b = b0; b <= b1; b++) {
            int i = deep ? a - a0 : b - b0, up = Math.min(i, span - i), h = eave + rise(up, steep); char way = deep ? i < span - i ? 'R' : 'L' : i < span - i ? 'B' : 'F';
            if (i * 2 == span) { f.put(a, h, b, tile + "_ridge", deep ? 'F' : 'R'); if (steep) f.put(a, h - 1, b, tile + "s"); continue; }
            f.put(a, h, b, tile + "_slope", way); if (steep && up > 0) f.put(a, h - 1, b, tile + "s");
            if (span % 2 == 1 && up == span / 2) f.put(a, h + 1, b, "dark_oak_slab[type=bottom]");
        }
    }
    /** Closes the wall under a gable; {@code b} is its row, h the first block above the walls. */
    static void gable(Frame f, int h, int a0, int a1, int b, Style s, boolean front, boolean boards) {
        int m = (a0 + a1) / 2, wide = a1 - a0;
        for (int a = a0; a <= a1; a++) {
            int top = rise(Math.min(a - a0, a1 - a) + 1, s.steep) - (s.steep ? 2 : 1);
            for (int i = 0; i <= top; i++) f.put(a, h + i, b, boards ? s.lower.isEmpty() ? GREY : s.lower : daub(a - a0, wide, i + 1));
        }
        for (int i = 1; i <= (wide >= 6 && s.steep ? 2 : 1); i++) if (wide >= 5) { f.put(m, h + i, b, "glass_pane"); f.add(m, h + i, b + (front ? -1 : 1), "e:" + s.shutters + "_leaf_shutters", front ? 'F' : 'B'); }
        if (front) f.add(m, h + rise(wide / 2 + 1, s.steep) - 2, b - 1, "e:leaf_gable", 'F');
    }
    static void chimney(Frame f, int a, int b, int to) { for (int h = 1; h <= to; h++) f.put(a, h, b, stone(f, a, h, b)); f.put(a, to + 1, b, "campfire[lit=false]".isEmpty() ? "" : "flower_pot"); }
    static void lamp(Canvas c, int x, int z) {
        int g = c.ground(x, z); if (!c.free(x, g + 1, z)) return;
        c.set(x, g + 1, z, STONE); c.set(x, g + 2, z, "birch_fence"); c.set(x, g + 3, z, "e:way_lantern");
    }
    /** A deck, posts and a low roof in front of the door. Two blocks deep. */
    static void porch(Frame f, Style s, int a0, int a1, int m) {
        for (int a = a0; a <= a1; a++) for (int b = -2; b < 0; b++) {
            f.put(a, 0, b, WALK); f.put(a, 5 + (b == -1 ? 1 : 0), b, s.tile + "_slope", 'B');
            if (b == -2 && (a == a0 || a == a1 || Math.abs(a - m) == 2 && a1 - a0 > 6)) { f.put(a, 1, b, STONE); for (int h = 2; h <= 3; h++) f.put(a, h, b, "birch_fence"); f.put(a, 4, b, CARVED); }
            else if (b == -2) f.put(a, 4, b, a == m ? "e:route_ribbons" : "birch_slab[type=top]", 'F', a == m);
        }
    }

    // ---- a house ----

    /** Stone foot, boards or daub, a floor that leans out over the porch, a roof as steep as a tent. The front is at b=0. */
    static void house(Frame f, int floors, Style s, String floor, boolean porch) {
        int w = f.w, d = f.d, m = w / 2, eave = 5 + 4 * (floors - 1);
        for (int a = 0; a < w; a++) for (int b = 0; b < d; b++) {
            boolean side = a == 0 || a == w - 1, edge = side || b == 0 || b == d - 1, corner = side && (b == 0 || b == d - 1); int along = side ? b : a, last = side ? d - 1 : w - 1;
            f.put(a, 0, b, stone(f, a, 0, b)); f.put(a, 1, b, edge ? stone(f, a, 1, b) : floor);
            for (int h = 2; h <= eave; h++) {
                int up = (h - 1) % 4;
                f.put(a, h, b, !edge ? up == 0 && h < eave ? floor : h == eave ? floor : "air" : up == 0 ? log(f, !side, POST) : corner ? POST : h == 2 ? stone(f, a, h, b) : h < 5 && !s.lower.isEmpty() ? s.lower : daub(along, last, up));
            }
        }
        for (int k = 0; k < floors; k++) {
            int h = 3 + 4 * k;
            for (int a = k == 0 ? 1 : 2; a <= w - 2; a += k == 0 ? w - 3 : 2) if (k > 0 || Math.abs(a - m) > 1) { window(f, a, h, 0, 'F', s.shutters, k > 0 ? 2 : 1, k > 0 && a % 4 == 2); window(f, a, h, d - 1, 'B', s.shutters, 1, false); }
            for (int b = 2; b <= d - 3; b += 3) { window(f, 0, h, b, 'L', s.shutters, 1, k == 0); window(f, w - 1, h, b, 'R', s.shutters, 1, false); }
        }
        gable(f, eave + 1, 0, w - 1, 0, s, true, false); gable(f, eave + 1, 0, w - 1, d - 1, s, false, true);
        roof(f, eave, true, -1, -1, w, d, s.tile, s.steep);
        f.door(m, 0, 2, s.door, false); f.put(m, 1, -1, "e:gathered_stone_steps", 'B');
        if (porch) { porch(f, s, floors > 1 ? 0 : 1, floors > 1 ? w - 1 : w - 2, m); f.put(m, 1, -1, "e:gathered_stone_steps", 'B'); } else f.add(m + 1, 4, -1, "e:wall_way_lantern", 'F');
        if (porch) f.add(m + 1, 3, -1, "e:wall_way_lantern", 'F');
        for (int k = 0; k < floors - 1; k++) {   // stairs along the right wall
            int base = 1 + 4 * k;
            for (int i = 0; i < 4; i++) {
                int b = d - 3 - i; for (int h = base + 1 + i; h <= base + 4; h++) f.put(w - 2, h, b, "air");
                f.put(w - 2, base + 1 + i, b, "birch_stairs", 'F'); if (i > 0) { f.put(w - 2, base + i, b, "birch_slab[type=top]"); f.put(w - 3, base + 5, b + 1, "birch_fence"); }
            }
            f.put(w - 3, base + 5, d - 3, "birch_fence");
        }
        chimney(f, 0, d - 2, eave + rise(w / 2 + 1, s.steep));
    }
    /** What a family owns. {@code n} makes one household unlike the next. */
    static void home(Frame f, int floors, Style s, int n) {
        int w = f.w, d = f.d, m = w / 2;
        f.put(1, 2, d - 2, n % 2 == 0 ? "smoker" : "furnace", 'F'); f.put(2, 2, d - 2, "e:cedar_counter", 'F'); f.put(2, 3, d - 2, n % 3 == 0 ? "e:copper_cookpot" : "e:cutting_board", 'F', n % 3 != 0);
        f.put(m, 2, d - 2, "e:preserve_shelf", 'F'); f.put(m, 3, d - 2, n % 2 == 0 ? "e:preserve_shelf" : "e:spice_jar_tray", 'F'); f.put(1, 4, d - 2, n % 2 == 0 ? "e:hanging_herb_bundle" : "e:kitchen_pot_rack", 'F');
        int t = Math.max(3, d / 2 - 1);
        f.put(1, 2, t, "e:cedar_table"); f.put(1, 3, t, new String[] {"e:bread_crate", "e:ceramic_plate_stack", "e:mushroom_crate", "e:stacked_books", "potted_fern"}[n % 5]); f.put(1, 2, t - 1, "e:cedar_stool"); f.put(1, 2, t + 1, "e:cedar_stool");
        f.put(m, 4, d / 2, LAMP); f.put(m, 2, 2, new String[] {"green_carpet", "orange_carpet", "brown_carpet"}[n % 3]); f.put(m, 2, 3, new String[] {"green_carpet", "orange_carpet", "brown_carpet"}[n % 3]);
        f.add(1, 3, 1, "e:coat_hooks", 'B'); f.put(1, 3, 1, "e:coat_hooks", 'R');
        String[] trade = {"e:wheel_bench", "e:saddle_stand", "loom", "e:candle_rack", "e:letter_rack", "e:seedling_tray", "e:parcel_stack"}; f.put(w - 2, 2, 1, trade[n % trade.length], 'L');
        String[] beds = {"green", "orange", "white", "brown", "lime"};
        for (int k = 1; k < floors; k++) {
            int h = 2 + 4 * k; String bed = beds[(n + k) % beds.length];
            f.bed(1, h, 2, bed, 'F'); if (w > 6) f.bed(3, h, 2, bed, 'F'); f.put(2, h, 1, "e:cedar_drawer_cabinet", 'B'); f.put(2, h + 1, 1, n % 3 == 0 ? "e:way_lantern" : n % 3 == 1 ? "potted_oxeye_daisy" : "e:stacked_books");
            f.put(1, h, d / 2 + 1, "e:blanket_stack", 'R'); f.put(m, h, d - 2, n % 2 == 0 ? "e:writing_desk" : "e:porcelain_washstand", 'F'); f.put(w - 2, h, d - 2, "e:cedar_wardrobe", 'F'); f.put(m, h + 2, d / 2, LAMP);
            f.put(1, h, d - 2, n % 2 == 0 ? "bookshelf" : "barrel[facing=up]");
        }
        if (floors == 1) { f.bed(w - 2, 2, 4, beds[n % beds.length], 'F'); f.put(w - 2, 2, d - 2, "e:cedar_wardrobe", 'F'); f.put(w - 2, 2, d - 3, "e:blanket_stack", 'L'); }
    }

    // ---- larger buildings ----

    /**
     * One tall room under a roof that shows its beams. {@code open}: the front has posts instead of a wall, for carts and work.
     * @param door how many blocks wide the way in is; 2 and 1 have doors
     */
    static void barn(Frame f, int high, Style s, String floor, int door, boolean open, boolean deep) {
        int w = f.w, d = f.d, m = w / 2;
        for (int a = 0; a < w; a++) for (int b = 0; b < d; b++) {
            boolean side = a == 0 || a == w - 1, edge = side || b == 0 || b == d - 1, corner = side && (b == 0 || b == d - 1); int along = side ? b : a, last = side ? d - 1 : w - 1; boolean post = corner || along % 4 == 0 || !side && open && b == 0 && (last - along) % 4 == 0;
            f.put(a, 0, b, stone(f, a, 0, b)); f.put(a, 1, b, edge ? stone(f, a, 1, b) : floor);
            for (int h = 2; h <= high; h++) {
                boolean gap = open && b == 0 && !corner;
                f.put(a, h, b, !edge ? "air" : h == high ? log(f, !side, DARK) : gap ? post ? h == 2 ? STONE : POST : h == high - 1 ? "birch_slab[type=top]" : "air" : post ? POST : h <= 2 ? stone(f, a, h, b) : h < 6 && !s.lower.isEmpty() ? s.lower : daub(along % 4, 4, h % 4));
                if (edge && !gap && !post && along % 4 == 2 && (h == 4 || h == 8 && high > 9)) window(f, a, h, b, b == 0 ? 'F' : b == d - 1 ? 'B' : a == 0 ? 'L' : 'R', s.shutters, 1, h == 4 && b == 0);
            }
        }
        if (deep) { gable(f, high + 1, 0, w - 1, 0, s, true, false); gable(f, high + 1, 0, w - 1, d - 1, s, false, true); }
        else for (int a : new int[] {0, w - 1}) for (int b = 0; b < d; b++) for (int i = 0; i <= rise(Math.min(b, d - 1 - b) + 1, s.steep) - (s.steep ? 2 : 1); i++) f.put(a, high + 1 + i, b, i == 2 && b * 2 == d - 1 ? "glass_pane" : daub(b, d - 1, i + 1));
        roof(f, high, deep, -1, -1, w, d, s.tile, s.steep);
        for (int k = 4; k < (deep ? d : w) - 2; k += 4) {
            for (int i = 1; i < (deep ? w : d) - 1; i++) f.put(deep ? i : k, high, deep ? k : i, log(f, deep, DARK));
            f.put(deep ? m : k, high - 1, deep ? k : d / 2, LAMP);
            for (int i : new int[] {1, (deep ? w : d) - 2}) f.put(deep ? i : k, high - 1, deep ? k : i, "birch_stairs[half=top,facing=" + Canvas.SIDE[f.side(deep ? i == 1 ? 'L' : 'R' : i == 1 ? 'F' : 'B')] + "]");
        }
        for (int a = m - door / 2; a < m - door / 2 + door; a++) {
            for (int h = 2; h <= 4; h++) { f.put(a, h, 0, "air"); if (h > 1 && !f.free(a, h, -1)) f.put(a, h, -1, "air"); }
            f.put(a, 1, 0, STONE); f.put(a, 1, -1, "e:gathered_stone_steps", 'B');
        }
        if (door == 2) { f.door(m - 1, 0, 2, s.door, false); f.door(m, 0, 2, s.door, true); for (int a : new int[] {m - 1, m}) f.put(a, 4, 0, "glass_pane"); }
        if (door == 1) { f.door(m, 0, 2, s.door, false); f.put(m, 4, 0, "glass_pane"); }
    }
    static void awning(Frame f, int a0, int a1, int h) { for (int a = a0; a <= a1; a++) if (f.free(a, h, -1) || f.c.get(f.x(a, -1), f.base + h, f.z(a, -1)).contains("shutters")) f.put(a, h, -1, "e:fern_awning", 'F'); }

    // ---- outdoors ----

    /** A cart with a load; it stands along x or along z. */
    static void cart(Canvas c, int x, int z, boolean alongX, String load) {
        int g = c.ground(x, z);
        for (int i = 0; i < 4; i++) for (int j = 0; j < 2; j++) { int px = alongX ? x + i : x + j, pz = alongX ? z + j : z + i; if (!c.in(px, pz) || !c.free(px, g + 1, pz) || c.ground(px, pz) != g || c.get(px, g, pz).equals("water")) return; }
        for (int i = 0; i < 4; i++) for (int j = 0; j < 2; j++) {
            int px = alongX ? x + i : x + j, pz = alongX ? z + j : z + i; c.street(px, pz, false);
            if (i == 3) { if (j == 0) c.set(px, g + 1, pz, "birch_fence"); continue; }
            c.set(px, g + 1, pz, HONEY); if (i < 2) c.set(px, g + 2, pz, load + (load.endsWith("_stack") ? "[facing=" + (alongX ? "north" : "east") + "]" : ""));
        }
        for (int j : new int[] {-1, 2}) { int px = alongX ? x + 1 : x + j, pz = alongX ? z + j : z + 1; if (c.ground(px, pz) == g) c.add(px, g + 1, pz, "e:cart_wheel[facing=" + (alongX ? j < 0 ? "north" : "south" : j < 0 ? "west" : "east") + "]"); }
    }
    /** 0 oak, 1 birch, 2 pale ash with an open crown, 3 golden and 4 red poplar, 5 spruce, 6 apple, 7 a coppiced clump. */
    static boolean tree(Canvas c, int x, int z, int kind) {
        int g = c.ground(x, z), r0 = kind == 3 || kind == 4 || kind == 6 ? 1 : 2;
        if (!c.in(x - 3, z - 3) || !c.in(x + 3, z + 3) || !c.free(x, g + 1, z) || c.street(x, z)) return false;
        for (int dx = -r0; dx <= r0; dx++) for (int dz = -r0; dz <= r0; dz++) for (int h = 3; h <= 7; h += 2) if (!c.free(x + dx, g + h, z + dz)) return false;
        String log = switch (kind) { case 1, 2, 7 -> "birch_log"; case 5 -> "spruce_log"; default -> "oak_log"; }, leaf = switch (kind) { case 1 -> "birch_leaves"; case 2, 7 -> "azalea_leaves"; case 3 -> "yellow_poplar_leaves"; case 4 -> "red_poplar_leaves"; case 5 -> "spruce_leaves"; case 6 -> "flowering_azalea_leaves"; default -> "oak_leaves"; } + "[persistent=true]";
        int n = Canvas.hash(x, z, 3), tall = switch (kind) { case 0 -> 5 + n; case 1 -> 7 + n; case 2 -> 8 + n; case 3, 4 -> 8 + n; case 5 -> 9 + n; case 6 -> 3; default -> 3; };
        if (kind == 7) {   // cut to the stump every few years, and grown again as many thin stems
            c.set(x, g + 1, z, "stripped_birch_wood"); for (int i = 0; i < 4; i++) { int px = x + Canvas.DX[i], pz = z + Canvas.DZ[i]; for (int h = 1; h <= 3 + (n + i) % 3; h++) c.add(px, c.ground(px, pz) + h, pz, "birch_fence"); }
            for (int dx = -2; dx <= 2; dx++) for (int dz = -2; dz <= 2; dz++) for (int h = 5; h <= 6; h++) if (Math.abs(dx) + Math.abs(dz) < 9 - h && Canvas.hash(x + dx, z + dz + h, 4) > 0) c.add(x + dx, g + h, z + dz, "birch_leaves[persistent=true]");
            return true;
        }
        for (int h = 1; h <= tall; h++) c.set(x, g + h, z, log);
        if (kind == 5) { for (int h = 3; h <= tall + 2; h++) { int r = h > tall ? h == tall + 2 ? 0 : 1 : Math.max(1, Math.min(3, (tall + 2 - h) / 2 - (h % 2 == 0 ? 1 : 0))); for (int dx = -r; dx <= r; dx++) for (int dz = -r; dz <= r; dz++) if (dx * dx + dz * dz <= r * r + 1 - Canvas.hash(x + dx, z + dz + h, 2)) c.add(x + dx, g + h, z + dz, leaf); } return true; }
        if (kind == 3 || kind == 4) { for (int h = 3; h <= tall + 3; h++) for (int dx = -2; dx <= 2; dx++) for (int dz = -2; dz <= 2; dz++) { int far = Math.abs(dx) + Math.abs(dz); if (far <= (h < 5 || h > tall ? h > tall + 2 ? 0 : 1 : 2) && Canvas.hash(x + dx * h, z + dz, 5) > 0) c.add(x + dx, g + h, z + dz, leaf); } return true; }
        int low = kind == 1 ? tall - 4 : kind == 2 ? tall - 3 : tall - 2, r = kind == 0 ? 3 : 2;
        for (int h = low; h <= tall + 2; h++) for (int dx = -r - 1; dx <= r + 1; dx++) for (int dz = -r - 1; dz <= r + 1; dz++) {
            double mid = (low + tall + 2) / 2.0, up = (h - mid) / ((tall + 3 - low) / 2.0), far = (dx * dx + dz * dz) / (double) ((r + .4) * (r + .4)) + up * up;
            if (far <= 1.05 - Canvas.hash(x + dx * 3 + h, z + dz * 5, 5) * .06) c.add(x + dx, g + h, z + dz, leaf);
        }
        if (kind == 0) for (int i = 0; i < 4; i++) if (Canvas.hash(x + i, z, 3) == 0) { int px = x + Canvas.DX[i], pz = z + Canvas.DZ[i]; if (c.ground(px, pz) == g && !c.street(px, pz)) c.add(px, g + 1, pz, "oak_wood"); }
        return true;
    }
}
