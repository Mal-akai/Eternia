package eternia.vfx;

import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.renderpearl.api.pipeline.BlendFunction;
import com.mojang.renderpearl.api.pipeline.ColorTargetState;
import com.mojang.renderpearl.api.pipeline.CompareOp;
import com.mojang.renderpearl.api.pipeline.DepthStencilState;
import com.mojang.renderpearl.api.pipeline.PrimitiveTopology;
import com.mojang.renderpearl.api.pipeline.RenderPipeline;
import java.util.function.Function;
import net.minecraft.client.renderer.BindGroupLayouts;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.renderer.rendertype.RenderSetup;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Util;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.ModList;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RegisterRenderPipelinesEvent;

/**
 * How glowing effects are drawn, and how strong their colours are. Every effect asks here, so all of them follow the
 * player's settings ({@link VisualSettings}).
 *
 * <p>The game's own "eyes" drawing covers what is behind it like paint, so light looked flat. Here light is added to the
 * scene, and the colour also covers a part of it ({@link #COVER}), without which colours wash out against a bright sky.
 */
@EventBusSubscriber(modid = "eternia", value = Dist.CLIENT)
public final class Glow {
    private Glow() {}
    private static final float COVER = .6f;

    private static final RenderPipeline PIPELINE = pipeline("glow", COVER, false), ART = pipeline("glow_art", .5f, false), SOLID = pipeline("glow_art", .5f, true), CEL = pipeline("glow_art", .5f, false, true), CEL_SOLID = pipeline("glow_art", .5f, true, true), PIXELS = pipeline("glow_art", .5f, false, "PIXEL"), PIXELS_SOLID = pipeline("glow_art", .5f, true, "PIXEL");
    private static RenderPipeline pipeline(String name, float cover, boolean solid) { return pipeline(name, cover, solid, null); }
    private static RenderPipeline pipeline(String name, float cover, boolean solid, boolean cel) { return pipeline(name, cover, solid, cel ? "CEL" : null); }
    private static RenderPipeline pipeline(String name, float cover, boolean solid, String style) { var made = RenderPipeline.builder()
        .withLocation(Identifier.fromNamespaceAndPath("eternia", "pipeline/" + name + (style == null ? "" : "_" + style.toLowerCase(java.util.Locale.ROOT)) + (solid ? "_solid" : "")))
        .withBindGroupLayout(BindGroupLayouts.GLOBALS).withBindGroupLayout(BindGroupLayouts.PROJECTION)
        .withBindGroupLayout(BindGroupLayouts.DYNAMIC_TRANSFORMS).withBindGroupLayout(BindGroupLayouts.FOG)
        .withBindGroupLayout(BindGroupLayouts.SAMPLER0)
        .withVertexShader("core/entity").withFragmentShader(Identifier.fromNamespaceAndPath("eternia", "core/" + name))
        .withShaderDefine("EMISSIVE").withShaderDefine("NO_OVERLAY").withShaderDefine("NO_CARDINAL_LIGHTING").withShaderDefine("COVER", cover)
        .withVertexBinding(0, DefaultVertexFormat.ENTITY).withPrimitiveTopology(PrimitiveTopology.QUADS)
        .withColorTargetState(solid ? new ColorTargetState(java.util.Optional.empty(), com.mojang.renderpearl.api.GpuFormat.RGBA8_UNORM, ColorTargetState.WRITE_NONE) : new ColorTargetState(BlendFunction.TRANSLUCENT_PREMULTIPLIED_ALPHA))
        .withDepthStencilState(new DepthStencilState(CompareOp.GREATER_THAN_OR_EQUAL, solid));
        if (style != null) made = made.withShaderDefine(style);
        return (solid ? made.withShaderDefine("SOLID") : made).build(); }

