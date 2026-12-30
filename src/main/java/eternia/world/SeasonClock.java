package eternia.world;

import net.minecraft.world.level.biome.Biome;

import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.Set;

/**
 * The season's temperature shift, shared with vanilla through a tiny Biome hook (BiomeTemperatureMixin), so that the
 * game itself agrees with the Living World: winter rain falls as snow, vanilla snow and ice form, and spring melts them.
 * Server and client hold separate biome objects, so each side keeps its own set of overworld biomes and its own offset.
 * Only overworld biomes shift; the Nether and the End never have seasons.
 */
public final class SeasonClock {
    private SeasonClock() {}
    public static final Set<Biome> SERVER = Collections.newSetFromMap(new IdentityHashMap<>()), CLIENT = Collections.newSetFromMap(new IdentityHashMap<>());
    public static volatile float serverOffset, clientOffset;
    public static volatile boolean serverCapital,clientCapital;
    public static float temperature(Biome b,net.minecraft.core.BlockPos p,float value){
        boolean server=SERVER.contains(b),client=CLIENT.contains(b);
        float temp=value+offset(b);
        if(server?serverCapital:client&&clientCapital){temp+=1.4f*eternia.city.CityPlan.warmth(p.getX(),p.getZ());if(eternia.city.CityPlan.warm(p.getX(),p.getZ()))temp=Math.max(.8f,temp);}
        return temp;
    }
    /** Client-side look: 0 spring, 1 summer, 2 autumn, 3 winter; progress through it; climate event ordinal. */
    public static volatile int clientSeason = 0, clientClimate = 0;
    public static volatile float clientProgress = 0;
    /** For the Codex World page: day of the season, time left on a climate event, the fault under the player, activity bits. */
    public static volatile int clientDay = 1, clientFault = 0, clientFaultEdge = 9999, clientActivity = 0;
    public static volatile long clientClimateLeft = 0;
    public static volatile String clientInfluence = "";
    public static volatile int clientSoil = -1;
    public static volatile int clientBody = 0;

    public static float offset(Biome b) {
        if (SERVER.contains(b)) return serverOffset;
        if (CLIENT.contains(b)) return clientOffset;
        return 0f;
    }

    static int mix(int a, int b, float t) {
        t = Math.max(0, Math.min(1, t));
        int r = (int) ((a >> 16 & 255) * (1 - t) + (b >> 16 & 255) * t), g = (int) ((a >> 8 & 255) * (1 - t) + (b >> 8 & 255) * t), bl = (int) ((a & 255) * (1 - t) + (b & 255) * t);
        return a & 0xff000000 | r << 16 | g << 8 | bl;
    }

    /** How much of a season's look shows: it builds through the first third, holds, then hands over at the end. */
    static float strength(int season) {
        float p = clientProgress, here = Math.min(1f, p * 3f);
        return clientSeason == season ? here : (clientSeason + 3) % 4 == season ? Math.max(0f, 1f - p * 3f) : 0f;
    }

    /** Leaves: autumn turns them amber and red, winter dulls them, spring is fresh. */
    public static int foliage(int color) {
        color = mix(color, 0xd87a2a, .6f * strength(2));
        color = mix(color, 0x8a8a6a, .35f * strength(3));
        color = mix(color, 0x7ad84a, .12f * strength(0));
        if (clientClimate == Disasters.Climate.HEATWAVE.ordinal() || clientClimate == Disasters.Climate.DROUGHT.ordinal()) color = mix(color, 0xa89050, .4f);
        return color;
    }

    /** Grass: straw-coloured in winter and in heat or drought, bright in spring. */
    public static int grass(int color) {
        color = mix(color, 0xa8a070, .4f * strength(3));
        color = mix(color, 0xb89a4a, .2f * strength(2));
        color = mix(color, 0x6ad040, .12f * strength(0));
        if (clientClimate == Disasters.Climate.HEATWAVE.ordinal() || clientClimate == Disasters.Climate.DROUGHT.ordinal()) color = mix(color, 0xc0a050, .45f);
        return color;
    }
}
