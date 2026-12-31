package eternia.settle;

import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BedPart;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.DoorHingeSide;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.level.block.state.properties.Half;
import net.minecraft.world.level.block.state.properties.SlabType;

/**
 * A drawing board for buildings. The front looks south (+z), y 0 is the ground a floor replaces, and x and z may be
 * negative for what sticks out. Everything is drawn in the wood and stone of the land, a {@link Palette}.
 */
final class Draft {
    /** What people build from in this land. {@code stones} and {@code plasters} are mixed, so that no wall is one flat colour. */
    record Palette(String wood, String log, String roof, String edge, String[] plasters, String[] stones, String stone, String cloth) {
        static final Map<String, Palette> ALL = new LinkedHashMap<>();
        static {
            String[] grey = {"cobblestone", "cobblestone", "stone_bricks", "andesite", "mossy_cobblestone"}, dark = {"cobbled_deepslate", "cobbled_deepslate", "deepslate_bricks", "tuff", "cobblestone"}, sand = {"sandstone", "cut_sandstone", "smooth_sandstone", "sandstone"};
            ALL.put("meadow", new Palette("oak", "oak_log", "spruce", "dark_oak", new String[] {"white_terracotta", "white_terracotta", "calcite", "mushroom_stem"}, grey, "cobblestone", "red"));
            ALL.put("birch", new Palette("birch", "birch_log", "dark_oak", "spruce", new String[] {"smooth_sandstone", "sandstone", "birch_planks"}, grey, "stone_brick", "green"));
            ALL.put("cold", new Palette("spruce", "spruce_log", "deepslate_tile", "spruce", new String[] {"spruce_planks", "stripped_spruce_wood", "spruce_planks"}, dark, "cobbled_deepslate", "blue"));
            ALL.put("dry", new Palette("acacia", "stripped_acacia_log", "mud_brick", "acacia", new String[] {"smooth_sandstone", "sandstone", "white_terracotta", "smooth_sandstone"}, sand, "sandstone", "orange"));
            ALL.put("dark", new Palette("dark_oak", "dark_oak_log", "mangrove", "dark_oak", new String[] {"mud_bricks", "packed_mud", "mud_bricks", "light_gray_terracotta"}, grey, "mossy_cobblestone", "purple"));
            ALL.put("jungle", new Palette("jungle", "jungle_log", "bamboo", "jungle", new String[] {"jungle_planks", "stripped_jungle_wood", "white_terracotta"}, grey, "mossy_cobblestone", "lime"));
        }
        static Palette of(String id) { return ALL.getOrDefault(id, ALL.get("meadow")); }
    }
    final Palette p;
    final Map<BlockPos, BlockState> cells = new HashMap<>();
    /** Where its people stand to work. */
    BlockPos work = new BlockPos(0, 1, 0);
    Draft(Palette p) { this.p = p; }

    // ---- blocks ----

    static BlockState b(String id) {
        var key = id.contains(":") ? Identifier.parse(id) : Identifier.withDefaultNamespace(id);
        if (!BuiltInRegistries.BLOCK.containsKey(key)) throw new IllegalArgumentException("no block " + id);
        return BuiltInRegistries.BLOCK.getValue(key).defaultBlockState();
    }
    static int grain(int x, int y, int z) { int h = x * 73428767 ^ y * 912931 ^ z * 42317861; h ^= h >>> 13; h *= 0x5bd1e995; return (h ^ h >>> 15) & 0x7fffffff; }
    private static BlockState mix(String[] of, int x, int y, int z) { return b(of[grain(x, y, z) % of.length]); }
    BlockState stone(int x, int y, int z) { return mix(p.stones, x, y, z); }
    BlockState plaster(int x, int y, int z) { return mix(p.plasters, x, y, z); }
    BlockState plank() { return b(p.wood + "_planks"); }
    BlockState log(Direction.Axis a) { return b(p.log).setValue(BlockStateProperties.AXIS, a); }
    BlockState beam(Direction.Axis a) { return b((p.log.startsWith("stripped_") ? "" : "stripped_") + p.log).setValue(BlockStateProperties.AXIS, a); }
    BlockState fence() { return b(p.wood + "_fence"); }
    BlockState wall() { return b(p.stone + "_wall"); }
    BlockState wool() { return b(p.cloth + "_wool"); }
    BlockState stair(String kind, Direction up, boolean down) { return b(kind + "_stairs").setValue(BlockStateProperties.HORIZONTAL_FACING, up).setValue(BlockStateProperties.HALF, down ? Half.TOP : Half.BOTTOM); }
    BlockState slab(String kind, boolean top) { return b(kind + "_slab").setValue(BlockStateProperties.SLAB_TYPE, top ? SlabType.TOP : SlabType.BOTTOM); }
    static BlockState face(String id, Direction d) { return b(id).setValue(BlockStateProperties.HORIZONTAL_FACING, d); }
    static BlockState hung(String id) { return b(id).setValue(BlockStateProperties.HANGING, true); }
    /** A shutter or a flap that lies against the wall behind it. */
    BlockState shutter(Direction out) { return b(p.edge + "_trapdoor").setValue(BlockStateProperties.HORIZONTAL_FACING, out).setValue(BlockStateProperties.OPEN, true); }

