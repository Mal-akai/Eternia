package eternia.sites;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.network.chat.Component;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.level.storage.TagValueInput;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.tags.BiomeTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.StructureManager;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.world.level.block.DispenserBlock;
import net.minecraft.world.level.block.LadderBlock;
import net.minecraft.world.level.block.entity.DispenserBlockEntity;
import net.minecraft.world.level.block.entity.RandomizableContainerBlockEntity;
import net.minecraft.world.level.block.entity.SpawnerBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.StructurePiece;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePieceSerializationContext;
import net.minecraft.world.level.storage.loot.LootTable;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/**
 * One whole site. The layout is worked out from the site's seed, the same way in every chunk it touches, and each
 * chunk places only its own blocks. Surface sites read the ground only in the chunk being built, to lay their
 * foundations.
 */
public final class SitePiece extends StructurePiece {

    public enum Kind {
        DEN(true, 11, 6), CRYPT(true, 7, 5), LABYRINTH(false, 4, 99), TOWER(true, 5, 4), CAMP(true, 10, 4), VAULT(true, 4, 4);
        final boolean surface; final int radius, slope;
        Kind(boolean surface, int radius, int slope) { this.surface = surface; this.radius = radius; this.slope = slope; }
        static Kind of(String s) { return valueOf(s.toUpperCase(java.util.Locale.ROOT)); }

        /** Footprint relative to the origin: minX, minY, minZ, maxX, maxY, maxZ. */
        int[] extent() {
            return switch (this) {
                case DEN -> new int[]{-12, -4, -12, 12, 9, 12};
                case CRYPT -> new int[]{-8, -20, -6, 8, 7, 46};
                case LABYRINTH -> new int[]{-2, -22, -2, LAB_N * LAB_C + 1, 6, LAB_N * LAB_C + 1};
                case TOWER -> new int[]{-4, -6, -4, 4, 19, 4};
                case CAMP -> new int[]{-12, -4, -12, 12, 6, 12};
                case VAULT -> new int[]{-8, -12, -4, 8, 7, 33};
            };
        }
    }

    static final int LAB_N = 11, LAB_C = 5, LAB_DEPTH = 18;

    final Kind kind;
    final BlockPos origin;
    final long seed;

    SitePiece(Kind kind, BlockPos origin, long seed) {
        super(Sites.PIECE.get(), 0, box(kind, origin));
        this.kind = kind; this.origin = origin; this.seed = seed;
    }

    SitePiece(CompoundTag tag) {
        super(Sites.PIECE.get(), tag);
        this.kind = Kind.of(tag.getStringOr("kind", "den"));
        this.origin = new BlockPos(tag.getIntOr("ox", 0), tag.getIntOr("oy", 64), tag.getIntOr("oz", 0));
        this.seed = tag.getLongOr("seed", 0L);
    }

    static BoundingBox box(Kind k, BlockPos o) {
        int[] e = k.extent();
        return new BoundingBox(o.getX() + e[0], o.getY() + e[1], o.getZ() + e[2], o.getX() + e[3], o.getY() + e[4], o.getZ() + e[5]);
    }

    @Override protected void addAdditionalSaveData(StructurePieceSerializationContext ctx, CompoundTag tag) {
        tag.putString("kind", kind.name().toLowerCase(java.util.Locale.ROOT));
        tag.putInt("ox", origin.getX()); tag.putInt("oy", origin.getY()); tag.putInt("oz", origin.getZ());
        tag.putLong("seed", seed);
    }

    @Override public void postProcess(WorldGenLevel level, StructureManager structures, ChunkGenerator gen, RandomSource random, BoundingBox chunk, ChunkPos pos, BlockPos pivot) {
        B b = new B(level, chunk, seed, origin);
        switch (kind) {
            case DEN -> den(b);
            case CRYPT -> crypt(b);
            case LABYRINTH -> labyrinth(b);
            case TOWER -> tower(b);
            case CAMP -> camp(b);
            case VAULT -> vault(b);
        }
    }

    /** What the site spawners make. PROVISIONAL BALANCE: iron armour takes about five or six hits. */
    enum Foe {
        GHOUL(36, 8), FLINT_SENTINEL(40, 9), DUST_JACKAL(40, 8), LOOMBACK(36, 8), GLOAM_SPINNER(40, 9);
        final double health, damage;
        Foe(double health, double damage) { this.health = health; this.damage = damage; }
        String id() { return name().toLowerCase(java.util.Locale.ROOT); }
    }

    // ---- the building helper -------------------------------------------------------------------------------

    static final class B {
        final WorldGenLevel l; final BoundingBox box; final long seed; final BlockPos o; final Random rng;
        B(WorldGenLevel l, BoundingBox box, long seed, BlockPos o) { this.l = l; this.box = box; this.seed = seed; this.o = o; this.rng = new Random(seed); }

