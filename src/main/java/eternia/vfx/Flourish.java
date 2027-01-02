package eternia.vfx;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import eternia.power.Vfx.Theme;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.resources.Identifier;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;

/**
 * The show around a spell effect, as a big moment in an anime: a hot flash with rays bursting out of it, shock rings, sparks
 * that behave like their element, pillars of light off the ground and a soft glow over everything. It is drawn on top of
 * the plain effect of {@link SpellFxRenderer}, which alone shows how far a power really reaches.
 *
 * <p>Nothing is stored: every spark's place follows from its number and the time. How much is drawn follows
 * {@link VisualSettings}, and only the first so many effects in a frame get a show at all.
 */
@EventBusSubscriber(modid = "eternia", value = Dist.CLIENT)
final class Flourish {
    private Flourish() {}
    private static final Identifier GLOW = SpellFxRenderer.GLOW, STREAK = SpellFxRenderer.STREAK, STAR = SpellFxRenderer.tex("sparkle");
    /** Smoke of a real fire. */
    private static int shown, second;

    /** A new frame: every effect may have a show again. */
    @SubscribeEvent static void frame(net.neoforged.neoforge.client.event.RenderFrameEvent.Pre e) { shown = 0; }
    @SubscribeEvent static void tick(ClientTickEvent.Post e) { if (++second % 20 == 0) VisualSettings.watch(Minecraft.getInstance().getFps()); }

    /** When the big moment comes, in ticks: at once, or when a flying one lands. */
    static float landing(int kind) {
        return switch (kind) {
            case SpellFx.DART, SpellFx.LANCE, SpellFx.STONE, SpellFx.EMBER, SpellFx.JET -> SpellFxRenderer.FLIGHT;
            case SpellFx.METEOR -> SpellFxRenderer.FALL;
            default -> 0;
        };
    }
    /** How hard the ground shakes for those who stand near: only big things do. */
    static float shake(SpellFx e) {
        return switch (e.kind()) {
            case SpellFx.METEOR -> 2.2f;
            case SpellFx.WAVE, SpellFx.FRACTURE, SpellFx.STORM -> Math.min(1.6f, e.size() * .22f);
            case SpellFx.FLASH -> e.size() >= 2 ? Math.min(1.8f, e.size() * .35f) : 0;
            case SpellFx.PILLAR, SpellFx.RAIN_LANCE -> .8f;
            default -> 0;
        };
    }

    static void draw(SubmitNodeCollector out, PoseStack pose, SpellFxRenderer.State s) {
        float amount = VisualSettings.amount();
        if (amount <= 0 || ++shown > VisualSettings.shows()) return;
        new Show(out, pose, s, amount).play();
    }

    private static final class Show {
        final SubmitNodeCollector out; final PoseStack pose; final SpellFxRenderer.State s; final float amount, t, left, size;
        final int rgb, deep, hot, seed, kind; final Theme theme; final boolean dark;
        /** The unit vector the effect points along, for those that do. */
        final float dx, dy, dz;
        /** It happens on the ground, so its shock ring lies flat. */
        final boolean low;

        Show(SubmitNodeCollector out, PoseStack pose, SpellFxRenderer.State s, float amount) {
            this.out = out; this.pose = pose; this.s = s; this.amount = amount; t = s.t; left = s.life - s.t; size = s.size; kind = s.kind; seed = s.seed;
            theme = SpellFxRenderer.theme(s.style); dark = s.style >= 0 && theme == Theme.DARK;
            low = switch (kind) { case SpellFx.RING, SpellFx.WAVE, SpellFx.FIELD, SpellFx.PILLAR, SpellFx.RAIN_LANCE, SpellFx.FLAME, SpellFx.FROST, SpellFx.FRACTURE, SpellFx.METEOR -> true; default -> false; };
            rgb = dark ? 0xb6b6bd : s.color & 0xffffff;
            // Darkness is black smoke with a pale rim, and light stays gold: neither may turn into another element.
            deep = dark ? 0x08080a : theme == Theme.LIGHT || theme == Theme.TAO ? Glow.mix(rgb, 0xffc93c, .5f) : Glow.deep(rgb); hot = Glow.mix(rgb, 0xffffff, .75f);
            double yaw = Math.toRadians(s.yaw), pitch = Math.toRadians(s.pitch);
            dx = (float) (-Math.sin(yaw) * Math.cos(pitch)); dy = (float) -Math.sin(pitch); dz = (float) (Math.cos(yaw) * Math.cos(pitch));
        }

