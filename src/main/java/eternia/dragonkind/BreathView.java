package eternia.dragonkind;

import eternia.port.PortGui;
import eternia.vfx.BreathDraw;
import eternia.vfx.BreathStyle;
import eternia.vfx.ImpactFrame;
import eternia.vfx.ImpactClient;
import eternia.vfx.SpellFx;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.Identifier;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RenderGuiLayerEvent;
import net.neoforged.neoforge.client.event.SubmitCustomGeometryEvent;
import net.neoforged.neoforge.client.event.ViewportEvent;
import net.neoforged.neoforge.client.gui.VanillaGuiLayers;

/**
 * Follows every dragon that is breathing and draws it with {@link BreathDraw}. When the breath swallows the viewer, it
 * plays an impact frame, then speed lines, camera shake and a slight zoom until they are out of it.
 * Reads only what the dragon already sends, and changes nothing about who is hit. The screen effects follow the vanilla
 * "Distortion Effects" option.
 */
@EventBusSubscriber(modid = "eternia", value = Dist.CLIENT)
public final class BreathView {
    private BreathView() {}

    private static final class Track {
        InfernoDragon dragon; BreathStyle style;
        int charge = -1, fire = -1, over = -1, seed;
        Vec3 from, to, mouth;             // where it ends: a tick ago and now; and the last known mouth
        boolean blocked, struck;
    }
    private static final Map<Integer, Track> tracks = new HashMap<>();
    /** Half-dragon breaths in the world now. */
    private static final java.util.List<SpellFx> small = new java.util.ArrayList<>();
    private static net.minecraft.world.level.Level world;
    private static float engulfed, engulfedBefore, rumble;
    private static BreathStyle around = BreathStyle.FIRE;
    private static boolean reported;

    private static boolean breathing(InfernoDragon d) { return d.action() == 2 || d.action() == 9; }

    @SubscribeEvent public static void tick(ClientTickEvent.Post event) {
        var mc = Minecraft.getInstance();
        if (mc.level != world) { tracks.clear(); world = mc.level; engulfed = engulfedBefore = rumble = 0; }
        if (mc.level == null || mc.isPaused() || !mc.level.tickRateManager().runsNormally()) return;
        small.clear();
        for (var e : mc.level.entitiesForRendering())
            if (e instanceof SpellFx fx) { if (fx.kind() == SpellFx.BREATH) small.add(fx); }
            else if (e instanceof InfernoDragon d && (breathing(d) || d.beamColor() != 0)) {
                var old = tracks.get(d.getId());
                if (old == null || old.over >= 0 && d.beamColor() != 0) {
                    var t = new Track(); t.dragon = d; t.style = look(d); t.seed = d.getId() * 31 + d.tickCount; tracks.put(d.getId(), t);
                }
            }
        var eye = mc.getCameraEntity() == null ? null : mc.getCameraEntity().getEyePosition();
        float inside = 0; rumble = 0;
        for (var it = tracks.values().iterator(); it.hasNext(); ) {
            var t = it.next(); var d = t.dragon;
            boolean firing = d.beamColor() != 0 && !d.isRemoved();
            if (firing) {
                Vec3 end = d.getEyePosition().add(d.beamVector());
                if (t.fire < 0) { t.fire = 0; t.style = BreathStyle.ofColor(d.beamColor(), t.style); t.from = t.to = end; } else { t.fire++; t.from = t.to; t.to = t.to.lerp(end, .6); }
                t.blocked = d.beamVector().length() < range(d) - .3;
            } else if (t.fire >= 0) {
                t.fire++; t.over++;
                t.from = t.to;
                if (t.over > BreathDraw.FADE) { it.remove(); continue; }
            } else if (breathing(d) && !d.isRemoved()) {
                // The move opens with a few ticks of rearing up; breathing in takes the last sixteen before it fires.
                t.charge++;
            } else { it.remove(); continue; }
            t.mouth = d.isRemoved() && t.mouth != null ? t.mouth : d.mouth(1);
            if (eye == null || t.fire < 0) continue;
            float power = t.over < 0 ? 1 : Math.max(0, 1 - t.over / BreathDraw.FADE);
            rumble = Math.max(rumble, power * (float) Math.max(0, 1 - Math.sqrt(near(eye, t.mouth, t.to)) / 16));
            if (t.over < 0 && t.fire >= BreathDraw.REACH && within(d, eye, t.to)) {
                inside = 1; around = t.style;
                if (!t.struck) { t.struck = true; if (mc.options.getCameraType().isFirstPerson()) ImpactClient.receive(new ImpactFrame(2, t.style.mid)); }
            }
        }
        engulfedBefore = engulfed;
        engulfed = Math.clamp(engulfed + (inside > 0 ? .34f : -.16f), 0, 1);
    }

