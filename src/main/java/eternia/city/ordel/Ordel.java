package eternia.city.ordel;

import com.mojang.logging.LogUtils;
import eternia.city.Capital;
import eternia.folk.Citizen;
import eternia.text.Emphasis;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.blocks.BlockStateParser;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.level.TicketType;
import net.minecraft.tags.BiomeTags;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CrossCollisionBlock;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.WallBlock;
import net.minecraft.world.level.block.entity.SignBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.dimension.DimensionType;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.saveddata.SavedDataType;
import net.minecraft.world.level.storage.LevelResource;
import net.minecraft.world.phys.AABB;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.RegisterCommandsEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

/**
 * Where Ordel stands in a world, and how it gets there. A site is looked for in the land the world would make, without making
 * it: flat, mild, near the height of the sea, best beside water, and only where no chunk was ever saved. So nothing a player
 * has built can lie under it, and a world from before Ordel gets it too, on land nobody has seen. Then the drawing in
 * {@link OrdelPlan} is put down chunk by chunk, a few milliseconds per tick, and goes on after a restart where it stopped.
 */
public final class Ordel {
    private Ordel() {}
    /** The land that is shaped round the plan, so that the city meets the country without a cliff. */
    static final int SKIRT = 32;
    /** How far from its middle a cut for the river can reach into a hillside. */
    private static final int VALLEY = 40;
    private static final int FLAGS = Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE | Block.UPDATE_SKIP_ON_PLACE;
    private static final long BUDGET = 8_000_000L;
    private static final TicketType HOLD = new TicketType(200L, TicketType.FLAG_LOADING);

    enum Phase { SEARCH, BUILD, JOIN, READY, NONE }
    static final class State extends SavedData {
        static final SavedDataType<State> TYPE = new SavedDataType<>(Identifier.fromNamespaceAndPath("eternia", "ordel"), State::new, CompoundTag.CODEC.xmap(State::load, State::save), null);
        Phase phase = Phase.SEARCH; int x, z, floor, cursor;
        /** The river outside the city, as pairs of x and z: down to the next water, or to a reedy pool. */
        int[] river = {};
        static State load(CompoundTag t) {
            var s = new State(); s.x = t.getIntOr("x", 0); s.z = t.getIntOr("z", 0); s.floor = t.getIntOr("floor", 0); s.cursor = t.getIntOr("cursor", 0); s.river = t.getIntArray("river").orElse(new int[0]);
            try { s.phase = Phase.valueOf(t.getStringOr("phase", "SEARCH")); } catch (IllegalArgumentException e) { s.phase = Phase.NONE; }
            return s;
        }
        CompoundTag save() { var t = new CompoundTag(); t.putString("phase", phase.name()); t.putInt("x", x); t.putInt("z", z); t.putInt("floor", floor); t.putInt("cursor", cursor); t.putIntArray("river", river); return t; }
        boolean placed() { return phase == Phase.BUILD || phase == Phase.JOIN || phase == Phase.READY; }
    }
    static State state(ServerLevel l) { return l.getServer().overworld().getDataStorage().computeIfAbsent(State.TYPE); }

    // ---- what the rest of the mod asks ----