        boolean in(int x, int y, int z) { return box.isInside(new BlockPos(x, y, z)); }
        void set(int x, int y, int z, BlockState s) { BlockPos p = new BlockPos(x, y, z); if (box.isInside(p)) l.setBlock(p, s, 2); }
        void fill(int x0, int y0, int z0, int x1, int y1, int z1, BlockState s) {
            for (int x = Math.min(x0, x1); x <= Math.max(x0, x1); x++) for (int y = Math.min(y0, y1); y <= Math.max(y0, y1); y++)
                for (int z = Math.min(z0, z1); z <= Math.max(z0, z1); z++) set(x, y, z, s);
        }
        void air(int x0, int y0, int z0, int x1, int y1, int z1) { fill(x0, y0, z0, x1, y1, z1, Blocks.CAVE_AIR.defaultBlockState()); }
        /** Repeatable per-block noise in [0,1), the same in every chunk. */
        double n(int x, int y, int z) {
            long h = seed ^ x * 73428767L ^ y * 912931L ^ z * 3843271L;
            h = (h ^ (h >>> 33)) * 0xff51afd7ed558ccdL; h ^= h >>> 29;
            return (h >>> 11) / (double) (1L << 53);
        }
        BlockState stone(int x, int y, int z) {
            double v = n(x, y, z);
            return (v < .22 ? Blocks.MOSSY_STONE_BRICKS : v < .4 ? Blocks.CRACKED_STONE_BRICKS : Blocks.STONE_BRICKS).defaultBlockState();
        }
        void stoneBox(int x0, int y0, int z0, int x1, int y1, int z1) {
            for (int x = x0; x <= x1; x++) for (int y = y0; y <= y1; y++) for (int z = z0; z <= z1; z++) set(x, y, z, stone(x, y, z));
        }
        /** Fills empty space under (x, top, z) down to the ground, only for columns inside this chunk. */
        void foundation(int x, int top, int z, BlockState s) {
            if (!box.isInside(new BlockPos(x, box.minY(), z)) && !box.isInside(new BlockPos(x, top, z))) return;
            for (int y = top - 1, n = 0; y > l.getMinY() && n < 16; y--, n++) {
                BlockPos p = new BlockPos(x, y, z);
                BlockState here = l.getBlockState(p);
                if (!here.canBeReplaced() && here.getFluidState().isEmpty()) break;
                if (box.isInside(p)) l.setBlock(p, s, 2);
            }
        }
        int ground(int x, int z) { return l.getHeight(Heightmap.Types.WORLD_SURFACE_WG, x, z); }
        boolean column(int x, int z) { return x >= box.minX() && x <= box.maxX() && z >= box.minZ() && z <= box.maxZ(); }
        void chest(int x, int y, int z, Direction facing, String table) {
            BlockPos p = new BlockPos(x, y, z);
            if (!box.isInside(p)) return;
            l.setBlock(p, Blocks.CHEST.defaultBlockState().setValue(ChestBlock.FACING, facing), 2);
            if (l.getBlockEntity(p) instanceof RandomizableContainerBlockEntity c) {
                c.setLootTable(ResourceKey.create(Registries.LOOT_TABLE, Identifier.fromNamespaceAndPath("eternia", "sites/" + table)));
                c.setLootTableSeed(seed ^ p.asLong());
            }
        }
        /** A spawner of site monsters: fewer at a time than Minecraft's, but tougher and harder hitting. Light still stops it. */
        void spawner(int x, int y, int z, Foe foe) {
            BlockPos p = new BlockPos(x, y, z);
            if (!box.isInside(p)) return;
            l.setBlock(p, Blocks.SPAWNER.defaultBlockState(), 2);
            if (!(l.getBlockEntity(p) instanceof SpawnerBlockEntity s)) return;
            var health = new CompoundTag(); health.putString("id", "minecraft:max_health"); health.putDouble("base", foe.health);
            var damage = new CompoundTag(); damage.putString("id", "minecraft:attack_damage"); damage.putDouble("base", foe.damage);
            var stats = new ListTag(); stats.add(health); stats.add(damage);
            var mob = new CompoundTag(); mob.putString("id", "eternia:" + foe.id()); mob.put("attributes", stats); mob.putFloat("Health", (float) foe.health);
            var dark = new CompoundTag(); dark.putInt("min_inclusive", 0); dark.putInt("max_inclusive", 7);
            var rules = new CompoundTag(); rules.put("block_light_limit", dark); rules.put("sky_light_limit", dark.copy());
            var data = new CompoundTag(); data.put("entity", mob); data.put("custom_spawn_rules", rules);
            var tag = new CompoundTag(); tag.put("SpawnData", data);
            tag.putShort("SpawnCount", (short) 2); tag.putShort("MaxNearbyEntities", (short) 4); tag.putShort("Delay", (short) 20);
            s.loadWithComponents(TagValueInput.create(ProblemReporter.DISCARDING, l.registryAccess(), tag));
        }
        /** Optional cache gate. Directly adjacent floor lever powers both halves of a vanilla iron door.
         * No block entities or mutable puzzle data: chunk generation is deterministic. */
        void cacheGate(int x, int y, int z, Direction facing) {
            var door = Blocks.IRON_DOOR.defaultBlockState().setValue(net.minecraft.world.level.block.DoorBlock.FACING, facing);
            set(x, y, z, door.setValue(net.minecraft.world.level.block.DoorBlock.HALF, net.minecraft.world.level.block.state.properties.DoubleBlockHalf.LOWER));
            set(x, y+1, z, door.setValue(net.minecraft.world.level.block.DoorBlock.HALF, net.minecraft.world.level.block.state.properties.DoubleBlockHalf.UPPER));
            var side = facing.getClockWise();
            int ix=x+side.getStepX(), iz=z+side.getStepZ();
            set(ix, y, iz, Blocks.LEVER.defaultBlockState().setValue(net.minecraft.world.level.block.LeverBlock.FACE, net.minecraft.world.level.block.state.properties.AttachFace.FLOOR));
            set(ix, y-1, iz, Blocks.CHISELED_STONE_BRICKS.defaultBlockState());
        }
        void dartTrap(int x, int y, int z, Direction facing) {
            BlockPos p = new BlockPos(x, y, z);
            if (!box.isInside(p)) return;
            l.setBlock(p, Blocks.DISPENSER.defaultBlockState().setValue(DispenserBlock.FACING, facing), 2);
            if (l.getBlockEntity(p) instanceof DispenserBlockEntity d) d.setItem(0, new ItemStack(Items.ARROW, 9));
        }
        /** Places a creature once, from the chunk that holds the spot. Site creatures stay put and never despawn. */
        void creature(String id, int x, int y, int z) { creature(id, x, y, z, 0, 0, null); }
        /** The same, with its own health and damage (0 keeps the species' own) and a name. */
        void creature(String id, int x, int y, int z, double health, double damage, String name) {
            BlockPos p = new BlockPos(x, y, z);
            if (!box.isInside(p)) return;
            EntityType<?> type = beast(id);
            if (type == null) return;
            var e = type.create(l.getLevel(), EntitySpawnReason.STRUCTURE);
            if (e == null) return;
            e.snapTo(x + .5, y, z + .5, (float) (n(x, y, z) * 360), 0);
            if (e instanceof Mob m) {
                m.setPersistenceRequired();
                if (health > 0) { m.getAttribute(Attributes.MAX_HEALTH).setBaseValue(health); m.setHealth((float) health); }
                if (damage > 0) m.getAttribute(Attributes.ATTACK_DAMAGE).setBaseValue(damage);
                if (name != null) { m.setCustomName(Component.literal(name)); m.getPersistentData().putInt("eternia_awakened", -1); }   // keeps its name
            }
            l.addFreshEntityWithPassengers(e);
        }
        /** The boss of the site, which never leaves its room. */
        void boss(eternia.boss.BossSpec boss, int x, int y, int z, float yaw, double leash) { if (box.isInside(new BlockPos(x, y, z))) eternia.boss.HighBosses.keep(l, boss, new net.minecraft.world.phys.Vec3(x + .5, y, z + .5), yaw, leash); }
        static EntityType<?> beast(String id) {
            if (id.contains(":")) return net.minecraft.core.registries.BuiltInRegistries.ENTITY_TYPE.getValue(Identifier.parse(id));
            var h = eternia.creature.Creatures.BEASTS.get(id);
            return h == null ? null : h.get();
        }
    }

