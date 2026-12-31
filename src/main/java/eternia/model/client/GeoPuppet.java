package eternia.model.client;

import com.mojang.blaze3d.vertex.PoseStack;
import eternia.model.*;
import java.util.function.Consumer;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.resources.Identifier;

/** A model from Eternia's engine that belongs to no entity of its own: something else moves it and says where it is drawn. */
public final class GeoPuppet {
    private final String ns, name;
    private final Identifier texture, glow;
    private final GeoModel model;
    private final Animator animator;
    public final Animator.Layer body, head;
    public final Pose pose;
    private final Rig rig;

    public GeoPuppet(String ns, String name, String animations, String texture, String glow) {
        this.ns = ns; this.name = name;
        this.texture = Identifier.fromNamespaceAndPath(ns, texture);
        this.glow = glow == null ? null : Identifier.fromNamespaceAndPath(ns, glow);
        model = Assets.model(ns, name);
        animator = new Animator(model, Assets.animations(ns, animations));
        body = animator.layer("body", 5); head = animator.layer("head", 4);
        pose = new Pose(model); rig = new Rig(model);
    }

    /** This frame's picture. {@code bend} changes the pose after the animations, such as turning the neck. */
    public GeoRenderer.State frame(float ticks, float scale, LivingEntityRenderState like, Consumer<Pose> bend) {
        animator.pose(pose, ticks);
        bend.accept(pose);
        rig.solve(pose);
        var state = new GeoRenderer.State();
        state.pose(ns, name, model, rig);
        state.texture = texture; state.glow = glow; state.shine = glow == null ? null : GeoRenderer.shine(ns + ":" + name, state.mesh, glow); state.modelScale = scale;
        state.bodyRot = like.bodyRot; state.deathTime = like.deathTime; state.hasRedOverlay = like.hasRedOverlay; state.lightCoords = like.lightCoords;
        return state;
    }

    public static void draw(GeoRenderer.State state, PoseStack stack, SubmitNodeCollector collector) { GeoRenderer.draw(state, stack, collector); }
}
