package eternia.city.serevan;

import eternia.city.town.Canvas;
import eternia.city.town.Canvas.Frame;

/**
 * How Serevan builds: dark stone of the pass, laid in three different ages and mended wherever it had to be; warm plaster between
 * pine beams above it; a timber gallery under the eaves, where washing, quilts and neighbours hang out; slate on top, blue, plum or
 * still white from the last snow. No two houses were repaired in the same year.
 */
final class Masonry {
    private Masonry() {}
    static final String STONE = "e:pass_stone", OLD = "e:old_pass_stone", MENDED = "e:mended_pass_stone", HEWN = "e:hewn_pass_stone", SHIELD = "e:shield_stone", PINE = "e:gallery_pine", BEAM = "e:painted_beam", PLASTER = "e:hearth_plaster",
        NIGHT = "e:night_slate", PLUM = "e:plum_slate", SNOW = "e:snowy_slate", LAMP = "e:hanging_refuge_lantern", GLOW = "e:refuge_window", POST = "stripped_spruce_log", DARK = "stripped_dark_oak_log";
    private static final String[] TILES = {NIGHT, PLUM, NIGHT, SNOW, NIGHT, PLUM, SNOW}, DOORS = {"spruce", "dark_oak", "mangrove", "spruce", "crimson"}, UPPER = {"", "", "e:wine_boards", "", "e:night_boards", PINE};

    /** How one house looks: which age its wall is from, what is above the stone (empty for plaster), its shutters, door and slates, where its ridge runs, and whether it has a gallery. */
    record Style(int age, String upper, String shutters, String door, String tile, boolean deep, boolean gallery) {
        static Style of(int n) { return new Style(Math.floorMod(n * 2 + n / 3, 3), UPPER[Math.floorMod(n * 5, UPPER.length)], n % 2 == 0 ? "wine" : "night", DOORS[Math.floorMod(n * 3, DOORS.length)], TILES[Math.floorMod(n * 4 + 1, TILES.length)], n % 3 != 1, n % 5 != 4); }
    }

    // ---- parts ----

    /** Stone of one age: 0 the first wall, 1 the first winters, 2 mended in patches as wide as a frost crack. */
    static String stone(int x, int y, int z, int age) {
        int k = Canvas.hash(x * 3 + y, z * 5 + y * 7, 10), patch = Canvas.hash(Math.floorDiv(x + y / 2, 4), Math.floorDiv(z, 4) * 31 + Math.floorDiv(y, 3), 7);
        return switch (age) { case 0 -> k < 7 ? OLD : STONE; case 1 -> k == 0 ? OLD : patch == 0 ? MENDED : STONE; default -> patch < 3 ? k < 8 ? MENDED : STONE : k == 0 ? OLD : STONE; };
    }
    static String stone(Frame f, int a, int h, int b, int age) { return stone(f.x(a, b), f.base + h, f.z(a, b), age); }
    static String log(Frame f, boolean along, String wood) { return wood + "[axis=" + (f.side(along ? 'R' : 'B') % 2 == 0 ? "z" : "x") + "]"; }
    static String plaster(int along, int last, int h) { return along == 0 || along == last ? "e:pine_framed_plaster" : along == 1 || along == last - 1 ? "e:pine_crossed_plaster" : (along * 3 + h) % 7 == 0 ? "e:stitched_plaster" : (along + h) % 3 == 0 ? "e:pine_framed_plaster" : PLASTER; }
    /** @param lit someone is home: the pane glows */
    static void window(Frame f, int a, int h, int b, char way, String shutters, boolean lit, boolean box) {
        int da = way == 'L' ? -1 : way == 'R' ? 1 : 0, db = way == 'F' ? -1 : way == 'B' ? 1 : 0;
        if (lit) f.put(a, h, b, GLOW); else f.put(a, h, b, "glass_pane"); f.add(a + da, h, b + db, box ? "e:winter_flower_box" : "e:" + shutters + "_thick_shutters", way);
    }
    /**
     * A slate roof over a0..a1 and b0..b1 (the eaves), and the wall under it: every cell of {@code f}'s own outline is closed up to the slates.
     * @param deep the ridge runs into the building, so the gable looks at the street
     */
    static void roof(Frame f, int eave, Style s, int a0, int b0, int a1, int b1) {
        int span = s.deep ? a1 - a0 : b1 - b0, w = f.w, d = f.d;
        for (int a = a0; a <= a1; a++) for (int b = b0; b <= b1; b++) {
            int i = s.deep ? a - a0 : b - b0, up = Math.min(i, span - i), h = eave + up; char way = s.deep ? i < span - i ? 'R' : 'L' : i < span - i ? 'B' : 'F';
            boolean in = a >= 0 && b >= 0 && a < w && b < d, edge = in && (a == 0 || a == w - 1 || b == 0 || b == d - 1);
            if (edge) for (int k = eave + 1; k < h; k++) { boolean front = b == 0 || b == d - 1; f.put(a, k, b, s.upper.isEmpty() ? plaster(front ? a : b, front ? w - 1 : d - 1, k) : s.upper); }
            else if (in) for (int k = eave + 1; k < h; k++) f.put(a, k, b, "air");
            if (i * 2 == span) f.put(a, h, b, s.tile + "_ridge", s.deep ? 'F' : 'R'); else { f.put(a, h, b, s.tile + "_slope", way); if (i * 2 == span - 1 || i * 2 == span + 1) f.add(a, h + 1, b, "deepslate_tile_slab[type=bottom]"); }
        }
        if (s.deep) { int m = w / 2, top = eave + span / 2 - 1; if (top > eave + 2) { window(f, m, top - 1, 0, 'F', s.shutters, true, false); f.put(m, top - 1, d - 1, GLOW); } }
    }
    static void chimney(Frame f, int a, int b, int to) { for (int h = 1; h <= to; h++) f.put(a, h, b, h > to - 2 ? "e:hearth_brick" : stone(f, a, h, b, 2)); f.put(a, to + 1, b, "campfire[lit=true]"); }
    static void lamp(Canvas c, int x, int z) {
        int g = c.ground(x, z); if (!c.free(x, g + 1, z)) return;
        c.set(x, g + 1, z, STONE); c.set(x, g + 2, z, "cobbled_deepslate_wall"); c.set(x, g + 3, z, "e:refuge_lantern");
    }