    // ---- sites built by an older version ------------------------------------------------------------------------

    /**
     * Crypts, vaults, labyrinths and towers from before 27 Dec 2026 have steps that face the wrong way and spawners of
     * plain zombies, skeletons and spiders. Puts both right inside one chunk and touches nothing else, so what players
     * built or took stays as it is. Safe to run again. Returns how many blocks it changed.
     */
    int renew(net.minecraft.server.level.ServerLevel l, net.minecraft.world.level.chunk.LevelChunk chunk) {
        var at = chunk.getPos();
        B b = new B(l, new BoundingBox(at.getMinBlockX(), l.getMinY(), at.getMinBlockZ(), at.getMaxBlockX(), l.getMaxY(), at.getMaxBlockZ()), seed, origin);
        int changed = 0, steps = kind == Kind.CRYPT ? 12 : kind == Kind.VAULT ? 10 : 0;
        for (int i = 0; i < steps; i++) for (int dx = -1; dx <= 1; dx++) {
            BlockPos p = kind == Kind.CRYPT ? origin.offset(dx, -i, i - 2) : origin.offset(dx, -1 - i, i);
            if (!b.box.isInside(p)) continue;
            var st = l.getBlockState(p);
            if (!st.is(Blocks.STONE_BRICK_STAIRS) || st.getValue(net.minecraft.world.level.block.StairBlock.FACING) != Direction.SOUTH) continue;
            l.setBlock(p, st.setValue(net.minecraft.world.level.block.StairBlock.FACING, Direction.NORTH), 2); changed++;
        }
        for (BlockPos p : List.copyOf(chunk.getBlockEntitiesPos())) {
            if (!boundingBox.isInside(p) || !(chunk.getBlockEntity(p) instanceof SpawnerBlockEntity s)) continue;
            Foe foe = switch (s.saveWithoutMetadata(l.registryAccess()).getCompoundOrEmpty("SpawnData").getCompoundOrEmpty("entity").getStringOr("id", "")) {
                case "minecraft:zombie" -> Foe.GHOUL;
                case "minecraft:skeleton" -> Foe.FLINT_SENTINEL;
                case "minecraft:spider" -> Foe.GLOAM_SPINNER;
                case "minecraft:cave_spider" -> Foe.LOOMBACK;
                default -> null;
            };
            if (foe == null) continue;
            b.spawner(p.getX(), p.getY(), p.getZ(), foe); s.setChanged();
            l.sendBlockUpdated(p, s.getBlockState(), s.getBlockState(), 2); changed++;
        }
        return changed;
    }

    // ---- monster den: a hollow mound with an entrance tunnel, bones, and the creatures that live there --------

