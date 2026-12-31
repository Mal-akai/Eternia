package eternia.city.keldran;

import eternia.city.town.Canvas;
import eternia.city.town.Canvas.Frame;

/**
 * How Keldran builds: a heavy ground floor of basalt, shale or fieldstone, a timber floor that leans out over the step, a low
 * roof of clay tiles that grows moss on its shaded side, and a chimney wider than it needs to be. Nothing is grand, and
 * everything is mended.
 */
final class Hearth {
    private Hearth() {}
    static final String BASALT = "e:basalt_ashlar", MOSSY = "e:mossy_basalt_ashlar", SHALE = "e:shale_wall", FIELD = "e:fieldstone", KILN = "e:kiln_brick", CINDER = "e:cinder_paving",
        HONEY = "e:honey_planks", SMOKED = "e:smoked_planks", STRAP = "e:strapped_timber", SMOKE = "e:smoke", OXIDE = "e:oxide", LAMP = "e:hanging_miners_lamp", BEAM = "stripped_dark_oak_log";
    static final int SIDE = 0, GABLE = 1, CROSS = 2;
    private static final String[][] FACES = {{FIELD, SMOKE, "oxide"}, {SHALE, HONEY, "oxide"}, {BASALT, SMOKE, "amber"}, {FIELD, OXIDE, "amber"}, {SHALE, SMOKE, "amber"}, {BASALT, OXIDE, "amber"}, {FIELD, SMOKED, "amber"}, {SHALE, OXIDE, "amber"}, {BASALT, HONEY, "oxide"}, {FIELD, SMOKE, "amber"}, {SHALE, SMOKED, "oxide"}};
    private static final String[] DOORS = {"dark_oak", "spruce", "mangrove", "dark_oak", "oak"}, ROOFS = {"clay", "clay", "mossy", "clay", "mossy", "sooty"};

    /** One house: its stone, its upper floor, the colour of its shutters, its door, and what lies on the roof. */
    record Style(String lower, String upper, String shutter, String door, int top, String roof) {
        static Style of(int n) { var f = FACES[Math.floorMod(n * 4, FACES.length)]; return new Style(f[0], f[1], f[2], DOORS[Math.floorMod(n * 2 + 1, DOORS.length)], new int[] {SIDE, GABLE, SIDE, CROSS, GABLE}[Math.floorMod(n, 5)], ROOFS[Math.floorMod(n * 5 + 1, ROOFS.length)]); }
        String tiles() { return roof.equals("clay") ? "e:clay_tiles" : "e:" + roof + "_clay_tiles"; }
        String slope() { return roof.equals("clay") ? "e:clay_tile_slope" : "e:" + roof + "_clay_tile_slope"; }
        Style top(int kind) { return new Style(lower, upper, shutter, door, kind, roof); }
    }

    // ---- parts ----