        void play() {
            float end = Math.clamp(left / 5, 0, 1), in = Math.min(1, (t + 1) / 3);
            switch (kind) {
                case SpellFx.CIRCLE -> {
                    glow(0, .3f, 0, size * 1.5f, deep, .4f * end * in);
                    shafts(size * .92f, (int) (14 * amount), .8f + size * .9f, .5f * end * in);
                    motes(size * .8f, 2.4f, (int) (10 * amount), end);
                }
                case SpellFx.SPHERE, SpellFx.DOME -> {
                    glow(0, 0, 0, size * 2.1f, deep, .55f * end * in);
                    burst(0, 0, 0, size * 2.2f, t, 9); ring(0, 0, 0, size * 2.4f, t, 11, .8f);
                    sparks(0, 0, 0, (int) (18 * amount), size * .32f, t, 16, .3f);
                }
                case SpellFx.RING, SpellFx.WAVE, SpellFx.FIELD, SpellFx.SCAN -> {
                    boolean soft = kind == SpellFx.SCAN;
                    if (!soft) { impact(0, .5f, 0, .5f + size * .32f, t); wall(size, .55f + size * .14f); }
                    ground(size * 1.15f, soft ? .25f : .5f);
                    if (kind == SpellFx.FIELD) { shafts(size * .85f, (int) (16 * amount), 1.6f + size * .5f, .6f * end * in); motes(size * .8f, 3, (int) (16 * amount), end); }
                    if (kind == SpellFx.WAVE) debris(size, (int) (20 * amount));
                }
                case SpellFx.PILLAR, SpellFx.RAIN_LANCE -> {
                    float tall = s.length > 0 ? s.length : size * 8;
                    impact(0, .3f, 0, 1 + size * 2.2f, t);
                    for (int i = 0; i < 3; i++) glow(0, tall * (.12f + .3f * i), 0, size * 4.5f + 1, deep, .4f * end);
                    ground(2 + size * 4, .6f);
                    if (theme == Theme.EARTH) debris(1 + size * 2.5f, (int) (12 * amount));
                    if (rings()) for (int i = 0; i < 3 * amount; i++) { float k = (t * .06f + i * .37f) % 1; hoop(tall * k, size * (1.6f + 1.4f * k), .8f * (1 - k) * end); }
                }
                case SpellFx.BEAM -> {
                    float r = size * 3.2f;
                    if (rings()) coil(r, .75f * end, (int) (2 + amount));
                    for (float at = 0; at < s.length; at += Math.max(1.6f, s.length / 7)) glow(dx * at, dy * at, dz * at, r * 1.9f + .4f, deep, .34f * end);
                    glow(0, 0, 0, r * 1.6f, rgb, .8f * end); star(0, 0, 0, r * 2.4f, t * .1f, .9f * end);
                    impact(dx * s.length, dy * s.length, dz * s.length, 1.6f + size * 4, t);
                }
                case SpellFx.DART, SpellFx.LANCE, SpellFx.STONE, SpellFx.EMBER, SpellFx.JET, SpellFx.ARC, SpellFx.RESONATE -> {
                    float fly = SpellFxRenderer.FLIGHT, at = s.length * Math.min(1, t / fly);
                    boolean flying = kind != SpellFx.ARC && kind != SpellFx.RESONATE;
                    if (kind == SpellFx.ARC || kind == SpellFx.JET) for (float k = 0; k < at; k += Math.max(1.3f, s.length / 8)) glow(dx * k, dy * k, dz * k, .55f + size * 2.2f, deep, .38f * end);
                    if (t < 5) { glow(0, 0, 0, .8f, rgb, .8f * (1 - t / 5)); star(0, 0, 0, 1.1f, 0, 1 - t / 5); }
                    if (flying && t < fly) { glow(dx * at, dy * at, dz * at, .7f + size * 4, rgb, .9f); star(dx * at, dy * at, dz * at, .6f + size * 3.4f, t * .3f, 1); }
                    float hit = t - (kind == SpellFx.ARC ? 0 : fly);
                    if (hit >= 0) impact(dx * s.length, dy * s.length, dz * s.length, kind == SpellFx.STONE ? 2.4f : 2f, hit);
                }
                case SpellFx.RUSH -> { impact(0, 0, 0, 1.1f, t); glow(dx * s.length, dy * s.length, dz * s.length, 1.2f, rgb, .6f * end); }
                case SpellFx.FAN, SpellFx.SLASH_FAN, SpellFx.SCAN_FAN -> {
                    float a = (float) Math.toRadians(s.yaw), fx = (float) -Math.sin(a), fz = (float) Math.cos(a), at = size * .55f;
                    if (kind == SpellFx.SCAN_FAN) return;
                    glow(fx * at, .8f, fz * at, size * .7f, deep, .4f * end * in);
                    if (kind == SpellFx.FAN) { if (t < 14) FxArt.smoke(out, pose, s, (int) (7 * amount + 2), fx * at, .5f, fz * at, 0, size * .4f, size * .11f, .5f, t, 14, false, rgb, .55f); } if (kind == SpellFx.FAN) spray(fx, fz, (int) (30 * amount));
                }
                case SpellFx.STRIKE -> { impact(0, .3f, 0, size * 2, t); }
                case SpellFx.FLAME -> { glow(0, 1, 0, size * 1.3f, deep, .45f * end * in); ground(size * 1.15f, .8f); FxArt.smoke(out, pose, s, (int) (8 * amount), 0, 2.2f + size * .25f, 0, 0, size * .7f, .6f + size * .12f, 2.4f, t, 30, true, rgb, .5f * end * in); impact(0, .5f, 0, size * .26f, t); motes(size, 4.5f, (int) (26 * amount), end); }
                case SpellFx.FROST -> { ground(size * 1.15f, .6f); hoop(.1f, size * SpellFxRenderer.ease(Math.min(1, t / 8)), .8f * end); impact(0, .6f, 0, size * .4f, t); twinkles(size, 3, (int) (14 * amount), end); FxArt.smoke(out, pose, s, (int) (9 * amount), 0, .3f, 0, size * .3f, size * 1.1f, .5f + size * .09f, .3f, t, 22, false, rgb, .4f); }
                case SpellFx.STORM -> {
                    ground(size * 1.2f, .7f * flicker()); glow(0, 8, 0, size * 1.6f, deep, .5f * end * flicker());
                    for (int i = 0; i < 6; i++) { double a = i * 2.399963; float d = size * SpellFxRenderer.ease(Math.min(1, t / 10)) * (.24f + .73f * ((i * 7) % 6) / 5f); impact((float) Math.cos(a) * d, .2f, (float) Math.sin(a) * d, .9f, (t + i * 3) % 9); glow((float) Math.cos(a) * d, 4, (float) Math.sin(a) * d, 2.6f, deep, .3f * end * flicker()); }
                }
                case SpellFx.VORTEX -> {
                    ground(size * 1.1f, .5f); float beat = .85f + .15f * (float) Math.sin(t * .9f);
                    glow(0, 1.1f, 0, size * .55f * beat, deep, .8f * end * in); star(0, 1.1f, 0, size * .4f * beat, -t * .12f, end * in);
                    ring(0, 1.1f, 0, size * (1.2f - t % 8 / 8), 0, 9, .7f * end * in); inward(size, (int) (24 * amount), end);
                }
                case SpellFx.CLOUD -> { ground(size, .4f); motes(size * .9f, 2.6f, (int) (22 * amount), end); }
                case SpellFx.FRACTURE -> { ground(size * 1.1f, .6f); impact(0, .4f, 0, .6f + size * .34f, t); debris(size, (int) (24 * amount)); shafts(size * .6f, (int) (12 * amount), 1.5f, .7f * end); }
                case SpellFx.METEOR -> {
                    float hit = t - SpellFxRenderer.FALL;
                    if (hit < 0) { float u = Math.min(1, t / SpellFxRenderer.FALL); glow(-7 * (1 - u), 18 * (1 - u), 3 * (1 - u), 2.5f + size * .7f, deep, .9f); star(-7 * (1 - u), 18 * (1 - u), 3 * (1 - u), 2 + size * .5f, t * .2f, .9f); ground(size * u, .6f * u); }
                    else {
                        impact(0, .6f, 0, size * .95f, hit); ground(size * 1.5f, 1); shafts(size * .7f, (int) (18 * amount), size * 1.3f, .9f * end); debris(size * 1.3f, (int) (34 * amount));
                        glow(0, 1, 0, size * 1.8f, deep, .8f * end);
                    }
                }
                case SpellFx.FLASH -> { impact(0, 0, 0, size * 1.3f, t); glow(0, 0, 0, size * 2.4f, deep, .7f * end); }
                case SpellFx.SHATTER -> impact(0, 0, 0, size, t);
                case SpellFx.WARD -> { glow(0, 1, 0, size * 1.7f, deep, .3f * end * in); ring(0, 1, 0, size * 1.7f, t, 10, .9f); if (t < 8) star(0, 1, 0, size * 1.1f, 0, 1 - t / 8); ground(size * 1.4f, .5f); }
                case SpellFx.MEND -> { glow(0, 1, 0, size * 2.1f, rgb, .5f * end * in); if (t < 9) star(0, 1.1f, 0, size * 1.5f, 0, 1 - t / 9); hoop(.1f + t * .09f, size * 1.15f, .9f * end); motes(size, 3, (int) (16 * amount), end); ground(size * 1.3f, .7f); shafts(size * .95f, (int) (14 * amount), 3.2f, .55f * end * in); twinkles(size * .8f, 2.2f, (int) (9 * amount), end); }
                case SpellFx.AURA, SpellFx.IMBUE, SpellFx.DISPEL, SpellFx.BIND -> {
                    float y = kind == SpellFx.IMBUE ? 0 : 1;
                    glow(0, y, 0, size * 1.9f, deep, .5f * end * in); burst(0, y, 0, size * 2.4f, t, 9); if (t < 7) star(0, y, 0, size * 1.6f, 0, 1 - t / 7); hoop(.1f, size * 2.4f * SpellFxRenderer.ease(Math.min(1, t / 9)), .9f * Math.max(0, 1 - t / 12));
                    if (kind == SpellFx.AURA) { body(.95f * end * in); ground(size * 1.6f, .8f); motes(size, 3.6f, (int) (14 * amount), end); }
                    sparks(0, y, 0, (int) (12 * amount), size * .16f, t, 16, .5f);
                }
                case SpellFx.MARK -> { glow(0, 0, 0, size * 1.5f, deep, .4f * end * in); if (t < 7) star(0, 0, 0, size * 1.6f, 0, 1 - t / 7); }
                case SpellFx.ZONE -> ground(size, .22f * end * in);
                case SpellFx.GIFT -> { ground(size * 1.5f, .5f); twinkles(size * .8f, 2.4f, (int) (4 + 5 * amount), .8f * end * in); }
                case SpellFx.PARTY -> { if (t < 6) { star(0, 0, 0, size * 1.1f, 0, .8f * (1 - t / 6)); burst(0, 0, 0, size * 1.3f, t, 7); } }
                case SpellFx.FADE -> glow(0, 0, 0, size * 1.2f, deep, .3f * end * in);
                default -> { }
            }
        }

