package eternia.settle;

import java.util.Map;
import java.util.function.Consumer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;

/**
 * The six buildings that protect a settlement. Science is copper, dark brick and things that turn; magic is old stone,
 * amethyst and small lights. Both stand on the stone of the land, so that they belong to the rest.
 */
final class GuardPlans {
    private GuardPlans() {}
    private static final Direction N = Direction.NORTH, S = Direction.SOUTH, E = Direction.EAST, W = Direction.WEST;
    private static final Direction.Axis X = Direction.Axis.X, Y = Direction.Axis.Y, Z = Direction.Axis.Z;
    /** Cut copper in three ages, so that no surface is one flat colour. */
    private static final String[] AGES = {"waxed_cut_copper", "waxed_exposed_cut_copper", "waxed_cut_copper", "waxed_exposed_cut_copper", "waxed_cut_copper", "waxed_weathered_cut_copper"};
    private static String age(int x, int y, int z) { return AGES[Draft.grain(x, y, z) % AGES.length]; }
    private static BlockState copper(int x, int y, int z) { return Draft.b(age(x, y, z)); }
    private static BlockState bulb() { return Draft.b("waxed_copper_bulb").setValue(BlockStateProperties.LIT, true); }
    private static BlockState dark(int x, int y, int z) { return Draft.b(new String[] {"deepslate_bricks", "deepslate_bricks", "cracked_deepslate_bricks", "deepslate_tiles", "polished_deepslate"}[Draft.grain(x, y, z) % 5]); }
    private static BlockState old(int x, int y, int z) { return Draft.b(new String[] {"stone_bricks", "mossy_stone_bricks", "cracked_stone_bricks", "andesite", "mossy_cobblestone"}[Draft.grain(x, y, z) % 5]); }

    /** A disc of ground with a gravel rim and free air over it. */
    private static void round(Draft d, int c, double r, int air, boolean green) {
        int n = (int) Math.ceil(r);
        for (int z = -n; z <= n; z++) for (int x = -n; x <= n; x++) {
            double q = Math.hypot(x, z); if (q > r + .3) continue;
            d.set(c + x, 0, c + z, q > r - .8 ? Draft.b(Draft.grain(x, 0, z) % 3 == 0 ? "coarse_dirt" : "gravel") : green ? Draft.b(Draft.grain(x, 0, z) % 4 == 0 ? "moss_block" : "grass_block") : d.stone(x, 0, z));
            d.clear(c + x, 1, c + z, c + x, air, c + z);
        }
    }
    /** A square ring of stairs that lead up to its middle, or hang below it. */
    private static void rim(Draft d, int lo, int hi, int y, boolean down, java.util.function.BiFunction<Integer, Integer, String> kind) {
        for (int z = lo; z <= hi; z++) for (int x = lo; x <= hi; x++) {
            boolean ex = x == lo || x == hi, ez = z == lo || z == hi; if (!ex && !ez) continue;
            d.set(x, y, z, ex && ez ? d.slab(kind.apply(x, z), down) : d.stair(kind.apply(x, z), ez ? z == lo ? S : N : x == lo ? E : W, down));
        }
    }