    public static boolean ready(ServerLevel l) { return state(l).phase == Phase.READY; }
    public static int floor(ServerLevel l) { return state(l).floor; }
    /** From the plan to the world, and back. */
    public static int x(ServerLevel l, int planX) { return state(l).x + planX; }
    public static int z(ServerLevel l, int planZ) { return state(l).z + planZ; }
    private static boolean covers(State s, int x, int z, int more) { return Math.abs(x - s.x) <= -OrdelPlan.MIN + more && Math.abs(z - s.z) <= -OrdelPlan.MIN + more; }
    /** Inside the city, or on the land round it while it is still being built. */
    public static boolean zone(ServerLevel l, BlockPos p) {
        if (l.dimension() != Level.OVERWORLD) return false;
        var s = state(l);
        if (!s.placed() || p.getY() < s.floor + Canvas.LOW) return false;
        if (s.phase == Phase.READY) return p.getX() >= s.x + OrdelPlan.MIN && p.getX() <= s.x + OrdelPlan.MAX && p.getZ() >= s.z + OrdelPlan.MIN && p.getZ() <= s.z + OrdelPlan.MAX;
        return covers(s, p.getX(), p.getZ(), SKIRT) || chunkSet(s).contains(ChunkPos.pack(p));
    }
    public static boolean intersects(ServerLevel l, BlockPos p, int r) { if (l.dimension() != Level.OVERWORLD) return false; var s = state(l); return s.placed() && covers(s, p.getX(), p.getZ(), r); }
    /** Whether a wagon can go to this city: it stands, and so does the other one. */
    public static boolean wagons(ServerLevel l, String to) { return ready(l) && Capital.ready(l.getServer().overworld()) && (to.equals("Ordel") || to.equals("Veyr")); }
    /** The spot to stand on in front of a place of the plan ({@code inside}: in it), once the city is there. */
    public static BlockPos at(ServerLevel l, String place, boolean inside) {
        var q = OrdelPlan.get().places.get(place); if (q == null || !ready(l)) return null;
        return stand(l, inside ? q.in() : q.door());
    }
    /** The free spot here, or the nearest beside it on the same floor. */
    static BlockPos stand(ServerLevel l, int[] at) {
        var p = new BlockPos(x(l, at[0]), floor(l) + OrdelPlan.get().c.ground(at[0], at[1]) + 1, z(l, at[1]));
        if (!eternia.world.Loaded.at(l, p)) return p;
        for (int r = 0; r <= 4; r++) for (int dx = -r; dx <= r; dx++) for (int dz = -r; dz <= r; dz++) {
            if (Math.max(Math.abs(dx), Math.abs(dz)) != r) continue;
            if (eternia.world.Loaded.at(l, p.offset(dx, 0, dz)) && Citizen.clear(l, p.offset(dx, 0, dz)) instanceof BlockPos q && q.getY() <= p.getY() + 1) return q;
        }
        return p;
    }
    /** Puts a player down on the Broad Crossing side of the wagon house. */
    public static boolean arrive(ServerPlayer p, String place) {
        ServerLevel l = p.level().getServer().overworld();
        if (!ready(l)) return false;
        var q = OrdelPlan.get().places.get(place);
        l.getChunk(x(l, q.door()[0]) >> 4, z(l, q.door()[1]) >> 4);
        var at = stand(l, q.door());
        p.teleportTo(l, at.getX() + .5, at.getY(), at.getZ() + .5, Set.of(), 180, 0, false);
        return true;
    }

    // ---- events ----

    private static final String SEEN = "eternia_ordel_seen";
    public static void register() {
        eternia.playtest.TestMenu.add("World", "Visit Ordel", "The river city. A new world needs a few minutes to build it.", "ordel visit", eternia.playtest.TestMenu.CLOSE);
        NeoForge.EVENT_BUS.addListener((ServerTickEvent.Post e) -> tick(e.getServer().overworld()));
        NeoForge.EVENT_BUS.addListener((PlayerTickEvent.Post e) -> {
            if (!(e.getEntity() instanceof ServerPlayer p) || p.tickCount % 40 != 0 || p.isSpectator() || !ready(p.level()) || !zone(p.level(), p.blockPosition())) return;
            var all = p.getPersistentData(); var kept = all.getCompoundOrEmpty(Player.PERSISTED_NBT_TAG);
            if (kept.getBooleanOr(SEEN, false)) return;
            kept.putBoolean(SEEN, true); all.put(Player.PERSISTED_NBT_TAG, kept);
            p.sendSystemMessage(Emphasis.CHAT.of("**Welcome to Ordel**, the city of the Two Banks! **Clinic:** north-east. **Market and Commons Hall:** west of the bridge. **Inn and wagons to Veyr:** east of it. **Mill:** north. **Boats and fish:** south."));
        });
        NeoForge.EVENT_BUS.addListener((RegisterCommandsEvent e) -> e.getDispatcher().register(Commands.literal("ordel")
            .executes(c -> { var l = c.getSource().getServer().overworld(); c.getSource().sendSuccess(() -> Emphasis.CHAT.of(status(l)), false); return 1; })
            .then(Commands.literal("visit").requires(c -> c.permissions().hasPermission(net.minecraft.server.permissions.Permissions.COMMANDS_GAMEMASTER)).executes(c -> arrive(c.getSource().getPlayerOrException(), "wagons") ? 1 : 0))
            .then(Commands.literal("check").requires(c -> c.permissions().hasPermission(net.minecraft.server.permissions.Permissions.COMMANDS_GAMEMASTER)).executes(c -> { var l = c.getSource().getServer().overworld(); String said = check(l) + "\n" + Ordelians.roll(l); c.getSource().sendSuccess(() -> Component.literal(said), false); return 1; }))));
    }
    static String status(ServerLevel l) {
        var s = state(l);
        return switch (s.phase) {
            case SEARCH -> "Ordel is still **looking for a river**.";
            case NONE -> "This world has **no free, flat land** for Ordel within a few thousand blocks.";
            case READY -> "**Ordel** stands at **" + s.x + ", " + s.z + "**. " + (Capital.ready(l) ? "The **wagoner** at Veyr's stables, by the south gate, takes you there." : "It can be walked to.");
            default -> "Ordel is being built at **" + s.x + ", " + s.z + "**: " + s.cursor * 100 / Math.max(1, chunks(s).size()) + "%" + (s.phase == Phase.JOIN ? ", finishing" : "") + ".";
        };
    }