    void den(B b) {
        int ox = origin.getX(), oy = origin.getY(), oz = origin.getZ(), R = 8;
        Direction door = Direction.from2DDataValue(b.rng.nextInt(4));
        var biome = b.l.getBiome(origin);
        float temp = biome.value().getBaseTemperature();
        boolean mountain = biome.is(BiomeTags.IS_MOUNTAIN) || biome.is(BiomeTags.IS_HILL);
        boolean wet = biome.is(BiomeTags.IS_JUNGLE) || biome.value().getBaseTemperature() > .7f && biome.value().getBaseTemperature() < 1f && b.rng.nextBoolean();
        String[] residents = temp < .2f ? new String[]{"glacier_ram", "rakefox", "rakefox"}
            : temp > 1.5f ? new String[]{"slateback", "ploughback", "ploughback"}
            : mountain ? new String[]{"sap_warden", "cliff_sail", "cliff_sail"}
            : wet ? new String[]{"bog_crown", "fen_lantern", "fen_lantern"}
            : new String[]{"barkmaul", "loomback", "gloam_spinner"};
        BlockState shell = (temp < .2f ? Blocks.PACKED_ICE : temp > 1.5f ? Blocks.SANDSTONE : Blocks.MOSSY_COBBLESTONE).defaultBlockState();
        BlockState rough = (temp > 1.5f ? Blocks.SMOOTH_SANDSTONE : Blocks.COBBLESTONE).defaultBlockState();
        BlockState top = (temp < .2f ? Blocks.SNOW_BLOCK : temp > 1.5f ? Blocks.SAND : Blocks.COARSE_DIRT).defaultBlockState();
        for (int dx = -R - 1; dx <= R + 1; dx++) for (int dz = -R - 1; dz <= R + 1; dz++) {
            int x = ox + dx, z = oz + dz;
            for (int dy = -2; dy <= R; dy++) {
                double d = Math.sqrt(dx * dx + dz * dz + dy * dy * 1.6);
                if (d > R + .3) continue;
                int y = oy + dy;
                if (d < R - 2 && dy >= 0) b.set(x, y, z, Blocks.CAVE_AIR.defaultBlockState());
                else if (d < R - 2) b.set(x, y, z, b.n(x, y, z) < .3 ? Blocks.GRAVEL.defaultBlockState() : top);
                else b.set(x, y, z, d > R - .7 && dy > 1 ? top : b.n(x, y, z) < .5 ? shell : rough);
            }
            if (dx * dx + dz * dz <= (R - 1) * (R - 1)) b.foundation(x, oy - 2, z, rough);
        }
        // Entrance tunnel, 3 wide and 3 tall, from the middle out through the wall.
        for (int i = 0; i <= R + 2; i++) for (int w = -1; w <= 1; w++) for (int h = 0; h <= 2; h++) {
            int x = ox + door.getStepX() * i + door.getClockWise().getStepX() * w, z = oz + door.getStepZ() * i + door.getClockWise().getStepZ() * w;
            b.set(x, oy + h, z, Blocks.CAVE_AIR.defaultBlockState());
        }
        // Remains of what the residents dragged home, webs in the roof.
        for (int i = 0; i < 18; i++) {
            int x = ox + b.rng.nextInt(11) - 5, z = oz + b.rng.nextInt(11) - 5;
            int kind = b.rng.nextInt(5);
            BlockState s = switch (kind) { case 0 -> Blocks.BONE_BLOCK.defaultBlockState(); case 1 -> Blocks.SKELETON_SKULL.defaultBlockState(); case 2 -> Blocks.COBWEB.defaultBlockState(); default -> Blocks.COBWEB.defaultBlockState(); };
            b.set(x, kind >= 2 ? oy + 3 + b.rng.nextInt(2) : oy, z, s);
        }
        Direction back = door.getOpposite();
        b.chest(ox + back.getStepX() * 4, oy, oz + back.getStepZ() * 4, door, "den");
        if (b.rng.nextInt(3) == 0) b.set(ox + back.getClockWise().getStepX() * 4, oy, oz + back.getClockWise().getStepZ() * 4, eternia.rewards.Rewards.FATE_CACHE.get().defaultBlockState());
        b.creature(residents[0], ox, oy, oz);
        b.creature(residents[1], ox + 3, oy, oz - 2);
        b.creature(residents[2], ox - 3, oy, oz + 2);
    }

    // ---- crypt: a small mausoleum over stairs down to a buried corridor, burial chambers and a guarded vault ---

