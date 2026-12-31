package eternia.city.town;

import eternia.city.town.Canvas.Frame;
import java.util.ArrayList;
import java.util.List;

/**
 * A city that grew instead of being laid out: its ways bend, and a house says only roughly where it wants to stand. {@link #near}
 * finds the closest spot where its front looks at a street, levels it, and turns the house to that street. Harth and Serevan use it.
 */
public abstract class Lanes extends Plan {
    /** Ground that was made even for a house and its yard. */
    protected final boolean[] flat = new boolean[SIDE * SIDE];
    protected static int i(int x, int z) { return (z - MIN) * SIDE + x - MIN; }
    protected static int[] p(int... at) { return at; }
    /** Whether a house may stand on this spot at all, by its index. */
    protected boolean spare(int k) { return true; }
    /** How uneven the land under a house may be before it is levelled. */
    protected int slope() { return 4; }
    /** The wood of signs that stand in the open. */
    protected String board() { return "birch"; }

    /** Points along a curve through all of these, half a block apart. */
    protected static List<double[]> curve(int[]... at) {
        var out = new ArrayList<double[]>();
        for (int k = 0; k < at.length - 1; k++) {
            int[] a = at[Math.max(0, k - 1)], b = at[k], d = at[k + 1], e = at[Math.min(at.length - 1, k + 2)]; int n = (int) Math.ceil(Math.hypot(d[0] - b[0], d[1] - b[1]) * 2.2);
            for (int i = 0; i < n; i++) { double t = i / (double) n, u = t * t, v = u * t; double[] q = new double[b.length]; for (int j = 0; j < q.length; j++) q[j] = .5 * (2 * b[j] + (d[j] - a[j]) * t + (2 * a[j] - 5 * b[j] + 4 * d[j] - e[j]) * u + (3 * b[j] - a[j] - 3 * d[j] + e[j]) * v); out.add(q); }
        }
        return out;
    }

