package eternia.world;

import eternia.power.Vfx;
import eternia.vfx.SpellFx;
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
 * <p>Sights and winds, from "maybe magical weather or other things like tornado who knows have fun with it":
 * <ul>
 * <li><b>Rainbow:</b> appears by itself when the sun is low and shines on falling water: drizzle on a clear day, or a storm
 * with a hole burned in it. It stands opposite the sun.</li>
 * <li><b>Wind</b> needs rising warm air to spin: into a thunderstorm, or after fire into damp air, it makes a
 * {@link Twister tornado}; after fire into dry air, a dust devil. Into plain rain it blows the clouds apart.</li>
 * <li><b>Light or lightning</b> into a clear, cold night wakes the northern lights. <b>Darkness, space or gravity</b> into
 * a clear night pulls down shooting stars. These two are more magic than science.</li>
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
    static final float HOT = 1.5f, HUMID = .7f, COOL = .35f;
    /** Above this many degrees the sun is too high for a rainbow. */
    static final double HIGHEST_SUN = 55;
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
        if (p.mayBuild()) answer(l, p.getUUID(), Vfx.Theme.values()[f.style()], p.position().add(f.look().multiply(1, 0, 1).scale(HIGH)), p);
        return true;
    }

    static void answer(ServerLevel l, java.util.UUID who, Vfx.Theme theme, Vec3 where) { answer(l, who, theme, where, null); }

    /** {@code p} may be null in tests: then only the weather answers, not the sights and winds. */
    private static void answer(ServerLevel l, java.util.UUID who, Vfx.Theme theme, Vec3 where, ServerPlayer p) {
        if (l.dimension() != Level.OVERWORLD || !Seasons.state(l).skillWeather) return;
        BlockPos column = BlockPos.containing(where);
        if (!Loaded.at(l, column)) return;
        BlockPos at = l.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING, column);
        float warm = Seasons.temperature(l, at);
        boolean raining = raining(l, at), damp = damp(l, at);
        Sight sight = sight(theme, warm, raining, raining && l.isThundering(), damp, SkillWeather.over(at, SkillWeather.Kind.HEAT), l.isDarkOutside());
        if (p != null) show(l, p, at, sight, raining);
        if (sight == Sight.TORNADO) return;   // the storm feeds it instead of blowing away
        if (theme == Vfx.Theme.FIRE && !raining) SkillWeather.open(l, "heat:" + who, SkillWeather.Kind.HEAT, at, 14, 0, 30_000);
        Result r = result(theme, warm, raining, damp);
        if (r != null) SkillWeather.open(l, "sky:" + who, r.kind, at, r.radius, r.delay, r.seconds * 1000L);
    }

    /** What the sky does, or null for nothing. */
    static Result result(Vfx.Theme theme, float temperature, boolean raining, boolean damp) {
        boolean cold = temperature < Seasons.FREEZE;
        return switch (theme) {
            case WATER -> cold ? new Result(SkillWeather.Kind.SNOW, 10, 45, 0) : temperature >= HOT ? new Result(SkillWeather.Kind.VIRGA, 8, 15, 0) : new Result(SkillWeather.Kind.RAIN, 10, 40, 0);
            case FIRE -> raining ? new Result(SkillWeather.Kind.CLEAR, 16, 90, 0) : damp ? new Result(cold ? SkillWeather.Kind.SNOW : SkillWeather.Kind.RAIN, 14, 75, RISE) : null;
            case ICE -> raining ? new Result(SkillWeather.Kind.SNOW, 14, 75, 0) : damp ? new Result(cold ? SkillWeather.Kind.SNOW : SkillWeather.Kind.RAIN, 12, 60, RISE / 2) : null;
            case WIND -> raining ? new Result(SkillWeather.Kind.CLEAR, 14, 45, 0) : null;
            default -> null;
        };
    }

    enum Sight { NONE, RAINBOW, AURORA, STARS, TORNADO, DUST_DEVIL }

    /** What else there is to see. A rainbow also needs a low sun, see {@link #show}. */
    static Sight sight(Vfx.Theme theme, float temperature, boolean raining, boolean thunder, boolean damp, boolean heated, boolean night) {
        return switch (theme) {
            case WIND -> thunder || heated && damp ? Sight.TORNADO : heated ? Sight.DUST_DEVIL : Sight.NONE;
            case WATER -> !night && !raining && temperature >= Seasons.FREEZE && temperature < HOT ? Sight.RAINBOW : Sight.NONE;
            case FIRE -> !night && raining ? Sight.RAINBOW : Sight.NONE;
            case LIGHT, LIGHTNING -> night && !raining && temperature < COOL ? Sight.AURORA : Sight.NONE;
            case DARK, SPACE, GRAVITY -> night && !raining ? Sight.STARS : Sight.NONE;
            default -> Sight.NONE;
        };
    }

    private static void show(ServerLevel l, ServerPlayer p, BlockPos at, Sight what, boolean raining) {
        Vec3 here = Vec3.atBottomCenterOf(at);
        switch (what) {
            case TORNADO, DUST_DEVIL -> Twister.start(p, here.add(p.getLookAngle().multiply(1, 0, 1).scale(8)), what == Sight.DUST_DEVIL);
            case RAINBOW -> {
                // The sun rises in the east (+x) at 0 and stands overhead at 6000. The bow stands opposite, lower the higher the sun.
                double sun = 90 - Math.abs(Math.floorMod(l.getOverworldClockTime(), 24000L) - 6000) / 6000.0 * 90;
                if (sun < 0 || sun > HIGHEST_SUN) return;
                boolean morning = Math.floorMod(l.getOverworldClockTime(), 24000L) < 6000;
                sight(l, here, SpellFx.RAINBOW, raining ? 1200 : 600, new Vec3(morning ? -1 : 1, 0, 0), (float) (sun * .5));
            }
            case AURORA -> sight(l, here, SpellFx.AURORA, 1800, null, 0);
            case STARS -> sight(l, here, SpellFx.STARS, 900, null, 0);
            default -> { }
        }
    }
    /** One of each kind in a wide area, however many people try. */
    private static void sight(ServerLevel l, Vec3 at, int kind, int life, Vec3 dir, float length) {
        if (l.getEntitiesOfClass(SpellFx.class, new net.minecraft.world.phys.AABB(at, at).inflate(96), x -> x.kind() == kind).isEmpty())
            SpellFx.spawn(l, at, kind, 0xffffff, 1, life, dir, length, -1);
    }
    static void clear(ServerLevel l) {
        var old = new java.util.ArrayList<SpellFx>();   // never remove while reading the live list: that can go in circles for ever
        for (var e : l.getAllEntities()) if (e instanceof SpellFx f && f.kind() >= SpellFx.TORNADO && f.kind() <= SpellFx.STARS) old.add(f);
        old.forEach(SpellFx::discard);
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
        Object[][] sights = {{Vfx.Theme.WIND, .8f, true, true, true, false, false, "TORNADO"}, {Vfx.Theme.WIND, .8f, false, false, true, true, false, "TORNADO"}, {Vfx.Theme.WIND, 2f, false, false, false, true, false, "DUST_DEVIL"},
            {Vfx.Theme.WIND, .8f, false, false, true, false, false, "NONE"}, {Vfx.Theme.WATER, .8f, false, false, false, false, false, "RAINBOW"}, {Vfx.Theme.WATER, .8f, false, false, false, false, true, "NONE"},
            {Vfx.Theme.LIGHT, 0f, false, false, false, false, true, "AURORA"}, {Vfx.Theme.LIGHT, .8f, false, false, false, false, true, "NONE"}, {Vfx.Theme.DARK, .8f, false, false, false, false, true, "STARS"}, {Vfx.Theme.DARK, .8f, false, false, false, false, false, "NONE"}};
        for (Object[] c : sights) {
            String got = sight((Vfx.Theme) c[0], (float) c[1], (boolean) c[2], (boolean) c[3], (boolean) c[4], (boolean) c[5], (boolean) c[6]).name();
            if (!got.equals(c[7])) wrong.add(c[0] + " into the sky showed " + got + ", not " + c[7]);
        }
        return wrong;
    }
}
