package eternia.margin;

import eternia.city.Capital;
import eternia.progress.Ability;
import eternia.settle.Settle;
import eternia.text.Emphasis;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.event.level.block.BreakBlockEvent;

/** Skills no scroll, tree or book mentions. Their names are in the notes too. */
public final class Tricks {
    private Tricks() {}
    private static final int LONG = 16, LAST = 400, REACH = 3, THICK = 5;
    private record Lent(ServerLevel in, BlockPos at, long until) {}
    private static final List<Lent> LENT = new ArrayList<>();

    public static List<Ability> all() { return List.of(make(1, 20, 500, Tricks::span), make(2, 25, 300, Tricks::through)); }
    private static Ability make(int n, int cost, int rest, Ability.Effect what) { var o = Margin.skill(n); return new Ability("margin_" + n, o.get("name").getAsString(), o.get("about").getAsString(), Ability.Fuel.TAO, cost, rest, what); }
    private static boolean no(ServerPlayer p, String why) { p.sendOverlayMessage(Emphasis.CHAT.of(why)); return false; }
    private static Vec3 flat(ServerPlayer p) { return Vec3.directionFromRotation(0, p.getYRot()); }

    private static boolean span(ServerPlayer p) {
        var l = p.level(); var dir = flat(p); var side = new Vec3(-dir.z, 0, dir.x); int y = p.blockPosition().getY() - 1, laid = 0;
        if (Capital.zone(l, p.blockPosition())) return no(p, "{-Not inside a city.} Somebody would have to sign for it.");
        if (Settle.keeps(p, p.blockPosition(), LONG) != null) return no(p, "{-Too close to somebody else's settlement.}");
        for (double d = 0; d <= LONG; d += .5) for (int w = -1; w <= 1; w++) {
            var at = BlockPos.containing(p.getX() + dir.x * d + side.x * w, y, p.getZ() + dir.z * d + side.z * w);
            if (!eternia.world.Loaded.at(l, at) || !l.getBlockState(at).isAir() || Capital.zone(l, at) || !l.getEntitiesOfClass(Entity.class, new AABB(at), e -> e != p).isEmpty()) continue;
            l.setBlock(at, Blocks.STAINED_GLASS.pick(net.minecraft.world.item.DyeColor.WHITE).defaultBlockState(), 3); LENT.add(new Lent(l, at, l.getGameTime() + LAST + (long) (d * 3))); laid++;
        }
        if (laid == 0) return no(p, "There is no gap here to cross.");
        p.resetFallDistance();
        l.playSound(null, p.blockPosition(), SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 1, .8f);
        return true;
    }

    private static boolean through(ServerPlayer p) {
        var l = p.level(); var dir = flat(p); var from = p.position();
        if (!l.dimension().identifier().getNamespace().equals("minecraft")) return no(p, "{-The walls of this place are real.}");
        if (Settle.keeps(p, p.blockPosition(), 12) != null) return no(p, "{-Somebody lives here.} Use their door.");
        boolean wall = false;
        for (double d = .25; d <= REACH + THICK; d += .25) {
            var at = from.add(dir.scale(d)); var box = p.getBoundingBox().move(dir.scale(d)); boolean free = l.noBlockCollision(p, box);
            if (!free) {
                if (d > REACH && !wall) break;
                wall = true;
                for (var q : BlockPos.betweenClosed(BlockPos.containing(box.minX, box.minY, box.minZ), BlockPos.containing(box.maxX, box.maxY, box.maxZ))) if (!l.getBlockState(q).isAir() && l.getBlockState(q).getDestroySpeed(l, q) < 0) return no(p, "{-This one is a wall.}");
            } else if (wall && !l.getBlockState(BlockPos.containing(at)).liquid()) {
                l.sendParticles(ParticleTypes.POOF, p.getX(), p.getY() + 1, p.getZ(), 15, .3, .6, .3, .02);
                p.stopRiding(); p.teleportTo(at.x, at.y, at.z); p.resetFallDistance();
                l.sendParticles(ParticleTypes.POOF, at.x, at.y + 1, at.z, 15, .3, .6, .3, .02);
                l.playSound(null, p.blockPosition(), SoundEvents.ILLUSIONER_MIRROR_MOVE, SoundSource.PLAYERS, .8f, 1.2f);
                return true;
            }
        }
        return no(p, wall ? "{-Too thick.} You would get stuck halfway." : "Stand right in front of a wall.");
    }

    /** Takes back what was lent, all of it when the server stops. */
    static void tick(MinecraftServer s, boolean all) {
        for (var it = LENT.iterator(); it.hasNext(); ) {
            var x = it.next(); if (!all && (x.in.getGameTime() < x.until || !eternia.world.Loaded.at(x.in, x.at))) continue;
            it.remove(); if (x.in.getBlockState(x.at).is(Blocks.STAINED_GLASS.pick(net.minecraft.world.item.DyeColor.WHITE))) x.in.setBlock(x.at, Blocks.AIR.defaultBlockState(), 3);
        }
    }
    static void broken(BreakBlockEvent e) {
        if (e.isCanceled() || LENT.stream().noneMatch(x -> x.in == e.getLevel() && x.at.equals(e.getPos()))) return;
        e.setCanceled(true); ((ServerLevel) e.getLevel()).setBlock(e.getPos(), Blocks.AIR.defaultBlockState(), 3);
    }
}
