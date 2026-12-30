package eternia.science;

import java.util.HashMap;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

/**
 * What metals do with Mana. A ferromagnetic metal stores it, in proportion to how much metal there is. Any other metal
 * stores nothing and only passes it on, as well as it conducts electricity in the real world. Rules: docs/SCIENCE.md.
 */
final class Metals {
    private Metals() {}
    /** Mana one ingot of iron can hold. */
    static final double PER_INGOT = 2;
    /** Iron stops being magnetic here, in °C. Lava and fire are hotter. */
    static final int CURIE = 770;

    private static final Map<String, Double> INGOTS = new HashMap<>();
    static {
        String[] list = {"iron_block:9", "heavy_weighted_pressure_plate:2", "iron_bars:.375", "iron_door:2", "iron_trapdoor:4", "anvil:31",
            "chipped_anvil:31", "damaged_anvil:31", "cauldron:7", "hopper:5", "iron_chain:1.2", "eternia:iron_ward:9", "eternia:star_metal_block:45"};
        for (String s : list) { int cut = s.lastIndexOf(':'); INGOTS.put(s.substring(0, cut), Double.parseDouble(s.substring(cut + 1))); }
    }

    private static String name(BlockState s) {
        var id = BuiltInRegistries.BLOCK.getKey(s.getBlock());
        return id.getNamespace().equals("minecraft") ? id.getPath() : id.toString();
    }

    /** The most Mana this block can hold; 0 for anything that is not ferromagnetic. */
    static double capacity(BlockState s) { return of(s).holds; }

    /** What was worked out once for each kind of block: lines of copper ask thousands of times a second. */
    private record Metal(double holds, double conducts) {}
    private static final Map<net.minecraft.world.level.block.Block, Metal> KNOWN = new java.util.concurrent.ConcurrentHashMap<>();
    private static Metal of(BlockState s) {
        var m = KNOWN.get(s.getBlock());
        if (m == null) {
            double holds = s.isAir() ? 0 : INGOTS.getOrDefault(name(s), 0d) * PER_INGOT;
            KNOWN.put(s.getBlock(), m = new Metal(holds, s.isAir() || holds > 0 ? 0 : line(s)));
        }
        return m;
    }

    /** How well a non-ferrous metal carries arcana, compared with copper (59.6 million siemens per metre at 20 °C); 0 if it does not. */
    static double conducts(BlockState s) { return of(s).conducts; }
    private static double line(BlockState s) {
        String n = name(s);
        if (n.equals("eternia:copper_cable")) return 1;
        if (n.indexOf(':') >= 0) return 0;   // metals of other mods and our own are listed above when they matter
        if (n.endsWith("_ore") || n.startsWith("raw_") || n.contains("torch") || n.contains("lantern") || n.contains("golem")) return 0;
        if (n.contains("copper") || n.equals("lightning_rod") || n.endsWith("_lightning_rod")) return 1;
        return n.equals("gold_block") || n.equals("light_weighted_pressure_plate") ? .69 : 0;
    }

    /** Touching lava or fire. */
    static boolean hot(Level l, BlockPos at) {
        for (var d : Direction.values()) {
            var s = l.getBlockState(at.relative(d));
            if (s.is(BlockTags.FIRE) || s.is(Blocks.LAVA_CAULDRON) || s.getFluidState().is(FluidTags.LAVA)) return true;
        }
        return false;
    }
}