    /** What it will breathe, before it does: the element it looks like. */
    private static BreathStyle look(InfernoDragon d) { var a = TaoAffinity.find(d.art()); return a == null ? BreathStyle.FIRE : BreathStyle.of(a.key()); }
    static double range(InfernoDragon d) { var p = Profiles.live.get(d.art()); return p == null ? 26 : p.range(); }

    /** The same cone the server checks. */
    private static boolean within(InfernoDragon d, Vec3 at, Vec3 end) {
        Vec3 from = d.getEyePosition(), way = end.subtract(from);
        double length = way.length(), along = at.subtract(from).dot(way) / length;
        double r = BreathDraw.reach(along, d.getScale()) + .3;
        return along > 0 && along <= length + .1 && at.distanceToSqr(from.add(way.scale(along / length))) <= r * r;
    }
    private static double near(Vec3 p, Vec3 a, Vec3 b) {
        Vec3 way = b.subtract(a); double k = Math.clamp(p.subtract(a).dot(way) / Math.max(1e-6, way.lengthSqr()), 0, 1);
        return p.distanceToSqr(a.add(way.scale(k)));
    }

    @SubscribeEvent public static void draw(SubmitCustomGeometryEvent event) {
        var mc = Minecraft.getInstance();
        if (mc.level == null || tracks.isEmpty() && small.isEmpty()) return;
        Vec3 camera = event.getLevelRenderState().cameraRenderState.pos;
        float part = mc.getDeltaTracker().getGameTimeDeltaPartialTick(false);
        for (var fx : small) {
            Vec3 at = fx.position().subtract(camera);
            float time = fx.tickCount + part, stop = fx.life() - BreathDraw.FADE;
            BreathDraw.submit(event.getSubmitNodeCollector(), event.getPoseStack(), new BreathDraw.Shot(BreathStyle.values()[Math.clamp(fx.style(), 0, BreathStyle.values().length - 1)],
                at, at.add(Vec3.directionFromRotation(fx.getXRot(), fx.getYRot()).scale(fx.length())), fx.size(), 0, fx.length(), BreathDraw.CHARGE, time, time < stop ? -1 : time - stop, false, fx.getId()));
        }
        for (var t : tracks.values()) {
            var d = t.dragon;
            Vec3 mouth = d.isRemoved() ? t.mouth : d.mouth(part);
            if (mouth == null) continue;
            int wait = d.action() == 9 ? 3 : 7;
            float charge = t.fire >= 0 ? BreathDraw.CHARGE : t.charge + part - wait;
            if (charge < 0) continue;
            Vec3 end = t.fire < 0 ? mouth.add(Vec3.directionFromRotation(0, d.getViewYRot(part)).scale(8)) : t.from.lerp(t.to, part);
            mouth = mouth.add(end.subtract(mouth).normalize().scale(.4 * d.getScale()));     // just clear of the teeth
            BreathDraw.submit(event.getSubmitNodeCollector(), event.getPoseStack(), new BreathDraw.Shot(t.style, mouth.subtract(camera), end.subtract(camera),
                d.getScale(), (float) mouth.distanceTo(d.getEyePosition(part)), (float) range(d), charge, t.fire < 0 ? -1 : t.fire + part, t.over < 0 ? -1 : t.over + part, t.blocked, t.seed));
            if (eternia.dev.Smoke.ACTIVE && !reported && t.fire > 4) { reported = BreathTest.drawn = true; eternia.dev.Smoke.LOG.info("Eternia smoke: drew a dragon breath ({})", t.style.key()); }
        }
    }

