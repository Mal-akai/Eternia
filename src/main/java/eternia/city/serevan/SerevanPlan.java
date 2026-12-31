package eternia.city.serevan;

import eternia.city.serevan.Masonry.Style;
import eternia.city.town.Canvas;
import eternia.city.town.Canvas.Frame;
import eternia.city.town.Lanes;
import java.util.List;

/**
 * Serevan, the Council of the Held Pass, from docs/lore/SEREVAN.md. A pass between two peaks: an old wall closes it in the north,
 * and the city that refugees made behind that wall steps down to the south in terraces. Whoever comes up the road sees the emblem
 * itself, two dark points and a warm window between them. The ways name their heights, and the hillside is cut to them.
 * How to add to it: docs/SEREVAN.md.
 */
public final class SerevanPlan extends Lanes {
    /** The heights of the terraces, from the wall down, and of the walk on top of the wall. */
    public static final int GATE = 14, COURT = 10, LANTERNS = 6, LOWER = 2, WALL = 26;
    private static final int NORTH = -78, SOUTH = -72;
    private static SerevanPlan plan;
    /** Drawn once; kept for the people, who find their way by it. */
    public static synchronized SerevanPlan get() { if (plan == null) plan = new SerevanPlan(); return plan; }

    /** A way with bends: half its width, its paving, and the points it goes through with their heights; JOIN takes the height of the street it meets. */
    private record Road(String id, double half, int kind, int[]... points) {}
    private static final int JOIN = -99;
    private static final List<Road> ROADS = List.of(
        new Road("north", 2.6, 0, p(-3, -112, 7), p(2, -99, 10), p(0, -87, 13), p(0, -78, 14), p(0, -62, 14), p(0, -42, 14), p(0, -29, 10)),
        new Road("south", 2.6, 0, p(0, 0, 10), p(3, 14, 7), p(-4, 30, 6), p(-9, 46, 4), p(2, 62, 2), p(6, 84, 1), p(0, 112, 0)),
        new Road("watchrow", 2.0, 0, p(-63, -45, 15), p(-34, -47, 14), p(0, -46, 14), p(34, -47, 14), p(62, -45, 15)),
        new Road("reliefway", 1.7, 1, p(-18, -30, 10), p(-38, -34, 12), p(-55, -37, 14), p(-63, -45, 15)),
        new Road("barracks", 1.7, 1, p(-20, 0, 10), p(-40, 4, 10), p(-54, 12, 9), p(-54, 28, 7), p(-42, 41, 5), p(-24, 43, 4), p(-9, 46, JOIN)),
        new Road("cairns", 1.4, 2, p(-54, 12, JOIN), p(-63, 5, 13), p(-68, -6, 17), p(-74, -13, 19)),
        new Road("lanterns", 1.7, 1, p(22, -4, 10), p(40, -3, 9), p(50, 7, 8), p(44, 20, 7), p(24, 25, 6), p(0, 22, JOIN)),
        new Road("quilts", 1.7, 1, p(24, 25, JOIN), p(29, 40, 4), p(22, 54, 3), p(2, 62, JOIN)),
        new Road("fold", 1.7, 3, p(50, 7, JOIN), p(65, 17, 8), p(74, 34, 6), p(68, 52, 4), p(47, 60, 3), p(22, 54, JOIN)),
        new Road("highwalk", 1.4, 2, p(65, 17, JOIN), p(76, 6, 12), p(83, -6, 18), p(86, -17, 24), p(86, -34, 26), p(84, -46, 28), p(77, -57, 27), p(72, -72, 26)),
        new Road("stores", 1.7, 1, p(-54, 28, JOIN), p(-67, 42, 6), p(-62, 60, 3), p(-40, 70, 2), p(-16, 68, 2), p(3, 66, JOIN)),
        new Road("yards", 1.7, 1, p(-40, 70, JOIN), p(-47, 84, 2), p(-22, 91, 1), p(6, 86, JOIN), p(28, 87, 1), p(46, 78, 2), p(47, 60, JOIN)),
        new Road("shelter", 1.4, 2, p(2, -98, JOIN), p(-18, -99, 10), p(-40, -96, 10)),
        new Road("eastrow", 1.7, 1, p(62, -45, JOIN), p(64, -30, 14), p(59, -16, 11), p(48, 3, JOIN)),
        new Road("westfold", 1.7, 3, p(-47, 84, JOIN), p(-66, 90, 2), p(-86, 78, 3), p(-86, 58, 5), p(-67, 42, JOIN)),
        new Road("eastfold", 1.7, 3, p(46, 78, JOIN), p(64, 88, 1), p(84, 80, 3), p(86, 62, 5), p(74, 34, JOIN)));

    /** 1 the wall itself, 2 its turrets. */
    private final byte[] wall = new byte[SIDE * SIDE];
    /** How much of a mountain each spot is: 0 the valley, 1 the ridge. */
    private final double[] rock = new double[SIDE * SIDE];
    private int count;
    @Override public boolean wet(int x, int z) { return false; }
    @Override public int edge(int x, int z) { return c.ground(x, z); }
    @Override protected int slope() { return 6; }
    @Override protected String board() { return "spruce"; }
    @Override protected boolean spare(int k) { return wall[k] == 0; }

    private SerevanPlan() {
        land(); court(); garden(); lookout(); roads(); melt(); wall(); wallWalk(); gatehouse(); turrets();
        hall(); passage(); refugeCourt(); watchTerrace(); barracks(); stores(); lanterns(); stoneFold(); lowerRoads(); highWalk(); shelter();
        homes(); fold(); smooth(); railings(); furniture(); woods(); last();
    }

    // ---- the pass ----

    private static double ease(double t) { t = Math.clamp(t, 0, 1); return t * t * (3 - 2 * t); }
    /** The valley floor: terraces held by walls, each four blocks above the next, and the slope of the road outside the gate. */
    private static double valley(int x, int z) {
        double g = GATE; int[] at = {-32, 9, 48}; for (int k = 0; k < 3; k++) { double edge = at[k] + 3 * Math.sin(x / 13.0 + k * 2) + (k > 0 ? Math.abs(x) / 9.0 : 0); g -= 4 * Math.clamp((z - edge) / 2.0, 0, 1); }
        return g - 2 * ease((z - 74) / 24.0) - 8 * ease((-83 - z) / 32.0) + .5 * Math.sin(x / 9.0 + z / 7.0);
    }
    private static double bell(double z, double mid, double wide) { double t = (z - mid) / wide; return Math.exp(-t * t); }
    /** The highest point of a shoulder, sharp enough to throw a shadow on the court in winter. */
    private static double peak(int x, int z, int px, int pz) { return Math.max(0, 1 - Math.hypot((x - px) / 20.0, (z - pz) / 30.0)); }
    private void land() {
        for (int x = MIN; x <= MAX; x++) for (int z = MIN; z <= MAX; z++) {
            double a = Math.abs(x) + 4 * Math.sin(z / 17.0 + (x < 0 ? 1 : 3)) + 2 * Math.sin(z / 6.0 + x / 9.0), tall = x < 0 ? 22 * bell(z, -58, 42) + 11 * bell(z, 16, 40) : 24 * bell(z, -52, 40) + 9 * bell(z, 24, 38), top = x < 0 ? peak(x, z, -90, -55) : peak(x, z, 93, -58);
            double up = ease((a - 58) / 36.0) * (1 - .8 * ease((a - 97) / 17.0)); rock[i(x, z)] = up * tall / 24;
            double crag = up * (2.6 * Math.sin(x / 4.3 + z / 7.1) + 2.2 * Math.cos(z / 3.9 - x / 8.7) + Canvas.hash(x, z, 3) * .8);
            c.ground(x, z, (int) Math.round(Math.min(49, valley(x, z) + up * tall + 15 * top + crag * Math.min(1, tall / 16))));
        }
    }
    /** Refuge Court with the sites of its two halls, all on one level. */
    private void court() {
        for (int x = -46; x <= 42; x++) for (int z = -30; z <= 2; z++) { c.ground(x, z, COURT); if (Math.abs(x) <= 24) { pave(x, z, 0); } }
        for (int x = -18; x <= 18; x++) for (int z = SOUTH + 1; z <= SOUTH + 8; z++) { c.ground(x, z, GATE); pave(x, z, 0); }
    }
    @Override protected void pave(int x, int z, int kind) {
        if (!c.in(x, z)) return;
        c.street(x, z, true); int r = (Canvas.hash(Math.floorDiv(x + Canvas.hash(z, 5, 2), 2), Math.floorDiv(z, 3), 8) + Canvas.hash(x, z, 5)) % 12;
        c.set(x, c.ground(x, z), z, switch (kind) {
            case 0 -> r < 8 ? "e:court_flagstones" : r < 10 ? "e:pass_cobbles" : r == 10 ? Masonry.HEWN : Masonry.STONE;
            case 1 -> r < 8 ? "e:pass_cobbles" : r < 10 ? "gravel" : r == 10 ? Masonry.OLD : "e:court_flagstones";
            case 2 -> r < 5 ? "gravel" : r < 8 ? "e:pass_cobbles" : r < 10 ? "coarse_dirt" : "andesite";
            case 4 -> r < 7 ? Masonry.PINE : "e:court_flagstones";
            default -> r < 5 ? "coarse_dirt" : r < 9 ? "gravel" : "e:pass_cobbles";
        });
    }
    private void roads() {
        for (var road : ROADS) {
            var points = new int[road.points.length][]; for (int k = 0; k < points.length; k++) { int[] q = road.points[k]; points[k] = q[2] != JOIN ? q : p(q[0], q[1], c.ground(at(q[0], q[1])[0], at(q[0], q[1])[1])); }
            var near = new java.util.HashMap<Integer, Double>(); var level = new java.util.LinkedHashMap<Integer, Integer>(); int n = (int) Math.ceil(road.half);
            for (double[] q : curve(points)) for (int dx = -n; dx <= n; dx++) for (int dz = -n; dz <= n; dz++) {
                int x = (int) Math.round(q[0]) + dx, z = (int) Math.round(q[1]) + dz; double far = Math.hypot(x - q[0], z - q[1]); if (!c.in(x, z) || far > road.half || c.street(x, z)) continue;
                int k = i(x, z); if (far < near.getOrDefault(k, 99.0)) { near.put(k, far); level.put(k, (int) Math.round(q[2])); }
            }
            level.forEach((k, g) -> { int x = k % SIDE + MIN, z = k / SIDE + MIN; c.ground(x, z, g); pave(x, z, road.kind); });
        }
        steps();
    }
    /** Steps wherever a way climbs. */
    private void steps() {
        for (int x = MIN + 1; x < MAX; x++) for (int z = MIN + 1; z < MAX; z++) if (c.street(x, z)) { int g = c.ground(x, z);
            for (int k = 0; k < 4; k++) { int nx = x + Canvas.DX[k], nz = z + Canvas.DZ[k]; if (c.street(nx, nz) && c.ground(nx, nz) == g + 1 && c.free(x, g + 1, z)) { c.set(x, g + 1, z, "e:pass_stone_steps[facing=" + Canvas.SIDE[k] + "]"); break; } } }
    }
    /** The hillside leans towards the ways that were cut into it. */
    private void melt() {
        int reach = 7; int[] far = new int[SIDE * SIDE], from = new int[SIDE * SIDE]; java.util.Arrays.fill(far, 99); var next = new java.util.ArrayDeque<Integer>();
        for (int x = MIN; x <= MAX; x++) for (int z = MIN; z <= MAX; z++) if (c.street(x, z)) { int k = i(x, z); far[k] = 0; from[k] = c.ground(x, z); next.add(k); }
        while (!next.isEmpty()) { int k = next.poll(), x = k % SIDE + MIN, z = k / SIDE + MIN; if (far[k] >= reach) continue; for (int t = 0; t < 4; t++) { int nx = x + Canvas.DX[t], nz = z + Canvas.DZ[t]; if (!c.in(nx, nz)) continue; int q = i(nx, nz); if (far[q] <= far[k] + 1) continue; far[q] = far[k] + 1; from[q] = from[k]; next.add(q); } }
        for (int x = MIN; x <= MAX; x++) for (int z = MIN; z <= MAX; z++) { int k = i(x, z); if (far[k] == 0 || far[k] > reach || x >= -46 && x <= 42 && z >= -30 && z <= 2) continue; double t = (far[k] - 1) / (double) reach; c.ground(x, z, (int) Math.round(from[k] + (c.ground(x, z) - from[k]) * t)); }
    }

