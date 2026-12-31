package eternia.folk.client;

import com.mojang.blaze3d.platform.NativeImage;
import eternia.folk.Look;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.resources.Identifier;

/** Paints one skin for every look out of the layers in textures/entity/citizen, the first time it is seen. */
final class Wardrobe {
    private Wardrobe() {}
    private static final int W = 128, H = 64, WHITE = 0xffffff;
    private static final Map<String, int[]> LAYERS = new HashMap<>();
    private static final Map<Integer, Identifier> SKINS = new HashMap<>();

    static void clear() {
        var textures = Minecraft.getInstance().getTextureManager();
        SKINS.values().forEach(textures::release);
        SKINS.clear(); LAYERS.clear();
    }
    /** Set on a look: eyes shut. */
    static final int ASLEEP = 1 << 30;
    static Identifier skin(int packed) { return SKINS.computeIfAbsent(packed, Wardrobe::sew); }

    private static Identifier sew(int packed) {
        var look = Look.of(packed);
        int[] out = new int[W * H];
        int hair = Look.COLOURS[look.colour()];
        String suit = Look.SUITS[look.suit()];
        put(out, "skin", Look.SKINS[look.skin()]); if ((packed & ASLEEP) == 0) { put(out, "eyes", WHITE); put(out, "iris", Look.EYES[look.eyes()]); } put(out, "brows", hair);
        put(out, "hair_" + Look.HAIR[look.hair()], hair);
        if (look.beard() > 0) put(out, "beard_" + Look.BEARDS[look.beard()], hair);
        put(out, "dye_" + suit, Look.DYES[look.dye()]); put(out, "cloth_" + suit, WHITE);
        if (look.badge() > 0) put(out, "badge_" + Look.BADGES[look.badge()], WHITE);
        var img = new NativeImage(W, H, true);
        for (int i = 0; i < out.length; i++) img.setPixel(i % W, i / W, out[i]);
        var id = Identifier.fromNamespaceAndPath("eternia", "citizen/" + Integer.toHexString(packed));
        Minecraft.getInstance().getTextureManager().register(id, new DynamicTexture(id::toString, img));
        return id;
    }
    /** Lays a layer over what is there, its grey multiplied by {@code tint}. */
    private static void put(int[] out, String name, int tint) {
        int[] in = LAYERS.computeIfAbsent(name, Wardrobe::read);
        for (int i = 0; i < in.length; i++) {
            int a = in[i] >>> 24;
            if (a < 128) continue;   // the model is cut out: a pixel is there or it is not
            out[i] = 0xff000000 | mul(in[i] >> 16, tint >> 16) << 16 | mul(in[i] >> 8, tint >> 8) << 8 | mul(in[i], tint);
        }
    }
    private static int mul(int a, int b) { return (a & 255) * (b & 255) / 255; }
    private static int[] read(String name) {
        int[] out = new int[W * H];
        try (var in = Minecraft.getInstance().getResourceManager().open(Identifier.fromNamespaceAndPath("eternia", "textures/entity/citizen/" + name + ".png")); var img = NativeImage.read(in)) {
            for (int i = 0; i < out.length; i++) out[i] = img.getPixel(i % W * img.getWidth() / W, i / W * img.getHeight() / H);
        } catch (java.io.IOException e) { throw new java.io.UncheckedIOException(e); }
        return out;
    }
}