    void crypt(B b) {
        int ox = origin.getX(), oy = origin.getY(), oz = origin.getZ(), L = oy - 12;
        // Mausoleum.
        for (int x = ox - 4; x <= ox + 4; x++) for (int z = oz - 5; z <= oz + 5; z++) b.foundation(x, oy, z, Blocks.COBBLESTONE.defaultBlockState());
        b.stoneBox(ox - 4, oy, oz - 5, ox + 4, oy + 5, oz + 5);
        b.air(ox - 3, oy + 1, oz - 4, ox + 3, oy + 4, oz + 4);
        b.fill(ox - 4, oy + 6, oz - 5, ox + 4, oy + 6, oz + 5, Blocks.STONE_BRICK_SLAB.defaultBlockState());
        b.air(ox - 1, oy + 1, oz - 5, ox + 1, oy + 3, oz - 5);
        b.set(ox - 2, oy + 2, oz - 5, Blocks.IRON_BARS.defaultBlockState()); b.set(ox + 2, oy + 2, oz - 5, Blocks.IRON_BARS.defaultBlockState());
        b.set(ox - 3, oy + 1, oz + 4, Blocks.SOUL_LANTERN.defaultBlockState()); b.set(ox + 3, oy + 1, oz + 4, Blocks.SOUL_LANTERN.defaultBlockState());
        // Every buried room: shells first, then the air, so overlapping rooms join cleanly.
        List<int[]> rooms = new ArrayList<>();
        rooms.add(new int[]{ox - 1, L + 1, oz + 9, ox + 1, oy, oz + 9});               // landing under the stairs
        rooms.add(new int[]{ox - 1, L + 1, oz + 9, ox + 1, L + 4, oz + 34});           // the long corridor
        for (int cz : new int[]{oz + 15, oz + 25}) for (int side : new int[]{-1, 1})
            rooms.add(new int[]{side < 0 ? ox - 8 : ox + 2, L + 1, cz - 3, side < 0 ? ox - 2 : ox + 8, L + 4, cz + 3});
        rooms.add(new int[]{ox - 6, L + 1, oz + 34, ox + 6, L + 6, oz + 45});           // the vault
        for (int[] r : rooms) b.stoneBox(r[0] - 1, r[1] - 1, r[2] - 1, r[3] + 1, r[4] + 1, r[5] + 1);
        for (int[] r : rooms) b.air(r[0], r[1], r[2], r[3], r[4], r[5]);
        // Stairs down from the mausoleum floor. A stair faces its tall side, which is the way back up (north).
        for (int i = 0; i <= 11; i++) {
            int y = oy - i, z = oz - 2 + i;
            b.stoneBox(ox - 2, y - 1, z, ox + 2, y + 4, z);
            b.air(ox - 1, y, z, ox + 1, y + 3, z);
            for (int x = ox - 1; x <= ox + 1; x++) b.set(x, y, z, Blocks.STONE_BRICK_STAIRS.defaultBlockState().setValue(net.minecraft.world.level.block.StairBlock.FACING, Direction.NORTH));
        }
        b.air(ox - 1, oy + 1, oz - 2, ox + 1, oy + 1, oz + 3);
        // Burial chambers: sarcophagi with grave goods, two of them still restless.
        int c = 0;
        for (int cz : new int[]{oz + 15, oz + 25}) for (int side : new int[]{-1, 1}) {
            int x = side < 0 ? ox - 6 : ox + 6;
            b.fill(x - 1, L + 1, cz - 1, x + 1, L + 1, cz + 1, Blocks.CHISELED_STONE_BRICKS.defaultBlockState());
            b.chest(x, L + 2, cz, side < 0 ? Direction.EAST : Direction.WEST, "crypt");
            if (c++ % 2 == 0) b.spawner(x, L + 1, cz + 2, b.rng.nextBoolean() ? Foe.GHOUL : Foe.DUST_JACKAL);
            b.set(x - 2, L + 1, cz - 2, Blocks.SOUL_LANTERN.defaultBlockState());
            int variant = Math.floorMod((int)(seed ^ cz * 31L ^ side * 17L), 3);
            if (variant == 0) { // sarcophagus gallery, only the side chamber
                b.fill(x-1, L+1, cz-2, x+1, L+1, cz-2, Blocks.BONE_BLOCK.defaultBlockState());
                b.set(x, L+2, cz-2, Blocks.SKELETON_SKULL.defaultBlockState());
                b.cacheGate(x-side*2,L+1,cz,side<0?Direction.EAST:Direction.WEST);
                for(int z : new int[]{cz-1,cz+1}) b.fill(x-1,L+2,z,x+1,L+3,z,Blocks.IRON_BARS.defaultBlockState());
                b.fill(x+side,L+2,cz-1,x+side,L+3,cz+1,Blocks.IRON_BARS.defaultBlockState());
            } else if (variant == 1) { // dart aisle, visible plate and bypass
                int px = x-side*2;
                b.set(px, L+1, cz-2, Blocks.STONE_PRESSURE_PLATE.defaultBlockState());
                b.dartTrap(px, L+1, cz-3, Direction.SOUTH);
            } else { // burial web chamber with a lit safe side
                b.set(x-1,L+1,cz-2,Blocks.COBWEB.defaultBlockState());
                b.set(x+1,L+2,cz+1,Blocks.COBWEB.defaultBlockState());
                b.set(x+2,L+1,cz+2,Blocks.LANTERN.defaultBlockState());
            }
        }
        // The vault at the end, its keeper and the hoard.
        b.fill(ox - 2, L + 1, oz + 42, ox + 2, L + 1, oz + 44, Blocks.CHISELED_STONE_BRICKS.defaultBlockState());
        b.chest(ox - 1, L + 2, oz + 43, Direction.NORTH, "crypt_vault");
        b.chest(ox + 1, L + 2, oz + 43, Direction.NORTH, "crypt_vault");
        b.boss(eternia.boss.HighBosses.PALLBEARER, ox, L + 1, oz + 39, 180, 11);
        for (int i = 0; i < 14; i++) b.set(ox - 5 + b.rng.nextInt(11), L + 6, oz + 35 + b.rng.nextInt(10), Blocks.COBWEB.defaultBlockState());
        b.set(ox - 5, L + 1, oz + 44, Blocks.SOUL_LANTERN.defaultBlockState()); b.set(ox + 5, L + 1, oz + 44, Blocks.SOUL_LANTERN.defaultBlockState());
    }

    // ---- labyrinth: a buried maze with dart traps and dead-end lairs, its treasure vault and guardian at the heart