    // ---- the wall ----

    /** One block of the wall. It was laid by three generations: old in the west, mended in the east, and patched everywhere. */
    private String course(int x, int y, int z) { return Masonry.stone(x, y, z, x < -34 + Canvas.hash(y, 3, 5) ? 0 : x > 38 + Canvas.hash(y, 7, 5) ? 2 : 1); }
    private void raise(int x, int z, int kind) { int k = i(x, z); c.ground(x, z, WALL); wall[k] = (byte) kind; taken[k] = "wall"; for (int y = 8; y <= WALL; y++) c.set(x, y, z, course(x, y, z)); }
    /** Twelve blocks high from the rock in the west to the rock in the east, with a walk on top, rooms inside and galleries on the warm side. */
    private void wall() {
        for (int x = -92; x <= 92; x++) for (int z = NORTH; z <= SOUTH; z++) if (Math.abs(x) > 4 && c.ground(x, z) < WALL) raise(x, z, 1);
        for (int x = -92; x <= 92; x++) {
            if (Math.abs(x) <= 14) continue; int bay = Math.floorMod(x, 8);
            // North: buttresses, high narrow lights and the city's colours. South: buttresses, and a lit window for every room behind them.
            if (wall[i(x, NORTH)] == 1 && c.ground(x, NORTH - 1) < WALL - 4) {
                if (bay == 0) for (int y = c.ground(x, NORTH - 1); y <= WALL - 3; y++) c.set(x, y, NORTH - 1, y == WALL - 3 ? "e:pass_stone_steps[facing=south]" : Masonry.OLD); if (bay == 0) { taken[i(x, NORTH - 1)] = "wall"; flat[i(x, NORTH - 1)] = true; }
                if (bay == 4 && c.ground(x, NORTH - 1) < WALL - 8) { c.set(x, WALL - 4, NORTH, Masonry.GLOW); c.set(x, WALL - 5, NORTH, Masonry.GLOW); c.set(x, WALL - 3, NORTH, Masonry.HEWN); if (x % 3 == 0) c.set(x, WALL - 7, NORTH - 1, "e:serevan_banner[facing=north]"); }
            }
            if (wall[i(x, SOUTH)] == 1 && c.ground(x, SOUTH + 1) < WALL - 4) {
                int g = c.ground(x, SOUTH + 1); if (bay == 0 && Math.abs(x) > 34) { for (int y = g; y <= WALL - 2; y++) c.set(x, y, SOUTH + 1, y == WALL - 2 ? "e:pass_stone_steps[facing=north]" : Masonry.OLD); taken[i(x, SOUTH + 1)] = "wall"; flat[i(x, SOUTH + 1)] = true; }
                for (int row = 0; row < 2; row++) { int y = WALL - 4 - row * 5; if (y < g + 2) continue; if (bay == 3 || bay == 5) { c.set(x, y, SOUTH, Masonry.GLOW); if (Canvas.hash(x, y, 4) > 0) c.add(x, y, SOUTH + 1, "e:" + (row == 0 ? "wine" : "night") + "_thick_shutters[facing=south]"); } else if (bay == 4) c.set(x, y, SOUTH, Masonry.HEWN); }
            }
        }
    }
    private boolean walk(int x) { return Math.abs(x) > 4 && c.in(x, NORTH) && wall[i(x, NORTH + 3)] > 0; }
    /** The walk on top and the two stairs that lead to it from behind the gate. */
    private void wallWalk() {
        for (int x = -92; x <= 92; x++) {
            if (!walk(x)) continue;
            for (int z = NORTH + 1; z < SOUTH; z++) if (wall[i(x, z)] > 0) pave(x, z, Math.floorMod(x, 24) < 14 ? 0 : 4);
            if (wall[i(x, NORTH)] > 0) c.set(x, WALL + 1, NORTH, "e:pass_battlement[facing=north]"); int side = Math.abs(x); boolean way = side >= 30 && side <= 33 || x >= 70 && x <= 74;
            if (wall[i(x, SOUTH)] > 0) { if (way) { pave(x, SOUTH, 0); } else c.set(x, WALL + 1, SOUTH, x % 6 == 0 ? Masonry.HEWN : "e:gallery_rail[facing=south]"); if (!way && x % 12 == 0) c.set(x, WALL + 2, SOUTH, "e:refuge_lantern"); }
            // A slate roof over part of the walk, for the watch in winter.
            if (side >= 52 && side <= 66 && wall[i(x, NORTH)] > 0 && wall[i(x, SOUTH)] > 0) {
                if (side % 7 == 3) for (int z : new int[] {NORTH, SOUTH}) { for (int y = 1; y <= 3; y++) c.set(x, WALL + y, z, y == 1 ? Masonry.HEWN : "spruce_fence"); c.set(x, WALL + 4, z, Masonry.BEAM); } else for (int z : new int[] {NORTH, SOUTH}) c.set(x, WALL + 4, z, Masonry.BEAM);
                for (int i = 0; i <= 8; i++) { int up = Math.min(i, 8 - i); c.set(x, WALL + 4 + up, NORTH - 1 + i, i == 4 ? Masonry.PLUM + "_ridge[facing=east]" : Masonry.PLUM + "_slope[facing=" + (i < 4 ? "south" : "north") + "]"); } if (side % 7 == 6) c.set(x, WALL + 7, NORTH + 3, Masonry.LAMP);
            }
        }
        for (int s : new int[] {-1, 1}) {
            for (int j = 18; j <= 33; j++) for (int z = SOUTH + 1; z <= SOUTH + 2; z++) {
                int x = s * j, g = Math.min(WALL, GATE + j - 18), k = i(x, z); c.ground(x, z, g); wall[k] = 2; taken[k] = "stairs"; for (int y = 9; y <= g; y++) c.set(x, y, z, course(x, y, z)); for (int y = g + 1; y <= g + 4; y++) c.set(x, y, z, "air"); pave(x, z, 0);
                if (g < WALL) c.set(x, g + 1, z, "e:pass_stone_steps[facing=" + (s < 0 ? "west" : "east") + "]");
            }
            for (int j = 20; j <= 34; j++) { int x = s * j, z = SOUTH + 3, g = Math.min(WALL, GATE + j - 18), k = i(x, z); for (int y = 9; y <= g; y++) c.set(x, y, z, course(x, y, z)); c.set(x, g + 1, z, j % 4 == 0 ? Masonry.HEWN : "cobbled_deepslate_wall"); if (j % 8 == 0) c.set(x, g + 2, z, "e:refuge_lantern"); taken[k] = "stairs"; flat[k] = true; c.ground(x, z, Math.min(c.ground(x, z), GATE)); if (j < 28 && j % 3 == 1) c.set(x, 16, z, Masonry.GLOW); }
            for (int z = SOUTH + 1; z <= SOUTH + 2; z++) { int x = s * 34; c.ground(x, z, GATE); for (int y = 9; y <= WALL; y++) c.set(x, y, z, course(x, y, z)); c.set(x, WALL + 1, z, "cobbled_deepslate_wall"); taken[i(x, z)] = "stairs"; flat[i(x, z)] = true; }
        }
        for (int k = 0; k < 4; k++) posts.add(p(new int[] {-52, -26, 26, 52}[k], NORTH + 3));
    }
    /** Two dark points with a warm window between them: the city's emblem, built before anybody drew it. */
    private void gatehouse() {
        for (int s : new int[] {-1, 1}) for (int j = 5; j <= 14; j++) for (int z : new int[] {NORTH - 2, NORTH - 1, SOUTH + 1}) { int x = s * j; raise(x, z, 2); c.street(x, z, false); }
        for (int x = -4; x <= 4; x++) for (int z = NORTH - 2; z <= SOUTH + 1; z++) {
            int rise = Math.abs(x) == 4 ? 7 : Math.abs(x) == 3 ? 8 : 9; for (int y = GATE + 1; y <= WALL; y++) c.set(x, y, z, y > GATE + rise ? (z == NORTH - 2 || z == SOUTH + 1) && y == GATE + rise + 1 ? Masonry.HEWN : course(x, y, z) : "air"); if (!c.street(x, z)) { c.ground(x, z, GATE); pave(x, z, 0); } flat[i(x, z)] = true;
            if (z == NORTH) for (int y = GATE + 9; y <= GATE + rise; y++) c.set(x, y, z, "iron_bars");
        }
        for (int s : new int[] {-1, 1}) for (int z = NORTH + 1; z <= NORTH + 4; z++) { for (int y = GATE + 1; y <= GATE + 7; y++) c.set(s * 4, y, z, "e:gate_leaf[facing=" + (s < 0 ? "east" : "west") + "]"); c.street(s * 4, z, false); }
        for (int s : new int[] {-1, 1}) { c.set(s * 3, GATE + 6, SOUTH, Masonry.LAMP); c.set(s * 3, GATE + 7, SOUTH, "iron_chain[axis=y]"); c.set(s * 5, GATE + 5, NORTH - 3, "e:wall_refuge_lantern[facing=north]"); c.set(s * 5, GATE + 5, SOUTH + 2, "e:wall_refuge_lantern[facing=south]"); c.set(s * 9, WALL - 4, NORTH - 3, "e:serevan_banner[facing=north]"); c.set(s * 9, WALL - 4, SOUTH + 2, "e:serevan_banner[facing=south]"); c.set(s * 9, WALL - 8, NORTH - 2, Masonry.SHIELD); c.set(s * 9, WALL - 8, SOUTH + 1, Masonry.SHIELD); }
        // The long room above the gate: open to the walk at both ends.
        int y0 = WALL, y1 = WALL + 8;
        for (int x = -14; x <= 14; x++) for (int z = NORTH - 2; z <= SOUTH + 1; z++) {
            boolean end = Math.abs(x) == 14, long_ = z == NORTH - 2 || z == SOUTH + 1; c.set(x, y0, z, end || long_ ? Masonry.HEWN : Masonry.PINE); if (Math.abs(x) > 4) c.street(x, z, false);
            for (int y = y0 + 1; y <= y1; y++) c.set(x, y, z, y == y1 ? Masonry.PINE : end || long_ ? end && Math.abs(z - (NORTH + 3)) <= 1 && y <= y0 + 3 ? "air" : (Math.abs(x) + 2) % 4 == 0 || end && long_ || y == y1 - 1 ? Masonry.HEWN : course(x, y, z) : "air");
        }
        for (int z : new int[] {NORTH - 2, SOUTH + 1}) for (int x = -3; x <= 3; x++) for (int y = y0 + 2; y <= y0 + 7 - (Math.abs(x) == 3 ? 2 : Math.abs(x) == 2 ? 1 : 0); y++) c.set(x, y, z, x == 0 || y == y0 + 4 ? Masonry.BEAM.equals("") ? "" : "stripped_dark_oak_log[axis=y]" : Masonry.GLOW);
        for (int s : new int[] {-1, 1}) { for (int z : new int[] {NORTH - 2, SOUTH + 1}) for (int j : new int[] {8, 12}) { c.set(s * j, y0 + 4, z, Masonry.GLOW); c.set(s * j, y0 + 5, z, Masonry.GLOW); } Masonry.cap(c, s * 9, NORTH + 3, 7, y1 + 1, 2, Masonry.NIGHT); }
        for (int z = NORTH - 3; z <= SOUTH + 2; z++) for (int x = -2; x <= 2; x++) { int i = z - (NORTH - 3), up = Math.min(i, 12 - i); for (int y = y1 + 1; y < y1 + 1 + up; y++) if (i > 0 && i < 12 && (up < 6)) c.set(x, y, z, Masonry.PLASTER); c.set(x, y1 + 1 + up, z, i == 6 ? Masonry.PLUM + "_ridge[facing=east]" : Masonry.PLUM + "_slope[facing=" + (i < 6 ? "south" : "north") + "]"); }
        // Inside: a fire that is never let out, a table, beds for whoever has the second half of the night.
        int y = y0 + 1; for (int s : new int[] {-1, 1}) { c.set(s * 9, y, SOUTH, s < 0 ? "e:duty_board[facing=north]" : "e:shelter_map[facing=north]"); c.set(s * 10, y, SOUTH, "e:cloak_hooks[facing=north]"); c.set(s * 11, y, SOUTH, "e:drying_boots[facing=north]"); c.set(s * 7, y, NORTH - 1, "e:rope_and_hook[facing=south]"); c.set(s * 12, y, NORTH - 1, "e:quilt_stack[facing=south]"); c.set(s * 6, y0 + 6, NORTH + 3, Masonry.LAMP); c.set(s * 6, y0 + 7, NORTH + 3, "iron_chain[axis=y]"); }
        c.set(0, y, SOUTH - 1, "e:broth_kettle"); c.set(-3, y, NORTH + 1, "e:cedar_table"); c.set(-2, y, NORTH + 1, "e:cedar_table"); c.set(-3, y + 1, NORTH + 1, "e:stacked_books"); for (int x : new int[] {-3, -2}) c.set(x, y, NORTH, "e:cedar_stool"); c.set(2, y, NORTH, "e:signal_brazier"); c.set(4, y, NORTH, "e:firewood_rack[facing=south]");
        sign(-6, SOUTH + 5, 0, "THE HELD GATE", "never locked", "to those behind", "or before it"); places.put("gate", new Place("gate", p(3, SOUTH + 5), p(2, SOUTH + 5))); posts.add(p(2, NORTH - 6)); posts.add(p(-2, NORTH - 6)); posts.add(p(6, SOUTH + 6));
    }
    /** Watch turrets: open on all sides, roofed, with a fire basket. */
    private void turrets() {
        for (int x0 : new int[] {-46, 46}) {
            for (int x = x0 - 4; x <= x0 + 4; x++) for (int z : new int[] {NORTH - 2, NORTH - 1, SOUTH + 1, SOUTH + 2}) raise(x, z, 2);
            for (int dx = -4; dx <= 4; dx++) for (int dz = -5; dz <= 5; dz++) { int x = x0 + dx, z = NORTH + 3 + dz; boolean rim = Math.abs(dx) == 4 || Math.abs(dz) == 5, corner = Math.abs(dx) >= 3 && Math.abs(dz) >= 4; c.set(x, WALL, z, rim ? Masonry.HEWN : "e:court_flagstones"); c.set(x, WALL + 1, z, "air"); c.set(x, WALL + 2, z, "air"); c.street(x, z, !rim || Math.abs(dz) <= 1);
                if (rim && Math.abs(dz) > 2) { c.set(x, WALL + 1, z, Masonry.HEWN); c.street(x, z, false); } if (corner) { for (int y = 1; y <= 6; y++) c.set(x, WALL + y, z, course(x, WALL + y, z)); c.street(x, z, false); } if (rim) { c.set(x, WALL + 7, z, Masonry.BEAM); if (!corner && c.free(x, WALL + 6, z)) c.set(x, WALL + 6, z, "cobbled_deepslate_slab[type=top]"); } }
            Masonry.cap(c, x0, NORTH + 3, 6, WALL + 7, 1, x0 < 0 ? Masonry.SNOW : Masonry.NIGHT);
            c.set(x0, WALL + 1, NORTH - 1, "e:signal_brazier"); c.street(x0, NORTH - 1, false); c.set(x0 + 2, WALL + 1, SOUTH + 1, "e:cedar_bench[facing=north]"); c.street(x0 + 2, SOUTH + 1, false); c.set(x0 - 2, WALL + 1, SOUTH + 1, "e:rope_and_hook[facing=north]"); c.set(x0, WALL - 6, SOUTH + 2, Masonry.GLOW); c.set(x0, WALL - 6, NORTH - 2, Masonry.GLOW); c.set(x0, WALL - 9, SOUTH + 2, Masonry.SHIELD); c.set(x0, WALL - 9, NORTH - 2, Masonry.SHIELD);
        }
    }