    // ---- being inside it ------------------------------------------------------------------------------------------

    private static final Identifier[] RUSH = art("rush"), EDGE = art("edge");
    private static Identifier[] art(String name) {
        var all = new Identifier[4];
        for (int i = 0; i < 4; i++) all[i] = Identifier.fromNamespaceAndPath("eternia", "textures/fx/breath/" + name + "_" + i + ".png");
        return all;
    }

    private static float inside(float part) { return engulfedBefore + (engulfed - engulfedBefore) * part; }
    private static double effects() { return Minecraft.getInstance().options.screenEffectScale().get(); }

    @SubscribeEvent public static void overlay(RenderGuiLayerEvent.Post e) {
        if (!e.getName().equals(VanillaGuiLayers.CAMERA_OVERLAYS)) return;
        var mc = Minecraft.getInstance();
        float k = inside(mc.getDeltaTracker().getGameTimeDeltaPartialTick(false)) * (float) effects();
        if (k <= .01f || !mc.options.getCameraType().isFirstPerson()) return;
        var g = e.getGuiGraphics();
        int w = g.guiWidth(), h = g.guiHeight(), frame = (int) (ImpactClient.clock.getAsLong() / 55_000_000L);
        // Flames, frost or slime of the element's own colours lick in from the edges, with ink and bright speed lines over them.
        int solid = (int) (255 * k) << 24;
        float in = 1.35f - .35f * k;
        paint(g, EDGE, w, h, frame / 2, in, solid | around.ink);
        paint(g, EDGE, w, h, frame / 2, in + .06f, solid | around.deep);
        paint(g, EDGE, w, h, frame / 2, in + .2f, solid | around.mid);
        paint(g, RUSH, w, h, frame, 1.06f, (int) (235 * k) << 24 | around.ink);
        paint(g, RUSH, w, h, frame, 1.12f, (int) (255 * k) << 24 | around.bright);
        paint(g, RUSH, w, h, frame + 2, 1.3f, (int) (255 * k) << 24 | around.hot);
    }
    private static void paint(net.minecraft.client.gui.GuiGraphicsExtractor g, Identifier[] art, int w, int h, int frame, float size, int color) {
        int tw = (int) (w * size), th = (int) (h * size * 1.05f);
        PortGui.blitTint(g, art[Math.floorMod(frame, 4)], (w - tw) / 2, (h - th) / 2, 0, 0, tw, th, tw, th, color);
    }

    @SubscribeEvent public static void shake(ViewportEvent.ComputeCameraAngles e) {
        float part = (float) e.getPartialTick();
        double k = effects() * (.35 * rumble + 1.1 * inside(part));
        if (k <= .01) return;
        double t = ImpactClient.clock.getAsLong() / 1e6;
        e.setPitch(e.getPitch() + (float) (k * Math.sin(t * .071)));
        e.setYaw(e.getYaw() + (float) (k * .8 * Math.sin(t * .053 + 1)));
        e.setRoll(e.getRoll() + (float) (k * .9 * Math.sin(t * .061 + 2)));
    }

    @SubscribeEvent public static void zoom(ViewportEvent.ComputeFov e) {
        float k = inside((float) e.getPartialTick()) * (float) effects();
        if (k > .01f) e.setFOV(e.getFOV() * (1 + .12f * k));
    }
}
