package eternia.city.town;

import eternia.text.Voice;
import com.mojang.logging.LogUtils;
import eternia.city.Builders;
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
 * A city that is drawn first and then put into the world: where it stands, and how it gets there. A site is looked for in the
 * land the world would make, without making it, and only where no chunk was ever saved. So nothing a player has built can lie
 * under it, and a world from before the city gets it too, on land nobody has seen. Then the drawing of its {@link Plan} is put
 * down chunk by chunk, a few milliseconds per tick, and goes on after a restart where it stopped. The cities are built one
 * after the other, Veyr first. How to add one: docs/ORDEL.md.
 */
public abstract class Town {
    /** Every drawn city, in the order they are built. */
    public static final List<Town> ALL = new ArrayList<>();
    /** "ordel": the start of every place in the city, the name of its saved data and its command. */
    public final String id, name;
    public final Townsfolk folk;
    protected Town(String id, String name) { this.id = id; this.name = name; type = new SavedDataType<>(Identifier.fromNamespaceAndPath("eternia", id), State::new, CompoundTag.CODEC.xmap(State::load, State::save), null); folk = new Townsfolk(this); }

    // ---- what each city says for itself ----

    public abstract Plan plan();
    /** The top block of the water, seen from the street; it lies level with the sea of the world, unless the city chooses its own {@link Search#floor}. */
    protected abstract int water();
    /** What it costs to stand here, using {@link Search#height}: 0 is perfect, NaN means the time is up. Sets {@link Search#turned}, and {@link Search#floor} if the city does not lie by the sea. */
    protected abstract double cost(Search s, int x, int z, double give, long until);
    /** Whether this climate suits the city. */
    protected abstract boolean mild(Holder<Biome> biome, float warmth);
    protected abstract void people(Townsfolk.Book book);
    /** Where people of this city go for a kind of place that only it has; null if it has none. */
    protected abstract int[] spot(String kind, int n);
    protected abstract String welcome();
    /** What it looks for, and what it could not find. */
    protected abstract String seeks();
    /** How the news of the finished city begins, without its place. */
    protected abstract String news();
    protected abstract String about();

    /** The land that is shaped round the plan, so that the city meets the country without a cliff. */
    static final int SKIRT = 32;
    /** How far from its middle a cut for the river can reach into a hillside. */
    private static final int VALLEY = 40;
    private static final long LEAST = 1_000_000L, BUDGET = 8_000_000L;

    enum Phase { SEARCH, BUILD, JOIN, READY, NONE }
    static final class State extends SavedData {
        Phase phase = Phase.SEARCH; int x, z, floor, cursor;
        /** How many quarter turns to the right the drawing was given, so that a harbour looks at the sea. */
        int turn;
        /** The river outside the city, as pairs of x and z: down to the next water, or to a reedy pool. */
        int[] river = {};
        static State load(CompoundTag t) {
            var s = new State(); s.x = t.getIntOr("x", 0); s.z = t.getIntOr("z", 0); s.floor = t.getIntOr("floor", 0); s.cursor = t.getIntOr("cursor", 0); s.turn = t.getIntOr("turn", 0) & 3; s.river = t.getIntArray("river").orElse(new int[0]);
            try { s.phase = Phase.valueOf(t.getStringOr("phase", "SEARCH")); } catch (IllegalArgumentException e) { s.phase = Phase.NONE; }
            return s;
        }
        CompoundTag save() { var t = new CompoundTag(); t.putString("phase", phase.name()); t.putInt("x", x); t.putInt("z", z); t.putInt("floor", floor); t.putInt("cursor", cursor); t.putInt("turn", turn); t.putIntArray("river", river); return t; }
        /** From the plan to the world and back. The square of the plan turns within itself. */
        int x(int px, int pz) { return x + switch (turn) { case 1 -> -1 - pz; case 2 -> -1 - px; case 3 -> pz; default -> px; }; }
        int z(int px, int pz) { return z + switch (turn) { case 1 -> px; case 2 -> -1 - pz; case 3 -> -1 - px; default -> pz; }; }
        int px(int wx, int wz) { int a = wx - x, b = wz - z; return switch (turn) { case 1 -> b; case 2 -> -1 - a; case 3 -> -1 - b; default -> a; }; }
        int pz(int wx, int wz) { int a = wx - x, b = wz - z; return switch (turn) { case 1 -> -1 - a; case 2 -> -1 - b; case 3 -> a; default -> b; }; }
        boolean placed() { return phase == Phase.BUILD || phase == Phase.JOIN || phase == Phase.READY; }
    }
    private final SavedDataType<State> type;
    State state(ServerLevel l) { return l.getServer().overworld().getDataStorage().computeIfAbsent(type); }