    // ---- Refuge Court ----

    /** Six equal seats at one round of tables, the Marshal's plain chair to the side, and more benches for listeners than for the council. */
    private void hall() {
        var f = lot("council", -42, -26, 1, 23, 17); Masonry.hall(f, 10, new Style(1, "", "wine", "dark_oak", Masonry.NIGHT, true, false), "polished_andesite", 3, false);
        for (int a = 9; a <= 13; a++) for (int b = 2; b <= 14; b++) f.put(a, 1, b, (a + b) % 2 == 0 ? "e:court_flagstones" : "e:wine_boards");
        for (int a : new int[] {6, 8, 10, 12, 14, 16}) { f.put(a, 2, 13, "e:council_chair", 'F'); f.put(a, 2, 11, "e:cedar_table"); if (a < 16) f.put(a + 1, 2, 11, "e:cedar_table"); f.put(a, 3, 11, a % 4 == 0 ? "e:stacked_books" : "e:memory_lamp"); }
        f.put(18, 2, 12, "e:cedar_stool"); f.put(20, 2, 13, "e:budget_board", 'F'); f.put(20, 3, 15, "e:duty_board", 'F'); for (int a : new int[] {2, 3}) for (int h = 2; h <= 4; h++) f.put(a, h, 15, h == 3 ? "e:letter_rack" : "bookshelf", 'F', h == 3);
        for (int b : new int[] {4, 6, 8}) for (int a = 2; a <= 20; a++) if (Math.abs(a - 11) > 1 && a % 5 != 0) f.put(a, 2, b, "e:cedar_bench", 'B');
        for (int a : new int[] {4, 18}) { f.put(a, 6, 15, "e:serevan_banner", 'F'); f.put(a, 6, 1, "e:wine_wall_quilt", 'B'); } f.put(11, 7, 15, Masonry.SHIELD); for (int a : new int[] {9, 10, 12, 13}) f.put(a, 6, 16, Masonry.GLOW); f.put(11, 6, 16, Masonry.GLOW);
        for (int a : new int[] {1, 21}) { f.put(a, 2, 2, "e:petition_box", a == 1 ? 'R' : 'L'); f.put(a, 2, 9, "e:broth_kettle"); } for (int a : new int[] {8, 14}) f.put(a, 3, 1, "e:cloak_hooks", 'B');
        for (int a : new int[] {5, 17}) { f.put(a, 6, -1, "e:serevan_banner", 'F'); } f.put(9, 4, -1, "e:wall_refuge_lantern", 'F'); f.put(13, 4, -1, "e:wall_refuge_lantern", 'F'); f.put(11, 7, 0, Masonry.SHIELD); f.sign(7, 4, -1, 'F', "HALL OF THE", "HELD PASS", "six seats, all", "the same height"); done("council", f, 11, 9);
    }
    /** The Court of Passage: three equal chairs, and a door as wide as the council's. */
    private void passage() {
        var f = lot("court", 26, -29, 3, 17, 13); Masonry.hall(f, 7, new Style(2, "", "night", "spruce", Masonry.PLUM, true, false), "spruce_planks", 3, false);
        for (int a : new int[] {6, 8, 10}) f.put(a, 2, 10, "e:council_chair", 'F'); for (int a = 5; a <= 11; a++) f.put(a, 2, 8, "e:cedar_table"); f.put(6, 3, 8, "e:stacked_books"); f.put(8, 3, 8, "e:merchant_balance", 'F'); f.put(10, 3, 8, "e:memory_lamp");
        for (int b : new int[] {3, 5}) for (int a : new int[] {2, 3, 4, 12, 13, 14}) f.put(a, 2, b, "e:cedar_bench", 'B'); for (int a : new int[] {2, 3, 13, 14}) for (int h = 2; h <= 4; h++) f.put(a, h, 11, h == 3 ? "e:letter_rack" : "bookshelf", 'F', h == 3); f.put(8, 5, 11, "e:serevan_banner", 'F'); f.put(1, 2, 2, "e:petition_box", 'R'); f.put(15, 2, 8, "e:charter_lectern", 'L');
        f.sign(4, 4, -1, 'F', "COURT OF PASSAGE", "three listen.", "uniforms wait", "their turn"); done("court", f, 8, 7);
    }
    private void refugeCourt() {
        // A roof on four piers with a fire under it: the first thing that was built here, and still the middle of everything.
        for (int dx = -5; dx <= 5; dx++) for (int dz = -5; dz <= 5; dz++) { int x = dx, z = -14 + dz, far = Math.max(Math.abs(dx), Math.abs(dz)); c.set(x, COURT, z, far == 5 ? Masonry.HEWN : far == 2 ? "e:hearth_brick" : (dx + dz) % 2 == 0 ? "e:court_flagstones" : "e:pass_cobbles"); if (Math.abs(dx) == 4 && Math.abs(dz) == 4) { for (int y = 1; y <= 6; y++) c.set(x, COURT + y, z, y == 1 || y == 6 ? Masonry.HEWN : course(x, COURT + y, z)); c.street(x, z, false); } if (far == 5) c.set(x, COURT + 7, z, Masonry.BEAM); }
        Masonry.cap(c, 0, -14, 6, COURT + 7, 1, Masonry.NIGHT); for (int dx = -1; dx <= 1; dx++) for (int dz = -1; dz <= 1; dz++) { c.set(dx, COURT + 1, -14 + dz, dx == 0 && dz == 0 ? "campfire" : "e:hearth_brick"); c.street(dx, -14 + dz, false); }
        c.set(0, COURT + 13, -14, "e:hearth_brick"); for (int s : new int[] {-1, 1}) { c.set(s * 3, COURT + 6, -14, Masonry.LAMP); c.set(s * 3, COURT + 7, -14, Masonry.BEAM); c.set(0, COURT + 6, -14 + s * 3, Masonry.LAMP); c.set(0, COURT + 7, -14 + s * 3, Masonry.BEAM); }
        for (int k = -2; k <= 2; k++) if (k != 0) { stand(k, -11, "e:cedar_bench[facing=north]"); stand(k, -17, "e:cedar_bench[facing=south]"); if (Math.abs(k) == 1) { stand(-3, -14 + k, "e:cedar_bench[facing=east]"); stand(3, -14 + k, "e:cedar_bench[facing=west]"); } } stand(3, -16, "e:broth_kettle"); stand(3, -17, "e:firewood_rack[facing=south]"); stand(-3, -17, "e:quilt_stack[facing=south]");
        places.put("hearth", new Place("hearth", p(7, -12), p(6, -12))); places.put("plaza", new Place("plaza", p(-8, -12), p(-7, -12))); places.put("market", new Place("market", p(14, -20), p(12, -19)));
        String[][] goods = {{"e:bread_crate", "e:ceramic_plate_stack"}, {"e:cheese_rack", "e:sheepskin_roll"}, {"e:winter_parcels", "e:folded_linen"}, {"e:garden_crate", "e:apple_crate"}, {"e:toy_shelf", "e:quilt_stack"}, {"e:candle_rack", "e:hanging_herb_bundle"}}; goods[1][1] = "e:garden_crate"; goods[5][1] = "e:spice_jar_tray";
        int[][] at = {{-21, -2, 0}, {-14, -2, 0}, {10, -2, 0}, {17, -2, 0}, {18, -30, 2}, {-14, -30, 2}}; for (int k = 0; k < 6; k++) stall("stall" + k, at[k], goods[k], k);
        for (int s : new int[] {-1, 1}) { stand(s * 6, -25, "e:civic_noticeboard[facing=south]"); stand(s * 7, -25, "e:finger_post[facing=south]"); for (int[] q : new int[][] {{s * 9, -7}, {s * 9, -21}, {s * 23, -3}}) { stand(q[0], q[1], "e:court_lamp".isEmpty() ? "" : Masonry.STONE); c.set(q[0], COURT + 2, q[1], "cobbled_deepslate_wall"); c.set(q[0], COURT + 3, q[1], "e:refuge_lantern"); } stand(s * 12, -10, "e:winter_flower_box[facing=south]"); stand(s * 13, -10, "e:cedar_bench[facing=south]"); stand(s * 14, -10, "e:winter_flower_box[facing=south]"); }
        sign(4, -24, 0, "REFUGE COURT", "no papers?", "sit down first,", "we'll ask later"); sign(9, -12, 12, "THE FIRE", "always lit.", "take a bowl.", "bring it back"); posts.add(p(-10, -28)); posts.add(p(12, -4)); greens.add(p(-12, -8)); greens.add(p(12, -8));
        var w = near("welcome", 30, -38, 11, 9); Masonry.hall(w, 6, new Style(2, "e:wine_boards", "night", "spruce", Masonry.NIGHT, false, false), "spruce_planks", 2, false);
        counter(w, 2, 5, 5); w.put(3, 3, 5, "e:stacked_books"); w.put(5, 3, 5, "e:memory_lamp"); w.put(1, 2, 7, "e:quilt_stack", 'F'); w.put(2, 2, 7, "e:winter_parcels", 'F'); w.put(3, 3, 7, "e:key_rack", 'F'); w.put(7, 2, 7, "e:toy_shelf", 'F'); w.put(8, 2, 7, "e:broth_kettle"); w.put(9, 2, 2, "e:cedar_bench", 'L'); w.put(9, 2, 3, "e:cedar_bench", 'L'); w.put(1, 3, 2, "e:cloak_hooks", 'R'); w.put(1, 3, 3, "e:cloak_hooks", 'R'); w.sign(3, 4, -1, 'F', "WELCOME", "shoes off,", "names later", ""); done("welcome", w, 4, 7);
        var v = near("voice", -28, 12, 9, 10); shop(v, 2, "wine", Masonry.PLUM, "e:night_boards"); v.put(2, 3, 6, "e:stacked_books"); v.put(1, 2, 8, "bookshelf"); v.put(2, 2, 8, "e:letter_rack", 'F'); v.put(3, 2, 8, "bookshelf"); v.put(1, 2, 2, "e:cedar_table"); v.put(1, 3, 2, "e:memory_lamp"); v.put(1, 2, 3, "e:cedar_bench", 'R'); v.put(6, 2, 1, "e:petition_box", 'B'); upstairs(v, "red", 1); v.sign(2, 3, -1, 'F', "REFUGE VOICE", "we write it", "down for you", ""); done("voice", v, 2, 7);
        var b = near("bank", 32, 8, 9, 10); shop(b, 1, "night", Masonry.NIGHT, ""); b.put(2, 3, 6, "e:merchant_balance", 'F'); for (int a = 1; a <= 3; a++) b.put(a, 2, 8, a == 2 ? "e:sealed_bin" : "e:cedar_drawer_cabinet", 'F'); b.put(1, 2, 2, "e:cedar_bench", 'R'); upstairs(b, "blue", 2); b.sign(2, 3, -1, 'F', "", "BANK", "counted twice", ""); done("bank", b, 2, 7);
        var g = near("guild", 40, 10, 13, 11); Masonry.hall(g, 7, new Style(0, "", "wine", "dark_oak", Masonry.NIGHT, true, false), "dark_oak_planks", 2, false);
        counter(g, 4, 8, 7); g.put(5, 3, 7, "e:stacked_books"); g.put(8, 3, 7, "e:memory_lamp"); for (int a = 2; a <= 10; a += 2) g.put(a, 3, 9, "e:civic_noticeboard", 'F'); g.put(1, 2, 3, "e:cartographers_table", 'R'); g.put(1, 2, 5, "e:bastion_weapon_display", 'R'); g.put(11, 2, 3, "e:cedar_table"); g.put(11, 2, 4, "e:cedar_stool"); g.put(11, 2, 2, "e:cedar_stool"); g.put(11, 3, 3, "e:ceramic_plate_stack"); g.put(1, 3, 7, "e:snowshoes", 'R'); g.sign(4, 4, -1, 'F', "", "GUILD", "bring rope", ""); done("guild", g, 6, 8);
    }
    /** Four posts, wine-red cloth and a counter towards the fire. */
    private void stall(String id, int[] at, String[] goods, int n) {
        var f = new Frame(c, at[0], at[1], at[2], 4, 3);
        for (int a = 0; a < 4; a++) for (int b = 0; b < 3; b++) { c.street(f.x(a, b), f.z(a, b), false); if ((a == 0 || a == 3) && b != 1) for (int h = 1; h <= 2; h++) f.put(a, h, b, "spruce_fence"); f.put(a, 3, b, b == 1 ? "red_wool" : "e:wine_awning", b == 0 ? 'F' : 'B', b != 1); }
        for (int a = 1; a <= 2; a++) { f.put(a, 1, 0, "e:cedar_counter", 'F'); f.put(a, 2, 0, goods[a - 1], 'F', turns(goods[a - 1])); } f.put(0, 1, 1, "e:cargo_crate"); f.put(3, 1, 1, n % 2 == 0 ? "barrel[facing=up]" : "e:grain_bin[facing=north]");
        places.put(id, new Place(id, new int[] {f.x(1, -2), f.z(1, -2)}, new int[] {f.x(1, 1), f.z(1, 1)}));
    }
    /** A house of two floors with a counter behind the door; its keepers live above it. */
    private static void shop(Frame f, int age, String shutters, String tile, String upper) { Masonry.house(f, 2, new Style(age, upper, shutters, "spruce", tile, age != 1, true), "spruce_planks"); counter(f, 1, 3, 6); f.put(4, 4, 4, Masonry.LAMP); }
    private static void upstairs(Frame f, String bed, int n) { f.bed(1, 6, 2, bed, 'F'); f.put(3, 6, 1, "e:cedar_wardrobe", 'B'); f.put(1, 6, 5, "e:quilt_stack", 'R'); f.put(1, 7, 5, n % 2 == 0 ? "e:night_wall_quilt" : "e:wine_wall_quilt", 'R'); f.put(3, 6, f.d - 2, n % 2 == 0 ? "e:writing_desk" : "e:porcelain_washstand", 'F'); f.put(f.w / 2, 8, f.d / 2, Masonry.LAMP); }