    /** What a wall is made of at this spot: corners of basalt below, framed plaster with a brace here and there above. */
    static String wall(Frame f, int a, int h, int b, String of, boolean corner) {
        int k = f.hash(a * 5 + h * 3, b * 7 + h, 12);
        if (of.equals(SMOKE) || of.equals(OXIDE)) return corner ? STRAP : of + (k < 3 ? "_braced_plaster" : k == 3 && of.equals(SMOKE) ? "_crossed_plaster" : "_framed_plaster");
        if (of.equals(HONEY) || of.equals(SMOKED)) return corner ? STRAP : of;
        if (corner && !of.equals(BASALT)) return BASALT;
        return of.equals(BASALT) && k == 0 && h < 4 ? MOSSY : of;
    }
    static void window(Frame f, int a, int h, int b, char way, String shutter, int tall) {
        int da = way == 'L' ? -1 : way == 'R' ? 1 : 0, db = way == 'F' ? -1 : way == 'B' ? 1 : 0;
        for (int i = 0; i < tall; i++) { f.put(a, h + i, b, "glass_pane"); f.add(a + da, h + i, b + db, "e:" + shutter + "_shutters", way); }
    }
    /** The shaded side of any roof, and its foot, grow moss first. */
    private static String tile(Frame f, int a, int b, Style s, boolean slope) {
        boolean moss = s.roof.equals("clay") && f.hash(a / 2, b / 2 + 40, 6) == 0;
        return moss ? slope ? "e:mossy_clay_tile_slope" : "e:mossy_clay_tiles" : slope ? s.slope() : s.tiles();
    }
    /** A roof over a0..a1, b0..b1 whose lowest row lies at {@code low}. {@code deep}: the ridge runs into the building. It is cut off flat {@code high} rows up. */
    static void roof(Frame f, int low, boolean deep, int a0, int b0, int a1, int b1, Style s, int high) {
        int span = deep ? a1 - a0 : b1 - b0;
        for (int a = a0; a <= a1; a++) for (int b = b0; b <= b1; b++) {
            int i = deep ? a - a0 : b - b0, up = Math.min(i, span - i);
            if (up >= high) { f.put(a, low + high, b, tile(f, a, b, s, false)); if (up == high) { f.put(a, low + high, b, tile(f, a, b, s, true), deep ? i < span - i ? 'R' : 'L' : i < span - i ? 'B' : 'F'); } continue; }
            int h = low + up;
            if (i * 2 == span) f.put(a, h, b, "e:clay_tile_ridge", deep ? 'F' : 'R');
            else f.put(a, h, b, tile(f, a, b, s, true), deep ? i < span - i ? 'R' : 'L' : i < span - i ? 'B' : 'F');
            if (span % 2 == 1 && (i == span / 2 || i == span / 2 + 1)) f.put(a, h + 1, b, "dark_oak_slab[type=bottom]");
        }
    }
    /** Closes a building above its walls; {@code h} is the row on top of them, {@code front} how far the upper floor leans out. */
    static void top(Frame f, int h, Style s, int front) {
        int w = f.w, d = f.d, m = w / 2, b0 = -front; String up = s.upper;
        if (s.top == GABLE) {
            for (int b : new int[] {b0, d - 1}) for (int a = 1; a < w - 1; a++) for (int i = 0; i < Math.min(a, w - 1 - a); i++) f.put(a, h + i, b, i == 1 && a == m && w % 2 == 1 && w > 6 ? "glass_pane" : wall(f, a, h + i, b, up, false));
            roof(f, h, true, 0, b0 - 1, w - 1, d, s, 99);
            f.add(m, h + (w - 1) / 2 - 1, b0 - 1, "e:oak_gable_beam", 'F');
            return;
        }
        int span = d + 1 + front;
        for (int a : new int[] {0, w - 1}) for (int b = b0; b < d; b++) for (int i = 0; i < Math.min(b - b0 + 1, d - b); i++) f.put(a, h - 1 + i, b, i == 0 ? STRAP : wall(f, a, h + i, b, up, false));
        roof(f, h - 1, false, 0, b0 - 1, w - 1, d, s, 99);
        for (int a = 0; a < w; a++) for (int b : new int[] {b0, d - 1}) { f.put(a, h - 1, b, STRAP); f.put(a, h, b, tile(f, a, b, s, true), b == b0 ? 'B' : 'F'); }
        for (int a = 0; a < w; a++) f.add(a, h - 2, b0 - 1, "e:copper_gutter", 'F');   // the rain goes where it is wanted
        if (s.top == CROSS && w >= 6) {   // a gable of its own looks out over the street
            int half = Math.min(3, m - 1);
            for (int b = b0; b <= b0 + Math.min(half + 1, span / 2 - 1); b++) for (int a = m - half; a <= m + half; a++) {
                int i = half - Math.abs(a - m);
                if (b == b0) for (int k = 0; k <= i; k++) f.put(a, h + k, b, k == 1 && a == m ? "glass_pane" : wall(f, a, h + k, b, up, false));
                else for (int k = 0; k <= i; k++) if (h + k > h - 1 + b - b0 + 1) f.put(a, h + k, b, "air");
            }
            for (int b = b0 - 1; b <= b0 + half + 1; b++) for (int a = m - half; a <= m + half; a++) { int i = half - Math.abs(a - m); if (h + i >= h - 1 + b - b0 + 1) { if (a == m) f.put(a, h + i + 1, b, "e:clay_tile_ridge", 'F'); else f.put(a, h + i + 1, b, tile(f, a, b, s, true), a < m ? 'R' : 'L'); } }
            for (int a = m - half; a <= m + half; a++) f.put(a, h - 1, b0, STRAP);
        }
    }
    /** Two blocks wide, of whatever was left over from the forge, with a pot on it. */
    static void chimney(Frame f, int a, int b, int wide, int from, int to) {
        for (int i = 0; i < wide; i++) { for (int h = from; h <= to; h++) f.put(a, h, b + i, h == to ? BASALT : f.hash(a + h, b + i, 4) == 0 ? BASALT : KILN); f.put(a, to + 1, b + i, i == 0 ? "e:smoke_pot" : "cobbled_deepslate_slab[type=bottom]"); }
    }
    /** A stack with a fire in it: three by three, hollow, and it smokes. */
    static void stack(Frame f, int a, int b, int from, int to) {
        for (int x = -1; x <= 1; x++) for (int y = -1; y <= 1; y++) for (int h = from; h <= to; h++) f.put(a + x, h, b + y, x == 0 && y == 0 ? h < to - 1 ? KILN : h == to - 1 ? "campfire[lit=true,signal_fire=false]" : "air" : h == to || h == to - 4 ? BASALT : f.hash(a + x + h, b + y, 5) == 0 ? BASALT : KILN);
    }
    static void lamp(Canvas c, int x, int z) {
        int g = c.ground(x, z); if (!c.free(x, g + 1, z)) return;
        c.set(x, g + 1, z, "blackstone_wall"); c.set(x, g + 2, z, "dark_oak_fence"); c.set(x, g + 3, z, "e:strapped_timber"); c.set(x, g + 4, z, "e:miners_lamp");
    }