    /** Whether a house fits here with its front to a street; the height of that street, or -99. */
    protected int fits(int x0, int z0, int face, int w, int d, int from, int to) {
        int sx = face % 2 == 0 ? w : d, sz = face % 2 == 0 ? d : w, low = 99, high = -99;
        if (x0 < MIN + 5 || z0 < MIN + 5 || x0 + sx > MAX - 4 || z0 + sz > MAX - 4) return -99;
        for (int x = x0 - 2; x < x0 + sx + 2; x++) for (int z = z0 - 2; z < z0 + sz + 2; z++) { int k = i(x, z); if (c.street(x, z) || taken[k] != null || !spare(k) || flat[k]) return -99; low = Math.min(low, c.ground(x, z)); high = Math.max(high, c.ground(x, z)); }
        if (high - low > slope()) return -99;
        var f = new Frame(c, x0, z0, face, w, d); int m = w / 2;
        for (int b = -1; b >= -to; b--) {
            boolean street = c.street(f.x(m, b), f.z(m, b)); if (street) return -b >= from && c.street(f.x(m - 1, b - 1), f.z(m - 1, b - 1)) && c.street(f.x(m + 1, b - 1), f.z(m + 1, b - 1)) ? c.ground(f.x(m, b), f.z(m, b)) : -99;
            for (int a = -1; a <= w; a++) { int x = f.x(a, b), z = f.z(a, b); if (!c.in(x, z) || taken[i(x, z)] != null || flat[i(x, z)] || wet(x, z)) return -99; }
        }
        return -99;
    }
    /** The nearest spot to x, z where a house of this size can look at a street; levels it. */
    protected Frame near(String id, int x, int z, int w, int d) { var f = near(id, x, z, w, d, 40, 4, 8); if (f == null) { faults.add("no room for " + id); f = new Frame(new Canvas(MIN, SIDE), 0, 0, 0, w, d); } return f; }
    protected Frame near(String id, int x, int z, int w, int d, int reach, int from, int to) {
        for (int r = 0; r <= reach; r++) for (int dx = -r; dx <= r; dx++) for (int dz = -r; dz <= r; dz += Math.abs(dx) == r ? 1 : 2 * r) for (int k = 0; k < 4; k++) {
            int face = (k + Canvas.hash(x, z, 4)) % 4, x0 = x + dx - (face % 2 == 0 ? w : d) / 2, z0 = z + dz - (face % 2 == 0 ? d : w) / 2, g = fits(x0, z0, face, w, d, from, to); if (g == -99) continue;
            var f = new Frame(c, x0, z0, face, w, d);
            for (int a = -1; a <= w; a++) for (int b = -to; b <= d; b++) { int px = f.x(a, b), pz = f.z(a, b); if (b < 0 && front(f, w / 2, b)) continue; if (c.in(px, pz) && !c.street(px, pz) && !wet(px, pz) && taken[i(px, pz)] == null && !flat[i(px, pz)]) { c.ground(px, pz, g); flat[i(px, pz)] = true; } }
            return lot(id, x0, z0, face, w, d);
        }
        return null;
    }
    /** Whether this row lies on or behind the street in front of a house. */
    protected boolean front(Frame f, int m, int b) { for (int k = -1; k >= b; k--) if (c.street(f.x(m, k), f.z(m, k))) return true; return false; }
    protected void done(String id, Frame f, int a, int b) { if (f.c == c) place(id, f, f.w / 2, a, b); }
    protected void sign(int x, int z, int turn, String... lines) { int y = c.ground(x, z) + 1; c.set(x, y, z, board() + "_sign[rotation=" + turn + "]"); c.signs.add(new Canvas.Sign(x, y, z, List.of(lines))); c.street(x, z, false); }
    protected void stand(int x, int z, String block) { if (!c.in(x, z)) return; c.set(x, c.ground(x, z) + 1, z, block); c.street(x, z, false); }
    /** Goods along the back wall and the sides, with the middle left free. */
    protected static void goods(Frame f, int n, String... what) {
        for (int a = 1; a < f.w - 1; a++) for (int b = 2; b < f.d - 1; b++) {
            boolean back = b >= f.d - 3, side = a <= 2 || a >= f.w - 3; if (!back && !side || (a + b + n) % 5 == 0 || !f.free(a, 2, b)) continue; int k = f.hash(a * 3 + n, b * 5, what.length + 2); if (k >= what.length) continue;
            f.put(a, 2, b, what[k], a <= 2 && !back ? 'R' : a >= f.w - 3 && !back ? 'L' : 'F', turns(what[k])); if (f.hash(a, b + n, 3) == 0 && !turns(what[k])) f.put(a, 3, b, what[(k + 1) % what.length], 'F', turns(what[(k + 1) % what.length]));
        }
    }
    protected static boolean turns(String s) { return !s.contains("[") && !List.of("e:gathered_stone", "stone_bricks", "e:mended_pass_stone", "e:ceramic_plate_stack", "e:cargo_crate", "e:salt_barrel", "e:apple_crate", "e:garden_crate", "e:bread_crate", "e:mushroom_crate", "e:wheel_stack", "e:clay_amphora", "e:open_grain_sack", "e:folded_linen", "e:harbour_rope_coil", "hay_block", "melon", "pumpkin").contains(s); }
    protected static void counter(Frame f, int a0, int a1, int b) { for (int a = a0; a <= a1; a++) f.put(a, 2, b, "e:cedar_counter", 'F'); }
    protected static void ladder(Frame f, int a, int b, int to, char way) { for (int h = 2; h <= to; h++) f.put(a, h, b, "ladder", way); }


    protected boolean open(int x, int z) { return c.in(x, z) && !c.street(x, z) && taken(x, z) == null && !wet(x, z) && c.free(x, c.ground(x, z) + 1, z) && c.get(x, c.ground(x, z), z).isEmpty(); }

    /** The street nearest to this spot. */
    protected int[] at(int x, int z) { for (int r = 0; r < 40; r++) for (int dx = -r; dx <= r; dx++) for (int dz = -r; dz <= r; dz++) if (Math.max(Math.abs(dx), Math.abs(dz)) == r && c.street(x + dx, z + dz) && c.free(x + dx, c.ground(x + dx, z + dz) + 1, z + dz)) return p(x + dx, z + dz); return p(0, 5); }

    protected static int side(int x, int z) { return Math.abs(x) >= Math.abs(z) ? x > 0 ? 1 : 3 : z > 0 ? 2 : 0; }
}
