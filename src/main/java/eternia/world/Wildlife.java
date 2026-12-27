package eternia.world;

import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.AgeableMob;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.living.FinalizeSpawnEvent;
import net.neoforged.neoforge.event.entity.living.MobSpawnEvent;

import java.util.Random;
import java.util.Set;

/**
 * Wild animals follow the seasons. This only affects natural spawns; farms, spawners, eggs and commands are untouched.
 * <ul>
 * <li><b>Spring</b> is birthing season: a share of the animals that appear are young.</li>
 * <li><b>Winter</b> thins the herds. Where the ground is frozen in a land that is normally mild, grazing animals are
 * scarce because they have moved on or are sheltering. Cold-blooded and hibernating creatures stay hidden until it
 * thaws. Animals native to snow are unaffected.</li>
 * <li><b>Summer</b> is when cold-blooded creatures are out the most. In heat beyond what a land normally gets,
 * cold-adapted animals stay away.</li>
 * </ul>
 * PROVISIONAL BALANCE: the shares below are first playtest values.
 */
public final class Wildlife {
    private Wildlife() {}

    static final double SPRING_YOUNG = .35, WINTER_GRAZERS = .4;
    static final Random RNG = new Random();

    /** Sleep through the cold (frogs, turtles, bees and the like) or simply can't move until it warms. */
    static final Set<String> HIBERNATE = Set.of("minecraft:frog", "minecraft:turtle", "minecraft:bee", "minecraft:axolotl", "minecraft:armadillo", "minecraft:tadpole", "minecraft:sniffer");
    /** Built for snow and cold: winter does not drive these off, and they keep away from unusual heat. */
    static final Set<String> COLD_NATIVE = Set.of("minecraft:polar_bear", "minecraft:fox", "minecraft:goat", "minecraft:wolf", "minecraft:rabbit", "minecraft:snow_golem", "minecraft:stray", "minecraft:llama");

    public static void register() {
        NeoForge.EVENT_BUS.addListener(Wildlife::position);
        NeoForge.EVENT_BUS.addListener(Wildlife::born);
        NeoForge.EVENT_BUS.addListener(LocalHeat::shade);
        NeoForge.EVENT_BUS.addListener(LocalHeat::warnMiner);
    }

    static boolean natural(EntitySpawnReason r) { return r == EntitySpawnReason.NATURAL || r == EntitySpawnReason.CHUNK_GENERATION; }

    /** Whether a natural spawn of {@code type} (category {@code cat}) goes ahead here; {@code roll} is in [0,1). */
    static boolean allowed(String type, MobCategory cat, float temp, float base, double roll) {
        boolean frozen = temp < Seasons.FREEZE, mildLand = base > Seasons.FREEZE + .1f;
        if (HIBERNATE.contains(type)) return !frozen;
        if (COLD_NATIVE.contains(type)) return !(temp > base + .45f && base < .5f && roll < .6);
        if (cat == MobCategory.CREATURE && frozen && mildLand) return roll < WINTER_GRAZERS;
        return true;
    }

    static void position(MobSpawnEvent.PositionCheck e) {
        if (!natural(e.getSpawnType())) return;
        if (!(e.getLevel().getLevel() instanceof ServerLevel l) || l.dimension() != Level.OVERWORLD) return;
        var m = e.getEntity();
        BlockPos pos = BlockPos.containing(e.getX(), e.getY(), e.getZ());
        String type = BuiltInRegistries.ENTITY_TYPE.getKey(m.getType()).toString();
        float temp = Seasons.temperature(l, pos), base = l.getBiome(pos).value().getBaseTemperature();
        if (!allowed(type, m.getType().getCategory(), temp, base, RNG.nextDouble())) e.setResult(MobSpawnEvent.PositionCheck.Result.FAIL);
    }

    static void born(FinalizeSpawnEvent e) {
        if (!natural(e.getSpawnType()) || !(e.getEntity() instanceof AgeableMob a) || a.getType().getCategory() != MobCategory.CREATURE) return;
        if (!(e.getLevel().getLevel() instanceof ServerLevel l) || l.dimension() != Level.OVERWORLD) return;
        if (Seasons.season(l) == Seasons.Season.SPRING && RNG.nextDouble() < SPRING_YOUNG) a.setAge(-24000);
    }

    public static String test(ServerPlayer p) {
        int cows = 0, frogsW = 0, frogsS = 0, foxes = 0;
        for (int i = 0; i < 1000; i++) {
            double r = i / 1000.0;
            if (allowed("minecraft:cow", MobCategory.CREATURE, -.5f, .8f, r)) cows++;
            if (allowed("minecraft:frog", MobCategory.CREATURE, -.5f, .8f, r)) frogsW++;
            if (allowed("minecraft:frog", MobCategory.CREATURE, 1.05f, .8f, r)) frogsS++;
            if (allowed("minecraft:fox", MobCategory.CREATURE, -.5f, .25f, r)) foxes++;
        }
        return "wildlife: frozen plains keep " + cows / 10 + "% of cows, " + frogsW / 10 + "% of frogs (summer " + frogsS / 10 + "%), " + foxes / 10 + "% of foxes in the snow";
    }
}