    // ---- what the rest of the mod asks ----

    public static Town of(String id) { for (var t : ALL) if (t.id.equals(id)) return t; return null; }
    /** The city whose person or place this is, by the start of its name; null for Veyr and the villages. */
    public static Town by(String key) { for (var t : ALL) if (key.startsWith(t.id + "_")) return t; return null; }
    public static Town at(ServerLevel l, BlockPos p) { for (var t : ALL) if (t.zone(l, p)) return t; return null; }
    /** Inside any of the drawn cities, or on the land round one that is being built. */
    public static boolean within(ServerLevel l, BlockPos p) { return at(l, p) != null; }
    public static boolean near(ServerLevel l, BlockPos p, int r) { for (var t : ALL) if (t.intersects(l, p, r)) return true; return false; }
    /** Whether walls are growing here right now. */
    public static boolean rising(ServerLevel l, BlockPos p) { var t = at(l, p); return t != null && !t.ready(l); }
    static boolean stands(ServerLevel l, String city) { var t = of(city); return t == null ? Capital.ready(l.getServer().overworld()) : t.ready(l); }
    /** The finished cities by name, and where they lie. */
    public static java.util.Map<String, BlockPos> standing(ServerLevel l) {
        var out = new java.util.LinkedHashMap<String, BlockPos>();
        if (l.dimension() != Level.OVERWORLD) return out;
        if (Capital.ready(l)) out.put("Veyr", BlockPos.ZERO);
        for (var t : ALL) if (t.ready(l)) { var s = t.state(l); out.put(t.name, new BlockPos(s.x, 0, s.z)); }
        return out;
    }
    public static String called(String city) { var t = of(city); return t == null ? "Veyr" : t.name; }
    /** Where someone of this trade takes travellers now: wagons from Veyr to Ordel and to Keldran, a barge on to Thessa, wagons from all of them but Veyr to Harth, from Veyr and Ordel up to Serevan, and back. Empty if nowhere. */
    public static List<String> trips(ServerLevel l, String city, String role) {
        var all = switch (city + " " + role) {
            case "veyr wagoner" -> List.of(stands(l, "ordel") ? "ordel" : "thessa", "keldran", "serevan");
            case "ordel wagoner" -> List.of("veyr", "harth", "serevan");
            case "keldran wagoner" -> List.of("veyr", "harth");
            case "serevan wagoner" -> List.of("veyr", "ordel");
            case "thessa broker" -> List.of("harth");
            case "harth wagoner" -> List.of("ordel", "thessa", "keldran");
            case "ordel harbourmaster" -> List.of("thessa");
            case "thessa harbourmaster" -> List.of(stands(l, "ordel") ? "ordel" : "veyr");
            default -> List.<String>of();
        };
        return stands(l, city) ? all.stream().filter(to -> stands(l, to)).toList() : List.of();
    }
    /** Towards Veyr nobody pays: no one is stranded without a coin. From Harth and from Serevan nobody ever does. */
    public static boolean homeward(String city, String to) { return to.equals("veyr") || city.equals("harth") || city.equals("serevan") || city.equals("thessa") && !to.equals("harth"); }
    public static boolean travel(ServerPlayer p, String from, String to) { var t = of(to); return t == null ? Capital.arrive(p) : t.arrive(p, t.landing(from)); }
    /** The place where travellers from that city get off. */
    protected abstract String landing(String from);

