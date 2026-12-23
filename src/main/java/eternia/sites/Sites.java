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
    public static String test(net.minecraft.server.level.ServerLevel l) {
        StringBuilder out = new StringBuilder("sites:");
        String[] kinds = {"den", "crypt", "labyrinth", "tower", "camp"};
        var server = l.getServer();
        var src = server.createCommandSourceStack().withSuppressedOutput().withLevel(l);
        for (int k = 0; k < kinds.length; k++) {
            int x = 6000 + k * 160, z = 6000;
            server.getCommands().performPrefixedCommand(src, "place structure eternia:" + kinds[k] + " " + x + " 100 " + z);
            int chests = 0, spawners = 0, traps = 0, air = 0;
            int x0 = x - 16, z0 = z - 16, x1 = x + 72, z1 = z + 72;
            for (int bx = x0; bx <= x1; bx++) for (int bz = z0; bz <= z1; bz++) for (int by = 30; by <= 130; by++) {
                var s = l.getBlockState(new BlockPos(bx, by, bz));
                if (s.is(net.minecraft.world.level.block.Blocks.CHEST)) chests++;
                else if (s.is(net.minecraft.world.level.block.Blocks.SPAWNER)) spawners++;
                else if (s.is(net.minecraft.world.level.block.Blocks.DISPENSER)) traps++;
                else if (s.is(net.minecraft.world.level.block.Blocks.CAVE_AIR)) air++;
            }
            var box = new net.minecraft.world.phys.AABB(x0, 30, z0, x1, 140, z1);
            int mobs = l.getEntitiesOfClass(net.minecraft.world.entity.Mob.class, box).size();
            out.append(' ').append(kinds[k]).append(String.format(" [%d chests, %d spawners, %d traps, %d creatures, %d dug]", chests, spawners, traps, mobs, air));
        }
        return out.toString();
    }
}
