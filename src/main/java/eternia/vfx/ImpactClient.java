package eternia.vfx;

import eternia.port.PortGui;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.Identifier;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RenderGuiLayerEvent;
import net.neoforged.neoforge.client.event.ViewportEvent;
import net.neoforged.neoforge.client.gui.VanillaGuiLayers;

/**
 * Client half of {@link ImpactFrame}. Timeline (real time, so it is the same at any frame rate):
 * 0-45 ms a tinted white flash; 45-130 ms a near-black frame with white speed lines bursting from the centre;
 * then everything fades by 260 ms. The camera shakes for 320 ms, hardest at the start. Honours the vanilla
 * "Screen Effect Scale" (distortion) option and the flash and shake settings of {@link VisualSettings}.
 */
@EventBusSubscriber(modid = "eternia", value = Dist.CLIENT)
public final class ImpactClient {
    private ImpactClient() {}
    static final Identifier LINES = Identifier.fromNamespaceAndPath("eternia", "textures/fx/speed_lines.png");
    static long start = -1; static int strength, rgb; static float angle;

    /** The clock screen effects run on; the launch test's film slows it down together with the game. */
    public static java.util.function.LongSupplier clock = System::nanoTime;

    public static void receive(ImpactFrame f) {
        if (f.strength() <= 0) { bump = clock.getAsLong(); push = 1.3f; return; }
        start = clock.getAsLong(); strength = f.strength(); rgb = f.rgb() & 0xffffff;
        angle = (float) (Math.random() * Math.PI * 2);
    }

    private static long bump = -1; private static float push;
    /** Something big went off there: the camera of anyone near shakes, less the further away they are. */
    static void nudge(net.minecraft.world.phys.Vec3 at, float strong) {
        var me = Minecraft.getInstance().player; if (strong <= 0 || me == null) return;
        float now = strong * (float) Math.max(0, 1 - me.position().distanceTo(at) / 28);
        long time = clock.getAsLong(); float left = bump < 0 ? 0 : push * (float) Math.max(0, 1 - (time - bump) / 4.2e8);
        if (now > left) { push = now; bump = time; }
    }

    static float ms() { return start < 0 ? 1e9f : (clock.getAsLong() - start) / 1e6f; }

    static double scale() { return Minecraft.getInstance().options.screenEffectScale().get(); }

    @SubscribeEvent
    public static void overlay(RenderGuiLayerEvent.Post e) {
        if (!e.getName().equals(VanillaGuiLayers.HOTBAR)) return;
        float t = ms(); double s = scale() * VisualSettings.flash();
        if (t > 260 || s <= 0) return;
        var g = e.getGuiGraphics();
        int w = g.guiWidth(), h = g.guiHeight();
        float k = (float) s * (0.55f + 0.15f * strength);
        if (t < 45) {
            int a = (int) (255 * Math.min(0.85f, k));
            int c = mix(rgb, 0xffffff, 0.6f);
            g.fill(0, 0, w, h, (a << 24) | c);
        } else if (t < 130 && strength >= 2) {
            g.fill(0, 0, w, h, ((int) (235 * Math.min(1f, k)) << 24));
            int size = Math.max(w, h) * 2;
            PortGui.blitTint(g, LINES, w / 2 - size / 2, h / 2 - size / 2, 0, 0, size, size, size, size, 0xffffffff);
        } else {
            float fade = 1f - (t - (strength >= 2 ? 130 : 45)) / (260f - (strength >= 2 ? 130 : 45));
            int a = (int) (140 * Math.max(0, fade) * Math.min(1f, k));
            g.fill(0, 0, w, h, (a << 24) | rgb);
        }
    }

    @SubscribeEvent
    public static void shake(ViewportEvent.ComputeCameraAngles e) {
        float t = ms(), n = (clock.getAsLong() - bump) / 1e6f; double s = scale() * VisualSettings.shake();
        float amp = t > 320 ? 0 : (float) (s * strength * 1.6 * (1 - t / 320f) * (1 - t / 320f));
        if (bump >= 0 && n < 420) { float soft = (float) s * push * (1 - n / 420) * (1 - n / 420); if (soft > amp) { amp = soft; t = n; } }
        if (amp <= .001f) return;
        float phase = t * 0.09f;
        e.setPitch(e.getPitch() + amp * (float) Math.sin(phase * 1.7 + angle));
        e.setYaw(e.getYaw() + amp * 0.8f * (float) Math.cos(phase * 1.3 + angle));
        e.setRoll(e.getRoll() + amp * 0.6f * (float) Math.sin(phase * 2.3));
    }

    static int mix(int a, int b, float f) {
        int r = (int) (((a >> 16) & 255) * (1 - f) + ((b >> 16) & 255) * f), g = (int) (((a >> 8) & 255) * (1 - f) + ((b >> 8) & 255) * f), bl = (int) ((a & 255) * (1 - f) + (b & 255) * f);
        return (r << 16) | (g << 8) | bl;
    }
}