        /** Elements that rush round a beam in rings and threads; plain light, water, stone and steel do not. */
        boolean rings() { return switch (theme) { case FIRE, LIGHTNING, SOUND, GRAVITY, SPACE, PSYCHIC -> true; default -> false; }; }

        // ---- the pieces ----

        /** Something lands: a white-hot star, rays bursting out, a shock ring, sparks. {@code age} in ticks since then. */
        void impact(float x, float y, float z, float r, float age) {
            if (age < 0) return;
            float pop = SpellFxRenderer.ease(Math.min(1, (age + 1) / 4)), gone = Math.max(0, 1 - age / 11);
            glow(x, y, z, r * (1.2f + .8f * pop), deep, .85f * gone);
            if (age < 7) { glow(x, y, z, r * .6f * pop, 0xffffff, .8f * (1 - age / 7)); star(x, y, z, r * 1.9f * pop, seed, 1 - age / 7); star(x, y, z, r * 1.2f * pop, seed + .78f, .8f * (1 - age / 7)); }
            if (kind != SpellFx.FIELD) blast(x, y, z, r * 1.35f, age);
            burst(x, y, z, r * 2.3f, age, 9);
            if (low) hoop(.12f, r * 2.3f * SpellFxRenderer.ease(Math.min(1, (age + 1) / 9)), .9f * gone); else ring(x, y, z, r * 1.7f, age, 8, .7f);
            sparks(x, y, z, (int) (16 * amount), r * .3f, age, 14, theme == Theme.FIRE ? .8f : .35f);
        }