    // ---- a few milliseconds every tick ----

    private static Search search;
    private static State drawn;
    private static List<ChunkPos> chunks;
    private static Set<Long> chunkSet;
    private static BlockState[] palette;

    static void tick(ServerLevel l) {
        var s = state(l);
        if (s.phase == Phase.READY || s.phase == Phase.NONE) return;
        // Veyr first. Test worlds stay as they are, unless a test asks for the city.
        if (Boolean.getBoolean("eternia.smoke") && !Boolean.getBoolean("eternia.ordel")) return;
        if (Capital.generating(l) || l.getServer().getTickCount() < 200) return;
        if (s.phase == Phase.SEARCH) {
            if (search == null || search.l != l) search = new Search(l);
            if (search.step(System.nanoTime() + BUDGET)) { search.settle(s); search = null; s.setDirty(); }
            return;
        }
        build(l, s);
    }
    private static List<ChunkPos> chunks(State s) { if (drawn != s) { drawn = s; chunks = footprint(s.x, s.z, s.river); chunkSet = new HashSet<>(); chunks.forEach(c -> chunkSet.add(c.pack())); } return chunks; }
    private static Set<Long> chunkSet(State s) { chunks(s); return chunkSet; }
    /** Every chunk that is touched, for a city with its middle at x, z and a river that leaves it along these points. */
    static List<ChunkPos> footprint(int x, int z, int[] river) {
        var out = new LinkedHashSet<ChunkPos>(); int r = -OrdelPlan.MIN + SKIRT;
        for (int b = z - r >> 4; b <= z + r >> 4; b++) for (int a = x - r >> 4; a <= x + r >> 4; a++) out.add(new ChunkPos(a, b));
        for (int i = 0; i < river.length; i += 2) for (int b = river[i + 1] - VALLEY >> 4; b <= river[i + 1] + VALLEY >> 4; b++) for (int a = river[i] - VALLEY >> 4; a <= river[i] + VALLEY >> 4; a++) out.add(new ChunkPos(a, b));
        return List.copyOf(out);
    }
    /** Block names of the plan that this version of the game does not know. The launch test wants none. */
    static final List<String> UNKNOWN = new ArrayList<>();
    static synchronized BlockState[] palette() {
        if (palette != null) return palette;
        var names = OrdelPlan.get().c.palette(); var out = new BlockState[names.size()];
        for (int i = 0; i < out.length; i++) out[i] = names.get(i).isEmpty() ? null : parse(names.get(i));
        return palette = out;
    }
    static BlockState parse(String name) {
        String id = name.startsWith("e:") ? "eternia:" + name.substring(2) : name;
        try { return BlockStateParser.parseForBlock(BuiltInRegistries.BLOCK, id, false).blockState(); }
        catch (com.mojang.brigadier.exceptions.CommandSyntaxException e) {
            UNKNOWN.add(name); LogUtils.getLogger().warn("Ordel: {}", e.getMessage());
            var block = BuiltInRegistries.BLOCK.getValue(Identifier.parse(id.replaceAll("\\[.*", "")));   // the block without its properties, or nothing at all
            return block.defaultBlockState();
        }
    }

