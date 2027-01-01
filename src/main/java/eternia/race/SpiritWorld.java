package eternia.race;

import eternia.text.Voice;
import java.util.List;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.levelgen.Heightmap;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

/**
 * The spirit world: the same land as the overworld, seen from the other side. A Baron or Baroness steps across for free
 * and arrives on the same spot. Others can be taken along by sneaking beside them, but the living are not meant to stay.
 */
public final class SpiritWorld {
    private SpiritWorld() {}
    public static final ResourceKey<Level> DIMENSION = ResourceKey.create(Registries.DIMENSION, Physiology.id("spirit_world"));
    /** How long someone who is not a Baron can stay, in ticks, and how near they must be to come along. */
    static final int VISIT = 6000;
    static final double HAND = 4;
    private static final String LEFT = "eternia_spirit_left";

    static void register() {
        NeoForge.EVENT_BUS.addListener((PlayerTickEvent.Post e) -> { if (e.getEntity() instanceof ServerPlayer p && p.tickCount % 20 == 0 && in(p)) second(p); });
    }
    static boolean in(ServerPlayer p) { return p.level().dimension().equals(DIMENSION); }

    static boolean cross(ServerPlayer p) {
        var server = p.level().getServer();
        boolean back = in(p);
        if (!back && !p.level().dimension().equals(Level.OVERWORLD)) return Demon.refuse(p, "{-The spirit world only lies behind the overworld.}");
        var to = server.getLevel(back ? Level.OVERWORLD : DIMENSION);
        if (to == null) return Demon.refuse(p, "{-There is no way across.}");
        Possession.leave(p, null);
        var party = new java.util.ArrayList<ServerPlayer>(List.of(p));
        for (var o : List.copyOf(((ServerLevel) p.level()).players())) if (o != p && o.isAlive() && o.isShiftKeyDown() && o.distanceToSqr(p) <= HAND * HAND) party.add(o);
        for (var o : party) move(o, to);
        return true;
    }

    private static void move(ServerPlayer p, ServerLevel to) {
        DemonArts.show(p, ParticleTypes.REVERSE_PORTAL, 40, SoundEvents.PORTAL_TRAVEL, 1.6f);
        double y = spot(p, to);
        p.teleportTo(to, p.getX(), y, p.getZ(), Set.of(), p.getYRot(), p.getXRot(), true);
        p.fallDistance = 0;
        p.getPersistentData().putInt(LEFT, VISIT);
        boolean there = to.dimension().equals(DIMENSION);
        Voice.WORLD.say(there ? "The spirit world" : "You are back among the living", there ? "The same land, without the living." + (Demon.tier(p) >= Demon.BARON ? " Cast **Between Worlds** to go back." : " {-It lets you stay 5 minutes.}") : "").to(p);
    }

    /** The height they already stand at, if there is room and a floor, or the surface above or below it. */
    private static double spot(ServerPlayer p, ServerLevel to) {
        BlockPos at = p.blockPosition();
        to.getChunk(at);
        if (open(to, at) && !to.getBlockState(at.below()).getCollisionShape(to, at.below()).isEmpty()) return at.getY();
        int top = to.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, at.getX(), at.getZ());
        if (top <= to.getMinY()) { to.setBlockAndUpdate(at.below(), net.minecraft.world.level.block.Blocks.SMOOTH_BASALT.defaultBlockState()); return at.getY(); }
        return top;
    }
    private static boolean open(ServerLevel l, BlockPos at) {
        return l.getBlockState(at).getCollisionShape(l, at).isEmpty() && l.getBlockState(at.above()).getCollisionShape(l, at.above()).isEmpty() && l.getFluidState(at).isEmpty();
    }

    private static void second(ServerPlayer p) {
        if (Demon.tier(p) >= Demon.BARON || p.isCreative() || p.isSpectator() || !p.isAlive()) return;
        int left = p.getPersistentData().getIntOr(LEFT, VISIT) - 20;
        p.getPersistentData().putInt(LEFT, left);
        if (left == 600) Voice.DANGER.say("You have been noticed", "{-The spirit world pushes you out in 30 seconds.}").to(p);
        if (left <= 0) move(p, p.level().getServer().overworld());
    }
}
