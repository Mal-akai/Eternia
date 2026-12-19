package eternia.artisans;

import eternia.life.SoulView;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;

/**
 * Public bridge from the core's player Tao ledger (the player journal) to the shared {@link SoulView} contract,
 * so creature, ability and dragon code can treat players and creatures the same way. Also exposes the regional
 * ambient reservoir and the anti-farm ledger to other packages.
 */
public final class PlayerSouls {
    private PlayerSouls() {}

    public static SoulView of(ServerPlayer p) {
        return new SoulView() {
            public int capacity() { return Tao.capacity(Meditation.journal(p).getIntOr("tao", 0)); }
            public int current() { return Tao.current(Meditation.journal(p)); }
            public int drain(int amount) {
                var d = Meditation.journal(p);
                int taken = Math.max(0, Math.min(amount, Tao.current(d)));
                if (taken > 0) { d.putInt("taoLeft", Tao.current(d) - taken); Meditation.get(p).setDirty(); Energy.sync(p); }
                return taken;
            }
            public int receive(int amount, boolean overflow) {
                var d = Meditation.journal(p);
                int added = overflow ? Tao.kill(d, amount) : Tao.restore(d, amount, false);
                if (added > 0) { Meditation.get(p).setDirty(); Energy.sync(p); }
                return added;
            }
        };
    }

    /** Anti-farm multiplier for the next kill of {@code type} by this player, recording the kill. Returns the adjusted amount. */
    public static int harvest(ServerPlayer p, String type, int energy) {
        int out = Harvest.reward(Meditation.journal(p), type, Meditation.clock(p), energy);
        Meditation.get(p).setDirty();
        return out;
    }

    /** Returns Tao to the area's ambient reservoir. Returns what the area accepted (it may already be full). */
    public static int depositAmbient(ServerLevel level, BlockPos at, int amount) { return Ambient.deposit(level, at, amount); }

    public static void tell(ServerPlayer p, String message) { Artisans.tell(p, message); }
}
