package eternia.dragonkind;

import java.util.*;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.core.*;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.*;
import net.minecraft.sounds.*;
import net.minecraft.tags.*;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.gamerules.GameRules;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.AABB;
import net.neoforged.neoforge.common.util.BlockSnapshot;
import net.neoforged.neoforge.event.EventHooks;

/**
 * Wild dragons. Each element only arrives in its own home, which is a biome tag:
 * {@code data/eternia_dragonkind/tags/worldgen/biome/dragon_home/<species>.json}. Dragons are rare apex predators:
 * one every {@code wildMinutes} on average, far from world spawn and from each other, and older ones further out.
 * All numbers are a first draft; the main ones are in config/eternia_dragonkind/ecology.json.
 */
final class Wilds {
    private Wilds() {}

    /** These two only come down with a storm. */
    static final Set<String> STORM = Set.of("lightning", "thunder");
    /** Chance out of 100 that a Prime or older dragon brings a mate. */
    static final int PAIR = 25;
    private static final int[] DEPTHS = {40, 10, -20, -45};
    private static final Map<String, TagKey<Biome>> HOMES = new LinkedHashMap<>();
    static { for (String id : Profiles.SPECIES) HOMES.put(id, TagKey.create(Registries.BIOME, Kit.key("dragon_home/" + id))); }

    static TagKey<Biome> home(String species) { return HOMES.get(species); }

    /** The species at home in any of these biomes. Storm dragons need rain, and thunder makes them likelier. */
    static List<String> residents(Collection<Holder<Biome>> biomes, boolean rain, boolean thunder) {
        var out = new ArrayList<String>();
        for (var e : HOMES.entrySet()) {
            boolean storm = STORM.contains(e.getKey());
            if (storm && !rain || biomes.stream().noneMatch(b -> b.is(e.getValue()))) continue;
            for (int n = storm && thunder ? 3 : 1; n > 0; n--) out.add(e.getKey());
        }
        return out;
    }

    /** The biome on the ground and, in the Overworld, the cave biomes below it: cave dragons dig in from above. */
    static List<Holder<Biome>> biomes(ServerLevel w, BlockPos site) {
        var out = new ArrayList<Holder<Biome>>();
        out.add(w.getBiome(site));
        if (w.dimension().equals(Level.OVERWORLD)) for (int y : DEPTHS) if (y < site.getY() - 8) out.add(w.getBiome(site.atY(y)));
        return out;
    }

    /** Growth stage for a dragon this many blocks from world spawn: only younglings close by, Titans far out. */
    static int stage(double distance, RandomSource random) {
        int n = random.nextInt(100);
        if (distance < 1500) return 1;
        if (distance < 4000) return n < 60 ? 1 : n < 95 ? 2 : 3;
        return n < 45 ? 1 : n < 80 ? 2 : n < 97 ? 3 : 4;
    }

    /** Overworld blocks from world spawn, so eight times as far per block in the Nether. */
    static double distance(ServerLevel w, BlockPos p) {
        var spawn = w.getRespawnData().pos();
        double scale = w.dimensionType().coordinateScale();
        return Math.hypot(p.getX() * scale - spawn.getX(), p.getZ() * scale - spawn.getZ());
    }

    static void tick(ServerLevel w) {
        var cfg = Ecology.cfg;
        if (w.getGameTime() % 1200 != 0 || w.getRandom().nextInt(cfg.wildMinutes) != 0 || !w.getGameRules().get(GameRules.SPAWN_MOBS)) return;
        if (!w.dimension().equals(Level.OVERWORLD) && !w.dimension().equals(Level.NETHER) && !w.dimension().equals(Level.END)) return;
        var players = w.players().stream().filter(p -> !p.isSpectator() && !p.isCreative()).toList();
        if (players.isEmpty()) return;
        arrive(w, players.get(w.getRandom().nextInt(players.size())).blockPosition(), null, false);
    }

