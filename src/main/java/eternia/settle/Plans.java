package eternia.settle;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.BedBlock;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.LanternBlock;
import net.minecraft.world.level.block.TrapDoorBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;

/** Every building a settlement can raise, drawn block by block with a {@link Draft} in the materials of its land. What they are for is in settlements.json. */
final class Plans {
    private Plans() {}
    /** One block of a building, seen from its middle at the front. */
    record Cell(BlockPos at, BlockState state) {}
    /** A drawn building: its cells in the order they go up, and the box around them. */
    record Plan(String id, List<Cell> cells, BlockPos low, BlockPos high, BlockPos work, Map<Stuff, Integer> cost, List<BlockPos> beds) {
        int wide() { return high.getX() - low.getX() + 1; }
        int deep() { return high.getZ() - low.getZ() + 1; }
    }
    private static final Map<String, Consumer<Draft>> DRAWN = new LinkedHashMap<>();
    private static final Map<String, Plan> DONE = new HashMap<>();

    static synchronized Plan get(String id, String land) {
        return DONE.computeIfAbsent(id + "/" + land, k -> {
            var draw = DRAWN.get(id); if (draw == null) throw new IllegalArgumentException("no plan " + id);
            var d = new Draft(Draft.Palette.of(land)); draw.accept(d);
            return finish(id, d.cells, d.work);
        });
    }
    static boolean has(String id) { return DRAWN.containsKey(id); }
    static java.util.Set<String> ids() { return DRAWN.keySet(); }

    /** Puts the cells in building order: free the space, then from the ground up, and last what hangs on something. */
    static Plan finish(String id, Map<BlockPos, BlockState> cells, BlockPos work) {
        var out = new ArrayList<Cell>(); var cost = new EnumMap<Stuff, Integer>(Stuff.class); var beds = new ArrayList<BlockPos>();
        BlockPos low = null, high = null;
        for (var p : cells.keySet()) { low = low == null ? p : BlockPos.min(low, p); high = high == null ? p : BlockPos.max(high, p); }
        // From here on 0, 0, 0 is the ground at the middle of the front.
        var shift = low == null ? BlockPos.ZERO : new BlockPos(-Math.floorDiv(low.getX() + high.getX(), 2), 0, -high.getZ()); low = high = null;
        for (var e : cells.entrySet()) {
            var at = e.getKey().offset(shift); var s = e.getValue();
            low = low == null ? at : BlockPos.min(low, at); high = high == null ? at : BlockPos.max(high, at);
            out.add(new Cell(at, s));
            var stuff = s.isAir() || Stuff.second(s) ? null : Stuff.of(s);
            if (stuff != null) cost.merge(stuff, id.startsWith("own") ? Stuff.cost(s) : 1, Integer::sum);
            if (s.getBlock() instanceof BedBlock && Stuff.second(s)) beds.add(at);
        }
        out.sort(Comparator.<Cell>comparingInt(c -> turn(c.state)).thenComparingInt(c -> c.state.isAir() ? -c.at.getY() : c.at.getY()).thenComparingInt(c -> c.at.getZ()).thenComparingInt(c -> (c.at.getZ() & 1) == 0 ? c.at.getX() : -c.at.getX()));
        beds.sort(Comparator.<BlockPos>comparingInt(BlockPos::getY).thenComparingInt(BlockPos::getX).thenComparingInt(BlockPos::getZ));
        return new Plan(id, List.copyOf(out), low == null ? BlockPos.ZERO : low, high == null ? BlockPos.ZERO : high, work.offset(shift), cost, beds);
    }
    /** 0 frees the space, 1 stands by itself, 2 needs something beside, above or below it, 3 is the second half of something. */
    static int turn(BlockState s) {
        if (s.isAir()) return 0;
        if (Stuff.second(s)) return 3;
        var b = s.getBlock(); String id = net.minecraft.core.registries.BuiltInRegistries.BLOCK.getKey(b).getPath();
        return b instanceof BedBlock || b instanceof DoorBlock || b instanceof LanternBlock || b instanceof TrapDoorBlock || b instanceof CropBlock || id.contains("torch") || id.contains("carpet") || id.contains("ladder") || id.contains("rail") && !id.contains("trail") || id.startsWith("potted") || id.contains("tulip") || id.contains("bush") || id.contains("water") || id.contains("campfire") || id.contains("sign") || id.contains("bell") ? 2 : 1;
    }

    private static final Direction N = Direction.NORTH, S = Direction.SOUTH, E = Direction.EAST, W = Direction.WEST;
    private static final Direction.Axis X = Direction.Axis.X, Y = Direction.Axis.Y, Z = Direction.Axis.Z;

