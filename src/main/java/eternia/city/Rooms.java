package eternia.city;

import eternia.building.Building;
import java.util.Map;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.LayeredCauldronBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;

/** Builds the furniture that {@link RoomPlans} draws, one column at a time. All of it is decoration: nothing here can be opened for loot. */
final class Rooms {
    private Rooms() {}

    /** Whose room it is: two carpet colours, and the crest and banner on the walls. */
    record Style(String light, String dark, String crest, String banner) {}
    static final Style CROWN = new Style("red", "yellow", "noble_banner", "royal_banner");
    private static final Style[] HOUSEHOLDS = {new Style("red", "orange", "bronze_wall_mirror", "noble_banner"), new Style("blue", "light_blue", "bronze_wall_mirror", "noble_banner"), new Style("green", "lime", "bronze_wall_mirror", "noble_banner"), new Style("yellow", "brown", "bronze_wall_mirror", "noble_banner"), new Style("purple", "pink", "bronze_wall_mirror", "noble_banner"), new Style("cyan", "white", "bronze_wall_mirror", "noble_banner")};
    static Style household(int n) { return HOUSEHOLDS[Math.floorMod(n, HOUSEHOLDS.length)]; }
    static Style house(String id) { var h = RoomPlans.HOUSES.get(id); return new Style(h.light(), h.dark(), "house_" + id + "_crest", "house_" + id + "_banner"); }

    /** A piece of the building set, or a vanilla block. */
    static Block block(String id) {
        var name = Identifier.fromNamespaceAndPath("eternia", id);
        if (!id.equals("anvil") && BuiltInRegistries.BLOCK.containsKey(name)) return BuiltInRegistries.BLOCK.getValue(name);
        return BuiltInRegistries.BLOCK.getOptional(Identifier.fromNamespaceAndPath("minecraft", id)).orElseThrow(() -> new IllegalStateException("Veyr's room plans name an unknown block: " + id));
    }
    /** Looks up every block of every plan. For the launch test. */
    static String test() {
        String plans = RoomPlans.test();
        for (String id : RoomPlans.names()) block(id);
        for (String f : FLOWERS) block(f);
        return plans;
    }
    private static final String[] FLOWERS = {"potted_poppy", "potted_blue_orchid", "potted_azure_bluet", "potted_cornflower", "potted_lily_of_the_valley", "potted_azalea_bush", "potted_fern", "potted_orange_tulip", "potted_pink_tulip", "potted_oxeye_daisy"};

    private static BlockState state(String id, Direction look) {
        var s = block(id).defaultBlockState();
        // These two were drawn with their backs the other way round.
        if (id.equals("ivory_settee") || id.equals("cedar_wall_shelf")) look = look.getOpposite();
        if (s.hasProperty(BlockStateProperties.HORIZONTAL_FACING)) s = s.setValue(BlockStateProperties.HORIZONTAL_FACING, look);
        else if (id.equals("end_rod")) s = s.setValue(BlockStateProperties.FACING, look);
        if (id.equals("smoker") || id.equals("blast_furnace") || id.equals("furnace")) s = s.setValue(BlockStateProperties.LIT, true);
        if (s.getBlock() instanceof CropBlock c) s = c.getStateForAge(c.getMaxAge());
        if (id.equals("water_cauldron")) s = s.setValue(LayeredCauldronBlock.LEVEL, 3);
        return s;
    }

