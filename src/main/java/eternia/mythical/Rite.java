package eternia.mythical;

import eternia.vfx.SpellFx;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Predicate;
import java.util.function.Supplier;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.item.ItemStack;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.event.server.ServerStoppingEvent;
import net.neoforged.neoforge.event.tick.LevelTickEvent;

/**
 * The rite that calls a mythical beast. Something at the centre under open sky, a block three steps away on each of the
 * four sides, another on each diagonal two steps out, and the beast's own invitation. The ring is taken; the centre stays.
 * Break the ring before it finishes and the invitation falls back out.
 */
final class Rite {
    /** Which beast answers, and what its ring is made of. */
    record Calling(String beast, String name, Supplier<? extends EntityType<? extends MythicalBeast>> type, Predicate<BlockState> centre, Predicate<BlockState> side, Predicate<BlockState> corner,
                   Supplier<Item> invitation, String needs, String rest, int bright, int deep, int arrival) { }
    static final Calling AURELITH = new Calling("aurelith", "Aurelith", Mythical.AURELITH, s -> s.is(Blocks.LODESTONE), s -> s.is(Blocks.GOLD_BLOCK), s -> s.is(Blocks.AMETHYST_BLOCK), () -> Mythical.DOWN_PAYMENT.get(),
        "The lodestone needs a gold block 3 blocks out on each side and an amethyst block 2 out on each diagonal.", "is still paying off its last fight", Aurelith.GOLD, Aurelith.VIOLET, Aurelith.Move.EMERGE.ordinal());
    static final Calling OHMEN = new Calling("ohmen", "Ohmen", Mythical.OHMEN, s -> s.is(BlockTags.LIGHTNING_RODS), s -> s.is(Blocks.REDSTONE_BLOCK), s -> s.is(BlockTags.COPPER), () -> Mythical.RED_FLAG.get(),
        "The lightning rod needs a redstone block 3 blocks out on each side and a copper block 2 out on each diagonal.", "is still recharging", Ohmen.HEAT[1], Ohmen.HEAT[0], Ohmen.Move.ARRIVE.ordinal());
    static final Calling[] ALL = {AURELITH, OHMEN};
    private static final int[][] SIDES = {{0, -3}, {3, 0}, {0, 3}, {-3, 0}}, CORNERS = {{2, -2}, {2, 2}, {-2, 2}, {-2, -2}};
    /** Ticks: one side block is taken every STEP, then the corners, then the beast comes. */
    static final int STEP = 30, SHATTER = 4 * STEP + 20, WAKE = SHATTER + 40;
    static final List<Rite> ACTIVE = new ArrayList<>();
    final Calling who; final ServerLevel w; final BlockPos at; int age;
    private Rite(Calling who, ServerLevel w, BlockPos at) { this.who = who; this.w = w; this.at = at; }

    /** Why the rite cannot begin here, or null when it can. */
    static Component refusal(Calling who, ServerLevel w, BlockPos at) {
        BlockPos there = Ledger.of(w).where(who.beast);
        if (there != null) return Component.literal(who.name + " is already awake, near " + there.getX() + ", " + there.getZ() + ". There is only one.");
        long rest = Ledger.of(w).rest(who.beast, w.getGameTime());
        if (rest > 0) return Component.literal(who.name + " " + who.rest + ". Come back in " + (rest + 23999) / 24000 + " days.");
        for (Rite r : ACTIVE) return Component.literal("Another rite is already under way.");
        if (!ring(w, at, SIDES, who.side, 0) || !ring(w, at, CORNERS, who.corner, 0)) return Component.literal(who.needs);
        for (int[] o : SIDES) if (!w.canSeeSky(at.offset(o[0] * 2, 1, o[1] * 2)) || !w.canSeeSky(at.above())) return Component.literal("It is far too big to wake up indoors. The ring needs open sky.");
        return null;
    }
    private static boolean ring(ServerLevel w, BlockPos at, int[][] spots, Predicate<BlockState> block, int from) {
        for (int i = from; i < spots.length; i++) if (!block.test(w.getBlockState(at.offset(spots[i][0], 0, spots[i][1])))) return false;
        return true;
    }
    static void begin(Calling who, ServerLevel w, BlockPos at) {
        ACTIVE.add(new Rite(who, w, at.immutable()));
        w.playSound(null, at, SoundEvents.BEACON_ACTIVATE, SoundSource.BLOCKS, 2f, .5f);
        SpellFx.spawn(w, Vec3.atBottomCenterOf(at), SpellFx.CIRCLE, who.deep, 4.5f, WAKE, null, 0);
    }