    void labyrinth(B b) {
        int ox = origin.getX(), oz = origin.getZ(), oy = origin.getY(), L = oy - LAB_DEPTH, N = LAB_N, C = LAB_C;
        int[][] links = new int[N][N]; // bit 0 east, 1 south, 2 west, 3 north
        boolean[][] seen = new boolean[N][N];
        java.util.ArrayDeque<int[]> stack = new java.util.ArrayDeque<>();
        stack.push(new int[]{0, 0}); seen[0][0] = true;
        int[] dx = {1, 0, -1, 0}, dz = {0, 1, 0, -1};
        while (!stack.isEmpty()) {
            int[] cur = stack.peek();
            List<Integer> open = new ArrayList<>();
            for (int d = 0; d < 4; d++) { int nx = cur[0] + dx[d], nz = cur[1] + dz[d]; if (nx >= 0 && nz >= 0 && nx < N && nz < N && !seen[nx][nz]) open.add(d); }
            if (open.isEmpty()) { stack.pop(); continue; }
            int d = open.get(b.rng.nextInt(open.size()));
            int nx = cur[0] + dx[d], nz = cur[1] + dz[d];
            links[cur[0]][cur[1]] |= 1 << d; links[nx][nz] |= 1 << ((d + 2) % 4);
            seen[nx][nz] = true; stack.push(new int[]{nx, nz});
        }
        // A few extra openings so it isn't a perfect tree: loops make it a real labyrinth.
        for (int i = 0; i < N; i++) { int x = b.rng.nextInt(N - 1), z = b.rng.nextInt(N); links[x][z] |= 1; links[x + 1][z] |= 4; }
        int mid = N / 2;
        b.stoneBox(ox, L, oz, ox + N * C, L + 5, oz + N * C);
        for (int i = 0; i < N; i++) for (int j = 0; j < N; j++) {
            int x0 = ox + i * C + 1, z0 = oz + j * C + 1;
            b.air(x0, L + 1, z0, x0 + C - 2, L + 4, z0 + C - 2);
            if ((links[i][j] & 1) != 0) b.air(x0 + C - 1, L + 1, z0, x0 + C - 1, L + 4, z0 + C - 2);
            if ((links[i][j] & 2) != 0) b.air(x0, L + 1, z0 + C - 1, x0 + C - 2, L + 4, z0 + C - 1);
            for (int x = x0; x <= x0 + C - 2; x++) for (int z = z0; z <= z0 + C - 2; z++) if (b.n(x, L, z) < .25) b.set(x, L, z, Blocks.MOSSY_COBBLESTONE.defaultBlockState());
        }
        // The heart: a 3×3-cell vault, lit, with the guardian and the hoard.
        int vx0 = ox + (mid - 1) * C + 1, vz0 = oz + (mid - 1) * C + 1, vx1 = ox + (mid + 2) * C - 1, vz1 = oz + (mid + 2) * C - 1;
        b.stoneBox(vx0 - 1, L + 5, vz0 - 1, vx1 + 1, L + 8, vz1 + 1);
        b.air(vx0, L + 1, vz0, vx1, L + 7, vz1);
        for (int i = mid - 1; i <= mid + 1; i++) for (int j = mid - 1; j <= mid + 1; j++) {
            if (i == mid - 1 && (links[i][j] & 4) != 0) b.air(vx0 - 1, L + 1, oz + j * C + 1, vx0 - 1, L + 4, oz + j * C + C - 1);
        }
        int cx = (vx0 + vx1) / 2, cz = (vz0 + vz1) / 2;
        b.fill(cx - 1, L, cz - 1, cx + 1, L, cz + 1, Blocks.CHISELED_STONE_BRICKS.defaultBlockState());
        b.chest(cx - 1, L + 1, cz, Direction.EAST, "labyrinth_vault");
        b.chest(cx + 1, L + 1, cz, Direction.WEST, "labyrinth_vault");
        for (int[] q : new int[][]{{vx0, vz0}, {vx1, vz0}, {vx0, vz1}, {vx1, vz1}}) b.set(q[0], L + 1, q[1], Blocks.LANTERN.defaultBlockState());
        b.boss(eternia.boss.HighBosses.COPYCAT, cx, L + 1, cz + 4, 180, 12);
        // Dead ends hold lairs and lost packs; plain corridors hide dart traps.
        int spawners = 0, chests = 0, traps = 0;
        for (int i = 0; i < N; i++) for (int j = 0; j < N; j++) {
            if (Math.abs(i - mid) <= 1 && Math.abs(j - mid) <= 1 || i == 0 && j == 0) continue;
            int x0 = ox + i * C + 1, z0 = oz + j * C + 1, links1 = Integer.bitCount(links[i][j]);
            double roll = b.n(i, 7, j);
            if (links1 == 1 && roll < .5 && spawners < 6) {
                Foe t = switch (spawners % 4) { case 0 -> Foe.GHOUL; case 1 -> Foe.GLOAM_SPINNER; case 2 -> Foe.DUST_JACKAL; default -> Foe.LOOMBACK; };
                b.spawner(x0 + 1, L + 1, z0 + 1, t); spawners++;
            } else if (links1 == 1 && chests < 6) { // Rotate the cache to the closed edge; the way back remains clear.
                Direction face = (links[i][j] & 1) != 0 ? Direction.EAST : (links[i][j] & 2) != 0 ? Direction.SOUTH : (links[i][j] & 4) != 0 ? Direction.WEST : Direction.NORTH;
                int cx1=x0+1-face.getStepX(), cz1=z0+1-face.getStepZ();
                b.chest(cx1, L+1, cz1, face, "labyrinth");
                if (roll > .7) {
                    b.cacheGate(cx1+face.getStepX(), L+1, cz1+face.getStepZ(), face);
                    var flank=face.getClockWise();
                    for(int sign:new int[]{-1,1}) b.fill(cx1+flank.getStepX()*sign,L+1,cz1+flank.getStepZ()*sign,cx1+flank.getStepX()*sign,L+2,cz1+flank.getStepZ()*sign,Blocks.IRON_BARS.defaultBlockState());
                }
                chests++; }
            else if (links1 == 2 && roll < .2 && traps < 10) {
                // Plate by a solid wall, a dispenser in that wall aimed at it.
                for (int d = 0; d < 4; d++) {
                    if ((links[i][j] & 1 << d) != 0) continue;
                    int px, pz;
                    if (dx[d] != 0) { px = dx[d] > 0 ? x0 + C - 2 : x0; pz = z0 + 1; } else { pz = dz[d] > 0 ? z0 + C - 2 : z0; px = x0 + 1; }
                    b.set(px, L + 1, pz, Blocks.STONE_PRESSURE_PLATE.defaultBlockState());
                    Direction face = d == 0 ? Direction.WEST : d == 1 ? Direction.NORTH : d == 2 ? Direction.EAST : Direction.SOUTH;
                    if (roll < .08) {
                        b.set(px, L+1, pz, Blocks.COBWEB.defaultBlockState());
                        b.set(px, L, pz, Blocks.MAGMA_BLOCK.defaultBlockState());
                    } else b.dartTrap(px + dx[d], L + 1, pz + dz[d], face);
                    traps++; break;
                }
            }
        }
        // Entrance: a ruined arch over a ladder shaft down into the first cell.
        int sx = ox + 2, sz = oz + 2, top = oy;
        if (b.column(sx, sz)) top = b.ground(sx, sz);
        for (int y = L + 1; y <= top + 1; y++) { b.set(sx, y, sz, Blocks.CAVE_AIR.defaultBlockState()); b.set(sx + 1, y, sz, b.stone(sx + 1, y, sz)); b.set(sx, y, sz, Blocks.LADDER.defaultBlockState().setValue(LadderBlock.FACING, Direction.WEST)); }
        for (int[] p : new int[][]{{-1, -1}, {-1, 1}, {1, -1}, {1, 1}}) {
            int h = 2 + (int) (b.n(sx + p[0], 0, sz + p[1]) * 3);
            for (int y = top; y < top + h; y++) b.set(sx + p[0] * 2, y, sz + p[1] * 2, b.stone(sx + p[0] * 2, y, sz + p[1] * 2));
        }
    }

