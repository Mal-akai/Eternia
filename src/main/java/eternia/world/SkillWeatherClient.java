package eternia.world;

import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ParticleStatus;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.levelgen.Heightmap;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;

/**
 * What skill weather looks like: a few snowflakes or embers in the area, about {@link #MOST} in the air at most,
 * however many areas there are. The Particles video setting is obeyed (Decreased halves it, Minimal shows none), and a
 * computer that is short on frames gets fewer or none. Rain that is already falling turns to snow over an ice area and
 * stops over a fire area: it is swapped or removed, never added.
 */
@EventBusSubscriber(modid = "eternia", value = Dist.CLIENT)
public final class SkillWeatherClient {
    private SkillWeatherClient() {}

    /** Flakes or embers in the air at once (on average), how far away they are drawn, and the frame rates where they thin out and stop. */
    static final int MOST = 24, REACH = 28, FEW_FRAMES = 40, NO_FRAMES = 25;
    /** No flake or ember starts nearer to the eyes than this. */
    private static final int CLOSE = 3;
    /** Average life in ticks of a flake and of an ember, to turn a number in the air into a number a tick. */
    private static final double FLAKE = 32, EMBER = 20;

    private record Area(int x, int y, int z, int radius, SkillWeather.Kind kind, long until) {
        boolean covers(int px, int py, int pz) { long dx = px - x, dz = pz - z; return dx * dx + dz * dz <= radius * radius && Math.abs(py - y) <= radius + 16; }
    }
    private static volatile Area[] areas = {};
    private static ClientLevel level;
    private static double owed;
    /** Set while filming, where the software renderer is always short on frames. */
    public static boolean anyFrameRate;
    /** Flakes and embers made since the game started, for the launch test. */
    public static int made;

    static void receive(SkillWeather.Sync s) {
        long now = System.currentTimeMillis();
        level = Minecraft.getInstance().level;
        areas = s.spots().stream().map(x -> new Area(x.at().getX(), x.at().getY(), x.at().getZ(), x.radius(), SkillWeather.Kind.values()[Math.clamp(x.kind(), 0, 1)], now + x.msLeft())).toArray(Area[]::new);
    }

    /** What falls here instead of what the biome says. Costs one empty-array check when no skill weather is near. */
    public static Biome.Precipitation falling(int x, int y, int z, Biome.Precipitation was) {
        Area[] all = areas;
        if (all.length == 0 || was == Biome.Precipitation.NONE) return was;
        for (int i = all.length - 1; i >= 0; i--) if (all[i].covers(x, y, z) && all[i].until > System.currentTimeMillis())
            return all[i].kind == SkillWeather.Kind.ICE ? Biome.Precipitation.SNOW : Biome.Precipitation.NONE;
        return was;
    }

    /** How many may be in the air: the video setting and the frame rate both lower it. */
    static int most(ParticleStatus setting, int fps) {
        if (setting == ParticleStatus.MINIMAL || fps < NO_FRAMES) return 0;
        return MOST / (setting == ParticleStatus.DECREASED ? 2 : 1) / (fps < FEW_FRAMES ? 2 : 1);
    }

    @SubscribeEvent static void tick(ClientTickEvent.Post e) {
        if (areas.length == 0) return;
        var mc = Minecraft.getInstance();
        if (mc.level == null || mc.level != level) { areas = new Area[0]; return; }
        if (mc.isPaused()) return;
        long now = System.currentTimeMillis();
        var eye = mc.gameRenderer.mainCamera().position();
        Area pick = null; int near = 0;
        var random = mc.level.getRandom();
        for (Area a : areas) {
            double reach = a.radius + REACH, dx = eye.x - a.x, dz = eye.z - a.z;
            if (a.until > now && dx * dx + dz * dz < reach * reach && random.nextInt(++near) == 0) pick = a;   // the areas share one allowance
        }
        if (pick == null) return;
        boolean ice = pick.kind == SkillWeather.Kind.ICE;
        if (ice && mc.level.getRainLevel(1) > .2f) return;   // real snow is falling here already
        double fade = Math.min(1, (pick.until - now) / 8000.0);
        owed += most(mc.options.particles().get(), anyFrameRate ? 60 : mc.getFps()) * (ice ? 1 : .6) * fade / (ice ? FLAKE : EMBER);
        for (; owed >= 1; owed--) {
            double a = random.nextDouble() * Math.PI * 2, r = pick.radius * Math.sqrt(random.nextDouble()), x = pick.x + .5 + Math.cos(a) * r, z = pick.z + .5 + Math.sin(a) * r;
            int ground = mc.level.getHeight(Heightmap.Types.MOTION_BLOCKING, (int) Math.floor(x), (int) Math.floor(z));
            if (Math.abs(ground - pick.y) > pick.radius || eye.distanceToSqr(x, ground, z) > REACH * REACH) continue;
            if (eye.distanceToSqr(x, eye.y, z) < CLOSE * CLOSE) continue;   // nothing right in front of the face
            if (ice) mc.level.addParticle(ParticleTypes.SNOWFLAKE, x, ground + 1 + random.nextDouble() * 3.5, z, 0, -.02, 0);
            else {
                if (!mc.level.getFluidState(new BlockPos((int) Math.floor(x), ground - 1, (int) Math.floor(z))).isEmpty()) continue;   // no embers out of water
                var ember = mc.particleEngine.createParticle(ParticleTypes.SMALL_FLAME, x, ground + .1 + random.nextDouble() * .6, z, (random.nextDouble() - .5) * .02, .03 + random.nextDouble() * .03, (random.nextDouble() - .5) * .02);
                if (ember != null) ember.scale(.6f);
            }
            made++;
        }
    }
}