    private static void build(ServerLevel l, State s) {
        long until = System.nanoTime() + BUDGET;
        var all = chunks(s); var source = l.getChunkSource();
        for (int i = s.cursor; i < Math.min(all.size(), s.cursor + 6); i++) if (l.getServer().getTickCount() % 20 == 0 || i == s.cursor) source.addTicketWithRadius(HOLD, all.get(i), 1);
        while (s.cursor < all.size() && System.nanoTime() < until) {
            var c = all.get(s.cursor);
            for (int a = -1; a <= 1; a++) for (int b = -1; b <= 1; b++) if (source.getChunkNow(c.x() + a, c.z() + b) == null) { source.addTicketWithRadius(HOLD, c, 1); return; }
            if (s.phase == Phase.BUILD) chunk(l, s, c); else join(l, s, c);
            s.cursor++; s.setDirty();
        }
        if (s.cursor < all.size()) return;
        s.cursor = 0; s.phase = s.phase == Phase.BUILD ? Phase.JOIN : Phase.READY; s.setDirty();
        if (s.phase == Phase.READY) {
            LogUtils.getLogger().info("Ordel is finished at {}, {}", s.x, s.z);
            for (var p : l.getServer().getPlayerList().getPlayers()) p.sendSystemMessage(Emphasis.CHAT.of("Word comes up the river: there is a second city, **Ordel**, at **" + s.x + ", " + s.z + "**." + (Capital.ready(l) ? " **Wagons** leave from Veyr's stables, by the south gate." : "")));
            for (var p : l.players()) if (zone(l, p.blockPosition()) && !p.isSpectator()) arrive(p, "crossing");   // walls grew round whoever was there
        }
    }

    private static void chunk(ServerLevel l, State s, ChunkPos at) {
        // Land nobody has seen can still have its own beasts. Whoever belongs to a player stays.
        for (var e : l.getEntitiesOfClass(LivingEntity.class, new AABB(at.getMinBlockX(), l.getMinY(), at.getMinBlockZ(), at.getMaxBlockX() + 1, l.getMaxY(), at.getMaxBlockZ() + 1), e -> e instanceof Mob))
            if (inPlan(s, e.getBlockX(), e.getBlockZ()) && e.getY() > s.floor + Canvas.LOW && !(e instanceof TamableAnimal t && t.isTame()) && !e.hasCustomName() && !(((Mob) e).isLeashed()) && !(e instanceof Citizen)) e.discard();
        var near = new ArrayList<int[]>();
        for (int i = 0; i < s.river.length; i += 2) if (Math.abs(s.river[i] - at.getMiddleBlockX()) <= VALLEY + 9 && Math.abs(s.river[i + 1] - at.getMiddleBlockZ()) <= VALLEY + 9) near.add(new int[] {s.river[i], s.river[i + 1], s.river.length / 2 - i / 2});
        for (int x = at.getMinBlockX(); x <= at.getMaxBlockX(); x++) for (int z = at.getMinBlockZ(); z <= at.getMaxBlockZ(); z++) if (inPlan(s, x, z)) column(l, s, x, z); else land(l, s, x, z, near);
    }
    private static boolean inPlan(State s, int x, int z) { return OrdelPlan.get().c.in(x - s.x, z - s.z); }
    private static boolean solid(ServerLevel l, BlockPos at) { var s = l.getBlockState(at); return !s.is(BlockTags.LEAVES) && !s.is(BlockTags.LOGS) && s.isCollisionShapeFullBlock(l, at); }
    private static void set(ServerLevel l, BlockPos at, BlockState b) { if (l.getBlockState(at) != b) l.setBlock(at, b, FLAGS); }