    // ---- Watch Terrace ----

    private void watchTerrace() {
        var f = near("watch", 24, -54, 15, 10); Masonry.hall(f, 7, new Style(1, "", "night", "dark_oak", Masonry.SNOW, false, false), "stone_bricks", 2, false);
        f.put(1, 2, 8, "e:bastion_weapon_display", 'F'); f.put(2, 3, 8, "e:snowshoes", 'F'); f.put(3, 3, 8, "e:snowshoes", 'F'); f.put(6, 3, 8, "e:duty_board", 'F'); f.put(7, 3, 8, "e:shelter_map", 'F'); f.put(8, 3, 8, "e:duty_board", 'F'); f.put(4, 2, 4, "e:cedar_table"); f.put(5, 2, 4, "e:cedar_table"); f.put(4, 3, 4, "e:ceramic_plate_stack"); f.put(4, 2, 5, "e:cedar_stool"); f.put(5, 2, 3, "e:cedar_stool"); for (int a : new int[] {11, 13}) { f.bed(a, 2, 7, "blue", 'B'); } f.put(12, 2, 8, "e:quilt_stack", 'F'); f.put(13, 2, 2, "e:broth_kettle"); f.put(1, 3, 2, "e:cloak_hooks", 'R'); f.put(1, 3, 3, "e:cloak_hooks", 'R'); f.put(1, 2, 3, "e:drying_boots", 'R'); f.sign(5, 4, -1, 'F', "PASS WATCH", "tell the next", "watch. twice.", ""); f.put(12, 5, -1, "e:sign_pass_watch", 'L'); done("watch", f, 9, 5);
        var m = near("maproom", -22, -54, 13, 10); Masonry.hall(m, 7, new Style(0, "", "wine", "spruce", Masonry.NIGHT, true, false), "spruce_planks", 2, false);
        for (int a = 5; a <= 7; a++) for (int b = 4; b <= 5; b++) m.put(a, 2, b, "e:cedar_table"); m.put(6, 3, 4, "e:way_model".isEmpty() ? "" : "e:stacked_books"); m.put(5, 3, 5, "e:memory_lamp"); for (int a : new int[] {2, 4, 8, 10}) m.put(a, 3, 8, a % 4 == 0 ? "e:shelter_map" : "e:route_board", 'F'); m.put(1, 2, 3, "e:cartographers_table", 'R'); m.put(1, 2, 5, "e:writing_desk", 'R'); m.put(11, 2, 3, "bookshelf"); m.put(11, 3, 3, "e:letter_rack", 'L'); m.put(11, 2, 5, "e:writing_desk", 'L'); m.sign(4, 4, -1, 'F', "MAP ROOM", "white parts:", "nobody came", "back yet"); done("maproom", m, 6, 7);
        var o = near("offices", -42, -55, 13, 9); Masonry.hall(o, 6, new Style(2, "e:night_boards", "wine", "spruce", Masonry.PLUM, false, false), "spruce_planks", 2, false); for (int a : new int[] {2, 4, 8, 10}) { o.put(a, 2, 5, "e:writing_desk", 'F'); o.put(a, 2, 4, "e:cedar_stool"); } for (int a = 1; a <= 11; a++) if (a != 6) o.put(a, 2, 7, a % 3 == 0 ? "e:budget_board" : "e:cedar_drawer_cabinet", 'F'); o.put(1, 2, 2, "e:petition_box", 'R'); o.sign(3, 4, -1, 'F', "COUNCIL OFFICES", "open books,", "open door,", "cold tea"); done("offices", o, 6, 4);
        var r = near("relief", 46, -55, 13, 9); Masonry.hall(r, 6, new Style(1, "", "wine", "mangrove", Masonry.NIGHT, false, false), "smooth_stone", 3, false); r.put(1, 2, 6, "e:rescue_sled", 'F'); r.put(3, 2, 6, "e:rescue_sled", 'F'); for (int a : new int[] {5, 7}) r.put(a, 3, 7, "e:stretcher_rack", 'F'); r.put(9, 2, 7, "e:medicine_shelf", 'F'); r.put(10, 2, 7, "e:quilt_stack", 'F'); r.put(11, 2, 7, "e:winter_parcels", 'F'); r.put(11, 3, 5, "e:rope_and_hook", 'L'); r.put(11, 3, 4, "e:snowshoes", 'L'); r.put(1, 3, 2, "e:cloak_hooks", 'R'); r.put(11, 2, 2, "e:broth_kettle"); r.sign(3, 4, -1, 'F', "RELIEF SERVICE", "we bring people", "home, not", "medals"); r.put(10, 5, -1, "e:sign_relief", 'L'); done("relief", r, 6, 5);
        var w = near("works", -58, -30, 13, 10); Masonry.hall(w, 6, new Style(2, Masonry.PINE, "night", "spruce", Masonry.SNOW, true, false), "e:pass_cobbles", 5, true); goods(w, 3, Masonry.MENDED, "e:sawn_boards", "e:timber_stack", "stone_bricks", "e:firewood_rack"); w.put(1, 2, 2, "e:smith_tool_rack", 'R'); w.put(1, 3, 4, "e:shovel_rack", 'R'); w.put(11, 3, 4, "e:shovel_rack", 'L'); w.put(11, 2, 2, "stonecutter", 'L'); w.sign(0, 3, -1, 'F', "WORKS SERVICE", "it held", "yesterday.", "check it anyway"); w.put(10, 5, -1, "e:sign_works", 'L'); done("works", w, 6, 4);
        // The training yard: posts to hit, ropes to climb, and a bench, because rest is on the timetable.
        var y = near("yard", 14, -38, 15, 7); for (int a = 0; a < 15; a++) for (int b = 0; b < 7; b++) { boolean rim = a == 0 || a == 14 || b == 6; y.put(a, 0, b, rim ? Masonry.STONE : (a + b) % 5 == 0 ? "gravel" : "coarse_dirt"); if (rim) y.put(a, 1, b, a % 4 == 2 || b % 3 == 0 && b < 6 ? "cobbled_deepslate_wall" : "e:gallery_rail", a == 0 ? 'L' : a == 14 ? 'R' : 'B', !(a % 4 == 2 || b % 3 == 0 && b < 6)); }
        for (int a : new int[] {3, 6, 9}) y.put(a, 1, 4, "e:practice_post", 'F'); y.put(12, 1, 4, "e:cedar_bench", 'F'); y.put(11, 1, 4, "e:cedar_bench", 'F'); y.put(1, 1, 4, "e:rescue_sled", 'F'); y.sign(2, 1, -1, 'F', "TRAINING YARD", "first lesson:", "carry each", "other"); c.set(y.x(2, -1), y.base, y.z(2, -1), Masonry.STONE); c.set(y.x(2, 0), y.base + 1, y.z(2, 0), Masonry.HEWN); done("yard", y, 7, 2);
    }