        /** What comes of a hit, as its element would have it: an explosion, a splash, forked lightning, smoke, broken rock or ice. */
        void blast(float x, float y, float z, float r, float age) {
            y += r * (low ? .45f : .32f); boolean big = r > 2.4f; float lasts = big ? 19 : 13; int frame = (int) (age / lasts * 24), pick = seed & 1;
            switch (theme) {
                case WATER -> { float dx = s.ex - x, dz = s.ez - z, n = Math.max(.1f, (float) Math.hypot(dx, dz));      // a smaller, paler splash stands a step in front of the large one
                    for (int i = 0; i < 2; i++) FxArt.facing(out, pose, s, FxArt.SPLASH, (int) (age / (lasts + 3) * 16) + i, x + dx / n * .4f * i, y + r * (.55f - .14f * i), z + dz / n * .4f * i, r * (1.15f - .4f * i), 0, i == 0 ? rgb : Glow.mix(rgb, 0xffffff, .35f), .95f); mist(x, y, z, r, age, lasts, .3f); }
                case LIGHTNING -> { if (age < 10) for (int i = 0; i < 2; i++) FxArt.facing(out, pose, s, FxArt.ZAP, Math.min(7, (int) (age * .8f) + i), x, y, z, r * (1.5f - .45f * i), rnd((int) (age / 2) + i * 9, 101) * 6.283f, rgb, 1 - age / 10); mist(x, y, z, r, age, lasts, .25f); }
                case EARTH -> { FxArt.smoke(out, pose, s, (int) (6 + 6 * amount), x, .3f + (low ? 0 : y - r * .3f), z, r * .1f, r * 1.3f, r * .34f, r * .3f, age, lasts + 6, false, rgb, .6f); chunks(x, y, z, r, age, (int) (9 + 9 * amount), FxArt.ROCK); }
                case ICE -> { mist(x, y, z, r, age, lasts, .5f); chunks(x, y, z, r, age, (int) (8 + 9 * amount), FxArt.ICE); }
                case WIND -> mist(x, y, z, r, age, lasts, .55f);
                case FIRE -> {
                    FxArt.facing(out, pose, s, FxArt.BOOM[pick], frame, x, y, z, r * 1.25f, 0, rgb, 1);
                    if (big && amount >= 1) for (int i = 0; i < 4; i++) {   // smaller ones break out of it a moment later
                        float late = age - 1.5f - i * 1.1f, turn = i * 1.7f + seed, d = r * .75f; if (late < 0) continue;
                        FxArt.facing(out, pose, s, FxArt.BOOM[1 - pick], (int) (late / (lasts * .8f) * 24), x + (float) Math.cos(turn) * d, y + r * .22f * (i & 1), z + (float) Math.sin(turn) * d, r * (.5f + .12f * i), 0, rgb, 1);
                    }
                    if (age > 3) FxArt.smoke(out, pose, s, (int) (4 + 3 * amount), x, y + r * .3f, z, r * .2f, r * .85f, r * .3f, r * .7f, age - 3, lasts + 8, false, rgb, .5f);
                }
                default -> {                                                // one large picture of the element itself, smaller ones thrown out of it
                    var air = FxArt.air(theme); float k = age / (lasts + 2); int tone = FxArt.airTone(theme, rgb);
                    if (k < 1) FxArt.facing(out, pose, s, air.sheet(), (int) (k * 16), x, low ? r * air.foot() : y + r * (air.foot() - .45f), z, r * (1 + .25f * k), air.rolls() ? (seed & 7) * .785f : 0, tone, 1);
                    if (theme == Theme.LIGHT || theme == Theme.TAO || theme == Theme.DARK || theme == Theme.POISON || theme == Theme.ACID) mist(x, y, z, r, age, lasts, .55f);   // one hole, one tear, one note is stronger than five
                }
            }
        }
        /** Dust or spray rolling outward from a hit. */
        void mist(float x, float y, float z, float r, float age, float lasts, float a) {
            FxArt.smoke(out, pose, s, (int) (6 + 6 * amount), x, low ? .25f : y - r * .2f, z, r * .1f, r * 1.15f, r * .3f, r * .2f, age, lasts + 3, false, rgb, a);
        }
        /** Pieces thrown out of a hit, falling as they spin. */
        void chunks(float x, float y, float z, float r, float age, int n, FxArt.Sheet what) {
            float lasts = 18, k = age / lasts; if (k >= 1) return; float a = Math.min(1, (1 - k) * 3) * near(x, y, z, r); if (a <= .01f) return;
            Glow.solid(out, pose, what.tex(), (p, b) -> {
                for (int i = 0; i < n; i++) {
                    double turn = rnd(i, 111) * 6.283; float go = r * (.4f + 1.1f * rnd(i, 112)) * SpellFxRenderer.ease(k), up = r * (.05f + .10f * rnd(i, 113)) * age - .026f * age * age, q = r * (.05f + .09f * rnd(i, 114)), cx = x + (float) Math.cos(turn) * go, cy = y + up, cz = z + (float) Math.sin(turn) * go, spin = age * (.2f + .4f * rnd(i, 115));
                    if (low && cy < -.2f) continue; int c = SpellFxRenderer.argb(rgb, a);
                    if (what == FxArt.ROCK) FxArt.rock(b, p, cx, cy, cz, q, spin + i, i * 8 + seed, SpellFxRenderer.argb(FxArt.stone(rgb), a)); else FxArt.crystal(b, p, cx, cy, cz, (float) Math.cos(spin + i), (float) Math.sin(spin * 1.3f + i), (float) Math.sin(i * 2.1f), q * .7f, q * 4.2f, i, c);
                }
            });
        }
        /** Power that burns round a body: tongues of it stand about it and stream upward. */
        void body(float a) {
            if (theme == Theme.LIGHTNING) { for (int i = 0; i < 5; i++) { double q = i * 1.257 + (int) (t / 2) * 2.1; float x = (float) Math.cos(q) * size * .55f, z = (float) Math.sin(q) * size * .55f; FxArt.bolt(out, pose, s, i, x, .05f, z, -z * .8f, 2.3f, x * .8f, 3, rgb, a); } return; }
            var cards = new java.util.ArrayList<FxArt.Card>(); int n = (int) (7 + 5 * amount);
            for (int i = 0; i < n; i++) {
                double turn = Math.PI * 2 * i / n + t * .03; float d = size * (.38f + .22f * rnd(i, 121)), h = (1.9f + 1.1f * rnd(i, 122)) * (.8f + .2f * size);
                cards.add(new FxArt.Card((float) Math.cos(turn) * d, -.1f, (float) Math.sin(turn) * d, h * .62f, h, i & 1, (int) (t * 1.3f + rnd(i, 123) * 32) % 32, rnd(i, 124) < .5f, 0, 0, a * .85f));
            }
            FxArt.crowd(out, pose, s, FxArt.FIRE, cards, rgb);
        }

