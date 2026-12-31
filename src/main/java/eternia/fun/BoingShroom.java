package eternia.fun;

import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.event.entity.living.LivingFallEvent;

/**
 * Stand on it and it throws you about eight blocks up, every time, until you sneak. The landing after a bounce never
 * hurts. A player's own client does the throwing ({@link FunClient}), as it does for every move a player makes.
 */
final class BoingShroom extends Block {
    static final double UP = 1.2;
    /** How long after leaving a cap the next landing is free. */
    private static final int SOFT = 200;
    private record Bounce(int until, int count) {}
    private static final Map<ServerPlayer, Bounce> BOUNCES = new WeakHashMap<>();

    BoingShroom(Properties p) { super(p); }

    static boolean under(Entity e, double reach) { return eternia.world.Loaded.column(e.level(), e.blockPosition()) && e.level().getBlockState(BlockPos.containing(e.getX(), e.getY() - reach, e.getZ())).getBlock() instanceof BoingShroom; }

    @Override public void fallOn(Level level, BlockState state, BlockPos pos, Entity e, double distance) {
        if (!(level instanceof ServerLevel l) || !(e instanceof LivingEntity)) return;
        int n = 0;
        if (e instanceof ServerPlayer p) {
            var b = BOUNCES.get(p);
            n = b == null || distance < 1 ? 0 : b.count + 1;
            BOUNCES.put(p, new Bounce(p.tickCount + SOFT, n));
            if (n > 0 && n % 5 == 0) Fun.cheer(p, "BOING x" + n + "!", n == 5 ? "Hold {+sneak} to stop." : "", 0xec6e57);
        }
        int[] scale = {0, 2, 4, 7, 9, 12};
        Fun.sound(l, e.position(), SoundEvents.SLIME_SQUISH, 1f, 1.2f);
        Fun.sound(l, e.position(), SoundEvents.NOTE_BLOCK_PLING.value(), .8f, (float) Math.pow(2, (scale[Math.min(n, 5)] - 6) / 12.0));
        l.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, state), e.getX(), pos.getY() + 1.1, e.getZ(), 16, .5, .05, .5, .1);
    }

    @Override public void stepOn(Level level, BlockPos pos, BlockState on, Entity e) {
        if (!(e instanceof Player) && e instanceof LivingEntity && !level.isClientSide()) { var v = e.getDeltaMovement(); e.setDeltaMovement(v.x, UP * .8, v.z); e.needsSync = true; }
        super.stepOn(level, pos, on, e);
    }

    /** Server, every tick: whoever is on or just above a cap lands softly next time. */
    static void tick(ServerPlayer p) {
        if (!under(p, .3) && !under(p, 1.3)) return;
        var b = BOUNCES.get(p);
        BOUNCES.put(p, new Bounce(p.tickCount + SOFT, b == null ? 0 : b.count));
    }

    static void land(LivingFallEvent e) {
        if (!(e.getEntity() instanceof ServerPlayer p)) return;
        var b = BOUNCES.remove(p);
        if (b != null && b.until > p.tickCount) e.setCanceled(true);
    }
}
