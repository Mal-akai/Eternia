package eternia.mythical;

import eternia.vfx.SpellFx;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.event.server.ServerStoppingEvent;
import net.neoforged.neoforge.event.tick.LevelTickEvent;

/**
 * The rite that wakes Aurelith. A lodestone (its pull) under open sky, a gold block three steps away on each of the four
 * sides, an amethyst block on each diagonal two steps out, and a Down Payment. The gold and amethyst are taken; the
 * lodestone stays. Break the ring before it finishes and the Down Payment falls back out.
 */
final class Rite {
    private static final int[][] GOLD = {{0, -3}, {3, 0}, {0, 3}, {-3, 0}}, GEMS = {{2, -2}, {2, 2}, {-2, 2}, {-2, -2}};
    /** Ticks: one gold block is taken every STEP, then the amethyst, then the ground opens. */
    static final int STEP = 30, SHATTER = 4 * STEP + 20, WAKE = SHATTER + 40;
    static final List<Rite> ACTIVE = new ArrayList<>();
    final ServerLevel w; final BlockPos at; int age;
    private Rite(ServerLevel w, BlockPos at) { this.w = w; this.at = at; }

    /** Why the rite cannot begin here, or null when it can. */
    static Component refusal(ServerLevel w, BlockPos at) {
        BlockPos there = Ledger.of(w).where("aurelith");
        if (there != null) return Component.literal("Aurelith is already awake, near " + there.getX() + ", " + there.getZ() + ". There is only one.");
        long rest = Ledger.of(w).rest("aurelith", w.getGameTime());
        if (rest > 0) return Component.literal("Aurelith is still paying off its last fight. Come back in " + (rest + 23999) / 24000 + " days.");
        for (Rite r : ACTIVE) return Component.literal("A Down Payment is already being counted.");
        if (!ring(w, at, GOLD, Blocks.GOLD_BLOCK, 0) || !ring(w, at, GEMS, Blocks.AMETHYST_BLOCK, 0))
            return Component.literal("The lodestone needs a gold block 3 blocks out on each side and an amethyst block 2 out on each diagonal.");
        for (int[] o : GOLD) if (!w.canSeeSky(at.offset(o[0] * 2, 1, o[1] * 2)) || !w.canSeeSky(at.above())) return Component.literal("It is far too big to wake up indoors. The ring needs open sky.");
        return null;
    }
    private static boolean ring(ServerLevel w, BlockPos at, int[][] spots, Block block, int from) {
        for (int i = from; i < spots.length; i++) if (!w.getBlockState(at.offset(spots[i][0], 0, spots[i][1])).is(block)) return false;
        return true;
    }
    static void begin(ServerLevel w, BlockPos at) {
        ACTIVE.add(new Rite(w, at.immutable()));
        w.playSound(null, at, SoundEvents.BEACON_ACTIVATE, SoundSource.BLOCKS, 2f, .5f);
        SpellFx.spawn(w, Vec3.atBottomCenterOf(at), SpellFx.CIRCLE, Aurelith.VIOLET, 4.5f, WAKE, null, 0);
    }

    static void tick(LevelTickEvent.Post e) { if (e.getLevel() instanceof ServerLevel w) ACTIVE.removeIf(r -> r.w == w && r.step()); }
    static void stopping(ServerStoppingEvent e) { ACTIVE.forEach(Rite::refund); ACTIVE.clear(); }
    private void refund() { Block.popResource(w, at.above(), new ItemStack(Mythical.DOWN_PAYMENT.get())); }

    /** One tick; true when the rite is over. */
    boolean step() {
        int taken = Math.min(4, age / STEP); age++;
        boolean whole = w.getBlockState(at).is(Blocks.LODESTONE) && ring(w, at, GOLD, Blocks.GOLD_BLOCK, taken) && (age > SHATTER || ring(w, at, GEMS, Blocks.AMETHYST_BLOCK, 0));
        if (!whole) { refund(); w.playSound(null, at, SoundEvents.BEACON_DEACTIVATE, SoundSource.BLOCKS, 2f, .6f); return true; }
        Vec3 heart = Vec3.atCenterOf(at).add(0, 2.2, 0);
        if (age <= 4 * STEP && age % STEP == 0) {
            int[] o = GOLD[age / STEP - 1]; BlockPos p = at.offset(o[0], 0, o[1]); Vec3 from = Vec3.atCenterOf(p);
            w.destroyBlock(p, false);
            SpellFx.spawn(w, from, SpellFx.BEAM, Aurelith.GOLD, .4f, 16, heart.subtract(from), (float) heart.distanceTo(from));
            SpellFx.spawn(w, heart, SpellFx.SPHERE, Aurelith.GOLD, .5f + age * .012f, STEP + 6, null, 0);
            w.playSound(null, p, SoundEvents.BELL_RESONATE, SoundSource.BLOCKS, 2f, .5f + age * .004f);
        }
        if (age == SHATTER) {
            for (int[] o : GEMS) w.destroyBlock(at.offset(o[0], 0, o[1]), false);
            SpellFx.spawn(w, Vec3.atBottomCenterOf(at), SpellFx.VORTEX, Aurelith.VIOLET, 14, WAKE - SHATTER, null, 0);
            SpellFx.spawn(w, Vec3.atBottomCenterOf(at), SpellFx.PILLAR, Aurelith.GOLD, 2.5f, WAKE - SHATTER + 20, null, 80);
            w.playSound(null, at, SoundEvents.WARDEN_SONIC_CHARGE, SoundSource.HOSTILE, 5f, .4f);
        }
        if (age < WAKE) return false;
        wake(w, Vec3.atBottomCenterOf(at.above()), true);
        return true;
    }

    /** Aurelith climbs out of the ground here, throwing everyone clear. */
    static Aurelith wake(ServerLevel w, Vec3 at, boolean grand) {
        Aurelith a = Mythical.AURELITH.get().create(w, EntitySpawnReason.TRIGGERED);
        if (a == null) return null;
        ServerPlayer near = (ServerPlayer) w.getNearestPlayer(at.x, at.y, at.z, 64, false);
        float yaw = near == null ? 0 : (float) Math.toDegrees(Math.atan2(near.getZ() - at.z, near.getX() - at.x)) - 90f;
        a.snapTo(at.x, at.y, at.z, yaw, 0); a.setYBodyRot(yaw); a.setYHeadRot(yaw);
        a.setEnergy(30);
        if (grand) {
            a.begin(Aurelith.Move.EMERGE);
            for (var p : w.getEntitiesOfClass(net.minecraft.world.entity.player.Player.class, a.getBoundingBox().inflate(7))) {
                Vec3 out = p.position().subtract(at).multiply(1, 0, 1).normalize().scale(1.6); p.push(out.x, .6, out.z); MythicalBeast.shove(p);
            }
        }
        w.addFreshEntity(a);
        return a;
    }
}