    public boolean ready(ServerLevel l) { return state(l).phase == Phase.READY; }
    private boolean covers(State s, int x, int z, int more) { return Math.abs(x - s.x) <= -Plan.MIN + more && Math.abs(z - s.z) <= -Plan.MIN + more; }
    /** Inside the city, or on the land round it while it is still being built. */
    public boolean zone(ServerLevel l, BlockPos p) {
        if (l.dimension() != Level.OVERWORLD) return false;
        var s = state(l);
        if (!s.placed() || p.getY() < s.floor + Canvas.LOW) return false;
        if (s.phase == Phase.READY) return p.getX() >= s.x + Plan.MIN && p.getX() <= s.x + Plan.MAX && p.getZ() >= s.z + Plan.MIN && p.getZ() <= s.z + Plan.MAX;
        return covers(s, p.getX(), p.getZ(), SKIRT) || chunkSet(s).contains(ChunkPos.pack(p));
    }
    public boolean intersects(ServerLevel l, BlockPos p, int r) { if (l.dimension() != Level.OVERWORLD) return false; var s = state(l); return s.placed() && covers(s, p.getX(), p.getZ(), r); }
    /** The spot to stand on in front of a place of the plan ({@code inside}: in it), once the city is there. */
    public BlockPos at(ServerLevel l, String place, boolean inside) {
        var q = plan().places.get(place); if (q == null || !ready(l)) return null;
        return stand(l, inside ? q.in() : q.door());
    }
    /** The first block over the ground at this spot of the plan, once the city is there; and how often the drawing was turned. */
    public BlockPos over(ServerLevel l, int x, int z) { var s = state(l); return s.phase == Phase.READY ? new BlockPos(s.x(x, z), s.floor + plan().c.ground(x, z) + 1, s.z(x, z)) : null; }
    public int turned(ServerLevel l) { return state(l).turn; }
    /** The free spot here, or the nearest beside it on the same floor. */
    BlockPos stand(ServerLevel l, int[] at) {
        var s = state(l); var p = new BlockPos(s.x(at[0], at[1]), s.floor + plan().c.ground(at[0], at[1]) + 1, s.z(at[0], at[1]));
        if (!eternia.world.Loaded.at(l, p)) return p;
        for (int r = 0; r <= 4; r++) for (int dx = -r; dx <= r; dx++) for (int dz = -r; dz <= r; dz++) {
            if (Math.max(Math.abs(dx), Math.abs(dz)) != r) continue;
            if (eternia.world.Loaded.at(l, p.offset(dx, 0, dz)) && Citizen.clear(l, p.offset(dx, 0, dz)) instanceof BlockPos q && q.getY() <= p.getY() + 1) return q;
        }
        return p;
    }
    /** For the stories: a place a guard knows, one of the plan by its name, or where the person "to_<id>" works. Null until the city is there. */
    public BlockPos spot(ServerLevel l, String what) { var at = folk.place(l, null, what, 0); return at != null ? at : at(l, what, true); }
    public BlockPos whereabouts(ServerLevel l, String id) { return folk.whereabouts(l, id); }
    public List<BlockPos> walk(ServerLevel l, BlockPos from, BlockPos to) { return folk.route(l, from, to); }
    public BlockPos near(ServerLevel l, int x, int z) { var s = state(l); return stand(l, new int[] {s.px(x, z), s.pz(x, z)}); }
    /** The middle of the city, and how travellers come here. */
    public BlockPos middle(ServerLevel l) { var s = state(l); return new BlockPos(s.x, s.floor, s.z); }
    public String way(ServerLevel l) { return road(l); }
    /** Puts a player down before this place, looking at its door. */
    public boolean arrive(ServerPlayer p, String place) {
        ServerLevel l = p.level().getServer().overworld();
        if (!ready(l)) return false;
        var q = plan().places.get(place);
        var s = state(l); int[] d = q.door();
        l.getChunk(s.x(d[0], d[1]) >> 4, s.z(d[0], d[1]) >> 4);
        var at = stand(l, d); float look = Math.abs(q.in()[0] - d[0]) > Math.abs(q.in()[1] - d[1]) ? q.in()[0] > d[0] ? -90 : 90 : q.in()[1] > d[1] ? 0 : 180;
        p.teleportTo(l, at.getX() + .5, at.getY(), at.getZ() + .5, Set.of(), look + 90 * s.turn, 0, false);
        return true;
    }

    // ---- events ----

