package eternia.folk.client;

import com.mojang.blaze3d.platform.NativeImage;
import eternia.folk.Look;
import eternia.look.Gene;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.player.PlayerSkin;

/** Paints one skin for every look out of the layers in textures/entity/citizen, the first time it is seen. */
final class Wardrobe {
    private Wardrobe() {}
    private static final int W = 128, H = 64, WHITE = 0xffffff;
    private static final Map<String, int[]> LAYERS = new HashMap<>();
    private static final Map<Long, Identifier> SKINS = new HashMap<>();

    static void clear() {
        var textures = Minecraft.getInstance().getTextureManager();
        SKINS.values().forEach(textures::release);
        PLAYERS.values().forEach(s -> textures.release(s.body().texturePath()));
        GLOWS.values().forEach(textures::release); PLAYER_GLOWS.values().forEach(textures::release);
        SKINS.clear(); PLAYERS.clear(); GLOWS.clear(); PLAYER_GLOWS.clear(); LAYERS.clear();
    }
    private static final Map<Long, PlayerSkin> PLAYERS = new HashMap<>();
    private static final Map<Long, Identifier> GLOWS = new HashMap<>(), PLAYER_GLOWS = new HashMap<>();
    /** The same look as a skin for a player's own model: the left half, which is laid out like any skin. Capes stay whose they are. */
    static PlayerSkin player(long key, PlayerSkin own) {
        var s = PLAYERS.computeIfAbsent(key, k -> {
            var id = keep("character", k, paint(k), H);
            if (shines()) PLAYER_GLOWS.put(k, keep("character_glow", k, glow, H));
            return new PlayerSkin(new net.minecraft.core.ClientAsset.ResourceTexture(id, id), null, null, net.minecraft.world.entity.player.PlayerModelType.WIDE, true);
        });
        return own.cape() == null && own.elytra() == null ? s : new PlayerSkin(s.body(), own.cape(), own.elytra(), s.model(), true);
    }
    /** Set on a look: eyes shut. */
    static final int ASLEEP = 1 << 30;
    /** Set on a look: a zombie. Green skin, dead eyes, worn and dirty clothes. */
    static final int UNDEAD = 1 << 29;
    /** A skin by its key: a packed {@link Look}, and above it what the person was born with, see {@link Gene}. */
    static Identifier skin(long key) { return SKINS.computeIfAbsent(key, Wardrobe::sew); }
    /** The parts of a skin that shine in the dark, or null for nearly everyone. */
    static Identifier glow(long key) { skin(key); return GLOWS.get(key); }
    static Identifier playerGlow(long key) { return PLAYER_GLOWS.get(key); }

    private static Identifier keep(String folder, long key, int[] all, int wide) {
        var img = new NativeImage(wide, H, true);
        for (int i = 0; i < wide * H; i++) img.setPixel(i % wide, i / wide, all[i / wide * W + i % wide]);
        var id = Identifier.fromNamespaceAndPath("eternia", folder + "/" + Long.toHexString(key));
        Minecraft.getInstance().getTextureManager().register(id, new DynamicTexture(id::toString, img));
        return id;
    }
    private static Identifier sew(long key) {
        int[] out = paint(key);
        if (shines()) GLOWS.put(key, keep("citizen_glow", key, glow, W));
        return keep("citizen", key, out, W);
    }
    private static boolean shines() { for (int g : glow) if (g != 0) return true; return false; }
    /** What glows on the skin that was painted last. A pixel that something else is laid over goes dark again. */
    private static int[] glow = new int[W * H];

