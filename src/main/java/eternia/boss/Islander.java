package eternia.boss;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/** A boss of the End, where every island has an edge: it does not step over one, and comes back when it is thrown off. */
abstract class Islander extends Boss {
    private int falling;
    protected Islander(EntityType<? extends Boss> type, Level level) { super(type, level); }
    /** Whether there is ground under a point. */
    protected final boolean solid(ServerLevel w, Vec3 at) { return !Double.isNaN(Place.search(w, at, 3, 6)); }
    @Override protected boolean step(ServerLevel w, Vec3 at, double speed) {
        if (onGround() && !solid(w, position().add(at.subtract(position()).multiply(1, 0, 1).normalize().scale(getBbWidth() * .5 + .7)))) { face(at, turn()); halt(); return false; }
        return super.step(w, at, speed);
    }
    /** Call it every tick. */
    protected final void comeBack(ServerLevel w) {
        falling = onGround() ? 0 : falling + 1; if (den == null || getY() >= den.y - 14 && (falling <= 30 || !Double.isNaN(Place.search(w, position(), 1, 20)))) return;
        falling = 0; setDeltaMovement(Vec3.ZERO); teleportTo(den.x, den.y, den.z); playSound(SoundEvents.ENDERMAN_TELEPORT, 2, .7f);
    }
}