    private static void column(ServerLevel l, State s, int x, int z) {
        var c = OrdelPlan.get().c; var blocks = palette(); var p = new BlockPos.MutableBlockPos();
        int px = x - s.x, pz = z - s.z, g = c.ground(px, pz);
        for (int y = l.getHeight(Heightmap.Types.WORLD_SURFACE, x, z); y > s.floor + Canvas.HIGH; y--) set(l, p.set(x, y, z), Blocks.AIR.defaultBlockState());
        for (int h = Canvas.HIGH; h > g; h--) { int k = c.code(px, h, pz); set(l, p.set(x, s.floor + h, z), k == Canvas.NOTHING ? Blocks.AIR.defaultBlockState() : blocks[k]); }
        for (int h = g; h >= Canvas.LOW; h--) {
            int k = c.code(px, h, pz); p.set(x, s.floor + h, z);
            if (k != Canvas.NOTHING) set(l, p, blocks[k]); else if (!solid(l, p)) set(l, p, (h > g - 3 ? Blocks.DIRT : Blocks.STONE).defaultBlockState());
        }
        for (int y = s.floor + Canvas.LOW - 1; y > l.getMinY() && !solid(l, p.set(x, y, z)); y--) set(l, p, Blocks.STONE.defaultBlockState());
    }
    /** Outside: slopes from the edge of the city to the land as it was, and the river on its way. */
    private static void land(ServerLevel l, State s, int x, int z, List<int[]> near) {
        int far = Math.max(Math.max(s.x + OrdelPlan.MIN - x, x - s.x - OrdelPlan.MAX), Math.max(s.z + OrdelPlan.MIN - z, z - s.z - OrdelPlan.MAX));
        double river = 999;
        for (var q : near) { double d = Math.hypot(q[0] - x, q[1] - z); if (d < river) river = d; }
        if (far > SKIRT && river > VALLEY) return;
        var p = new BlockPos.MutableBlockPos(); int sea = l.getSeaLevel() - 1;
        int top = l.getHeight(Heightmap.Types.WORLD_SURFACE, x, z), was = top;
        while (was > l.getMinY() && !solid(l, p.set(x, was, z))) was--;
        double h = was;
        if (far <= SKIRT) { double t = far / (SKIRT + 1.0); t = t * t * (3 - 2 * t); h = s.floor + (was - s.floor) * t; }
        if (river <= 7.5) h = Math.min(h, sea - (river < 5.5 ? 4 : 2)); else if (river <= VALLEY) h = Math.min(h, sea + .6 + (river - 7.5) * .8);
        int to = (int) Math.round(h);
        if (to == was) return;
        var skin = l.getBlockState(p.set(x, was, z));
        if (to < sea) skin = (Canvas.hash(x, z, 4) == 0 ? Blocks.GRAVEL : Blocks.SAND).defaultBlockState(); else if (!skin.is(BlockTags.DIRT) && !skin.is(Blocks.GRASS_BLOCK) && !skin.is(BlockTags.SAND) || skin.is(Blocks.DIRT)) skin = Blocks.GRASS_BLOCK.defaultBlockState();
        for (int y = Math.max(top, sea); y > to; y--) {
            p.set(x, y, z); var there = l.getBlockState(p);
            if (there.is(BlockTags.LOGS) || there.is(BlockTags.LEAVES)) for (int i = 0; i < 4; i++) { var q = new BlockPos(x + Canvas.DX[i], y, z + Canvas.DZ[i]); var leaf = l.getBlockState(q); if (leaf.is(BlockTags.LEAVES)) l.scheduleTick(q, leaf.getBlock(), 1); }
            set(l, p, (y <= sea ? Blocks.WATER : Blocks.AIR).defaultBlockState());
        }
        for (int y = to; y > Math.min(was, to - 3); y--) set(l, p.set(x, y, z), y == to ? skin : skin.is(BlockTags.SAND) ? Blocks.SAND.defaultBlockState() : Blocks.DIRT.defaultBlockState());
        set(l, p.set(x, to, z), skin);
        for (int y = Math.min(was, to - 3); y > l.getMinY() && !solid(l, p.set(x, y, z)); y--) set(l, p, Blocks.STONE.defaultBlockState());
        if (to < sea || !skin.is(Blocks.GRASS_BLOCK)) return;
        int k = Canvas.hash(x, z, 30);
        if (k < 7) set(l, p.set(x, to + 1, z), k < 5 ? Blocks.SHORT_GRASS.defaultBlockState() : k == 5 ? Blocks.FERN.defaultBlockState() : Blocks.OXEYE_DAISY.defaultBlockState());
        else if (river < 10 && k < 16) set(l, p.set(x, to + 1, z), parse("e:rainreed[age=2]"));
    }
    /** The second round: fences, panes, walls and stairs take hold of their neighbours, and signs get their words. */
    private static void join(ServerLevel l, State s, ChunkPos at) {
        var c = OrdelPlan.get().c; var blocks = palette();
        for (int x = at.getMinBlockX(); x <= at.getMaxBlockX(); x++) for (int z = at.getMinBlockZ(); z <= at.getMaxBlockZ(); z++) {
            if (!inPlan(s, x, z)) continue;
            for (int h = Canvas.LOW; h <= Canvas.HIGH; h++) {
                int k = c.code(x - s.x, h, z - s.z); if (k <= Canvas.AIR) continue;
                var kind = blocks[k].getBlock();
                if (!(kind instanceof CrossCollisionBlock || kind instanceof WallBlock || kind instanceof StairBlock)) continue;
                var p = new BlockPos(x, s.floor + h, z); var is = l.getBlockState(p); if (is.is(kind)) set(l, p, Block.updateFromNeighbourShapes(is, l, p));
            }
        }
        for (var sign : c.signs) {
            var p = new BlockPos(s.x + sign.x(), s.floor + sign.y(), s.z + sign.z());
            if (p.getX() >> 4 != at.x() || p.getZ() >> 4 != at.z() || !(l.getBlockEntity(p) instanceof SignBlockEntity e)) continue;
            var lines = new ArrayList<Component>(); for (int i = 0; i < 4; i++) lines.add(Component.literal(i < sign.lines().size() ? sign.lines().get(i) : ""));
            e.setText(new net.minecraft.world.level.block.entity.SignText(lines, lines, net.minecraft.world.item.DyeColor.WHITE, false), net.minecraft.world.level.block.entity.SignTextSlot.FRONT);
            e.setWaxed(true);
        }
    }