    /**
     * Brings one wild dragon to a home 64 to 104 blocks from a place, sometimes with a mate.
     * only: the species wanted, or null for any. anywhere: ignore the safe zone around world spawn.
     */
    static InfernoDragon arrive(ServerLevel w, BlockPos around, String only, boolean anywhere) {
        var cfg = Ecology.cfg;
        var db = Territories.of(w);
        var random = w.getRandom();
        if (Ecology.population(w) + Ecology.activeEggs(w, db) >= cfg.loadedLimit) return null;
        for (int i = 0; i < 16; i++) {
            double angle = random.nextDouble() * Math.PI * 2;
            int far = 64 + random.nextInt(41);
            BlockPos column = around.offset((int) (far * Math.cos(angle)), 0, (int) (far * Math.sin(angle)));
            BlockPos ground = Ecology.surface(w, column), site = ground != null ? ground : sea(w, column);
            if (site == null || !w.isPositionEntityTicking(site)) continue;
            double distance = distance(w, site);
            if (!anywhere && distance < cfg.safeRadius || db.near(site, cfg.wildSpacing) || db.settled(site, cfg.wildSpacing)
                || Ecology.local(w, site, cfg.wildSpacing) > 0) continue;
            if (w.players().stream().anyMatch(q -> site.closerToCenterThan(q.position(), 48))) continue;
            var pool = residents(biomes(w, site), w.isRaining(), w.isThundering());
            // Open water has no floor to dig in, so only sea and storm dragons come down there.
            if (ground == null) pool.removeIf(id -> !id.equals("water") && !STORM.contains(id));
            if (only != null) pool.removeIf(id -> !id.equals(only));
            if (pool.isEmpty()) continue;
            String id = pool.get(random.nextInt(pool.size()));
            int stage = stage(distance, random);
            var dragon = land(w, site, id, stage, random.nextBoolean());
            if (dragon == null) continue;
            db.wild.put(dragon.getUUID(), site);
            if (stage >= 2 && random.nextInt(100) < PAIR && Ecology.population(w) < cfg.loadedLimit) {
                var mate = land(w, site.offset(12, 0, 0), id, stage, !dragon.life.female);
                if (mate != null) db.wild.put(mate.getUUID(), site);
            }
            db.setDirty();
            herald(w, site);
            return dragon;
        }
        return null;
    }

    private static InfernoDragon land(ServerLevel w, BlockPos site, String id, int stage, boolean female) {
        var traits = new CompoundTag();
        traits.putBoolean("female", female);
        for (int up : id.equals("tempest") ? new int[]{28, 14, 3} : new int[]{3, 8, 14}) {
            var d = Ecology.born(w, site.above(up), id, stage, traits);
            if (d != null) return d;
        }
        return null;
    }

    /** Everyone near enough hears it come, and from where. */
    private static void herald(ServerLevel w, BlockPos site) {
        for (ServerPlayer p : w.players()) {
            if (!site.closerToCenterThan(p.position(), 192)) continue;
            double x = site.getX() - p.getX(), z = site.getZ() - p.getZ(), length = Math.max(1, Math.hypot(x, z));
            p.level().playSound(null, BlockPos.containing(p.getX() + x / length * 12, p.getY() + 4, p.getZ() + z / length * 12), SoundEvents.ENDER_DRAGON_GROWL, SoundSource.HOSTILE, 1.4f, .6f);
            p.sendSystemMessage(Component.literal("A dragon's roar rolls in from the " + Direction.getApproximateNearest(x, 0, z).getName() + ".").withStyle(ChatFormatting.GRAY, ChatFormatting.ITALIC));
        }
    }