    // ---- Old Barracks ----

    private void barracks() {
        var f = near("clinic", -44, 16, 15, 11); Masonry.hall(f, 6, new Style(1, "", "night", "birch", Masonry.NIGHT, true, false), "smooth_stone", 2, false);
        for (int a : new int[] {1, 3, 5}) { f.bed(a, 2, 8, "white", 'B'); f.put(a + 1, 2, 9, "e:cedar_drawer_cabinet", 'F'); f.put(a + 1, 3, 9, a == 3 ? "e:memory_lamp" : "potted_blue_orchid"); } counter(f, 9, 12, 5); f.put(10, 3, 5, "e:physicians_tray", 'F'); f.put(12, 3, 5, "e:sealed_jars", 'F'); for (int a = 9; a <= 13; a++) { f.put(a, 2, 9, "e:medicine_shelf", 'F'); f.put(a, 3, 9, a % 2 == 0 ? "e:hanging_herb_bundle" : "e:vessel_shelf", 'F'); } f.put(1, 2, 2, "e:cedar_bench", 'R'); f.put(1, 2, 3, "e:cedar_bench", 'R'); f.put(1, 3, 5, "e:night_wall_quilt", 'R'); f.put(13, 2, 2, "e:porcelain_washstand", 'L'); f.put(13, 2, 7, "brewing_stand"); for (int h = 2; h <= 4; h++) f.put(8, h, 8, "e:linen_privacy_screen", 'R'); f.sign(5, 4, -1, 'F', "HEALER", "frost, falls", "and what you", "don't talk about"); done("clinic", f, 10, 7);
        var r = near("refuge", -66, 24, 17, 11); Masonry.hall(r, 7, new Style(0, "", "wine", "dark_oak", Masonry.PLUM, false, false), "spruce_planks", 3, false);
        for (int a = 1; a <= 9; a += 2) { r.bed(a, 2, 8, a % 4 == 1 ? "red" : "blue", 'B'); r.put(a + 1, 2, 9, "e:quilt_stack", 'F'); } for (int a : new int[] {2, 6}) r.put(a, 5, 9, "e:wine_wall_quilt", 'F'); r.put(13, 2, 5, "e:broth_kettle"); for (int a = 12; a <= 14; a++) { r.put(a, 2, 3, "e:cedar_bench", 'B'); r.put(a, 2, 7, "e:cedar_bench", 'F'); } r.put(15, 2, 9, "e:toy_shelf", 'F'); r.put(13, 2, 9, "e:firewood_rack", 'F'); r.put(1, 3, 2, "e:cloak_hooks", 'R'); r.put(1, 3, 3, "e:cloak_hooks", 'R'); r.put(1, 2, 2, "e:drying_boots", 'R'); r.sign(5, 4, -1, 'F', "OPEN REFUGE", "warm first,", "count second", ""); r.put(14, 5, -1, "e:sign_refuge", 'L'); done("refuge", r, 10, 5);
        var s = near("school", -36, 28, 13, 10); Masonry.hall(s, 6, new Style(2, "", "wine", "spruce", Masonry.NIGHT, true, false), "spruce_planks", 2, false); for (int b : new int[] {3, 5}) for (int a : new int[] {2, 4, 8, 10}) { s.put(a, 2, b, "e:cedar_table"); s.put(a, 2, b - 1, "e:cedar_stool"); if ((a + b) % 3 == 0) s.put(a, 3, b, "e:stacked_books"); } s.put(6, 2, 7, "e:charter_lectern", 'F'); for (int a : new int[] {4, 5, 7, 8}) s.put(a, 3, 8, a % 2 == 0 ? "e:shelter_map" : "e:route_board", 'F'); for (int h = 2; h <= 4; h++) { s.put(1, h, 8, "bookshelf"); s.put(11, h, 8, "bookshelf"); } s.put(1, 2, 6, "e:toy_shelf", 'R'); s.sign(3, 4, -1, 'F', "SCHOOL", "find a shelter,", "read a notice,", "share a coat"); done("school", s, 7, 6);
        var w = near("washhouse", -30, 52, 11, 9); if (w.c == c) wash(w);
    }
    private void wash(Frame w) { Masonry.hall(w, 5, new Style(1, Masonry.PINE, "night", "oak", Masonry.SNOW, false, false), "stone_bricks", 5, true); for (int a = 3; a <= 7; a += 2) w.put(a, 2, 5, "water_cauldron[level=3]"); for (int a = 1; a <= 9; a++) if (a != 5) w.put(a, 4, 6, "e:washing_line", 'F'); w.put(1, 2, 2, "e:wicker_basket"); w.put(1, 2, 3, "e:folded_linen"); w.put(9, 2, 7, "e:cedar_counter", 'F'); w.put(8, 2, 7, "e:cedar_counter", 'F'); w.put(8, 3, 7, "e:folded_linen"); w.sign(0, 3, -1, 'F', "WASH HOUSE", "hot water,", "cold gossip", ""); done("washhouse", w, 5, 6); }

    // ---- Pass Stores ----

    private void stores() {
        String[][] names = {{"PASS STORES", "food. it is", "yours. sign", "for it."}, {"WINTER STORES", "do not open", "before the", "first snow"}}; int[][] at = {{-78, 50}, {-52, 54}};
        for (int k = 0; k < 2; k++) {
            var d = near("stores" + k, at[k][0], at[k][1], 17, 11); Masonry.hall(d, 7, new Style(k, "", "wine", "spruce", k == 0 ? Masonry.NIGHT : Masonry.SNOW, false, false), "e:pass_cobbles", 5, true);
            goods(d, k, k == 0 ? new String[] {"e:ration_shelf", "e:grain_bin", "e:cargo_crate", "e:grain_sacks", "e:cheese_rack"} : new String[] {"e:quilt_stack", "e:winter_parcels", "e:firewood_rack", "e:salt_barrel", "e:cargo_crate"}); for (int a = 5; a <= 11; a += 3) { d.put(a, 2, 5, k == 0 ? "e:ration_shelf" : "e:winter_parcels", 'F'); d.put(a, 3, 5, "e:cargo_crate"); } d.put(1, 2, 1, "e:freight_scale", 'R'); d.put(15, 2, 1, "e:charter_lectern", 'L'); d.sign(4, 4, -1, 'F', names[k]); d.put(12, 5, -1, "e:sign_stores", 'L'); done("stores" + k, d, 8, 3);
        }
        var i = near("inspection", -36, 54, 11, 9); Masonry.hall(i, 6, new Style(2, "e:wine_boards", "night", "spruce", Masonry.PLUM, true, false), "polished_andesite", 2, false); counter(i, 2, 8, 5); i.put(3, 3, 5, "e:merchant_balance", 'F'); i.put(5, 3, 5, "e:stacked_books"); i.put(7, 3, 5, "e:memory_lamp"); for (int a = 1; a <= 9; a++) i.put(a, 2, 7, a % 2 == 0 ? "e:letter_rack" : "e:cedar_drawer_cabinet", 'F'); i.put(3, 4, 7, "e:budget_board", 'F'); i.put(7, 4, 7, "e:budget_board", 'F'); i.put(1, 2, 2, "e:cedar_bench", 'R'); i.put(9, 2, 2, "e:petition_box", 'L'); i.sign(3, 4, -1, 'F', "INSPECTION", "every sack has", "a number. ask", "to see it"); done("inspection", i, 5, 6);
    }

    // ---- Lantern Quarter ----

    private void lanterns() {
        var k = near("kitchen", 14, 14, 13, 10); Masonry.hall(k, 6, new Style(2, "", "wine", "spruce", Masonry.NIGHT, true, false), "spruce_planks", 2, false);
        for (int a = 1; a <= 4; a++) k.put(a, 2, 8, a == 2 ? "smoker" : a == 3 ? "furnace" : "e:cedar_counter", 'F'); k.put(1, 3, 8, "e:copper_cookpot"); k.put(4, 3, 8, "e:cutting_board", 'F'); k.put(3, 4, 8, "e:kitchen_pot_rack", 'F'); k.put(2, 2, 5, "e:broth_kettle"); k.put(4, 2, 5, "e:broth_kettle"); for (int a = 8; a <= 10; a++) { k.put(a, 2, 4, "e:cedar_table"); k.put(a, 2, 3, "e:cedar_stool"); k.put(a, 2, 5, "e:cedar_stool"); } k.put(9, 3, 4, "e:ceramic_plate_stack"); k.put(8, 3, 4, "e:bread_crate"); for (int a = 8; a <= 11; a++) k.put(a, 2, 8, a % 2 == 0 ? "e:ration_shelf" : "e:preserve_shelf", 'F'); k.put(1, 3, 2, "e:cloak_hooks", 'R'); k.sign(3, 4, -1, 'F', "REFUGE KITCHEN", "soup is not", "a reward", ""); done("kitchen", k, 5, 6);
        var b = near("bakery", 32, 32, 9, 10); shop(b, 1, "wine", Masonry.PLUM, ""); b.put(1, 3, 6, "e:bread_crate"); b.put(3, 3, 6, "cake"); b.put(1, 2, 8, "smoker", 'F'); b.put(2, 2, 8, "furnace", 'F'); b.put(3, 2, 8, "e:cedar_counter", 'F'); b.put(3, 3, 8, "e:bread_crate"); b.put(1, 2, 2, "e:open_grain_sack"); b.put(1, 2, 3, "e:grain_bin", 'R'); upstairs(b, "white", 1); b.sign(2, 3, -1, 'F', "RIDGE BREAD", "hard outside,", "soft inside,", "like us"); done("bakery", b, 2, 7);
        var t = near("tailor", 16, 34, 9, 10); shop(t, 2, "night", Masonry.NIGHT, "e:wine_boards"); t.put(1, 3, 6, "e:folded_linen"); t.put(1, 2, 8, "loom", 'F'); t.put(2, 2, 8, "loom", 'F'); t.put(3, 2, 8, "e:quilt_stack", 'F'); t.put(1, 3, 2, "e:cloak_hooks", 'R'); t.put(1, 3, 3, "e:cloak_hooks", 'R'); t.put(1, 2, 4, "red_wool"); t.put(1, 3, 4, "blue_wool"); upstairs(t, "red", 0); t.sign(2, 3, -1, 'F', "QUILTS & COATS", "patches free,", "stories extra", ""); done("tailor", t, 2, 7);
        var l = near("books", 44, 34, 9, 10); shop(l, 0, "wine", Masonry.SNOW, "e:night_boards"); l.put(2, 3, 6, "e:stacked_books"); for (int a = 1; a <= 3; a++) for (int h = 2; h <= 3; h++) l.put(a, h, 8, "bookshelf"); l.put(1, 2, 2, "bookshelf"); l.put(1, 3, 2, "e:stacked_books"); l.put(1, 2, 4, "e:cedar_bench", 'R'); upstairs(l, "blue", 2); l.sign(2, 3, -1, 'F', "LAMP & LETTERS", "read here,", "it's warm", ""); done("books", l, 2, 7);
        var a = near("tavern", -20, 30, 13, 10); Masonry.hall(a, 6, new Style(0, "e:wine_boards", "night", "dark_oak", Masonry.NIGHT, true, false), "spruce_planks", 2, false); counter(a, 7, 10, 6); a.put(8, 3, 6, "e:ceramic_plate_stack"); for (int q = 7; q <= 11; q++) a.put(q, 2, 8, "barrel[facing=" + Canvas.SIDE[a.side('F')] + "]"); for (int z : new int[] {2, 5}) { a.put(3, 2, z, "e:cedar_table"); a.put(2, 2, z, "e:cedar_stool"); a.put(4, 2, z, "e:cedar_stool"); a.put(3, 3, z, z == 2 ? "e:memory_lamp" : "e:ceramic_plate_stack"); } a.put(2, 2, 8, "e:broth_kettle"); a.put(11, 2, 2, "note_block"); a.put(11, 2, 3, "e:cedar_stool"); a.sign(3, 4, -1, 'F', "SECOND BELL", "tea for watch-", "men, songs for", "everyone"); done("tavern", a, 9, 7);
    }

