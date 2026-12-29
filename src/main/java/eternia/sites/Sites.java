package eternia.sites;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructureType;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePieceType;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

import java.util.Optional;

/**
 * Explorable places that generate in the overworld: monster dens, crypts, labyrinths, ruined watchtowers and bandit
 * camps. Every one is built in code from its own seed, so Eternia owns all of it and none is copied from anyone
 * else's builds. Each kind is a data entry (worldgen/structure/*.json) with its own biomes and spacing. The layouts
 * live in {@link SitePiece}.
 */
public final class Sites {
    private Sites() {}

    static final DeferredRegister<StructureType<?>> TYPES = DeferredRegister.create(Registries.STRUCTURE_TYPE, "eternia");
    static final DeferredRegister<StructurePieceType> PIECES = DeferredRegister.create(Registries.STRUCTURE_PIECE, "eternia");

    public static final DeferredHolder<StructureType<?>, StructureType<Site>> SITE = TYPES.register("site", () -> () -> Site.CODEC);
    public static final DeferredHolder<StructurePieceType, StructurePieceType> PIECE = PIECES.register("site_piece", () -> (ctx, tag) -> new SitePiece(tag));

    public static void register(IEventBus bus) {
        TYPES.register(bus);
        PIECES.register(bus);
        net.neoforged.neoforge.common.NeoForge.EVENT_BUS.addListener((net.neoforged.neoforge.event.tick.ServerTickEvent.Post e) -> {
            if (e.getServer().getTickCount() % 40 == 0) for (var p : e.getServer().getPlayerList().getPlayers()) renew(p.level(), p.chunkPosition());
        });
        net.neoforged.neoforge.common.NeoForge.EVENT_BUS.addListener((net.neoforged.neoforge.event.server.ServerStoppedEvent e) -> SEEN.clear());
    }

    /** Overworld chunks already looked at since the server started. */
    private static final java.util.Set<Long> SEEN = new java.util.HashSet<>();

    /** Sites an older version built near a player get the steps and monsters new ones have, see {@link SitePiece#renew}. */
    static int renew(net.minecraft.server.level.ServerLevel l, net.minecraft.world.level.ChunkPos near) {
        if (l.dimension() != net.minecraft.world.level.Level.OVERWORLD) return 0;
        int changed = 0;
        for (int dx = -4; dx <= 4; dx++) for (int dz = -4; dz <= 4; dz++) {
            var at = new net.minecraft.world.level.ChunkPos(near.x() + dx, near.z() + dz);
            var chunk = l.getChunkSource().getChunkNow(at.x(), at.z());
            if (chunk == null || !SEEN.add(at.pack())) continue;
            for (var start : l.structureManager().startsForStructure(at.x(), at.z(), s -> s instanceof Site))
                for (var piece : start.getPieces()) if (piece instanceof SitePiece site) changed += site.renew(l, chunk);
        }
        return changed;
    }

    /** One structure type for every kind of site; the JSON's "kind" picks the layout. */
    public static final class Site extends Structure {
        static final MapCodec<Site> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(settingsCodec(i), Codec.STRING.fieldOf("kind").forGetter(s -> s.kind)).apply(i, Site::new));
        final String kind;

        Site(StructureSettings settings, String kind) { super(settings); this.kind = kind; }

        @Override public StructureType<?> type() { return SITE.get(); }