    // ---- ruined watchtower: three broken floors, a ladder, and what the last watch left behind ---------------

    void tower(B b) {
        int ox = origin.getX(), oy = origin.getY(), oz = origin.getZ(), H = 16;
        for (int x = ox - 3; x <= ox + 3; x++) for (int z = oz - 3; z <= oz + 3; z++) b.foundation(x, oy, z, Blocks.COBBLESTONE.defaultBlockState());
        for (int y = oy; y <= oy + H; y++) for (int x = ox - 3; x <= ox + 3; x++) for (int z = oz - 3; z <= oz + 3; z++) {
            boolean wall = Math.abs(x - ox) == 3 || Math.abs(z - oz) == 3;
            double ruin = (y - oy - 5) / (double) H;
            if (wall) { if (b.n(x, y, z) > ruin * .9 || y < oy + 6) b.set(x, y, z, b.stone(x, y, z)); else b.set(x, y, z, Blocks.AIR.defaultBlockState()); }
            else b.set(x, y, z, (y - oy) % 5 == 0 && !(x == ox + 2 && z == oz + 2) ? Blocks.SPRUCE_PLANKS.defaultBlockState() : Blocks.AIR.defaultBlockState());
        }
        for (int y = oy + 1; y <= oy + H - 1; y++) b.set(ox + 2, y, oz + 2, Blocks.LADDER.defaultBlockState().setValue(LadderBlock.FACING, Direction.WEST));
        for (int y = oy; y <= oy + H; y++) b.set(ox + 3, y, oz + 2, b.stone(ox + 3, y, oz + 2));
        b.air(ox, oy + 1, oz - 3, ox, oy + 2, oz - 3);
        for (int x = ox - 3; x <= ox + 3; x += 2) b.set(x, oy + H + 1, oz - 3, b.stone(x, oy + H + 1, oz - 3));
        b.chest(ox - 2, oy + 11, oz - 2, Direction.SOUTH, "tower");
        b.chest(ox - 2, oy + 1, oz + 2, Direction.EAST, "tower");
        b.set(ox - 2, oy + 1, oz, eternia.hunt.Hunts.BOARD.get().defaultBlockState().setValue(net.minecraft.world.level.block.state.properties.BlockStateProperties.HORIZONTAL_FACING, Direction.EAST));
        b.spawner(ox - 1, oy + 6, oz, Foe.FLINT_SENTINEL);
        if (b.rng.nextBoolean()) b.set(ox + 1, oy + 1, oz - 1, eternia.rewards.Rewards.FATE_CACHE.get().defaultBlockState());
        b.set(ox, oy + 1, oz, Blocks.COBWEB.defaultBlockState());
        // On the roof stands what looks like a weathervane.
        b.boss(eternia.boss.HighBosses.WEATHERCOCK, ox, oy + H, oz, 180, 32);
    }

    // ---- bandit camp: tents round a fire, stolen goods, and the bandits ----------------------------------------

    void camp(B b) {
        int ox = origin.getX(), oy = origin.getY(), oz = origin.getZ();
        for (int x = ox - 9; x <= ox + 9; x++) for (int z = oz - 9; z <= oz + 9; z++) if (b.column(x, z)) {
            int g = b.ground(x, z);
            if (Math.abs(g - oy) <= 3) { for (int y = g; y <= oy + 5; y++) b.set(x, y, z, Blocks.AIR.defaultBlockState()); b.foundation(x, oy, z, Blocks.DIRT.defaultBlockState()); b.set(x, oy - 1, z, b.n(x, 0, z) < .4 ? Blocks.COARSE_DIRT.defaultBlockState() : Blocks.GRASS_BLOCK.defaultBlockState()); }
        }
        b.set(ox, oy, oz, Blocks.CAMPFIRE.defaultBlockState());
        int[][] tents = {{-6, -1, 0}, {5, -2, 1}, {-1, 5, 0}};
        BlockState[] cloth = {Blocks.WOOL.brown().defaultBlockState(), Blocks.WOOL.red().defaultBlockState(), Blocks.WOOL.white().defaultBlockState()};
        for (int t = 0; t < tents.length; t++) {
            int tx = ox + tents[t][0], tz = oz + tents[t][1];
            boolean alongX = tents[t][2] == 1;
            for (int k = 0; k < 5; k++) for (int h = 0; h < 3; h++) {
                int a = alongX ? tx + k : tx - h, c = alongX ? tz - h : tz + k, a2 = alongX ? tx + k : tx + h, c2 = alongX ? tz + h : tz + k;
                b.set(a, oy + 2 - h, c, cloth[t]); b.set(a2, oy + 2 - h, c2, cloth[t]);
            }
            b.chest(tx, oy, tz, Direction.NORTH, "camp");
        }
        b.set(ox + 2, oy, oz + 2, Blocks.BARREL.defaultBlockState()); b.set(ox - 2, oy, oz + 2, Blocks.BARREL.defaultBlockState());
        b.set(ox + 3, oy, oz - 3, Blocks.OAK_FENCE.defaultBlockState()); b.set(ox + 3, oy + 1, oz - 3, Blocks.LANTERN.defaultBlockState());
        b.creature("minecraft:pillager", ox + 2, oy, oz);
        b.creature("minecraft:pillager", ox - 2, oy, oz - 1);
        b.boss(eternia.boss.HighBosses.RACCOONTEUR, ox, oy, oz - 4, 180, 20);
        b.creature("rakefox", ox - 4, oy, oz + 3);
    }

