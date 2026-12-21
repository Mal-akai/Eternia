package eternia.vfx.mixin;

/** Lets a render state carry the id of the entity it was made from (for cast poses). */
public interface PoseHolder {
    int eternia$entity();
    void eternia$setEntity(int id);
}