    /** Once for all cities, after they are in {@link #ALL}. */
    public static void register() {
        for (var t : ALL) eternia.playtest.TestMenu.add("World", "Visit " + t.name, t.about() + " A new world needs a few minutes to build it.", t.id + " visit", eternia.playtest.TestMenu.CLOSE);
        // Drawing a plan takes up to a third of a second, so it is done beside the game, before the first city needs it.
        NeoForge.EVENT_BUS.addListener((net.neoforged.neoforge.event.server.ServerStartedEvent e) -> Thread.ofPlatform().daemon().name("Eternia city plans").start(() -> ALL.forEach(Town::plan)));
        NeoForge.EVENT_BUS.addListener((ServerTickEvent.Post e) -> { var l = e.getServer().overworld(); for (var t : ALL) if (t.tick(l)) break; });
        NeoForge.EVENT_BUS.addListener((PlayerTickEvent.Post e) -> {
            if (!(e.getEntity() instanceof ServerPlayer p) || p.tickCount % 40 != 0 || p.isSpectator() || !(at(p.level(), p.blockPosition()) instanceof Town t) || !t.ready(p.level())) return;
            var all = p.getPersistentData(); var kept = all.getCompoundOrEmpty(Player.PERSISTED_NBT_TAG); String seen = "eternia_" + t.id + "_seen";
            if (kept.getBooleanOr(seen, false)) return;
            kept.putBoolean(seen, true); all.put(Player.PERSISTED_NBT_TAG, kept);
            Voice.CITY.line(t.welcome()).from("City of " + t.name).to(p);
        });
        NeoForge.EVENT_BUS.addListener((RegisterCommandsEvent e) -> { for (var t : ALL) e.getDispatcher().register(Commands.literal(t.id)
            .executes(c -> { var l = c.getSource().getServer().overworld(); c.getSource().sendSuccess(() -> Emphasis.CHAT.of(t.status(l)), false); return 1; })
            .then(Commands.literal("visit").requires(c -> c.permissions().hasPermission(net.minecraft.server.permissions.Permissions.COMMANDS_GAMEMASTER)).executes(c -> t.arrive(c.getSource().getPlayerOrException(), t.landing("veyr")) ? 1 : 0))
            .then(Commands.literal("check").requires(c -> c.permissions().hasPermission(net.minecraft.server.permissions.Permissions.COMMANDS_GAMEMASTER)).executes(c -> { var l = c.getSource().getServer().overworld(); String said = t.check(l) + "\n" + t.folk.roll(l) + "\n" + eternia.story.Story.checked(l, t.id); c.getSource().sendSuccess(() -> Component.literal(said), false); return 1; }))); });
        Townsfolk.register();
    }
    /** How to get here, in a few words. */
    private String road(ServerLevel l) {
        for (String[] w : new String[][] {{"veyr", "wagoner", "The **wagoner** at Veyr's stables, by the south gate, takes you there."}, {"ordel", "harbourmaster", "The **ferry master** on Ordel's quay takes you there."}, {"ordel", "wagoner", "The **wagoner** in Ordel takes you there."}, {"thessa", "broker", "The **broker** in Thessa's Foreign Row finds you a cart there."}}) if (trips(l, w[0], w[1]).contains(id)) return " " + w[2];
        return " It can be walked to.";
    }
    String status(ServerLevel l) {
        var s = state(l);
        return switch (s.phase) {
            case SEARCH -> name + " is still **looking for " + seeks() + "**.";
            case NONE -> "This world has **no free place** for " + name + " within a few thousand blocks: it needs " + seeks() + ".";
            case READY -> "**" + name + "** stands at **" + s.x + ", " + s.z + "**." + road(l);
            default -> name + " is being built at **" + s.x + ", " + s.z + "**: " + s.cursor * 100 / Math.max(1, chunks(s).size()) + "%" + (s.phase == Phase.JOIN ? ", finishing" : "") + ".";
        };
    }

    // ---- a few milliseconds every tick ----

    private Search search;
    private State drawn;
    private List<ChunkPos> chunks;
    private Set<Long> chunkSet;
    private BlockState[] palette;
    private int palettes = -1;