    static {
        // Two beds under canvas.
        DRAWN.put("tent", d -> {
            for (int z = 0; z <= 4; z++) for (int x = 0; x <= 4; x++) d.set(x, 0, z, Draft.grain(x, 0, z) % 3 == 0 ? "coarse_dirt" : "dirt_path");
            d.clear(1, 1, 0, 3, 2, 4);
            String cloth = d.p.cloth(), pale = "white";
            for (int z = 0; z <= 3; z++) {
                String c = z % 2 == 0 ? pale : cloth;
                d.set(0, 1, z, d.stair(c + "_wool", E, false)); d.set(4, 1, z, d.stair(c + "_wool", W, false));
                d.set(1, 2, z, d.stair(c + "_wool", E, false)); d.set(3, 2, z, d.stair(c + "_wool", W, false));
                d.set(2, 3, z, d.slab(c + "_wool", false));
            }
            for (int x = 1; x <= 3; x++) d.set(x, 1, 0, pale + "_wool"); d.set(2, 2, 0, cloth + "_wool");
            d.bed(1, 1, 2, N, "brown_bed"); d.bed(3, 1, 2, N, "brown_bed");
            d.set(2, 1, 1, d.p.cloth() + "_carpet"); d.set(2, 2, 3, Draft.hung("lantern"));
            for (int x : new int[] {0, 4}) d.set(x, 1, 4, d.fence());
            d.barrel(5, 1, 1, Direction.UP); d.set(5, 0, 1, "coarse_dirt"); d.set(-1, 0, 2, "coarse_dirt"); d.set(-1, 1, 2, d.log(Z));
            d.work = new BlockPos(2, 1, 4);
        });
        DRAWN.put("cottage", d -> {
            d.floor(0, 0, 8, 6, true); d.walls(0, 0, 8, 6, 1, 4, true); d.braces(0, 0, 8, 6);
            d.gable(0, 0, 8, 6, 4, true); d.dormer(2, 6, 4);
            d.door(4, 6, S); d.window(2, 2, 6, S); d.window(6, 2, 6, S); d.window(2, 2, 0, N); d.window(6, 2, 0, N); d.window(0, 2, 3, W);
            d.porch(4, 6, 3); d.chimney(8, 4, E, 9);
            for (int x : new int[] {1, 3, 5, 7}) d.bed(x, 1, 2, N, d.p.cloth() + "_bed");
            d.barrel(2, 1, 1, Direction.UP); d.set(2, 2, 1, "potted_fern"); d.set(4, 1, 1, "bookshelf"); d.set(4, 2, 1, "lantern"); d.set(6, 1, 1, "chest");
            d.table(2, 1, 4); d.seat(1, 1, 4, W); d.seat(2, 1, 5, S); d.set(7, 1, 5, "crafting_table"); d.set(5, 1, 4, d.p.cloth() + "_carpet"); d.set(4, 1, 4, "white_carpet"); d.set(4, 4, 3, Draft.hung("lantern")); d.set(4, 5, 3, d.beam(X));
            for (int x = 1; x <= 7; x++) if (x != 4) d.set(x, 5, 3, d.beam(X));
            d.work = new BlockPos(4, 1, 3);
        });
        // Its upper floor stands out over the street.
        DRAWN.put("townhouse", d -> {
            d.floor(0, 0, 8, 6, true); d.walls(0, 0, 8, 6, 1, 3, true); d.braces(0, 0, 8, 6);
            for (int z = 0; z <= 7; z++) for (int x = 0; x <= 8; x++) d.set(x, 4, z, z == 7 ? d.beam(X) : x == 0 || x == 8 || z == 0 ? d.log(z == 0 ? X : Z) : d.plank());
            for (int x : new int[] {0, 2, 6, 8}) d.set(x, 3, 7, d.stair(d.p.wood(), N, true));
            d.walls(0, 0, 8, 7, 5, 3, false); d.gable(0, 0, 8, 7, 7, true); d.dormer(4, 7, 7);
            d.door(4, 6, S); d.set(4, 3, 7, Draft.hung("lantern")); d.set(4, 0, 7, d.stone(4, 0, 7)); d.window(2, 2, 6, S); d.window(6, 2, 6, S);
            for (int x : new int[] {2, 6}) { d.window(x, 6, 7, S); d.window(x, 6, 0, N); d.window(x, 2, 0, N); }
            d.window(0, 6, 3, W); d.set(4, 6, 7, "glass_pane"); d.chimney(8, 3, E, 12);
            for (int y = 1; y <= 4; y++) d.set(1, y, 1, Draft.face("ladder", S));
            d.bed(3, 1, 2, N, d.p.cloth() + "_bed"); d.bed(5, 1, 2, N, d.p.cloth() + "_bed");
            for (int x : new int[] {3, 5, 7}) d.bed(x, 5, 2, N, d.p.cloth() + "_bed"); d.bed(7, 5, 5, S, d.p.cloth() + "_bed");
            d.table(2, 1, 4); d.seat(1, 1, 4, W); d.seat(3, 1, 4, E); d.set(7, 1, 5, "crafting_table"); d.barrel(7, 1, 1, Direction.UP); d.set(4, 1, 1, "bookshelf"); d.set(4, 2, 1, "candle"); d.set(4, 1, 4, "white_carpet"); d.set(5, 1, 4, d.p.cloth() + "_carpet");
            d.set(1, 5, 5, "chest"); d.set(2, 5, 5, "bookshelf"); d.set(4, 5, 4, "white_carpet"); d.set(4, 3, 3, Draft.hung("lantern")); d.set(4, 7, 3, Draft.hung("lantern")); d.set(4, 8, 3, d.beam(X));
            d.work = new BlockPos(4, 1, 3);
        });
        // The heart of a camp: crates and barrels under a roof on posts, open to the front.
        DRAWN.put("store", d -> {
            d.floor(0, 0, 8, 5, false); d.clear(0, 1, 0, 8, 4, 5);
            for (int x : new int[] {0, 4, 8}) for (int z : new int[] {0, 5}) if (x != 4 || z == 0) for (int y = 1; y <= 4; y++) d.set(x, y, z, d.log(Y));
            for (int x = 1; x < 8; x++) { d.set(x, 1, 0, d.stone(x, 1, 0)); d.set(x, 2, 0, d.at(x, 2, 0) != null && Draft.solid(d.at(x, 2, 0)) ? d.log(Y) : d.plank()); d.set(x, 3, 0, d.plaster(x, 3, 0)); d.set(x, 4, 0, d.beam(X)); d.set(x, 4, 5, d.beam(X)); }
            for (int z = 1; z < 5; z++) for (int x : new int[] {0, 8}) { d.set(x, 1, z, d.stone(x, 1, z)); d.set(x, 2, z, d.fence()); d.set(x, 4, z, d.beam(Z)); }
            d.gable(0, 0, 8, 5, 4, true);
            for (int x : new int[] {1, 7}) d.set(x, 3, 5, d.stair(d.p.wood(), x == 1 ? W : E, true));
            d.barrel(1, 1, 1, S); d.barrel(2, 1, 1, S); d.barrel(1, 2, 1, S); d.barrel(1, 1, 2, E); d.set(3, 1, 1, "hay_block"); d.set(3, 2, 1, d.p.cloth() + "_carpet"); d.set(5, 1, 1, d.log(X)); d.set(6, 1, 1, d.log(X)); d.set(5, 2, 1, d.log(X)); d.set(7, 1, 1, "chest"); d.barrel(7, 1, 2, W); d.barrel(7, 2, 2, W);
            d.set(4, 1, 2, eternia.settle.Settle.STORE.get().defaultBlockState()); d.set(4, 4, 3, Draft.hung("lantern"));
            for (int x = 1; x < 8; x++) d.set(x, 5, 3, d.beam(X));
            // A fire with logs to sit on, out in front.
            for (int z = 7; z <= 9; z++) for (int x = 3; x <= 5; x++) d.set(x, 0, z, x == 4 && z == 8 ? d.stone(x, 0, z) : Draft.b("gravel"));
            d.set(4, 1, 8, "campfire"); d.seat(2, 1, 8, W); d.seat(6, 1, 8, E); d.set(2, 0, 8, "gravel"); d.set(6, 0, 8, "gravel"); d.set(4, 0, 6, "gravel");
            d.work = new BlockPos(4, 1, 4);
        });
        DRAWN.put("lodge", d -> {
            d.floor(0, 0, 9, 6, true); d.walls(0, 0, 5, 6, 1, 4, true); d.clear(6, 1, 0, 9, 4, 6);
            for (int z : new int[] {0, 6}) for (int y = 1; y <= 4; y++) d.set(9, y, z, d.log(Y));
            for (int x = 6; x < 9; x++) { d.set(x, 4, 0, d.beam(X)); d.set(x, 4, 6, d.beam(X)); }
            for (int z = 1; z < 6; z++) { d.set(9, 4, z, d.beam(Z)); d.set(6, 0, z, "coarse_dirt"); d.set(7, 0, z, "coarse_dirt"); d.set(8, 0, z, "coarse_dirt"); }
            d.gable(0, 0, 9, 6, 4, true); d.dormer(7, 6, 4);
            d.door(2, 6, S); d.window(4, 2, 6, S); d.window(2, 2, 0, N); d.window(0, 2, 3, W); d.set(2, 3, 7, d.slab(d.p.edge(), true)); d.set(2, 0, 7, d.stone(2, 0, 7));
            // The log pile at the back and the chopping block.
            for (int x = 6; x <= 8; x++) { d.set(x, 1, 1, d.log(Z)); d.set(x, 1, 2, d.log(Z)); if (x < 8) { d.set(x, 2, 1, d.log(Z)); d.set(x, 2, 2, d.log(Z)); } }
            d.set(7, 1, 5, d.beam(Y)); d.set(8, 1, 4, d.slab(d.p.wood(), false)); d.set(7, 4, 3, Draft.hung("lantern")); d.set(7, 5, 3, d.beam(X));
            d.set(1, 1, 1, "crafting_table"); d.barrel(4, 1, 1, S); d.set(1, 1, 5, "chest"); d.set(4, 1, 5, "fletching_table"); d.set(3, 1, 3, d.p.cloth() + "_carpet"); d.set(3, 4, 3, Draft.hung("lantern")); d.set(3, 5, 3, d.beam(X));
            d.set(11, 0, 3, "podzol"); d.set(11, 1, 3, d.log(Y)); d.set(11, 0, 5, "podzol"); d.set(11, 1, 5, "fern"); d.set(10, 0, 5, "podzol");
            d.work = new BlockPos(6, 1, 4);
        });
        DRAWN.put("quarry", d -> {
            for (int z = -1; z <= 7; z++) for (int x = 0; x <= 9; x++) d.set(x, 0, z, Draft.grain(x, 0, z) % 3 == 0 ? Draft.b("gravel") : d.stone(x, 0, z));
            d.clear(0, 1, 0, 9, 3, 7);
            for (int z = 0; z <= 4; z++) for (int x = 0; x <= 5; x++) if (x == 0 || x == 5 || z == 0) for (int y = 1; y <= 3; y++) d.set(x, y, z, y == 3 ? d.beam(z == 0 ? X : Z) : d.stone(x, y, z));
            for (int x : new int[] {0, 5}) for (int y = 1; y <= 3; y++) d.set(x, y, 4, d.log(Y)); for (int x = 1; x < 5; x++) d.set(x, 3, 4, d.beam(X));
            d.gable(0, 0, 5, 4, 3, true);
            d.set(1, 1, 1, "stonecutter"); d.set(2, 1, 1, "chiseled_stone_bricks"); d.set(4, 1, 1, "chest"); d.set(3, 1, 1, d.slab(d.p.stone(), false)); d.window(3, 2, 0, N); d.set(2, 3, 2, Draft.hung("lantern")); d.set(2, 4, 2, d.beam(X)); d.set(1, 4, 2, d.beam(X)); d.set(3, 4, 2, d.beam(X)); d.set(4, 4, 2, d.beam(X));
            // Blocks of stone, and the crane that lifts them.
            d.set(7, 1, 1, "stone_bricks"); d.set(8, 1, 1, "andesite"); d.set(8, 2, 1, d.slab(d.p.stone(), false)); d.set(7, 1, 0, d.stone(7, 1, 0)); d.set(8, 1, 0, d.stone(8, 1, 0)); d.set(7, 2, 0, d.stone(7, 2, 0)); d.set(9, 1, 2, d.stair(d.p.stone(), W, false));
            d.set(8, 1, 6, d.stone(8, 1, 6)); for (int y = 2; y <= 5; y++) d.set(8, y, 6, d.log(Y)); for (int z = 3; z <= 6; z++) d.set(8, 6, z, d.beam(Z)); d.set(8, 6, 7, d.stone(8, 6, 7)); d.set(8, 5, 5, d.stair(d.p.wood(), S, true)); d.set(8, 5, 3, "iron_chain"); d.set(8, 4, 3, "iron_chain"); d.set(8, 3, 3, "stone_bricks");
            d.set(1, 1, 6, d.wall()); d.set(1, 2, 6, "lantern"); d.work = new BlockPos(6, 1, 3);
        });
        DRAWN.put("farm", d -> {
            String[] crops = {"wheat", "carrots", "wheat", "potatoes", "beetroots"};
            for (int z = 0; z <= 8; z++) for (int x = 0; x <= 12; x++) {
                boolean edge = x == 0 || z == 0 || x == 12 || z == 8, path = x == 6;
                d.set(x, 1, z, Blocks.AIR.defaultBlockState()); d.set(x, 2, z, Blocks.AIR.defaultBlockState());
                if (edge) { d.set(x, 0, z, path ? Draft.b("dirt_path") : d.log(z == 0 || z == 8 ? X : Z)); if (!path || z == 0) d.set(x, 1, z, (x + z) % 4 == 0 ? d.wall() : d.fence()); }
                else if (path) d.set(x, 0, z, "dirt_path");
                else if (x == 3 || x == 9) { d.set(x, 0, z, "water"); if (z == 4) d.set(x, 1, z, d.slab(d.p.wood(), false)); }
                else {
                    d.set(x, 0, z, Draft.b("farmland").setValue(BlockStateProperties.MOISTURE, 7));
                    var s = Draft.b(crops[(z - 1) / 2 + (x > 6 ? 1 : 0)]); var c = (CropBlock) s.getBlock();
                    d.set(x, 1, z, c.getStateForAge(Math.min(c.getMaxAge(), Draft.grain(x, 1, z) % (c.getMaxAge() + 1))));
                }
            }
            // The scarecrow, a shed for the tools and the bees.
            d.set(5, 0, 4, "dirt_path"); d.set(5, 1, 4, d.fence()); d.set(5, 2, 4, "hay_block"); d.set(5, 3, 4, Draft.face("carved_pumpkin", S));
            for (int x : new int[] {0, 12}) for (int z : new int[] {0, 8}) { d.set(x, 1, z, d.log(Y)); d.set(x, 2, z, "lantern"); }
            for (int z = -3; z <= -1; z++) for (int x = 3; x <= 9; x++) { d.set(x, 0, z, d.stone(x, 0, z)); d.clear(x, 1, z, x, 3, z); }
            for (int x : new int[] {3, 9}) for (int y = 1; y <= 2; y++) { d.set(x, y, -3, d.log(Y)); d.set(x, y, -1, d.fence()); d.set(x, y, -2, d.plank()); }
            for (int x = 4; x < 9; x++) { d.set(x, 1, -3, d.stone(x, 1, -3)); d.set(x, 2, -3, d.plaster(x, 2, -3)); }
            for (int x = 2; x <= 10; x++) { d.set(x, 4, -3, d.slab(x == 2 || x == 10 ? d.p.edge() : d.p.roof(), false)); d.set(x, 3, -2, d.slab(x == 2 || x == 10 ? d.p.edge() : d.p.roof(), true)); d.set(x, 3, -1, d.slab(x == 2 || x == 10 ? d.p.edge() : d.p.roof(), false)); if (x > 2 && x < 10) d.set(x, 3, -3, d.beam(X)); }
            d.set(4, 1, -2, "composter"); d.set(5, 1, -2, "hay_block"); d.barrel(7, 1, -2, S); d.set(8, 1, -2, "hay_block"); d.set(8, 2, -2, "hay_block"); d.set(6, 1, 0, Blocks.AIR.defaultBlockState());
            d.work = new BlockPos(6, 1, 3);
        });
        DRAWN.put("mine", d -> {
            for (int z = 0; z <= 8; z++) for (int x = 0; x <= 8; x++) d.set(x, 0, z, Draft.grain(x, 0, z) % 4 == 0 ? Draft.b("gravel") : d.stone(x, 0, z));
            d.clear(0, 1, 0, 8, 4, 8);
            // The shaft: dark, with a ladder, and boards all round it.
            for (int y = -4; y <= -1; y++) for (int z = 2; z <= 6; z++) for (int x = 2; x <= 6; x++) if (x == 2 || x == 6 || z == 2 || z == 6 || y == -4) d.set(x, y, z, y == -4 ? Draft.b("coal_block") : d.stone(x, y, z)); else d.set(x, y, z, Blocks.AIR.defaultBlockState());
            for (int z = 3; z <= 5; z++) for (int x = 3; x <= 5; x++) d.set(x, 0, z, Blocks.AIR.defaultBlockState());
            for (int y = -3; y <= 0; y++) d.set(4, y, 3, Draft.face("ladder", S));
            for (int i = 3; i <= 5; i++) { d.set(2, 0, i, d.beam(Z)); d.set(6, 0, i, d.beam(Z)); d.set(i, 0, 2, d.beam(X)); d.set(i, 0, 6, d.beam(X)); d.set(2, 1, i, d.fence()); d.set(6, 1, i, d.fence()); d.set(i, 1, 6, d.fence()); }
            // The headframe with its wheel.
            for (int x : new int[] {2, 6}) for (int z : new int[] {2, 6}) { for (int y = 0; y <= 5; y++) d.set(x, y, z, d.log(Y)); }
            for (int i = 3; i <= 5; i++) { d.set(i, 5, 2, d.beam(X)); d.set(i, 5, 6, d.beam(X)); d.set(2, 5, i, d.beam(Z)); d.set(6, 5, i, d.beam(Z)); }
            for (int x : new int[] {3, 5}) for (int z : new int[] {2, 6}) d.set(x, 4, z, d.stair(d.p.wood(), x == 3 ? W : E, true));
            d.gable(2, 2, 6, 6, 6, false); d.set(3, 5, 4, d.beam(X)); d.set(5, 5, 4, d.beam(X)); d.set(4, 5, 4, d.log(Z)); for (int y = 1; y <= 4; y++) d.set(4, y, 4, "iron_chain"); d.set(4, 0, 4, Draft.hung("lantern"));
            for (int z = 7; z <= 9; z++) { d.set(4, 0, z, d.plank()); d.set(4, 1, z, "rail"); } d.set(4, 1, 6, d.fence());
            d.set(0, 1, 1, d.stone(0, 1, 1)); d.set(0, 1, 2, "cobbled_deepslate"); d.set(1, 1, 2, "cobbled_deepslate_slab"); d.barrel(8, 1, 1, Direction.UP); d.barrel(8, 1, 2, W); d.set(8, 2, 1, "lantern"); d.set(7, 1, 1, "chest"); d.set(0, 1, 7, "blast_furnace");
            d.work = new BlockPos(1, 1, 5);
        });
        DRAWN.put("well", d -> {
            for (int z = 0; z <= 6; z++) for (int x = 0; x <= 6; x++) { int r = Math.max(Math.abs(x - 3), Math.abs(z - 3)); if (Math.abs(x - 3) == 3 && Math.abs(z - 3) == 3) continue; d.set(x, 0, z, r == 3 ? Draft.b("gravel") : d.stone(x, 0, z)); d.clear(x, 1, z, x, 3, z); }
            for (int z = 2; z <= 4; z++) for (int x = 2; x <= 4; x++) { boolean in = x == 3 && z == 3; d.set(x, -1, z, d.stone(x, -1, z)); d.set(x, 0, z, in ? Draft.b("water") : d.stone(x, 0, z)); if (!in) d.set(x, 1, z, x == 3 || z == 3 ? d.slab(d.p.stone(), true) : d.wall()); }
            for (int x : new int[] {2, 4}) for (int z : new int[] {2, 4}) { d.set(x, 2, z, d.fence()); d.set(x, 3, z, d.fence()); }
            d.gable(2, 2, 4, 4, 4, false); d.set(3, 4, 3, d.beam(X)); d.set(3, 3, 3, Draft.hung("lantern"));
            for (int i : new int[] {0, 6}) { d.seat(3, 1, i, i == 0 ? N : S); d.set(i, 1, 3, i == 0 ? "potted_red_tulip" : "potted_cornflower"); }
            d.work = new BlockPos(3, 1, 5);
        });
        // A round of flowers, benches and one tree.
        DRAWN.put("garden", d -> {
            String[] f = {"poppy", "dandelion", "cornflower", "oxeye_daisy", "azure_bluet", "allium", "red_tulip", "short_grass", "fern"};
            for (int z = 0; z <= 8; z++) for (int x = 0; x <= 8; x++) {
                int a = Math.abs(x - 4), c = Math.abs(z - 4), r = Math.max(a, c); if (a + c > 6) continue;
                d.clear(x, 1, z, x, 2, z);
                boolean path = r == 2 && a + c < 4 || (a == 0 || c == 0) && r > 1;
                d.set(x, 0, z, path ? Draft.grain(x, 0, z) % 3 == 0 ? Draft.b("gravel") : d.stone(x, 0, z) : Draft.b("grass_block"));
                if (path) continue;
                if (r > 1) d.set(x, 1, z, f[Draft.grain(x, 1, z) % f.length]);
            }
            for (int z = 3; z <= 5; z++) for (int x = 3; x <= 5; x++) if (x != 4 || z != 4) d.set(x, 1, z, d.slab(d.p.stone(), false));
            for (int y = 1; y <= 4; y++) d.set(4, y, 4, d.log(Y));
            var leaf = Draft.b(d.p.wood() + "_leaves").setValue(BlockStateProperties.PERSISTENT, true);
            for (int y = 4; y <= 7; y++) for (int z = 1; z <= 7; z++) for (int x = 1; x <= 7; x++) { double r = Math.hypot(Math.hypot(x - 4, z - 4), (y - 5) * 1.3); if (r < 2.7 + Draft.grain(x, y, z) % 10 / 16.0 && !(x == 4 && z == 4 && y == 4)) d.set(x, y, z, leaf); }
            d.set(4, 5, 4, d.log(Y)); d.set(6, 3, 4, Draft.hung("lantern")); d.set(2, 3, 4, Draft.hung("lantern"));
            for (int x : new int[] {3, 5}) { d.seat(x, 1, 1, N); d.set(x, 0, 1, d.stone(x, 0, 1)); d.seat(x, 1, 7, S); d.set(x, 0, 7, d.stone(x, 0, 7)); }
            d.work = new BlockPos(4, 1, 6);
        });
        DRAWN.put("trade", d -> {
            d.floor(0, 0, 10, 7, false); for (int z = 1; z <= 2; z++) for (int x = 1; x <= 9; x++) d.set(x, 0, z, d.plank());
            d.walls(0, 0, 10, 3, 1, 4, true); d.gable(0, 0, 10, 3, 4, true);
            // The open counter under a striped awning.
            for (int x = 2; x <= 8; x++) { d.set(x, 1, 3, x == 5 ? Draft.b("barrel") : d.stone(x, 1, 3)); d.set(x, 2, 3, x % 2 == 0 ? d.slab(d.p.wood(), false) : Blocks.AIR.defaultBlockState()); }
            for (int x = 2; x <= 8; x++) d.set(x, 2, 3, Blocks.AIR.defaultBlockState());
            d.clear(0, 1, 4, 10, 3, 7);
            for (int x = 0; x <= 10; x++) { String c = (x % 2 == 0 ? "white" : d.p.cloth()) + "_wool"; d.set(x, 3, 4, d.slab(c, true)); d.set(x, 3, 5, d.slab(c, false)); d.set(x, 2, 6, d.slab(c, true)); }
            for (int x : new int[] {0, 10}) { d.set(x, 1, 6, d.fence()); }
            d.set(1, 1, 5, "chest"); d.barrel(0, 1, 5, Direction.UP); d.barrel(0, 1, 4, Direction.UP); d.barrel(0, 2, 4, S); d.set(10, 1, 4, "hay_block"); d.set(10, 2, 4, "hay_block"); d.set(10, 1, 5, d.log(X)); d.set(9, 1, 4, d.wool());
            d.set(9, 1, 1, "cartography_table"); d.set(8, 1, 1, "bookshelf"); d.set(1, 1, 1, "chest"); d.barrel(2, 1, 1, S); d.barrel(2, 2, 1, S); d.window(4, 2, 0, N); d.window(6, 2, 0, N); d.set(5, 3, 4, d.p.cloth() + "_wool"); d.set(3, 2, 5, Draft.hung("lantern")); d.set(7, 2, 5, Draft.hung("lantern")); 
            d.set(10, 1, 2, "air"); d.set(10, 2, 2, "air"); d.set(10, 1, 2, Draft.face(d.p.edge() + "_door", W)); d.set(10, 2, 2, Draft.face(d.p.edge() + "_door", W).setValue(BlockStateProperties.DOUBLE_BLOCK_HALF, net.minecraft.world.level.block.state.properties.DoubleBlockHalf.UPPER));
            // The wagon that comes from Veyr.
            for (int x = 3; x <= 7; x++) d.set(x, 0, 9, "dirt_path"); d.set(4, 1, 9, d.slab(d.p.wood(), true)); d.set(5, 1, 9, d.slab(d.p.wood(), true)); d.set(6, 1, 9, d.slab(d.p.wood(), true)); d.set(3, 1, 9, d.stair(d.p.wood(), E, true)); d.barrel(4, 2, 9, Direction.UP); d.set(5, 2, 9, "hay_block"); d.set(6, 2, 9, d.p.cloth() + "_wool"); d.set(7, 1, 9, d.fence());
            for (int x : new int[] {4, 6}) for (int z : new int[] {8, 10}) { d.set(x, 0, z, "dirt_path"); d.set(x, 1, z, b2(d, z)); }
            d.work = new BlockPos(5, 1, 2);
        });
        DRAWN.put("storehouse", d -> {
            d.floor(0, 0, 10, 8, true); d.walls(0, 0, 10, 8, 1, 4, true); d.braces(0, 0, 10, 8); d.gable(0, 0, 10, 8, 4, true);
            // Barn doors, open.
            for (int x = 4; x <= 6; x++) for (int y = 1; y <= 3; y++) d.set(x, y, 8, Blocks.AIR.defaultBlockState());
            for (int x = 3; x <= 7; x++) d.set(x, 4, 8, d.beam(X)); for (int y = 1; y <= 3; y++) { d.set(3, y, 8, d.beam(Y)); d.set(7, y, 8, d.beam(Y)); d.set(2, y, 9, d.shutter(S)); d.set(8, y, 9, d.shutter(S)); }
            for (int x = 4; x <= 6; x++) { d.set(x, 0, 8, d.plank()); d.set(x, 0, 9, d.stone(x, 0, 9)); }
            for (int z = 1; z <= 6; z += 2) { d.barrel(1, 1, z, E); d.barrel(1, 2, z, E); d.set(1, 1, z + 1, z == 3 ? d.log(Z) : Draft.b("hay_block")); d.barrel(9, 1, z, W); d.set(9, 1, z + 1, "chest"); d.set(9, 2, z, z == 3 ? Draft.b("hay_block") : d.log(Z)); }
            for (int x = 3; x <= 7; x++) { d.set(x, 1, 1, x % 2 == 0 ? d.log(X) : d.at(1, 1, 1)); d.set(x, 2, 1, x % 2 == 0 ? Draft.b("barrel") : d.log(X)); }
            d.window(0, 3, 2, W); d.window(0, 3, 6, W); d.window(10, 3, 2, E); d.window(10, 3, 6, E);
            for (int z : new int[] {2, 6}) { for (int x = 1; x <= 9; x++) d.set(x, 5, z, d.beam(X)); d.set(5, 4, z, Draft.hung("lantern")); }
            d.set(5, 7, 9, d.beam(Z)); d.set(5, 7, 10, d.beam(Z)); d.set(5, 6, 10, "iron_chain"); d.set(5, 5, 10, "iron_chain"); d.set(5, 4, 10, "barrel");
            d.work = new BlockPos(5, 1, 5);
        });
        DRAWN.put("tower", d -> {
            d.floor(0, 0, 4, 4, false); d.clear(1, 1, 1, 3, 8, 3);
            for (int y = 1; y <= 8; y++) for (int z = 0; z <= 4; z++) for (int x = 0; x <= 4; x++) {
                boolean ex = x == 0 || x == 4, ez = z == 0 || z == 4; if (!ex && !ez) continue;
                d.set(x, y, z, ex && ez ? d.log(Y) : y < 5 ? d.stone(x, y, z) : y == 5 ? d.beam(ez ? X : Z) : d.plaster(x, y, z));
            }
            d.braces(0, 0, 4, 4);
            // The platform stands out on every side.
            for (int z = -1; z <= 5; z++) for (int x = -1; x <= 5; x++) { boolean out = x == -1 || x == 5 || z == -1 || z == 5; d.set(x, 9, z, out ? d.beam(z == -1 || z == 5 ? X : Z) : d.plank()); d.clear(x, 10, z, x, 12, z); if (out) d.set(x, 10, z, (x + z) % 2 == 0 ? d.plank() : d.slab(d.p.wood(), false)); }
            for (int i : new int[] {0, 4}) { d.set(i, 8, -1, d.stair(d.p.wood(), S, true)); d.set(i, 8, 5, d.stair(d.p.wood(), N, true)); }
            for (int x : new int[] {-1, 5}) for (int z : new int[] {-1, 5}) for (int y = 10; y <= 12; y++) d.set(x, y, z, d.log(Y));
            for (int k = 0; k <= 3; k++) for (int z = -2 + k; z <= 6 - k; z++) for (int x = -2 + k; x <= 6 - k; x++) {
                if (x != -2 + k && x != 6 - k && z != -2 + k && z != 6 - k) continue;
                boolean cx = x == -2 + k || x == 6 - k, cz = z == -2 + k || z == 6 - k;
                d.set(x, 13 + k, z, cx && cz ? d.slab(d.p.edge(), false) : d.stair(d.p.roof(), cz ? z < 2 ? S : N : x < 2 ? E : W, false));
            }
            d.set(2, 16, 2, d.log(Y)); d.set(2, 17, 2, d.fence()); d.set(2, 18, 2, d.p.cloth() + "_banner"); d.set(2, 15, 2, d.log(Y)); d.set(2, 14, 2, d.log(Y)); d.set(2, 13, 2, Draft.hung("lantern"));
            d.door(2, 4, S); for (int y = 1; y <= 9; y++) d.set(2, y, 1, Draft.face("ladder", S));
            d.window(2, 7, 4, S); d.set(0, 4, 2, "iron_bars"); d.set(4, 4, 2, "iron_bars"); d.set(1, 1, 3, "barrel"); d.set(3, 1, 3, "fletching_table"); d.set(3, 5, 1, "lantern"); d.set(3, 4, 1, d.beam(X));
            d.set(2, 0, 5, d.stone(2, 0, 5)); d.set(1, 3, 5, Draft.face("wall_torch", S)); d.set(3, 3, 5, Draft.face("wall_torch", S)); d.work = new BlockPos(2, 1, 6);
        });
        DRAWN.put("smithy", d -> {
            d.floor(0, 0, 9, 7, false); d.walls(0, 0, 9, 4, 1, 4, true); d.clear(0, 1, 5, 9, 4, 7);
            for (int x = 1; x < 9; x++) for (int y = 1; y <= 3; y++) if (x != 4) d.set(x, y, 4, Blocks.AIR.defaultBlockState());
            for (int x : new int[] {0, 4, 9}) for (int y = 1; y <= 3; y++) d.set(x, y, 7, d.log(Y)); for (int x = 0; x <= 9; x++) d.set(x, 4, 7, d.beam(X));
            for (int z = 5; z <= 6; z++) for (int x : new int[] {0, 9}) d.set(x, 4, z, d.beam(Z));
            d.gable(0, 0, 9, 7, 4, true);
            for (int x = 1; x < 9; x++) for (int y = 1; y <= 4; y++) d.set(x, y, 0, d.stone(x, y, 0));
            // The fire: bricks, lava-warm light and a chimney through the roof.
            for (int x = 1; x <= 3; x++) { d.set(x, 1, 1, "bricks"); d.set(x, 3, 1, "bricks"); d.set(x, 4, 1, "bricks"); } d.set(1, 2, 1, "bricks"); d.set(3, 2, 1, "bricks"); d.set(2, 1, 1, "magma_block"); d.set(2, 2, 1, "campfire");
            for (int y = 3; y <= 10; y++) d.set(2, y, 1, y == 3 ? Blocks.AIR.defaultBlockState() : Draft.b("bricks")); d.set(2, 11, 1, "campfire");
            d.set(6, 1, 3, Draft.face("anvil", N)); d.set(7, 1, 1, "smithing_table"); d.set(5, 1, 1, "blast_furnace"); d.set(8, 1, 1, "grindstone"); d.set(8, 1, 3, "cauldron"); d.set(6, 1, 1, "chest"); d.barrel(1, 1, 6, Direction.UP); d.set(8, 1, 6, "stone_bricks"); d.set(8, 2, 6, "lantern"); d.set(5, 4, 5, Draft.hung("lantern")); d.set(5, 5, 5, d.beam(X)); d.window(6, 2, 0, N); d.window(0, 2, 2, W); d.window(9, 2, 2, E);
            for (int x = 1; x < 9; x++) if (x != 5) d.set(x, 5, 5, d.beam(X));
            d.work = new BlockPos(5, 1, 3);
        });
        DRAWN.put("inn", d -> {
            d.floor(0, 0, 12, 8, true); d.walls(0, 0, 12, 8, 1, 3, true); d.braces(0, 0, 12, 8);
            for (int z = 0; z <= 9; z++) for (int x = 0; x <= 12; x++) d.set(x, 4, z, z == 9 ? d.beam(X) : x == 0 || x == 12 || z == 0 ? d.log(z == 0 ? X : Z) : d.plank());
            for (int x : new int[] {0, 3, 9, 12}) { d.set(x, 3, 9, d.stair(d.p.wood(), N, true)); }
            d.walls(0, 0, 12, 9, 5, 3, false); d.gable(0, 0, 12, 9, 7, true); d.dormer(3, 9, 7); d.dormer(9, 9, 7);
            d.door(6, 8, S); d.set(6, 0, 9, d.stone(6, 0, 9)); d.set(5, 3, 9, Draft.hung("lantern")); d.set(7, 3, 9, Draft.hung("lantern"));
            for (int x : new int[] {2, 10}) { d.window(x, 2, 8, S); d.window(x, 2, 0, N); d.window(x, 6, 0, N); } for (int x : new int[] {2, 6, 10}) d.window(x, 6, 9, S); d.window(0, 6, 5, W); d.window(12, 6, 3, E); d.window(0, 2, 5, W);
            d.chimney(12, 5, E, 14);
            // The bar, tables and the rooms upstairs.
            for (int x = 3; x <= 7; x++) d.set(x, 1, 3, x == 7 ? Draft.b("barrel") : d.stair(d.p.edge(), S, true)); for (int x = 3; x <= 7; x++) d.barrel(x, 1, 1, S); d.set(4, 2, 1, "potted_dandelion"); d.set(6, 2, 1, "lantern"); d.set(8, 1, 1, "smoker");
            for (int x : new int[] {3, 9}) { d.table(x, 1, 6); d.seat(x - 1, 1, 6, W); d.seat(x + 1, 1, 6, E); } d.table(10, 1, 3); d.seat(10, 1, 2, N); d.set(6, 1, 6, d.p.cloth() + "_carpet"); d.set(6, 1, 5, "white_carpet");
            for (int x : new int[] {3, 9}) d.set(x, 3, 5, Draft.hung("lantern")); for (int y = 1; y <= 4; y++) d.set(1, y, 1, Draft.face("ladder", S));
            for (int x = 1; x <= 11; x++) if (x != 6) for (int y = 5; y <= 7; y++) d.set(x, y, 4, d.plank()); for (int y = 5; y <= 6; y++) { d.set(3, y, 4, Blocks.AIR.defaultBlockState()); d.set(9, y, 4, Blocks.AIR.defaultBlockState()); }
            for (int x : new int[] {3, 5, 8, 10}) d.bed(x, 5, 2, N, d.p.cloth() + "_bed"); d.set(4, 5, 1, "chest"); d.set(9, 5, 1, "bookshelf"); d.set(6, 5, 7, "white_carpet"); d.set(3, 5, 7, d.p.cloth() + "_carpet"); d.table(9, 5, 7); d.seat(10, 5, 7, E); d.set(6, 7, 6, Draft.hung("lantern")); d.set(6, 8, 6, d.beam(X)); d.set(6, 7, 2, Draft.hung("lantern")); d.set(6, 8, 2, d.beam(X));
            // The sign over the street.
            d.set(8, 5, 10, d.beam(Z)); d.set(8, 4, 10, "iron_chain"); d.set(8, 3, 10, d.p.cloth() + "_wool");
            d.work = new BlockPos(5, 1, 2);
        });
        // The hall of a town: a tower with a bell over the door.
        DRAWN.put("hall", d -> {
            d.floor(0, 0, 14, 10, true); d.walls(0, 0, 14, 10, 1, 5, true); d.braces(0, 0, 14, 10); d.gable(0, 0, 14, 10, 5, true);
            for (int x = 1; x < 14; x++) if (d.at(x, 2, 10) != null && (x - 0) % 4 != 0) for (int z : new int[] {0, 10}) d.set(x, 2, z, d.stone(x, 2, z));
            for (int x : new int[] {2, 12}) for (int z : new int[] {0, 10}) { d.set(x, 3, z, "glass_pane"); d.window(x, 4, z, z == 0 ? N : S); d.set(x, 4, z == 0 ? -1 : 11, Blocks.AIR.defaultBlockState()); d.set(x, 3, z == 0 ? -1 : 11, Blocks.AIR.defaultBlockState()); }
            for (int z : new int[] {3, 7}) { d.window(0, 3, z, W); d.window(14, 3, z, E); }
            // The tower.
            for (int y = 1; y <= 13; y++) for (int z = 9; z <= 13; z++) for (int x = 5; x <= 9; x++) {
                boolean ex = x == 5 || x == 9, ez = z == 9 || z == 13;
                d.set(x, y, z, ex && ez ? d.log(Y) : ex || ez ? y < 5 ? d.stone(x, y, z) : y == 5 || y == 9 || y == 13 ? d.beam(ez ? X : Z) : y > 9 ? Blocks.AIR.defaultBlockState() : d.plaster(x, y, z) : y == 9 ? d.plank() : Blocks.AIR.defaultBlockState());
            }
            for (int z = 9; z <= 13; z++) for (int x = 5; x <= 9; x++) d.set(x, 0, z, d.stone(x, 0, z));
            for (int y = 1; y <= 3; y++) for (int x = 6; x <= 8; x++) { d.set(x, y, 9, Blocks.AIR.defaultBlockState()); d.set(x, y, 10, Blocks.AIR.defaultBlockState()); }
            d.window(7, 7, 13, S); d.window(5, 7, 11, W); d.window(9, 7, 11, E); d.door(7, 13, S);
            for (int i : new int[] {6, 8}) { d.set(i, 10, 13, d.fence()); d.set(i, 10, 9, d.fence()); d.set(5, 10, i + 4, d.fence()); d.set(9, 10, i + 4, d.fence()); } d.set(7, 10, 13, d.fence()); d.set(5, 10, 11, d.fence()); d.set(9, 10, 11, d.fence());
            d.set(7, 12, 11, b(d)); d.set(7, 13, 11, d.beam(X)); d.set(6, 13, 11, d.beam(X)); d.set(8, 13, 11, d.beam(X));
            for (int k = 0; k <= 3; k++) for (int z = 8 + k; z <= 14 - k; z++) for (int x = 4 + k; x <= 10 - k; x++) {
                boolean cx = x == 4 + k || x == 10 - k, cz = z == 8 + k || z == 14 - k; if (!cx && !cz) continue;
                d.set(x, 14 + k, z, k == 3 ? d.log(Y) : cx && cz ? d.slab(d.p.edge(), false) : d.stair(d.p.roof(), cz ? z < 11 ? S : N : x < 7 ? E : W, false));
            }
            d.set(7, 18, 11, d.fence()); d.set(7, 19, 11, d.p.cloth() + "_banner");
            for (int x : new int[] {6, 8}) { d.set(x, 1, 14, d.wall()); d.set(x, 2, 14, "lantern"); d.set(x, 0, 14, d.stone(x, 0, 14)); d.set(x, 0, 15, "gravel"); } d.set(7, 0, 14, d.stone(7, 0, 14)); d.set(7, 0, 15, "gravel");
            // The long table, benches, books and banners.
            for (int x = 4; x <= 10; x++) { d.set(x, 1, 4, d.slab(d.p.edge(), true)); d.seat(x, 1, 3, N); d.seat(x, 1, 5, S); } d.set(7, 2, 4, "candle"); d.set(5, 2, 4, "potted_red_tulip"); d.set(9, 2, 4, "potted_cornflower");
            for (int x = 5; x <= 9; x++) { d.set(x, 1, 1, "bookshelf"); if (x != 7) d.set(x, 2, 1, x % 2 == 0 ? "bookshelf" : "candle"); } d.set(12, 1, 1, "lectern"); d.barrel(1, 1, 1, S); d.set(1, 1, 9, "chest"); d.set(13, 1, 9, "cartography_table"); d.set(7, 1, 7, "white_carpet"); d.set(7, 1, 8, d.p.cloth() + "_carpet"); d.set(7, 1, 6, d.p.cloth() + "_carpet");
            for (int x : new int[] {3, 11}) { d.set(x, 6, 5, Draft.b("iron_chain")); d.set(x, 5, 5, Draft.hung("lantern")); } for (int x = 1; x < 14; x++) d.set(x, 7, 5, d.beam(X));
            d.work = new BlockPos(7, 1, 2);
        });
        GuardPlans.draw(DRAWN); Trophies.draw(DRAWN);
    }
    /** A wagon wheel: a trapdoor on edge. */
    private static BlockState b2(Draft d, int z) { return d.shutter(z == 8 ? N : S); }
    private static BlockState b(Draft d) { return Draft.b("bell").setValue(BlockStateProperties.BELL_ATTACHMENT, net.minecraft.world.level.block.state.properties.BellAttachType.CEILING); }
}