    private static int[] paint(long key) {
        int packed = (int) key, genes = (int) (key >>> 32);
        var look = Look.of(packed);
        int[] out = new int[W * H]; glow = new int[W * H];
        Gene hair = Gene.seen(genes, Gene.Part.HAIR), eyes = Gene.seen(genes, Gene.Part.EYES), skin = Gene.seen(genes, Gene.Part.SKIN);
        boolean pale = skin == Gene.ALBINISM, dead = (packed & UNDEAD) != 0;
        int colour = pale ? 0xf8f3ea : Look.COLOURS[look.colour()], own = Look.SKINS[look.skin()], rot = mix(own, 0x5c8a48, .7f);
        String suit = Look.SUITS[look.suit()];
        put(out, "skin", dead ? rot : pale ? 0xfff1ec : own);
        if (skin != null && !dead) mark(out, skin, own);
        if ((packed & ASLEEP) == 0) { put(out, "eyes", WHITE); put(out, "iris", pale ? 0xb9a8c8 : Look.EYES[look.eyes()]); if (eyes != null) stare(out, eyes, Look.EYES[Gene.otherEye(genes, look.eyes())]); }
        hair(out, "brows", colour, hair);
        hair(out, "hair_" + Look.HAIR[look.hair()], colour, hair);
        if (look.beard() > 0) hair(out, "beard_" + Look.BEARDS[look.beard()], colour, hair);
        put(out, "dye_" + suit, Look.DYES[look.dye()]); put(out, "cloth_" + suit, WHITE);
        if (look.badge() > 0) put(out, "badge_" + Look.BADGES[look.badge()], WHITE);
        if (dead) {
            int[] worn = LAYERS.computeIfAbsent("dye_" + suit, Wardrobe::read), cloth = LAYERS.computeIfAbsent("cloth_" + suit, Wardrobe::read);
            for (int i = 0; i < out.length; i++) if (out[i] != 0 && (worn[i] >>> 24 >= 128 || cloth[i] >>> 24 >= 128)) out[i] = 0xff000000 | (i / W >= 16 && i % W < 64 && chance(i * 7) < 30 ? mix(rot, 0x20301a, .25f) : mix(out[i], 0x2e3524, .4f));   // holes, and dirt
            dot(out, 9, 12, 0x1c2016, false); dot(out, 14, 12, 0x1c2016, false); dot(out, 10, 12, 0xb8322a, false); dot(out, 13, 12, 0xb8322a, false);
        }
        return out;
    }

    // ---- what somebody is born with ----

