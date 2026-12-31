package eternia.mythical;

import eternia.text.Emphasis;
import eternia.world.Seasons;
import java.util.List;
import java.util.function.Supplier;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.TagKey;
import net.minecraft.util.RandomSource;
import net.minecraft.world.Difficulty;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.event.tick.LevelTickEvent;

/**
 * How a mythical beast comes into the world: by itself, very rarely, in the land it belongs to. GOD/Noxys, 29 Dec 2026:
 * "i want mythical beats to be a very rare natural spawn". There is no ritual.
 *
 * Once a minute one player is picked. If they are in a beast's home, it has a small chance to come. One of each at a
 * time, and a defeated one rests first ({@link Ledger}). PROVISIONAL BALANCE: chances, homes and distances.
 */
final class Arrival {
    /** The hours a beast keeps. Dawn is from the first light until the sun is clear of the ground, night while the stars are out. */
    enum When {
        ANY, STORM, DAWN, NIGHT;
        boolean now(ServerLevel w) {
            long hour = Math.floorMod(w.getOverworldClockTime(), 24000L);
            return this == ANY || (this == STORM ? w.isThundering() : this == NIGHT ? hour >= 13000 && hour < 23000 : hour >= 22800 || hour < 1200);
        }
    }
    /** @param oneIn its chance each minute someone spends in its home at the right time */
    record Kind(String beast, String name, Supplier<? extends EntityType<? extends MythicalBeast>> type, When when, int oneIn, String sign, int arrival) {
        /** The biomes it comes to: data/eternia/tags/worldgen/biome/mythical/. */
        TagKey<Biome> home() { return TagKey.create(Registries.BIOME, Identifier.fromNamespaceAndPath("eternia", "mythical/" + beast)); }
    }
    static final Kind AURELITH = new Kind("aurelith", "Aurelith", Mythical.AURELITH, When.ANY, 300, "The ground groans. **Something enormous** digs itself out to the **", Aurelith.Move.EMERGE.ordinal());
    static final Kind OHMEN = new Kind("ohmen", "Ohmen", Mythical.OHMEN, When.STORM, 20, "That lightning had hooves. **Something enormous** landed to the **", Ohmen.Move.ARRIVE.ordinal());
    static final Kind CINDERVOW = new Kind("cindervow", "Cindervow", Mythical.CINDERVOW, When.ANY, 300, "Amber runes awaken in the trees. **Something enormous** watches from the **", Cindervow.Move.ARRIVE.ordinal());
    static final Kind NACREVEIL = new Kind("nacreveil", "Nacreveil", Mythical.NACREVEIL, When.ANY, 300, "The snow scatters into a thousand prisms. **Something enormous** refracts light to the **", Nacreveil.Move.ARRIVE.ordinal());
    static final Kind ENCORE = new Kind("encore", "Encore", Mythical.ENCORE, When.DAWN, 25, "The sun came up twice. **Something enormous** made its entrance to the **", Encore.Move.ARRIVE.ordinal());
    static final Kind MOLTILDA = new Kind("moltilda", "Moltilda", Mythical.MOLTILDA, When.ANY, 300, "The sand is bubbling. **Something enormous** surfaces to the **", Moltilda.Move.ARRIVE.ordinal());
    static final Kind PINDROP = new Kind("pindrop", "Pindrop", Mythical.PINDROP, When.NIGHT, 120, "The frogs have stopped. **Something enormous** is listening to the **", Pindrop.Move.ARRIVE.ordinal());
    static final Kind[] ALL = {AURELITH, OHMEN, CINDERVOW, NACREVEIL, ENCORE, MOLTILDA, PINDROP};
    /** A world this young is left alone; then ticks between tries, how far from the player it lands, who is told, and when an unseen one is given up. */
    static final long YOUNG = 5 * 24000L, TRY = 1200, LOST = 3 * 24000L; static final int NEAR = 56, FAR = 100, HEARD = 200;
    private Arrival() {}

    static void tick(LevelTickEvent.Post e) {
        if (!(e.getLevel() instanceof ServerLevel w) || w.dimension() != Level.OVERWORLD || w.getGameTime() % TRY != 0) return;
        if (w.getGameTime() < YOUNG || w.getDifficulty() == Difficulty.PEACEFUL) return;
        roll(w);
    }
    /** One minute's luck. */
    static boolean roll(ServerLevel w) {
        var players = w.players().stream().filter(p -> p.isAlive() && !p.isSpectator()).toList();
        if (players.isEmpty()) return false;
        RandomSource rng = w.getRandom(); ServerPlayer p = players.get(rng.nextInt(players.size()));
        for (Kind k : ALL) if (k.when.now(w) && rng.nextInt(k.oneIn) == 0 && w.getBiome(p.blockPosition()).is(k.home()) && free(w, k) && come(w, k, p, rng)) return true;
        return false;
    }