    private static final Function<Identifier, RenderType> TYPES = types("eternia_glow", PIPELINE), ARTS = types("eternia_glow_art", ART), SOLIDS = types("eternia_glow_solid", SOLID), CELS = types("eternia_glow_cel", CEL), CEL_SOLIDS = types("eternia_glow_cel_solid", CEL_SOLID), PIXEL_ARTS = types("eternia_glow_pixel", PIXELS), PIXEL_SOLIDS = types("eternia_glow_pixel_solid", PIXELS_SOLID);
    /** Pictures in true pixels, a tone to each ({@code tools/pixel_art.py}). */
    private static final java.util.Set<String> PIXEL = java.util.stream.Stream.of("fire_0", "fire_1", "boom_0", "boom_1", "splash", "shock", "beam", "rock", "surge", "dust", "spray", "wisp", "flare", "pulse", "spiral", "orbit", "rift", "splat", "petals", "puff", "hit", "swirl", "slash", "frost", "static", "gust", "bolt", "zap", "ice", "shaft", "flow", "gale", "grit", "zone", "path").map(n -> "textures/fx/art/" + n + ".png").collect(java.util.stream.Collectors.toSet());
    private static boolean pixel(Identifier tex) { return PIXEL.contains(tex.getPath()); }
    /** The painted pictures are drawn like a cartoon, in flat tones with an outline; only the fine lines of magic circles, seals and cracks are pure light. */
    private static boolean cel(Identifier tex) { String p = tex.getPath(); return p.contains("fx/art/") && !p.contains("art/circle") && !p.contains("art/seals") && !p.contains("art/cracks"); }
    private static Function<Identifier, RenderType> types(String name, RenderPipeline pipeline) { return Util.memoize(tex -> RenderType.create(name,
        RenderSetup.builder(pipeline).setOitPipelines(RenderPipelines.OIT_EYES).withTexture("Sampler0", tex).createRenderSetup())); }
    /** Shader packs swap out the game's own drawing and may not know ours, so with one of their loaders the game's is used. */
    private static final boolean PLAIN = ModList.get().isLoaded("iris") || ModList.get().isLoaded("oculus");

    @SubscribeEvent static void register(RegisterRenderPipelinesEvent e) { e.registerPipeline(PIPELINE); e.registerPipeline(ART); e.registerPipeline(SOLID); e.registerPipeline(CEL); e.registerPipeline(CEL_SOLID); e.registerPipeline(PIXELS); e.registerPipeline(PIXELS_SOLID); }

    /** The way to draw this picture in this colour. Dark colours cannot be made of light, so those are painted. */
    static RenderType type(Identifier tex, int rgb) {
        return PLAIN || Math.max(Math.max(rgb >> 16 & 255, rgb >> 8 & 255), rgb & 255) < 0x70 ? RenderTypes.eyes(tex) : TYPES.apply(tex);
    }
    /** The way to draw a painted picture ({@link FxArt}), in which grey is heat; it paints dark tones by itself. */
    static RenderType art(Identifier tex) { return PLAIN ? RenderTypes.eyes(tex) : pixel(tex) ? PIXEL_ARTS.apply(tex) : cel(tex) ? CELS.apply(tex) : ARTS.apply(tex); }
    /**
     * Draws a painted picture, then marks its thick parts as standing in front of what comes after it: the game draws its
     * clouds last, and they would show through fire and rock. Improved Transparency sorts that out by itself.
     */
    static void solid(net.minecraft.client.renderer.SubmitNodeCollector out, com.mojang.blaze3d.vertex.PoseStack pose, Identifier tex, net.minecraft.client.renderer.SubmitNodeCollector.CustomGeometryRenderer draw) {
        out.submitCustomGeometry(pose, art(tex), draw);
        if (!PLAIN && !net.minecraft.client.Minecraft.getInstance().options.improvedTransparency().get()) out.order(1).submitCustomGeometry(pose, (pixel(tex) ? PIXEL_SOLIDS : cel(tex) ? CEL_SOLIDS : SOLIDS).apply(tex), draw);
    }
    static RenderType type(Identifier tex) { return type(tex, 0xffffff); }

    /**
     * The same colour, stronger: more saturated and brighter, as far as the player's settings go. Greys, whites and
     * the near-black of Darkness keep their character: they gain light but no colour.
     */
    public static int vivid(int rgb) { return vivid(rgb, VisualSettings.color(), VisualSettings.brightness()); }