    // ---- a house ----

    /** Stone below, plaster or boards above, a gallery on posts before the upper floor. The front is at b=0; the gallery reaches to b=-2. */
    static void house(Frame f, int floors, Style s, String floor) {
        int w = f.w, d = f.d, m = w / 2, eave = 5 + 4 * (floors - 1); boolean gallery = s.gallery && floors > 1;
        for (int a = 0; a < w; a++) for (int b = 0; b < d; b++) {
            boolean side = a == 0 || a == w - 1, edge = side || b == 0 || b == d - 1, corner = side && (b == 0 || b == d - 1); int along = side ? b : a, last = side ? d - 1 : w - 1;
            f.put(a, 0, b, stone(f, a, 0, b, s.age)); f.put(a, 1, b, edge ? stone(f, a, 1, b, s.age) : floor);
            for (int h = 2; h <= eave; h++) {
                int up = (h - 1) % 4;
                f.put(a, h, b, !edge ? up == 0 && h < eave ? floor : h == eave ? floor : "air" : up == 0 ? side || h < eave ? log(f, !side, DARK) : BEAM : h < 5 ? corner ? HEWN : stone(f, a, h, b, s.age) : corner ? POST : s.upper.isEmpty() ? plaster(along, last, h) : s.upper);
            }
        }
        for (int k = 0; k < floors; k++) {
            int h = 3 + 4 * k;
            for (int a : new int[] {1, w - 2}) { window(f, a, h, 0, 'F', s.shutters, (a + k + f.x0) % 3 == 0, k == 0); window(f, a, h, d - 1, 'B', s.shutters, false, false); }
            if (w > 7 && k > 0) for (int a : new int[] {m - 2, m + 2}) if (a > 1 && a < w - 2) window(f, a, h, 0, 'F', s.shutters, true, false);
            for (int b = 2; b <= d - 3; b += 3) { window(f, 0, h, b, 'L', s.shutters, (b + k) % 4 == 0, k > 0); window(f, w - 1, h, b, 'R', s.shutters, k > 0 && b == 2, false); }
        }
        roof(f, eave, s, -1, gallery ? -3 : -1, w, d);
        f.door(m, 0, 2, s.door, false); f.put(m, 1, -1, "e:pass_stone_steps", 'B');
        if (gallery) {
            for (int a = 0; a < w; a++) {
                f.put(a, 5, -1, PINE); f.put(a, 5, -2, BEAM); boolean end = a == 0 || a == w - 1; int top = s.deep ? eave + Math.min(a + 1, w - a) : eave + 1;
                if (end) { f.put(a, 1, -2, HEWN); for (int h = 2; h <= 4; h++) f.put(a, h, -2, "spruce_fence"); for (int h = 6; h < top; h++) f.put(a, h, -2, "spruce_fence"); f.put(a, 6, -1, "e:gallery_rail", a == 0 ? 'L' : 'R'); }
                else f.put(a, 6, -2, "e:gallery_rail", 'F');
            }
            f.door(m, 0, 6, s.door, false); int q = f.hash(3, 5, 5); String quilt = q < 2 ? "e:wine_wall_quilt" : "e:night_wall_quilt"; if (q < 4) f.put(q % 2 == 0 ? 1 : w - 2, 5, -3, quilt, 'F'); f.put(m + 1, 4, -1, LAMP);
        } else f.add(m + 1, 4, -1, "e:wall_refuge_lantern", 'F');
        for (int k = 0; k < floors - 1; k++) {   // stairs along the right wall
            int base = 1 + 4 * k;
            for (int i = 0; i < 4; i++) {
                int b = d - 3 - i; for (int h = base + 1 + i; h <= base + 4; h++) f.put(w - 2, h, b, "air");
                f.put(w - 2, base + 1 + i, b, "spruce_stairs", 'F'); if (i > 0) { f.put(w - 2, base + i, b, "spruce_slab[type=top]"); f.put(w - 3, base + 5, b + 1, "spruce_fence"); }
            }
            f.put(w - 3, base + 5, d - 3, "spruce_fence");
        }
        chimney(f, 0, d - 2, eave + (s.deep ? w / 2 : d / 2) + 1);
    }
    /** What a family owns. {@code n} makes one household unlike the next. */
    static void home(Frame f, int floors, int n) {
        int w = f.w, d = f.d, m = w / 2; String[] rugs = {"red_carpet", "blue_carpet", "brown_carpet"};
        f.put(1, 2, d - 2, n % 2 == 0 ? "smoker" : "furnace", 'F'); f.put(2, 2, d - 2, "e:cedar_counter", 'F'); f.put(2, 3, d - 2, n % 3 == 0 ? "e:copper_cookpot" : "e:cutting_board", 'F', n % 3 != 0);
        f.put(m, 2, d - 2, n % 2 == 0 ? "e:firewood_rack" : "e:ration_shelf", 'F'); f.put(m, 3, d - 2, n % 2 == 0 ? "e:spice_jar_tray" : "e:preserve_shelf", 'F'); f.put(1, 4, d - 2, n % 2 == 0 ? "e:hanging_herb_bundle" : "e:kitchen_pot_rack", 'F');
        int t = Math.max(3, d / 2 - 1);
        f.put(1, 2, t, "e:cedar_table"); f.put(1, 3, t, new String[] {"e:bread_crate", "e:ceramic_plate_stack", "e:stacked_books", "e:memory_lamp", "potted_blue_orchid"}[n % 5]); f.put(1, 2, t - 1, "e:cedar_stool"); f.put(1, 2, t + 1, "e:cedar_stool");
        f.put(m, 4, d / 2, LAMP); f.put(m, 2, 2, rugs[n % 3]); f.put(m, 2, 3, rugs[n % 3]);
        f.put(1, 3, 1, "e:cloak_hooks", 'R'); f.put(1, 2, 1, "e:drying_boots", 'R');
        String[] trade = {"loom", "e:toy_shelf", "e:cheese_rack", "e:saddle_stand", "e:letter_rack", "e:rope_and_hook", "e:winter_parcels"}; f.put(w - 2, 2, 1, trade[n % trade.length], 'L');
        String[] beds = {"red", "blue", "white", "brown", "light_blue"};
        for (int k = 1; k < floors; k++) {
            int h = 2 + 4 * k; String bed = beds[(n + k) % beds.length];
            f.bed(1, h, 2, bed, 'F'); if (w > 6) f.bed(3 == m ? 2 : 3, h, 2, bed, 'F'); f.put(1, h + 1, d / 2 + 1, n % 2 == 0 ? "e:wine_wall_quilt" : "e:night_wall_quilt", 'R');
            f.put(1, h, d / 2 + 1, "e:quilt_stack", 'R'); f.put(m, h, d - 2, n % 2 == 0 ? "e:writing_desk" : "e:porcelain_washstand", 'F'); f.put(w - 2, h, d - 2, "e:cedar_wardrobe", 'F'); f.put(m, h + 2, d / 2, LAMP);
            f.put(1, h, d - 2, n % 2 == 0 ? "bookshelf" : "barrel[facing=up]"); f.put(w - 2, h, 1, n % 3 == 0 ? "e:toy_shelf" : "e:cedar_drawer_cabinet", 'L');
        }
        if (floors == 1) { f.bed(w - 2, 2, 4, beds[n % beds.length], 'F'); f.put(w - 2, 2, d - 2, "e:cedar_wardrobe", 'F'); f.put(w - 2, 2, d - 3, "e:quilt_stack", 'L'); f.put(w - 2, 3, 6, n % 2 == 0 ? "e:wine_wall_quilt" : "e:night_wall_quilt", 'L'); }
    }