    // ---- Stone Fold ----

    private void stoneFold() {
        var f = near("fold", 82, 28, 15, 10); Masonry.hall(f, 6, new Style(0, Masonry.PINE, "wine", "spruce", Masonry.SNOW, true, false), "packed_mud", 5, true); for (int a : new int[] {2, 5, 9, 12}) { f.put(a, 2, 8, "e:hay_rack", 'F'); f.put(a + 1 == 13 ? 11 : a + 1, 2, 8, "hay_block"); } for (int a : new int[] {4, 10}) for (int b = 5; b <= 8; b++) f.put(a, 2, b, "spruce_fence"); f.put(1, 2, 2, "water_cauldron[level=3]"); f.put(1, 2, 3, "e:cheese_rack", 'R'); f.put(13, 2, 2, "e:cheese_rack", 'L'); f.put(13, 2, 3, "e:wicker_basket"); f.sign(0, 3, -1, 'F', "STONE FOLD", "goats: 41", "names: 41", ""); f.put(12, 5, -1, "e:sign_stone_fold", 'L'); done("fold", f, 7, 4);
        var g = near("greenhouse", 58, 34, 11, 9); for (int a = 0; a < 11; a++) for (int b = 0; b < 9; b++) { boolean edge = a == 0 || b == 0 || a == 10 || b == 8, post = edge && (a % 5 == 0 && (b == 0 || b == 8) || b % 4 == 0 && (a == 0 || a == 10)); g.put(a, 0, b, Masonry.STONE); g.put(a, 1, b, edge ? Masonry.STONE : a == 5 ? "e:pass_cobbles" : "dirt"); for (int h = 2; h <= 5; h++) g.put(a, h, b, !edge ? "air" : h == 5 || post ? Masonry.POST : h == 2 ? Masonry.stone(g, a, h, b, 1) : "glass"); int up = Math.min(a, 10 - a); for (int h = 6; h < 6 + up / 2; h++) if (b == 0 || b == 8) g.put(a, h, b, "glass"); g.put(a, 5 + (up + 1) / 2, b, a == 5 ? Masonry.POST : edge && up == 0 ? Masonry.POST : "glass"); }
        for (int a = 1; a <= 9; a++) if (a != 5) for (int b = 1; b <= 7; b++) if (b % 3 != 0) g.put(a, 2, b, a % 2 == 0 ? "e:cold_frame" : b % 2 == 0 ? "sweet_berry_bush[age=3]" : "e:seedling_tray", 'F', a % 2 != 0 && b % 2 != 0); for (int a : new int[] {3, 7}) for (int b : new int[] {1, 7}) g.put(a, 2, b, "e:seedling_tray", 'F'); g.put(5, 6, 4, Masonry.LAMP); g.door(5, 0, 2, "spruce", false); g.put(5, 4, 0, "glass"); g.put(5, 1, -1, "e:pass_stone_steps", 'B'); g.put(5, 1, 0, Masonry.HEWN); g.put(3, 2, 0, Masonry.HEWN); g.put(3, 3, 0, Masonry.HEWN); g.sign(3, 3, -1, 'F', "GLASS HOUSE", "shut the door.", "SHUT THE DOOR", ""); done("greenhouse", g, 5, 4);
        var d = near("greengrocer", 58, 62, 9, 10); shop(d, 0, "night", Masonry.PLUM, ""); d.put(1, 3, 6, "e:garden_crate"); d.put(3, 3, 6, "e:cheese_rack", 'F'); d.put(1, 2, 8, "e:garden_crate"); d.put(2, 2, 8, "e:cheese_rack", 'F'); d.put(3, 2, 8, "e:apple_crate"); d.put(1, 2, 2, "pumpkin"); d.put(1, 2, 3, "e:garden_crate"); upstairs(d, "light_blue", 1); d.sign(2, 3, -1, 'F', "GREENS & GOAT", "both hardy", "", ""); done("greengrocer", d, 2, 7);
    }
    /** Pens, cold frames and beds of what grows in thin air, on whatever Stone Fold has left. */
    private void fold() {
        patch(78, 34, 100, 62, 0); patch(52, 18, 62, 30, 1); patch(54, 40, 66, 52, 1); patch(74, 60, 104, 84, 0); patch(60, 70, 72, 92, 1); patch(-104, 60, -76, 84, 0); patch(-84, 88, -56, 104, 1); patch(20, 94, 48, 106, 1); patch(-44, 94, -18, 106, 0);
        greens.add(at(-78, -12)); greens.add(at(82, -30)); greens.add(at(8, 26)); greens.add(at(-30, 42)); greens.add(at(48, 14));
    }
    private void patch(int x0, int z0, int x1, int z1, int kind) {
        for (int x = x0; x <= x1; x++) for (int z = z0; z <= z1; z++) {
            if (!open(x, z)) continue; int g = c.ground(x, z), a = x - x0, b = z - z0; boolean even = true; for (int k = 0; k < 4; k++) even &= c.in(x + Canvas.DX[k], z + Canvas.DZ[k]) && c.ground(x + Canvas.DX[k], z + Canvas.DZ[k]) >= g;
            if (kind == 0) {   // a pen of dry stone with a rack of hay
                boolean rim = a % 11 == 0 || b % 9 == 0; if (rim) { if (a % 11 == 5 || b % 9 == 4) { c.set(x, g + 1, z, "spruce_fence_gate[facing=" + (a % 11 == 0 ? "east" : "north") + ",open=true]"); } else c.set(x, g + 1, z, Canvas.hash(x, z, 4) == 0 ? "mossy_cobblestone_wall" : "cobbled_deepslate_wall"); c.set(x, g, z, Masonry.OLD); flat[i(x, z)] = true; }
                else { c.set(x, g, z, Canvas.hash(x, z, 5) == 0 ? "coarse_dirt" : "grass_block"); flat[i(x, z)] = true; if (a % 11 == 2 && b % 9 == 1) c.set(x, g + 1, z, "e:hay_rack[facing=south]"); else if (a % 11 == 8 && b % 9 == 7) c.set(x, g + 1, z, "water_cauldron[level=3]"); else if (Canvas.hash(z, x, 6) == 0) c.set(x, g + 1, z, "short_grass"); }
            } else { flat[i(x, z)] = true;
                if (!even || a % 4 == 0) { c.set(x, g, z, a % 4 == 0 ? "gravel" : Masonry.OLD); if (a % 8 == 0 && b % 6 == 2) c.set(x, g + 1, z, "e:refuge_lantern"); continue; }
                if (a % 8 == 2 && b % 5 < 3) { c.set(x, g, z, "gravel"); c.set(x, g + 1, z, "e:cold_frame"); continue; } if (a % 4 == 2 && b % 6 == 3) { c.set(x, g, z, "water"); c.set(x, g - 1, z, "clay"); continue; }
                c.set(x, g, z, "farmland[moisture=7]"); c.set(x, g + 1, z, new String[] {"beetroots[age=3]", "potatoes[age=7]", "carrots[age=7]"}[Math.floorMod(a / 4 + b / 9, 3)]); }
        }
        fields.add(at((x0 + x1) / 2, (z0 + z1) / 2));
    }

    // ---- Lower Roads ----

    private void lowerRoads() {
        var f = near("wagons", 20, 76, 17, 11); Masonry.hall(f, 6, new Style(1, Masonry.PINE, "wine", "spruce", Masonry.NIGHT, false, false), "packed_mud", 5, true);
        for (int a : new int[] {1, 5, 11, 15}) { f.put(a, 2, 9, "e:hay_rack", 'F'); f.put(a, 2, 8, "hay_block"); f.put(a, 4, 9, "e:harness_rack", 'F'); } for (int a : new int[] {3, 7, 9, 13}) for (int b = 6; b <= 9; b++) f.put(a, 2, b, "spruce_fence"); f.put(4, 2, 9, "water_cauldron[level=3]"); f.put(12, 2, 9, "water_cauldron[level=3]"); f.put(1, 2, 2, "e:saddle_stand", 'R'); f.put(1, 2, 3, "e:saddle_stand", 'R'); f.put(15, 2, 2, "e:wheel_stack"); f.put(15, 2, 3, "e:quilt_stack", 'L'); f.put(14, 2, 2, "e:cedar_counter", 'F'); f.put(14, 3, 2, "e:route_board", 'F'); f.sign(4, 4, -1, 'F', "WAGONS", "Veyr and Ordel", "quilts", "included"); done("wagons", f, 8, 3);
        var r = near("repair", -28, 82, 13, 10); Masonry.hall(r, 6, new Style(2, Masonry.PINE, "night", "spruce", Masonry.PLUM, true, false), "packed_mud", 5, true); r.put(2, 2, 5, "e:wheel_bench", 'F'); r.put(3, 2, 5, "e:wheel_bench", 'F'); r.put(1, 2, 8, "e:wheel_stack"); r.put(2, 2, 8, "e:wheel_stack"); r.put(10, 2, 8, "e:sawn_boards", 'F'); r.put(11, 2, 8, "e:timber_stack", 'F'); r.put(9, 2, 8, "stonecutter", 'F'); r.put(11, 2, 5, "e:smith_tool_rack", 'L'); r.put(11, 2, 3, "anvil", 'F'); for (int a = 4; a <= 8; a++) r.put(a, 4, 8, "e:cart_wheel", 'F'); r.sign(0, 3, -1, 'F', "CART REPAIRS", "roof before", "rank, wheel", "before roof"); done("repair", r, 6, 5);
        var k = near("smithy", 40, 92, 11, 10); Masonry.hall(k, 6, new Style(0, "", "wine", "spruce", Masonry.NIGHT, false, false), "cobblestone", 5, true); k.put(2, 2, 8, "blast_furnace", 'F'); k.put(3, 2, 8, "lava_cauldron"); k.put(4, 2, 8, "furnace", 'F'); k.put(4, 2, 5, "anvil", 'R'); k.put(1, 2, 5, "e:smith_tool_rack", 'R'); k.put(1, 2, 4, "e:smith_tool_rack", 'R'); k.put(9, 3, 7, "e:shovel_rack", 'L'); k.put(9, 3, 6, "e:rope_and_hook", 'L'); k.put(9, 2, 5, "smithing_table"); k.put(8, 2, 8, "water_cauldron[level=3]"); Masonry.chimney(k, 3, 9, 14); k.sign(0, 3, -1, 'F', "SMITH", "hinges,", "horseshoes,", "hope"); done("smithy", k, 6, 6);
        var w = near("wayhouse", -10, 80, 17, 12); Masonry.hall(w, 10, new Style(1, "", "wine", "dark_oak", Masonry.NIGHT, false, false), "spruce_planks", 2, false);
        for (int a = 1; a < 16; a++) for (int b = 1; b < 11; b++) w.put(a, 6, b, "spruce_planks"); for (int a = 4; a < 15; a += 4) w.put(a, 5, 5, Masonry.LAMP); counter(w, 9, 13, 8); w.put(10, 3, 8, "e:ceramic_plate_stack"); w.put(13, 3, 8, "e:memory_lamp"); for (int a = 9; a <= 13; a++) { w.put(a, 2, 10, "barrel[facing=" + Canvas.SIDE[w.side('F')] + "]"); w.put(a, 3, 10, a % 2 == 0 ? "e:preserve_shelf" : "e:ration_shelf", 'F'); }
        for (int b : new int[] {3, 7}) { w.put(2, 2, b, "e:cedar_table"); w.put(3, 2, b, "e:cedar_table"); w.put(1, 2, b, "e:cedar_stool"); w.put(4, 2, b, "e:cedar_stool"); w.put(2, 3, b, b == 3 ? "e:ceramic_plate_stack" : "e:memory_lamp"); } w.put(2, 2, 10, "e:broth_kettle"); w.put(4, 2, 10, "e:firewood_rack", 'F'); w.put(1, 3, 1, "e:cloak_hooks", 'R'); w.put(1, 2, 1, "e:drying_boots", 'R');
        for (int i = 0; i < 5; i++) { int b = 6 - i; for (int h = 3 + i; h <= 6; h++) w.put(15, h, b, "air"); w.put(15, 2 + i, b, "spruce_stairs", 'F'); if (i > 0) w.put(15, 1 + i, b, "spruce_slab[type=top]"); w.put(14, 7, b, "spruce_fence"); } w.put(14, 7, 7, "spruce_fence");
        for (int a : new int[] {1, 5, 9}) { w.bed(a, 7, 9, a == 5 ? "blue" : "red", 'B'); w.put(a + 1, 7, 10, "e:cedar_drawer_cabinet", 'F'); w.put(a + 1, 8, 10, "e:memory_lamp"); w.put(a + 2, 7, 10, "e:quilt_stack", 'F'); if (a > 1) for (int h = 7; h <= 9; h++) for (int b = 8; b <= 10; b++) w.put(a - 1, h, b, "e:linen_privacy_screen", 'R'); } for (int a : new int[] {3, 7, 11}) { w.bed(a, 7, 2, "white", 'F'); w.put(a + 1, 7, 1, "e:cedar_drawer_cabinet", 'B'); }
        w.sign(5, 4, -1, 'F', "THE LEFT-ON", "LANTERN", "beds, broth,", "both late"); w.put(12, 5, -1, "e:sign_wayhouse", 'L'); done("wayhouse", w, 11, 9);
        // The southern way in: two posts, a lamp on each, and nothing between them.
        for (int s : new int[] {-1, 1}) { int x = 1 + s * 5, z = 101, g = c.ground(x, z); for (int y = g; y <= 7; y++) for (int j = 0; j < 2; j++) c.set(x + s * j, y, z, y == 7 ? Masonry.HEWN : Masonry.OLD); c.street(x, z, false); c.street(x + s, z, false); c.set(x, 8, z, "e:refuge_lantern"); c.set(x, 5, z - 1, "e:serevan_banner[facing=north]"); c.set(x, 5, z + 1, "e:serevan_banner[facing=south]"); flat[i(x, z)] = flat[i(x + s, z)] = true; posts.add(p(1 + s * 2, 98)); }
    }