        /** Less of it the nearer the eye is, so nobody's own spell blinds them. */
        float near(float x, float y, float z, float r) {
            float ax = s.ex - x, ay = s.ey - y, az = s.ez - z, d = (float) Math.sqrt(ax * ax + ay * ay + az * az);
            return Math.clamp((d - .5f - r * .25f) / (1 + r * .6f), 0, 1);
        }

        void glow(float x, float y, float z, float r, int color, float a) { face(GLOW, x, y, z, r, 0, color, dark && color == 0xffffff ? a * .12f : a); }
        void star(float x, float y, float z, float r, float roll, float a) { face(STAR, x, y, z, r, roll, rgb, dark ? a * .45f : a); }

        /** A picture that faces the viewer. */
        void face(Identifier tex, float x, float y, float z, float r, float roll, int color, float a) {
            a *= near(x, y, z, r); if (a <= .01f || r <= .01f) return;
            int c = SpellFxRenderer.argb(color, a); float[] q = plane(x, y, z); float cos = (float) Math.cos(roll) * r, sin = (float) Math.sin(roll) * r;
            float ax = q[0] * cos + q[3] * sin, ay = q[1] * cos + q[4] * sin, az = q[2] * cos + q[5] * sin, bx = q[3] * cos - q[0] * sin, by = q[4] * cos - q[1] * sin, bz = q[5] * cos - q[2] * sin;
            out.submitCustomGeometry(pose, Glow.type(tex, color), (p, b) -> {
                SpellFxRenderer.v(b, p, x - ax + bx, y - ay + by, z - az + bz, 0, 0, c); SpellFxRenderer.v(b, p, x - ax - bx, y - ay - by, z - az - bz, 0, 1, c);
                SpellFxRenderer.v(b, p, x + ax - bx, y + ay - by, z + az - bz, 1, 1, c); SpellFxRenderer.v(b, p, x + ax + bx, y + ay + by, z + az + bz, 1, 0, c);
            });
        }
        /** Right and up, seen from the eye. */
        float[] plane(float x, float y, float z) {
            float vx = s.ex - x, vy = s.ey - y, vz = s.ez - z, n = Math.max(1e-3f, (float) Math.sqrt(vx * vx + vy * vy + vz * vz)); vx /= n; vy /= n; vz /= n;
            float h = Math.max(1e-3f, (float) Math.sqrt(vx * vx + vz * vz)), rx = vz / h, rz = -vx / h;
            return new float[]{rx, 0, rz, vy * rz, vz * rx - vx * rz, -vy * rx};
        }

