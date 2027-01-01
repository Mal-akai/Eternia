package eternia.statue.client;

import com.mojang.blaze3d.platform.NativeImage;
import eternia.statue.Hero;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.resources.Identifier;

/**
 * A player's own skin, carved: each of its pixels becomes one of eight tones of the stone, as light as it was on the skin,
 * with chisel marks, veins and stains over it. Made once for each skin and stone; what the hero holds is painted beside it.
 */
final class StoneSkin {
    private StoneSkin() {}
    /** From the deepest cut to the polished edge, and what the weather leaves in the cuts. Also in tools/generate_statues.py. */
    private static int[] tones(Hero.Material m) {
        return switch (m) {
            case MARBLE -> new int[] {0x6f6a70, 0x8f8a8c, 0xaba5a3, 0xc2bcb6, 0xd5cfc7, 0xe4dfd6, 0xf0ece4, 0xfcfaf4};
            case BRONZE -> new int[] {0x2b1d14, 0x46301c, 0x624425, 0x80592d, 0x9c7138, 0xb98b48, 0xd3a962, 0xeccb8a};
            case SANDSTONE -> new int[] {0x6d4f35, 0x8a6845, 0xa68257, 0xbd9a6a, 0xd0b07e, 0xdfc495, 0xecd7ae, 0xf7e9ca};
            case IRON -> new int[] {0x15161b, 0x22242b, 0x31343d, 0x434752, 0x575c69, 0x6f7584, 0x8c93a3, 0xb3bac8};
            case OAK -> new int[] {0x35210f, 0x4d3218, 0x664422, 0x7e572d, 0x966b3a, 0xad8149, 0xc2995e, 0xd8b57c};
            case SLATE -> new int[] {0x23282f, 0x333a43, 0x454e59, 0x586370, 0x6d7a88, 0x8693a1, 0xa3afbb, 0xc8d1d9};
            case STONE -> new int[] {0x3f3e3d, 0x56554f, 0x6b6a63, 0x807f77, 0x94938b, 0xa8a79f, 0xbdbcb4, 0xd6d5cd}; };
    }
    private static int stain(Hero.Material m) { return switch (m) { case MARBLE -> 0xa89a7c; case BRONZE -> 0x5fa08a; case SANDSTONE -> 0x8f5f3e; case IRON -> 0x8a4f2c; case OAK -> 0x3b2a1a; case SLATE -> 0x8f9a68; case STONE -> 0x6f8050; }; }

    private record Key(Identifier skin, Hero.Material stone) {}
    private static final Map<Key, Identifier> MADE = new HashMap<>();
    private static final int MOST = 96;
    static void clear() { var all = Minecraft.getInstance().getTextureManager(); MADE.values().forEach(all::release); MADE.clear(); }

    /** The carved skin, or null while the skin itself is still on its way. */
    static Identifier of(Identifier skin, Hero.Material stone) {
        var key = new Key(skin, stone); var done = MADE.get(key); if (done != null) return done;
        try (var from = read(skin); var mark = open(Identifier.fromNamespaceAndPath("eternia", "textures/entity/statue/" + stone.getSerializedName() + ".png"))) {
            if (from == null || mark == null) return null;
            if (MADE.size() >= MOST) clear();
            var id = Identifier.fromNamespaceAndPath("eternia", "statue/" + stone.getSerializedName() + "/" + Integer.toHexString(skin.hashCode()));
            Minecraft.getInstance().getTextureManager().register(id, new DynamicTexture(id::toString, carve(from, mark, stone)));
            MADE.put(key, id); return id;
        } catch (java.io.IOException e) { return null; }
    }
    private static NativeImage open(Identifier id) throws java.io.IOException { var r = Minecraft.getInstance().getResourceManager().getResource(id); if (r.isEmpty()) return null; try (var in = r.get().open()) { return NativeImage.read(in); } }
    /** Skins of players were downloaded and lie in memory; the nine of the game itself are files. */
    private static NativeImage read(Identifier skin) throws java.io.IOException {
        var file = open(skin); if (file != null) return file;
        if (!(Minecraft.getInstance().getTextureManager().getTexture(skin) instanceof DynamicTexture t) || t.getPixels() == null) return null;
        var p = t.getPixels(); var out = new NativeImage(p.getWidth(), p.getHeight(), false); out.copyFrom(p); return out;
    }
    private static float light(int c) { return ((c >> 16 & 255) * .3f + (c >> 8 & 255) * .59f + (c & 255) * .11f) / 255; }

    private static NativeImage carve(NativeImage skin, NativeImage mark, Hero.Material stone) {
        int[] tones = tones(stone); int stain = stain(stone); var out = new NativeImage(128, 64, true);
        // Dark skins and pale ones both use the whole range of the stone.
        var all = new java.util.ArrayList<Float>(); for (int x = 0; x < 64; x++) for (int y = 0; y < 64; y++) if ((skin.getPixel(x, y) >>> 24) > 127) all.add(light(skin.getPixel(x, y)));
        all.sort(null); float lo = all.isEmpty() ? 0 : all.get(all.size() / 25), hi = all.isEmpty() ? 1 : all.get(all.size() - 1 - all.size() / 25), wide = Math.max(.22f, hi - lo); lo = Math.min(lo, (lo + hi) / 2 - wide / 2);
        for (int y = 0; y < 64; y++) for (int x = 0; x < 64; x++) {
            int c = skin.getPixel(x, y); if ((c >>> 24) < 128) continue;
            float v = (light(c) - lo) / wide;
            // A cut beside a lighter pixel gets a shadow, so that eyes, belts and hems look carved and not painted.
            float above = y > 0 && (skin.getPixel(x, y - 1) >>> 24) > 127 ? light(skin.getPixel(x, y - 1)) : light(c), left = x > 0 && (skin.getPixel(x - 1, y) >>> 24) > 127 ? light(skin.getPixel(x - 1, y)) : light(c);
            v = .3f + .46f * Math.clamp(v, 0f, 1f) + .55f * Math.clamp((light(c) - above) * .7f + (light(c) - left) * .3f, -.35f, .35f);
            int m = mark.getPixel(x, y); v += ((m >> 16 & 255) - 128) / 255f;
            int tone = tones[Math.clamp((int) (v * 8), 0, 7)]; float s = (m >> 8 & 255) / 255f;
            if (s > 0) tone = mix(tone, scale(stain, .55f + .6f * Math.clamp(v, 0f, 1f)), s);
            out.setPixel(x, y, 0xff000000 | tone);
        }
        for (int y = 0; y < 64; y++) for (int x = 64; x < 128; x++) out.setPixel(x, y, mark.getPixel(x, y));
        return out;
    }
    private static int scale(int c, float f) { return Math.min(255, (int) ((c >> 16 & 255) * f)) << 16 | Math.min(255, (int) ((c >> 8 & 255) * f)) << 8 | Math.min(255, (int) ((c & 255) * f)); }
    private static int mix(int a, int b, float t) { int o = 0; for (int i = 0; i < 24; i += 8) o |= (int) ((a >> i & 255) * (1 - t) + (b >> i & 255) * t) << i; return o; }
}