    static void draw(Map<String, Consumer<Draft>> to) {
        // A brick foot, a copper column in rings, and a great copper crown the lightning leaps from.
        to.put("arc", d -> {
            round(d, 4, 4.4, 4, false);
            for (int y = 1; y <= 4; y++) for (int z = 2; z <= 6; z++) for (int x = 2; x <= 6; x++) {
                boolean ex = x == 2 || x == 6, ez = z == 2 || z == 6;
                d.set(x, y, z, !ex && !ez ? Blocks.AIR.defaultBlockState() : ex && ez ? Draft.b("polished_deepslate") : y == 1 ? d.stone(x, y, z) : dark(x, y, z));
            }
            for (int i : new int[] {2, 6}) for (int k : new int[] {1, 7}) { d.set(i, 1, k, d.stair("deepslate_brick", k == 1 ? S : N, false)); d.set(k, 1, i, d.stair("deepslate_brick", k == 1 ? E : W, false)); }
            d.door(4, 6, S); d.set(4, 3, 6, "polished_deepslate"); d.set(4, 3, 7, Draft.face("wall_torch", S)); d.set(4, 0, 7, d.stone(4, 0, 7));
            for (int[] w : new int[][] {{2, 4}, {6, 4}, {4, 2}}) { d.set(w[0], 2, w[1], "iron_bars"); d.set(w[0], 3, w[1], "iron_bars"); }
            d.set(3, 1, 3, "smithing_table"); d.set(5, 1, 3, "waxed_copper_grate"); d.set(5, 2, 3, bulb()); d.set(4, 1, 3, d.slab("waxed_cut_copper", false)); d.set(3, 1, 5, "barrel"); d.set(4, 4, 4, Draft.hung("lantern"));
            rim(d, 1, 7, 5, true, (x, z) -> age(x, 5, z)); for (int z = 2; z <= 6; z++) for (int x = 2; x <= 6; x++) d.set(x, 5, z, x == 4 && z == 4 ? Draft.b("waxed_copper_grate") : dark(x, 5, z));
            for (int i : new int[] {2, 6}) for (int k : new int[] {2, 6}) { d.set(i, 6, k, d.wall()); d.set(i, 7, k, "waxed_lightning_rod"); }
            for (int y = 6; y <= 11; y++) {
                d.set(4, y, 4, y % 2 == 0 ? copper(4, y, 4) : Draft.b("waxed_copper_grate"));
                if (y % 2 == 0) for (var f : new Direction[] {N, S, E, W}) d.set(4 + f.getStepX(), y, 4 + f.getStepZ(), d.stair(y == 6 ? "deepslate_brick" : age(f.getStepX(), y, f.getStepZ()), f.getOpposite(), false));
            }
            rim(d, 3, 5, 12, true, (x, z) -> age(x, 12, z)); d.set(4, 12, 4, bulb());
            for (int z = 2; z <= 6; z++) for (int x = 2; x <= 6; x++) { boolean ex = x == 2 || x == 6, ez = z == 2 || z == 6; if (ex && ez) continue; d.set(x, 13, z, ex || ez ? d.stair(age(x, 13, z), ez ? z == 2 ? S : N : x == 2 ? E : W, false) : copper(x, 13, z)); }
            rim(d, 3, 5, 14, false, (x, z) -> "waxed_cut_copper"); d.set(4, 14, 4, copper(4, 14, 4)); d.set(4, 15, 4, "waxed_copper_grate"); d.set(4, 16, 4, "waxed_lightning_rod");
            d.work = new BlockPos(4, 1, 7);
        });
        // One great stone, bound with amethyst, and four small ones that listen.
        to.put("ward", d -> {
            round(d, 5, 5.3, 4, true);
            for (int z = -3; z <= 3; z++) for (int x = -3; x <= 3; x++) { double q = Math.hypot(x, z); if (q <= 3.3) d.set(5 + x, 0, 5 + z, q > 2.4 ? Draft.b(Draft.grain(x, 1, z) % 2 == 0 ? "polished_deepslate" : "deepslate_tiles") : old(x, 0, z)); }
            for (int z = 7; z <= 10; z++) for (int x = 4; x <= 6; x++) if (x == 5 || z < 10) d.set(x, 0, z, d.stone(x, 0, z));
            rim(d, 3, 7, 1, false, (x, z) -> Draft.grain(x, 1, z) % 3 == 0 ? "mossy_stone_brick" : "stone_brick");
            for (int z = 4; z <= 6; z++) for (int x = 4; x <= 6; x++) { d.set(x, 1, z, old(x, 1, z)); d.set(x, 2, z, dark(x, 2, z)); }
            for (int y = 3; y <= 9; y++) for (int z = 4; z <= 6; z++) for (int x = 4; x <= 6; x++) {
                boolean mid = x == 5 && z == 5, side = x == 5 || z == 5; int up = mid ? 9 : side ? 7 : 4 + (x + z) % 3; if (y > up) continue;
                d.set(x, y, z, side && !mid && (y == 4 || y == 5) || mid && y > 7 ? Draft.b("amethyst_block") : side && !mid && y == 7 ? d.stair("cobbled_deepslate", z == 5 ? x == 4 ? E : W : z == 4 ? S : N, false) : dark(x, y, z));
            }
            d.set(5, 10, 5, "soul_lantern");
            for (int[] c : new int[][] {{2, 2}, {8, 2}, {2, 8}, {8, 8}}) {
                d.set(c[0], 0, c[1], old(c[0], 0, c[1])); d.set(c[0], 1, c[1], dark(c[0], 1, c[1])); d.set(c[0], 2, c[1], c[1] == 2 ? Draft.b("amethyst_block") : dark(c[0], 2, c[1])); d.set(c[0], 3, c[1], c[1] == 2 ? d.slab("cobbled_deepslate", false) : Draft.b("soul_lantern"));
            }
            for (int x : new int[] {4, 6}) d.set(x, 1, 8, Draft.b(d.p.cloth() + "_candle").setValue(BlockStateProperties.LIT, true).setValue(BlockStateProperties.CANDLES, x == 4 ? 3 : 2));
            for (int[] c : new int[][] {{1, 4}, {9, 5}, {6, 1}, {1, 6}}) d.set(c[0], 1, c[1], c[1] % 2 == 0 ? "fern" : "short_grass");
            d.work = new BlockPos(5, 1, 8);
        });
        // The engine house with a flywheel taller than a man; four pillars hold the ground still.
        to.put("engine", d -> {
            for (int z = 0; z <= 8; z++) for (int x = 0; x <= 12; x++) { d.set(x, 0, z, Draft.grain(x, 0, z) % 5 == 0 ? Draft.b("gravel") : d.stone(x, 0, z)); d.clear(x, 1, z, x, 10, z); }
            d.walls(1, 1, 5, 6, 1, 4, true); d.floor(1, 1, 5, 6, true);
            for (int z = 1; z <= 6; z++) for (int x : new int[] {1, 5}) for (int y = 1; y <= 2; y++) if (z > 1 && z < 6) d.set(x, y, z, dark(x, y, z));
            d.gable(1, 1, 5, 6, 4, true); d.door(3, 6, S); d.set(3, 3, 7, d.slab(d.p.edge(), true)); d.window(1, 3, 3, W); d.window(3, 3, 1, N);
            // The boiler inside and its chimney.
            d.set(2, 1, 2, "blast_furnace"); d.set(3, 1, 2, "waxed_copper_grate"); d.set(3, 2, 2, "waxed_cut_copper"); d.set(4, 1, 2, "cauldron"); d.set(2, 1, 5, "smithing_table"); d.set(4, 1, 5, "chest"); d.set(3, 4, 4, Draft.hung("lantern"));
            for (int y = 2; y <= 9; y++) d.set(2, y, 2, "bricks"); d.set(2, 10, 2, "brick_wall"); d.set(2, 11, 2, "campfire");
            // Two piers carry the axle, and the wheel turns between them.
            for (int z : new int[] {2, 6}) { for (int y = 1; y <= 5; y++) for (int x = 8; x <= 10; x++) if (x == 9 || y == 1) d.set(x, y, z, dark(x, y, z)); for (int x : new int[] {8, 10}) d.set(x, 2, z, d.stair("deepslate_brick", x == 8 ? E : W, false)); d.set(9, 6, z, "waxed_copper_grate"); }
            for (int z = 3; z <= 5; z++) d.set(9, 6, z, z == 4 ? bulb() : d.log(Z)); d.set(9, 6, 7, bulb()); d.set(6, 3, 4, "waxed_copper_grate"); d.set(6, 2, 4, "waxed_cut_copper"); d.set(6, 1, 4, dark(6, 1, 4));
            for (int y = 2; y <= 10; y++) for (int x = 6; x <= 12; x++) {
                double q = Math.hypot(x - 9, (y - 6) * .85); if (q > 3.6 || q < .5) continue;
                if (q > 2.7) d.set(x, y, 4, copper(x, y, 4)); else if (x == 9 || y == 6 || Math.abs(x - 9) == Math.abs(y - 6)) d.set(x, y, 4, x == 9 || y == 6 ? Draft.b("waxed_copper_grate") : Draft.b("polished_deepslate"));
            }
            for (int[] c : new int[][] {{0, 0}, {12, 0}, {0, 8}, {12, 8}}) { for (int y = -1; y <= 2; y++) d.set(c[0], y, c[1], y == 1 ? Draft.b("waxed_copper_grate") : dark(c[0], y, c[1])); d.set(c[0], 3, c[1], d.slab("waxed_cut_copper", false)); }
            d.set(7, 1, 8, d.fence()); d.set(8, 1, 8, d.fence()); d.set(10, 1, 8, d.fence()); d.set(9, 1, 8, d.fence()); d.barrel(6, 1, 1, Direction.UP);
            d.work = new BlockPos(6, 1, 7);
        });
        // Eight old stones in a ring, some with a third across them, and a blue fire in the middle.
        to.put("circle", d -> {
            round(d, 7, 7.2, 5, true);
            for (int z = -2; z <= 2; z++) for (int x = -2; x <= 2; x++) if (Math.abs(x) + Math.abs(z) < 4) d.set(7 + x, 0, 7 + z, old(x, 0, z));
            for (int z = 10; z <= 14; z++) d.set(7, 0, z, d.stone(7, 0, z));
            for (int[] c : new int[][] {{7, 2}, {4, 3}, {10, 3}, {2, 7}, {12, 7}, {3, 10}, {11, 10}, {2, 4}, {12, 4}}) {
                int up = 3 + Draft.grain(c[0], 7, c[1]) % 2; if (c[1] == 3 || c[1] == 2) up = 4; if (c[1] == 4) up = 2;
                d.set(c[0], 0, c[1], old(c[0], 0, c[1])); for (int y = 1; y <= up; y++) d.set(c[0], y, c[1], y == 2 && up > 2 ? Draft.b("chiseled_stone_bricks") : old(c[0], y, c[1]));
                if (up == 3) d.set(c[0], 4, c[1], d.slab("mossy_stone_brick", false)); if (up == 2) d.set(c[0], 3, c[1], Draft.b("moss_carpet"));
            }
            for (int x = 3; x <= 11; x++) { int z = x < 5 || x > 9 ? 3 : 2; d.set(x, 5, z, x == 3 || x == 11 ? d.stair("stone_brick", x == 3 ? E : W, true) : old(x, 5, z)); if (x == 5 || x == 9) d.set(x, 5, 3, old(x, 5, 3)); }
            d.set(7, 6, 2, "amethyst_block"); d.set(7, 7, 2, "soul_lantern"); for (int x : new int[] {4, 10}) d.set(x, 6, 3, d.slab("mossy_stone_brick", false)); d.set(5, 4, 3, Draft.hung("soul_lantern")); d.set(9, 4, 3, Draft.hung("soul_lantern"));
            for (int[] c : new int[][] {{6, 6}, {8, 6}, {6, 8}, {8, 8}}) d.set(c[0], 1, c[1], d.slab("mossy_stone_brick", false));
            d.set(7, 0, 7, "amethyst_block"); d.set(7, 1, 7, "soul_campfire"); for (int[] c : new int[][] {{6, 7}, {8, 7}, {7, 6}}) d.set(c[0], 1, c[1], d.stair("stone_brick", c[1] == 6 ? S : c[0] == 6 ? E : W, false));
            for (int[] c : new int[][] {{5, 5}, {9, 5}, {4, 8}, {10, 8}, {5, 11}, {9, 11}, {12, 9}, {3, 6}}) { d.set(c[0], 0, c[1], "grass_block"); d.set(c[0], 1, c[1], new String[] {"fern", "allium", "short_grass", "azure_bluet"}[Draft.grain(c[0], 1, c[1]) % 4]); }
            d.work = new BlockPos(7, 1, 9);
        });
        // Glass on a stone foot, warm pipes along the wall, beds of crops in two rows.
        to.put("glasshouse", d -> {
            d.floor(0, 0, 12, 7, false); d.clear(0, 1, 0, 12, 7, 7);
            for (int z = 0; z <= 7; z++) for (int x = 0; x <= 12; x++) {
                boolean ex = x == 0 || x == 12, ez = z == 0 || z == 7; if (!ex && !ez) continue; boolean post = ex && ez || ez && x % 4 == 0;
                d.set(x, 1, z, d.stone(x, 1, z)); for (int y = 2; y <= 3; y++) d.set(x, y, z, post ? d.beam(Y) : Draft.b("glass")); d.set(x, 4, z, d.beam(ez ? X : Z));
            }
            // The roof climbs in steps of glass between wooden ribs.
            for (int x = 0; x <= 12; x++) { boolean rib = x % 4 == 0; for (int k = 1; k <= 3; k++) for (int z : new int[] {k, 7 - k}) d.set(x, 4 + k, z, rib ? d.stair(d.p.edge(), z < 4 ? S : N, false) : Draft.b("glass")); if (x == 0 || x == 12) for (int k = 1; k <= 2; k++) for (int z = k + 1; z < 7 - k; z++) d.set(x, 4 + k, z, "glass"); }
            for (int x = 0; x <= 12; x++) for (int z = 3; z <= 4; z++) d.set(x, 8, z, d.slab(x % 4 == 0 ? d.p.edge() : "waxed_cut_copper", false));
            d.door(6, 7, S); d.set(6, 3, 7, "glass"); d.set(6, 0, 8, d.stone(6, 0, 8)); for (int i : new int[] {4, 8}) { d.set(i, 0, 8, "grass_block"); d.set(i, 1, 8, i == 4 ? "cornflower" : "poppy"); }
            String[] crops = {"wheat", "carrots", "potatoes", "beetroots"};
            for (int z = 1; z <= 6; z++) for (int x = 1; x <= 11; x++) {
                if (x == 6 || z == 6) { d.set(x, 0, z, "bricks"); continue; }
                if (z == 3) { d.set(x, 0, z, "water"); d.set(x, 1, z, x % 3 == 0 ? d.slab("waxed_cut_copper", false) : Blocks.AIR.defaultBlockState()); continue; }
                if (x == 1 && z == 1 || x == 11 && z == 1) continue;
                d.set(x, 0, z, Draft.b("farmland").setValue(BlockStateProperties.MOISTURE, 7)); var c = (CropBlock) Draft.b(crops[(x > 6 ? 2 : 0) + (z > 3 ? 1 : 0)]).getBlock(); d.set(x, 1, z, c.getStateForAge(Math.max(c.getMaxAge() / 2, Draft.grain(x, 2, z) % (c.getMaxAge() + 1))));
            }
            d.set(1, 0, 1, "bricks"); d.set(1, 1, 1, "furnace"); for (int y = 2; y <= 7; y++) d.set(1, y, 1, y < 4 ? copper(1, y, 1) : Draft.b("bricks")); d.set(1, 8, 1, "brick_wall"); d.set(1, 9, 1, "campfire"); d.set(11, 0, 1, "bricks"); d.set(11, 1, 1, "composter"); d.barrel(11, 1, 6, Direction.UP);
            for (int x : new int[] {4, 8}) { d.set(x, 7, 3, d.beam(Z)); d.set(x, 7, 4, d.beam(Z)); d.set(x, 6, 3, "iron_chain"); d.set(x, 5, 3, bulb()); }
            d.work = new BlockPos(6, 1, 5);
        });
        // A roof on four pillars, open in the middle, over a hearth that never goes out.
        to.put("shrine", d -> {
            for (int z = 0; z <= 8; z++) for (int x = 0; x <= 8; x++) { if ((x == 0 || x == 8) && (z == 0 || z == 8)) continue; d.set(x, 0, z, x == 0 || x == 8 || z == 0 || z == 8 ? Draft.b(Draft.grain(x, 0, z) % 2 == 0 ? "gravel" : "coarse_dirt") : Math.hypot(x - 4, z - 4) < 2.3 ? Draft.b(Draft.grain(x, 0, z) % 3 == 0 ? "polished_granite" : "bricks") : d.stone(x, 0, z)); d.clear(x, 1, z, x, 7, z); }
            for (int x : new int[] {1, 7}) for (int z : new int[] {1, 7}) { d.set(x, 1, z, "chiseled_stone_bricks"); for (int y = 2; y <= 3; y++) d.set(x, y, z, d.log(Y)); d.set(x, 4, z, d.beam(Y)); }
            for (int i = 2; i <= 6; i++) { d.set(i, 4, 1, d.beam(X)); d.set(i, 4, 7, d.beam(X)); d.set(1, 4, i, d.beam(Z)); d.set(7, 4, i, d.beam(Z)); }
            for (int i : new int[] {2, 6}) for (int k : new int[] {1, 7}) { d.set(i, 3, k, d.stair(d.p.wood(), i == 2 ? W : E, true)); d.set(k, 3, i, d.stair(d.p.wood(), i == 2 ? N : S, true)); }
            rim(d, 0, 8, 5, false, (x, z) -> d.p.edge()); rim(d, 1, 7, 6, false, (x, z) -> d.p.roof()); rim(d, 2, 6, 7, false, (x, z) -> d.p.roof());
            // Smoke goes out between four little posts under a cap.
            for (int x : new int[] {3, 5}) for (int z : new int[] {3, 5}) { d.set(x, 7, z, d.plank()); d.set(x, 8, z, d.fence()); } rim(d, 3, 5, 9, false, (x, z) -> d.p.edge()); d.set(4, 9, 4, d.log(Y)); d.set(4, 10, 4, "amethyst_block");
            d.set(4, 0, 4, "magma_block"); d.set(4, 1, 4, "campfire"); for (int z = 3; z <= 5; z++) for (int x = 3; x <= 5; x++) if (x != 4 || z != 4) d.set(x, 1, z, x == 4 || z == 4 ? d.stair("brick", z == 4 ? x == 3 ? E : W : z == 3 ? S : N, false) : d.slab("brick", false));
            for (int x : new int[] {3, 5}) for (int z : new int[] {3, 5}) d.set(x, 1, z, "bricks"); for (int x : new int[] {3, 5}) d.set(x, 2, 3, Draft.b(d.p.cloth() + "_candle").setValue(BlockStateProperties.LIT, true).setValue(BlockStateProperties.CANDLES, 3)); for (int x : new int[] {3, 5}) d.set(x, 2, 5, Draft.b("white_candle").setValue(BlockStateProperties.LIT, true).setValue(BlockStateProperties.CANDLES, 2));
            for (int x : new int[] {3, 5}) d.seat(x, 1, 1, N); for (int z : new int[] {3, 5}) { d.seat(1, 1, z, W); d.seat(7, 1, z, E); } d.set(4, 1, 1, d.p.cloth() + "_carpet"); d.set(4, 3, 1, Draft.hung("lantern")); d.set(4, 3, 7, Draft.hung("lantern"));
            for (int x : new int[] {1, 7}) { d.set(x, 1, 8, x == 1 ? "potted_allium" : "potted_fern"); }
            d.work = new BlockPos(4, 1, 6);
        });
    }
}