        /** Rays that shoot out from a point and thin away: thick ones and thin ones by turns, as drawn speed lines are. */
        void burst(float x, float y, float z, float r, float age, float lasts) {
            float k = age / lasts, a = near(x, y, z, r); if (k < 0 || k >= 1 || a <= .01f) return;
            int n = (int) (8 + 10 * amount); float[] q = plane(x, y, z); float from = r * .75f * SpellFxRenderer.ease(k), to = r * SpellFxRenderer.ease(Math.min(1, k * 1.8f + .25f));
            out.submitCustomGeometry(pose, Glow.type(STREAK), (p, b) -> {
                for (int i = 0; i < n; i++) {
                    double turn = Math.PI * 2 * (i + rnd(i, 1) * .7) / n; float cos = (float) Math.cos(turn), sin = (float) Math.sin(turn), long_ = .55f + .6f * rnd(i, 2), w = r * (i % 3 == 0 ? .075f : .035f) * (1 - k);
                    float ox = q[0] * cos + q[3] * sin, oy = q[1] * cos + q[4] * sin, oz = q[2] * cos + q[5] * sin, sx = (q[3] * cos - q[0] * sin) * w, sy = (q[4] * cos - q[1] * sin) * w, sz = (q[5] * cos - q[2] * sin) * w;
                    int c = SpellFxRenderer.argb(i % 2 == 0 ? hot : rgb, a), e = SpellFxRenderer.argb(rgb, a * .8f); float f = from * long_, g = to * long_;
                    SpellFxRenderer.v(b, p, x + ox * f - sx, y + oy * f - sy, z + oz * f - sz, 0, 0, c); SpellFxRenderer.v(b, p, x + ox * f + sx, y + oy * f + sy, z + oz * f + sz, 1, 0, c);
                    SpellFxRenderer.v(b, p, x + ox * g, y + oy * g, z + oz * g, .5f, 1, e); SpellFxRenderer.v(b, p, x + ox * g, y + oy * g, z + oz * g, .5f, 1, e);
                }
            });
        }

        /** A shock ring that faces the viewer, thick at first. */
        void ring(float x, float y, float z, float r, float age, float lasts, float strong) {
            float k = age / lasts, a = strong * (1 - k) * near(x, y, z, r); if (k < 0 || k >= 1 || a <= .01f) return;
            float[] q = plane(x, y, z); float out1 = r * SpellFxRenderer.ease(Math.min(1, k + .15f)), in = out1 * (.72f + .24f * k);
            band(x, y, z, q[0], q[1], q[2], q[3], q[4], q[5], in, out1, a);
        }
        /** A thin ring that lies flat. */
        void hoop(float y, float r, float a) { if (a > .01f) band(0, y, 0, 1, 0, 0, 0, 0, 1, r * .9f, r * 1.06f, a); }
        private void band(float x, float y, float z, float ax, float ay, float az, float bx, float by, float bz, float in, float o, float a) {
            FxArt.ring(out, pose, FxArt.SHOCK, x, y, z, new float[]{ax, ay, az}, new float[]{bx, by, bz}, Math.min(in, o * .55f), o * 1.05f, Math.max(1, Math.round(o / 3)), rnd(1, 131), rgb, a);
        }

        /** Light on the ground. */
        void ground(float r, float a) {
            float k = a * Math.min(1, (t + 1) / 3) * Math.clamp(left / 6, 0, 1); if (k <= .01f) return;
            pose.pushPose(); pose.translate(0, .06, 0); SpellFxRenderer.flat(out, pose, GLOW, r * 1.35f, deep, k); pose.popPose();
        }

        /** Sparks thrown out in all directions. Fire's rise, stone's and water's fall, lightning's jump about. */
        void sparks(float x, float y, float z, int n, float speed, float age, float lasts, float up) {
            float k = age / lasts; if (k < 0 || k >= 1 || n <= 0) return;
            float pull = switch (theme) { case FIRE, LIGHT, HEALING, TAO -> .006f; case EARTH, WATER, ICE, ACID, PHYSICAL, NATURE -> -.035f; default -> 0; };
            float a = near(x, y, z, speed * 3) * Math.min(1, (1 - k) * 2);
            out.submitCustomGeometry(pose, Glow.type(STREAK), (p, b) -> {
                for (int i = 0; i < n; i++) {
                    double turn = rnd(i, 11) * Math.PI * 2, rise = Math.asin(rnd(i, 12) * 2 - 1); float fast = speed * (.5f + .9f * rnd(i, 13));
                    float mx = (float) (Math.cos(turn) * Math.cos(rise)) * fast, my = ((float) Math.sin(rise) + up) * fast, mz = (float) (Math.sin(turn) * Math.cos(rise)) * fast;
                    float now = drift(age), was = drift(Math.max(0, age - 1.6f)), jump = theme == Theme.LIGHTNING ? .16f : 0;
                    float hx = x + mx * now + (rnd(i + (int) age * 7, 14) - .5f) * jump, hy = y + my * now + pull * age * age, hz = z + mz * now + (rnd(i + (int) age * 7, 15) - .5f) * jump, was2 = Math.max(0, age - 1.6f);
                    SpellFxRenderer.line(b, p, x + mx * was, y + my * was + pull * was2 * was2, z + mz * was, hx, hy, hz, (.05f + .05f * rnd(i, 16)) * (1 - k * .7f) * (1 + speed), SpellFxRenderer.argb(rgb, 0), SpellFxRenderer.argb(i % 3 == 0 ? hot : rgb, a));
                }
            });
        }
        /** Thrown hard, then slowed by the air. */
        private static float drift(float age) { return 7.5f * (1 - (float) Math.exp(-age / 5)); }

