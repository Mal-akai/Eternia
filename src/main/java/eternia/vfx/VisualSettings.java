package eternia.vfx;

import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.config.ModConfig;
import net.neoforged.neoforge.common.ModConfigSpec;

/**
 * Each player's own choice of how strong Eternia's effects look, kept on their computer (config/eternia-visuals.toml).
 * The page to change it is {@link VisualScreen}. None of it changes what an effect does or how far it reaches.
 */
public final class VisualSettings {
    private VisualSettings() {}

    /** How much is drawn: how many extra sparks and rays, and round how many effects at once. */
    public enum Quality {
        LOW(0, 0), MEDIUM(.5f, 12), HIGH(1, 32), OVERDRIVE(1.6f, 64);
        final float amount; final int shows;
        Quality(float amount, int shows) { this.amount = amount; this.shows = shows; }
    }

    /** How large the messages at the side of the screen are. */
    public enum Size { SMALL, MEDIUM, LARGE }

    static final ModConfigSpec SPEC;
    static final ModConfigSpec.EnumValue<Quality> QUALITY;
    static final ModConfigSpec.EnumValue<Size> MESSAGES;
    static final ModConfigSpec.IntValue BRIGHTNESS, COLOR, FLASH, SHAKE, DISTANCE;
    static final ModConfigSpec.BooleanValue AUTO;
    static {
        var b = new ModConfigSpec.Builder();
        QUALITY = b.comment("How much is drawn. LOW is for slow computers.").defineEnum("quality", Quality.HIGH);
        AUTO = b.comment("Draw less by itself while the game runs below about 30 frames a second.").define("auto", true);
        BRIGHTNESS = b.comment("Percent.").defineInRange("brightness", 100, 25, 150);
        COLOR = b.comment("Percent.").defineInRange("color", 100, 0, 150);
        FLASH = b.comment("Percent. 0 turns full-screen flashes off.").defineInRange("flash", 100, 0, 100);
        SHAKE = b.comment("Percent. 0 turns camera shake off.").defineInRange("shake", 100, 0, 100);
        DISTANCE = b.comment("How many blocks away effects are drawn.").defineInRange("distance", 160, 32, 256);
        MESSAGES = b.comment("How large messages at the side of the screen are.").defineEnum("messages", Size.SMALL);
        SPEC = b.build();
    }

    public static void register(IEventBus bus, ModContainer mod) {
        mod.registerConfig(ModConfig.Type.CLIENT, SPEC, "eternia-visuals.toml");
        if (net.neoforged.fml.loading.FMLEnvironment.getDist() == Dist.CLIENT) VisualScreen.register(mod);
    }

    private static int get(ModConfigSpec.IntValue v) { return SPEC.isLoaded() ? v.get() : v.getDefault(); }
    static Quality quality() { return forced != null ? forced : SPEC.isLoaded() ? QUALITY.get() : Quality.HIGH; }
    static float brightness() { return get(BRIGHTNESS) / 100f; }
    static float color() { return get(COLOR) / 100f; }
    static float flash() { return get(FLASH) / 100f; }
    static float shake() { return get(SHAKE) / 100f; }
    /** 0 for small, 2 for large. */
    public static int messages() { return SPEC.isLoaded() ? MESSAGES.get().ordinal() : 0; }
    static int distance() { return get(DISTANCE); }

    /** For the launch test: a quality by its number, not written down. */
    public static void test(int quality) { forced = Quality.values()[quality]; }
    private static Quality forced;

    // ---- easing off on its own ----
    /** 0 = all of it, 1 = half, 2 = only the plain effect. It takes some time below or above to change, so it never flickers. */
    private static int strain, slow, fine;

    /** Once a second. */
    static void watch(int fps) {
        if (!SPEC.isLoaded() || !AUTO.get() || eternia.world.SkillWeatherClient.anyFrameRate) { strain = 0; return; }
        slow = fps < 28 ? slow + 1 : 0; fine = fps > 42 ? fine + 1 : 0;
        if (slow >= 3 && strain < 2) { strain++; slow = 0; }
        if (fine >= 8 && strain > 0) { strain--; fine = 0; }
    }
    /** How many of the extras to draw, 0 to about 1.6. */
    static float amount() { return strain >= 2 ? 0 : quality().amount / (strain + 1); }
    /** Between the fewest (Effects on Low) and the most (OVERDRIVE) of something the plain effect is made of. */
    static int count(int few, int many) { return Math.round(few + (many - few) * Math.min(1, amount() / 1.6f)); }
    static int shows() { return strain >= 2 ? 0 : quality().shows / (strain + 1); }
}
