package eternia.world;

import eternia.power.Vfx;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.BiomeTags;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;

/**
 * Hidden interactions: water, fire and ice skills shot into the open sky do what they would really do. GOD/Noxys,
 * 26 Dec: "these little things that show science is still a thing in this world makes the elements feel more real".
 * Nothing in the game explains them; players find out.
 *
 * <ul>
 * <li><b>Water</b> freezes on the way down where it is cold (as from a snow cannon), falls as drizzle where it is mild,
 * and dries up before it lands where it is hot (virga).</li>
 * <li><b>Fire</b> under rain evaporates the cloud overhead (as the runway burners of the 1940s did with fog). Under a
 * clear sky it lifts damp air until it rains, as great wildfires do. Dry air has nothing to give, so nothing happens.</li>
 * <li><b>Ice</b> seeds a cloud (as dry ice does): rain comes down as snow, and damp air gives up a shower.</li>
 * </ul>
 *
 * Damp means a humid biome, a river or the sea, or water someone just threw up there: water and then fire makes rain
 * anywhere that is not a desert. Only the air over the caster changes, never the weather of the server, and every limit of
 * {@link SkillWeather} applies. All numbers are provisional.
 */
final class SkyScience {
    private SkyScience() {}

    /** How steeply up (the look's height, 0 to 1) and how far a skill must reach to count as shot into the sky. */
    static final double STEEP = .6, HIGH = 6;
    static final float HOT = 1.5f, HUMID = .7f;
    /** Warm air needs a moment to rise and cool before it rains. */
    static final long RISE = 6000;

    record Result(SkillWeather.Kind kind, int radius, int seconds, long delay) {}

    /** Whether this cast went into the open sky; if so the sky answers, and the ground is left alone. */
    static boolean shot(ServerPlayer p, eternia.vfx.PowerVisuals.Frame f) {
        double reach = switch (f.shape()) { case "aimed", "line", "aimed_area" -> f.range(); case "cone" -> f.radius(); default -> 0; };
        if (reach < HIGH || f.look().y < STEEP || !(p.level() instanceof ServerLevel l)) return false;
        Vec3 end = f.eye().add(f.look().scale(reach));
        var hit = l.clip(new net.minecraft.world.level.ClipContext(f.eye(), end, net.minecraft.world.level.ClipContext.Block.COLLIDER, net.minecraft.world.level.ClipContext.Fluid.NONE, p));
        if (hit.getType() != net.minecraft.world.phys.HitResult.Type.MISS || !l.canSeeSky(BlockPos.containing(end)) || Vfx.aimed(p, reach) != null) return false;
        if (p.mayBuild()) answer(l, p.getUUID(), Vfx.Theme.values()[f.style()], p.position().add(f.look().multiply(1, 0, 1).scale(HIGH)));
        return true;
    }

    static void answer(ServerLevel l, java.util.UUID who, Vfx.Theme theme, Vec3 where) {
        if (l.dimension() != Level.OVERWORLD || !Seasons.state(l).skillWeather) return;
        BlockPos column = BlockPos.containing(where);
        if (!l.isLoaded(column)) return;
        BlockPos at = l.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING, column);
        Result r = result(theme, Seasons.temperature(l, at), raining(l, at), damp(l, at));
        if (r != null) SkillWeather.open(l, "sky:" + who, r.kind, at, r.radius, r.delay, r.seconds * 1000L);
    }

    /** What the sky does, or null for nothing. */
    static Result result(Vfx.Theme theme, float temperature, boolean raining, boolean damp) {
        boolean cold = temperature < Seasons.FREEZE;
        return switch (theme) {
            case WATER -> cold ? new Result(SkillWeather.Kind.SNOW, 10, 45, 0) : temperature >= HOT ? new Result(SkillWeather.Kind.VIRGA, 8, 15, 0) : new Result(SkillWeather.Kind.RAIN, 10, 40, 0);
            case FIRE -> raining ? new Result(SkillWeather.Kind.CLEAR, 16, 90, 0) : damp ? new Result(cold ? SkillWeather.Kind.SNOW : SkillWeather.Kind.RAIN, 14, 75, RISE) : null;
            case ICE -> raining ? new Result(SkillWeather.Kind.SNOW, 14, 75, 0) : damp ? new Result(cold ? SkillWeather.Kind.SNOW : SkillWeather.Kind.RAIN, 12, 60, RISE / 2) : null;
            default -> null;
        };
    }

    private static boolean raining(ServerLevel l, BlockPos at) {
        return l.isRaining() && l.getBiome(at).value().hasPrecipitation() && !SkillWeather.over(at, SkillWeather.Kind.CLEAR);
    }

    private static boolean damp(ServerLevel l, BlockPos at) {
        var b = l.getBiome(at);
        return b.is(BiomeTags.IS_RIVER) || b.is(BiomeTags.IS_OCEAN) || b.value().hasPrecipitation() && b.value().getModifiedClimateSettings().downfall() >= HUMID
            || SkillWeather.over(at, SkillWeather.Kind.RAIN);
    }

    /** Every answer the sky can give, checked against what should really happen. */
    static java.util.List<String> test() {
        var wrong = new java.util.ArrayList<String>();
        Object[][] cases = {{Vfx.Theme.WATER, 0f, false, false, "SNOW"}, {Vfx.Theme.WATER, .8f, false, false, "RAIN"}, {Vfx.Theme.WATER, 2f, false, false, "VIRGA"},
            {Vfx.Theme.FIRE, .8f, true, true, "CLEAR"}, {Vfx.Theme.FIRE, .8f, false, true, "RAIN"}, {Vfx.Theme.FIRE, 2f, false, false, "null"},
            {Vfx.Theme.ICE, .8f, true, false, "SNOW"}, {Vfx.Theme.ICE, .8f, false, true, "RAIN"}, {Vfx.Theme.ICE, .8f, false, false, "null"}, {Vfx.Theme.LIGHT, .8f, true, true, "null"}};
        for (Object[] c : cases) {
            Result r = result((Vfx.Theme) c[0], (float) c[1], (boolean) c[2], (boolean) c[3]);
            String got = r == null ? "null" : r.kind.name();
            if (!got.equals(c[4])) wrong.add(c[0] + " into the sky gave " + got + ", not " + c[4]);
        }
        return wrong;
    }
}