    // ---- a house ----

    /** Walls, floors, stairs and roof. The floors above the first lean out by one. {@code left}, {@code right}: whether anything can be seen on that side. */
    static void shell(Frame f, int floors, Style s, String floor, boolean left, boolean right) {
        int w = f.w, d = f.d, m = w / 2, roof = 2 + 4 * floors, out = floors > 1 ? 1 : 0;
        for (int a = 0; a < w; a++) for (int b = -out; b < d; b++) for (int h = 0; h < roof; h++) {
            int front = h >= 5 ? -out : 0; if (b < front) continue;
            boolean edge = a == 0 || b == front || a == w - 1 || b == d - 1, corner = (a == 0 || a == w - 1) && (b == front || b == d - 1), plate = h % 4 == 1; String of = h < 5 ? s.lower : s.upper;
            if (h == 0) { f.put(a, h, b, BASALT); continue; }
            if (h == 1) { f.put(a, h, b, edge ? BASALT : floor); continue; }
            f.put(a, h, b, !edge ? plate ? floor : "air" : plate ? STRAP : wall(f, a, h, b, of, corner));
        }
        if (out == 1) for (int a = 0; a < w; a++) { f.put(a, 5, -1, a % 2 == 0 ? BEAM + "[axis=" + (f.side('B') % 2 == 0 ? "z" : "x") + "]" : STRAP); f.put(a, 5, 0, floor); }
        for (int k = 0; k < floors; k++) {
            int h = 3 + 4 * k, b0 = k > 0 ? -out : 0;
            for (int a = 1; a <= w - 2; a += 2) if (k > 0 || Math.abs(a - m) > 1) { window(f, a, h, b0, 'F', s.shutter, k > 0 && a == m ? 2 : 1); window(f, a, h, d - 1, 'B', s.shutter, 1); }
            for (int b = 2; b <= d - 3; b += 3) { if (left) window(f, 0, h, b, 'L', s.shutter, 1); if (right) window(f, w - 1, h, b, 'R', s.shutter, 1); }
        }
        top(f, roof, s, out);
        f.door(m, 0, 2, s.door, false);
        f.put(m, 1, -1, "e:basalt_steps", 'B');
        f.add(m + 1, 4, -1, "e:wall_miners_lamp", 'F');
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
    }
    /** What a family owns: a stove, a table that has been mended twice, beds under wool, boots by the door. {@code n} makes one household unlike the next. */
    static void home(Frame f, int floors, Style s, int n) {
        int w = f.w, d = f.d, m = w / 2;
        f.put(1, 2, d - 2, n % 2 == 0 ? "smoker" : "furnace", 'F'); f.put(2, 2, d - 2, "e:cedar_counter", 'F'); f.put(2, 3, d - 2, n % 3 == 0 ? "e:mended_kettle" : "e:odd_bowls", 'F', n % 3 == 0);
        f.put(m, 2, d - 2, n % 2 == 0 ? "e:root_crate" : "e:cedar_counter", 'F', n % 2 != 0); if (n % 2 != 0) f.put(m, 3, d - 2, "e:spice_jar_tray", 'F');
        f.put(1, 4, d - 2, n % 2 == 0 ? "e:kitchen_pot_rack" : "e:hanging_herb_bundle", 'F');
        int t = Math.max(3, d / 2 - 1);
        f.put(1, 2, t, "e:cedar_table"); f.put(1, 3, t, new String[] {"e:odd_bowls", "e:stacked_books", "e:gear_toy", "potted_fern"}[n % 4], 'R', n % 4 == 2); f.put(1, 2, t - 1, "e:cedar_stool"); f.put(1, 2, t + 1, "e:cedar_stool");
        f.put(m, 4, d / 2, LAMP); f.put(m, 2, 2, n % 3 == 0 ? "e:patchwork_rug" : n % 3 == 1 ? "red_carpet" : "brown_carpet");
        switch (n % 5) { case 0 -> f.add(w - 2, 2, 1, "e:boot_rack", 'L'); case 1 -> f.add(w - 2, 2, 1, "e:tool_barrel"); case 2 -> f.add(w - 2, 2, 1, "e:firewood", 'L'); case 3 -> f.add(w - 2, 2, 1, "loom", 'F'); default -> f.add(w - 2, 2, 1, "e:rivet_keg"); }
        String corner = n % 3 == 0 ? "e:firewood[facing=" + Canvas.SIDE[f.side('R')] + "]" : n % 3 == 1 ? "barrel[facing=up]" : "e:charcoal_heap"; f.add(1, 2, 1, corner);
        String[] beds = {"red", "brown", "orange", "gray", "green"};
        for (int k = 1; k < floors; k++) {
            int h = 2 + 4 * k; String bed = beds[(n + k) % beds.length];
            f.bed(1, h, 1, bed, 'F'); f.put(1, h, 3, "e:cedar_drawer_cabinet", 'R'); f.put(1, h + 1, 3, n % 3 == 0 ? "e:gear_toy" : n % 3 == 1 ? "potted_oxeye_daisy" : "e:stacked_books", 'R', n % 3 == 0);
            if (w > 6) f.bed(4, h, 1, beds[(n + k + 2) % beds.length], 'F'); f.put(m, h, 0, "e:patchwork_rug");
            f.put(1, h, d - 2, "e:cedar_wardrobe", 'F'); f.put(m, h, d - 2, n % 2 == 0 ? "e:porcelain_washstand" : "e:writing_desk", 'F');
            f.put(1, h, d / 2, n % 3 == 0 ? "e:wicker_basket" : "e:folded_linen"); f.put(2, h, d / 2, n % 2 == 0 ? "orange_carpet" : "red_carpet"); f.put(m, h + 2, d / 2, LAMP);
        }
        if (floors == 1) { f.bed(w - 2, 2, 3, beds[n % beds.length], 'F'); f.put(w - 2, 2, d - 2, "e:cedar_wardrobe", 'F'); f.put(w - 2, 2, 5, "e:porcelain_washstand", 'L'); }
        chimney(f, 0, d - 3, 2, 2, 4 * floors + (s.top == SIDE ? 6 : 7));
    }