    /**
     * Furnishes one column. floor is the height of the floor block, front the way "v" looks and right the way "&gt;" looks.
     */
    static void place(Quarters.Pen p, String word, int floor, Direction front, Direction right, Style style) {
        if (word.equals(".") || word.equals("S") || word.equals("o")) return;
        Direction look = front;
        String w = word;
        if (RoomPlans.turned(word)) {
            look = switch (word.charAt(word.length() - 1)) { case '^' -> front.getOpposite(); case '<' -> right.getOpposite(); case '>' -> right; default -> front; };
            w = word.substring(0, word.length() - 1);
        }
        int h = floor + 1;
        switch (w.charAt(0)) {
            case '*' -> { p.put(h, "stone_planter"); p.plant(h + 1, w.substring(1)); }
            case ',' -> { p.put(floor, Blocks.GRASS_BLOCK); p.plant(h, w.substring(1)); }
            case '~' -> p.put(h, block((w.equals("~1") ? style.light : w.equals("~2") ? style.dark : w.substring(1)) + "_carpet"));
            case '=' -> {
                String[] all = RoomPlans.stack(w.substring(1));
                int at = h;
                for (String id : all) {
                    if (id.startsWith("_")) { p.put(floor, state(id.substring(1), look)); continue; }
                    if (!id.equals("-")) p.put(at, state(id.equals("@banner") ? style.banner : id, look));
                    at++;
                }
            }
            case 'b', 'f' -> p.bed(h, w.substring(2), w.charAt(0) == 'b', look);
            case 'K' -> {
                if (w.startsWith("Kh:")) { p.fill(h, h + 2, Blocks.BOOKSHELF); p.put(h + 3, state("house_" + w.substring(3) + "_crest", look)); }
                else p.fill(h, h + w.charAt(1) - '1', Blocks.BOOKSHELF);
            }
            case 'X' -> {
                if (w.equals("X")) p.put(h + 1, state(style.crest, look));
                else { p.put(h, state("cedar_drawer_cabinet", look)); p.put(h + 1, block(FLOWERS[p.hash(FLOWERS.length)])); p.put(h + 2, state(style.banner, look)); }
            }
            case 'Z' -> { String id = w.equals("Zt") ? "smith_tool_rack" : "bastion_weapon_display"; p.put(h, state(id, look)); p.put(h + 1, state(id, look)); }
            case 'E' -> { if (w.equals("E")) p.put(h, "ceremonial_display_case"); else exhibit(p, w.substring(3), h, look); }
            case 'T', 'C', 'R', 'P', 'V' -> {
                p.put(h, state(RoomPlans.BASES.get(w.charAt(0)), look));
                for (int i = 1; i < w.length(); i++) {
                    char c = w.charAt(i);
                    String top = RoomPlans.TOPS.get(c);
                    if (top != null) p.put(h + 1, top.equals("*flower") ? block(FLOWERS[p.hash(FLOWERS.length)]).defaultBlockState() : state(top, look));
                    else { String id = RoomPlans.HUNG.get(c); p.put(h + 2, state(id.equals("@crest") ? style.crest : id.equals("@banner") ? style.banner : id, look)); }
                }
            }
            default -> p.put(h, state(RoomPlans.SINGLE.get(w.charAt(0)), look));
        }
    }

    private static final Map<String, String[]> EXHIBITS = Map.of(
        "evara", new String[] {"wicker_basket", "EVARA I", "The Weaver Queen", "24-36", "First elected"},
        "dessa", new String[] {"cartographers_table", "DESSA", "The Waymaker", "36-48", "A gate, no wall"},
        "belis", new String[] {"merchant_balance", "BELIS", "Equal Measure", "48-60", "Honest scales"},
        "marek", new String[] {"stacked_books", "MAREK", "The Quiet Shield", "60-72", "Relief ledger"},
        "ilyan", new String[] {"", "ILYAN", "since 72", "History is still", "being written"});
    private static void exhibit(Quarters.Pen p, String who, int h, Direction look) {
        String[] e = EXHIBITS.get(who);
        p.put(h, state("memorial_plinth", look));
        if (!e[0].isEmpty()) p.put(h + 1, state(e[0], look));
        p.plaque(h + 2, look, e[1], e[2], e[3], e[4]);
    }

    /** Linen at the upper half of a window, unless something already stands there. */
    static void curtain(Quarters.Pen p, int h, Direction look) { if (p.l.isEmptyBlock(new net.minecraft.core.BlockPos(p.wx, p.y + h, p.wz))) p.put(h, state("linen_curtain", look)); }
    /** A beam under the ceiling. */
    static void beam(Quarters.Pen p, int h, String id, Direction.Axis axis) { p.put(h, block(id).defaultBlockState().setValue(BlockStateProperties.AXIS, axis)); }
}