    // ---- the two shoulders ----

    /** Cairn Garden, on a ledge under the western peak. Nobody on a horse stands in it. */
    private void garden() {
        for (int dx = -10; dx <= 10; dx++) for (int dz = -10; dz <= 10; dz++) { double r = Math.hypot(dx, dz); if (r > 10.4) continue; int x = -82 + dx, z = -14 + dz; c.ground(x, z, 19); if (r <= 9 && (r > 6.6 || r < 3 || Math.abs(dx) < 1 || Math.abs(dz) < 1)) pave(x, z, r < 3 ? 0 : 2); else flat[i(x, z)] = true; }
    }
    /** The level place on the other shoulder, where the beacon stands. */
    private void lookout() { for (int x = 84; x <= 101; x++) for (int z = -34; z <= -18; z++) { c.ground(x, z, 25); if (x < 92 && z > -33 && z < -19) pave(x, z, x > 85 && z % 6 != 0 ? 2 : 0); else flat[i(x, z)] = true; } }
    private void cairns() {
        int g = 19; String[][] names = {{"LUTHEN MARRICK", "kept a door,", "not a throne", ""}, {"PERA VALE", "kept the pots", "full", ""}, {"THE CARRIER", "nobody knew", "her name. she", "knew the way"}, {"FOR THE ONES", "still on", "the road", ""}};
        for (int k = 0; k < 16; k++) { double t = Math.toRadians(k * 22.5 + 11.25), r = k % 2 == 0 ? 4.6 : 5.6; int x = -82 + (int) Math.round(r * Math.cos(t)), z = -14 + (int) Math.round(r * Math.sin(t)); if (c.street(x, z) || !c.free(x, g + 1, z)) continue; c.set(x, g + 1, z, k % 4 == 0 ? "e:remembrance_stone[facing=" + face(-82 - x, -14 - z) + "]" : k % 2 == 0 ? "e:cairn" : k % 3 == 0 ? "e:winter_flower_box[facing=" + face(-82 - x, -14 - z) + "]" : "e:memory_lamp"); }
        c.set(-82, g + 1, -14, Masonry.HEWN); c.set(-82, g + 2, -14, "e:cairn"); c.set(-82, g + 3, -14, "e:memory_lamp"); c.street(-82, -14, false); int[][] at = {{-84, -12, 6}, {-80, -12, 2}, {-84, -16, 10}, {-80, -16, 14}}; for (int k = 0; k < 4; k++) sign(at[k][0], at[k][1], at[k][2], names[k]);
        for (int[] q : new int[][] {{-90, -14}, {-82, -22}, {-82, -6}}) stand(q[0], q[1], "e:cedar_bench[facing=" + face(-82 - q[0], -14 - q[1]) + "]"); places.put("cairns", new Place("cairns", p(-79, -14), p(-79, -14)));
    }
    private static String face(int x, int z) { return Canvas.SIDE[side(x, z)]; }
    /** The warning relay on the eastern shoulder, a shelter beside it, and the best view in the mountains. */
    private void highWalk() {
        cairns(); var f = lot("beacon", 92, -30, 3, 7, 7); int top = 14;
        for (int a = 0; a < 7; a++) for (int b = 0; b < 7; b++) { boolean edge = a == 0 || b == 0 || a == 6 || b == 6, corner = (a == 0 || a == 6) && (b == 0 || b == 6); f.put(a, 0, b, Masonry.OLD); f.put(a, 1, b, edge ? Masonry.OLD : "spruce_planks"); for (int h = 2; h <= top; h++) f.put(a, h, b, corner ? Masonry.HEWN : edge ? Masonry.stone(f, a, h, b, h < 6 ? 0 : 1) : h == top ? Masonry.PINE : "air"); if (edge) f.put(a, top + 1, b, corner ? Masonry.HEWN : "e:gallery_rail", a == 0 ? 'L' : a == 6 ? 'R' : b == 0 ? 'F' : 'B', !corner); if (corner) for (int h = 2; h <= 4; h++) f.put(a, top + h, b, Masonry.POST); if (edge) f.put(a, top + 5, b, Masonry.BEAM); }
        Masonry.cap(c, f.x(3, 3), f.z(3, 3), 4, f.base + top + 5, 1, Masonry.NIGHT); for (int h = 2; h <= top; h++) f.put(1, h, 1, "ladder", 'R'); f.put(3, top + 1, 3, "e:signal_brazier"); f.put(3, top + 4, 2, "bell[attachment=ceiling,facing=north]"); f.put(3, top + 5, 2, Masonry.BEAM); f.put(1, top + 1, 1, "air"); for (int h : new int[] {5, 9}) for (int a : new int[] {3}) { f.put(a, h, 0, Masonry.GLOW); f.put(a, h, 6, Masonry.GLOW); f.put(0, h, a, Masonry.GLOW); f.put(6, h, a, Masonry.GLOW); }
        f.door(3, 0, 2, "spruce", false); f.put(3, 1, -1, "e:pass_stone_steps", 'B'); f.put(5, 2, 5, "e:quilt_stack", 'F'); f.put(4, 2, 5, "e:broth_kettle"); f.put(5, 3, 3, "e:shelter_map", 'L'); f.put(5, 2, 2, "e:cedar_stool"); f.put(5, 3, 1, "e:cloak_hooks", 'L'); f.put(1, 2, 5, "e:firewood_rack", 'R'); f.sign(1, 3, -1, 'F', "THE BEACON", "one fire: storm", "two: come home", "three: bring tea"); done("beacon", f, 3, 3);
        int[] v = at(86, -26); places.put("highwalk", new Place("highwalk", v, v)); posts.add(at(83, -42));
    }
    /** The hut outside the gate, for whoever comes too late to climb the last bend. */
    private void shelter() {
        var f = near("shelter", -38, -102, 9, 8); Masonry.hall(f, 5, new Style(0, "", "wine", "spruce", Masonry.SNOW, false, false), "spruce_planks", 1, false); f.bed(1, 2, 5, "red", 'B'); f.bed(3, 2, 5, "blue", 'B'); f.put(2, 2, 6, "e:quilt_stack", 'F'); f.put(5, 2, 6, "e:firewood_rack", 'F'); f.put(6, 2, 6, "e:ration_shelf", 'F'); f.put(7, 2, 5, "e:broth_kettle"); f.put(1, 3, 2, "e:cloak_hooks", 'R'); f.put(7, 2, 2, "e:cedar_bench", 'L'); f.put(7, 3, 3, "e:shelter_map", 'L'); f.sign(2, 3, -1, 'F', "LAST SHELTER", "never locked.", "leave wood for", "the next one"); done("shelter", f, 4, 4);
    }

    // ---- homes ----

    /** Along every way, on both sides, wherever there is still room for a house and its gallery. */
    private void homes() {
        for (int k : new int[] {4, 6, 13, 2, 14, 3, 7, 1, 10, 11, 8, 15, 5}) {
            var road = ROADS.get(k); var points = new int[road.points.length][]; for (int j = 0; j < points.length; j++) points[j] = p(road.points[j][0], road.points[j][1]); var at = curve(points);
            for (int side : new int[] {1, -1}) for (int s = 12, built = 0; s < at.size() - 6 && built < (k == 2 ? 9 : 6) && homes.size() < 44; s += 5) {
                double[] a = at.get(s), b = at.get(Math.min(at.size() - 1, s + 4)); double dx = b[0] - a[0], dz = b[1] - a[1], len = Math.hypot(dx, dz); if (len < .1 || Math.abs(a[0]) > 100 || Math.abs(a[1]) > 98) continue;
                int n = count, w = n % 4 == 2 ? 9 : 7, d = 8 + n % 3, floors = n % 8 == 5 ? 1 : n % 9 == 4 ? 3 : 2, x = (int) Math.round(a[0] - dz / len * side * (road.half + 5 + d / 2.0)), z = (int) Math.round(a[1] + dx / len * side * (road.half + 5 + d / 2.0));
                String id = "home" + homes.size(); var f = near(id, x, z, w, d, 4, 4, 7); if (f == null) continue; count++; built++;
                Masonry.house(f, floors, Style.of(n), n % 2 == 0 ? "spruce_planks" : "dark_oak_planks"); Masonry.home(f, floors, n); homes.add(id); done(id, f, w / 2, d / 2); yard(f, n);
            }
        }
    }
    /** Beside the door and along the walls: firewood, snow shovels, hardy flowers, boots. */
    private void yard(Frame f, int n) {
        for (int a = 0; a < f.w; a++) for (int b = -4; b < 0; b++) {
            int x = f.x(a, b), z = f.z(a, b), g = c.ground(x, z); if (c.street(x, z) || !c.get(x, g, z).isEmpty() || !c.free(x, g + 1, z) || g != f.base) continue; int k = Canvas.hash(x, z, 9); c.set(x, g, z, k < 5 ? "grass_block" : k < 7 ? "e:pass_cobbles" : "gravel");
            if (k < 4) c.set(x, g + 1, z, new String[] {"fern", "e:garden_hosta", "azure_bluet", "sweet_berry_bush[age=2]"}[k]); else if (k == 8 && b == -1 && a > 0 && a < f.w - 1 && a != f.w / 2) c.set(x, g + 1, z, "barrel[facing=up]");
        }
        String[] by = {"e:firewood_rack", "e:shovel_rack", "e:drying_boots", "e:rescue_sled", "e:cedar_bench", "e:winter_flower_box"}; int b = f.d / 2;
        for (int s : new int[] {-1, f.w}) { int x = f.x(s, b), z = f.z(s, b), k = (n + (s < 0 ? 0 : 3)) % by.length; if (c.in(x, z) && !c.street(x, z) && c.ground(x, z) == f.base) { f.add(s, 1, b, by[k], s < 0 ? 'L' : 'R'); if (k == 0) { f.add(s, 1, b + 1, by[k], s < 0 ? 'L' : 'R'); f.add(s, 2, b, by[k], s < 0 ? 'L' : 'R'); } } }
    }