    /** The first air above deep open water, or null. */
    static BlockPos sea(ServerLevel w, BlockPos column) {
        if (!Ecology.loaded(w, column)) return null;
        BlockPos top = w.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING, column);
        return w.isEmptyBlock(top) && w.getBlockState(top.below()).is(Blocks.WATER) && w.getBlockState(top.below(8)).is(Blocks.WATER) ? top : null;
    }

    /** Under a roof (the Nether) the height map only finds the ceiling, so look for a tall cavern floor near p instead. */
    static BlockPos cavern(ServerLevel w, BlockPos p) {
        for (int n = 0; n <= 32; n++) for (int side : n == 0 ? new int[]{0} : new int[]{-n, n}) {
            BlockPos at = p.above(side);
            if (!Ecology.open(w, at)) continue;
            boolean room = true;
            for (int y = 1; y < 9 && room; y++) room = w.isEmptyBlock(at.above(y));
            if (room) return at;
        }
        return null;
    }

    /**
     * A water dragon far from land raises a reef of prismarine to nest on. It only fills open water: anything already
     * built there makes it look elsewhere.
     */
    static boolean reef(ServerLevel w, InfernoDragon d, BlockPos from) {
        BlockPos top = sea(w, from.offset(w.getRandom().nextInt(17) - 8, 0, w.getRandom().nextInt(17) - 8));
        var db = Territories.of(w);
        if (top == null || !Ecology.grief(w, d) || db.near(top, Ecology.cfg.denDistance)) return false;
        var fill = new ArrayList<BlockPos>();
        for (int layer = 1; layer <= 4; layer++) {
            int r = 12 - 2 * layer;
            for (int x = -r; x <= r; x++) for (int z = -r; z <= r; z++) {
                if (x * x + z * z > r * r - Hollow.noise(top.hashCode() + layer, x, z) % (2 * r)) continue;
                BlockPos at = top.offset(x, -layer, z);
                if (!Ecology.loaded(w, at) || !w.getBlockState(at).is(Blocks.WATER) || layer == 1 && !w.isEmptyBlock(at.above())) return false;
                fill.add(at);
            }
        }
        if (!w.getEntitiesOfClass(net.minecraft.world.entity.player.Player.class, new AABB(top).inflate(11, 6, 11)).isEmpty()) return false;
        for (BlockPos at : fill) {
            var snapshot = BlockSnapshot.create(w.dimension(), w, at);
            Block block = Hollow.noise(at.hashCode(), at.getX(), at.getZ()) % 4 == 0 ? Blocks.DARK_PRISMARINE : Blocks.PRISMARINE;
            if (w.setBlock(at, block.defaultBlockState(), 3) && EventHooks.onBlockPlace(d, snapshot, Direction.UP)) snapshot.restore();
        }
        if (!Ecology.put(w, d, top, Blocks.ROOTED_DIRT)) return false;
        d.life.den = top; d.life.build = 0;
        db.claims.put(d.getUUID(), top); db.setDirty();
        w.playSound(null, top, SoundEvents.CONDUIT_ACTIVATE, SoundSource.HOSTILE, 2f, .6f);
        return true;
    }

    /** /dragonkind wild [species]: brings one now. Home and spacing still count, the wait and the safe zone don't. */
    static int command(CommandSourceStack s, String species) {
        if (species != null && !HOMES.containsKey(species)) return Engine.fail(s, "Unknown species");
        ServerLevel w = s.getLevel();
        BlockPos here = BlockPos.containing(s.getPosition());
        var d = arrive(w, here, species, true);
        if (d != null) return Engine.msg(s, d.getName().getString() + " arrived at " + d.blockPosition().toShortString());
        var names = new TreeSet<String>();
        for (String id : residents(biomes(w, here), true, false)) names.add(TaoAffinity.find(id).label() + (STORM.contains(id) ? " (in rain)" : ""));
        return Engine.fail(s, "No dragon came. At home where you stand: " + (names.isEmpty() ? "none" : String.join(", ", names))
            + ". They also need open ground 64 to 104 blocks away and no other dragon within " + Ecology.cfg.wildSpacing + " blocks.");
    }
}