    /** Compares the drawing with what stands there now: blocks that are missing, and those that would fall off at a touch. */
    static String check(ServerLevel l) {
        var s = state(l); if (s.phase != Phase.READY) return "Ordel is not finished.";
        var c = OrdelPlan.get().c; var blocks = palette(); int all = 0, gone = 0, loose = 0; var worst = new HashMap<String, Integer>(); var where = new HashMap<String, String>();
        for (int x = c.min; x < c.min + c.side; x++) for (int z = c.min; z < c.min + c.side; z++) {
            l.getChunk(s.x + x >> 4, s.z + z >> 4);
            for (int h = Canvas.LOW; h <= Canvas.HIGH; h++) {
                int k = c.code(x, h, z); if (k <= Canvas.AIR) continue;
                var p = new BlockPos(s.x + x, s.floor + h, s.z + z); var is = l.getBlockState(p); all++;
                if (!is.is(blocks[k].getBlock())) { gone++; worst.merge("no " + c.palette().get(k) + " but " + BuiltInRegistries.BLOCK.getKey(is.getBlock()).getPath(), 1, Integer::sum); where.putIfAbsent(c.palette().get(k), x + "," + h + "," + z); }
                else if (!is.canSurvive(l, p)) { loose++; worst.merge("loose " + c.palette().get(k), 1, Integer::sum); where.putIfAbsent(c.palette().get(k), x + "," + h + "," + z); }
            }
        }
        var top = worst.entrySet().stream().sorted((a, b) -> b.getValue() - a.getValue()).limit(24).map(e -> e.getValue() + " " + e.getKey() + " at " + where.get(e.getKey().replaceAll("^(no|loose) | but .*", ""))).toList();
        return all + " blocks, " + gone + " missing, " + loose + " loose; unknown names: " + UNKNOWN + (top.isEmpty() ? "" : "\n" + String.join("\n", top));
    }

    // ---- where ----