        /** Points of light that float up over a round of ground. */
        void motes(float r, float high, int n, float a) {
            out.submitCustomGeometry(pose, Glow.type(STREAK), (p, b) -> {
                for (int i = 0; i < n; i++) {
                    float k = (t * (.03f + .03f * rnd(i, 21)) + rnd(i, 22)) % 1, d = r * (float) Math.sqrt(rnd(i, 23)); double turn = rnd(i, 24) * 6.283 + t * .02;
                    float x = (float) Math.cos(turn) * d + (float) Math.sin(t * .2 + i) * .12f, z = (float) Math.sin(turn) * d, y = high * k, w = (.06f + .05f * rnd(i, 25)) * (1 - k * .6f);
                    SpellFxRenderer.line(b, p, x, y - .12f - w * 2, z, x, y + w * 2, z, w, SpellFxRenderer.argb(rgb, 0), SpellFxRenderer.argb(i % 3 == 0 ? hot : rgb, a * Math.min(1, k * 6) * (1 - k)));
                }
            });
        }
        /** Little four-pointed stars that blink on and off. */
        void twinkles(float r, float high, int n, float a) {
            for (int i = 0; i < n; i++) {
                float k = (t * .07f + rnd(i, 31)) % 1, d = r * (float) Math.sqrt(rnd(i, 32)); double turn = rnd(i, 33) * 6.283;
                star((float) Math.cos(turn) * d, .2f + high * rnd(i, 34), (float) Math.sin(turn) * d, .55f * (float) Math.sin(Math.PI * k), 0, a);
            }
        }
        /** Upright sheets of light round a circle, bright at the foot. */
        void shafts(float r, int n, float high, float a) {
            float grow = SpellFxRenderer.ease(Math.min(1, t / 7)); if (n <= 0 || a <= .01f) return;
            out.submitCustomGeometry(pose, Glow.type(STREAK), (p, b) -> {
                for (int i = 0; i < n; i++) {
                    double turn = Math.PI * 2 * (i + rnd(i, 41) * .6) / n + t * .01; float d = r * (.75f + .3f * rnd(i, 42)), x = (float) Math.cos(turn) * d, z = (float) Math.sin(turn) * d;
                    float h = high * grow * (.45f + .75f * rnd(i, 43)) * (.85f + .15f * (float) Math.sin(t * .5 + i * 2)), w = .1f + .12f * rnd(i, 44), ax = s.ex - x, az = s.ez - z, m = Math.max(.01f, (float) Math.sqrt(ax * ax + az * az));
                    float sx = -az / m * w, sz = ax / m * w; int c = SpellFxRenderer.argb(i % 3 == 0 ? hot : rgb, a * near(x, h / 2, z, 1)), top = SpellFxRenderer.argb(rgb, 0);
                    both(b, p, x - sx, .02f, z - sz, x - sx, h, z - sz, x + sx, h, z + sz, x + sx, .02f, z + sz, 0, 1, c, top);
                }
            });
        }
        /** A low wall of light on the front of a shock wave. */
        void wall(float r, float high) {
            float k = Math.min(1, t / 11), at = r * SpellFxRenderer.ease(k), a = .75f * (1 - k); if (a <= .01f) return;
            FxArt.wall(out, pose, at, high * 1.5f, .3f, rnd(2, 132) + t * .003f, rgb, a);
        }
        /** Lumps of ground thrown up by a blow. */
        void debris(float r, int n) {
            float age = t - landing(kind), k = age / 18; if (k < 0 || k >= 1) return;
            Glow.solid(out, pose, FxArt.ROCK.tex(), (p, b) -> {
                for (int i = 0; i < n; i++) {
                    double turn = rnd(i, 61) * 6.283; float from = r * (.2f + .6f * rnd(i, 62)), go = from + r * .4f * k, y = age * (.24f + .3f * rnd(i, 63)) - .024f * age * age; if (y < 0) continue;
                    FxArt.rock(b, p, (float) Math.cos(turn) * go, y, (float) Math.sin(turn) * go, (.08f + .13f * rnd(i, 64)) * (1 + r * .05f), age * (.2f + .3f * rnd(i, 65)) + i, i * 8 + seed, SpellFxRenderer.argb(FxArt.stone(rgb), Math.min(1, (1 - k) * 3)));
                }
            });
        }
        /** Threads wound round a beam. */
        void coil(float r, float a, int threads) {
            float hx = -dz, hz = dx, m = (float) Math.sqrt(hx * hx + hz * hz); if (m < .01f) { hx = 1; hz = 0; } else { hx /= m; hz /= m; }
            final float ax = hx, az = hz, bx = dy * az, by = dz * ax - dx * az, bz = -dy * ax; int parts = Math.min(48, (int) (6 + s.length * 2));
            out.submitCustomGeometry(pose, Glow.type(STREAK), (p, b) -> {
                for (int k = 0; k < threads; k++) {
                    float px = 0, py = 0, pz = 0;
                    for (int i = 0; i <= parts; i++) {
                        float at = s.length * i / parts, wide = r * (.7f + .5f * (float) Math.sin(at * .8 - t * .7)); double turn = at * 1.5 - t * .8 + k * Math.PI * 2 / threads; float c = (float) Math.cos(turn) * wide, d = (float) Math.sin(turn) * wide;
                        float x = dx * at + ax * c + bx * d, y = dy * at + by * d, z = dz * at + az * c + bz * d; int col = SpellFxRenderer.argb(k % 2 == 0 ? rgb : hot, a * near(x, y, z, 3));
                        if (i > 0) SpellFxRenderer.line(b, p, px, py, pz, x, y, z, .07f + size * .16f, col, col);
                        px = x; py = y; pz = z;
                    }
                }
            });
        }
        /** Bits flung forward over a cone. */
        void spray(float fx, float fz, int n) {
            out.submitCustomGeometry(pose, Glow.type(STREAK), (p, b) -> {
                for (int i = 0; i < n; i++) {
                    float age = t - rnd(i, 81) * 6, k = age / 9; if (k < 0 || k >= 1) continue;
                    double off = (rnd(i, 82) - .5) * Math.PI * .62; float cos = (float) Math.cos(off), sin = (float) Math.sin(off), x = fx * cos - fz * sin, z = fz * cos + fx * sin, go = size * SpellFxRenderer.ease(k) * (.7f + .3f * rnd(i, 83)), y = .3f + 1.3f * rnd(i, 84), tail = Math.max(0, go - .5f - size * .16f * (1 - k));
                    SpellFxRenderer.line(b, p, x * tail, y, z * tail, x * go, y, z * go, .07f + .07f * rnd(i, 85), SpellFxRenderer.argb(rgb, 0), SpellFxRenderer.argb(i % 3 == 0 ? hot : rgb, 1 - k));
                }
            });
        }
        /** Streaks that fall into the middle. */
        void inward(float r, int n, float a) {
            out.submitCustomGeometry(pose, Glow.type(STREAK), (p, b) -> {
                for (int i = 0; i < n; i++) {
                    float k = (t * .07f + rnd(i, 91)) % 1, d = r * (1 - k * k), d1 = Math.min(r * 1.1f, d + r * .22f * (k + .2f)); double turn = rnd(i, 92) * 6.283 + k * 1.4; float high = .2f + 2.6f * rnd(i, 93), cos = (float) Math.cos(turn), sin = (float) Math.sin(turn);
                    SpellFxRenderer.line(b, p, cos * d1, 1.1f + (high - 1.1f) * d1 / r, sin * d1, cos * d, 1.1f + (high - 1.1f) * d / r, sin * d, .06f, SpellFxRenderer.argb(rgb, 0), SpellFxRenderer.argb(i % 3 == 0 ? hot : rgb, a * Math.min(1, k * 4)));
                }
            });
        }
        float flicker() { return .6f + .4f * rnd((int) (t / 2), 99); }

