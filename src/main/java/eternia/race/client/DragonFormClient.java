package eternia.race.client;

import eternia.dragonkind.DragonArt;
import eternia.model.Pose;
import eternia.model.client.GeoPuppet;
import eternia.model.client.GeoRenderer;
import eternia.race.DragonForm;
import eternia.race.DragonLook;
import eternia.race.NaturalWings;
import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.client.Minecraft;
import net.minecraft.client.entity.ClientAvatarEntity;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.util.Mth;
import net.minecraft.util.context.ContextKey;
import net.minecraft.world.entity.Avatar;
import net.minecraft.world.entity.player.Player;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RenderLivingEvent;
import net.neoforged.neoforge.client.renderstate.AvatarRenderStateModifier;
import net.neoforged.neoforge.client.renderstate.RegisterRenderStateModifiersEvent;

/** Draws the dragon in place of a player in dragon form: the wild dragons' own models and moves, driven by what the player does. */
@EventBusSubscriber(modid = "eternia", value = Dist.CLIENT)
public final class DragonFormClient {
    private DragonFormClient() {}
    private static final ContextKey<GeoRenderer.State> DRAGON = new ContextKey<>(HalfDragonClient.id("dragon_form"));
    private static final String CLIP = "animation.dragon.";
    /** A player's dragon next to a wild one of the same build. */
    private static final float SIZE = .78f;

    private static final class Body {
        final String key; final GeoPuppet puppet; final float size;
        int breaths; boolean swung; String move; float until, spread;
        Body(String key, DragonArt.Skin skin, int breaths) {
            this.key = key; size = 1 + (skin.size() - 1) / 2;   // builds differ less than in the wild: all have one hitbox
            this.breaths = breaths;
            puppet = new GeoPuppet("eternia", skin.model(), "graybox_dragon", skin.texture(), skin.glow());
        }
        void play(String clip, float now, float seconds, float speed) {
            if (clip.equals(move)) puppet.head.play(null, now);   // the same move twice starts over
            move = clip; until = now + seconds * 20 / speed;
            puppet.head.play(CLIP + clip, now);
            puppet.head.speed(speed, now);
        }
    }
    private static final Map<Avatar, Body> BODIES = new WeakHashMap<>();
    private static int drawn;

    @SubscribeEvent static void state(RegisterRenderStateModifiersEvent e) {
        e.registerAvatarEntityModifier(new AvatarRenderStateModifier() {
            @Override public <T extends Avatar & ClientAvatarEntity> void accept(T who, AvatarRenderState state) {
                var form = DragonForm.look(who);
                if (form == null || state.isSpectator) { if (!BODIES.isEmpty()) BODIES.remove(who); return; }
                state.setRenderData(DRAGON, pose(who, state, form));
                state.showCape = false;
            }
        });
    }

    private static GeoRenderer.State pose(Avatar who, AvatarRenderState state, DragonForm.Look form) {
        var look = who.getExistingDataOrNull(DragonLook.TYPE);
        String element = look == null || look.affinity().isEmpty() ? "fire" : look.affinity(), key = form.build() + "/" + element;
        var b = BODIES.get(who);
        if (b == null || !b.key.equals(key)) BODIES.put(who, b = new Body(key, DragonArt.skin(element, form.build()), form.breaths()));
        float now = state.ageInTicks, scale = SIZE * b.size * who.getScale() / 1.12f;
        body(who, b, now, scale);
        head(who, b, now, form);
        float yaw = Mth.clamp(Mth.wrapDegrees(state.yRot), -75, 75), pitch = Mth.clamp(state.xRot, -50, 50);
        return b.puppet.frame(now, scale, state, p -> neck(p, yaw, pitch));
    }

    private static void body(Avatar who, Body b, float now, float scale) {
        var step = who.position().subtract(who.xo, who.yo, who.zo);
        double along = step.horizontalDistance();
        boolean air = !who.onGround() && (who instanceof Player p && p.getAbilities().flying || high(who));
        String clip = who.isInWater() ? along > .03 ? "fly" : "hover"
            : air ? step.y < -.3 && along > .4 ? "glide" : along > .55 ? "sprint" : along > .12 ? "fly" : "hover"
            : along > .22 ? "run" : along > .02 ? "walk" : "idle";
        b.puppet.body.play(CLIP + clip, now);
        b.puppet.body.speed(switch (clip) {
            case "walk", "run" -> (float) Mth.clamp(along * 14 / scale / (clip.equals("run") ? 1.8 : 1), .6, 2.4);
            case "hover", "fly", "sprint" -> 1.3f;
            default -> 1f;
        }, now);
    }
    /** More than a hop above the ground. */
    private static boolean high(Avatar who) { return who.level().noCollision(who, who.getBoundingBox().move(0, -1.4, 0)); }

    private static void head(Avatar who, Body b, float now, DragonForm.Look form) {
        boolean swings = who.isSwinging();
        if (form.breaths() != b.breaths) { b.breaths = form.breaths(); b.play("breath", now, 2.5f, 1.4f); }
        else if (who instanceof Player p && NaturalWings.sweeping(p) && !"tail".equals(b.move)) b.play("tail", now, 1.2f, 1.3f);
        else if (swings && !b.swung && (b.move == null || b.until - now < 6)) b.play("bite".equals(b.move) ? "swipe" : "bite", now, 1f, 1.5f);
        b.swung = swings;
        if (b.move != null && now >= b.until) { b.move = null; b.puppet.head.play(null, now); }
    }

    /** The neck follows the eyes, a little at every joint. */
    private static void neck(Pose p, float yaw, float pitch) {
        for (String joint : new String[] {"neck1", "neck2", "neck3", "neck4", "head"}) {
            int bone = p.bone(joint);
            if (bone < 0) continue;
            p.setRotY(bone, p.rotY(bone) - yaw * Mth.DEG_TO_RAD / 5);
            p.setRotX(bone, p.rotX(bone) - pitch * Mth.DEG_TO_RAD / 5);
        }
    }

    // After the demon's own check, which hides whoever is inside a creature.
    @SubscribeEvent(priority = EventPriority.LOW) static void draw(RenderLivingEvent.Pre<?, ?, ?> e) {
        var s = e.getRenderState();
        var dragon = s.getRenderData(DRAGON);
        if (dragon == null) return;
        e.setCanceled(true);
        if (s.isInvisible) return;
        GeoPuppet.draw(dragon, e.getPoseStack(), e.getSubmitNodeCollector());
        if (s.nameTag != null) {   // above the raised head
            e.getPoseStack().pushPose();
            e.getPoseStack().translate(0, 1.1 * s.scale, 0);
            e.getSubmitNodeCollector().submitNameTag(e.getPoseStack(), s.nameTagAttachment, 0, s.nameTag, !s.isDiscrete, s.lightCoords,
                Minecraft.getInstance().gameRenderer.gameRenderState().levelRenderState.cameraRenderState);
            e.getPoseStack().popPose();
        }
        if (eternia.dev.Smoke.ACTIVE && ++drawn == 20) eternia.dev.Smoke.LOG.info("Eternia smoke: drew a player as a dragon");
    }

    /** The look arrives by itself; the bigger body has to follow it on this side too. */
    @SubscribeEvent static void tick(ClientTickEvent.Post e) {
        var level = Minecraft.getInstance().level;
        if (level == null) { BODIES.clear(); return; }
        for (var p : level.players()) {
            var size = p.getDimensions(p.getPose());
            if (DragonForm.in(p) ? p.getBbWidth() != size.width() : p.getBbWidth() > 1.5f && size.width() < p.getBbWidth()) p.refreshDimensions();
        }
    }
}