    // ---- between the houses ----

    private boolean bare(int x, int z) { int k = i(x, z); return !flat[k] && wall[k] == 0 && !c.street(x, z) && taken[k] == null && c.get(x, c.ground(x, z), z).isEmpty() && c.free(x, c.ground(x, z) + 1, z); }
    /** Loose earth settles a little; terraces and crags stay as they are. */
    private void smooth() {
        for (int turn = 0; turn < 2; turn++) for (int x = MIN + 1; x < MAX; x++) for (int z = MIN + 1; z < MAX; z++) {
            if (!bare(x, z)) continue; int g = c.ground(x, z), up = 0, down = 0; for (int k = 0; k < 4; k++) { int h = c.ground(x + Canvas.DX[k], z + Canvas.DZ[k]); if (h > g) up++; if (h < g) down++; }
            if (up >= 3) c.ground(x, z, g + 1); else if (down >= 3) c.ground(x, z, g - 1);
        }
    }
    /** Where a way or a yard ends above a drop: a low wall, a rail, now and then a lamp, so that nobody finds the edge at night. */
    private void railings() {
        for (int x = MIN + 2; x < MAX - 1; x++) for (int z = MIN + 2; z < MAX - 1; z++) {
            int g = c.ground(x, z); if (g > 24 || c.street(x, z) || taken[i(x, z)] != null || !c.free(x, g + 1, z) || !c.get(x, g, z).isEmpty() && !flat[i(x, z)]) continue; boolean drop = false, near = false; for (int k = 0; k < 4; k++) { int nx = x + Canvas.DX[k], nz = z + Canvas.DZ[k]; drop |= c.ground(nx, nz) <= g - 3; } for (int dx = -4; dx <= 4 && !near; dx++) for (int dz = -4; dz <= 4; dz++) near |= c.street(x + dx, z + dz) && Math.abs(c.ground(x + dx, z + dz) - g) < 2;
            if (!drop || !near) continue; c.set(x, g, z, Masonry.STONE); c.set(x, g + 1, z, Canvas.hash(x, z, 9) == 0 ? Masonry.HEWN : "cobbled_deepslate_wall"); if (Canvas.hash(x, z, 9) == 0) c.set(x, g + 2, z, Canvas.hash(z, x, 2) == 0 ? "e:refuge_lantern" : "e:winter_flower_box[facing=south]"); flat[i(x, z)] = true;
        }
    }
    private void furniture() {
        for (var road : ROADS) {
            var points = new int[road.points.length][]; for (int j = 0; j < points.length; j++) points[j] = p(road.points[j][0], road.points[j][1]); var at = curve(points); int every = road.kind == 0 ? 24 : road.kind == 1 ? 30 : 36;
            for (int s = every / 2, n = 0; s < at.size() - 4; s += every, n++) {
                double[] a = at.get(s), b = at.get(s + 3); double dx = b[0] - a[0], dz = b[1] - a[1], len = Math.hypot(dx, dz); if (len < .1) continue; int side = n % 2 == 0 ? 1 : -1;
                int x = (int) Math.round(a[0] - dz / len * side * (road.half + 1.2)), z = (int) Math.round(a[1] + dx / len * side * (road.half + 1.2)); if (open(x, z) && wall[i(x, z)] == 0) { Masonry.lamp(c, x, z); c.set(x, c.ground(x, z), z, "gravel"); }
                int ox = (int) Math.round(a[0] + dz / len * side * (road.half + 1.2)), oz = (int) Math.round(a[1] - dx / len * side * (road.half + 1.2)); if (n % 3 == 1 && open(ox, oz)) c.set(ox, c.ground(ox, oz) + 1, oz, new String[] {"e:finger_post", "e:cedar_bench", "e:cairn", "e:firewood_rack"}[Canvas.hash(ox, oz, 4)] + (Canvas.hash(ox, oz, 4) == 2 ? "" : "[facing=" + face((int) Math.round(dz * side * -9), (int) Math.round(dx * side * 9)) + "]"));
            }
        }
        int[][] carts = {{-20, 74, 1, 0}, {14, 90, 0, 1}, {-52, 66, 1, 2}, {-60, 36, 0, 2}, {34, 82, 1, 0}, {-8, -90, 0, 1}, {10, 60, 0, 3}, {-14, 98, 1, 1}, {56, 70, 0, 0}, {-56, 80, 0, 4}};
        for (int[] q : carts) for (int r = 0; r < 9; r++) { int x = q[0] + Canvas.hash(q[0], r, 2 * r + 1) - r, z = q[1] + Canvas.hash(q[1], r, 2 * r + 1) - r; boolean free = true; for (int i = -1; i <= 4; i++) for (int j = -1; j <= 4; j++) free &= c.in(x + i, z + j) && open(x + i, z + j) && !flat[i(x + i, z + j)] && c.ground(x + i, z + j) == c.ground(x, z); if (!free) continue; Masonry.cart(c, x, z, q[2] == 1, new String[] {"e:cargo_crate", "hay_block", "e:apple_crate", "red_wool", "e:salt_barrel"}[q[3]]); break; }
        for (int[] q : new int[][] {{0, -40}, {-44, -45}, {44, -45}, {-52, 22}, {46, 16}, {26, 44}, {-62, 50}, {0, 40}, {4, 76}, {-36, 74}}) posts.add(at(q[0], q[1]));
        for (int[] q : new int[][] {{-88, -40}, {88, 6}, {-70, -96}, {60, -98}, {24, -92}, {-14, -84}, {12, -100}}) for (int r = 0; r < 6; r++) { int x = q[0] + r, z = q[1] + r / 2; if (!bare(x, z)) continue; c.set(x, c.ground(x, z), z, Masonry.OLD); c.set(x, c.ground(x, z) + 1, z, "e:cairn"); break; }
    }
    /** Spruce on both shoulders and outside the gate, thinner with every block upwards; rowans between the houses. The gate and the garden stay in view. */
    private void woods() {
        for (int x = MIN + 3; x < MAX - 2; x += 4) for (int z = MIN + 3; z < MAX - 2; z += 4) {
            int px = x + Canvas.hash(x, z, 4) - 1, pz = z + Canvas.hash(z, x, 4) - 1; if (!c.in(px, pz) || !bare(px, pz) || !open(px, pz)) continue; int g = c.ground(px, pz), roll = Canvas.hash(px, pz, 10); boolean out = Math.abs(px) > 62 || pz > 92 || pz < -74, view = pz < -74 && pz > -104 && Math.abs(px) < 44 || Math.hypot(px + 78, pz + 12) < 19; if (roll < (g > 30 ? 9 : g > 22 ? 6 : view ? 8 : out ? 2 : 6)) continue;
            boolean near = false; int gap = out ? 2 : 3; for (int dx = -gap; dx <= gap; dx++) for (int dz = -gap; dz <= gap; dz++) near |= c.street(px + dx, pz + dz) || taken(px + dx, pz + dz) != null || Math.abs(c.ground(px + dx, pz + dz) - g) > 4 && Math.abs(dx) + Math.abs(dz) < 2; if (near) continue;
            int k = Canvas.hash(pz, px, 12); Masonry.tree(c, px, pz, out ? g > 20 ? 1 : k < 7 ? 0 : k < 9 ? 4 : k < 11 ? 1 : 2 : k < 5 ? 3 : k < 8 ? 1 : 2);
        }
    }
    /** The skin of everything that nobody has covered yet: grass below, bare rock where it is steep, snow above. */
    private void last() {
        for (int x = MIN; x <= MAX; x++) for (int z = MIN; z <= MAX; z++) {
            int g = c.ground(x, z), low = g; for (int k = 0; k < 4; k++) if (c.in(x + Canvas.DX[k], z + Canvas.DZ[k])) low = Math.min(low, c.ground(x + Canvas.DX[k], z + Canvas.DZ[k])); int k = i(x, z); boolean wild = rock[k] > .12 && !flat[k] && taken[k] == null && !c.street(x, z) || z < NORTH - 3 && taken[k] == null && !c.street(x, z), steep = g - low >= 2; int h = Canvas.hash(x, z, 14), snow = g + Canvas.hash(x / 3, z / 3, 5);
            String stone = switch ((Canvas.hash(Math.floorDiv(x, 3), Math.floorDiv(z, 3) + g / 4 * 9, 7) + Canvas.hash(x, z + g, 3)) % 8) { case 0, 1 -> "stone"; case 2, 3 -> "andesite"; case 4 -> "tuff"; case 5 -> "cobbled_deepslate"; case 6 -> "deepslate"; default -> "stone"; };
            if (c.get(x, g, z).isEmpty()) {
                boolean under = false; for (int y = 3; y <= 12 && !under; y++) under = c.get(x, g + y, z).contains("leaves");
                c.set(x, g, z, wild && snow > 31 && g - low < 4 ? "snow_block" : wild && (steep || rock[k] > .45 && h < 9) ? stone : steep && !wild ? h < 9 ? Masonry.OLD : Masonry.STONE : under && h < 6 ? h < 3 ? "podzol" : "coarse_dirt" : "grass_block"); String top = c.get(x, g, z);
                if (top.equals("grass_block") && h < 5) c.add(x, g + 1, z, h < 2 ? "short_grass" : new String[] {"fern", "azure_bluet", "fern", "e:garden_hosta", "short_grass", "sweet_berry_bush[age=1]"}[Canvas.hash(z, x, 6)]); else if (wild && !top.equals("snow_block") && snow > 24 && h > 5) c.add(x, g + 1, z, "snow[layers=" + (1 + h % 3) + "]"); else if (top.equals("podzol") && h == 0) c.add(x, g + 1, z, "brown_mushroom");
            }
            for (int y = Math.max(low - 1, Canvas.LOW); y < g; y++) if (c.get(x, y, z).isEmpty()) c.set(x, y, z, wild && g - low > 1 ? (y + x / 3) % 5 == 0 ? "andesite" : stone : steep || !wild ? Masonry.stone(x, y, z, 0) : "dirt");
        }
    }

    /** Checks without a world: nothing overlaps, and every door can be reached from the fire in Refuge Court. */
    @Override public String check() { return test("Serevan", p(8, -14), "council", "court", "welcome", "voice", "bank", "guild", "watch", "maproom", "offices", "relief", "works", "clinic", "refuge", "school", "washhouse", "stores0", "stores1", "inspection", "kitchen", "bakery", "tailor", "books", "tavern", "fold", "greenhouse", "greengrocer", "wagons", "repair", "smithy", "wayhouse", "beacon", "shelter"); }
    public static void main(String[] a) { System.out.println(get().check()); }
}