    /** Whether this one may come: none is awake, and a defeated one has rested. One nobody has been near for days is given up. */
    static boolean free(ServerLevel w, Kind k) {
        Ledger book = Ledger.of(w); long now = w.getGameTime();
        if (book.where(k.beast) != null && now - book.seen(k.beast, now) > LOST) book.wake(k.beast);
        return book.where(k.beast) == null && book.rest(k.beast, now) <= 0;
    }

    /** Looks for room around a player and brings it there. */
    static boolean come(ServerLevel w, Kind k, ServerPlayer p, RandomSource rng) {
        for (int i = 0; i < 24; i++) {
            double a = rng.nextDouble() * Math.PI * 2, r = NEAR + rng.nextDouble() * (FAR - NEAR);
            BlockPos at = top(w, p.blockPosition().offset((int) (Math.cos(a) * r), 0, (int) (Math.sin(a) * r)));
            if (!w.isPositionEntityTicking(at) || !w.getBiome(at).is(k.home()) || !(k == PINDROP ? squeezes(w, at) : fits(w, at))) continue;
            if (arrive(k, w, Vec3.atBottomCenterOf(at)) == null) return false;
            for (var q : w.players()) if (q.position().distanceTo(Vec3.atCenterOf(at)) < HEARD) q.sendSystemMessage(Emphasis.CHAT.of(k.sign + way(q.position(), at) + "**.").withColor(0xb9a7ff));
            return true;
        }
        return false;
    }
    private static BlockPos top(ServerLevel w, BlockPos p) { return p.atY(w.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, p.getX(), p.getZ())); }

    /** Fairly level, dry, open ground with nothing built on it. */
    static boolean fits(ServerLevel w, BlockPos at) {
        for (int x = -6; x <= 6; x += 6) for (int z = -6; z <= 6; z += 6) {
            BlockPos q = at.offset(x, 0, z);
            if (!eternia.world.Loaded.at(w, q)) return false;
            q = top(w, q);
            if (Math.abs(q.getY() - at.getY()) > 3 || !w.canSeeSky(q) || !w.getFluidState(q.below()).isEmpty() || !Seasons.natural(w, q)) return false;
        }
        return true;
    }
    /** Pindrop digs itself out between trees and puddles, where nothing else would fit: the middle must be dry, a third of the ground around it may be wet, and leaves do not matter. */
    static boolean squeezes(ServerLevel w, BlockPos at) {
        int bad = 0;
        for (int x = -4; x <= 4; x += 4) for (int z = -4; z <= 4; z += 4) {
            BlockPos q = at.offset(x, 0, z);
            if (!w.isLoaded(q)) return false;
            q = top(w, q); boolean off = Math.abs(q.getY() - at.getY()) > 3 || !w.getFluidState(q.below()).isEmpty();
            if (!Seasons.natural(w, q) || off && (x == 0 && z == 0 || ++bad > 3)) return false;
        }
        return true;
    }
    private static String way(Vec3 from, BlockPos to) {
        double dx = to.getX() + .5 - from.x, dz = to.getZ() + .5 - from.z;
        return (Math.abs(dz) * 2 < Math.abs(dx) ? "" : dz > 0 ? "south" : "north") + (Math.abs(dx) * 2 < Math.abs(dz) ? "" : dx > 0 ? "east" : "west");
    }

    /** The beast arrives here, throwing everyone clear. */
    static MythicalBeast arrive(Kind who, ServerLevel w, Vec3 at) {
        if (Ledger.of(w).where(who.beast) != null) return null;
        MythicalBeast a = who.type.get().create(w, EntitySpawnReason.EVENT);
        if (a == null) return null;
        ServerPlayer near = (ServerPlayer) w.getNearestPlayer(at.x, at.y, at.z, FAR + 20, false);
        float yaw = near == null ? 0 : (float) Math.toDegrees(Math.atan2(near.getZ() - at.z, near.getX() - at.x)) - 90f;
        a.snapTo(at.x, at.y, at.z, yaw, 0); a.setYBodyRot(yaw); a.setYHeadRot(yaw);
        a.setEnergy(30); a.begin(who.arrival);
        for (var p : w.getEntitiesOfClass(net.minecraft.world.entity.player.Player.class, a.getBoundingBox().inflate(7))) {
            Vec3 out = p.position().subtract(at).multiply(1, 0, 1).normalize().scale(1.6); p.push(out.x, .6, out.z); MythicalBeast.shove(p);
        }
        return w.addFreshEntity(a) ? a : null;
    }
}