    /** Whether a city of this world is still looked for or built. */
    public static boolean working(ServerLevel l) {
        for (var t : ALL) { var phase = t.state(l).phase; if (phase != Phase.READY && phase != Phase.NONE) return true; }
        return false;
    }
    /** @return true while there is work left, so that the next city waits. */
    boolean tick(ServerLevel l) {
        var s = state(l);
        if (s.phase == Phase.READY || s.phase == Phase.NONE) return false;
        // Veyr first. Test worlds stay as they are, unless a test asks for the city.
        if (Boolean.getBoolean("eternia.smoke") && !Boolean.getBoolean("eternia.ordel")) return true;
        if (Capital.generating(l) || l.getServer().getTickCount() < 200) return true;
        if (s.phase == Phase.SEARCH) {
            if (search == null || search.l != l) search = new Search(l);
            if (search.step(System.nanoTime() + Builders.budget(l.getServer(), LEAST, BUDGET))) { search.settle(s); search = null; s.setDirty(); }
            return true;
        }
        build(l, s);
        return true;
    }
    private List<ChunkPos> chunks(State s) { if (drawn != s) { drawn = s; chunks = footprint(s.x, s.z, s.river); chunkSet = new HashSet<>(); chunks.forEach(c -> chunkSet.add(c.pack())); } return chunks; }
    private Set<Long> chunkSet(State s) { chunks(s); return chunkSet; }
    /** Every chunk that is touched, for a city with its middle at x, z and a river that leaves it along these points. */
    static List<ChunkPos> footprint(int x, int z, int[] river) {
        var out = new LinkedHashSet<ChunkPos>(); int r = -Plan.MIN + SKIRT;
        for (int b = z - r >> 4; b <= z + r >> 4; b++) for (int a = x - r >> 4; a <= x + r >> 4; a++) out.add(new ChunkPos(a, b));
        for (int i = 0; i < river.length; i += 2) for (int b = river[i + 1] - VALLEY >> 4; b <= river[i + 1] + VALLEY >> 4; b++) for (int a = river[i] - VALLEY >> 4; a <= river[i] + VALLEY >> 4; a++) out.add(new ChunkPos(a, b));
        return List.copyOf(out);
    }
    /** Block names of the plan that this version of the game does not know. The launch test wants none. */
    static final List<String> UNKNOWN = new ArrayList<>();
    /** The blocks of the plan as they are placed, turned like the city. */
    synchronized BlockState[] palette(int turn) {
        if (palettes == turn) return palette;
        var names = plan().c.palette(); var out = new BlockState[names.size()]; var way = net.minecraft.world.level.block.Rotation.values()[turn];
        for (int i = 0; i < out.length; i++) out[i] = names.get(i).isEmpty() ? null : parse(names.get(i)).rotate(way);
        palettes = turn; return palette = out;
    }
    static BlockState parse(String name) {
        String id = name.startsWith("e:") ? "eternia:" + name.substring(2) : name;
        try { return BlockStateParser.parseForBlock(BuiltInRegistries.BLOCK, id, false).blockState(); }
        catch (com.mojang.brigadier.exceptions.CommandSyntaxException e) {
            UNKNOWN.add(name); LogUtils.getLogger().warn("A city: {}", e.getMessage());
            var block = BuiltInRegistries.BLOCK.getValue(Identifier.parse(id.replaceAll("\\[.*", "")));   // the block without its properties, or nothing at all
            return block.defaultBlockState();
        }
    }

    private void build(ServerLevel l, State s) {
        long until = System.nanoTime() + Builders.budget(l.getServer(), LEAST, BUDGET);
        var all = chunks(s);
        for (int i = s.cursor; i < Math.min(all.size(), s.cursor + Builders.ahead(l.getServer())); i++) if (l.getServer().getTickCount() % 20 == 0 || i == s.cursor) Builders.ask(l, all.get(i).x(), all.get(i).z());
        while (s.cursor < all.size() && System.nanoTime() < until) {
            var c = all.get(s.cursor);
            if (!Builders.there(l, c.x(), c.z())) return;
            if (s.phase == Phase.BUILD) chunk(l, s, c); else join(l, s, c);
            s.cursor++; s.setDirty();
        }
        if (s.cursor < all.size()) return;
        s.cursor = 0; s.phase = s.phase == Phase.BUILD ? Phase.JOIN : Phase.READY; s.setDirty();
        if (s.phase == Phase.READY) {
            LogUtils.getLogger().info("{} is finished at {}, {}", name, s.x, s.z);
            for (var p : l.getServer().getPlayerList().getPlayers()) Voice.CITY.say("News of a city: " + name, news() + " **" + name + "**, at **" + s.x + ", " + s.z + "**." + road(l)).from("A traveller brings word").to(p);
            for (var p : l.players()) if (zone(l, p.blockPosition()) && !p.isSpectator()) arrive(p, landing("veyr"));   // walls grew round whoever was there
        }
    }