    // ---- shapes ----

    void set(int x, int y, int z, BlockState s) { cells.put(new BlockPos(x, y, z), s); }
    void set(int x, int y, int z, String id) { set(x, y, z, b(id)); }
    BlockState at(int x, int y, int z) { return cells.get(new BlockPos(x, y, z)); }
    void box(int x0, int y0, int z0, int x1, int y1, int z1, BlockState s) { for (int y = y0; y <= y1; y++) for (int z = z0; z <= z1; z++) for (int x = x0; x <= x1; x++) set(x, y, z, s); }
    void clear(int x0, int y0, int z0, int x1, int y1, int z1) { box(x0, y0, z0, x1, y1, z1, Blocks.AIR.defaultBlockState()); }
    void floor(int x0, int z0, int x1, int z1, boolean planks) {
        for (int z = z0; z <= z1; z++) for (int x = x0; x <= x1; x++) set(x, 0, z, planks && x > x0 && x < x1 && z > z0 && z < z1 ? plank() : stone(x, 0, z));
    }
    /** Four timber-framed walls: a stone foot, posts every four blocks, plaster between them and a beam on top. */
    void walls(int x0, int z0, int x1, int z1, int y0, int h, boolean foot) {
        clear(x0 + 1, y0, z0 + 1, x1 - 1, y0 + h - 1, z1 - 1);
        for (int y = y0; y < y0 + h; y++) for (int z = z0; z <= z1; z++) for (int x = x0; x <= x1; x++) {
            boolean ex = x == x0 || x == x1, ez = z == z0 || z == z1;
            if (!ex && !ez) continue;
            boolean post = ex && ez || ez && !ex && (x - x0) % 4 == 0 && x1 - x > 1 || ex && !ez && (z - z0) % 4 == 0 && z1 - z > 1;
            set(x, y, z, ex && ez ? log(Direction.Axis.Y) : y == y0 + h - 1 ? beam(ez ? Direction.Axis.X : Direction.Axis.Z) : post ? beam(Direction.Axis.Y) : foot && y == y0 ? stone(x, y, z) : plaster(x, y, z));
        }
    }
    /** Stone braces at the foot of each corner, one block out: the wall casts a shadow. */
    void braces(int x0, int z0, int x1, int z1) {
        for (int x : new int[] {x0, x1}) { set(x, 1, z0 - 1, stair(p.stone, Direction.SOUTH, false)); set(x, 1, z1 + 1, stair(p.stone, Direction.NORTH, false)); }
    }
    /** A roof whose ridge runs along x, one block over the walls all round. {@code y} is the height of its lowest row. */
    void gable(int x0, int z0, int x1, int z1, int y, boolean closed) {
        for (int k = 0; ; k++) {
            int a = z0 - 1 + k, c = z1 + 1 - k, at = y + k;
            if (a > c) break;
            for (int x = x0 - 1; x <= x1 + 1; x++) {
                String kind = x == x0 - 1 || x == x1 + 1 || k == 0 ? p.edge : p.roof;
                if (a == c) { set(x, at, a, slab(kind, false)); continue; }
                set(x, at, a, stair(kind, Direction.SOUTH, false)); set(x, at, c, stair(kind, Direction.NORTH, false));
                if (a + 1 == c) continue;
                // The end rows show their underside, which gives the gable a second line.
                if ((x == x0 - 1 || x == x1 + 1) && k > 0) { set(x, at - 1, a, stair(kind, Direction.NORTH, true)); set(x, at - 1, c, stair(kind, Direction.SOUTH, true)); }
            }
            if (k > 0 && closed) for (int z = a + 1; z < c; z++) for (int x = x0; x <= x1; x++) if (x == x0 || x == x1) set(x, at, z, z == (z0 + z1) / 2 && k == 1 ? b("glass_pane") : plank()); else if (at(x, at, z) == null) set(x, at, z, Blocks.AIR.defaultBlockState());
            if (k > 0 && !closed) for (int z = a + 1; z < c; z++) for (int x = x0; x <= x1; x++) if (at(x, at, z) == null) set(x, at, z, Blocks.AIR.defaultBlockState());
        }
    }
    /** A window with shutters on the outside and a box of flowers below. */
    void window(int x, int y, int z, Direction out) {
        set(x, y, z, "glass_pane");
        var side = out.getClockWise();
        for (int i : new int[] {-1, 1}) { int sx = x + out.getStepX() + side.getStepX() * i, sz = z + out.getStepZ() + side.getStepZ() * i; if (at(sx, y, sz) == null) set(sx, y, sz, shutter(out)); }
        int fx = x + out.getStepX(), fz = z + out.getStepZ();
        if (y > 1 && at(fx, y - 1, fz) == null) { set(fx, y - 1, fz, b(p.edge + "_trapdoor").setValue(BlockStateProperties.HALF, Half.TOP).setValue(BlockStateProperties.HORIZONTAL_FACING, out)); if (at(fx, y, fz) == null) set(fx, y, fz, new String[] {"potted_poppy", "potted_dandelion", "potted_cornflower", "potted_fern", "potted_red_tulip"}[grain(x, y, z) % 5]); }
    }
    void door(int x, int z, Direction out) {
        var d = b(p.edge + "_door").setValue(BlockStateProperties.HORIZONTAL_FACING, out.getOpposite()).setValue(BlockStateProperties.DOOR_HINGE, DoorHingeSide.LEFT);
        set(x, 1, z, d.setValue(BlockStateProperties.DOUBLE_BLOCK_HALF, DoubleBlockHalf.LOWER)); set(x, 2, z, d.setValue(BlockStateProperties.DOUBLE_BLOCK_HALF, DoubleBlockHalf.UPPER));
        set(x, 0, z, stone(x, 0, z));
    }
    /** A little window in the front slope of a roof whose lowest row is at {@code y} over the wall at {@code z}. */
    void dormer(int x, int z, int y) {
        int f = z, h = y + 1;   // one row up the slope
        for (int i : new int[] {-1, 1}) for (int k = 0; k <= 1; k++) { set(x + i, h + k, f + 1, k == 0 ? plank() : beam(Direction.Axis.Y)); set(x + i, h + k, f, plank()); }
        set(x, h, f + 1, plank()); set(x, h + 1, f + 1, "glass_pane"); set(x, h + 1, f, Blocks.AIR.defaultBlockState()); set(x, h, f, Blocks.AIR.defaultBlockState());
        for (int zz = f - 2; zz <= f + 2; zz++) { String kind = zz == f + 2 ? p.edge : p.roof; if (zz < f - 1 && solid(at(x, h + 3, zz))) continue; set(x - 1, h + 2, zz, stair(kind, Direction.EAST, false)); set(x + 1, h + 2, zz, stair(kind, Direction.WEST, false)); set(x, h + 2, zz, zz > f ? plank() : at(x, h + 2, zz) == null ? Blocks.AIR.defaultBlockState() : at(x, h + 2, zz)); set(x, h + 3, zz, slab(kind, false)); }
    }
    /** A small roof on two posts over the door, with a light under it. The front wall is at {@code z}. */
    void porch(int x, int z, int y) {
        for (int i : new int[] {-1, 0, 1}) { set(x + i, 0, z + 1, stone(x + i, 0, z + 1)); set(x + i, 0, z + 2, stone(x + i, 0, z + 2)); set(x + i, y, z + 1, slab(p.roof, true)); set(x + i, y, z + 2, slab(p.edge, false)); }
        for (int i : new int[] {-1, 1}) for (int h = 1; h < y; h++) set(x + i, h, z + 2, fence());
        set(x, y - 1, z + 2, Blocks.AIR.defaultBlockState()); set(x, y - 1, z + 1, hung("lantern"));
    }
    void bed(int x, int y, int z, Direction head, String kind) {
        var s = face(kind, head);
        set(x, y, z, s.setValue(BlockStateProperties.BED_PART, BedPart.FOOT)); set(x + head.getStepX(), y, z + head.getStepZ(), s.setValue(BlockStateProperties.BED_PART, BedPart.HEAD));
    }
    /** A hearth in the wall with a smoking chimney outside. {@code out} is where the outside is. */
    void chimney(int x, int z, Direction out, int top) {
        set(x, 1, z, face("furnace", out.getOpposite()));
        int cx = x + out.getStepX(), cz = z + out.getStepZ();
        for (int y = 0; y <= top; y++) set(cx, y, cz, y == top ? b("brick_wall") : y < 2 ? stone(cx, y, cz) : b("bricks"));
        set(cx, top + 1, cz, b("campfire"));
        var side = out.getClockWise();
        for (int i : new int[] {-1, 1}) set(cx + side.getStepX() * i, 1, cz + side.getStepZ() * i, stair(p.stone, i < 0 ? side : side.getOpposite(), false));
    }
    void table(int x, int y, int z) { set(x, y, z, fence()); set(x, y + 1, z, p.cloth + "_carpet"); }
    void seat(int x, int y, int z, Direction back) { set(x, y, z, stair(p.wood, back, false)); }
    void barrel(int x, int y, int z, Direction d) { set(x, y, z, b("barrel").setValue(BlockStateProperties.FACING, d)); }
    static boolean solid(BlockState s) { return s != null && !s.isAir(); }
    Block of(int x, int y, int z) { var s = at(x, y, z); return s == null ? Blocks.AIR : s.getBlock(); }
}
