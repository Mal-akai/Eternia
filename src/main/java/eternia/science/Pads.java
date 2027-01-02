package eternia.science;

import eternia.text.Emphasis;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * Teleport Pads. One pad reads whoever stands on it and takes them apart, the other puts them together from what it was
 * told. Quantum mechanics allows no copy, so the original is always gone. Both ends hold the energy for a jump ready.
 */
final class Pads extends Machines.Working {
    static final double WATTS = 10e3, FULL = 600e3, EACH = 20e3, BLOCK = 100;
    private static final VoxelShape SHAPE = Block.box(0, 0, 0, 16, 6, 16);
    Pads(Properties p) { super(p); }
    @Override protected VoxelShape getShape(BlockState s, BlockGetter l, BlockPos at, CollisionContext c) { return SHAPE; }

    /** Joules to send one body or one thing this far. The signal grows weaker with the distance, so it has to start louder. */
    static double cost(double blocks) { return EACH + BLOCK * blocks; }

    /** The pad each player picked first, and those who just arrived on a pad and have to step off it before they can go again. */
    private static final Map<UUID, BlockPos> FIRST = new HashMap<>();
    private static final Map<UUID, BlockPos> ARRIVED = new HashMap<>();
    /** Seconds somebody has stood on each pad. */
    private static final Map<BlockPos, Integer> STOOD = new HashMap<>();

    static BlockPos other(Works works, BlockPos at) {
        var g = works.program(at);
        return g == null ? null : BlockPos.of(Long.parseLong(g.spell()));
    }
    /** Sneak and use the one, then the other. */
    static String link(ServerPlayer p, BlockPos at, Works works) {
        var l = p.level();
        var a = FIRST.remove(p.getUUID());
        if (a == null || a.equals(at) || !eternia.world.Loaded.at(l, a) && !(l.getChunk(a) != null) || !l.getBlockState(a).is(Science.PAD.get())) {
            FIRST.put(p.getUUID(), at.immutable());
            return "{+First pad.} Now **sneak and use the other one**, in the same world.";
        }
        for (var q : List.of(a, at)) { var old = other(works, q); if (old != null) works.program(old, null); }
        works.program(a, new Works.Program(Long.toString(at.asLong()), p.getStringUUID()));
        works.program(at, new Works.Program(Long.toString(a.asLong()), p.getStringUUID()));
        l.playSound(null, at, SoundEvents.RESPAWN_ANCHOR_CHARGE, SoundSource.BLOCKS, 1, 1.4f);
        double far = Math.sqrt(a.distSqr(at));
        return cost(far) > FULL ? "{-Linked, but it is too far.} A pad holds enough for **" + Math.round((FULL - EACH) / BLOCK) + " blocks**, and this is " + Math.round(far) + "."
            : "{+Linked}, **" + Math.round(far) + " blocks** apart. Each jump costs **" + Math.round(cost(far) / 1000) + " kJ** for everyone and everything on the pad.";
    }

    @Override void work(BlockState s, ServerLevel l, BlockPos at) { run(l, at, Works.of(l)); }
    /** One second. Returns how many went. */
    static int run(ServerLevel l, BlockPos at, Works works) {
        double held = works.cut(at), used = Math.min(works.stored(at), Math.min(WATTS, FULL - held));
        works.charge(at, works.stored(at) - used);
        works.saw(at, used);
        works.cut(at, held += used);
        var box = new AABB(at).expandTowards(0, 1.2, 0);
        ARRIVED.entrySet().removeIf(e -> e.getValue().equals(at) && !(l.getEntity(e.getKey()) instanceof Entity x && x.getBoundingBox().intersects(box)));
        var to = other(works, at);
        var on = l.getEntities((Entity) null, box, e -> e.isAlive() && !e.isSpectator() && !e.isPassenger() && !e.isVehicle() && !at.equals(ARRIVED.get(e.getUUID()))
            && !(e instanceof eternia.vfx.SpellFx) && !(e instanceof net.minecraft.world.entity.Display) && !(e instanceof net.minecraft.world.entity.decoration.Mannequin));
        if (to == null || on.isEmpty()) { STOOD.remove(at); return 0; }
        double each = cost(Math.sqrt(to.distSqr(at)));
        if (held < each) {
            STOOD.remove(at);
            for (var e : on) if (e instanceof ServerPlayer p) p.sendOverlayMessage(Emphasis.CHAT.of("Charging, **" + Math.round(100 * held / each) + "%**" + (used < 1 ? ". {-No power}" : "")));
            return 0;
        }
        l.sendParticles(ParticleTypes.PORTAL, at.getX() + .5, at.getY() + 1, at.getZ() + .5, 30, .3, .6, .3, .3);
        if (STOOD.merge(at.immutable(), 1, Integer::sum) < 3) {
            for (var e : on) if (e instanceof ServerPlayer p) p.sendOverlayMessage(Emphasis.CHAT.of("**Reading you.** Hold on, or {-step off}."));
            return 0;
        }
        STOOD.remove(at);
        l.getChunk(to);
        if (!l.getBlockState(to).is(Science.PAD.get())) { works.program(at, null); return 0; }
        if (!l.getBlockState(to.above()).getCollisionShape(l, to.above()).isEmpty() || !l.getBlockState(to.above(2)).getCollisionShape(l, to.above(2)).isEmpty()) {
            for (var e : on) if (e instanceof ServerPlayer p) p.sendOverlayMessage(Emphasis.CHAT.of("{-Something stands on the other pad.} It needs **2 blocks** of room."));
            return 0;
        }
        int went = 0;
        for (var e : on) {
            if (held < each) break;
            held -= each;
            ARRIVED.put(e.getUUID(), to);
            if (e instanceof ServerPlayer p && !eternia.dev.Mock.is(p) && p.getInventory().countItem(eternia.forging.Forging.HIIHIIROKANE.get()) > 0) Research.quest(p, "b7");
            e.teleportTo(to.getX() + .5, to.getY() + .4, to.getZ() + .5);
            went++;
        }
        works.cut(at, held);
        for (var q : List.of(at, to)) {
            l.playSound(null, q, SoundEvents.PLAYER_TELEPORT, SoundSource.BLOCKS, 1, 1.2f);
            l.sendParticles(ParticleTypes.REVERSE_PORTAL, q.getX() + .5, q.getY() + 1, q.getZ() + .5, 50, .3, .8, .3, .1);
        }
        return went;
    }
    @Override protected void affectNeighborsAfterRemoval(BlockState s, ServerLevel l, BlockPos at, boolean moved) {
        if (!l.getBlockState(at).is(this)) { var w = Works.of(l); var to = other(w, at); if (to != null) w.program(to, null); STOOD.remove(at); }
        super.affectNeighborsAfterRemoval(s, l, at, moved);
    }
    @Override String report(BlockState s, ServerLevel l, BlockPos at) {
        var works = Works.of(l);
        var to = other(works, at);
        if (to == null) return "{-Not linked.} **Sneak and use** this pad, then the other one.";
        double each = cost(Math.sqrt(to.distSqr(at)));
        return "Leads to **X " + to.getX() + ", Y " + to.getY() + ", Z " + to.getZ() + "** • holds **" + Math.round(works.cut(at) / 1000) + " of 600 kJ**, a jump takes **" + Math.round(each / 1000) + "**" + (works.watts(at) < 1 && works.cut(at) < each ? " • {-no power}" : "") + ". **Stand on it for 3 seconds.**";
    }
}
