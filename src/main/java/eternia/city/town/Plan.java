package eternia.city.town;

import eternia.city.town.Canvas.Frame;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * What every drawn city has: a canvas, places with a door to the street, homes, and ways between them. A city adds its land,
 * its streets and its houses. Like {@link Canvas} it knows nothing of Minecraft.
 */
public abstract class Plan {
    public static final int MIN = -112, SIDE = 224, MAX = MIN + SIDE - 1;

    /** Somewhere to go: the street in front of it and a free spot inside. */
    public record Place(String id, int[] door, int[] in) {}
    public final Canvas c = new Canvas(MIN, SIDE);
    public final Map<String, Place> places = new LinkedHashMap<>();
    /** The homes, in the order they were built, by the names of their places. */
    public final List<String> homes = new ArrayList<>();
    public final List<int[]> fields = new ArrayList<>(), posts = new ArrayList<>(), greens = new ArrayList<>();
    /** What does not fit: two buildings on one spot, a door without a street. Empty in a sound plan. */
    public final List<String> faults = new ArrayList<>();
    protected final String[] taken = new String[SIDE * SIDE];
    /** Which place each spot under a roof belongs to. */
    private final String[] rooms = new String[SIDE * SIDE];

    /** Open water, where nobody walks unless there is a bridge or a pier. */
    public abstract boolean wet(int x, int z);
    /** Everyone's way through the city, without a world; throws with what is wrong. */
    public abstract String check();
    /** The height of the ground where the city meets the country; the land outside slopes to it. */
    public int edge(int x, int z) { return 0; }
    /** Where a river leaves the city, at the northern and at the southern edge; empty without one. */
    public int[] mouths() { return new int[0]; }
    /** Makes this spot a street, in the city's own paving. */
    protected abstract void pave(int x, int z, int kind);

    // ---- putting buildings down ----

    protected Frame lot(String what, int x0, int z0, int face, int w, int d) {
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
    protected void place(String id, Frame f, int door, int inA, int inB) {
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
    protected String taken(int x, int z) { return c.in(x, z) ? taken[(z - MIN) * SIDE + x - MIN] : null; }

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

    /** Checks without a world: nothing overlaps, and every door can be reached from the middle of the city. */
    protected String test(String name, int[] middle, String... rooms) {
        var faults = new ArrayList<>(this.faults); var free = List.of(rooms);
        for (var q : places.values()) if (way(middle[0], middle[1], q.door[0], q.door[1]).isEmpty()) faults.add("no way from the middle to " + q.id);
        for (var q : places.values()) if (q.id.startsWith("home") || free.contains(q.id)) { int g = c.ground(q.in[0], q.in[1]); if (!c.free(q.in[0], g + 2, q.in[1]) && !c.get(q.in[0], g + 2, q.in[1]).contains("carpet")) faults.add("someone stands in the furniture of " + q.id); }
        if (!faults.isEmpty()) throw new AssertionError(String.join("\n", faults));
        return name + " OK: " + places.size() + " places, " + homes.size() + " homes, " + c.palette().size() + " kinds of block, " + c.signs.size() + " signs";
    }
}