    static void tick(LevelTickEvent.Post e) { if (e.getLevel() instanceof ServerLevel w) ACTIVE.removeIf(r -> r.w == w && r.step()); }
    static void stopping(ServerStoppingEvent e) { ACTIVE.forEach(Rite::refund); ACTIVE.clear(); }
    private void refund() { Block.popResource(w, at.above(), new ItemStack(who.invitation.get())); }

    /** One tick; true when the rite is over. */
    boolean step() {
        int taken = Math.min(4, age / STEP); age++;
        boolean whole = who.centre.test(w.getBlockState(at)) && ring(w, at, SIDES, who.side, taken) && (age > SHATTER || ring(w, at, CORNERS, who.corner, 0));
        if (!whole) { refund(); w.playSound(null, at, SoundEvents.BEACON_DEACTIVATE, SoundSource.BLOCKS, 2f, .6f); return true; }
        Vec3 heart = Vec3.atCenterOf(at).add(0, 2.2, 0);
        if (age <= 4 * STEP && age % STEP == 0) {
            int[] o = SIDES[age / STEP - 1]; BlockPos p = at.offset(o[0], 0, o[1]); Vec3 from = Vec3.atCenterOf(p);
            w.destroyBlock(p, false);
            SpellFx.spawn(w, from, SpellFx.BEAM, who.bright, .4f, 16, heart.subtract(from), (float) heart.distanceTo(from));
            SpellFx.spawn(w, heart, SpellFx.SPHERE, who.bright, .5f + age * .012f, STEP + 6, null, 0);
            w.playSound(null, p, SoundEvents.BELL_RESONATE, SoundSource.BLOCKS, 2f, .5f + age * .004f);
        }
        if (age == SHATTER) {
            for (int[] o : CORNERS) w.destroyBlock(at.offset(o[0], 0, o[1]), false);
            SpellFx.spawn(w, Vec3.atBottomCenterOf(at), SpellFx.VORTEX, who.deep, 14, WAKE - SHATTER, null, 0);
            SpellFx.spawn(w, Vec3.atBottomCenterOf(at), SpellFx.PILLAR, who.bright, 2.5f, WAKE - SHATTER + 20, null, 80);
            w.playSound(null, at, SoundEvents.WARDEN_SONIC_CHARGE, SoundSource.HOSTILE, 5f, .4f);
        }
        if (age < WAKE) return false;
        wake(who, w, Vec3.atBottomCenterOf(at.above()), true);
        return true;
    }

    /** The beast arrives here, throwing everyone clear. */
    static MythicalBeast wake(Calling who, ServerLevel w, Vec3 at, boolean grand) {
        MythicalBeast a = who.type.get().create(w, EntitySpawnReason.TRIGGERED);
        if (a == null) return null;
        ServerPlayer near = (ServerPlayer) w.getNearestPlayer(at.x, at.y, at.z, 64, false);
        float yaw = near == null ? 0 : (float) Math.toDegrees(Math.atan2(near.getZ() - at.z, near.getX() - at.x)) - 90f;
        a.snapTo(at.x, at.y, at.z, yaw, 0); a.setYBodyRot(yaw); a.setYHeadRot(yaw);
        a.setEnergy(30);
        if (grand) {
            a.begin(who.arrival);
            for (var p : w.getEntitiesOfClass(net.minecraft.world.entity.player.Player.class, a.getBoundingBox().inflate(7))) {
                Vec3 out = p.position().subtract(at).multiply(1, 0, 1).normalize().scale(1.6); p.push(out.x, .6, out.z); MythicalBeast.shove(p);
            }
        }
        w.addFreshEntity(a);
        return a;
    }
}