    static int vivid(int rgb, float color, float light) {
        float r = (rgb >> 16 & 255) / 255f, g = (rgb >> 8 & 255) / 255f, b = (rgb & 255) / 255f;
        float hi = Math.max(r, Math.max(g, b)), lo = Math.min(r, Math.min(g, b));
        if (hi <= 0) return rgb;
        float s = (hi - lo) / hi;
        boolean dark = hi < .5f && s < .3f;
        // Up to 1 the slider goes from grey to the colour as designed (1 = the vivid look); above it, further still.
        float want = s < .08f ? s : color <= 1 ? s * color + (1 - s) * .5f * Math.max(0, color * 2 - 1) * Math.min(1, s * 2.5f) : Math.min(1, s + (1 - s) * Math.min(1, .5f * color) * Math.min(1, s * 2.5f));
        float v = dark ? hi : light >= 1 ? hi + (1 - hi) * Math.min(1, .65f + (light - 1) * .7f) : (hi + (1 - hi) * .65f) * (.4f + .6f * light);
        float k = s <= 0 ? 0 : want / s;
        return part(hi, r, k, v) << 16 | part(hi, g, k, v) << 8 | part(hi, b, k, v);
    }
    private static int part(float hi, float c, float k, float v) { return Math.clamp(Math.round((1 - (1 - c / hi) * k) * v * 255), 0, 255); }

    /** The colour of the edges and the far glow: deeper, and turned a little round the colour wheel, as anime shades light. */
    static int deep(int rgb) {
        int r = rgb >> 16 & 255, g = rgb >> 8 & 255, b = rgb & 255;
        int hi = Math.max(r, Math.max(g, b)), lo = Math.min(r, Math.min(g, b));
        if (hi - lo < 24) return rgb;
        // The middle channel falls: orange turns red, yellow orange, sky blue royal blue, pink magenta.
        int mid = r + g + b - hi - lo, low = (int) (lo * .55f), less = (int) (lo * .55f + (mid - lo) * .62f);
        return pick(r, hi, lo, low, less) << 16 | pick(g, hi, lo, low, less) << 8 | pick(b, hi, lo, low, less);
    }
    private static int pick(int c, int hi, int lo, int low, int less) { return c == hi ? hi : c == lo ? low : less; }

    /** Launch check: every element comes out at least as bright as its rule says and still its own colour, and the settings do something. */
    public static String test() {
        var b = new StringBuilder(); var seen = new java.util.HashMap<Integer, String>();
        for (var t : eternia.power.Vfx.Theme.values()) {
            if (t == eternia.power.Vfx.Theme.TAO || t == eternia.power.Vfx.Theme.NATURE) continue;
            int was = eternia.power.Vfx.color(t), now = vivid(was, 1, 1); float[] x = java.awt.Color.RGBtoHSB(was >> 16 & 255, was >> 8 & 255, was & 255, null), y = java.awt.Color.RGBtoHSB(now >> 16 & 255, now >> 8 & 255, now & 255, null);
            float turn = Math.abs(x[0] - y[0]);
            if (y[1] < x[1] - .02f || y[2] < x[2] - .02f) b.append(" [").append(t).append(" got duller]");
            if (x[1] > .1f && Math.min(turn, 1 - turn) > .02f) b.append(" [").append(t).append(" changed colour]");
            String same = seen.put(now, t.name()); if (same != null) b.append(" [").append(t).append(" looks like ").append(same).append(']');
        }
        if (vivid(0x4c4756, 1, 1) != 0x4c4756 && (vivid(0x4c4756, 1, 1) >> 8 & 255) > 0x60) b.append(" [darkness lights up]");
        int grey = vivid(0xff5a14, 0, 1); if ((grey >> 16 & 255) - (grey & 255) > 3) b.append(" [no colour still has colour]");
        if ((vivid(0xff5a14, 1, .25f) >> 16 & 255) > 200) b.append(" [turned down is still bright]");
        return b.isEmpty() ? "OK" : "FAILED" + b;
    }

    static int mix(int a, int b, float k) {
        int out = 0;
        for (int s = 0; s <= 16; s += 8) out |= Math.round((a >> s & 255) * (1 - k) + (b >> s & 255) * k) << s;
        return out;
    }
}