    /** Reads the land the world would make at points 40 blocks apart, and weighs every place the city could stand. */
    static final class Search {
        static final int STEP = 40, HALF = 3;
        private static final int[] RINGS = {640, 1520, 2600, 4000};
        /** What a site may cost: its worst fault is a hill of a few blocks here and there. */
        private static final double GOOD = 110, FAIR = 330;
        final ServerLevel l; private final int ox, oz, sea;
        private final Map<Long, Double> land = new HashMap<>(); private final Map<Long, byte[]> regions = new HashMap<>();
        private final Path folder; private final net.minecraft.world.level.biome.BiomeResolver climate;
        private int ring = 0, next = 0, wait; private double best = Double.MAX_VALUE; private int bx, bz; private List<int[]> order; private boolean found;
        private final long began = System.nanoTime(); private long spent;
        Search(ServerLevel l) {
            this.l = l; sea = l.getSeaLevel() - 1;
            var spawn = l.getRespawnData().pos(); boolean veyr = Capital.enabled(l);
            ox = veyr ? 0 : spawn.getX() >> 4 << 4; oz = veyr ? 0 : spawn.getZ() >> 4 << 4;
            climate = l.getChunkSource().getGenerator().getBiomeSource().createUncachedResolver(l.getChunkSource().randomState());
            folder = DimensionType.getStorageFolder(l.dimension(), l.getServer().getWorldPath(LevelResource.ROOT)).resolve("region");
        }
        /** @return true when there is nothing left to look at. */
        boolean step(long until) {
            long t = System.nanoTime();
            try {
                while (System.nanoTime() < until) {
                    if (order == null) { order = around(RINGS[ring], RINGS[ring + 1]); next = 0; }
                    if (next >= order.size()) {
                        order = null; ring++;
                        if (best < GOOD || ring >= RINGS.length - 1) { found = best < FAIR; return true; }
                        continue;
                    }
                    var q = order.get(next); double cost = cost(q[0], q[1], until);
                    if (Double.isNaN(cost)) return false;   // go on with the same place next tick
                    next++;
                    if (cost < best) { best = cost; bx = q[0]; bz = q[1]; }
                }
                return false;
            } finally { spent += System.nanoTime() - t; }
        }
        private List<int[]> around(int from, int to) {
            var out = new ArrayList<int[]>();
            for (int x = -to / STEP; x <= to / STEP; x++) for (int z = -to / STEP; z <= to / STEP; z++) { double d = Math.hypot(x, z) * STEP; if (d >= from && d < to) out.add(new int[] {x * STEP, z * STEP}); }
            return out;
        }
        /** How much there is to level here; nothing if the time is up before all of it has been read. */
        private double cost(int x, int z, long until) {
            double all = (Math.hypot(x, z) - RINGS[0]) / 60, give = best;
            if (all >= give) return Double.MAX_VALUE;
            int r = -OrdelPlan.MIN + SKIRT + 16;
            for (int a = -r; a <= r; a += 32) for (int b = -r; b <= r; b += 32) if (seen(ox + x + a >> 4, oz + z + b >> 4)) return Double.MAX_VALUE;
            for (int i = 0; i < (2 * HALF + 1) * (2 * HALF + 1); i++) {
                int k = i * 23 % 49, a = k % 7 - HALF, b = k / 7 - HALF;   // here and there first, to give up early
                var q = height(x + a * STEP, z + b * STEP, until); if (q == null) return Double.NaN;
                double h = q % 1000, bad = h - q == 0 ? 0 : 14, d = h - sea - 3;
                all += bad + (d < -3 ? (Math.abs(a) <= 1 ? .4 : 1.6) + (-3 - d) * (Math.abs(a) <= 1 ? .15 : .7) : Math.max(0, Math.abs(d) - 3) * (d > 12 ? 1.8 : 1));
                if (all >= give) return Double.MAX_VALUE;
            }
            // Water for the river to come from and go to.
            for (int side : new int[] {-1, 1}) { boolean water = false; for (int a = -2; a <= 2; a++) for (int b = 4; b <= 7; b++) { var q = height(x + a * STEP, z + side * b * STEP, until); if (q == null) return Double.NaN; water |= q % 1000 < sea - 1; } if (!water) all += 12; }
            if (all < give) for (int a = -r; a <= r; a += 16) for (int b = -r; b <= r; b += 16) if (seen(ox + x + a >> 4, oz + z + b >> 4)) return Double.MAX_VALUE;
            if (all < give && settled(ox + x >> 4, oz + z >> 4)) all += 40;
            return all;
        }
        /** The height of the ground, plus 1000 where the climate is wrong for river farms; null when there is no time left to look. */
        private Double height(int x, int z, long until) {
            long k = (long) x << 32 | z & 0xffffffffL; var known = land.get(k); if (known != null) return known;
            if (System.nanoTime() > until) return null;
            var source = l.getChunkSource();
            double h = Math.max(0, source.getGenerator().getBaseHeight(ox + x, oz + z, Heightmap.Types.OCEAN_FLOOR_WG, l, source.randomState()) - 1);
            Holder<Biome> biome = climate.getNoiseBiome(ox + x >> 2, (int) Math.max(h, sea) >> 2, oz + z >> 2);
            float warm = biome.value().getBaseTemperature();
            if (warm < .3f || warm > 1.3f || biome.is(BiomeTags.IS_JUNGLE) || biome.is(BiomeTags.IS_DEEP_OCEAN) || biome.is(BiomeTags.IS_BADLANDS)) h += 1000;
            land.put(k, h); return h;
        }
        /** Whether anything was ever saved or is loaded there: someone may have built on it. */
        boolean seen(int cx, int cz) {
            if (l.getChunkSource().chunkMap.getVisibleChunkIfPresent(ChunkPos.pack(cx, cz)) != null) return true;
            var head = regions.computeIfAbsent(ChunkPos.pack(cx >> 5, cz >> 5), k -> {
                var file = folder.resolve("r." + (cx >> 5) + "." + (cz >> 5) + ".mca");
                if (!Files.exists(file)) return new byte[0];
                try (var in = Files.newInputStream(file)) { return in.readNBytes(4096); } catch (IOException e) { return null; }
            });
            if (head == null) return true;   // cannot be read: better keep away
            int i = ((cx & 31) + (cz & 31) * 32) * 4;
            return head.length >= i + 4 && (head[i] | head[i + 1] | head[i + 2] | head[i + 3]) != 0;
        }
        /** A village or another large place could begin close by. */
        private boolean settled(int cx, int cz) {
            var s = l.getChunkSource().getGeneratorState();
            for (var set : s.possibleStructureSets()) { String id = set.getRegisteredName(); if (id.contains("village") || id.contains("outpost") || id.contains("mansion")) if (s.hasStructureChunkInRange(set, cx, cz, 9)) return true; }
            return false;
        }
        void settle(State s) {
            var log = LogUtils.getLogger();
            if (found) {
                s.x = ox + bx >> 4 << 4; s.z = oz + bz >> 4 << 4; s.floor = sea - OrdelPlan.WATER;
                // Look at the land as it is on disk now, not as it was when the search began.
                l.getChunkSource().chunkMap.synchronize(true).join(); regions.clear();
                s.river = river(s);
                if (footprint(s.x, s.z, s.river).stream().anyMatch(c -> seen(c.x(), c.z()))) s.river = new int[0];
                if (footprint(s.x, s.z, s.river).stream().anyMatch(c -> seen(c.x(), c.z()))) { log.info("Ordel: someone went to {}, {} meanwhile, looking again", s.x, s.z); return; }
                s.phase = Phase.BUILD; s.cursor = 0;
            } else s.phase = Phase.NONE;
            log.info("Ordel: {} at {}, {} (cost {}, {} points read, {} ms of work in {} s)", s.phase, s.x, s.z, Math.round(best), land.size(), spent / 1_000_000, (System.nanoTime() - began) / 1_000_000_000);
        }
        /** From both ends of the river in the plan to the nearest water, in one bend; without water a short way, to a pool. */
        private int[] river(State s) {
            var out = new ArrayList<Integer>();
            for (int side : new int[] {-1, 1}) {
                int end = side < 0 ? OrdelPlan.MIN - 1 : OrdelPlan.MAX + 1, sx = s.x + OrdelPlan.river(end), sz = s.z + end;
                int tx = sx + side * 14, tz = sz + side * 44; double near = Double.MAX_VALUE;
                for (int a = -160; a <= 160; a += 20) for (int b = 36; b <= 220; b += 20) {
                    double d = Math.hypot(a, b); if (d >= near || Math.abs(a) > b + 20) continue;
                    var q = height(sx + a - ox, sz + side * b - oz, Long.MAX_VALUE); if (q % 1000 < sea - 1) { near = d; tx = sx + a; tz = sz + side * b; }
                }
                double mx = sx + side * 3, mz = sz + side * Math.abs(tz - sz) * .6; int n = (int) Math.hypot(tx - sx, tz - sz);
                for (int i = 0; i <= n; i++) { double t = (double) i / n, u = 1 - t; out.add((int) Math.round(u * u * sx + 2 * u * t * mx + t * t * tx + 5 * Math.sin(t * Math.PI * 2) * Math.min(1, n / 80.0))); out.add((int) Math.round(u * u * sz + 2 * u * t * mz + t * t * tz)); }
                if (near == Double.MAX_VALUE) for (int i = 0; i < 16; i++) { out.add(tx + (int) Math.round(9 * Math.cos(i * Math.PI / 8))); out.add(tz + (int) Math.round(7 * Math.sin(i * Math.PI / 8))); }   // the pool
            }
            return out.stream().mapToInt(i -> i).toArray();
        }
    }
}