    // ---- larger buildings ----

    /**
     * One tall room under dark beams, with piers of hewn stone. {@code open}: the front is an arcade, for wagons and work.
     * @param door how many blocks wide the way in is; 2 and 1 have doors
     */
    static void hall(Frame f, int high, Style s, String floor, int door, boolean open) {
        int w = f.w, d = f.d, m = w / 2;
        for (int a = 0; a < w; a++) for (int b = 0; b < d; b++) {
            boolean side = a == 0 || a == w - 1, edge = side || b == 0 || b == d - 1, corner = side && (b == 0 || b == d - 1); int along = side ? b : a, last = side ? d - 1 : w - 1; boolean pier = corner || along % 4 == 0 || !side && open && b == 0 && (last - along) % 4 == 0;
            f.put(a, 0, b, stone(f, a, 0, b, s.age)); f.put(a, 1, b, edge ? stone(f, a, 1, b, s.age) : floor);
            for (int h = 2; h <= high; h++) {
                boolean gap = open && b == 0 && !corner;
                f.put(a, h, b, !edge ? h == high && s.age == 9 ? floor : "air" : h == high ? BEAM : gap ? pier ? HEWN : h == high - 1 ? "cobbled_deepslate_slab[type=top]" : "air" : pier ? HEWN : h > 5 && !s.upper.isEmpty() ? s.upper : h > 5 ? plaster(along % 4, 4, h) : stone(f, a, h, b, s.age));
                if (edge && !gap && !pier && along % 4 == 2 && (h == 4 || h == 8 && high > 9)) window(f, a, h, b, b == 0 ? 'F' : b == d - 1 ? 'B' : a == 0 ? 'L' : 'R', s.shutters, (a + b) % 3 != 0, h == 4 && b == 0);
            }
        }
        roof(f, high, s, -1, -1, w, d);
        int len = s.deep ? d : w, wide = s.deep ? w : d;
        for (int k = 4; k < len - 2; k += 4) {
            for (int i = 1; i < wide - 1; i++) f.put(s.deep ? i : k, high, s.deep ? k : i, log(f, s.deep, DARK));
            f.put(s.deep ? m : k, high - 1, s.deep ? k : d / 2, LAMP);
            for (int i : new int[] {1, wide - 2}) f.put(s.deep ? i : k, high - 1, s.deep ? k : i, "spruce_stairs[half=top,facing=" + Canvas.SIDE[f.side(s.deep ? i == 1 ? 'L' : 'R' : i == 1 ? 'F' : 'B')] + "]");
        }
        for (int a = m - door / 2; a < m - door / 2 + door; a++) {
            for (int h = 2; h <= 4; h++) { f.put(a, h, 0, "air"); if (!f.free(a, h, -1)) f.put(a, h, -1, "air"); }
            f.put(a, 1, 0, HEWN); f.put(a, 1, -1, "e:pass_stone_steps", 'B');
        }
        if (door == 2) { f.door(m - 1, 0, 2, s.door, false); f.door(m, 0, 2, s.door, true); for (int a : new int[] {m - 1, m}) f.put(a, 4, 0, GLOW); }
        if (door == 1) { f.door(m, 0, 2, s.door, false); f.put(m, 4, 0, GLOW); }
    }
    static void awning(Frame f, int a0, int a1, int h) { for (int a = a0; a <= a1; a++) if (f.free(a, h, -1) || f.c.get(f.x(a, -1), f.base + h, f.z(a, -1)).contains("shutters")) f.put(a, h, -1, "e:wine_awning", 'F'); }
    /** A steep cap of slates over a square. {@code r} reaches past the walls; every row climbs {@code step} blocks. */
    static void cap(Canvas c, int x, int z, int r, int y, int step, String tile) {
        for (int i = 0; i <= r; i++) for (int k = 0; k < step; k++) for (int dx = -(r - i); dx <= r - i; dx++) for (int dz = -(r - i); dz <= r - i; dz++) {
            if (Math.max(Math.abs(dx), Math.abs(dz)) != r - i) continue;
            boolean top = k == step - 1; String way = Math.abs(dx) >= Math.abs(dz) ? dx < 0 ? "east" : "west" : dz < 0 ? "south" : "north";
            c.set(x + dx, y + i * step + k, z + dz, i == r ? HEWN : top ? tile + "_slope[facing=" + way + "]" : tile + "s");
        }
        c.set(x, y + (r + 1) * step, z, "lightning_rod[facing=up]");
    }