    // ---- larger buildings ----

    /**
     * One room under beams, with buttresses, for work and for meetings; {@code tall} blocks from floor to beams, {@code door} blocks of opening in the
     * middle of the front. A {@code door} of 5 and more is left open, as the workshops are.
     */
    static void hall(Frame f, int tall, Style s, String floor, int door, boolean left, boolean right) {
        int w = f.w, d = f.d, m = w / 2, roof = 2 + tall;
        for (int a = 0; a < w; a++) for (int b = 0; b < d; b++) {
            boolean edge = a == 0 || b == 0 || a == w - 1 || b == d - 1, corner = (a == 0 || a == w - 1) && (b == 0 || b == d - 1); int along = a == 0 || a == w - 1 ? b : a;
            f.put(a, 0, b, BASALT); f.put(a, 1, b, edge ? BASALT : floor);
            for (int h = 2; h < roof; h++) f.put(a, h, b, !edge ? "air" : h == 2 || corner || along % 4 == 0 && h < 6 ? BASALT : h == 5 && tall > 4 ? STRAP : wall(f, a, h, b, h < 5 ? s.lower : s.upper, false));
            if (edge && !corner && along % 4 == 2) { char way = b == 0 ? 'F' : b == d - 1 ? 'B' : a == 0 ? 'L' : 'R'; if (way == 'L' && !left || way == 'R' && !right) continue; for (int h : new int[] {3, 6}) if (h < roof - 1) window(f, a, h, b, way, s.shutter, h == 3 || roof < 9 ? 1 : 2); }
        }
        for (int b = 3; b < d - 1; b += 4) { for (int a = 1; a < w - 1; a++) f.add(a, roof - 1, b, BEAM + "[axis=" + (f.side('R') % 2 == 0 ? "z" : "x") + "]"); for (int a = m % 6 == 0 ? 6 : m % 6; a < w - 1; a += 6) f.put(a, roof - 2, b, LAMP); }
        top(f, roof, s, 0);
        for (int a = m - door / 2; a < m - door / 2 + door; a++) {
            for (int h = 2; h <= 4; h++) { f.put(a, h, 0, "air"); if (!f.free(a, h, -1)) f.put(a, h, -1, "air"); }
            f.put(a, 1, 0, BASALT); f.put(a, 1, -1, "e:basalt_steps", 'B'); if (door > 2) f.put(a, 5, 0, STRAP);
        }
        if (door == 2) { f.door(m - 1, 0, 2, s.door, false); f.door(m, 0, 2, s.door, true); for (int a : new int[] {m - 1, m}) f.put(a, 4, 0, "glass_pane"); }
        if (door == 1) { f.door(m, 0, 2, s.door, false); f.put(m, 4, 0, "glass_pane"); }
    }
    /** A roof on posts, open on all sides, for ore, timber and whatever must stay dry. */
    static void shed(Frame f, int tall, Style s, String floor) {
        int w = f.w, d = f.d;
        for (int a = 0; a < w; a++) for (int b = 0; b < d; b++) {
            boolean post = (a % 4 == 0 || a == w - 1) && (b == 0 || b == d - 1);
            f.put(a, 0, b, floor); if (post) { f.put(a, 1, b, BASALT); for (int h = 2; h < tall; h++) f.put(a, h, b, STRAP); }
            if (b == 0 || b == d - 1) f.put(a, tall, b, BEAM + "[axis=" + (f.side('R') % 2 == 0 ? "z" : "x") + "]"); else if (a % 4 == 0 || a == w - 1) f.put(a, tall, b, BEAM + "[axis=" + (f.side('B') % 2 == 0 ? "z" : "x") + "]");
        }
        roof(f, tall, false, 0, -1, w - 1, d, s, 99);
        for (int a : new int[] {0, w - 1}) for (int b = 1; b < d - 1; b++) for (int i = 1; i < Math.min(b + 1, d - b); i++) f.put(a, tall + i, b, HONEY);
        for (int a = 4; a < w - 1; a += 8) f.put(a, tall - 1, d / 2, LAMP);
    }
    static void awning(Frame f, int a0, int a1, int h) { for (int a = a0; a <= a1; a++) if (f.free(a, h, -1) || f.c.get(f.x(a, -1), f.base + h, f.z(a, -1)).contains("shutter")) f.put(a, h, -1, "e:forge_awning", 'F'); }