    private void chunk(ServerLevel l, State s, ChunkPos at) {
        // Land nobody has seen can still have its own beasts. Whoever belongs to a player stays.
        for (var e : l.getEntitiesOfClass(LivingEntity.class, new AABB(at.getMinBlockX(), l.getMinY(), at.getMinBlockZ(), at.getMaxBlockX() + 1, l.getMaxY(), at.getMaxBlockZ() + 1), e -> e instanceof Mob))
            if (inPlan(s, e.getBlockX(), e.getBlockZ()) && e.getY() > s.floor + Canvas.LOW && !(e instanceof TamableAnimal t && t.isTame()) && !e.hasCustomName() && !(((Mob) e).isLeashed()) && !(e instanceof Citizen)) e.discard();
        var near = new ArrayList<int[]>();
        for (int i = 0; i < s.river.length; i += 2) if (Math.abs(s.river[i] - at.getMiddleBlockX()) <= VALLEY + 9 && Math.abs(s.river[i + 1] - at.getMiddleBlockZ()) <= VALLEY + 9) near.add(new int[] {s.river[i], s.river[i + 1], s.river.length / 2 - i / 2});
        for (int x = at.getMinBlockX(); x <= at.getMaxBlockX(); x++) for (int z = at.getMinBlockZ(); z <= at.getMaxBlockZ(); z++) if (inPlan(s, x, z)) column(l, s, x, z); else land(l, s, x, z, near);
    }
    private boolean inPlan(State s, int x, int z) { return plan().c.in(s.px(x, z), s.pz(x, z)); }
    private static boolean solid(ServerLevel l, BlockPos at) { var s = l.getBlockState(at); return !s.is(BlockTags.LEAVES) && !s.is(BlockTags.LOGS) && s.isCollisionShapeFullBlock(l, at); }
    private static void set(ServerLevel l, BlockPos at, BlockState b) { if (l.getBlockState(at) != b) Builders.lay(l, at, b); }