        @Override protected Optional<GenerationStub> findGenerationPoint(GenerationContext ctx) {
            SitePiece.Kind k = SitePiece.Kind.of(kind);
            int x = ctx.chunkPos().getMiddleBlockX(), z = ctx.chunkPos().getMiddleBlockZ();
            int y = ctx.chunkGenerator().getFirstOccupiedHeight(x, z, Heightmap.Types.WORLD_SURFACE_WG, ctx.heightAccessor(), ctx.randomState());
            int sea = ctx.chunkGenerator().getSeaLevel();
            if (y <= sea + 1) return Optional.empty();
            // Keep surface sites off cliffs: sample the corners and refuse very uneven ground.
            if (k.surface) {
                int r = k.radius;
                int lo = y, hi = y;
                for (int[] c : new int[][]{{-r, -r}, {r, -r}, {-r, r}, {r, r}}) {
                    int h = ctx.chunkGenerator().getFirstOccupiedHeight(x + c[0], z + c[1], Heightmap.Types.WORLD_SURFACE_WG, ctx.heightAccessor(), ctx.randomState());
                    lo = Math.min(lo, h); hi = Math.max(hi, h);
                }
                if (hi - lo > k.slope || lo <= sea) return Optional.empty();
            }
            BlockPos origin = new BlockPos(x, y, z);
            long seed = ctx.seed() ^ (x * 341873128712L + z * 132897987541L) ^ kind.hashCode();
            return Optional.of(new GenerationStub(origin, b -> b.addPiece(new SitePiece(k, origin, seed))));
        }
    }

    /**
     * CI: places one of each site far from spawn with the vanilla /place command, then counts what was built:
     * chests, spawners, traps and creatures.
     */
    public static String test(net.minecraft.server.level.ServerLevel l, net.minecraft.core.BlockPos near) {
        StringBuilder out = new StringBuilder("sites:");
        SitePiece.Kind[] kinds = SitePiece.Kind.values();
        for (int k = 0; k < kinds.length; k++) {
            int x = near.getX() + 260 + k * 120, z = near.getZ() + 260;
            l.getChunk(x >> 4, z >> 4);
            int y = l.getHeight(net.minecraft.world.level.levelgen.Heightmap.Types.WORLD_SURFACE_WG, x, z);
            var origin = new BlockPos(x, y, z);
            var piece = new SitePiece(kinds[k], origin, 1234L + k);
            var bb = piece.getBoundingBox();
            for (int cx = bb.minX() >> 4; cx <= bb.maxX() >> 4; cx++) for (int cz = bb.minZ() >> 4; cz <= bb.maxZ() >> 4; cz++) {
                l.getChunk(cx, cz);
                var chunkBox = new net.minecraft.world.level.levelgen.structure.BoundingBox(cx << 4, bb.minY(), cz << 4, (cx << 4) + 15, bb.maxY(), (cz << 4) + 15);
                piece.postProcess(l, l.structureManager(), l.getChunkSource().getGenerator(), l.getRandom(), chunkBox, new net.minecraft.world.level.ChunkPos(cx, cz), origin);
            }
            if (kinds[k] != SitePiece.Kind.DEN && kinds[k] != SitePiece.Kind.CAMP) {
                // Make it look like one from an older version, then let the repair bring it up to date for the checks below.
                for (var at : BlockPos.betweenClosed(bb.minX(), bb.minY(), bb.minZ(), bb.maxX(), bb.maxY(), bb.maxZ())) {
                    var st = l.getBlockState(at);
                    if (st.is(net.minecraft.world.level.block.Blocks.STONE_BRICK_STAIRS)) l.setBlock(at, st.setValue(net.minecraft.world.level.block.StairBlock.FACING, net.minecraft.core.Direction.SOUTH), 2);
                    else if (l.getBlockEntity(at) instanceof net.minecraft.world.level.block.entity.SpawnerBlockEntity s)
                        s.setEntityId(at.getX() % 2 == 0 ? net.minecraft.world.entity.EntityTypes.SKELETON : net.minecraft.world.entity.EntityTypes.CAVE_SPIDER, l.getRandom());
                }
                for (int cx = bb.minX() >> 4; cx <= bb.maxX() >> 4; cx++) for (int cz = bb.minZ() >> 4; cz <= bb.maxZ() >> 4; cz++) piece.renew(l, l.getChunk(cx, cz));
            }
            int chests = 0, spawners = 0, traps = 0, dug = 0, stairs = 0, blocked = 0, weak = 0;
            for (int bx = bb.minX(); bx <= bb.maxX(); bx++) for (int bz = bb.minZ(); bz <= bb.maxZ(); bz++) for (int by = bb.minY(); by <= bb.maxY(); by++) {
                var at = new BlockPos(bx, by, bz);
                var st = l.getBlockState(at);
                if (st.hasProperty(net.minecraft.world.level.block.StairBlock.FACING) && st.getBlock() instanceof net.minecraft.world.level.block.StairBlock) {
                    // Climbable: nothing in front of the low side, room to stand, and a step or floor behind the tall side.
                    var up = st.getValue(net.minecraft.world.level.block.StairBlock.FACING);
                    stairs++;
                    if (open(l, at.relative(up.getOpposite())) && open(l, at.above()) && open(l, at.above(2))
                        && !open(l, at.relative(up)) && open(l, at.relative(up).above(2)) && open(l, at.relative(up).above(3))) continue;
                    blocked++;
                }
                if (st.is(net.minecraft.world.level.block.Blocks.CHEST)) chests++;
                else if (st.is(net.minecraft.world.level.block.Blocks.SPAWNER)) { spawners++; if (!armed(l, at)) weak++; }
                else if (st.is(net.minecraft.world.level.block.Blocks.DISPENSER)) traps++;
                else if (st.is(net.minecraft.world.level.block.Blocks.CAVE_AIR)) dug++;
            }
            int mobs = l.getEntitiesOfClass(net.minecraft.world.entity.Mob.class, net.minecraft.world.phys.AABB.of(bb).inflate(2)).size();
            out.append(' ').append(kinds[k].name().toLowerCase(java.util.Locale.ROOT))
                .append(String.format(" at y%d [%d chests, %d spawners, %d traps, %d creatures, %d dug, %d stairs, %d blocked]", y, chests, spawners, traps, mobs, dug, stairs, blocked));
            if (blocked > 0 || weak > 0 || kinds[k] == SitePiece.Kind.CRYPT && (stairs == 0 || spawners == 0)) out.append(" FAILED");
            AT[k] = origin;
        }
        return out.toString();
    }

    /** The spawner's monster really comes out with the health and damage the site gave it. */
    private static boolean armed(net.minecraft.server.level.ServerLevel l, BlockPos p) {
        var tag = l.getBlockEntity(p).saveWithoutMetadata(l.registryAccess()).getCompoundOrEmpty("SpawnData").getCompoundOrEmpty("entity");
        var in = net.minecraft.world.level.storage.TagValueInput.create(net.minecraft.util.ProblemReporter.DISCARDING, l.registryAccess(), tag);
        return net.minecraft.world.entity.EntityType.loadEntityRecursive(in, l, net.minecraft.world.entity.EntitySpawnReason.SPAWNER, e -> e) instanceof eternia.creature.Beast b
            && b.getHealth() >= 30 && b.getAttributeValue(net.minecraft.world.entity.ai.attributes.Attributes.ATTACK_DAMAGE) >= 8;
    }

    private static boolean open(net.minecraft.server.level.ServerLevel l, BlockPos p) { return l.getBlockState(p).getCollisionShape(l, p).isEmpty(); }

    /** Where the test built each site, so the client smoke can photograph them. */
    public static final BlockPos[] AT = new BlockPos[6];
}