    // ---- growing things ----

    /** Dark spruce on the ridge, birch by the stream, and low fruit trees in the shelter of the walls. */
    static void tree(Canvas c, int x, int z, int kind) {
        int g = c.ground(x, z);
        if (!c.in(x, z) || !c.free(x, g + 1, z) || c.street(x, z)) return;
        for (int dx = -1; dx <= 1; dx++) for (int dz = -1; dz <= 1; dz++) if (!c.free(x + dx, g + 5, z + dz) || !c.free(x + dx, g + 3, z + dz)) return;
        String log = kind == 0 ? "spruce_log" : kind == 1 ? "birch_log" : "oak_log", leaf = (kind == 0 ? "spruce_leaves" : kind == 1 ? "birch_leaves" : Canvas.hash(x, z, 3) == 0 ? "flowering_azalea_leaves" : "oak_leaves") + "[persistent=true]";
        int tall = kind == 0 ? 8 + Canvas.hash(x, z, 5) : kind == 1 ? 6 + Canvas.hash(x, z, 2) : 3;
        c.set(x, g, z, "dirt");
        for (int h = 1; h <= tall; h++) c.set(x, g + h, z, log);
        if (kind == 0) {
            for (int h = 3; h <= tall + 1; h++) { int left = tall + 1 - h; double r = left < 1 ? .5 : (left % 3 == 0 ? .9 : left % 3 == 1 ? 1.6 : 2.3) * Math.min(1, .5 + left / 9.0) + (left > 5 ? .5 : 0); for (int dx = -3; dx <= 3; dx++) for (int dz = -3; dz <= 3; dz++) if (Math.hypot(dx, dz) <= r) c.add(x + dx, g + h, z + dz, leaf); }
            c.add(x, g + tall + 2, z, leaf);
        } else for (int h = tall - (kind == 1 ? 2 : 1); h <= tall + 1; h++) for (int dx = -2; dx <= 2; dx++) for (int dz = -2; dz <= 2; dz++) if (dx * dx + dz * dz <= (h > tall ? 2 : 5) - Canvas.hash(x + dx, z + dz + h, 2)) c.add(x + dx, g + h, z + dz, leaf);
    }
}
