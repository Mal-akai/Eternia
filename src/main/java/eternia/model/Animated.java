package eternia.model;

/**
 * Implemented by entities drawn with Eternia's model engine. The model, animations and texture are looked up
 * by name under the given namespace (see {@link Assets}).
 */
public interface Animated {
    String modelNamespace();
    String modelName();
    /** Animation file, for models that share one set of moves. */
    default String animationName() { return modelName(); }
    /** Texture path inside the namespace, e.g. "textures/entity/rig_test.png". */
    String texturePath();
    /** Optional texture holding only the pixels that shine in the dark, laid out like the main one; null for none. */
    default String glowPath() { return null; }
    /** Optional full texture id ("minecraft:textures/...") for one bone, in place of the entity's own; null for its own. */
    default String boneTexture(String bone) { return null; }
    /** How thick the cloud of dust round it is, 0 to 1. In a thick one only its eyes can be seen. */
    default float veil(float partialTicks) { return 0; }
    /** Where the left eye is on the "head" bone, as authored, for eyes that shine out of the dust; null for none. */
    default float[] eye() { return null; }
    /** What it carries, drawn at the end of its "jaw" bone; empty for nothing. */
    default net.minecraft.world.item.ItemStack held() { return net.minecraft.world.item.ItemStack.EMPTY; }
    /** Overall size multiplier applied when drawing (growth stages, variants). */
    default float modelScale() { return 1f; }
    /** True when the creature has its own death animation, so it should not tip over like vanilla mobs. */
    default boolean ownDeath() { return false; }
    /** Chooses what the body layer plays this frame. Client-side visuals only. */
    void animate(Animator.Layer body, float ageInTicks);
    /** Optional second layer played over the body (head, jaw, attacks); it overrides only the bones its animation drives. */
    default void animateHead(Animator.Layer head, float ageInTicks) {}
    /** Changes the pose after the animations, before it is drawn: a neck that follows the eyes, a body leaning into a turn. */
    default void bend(Pose pose, float partialTicks) {}
    /** Which way the body faces as drawn, in degrees; {@code turned} is where the game has it. */
    default float facing(float turned, float partialTicks) { return turned; }
    /** Called on the client after this frame's pose is worked out, for effects that must start at a moving bone. */
    default void posed(GeoModel model, Rig rig, float partialTicks) {}
}