    // ---- outdoors ----

    /** A cart with a load; it stands along x or along z. */
    static void cart(Canvas c, int x, int z, boolean alongX, String load) {
        int g = c.ground(x, z);
        for (int i = 0; i < 4; i++) for (int j = 0; j < 2; j++) { int px = alongX ? x + i : x + j, pz = alongX ? z + j : z + i; if (!c.in(px, pz) || !c.free(px, g + 1, pz) || c.ground(px, pz) != g) return; }
        for (int i = 0; i < 4; i++) for (int j = 0; j < 2; j++) {
            int px = alongX ? x + i : x + j, pz = alongX ? z + j : z + i; c.street(px, pz, false);
            if (i == 3) { if (j == 0) c.set(px, g + 1, pz, "spruce_fence"); continue; }
            c.set(px, g + 1, pz, PINE); if (i < 2) c.set(px, g + 2, pz, load);
        }
        for (int j : new int[] {-1, 2}) { int px = alongX ? x + 1 : x + j, pz = alongX ? z + j : z + 1; if (c.ground(px, pz) == g) c.add(px, g + 1, pz, "e:cart_wheel[facing=" + (alongX ? j < 0 ? "north" : "south" : j < 0 ? "west" : "east") + "]"); }
    }
    /** 0 a tall spruce, 1 a small one that the wind keeps small, 2 birch, 3 rowan with red leaves, 4 a pine with a bare foot. */
    static boolean tree(Canvas c, int x, int z, int kind) {
        int g = c.ground(x, z), r0 = kind == 1 || kind == 3 ? 1 : 2, n = Canvas.hash(x, z, 4);
        if (!c.in(x - 3, z - 3) || !c.in(x + 3, z + 3) || !c.free(x, g + 1, z) || c.street(x, z) || g > 36) return false;
        for (int dx = -r0; dx <= r0; dx++) for (int dz = -r0; dz <= r0; dz++) for (int h = 3; h <= 7; h += 2) if (!c.free(x + dx, g + h, z + dz)) return false;
        String log = kind == 2 ? "birch_log" : kind == 3 ? "oak_log" : "spruce_log", leaf = (kind == 2 ? "birch_leaves" : kind == 3 ? "red_poplar_leaves" : "spruce_leaves") + "[persistent=true]"; int tall = kind == 0 ? 10 + n : kind == 1 ? 4 + n / 2 : kind == 4 ? 11 + n : 6 + n / 2;
        for (int h = 1; h <= tall; h++) c.set(x, g + h, z, log);
        for (int h = kind == 4 ? tall - 5 : kind == 0 ? 3 : 2; h <= tall + 2; h++) {
            int left = tall + 2 - h, r = kind == 2 || kind == 3 ? h < tall - 2 ? 0 : left == 0 ? 1 : 2 : left == 0 ? 0 : left == 1 ? 1 : Math.max(1, Math.min(kind == 1 ? 2 : 3, (left + 1) / 2 - (h % 2 == 0 ? 1 : 0)));
            for (int dx = -r; dx <= r; dx++) for (int dz = -r; dz <= r; dz++) if ((r > 0 || left == 0) && dx * dx + dz * dz <= r * r + 1 - Canvas.hash(x + dx, z + dz + h, 2)) { c.add(x + dx, g + h, z + dz, leaf); }
        }
        return true;
    }
}