    private void column(ServerLevel l, State s, int x, int z) {
        var c = plan().c; var blocks = palette(s.turn); var p = new BlockPos.MutableBlockPos();
        int px = s.px(x, z), pz = s.pz(x, z), g = c.ground(px, pz);
        for (int y = l.getHeight(Heightmap.Types.WORLD_SURFACE, x, z); y > s.floor + Canvas.HIGH; y--) set(l, p.set(x, y, z), Blocks.AIR.defaultBlockState());
        for (int h = Canvas.HIGH; h > g; h--) { int k = c.code(px, h, pz); set(l, p.set(x, s.floor + h, z), k == Canvas.NOTHING ? Blocks.AIR.defaultBlockState() : blocks[k]); }
        for (int h = g; h >= Canvas.LOW; h--) {
            int k = c.code(px, h, pz); p.set(x, s.floor + h, z);
            if (k != Canvas.NOTHING) set(l, p, blocks[k]); else if (!solid(l, p)) set(l, p, (h > g - 3 ? Blocks.DIRT : Blocks.STONE).defaultBlockState());
        }
        for (int y = s.floor + Canvas.LOW - 1; y > l.getMinY() && !solid(l, p.set(x, y, z)); y--) set(l, p, Blocks.STONE.defaultBlockState());
    }
    /** Outside: slopes from the edge of the city to the land as it was, and the river on its way. */
    private void land(ServerLevel l, State s, int x, int z, List<int[]> near) {
        int far = Math.max(Math.max(s.x + Plan.MIN - x, x - s.x - Plan.MAX), Math.max(s.z + Plan.MIN - z, z - s.z - Plan.MAX));
        double river = 999;
        for (var q : near) { double d = Math.hypot(q[0] - x, q[1] - z); if (d < river) river = d; }
        if (far > SKIRT && river > VALLEY) return;
        var p = new BlockPos.MutableBlockPos(); int sea = l.getSeaLevel() - 1;
        int top = l.getHeight(Heightmap.Types.WORLD_SURFACE, x, z), was = top;
        while (was > l.getMinY() && !solid(l, p.set(x, was, z))) was--;
        double h = was;
        if (far <= SKIRT) { double t = far / (SKIRT + 1.0); t = t * t * (3 - 2 * t); int rim = s.floor + plan().edge(Math.clamp(s.px(x, z), Plan.MIN, Plan.MAX), Math.clamp(s.pz(x, z), Plan.MIN, Plan.MAX)); h = rim + (was - rim) * t; }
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
    private void join(ServerLevel l, State s, ChunkPos at) {
        var c = plan().c; var blocks = palette(s.turn);
        for (int x = at.getMinBlockX(); x <= at.getMaxBlockX(); x++) for (int z = at.getMinBlockZ(); z <= at.getMaxBlockZ(); z++) {
            if (!inPlan(s, x, z)) continue;
            for (int h = Canvas.LOW; h <= Canvas.HIGH; h++) {
                int k = c.code(s.px(x, z), h, s.pz(x, z)); if (k <= Canvas.AIR) continue;
                var kind = blocks[k].getBlock();
                if (!(kind instanceof CrossCollisionBlock || kind instanceof WallBlock || kind instanceof StairBlock)) continue;
                var p = new BlockPos(x, s.floor + h, z); var is = l.getBlockState(p); if (is.is(kind)) set(l, p, Block.updateFromNeighbourShapes(is, l, p));
            }
        }
        for (var sign : c.signs) {
            var p = new BlockPos(s.x(sign.x(), sign.z()), s.floor + sign.y(), s.z(sign.x(), sign.z()));
            if (p.getX() >> 4 != at.x() || p.getZ() >> 4 != at.z() || !(l.getBlockEntity(p) instanceof SignBlockEntity e)) continue;
            var lines = new ArrayList<Component>(); for (int i = 0; i < 4; i++) lines.add(Component.literal(i < sign.lines().size() ? sign.lines().get(i) : ""));
            e.setText(new net.minecraft.world.level.block.entity.SignText(lines, lines, net.minecraft.world.item.DyeColor.WHITE, false), net.minecraft.world.level.block.entity.SignTextSlot.FRONT);
            e.setWaxed(true);
        }
    }

    /** Compares the drawing with what stands there now: blocks that are missing, and those that would fall off at a touch. */
    String check(ServerLevel l) {
        var s = state(l); if (s.phase != Phase.READY) return name + " is not finished.";
        var c = plan().c; var blocks = palette(s.turn); int all = 0, gone = 0, loose = 0; var worst = new HashMap<String, Integer>(); var where = new HashMap<String, String>();
        for (int x = c.min; x < c.min + c.side; x++) for (int z = c.min; z < c.min + c.side; z++) {
            l.getChunk(s.x(x, z) >> 4, s.z(x, z) >> 4);
            for (int h = Canvas.LOW; h <= Canvas.HIGH; h++) {
                int k = c.code(x, h, z); if (k <= Canvas.AIR) continue;
                var p = new BlockPos(s.x(x, z), s.floor + h, s.z(x, z)); var is = l.getBlockState(p); all++;
                if (!is.is(blocks[k].getBlock())) { gone++; worst.merge("no " + c.palette().get(k) + " but " + BuiltInRegistries.BLOCK.getKey(is.getBlock()).getPath(), 1, Integer::sum); where.putIfAbsent(c.palette().get(k), x + "," + h + "," + z); }
                else if (!is.canSurvive(l, p)) { loose++; worst.merge("loose " + c.palette().get(k), 1, Integer::sum); where.putIfAbsent(c.palette().get(k), x + "," + h + "," + z); }
            }
        }
        var top = worst.entrySet().stream().sorted((a, b) -> b.getValue() - a.getValue()).limit(24).map(e -> e.getValue() + " " + e.getKey() + " at " + where.get(e.getKey().replaceAll("^(no|loose) | but .*", ""))).toList();
        return all + " blocks, " + gone + " missing, " + loose + " loose; unknown names: " + UNKNOWN + (top.isEmpty() ? "" : "\n" + String.join("\n", top));
    }

    // ---- where ----

    /** Reads the land the world would make at points 40 blocks apart, and weighs every place the city could stand. */
    public final class Search {
        public static final int STEP = 40, HALF = 3;
        private static final int[] RINGS = {640, 1520, 2600, 4000};
        /** What a site may cost: its worst fault is a hill of a few blocks here and there. */
        private static final double GOOD = 110, FAIR = 330;
        final ServerLevel l; private final int ox, oz; public final int sea;
        private final Map<Long, Double> land = new HashMap<>(); private final Map<Long, byte[]> regions = new HashMap<>();
        private final Path folder; private final net.minecraft.world.level.biome.BiomeResolver climate;
        private int ring = 0, next = 0, wait; private double best = Double.MAX_VALUE; private int bx, bz, bt; public int turned;
        /** Where the streets lie. Set before every {@link Town#cost}, from the sea; a city in the hills sets another height there, like {@link #turned}. */
        public int floor; private int bf; private List<int[]> order; private boolean found;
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
                    var q = order.get(next); double cost = weigh(q[0], q[1], until);
                    if (Double.isNaN(cost)) return false;   // go on with the same place next tick
                    next++;
                    if (cost < best) { best = cost; bx = q[0]; bz = q[1]; bt = turned; bf = floor; }
                }
                return false;
            } finally { spent += System.nanoTime() - t; }
        }
        private List<int[]> around(int from, int to) {
            var out = new ArrayList<int[]>();
            for (int x = -to / STEP; x <= to / STEP; x++) for (int z = -to / STEP; z <= to / STEP; z++) { double d = Math.hypot(x, z) * STEP; if (d >= from && d < to) out.add(new int[] {x * STEP, z * STEP}); }
            return out;
        }
        /** What the city says of this place, if nobody has been there. */
        private double weigh(int x, int z, long until) {
            double far = (Math.hypot(x, z) - RINGS[0]) / 60, give = best - far;
            if (give <= 0) return Double.MAX_VALUE;
            int r = -Plan.MIN + SKIRT + 16;
            for (int a = -r; a <= r; a += 32) for (int b = -r; b <= r; b += 32) if (seen(ox + x + a >> 4, oz + z + b >> 4)) return Double.MAX_VALUE;
            turned = 0; floor = sea - water();
            double all = cost(this, x, z, give, until);
            if (Double.isNaN(all) || all >= give) return Double.isNaN(all) ? all : Double.MAX_VALUE;
            for (int a = -r; a <= r; a += 16) for (int b = -r; b <= r; b += 16) if (seen(ox + x + a >> 4, oz + z + b >> 4)) return Double.MAX_VALUE;
            for (var t : ALL) if (t != Town.this && t.intersects(l, new BlockPos(ox + x, 64, oz + z), -Plan.MIN + 200)) return Double.MAX_VALUE;
            if (settled(ox + x >> 4, oz + z >> 4)) all += 40;
            return all + far;
        }
        /** The height of the ground, plus 1000 where the climate is wrong for the city; null when there is no time left to look. */
        public Double height(int x, int z, long until) {
            long k = (long) x << 32 | z & 0xffffffffL; var known = land.get(k); if (known != null) return known;
            if (System.nanoTime() > until) return null;
            var source = l.getChunkSource();
            double h = Math.max(0, source.getGenerator().getBaseHeight(ox + x, oz + z, Heightmap.Types.OCEAN_FLOOR_WG, l, source.randomState()) - 1);
            Holder<Biome> biome = climate.getNoiseBiome(ox + x >> 2, (int) Math.max(h, sea) >> 2, oz + z >> 2);
            if (!mild(biome, biome.value().getBaseTemperature())) h += 1000;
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
                s.x = ox + bx >> 4 << 4; s.z = oz + bz >> 4 << 4; s.floor = bf; s.turn = bt;
                // Look at the land as it is on disk now, not as it was when the search began.
                l.getChunkSource().chunkMap.synchronize(true).join(); regions.clear();
                s.river = river(s);
                if (footprint(s.x, s.z, s.river).stream().anyMatch(c -> seen(c.x(), c.z()))) s.river = new int[0];
                if (footprint(s.x, s.z, s.river).stream().anyMatch(c -> seen(c.x(), c.z()))) { log.info("{}: someone went to {}, {} meanwhile, looking again", name, s.x, s.z); return; }
                s.phase = Phase.BUILD; s.cursor = 0;
            } else s.phase = Phase.NONE;
            log.info("{}: {} at {}, {} turned {} (cost {}, {} points read, {} ms of work in {} s)", name, s.phase, s.x, s.z, s.turn, Math.round(best), land.size(), spent / 1_000_000, (System.nanoTime() - began) / 1_000_000_000);
        }
        /** From both ends of the river in the plan to the nearest water, in one bend; without water a short way, to a pool. */
        private int[] river(State s) {
            var out = new ArrayList<Integer>(); int[] mouths = plan().mouths();
            if (mouths.length > 0) for (int side : new int[] {-1, 1}) {
                int end = side < 0 ? Plan.MIN - 1 : Plan.MAX + 1, sx = s.x + mouths[side < 0 ? 0 : 1], sz = s.z + end;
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
