package eternia.city.town;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * A city drawn in memory before a single block is placed: every block is a name such as "e:river_brick" (e: is eternia:)
 * or "oak_door[half=upper]". It knows nothing of Minecraft, so a layout can be checked and looked at without the game,
 * and the same drawing can be placed again after a restart. Height 0 is the street; people stand on height 1.
 */
public final class Canvas {
    /** N, E, S, W. */
    public static final String[] SIDE = {"north", "east", "south", "west"};
    public static final int[] DX = {0, 1, 0, -1}, DZ = {-1, 0, 1, 0};
    public static final int LOW = -10, HIGH = 53;
    /** Nothing was said about this cell: air above the ground, earth below. */
    public static final int NOTHING = 0, AIR = 1;

    public final int min, side;
    private final short[] cells;
    private final byte[] ground;
    /** 1 where people walk from place to place. */
    private final byte[] street;
    private final List<String> palette = new ArrayList<>(List.of("", "air"));
    private final Map<String, Short> known = new HashMap<>();

    /** Words on a sign. */
    public record Sign(int x, int y, int z, List<String> lines) {}
    public final List<Sign> signs = new ArrayList<>();

    public Canvas(int min, int side) {
        this.min = min; this.side = side;
        cells = new short[side * side * (HIGH - LOW + 1)]; ground = new byte[side * side]; street = new byte[side * side];
        known.put("", (short) 0); known.put("air", (short) 1);
    }
    public boolean in(int x, int z) { return x >= min && z >= min && x < min + side && z < min + side; }
    private int at(int x, int z) { return (z - min) * side + x - min; }
    private int cell(int x, int y, int z) { return at(x, z) * (HIGH - LOW + 1) + y - LOW; }

    public void set(int x, int y, int z, String block) {
        if (!in(x, z) || y < LOW || y > HIGH) return;
        cells[cell(x, y, z)] = known.computeIfAbsent(block, b -> { palette.add(b); return (short) (palette.size() - 1); });
    }
    /** Only where nothing stands yet. */
    public boolean add(int x, int y, int z, String block) { if (!in(x, z) || !free(x, y, z)) return false; set(x, y, z, block); return true; }
    public boolean free(int x, int y, int z) { int c = code(x, y, z); return c == NOTHING || c == AIR; }
    public int code(int x, int y, int z) { return !in(x, z) || y < LOW || y > HIGH ? NOTHING : cells[cell(x, y, z)]; }
    public String get(int x, int y, int z) { return palette.get(code(x, y, z)); }
    public List<String> palette() { return palette; }

    public int ground(int x, int z) { return in(x, z) ? ground[at(x, z)] : 0; }
    public void ground(int x, int z, int h) { if (in(x, z)) ground[at(x, z)] = (byte) h; }
    public boolean street(int x, int z) { return in(x, z) && street[at(x, z)] == 1; }
    public void street(int x, int z, boolean is) { if (in(x, z)) street[at(x, z)] = (byte) (is ? 1 : 0); }

    /** A number below {@code n} that is always the same for the same place. */
    public static int hash(int x, int z, int n) { int h = x * 73856093 ^ z * 19349663; h ^= h >>> 13; h *= 0x5bd1e995; h ^= h >>> 15; return Math.floorMod(h, n); }

    /** A building's own corner and directions: a runs along its front from left to right, b into the building, h up from the ground it stands on. */
    public static final class Frame {
        public final Canvas c; final int ox, oz; public final int base, face, w, d, x0, z0;
        /** @param face where the front looks: 0 north, 1 east, 2 south, 3 west. The building covers w along the front and d behind it, from the corner x0, z0. */
        public Frame(Canvas c, int x0, int z0, int face, int w, int d) {
            this.c = c; this.face = face; this.w = w; this.d = d; this.x0 = x0; this.z0 = z0;
            int sx = face % 2 == 0 ? w : d, sz = face % 2 == 0 ? d : w;
            ox = face == 1 || face == 2 ? x0 + sx - 1 : x0;
            oz = face == 2 || face == 3 ? z0 + sz - 1 : z0;
            base = c.ground(x0 + sx / 2, z0 + sz / 2);
        }
        public int x(int a, int b) { return ox + DX[side('R')] * a + DX[side('B')] * b; }
        public int z(int a, int b) { return oz + DZ[side('R')] * a + DZ[side('B')] * b; }
        /** F front, B back, L and R along it, as a number for {@link Canvas#SIDE}. */
        public int side(char way) { return Math.floorMod(face + switch (way) { case 'F' -> 0; case 'R' -> 1; case 'B' -> 2; default -> 3; }, 4); }
        public void put(int a, int h, int b, String block) { c.set(x(a, b), base + h, z(a, b), block); }
        public void add(int a, int h, int b, String block) { c.add(x(a, b), base + h, z(a, b), block); }
        /** A block that looks one way. */
        public void put(int a, int h, int b, String block, char way) { put(a, h, b, block + "[facing=" + SIDE[side(way)] + "]"); }
        /** With its direction only if the block has one. */
        public void put(int a, int h, int b, String block, char way, boolean turns) { if (turns) put(a, h, b, block, way); else put(a, h, b, block); }
        public void add(int a, int h, int b, String block, char way) { add(a, h, b, block + "[facing=" + SIDE[side(way)] + "]"); }
        public boolean free(int a, int h, int b) { return c.free(x(a, b), base + h, z(a, b)); }
        /** Beams: 'R' along the front, 'B' into the building. */
        public void beam(int a, int h, int b, String log, char way) { put(a, h, b, log + "[axis=" + (side(way) % 2 == 0 ? "z" : "x") + "]"); }
        public void fill(int a0, int h0, int b0, int a1, int h1, int b1, String block) { for (int a = a0; a <= a1; a++) for (int b = b0; b <= b1; b++) for (int h = h0; h <= h1; h++) put(a, h, b, block); }
        public void door(int a, int b, int h, String wood, boolean right) {
            String s = "[facing=" + SIDE[side('B')] + ",hinge=" + (right ? "right" : "left") + ",half=";
            put(a, h, b, wood + "_door" + s + "lower]"); put(a, h + 1, b, wood + "_door" + s + "upper]");
        }
        /** The pillow lies towards {@code way}. */
        public void bed(int a, int h, int b, String colour, char way) {
            int s = side(way); String t = "_bed[facing=" + SIDE[s] + ",part=";
            put(a, h, b, colour + t + "foot]"); c.set(x(a, b) + DX[s], base + h, z(a, b) + DZ[s], colour + t + "head]");
        }
        public void sign(int a, int h, int b, char way, String... lines) { put(a, h, b, "spruce_wall_sign", way); c.signs.add(new Sign(x(a, b), base + h, z(a, b), List.of(lines))); }
        public int hash(int a, int b, int n) { return Canvas.hash(x(a, b), z(a, b), n); }
    }
}