        float rnd(int i, int k) { int h = (i + seed * 31) * 0x9E3779B1 ^ k * 0x85EBCA6B; h ^= h >>> 15; h *= 0xC2B2AE35; return ((h ^ h >>> 13) & 0xffff) / 65535f; }

        private static void both(VertexConsumer b, PoseStack.Pose p, float x0, float y0, float z0, float x1, float y1, float z1, float x2, float y2, float z2, float x3, float y3, float z3, float u0, float u1, int c0, int c1) {
            if (u0 == 0 && u1 == 1 && c0 == c1) {   // a ring: across it runs from the first edge to the last
                corners(b, p, new float[]{x0, y0, z0, 0, 0, x1, y1, z1, 0, 1, x2, y2, z2, 1, 1, x3, y3, z3, 1, 0}, c0, c1); return;
            }
            both(b, p, x0, y0, z0, x1, y1, z1, x2, y2, z2, x3, y3, z3, u0, u1, c0, c1, 0, 1);
        }
        /** Foot, top, the other top, the other foot. */
        private static void both(VertexConsumer b, PoseStack.Pose p, float x0, float y0, float z0, float x1, float y1, float z1, float x2, float y2, float z2, float x3, float y3, float z3, float u0, float u1, int c0, int c1, float foot, float top) {
            corners(b, p, new float[]{x0, y0, z0, u0, foot, x1, y1, z1, u0, top, x2, y2, z2, u1, top, x3, y3, z3, u1, foot}, c0, c1);
        }
        private static void corners(VertexConsumer b, PoseStack.Pose p, float[] v, int c0, int c1) {
            for (int j = 0; j < 4; j++) SpellFxRenderer.v(b, p, v[j * 5], v[j * 5 + 1], v[j * 5 + 2], v[j * 5 + 3], v[j * 5 + 4], j == 1 || j == 2 ? c1 : c0);
            for (int j = 3; j >= 0; j--) SpellFxRenderer.v(b, p, v[j * 5], v[j * 5 + 1], v[j * 5 + 2], v[j * 5 + 3], v[j * 5 + 4], j == 1 || j == 2 ? c1 : c0);
        }
    }
}