    private static void dot(int[] out, int x, int y, int colour, boolean shines) { out[y * W + x] = 0xff000000 | colour; glow[y * W + x] = shines ? 0xff000000 | colour : 0; }
    private static int chance(int i) { int h = i * 0x9E3779B9; h ^= h >>> 15; return (h * 0x85EBCA6B >>> 16) & 255; }
    private static int mix(int a, int b, float t) {
        int r = 0;
        for (int s = 0; s <= 16; s += 8) r |= Math.round((a >> s & 255) * (1 - t) + (b >> s & 255) * t) << s;
        return r;
    }
    /** The pixels of the two irises are (10,12) and (13,12), with the white of the eye on the outside of each. */
    private static void stare(int[] out, Gene g, int other) {
        switch (g) {
            case TWO_COLOURED -> dot(out, 13, 12, other, false);
            case CRIMSON_EYES -> { dot(out, 10, 12, 0xb01e28, false); dot(out, 13, 12, 0xc4242e, false); }
            case GOLD_EYES -> { dot(out, 10, 12, 0xd89a1e, false); dot(out, 13, 12, 0xe8b02c, false); }
            case ICE_EYES -> { dot(out, 10, 12, 0x9fd0e4, false); dot(out, 13, 12, 0xb4dff0, false); }
            case BRIGHT_EYES -> { for (int x : new int[] {10, 13}) dot(out, x, 12, mix(out[12 * W + x], WHITE, .3f), true); }
            case FIRE_AND_ICE -> { dot(out, 10, 12, 0xff7a22, true); dot(out, 13, 12, 0x8fe0ff, true); }
            case STARLIT_EYES -> { dot(out, 9, 12, 0x161c44, false); dot(out, 14, 12, 0x161c44, false); dot(out, 10, 12, 0xfff0a8, true); dot(out, 13, 12, 0xfff0a8, true); }
            case ECLIPSE_EYES -> { dot(out, 9, 12, 0x0c0709, false); dot(out, 14, 12, 0x0c0709, false); dot(out, 10, 12, 0xffb01e, true); dot(out, 13, 12, 0xffb01e, true); }
            default -> { for (int x : new int[] {9, 10, 13, 14}) dot(out, x, 12, 0xfffbe6, true); }
        }
    }
    private static boolean arm(int x, int y) { return x >= 40 && x < 56 && y >= 16 && y < 32 || x >= 32 && x < 48 && y >= 48; }
    private static void dots(int[] out, int colour, boolean shines, int... at) { for (int i = 0; i < at.length; i += 2) dot(out, at[i], at[i + 1], colour, shines); }
    private static void mark(int[] out, Gene g, int skin) {
        switch (g) {
            case FRECKLES -> dots(out, mix(skin, 0x5a2a12, .55f), false, 9, 13, 10, 14, 11, 12, 13, 13, 14, 14);
            case BEAUTY_MARK -> dots(out, mix(skin, 0x1c0e08, .8f), false, 13, 14);
            case PATCHWORK -> {
                int light = mix(skin, 0xfff2e6, .8f);
                dots(out, light, false, 13, 10, 14, 10, 14, 11, 13, 13, 14, 13, 15, 13, 15, 12, 8, 14, 9, 14, 8, 15, 9, 15, 10, 15);
                for (int i = 0; i < out.length; i++) { int x = i % W, y = i / W; if (arm(x, y) && out[i] != 0 && chance(x / 3 * 31 + y / 3 * 7) < 80) out[i] = 0xff000000 | light; }
            }
            case MOONMARK -> dots(out, 0xe6f2ff, true, 11, 9, 11, 10, 12, 11, 12, 9);
            case CONSTELLATION -> {
                dots(out, 0xbfe4ff, true, 9, 13, 10, 14, 14, 13, 13, 9);
                for (int i = 0; i < out.length; i++) if (arm(i % W, i / W) && out[i] != 0 && chance(i) < 22) dot(out, i % W, i / W, 0xbfe4ff, true);
            }
            case GILDED -> {
                dots(out, 0xffc33c, true, 13, 8, 13, 9, 14, 10, 14, 13, 13, 14, 12, 15, 9, 9);
                for (int y = 16; y < 32; y++) for (int x = 0; x < 16; x++) if ((x + y * 2 + chance(y) % 3) % 9 == 0) { if (out[y * W + 40 + x] != 0) dot(out, 40 + x, y, 0xffc33c, true); if (out[(y + 32) * W + 32 + x] != 0) dot(out, 32 + x, y + 32, 0xffc33c, true); }
            }
            case HOLLOW_SKY -> {
                for (int i = 0; i < out.length; i++) { int x = i % W, y = i / W; if (!arm(x, y) || out[i] == 0) continue; if (chance(i) < 24) dot(out, x, y, 0xf2ecff, true); else dot(out, x, y, mix(0x0b0c24, 0x3a1f6a, chance(x / 2 * 5 + y / 2 * 17) / 255f), false); }
                dots(out, 0x1a1540, false, 8, 15, 9, 15, 14, 15, 15, 15, 8, 14, 15, 14); dots(out, 0xf2ecff, true, 8, 13, 15, 15);
            }
            default -> { }
        }
    }
    /** Hair grows down the sheet: the crown is at the top, the tips at the bottom. */
    private static void hair(int[] out, String name, int colour, Gene g) {
        if (g == null) { put(out, name, colour); return; }
        int[] in = LAYERS.computeIfAbsent(name, Wardrobe::read);
        for (int i = 0; i < in.length; i++) {
            if (in[i] >>> 24 < 128) continue;
            int x = i % W, y = i / W; float t = y < 8 ? 0 : y < 16 ? (y - 8) / 7f : y < 20 && x >= 104 ? .5f : 1;
            int tint = switch (g) {
                case WHITE_STREAK -> (x & 31) >= 10 && (x & 31) <= 11 && y < 16 && x < 64 ? 0xfbf8f2 : colour;
                case FROST_HAIR -> 0xa9d9f2; case ROSE_HAIR -> 0xf48fb8; case MOSS_HAIR -> 0x7ba354;
                case TIDE_HAIR -> mix(0x2458b0, 0x66f0d4, t); case EMBER_HAIR -> mix(0xb82418, 0xffc24a, t); case TWILIGHT_HAIR -> mix(0x4c36a8, 0xf486bc, t);
                case SPLIT_HAIR -> half(x, y) ? 0x26232a : 0xf6f3ee;
                case STARLIGHT_HAIR -> 0xdde6fa; case AURORA_HAIR -> mix(0x34d69a, 0xa45cf6, t); default -> 0x1a1626;
            };
            boolean star = g == Gene.VOID_HAIR && chance(i) < 26 || g == Gene.STARLIGHT_HAIR && chance(i) < 22, tip = g == Gene.AURORA_HAIR && t > .55f;
            int c = star ? g == Gene.VOID_HAIR && chance(i * 3) < 90 ? 0xffd98a : 0xf4f6ff : mul(in[i] >> 16, tint >> 16) << 16 | mul(in[i] >> 8, tint >> 8) << 8 | mul(in[i], tint);
            dot(out, x, y, c, star || tip);
        }
    }
    /** The right half of a head, on every side of it: top, front, back and the side itself. */
    private static boolean half(int x, int y) { x &= 31; if (y >= 16) return false; return y < 8 ? x < 12 || x >= 16 && x < 20 : x < 12 || x >= 28; }
    /** Lays a layer over what is there, its grey multiplied by {@code tint}. */
    private static void put(int[] out, String name, int tint) {
        int[] in = LAYERS.computeIfAbsent(name, Wardrobe::read);
        for (int i = 0; i < in.length; i++) {
            int a = in[i] >>> 24;
            if (a < 128) continue;   // the model is cut out: a pixel is there or it is not
            glow[i] = 0;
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