    // ---- sealed vault: a shrine over stairs down to a door of unbreakable stone, opened only by a sealed key ---

    void vault(B b) {
        int ox = origin.getX(), oy = origin.getY(), oz = origin.getZ(), L = oy - 10;
        BlockState seal = Blocks.REINFORCED_DEEPSLATE.defaultBlockState();
        // Shrine: a raised platform with four pillars and the stairwell.
        for (int x = ox - 3; x <= ox + 3; x++) for (int z = oz - 3; z <= oz + 3; z++) { b.foundation(x, oy, z, Blocks.STONE_BRICKS.defaultBlockState()); b.set(x, oy - 1, z, Blocks.CHISELED_STONE_BRICKS.defaultBlockState()); }
        for (int[] c : new int[][]{{-3, -3}, {3, -3}, {-3, 3}, {3, 3}}) {
            int h = 3 + (int) (b.n(ox + c[0], 1, oz + c[1]) * 3);
            for (int y = oy; y < oy + h; y++) b.set(ox + c[0], y, oz + c[1], b.stone(ox + c[0], y, oz + c[1]));
            b.set(ox + c[0], oy + h, oz + c[1], Blocks.SOUL_LANTERN.defaultBlockState());
        }
        // Stairs and corridor, lined with stone.
        for (int i = 0; i <= 9; i++) {
            int y = oy - 1 - i, z = oz + i;
            b.stoneBox(ox - 2, y - 1, z, ox + 2, y + 4, z);
            b.air(ox - 1, y, z, ox + 1, y + 3, z);
            for (int x = ox - 1; x <= ox + 1; x++) b.set(x, y, z, Blocks.STONE_BRICK_STAIRS.defaultBlockState().setValue(net.minecraft.world.level.block.StairBlock.FACING, Direction.NORTH));
        }
        b.air(ox - 1, oy, oz - 1, ox + 1, oy + 2, oz);   // the floor and the first step stay
        b.stoneBox(ox - 2, L - 1, oz + 10, ox + 2, L + 4, oz + 13);
        b.air(ox - 1, L, oz + 10, ox + 1, L + 3, oz + 13);
        // The lock before the door, and the sealed treasury behind it.
        b.set(ox, L, oz + 13, Blocks.LODESTONE.defaultBlockState());
        b.fill(ox - 7, L - 1, oz + 14, ox + 7, L + 6, oz + 32, seal);
        b.air(ox - 6, L, oz + 15, ox + 6, L + 5, oz + 31);
        b.set(ox - 1, L + 3, oz + 12, Blocks.SOUL_LANTERN.defaultBlockState().setValue(net.minecraft.world.level.block.LanternBlock.HANGING, true));
        b.set(ox + 1, L + 3, oz + 12, Blocks.SOUL_LANTERN.defaultBlockState().setValue(net.minecraft.world.level.block.LanternBlock.HANGING, true));
        // The front is an open floor for the guardian, the hoard lies behind it.
        for (int x : new int[]{ox - 6, ox + 6}) for (int z : new int[]{oz + 15, oz + 31}) b.set(x, L, z, Blocks.GOLD_BLOCK.defaultBlockState());
        for (int x : new int[]{ox - 6, ox + 6}) for (int z : new int[]{oz + 16, oz + 21, oz + 26}) b.set(x, L + 3, z, Blocks.LANTERN.defaultBlockState());
        for (int x : new int[]{ox - 6, ox + 6}) for (int z : new int[]{oz + 16, oz + 21, oz + 26}) b.set(x, L + 2, z, Blocks.CHISELED_STONE_BRICKS.defaultBlockState());
        b.fill(ox - 1, L, oz + 29, ox + 1, L, oz + 30, Blocks.CHISELED_STONE_BRICKS.defaultBlockState());
        b.chest(ox - 1, L + 1, oz + 30, Direction.NORTH, "vault");
        b.chest(ox + 1, L + 1, oz + 30, Direction.NORTH, "vault");
        b.chest(ox - 5, L, oz + 29, Direction.EAST, "vault");
        b.chest(ox + 5, L, oz + 29, Direction.WEST, "vault");
        // Two treasure alcoves: an accessible lever beside each gate. No changes to the sealed key lock.
        for (int side : new int[]{-1, 1}) {
            int x=ox+side*5;
            for (int z : new int[]{oz+28,oz+30}) b.fill(x,L,z,x,L+1,z,Blocks.IRON_BARS.defaultBlockState());
            b.fill(ox+side*6,L,oz+28,ox+side*6,L+1,oz+30,Blocks.IRON_BARS.defaultBlockState());
            b.cacheGate(ox+side*4,L,oz+29,side<0?Direction.EAST:Direction.WEST);
            b.set(ox+side*4,L-1,oz+29,Blocks.CHISELED_STONE_BRICKS.defaultBlockState());
        }
        b.boss(eternia.boss.HighBosses.DEADBOLT, ox, L, oz + 21, 180, 12);
    }
}
