package eternia.science;

import eternia.artisans.PlayerPoints;
import eternia.text.Emphasis;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/**
 * The Second Self. A soul is a pattern, and an Aetherium spine is good enough to carry it. When the first body dies, the
 * pattern moves to the second, and the machine rebuilds the first one round it from what it knows.
 */
final class Second extends Machines.Working {
    static final double WATTS = 10e3, FULL = 3e6;
    private static final String KEY = "sciSelf";
    /** Players who have just come back from death, and the ticks until their second self may call them. */
    private static final Map<UUID, Integer> CALLED = new HashMap<>();
    Second(Properties p) { super(p); }

    @Override void work(BlockState s, ServerLevel l, BlockPos at) { run(l, at, Works.of(l)); }
    static void run(ServerLevel l, BlockPos at, Works works) {
        double held = works.pack(at), used = Math.min(works.stored(at), Math.min(WATTS, FULL - held));
        works.charge(at, works.stored(at) - used);
        works.saw(at, used);
        if (used > 0) works.pack(at, held + used);
        if (held + used >= FULL && works.program(at) != null) l.sendParticles(ParticleTypes.SOUL, at.getX() + .5, at.getY() + 1, at.getZ() + .5, 1, .3, .4, .3, .01);
    }
    static String place(ServerLevel l, BlockPos at) { return l.dimension().identifier() + "|" + at.asLong(); }
    /** Makes it the second self of this player, who has only one. */
    @Override String sneak(ServerPlayer p, BlockState s, BlockPos at) { return link(p, at, Works.of(p.level())); }
    static String link(ServerPlayer p, BlockPos at, Works works) {
        var now = works.program(at);
        if (now != null && !now.owner().equals(p.getStringUUID())) return "{-It is somebody else already.}";
        works.program(at, new Works.Program(p.getScoreboardName(), p.getStringUUID()));
        PlayerPoints.journal(p).putString(KEY, place(p.level(), at));
        PlayerPoints.save(p);
        return "{+It knows your soul now.} When it is full and you die, **you wake up here with all your things**.";
    }
    @Override String report(BlockState s, ServerLevel l, BlockPos at) {
        var works = Works.of(l);
        var who = works.program(at);
        double full = works.pack(at) / FULL;
        String power = full >= 1 ? "{+Ready.}" : "**" + Math.round(full * 100) + "%** full" + (works.watts(at) < 1 ? ", {-no power}: 10 kW" : "") + ".";
        return who == null ? power + " **Sneak and use** it to give it your soul's pattern." : "**" + who.spell() + "**'s second self. " + power + " It wakes them once, then has to **fill up again**.";
    }

    static void died(ServerPlayer p) { if (!PlayerPoints.journal(p).getStringOr(KEY, "").isEmpty()) CALLED.put(p.getUUID(), 20); }
    static void tick(ServerPlayer p) {
        if (CALLED.isEmpty()) return;
        Integer left = CALLED.get(p.getUUID());
        if (left == null) return;
        if (left > 0) { CALLED.put(p.getUUID(), left - 1); return; }
        CALLED.remove(p.getUUID());
        String no = wake(p);
        if (no != null) p.sendSystemMessage(Emphasis.CHAT.of(no));
    }
    /** Null when they stand beside it again, or why not. */
    static String wake(ServerPlayer p) {
        var key = PlayerPoints.journal(p).getStringOr(KEY, "").split("\\|");
        if (key.length != 2) return null;
        var l = p.level().getServer().getLevel(ResourceKey.create(Registries.DIMENSION, Identifier.parse(key[0])));
        var at = BlockPos.of(Long.parseLong(key[1]));
        if (l != null) l.getChunk(at);
        var works = l == null ? null : Works.of(l);
        var who = works == null || !l.getBlockState(at).is(Science.SECOND.get()) ? null : works.program(at);
        if (who == null || !who.owner().equals(p.getStringUUID())) {
            PlayerPoints.journal(p).remove(KEY);
            PlayerPoints.save(p);
            return "{-Your Second Self is gone.} Somebody broke it.";
        }
        if (works.pack(at) < FULL) return "{-Your Second Self was not full.} It needs 3 MJ, which is 5 minutes of power.";
        if (Stars.Dormancy.sleeps(l, Vec3.atCenterOf(at))) return "{-Your Second Self sleeps in an Anti-Energy Field.}";
        Vec3 to = null;
        for (var q : BlockPos.betweenClosed(at.offset(-1, 0, -1), at.offset(1, 1, 1))) {
            if (to == null && l.getBlockState(q).getCollisionShape(l, q).isEmpty() && l.getBlockState(q.above()).getCollisionShape(l, q.above()).isEmpty()
                && !l.getBlockState(q.below()).getCollisionShape(l, q.below()).isEmpty() && l.getFluidState(q).isEmpty()) to = Vec3.atBottomCenterOf(q);
        }
        if (to == null) return "{-There is no room beside your Second Self.}";
        String no = eternia.death.Fallen.wake(p, l, to, "You woke up in your **Second Self**.");
        if (no != null) return no;
        works.pack(at, 0);
        l.sendParticles(ParticleTypes.SOUL_FIRE_FLAME, to.x, to.y + 1, to.z, 40, .4, .8, .4, .05);
        l.playSound(null, at, SoundEvents.TOTEM_USE, SoundSource.BLOCKS, 1, .7f);
        return null;
    }
}
